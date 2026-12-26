"""Everybody who rides. A body is painted sitting (facing us, on a bench), sitting with one hand up, and standing; heads apart from bodies."""
import math
from paint import *

INK = '#2b2236'
CX = 180
HX, HY = 120, 214          # where the neck sits in a head picture
W, SIT, STAND = 360, 540, 680
HW, HH = 240, 270


SKIP = [0]                  # in a hold, the side whose hand is up in the air


def hand(s, x, y, skin, a=0, side=1):
    if side == SKIP[0]: return
    s.fill(oval(x, y, 15, 18, a), skin, ang=a, rough=.6)
    s.line([(x - 4 * side, y + 3), (x - 6 * side, y + 14)], 2, dark(skin, .35))
    s.line([(x + 2 * side, y + 3), (x + 2 * side, y + 15)], 2, dark(skin, .35))
    s.fill(stroke([(x - 10 * side, y - 8), (x - 17 * side, y + 1)], 9, 6), skin, rough=.5)


def palm(s, x, y, skin, side=1):
    for k, (dx, dy) in enumerate(((-9, -24), (-1, -28), (7, -25), (13, -18))):
        s.line([(x + side * dx * .6, y - 4), (x + side * dx, y + dy)], 8, skin, 6)
    s.fill(oval(x, y, 14, 16), skin, rough=.5)
    s.line([(x - 9 * side, y + 4), (x - 21 * side, y - 9)], 8, skin, 6)


def arm(s, p, col, side, up, skin, w, cuff=None, short=False):
    """Sleeve and hand. p: shoulder, elbow, wrist."""
    path = stroke(p, w, w * .74)
    s.fill(path, dark(col, .10), ang=80, rough=.8)
    s.dry(moved(path, -5 * side, 0), light(col, .22), ang=80, much=.5, soft=7, inside=path)
    s.dry(moved(path, 11 * side, 5), dark(col, .5), ang=80, much=.62, soft=6, inside=path)
    x, y = p[-1]
    if cuff: s.line([(x - 12, y - 6 * (-1 if up else 1)), (x + 12, y - 6 * (-1 if up else 1))], 9, cuff)
    if up: palm(s, x, y - 20, skin, side)
    else: hand(s, x - 6 * side, y + 14, skin, side * 25, side)


KNEE, FAR, HIPY = (CX + 78, 322), (CX + 62, 312), 318     # where the shins of a sitter hang from, and what they lean about


def shinof(c):
    """A sitter's lower leg with its shoe, hanging straight down from the knee at (60, 30). The game puts two of them in, and moves them."""
    s = Sheet(130, 260, c.get('k', 1.0))
    legs, shoe, small = c.get('legs', '#3d3a4d'), c.get('shoe', '#2f2733'), c.get('small', 0)
    skirt = c.get('skirt')
    lc = legs if not c.get('bare') else c['skin']
    foot = 30 + 512 - KNEE[1] - small * .9
    w = 46 if not skirt else 27
    shin = stroke([(60, 32), (57, foot - 14)], w, w * .72)
    s.fill(shin, dark(lc, .10), ang=88)
    s.dry(moved(shin, -8, 0), light(lc, .22), ang=88, much=.5, soft=6, inside=shin)
    s.dry(moved(shin, 12, 0), dark(lc, .5), ang=88, much=.55, soft=6, inside=shin)
    s.dry(oval(60, 52, 34, 20), dark(lc, .6), ang=4, much=.6, soft=8, inside=shin)
    sh = blob((40, foot + 2), (42, foot - 20), (58, foot - 26), (72, foot - 16), (98, foot - 5), (104, foot + 8), (98, foot + 12), (44, foot + 12))
    s.fill(sh, shoe, rough=.7)
    s.dry(moved(sh, 2, -8), light(shoe, .35), much=.42, soft=5, inside=sh)
    return s


def body(c, pose):
    """sit, up (a hand in the air), out (a hand held out): on a seat, the legs turned to the right. stand, sup, dance: on their feet."""
    stands = pose in ('stand', 'sup', 'dance', 'dance2', 'pair', 'splay')
    s = Sheet(W, STAND if stands else SIT, c.get('k', 1.0))
    sw, hw, coat, skin = c.get('sh', 66), c.get('hip', 64), c['coat'], c['skin']
    legs, shoe, small = c.get('legs', '#3d3a4d'), c.get('shoe', '#2f2733'), c.get('small', 0)
    top = 62
    skirt = c.get('skirt')
    if not stands:
        hip = 300
        if skirt:
            lap = blob((CX - hw - 6, hip - 30), (CX + 10, hip - 40), (CX + 74, hip - 14), (CX + 112, hip + 4), (CX + 120, hip + 34), (CX + 108, 392), (CX + 52, 388), (CX + 20, 350), (CX - hw - 2, 346))
            s.fill(lap, skirt, ang=10)
            s.dry(blob((CX - hw, 330), (CX + 60, 336), (CX + 118, 330), (CX + 110, 400), (CX + 50, 396), (CX + 10, 356)), dark(skirt, .5), ang=14, much=.6, soft=12, inside=lap)
            s.dry(blob((CX - 10, hip - 30), (CX + 70, hip - 12), (CX + 112, hip + 10), (CX + 60, hip + 16)), light(skirt, .35), ang=12, much=.55, inside=lap)
        else:
            for (kx, ky), hx, hy, q in ((FAR, 14, 296, .22), (KNEE, -18, 306, 0)):
                th = stroke([(CX + hx, hy), ((CX + hx + kx) / 2, (hy + ky) / 2 - 4), (kx, ky - 2)], 66 if hw > 58 else 60, 52)
                col = dark(legs, q) if q else legs
                s.fill(th, col, ang=8)
                s.dry(moved(th, 0, -18), light(col, .32), ang=8, much=.55, soft=8, inside=th)
                s.dry(moved(th, 6, 22), dark(col, .55), ang=8, much=.62, soft=7, inside=th)
        low = hip + 16
        tor = blob((CX - 20, top), (CX - sw + 8, top + 20), (CX - sw - 4, top + 66), (CX - hw - 2, low - 60), (CX - hw - 6, low + 2), (CX - 10, low + 12), (CX + hw + 4, low - 12), (CX + hw + 2, low - 60), (CX + sw + 4, top + 66), (CX + sw - 8, top + 20), (CX + 20, top))
    else:
        foot = 645 - small * 1.7
        hip = 330
        for sd in (-1, 1):
            lx = 27
            kick = pose == 'dance' and sd > 0
            base = foot
            if kick: foot = base - 62 + small * .3
            shin = stroke([(CX + sd * lx, hip), (CX + sd * lx + 34, (hip + foot) / 2 + 6), (CX + sd * lx + 14, foot - 14)] if kick else [(CX + sd * lx, hip), (CX + sd * lx, foot - 14)], 47 if not skirt else 25, 34 if not skirt else 20, soft=kick)
            if kick: lx += 14
            lc = legs if not c.get('bare') else skin
            s.fill(shin, dark(lc, .05), ang=88)
            s.dry(moved(shin, 13, 0), dark(lc, .5), ang=88, much=.6, soft=7, inside=shin)
            s.dry(moved(shin, -8, 0), light(lc, .22), ang=88, much=.45, soft=7, inside=shin)
            sh = blob((CX + sd * lx - 21, foot - 2), (CX + sd * (lx + 2) - 14, foot - 20), (CX + sd * (lx + 2) + 14, foot - 20), (CX + sd * (lx + 5) + 21, foot + 1), (CX + sd * (lx + 6), foot + 16))
            s.fill(sh, shoe, rough=.7)
            foot = base
        low = c.get('long', 420) - small * .6
        fl = c.get('flare', 6)
        if skirt:
            sk = blob((CX - hw + 6, 290), (CX + hw - 6, 290), (CX + hw + 30, c.get('hem', 540)), (CX, c.get('hem', 540) + 14), (CX - hw - 30, c.get('hem', 540)))
            s.fill(sk, skirt, ang=86)
            s.dry(moved(sk, 38, 0), dark(skirt, .5), ang=86, much=.55, soft=16, inside=sk)
            s.dry(moved(sk, -34, 0), light(skirt, .3), ang=86, much=.45, soft=16, inside=sk)
            low = 330
        tor = blob((CX - 20, top), (CX - sw + 8, top + 20), (CX - sw - 4, top + 66), (CX - hw, 250), (CX - hw - fl, low), (CX, low + 8), (CX + hw + fl, low), (CX + hw, 250), (CX + sw + 4, top + 66), (CX + sw - 8, top + 20), (CX + 20, top))
    s.fill(tor, coat, ang=84, rough=1.1)
    s.dry(moved(tor, 52, 4), dark(coat, .5), ang=84, much=.62, soft=16, inside=tor)
    s.dry(moved(tor, -58, 0), light(coat, .28), ang=84, much=.5, soft=16, inside=tor)
    s.fill(box(CX - 17, 44, CX + 17, 82, 9), dark(skin, .14), rough=.5)
    plain = 'stand' if stands else 'sit'
    c['wear'](s, tor, low, plain)
    under = c.get('hold') if not pose.startswith('dance') and pose not in ('cheer', 'play', 'read', 'pair', 'splay') else None
    if under and not stands: under(s, plain, 0)
    el = c.get('elbow', 20)
    slv = c.get('sleeve', coat)
    aw = c.get('aw', 42)
    raised = {'up': 1, 'out': 1, 'sup': 1}.get(pose, 0) * c.get('hand', 1)
    for sd in (-1, 1):
        S = (CX + sd * (sw - 13), top + 40)
        X = CX + sd * (sw + el)
        if c.get('drives') and not stands:
            arm(s, [S, (CX + sd * (sw - 4) + 20, 196), (CX + 78 + 12 * sd, 214 - 8 * sd)], slv, sd, False, skin, aw, c.get('cuff'))
        elif pose == 'cheer':
            arm(s, [S, (X + sd * 12, 104 + 18 * (sd > 0)), (X + sd * (10 + 12 * (sd > 0)), 60 + 22 * (sd > 0))], slv, sd, True, skin, aw, c.get('cuff'))
        elif pose == 'pair':
            arm(s, [S, (CX + 40 + sd * (sw - 6), 158 + 14 * sd), (CX + 128 + 14 * sd, 168 + 16 * sd)], slv, sd, False, skin, aw, c.get('cuff'))
        elif pose in ('play', 'splay'):
            arm(s, [S, (X + sd * 6, 168), (CX + 34 + sd * 26, 92)], slv, sd, True, skin, aw, c.get('cuff'))
        elif pose == 'read':
            if sd < 0:
                b = poly((CX - 46, 150), (CX + 50, 146), (CX + 54, 262), (CX - 42, 268)); painted(s, b, '#fdf6ea', 4)
                for i in range(6): s.line([(CX - 32, 170 + i * 14), (CX + (38 if i % 3 != 2 else 8), 168 + i * 14)], 3, '#a89c94')
            arm(s, [S, (X, 226), (CX + sd * 58, 226)], slv, sd, False, skin, aw, c.get('cuff'))
        elif pose == 'dance':
            arm(s, [S, (X + sd * 12, 112), (X + sd * 20, 74)] if sd < 0 else [S, (X + 6, 170), (X + 34, 134)], slv, sd, True, skin, aw, c.get('cuff'))
        elif pose == 'dance2':
            arm(s, [S, (X + sd * 4, 150), (X - sd * 22, 214)] if sd < 0 else [S, (X + 10, 104), (X + 8, 66)], slv, sd, sd > 0, skin, aw, c.get('cuff'))
        elif pose == 'out' and sd == raised:
            arm(s, [S, (X, 196), (X + sd * 36, 176)], slv, sd, True, skin, aw, c.get('cuff'))
        elif sd == raised:
            arm(s, [S, (X + sd * 16, top + 126), (X + sd * 20, top + 48)], slv, sd, True, skin, aw, c.get('cuff'))
        elif stands and not c.get('standhold'):
            arm(s, [S, (X, 212), (X - sd * 2, 312)], slv, sd, False, skin, aw, c.get('cuff'))
        else:
            arm(s, [S, (X, 208), (CX + sd * c.get('reach', 34), 262)], slv, sd, False, skin, aw, c.get('cuff'))
    if under:
        SKIP[0] = raised
        under(s, plain, 1)
        SKIP[0] = 0
    return s


