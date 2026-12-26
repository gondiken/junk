"""Cuts and dyes thin hide the way shadow puppets are made: an outline, dyes that pool at the edges, pierced holes, scorched lines.

A Part is drawn in its own units (x right, y down, 0,0 at the joint) and comes out as the light that passes through it.
"""
import math
import numpy as np
import cv2
import skia
from scipy import ndimage

cv2.setNumThreads(1)

SS = 3
HIDE = (252, 232, 188)
LIGHT = (255, 250, 226)
INK = (38, 20, 18)


def smooth(pts, closed=True, tension=0.5):
    """A curve through points; a point with a third value is a corner."""
    n = len(pts); p = skia.Path(); P = lambda i: pts[i % n] if closed else pts[max(0, min(n - 1, i))]
    p.moveTo(P(0)[0], P(0)[1])
    for i in range(n if closed else n - 1):
        a, b, c, d = P(i - 1), P(i), P(i + 1), P(i + 2)
        k = tension / 3 * 2
        t1 = (0, 0) if len(b) > 2 else ((c[0] - a[0]) * k / 2, (c[1] - a[1]) * k / 2)
        t2 = (0, 0) if len(c) > 2 else ((d[0] - b[0]) * k / 2, (d[1] - b[1]) * k / 2)
        p.cubicTo(b[0] + t1[0], b[1] + t1[1], c[0] - t2[0], c[1] - t2[1], c[0], c[1])
    if closed: p.close()
    return p


def poly(*pts):
    p = skia.Path(); p.moveTo(*pts[0])
    for q in pts[1:]: p.lineTo(*q)
    p.close(); return p


def oval(x, y, rx, ry=None, turn=0):
    p = skia.Path(); ry = rx if ry is None else ry; p.addOval(skia.Rect.MakeXYWH(-rx, -ry, 2 * rx, 2 * ry))
    return place(p, x, y, turn)


def place(p, x, y, turn=0, k=1, flip=1):
    m = skia.Matrix(); m.preTranslate(x, y); m.preRotate(math.degrees(turn)); m.preScale(k * flip, k); q = skia.Path(); p.transform(m, q); return q


def leaf(l, w):
    """A pointed leaf along x from 0."""
    p = skia.Path(); p.moveTo(0, 0); p.quadTo(l * .45, -w, l, 0); p.quadTo(l * .45, w, 0, 0); p.close(); return p


def comma(l, w, bend=.35):
    """A knife's cut: thick at one end, bent, pointed at the other."""
    p = skia.Path(); p.moveTo(0, -w / 2); p.quadTo(l * .5, -w * .9 - l * bend, l, -l * bend * .2); p.quadTo(l * .5, w * .2 - l * bend * .55, 0, w / 2)
    p.quadTo(-w * .5, 0, 0, -w / 2); p.close(); return p


def crescent(r, w, a0=-1.2, a1=1.2):
    p = skia.Path(); n = 12
    o = [(r * math.cos(a0 + (a1 - a0) * i / n), r * math.sin(a0 + (a1 - a0) * i / n)) for i in range(n + 1)]
    q = [((r - w * math.sin(math.pi * i / n)) * math.cos(a0 + (a1 - a0) * i / n), (r - w * math.sin(math.pi * i / n)) * math.sin(a0 + (a1 - a0) * i / n)) for i in range(n, -1, -1)]
    return poly(*(o + q))


def noise(h, w, cell, seed, octaves=3):
    r = np.random.RandomState(seed); out = np.zeros((h, w), np.float32); amp = 1; tot = 0
    for o in range(octaves):
        c = max(2, cell / 2 ** o); g = r.rand(int(h / c) + 4, int(w / c) + 4).astype(np.float32)
        out += amp * cv2.resize(g, (int(g.shape[1] * c), int(g.shape[0] * c)), interpolation=cv2.INTER_CUBIC)[:h, :w]; tot += amp; amp *= .5
    return out / tot


