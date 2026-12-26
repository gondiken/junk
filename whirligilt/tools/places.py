"""The five places: the inside of the bowls and the tables they stand on. Writes assets/bowl0-4.jpg and assets/table0-4.jpg."""
import sys, math, random
from lacquer import *
from PIL import Image
TAU = 2 * math.pi
W, H = 1024, 2048

def P(a, r): return (math.sin(a) * r, -math.cos(a) * r)

# ---- Bowls: 1024 across, the rim near 370 to 440 from the middle. Quiet in the middle, richer up the wall. -------------------------
def edge_rings(s):
    pass
def bowl0(s):
    rng = random.Random(4)
    s.dot(96, -120, 122, SHELL, .62)
    for k in range(9):
        a = k * TAU / 9 + .1; x, y = P(a, 470)
        for i in range(5):
            s.save(); s.move(x, y, a + math.pi + rng.uniform(-.12, .12)); blade(s, -30 + 15 * i, 0, rng.uniform(150, 260), rng.uniform(.25, .75), 9, .95); s.restore()
        s.save(); s.move(x, y, a + math.pi + .1); pampas(s, 0, 0, rng.uniform(210, 270), .5, rng, .95); s.restore()
def bowl1(s):
    for k in range(7):
        a = k * TAU / 7
        for w in range(6): s.brush([P(a + u * 1.35, 455 - 30 * w - 130 * u ** 2 * (1 - .10 * w)) for u in np.linspace(0, 1, 40)], taper(9 - w, .1, .4), GOLD, 1 - .11 * w, None, False)
        x, y = P(a + 1.18, 300); curl(s, x, y, 40, a + .2, 1.4, 8, 1, SHELL)
        for q in range(5): x, y = P(a + 1.30 + .05 * q, 272 - 22 * (q % 3)); s.dot(x, y, 5 - .5 * q, SHELL)
def bowl2(s):
    rng = random.Random(11)
    for k in range(3):
        a = k * TAU / 3 + .3; s.save(); s.move(0, 0, a)
        pts = [P(-.5, 470), P(-.15, 392), P(.25, 372), P(.7, 330), P(1.05, 345)]; q = branch(s, pts, 26, GOLD, .9, rng)
        branch(s, [q[30], P(.42, 300), P(.55, 262)], 12, GOLD, .9, rng); branch(s, [q[16], P(-.02, 318), P(-.12, 280)], 11, GOLD, .9, rng)
        for (t, r, z, c) in ((.42, 290, 38, SHELL), (.10, 392, 42, GOLD), (.72, 352, 40, RED), (-.14, 296, 32, GOLD), (1.02, 350, 30, SHELL), (-.32, 430, 40, SHELL), (.60, 250, 19, GOLD)): x, y = P(t, r); s.dot(x, y, z * 1.05, GOLD, 0); plum(s, x, y, z, rng.uniform(0, 6), c)
        s.restore()
def bowl3(s):
    rng = random.Random(5)
    for k in range(10):
        a = k * TAU / 10; r = 392 if k % 2 else 452; x, y = P(a, r); pine_spray(s, x, y, 118, a + math.pi + (.25 if k % 2 else -.2), GOLD, .95, 2.5, 25); pine_spray(s, *P(a + .16, r + 20), 84, a + math.pi + .7, RED, .8, 2.2, 19)
    for k in range(5):
        a = k * TAU / 5 + .3
        for w in range(3): s.brush([P(a + u, 236 + 17 * w) for u in np.linspace(.08 * w, .75 - .12 * w, 24)], taper(9, .2, .6), GOLD, .55 - .12 * w, None, False)
def bowl4(s):
    rng = random.Random(9)
    for k in range(6):
        a = k * TAU / 6; x, y = P(a, 372); s.brush([P(a + u, 440 - 60 * u * u) for u in np.linspace(.05, 1.02, 30)], taper(15, .3, .4), GOLD, .9)
        curl(s, x, y, 62, a + 2.2, 1.7, 14, 1, GOLD if k % 2 else RED); x, y = P(a + .34, 330); curl(s, x, y, 36, a + 1.2, 1.4, 9, -1, SHELL)
    for i in range(70):
        a = rng.uniform(0, TAU); r = rng.uniform(150, 300); s.dot(*P(a, r), rng.choice((2, 2, 3, 4)), rng.choice((GOLD, SHELL, SHELL)), rng.uniform(.5, 1))

