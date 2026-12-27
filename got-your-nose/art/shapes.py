"""Builds shapes out of grids of points, each with its own small picture of colour and of bumps. Used by fruit.py.

A patch is a function of (u, v), both from 0 to 1. Its smooth shape gives the shading, a height on top of it gives both the relief of the mesh and the bump
picture, so that few triangles look like many. Coordinates: x right, y away from the viewer, z up; a face looks towards -y."""
import numpy as np

A = np.array
TAU = 2 * np.pi


def smooth(a, b, x):
    t = np.clip((x - a) / (b - a), 0, 1)
    return t * t * (3 - 2 * t)


def mix(a, b, t):
    t = np.asarray(t)[..., None]
    return A(a, float) * (1 - t) + A(b, float) * t


def _hash(i, j, k):
    h = (i * 374761393 + j * 668265263 + k * 2147483647) & 0xffffffff
    h = ((h ^ (h >> 13)) * 1274126177) & 0xffffffff
    return ((h ^ (h >> 16)) & 0xffff) / 65535.


def noise(p, scale=1., octaves=4, stretch=(1, 1, 1)):
    """Soft noise between 0 and 1 at the points p."""
    p = p * A(stretch) * scale + 100
    out, amp, total = 0, 1., 0
    for o in range(octaves):
        i = np.floor(p).astype(np.int64)
        f = p - i
        f = f * f * (3 - 2 * f)
        s = 0
        for c in range(8):
            d = (c & 1, c >> 1 & 1, c >> 2)
            w = 1
            for a in range(3):
                w = w * (f[..., a] if d[a] else 1 - f[..., a])
            s = s + w * _hash(i[..., 0] + d[0], i[..., 1] + d[1], i[..., 2] + d[2])
        out, total = out + amp * s, total + amp
        amp *= .5
        p = p * 2.03 + 17.1
    return out / total


def ramp(stops, t):
    x = [s[0] for s in stops]
    return np.stack([np.interp(t, x, [s[1][c] for s in stops]) for c in range(3)], -1)


def spline(points, n):
    """A smooth way through points."""
    p = A(points, float)
    p = np.vstack([2 * p[0] - p[1], p, 2 * p[-1] - p[-2]])
    t = np.linspace(0, len(points) - 1 - 1e-9, n)
    i = t.astype(int)
    f = (t - i)[:, None]
    a, b, c, d = p[i], p[i + 1], p[i + 2], p[i + 3]
    return .5 * (2 * b + (c - a) * f + (2 * a - 5 * b + 4 * c - d) * f * f + (3 * b - a - 3 * c + d) * f ** 3)


def turn(rx=0, ry=0, rz=0):
    cx, sx, cy, sy, cz, sz = np.cos(rx), np.sin(rx), np.cos(ry), np.sin(ry), np.cos(rz), np.sin(rz)
    X = A([[1, 0, 0], [0, cx, -sx], [0, sx, cx]])
    Y = A([[cy, 0, sy], [0, 1, 0], [-sy, 0, cy]])
    Z = A([[cz, -sz, 0], [sz, cz, 0], [0, 0, 1]])
    return Z @ Y @ X


class Atlas:
    """One big picture that holds the small ones."""
    def __init__(self, w, h):
        self.w, self.h = w, h
        self.col = np.zeros((h, w, 3), np.float32)
        self.nrm = np.zeros((h, w, 3), np.float32)
        self.nrm[:] = (0, 0, 1)
        self.x = self.y = self.row = 0
        self.kept = {}

    def put(self, col, nrm, pad=4):
        h, w = col.shape[:2]
        if self.x + w + 2 * pad > self.w:
            self.x, self.y, self.row = 0, self.y + self.row, 0
        assert self.y + h + 2 * pad <= self.h, 'atlas full'
        x, y = self.x, self.y
        for a, b in ((self.col, col), (self.nrm, nrm)):
            a[y:y + h + 2 * pad, x:x + w + 2 * pad] = np.pad(b, ((pad, pad), (pad, pad), (0, 0)), 'edge')
        self.x += w + 2 * pad
        self.row = max(self.row, h + 2 * pad)
        return (x + pad + .5) / self.w, (y + pad + .5) / self.h, (w - 1) / self.w, (h - 1) / self.h


