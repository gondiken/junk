"""Marbled paper, made the way it is made: drops of pigment that push each other aside, then drawn with a stick and a comb.
Every sheet is a list of moves; each point of the sheet is followed back through them to the drop it came from.
Sheets repeat without a seam. Lengths are in sheet widths."""
import numpy as np
from numba import njit, prange

DROP, TINE_H, TINE_V, WAVE_H, WAVE_V, SPIN, PETAL = range(7)


@njit(parallel=True, fastmath=True, cache=True)
def render(ops, base, w, h, tall, ss, seed):
    out = np.zeros((h, w, 3), np.float32)
    n = len(ops)
    for yy in prange(h):
        for xx in range(w):
            acc0 = acc1 = acc2 = 0.0
            for s in range(ss * ss):
                x = (xx + (s % ss + .5) / ss) / w
                y = (yy + (s // ss + .5) / ss) / h * tall
                c0, c1, c2 = base[0], base[1], base[2]
                tone = 1.0
                for i in range(n - 1, -1, -1):
                    k = int(ops[i, 0])
                    a, b, r = ops[i, 1], ops[i, 2], ops[i, 3]
                    if k == 0:
                        dx = x - a; dx -= np.round(dx)
                        dy = y - b; dy -= np.round(dy / tall) * tall
                        d2 = dx * dx + dy * dy
                        if d2 < r * r:
                            c0, c1, c2 = ops[i, 4], ops[i, 5], ops[i, 6]
                            t = d2 / (r * r)
                            tone = 1.035 - .02 * t - .12 * t ** 9
                            break
                        far = max(abs(dx) * 2, abs(dy) / tall * 2)
                        if far < 1:
                            win = 1.0 if far < .5 else (1 - far) * 2
                            win = win * win * (3 - 2 * win)
                            f = 1 - (1 - np.sqrt(1 - r * r / d2)) * win
                            x = a + dx * f; y = b + dy * f
                    elif k == 1:  # a row of teeth along x: first at a, every b, moved r, sharpness c
                        d = (y - a) / b; d = abs(d - np.round(d)) * b
                        x -= r * np.exp(-d / ops[i, 4])
                    elif k == 2:
                        d = (x - a) / b; d = abs(d - np.round(d)) * b
                        y -= r * np.exp(-d / ops[i, 4])
                    elif k == 3:  # the whole sheet swayed: x moved by a sine of y
                        x -= r * np.sin(2 * np.pi * (y / tall * b) + a)
                    elif k == 4:
                        y -= r * np.sin(2 * np.pi * x * b + a)
                    elif k == 6:  # the stick drawn in between the petals of a round drop: n petals, c the reach, turned
                        dx = x - a; dx -= np.round(dx)
                        dy = y - b; dy -= np.round(dy / tall) * tall
                        d = np.sqrt(dx * dx + dy * dy) + 1e-9
                        t = np.arctan2(dy, dx) + ops[i, 5]
                        q = abs(np.cos(t * r * .5)) ** .45
                        f = 1 + (.95 - q) * ops[i, 6] * np.exp(-(d / ops[i, 4]) ** 4)
                        x = a + dx * f; y = b + dy * f
                    else:  # a whirl at a, b
                        dx = x - a; dx -= np.round(dx)
                        dy = y - b; dy -= np.round(dy / tall) * tall
                        d = np.sqrt(dx * dx + dy * dy)
                        g = -r * np.exp(-(d / ops[i, 4]) ** 2)
                        ca, sa = np.cos(g), np.sin(g)
                        x = a + dx * ca - dy * sa; y = b + dx * sa + dy * ca
                acc0 += c0 * tone; acc1 += c1 * tone; acc2 += c2 * tone
            k = 1.0 / (ss * ss)
            out[yy, xx, 0] = acc0 * k; out[yy, xx, 1] = acc1 * k; out[yy, xx, 2] = acc2 * k
    return out


def rgb(h):
    h = h.lstrip('#')
    return [int(h[i:i + 2], 16) / 255 for i in (0, 2, 4)]


class Sheet:
    def __init__(self, base, seed=1, tall=1.0):
        self.base, self.ops, self.tall, self.rng = np.array(rgb(base)), [], tall, np.random.default_rng(seed)

    def drop(self, x, y, r, c):
        self.ops.append([DROP, x % 1, y % self.tall, r] + rgb(c)); return self

    def rain(self, n, colours, r0, r1=None):
        """n drops of each colour in turn, spread evenly, sizes between r0 and r1."""
        pts = []
        for c in colours:
            for _ in range(n):
                best, bd = None, -1
                for _ in range(6):
                    p = self.rng.random(2) * [1, self.tall]
                    d = min([np.hypot((p[0] - q[0] + .5) % 1 - .5, (p[1] - q[1] + self.tall / 2) % self.tall - self.tall / 2) for q in pts[-60:]] or [9])
                    if d > bd: best, bd = p, d
                pts.append(best)
                self.drop(best[0], best[1], self.rng.uniform(r0, r1 or r0), c)
        return self

    def tines(self, axis, gap, move, sharp, at=0., both=False):
        """A comb across the sheet, its teeth gap apart; both: every second tooth the other way."""
        k = TINE_H if axis == 'h' else TINE_V
        if both:
            self.ops.append([k, at, gap * 2, move, sharp, 0, 0]); self.ops.append([k, at + gap, gap * 2, -move, sharp, 0, 0])
        else: self.ops.append([k, at, gap, move, sharp, 0, 0])
        return self

    def sway(self, axis, amount, waves, phase=0.):
        self.ops.append([WAVE_H if axis == 'h' else WAVE_V, phase, waves, amount, 0, 0, 0]); return self

    def whirl(self, x, y, turn, r):
        self.ops.append([SPIN, x % 1, y % self.tall, turn, r, 0, 0]); return self

    def petals(self, x, y, n, reach, turn, deep=1.3):
        self.ops.append([PETAL, x % 1, y % self.tall, n, reach, turn, deep]); return self

    def paint(self, w, ss=2, grain=.018):
        im = render(np.array(self.ops, np.float64), self.base, w, int(w * self.tall), self.tall, ss, 0)
        # The pigment settles unevenly: fine grains and slow clouds.
        from scipy.ndimage import gaussian_filter
        g = gaussian_filter(self.rng.normal(0, 1, im.shape[:2]), .8, mode='wrap'); g /= g.std()
        c = gaussian_filter(self.rng.normal(0, 1, im.shape[:2]), w * .03, mode='wrap'); c /= c.std()
        return np.clip(im * (1 + grain * g + .012 * c)[..., None], 0, 1)


def battal(base, cols, seed, n=26, r=(.03, .07), tall=1.):
    s = Sheet(base, seed, tall)
    return s.rain(int(n * tall), cols, *r)


def gelgit(base, cols, seed, tall=1., gap=1 / 16, n=26, r=(.03, .06)):
    return battal(base, cols, seed, n, r, tall).tines('v', gap, .16, gap * .32, both=True)


def comb(base, cols, seed, tall=1., gap=1 / 16, fine=1 / 40):
    return gelgit(base, cols, seed, tall, gap).tines('h', fine, .035, fine * .42)


def nest(base, cols, seed, across=4):
    s = gelgit(base, cols, seed, 1., 1 / 16)
    for i in range(across):
        for j in range(across): s.whirl((i + .5) / across, (j + .5) / across, 5.5, .33 / across)
    return s


def shawl(base, cols, seed, waves=3):
    s = gelgit(base, cols, seed, 1., 1 / 12)
    return s.sway('h', .06, waves).sway('v', .05, waves).tines('h', 1 / 6, .10, .03, both=True)


def save(im, path, q=92):
    from PIL import Image
    Image.fromarray((np.clip(im, 0, 1) * 255 + .5).astype(np.uint8)).save(path, **({'quality': q} if path.endswith('jpg') else {}))