# ---- Tables: 1024 by 2048, six bowls stand on each; the pictures run up from the foot of the sheet. ---------------------------------
def table0(s):
    rng = random.Random(2)
    s.dot(700, 330, 205, SHELL, 1); s.fill(ring(203, 209, 700, 330), GOLD)
    for (x, y, w) in ((560, 430, 620), (850, 250, 420), (180, 700, 560), (840, 980, 520), (250, 1330, 480)): cloud(s, x, y, w, GOLD, .55, 4, rng)
    for (bx, by, n, d) in ((40, 2050, 17, 1), (1000, 2050, 13, -1), (1010, 1360, 9, -1), (10, 1180, 9, 1)):
        for i in range(n):
            x = bx + rng.uniform(-60, 60) + d * i * 9; L = rng.uniform(420, 900) * (1 if by > 1500 else .62)
            (pampas(s, x, by, L, d * rng.uniform(.15, .55), rng, 1) if i % 3 else blade(s, x, by, L * .8, d * rng.uniform(.3, .8), 12, 1))
    for i in range(16): x, y = rng.uniform(60, 960), rng.uniform(1500, 1960); s.dot(x, y, 5, SHELL)
    for (x, y, a) in ((330, 520, .9), (470, 1120, -.7)):
        s.save(); s.move(x, y, a, .9)
        for t, l in ((1.25, 74), (1.8, 64)):
            for sd in (-1, 1): s.fill(turned(petal(l, 22, 0, 0, .72), sd * t, 0, -8), SHELL)
        s.brush([(0, -26), (0, 80)], lambda t: 11 * (1 - .55 * t), GOLD); s.dot(0, -30, 10, RED); s.restore()
def table1(s):
    rng = random.Random(6)
    for j in range(7):
        y = 230 + j * 290
        pts = lambda k: [(x, y + k * 17 + 58 * math.sin(x / 560 * TAU + j * 1.7) * (1 - k / 11) + 16 * math.sin(x / 210 * TAU + j)) for x in np.linspace(-20, 1044, 120)]
        for k in range(9): s.brush(pts(k), (lambda t, k=k: 7.5 - .6 * k + 2 * math.sin(t * 19 + j)), GOLD, 1 - .09 * k, None, False)
        for c in range(3):
            x = (j * 331 + c * 372 + 120) % 1080 - 20; yy = y + 58 * math.sin(x / 560 * TAU + j * 1.7) + 16 * math.sin(x / 210 * TAU + j) - 22
            for q in range(3): curl(s, x + q * 52, yy - 20 + 16 * q, 40 - 9 * q, 2.7, 1.5, 9 - 2 * q, 1, SHELL if q != 1 else GOLD)
            for q in range(5): s.dot(x - 30 - q * 15, yy - 46 - 13 * (q * 7 % 3), 5 - .6 * q, SHELL)
def table2(s):
    rng = random.Random(12)
    # a stream in two bends, plum branches from both sides
    for k in range(10):
        pts = smooth([(430 + k * 20, -30), (560 + k * 17, 330), (330 + k * 20, 740), (580 + k * 15, 1190), (360 + k * 21, 1650), (520 + k * 22, 2080)], 40); s.brush(pts, lambda t, k=k: 5 + 2 * math.sin(t * 25 + k), GOLD, .30 + .22 * (k % 3), None, False)
    for (P0, w) in (([(-30, 640), (130, 560), (250, 420), (420, 380), (540, 250)], 58), ([(1060, 1240), (900, 1150), (800, 1000), (620, 960), (520, 840)], 56), ([(-30, 1880), (140, 1780), (230, 1600), (420, 1560), (500, 1420)], 60), ([(1060, 330), (930, 260), (870, 130), (760, 60)], 40)):
        q = branch(s, P0, w, GOLD, .95, rng); n = len(q)
        for f, d in ((.35, -1), (.52, 1), (.68, -1), (.82, 1)):
            x, y = q[int(f * n)]; t = d * rng.uniform(.5, 1.1); L = rng.uniform(130, 220); e = (x + math.sin(t) * L, y - math.cos(t) * L); b = branch(s, [(x, y), ((x + e[0]) / 2 + 18, (y + e[1]) / 2), e], w * .32, GOLD, .95, rng)
            for g in (.35, .6, .82, 1.0): bx, by = b[int(g * (len(b) - 1))]; r = rng.uniform(26, 44); bx += rng.uniform(-18, 18); s.dot(bx, by, r * 1.06, GOLD, 0); plum(s, bx, by, r, rng.uniform(0, 6), rng.choice((SHELL, GOLD, RED, SHELL)))
        for g in (.3, .62, .9): x, y = q[int(g * (n - 1))]; r = 46; s.dot(x, y + 8, r * 1.06, GOLD, 0); plum(s, x, y + 8, r, rng.uniform(0, 6), rng.choice((SHELL, RED)))
    for i in range(34): x, y = rng.uniform(0, W), rng.uniform(0, H); s.fill(turned(petal(24, 18, .12, 0, .6), rng.uniform(0, 6), x, y), rng.choice((SHELL, RED, GOLD)), .9)
