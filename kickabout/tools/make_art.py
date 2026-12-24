#!/usr/bin/env python3
"""Builds the app icon and the logo from the pictures made by test/src/kickabout/test/IconArt.java.

Usage: make_art.py <dir with icon0_black.png ...> <lilita-one-latin-400-normal.woff> <android/res> <assets> [previews]
"""
import os, sys, zlib
import numpy as np
from fontTools.ttLib import TTFont
from PIL import Image, ImageChops, ImageDraw, ImageFilter, ImageFont

ART, WOFF, RES, ASSETS = sys.argv[1:5]
TILT = -11
INK, CREAM = (16, 34, 58), (255, 246, 226)


def cut(n):
    """The render without its background: how far black shows through is how clear it is."""
    b, w = (np.asarray(Image.open(os.path.join(ART, f"icon{n}_{k}.png")).convert("RGB")).astype(np.float32) for k in ("black", "white"))
    a = np.clip(1 - (w - b).mean(-1) / 255, 0, 1)
    rgb = b / np.maximum(a, 1e-3)[..., None]
    rgb = 255 * (np.clip(rgb, 0, 255) / 255) ** .84
    im = Image.fromarray(np.dstack([np.clip(rgb, 0, 255), a * 255]).astype(np.uint8), "RGBA")
    return im.crop(im.getchannel("A").point(lambda v: 255 if v > 20 else 0).getbbox())


