#!/usr/bin/env python3
"""Puts together the icon, the title and the sheet of gear and portrait pictures, all from the game's own renders.
Usage: make_icon.py <android res dir> <dir with jost-latin-600-normal.woff> <assets dir> <dir from test Pictures, Tour scenes and Look3D icon> [preview.png]"""
import glob, os, sys, tempfile, zlib
import numpy as np
from PIL import Image, ImageDraw, ImageFilter, ImageFont
from fontTools.ttLib import TTFont

RES, FONTS, ASSETS, PICS, PREVIEW = sys.argv[1], sys.argv[2], sys.argv[3], sys.argv[4], sys.argv[5] if len(sys.argv) > 5 else None


def picture(name):
    """Cuts a picture out of its two renders, on black and on white."""
    k, w = (np.asarray(Image.open(f"{PICS}/{name}{c}.png").convert("RGB"), np.float32) for c in "kw")
    a = np.clip(1 - (w - k).mean(-1) / 255, 0, 1)
    return Image.fromarray(np.concatenate([np.clip(k / np.maximum(a, .02)[..., None], 0, 255), a[..., None] * 255], -1).astype(np.uint8), "RGBA")


# The icon: a ball rising into the far top corner at sundown. The ball is its own layer, so launchers can float it.
back, front = Image.open(PICS + "/icon.png").convert("RGB"), picture("iconball")
S = back.width
x0, y0, x1, y1 = front.getchannel("A").point(lambda v: 255 * (v > 127)).getbbox()
gy, gx = np.mgrid[0:S, 0:S].astype(np.float32); r = min(x1 - x0, y1 - y0) / 2 - 1
nx, ny = (gx - (x0 + x1) / 2) / r, (gy - (y0 + y1) / 2) / r; q = np.hypot(nx, ny); nz = np.sqrt(np.clip(1 - q * q, 0, 1))
# Shaded for a small size: sky from above, dusk on the near side, the low sun along the edge that faces it.
sky, sun = np.clip(-ny * .75 - nx * .25 + nz * .62, 0, 1), np.clip(nx * .72 + ny * .69, 0, 1) * np.clip(1 - nz * 1.15, 0, 1) ** 1.2
f = np.asarray(front, np.float32).copy()
f[..., :3] = np.clip(f[..., :3] * (.50 + .60 * sky)[..., None] * np.array((.97, 1, 1.07)) + sun[..., None] * np.array((255, 170, 80)) * 1.5, 0, 255)
f[..., 3] = np.clip((1 - q) * r + .5, 0, 1) * 255
front = Image.fromarray(f.astype(np.uint8), "RGBA")
soft = Image.new("RGBA", (S, S)); soft.putalpha(front.getchannel("A").filter(ImageFilter.GaussianBlur(S * .012)).point(lambda v: v * 2 // 5))
soft.alpha_composite(front); front = soft
for name, px in (("mdpi", 108), ("hdpi", 162), ("xhdpi", 216), ("xxhdpi", 324), ("xxxhdpi", 432)):
    d = os.path.join(RES, "mipmap-" + name); os.makedirs(d, exist_ok=True)
    back.resize((px, px), Image.LANCZOS).save(os.path.join(d, "icon_back.png")); front.resize((px, px), Image.LANCZOS).save(os.path.join(d, "icon_front.png"))


def title():
    """The name in plain light letters on two lines, the dot of the first i a sun about to set."""
    k = 2; W, H = 960 * k, 400 * k
    f = TTFont(os.path.join(FONTS, "jost-latin-600-normal.woff")); f.flavor = None
    path = os.path.join(tempfile.mkdtemp(), "f.ttf"); f.save(path)
    word = Image.new("L", (W, H)); d = ImageDraw.Draw(word); right = 0
    for text, size, base, gap in (("Freekick", 212, 214, 5), ("in Style", 104, 338, 5)):
        font = ImageFont.truetype(path, size * k); gap *= k; first = right == 0; room = 10 * k if first else 0       # room for the sun beside the k
        total = sum(font.getlength(c) + gap for c in text) - gap + 2 * room; x, y = (W - total) / 2 if first else right - total, base * k
        for c in text:
            sunny = first and c == "i"; x += room * sunny
            d.text((x, y), c, font=font, fill=255, anchor="ls"); w = font.getlength(c)
            if sunny:                                       # its own dot goes, the sun comes up in that place
                low, r = -font.getbbox("x", anchor="ls")[1], 28 * k
                d.rectangle([x - gap / 2, 0, x + w + gap / 2, y - low - 1], fill=0); sun = (x + w / 2, y - low - r * 1.55); x += room
            x += w + gap
        right = x - gap
    disc = Image.new("L", (W, H)); ImageDraw.Draw(disc).ellipse([sun[0] - r, sun[1] - r, sun[0] + r, sun[1] + r], fill=255)
    im = Image.new("RGBA", (W, H), (16, 26, 48, 0))
    im.putalpha(Image.fromarray(np.maximum(np.asarray(word), np.asarray(disc))).filter(ImageFilter.GaussianBlur(11 * k)).point(lambda v: v * 9 // 20))
    yy, xx = np.mgrid[0:H, 0:W].astype(np.float32); q = np.hypot(xx - sun[0], yy - sun[1]) / r
    glow = Image.new("RGBA", (W, H), (255, 176, 84, 0)); glow.putalpha(Image.fromarray((np.clip(1 - (q - 1) / 1.15, 0, 1) ** 2.2 * 150).astype(np.uint8))); im.alpha_composite(glow)
    v = np.clip((yy - (sun[1] - r)) / (2 * r), 0, 1)[..., None]
    face = np.array((255, 236, 170), np.float32) * (1 - v) + np.array((255, 148, 66), np.float32) * v
    im.paste(Image.fromarray(face.astype(np.uint8)), (0, 0), disc)
    im.paste((255, 252, 244), (0, 0), word)
    return im.resize((960, 400), Image.LANCZOS)


C = 112
SCENES = [(.47, .60, .33), (.50, .37, .20), (.50, .38, .20), (.46, .66, .27)]                                 # middle and half width of the part to show
sheet = Image.new("RGBA", (1008, 400 + 8 * C + 224)); logo = title(); sheet.paste(logo, (0, 0))
count = len(glob.glob(PICS + "/pic*k.png")); gear = count - 32
for n in range(count):
    p = picture(f"pic{n:02d}")
    if n < gear:                                            # clothes and balls fill their square; heads keep their framing
        b = p.getbbox(); p = p.crop(b); e = int(max(p.size) * 1.08); q = Image.new("RGBA", (e, e)); q.paste(p, ((e - p.width) // 2, (e - p.height) // 2)); p = q
    sheet.paste(p.resize((C, C), Image.LANCZOS), (n % 9 * C, 400 + n // 9 * C))
for i in range(4):                                          # what each mode looks like, from test Tour, part "scenes"
    p = Image.open(PICS + f"/scene{i}.png").convert("RGBA"); w, h = p.size; x, y, r = SCENES[i]
    sheet.paste(p.crop((int((x - r) * w), int((y - r) * h), int((x + r) * w), int((y + r) * h))).resize((224, 224), Image.LANCZOS), (i * 252, 400 + 8 * C))
open(os.path.join(ASSETS, "pictures.dat"), "wb").write(zlib.compress(np.asarray(sheet).tobytes(), 9))
print(count, "pictures,", sheet.size, os.path.getsize(os.path.join(ASSETS, "pictures.dat")) // 1024, "KB")

if PREVIEW:
    full = back.convert("RGBA"); full.alpha_composite(front)
    out = Image.new("RGB", (1500, 1040), (120, 176, 214)); out.paste((60, 130, 80), (0, 620, 1500, 1040)); out.paste(logo, (20, 630), logo)
    for i, (r, size) in enumerate(((.5, 512), (.24, 512), (.5, 96), (.24, 96), (.5, 48))):
        c = full.crop((S // 6, S // 6, S * 5 // 6, S * 5 // 6)).resize((size * 2, size * 2), Image.LANCZOS)
        m = Image.new("L", (size * 2, size * 2), 0); ImageDraw.Draw(m).rounded_rectangle([0, 0, size * 2 - 1, size * 2 - 1], radius=int(r * size * 2), fill=255)
        out.paste(c.resize((size, size), Image.LANCZOS), [(30, 50), (580, 50), (1130, 60), (1250, 60), (1130, 200)][i], m.resize((size, size), Image.LANCZOS))
    out.save(PREVIEW)
