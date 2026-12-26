"""Everything as warmth: a picture is only how hot each spot is. Colour comes later, from one scale, in clear steps like the lines on a map."""
import numpy as np, skia
from scipy import ndimage as nd

def _tile(n, s, seed):
    r = np.random.default_rng(seed).standard_normal((n, n)).astype(np.float32); r = nd.gaussian_filter(r, s, mode='wrap'); return (r - r.mean()) / r.std()
N = 1024
SLOW = _tile(N, 38, 1) * .7 + _tile(N, 15, 2) * .4
def lerp(a, b, t): return a + (b - a) * t
def curve(p, closed=False, n=10):
    p = np.asarray(p, float)
    if len(p) < 3 and not closed: return np.linspace(p[0], p[-1], n + 1)
    q = np.vstack([p[-1], p, p[0], p[1]]) if closed else np.vstack([2 * p[0] - p[1], p, 2 * p[-1] - p[-2]])
    t = np.linspace(0, 1, n, endpoint=False)[:, None]; o = []
    for i in range(1, len(q) - 2):
        a, b, c, d = q[i - 1:i + 3]; o.append(.5 * (2 * b + (c - a) * t + (2 * a - 5 * b + 4 * c - d) * t * t + (3 * b - a - 3 * c + d) * t ** 3))
    if not closed: o.append(q[-2:-1])
    return np.vstack(o)
def poly(pts): p = skia.Path(); p.addPoly([skia.Point(float(x), float(y)) for x, y in pts], True); return p
def blob(pts): return poly(curve(pts, True))
def rect(x0, y0, x1, y1, j=0, seed=0): return np.array([[x0, y0], [x1, y0], [x1, y1], [x0, y1]], float)
def oval(x, y, rx, ry, a=0, n=30, lop=0, seed=0):
    t = np.linspace(0, 2 * np.pi, n, endpoint=False); u, v = np.cos(t) * rx, np.sin(t) * ry; return np.stack([x + u * np.cos(a) - v * np.sin(a), y + u * np.sin(a) + v * np.cos(a)], 1)
def stroke(pts, w, w1=None, smooth=True):
    """A line with body: w wide at the start, w1 at the end, round ends."""
    p = curve(pts) if smooth and len(pts) > 2 else np.asarray(pts, float); q = skia.Path(); n = 40; seg = np.hypot(*np.diff(p, axis=0).T); L = np.r_[0, np.cumsum(seg)]; n = max(6, int(L[-1] / 1.5)); u = np.linspace(0, L[-1], n)
    c = np.stack([np.interp(u, L, p[:, 0]), np.interp(u, L, p[:, 1])], 1); r = np.linspace(w, w if w1 is None else w1, n) / 2; d = np.gradient(c, axis=0); d /= np.hypot(*d.T)[:, None] + 1e-9; nn = np.stack([-d[:, 1], d[:, 0]], 1) * r[:, None]
    th = np.arctan2(d[:, 1], d[:, 0]); e0 = [c[0] + r[0] * np.array([np.cos(th[0] + g), np.sin(th[0] + g)]) for g in np.linspace(np.pi / 2, 3 * np.pi / 2, 9)[1:-1]]; e1 = [c[-1] + r[-1] * np.array([np.cos(th[-1] + g), np.sin(th[-1] + g)]) for g in np.linspace(-np.pi / 2, np.pi / 2, 9)[1:-1]]
    q = poly(np.vstack([e0, c - nn, e1, (c + nn)[::-1]])); q.setFillType(skia.PathFillType.kWinding); return q

