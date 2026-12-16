import re
import subprocess
import time
import xml.etree.ElementTree as ET
from pathlib import Path

ADB = r"C:\Users\Zrald\AppData\Local\Android\Sdk\platform-tools\adb.exe"
DEVICE = "emulator-5556"
PKG = "com.example.orbittap"
APK = r"C:\Users\Zrald\pico\SpaceProgram\projects\OrbitTap\app\build\outputs\apk\android\debug\app-android-debug.apk"
OUT = Path(r"C:\Users\Zrald\pico\SpaceProgram\evidence\orbittap-android-responsive-duel.png")


def run(args, capture=True):
    return subprocess.run([ADB, "-s", DEVICE] + args, capture_output=capture, text=False, timeout=20)


def dump_nodes():
    run(["shell", "uiautomator", "dump", "/sdcard/orbit-ui.xml"])
    result = run(["shell", "cat", "/sdcard/orbit-ui.xml"])
    xml = result.stdout.decode("utf-8", errors="replace")
    return xml


def bounds_center(bounds):
    match = re.match(r"\[(\d+),(\d+)\]\[(\d+),(\d+)\]", bounds)
    if not match:
        return None
    left, top, right, bottom = map(int, match.groups())
    return (left + right) // 2, (top + bottom) // 2


def tap_text(text, timeout=6):
    deadline = time.time() + timeout
    while time.time() < deadline:
        xml = dump_nodes()
        try:
            root = ET.fromstring(xml)
        except ET.ParseError:
            time.sleep(0.4)
            continue
        for node in root.iter("node"):
            if node.attrib.get("text") == text:
                center = bounds_center(node.attrib.get("bounds", ""))
                if center:
                    run(["shell", "input", "tap", str(center[0]), str(center[1])], capture=False)
                    print(f"tapped {text} at {center}")
                    time.sleep(0.8)
                    return True
        time.sleep(0.5)
    print(f"missing {text}")
    return False


run(["install", "-r", APK], capture=False)
run(["shell", "am", "force-stop", PKG], capture=False)
run(["shell", "monkey", "-p", PKG, "-c", "android.intent.category.LAUNCHER", "1"], capture=False)
time.sleep(4)

ok1 = tap_text("Find match")
ok2 = tap_text("Start synchronized duel")
ok3 = tap_text("Start")
time.sleep(2.5)
shot = run(["exec-out", "screencap", "-p"])
OUT.write_bytes(shot.stdout)
print(f"flow={ok1}/{ok2}/{ok3} screenshot={OUT}")
