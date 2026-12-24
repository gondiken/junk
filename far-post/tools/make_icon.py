#!/usr/bin/env python3
"""Prints the icon, the title and the sheet of gear and portrait pictures.
Usage: make_icon.py <android res dir> <dir with kaisei-tokumin-latin-800-normal.woff> <assets dir> <dir from test Pictures> [preview.png]"""
import glob, os, sys, tempfile, zlib
import numpy as np
from PIL import Image, ImageDraw, ImageFilter, ImageFont
from fontTools.ttLib import TTFont

RES, FONTS, ASSETS, PICS, PREVIEW = sys.argv[1], sys.argv[2], sys.argv[3], sys.argv[4], sys.argv[5] if len(sys.argv) > 5 else None
S = 1296                      # 108 dp at 12 pixels each
INK, PAPER, SEAL, OCHRE, SEA, PINE = (28, 35, 64), (244, 236, 214), (196, 62, 40), (226, 164, 62), (43, 92, 120), (44, 98, 84)
rng = np.random.default_rng(12)


def noise(w, h, cx, cy, octaves=3):
    """Smooth noise 0..1 with cells of cx by cy pixels."""
    out = np.zeros((h, w)); t = 0
    for o in range(octaves):
        g = rng.random((max(2, int(h / cy * 2 ** o) + 2), max(2, int(w / cx * 2 ** o) + 2)))
        out += np.asarray(Image.fromarray((g * 255).astype(np.uint8)).resize((w, h), Image.BICUBIC), float) / 255 * .5 ** o; t += .5 ** o
    return out / t


def mix(a, b, t): t = np.asarray(t, float)[..., None]; return np.asarray(a, float) * (1 - t) + np.asarray(b, float) * t


def picture(n):
    """Cuts a picture out of its two printings, on black and on white."""
    k, w = (np.asarray(Image.open(f"{PICS}/pic{n:02d}{c}.png").convert("RGB"), float) for c in "kw")
    a = np.clip(1 - (w - k).mean(-1) / 255, 0, 1)
    return Image.fromarray(np.concatenate([np.clip(k / np.maximum(a, .02)[..., None], 0, 255), a[..., None] * 255], -1).astype(np.uint8), "RGBA")


def cut(mask, rough=2.2, cell=26):
    """Gives a clean mask the edge of a knife in wood."""
    m = np.asarray(mask.filter(ImageFilter.GaussianBlur(rough * 1.3)), float) / 255
    n = (noise(mask.width, mask.height, cell, cell, 2) - .5) * .55
    return np.clip((m + n * (m > .02) * (m < .98) - .5) * 5 + .5, 0, 1)


def lay(im, mask, colour, grain=None):
    a = np.asarray(im, float).copy(); m = mask if isinstance(mask, np.ndarray) else np.asarray(mask, float) / 255
    c = np.asarray(colour, float) * (np.ones(m.shape)[..., None] if np.ndim(colour) == 1 else 1)
    if grain is not None: c = c * (.95 + .10 * grain)[..., None]
    o = m + a[..., 3] / 255 * (1 - m)
    a[..., :3] = (c * m[..., None] + a[..., :3] * (a[..., 3] / 255 * (1 - m))[..., None]) / np.maximum(o, 1e-4)[..., None]; a[..., 3] = o * 255
    return Image.fromarray(np.clip(a, 0, 255).astype(np.uint8), "RGBA")


def shape(w, h, fn):
    m = Image.new("L", (w, h), 0); fn(ImageDraw.Draw(m)); return m


grow = lambda m, n: Image.fromarray((np.clip((np.asarray(m.filter(ImageFilter.GaussianBlur(n * .62)), float) - 14) * 9, 0, 255)).astype(np.uint8))


def bezier(P, n=180):
    q = np.linspace(0, 1, n)[:, None]; P = [np.array(p, float) for p in P]
    c = (1 - q) ** 3 * P[0] + 3 * (1 - q) ** 2 * q * P[1] + 3 * (1 - q) * q * q * P[2] + q ** 3 * P[3]
    g = np.gradient(c, axis=0); g /= np.hypot(g[:, 0], g[:, 1])[:, None]
    return q, c, np.stack([-g[:, 1], g[:, 0]], 1)


def ribbon(d, P, a, b, w, k=1):
    """Part of the swirl behind the ball: from a to b across its width, narrowing to its tail."""
    q, c, n = bezier(P); u = w * (.10 + .90 * q ** .9)
    d.polygon([tuple(v * k) for v in np.concatenate([c + n * u * a, (c + n * u * b)[::-1]])], fill=255)


grain = noise(S, S, 420, 9, 3)
yy, xx = np.mgrid[0:S, 0:S] / S
X, Y, T = .735, .262, .050    # the top corner, and how thick the frame is
BALL, R = (.455, .535), .182

