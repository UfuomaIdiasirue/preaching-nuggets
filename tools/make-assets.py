#!/usr/bin/env python3
"""Generate PNG assets (website icons, Play icon, feature graphic).
The repo ships SVG/vector icons so it stays text-only; run this locally
(pip install pillow) when PNG files are needed for the Play Console."""
import os
from PIL import Image, ImageDraw, ImageFont

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))


def font(sz, bold=True):
    name = "DejaVuSans-Bold.ttf" if bold else "DejaVuSans.ttf"
    for base in ("/usr/share/fonts/truetype/dejavu/", "/usr/share/fonts/"):
        p = os.path.join(base, name)
        if os.path.exists(p):
            return ImageFont.truetype(p, sz)
    return ImageFont.load_default()


def icon(size, path, maskable=False):
    img = Image.new("RGB", (size, size), (23, 37, 84))
    d = ImageDraw.Draw(img)
    pad = size * (0.18 if maskable else 0.08)
    d.rounded_rectangle([pad, pad, size - pad, size - pad], radius=size * 0.16, fill=(180, 83, 9))
    cx, w = size / 2, size * 0.13
    d.rounded_rectangle([cx - w, size * 0.24, cx + w, size * 0.55], radius=w, fill=(255, 255, 255))
    d.arc([cx - size * 0.20, size * 0.34, cx + size * 0.20, size * 0.70],
          start=0, end=180, fill=(255, 255, 255), width=max(4, int(size * 0.035)))
    d.line([cx, size * 0.68, cx, size * 0.78], fill=(255, 255, 255), width=max(4, int(size * 0.035)))
    d.line([cx - size * 0.12, size * 0.78, cx + size * 0.12, size * 0.78],
           fill=(255, 255, 255), width=max(4, int(size * 0.035)))
    img.save(path)


def feature_graphic(path):
    W, H = 1024, 500
    img = Image.new("RGB", (W, H), (23, 37, 84))
    d = ImageDraw.Draw(img)
    for x in range(W):
        d.line([(x, 0), (x, H)], fill=(int(23 + 101 * x / W), int(37 + 8 * x / W), int(84 - 66 * x / W)))
    icon_img = Image.open(os.path.join(ROOT, "icon-512.png")).resize((300, 300))
    img.paste(icon_img, (60, 100))
    d.text((390, 140), "Preaching Nuggets", font=font(52), fill=(255, 255, 255))
    d.text((392, 215), "Hear preaching live.\nNuggets release while you listen.",
           font=font(34, False), fill=(219, 234, 254))
    d.text((392, 330), "Choir mode names the song.", font=font(34, False), fill=(251, 191, 36))
    img.save(path)


if __name__ == "__main__":
    icon(192, os.path.join(ROOT, "icon-192.png"))
    icon(512, os.path.join(ROOT, "icon-512.png"))
    icon(512, os.path.join(ROOT, "icon-maskable-512.png"), maskable=True)
    icon(512, os.path.join(ROOT, "android", "play-icon-512.png"))
    feature_graphic(os.path.join(ROOT, "android", "play-feature-graphic-1024x500.png"))
    print("PNG assets generated.")