# Who does what else, sitting: dances with both hands in the air, holds something to read, plays at the mouth.
DOES = {'cheer': ('ruth', 'vera', 'hana', 'leopold', 'petra', 'bruno', 'sami'), 'read': ('vera', 'leopold', 'lukas', 'ruth', 'sami', 'kaspar', 'dora', 'amira'), 'play': ('otto', 'milan'), 'splay': ('otto', 'milan')}


def instrument(n):
    """What is played at the mouth, with the hands on it; it goes over the head."""
    c = C[n]; s = Sheet(W, SIT, 1); y = 22
    if n == 'otto':
        g = '#e0a82c'; s.line([(CX + 20, y), (CX + 142, y - 6)], 11, g, soft=False); q = cut(box(CX + 46, y - 8, CX + 116, y + 40, 20), box(CX + 57, y + 3, CX + 105, y + 29, 13)); s.fill(q, g)
        b = blob((CX + 124, y - 10), (CX + 150, y - 24), (CX + 172, y - 42), (CX + 176, y - 4), (CX + 174, y + 32), (CX + 150, y + 12), (CX + 124, y + 2)); painted(s, b, g, 5); [s.fill(box(CX + 62 + i * 14, y - 26, CX + 70 + i * 14, y + 12, 3), '#f3cf7a') for i in range(3)]; s.line([(CX + 30, y - 4), (CX + 130, y - 9)], 3, '#fbe7ae')
        hand(s, CX + 82, y + 26, c['skin'], 20, 1); hand(s, CX + 50, y + 18, c['skin'], -20, -1)
    else:
        b = box(CX - 34, y - 8, CX + 50, y + 13, 6); painted(s, b, '#aab2b8', 2); [s.fill(box(CX - 26 + i * 10, y, CX - 20 + i * 10, y + 7, 1), INK, rough=.2) for i in range(7)]; hand(s, CX - 32, y + 6, c['skin'], -70, -1); hand(s, CX + 50, y + 6, c['skin'], 70, 1)
    return s


MOODS = ('calm', 'blink', 'talk', 'glad', 'sad', 'wow')


def head(c, turn, mood, neck=262):
    """turn 0: to us; 1: towards the right."""
    s = Sheet(HW, HH, c.get('k', 1.0))
    skin, rx, ry = c['skin'], c.get('rx', 58), c.get('ry', 68)
    t = turn
    x, y = 120, 142
    d = t * rx * .30                       # features slide with the turn
    sh = dark(skin, .34)
    s.fill(box(x - 16, y + 40, x + 16, neck, 9), dark(skin, .16), rough=.5)
    s.dry(oval(x + 6, y + 62, 22, 14), dark(skin, .55), much=.7, soft=6, inside=box(x - 16, y + 40, x + 16, neck, 9))
    c['back'](s, x, y, d, t)
    ears = [(-1, 1)] if t else [(-1, 1), (1, 1)]
    for sd, _ in ears:
        ex = x + sd * (rx - 1) - d * (.55 if t else 0)
        if t: ex = x - rx * .55 - 5
        s.fill(oval(ex, y + 8, 11, 16), dark(skin, .1), rough=.5)
        s.dry(oval(ex, y + 9, 5, 9), sh, much=.8, soft=3)
    jaw = c.get('jaw', .8)
    face = blob((x - rx * .72, y - ry * .72), (x + d * .15, y - ry), (x + rx * .74 + d * .1, y - ry * .7), (x + rx + d * .10, y), (x + rx * jaw + d * .2, y + ry * .58), (x + d * .55 + rx * .1, y + ry), (x + d * .45 - rx * .14, y + ry * .99), (x - rx * jaw + d * .1, y + ry * .56), (x - rx, y))
    s.fill(face, skin, ang=80, rough=.8, vary=.04)
    s.dry(moved(face, -rx * 1.42 if t else rx * 1.5, 8), dark(skin, .2), ang=78, much=.72, soft=9, inside=face, a=.75, size=.45)
    s.dry(oval(x + d + (12 if t else -14), y - ry * .55, 24, 14), light(skin, .4), ang=5, much=.4, soft=9, inside=face)
    fx = x + d
    eg = c.get('gap', 23)
    exs = [(fx - eg * (1 - .05 * t), 1.0), (fx + eg * (1 - .22 * t), 1 - .18 * t)]
    ck = c.get('cheek', '#e0705a')
    for (ex, q), sd in zip(exs, (-1, 1)):
        s.dry(oval(ex + sd * (9 - 5 * t * (sd > 0)), y + 26, 15 * q, 11), ck, ang=12, much=.62 if mood != 'glad' else .74, soft=7, inside=face, a=.75)
    ey = y + 2
    if c.get('under'): c['under'](s, x, y, d, t, face)
    e = c.get('eye', 5.2)
    bc = c.get('brow', dark(c['hair'], .25))
    lift = {'calm': 0, 'blink': 0, 'talk': -2, 'glad': -4, 'sad': -1, 'wow': -9}[mood]
    for (ex, q), sd in zip(exs, (-1, 1)):
        if mood == 'blink': s.line([(ex - 8 * q, ey + 1), (ex, ey + 4), (ex + 8 * q, ey + 1)], 3.4, INK)
        elif mood == 'glad': s.line([(ex - 9 * q, ey + 4), (ex, ey - 4), (ex + 9 * q, ey + 4)], 4, INK)
        else:
            r = e * (1.22 if mood == 'wow' else 1)
            if mood == 'wow': s.fill(oval(ex, ey, r * 1.9, r * 2.1), '#fffaf0', rough=.3)
            s.fill(oval(ex + t * 1.5, ey + (2 if mood == 'sad' else 0), r * q, r * 1.25), INK, rough=.25)
            s.fill(oval(ex + t * 1.5 + 1.6, ey - 2, 1.5, 1.7), '#fff6e6', rough=0)
            if mood == 'sad': s.line([(ex - 9 * q, ey - 4 + 3 * (sd < 0) - 0), (ex + 9 * q, ey - 4 + 3 * (sd > 0))], 3, dark(skin, .4))
        by = ey - 19 + lift
        inn, out = ((-5, 2) if mood == 'sad' else (1, 0))
        if c.get('stern') and mood in ('calm', 'talk', 'blink'): inn, out = 4, -2
        bw = c.get('bw', 5)
        s.line([(ex - 11 * q, by + (out if sd < 0 else inn)), (ex, by - 3), (ex + 11 * q, by + (inn if sd < 0 else out))], bw, bc, bw * .7)
    # Nose
    nl, nw = c.get('nose', (24, 11))
    nx = fx + 3 + t * 4
    nc = mix(dark(skin, .16), c.get('cheek', '#e0705a'), .22)
    if t: s.fill(blob((nx - 2, y - 2), (nx + nw * .9, y + nl * .7), (nx + nw * .8, y + nl), (nx - nw * .5, y + nl)), nc, rough=.5)
    else: s.fill(blob((nx - 5, y - 2), (nx + 2, y - 2), (nx + nw * .75, y + nl * .8), (nx - 2, y + nl * 1.05), (nx - nw * .95, y + nl * .8)), nc, rough=.5)
    s.dry(oval(nx + 1, y + nl * .95, nw, 3), dark(skin, .5), much=.8, soft=2, a=.7)
    # Mouth
    my = y + ry * .58
    mx = fx + 2 + t * 2
    mw = c.get('mouth', 14) * (1 - .12 * t)
    lip = c.get('lip', dark(mix(skin, '#a83a3a', .5), .2))
    if c.get('front'): c['front'](s, x, y, d, t)
    if mood in ('calm', 'blink'): s.line([(mx - mw, my), (mx, my + 3), (mx + mw, my - 1)], 3.6, lip)
    elif mood == 'glad':
        m = blob((mx - mw - 4, my - 4), (mx, my), (mx + mw + 4, my - 4), (mx + mw * .5, my + 13), (mx - mw * .5, my + 13))
        s.fill(m, '#6d2430', rough=.4)
        s.fill(both(m, box(mx - 30, my - 10, mx + 30, my + 3)), '#fff4e2', rough=.2)
    elif mood == 'sad': s.line([(mx - mw * .8, my + 5), (mx, my + 1), (mx + mw * .8, my + 6)], 3.8, lip)
    elif mood == 'talk':
        s.fill(oval(mx, my + 3, mw * .68, 7.5), '#6d2430', rough=.4)
        s.line([(mx - mw * .5, my - 3), (mx + mw * .5, my - 3)], 3, '#f6e4d0')
    else: s.fill(oval(mx, my + 4, 7, 10), '#6d2430', rough=.4)
    if c.get('over'): c['over'](s, x, y, d, t)
    return s


