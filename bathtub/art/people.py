"""The people of the house in their nightclothes. Side view, facing right; feet stand on y = 0, up is negative."""
import numpy as np
from ink import *

def lerp(a, b, t): return a + (b - a) * t
def knee(hip, foot, l1, l2, bend=1):
    """Where the joint between two bones lies."""
    h, f = np.array(hip, float), np.array(foot, float); d = f - h; L = min(np.hypot(*d), (l1 + l2) * .999); u = d / (np.hypot(*d) + 1e-6)
    a = (l1 * l1 - l2 * l2 + L * L) / (2 * L); s = np.sqrt(max(l1 * l1 - a * a, 0)); return h + u * a + np.array([u[1], -u[0]]) * s * bend

class Pose:
    """phase: 0..1 of a walk or None; arm, arm2: where the hands go, from the shoulder; look: head tilt; eye: open, shut, wide, down."""
    def __init__(s, phase=None, arm=None, arm2=None, lean=0, look=0, eye='open', mouth='flat', lift=0, crouch=0, hold=None, sway=0, feet=None):
        s.__dict__.update(locals()); del s.__dict__['s']

WHO = {
    # height to shoulder, half width of shoulder, belly, hem; hem height; head size; skin and cloth darkness
    'stork':  dict(h=172, sh=15, bel=15, hem=21, hemy=62, head=(17, 21), skin=.10, cloth=.16, leg=.10, shoe=16),
    'ruler':  dict(h=132, sh=14, bel=14, hem=24, hemy=20, head=(15, 19), skin=.10, cloth=.85, leg=.1, shoe=13),
    'rosa':   dict(h=118, sh=18, bel=22, hem=33, hemy=22, head=(17, 19), skin=.42, cloth=.20, leg=.42, shoe=13),
    'finn':   dict(h=122, sh=20, bel=26, hem=21, hemy=52, head=(18, 19), skin=.20, cloth=.08, leg=.08, shoe=17),
    'dot':    dict(h=60,  sh=11, bel=14, hem=17, hemy=22, head=(18, 19), skin=.26, cloth=.12, leg=.12, shoe=10),
    'otto':   dict(h=134, sh=36, bel=27, hem=17, hemy=54, head=(15, 18), skin=.14, cloth=.75, leg=.14, shoe=14),
    'crumb':  dict(h=112, sh=22, bel=38, hem=31, hemy=36, head=(20, 19), skin=.55, cloth=.05, leg=.7, shoe=15),
    'pickle': dict(h=68,  sh=13, bel=19, hem=24, hemy=12, head=(15, 16), skin=.12, cloth=.45, leg=.1, shoe=12),
    'porter': dict(h=122, sh=17, bel=18, hem=18, hemy=58, head=(17, 19), skin=.22, cloth=1.0, leg=.95, shoe=15),
    'bell':   dict(h=120, sh=18, bel=25, hem=27, hemy=44, head=(18, 21), skin=.12, cloth=.28, leg=.12, shoe=13),
}

# Eleven years ago some of them looked different.
for n, d in dict(rosa=dict(sh=15, bel=16, hem=26, h=116), finn=dict(sh=17, bel=17, hem=17), otto=dict(h=98, sh=14, bel=12, hem=13, hemy=40, head=(16, 18), cloth=.18, shoe=12), crumb=dict(h=118, sh=17, bel=18, hem=20, head=(17, 20)),
                 pickle=dict(h=116, sh=14, bel=14, hem=23, hemy=18, head=(15, 18), cloth=.62, shoe=12)).items(): WHO[n + '2'] = {**WHO[n], **d, 'young': True}

def leg(s, hip, foot, w, d, shoe, who, up=0, far=False, s_still=False):
    l = max(4, np.hypot(hip[0] - foot[0], hip[1] - foot[1] + 3) * .503 if s_still else (abs(hip[1]) + 1) * .512); k = knee(hip, (foot[0], foot[1] - 3), l, l, 1); dark = .35 if far else 0
    bare = who == 'bell'
    p = s.stroke_path([hip, k, (foot[0], foot[1] - 3)], w, taper=0, press=.1, wob=.2); s.paper(p, .8); s.wash(p, d + dark * .5, edge=.6, wob=.4)
    s.pen([[(hip[0] - w * .5, hip[1]), (k[0] - w * .5, k[1]), (foot[0] - w * .42, foot[1] - 4)], [(hip[0] + w * .5, hip[1]), (k[0] + w * .5, k[1]), (foot[0] + w * .42, foot[1] - 5)]], 1.3)
    s.push(foot[0], foot[1], up)
    a = shoe
    if bare:
        f = [(-a * .35, -7), (-a * .42, -1), (a * .2, 0), (a * .85, 0), (a * .95, -3), (a * .4, -6), (a * .1, -9)]
        s.paper(blob(f), .8); s.wash(blob(f), d + dark * .4, edge=.4, wob=.3); s.pen(f, 1.3, closed=True); s.pen([[(a * (.62 + .11 * i), -1.2), (a * (.64 + .11 * i), -3)] for i in range(3)], .8)
    elif who == 'rosa' or who == 'ruler':
        f = [(-a * .5, -8), (-a * .5, -1), (a * .1, -1), (a * .9, 0), (a * .95, -3), (a * .35, -7), (0, -10)]
        s.paper(blob(f), .8); s.wash(blob(f), 1.0, wob=.3); s.pen(f, 1.3, closed=True); s.pen([(-a * .45, -3), (-a * .5, 0)], 2.4)
        if who == 'rosa': s.paper(oval(a * .75, -6, 3.4, 3)); s.pen(oval(a * .75, -6, 3.2, 3, lop=.1), 1, closed=True)
    else:
        big = 1.15 if who in ('otto', 'finn', 'crumb') else 1
        f = [(-a * .5, -7), (-a * .6, -1), (a * .2, 0), (a * .95 * big, 0), (a * 1.02 * big, -4), (a * .5, -8 * big), (0, -9)]
        s.paper(blob(f), .8); s.wash(blob(f), {'stork': 1.0, 'finn': 1.1, 'otto': .2, 'crumb': 1.1, 'dot': .9, 'pickle': .8, 'porter': 1.4}.get(who, .8), wob=.3); s.pen(f, 1.4, closed=True)
        if who == 'dot':
            for x in (.55, .8): s.paper(oval(a * x, -9, 1.6, 4, .3), .6); s.pen(oval(a * x, -9.5, 1.6, 4, .3), .9, closed=True)
        if who == 'pickle': s.wash(oval(a * .7, -7, 5, 4), .2); s.pen([[(a * .7 + np.cos(t) * 4, -8 + np.sin(t) * 3), (a * .7 + np.cos(t) * 6.5, -8 + np.sin(t) * 5)] for t in np.linspace(3.3, 6.4, 7)], .9)
    s.pop()

