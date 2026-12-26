"""The six halls: the rose window that is also the target, and the floor with the light that falls on it."""
import sys
from glass import *

R1, R2, R3, R4 = 1.0, 1.07 / 1.6, 0.54 / 1.6, 0.17 / 1.6

# outer ring (two tones), pale ring (two tones), inner ring (two tones), button, small lights, petals, pattern
HALLS = [
    dict(name='frost',   outer=('#1f55a8', '#123a80'), pale=('#dfe9f0', '#b9d3e6'), inner=('#2c6fc4', '#17458f'), eye='#fff3cf', dot='#8fd0ea', n=12, kind=0),
    dict(name='orchard', outer=('#1d7a55', '#0f5440'), pale=('#eaf0d8', '#c4ddb0'), inner=('#2f9a5c', '#12603f'), eye='#fff6d8', dot='#b9e07a', n=16, kind=1),
    dict(name='night',   outer=('#4a3a9c', '#2c2470'), pale=('#e6e0f4', '#c2b6e6'), inner=('#6a4fc0', '#3a2c88'), eye='#fdf2ff', dot='#9fb4ff', n=10, kind=2),
    dict(name='harbour', outer=('#12798c', '#0a5266'), pale=('#dcf0ee', '#a8dcd8'), inner=('#1c98a4', '#0c5f74'), eye='#fffbe0', dot='#7fe6d8', n=14, kind=3),
    dict(name='silver',  outer=('#5d6f86', '#3d4d64'), pale=('#eef0ee', '#cdd5da'), inner=('#74889f', '#47586f'), eye='#ffffff', dot='#a9c4dc', n=8, kind=4),
    dict(name='aurora',  outer=('#1b4f9c', '#0f7a78'), pale=('#e0f2f2', '#bcd8f2'), inner=('#5a48b8', '#1d8f8a'), eye='#fff8e0', dot='#8ff0c8', n=18, kind=5),
]