# ---- What they wear ------------------------------------------------------------------------------------------------------------------
def buttons(s, x, y0, y1, n, col, r=4.5):
    for i in range(n): s.fill(oval(x, y0 + (y1 - y0) * i / max(1, n - 1), r, r), col, rough=.3)


def lapels(s, col, shirt, tie=None, deep=150):
    s.fill(poly((CX - 21, 64), (CX + 21, 64), (CX, deep)), shirt, rough=.5)
    if tie is not None: s.fill(poly((CX - 7, 78), (CX + 7, 78), (CX + 9, deep - 12), (CX, deep), (CX - 9, deep - 12)), tie, rough=.4)
    for sd in (-1, 1): s.fill(poly((CX + sd * 18, 58), (CX + sd * 44, 92), (CX + sd * 30, 104), (CX + sd * 34, 114), (CX, deep + 8), (CX + sd * 2, deep - 10)), light(col, .13), ang=60 * sd, rough=.6)


def front(s, tor, low, col): s.line([(CX, 150), (CX + 1, low)], 3, dark(col, .55))


def scarf(s, col, tail=True, side=-1):
    s.fill(blob((CX - 38, 62), (CX, 78), (CX + 38, 62), (CX + 34, 88), (CX, 102), (CX - 34, 88)), col, ang=10)
    s.dry(box(CX - 34, 84, CX + 34, 102), dark(col, .5), ang=10, much=.6, soft=6)
    if tail:
        t = stroke([(CX + side * 20, 86), (CX + side * 24, 180)], 25, 28)
        s.fill(t, col, ang=88)
        for k in (0, 1): s.line([(CX + side * 24 - 12, 152 + k * 12), (CX + side * 24 + 12, 152 + k * 12)], 5, light(col, .55))


def hairback(col, shape):
    def f(s, x, y, d, t):
        for p in shape(x, y, d, t):
            s.fill(p, col, ang=84)
            s.dry(moved(p, 14, 6), dark(col, .45), ang=84, much=.5, soft=8, inside=p)
    return f


def painted(s, p, col, ang=84, inside=None):
    s.fill(p, col, ang=ang, rough=.9, inside=inside)
    s.dry(moved(p, 12, 6), dark(col, .5), ang=ang, much=.52, soft=7, inside=p)
    s.dry(moved(p, -10, -5), light(col, .35), ang=ang, much=.42, soft=7, inside=p)


C = {}


def who(name, **k): C[name] = k


# Emil, the conductor: navy uniform, peaked cap, grand moustache, ticket machine
def emil_wear(s, tor, low, pose):
    lapels(s, '#33456b', '#f3e8d2', '#a8322d')
    front(s, tor, low, '#33456b')
    buttons(s, CX - 14, 178, 262, 3, '#e6b23c', 5.5); buttons(s, CX + 14, 178, 262, 3, '#e6b23c', 5.5)
    s.line([(CX - 52, 74), (CX + 10, 180), (CX + 46, 236)], 9, '#7b4a2b')
def emil_hold(s, pose, z):
    if z == 0 or pose == 'stand' and z == 0: return
    y = 246 if pose != 'stand' else 268
    s.fill(box(CX - 36, y, CX + 34, y + 54, 8), '#8d949c', rough=.6); s.dry(box(CX - 30, y + 4, CX + 12, y + 20), '#e4e6e0', much=.5, soft=5)
    s.fill(box(CX - 22, y + 14, CX + 18, y + 32, 3), '#f4ead0', rough=.4); s.fill(oval(CX + 38, y + 24, 8, 8), '#c8402f', rough=.4); s.line([(CX + 34, y + 38), (CX + 38, y + 24)], 5, '#555b63')
def emil_front(s, x, y, d, t):
    mx, my = x + d + 4 + t * 3, y + 33
    m = blob((mx, my - 5), (mx + 16, my - 4), (mx + 37 - 5 * t, my + 8), (mx + 41 - 6 * t, my + 2), (mx + 30, my + 17), (mx, my + 9), (mx - 30, my + 17), (mx - 43, my + 2), (mx - 38, my + 8), (mx - 16, my - 4))
    s.fill(m, '#e9e2d6', rough=.7); s.dry(moved(m, 2, 7), '#a9a0a6', much=.5, soft=4, inside=m)
def cap(col, band, badge):
    def f(s, x, y, d, t):
        p = blob((x - 64, y - 46), (x - 70, y - 80), (x - 40, y - 104), (x + 10, y - 108), (x + 56, y - 98), (x + 72, y - 74), (x + 64, y - 46), (x, y - 36))
        painted(s, p, col, 6)
        b = blob((x - 62, y - 58), (x, y - 48), (x + 63, y - 58), (x + 62, y - 38), (x, y - 28), (x - 61, y - 38))
        s.fill(b, band, ang=4)
        v = blob((x - 48 + d, y - 40), (x + d, y - 32), (x + 50 + d, y - 40), (x + 44 + d * 1.5, y - 20), (x + d * 1.3, y - 13), (x - 40 + d, y - 22))
        s.fill(v, '#262233', rough=.6); s.dry(moved(v, -4, -4), '#7a7590', much=.4, soft=4, inside=v)
        s.fill(oval(x + d, y - 66, 10, 11), badge, rough=.4)
    return f
who('emil', skin='#e8b48e', hair='#d8d0c8', coat='#33456b', legs='#2c3855', shoe='#231f2b', sh=66, hip=60, wear=emil_wear, hold=emil_hold, cuff='#e6b23c', standhold=1,
    back=hairback('#cfc7c0', lambda x, y, d, t: [blob((x - 58 - d * .3, y - 40), (x + 56, y - 40), (x + 60 - d, y + 16), (x - 62 - d * .2, y + 22))]), front=emil_front, over=cap('#33456b', '#a8322d', '#e6b23c'), brow='#cfc7c0', bw=7, nose=(27, 14), mouth=10)

# Ruth: upright, eighty, plum coat, hat with a cherry, silver hair
def ruth_wear(s, tor, low, pose):
    s.fill(blob((CX - 48, 58), (CX, 76), (CX + 48, 58), (CX + 54, 96), (CX + 18, 116), (CX, 104), (CX - 18, 116), (CX - 54, 96)), '#f0dcc4', ang=20); s.dry(box(CX - 40, 90, CX + 50, 116), '#b99a8c', much=.55, soft=6)
    front(s, tor, low, '#7a2f4f'); buttons(s, CX, 138, 260, 4, '#e9c46a', 6)
def bag(col, clasp):
    def f(s, pose, z):
        if z == 0: return
        x, y = (CX, 262) if pose != 'stand' else (CX, 268)
        s.line([(x - 26, y + 14), (x - 20, y - 14), (x + 20, y - 14), (x + 26, y + 14)], 6, dark(col, .3))
        b = blob((x - 40, y + 10), (x + 40, y + 10), (x + 48, y + 56), (x, y + 64), (x - 48, y + 56)); painted(s, b, col, 10); s.fill(oval(x, y + 12, 9, 7), clasp, rough=.3)
        for sd in (-1, 1): hand(s, x + sd * 26, y + 6, C[f.who]['skin'], sd * 20, sd)
    return f
rb = bag('#4a2338', '#e9c46a'); rb.who = 'ruth'
def ruth_over(s, x, y, d, t):
    painted(s, blob((x - 58 - d * .3, y - 22), (x - 48, y - 58), (x + d, y - 66), (x + 52, y - 56), (x + 58, y - 26), (x + 44 + d * .4, y - 34), (x + d * 1.2, y - 46), (x - 40, y - 34)), '#ded8dc', 20)
    painted(s, blob((x - 78, y - 50), (x - 40, y - 62), (x + 40, y - 64), (x + 80, y - 56), (x + 74, y - 42), (x, y - 40), (x - 72, y - 38)), '#8f2546', 4)
    painted(s, blob((x - 44, y - 56), (x - 40, y - 98), (x, y - 108), (x + 40, y - 98), (x + 46, y - 58), (x, y - 50)), '#8f2546', 10)
    s.fill(blob((x - 45, y - 68), (x, y - 60), (x + 46, y - 69), (x + 46, y - 54), (x, y - 46), (x - 45, y - 53)), '#3d1a2e', ang=4)
    s.line([(x + 30, y - 72), (x + 40, y - 98), (x + 52, y - 104)], 4, '#3f6b3a'); s.fill(oval(x + 27, y - 68, 11, 11), '#e23c30', rough=.4); s.fill(oval(x + 45, y - 64, 11, 11), '#e23c30', rough=.4); s.fill(oval(x + 24, y - 72, 3, 3), '#ffe6d6', rough=0); s.fill(oval(x + 42, y - 68, 3, 3), '#ffe6d6', rough=0)
