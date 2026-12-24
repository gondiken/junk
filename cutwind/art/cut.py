"""Everything cut out of paper: kites, creatures, spools, signs. The pictures hold no colour, only how the paper was cut and how the
light falls on it; the game lays marbled sheets into them. Red: light (half is plain). Green: the bare white rim and white paper.
Blue: a second paper glued on. Alpha: the cut shape. Usage: cut.py <assets folder>"""
import sys, math
import numpy as np
import skia
from scipy.ndimage import gaussian_filter, distance_transform_edt

rng = np.random.default_rng(4)
SS = 2


def spline(pts, closed=True):
    """A smooth path through points; a point with a third value is a corner."""
    p = skia.Path(); n = len(pts)
    P = lambda i: np.array(pts[i % n if closed else min(max(i, 0), n - 1)][:2], float)
    C = lambda i: len(pts[i % n]) > 2
    p.moveTo(*P(0))
    for i in range(n if closed else n - 1):
        a, b, c, d = P(i - 1), P(i), P(i + 1), P(i + 2)
        t1 = np.zeros(2) if C(i) else (c - a) / 6
        t2 = np.zeros(2) if C((i + 1) % n) else (d - b) / 6
        if C(i): t1 = (c - b) / 8
        if C((i + 1) % n): t2 = (c - b) / 8
        p.cubicTo(*(b + t1), *(c - t2), *c)
    if closed: p.close()
    return p


def oval(x, y, rx, ry=None, turn=0):
    p = skia.Path(); p.addOval(skia.Rect.MakeLTRB(-rx, -(ry or rx), rx, ry or rx))
    p.transform(skia.Matrix().setRotate(turn)); p.offset(x, y); return p


def poly(*pts):
    p = skia.Path(); p.addPoly([skia.Point(*q) for q in pts], True); return p


def cat(*paths):
    o = paths[0]
    for p in paths[1:]: o = skia.Op(o, p, skia.kUnion_PathOp)
    return o


def less(a, b): return skia.Op(a, b, skia.kDifference_PathOp)


def mask(w, h, path, stroke=None, k=SS):
    s = skia.Surface(w * k, h * k)
    with s as c:
        c.clear(0); c.scale(k, k)
        q = skia.Paint(AntiAlias=True, Color=0xffffffff)
        if stroke: q.setStyle(skia.Paint.kStroke_Style); q.setStrokeWidth(stroke); q.setStrokeCap(skia.Paint.kRound_Cap); q.setStrokeJoin(skia.Paint.kRound_Join)
        c.drawPath(path, q)
    a = np.array(s.makeImageSnapshot().toarray())[..., 3].astype(np.float32) / 255
    return a.reshape(h, k, w, k).mean((1, 3)) if k > 1 else a


def noise(h, w, s):
    n = gaussian_filter(rng.normal(0, 1, (h, w)), s, mode='wrap'); return n / n.std()


def lit(height):
    """Light from the upper left on a gentle relief."""
    gy, gx = np.gradient(height); return -(gx + gy)


def bevel(m):
    e = lit(gaussian_filter(m, 1.1)); return np.clip(e, -.35, .5) * -1


