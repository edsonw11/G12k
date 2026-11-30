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


def _raw_edges(img):
    """Masks (0 or 255) of the color changes between neighbor columns and between neighbor rows, long lines kept."""
    w, h = img.size
    out = []
    for a, b in ((img.crop((0, 0, w - 1, h)), img.crop((1, 0, w, h))),
                 (img.crop((0, 0, w, h - 1)), img.crop((0, 1, w, h)))):
        d = ImageChops.difference(a, b)
        r, g, bl = d.split()
        m = ImageChops.lighter(ImageChops.lighter(r, g), bl).point(lambda v: 255 if v > THRESHOLD else 0)
        out.append(m)
    return out


def _edges(img):
    """The raw edge masks without the long straight lines."""
    mh, mv = _raw_edges(img)
    return _without_long_lines(mh, True), _without_long_lines(mv, False)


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


STAIR_RUN = 6        # a step is at least this many screen pixels long: the stair of a blown up 5x7 / 20x28 glyph
STAIR_LIMIT = 60     # chained corners in one region (a cell of the grid) above this: a stair stepped big text (smooth text stays under 35)


def _runs(m, n, vertical):
    """255 where the edge goes on for at least n pixels (down for vertical edges, right for horizontal ones)."""
    out = m
    for k in range(1, n):
        out = ImageChops.multiply(out, ImageChops.offset(m, 0, -k) if vertical else ImageChops.offset(m, -k, 0))
    return out


def _grow(m, n, vertical):
    out = m
    for k in range(1, n):
        out = ImageChops.lighter(out, ImageChops.offset(m, 0, k) if vertical else ImageChops.offset(m, k, 0))
    return out


def stair_corners(img):
    """{(col, row): n} chained stair corners per region. A pixelated big letter is made of long straight steps (6 px or more)
    that turn at a right angle again and again, and each corner has another corner one step away on the diagonal. Smooth
    curves have only 1 or 2 px steps, and rectangles have no diagonal partner, so neither is counted."""
    img = img.convert("RGB")
    mh, mv = _raw_edges(img)
    w, h = img.size
    mh, mv = mh.crop((0, 0, w - 1, h - 1)), mv.crop((0, 0, w - 1, h - 1))
    vert = _grow(_runs(mh, STAIR_RUN, True), 3, True)       # long vertical edge segments, a bit grown so they touch the horizontal ones
    horiz = _grow(_runs(mv, STAIR_RUN, False), 3, False)
    corner = ImageChops.multiply(_grow(vert, 3, False), _grow(horiz, 3, True))
    corner = corner.resize(((w - 1) // 4, (h - 1) // 4), Image.BOX).point(lambda v: 255 if v > 0 else 0)  # one dot per corner
    cw, ch = corner.size
    chained = None
    for s in range(2, 9):                                    # 8..32 px at full size
        for dx, dy in ((s, s), (s, -s)):
            both = ImageChops.multiply(corner, ImageChops.offset(corner, dx, dy))
            chained = both if chained is None else ImageChops.lighter(chained, both)
    out = {}
    for r in range(ROWS):
        for c in range(COLS):
            box = (c * cw // COLS, r * ch // ROWS, (c + 1) * cw // COLS, (r + 1) * ch // ROWS)
            out[(c, r)] = chained.crop(box).histogram()[255]
    return out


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


def is_launcher_splash(img):
    """True for the Android app-start splash (a white round icon on a black screen) or a system box over the game: not a game screen.
    A slow emulator shows it for seconds and the audit would read its status bar and icon as a failing render."""
    small = img.convert("RGB").resize((60, 27))
    w, h = small.size
    px = small.load()
    corners = [px[1, 1], px[w - 2, 1], px[1, h - 2], px[w - 2, h - 2]]
    if not all(max(c) < 12 for c in corners):
        return False
    cx0, cx1, cy0, cy1 = w * 2 // 5, w * 3 // 5, h * 2 // 5, h * 3 // 5
    centre = [px[x, y] for x in range(cx0, cx1) for y in range(cy0, cy1)]
    bright = sum(1 for c in centre if min(c) > 200)
    return bright >= len(centre) * 0.3


def verdict(img, offsets, bits, min_edges=150, text_screen=False):
    """A list of problems: 16 bit screens must have everything on the grid, 32 bit screens must not look like a hard pixel grid.
    text_screen: a screen whose big shapes are letters and numbers (the bonus screens): in 32 bits it also fails on big stair stepped glyphs."""
    problems = []
    if bits == 32 and text_screen:
        for (c, r), n in stair_corners(img).items():
            if n > STAIR_LIMIT:
                problems.append(f"region {c},{r}: {n} chained stair corners: big letters or digits are pixelated in 32 bits (use the smooth font)")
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
    for path in [a for a in sys.argv[3:] if a != "--text"]:
        im = Image.open(path)
        reg = regions(im, off)
        print(path, [f"{c},{r}:{u / max(1, a + u):.2f}/{a + u}" for (c, r), (a, u) in reg.items() if a + u >= 200])
        for p in verdict(im, off, bits, text_screen="--text" in sys.argv):
            print("  FAIL", p)
