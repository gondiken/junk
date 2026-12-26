"""Turns painted regions into rows of separate stones, the way a mosaic is laid: rows follow the edges of each shape."""
import numpy as np, cv2
from scipy.spatial import cKDTree

GLASS, GOLD, SILVER, STONE = 0, 1, 2, 3   # what a stone is made of


def curve(pts, closed=True, n=12):
    """A smooth line through the points."""
    p = np.asarray(pts, float); m = len(p); out = []
    t = np.linspace(0, 1, n, endpoint=False)[:, None]
    for i in range(m if closed else m - 1):
        if closed: a, b, c, d = p[i - 1], p[i], p[(i + 1) % m], p[(i + 2) % m]
        else: a, b, c, d = p[max(i - 1, 0)], p[i], p[i + 1], p[min(i + 2, m - 1)]
        out.append(.5 * ((2 * b) + (c - a) * t + (2 * a - 5 * b + 4 * c - d) * t ** 2 + (3 * b - a - 3 * c + d) * t ** 3))
    if not closed: out.append(p[-1:])
    return np.concatenate(out)


def rows(mask, field, size, rng, relax=3, aspect=1.0):
    """Stones for one region. field: a distance in pixels whose level lines the rows follow. Gives x, y, angle, w, h."""
    ys, xs = np.nonzero(mask)
    if len(xs) == 0: return np.zeros((0, 5))
    H, W = mask.shape
    x0, x1, y0, y1 = max(xs.min() - 3, 0), min(xs.max() + 4, W), max(ys.min() - 3, 0), min(ys.max() + 4, H)
    m = mask[y0:y1, x0:x1]; f = np.where(m, field[y0:y1, x0:x1], field[y0:y1, x0:x1])
    fs = cv2.GaussianBlur(f.astype(np.float32), (0, 0), max(size * .25, .6))
    gx = cv2.Sobel(fs, cv2.CV_32F, 1, 0, ksize=3); gy = cv2.Sobel(fs, cv2.CV_32F, 0, 1, ksize=3)
    ang = np.arctan2(gy, gx)
    lo, hi = f[m].min(), f[m].max(); s = []
    k0, k1 = int(np.floor(lo / size)), int(np.ceil(hi / size))
    pad = np.pad(m, 1); 
    for k in range(k0, k1 + 1):
        lev = (k + .5) * size
        if lev > hi and k > k0: continue
        lev = min(lev, lo + (hi - lo) * .7) if k == k0 else lev
        # where the row runs inside the region
        on = np.pad((f >= min(lev, hi - 1e-3)).astype(np.uint8), 1)
        cs, _ = cv2.findContours(on, cv2.RETR_LIST, cv2.CHAIN_APPROX_NONE)
        for c in cs:
            c = c[:, 0, :] - 1
            ok = (c[:, 0] >= 0) & (c[:, 0] < m.shape[1]) & (c[:, 1] >= 0) & (c[:, 1] < m.shape[0])
            c = c[ok]
            if not len(c): continue
            d = np.r_[0, np.cumsum(np.hypot(*np.diff(c, axis=0).T))]
            q = c[np.searchsorted(d, np.arange(rng.random() * size * aspect * .5, d[-1] + .01, size * aspect)).clip(0, len(c) - 1)]
            s.append(q[m[q[:, 1], q[:, 0]]])
    s = np.concatenate(s).astype(float) if s else np.zeros((0, 2))
    if not len(s): s = np.array([[np.median(xs) - x0, np.median(ys) - y0]])
    # drop the ones that sit on each other
    keep = np.ones(len(s), bool); t = cKDTree(s)
    for i, j in sorted(t.query_pairs(size * .62)):
        if keep[i] and keep[j]: keep[j] = False
    s = s[keep]
    py, px = np.nonzero(m); P = np.c_[px, py].astype(float)
    # narrow places the rows missed
    far = cKDTree(s).query(P)[0] > size * .8
    if far.any():
        Q = P[far][rng.permutation(far.sum())]; extra = []; g = {}
        for q in Q:
            c = (int(q[0] // size), int(q[1] // size))
            if all(np.hypot(*(q - e)) > size * .95 for i in (-1, 0, 1) for j in (-1, 0, 1) for e in g.get((c[0] + i, c[1] + j), ())):
                g.setdefault(c, []).append(q); extra.append(q)
        s = np.concatenate([s, extra])
    for it in range(relax + 1):
        ii = np.c_[s[:, 1], s[:, 0]].round().astype(int); ii[:, 0] = ii[:, 0].clip(0, m.shape[0] - 1); ii[:, 1] = ii[:, 1].clip(0, m.shape[1] - 1)
        a = ang[ii[:, 0], ii[:, 1]]; ca, sa = np.cos(a), np.sin(a)
        kk = min(7, len(s)); dd, nn = cKDTree(s).query(P, k=kk)
        if kk == 1: nn = nn[:, None]
        dx = P[:, None, 0] - s[nn, 0]; dy = P[:, None, 1] - s[nn, 1]
        u = np.abs(dx * ca[nn] + dy * sa[nn]); v = np.abs(-dx * sa[nn] + dy * ca[nn])
        w = nn[np.arange(len(P)), np.argmin(np.maximum(u, v / aspect) + .15 * (u + v), 1)]
        cnt = np.bincount(w, minlength=len(s))
        s = s[cnt > 0] if it == relax else s
        cx = np.bincount(w, P[:, 0], minlength=len(cnt)); cy = np.bincount(w, P[:, 1], minlength=len(cnt))
        if it < relax:
            good = cnt > 0; s = np.c_[cx[good] / cnt[good], cy[good] / cnt[good]]
        else:
            good = cnt > size * size * .12; n2 = np.maximum(cnt, 1); mx, my = cx / n2, cy / n2
            ddx = P[:, 0] - mx[w]; ddy = P[:, 1] - my[w]
            uu = ddx * ca[w] + ddy * sa[w]; vv = -ddx * sa[w] + ddy * ca[w]
            su = np.sqrt(np.bincount(w, uu * uu, minlength=len(cnt)) / n2 * 12) + .3; su = np.minimum(su, size * 1.7); sv = np.sqrt(np.bincount(w, vv * vv, minlength=len(cnt)) / n2 * 12) + .3; sv = np.minimum(sv, size * aspect * 1.7)
            return np.c_[mx + x0, my + y0, a, su, sv][good]


class Paint:
    """Regions painted over each other; later ones cover earlier ones."""
    def __init__(self, x0, y0, x1, y1, ppu=160):
        self.o = (x0, y1); self.k = ppu; self.W = int((x1 - x0) * ppu); self.H = int((y1 - y0) * ppu)
        self.lab = np.zeros((self.H, self.W), np.int32); self.reg = [None]; self.raw = []
    def px(self, p):
        p = np.asarray(p, float); return np.c_[(p[:, 0] - self.o[0]) * self.k, (self.o[1] - p[:, 1]) * self.k]
    def _put(self, mask, **r):
        self.lab[mask > 0] = len(self.reg); self.reg.append(r)
    def fill(self, poly, col, size=.085, mat=GLASS, tone=None, bone=0, inside=None, field=None, aspect=1.):
        """tone(x, y, d) gives an index into the list of colours; d is the distance to the edge."""
        m = np.zeros((self.H, self.W), np.uint8); cv2.fillPoly(m, [np.round(self.px(poly) * 16).astype(np.int32)], 1, shift=4)
        if inside is not None: m &= inside
        self._put(m, col=col, size=size, mat=mat, tone=tone, bone=bone, field=field, aspect=aspect); return m
    def line(self, pts, col, w=.06, size=None, mat=GLASS, bone=0, inside=None, closed=False):
        m = np.zeros((self.H, self.W), np.uint8)
        cv2.polylines(m, [np.round(self.px(pts) * 16).astype(np.int32)], closed, 1, max(1, int(round(w * self.k))), shift=4)
        if inside is not None: m &= inside
        self._put(m, col=col, size=size or w, mat=mat, tone=None, bone=bone, field=None, aspect=1.); return m
    def stones(self, seed=1):
        """x, y, angle, w, h, r, g, b, material, bone in units, y up."""
        rng = np.random.default_rng(seed); out = []
        for i, r in enumerate(self.reg):
            if r is None: continue
            m = self.lab == i
            if not m.any(): continue
            d = cv2.distanceTransform(np.pad(m.astype(np.uint8), 1), cv2.DIST_L2, 5)[1:-1, 1:-1]
            f = d if r['field'] is None else r['field'](self)
            s = rows(m, f, r['size'] * self.k, rng, aspect=r['aspect'])
            if not len(s): continue
            x = s[:, 0] / self.k + self.o[0]; y = self.o[1] - s[:, 1] / self.k
            c = np.atleast_2d(np.array(r['col'], float))
            if r['tone'] is not None:
                dd = d[s[:, 1].astype(int).clip(0, self.H - 1), s[:, 0].astype(int).clip(0, self.W - 1)] / self.k
                ix = np.asarray(r['tone'](x, y, dd)) + rng.random(len(x)) * .7 - .35
                c = c[np.round(ix).astype(int).clip(0, len(c) - 1)]
            else: c = c[rng.integers(0, len(c), len(x))]
            c = c * (1 + rng.normal(0, .07, (len(x), 1))) + rng.normal(0, 4, (len(x), 3))
            out.append(np.c_[x, y, -s[:, 2], s[:, 3] / self.k, s[:, 4] / self.k, c.clip(0, 255), np.full(len(x), r['mat']), np.full(len(x), r['bone'])])
        return np.concatenate(out + self.raw)

    def star(self, x, y, r, col, mat=GOLD, points=8, seed=0):
        """Laid by hand: a middle stone and long pointed ones round it."""
        c = np.array(col, float); q = [[x, y, .3, r * .42, r * .42, *c[0], mat, 0]]
        for i in range(points):
            a = i * 2 * np.pi / points + .1; l = r * (.72 if i % 2 == 0 else .42)
            q.append([x + np.cos(a) * (r * .28 + l / 2), y + np.sin(a) * (r * .28 + l / 2), a, l, r * .26, *c[i % len(c)], mat, 0])
        self.raw.append(np.array(q)); m = np.zeros((self.H, self.W), np.uint8)
        for k in q: cv2.fillPoly(m, [cv2.boxPoints(((float((k[0] - self.o[0]) * self.k), float((self.o[1] - k[1]) * self.k)), (float(k[3] * self.k * 1.05), float(k[4] * self.k * 1.1)), float(-np.degrees(k[2])))).astype(np.int32)], 1)
        self.lab[m > 0] = 0
