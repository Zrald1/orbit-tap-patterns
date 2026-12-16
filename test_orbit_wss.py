import asyncio
import json

import websockets

URL = "wss://phil.reviewerforyou.online/orbit-ws"


async def wait_for(ws, wanted, timeout=12):
    end = asyncio.get_running_loop().time() + timeout
    while asyncio.get_running_loop().time() < end:
        raw = await asyncio.wait_for(ws.recv(), timeout=max(1, end - asyncio.get_running_loop().time()))
        msg = json.loads(raw)
        print(f"{wanted} candidate:", msg)
        if msg.get("type") == wanted:
            return msg
    raise TimeoutError(f"missing {wanted}")


async def player(name, country, results):
    async with websockets.connect(URL, ping_interval=None, open_timeout=15) as ws:
        await ws.send(json.dumps({"type": "hello", "name": name, "country": country}))
        hello = await wait_for(ws, "hello_ok")
        assert hello["player"]["name"] == name
        await ws.send(json.dumps({"type": "roster"}))
        roster = await wait_for(ws, "roster")
        assert any(row.get("name") == name for row in roster.get("players", []))
        await ws.send(json.dumps({"type": "find_match"}))
        while True:
            raw = await asyncio.wait_for(ws.recv(), timeout=18)
            msg = json.loads(raw)
            print(name, "match candidate:", msg)
            if msg.get("type") == "match_found":
                results[name] = {"ws": ws, "match": msg}
                return
            if msg.get("type") not in {"match_waiting", "roster", "friend_added"}:
                raise AssertionError(f"unexpected message: {msg}")


async def main():
    results = {}
    name_a = "WsTestA"
    name_b = "WsTestB"
    task_a = asyncio.create_task(player(name_a, "Philippines", results))
    await asyncio.sleep(0.3)
    task_b = asyncio.create_task(player(name_b, "Japan", results))
    await asyncio.gather(task_a, task_b)
    match_a = results[name_a]["match"]
    match_b = results[name_b]["match"]
    assert match_a["matchId"] == match_b["matchId"]
    assert match_a["opponent"]["name"] == name_b
    assert match_b["opponent"]["name"] == name_a
    ws_a = results[name_a]["ws"]
    ws_b = results[name_b]["ws"]
    match_id = match_a["matchId"]

    await ws_a.send(json.dumps({
        "type": "progress", "matchId": match_id, "level": 2, "score": 44,
        "shield": True, "step": 1, "activeTile": 4,
    }))
    progress = await wait_for(ws_b, "opponent_progress")
    assert progress["level"] == 2
    assert progress["score"] == 44
    assert progress["activeTile"] == 4

    await ws_a.send(json.dumps({"type": "eliminated", "matchId": match_id, "level": 2, "score": 44}))
    result_b = await wait_for(ws_b, "match_result")
    assert result_b["winner"] == name_b
    print("WSS_END_TO_END_OK", match_id)


asyncio.run(main())
