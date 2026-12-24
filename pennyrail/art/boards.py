"""The eight printed baseboards, one landscape per set."""
import sys, os
import numpy as np, skia
from PIL import Image
from litho import *

W, H = 1024, 1792
OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'assets')


def scatter(rng, n, gap, margin=20, w=W, h=H, avoid=None):
    """Places at least gap apart, top to bottom so that nearer things overlap farther ones."""
    p = []
    for _ in range(n * 40):
        q = (rng.uniform(margin, w - margin), rng.uniform(margin, h - margin))
        if avoid is not None and avoid(*q):
            continue
        if all((q[0] - a) ** 2 + (q[1] - b) ** 2 > gap * gap for a, b in p):
            p.append(q)
        if len(p) >= n:
            break
    return sorted(p, key=lambda q: q[1])


def blob(rng, x, y, rx, ry, n=9, wob=.18):
    t = np.linspace(0, 2 * np.pi, n, endpoint=False) + rng.uniform(0, 1)
    k = 1 + rng.uniform(-wob, wob, n)
    return path(np.stack([x + np.cos(t) * rx * k, y + np.sin(t) * ry * k], 1), True, True)


def oval(x, y, rx, ry=None):
    p = skia.Path()
    p.addOval(skia.Rect.MakeLTRB(x - rx, y - (ry or rx), x + rx, y + (ry or rx)))
    return p


def box(x, y, w, h, r=0):
    p = skia.Path()
    p.addRoundRect(skia.Rect.MakeXYWH(x, y, w, h), r, r)
    return p


def fields(s, colours, size, line, rows=True, bend=60):
    """A patchwork of ploughed fields: a bent grid whose lines are hedges."""
    r = s.rng
    nx, ny = int(W / size) + 3, int(H / size) + 3
    g = np.zeros((ny, nx, 2))
    for j in range(ny):
        for i in range(nx):
            g[j, i] = ((i - 1 + .5 * (j % 2)) * size + r.uniform(-.27, .27) * size, (j - 1) * size + r.uniform(-.27, .27) * size + np.sin(i * .9) * bend)
    last = -1
    for j in range(ny - 1):
        for i in range(nx - 1):
            q = [g[j, i], g[j, i + 1], g[j + 1, i + 1], g[j + 1, i]]
            p = path(q)
            k = r.integers(len(colours))
            if k == last:
                k = (k + 1) % len(colours)
            last = k
            s.col.drawPath(p, paint(colours[k]))
            s.lift.drawPath(p, paint('#%02x%02x%02x' % ((int(118 + r.integers(0, 22)),) * 3), blur=4))
            if rows and r.uniform() < .75:
                s.key.save()
                s.key.clipPath(p, doAntiAlias=True)
                a, b, c = np.array(q[0]), np.array(q[1]), np.array(q[3])
                n = r.integers(7, 12)
                kind = r.integers(3)
                for t in np.linspace(-.3, 1.3, n * 2):
                    u, v = a + (c - a) * t, b + (np.array(q[2]) - b) * t
                    m = (u + v) / 2 + (c - a) * .06
                    if kind == 2:
                        for f in np.linspace(.04, .96, 9):
                            z = u + (v - u) * f
                            s.key.drawCircle(float(z[0]), float(z[1]), 3.2, paint(line, 120))
                    else:
                        s.key.drawPath(path([u, m, v], False, True), paint(line, 105 if kind else 80, w=2.2 if kind else 5))
                s.key.restore()
            s.dark(path([q[3], q[2], np.array(q[2]) - (np.array(q[2]) - q[1]) * .22, np.array(q[3]) - (np.array(q[3]) - q[0]) * .22]), .3, 9)
    return g


def hedge(s, a, b, c, dark):
    r = s.rng
    a, b = np.array(a), np.array(b)
    n = max(2, int(np.hypot(*(b - a)) / 13))
    for t in np.linspace(0, 1, n):
        x, y = a + (b - a) * t + r.uniform(-2.5, 2.5, 2)
        d = r.uniform(6, 10)
        s.shape(blob(r, x, y, d, d * .85, 7), c, dark, 1.4, .72, soft=2)
        s.dark(oval(x + 2, y + 3, d * .7, d * .5), .4)


def tree(s, x, y, d, c, dark, trunk=BROWN):
    s.dark(oval(x + d * .5, y + d * .15, d * 1.0, d * .3), .75, 3)
    s.shape(path([(x - d * .1, y), (x + d * .1, y), (x + d * .07, y - d * .8), (x - d * .07, y - d * .8)]), trunk, INK, 1.4)
    p = blob(s.rng, x, y - d * 1.25, d * .75, d * .8, 9, .13)
    s.shape(p, c, dark, 2, .8, soft=3)
    s.shade.save(); s.shade.clipPath(p); s.dark(oval(x + d * .35, y - d * .95, d * .7, d * .75), .5, d * .12); s.shade.restore()


