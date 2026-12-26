"""Ink on paper: loose pen lines, wet grey washes, and one colour. Everything in the game is drawn with these."""
import numpy as np, skia
from scipy import ndimage as nd

PAPER = np.array([243, 238, 226], np.float32) / 255
# How strongly ink takes away red, green and blue: a blue-black that turns a little warm where it is thin.
INK = np.array([1.06, 1.0, 0.90], np.float32)
YELLOW = np.array([0.0, 0.26, 1.9], np.float32)
BLUE = np.array([1.5, 0.62, 0.12], np.float32)

def _tile(n, s, seed):
    r = np.random.default_rng(seed).standard_normal((n, n)).astype(np.float32)
    r = nd.gaussian_filter(r, s, mode='wrap'); return (r - r.mean()) / r.std()
N = 1024
GRAIN = _tile(N, 0.8, 1) * .6 + _tile(N, 1.8, 2) * .5
FINE = _tile(N, 2.2, 3)
MID = _tile(N, 9, 4)
LOW = _tile(N, 46, 5) * .75 + _tile(N, 18, 6) * .35

def noise(t, y, x, h, w, step=1.0):
    """A crop of a tile starting anywhere; step below 1 enlarges it."""
    if step == 1.0:
        return t[np.ix_((np.arange(h) + y) % N, (np.arange(w) + x) % N)]
    ys, xs = (np.arange(h) * step + y) % N, (np.arange(w) * step + x) % N
    y0, x0 = ys.astype(int), xs.astype(int); fy, fx = (ys - y0)[:, None].astype(np.float32), (xs - x0)[None].astype(np.float32)
    y1, x1 = (y0 + 1) % N, (x0 + 1) % N
    return (t[np.ix_(y0, x0)] * (1 - fx) + t[np.ix_(y0, x1)] * fx) * (1 - fy) + (t[np.ix_(y1, x0)] * (1 - fx) + t[np.ix_(y1, x1)] * fx) * fy

def curve(p, closed=False, n=10):
    """A smooth line through the points."""
    p = np.asarray(p, float)
    if len(p) < 3 and not closed: return np.linspace(p[0], p[-1], n + 1)
    q = np.vstack([p[-1], p, p[0], p[1]]) if closed else np.vstack([2 * p[0] - p[1], p, 2 * p[-1] - p[-2]])
    t = np.linspace(0, 1, n, endpoint=False)[:, None]; o = []
    for i in range(1, len(q) - 2):
        a, b, c, d = q[i - 1:i + 3]
        o.append(.5 * (2 * b + (c - a) * t + (2 * a - 5 * b + 4 * c - d) * t * t + (3 * b - a - 3 * c + d) * t ** 3))
    if not closed: o.append(q[-2:-1])
    return np.vstack(o)

def poly(pts):
    p = skia.Path(); p.addPoly([skia.Point(float(x), float(y)) for x, y in pts], True); return p
def blob(pts): return poly(curve(pts, True))
def oval(x, y, rx, ry, a=0, n=26, lop=0, seed=0):
    r = np.random.default_rng(seed); t = np.linspace(0, 2 * np.pi, n, endpoint=False)
    k = 1 + lop * nd.gaussian_filter1d(r.standard_normal(n), 3, mode='wrap') * 2.5
    u, v = np.cos(t) * rx * k, np.sin(t) * ry * k
    return np.stack([x + u * np.cos(a) - v * np.sin(a), y + u * np.sin(a) + v * np.cos(a)], 1)
def rect(x0, y0, x1, y1, j=0, seed=0):
    r = np.random.default_rng(seed); c = np.array([[x0, y0], [x1, y0], [x1, y1], [x0, y1]], float) + r.normal(0, j + 1e-9, (4, 2)); return c