who('ruth', skin='#efc3a4', hair='#d9d3d8', coat='#7a2f4f', skirt='#4a2338', legs='#c99a86', bare=1, shoe='#b3262e', sh=57, hip=58, small=26, long=430, hem=545, wear=ruth_wear, hold=rb, standhold=1, reach=30, aw=37,
    back=hairback('#cfc9d0', lambda x, y, d, t: [blob((x - 64 - d * .4, y - 40), (x + 60, y - 40), (x + 64 - d * 1.2, y + 24), (x + 30 - d, y + 46), (x - 40 - d * .5, y + 46), (x - 70 - d * .4, y + 20))]), over=ruth_over, lip='#b3262e', nose=(22, 9), rx=54, ry=62, bw=4, stern=1)

# Sami: nine, yellow raincoat, jar on lap, pencil behind the ear, key on a string
def sami_wear(s, tor, low, pose):
    s.fill(blob((CX - 46, 60), (CX, 74), (CX + 46, 60), (CX + 50, 90), (CX, 108), (CX - 50, 90)), '#d99a1e', ang=10); front(s, tor, low, '#f2b632'); buttons(s, CX + 12, 140, 250, 3, '#7b4a2b', 7)
    s.line([(CX - 22, 80), (CX - 8, 150), (CX + 14, 84)], 3, '#c8402f'); s.fill(oval(CX - 8, 158, 9, 9), '#8d949c', rough=.3); s.fill(oval(CX - 8, 158, 4, 4), '#f2b632', rough=0); s.line([(CX - 8, 166), (CX - 8, 186)], 5, '#8d949c'); s.line([(CX - 8, 182), (CX, 182)], 4, '#8d949c')
def jar(s, pose, z):
    if z == 0: return
    y = 236 if pose != 'stand' else 246
    j = box(CX - 30, y, CX + 30, y + 72, 13); s.fill(j, '#cfe6e4', a=.92, rough=.5); s.fill(box(CX - 27, y + 20, CX + 27, y + 69, 11), '#6db4c0', rough=.4)
    s.fill(blob((CX - 12, y + 45), (CX + 2, y + 36), (CX + 12, y + 45), (CX + 20, y + 37), (CX + 20, y + 54), (CX + 12, y + 47), (CX + 2, y + 54)), '#e8622c', rough=.4); s.fill(oval(CX - 5, y + 43, 2, 2), INK, rough=0)
    s.fill(box(CX - 32, y - 8, CX + 32, y + 7, 4), '#b3262e', rough=.5); s.line([(CX - 20, y + 14), (CX - 20, y + 56)], 4, '#f7fffb', a=.8)
    for sd in (-1, 1): hand(s, CX + sd * 33, y + 40, C['sami']['skin'], sd * 8, sd)
def sami_over(s, x, y, d, t):
    h = blob((x - 60 - d * .3, y - 6), (x - 66, y - 48), (x - 38, y - 88), (x + 6, y - 94), (x + 48, y - 80), (x + 62, y - 40), (x + 58, y - 8), (x + 46 + d * .3, y - 34), (x + 24 + d, y - 28), (x + 6 + d, y - 44), (x - 12 + d, y - 28), (x - 40 + d * .3, y - 38))
    painted(s, h, '#3a2320', 50); s.line([(x - 4, y - 86), (x - 12, y - 108), (x + 6, y - 104)], 9, '#3a2320', 4)
    ex = x - 62 if not t else x - 44; s.line([(ex - 16, y - 24), (ex + 34, y - 8)], 7, '#e8a13a'); s.line([(ex + 34, y - 8), (ex + 42, y - 5)], 5, '#2b2236', 2)
who('sami', skin='#b87850', hair='#3a2320', coat='#f2b632', legs='#4a6a8a', shoe='#c8402f', sh=48, hip=50, small=70, long=440, flare=20, wear=sami_wear, hold=jar, standhold=1, reach=36, aw=38,
    back=hairback('#2f1b1a', lambda x, y, d, t: [blob((x - 60 - d * .4, y - 50), (x + 56, y - 50), (x + 54 - d, y + 14), (x - 56 - d * .4, y + 20))]), over=sami_over, rx=56, ry=60, eye=6.4, nose=(16, 9), cheek='#d8583c', gap=22)

# Otto: large baker, white apron over ochre, walrus calm, bald with red scarf
def otto_wear(s, tor, low, pose):
    s.fill(blob((CX - 46, 120), (CX + 46, 120), (CX + 62, low - 10), (CX, low + 6), (CX - 62, low - 10)), '#f4ecdc', ang=84, inside=tor); s.dry(blob((CX + 10, 130), (CX + 60, 130), (CX + 80, low), (CX + 20, low)), '#b7a9b4', ang=84, much=.5, inside=tor)
    s.line([(CX - 44, 122), (CX - 26, 70)], 7, '#f4ecdc'); s.line([(CX + 44, 122), (CX + 26, 70)], 7, '#f4ecdc'); s.fill(blob((CX - 34, 62), (CX, 72), (CX + 34, 62), (CX + 26, 88), (CX, 98), (CX - 26, 88)), '#c8402f', ang=15); s.fill(poly((CX - 8, 90), (CX + 8, 90), (CX + 16, 118), (CX - 14, 116)), '#c8402f')
def loaf(s, pose, z):
    if z == 0: return
    y = 262
    b = box(CX - 52, y + 6, CX + 52, y + 50, 4); painted(s, b, '#b98350', 4); s.line([(CX - 50, y + 26), (CX + 50, y + 26)], 2.5, '#7b4a2b')
    for i in range(3): s.fill(oval(CX - 32 + i * 32, y, 23, 17), '#d98f3f', ang=20); s.dry(oval(CX - 36 + i * 32, y - 6, 13, 6), '#f6d79a', much=.6, soft=4); s.line([(CX - 38 + i * 32, y - 3), (CX - 26 + i * 32, y + 3)], 2.5, '#8a4f22')
    for sd in (-1, 1): hand(s, CX + sd * 52, y + 28, C['otto']['skin'], sd * 8, sd)
def otto_front(s, x, y, d, t):
    mx, my = x + d + 3 + t * 3, y + 34; m = blob((mx, my - 6), (mx + 26, my), (mx + 32, my + 22), (mx + 14, my + 14), (mx - 14, my + 14), (mx - 34, my + 22), (mx - 26, my)); s.fill(m, '#8a4f22', rough=.8, ang=80); s.dry(moved(m, -4, -4), '#c98a4a', ang=80, much=.45, soft=4, inside=m)
def otto_over(s, x, y, d, t):
    for sd in ((-1, 1) if not t else (-1,)): painted(s, blob((x + sd * 62 - d * .5, y - 22), (x + sd * 48, y - 40), (x + sd * 50, y - 2), (x + sd * 60 - d * .5, y + 6)), '#8a4f22')
    s.dry(oval(x + d - 8, y - 50, 22, 9), '#fff0dc', much=.6, soft=6)
who('otto', skin='#e9a987', hair='#8a4f22', coat='#c98a2c', legs='#5b6b52', shoe='#5b3a2a', sh=80, hip=84, wear=otto_wear, hold=loaf, standhold=1, reach=54, aw=50, long=430, elbow=16,
    back=hairback('#7b4420', lambda x, y, d, t: [blob((x - 66 - d * .3, y - 16), (x + 62 - d, y - 16), (x + 58 - d, y + 26), (x - 62 - d * .3, y + 28))]), front=otto_front, over=otto_over, rx=65, ry=67, jaw=.95, nose=(24, 16), bw=6, mouth=9)

# Ida: beekeeper, veil hat thrown back, sage smock, hive on her lap, dark skin, white hair cropped
def ida_wear(s, tor, low, pose):
    s.fill(blob((CX - 40, 60), (CX, 70), (CX + 40, 60), (CX + 34, 84), (CX, 94), (CX - 34, 84)), '#f0e6c8', ang=5); s.line([(CX, 92), (CX, 170)], 3, dark('#8ba27a', .5)); buttons(s, CX, 108, 160, 3, '#f0e6c8')
    s.fill(box(CX - 58, 210, CX - 22, 250, 4), light('#8ba27a', .18), rough=.6, inside=tor)
def bee(s, x, y): s.fill(oval(x + 1, y - 5, 5, 5), '#eef4f2', rough=.2, a=.9); s.fill(oval(x, y, 6.5, 4.6), '#eab52c', rough=.2); s.line([(x - 1, y - 4), (x - 1, y + 4)], 2, INK); s.line([(x + 3, y - 3), (x + 3, y + 3)], 2, INK)
def hive(s, pose, z):
    if z == 0: return
    y = 214
    for i, (w, h) in enumerate(((26, 0), (40, 18), (48, 37), (50, 57), (46, 77))): p = stroke([(CX - w, y + h), (CX, y + h - 4), (CX + w, y + h)], 24); s.fill(p, '#d9a648', ang=6, rough=.8); s.dry(moved(p, 3, 9), '#8a5a24', much=.55, soft=5, inside=p); s.dry(moved(p, -4, -7), '#f7dc92', much=.45, soft=4, inside=p)
    s.fill(oval(CX, y + 74, 12, 11), '#3d2620', rough=.4); bee(s, CX + 22, y + 60); bee(s, CX - 44, y + 4); bee(s, CX + 52, y - 6)
    for sd in (-1, 1): hand(s, CX + sd * 53, y + 62, C['ida']['skin'], sd * 8, sd)
def ida_over(s, x, y, d, t):
    painted(s, blob((x - 58 - d * .3, y - 14), (x - 58, y - 50), (x, y - 74), (x + 56, y - 52), (x + 58, y - 16), (x + 44 + d * .4, y - 38), (x + d, y - 48), (x - 42, y - 38)), '#e9e4e0', 40)
    painted(s, blob((x - 92, y - 58), (x - 40, y - 70), (x + 44, y - 72), (x + 92, y - 62), (x + 84, y - 48), (x, y - 46), (x - 84, y - 44)), '#e6cf94', 4); painted(s, blob((x - 44, y - 62), (x - 36, y - 100), (x + 36, y - 100), (x + 46, y - 62), (x, y - 56)), '#e6cf94', 8); s.fill(blob((x - 45, y - 74), (x, y - 68), (x + 46, y - 75), (x + 46, y - 62), (x, y - 55), (x - 45, y - 61)), '#5d7a4e', ang=3)
