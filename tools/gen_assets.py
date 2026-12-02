#!/usr/bin/env python3
"""Generates every asset of the game: pixel art sprites (PNG), the pixel font,
the launcher icon and the chiptune sounds (WAV).

All art is original and drawn here from text maps, so the look stays consistent.
Run:  python3 tools/gen_assets.py          (writes into android/app/src/main/res)
      python3 tools/gen_assets.py --preview (also writes dist/preview/sheet.png)
"""
import math
import os
import random
import struct
import sys
import wave

from PIL import Image, ImageDraw

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
RES = os.path.join(ROOT, "android", "app", "src", "main", "res")
DRAW = os.path.join(RES, "drawable-nodpi")
RAW = os.path.join(RES, "raw")

PAL = {
    "K": (43, 29, 26),     # outline
    "W": (255, 255, 255),
    # boy (from the reference photo: brown hair, red jersey, blue stripe, black shorts, blue shoes)
    "H": (122, 74, 38), "h": (84, 50, 26),
    "S": (246, 204, 166), "s": (224, 160, 122),
    "R": (220, 40, 48), "r": (160, 24, 42),
    "B": (42, 63, 168),
    "N": (29, 29, 41),
    "U": (61, 123, 224),
    "Y": (246, 194, 43), "y": (201, 142, 18),
    # dad
    "D": (74, 47, 27),
    "A": (234, 178, 136), "a": (200, 140, 100),
    "T": (47, 163, 154), "t": (31, 116, 110),
    "J": (52, 80, 140), "j": (37, 58, 102),
    "G": (236, 236, 236), "L": (150, 150, 150),
    # friends on the way
    "Z": (139, 211, 91), "z": (95, 165, 58),
    "p": (255, 150, 170),
    "P": (138, 82, 201),
    "n": (130, 90, 60),
    "M": (176, 92, 214), "m": (130, 60, 170),
    "O": (185, 119, 59), "o": (138, 83, 40),
    "Q": (243, 217, 168),
    "g": (154, 160, 168), "k": (59, 63, 70),
    "X": (201, 160, 102),
    "V": (63, 191, 63),
    "C": (255, 210, 58), "c": (215, 154, 18),
}


def sprite(rows, name=None):
    width = max(len(r) for r in rows)
    for r in rows:
        if len(r) != width and name:
            print(f"  note: {name} row padded: {r!r}")
    img = Image.new("RGBA", (width, len(rows)), (0, 0, 0, 0))
    for y, row in enumerate(rows):
        for x, ch in enumerate(row.ljust(width, ".")):
            if ch != ".":
                img.putpixel((x, y), PAL[ch] + (255,))
    return img


# ---------------------------------------------------------------- the boy (12 x 20, faces right)
KID_TOP = [
    "...KKKKKK...",
    "..KHHHHHHK..",
    ".KHHHHHHHHK.",
    ".KHHHHHHHHHK",
    ".KHHHSSSSHHK",
    ".KHHSSSSKSK.",
    ".KHSSSSSKSK.",
    "..KSsSSSSSK.",
    "..KSSSSKKSK.",
    "...KKSSSSK..",
    "..KZKzRBRK..",  # the green school backpack on his back (left), with a strap over the shoulder
    ".KZZKzRBBRK.",
    ".KZzKRBBRRK.",
    ".KZzKBBRRRK.",
    ".KKKKRRRRRK.",
]
KID_LEGS = [
    ["...KNNNNNK..",
     "...KNNKNNK..",
     "..KWK..KWK..",
     "..KUUK.KUUK.",
     "..KKKK.KKKK."],
    ["...KNNNNNK..",
     "....KNNNK...",
     "....KWWWK...",
     "....KUUUUK..",
     "....KKKKKK.."],
]

# ---------------------------------------------------------------- dad (16 x 32, faces right)
DAD_TOP = [  # clean shaven, short dark hair
    "....KKKKKK......",
    "...KDDDDDDK.....",
    "..KDDDDDDDDK....",
    "..KDDDDDDDDDK...",
    "..KDDAAAAADDK...",
    "..KDAAAAAKAAK...",
    "..KDaAAAAKAAK...",
    "..KAAAAAAAAAAK..",
    "..KAAAAAAAAAK...",
    "...KAAAAKKKAK...",
    "...KAAAAAAAK....",
    "....KKAAAKK.....",
    ".....KKAAKK.....",
    "...KKTTTTTTKK...",
    "..KTTTTTTTTTTK..",
    "..KTtTTTTTTTtK..",
    "..KTtTTTTTTTtK..",
    "..KTtTTTTTTTtK..",
    "..KAKTTTTTTKAK..",
    "..KAKTTTTTTKAK..",
    "...K.KTTTTTK.K..",
    ".....KJJJJJK....",
    ".....KJJJJJK....",
]
DAD_LEGS = [
    ["....KJJjJJJK....",
     "...KJJJKKJJJK...",
     "...KJJK..KJJK...",
     "..KJJK....KJJK..",
     "..KJJK....KJJK..",
     "..KjK......KjK..",
     "..KGGK.....KGGK.",
     "..KGGGK....KGGGK",
     "..KLLLK....KLLLK"],
    ["....KJJjJJJK....",
     "....KJJJJJJK....",
     "....KJJJJJJK....",
     ".....KJJJJK.....",
     ".....KJJJJK.....",
     ".....KjjjjK.....",
     ".....KGGGGK.....",
     ".....KGGGGGK....",
     ".....KLLLLLK...."],
]

DAD_JUMP_LEGS = [
    "....KJJjJJJK....",
    "...KJJJJJJJJK...",
    "..KJJJKKKJJJJK..",
    "..KJJK...KJJJK..",
    "..KjK....KJJK...",
    ".KGGK....KjK....",
    ".KGGGK..KGGK....",
    ".KLLLK..KGGGK...",
    "........KLLLK...",
]
KID_JUMP_LEGS = [
    "...KNNNNNK..",
    "..KNNKKNNK..",
    "..KWK..KWK..",
    ".KUUK..KUUK.",
    ".KKKK..KKKK.",
]

# ---------------------------------------------------------------- funny zombie (faces left)
ZOMBIE_TOP = [
    "....KKKKKK....",
    "...KZZZZZZK...",
    "..KZZZZZZZZK..",
    "..KZWWZZWWZK..",
    "..KZWKZZWKZK..",
    "..KZpZZZZpZK..",
    "..KZKZZZZKZK..",
    "..KZZKKKKZZK..",
    "...KZZZZZZK...",
    "KKKKPPPPPPK...",
    "KZZZPPPPPPPK..",
    "KKKKPPPPPPPK..",
    "...KPPPPPPPK..",
    "...KPPPPPPZK..",
    "...KPPPPPPKK..",
]
ZOMBIE_LEGS = [
    ["....KnnnnnK...",
     "....KnnKnnK...",
     "....KnK.KnK...",
     "....KnK.KnK...",
     "....KZK.KZK...",
     "...KZZK.KZZK..",
     "...KKKK.KKKK.."],
    ["....KnnnnnK...",
     ".....KnnnK....",
     ".....KnnnK....",
     ".....KnKnK....",
     ".....KZKZK....",
     "....KZZKZZK...",
     "....KKKKKKK..."],
]

MONSTER = [
    "..K........K..",
    "..KK......KK..",
    "...KKKKKKKK...",
    "..KMMMMMMMMK..",
    ".KMMWWWWMMMMK.",
    ".KMWWKKWWMMMK.",
    ".KMWWKKWWMMMK.",
    ".KMMWWWWMMMMK.",
    ".KMMMKKKKMMMK.",
    ".KMMMMMMMMMMK.",
    "..KmmmmmmmmK..",
    "..KK.KK.KK.K..",
]

DOG_TOP = [
    "..KK..............",
    ".KooK.............",
    "KOOOOK............",
    "KKOWKOK...........",
    "KOOOOOKKKKKKKKK.K.",
    ".KppOOOOOOOOOOOKOK",
    "..KpKOOOOOOOOOOOK.",
    "....KOQQQQQQQOOK..",
    "....KOOKKKKKKOOK..",
]
DOG_LEGS = [
    ["....KOK......KOK..",
     "...KOK......KOK...",
     "...KK.......KK...."],
    ["....KOK......KOK..",
     ".....KOK......KOK.",
     "......KK.......KK."],
]

RACCOON_TOP = [
    "..KK....KK......",
    ".KgK....KgK.....",
    ".KggKKKKggK.....",
    "KgWWggggWWgK....",
    "KkkkkggkkkkK....",
    "KkWKkggkWKkK....",
    "KkkkkggkkkkK....",
    "KKgWWWWWWgKK....",
    ".KKWWKKWWKK.....",
    "..KKWWWWKK...KK.",
    "..KggggggK..KgkK",
    ".KgKggggggK.KkgK",
    "KgK.KggggggKKgkK",
    "KK..KggggggKgkK.",
    "....KgggggggkK..",
    "....KggggggKK...",
]
RACCOON_LEGS = [
    ["....KggKggK.....",
     "....KgK.KgK.....",
     "...KkkK.KkkK....",
     "...KKKK.KKKK...."],
    ["....KggKggK.....",
     ".....KgKgK......",
     ".....KkKkK......",
     ".....KKKKK......"],
]

SACK = [
    "...KK...",
    "..KXXK..",
    ".KKKKKK.",
    "KXXXXXXK",
    "KXXCXXXK",
    "KXXXXXXK",
    ".KXXXXK.",
    "..KKKK..",
]

BOX = [
    "KKKKKKKKKKKK",
    "KOOOOOOOOOOK",
    "KOooOOOOooOK",
    "KOOoOOOOoOOK",
    "KOOOoOOoOOOK",
    "KOOOOooOOOOK",
    "KOOOOooOOOOK",
    "KOOOoOOoOOOK",
    "KOOoOOOOoOOK",
    "KOooOOOOooOK",
    "KOOOOOOOOOOK",
    "KKKKKKKKKKKK",
]

HEART = [
    ".KK.KK.",
    "KRRKRRK",
    "KRWRRRK",
    "KRRRRRK",
    ".KRRRK.",
    "..KRK..",
    "...K...",
]

