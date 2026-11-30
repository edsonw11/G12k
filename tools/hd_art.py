"""Hand tuned "32 BITS" art: SNES style versions of the most visible sprites.

build_hd_sprites() returns {name: PIL image}, each exactly 2x the size of the
gen_assets sprite with the same name, alpha only 0 or 255.

Look (clean 16 bit cartoon): thick 2 px dark brown outlines tinted by the
material next to them, bright base colours with ONE soft shade and a small
highlight per material, round faces with dot eyes (white glint), a small
smile, rosy cheeks, hair as big soft shapes with one sheen streak.

Two techniques:
  * stylize(): pixel art sprites (people, animals, coin, heart, star, fruit).
    The source map is scaled with Scale2x (rounded corners, 2 px outlines),
    then every colour region gets its shade, highlight and face details.
  * Canvas: vehicles are redrawn from their polygons at 4x supersampling and
    averaged down, so curves are smooth (colours blend, alpha stays 0/255).
"""
import os
import sys
from collections import Counter, deque

from PIL import Image, ImageChops, ImageDraw

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import gen_assets  # noqa: E402
from hd_upscale import _scale2x  # noqa: E402

K = (43, 29, 26)
CLEAR = (0, 0, 0, 0)
EYE = (38, 24, 36)
MOUTH = (150, 52, 62)
BLUSH = (240, 112, 122)
WHITE = (255, 255, 255)


# ------------------------------------------------------------------ colour helpers
def mix(a, b, t):
    return tuple(round(a[i] + (b[i] - a[i]) * t) for i in range(3))


def shade_of(c, warm=False):
    """One soft shade: darker, nudged to a cool purple (skin: warm red)."""
    if warm:
        return (round(c[0] * 0.90), round(c[1] * 0.74), round(c[2] * 0.72))
    return (round(c[0] * 0.76), round(c[1] * 0.78), round(min(255, c[2] * 0.90 + 8)))


def light_of(c):
    return mix(c, (255, 250, 226), 0.42)


def deep_of(c):
    return (round(c[0] * 0.38 + 14), round(c[1] * 0.36 + 8), round(c[2] * 0.42 + 14))


# ------------------------------------------------------------------ pixel art stylizer
def _components(cells, w, h, conn8):
    """cells: set of (x, y). Returns a list of sets (connected components)."""
    steps = [(1, 0), (-1, 0), (0, 1), (0, -1)]
    if conn8:
        steps += [(1, 1), (1, -1), (-1, 1), (-1, -1)]
    seen, comps = set(), []
    for c in cells:
        if c in seen:
            continue
        comp, dq = {c}, deque([c])
        seen.add(c)
        while dq:
            x, y = dq.popleft()
            for dx, dy in steps:
                n = (x + dx, y + dy)
                if n in cells and n not in seen:
                    seen.add(n)
                    comp.add(n)
                    dq.append(n)
        comps.append(comp)
    return comps