who('ida', skin='#7d4c36', hair='#e2ddda', coat='#8ba27a', legs='#6b5a4a', shoe='#4a3a34', sh=64, hip=66, wear=ida_wear, hold=hive, standhold=1, reach=54, aw=42, long=450, flare=14,
    back=hairback('#d9d4d2', lambda x, y, d, t: [blob((x - 62 - d * .3, y - 40), (x + 58, y - 40), (x + 60 - d, y + 6), (x - 62 - d * .3, y + 10))]), over=ida_over, cheek='#b5503c', nose=(23, 13), lip='#5b2a2a', brow='#e2ddda', rx=57, ry=65)

# Hana: a bride in her dress with a denim jacket over it, bouquet, veil
def hana_wear(s, tor, low, pose):
    s.fill(blob((CX - 24, 62), (CX, 92), (CX + 24, 62), (CX + 34, 140), (CX + 40, low), (CX - 40, low), (CX - 34, 140)), '#fbf3e8', ang=86, inside=tor)
    for sd in (-1, 1): s.fill(poly((CX + sd * 20, 58), (CX + sd * 50, 76), (CX + sd * 40, 104), (CX + sd * 30, 100)), light('#5a7fa8', .2), rough=.6); s.line([(CX + sd * 37, 100), (CX + sd * 41, low - 8)], 3, '#e8b45a')
def flowers(s, pose, z):
    if z == 0: return
    y = 226 if pose != 'stand' else 236
    for a in (-14, 0, 12): s.line([(CX, y + 72), (CX + a, y + 24)], 5, '#4f7a45')
    for dx, dy, col, r in ((-30, 14, '#5f8a4e', 14), (30, 12, '#5f8a4e', 14), (0, -14, '#5f8a4e', 13), (-20, 2, '#f08a96', 16), (18, 0, '#fff2df', 16), (0, 16, '#e8523f', 17), (-34, 26, '#fff2df', 13), (33, 26, '#f08a96', 14), (0, -6, '#f6c453', 11)): s.fill(oval(CX + dx, y + dy, r, r * .9), col, ang=dx * 3, rough=.8); s.dry(oval(CX + dx + 3, y + dy + 4, r * .5, r * .4), dark(col, .4), much=.7, soft=3)
    for sd in (-1, 1): hand(s, CX + sd * 11, y + 62, C['hana']['skin'], sd * 30, sd)
def veil(s, x, y, d, t):
    painted(s, blob((x - 60 - d * .3, y + 6), (x - 62, y - 44), (x - 26, y - 80), (x + 16, y - 80), (x + 54, y - 52), (x + 58, y - 4), (x + 48 + d * .3, y - 30), (x + 14 + d * 1.2, y - 52), (x - 30 + d * .4, y - 36)), '#1f1a24', 60)
    for i in range(6): a = -1.15 + i * .46; s.fill(oval(x + math.sin(a) * 58, y - 26 - math.cos(a) * 50, 10, 9), ('#fff2df', '#f08a96', '#fff2df')[i % 3], rough=.5); s.fill(oval(x + math.sin(a) * 58, y - 26 - math.cos(a) * 50, 3, 3), '#f6c453', rough=.2)
who('hana', skin='#f0c8a0', hair='#1f1a24', coat='#5a7fa8', skirt='#fbf3e8', legs='#f0c8a0', bare=1, shoe='#c8402f', sh=56, hip=56, hem=612, wear=hana_wear, hold=flowers, standhold=1, reach=24, aw=38,
    back=lambda s, x, y, d, t: (s.fill(blob((x - 50 - d, y - 60), (x + 44 - d, y - 60), (x + 70 - d, y + 60), (x + 74 - d, y + 124), (x - 78 - d, y + 124), (x - 74 - d, y + 40)), '#fdf8f0', ang=86, a=.9), s.dry(box(x - 70, y, x + 70, y + 124), '#b9b6cc', ang=86, much=.42), painted(s, blob((x - 62 - d * .4, y - 40), (x + 56, y - 40), (x + 58 - d, y + 40), (x + 40 - d, y + 62), (x - 48 - d * .4, y + 62), (x - 66 - d * .4, y + 30)), '#1f1a24')), over=veil, eye=5.6, nose=(19, 9), lip='#c03a3a', gap=22, bw=5, rx=54, ry=64)

# Kaspar: postman, green uniform, long face, big ears, satchel
def kaspar_wear(s, tor, low, pose):
    lapels(s, '#4f7355', '#f3e8d2', '#d9a02f', 140); front(s, tor, low, '#4f7355'); buttons(s, CX, 160, 250, 3, '#e6b23c'); s.line([(CX + 50, 74), (CX - 6, 170), (CX - 46, 240)], 11, '#7b4a2b')
def satchel(s, pose, z):
    if z == 0: return
    y = 246; e = poly((CX - 26, y - 14), (CX + 14, y - 24), (CX + 24, y + 16), (CX - 20, y + 20)); s.fill(e, '#f7ecd4', rough=.5); s.line([(CX - 24, y - 13), (CX, y + 2), (CX + 13, y - 22)], 2.5, '#c0a888'); s.fill(poly((CX + 4, y - 12), (CX + 40, y - 14), (CX + 36, y + 16), (CX + 6, y + 14)), '#e8d3b0', rough=.5)
    b = box(CX - 48, y + 4, CX + 46, y + 60, 9); painted(s, b, '#8f5a33', 5); s.fill(blob((CX - 50, y + 2), (CX + 48, y + 2), (CX + 44, y + 30), (CX, y + 40), (CX - 46, y + 30)), '#a96c3e', ang=5); s.fill(box(CX - 7, y + 30, CX + 7, y + 46, 2), '#e6b23c', rough=.3)
    for sd in (-1, 1): hand(s, CX + sd * 47, y + 26, C['kaspar']['skin'], sd * 8, sd)
who('kaspar', skin='#dca07a', hair='#6b6460', coat='#4f7355', legs='#3d5544', shoe='#7b4a2b', sh=60, hip=54, wear=kaspar_wear, hold=satchel, standhold=1, reach=50, aw=38, long=400,
    back=hairback('#6b6460', lambda x, y, d, t: [blob((x - 52 - d * .3, y - 40), (x + 50, y - 40), (x + 52 - d, y + 6), (x - 54 - d * .3, y + 12))]), over=cap('#4f7355', '#2f4a38', '#d9a02f'), rx=49, ry=77, jaw=.7, nose=(33, 13), bw=6, cheek='#d0583c')

# Nadia: mechanic, forty, teal overalls, rolled striped sleeves, headscarf, spanner
def nadia_wear(s, tor, low, pose):
    s.fill(blob((CX - 62, 60), (CX + 62, 60), (CX + 72, 150), (CX + 40, 128), (CX - 40, 128), (CX - 72, 150)), '#f3e6cc', ang=5, inside=tor)
    for i in range(4): s.line([(CX - 70, 78 + i * 15), (CX, 84 + i * 15), (CX + 70, 78 + i * 15)], 5, '#c8573a')
    s.fill(box(CX - 40, 126, CX + 40, 210, 6), '#2f7f86', ang=84, inside=tor); s.line([(CX - 34, 132), (CX - 40, 66)], 13, '#2f7f86'); s.line([(CX + 34, 132), (CX + 40, 66)], 13, '#2f7f86'); buttons(s, CX - 34, 136, 136, 1, '#e6b23c', 6); buttons(s, CX + 34, 136, 136, 1, '#e6b23c', 6); s.fill(box(CX - 22, 154, CX + 22, 190, 4), dark('#2f7f86', .2), rough=.6)
def spanner(s, pose, z):
    if z == 0: return
    y = 280; s.line([(CX - 48, y + 14), (CX + 46, y - 10)], 13, '#98a0a6'); s.line([(CX - 40, y + 9), (CX + 36, y - 10)], 4, '#e8ebe6')
    for sd in (-1, 1): p = cut(oval(CX + sd * 56, y - sd * 13, 19, 18), poly((CX + sd * 58, y - sd * 14 - 7), (CX + sd * 86, y - sd * 20 - 9), (CX + sd * 86, y - sd * 20 + 9), (CX + sd * 58, y - sd * 14 + 7))); s.fill(p, '#98a0a6', rough=.4)
    for sd in (-1, 1): hand(s, CX + sd * 24, y - sd * 4, C['nadia']['skin'], sd * 40, sd)
def nadia_over(s, x, y, d, t):
    painted(s, blob((x - 58, y - 18), (x - 40 + d * .4, y - 44), (x + d, y - 46), (x + 46 + d * .3, y - 40), (x + 58, y - 14), (x + 60, y - 48), (x, y - 72), (x - 62, y - 50)), '#4a2a1c', 30)
    painted(s, blob((x - 62, y - 42), (x - 54, y - 80), (x, y - 96), (x + 52, y - 82), (x + 62, y - 44), (x, y - 56)), '#d8482f', 8)
    for i in range(6): s.fill(oval(x - 46 + i * 18, y - 66 - 12 * math.sin((i + .5) / 6 * math.pi) + (i % 2) * 12, 4, 4), '#fbeed2', rough=.3)
    s.fill(blob((x - 2, y - 92), (x - 28, y - 116), (x - 34, y - 98)), '#d8482f'); s.fill(blob((x + 2, y - 92), (x + 28, y - 118), (x + 34, y - 98)), '#d8482f'); s.dry(oval(x + d + 26, y + 30, 8, 4, 30), '#4a4650', much=.8, soft=3)
who('nadia', skin='#d99b72', hair='#4a2a1c', coat='#2f7f86', sleeve='#e9d6b8', legs='#2f7f86', shoe='#6b3a22', sh=65, hip=62, wear=nadia_wear, hold=spanner, standhold=1, reach=26, long=350,
    back=hairback('#4a2a1c', lambda x, y, d, t: [blob((x - 60 - d * .4, y - 40), (x + 56, y - 40), (x + 58 - d, y + 26), (x - 62 - d * .4, y + 34))]), over=nadia_over, nose=(22, 11), gap=22, bw=6, mouth=16)

