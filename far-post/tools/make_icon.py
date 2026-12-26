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


rng = np.random.default_rng(11)
PAPER, INK = np.array((251, 246, 236), np.float32), np.array((42, 36, 51), np.float32)
PINK, ORANGE, YELLOW, TEAL, BLUE, VIOLET = ((232, 30, 127), (255, 122, 30), (255, 196, 28), (20, 172, 190), (43, 98, 236), (122, 63, 214))


def clumps(h, w, first, octaves=5, fade=.55):
    """Smooth noise, 0 to 1, from lumps this many pixels across down to small ones."""
    out, amp, total = np.zeros((h, w), np.float32), 1., 0.
    for o in range(octaves):
        c = max(2, first / 2 ** o); g = rng.random((int(h / c) + 3, int(w / c) + 3), np.float32)
        big = Image.fromarray(g).resize((int(g.shape[1] * c), int(g.shape[0] * c)), Image.BICUBIC); dx, dy = rng.integers(0, max(1, int(c)), 2)
        out += amp * np.asarray(big)[dy:dy + h, dx:dx + w]; total += amp; amp *= fade
    return np.clip((out / total - .5) * 1.9 + .5, 0, 1)


def grains(h, w, size):
    g = rng.normal(0, 1, (int(h / size) + 2, int(w / size) + 2)).astype(np.float32)
    return np.asarray(Image.fromarray(g).resize((int(g.shape[1] * size), int(g.shape[0] * size)), Image.BICUBIC))[:h, :w]


def cloud(im, x, y, r, colour, size, stretch=(0, 0)):
    """Throws a cloud of pigment on the picture: billowing, lit from the upper right, gone to grains at the edge."""
    h, w = im.shape[:2]; yy, xx = np.mgrid[0:h, 0:w].astype(np.float32); ux, uy = (xx - x) / r, (yy - y) / r
    along = ux * stretch[0] + uy * stretch[1]; q = np.hypot(ux - along * stretch[0] * .45, uy - along * stretch[1] * .45)
    n = clumps(h, w, r * .75); g = grains(h, w, size); d = (1 - q) * 1.5 + (n - .5) * 2.0 + g * .17
    a = np.clip(d * 2.6, 0, 1); a = (a * a * (3 - 2 * a))[..., None]
    b = clumps(h, w, r * .62, 3, .42) + .25 * n; e = max(1, int(r * .10)); lit = np.clip((b - np.roll(b, (-e, e), (0, 1))) * 1.5 + g * .09, -.62, .85)[..., None]
    c = np.array(colour, np.float32); col = np.where(lit > 0, c + (255 - c) * lit * .62, c * (1 + .42 * lit)) * (1 + .05 * g[..., None])
    im[:] = im * (1 - a) + np.clip(col, 0, 255) * a


def specks(im, x, y, r0, r1, colours, n, size):
    """Loose grains flying outwards."""
    p = Image.fromarray(np.clip(im, 0, 255).astype(np.uint8)); d = ImageDraw.Draw(p)
    for k in range(n):
        t = rng.random() * 6.283; r = r0 + (r1 - r0) * rng.random() ** 1.6; s = size * (.5 + 1.8 * rng.random() ** 3); cx, cy = x + np.cos(t) * r, y + np.sin(t) * r; e = 1 + rng.random() * 1.4
        d.ellipse([cx - s * e, cy - s, cx + s * e, cy + s], fill=colours[rng.integers(len(colours))])
    im[:] = np.asarray(p, np.float32)


# The icon: a ball in the far top corner, and all the colour it knocked loose. The ball is its own layer, so launchers can float it.
ball = picture("pic21"); S = 864
im = np.ones((S, S, 3), np.float32) * PAPER; im += (clumps(S, S, 300) - .6)[..., None] * np.array((-60, 10, 20), np.float32)
bx, by, R = S * .465, S * .535, S * .168
for (dx, dy, r, c) in ((.34, .34, .34, VIOLET), (-.34, .30, .34, BLUE), (-.02, .40, .30, VIOLET), (-.40, -.04, .30, TEAL), (.38, .06, .28, BLUE), (-.26, -.26, .26, VIOLET), (-.20, .20, .27, PINK), (.16, .25, .27, PINK), (.25, -.02, .24, PINK), (-.21, -.05, .22, ORANGE), (.02, -.17, .22, ORANGE), (.10, .10, .22, ORANGE), (.0, .02, .23, YELLOW)):
    l = np.hypot(dx, dy) + 1e-6; cloud(im, bx + dx * S * .82, by + dy * S * .82, r * S * .95, c, 2.4, (dx / l, dy / l))