def fir(s, x, y, d, c, dark, snow=None):
    s.dark(oval(x + d * .4, y + d * .05, d * .8, d * .2), .7, 3)
    s.shape(box(x - d * .08, y - d * .2, d * .16, d * .25), BROWN, INK, 1.3)
    for i, (w, b, t) in enumerate(((.62, .15, 1.0), (.5, .65, 1.45), (.35, 1.1, 1.9))):
        q = path([(x - d * w, y - d * b), (x - d * w * .4, y - d * b - d * .06), (x, y - d * b + d * .04), (x + d * w * .4, y - d * b - d * .06), (x + d * w, y - d * b), (x, y - d * t)])
        s.shape(q, c, dark, 1.8, .75, soft=2)
        s.dark(path([(x + d * w, y - d * b), (x + d * .05, y - d * b), (x, y - d * t)]), .45)
        if snow:
            s.shape(path([(x - d * w * .55, y - d * b - d * (t - b) * .45), (x, y - d * t), (x + d * w * .4, y - d * b - d * (t - b) * .6), (x + d * .05, y - d * b - d * (t - b) * .5)]), snow, None)


def house(s, x, y, w, wall, roof, dark=INK, lit=None, n=2, chimney=True):
    """A little house seen from above and in front: the roof and one long wall."""
    h, d = w * .42, w * .5
    s.dark(path([(x + w * .5, y), (x + w * .85, y - h * .4), (x + w * .85, y - h - d * .3), (x + w * .5, y - h)]), .7, 3)
    s.shape(box(x - w / 2, y - h, w, h), wall, dark, 1.8, .7)
    rf = path([(x - w * .58, y - h), (x + w * .58, y - h), (x + w * .46, y - h - d), (x - w * .46, y - h - d)])
    s.shape(rf, roof, dark, 2, .85)
    for t in (.33, .66):
        s.stroke(path([(x - w * (.58 - .12 * t), y - h - d * t), (x + w * (.58 - .12 * t), y - h - d * t)], False), dark, 1)
    s.dark(path([(x - w * .58, y - h), (x + w * .58, y - h), (x + w * .54, y - h - d * .3), (x - w * .54, y - h - d * .3)]), .4)
    if chimney:
        s.shape(box(x + w * .18, y - h - d * 1.25, w * .13, d * .6), mix(roof, INK, .2), dark, 1.5)
    ww = w * .15
    for i in range(n):
        cx = x - w * .3 + w * .6 * i / max(1, n - 1)
        s.shape(box(cx - ww / 2, y - h * .72, ww, h * .4), lit or SKY, dark, 1.3)
    s.shape(box(x - ww / 2, y - h * .62, ww, h * .62), mix(roof, INK, .35), dark, 1.3)


def meadow(s):
    r = s.rng
    c = ['#b9c98f', '#cdd29b', '#a6bd85', '#dccf96', '#c2cc97', '#d8c98a', '#adc38f']
    g = fields(s, c, 215, '#7d8f58')
    for j in range(1, g.shape[0] - 1):
        for i in range(1, g.shape[1] - 1):
            if r.uniform() < .5: hedge(s, g[j, i], g[j, i + 1], '#7f9f62', '#4c6b43')
            if r.uniform() < .45: hedge(s, g[j, i], g[j + 1, i], '#7f9f62', '#4c6b43')
    x = np.linspace(-40, H + 40, 12)
    pts = [(W * .5 + 330 * np.sin(t / 300.) + r.uniform(-20, 20), t) for t in x]
    river = path(pts, False, True)
    s.key.drawPath(river, paint('#5f8f97', w=62)); s.col.drawPath(river, paint('#8fc0c4', w=56)); s.key.drawPath(river, paint('#8fc0c4', w=54))
    s.lift.drawPath(river, paint('#505050', w=52, blur=6))
    for k in range(60):
        i = r.uniform(.5, 10.5); a, b = pts[int(i)], pts[int(i) + 1]; f = i % 1
        px, py = a[0] + (b[0] - a[0]) * f + r.uniform(-14, 14), a[1] + (b[1] - a[1]) * f
        s.stroke(path([(px - 9, py), (px - 3, py - 4), (px + 3, py), (px + 9, py - 4)], False, True), '#f1f0dc', 2)
    near = lambda x, y: abs(x - W * .5 - 330 * np.sin(y / 300.)) < 85
    for i, (x, y) in enumerate(scatter(r, 62, 105, 40, avoid=near)):
        k = i % 7
        if k in (0, 3): tree(s, x, y, r.uniform(24, 36), '#86a862', '#3f5c3a')
        elif k == 1: house(s, x, y, r.uniform(62, 80), CREAM, '#a88f68', '#5d4a38')
        elif k == 2:
            for q in range(3): sheep(s, x + (q - 1) * 34, y + (q % 2) * 20)
        elif k == 4: stook(s, x, y)
        elif k == 5: tree(s, x, y, 24, '#9db766', '#4c6b43'); tree(s, x + 34, y + 10, 29, '#7d9f5c', '#3f5c3a')
        else: flowers(s, x, y, ['#d9604a', '#f1e4c3', '#e3ae35'])


