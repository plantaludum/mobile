import argparse
import re
import shutil
import struct
import subprocess
import time
import xml.etree.ElementTree as ET
from pathlib import Path
from threading import Thread

from readme_demo import PLANTS, server


PACKAGE = "org.plantaludum.mobileapp"
OUTPUT = Path("build/readme")


def adb(*args):
    return subprocess.check_output(["adb", "-s", serial, *args], timeout=45)


def screen():
    raw = adb("exec-out", "uiautomator", "dump", "/dev/tty")
    if b"</hierarchy>" not in raw:
        return {}
    nodes = ET.fromstring(raw.split(b"</hierarchy>")[0] + b"</hierarchy>")
    labels = {}
    for node in nodes.iter("node"):
        if node.get("package") != PACKAGE:
            continue
        x, y, right, bottom = map(int, re.findall(r"\d+", node.get("bounds")))
        for key in ("text", "content-desc"):
            label = node.get(key)
            if label:
                labels.setdefault(label, (str((x + right) // 2), str((y + bottom) // 2)))
    return labels


def wait(*options):
    deadline = time.monotonic() + 35
    while time.monotonic() < deadline:
        labels = screen()
        for option in options:
            if option in labels:
                return option, labels
    raise SystemExit(f"Expected {options}; found {list(labels)}")


def tap(label):
    _, labels = wait(label)
    adb("shell", "input", "tap", *labels[label])


def content_bounds(window, width, height):
    bars = {}
    for line in window.splitlines():
        kind = re.search(r"\b(statusBars|navigationBars|ITYPE_STATUS_BAR|ITYPE_NAVIGATION_BAR)\b", line)
        frame = re.search(r"(?:mFrame|frame)=\[(\d+),(\d+)\]\[(\d+),(\d+)\]", line)
        if not kind or not frame:
            continue
        left, top, right, bottom = map(int, frame.groups())
        if left or right != width or bottom <= top:
            continue
        if "status" in kind[1].lower() and top == 0:
            bars["top"] = bottom
        elif "navigation" in kind[1].lower() and bottom == height:
            bars["bottom"] = top
    if len(bars) == 2:
        top, bottom = bars["top"], bars["bottom"]
    else:
        stable = re.search(rf"mStable=\(0,(\d+)\)-\({width},(\d+)\)", window)
        if not stable:
            raise SystemExit("Cannot locate Android system bars. Use a portrait phone emulator.")
        top, bottom = map(int, stable.groups())
    if not 0 < top < bottom < height:
        raise SystemExit("Invalid Android content bounds")
    return top, bottom


def save(name, label):
    _, labels = wait(label)
    if "Image unavailable" in labels:
        raise SystemExit(f"Missing photo on {name}")
    png = adb("exec-out", "screencap", "-p")
    if not png.startswith(b"\x89PNG\r\n\x1a\n"):
        raise SystemExit("Invalid screenshot")
    width, height = struct.unpack(">II", png[16:24])
    top, bottom = content_bounds(adb("shell", "dumpsys", "window").decode(), width, height)
    subprocess.run(
        ["magick", "png:-", "-crop", f"{width}x{bottom - top}+0+{top}", "+repage",
         str(OUTPUT / f"{name}.png")],
        input=png, check=True,
    )
    print(name, flush=True)


def capture():
    OUTPUT.mkdir(parents=True, exist_ok=True)
    adb("shell", "monkey", "-p", PACKAGE, "1")
    tap("Continue without account")
    tap("No thanks")
    save("explore", "Meadow flowers")
    tap("Meadow flowers")
    save("detail", "Start a game")
    tap("Start a game")
    tap("Start the game")
    save("play", "Skip")
    for question in range(len(PLANTS)):
        _, labels = wait("Skip")
        correct = next(name for _, name, _, author, _ in PLANTS
                       if f"{author} — CC BY-SA" in labels)
        choice = correct if question else next(
            name for _, name, *_ in PLANTS if name != correct
        )
        tap(choice)
        tap(choice)
        if question == 0:
            tap("Compare")
            save("compare", "Your answer")
        tap("Continue")
    save("results", "Finish")


if __name__ == "__main__":
    parser = argparse.ArgumentParser()
    parser.add_argument("serial", help="Dedicated Android emulator, e.g. emulator-5554")
    parser.add_argument("--reset-demo-app", action="store_true", required=True,
                        help="Erase Plantaludum app data on the selected emulator")
    serial = parser.parse_args().serial
    if not re.fullmatch(r"emulator-\d+", serial):
        parser.error("Use a dedicated emulator")
    if not shutil.which("magick"):
        parser.error("Install ImageMagick 7 to crop the Android system bars")
    with server() as demo:
        Thread(target=demo.serve_forever, daemon=True).start()
        if adb("shell", "pm", "clear", PACKAGE).strip() != b"Success":
            raise SystemExit("Install the demo APK first")
        capture()
