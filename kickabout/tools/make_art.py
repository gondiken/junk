#!/usr/bin/env python3
"""Builds the app icon from the pictures made by test/src/kickabout/test/IconArt.java, printed like the game's posters.

Usage: make_art.py <dir with icon0_black.png and icon0_white.png> <android/res> [preview.png]
"""
import os, sys
import numpy as np
from PIL import Image, ImageDraw
from scipy.ndimage import gaussian_filter

ART, RES = sys.argv[1:3]
TILT = -9
INK = np.array([31, 42, 54.])


def cut(n):
    """The render without its background: how far black shows through is how clear it is."""
    b, w = (np.asarray(Image.open(os.path.join(ART, f"icon{n}_{k}.png")).convert("RGB")).astype(np.float32) for k in ("black", "white"))
    a = np.clip(1 - (w - b).mean(-1) / 255, 0, 1)
    rgb = b / np.maximum(a, 1e-3)[..., None]
    im = Image.fromarray(np.dstack([np.clip(rgb, 0, 255), a * 255]).astype(np.uint8), "RGBA")
    return im.crop(im.getchannel("A").point(lambda v: 255 if v > 20 else 0).getbbox())


def icon():
    n = 1296
    rng = np.random.default_rng(4)
    noise = sum(gaussian_filter(rng.standard_normal((n, n)), s) * s for s in (2.2, 4.5, 9))
    noise = noise / noise.std()
    y, x = (np.mgrid[0:n, 0:n] + .5) / n * 108 - 54

    def lay(img, d, col, soft=.8):
        """One flat ink wherever d is above nothing; its edge is as rough as soft says."""
        m = np.clip((d + noise * soft) * 9, 0, 1)[..., None]
        return img * (1 - m) + np.array(col) * m

    img = np.broadcast_to(np.array([44., 110, 122]), (n, n, 3))
    img = lay(img, (y + 22) * .30, (92, 158, 152), 2.2)
    img = lay(img, (y + 2) * .30, (160, 196, 168), 2.2)
    img = lay(img, 27 - np.hypot(x - 3, y + 5), (244, 226, 178), .15)
    img = lay(img, y - (17 + .008 * (x + 14) ** 2), (74, 130, 78), .25)
    img = lay(img, y - (22 + .3 * np.abs(((x + y * .7) % 22) - 11)) - 4, (98, 150, 80), .5)
    img = lay(img, 1 - np.hypot((x + 2) / 24, (y - 31) / 3.2), (38, 78, 62), .06)
    back = Image.fromarray(np.clip(img * (1 + noise[..., None] * .012), 0, 255).astype(np.uint8))
    p = cut(0).rotate(TILT, Image.BICUBIC, expand=True); p = p.crop(p.getchannel("A").getbbox())
    k = min(66 / 108 * n / p.height, 70 / 108 * n / p.width)
    p = p.resize((round(p.width * k), round(p.height * k)), Image.LANCZOS)
    front = Image.new("RGBA", (n, n), (31, 42, 54, 0))
    front.alpha_composite(p, (round(n / 2 - p.width / 2), round(n / 2 - p.height / 2)))
    for name, px in (("mdpi", 108), ("hdpi", 162), ("xhdpi", 216), ("xxhdpi", 324), ("xxxhdpi", 432)):
        d = os.path.join(RES, "mipmap-" + name)
        os.makedirs(d, exist_ok=True)
        back.resize((px, px), Image.LANCZOS).save(os.path.join(d, "icon_back.png"))
        front.resize((px, px), Image.LANCZOS).save(os.path.join(d, "icon_front.png"))
    whole = back.convert("RGBA"); whole.alpha_composite(front)
    return whole.crop((216, 216, 1080, 1080))


i = icon()
if len(sys.argv) > 3:
    sheet = Image.new("RGB", (1290, 400), (60, 70, 80))
    c = Image.new("L", i.size); ImageDraw.Draw(c).ellipse((0, 0, i.width - 1, i.height - 1), fill=255)
    q = Image.new("L", i.size); ImageDraw.Draw(q).rounded_rectangle((0, 0, i.width - 1, i.height - 1), 190, fill=255)
    x = 10
    for m, d in ((q, 380), (c, 380), (q, 150), (c, 150), (q, 72), (c, 48)):
        sheet.paste(i.convert("RGB").resize((d, d), Image.LANCZOS), (x, 10), m.resize((d, d), Image.LANCZOS)); x += d + 14
    sheet.save(sys.argv[3])