def rose(h):
    """The rose window as a Window 200 units wide; ring edges lie where the target's rings are."""
    w = Window(208, 208)
    c = 104
    P = lambda r, a: (c + 100 * r * np.cos(a), c + 100 * r * np.sin(a))
    n, k = h['n'], h['kind']
    st = 2 * np.pi / n
    o, p, q = h['outer'], h['pale'], h['inner']
    w.circle(c, c, 100, o[0], 180)
    # outer ring
    for i in range(n):
        a = i * st
        arc = lambda r, a0, a1, m=10: [P(r, t) for t in np.linspace(a0, a1, m)]
        w.pane(arc(R1, a, a + st) + arc(R2, a + st, a), o[i % 2], False, a)
        m = (R1 + R2) / 2
        if k in (0, 3):     # roundels
            x, y = P(m, a + st / 2)
            w.circle(x, y, 100 * (R1 - R2) * 0.33, h['dot'])
            w.circle(x, y, 100 * (R1 - R2) * 0.14, p[0] if k == 0 else o[1])
        elif k in (1, 5):   # leaves
            w.pane([P(R2 + 0.02, a + st / 2) + (1,), P(m, a + st * 0.24), P(R1 - 0.03, a + st / 2) + (1,), P(m, a + st * 0.76)], h['dot'] if i % 2 or k == 1 else p[1])
        elif k == 2:        # stars
            pts = []
            x, y = P(m, a + st / 2)
            for j in range(12):
                rr = 100 * (R1 - R2) * (0.40 if j % 2 == 0 else 0.17)
                pts.append((x + rr * np.cos(a + j * np.pi / 6), y + rr * np.sin(a + j * np.pi / 6), 1))
            w.pane(pts, h['dot'], False)
        else:               # diamonds of plain painted glass
            w.pane([P(R2 + 0.03, a + st / 2), P(m, a + st * 0.2), P(R1 - 0.03, a + st / 2), P(m, a + st * 0.8)], h['dot'], False)
            w.pane([P(R2 + 0.1, a + st / 2), P(m, a + st * 0.36), P(R1 - 0.1, a + st / 2), P(m, a + st * 0.64)], o[1], False)
    # pale ring: petals, calm, so stones stand out
    m2 = n if n <= 12 else n // 2
    s2 = 2 * np.pi / m2
    for i in range(m2):
        a = i * s2 + s2 / 2
        w.pane([P(R2, t) for t in np.linspace(a, a + s2, 12)] + [P(R3, t) for t in np.linspace(a + s2, a, 12)], p[0], False, a)
        if k in (0, 2, 4):
            w.pane([P(R3, a + s2 * 0.0) + (1,), P((R2 + R3) / 2, a - s2 * 0.24), P(R2, a) + (1,), P((R2 + R3) / 2, a + s2 * 0.24)], p[1])
        else:
            w.pane([P(R3, a - s2 * 0.2) + (1,), P(R2, a) + (1,), P(R3, a + s2 * 0.2) + (1,)], p[1])
    # inner ring
    m3 = max(6, m2 // 2 * 2 // (1 if m2 <= 10 else 2))
    s3 = 2 * np.pi / m3
    for i in range(m3):
        a = i * s3
        w.pane([P(R3, t) for t in np.linspace(a, a + s3, 12)] + [P(R4, t) for t in np.linspace(a + s3, a, 8)], q[i % 2], False, a)
        x, y = P((R3 + R4) / 2, a + s3 / 2)
        if m3 <= 8:
            w.circle(x, y, 100 * (R3 - R4) * 0.24, h['dot'], 24)
    w.circle(c, c, 100 * R4, h['eye'], 40)
    # rings of heavier lead are painted in by the renderer through doubled borders
    for i in range(n):
        a = i * st + st / 2
        for d in (-1, 1):
            w.brush([P(R2 + 0.03, a + d * st * 0.40), P((R1 + R2) / 2, a + d * st * 0.36), P(R1 - 0.03, a + d * st * 0.40)], 0.9, 0.55)
    return w


def rose_picture(h, size=1024):
    im = rose(h).render(size / 208, lead=0.95, seed=h['n'], back=lambda a, b: np.full((a, b), 0.92, np.float32) + 0.07 * noise(a, b, a / 6, 4, 3), depth=0.6, bloom=0.22, solder=True, light=1.25)
    # Heavier rings where the scoring circles are.
    n = im.shape[0]
    y, x = np.mgrid[0:n, 0:n].astype(np.float32)
    d = np.hypot(x - n / 2 + .5, y - n / 2 + .5) / (n * 100 / 208)
    for r, wd in ((R1, 0.024), (R2, 0.017), (R3, 0.017), (R4, 0.013)):
        t = (d - r) / wd
        cov = np.clip((1 - np.abs(t)) * wd * n * 0.4, 0, 1)
        ang = np.arctan2(y - n / 2, x - n / 2)
        nz = np.sqrt(np.clip(1 - t * t, 0, 1))
        up = -np.sin(ang) * 0.75 - np.cos(ang) * 0.45
        s = 0.17 + 0.16 * nz + 0.42 * np.clip(up * t * 1.1 + nz * 0.55 - 0.35, 0, 1) ** 2
        col = s[..., None] * np.array([0.88, 0.95, 1.08])
        im[..., :3] = im[..., :3] * (1 - cov[..., None]) + col * cov[..., None]
        im[..., 3] = np.maximum(im[..., 3], cov)
    return im


def lancet(h, seed=0):
    """A tall side window; only its light is ever seen."""
    w = Window(60, 180)
    o, p, q = h['outer'], h['pale'], h['inner']
    r = np.random.default_rng(seed)
    w.pane([(3, 177, 1), (3, 40, 1), (12, 16), (30, 3, 1), (48, 16), (57, 40, 1), (57, 177, 1)], o[0])
    cols = [o[0], q[0], h['dot'], '#c23a4a', '#e0a83a', o[1], p[1]]
    for row in range(7):
        for c in range(4):
            y0, x0 = 30 + row * 21, 3 + c * 13.5
            w.pane([(x0, y0), (x0 + 13.5, y0), (x0 + 13.5, y0 + 21), (x0, y0 + 21)], cols[int(r.integers(0, 7))], False)
    for i in range(3):
        cy = 52 + i * 44
        w.circle(30, cy, 17, p[0]); w.circle(30, cy, 13, [q[0], '#b8283c', '#d89a30'][i])
        for j in range(6):
            a = j * np.pi / 3
            w.pane([(30, cy, 1), (30 + 7 * np.cos(a - .35), cy + 7 * np.sin(a - .35)), (30 + 12 * np.cos(a), cy + 12 * np.sin(a), 1), (30 + 7 * np.cos(a + .35), cy + 7 * np.sin(a + .35))], [p[0], h['dot']][j % 2])
    return w


X0, X1, Z0, Z1 = -5.0, 5.0, -5.0, 19.0


def ground(h, W=1024, H=2048):
    """Floor and ice from above; row 0 is the far end. Straight colours, as lit."""
    yy, xx = np.mgrid[0:H, 0:W].astype(np.float32)
    X = X0 + (xx + .5) / W * (X1 - X0)
    Z = Z1 - (yy + .5) / H * (Z1 - Z0)
    r = np.random.default_rng(h['n'])
    # worn flagstones
    a = 0.62
    row = np.floor(Z / a)
    sh = (row.astype(int) * 37 % 17) / 17 * 0.9
    col = np.floor((X + sh) / 0.9)
    fx, fz = (X + sh) / 0.9 - col, Z / a - row
    j = np.minimum(np.minimum(fx, 1 - fx) * 0.9, np.minimum(fz, 1 - fz) * a)
    tone = r.uniform(0.75, 1.15, (200, 60))[(row.astype(int) + 60) % 200, (col.astype(int) + 30) % 60]
    n = noise(H, W, 40, 5, 5)
    stone = (0.036 * tone * (1 + 0.16 * n))[..., None] * np.array([0.95, 0.97, 1.10], np.float32)
    joint = np.clip(j / 0.022, 0, 1)
    stone *= (0.35 + 0.65 * joint)[..., None]
    stone += (np.exp(-((j - 0.03) / 0.012) ** 2) * 0.012)[..., None]
    # ice: pale, a little deeper toward the sides, long faint sweeping marks
    lane = np.abs(X)
    tint = rgb(h['pale'][1])
    tint = tint / tint.mean()
    m = noise(H, W, 26, 9, 4, (6, 0.8))
    m2 = noise(H, W, 130, 10, 3)
    ice = (0.215 + 0.012 * m + 0.030 * m2)[..., None] * (0.55 + 0.45 * tint) * np.array([0.90, 1.0, 1.10], np.float32)
    ice *= (1 - 0.20 * np.clip((lane - 1.1) / 0.85, 0, 1) ** 2)[..., None]
    on = lane < 1.95
    base = np.where(on[..., None], ice, stone)
    # coloured light through the side windows, slanting in
    light = np.zeros((H, W, 3), np.float32)
    for i, (cx, cz, lean, s) in enumerate(((-3.4, 1.5, 0.75, 1), (-3.4, 6.3, 0.75, 2), (-3.4, 11.1, 0.75, 3), (-3.4, 15.9, 0.75, 4), (-3.4, -3.3, 0.75, 5),
                                           (3.9, -1.2, 0.75, 6), (3.9, 3.6, 0.75, 7), (3.9, 8.4, 0.75, 8), (3.9, 13.2, 0.75, 9))):
        t = lancet(h, s).render(3, lead=1.5, seed=s, back=lambda a, b: np.ones((a, b), np.float32), bloom=0.1, solder=False)
        t = (t[..., :3] ** 2.2) * t[..., 3:]
        blur = 4.0
        t = nd.gaussian_filter(t, (blur, blur, 0))
        L, wd = 5.2, 2.0
        # length runs across the floor and a little along it
        u = (X - cx) / L + 0.5
        v = ((Z - cz) - (X - cx) * lean * 0.45) / wd + 0.5
        ok = (u > 0) & (u < 1) & (v > 0) & (v < 1)
        px = np.stack([nd.map_coordinates(t[..., c], [np.clip((1 - u) * 540, 0, 539), np.clip(v * 180, 0, 179)], order=1) for c in range(3)], -1)
        light += px * ok[..., None] * (1.0 if cx < 0 else 0.55)
    light = nd.gaussian_filter(light, (2.2, 2.2, 0))
    light *= 1.5
    # it stays off the house and dims toward the middle of the ice
    keep = np.where(on, np.clip((lane - 0.35) / 1.6, 0, 1) ** 1.3 * 0.30, 1.0)
    hd = np.hypot(X, Z - 13)
    keep = keep * np.clip((hd - 1.75) / 0.6, 0.0, 1)
    out = base * (1 + np.where(on, 2.0, 9.0)[..., None] * light * keep[..., None]) + light * keep[..., None] * np.where(on, 0.10, 0.10)[..., None]
    # shadow at the foot of the kerb
    e = np.abs(lane - 1.95)
    out *= (1 - 0.55 * np.exp(-(e / 0.10) ** 2))[..., None]
    out *= (0.75 + 0.25 * np.clip((Z + 5) / 8, 0, 1))[..., None]
    return np.clip(out, 0, 1) ** (1 / 2.2)


def jpg(a, path, q=90):
    Image.fromarray((np.clip(a[..., :3], 0, 1) * 255 + .5).astype(np.uint8)).save(path, quality=q, subsampling=0)


if __name__ == '__main__':
    out = sys.argv[1]
    only = [int(x) for x in sys.argv[2:]] or range(6)
    for i in only:
        h = HALLS[i]
        im = rose_picture(h)
        jpg(im[..., :3] * im[..., 3:], f'{out}/rose{i}.jpg', 90)
        jpg(ground(h), f'{out}/ground{i}.jpg', 88)
        print(h['name'])
