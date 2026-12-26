"""The people of the house as their own warmth. Side view, turned a little to us, facing right; feet stand on y = 0, up is negative.
Everybody is warm in another place: that, and the shape, is how one knows them."""
import numpy as np
from heat import *

def V(*a): return np.array(a, float)
def knee(hip, foot, l1, l2, bend=1):
    """Where the joint between two bones lies."""
    h, f = np.array(hip, float), np.array(foot, float); d = f - h; L = min(np.hypot(*d), (l1 + l2) * .999); u = d / (np.hypot(*d) + 1e-6)
    a = (l1 * l1 - l2 * l2 + L * L) / (2 * L); s = np.sqrt(max(l1 * l1 - a * a, 0)); return h + u * a + np.array([u[1], -u[0]]) * s * bend

class Pose:
    """phase: 0..1 of a walk or None; arm, arm2: where the hands go from the shoulder, in parts of the arm; look: head tilt; eye: open, shut, wide, down, sly;
    mouth: flat, smile, o, grin; feet: where they stand; crouch: how far down, 0..1; hop: how far off the floor."""
    def __init__(s, phase=None, arm=None, arm2=None, lean=0, look=0, eye='open', mouth='flat', crouch=0, hold=None, feet=None, hop=0, sway=0, fling=0):
        s.__dict__.update(locals()); del s.__dict__['s']

# h: height of the shoulders. head: half width, half height. heat: middle of the body, rim of it, face, hands, legs. step: half a stride. lift: how high the feet go.
WHO = {
    'stork':  dict(h=170, sh=15, bel=17, hem=23, hemy=70, head=(17, 23), heat=(.66, .36, .86, .42, .60), limb=10, shoe=20, step=36, lift=26, stoop=.10),
    'ruler':  dict(h=138, sh=14, bel=13, hem=31, hemy=13, head=(16, 20), heat=(.52, .30, .97, .74, .5), limb=9, shoe=13, step=17, lift=8, stoop=0),
    'rosa':   dict(h=116, sh=17, bel=22, hem=38, hemy=30, head=(18, 20), heat=(.92, .46, .84, .80, .72), limb=11, shoe=14, step=26, lift=16, stoop=0),
    'finn':   dict(h=122, sh=25, bel=32, hem=27, hemy=52, head=(19, 19), heat=(.62, .36, .92, .80, .54), limb=16, shoe=20, step=28, lift=14, stoop=0),
    'dot':    dict(h=60, sh=12, bel=15, hem=21, hemy=24, head=(20, 20), heat=(.98, .60, .98, .95, .92), limb=9, shoe=12, step=17, lift=15, stoop=0),
    'otto':   dict(h=140, sh=40, bel=24, hem=19, hemy=60, head=(15, 18), heat=(.74, .46, .80, .86, .66), limb=19, shoe=17, step=29, lift=13, stoop=.03),
    'crumb':  dict(h=108, sh=24, bel=43, hem=35, hemy=36, head=(20, 19), heat=(1.0, .50, .90, 1.0, .66), limb=16, shoe=17, step=22, lift=12, stoop=0),
    'pickle': dict(h=70, sh=14, bel=21, hem=28, hemy=11, head=(17, 18), heat=(.50, .28, .80, .94, .5), limb=10, shoe=11, step=11, lift=7, stoop=.34),
    'porter': dict(h=122, sh=18, bel=18, hem=20, hemy=54, head=(18, 20), heat=(.50, .30, .92, .84, .42), limb=12, shoe=15, step=26, lift=12, stoop=0),
    'bell':   dict(h=124, sh=18, bel=25, hem=31, hemy=40, head=(19, 22), heat=(.60, .34, .70, 1.0, .74), limb=11, shoe=14, step=22, lift=9, stoop=.04),
}
for n, d in dict(rosa=dict(sh=14, bel=15, hem=30, h=114), finn=dict(sh=20, bel=19, hem=20, limb=13), otto=dict(h=98, sh=15, bel=13, hem=15, hemy=42, head=(17, 19), limb=10, shoe=12, step=24, lift=20), crumb=dict(h=120, sh=18, bel=20, hem=22, limb=12),
                 pickle=dict(h=118, sh=14, bel=14, hem=27, hemy=16, head=(16, 19), heat=(.84, .46, .92, .9, .6), shoe=12, step=20, lift=10, stoop=0)).items(): WHO[n + '2'] = {**WHO[n], **d, 'young': True}

