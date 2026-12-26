"""Large pictures: the front page, the six pieces of the old story and the road map. Usage: murals.py [names]"""
import numpy as np, sys
from concurrent.futures import ProcessPoolExecutor
from tess import *
from figure import ramp, ell, C, GOLDS, WHITE, Man, pose, SKIN, JOINT, HEAD, ARU, ARL, ALU, ALL as ALLB, PROP, CHEST, HIP, LRU, LRL, LLU, LLL, SKR, SKL, CLK
import motifs as M, cast
from rooms import THEMES, fans, load, BOX
from pack import blob
W, H, K = 9.4, 20.0, 50
NAVY = [C(c) for c in ('0c1a44', '12265c', '1a3474', '24468e')]; DEEP = [C(c) for c in ('0a3550', '0f4a6a', '1b6f8c', '58a8b8', 'c8ecec')]; SAND = [C(c) for c in ('c4ab7c', 'd2bd92', 'dccba4', 'b89c6c')]
def base(cols, field, tone=None, size=.19, h=H):
    b = Paint(0, 0, W, h, K); yy, xx = np.mgrid[0:b.H, 0:b.W]; b.X = xx / K; b.Y = h - yy / K; b._put(np.ones((b.H, b.W), np.uint8), col=cols, size=size, mat=GLASS, tone=tone, bone=0, field=lambda P: field(b.X, b.Y) * K, aspect=1.); return b
def area(b, m, cols, field, tone=None, size=.17, mat=GLASS): b._put(m.astype(np.uint8), col=cols, size=size, mat=mat, tone=tone, bone=0, field=lambda P: field(b.X, b.Y) * K, aspect=1.)
def sea(b, top, amp=.25, k=1.4, cols=DEEP): area(b, b.Y < top + amp * np.sin(b.X * k), cols, lambda X, Y: 9 + Y - .25 * np.sin(X * 1.5) - .1 * np.sin(X * 4), lambda x, y, d: 1.2 + 1.8 * np.sin(y * 6 - np.sin(x * 1.5) * 1.6))
def frame(b, h=H):
    for d, w, c, m in ((.12, .24, GOLDS, GOLD), (.33, .16, [C('a8242c')], GLASS), (.47, .12, [WHITE], GLASS)): b.line([[d, d], [W - d, d], [W - d, h - d], [d, h - d]], c, w, .15, m, closed=True)
def lighthouse(b, x, y, s, lit):
    w = ramp(C('c8c0ac')); b.fill(np.array([[-.9, 0], [.9, 0], [.62, 5.6], [-.62, 5.6]]) * s + [x, y], w, .16, tone=lambda X, Y, D: 2.8 - (X - x) / s * 2)
    for k in (1.4, 2.9, 4.4): b.fill(np.array([[-1, k], [1, k], [1, k + .5], [-1, k + .5]]) * s * [.8 - k * .03, 1] + [x, y], ramp(C('a8342c')), .15, tone=lambda X, Y, D: 2.8 - (X - x) / s * 2)
    b.fill(np.array([[-.95, 5.6], [.95, 5.6], [.95, 5.9], [-.95, 5.9]]) * s + [x, y], GOLDS, .14, GOLD); b.fill(np.array([[-.55, 5.9], [.55, 5.9], [.55, 7.0], [-.55, 7.0]]) * s + [x, y], [C('ffe9a0'), C('ffc850')] if lit else [C('141a30'), C('1c2440')], .13, 4 if lit else GLASS)
    b.fill(np.array([[-.85, 7.0], [.85, 7.0], [0, 7.9]]) * s + [x, y], ramp(C('a8342c')), .14, tone=lambda X, Y, D: 2)
def rays(b, x, y, r0, r1, n=18):
    for i in range(n):
        a = i * 2 * np.pi / n + .1; w = .055 if i % 2 else .09; q = [[x + np.cos(a - w) * r0, y + np.sin(a - w) * r0], [x + np.cos(a - w * .8) * r1, y + np.sin(a - w * .8) * r1], [x + np.cos(a + w * .8) * r1, y + np.sin(a + w * .8) * r1], [x + np.cos(a + w) * r0, y + np.sin(a + w) * r0]]; b.fill(q, GOLDS, .15, GOLD)
def man(d, p, x, y, s, q=.7, seed=3, flip=False):
    """Somebody laid into the picture itself, without plaster or lines."""
    st = Man(d, q, seed).out(); st = st[st[:, 8] < 5]; z = pose(st, p, (0, 0), s)
    if flip: z[:, 0] *= -1; z[:, 2] = np.pi - z[:, 2]
    z[:, 0] += x; z[:, 1] += y; return z
