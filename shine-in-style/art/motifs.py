"""Things the mosaic shows: beasts, plants, houses, ships. Each is drawn at (x, y) with size s on a Paint."""
import numpy as np
from tess import *
from figure import ramp, ell, C, GOLDS, WHITE

T = lambda pts, x, y, s, f=1: np.array(pts, float) * [s * f, s] + [x, y]
def fish(b, x, y, s, r, f=1, z=.12):
    c = ramp(C(['5a8ab0', 'd8863a', 'b84a4a', '8aa878'][r.integers(4)]))
    b.fill(curve(T([[-.9, .02], [-.5, .28], [.1, .34], [.62, .16], [.82, 0], [.62, -.16], [.1, -.30], [-.5, -.24]], x, y, s, f)), c, z, tone=lambda X, Y, D: 2.2 + (y - Y) / s * -6)
    b.fill(T([[-.8, .02], [-1.25, .34], [-1.1, 0], [-1.25, -.34]], x, y, s, f), c[1], z); b.fill(T([[-.1, .32], [.1, .58], [.35, .28]], x, y, s, f), c[1], z)
    b.fill(ell(x + .52 * s * f, y + .06 * s, .09 * s, .09 * s, 12), WHITE, z * .8); b.fill(ell(x + .54 * s * f, y + .06 * s, .045 * s, .045 * s, 8), C('101018'), z * .6)
def dolphin(b, x, y, s, r, f=1, z=.13):
    c = ramp(C('4a7aa8')); b.fill(curve(T([[-1.1, .1], [-.5, .55], [.2, .62], [.8, .25], [1.25, -.02], [1.2, -.14], [.7, -.05], [.1, .12], [-.5, .10], [-.95, -.15]], x, y, s, f)), c, z, tone=lambda X, Y, D: 3 - (y + .5 * s - Y) / s * 3)
    b.fill(T([[-1.0, .05], [-1.45, .35], [-1.3, 0], [-1.5, -.35]], x, y, s, f), c[1], z); b.fill(T([[-.1, .6], [-.2, .95], [.25, .6]], x, y, s, f), c[1], z); b.fill(ell(x + .75 * s * f, y + .14 * s, .06 * s, .06 * s, 8), C('101018'), z * .7)
def bird(b, x, y, s, r, f=1, z=.10):
    c = ramp(C(['3a9a8a', '4a6ac0', 'c85a3a', 'a8883a'][r.integers(4)])); 
    for k in (-.1, .12): b.line(T([[k, -.3], [k + .03, -.62], [k + .16, -.64]], x, y, s, f), C('b85a2a'), .05 * s + .02, z)
    b.fill(curve(T([[-1.0, -.05], [-.4, .12], [.1, .30], [.42, .58], [.68, .52], [.66, .28], [.45, -.05], [.05, -.32], [-.4, -.22]], x, y, s, f)), c, z, tone=lambda X, Y, D: 1.4 + D * 14)
    b.fill(curve(T([[-.6, 0], [-.1, .2], [.25, .12], [.05, -.12], [-.4, -.1]], x, y, s, f)), c[4], z); b.fill(T([[.66, .46], [.92, .36], [.66, .32]], x, y, s, f), C('d8902a'), z); b.fill(ell(x + .53 * s * f, y + .46 * s, .05 * s, .05 * s, 8), C('101018'), z * .7)
def duck(b, x, y, s, r, f=1, z=.11): bird(b, x, y, s, r, f, z)
def plant(b, x, y, s, r, f=1, z=.11):
    g = ramp(C('4a8a4a')); 
    for a in np.linspace(-.9, .9, 5):
        q = np.array([[0, 0], [np.sin(a) * .4, .45], [np.sin(a) * .9, .8 + .2 * np.cos(a)]]); b.line(curve(q * s + [x, y], False), g[2], .09 * s, z); b.fill(ell(x + q[2, 0] * s, y + q[2, 1] * s, .12 * s, .12 * s, 10), ramp(C(['c83a4a', 'e8a030', 'e8e0c0'][r.integers(3)])), z * .9)
def reeds(b, x, y, s, r, f=1, z=.11):
    g = ramp(C('5a8a3a'))
    for i in range(5): dx = (i - 2) * .22; b.line(curve(np.array([[dx, 0], [dx * 1.2, .6], [dx * 1.7 + .1, 1.2 + .2 * (i % 2)]]) * s + [x, y], False), g[1 + i % 3], .10 * s, z); b.fill(curve(T([[dx * 1.7 + .02, 1.1], [dx * 1.7 + .02, 1.5], [dx * 1.7 + .2, 1.5], [dx * 1.7 + .2, 1.1]], x, y, s)), ramp(C('8a5030')), z)
