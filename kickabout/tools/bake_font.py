#!/usr/bin/env python3
"""Bakes the two lettering faces and the hand-drawn icons into one signed-distance-field atlas.

Usage: bake_font.py <dir of @fontsource .woff files> <assets dir> [preview.png]
Barlow Semi Condensed 600 sets the small text, League Gothic the headlines (both SIL OFL, from npm @fontsource).
"""
import math, sys, zlib, os, tempfile
from fontTools.ttLib import TTFont
from PIL import Image, ImageDraw, ImageFont
import numpy as np
from scipy.ndimage import distance_transform_edt as edt

SRC, OUT = sys.argv[1], sys.argv[2]
SIZE, UP, PAD, W, H = 44, 8, 6, 2048, 1024
ICON = 72

tmp = tempfile.mkdtemp()


def face(name, weight):
    fonts = []
    for n in ("latin", "latin-ext"):
        f = TTFont(os.path.join(SRC, f"{name}-{n}-{weight}-normal.woff"))
        cmap = set(f.getBestCmap())
        f.flavor = None
        p = os.path.join(tmp, name + n + ".ttf")
        f.save(p)
        fonts.append((cmap, ImageFont.truetype(p, SIZE * UP)))
    return fonts


chars = [chr(c) for c in list(range(32, 127)) + list(range(0xA1, 0x180)) + [0x2013, 0x2014, 0x2018, 0x2019, 0x201C, 0x201D, 0x2022, 0x2026]]