def hand(s, at, to, r, heat, grip=False, far=False, spread=1.0, bell=False):
    """A palm and fingers that melt together. to: the way the arm comes in."""
    to = to / (np.hypot(*to) + 1e-6); n = V(-to[1], to[0]); e = heat - .22 - (.08 if far else 0); c = heat - (.10 if far else 0); P = [([at - to * r * .5, at + to * r * .35], [r * 1.55, r * 1.75], c, e)]
    for i, a in enumerate((-.62, -.2, .2, .58)):
        d = to * np.cos(a * spread) + n * np.sin(a * spread); b = at + to * r * .45 + n * (i - 1.5) * r * .40; L = r * (1.05 if not grip else .45) * (1.35 if bell else 1) * (1 - .12 * abs(i - 1.3))
        P.append(([b, b + d * L], [r * .66, r * .50], c + (.06 if bell else 0), e + (.1 if bell else 0)))
    d = to * .45 - n * .9; P.append(([at - to * r * .1 - n * r * .5, at + d * r * 1.25], [r * .72, r * .55], c, e)); s.flesh(P)

def arm(s, sh, h, c, who, far=False, grip=False, bend=-1, L=None):
    w = c['limb']; core, rim, _, hd, _ = c['heat']; L = L or c['h'] * (.235 if c['h'] > 90 else .30); d = np.array(h, float); l = np.hypot(*d) + 1e-6; to = np.array(sh) + d * min(1, L * 1.97 / l); e = knee(sh, to, L, L, bend)
    k = -.10 if far else 0; cloth = core * .55 + rim * .45 + k; r = max(4.2, w * .40)
    if who == 'otto' and not c.get('young'): s.flesh([([sh, lerp(np.array(sh), e, .5), e], [w * 1.35, w * 1.5, w * .92], .95 + k, .50 + k), ([e, lerp(e, to, .35), to], [w * .95, w * 1.05, w * .55], .84 + k, .46 + k)])
    else: s.flesh([([sh, e], [w * 1.25, w], cloth + .06, rim + k), ([e, lerp(e, to, .82)], [w, w * .86], cloth, rim + k)])
    v = to - e; hand(s, to, v, r * (1.25 if who in ('crumb', 'finn') else 1), hd, grip, far, .5 if grip else 1, who == 'bell'); return to

def leg(s, hip, foot, c, who, up, far, still):
    w = c['limb']; t = c['heat'][4] - (.10 if far else 0); l = max(4, np.hypot(hip[0] - foot[0], hip[1] - foot[1] + 4) * .504 if still else (abs(hip[1]) + 2) * .52); a = V(foot[0], foot[1] - 5); k = knee(hip, a, l, l, 1); cold = -.20
    s.flesh([([hip, k], [w * 1.2, w * .92], t + .04, t - .24), ([k, a], [w * .92, w * .66], t - .06, t - .28)])
    s.push(foot[0], foot[1], up); q = c['shoe']; sh = .30 - (.06 if far else 0)
    if who == 'bell':
        P = [([(-q * .35, -4), (q * .55, -3)], [8, 6], .86, .56)] + [([(q * .55, -3), (q * (.85 + .06 * (i % 2)), -2.6 - i * .5)], [3.4, 2.8], .9, .62) for i in range(3)]; s.flesh(P)
    elif who in ('ruler', 'rosa') or who == 'pickle' and c.get('young'): s.flesh([([(-q * .42, -5), (q * .2, -5), (q * .85, -2.6)], [9, 8, 4.4], sh + .16, sh - .04), ([(-q * .5, -5), (-q * .52, -1)], [4, 3], sh, sh - .1)])
    else: big = 1.25 if who in ('otto', 'finn', 'crumb') else 1; s.flesh([([(-q * .32, -4.6 * big), (q * .72, -4 * big)], [9 * big, 8 * big], sh + .14, sh - .06)])
    s.pop()

