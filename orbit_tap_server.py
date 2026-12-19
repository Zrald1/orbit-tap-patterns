#!/usr/bin/env python3
"""Orbit Tap lightweight realtime server.

Prototype multiplayer backend: presence, registered player directory, mutual
friends, quick matchmaking, friend challenges, and live duel progress relay.
"""

import asyncio
import json
import time
import uuid
from pathlib import Path

import websockets

HOST = "0.0.0.0"
PORT = 8765
RECONNECT_GRACE_MS = 60_000
DATA_PATH = Path("/opt/orbittap/players.json")

players_db = {}
connections = {}
waiting_queue = []
matches = {}
pending_challenges = {}
db_write_needed = False


def norm(name):
    return " ".join(str(name or "").strip().lower().split())


def public_player(key):
    row = players_db.get(key, {})
    return {
        "name": row.get("name", key),
        "country": row.get("country", "Unknown"),
        "online": key in connections,
        "bestScore": int(row.get("bestScore", 0) or 0),
        "bestLevel": int(row.get("bestLevel", 1) or 1),
    }


def player_stats(row):
    return int(row.get("bestLevel", 1) or 1), int(row.get("bestScore", 0) or 0)


def world_record_payload():
    best_key = None
    best_stats = (0, -1)
    for key, row in players_db.items():
        stats = player_stats(row)
        if stats > best_stats:
            best_key = key
            best_stats = stats
    if best_key is None or best_stats[0] <= 1 and best_stats[1] <= 0:
        return None
    row = players_db.get(best_key, {})
    return {
        "name": row.get("name", best_key),
        "country": row.get("country", "Unknown"),
        "level": best_stats[0],
        "score": best_stats[1],
    }


async def broadcast_world_record():
    payload = {"type": "world_record", "worldRecord": world_record_payload()}
    for key in list(connections):
        await send(key, payload)


def update_player_best(key, level, score):
    before = world_record_payload()
    row = players_db.setdefault(key, {"name": key, "country": "Unknown", "friends": [], "bestScore": 0, "bestLevel": 1})
    row["bestScore"] = max(int(row.get("bestScore", 0) or 0), max(0, min(int(score or 0), 999999)))
    row["bestLevel"] = max(int(row.get("bestLevel", 1) or 1), max(1, min(int(level or 1), 999)))
    mark_dirty()
    return before != world_record_payload()


def load_db():
    global players_db
    try:
        if DATA_PATH.exists():
            raw = json.loads(DATA_PATH.read_text(encoding="utf-8"))
            players_db = raw.get("players", {}) if isinstance(raw, dict) else {}
    except Exception as exc:
        print(f"database load failed: {exc}", flush=True)
        players_db = {}


async def save_db_worker():
    global db_write_needed
    while True:
        await asyncio.sleep(2)
        if not db_write_needed:
            continue
        db_write_needed = False
        DATA_PATH.parent.mkdir(parents=True, exist_ok=True)
        tmp = DATA_PATH.with_suffix(".tmp")
        tmp.write_text(json.dumps({"players": players_db}, indent=2), encoding="utf-8")
        tmp.replace(DATA_PATH)


def mark_dirty():
    global db_write_needed
    db_write_needed = True


async def send(key, payload):
    ws = connections.get(key)
    if ws is None:
        return False
    try:
        await ws.send(json.dumps(payload))
        return True
    except Exception:
        return False


async def send_ws(ws, payload):
    try:
        await ws.send(json.dumps(payload))
        return True
    except Exception:
        return False


def roster_payload(key):
    row = players_db.get(key, {})
    friend_keys = row.get("friends", [])
    everyone = sorted(players_db.keys(), key=lambda item: players_db[item].get("name", item).lower())
    return {
        "type": "roster",
        "players": [public_player(item) for item in everyone[:80]],
        "friends": [public_player(item) for item in friend_keys if item in players_db],
        "worldRecord": world_record_payload(),
    }


async def broadcast_roster():
    for key in list(connections):
        await send(key, roster_payload(key))