def stylize(src, skin=(), hair=(), cheeks=True, sheen=True, eyes=True):
    """Return the 2x SNES style version of a pixel art sprite."""
    src = src.convert("RGBA")
    w, h = src.size
    W, H = w * 2, h * 2
    px = [p if p[3] > 0 else CLEAR for p in src.getdata()]
    big = _scale2x(px, w, h)
    skin, hair = set(skin), set(hair)

    def idx(x, y):
        return y * W + x

    def inside(x, y):
        return 0 <= x < W and 0 <= y < H

    def col(x, y):
        return big[idx(x, y)] if inside(x, y) else CLEAR

    kind = [0] * (W * H)  # 0 clear, 1 outline, 2 fill
    for i, p in enumerate(big):
        if p[3] == 0:
            kind[i] = 0
        elif p[:3] == K:
            kind[i] = 1
        else:
            kind[i] = 2

    # --- facial features: small isolated dark blobs (eyes, mouth)
    outline_cells = {(i % W, i // W) for i, k in enumerate(kind) if k == 1}
    features = []
    for comp in _components(outline_cells, W, H, False):
        xs = [c[0] for c in comp]
        ys = [c[1] for c in comp]
        if len(comp) > 12 or max(xs) - min(xs) > 3 or max(ys) - min(ys) > 3:
            continue
        ring = {(x + dx, y + dy) for x, y in comp for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1))} - comp
        if all(inside(*c) and kind[idx(*c)] == 2 for c in ring):
            features.append(comp)
    lipcol = {}
    lips = {gen_assets.LIPS_W, gen_assets.LIPS_M}
    lip_cells = {(i % W, i // W) for i, p in enumerate(big) if p[3] and p[:3] in lips}
    for comp in _components(lip_cells, W, H, False):
        features.append(comp)
        lipcol[id(comp)] = mix(next(big[idx(*c)] for c in comp)[:3], MOUTH, 0.5)
    work = list(big)
    feature_cells = set()
    for comp in features:
        around = Counter()
        for x, y in comp:
            for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                if inside(x + dx, y + dy) and kind[idx(x + dx, y + dy)] == 2 and (x + dx, y + dy) not in comp:
                    around[big[idx(x + dx, y + dy)]] += 1
        if not around:
            continue
        fill = around.most_common(1)[0][0]
        for x, y in comp:
            work[idx(x, y)] = fill
            kind[idx(x, y)] = 2
            feature_cells.add((x, y))

    # --- colour regions (4 connected, same colour)
    label = [-1] * (W * H)
    regions = []
    for y in range(H):
        for x in range(W):
            i = idx(x, y)
            if kind[i] != 2 or label[i] >= 0:
                continue
            rid = len(regions)
            cells, dq = [], deque([(x, y)])
            label[i] = rid
            while dq:
                cx, cy = dq.popleft()
                cells.append((cx, cy))
                for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                    nx, ny = cx + dx, cy + dy
                    if inside(nx, ny):
                        j = idx(nx, ny)
                        if kind[j] == 2 and label[j] < 0 and work[j] == work[i]:
                            label[j] = rid
                            dq.append((nx, ny))
            regions.append(cells)

    def run(x, y, dx, dy, cap=12):
        n, rid = 0, label[idx(x, y)]
        while n < cap:
            nx, ny = x + dx * (n + 1), y + dy * (n + 1)
            if not inside(nx, ny) or label[idx(nx, ny)] != rid:
                break
            n += 1
        return n + 1  # distance (in pixels) to the first pixel of another region

    out = [None] * (W * H)
    spot = {}
    for rid, cells in enumerate(regions):
        base = work[idx(*cells[0])][:3]
        is_skin = base in skin
        is_hair = base in hair
        sh, li = shade_of(base, is_skin), light_of(base)
        for x, y in cells:
            du, dd = run(x, y, 0, -1), run(x, y, 0, 1)
            dl, dr = run(x, y, -1, 0), run(x, y, 1, 0)
            vert, horiz = du + dd - 1, dl + dr - 1
            tv = 1 if vert < 9 else 2
            th = 1 if horiz < 9 else 2
            shaded = (dd <= tv and vert >= 5) or (dr <= th and horiz >= 5)
            if is_skin and not shaded:
                for k in (1, 2):
                    if inside(x, y - k) and work[idx(x, y - k)][:3] in hair and kind[idx(x, y - k)] == 2:
                        shaded = True
            out[idx(x, y)] = sh if shaded else base
            spot[(x, y)] = (du, dl, shaded)
        # highlight: small spot near the top left, a sheen streak on hair
        if len(cells) >= 10 and not is_skin or len(cells) >= 40:
            cand = [c for c in cells if spot[c][0] >= 2 and spot[c][1] >= 2 and not spot[c][2]]
            if not cand:
                cand = [c for c in cells if not spot[c][2] and spot[c][0] >= 2]
            if cand:
                px0, py0 = min(cand, key=lambda c: c[0] * 1.0 + c[1] * 1.5)
                streak = [(px0, py0), (px0 + 1, py0)]
                if is_hair and sheen:
                    span = max(3, min(7, int((max(c[0] for c in cells) - min(c[0] for c in cells)) * 0.4)))
                    streak = [(px0 + i, py0) for i in range(span)] + [(px0 + i, py0 + 1) for i in range(1, span - 2)]
                lc = light_of(base) if sum(base) < 720 else (255, 255, 255)
                for sx, sy in streak:
                    if inside(sx, sy) and label[idx(sx, sy)] == rid and not spot[(sx, sy)][2]:
                        out[idx(sx, sy)] = lc

    # --- faces: dot eyes with a glint, small smile, rosy cheeks
    if eyes:
        for comp in features:
            xs = [c[0] for c in comp]
            ys = [c[1] for c in comp]
            x0, x1, y0, y1 = min(xs), max(xs), min(ys), max(ys)
            tall = (y1 - y0) >= (x1 - x0) and id(comp) not in lipcol
            if tall:
                keep = [c for c in comp if (y1 - y0 < 3 or c[1] < y1)]  # dot eye: drop the last row of tall ones
                for c in comp:
                    out[idx(*c)] = EYE if c in keep else out[idx(*c)]
                out[idx(x0, y0)] = WHITE
                if cheeks and base_is_skin(work, big, comp, skin, idx, inside):
                    for cy in (y1 + 1, y1 + 2):
                        for cx in (x0 - 3, x0 - 2, x0 - 1):
                            if inside(cx, cy) and kind[idx(cx, cy)] == 2 and work[idx(cx, cy)][:3] in skin \
                                    and (cx, cy) not in feature_cells:
                                out[idx(cx, cy)] = mix(work[idx(cx, cy)][:3], BLUSH, 0.62)
            else:
                mouth_color = lipcol.get(id(comp), MOUTH)
                # small smile: the corners go up, the middle sits low
                if x1 - x0 >= 2:
                    cells = [(x, y1) for x in range(x0 + 1, x1)] + [(x0, y0), (x1, y0)]
                else:
                    cells = [(x, y) for x, y in comp]
                for c in cells:
                    out[idx(*c)] = mouth_color
    else:
        for comp in features:
            for c in comp:
                out[idx(*c)] = EYE

    # --- outlines tinted by the material they touch
    for i, k in enumerate(kind):
        if k == 1:
            x, y = i % W, i // W
            neigh = []
            for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1), (1, 1), (-1, -1), (1, -1), (-1, 1)):
                if inside(x + dx, y + dy) and kind[idx(x + dx, y + dy)] == 2:
                    neigh.append(work[idx(x + dx, y + dy)][:3])
            if neigh:
                c = Counter(neigh).most_common(1)[0][0]
                out[i] = mix(K, deep_of(c), 0.45)
            else:
                out[i] = K
    # --- inner anti aliasing: a fill pixel boxed in by two outline pixels at a corner
    final = list(out)
    for y in range(H):
        for x in range(W):
            i = idx(x, y)
            if kind[i] != 2:
                continue
            for a, b in (((0, -1), (-1, 0)), ((0, -1), (1, 0)), ((0, 1), (-1, 0)), ((0, 1), (1, 0))):
                p1, p2 = (x + a[0], y + a[1]), (x + b[0], y + b[1])
                if inside(*p1) and inside(*p2) and kind[idx(*p1)] == 1 and kind[idx(*p2)] == 1 \
                        and (x, y) not in feature_cells:
                    final[i] = mix(out[i], out[idx(*p1)], 0.5)
                    break

    img = Image.new("RGBA", (W, H), CLEAR)
    img.putdata([(*final[i], 255) if kind[i] else CLEAR for i in range(W * H)])
    return img


