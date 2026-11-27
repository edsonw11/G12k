"""Writes the 32 bit look sprites: every generated sprite upscaled 2x as res/drawable-nodpi/<name>_hd.png."""
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import gen_assets  # noqa: E402
from hd_upscale import upscale  # noqa: E402

OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "android", "app", "src", "main", "res", "drawable-nodpi")

if __name__ == "__main__":
    sprites = gen_assets.build_sprites()
    for name, img in sprites.items():
        upscale(img).save(os.path.join(OUT, name + "_hd.png"))
    print(f"hd sprites: {len(sprites)}")
