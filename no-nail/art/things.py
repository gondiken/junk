"""Makes assets/things_n.png and things_c.png: the iron things, as relief (normal x, normal y, shade, cover) and colour (rgb, polish).
Every thing is built as a height above the table, so the game can light it from one lamp whichever way it lies."""
import numpy as np, sys
from PIL import Image
from scipy.ndimage import gaussian_filter as blur, zoom
S = 512; SS = 2; N = S * SS
OUT = sys.argv[1] if len(sys.argv) > 1 else 'assets'
rng = np.random.default_rng(5)
yy, xx = np.mgrid[0:N, 0:N]; X = (xx + .5) / N * 2 - 1; Y = (yy + .5) / N * 2 - 1  # y down
def noise(f, o=4, seed=0):
    r = np.random.default_rng(seed); a = np.zeros((N, N)); k = 1
    for i in range(o):
        n = max(2, int(f * 2**i)) + 3; g = r.random((n, n)); z = zoom(g, N / (n - 3) , order=3)[:N, :N] if False else None
        c = np.linspace(0, n - 3, N); from scipy.ndimage import map_coordinates as mc
        if i == 0: pass
        z = mc(g, np.meshgrid(c + 1, c + 1, indexing='ij'), order=1); a += z * k; k *= .5
    return a / (2 - 2**(1 - o)) - .5
PIT = noise(26, 4, 1); HAM = noise(7, 2, 2); FINE = noise(110, 2, 3); GRIME = noise(4, 4, 4)
def seg(ax, ay, bx, by):
    dx, dy = bx - ax, by - ay; t = np.clip(((X - ax) * dx + (Y - ay) * dy) / (dx * dx + dy * dy), 0, 1)
    ex, ey = X - ax - t * dx, Y - ay - t * dy
    return np.hypot(ex, ey), t, (ex * dy - ey * dx) / np.hypot(dx, dy)
class Thing:
    def __init__(s): s.h = np.full((N, N), -1.); s.c = np.zeros((N, N, 3)); s.p = np.zeros((N, N))
    def put(s, h, col, polish=.55, base=0.):
        """h: height or below 0 outside"""
        m = (h > 0) & (h + base > s.h); s.h = np.where(m, h + base, s.h)
        s.c[m] = col; s.p[m] = polish
    def cut(s, d, soft=.02):
        """takes away where d < 0"""
        k = np.clip(d / soft, 0, 1); s.h = np.where(k <= 0, -1, np.where((k < 1) & (s.h > 0), s.h * np.sqrt(1 - (1 - k)**2), s.h))
def rod(d, r, flat=0.):
    """round bar of radius r: d is the distance to its middle line"""
    q = np.clip(d / r, 0, 1); return np.where(d < r, r * np.sqrt(np.clip(1 - np.maximum(0, (q - flat) / (1 - flat))**2, 0, 1)) + 1e-4, -1)
def slab(sd, t, bevel):
    """plate with thickness t; sd: signed distance, below 0 inside"""
    k = np.clip(-sd / bevel, 0, 1); return np.where(sd < 0, t * np.sqrt(np.clip(1 - (1 - k)**2, 0, 1)) + 1e-4, -1)
def circle(cx, cy, r): return np.hypot(X - cx, Y - cy) - r
def box(cx, cy, w, h, r=0., a=0.):
    c, s = np.cos(a), np.sin(a); u = (X - cx) * c + (Y - cy) * s; v = -(X - cx) * s + (Y - cy) * c
    qx, qy = np.abs(u) - w + r, np.abs(v) - h + r
    return np.hypot(np.maximum(qx, 0), np.maximum(qy, 0)) + np.minimum(np.maximum(qx, qy), 0) - r
IRON = np.array([.30, .31, .34]); DARK = np.array([.17, .17, .19]); STEEL = np.array([.56, .58, .62]); BLUED = np.array([.20, .24, .33])
def thread(t, pts, r, col, twist=60):
    """wool wound around or trailing; pts: polyline"""
    run = 0
    for (a, b, z0), (c, d, z1) in zip(pts, pts[1:]):
        L = np.hypot(c - a, d - b); q, u, e = seg(a, b, c, d); w = rod(q, r); tw = np.sin((run + u * L) * twist * 2 + e / r * 1.6)
        m = (w > 0) & (w + z0 + (z1 - z0) * u > t.h); t.h = np.where(m, w * (1 + .22 * tw) + z0 + (z1 - z0) * u, t.h)
        t.c[m] = (np.array(col) * (1 + .16 * tw[..., None]))[m]; t.p[m] = 0; run += L