def sdf(mask, spread):
    m = mask > 127
    d = edt(m) - edt(~m)
    h, w = m.shape
    d = d[: h // UP * UP, : w // UP * UP].reshape(h // UP, UP, w // UP, UP).mean((1, 3)) / UP
    return np.clip(128 + d / spread * 127, 0, 255).astype(np.uint8)


atlas = np.zeros((H, W), np.uint8)
x = y = row = 0


def put(img):
    global x, y, row
    h, w = img.shape
    if x + w > W:
        x, y, row = 0, y + row + 1, 0
    assert y + h <= H, "atlas full"
    atlas[y:y + h, x:x + w] = img
    r = (x, y, w, h)
    x += w + 1
    row = max(row, h)
    return r


lines = [f"size {SIZE} pad {PAD}"]
for key, fonts in (("g", face("barlow-semi-condensed", 600)), ("d", face("league-gothic", 400))):
    for c in chars:
        for cmap, font in fonts:
            if ord(c) in cmap:
                break
        else:
            continue
        adv = font.getlength(c) / UP
        l, t, r, b = font.getbbox(c, anchor="ls")
        if r <= l or b <= t:
            lines.append(f"{key} {ord(c)} 0 0 0 0 0 0 {adv:.2f}")
            continue
        gx0, gy0 = math.floor(l / UP) - PAD, math.floor(t / UP) - PAD
        gx1, gy1 = math.ceil(r / UP) + PAD, math.ceil(b / UP) + PAD
        im = Image.new("L", ((gx1 - gx0) * UP, (gy1 - gy0) * UP), 0)
        ImageDraw.Draw(im).text((-gx0 * UP, -gy0 * UP), c, font=font, fill=255, anchor="ls")
        q = put(sdf(np.asarray(im), PAD))
        lines.append("%s %d %d %d %d %d %d %d %.2f" % (key, ord(c), *q, gx0, gy0, adv))

S = ICON * UP


def P(*pts):
    return [(S * a / 100, S * b / 100) for a, b in pts]


def line(d, pts, w, fill=255):
    q = P(*pts)
    w = w * S / 100
    d.line(q, fill=fill, width=int(w), joint="curve")
    for a, b in q:
        d.ellipse((a - w / 2, b - w / 2, a + w / 2, b + w / 2), fill=fill)


def circ(d, cx, cy, r, fill=255):
    d.ellipse([S * v / 100 for v in (cx - r, cy - r, cx + r, cy + r)], fill=fill)


def rr(d, a, b, c, e, r, fill=255):
    d.rounded_rectangle([S * v / 100 for v in (a, b, c, e)], S * r / 100, fill=fill)


def ball(d, cx, cy, r):
    circ(d, cx, cy, r)
    circ(d, cx, cy, r * 0.86, 0)
    pent = [(cx + r * .36 * math.sin(i * 2 * math.pi / 5), cy - r * .36 * math.cos(i * 2 * math.pi / 5)) for i in range(5)]
    d.polygon(P(*pent), fill=255)
    for i in range(5):
        s, c = math.sin(i * 2 * math.pi / 5), math.cos(i * 2 * math.pi / 5)
        line(d, [(cx + r * .36 * s, cy - r * .36 * c), (cx + r * .9 * s, cy - r * .9 * c)], r * .13)


def arc(d, cx, cy, r, a0, a1, w):
    n = 24
    line(d, [(cx + r * math.cos(math.radians(a0 + (a1 - a0) * i / n)), cy + r * math.sin(math.radians(a0 + (a1 - a0) * i / n))) for i in range(n + 1)], w)


def pass_(d):
    circ(d, 20, 74, 11); line(d, [(36, 62), (72, 30)], 9); line(d, [(48, 26), (77, 25), (75, 54)], 9)


def shoot(d):
    ball(d, 64, 46, 27)
    for i, (a, b, n) in enumerate(((10, 66, 24), (6, 80, 34), (24, 92, 26))):
        line(d, [(a, b), (a + n, b - n * .45)], 6)


def sprint(d):
    for o in (0, 24, 48):
        line(d, [(18 + o, 24), (36 + o, 50), (18 + o, 76)], 11)


def slide(d):
    d.polygon(P((12, 20), (36, 14), (46, 48), (70, 60), (88, 64), (90, 78), (24, 78)), fill=255)
    for a in (32, 48, 64, 80):
        rr(d, a - 4, 76, a + 4, 88, 2)
    line(d, [(47, 40), (56, 36)], 4)


def switch(d):
    arc(d, 50, 50, 31, 200, 335, 9); arc(d, 50, 50, 31, 20, 155, 9)
    d.polygon(P((66, 40), (92, 44), (84, 18)), fill=255); d.polygon(P((34, 60), (8, 56), (16, 82)), fill=255)


def pause(d):
    rr(d, 26, 20, 43, 80, 6); rr(d, 57, 20, 74, 80, 6)


def play(d):
    d.polygon(P((30, 18), (82, 50), (30, 82)), fill=255); line(d, [(30, 18), (80, 50), (30, 82), (30, 18)], 6)


def back(d):
    line(d, [(60, 20), (30, 50), (60, 80)], 12)


def fwd(d):
    line(d, [(40, 20), (70, 50), (40, 80)], 12)


def gear(d):
    for i in range(8):
        a = i * math.pi / 4
        line(d, [(50, 50), (50 + 36 * math.cos(a), 50 + 36 * math.sin(a))], 14)
    circ(d, 50, 50, 30); circ(d, 50, 50, 13, 0)


def trophy(d):
    arc(d, 27, 34, 13, 60, 300, 6); arc(d, 73, 34, 13, 240, 480, 6)
    d.polygon(P((26, 14), (74, 14), (72, 42), (58, 60), (42, 60), (28, 42)), fill=255)
    rr(d, 45, 56, 55, 76, 1); rr(d, 30, 74, 70, 86, 4)


def table(d):
    for i in range(4):
        rr(d, 14, 17 + i * 18, 26, 28 + i * 18, 3); rr(d, 34, 17 + i * 18, 86, 28 + i * 18, 3)


def shirt(d):
    d.polygon(P((34, 14), (66, 14), (94, 32), (82, 52), (72, 46), (72, 88), (28, 88), (28, 46), (18, 52), (6, 32)), fill=255)
    circ(d, 50, 12, 11, 0)


def glove(d):
    rr(d, 28, 46, 74, 88, 10)
    for i, h in enumerate((20, 12, 14, 24)):
        rr(d, 28 + i * 12, h, 38 + i * 12, 60, 5)
    line(d, [(80, 44), (72, 64)], 11)
    rr(d, 28, 76, 74, 80, 0, 0)


def check(d):
    line(d, [(20, 54), (42, 74), (80, 28)], 13)


def cross(d):
    line(d, [(26, 26), (74, 74)], 12); line(d, [(74, 26), (26, 74)], 12)


def plus(d):
    line(d, [(50, 22), (50, 78)], 13); line(d, [(22, 50), (78, 50)], 13)


def minus(d):
    line(d, [(22, 50), (78, 50)], 13)


def cone(d):
    d.polygon(P((44, 14), (56, 14), (76, 76), (24, 76)), fill=255); rr(d, 12, 74, 88, 86, 5)
    d.polygon(P((37, 36), (63, 36), (67, 48), (33, 48)), fill=0)


def globe(d):
    circ(d, 50, 50, 38); circ(d, 50, 50, 31, 0)
    line(d, [(14, 50), (86, 50)], 6); line(d, [(50, 14), (50, 86)], 6)
    e = [S * v / 100 for v in (31, 14, 69, 86)]
    d.ellipse(e, outline=255, width=int(S * .06))


def dice(d):
    rr(d, 16, 16, 84, 84, 14)
    for a, b in ((34, 34), (66, 34), (50, 50), (34, 66), (66, 66)):
        circ(d, a, b, 7, 0)


def tri(d):
    d.polygon(P((14, 22), (86, 22), (50, 82)), fill=255)


def eye(d):
    d.polygon(P(*[(50 + 42 * math.cos(t), 50 + 27 * math.sin(t)) for t in np.linspace(0, 2 * math.pi, 40)]), fill=255)
    circ(d, 50, 50, 17, 0); circ(d, 50, 50, 9)


def boot(d):
    # A low football boot seen from the side, toe to the right.
    t = np.linspace(0, 1, 24)
    def curve(a, b, c): return [((1 - k) ** 2 * a[0] + 2 * k * (1 - k) * b[0] + k * k * c[0], (1 - k) ** 2 * a[1] + 2 * k * (1 - k) * b[1] + k * k * c[1]) for k in t]
    d.polygon(P(*(curve((10, 30), (4, 50), (9, 72)) + curve((9, 72), (50, 66), (92, 72)) + curve((96, 70), (97, 56), (78, 51)) + curve((78, 51), (58, 47), (46, 30)) + curve((46, 30), (28, 42), (10, 30)))), fill=255)
    for a, b in ((13, 10), (27, 8), (60, 8), (74, 8), (86, 6)):
        d.polygon(P((a, 73), (a + b, 73), (a + b - 2, 84), (a + 2, 84)), fill=255)
    line(d, [(47, 47), (58, 38)], 5, 0); line(d, [(56, 53), (67, 44)], 5, 0)
    line(d, [(30, 66), (40, 48)], 5, 0)


def lock(d):
    arc(d, 50, 40, 19, 180, 360, 9); line(d, [(31, 40), (31, 52)], 9); line(d, [(69, 40), (69, 52)], 9)
    rr(d, 22, 46, 78, 86, 9); circ(d, 50, 62, 6, 0); line(d, [(50, 64), (50, 73)], 5, 0)


def party(d):
    circ(d, 50, 27, 13); line(d, [(50, 46), (50, 62)], 17)
    line(d, [(44, 46), (18, 22)], 9); line(d, [(56, 46), (82, 22)], 9)
    line(d, [(47, 64), (34, 88)], 10); line(d, [(53, 64), (66, 88)], 10)


def road(d):
    line(d, [(18, 84), (44, 84), (62, 72), (56, 58), (36, 52), (34, 38), (52, 30)], 9)
    line(d, [(66, 10), (66, 46)], 6); d.polygon(P((66, 10), (92, 20), (66, 30)), fill=255)


def comet(d):
    circ(d, 72, 30, 19)
    d.polygon(P((56, 18), (84, 46), (10, 90)), fill=255)


def left(d):
    d.polygon(P((74, 18), (74, 82), (22, 50)), fill=255)


def right(d):
    d.polygon(P((26, 18), (26, 82), (78, 50)), fill=255)


icons = [("left", left), ("right", right), ("boot", boot), ("lock", lock), ("party", party), ("road", road), ("comet", comet), ("pass", pass_), ("shoot", shoot), ("sprint", sprint), ("slide", slide), ("switch", switch), ("pause", pause), ("play", play),
         ("back", back), ("fwd", fwd), ("gear", gear), ("trophy", trophy), ("table", table), ("shirt", shirt), ("glove", glove),
         ("check", check), ("cross", cross), ("plus", plus), ("minus", minus), ("cone", cone), ("globe", globe), ("dice", dice),
         ("tri", tri), ("eye", eye), ("ball", lambda d: ball(d, 50, 50, 40))]
for n, f in icons:
    im = Image.new("L", (S, S), 0)
    f(ImageDraw.Draw(im))
    q = put(sdf(np.asarray(im), PAD))
    lines.append("i %s %d %d %d %d" % (n, *q))

h = 1
while h < y + row:
    h *= 2
atlas = atlas[:h]
open(os.path.join(OUT, "font.dat"), "wb").write(zlib.compress(atlas.tobytes(), 9))
open(os.path.join(OUT, "font.txt"), "w", encoding="utf-8").write(f"tex {W} {h}\n" + "\n".join(lines) + "\n")
if len(sys.argv) > 3:
    Image.fromarray(atlas).save(sys.argv[3])
print("used", y + row, "of", h)