def tree(b, x, y, s, r, f=1, z=.13, fruit=None):
    w = ramp(C('7a4a2a')); b.fill(curve(T([[-.13, 0], [.13, 0], [.09, .7], [.3, 1.2], [.1, 1.05], [0, 1.4], [-.12, 1.05], [-.35, 1.25], [-.1, .7]], x, y, s)), w, z, tone=lambda X, Y, D: 1 + D * 14)
    g = ramp(C(['3a7a3a', '5a8a3a', '2a6a4a'][r.integers(3)])); fr = fruit or C(['d8482a', 'e8a030', 'c83a5a'][r.integers(3)])
    for i in range(7):
        a = i * 2.4; q = .0 if i == 0 else .62; cx, cy = x + np.cos(a) * q * s, y + (1.75 + np.sin(a) * q * .75) * s; b.fill(ell(cx, cy, .46 * s, .40 * s, 18), g, z, tone=lambda X, Y, D, cx=cx, cy=cy: 1.0 + D / s * 7 + (Y - cy) / s * 2)
        b.fill(ell(cx + .1 * s, cy, .12 * s, .12 * s, 10), ramp(fr), z * .85, tone=lambda X, Y, D: 1 + D * 16)
def palm(b, x, y, s, r, f=1, z=.13):
    w = ramp(C('9a6a3a')); b.fill(curve(T([[-.13, 0], [.13, 0], [.10, 1.0], [.12, 1.9], [-.08, 1.9], [-.08, 1.0]], x, y, s)), w, z, tone=lambda X, Y, D: 2 + 1.6 * np.sin(Y / s * 22)); g = ramp(C('4a8a3a'))
    for a in np.linspace(-.3, np.pi + .3, 9): b.line(curve(np.array([[0, 1.9], [np.cos(a) * .55, 1.95 + np.sin(a) * .55], [np.cos(a) * 1.05, 1.75 + np.sin(a) * .55]]) * s + [x, y], False), [g[1], g[2], g[3]], .17 * s, z)
def house(b, x, y, s, r, f=1, z=.13, lit=False):
    w = ramp(C(['d8c49a', 'c8a078', 'b8b0a0', 'd8a888'][r.integers(4)])); ro = ramp(C(['b8482e', 'a8583a', '3a6a8a'][r.integers(3)])); h = r.uniform(1.0, 1.5)
    b.fill(T([[-.7, 0], [.7, 0], [.7, h], [-.7, h]], x, y, s), w, z, tone=lambda X, Y, D: 2.6 - (X - x) / s * 2); b.fill(T([[-.85, h], [.85, h], [0, h + .65]], x, y, s), ro, z, tone=lambda X, Y, D: 2 + 1.5 * np.sin(Y / s * 20))
    b.fill(curve(T([[-.18, 0], [.18, 0], [.18, .45], [0, .62], [-.18, .45]], x, y, s)), C('241624'), z * .9)
    for k in (-.43, .43): b.fill(T([[k - .11, h - .5], [k + .11, h - .5], [k + .11, h - .2], [k - .11, h - .2]], x, y, s), C('241624'), z * .85)
def tower(b, x, y, s, r, f=1, z=.13):
    w = ramp(C('b8b4a8')); b.fill(T([[-.42, 0], [.42, 0], [.36, 2.2], [-.36, 2.2]], x, y, s), w, z, tone=lambda X, Y, D: 2.7 - (X - x) / s * 3.5)
    b.fill(T([[-.52, 2.2], [.52, 2.2], [.52, 2.6], [.3, 2.6], [.3, 2.42], [.12, 2.42], [.12, 2.6], [-.12, 2.6], [-.12, 2.42], [-.3, 2.42], [-.3, 2.6], [-.52, 2.6]], x, y, s), w[2], z * .9)
    for k in (.5, 1.2, 1.8): b.fill(T([[-.08, k], [.08, k], [.08, k + .3], [-.08, k + .3]], x, y, s), C('241624'), z * .8)
