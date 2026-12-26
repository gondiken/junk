"""Draws every fish as light would print it: a thin body on blue paper, with its fins, scales and bones.
usage: fish.py OUT_DIR [name ...]     writes NAME.png: red detail, green bones, blue fins, alpha cover. Nose to the right."""
import sys
import zlib
import numpy as np
from PIL import Image, ImageDraw, ImageFilter
from scipy.interpolate import PchipInterpolator
from scipy.ndimage import gaussian_filter, map_coordinates

W, H = 2048, 1024
S = 1800            # one body length, nose to tail tip
X0, Y0 = W - 120, H // 2


def px(x, y):
    return X0 - np.asarray(x, float) * S, Y0 + np.asarray(y, float) * S


def pts(x, y):
    a, b = px(x, y)
    return list(zip(np.atleast_1d(a).tolist(), np.atleast_1d(b).tolist()))


def noise(rng, scale, shape=(H, W)):
    h, w = shape
    g = rng.standard_normal((int(h / scale) + 4, int(w / scale) + 4))
    yy, xx = np.mgrid[0:h, 0:w]
    return map_coordinates(g, [yy / scale + 1, xx / scale + 1], order=3, mode='nearest')


class Sheet:
    """A layer to draw on; add() lays it down as so much density."""
    def __init__(self):
        self.im = Image.new('L', (W, H))
        self.d = ImageDraw.Draw(self.im)

    def line(self, x, y, w0, w1, v=255):
        p = np.array(pts(x, y))
        n = len(p)
        for i in range(n - 1):
            w = w0 + (w1 - w0) * i / max(1, n - 2)
            self.d.line([tuple(p[i]), tuple(p[i + 1])], fill=int(v), width=max(1, int(round(w))))
            r = w / 2
            if r > 1.2:
                self.d.ellipse([p[i][0] - r, p[i][1] - r, p[i][0] + r, p[i][1] + r], fill=int(v))

    def poly(self, x, y, v=255):
        self.d.polygon(pts(x, y), fill=int(v))

    def dot(self, x, y, r, v=255):
        a, b = px(x, y)
        r *= S
        self.d.ellipse([a - r, b - r, a + r, b + r], fill=int(v))

    def get(self, blur=0):
        a = np.asarray(self.im, np.float32) / 255
        return gaussian_filter(a, blur) if blur else a


def smooth(a, b, x):
    t = np.clip((x - a) / (b - a), 0, 1)
    return t * t * (3 - 2 * t)


