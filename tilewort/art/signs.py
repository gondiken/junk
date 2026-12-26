"""Rival gardeners, seeds and signs, in the same tube-lined clay as the plants."""
import sys
import numpy as np
from PIL import Image
from glaze import *

TAU = 2 * np.pi


def disc(cx, cy, r, ry=None, a=0):
    t = np.linspace(0, TAU, 64, endpoint=False)
    p = turn(np.column_stack([r * np.cos(t), (ry or r) * np.sin(t)]), a)
    return p + [cx, cy]


def flip(p):
    return np.array(p, float) * [-1, 1]


def leaf(x, y, l, w, a, full=.5):
    return turn(petal(0, l, w, full, 'point'), a) + [x, y]


def eye(m, x, y, r, iris='#e8a72c', look=(.12, -.05)):
    m.region(disc(x, y, r), iris, '#a8640f', line=.016)
    m.region(disc(x + look[0] * r, y + look[1] * r, r * .56), '#2a1a18', '#120a0c', line=0, flat=True)
    m.region(disc(x + look[0] * r - r * .2, y + look[1] * r - r * .24, r * .17), '#ffffff', '#ffffff', line=0, flat=True)


# ---- Gardeners ----------------------------------------------------------------------------------------------------

def snail(m):
    body, belly = ('#d9b98a', '#8a6236'), ('#efdcb4', '#b9935c')
    m.region(curve([(-.86, .62), (-.60, .50), (-.52, .10), (-.62, -.22), (-.44, -.42), (-.20, -.30), (-.16, .10), (-.05, .40), (.50, .46),
                    (.88, .60), (.60, .70), (-.40, .72), (-.86, .62)]), *body)
    m.region(curve([(-.70, .62), (-.45, .50), (.0, .56), (.62, .58), (.40, .66), (-.40, .67), (-.70, .62)]), *belly, line=.016)
    for sx, sy, ex, ey in ((-.52, -.34, -.74, -.72), (-.36, -.38, -.34, -.82)):
        x = np.linspace(0, 1, 14)
        m.stroke(np.column_stack([sx + (ex - sx) * x + .05 * np.sin(x * 3), sy + (ey - sy) * x]), lambda t: .075 - .02 * t, *body)
        eye(m, ex, ey, .095)
    m.region(disc(.20, .02, .56), '#5f8fc9', '#123a78')
    # the shell winds inwards, each turn in another glaze
    for i, (c1, c2) in enumerate((('#f2e6c8', '#c3a066'), ('#4d86c6', '#143f80'), ('#f0b04a', '#b0610f'), ('#3f74b8', '#10336c'), ('#fff1cc', '#d79b34'))):
        r = .46 - i * .092
        m.region(disc(.20 + .035 * i, .02 + .028 * i, r), c1, c2)
    for i in range(14):
        a = i * TAU / 14
        m.region(disc(.20 + .505 * np.cos(a), .02 + .505 * np.sin(a), .028), '#fff1cc', '#e8c36a', line=.008)
    m.region(disc(-.47, -.10, .05, .035), '#e58d6a', '#c65b3e', line=.01)


def toad(m):
    skin, light = ('#8f9a4b', '#4c5a22'), ('#e9dfb0', '#b6a463')
    m.region(curve([(-.88, .66), (-.80, .12), (-.52, -.12), (.52, -.12), (.80, .12), (.88, .66), (.40, .80), (-.40, .80), (-.88, .66)]), *skin)
    m.region(curve([(-.50, .72), (-.46, .30), (0, .16), (.46, .30), (.50, .72), (0, .80), (-.50, .72)]), *light)
    m.region(curve([(-.78, .02), (-.74, -.36), (-.40, -.52), (.40, -.52), (.74, -.36), (.78, .02), (.46, .24), (0, .30), (-.46, .24), (-.78, .02)]), *skin)
    for s in (-1, 1):
        m.region(disc(s * .46, -.50, .25), *skin)
        eye(m, s * .46, -.52, .165, '#f0b53c', (0, .05))
        m.region(disc(s * .13, -.20, .028), '#3a4218', '#20260c', line=.008)
        for x, y, r in ((.62, -.14, .05), (.70, .22, .06), (.60, .44, .045), (.30, -.42, .035)):
            m.region(disc(s * x, y, r), '#b9c26a', '#6c7a30', line=.012)
    m.stroke(curve([(-.62, -.02), (-.30, .10), (0, .12), (.30, .10), (.62, -.02)]), .03, '#3a4218', '#20260c', line=.010)
    for s in (-1, 1):
        for a in (-.5, 0, .5):
            m.region(leaf(s * .62, .70, .24, .10, (np.pi / 2) - s * a * .9 - s * .5 + .0), *skin)
    lily(m, 0, -.62, .30)