def hand(s, p, ang, skin, big=1.0, grip=False):
    s.push(p[0], p[1], ang, big)
    if grip: f = [(-2, -3.6), (4, -4.2), (6.5, -1), (5.5, 3.4), (0, 4)]
    else: f = [(-2, -3), (3, -3.6), (9, -2.6), (10, -.4), (6, 1), (9, 2.4), (6, 3.6), (0, 3.4)]
    s.paper(blob(f), .7); s.wash(blob(f), skin, wob=.2, edge=.35); s.pen(f, 1.15, closed=True)
    s.pen([(1, -3.2), (3.5, -6.2), (5, -5.4)] if not grip else [(1, -4), (4.5, -5)], 1.5); s.pop()

def arm(s, sh, h, w, sleeve, skin, who, cuff=.62, bend=-1, pattern=None, far=False, grip=False):
    d = np.hypot(h[0], h[1]); L = WHO[who]['h'] * .235 if who not in ('dot', 'pickle') or WHO[who].get('young') else WHO[who]['h'] * .30
    to = np.array(sh) + np.array(h) * min(1, L * 1.97 / (d + 1e-6)); e = knee(sh, to, L, L, bend); c = e + (to - e) * cuff
    ang = np.arctan2(*(to - e)[::-1]); hand(s, to, ang, skin + (.12 if far else 0), (.95 if WHO[who].get('young') else {'otto': 1.35, 'finn': 1.2, 'dot': .75, 'pickle': .8, 'crumb': 1.2}.get(who, 1)), grip)
    if cuff < .95:
        p = s.stroke_path([e, to], w * .62, taper=0, press=.1, wob=.1); s.paper(p, .6); s.wash(p, skin + (.1 if far else 0), wob=.3, edge=.4)
        n = np.array([-(to - e)[1], (to - e)[0]]) / (np.hypot(*(to - e)) + 1e-6) * w * .3; s.pen([[c + n, to + n * .8], [c - n, to - n * .8]], 1.15)
    q = [np.array(sh, float), e, c]; p = s.stroke_path(q, w, taper=0, press=.12, wob=.3); s.paper(p, .8); s.wash(p, sleeve + (.14 if far else 0), wob=.5)
    if pattern: pattern(s, p, q, w)
    v = [np.array(sh), e, c]; k = []
    for g in (1, -1):
        l = []
        for i, a in enumerate(v):
            t = (v[min(i + 1, 2)] - v[max(i - 1, 0)]); t = t / (np.hypot(*t) + 1e-6); l.append(a + np.array([-t[1], t[0]]) * w * .5 * g * (1.12 if i == 2 else 1))
        k.append(l)
    s.pen(k + ([[k[0][2], k[1][2]]] if who != 'otto' or WHO[who].get('young') else []), 1.45)
    if who == 'otto' and not WHO[who].get('young'):
        z = oval(sh[0], sh[1] + 2, w * .62, w * .62); s.paper(z, .5); s.wash(z, WHO[who]['cloth'], wob=.3); s.pen(z[10:], 1.4)
    return to, ang