def sheep(s, x, y):
    s.shape(blob(s.rng, x, y, 13, 9, 9, .12), '#f6efdb', INK, 1.7, .8, soft=2)
    s.shape(oval(x - 13, y - 3, 5, 4.5), INK)
    for d in (-6, 5): s.stroke(path([(x + d, y + 8), (x + d, y + 14)], False), INK, 2.4)


def stook(s, x, y):
    for q in (0, 1):
        cx, cy = x + q * 36, y + q * 12
        s.dark(oval(cx + 10, cy, 20, 6), .6, 3)
        s.shape(path([(cx - 17, cy), (cx + 17, cy), (cx + 6, cy - 24), (cx + 13, cy - 40), (cx - 13, cy - 40), (cx - 6, cy - 24)], True), '#e2b750', '#7a5423', 2, .75)
        s.stroke(path([(cx - 8, cy - 24), (cx + 8, cy - 24)], False), '#7a5423', 3)
        for d in (-8, 0, 8): s.stroke(path([(cx + d, cy - 2), (cx + d * .4, cy - 22)], False), '#7a5423', 1.2)


def flowers(s, x, y, cs):
    for _ in range(9):
        a, b = x + s.rng.uniform(-34, 34), y + s.rng.uniform(-22, 22)
        for t in range(5):
            s.col.drawCircle(a + 4.4 * np.cos(t * 1.257), b + 4.4 * np.sin(t * 1.257), 3.4, paint(cs[_ % len(cs)]))
        s.key.drawCircle(a, b, 2.2, paint('#6b4a2a'))


def harbour(s):
    r = s.rng
    s.col.clear(skia.Color(*rgb('#8dbdbd')))
    for y in np.arange(-10, H + 30, 27):
        x = -30 + (y * 7 % 40)
        while x < W + 30:
            if r.uniform() < .8:
                s.stroke(path([(x, y), (x + 11, y - 8), (x + 22, y), (x + 33, y - 8), (x + 44, y)], False, True), '#6da5a9' if r.uniform() < .7 else '#cfe0d2', 2.4)
            x += 62
    for _ in range(9):
        s.col.drawPath(blob(r, r.uniform(0, W), r.uniform(0, H), 210, 130), paint('#7bb0b3', 120))
    land = [blob(r, 40, 220, 250, 260), blob(r, W - 60, 820, 260, 330), blob(r, 90, 1330, 270, 230), blob(r, W * .7, 1740, 330, 170), blob(r, W * .72, 60, 240, 130)]
    for p in land:
        s.col.drawPath(p, paint('#cfe0d2', w=34)); s.key.drawPath(p, paint('#5c979c', 160, w=3))
        s.shape(p, '#e6d5a2', '#7a6238', 2.6, .7, soft=6)
        s.col.save(); s.col.clipPath(p)
        s.col.restore()
    inside = lambda x, y: any(p.contains(x, y) for p in land)
    deep = lambda x, y: all(p.contains(x + a, y + b) for p in [q for q in land if q.contains(x, y)][:1] for a, b in ((45, 20), (-45, 20), (0, -60), (0, 40)))
    for i, (x, y) in enumerate(scatter(r, 30, 92, 30, avoid=lambda x, y: not inside(x, y) or not deep(x, y))):
        k = i % 5
        if k in (0, 2): house(s, x, y, r.uniform(64, 82), [CREAM, '#e9c3ae', '#cfe0d2'][i % 3], ['#c96a50', '#5b86a6', '#d8a13c'][i % 3])
        elif k == 1: palm = tree(s, x, y, 28, '#8fae69', '#46633f')
        elif k == 3: barrels(s, x, y)
        else: beacon(s, x, y)
    for i, (x, y) in enumerate(scatter(r, 34, 125, 30, avoid=lambda x, y: any(p.contains(x + a, y + b) for p in land for a, b in ((0, 0), (60, 0), (-60, 0), (0, 40), (0, -60))))):
        k = i % 5
        if k in (0, 2): boat(s, x, y, ['#d9604a', '#f1e4c3', '#3f6f9f'][i % 3])
        elif k == 1:
            for q in range(3): fish(s, x + q * 30 - 30, y + (q % 2) * 22, 1)
        elif k == 3: buoy(s, x, y)
        else: rose(s, x, y, 42)


def barrels(s, x, y):
    for a, b in ((0, 0), (24, 3), (12, -18)):
        s.shape(box(x + a - 11, y + b - 14, 22, 26, 6), '#b9804a', INK, 1.8, .75)
        for q in (-6, 5): s.stroke(path([(x + a - 11, y + b + q), (x + a + 11, y + b + q)], False), INK, 1.6)