def face(s, who, p, c, t):
    rx, ry = c['head']; f = c['heat'][2]; yo = c.get('young'); at = lambda x, y: V(x * rx, y * ry)
    # Skull, jaw, cheek and nose flow into one warm shape; the nose is the coldest part of anybody.
    nose = dict(stork=(1.62, .30, .62, .26), ruler=(1.22, .04, .40, .20), rosa=(1.18, .10, .44, .30), finn=(1.30, .10, .62, .46), dot=(1.10, .06, .34, .24), otto=(1.18, .16, .50, .36), crumb=(1.26, .14, .62, .50), pickle=(1.36, .26, .52, .30), porter=(1.24, .10, .50, .32), bell=(1.42, .24, .66, .36))[who]
    jaw = dict(stork=(.24, .78, 1.0), ruler=(.30, .66, .8), otto=(.34, .62, 1.45), dot=(.14, .48, 1.35), crumb=(.18, .56, 1.6), finn=(.25, .5, 1.4), bell=(.22, .66, 1.2)).get(who, (.26, .60, 1.1))
    P = [([at(-.12, -.28), at(.12, -.02)], [rx * 1.86, rx * 1.78], f, f - .30), ([at(jaw[0], jaw[1] - .1), at(jaw[0] + .08, jaw[1])], [rx * jaw[2] * 1.05, rx * jaw[2]], f - .02, f - .28),
         ([at(.62, -.22), at(nose[0], nose[1])], [rx * nose[3], rx * nose[2]], f - .16, f - .40)]
    if who in ('finn', 'crumb', 'dot', 'bell'): P.append(([at(.42, .34)], [rx * .95], f + .04, f - .2))
    s.flesh(P, melt=20); s.cool(poly(oval(*at(nose[0] + .02, nose[1] + .02), rx * nose[2] * .36, rx * nose[2] * .34)), .22, 1.6)
    # Eyes: the hottest spots, with a cold pupil that says where they look.
    e = p.eye; ex, ey = rx * .50, -ry * .20; er = 5.3 if who not in ('dot', 'rosa') else 6.2; two = ((ex + er * 1.62, ey - .3, er * .84), (ex, ey, er))
    for i, (x, y, r) in enumerate(two):
        if e == 'shut': s.body(stroke([(x - r * .8, y), (x, y + r * .42), (x + r * .8, y - .2)], 2.5), .14); continue
        k = {'wide': 1.28, 'down': .86, 'sly': .9}.get(e, 1); s.body(oval(x, y, r * k * .98, r * k * 1.12), 1.0, .97, 2); dx, dy = {'down': (.25, .38), 'sly': (-.42, .1), 'wide': (.12, 0)}.get(e, (.34, .04)); s.body(oval(x + dx * r, y + dy * r, r * (.44 if e != 'wide' else .34), r * (.56 if e != 'wide' else .42)), .02)
        if e in ('sly', 'down'): s.cool(poly(np.vstack([oval(x, y, r * 1.1, r * 1.2)[15:], [(x + r * 1.1, y - r * .15), (x - r * 1.1, y - r * (.05 if e == 'sly' else .25))]])), .36)
    br = {'wide': -4.2, 'shut': 1.5, 'down': -.5, 'sly': 1.8}.get(e, 0); bw = {'otto': 4.6, 'finn': 4.6, 'crumb': 4.2, 'bell': 4.4, 'stork': 3.2, 'pickle': 2.6}.get(who, 2.6); ti = 1.8 if e == 'sly' else -.8
    s.body(stroke([(ex - 5.5, ey - 9.4 + br - ti), (ex + 1, ey - 11 + br), (ex + 6, ey - 9.8 + br + ti)], bw, bw * .8), .16 if who not in ('bell', 'pickle') or yo else .42)
    s.body(stroke([(ex + 9, ey - 10 + br + ti), (ex + 14, ey - 9.6 + br - ti)], bw * .85, bw * .6), .16 if who not in ('bell', 'pickle') or yo else .42)
    mx, my = jaw[0] * rx + rx * .34, ry * (jaw[1] + .02)
    if who == 'finn' and not yo: return
    m = p.mouth
    if m == 'o': s.body(oval(mx + 1, my, 4.2, 5.2), 1.0, .30, 3)
    elif m == 'grin': z = [(mx - 8, my - 4), (mx + 1, my - 2.6), (mx + 8, my - 5), (mx + 5, my + 3), (mx - 2, my + 4)]; s.body(blob(z), .06); s.body(poly([(mx - 6, my - 3), (mx + 1, my - 2), (mx + 6.5, my - 4), (mx + 5, my - .6), (mx - 4, my + .4)]), 1.0)
    else: s.body(stroke({'flat': [(mx - 5, my), (mx + 1, my + .8), (mx + 5, my - .6)], 'smile': [(mx - 7, my - 2.6), (mx - 1, my + 1.8), (mx + 6, my - 2.6)], 'sad': [(mx - 5, my + 2), (mx, my - .4), (mx + 5, my + 2.6)]}[m], 2.7, 2.1), .12)

