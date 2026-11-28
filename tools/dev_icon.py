"""The dev APK launcher icon: the same icon in gray with a DEV band, so the owner tells the two APKs apart at a glance."""
import os

from PIL import Image, ImageDraw, ImageOps

# 3x5 pixel letters for the band
LETTERS = {
    "D": ["110", "101", "101", "101", "110"],
    "E": ["111", "100", "110", "100", "111"],
    "V": ["101", "101", "101", "101", "010"],
}


def dev_icon(icon, px):
    """Returns the px sized dev icon: grayscale art plus a dark DEV band at the bottom."""
    big = icon.resize((px, px), Image.NEAREST).convert("RGBA")
    gray = ImageOps.grayscale(big.convert("RGB")).convert("RGBA")
    gray.putalpha(big.getchannel("A"))
    d = ImageDraw.Draw(gray)
    cell = max(1, px // 32)
    band_h = 7 * cell
    top = px - band_h - cell
    d.rectangle([0, top, px - 1, top + band_h], fill=(40, 40, 40, 255))
    text_w = (3 * 3 + 2) * cell
    x0, y0 = (px - text_w) // 2, top + cell
    for i, ch in enumerate("DEV"):
        for r, row in enumerate(LETTERS[ch]):
            for c, bit in enumerate(row):
                if bit == "1":
                    x = x0 + (i * 4 + c) * cell
                    y = y0 + r * cell
                    d.rectangle([x, y, x + cell - 1, y + cell - 1], fill=(255, 255, 255, 255))
    return gray


def write_dev_icons(icon, dev_res, sizes):
    """Writes ic_launcher.png into the dev flavor res folders, which override the main icon only in the dev APK."""
    for folder, px in sizes:
        os.makedirs(os.path.join(dev_res, folder), exist_ok=True)
        dev_icon(icon, px).save(os.path.join(dev_res, folder, "ic_launcher.png"))