def base_is_skin(work, big, comp, skin, idx, inside):
    c = next(iter(comp))
    return work[idx(*c)][:3] in skin


# ------------------------------------------------------------------ vehicles: supersampled drawing
SS = 4  # supersampling factor


def _rgba(c):
    return tuple(c) + (255,)


class Canvas:
    """Draws in final (2x) pixel units at SS times the resolution, then averages down."""

    def __init__(self, w, h):
        self.w, self.h = w, h
        self.im = Image.new("RGBA", (w * SS, h * SS), CLEAR)
        self.d = ImageDraw.Draw(self.im)

    def _pts(self, pts):
        return [(x * SS, y * SS) for x, y in pts]

    def poly(self, pts, fill, outline=None, width=2):
        self.d.polygon(self._pts(pts), fill=_rgba(fill))
        if outline:
            loop = self._pts(list(pts) + [pts[0], pts[1]])
            self.d.line(loop, fill=_rgba(outline), width=round(width * SS), joint="curve")

    def rect(self, x0, y0, x1, y1, fill, outline=None, width=2):
        self.poly([(x0, y0), (x1, y0), (x1, y1), (x0, y1)], fill, outline, width)

    def rrect(self, x0, y0, x1, y1, r, fill, outline=None, width=2):
        box = [x0 * SS, y0 * SS, x1 * SS, y1 * SS]
        if outline:
            o = width * SS / 2
            self.d.rounded_rectangle([box[0] - o, box[1] - o, box[2] + o, box[3] + o], radius=r * SS + o, fill=_rgba(outline))
            self.d.rounded_rectangle([box[0] + o, box[1] + o, box[2] - o, box[3] - o], radius=max(0, r * SS - o), fill=_rgba(fill))
        else:
            self.d.rounded_rectangle(box, radius=r * SS, fill=_rgba(fill))

    def ellipse(self, x0, y0, x1, y1, fill, outline=None, width=2):
        box = [x0 * SS, y0 * SS, x1 * SS, y1 * SS]
        if outline:
            o = width * SS / 2
            self.d.ellipse([box[0] - o, box[1] - o, box[2] + o, box[3] + o], fill=_rgba(outline))
            self.d.ellipse([box[0] + o, box[1] + o, box[2] - o, box[3] - o], fill=_rgba(fill))
        else:
            self.d.ellipse(box, fill=_rgba(fill))

    def circle(self, cx, cy, r, fill, outline=None, width=2):
        self.ellipse(cx - r, cy - r, cx + r, cy + r, fill, outline, width)

    def line(self, pts, fill, width=2):
        self.d.line(self._pts(pts), fill=_rgba(fill), width=round(width * SS), joint="curve")

    def clipped(self, mask_draw):
        """Return a layer; whatever is drawn on it only shows inside the shape mask_draw draws."""
        return _Layer(self, mask_draw)

    def finish_soft(self):
        """Like finish(), but keeps the soft (anti-aliased) alpha: for the 4x twins, which are drawn magnified and bilinear filtered."""
        return self.im.convert("RGBa").resize((self.w, self.h), Image.BOX).convert("RGBA")

    def finish(self):
        small = self.im.convert("RGBa").resize((self.w, self.h), Image.BOX).convert("RGBA")
        px = [(r, g, b, 255) if a >= 128 else CLEAR for r, g, b, a in small.getdata()]
        small.putdata(px)
        return small


class _Layer(Canvas):
    def __init__(self, parent, mask_draw):
        self.parent = parent
        self.w, self.h = parent.w, parent.h
        self.im = Image.new("RGBA", parent.im.size, CLEAR)
        self.d = ImageDraw.Draw(self.im)
        mask = Image.new("L", parent.im.size, 0)
        mask_draw(ImageDraw.Draw(mask), SS)
        self.mask = mask

    def __enter__(self):
        return self

    def __exit__(self, *exc):
        alpha = ImageChops.multiply(self.im.getchannel("A"), self.mask)
        self.im.putalpha(alpha)
        self.parent.im.alpha_composite(self.im)


