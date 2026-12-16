import asyncio
import json
import re
import subprocess
import time
import xml.etree.ElementTree as ET
from pathlib import Path

import websockets

ADB = r"C:\Users\Zrald\AppData\Local\Android\Sdk\platform-tools\adb.exe"
DEVICE = "emulator-5556"
PKG = "com.example.orbittap"
APK = r"C:\Users\Zrald\pico\SpaceProgram\projects\OrbitTap\app\build\outputs\apk\android\debug\app-android-debug.apk"
URL = "wss://phil.reviewerforyou.online/orbit-ws"
SHOT = Path(r"C:\Users\Zrald\pico\SpaceProgram\evidence\orbittap-android-live-match.png")
SHOT_RESULT = Path(r"C:\Users\Zrald\pico\SpaceProgram\evidence\orbittap-android-live-result.png")


def adb(args, capture=True):
    return subprocess.run([ADB, "-s", DEVICE] + args, capture_output=capture, timeout=25)


def dump_xml():
    adb(["shell", "uiautomator", "dump", "/sdcard/orbit-ui.xml"])
    result = adb(["shell", "cat", "/sdcard/orbit-ui.xml"])
    return result.stdout.decode("utf-8", errors="replace")


def nodes():
    xml = dump_xml()
    try:
        root = ET.fromstring(xml)
    except ET.ParseError:
        return []
    return list(root.iter("node"))


def texts():
    return [node.attrib.get("text", "") for node in nodes() if node.attrib.get("text")]


def center(bounds):
    match = re.match(r"\[(\d+),(\d+)\]\[(\d+),(\d+)\]", bounds or "")
    if not match:
        return None
    left, top, right, bottom = map(int, match.groups())
    return (left + right) // 2, (top + bottom) // 2


def tap_node_text(text, timeout=8):
    deadline = time.time() + timeout
    while time.time() < deadline:
        for node in nodes():
            if node.attrib.get("text") == text:
                point = center(node.attrib.get("bounds"))
                if point:
                    adb(["shell", "input", "tap", str(point[0]), str(point[1])], capture=False)
                    print("tapped", text, point)
                    return True
        time.sleep(0.4)
    print("missing", text)
    return False


def screenshot(path):
    result = adb(["exec-out", "screencap", "-p"])
    path.write_bytes(result.stdout)
    print("screenshot", path)


async def recv_type(ws, wanted, timeout=15):
    while True:
        msg = json.loads(await asyncio.wait_for(ws.recv(), timeout=timeout))
        print("server opponent recv", msg)
        if msg.get("type") == wanted:
            return msg


async def main():
    adb(["install", "-r", APK], capture=False)
    adb(["shell", "am", "force-stop", PKG], capture=False)
    adb(["shell", "monkey", "-p", PKG, "-c", "android.intent.category.LAUNCHER", "1"], capture=False)
    await asyncio.sleep(4)

    current_texts = texts()
    print("initial texts", current_texts[:30])
    if any("Enter username" in item for item in current_texts):
        # The field is first visible text-input node. Use a deterministic readable username.
        edit_nodes = [node for node in nodes() if "EditText" in node.attrib.get("class", "")]
        if edit_nodes:
            point = center(edit_nodes[0].attrib.get("bounds"))
            if point:
                adb(["shell", "input", "tap", str(point[0]), str(point[1])], capture=False)
                adb(["shell", "input", "text", "LiveUser"], capture=False)
                adb(["shell", "input", "keyevent", "66"], capture=False)
                await asyncio.sleep(1.5)

    opponent_ws = await websockets.connect(URL, ping_interval=None, open_timeout=15)
    await opponent_ws.send(json.dumps({"type": "hello", "name": "MikaLive", "country": "Japan"}))
    hello = await recv_type(opponent_ws, "hello_ok")
    assert hello["player"]["name"] == "MikaLive"
    await opponent_ws.send(json.dumps({"type": "find_match"}))
    waiting = await recv_type(opponent_ws, "match_waiting")
    assert waiting["type"] == "match_waiting"

    if not tap_node_text("Find match", timeout=10):
        raise RuntimeError("Find match button not found")

    match = await recv_type(opponent_ws, "match_found", timeout=20)
    match_id = match["matchId"]
    opponent_name = match["opponent"]["name"]
    print("ANDROID_MATCH_FOUND", match_id, "app player:", opponent_name)

    # Wait for the synchronized start plus the first pattern playback/input transition.
    await asyncio.sleep(5.8)
    await opponent_ws.send(json.dumps({
        "type": "progress", "matchId": match_id, "level": 2, "score": 20,
        "shield": True, "step": 2, "activeTile": 4,
    }))
    await asyncio.sleep(0.8)
    screenshot(SHOT)
    visible = texts()
    print("visible during match", visible[:80])
    if not any("MikaLive" in item for item in visible):
        raise RuntimeError("opponent name not visible on Android gameplay")
    if not any("12" == item or item.endswith("12") for item in visible):
        print("warning: opponent score text not directly exposed as expected")

    # Finish the live match from the remote opponent side and verify Android receives the result.
    await opponent_ws.send(json.dumps({"type": "eliminated", "matchId": match_id, "level": 1, "score": 12}))
    result = await recv_type(opponent_ws, "match_result", timeout=10)
    print("server result", result)
    await asyncio.sleep(1.5)
    screenshot(SHOT_RESULT)
    result_texts = texts()
    print("visible result", result_texts[:80])
    if not any("wins" in item.lower() or "duel" in item.lower() for item in result_texts):
        raise RuntimeError("Android result screen did not expose duel result text")

    await opponent_ws.close()
    print("ANDROID_LIVE_MATCH_SIMULATION_OK", match_id)


asyncio.run(main())