STAR = [
    "...K...",
    "..KCK..",
    "KKKCKKK",
    "KCCCCCK",
    ".KCCCK.",
    ".KCKCK.",
    ".KK.KK.",
]

COIN = [
    "..KKKK..",
    ".KCCCCK.",
    "KCCWCCcK",
    "KCWCCCcK",
    "KCCCCCcK",
    "KCCCCcck",
    ".KccccK.",
    "..KKKK..",
]


def fruit_apple():
    return sprite([
        ".....D....",
        "....DVV...",
        "..KKDKKK..",
        ".KRRRRRWK.",
        "KRRRRRRRWK",
        "KRRRRRRRRK",
        "KRRRRRRRRK",
        "KrRRRRRRrK",
        ".KrRRRRrK.",
        "..KKKKKK..",
    ])


def fruit_banana():
    return sprite([
        "........KK",
        ".......KDK",
        "......KYK.",
        ".....KYYK.",
        "....KYYYK.",
        "KK.KYYYyK.",
        "KYKYYYyK..",
        ".KYYYYyK..",
        "..KyyyK...",
        "...KKK....",
    ])


def fruit_orange():
    pal_o = {"F": (255, 150, 30), "f": (220, 110, 10)}
    PAL.update(pal_o)
    return sprite([
        "....VV....",
        "..KKDKKK..",
        ".KFFFFFWK.",
        "KFFfFFFFWK",
        "KFFFFFfFFK",
        "KFfFFFFFFK",
        "KFFFFfFFFK",
        "KfFFFFFFfK",
        ".KfFFFFfK.",
        "..KKKKKK..",
    ])


def fruit_strawberry():
    return sprite([
        "...VVVV...",
        "..VVVVVV..",
        ".KKVVVVKK.",
        "KRRRRRRRRK",
        "KRYRRRYRRK",
        "KRRRYRRRYK",
        ".KYRRRYRK.",
        ".KRRYRRRK.",
        "..KRRRYK..",
        "...KKKK...",
    ])


def speaker(on):
    rows = [
        "......K.....",
        ".....KK.....",
        "KKKKKWK.....",
        "KWWWWWK.....",
        "KWWWWWK.....",
        "KWWWWWK.....",
        "KKKKKWK.....",
        ".....KK.....",
        "......K.....",
    ]
    img = sprite(rows)
    d = ImageDraw.Draw(img)
    if on:
        for x, y0, y1 in ((8, 3, 5), (10, 1, 7)):
            d.line([(x, y0), (x, y1)], fill=PAL["W"] + (255,))
    else:
        d.line([(7, 2), (11, 6)], fill=(230, 60, 60, 255))
        d.line([(11, 2), (7, 6)], fill=(230, 60, 60, 255))
    return img


# ---------------------------------------------------------------- vehicles and road things (drawn with polygons)
STEEL, STEEL_DARK, GLASS = (190, 198, 206, 255), (140, 148, 158, 255), (40, 48, 60, 255)
OUT = PAL["K"] + (255,)


def truck_side():
    k = 1.4
    w, h = int(60 * k) + 2, int(26 * k) + 2
    img = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    P = lambda pts: [(x * k + 1, y * k + 1) for x, y in pts]
    d.polygon(P([(1, 8), (30, 2), (59, 12), (59, 19), (1, 19)]), fill=STEEL, outline=OUT)
    d.polygon(P([(2, 15), (58, 15), (58, 19), (2, 19)]), fill=STEEL_DARK)
    d.polygon(P([(18, 6), (30, 3.2), (47, 8.2), (47, 9.5), (18, 9.5)]), fill=GLASS)
    d.line(P([(31, 4), (31, 9.5)]), fill=STEEL_DARK)
    d.line(P([(55, 11.2), (59, 12.2)]), fill=(255, 255, 255, 255), width=2)
    d.line(P([(1.5, 9), (1.5, 12)]), fill=(255, 50, 60, 255), width=2)
    for cx in (12, 47):
        d.polygon(P([(cx - 7, 19.5), (cx - 5, 13.5), (cx + 5, 13.5), (cx + 7, 19.5)]), fill=(30, 30, 36, 255))
        r = 5.2 * k
        x0, y0 = cx * k + 1, 20 * k + 1
        d.ellipse([x0 - r, y0 - r, x0 + r, y0 + r], fill=(25, 25, 28, 255))
        d.ellipse([x0 - 2.2 * k, y0 - 2.2 * k, x0 + 2.2 * k, y0 + 2.2 * k], fill=(170, 175, 185, 255))
    return img


