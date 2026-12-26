"""The thirty tops' crowns, six to a row, seen from above. Writes assets/crowns.jpg."""
import sys, math, random
from lacquer import *
from PIL import Image
C = 340; R = 160   # cell and radius
TAU = 2 * math.pi
def P(a, r): return (math.sin(a) * r, -math.cos(a) * r)
def rim(s, r=.94, w=.05, ch=GOLD): s.fill(ring(R * (r - w), R * r), ch)

def reeds(s):
    rng = random.Random(3)
    for k in range(3):
        s.save(); s.move(0, 0, k * TAU / 3)
        for i in range(7): blade(s, -60 + i * 14, 30 + abs(i - 3) * 5 - 60, 96 + rng.uniform(-14, 14), .25 + i * .10, 9, 1, GOLD)
        s.restore()
    s.dot(0, 0, 34, SHELL); s.fill(ring(33, 37), GOLD)
def moon(s):
    s.dot(0, 0, R * .92, GOLD, .5, ('r', 0, 0, R * .92, .10, .75)); s.dot(26, -20, R * .56, SHELL)
    s.fill(ring(R * .56, R * .585, 26, -20), GOLD); rng = random.Random(8)
    s.save(); c = skia.Path(); c.addCircle(0, 0, R * .92); s.clip(c)
    for i in range(5): blade(s, -96 + i * 15, 150, 210 + rng.uniform(-40, 50), .22 + .13 * i, 10, 1, GOLD)
    s.restore()
def dragonfly(s):
    for k in range(3):
        s.save(); s.move(0, 0, k * TAU / 3); s.move(0, -R * .56, .5)
        for a, l in ((1.25, 58), (1.85, 50)):
            for sd in (-1, 1): s.fill(turned(petal(l, 19, 0, 0, .72), sd * a, 0, -8), SHELL); s.fill(ribbon([(0, -8), (sd * math.sin(a) * l * .95, -8 - math.cos(a) * l * .95)], 2), GOLD)
        s.brush([(0, -22), (0, 62)], lambda t: 9 * (1 - .55 * t), GOLD); s.dot(0, -26, 8, RED)
        for i in range(5): s.brush([(-5, 4 + i * 11), (5, 4 + i * 11)], 1.6, GOLD, 0)
        s.restore()
    s.dot(0, 0, 14, GOLD)
def clover(s):
    for k in range(4):
        t = k * TAU / 4
        for j in (-1, 1): x, y = P(t + j * .30, R * .56); s.dot(x, y, R * .30, GOLD, 1, ('r', 0, 0, R * .9, .2, 1))
    for k in range(4): s.brush([(0, 0), P(k * TAU / 4, R * .8)], taper(5, 0, .8), GOLD, 0)
    for k in range(4): x, y = P(k * TAU / 4 + TAU / 8, R * .60); s.dot(x, y, 13, SHELL)
    s.dot(0, 0, 15, RED)
def swirl(s, n=3):
    for k in range(n):
        out, inn = [], []
        for i in range(40):
            u = i / 39; t = k * TAU / n + u * 2.1; out.append(P(t, R * (.92 - .05 * u))); inn.append(P(t, R * (.92 - .05 * u) - R * .52 * (1 - u) ** .8))
        x, y = P(k * TAU / n + .08, R * .62); s.fill(poly(out + inn[::-1]), GOLD, 1, None); s.dot(x, y, R * .30, GOLD, 1, None)
        s.dot(x, y, R * .13, RED)
def hemp(s):
    c = skia.Path(); c.addCircle(0, 0, R * .93); s.save(); s.clip(c); u = 62
    for i in range(-4, 5):
        for j in range(-4, 5):
            cx, cy = u * math.sqrt(3) * (i + (j % 2) / 2), u * 1.5 * j
            for k in range(6):
                a, b = k * TAU / 6, (k + 1) * TAU / 6; A = (cx + u * math.sin(a), cy - u * math.cos(a)); B = (cx + u * math.sin(b), cy - u * math.cos(b)); M = ((cx + A[0] + B[0]) / 3, (cy + A[1] + B[1]) / 3)
                for q in ((cx, cy), A, B): s.brush([q, M], 3.4, GOLD, 1, None, False)
                s.brush([A, B], 3.4, GOLD, 1, None, False); s.brush([(cx, cy), A], 3.4, GOLD, 1, None, False)
    s.restore(); s.dot(0, 0, 26, GOLD, 0); s.dot(0, 0, 22, RED)
