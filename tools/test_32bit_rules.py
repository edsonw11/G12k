"""Guards the owner rule: switch to 32 BITS and EVERYTHING changes, switch to 16 BITS and everything goes back.

Fails when:
- a sprite in res/drawable-nodpi has no <name>_hd.png twin, or the twin is not exactly 2x;
- a sprite (other than the font) is only a plain upscale instead of the hand tuned hd_art look;
- a sprite has no <name>_hd4.png twin of exactly 4x (the one HdCanvas uses when a sprite is drawn magnified more than 2x);
- the smooth 4x font (font_x4.png) or the 8x big font (font_x8.png) is missing or has the wrong size;
- PixelFont has no HdCanvas branch for big text (scale >= 3), or a screen reads the font atlas / sets its own typeface;
- Java code loads or scales a bitmap outside Renderer.load (such a bitmap would never get its 32 bit twin),
  or draws text without the PixelFont (which switches to the smooth letters on the 32 bit canvas);
- a Java file outside the known drawing helpers calls drawBitmap (sprites must go through Pix.sprite or the Renderer helpers
  so they reach HdCanvas and its twin choice), or builds a Canvas other than the frame canvas.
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


# Files that may call drawBitmap: they all draw on the canvas the game hands them (an HdCanvas in 32 bits).
DRAWERS = {"Pix.java", "Renderer.java", "DriveRenderer.java", "PixelFont.java", "FineArt.java", "SpaceArt.java", "GameView.java", "HdCanvas.java"}
CANVAS_OWNERS = {"GameView.java", "HdCanvas.java"}


def fail(errors, msg):
    errors.append(msg)


def check_twins(errors):
    sys.path.insert(0, HERE)
    import hd_art  # noqa: E402
    art = hd_art.build_hd_sprites()
    names = sorted(f[:-4] for f in os.listdir(DRAW) if f.endswith(".png") and not f.endswith("_hd.png") and not f.endswith("_hd4.png") and f not in ("font_x4.png", "font_x8.png"))
    for n in names:
        twin = os.path.join(DRAW, n + "_hd.png")
        if not os.path.exists(twin):
            fail(errors, f"{n}: no 32 bit twin {n}_hd.png")
            continue
        a, b = Image.open(os.path.join(DRAW, n + ".png")), Image.open(twin)
        if b.size != (a.width * 2, a.height * 2):
            fail(errors, f"{n}: twin is {b.size}, expected {(a.width * 2, a.height * 2)}")
        if n != "font":
            t4 = os.path.join(DRAW, n + "_hd4.png")
            if not os.path.exists(t4):
                fail(errors, f"{n}: no 4x twin {n}_hd4.png (magnified sprites would show big square pixels)")
            else:
                c = Image.open(t4)
                if c.size != (a.width * 4, a.height * 4):
                    fail(errors, f"{n}: 4x twin is {c.size}, expected {(a.width * 4, a.height * 4)}")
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
    x8 = os.path.join(DRAW, "font_x8.png")
    if not os.path.exists(x8):
        fail(errors, "font_x8.png missing: big 32 bit letters would be stair stepped (run tools/gen_hd.py)")
    elif os.path.exists(font):
        a, b = Image.open(font), Image.open(x8)
        if b.size != (a.width // 6 * 48, 56):
            fail(errors, f"font_x8.png is {b.size}, expected {(a.width // 6 * 48, 56)}")
    return len(names)


def check_big_text(errors):
    """Big text (scale 3 and up) must reach the smooth 8x outline atlas on the 32 bit canvas, and no screen may bypass PixelFont."""
    pf = open(os.path.join(SRC, "PixelFont.java"), encoding="utf-8").read()
    if not re.search(r"scale\s*>=\s*BIG_SCALE\s*&&\s*c instanceof HdCanvas", pf) or "big," not in pf:
        fail(errors, "PixelFont.java: the glyph draw has no HdCanvas branch for big scales (scale >= BIG_SCALE) using the 8x atlas")
    m = re.search(r"BIG_SCALE\s*=\s*(\d+)", pf)
    if not m or int(m.group(1)) > 3:
        fail(errors, "PixelFont.BIG_SCALE must be 3 or less: scale 3 text would be drawn with the stair stepped 4x atlas")
    rd = open(os.path.join(SRC, "Renderer.java"), encoding="utf-8").read()
    if "font_x8" not in rd or not re.search(r"new PixelFont\([^;]*bigFont", rd):
        fail(errors, "Renderer.java does not hand the 8x big font to PixelFont")
    for f in sorted(os.listdir(SRC)):
        if not f.endswith(".java") or f in ("PixelFont.java", "Renderer.java", "FontOrder.java"):
            continue
        text = open(os.path.join(SRC, f), encoding="utf-8").read()
        if re.search(r"FontOrder|R\.drawable\.font|new\s+PixelFont\(", text):
            fail(errors, f"{f}: reads the font atlas or builds a PixelFont itself: draw text with Pix.text / PixelFont so big letters stay smooth in 32 bits")
        if re.search(r"Paint\.(?:set)?Typeface|setTextSize|setTypeface", text):
            fail(errors, f"{f}: sets its own typeface or text size: it would bypass the smooth PixelFont path")


def check_keep(errors):
    """The release build shrinks resources: the twins are loaded by name, so keep.xml must keep both the 2x and the 4x ones."""
    keep = os.path.join(ROOT, "android", "app", "src", "main", "res", "raw", "keep.xml")
    text = open(keep, encoding="utf-8").read() if os.path.exists(keep) else ""
    for pattern in ("@drawable/*_hd", "@drawable/*_hd4"):
        if not re.search(re.escape(pattern) + r"(,|\")", text):
            fail(errors, f"res/raw/keep.xml does not keep {pattern}: the release build would drop those twins and the 32 bit look would fall back to 16 bit blocks")


def check_code(errors):
    files = sorted(f for f in os.listdir(SRC) if f.endswith(".java"))
    for f in files:
        text = open(os.path.join(SRC, f), encoding="utf-8").read()
        if f not in LOADERS and "decodeResource" in text:
            fail(errors, f"{f}: decodes a bitmap itself: use Renderer.load so it gets its 32 bit twin")
        if f not in DRAWERS and re.search(r"\.drawBitmap\(", text):
            fail(errors, f"{f}: calls drawBitmap itself: draw sprites with Pix.sprite so HdCanvas swaps in the right twin")
        if f not in CANVAS_OWNERS and re.search(r"new\s+Canvas\(", text):
            fail(errors, f"{f}: builds its own Canvas: it would not be an HdCanvas, so no 32 bit twins")
        if f in ("GameView.java",):
            continue  # the frame buffer itself
        for rx, why in FORBIDDEN:
            if rx.search(text):
                fail(errors, f"{f}: {why}")
    return len(files)


def main():
    errors = []
    sprites = check_twins(errors)
    check_keep(errors)
    check_big_text(errors)
    files = check_code(errors)
    for e in errors:
        print("FAIL " + e)
    if errors:
        print(f"32 BIT RULES FAILED: {len(errors)}")
        sys.exit(1)
    print(f"32 BIT RULES PASSED ({sprites} sprites with hand tuned twins, {files} java files clean)")


if __name__ == "__main__":
    main()