def face(s, who, p, c):
    """Head drawn around 0, 0 (its middle), looking right."""
    rx, ry = c['head']; sk = c['skin']; o = lambda *q: [(x * rx, y * ry) for x, y in q]
    jaw = {'stork': [(-.75, -.6), (-.9, .1), (-.55, .75), (.1, 1.02), (.62, .95), (.78, .4), (.82, -.3), (.55, -.95), (-.2, -1.05)],
           'otto': [(-.85, -.6), (-.95, .2), (-.7, .85), (.2, 1.1), (.85, .95), (.95, .3), (.85, -.4), (.4, -1), (-.3, -1.02)],
           'dot': [(-.95, -.4), (-1, .3), (-.6, .85), (.15, 1), (.75, .8), (.98, .25), (.88, -.4), (.4, -.98), (-.45, -.98)],
           }.get(who, [(-.9, -.5), (-.98, .2), (-.62, .82), (.1, 1.02), (.7, .85), (.9, .3), (.86, -.35), (.45, -.98), (-.35, -1.0)])
    h = blob(o(*jaw)); s.paper(h, 1); s.wash(h, sk, edge=.35, wob=.4); 
    # Shade at the back of the head and a warm cheek.
    s.wash(blob(o((-.95, -.5), (-.98, .3), (-.6, .85), (-.25, .9), (-.5, .2), (-.5, -.6))), .16 + sk * .3, edge=0, wob=1.2)
    s.wash(oval(rx * .42, ry * .38, rx * .24, ry * .16), .17 + sk * .25, edge=0, soft=1.4)
    s.pen(o(*jaw), 1.6, closed=True)
    n = {'stork': 1.75, 'ruler': 1.0, 'rosa': .95, 'finn': 1.25, 'dot': .62, 'otto': .9, 'crumb': 1.15, 'pickle': 1.3, 'bell': 1.45, 'porter': 1.0}[who]
    droop = {'stork': .30, 'bell': .34, 'pickle': .25}.get(who, .08)
    nose = o((.72, -.16), (.80 + .30 * n, -.02 + droop * .4), (.84 + .42 * n, .14 + droop), (.72 + .28 * n, .30 + droop * .8), (.68, .26))
    np_ = curve(nose); s.paper(poly(np_), .2); s.wash(poly(np_), sk + .10, edge=.3, wob=.3); s.pen(nose, 1.6, taper=.2)
    # Eyes: the near one, and the far one just showing.
    ex, ey = rx * .44, -ry * .16
    e = p.eye
    if e == 'shut': s.pen([[(ex - 3.6, ey), (ex, ey + 2), (ex + 3.6, ey + .3)], [(ex + 8, ey + .4), (ex + 10, ey + 1.6), (ex + 12, ey + .2)]], 1.3)
    else:
        big = 1.5 if e == 'wide' else 1; oy = 1.4 if e == 'down' else 0
        if e == 'wide':
            for x in (ex, ex + 9): q = oval(x, ey, 4.4, 5); s.paper(q, 0); s.pen(q, 1.1, closed=True)
        s.fill(poly(oval(ex + (1 if e == 'wide' else 0), ey + oy, 1.75, 2.3 if e != 'wide' else 1.9)), 2.2, 0); s.fill(poly(oval(ex + 9.4, ey + oy, 1.5, 2.1)), 2.2, 0)
    br = {'open': 0, 'wide': -4, 'shut': 1, 'down': -1}[e]; bw = {'otto': 2.8, 'finn': 3, 'crumb': 2.4, 'bell': 2.4, 'stork': 2}.get(who, 1.3)
    s.pen([[(ex - 4.5, ey - 6.5 + br), (ex, ey - 8.4 + br), (ex + 4, ey - 7 + br)], [(ex + 7.5, ey - 7.5 + br), (ex + 11, ey - 7.8 + br)]], bw)
    mx, my = rx * .60, ry * .58
    if who not in ('otto', 'finn') or c.get('young'):
        m = {'flat': [(mx - 5, my), (mx + 1, my + .8), (mx + 5, my)], 'smile': [(mx - 6, my - 2), (mx - 1, my + 1.5), (mx + 5, my - 1.5)],
             'sad': [(mx - 5, my + 2), (mx, my), (mx + 5, my + 2.4)], 'o': oval(mx + 1, my + .5, 2.6, 3.2), 'grin': [(mx - 7, my - 3), (mx - 2, my + 2.5), (mx + 5, my - 2)]}[p.mouth]
        if p.mouth == 'o': s.fill(poly(m), 1.8, 0)
        else: s.pen(m, 1.4, taper=.6)
    ear = oval(-rx * .28, ry * .06, rx * .17, ry * .2, .1)
    if who not in ('rosa', 'dot', 'ruler', 'pickle'): s.paper(ear, .3); s.wash(ear, sk + .06, wob=.2); s.pen(ear, 1.2, closed=True); s.pen([(-rx * .32, 0), (-rx * .24, ry * .1)], .8)

def tufts(s, pts, r, w=1.1, d=1.6, n=60, seed=1, spread=1.0):
    """Curly or bristly hair as short pen marks over an area."""
    g = np.random.default_rng(seed); l = []
    for _ in range(n):
        i = g.integers(len(pts)); x, y = pts[i]; x += g.normal(0, r * .25); y += g.normal(0, r * .25); a = g.uniform(0, 6.28); q = r * .28 * spread
        l.append([(x + np.cos(a + t) * q, y + np.sin(a + t) * q) for t in np.linspace(0, 4.2, 6)])
    s.pen(l, w, d)