specks(im, bx, by, S * .22, S * .62, [PINK, ORANGE, YELLOW, TEAL, BLUE, VIOLET], 700, 2.2)


def bar(x0, y0, x1, y1):
    """A post: bare floor with ink down both sides, dusted by the burst."""
    e = clumps(S, S, 24, 3) * 7 + grains(S, S, 2.2) * 1.3; yy, xx = np.mgrid[0:S, 0:S].astype(np.float32)
    d = np.minimum(np.minimum(xx - x0, x1 - xx), np.minimum(yy - y0, y1 - yy)) + e - 3
    k = np.clip(d + .5, 0, 1)[..., None]; inner = np.clip(d - 9, 0, 1)[..., None]
    im[:] = im * (1 - k) + (INK * (1 - inner) + (np.array((255, 253, 246), np.float32) * (1 + .02 * grains(S, S, 2.2)[..., None])) * inner) * k


bar(-60, S * .235, S * .775, S * .305); bar(S * .705, S * .235, S * .775, S + 60)
for (x, y, r, c) in ((.60, .32, .085, YELLOW), (.68, .43, .085, PINK), (.30, .30, .06, TEAL)): cloud(im, x * S, y * S, r * S, c, 2.4, (.7, -.7))
back = Image.fromarray(np.clip(im, 0, 255).astype(np.uint8))
b = ball.crop(ball.getchannel("A").point(lambda v: 255 * (v > 127)).getbbox()).resize((int(2 * R), int(2 * R)), Image.LANCZOS)
f = np.asarray(b, np.float32).copy(); n = f.shape[0]; gy, gx = np.mgrid[0:n, 0:n].astype(np.float32); q = np.hypot(gx - n / 2 + .5, gy - n / 2 + .5) / (n / 2); g = grains(n, n, 2.2)
rim = np.clip((q + g * .012 - .93) * 18, 0, 1)[..., None]; f[..., :3] = f[..., :3] * (1 - rim) + INK * rim; f[..., 3] = np.clip((1 - q) * n / 2 + g * .9 + .5, 0, 1) * 255
front = Image.new("RGBA", (S, S)); front.paste(Image.fromarray(f.clip(0, 255).astype(np.uint8), "RGBA"), (int(bx - R), int(by - R)))
for name, px in (("mdpi", 108), ("hdpi", 162), ("xhdpi", 216), ("xxhdpi", 324), ("xxxhdpi", 432)):
    d = os.path.join(RES, "mipmap-" + name); os.makedirs(d, exist_ok=True)
    back.resize((px, px), Image.LANCZOS).save(os.path.join(d, "icon_back.png")); front.resize((px, px), Image.LANCZOS).save(os.path.join(d, "icon_front.png"))