def waves(s):
    c = skia.Path(); c.addCircle(0, 0, R * .93); s.save(); s.clip(c); r = 46
    for j in range(-6, 10):
        for i in range(-5, 6):
            x, y = (i + (j % 2) / 2) * r * 2, j * r * .5
            s.dot(x, y, r, GOLD, 0)
            for q, v in ((1, 1), (.74, .9), (.48, .8), (.22, .7)): s.fill(ring(r * q - 5, r * q, x, y), GOLD if q != .22 else SHELL, v)
    s.restore()
def breaker(s):
    for k in range(5):
        s.save(); s.move(0, 0, k * TAU / 5)
        for w in range(3): pts = [P(-.75 + u * 1.5, R * (.42 + .12 * w + .30 * u ** 1.5)) for u in np.linspace(0, 1, 30)]; s.brush(pts, taper(9 - 2 * w, .2, .2), GOLD, 1 - .2 * w)
        x, y = P(.62, R * .74); curl(s, x, y, 30, -2.6, 1.3, 8, -1, SHELL)
        for q in range(4): x, y = P(.80 + .10 * q, R * (.62 + .06 * (q % 2))); s.dot(x, y, 4.5, SHELL)
        s.restore()
    s.dot(0, 0, R * .24, RED, 1)
def shells(s):
    for k in range(5):
        s.save(); s.move(0, 0, k * TAU / 5); n = 9; r = 84
        s.move(0, -R * .16)
        for i in range(n): t = -.62 + 1.24 * i / (n - 1); s.fill(turned(petal(r * (1 - .10 * abs(t)), 21, 0, 4, .86), t), SHELL if k % 2 == 0 or k == 4 else GOLD); s.brush([(0, -4), P(t + .078, r * .9)], 2, GOLD, 0)
        s.restore()
    s.dot(0, 0, 16, GOLD)
def fish(s):
    for k in range(2):
        s.save(); s.move(0, 0, k * TAU / 2)
        spine = [P(-1.25 + 2.3 * u, R * .60) for u in np.linspace(0, 1, 40)]
        s.brush(spine, lambda t: R * .44 * (math.sin(min(1, t * 1.25 + .16) * math.pi) ** .75 if t < .74 else .30 + (t - .74) * 0), GOLD, 1)
        s.brush(spine[27:], lambda t: R * (.20 + .42 * t ** 1.5), SHELL)
        for i in range(4, 28, 4):
            a = -1.25 + 2.3 * i / 39
            for q in (-2, -1, 0, 1, 2):
                x, y = P(a + (q % 2) * .06, R * (.60 + q * .065)); s.brush([(x + 11 * math.cos(b), y + 11 * math.sin(b)) for b in np.linspace(a - 1.2, a + 1.6, 12)], 2.6, GOLD, 0.0)
        x, y = P(-1.12, R * .66); s.dot(x, y, 6, RED); s.restore()
def plums(s):
    for k in range(5): x, y = P(k * TAU / 5, R * .62); plum(s, x, y, 50, k * TAU / 5, SHELL if k % 2 else GOLD)
    plum(s, 0, 0, 42, TAU / 10, RED)
def plum1(s): plum(s, 0, 0, R * .92, 0, GOLD); rim(s, .985, .035)
def cherry1(s): cherry(s, 0, 0, R * .92, 0, SHELL); [s.dot(*P(k * TAU / 5 + TAU / 10, R * .78), 9, GOLD) for k in range(5)]
def kiku(s): chrysanthemum(s, 0, 0, R * .94, 16, 0, GOLD, 2)
def kiku_shell(s): chrysanthemum(s, 0, 0, R * .94, 12, 0, SHELL, 1); chrysanthemum(s, 0, 0, R * .52, 12, 0, GOLD, 2)
def pines(s):
    for k in range(3):
        x, y = P(k * TAU / 3, R * .10); pine_spray(s, x, y, R * .82, k * TAU / 3, GOLD, 1, 1.75, 19)
        x, y = P(k * TAU / 3 + TAU / 6, R * .74); s.dot(x, y, 14, RED)
def bamboo(s):
    for k in range(6):
        t = k * TAU / 6
        for d, l in ((-.42, .70), (0, .92), (.42, .70)): x, y = P(t, R * .10); leaf_bamboo(s, x, y, R * l * .92, t + d, SHELL if k % 2 and d == 0 else GOLD)
    s.dot(0, 0, 12, RED)