def beacon(s, x, y):
    s.dark(oval(x + 20, y, 34, 8), .6, 3)
    for i in range(4):
        a, b = 17 - i * 2.5, 17 - (i + 1) * 2.5
        s.shape(path([(x - a, y - i * 17), (x + a, y - i * 17), (x + b, y - i * 17 - 17), (x - b, y - i * 17 - 17)]), RED if i % 2 == 0 else CREAM, INK, 1.8, .8)
    s.shape(box(x - 8, y - 84, 16, 16), MUSTARD, INK, 1.8)
    s.shape(path([(x - 12, y - 84), (x + 12, y - 84), (x, y - 98)]), RED, INK, 1.8)


def boat(s, x, y, c):
    s.dark(oval(x + 4, y + 11, 38, 7), .5, 2)
    s.shape(path([(x - 34, y - 7), (x + 34, y - 7), (x + 23, y + 9), (x - 25, y + 9)]), '#8a5a3a', INK, 2, .75)
    s.shape(path([(x - 2, y - 12), (x - 2, y - 66), (x + 30, y - 14)]), c, INK, 2, .75)
    s.shape(path([(x - 7, y - 12), (x - 7, y - 54), (x - 28, y - 14)]), CREAM, INK, 2, .75)


def fish(s, x, y, f):
    s.shape(path([(x - 13, y), (x, y - 7), (x + 12, y), (x + 20, y - 7), (x + 20, y + 7), (x + 12, y), (x, y + 7)]), '#e59a6c', '#3d6a70', 1.7)
    s.key.drawCircle(x - 7, y - 1, 1.6, paint(INK))


def buoy(s, x, y):
    s.shape(path([(x - 15, y), (x + 15, y), (x + 7, y - 30), (x - 7, y - 30)]), RED, INK, 2, .8)
    s.shape(box(x - 11, y - 18, 22, 8), CREAM)
    s.shape(oval(x, y - 36, 6), MUSTARD, INK, 1.8)


def rose(s, x, y, d):
    s.key.drawPath(oval(x, y, d * .72), paint('#4f8c92', w=2))
    for i in range(8):
        t, l = i * np.pi / 4, d if i % 2 == 0 else d * .6
        for q, c in ((-1, '#f1e4c3'), (1, '#4f8c92')):
            s.shape(path([(x, y), (x + np.sin(t) * l, y - np.cos(t) * l), (x + np.sin(t + q * .39) * d * .24, y - np.cos(t + q * .39) * d * .24)]), c, '#3d6a70', 1.2)


def alps(s):
    r = s.rng
    fields(s, ['#b7c79a', '#c6cfa4', '#a9bf93', '#d1d3a8'], 270, '#8aa070')
    peaks = scatter(r, 15, 285, -20)
    for x, y in peaks:
        w, h = r.uniform(130, 190), r.uniform(150, 215)
        a, b, t = (x - w, y + 30), (x + w * .95, y + 30), (x + r.uniform(-20, 20), y - h)
        l = [a, (x - w * .62, y - h * .3), (x - w * .42, y - h * .42), (x - w * .22, y - h * .78), t, (x + w * .2, y - h * .72), (x + w * .36, y - h * .5), (x + w * .66, y - h * .28), b]
        p = path(l)
        s.shape(p, '#a99a94', None, lift=.8, soft=8)
        s.stroke(path(l, False), '#5b4a48', 2.6)
        s.shape(path([t, (t[0] + 6, y - h * .5), (x - 14, y - h * .2), (x + 16, y + 30), b] + l[-2:4:-1]), '#8a7b7c')
        s.dark(path([t, (t[0] + 6, y - h * .5), (x - 14, y - h * .2), (x + 16, y + 30), b] + l[-2:4:-1]), .38)
        s.shape(path([l[3], t, l[5], (x + w * .13, y - h * .62), (x + w * .05, y - h * .7), (x - w * .03, y - h * .56), (x - w * .12, y - h * .68), (x - w * .2, y - h * .6)]), '#f7f1e2', '#5b4a48', 1.6)
        for q in range(5):
            u = r.uniform(-.7, -.1); s.stroke(path([(x + w * u, y - h * .12 * r.uniform(0, 2)), (x + w * u + 13, y - h * .12 * r.uniform(1, 3) + 12)], False), '#7a6a68', 1.8)
        s.shape(path([a, (x - w * .6, y + 4), (x - w * .2, y + 18), (x + w * .3, y + 2), b, (x + w * .5, y + 52), (x - w * .5, y + 52)], True, True), '#b7c79a')
    for i, (x, y) in enumerate(scatter(r, 80, 78, 20, avoid=lambda a, b: any(abs(a - x) < 95 and -185 < b - y < 12 for x, y in peaks))):
        k = i % 6
        if k in (0, 1, 3): fir(s, x, y, r.uniform(26, 36), '#6f9468', '#33503a')
        elif k == 2: house(s, x, y, 66, '#c99a62', '#8e5a42', n=2)
        elif k == 4: cow(s, x, y)
        else: flowers(s, x, y, [CREAM, '#6b8fc0', '#d9604a'])


