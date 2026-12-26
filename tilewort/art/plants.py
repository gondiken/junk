"""The plants. Each is a picture sheet of eight parts: heart, first leaves, three rings of petals, the gold heart of full
bloom, a runner, and the whole flower as a small sign.

A plant on the board is its heart plus one ring for every neighbour of its own kind, so its size is the bloom itself."""
import sys
import numpy as np
from PIL import Image
from glaze import *

TAU = 2 * np.pi
# ring: count, inner radius, outer radius, width, fullest point, tip, light, deep, tip colour, veins, turn, bend
#   A ring may be followed by a leaf ring that lies under it.
def plant(leaf, heart, core, *rings):
    return dict(leaf=leaf, heart=heart, core=core, rings=rings)


G1, G2, G3 = ('#8fae4a', '#3f6a2a'), ('#a9b85a', '#5c7428'), ('#7fa862', '#2f6238')
T1, T2 = ('#6fb7a8', '#1f6a6c'), ('#8fb0b8', '#33566a')
AMBER, CREAM, ROSE, LIME = ('#ffcf52', '#b5520f'), ('#fff3d6', '#d9822b'), ('#ffd0b0', '#c9502e'), ('#f0f0a0', '#a89a24')
ICE, SKY, LILAC = ('#e9fbff', '#3d8fd0'), ('#d9f6ff', '#2c79b8'), ('#f1e6ff', '#7a5ac0')