STAND = {ARU: .25, ARL: .8, PROP: -1.05, ALU: -.08, ALLB: .1}; UP = {ARU: 1.7, ARL: .7, PROP: -2.2, ALU: -.3, CHEST: .05, HEAD: .1}
WORK = {ARU: 1.4, ARL: .5, ALU: .5, ALLB: .9, HEAD: .05}; GRIEF = {HEAD: -.35, CHEST: -.2, ARU: .5, ARL: 1.4, ALU: .3, ALLB: 1.2}; WALKP = {LRU: .4, LRL: -.2, LLU: -.4, LLL: -.3, ARU: .3, ARL: .8, PROP: -1.05, ALU: -.4, SKR: .2, SKL: -.15, CLK: -.2}
PLAIN = dict(cast.HERO, eyeL=C('5a3416'), sleeve=C('e0b45a'), sleeveL=C('e0b45a'), shoe=C('6a3a24'), cloak=C('b8402e'), hose=C('8a6a4a'), hoseL=C('8a6a4a'), patch=(), group={})
del PLAIN['clasp']
def stars(b, seed, n, y0, y1, avoid=()):
    r = np.random.default_rng(seed); put = list(avoid)
    for _ in range(n * 20):
        x, y = r.uniform(.9, W - .9), r.uniform(y0, y1)
        if all(np.hypot(x - q[0], y - q[1]) > q[2] for q in put): b.star(x, y, r.uniform(.2, .34), GOLDS); put.append((x, y, 1.1)); n -= 1
        if n <= 0: break
def home():
    b = base(NAVY, lambda X, Y: fans(X, Y, 3.4), lambda x, y, d: 1.5 + 1.1 * np.sin(x * .8 + y * .5)); stars(b, 3, 26, 12.4, 19.0, [(4.7, 15.8, 0)]); sea(b, 7.2); r = np.random.default_rng(4)
    M.ship(b, 2.1, 7.5, .62, r, 1); M.ship(b, 7.5, 7.3, .5, r, -1); M.fish(b, 1.5, 5.4, .5, r); M.dolphin(b, 7.3, 5.6, .62, r, -1)
    area(b, b.Y < 4.7 + .15 * np.sin(b.X * 2), SAND, lambda X, Y: 5 + Y + .22 * np.sin(X * 1.3), lambda x, y, d: 1.4 + np.sin(x * 1.7 + y)); frame(b); return [b.stones(2)[:, :9]]
def m1():  # night, a storm, the lamp is out and the boats are at sea
    b = base([C(c) for c in ('0a1028', '101a3c', '1a2850', '2c3c68')], lambda X, Y: 20 + Y + .7 * np.sin(X * .9 + Y * .5), lambda x, y, d: 1.4 + 1.4 * np.sin(y * 1.8 + 1.8 * np.sin(x * .8))); r = np.random.default_rng(1)
    sea(b, 9.0, .9, 1.5, [C(c) for c in ('082438', '0d3852', '165a74', '4a90a0', 'b8dcdc')]); lighthouse(b, 7.4, 6.5, 1.05, False); area(b, (b.Y < 7.0 + .5 * np.sin(b.X * 2)) & (b.X > 5.6 + .4 * np.sin(b.Y * 2)), [C('4a4440'), C('5c544c'), C('3a3634')], lambda X, Y: Y + X * .5 + 9)
    M.ship(b, 2.4, 8.9, .8, r, 1); M.ship(b, 4.6, 5.6, .7, r, 1); M.ship(b, 1.9, 3.4, .75, r, 1)
    for x in (3.2, 5.0): b.line([[x, 18.6], [x - .5, 17.2], [x + .1, 17.0], [x - .7, 15.0]], [C('fff4c0'), C('e8f0ff')], .16, .12, 4)
    frame(b); return [b.stones(3)[:, :9]]