def specs(s, rx, ry, r):
    """Glass lets no warmth through: black panes."""
    for x in (rx * .50 + r * 1.75, rx * .46): s.body(oval(x, -ry * .19, r, r * .96), .03, .16, 2.4); s.body(stroke([(x - r * .5, -ry * .19 - r * .3), (x - r * .1, -ry * .19 - r * .55)], 2), .42)
    s.body(stroke([(rx * .46 - r, -ry * .22), (-rx * .5, -ry * .08)], 2.2), .10)

def hair(s, who, c, p, back, t=0):
    rx, ry = c['head']; yo = c.get('young'); at = lambda *q: [(x * rx, y * ry) for x, y in q]; fl = p.fling
    puff = lambda q, r, hot, rim: s.flesh([([(x * rx, y * ry)], [r * k], hot, rim) for x, y, k in q])
    if back:
        if who == 'rosa' and not yo:
            g = np.random.default_rng(3); puff([(np.cos(a) * 1.2 - .36, np.sin(a) * 1.05 - .72 - fl * .15, 1) for a in np.linspace(2.0, 6.6, 9)] + [(-.35, -.75, 2.3)], rx * 1.02, .34, .13)
        if who == 'dot':
            y = -.55 - fl * .5; s.flesh([(at((-.72, -.62), (-1.35, y - .35), (-1.85, y + .2 - fl * .5)), [9, 13, 5], .36, .14)])
        if who == 'rosa' and yo: puff([(np.cos(a) * .95 - .2, np.sin(a) * .85 - .45, 1) for a in np.linspace(2.0, 6.4, 9)], rx * .78, .32, .14)
        if who == 'pickle' and yo: s.flesh([(at((-.4, -.6), (-1.05, .1), (-.95, 1.0)), [24, 21, 13], .34, .14)])
        return
    if who == 'stork':
        # Hardly any hair, a cold postman's cap and big ears.
        s.flesh([(at((-.62, .02)), [rx * .62], .62, .34)]); s.body(poly(curve(at((-1.02, -.52), (-1.10, -1.02), (-.2, -1.34), (.92, -1.12), (.98, -.62), (.0, -.58)), True)), .30, .16, 6); s.body(stroke(at((.45, -.66), (1.55, -.52)), 5, 3.4), .10); s.body(stroke(at((-1.0, -.62), (0, -.68), (.98, -.70)), 4.4), .50)
        s.body(oval(rx * .30, -ry * 1.0, 4, 4.4), .74, .5, 3)
    elif who == 'ruler':
        s.body(blob(at((-1.02, .62), (-1.30, -.2), (-1.0, -.95), (-.2, -1.26), (.62, -1.05), (.88, -.62), (.2, -.66), (-.32, -.40), (-.42, .30))), .27, .11, 8); s.flesh([(at((-.88, -1.28), (-1.0, -1.36)), [17, 15], .30, .12)]); s.body(stroke(at((-1.75, -1.62), (-.25, -1.02)), 2.6), .60); specs(s, rx, ry, 6.6)
    elif who == 'rosa':
        if yo: puff([(-.75, -.55, 1), (-.35, -.98, 1), (.15, -1.08, 1), (.6, -.88, .8)], rx * .72, .32, .15); return
        puff([(-.88, -.1, .7), (-.85, -.65, 1), (-.5, -1.0, 1), (0, -1.12, 1), (.5, -1.0, .85)], rx * .86, .34, .16)
        for x, y in ((-1.1, -1.25), (-.35, -1.75), (-1.35, -.45)): s.flesh([([(x * rx + np.cos(a) * 3.4, y * ry + np.sin(a) * 3.4)], [6], .74, .52) for a in np.linspace(0, 6.28, 6)[:-1]] + [([(x * rx, y * ry)], [5], .95, .75)])
    elif who == 'finn':
        if yo: s.body(blob(at((-.9, .1), (-1.0, -.6), (-.3, -.5), (-.35, .2))), .26, .14, 5)
        else: s.flesh([(at((-.62, .30), (-.35, 1.0)), [15, 22], .34, .16), (at((.05, .95), (.25, 1.55)), [31, 17], .38, .15), (at((.75, .62), (.8, 1.05)), [19, 15], .36, .16)], melt=12); (s.body(oval(rx * .62, ry * .72, 5, 5), 1.0, .4, 3) if p.mouth in ('o', 'grin') else s.body(stroke(at((.34, .66), (.62, .76), (.92, .64)), 2.6), .72))
        s.body(poly(curve(at((-1.06, -.48), (-1.22, -1.0), (-.5, -1.38), (.6, -1.36), (1.16, -.98), (.98, -.52), (0, -.60)), True)), .24, .12, 6); s.body(stroke(at((.3, -.60), (1.42, -.46)), 5.4, 4), .08); s.body(oval(rx * .50, -ry * .98, 5, 5), .82, .5, 3)
    elif who == 'dot':
        s.body(blob(at((-1.02, .22), (-1.12, -.5), (-.5, -1.14), (.3, -1.14), (.92, -.62), (.4, -.62), (-.2, -.50), (-.55, .08))), .33, .16, 7); y = -.95 - fl * .5; s.flesh([(at((-.30, -1.0), (-.75, y - .75), (-1.42, y - .45)), [9, 13, 5], .38, .16)]); s.body(oval(-rx * .34, -ry * 1.04, 4.6, 4.2), .98, .8, 3)
    elif who == 'otto':
        if yo: s.body(blob(at((-1.0, .1), (-1.2, -.6), (-.7, -1.35), (.2, -1.5), (1.05, -.95), (.7, -.55), (.3, -.75), (0, -.45), (-.4, -.6), (-.6, 0))), .30, .14, 7); return
        s.body(blob(at((-1.0, -.05), (-1.02, -.75), (-.3, -1.12), (.5, -1.04), (.86, -.64), (.1, -.72), (-.5, -.35))), .26, .14, 5); s.flesh([(at((-.66, .08)), [rx * .5], .66, .4)]); s.body(stroke(at((-1.0, -.52), (.86, -.70)), 4.4), .98)
        s.body(stroke(at((.42, .40), (.80, .30), (1.18, .46)), 5, 3), .14)
    elif who == 'crumb':
        s.flesh([(at((-.58, .06)), [rx * .56], .74, .44)]); s.body(blob(at((-1.0, .15), (-.92, -.5), (-.5, -.4), (-.6, .3))), .28, .16, 4)
        if not yo: s.flesh([(at((-.75, -.98), (.45, -1.08)), [20, 19], .42, .22), (at((-1.02, -1.30)), [17], .38, .2), (at((-.15, -1.52)), [22], .40, .2), (at((.72, -1.38)), [17], .38, .2)])
        else: s.body(blob(at((-1.0, -.1), (-1.0, -.8), (-.2, -1.2), (.7, -1.0), (.8, -.6), (-.2, -.62))), .28, .15, 6)
        if not yo: s.body(stroke(at((-.96, -.62), (0, -.74), (.92, -.76)), 5.6), .56)
    elif who == 'pickle':
        if yo: s.body(blob(at((-.9, .3), (-1.2, -.4), (-.7, -1.15), (.3, -1.2), (.95, -.62), (.3, -.62), (-.3, -.3), (-.45, .4))), .34, .16, 7); return
        s.flesh([(at((-.65, -.62), (-.1, -.98), (.5, -.86)), [17, 17, 12], .46, .26), (at((-.62, -1.32)), [21], .46, .24)]); s.body(stroke(at((-1.3, -1.75), (.1, -.95)), 2.6), .84); s.body(stroke(at((-1.35, -1.0), (.1, -1.62)), 2.6), .84); specs(s, rx, ry, 6.8)
    elif who == 'porter':
        s.body(blob(at((-1.0, .2), (-1.05, -.5), (-.4, -.55), (-.5, .2))), .24, .14, 4); s.body(poly(at((-1.02, -.50), (-1.0, -1.36), (.74, -1.52), (.92, -.68))), .32, .16, 6); s.body(stroke(at((-1.0, -.58), (0, -.70), (.90, -.76)), 5), .92); s.body(stroke(at((.4, -.70), (1.5, -.58)), 5, 3.6), .08)
    elif who == 'bell':
        s.flesh([(at((-.62, .10)), [rx * .60], .98, .56)]); s.flesh([(at((-.75, -.35), (-1.15, -.45)), [13, 7], .40, .24), (at((-.8, .0), (-1.28, .02)), [12, 6], .40, .24), (at((-.7, .4), (-1.1, .5)), [10, 6], .40, .24), (at((-.1, -1.0), (-.5, -1.42 - fl * .1)), [8, 4], .42, .26), (at((.2, -1.02), (.05, -1.5 - fl * .1)), [7, 4], .42, .26)])