def curve(f, n=24): return [f(i / n) for i in range(n + 1)]
def bezier(a, b, c, d, z=0., n=18):
    return [tuple((1-t)**3*np.array(a)+3*(1-t)**2*t*np.array(b)+3*(1-t)*t*t*np.array(c)+t**3*np.array(d)) + (z,) for t in np.linspace(0, 1, n + 1)]

def nail():
    t = Thing(); P = [(.03, -.62), (.02, -.30), (.00, -.02), (-.03, .22), (-.13, .46), (-.29, .70), (-.40, .84)]; W = [.105, .10, .095, .088, .072, .042, .012]
    best = np.full((N, N), -1.)
    for (a, b), (c, d), r0, r1 in zip(P, P[1:], W, W[1:]):
        q, u, e = seg(a, b, c, d); r = r0 + (r1 - r0) * u; k = q / r
        # forged by hand: a square bar lying on its edge, so it has a ridge
        h = np.where(k < 1, r * (1.12 - .85 * np.abs(e / r + .12)), -1); best = np.maximum(best, h)
    best = np.where(best > 0, best + HAM * .035, best); t.put(np.maximum(best, -1), IRON)
    # rose head: a low pyramid with four hammered faces
    a = .22; u = (X - .035) * np.cos(a) + (Y + .69) * np.sin(a); v = (-(X - .035) * np.sin(a) + (Y + .69) * np.cos(a)) * 1.5
    d = np.maximum(np.maximum(abs(u), abs(v)), (abs(u) + abs(v)) * .78) + HAM * .05; t.put(np.where(d < .235, .25 - .55 * d + .02 * (u > 0), -1), IRON * 1.1, .6)
    for z in range(3): thread(t, [(-.13, -.40 + z * .062, .02), (-.05, -.385 + z * .062, .11), (.05, -.395 + z * .062, .115), (.14, -.425 + z * .062, .02)], .034, (.96, .74, .16))
    thread(t, bezier((.12, -.32), (.30, -.34), (.26, -.12), (.42, -.10), .0), .030, (.96, .74, .16))
    return t
def key():
    t = Thing()
    for cx, cy in ((0, -.66), (-.20, -.44), (.20, -.44)):
        t.put(rod(np.abs(circle(cx, cy, .155)), .062, .2), IRON)
    q, u, e = seg(0, -.34, 0, .84); t.put(rod(q, .072), IRON)
    for y, r in ((-.27, .125), (-.19, .10), (.40, .098)): q, u, e = seg(-.05, y, .05, y); t.put(rod(q, .042) , IRON * 1.15, .7, .06)
    bit = box(.24, .64, .19, .165, .015); t.put(slab(bit, .075, .03), IRON)
    t.cut(box(.36, .64, .10, .028)); t.cut(box(.20, .80, .035, .07)); t.cut(box(.20, .48, .035, .07))
    thread(t, bezier((-.02, -.66), (-.30, -.92), (-.52, -.62), (-.60, -.80), .05), .030, (.20, .42, .74))
    thread(t, bezier((-.02, -.66), (-.22, -.98), (-.60, -.88), (-.76, -.62), .05), .030, (.20, .42, .74))
    return t
def horseshoe():
    t = Thing(); a = np.arctan2(X, -(Y + .02)); r = np.hypot(X * 1.06, (Y + .02) * .92); d = np.abs(r - .60)
    w = .155 - .035 * np.clip(np.abs(a) / 2.6, 0, 1); gap = np.abs(a) - 2.55
    sd = np.maximum(d - w, gap * .55); h = slab(sd, .10, .05); h = np.where((h > 0) & (np.abs(r - .63) < .03) & (np.abs(a) < 2.1), h - .035, h); t.put(np.where(h > 0, h + HAM * .02, -1), IRON)
    for i in (-3, -2, -1, 1, 2, 3):
        q = i * .55; x, y = .63 / 1.06 * np.sin(q), -.63 / .92 * np.cos(q) - .02; t.cut(box(x, y, .028, .043, .005, q), .012)
    for s in (-1, 1): t.put(slab(box(s * .335, .555, .09, .055, .02, -s * .55), .15, .04), IRON * 1.05)
    for z in range(3): thread(t, [(-.10 + z * .07, -.86, .0), (-.09 + z * .07, -.74, .11), (-.09 + z * .07, -.56, .11), (-.10 + z * .07, -.45, .0)], .036, (.24, .56, .36))
    return t