def hair(s, who, c, p, back=False):
    rx, ry = c['head']
    if who == 'stork' and not back:
        k = [(-rx * .98, -ry * .35), (-rx * .7, -ry * 1.2), (-rx * .1, -ry * 1.45), (rx * .55, -ry * 1.1), (rx * .92, -ry * .5)]; b = [(rx * .4, -ry * .5), (-rx * .3, -ry * .42)]
        tip = [(-rx * .1, -ry * 1.42), (-rx * .9, -ry * 2.0), (-rx * 1.9, -ry * 1.55), (-rx * 2.35, -ry * .7), (-rx * 1.9, -ry * .9), (-rx * 1.35, -ry * 1.0), (-rx * .9, -ry * .65)]
        q = poly(np.vstack([curve(k), b])); t = blob(tip)
        for z in (t, q): s.paper(z, .8); s.wash(z, .16, wob=.5)
        s.pen(tip[:-1], 1.5); s.pen(k, 1.6)
        for i in range(4): u = i / 4 + .1; s.wash(s.stroke_path([(lerp(-rx * .95, rx * .55, u), -ry * .5), (lerp(-rx * .75, rx * .35, u), -ry * 1.05), (lerp(-rx * .4, rx * .1, u), -ry * 1.38)], 3, wob=.1), .75, wob=.3)
        for u in (.25, .55, .8): x, y = lerp(-rx * .5, -rx * 2, u), -ry * (1.75 - .35 * abs(u - .4)); s.wash(s.stroke_path([(x - 2, y - 7), (x + 1, y + 9)], 3.2, wob=.1), .75, wob=.3)
        z = blob([(-rx * 1.08, -ry * .28), (rx * .98, -ry * .46), (rx * .98, -ry * .72), (-rx * 1.05, -ry * .60)]); s.paper(z, .6); s.wash(z, .1, wob=.3); s.pen([(-rx * 1.06, -ry * .30), (0, -ry * .42), (rx * .98, -ry * .46), (rx * 1.0, -ry * .7), (0, -ry * .7), (-rx * 1.05, -ry * .58)], 1.4, closed=True)
        z = oval(-rx * 2.35, -ry * .5, 6, 6, lop=.12); s.paper(z); s.wash(z, .3); s.pen(z, 1.3, closed=True)
        m = [(rx * .35, ry * .5), (rx * .75, ry * .38), (rx * 1.25, ry * .62), (rx * .8, ry * .66)]; s.fill(blob(m), 1.5, .3)
    if who == 'ruler':
        k = [(-rx * .95, ry * .35), (-rx * 1.12, -ry * .4), (-rx * .7, -ry * 1.12), (rx * .1, -ry * 1.2), (rx * .82, -ry * .75), (rx * .86, -ry * .45), (rx * .2, -ry * .72), (-rx * .3, -ry * .3), (-rx * .45, ry * .2)]
        z = blob(k); s.paper(z, .5); s.wash(z, 1.25, pool=.7); s.pen([[(-rx * .8 + i * 3.4, -ry * .1 - i * 2), (-rx * .75 + i * 5, -ry * .75 - i), (i * 4 - 1, -ry * 1.02 + i)] for i in range(4)], .9, 2)
        z = oval(-rx * .95, -ry * 1.12, 8.5, 8, lop=.1); s.paper(z, .5); s.wash(z, 1.35); s.pen(z, 1.4, closed=True); s.pen([(-rx * 1.7, -ry * 1.5), (-rx * .3, -ry * .8)], 1.5)
        for x in (rx * .44, rx * .44 + 10): g = oval(x, -ry * .15, 5.6, 5.4); s.pen(g, 1.3, closed=True)
        s.pen([[(rx * .44 - 5.6, -ry * .18), (-rx * .3, -ry * .06)]], 1.1)
    if c.get('young') and who in ('rosa', 'otto', 'pickle'):
        if back: return
        return young(s, who, rx, ry)
    if who == 'rosa' and back:
        g = np.random.default_rng(3); z = [(np.cos(t) * rx * (1.75 + .14 * np.sin(5 * t)) - rx * .22, np.sin(t) * ry * (1.85 + .12 * np.cos(6 * t)) - ry * 1.05) for t in np.linspace(0, 6.28, 26, endpoint=False)]
        s.paper(blob(z), 1); s.wash(blob(z), 1.15, pool=.8, wob=1.6)
        t = [(np.cos(a) * rx * 1.6 * r - rx * .22, np.sin(a) * ry * 1.7 * r - ry * 1.05) for a, r in zip(g.uniform(0, 6.28, 150), np.sqrt(g.uniform(0, 1.1, 150)))]; tufts(s, t, 15, 1.3, 2.3, 170, 4)
    if who == 'rosa' and not back:
        g = np.random.default_rng(5); t = [(x * rx, y * ry) for x, y in [(-.8, -.7), (-.4, -.95), (.05, -1.02), (.5, -.95), (.82, -.65), (-.95, -.3), (-.9, .1)]]
        for x, y in t: z = oval(x, y, 7, 7, lop=.15, seed=int(x + 90)); s.wash(z, 1.15, wob=.8)
        tufts(s, t, 13, 1.2, 2.2, 46, 6)
        z = blob([(-rx * 1.05, -ry * .5), (-rx * .4, -ry * 1.05), (rx * .5, -ry * 1.12), (rx * .92, -ry * .72), (rx * .85, -ry * .55), (rx * .4, -ry * .86), (-rx * .3, -ry * .8), (-rx * .9, -ry * .28)]); s.paper(z, .3); s.wash(z, .14, wob=.3); s.pen([(-rx * 1.05, -ry * .5), (-rx * .4, -ry * 1.05), (rx * .5, -ry * 1.12), (rx * .92, -ry * .72), (rx * .85, -ry * .55), (rx * .4, -ry * .86), (-rx * .3, -ry * .8), (-rx * .9, -ry * .28)], 1.3, closed=True)
        s.pen(oval(-rx * .5, ry * .55, 3.6, 4), 1.5, closed=True)
    if who == 'finn':
        if c.get('young'): b = [(-rx * .75, ry * .1), (-rx * .62, ry * .5), (-rx * .3, ry * .35), (-rx * .35, -ry * .2)]
        else: b = [(-rx * .75, ry * .2), (-rx * .9, ry * .9), (-rx * .3, ry * 1.75), (rx * .45, ry * 1.95), (rx * 1.05, ry * 1.35), (rx * 1.12, ry * .62), (rx * .62, ry * .40), (rx * .1, ry * .55), (-rx * .35, ry * .15)]
        z = blob(b); s.paper(z, .6); s.wash(z, .14, wob=1); g = np.random.default_rng(2)
        if c.get('young'): s.wash(z, .9, wob=.4); s.pen(b, 1.2, closed=True)
        else: s.pen([[(x, y), (x + g.normal(-1, 2), y + 6), (x + g.normal(0, 3), y + 12 + g.normal(0, 3))] for x, y in [(lerp(-rx * .7, rx * .95, u), lerp(ry * .55, ry * 1.35, v)) for u, v in g.uniform(0, 1, (44, 2))]], .95, 1.3)
        if not c.get('young'): s.pen(b[:7], 1.4); s.pen([(rx * .3, ry * .62), (rx * .62, ry * .70), (rx * .9, ry * .62)], 1.6)
        k = [(-rx * 1.05, -ry * .42), (-rx * 1.12, -ry * 1.05), (-rx * .3, -ry * 1.42), (rx * .7, -ry * 1.35), (rx * .98, -ry * .85), (rx * .92, -ry * .5)]; z = poly(np.vstack([curve(k), [(rx * .4, -ry * .5), (-rx * .4, -ry * .36)]])); s.paper(z, .6); s.wash(z, 1.1, pool=.6); s.pen(k, 1.5)
        z = blob([(rx * .3, -ry * .55), (rx * 1.5, -ry * .42), (rx * 1.55, -ry * .25), (rx * .5, -ry * .36)]); s.fill(z, 1.9); s.paper(oval(rx * .5, -ry * .95, 4.5, 5), 0); s.pen(oval(rx * .5, -ry * .95, 4, 4.6), 1, closed=True); s.pen([[(rx * .5, -ry * 1.12), (rx * .5, -ry * .78)], [(rx * .36, -ry * .86), (rx * .5, -ry * .78), (rx * .64, -ry * .86)]], .9)
    if who == 'dot':
        if back:
            for a, x, y in ((-2.5, -rx * .9, -ry * .35),):
                b = [(x, y), (x - 13, y - 11), (x - 25, y - 4), (x - 27, y + 9), (x - 17, y + 6), (x - 8, y + 5)]; s.paper(blob(b), .6); s.wash(blob(b), 1.3); s.pen(b, 1.4, closed=True)
        else:
            k = [(-rx * 1.03, ry * .25), (-rx * 1.12, -ry * .45), (-rx * .6, -ry * 1.12), (rx * .2, -ry * 1.18), (rx * .85, -ry * .72), (rx * .93, -ry * .32), (rx * .5, -ry * .52), (rx * .1, -ry * .44), (-rx * .35, -ry * .30), (-rx * .65, ry * .2)]
            z = blob(k); s.paper(z, .5); s.wash(z, 1.3, pool=.7); s.pen([[(-rx * .2 + i * 4, -ry * 1.05), (rx * (.05 + .2 * i), -ry * .75), (rx * (.1 + .24 * i), -ry * .48)] for i in range(4)], .9, 2.2)
            b = [(-rx * .5, -ry * 1.0), (-rx * .95, -ry * 1.75), (-rx * 1.7, -ry * 1.7), (-rx * 1.75, -ry * 1.05), (-rx * 1.1, -ry * .8)]; s.paper(blob(b), .6); s.wash(blob(b), 1.3); s.pen(b, 1.4, closed=True)
            z = oval(-rx * .72, -ry * .95, 4.6, 4); s.paper(z, .4); s.wash(z, .25, wob=.2); s.pen(z, 1.2, closed=True)
    if who == 'otto':
        s.wash(blob([(-rx * .95, -ry * .1), (-rx * 1.0, -ry * .7), (-rx * .3, -ry * 1.08), (rx * .4, -ry * 1.04), (rx * .85, -ry * .6), (rx * .2, -ry * .74), (-rx * .5, -ry * .3)]), 1.2)
        s.pen([[(-rx * .7, -ry * .4 - i * 2), (0, -ry * (.82 + i * .06)), (rx * .7, -ry * (.68 + .08 * i))] for i in range(3)], 1, 2.1)
        for g, x in ((1, rx * .8), (-1, rx * .45)):
            m = [(x, ry * .42), (x + g * 8, ry * .60), (x + g * 15, ry * .50), (x + g * 18, ry * .22), (x + g * 14.5, ry * .14)]; s.pen(m, 4.2, 2, taper=.85)
        s.pen([(rx * .45, ry * .82), (rx * .75, ry * .84)], 1.4)
    if who == 'crumb':
        k = [(-rx * .98, -ry * .5), (-rx * 1.0, -ry * .95), (rx * .75, -ry * 1.12), (rx * .88, -ry * .62)]; q = [(-rx * 1.0, -ry * .95), (-rx * 1.6, -ry * 1.6), (-rx * 1.1, -ry * 2.25), (-rx * .35, -ry * 2.1), (rx * .15, -ry * 2.5), (rx * .95, -ry * 2.2), (rx * 1.25, -ry * 1.6), (rx * .75, -ry * 1.1)]
        z = poly(np.vstack([curve(q), k[:1], k[3:]])); s.paper(z, .8); s.wash(z, .06, wob=.5); s.wash(blob([(-rx * 1.3, -ry * 1.6), (-rx * .9, -ry * 1.05), (-rx * .2, -ry * 1.1), (-rx * .7, -ry * 1.5), (-rx * .8, -ry * 2)]), .3, edge=0, wob=1.4); s.pen(q, 1.6); s.pen([k[0], k[1], k[2], k[3], (-rx * .1, -ry * .62)], 1.5, closed=True, smooth=False)
        s.pen([[(-rx * .5, -ry * 1.15), (-rx * .7, -ry * 1.6)], [(0, -ry * 1.2), (rx * .02, -ry * 1.75)], [(rx * .45, -ry * 1.2), (rx * .6, -ry * 1.6)]], 1.1)
        if not c.get('young'): m = [(rx * .25, ry * .46), (rx * .7, ry * .34), (rx * 1.15, ry * .5), (rx * .75, ry * .60)]; s.fill(blob(m), 2.2, .2)
    if who == 'pickle':
        k = [(-rx * .95, ry * .4), (-rx * 1.1, -ry * .4), (-rx * .6, -ry * 1.12), (rx * .3, -ry * 1.12), (rx * .85, -ry * .6), (rx * .5, -ry * .62), (0, -ry * .5), (-rx * .5, ry * .2)]
        z = blob(k); s.paper(z, .5); s.wash(z, .13); s.pen(k, 1.3, closed=True); z = oval(-rx * .35, -ry * 1.5, 9, 8, lop=.15); s.paper(z); s.wash(z, .14); s.pen(z, 1.3, closed=True)
        s.pen([[(-rx * .35 + np.cos(t) * r, -ry * 1.5 + np.sin(t) * r) for t, r in zip(np.linspace(0, 9, 18), np.linspace(1, 7, 18))], [(-rx * .8, -ry * .2), (-rx * .3, -ry * .8), (rx * .3, -ry * .95)], [(-rx * .7, 0), (0, -ry * .65)]], .95, 1.3)
        for x in (rx * .44, rx * .44 + 10): g = oval(x, -ry * .10, 6.2, 6.2); s.wash(g, .12, wob=.1); s.pen(g, 1.5, closed=True)
        s.pen([[(rx * .44 - 6, -ry * .15), (-rx * .4, 0)]], 1.1)
    if who == 'porter':
        s.wash(blob([(-rx * .98, ry * .25), (-rx * 1.05, -ry * .5), (rx * .7, -ry * .75), (-rx * .3, -ry * .2), (-rx * .5, ry * .2)]), 1.0, wob=.5)
        k = [(-rx * .95, -ry * .48), (-rx * .92, -ry * 1.18), (rx * .72, -ry * 1.36), (rx * .82, -ry * .66)]; z = poly(k); s.paper(z, .6); s.wash(z, .95, pool=.6); s.pen(k, 1.5, closed=True, smooth=False); z = poly([(-rx * .95, -ry * .48), (-rx * .95, -ry * .68), (rx * .8, -ry * .86), (rx * .82, -ry * .66)]); s.wash(z, 1.2, yellow=True, wob=.2)
        s.fill(blob([(rx * .5, -ry * .66), (rx * 1.5, -ry * .56), (rx * 1.4, -ry * .42), (rx * .5, -ry * .52)]), 2)
    if who == 'bell':
        for x, y, a in ((-rx * .72, -ry * .05, 0),):
            g = np.random.default_rng(8); s.pen([[(x + g.normal(0, 4), y + g.normal(0, 6)), (x - 8 + g.normal(0, 3), y - 3 + g.normal(0, 6)), (x - 14 + g.normal(0, 3), y + g.normal(0, 8))] for _ in range(26)], 1.1, 1.0)
        s.pen([[(rx * .1, -ry * 1.0), (0, -ry * 1.35), (-rx * .5, -ry * 1.4)], [(rx * .0, -ry * 1.0), (-rx * .25, -ry * 1.25), (-rx * .7, -ry * 1.2)]], 1)
        m = [(rx * .22, ry * .62), (rx * .68, ry * .36), (rx * 1.12, ry * .66), (rx * .72, ry * .60)]; s.wash(blob(m), .3, wob=.6); s.pen([[(rx * (.3 + .1 * i), ry * .46), (rx * (.22 + .115 * i), ry * .72)] for i in range(8)], 1)

