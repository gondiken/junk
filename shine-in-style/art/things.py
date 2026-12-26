"""Things that move or change: lamps, gates, mirrors, signs, letters. Writes things.bin."""
import numpy as np, struct, sys
from tess import *
from figure import ramp, ell, C, GOLDS, WHITE
import motifs as M
from pack import blob
out = {}
def thing(name, x0, y0, x1, y1, draw, ppu=140, group=None):
    b = Paint(x0, y0, x1, y1, ppu); draw(b); s = b.stones(len(out) + 3); s = np.c_[s[:, :9], np.zeros((len(s), 5))]
    s[:, 12] = .14 + .8 * np.random.default_rng(1).random(len(s)); s = s[np.argsort(np.digitize(s[:, 1], []))]
    if group is not None: s[:, 13] = group(s)
    out[name] = s
silver = [C('b8c4d0'), C('e4ecf0'), C('8a98a8')]; stone = ramp(C('a89c8c')); red = C('b0222c')
def lamp(b, f=None):
    b.fill([[-.30, 0], [.30, 0], [.24, .20], [-.24, .20]], stone, .10); b.fill([[-.09, .2], [.09, .2], [.07, 1.15], [-.07, 1.15]], stone, .10, tone=lambda X, Y, D: 3 - X * 14)
    b.fill(curve([[-.36, 1.36], [-.22, 1.16], [.22, 1.16], [.36, 1.36], [0, 1.30]]), GOLDS, .09, GOLD); b.line([[-.17, .66], [.17, .66]], red, .07, .08)
thing('lamp', -.5, -.1, .5, 1.6, lamp)
def fire(b): b.fill(curve([[0, .62], [.13, .34], [.17, .12], [.10, -.08], [-.10, -.08], [-.17, .12], [-.12, .32]]), [C('ff7a1a'), C('ffae38'), C('ffe58a'), C('fffbe8')], .075, 4, tone=lambda X, Y, D: D * 26)
thing('fire', -.4, -.3, .4, .8, fire)
def gate(b):  # a curtain in two halves, group 1 left, 2 right
    for k in (-1, 1): b.fill(curve([[k * 1.0, 1.75], [k * .02, 1.75], [k * .02, .06], [k * .5, .0], [k * 1.0, .06]]), ramp(C('b8303a')), .12, tone=lambda X, Y, D: 2 + 1.9 * np.sin(X * 14 + np.sin(Y * 2) * .6))
    for k in (-1, 1): b.line([[k * .04, .16], [k * 1.0, .16]], GOLDS, .12, .11, GOLD)
thing('gate', -1.2, -.1, 1.2, 2.0, gate, group=lambda s: np.where(s[:, 0] < 0, 1, 2))
def arch(b):
    b.line(curve([[-1.12, 0], [-1.12, 1.7], [-.75, 2.12], [0, 2.3], [.75, 2.12], [1.12, 1.7], [1.12, 0]], False), GOLDS, .24, .12, GOLD); b.line(curve([[-1.27, 0], [-1.27, 1.75], [-.85, 2.25], [0, 2.45], [.85, 2.25], [1.27, 1.75], [1.27, 0]], False), red, .08, .09)
thing('arch', -1.5, -.1, 1.5, 2.7, arch)
def mirror(b):
    b.fill(ell(0, 0, .46, .46, 24), [C('3a2a4a'), C('4a3a5e')], .11); b.fill([[-.60, -.10], [.60, -.10], [.60, .10], [-.60, .10]], GOLDS, .10, GOLD); b.line([[-.62, -.12], [.62, -.12], [.62, .12], [-.62, .12]], red, .05, .07, closed=True)