def clip_poly(pts):
    return lambda d, s: d.polygon([(x * s, y * s) for x, y in pts], fill=255)


def clip_ellipse(x0, y0, x1, y1):
    return lambda d, s: d.ellipse([x0 * s, y0 * s, x1 * s, y1 * s], fill=255)


def clip_rect(x0, y0, x1, y1):
    return clip_poly([(x0, y0), (x1, y0), (x1, y1), (x0, y1)])


GLASS_BASE, GLASS_GLINT = (52, 70, 100), (132, 168, 214)
TIRE, TIRE_LIGHT = (38, 34, 44), (84, 80, 98)
RIM, RIM_LIGHT, RIM_DARK = (200, 208, 222), (244, 248, 255), (132, 142, 162)


def wheel(cv, cx, cy, r):
    """Round wheel: dark tire with a glint, silver hubcap with a bright spot."""
    cv.circle(cx, cy, r, TIRE, K, 2)
    cv.line([(cx - r * 0.62, cy - r * 0.45), (cx - r * 0.3, cy - r * 0.72)], TIRE_LIGHT, 1.6)
    h = r * 0.52
    cv.circle(cx, cy, h, RIM_DARK)
    cv.circle(cx - 0.3, cy - 0.3, h * 0.78, RIM)
    cv.circle(cx, cy, h * 0.28, RIM_DARK)
    cv.circle(cx - h * 0.42, cy - h * 0.42, max(1.0, h * 0.2), RIM_LIGHT)


def wheel_rect(cv, x0, y0, x1, y1):
    """A wheel seen from behind: rounded dark block with a light edge."""
    cv.rrect(x0, y0, x1, y1, 3, TIRE, K, 2)
    cv.line([(x0 + 3, y0 + 2.5), (x0 + 3, y1 - 3)], TIRE_LIGHT, 1.6)


def _q(k=1.4):
    return lambda x, y: ((x * k + 1) * 2, (y * k + 1) * 2)


def truck_side(size):
    cv = Canvas(*size)
    T = _q()
    P = lambda pts: [T(x, y) for x, y in pts]
    body = P([(1, 8), (30, 2), (59, 12), (59, 19), (1, 19)])
    steel, steel_shade, steel_light = (206, 214, 226), (150, 162, 182), (250, 252, 255)
    cv.poly(body, steel, K, 2)
    with cv.clipped(clip_poly(body)) as ly:
        ly.poly(P([(0, 14.2), (60, 14.2), (60, 20), (0, 20)]), steel_shade)
        ly.line(P([(2.2, 9.2), (30, 3.4), (57.5, 12.6)]), steel_light, 2.2)
        ly.line(P([(2, 14.2), (58, 14.2)]), (118, 128, 150), 1.4)
        ly.poly(P([(46, 9.6), (58, 12.6), (58, 14), (46, 14)]), (178, 190, 208))
    for cx in (12, 47):
        cv.poly(P([(cx - 7, 19.8), (cx - 5, 13.5), (cx + 5, 13.5), (cx + 7, 19.8)]), (34, 32, 42), K, 2)
    glass = P([(18, 6), (30, 3.2), (47, 8.2), (47, 9.6), (18, 9.6)])
    cv.poly(glass, GLASS_BASE, K, 1.6)
    with cv.clipped(clip_poly(glass)) as ly:
        ly.line(P([(20, 9.6), (25, 5.2)]), GLASS_GLINT, 2.6)
        ly.line(P([(26, 9.6), (29.5, 6.2)]), GLASS_GLINT, 1.6)
        ly.line(P([(36, 9.6), (41, 6.2)]), GLASS_GLINT, 2.2)
    cv.line(P([(31, 3.4), (31, 9.4)]), (140, 150, 168), 2)
    cv.line(P([(55, 11.2), (58.6, 12.2)]), (255, 250, 200), 3.2)
    cv.line(P([(55.5, 11.3), (57.5, 11.8)]), (255, 255, 255), 1.2)
    cv.line(P([(1.6, 9.2), (1.6, 12.2)]), (255, 56, 70), 3.2)
    for cx in (12, 47):
        x, y = T(cx, 20)
        wheel(cv, x, y, 14.4)
    return cv.finish()