class Mesh:
    def __init__(self, name, atlas):
        self.name, self.atlas = name, atlas
        self.v, self.f, self.n = [], [], 0

    def patch(self, shape, colour, height=None, grid=(24, 16), tex=(64, 64), gloss=.6, sway=None, flip=False, share=None, at=(0, 0, 0), rot=None, size=1.,
              relief=True):
        """shape(U, V) gives points, colour(U, V, P) linear colours, height(U, V, P) how far the skin stands out. sway(U, V): how freely it swings."""
        rot = np.eye(3) if rot is None else rot

        def surface(U, V):
            P = shape(U, V)
            e = 1e-3
            Pu = (shape(np.clip(U + e, 0, 1), V) - shape(np.clip(U - e, 0, 1), V)) / (2 * e)
            Pv = (shape(U, np.clip(V + e, 0, 1)) - shape(U, np.clip(V - e, 0, 1))) / (2 * e)
            N = np.cross(Pu, Pv)
            N /= np.linalg.norm(N, axis=-1, keepdims=True) + 1e-12
            return P, Pu, Pv, -N if flip else N

        if share is not None and share in self.atlas.kept:
            rect = self.atlas.kept[share]
        else:
            V, U = np.meshgrid(np.linspace(0, 1, tex[1]), np.linspace(0, 1, tex[0]), indexing='ij')
            P, Pu, Pv, N = surface(U, V)
            C = np.clip(colour(U, V, P), 0, 1)
            nm = np.zeros(P.shape)
            nm[..., 2] = 1
            if height is not None:
                H = height(U, V, P)
                lu, lv = np.linalg.norm(Pu, axis=-1) + 1e-3, np.linalg.norm(Pv, axis=-1) + 1e-3
                nm[..., 0] = -np.gradient(H, axis=1) * (tex[0] - 1) / lu
                nm[..., 1] = -np.gradient(H, axis=0) * (tex[1] - 1) / lv
                nm[..., :2] = np.clip(nm[..., :2], -2.2, 2.2)
                nm /= np.linalg.norm(nm, axis=-1, keepdims=True)
            rect = self.atlas.put(C, nm)
            if share is not None:
                self.atlas.kept[share] = rect
        n, k = grid
        V, U = np.meshgrid(np.linspace(0, 1, k), np.linspace(0, 1, n), indexing='ij')
        P, Pu, Pv, N = surface(U, V)
        # a pole has no direction of its own: take it from the ring beside it
        for r, q in ((0, 1), (-1, -2)):
            if np.ptp(P[r], axis=0).max() < 1e-2:
                m = N[q].mean(0)
                N[r] = m / (np.linalg.norm(m) + 1e-9)
                Pu[r] = Pu[q]
        if height is not None and relief:
            P = P + N * height(U, V, P)[..., None]
        T = Pu - N * (Pu * N).sum(-1, keepdims=True)
        T /= np.linalg.norm(T, axis=-1, keepdims=True) + 1e-12
        hand = np.where((np.cross(N, T) * Pv).sum(-1) >= 0, 1., 2.)
        P = (P * size) @ rot.T + A(at, float)
        N, T = N @ rot.T, T @ rot.T
        s = np.zeros(U.shape) if sway is None else sway(U, V)
        g = np.full(U.shape, gloss) if np.isscalar(gloss) else gloss(U, V, P)
        uv = np.stack([rect[0] + U * rect[2], rect[1] + V * rect[3]], -1)
        swap = [0, 2, 1]                     # to the game's x right, y up, z away
        self.v.append(np.concatenate([P[..., swap], N[..., swap], T[..., swap] * hand[..., None], uv, g[..., None], s[..., None]], -1).reshape(-1, 13))
        i = np.arange(k - 1)[:, None] * n + np.arange(n - 1)[None] + self.n
        self.f.append(np.stack([i, i + 1, i + n + 1, i, i + n + 1, i + n], -1).reshape(-1, 3))
        self.n += n * k
        return self

    # ---- usual shapes ------------------------------------------------------------------------------------------------

    def blob(self, radius, colour, height=None, front=.0, grid=(48, 32), tex=(256, 128), **k):
        """A round thing: radius(D) gives a point for each direction, colour and height get the directions. front: how much more picture its front gets."""
        def dirs(U, V):
            ph = np.pi / 2 + TAU * U + front * np.sin(TAU * U)
            th = .004 + (np.pi - .008) * V
            return np.stack([np.sin(th) * np.cos(ph), np.sin(th) * np.sin(ph), np.cos(th)], -1)
        return self.patch(lambda U, V: radius(dirs(U, V)), lambda U, V, P: colour(dirs(U, V)), None if height is None else lambda U, V, P: height(dirs(U, V)),
                          grid=grid, tex=tex, flip=True, **k)

    def lathe(self, profile, colour, height=None, ribs=0, deep=0., wob=0., squash=(1, 1, 1), grid=(32, 24), tex=(128, 128), **k):
        """Turned on a wheel round z; profile is a list of (radius, z) from top to bottom."""
        pr = spline(profile, 200)

        def shape(U, V):
            r, z = np.interp(V, np.linspace(0, 1, 200), pr[:, 0]), np.interp(V, np.linspace(0, 1, 200), pr[:, 1])
            a = np.pi / 2 + TAU * U
            q = 1 + wob * (np.sin(a * 2 + 1 + z * 2) + .6 * np.sin(a * 3 + 4 - z * 3))
            if ribs:
                q = q * (1 - deep * (1 - np.abs(np.sin(a * ribs / 2)) ** .6))
            return np.stack([r * q * np.cos(a), r * q * np.sin(a), z], -1) * A(squash)
        return self.patch(shape, colour, height, grid=grid, tex=tex, flip=True, **k)

    def tube(self, points, radii, colour, height=None, grid=(12, 20), tex=(32, 64), flat=1., swing=0., **k):
        """A bent pipe through points; closed when its radius ends near zero."""
        p = spline(points, 160)
        d = np.gradient(p, axis=0)
        d /= np.linalg.norm(d, axis=1)[:, None] + 1e-9
        u = np.zeros_like(p)
        last = np.cross(d[0], (0, 1, .1) if abs(d[0][1]) < .9 else (1, 0, 0))
        for i in range(160):
            last = last - d[i] * (last @ d[i])
            last /= np.linalg.norm(last)
            u[i] = last
        w = np.cross(d, u)
        rr = np.interp(np.linspace(0, 1, 160), np.linspace(0, 1, len(radii)), radii)
        T = np.linspace(0, 1, 160)
        at = lambda a, V: np.stack([np.interp(V, T, a[:, c]) for c in range(3)], -1)

        def shape(U, V):
            r = np.interp(V, T, rr)[..., None]
            a = TAU * U[..., None]
            return at(p, V) + r * (np.cos(a) * at(u, V) + flat * np.sin(a) * at(w, V))
        c = shape(A([0., .25, .5]), A([.5, .5, .5]))
        out = np.cross(shape(A([.001]), A([.5])) - c[:1], shape(A([0.]), A([.501])) - c[:1])[0] @ (c[0] - c[2])
        k.setdefault('sway', (lambda U, V: V ** 1.5 * swing) if swing else None)
        return self.patch(shape, colour, height, grid=grid, tex=tex, flip=out < 0, **k)

    def leaf(self, at, along, up, length, width, colour, curl=.25, wave=.03, lobes=0, seed=0, grid=(7, 14), tex=(48, 96), swing=.6, tip=.75, height=None, at_sway=None, **k):
        d = A(along, float)
        d /= np.linalg.norm(d)
        u = A(up, float)
        u -= d * (u @ d)
        u /= np.linalg.norm(u)
        s = np.cross(d, u)

        def shape(U, V):
            w = width * np.sin(np.pi * np.clip(V, .02, .985) ** tip) ** .8 * (1 + lobes * np.abs(np.sin(V * 14)))
            q = U * 2 - 1
            lift = -curl * length * V * V + .22 * w * np.abs(q) + wave * np.sin(V * 16 + seed + (q > 0) * 3) * q * q
            return A(at, float) + d * (length * V)[..., None] + s * (w * q)[..., None] + u * lift[..., None]
        vein = height or (lambda U, V, P: .012 * np.exp(-((U - .5) * 22) ** 2) + .004 * np.sin((V * 9 - np.abs(U - .5) * 5) * TAU))
        return self.patch(shape, colour, vein, grid=grid, tex=tex, relief=False,
                          sway=(lambda U, V: U * 0 + at_sway) if at_sway else lambda U, V: V ** 1.5 * swing, **k)
