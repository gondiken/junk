"""Drawing in gold, red gold and shell. A sheet has one grey picture for each; the game turns the greys into powder, metal and shell."""
import math, random
import numpy as np, skia

GOLD, RED, SHELL = 0, 1, 2

class Sheet:
    def __init__(self, w, h, scale=1.0):
        self.w, self.h = w, h
        self.s = [skia.Surface(w, h) for _ in range(3)]
        for s in self.s:
            s.getCanvas().clear(skia.ColorBLACK); s.getCanvas().scale(scale, scale)
        self.scale = scale
    def each(self, f):
        for s in self.s: f(s.getCanvas())
    def save(self): self.each(lambda c: c.save())
    def restore(self): self.each(lambda c: c.restore())
    def move(self, x, y, turn=0, zoom=1.0):
        def f(c): c.translate(x, y); c.rotate(math.degrees(turn)); c.scale(zoom, zoom)
        self.each(f)
    def clip(self, path): self.each(lambda c: c.clipPath(path, skia.ClipOp.kIntersect, True))
    def fill(self, path, ch, v=1.0, fade=None, alone=True):
        """v from 0 to 1. fade=(x0,y0,v0,x1,y1,v1) or ('r',x,y,r,v0,v1) thins the powder out."""
        for i, s in enumerate(self.s):
            if i != ch and not alone: continue
            p = skia.Paint(AntiAlias=True)
            if i == ch:
                g = lambda k: skia.Color4f(k, k, k, 1.0)
                if fade is None: p.setColor4f(g(v))
                elif fade[0] == 'r':
                    p.setShader(skia.GradientShader.MakeRadial(skia.Point(fade[1], fade[2]), fade[3], [g(fade[4]).toColor(), g(fade[5]).toColor()]))
                else:
                    p.setShader(skia.GradientShader.MakeLinear([skia.Point(fade[0], fade[1]), skia.Point(fade[3], fade[4])], [g(fade[2]).toColor(), g(fade[5]).toColor()]))
            else: p.setColor4f(skia.Color4f(0, 0, 0, 1))
            s.getCanvas().drawPath(path, p)
    def brush(self, pts, width, ch=GOLD, v=1.0, fade=None, alone=True):
        """A stroke through pts. width is a number or a function of 0..1 along it."""
        self.fill(ribbon(pts, width), ch, v, fade, alone)
    def dot(self, x, y, r, ch=GOLD, v=1.0, fade=None):
        p = skia.Path(); p.addCircle(x, y, r); self.fill(p, ch, v, fade)
    def array(self):
        return np.stack([np.asarray(s.makeImageSnapshot().toarray())[..., 0] for s in self.s], -1)

def smooth(pts, n=12):
    """Curve through points."""
    P = [np.array(p, float) for p in pts]
    if len(P) < 3: return [tuple(P[0] + (P[-1] - P[0]) * k / n) for k in range(n + 1)]
    P = [2 * P[0] - P[1]] + P + [2 * P[-1] - P[-2]]
    out = []
    for i in range(1, len(P) - 2):
        a, b, c, d = P[i - 1:i + 3]
        for k in range(n):
            t = k / n
            out.append(tuple(0.5 * (2 * b + (c - a) * t + (2 * a - 5 * b + 4 * c - d) * t * t + (3 * b - a - 3 * c + d) * t ** 3)))
    out.append(tuple(P[-2]))
    return out

def ribbon(pts, width):
    f = width if callable(width) else (lambda t: width)
    n = len(pts); L, R = [], []
    for i, (x, y) in enumerate(pts):
        a, b = pts[max(0, i - 1)], pts[min(n - 1, i + 1)]
        dx, dy = b[0] - a[0], b[1] - a[1]; k = math.hypot(dx, dy) or 1
        w = f(i / max(1, n - 1)) / 2
        L.append((x - dy / k * w, y + dx / k * w)); R.append((x + dy / k * w, y - dx / k * w))
    p = skia.Path(); p.addPoly([skia.Point(*q) for q in L + R[::-1]], True); p.setFillType(skia.PathFillType.kWinding)
    return p

def taper(w, a=0.15, b=0.5):
    """A brush that lands, swells and lifts."""
    return lambda t: w * min(1, (t / a) if a else 1, ((1 - t) / b) if b else 1) ** 0.7 + 0.12 * w

def poly(pts):
    p = skia.Path(); p.addPoly([skia.Point(*q) for q in pts], True); return p