# Ivo and Milan: brothers in the same jumper, different colours; Ivo beard and oar, Milan bare chin, harmonica and folded sail
def fisher(col):
    def f(s, tor, low, pose):
        s.fill(blob((CX - 32, 52), (CX, 60), (CX + 32, 52), (CX + 34, 84), (CX, 94), (CX - 34, 84)), light(col, .12), ang=88)
        for r in range(5):
            for i in range(-5, 6): s.fill(stroke([(CX + i * 17 - 5, 128 + r * 30), (CX + i * 17, 136 + r * 30), (CX + i * 17 + 5, 128 + r * 30)], 3.2), light(col, .4), rough=.4, a=.8, inside=box(CX - 60, 100, CX + 60, 280))
    return f
def oar(s, pose, z):
    if z != 1: return
    p = [(CX + 88, 30), (CX - 34, 330)] if pose != 'stand' else [(CX + 86, 60), (CX - 20, 340)]
    s.line(p, 12, '#b98350', soft=False); x, y = p[0]; b = blob((x - 9, y + 22), (x - 4, y - 24), (x + 18, y - 30), (x + 26, y - 14), (x + 6, y + 30)); painted(s, b, '#d8573a', 66)
    for sd, k in ((-1, .82), (1, .52)): hand(s, x + (p[1][0] - x) * k, y + (p[1][1] - y) * k, C['ivo']['skin'], sd * 30, sd)
def beard(col):
    def f(s, x, y, d, t):
        p = cut(blob((x - 60 + d * .1, y - 4), (x - 44 + d, y + 22), (x + d + 2, y + 24), (x + 46 + d * .9, y + 22), (x + 60, y - 4), (x + 54 + d * .2, y + 52), (x + d * .7, y + 90), (x - 48, y + 54)), oval(x + d + 3, y + 42, 17, 9)); painted(s, p, col, 84)
    return f
def beanie(col):
    def f(s, x, y, d, t):
        painted(s, blob((x - 60, y - 34), (x - 56, y - 78), (x - 14, y - 104), (x + 22, y - 104), (x + 56, y - 76), (x + 60, y - 34), (x, y - 40)), col, 84); painted(s, blob((x - 64, y - 48), (x, y - 58), (x + 64, y - 48), (x + 63, y - 26), (x, y - 36), (x - 63, y - 26)), light(col, .16), 88)
    return f
who('ivo', skin='#d9956e', hair='#b9552b', coat='#2f5f8a', legs='#4a4238', shoe='#2b2a33', sh=72, hip=64, wear=fisher('#2f5f8a'), hold=oar, standhold=1, reach=20, aw=46, long=400,
    back=hairback('#a94a26', lambda x, y, d, t: [blob((x - 60 - d * .3, y - 30), (x + 56, y - 30), (x + 58 - d, y + 20), (x - 62 - d * .3, y + 26))]), front=beard('#b9552b'), over=beanie('#23395b'), rx=59, ry=68, jaw=.95, nose=(25, 14), bw=8, stern=1, mouth=11)
def sail(s, pose, z):
    if z == 0: return
    y = 252; p = blob((CX - 58, y + 10), (CX - 20, y - 6), (CX + 40, y - 2), (CX + 60, y + 16), (CX + 50, y + 48), (CX - 50, y + 50)); painted(s, p, '#f1e7d2', 8); s.line([(CX - 50, y + 26), (CX, y + 20), (CX + 54, y + 26)], 3, '#b3a08c'); s.line([(CX - 18, y - 2), (CX - 14, y + 50)], 6, '#c8402f'); s.line([(CX + 24, y - 2), (CX + 26, y + 50)], 6, '#c8402f')
    for sd in (-1, 1): hand(s, CX + sd * 40, y + 6, C['milan']['skin'], sd * 15, sd)
who('milan', skin='#d9956e', hair='#b9552b', coat='#c65a35', legs='#4a4238', shoe='#2b2a33', sh=70, hip=62, wear=fisher('#c65a35'), hold=sail, standhold=1, reach=42, aw=46, long=400,
    back=hairback('#a94a26', lambda x, y, d, t: [blob((x - 62 - d * .3, y - 30), (x + 58, y - 30), (x + 58 - d, y + 24), (x - 64 - d * .3, y + 30))]), front=lambda s, x, y, d, t: s.fill(blob((x + d - 24, y + 36), (x + d + 3, y + 28), (x + d + 28, y + 36), (x + d + 22, y + 42), (x + d + 3, y + 36), (x + d - 20, y + 42)), '#b9552b'), over=beanie('#7a2f2a'), rx=59, ry=68, jaw=.95, nose=(25, 14), bw=8, stern=1, mouth=12)

# Vera: retired midwife, tiny round glasses, grey-blue cardigan, black bag, bun
def vera_wear(s, tor, low, pose):
    s.fill(poly((CX - 24, 60), (CX + 24, 60), (CX + 12, 150), (CX, 164), (CX - 12, 150)), '#f6ead8', rough=.6)
    for sd in (-1, 1): s.fill(poly((CX + sd * 20, 58), (CX + sd * 36, 62), (CX + sd * 16, 160), (CX + sd * 4, 168)), light('#8c8fb4', .25), rough=.6)
    front(s, tor, low, '#8c8fb4'); buttons(s, CX, 180, 270, 4, '#f6ead8', 5); s.fill(oval(CX - 40, 128, 9, 9), '#e8b45a', rough=.4)
vb = bag('#2e2a33', '#d8d8d4'); vb.who = 'vera'
def vera_over(s, x, y, d, t):
    painted(s, blob((x - 58 - d * .3, y - 8), (x - 60, y - 46), (x - 20, y - 78), (x + 18, y - 78), (x + 56, y - 48), (x + 58, y - 10), (x + 44 + d * .3, y - 36), (x + d, y - 54), (x - 42 + d * .2, y - 36)), '#b9b4bd', 60); painted(s, oval(x - 4 - d * .4, y - 90, 27, 22), '#b9b4bd', 20)
    for ex, q in ((x + d - 22, 1), (x + d + 25 - 5 * t, 1 - .15 * t)): p = cut(oval(ex, y + 3, 16 * q, 15), oval(ex, y + 3, 13 * q, 12)); s.fill(p, '#c69a3a', rough=.2)
    s.line([(x + d - 7, y + 1), (x + d + 9, y + 1)], 3, '#c69a3a')
who('vera', skin='#f0cdb2', hair='#b9b4bd', coat='#8c8fb4', skirt='#5a4a6b', legs='#cda08c', bare=1, shoe='#3a2e38', sh=54, hip=60, small=30, hem=535, wear=vera_wear, hold=vb, standhold=1, reach=30, aw=37,
    back=hairback('#aaa5b0', lambda x, y, d, t: [blob((x - 60 - d * .3, y - 40), (x + 56, y - 40), (x + 56 - d, y + 14), (x - 60 - d * .3, y + 18))]), over=vera_over, rx=55, ry=61, nose=(20, 10), bw=4)

# Leopold: the magician, top hat, purple cape, pointed moustache, empty glove
def leo_wear(s, tor, low, pose):
    lapels(s, '#5b3a7a', '#fbf1e2', None, 170); s.fill(poly((CX - 18, 78), (CX, 88), (CX - 18, 100)), '#d8342f', rough=.4); s.fill(poly((CX + 18, 78), (CX, 88), (CX + 18, 100)), '#d8342f', rough=.4)
    for sd in (-1, 1): s.fill(blob((CX + sd * 26, 58), (CX + sd * 70, 84), (CX + sd * 84, 180), (CX + sd * 90, low), (CX + sd * 66, low), (CX + sd * 58, 160)), '#3a2352', ang=84)
    buttons(s, CX, 188, 262, 3, '#f6c453', 5)
def cards(s, pose, z):
    if z == 0: return
    y = 246
    for i, a in enumerate((-32, -12, 10, 30)):
        x0 = CX + a * 1.1; s.put(0, 0); p = box(-17, -26, 17, 26, 4); m = skia.Matrix().setRotate(a); m.postTranslate(x0, y + abs(a) * .3); p.transform(m); s.fill(p, '#fdf5e4', rough=.4); s.fill(oval(x0 + a * .1, y - 4 + abs(a) * .3, 6, 7), ('#d8342f', '#2b2236')[i % 2], rough=.4)
    for sd in (-1, 1): hand(s, CX + sd * 18, y + 32, '#fdf8ee', sd * 30, sd)
def tophat(s, x, y, d, t):
    painted(s, blob((x - 56 - d * .3, y - 10), (x - 58, y - 50), (x, y - 62), (x + 56, y - 50), (x + 56, y - 14), (x + 46 + d * .3, y - 40), (x + d, y - 48), (x - 44, y - 40)), '#231c2b'); painted(s, blob((x - 82, y - 58), (x, y - 52), (x + 82, y - 60), (x + 74, y - 42), (x, y - 36), (x - 74, y - 40)), '#2e2440', 4)
    p = blob((x - 48, y - 50), (x - 54, y - 126), (x, y - 132), (x + 54, y - 126), (x + 48, y - 50), (x, y - 44)); painted(s, p, '#2e2440', 86); s.fill(blob((x - 49, y - 72), (x, y - 64), (x + 50, y - 73), (x + 49, y - 54), (x, y - 46), (x - 48, y - 53)), '#d8342f', ang=4)
def leo_front(s, x, y, d, t):
    mx, my = x + d + 4 + t * 3, y + 34; s.fill(blob((mx, my - 2), (mx + 14, my - 3), (mx + 30, my - 1), (mx + 42 - 6 * t, my - 16), (mx + 34 - 3 * t, my + 5), (mx + 12, my + 6), (mx, my + 4), (mx - 12, my + 6), (mx - 34, my + 5), (mx - 44, my - 16), (mx - 30, my - 1), (mx - 14, my - 3)), '#231c2b', rough=.4)