def young(s, who, rx, ry):
    """Hair of eleven years ago: Rosa's crop of curls, Otto's mop, Mrs. Pickle's dark waves."""
    if who == 'rosa':
        t = [(x * rx, y * ry) for x, y in [(-.9, -.1), (-1.0, -.45), (-.85, -.8), (-.5, -1.1), (0, -1.2), (.5, -1.1), (.85, -.75), (-.6, -.6), (-.1, -.85), (.4, -.85)]]
        for x, y in t: z = oval(x, y, 7, 7, lop=.15, seed=int(x + 90)); s.paper(z, .4); s.wash(z, 1.15, wob=.8)
        tufts(s, t, 13, 1.2, 2.2, 70, 6); s.pen(oval(-rx * .5, ry * .55, 3.6, 4), 1.5, closed=True)
    elif who == 'otto':
        k = [(-rx * .98, ry * .1), (-rx * 1.15, -ry * .5), (-rx * .8, -ry * 1.2), (-rx * .2, -ry * 1.45), (rx * .45, -ry * 1.35), (rx * 1.0, -ry * .85), (rx * .75, -ry * .5), (rx * .5, -ry * .72), (rx * .2, -ry * .45), (-rx * .1, -ry * .7), (-rx * .4, -ry * .3), (-rx * .7, 0)]
        z = blob(k); s.paper(z, .5); s.wash(z, 1.15, pool=.7); s.pen(k, 1.3, closed=True); s.pen([[(-rx * .9 + i * 5, -ry * (1.15 + .08 * i)), (-rx * 1.05 + i * 6, -ry * (1.5 + .05 * i))] for i in range(4)], 1.4)
    else:
        k = [(-rx * .8, ry * .75), (-rx * 1.3, ry * .3), (-rx * 1.2, -ry * .55), (-rx * .6, -ry * 1.2), (rx * .3, -ry * 1.2), (rx * .92, -ry * .6), (rx * .5, -ry * .66), (0, -ry * .5), (-rx * .4, ry * .1), (-rx * .35, ry * .6)]
        z = blob(k); s.paper(z, .5); s.wash(z, .95, pool=.7); s.pen(k, 1.3, closed=True); s.pen([[(-rx * (.9 - .22 * i), ry * .4), (-rx * (1.0 - .25 * i), -ry * .3), (-rx * (.5 - .3 * i), -ry * 1.0)] for i in range(3)], .9, 2)

