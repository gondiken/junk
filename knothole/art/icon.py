"""The app's icon, pieced from the same woods: icon.py android/res [preview.png] (run from the game's folder)"""
import os, sys
import numpy as np
from PIL import Image, ImageFilter
from inlay import *

N = 1080


def back(p):
    # A sun of honey and cream wood over two hills.
    for i in range(18):
        a, b = np.radians(i * 20 + 4), np.radians(i * 20 + 24.6)
        p.piece([(-.0, .12), (4 * np.cos(a), .12 + 4 * np.sin(a)), (4 * np.cos(b), .12 + 4 * np.sin(b))], (.98, .84, .54) if i % 2 else (.95, .70, .36), 1, np.degrees((a + b) / 2), seam=.8)
    p.piece(smooth([(-1.3, 1.3), (-1.3, .02), (-.8, -.12), (-.3, .02), (.3, .22), (1.3, .1), (1.3, 1.3)]), TEAL, 0, 8, 270, .25)
    p.piece(smooth([(-1.3, 1.4), (-1.3, .34), (-.7, .20), (0, .16), (.7, .10), (1.3, -.06), (1.3, 1.4)]), (.44, .66, .46), 2, 5, 270, .25)


def front(p):
    x, y = -.06, .34
    # The knothole: burl, brass, end grain, dark.
    p.piece(ellipse(x, y, .56, .27), BRASS, 7, 0)
    p.piece(ellipse(x, y, .525, .245), (.72, .46, .26), 4, 0, 270, .16)
    p.piece(ellipse(x, y + .005, .44, .195), (.50, .30, .17), 0, 4, 270, .12)
    p.piece(ellipse(x, y + .012, .375, .158), (.10, .07, .06), 0, 0)
    # Flag.
    p.piece([(x - .026, y + .02), (x - .026, -.62), (x + .026, -.62), (x + .026, y + .02)], HOLLY, 1, 90, 0, .04)
    p.piece(ellipse(x, -.64, .05, .05), BRASS, 7, 0)
    top, bot = (-.585, .0), (-.10, .0)
    k = 5
    xs = np.linspace(x + .026, x + .60, k + 1)
    up = -.59 + np.array([0, .035, .06, .10, .16, .21])
    dn = -.10 + np.array([0, -.01, -.035, -.08, -.15, -.21])
    for i in range(k):
        p.piece([(xs[i], up[i]), (xs[i + 1], up[i + 1]), (xs[i + 1], dn[i + 1]), (xs[i], dn[i])], (.93, .36, .20) if i % 2 == 0 else (.80, .26, .15), 1, 8, seam=.8)


def ball(n, r=.215):
    """A turned ball: rings of holly and one of coral, lit from the upper left."""
    s = Panel(n)
    m = int(n * 1)
    y, x = np.mgrid[0:m, 0:m].astype(np.float32) / m * 2 - 1
    rr = np.sqrt(x * x + y * y) / .98
    z = np.sqrt(np.clip(1 - rr * rr, 0, 1))
    t = np.radians(24)
    v = (x * -np.sin(t) + y * np.cos(t)) * .94 + z * .34
    u = (x * np.cos(t) + y * np.sin(t))
    ang = np.arctan2(u, z)
    band = np.floor((v + 1.4) / .30).astype(int)
    seg = np.floor((ang + band * .35) / .62).astype(int)
    tone = wood(1)[(v * 300 + band * 90).astype(int) % 1024, (ang * 260 + seg * 170).astype(int) % 1024]
    col = np.where((band == 5)[..., None], (.92, .36, .20), np.where((band % 2 == 0)[..., None], (.99, .95, .85), (.95, .87, .70))) ** 2
    o = col * (.62 + .5 * tone[..., :1])
    fb, fs = np.abs((v + 1.4) / .30 % 1 - .5), np.abs((ang + band * .35) / .62 % 1 - .5)
    o = o * (1 - .5 * np.clip((fb - .465) / .03, 0, 1))[..., None] * (1 - .3 * np.clip((fs - .47) / .03, 0, 1))[..., None]
    l = np.clip(x * -.45 + y * -.62 + z * .64, 0, 1)
    o = np.sqrt(np.clip(o * (.34 + .86 * l)[..., None] + (np.clip(l, 0, 1) ** 40 * .35)[..., None], 0, 1))
    a = np.clip((1 - rr) * m / 3, 0, 1)
    return Image.fromarray((np.dstack([o, a]) * 255).astype(np.uint8), "RGBA")