class Cut:
    """One piece: a shape, papers glued on it, and lines drawn or creased into it."""
    def __init__(self, w, h, shape, rim=3.0, crumple=.05):
        self.w, self.h = w, h
        self.a = mask(w, h, shape)
        self.white = np.zeros((h, w), np.float32); self.second = np.zeros((h, w), np.float32)
        self.light = 1 + crumple * lit(noise(h, w, 9) * 9) * .5 + .015 * noise(h, w, .7)
        d = distance_transform_edt(self.a > .5)
        if rim: self.white = np.clip(rim + .7 - d, 0, 1) * (self.a > 0)
        self.light += .9 * -bevel(self.a) * .35

    def glue(self, shape, white=False, keep=True, shadow=.28):
        m = mask(self.w, self.h, shape)
        if keep: m = m * np.clip(1 - self.white, 0, 1) if not white else m * self.a
        s = np.roll(gaussian_filter(m, 3), (3, 2), (0, 1)) * (1 - m)
        self.light *= 1 - shadow * s
        self.light += -bevel(m) * .3
        t = self.white if white else self.second; o = self.second if white else self.white
        t[:] = t * (1 - m) + m; o *= 1 - m
        return self

    def ink(self, shape, stroke=None, dark=.85):
        """Soot: eyes, beaks, whiskers."""
        m = mask(self.w, self.h, shape, stroke); self.light *= 1 - dark * m; return self

    def spar(self, shape, stroke=5):
        """A bamboo spar behind the paper: a shadow through it with a lit edge."""
        m = gaussian_filter(mask(self.w, self.h, shape, stroke), .8)
        self.light *= 1 - .30 * m
        self.light += .10 * np.roll(m, (-3, -3), (0, 1)) - .04 * gaussian_filter(m, 6)
        return self

    def crease(self, shape, deep=.16):
        m = mask(self.w, self.h, shape, 2.2)
        self.light += deep * (np.roll(m, (1, 1), (0, 1)) * .8 - m); return self

    def swell(self, amount=.12, s=26):
        """The paper bellies out in the wind."""
        self.light += amount * 6 * lit(gaussian_filter(self.a, s) * s / 6) * -1; return self

    def pixels(self):
        a = np.clip(self.a, 0, 1)
        o = np.stack([np.clip(self.light * .5, 0, 1), np.clip(self.white, 0, 1), np.clip(self.second, 0, 1), a], -1)
        # Outside the cut the values run on, so that small pictures have clean edges.
        idx = distance_transform_edt(a < .5, return_distances=False, return_indices=True)
        o[..., :3] = o[idx[0], idx[1], :3]
        return (o * 255 + .5).astype(np.uint8)


ALL = {}


def add(name, cut, ax=.5, ay=.5): ALL[name] = (cut.pixels(), ax, ay)


def mirror(pts, w): return pts + [((w - p[0]),) + tuple(p[1:]) for p in reversed(pts)]


# ---- Kites, nose up, the line tied at the middle ------------------------------------------------------------------------------------

def line(*pts): return spline(list(pts), False)