def crane(s):
    # wings raised into a circle, neck and bill at the top
    for sd in (-1, 1):
        for i in range(11):
            t = .42 + i * .215; s.fill(turned(petal(R * (.92 - .010 * i), 40, 0, R * .34, .80), sd * t), GOLD, 0.0); s.fill(turned(petal(R * (.90 - .010 * i), 33, 0, R * .34, .80), sd * t), SHELL if i % 3 == 1 else GOLD)
    s.fill(ring(0, R * .36), GOLD, 1); s.brush(smooth([(0, 20), (-26, -20), (10, -60), (0, -104)], 14), lambda t: 30 * (1 - t) + 11, GOLD); s.dot(1, -108, 13, RED); s.brush([(4, -112), (30, -134)], lambda t: 8 * (1 - t) + 1, GOLD)
    for i in range(7): s.brush([(-20 + i * 7, 22), (-26 + i * 9, 50)], 2, GOLD, 0)
def fans(s):
    for k in range(3):
        s.save(); s.move(0, 0, k * TAU / 3); s.move(0, -R * .16); r = R * .74
        for i in range(8): t = -.80 + 1.6 * i / 7; s.fill(poly([P(t - .1, r * .42), P(t - .1, r), P(t + .1, r), P(t + .1, r * .42)]), GOLD if i % 2 else SHELL, 1); s.brush([(0, 0), P(t, r * .5)], 4, GOLD)
        s.dot(0, 0, 7, RED); s.restore()
def ginkgos(s):
    for k in range(4): x, y = P(k * TAU / 4, R * .16); ginkgo(s, x, y, R * .72, k * TAU / 4, GOLD if k % 2 else RED)
def maples(s):
    for k in range(4): x, y = P(k * TAU / 4, R * .50); maple(s, x, y, 66, k * TAU / 4, RED if k % 2 else GOLD)
    s.dot(0, 0, 10, GOLD)
def morning_glory(s):
    for k in range(3):
        x, y = P(k * TAU / 3 + TAU / 6, R * .62); pts = [(0, 0)]
        for sd in (-1, 0, 1): s.fill(turned(petal(60, 40, 0, 0, .5), k * TAU / 3 + TAU / 6 + sd * .95, x * .72, y * .72), GOLD, 1, ('r', x * .5, y * .5, 90, .2, 1))
    for k in range(3):
        x, y = P(k * TAU / 3, R * .50); r = R * .43
        s.dot(x, y, r + 4, GOLD, 0); s.dot(x, y, r, SHELL); s.fill(ring(r - 4, r, x, y), GOLD)
        for i in range(5): t = k + i * TAU / 5; s.fill(poly([(x + math.sin(t) * r * .92, y - math.cos(t) * r * .92), (x + math.sin(t + .5) * r * .22, y - math.cos(t + .5) * r * .22), (x + math.sin(t - .5) * r * .22, y - math.cos(t - .5) * r * .22)]), GOLD)
        s.dot(x, y, r * .2, RED)
def tortoise(s):
    c = skia.Path(); c.addCircle(0, 0, R * .93); s.save(); s.clip(c); u = 48
    for i in range(-4, 5):
        for j in range(-4, 5):
            cx, cy = u * math.sqrt(3) * (i + (j % 2) / 2), u * 1.5 * j
            hexa = lambda q: poly([(cx + u * q * math.sin(k * TAU / 6), cy - u * q * math.cos(k * TAU / 6)) for k in range(6)])
            s.fill(hexa(.94), GOLD, 1); s.fill(hexa(.78), GOLD, 0); s.fill(hexa(.66), SHELL if (i + j) % 3 == 0 else GOLD, 1); s.fill(hexa(.44), GOLD, 0); plum(s, cx, cy, u * .30, 0, GOLD)
    s.restore()
def clouds(s):
    for k in range(6):
        x, y = P(k * TAU / 6, R * .60); s.dot(x, y, 45, GOLD, 0); curl(s, x, y, 41, k * TAU / 6 + 2.4, 1.6, 13, 1, GOLD if k % 2 else RED)
        s.brush([P(k * TAU / 6 + u, R * (.86 - .16 * (u / 1.0) ** 2)) for u in np.linspace(.12, 1.0, 20)], taper(9, .3, .3), SHELL, 1)
    s.fill(ring(R * .14, R * .22), GOLD); s.dot(0, 0, R * .09, SHELL)
def lightning(s):
    for k in range(8):
        t = k * TAU / 8; z = [(.20, 0), (.52, .24), (.46, -.02), (.92, .16), (.60, -.20), (.66, .02), (.20, -.10)]
        s.fill(poly([P(t + a, R * r) for r, a in z]), GOLD if k % 2 else SHELL)
    s.dot(0, 0, R * .17, RED); s.fill(ring(R * .17, R * .21), GOLD)