def ring(r0, r1, x=0, y=0):
    p = skia.Path(); p.addCircle(x, y, r1); p.addCircle(x, y, r0); p.setFillType(skia.PathFillType.kEvenOdd); return p

def petal(length, wide, notch=0.0, base=0.0, tip=0.5):
    """Points up (-y) from the origin."""
    p = skia.Path(); p.moveTo(0, -base)
    m = base + (length - base) * tip
    p.cubicTo(-wide * 0.35, -base - (m - base) * 0.4, -wide * 0.5, -m + (m - base) * 0.2, -wide * 0.5, -m)
    p.cubicTo(-wide * 0.5, -length * 0.97, -wide * 0.22, -length * 1.0, 0, -length * (1 - notch))
    p.cubicTo(wide * 0.22, -length * 1.0, wide * 0.5, -length * 0.97, wide * 0.5, -m)
    p.cubicTo(wide * 0.5, -m + (m - base) * 0.2, wide * 0.35, -base - (m - base) * 0.4, 0, -base); p.close()
    return p

def turned(path, a, x=0, y=0, k=1.0):
    m = skia.Matrix(); m.preTranslate(x, y); m.preRotate(math.degrees(a)); m.preScale(k, k)
    q = skia.Path(path); q.transform(m); return q

# ---- Plants and weather -------------------------------------------------------------------------------------------------

def plum(s, x, y, r, a=0, ch=GOLD, v=1.0, open_=True):
    """Five round petals with a rim, dusted inwards."""
    for i in range(5):
        t = a + i * 2 * math.pi / 5; cx, cy = x + math.sin(t) * r * 0.56, y - math.cos(t) * r * 0.56
        p = skia.Path(); p.addCircle(cx, cy, r * 0.44)
        s.fill(p, ch, v, None if ch == SHELL else ('r', x, y, r, v * 0.25, v * 1.0))
        if ch != SHELL: s.fill(ring(r * 0.40, r * 0.45, cx, cy), ch, 1.0, None, False)
        else: s.fill(ring(r * 0.41, r * 0.46, cx, cy), GOLD, 1.0)
    for i in range(10):
        t = a + (i + 0.5) * 2 * math.pi / 10; q = r * (0.42 if i % 2 else 0.34)
        s.brush([(x + math.sin(t) * r * .08, y - math.cos(t) * r * .08), (x + math.sin(t) * q, y - math.cos(t) * q)], r * 0.030, GOLD)
        s.dot(x + math.sin(t) * q, y - math.cos(t) * q, r * 0.045, GOLD)
    s.dot(x, y, r * 0.10, GOLD)

def cherry(s, x, y, r, a=0, ch=GOLD, v=1.0):
    for i in range(5):
        t = a + i * 2 * math.pi / 5
        p = turned(petal(r, r * 0.80, 0.16, 0.0, 0.62), t, x, y)
        s.fill(p, ch, v, None if ch == SHELL else ('r', x, y, r, v * 0.2, v))
        for k in (-.16, 0, .16): s.brush([(x, y), (x + math.sin(t + k) * r * .55, y - math.cos(t + k) * r * .55)], r * .018, GOLD if ch == SHELL else ch, 0.0 if ch != SHELL else 1.0)
    s.dot(x, y, r * .08, GOLD)

def chrysanthemum(s, x, y, r, n=16, a=0, ch=GOLD, rows=2):
    for q in range(rows):
        k = r * (1 - 0.30 * q); w = 2 * math.pi * k * 0.86 / n * 1.02
        for i in range(n):
            t = a + (i + 0.5 * q) * 2 * math.pi / n
            p = turned(petal(k, w, 0, k * 0.16, 0.80), t, x, y)
            s.fill(p, GOLD, 0.0)
            s.fill(turned(petal(k * .97, w * .84, 0, k * 0.18, 0.80), t, x, y), ch, 1.0, None if ch == SHELL else ('r', x, y, k, 0.25, 1.0))
    s.dot(x, y, r * 0.2, GOLD, 0.0); s.dot(x, y, r * 0.17, GOLD, 1.0)
    for i in range(12):
        t = i * 2.399; q = r * .13 * math.sqrt(i / 12); s.dot(x + q * math.cos(t), y + q * math.sin(t), r * .013, GOLD, 0.0)