def kites():
    W, H = 420, 400
    m = W / 2
    # 0 the diamond of the rooftops, with its little fan tail
    body = spline(mirror([(m, 14, 1), (m - 100, 95), (14, 176, 1), (m - 105, 262), (m - 14, 338, 1), (m - 52, 388, 1)], W))
    k = Cut(W, H, body, 5).swell()
    k.glue(cat(poly((m, 60), (m - 62, 150), (m, 240), (m + 62, 150))))
    k.glue(poly((m - 14, 338), (m + 14, 338), (m + 50, 386), (m - 50, 386)))
    add('kite0', k.spar(line((m, 16), (m, 340)), 6).spar(line((20, 178), (m - 100, 118), (m, 98), (m + 100, 118), (W - 20, 178))), .5, .45)
    # 1 the swallow
    body = spline(mirror([(m, 18, 1), (m - 30, 62), (m - 80, 84), (12, 150, 1), (m - 105, 172), (m - 46, 196), (m - 60, 270), (m - 92, 384, 1), (m - 30, 300), (m, 268, 1)], W))
    k = Cut(W, H, body, 5).swell()
    k.glue(cat(spline([(m - 48, 98), (30, 150, 1), (m - 100, 160), (m - 52, 168)]), spline([(m + 48, 98), (W - 30, 150, 1), (m + 100, 160), (m + 52, 168)])))
    k.glue(spline([(m, 175, 1), (m - 26, 215), (m, 256, 1), (m + 26, 215)]))
    add('kite1', k.spar(line((m, 20), (m, 266))).spar(line((16, 150), (m - 90, 96), (m, 82), (m + 90, 96), (W - 16, 150))), .5, .40)
    # 2 the broad six-sided one
    body = poly((m, 12), (W - 42, 92), (W - 42, 300), (m, 388), (42, 300), (42, 92))
    k = Cut(W, H, body, 6).swell()
    k.glue(less(poly((m, 42), (W - 72, 112), (W - 72, 282), (m, 356), (72, 282), (72, 112)), poly((m, 92), (W - 116, 142), (W - 116, 256), (m, 308), (116, 256), (116, 142))))
    k.glue(oval(m, 200, 44))
    add('kite2', k.spar(line((m, 14), (m, 386)), 7).spar(line((44, 94), (m, 84), (W - 44, 94))).spar(line((44, 298), (m, 290), (W - 44, 298))), .5, .47)
    # 3 the square on its point with paper fringes
    body = poly((m, 14), (W - 16, 196), (m, 380), (16, 196))
    k = Cut(W, H, body, 5).swell()
    for y in (0, 1): k.glue(poly((58, 214), (m, 352), (W - 58, 214), (W - 104, 214), (m, 300), (104, 214)) if y == 0 else poly((m, 40), (m + 74, 106), (m, 128), (m - 74, 106)))
    for s in (-1, 1):
        for j in range(4): k.crease(line((m + s * (188 - j * 9), 180 + j * 14), (m + s * (170 - j * 9), 196 + j * 10)))
    add('kite3', k.spar(line((m, 16), (m, 378)), 6).spar(line((20, 196), (m - 95, 176), (m, 170), (m + 95, 176), (W - 20, 196))), .5, .47)
    # 4 the moth
    body = spline(mirror([(m, 40, 1), (m - 34, 78), (m - 110, 34), (10, 60, 1), (26, 150), (70, 214, 1), (48, 290), (90, 356), (m - 44, 316), (m - 12, 250), (m, 300)], W))
    k = Cut(W, H, body, 5).swell()
    for s in (-1, 1):
        k.glue(oval(m + s * 118, 124, 40, 34)); k.glue(oval(m + s * 118, 124, 18), True)
        k.glue(oval(m + s * 92, 276, 28, 34, s * 24))
        for j in range(3): k.crease(line((m + s * 20, 120 + j * 18), (m + s * (90 - j * 6), 190 + j * 40)))
    add('kite4', k.spar(line((m, 42), (m, 298)), 9).spar(line((16, 66), (m - 80, 96), (m, 104), (m + 80, 96), (W - 16, 66))), .5, .40)
    # 5 the ray, long tailed
    body = spline(mirror([(m, 26), (m - 48, 44), (m - 118, 100), (8, 214, 1), (m - 112, 226), (m - 44, 286), (m - 12, 330), (m - 5, 398, 1)], W))
    k = Cut(W, H, body, 5).swell()
    k.glue(spline(mirror([(m, 120, 1), (m - 50, 150), (52, 204, 1), (m - 84, 206), (m, 262, 1)], W)))
    for s in (-1, 1): k.glue(spline([(m + s * 14, 34), (m + s * 40, 20), (m + s * 44, 62), (m + s * 20, 66)]), True)
    add('kite5', k.spar(line((m, 30), (m, 350)), 6).spar(line((16, 212), (m - 80, 120), (m, 98), (m + 80, 120), (W - 16, 212))), .5, .43)
    # 6 the shield with a hole
    body = less(spline(mirror([(m, 16), (m - 120, 22), (62, 30, 1), (56, 200), (66, 372, 1), (m - 100, 384), (m, 386)], W)), oval(m, 200, 46))
    k = Cut(W, H, body, 6).swell()
    k.glue(spline([(72, 42, 1), (m, 34), (W - 72, 42, 1), (W - 68, 104), (m, 128), (68, 104)]))
    k.glue(less(oval(m, 200, 74), oval(m, 200, 58)))
    for s in (-1, 1): k.glue(poly((m + s * 60, 290), (m + s * 128, 300), (m + s * 126, 368), (m + s * 40, 372)))
    add('kite6', k.spar(line((68, 36), (W - 68, 368))).spar(line((W - 68, 36), (68, 368))).spar(line((60, 200), (W - 60, 200))), .5, .47)
    # 7 the moon: a drop with a crescent below
    moon = less(oval(m, 226, 150), oval(m, 176, 142))
    body = cat(spline(mirror([(m, 10, 1), (m - 64, 84), (30, 176, 1), (m - 118, 236), (m - 50, 262), (m - 20, 330)], W)), moon, poly((m - 20, 300), (m + 20, 300), (m + 34, 392), (m - 34, 392)))
    k = Cut(W, H, body, 5).swell()
    k.glue(less(oval(m, 224, 134), oval(m, 170, 134))); k.glue(oval(m, 168, 42)); k.glue(oval(m + 13, 160, 32), True)
    add('kite7', k.spar(line((m, 14), (m, 380)), 6).spar(line((38, 176), (m - 90, 122), (m, 104), (m + 90, 122), (W - 38, 176))), .5, .44)


