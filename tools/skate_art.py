"""Sprites of Pedro's skate ride (Pedro on the board, board, ramp, rails, street obstacles, tag targets and tag effects).

Merged by gen_assets.build_sprites. Returns {name: PIL image}. 16 bit cartoon pixel art: flat colors, 1 pixel dark outline,
friendly faces, nobody shirtless (Pedro wears his red sweatshirt and a helmet). Everything here is original art.
"""
from PIL import Image, ImageDraw

K = (43, 29, 26, 255)
CLEAR = (0, 0, 0, 0)
WHITE = (255, 255, 255, 255)

DECK = (255, 140, 30, 255)
DECK_HI = (255, 196, 90, 255)
WHEEL = (70, 70, 80, 255)
HUB = (230, 230, 236, 255)
HELMET = (50, 150, 235, 255)
RED = (222, 52, 56, 255)
RED_DARK = (160, 30, 40, 255)
GREY = (150, 156, 168, 255)
GREY_LIGHT = (200, 206, 216, 255)
GREY_DARK = (104, 110, 126, 255)
WOOD = (186, 128, 72, 255)
WOOD_LIGHT = (222, 170, 106, 255)
WOOD_DARK = (132, 86, 48, 255)
GREEN = (84, 176, 84, 255)
SKIN = (246, 204, 166, 255)
SKIN_DARK = (224, 160, 122, 255)
BLUE = (70, 130, 224, 255)
WATER = (120, 200, 255, 255)
WATER_DARK = (60, 150, 230, 255)
YELLOW = (255, 214, 64, 255)
PINK = (255, 130, 160, 255)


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
    if big:
        d.point((x, y), fill=WHITE)


# ------------------------------------------------------------------ Pedro on the board

HELMET_ROWS = {1: "..KDDDDDDK..", 2: ".KDDwwDDDDK.", 3: ".KDDDDDDDDDK"}

LEGS_ROLL = [
    "...KJJJJJK..",
    "..KJJJKJJJK.",
    "..KJJK.KJJK.",
    "..KjjK.KjjK.",
    "..KGGK.KGGK.",
    "..KLLK.KLLK.",
]
LEGS_CROUCH = [
    "..KJJJJJJJK.",
    "..KJJKKJJJK.",
    ".KJJK..KJJK.",
    ".KGGK..KGGK.",
    ".KLLK..KLLK.",
]
LEGS_AIR = [
    "...KJJJJJK..",
    "..KJJJJJJJK.",
    "..KJjKKjJJK.",
    "..KGGK.KGGK.",
    "..KLLK.KLLK.",
]


def _pedro_rows(top, legs):
    rows = list(top)
    for i, r in HELMET_ROWS.items():
        rows[i] = r
    return rows + legs


