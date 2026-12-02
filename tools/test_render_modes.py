"""Visits every screen of the -dev build on a running emulator in 16 and in 32 bits and checks the look of each one.

For each (mode, screen): launch the dev APK straight on the screen (extras bits and screen, see DevLaunch), wait, take a screenshot,
fail if the app crashed, if the screen is blank, or if render_audit says the look does not match the mode:
 - 16 bits: every color change on the 6 px pixel grid (nothing smooth);
 - 32 bits: no region that still looks like hard pixel art (a 16 bit sprite or text inside a 32 bit screen).
Usage: python3 tools/test_render_modes.py [--quick] [--only SPEC,SPEC] [--modes 16,32]   (run by scripts/test_render.sh)
Screenshots go to dist/preview/render/.
"""
import os
import subprocess
import sys
import time

from PIL import Image

import render_audit

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.join(HERE, "..")
OUT = os.path.join(ROOT, "dist", "preview", "render")
ADB = os.environ.get("ADB", os.path.expanduser("~/Android/Sdk/platform-tools/adb"))
PKG = "com.g12k.papaiescola.dev"
ACTIVITY = PKG + "/com.g12k.papai.MainActivity"

# The chapter map ("map": the saved phase, "map:3": phase 3), bonus kinds 0..18 (Bonuses), stages (Stages.ALL),
# drives (Drive.TRUCK, JEEP, CLASSIC_CAR), the skate ride
BONUSES = [f"bonus:{k}" for k in range(19)]
STAGES = [f"stage:{k}" for k in (0, 1, 2, 3, 5, 6, 7, 8, 9, 10, 11, 12, 13, 14, 15, 16)]
DRIVES = ["drive:0", "drive:2", "drive:3", "moto"]
ALL = ["title", "pick", "map", "map:3", "secret:3"] + BONUSES + STAGES + DRIVES + ["skate", "finale:0", "finale:1", "finale:2", "finale:3"]
QUICK = ["title", "pick", "map", "secret:3", "bonus:5", "bonus:7", "bonus:14", "bonus:18", "bonus:16", "bonus:17", "stage:0", "stage:3", "drive:0", "skate"]


def adb(*args, binary=False):
    r = subprocess.run([ADB, *args], capture_output=True)
    return r.stdout if binary else r.stdout.decode("utf-8", "replace")


def wait_for(spec):
    return 7.0 if spec.startswith(("drive", "stage", "skate", "moto", "dive")) else 5.0


def shoot(bits, spec, patience=1.0):
    adb("shell", "am", "force-stop", PKG)
    adb("logcat", "-c")
    adb("shell", "am", "start", "-n", ACTIVITY, "--ei", "bits", str(bits), "--es", "screen", spec)
    time.sleep(wait_for(spec) * patience)
    path = os.path.join(OUT, f"{bits}_{spec.replace(':', '_')}.png")
    with open(path, "wb") as f:
        f.write(adb("exec-out", "screencap", "-p", binary=True))
    crashed = "FATAL EXCEPTION" in adb("logcat", "-d", "-s", "AndroidRuntime:E")
    return path, crashed


def blank(img):
    """True when the screen is one flat color (nothing drawn yet or a black frame)."""
    colors = img.convert("RGB").resize((120, 54)).getcolors(maxcolors=100000)
    return colors is not None and len(colors) < 6


def main(argv):
    quick = "--quick" in argv
    only = next((a.split("=", 1)[1] for a in argv if a.startswith("--only=")), None)
    modes = [int(m) for m in next((a.split("=", 1)[1] for a in argv if a.startswith("--modes=")), "16,32").split(",")]
    specs = only.split(",") if only else (QUICK if quick else ALL)
    os.makedirs(OUT, exist_ok=True)
    if "device" not in adb("get-state"):
        print("SKIP: no emulator or device (run scripts/test_render.sh)")
        return 0
    offsets = None
    failures = []
    for bits in sorted(modes):
        for spec in specs:
            for attempt in range(3): # a slow emulator may still show the launcher splash: retry with more patience
                path, crashed = shoot(bits, spec, patience=1.0 + attempt)
                img = Image.open(path)
                problems = []
                if crashed:
                    problems.append("the app crashed (FATAL EXCEPTION)")
                elif blank(img):
                    problems.append("the screen is blank")
                elif render_audit.is_launcher_splash(img):
                    problems.append("the screenshot is the app-start splash, not the game")
                else:
                    if offsets is None:
                        ref = shoot(16, "title", 2.0)[0]
                        offsets = render_audit.calibrate(Image.open(ref))
                    problems += render_audit.verdict(img, offsets, bits, text_screen=spec.startswith("bonus:"))
                if not problems:
                    break
            label = f"{bits} bits {spec}"
            if problems:
                failures.append(label)
                print(f"FAIL {label} ({os.path.relpath(path, ROOT)})")
                for p in problems[:4]:
                    print("     " + p)
            else:
                print(f"PASS {label}")
    if failures:
        print(f"RENDER CHECK FAILED: {len(failures)} of {len(specs) * len(modes)} screens")
        return 1
    print(f"RENDER CHECK PASSED ({len(specs)} screens x {len(modes)} modes)")
    return 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