def leaf_bamboo(s, x, y, L, a, ch=GOLD, v=1.0):
    p = skia.Path(); p.moveTo(0, 0); p.cubicTo(-L * .13, -L * .25, -L * .10, -L * .55, 0, -L); p.cubicTo(L * .10, -L * .55, L * .13, -L * .25, 0, 0)
    s.fill(turned(p, a, x, y), ch, v, None if ch == SHELL else (x, y, v * .35, x + math.sin(a) * L, y - math.cos(a) * L, v))
    s.brush([(x, y), (x + math.sin(a) * L * .85, y - math.cos(a) * L * .85)], L * .014, GOLD, 0.0 if ch != SHELL else 1.0)

def maple(s, x, y, r, a=0, ch=RED, v=1.0):
    lobes = [(-2.25, .52), (-1.45, .78), (-.72, .94), (0, 1.0), (.72, .94), (1.45, .78), (2.25, .52)]
    pts = []
    for i, (t, l) in enumerate(lobes):
        l *= r
        for (u, w) in ((.42, -.17), (.55, -.155), (.62, -.115), (.80, -.07), (1.0, 0), (.80, .07), (.62, .115), (.55, .155), (.42, .17)):
            tt = t + w * (1.35 if u < .7 else 1); pts.append((l * u * math.sin(tt), -l * u * math.cos(tt)))
        if i < 6: tm = (t + lobes[i + 1][0]) / 2; pts.append((r * .24 * math.sin(tm), -r * .24 * math.cos(tm)))
    pts.append((0, r * .12))
    p = turned(poly(pts), a, x, y)
    s.fill(p, ch, v, None if ch == SHELL else ('r', x, y, r, v * .45, v))
    for t, l in lobes: s.brush([(x, y), (x + math.sin(t + a) * r * l * .82, y - math.cos(t + a) * r * l * .82)], taper(r * .022, 0, .9), GOLD, 0.0 if ch != SHELL else 1)
    s.brush(smooth([(x, y), (x - math.sin(a - .2) * r * .3, y + math.cos(a - .2) * r * .3), (x - math.sin(a) * r * .62, y + math.cos(a) * r * .62)]), r * .03, ch if ch != SHELL else GOLD)

def ginkgo(s, x, y, r, a=0, ch=GOLD, v=1.0):
    pts = [(0, 0)]
    for i in range(41):
        t = -1.02 + 2.04 * i / 40; q = r * (1 + .025 * math.sin(i * 1.9) - .30 * math.exp(-(t / .10) ** 2)); pts.append((q * math.sin(t), -q * math.cos(t)))
    s.fill(turned(poly(pts), a, x, y), ch, v, None if ch == SHELL else ('r', x, y, r, v * .2, v))
    for i in range(13):
        t = a - .92 + 1.84 * i / 12; s.brush([(x + math.sin(t) * r * .2, y - math.cos(t) * r * .2), (x + math.sin(t) * r * .9, y - math.cos(t) * r * .9)], r * .012, GOLD, 0.0 if ch != SHELL else .8)
    s.brush(smooth([(x, y), (x - math.sin(a) * r * .35, y + math.cos(a) * r * .35), (x - math.sin(a + .3) * r * .6, y + math.cos(a + .3) * r * .6)]), r * .035, GOLD)

def pampas(s, x, y, L, lean, rng, v=1.0, ch=GOLD, plume=True):
    """A stalk of autumn grass with its soft head."""
    tip = (x + L * math.sin(lean) * .95, y - L * math.cos(lean * .8))
    mid = (x + L * .20 * math.sin(lean), y - L * .55)
    pts = smooth([(x, y), mid, tip], 24)
    s.brush(pts, lambda t: 3.2 * (1 - .7 * t), ch, v, (x, y, v * .35, tip[0], tip[1], v))
    if plume:
        d = lean + (0.35 if lean > 0 else -.35)
        for i in range(17):
            u = i / 16; p = pts[int((0.70 + .30 * u) * (len(pts) - 1))]
            for side in (-1, 1):
                l = L * .19 * (1 - .55 * u) * rng.uniform(.8, 1.15); t = d + side * (.42 - .25 * u) + rng.uniform(-.08, .08)
                q = [(p[0], p[1]), (p[0] + math.sin(t) * l * .55, p[1] - math.cos(t) * l * .55), (p[0] + math.sin(t + .45 * (1 if lean > 0 else -1)) * l, p[1] - math.cos(t + .45 * (1 if lean > 0 else -1)) * l)]
                s.brush(smooth(q, 8), taper(3.0, .1, .8), ch, v)