def cow(s, x, y):
    s.dark(oval(x + 6, y + 15, 24, 4), .5, 2)
    for d in (-13, -7, 8, 14): s.shape(box(x + d - 2, y + 4, 4.5, 12), '#8a5a3a', INK, 1.2)
    s.shape(box(x - 18, y - 10, 38, 18, 7), '#f3e6cc', INK, 1.9, .8, soft=2)
    s.shape(blob(s.rng, x - 4, y - 3, 8, 6), '#8a5a3a'); s.shape(blob(s.rng, x + 12, y, 6, 6), '#8a5a3a')
    s.shape(box(x - 32, y - 14, 16, 12, 4), '#8a5a3a', INK, 1.8)
    s.stroke(path([(x + 20, y - 6), (x + 25, y + 6)], False), INK, 2)


def city(s):
    r = s.rng
    s.col.clear(skia.Color(*rgb('#d9c9a5')))
    y = -60
    row = 0
    while y < H + 120:
        x, h = -30 - (row % 2) * 60, 172
        while x < W + 60:
            w = r.uniform(120, 200)
            if r.uniform() < .2: park(s, x, y, w, h - 34)
            else: block(s, x, y, w, h - 34)
            x += w + 26
        for q in np.arange(-10, W, 46): s.stroke(path([(q, y + h - 17), (q + 20, y + h - 17)], False), '#f6ecd2', 3)
        y += h; row += 1


def park(s, x, y, w, h):
    s.shape(box(x, y, w, h, 12), '#adc08c', '#6d7f52', 2, .62)
    s.key.drawPath(path([(x + 10, y + h * .7), (x + w * .4, y + h * .45), (x + w - 10, y + h * .75)], False, True), paint('#e8dbb4', w=9))
    if w > 150: s.shape(oval(x + w * .55, y + h * .3, 26, 13), '#8fc0c4', '#5f8f97', 2)
    for i in range(int(w / 38)): tree(s, x + 24 + i * 38, y + h * (.5 if i % 2 else .95), 19, '#86a862', '#3f5c3a')


# The city is full of houses, so its inks are quiet: trains and stations have the strong ones.
SOFT = '#75685a'


def block(s, x, y, w, h):
    r = s.rng
    n = max(1, round(w / 74)); a = w / n
    for i in range(n):
        wall = ['#e9dcbc', '#dccbb0', '#d3d2ba', '#e2d0a4', '#d8c7b4', '#cfd0c4'][r.integers(6)]
        roof = ['#9a978c', '#b0a58c', '#a0958a', '#aa9a78', '#8f9490'][r.integers(5)]
        t = r.uniform(.42, .6) * h
        cx = x + a * i
        s.dark(box(cx + a * .85, y + h * .15, 26, h * .8), .5, 4)
        s.shape(box(cx, y + t, a, h - t), wall, SOFT, 1.7, .66)
        s.shape(path([(cx - 2, y + t), (cx + a + 2, y + t), (cx + a - 6, y + 6), (cx + 6, y + 6)]), roof, SOFT, 1.8, .74)
        for q in np.arange(y + 16, y + t, 11): s.stroke(path([(cx + 5, q), (cx + a - 5, q)], False), mix(roof, SOFT, .45), 1)
        s.dark(box(cx, y + t - 10, a, 10), .4)
        k = max(2, int(a / 19))
        for yy in np.arange(y + t + 9, y + h - 24, 21):
            for q in range(k): s.shape(box(cx + a * (q + .5) / k - 5, yy, 10, 13), '#93988f' if r.uniform() < .8 else '#f3d98a', SOFT, 1)
        aw = r.integers(3)
        if aw < 2:
            for q in range(6): s.shape(box(cx + 4 + (a - 8) * q / 6, y + h - 19, (a - 8) / 6, 9), '#a9a088' if (q % 2) ^ aw else CREAM)
            s.stroke(box(cx + 4, y + h - 19, a - 8, 9), SOFT, 1.2)
        s.shape(box(cx + a * .62, y + t * .3, 11, 20), mix(roof, SOFT, .3), SOFT, 1.4)