def fusca_side(size):
    cv = Canvas(*size)
    g, g_shade, g_light = (172, 220, 124), (122, 172, 88), (232, 250, 196)
    glass = (196, 234, 252)
    cabin = (20, 0, 100, 68)
    cv.ellipse(*cabin, g, K, 2)
    with cv.clipped(clip_ellipse(*cabin)) as ly:
        ly.ellipse(26, 4, 94, 40, g_light)
        ly.ellipse(24, 8, 100, 62, g)
    cv.rrect(2, 32, 126, 54, 5, g, K, 2)
    with cv.clipped(lambda d, s: d.rounded_rectangle([2 * s, 32 * s, 126 * s, 54 * s], radius=5 * s, fill=255)) as ly:
        ly.rect(0, 44, 128, 55, g_shade)
        ly.line([(6, 36.5), (118, 36.5)], g_light, 2)
        ly.line([(6, 43), (120, 43)], (96, 144, 70), 1.4)
        ly.rect(0, 32, 128, 33, K)
    cv.rect(23, 33, 99, 52, g)
    cv.line([(24, 33), (98, 33)], (86, 130, 62), 1.6)
    cv.rect(23, 34, 99, 36, g_light)
    cv.rect(23, 44, 99, 52, g_shade)
    cv.line([(6, 48), (122, 48)], (96, 144, 70), 1.4)
    for pts, glints in (([(36, 10), (58, 6), (58, 30), (28, 30)], [[(34, 29), (44, 12)]]),
                        ([(64, 6), (84, 12), (92, 30), (64, 30)], [[(68, 29), (76, 14)]])):
        cv.poly(pts, glass, K, 2)
        with cv.clipped(clip_poly(pts)) as ly:
            ly.poly([(pts[0][0] + 4, pts[2][1] - 2), (pts[2][0], pts[2][1] - 2), (pts[2][0], pts[2][1]),
                     (pts[0][0], pts[2][1])], (150, 204, 230))
            for gl in glints:
                ly.line(gl, (255, 255, 255), 2.4)
    cv.rect(8, 35, 11, 41, (255, 70, 70), K, 1.4)
    cv.circle(118, 36, 6, (255, 244, 168), K, 2)
    cv.circle(116.5, 34.5, 1.8, (255, 255, 255))
    cv.line([(4, 52), (124, 52)], (206, 210, 220), 1.6)
    for cx in (28, 100):
        cv.ellipse(cx - 16, 44, cx + 16, 66, TIRE, K, 2)
        cv.line([(cx - 12, 52), (cx - 6, 47)], TIRE_LIGHT, 1.8)
        cv.ellipse(cx - 8, 50, cx + 8, 62, RIM_DARK)
        cv.ellipse(cx - 7.4, 50.4, cx + 6.8, 60.8, RIM)
        cv.ellipse(cx - 2.4, 54.4, cx + 2.4, 58.6, RIM_DARK)
        cv.circle(cx - 4, 52.8, 1.2, RIM_LIGHT)
    return cv.finish()


def jeep_side(size):
    cv = Canvas(*size)
    g, g_shade, g_light = (88, 168, 66), (58, 116, 50), (156, 220, 112)
    cv.line([(40, 8), (60, 8), (68, 28)], (50, 48, 56), 4)
    cv.line([(40, 7), (60, 7)], (110, 108, 120), 1.4)
    body = [(4, 28), (80, 28), (92, 36), (126, 36), (126, 56), (4, 56)]
    cv.poly(body, g, K, 2)
    with cv.clipped(clip_poly(body)) as ly:
        ly.rect(0, 48, 130, 60, g_shade)
        ly.line([(8, 30.6), (78, 30.6)], g_light, 2)
        ly.line([(94, 38.2), (124, 38.2)], g_light, 2)
        ly.line([(46, 32), (46, 47)], g_shade, 1.6)
        ly.line([(46, 47), (74, 47)], g_shade, 1.6)
        ly.rect(6, 44, 12, 47, g_light)
        ly.rect(120, 38, 128, 56, (150, 156, 168))
    cv.rect(52, 36, 58, 38.4, (200, 224, 200))
    wind = [(80, 28), (88, 12), (92, 12), (92, 36)]
    cv.poly(wind, (176, 226, 252), K, 2)
    with cv.clipped(clip_poly(wind)) as ly:
        ly.line([(84, 26), (89, 15)], (255, 255, 255), 1.8)
        ly.poly([(86, 32), (92, 30), (92, 36), (86, 36)], (132, 188, 224))
    cv.ellipse(0, 30, 16, 50, (34, 32, 38), K, 2)
    cv.ellipse(3, 33, 11, 47, (62, 60, 70))
    cv.circle(7, 40, 2.4, RIM_DARK)
    cv.rect(120, 38, 126, 42, (255, 246, 170), K, 1.6)
    cv.line([(122, 39.6), (125, 39.6)], (255, 255, 255), 1.2)
    for cx in (28, 104):
        cv.ellipse(cx - 14, 42, cx + 14, 70, TIRE, K, 2)
        cv.line([(cx - 10, 50), (cx - 6, 46)], TIRE_LIGHT, 2)
        cv.circle(cx, 56, 6.6, RIM_DARK)
        cv.circle(cx - 0.5, 55.5, 5.4, RIM)
        cv.circle(cx, 56, 2, RIM_DARK)
        cv.circle(cx - 2.4, 53.4, 1.2, RIM_LIGHT)
    return cv.finish()