def ship(b, x, y, s, r, f=1, z=.13):
    w = ramp(C('8a4a2a')); sl = ramp(C(['e8dcc0', 'd8b8a0', 'c83a3a'][r.integers(3)])); b.line(T([[0, .3], [0, 2.3]], x, y, s, f), w[1], .1 * s, z)
    b.fill(curve(T([[.08, 2.15], [1.0, 1.6], [1.15, .9], [.08, .75]], x, y, s, f)), sl, z, tone=lambda X, Y, D: 2.4 + 1.6 * np.sin((X - x) / s * 9)); b.fill(curve(T([[-1.5, .75], [-1.2, .4], [0, .42], [1.2, .4], [1.6, .85], [1.25, -.05], [.6, -.3], [-.7, -.3], [-1.2, 0]], x, y, s, f)), w, z, tone=lambda X, Y, D: 1.8 + 1.5 * np.sin(Y / s * 17))
    b.fill(ell(x + 1.1 * s * f, y + .3 * s, .1 * s, .1 * s, 10), WHITE, z * .8)
def vase(b, x, y, s, r, f=1, z=.11):
    c = ramp(C(['b8583a', '3a6a9a', 'c8a040'][r.integers(3)])); b.fill(curve(T([[-.25, 0], [.25, 0], [.55, .55], [.42, .95], [.18, 1.12], [.3, 1.35], [-.3, 1.35], [-.18, 1.12], [-.42, .95], [-.55, .55]], x, y, s)), c, z, tone=lambda X, Y, D: 1 + D / s * 11); b.line(T([[-.5, .62], [.5, .62]], x, y, s), WHITE, .1 * s, z * .8)
def rosette(b, x, y, s, r, f=1, z=.12):
    c = [C('b84a3a'), C('e8dcc0')] if r.random() < .5 else [C('3a6a8a'), C('e8dcc0')]
    for i in range(8): a = i * np.pi / 4; b.fill(curve(np.array([[.15, 0], [.5, .22], [.95, 0], [.5, -.22]]) @ np.array([[np.cos(a), np.sin(a)], [-np.sin(a), np.cos(a)]]) * s + [x, y]), c[i % 2], z)
    b.fill(ell(x, y, .16 * s, .16 * s, 12), GOLDS, z, GOLD)
def deer(b, x, y, s, r, f=1, z=.12):
    c = ramp(C('b87a48'))
    for k in (-.6, -.38, .35, .58): b.line(T([[k, .75], [k + .04, .4], [k - .02, 0]], x, y, s, f), c[1], .1 * s, z)
    b.fill(curve(T([[-.8, .85], [-.5, 1.12], [.2, 1.08], [.55, 1.35], [.62, 1.7], [.95, 1.62], [1.05, 1.5], [.82, 1.42], [.72, .95], [.4, .68], [-.6, .62]], x, y, s, f)), c, z, tone=lambda X, Y, D: 1.2 + D * 13)
    for d in (0, .14): b.line(curve(T([[.66 + d, 1.7], [.56 + d, 2.0], [.72 + d, 2.3]], x, y, s, f), False), C('5a3a20'), .06 * s, z * .8); b.line(T([[.58 + d, 1.95], [.40 + d, 2.15]], x, y, s, f), C('5a3a20'), .05 * s, z * .8)
    b.fill(ell(x + .80 * s * f, y + 1.57 * s, .05 * s, .05 * s, 8), C('101018'), z * .7)
def lion(b, x, y, s, r, f=1, z=.12):
    c = ramp(C('d8a048')); m = ramp(C('a85a28'))
    for k in (-.7, -.45, .3, .55): b.line(T([[k, .7], [k + .05, .35], [k + .05, .02], [k + .2, .02]], x, y, s, f), c[1], .15 * s, z)
    b.fill(curve(T([[-.9, .8], [-.5, 1.1], [.4, 1.05], [.6, .75], [.2, .55], [-.7, .55]], x, y, s, f)), c, z, tone=lambda X, Y, D: 1.2 + D * 13); b.line(curve(T([[-.85, .9], [-1.2, 1.2], [-1.05, 1.6]], x, y, s, f), False), c[1], .08 * s, z)
    b.fill(ell(x + .68 * s * f, y + 1.18 * s, .42 * s, .46 * s, 20), m, z, tone=lambda X, Y, D: 1.6 + 1.5 * np.sin(np.arctan2(Y - y - 1.18 * s, X - x - .68 * s * f) * 11)); b.fill(ell(x + .78 * s * f, y + 1.16 * s, .24 * s, .27 * s, 16), c[3], z * .85)
    for k in (.70, .88): b.fill(ell(x + k * s * f, y + 1.22 * s, .04 * s, .045 * s, 8), C('101018'), z * .7)