def winter(s):
    r = s.rng
    s.col.clear(skia.Color(*rgb('#dfe4dc')))
    for i in range(16):
        y = i * 125 + r.uniform(-20, 20)
        pts = [(-40, y)] + [(x, y + r.uniform(-38, 38)) for x in np.arange(80, W, 190)] + [(W + 40, y)]
        p = path(pts + [(W + 40, y + 190), (-40, y + 190)], True, True)
        s.shape(p, ['#e8ebe2', '#d6dfdc', '#dfe6e0'][i % 3], None, lift=.45 + .1 * (i % 2), soft=10)
        s.key.drawPath(path(pts, False, True), paint('#9db4bb', 170, w=2.6))
        q = path([(a, b + 4) for a, b in pts] + [(a, b + 30) for a, b in pts[::-1]])
        s.dark(q, .22, 9)
    for _ in range(7):
        x, y, t = r.uniform(80, W - 80), r.uniform(100, H - 100), r.uniform(-.6, .6)
        a = [(x + 60 * np.sin(k * .8 + _), y + k * 42) for k in range(-3, 4)]
        for d in (-5, 5): s.stroke(path([(u + d, v) for u, v in a], False, True), '#a9bdc3', 2.6)
    for x, y in scatter(r, 5, 420, 120):
        p = blob(r, x, y, 120, 58)
        s.shape(p, '#a9ccd6', '#7a9da8', 2.6, .3, soft=4)
        for _ in range(4): s.stroke(path([(x + r.uniform(-70, 20), y + r.uniform(-28, 28)), (x + r.uniform(20, 70), y + r.uniform(-28, 28))], False), '#e8f1ee', 2)
    for i, (x, y) in enumerate(scatter(r, 78, 88, 20)):
        k = i % 7
        if k in (0, 1, 3, 5): fir(s, x, y, r.uniform(28, 40), '#5f8a72', '#2f4d44', '#f7f6ec')
        elif k == 2: house(s, x, y, 72, '#c08a5a', '#f7f6ec', lit='#f3cf6a')
        elif k == 4: snowman(s, x, y)
        else:
            for q in range(4): s.shape(box(x + q * 17 - 30, y - 18, 6, 22), '#a8774b', INK, 1.4, .8)
            for q in (-13, -4): s.shape(box(x - 34, y + q, 66, 5), '#a8774b', INK, 1.4, .8)


def snowman(s, x, y):
    s.dark(oval(x + 10, y, 24, 6), .4, 3)
    s.shape(oval(x, y - 12, 17, 15), '#faf7ec', '#54707c', 2, .85, soft=3); s.shape(oval(x, y - 34, 11), '#faf7ec', '#54707c', 2, .85, soft=3)
    s.shape(box(x - 9, y - 56, 18, 13), INK); s.shape(box(x - 14, y - 45, 28, 4), INK)
    s.shape(path([(x, y - 34), (x + 11, y - 31), (x, y - 30)]), '#e0843a', INK, 1)
    s.shape(box(x - 10, y - 26, 20, 5, 2), RED, INK, 1.2)


def fair(s):
    r = s.rng
    s.col.clear(skia.Color(*rgb('#ead6ae')))
    for i in range(48):
        t0, t1 = i * np.pi / 24, (i + 1) * np.pi / 24
        if i % 2 == 0: s.col.drawPath(path([(W / 2, H * .52), (W / 2 + 1900 * np.cos(t0), H * .52 + 1900 * np.sin(t0)), (W / 2 + 1900 * np.cos(t1), H * .52 + 1900 * np.sin(t1))]), paint('#e5c39b'))
    for i, (x, y) in enumerate(scatter(r, 40, 172, 30)):
        k = i % 8
        if k in (0, 3, 6): tent(s, x, y, r.uniform(64, 86), ['#cf9a80', '#8aa6ae', '#d9ae62'][i % 3])
        elif k == 1: wheel(s, x, y - 20, 62)
        elif k == 2: horse(s, x, y)
        elif k in (4, 7): balloons(s, x, y)
        else: tree(s, x, y, 34, '#9fb56f', '#4c6b43')
    for _ in range(420):
        x, y, t = r.uniform(0, W), r.uniform(0, H), r.uniform(0, 3)
        s.col.save(); s.col.translate(x, y); s.col.rotate(t * 60); s.col.drawRect(skia.Rect.MakeXYWH(-4, -2, 8, 4), paint([RED, '#4f86a8', '#6f9f6a', '#fbf3dc'][_ % 4], 210)); s.col.restore()


def tent(s, x, y, w, c):
    h = w * .55
    s.dark(oval(x + w * .3, y, w * 1.0, h * .28), .6, 5)
    n = 8
    for i in range(n):
        a, b = x - w * .8 + w * 1.6 * i / n, x - w * .8 + w * 1.6 * (i + 1) / n
        s.shape(path([(a, y), (b, y), (b, y - h * .6), (a, y - h * .6)]), c if i % 2 else CREAM, INK, 1.2, .72)
        s.shape(path([(x - w + 2 * w * i / n, y - h * .55), (x - w + 2 * w * (i + 1) / n, y - h * .55), (x, y - h * 1.75)]), CREAM if i % 2 else c, INK, 1.2, .85)
        s.shape(oval(x - w + 2 * w * (i + .5) / n, y - h * .55, w / n, w / n * .7), CREAM if i % 2 else c, INK, 1.2)
    s.shape(box(x - w * .16, y - h * .5, w * .32, h * .5), '#5b3a35', INK, 1.6)
    s.dark(path([(x + w * .1, y - h * 1.6), (x + w, y - h * .55), (x + w * .3, y - h * .5)]), .3, 2)
    s.stroke(path([(x, y - h * 1.75), (x, y - h * 2.1)], False), INK, 2.4)
    s.shape(path([(x, y - h * 2.1), (x + 22, y - h * 2.0), (x, y - h * 1.9)]), RED if c != RED else MUSTARD, INK, 1.4)