thing('mirror', -.8, -.8, .8, .8, mirror)
def plate(b, c): b.fill(ell(0, 0, .55, .34, 28), ramp(C(c)), .10, tone=lambda X, Y, D: 1 + D * 12); b.line(ell(0, 0, .60, .38, 28), WHITE, .07, .08, closed=True)
thing('plate', -.8, -.6, .8, .6, lambda b: plate(b, '4a8ac0'))
def shield(b): b.fill(curve([[-.34, .34], [0, .44], [.34, .34], [.30, -.16], [0, -.52], [-.30, -.16]]), silver, .075, SILVER); b.line(curve([[-.36, .36], [0, .47], [.36, .36], [.32, -.18], [0, -.56], [-.32, -.18]]), red, .06, .07, closed=True); b.star(0, 0, .28, GOLDS)
thing('shield', -.6, -.7, .6, .6, shield)
def bell(b): b.fill(curve([[0, .5], [.16, .38], [.22, 0], [.42, -.28], [-.42, -.28], [-.22, 0], [-.16, .38]]), GOLDS, .08, GOLD); b.fill(ell(0, -.36, .09, .09, 10), C('8a4a20'), .07)
thing('bell', -.6, -.6, .6, .6, bell)
def hand(b):
    """The great hand: laid in large stones, a sleeve with a gold hem."""
    sk = ramp(C('e8b88c')); sl = ramp(C('28407a')); tn = lambda X, Y, D: 1.0 + D * 7
    b.fill(curve([[-.95, 5.6], [.95, 5.6], [.85, 3.9], [.72, 2.9], [-.72, 2.9], [-.85, 3.9]]), sl, .20, tone=lambda X, Y, D: 2 + 1.7 * np.sin(X * 7)); b.line([[-.80, 2.95], [.80, 2.95]], GOLDS, .30, .17, GOLD)
    b.fill(curve([[-.50, 2.8], [.50, 2.8], [.66, 2.1], [.78, 1.5], [.55, 1.15], [-.55, 1.15], [-.74, 1.6], [-.62, 2.2]]), sk, .15, tone=tn)
    for q, w in (([[-.52, 1.4], [-.66, .75], [-.60, .15]], .30), ([[-.17, 1.3], [-.20, .5], [-.14, -.18]], .32), ([[.20, 1.3], [.24, .55], [.22, -.05]], .31), ([[.52, 1.4], [.66, .85], [.64, .35]], .27)): b.line(curve(q, False), sk[1], w + .07, .11); b.line(curve(q, False), [sk[2], sk[3]], w - .07, .13); b.fill(ell(q[2][0], q[2][1] + .02, .09, .11, 12), sk[4], .09)
    b.line(curve([[-.68, 2.0], [-1.08, 1.45], [-1.02, .85]], False), sk[1], .38, .11); b.line(curve([[-.68, 2.0], [-1.08, 1.45], [-1.02, .85]], False), [sk[2], sk[3]], .24, .13)
thing('hand', -1.6, -.6, 1.4, 5.8, hand, 90)
def dove(b): M.bird(b, 0, 0, .62, np.random.default_rng(2), 1, .075)
thing('bird', -.9, -.6, .9, .6, dove)
def heart(b): b.fill(curve([[0, -.4], [.4, 0], [.38, .3], [.15, .36], [0, .2], [-.15, .36], [-.38, .3], [-.4, 0]]), ramp(C('d84a4a')), .08, tone=lambda X, Y, D: 1 + D * 16)
thing('heart', -.6, -.6, .6, .6, heart)
# signs on buttons
ink = C('2a1a22'); G = lambda b, p, z=.08: b.fill(p, GOLDS, z, GOLD)
thing('go', -.6, -.6, .6, .6, lambda b: G(b, [[-.26, -.40], [.42, 0], [-.26, .40]]))
thing('back', -.6, -.6, .6, .6, lambda b: G(b, [[.38, -.12], [0, -.12], [0, -.36], [-.42, 0], [0, .36], [0, .12], [.38, .12]]))
def again(b): t = np.linspace(.6, 5.6, 26); b.line(np.c_[np.cos(t), np.sin(t)] * .32, GOLDS, .13, .09, GOLD); G(b, [[.10, .02], [.52, .10], [.32, .42]])
thing('again', -.6, -.6, .6, .6, again)
def pause(b): 
    for k in (-.17, .17): G(b, [[k - .09, -.32], [k + .09, -.32], [k + .09, .32], [k - .09, .32]])