def lily(m, x, y, r):
    for a in (-1.2, 1.2, -.6, .6, 0):
        m.region(leaf(x, y + r * .4, r * 1.15, r * .52, -np.pi / 2 + a), '#fff4f4', '#e79bb0', line=.018)


def magpie(m):
    ink, white = ('#3c4d78', '#0d1430'), ('#fdf6e4', '#c9bfa4')
    m.region(curve([(.30, .30), (.62, .52), (.96, .92), (.70, .90), (.34, .72), (.12, .56), (.30, .30)]), '#2f8f8a', '#0c3f4c',
             veins=[curve([(.32, .46), (.60, .68), (.84, .88)])])
    m.region(curve([(-.40, -.20), (-.46, .30), (-.20, .72), (.22, .74), (.48, .40), (.40, -.04), (.10, -.30), (-.40, -.20)]), *white)
    m.region(curve([(-.50, -.06), (-.60, -.44), (-.36, -.76), (.02, -.76), (.24, -.46), (.24, -.12), (.02, .10), (-.30, .12), (-.50, -.06)]), *ink)
    m.region(curve([(.02, -.12), (.36, -.10), (.60, .20), (.62, .56), (.40, .56), (.14, .34), (.02, .10), (.02, -.12)]), *ink)
    for i in range(3):
        y = .10 + i * .14
        m.region(leaf(.14 + i * .05, y, .40 - i * .03, .13, .72), *(('#4aa39c', '#125062') if i % 2 else ('#f6efd8', '#b7ad8c')), line=.016)
    m.region(curve([(-.52, -.48), (-.92, -.36), (-.94, -.30), (-.54, -.28), (-.52, -.48)]), '#6b6458', '#2c2720')
    m.region(disc(-.90, -.20, .115), '#ffe08a', '#c98a1e', clay='#fff0b0')
    m.region(disc(-.90, -.20, .052), '#6b3a12', '#40200a', line=.012, clay='#fff0b0')
    eye(m, -.24, -.48, .115)
    for s in (0, 1):
        m.stroke(np.column_stack([np.linspace(-.08 + s * .2, -.10 + s * .22, 8), np.linspace(.72, .92, 8)]), .045, '#6b6458', '#2c2720', line=.012)


def hare(m):
    fur, pale = ('#c99a68', '#7b4c26'), ('#f6e6c6', '#c8a67a')
    for s in (-1, 1):
        ear = turn(petal(0, .98, .32, .55, 'round'), -np.pi / 2 + s * .20) + [s * .20, -.10]
        m.region(ear, *fur)
        m.region(turn(petal(.10, .84, .17, .55, 'round'), -np.pi / 2 + s * .20) + [s * .20, -.10], '#f0b7a0', '#c4694f', line=.016)
    m.region(curve([(-.62, .92), (-.56, .56), (0, .44), (.56, .56), (.62, .92), (0, .98), (-.62, .92)]), *pale)
    m.region(curve([(0, -.30), (.34, -.22), (.52, .10), (.42, .48), (.18, .70), (-.18, .70), (-.42, .48), (-.52, .10), (-.34, -.22), (0, -.30)]), *fur)
    m.region(curve([(0, -.26), (.10, .10), (.26, .46), (.12, .66), (-.12, .66), (-.26, .46), (-.10, .10), (0, -.26)]), *pale, line=.016)
    for s in (-1, 1):
        eye(m, s * .30, .10, .115, '#d8892a', (0, 0))
        for k in (-.10, .03, .16):
            m.stroke(np.column_stack([np.linspace(s * .20, s * .66, 12), np.linspace(.50, .50 + k, 12)]), .012, *pale, line=.008)
    m.region(curve([(-.09, .42), (0, .39), (.09, .42), (0, .52), (-.09, .42)]), '#d9785c', '#9c3f2a', line=.014)
    for a in (-.9, -.3, .3, .9):
        m.region(leaf(0, .98, .34, .15, -np.pi / 2 + a), '#8fae4a', '#3f6a2a')