# ---- Small things ----------------------------------------------------------------------------------------------------------------------

def small():
    add('eye', Cut(96, 96, oval(48, 48, 40), 0, .02).glue(oval(48, 48, 40), True))
    p = Cut(64, 64, oval(32, 32, 26), 0, 0); p.ink(oval(32, 32, 30)); p.glue(oval(23, 22, 7), True, shadow=0); add('pupil', p)
    add('disc', Cut(128, 128, oval(64, 64, 56), 4))
    add('bow', Cut(120, 80, spline([(60, 32), (18, 8, 1), (10, 40), (18, 72, 1), (60, 48), (102, 72, 1), (110, 40), (102, 8, 1)]), 3).glue(oval(60, 40, 11, 13)).crease(line((52, 40), (22, 24))).crease(line((68, 40), (98, 24))).crease(line((52, 42), (22, 58))).crease(line((68, 42), (98, 58))))
    add('scrap', Cut(60, 60, poly((8, 14), (40, 6), (54, 34), (24, 54)), 2.5))
    add('drop', Cut(64, 64, spline([(32, 4, 1), (14, 36), (32, 58), (50, 36)]), 0, .02))
    # A spool seen from its side, wound with line.
    s = Cut(200, 200, cat(oval(100, 100, 78), *[oval(100 + 84 * math.cos(a), 100 + 84 * math.sin(a), 13) for a in np.arange(6) * math.pi / 3]), 3)
    s.glue(oval(100, 100, 56))
    for r in range(20, 55, 5): s.crease(oval(100, 100, r), .22)
    s.glue(oval(100, 100, 17), True); s.ink(oval(100, 100, 6)); add('spool', s)
    add('post', Cut(120, 150, poly((44, 8), (76, 8), (104, 144), (16, 144)), 3).glue(poly((38, 96), (82, 96), (88, 116), (32, 116))))
    # The hand that shows the first pull.
    hand = cat(spline([(62, 10), (44, 22), (46, 90), (40, 112), (22, 96), (10, 104), (22, 136), (48, 176), (60, 212, 1), (128, 212, 1), (140, 170), (146, 118), (132, 104), (118, 108), (112, 98), (98, 98), (90, 90), (80, 90), (80, 22)]))
    add('hand', Cut(156, 220, hand, 4).glue(spline([(62, 16), (53, 24), (54, 38), (72, 38), (72, 24)]), True).crease(line((98, 104), (99, 138))).crease(line((118, 112), (118, 142))).crease(line((82, 94), (82, 128))), .4, .05)
    # Where lines saw: a burst in the colour of the line that cuts; and a sliver of glass.
    burst = [(80 + r * math.cos(a), 80 + r * math.sin(a)) for i in range(18) for a, r in [(i * math.pi / 9 + .1, (72 if i % 4 == 0 else 58) if i % 2 == 0 else 30)]]
    add('burst', Cut(160, 160, poly(*burst), 7, .04))
    add('sliver', Cut(48, 48, poly((4, 40), (24, 4), (44, 40)), 4, .02))
    # Marks for the signs, cut out of white paper.
    B = 160
    def sign(n, *paths):
        add(n, Cut(B, B, cat(*paths), 0, .03).glue(cat(*paths), True, shadow=0))
    sign('back', poly((20, 80), (84, 24), (84, 58), (140, 58), (140, 102), (84, 102), (84, 136)))
    sign('next', poly((140, 80), (76, 24), (76, 58), (20, 58), (20, 102), (76, 102), (76, 136)))
    horn = spline([(22, 62, 1), (56, 60), (104, 22, 1), (104, 138, 1), (56, 100), (22, 98, 1)])
    sign('sound', horn, spline([(118, 52, 1), (142, 80), (118, 108, 1), (128, 80)]))
    sign('hush', horn)
    note = cat(oval(48, 118, 24, 19, -20), poly((62, 118), (62, 30), (74, 30), (74, 118)), spline([(62, 24, 1), (98, 36), (124, 72, 1), (98, 62), (66, 62, 1)]))
    sign('tune', note)
    sign('quiet', less(note, poly((10, 40), (24, 26), (150, 130), (136, 144))), )
    kite = cat(poly((80, 8), (128, 60), (80, 118), (32, 60)), spline([(76, 116, 1), (60, 134), (92, 146), (78, 158, 1), (100, 146), (76, 132), (84, 116, 1)]))
    sign('shed', less(kite, cat(poly((77, 20), (83, 20), (83, 106), (77, 106)), poly((44, 58), (116, 58), (116, 63), (44, 63)))))
    for n in range(3):
        gust = [spline([(16, 48 + 34 * j - 17 * n + 17 * 1.0, 1), (60, 32 + 34 * j - 17 * n + 17), (100, 54 + 34 * j - 17 * n + 17), (144, 38 + 34 * j - 17 * n + 17, 1), (100, 68 + 34 * j - 17 * n + 17), (60, 48 + 34 * j - 17 * n + 17)]) for j in range(n + 1)]
        sign('wind%d' % n, *gust)
    sign('two', poly((46, 14), (84, 58), (46, 106), (8, 58)), poly((114, 54), (152, 98), (114, 146), (76, 98)))
    sign('still', poly((44, 26), (70, 26), (70, 134), (44, 134)), poly((92, 26), (118, 26), (118, 134), (92, 134)))
    sign('tick', spline([(20, 84, 1), (36, 74), (64, 108, 1), (124, 24, 1), (140, 34), (68, 140, 1)]))
    gear = cat(oval(80, 80, 44), *[oval(80 + 48 * math.cos(a), 80 + 48 * math.sin(a), 14) for a in np.arange(8) * math.pi / 4])
    sign('gear', less(gear, oval(80, 80, 20)))
    ring = less(less(oval(80, 84, 58), oval(80, 84, 36)), poly((80, 84), (92, 0), (180, 10), (150, 74)))
    sign('again', ring, poly((78, 4), (78, 70), (124, 34)))
    loop = cat(less(oval(48, 80, 36, 30), oval(48, 80, 19, 14)), less(oval(112, 80, 36, 30), oval(112, 80, 19, 14)))
    sign('long', loop)
    add('sign', Cut(200, 200, spline([(20, 26, 1), (100, 16), (182, 24, 1), (186, 100), (178, 180, 1), (100, 186), (24, 178, 1), (14, 100)]), 6))
    add('lock', Cut(120, 120, spline([(12, 60, 1), (60, 12, 1), (108, 60, 1), (60, 108, 1)]), 4))
    # A twist of line, and the same with glass on it. The picture runs on at both ends.
    n = 128; y, x = np.mgrid[0:32, 0:n]; v = (y - 15.5) / 11
    for name, ply, tw in (('thread', 2, 4), ('glass', 3, 4)):
        a = np.clip((1 - np.abs(v)) * 11 + .5, 0, 1); t = (x / n * tw + v * .33) % 1
        l = np.sqrt(np.clip(1 - v * v, 0, 1)) * (.62 + .5 * np.sin(np.pi * t) ** .6) * (1.08 - .22 * v)
        g = np.zeros_like(l)
        if name == 'glass':
            for _ in range(70):
                gx, gy = rng.integers(0, n), rng.integers(7, 25); g[gy, gx] = 1; g[gy, (gx + 1) % n] = .7
            l += g * .7
        ALL[name] = ((np.stack([np.clip(l * .5, 0, 1), g, 0 * l, a], -1) * 255).astype(np.uint8), 0, .5)


