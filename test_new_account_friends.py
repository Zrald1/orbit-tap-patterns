import asyncio
import json
import time

import websockets

URL = "wss://phil.reviewerforyou.online/orbit-ws"


async def recv_type(ws, wanted, timeout=12):
    while True:
        msg = json.loads(await asyncio.wait_for(ws.recv(), timeout=timeout))
        if msg.get("type") == wanted:
            return msg


async def main():
    name = "Fresh" + str(int(time.time()))[-8:]
    async with websockets.connect(URL, ping_interval=None, open_timeout=15) as ws:
        await ws.send(json.dumps({"type": "hello", "name": name, "country": "Philippines"}))
        hello = await recv_type(ws, "hello_ok")
        assert hello["player"]["name"] == name
        roster = await recv_type(ws, "roster")
        assert roster.get("friends") == [], roster.get("friends")
        print("NEW_ACCOUNT_FRIENDS_EMPTY_OK", name)


asyncio.run(main())