who('leopold', skin='#e7b896', hair='#231c2b', coat='#5b3a7a', legs='#2e2440', shoe='#1f1a24', sh=62, hip=54, wear=leo_wear, hold=cards, standhold=1, reach=30, aw=40, long=410, cuff='#fdf8ee',
    back=hairback('#231c2b', lambda x, y, d, t: [blob((x - 56 - d * .3, y - 40), (x + 54, y - 40), (x + 54 - d, y + 14), (x - 58 - d * .3, y + 18))]), front=leo_front, over=tophat, rx=51, ry=72, jaw=.68, nose=(30, 10), bw=5, mouth=10, ky=1)

# Petra: seventeen, big orange headphones, green parka, teal hair, guitar case
def petra_wear(s, tor, low, pose):
    s.fill(poly((CX - 26, 62), (CX + 26, 62), (CX + 22, 200), (CX - 22, 200)), '#f4d9c4', rough=.6, inside=tor)
    for i in range(3): s.line([(CX - 26, 112 + i * 24), (CX + 26, 112 + i * 24)], 8, '#3f3550')
    for sd in (-1, 1): s.fill(poly((CX + sd * 22, 56), (CX + sd * 52, 70), (CX + sd * 48, 100), (CX + sd * 24, 130)), '#cdbb96', rough=1.2); s.line([(CX + sd * 24, 110), (CX + sd * 25, low - 6)], 4, dark('#6d7f4a', .45))
def guitar(s, pose, z):
    if z == 0: return
    y = 270; b = join(oval(CX - 26, y + 14, 45, 35), oval(CX + 20, y + 4, 34, 28)); painted(s, b, '#cf7b34', 10); s.fill(oval(CX + 2, y + 9, 13, 12), '#3d2620', rough=.4); s.line([(CX + 40, y - 2), (CX + 128, y - 42)], 14, '#6b3a22', soft=False); s.fill(poly((CX + 120, y - 50), (CX + 146, y - 62), (CX + 152, y - 46), (CX + 128, y - 34)), '#4a2a1c', rough=.4)
    for k in (-2.5, 2.5): s.line([(CX - 34, y + 22 + k), (CX + 128, y - 43 + k)], 1.6, '#f7ecd4', soft=False)
    hand(s, CX + 4, y - 4, C['petra']['skin'], -20, -1); hand(s, CX + 78, y - 16, C['petra']['skin'], 30, 1)
def petra_over(s, x, y, d, t):
    painted(s, blob((x - 62 - d * .3, y + 24), (x - 64, y - 44), (x - 26, y - 82), (x + 20, y - 82), (x + 60, y - 48), (x + 62, y + 20), (x + 46 + d * .3, y - 16), (x + 36 + d, y - 34), (x - 20 + d, y - 22), (x - 42 + d * .3, y - 8)), '#2f8f8a', 70)
    s.line([(x - 58, y - 12), (x - 56, y - 66), (x, y - 96), (x + 56, y - 66), (x + 58, y - 12)], 9, '#3f3550')
    for sd in ((-1, 1) if not t else (-1,)): ex = x + sd * 62 + (t * 14); painted(s, oval(ex, y + 6, 15, 24), '#ee7a2e', 80); s.fill(oval(ex, y + 6, 7, 13), '#3f3550', rough=.4)
who('petra', skin='#e8b48c', hair='#2f8f8a', coat='#6d7f4a', legs='#3f4f70', shoe='#f0e6d6', sh=58, hip=54, wear=petra_wear, hold=guitar, standhold=1, reach=60, aw=42, long=400, elbow=14,
    back=hairback('#267a76', lambda x, y, d, t: [blob((x - 64 - d * .4, y - 40), (x + 60, y - 40), (x + 64 - d, y + 40), (x + 46 - d, y + 70), (x - 52 - d * .4, y + 70), (x - 68 - d * .4, y + 34))]), over=petra_over, rx=53, ry=62, eye=5.8, nose=(18, 9), gap=22)

# Lukas: young inspector, stiff grey suit, side parting, square glasses, clipboard
def lukas_wear(s, tor, low, pose):
    lapels(s, '#8f8a94', '#fdf6ea', '#3f7f6e', 150); front(s, tor, low, '#8f8a94'); buttons(s, CX, 176, 220, 2, '#4a4650'); s.fill(poly((CX + 32, 130), (CX + 56, 126), (CX + 56, 138), (CX + 34, 142)), '#fdf6ea', rough=.4); s.line([(CX + 40, 112), (CX + 42, 138)], 4, '#d8342f')
def clip(s, pose, z):
    if z == 0: return
    y = 232; p = poly((CX - 40, y), (CX + 40, y), (CX + 46, y + 78), (CX - 46, y + 78)); painted(s, p, '#8f5a33', 5); s.fill(poly((CX - 33, y + 8), (CX + 33, y + 8), (CX + 38, y + 72), (CX - 38, y + 72)), '#fdf6ea', rough=.4)
    for i in range(4): s.fill(box(CX - 27, y + 18 + i * 13, CX - 18, y + 26 + i * 13, 1), '#c9bfae', rough=.2); s.line([(CX - 11, y + 22 + i * 13), (CX + 26, y + 22 + i * 13)], 2.5, '#a89c94')
    s.fill(box(CX - 14, y - 7, CX + 14, y + 7, 3), '#98a0a6', rough=.3)
    for sd in (-1, 1): hand(s, CX + sd * 45, y + 52, C['lukas']['skin'], sd * 10, sd)
def lukas_over(s, x, y, d, t):
    painted(s, blob((x - 56 - d * .3, y - 4), (x - 60, y - 50), (x - 30, y - 82), (x + 20, y - 86), (x + 56, y - 56), (x + 56, y - 8), (x + 46 + d * .3, y - 38), (x - 20 + d, y - 60), (x - 34 + d * .5, y - 34)), '#c79a52', 20)
    for ex, q in ((x + d - 22, 1), (x + d + 25 - 5 * t, 1 - .15 * t)): s.fill(cut(box(ex - 17 * q, y - 11, ex + 17 * q, y + 16, 5), box(ex - 13.5 * q, y - 7.5, ex + 13.5 * q, y + 12.5, 4)), '#2b2236', rough=.2)
    s.line([(x + d - 6, y + 1), (x + d + 9, y + 1)], 3.4, '#2b2236')
who('lukas', skin='#f2caa8', hair='#c79a52', coat='#8f8a94', legs='#6f6a76', shoe='#2b2a33', sh=60, hip=54, wear=lukas_wear, hold=clip, standhold=1, reach=48, aw=39, long=400, cuff='#fdf6ea',
    back=hairback('#b3863f', lambda x, y, d, t: [blob((x - 54 - d * .3, y - 40), (x + 52, y - 40), (x + 50 - d, y + 6), (x - 54 - d * .3, y + 10))]), over=lukas_over, rx=52, ry=70, jaw=.74, nose=(25, 9), bw=5)

# Josef: eighty, big white beard, old driver's coat of the same navy, cap faded by the sun
def josef_wear(s, tor, low, pose):
    lapels(s, '#6d83a3', '#f3e8d2', '#d8573a', 140); front(s, tor, low, '#6d83a3'); buttons(s, CX - 14, 170, 262, 3, '#e6b23c', 5.5); buttons(s, CX + 14, 170, 262, 3, '#e6b23c', 5.5)
who('josef', skin='#d08f68', hair='#f4efe6', coat='#6d83a3', legs='#5a6478', shoe='#4a3a34', sh=70, hip=66, wear=josef_wear, reach=36, aw=44, long=430,
    back=hairback('#eae4da', lambda x, y, d, t: [blob((x - 62 - d * .3, y - 30), (x + 58, y - 30), (x + 60 - d, y + 30), (x - 64 - d * .3, y + 36))]), front=beard('#f4efe6'), over=cap('#7f95b3', '#c06a55', '#e6b23c'), rx=59, ry=67, nose=(27, 15), bw=8, mouth=11)

# Felix, the groom: loosened bow tie, bicycle clips, flower
def felix_wear(s, tor, low, pose):
    lapels(s, '#3f4f8a', '#fdf6ea', None, 170); s.line([(CX - 12, 76), (CX - 16, 128)], 7, '#e8622c'); s.line([(CX + 12, 76), (CX + 18, 120)], 7, '#e8622c'); s.fill(oval(CX + 42, 118, 11, 10), '#f08a96', rough=.6); front(s, tor, low, '#3f4f8a')
who('felix', skin='#8f5a3c', hair='#1f1a24', coat='#3f4f8a', legs='#3f4f8a', shoe='#f0e6d6', sh=64, hip=54, wear=felix_wear, reach=36, long=390,
    back=hairback('#1f1a24', lambda x, y, d, t: [blob((x - 56 - d * .3, y - 40), (x + 54, y - 40), (x + 54 - d, y + 6), (x - 56 - d * .3, y + 10))]), over=lambda s, x, y, d, t: [painted(s, blob((x - 58, y - 16), (x - 64, y - 60), (x - 30, y - 96), (x + 26, y - 98), (x + 62, y - 62), (x + 56, y - 16), (x + 46 + d * .3, y - 42), (x + d, y - 50), (x - 44, y - 40)), '#1f1a24', 40)], rx=54, ry=66, nose=(22, 14), lip='#5b2a2a', cheek='#c05038')

# You, the driver: seen at the wheel; short brown hair, mustard jacket, blue cap
def you_wear(s, tor, low, pose):
    lapels(s, '#d9822b', '#f3e8d2', None, 130); front(s, tor, low, '#d9822b')
def steer(s, pose, z):
    if pose == 'stand': return
    if z == 0: s.line([(CX + 66, 340), (CX + 86, 226)], 11, '#5b4038', soft=False); return
    s.fill(cut(oval(CX + 82, 216, 17, 52, 14), oval(CX + 82, 216, 8, 42, 14)), '#2b2733', rough=.6)
    for sd in (-1, 1): hand(s, CX + 82 + 9 * sd, 220 - 26 * sd, C['you']['skin'], 40, sd)
