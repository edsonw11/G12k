"""Sprites of the drive extras (powerful motorbike, road works, tractor, bus, barrels, boats), merged by gen_assets.build_sprites.

Returns {name: PIL image}. 16 bit cartoon pixel art like the rest: flat colors and a 1 pixel dark outline.
Everything is drawn with PIL primitives on a small canvas, then an outline pass adds the dark edge.
"""
from PIL import Image, ImageDraw

K = (43, 29, 26, 255)
CLEAR = (0, 0, 0, 0)
WHITE = (255, 255, 255, 255)
SKIN = (255, 205, 160, 255)
RED, RED_D = (224, 48, 48, 255), (170, 30, 36, 255)
ORANGE, ORANGE_D, ORANGE_L = (255, 128, 32, 255), (214, 92, 20, 255), (255, 178, 84, 255)
BLUE, BLUE_D, BLUE_L = (61, 123, 224, 255), (38, 80, 170, 255), (130, 180, 255, 255)
GREEN, GREEN_D = (70, 170, 80, 255), (40, 120, 56, 255)
YELLOW, YELLOW_D = (255, 214, 58, 255), (214, 160, 20, 255)
GRAY, GRAY_D, GRAY_L = (110, 116, 126, 255), (62, 66, 76, 255), (190, 196, 206, 255)
TIRE = (36, 38, 46, 255)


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


def _pad(img, n=1):
    out = Image.new("RGBA", (img.width + 2 * n, img.height + 2 * n), CLEAR)
    out.alpha_composite(img, (n, n))
    return out


# ------------------------------------------------------------------ the motorbike, seen from behind

def moto(frame):
    """A big sporty bike: orange fairing, twin silver exhausts, a wide tire. Dad (red helmet) drives, the boy (blue helmet) rides behind."""
    img, d = _canvas(40, 48)
    # rear tire with a tread that changes with the frame (it looks like it spins)
    d.rectangle([16, 36, 23, 47], fill=TIRE)
    for y in range(37 + frame, 47, 3):
        d.line([(16, y), (23, y)], fill=GRAY_D)
    d.line([(19, 36), (19, 47)], fill=GRAY_D)
    # twin exhausts
    for x0 in (9, 27):
        d.rectangle([x0, 33, x0 + 3, 42], fill=GRAY_L)
        d.rectangle([x0, 33, x0 + 1, 42], fill=WHITE)
        d.rectangle([x0 + 2, 33, x0 + 3, 42], fill=GRAY)
        d.rectangle([x0, 41, x0 + 3, 42], fill=GRAY_D)
    # sporty tail and side fairings
    d.polygon([(13, 38), (27, 38), (31, 28), (29, 22), (11, 22), (9, 28)], fill=ORANGE)
    d.polygon([(11, 22), (29, 22), (27, 25), (13, 25)], fill=ORANGE_L)
    d.polygon([(9, 28), (13, 38), (15, 38), (12, 28)], fill=ORANGE_D)
    d.polygon([(31, 28), (27, 38), (25, 38), (28, 28)], fill=ORANGE_D)
    d.rectangle([18, 24, 21, 37], fill=WHITE)  # racing stripe
    d.rectangle([17, 36, 22, 38], fill=RED)  # glowing tail light
    d.point((18, 37), fill=(255, 220, 200, 255))
    # dad, behind the boy: jacket, arms to the handlebar, red helmet
    d.rectangle([9, 14, 12, 21], fill=BLUE_D)  # arms
    d.rectangle([27, 14, 30, 21], fill=BLUE_D)
    d.rectangle([7, 13, 10, 15], fill=GRAY_D)  # handlebar ends and mirrors
    d.rectangle([29, 13, 32, 15], fill=GRAY_D)
    d.rectangle([5, 10, 8, 12], fill=GRAY_L)
    d.rectangle([31, 10, 34, 12], fill=GRAY_L)
    d.polygon([(12, 12), (28, 12), (30, 24), (10, 24)], fill=BLUE)
    d.rectangle([12, 12, 27, 14], fill=BLUE_L)
    d.rectangle([18, 15, 21, 23], fill=BLUE_D)
    d.ellipse([13, 0, 27, 13], fill=RED)  # helmet
    d.ellipse([15, 1, 22, 6], fill=(255, 110, 100, 255))
    d.rectangle([13, 9, 27, 11], fill=RED_D)
    d.rectangle([19, 1, 20, 11], fill=WHITE)
    # the boy, in front, smaller: green jacket, blue helmet with a star, hands on dad's waist
    d.polygon([(14, 24), (26, 24), (27, 34), (13, 34)], fill=GREEN)
    d.rectangle([14, 24, 26, 26], fill=(120, 210, 120, 255))
    d.rectangle([19, 27, 20, 33], fill=GREEN_D)
    d.rectangle([11, 25, 14, 28], fill=SKIN)
    d.rectangle([26, 25, 29, 28], fill=SKIN)
    d.ellipse([14, 14, 26, 26], fill=BLUE)
    d.ellipse([16, 15, 21, 19], fill=BLUE_L)
    d.rectangle([14, 22, 26, 24], fill=BLUE_D)
    d.rectangle([19, 18, 21, 20], fill=YELLOW)
    d.point((20, 17), fill=YELLOW)
    d.point((20, 21), fill=YELLOW)
    return _outline(_pad(img))