PLANTS = {
    # Yours: cream, gold and blush.
    'marigold': plant(G1, 'seeds', AMBER,
        (8, .06, .40, .26, .66, 'round', '#fff0b8', '#f0a024', None, 1, 0, 0),
        (10, .16, .64, .34, .70, 'round', '#ffe79a', '#ee8f1c', '#fff3cf', 3, .3, 0),
        (12, .30, .92, .42, .74, 'notch', '#fff1c2', '#f2a531', '#fffbe8', 3, 0, 0)),
    'windlass': plant(G2, 'spiral', CREAM,
        (5, .04, .42, .34, .60, 'point', '#fffaf0', '#f3c48a', None, 1, 0, .25),
        (6, .12, .66, .44, .62, 'point', '#fffaf0', '#efb070', '#ffe3bd', 3, .3, .28),
        (8, .24, .95, .48, .64, 'point', '#fffbf2', '#efb87e', '#ffd9a6', 3, 0, .30)),
    'fivestar': plant(G1, 'dots', AMBER,
        (5, .04, .42, .36, .66, 'round', '#fff6dc', '#f4bd6a', None, 1, 0, 0),
        (5, .10, .68, .56, .66, 'round', '#ffe9b8', '#f09a3a', '#fff8e6', 3, .63, 0),
        (5, .20, .95, .86, .66, 'notch', '#fff8e4', '#f3b45c', '#ffe2a0', 5, 0, 0)),
    'thimble': plant(G3, 'rays', CREAM,
        (10, .06, .40, .15, .6, 'spoon', '#fff0a8', '#eda41a', None, 0, 0, 0),
        (14, .14, .66, .19, .7, 'spoon', '#fff8d8', '#f0b84a', None, 0, 0, 0),
        (18, .30, .94, .22, .74, 'spoon', '#fff3b0', '#eba01e', '#fffce8', 1, 0, 0)),
    'oxeye': plant(G1, 'seeds', ('#e8a13a', '#5c2410'),
        (9, .08, .40, .20, .6, 'point', '#ffffff', '#ead2a0', None, 1, 0, 0),
        (13, .16, .66, .22, .6, 'round', '#ffffff', '#ecd6a8', None, 2, 0, 0),
        (17, .28, .94, .26, .62, 'round', '#fffef8', '#ead0a0', None, 2, 0, 0)),
    'ruffle': plant(G3, 'dots', LIME,
        (5, .04, .42, .42, .74, 'frill', '#fff0dc', '#f0a87a', None, 1, 0, 0),
        (6, .12, .67, .56, .76, 'frill', '#ffe0c4', '#ee9060', '#fff6ea', 3, .3, 0),
        (7, .24, .93, .74, .78, 'frill', '#fff0dc', '#f2a878', '#fffaf0', 5, 0, 0)),
    'lantern': plant(G2, 'cross', AMBER,
        (4, .03, .42, .40, .5, 'point', '#ffe48a', '#e8921a', None, 1, 0, 0),
        (4, .08, .70, .62, .46, 'point', '#fff2c0', '#efab3a', None, 3, .785, 0),
        (8, .20, .96, .52, .5, 'point', '#ffe48a', '#e88c18', '#fff6d0', 3, 0, 0)),
    'swirl': plant(G1, 'spiral', ROSE,
        (6, .05, .40, .26, .6, 'round', '#ffe8dc', '#ef9f80', None, 1, 0, -.35),
        (9, .14, .66, .30, .64, 'round', '#fff2ea', '#f0a88c', '#ffd8c4', 2, 0, -.40),
        (12, .28, .92, .36, .66, 'round', '#ffe8dc', '#ee9a78', '#fff8f2', 2, 0, -.42)),
    'crownwort': plant(G3, 'rays', AMBER,
        (6, .06, .42, .26, .42, 'point', '#fff6d0', '#eeb23c', None, 1, 0, 0),
        (8, .12, .68, .34, .40, 'point', '#ffeaa0', '#e89a20', '#fffbe6', 1, 0, 0),
        (10, .22, .97, .42, .42, 'point', '#fffbe8', '#f0bc50', '#ffd860', 3, 0, 0)),
    'button': plant(G2, 'seeds', LIME,
        (6, .06, .38, .28, .7, 'round', '#ffffff', '#f3d2c0', None, 0, 0, 0),
        (12, .22, .62, .24, .74, 'round', '#ffd6c0', '#e8835c', None, 0, 0, 0),
        (18, .44, .90, .26, .76, 'round', '#ffffff', '#f3cdb8', None, 1, 0, 0)),
    'pinwheel': plant(G1, 'cross', CREAM,
        (6, .04, .42, .30, .7, 'notch', '#ffd84a', '#d97a10', None, 0, 0, .3),
        (8, .12, .68, .38, .72, 'notch', '#fff4d0', '#efb04a', '#ffd050', 1, 0, .3),
        (10, .24, .94, .46, .72, 'notch', '#ffdf70', '#e08a16', '#fff6d8', 3, 0, .3)),
    'moonrose': plant(G3, 'spiral', LIME,
        (5, .02, .40, .44, .7, 'round', '#fbf8d8', '#cfc06a', None, 1, 0, .1),
        (6, .08, .66, .60, .72, 'round', '#ffffee', '#d8ca7a', '#fbf4c0', 1, .4, .1),
        (7, .18, .92, .78, .74, 'round', '#fdfae0', '#d2c26a', '#ffffff', 3, .1, .1)),
    'fanwort': plant(G2, 'dots', ROSE,
        (7, .05, .42, .28, .8, 'notch', '#ffe0cc', '#e77c58', None, 1, 0, 0),
        (9, .12, .67, .40, .82, 'notch', '#fff2e6', '#f0a684', '#ffcdb0', 3, 0, 0),
        (11, .24, .93, .50, .84, 'notch', '#ffdcc8', '#e8805a', '#fff4ea', 5, 0, 0)),
    'needle': plant(G1, 'rays', LIME,
        (12, .06, .42, .12, .5, 'point', '#fffbe0', '#e8c050', None, 0, 0, 0),
        (18, .14, .68, .14, .5, 'point', '#fff3b8', '#e5a82c', None, 0, 0, 0),
        (26, .26, .97, .16, .5, 'point', '#fffdf0', '#efc65c', '#ffe070', 0, 0, 0)),
    'heartleaf': plant(G3, 'cross', ROSE,
        (3, .02, .42, .52, .74, 'notch', '#ffeee0', '#f0a07c', None, 1, 0, 0),
        (4, .08, .68, .64, .76, 'notch', '#fff8f0', '#f2b494', '#ffd6c0', 3, .5, 0),
        (6, .18, .94, .74, .78, 'notch', '#ffe8da', '#ec9068', '#fffaf4', 5, 0, 0)),
    'dovewing': plant(G2, 'seeds', CREAM,
        (6, .05, .42, .24, .4, 'point', '#ffffff', '#e8d4b0', None, 1, 0, .5),
        (8, .12, .68, .30, .42, 'point', '#ffffff', '#ecd2a4', '#fff0d0', 2, 0, .5),
        (11, .24, .92, .36, .44, 'point', '#ffffff', '#eacb98', '#fff4dc', 2, 0, .5)),
    'emberbell': plant(G1, 'dots', ('#fff0c0', '#e0701a'),
        (6, .05, .40, .30, .55, 'round', '#ffc04a', '#d8560e', None, 1, 0, 0),
        (6, .12, .67, .50, .58, 'round', '#ffd878', '#e4781a', '#fff0c8', 3, .52, 0),
        (12, .26, .94, .38, .60, 'point', '#ffc65a', '#dc6410', '#fff2d0', 2, 0, 0)),
    'lacecap': plant(G3, 'seeds', LIME,
        (12, .16, .40, .15, .72, 'round', '#ffffff', '#ecdcb4', None, 0, 0, 0),
        (16, .36, .67, .19, .72, 'round', '#fff6e0', '#ecc890', None, 0, 0, 0),
        (22, .58, .95, .22, .72, 'round', '#ffffff', '#ecdab0', None, 1, 0, 0)),
    'sunwheel': plant(G2, 'spiral', AMBER,
        (8, .06, .42, .22, .5, 'point', '#ffd23c', '#d06a0c', None, 0, 0, 0),
        (8, .14, .70, .40, .66, 'round', '#fff6d8', '#f0b650', None, 3, .39, 0),
        (16, .30, .97, .28, .52, 'point', '#ffdc58', '#dc7e12', '#fff2c0', 1, 0, 0)),
    'bridalmoss': plant(G1, 'cross', LIME,
        (4, .05, .42, .36, .7, 'spoon', '#fbffe8', '#c8cc78', None, 1, 0, 0),
        (8, .12, .68, .34, .74, 'spoon', '#fffff4', '#dcd890', None, 1, 0, 0),
        (12, .26, .95, .38, .78, 'spoon', '#fcffec', '#ccd080', '#ffffff', 3, 0, 0)),
    # Theirs: ice, sky and lilac, with sharper outlines.
    'frostcup': plant(T1, 'dots', ICE,
        (6, .05, .40, .30, .58, 'point', '#ffffff', '#9fd0f2', None, 1, 0, 0),
        (6, .12, .66, .46, .56, 'point', '#f2fbff', '#79b8ee', '#ffffff', 3, .52, 0),
        (12, .28, .95, .34, .60, 'point', '#ffffff', '#8cc6f2', '#dff3ff', 2, 0, 0)),
    'spindle': plant(T1, 'rays', SKY,
        (8, .06, .42, .16, .5, 'point', '#f4fdff', '#86c8ee', None, 0, 0, 0),
        (12, .14, .68, .20, .62, 'spoon', '#ffffff', '#7dbdf0', None, 1, 0, 0),
        (16, .30, .95, .24, .70, 'spoon', '#f7fdff', '#83bdf0', '#ffffff', 1, 0, 0)),
    'nightiris': plant(T2, 'cross', LILAC,
        (3, .02, .44, .44, .56, 'point', '#ffffff', '#b8a4ec', None, 3, .5, 0),
        (6, .10, .68, .42, .6, 'point', '#efe6ff', '#9a80e0', '#ffffff', 3, 0, 0),
        (9, .24, .96, .46, .6, 'point', '#ffffff', '#b09ae8', '#e4d8ff', 3, 0, 0)),
    'glassthistle': plant(T2, 'seeds', ICE,
        (10, .06, .42, .14, .44, 'point', '#e8fbff', '#74b4e0', None, 0, 0, 0),
        (16, .14, .68, .16, .46, 'point', '#ffffff', '#88c0ea', None, 0, 0, 0),
        (22, .28, .97, .20, .48, 'point', '#e4f6ff', '#6cacdf', '#ffffff', 1, 0, 0)),
    'snowsail': plant(T1, 'spiral', SKY,
        (5, .04, .42, .30, .5, 'point', '#ffffff', '#a8d4e8', None, 1, 0, -.4),
        (7, .12, .68, .38, .52, 'point', '#ffffff', '#8ec4e4', '#e4f8ff', 2, 0, -.4),
        (9, .24, .95, .46, .54, 'point', '#f8feff', '#98cbe6', '#ffffff', 3, 0, -.4)),
    'bluecandle': plant(T2, 'dots', LILAC,
        (4, .04, .42, .30, .4, 'point', '#e6ecff', '#8898e8', None, 1, 0, 0),
        (8, .12, .68, .28, .4, 'point', '#ffffff', '#a4b0f0', '#dfe6ff', 1, .39, 0),
        (8, .24, .97, .50, .42, 'point', '#eef2ff', '#8c9cea', '#ffffff', 3, 0, 0)),
    'hoarfern': plant(T1, 'rays', ICE,
        (6, .05, .42, .18, .5, 'point', '#ffffff', '#90d0dc', None, 1, 0, 0),
        (12, .12, .68, .18, .4, 'point', '#f0ffff', '#76c2d4', '#ffffff', 1, 0, 0),
        (12, .22, .97, .32, .38, 'point', '#ffffff', '#86cadc', '#dafaff', 3, 0, 0)),
    'inkcrown': plant(T2, 'cross', SKY,
        (6, .05, .42, .26, .62, 'point', '#d8e4f4', '#7088b0', None, 1, 0, 0),
        (8, .12, .68, .36, .6, 'point', '#ffffff', '#98acd0', '#dce8f8', 3, 0, 0),
        (14, .28, .97, .32, .56, 'point', '#e8f0fc', '#8098c4', '#ffffff', 1, 0, 0)),
}