def person(s, who, p, x=0, y=0, k=1, flip=False, carry=None):
    """A name with a 2 is the same person eleven years ago."""
    c = WHO[who]; who = who.rstrip('2'); yo = c.get('young'); core, rim, fc, hd, lg = c['heat']; s.push(x, y - p.hop, 0, -k if flip else k, k); H = c['h']; h = H * (1 - .26 * p.crouch); ph = p.phase; st, up = c['step'], c['lift']
    if ph is None: fa, fb = p.feet or ((-c['hem'] * .34, 0), (c['hem'] * .30, 0)); ua = ub = 0; bob = 0; sw = p.sway
    else:
        # A tiptoe that means to be quiet and is not: knees high, the body dips on every step.
        def f(t):
            t %= 1
            if t < .52: u = t / .52; return (lerp(st, -st, u), 0), (0 if u > .15 else -.4 * (1 - u / .15)) + .5 * max(0, (u - .7) / .3)
            u = (t - .52) / .48; return (lerp(-st, st, u * u * (3 - 2 * u)), -np.sin(u * np.pi) ** .8 * up), lerp(.65, -.4, u)
        (fa, ua), (fb, ub) = f(ph + .5), f(ph); bob = 5.5 * np.cos(ph * 4 * np.pi) * H / 130; sw = np.sin(ph * 2 * np.pi) * 3.2
    h -= bob * .5 + (3 if ph is not None else 0); L = p.lean + c['stoop'] + (.07 if ph is not None else 0); hipy = -max(c['hemy'] + 8, h * .42); hx = L * abs(hipy) * .3
    leg(s, V(hx - 4, hipy), fa, c, who, ua, True, ph is None and not p.crouch)
    top = V(L * h, -h); sh = top + V(0, 11 if H > 90 else 6); A = c['h'] * (.47 if H > 90 else .58)
    if ph is not None: d1, d2 = (V(.62, .22 + .12 * np.sin(ph * 4 * np.pi)), V(.70, .02 - .12 * np.sin(ph * 4 * np.pi))) # hands held out in front, as thieves in pictures do
    else: d1, d2 = V(-.05, .88), V(.12, .86)
    px = lambda a: V(*a) / (A if max(abs(a[0]), abs(a[1])) > 2.2 else 1) # far numbers are house units
    a1 = px(p.arm) if p.arm is not None else d1; a2 = px(p.arm2) if p.arm2 is not None else d2
    arm(s, sh + V(c['sh'] * .34, 1), a2 * A, c, who, True, p.hold is not None)
    leg(s, V(hx + 4, hipy), fb, c, who, ub, False, ph is None and not p.crouch)
    old = who == 'pickle' and not yo; hd_ = top + V(c['head'][0] * (.34 if not old else 1.0) + L * 8, -c['head'][1] * (.92 if not old else .72) - (9 if who == 'stork' else 0))
    s.flesh([([top + V(0, 6), hd_ + V(-2, 0)], [c['head'][0] * (.95 if who != 'otto' or yo else 1.9), c['head'][0] * .8], fc - .10, fc - .34)])
    s.push(*hd_, p.look); hair(s, who, c, p, True); s.pop()
    # The nightclothes: cooler than what is in them, warmest where somebody's warmth is.
    hy = -c['hemy']; m = -lerp(h, c['hemy'], .55); mx = L * h * .5; q = c['sh']; b = c['bel']
    F = [top + V(q * .7, 1), (top[0] * .8 + q * 1.02, -lerp(h, c['hemy'], .20)), (mx + b * 1.05, m), (hx + c['hem'] + sw, hy)]; B = [top + V(-q * .7, 1), (top[0] * .8 - q * 1.02, -lerp(h, c['hemy'], .20)), (mx - b * .92, m), (hx - c['hem'] + sw, hy)]
    if old: B[0] = top + V(-q * .3, 0); B[1] = (top[0] - q * 1.75, -h * .84)
    hem = [(lerp(F[3][0], B[3][0], u), hy + 3 * np.sin(u * np.pi)) for u in np.linspace(0, 1, 7)]; body = poly(np.vstack([curve([B[0], top + V(0, -4), F[0]]), curve(F), hem, curve(B)[::-1]]))
    hot = dict(stork=(4, .2, 13, .22), ruler=(2, .3, 12, .10), rosa=(5, .22, 17, .10), finn=(6, .4, 20, .12), dot=(2, .4, 14, .05), otto=(8, .18, 20, .14), crumb=(12, .52, 30, .12), pickle=(6, .5, 14, .20), porter=(5, .25, 14, .14), bell=(2, .3, 14, .16))[who]
    s.body(body, core, rim, max(9, b * .62), at=[(mx + hot[0], -lerp(h, c['hemy'], hot[1]), hot[2], hot[3])]); clothes(s, who, c, F, B, sw)
    s.push(*hd_, p.look); face(s, who, p, c, 0); hair(s, who, c, p, False); s.pop()
    if carry: carry(s, top)
    to = arm(s, sh + V(-q * .30, 2), a1 * A, c, who, False, p.hold is not None); s.pop(); return to