def hedgehog(m):
    for ringn, (r, n, l) in enumerate(((.94, 21, .36), (.80, 19, .36), (.66, 15, .34))):
        for i in range(n):
            a = np.pi + (i + .5 * (ringn % 2)) * (np.pi * 1.16) / (n - 1) - np.pi * .08
            c = ('#8b6a52', '#3a2418') if (i + ringn) % 2 else ('#c79f74', '#6e4627')
            m.region(leaf((r - l) * np.cos(a), .22 + (r - l) * np.sin(a) * 1.02, l, .17, a, .40), *c)
    m.region(curve([(-.78, .30), (-.52, -.02), (0, -.14), (.52, -.02), (.78, .30), (.62, .70), (0, .84), (-.62, .70), (-.78, .30)]), '#f0dcb2', '#b98f58')
    for s in (-1, 1):
        m.region(disc(s * .58, .06, .14), '#c79f74', '#6e4627')
        m.region(disc(s * .58, .07, .07), '#eab59a', '#c26e50', line=.012)
        eye(m, s * .28, .22, .10, '#5a3518', (0, 0))
        m.region(disc(s * .44, .46, .10, .07), '#f0a98a', '#d97856', line=0, flat=True)
    m.region(disc(0, .44, .125, .10), '#4a3230', '#1d1012')
    m.stroke(curve([(-.16, .62), (0, .68), (.16, .62)]), .022, '#7a4b30', '#4a2815', line=.010)
    m.region(disc(-.30, -.60, .11), '#e2563a', '#8f1d14')
    m.region(leaf(-.30, -.68, .17, .09, -.7), '#8fae4a', '#3f6a2a', line=.014)


def heron(m):
    blue, pale = ('#8fb3cf', '#3d6489'), ('#f4f3e6', '#b4bfc2')
    m.region(curve([(-.34, .96), (-.10, .62), (.34, .46), (.72, .56), (.90, .96), (.30, .99), (-.34, .96)]), *blue)
    for i in range(4):
        m.region(leaf(.0 + i * .13, .68 + i * .02, .46, .15, .62), *(pale if i % 2 else ('#5c86ac', '#1f4468')), line=.016)
    neck = curve([(.16, .74), (-.20, .56), (-.22, .24), (.12, .06), (.20, -.22), (-.02, -.46)], 14)
    m.stroke(neck, lambda t: .27 - .09 * t, *pale)
    for i in range(6):
        p = neck[int(len(neck) * (.12 + i * .125))]
        m.region(leaf(p[0] - .03, p[1], .10, .05, np.pi / 2 + .3), '#41607e', '#1c3450', line=0)
    m.region(curve([(.20, -.44), (.10, -.68), (-.16, -.72), (-.36, -.56), (-.34, -.42), (-.10, -.34), (.12, -.32), (.20, -.44)]), *pale)
    m.region(curve([(-.30, -.60), (-.62, -.50), (-.97, -.34), (-.60, -.36), (-.30, -.42), (-.30, -.60)]), '#f0b04a', '#b0610f')
    for k, (y, l) in enumerate(((-.62, .74), (-.52, .60))):
        m.region(curve([(-.14, -.70 + k * .10), (.16, y - .10), (.16 + l * .7, y + .05), (.16 + l, y + .22), (.14 + l * .6, y + .14), (.10, y + .02), (-.14, -.70 + k * .10)]), '#3c5c86', '#101f42')
    eye(m, -.12, -.55, .085, '#f6cf4a')


def mole(m):
    fur = ('#6c6678', '#2a2536')
    m.region(curve([(-.90, .94), (-.70, .66), (0, .54), (.70, .66), (.90, .94), (0, .99), (-.90, .94)]), '#a9744a', '#5a3218')
    m.region(curve([(0, -.70), (.44, -.56), (.66, -.14), (.62, .40), (.40, .72), (-.40, .72), (-.62, .40), (-.66, -.14), (-.44, -.56), (0, -.70)]), *fur)
    for i in range(9):
        a = -np.pi / 2 + (i - 4) * .26
        m.region(leaf(.40 * np.cos(a), -.16 + .32 * np.sin(a), .16, .06, a), '#8c879a', '#4a4458', line=0)
    m.region(curve([(0, -.06), (.24, .06), (.30, .30), (.12, .46), (-.12, .46), (-.30, .30), (-.24, .06), (0, -.06)]), '#b8a6a8', '#6d5a62')
    for k in range(9):
        a = k * TAU / 9
        m.region(leaf(.045 * np.cos(a), .18 + .045 * np.sin(a), .15, .075, a, .6), '#f4a9a0', '#c8574f', line=.013)
    m.region(disc(0, .18, .055), '#ffd3c6', '#e08474', line=.012)
    for s in (-1, 1):
        # spectacles
        m.region(disc(s * .27, -.18, .185), '#ffe08a', '#c98a1e', clay='#fff0b0')
        m.region(disc(s * .27, -.18, .135), '#eaf6f4', '#8fc0c4', line=.014)
        m.region(disc(s * .25, -.17, .05), '#2a1a18', '#120a0c', line=0, flat=True)
        m.region(disc(s * .25 - .02, -.19, .016), '#ffffff', '#ffffff', line=0, flat=True)
        m.region(curve([(s * .86, .50), (s * .60, .42), (s * .40, .58), (s * .44, .80), (s * .70, .86), (s * .90, .74), (s * .86, .50)]), '#f4b9a6', '#c8705c')
        for k in range(4):
            m.region(leaf(s * (.46 + k * .11), .74 + .02 * k, .19, .07, np.pi / 2), '#fff4dc', '#cbb48a', line=.014)
    m.stroke(np.column_stack([np.linspace(-.09, .09, 8), np.full(8, -.20)]), .035, '#ffe08a', '#c98a1e', clay='#fff0b0', line=.012)