def truck_rear(size):
    cv = Canvas(*size)
    steel, steel_shade, steel_light = (206, 214, 226), (150, 162, 182), (250, 252, 255)
    wheel_rect(cv, 6, 46, 20, 63)
    wheel_rect(cv, 70, 46, 84, 63)
    body = [(22, 2), (68, 2), (88, 24), (88, 52), (2, 52), (2, 24)]
    cv.poly(body, steel, K, 2)
    with cv.clipped(clip_poly(body)) as ly:
        ly.rect(0, 40, 92, 54, steel_shade)
        ly.line([(24, 4.4), (66, 4.4)], steel_light, 2)
        ly.line([(4, 24), (24, 4.6)], steel_light, 2)
        ly.rect(2, 36, 88, 39, (178, 190, 208))
    glass = [(26, 6), (64, 6), (78, 20), (12, 20)]
    cv.poly(glass, GLASS_BASE, K, 1.6)
    with cv.clipped(clip_poly(glass)) as ly:
        ly.line([(20, 20), (32, 6)], GLASS_GLINT, 3)
        ly.line([(36, 20), (42, 8)], GLASS_GLINT, 1.6)
        ly.rect(0, 17, 92, 21, (36, 50, 76))
    cv.rect(4, 26, 86, 29, (255, 64, 82))
    cv.rect(4, 26, 86, 27.2, (255, 150, 160))
    cv.rect(35, 34, 55, 38, (230, 234, 242), (60, 66, 80), 1.2)
    cv.line([(4, 41), (86, 41)], (118, 128, 150), 1.4)
    return cv.finish()


def fusca_rear(size):
    cv = Canvas(*size)
    g, g_shade, g_light = (172, 220, 124), (122, 172, 88), (232, 250, 196)
    wheel_rect(cv, 6, 48, 22, 63)
    wheel_rect(cv, 56, 48, 72, 63)
    shell = (8, 0, 71, 60)
    cv.ellipse(*shell, g, K, 2)
    with cv.clipped(clip_ellipse(*shell)) as ly:
        ly.ellipse(14, 4, 60, 22, g_light)
        ly.ellipse(12, 7, 66, 54, g)
    cv.rrect(0, 28, 79, 52, 5, g, K, 2)
    with cv.clipped(lambda d, s: d.rounded_rectangle([0, 28 * s, 79 * s, 52 * s], radius=5 * s, fill=255)) as ly:
        ly.rect(0, 42, 80, 53, g_shade)
        ly.line([(6, 31), (73, 31)], g_light, 2)
    cv.rect(11, 29, 68, 50, g)
    cv.rect(11, 29, 68, 31.4, g_light)
    cv.rect(11, 42, 68, 50, g_shade)
    cv.ellipse(22, 6, 56, 26, (196, 234, 252), K, 2)
    with cv.clipped(clip_ellipse(22, 6, 56, 26)) as ly:
        ly.line([(28, 22), (36, 10)], (255, 255, 255), 2.4)
        ly.rect(20, 20, 58, 27, (150, 204, 230))
    for x0 in (4, 66):
        cv.rect(x0, 34, x0 + 10, 42, (255, 70, 60), K, 2)
        cv.rect(x0 + 2, 35.4, x0 + 5, 37, (255, 168, 150))
    cv.rect(28, 38, 51, 46, (108, 158, 80), (84, 126, 62), 1.4)
    for x in (31, 35, 39, 43, 47):
        cv.line([(x, 40), (x, 44.5)], (84, 126, 62), 1.2)
    cv.line([(3, 49.4), (76, 49.4)], (206, 210, 220), 1.6)
    return cv.finish()


def jeep_rear(size):
    cv = Canvas(*size)
    g, g_shade, g_light = (88, 168, 66), (58, 116, 50), (156, 220, 112)
    wheel_rect(cv, 4, 48, 20, 67)
    wheel_rect(cv, 62, 48, 78, 67)
    bar = (50, 48, 56)
    cv.line([(12, 6), (12, 24)], bar, 4)
    cv.line([(70, 6), (70, 24)], bar, 4)
    cv.line([(12, 6), (70, 6)], bar, 4)
    cv.line([(12, 5), (70, 5)], (110, 108, 120), 1.2)
    body = [(2, 24), (80, 24), (80, 54), (2, 54)]
    cv.poly(body, g, K, 2)
    with cv.clipped(clip_poly(body)) as ly:
        ly.rect(0, 44, 84, 56, g_shade)
        ly.line([(4, 26.6), (78, 26.6)], g_light, 2)
        ly.line([(4, 44), (78, 44)], (46, 96, 40), 1.4)
    cv.circle(41, 36, 13, (36, 34, 40), K, 2)
    cv.circle(41, 36, 11, (52, 50, 60))
    cv.line([(33, 30), (37, 26.5)], TIRE_LIGHT, 2)
    cv.circle(41, 36, 5.4, RIM_DARK)
    cv.circle(40.4, 35.4, 4.4, RIM)
    cv.circle(41, 36, 1.6, RIM_DARK)
    cv.circle(38.6, 33.6, 1.1, RIM_LIGHT)
    for x0 in (4, 72):
        cv.rect(x0, 28, x0 + 8, 34, (255, 70, 70), K, 1.6)
        cv.rect(x0 + 1.4, 29.2, x0 + 4, 30.8, (255, 170, 160))
    return cv.finish()