def wheel(s, x, y, d):
    s.shape(path([(x - d * .5, y + d * 1.35), (x, y), (x + d * .5, y + d * 1.35)], False), None, INK, 5)
    s.stroke(oval(x, y, d), '#a8553f', 6); s.stroke(oval(x, y, d * .82), '#a8553f', 2.4)
    for i in range(12):
        t = i * np.pi / 6
        s.stroke(path([(x, y), (x + d * np.cos(t), y + d * np.sin(t))], False), '#a8553f', 2)
        s.shape(box(x + d * np.cos(t) - 8, y + d * np.sin(t), 16, 13, 4), [RED, MUSTARD, '#4f86a8', CREAM][i % 4], INK, 1.5, .8)
    s.shape(oval(x, y, 9), MUSTARD, INK, 2)


def horse(s, x, y):
    s.shape(path([(x - 26, y - 18), (x - 10, y - 26), (x + 14, y - 26), (x + 24, y - 46), (x + 34, y - 52), (x + 46, y - 38), (x + 42, y - 32), (x + 32, y - 36), (x + 26, y - 14), (x + 36, y - 2), (x + 26, y + 4), (x + 16, y - 10), (x - 12, y - 10), (x - 22, y + 4), (x - 32, y), (x - 24, y - 8)], True, True), '#f7ecd2', INK, 2.2, .82, soft=2)
    s.shape(path([(x - 6, y - 28), (x + 10, y - 28), (x + 13, y - 14), (x - 8, y - 14)]), RED, INK, 1.8)
    s.stroke(path([(x + 2, y - 74), (x + 2, y + 22)], False), '#c08a2a', 4)
    s.stroke(path([(x - 26, y - 18), (x - 40, y - 8), (x - 36, y + 6)], False, True), INK, 3.4)
    s.key.drawCircle(x + 34, y - 42, 1.8, paint(INK))


def balloons(s, x, y):
    for i, (a, b) in enumerate(((-15, -46), (13, -52), (0, -70), (-3, -36))):
        s.stroke(path([(x, y), (x + a, y + b)], False), INK, 1.3)
        s.shape(oval(x + a, y + b - 8, 12, 15), [RED, MUSTARD, '#4f86a8', '#6f9f6a'][i], INK, 1.8, .85, soft=2)
        s.shape(oval(x + a - 4, y + b - 13, 3, 4), CREAM)