def title():
    f = skia.Font(skia.Typeface.MakeFromFile('art/rakkas.ttf'), 330)
    p, W, H, k = None, 0, 654, 0
    for line, x, y in (('Last Kite', 26, 280), ('Flying', 330, 540)):
        for ch in line:
            n = f.textToGlyphs(ch)[0]; g = f.getPath(n)
            if g and ch != ' ':
                q = skia.Path(g); q.transform(skia.Matrix().setRotate([-5, 3, -3, 4, -2, 3, -4][k % 7])); q.offset(x, y + [6, -8, 4, 8, -6, 4, -4][k % 7]); k += 1
                p = q if p is None else cat(p, q)
            x += f.getWidths([n])[0] * (0.7 if ch == ' ' else 1) + 2
        W = max(W, int(x + 30))
    q = skia.Paint(); q.setStyle(skia.Paint.kStroke_Style); q.setStrokeWidth(17); q.setStrokeJoin(skia.Paint.kMiter_Join)
    fat = skia.Path(); skia.PathUtils.FillPathWithPaint(p, q, fat) if hasattr(skia, 'PathUtils') else q.getFillPath(p, fat); p = cat(p, fat)
    add('title', Cut(W, H, p, 6, .04))


WORDS = dict(fly='Drag to fly', cross='Cross their line', pull='Pull fast!', bare='Color cuts pale', guard='Guard your pale',
             cut='Cut!', lost='Line lost!', more='One more!', last='Last kite!', win='You win!', lose='They win', left='One left!', best='Winner!')