def grow(mask, r):
    """The mask made r pixels fatter, with round corners."""
    k = 4
    s = mask.resize((mask.width // k, mask.height // k), Image.LANCZOS).filter(ImageFilter.GaussianBlur(r / k * .8))
    return s.point(lambda v: max(0, min(255, int((v - 40) * 14)))).resize(mask.size, Image.BICUBIC).filter(ImageFilter.GaussianBlur(1))


def flat(size, col, mask):
    im = Image.new("RGBA", size, col + (0,)); im.putalpha(mask); return im


def icon():
    n = 1296
    y, x = (np.mgrid[0:n, 0:n] + .5) / n * 108 - 54
    r = np.hypot(x + 2, y - 4)
    ray = (np.sin(np.arctan2(y - 4, x + 2) * 11 + .3) * r * .5 + .5).clip(0, 1)[..., None]
    t = np.clip(r / 62, 0, 1)[..., None]
    back = (np.array([92, 214, 236]) * (1 - t) + np.array([24, 118, 200]) * t) * (1 - ray) + (np.array([166, 236, 244]) * (1 - t) + np.array([44, 146, 222]) * t) * ray
    hill = 21 + .010 * (x - 6) ** 2
    g = np.clip((y - hill) * 10, 0, 1)[..., None]
    mow = (np.floor((x * .9 + (y - 20) * x * .02) / 9) % 2)[..., None]
    back = back * (1 - g) + (np.array([84, 190, 78]) * mow + np.array([104, 208, 90]) * (1 - mow)) * g
    back = Image.fromarray(np.clip(back, 0, 255).astype(np.uint8))
    # Leaning back into the shot.
    p = cut(0).rotate(TILT, Image.BICUBIC, expand=True); p = p.crop(p.getchannel("A").getbbox())
    k = 67 / 108 * n / p.height
    p = p.resize((round(p.width * k), round(p.height * k)), Image.LANCZOS)
    front = Image.new("RGBA", (n, n), INK + (0,))
    at = (round(n / 2 - p.width * .50), round(n / 2 - p.height * .505))
    m = Image.new("L", (n, n)); m.paste(p.getchannel("A"), at)
    front.alpha_composite(flat((n, n), INK, ImageChops.offset(grow(m, 26), 0, 12).point(lambda v: v // 3)))
    front.alpha_composite(flat((n, n), CREAM, grow(m, 17)))
    front.alpha_composite(p, at)
    for name, px in (("mdpi", 108), ("hdpi", 162), ("xhdpi", 216), ("xxhdpi", 324), ("xxxhdpi", 432)):
        d = os.path.join(RES, "mipmap-" + name)
        os.makedirs(d, exist_ok=True)
        back.resize((px, px), Image.LANCZOS).save(os.path.join(d, "icon_back.png"))
        front.resize((px, px), Image.LANCZOS).save(os.path.join(d, "icon_front.png"))
    whole = back.convert("RGBA"); whole.alpha_composite(front)
    return whole.crop((216, 216, 1080, 1080))


def logo():
    w, h, s = 2048, 704, 430
    f = TTFont(WOFF); f.flavor = None; ttf = os.path.join(ART, "lilita.ttf"); f.save(ttf)
    font = ImageFont.truetype(ttf, s)
    word = "Kickabout"
    face, x, places = Image.new("L", (w, h)), 0, []
    for i, c in enumerate(word):
        places.append(x); x += (s * .56 if c == "o" else font.getlength(c)) + 5
    left = (w - x) / 2
    spot = None
    for i, c in enumerate(word):
        u = (i - 4) / 4
        adv = (places[i + 1] if i < 8 else x) - places[i]
        cx, cy, tilt = left + places[i] + adv / 2, h * .53 + 46 * u * u - 20 + (0, 14, -6, 8, -8, 8, -4, 10, -6)[i], -7 * u + (3, -3, 2, -3, 3, -2, 0, 2, -3)[i]
        if c == "o":
            spot = (cx, cy + s * .115); continue
        g = Image.new("L", (s * 2, s * 2)); ImageDraw.Draw(g).text((s - adv / 2, s * 1.36), c, 255, font, anchor="ls")
        g = g.rotate(tilt, Image.BICUBIC)
        face.paste(255, (round(cx - s), round(cy - s)), g)
    ball = cut(1); d = round(s * .60); ball = ball.resize((d, d), Image.LANCZOS)
    at = (round(spot[0] - d / 2), round(spot[1] - d / 2))
    every = face.copy(); every.paste(255, at, ball.getchannel("A"))
    out = Image.new("RGBA", (w, h), INK + (0,))
    rim = grow(every, 27)
    for k in range(26, 0, -2): out.alpha_composite(flat((w, h), (10, 22, 40), ImageChops.offset(rim, 0, k)))
    out.alpha_composite(flat((w, h), INK, rim))
    for k in range(13, 0, -1): out.alpha_composite(flat((w, h), (226, 84, 58), ImageChops.offset(face, 0, k)))
    yy = np.linspace(0, 1, h)[:, None, None]
    t = np.clip((yy - .28) / .48, 0, 1)
    fill = np.where(t < .52, np.array([255, 252, 240]) * (1 - t) + np.array([255, 236, 170]) * t, np.array([255, 214, 84]) * (1 - t) + np.array([255, 176, 46]) * t)
    fill = Image.fromarray(np.broadcast_to(fill, (h, w, 3)).astype(np.uint8)).convert("RGBA"); fill.putalpha(face)
    out.alpha_composite(fill)
    out.alpha_composite(ball, at)
    out = out.resize((w // 2, h // 2), Image.LANCZOS)
    a = np.asarray(out)
    with open(os.path.join(ASSETS, "logo.dat"), "wb") as o: o.write(np.array([w // 2, h // 2], ">u2").tobytes() + zlib.compress(a.tobytes(), 9))
    return out


i, l = icon(), logo()
if len(sys.argv) > 5:
    sheet = Image.new("RGB", (1500, 760), (120, 170, 110))
    c = Image.new("L", i.size); ImageDraw.Draw(c).ellipse((0, 0, i.width - 1, i.height - 1), fill=255)
    q = Image.new("L", i.size); ImageDraw.Draw(q).rounded_rectangle((0, 0, i.width - 1, i.height - 1), 190, fill=255)
    x = 10
    for m, d in ((q, 380), (c, 380), (q, 150), (c, 150), (q, 72), (c, 72), (c, 48)):
        sheet.paste(i.convert("RGB").resize((d, d), Image.LANCZOS), (x, 10), m.resize((d, d), Image.LANCZOS)); x += d + 14
    sheet.paste(l, (10, 400), l); k = l.resize((420, 144), Image.LANCZOS); sheet.paste(k, (1060, 480), k)
    sheet.save(sys.argv[5])