def owl(m):
    a1, a2, cream = ('#9a6a3e', '#4a2a14'), ('#c9955a', '#7a4a22'), ('#f8e9c6', '#cda973')
    m.region(curve([(0, -.66), (.36, -.70), (.66, -.92), (.70, -.40), (.72, .30), (.46, .84), (0, .96), (-.46, .84), (-.72, .30), (-.70, -.40),
                    (-.66, -.92), (-.36, -.70), (0, -.66)]), *a1)
    for r in range(5):
        y = .16 + r * .15
        n = 5 - (r % 2)
        for i in range(n):
            x = (i - (n - 1) / 2) * .17
            m.region(turn(petal(0, .22, .19, .6, 'round'), np.pi / 2) + [x, y - .04], *(cream if (i + r) % 2 else a2), line=.016)
    for s in (-1, 1):
        for k in range(3):
            m.region(leaf(s * (.62 - k * .02), .02 + k * .17, .50 - k * .06, .20, np.pi / 2 + s * .22), *(a2 if k % 2 else ('#6d4426', '#2d180b')), line=.018)
        for k in range(11):
            a = k * TAU / 11
            m.region(leaf(s * .30 + .12 * np.cos(a), -.32 + .12 * np.sin(a), .24, .15, a, .6), *cream, line=.013)
        eye(m, s * .30, -.32, .185, '#f6b93a', (0, 0))
    m.region(curve([(-.09, -.24), (0, -.32), (.09, -.24), (0, .02), (-.09, -.24)]), '#f0b04a', '#a05a10')
    m.region(curve([(0, -.52), (.10, -.62), (0, -.84), (-.10, -.62), (0, -.52)]), '#ffe08a', '#c98a1e', clay='#fff0b0')


GARDENERS = [snail, toad, magpie, hare, hedgehog, heron, mole, owl]

# ---- Seeds --------------------------------------------------------------------------------------------------------

GREEN, PALE, CREAM = ('#9dbb55', '#456f2c'), ('#fff3cf', '#e8b860'), ('#fffaf0', '#e3cfa2')


def bloom(m, x, y, r, light, deep, core=('#ffcf52', '#b5520f'), n=8):
    for i in list(range(0, n, 2)) + list(range(1, n, 2)):
        m.region(turn(petal(r * .15, r, r * .62, .66, 'round'), i * TAU / n) + [x, y], light, deep, line=.022)
    m.region(disc(x, y, r * .32), *core, line=.02)


def creeper(m):
    m.stroke(curve([(-.92, .62), (-.60, .30), (-.20, .34), (.10, .02), (.36, -.24), (.62, -.40)]), .11, *GREEN)
    m.region(leaf(-.62, .32, .42, .24, -2.0), *GREEN)
    m.region(leaf(-.05, .20, .42, .24, 1.0), *GREEN)
    bloom(m, -.22, .22, .40, *PALE)
    bloom(m, .52, -.40, .46, *PALE)


def drift(m):
    m.stroke(curve([(-.10, .96), (-.04, .50), (-.10, .02)]), .075, *GREEN)
    for i in range(13):
        a = -np.pi / 2 + (i - 6) * .43
        q = .50
        c = np.array([-.10 + q * np.cos(a), -.08 + q * np.sin(a)])
        m.stroke(np.column_stack([np.linspace(-.10, c[0], 10), np.linspace(-.08, c[1], 10)]), .018, *CREAM, line=.010)
        for b in (-.7, 0, .7):
            m.region(leaf(c[0], c[1], .20, .085, a + b), '#cfe0f2', '#6f8fb8', line=.014)
    m.region(disc(-.10, -.08, .13), '#e0a050', '#8a4a16')
    for x, y, a in ((.66, -.62, -.5), (.80, -.10, -.2)):
        m.stroke(np.column_stack([np.linspace(x - .02, x - .16, 8), np.linspace(y, y + .16, 8)]), .018, *CREAM, line=.010)
        for b in (-.8, 0, .8):
            m.region(leaf(x, y, .18, .08, a + b), '#cfe0f2', '#6f8fb8', line=.014)