class _HdPen:
    """Draws the road_art shapes of the two moto riders on the 2x canvas: same shapes, anti aliased, plus a gloss and a 2 pixel outline."""

    def __init__(self, cv):
        self.cv = cv

    @staticmethod
    def _p(v):
        return (v + 1) * 2  # 1 pixel of padding, then 2x

    def rectangle(self, box, fill):
        x0, y0, x1, y1 = box
        self.cv.rect(self._p(x0), self._p(y0), self._p(x1 + 1), self._p(y1 + 1), fill[:3])

    def ellipse(self, box, fill):
        x0, y0, x1, y1 = box
        self.cv.ellipse(self._p(x0), self._p(y0), self._p(x1 + 1), self._p(y1 + 1), fill[:3])

    def polygon(self, pts, fill):
        self.cv.poly([(self._p(x) + 1, self._p(y) + 1) for x, y in pts], fill[:3])

    def line(self, pts, fill):
        self.cv.line([(self._p(x) + 1, self._p(y) + 1) for x, y in pts], fill[:3], 2)

    def point(self, xy, fill):
        x, y = xy
        self.cv.rect(self._p(x), self._p(y), self._p(x + 1), self._p(y + 1), fill[:3])

    def gloss(self, box):
        x0, y0, x1, y1 = box
        self.cv.ellipse(self._p(x0) + 1, self._p(y0) + 1, self._p(x1) + 1, self._p(y1) + 1, (255, 255, 255))


def moto_hd(size, which):
    """The hand tuned 32 bit twin of moto_boy_* / moto_dad_*: the sprite size is 2x the 16 bit one."""
    import road_art
    frame = int(which[-1])
    cv = Canvas(*size)
    (road_art.draw_moto_boy if "boy" in which else road_art.draw_moto_dad)(_HdPen(cv), frame)
    img = cv.finish()
    return road_art._outline(road_art._outline(img))


MOTO_NAMES = [f"moto_{who}_{f}" for who in ("boy", "dad") for f in (0, 1)]


VEHICLE_BUILDERS = {
    "truck_side": truck_side, "fusca_side": fusca_side, "jeep_side": jeep_side,
    "truck_rear": truck_rear, "fusca_rear": fusca_rear, "jeep_rear": jeep_rear,
}


def vehicle_sprites(sprites):
    out = {n: b((sprites[n].width * 2, sprites[n].height * 2)) for n, b in VEHICLE_BUILDERS.items()}
    for n in MOTO_NAMES:
        out[n] = moto_hd((sprites[n].width * 2, sprites[n].height * 2), n)
    return out


# ------------------------------------------------------------------ which sprite is what
PEOPLE_NAMES = ("papai", "mamae", "vovo_a", "vovo_b", "vovo", "tia", "pedro", "bia")


def _classes_for_person(name):
    pal = dict(gen_assets.PAL)
    pal.update(gen_assets.PEOPLE[name][3])
    return {pal[c] for c in "Aa" if c in pal}, {pal[c] for c in "Dd" if c in pal}


def _kid_classes():
    pal = gen_assets.PAL
    return {pal["S"], pal["s"]}, {pal["H"], pal["h"]}


CHARACTER_NAMES = (
    ["kid_0", "kid_1", "kid_jump", "kid_tank_0", "kid_tank_1", "pedro_tank_0", "pedro_tank_1"]
    + [f"{n}_{f}" for n in PEOPLE_NAMES for f in ("0", "1", "jump")]
    + [f"pedro_skate_{f}" for f in range(3)]  # Pedro with his helmet on the skateboard
)
# Pedro's skate ride: the faces (dog, statue, sleeping neighbor, sticker) get the round dot eyes, the props keep their solid features
SKATE_FACES = ["sk_dog_0", "sk_dog_1", "sk_statue", "sk_neighbor_0", "sk_neighbor_1", "sk_neighbor_2", "sk_sticker"]
SKATE_PROPS = ["sk_board", "sk_hydrant", "sk_trash", "sk_cone", "sk_fence", "sk_bench", "sk_ramp", "sk_mailbox", "sk_balloon", "sk_splash",
               "sk_chalk", "sk_pigeons_0", "sk_pigeons_1", "sk_pigeon_fly_0", "sk_pigeon_fly_1"]
ANIMAL_NAMES = ["dog_0", "dog_1", "cat_0", "cat_1", "raccoon_0", "raccoon_1", "bird_0", "bird_1"]
MONSTER_NAMES = ["monster_0", "monster_1"]
ZOMBIE_NAMES = ["zombie_0", "zombie_1", "zombie_cone_0", "zombie_cone_1", "zombie_cool_0", "zombie_cool_1", "zombie_skate"]
VEHICLE_ART_NAMES = [f"police_{v}_{f}" for v in ("front", "rear") for f in (0, 1)] + ["car_0", "car_1", "car_2", "trike", "trash_0", "trash_1"]
ITEM_NAMES = ["coin", "heart", "star", "fruit_0", "fruit_1", "fruit_2", "fruit_3"]


def _character_classes(name):
    if name.startswith("kid"):
        return _kid_classes()
    for n in sorted(PEOPLE_NAMES, key=len, reverse=True):
        if name.startswith(n):
            return _classes_for_person(n)
    return set(), set()