def night(s):
    r = s.rng
    s.col.clear(skia.Color(*rgb('#463c56')))
    fields(s, ['#4a4058', '#544962', '#433a51', '#5a4e62', '#4e445c'], 230, '#75687f')
    for x, y in scatter(r, 6, 420, 100):
        p = blob(r, x, y, 130, 66)
        s.shape(p, '#5c7ba0', '#29344f', 2.6, .3, soft=4)
        for k in range(5): s.stroke(path([(x - 20 - k * 6, y - 26 + k * 13), (x + 20 + k * 6, y - 26 + k * 13)], False), '#e9dca6', 3)
    for i, (x, y) in enumerate(scatter(r, 84, 92, 24)):
        k = i % 6
        if k in (0, 2, 4): house(s, x, y, r.uniform(66, 84), ['#6c6f92', '#80708a', '#5d7490'][i % 3], ['#4a3f5e', '#6b4550', '#33425e'][(i // 3) % 3], '#1d2338', lit='#ffd76a', n=2 + i % 2)
        elif k == 1: tree(s, x, y, 30, '#40665f', '#1c2f38', '#3a2d33')
        elif k == 3:
            s.shape(box(x - 2.5, y - 48, 5, 48), '#22283c'); s.col.drawCircle(x, y - 50, 24, paint('#ffd76a', 70, blur=8)); s.shape(oval(x, y - 52, 8), '#ffe08a', '#22283c', 1.8)
        else: fir(s, x, y, 34, '#3a5f62', '#1c2f38')
    for x, y in scatter(r, 90, 60, 8): s.shape(star(x, y, r.uniform(3, 6)), '#efe3b5')


def star(x, y, d, n=5, inner=.45, turn=0):
    t = np.arange(n * 2) * np.pi / n - np.pi / 2 + turn
    k = np.where(np.arange(n * 2) % 2 == 0, d, d * inner)
    return path(np.stack([x + np.cos(t) * k, y + np.sin(t) * k], 1))


def moon(s):
    r = s.rng
    s.col.clear(skia.Color(*rgb('#a49da8')))
    for _ in range(26): s.shape(blob(r, r.uniform(0, W), r.uniform(0, H), r.uniform(90, 230), r.uniform(60, 130)), ['#aea7b1', '#97909d', '#a7a0a9'][_ % 3], None, lift=.5 + .06 * (_ % 3), soft=12)
    for x, y in scatter(r, 70, 98, 10):
        d = r.choice([18, 26, 34, 58], p=[.35, .3, .2, .15])
        s.shape(oval(x, y, d * 1.12, d * .78), '#bdb5bf', '#6b6070', 1.8, .82, soft=3)
        s.shape(oval(x, y + d * .05, d * .86, d * .56), '#857c8c', '#6b6070', 1.8, .22, soft=3)
        s.dark(oval(x - d * .1, y - d * .08, d * .8, d * .46), .5, 2); s.light(oval(x + d * .12, y + d * .2, d * .7, d * .36), 1, 2)
    for i, (x, y) in enumerate(scatter(r, 30, 165, 40)):
        k = i % 6
        if k in (0, 3): rocket(s, x, y)
        elif k in (1, 4): dome(s, x, y)
        elif k == 2: dish(s, x, y)
        else: rover(s, x, y)


def rocket(s, x, y):
    s.dark(oval(x + 18, y + 2, 34, 8), .7, 4)
    for q in (-1, 1): s.shape(path([(x + q * 10, y - 30), (x + q * 27, y), (x + q * 10, y - 8)]), '#d79a3a', INK, 2, .8)
    s.shape(path([(x - 13, y - 6), (x - 16, y - 40), (x, y - 88), (x + 16, y - 40), (x + 13, y - 6)], True, False), CREAM, INK, 2.2, .85, soft=2)
    s.shape(path([(x - 10, y - 60), (x, y - 90), (x + 10, y - 60)]), '#d79a3a', INK, 2, .85)
    s.shape(oval(x, y - 42, 6), '#5b8fb0', INK, 2); s.dark(path([(x + 3, y - 80), (x + 16, y - 40), (x + 13, y - 6), (x + 5, y - 6)]), .45)
    for q in range(3): s.shape(box(x - 13, y - 26 + q * 8, 26, 3), '#4f86a8')


def dome(s, x, y):
    s.dark(oval(x + 14, y, 52, 12), .6, 4)
    p = path([(x - 44, y)] + [(x - 44 * np.cos(t), y - 46 * np.sin(t)) for t in np.linspace(0, np.pi, 14)])
    s.shape(p, '#b7d3d0', INK, 2.2, .85, soft=4)
    for t in (-.5, 0, .5): s.stroke(path([(x + t * 80, y), (x + t * 60, y - 28), (x, y - 46)], False, True), '#5e7f8a', 1.8)
    s.shape(box(x - 46, y - 6, 92, 10, 4), '#d79a3a', INK, 2, .8); s.shape(box(x - 9, y - 22, 18, 22, 8), '#6b4a50', INK, 1.8)


def dish(s, x, y):
    s.stroke(path([(x - 14, y), (x, y - 26), (x + 14, y)], False), INK, 4)
    s.shape(oval(x, y - 38, 30, 20), CREAM, INK, 2.2, .3, soft=3); s.stroke(path([(x, y - 38), (x + 13, y - 62)], False), INK, 2.6); s.shape(oval(x + 13, y - 63, 5), RED, INK, 1.6)


def rover(s, x, y):
    s.dark(oval(x + 6, y + 6, 36, 6), .6, 3)
    s.shape(box(x - 28, y - 20, 56, 16, 6), '#d79a3a', INK, 2, .8); s.shape(path([(x - 10, y - 20), (x - 4, y - 38), (x + 16, y - 38), (x + 20, y - 20)]), '#a8cfd2', INK, 2, .8)
    for q in (-19, 0, 19): s.shape(oval(x + q, y - 1, 9), '#4a4148', INK, 2, .8); s.shape(oval(x + q, y - 1, 3.4), CREAM)


ALL = [meadow, harbour, alps, city, winter, fair, night, moon]

if __name__ == '__main__':
    for i in map(int, sys.argv[1:] or range(8)):
        s = Sheet(W, H, seed=40 + i)
        ALL[i](s)
        f = s.finish(dots=5.2, slip=1.1, wear=.35)
        # Sides in powers of two, so that phones can make smaller copies of them.
        Image.fromarray(f['col']).resize((1024, 2048), Image.LANCZOS).save(f'{OUT}/board{i}.jpg', quality=86)
        rel = Image.fromarray(np.stack([f['nx'], f['ny'], f['metal']], -1)).resize((W // 2, H // 2), Image.BOX)
        rel.resize((512, 1024), Image.LANCZOS).save(f'{OUT}/press{i}.jpg', quality=84, subsampling=0)
        print(i, flush=True)