def cloth_marks(s, who, body, c, front):
    """Patterns, buttons and belts. front and back edges are lists of points from shoulder to hem."""
    f, b = [curve(x, n=8) for x in front]
    at = lambda t, u: (lerp(np.interp(t, np.linspace(0, 1, len(b)), b[:, 0]), np.interp(t, np.linspace(0, 1, len(f)), f[:, 0]), u), lerp(np.interp(t, np.linspace(0, 1, len(b)), b[:, 1]), np.interp(t, np.linspace(0, 1, len(f)), f[:, 1]), u))
    if who == 'stork':
        for u in np.linspace(.1, .92, 5): s.wash(s.stroke_path([at(t, u) for t in np.linspace(.02, .985, 7)], 3.4, taper=0, wob=.2), .62, wob=.3)
        s.pen([[at(.0, .72), at(.25, .70)]], 1.1)
    if who == 'ruler':
        s.pen([[at(t, .62) for t in np.linspace(0, 1, 6)], [at(0, .30), at(.12, .62)], [at(0, .95), at(.12, .62)]], 1.4, 2.3)
        z = poly([at(.40, 0), at(.38, 1), at(.45, 1), at(.47, 0)]); s.wash(z, .8); s.pen([[at(.40, 0), at(.38, 1)], [at(.47, 0), at(.45, 1)]], 1.3, 2.3); q = at(.43, .7); s.pen([[q, (q[0] + 3, q[1] + 16), (q[0] - 1, q[1] + 26)], [q, (q[0] + 8, q[1] + 14), (q[0] + 7, q[1] + 22)]], 2.2, 2.3)
    if who == 'rosa':
        g = np.random.default_rng(12)
        for t, u in [(t, u + (.13 if i % 2 else 0)) for i, t in enumerate(np.linspace(.16, .92, 6)) for u in (.12, .42, .72)]:
            x, y = at(t, u); r = 4.6
            for a in np.linspace(0, 6.28, 6)[:-1] + g.uniform(0, 1): s.wash(oval(x + np.cos(a) * r * .75, y + np.sin(a) * r * .75, 2.5, 2.3), .75, wob=.1, edge=.3)
            s.paper(oval(x, y, 1.6, 1.6), 0)
        s.pen([[at(.36, 0), at(.37, .5), at(.35, 1)]], 1.6); s.pen([[at(0, .4), at(.09, .75), at(.02, 1)]], 1.2)
    if who == 'finn':
        for t in np.linspace(.07, .93, 8): s.wash(s.stroke_path([at(t, u) + np.array([0, 3 * np.sin(u * 3.14)]) for u in np.linspace(0, 1, 6)], 4.6, taper=0, wob=.2), .95, wob=.3)
    if who == 'dot':
        for i, t in enumerate(np.linspace(.12, .92, 4)):
            for u in (.1, .45, .8): x, y = at(t, u + (.16 if i % 2 else 0)); s.wash(oval(x, y, 2.9, 2.9), .85, wob=.1)
        s.pen([[at(.62, 0), at(.64, .5), at(.62, 1)]], 1)
    if who == 'otto':
        for u in np.linspace(.12, .9, 5): s.wash(s.stroke_path([at(t, u) for t in np.linspace(.02, 1, 6)], 3.2, taper=0), .5, wob=.2)
        z = poly([at(.72, 0), at(.72, 1), at(.80, 1), at(.80, 0)]); s.paper(z, 0); s.wash(z, .2); s.pen([[at(.72, 0), at(.72, 1)], [at(.80, 0), at(.80, 1)]], 1.2)
    if who == 'crumb':
        a = [at(.18, .45), at(.2, .98), at(.55, 1.04), at(.97, .97), at(.98, .30), at(.55, .28)]; s.pen(a, 1.4, closed=True); s.pen([[at(.18, .45), at(0, .4)], [at(.55, .28), at(.5, 0)], [at(.6, .52), at(.62, .82)]], 1.3); s.wash(poly([at(.6, .5), at(.6, .85), at(.78, .85), at(.78, .5)]), .12, wob=.4)
        for t in (.1, .25, .4): s.fill(poly(oval(*at(t, .2), 1.7, 1.7)), 1.8)
    if who == 'pickle' and c.get('young'): s.pen([[at(.0, .3), at(.1, .6), at(0, .95)], [at(.42, 0), at(.43, 1)]], 1.4, 2); who = ''
    if who == 'pickle':
        k = [at(-.06, .05), at(.30, -.08), at(.58, .1), at(.46, .5), at(.62, .85), at(.32, 1.02), at(-.02, .9)]; z = blob(k); s.paper(z, .6); s.wash(z, .12, wob=.6); s.pen(k, 1.4, closed=True)
        s.pen([[at(t, .02), at(t + .12, .45), at(t + .02, .95)] for t in (.08, .22, .36)], .9, 1.2); s.pen([[(x, y), (x - 1, y + 6)] for x, y in [at(.56 + .05 * np.cos(i), .1 + .11 * i) for i in range(8)]], .9)
    if who == 'porter':
        for t in (.14, .34, .54, .74):
            for u in (.45, .82): z = oval(*at(t, u), 2.6, 2.6); s.paper(z, 0); s.wash(z, 1.2, yellow=True, wob=.1); s.pen(z, .9, closed=True)
        s.pen([[at(0, .3), at(.1, .64), at(0, .98)], [at(.98, .1), at(.96, .9)]], 1.4, 2.4)
    if who == 'bell':
        s.pen([[at(0, .35), at(.25, .66), at(1, .6)], [at(0, 1), at(.25, .66)]], 1.4); z = poly([at(.46, 0), at(.45, 1), at(.52, 1), at(.53, 0)]); s.wash(z, .5); s.pen([[at(.46, 0), at(.45, 1)], [at(.53, 0), at(.52, 1)]], 1.2); q = at(.49, .68); s.pen([[q, (q[0] + 2, q[1] + 14), (q[0] - 2, q[1] + 24)], [q, (q[0] + 7, q[1] + 12), (q[0] + 6, q[1] + 20)]], 2.2)
        for u in (.2, .42, .85): s.pen([[at(t, u) for t in np.linspace(.08, .95, 5)]], .8, .5)