class Sheet:
    def __init__(s, w, h, k=2.0, seed=0, ox=0, oy=0):
        s.k, s.ox, s.oy = k, ox, oy; s.W, s.H = int(round(w * k)), int(round(h * k)); s.T = np.zeros((s.H, s.W), np.float32); s.A = np.zeros_like(s.T); s.C = np.zeros_like(s.T); s.acc = 0.0; s.stack = [np.eye(3)]; s.seed = seed
    def push(s, x=0, y=0, a=0, sx=1, sy=None):
        sy = sx if sy is None else sy; c, n = np.cos(a), np.sin(a); s.stack.append(s.stack[-1] @ np.array([[c * sx, -n * sy, x], [n * sx, c * sy, y], [0, 0, 1.]])); return s
    def pop(s): s.stack.pop()
    def _tm(s): m = s.stack[-1]; k = s.k; return skia.Matrix.MakeAll(k * m[0, 0], k * m[0, 1], k * (m[0, 2] - s.ox), k * m[1, 0], k * m[1, 1], k * (m[1, 2] - s.oy), 0, 0, 1)
    def _size(s): return np.sqrt(abs(np.linalg.det(s.stack[-1][:2, :2]))) * s.k
    def mask(s, path, margin=0):
        if not isinstance(path, skia.Path): path = poly(path)
        path = skia.Path(path); path.transform(s._tm()); b = path.getBounds(); m = int(margin) + 3; x0, y0, x1, y1 = max(0, int(b.left()) - m), max(0, int(b.top()) - m), min(s.W, int(b.right()) + m + 1), min(s.H, int(b.bottom()) + m + 1)
        if x1 <= x0 or y1 <= y0: return None, None
        a = np.zeros((y1 - y0, x1 - x0), np.uint8); f = skia.Surface.MakeRasterDirect(skia.ImageInfo.MakeA8(a.shape[1], a.shape[0]), a); c = f.getCanvas(); c.translate(-x0, -y0); c.drawPath(path, skia.Paint(AntiAlias=True)); f.flushAndSubmit()
        return a.astype(np.float32) / 255, (slice(y0, y1), slice(x0, x1))
    def body(s, path, core, edge=None, reach=8, at=None, wob=.012, a=1.0, power=1.0):
        """A thing with warmth inside: core in its middle, edge at its rim, reach: how deep the rim goes. at: (x, y, r, more) a warmer or colder spot."""
        m, q = s.mask(path, 2)
        if m is None: return
        k = s._size(); t = np.full(m.shape, core, np.float32)
        if edge is not None: d = nd.distance_transform_edt(m > .5) / (reach * k); d = np.clip(d, 0, 1); d = 1 - (1 - d) ** (2 * power); t = edge + (core - edge) * nd.gaussian_filter(d, .6 * k)
        h, w = m.shape; t += wob * SLOW[np.ix_((np.arange(h) + q[0].start) % N, (np.arange(w) + q[1].start) % N)]
        for z in (at or []):
            M = s._tm(); c = M.mapXY(z[0], z[1]); r2 = ((np.arange(w) + q[1].start - c.x())[None] ** 2 + (np.arange(h) + q[0].start - c.y())[:, None] ** 2) / (z[2] * k) ** 2; t += z[3] * np.exp(-r2)
        m = m * a; s.T[q] = s.T[q] * (1 - m) + t * m; s.C[q] = s.C[q] * (1 - m) + s.acc * m; s.A[q] = np.maximum(s.A[q], m + s.A[q] * (1 - m))
    def glow(s, x, y, r, more, ry=None):
        """Warmth in the air or on the wall."""
        M = s._tm(); c = M.mapXY(x, y); k = s._size(); r2 = ((np.arange(s.W) - c.x())[None] / (r * k)) ** 2 + ((np.arange(s.H) - c.y())[:, None] / ((ry or r) * k)) ** 2; s.T += more * np.exp(-r2) * (s.A > 0)

    # ---- warm bodies: parts melt into each other
    def flesh(s, parts, melt=16, wob=.010, rim=None):
        """parts: (points, widths, core, edge). Bones with warmth round them; where two meet the warmth flows together. No outlines: a shape ends where the warmth does."""
        M = np.linalg.inv(s._m3()); k = s._size(); P = []
        for p, w, c, e in parts: p = np.atleast_2d(np.asarray(p, float)); P.append((p, np.broadcast_to(np.asarray(w, float) / 2, len(p)) if np.ndim(w) == 0 or len(np.atleast_1d(w)) != len(p) else np.asarray(w, float) / 2, c, e))
        q = np.vstack([np.vstack([p - r[:, None] - 3, p + r[:, None] + 3]) for p, r, _, _ in P]); c = np.array([[a, b] for a in (q[:, 0].min(), q[:, 0].max()) for b in (q[:, 1].min(), q[:, 1].max())]); A = s._m3(); d = c @ A[:2, :2].T + A[:2, 2]
        x0, y0 = np.maximum(np.floor(d.min(0)).astype(int) - 2, 0); x1, y1 = np.ceil(d.max(0)).astype(int) + 2; x1, y1 = min(x1, s.W), min(y1, s.H)
        if x1 <= x0 or y1 <= y0: return
        X, Y = np.arange(x0, x1, dtype=np.float32)[None] + .5, np.arange(y0, y1, dtype=np.float32)[:, None] + .5; U, V = M[0, 0] * X + M[0, 1] * Y + M[0, 2], M[1, 0] * X + M[1, 1] * Y + M[1, 2]
        S = None; H = None; g = 1.6
        for p, r, core, edge in P:
            best = None
            for i in range(max(1, len(p) - 1)):
                a, b = p[i], p[min(i + 1, len(p) - 1)]; v = b - a; l = v @ v
                t = np.clip(((U - a[0]) * v[0] + (V - a[1]) * v[1]) / l, 0, 1) if l > 0 else 0 * U; rr = r[i] + (r[min(i + 1, len(p) - 1)] - r[i]) * t; ds = np.hypot(U - a[0] - v[0] * t, V - a[1] - v[1] * t)
                sd, he = ds - rr, 1 - (ds / rr) ** 2
                if best is None: best, hb = sd, he
                else: hb = np.where(he > hb, he, hb); best = np.minimum(best, sd)
            h = edge + (core - edge) * np.clip(hb, -3, 1); e = np.exp(-best / g); f = np.exp(np.clip(melt * h, -30, 30))
            S = e if S is None else S + e; H = f if H is None else H + f
        sd = -g * np.log(np.maximum(S, 1e-30)); m = np.clip(.5 - sd * k, 0, 1); T = np.log(np.maximum(H, 1e-12)) / melt
        lo = min(e for _, _, _, e in P); T = np.maximum(T, lo - .02) + wob * SLOW[np.ix_(np.arange(y0, y1) % N, np.arange(x0, x1) % N)]; z = (slice(y0, y1), slice(x0, x1))
        s.T[z] = s.T[z] * (1 - m) + T * m; s.A[z] = np.maximum(s.A[z], m)
    def _m3(s): m = s.stack[-1]; k = s.k; return np.array([[k * m[0, 0], k * m[0, 1], k * (m[0, 2] - s.ox)], [k * m[1, 0], k * m[1, 1], k * (m[1, 2] - s.oy)], [0, 0, 1.]])
    def cool(s, path, by, soft=0, clip=True):
        """Something in front that takes warmth away (or, below nought, adds it), only where there is already something."""
        m, q = s.mask(path, soft * 3 * s._size() + 2)
        if m is None: return
        if soft: m = nd.gaussian_filter(m, soft * s._size())
        s.T[q] -= by * m * (s.A[q] if clip else 1)

    # ---- plain things: how dark a material is says how cold it stays
    lo, hi = .20, .50
    # Signs and letters have one warmth only.
    flat = None
    def temp(s, d): return s.lo + (s.hi - s.lo) * float(np.exp(-1.1 * max(0, d)))
    def paper(s, path, grow=0, a=1.0): pass
    def wash(s, path, d=.5, edge=.5, soft=0, fade=None, yellow=False, wob=0, reach=7, **k):
        if s.flat is not None: (s.body(path, .98 if yellow else s.flat * .55, None, wob=0) if not soft and edge != 0 else None); return
        if yellow and soft: m, q = s.mask(path, soft * 3 * s._size() + 2); s.T[q] += (.40 * d * nd.gaussian_filter(m, soft * s._size()) if m is not None else 0); return
        if yellow: (s.body(path, .98, .62, reach) if wob < 1.9 else s.body(path, .50, .24, 40)); return
        if soft: s.cool(path, .06 * d, soft); return
        if edge == 0: s.cool(path, .10 * d, 1.5); return
        t = s.temp(d); s.body(path, t + .05, t - .05, reach)
    def stroke_path(s, pts, w=1.6, taper=.35, press=.35, smooth=True, closed=False, wob=.35): return stroke(pts, max(w, .8), smooth=smooth)
    def pen(s, strokes, w=1.6, d=1.7, gaps=0, yellow=False, closed=False, smooth=True, **o):
        """Outlines do not exist here; a loose line is a thin thing of its own, a little warmer or colder than what is behind it."""
        if closed:
            if s.flat is None and w < 2.3: return
            strokes = strokes if np.ndim(strokes[0][0]) else [strokes]; strokes = [np.vstack([curve(t, True) if smooth else np.asarray(t, float), [t[0]]]) for t in strokes]; smooth = False
        if len(strokes) and np.ndim(strokes[0][0]) == 0: strokes = [strokes]
        for t in strokes:
            if len(t) < 2 or w < (1.0 if s.flat is None else 0): continue
            m, q = s.mask(stroke(t, max(2.2, w * 1.35), smooth=smooth), 2)
            if m is None: continue
            if s.flat is not None: s.T[q] = s.T[q] * (1 - m) + (.98 if yellow else s.flat) * m; s.A[q] = np.maximum(s.A[q], m); continue
            on = (s.A[q] > .5) & (m > .5); mean = float(s.T[q][on].mean()) if on.sum() > .5 * (m > .5).sum() else .1; v = .95 if yellow else (s.lo - .06 if mean > (s.lo + s.hi) / 2 - .02 else s.lo + (s.hi - s.lo) * .62); s.T[q] = s.T[q] * (1 - m) + v * m; s.A[q] = np.maximum(s.A[q], m)
    def fill(s, path, d=1.7, gaps=0, yellow=False): s.body(path, .95 if yellow else s.lo - .06 if s.flat is None else s.flat, None, wob=0)
    def dry(s, *a, **k): pass
    def sprite(s):
        """Warmth in the colours, cover in alpha."""
        from PIL import Image
        t = np.clip(s.T, 0, 1); a = np.clip(s.A, 0, 1)
        if a.min() < .5: # let the warmth run on under the soft edge, so no cold line shows there
            i = nd.distance_transform_edt(a < .9, return_distances=False, return_indices=True); t = np.where(a < .9, t[tuple(i)], t)
        g = (t * 255 + .5).astype(np.uint8); return Image.fromarray(np.dstack([g, (np.clip(s.C, 0, 1) * 255 + .5).astype(np.uint8), g, (a * 255 + .5).astype(np.uint8)]), 'RGBA')

# The scale, coldest to hottest.
NOW = [(0, '0b1030'), (.12, '1b1c5e'), (.25, '3a2a94'), (.38, '7a2fae'), (.50, 'c4319c'), (.61, 'f0466e'), (.72, 'ff7a3c'), (.83, 'ffb52e'), (.93, 'ffe45e'), (1, 'fffbe0')]
def scale(stops, steps):
    x = np.array([a for a, _ in stops]); c = np.array([[int(h[i:i + 2], 16) / 255 for i in (0, 2, 4)] for _, h in stops]) ; u = (np.arange(steps) + .5) / steps; return np.stack([np.interp(u, x, c[:, i]) for i in range(3)], 1).astype(np.float32)
def show(T, stops=NOW, steps=16, line=.10):
    c = scale(stops, steps); v = np.clip(T, 0, .9999) * steps; i = v.astype(int); f = v - i; g = np.hypot(*np.gradient(v)) + 1e-5; j = np.minimum(i + 1, steps - 1); w = np.clip((f - 1) / g + 1, 0, 1)[..., None]; o = c[i] * (1 - w) + c[j] * w
    return np.clip(o, 0, 1)
