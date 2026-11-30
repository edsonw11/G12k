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


def big_text(smooth):
    """Big letters like the LETRAS screen: the 5x7 font blown up (stair steps of 12 px) or drawn as round outlines."""
    img = Image.new("RGB", (W, H), (205, 235, 250))
    d = ImageDraw.Draw(img)
    pattern = ["01110", "10001", "10001", "11111", "10001", "10001", "10001"]  # a letter A
    if smooth:
        big = Image.new("RGB", (W * 2, H * 2), (205, 235, 250))
        bd = ImageDraw.Draw(big)
        for x0 in range(60, W - 300, 380):
            for ry, row in enumerate(pattern):
                for rx, bit in enumerate(row):
                    if bit == "1":
                        cx, cy = (x0 + rx * 50 + 25) * 2, (200 + ry * 50 + 25) * 2
                        bd.ellipse([cx - 40, cy - 40, cx + 40, cy + 40], fill=(30, 40, 120))
        return big.resize((W, H), Image.LANCZOS)
    for x0 in range(60, W - 300, 380):
        for ry, row in enumerate(pattern):
            for rx, bit in enumerate(row):
                if bit == "1":  # corner cut like Scale2x: the diagonal neighbors fill in with 12 px steps
                    d.rectangle([x0 + rx * 50, 200 + ry * 50, x0 + rx * 50 + 49, 200 + ry * 50 + 49], fill=(30, 40, 120))
    for x0 in range(60, W - 300, 380):  # stair steps along the diagonal of each letter
        for k in range(8):
            d.rectangle([x0 + 20 + k * 12, 600 + k * 12, x0 + 20 + k * 12 + 11, 600 + k * 12 + 11 + 12], fill=(30, 40, 120))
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
check("big stair stepped text fails the 32 bit text check", bool(render_audit.verdict(big_text(False), offsets, 32, text_screen=True)))
check("big smooth text passes the 32 bit text check", not render_audit.verdict(big_text(True), offsets, 32, text_screen=True))
check("pixel art screens are not text screens unless asked", not [p for p in render_audit.verdict(big_text(False), offsets, 32) if "stair" in p])
# the Android splash (white round icon on black) is not a game screen, a normal dark game screen and a bright one are
splash = Image.new("RGB", (2400, 1080), (0, 0, 0))
ImageDraw.Draw(splash).ellipse((1000, 340, 1400, 740), fill=(255, 255, 255))
check("the app-start splash is recognised", render_audit.is_launcher_splash(splash))
night = Image.new("RGB", (2400, 1080), (11, 11, 20))
ImageDraw.Draw(night).ellipse((1000, 340, 1400, 740), fill=(30, 30, 60))
check("a dark night screen is not taken for the splash", not render_audit.is_launcher_splash(night))
day = Image.new("RGB", (2400, 1080), (120, 200, 250))
check("a bright game screen is not taken for the splash", not render_audit.is_launcher_splash(day))
REAL = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "dist", "preview", "render", "32_bonus_13.png")
if os.path.exists(REAL):  # the real LETRAS screenshot of the pixelated build (skipped once the folder is re-rendered smooth)
    print("INFO real 32_bonus_13.png stair regions:", {k: v for k, v in render_audit.stair_corners(Image.open(REAL)).items() if v > render_audit.STAIR_LIMIT})
if failed:
    print("RENDER AUDIT SELF TEST FAILED")
    sys.exit(1)
print("RENDER AUDIT SELF TEST PASSED")
