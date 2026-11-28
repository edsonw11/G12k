"""Guards the owner rule: switch to 32 BITS and EVERYTHING changes, switch to 16 BITS and everything goes back.

Fails when:
- a sprite in res/drawable-nodpi has no <name>_hd.png twin, or the twin is not exactly 2x;
- a sprite (other than the font) is only a plain upscale instead of the hand tuned hd_art look;
- the smooth 4x font (font_x4.png) is missing or has the wrong size;
- Java code loads or scales a bitmap outside Renderer.load (such a bitmap would never get its 32 bit twin),
  or draws text without the PixelFont (which switches to the smooth letters on the 32 bit canvas).
Run by scripts/test.sh.
"""
import os
import re
import sys

from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.join(HERE, "..")
DRAW = os.path.join(ROOT, "android", "app", "src", "main", "res", "drawable-nodpi")
SRC = os.path.join(ROOT, "android", "app", "src", "main", "java", "com", "g12k", "papai")

# The only places allowed to decode a bitmap: they register the 32 bit twin (or are the 4x font itself).
LOADERS = {"Renderer.java"}
FORBIDDEN = [
    (re.compile(r"createScaledBitmap"), "scales a bitmap: draw the original with a dst rect so HdCanvas can swap it"),
    (re.compile(r"Bitmap\.createBitmap\("), "creates a bitmap copy: copies have no 32 bit twin"),
    (re.compile(r"\.drawText\("), "draws text without PixelFont: it would not switch to the smooth 32 bit letters"),
]


def fail(errors, msg):
    errors.append(msg)


def check_twins(errors):
    sys.path.insert(0, HERE)
    import hd_art  # noqa: E402
    art = hd_art.build_hd_sprites()
    names = sorted(f[:-4] for f in os.listdir(DRAW) if f.endswith(".png") and not f.endswith("_hd.png") and f != "font_x4.png")
    for n in names:
        twin = os.path.join(DRAW, n + "_hd.png")
        if not os.path.exists(twin):
            fail(errors, f"{n}: no 32 bit twin {n}_hd.png")
            continue
        a, b = Image.open(os.path.join(DRAW, n + ".png")), Image.open(twin)
        if b.size != (a.width * 2, a.height * 2):
            fail(errors, f"{n}: twin is {b.size}, expected {(a.width * 2, a.height * 2)}")
        if n != "font" and n not in art:
            fail(errors, f"{n}: only a plain upscale in 32 bits (add it to hd_art)")
    font = os.path.join(DRAW, "font.png")
    x4 = os.path.join(DRAW, "font_x4.png")
    if not os.path.exists(x4):
        fail(errors, "font_x4.png missing: the 32 bit text would look like 16 bits")
    elif os.path.exists(font):
        a, b = Image.open(font), Image.open(x4)
        if b.size != (a.width * 4, a.height * 4):
            fail(errors, f"font_x4.png is {b.size}, expected 4x the font")
    return len(names)


def check_code(errors):
    files = sorted(f for f in os.listdir(SRC) if f.endswith(".java"))
    for f in files:
        text = open(os.path.join(SRC, f), encoding="utf-8").read()
        if f not in LOADERS and "decodeResource" in text:
            fail(errors, f"{f}: decodes a bitmap itself: use Renderer.load so it gets its 32 bit twin")
        if f in ("GameView.java",):
            continue  # the frame buffer itself
        for rx, why in FORBIDDEN:
            if rx.search(text):
                fail(errors, f"{f}: {why}")
    return len(files)


def main():
    errors = []
    sprites = check_twins(errors)
    files = check_code(errors)
    for e in errors:
        print("FAIL " + e)
    if errors:
        print(f"32 BIT RULES FAILED: {len(errors)}")
        sys.exit(1)
    print(f"32 BIT RULES PASSED ({sprites} sprites with hand tuned twins, {files} java files clean)")


if __name__ == "__main__":
    main()
