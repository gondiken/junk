"""Lays the floors and walls of every room from the maps in rooms.txt. Usage: rooms.py [first last]"""
import numpy as np, cv2, struct, sys, os
from concurrent.futures import ProcessPoolExecutor
from tess import *
from figure import ramp, ell, C, GOLDS, WHITE
import motifs as M
from pack import blob
K = 48
SOLID = set('# '); GOLDC = set('G/\\')
THEMES = {  # ground colours, its border, wall colours, edge, water, what stands in the walls, what lies on the ground
    'harbour': dict(ground=['d2bd92', 'c4ab7c', 'dccba4', 'b89c6c'], band=['8a3a2a', 'e8dcc0'], wall=['17325c', '1f4478', '10264a', '2a5890'], edge='e6d8b8', water=['0f4a6a', '1b6f8c', '58a8b8', 'c8ecec'], inn=['house', 'ship', 'tower', 'dolphin', 'fish', 'star', 'vase'], on=['fish', 'rosette', 'knot', 'fish'], flow=1),
    'river': dict(ground=['a8b888', '94a874', 'b8c498', '7e9460'], band=['2f6a5a', 'e8e0c0'], wall=['1c4a3a', '26604a', '143a2e', '3a7a58'], edge='d8d8a8', water=['0f5c66', '1b8a8c', '6cc8bc', 'd6f2e0'], inn=['reeds', 'palm', 'duck', 'fish', 'house', 'plant'], on=['duck', 'plant', 'fish', 'rosette'], flow=2),
    'orchard': dict(ground=['e2d6b8', 'd4c6a4', 'ece2c8', 'c6b690'], band=['6a7a3a', 'c86a3a'], wall=['4a5a22', '5c7030', '38461a', '74883e'], edge='f0e4c0', water=['0f5c66', '1b8a8c', '6cc8bc', 'd6f2e0'], inn=['tree', 'vine', 'bird', 'deer', 'tree', 'vase'], on=['bird', 'vine', 'plant', 'deer'], flow=3),
    'theatre': dict(ground=['c89a86', 'b88470', 'd4ac98', 'a4705c'], band=['2a1c24', 'e8dcc8'], wall=['5a1420', '74202c', '440e18', '8c3038'], edge='e8c878', water=['3a2a6a', '5a4a9a', '9a8ac8', 'd8d0f0'], inn=['mask', 'curtain', 'column', 'mask', 'vase', 'star'], on=['mask', 'knot', 'rosette', 'bird'], flow=0),
    'palace': dict(ground=['a8a8b8', '9494a8', 'b8b8c8', '80809a'], band=['5a2a6a', 'e8dcc8'], wall=['341c4e', '44286a', '26143a', '5a3a84'], edge='e8c878', water=['3a2a6a', '5a4a9a', '9a8ac8', 'd8d0f0'], inn=['curtain', 'column', 'lion', 'curtain', 'star', 'tower'], on=['knot', 'rosette', 'lion', 'knot'], flow=1),
    'work': dict(ground=['cabfae', 'b8ac9a', 'd6ccbc', 'a69a88'], band=['8a2a22', 'e8dcc8'], wall=['101a3a', '16244e', '0c142c', '203468'], edge='c8b48c', water=['0f4a6a', '1b6f8c', '58a8b8', 'c8ecec'], inn=['star', 'star', 'star', 'curtain'], on=['star', 'rosette'], flow=2),
}

def load():
    out = []; cur = None
    for l in open('../assets/rooms.txt', encoding='utf8').read().split('\n'):
        if l.startswith('room '): cur = dict(head=l.split()[1:], map=[]); out.append(cur)
        elif l.startswith('|') and cur is not None: cur['map'].append(l[1:].rstrip('|'))
    return out

def smooth(m, s=.13):
    return cv2.GaussianBlur(cv2.resize(m.astype(np.float32), None, fx=K, fy=K, interpolation=cv2.INTER_NEAREST), (0, 0), s * K) > .5