def needle():
    t = Thing(); q, u, e = seg(0, -.88, 0, .92); r = .058 * np.clip(1.06 - np.clip(u * 1.12 - .5, 0, 1) * 1.6, .12, 1) * np.clip(u * 9 + .45, 0, 1)**.5
    t.put(rod(q, 1.0 * r + 1e-3), STEEL, .9); t.cut(box(0, -.72, .017, .085, .016), .012)
    thread(t, bezier((.0, -.70), (.30, -.86), (.40, -.40), (.18, -.22), .03), .026, (.93, .46, .62)); thread(t, bezier((.18, -.22), (.0, -.05), (.34, .16), (.36, .34), .03), .026, (.93, .46, .62))
    thread(t, bezier((.0, -.70), (-.22, -.66), (-.30, -.52), (-.24, -.34), .03), .026, (.93, .46, .62))
    return t
def bell():
    t = Thing(); y = (Y + .52) / 1.15; w = np.where(y < 0, 0, .20 + .10 * np.sqrt(np.clip(y, 0, 1)) + .30 * np.clip(y, 0, 1)**2.4)
    in_ = (y > 0) & (y < 1) & (abs(X) < w); k = np.clip(np.abs(X) / np.maximum(w, 1e-3), 0, 1); top = np.clip(y / .16, 0, 1)
    h = np.where(in_, .34 * np.sqrt(1 - k * k) * np.sqrt(1 - (1 - top)**2) + .002, -1)
    for y0 in (.80, .90): h = np.where(in_ & (np.abs(y - y0) < .018), h + .02, h)
    t.put(h, np.array([.33, .33, .35]), .6); q, u, e = seg(-.57, .63, .57, .63); t.put(rod(q, .058), IRON * 1.2, .7, .02)
    t.put(np.where(circle(0, .74, .12) < 0, np.sqrt(np.clip(.12**2 - np.hypot(X, Y - .74)**2, 0, 1)) + .01, -1), DARK * 1.3, .7)
    t.put(rod(np.abs(circle(0, -.66, .15)), .052), IRON, .6)
    thread(t, bezier((-.14, -.66), (-.36, -.62), (-.36, -.30), (-.56, -.34), .02), .034, (.62, .40, .72)); thread(t, bezier((-.14, -.66), (-.44, -.80), (-.52, -.50), (-.74, -.60), .02), .034, (.62, .40, .72))
    return t
def spring():
    t = Thing(); n = 8
    for i in range(n):
        y = -.62 + i * .172; q, u, e = seg(-.34, y + .10, .34, y - .02); arch = np.sqrt(np.clip(1 - (2 * u - 1)**2, 0, 1)); h = rod(q, .054); t.put(np.where(h > 0, h + arch * .22, -1), STEEL * .85, .8)
        if i < n - 1: q, u, e = seg(.34, y - .02, -.34, y + .272); h = rod(q, .050); t.put(np.where(h > 0, h, -1), DARK, .6)
    thread(t, bezier((.30, -.62), (.5, -.80), (.48, -.94), (.70, -.88), .05), .032, (.98, .55, .22))
    thread(t, bezier((.30, -.62), (.56, -.66), (.62, -.56), (.78, -.66), .05), .032, (.98, .55, .22))
    return t