def m2():  # the child climbs with the flame
    b = base([C(c) for c in ('0a1028', '101a3c', '1a2850', '2c3c68')], lambda X, Y: 20 + Y + .5 * np.sin(X * .9 + Y * .5), lambda x, y, d: 1.3 + 1.2 * np.sin(y * 1.8 + x)); w = ramp(C('c8c0ac'))
    b.fill([[2.2, 0], [8.6, 0], [7.9, 20], [2.9, 20]], w, .19, tone=lambda X, Y, D: 2.6 - (X - 5.4) * .45)
    for i in range(9): y = 1.2 + i * 2.05; b.fill([[2.8, y], [8.0, y + 1.35], [8.0, y + 1.75], [2.8, y + .4]], ramp(C('8a5a3a')), .15, tone=lambda X, Y, D: 2.2)
    for y in (4.0, 14.2): b.fill(curve([[6.2, y], [7.2, y], [7.2, y + 1.3], [6.7, y + 1.8], [6.2, y + 1.3]]), [C('0a1430'), C('142250')], .14)
    rays(b, 6.3, 12.6, 1.0, 2.1, 14); frame(b); return [b.stones(3)[:, :9], man(PLAIN, {**WALKP, ARU: 1.0, ARL: .9, PROP: -1.75}, 4.6, 7.6, 2.0)]
def m3():  # the lamp burns, everybody comes home
    b = base(NAVY, lambda X, Y: np.hypot(X - 4.7, Y - 14.6), lambda x, y, d: 2.6 - np.hypot(x - 4.7, y - 14.6) * .28); r = np.random.default_rng(5); sea(b, 7.6, .3); lighthouse(b, 4.7, 7.4, 1.0, True); rays(b, 4.7, 13.9, 1.3, 4.0, 22); lighthouse(b, 4.7, 7.4, 1.0, True)
    M.ship(b, 1.9, 6.4, .8, r, 1); M.ship(b, 7.3, 6.0, .85, r, -1); area(b, b.Y < 3.9 + .15 * np.sin(b.X * 2), SAND, lambda X, Y: 5 + Y, lambda x, y, d: 1.4 + np.sin(x * 1.7 + y)); frame(b); out = [b.stones(3)[:, :9]]
    for i, (x, g) in enumerate(((1.5, cast.GREAT[0]), (3.1, cast.GREAT[1]), (4.7, cast.GREAT[2]), (6.3, cast.GREAT[3]), (7.9, cast.GREAT[4]))): out.append(man(dict(g, left=0), {ARU: 2.2 - .3 * (i % 2), ARL: .3, ALU: -2.0 - .3 * (i % 3), ALLB: -.3, PROP: -2.3}, x, 1.2 + .25 * (i % 2), 1.0, .9, i))
    return out
def m4():  # but the child is not among them
    b = base([C(c) for c in ('b8a888', 'c8b898', 'a89878', 'd4c6a8')], lambda X, Y: 9 + Y + .15 * np.sin(X * 1.2), lambda x, y, d: 1.5 + np.sin(x + y)); b.fill([[.6, 9.5], [8.8, 9.5], [8.8, 18.8], [.6, 18.8]], NAVY, .19, tone=lambda X, Y, D: 1.5 + np.sin(X + Y))
    b.fill(ell(6.3, 13.0, 1.0, 2.6, 40), [C('cec0a6'), C('c4b498')], .22, STONE); b.line(ell(6.3, 13.0, 1.05, 2.65, 40), [C('962e22')], .08, .12, closed=True); sea(b, -9); area(b, (b.Y > 9.5) & (b.Y < 11 + .1 * np.sin(b.X * 3)) & (np.hypot((b.X - 6.3) / 1.1, (b.Y - 13) / 2.7) > 1) & (b.X > .6) & (b.X < 8.8), DEEP, lambda X, Y: 5 + Y)
    M.ship(b, 2.2, 11.4, .6, np.random.default_rng(2), 1); stars(b, 8, 9, 13.4, 18.2, [(6.3, 13.5, 3.0)]); frame(b); return [b.stones(3)[:, :9], man(cast.MAKER, GRIEF, 3.4, 3.2, 2.3, .55)]
def m5():  # so she takes from the others
    b = base([C(c) for c in ('1a1030', '24163e', '30204e', '40306a')], lambda X, Y: fans(X, Y, 3.4), lambda x, y, d: 1.5 + np.sin(x * .8 + y * .5)); r = np.random.default_rng(3)
    for i, x in enumerate((1.7, 4.7, 7.7)): M.curtain(b, x, 2.2, 1.35, r); M.curtain(b, x, 13.2, 1.3, r)
    b.fill(ell(4.7, 9.6, 2.6, 3.0, 48), GOLDS, .17, GOLD); b.line(ell(4.7, 9.6, 2.7, 3.1, 48), [C('a8242c')], .16, .14, closed=True); frame(b); return [b.stones(3)[:, :9], man(cast.HERO, STAND, 4.5, 7.4, 1.75, .6)]
