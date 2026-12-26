"""A small carpet drawing board: pictures are made of whole knots, never of half-tones."""
import numpy as np
from PIL import Image

INK = {
    'K': (52, 36, 32), 'W': (238, 225, 198), 'R': (170, 48, 40), 'r': (124, 30, 30), 'B': (32, 54, 92), 'b': (52, 84, 122), 'S': (118, 158, 176),
    'Y': (222, 164, 58), 'y': (240, 200, 110), 'G': (92, 108, 54), 'g': (138, 150, 92), 'D': (48, 70, 46), 'C': (188, 140, 90), 'c': (214, 178, 128),
    'P': (212, 138, 122), 'A': (96, 46, 72), 'O': (204, 98, 52), 'N': (118, 78, 50), 'n': (150, 106, 70), 'F': (226, 178, 138), 'M': (150, 142, 132), 'm': (184, 176, 162),
    # Three colours of whoever owns the thing, changed when it is drawn.
    'T': (250, 0, 0), 't': (120, 0, 0), 'l': (250, 120, 120),
}
SEED = np.random.default_rng(4)


class Grid:
    def __init__(self, w=36, h=36):
        self.w, self.h = w, h
        self.a = np.full((h, w), '.', dtype='<U1')

    def px(self, x, y, c):
        if 0 <= x < self.w and 0 <= y < self.h: self.a[int(y), int(x)] = c
        return self

    def rect(self, x, y, w, h, c):
        self.a[max(0, y):max(0, y + h), max(0, x):max(0, x + w)] = c
        return self

    def poly(self, pts, c):
        """Fills every knot whose middle lies inside."""
        n = len(pts)
        for y in range(self.h):
            for x in range(self.w):
                px, py, inside = x + .5, y + .5, False
                for i in range(n):
                    (x0, y0), (x1, y1) = pts[i], pts[(i + 1) % n]
                    if (y0 > py) != (y1 > py) and px < (x1 - x0) * (py - y0) / (y1 - y0) + x0: inside = not inside
                if inside: self.a[y, x] = c
        return self

    def oval(self, cx, cy, rx, ry, c):
        for y in range(self.h):
            for x in range(self.w):
                if ((x + .5 - cx) / rx) ** 2 + ((y + .5 - cy) / ry) ** 2 <= 1: self.a[y, x] = c
        return self

    def line(self, x0, y0, x1, y1, c, w=1):
        n = int(max(abs(x1 - x0), abs(y1 - y0), 1))
        for i in range(n + 1):
            x, y = round(x0 + (x1 - x0) * i / n), round(y0 + (y1 - y0) * i / n)
            for k in range(w): self.px(x + k, y, c)
        return self

    def steps(self, cx, top, bottom, half, c, run=2):
        """A stepped pyramid, the oldest shape on any carpet."""
        rows = bottom - top
        for i in range(rows):
            k = int(((i // run) * run + run) * half / rows)
            self.rect(int(cx - k), top + i, 2 * k + (1 if cx != int(cx) else 0), 1, c)
        return self

    def art(self, x, y, rows, flip=False):
        for j, r in enumerate(rows.strip('\n').split('\n')):
            if flip: r = r[::-1]
            for i, c in enumerate(r):
                if c not in ' .': self.px(x + i, y + j, c)
        return self

    def mirror(self):
        """The left half again on the right."""
        for x in range(self.w // 2): self.a[:, self.w - 1 - x] = self.a[:, x]
        return self

    def flip(self):
        self.a = self.a[:, ::-1].copy()
        return self

    def put(self, o, x=0, y=0):
        for j in range(o.h):
            for i in range(o.w):
                if o.a[j, i] != '.': self.px(x + i, y + j, o.a[j, i])
        return self

    def swap(self, **k):
        b = self.a.copy()
        for f, t in k.items(): self.a[b == f] = t
        return self

    def rim(self, c='K', only=None):
        """One knot of outline around everything, as weavers do so that colours do not run together."""
        f = self.a != '.'
        o = np.zeros_like(f)
        o[1:] |= f[:-1]; o[:-1] |= f[1:]; o[:, 1:] |= f[:, :-1]; o[:, :-1] |= f[:, 1:]
        self.a[o & ~f] = c
        return self

    def copy(self):
        g = Grid(self.w, self.h)
        g.a = self.a.copy()
        return g

    def rgba(self):
        o = np.zeros((self.h, self.w, 4), np.uint8)
        for c, v in INK.items(): o[self.a == c] = v + (255,)
        return o


TEAMS = {'red': ((176, 44, 40), (112, 24, 30), (226, 130, 110)), 'gold': ((226, 160, 40), (150, 92, 24), (246, 212, 130)), 'plum': ((118, 50, 96), (70, 26, 60), (190, 130, 170)),
         'teal': ((24, 138, 132), (12, 82, 86), (130, 204, 188)), 'coal': ((58, 52, 58), (30, 26, 32), (150, 142, 146)), 'ivory': ((240, 230, 208), (168, 150, 122), (255, 250, 236))}


def dress(im, team):
    im = im.copy()
    for key, col in zip(((250, 0, 0), (120, 0, 0), (250, 120, 120)), TEAMS[team]):
        im[(im[..., 0] == key[0]) & (im[..., 1] == key[1]) & (im[..., 2] == key[2]) & (im[..., 3] > 0)] = col + (255,)
    return im


def sheet(names, grids, path, zoom=6, across=8, ground=(150, 158, 112)):
    """A page to look at while drawing."""
    from PIL import ImageDraw
    cw, ch = max(g.w for g in grids) * zoom + 8, max(g.h for g in grids) * zoom + 20
    rows = (len(grids) + across - 1) // across
    page = Image.new('RGB', (cw * across, ch * rows), ground)
    d = ImageDraw.Draw(page)
    teams = list(TEAMS)
    for i, (n, g) in enumerate(zip(names, grids)):
        im = Image.fromarray(dress(g.rgba(), teams[i % 6])).resize((g.w * zoom, g.h * zoom), 0)
        page.paste(im, (i % across * cw + 4, i // across * ch + 16), im)
        d.text((i % across * cw + 4, i // across * ch + 2), n, fill=(0, 0, 0))
    page.save(path)
