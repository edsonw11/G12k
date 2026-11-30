"""Self test of render_audit: it must tell a hard 16 bit pixel look from a smooth 32 bit look on synthetic screens, so the
emulator check (test_render_modes.py) can be trusted. Runs without any device. Run by scripts/test.sh."""
import os
import random
import sys

from PIL import Image, ImageDraw

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import render_audit  # noqa: E402

W, H = 2400, 1080


def pixel_art():
    """A 16 bit screen: random little sprites made of 6x6 blocks."""
    rnd = random.Random(1)
    img = Image.new("RGB", (W, H), (90, 170, 220))
    d = ImageDraw.Draw(img)
    for _ in range(900):
        x, y = rnd.randrange(0, W // 6 - 1) * 6, rnd.randrange(0, H // 6 - 1) * 6
        d.rectangle([x, y, x + 5, y + 5], fill=(rnd.randrange(256), rnd.randrange(256), rnd.randrange(256)))
    return img


def smooth_art():
    """A 32 bit screen: circles and slanted shapes with anti aliased edges that do not follow the 6 px grid."""
    rnd = random.Random(2)
    big = Image.new("RGB", (W * 2, H * 2), (90, 170, 220))
    d = ImageDraw.Draw(big)
    for _ in range(500):
        x, y, r = rnd.randrange(40, W * 2 - 40), rnd.randrange(40, H * 2 - 40), rnd.randrange(8, 40)
        d.ellipse([x - r, y - r, x + r, y + r], fill=(rnd.randrange(256), rnd.randrange(256), rnd.randrange(256)))
    return big.resize((W, H), Image.LANCZOS)


def rects_only():
    """Panel borders, bars and stripes: long straight lines must not count as 16 bit art."""
    img = Image.new("RGB", (W, H), (70, 90, 120))
    d = ImageDraw.Draw(img)
    for x in range(0, W, 96):
        d.rectangle([x, 102, x + 47, H - 103], fill=(170, 165, 155))
    d.rectangle([600, 42, 1697, 83], outline=(40, 30, 28), width=6)
    return img


failed = False


def check(name, ok):
    global failed
    print(("PASS " if ok else "FAIL ") + name)
    failed = failed or not ok


art16, art32, panel = pixel_art(), smooth_art(), rects_only()
offsets = render_audit.calibrate(art16)
check("the grid offset of a 16 bit screen is found", offsets == (0, 0))
check("a 16 bit screen passes the 16 bit check", not render_audit.verdict(art16, offsets, 16))
check("a 16 bit screen fails the 32 bit check", bool(render_audit.verdict(art16, offsets, 32)))
check("a smooth screen passes the 32 bit check", not render_audit.verdict(art32, offsets, 32))
check("a smooth screen fails the 16 bit check", bool(render_audit.verdict(art32, offsets, 16)))
check("straight panels and bars are ignored in 32 bits", not render_audit.verdict(panel, offsets, 32))
check("straight panels and bars pass in 16 bits", not render_audit.verdict(panel, offsets, 16))
if failed:
    print("RENDER AUDIT SELF TEST FAILED")
    sys.exit(1)
print("RENDER AUDIT SELF TEST PASSED")