def heart(m, kind, light, deep, r=.17, gold=False):
    a = np.linspace(0, TAU, 60, endpoint=False)
    disc = lambda cx, cy, q: np.column_stack([cx + q * np.cos(a), cy + q * np.sin(a)])
    clay = '#fff0b0' if gold else None
    m.region(disc(0, 0, r), light, deep, clay=clay)
    if kind == 'seeds':
        for i in range(1, 15):
            q = r * .82 * np.sqrt(i / 15)
            t = i * 2.39996
            m.region(disc(q * np.cos(t), q * np.sin(t), r * .13), deep, light, line=.008, clay=light)
    if kind == 'dots':
        for i in range(6):
            t = i * TAU / 6
            m.region(disc(r * .56 * np.cos(t), r * .56 * np.sin(t), r * .20), light, deep, line=.011, clay=clay)
        m.region(disc(0, 0, r * .24), light, deep, line=.012, clay=clay)
    if kind == 'spiral':
        t = np.linspace(0, 1, 90)
        q = r * .82 * t
        m.stroke(np.column_stack([q * np.cos(t * TAU * 1.8), q * np.sin(t * TAU * 1.8)]), .03, light, light, line=.014, clay=clay)
    if kind == 'rays':
        for i in range(9):
            m.region(turn(petal(r * .28, r * .9, r * .3, .6, 'point'), i * TAU / 9), light, deep, line=.009, clay=clay)
    if kind == 'cross':
        for i in range(4):
            m.region(turn(petal(r * .05, r * .92, r * .62, .6, 'round'), i * TAU / 4 + .4), light, deep, line=.011, clay=clay)