def table3(s):
    rng = random.Random(21)
    for (x, y, w) in ((300, 180, 760), (800, 560, 600), (200, 900, 620), (780, 1260, 680), (260, 1640, 640), (760, 1960, 700)): cloud(s, x, y, w, GOLD, .5, 4, rng)
    for (P0, w) in (([(-40, 1000), (120, 900), (180, 720), (340, 640), (420, 500)], 74), ([(1070, 1700), (930, 1580), (880, 1400), (720, 1330), (640, 1190)], 78), ([(1070, 520), (930, 440), (860, 300), (730, 250)], 60), ([(-40, 2060), (110, 1960), (210, 1840), (360, 1800)], 66)):
        q = branch(s, P0, w, RED, .9, rng)
        for f in (.3, .45, .6, .75, .9, 1):
            x, y = q[int(f * (len(q) - 1))]
            for c in range(4): cx, cy = x + rng.uniform(-110, 110), y - 50 + rng.uniform(-60, 40); r = rng.uniform(62, 88); s.dot(cx, cy - r * .35, r * .5, GOLD, 0); pine_spray(s, cx, cy, r, rng.uniform(-.3, .3), GOLD, 1, 2.7, 25)
    for (x, y, a, z) in ((560, 120, -.7, 1.0), (330, 1180, .8, 1.15), (820, 860, -.9, .85)):
        s.save(); s.move(x, y, a, z)   # cranes in flight
        for sd in (-1, 1):
            for i in range(9): t = sd * (.72 + .135 * i); L = 150 - 9 * i; s.fill(turned(petal(L, 24, 0, 10, .75), t, 0, 4), GOLD, 0); s.fill(turned(petal(L - 4, 18, 0, 12, .75), t, 0, 4), SHELL if i < 6 else GOLD)
        s.fill(petal(66, 34, 0, -46, .35), SHELL); s.brush(smooth([(0, -30), (6, -76), (-2, -118)], 10), lambda t: 13 - 6 * t, SHELL); s.dot(-2, -121, 7, RED); s.brush([(-2, -124), (-6, -152)], lambda t: 5 * (1 - t) + 1, GOLD); s.brush([(-4, 44), (-9, 104)], 3.5, GOLD); s.brush([(4, 44), (3, 108)], 3.5, GOLD); s.restore()
def table4(s):
    rng = random.Random(33)
    for i in range(260): x, y = rng.uniform(0, W), rng.uniform(0, H); s.dot(x, y, rng.choice((1.6, 1.6, 2.4, 3.4)), rng.choice((GOLD, SHELL)), rng.uniform(.5, 1))
    for (x, y, k, f) in ((170, 330, 1.2, 1), (850, 760, 1.25, -1), (190, 1180, 1.2, 1), (850, 1600, 1.3, -1), (220, 1950, 1.1, 1), (860, 90, .9, -1)):
        s.save(); s.move(x, y, 0, k); s.each(lambda c: c.scale(f, 1))
        for (cx, cy, r, t) in ((0, 0, 92, 1.7), (118, 34, 66, 1.5), (-104, 40, 72, 1.5), (60, -74, 54, 1.4), (200, 62, 44, 1.3)): s.dot(cx, cy, r * 1.08, GOLD, 0); curl(s, cx, cy, r, 2.6, t, r * .17, 1, GOLD); curl(s, cx, cy, r * .80, 2.9, t * .8, r * .06, 1, RED)
        for w in range(3): s.brush([(-190 + 30 * w, 98 + 17 * w), (40, 112 + 17 * w), (300 - 40 * w, 92 + 17 * w)], taper(10, .3, .5), GOLD, .9 - .2 * w)
        s.restore()
    for (x, y, L) in ((560, 250, 420), (400, 860, 400), (600, 1330, 430)):   # lightning: a thin forked line
        def fork(x, y, L, w, t, depth):
            q = [(x, y)]
            for i in range(7):
                t2 = t + (.62 if i % 2 else -.55) + rng.uniform(-.15, .15); l = L / 7 * rng.uniform(.8, 1.25); q.append((q[-1][0] + math.sin(t2) * l, q[-1][1] + math.cos(t2) * l))
                if depth and i in (2, 4): fork(*q[-1], L * .42, w * .55, t + (.8 if i == 2 else -.8), 0)
            s.brush(q, lambda u: w * (1 - .8 * u) + 1.2, SHELL)
        fork(x, y, L, 15, rng.uniform(-.2, .2), 1)

if __name__ == '__main__':
    out = sys.argv[1]
    for i, f in enumerate((bowl0, bowl1, bowl2, bowl3, bowl4)):
        s = Sheet(2048, 2048, 2); s.move(512, 512); f(s); a = s.array(); a[..., 2] = crackle(a[..., 2], i, 46)
        Image.fromarray(a).resize((1024, 1024), Image.LANCZOS).save(f'{out}/bowl{i}.jpg', quality=86, subsampling=0)
    for i, f in enumerate((table0, table1, table2, table3, table4)):
        s = Sheet(2 * W, 2 * H, 2); f(s); a = s.array(); a[..., 2] = crackle(a[..., 2], i, 50)
        Image.fromarray(a).resize((W, H), Image.LANCZOS).save(f'{out}/table{i}.jpg', quality=84, subsampling=0)
