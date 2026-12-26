"""The tops of the glass stones, seen from above. Red: lead. Green: brightness of the glass. Blue: how much of the second colour."""
import sys
from glass import *

C = 100


def P(r, a):
    return (C + 100 * r * np.cos(a), C + 100 * r * np.sin(a))


def ring(w, r0, r1, n, cols, off=0.0):
    s = 2 * np.pi / n
    for i in range(n):
        a = i * s + off
        w.pane([P(r1, t) for t in np.linspace(a, a + s, 10)] + [P(r0, t) for t in np.linspace(a + s, a, 10)], cols[i % len(cols)], False, a)


def petals(w, r0, r1, n, wide, cols, off=0.0, tip=1):
    s = 2 * np.pi / n
    for i in range(n):
        a = i * s + off
        m = (r0 + r1) / 2
        w.pane([P(r0, a) + (1,), P(m, a - s * wide), P(r1, a) + ((1,) if tip else ()), P(m, a + s * wide)], cols[i % len(cols)])


A, B, D = '#c0c0c0', '#c000c0', '#707070'     # main colour, second colour, deep main colour


def star(w, r0, r1, n, col, off=0.0):
    w.pane([P(r1 if i % 2 == 0 else r0, off + i * np.pi / n) for i in range(2 * n)], col, False)


def design(k):
    w = Window(200, 200)
    w.circle(C, C, 98, A, 120)
    if k == 0:                       # plain wedges
        ring(w, 0, .98, 6, (A, D)); w.circle(C, C, 34, B)
    elif k == 1:                     # daisy
        ring(w, 0, .98, 8, (D,)); petals(w, .1, .95, 8, .36, (A,)); w.circle(C, C, 26, B)
    elif k == 2:                     # compass
        ring(w, 0, .98, 8, (D, A)); star(w, .32, .95, 4, B); star(w, .2, .55, 4, A, np.pi / 4); w.circle(C, C, 20, B)
    elif k == 3:                     # snow
        ring(w, 0, .98, 6, (D,), np.pi / 6); petals(w, 0, .96, 6, .13, (B,)); petals(w, .42, .94, 6, .26, (A,), np.pi / 6); w.circle(C, C, 24, A)
    elif k == 4:                     # two rings
        ring(w, .62, .98, 12, (A, D)); ring(w, .28, .62, 6, (B, A), .26); w.circle(C, C, 28, D)
    elif k == 5:                     # whirl
        for i in range(7):
            a = i * 2 * np.pi / 7
            w.pane([P(.1, a) + (1,), P(.5, a + .45), P(.98, a + .55) + (1,), P(.98, a + 1.0), P(.98, a + 1.45) + (1,), P(.5, a + 1.2)], (A, D, B)[i % 3 if i < 6 else 1])
        w.circle(C, C, 25, B)
    elif k == 6:                     # rose
        ring(w, 0, .98, 5, (D,))
        for r, o, c in ((.92, 0, A), (.70, .63, D), (.52, 0, A), (.36, .63, B)):
            for i in range(5):
                a = o + i * 2 * np.pi / 5
                w.pane([P(0.05, a) + (1,), P(r * .8, a - .62), P(r, a), P(r * .8, a + .62)], c)
        w.circle(C, C, 17, B)
    elif k == 7:                     # honeycomb
        for q in range(-3, 4):
            for r in range(-3, 4):
                x, y = 33 * (q + r / 2), 28.6 * r
                if np.hypot(x, y) < 100:
                    w.pane([(C + x + 19 * np.cos(t), C + y + 19 * np.sin(t)) for t in np.arange(6) * np.pi / 3 + np.pi / 6], (A, D, B)[(q - r) % 3], False)
    elif k == 8:                     # sun
        ring(w, 0, .98, 16, (D, A)); star(w, .50, .95, 16, B); star(w, .42, .78, 16, A, .1); w.circle(C, C, 34, B)
    elif k == 9:                     # chequer
        for i in range(-4, 4):
            for j in range(-4, 4):
                w.pane([(C + i * 27, C + j * 27), (C + i * 27 + 27, C + j * 27), (C + i * 27 + 27, C + j * 27 + 27), (C + i * 27, C + j * 27 + 27)], (A, D, D, B)[(i + 2 * j) % 4], False)
        w.circle(C, C, 30, B)
    elif k == 10:                    # peacock
        ring(w, 0, .98, 10, (D,))
        for i in range(10):
            a = i * np.pi / 5
            x, y = P(.72, a)
            w.pane([P(.2, a - .1), P(.6, a - .25), P(.95, a), P(.6, a + .25), P(.2, a + .1)], A)
            w.circle(x, y, 10, B, 20)
        w.circle(C, C, 24, B)
    else:                            # crown of leaves
        ring(w, 0, .98, 12, (D, A)); petals(w, .3, .97, 12, .34, (B, A)); petals(w, 0, .5, 6, .3, (A, B), .2); w.circle(C, C, 18, B)
    return w


def picture(k, size=384):
    im = design(k).render(size / 200, lead=2.6, seed=40 + k, back=lambda a, b: np.ones((a, b), np.float32), depth=0.5, bloom=0, solder=False, light=1.5)
    w = design(k)
    # Which panes carry the second colour, and where the lead runs.
    n = size
    rgbs = im[..., :3]
    sat = np.clip((rgbs[..., 0] - rgbs[..., 1]) / (rgbs.max(-1) + 1e-3) * 1.25, 0, 1)
    SS = 3
    ids = Image.new('I', (n * SS, n * SS), 0)
    d = ImageDraw.Draw(ids)
    for i, (poly, c, a, al) in enumerate(w.panes):
        d.polygon([(x * n * SS / 200, y * n * SS / 200) for x, y in poly], fill=i + 1)
    ids = np.array(ids)
    e = np.zeros(ids.shape, bool)
    e[:, 1:] |= ids[:, 1:] != ids[:, :-1]; e[1:] |= ids[1:] != ids[:-1]
    dist = nd.distance_transform_edt(~e) / (n * SS / 200)
    lead = np.clip((2.7 - dist) * 1.2 + .5, 0, 1)
    prof = np.sqrt(np.clip(1 - (dist / 2.7) ** 2, 0, 1))
    gy, gx = np.gradient(nd.gaussian_filter(prof, 2))
    shine = np.clip(0.35 + (-gx * .5 - gy * .85) * 5, 0, 1)
    f = lambda a: a.reshape(n, SS, n, SS).mean((1, 3))
    lead, shine = f(lead), f(shine)
    g = rgbs.max(-1)
    g = np.where(lead > .5, shine, g)
    return np.dstack([lead, g, sat * (lead < .5)])


if __name__ == '__main__':
    n = 12
    sheet = np.zeros((3 * 384, 4 * 384, 3), np.float32)
    for k in range(n):
        sheet[k // 4 * 384:k // 4 * 384 + 384, k % 4 * 384:k % 4 * 384 + 384] = picture(k)
    Image.fromarray((np.clip(sheet, 0, 1) * 255).astype(np.uint8)).save(sys.argv[1] + '/stones.jpg', quality=93, subsampling=0)
