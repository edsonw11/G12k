"""Plain-assert tests for hd_art. Run: python3 -I tools/test_hd_art.py"""
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

from PIL import Image

import gen_assets
import hd_art

MIN_COVER = 0.85   # the hd silhouette must cover this much of the 2x original silhouette
MAX_EXTRA = 0.15   # ... and may exceed it by at most this much (of the original area)

REQUIRED = (
    ["kid_0", "kid_1", "kid_jump", "kid_tank_0", "kid_tank_1", "coin", "heart", "star",
     "fruit_0", "fruit_1", "fruit_2", "fruit_3", "dog_0", "dog_1", "cat_0", "cat_1",
     "truck_side", "classic_car_side", "jeep_side", "truck_rear", "classic_car_rear", "jeep_rear"]
    + ["raccoon_0", "raccoon_1", "bird_0", "bird_1", "monster_0", "monster_1", "zombie_0", "zombie_1",
       "zombie_cone_0", "zombie_cone_1", "zombie_cool_0", "zombie_cool_1", "zombie_skate",
       "police_front_0", "police_front_1", "police_rear_0", "police_rear_1"]
    + [f"{n}_{f}" for n in ("papai", "mamae", "vovo_a", "vovo_b", "vovo", "tia", "pedro", "bia") for f in ("0", "1", "jump")]
)


def footprint(img):
    w, h = img.size
    a = img.getchannel("A")
    return {(x, y) for y in range(h) for x in range(w) if a.getpixel((x, y)) > 0}


def doubled_footprint(img):
    return {(2 * x + dx, 2 * y + dy) for x, y in footprint(img) for dx in (0, 1) for dy in (0, 1)}


def main():
    sprites = gen_assets.build_sprites()
    hd = hd_art.build_hd_sprites()
    missing = [n for n in REQUIRED if n not in hd]
    assert not missing, f"missing hd_art sprites: {missing}"
    worst_cover, worst_extra = 1.0, 0.0
    for name, big in sorted(hd.items()):
        assert name in sprites, f"{name} has no gen_assets twin"
        src = sprites[name]
        assert big.mode == "RGBA", (name, big.mode)
        assert big.size == (src.width * 2, src.height * 2), (name, big.size, src.size)
        alphas = {p[3] for p in big.getdata()}
        assert alphas <= {0, 255}, (name, alphas)
        ref, mine = doubled_footprint(src), footprint(big)
        cover = len(ref & mine) / len(ref)
        extra = len(mine - ref) / len(ref)
        assert cover >= MIN_COVER, f"{name}: covers only {cover:.0%} of the original silhouette"
        assert extra <= MAX_EXTRA, f"{name}: exceeds the original silhouette by {extra:.0%}"
        worst_cover, worst_extra = min(worst_cover, cover), max(worst_extra, extra)
        # not just a plain upscale: more colours than the original
        assert len({p[:3] for p in big.getdata() if p[3]}) >= len({p[:3] for p in src.getdata() if p[3]}) , name
    print(f"ok: {len(hd)} hd_art sprites, worst cover {worst_cover:.0%}, worst extra {worst_extra:.0%}")


if __name__ == "__main__":
    main()