def _board(d, x0, x1, y, tilt=0):
    """A deck from x0 to x1 (the nose is on the right) at height y, tilt raises the nose, plus two wheels."""
    ny = y - tilt
    d.line([(x0, y), (x1, ny)], fill=DECK, width=2)
    d.line([(x0 + 3, y - 1 - tilt // 4), (x1 - 3, ny - 1 + tilt // 4)], fill=DECK_HI)
    for wx in (x0 + 3, x1 - 3):
        wy = y + 3 - (tilt * (wx - x0)) // max(1, (x1 - x0))
        d.ellipse([wx - 1, wy - 1, wx + 1, wy + 1], fill=WHEEL)
        d.point((wx, wy), fill=HUB)


def pedro_skate(frame, psprite, top, pal):
    """Pedro (12 x 24 body) standing on a board: 0 and 1 rolling, 2 ollie (the nose of the board up)."""
    legs = [LEGS_ROLL, LEGS_CROUCH, LEGS_AIR][frame]
    rows = _pedro_rows(top, legs)
    body = psprite(rows, dict(pal, D=HELMET[:3], w=(250, 250, 250)), "pedro_skate_%d" % frame)
    w, h = 26, 33
    img, d = _canvas(w, h)
    top_y = [3, 4, 1][frame]
    img.alpha_composite(body, (7, top_y))
    base = top_y + len(rows)  # first row under the shoes
    if frame == 2:
        _board(d, 2, 23, base + 2, tilt=5)
    else:
        _board(d, 2, 23, base, tilt=0)
    return _outline(img)


def board():
    img, d = _canvas(22, 8)
    _board(d, 1, 20, 2, 0)
    return _outline(img)


# ------------------------------------------------------------------ street obstacles

def hydrant():
    img, d = _canvas(10, 14)
    d.rectangle([2, 12, 7, 13], fill=RED_DARK)
    d.rectangle([2, 5, 7, 12], fill=RED)
    d.rectangle([3, 1, 6, 5], fill=RED)
    d.rectangle([1, 6, 8, 8], fill=RED)
    d.rectangle([4, 0, 5, 1], fill=RED_DARK)
    d.line([(3, 6), (3, 11)], fill=(255, 130, 130, 255))
    d.rectangle([2, 4, 7, 4], fill=YELLOW)
    return _outline(img)


def trash():
    img, d = _canvas(12, 16)
    d.rectangle([1, 4, 10, 15], fill=GREY)
    d.rectangle([0, 2, 11, 4], fill=GREY_LIGHT)
    d.rectangle([4, 0, 7, 2], fill=GREY_DARK)
    for x in (3, 6, 9):
        d.line([(x, 6), (x, 13)], fill=GREY_DARK)
    d.line([(1, 6), (1, 14)], fill=GREY_LIGHT)
    d.point((9, 1), fill=GREEN)  # a leaf sticking out
    return _outline(img)


def cone():
    img, d = _canvas(10, 12)
    d.rectangle([0, 10, 9, 11], fill=(236, 120, 30, 255))
    d.polygon([(4, 0), (5, 0), (8, 10), (1, 10)], fill=(255, 140, 20, 255))
    d.polygon([(3, 4), (6, 4), (7, 6), (2, 6)], fill=WHITE)
    return _outline(img)


def dog(frame):
    """A dog sitting and barking at the rider (faces left); frame 1 has the mouth open."""
    img, d = _canvas(20, 15)
    fur, dark, belly = (196, 138, 78, 255), (140, 90, 48, 255), (240, 214, 170, 255)
    d.ellipse([7, 5, 19, 14], fill=fur)  # body
    d.rectangle([13, 11, 18, 14], fill=fur)  # back leg
    d.line([(18, 8), (19, 3)], fill=dark, width=2)  # tail up
    d.rectangle([5, 9, 8, 14], fill=fur)  # front legs
    d.rectangle([5, 12, 8, 14], fill=belly)
    d.ellipse([1, 1, 11, 10], fill=fur)  # head
    d.ellipse([0, 1, 4, 7], fill=dark)  # floppy ear
    d.rectangle([0, 6, 5, 9], fill=belly)  # snout
    d.rectangle([0, 6, 1, 7], fill=K)  # nose
    _eye(d, 6, 3, True)
    if frame:
        d.rectangle([1, 8, 5, 9], fill=(230, 80, 90, 255))  # open mouth, tongue
    return _outline(img)


# ------------------------------------------------------------------ rails and ramps

def fence():
    img, d = _canvas(56, 14)
    d.rectangle([0, 3, 55, 5], fill=WOOD_LIGHT)  # the top rail to grind
    d.rectangle([0, 9, 55, 10], fill=WOOD)
    for x in range(2, 54, 9):
        d.rectangle([x, 1, x + 3, 13], fill=WOOD)
        d.rectangle([x, 1, x + 3, 2], fill=WOOD_LIGHT)
        d.line([(x + 3, 3), (x + 3, 13)], fill=WOOD_DARK)
    d.rectangle([0, 3, 55, 3], fill=(240, 200, 140, 255))
    return _outline(img)


def bench():
    img, d = _canvas(40, 14)
    d.rectangle([0, 3, 39, 5], fill=GREEN)  # the seat to grind
    d.rectangle([0, 3, 39, 3], fill=(150, 220, 120, 255))
    d.rectangle([2, 0, 37, 1], fill=GREEN)  # back rest
    for x in (3, 34):
        d.rectangle([x, 6, x + 2, 13], fill=GREY_DARK)
    d.rectangle([1, 12, 6, 13], fill=GREY_DARK)
    d.rectangle([32, 12, 38, 13], fill=GREY_DARK)
    return _outline(img)


def ramp():
    img, d = _canvas(30, 14)
    d.polygon([(0, 13), (29, 13), (29, 1), (26, 1)], fill=(255, 210, 60, 255))
    d.polygon([(8, 13), (29, 13), (29, 6)], fill=(236, 168, 30, 255))
    for x in (6, 12, 18, 24):
        d.line([(x, 13), (x + 1, 13 - (x * 11) // 29)], fill=(250, 250, 250, 255))
    d.rectangle([0, 12, 29, 13], fill=(120, 100, 70, 255))
    return _outline(img)


# ------------------------------------------------------------------ targets

def mailbox():
    img, d = _canvas(16, 26)
    d.rectangle([7, 12, 9, 25], fill=WOOD)  # post
    d.rectangle([3, 24, 12, 25], fill=WOOD_DARK)
    d.rounded_rectangle([1, 2, 14, 13], radius=4, fill=BLUE)
    d.rectangle([1, 8, 14, 13], fill=BLUE)
    d.line([(3, 4), (12, 4)], fill=(150, 200, 255, 255))
    d.rectangle([5, 8, 10, 9], fill=(30, 40, 90, 255))  # the slot
    d.rectangle([13, 0, 14, 7], fill=RED)  # the flag
    d.rectangle([11, 0, 14, 2], fill=RED)
    return _outline(img)


def statue():
    img, d = _canvas(20, 38)
    stone, shade = (200, 204, 212, 255), (150, 154, 170, 255)
    d.rectangle([1, 28, 18, 37], fill=shade)  # pedestal
    d.rectangle([0, 27, 19, 29], fill=stone)
    d.rectangle([5, 14, 14, 27], fill=stone)  # body
    d.rectangle([6, 14, 8, 26], fill=(226, 230, 238, 255))
    d.line([(14, 16), (18, 8)], fill=stone, width=3)  # the arm up (a hero pose)
    d.ellipse([6, 3, 14, 13], fill=stone)  # head
    d.rectangle([5, 1, 14, 3], fill=shade)  # a stony hat
    _eye(d, 8, 7, True)
    _eye(d, 11, 7, True)
    d.rectangle([8, 11, 11, 11], fill=shade)  # a flat stone mouth, waiting for the chalk smile
    return _outline(img)


def neighbor(frame):
    """A neighbor snoring in a deck chair with a big hat over his face. 2 is awake and laughing."""
    img, d = _canvas(26, 26)
    chair, stripe = (236, 160, 60, 255), (250, 230, 190, 255)
    d.polygon([(2, 24), (6, 12), (12, 12), (10, 24)], fill=chair)  # chair back
    d.rectangle([4, 20, 24, 23], fill=stripe)
    d.rectangle([4, 20, 24, 20], fill=chair)
    d.line([(6, 23), (4, 25)], fill=WOOD_DARK)
    d.line([(22, 23), (24, 25)], fill=WOOD_DARK)
    d.rectangle([7, 12, 17, 21], fill=(80, 170, 120, 255))  # shirt
    d.rectangle([17, 17, 25, 20], fill=(70, 80, 130, 255))  # legs out
    d.rectangle([24, 18, 25, 21], fill=(250, 250, 250, 255))  # shoes
    lift = 1 if frame == 1 else 0
    d.ellipse([7, 3, 17, 13], fill=SKIN)  # head
    if frame == 2:
        _eye(d, 9, 6, True)
        _eye(d, 13, 6, True)
        d.rectangle([9, 9, 14, 11], fill=(230, 80, 90, 255))  # a big laugh
        d.rectangle([9, 9, 14, 9], fill=WHITE)
        d.rectangle([14, 0, 21, 2], fill=YELLOW)  # the hat flew off (it floats beside him)
        d.rectangle([12, 2, 23, 3], fill=(236, 190, 70, 255))
    else:
        d.polygon([(4, 7 - lift), (20, 7 - lift), (17, 1 - lift), (8, 1 - lift)], fill=(236, 190, 70, 255))  # the hat over his face
        d.rectangle([4, 7 - lift, 20, 8 - lift], fill=(190, 130, 50, 255))
        d.rectangle([8, 3 - lift, 16, 4 - lift], fill=RED)
    d.rectangle([6, 14, 8, 17], fill=SKIN)  # a hand on his tummy
    return _outline(img)


def pigeons(frame):
    img, d = _canvas(28, 14)
    for ox, oy in ((0, 3), (10, 5), (19, 2)):
        d.ellipse([ox + 1, oy + 3, ox + 8, oy + 9], fill=(160, 166, 184, 255))
        d.ellipse([ox + 5, oy + 1, ox + 9, oy + 5], fill=(110, 116, 140, 255))
        d.rectangle([ox + 9, oy + 3, ox + 10, oy + 3], fill=YELLOW)  # beak
        d.point((ox + 7, oy + 2), fill=K)
        d.rectangle([ox + 3, oy + 9, ox + 3, oy + 10], fill=(230, 130, 90, 255))
        d.rectangle([ox + 6, oy + 9, ox + 6, oy + 10], fill=(230, 130, 90, 255))
        d.rectangle([ox + 2, oy + (3 if frame else 5), ox + 5, oy + (4 if frame else 6)], fill=(196, 202, 220, 255))
    return _outline(img)


def pigeon_fly(frame):
    img, d = _canvas(14, 10)
    d.ellipse([3, 4, 10, 8], fill=(160, 166, 184, 255))
    d.ellipse([8, 3, 12, 6], fill=(110, 116, 140, 255))
    d.point((11, 4), fill=K)
    d.rectangle([12, 5, 13, 5], fill=YELLOW)
    wing = [(4, 5), (2, 0), (8, 4)] if frame else [(4, 6), (1, 9), (8, 7)]
    d.polygon(wing, fill=(196, 202, 220, 255))
    return _outline(img)


# ------------------------------------------------------------------ tag effects (all harmless and funny)

def sticker():
    img, d = _canvas(10, 10)
    d.ellipse([0, 0, 9, 9], fill=YELLOW)
    d.ellipse([1, 1, 8, 8], fill=(255, 238, 120, 255))
    _eye(d, 3, 3)
    _eye(d, 6, 3)
    d.line([(3, 6), (4, 7)], fill=K)
    d.line([(4, 7), (5, 7)], fill=K)
    d.line([(5, 7), (6, 6)], fill=K)
    return _outline(img)


def balloon():
    img, d = _canvas(12, 18)
    d.ellipse([1, 0, 10, 12], fill=PINK)
    d.polygon([(5, 12), (7, 12), (6, 14)], fill=PINK)
    d.ellipse([3, 2, 5, 5], fill=(255, 210, 220, 255))
    d.line([(6, 14), (5, 16), (7, 17)], fill=K)
    return _outline(img)


def splash():
    img, d = _canvas(22, 14)
    d.ellipse([3, 5, 18, 13], fill=WATER)
    d.ellipse([6, 7, 14, 12], fill=WATER_DARK)
    for x, y, r in ((1, 3, 2), (9, 0, 2), (17, 2, 2), (20, 7, 1), (0, 8, 1)):
        d.ellipse([x, y, x + r, y + r], fill=WATER)
    d.ellipse([5, 6, 8, 8], fill=(220, 245, 255, 255))
    return _outline(img)


def chalk():
    img, d = _canvas(14, 8)
    d.line([(1, 1), (2, 5), (7, 6), (11, 5), (12, 1)], fill=WHITE, width=1)  # a big chalk smile
    d.point((0, 0), fill=WHITE)
    d.point((13, 0), fill=WHITE)
    return _outline(img)


def build(sprite, pal, top, psprite, ppal):
    """sprite and pal are gen_assets' helpers; top is Pedro's torso map and ppal his palette."""
    out = {"sk_board": board(), "sk_hydrant": hydrant(), "sk_trash": trash(), "sk_cone": cone(), "sk_fence": fence(),
           "sk_bench": bench(), "sk_ramp": ramp(), "sk_mailbox": mailbox(), "sk_statue": statue(), "sk_sticker": sticker(),
           "sk_balloon": balloon(), "sk_splash": splash(), "sk_chalk": chalk()}
    for f in range(3):
        out["pedro_skate_%d" % f] = pedro_skate(f, psprite, top, ppal)
        out["sk_neighbor_%d" % f] = neighbor(f)
    for f in range(2):
        out["sk_dog_%d" % f] = dog(f)
        out["sk_pigeons_%d" % f] = pigeons(f)
        out["sk_pigeon_fly_%d" % f] = pigeon_fly(f)
    return out
