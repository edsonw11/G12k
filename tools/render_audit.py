"""Measures whether a screenshot looks like 16 bits (hard pixel grid) or 32 bits (smooth), region by region.

The game draws 1 virtual pixel as 6 screen pixels (2400x1080 landscape). In 16 bits every color change sits on that 6 px grid.
In 32 bits sprites, text and shapes are drawn finer, so many color changes fall between the grid lines.
For each region of a grid we count the color changes on the grid (A) and off the grid (U).
No numpy: only PIL, so it runs anywhere the other tools run.
"""
from PIL import Image, ImageChops

CELL = 6
THRESHOLD = 24
COLS, ROWS = 8, 4


def _edges(img):
    """Masks (0 or 255) of the color changes between neighbor columns and between neighbor rows."""
    w, h = img.size
    out = []
    for a, b in ((img.crop((0, 0, w - 1, h)), img.crop((1, 0, w, h))),
                 (img.crop((0, 0, w, h - 1)), img.crop((0, 1, w, h)))):
        d = ImageChops.difference(a, b)
        r, g, bl = d.split()
        m = ImageChops.lighter(ImageChops.lighter(r, g), bl).point(lambda v: 255 if v > THRESHOLD else 0)
        out.append(_without_long_lines(m, vertical_run=len(out) == 0))
    return out


def _without_long_lines(m, vertical_run, step=14):
    """Drops the long straight lines (panel borders, wallpaper stripes, bars): only the short stair steps of pixel art and the
    curves of smooth art are left, because those are what tell 16 bits and 32 bits apart."""
    def at(k):
        return ImageChops.offset(m, 0, k * step) if vertical_run else ImageChops.offset(m, k * step, 0)
    long_run = None
    for ks in ((0, 1, 2), (-1, 0, 1), (-2, -1, 0)):
        window = m
        for k in ks:
            if k:
                window = ImageChops.multiply(window, at(k))
        long_run = window if long_run is None else ImageChops.lighter(long_run, window)
    return ImageChops.subtract(m, long_run)


def _stripes(size, offset, vertical_lines):
    """255 where a change would sit on the grid. vertical_lines: the changes between columns (x), else between rows (y)."""
    w, h = size
    n = w if vertical_lines else h
    row = bytes(255 if (i + offset) % CELL == CELL - 1 else 0 for i in range(n))
    if vertical_lines:
        return Image.frombytes("L", (w, 1), row).resize((w, h), Image.NEAREST)
    return Image.frombytes("L", (1, h), row).resize((w, h), Image.NEAREST)


def calibrate(img):
    """The grid offsets (x, y) of a 16 bit screenshot: the ones where most changes are on the grid."""
    mh, mv = _edges(img.convert("RGB"))
    best = []
    for m, vertical in ((mh, True), (mv, False)):
        scores = []
        for off in range(CELL):
            on = ImageChops.multiply(m, _stripes(m.size, off, vertical)).histogram()[255]
            scores.append((on, off))
        best.append(max(scores)[1])
    return best[0], best[1]


def regions(img, offsets):
    """{(col, row): (A, U)} for every region of the screenshot."""
    img = img.convert("RGB")
    mh, mv = _edges(img)
    ox, oy = offsets
    parts = []
    for m, vertical, off in ((mh, True, ox), (mv, False, oy)):
        s = _stripes(m.size, off, vertical)
        on = ImageChops.multiply(m, s)
        parts.append((on, ImageChops.subtract(m, on)))
    w, h = img.size
    out = {}
    for r in range(ROWS):
        for c in range(COLS):
            box = (c * w // COLS, r * h // ROWS, (c + 1) * w // COLS - 1, (r + 1) * h // ROWS - 1)
            a = sum(p[0].crop(box).histogram()[255] for p in parts)
            u = sum(p[1].crop(box).histogram()[255] for p in parts)
            out[(c, r)] = (a, u)
    return out


def verdict(img, offsets, bits, min_edges=150):
    """A list of problems: 16 bit screens must have everything on the grid, 32 bit screens must not look like a hard pixel grid."""
    problems = []
    for (c, r), (a, u) in regions(img, offsets).items():
        n = a + u
        if n < min_edges:
            continue
        smooth = u / n
        if bits == 16 and smooth > 0.06:
            problems.append(f"region {c},{r}: {smooth:.0%} of the edges are off the pixel grid in 16 bits")
        if bits == 32 and smooth < 0.08 and n >= 2 * min_edges:
            problems.append(f"region {c},{r}: only {smooth:.0%} of the edges are smooth in 32 bits (looks 16 bit)")
    return problems


if __name__ == "__main__":
    import sys
    bits, ref = int(sys.argv[1]), sys.argv[2]
    off = calibrate(Image.open(ref))
    print("offsets", off)
    for path in sys.argv[3:]:
        im = Image.open(path)
        reg = regions(im, off)
        print(path, [f"{c},{r}:{u / max(1, a + u):.2f}/{a + u}" for (c, r), (a, u) in reg.items() if a + u >= 200])
        for p in verdict(im, off, bits):
            print("  FAIL", p)