def bramble(m):
    x = curve([(-.90, .50), (-.50, .60), (-.10, .20), (-.20, -.30), (.20, -.62), (.66, -.46), (.72, 0), (.44, .28), (.40, .62), (.80, .80)], 16)
    for i in range(6, len(x) - 6, 11):
        t = x[i + 2] - x[i - 2]
        a = np.arctan2(t[1], t[0])
        for s in (-1, 1):
            m.region(leaf(x[i][0], x[i][1], .27, .15, a + s * 1.25, .3), '#f3c9a0', '#a8502c', line=.018)
    m.stroke(x, .13, '#a8623c', '#5c2614')
    bloom(m, .12, -.02, .30, '#ffd9d0', '#e2705c', n=5)


def evergreen(m):
    m.region(curve([(-.09, .92), (-.07, .60), (.07, .60), (.09, .92), (-.09, .92)]), '#b07a48', '#5c3416')
    for y, w in ((.62, .74), (.26, .62), (-.08, .48), (-.40, .33)):
        n = 7 if w > .5 else 5
        for i in range(n):
            s = (i - (n - 1) / 2) / ((n - 1) / 2)
            m.region(leaf(s * w * .22, y - .34, .42 + .20 * abs(s) * w, .22, np.pi / 2 - s * 1.02), '#5c9a6c', '#164a38', line=.018)
    m.region(disc(0, -.80, .10), '#ffe08a', '#c98a1e', clay='#fff0b0')


def graft(m):
    m.stroke(curve([(-.10, .96), (-.04, .55), (0, .16)]), .15, *GREEN)
    m.stroke(curve([(0, .24), (.26, 0), (.40, -.30)]), .11, *GREEN)
    m.stroke(curve([(0, .24), (-.28, .02), (-.40, -.24)]), .11, *GREEN)
    for y in (.22, .34, .46):
        m.stroke(np.column_stack([np.linspace(-.17, .13, 8), np.linspace(y + .05, y - .03, 8)]), .055, '#e9d7ae', '#b08d54', line=.014)
    bloom(m, .42, -.42, .44, *PALE)
    bloom(m, -.42, -.36, .38, '#eaf6ff', '#7ab6ea', ('#e9fbff', '#3d8fd0'), 6)


def shears(m):
    for s in (-1, 1):
        m.region(curve([(s * .02, .10), (s * .16, -.20), (s * .34, -.92), (s * .05, -.52), (-s * .08, .0), (s * .02, .10)]), '#e6edf0', '#7f949f')
    for s in (-1, 1):
        m.stroke(curve([(-s * .02, .04), (s * .22, .28), (s * .44, .48), (s * .50, .76), (s * .32, .92), (s * .12, .78), (s * .10, .44)]), .115, '#d8573c', '#7c1a12')
    m.region(disc(0, .06, .11), '#ffe08a', '#c98a1e', clay='#fff0b0')


def pondlily(m):
    m.region(np.vstack([disc(0, .42, .86, .42)[2:62], [[.06, .42]]]), '#7fb56a', '#2c6a40',
             veins=[np.array([[0, .42], [.75 * np.cos(a), .42 + .34 * np.sin(a)]]) for a in np.linspace(.5, 5.8, 9)])
    for a, l in ((-1.15, .70), (1.15, .70), (-.72, .84), (.72, .84), (-.32, .92), (.32, .92), (0, .90)):
        m.region(leaf(0, .40, l, .36, -np.pi / 2 + a), '#ffffff', '#efb0c0')
    m.region(leaf(0, .42, .52, .30, -np.pi / 2), '#fff6f6', '#e88fa6')


SEEDS = [creeper, drift, bramble, evergreen, graft, shears, pondlily]

# ---- Signs --------------------------------------------------------------------------------------------------------


def arrow_loop(m, back):
    a = np.linspace(-.35, 4.35, 50) if back else np.linspace(-.35, 4.9, 50)
    p = np.column_stack([.52 * np.cos(a), .10 + .52 * np.sin(a)])
    p = p * ([1, 1] if back else [-1, 1])
    m.stroke(p, lambda t: .14 + .05 * t, *CREAM)
    e, d = p[-1], p[-1] - p[-4]
    a = np.arctan2(d[1], d[0])
    m.region(leaf(e[0], e[1], .46, .34, a), *GREEN)
    m.region(leaf(e[0], e[1], .40, .28, a + 1.3), *GREEN)
    m.region(leaf(e[0], e[1], .40, .28, a - 1.3), *GREEN)


def s_takeback(m): arrow_loop(m, True)
def s_again(m): arrow_loop(m, False)