class Part:
    """One piece of hide. scale: pixels in one unit."""
    def __init__(self, name, box, scale=256, seed=None):
        self.name = name; self.box = box; self.scale = scale
        self.seed = seed if seed is not None else sum(ord(c) * (i + 3) for i, c in enumerate(name)) % 99991
        x0, y0, x1, y1 = box; self.w = int(math.ceil((x1 - x0) * scale)) + 8; self.h = int(math.ceil((y1 - y0) * scale)) + 8
        self.pivot = (4 - x0 * scale, 4 - y0 * scale)
        self.shape = skia.Path(); self.dyes = []; self.cuts = []; self.inks = []; self.late = []
        self.base = HIDE; self.pool = .55; self.rim = 1.0; self.mottle = .16; self.opaque = .97

    def body(self, *paths):
        for p in paths: self.shape = skia.Op(self.shape, p, skia.PathOp.kUnion_PathOp) if not self.shape.isEmpty() else p
        return self
    def dye(self, path, colour, blur=.012, strength=1.0): self.dyes.append((path, colour, blur, strength)); return self
    def cut(self, *paths): self.cuts += paths; return self
    def ink(self, path, width=.012, fill=False, colour=INK): self.inks.append((path, width, fill, colour)); return self
    def over(self, path, colour=INK): self.late.append((path, colour)); return self
    def fits(self, path, room=.012):
        """Is a cut wholly inside the piece?"""
        b = path.getBounds(); s = self.shape
        return all(s.contains(x, y) for x, y in [(b.left() - room, b.top() - room), (b.right() + room, b.top() - room), (b.left() - room, b.bottom() + room), (b.right() + room, b.bottom() + room)])

    def _mask(self, draw):
        W, H = self.w * SS, self.h * SS; s = skia.Surface.MakeRasterN32Premul(W, H); c = s.getCanvas()
        c.translate(self.pivot[0] * SS, self.pivot[1] * SS); c.scale(self.scale * SS, self.scale * SS); draw(c)
        return s.makeImageSnapshot().toarray(colorType=skia.kRGBA_8888_ColorType)[..., 3].astype(np.float32) / 255

    def render(self):
        W, H = self.w * SS, self.h * SS; px = self.scale * SS
        fill = skia.Paint(AntiAlias=True, Color=skia.ColorBLACK)
        # A hand-held knife wavers.
        n1, n2 = noise(H, W, 26 * SS, self.seed), noise(H, W, 26 * SS, self.seed + 1); yy, xx = np.mgrid[0:H, 0:W].astype(np.float32)
        my, mx = yy + (n1 - .5) * 3.2 * SS, xx + (n2 - .5) * 3.2 * SS
        warp = lambda m: cv2.remap(m, mx, my, cv2.INTER_LINEAR)
        soft = lambda m, b: cv2.GaussianBlur(m, (0, 0), b * px)
        a = warp(self._mask(lambda c: c.drawPath(self.shape, fill)))
        img = np.ones((H, W, 3), np.float32) * (np.array(self.base, np.float32) / 255)
        for path, col, blur, k in self.dyes:
            m = warp(self._mask(lambda c: c.drawPath(path, fill)))
            if blur: m = soft(m, blur)
            m = (m * k)[..., None]; img = img * (1 - m) + (np.array(col, np.float32) / 255) * m
        # The hide itself: cloudy, with a few veins.
        cloud = noise(H, W, 40 * SS, self.seed + 5, 4); vein = 1 - np.abs(noise(H, W, 60 * SS, self.seed + 6, 3) - .5) * 14
        img *= (1 - self.mottle * 1.6 * (cloud - .35)[..., None]) * (1 - .06 * (self.mottle > 0) * np.clip(vein, 0, 1)[..., None])
        hole = np.zeros((H, W), np.float32)
        if self.cuts:
            def d(c):
                for p in self.cuts: c.drawPath(p, fill)
            hole = warp(self._mask(d)) * a
        # Dye gathers along every edge, and the knife leaves it darker still.
        solid = a * (1 - hole); inside = cv2.distanceTransform((solid > .5).astype(np.uint8), cv2.DIST_L2, 5) / px
        pool = np.exp(-inside / .03) * self.pool; edge = np.clip(1 - inside / (.0095 * self.rim), 0, 1) if self.rim else 0
        img = img ** (1 + pool[..., None] * 1.3)
        img *= 1 - .22 * pool[..., None]
        ink3 = np.array(INK, np.float32) / 255
        if self.rim: img = img * (1 - .86 * edge[..., None]) + ink3 * .86 * edge[..., None]
        for path, width, filled, col in self.inks:
            p = skia.Paint(AntiAlias=True, Color=skia.ColorBLACK, Style=skia.Paint.kFill_Style if filled else skia.Paint.kStroke_Style, StrokeWidth=width, StrokeCap=skia.Paint.kRound_Cap, StrokeJoin=skia.Paint.kRound_Join)
            m = (warp(self._mask(lambda c: c.drawPath(path, p))) * .93)[..., None]; img = img * (1 - m) + (np.array(col, np.float32) / 255) * m
        lit = np.array(LIGHT, np.float32) / 255
        glow = soft(hole, .012)[..., None] * .55
        img = 1 - (1 - np.clip(img, 0, 1)) * (1 - glow * lit * .5)
        img = img * (1 - hole[..., None]) + lit * hole[..., None]
        for path, col in self.late:
            m = warp(self._mask(lambda c: c.drawPath(path, fill)))[..., None]; img = img * (1 - m) + (np.array(col, np.float32) / 255) * m
        out = np.dstack([np.clip(img, 0, 1) * a[..., None], a * self.opaque]) .reshape(self.h, SS, self.w, SS, 4).mean((1, 3))
        al = out[..., 3:4]; out[..., :3] = np.where(al > 1e-4, out[..., :3] / np.maximum(al / self.opaque, 1e-4), 0)
        return (np.clip(out, 0, 1) * 255 + .5).astype(np.uint8)


_todo = []


def _one(i): return _todo[i].render()


def render_all(parts):
    """Renders every piece on all cores; the pieces reach the workers by fork."""
    import multiprocessing as mp
    global _todo
    _todo = [p for p in parts if not hasattr(p, 'img')]
    if _todo:
        with mp.get_context('fork').Pool(mp.cpu_count()) as w:
            for p, i in zip(_todo, w.map(_one, range(len(_todo)), 2)): p.img = i
    return parts