def m6():  # morning
    b = base([C(c) for c in ('e8a868', 'f0c088', 'd88a58', 'f8dcb0')], lambda X, Y: np.hypot(X - 4.7, Y - 8.4), lambda x, y, d: 1.6 + 1.3 * np.sin(np.hypot(x - 4.7, y - 8.4) * 1.6)); r = np.random.default_rng(6); rays(b, 4.7, 8.4, 2.3, 8.5, 26); b.fill(ell(4.7, 8.4, 1.9, 1.9, 50), GOLDS, .18, GOLD); sea(b, 7.6, .15); lighthouse(b, 7.9, 6.6, .8, True); M.ship(b, 2.0, 7.4, .7, r, 1); M.bird(b, 2.4, 15.6, .8, r); M.bird(b, 7.0, 16.8, .7, r, -1); M.dolphin(b, 4.7, 5.6, .6, r)
    area(b, b.Y < 4.9 + .15 * np.sin(b.X * 2), SAND, lambda X, Y: 5 + Y, lambda x, y, d: 1.4 + np.sin(x * 1.7 + y)); frame(b); return [b.stones(3)[:, :9]]
MH = 17.0
def node(r, k, n): return 4.7 + 2.75 * np.sin(k * 1.35 + r * 2.1), 1.7 + k * (MH - 2.6) / max(1, n - .4)
def road(r):
    name = list(THEMES)[r]; th = THEMES[name]; b = base([C(c) for c in th['wall']], lambda X, Y: 9 + Y + .35 * np.sin(X * 1.1 + r) + .15 * np.sin(X * 3), lambda x, y, d: 1.6 + 1.1 * np.sin(x * .9 + y * .8), h=MH); n = sum(1 for q in load() if q['head'][1] == name); rng = np.random.default_rng(40 + r)
    P = np.array([node(r, k, n) for k in range(n)]); start = [4.7, -.2] if r == 0 else np.array(node(r - 1, 7, 8)) - [0, MH]; path = curve(np.r_[[start], P, [np.array(node(r + 1, 0, 8)) + [0, MH]]] if r < 5 else np.r_[[start], P, [[4.7, MH + .5]]], False, 24); path = path[(path[:, 1] > -.3) & (path[:, 1] < MH + .3)]
    lands = [C(c) for c in th['ground']]; b.line(path, C(th['edge']), 1.06, .14); b.line(path, lands, .78, .15); put = []
    d = lambda x, y: np.min(np.hypot(path[:, 0] - x, path[:, 1] - y))
    for s in (1.15, .95, .8, .65):
        for _ in range(120):
            x, y = rng.uniform(.5, W - .5), rng.uniform(.3, MH - .5); nm = th['inn'][rng.integers(len(th['inn']))]; hx, y0, y1 = BOX[nm]; q = [(x + a * hx * s, y + c * s) for a in (-1, 0, 1) for c in (y0, (y0 + y1) / 2, y1)]
            if min(d(*k) for k in q) < .85 or min(k[0] for k in q) < .1 or max(k[0] for k in q) > W - .1 or max(k[1] for k in q) > MH - .1 or min(k[1] for k in q) < .1: continue
            if any(abs(x - p[0]) < hx * s + p[2] + .1 and not (y + y0 * s > p[4] or y + y1 * s < p[3]) for p in put): continue
            put.append((x, y, hx * s, y + y0 * s - .1, y + y1 * s + .1)); M.ALL[nm](b, x, y, s, rng, 1 if rng.random() < .5 else -1)
    return [b.stones(3)[:, :9]]
def make(n):
    s = road(int(n[4:])) if n.startswith('road') else globals()[n](); g = s[0]; g = g[np.argsort(g[:, 1])]; s = np.concatenate([np.c_[g[:, :9], np.zeros((len(g), 5))]] + [np.c_[q[:, :9], np.zeros((len(q), 5))] for q in s[1:]])
    o = np.random.default_rng(1).random(len(s)); s[:, 12] = o; open(f'../assets/{n}.bin', 'wb').write(blob(s, 500)); return n, len(s)
if __name__ == '__main__':
    with ProcessPoolExecutor(4) as ex: print(list(ex.map(make, sys.argv[1:] or ['home', 'm1', 'm2', 'm3', 'm4', 'm5', 'm6'] + [f'road{i}' for i in range(6)])))