# Behind: a graded evening sky with a red sun, the net, a dark hill and the pitch.
v = yy + (noise(S, S, 500, 60) - .5) * .03
sky = mix((34, 62, 112), (110, 168, 186), np.clip((v - .10) / .32, 0, 1)); sky = mix(sky, (247, 222, 176), np.clip((v - .36) / .34, 0, 1))
back = lay(Image.new("RGBA", (S, S)), np.ones((S, S)), sky, grain)
back = lay(back, cut(shape(S, S, lambda d: d.ellipse([.52 * S, .36 * S, 1.0 * S, .84 * S], fill=255))), mix((206, 66, 42), (232, 116, 64), np.clip((yy - .40) / .4, 0, 1)), grain)
hill = [(0, .74)] + [(x, .735 - .055 * np.sin(x * 5.1 + .4) - .02 * np.sin(x * 13)) for x in np.linspace(0, 1, 60)] + [(1, 1), (0, 1)]
back = lay(back, cut(shape(S, S, lambda d: d.polygon([(a * S, b * S) for a, b in hill], fill=255))), mix((54, 96, 122), (92, 142, 146), np.clip((yy - .68) / .12, 0, 1)), grain)
back = lay(back, cut(shape(S, S, lambda d: d.polygon([(0, .815 * S), (S, .79 * S), (S, S), (0, S)], fill=255))), mix(PINE, (28, 66, 70), np.clip((yy - .82) / .16, 0, 1)), grain)


def bend(x, y):
    dx, dy = x - BALL[0], y - BALL[1]; k = .06 * np.exp(-(dx * dx + dy * dy) / .05) / (np.hypot(dx, dy) + .05)
    return ((x + dx * k) * S, (y + dy * k) * S)


def net(d):
    for a in range(-16, 30):
        for s in (1, -1):
            pts = [bend(q, Y + a / 9 * .62 + s * (q - .1) * .86) for q in np.linspace(-.2, X, 80)]
            pts = [p for p in pts if p[1] > Y * S]
            if len(pts) > 1: d.line(pts, fill=255, width=int(S * .0062), joint="curve")


back = lay(back, np.asarray(shape(S, S, net), float) / 255 * .80, (250, 244, 226))

fw = lambda d, e=0: (d.rectangle([-9, (Y - T / 2 - e) * S, (X + T / 2 + e) * S, (Y + T / 2 + e) * S], fill=255), d.rectangle([(X - T / 2 - e) * S, (Y - T / 2 - e) * S, (X + T / 2 + e) * S, S + 9], fill=255))
front = Image.new("RGBA", (S, S))
front = lay(front, cut(shape(S, S, lambda d: fw(d, .013))), INK)
front = lay(front, cut(shape(S, S, fw)), (253, 249, 236), grain)
front = lay(front, cut(shape(S, S, lambda d: (d.rectangle([-9, (Y + T * .16) * S, (X - T * .5) * S, (Y + T * .5) * S], fill=255), d.rectangle([(X + T * .14) * S, (Y - T * .1) * S, (X + T * .5) * S, S + 9], fill=255)))), (150, 172, 190), grain)
P = [(.30, 1.10), (.04, .93), (.13, .62), BALL]
front = lay(front, cut(shape(S, S, lambda d: ribbon(d, P, -1.17, 1.17, .125, S))), INK)
for a, b, c in ((-1, 1, SEAL), (-.62, .52, OCHRE), (-.22, .12, PAPER)): front = lay(front, cut(shape(S, S, lambda d: ribbon(d, P, a, b, .125, S)), 1.6), c, grain)


def ball(im, cx, cy, r):
    b = picture(NBALL); box = b.getbbox(); b = b.crop(box).resize((int(r * 2.08), int(r * 2.08)), Image.LANCZOS)
    im = im.copy(); im.alpha_composite(Image.merge("RGBA", [Image.new("L", b.size, INK[i]) for i in range(3)] + [Image.new("L", b.size, 0)]), (0, 0))
    ring = shape(im.width, im.height, lambda d: d.ellipse([cx - r * 1.085, cy - r * 1.085, cx + r * 1.085, cy + r * 1.085], fill=255))
    im = lay(im, cut(ring, 1.6), INK); im.alpha_composite(b, (int(cx - b.width / 2), int(cy - b.height / 2))); return im


NBALL = 12 + 9
front = ball(front, BALL[0] * S, BALL[1] * S, R * S)
for name, px in (("mdpi", 108), ("hdpi", 162), ("xhdpi", 216), ("xxhdpi", 324), ("xxxhdpi", 432)):
    d = os.path.join(RES, "mipmap-" + name); os.makedirs(d, exist_ok=True)
    back.convert("RGB").resize((px, px), Image.LANCZOS).save(os.path.join(d, "icon_back.png")); front.resize((px, px), Image.LANCZOS).save(os.path.join(d, "icon_front.png"))


