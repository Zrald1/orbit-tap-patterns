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


async def connect_player(name, country):
    ws = await websockets.connect(URL, ping_interval=None, open_timeout=15)
    await ws.send(json.dumps({"type": "hello", "name": name, "country": country}))
    hello = await recv_type(ws, "hello_ok")
    assert hello["player"]["name"] == name
    return ws


async def main():
    ws_a = await connect_player("WsLiveA", "Philippines")
    ws_b = await connect_player("WsLiveB", "Japan")
    try:
        await ws_a.send(json.dumps({"type": "find_match"}))
        await asyncio.sleep(0.2)
        await ws_b.send(json.dumps({"type": "find_match"}))
        found_a = await recv_type(ws_a, "match_found", timeout=18)
        found_b = await recv_type(ws_b, "match_found", timeout=18)
        assert found_a["matchId"] == found_b["matchId"]
        assert found_a["opponent"]["name"] == "WsLiveB"
        assert found_b["opponent"]["name"] == "WsLiveA"
        match_id = found_a["matchId"]

        await ws_a.send(json.dumps({
            "type": "progress", "matchId": match_id, "level": 2, "score": 44,
            "shield": True, "step": 1, "activeTile": 4,
        }))
        progress = await recv_type(ws_b, "opponent_progress")
        assert progress["level"] == 2 and progress["score"] == 44 and progress["activeTile"] == 4

        await ws_a.send(json.dumps({"type": "eliminated", "matchId": match_id, "level": 2, "score": 44}))
        result_b = await recv_type(ws_b, "match_result")
        assert result_b["winner"] == "WsLiveB"
        print("WSS_END_TO_END_OK", match_id)
    finally:
        await ws_a.close()
        await ws_b.close()


asyncio.run(main())