class Fish:
    def __init__(self, name, spec):
        self.name, self.s = name, spec
        self.rng = np.random.default_rng(zlib.crc32(name.encode()))
        u, t, b = np.array(spec['body'], float).T
        self.ub = u[-1]
        self.top, self.bot = PchipInterpolator(u, -t), PchipInterpolator(u, b)
        self.detail = np.zeros((H, W), np.float32)
        self.bones = np.zeros((H, W), np.float32)
        self.fins = np.zeros((H, W), np.float32)
        self.cover = np.zeros((H, W), np.float32)
        yy, xx = np.mgrid[0:H, 0:W].astype(np.float32)
        self.u = (X0 - xx) / S
        self.y = (yy - Y0) / S
        uc = np.clip(self.u, 0, self.ub)
        self.t, self.b = self.top(uc).astype(np.float32), self.bot(uc).astype(np.float32)
        self.half = np.maximum((self.b - self.t) / 2, 1e-4)
        self.v = (self.y - (self.b + self.t) / 2) / self.half
        # The outline, a hair soft.
        d = np.minimum(self.y - self.t, self.b - self.y) * S
        self.inside = np.clip(d / 2.2 + 0.5, 0, 1) * (self.u > 0) * (self.u < self.ub + 0.002)

    # ---- Fins --------------------------------------------------------------------------------------------------
    def ray_fin(self, base, ang, length, n, web=0.34, ray=0.85, bend=0.0, fork=0.0, spiny=False, width=7, ragged=0.05, on=None):
        """base: (u0, edge0, u1, edge1) with edge -1 top, 1 bottom or anything between; ang: degrees at both ends, 0 points to the tail and
        90 away from the back; length: list along the fin."""
        u0, e0, u1, e1 = base
        k = np.linspace(0, 1, n)
        us, es = u0 + (u1 - u0) * k, e0 + (e1 - e0) * k
        mid, hf = (self.top(us) + self.bot(us)) / 2, (self.bot(us) - self.top(us)) / 2
        bx, by = us, mid + hf * es * 0.94
        a = np.radians(np.interp(k, np.linspace(0, 1, len(ang)), ang))
        ln = PchipInterpolator(np.linspace(0, 1, len(length)), length)(k) * (1 + ragged * (self.rng.random(n) - 0.5))
        sg = -1 if (e0 + e1) < 0 else 1
        if on is not None:
            sg = on
        m = 14
        rays = []
        for i in range(n):
            s = np.linspace(0, 1, m)
            aa = a[i] - bend * s
            stepx, stepy = np.cos(aa), sg * np.sin(aa)
            x = bx[i] + np.concatenate([[0], np.cumsum(stepx[:-1])]) * ln[i] / (m - 1)
            y = by[i] + np.concatenate([[0], np.cumsum(stepy[:-1])]) * ln[i] / (m - 1)
            rays.append((x, y))
        web_s, ray_s = Sheet(), Sheet()
        for i in range(n - 1):
            (ax, ay), (cx, cy) = rays[i], rays[i + 1]
            # Skin hangs a little between the tips.
            tip = 1 - (0.16 if spiny else 0.035)
            mx, my = (ax[-1] + cx[-1]) / 2, (ay[-1] + cy[-1]) / 2
            rx, ry = (ax[0] + cx[0]) / 2, (ay[0] + cy[0]) / 2
            mx, my = rx + (mx - rx) * tip, ry + (my - ry) * tip
            web_s.poly(np.concatenate([ax, [mx], cx[::-1]]), np.concatenate([ay, [my], cy[::-1]]))
        for i, (x, y) in enumerate(rays):
            j = int(m * 0.55)
            w = width * (0.6 + 0.4 * ln[i] / ln.max())
            if spiny or n < 5:
                ray_s.line(x, y, w * 1.25, w * 0.35)
            else:
                ray_s.line(x[:j + 1], y[:j + 1], w, w * 0.6)
                # Soft rays split towards the edge.
                sp = 0.33 * (np.hypot(rays[min(i + 1, n - 1)][0][-1] - rays[max(i - 1, 0)][0][-1], rays[min(i + 1, n - 1)][1][-1] - rays[max(i - 1, 0)][1][-1])) / 2
                nx, ny = -(y[-1] - y[j]), x[-1] - x[j]
                nl = max(1e-6, np.hypot(nx, ny))
                s = np.linspace(0, 1, m - j) ** 1.4
                for q in (-0.75, 0.75):
                    ray_s.line(x[j:] + nx / nl * sp * q * s, y[j:] + ny / nl * sp * q * s, w * 0.6, w * 0.25)
        web_a, ray_a = web_s.get(1.5), ray_s.get(0.9)
        # Joints along the rays and thinner skin at the edge.
        speck = 0.86 + 0.14 * np.sin(self.u * 520 + self.y * 260)
        d = web_a * web * (0.85 + 0.25 * noise(self.rng, 40).clip(-1, 1)) + ray_a * (ray - web) * speck
        keep = 1 - self.fins * 0.35
        self.fin_d = np.maximum(getattr(self, 'fin_d', 0), d * keep)
        self.fins = np.maximum(self.fins, web_a)
        self.cover = np.maximum(self.cover, np.maximum(web_a * 0.62, ray_a * 0.95))

    # ---- Body --------------------------------------------------------------------------------------------------
    def body(self):
        s, u, v = self.s, self.u, self.v
        gill = s.get('gill', 0.23)
        thick = np.sqrt(np.clip(1 - v * v, 0, 1))
        base = s.get('tone', 0.50) + 0.13 * thick - 0.10 * smooth(0.55, 1.0, np.abs(v))
        base += 0.05 * noise(self.rng, 90).clip(-1.5, 1.5)
        head = 1 - smooth(gill - 0.012, gill + 0.012, u + 0.035 * v * v)
        n = s.get('scales', 60)
        if n:
            # Scales in slanted rows, each a small shell brighter at its rim.
            depth = max(float((self.b - self.t).max()), 0.02)
            rows = n * depth / 0.92
            p, q = (u - 0.012 * v * v) * n, np.arcsin(np.clip(v, -1, 1)) / np.pi * rows * 1.12
            r = np.round(q)
            best = np.zeros_like(u)
            for dr in (0, 1, -1):
                rr = r + dr
                off = 0.5 * (np.mod(rr, 2))
                c = np.floor(p - off) + off
                for dc in (0, 1):
                    du, dv = (p - (c + dc)), (q - rr) * 0.98
                    rad = np.hypot(du * 0.95, dv)
                    front = du > -0.15
                    rim = np.exp(-((rad - 0.72) / 0.11) ** 2) * front
                    best = np.maximum(best, rim)
            amp = s.get('scale_amp', 0.30) * (1 - head) * smooth(self.ub + 0.01, self.ub - 0.06, u) * smooth(1.0, 0.86, np.abs(v))
            flake = 0.75 + 0.25 * noise(self.rng, 26).clip(-1.5, 1.5)
            base += amp * (best * flake - 0.30)
        # Head: bony plates, smoother and brighter.
        base += head * (0.10 + 0.05 * noise(self.rng, 34).clip(-1.5, 1.5))
        if 'mark' in s:
            base *= 1 - s['mark'](self, u, v) * (1 - 0.35 * head)
        lines = Sheet()
        hl = lambda uu: ((self.bot(uu) + self.top(uu)) / 2, (self.bot(uu) - self.top(uu)) / 2)
        # Gill cover, in two arcs, and the bone behind the cheek.
        for du, w, g in ((0, 8, 1.0), (-0.055, 4, 0.6)):
            vv = np.linspace(-0.62, 0.96, 26)
            uu = gill + du + 0.030 * (1 - (vv - 0.1) ** 2) - 0.02
            m, h = hl(uu)
            lines.line(uu, m + h * vv, w * 0.5, w, 255 * g)
        # Mouth.
        mu, mv, ml = s.get('mouth', (0.004, 0.10, 0.055))
        uu = np.linspace(mu, mu + ml, 10)
        m0 = float(hl(max(mu, 0.004))[0]) + float(hl(max(mu, 0.004))[1]) * mv
        yy = m0 + s.get('jaw', 0.35) * (uu - mu) * 0.8
        cut = Sheet()
        cut.line(uu, yy, 7, 4)
        # Along the side.
        lat = Sheet()
        for uu in np.arange(gill + 0.01, self.ub - 0.005, 0.0095):
            m, h = hl(uu)
            vv = s.get('lateral', -0.12) * (1 - smooth(gill, self.ub, uu)) - 0.05
            lat.line([uu, uu + 0.0055], [m + h * vv, m + h * vv], 4, 4)
        line = lines.get(1.2)
        shade = gaussian_filter(line, 9)
        d = base + line * 0.30 - shade * 0.22 + lat.get(0.8) * 0.28 * (n > 0)
        d *= 1 - cut.get(1.0) * 0.85
        # Rim: the edge of a body prints crisp.
        edge = np.clip(1 - np.minimum(self.y - self.t, self.b - self.y) * S / 7, 0, 1)
        d += edge * 0.16
        # Eye.
        eu, ev, er = s.get('eye', (0.085, -0.25, 0.021))
        m, h = hl(eu)
        ax, ay = px(eu, m + h * ev)
        yy, xx = np.mgrid[0:H, 0:W]
        r = np.hypot(xx - ax, yy - ay) / (er * S)
        ring = smooth(1.12, 1.0, r)
        iris = 0.80 + 0.12 * np.sin(np.arctan2(yy - ay, xx - ax) * 23)
        eye = np.where(r > 0.56, iris, 0.02)
        eye = np.where(np.hypot(xx - ax + er * S * 0.18, yy - ay + er * S * 0.20) < er * S * 0.15, 1.0, eye)
        socket = smooth(1.45, 1.05, r) * (1 - ring)
        d = d * (1 - socket * 0.55)
        d = d * (1 - ring) + eye * ring
        self.body_d = np.clip(d, 0.02, 1)

    def skeleton(self):
        s = self.s
        gill = s.get('gill', 0.23)
        sh, sk = Sheet(), Sheet()
        hl = lambda uu: ((self.bot(uu) + self.top(uu)) / 2, (self.bot(uu) - self.top(uu)) / 2)
        n = s.get('verts', 44)
        us = np.linspace(gill - 0.01, self.ub + 0.004, n)
        sp = lambda uu: float(hl(uu)[0] - hl(uu)[1] * 0.16 * (1 - smooth(gill, self.ub, uu)))
        belly = s.get('belly', gill + (self.ub - gill) * 0.45)
        for i, uu in enumerate(us):
            m, h = hl(uu)
            y = sp(uu)
            w = 15 - 8 * i / n
            q = (us[1] - us[0]) * 0.36
            sh.line([uu - q, uu + q], [y, y], w, w * 0.92, 235)
            sh.dot(uu + q, y, w * 0.60 / S, 255)
            # Spines above and below, leaning to the tail.
            k = 1 - 0.55 * (i / n)
            up = (y - float(self.top(min(uu + 0.03, self.ub)))) * 0.80
            t = np.linspace(0, 1, 8)
            sh.line(uu + 0.035 * k * t ** 0.8, y - up * t, 5.5, 2, 200)
            dn = (float(self.bot(min(uu + 0.03, self.ub))) - y)
            if uu > belly:
                sh.line(uu + 0.035 * k * t ** 0.8, y + dn * 0.80 * t, 5.5, 2, 200)
            elif i % 1 == 0:
                # Ribs hold the belly.
                sh.line(uu + 0.045 * np.sin(t * 1.9), y + dn * 0.86 * t, 5, 1.6, 175)
        # Skull and jaws as light plates.
        vv = np.linspace(0, 1, 30)
        uu = 0.02 + (gill - 0.03) * vv
        m, h = hl(uu)
        sk.poly(np.concatenate([uu, uu[::-1]]), np.concatenate([m - h * 0.80, (m + h * 0.10)[::-1]]), 150)
        sk.line(uu[2:24], (m + h * 0.62)[2:24], 11, 15, 190)
        sk.line(uu[4:26], (m - h * 0.02)[4:26], 8, 12, 150)
        # Tail plates.
        m, h = hl(self.ub)
        for a in np.linspace(-1, 1, 7):
            sh.line([self.ub - 0.012, self.ub + 0.030], [m, m + a * h * 1.0], 10, 7, 210)
        self.bones = np.maximum(sh.get(1.4), sk.get(5) * 0.7) * self.near()

    def near(self):
        d = np.minimum(self.y - self.t, self.b - self.y) * S
        return np.clip(d / 6 + 1.0, 0, 1)

    def finish(self):
        ins = self.inside
        fin_d = getattr(self, 'fin_d', np.zeros((H, W)))
        front = getattr(self, 'front', None)
        d = fin_d * (1 - ins) + self.body_d * ins
        if front is not None:
            d = d * (1 - front[1] * 0.5) + front[0]
            self.cover = np.maximum(self.cover, front[1] * 0.6)
        cover = np.maximum(self.cover, ins)
        fins = self.fins * (1 - ins)
        g = 1 + 0.05 * self.rng.standard_normal((H, W))
        a = np.stack([np.clip(d * g, 0, 1), np.clip(self.bones, 0, 1), np.clip(fins, 0, 1), np.clip(cover, 0, 1)], -1)
        # Outside, keep the nearest density so that edges do not darken when made smaller.
        im = Image.fromarray((a * 255).astype(np.uint8), 'RGBA')
        ch = [c.resize((W // 2, H // 2), Image.LANCZOS) for c in im.split()]
        return Image.merge('RGBA', ch)

    def pectoral(self, u, e, ang, length, n=11, width=6):
        """The near side fin lies over the body."""
        k = (self.fins.copy(), self.cover.copy(), getattr(self, 'fin_d', np.zeros((H, W))).copy())
        self.fins, self.cover, self.fin_d = np.zeros((H, W), np.float32), np.zeros((H, W), np.float32), np.zeros((H, W), np.float32)
        self.ray_fin((u, e - 0.10, u + 0.006, e + 0.10), ang, length, n, web=0.20, ray=0.55, width=width, on=1)
        f = getattr(self, 'front', (0, 0))
        self.front = (np.maximum(f[0], self.fin_d * 0.9), np.maximum(f[1], self.cover))
        self.fins, self.cover, self.fin_d = k


from species import ALL  # noqa: E402

if __name__ == '__main__':
    out = sys.argv[1]
    names = sys.argv[2:] or list(ALL)
    for n in names:
        f = Fish(n, ALL[n])
        for fin in ALL[n]['fins']:
            fin(f)
        f.body()
        f.skeleton()
        if 'extra' in ALL[n]:
            ALL[n]['extra'](f)
        f.finish().save('%s/%s.png' % (out, n))
        print(n, flush=True)