def title():
    """The name in letters of pressed pigment, one colour running into the next, blowing away on the side they came from; the dot of the i has just burst."""
    k = 2; W, H = 960 * k, 400 * k
    f = TTFont(os.path.join(FONTS, "jost-latin-600-normal.woff")); f.flavor = None
    path = os.path.join(tempfile.mkdtemp(), "f.ttf"); f.save(path)
    word = Image.new("L", (W, H)); d = ImageDraw.Draw(word); right = 0
    for text, size, base, gap in (("Freekick", 222, 222, 3), ("in Style", 112, 344, 4)):
        font = ImageFont.truetype(path, size * k); gap *= k; first = right == 0; room = 6 * k if first else 0       # room for the burst beside the k
        total = sum(font.getlength(c) + gap for c in text) - gap + 2 * room; x, y = (W - total) / 2 if first else right - total, base * k
        for c in text:
            dot = first and c == "i"; x += room * dot
            d.text((x, y), c, font=font, fill=255, anchor="ls", stroke_width=2 * k if first else k); w = font.getlength(c)
            if dot:
                low = -font.getbbox("x", anchor="ls")[1]; d.rectangle([x - gap / 2, 0, x + w + gap / 2, y - low - 3 * k], fill=0); at = (x + w / 2, y - low - 40 * k); x += room
            x += w + gap
        right = x - gap
    m = np.asarray(word.filter(ImageFilter.GaussianBlur(1.6 * k)), np.float32) / 255; yy, xx = np.mgrid[0:H, 0:W].astype(np.float32)
    g, n = grains(H, W, 1.5 * k), clumps(H, W, 60 * k)
    solid = np.clip((m - .5) * 5 + g * .35 + (n - .5) * .9 + .55, 0, 1)
    stops = [(0, BLUE), (.22, VIOLET), (.45, PINK), (.68, (240, 60, 50)), (1, (255, 110, 20))]; t = np.clip(xx / W + (n - .5) * .16, 0, 1)
    face = np.stack([np.interp(t, [s[0] for s in stops], [s[1][i] for s in stops]) for i in range(3)], -1).astype(np.float32)
    lower = (yy > 247 * k)[..., None]; face = np.where(lower, INK, face)
    lit = np.clip((n - .5) * .5 + g * .10, -.5, .5)[..., None]; face = np.where(lit > 0, face + (255 - face) * lit * .6, face * (1 + lit * .5))
    # What the wind has already taken: grains to the left of every edge, thinner the further they are.
    rgb, a = np.zeros((H, W, 3), np.float32) + PAPER, np.zeros((H, W), np.float32)
    haze = np.asarray(word.filter(ImageFilter.GaussianBlur(13 * k)), np.float32) / 255; a = np.clip(haze * 3.4 + g * .12 * (haze > .04), 0, .94) * np.clip(haze * 14, 0, 1)
    for s in range(1, 9):
        o = int(s * 2.6 * k); e = np.roll(m, (o // 5, -o), (0, 1)) * (rng.random((H, W)) < .085 * (1 - s / 9)); e = np.asarray(Image.fromarray((e * 255).astype(np.uint8)).filter(ImageFilter.MaxFilter(3)), np.float32) / 255
        rgb = rgb * (1 - e[..., None]) + face * e[..., None]; a = np.maximum(a, e)
    rgb = rgb * (1 - solid[..., None]) + face * solid[..., None]; a = np.maximum(a, solid)
    # The burst over the i.
    for (dx, dy, r, c) in ((-8, 4, 30, PINK), (12, 6, 28, ORANGE), (0, -2, 30, YELLOW)):
        before = rgb.copy(); cloud(rgb, at[0] + dx * k, at[1] + dy * k, r * k, c, 1.5 * k); a = np.maximum(a, np.clip(np.abs(rgb - before).max(-1) / 60, 0, 1))
    p = Image.fromarray(rgb.clip(0, 255).astype(np.uint8)); q = Image.fromarray((a * 255).astype(np.uint8)); dp, dq = ImageDraw.Draw(p), ImageDraw.Draw(q)
    for i in range(150):
        t = rng.random() * 6.283; r = (26 + 40 * rng.random() ** 1.5) * k; s = (.8 + 2.2 * rng.random() ** 3) * k; x, y = at[0] + np.cos(t) * r, at[1] + np.sin(t) * r; box = [x - s, y - s, x + s, y + s]
        dp.ellipse(box, fill=[PINK, ORANGE, YELLOW][rng.integers(3)]); dq.ellipse(box, fill=255)
    im = p.convert("RGBA"); im.putalpha(q)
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
    p = p.crop((int((x - r) * w), int((y - r) * h), int((x + r) * w), int((y + r) * h))).resize((224, 224), Image.LANCZOS)
    yy, xx = np.mgrid[-1:1:224j, -1:1:224j]; q = (np.abs(xx) ** 3 + np.abs(yy) ** 3) ** (1 / 3)              # a handful, not a photograph: it thins out to nothing
    p.putalpha(Image.fromarray((np.clip((.88 - q) * 9 + grains(224, 224, 2) * .8 + (clumps(224, 224, 60) - .5) * 3, 0, 1) * 255).astype(np.uint8))); sheet.paste(p, (i * 252, 400 + 8 * C))
open(os.path.join(ASSETS, "pictures.dat"), "wb").write(zlib.compress(np.asarray(sheet).tobytes(), 9))
print(count, "pictures,", sheet.size, os.path.getsize(os.path.join(ASSETS, "pictures.dat")) // 1024, "KB")

if PREVIEW:
    full = back.convert("RGBA"); full.alpha_composite(front)
    out = Image.new("RGB", (1500, 1040), (120, 190, 214)); out.paste((37, 43, 92), (750, 620, 1500, 1040)); l2 = logo.resize((720, 300)); out.paste(l2, (15, 680), l2); out.paste(l2, (765, 680), l2)
    for i, (r, size) in enumerate(((.5, 512), (.24, 512), (.5, 96), (.24, 96), (.5, 48))):
        c = full.crop((S // 6, S // 6, S * 5 // 6, S * 5 // 6)).resize((size * 2, size * 2), Image.LANCZOS)
        m = Image.new("L", (size * 2, size * 2), 0); ImageDraw.Draw(m).rounded_rectangle([0, 0, size * 2 - 1, size * 2 - 1], radius=int(r * size * 2), fill=255)
        out.paste(c.resize((size, size), Image.LANCZOS), [(30, 50), (580, 50), (1130, 60), (1250, 60), (1130, 200)][i], m.resize((size, size), Image.LANCZOS))
    out.save(PREVIEW)