def s_gate(m):          # leave
    for x in (-.60, .60):
        m.region(curve([(x - .10, .80), (x - .10, -.40), (x, -.52), (x + .10, -.40), (x + .10, .80), (x - .10, .80)], 4), *CREAM)
        m.region(disc(x, -.60, .11), '#ffe08a', '#c98a1e', clay='#fff0b0')
    t = np.linspace(0, 1, 40)
    m.stroke(np.column_stack([-.52 + 1.04 * t, -.10 - .34 * np.sin(np.pi * t)]), .09, *CREAM)
    m.stroke(np.column_stack([-.52 + 1.04 * t, np.full(40, .56)]), .08, *CREAM)
    for x in (-.34, -.12, .12, .34):
        top = -.10 - .34 * np.sin(np.pi * (x + .52) / 1.04)
        m.stroke(np.column_stack([np.full(20, x), np.linspace(top, .70, 20)]), .06, *CREAM)


def s_play(m):
    m.region(curve([(-.34, -.62), (.10, -.36), (.62, -.04), (.62, .06), (.10, .38), (-.34, .64), (-.42, .56), (-.42, -.54), (-.34, -.62)], 8), *CREAM)


def s_back(m):
    x = np.linspace(.70, -.40, 30)
    m.stroke(np.column_stack([x, .10 * np.sin(x * 4)]), .12, *CREAM)
    for a in (np.pi, np.pi - .85, np.pi + .85):
        m.region(leaf(-.26, -.09, .60, .30, a), *GREEN)


def s_puzzle(m):        # a tile in pieces
    s = [(.0, -.80), (.70, -.40), (.70, .40), (0, .80), (-.70, .40), (-.70, -.40)]
    c = (.06, .04)
    cols = (PALE, ('#d8573c', '#7c1a12'), CREAM, ('#7ab6ea', '#1f63a8'), PALE, ('#d8573c', '#7c1a12'))
    for i in range(6):
        if i == 1:
            continue
        a, b = np.array(s[i]), np.array(s[(i + 1) % 6])
        q = np.array([c, a, b])
        q = q + (q.mean(0) - np.array(c)) * .10
        m.region(q, *cols[i], line=.03)
    q = np.array([c, s[1], s[2]]) + [.20, 0]
    m.region(q, *cols[1], line=.03)


def s_two(m):
    bloom(m, -.42, .26, .46, *PALE)
    bloom(m, .42, -.26, .46, '#eaf6ff', '#7ab6ea', ('#e9fbff', '#3d8fd0'), 6)


def s_shelf(m):         # vase with twigs
    for a, l in ((-.55, .82), (0, .98), (.55, .82)):
        m.stroke(np.column_stack([np.linspace(0, l * np.sin(a), 14), np.linspace(-.02, -.02 - l * np.cos(a) * .8, 14)]), .05, *GREEN)
    for a, l in ((-.55, .84), (.55, .84), (0, 1.0)):
        bloom(m, l * np.sin(a), -.02 - l * np.cos(a) * .8, .22, *PALE, n=6)
    m.region(curve([(-.20, 0), (-.26, .12), (-.52, .40), (-.44, .74), (-.24, .92), (.24, .92), (.44, .74), (.52, .40), (.26, .12), (.20, 0), (-.20, 0)]), '#6fa6dc', '#1b4d92')
    for i in range(5):
        m.region(disc(-.36 + i * .18, .46 + .05 * (1 - abs(i - 2)), .06), *CREAM, line=.014)


def s_tune(m, on=True):
    m.stroke(np.column_stack([np.full(20, .34), np.linspace(-.66, .46, 20)]), .09, *CREAM)
    m.stroke(np.column_stack([np.full(20, -.34), np.linspace(-.50, .60, 20)]), .09, *CREAM)
    m.region(np.array([(-.40, -.52), (.40, -.72), (.40, -.46), (-.40, -.26)]), *CREAM)
    m.region(disc(.20, .48, .20, .15, -.4), *PALE)
    m.region(disc(-.48, .62, .20, .15, -.4), *PALE)


def s_bell(m):
    m.region(curve([(0, -.74), (.30, -.54), (.38, .06), (.66, .40), (.60, .50), (-.60, .50), (-.66, .40), (-.38, .06), (-.30, -.54), (0, -.74)]), '#ffe08a', '#c98a1e')
    m.region(disc(0, .62, .15), *CREAM)
    m.stroke(np.column_stack([np.linspace(-.44, .44, 20), np.full(20, .24)]), .05, *CREAM, line=.014)


def s_buzz(m):
    m.region(curve([(-.26, -.70), (.26, -.70), (.32, -.62), (.32, .62), (.26, .70), (-.26, .70), (-.32, .62), (-.32, -.62), (-.26, -.70)], 6), *CREAM)
    m.region(np.array([(-.20, -.50), (.20, -.50), (.20, .40), (-.20, .40)]), '#7ab6ea', '#1f63a8', line=.018)
    for s in (-1, 1):
        for k, h in ((.52, .34), (.74, .20)):
            m.stroke(curve([(s * k, -h), (s * (k + .08), 0), (s * k, h)]), .07, *PALE)