thing('pause', -.6, -.6, .6, .6, pause)
def note(b): b.fill(ell(-.18, -.24, .15, .12, 14), GOLDS, .07, GOLD); b.fill(ell(.24, -.16, .15, .12, 14), GOLDS, .07, GOLD); b.line([[-.05, -.24], [-.05, .30], [.37, .38], [.37, -.16]], GOLDS, .08, .08, GOLD)
thing('note', -.6, -.6, .6, .6, note)
def ear(b): G(b, [[-.40, -.13], [-.22, -.13], [.02, -.34], [.02, .34], [-.22, .13], [-.40, .13]]); [b.line(ell(.02, 0, r, r, 9, -.8, .8), GOLDS, .07, .075, GOLD) for r in (.22, .40)]
thing('ear', -.6, -.6, .6, .6, ear)
def off(b): b.line([[-.42, -.42], [.42, .42]], red, .11, .09)
thing('off', -.6, -.6, .6, .6, off)
def book(b): b.fill([[-.42, -.26], [-.02, -.34], [-.02, .28], [-.42, .34]], ramp(WHITE), .08); b.fill([[.02, -.34], [.42, -.26], [.42, .34], [.02, .28]], ramp(WHITE), .08); [b.line([[k - .13, y], [k + .13, y]], ink, .05, .06) for k in (-.22, .22) for y in (.12, -.02, -.16)]
thing('book', -.6, -.6, .6, .6, book)
def folk(b):
    for x, c, s in ((-.26, 'b8402e', .8), (.26, '2f7d58', .8), (0, '2c62c8', 1.)): b.fill(curve(np.array([[-.17, -.40], [.17, -.40], [.12, .02], [-.12, .02]]) * s + [x, 0]), ramp(C(c)), .075); b.fill(ell(x, .16 * s, .11 * s, .13 * s, 14), C('eab88c'), .07)
thing('folk', -.6, -.6, .6, .6, folk)
def lampsign(b): b.fill(curve([[-.30, -.10], [.30, -.10], [.20, -.34], [-.20, -.34]]), GOLDS, .08, GOLD); b.fill(curve([[0, .46], [.12, .2], [.12, .02], [-.12, .02], [-.12, .2]]), [C('ff7a1a'), C('ffae38'), C('ffe58a')], .07, 4)
thing('flame', -.6, -.6, .6, .6, lampsign)
# the pieces the child wears
def sleeve(b): b.fill(curve([[-.36, .40], [-.12, .46], [.10, .0], [.34, -.16], [.24, -.38], [-.10, -.22]]), ramp(C('c8302a')), .08, tone=lambda X, Y, D: 1 + D * 20); b.fill(ell(.36, -.30, .11, .12, 12), C('eab88c'), .07)
thing('p1', -.6, -.6, .6, .6, sleeve)
def shoes(b): [b.fill(curve(np.array([[-.16, .24], [.02, .24], [.06, .04], [.28, -.06], [.26, -.20], [-.18, -.20]]) + [x, y]), ramp(C('2c62d0')), .075, tone=lambda X, Y, D: 1 + D * 24) for x, y in ((-.20, .14), (.12, -.14))]
thing('p2', -.6, -.6, .6, .6, shoes)
def eye(b): b.fill(curve([[-.46, 0], [-.18, .24], [.18, .24], [.46, 0], [.18, -.22], [-.18, -.22]]), WHITE, .08); b.fill(ell(0, 0, .19, .21, 16), ramp(C('2fae62'))[1:4], .075); b.fill(ell(0, 0, .08, .09, 10), C('100a10'), .07); b.line(curve([[-.48, .02], [-.18, .29], [.18, .29], [.48, .02]], False), ink, .06, .07)
thing('p3', -.6, -.6, .6, .6, eye); out['p4'] = out['bell']
def cloak(b): b.fill(curve([[-.14, .42], [.14, .42], [.30, .0], [.42, -.38], [0, -.30], [-.42, -.38], [-.30, 0]]), ramp(C('2a8a62')), .08, tone=lambda X, Y, D: 2 + 1.6 * np.sin(X * 15)); b.fill(ell(0, .40, .07, .07, 8), GOLDS, .07, GOLD)
thing('p5', -.6, -.6, .6, .6, cloak)
def finger(b):
    """A hand that shows where to press; the tip of its finger is at 0, 0."""
    dk = C('3a2430'); sk = ramp(C('f4d8b0')); tn = lambda X, Y, D: 2.0 + D * 6
    b.line(curve([[.10, -.10], [.22, -.52], [.38, -.95]], False), dk, .40, .09); b.fill(curve([[.12, -.62], [.62, -.55], [1.04, -.72], [1.06, -1.25], [.78, -1.62], [.32, -1.58], [.06, -1.16]]), dk, .09)
    b.line(curve([[.04, -1.0], [-.12, -.86]], False), dk, .30, .09); b.line(curve([[.12, -1.16], [-.08, -.90]], False), [sk[2], sk[3]], .17, .08)
    b.fill(curve([[.20, -.70], [.60, -.63], [.95, -.78], [.97, -1.22], [.74, -1.52], [.36, -1.49], [.14, -1.14]]), sk, .09, tone=tn); b.line(curve([[.10, -.10], [.22, -.52], [.38, -.95]], False), [sk[2], sk[3]], .25, .09)
    for x in (.50, .72): b.line([[x, -.72], [x + .05, -1.02]], dk, .035, .07)
    b.line([[.42, -1.60], [.88, -1.52]], GOLDS, .13, .09, GOLD)
