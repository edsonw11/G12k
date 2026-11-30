"""Sprites of the jeep jungle road (trees, vines and wild animals), merged by gen_assets.main. Returns {name: PIL image}.

16 bit cartoon pixel art: flat colors, 1 pixel dark outline, friendly faces. The shapes are drawn with a few primitives
on a small canvas, then an outline pass adds the dark edge (same K as the rest of the game).
"""
from PIL import Image, ImageDraw

K = (43, 29, 26, 255)
CLEAR = (0, 0, 0, 0)

# jungle colors
G0, G1, G2, G3 = (24, 84, 44, 255), (36, 117, 52, 255), (62, 156, 62, 255), (120, 200, 84, 255)
BARK0, BARK1, BARK2 = (92, 58, 34, 255), (128, 84, 46, 255), (164, 112, 64, 255)
WHITE = (255, 255, 255, 255)
CREAM = (255, 240, 200, 255)


def _canvas(w, h):
    img = Image.new("RGBA", (w, h), CLEAR)
    return img, ImageDraw.Draw(img)


def _outline(img):
    """Adds a 1 pixel dark edge around everything that is drawn (4 neighbours)."""
    w, h = img.size
    src = img.copy()
    px, out = src.load(), img.load()
    for y in range(h):
        for x in range(w):
            if px[x, y][3] > 0:
                continue
            for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                nx, ny = x + dx, y + dy
                if 0 <= nx < w and 0 <= ny < h and px[nx, ny][3] > 0:
                    out[x, y] = K
                    break
    return img


def _eye(d, x, y, big=False):
    d.rectangle([x, y, x + (1 if big else 0), y + (1 if big else 0)], fill=K)
    d.point((x, y), fill=WHITE) if big else None


# ------------------------------------------------------------------ scenery

def tree():
    img, d = _canvas(48, 76)
    d.polygon([(19, 74), (21, 52), (27, 52), (30, 74), (26, 70), (22, 70)], fill=BARK1)  # trunk with roots
    d.rectangle([22, 36, 26, 56], fill=BARK1)
    d.line([(22, 36), (22, 66)], fill=BARK0)
    d.line([(26, 40), (26, 60)], fill=BARK2)
    for cx, cy, r, col in ((12, 28, 11, G1), (36, 28, 11, G1), (24, 16, 15, G1), (24, 32, 12, G0), (10, 36, 8, G0), (38, 36, 8, G0)):
        d.ellipse([cx - r, cy - r, cx + r, cy + r], fill=col)
    for cx, cy, r in ((19, 10, 7), (32, 18, 5), (9, 24, 5), (28, 8, 3)):  # sunny leaf clumps
        d.ellipse([cx - r, cy - r, cx + r, cy + r], fill=G2)
    for cx, cy in ((18, 8), (30, 16), (8, 22)):
        d.ellipse([cx - 2, cy - 2, cx + 2, cy + 1], fill=G3)
    for x, l in ((8, 14), (40, 18), (15, 8), (33, 10)):  # hanging vines
        d.line([(x, 38), (x, 38 + l)], fill=G2)
        d.point((x, 38 + l), fill=(255, 120, 150, 255))
    return _outline(img)


def palm():
    img, d = _canvas(36, 60)
    d.line([(18, 58), (16, 44), (19, 30), (17, 18)], fill=BARK1, width=4)
    d.line([(16, 56), (14, 44), (17, 30), (15, 18)], fill=BARK2, width=1)
    for y in range(24, 58, 6):
        d.line([(14, y), (21, y)], fill=BARK0)
    # fronds: long leaves drooping to both sides
    for pts, col in (([(17, 16), (7, 8), (1, 18)], G1), ([(17, 16), (28, 7), (35, 17)], G1), ([(17, 16), (9, 3), (3, 8)], G2),
                     ([(17, 16), (27, 2), (33, 8)], G2), ([(17, 16), (16, 1), (21, 3)], G3)):
        d.polygon(pts + [(17, 19)], fill=col)
    d.ellipse([15, 15, 21, 21], fill=BARK0)  # coconuts
    d.ellipse([12, 17, 16, 21], fill=BARK1)
    return _outline(img)


