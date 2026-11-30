"""The 32 bit BIG text atlas (font_x8.png) and a PIL twin of the PixelFont draw logic for it.

Glyphs are rebuilt from the 5x7 bitmap mask: nearest upscale, a small gaussian (corner radius about a third of a pixel),
a threshold, then an antialiased downscale. The blur is kept small so thin joins and counters of 3, 2, 8 stay open.
"""
from PIL import Image, ImageChops, ImageFilter

SLOT = 48          # atlas pixels per glyph slot
GLYPH_W, GLYPH_H = 40, 56
SUPER = 32         # supersampling factor per font pixel
BLUR = 0.30        # gaussian sigma in font pixels
CUT = 120          # threshold (0..255) on the blurred mask


def glyph_mask(font_rgba, i):
    """The smooth 40x56 alpha mask of glyph i of the 5x7 font strip."""
    g = font_rgba.crop((i * 6, 0, i * 6 + 5, 7)).split()[3].point(lambda v: 255 if v > 0 else 0)
    pad = Image.new("L", (7, 9), 0)
    pad.paste(g, (1, 1))
    big = pad.resize((7 * SUPER, 9 * SUPER), Image.NEAREST).filter(ImageFilter.GaussianBlur(SUPER * BLUR))
    big = big.point(lambda v: 255 if v > CUT else 0)
    return big.crop((SUPER, SUPER, SUPER * 6, SUPER * 8)).resize((GLYPH_W, GLYPH_H), Image.LANCZOS)


def build_atlas(font_img):
    """The font_x8.png atlas: white glyphs with a smooth alpha, SLOT px per glyph."""
    font = font_img.convert("RGBA")
    n = font.width // 6
    out = Image.new("RGBA", (n * SLOT, GLYPH_H), (0, 0, 0, 0))
    for i in range(n):
        glyph = Image.new("RGBA", (GLYPH_W, GLYPH_H), (255, 255, 255, 0))
        glyph.putalpha(glyph_mask(font, i))
        out.paste(glyph, (i * SLOT, 0))
    return out


def outline_radius(scale):
    """Outline radius in virtual pixels, the same formula as PixelFont.outlineRadius."""
    return 0.5 + 0.04 * scale


def outline_offsets(scale):
    """The 8 symmetric outline offsets (dx, dy) in virtual pixels."""
    r = outline_radius(scale)
    d = r * 0.75
    return [(r, 0), (-r, 0), (0, r), (0, -r), (d, d), (-d, d), (d, -d), (-d, -d)]


def render(atlas, index, scale, px=6, fill=(255, 255, 255), outline=(30, 24, 28), pad=3):
    """A PIL render of one glyph as the game draws it: outline pass at 8 offsets, then the fill pass.
    px: screen pixels per virtual pixel. Returns an RGB image on a mid grey background."""
    gw, gh = 5 * scale * px, 7 * scale * px
    m = pad * px
    img = Image.new("RGB", (gw + 2 * m, gh + 2 * m), (150, 190, 215))
    mask = atlas.crop((index * SLOT, 0, index * SLOT + GLYPH_W, GLYPH_H)).split()[3].resize((gw, gh), Image.BILINEAR)
    for dx, dy in outline_offsets(scale):
        img.paste(Image.new("RGB", (gw, gh), outline), (m + round(dx * px), m + round(dy * px)), mask)
    img.paste(Image.new("RGB", (gw, gh), fill), (m, m), mask)
    return img
