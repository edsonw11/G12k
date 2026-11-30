"""Bia must look original: none of the colors of the old superhero costume (16 bit sprite and 32 bit twin).
Run: python3 -I tools/test_bia_original.py"""
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

import gen_assets
import hd_art

# the old costume palette: red top, dark red top shade, gold belt and tiara, blue skirt, red boots, dark red boot sole and cape
OLD_HERO_COLORS = [
    (226, 40, 52), (170, 24, 40), (250, 204, 40), (255, 214, 64),
    (52, 98, 214), (214, 40, 60), (130, 20, 40), (150, 22, 44),
]
MIN_DISTANCE = 45  # RGB distance: closer than this is "the same color" to a child's eye


def distance(a, b):
    return sum((x - y) ** 2 for x, y in zip(a, b)) ** 0.5


def colors_of(img):
    return {p[:3] for p in img.getdata() if p[3] > 0}


def check(label, colors):
    for c in colors:
        for old in OLD_HERO_COLORS:
            assert distance(c, old) >= MIN_DISTANCE, f"{label}: color {c} is too close to the old hero color {old}"


def main():
    sprites = gen_assets.build_sprites()
    hd = hd_art.build_hd_sprites()
    # the declared palette letters that the sprite really uses
    used = set("".join(gen_assets.BIA_TOP + gen_assets.BIA_LEGS[0] + gen_assets.BIA_LEGS[1]))
    pal = gen_assets.PEOPLE["bia"][3]
    check("bia palette", [pal[c] for c in used if c in pal])
    for frame in ("0", "1", "jump"):
        check(f"bia_{frame} 16 bit", colors_of(sprites[f"bia_{frame}"]))
        check(f"bia_{frame} 32 bit", colors_of(hd[f"bia_{frame}"]))
    top = set("".join(gen_assets.BIA_TOP))
    assert "C" in top and "H" in top, "the flower crown (pink and green) must be in the sprite"
    print("test_bia_original OK: Bia has an original palette in 16 and 32 bits")


if __name__ == "__main__":
    main()