def snow(s):
    for k in range(6):
        t = k * TAU / 6; s.brush([(0, 0), P(t, R * .9)], 13, SHELL)
        for q in (.42, .64): 
            for d in (-1, 1): a = P(t, R * q); b = P(t + d * .30 / q * .62, R * (q + .17)); s.brush([a, b], 10, SHELL)
        s.dot(*P(t, R * .9), 10, GOLD); s.dot(*P(t + TAU / 12, R * .66), 7, GOLD)
    s.fill(poly([P(k * TAU / 6 + TAU / 12, R * .20) for k in range(6)]), GOLD)
def arrows(s):
    for k in range(6):
        t = k * TAU / 6
        for i in range(5):
            r = R * (.30 + .125 * i); s.fill(poly([P(t, r + 20), P(t + .30, r + 34), P(t + .30, r + 19), P(t, r + 5), P(t - .30, r + 19), P(t - .30, r + 34)]), SHELL if i == 2 else GOLD)
    s.dot(0, 0, R * .22, RED)
def scales(s):
    for j in range(5):
        n = 12; r0, r1 = R * (.18 + .15 * j), R * (.18 + .15 * (j + 1))
        for i in range(n): t = (i + (j % 2) / 2) * TAU / n; s.fill(poly([P(t, r1), P(t + TAU / n / 2, r0), P(t - TAU / n / 2, r0)]), [GOLD, GOLD, SHELL, GOLD, RED][j])
    s.dot(0, 0, R * .14, GOLD)
def feathers(s):
    for k in range(9):
        t = k * TAU / 9; p = turned(petal(R * .93, 74, 0, R * .1, .72), t); s.fill(p, GOLD, 0); s.fill(turned(petal(R * .90, 64, 0, R * .12, .72), t), GOLD, 1, ('r', 0, 0, R * .9, .15, 1))
        x, y = P(t, R * .68); s.dot(x, y, 17, SHELL); s.dot(x, y, 9, RED); s.brush([P(t, R * .15), P(t, R * .54)], 3, GOLD, 0)
    s.dot(0, 0, 18, GOLD)
def comet(s):
    for k in range(5):
        for w in range(6):
            pts = [P(k * TAU / 5 + u * 1.75 + w * .035, R * (.30 + .115 * w + .22 * u * (1 - w / 9))) for u in np.linspace(0, 1, 30)]
            s.brush(pts, lambda t: 9 * (1 - t) ** .8 + .6, GOLD if w % 2 else RED, 1)
        s.dot(*P(k * TAU / 5, R * .60), 23, SHELL)
    s.dot(0, 0, R * .16, GOLD)
def sun(s):
    s.dot(0, 0, R * .50, RED)
    for k in range(24): t = k * TAU / 24; s.brush([P(t, R * .56), P(t, R * (.94 if k % 2 == 0 else .78))], lambda u: 13 * (1 - u) + 2, GOLD)
    s.fill(ring(R * .50, R * .54), GOLD); chrysanthemum(s, 0, 0, R * .40, 12, 0, GOLD, 1)
def phoenix(s):
    for k in range(3):
        s.save(); s.move(0, 0, k * TAU / 3)
        for w in range(5):
            pts = [P(-.2 + u * (2.1 - .16 * w), R * (.24 + .15 * w + .10 * math.sin(u * 3.0))) for u in np.linspace(0, 1, 36)]
            s.brush(pts, taper(13, .1, .4), GOLD if w % 2 else RED); s.dot(*P(-.2 + 2.1 - .16 * w, R * (.24 + .15 * w + .014)), 12, SHELL)
        s.restore()
    s.dot(0, 0, R * .14, GOLD)

# Six to a place, the sixth is the place's master.
ALL = [reeds, clover, dragonfly, hemp, ginkgos, moon,   waves, shells, fish, scales, breaker, swirl,
       plums, cherry1, bamboo, fans, morning_glory, plum1,   pines, maples, tortoise, arrows, feathers, crane,
       clouds, snow, lightning, comet, phoenix, sun,    kiku, kiku_shell]
if __name__ == '__main__':
    big = np.zeros((2048, 2048, 3), np.uint8); S = 2
    for i, f in enumerate(ALL):
        s = Sheet(C * S, C * S, S); s.move(C / 2, C / 2); f(s); a = s.array()
        a[..., 2] = crackle(a[..., 2], i, 30)
        im = np.asarray(Image.fromarray(a).resize((C, C), Image.LANCZOS))
        y, x = i // 6 * C, i % 6 * C; big[y:y + C, x:x + C] = im
    Image.fromarray(big).save(sys.argv[1], quality=90, subsampling=0)