def person(s, who, p, x=0, y=0, k=1, flip=False, carry=None):
    """A name with a 2 is the same person eleven years ago."""
    if who[-1] == '2':
        now = WHO[who[:-1]]; WHO[who[:-1]] = WHO[who]
        try: return draw(s, who[:-1], p, x, y, k, flip, carry)
        finally: WHO[who[:-1]] = now
    return draw(s, who, p, x, y, k, flip, carry)
def draw(s, who, p, x, y, k, flip, carry):
    c = WHO[who]; yo = c.get('young'); s.push(x, y, 0, -k if flip else k, k); h = c['h'] * (1 - .16 * p.crouch); ph = p.phase
    hemy, st = c['hemy'], c['h'] * .19 if who not in ('ruler', 'pickle') else c['h'] * .13
    if ph is None: fa, fb = p.feet or ((-c['hem'] * .30, 0), (c['hem'] * .30, 0)); ua = ub = 0; bob = 0; sw = p.sway
    else:
        def f(t):
            t %= 1
            if t < .55: u = t / .55; return (lerp(st, -st, u), 0), (.0 if u > .12 else -.35 * (1 - u / .12)) + (.55 * max(0, (u - .75) / .25))
            u = (t - .55) / .45; return (lerp(-st, st, u * u * (3 - 2 * u)), -np.sin(u * 3.14) * c['h'] * .07), lerp(.6, -.35, u)
        (fa, ua), (fb, ub) = f(ph + .5), f(ph); bob = -abs(np.sin((ph) * 2 * np.pi)) * 2.4; sw = np.sin(ph * 2 * np.pi) * 2.2
    h -= bob; L = p.lean
    hipy = -max(hemy + 6, h * .40); hx = L * abs(hipy) * .3
    legw = 8 if yo else {'otto': 11, 'finn': 13, 'crumb': 12, 'dot': 10, 'rosa': 9.5, 'pickle': 8}.get(who, 8)
    leg(s, (hx - 3, hipy), fa, legw, c['leg'], c['shoe'], who, ua, True, ph is None and not p.crouch)
    top = np.array([L * h, -h]); sw_ = c['sh']
    # The far arm.
    A2 = p.arm2 if p.arm2 is not None else ((-sw * 5 if ph is not None else 4) + 4, c['h'] * .40); slv = c['cloth'] if who != 'otto' or yo else c['skin']; aw = 10 if yo else {'otto': 17, 'crumb': 15, 'finn': 13.5, 'dot': 9, 'pickle': 10, 'rosa': 11}.get(who, 10.5)
    pat = None
    if who == 'finn':
        def pat(s, p_, q, w):
            for t in (.2, .5, .8, 1.2, 1.5, 1.8): i = int(min(t, 1.99)); a = q[i] + (q[i + 1] - q[i]) * (t - i); d = q[i + 1] - q[i]; d = d / (np.hypot(*d) + 1e-6); n = np.array([-d[1], d[0]]) * w * .5; s.wash(s.stroke_path([a - n, a + n], 3.6, taper=0), .95, wob=.2)
    if who == 'stork':
        def pat(s, p_, q, w):
            for o in (-.2, .22): s.wash(s.stroke_path([v + np.array([w * o, 0]) for v in q], 2.4, taper=0), .6, wob=.2)
    cuff = .85 if yo and who == 'otto' else {'otto': 0.9, 'crumb': .5, 'rosa': .55, 'finn': .9, 'stork': .95, 'dot': 1.0}.get(who, .85); sh = top + np.array([0, 9 if who not in ('dot', 'pickle') else 5])
    arm(s, sh + np.array([sw_ * .35, 1]), A2, aw, slv, c['skin'], who, cuff, pattern=pat, far=True, grip=p.hold is not None)
    leg(s, (hx + 3, hipy), fb, legw, c['leg'], c['shoe'], who, ub, False, ph is None and not p.crouch)
    # The head goes behind the collar.
    hd = top + np.array([c['head'][0] * (.30 if who != 'pickle' or yo else .9) + L * 10, -c['head'][1] * (.92 if who not in ('stork', 'otto') or yo else 1.05)])
    if who == 'pickle' and not yo: hd += np.array([2, 3])
    nk = s.stroke_path([top + np.array([0, 4]), hd], c['head'][0] * (.75 if who != 'otto' or yo else 1.3), taper=0); s.paper(nk, .5); s.wash(nk, c['skin'] + .1, wob=.2)
    s.push(hd[0], hd[1], p.look); hair(s, who, c, p, True); s.pop()
    # The nightclothes hang from the shoulders.
    hy = -hemy; m = -lerp(h, hemy, .55); mx = L * h * .5
    F = [top + np.array([sw_ * .62, 1]), (top[0] * .75 + sw_ * .95, -lerp(h, hemy, .22)), (mx + c['bel'] * 1.05, m), (hx + c['hem'] * .95 + sw * .6, hy)]
    B = [top + np.array([-sw_ * .62, 1]), (top[0] * .75 - sw_ * 1.0, -lerp(h, hemy, .2)), (mx - c['bel'] * .88, m), (hx - c['hem'] * 1.0 + sw, hy)]
    if who == 'pickle' and not yo: B[0] = top + np.array([-sw_ * .5, 2]); B[1] = (top[0] - sw_ * 1.5, -h * .80)
    if who == 'otto' and not yo: F[1] = (top[0] * .8 + sw_ * .98, -lerp(h, hemy, .25)); B[1] = (top[0] * .8 - sw_ * .92, -lerp(h, hemy, .22))
    hem = [(lerp(F[3][0], B[3][0], u), hy + 3.5 * np.sin(u * np.pi) + 1.1 * np.sin(u * 14 + sw)) for u in np.linspace(0, 1, 9)]
    neck = [B[0], top + np.array([0, -3]), F[0]]
    body = poly(np.vstack([curve(neck), curve(F), hem, curve(B)[::-1]])); s.paper(body, 1); s.wash(body, c['cloth'], pool=.7, wob=.7, edge=.55)
    cloth_marks(s, who, body, c, (F, B))
    # Shade down the back and folds from the hips.
    Bc = curve(B); s.wash(poly(np.vstack([Bc, (Bc + np.array([c['bel'] * .55, 0]))[::-1]])), .20 + c['cloth'] * .2, edge=0, wob=1.8)
    s.pen([F, B, hem, neck], 1.7, taper=.15)
    if who not in ('otto', 'finn', 'ruler'): s.pen([[(lerp(B[3][0], F[3][0], u), hy + 1), (lerp(B[2][0], F[2][0], u * .8 + .1) + sw * .3, lerp(hy, m, .55))] for u in (.22, .5, .78)], .95, 1.0, taper=.9)
    s.push(hd[0], hd[1], p.look)
    face(s, who, p, c); hair(s, who, c, p, False); s.pop()
    A1 = p.arm if p.arm is not None else ((sw * 5 if ph is not None else -3) + 3, c['h'] * .41)
    if carry: carry(s, top)
    to, ang = arm(s, sh + np.array([-sw_ * .22, 1]), A1, aw, slv, c['skin'], who, cuff, pattern=pat, grip=p.hold is not None)
    s.pop(); return to