def fern():
    img, d = _canvas(30, 20)
    for tip, col in (((2, 6), G1), ((28, 6), G1), ((7, 1), G2), ((23, 1), G2), ((15, 0), G3)):
        d.polygon([(15, 18), (tip[0], tip[1]), (tip[0] + (2 if tip[0] < 15 else -2), tip[1] + 6)], fill=col)
    d.ellipse([10, 12, 20, 19], fill=G2)
    return _outline(img)


def vine():
    img, d = _canvas(44, 48)
    for cx, cy, r in ((8, 5, 7), (22, 4, 8), (36, 5, 7)):
        d.ellipse([cx - r, cy - r, cx + r, cy + r], fill=G1)
    d.ellipse([16, 0, 28, 8], fill=G2)
    for x, l, f in ((6, 30, 0), (14, 40, 1), (24, 34, 0), (31, 44, 1), (38, 26, 0)):
        d.line([(x, 8), (x, 8 + l)], fill=G2, width=2)
        d.rectangle([x - 2, 8 + l - 2, x + 2, 8 + l + 1], fill=G3)
        if f:
            d.ellipse([x - 3, 8 + l - 4, x + 3, 8 + l + 1], fill=(255, 130, 160, 255))  # a little flower
    return _outline(img)


def waterfall():
    img, d = _canvas(52, 64)
    d.polygon([(0, 63), (4, 14), (14, 4), (38, 4), (48, 14), (51, 63)], fill=(110, 100, 104, 255))
    d.polygon([(0, 63), (4, 14), (10, 8), (12, 63)], fill=(84, 76, 82, 255))
    d.rectangle([14, 6, 36, 56], fill=(150, 214, 245, 255))
    for x in (18, 24, 30):
        d.line([(x, 8), (x, 54)], fill=(230, 247, 255, 255))
    d.rectangle([14, 6, 36, 9], fill=(70, 150, 214, 255))
    for cx, cy, r in ((14, 4, 8), (38, 4, 9), (24, 2, 7)):  # leaves on top of the cliff
        d.ellipse([cx - r, cy - r, cx + r, cy + r], fill=G1)
    for cx in (8, 44):
        d.ellipse([cx - 7, 52, cx + 7, 62], fill=G2)
    d.ellipse([8, 52, 42, 63], fill=(236, 250, 255, 255))  # foam at the bottom
    d.ellipse([14, 55, 36, 63], fill=(150, 214, 245, 255))
    return _outline(img)


def mushroom(variant):
    caps = ((90, 240, 230, 255), (240, 120, 220, 255))
    cap, hi = caps[variant], (255, 255, 255, 255)
    img, d = _canvas(18, 18)
    d.rectangle([7, 9, 10, 16], fill=CREAM)
    d.pieslice([1, 1, 16, 14], 180, 360, fill=cap)
    d.rectangle([1, 7, 16, 9], fill=cap)
    for x, y in ((5, 5), (11, 4), (9, 7)):
        d.rectangle([x, y, x + 1, y + 1], fill=hi)
    return _outline(img)


# ------------------------------------------------------------------ animals (all face right)