def mask(b, x, y, s, r, f=1, z=.11):
    c = ramp(C(['e8d8b0', 'd8a070', 'b8c8c8'][r.integers(3)])); b.fill(curve(T([[0, -.9], [.5, -.55], [.62, .1], [.5, .7], [0, .85], [-.5, .7], [-.62, .1], [-.5, -.55]], x, y, s)), c, z, tone=lambda X, Y, D: 1.4 + D / s * 8)
    for k in (-1, 1): b.fill(curve(T([[k * .1, .2], [k * .28, .36], [k * .46, .16], [k * .28, .08]], x, y, s)), C('180c14'), z * .8); b.line(T([[k * .08, .42], [k * .5, .5]], x, y, s), C('7a2a1a'), .08 * s, z * .8)
    h = 1 if r.random() < .5 else -1; b.fill(curve(T([[-.3, -.3 + .1 * h], [0, -.36 - .08 * h], [.3, -.3 + .1 * h], [.2, -.55], [0, -.62], [-.2, -.55]], x, y, s)), C('5a0c14'), z * .8)
def column(b, x, y, s, r, f=1, z=.13):
    w = ramp(C(['c8c4b8', '9ab0a8', 'c89a90'][r.integers(3)])); b.fill(T([[-.2, .15], [.2, .15], [.17, 2.0], [-.17, 2.0]], x, y, s), w, z, tone=lambda X, Y, D: 3.2 - (X - x) / s * 9); b.fill(T([[-.32, 0], [.32, 0], [.26, .18], [-.26, .18]], x, y, s), w[1], z); b.fill(T([[-.2, 2.0], [.2, 2.0], [.36, 2.35], [-.36, 2.35]], x, y, s), GOLDS, z, GOLD)
def curtain(b, x, y, s, r, f=1, z=.12):
    """An empty place between two columns, where somebody used to stand."""
    b.fill(T([[-1, 0], [1, 0], [1, 2.0], [.7, 2.6], [0, 2.85], [-.7, 2.6], [-1, 2.0]], x, y, s), [C('1a0c20'), C('2c1430')], z)
    v = ramp(C(['e0d0b0', 'c84a4a', '4a7a9a'][r.integers(3)]))
    for k in (-1, 1): b.fill(curve(T([[k * .95, 2.2], [k * .05, 2.2], [k * .3, 1.2], [k * .62, .8], [k * .5, 0], [k * .95, 0]], x, y, s)), v, z, tone=lambda X, Y, D: 2 + 1.7 * np.sin((X - x) / s * 15 + (Y - y) / s * 2))
    b.line(T([[-1.0, 0], [-1.0, 2.05], [-.7, 2.65], [0, 2.92], [.7, 2.65], [1, 2.05], [1, 0]], x, y, s), GOLDS, .14 * s, z, GOLD)
def vine(b, x, y, s, r, f=1, z=.11):
    g = ramp(C('4a7a3a')); q = curve(np.array([[-1, 0], [-.5, .35], [0, 0], [.5, -.35], [1, 0]]) * s + [x, y], False); b.line(q, C('6a4a2a'), .08 * s, z)
    for i, k in enumerate((-.75, -.25, .25, .75)):
        sg = 1 if i % 2 else -1; b.fill(curve(T([[k, .05 * sg], [k + .2, .3 * sg], [k, .55 * sg], [k - .2, .3 * sg]], x, y, s)), g, z, tone=lambda X, Y, D: 1 + D * 16)
        for u, v in ((0, 0), (.13, .02), (.065, -.12), (.06, .13)): b.fill(ell(x + (k + u - .05) * s, y + (-.32 * sg + v) * s, .075 * s, .075 * s, 8), ramp(C('7a3a7a')), z * .8)
def star(b, x, y, s, r, f=1, z=.12): b.star(x, y, .30 * s, GOLDS)
def knot(b, x, y, s, r, f=1, z=.11):
    for k, c in ((0, 'b84a3a'), (np.pi / 2, '3a6a8a')):
        t = np.linspace(0, 2 * np.pi, 40, endpoint=False); q = np.c_[np.cos(t) * .85, np.sin(t) * .32]; R = np.array([[np.cos(k + .78), np.sin(k + .78)], [-np.sin(k + .78), np.cos(k + .78)]]); b.line(q @ R * s + [x, y], ramp(C(c))[1:4], .16 * s, z, closed=True)
ALL = {k: v for k, v in list(globals().items()) if callable(v) and k not in ('T', 'C', 'ramp', 'ell', 'curve', 'rows', 'Paint', 'cKDTree')}
