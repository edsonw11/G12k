"""Writes the 32 bit look sprites as res/drawable-nodpi/<name>_hd.png (exactly 2x the size of <name>.png) and
<name>_hd4.png (exactly 4x: the 2x twin smoothed once more, for the screens that draw a sprite magnified 3x to 6x).

Sprites drawn by hand in hd_art.py (people, animals, pickups, vehicles) are used as they are;
every other sprite falls back to the automatic hd_upscale.upscale().
"""
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import gen_assets  # noqa: E402
import big_font  # noqa: E402
import hd_art  # noqa: E402
from hd_upscale import upscale, _scale2x  # noqa: E402
from PIL import Image, ImageFilter  # noqa: E402


def smooth_font(img):
    """The 32 bit text: the pixel font scaled 4x with Scale2x twice, so the letters get rounded corners and smooth
    diagonals instead of big square blocks (PixelFont uses it on the 32 bit canvas)."""
    w, h = img.size
    px = list(img.getdata())
    for _ in range(2):
        px = _scale2x(px, w, h)
        w, h = w * 2, h * 2
    out = Image.new("RGBA", (w, h))
    out.putdata(px)
    return out

def smooth_font8(img):
    """The 32 bit BIG text atlas (scale 2 and up): see big_font.build_atlas."""
    return big_font.build_atlas(img)


def twin4(big2):
    """The 4x twin: Scale2x on the hand tuned 2x twin, so edges get rounded corners instead of big square pixels.
    Alpha stays 0 or 255 (the smooth look at draw time comes from bilinear filtering in HdCanvas)."""
    w, h = big2.size
    px = _scale2x([p if p[3] > 0 else (0, 0, 0, 0) for p in big2.convert("RGBA").getdata()], w, h)
    out = Image.new("RGBA", (w * 2, h * 2))
    out.putdata(px)
    return out


OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "android", "app", "src", "main", "res", "drawable-nodpi")

if __name__ == "__main__":
    sprites = gen_assets.build_sprites()
    art = hd_art.build_hd_sprites()
    art4 = hd_art.build_hd4_sprites()
    for name, img in sprites.items():
        big = art.get(name)
        if big is None or big.size != (img.width * 2, img.height * 2):
            big = upscale(img)
        big.save(os.path.join(OUT, name + "_hd.png"))
        if name != "font":  # the font has its own smooth 4x (font_x4.png)
            (art4[name] if name in art4 and art4[name].size == (img.width * 4, img.height * 4) else twin4(big)).save(os.path.join(OUT, name + "_hd4.png"))
        if name == "font":
            smooth_font(img).save(os.path.join(OUT, "font_x4.png"))
            smooth_font8(img).save(os.path.join(OUT, "font_x8.png"))
    print(f"hd sprites: {len(sprites)} ({len(art)} from hd_art, {len(sprites) - len(art)} upscaled)")
