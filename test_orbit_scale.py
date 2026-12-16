import asyncio
import json
import time

import websockets

URL = "wss://phil.reviewerforyou.online/orbit-ws"
QUICK_USERS = 40
REPORT = {
    "quickUsers": QUICK_USERS,
    "startedAt": int(time.time() * 1000),
}


async def recv_type(ws, wanted, timeout=20, match_id=None):
    start = time.time()
    while True:
        msg = json.loads(await asyncio.wait_for(ws.recv(), timeout=timeout))
        if msg.get("type") == wanted and (match_id is None or msg.get("matchId") == match_id):
            return msg, int((time.time() - start) * 1000)
        if msg.get("type") == "error":
            raise AssertionError(f"server error while waiting for {wanted}: {msg}")


async def connect(name, country):
    ws = await websockets.connect(URL, ping_interval=None, open_timeout=20)
    await ws.send(json.dumps({"type": "hello", "name": name, "country": country}))
    msg, _ = await recv_type(ws, "hello_ok")
    assert msg["player"]["name"] == name
    return ws


async def main():
    stamp = int(time.time()) % 1000000
    prefix = f"Scale{stamp}U"
    users = []
    sockets = []
    countries = ["Philippines", "Japan", "Singapore", "Brazil", "Canada"]

    connect_started = time.time()
    for index in range(QUICK_USERS):
        name = f"{prefix}{index:02d}"
        users.append(name)
        sockets.append(await connect(name, countries[index % len(countries)]))
        await asyncio.sleep(0.03)
    REPORT["connectMs"] = int((time.time() - connect_started) * 1000)

    # Put half the users into the queue, then pair them with the second half.
    for index in range(0, QUICK_USERS, 2):
        await sockets[index].send(json.dumps({"type": "find_match"}))
    await asyncio.sleep(0.2)
    for index in range(1, QUICK_USERS, 2):
        await sockets[index].send(json.dumps({"type": "find_match"}))

    match_started = time.time()
    match_messages = await asyncio.gather(*[
        recv_type(ws, "match_found", timeout=25) for ws in sockets
    ])
    REPORT["matchmakingMs"] = int((time.time() - match_started) * 1000)
    matches = {}
    for index, (msg, _) in enumerate(match_messages):
        match_id = msg["matchId"]
        matches.setdefault(match_id, []).append(index)
        assert msg["opponent"]["name"] in users
    assert len(matches) == QUICK_USERS // 2, f"expected {QUICK_USERS // 2} matches, got {len(matches)}"
    assert all(len(indices) == 2 for indices in matches.values())
    REPORT["matchesCreated"] = len(matches)

    # Send distinct progress in every match and verify only the correct opponent receives it.
    latency_samples = []
    progress_checks = []
    for match_index, (match_id, indices) in enumerate(sorted(matches.items())):
        sender_index, receiver_index = indices
        payload = {
            "type": "progress",
            "matchId": match_id,
            "level": 2 + match_index,
            "score": 100 + match_index,
            "shield": match_index % 2 == 0,
            "step": (match_index % 3) + 1,
            "activeTile": match_index % 9,
        }
        await sockets[sender_index].send(json.dumps(payload))

        async def check(receiver=receiver_index, match=match_id, expected=payload):
            msg, latency = await recv_type(sockets[receiver], "opponent_progress", timeout=20, match_id=match)
            assert msg["level"] == expected["level"]
            assert msg["score"] == expected["score"]
            assert msg["shield"] == expected["shield"]
            assert msg["step"] == expected["step"]
            assert msg["activeTile"] == expected["activeTile"]
            return latency

        progress_checks.append(check())
    latency_samples = await asyncio.gather(*progress_checks)
    REPORT["progressRelayCount"] = len(latency_samples)
    REPORT["progressLatencyMsAvg"] = round(sum(latency_samples) / len(latency_samples), 2)
    REPORT["progressLatencyMsMax"] = max(latency_samples)

    # Friend add must be mutual and new friend lists must update.
    first_match = sorted(matches.items())[0]
    friend_a, friend_b = first_match[1]
    await sockets[friend_a].send(json.dumps({"type": "add_friend", "name": users[friend_b]}))
    added, _ = await recv_type(sockets[friend_a], "friend_added", timeout=15)
    assert added["friend"]["name"] == users[friend_b]
    roster, _ = await recv_type(sockets[friend_a], "roster", timeout=15)
    assert any(row.get("name") == users[friend_b] for row in roster.get("friends", []))
    REPORT["friendMutualAdd"] = True

    # Disconnect/reconnect one player and verify grace plus restored progress.
    disconnect_match = sorted(matches.items())[1]
    match_id, indices = disconnect_match
    disconnected, waiting = indices
    await sockets[disconnected].close()
    notice, _ = await recv_type(sockets[waiting], "opponent_disconnected", timeout=15, match_id=match_id)
    assert notice["graceSeconds"] == 60
    replacement = await connect(users[disconnected], countries[disconnected % len(countries)])
    sockets[disconnected] = replacement
    resumed, _ = await recv_type(replacement, "match_resumed", timeout=15)
    assert resumed["matchId"] == match_id
    assert "youProgress" in resumed and "opponentProgress" in resumed
    reconnected, _ = await recv_type(sockets[waiting], "opponent_reconnected", timeout=15, match_id=match_id)
    assert reconnected["player"]["name"] == users[disconnected]
    REPORT["disconnectReconnect"] = True

    # Challenge flow with two extra users outside quick-match stress.
    challenger_name = f"{prefix}ChallengeA"
    target_name = f"{prefix}ChallengeB"
    challenger = await connect(challenger_name, "Philippines")
    target = await connect(target_name, "Japan")
    sockets.extend([challenger, target])
    await challenger.send(json.dumps({"type": "challenge", "name": target_name}))
    sent, _ = await recv_type(challenger, "challenge_sent", timeout=15)
    challenge_id = sent["challengeId"]
    received, _ = await recv_type(target, "challenge_received", timeout=15)
    assert received["challengeId"] == challenge_id
    await target.send(json.dumps({"type": "challenge_response", "challengeId": challenge_id, "accept": True}))
    challenge_matches = await asyncio.gather(
        recv_type(challenger, "match_found", timeout=15),
        recv_type(target, "match_found", timeout=15),
    )
    assert challenge_matches[0][0]["matchId"] == challenge_matches[1][0]["matchId"]
    assert challenge_matches[0][0]["source"] == "friend"
    REPORT["friendChallengeAccept"] = True

    # Finish all quick matches so the server does not retain unnecessary active state.
    for match_id, indices in matches.items():
        await sockets[indices[0]].send(json.dumps({
            "type": "eliminated", "matchId": match_id,
            "level": 2, "score": 50,
        }))
    results = await asyncio.gather(*[
        recv_type(sockets[indices[1]], "match_result", timeout=20, match_id=match_id)
        for match_id, indices in matches.items()
    ])
    assert len(results) == len(matches)
    REPORT["matchResults"] = len(results)

    # Finish friend challenge match too.
    challenge_match_id = challenge_matches[0][0]["matchId"]
    await challenger.send(json.dumps({"type": "eliminated", "matchId": challenge_match_id, "level": 1, "score": 0}))
    challenge_result, _ = await recv_type(target, "match_result", timeout=15, match_id=challenge_match_id)
    assert challenge_result["winner"] == target_name

    for ws in sockets:
        try:
            await ws.close()
        except Exception:
            pass
    REPORT["finishedAt"] = int(time.time() * 1000)
    REPORT["ok"] = True
    print("ORBIT_SCALE_TEST_REPORT " + json.dumps(REPORT, sort_keys=True))


asyncio.run(main())