def create_match(a_key, b_key, source):
    match_id = uuid.uuid4().hex[:12]
    start_at = int(time.time() * 1000) + 3200
    match = {
        "id": match_id,
        "players": [a_key, b_key],
        "startAt": start_at,
        "source": source,
        "eliminated": {},
        "created": int(time.time() * 1000),
        "progress": {
            a_key: {"level": 1, "score": 0, "shield": True, "step": 0, "activeTile": -1},
            b_key: {"level": 1, "score": 0, "shield": True, "step": 0, "activeTile": -1},
        },
        "disconnects": {},
        "disconnectTasks": {},
    }
    matches[match_id] = match
    for key in (a_key, b_key):
        players_db[key]["matchId"] = match_id
    return match


async def announce_match(match):
    a_key, b_key = match["players"]
    for key, opponent_key in ((a_key, b_key), (b_key, a_key)):
        await send(key, {
            "type": "match_found",
            "matchId": match["id"],
            "opponent": public_player(opponent_key),
            "startAt": match["startAt"],
            "serverNow": int(time.time() * 1000),
            "source": match["source"],
        })


async def finish_match(match, winner_key, reason):
    match_id = match["id"]
    for task in list(match.get("disconnectTasks", {}).values()):
        task.cancel()
    match.get("disconnectTasks", {}).clear()
    match.get("disconnects", {}).clear()
    for key in match["players"]:
        if key in players_db:
            players_db[key].pop("matchId", None)
        await send(key, {
            "type": "match_result",
            "matchId": match_id,
            "winner": public_player(winner_key)["name"] if winner_key in players_db else "",
            "winnerKey": winner_key,
            "reason": reason,
        })
    matches.pop(match_id, None)
    mark_dirty()


def other_player(match, key):
    return next((item for item in match["players"] if item != key), None)



async def disconnect_grace(match, disconnected_key, deadline):
    match_id = match["id"]
    try:
        await asyncio.sleep(RECONNECT_GRACE_MS / 1000)
        current = matches.get(match_id)
        if current is not match or disconnected_key in connections:
            return
        opponent_key = other_player(match, disconnected_key)
        disconnected_name = public_player(disconnected_key)["name"]
        winner_name = public_player(opponent_key)["name"] if opponent_key else "Opponent"
        await finish_match(match, opponent_key, f"{winner_name} wins. {disconnected_name} did not reconnect within 60 seconds.")
    except asyncio.CancelledError:
        return
    finally:
        match.get("disconnectTasks", {}).pop(disconnected_key, None)
        match.get("disconnects", {}).pop(disconnected_key, None)


async def begin_disconnect_grace(match, key):
    opponent_key = other_player(match, key)
    deadline = int(time.time() * 1000) + RECONNECT_GRACE_MS
    old_task = match.setdefault("disconnectTasks", {}).pop(key, None)
    if old_task:
        old_task.cancel()
    match.setdefault("disconnects", {})[key] = deadline
    task = asyncio.create_task(disconnect_grace(match, key, deadline))
    match["disconnectTasks"][key] = task
    await send(opponent_key, {
        "type": "opponent_disconnected",
        "matchId": match["id"],
        "player": public_player(key),
        "reconnectDeadline": deadline,
        "graceSeconds": 60,
        "serverNow": int(time.time() * 1000),
    })


async def send_match_resume(key, websocket, match):
    opponent_key = other_player(match, key)
    task = match.get("disconnectTasks", {}).pop(key, None)
    if task:
        task.cancel()
    match.get("disconnects", {}).pop(key, None)
    progress = match.setdefault("progress", {})
    default_progress = {"level": 1, "score": 0, "shield": True, "step": 0, "activeTile": -1}
    payload = {
        "type": "match_resumed",
        "matchId": match["id"],
        "opponent": public_player(opponent_key),
        "serverNow": int(time.time() * 1000),
        "source": match.get("source", "quick"),
        "youProgress": progress.get(key, default_progress),
        "opponentProgress": progress.get(opponent_key, default_progress),
        "opponentOnline": opponent_key in connections,
    }
    await send_ws(websocket, payload)
    await send(opponent_key, {
        "type": "opponent_reconnected",
        "matchId": match["id"],
        "player": public_player(key),
        "serverNow": int(time.time() * 1000),
    })