class Sheet:
    def __init__(self, w, h, k=2.0, seed=0, ox=0, oy=0):
        self.k, self.ox, self.oy = k, ox, oy
        self.W, self.H = int(round(w * k)), int(round(h * k))
        self.D = np.zeros((self.H, self.W), np.float32); self.A = np.zeros_like(self.D); self.Y = np.zeros_like(self.D)
        self.rng = np.random.default_rng(seed); self.seed = seed; self.stack = [np.eye(3)]
    # ---- places
    def push(self, x=0, y=0, a=0, sx=1, sy=None):
        sy = sx if sy is None else sy; c, s = np.cos(a), np.sin(a)
        self.stack.append(self.stack[-1] @ np.array([[c * sx, -s * sy, x], [s * sx, c * sy, y], [0, 0, 1.]])); return self
    def pop(self): self.stack.pop()
    def _tm(self):
        m = self.stack[-1]; k = self.k
        return skia.Matrix.MakeAll(k * m[0, 0], k * m[0, 1], k * (m[0, 2] - self.ox), k * m[1, 0], k * m[1, 1], k * (m[1, 2] - self.oy), 0, 0, 1)
    def _size(self): m = self.stack[-1]; return np.sqrt(abs(np.linalg.det(m[:2, :2]))) * self.k
    def mask(self, path, margin):
        if not isinstance(path, skia.Path): path = poly(path)
        path = skia.Path(path); path.transform(self._tm()); b = path.getBounds(); m = int(margin) + 3
        x0, y0 = max(0, int(b.left()) - m), max(0, int(b.top()) - m); x1, y1 = min(self.W, int(b.right()) + m + 1), min(self.H, int(b.bottom()) + m + 1)
        if x1 <= x0 or y1 <= y0: return None, None
        a = np.zeros((y1 - y0, x1 - x0), np.uint8); s = skia.Surface.MakeRasterDirect(skia.ImageInfo.MakeA8(a.shape[1], a.shape[0]), a)
        c = s.getCanvas(); c.translate(-x0, -y0); c.drawPath(path, skia.Paint(AntiAlias=True)); s.flushAndSubmit()
        return a.astype(np.float32) / 255, (slice(y0, y1), slice(x0, x1))
    def _rough(self, m, sl, r, amp):
        """Lets the edge wander, as wet paper does."""
        if r < .35: return m
        y, x = sl[0].start + self.seed * 37, sl[1].start + self.seed * 91; h, w = m.shape
        n = noise(MID, y, x, h, w) * .6 + noise(FINE, y, x, h, w) * .5
        b = nd.gaussian_filter(m, r); g = .5 / max(1.0, r) ; return np.clip((b + np.clip(n, -2.2, 2.2) * amp - .5) / (g * 1.1) + .5, 0, 1) * (b > .06)
    # ---- marks
    def paper(self, path, grow=1.2, a=1.0):
        """Covers what is behind with clean paper."""
        m, s = self.mask(path, grow * self.k + 4)
        if m is None: return
        g = grow * self.k
        if g > .3: m = np.clip(nd.gaussian_filter(m, g) * 5, 0, 1)
        m = m * a; self.D[s] *= 1 - m; self.Y[s] *= 1 - m; self.A[s] = np.maximum(self.A[s], m)
    def wash(self, path, d=.5, edge=.5, wob=1.3, gran=.13, pool=.4, soft=0, fade=None, yellow=False, holes=0, step=.6):
        """A wet wash. d: how dark, edge: the dark rim where it dried, pool: how unevenly it settled, fade: (x0,y0,x1,y1,from,to)."""
        k = self._size(); m, s = self.mask(path, (wob + soft * 3) * k + 6)
        if m is None: return
        m = self._rough(m, s, wob * k * .6, .16); h, w = m.shape; y, x = s[0].start + self.seed * 53, s[1].start + self.seed * 17
        if soft: m = nd.gaussian_filter(m, soft * k) * np.clip(1 + noise(MID, y, x, h, w) * .12, 0, 2)
        t = 1 + pool * .55 * noise(LOW, y, x, h, w, step) + gran * noise(GRAIN, y, x, h, w)
        if fade:
            x0, y0, x1, y1, a, b = fade; M = self._tm(); p, q = M.mapXY(x0, y0), M.mapXY(x1, y1); vx, vy = q.x() - p.x(), q.y() - p.y(); l = vx * vx + vy * vy + 1e-6
            u = ((np.arange(w) + s[1].start - p.x())[None] * vx + (np.arange(h) + s[0].start - p.y())[:, None] * vy) / l
            u = np.clip(u + noise(LOW, x, y, h, w, step) * .09, 0, 1); t = t * (a + (b - a) * u * u * (3 - 2 * u))
        v = m * np.clip(t, .1, 3) * d
        if edge and not soft:
            i = nd.distance_transform_edt(m > .5) / k
            v += m * d * edge * np.exp(-((i - .5) / .95) ** 2) * np.clip(.9 + .7 * noise(MID, x, y, h, w), 0, 2)
        if holes: v *= np.clip((noise(GRAIN, y, x, h, w) * .7 + noise(FINE, y, x, h, w) * .5 + 2.2 - holes * 2) * 2, 0, 1)
        if yellow: self.Y[s] += v
        else: self.D[s] += v
    def stroke_path(self, pts, w=1.6, taper=.35, press=.35, smooth=True, closed=False, wob=.35):
        """The outline of one pen stroke, thick and thin as a hand presses."""
        p = curve(pts, closed) if smooth and len(pts) > 2 else np.asarray(pts, float)
        if closed: p = np.vstack([p, p[:1]])
        seg = np.hypot(*np.diff(p, axis=0).T); L = np.r_[0, np.cumsum(seg)]; T = L[-1]
        if T < .2: return poly(oval(p[0][0], p[0][1], w / 2, w / 2))
        n = max(5, int(T / 1.6)); u = np.linspace(0, T, n); q = np.stack([np.interp(u, L, p[:, 0]), np.interp(u, L, p[:, 1])], 1)
        r = self.rng; z = lambda s, a: nd.gaussian_filter1d(r.standard_normal(n + 80), s)[40:40 + n] * np.sqrt(2 * s * 1.77) * a
        d = np.gradient(q, axis=0); d /= np.hypot(*d.T)[:, None] + 1e-9; nr = np.stack([-d[:, 1], d[:, 0]], 1); q = q + nr * (z(7, wob))[:, None]
        e = np.minimum(u, T - u) / min(T * .5, 14 * max(taper, .01) + 1e-3); th = w * .5 * (1 + z(9, press * .5)) * np.clip((1 - taper) + taper * np.clip(e, 0, 1) ** .6, .12, 1)
        th = np.maximum(th, w * .12)[:, None]; return poly(np.vstack([q + nr * th, (q - nr * th)[::-1]]))
    def pen(self, strokes, w=1.6, d=1.7, gaps=.25, yellow=False, **o):
        """Pen lines; strokes is one list of points or many."""
        if len(strokes) and np.ndim(strokes[0][0]) == 0: strokes = [strokes]
        path = skia.Path()
        path.setFillType(skia.PathFillType.kWinding)
        for t in strokes: path.addPath(self.stroke_path(t, w, **o))
        self.fill(path, d, gaps, yellow)
    def fill(self, path, d=1.7, gaps=.2, yellow=False):
        """Solid ink with a slightly dry edge."""
        m, s = self.mask(path, 6)
        if m is None: return
        h, w = m.shape; y, x = s[0].start + self.seed * 11, s[1].start + self.seed * 29
        m = self._rough(m, s, .45 * max(1, self.k / 2), .10); g = np.clip(1.25 - gaps * np.clip(noise(GRAIN, y, x, h, w) * .8 + noise(MID, y, x, h, w) * .5 - .4, 0, 3), .1, 1.2)
        v = m * d * g
        if yellow: self.Y[s] = np.maximum(self.Y[s], v)
        else: self.D[s] = np.maximum(self.D[s], v) + np.minimum(self.D[s], v) * .25
    def dry(self, pts, w=20, d=.6, bristles=26, load=.6):
        """A half-dry flat brush: streaks along the stroke."""
        p = curve(pts); r = self.rng; seg = np.hypot(*np.diff(p, axis=0).T); L = np.r_[0, np.cumsum(seg)]; T = L[-1]; n = max(6, int(T / 3)); u = np.linspace(0, T, n)
        q = np.stack([np.interp(u, L, p[:, 0]), np.interp(u, L, p[:, 1])], 1); g = np.gradient(q, axis=0); g /= np.hypot(*g.T)[:, None] + 1e-9; nr = np.stack([-g[:, 1], g[:, 0]], 1)
        path = skia.Path(); path.setFillType(skia.PathFillType.kWinding)
        for i in range(bristles):
            o = (i / (bristles - 1) - .5) * w + r.normal(0, w * .02); a, b = sorted(r.uniform(0, 1, 2) * np.array([.12, 1])); b = max(b, load * r.uniform(.6, 1.2)); ia, ib = int(a * n * .3), min(n, int(b * n))
            if ib - ia > 4: path.addPath(self.stroke_path(q[ia:ib] + nr[ia:ib] * o, w / bristles * r.uniform(.7, 1.7), smooth=False, taper=.8, wob=.2))
        self.fill(path, d, .9)
    # ---- out
    def rgb(self, paper=True, night=0, colour=YELLOW):
        g = noise(GRAIN, 5, 9, self.H, self.W) * .012 + noise(LOW, 3, 1, self.H, self.W, .5) * .010
        t = np.exp(-(self.D[..., None] * INK + self.Y[..., None] * colour))
        return np.clip(PAPER * (1 + (g[..., None] if paper else 0)) * t, 0, 1)
    def image(self):
        from PIL import Image
        return Image.fromarray((self.rgb() * 255 + .5).astype(np.uint8))
    def sprite(self, colour=YELLOW):
        """RGBA: opaque where paper was put, otherwise as see-through as the ink."""
        from PIL import Image
        t = np.exp(-(self.D[..., None] * INK + self.Y[..., None] * colour)); c = PAPER * t; ink = 1 - t.min(2); a = np.maximum(self.A, ink)
        # Colour under the alpha such that, over paper, the result is c.
        q = np.where(a[..., None] > .004, (c - PAPER * (1 - a[..., None])) / np.maximum(a[..., None], .004), PAPER * .5)
        return Image.fromarray((np.dstack([np.clip(q, 0, 1), a]) * 255 + .5).astype(np.uint8), 'RGBA')
