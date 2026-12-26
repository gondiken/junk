"""Carving with distances: a solid is an array of distances on a grid plus what each place is made of."""
import numpy as np
import fast_simplification
from scipy.ndimage import gaussian_filter, map_coordinates
from skimage.measure import marching_cubes

F = np.float32
ROBE, SKIN, GILT, INK, STEEL, STICK, TRIM, PLAIN = range(8)


def v(*a):
    return np.array(a, F)


class Block:
    """A block of ivory from corner lo to corner hi, cut in steps of h."""

    def __init__(self, lo, hi, h):
        self.lo, self.h = v(*lo), h
        n = np.ceil((v(*hi) - self.lo) / h).astype(int) + 1
        a = [self.lo[i] + np.arange(n[i], dtype=F) * h for i in range(3)]
        self.x, self.y, self.z = np.meshgrid(*a, indexing='ij')
        self.d = np.full(n, 9, F)
        self.m = np.zeros(n, np.uint8)

    # ---- Shapes: each answers with a distance ----
    def ball(self, c, r):
        r = np.broadcast_to(np.asarray(r, F), 3)
        p = [(q - c[i]) / r[i] for i, q in enumerate((self.x, self.y, self.z))]
        k = np.sqrt(p[0] ** 2 + p[1] ** 2 + p[2] ** 2)
        g = np.sqrt((p[0] / r[0]) ** 2 + (p[1] / r[1]) ** 2 + (p[2] / r[2]) ** 2) + 1e-6
        return k * (k - 1) / g

    def rod(self, a, b, ra, rb=None):
        """A round rod from a to b, thinner towards one end if asked."""
        rb = ra if rb is None else rb
        a, b = v(*a), v(*b)
        ab = b - a
        px, py, pz = self.x - a[0], self.y - a[1], self.z - a[2]
        t = np.clip((px * ab[0] + py * ab[1] + pz * ab[2]) / float(ab @ ab), 0, 1)
        return np.sqrt((px - ab[0] * t) ** 2 + (py - ab[1] * t) ** 2 + (pz - ab[2] * t) ** 2) - (ra + (rb - ra) * t)

    def path(self, pts, ra, rb=None):
        rb = ra if rb is None else rb
        n = len(pts) - 1
        d = None
        for i in range(n):
            e = self.rod(pts[i], pts[i + 1], ra + (rb - ra) * i / n, ra + (rb - ra) * (i + 1) / n)
            d = e if d is None else np.minimum(d, e)
        return d

    def box(self, c, half, r=0.0, turn=0.0, tilt=0.0):
        """A box with rounded edges, turned about the upright axis, then tilted about its own side axis."""
        x, y, z = self.x - c[0], self.y - c[1], self.z - c[2]
        if turn:
            s, k = np.sin(turn), np.cos(turn)
            x, z = x * k - z * s, x * s + z * k
        if tilt:
            s, k = np.sin(tilt), np.cos(tilt)
            y, z = y * k + z * s, -y * s + z * k
        q = [np.abs(a) - (half[i] - r) for i, a in enumerate((x, y, z))]
        out = np.sqrt(np.maximum(q[0], 0) ** 2 + np.maximum(q[1], 0) ** 2 + np.maximum(q[2], 0) ** 2)
        return out + np.minimum(np.maximum(q[0], np.maximum(q[1], q[2])), 0) - r

    def turned(self, ys, rs, flat=1.0, c=(0, 0), fold=None):
        """A turned column: radius rs at heights ys, squeezed front to back by flat; fold(angle, y) moves the surface."""
        x, z = self.x - c[0], (self.z - c[1]) / flat
        q = np.sqrt(x * x + z * z)
        r = np.interp(self.y, ys, rs).astype(F)
        if fold is not None:
            r = r + fold(np.arctan2(x, z), self.y)
        d = (q - r) * (0.75 + 0.25 * flat)
        return np.maximum(d, np.maximum(ys[0] - self.y, self.y - ys[-1]))

    # ---- Work on the block ----
    def add(self, e, mat, k=0.0):
        """Joins a shape on, melting the seam over a width of k."""
        self.m = np.where(e < self.d, np.uint8(mat), self.m)
        if k > 0:
            h = np.maximum(k - np.abs(self.d - e), 0) / k
            self.d = np.minimum(self.d, e) - h * h * k * 0.25
        else:
            self.d = np.minimum(self.d, e)
        return self

    def cut(self, e, k=0.0, mat=None):
        """Takes a shape away."""
        if mat is not None:
            self.m = np.where(-e > self.d - 0.004, np.uint8(mat), self.m)
        if k > 0:
            h = np.maximum(k - np.abs(self.d + e), 0) / k
            self.d = np.maximum(self.d, -e) + h * h * k * 0.25
        else:
            self.d = np.maximum(self.d, -e)
        return self

    def groove(self, e, deep, wide, only=None, mat=None):
        """Scratches a line where e, the distance to it, is small."""
        g = np.exp(-(e / wide) ** 2) * deep
        if only is not None:
            g = np.where(only, g, 0)
        self.d = self.d + g.astype(F)
        if mat is not None:
            near = np.abs(e) < wide * 0.8
            if only is not None:
                near &= only
            self.m = np.where(near, np.uint8(mat), self.m)
        return self

    def paint(self, where, mat):
        self.m = np.where(where, np.uint8(mat), self.m)
        return self

    # ---- Out ----
    def mesh(self, counts, soft=0.55, rough=0.0009, seed=1):
        """Meshes with the given numbers of triangles, each {xyz, normal, open sky 0..1, hollow or edge 0..1, material}."""
        d = gaussian_filter(self.d, soft) if soft else self.d
        if rough:
            # The slight waviness that a knife and eight hundred years of hands leave.
            r = np.random.default_rng(seed).standard_normal(d.shape).astype(F)
            a = gaussian_filter(r, 0.035 / self.h)
            b = gaussian_filter(r, 0.012 / self.h)
            d = d + (a / a.std() * 1.5 + b / b.std() * 0.6) * F(rough)
        V, T, _, _ = marching_cubes(d, 0, spacing=(1, 1, 1))
        g = [np.gradient(d, axis=i).astype(F) for i in range(3)]
        wide = gaussian_filter(d, 0.012 / self.h)
        out = []
        for n in counts:
            p, t = V.astype(F), T.astype(np.int32)
            if len(t) > n:
                p, t = fast_simplification.simplify(p, t, 1 - n / len(t), agg=7)
            at = lambda f, q: map_coordinates(f, q.T, order=1, mode='nearest')
            nm = np.stack([at(k, p) for k in g], 1)
            nm /= np.linalg.norm(nm, axis=1)[:, None] + 1e-9
            sky = np.ones(len(p), F)
            for s, w in ((0.02, 0.9), (0.05, 0.8), (0.11, 0.7), (0.2, 0.5)):
                e = at(d, p + nm * s / self.h)
                sky -= w * np.clip(1 - e / s, 0, 1) * 0.42
            hollow = np.clip(0.5 + at(wide, p) * -70, 0, 1)
            mat = at_near(self.m, d, p, nm)
            t = t[:, [0, 2, 1]] if turned_in(p, t, nm) else t
            out.append((np.concatenate([p * self.h + self.lo, nm, np.clip(sky, 0, 1)[:, None], hollow[:, None], mat[:, None]], 1).astype(F), t))
        return out


def at_near(m, d, p, n):
    q = np.clip(np.round(p - n * 0.6).astype(int), 0, np.array(m.shape) - 1)
    return m[q[:, 0], q[:, 1], q[:, 2]].astype(F)


def turned_in(p, t, n):
    a, b, c = p[t[:, 0]], p[t[:, 1]], p[t[:, 2]]
    return (np.cross(b - a, c - a) * n[t[:, 0]]).sum(1).mean() < 0


def pack(f, name, m):
    """Vertices as shorts and bytes, corners as shorts."""
    p, t = m
    assert len(p) < 65536, (name, len(p))
    b = name.encode()
    f.write(bytes([len(b)]) + b + len(p).to_bytes(4, 'little') + len(t).to_bytes(4, 'little'))
    f.write(np.round(p[:, :3] * 8000).clip(-32767, 32767).astype('<i2').tobytes())
    f.write(np.round(p[:, 3:6] * 127).astype('i1').tobytes())
    f.write(np.round(p[:, 6:8] * 255).astype('u1').tobytes())
    f.write(p[:, 8].astype('u1').tobytes())
    f.write(t.astype('<u2').tobytes())