async def handle_message(key, ws, message):
    msg_type = message.get("type")

    if msg_type == "hello":
        # Hello is handled when the connection opens because it establishes identity.
        return

    if msg_type == "roster":
        await send_ws(ws, roster_payload(key))
        return

    if msg_type == "add_friend":
        target_name = str(message.get("name", "")).strip()
        target_key = norm(target_name)
        if not target_key or target_key not in players_db:
            await send_ws(ws, {"type": "error", "code": "friend_not_found", "message": "That player has not registered yet."})
            return
        if target_key == key:
            await send_ws(ws, {"type": "error", "code": "friend_self", "message": "You cannot add yourself."})
            return
        for item in (key, target_key):
            friends = players_db[item].setdefault("friends", [])
            other = target_key if item == key else key
            if other not in friends:
                friends.append(other)
        mark_dirty()
        await send_ws(ws, {"type": "friend_added", "friend": public_player(target_key)})
        await send_ws(ws, roster_payload(key))
        await send(target_key, {"type": "friend_added", "friend": public_player(key)})
        await send(target_key, roster_payload(target_key))
        return

    if msg_type == "find_match":
        if key in waiting_queue:
            await send_ws(ws, {"type": "match_waiting"})
            return
        if players_db[key].get("matchId") in matches:
            await send_ws(ws, {"type": "error", "code": "already_in_match", "message": "Already in a match."})
            return
        opponent_key = None
        while waiting_queue and opponent_key is None:
            candidate = waiting_queue.pop(0)
            if candidate != key and candidate in connections and not players_db[candidate].get("matchId"):
                opponent_key = candidate
        if opponent_key is None:
            waiting_queue.append(key)
            await send_ws(ws, {"type": "match_waiting"})
        else:
            match = create_match(key, opponent_key, "quick")
            await announce_match(match)
        return

    if msg_type == "cancel_matchmaking":
        while key in waiting_queue:
            waiting_queue.remove(key)
        await send_ws(ws, {"type": "matchmaking_cancelled"})
        return

    if msg_type == "challenge":
        target_key = norm(message.get("name", ""))
        if target_key not in players_db:
            await send_ws(ws, {"type": "error", "code": "player_not_found", "message": "Player not found."})
            return
        if target_key not in connections:
            await send_ws(ws, {"type": "error", "code": "player_offline", "message": "That player is offline."})
            return
        challenge_id = uuid.uuid4().hex[:12]
        pending_challenges[challenge_id] = {"from": key, "to": target_key, "created": time.time()}
        await send(target_key, {
            "type": "challenge_received",
            "challengeId": challenge_id,
            "from": public_player(key),
        })
        await send_ws(ws, {"type": "challenge_sent", "challengeId": challenge_id, "to": public_player(target_key)})
        return

    if msg_type == "challenge_response":
        challenge_id = str(message.get("challengeId", ""))
        challenge = pending_challenges.pop(challenge_id, None)
        accept = bool(message.get("accept"))
        if not challenge or challenge.get("to") != key:
            await send_ws(ws, {"type": "error", "code": "challenge_missing", "message": "Challenge expired."})
            return
        challenger = challenge["from"]
        if not accept:
            await send(challenger, {"type": "challenge_declined", "by": public_player(key)})
            return
        if challenger not in connections:
            await send_ws(ws, {"type": "error", "code": "player_offline", "message": "Challenger is offline."})
            return
        match = create_match(challenger, key, "friend")
        await announce_match(match)
        return

    if msg_type == "solo_result":
        level = int(message.get("level", 1) or 1)
        score = int(message.get("score", 0) or 0)
        record_changed = update_player_best(key, level, score)
        await send_ws(ws, {
            "type": "solo_result_ok",
            "player": public_player(key),
            "worldRecord": world_record_payload(),
        })
        if record_changed:
            await broadcast_world_record()
        return

    if msg_type == "progress":
        match_id = str(message.get("matchId", ""))
        match = matches.get(match_id)
        if not match or key not in match["players"]:
            return
        level = int(message.get("level", 1) or 1)
        score = int(message.get("score", 0) or 0)
        raw_step = message.get("step", 0)
        raw_active_tile = message.get("activeTile", -1)
        step = int(raw_step if raw_step is not None else 0)
        active_tile = int(raw_active_tile if raw_active_tile is not None else -1)
        progress = {
            "level": level,
            "score": score,
            "shield": bool(message.get("shield", True)),
            "step": step,
            "activeTile": active_tile,
        }
        match.setdefault("progress", {})[key] = progress
        record_changed = update_player_best(key, level, score)
        opponent_key = other_player(match, key)
        await send(opponent_key, {
            "type": "opponent_progress",
            "matchId": match_id,
            "level": level,
            "score": score,
            "shield": bool(message.get("shield", True)),
            "step": step,
            "activeTile": active_tile,
        })
        if record_changed:
            await broadcast_world_record()
        return

    if msg_type == "eliminated":
        match_id = str(message.get("matchId", ""))
        match = matches.get(match_id)
        if not match or key not in match["players"] or match_id not in matches:
            return
        match["eliminated"][key] = {
            "level": int(message.get("level", 1) or 1),
            "score": int(message.get("score", 0) or 0),
            "at": int(time.time() * 1000),
        }
        opponent_key = other_player(match, key)
        loser_name = public_player(key)["name"]
        winner_name = public_player(opponent_key)["name"] if opponent_key else "Opponent"
        await finish_match(match, opponent_key, f"{winner_name} wins. {loser_name} was eliminated at level {message.get('level', 1)}.")
        return

    if msg_type == "leave_match":
        match_id = str(message.get("matchId", ""))
        match = matches.get(match_id)
        if match and key in match["players"]:
            opponent_key = other_player(match, key)
            await finish_match(match, opponent_key, f"{public_player(opponent_key)['name']} wins because the opponent left.")
        return

    await send_ws(ws, {"type": "error", "code": "unknown_message", "message": f"Unknown message type {msg_type}"})