def lay(i):
    r = load()[i]; g = r['map']; W = max(map(len, g)); g = [l.ljust(W) for l in g]; H = len(g); th = THEMES[r['head'][1]]; rng = np.random.default_rng(100 + i)
    A = np.array([list(l) for l in g]); b = Paint(0, 0, W, H, K); yy, xx = np.mgrid[0:b.H, 0:b.W]; Y = H - yy / K; X = xx / K; cc = lambda l: [C(c) for c in l]
    wall = np.isin(A, list(SOLID)); gold = np.isin(A, list(GOLDC)); water = A == '~'; gate = np.isin(A, list('^def')); floor = ~(wall | gold | water)
    if gate.any(): wall = wall & ~gate
    edge = lambda m: cv2.distanceTransform(m.astype(np.uint8), cv2.DIST_L2, 5)
    fm = smooth(floor | gate); wm = smooth(water | gold | floor | gate) & ~fm; full = np.ones((b.H, b.W), np.uint8)
    # walls: dark glass whose rows follow the edge of the ground, then run in fans
    open_ = fm | wm; dw = edge(~open_); wc = cc(th['wall'])
    fl = lambda P: np.minimum(dw, .9 * K) + np.maximum(0, dw - .9 * K) * 0 + np.where(dw > .9 * K, fans(X, Y, 3.2) * K, 0)
    b._put(~open_, col=wc, size=.19, mat=GLASS, tone=lambda x, y, d: 1.5 + 1.2 * np.sin(x * .9 + y * .55 + i), bone=0, field=fl, aspect=1.)
    # what stands in the walls
    names = th['inn']; dc = dw / K; tries = 0; put = []
    for sc in (1.5, 1.2, 1.0, .8, .62):
        for _ in range(260):
            x, y = rng.uniform(.3, W - .3), rng.uniform(.3, H - .3); n = names[rng.integers(len(names))]; s = sc * rng.uniform(.85, 1.05); hx, y0, y1 = BOX[n]
            if x - hx * s < .15 or x + hx * s > W - .15 or y + y0 * s < .15 or y + y1 * s > H - .1: continue
            box = [int((x - hx * s) * K), int((x + hx * s) * K), int((H - y - y1 * s) * K), int((H - y - y0 * s) * K)]
            if dw[max(box[2], 0):box[3], max(box[0], 0):box[1]].min() < .30 * K: continue
            if any(abs(x - q[0]) < (hx * s + q[2]) * 1.05 and not (y + y0 * s > q[4] or y + y1 * s < q[3]) for q in put): continue
            put.append((x, y, hx * s, y + y0 * s - .12, y + y1 * s + .12)); M.ALL[n](b, x, y, s, rng, 1 if rng.random() < .5 else -1)
    # water
    if water.any():
        w2 = smooth(water) & ~fm; wc2 = cc(th['water'])
        b._put(w2, col=wc2, size=.17, mat=GLASS, tone=lambda x, y, d: 1.0 + 1.7 * np.sin(y * 7 + np.sin(x * 2.1 + i) * 1.4), bone=0, field=lambda P: yy + 7 * np.sin(xx / 34.), aspect=1.2)
        dq = edge(w2)
        for _ in range(int(water.sum() / 7) + 1):
            for t in range(30):
                x, y = rng.uniform(.5, W - .5), rng.uniform(.5, H - .5); s = rng.uniform(.42, .6)
                if dq[min(int((H - y) * K), b.H - 1), min(int(x * K), b.W - 1)] > .52 * K and all(np.hypot(x - q[0], y - q[1]) > 1.6 for q in put): M.fish(b, x, y, s, rng, 1 if rng.random() < .5 else -1); put.append((x, y, .6, y - .3, y + .3)); break
    # ground
    df = edge(fm); gc = cc(th['ground']); bc = cc(th['band'])
    ff = {0: lambda: np.abs((X + Y) % 2.4 - 1.2) * K, 1: lambda: yy + 13 * np.sin(xx / 52.) + 5 * np.sin(xx / 19.), 2: lambda: fans(X, Y, 2.6) * K, 3: lambda: np.hypot((X % 4.6) - 2.3, (Y % 4.6) - 2.3) * K}[th['flow']]()
    fg = np.where(df < .72 * K, df, ff)
    b._put(fm, col=gc, size=.19, mat=GLASS, tone=lambda x, y, d: 1.4 + .9 * np.sin(x * 1.7 + 1.3 * np.sin(y * 1.1)) * .9, bone=0, field=lambda P: fg, aspect=1.)
    # quiet pictures on the ground, close to its own colours
    near = np.array(gc[1], float); before = len(b.reg); put = []
    for _ in range(140):
        x, y = rng.uniform(1, W - 1), rng.uniform(1, H - 1); s = rng.uniform(.55, .85); px, py = min(int(x * K), b.W - 1), min(int((H - y) * K), b.H - 1)
        if df[py, px] < 1.15 * K or any(np.hypot(x - q[0], y - q[1]) < 3.0 for q in put): continue
        cx, cy = int(x), int(H - y)
        if any(A[v, u] not in '.' for v in range(max(0, cy - 1), min(H, cy + 2)) for u in range(max(0, cx - 1), min(W, cx + 2))): continue
        put.append((x, y)); n = th['on'][rng.integers(len(th['on']))]; M.ALL[n](b, x, y - (.4 * s if BOX[n][1] == 0 else 0), s, rng, 1 if rng.random() < .5 else -1)
    for k in range(before, len(b.reg)): 
        q = b.reg[k]; q['col'] = [np.array(c, float) * .42 + near * .52 for c in np.atleast_2d(np.array(q['col'], float))]; q['mat'] = GLASS
    # a border in two colours along the walls
    for lo, hi, c, z in ((0, .17, [C(th['edge'])], .16), (.17, .33, bc, .16)):
        m = fm & (df >= lo * K) & (df < hi * K); alt = c
        b._put(m, col=alt, size=z, mat=GLASS, tone=(lambda x, y, d: (np.floor((x + y) * 2.2) % 2)) if len(c) > 1 else None, bone=0, field=None, aspect=1.)
    # gold walls, and slanting ones
    gm = np.zeros((b.H, b.W), np.uint8)
    for v in range(H):
        for u in range(W):
            ch = A[v, u]; x0, y0 = u * K, v * K
            if ch == 'G': gm[y0:y0 + K, x0:x0 + K] = 1
            if ch == '/': cv2.fillPoly(gm, [slant(A, u, v, '/')], 1)
            if ch == '\\': cv2.fillPoly(gm, [slant(A, u, v, '\\')], 1)
    if gm.any():
        dg = edge(gm); b._put(gm, col=[C('b0222c')], size=.13, mat=GLASS, tone=None, bone=0, field=None, aspect=1.); b._put(gm & (dg > .13 * K), col=GOLDS, size=.17, mat=GOLD, tone=None, bone=0, field=None, aspect=1.)
    s = b.stones(i + 5); s = np.c_[s[:, :9], np.zeros((len(s), 5))]; s = s[np.argsort(s[:, 1])]
    # maps can be up to 40 units tall, so places are kept in thirtieths of the usual size
    open(f'../assets/room{i:02d}.bin', 'wb').write(blob(np.c_[s[:, 0], s[:, 1], s[:, 2:]], 500)); return i, len(s)