def ring(m, spec, reach=1.):
    n, r0, r1, w, full, tip, light, deep, ends, v, a0, bend = spec
    # Every petal opens from its root outwards; neighbours start a little apart, so the bloom unfolds like a fan.
    for i in list(range(0, n, 2)) + list(range(1, n, 2)):
        a = a0 + i * TAU / n
        t = np.clip((m.r - r0) / (r1 - r0), 0, 1) * .78 + .22 * ((i * 5 % n) / n)
        m.region(turn(petal(r0, r1, w, full, tip, bend), a), light, deep, tip=ends, time=t,
                 veins=[turn(q, a) for q in veins(r0, r1, w, v, bend)] if v else ())


def leaves(m, colours, n, r0, r1, w, a0):
    for i in range(n):
        a = a0 + i * TAU / n
        t = np.clip((m.r - r0) / (r1 - r0), 0, 1)
        mid = np.column_stack([np.linspace(r0, r0 + (r1 - r0) * .8, 10), np.zeros(10)])
        m.region(turn(petal(r0, r1, w, .5, 'point'), a), *colours, veins=[turn(mid, a)], time=t, vein=.9)


def sheet(name):
    p = PLANTS[name]
    parts = []
    m = Motif()
    heart(m, p['heart'], *p['core'])
    parts.append(m.bake())
    m = Motif()
    leaves(m, p['leaf'], 3, .06, .52, .26, TAU * .25)
    parts.append(m.bake())
    for k in range(3):
        m = Motif()
        n = p['rings'][k][0]
        if k == 2:
            leaves(m, p['leaf'], 6, .4, 1.0, .30, TAU / 12)
        ring(m, p['rings'][k])
        parts.append(m.bake())
    m = Motif(clay='#fff0b0')
    heart(m, p['heart'], '#ffe58c', '#b97a12', r=.21, gold=True)
    parts.append(m.bake())
    m = Motif()                                   # runner: a stem from the left edge to the right one, with leaves
    x = np.linspace(-1, 1, 70)
    y = .10 * np.sin((x + 1) * np.pi)
    t = (m.x + 1) / 2
    for sx, sy in ((-.45, 1), (.05, -1), (.5, 1)):
        i = int(np.argmin(abs(x - sx)))
        q = turn(petal(0, .42, .2, .5, 'point'), sy * .9) + [x[i], y[i]]
        m.region(q, *p['leaf'], time=np.clip(t * .8 + abs(m.y) * .5, 0, 1))
    m.stroke(np.column_stack([x, y]), .085, *p['leaf'], time=t)
    parts.append(m.bake())
    m = Motif(line=.034)
    ring(m, p['rings'][2])
    ring(m, p['rings'][0])
    heart(m, p['heart'], *p['core'])
    parts.append(m.bake())
    return [np.vstack([np.hstack([q[i] for q in parts[:4]]), np.hstack([q[i] for q in parts[4:]])]) for i in (0, 1)]


