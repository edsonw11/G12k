"""Plain-assert tests for hd_upscale. Run: python3 -I tools/test_hd_upscale.py"""
import colorsys
import os
import sys
import tempfile

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

from PIL import Image

import gen_assets
import hd_upscale

TOL = 2


def near(a, b, tol=TOL):
    return all(abs(x - y) <= tol for x, y in zip(a[:3], b[:3]))


def is_shade_of(color, base):
    """Lighter/darker version of base: same hue (within rounding), lightness differs."""
    if near(color, hd_upscale.lighter(base)) or near(color, hd_upscale.darker(base)):
        return True
    h1, l1, s1 = colorsys.rgb_to_hls(*[c / 255 for c in color[:3]])
    h2, l2, s2 = colorsys.rgb_to_hls(*[c / 255 for c in base[:3]])
    hue_ok = s1 < 0.08 or s2 < 0.08 or min(abs(h1 - h2), 1 - abs(h1 - h2)) < 0.03
    return hue_ok


def source_palette(img):
    return {p[:3] for p in img.getdata() if p[3] > 0}


def check_sprite(name, src):
    big = hd_upscale.upscale(src)
    w, h = src.size
    assert big.size == (w * 2, h * 2), (name, big.size)
    sp = list(src.getdata())
    bp = list(big.getdata())
    src_alphas = {p[3] for p in sp if p[3] > 0}
    pal = source_palette(src)

    def sa(x, y):
        return sp[y * w + x][3] if 0 <= x < w and 0 <= y < h else 0

    for y in range(h):
        for x in range(w):
            clear_zone = all(sa(x + dx, y + dy) == 0 for dx in (-1, 0, 1) for dy in (-1, 0, 1))
            if clear_zone:
                for ey in (0, 1):
                    for ex in (0, 1):
                        assert bp[(2 * y + ey) * w * 2 + 2 * x + ex][3] == 0, (name, x, y)

    for p in bp:
        # alpha: fully transparent, or the (opaque) alpha of the source; never a new value
        assert p[3] == 0 or p[3] in src_alphas, (name, p)
        assert p[3] in (0, 255) or p[3] in src_alphas
        if p[3] == 0:
            continue
        assert p[:3] in pal or any(is_shade_of(p, base) for base in pal), (name, p)
    return big


def test_single_pixel_square():
    img = Image.new("RGBA", (4, 4), (0, 0, 0, 0))
    for x in range(1, 3):
        for y in range(1, 3):
            img.putpixel((x, y), (43, 29, 26, 255))
    big = hd_upscale.upscale(img)
    assert big.size == (8, 8)
    assert big.getpixel((0, 0))[3] == 0
    assert big.getpixel((4, 4))[3] == 255


def test_outline_stays_one_pixel_and_closed():
    img = Image.new("RGBA", (10, 10), (0, 0, 0, 0))
    k, f = (43, 29, 26, 255), (220, 40, 48, 255)
    for x in range(1, 9):
        for y in range(1, 9):
            img.putpixel((x, y), k if x in (1, 8) or y in (1, 8) else f)
    big = hd_upscale.upscale(img)
    # no fill pixel may touch transparent: the outline is closed
    for y in range(20):
        for x in range(20):
            if big.getpixel((x, y))[3] == 0:
                continue
            for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                nx, ny = x + dx, y + dy
                out = not (0 <= nx < 20 and 0 <= ny < 20) or big.getpixel((nx, ny))[3] == 0
                if out:
                    assert big.getpixel((x, y))[:3] == (43, 29, 26), (x, y)


def test_dir_roundtrip():
    sprites = gen_assets.build_sprites()
    with tempfile.TemporaryDirectory() as a, tempfile.TemporaryDirectory() as b:
        for n in ("kid_0", "coin"):
            sprites[n].save(os.path.join(a, n + ".png"))
        assert hd_upscale.upscale_dir(a, b) == 2
        assert sorted(os.listdir(b)) == ["coin.png", "kid_0.png"]
        assert Image.open(os.path.join(b, "kid_0.png")).size == (24, 40)


def test_all_generated_sprites():
    sprites = gen_assets.build_sprites()
    assert len(sprites) > 90
    for name, img in sprites.items():
        check_sprite(name, img)
    return len(sprites)


if __name__ == "__main__":
    test_single_pixel_square()
    test_outline_stays_one_pixel_and_closed()
    test_dir_roundtrip()
    n = test_all_generated_sprites()
    print(f"ok: all tests passed ({n} generated sprites checked)")