def truck_rear():
    img = Image.new("RGBA", (46, 32), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    d.rectangle([3, 23, 10, 31], fill=(25, 25, 28, 255))
    d.rectangle([35, 23, 42, 31], fill=(25, 25, 28, 255))
    d.polygon([(11, 1), (34, 1), (44, 12), (44, 26), (1, 26), (1, 12)], fill=STEEL, outline=OUT)
    d.polygon([(13, 3), (32, 3), (39, 10), (6, 10)], fill=GLASS)
    d.rectangle([2, 13, 43, 14], fill=(255, 40, 60, 255))
    d.rectangle([2, 20, 43, 25], fill=STEEL_DARK)
    d.rectangle([18, 17, 27, 18], fill=(90, 96, 104, 255))
    return img


def car_rear(body):
    img = Image.new("RGBA", (30, 22), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    dark = tuple(int(c * 0.7) for c in body[:3]) + (255,)
    d.rectangle([2, 16, 7, 21], fill=(25, 25, 28, 255))
    d.rectangle([22, 16, 27, 21], fill=(25, 25, 28, 255))
    d.rounded_rectangle([5, 1, 24, 10], radius=3, fill=body, outline=OUT)
    d.rectangle([7, 3, 22, 8], fill=GLASS)
    d.rounded_rectangle([0, 8, 29, 18], radius=2, fill=body, outline=OUT)
    d.rectangle([1, 15, 28, 17], fill=dark)
    d.rectangle([2, 11, 6, 12], fill=(255, 60, 60, 255))
    d.rectangle([23, 11, 27, 12], fill=(255, 60, 60, 255))
    d.rectangle([11, 13, 18, 14], fill=(240, 240, 240, 255))
    return img


def cone():
    return sprite([
        "....KK....",
        "...KFFK...",
        "...KFFK...",
        "..KWWWWK..",
        "..KFFFFK..",
        "..KFFFFK..",
        ".KWWWWWWK.",
        ".KFFFFFFK.",
        ".KFFFFFFK.",
        "KKKKKKKKKK",
        "KkkkkkkkkK",
        "KKKKKKKKKK",
    ])


def ramp():
    img = Image.new("RGBA", (32, 12), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    d.polygon([(6, 0), (25, 0), (31, 11), (0, 11)], fill=(255, 210, 40, 255), outline=OUT)
    for x in range(2, 30, 7):
        d.polygon([(x, 10), (x + 3, 2), (x + 5, 2), (x + 2, 10)], fill=(40, 40, 40, 255))
    return img


def spring(open_):
    img = Image.new("RGBA", (14, 14), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    top = 1 if open_ else 7
    for y in range(top + 3, 12, 2):
        d.line([(3, y), (10, y)], fill=(150, 150, 160, 255))
    d.rectangle([1, top, 12, top + 2], fill=(230, 50, 50, 255), outline=OUT)
    d.rectangle([0, 11, 13, 13], fill=(70, 70, 80, 255), outline=OUT)
    return img


def tree_d():
    img = Image.new("RGBA", (26, 36), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    d.rectangle([11, 22, 15, 35], fill=(138, 90, 43, 255), outline=OUT)
    d.ellipse([1, 1, 25, 27], fill=(60, 170, 75, 255), outline=OUT)
    d.ellipse([5, 5, 13, 12], fill=(110, 210, 120, 255))
    return img


def house_d(body, roof):
    img = Image.new("RGBA", (46, 40), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    d.rectangle([3, 16, 42, 39], fill=body, outline=OUT)
    d.polygon([(0, 17), (23, 1), (45, 17)], fill=roof, outline=OUT)
    d.rectangle([19, 26, 27, 39], fill=(156, 91, 46, 255), outline=OUT)
    d.rectangle([7, 21, 14, 28], fill=(191, 232, 255, 255), outline=OUT)
    d.rectangle([31, 21, 38, 28], fill=(191, 232, 255, 255), outline=OUT)
    return img


def building_d(body):
    img = Image.new("RGBA", (34, 62), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    d.rectangle([0, 0, 33, 61], fill=body, outline=OUT)
    for y in range(4, 54, 8):
        for x in range(4, 30, 8):
            d.rectangle([x, y, x + 4, y + 4], fill=(255, 243, 176, 255))
    d.rectangle([13, 52, 20, 61], fill=(60, 60, 70, 255))
    return img


def lamp_d():
    img = Image.new("RGBA", (10, 40), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    d.rectangle([4, 4, 5, 39], fill=(59, 63, 70, 255))
    d.rectangle([1, 0, 8, 4], fill=(255, 230, 128, 255), outline=OUT)
    return img


def light_d(green):
    img = Image.new("RGBA", (12, 44), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    d.rectangle([5, 18, 6, 43], fill=(59, 63, 70, 255))
    d.rectangle([1, 0, 10, 19], fill=(34, 37, 42, 255), outline=OUT)
    d.ellipse([3, 2, 8, 7], fill=(90, 40, 40, 255) if green else (255, 60, 60, 255))
    d.ellipse([3, 11, 8, 16], fill=(80, 255, 110, 255) if green else (40, 80, 50, 255))
    return img


def school_d():
    img = Image.new("RGBA", (104, 78), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    d.rectangle([93, 2, 94, 77], fill=(110, 110, 110, 255))
    d.rectangle([95, 3, 103, 9], fill=(46, 155, 78, 255))
    d.rectangle([4, 26, 90, 77], fill=(245, 185, 66, 255), outline=OUT)
    d.polygon([(0, 27), (47, 6), (94, 27)], fill=(217, 83, 79, 255), outline=OUT)
    d.ellipse([43, 13, 51, 21], fill=(255, 210, 58, 255), outline=OUT)
    d.rectangle([22, 30, 72, 41], fill=(61, 123, 224, 255), outline=OUT)
    x = 47 - (6 * 6 - 1) // 2
    for ch in "ESCOLA":
        for yy, row in enumerate(FONT[ch]):
            for xx, c in enumerate(row):
                if c == "#":
                    img.putpixel((x + xx, 32 + yy), (255, 255, 255, 255))
        x += 6
    for wx in (10, 74):
        d.rectangle([wx, 46, wx + 10, 56], fill=(191, 232, 255, 255), outline=OUT)
    d.rectangle([38, 52, 56, 77], fill=(156, 91, 46, 255), outline=OUT)
    return img


def plank():
    return sprite(["KKKKKK", "KOOooK", "KKKKKK"])


# ---------------------------------------------------------------- plane, jeep, airport and the sky


def plane_rear():
    img = Image.new("RGBA", (56, 30), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    red, white, blue = (230, 57, 53, 255), (250, 250, 250, 255), (61, 123, 224, 255)
    d.polygon([(1, 17), (27, 14), (29, 14), (55, 17), (55, 20), (29, 18), (27, 18), (1, 20)], fill=white, outline=OUT)
    d.rectangle([1, 17, 6, 20], fill=red)
    d.rectangle([50, 17, 55, 20], fill=red)
    d.polygon([(19, 8), (37, 8), (37, 10), (19, 10)], fill=white, outline=OUT)
    d.polygon([(26, 0), (30, 0), (31, 12), (25, 12)], fill=red, outline=OUT)
    d.ellipse([20, 9, 36, 25], fill=white, outline=OUT)
    d.ellipse([24, 12, 32, 17], fill=blue)
    d.rectangle([21, 19, 35, 20], fill=red)
    d.ellipse([26, 22, 30, 26], fill=(60, 60, 60, 255))
    return img


def jeep_rear():
    img = Image.new("RGBA", (42, 34), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    green, dark = (76, 140, 60, 255), (52, 100, 42, 255)
    d.rectangle([2, 24, 10, 33], fill=(25, 25, 28, 255))
    d.rectangle([31, 24, 39, 33], fill=(25, 25, 28, 255))
    d.line([(6, 3), (6, 12)], fill=(40, 40, 44, 255), width=2)
    d.line([(35, 3), (35, 12)], fill=(40, 40, 44, 255), width=2)
    d.line([(6, 3), (35, 3)], fill=(40, 40, 44, 255), width=2)
    d.rectangle([1, 12, 40, 27], fill=green, outline=OUT)
    d.rectangle([2, 22, 39, 26], fill=dark)
    d.ellipse([14, 11, 27, 24], fill=(30, 30, 34, 255), outline=OUT)
    d.ellipse([18, 15, 23, 20], fill=(150, 150, 155, 255))
    d.rectangle([2, 14, 5, 17], fill=(255, 60, 60, 255))
    d.rectangle([36, 14, 39, 17], fill=(255, 60, 60, 255))
    return img


def jeep_side():
    img = Image.new("RGBA", (66, 36), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    green, dark = (76, 140, 60, 255), (52, 100, 42, 255)
    d.line([(20, 4), (30, 4), (34, 14)], fill=(40, 40, 44, 255), width=2)
    d.polygon([(2, 14), (40, 14), (46, 18), (63, 18), (63, 28), (2, 28)], fill=green, outline=OUT)
    d.rectangle([3, 24, 62, 27], fill=dark)
    d.polygon([(40, 14), (44, 6), (46, 6), (46, 18)], fill=(170, 220, 250, 255), outline=OUT)
    d.ellipse([0, 15, 8, 25], fill=(30, 30, 34, 255))
    for cx in (14, 52):
        d.ellipse([cx - 7, 21, cx + 7, 35], fill=(25, 25, 28, 255))
        d.ellipse([cx - 3, 25, cx + 3, 31], fill=(170, 175, 185, 255))
    d.rectangle([60, 19, 63, 21], fill=(255, 240, 150, 255))
    return img


def airport():
    img = Image.new("RGBA", (120, 70), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    d.rectangle([92, 6, 101, 69], fill=(220, 224, 230, 255), outline=OUT)
    d.polygon([(88, 2), (105, 2), (103, 12), (90, 12)], fill=(90, 200, 230, 255), outline=OUT)
    d.rectangle([2, 34, 112, 69], fill=(225, 230, 238, 255), outline=OUT)
    d.polygon([(0, 35), (20, 22), (94, 22), (114, 35)], fill=(61, 123, 224, 255), outline=OUT)
    for x in range(8, 104, 10):
        d.rectangle([x, 42, x + 6, 56], fill=(120, 200, 240, 255), outline=OUT)
    d.rectangle([48, 58, 64, 69], fill=(90, 90, 100, 255), outline=OUT)
    # a little plane on the roof sign
    d.polygon([(40, 27), (72, 27), (74, 29), (40, 31)], fill=(250, 250, 250, 255), outline=OUT)
    d.polygon([(52, 24), (58, 24), (60, 34), (54, 34)], fill=(250, 250, 250, 255), outline=OUT)
    d.polygon([(40, 24), (43, 24), (44, 28), (40, 28)], fill=(230, 57, 53, 255), outline=OUT)
    return img


def mountain():
    img = Image.new("RGBA", (64, 52), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    d.polygon([(0, 51), (30, 1), (63, 51)], fill=(124, 110, 140, 255), outline=OUT)
    d.polygon([(30, 1), (63, 51), (40, 51)], fill=(98, 86, 114, 255))
    d.polygon([(22, 14), (30, 1), (39, 15), (34, 12), (30, 16), (26, 12)], fill=(250, 250, 255, 255))
    return img


def bird(up):
    rows = [
        "K.......K..",
        "KK.....KK..",
        ".KK...KK...",
        "..KBBBBK...",
        ".KBBWKBBKF.",
        ".KBBBBBBKFF",
        "..KKKKKK...",
    ] if up else [
        "...........",
        "...........",
        "...KKKKK...",
        "..KBBBBBK..",
        "KKBBWKBBKF.",
        "KBKBBBBKBKFF",
        "K..KKKK..K.",
    ]
    PAL["F"] = (255, 170, 30)
    return sprite(rows)


def balloon():
    img = Image.new("RGBA", (24, 34), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    colors = [(255, 82, 82, 255), (255, 210, 58, 255), (79, 195, 247, 255), (126, 217, 87, 255)]
    d.ellipse([1, 0, 22, 22], fill=colors[0], outline=OUT)
    for i, col in enumerate(colors[1:]):
        x0 = 5 + i * 5
        d.ellipse([x0, 1, x0 + 4, 21], fill=col)
    d.line([(6, 20), (9, 27)], fill=OUT)
    d.line([(17, 20), (14, 27)], fill=OUT)
    d.rectangle([8, 27, 15, 33], fill=(160, 110, 60, 255), outline=OUT)
    return img


def cloud_d():
    img = Image.new("RGBA", (40, 20), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    for box in ([0, 8, 16, 19], [8, 2, 26, 19], [20, 5, 36, 19], [28, 10, 39, 19]):
        d.ellipse(box, fill=(255, 255, 255, 230))
    return img


def rock():
    img = Image.new("RGBA", (18, 13), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    d.polygon([(0, 12), (2, 4), (7, 0), (13, 1), (17, 6), (17, 12)], fill=(150, 145, 140, 255), outline=OUT)
    d.line([(5, 4), (9, 3)], fill=(200, 196, 190, 255))
    return img


def ticket():
    img = Image.new("RGBA", (14, 9), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    d.rectangle([0, 0, 13, 8], fill=(255, 200, 40, 255), outline=OUT)
    d.line([(9, 1), (9, 7)], fill=(200, 140, 20, 255))
    d.polygon([(2, 4), (7, 3), (7, 5)], fill=(61, 123, 224, 255))
    d.line([(4, 2), (5, 6)], fill=(61, 123, 224, 255))
    return img


def sign_plane():
    img = Image.new("RGBA", (22, 30), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    d.rectangle([10, 14, 11, 29], fill=(80, 80, 90, 255))
    d.rectangle([0, 0, 21, 15], fill=(61, 123, 224, 255), outline=OUT)
    d.polygon([(3, 8), (18, 7), (18, 9)], fill=(255, 255, 255, 255))
    d.polygon([(9, 3), (11, 3), (13, 13), (11, 13)], fill=(255, 255, 255, 255))
    return img


def bush_d():
    img = Image.new("RGBA", (26, 14), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    d.ellipse([0, 2, 25, 13], fill=(70, 160, 60, 255), outline=OUT)
    d.ellipse([4, 4, 10, 8], fill=(120, 210, 110, 255))
    return img


# ---------------------------------------------------------------- v4: who takes the boy to school
# Generic letters in these maps, colored per person: D/d hair, A/a skin, T/t shirt, w print, J/j pants,
# G/L shoes, E/e glasses frame and lens.
def psprite(rows, pal, name):
    width = max(len(r) for r in rows)
    for r in rows:
        assert len(r) == width, f"{name}: row {r!r} is {len(r)} wide, expected {width}"
    merged = dict(PAL)
    merged.update(pal)
    img = Image.new("RGBA", (width, len(rows)), (0, 0, 0, 0))
    for y, row in enumerate(rows):
        for x, ch in enumerate(row):
            if ch != ".":
                img.putpixel((x, y), merged[ch] + (255,))
    return img


SHIRT_ROWS = [
    "...KKTTTTTTKK...",
    "..KTTTTTTTTTTK..",
    "..KTtTTTTTTTtK..",
    "..KTtTTTTTTTtK..",
    "..KTtTTTTTTTtK..",
    "..KAKTTTTTTKAK..",
    "..KAKTTTTTTKAK..",
    "...K.KTTTTTK.K..",
    ".....KJJJJJK....",
    ".....KJJJJJK....",
]
FACE_ROWS = [  # rows 8..12 of an adult face (chin, smile, neck)
    "..KAAAAAAAAAK...",
    "...KAAAAAllAK...",
    "...KAAAAAAAK....",
    "....KKAAAKK.....",
    ".....KKAAKK.....",
]

TANK_TOP_ROWS = [  # tank top: thin straps, bare shoulders and arms
    "...KAATAATAAK...",
    "..KAAATTTTAAAK..",
    "..KAKTTTTTTKAK..",
    "..KAKTTTTTTKAK..",
    "..KAKTTTTTTKAK..",
    "..KAKTTTTTTKAK..",
    "..KAKTTTTTTKAK..",
    "...K.KTTTTTK.K..",
    ".....KJJJJJK....",
    ".....KJJJJJK....",
]
PAPAI_TOP = DAD_TOP[:9] + ["...KAAAAAllAK..."] + DAD_TOP[10:13] + TANK_TOP_ROWS


def shorts(legs, covered):
    """Legs in shorts: the rows after the first `covered` ones show the skin instead of the pants."""
    return [r if i < covered else r.replace("J", "A").replace("j", "A") for i, r in enumerate(legs)]


def socks(legs, rows=2):
    """White short ankle socks: the `rows` skin rows right above every sneaker (G) turn white (W)."""
    out = [list(r) for r in legs]
    for x in range(max(len(r) for r in legs)):
        shoe = next((i for i, r in enumerate(legs) if x < len(r) and r[x] in "GL"), None)
        if shoe is None:
            continue
        for i in range(max(0, shoe - rows), shoe):
            if out[i][x] in "Aa":
                out[i][x] = "W"
    return ["".join(r) for r in out]


def tall(legs):
    """Two more rows of leg (the grandpa and the tall grandma are taller than the others)."""
    return legs[:4] + [legs[3]] * 2 + legs[4:]


def tall_all(frames):
    return [tall(f) for f in frames]


def tall_jump(legs):
    return legs[:3] + [legs[3]] * 2 + legs[3:]


PAPAI_LEGS = [socks(shorts(f, 3)) for f in DAD_LEGS]
PAPAI_JUMP_LEGS = socks(shorts(DAD_JUMP_LEGS, 2))
MAMAE_TOP = [  # the teacher: hair in a bun, round glasses, cream blouse under a cardigan, a book in the hand
    "....KKKKKK......",
    ".KKKDDDDDDK.....",
    "KDDDDDDDDDDK....",
    "KDDdDDDDDDDDK...",
    ".KKKDDAAAAADDK..",
    "...KDAAAEEEAAK..",
    "...KDaAEeKeEAK..",
    "...KAAAAEEEAAK..",
    "...KDAAAAAAAK...",
    "...KAAAAAllAK...",
    "....KKAAAAK.....",
    ".....KKAAKK.....",
    ".....KKAAKK.....",
    "...KKTwwwwTKK...",
    "..KTTTwwwwTTTK..",
    "..KTtTTwwTTTtK..",
    "..KTtTTTwTTKKKK.",
    "..KTtTTTTTTKOOK.",
    "..KAKTTTTTTKOoK.",
    "..KAKTTTTTTKOOK.",
    "...K.KTTTTTKKKK.",
    ".....KJJJJJK....",
    "....KJJJJJJJK...",
]
MAMAE_LEGS = [  # a long pleated skirt down to the ankles, flat shoes peeking out
    ["....KJJjJJJK....",
     "...KJJJJjJJJK...",
     "...KJJjJJJJJK...",
     "..KJJJJJjJJJJK..",
     "..KJjJJJJJJjJK..",
     "..KJJJJJjJJJJK..",
     "..KjjjjjjjjjjK..",
     "...KGGK..KGGK...",
     "...KLLLK.KLLLK.."],
    ["....KJJjJJJK....",
     "....KJJJjJJK....",
     "...KJJjJJJJJK...",
     "...KJJJJJjJJK...",
     "..KJJjJJJJJJjK..",
     "..KJJJJjJJJJJK..",
     "..KjjjjjjjjjjK..",
     ".....KGGKGGK....",
     ".....KLLKLLK...."],
]
MAMAE_JUMP_LEGS = [
    "....KJJjJJJK....",
    "...KJJJJjJJJK...",
    "..KJJjJJJJJJJK..",
    ".KJJJJJJJjJJJJK.",
    ".KJjJJJJJJJJjJK.",
    ".KjjjjjjjjjjjjK.",
    "..KGGK....KGGK..",
    "..KGGGK..KGGGK..",
    "..KLLLK..KLLLK..",
]
TIA_TOP = [  # hippie: headband with a flower, long wavy hair, tie dye top
    "....KKKKKK......",
    "...KDDDDDDK.....",
    "..KHHFHHHHHK....",
    "..KDDDDDDDDDK...",
    ".KDDDDAAAAADK...",
    ".KDDDAAAEEEAK...",
    ".KDDDaAEeKeEK...",
    ".KDDKAAAEEEAAK..",
] + [".KD" + r[3:] for r in FACE_ROWS[:3]] + FACE_ROWS[3:] + [
    ".KDKKTTTTTTKK...",
    ".KDTwTqYPTwTTK..",
    "..KTtTwqTtTTtK..",
    "..KTtTTtwTTwtK..",
    "..KTtwTTTtTTtK..",
    "..KAKTtTwTTKAK..",
    "..KAKwTTtTTKAK..",
    "...K.KTTTTTK.K..",
    "....KTtTwTTK....",
    "....KwTTtTTK....",
]
TIA_LEGS = [  # long flowing hippie dress and sandals
    ["....KTTwTtTK....",
     "...KTtTTTwTTK...",
     "...KTTwTtTTTK...",
     "..KTwTTtTTwTTK..",
     "..KTTtTTwTtTTK..",
     ".KTwTTTtTTTwTTK.",
     ".KKKKKKKKKKKKKK.",
     "...KAAK..KAAK...",
     "...KGGGK.KGGGK.."],
    ["....KTTwTtTK....",
     "....KTtTTTwK....",
     "...KTTwTtTTTK...",
     "...KTwTTtTTwK...",
     "..KTTtTTwTtTTK..",
     "..KTwTTTtTTTwK..",
     "..KKKKKKKKKKKK..",
     ".....KAAKAAK....",
     ".....KGGKGGK...."],
]
VOVO_A_TOP = [  # tall, long black hair to the waist, white sweatband, red framed glasses, dance leotard and leggings
    "....KKKKKK......",
    "...KDDDDDDK.....",
    "..KDDdDDdDDK....",
    ".KDWWWWWWWWWK...",
    ".KDDDDAAAAADK...",
    ".KDDDAAEEEAAK...",
    ".KDDDaEeKeEAK...",
    ".KDDDAAEEEAAAK..",
    ".KDDDAAAAAAAK...",
    ".KDDDAAAAllAK...",
    ".KDDDDKAAAAK....",
    ".KDDDDKKAAKK....",
    ".KDDDDKKAAKK....",
    "..KDDATAATAAK...",
    ".KDAAATTTTAAAK..",
    ".KDAKTTwwTTKAK..",
    ".KDAKTTTTTTKAK..",
    ".KDAKTTTTTTKAK..",
    ".KDAKTTTTTTKAK..",
    ".KDWKTTTTTTKWK..",
    ".KDK.KTTTTTK.K..",
    ".....KJJJJJK....",
    ".....KJJJJJK....",
]
VOVO_A_LEGS = [tall(f) for f in DAD_LEGS]
VOVO_A_JUMP_LEGS = tall_jump(DAD_JUMP_LEGS)

VOVO_TOP = [  # grandpa: full white hair, light green shirt
    "....KKKKKK......",
    "...KDDdDDDK.....",
    "..KDDDDDdDDK....",
    "..KDdDDDDDDDK...",
    "..KDDDAAADDDK...",
    "..KDDAAAAKAAK...",
    "..KDaAAAAKAAK...",
    "..KDAAAAAAAAAK..",
] + FACE_ROWS + [  # a friendly smile, no moustache
    "...KKTTTTTTKK...",
    "..KTTTTTTTTTTK..",
    "..KTtTTTTwwTtK..",
    "..KTtTTTTwwTtK..",
    "..KTtTTTTTTTtK..",
    "..KAKTTTTTTKAK..",
    "..KAKTTTTTTKAK..",
    "...K.KTTTTTK.K..",
    ".....KJJJJJK....",
    ".....KJJJJJK....",
]
# the short grandma: curly hair with a headband, glasses, purple track suit (16 x 25)
VOVO_B_TOP = [  # short and a bit chubby, curly hair, headband, glasses
    "....KKK.KKK.....",
    "...KDDDKDDDK....",
    "..KDDdDDDDdDDK..",
    "...KFFFFFFFFFK..",
    "..KDDDDAAAAADK..",
    "..KDDDAEEEEEK...",
    "..KDDaAEeKeEK...",
    "..KDDAAEEEEEAK..",
    "...KDAAAAAAAK...",
    ".....KAAAAllK...",
    ".....KKAAAAK....",
    "......KKAAK.....",
    "...KKTTTwwTTTKK.",
    "..KTTTTTwwTTTTK.",
    ".KTtTTTTwwTTTTtK",
    ".KTtTTTTwwTTTTtK",
    ".KAKTTTTwwTTTKAK",
    ".KAKTTTTTTTTTKAK",
    "...KJJJJJJJJK...",
]

VOVO_B_LEGS = [
    ["...KJJJJJJJJK...",
     "...KJJJKKJJJK...",
     "..KJJJK..KJJJK..",
     "..KjjK....KjjK..",
     "..KGGGK...KGGGK.",
     "..KLLLK...KLLLK."],
    ["...KJJJJJJJJK...",
     "....KJJJJJJK....",
     "....KJJJJJJK....",
     "....KjjjjjjK....",
     "....KGGGGGGK....",
     "....KLLLLLLK...."],
]

# cousin Pedro, 8 years old: short brown hair, red sweatshirt with a white print, navy pants (12 x 24)
PEDRO_TOP = [
    "...KKKKKK...",
    "..KDDDDDDK..",
    ".KDDDDDDDDK.",
    ".KDDDDDDDDDK",
    ".KDDAAAAADDK",
    ".KDAAAAAKAK.",
    ".KDaAAAAKAK.",
    "..KAAAAAAAAK",
    "..KAAAAllAK.",
    "...KKAAAAK..",
    "....KKAAK...",
    "..KKTTTTTKK.",
    ".KTTTwwwTTTK",
    ".KTtTwwwTtTK",
    ".KAKTTTTTKAK",
    ".KAKTTTTTKAK",
    "...KTTTTTK..",
]
PEDRO_PANTS_LEGS = [
    ["...KJJJJJK..",
     "...KJJKJJK..",
     "..KJJK.KJJK.",
     "..KJJK.KJJK.",
     "..KjK...KjK.",
     "..KGGK..KGGK",
     "..KLLK..KLLK"],
    ["...KJJJJJK..",
     "....KJJJK...",
     "....KJJJK...",
     "....KJjJK...",
     "....KjjjK...",
     "....KGGGGK..",
     "....KLLLLK.."],
]

PEDRO_LEGS = [socks(shorts(f, 2)) for f in PEDRO_PANTS_LEGS]  # shorts and white short ankle socks above the sneakers

BIA_TOP = [  # cousin Beatriz, an explorer ballerina: flower crown, teal top, coral scarf and sash, short purple cape, bare wrists
    "....KCCK....",
    "..KKHCwHKK..",
    ".KDDKCCKDDK.",
    ".KDHCwCHCwDK",
    ".KDDAAAAADDK",
    ".KDAAAAAKAK.",
    ".KDaAAAAKAK.",
    ".KDAAAAAAAAK",
    ".KDAAAAllAK.",
    ".KDDKAAAAK..",
    ".KDDKKAAK...",
    ".KQKKYYYYKK.",
    ".KQQKTYTTTTK",
    ".KQQKTtTTtTK",
    ".KQQKTTTTKAK",
    ".KQQKYYYYKAK",
    ".KQQKSSwSSK.",
]
BIA_LEGS = [
    ["...KSSSwSK..",
     "...KSSKSSK..",
     "..KJJK.KJJK.",
     "..KJJK.KJJK.",
     "..KYK...KYK.",
     "..KGGK..KGGK",
     "..KLLK..KLLK"],
    ["...KSSwSSK..",
     "....KSSSK...",
     "....KJJJK...",
     "....KJJJK...",
     "....KYYYK...",
     "....KGGGGK..",
     "....KLLLLK.."],
]

LIPS_W = (206, 84, 96)
LIPS_M = (150, 90, 70)
JEANS = {"J": (52, 80, 140), "j": (37, 58, 102), "G": (236, 236, 236), "L": (150, 150, 150)}
PEOPLE = {
    # name: (top, legs, jump legs, palette)
    "papai": (PAPAI_TOP, PAPAI_LEGS, PAPAI_JUMP_LEGS, dict(JEANS, l=LIPS_M, D=(40, 32, 28), T=(128, 130, 136), t=(96, 98, 104),
                                                         J=(44, 62, 110), j=(32, 46, 84),
                                                         G=(214, 242, 44), L=(244, 244, 236))),  # grey tank top, navy shorts, white socks, lime sneakers
    "mamae": (MAMAE_TOP, MAMAE_LEGS, MAMAE_JUMP_LEGS, dict(JEANS, l=LIPS_W, D=(240, 206, 120), d=(210, 170, 90), T=(70, 156, 146),
                                                        t=(44, 114, 106), w=(255, 246, 226), E=(120, 84, 50), e=(228, 242, 250),
                                                        O=(60, 120, 210), o=(250, 250, 250), J=(74, 64, 120), j=(54, 46, 94),
                                                        G=(170, 44, 64), L=(110, 30, 40))),  # teacher: teal cardigan, cream blouse, plum long skirt
    "vovo_a": (VOVO_A_TOP, VOVO_A_LEGS, VOVO_A_JUMP_LEGS, dict(JEANS, l=LIPS_W, D=(28, 26, 30), d=(70, 66, 74), E=(150, 44, 56), e=(225, 240, 250),
                                                              T=(226, 70, 140), w=(250, 250, 250), J=(36, 36, 44), j=(24, 24, 30),
                                                              G=(250, 250, 250), L=(170, 170, 180))),  # gym dance: pink leotard, black leggings, white sweatband
    "vovo_b": (VOVO_B_TOP, VOVO_B_LEGS, None, dict(JEANS, l=LIPS_W, D=(84, 52, 34), d=(60, 36, 24), E=(205, 205, 212), e=(235, 245, 255),
                                                   T=(124, 76, 186), t=(96, 56, 150), w=(250, 250, 250), J=(124, 76, 186), j=(96, 56, 150),
                                                   F=(40, 200, 190), G=(250, 250, 250), L=(170, 170, 180))),  # gym: purple track suit, teal headband
    "vovo": (VOVO_TOP, tall_all(DAD_LEGS), tall_jump(DAD_JUMP_LEGS), dict(l=LIPS_M, D=(236, 236, 236), d=(200, 200, 200), T=(206, 226, 112), t=(168, 190, 80),
                                                     w=(150, 170, 60), J=(196, 172, 128), j=(160, 138, 98),
                                                     G=(110, 70, 50), L=(70, 44, 30))),
    "tia": (TIA_TOP, TIA_LEGS, None, dict(JEANS, l=LIPS_W, D=(150, 66, 40), d=(110, 46, 28), T=(244, 140, 60), t=(150, 90, 200),
                                                 w=(250, 220, 70), H=(60, 170, 120), F=(250, 90, 140), G=(150, 96, 52),
                                                 E=(130, 70, 170), e=(255, 196, 120), q=(220, 60, 70), P=(120, 70, 200))),  # hippie: tinted round glasses, beads, sandals
    "pedro": (PEDRO_TOP, PEDRO_LEGS, None, dict(l=LIPS_M, D=(110, 70, 40), T=(160, 34, 46), t=(120, 22, 34), w=(240, 240, 240),
                                                J=(60, 104, 188), j=(44, 78, 148), G=(60, 60, 66), L=(30, 30, 34))),  # denim shorts, white socks
    "bia": (BIA_TOP, BIA_LEGS, None, dict(l=LIPS_W, D=(58, 36, 24), d=(92, 62, 44), Q=(84, 44, 140), C=(240, 110, 168),
                                          H=(60, 170, 120), T=(24, 160, 160), t=(16, 120, 120), Y=(240, 120, 100), S=(120, 70, 190),
                                          J=(74, 44, 134), j=(56, 32, 104), w=(250, 250, 250),
                                          G=(160, 104, 56), L=(110, 70, 40))),  # explorer ballerina: teal top, lilac flower skirt, purple leggings, tan boots
}


def tank_top(rows, shirt_letters):
    """The same top, but the shirt turned into a white tank top (for the shirt helicopter prank)."""
    out = []
    for i, r in enumerate(rows):
        if i < len(rows) - 7:
            out.append(r)
        else:
            out.append("".join("W" if ch in shirt_letters else ch for ch in r))
    return out


ZOMBIE_CONE_TOP = [
    "......KK......",
    ".....KFFK.....",
    ".....KWWK.....",
    "....KFFFFK....",
    "...KKKKKKKK...",
] + ZOMBIE_TOP[1:]
ZOMBIE_COOL_TOP = ZOMBIE_TOP[:3] + [
    "..KKKKKKKKKK..",
    "..KZKKZZKKZK..",
] + ZOMBIE_TOP[5:9] + [
    "KKKKYYYYYYK...",
    "KZZZYCCCCYYK..",
    "KKKKYYYYYYYK..",
    "...KYYYYYYYK..",
    "...KYYYYYYZK..",
    "...KYYYYYYKK..",
]
SKATEBOARD = [
    ".KKKKKKKKKKKK.",
    "KyyyyyyyyyyyyK",
    ".KKK......KKK.",
    "..K........K..",
]


def classic_car(view):
    """A round little classic car, pistachio green (no brand, no logo)."""
    green, dark, glass = (160, 206, 120, 255), (118, 164, 86, 255), (190, 230, 250, 255)
    if view == "side":
        img = Image.new("RGBA", (64, 34), (0, 0, 0, 0))
        d = ImageDraw.Draw(img)
        d.ellipse([10, 0, 50, 34], fill=green, outline=OUT)
        d.rectangle([1, 16, 63, 27], fill=green, outline=OUT)
        d.rectangle([2, 17, 62, 26], fill=green)
        d.ellipse([10, 0, 50, 34], outline=OUT)
        d.rectangle([11, 17, 49, 26], fill=green)
        d.polygon([(18, 5), (29, 3), (29, 15), (14, 15)], fill=glass, outline=OUT)
        d.polygon([(32, 3), (42, 6), (46, 15), (32, 15)], fill=glass, outline=OUT)
        d.line([(3, 24), (61, 24)], fill=dark)
        d.ellipse([56, 15, 62, 21], fill=(255, 240, 160, 255), outline=OUT)
        for cx in (14, 50):
            d.ellipse([cx - 8, 22, cx + 8, 33], fill=(25, 25, 28, 255))
            d.ellipse([cx - 4, 25, cx + 4, 31], fill=(200, 200, 205, 255))
        return img
    img = Image.new("RGBA", (40, 32), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    d.rectangle([3, 24, 11, 31], fill=(25, 25, 28, 255))
    d.rectangle([28, 24, 36, 31], fill=(25, 25, 28, 255))
    d.ellipse([4, 0, 35, 30], fill=green, outline=OUT)
    d.rectangle([0, 14, 39, 26], fill=green, outline=OUT)
    d.rectangle([1, 15, 38, 25], fill=green)
    d.rectangle([5, 14, 34, 25], fill=green)
    d.ellipse([11, 3, 28, 13], fill=glass, outline=OUT)
    d.rectangle([2, 17, 6, 21], fill=(255, 70, 60, 255), outline=OUT)
    d.rectangle([33, 17, 37, 21], fill=(255, 70, 60, 255), outline=OUT)
    d.rectangle([14, 19, 25, 23], fill=dark)
    return img


def police(view, frame):
    """A police car seen from behind (pulled over) or from the front (in the mirror). The light bar blinks."""
    img = Image.new("RGBA", (44, 32), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    white, black = (245, 245, 248, 255), (30, 32, 40, 255)
    red, blue = (255, 50, 50, 255), (40, 110, 255, 255)
    left, right = (red, blue) if frame == 0 else (blue, red)
    d.rectangle([3, 24, 11, 31], fill=(25, 25, 28, 255))
    d.rectangle([32, 24, 40, 31], fill=(25, 25, 28, 255))
    d.polygon([(8, 9), (36, 9), (40, 16), (4, 16)], fill=white, outline=OUT)
    d.polygon([(11, 10), (33, 10), (36, 15), (8, 15)], fill=(150, 200, 230, 255) if view == "front" else (120, 160, 190, 255))
    d.rectangle([1, 16, 42, 27], fill=white, outline=OUT)
    d.rectangle([2, 22, 41, 26], fill=black)
    d.rectangle([12, 4, 21, 8], fill=left, outline=OUT)
    d.rectangle([22, 4, 31, 8], fill=right, outline=OUT)
    if view == "front":
        d.rectangle([3, 18, 9, 21], fill=(255, 240, 160, 255), outline=OUT)
        d.rectangle([34, 18, 40, 21], fill=(255, 240, 160, 255), outline=OUT)
        d.rectangle([14, 18, 29, 21], fill=(60, 60, 70, 255))
    else:
        d.rectangle([3, 18, 9, 21], fill=(255, 60, 60, 255), outline=OUT)
        d.rectangle([34, 18, 40, 21], fill=(255, 60, 60, 255), outline=OUT)
    return img


def trash(tipped):
    if not tipped:
        img = Image.new("RGBA", (12, 16), (0, 0, 0, 0))
        d = ImageDraw.Draw(img)
        d.rectangle([1, 3, 10, 15], fill=(70, 150, 90, 255), outline=OUT)
        for x in (3, 6, 9):
            d.line([(x, 5), (x, 13)], fill=(50, 110, 66, 255))
        d.rectangle([0, 1, 11, 3], fill=(90, 170, 110, 255), outline=OUT)
        d.rectangle([4, 0, 7, 1], fill=OUT)
        return img
    img = Image.new("RGBA", (18, 11), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    d.rectangle([2, 1, 15, 10], fill=(70, 150, 90, 255), outline=OUT)
    for y in (3, 6, 8):
        d.line([(4, y), (13, y)], fill=(50, 110, 66, 255))
    d.ellipse([14, 1, 17, 10], fill=(30, 30, 30, 255), outline=OUT)
    return img


def cat(frame):
    rows = [
        "K.K.........",
        "KgKK......K.",
        "KgggK....Kg.",
        "KWgWK...Kg..",
        ".KggKKKKKg..",
        "..KgggggggK.",
        "..KgKgggKgK.",
        "..KK.KK.KK..",
    ] if frame == 0 else [
        "K.K.........",
        "KgKK.......K",
        "KgggK.....Kg",
        "KWgWK....Kg.",
        ".KggKKKKKg..",
        "..KgggggggK.",
        ".KgK.....KgK",
        ".KK.......KK",
    ]
    return sprite(rows)


def trike():
    """The tricycle the two boys ride: big front wheel, red seat, yellow frame."""
    img = Image.new("RGBA", (30, 20), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    yellow, red = (255, 205, 40, 255), (230, 57, 53, 255)
    d.line([(6, 13), (22, 8)], fill=OUT, width=3)
    d.line([(6, 13), (22, 8)], fill=yellow, width=1)
    d.line([(22, 8), (23, 2)], fill=OUT, width=2)
    d.rectangle([20, 1, 26, 2], fill=OUT)
    d.rectangle([7, 8, 14, 10], fill=red, outline=OUT)
    d.rectangle([1, 12, 10, 14], fill=yellow, outline=OUT)
    d.ellipse([16, 8, 29, 19], fill=(30, 30, 34, 255))
    d.ellipse([20, 12, 25, 16], fill=(220, 220, 225, 255))
    d.ellipse([1, 13, 8, 19], fill=(30, 30, 34, 255))
    d.ellipse([3, 15, 6, 17], fill=(220, 220, 225, 255))
    return img


def family_sprites(out):
    for name, (top, legs, jump, pal) in PEOPLE.items():
        for i in range(2):
            out[f"{name}_{i}"] = psprite(top + legs[i], pal, name)
        out[f"{name}_jump"] = psprite(top + (jump if jump else legs[0]), pal, name)
    # the two boys in white tank tops, swinging their shirts
    out["kid_tank_0"] = frame(tank_top(KID_TOP, "RrB"), KID_LEGS[0])
    out["kid_tank_1"] = frame(tank_top(KID_TOP, "RrB"), KID_LEGS[1])
    ptop = tank_top(PEDRO_TOP, "Ttw")
    out["pedro_tank_0"] = psprite(ptop + PEDRO_LEGS[0], PEOPLE["pedro"][3], "pedro_tank")
    out["pedro_tank_1"] = psprite(ptop + PEDRO_LEGS[1], PEOPLE["pedro"][3], "pedro_tank")
    for i in range(2):
        out[f"zombie_cone_{i}"] = frame(ZOMBIE_CONE_TOP, ZOMBIE_LEGS[i])
        out[f"zombie_cool_{i}"] = frame(ZOMBIE_COOL_TOP, ZOMBIE_LEGS[i])
    out["zombie_skate"] = frame(ZOMBIE_TOP, ZOMBIE_LEGS[0] + SKATEBOARD)
    out["classic_car_side"] = classic_car("side")
    out["classic_car_rear"] = classic_car("rear")
    for i in range(2):
        out[f"police_front_{i}"] = police("front", i)
        out[f"police_rear_{i}"] = police("rear", i)
        out[f"cat_{i}"] = cat(i)
    out["trash_0"] = trash(False)
    out["trash_1"] = trash(True)
    out["trike"] = trike()


def frame(top, legs):
    return sprite(top + legs)


# ---------------------------------------------------------------- 5 x 7 pixel font
FONT_ORDER = "ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789!?:x+-.`'^~,"
FONT = {
    "A": [".###.", "#...#", "#...#", "#####", "#...#", "#...#", "#...#"],
    "B": ["####.", "#...#", "#...#", "####.", "#...#", "#...#", "####."],
    "C": [".###.", "#...#", "#....", "#....", "#....", "#...#", ".###."],
    "D": ["####.", "#...#", "#...#", "#...#", "#...#", "#...#", "####."],
    "E": ["#####", "#....", "#....", "####.", "#....", "#....", "#####"],
    "F": ["#####", "#....", "#....", "####.", "#....", "#....", "#...."],
    "G": [".###.", "#...#", "#....", "#.###", "#...#", "#...#", ".####"],
    "H": ["#...#", "#...#", "#...#", "#####", "#...#", "#...#", "#...#"],
    "I": [".###.", "..#..", "..#..", "..#..", "..#..", "..#..", ".###."],
    "J": ["..###", "...#.", "...#.", "...#.", "#..#.", "#..#.", ".##.."],
    "K": ["#...#", "#..#.", "#.#..", "##...", "#.#..", "#..#.", "#...#"],
    "L": ["#....", "#....", "#....", "#....", "#....", "#....", "#####"],
    "M": ["#...#", "##.##", "#.#.#", "#.#.#", "#...#", "#...#", "#...#"],
    "N": ["#...#", "##..#", "#.#.#", "#..##", "#...#", "#...#", "#...#"],
    "O": [".###.", "#...#", "#...#", "#...#", "#...#", "#...#", ".###."],
    "P": ["####.", "#...#", "#...#", "####.", "#....", "#....", "#...."],
    "Q": [".###.", "#...#", "#...#", "#...#", "#.#.#", "#..#.", ".##.#"],
    "R": ["####.", "#...#", "#...#", "####.", "#.#..", "#..#.", "#...#"],
    "S": [".####", "#....", "#....", ".###.", "....#", "....#", "####."],
    "T": ["#####", "..#..", "..#..", "..#..", "..#..", "..#..", "..#.."],
    "U": ["#...#", "#...#", "#...#", "#...#", "#...#", "#...#", ".###."],
    "V": ["#...#", "#...#", "#...#", "#...#", "#...#", ".#.#.", "..#.."],
    "W": ["#...#", "#...#", "#...#", "#.#.#", "#.#.#", "##.##", "#...#"],
    "X": ["#...#", "#...#", ".#.#.", "..#..", ".#.#.", "#...#", "#...#"],
    "Y": ["#...#", "#...#", ".#.#.", "..#..", "..#..", "..#..", "..#.."],
    "Z": ["#####", "....#", "...#.", "..#..", ".#...", "#....", "#####"],
    "0": [".###.", "#...#", "#..##", "#.#.#", "##..#", "#...#", ".###."],
    "1": ["..#..", ".##..", "..#..", "..#..", "..#..", "..#..", ".###."],
    "2": [".###.", "#...#", "....#", "...#.", "..#..", ".#...", "#####"],
    "3": ["####.", "....#", "....#", ".###.", "....#", "....#", "####."],
    "4": ["...#.", "..##.", ".#.#.", "#..#.", "#####", "...#.", "...#."],
    "5": ["#####", "#....", "####.", "....#", "....#", "#...#", ".###."],
    "6": [".###.", "#....", "#....", "####.", "#...#", "#...#", ".###."],
    "7": ["#####", "....#", "...#.", "..#..", ".#...", ".#...", ".#..."],
    "8": [".###.", "#...#", "#...#", ".###.", "#...#", "#...#", ".###."],
    "9": [".###.", "#...#", "#...#", ".####", "....#", "....#", ".###."],
    "!": ["..#..", "..#..", "..#..", "..#..", "..#..", ".....", "..#.."],
    "?": [".###.", "#...#", "....#", "...#.", "..#..", ".....", "..#.."],
    ":": [".....", "..#..", "..#..", ".....", "..#..", "..#..", "....."],
    "x": [".....", ".....", "#...#", ".#.#.", "..#..", ".#.#.", "#...#"],
    "+": [".....", "..#..", "..#..", "#####", "..#..", "..#..", "....."],
    "-": [".....", ".....", ".....", "#####", ".....", ".....", "....."],
    ".": [".....", ".....", ".....", ".....", ".....", ".....", "..#.."],
    # accent marks: drawn by the game above a letter (bottom two rows are the mark)
    "`": [".....", ".....", ".....", ".....", ".....", ".#...", "..#.."],
    "'": [".....", ".....", ".....", ".....", ".....", "...#.", "..#.."],
    "^": [".....", ".....", ".....", ".....", ".....", "..#..", ".#.#."],
    "~": [".....", ".....", ".....", ".....", ".....", ".#..#", "#.##."],
    ",": [".....", ".....", ".....", ".....", "..#..", "..#..", ".#..."],
}


def font_atlas():
    img = Image.new("RGBA", (6 * len(FONT_ORDER), 7), (0, 0, 0, 0))
    for i, ch in enumerate(FONT_ORDER):
        for y, row in enumerate(FONT[ch]):
            for x, c in enumerate(row):
                if c == "#":
                    img.putpixel((i * 6 + x, y), (255, 255, 255, 255))
    return img


# ---------------------------------------------------------------- write sprites
def build_sprites():
    out = {}
    for i in range(2):
        out[f"kid_{i}"] = frame(KID_TOP, KID_LEGS[i])
        out[f"zombie_{i}"] = frame(ZOMBIE_TOP, ZOMBIE_LEGS[i])
        out[f"dog_{i}"] = frame(DOG_TOP, DOG_LEGS[i])
        out[f"raccoon_{i}"] = frame(RACCOON_TOP, RACCOON_LEGS[i])
    out["kid_jump"] = frame(KID_TOP, KID_JUMP_LEGS)
    out["truck_side"] = truck_side()
    out["truck_rear"] = truck_rear()
    for i, col in enumerate([(224, 72, 72, 255), (61, 123, 224, 255), (242, 194, 48, 255)]):
        out[f"car_{i}"] = car_rear(col)
    PAL.update({"F": (255, 140, 20)})
    out["cone"] = cone()
    out["ramp"] = ramp()
    out["spring_0"] = spring(False)
    out["spring_1"] = spring(True)
    out["tree_d"] = tree_d()
    out["house_d0"] = house_d((255, 217, 160, 255), (192, 80, 77, 255))
    out["house_d1"] = house_d((184, 224, 240, 255), (79, 127, 192, 255))
    out["building_d0"] = building_d((181, 101, 90, 255))
    out["building_d1"] = building_d((140, 155, 174, 255))
    out["lamp_d"] = lamp_d()
    out["light_red"] = light_d(False)
    out["light_green"] = light_d(True)
    out["school_d"] = school_d()
    out["plank"] = plank()
    out["plane_rear"] = plane_rear()
    out["jeep_rear"] = jeep_rear()
    out["jeep_side"] = jeep_side()
    out["airport"] = airport()
    out["mountain"] = mountain()
    out["bird_0"] = bird(True)
    out["bird_1"] = bird(False)
    out["balloon"] = balloon()
    out["cloud_d"] = cloud_d()
    out["rock"] = rock()
    out["ticket"] = ticket()
    out["sign_plane"] = sign_plane()
    out["bush_d"] = bush_d()
    out["monster_0"] = sprite(MONSTER)
    out["monster_1"] = sprite(["." * 14] + MONSTER[:9] + MONSTER[10:])
    out["sack"] = sprite(SACK)
    out["box"] = sprite(BOX)
    out["heart"] = sprite(HEART)
    out["star"] = sprite(STAR)
    out["coin"] = sprite(COIN)
    out["fruit_0"] = fruit_apple()
    out["fruit_1"] = fruit_banana()
    out["fruit_2"] = fruit_orange()
    out["fruit_3"] = fruit_strawberry()
    out["sound_on"] = speaker(True)
    out["sound_off"] = speaker(False)
    out["font"] = font_atlas()
    family_sprites(out)
    import jungle_art  # the jeep jungle: trees, vines and wild animals (its own module)
    out.update(jungle_art.build(sprite, PAL))
    import road_art  # the drive extras: the powerful motorbike, bridges, overpasses, open tunnels (its own module)
    out.update(road_art.build(sprite, PAL))
    import skate_art  # Pedro's skate ride: Pedro on the board, ramps, rails, obstacles, targets and tag effects (its own module)
    out.update(skate_art.build(sprite, PAL, PEDRO_TOP, psprite, PEOPLE["pedro"][3]))
    return out


def launcher_icon(sprites):
    size = 48
    img = Image.new("RGBA", (size, size), (120, 200, 255, 255))
    d = ImageDraw.Draw(img)
    d.rectangle([0, 38, size, size], fill=(110, 190, 80, 255))
    d.rectangle([0, 38, size, 39], fill=(70, 150, 60, 255))
    dad, kid = sprites["papai_0"], sprites["kid_0"]
    img.alpha_composite(dad, (22, 38 - 32 + 1))
    img.alpha_composite(kid, (11, 38 - 20 + 1))
    d.line([(20, 30), (25, 26)], fill=PAL["S"] + (255,))  # holding hands
    return img


# ---------------------------------------------------------------- sounds (original chiptune)
SR = 11025


def tone(freq, dur, vol=0.3, kind="square", duty=0.25, sweep_to=None, decay=True):
    n = int(SR * dur)
    out = []
    phase = 0.0
    for i in range(n):
        t = i / n
        f = freq if sweep_to is None else freq + (sweep_to - freq) * t
        phase = (phase + f / SR) % 1.0
        if kind == "square":
            v = 1.0 if phase < duty else -1.0
        elif kind == "tri":
            v = 4 * abs(phase - 0.5) - 1
        elif kind == "sine":
            v = math.sin(2 * math.pi * phase)
        else:
            v = random.uniform(-1, 1)
        env = (1 - t) ** 1.5 if decay else min(1.0, (1 - t) * 8)
        attack = min(1.0, i / (SR * 0.004))
        out.append(v * vol * env * attack)
    return out


def silence(dur):
    return [0.0] * int(SR * dur)


def write_wav(name, samples, bits=16):
    path = os.path.join(RAW, name + ".wav")
    with wave.open(path, "wb") as w:
        w.setnchannels(1)
        w.setsampwidth(bits // 8)
        w.setframerate(SR)
        if bits == 8:
            w.writeframes(bytes(int(max(-1, min(1, s)) * 120) + 128 for s in samples))
        else:
            w.writeframes(b"".join(struct.pack("<h", int(max(-1, min(1, s)) * 32000)) for s in samples))


def note(name):
    names = {"C": 0, "D": 2, "E": 4, "F": 5, "G": 7, "A": 9, "B": 11}
    semis = names[name[0]] + (1 if "#" in name else 0) + (int(name[-1]) + 1) * 12
    return 440.0 * 2 ** ((semis - 69) / 12)


def soft(freq, dur, vol, attack=0.02, decay=3.0, harm=0.2):
    """A soft bell-like note: sine plus a little second harmonic, smooth attack, exponential decay."""
    n = int(SR * dur)
    out = []
    for i in range(n):
        t = i / SR
        env = min(1.0, t / attack) * math.exp(-decay * t / dur) * min(1.0, (n - i) / (SR * 0.03))
        ph = 2 * math.pi * freq * t
        out.append(vol * env * (math.sin(ph) + harm * math.sin(2 * ph)))
    return out


def pad_note(freq, dur, vol):
    """A slow swelling pad voice: two slightly detuned sines, long attack and release."""
    n = int(SR * dur)
    out = []
    for i in range(n):
        t = i / SR
        env = min(1.0, t / (dur * 0.35)) * min(1.0, (n - i) / (SR * dur * 0.35))
        out.append(vol * env * (math.sin(2 * math.pi * freq * t) + math.sin(2 * math.pi * freq * 1.004 * t)) * 0.5)
    return out


def laugh_voice():
    """HA HA HA: 4 descending goofy syllables, formant-ish saw/square mix, vibrato and a quick pitch fall each."""
    out = []
    for k, f0 in enumerate((190, 165, 140, 115)):
        dur = 0.2 if k < 3 else 0.28
        n = int(SR * dur)
        ph = ph2 = 0.0
        syl = []
        for i in range(n):
            t = i / n
            f = f0 * (1.0 - 0.28 * t) * (1 + 0.04 * math.sin(2 * math.pi * 14 * i / SR))
            ph = (ph + f / SR) % 1.0
            ph2 = (ph2 + f * 2.5 / SR) % 1.0  # a second "formant" voice
            saw = 2 * ph - 1
            sq = 1.0 if ph2 < 0.5 else -1.0
            env = min(1.0, i / (SR * 0.012)) * (1 - t) ** 0.8 * (1.0 if k < 3 else 0.9)
            syl.append((0.7 * saw + 0.3 * sq) * env * 0.34)
        # a little low-pass so it sounds round, not buzzy
        lp = 0.0
        for v in syl:
            lp += 0.5 * (v - lp)
            out.append(lp)
        out += silence(0.06)
    return out


def song_classic(bpm, melody, bass, arp=False, repeats=2):
    """The first background music, which the owner prefers: original chiptune: square lead, pulsing triangle bass, noise drums."""
    eighth = 60 / bpm / 2
    bar_len = int(SR * eighth * 8)
    mix = [0.0] * (bar_len * len(melody) * repeats + SR)

    def put(start, samples):
        for k, v in enumerate(samples):
            if start + k < len(mix):
                mix[start + k] += v

    pos = 0
    for rep in range(repeats):
        for bar, root in zip(melody, bass):
            steps = bar.split()
            for i, st in enumerate(steps):
                if st in (".", "-"):
                    continue
                length = 1
                while i + length < len(steps) and steps[i + length] == "-":
                    length += 1
                put(pos + int(SR * eighth * i), tone(note(st), eighth * length * 0.92, 0.17, "square", 0.25))
            r = note(root)
            for e in range(8):  # driving bass: root and octave on eighths
                f = r * (2 if e % 2 else 1)
                put(pos + int(SR * eighth * e), tone(f, eighth * 0.9, 0.2, "tri", decay=False))
                if arp:
                    put(pos + int(SR * eighth * e), tone(r * [4, 5, 6, 8][e % 4], eighth * 0.45, 0.05, "square", 0.5))
            for beat in range(4):
                t0 = pos + int(SR * eighth * 2 * beat)
                if beat % 2 == 0:
                    put(t0, tone(160, 0.09, 0.35, "sine", sweep_to=50))  # kick
                else:
                    put(t0, tone(0, 0.08, 0.16, "noise"))  # snare
                put(t0 + int(SR * eighth), tone(0, 0.025, 0.05, "noise"))  # hat
            pos += bar_len
    return mix[:pos]


def build_sounds():
    random.seed(7)
    write_wav("sfx_coin", tone(988, 0.05, 0.25, decay=False) + tone(1319, 0.2, 0.25))
    write_wav("sfx_fruit", tone(1047, 0.05, 0.25, "tri") + tone(1319, 0.05, 0.25, "tri") + tone(1568, 0.16, 0.3, "tri"))
    write_wav("sfx_jump", tone(330, 0.14, 0.22, "square", 0.5, sweep_to=760))
    write_wav("sfx_bump", tone(0, 0.08, 0.3, "noise") + tone(260, 0.2, 0.3, "tri", sweep_to=120))
    write_wav("sfx_steal", tone(700, 0.15, 0.25, "tri", sweep_to=500) + tone(600, 0.15, 0.25, "tri", sweep_to=400) + tone(500, 0.3, 0.25, "tri", sweep_to=250))
    write_wav("sfx_button", tone(880, 0.08, 0.25, "square", 0.5))
    write_wav("sfx_green", tone(784, 0.2, 0.3, "sine") + tone(1047, 0.4, 0.3, "sine"))
    write_wav("sfx_hooray", tone(523, 0.09, 0.25, decay=False) + tone(659, 0.09, 0.25, decay=False) + tone(784, 0.09, 0.25, decay=False)
              + tone(1047, 0.18, 0.25, decay=False) + tone(784, 0.09, 0.25, decay=False) + tone(1047, 0.5, 0.3))
    write_wav("sfx_boing", tone(180, 0.32, 0.3, "tri", sweep_to=980))
    write_wav("sfx_stomp", tone(620, 0.08, 0.3, "square", 0.5, sweep_to=200) + tone(0, 0.06, 0.15, "noise"))
    write_wav("sfx_dash", tone(0, 0.05, 0.2, "noise") + tone(300, 0.25, 0.22, "square", 0.5, sweep_to=1400))
    write_wav("sfx_unlock", tone(523, 0.08, 0.25, decay=False) + tone(659, 0.08, 0.25, decay=False) + tone(784, 0.08, 0.25, decay=False)
              + tone(1047, 0.08, 0.25, decay=False) + tone(1319, 0.08, 0.25, decay=False) + tone(1568, 0.5, 0.3))
    write_wav("sfx_honk", [a + b for a, b in zip(tone(392, 0.3, 0.2, "square", 0.5, decay=False), tone(494, 0.3, 0.2, "square", 0.5, decay=False))])
    write_wav("sfx_skid", tone(0, 0.45, 0.22, "noise"))
    write_wav("sfx_break", tone(0, 0.12, 0.35, "noise") + tone(200, 0.1, 0.2, "square", sweep_to=90))
    write_wav("sfx_whoosh", tone(0, 0.14, 0.18, "noise", decay=False))
    write_wav("sfx_beep", tone(660, 0.12, 0.28, "square", 0.5))
    write_wav("sfx_go", tone(1320, 0.35, 0.3, "square", 0.5))
    write_wav("sfx_ticket", tone(1568, 0.05, 0.22, "square", 0.5, decay=False) + tone(2093, 0.05, 0.22, "square", 0.5, decay=False) + tone(2637, 0.18, 0.25, "square", 0.5))
    write_wav("sfx_tweet", tone(2400, 0.06, 0.18, "sine", sweep_to=3200) + tone(2600, 0.08, 0.18, "sine", sweep_to=2000))
    # voices: a short babble, low for the grown-up (or Pedro), high for the boy
    write_wav("sfx_talk_lo", tone(260, 0.07, 0.22, "square", 0.5, decay=False) + tone(330, 0.07, 0.22, "square", 0.5, decay=False)
              + tone(294, 0.12, 0.22, "square", 0.5))
    write_wav("sfx_talk_hi", tone(660, 0.06, 0.2, "square", 0.5, decay=False) + tone(880, 0.06, 0.2, "square", 0.5, decay=False)
              + tone(990, 0.3, 0.22, "square", 0.5, sweep_to=1180))
    write_wav("sfx_doorbell", tone(880, 0.35, 0.3, "sine") + tone(698, 0.6, 0.3, "sine"))
    write_wav("sfx_meow", tone(700, 0.12, 0.22, "tri", sweep_to=1100) + tone(1100, 0.3, 0.22, "tri", sweep_to=600))
    write_wav("sfx_crash", tone(0, 0.2, 0.35, "noise") + tone(400, 0.08, 0.2, "square", sweep_to=900) + tone(0, 0.15, 0.2, "noise"))
    write_wav("sfx_ticket_police", tone(520, 0.12, 0.25, "square", 0.5) + silence(0.04) + tone(390, 0.4, 0.25, "square", 0.5))
    write_wav("sfx_laugh", laugh_voice())
    # siren loop: wee-woo twice, a whole number of periods so it loops cleanly
    siren = []
    for k in range(4):
        f = 960 if k % 2 == 0 else 720
        n = int(SR * 0.3)
        siren += [0.2 * (1.0 if (i * f / SR) % 1.0 < 0.5 else -1.0) for i in range(n)]
    write_wav("sfx_siren", siren)
    # engine loop: whole number of periods so it loops without a click
    eng = [0.18 * (1.0 if (i * 68 / SR) % 1.0 < 0.3 else -1.0) + random.uniform(-0.03, 0.03) for i in range(int(SR * 0.5))]
    write_wav("sfx_engine", eng)
    # the owner found the calm remake worse (2026-11-30): back to the first chiptune
    run_melody = [
        "E5 E5 . B4 E5 . G5 .", "F#5 . E5 D5 B4 - . .", "C5 C5 . A4 C5 . E5 .", "D5 . C5 B4 G4 - . .",
        "E5 . G5 . B5 - A5 G5", "F#5 - D5 . F#5 G5 A5 .", "G5 F#5 E5 D5 C5 . D5 E5", "B4 - - . B4 C5 D5 F#5",
    ]
    write_wav("music", song_classic(152, run_melody, ["E2", "D2", "C2", "G2", "E2", "D2", "C2", "B1"]), bits=8)
    drive_melody = [
        "A4 . C5 . E5 . A5 G5", "F5 . E5 . C5 . D5 .", "G4 . B4 . D5 . G5 F5", "E5 . D5 . B4 . C5 .",
        "A5 - G5 - E5 - C5 D5", "F5 - E5 - D5 - C5 .", "B4 C5 D5 E5 F5 G5 A5 B5", "C6 - - . G5 - - .",
    ]
    fly_melody = [
        "C5 . E5 G5 C6 - B5 G5", "A5 - G5 E5 F5 - . .", "D5 . F5 A5 D6 - C6 A5", "B5 - A5 G5 G5 - . .",
        "E5 F5 G5 . C6 . G5 .", "A5 G5 F5 . A5 . F5 .", "G5 F5 E5 D5 E5 F5 G5 A5", "C6 - - . . . . .",
    ]
    write_wav("music_fly", song_classic(140, fly_melody, ["C2", "F2", "D2", "G2", "C2", "F2", "G2", "C2"], arp=True), bits=8)
    write_wav("music_drive", song_classic(168, drive_melody, ["A1", "F1", "G1", "C2", "A1", "F1", "G1", "C2"], arp=True), bits=8)


ICON_SIZES = (("mipmap-mdpi", 48), ("mipmap-hdpi", 72), ("mipmap-xhdpi", 96), ("mipmap-xxhdpi", 144), ("mipmap-xxxhdpi", 192))


def main():
    os.makedirs(DRAW, exist_ok=True)
    os.makedirs(RAW, exist_ok=True)
    sprites = build_sprites()
    for name, img in sprites.items():
        img.save(os.path.join(DRAW, name + ".png"))
    icon = launcher_icon(sprites)
    for folder, px in ICON_SIZES:
        os.makedirs(os.path.join(RES, folder), exist_ok=True)
        icon.resize((px, px), Image.NEAREST).save(os.path.join(RES, folder, "ic_launcher.png"))
    import dev_icon  # the dev APK gets the same icon in gray with a DEV band
    dev_icon.write_dev_icons(icon, os.path.join(ROOT, "android", "app", "src", "dev", "res"), ICON_SIZES)
    build_sounds()
    with open(os.path.join(ROOT, "android", "app", "src", "main", "java", "com", "g12k", "papai", "FontOrder.java"), "w") as f:
        f.write("package com.g12k.papai;\n\n/** Generated by tools/gen_assets.py: glyph order of res/drawable-nodpi/font.png. */\n"
                "final class FontOrder {\n    static final String CHARS = \"" + FONT_ORDER.replace("\\", "\\\\").replace('"', '\\"')
                + "\";\n\n    private FontOrder() { }\n}\n")
    if "--preview" in sys.argv:
        preview(sprites, icon)
    print(f"ok: {len(sprites)} sprites, icon, sounds")


def preview(sprites, icon):
    os.makedirs(os.path.join(ROOT, "dist", "preview"), exist_ok=True)
    items = [v for k, v in sprites.items() if k != "font"] + [icon]
    w = sum(i.width + 4 for i in items)
    sheet = Image.new("RGBA", (w, 50), (90, 170, 230, 255))
    x = 2
    for i in items:
        sheet.alpha_composite(i, (x, 2))
        x += i.width + 4
    sheet.alpha_composite(sprites["font"], (2, 40))
    sheet.resize((sheet.width * 4, sheet.height * 4), Image.NEAREST).save(os.path.join(ROOT, "dist", "preview", "sheet.png"))


if __name__ == "__main__":
    main()