def shrink(p):
    return np.dstack([np.asarray(Image.fromarray(p[..., c]).resize((192, 192), Image.LANCZOS)) for c in range(4)])


if __name__ == '__main__':
    out = sys.argv[1]
    from multiprocessing import Pool
    names = sys.argv[2:] or list(PLANTS)
    signs = []
    with Pool(4) as pool:
        for name, (paint, clay) in zip(names, pool.map(sheet, names)):
            # Stored without premultiplying being undone: the game reads both files as raw channels.
            Image.fromarray(paint, 'RGBA').save(f'{out}/{name}.paint.png')
            Image.fromarray(clay, 'RGB').save(f'{out}/{name}.clay.png')
            signs.append((paint[256:, 768:], clay[256:, 768:]))
    if len(names) == len(PLANTS):
        # All flowers small on one sheet, for the map and the shelf.
        for i, kind in enumerate(('paint', 'clay')):
            big = np.zeros((5 * 192, 6 * 192, 4 - i), np.uint8)
            for k, pair in enumerate(signs):
                im = np.asarray(Image.fromarray(pair[i]).resize((192, 192), Image.LANCZOS)) if i else shrink(pair[i])
                big[k // 6 * 192:k // 6 * 192 + 192, k % 6 * 192:k % 6 * 192 + 192] = im
            Image.fromarray(big).save(f'{out}/blooms.{kind}.png')