who('you', skin='#c98a62', hair='#5b3423', coat='#d9822b', legs='#3d4a66', shoe='#6b3a22', sh=62, hip=58, wear=you_wear, hold=steer, drives=1, long=390,
    back=hairback('#5b3423', lambda x, y, d, t: [blob((x - 60 - d * .3, y - 40), (x + 56, y - 40), (x + 58 - d, y + 30), (x - 62 - d * .3, y + 36))]), over=lambda s, x, y, d, t: [painted(s, blob((x - 60 - d * .3, y + 4), (x - 62, y - 40), (x, y - 62), (x + 58, y - 40), (x + 58, y - 2), (x + 46 + d * .3, y - 30), (x + d, y - 42), (x - 44 + d * .3, y - 28)), '#5b3423', 60), cap('#3f6f9a', '#f0e2c4', '#e6b23c')(s, x, y, d, t)], rx=54, ry=63, nose=(20, 11), gap=22)


def goat(pose, mood):
    """Duchess sits on the bench like a lady, hoofs in her lap."""
    s = Sheet(W, STAND if pose == 'stand' else SIT)
    wh, sh = '#f1e9dc', '#a79aa8'
    if pose == 'stand':
        s.put(0, 140)
        for x, c in ((110, 1), (232, 1), (132, 0), (252, 0)): l = stroke([(x, 300), (x - 3, 390), (x, 486)], 34, 18); s.fill(l, dark(wh, .22) if c else wh, ang=88); s.fill(box(x - 12, 484, x + 12, 506, 4), '#4a3a34', rough=.5)
        b = blob((84, 220), (180, 190), (262, 206), (292, 260), (270, 330), (180, 348), (92, 326), (72, 270)); painted(s, b, wh, 12)
        s.dry(oval(180, 335, 100, 22), sh, ang=6, much=.6, inside=b); s.fill(stroke([(76, 236), (50, 210), (56, 190)], 20, 10), wh)
        s.fill(stroke([(262, 250), (286, 180), (296, 130)], 74, 54), wh, ang=70); s.fill(stroke([(256, 180), (300, 190), (322, 172)], 12), '#c8402f'); s.fill(blob((288, 186), (308, 186), (312, 212), (284, 212)), '#e6b23c'); s.fill(box(312, 190, 340, 222, 3), '#f7ecd4', rough=.4)
        s.put(); return s
    for sd in (-1, 1): l = stroke([(CX + sd * 38, 330), (CX + sd * 34, 440)], 40, 24); s.fill(l, wh, ang=88); s.dry(moved(l, 10, 0), sh, ang=88, much=.6, soft=6, inside=l); s.fill(blob((CX + sd * 34 - 18, 470), (CX + sd * 34 - 12, 438), (CX + sd * 34 + 12, 438), (CX + sd * 34 + 18, 470)), '#4a3a34', rough=.5)
    b = blob((CX - 26, 60), (CX - 52, 130), (CX - 78, 240), (CX - 74, 330), (CX, 362), (CX + 74, 330), (CX + 78, 240), (CX + 52, 130), (CX + 26, 60)); painted(s, b, wh, 80); s.dry(oval(CX + 6, 330, 80, 30), sh, ang=6, much=.55, inside=b)
    for i in range(5): s.line([(CX - 26 + i * 13, 170 + (i % 2) * 14), (CX - 24 + i * 13, 200 + (i % 2) * 14)], 6, dark(wh, .14), 2)
    for sd in (-1, 1): l = stroke([(CX + sd * 48, 150), (CX + sd * 54, 220), (CX + sd * 22, 284)], 34, 20); s.fill(l, dark(wh, .06), ang=84); s.dry(moved(l, 8, 4), sh, ang=84, much=.6, soft=5, inside=l); s.fill(blob((CX + sd * 22 - 13, 306), (CX + sd * 22 - 9, 278), (CX + sd * 22 + 9, 278), (CX + sd * 22 + 13, 306)), '#4a3a34', rough=.5)
    s.fill(blob((CX - 38, 78), (CX, 96), (CX + 38, 78), (CX + 40, 96), (CX, 114), (CX - 40, 96)), '#c8402f', ang=5); s.fill(blob((CX - 11, 108), (CX + 11, 108), (CX + 16, 136), (CX - 16, 136)), '#e6b23c'); s.fill(box(CX + 26, 104, CX + 60, 144, 3), '#f7ecd4', rough=.4); s.line([(CX + 32, 116), (CX + 54, 116)], 3, '#c8402f'); s.line([(CX + 32, 126), (CX + 50, 126)], 3, '#c0a888')
    return s


def goathead(turn, mood):
    s = Sheet(HW, HH)
    wh, sh, x, y, t = '#f1e9dc', '#a79aa8', 120, 140, turn
    d = 20 * t
    s.fill(stroke([(x, 250), (x + d * .2, 170)], 66, 60), wh, ang=88); s.dry(box(x + 6, 180, x + 36, 262), sh, ang=88, much=.55)
    for sd in (-1, 1): h = stroke([(x + sd * 16 + d * .3, y - 48), (x + sd * 30 - d * .2, y - 86), (x + sd * 48 - d, y - 112)], 20, 7); s.fill(h, '#8a7460', ang=60); s.dry(moved(h, -3, 0), '#d8c4a8', ang=60, much=.5, soft=3, inside=h)
    for sd in (-1, 1): e = blob((x + sd * 34 + d * .2, y - 34), (x + sd * 84 - d * .4, y - 26), (x + sd * 100 - d * .5, y - 4), (x + sd * 62, y - 6)); s.fill(e, dark(wh, .1), ang=15 * sd); s.dry(moved(e, 0, 5), '#e0957f', much=.6, soft=5, inside=e)
    f = blob((x - 42, y - 44), (x + d * .3, y - 64), (x + 42, y - 44), (x + 44 + d * .5, y - 8), (x + 32 + d * 1.6, y + 48), (x + d * 1.9, y + 66), (x - 32 + d * 1.6, y + 48), (x - 44 + d * .3, y - 8)); painted(s, f, wh, 82)
    m = oval(x + d * 1.8, y + 42, 30, 23); s.fill(m, '#e9c9b4', rough=.7)
    for sd in (-1, 1):
        ex, ey = x + sd * 28 + d * .7, y - 12
        if mood in ('blink', 'glad'): s.line([(ex - 9, ey + (3 if mood == 'glad' else 0)), (ex, ey - 4 if mood == 'glad' else ey + 4), (ex + 9, ey + (3 if mood == 'glad' else 0))], 4, INK)
        else: s.fill(oval(ex, ey, 10, 9 if mood != 'wow' else 12), '#e8b93c', rough=.3); s.fill(box(ex - 7, ey - 2.6, ex + 7, ey + 2.6, 2), INK, rough=0)
        s.fill(oval(x + d * 1.9 + sd * 11, y + 34, 3.6, 2.6, sd * 25), '#6d3a3a', rough=.2)
        if mood == 'sad': s.line([(ex - 10, ey - 13 + 3 * (sd < 0)), (ex + 10, ey - 13 + 3 * (sd > 0))], 4, dark(wh, .4))
    mx, my = x + d * 1.9, y + 50
    if mood in ('talk', 'wow'): s.fill(oval(mx + 2, my + 4, 12, 9), '#6d2430', rough=.4); s.fill(box(mx - 5, my - 3, mx + 7, my + 2), '#fff4e2', rough=.2)
    else: s.line([(mx - 16, my - (2 if mood != 'sad' else -3)), (mx, my + 4 - (4 if mood == 'sad' else 0)), (mx + 17, my - (4 if mood != 'sad' else -3))], 3.4, '#6d3a3a')
    b = blob((x + d * 1.7 - 13, y + 62), (x + d * 1.7 + 13, y + 62), (x + d * 1.6 + 5, y + 104), (x + d * 1.6 - 3, y + 100)); s.fill(b, dark(wh, .1), ang=88)
    s.fill(blob((x - 16, y - 60), (x + 16, y - 60), (x + 12 + d, y - 28), (x + d, y - 38), (x - 10 + d, y - 28)), dark(wh, .08), ang=84)
    return s


NAMES = ['emil', 'ruth', 'sami', 'otto', 'ida', 'hana', 'kaspar', 'nadia', 'ivo', 'milan', 'vera', 'leopold', 'petra', 'goat', 'lukas', 'josef', 'felix', 'bruno', 'amira', 'pia', 'jun', 'bo', 'dora', 'yrsa', 'tilda', 'rico', 'nils', 'marta', 'viktor', 'you']


def rest():
    """The second chapter's people are kept in a file of their own, which needs everything above."""
    if 'bruno' not in C: import people2; C.update(people2.C)


def bodyof(n, pose): rest(); return goat(pose, 'calm') if n == 'goat' else body(C[n], pose)
def shin(n): rest(); return shinof(C[n])
def headof(n, turn, mood, neck=262): rest(); return goathead(turn, mood) if n == 'goat' else head(C[n], turn, mood, neck)


if __name__ == '__main__':
    import sys
    from PIL import Image
    from multiprocessing import Pool
    names = sys.argv[2].split(',') if len(sys.argv) > 2 else NAMES
    def one(n):
        im = Image.new('RGBA', (1080, 960), (232, 214, 190, 255))
        for i, (p, t, m) in enumerate((('sit', 0, 'calm'), ('up', 1, 'talk'), ('stand', 1, 'glad'))):
            b, h = bodyof(n, p).image(), headof(n, t, m).image()
            im.alpha_composite(b, (i * 360, 200)); im.alpha_composite(h, (i * 360 + CX - HX if not (n == 'goat' and p == 'stand') else i * 360 + 176, 200 + 62 - HY + 10 + (120 if n == 'goat' and p == 'stand' else 0)))
        return im
    with Pool(4) as p: ims = p.map(one, names) if False else [one(n) for n in names]
    c = min(3, len(ims)); r = -(-len(ims) // c)
    o = Image.new('RGB', (540 * c, 480 * r))
    for i, im in enumerate(ims): o.paste(im.convert('RGB').resize((540, 480), 3), (i % c * 540, i // c * 480))
    o.save(sys.argv[1], quality=88)