def title():
    """The name in carved letters on their own paper, with a red seal."""
    k = 2; W, H = 960 * k, 400 * k
    f = TTFont(os.path.join(FONTS, "kaisei-tokumin-latin-800-normal.woff")); f.flavor = None
    path = os.path.join(tempfile.mkdtemp(), "f.ttf"); f.save(path); font = ImageFont.truetype(path, 218 * k)
    word = shape(W, H, lambda d: d.text((44 * k, 236 * k), "Far Post", font=font, fill=255, anchor="ls", stroke_width=2 * k, stroke_fill=255))
    P = [(36 * k, 292 * k), (330 * k, 366 * k), (600 * k, 372 * k), (856 * k, 312 * k)]
    sw = lambda a, b: shape(W, H, lambda d: ribbon(d, P, a, b, 34 * k))
    x, y, r = 856 * k, 312 * k, 60 * k
    disc = shape(W, H, lambda d: d.ellipse([x - r, y - r, x + r, y + r], fill=255))
    all_ = Image.fromarray(np.maximum.reduce([np.asarray(m) for m in (word, sw(-1, 1), disc)]))
    im = Image.new("RGBA", (W, H)); g = noise(W, H, 700, 10)
    im = lay(im, np.asarray(grow(all_, 24 * k), float) / 255 * .0, INK)
    im = lay(im, cut(grow(all_, 17 * k), 3), INK); im = lay(im, cut(grow(all_, 12.5 * k), 3), PAPER, g)
    for a, b, c in ((-1, 1, SEAL), (-.58, .50, OCHRE), (-.18, .12, PAPER)): im = lay(im, cut(sw(a, b), 1.6), c, g)
    im = lay(im, cut(word, 1.2, 40), mix(INK, SEA, np.clip((np.mgrid[0:H, 0:W][0] / k - 90) / 200, 0, 1) * .75), g)
    im = ball(im, x, y, r * .98)
    return im.resize((960, 400), Image.LANCZOS)


C = 112
SCENES = [(.47, .60, .33), (.50, .37, .20), (.50, .38, .20), (.46, .74, .23)]                                 # middle and half width of the part to show
sheet = Image.new("RGBA", (1008, 400 + 8 * C + 224)); logo = title(); sheet.paste(logo, (0, 0))
count = len(glob.glob(PICS + "/pic*k.png")); gear = count - 32
for n in range(count):
    p = picture(n)
    if n < gear:                                            # clothes and balls fill their square; heads keep their framing
        b = p.getbbox(); p = p.crop(b); e = int(max(p.size) * 1.08); q = Image.new("RGBA", (e, e)); q.paste(p, ((e - p.width) // 2, (e - p.height) // 2)); p = q
    sheet.paste(p.resize((C, C), Image.LANCZOS), (n % 9 * C, 400 + n // 9 * C))
for i in range(4):                                          # what each mode looks like, from test Tour, part "scenes"
    p = Image.open(PICS + f"/scene{i}.png").convert("RGBA"); w, h = p.size; x, y, r = SCENES[i]
    sheet.paste(p.crop((int((x - r) * w), int((y - r) * h), int((x + r) * w), int((y + r) * h))).resize((224, 224), Image.LANCZOS), (i * 252, 400 + 8 * C))
open(os.path.join(ASSETS, "pictures.dat"), "wb").write(zlib.compress(np.asarray(sheet).tobytes(), 9))
print(count, "pictures,", sheet.size, os.path.getsize(os.path.join(ASSETS, "pictures.dat")) // 1024, "KB")

if PREVIEW:
    full = back.copy(); full.alpha_composite(front)
    out = Image.new("RGB", (1500, 1040), (120, 176, 214)); out.paste((60, 130, 80), (0, 620, 1500, 1040)); out.paste(logo, (20, 630), logo)
    for i, (r, size) in enumerate(((.5, 512), (.24, 512), (.5, 96), (.24, 96), (.5, 48))):
        c = full.crop((S // 6, S // 6, S * 5 // 6, S * 5 // 6)).resize((size * 2, size * 2), Image.LANCZOS)
        m = Image.new("L", (size * 2, size * 2), 0); ImageDraw.Draw(m).rounded_rectangle([0, 0, size * 2 - 1, size * 2 - 1], radius=int(r * size * 2), fill=255)
        out.paste(c.resize((size, size), Image.LANCZOS), [(30, 50), (580, 50), (1130, 60), (1250, 60), (1130, 200)][i], m.resize((size, size), Image.LANCZOS))
    out.save(PREVIEW)