async def connection_handler(websocket, path=None):
    key = None
    try:
        raw = await asyncio.wait_for(websocket.recv(), timeout=15)
        hello = json.loads(raw)
        if hello.get("type") != "hello":
            await send_ws(websocket, {"type": "error", "code": "hello_required", "message": "First message must be hello."})
            return
        name = " ".join(str(hello.get("name", "")).strip().split())[:24]
        country = str(hello.get("country", "Unknown")).strip()[:40] or "Unknown"
        if len(name) < 2:
            await send_ws(websocket, {"type": "error", "code": "name_required", "message": "Enter a username first."})
            return
        key = norm(name)
        row = players_db.setdefault(key, {"name": name, "country": country, "friends": [], "bestScore": 0, "bestLevel": 1})
        row["name"] = name
        row["country"] = country
        row.setdefault("friends", [])
        mark_dirty()
        old = connections.get(key)
        if old is not None and old is not websocket:
            try:
                await old.close(code=4000, reason="logged in elsewhere")
            except Exception:
                pass
        connections[key] = websocket
        await send_ws(websocket, {
            "type": "hello_ok",
            "player": public_player(key),
            "serverNow": int(time.time() * 1000),
            "worldRecord": world_record_payload(),
        })
        await send_ws(websocket, roster_payload(key))
        active_match = matches.get(row.get("matchId"))
        if active_match:
            await send_match_resume(key, websocket, active_match)
        asyncio.create_task(broadcast_roster())

        async for raw_message in websocket:
            try:
                message = json.loads(raw_message)
            except json.JSONDecodeError:
                await send_ws(websocket, {"type": "error", "code": "bad_json", "message": "Invalid JSON."})
                continue
            await handle_message(key, websocket, message)
    except Exception as exc:
        print(f"connection error: {type(exc).__name__}: {exc}", flush=True)
    finally:
        if key is not None and connections.get(key) is websocket:
            connections.pop(key, None)
            while key in waiting_queue:
                waiting_queue.remove(key)
            match_id = players_db.get(key, {}).get("matchId")
            match = matches.get(match_id)
            if match:
                try:
                    await begin_disconnect_grace(match, key)
                except Exception as exc:
                    print(f"disconnect grace failed: {exc}", flush=True)
            asyncio.create_task(broadcast_roster())


async def main():
    load_db()
    DATA_PATH.parent.mkdir(parents=True, exist_ok=True)
    saver = asyncio.create_task(save_db_worker())
    print(f"Orbit Tap server listening on {HOST}:{PORT}", flush=True)
    async with websockets.serve(connection_handler, HOST, PORT, ping_interval=15, ping_timeout=45):
        await asyncio.Future()


if __name__ == "__main__":
    asyncio.run(main())
