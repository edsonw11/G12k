"""Pixel-art aware 2x upscaler for the "32 BITS" sprite option.

Pipeline (pure Python + PIL, no blur, no new alpha values):
  1. Scale2x/EPX: every source pixel becomes a 2x2 block; blocks at diagonal
     corners are cut to follow the diagonal, so staircases turn into smoother
     slopes and outer corners get rounded.
  2. Outline thinning: the outline would be 2 px thick after step 1, so its
     inner row is handed back to the neighbouring fill colour. The result is a
     continuous 1 px outline at the new size.
  3. Shading: on each colour region, a 1 px lighter highlight on the top and
     left inner edge and a 1 px darker shade on the bottom and right inner edge
     (same hue, computed from the region's own colour). Regions that are too
     thin to hold both (1 px wide or tall) are left flat.

Alpha is never modified: every output pixel is either fully transparent or
carries the alpha of the source pixel it came from (255 for all sprites,
except the cloud, which keeps its own constant translucency).

Usage: python3 tools/hd_upscale.py SRC_DIR DST_DIR
"""
import os
import sys
from collections import Counter

from PIL import Image

OUTLINE = (43, 29, 26)
CLEAR = (0, 0, 0, 0)

LIGHT_MIX = 0.30   # fraction towards white
DARK_MIX = 0.72    # multiplier towards black


def lighter(rgb):
    return tuple(min(255, round(c + (255 - c) * LIGHT_MIX)) for c in rgb[:3])


def darker(rgb):
    return tuple(round(c * DARK_MIX) for c in rgb[:3])


def _scale2x(px, w, h):
    def at(x, y):
        return px[y * w + x] if 0 <= x < w and 0 <= y < h else CLEAR

    out = [CLEAR] * (w * 2 * h * 2)
    w2 = w * 2
    for y in range(h):
        for x in range(w):
            p = at(x, y)
            a, b, c, d = at(x, y - 1), at(x + 1, y), at(x - 1, y), at(x, y + 1)
            e0 = a if (c == a and c != d and a != b) else p
            e1 = b if (a == b and a != c and b != d) else p
            e2 = c if (d == c and d != b and c != a) else p
            e3 = d if (b == d and b != a and d != c) else p
            i = (2 * y) * w2 + 2 * x
            out[i], out[i + 1], out[i + w2], out[i + w2 + 1] = e0, e1, e2, e3
    return out


def _opaque(p):
    return p[3] > 0


def _is_outline(p):
    return p[3] > 0 and p[:3] == OUTLINE


def _thin_outline(px, w, h):
    """Turn the 2 px outline band back into a 1 px one (keeps the outer row)."""
    def at(x, y):
        return px[y * w + x] if 0 <= x < w and 0 <= y < h else CLEAR

    res = list(px)
    n4 = ((0, -1), (1, 0), (0, 1), (-1, 0))
    for y in range(h):
        for x in range(w):
            p = px[y * w + x]
            if not _is_outline(p):
                continue
            nb = [at(x + dx, y + dy) for dx, dy in n4]
            if any(not _opaque(q) for q in nb):
                continue  # outer row of the outline
            # inner row only when it touches the outer row and a fill colour
            if not any(_is_outline(q) and any(not _opaque(at(x + dx + ex, y + dy + ey)) for ex, ey in n4)
                       for q, (dx, dy) in zip(nb, n4)):
                continue
            fills = [q for q in nb if _opaque(q) and not _is_outline(q)]
            if fills:
                res[y * w + x] = Counter(fills).most_common(1)[0][0]
    return res


def _shade(px, w, h):
    def at(x, y):
        return px[y * w + x] if 0 <= x < w and 0 <= y < h else CLEAR

    res = list(px)
    for y in range(h):
        for x in range(w):
            p = px[y * w + x]
            if not _opaque(p) or _is_outline(p):
                continue
            up, dn, lf, rt = at(x, y - 1), at(x, y + 1), at(x - 1, y), at(x + 1, y)
            hi = (up != p and dn == p) or (lf != p and rt == p)
            lo = (dn != p and up == p) or (rt != p and lf == p)
            if hi and not lo:
                res[y * w + x] = lighter(p) + (p[3],)
            elif lo and not hi:
                res[y * w + x] = darker(p) + (p[3],)
            elif hi and lo:
                # corner between a top/left edge and a bottom/right edge: stay flat
                pass
    return res


def upscale(img):
    """Return `img` at exactly 2x size as hand-made-looking higher resolution."""
    src = img.convert("RGBA")
    w, h = src.size
    px = [p if p[3] > 0 else CLEAR for p in src.getdata()]
    big = _scale2x(px, w, h)
    w2, h2 = w * 2, h * 2
    big = _thin_outline(big, w2, h2)
    big = _shade(big, w2, h2)
    out = Image.new("RGBA", (w2, h2))
    out.putdata(big)
    return out


def upscale_dir(src_dir, dst_dir):
    """Upscale every PNG in src_dir into dst_dir (same file names). Returns the count."""
    os.makedirs(dst_dir, exist_ok=True)
    n = 0
    for name in sorted(os.listdir(src_dir)):
        if name.lower().endswith(".png"):
            with Image.open(os.path.join(src_dir, name)) as im:
                upscale(im).save(os.path.join(dst_dir, name))
            n += 1
    return n


if __name__ == "__main__":
    if len(sys.argv) != 3:
        sys.exit("usage: python3 tools/hd_upscale.py SRC DST")
    print(f"ok: {upscale_dir(sys.argv[1], sys.argv[2])} sprites upscaled")