def clothes(s, who, c, F, B, sw):
    f, b = curve(F), curve(B); at = lambda t, u: (lerp(np.interp(t, np.linspace(0, 1, len(b)), b[:, 0]), np.interp(t, np.linspace(0, 1, len(f)), f[:, 0]), u), lerp(np.interp(t, np.linspace(0, 1, len(b)), b[:, 1]), np.interp(t, np.linspace(0, 1, len(f)), f[:, 1]), u)); yo = c.get('young')
    band = lambda t, w, by: s.cool(stroke([at(t, u) for u in np.linspace(-.02, 1.02, 6)], w), by); line = lambda u, w, by, a=.02, z=.98: s.cool(stroke([at(t, u) for t in np.linspace(a, z, 7)], w), by)
    if who == 'stork': [line(u, 4.2, .26) for u in (.14, .40, .66, .90)]; s.body(stroke([at(-.02, .0), at(.05, .55), at(.0, 1.02)], 9), .24, .14, 4); s.body(stroke([at(.0, .25), at(.22, .02), at(.42, -.35 - sw * .03)], 8, 10), .24, .14, 4)
    if who == 'ruler': band(.44, 7, .24); [s.body(oval(*at(t, .58), 2.4, 2.4), .80) for t in (.08, .18, .28, .38)]; s.body(poly([at(-.03, .15), at(.06, .6), at(-.03, 1.0), at(-.08, .6)]), .72, .5, 3)
    if who == 'rosa': [s.cool(poly(oval(*at(t, u + (.14 if i % 2 else 0)), 4.6, 4.6)), .24) for i, t in enumerate((.30, .46, .62, .78, .93)) for u in (.10, .42, .74)]
    if who == 'finn': [band(t, 6.4, .24) for t in (.10, .28, .46, .64, .82)]
    if who == 'dot': [s.cool(poly(oval(*at(t, u), 3.4, 3.4)), .30) for t, u in ((.3, .3), (.5, .7), (.72, .22), (.85, .62))]
    if who == 'otto': (band(.5, 7, .2), band(.75, 7, .2)) if yo else (s.cool(stroke([at(.0, .24), at(.40, .10)], 6), .24), s.cool(stroke([at(.0, .76), at(.40, .92)], 6), .24), band(.62, 8, .30))
    if who == 'crumb': s.body(poly(np.vstack([curve([at(.26, .42), at(.22, .74), at(.28, 1.01)]), [at(.62, 1.02), at(.97, .98), at(.97, .34), at(.6, .30)]])), .52, .36, 9); s.body(stroke([at(.42, .0), at(.44, .5), at(.40, 1.0)], 5), .30)
    if who == 'pickle' and not yo: s.body(blob([at(-.10, .1), at(.18, -.12), at(.60, -.06), at(.46, .45), at(.66, .92), at(.30, 1.10), at(-.06, .9)]), .34, .2, 7); [s.body(stroke([at(t, .0), at(t + .10, .5), at(t, 1.0)], 2.4), .50) for t in (.12, .30, .46)]
    if who == 'pickle' and yo: band(.4, 6, .25)
    if who == 'porter': [s.body(oval(*at(t, u), 3, 3), .96) for t in (.12, .34, .56, .78) for u in (.48, .86)]; band(.98, 5, -.3)
    if who == 'bell': [line(u, 3, .14) for u in (.2, .45, .7)]; band(.42, 6, .2)