def scissors(which=0):
    t = Thing()
    for s in ((1, -1) if which == 0 else (which,)):
        a = .16 * s; c, si = np.cos(a), np.sin(a); u = X * c + (Y - .02) * si; v = -X * si + (Y - .02) * c
        w = .115 * np.clip((v + .94) / .55, 0, 1)**.7; bl = np.maximum(np.maximum(np.abs(u + s * .02) - w, v - .15), -.94 - v); h = np.where(bl < 0, .055 + .05 * np.clip((u * s + w) / .2, 0, 1), -1)
        t.put(h, STEEL, .9, .035 if s > 0 else 0); q, uu, e = seg(-.0, .08, s * -.10, .40); cx, cy = 0, 0
        X0 = s * -.0; q2 = np.hypot(u + s * 0, np.maximum(0, np.abs(v - .22) - .14)); t.put(rod(q2, .068, .2), DARK * 1.3, .5, .03 if s > 0 else 0)
        rr = np.hypot((u + s * .13) / .8, (v - .60) / 1.12); t.put(rod(np.abs(rr - .22), .062, .2), DARK * 1.3, .5, .03 if s > 0 else 0)
    t.put(np.where(circle(0, .02, .062) < 0, np.sqrt(np.clip(.062**2 - np.hypot(X, Y - .02)**2, 0, 1)) * .7 + .001, -1), IRON * 1.5, .8, .13)
    thread(t, bezier((.26, .52), (.44, .40), (.50, .62), (.72, .50), .03), .032, (.30, .68, .70))
    return t
def lock():
    t = Thing(); q = np.where(Y < -.22, np.abs(np.hypot(X, Y + .22) - .33), np.where(Y < .1, np.abs(np.abs(X) - .33), 9)); t.put(rod(q, .085), STEEL * .8, .8)
    sd = np.minimum(np.maximum(box(0, .28, .54, .42, .10), -9), 9); sd = np.maximum(sd, np.hypot(X * .86, (Y - .10) * .80) - .60); t.put(slab(sd, .24, .13), IRON, .5)
    t.put(slab(circle(0, .28, .20), .05, .03), IRON * 1.35, .7, .22); k = np.minimum(circle(0, .23, .060), box(0, .33, .026, .10, .01)); m = (k < 0) & (t.h > 0); t.h = np.where(m, .06, t.h); t.c[m] = (.03, .03, .035); t.p[m] = 0
    for i in range(6): a = i * np.pi / 3 + .5; x, y = .40 * np.sin(a) * 1.08, .28 + .34 * np.cos(a) * .85; t.put(np.where(circle(x, y, .035) < 0, np.sqrt(np.clip(.035**2 - np.hypot(X - x, Y - y)**2, 0, 1)), -1), IRON * 1.4, .8, .215)
    return t
def tack():
    t = Thing(); r = np.hypot(X, Y); t.put(np.where(r < .62, .30 * np.sqrt(np.clip(1 - (r / .66)**2, 0, 1)) + .01, -1), STEEL, .95); return t