def s_leaves(n):
    def f(m):
        for i in range(n):
            a = -np.pi / 2 + (i - (n - 1) / 2) * .95
            m.region(leaf(0, .56 if n > 1 else .70, 1.18 if n > 1 else 1.36, .52, a), *GREEN,
                     veins=[turn(np.array([[.12, 0], [.9, 0]]), a) + [0, .56]], vein=.9)
    return f


def s_cog(m):           # trowel and fork, crossed
    for s in (-1, 1):
        a = s * .62
        q = lambda p: turn(p, a) + [0, .02]
        m.region(q(curve([(-.09, .30), (.09, .30), (.12, .84), (0, .92), (-.12, .84), (-.09, .30)])), '#d8573c', '#7c1a12')
        m.stroke(q(np.column_stack([np.zeros(12), np.linspace(-.20, .30, 12)])), .07, *CREAM)
        if s < 0:
            m.region(q(curve([(0, -.94), (.24, -.60), (.24, -.24), (0, -.14), (-.24, -.24), (-.24, -.60), (0, -.94)])), '#e6edf0', '#7f949f')
        else:
            for x in (-.20, 0, .20):
                m.stroke(q(curve([(x, -.90), (x, -.50), (x * .5, -.22)])), .075, '#e6edf0', '#7f949f')


def s_dot(m):           # where a plant can go: a thumbprint of ochre slip
    m.region(disc(0, 0, .30), '#e0a94e', '#b87420', line=.05)


def s_bead(m):          # coloured by the game
    m.region(disc(0, 0, .80), '#ffffff', '#b8b8b8', line=0)


def s_mark(m):          # the middle of the count
    m.region(curve([(0, .92), (-.40, .20), (-.30, -.30), (0, -.06), (.30, -.30), (.40, .20), (0, .92)]), '#ffe08a', '#c98a1e', clay='#fff0b0')
    m.region(leaf(0, .10, .92, .44, -np.pi / 2), '#ffe08a', '#c98a1e', clay='#fff0b0')


def s_wreath(m):        # a garden won
    for i in range(16):
        a = i * TAU / 16
        for s in (-1, 1):
            m.region(leaf(.74 * np.cos(a), .74 * np.sin(a), .34, .17, a + np.pi / 2 + s * .55), *(GREEN if s > 0 else ('#7fa862', '#2f6238')), line=.02)
    for i in range(8):
        a = (i + .5) * TAU / 8
        m.region(disc(.74 * np.cos(a), .74 * np.sin(a), .075), '#ffe08a', '#c98a1e', clay='#fff0b0', line=.02)


def s_cup(m):           # a pot for a seed that is used up
    m.region(disc(0, 0, .5), '#6b5a4c', '#2c211b', line=.05)


SIGNS = [s_takeback, s_again, s_gate, s_play, s_back, s_puzzle, s_two, s_shelf, s_tune, s_bell, s_buzz, s_leaves(1), s_leaves(2), s_leaves(3),
         s_cog, s_dot, s_bead, s_mark, s_wreath, s_cup]


# ---- The coach ----------------------------------------------------------------------------------------------------

def bee(up):
    def f(m):
        gold, dark, wing = ('#ffd166', '#c8811a'), ('#5a3a26', '#21120c'), ('#eef7fb', '#a9c9dc')
        # wings behind the body: raised, or swept down in the other picture
        for l, w, a in ((.86, .44, -1.95 if up else -1.10), (.62, .34, -1.35 if up else -.62)):
            m.region(turn(petal(0, l, w, .66, 'round'), a) + [.10, -.16], *wing, veins=[turn(v, a) + [.10, -.16] for v in veins(0, l, w)], line=.022)
        body = curve([(-.20, -.18), (.24, -.26), (.66, -.06), (.92, .30), (.70, .56), (.26, .66), (-.16, .52), (-.32, .16), (-.20, -.18)])
        m.region(body, *gold)
        inside = m.mask(body)
        for x, w in ((.16, .15), (.45, .14), (.70, .11)):
            band = m.mask(curve([(x - w / 2, -.6), (x + w / 2 + .02, -.6), (x + w / 2 - .06, .1), (x + w / 2 + .02, .9), (x - w / 2, .9), (x - w / 2 - .08, .1), (x - w / 2, -.6)]))
            m.region(inside & band, *dark, line=.018)
        for sx, ex in ((-.52, -.78), (-.34, -.38)):
            t = np.linspace(0, 1, 14)
            m.stroke(np.column_stack([sx + (ex - sx) * t, -.28 - .44 * t + .10 * t * t]), .035, *dark, line=.014)
            m.region(disc(ex, -.64, .065), *gold, line=.016)
        m.region(disc(-.46, .06, .40, .38), *gold)
        eye(m, -.62, -.02, .135, '#7a4a22', (-.14, 0))
        eye(m, -.28, -.02, .135, '#7a4a22', (-.14, 0))
        m.stroke(curve([(-.62, .22), (-.48, .30), (-.32, .22)]), .035, *dark, line=.012)
        for s in (-.76, -.18):
            m.region(disc(s, .18, .05, .035), '#f0a070', '#d06a3e', line=.008)
        # a gardener's straw hat
        m.region(curve([(-.84, -.24), (-.46, -.36), (-.08, -.24), (-.10, -.18), (-.46, -.27), (-.82, -.18), (-.84, -.24)]), '#f4e0a8', '#bf9246')
        m.region(curve([(-.68, -.27), (-.62, -.54), (-.32, -.54), (-.24, -.27), (-.46, -.31), (-.68, -.27)]), '#f4e0a8', '#bf9246')
    return f