thing('finger', -.5, -2.0, 1.4, .4, finger, 150)
# letters, laid along their strokes
from PIL import Image, ImageDraw, ImageFont
FONT = ImageFont.truetype('fonts/letters.ttf', 200); EM = 200.
chars = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789.,!?'-:/+%&\u00d7"; adv = []
def letter(ch, z, name):
    w = FONT.getlength(ch); im = Image.new('L', (int(w) + 60, 300), 0); ImageDraw.Draw(im).text((30, 20), ch, font=FONT, fill=255); m = np.array(im) > 127; k = EM  # one unit is the size of the letters
    d = cv2.distanceTransform(np.pad(m.astype(np.uint8), 1), cv2.DIST_L2, 5)[1:-1, 1:-1]; s = rows(m, d, z * k, np.random.default_rng(ord(ch)))
    asc = FONT.getmetrics()[0]; n = len(s); q = np.zeros((n, 14)); q[:, 0] = (s[:, 0] - 30) / k; q[:, 1] = (asc + 20 - s[:, 1]) / k; q[:, 2] = -s[:, 2]; q[:, 3] = s[:, 3] / k; q[:, 4] = s[:, 4] / k; q[:, 5:8] = 255; out[name] = q; return w / k
for ch in chars: adv.append((ch, letter(ch, .105, 'c%04x' % ord(ch))))
for ch in 'ShineStylAdvetur': 
    if 'T%04x' % ord(ch) not in out: letter(ch, .062, 'T%04x' % ord(ch))
if __name__ == '__main__':
    with open('../assets/things.bin', 'wb') as f:
        f.write(struct.pack('>i', len(out)))
        for n, s in out.items(): b = n.encode(); f.write(bytes([len(b)]) + b + struct.pack('>i', len(s)) + blob(s))
    open('../assets/letters.txt', 'w', encoding='utf8').write('\n'.join('%04x %.4f' % (ord(c), w) for c, w in adv))
    print(len(out), 'things', {n: len(s) for n, s in out.items() if n[0] not in 'cT'}, np.mean([len(s) for n, s in out.items() if n[0] == 'c']))