def tin():   # a round tin of pins, lid off: seen from above
    t = Thing(); r = np.hypot(X, Y); t.put(np.where(r < .84, .04, -1), np.array([.42, .45, .47]), .5); t.put(rod(np.abs(r - .84), .055), np.array([.70, .60, .34]), .8, .17)
    t.put(rod(np.abs(r - .745), .02), np.array([.28, .48, .50]), .5, .15)
    rg = np.random.default_rng(3)
    for i in range(46):
        a = rg.random() * 6.3; l = rg.random()**.5 * .44; x, y = l * np.cos(a), l * np.sin(a); b = rg.random() * 3.14; q, u, e = seg(x - .26 * np.cos(b), y - .26 * np.sin(b), x + .26 * np.cos(b), y + .26 * np.sin(b))
        z = .05 + i * .0022; t.put(np.where(r < .74, rod(q, .015), -1), STEEL * 1.1, .9, z); hx, hy = x - .26 * np.cos(b), y - .26 * np.sin(b); rr = np.hypot(X - hx, Y - hy)
        if i % 3 == 0: t.put(np.where((rr < .046) & (r < .74), np.sqrt(np.clip(.046**2 - rr**2, 0, 1)) + .001, -1), [(.95, .93, .86), (.20, .42, .74), (.96, .74, .16)][i // 3 % 3], .9, z)
    return t
def nut():
    t = Thing(); a = np.arctan2(Y, X); r = np.hypot(X, Y); d = np.maximum.reduce([np.abs(X * np.cos(k * np.pi / 3) + Y * np.sin(k * np.pi / 3)) for k in range(3)])
    t.put(slab(np.maximum(d - .62, .30 - r), .22, .09), IRON * 1.2, .7); m = (r < .37) & (r >= .30); t.h = np.where(m, .10 + .03 * np.sin(a + r * 160), t.h); return t
def cap():  # crown cork, upside down is dull; seen from above
    t = Thing(); r = np.hypot(X, Y); a = np.arctan2(Y, X); R = .74 + .05 * np.cos(a * 21); t.put(np.where(r < R, .16 * np.sqrt(np.clip(1 - np.clip((r - .52) / (R - .52), 0, 1)**2, 0, 1)) * (1 + .12 * np.cos(a * 21) * (r > .55)) + .003, -1), np.array([.22, .47, .44]), .7)
    m = (np.abs(r - .40) < .02) & (t.h > 0); t.c[m] = (.93, .90, .80); st = r * (1 + .32 * np.cos(5 * a + 1.57)) < .24; t.c[st] = (.93, .90, .80); return t
def plug():  # the nest: a flake of rust curling from a chip
    t = Thing(); r = np.hypot(X, Y); d = r + GRIME * .5 + HAM * .3; t.put(np.where(d < .62, .05 + .12 * np.clip((.62 - d) * 3, 0, 1) + .10 * np.abs(PIT) + .07 * (np.floor((d + PIT * .1) * 9) % 2), -1), np.array([.47, .20, .07]), .0); return t
def blade():  # one half of the scissors
    return scissors(1)
def penny():
    t = Thing(); r = np.hypot(X, Y); a = np.arctan2(Y, X); C = np.array([.72, .40, .20]); t.put(slab(r - .84, .12, .05), C, .7); t.put(rod(np.abs(r - .775), .045), C * 1.1, .8, .09)
    m = (np.abs(r - .66) < .02) & (np.sin(a * 36) > -.1); t.h = np.where(m, t.h + .03, t.h)
    # an owl on it, so that it is nobody's real money
    body = np.hypot(X / .30, (Y - .10) / .42) - 1; t.put(np.where(body < 0, .06 * np.sqrt(np.clip(-body, 0, 1)) + .002, -1), C * 1.12, .75, .115)
    for sx in (-1, 1): t.put(rod(np.abs(np.hypot(X - sx * .13, Y + .14) - .085), .03), C * 1.2, .8, .15); t.put(np.where(np.hypot(X - sx * .13, Y + .14) < .035, .03, -1), C * .6, .8, .15); q, u, e = seg(sx * .10, -.30, sx * .25, -.40); t.put(rod(q, .035), C * 1.1, .8, .13)
    for i in range(3): q, u, e = seg(-.12 + i * .12, .12, -.12 + i * .12, .30); t.put(rod(q, .02), C * .9, .7, .17)
    g = np.clip(GRIME * 3 + .1, 0, 1) * (t.h < .13); t.c = t.c * (1 - g[..., None] * .6) + np.array([.24, .56, .47]) * g[..., None] * .6; return t
def magnet():  # a button from the fridge door: red enamel in an iron cup
    t = Thing(); r = np.hypot(X, Y); t.put(slab(r - .74, .20, .07), IRON * 1.25, .7); t.put(np.where(r < .60, .10 * np.sqrt(np.clip(1 - (r / .64)**2, 0, 1)) + .02, -1), np.array([.72, .10, .08]), 1., .17)
    m = (np.abs(r - .42) < .035) & (t.h > 0); t.c[m] = (.95, .90, .78); k = np.minimum(box(-.15, 0, .055, .17), np.minimum(box(.15, 0, .055, .17), np.maximum(np.abs(np.hypot(X, Y + .16) - .15) - .055, Y + .14))); t.c[k < 0] = (.95, .90, .78); return t
def wingnut():  # hops on its two wings
    t = Thing(); r = np.hypot(X, Y)
    for sx in (-1, 1): q = np.hypot((X - sx * .50) / 1.15, (Y + .06 + .16 * np.abs(X)) / .74); t.put(np.where(q < .36, .20 * np.sqrt(np.clip(1 - (q / .37)**4, 0, 1)) + .01, -1), STEEL * .72, .7); d, u, e = seg(sx * .20, 0, sx * .46, -.10); t.put(rod(d, .15), STEEL * .72, .7)
    t.put(slab(np.maximum(r - .34, .15 - r), .34, .10), STEEL * .8, .8); m = (r < .19) & (r >= .15) & (t.h > 0); t.h = np.where(m, .2, t.h); return t
def lid():  # of a jam jar, knurled at the rim
    t = Thing(); r = np.hypot(X, Y); a = np.arctan2(Y, X); R = .86 + .018 * np.cos(a * 44); t.put(np.where(r < R, .20 * np.sqrt(np.clip(1 - np.clip((r - .72) / (R - .72), 0, 1)**2, 0, 1)) * (1 - .10 * (np.cos(a * 44) < 0) * (r > .74)) + .003, -1), np.array([.80, .72, .50]), .6)
    t.h = np.where(r < .60, t.h - .035, t.h); m = np.abs(r - .62) < .025; t.h = np.where(m, t.h + .02, t.h); g = (r < .58) & (((X * 5 + .5) % 1 < .5) ^ ((Y * 5 + .5) % 1 < .5)); t.c[g] = (.70, .22, .16); return t
THINGS = [nail, key, horseshoe, needle, bell, spring, scissors, lock, tack, tin, magnet, cap, plug, wingnut, penny, lid]
def bake(f):
    t = f(); m = t.h > 0; h = np.where(m, t.h + (t.p > .01) * (PIT * .012 + FINE * .006), 0)
    dx = np.gradient(blur(h, 1.6), axis=1) * N / 2; dy = np.gradient(blur(h, 1.6), axis=0) * N / 2
    # inside the edge only
    nz = 1 / np.sqrt(1 + dx * dx + dy * dy); nx, ny = -dx * nz, -dy * nz
    ao = np.clip(1 - (blur(np.where(m, h, 0), N * .03) - h) * 3.2, .25, 1) * np.clip(1 - (blur(h, N * .010) - h) * 6, .4, 1)
    c = t.c * (1 + GRIME[..., None] * .35 + PIT[..., None] * .25); p = np.clip(t.p + GRIME * .3, 0, 1) * (t.p > .01)
    a = m.astype(float)
    def dn(z, w=None):
        w = a if w is None else w; q = (z * w).reshape(S, SS, S, SS).sum((1, 3)); return q / np.maximum(w.reshape(S, SS, S, SS).sum((1, 3)), 1e-3)
    al = a.reshape(S, SS, S, SS).mean((1, 3))
    n = np.stack([dn(nx) * .5 + .5, dn(ny) * .5 + .5, dn(ao), al], -1); k = np.stack([dn(np.clip(c[..., i], 0, 1)) for i in range(3)] + [dn(p)], -1)
    return n, k
if __name__ == '__main__':
    from multiprocessing import Pool
    with Pool(4) as p: r = p.map(bake, THINGS)
    W = 4; H = (len(r) + W - 1) // W; A = np.zeros((H * S, W * S, 4)); B = A.copy()
    for i, (n, k) in enumerate(r): y, x = i // W * S, i % W * S; A[y:y+S, x:x+S] = n; B[y:y+S, x:x+S] = k
    # bleed colours outward so edges stay clean
    for q in (A, B): pass
    Image.fromarray((A * 255).round().astype('uint8')).save(OUT + '/things_n.png'); B8 = (B * 255).round().astype('uint8'); Image.fromarray(B8).save(OUT + '/things_c.png')
    # a lit look at them
    nx, ny = A[..., 0] * 2 - 1, A[..., 1] * 2 - 1; nz = np.sqrt(np.clip(1 - nx**2 - ny**2, 0, 1)); L = np.array([-.5, -.6, .62]); d = np.clip(nx * L[0] + ny * L[1] + nz * L[2], 0, 1); s = np.clip(nz * .8 - nx * .3 - ny * .42, 0, 1)**24
    v = (B[..., :3] * (.35 + 1.1 * d[..., None]) + (s * B[..., 3])[..., None] * .8) * A[..., 2:3]; a = A[..., 3:]; Image.fromarray((np.clip(v * a + .87 * (1 - a), 0, 1) * 255).astype('uint8')).resize((W * 300, H * 300)).save('/tmp/things.png')