b = Panel(N)
back(b)
f = Panel(N)
front(f)
base = Image.fromarray((np.clip(b.img, 0, 1) * 255).astype(np.uint8)).convert("RGBA")
top = Image.fromarray((np.dstack([np.clip(f.img, 0, 1), f.a]) * 255).astype(np.uint8), "RGBA")
d = int(N * .178)
bl = ball(720).resize((d * 2, d * 2), Image.LANCZOS)
pos = (int(N * (.36 + 1) / 2) - d, int(N * (.30 + 1) / 2) - d)
shade = Image.new("L", (N, N))
from PIL import ImageDraw
ImageDraw.Draw(shade).ellipse([pos[0] + d * .1, pos[1] + d * 1.55, pos[0] + d * 2.1, pos[1] + d * 2.12], fill=150)
dark = Image.new("RGBA", (N, N), (30, 18, 10, 0))
dark.putalpha(shade.filter(ImageFilter.GaussianBlur(N * .012)))
fronted = Image.alpha_composite(dark, Image.new("RGBA", (N, N)))
soft = Image.new("RGBA", (N, N), (30, 18, 10, 0))
soft.putalpha(top.getchannel("A").filter(ImageFilter.GaussianBlur(N * .012)).point(lambda v: v * .45))
front_all = Image.new("RGBA", (N, N))
front_all.alpha_composite(soft, (0, int(N * .012)))
front_all.alpha_composite(top)
front_all.alpha_composite(dark)
front_all.alpha_composite(bl, pos)

whole = base.copy()
whole.alpha_composite(front_all)
out = sys.argv[1]
for name, px in (("mdpi", 48), ("hdpi", 72), ("xhdpi", 96), ("xxhdpi", 144), ("xxxhdpi", 192)):
    os.makedirs(f"{out}/mipmap-{name}", exist_ok=True)
    m = Image.new("L", (px * 4, px * 4))
    ImageDraw.Draw(m).rounded_rectangle([px * .12, px * .12, px * 3.88, px * 3.88], px * .85, fill=255)
    i = whole.resize((px, px), Image.LANCZOS)
    i.putalpha(m.resize((px, px), Image.LANCZOS))
    i.save(f"{out}/mipmap-{name}/icon.png")
    # Launchers crop the outer sixth or so of these two and may move them against each other.
    a = px * 108 // 48
    base.convert("RGB").resize((a, a), Image.LANCZOS).save(f"{out}/mipmap-{name}/icon_back.png")
    s = int(a * .72)
    g = Image.new("RGBA", (a, a))
    g.alpha_composite(front_all.resize((s, s), Image.LANCZOS), ((a - s) // 2, (a - s) // 2 + int(a * .005)))
    g.save(f"{out}/mipmap-{name}/icon_front.png")
if len(sys.argv) > 2:
    a = 432
    k = Image.open(f"{out}/mipmap-xxxhdpi/icon_back.png").convert("RGBA")
    k.alpha_composite(Image.open(f"{out}/mipmap-xxxhdpi/icon_front.png"))
    k = k.crop((72, 72, 360, 360))
    r = Image.new("L", (1152, 1152))
    ImageDraw.Draw(r).ellipse([4, 4, 1148, 1148], fill=255)
    sheet = Image.new("RGB", (1500, 620), (40, 44, 50))
    big = whole.resize((560, 560), Image.LANCZOS)
    rm = Image.new("L", (560, 560))
    ImageDraw.Draw(rm).rounded_rectangle([0, 0, 559, 559], 120, fill=255)
    sheet.paste(big, (30, 30), rm)
    c = k.resize((400, 400), Image.LANCZOS)
    sheet.paste(c, (640, 60), r.resize((400, 400)))
    for j, q in enumerate((144, 96, 64, 48)):
        sheet.paste(k.resize((q, q), Image.LANCZOS), (1090 + [0, 170, 0, 100][j], 60 + [0, 0, 180, 180][j]), r.resize((q, q)))
    sheet.save(sys.argv[2])