# ------------------------------------------------------------------ the new obstacles

def barrier():
    """Road works barrier: red and white planks, two legs and an amber lamp."""
    img, d = _canvas(34, 22)
    d.rectangle([4, 10, 7, 20], fill=GRAY_D)
    d.rectangle([26, 10, 29, 20], fill=GRAY_D)
    d.rectangle([2, 19, 9, 20], fill=GRAY)
    d.rectangle([24, 19, 31, 20], fill=GRAY)
    for row in (5, 11):
        d.rectangle([0, row, 33, row + 4], fill=WHITE)
        for x in range(0, 34, 8):
            d.polygon([(x, row + 5), (x + 4, row + 5), (x + 8, row), (x + 4, row)], fill=RED)
        d.line([(0, row + 4), (33, row + 4)], fill=GRAY_L)
    d.ellipse([13, 0, 20, 6], fill=ORANGE)
    d.ellipse([14, 1, 17, 3], fill=YELLOW)
    return _outline(_pad(img))


def flagman(frame):
    """The worker with a flag: yellow hard hat, orange vest, red flag that swings between two poses."""
    img, d = _canvas(22, 36)
    d.rectangle([6, 25, 9, 34], fill=BLUE_D)  # legs
    d.rectangle([12, 25, 15, 34], fill=BLUE_D)
    d.rectangle([5, 33, 9, 35], fill=GRAY_D)
    d.rectangle([12, 33, 16, 35], fill=GRAY_D)
    d.rectangle([5, 12, 16, 26], fill=ORANGE)  # vest with reflective stripes
    d.rectangle([5, 17, 16, 18], fill=WHITE)
    d.rectangle([5, 22, 16, 23], fill=WHITE)
    d.rectangle([3, 13, 5, 22], fill=ORANGE_D)
    d.ellipse([6, 3, 15, 12], fill=SKIN)
    d.pieslice([5, 0, 16, 9], 180, 360, fill=YELLOW)
    d.rectangle([4, 4, 17, 5], fill=YELLOW_D)
    d.point((9, 8), fill=K)
    d.point((12, 8), fill=K)
    if frame == 0:  # flag up
        d.rectangle([16, 14, 18, 20], fill=SKIN)
        d.line([(18, 14), (18, 2)], fill=GRAY_D)
        d.polygon([(18, 2), (18, 9), (12, 5)], fill=RED)
    else:  # flag down to the side
        d.rectangle([16, 16, 20, 18], fill=SKIN)
        d.line([(20, 17), (20, 5)], fill=GRAY_D)
        d.polygon([(20, 5), (20, 12), (14, 9)], fill=RED)
    return _outline(_pad(img))


def barrel(frame):
    """A blue oil drum with hoops; the highlight moves so it looks like it rolls."""
    img, d = _canvas(16, 18)
    d.ellipse([1, 0, 14, 17], fill=BLUE)
    d.rectangle([1, 4, 14, 13], fill=BLUE)
    d.rectangle([0, 4, 15, 5], fill=BLUE_D)
    d.rectangle([0, 12, 15, 13], fill=BLUE_D)
    d.rectangle([2, 8, 13, 9], fill=YELLOW)
    x = 3 + frame * 6
    d.rectangle([x, 2, x + 2, 15], fill=BLUE_L)
    return _outline(_pad(img))