def monkey(frame):
    img, d = _canvas(34, 40)
    fur, face, belly = (140, 88, 48, 255), (250, 214, 170, 255), (200, 150, 96, 255)
    top = 1  # the vine it holds
    d.line([(0, 1), (33, 1)], fill=G2, width=2)
    d.line([(26 if frame else 8, 2), (24 if frame else 12, 14)], fill=fur, width=3)  # the arm up to the vine
    d.line([(7, 30), (3, 20), (6, 15), (2, 12)] if frame else [(7, 30), (2, 24), (3, 17), (7, 15)], fill=fur, width=2)  # tail
    d.ellipse([9, 14, 24, 32], fill=fur)
    d.ellipse([12, 19, 22, 31], fill=belly)
    d.line([(12, 30), (9 if frame else 14, 38)], fill=fur, width=3)  # legs
    d.line([(20, 30), (24 if frame else 19, 38)], fill=fur, width=3)
    d.line([(22, 20), (29, 24 if frame else 21)], fill=fur, width=3)  # the free arm
    d.ellipse([11, 4, 25, 18], fill=fur)
    d.ellipse([8, 8, 13, 13], fill=face)  # ears
    d.ellipse([23, 8, 28, 13], fill=face)
    d.ellipse([13, 8, 23, 17], fill=face)
    _eye(d, 15, 10, True)
    _eye(d, 20, 10, True)
    d.line([(16, 15), (19, 15)], fill=K)
    return _outline(img)


def toucan(frame):
    img, d = _canvas(38, 28)
    d.ellipse([6, 8, 24, 22], fill=(30, 30, 40, 255))  # body
    d.polygon([(4, 14), (0, 19), (8, 20)], fill=(30, 30, 40, 255))  # tail
    d.ellipse([16, 4, 28, 14], fill=(30, 30, 40, 255))  # head
    d.ellipse([19, 9, 26, 16], fill=WHITE)  # throat
    d.polygon([(26, 6), (37, 9), (36, 12), (27, 14)], fill=(255, 168, 36, 255))  # the big beak
    d.polygon([(30, 7), (37, 9), (36, 10), (30, 10)], fill=(255, 226, 90, 255))
    d.rectangle([34, 9, 36, 10], fill=(238, 70, 60, 255))
    _eye(d, 22, 7, True)
    wing = [(9, 11), (2, 2), (14, 5), (18, 11)] if frame else [(9, 14), (2, 26), (14, 22), (18, 14)]
    d.polygon(wing, fill=(52, 60, 94, 255))
    return _outline(img)