def words():
    """The few words of the first matches, cut like the title."""
    f = skia.Font(skia.Typeface.MakeFromFile('art/rakkas.ttf'), 104)
    f.setSubpixel(True)
    for n, t in WORDS.items():
        paths, x = [], 14
        for i, ch in enumerate(t):
            g = f.textToGlyphs(ch)[0]; q = f.getPath(g)
            if q and ch != ' ':
                q = skia.Path(q); q.transform(skia.Matrix().setRotate([-2.5, 2, -1.5, 3, -2][i % 5])); q.offset(x, 94 + [2, -2, 1, 3, -2, 1][i % 6]); paths.append(q)
            x += f.getWidths([g])[0] + 5
        p = cat(*paths); q = skia.Paint(); q.setStyle(skia.Paint.kStroke_Style); q.setStrokeWidth(17); q.setStrokeJoin(skia.Paint.kRound_Join)
        fat = skia.Path(); skia.PathUtils.FillPathWithPaint(p, q, fat) if hasattr(skia, 'PathUtils') else q.getFillPath(p, fat)
        # Coloured letters glued on a white strip that follows them.
        c = Cut(int(x + 14), 132, cat(p, fat), 0, .03); c.white[:] = 1; add('say.' + n, c.glue(p, keep=False, shadow=.2))


if __name__ == '__main__':
    import beasts
    kites(); small(); title(); words(); beasts.beasts(sys.modules['__main__'])
    # Shelves, tallest first; each piece goes on the first shelf with room.
    S, T, G = 2048, 3072, 6
    sheet = np.zeros((T, S, 4), np.uint8); shelves = []; out = []; top = G
    for n, (im, ax, ay) in sorted(ALL.items(), key=lambda t: -t[1][0].shape[0]):
        h, w = im.shape[:2]
        for s in shelves:
            if s[0] + w + G <= S and h <= s[2]: break
        else:
            s = [G, top, h]; shelves.append(s); top += h + G
        x, y = s[0], s[1]; s[0] += w + G
        if y + h > T: print('the sheet is full at', n, y + h); continue
        e = np.pad(im, ((3, 3), (3, 3), (0, 0)), 'edge')
        if n not in ('thread', 'glass'): e[..., 3] = np.pad(im[..., 3], 3)
        sheet[y - 3:y + h + 3, x - 3:x + w + 3] = e
        out.append('%s %d %d %d %d %.3f %.3f' % (n, x, y, w, h, ax, ay))
    print('used to', top)
    from PIL import Image
    Image.fromarray(sheet).save(sys.argv[1] + '/cuts.png')
    open(sys.argv[1] + '/cuts.txt', 'w').write('\n'.join(out) + '\n')