def blade(s, x, y, L, lean, w=7, v=1.0, ch=GOLD, droop=.5):
    tip = (x + L * math.sin(lean), y - L * math.cos(lean) * (1 - droop * abs(lean) * .4))
    mid = (x + L * .30 * math.sin(lean), y - L * .62)
    s.brush(smooth([(x, y), mid, tip], 20), lambda t: w * (1 - t) ** .6 * min(1, .5 + t * 3), ch, v, (x, y, v * .25, tip[0], tip[1], v))

def cloud(s, x, y, w, ch=GOLD, v=.8, rows=3, rng=None, seed=0):
    """Long mist bands with round ends, dusted away to one side."""
    rng = rng or random.Random(seed); h = w * .075
    for i in range(rows):
        l = w * rng.uniform(.55, 1); cx = x + rng.uniform(-.25, .25) * w; cy = y + (i - (rows - 1) / 2) * h * 1.02
        r = skia.Path(); r.addRoundRect(skia.Rect.MakeXYWH(cx - l / 2, cy - h / 2, l, h), h / 2, h / 2)
        a, b = (v, 0) if rng.random() < .5 else (0, v)
        s.fill(r, ch, v, (cx - l / 2, cy, a, cx + l / 2, cy, b), False)

def curl(s, x, y, r, a, turns=1.35, w=5, side=1, ch=GOLD, v=1.0):
    pts = []
    for i in range(48):
        u = i / 47; q = r * (1 - u) ** .9 + r * .07; t = a + side * u * turns * 2 * math.pi
        pts.append((x + q * math.cos(t), y + q * math.sin(t)))
    s.brush(pts, taper(w, .05, .3), ch, v)

def pine_spray(s, x, y, r, a, ch=GOLD, v=1.0, spread=2.5, n=23):
    """A fan of needles."""
    for i in range(n):
        t = a - spread / 2 + spread * i / (n - 1); l = r * (.88 + .12 * math.cos((i / (n - 1) - .5) * 2.4))
        s.brush([(x, y), (x + math.sin(t) * l, y - math.cos(t) * l)], lambda u: r * .030 * (1 - u * .75), ch, v)
    s.dot(x, y, r * .07, ch, v)

def branch(s, pts, w, ch=GOLD, v=1.0, rng=None):
    q = smooth(pts, 14); rng = rng or random.Random(1)
    j = [rng.uniform(-.18, .18) for _ in range(len(q) + 1)]
    s.brush(q, lambda t: w * (1 - .75 * t) * (1 + j[int(t * (len(q) - 1))]), ch, v)
    # light scratches along the bark
    for k in (-.22, .18):
        o = [(x + k * w * (1 - .7 * i / len(q)), y + k * w * .6 * (1 - .7 * i / len(q))) for i, (x, y) in enumerate(q)]
        for i in range(0, len(o) - 6, 9): s.brush(o[i:i + 6], w * .035, ch, 0.12, None, False)
    return q

def wave_lines(s, x0, x1, y, amp, long, n, gap, w=3.2, phase=0, ch=GOLD, v=1.0):
    for i in range(n):
        k = 1 - i / n
        pts = [(x, y + i * gap + amp * k * math.sin(x / long * 2 * math.pi + phase + .22 * i) + amp * .3 * math.sin(x / long * 4 * math.pi + phase * 2)) for x in np.linspace(x0, x1, 90)]
        s.brush(pts, w * (.55 + .45 * k), ch, v * (.45 + .55 * k), None, False)

def crackle(shell, seed=5, cell=26):
    """Shell is laid in small pieces: dark joints between them."""
    from scipy.spatial import cKDTree
    h, w = shell.shape; r = np.random.default_rng(seed); n = int(w * h / cell / cell)
    if not shell.any(): return shell
    ys, xs = np.nonzero(shell > 8)
    t = cKDTree(np.stack([r.uniform(0, w, n), r.uniform(0, h, n)], 1)); d, _ = t.query(np.stack([xs, ys], 1), k=2)
    k = np.clip((d[:, 1] - d[:, 0]) / 1.6, 0.0, 1)
    o = shell.astype(np.float32).copy(); o[ys, xs] *= 0.25 + 0.75 * k
    return o.astype(np.uint8)