def elephant(frame):
    img, d = _canvas(58, 46)
    grey, dark, light = (140, 154, 176, 255), (110, 124, 148, 255), (178, 190, 208, 255)
    step = 2 if frame else 0
    for x, s in ((12, step), (20, -step), (36, -step), (44, step)):  # legs
        d.rectangle([x, 28 + max(0, -s) // 2, x + 6, 43 - max(0, s)], fill=dark)
    d.ellipse([8, 8, 50, 34], fill=grey)
    d.ellipse([12, 11, 40, 20], fill=light)
    d.line([(9, 18), (4, 28 + step)], fill=dark, width=2)  # tail
    d.ellipse([34, 4, 54, 24], fill=grey)  # head
    d.ellipse([29, 7, 43, 27], fill=dark)  # ear
    d.ellipse([31, 10, 40, 24], fill=(236, 168, 176, 255))
    d.line([(51, 16), (55, 24), (53, 32 + step), (56, 35)], fill=grey, width=4)  # trunk
    d.polygon([(48, 22), (55, 24), (49, 25)], fill=WHITE)  # tusk
    _eye(d, 46, 11, True)
    d.line([(44, 21), (47, 22)], fill=K)
    return _outline(img)


def jaguar():
    img, d = _canvas(48, 26)
    fur, spot, belly = (238, 176, 52, 255), (120, 66, 30, 255), (255, 232, 170, 255)
    d.ellipse([2, 6, 36, 22], fill=fur)  # lying body
    d.ellipse([8, 15, 30, 23], fill=belly)
    d.line([(4, 12), (0, 6), (4, 2)], fill=fur, width=3)  # tail
    d.rectangle([28, 17, 44, 22], fill=fur)  # front paws
    d.ellipse([30, 5, 46, 20], fill=fur)  # head resting
    d.ellipse([30, 4, 35, 9], fill=fur)
    d.ellipse([41, 4, 46, 9], fill=fur)
    d.ellipse([34, 12, 44, 19], fill=belly)
    d.line([(35, 11), (38, 12)], fill=K)  # sleeping eyes: a happy line
    d.line([(41, 11), (44, 12)], fill=K)
    d.rectangle([38, 14, 40, 15], fill=(236, 120, 130, 255))
    for x, y in ((8, 9), (14, 8), (20, 10), (26, 9), (12, 13), (22, 14), (32, 8)):
        d.rectangle([x, y, x + 2, y + 1], fill=spot)
    return _outline(img)


def giraffe():
    img, d = _canvas(36, 74)
    fur, spot = (255, 206, 70, 255), (172, 104, 40, 255)
    for x in (10, 14, 24, 28):
        d.rectangle([x, 44, x + 3, 71], fill=fur)
    d.ellipse([6, 30, 34, 54], fill=fur)
    d.polygon([(8, 34), (3, 40), (7, 42)], fill=fur)  # tail
    d.polygon([(26, 40), (22, 14), (30, 14), (34, 40)], fill=fur)  # neck
    d.ellipse([20, 3, 36, 18], fill=fur)  # head
    d.ellipse([29, 9, 36, 17], fill=(255, 232, 170, 255))
    d.rectangle([22, 0, 23, 4], fill=spot)  # ossicones
    d.rectangle([28, 0, 29, 4], fill=spot)
    _eye(d, 26, 8, True)
    d.line([(31, 15), (34, 15)], fill=K)
    for x, y in ((10, 36), (18, 40), (26, 36), (14, 47), (24, 47), (25, 26), (27, 18), (26, 33), (12, 62), (26, 60), (27, 52)):
        d.rectangle([x, y, x + 2, y + 2], fill=spot)
    return _outline(img)


def zebra():
    img, d = _canvas(44, 36)
    ink = (40, 40, 52, 255)
    for x in (9, 13, 28, 32):
        d.rectangle([x, 22, x + 2, 33], fill=WHITE)
        d.rectangle([x, 29, x + 2, 33], fill=ink)
    d.ellipse([6, 10, 36, 28], fill=WHITE)
    d.line([(7, 16), (2, 25)], fill=ink, width=2)  # tail
    d.polygon([(30, 16), (34, 5), (42, 8), (42, 18), (36, 22)], fill=WHITE)  # neck and head
    d.polygon([(42, 12), (44, 18), (38, 20)], fill=(70, 66, 76, 255))  # nose
    d.polygon([(32, 6), (33, 2), (36, 5)], fill=WHITE)
    d.line([(31, 7), (36, 4)], fill=ink, width=2)  # mane
    _eye(d, 38, 10, True)
    for x in range(11, 33, 4):
        d.line([(x, 12), (x - 1, 26)], fill=ink, width=2)
    d.line([(36, 7), (34, 17)], fill=ink)
    return _outline(img)


def crocodile():
    img, d = _canvas(56, 24)
    skin, belly = (70, 170, 70, 255), (190, 230, 120, 255)
    d.ellipse([0, 13, 55, 23], fill=(70, 150, 214, 255))  # the water around it
    d.ellipse([6, 8, 38, 20], fill=skin)  # back
    d.polygon([(8, 12), (0, 15), (10, 18)], fill=skin)  # tail tip
    d.rectangle([30, 8, 52, 17], fill=skin)  # long snout
    d.rectangle([32, 14, 52, 17], fill=belly)
    d.ellipse([30, 2, 40, 10], fill=skin)  # eye bump
    d.ellipse([42, 4, 49, 10], fill=skin)  # nostril bump
    _eye(d, 34, 4, True)
    d.line([(36, 14), (50, 14)], fill=K)  # a friendly closed smile
    d.point((38, 16), fill=WHITE)
    d.point((44, 16), fill=WHITE)
    for x in (12, 18, 24):
        d.polygon([(x, 8), (x + 2, 4), (x + 4, 8)], fill=(40, 120, 56, 255))
    d.ellipse([2, 19, 54, 23], fill=(190, 230, 250, 255))  # ripple in front
    return _outline(img)


def lion(frame):
    """A friendly lion walking by: big round mane, a smile, a tail with a tuft. Two frames swap the legs."""
    img, d = _canvas(48, 36)
    fur, mane, belly = (240, 186, 80, 255), (170, 98, 38, 255), (255, 224, 160, 255)
    a, b = (8, 12) if frame == 0 else (10, 10)
    for x in (a, a + 5, 26 + b - 12, 31 + b - 12):  # four legs, the two sets swap
        d.rectangle([x, 24, x + 3, 33], fill=fur)
        d.rectangle([x, 32, x + 3, 34], fill=belly)
    d.ellipse([4, 12, 32, 28], fill=fur)  # body
    d.line([(5, 17), (1, 22), (2, 28)], fill=fur, width=2)  # tail
    d.rectangle([0, 27, 3, 30], fill=mane)  # tuft
    d.ellipse([24, 3, 47, 27], fill=mane)  # mane
    d.ellipse([29, 9, 44, 25], fill=fur)  # face
    d.ellipse([34, 17, 43, 24], fill=belly)  # muzzle
    d.ellipse([30, 5, 34, 9], fill=mane)  # ears
    d.ellipse([40, 5, 44, 9], fill=mane)
    _eye(d, 33, 13, True)
    _eye(d, 39, 13, True)
    d.rectangle([37, 18, 39, 19], fill=(80, 40, 40, 255))  # nose
    d.line([(35, 21), (41, 21)], fill=K)  # smile
    return _outline(img)


def log():
    """A fallen log lying across the road: brown trunk, ring ends, a little moss. Jump over it."""
    img, d = _canvas(56, 20)
    d.rounded_rectangle([4, 4, 52, 17], radius=5, fill=BARK1)
    d.rectangle([6, 13, 50, 16], fill=BARK0)
    d.line([(8, 7), (46, 7)], fill=BARK2)
    d.line([(14, 10), (40, 10)], fill=BARK0)
    d.ellipse([0, 3, 12, 18], fill=BARK2)  # the cut end with rings
    d.ellipse([3, 6, 9, 15], fill=(214, 168, 104, 255))
    d.ellipse([5, 9, 7, 12], fill=BARK1)
    d.ellipse([44, 3, 56, 18], fill=BARK0)
    d.rectangle([20, 3, 30, 5], fill=G2)  # moss
    d.rectangle([34, 3, 38, 4], fill=G3)
    return _outline(img)


def banana():
    """A thrown banana: yellow curve with a brown tip."""
    img, d = _canvas(16, 14)
    y, yd = (255, 226, 70, 255), (214, 170, 30, 255)
    d.arc([1, -6, 15, 12], 20, 160, fill=y, width=5)
    d.arc([1, -3, 15, 12], 30, 150, fill=yd, width=2)
    d.rectangle([1, 6, 3, 8], fill=BARK1)
    d.rectangle([12, 7, 14, 9], fill=BARK1)
    return _outline(img)


def build(sprite, pal):
    """sprite and pal are gen_assets' char map helper and palette; this module draws with its own primitives."""
    out = {
        "jt_tree": tree(), "jt_palm": palm(), "jt_fern": fern(), "jt_vine": vine(), "jt_fall": waterfall(),
        "jt_mush_0": mushroom(0), "jt_mush_1": mushroom(1),
        "jt_jaguar": jaguar(), "jt_giraffe": giraffe(), "jt_zebra": zebra(), "jt_croc": crocodile(),
        "jt_log": log(), "jt_banana": banana(),
    }
    for f in (0, 1):
        out["jt_monkey_%d" % f] = monkey(f)
        out["jt_toucan_%d" % f] = toucan(f)
        out["jt_elephant_%d" % f] = elephant(f)
        out["jt_lion_%d" % f] = lion(f)
    return out
