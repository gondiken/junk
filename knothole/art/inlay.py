"""A small marquetry bench: cuts shapes from the wood pictures in assets/ and fits them together."""
import numpy as np
from PIL import Image, ImageDraw
from scipy.ndimage import distance_transform_edt, gaussian_filter, zoom

WOODS = {}
rng = np.random.default_rng(5)

HOLLY, MAPLE, SATIN = (.95, .90, .78), (.90, .80, .60), (.88, .66, .36)
OAK, CHERRY, PADAUK = (.70, .52, .32), (.74, .43, .26), (.72, .26, .13)
WALNUT, EBONY, SMOKE = (.42, .27, .17), (.15, .12, .11), (.45, .43, .42)
JADE, TEAL, BLUE, ROSE = (.45, .62, .42), (.20, .42, .42), (.20, .38, .50), (.85, .55, .48)
BRASS, PEARL, SILVER = (.86, .66, .32), (.93, .93, .89), (.68, .69, .70)


def wood(i):
    if i not in WOODS:
        WOODS[i] = np.asarray(Image.open(f"assets/wood{i}.jpg"), np.float32) / 255
    return WOODS[i]


def smooth(p, closed=True, n=14):
    p = np.asarray(p, float)
    if len(p) < 3:
        return p
    q = np.vstack([p[-1], p, p[:2]]) if closed else np.vstack([p[0], p, p[-1]])
    t = np.linspace(0, 1, n, endpoint=False)[:, None]
    out = []
    for i in range(1, len(q) - 2):
        a, b, c, d = q[i - 1], q[i], q[i + 1], q[i + 2]
        out.append(.5 * (2 * b + (c - a) * t + (2 * a - 5 * b + 4 * c - d) * t * t + (3 * b - a - 3 * c + d) * t ** 3))
    return np.vstack(out)


def ellipse(x, y, rx, ry, turn=0, n=60):
    t = np.linspace(0, 2 * np.pi, n, endpoint=False)
    c, s = np.cos(np.radians(turn)), np.sin(np.radians(turn))
    a, b = np.cos(t) * rx, np.sin(t) * ry
    return np.stack([x + a * c - b * s, y + a * s + b * c], -1)


class Panel:
    """A square panel from -1 to 1, y down. Drawn at n pixels."""

    def __init__(self, n):
        self.n = n
        self.img = np.zeros((n, n, 3), np.float32)
        self.a = np.zeros((n, n), np.float32)

    def mask(self, p):
        k = 3
        m = Image.new("L", (self.n * k, self.n * k))
        q = (np.asarray(p) + 1) / 2 * self.n * k
        ImageDraw.Draw(m).polygon([tuple(v) for v in q], fill=255)
        return np.asarray(m.resize((self.n, self.n), Image.BOX), np.float32) / 255

    def veneer(self, col, layer, angle, size=1.1):
        n = self.n
        y, x = np.mgrid[0:n, 0:n].astype(np.float32) / n * 2
        c, s = np.cos(np.radians(angle)), np.sin(np.radians(angle))
        u, v = (x * c + y * s) / size + rng.random(), (-x * s + y * c) / size + rng.random()
        t = wood(layer)[(v * 1024).astype(int) % 1024, (u * 1024).astype(int) % 1024]
        l = np.array(col, np.float32) ** 2
        dark = l * (np.array([.34, .27, .24]) if layer < 6 else .6)
        o = (dark + (l * 1.16 - dark) * t[..., :1]) * (.7 + .3 * t[..., 1:2])
        if layer == 6:
            o = o * (.85 + .25 * np.cos(np.array([0, 2.1, 4.2]) + t[..., 2:3] * 6))
        return np.sqrt(np.clip(o * (.8 + .5 * t[..., 2:3]), 0, 1))

    def piece(self, p, col, layer=1, angle=0, burn=None, deep=.12, seam=1.0, mirror=False, size=1.1):
        """burn is the direction (degrees, 0 right, 90 down) whose edge was darkened in hot sand."""
        p = np.asarray(p, float)
        if mirror:
            self.piece(p * [-1, 1], col, layer, 180 - angle, None if burn is None else 180 - burn, deep, seam, size=size)
        m = self.mask(p)
        o = self.veneer(col, layer, angle, size)
        inside = distance_transform_edt(m > .5) / self.n * 2
        if burn is not None:
            g = gaussian_filter((m > .5).astype(np.float32), self.n * deep * .5)
            gy, gx = np.gradient(g)
            b = np.radians(burn)
            toward = np.clip(-(gx * np.cos(b) + gy * np.sin(b)) * self.n * deep * 1.5, 0, 1)
            o = o * (1 - .72 * (toward * np.clip(1 - inside / (deep * 1.6), 0, 1))[..., None])
        line = np.clip(1 - inside / (.007 * seam), 0, 1)[..., None]
        o = o * (1 - .78 * line)
        self.img = self.img * (1 - m[..., None]) + o * m[..., None]
        self.a = np.maximum(self.a, m)
        return self

    def eye(self, x, y, r, iris=None, mirror=True, look=(0, 0), lid=None):
        for s in ((1, -1) if mirror else (1,)):
            cx = x * s
            self.piece(ellipse(cx, y, r * 1.28, r * 1.28), EBONY, 0, 0)
            self.piece(ellipse(cx, y, r, r), iris or PEARL, 6 if iris is None else 7, 20)
            self.piece(ellipse(cx + look[0] * r, y + look[1] * r, r * .62, r * .62), EBONY, 0, 0)
            self.piece(ellipse(cx + look[0] * r - r * .22, y + look[1] * r - r * .25, r * .2, r * .2), PEARL, 6, 0, seam=.3)
            if lid is not None:
                t = np.linspace(np.pi, 2 * np.pi, 20)
                self.piece(np.stack([cx + np.cos(t) * r * 1.32, y - r * .15 + np.sin(t) * r * 1.2], -1), lid, 1, 0, 90)

    def out(self, w):
        return Image.fromarray((np.clip(self.img, 0, 1) * 255).astype(np.uint8)).resize((w, w), Image.LANCZOS)
