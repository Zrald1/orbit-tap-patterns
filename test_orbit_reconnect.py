import asyncio
import json

import websockets

URL = "wss://phil.reviewerforyou.online/orbit-ws"


async def recv_type(ws, wanted, timeout=15):
    while True:
        msg = json.loads(await asyncio.wait_for(ws.recv(), timeout=timeout))
        print("recv", wanted, msg)
        if msg.get("type") == wanted:
            return msg


async def connect(name, country):
    ws = await websockets.connect(URL, ping_interval=None, open_timeout=15)
    await ws.send(json.dumps({"type": "hello", "name": name, "country": country}))
    hello = await recv_type(ws, "hello_ok")
    assert hello["player"]["name"] == name
    return ws


async def main():
    ws_a = await connect("ReconnectA", "Philippines")
    ws_b = await connect("ReconnectB", "Japan")
    await ws_a.send(json.dumps({"type": "find_match"}))
    await asyncio.sleep(0.2)
    await ws_b.send(json.dumps({"type": "find_match"}))
    found_a = await recv_type(ws_a, "match_found")
    found_b = await recv_type(ws_b, "match_found")
    match_id = found_a["matchId"]
    assert match_id == found_b["matchId"]

    await ws_a.send(json.dumps({
        "type": "progress", "matchId": match_id, "level": 3, "score": 90,
        "shield": False, "step": 2, "activeTile": 5,
    }))
    await recv_type(ws_b, "opponent_progress")

    await ws_a.close()
    notice = await recv_type(ws_b, "opponent_disconnected")
    assert notice["graceSeconds"] == 60
    assert notice["reconnectDeadline"] > notice["serverNow"]

    await asyncio.sleep(1)
    ws_a2 = await connect("ReconnectA", "Philippines")
    resumed = await recv_type(ws_a2, "match_resumed")
    assert resumed["matchId"] == match_id
    assert resumed["youProgress"]["level"] == 3
    assert resumed["youProgress"]["score"] == 90
    assert resumed["youProgress"]["shield"] is False
    reconnected = await recv_type(ws_b, "opponent_reconnected")
    assert reconnected["matchId"] == match_id

    await ws_a2.send(json.dumps({"type": "eliminated", "matchId": match_id, "level": 3, "score": 90}))
    result = await recv_type(ws_b, "match_result")
    assert result["winner"] == "ReconnectB"
    await ws_a2.close()
    await ws_b.close()
    print("RECONNECT_RESUME_TEST_OK", match_id)


asyncio.run(main())