def build_hd_sprites():
    """{name: image} at exactly 2x the gen_assets sprite of the same name."""
    sprites = gen_assets.build_sprites()
    out = {}
    for name in CHARACTER_NAMES:
        skin, hair = _character_classes(name)
        out[name] = stylize(sprites[name], skin=skin, hair=hair)
    for name in ANIMAL_NAMES:
        # raccoon and bird have white eye patches and a dark nose: keep those features solid
        out[name] = stylize(sprites[name], cheeks=False, eyes=not name.startswith(("raccoon", "bird")))
    for name in MONSTER_NAMES + ZOMBIE_NAMES:
        out[name] = stylize(sprites[name], cheeks=False)
    for name in VEHICLE_ART_NAMES:
        if name in sprites:
            out[name] = stylize(sprites[name], cheeks=False, sheen=False)
    for name in ITEM_NAMES:
        out[name] = stylize(sprites[name], cheeks=False, sheen=False)
    for name in SKATE_FACES:
        out[name] = stylize(sprites[name], cheeks=False, sheen=False)
    for name in SKATE_PROPS:
        out[name] = stylize(sprites[name], cheeks=False, sheen=False, eyes=False)
    # everything else except the bitmap font: scenery, props, signs, icons, jungle sprites
    for name, img in sprites.items():
        if name not in out and name != "font":
            out[name] = stylize(img, cheeks=False, sheen=False, eyes=False)
    out.update(vehicle_sprites(sprites))
    return out


# ------------------------------------------------------------------ 4x twins drawn natively (smooth edges, not a second Scale2x)
def _shade(c, k):
    return tuple(max(0, min(255, round(v * k))) for v in c)


def _fruit4(name):
    """A fruit of the 10x10 sprite drawn as vector art on a 40x40 canvas (4 px per source pixel) with soft edges."""
    P = gen_assets.PAL
    f = 4
    cv = Canvas(40, 40)

    def e(x0, y0, x1, y1, fill, outline=None, w=1.0):
        cv.ellipse(x0 * f, y0 * f, x1 * f, y1 * f, fill, outline, w * f)

    if name == "fruit_0":
        cv.line([(5.2 * f, 3 * f), (4.6 * f, 0.9 * f)], P["D"], 1.1 * f)
        e(0.6, 2.0, 9.4, 9.6, P["R"], K, 0.9)
        e(1.2, 5.6, 8.8, 9.0, P["r"])
        e(1.6, 2.9, 8.6, 8.2, P["R"])
        cv.poly([(5 * f, 2.6 * f), (6.4 * f, 1.0 * f), (7.6 * f, 1.8 * f), (6.4 * f, 2.9 * f)], P["V"], K, 0.5 * f)
        e(6.4, 3.2, 8.0, 4.8, P["W"])
    elif name == "fruit_1":
        body = [(1.0 * f, 5.0 * f), (3.0 * f, 8.6 * f), (6.0 * f, 8.0 * f), (8.2 * f, 4.6 * f), (8.6 * f, 1.6 * f),
                (7.0 * f, 1.8 * f), (5.4 * f, 5.4 * f), (2.6 * f, 6.0 * f)]
        cv.poly(body, P["Y"], K, 0.9 * f)
        cv.line([(2.4 * f, 7.4 * f), (5.2 * f, 6.8 * f), (7.4 * f, 3.6 * f)], P["y"], 0.9 * f)
        cv.rect(7.0 * f, 0.4 * f, 8.8 * f, 2.0 * f, P["D"], K, 0.5 * f)
    elif name == "fruit_2":
        e(0.6, 1.6, 9.4, 9.6, P["F"] if "F" in P else (255, 150, 30), K, 0.9)
        base = P["F"] if "F" in P else (255, 150, 30)
        e(1.6, 5.4, 8.6, 9.0, _shade(base, 0.86))
        e(1.6, 2.4, 8.2, 8.0, base)
        cv.poly([(4.2 * f, 1.7 * f), (5.8 * f, 0.6 * f), (6.4 * f, 1.8 * f)], P["V"], K, 0.4 * f)
        e(6.2, 3.0, 8.0, 4.6, P["W"])
        for x, y in ((3.0, 4.6), (5.4, 6.6), (3.6, 7.2)):
            e(x - 0.3, y - 0.3, x + 0.3, y + 0.3, _shade(base, 0.8))
    else:  # fruit_3, the strawberry
        cv.poly([(0.6 * f, 2.6 * f), (9.4 * f, 2.6 * f), (8.2 * f, 7.0 * f), (5 * f, 9.6 * f), (1.8 * f, 7.0 * f)], P["R"], K, 0.9 * f)
        cv.poly([(2.2 * f, 3 * f), (5 * f, 0.4 * f), (7.8 * f, 3 * f), (5 * f, 3.8 * f)], P["V"], K, 0.5 * f)
        for x, y in ((2.4, 5.0), (5.0, 5.8), (7.6, 5.0), (3.8, 7.4), (6.2, 7.4)):
            e(x - 0.35, y - 0.35, x + 0.35, y + 0.35, P["Y"])
    return cv.finish_soft()


def build_hd4_sprites():
    """{name: image} of the 4x twins drawn natively (exactly 4x the gen_assets sprite); the others are made from the 2x twin."""
    return {n: _fruit4(n) for n in ("fruit_0", "fruit_1", "fruit_2", "fruit_3")}