def c_bud(m):           # a tile that is yours already: a closed bud
    m.region(leaf(-.02, .50, .52, .26, -np.pi / 2 - .75), *GREEN, line=.05)
    m.region(leaf(.02, .50, .52, .26, -np.pi / 2 + .75), *GREEN, line=.05)
    m.region(leaf(0, .42, .92, .50, -np.pi / 2), '#ffffff', '#cfc4b4', line=.05)


def c_ring(m):          # coloured by the game: a plant that could be taken back
    outer, hole = m.mask(disc(0, 0, .90)), m.mask(disc(0, 0, .70))
    m.region(outer & ~hole, '#ffffff', '#d8d8d8', line=.03, clay='#ffffff')


def c_lens(m):          # look back
    m.stroke([(.30, .30), (.80, .80)], .17, '#c79f74', '#6e4627', line=.04)
    m.region(disc(-.14, -.14, .56), '#fff3cf', '#e8b860', line=.05)
    m.region(disc(-.14, -.14, .40), '#cfe8f2', '#6fa3bd', line=.04)


def c_slab(m):          # a pale writing tile; the game stretches its middle
    t = .30
    q = [np.array([sx * (.96 - t), sy * (.96 - t)]) + t * np.array([np.cos(a), np.sin(a)])
         for sx, sy, a0 in ((1, -1, -np.pi / 2), (1, 1, 0), (-1, 1, np.pi / 2), (-1, -1, np.pi)) for a in np.linspace(a0, a0 + np.pi / 2, 14)]
    m.region(np.array(q), '#fdf6e6', '#f0e2c4', line=.045, clay='#c98f3c')


def c_tick(m):
    m.stroke([(-.62, .05), (-.18, .50), (.66, -.52)], .24, '#a9cf62', '#3f7a2c', line=.05)


COACH = [bee(True), bee(False), c_bud, c_ring, c_lens, c_slab, c_tick]


def draw(job):
    kind, i, size = job
    m = Motif(size, line=.030 if kind != 'g' else .022, zoom=.86 if kind == 'g' else .94)
    {'g': GARDENERS, 's': SEEDS, 'i': SIGNS, 'c': COACH}[kind][i](m)
    # Signs grow from their lower left, as if poured.
    lo, hi = m.x[m.cover].min(), m.x[m.cover].max()
    m.time = np.clip(((m.x - lo) / (hi - lo)) * .6 + (1 - (m.y + 1) / 2) * .4, 0, 1).astype(np.float32)
    return m.bake()


def grid(parts, columns):
    while len(parts) % columns:
        parts.append(tuple(np.zeros_like(q) for q in parts[0]))
    return [np.vstack([np.hstack([p[i] for p in parts[r:r + columns]]) for r in range(0, len(parts), columns)]) for i in (0, 1)]


if __name__ == '__main__':
    out = sys.argv[1]
    from multiprocessing import Pool
    with Pool(4) as pool:
        for name, kind, count, size, columns in (('gardeners', 'g', 8, 512, 4), ('signs', 'i', 20, 256, 5), ('seeds', 's', 7, 256, 4), ('coach', 'c', 7, 384, 4)):
            if len(sys.argv) > 2 and name not in sys.argv[2:]:
                continue
            paint, clay = grid(pool.map(draw, [(kind, i, size) for i in range(count)], 1), columns)
            Image.fromarray(paint, 'RGBA').save(f'{out}/{name}.paint.png')
            Image.fromarray(clay, 'RGB').save(f'{out}/{name}.clay.png')
