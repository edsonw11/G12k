"""Self test of the 32 bit big font: a PIL render of every digit and letter at scales 3, 4 and 8 (with the same outline logic
as PixelFont) must stay under the stair corner limit of render_audit, the outline must be uniform on all sides, and the
counters of 3 and 2 must stay open. Runs without any device. Run by scripts/test.sh."""
import os
import sys

from PIL import Image

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import big_font  # noqa: E402
import render_audit  # noqa: E402

DRAW = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "android", "app", "src", "main", "res", "drawable-nodpi")
CHARS = "ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789!?:x+-.`'^~,"
DARK = (30, 24, 28)


def count(img, color):
    return sum(1 for p in img.getdata() if sum(abs(a - b) for a, b in zip(p, color)) < 60)


def main():
    atlas = big_font.build_atlas(Image.open(os.path.join(DRAW, "font.png")))
    errors = []
    for scale in (3, 4, 8):
        for ch in "0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZ?":
            img = big_font.render(atlas, CHARS.index(ch), scale)
            canvas = Image.new("RGB", (max(img.width, 400), max(img.height, 200)), (150, 190, 215))
            canvas.paste(img, (0, 0))
            worst = max(render_audit.stair_corners(canvas).values())
            if worst > render_audit.STAIR_LIMIT:
                errors.append(f"glyph {ch} at scale {scale}: {worst} chained stair corners (limit {render_audit.STAIR_LIMIT})")
    # a uniform outline: the dark pixels must surround the glyph on all four sides, not only down and right
    img = big_font.render(atlas, CHARS.index("E"), 8)
    w, h = img.size
    m = 3 * 6
    for name, box in (("left", (m - 8, m + 40, m - 1, h - m - 40)), ("top", (m + 40, m - 8, w - m - 40, m - 1)),
                      ("right", (w - m + 1, m + 20, w - m + 8, m + 60)), ("bottom", (m + 40, h - m + 1, w - m - 40, h - m + 8))):
        if count(img.crop(box), DARK) == 0:
            errors.append(f"E outline missing on the {name} side")
    # the counters of 3 and 2 stay open: both have background pixels between the strokes
    for ch in "32":
        g = big_font.render(atlas, CHARS.index(ch), 4)
        inner = g.crop((g.width // 2 - 2, 10, g.width // 2 + 2, g.height - 10))
        if count(inner, (150, 190, 215)) < 20:
            errors.append(f"{ch}: the counters are closed")
    for e in errors:
        print("FAIL:", e)
    print("BIG FONT PASSED" if not errors else f"BIG FONT: {len(errors)} problems")
    return 1 if errors else 0


if __name__ == "__main__":
    sys.exit(main())