def tractor():
    """A slow farm tractor from behind: big wheels, an orange cabin and a smoking exhaust pipe."""
    img, d = _canvas(40, 36)
    d.rectangle([5, 14, 12, 33], fill=TIRE)  # big rear wheels
    d.rectangle([27, 14, 34, 33], fill=TIRE)
    for y in range(16, 33, 4):
        d.line([(5, y), (12, y)], fill=GRAY_D)
        d.line([(27, y), (34, y)], fill=GRAY_D)
    d.rectangle([7, 20, 10, 27], fill=YELLOW)
    d.rectangle([29, 20, 32, 27], fill=YELLOW)
    d.rectangle([12, 20, 27, 32], fill=GREEN_D)  # body
    d.rectangle([12, 20, 27, 22], fill=GREEN)
    d.rectangle([13, 8, 26, 21], fill=GREEN)  # cabin
    d.rectangle([15, 10, 24, 17], fill=BLUE_L)
    d.rectangle([15, 10, 24, 11], fill=WHITE)
    d.rectangle([12, 6, 27, 8], fill=GREEN_D)  # roof
    d.rectangle([29, 2, 31, 14], fill=GRAY_D)  # exhaust pipe
    d.rectangle([28, 1, 32, 3], fill=GRAY)
    d.rectangle([14, 28, 17, 30], fill=RED)  # tail lights
    d.rectangle([22, 28, 25, 30], fill=RED)
    d.rectangle([17, 33, 22, 35], fill=GRAY)  # hitch
    return _outline(_pad(img))


def bus():
    """A city bus from behind: yellow with a window, a stripe, a destination board and red tail lights."""
    img, d = _canvas(44, 40)
    d.rectangle([3, 30, 9, 38], fill=TIRE)
    d.rectangle([34, 30, 40, 38], fill=TIRE)
    d.rectangle([2, 2, 41, 33], fill=YELLOW)
    d.rectangle([2, 2, 41, 4], fill=YELLOW_D)
    d.rectangle([2, 28, 41, 33], fill=YELLOW_D)
    d.rectangle([5, 6, 38, 17], fill=BLUE_L)  # rear window with seats
    d.rectangle([5, 6, 38, 8], fill=WHITE)
    for x in (9, 18, 27, 33):
        d.rectangle([x, 10, x + 3, 17], fill=BLUE)
    d.rectangle([13, 19, 30, 24], fill=GRAY_D)  # destination board
    d.rectangle([15, 21, 28, 22], fill=ORANGE)
    d.rectangle([2, 26, 41, 27], fill=RED)  # stripe
    d.rectangle([4, 29, 9, 31], fill=RED)
    d.rectangle([34, 29, 39, 31], fill=RED)
    d.rectangle([18, 30, 25, 32], fill=GRAY_L)  # number plate
    return _outline(_pad(img))


def bus_stop():
    """The sign of a bus stop beside the road."""
    img, d = _canvas(16, 40)
    d.rectangle([7, 12, 8, 38], fill=GRAY)
    d.rectangle([4, 37, 11, 39], fill=GRAY_D)
    d.rectangle([1, 1, 14, 14], fill=BLUE)
    d.rectangle([2, 2, 13, 4], fill=BLUE_L)
    d.rectangle([3, 6, 12, 11], fill=WHITE)  # a tiny bus
    d.rectangle([3, 6, 12, 7], fill=YELLOW)
    d.rectangle([4, 9, 5, 12], fill=GRAY_D)
    d.rectangle([10, 9, 11, 12], fill=GRAY_D)
    return _outline(_pad(img))


def boat(kind, frame):
    """Small boats for the river: a sailboat or a red motorboat with a canopy."""
    img, d = _canvas(36, 36)
    if kind == 0:
        d.polygon([(4, 26), (32, 26), (27, 33), (9, 33)], fill=RED)
        d.rectangle([5, 26, 31, 27], fill=WHITE)
        d.line([(18, 4), (18, 26)], fill=GRAY_D)
        d.polygon([(19, 4), (19, 24), (31, 24)], fill=WHITE)
        d.polygon([(17, 8), (17, 24), (7, 24)], fill=BLUE_L if frame == 0 else YELLOW)
        d.polygon([(18, 1), (18, 4), (23, 2)], fill=ORANGE)
    else:
        d.polygon([(2, 24), (34, 24), (29, 33), (7, 33)], fill=BLUE)
        d.rectangle([3, 24, 33, 26], fill=WHITE)
        d.rectangle([10, 15, 25, 24], fill=WHITE)
        d.rectangle([12, 17, 23, 21], fill=BLUE_L)
        d.rectangle([9, 13, 26, 15], fill=ORANGE if frame == 0 else YELLOW)
        d.rectangle([28, 20, 29, 24], fill=GRAY_D)
    return _outline(_pad(img))


def build(sprite, pal):
    out = {}
    out["moto_0"] = moto(0)
    out["moto_1"] = moto(1)
    out["rw_barrier"] = barrier()
    out["rw_flag_0"] = flagman(0)
    out["rw_flag_1"] = flagman(1)
    out["barrel_0"] = barrel(0)
    out["barrel_1"] = barrel(1)
    out["tractor_rear"] = tractor()
    out["bus_rear"] = bus()
    out["bus_stop"] = bus_stop()
    for kind in range(2):
        for frame in range(2):
            out[f"boat_{kind}{frame}"] = boat(kind, frame)
    return out