def slant(A, u, v, ch):
    """The filled half of a slanting cell is the one next to other solid cells."""
    H, W = A.shape; so = lambda x, y: not (0 <= x < W and 0 <= y < H) or A[y, x] in '# G/\\'
    a, b, c, d = [u, v], [u + 1, v], [u + 1, v + 1], [u, v + 1]  # corners clockwise from the top left
    if ch == '/': t = [a, b, d] if so(u - 1, v) + so(u, v - 1) >= so(u + 1, v) + so(u, v + 1) else [b, c, d]
    else: t = [a, b, c] if so(u + 1, v) + so(u, v - 1) >= so(u - 1, v) + so(u, v + 1) else [a, c, d]
    return np.array(t, np.int32) * K

def fans(X, Y, R):
    """Overlapping scales; the distance from the middle of the scale that lies on top."""
    f = np.zeros(X.shape); done = np.zeros(X.shape, bool); st = R / 4
    for r in range(-4, int(Y.max() / st) + 3):
        cy = r * st; o = R / 2 if r % 2 else 0; cx = np.round((X - o) / R) * R + o; d = np.hypot(X - cx, Y - cy); m = (d < R / 2) & (Y >= cy) & ~done; f[m] = d[m]; done |= m
    return f

BOX = dict(fish=(1.3, -.4, .65), dolphin=(1.55, -.4, 1.0), bird=(1.05, -.7, .7), duck=(1.05, -.7, .7), plant=(.95, 0, 1.15), reeds=(.8, 0, 1.6), tree=(1.1, 0, 2.7), palm=(1.15, 0, 2.6), house=(.9, 0, 2.2), tower=(.55, 0, 2.65), ship=(1.65, -.35, 2.4), vase=(.6, 0, 1.4),
           rosette=(1.0, -1, 1), deer=(1.1, 0, 2.35), lion=(1.25, 0, 1.7), mask=(.65, -.95, .9), column=(.38, 0, 2.4), curtain=(1.1, 0, 3.0), vine=(1.05, -.6, .6), star=(.35, -.35, .35), knot=(.75, -.75, .75))
if __name__ == '__main__':
    n = len(load()); a = sys.argv[1:]; todo = range(int(a[0]), int(a[1]) + 1) if a else range(n)
    with ProcessPoolExecutor(4) as ex: print(list(ex.map(lay, todo)))
