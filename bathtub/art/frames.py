"""Every pose of everybody, cut out and packed: frames.py OUT [people|past|big ...]"""
import sys, os
from multiprocessing import Pool
from people import *
from PIL import Image

def poses(who):
    c = WHO[who]; hd = c['head']; P = {}; A = c['h'] * (.47 if c['h'] > 90 else .58); low = c['h'] < 90; mouth = (hd[0] * (1.5 if not low else 1.9), -hd[1] * (.55 if not low else .2)); base = who.rstrip('2')
    mouth = (mouth[0] / A, mouth[1] / A)
    for i in range(8): P['walk%d' % i] = Pose(phase=i / 8, eye='sly' if i in (5, 6, 7) else 'open')
    if who == 'bell':
        for i in range(8): P['walk%d' % i] = Pose(phase=i / 8, eye='shut', arm=(.96, .02), arm2=(.98, .08), look=-.08, mouth='smile')
    P['stand'] = Pose(); P['doze'] = Pose(eye='shut', look=.16, lean=.03)
    P['reach'] = Pose(arm=(.42, -.86), look=-.2, hold=1); P['give'] = Pose(arm=(.80, .24), hold=1, eye='down')
    P['eat'] = Pose(arm=mouth, arm2=(.6, .4), hold=1, mouth='o', eye='shut', look=-.05); P['sing'] = Pose(mouth='o', look=-.26, eye='shut', arm=(.80, -.34), arm2=(.62, -.62), crouch=.1)
    P['pet'] = Pose(lean=.20, crouch=.85, arm=(.60, .62), look=.12, mouth='smile'); P['ouch'] = Pose(eye='wide', mouth='o', look=-.22, lean=-.10, arm=(-.42, -.84), arm2=(.80, -.52), hop=9, fling=1, feet=((-16, 3), (13, -9)))
    P['hold'] = Pose(arm=(.62, .34), arm2=(.70, .28), hold=1, eye='sly', mouth='grin' if who not in ('bell',) else 'smile')
    # Carried about by a finger.
    for i in range(2): g = 1 if i else -1; P['drag%d' % i] = Pose(eye='wide', mouth='o', arm=(-.55, -.78), arm2=(.66, -.70), fling=.8, look=.10 * g, feet=((-10 - 7 * g, -4 - 5 * i), (10 + 8 * g, -9 + 5 * i)), sway=5 * g)
    # What they do all day: four beats that go round.
    for i in range(4):
        a = [0, .5, 1, .5][i]; b = [.5, 1, .5, 0][i]; g = [-1, 0, 1, 0][i]; q = {}
        if base == 'stork': q = dict(look=.24 * a - .10, lean=.05 * a, arm=(-.42, .52), arm2=(.50, .52), sway=3 * g, feet=((-9, 0), (13, -9 * a)))
        if base == 'ruler': q = dict(arm=(.60 + .18 * a, .30 - .95 * a), arm2=(.72 - .1 * a, -.60 + .9 * a), look=-.06 + .1 * a, sway=2 * g, hold=1)
        if base == 'rosa': q = dict(sway=9 * g, arm=(-.40 + .1 * g, -.86), arm2=(.52 + .12 * g, -.80), look=.10 * g, eye='shut' if i != 1 else 'open', mouth='smile', crouch=.12 * b)
        if base == 'finn': q = dict(arm=(.44, .30), arm2=(.50, .24), crouch=.30 - .25 * a, feet=((-14 - 16 * (i == 0), 0 if i else -12), (14 + 16 * (i == 2), 0 if i != 2 else -12)), mouth='grin')
        if base == 'dot': q = dict(hop=22 * a, fling=1 - a if i < 2 else -.2, arm=(-.55, -.80 + .9 * (1 - a)), arm2=(.62, -.76 + .9 * (1 - a)), mouth='grin', crouch=.4 * (1 - a), feet=((-9, 5 * a), (10, 2 * a)))
        if base == 'otto': q = dict(arm=(.46 + .1 * a, .56 - .98 * a), arm2=(.62, -.36 + .90 * a), hold=1, mouth='smile', eye='shut' if i == 2 else 'open', crouch=.10 * a)
        if base == 'crumb': q = dict(arm=(.62, .12 - .5 * a), arm2=(.68, -.40 + .5 * a), sway=5 * g, crouch=.22 * b, mouth='smile', hold=1)
        if base == 'pickle': q = dict(arm=(.62, .10 + .4 * a), arm2=(.66, .45 - .4 * a), hold=1, crouch=.22 * b, look=.12 * g, mouth='smile')
        if base == 'bell': q = dict(eye='shut', look=.12 + .05 * a)
        P['bop%d' % i] = Pose(**q)
    st = c['lift'] + 6
    for i in range(4): a = [0, .5, 1, .5][i]; P['climb%d' % i] = Pose(arm=(.42, -.30 - .55 * a), arm2=(.44, -.85 + .55 * a), feet=((4, -st * a - 2), (6, -st * (1 - a) - 2)), look=-.3, hold=1, crouch=.25, eye='sly')
    return P

def cut(s):
    im = s.sprite(); a = np.asarray(im)[..., 3]; ys, xs = np.where(a > 6); m = 2; x0, y0, x1, y1 = max(0, xs.min() - m), max(0, ys.min() - m), xs.max() + m + 1, ys.max() + m + 1
    return im.crop((x0, y0, x1, y1)), x0 / s.k + s.ox, y0 / s.k + s.oy
def make(job):
    who, name, k = job; s = Sheet(300, 310, k, hash_(who) % 97, -110, -290)
    if who == 'dog': dog(s, name)
    elif name.startswith('bed') and who[-1] == '2':
        now = WHO[who[:-1]]; WHO[who[:-1]] = WHO[who]; bed_(s, who[:-1], name); WHO[who[:-1]] = now
    elif name.startswith('bed'): bed_(s, who, name)
    else: person(s, who, poses(who)[name])
    im, x, y = cut(s); return who + '_' + name, im, x, y, k
def hash_(t): return sum((i + 7) * ord(c) for i, c in enumerate(t))

def dog(s, name):
    """Mrs. Pickle's dog of eleven years ago, small, shaggy and loud."""
    bark = name == 'bark'
    for x, d in ((-16, .1), (13, .1), (-10, 0), (19, 0)): s.flesh([([(x, -24), (x - 1, -5)], [10, 7], .6 - d, .36), ([(x, -3), (x + 5, -3)], [7, 6], .4, .24)])
    s.flesh([([(-24, -36), (0, -34), (20, -36)], [24, 30, 26], .92, .46), ([(-28, -42), (-38, -52), (-36, -64)], [9, 7, 5], .6, .34)]); s.push(28, -54, -.35 if bark else 0)
    s.flesh([([(0, -3)], [30], .96, .58), ([(8, 0), (24, -2)], [18, 12], .84, .5)]); s.flesh([([(-10, -10), (-15, 6)], [12, 15], .4, .22)]); s.body(oval(27, -4, 4, 3.4), .06); s.body(oval(6, -7, 4.4, 4.8), 1); s.body(oval(7.4, -7, 2, 2.6), .02)
    if bark: s.body(blob([(10, 4), (25, 1), (23, 13), (10, 12)]), 1, .7, 3); [s.body(stroke(q, 3.4), .95) for q in ([(36, -10), (46, -15)], [(38, -1), (50, -1)], [(36, 8), (45, 14)])]
    s.pop(); s.body(stroke([(17, -42), (24, -36), (32, -38)], 5), .14)
BED = dict(rosa=(.22, 122, 'dots'), bell=(.4, 124, 'stripe'), stork=(.28, 118, 'check'), ruler=(.75, 112, None), otto=(.7, 126, None), dot=(.2, 96, 'dots'), pickle=(.25, 116, 'check'), finn=(.35, 164, 'net'))
def bed_(s, who, name):
    """Somebody lying in their own bed: 0, 0 is the bed's left end on the floor. The warmth comes through the blanket."""
    d, w, q = BED[who]; c = WHO[who]; eye = 'open' if name == 'bedup' else 'shut'; y = -34
    if who == 'finn': s.push(20, -58, .18)
    else: s.push(24, y - 12 - c['head'][0] * .55)
    s.push(0, 0, -1.35); p = Pose(eye=eye, mouth='flat'); hair(s, who, c, p, True); face(s, who, p, c, 0); hair(s, who, c, p, False); s.pop(); s.pop()
    if who == 'finn': h = [(40, -66), (62, -84), (100, -80), (140, -84), (160, -92), (166, -86), (140, -58), (98, -48), (60, -52)]
    else: h = [(44, y + 23), (41, y - 6), (54, y - 27), (w * .62, y - 24), (w - 14, y - 27), (w + 2, y - 10), (w + 1, y + 24), (w * .7, y + 27)]
    z = blob(h); s.body(z, .56, .30, 15, at=[(w * .55, y - 6 if who != 'finn' else -68, 22, .12)])
    if q == 'stripe' or q == 'check':
        for i in range(1, int((w - 46) / 18)): s.cool(stroke([(46 + i * 18, y - 20), (45 + i * 18, y + 22)], 5), .07)
    if q == 'dots':
        for i in range(int((w - 60) / 16) * 2): s.cool(poly(oval(60 + (i // 2) * 16, y + (4 if i % 2 else 18) - 14 + 4 * (i // 2 % 2), 4, 4)), .08)

def pack(items, W, out, listing, fmt='WEBP', q=88):
    """Shelves, tallest first. The list: name x y w h ox oy k (offset of the top left from the anchor, in house units)."""
    items = sorted(items, key=lambda t: -t[1].height); x = y = 2; row = 0; at = []
    for n, im, ox, oy, k in items:
        if x + im.width + 2 > W: x = 2; y += row + 3; row = 0
        at.append((n, im, x, y, ox, oy, k)); x += im.width + 3; row = max(row, im.height)
    H_ = (y + row + 5) // 4 * 4; sheet = Image.new('RGBA', (W, H_), (0, 0, 0, 0))
    for n, im, x, y, *_ in at: sheet.paste(im, (x, y))
    sheet.save(out, lossless=True, quality=80, method=4, exact=True)
    with open(listing, 'w') as f:
        for n, im, x, y, ox, oy, k in at: f.write('%s %d %d %d %d %.2f %.2f %.3f\n' % (n, x, y, im.width, im.height, ox, oy, k))
    print(out, sheet.size, os.path.getsize(out) // 1024, 'KB')
CAUGHT = dict(stork=dict(eye='sly', arm=(.52, -.62), arm2=(-.2, .7), mouth='flat', look=-.1, hold=1), ruler=dict(eye='wide', arm=(.70, -.30), arm2=(.78, -.12), mouth='o'), rosa=dict(eye='wide', arm=(-.62, -.52), arm2=(.78, -.50), mouth='smile', look=.08),
    finn=dict(eye='wide', arm=(-.50, -.80), arm2=(.62, -.72), mouth='o', crouch=.2), dot=dict(eye='open', mouth='grin', arm=(-.6, -.7), arm2=(.7, -.6), hop=10, fling=.8, feet=((-9, 4), (12, -3))), otto=dict(eye='down', arm=(.36, .34), arm2=(.44, .28), mouth='sad', look=.12, hold=1),
    crumb=dict(eye='wide', arm=(.80, .10), arm2=(-.74, .12), mouth='o'), pickle=dict(eye='open', mouth='smile', arm=(.78, -.1), arm2=(.6, .5)), bell=dict(eye='shut', mouth='smile', arm=(.94, .0), arm2=(.96, .08)))
# Or with it held over their head, which is no place to hide it.
OVER = dict(stork=('wide', 'o'), ruler=('sly', 'flat'), rosa=('open', 'grin'), finn=('shut', 'grin'), dot=('wide', 'grin'), otto=('wide', 'o'), crumb=('sly', 'smile'), pickle=('wide', 'smile'), bell=('shut', 'smile'))
def big(job):
    """Caught, each in their own way."""
    who, over = job; base = who.rstrip('2'); s = Sheet(260, 360, 2.6, 1, -125, -340); o = OVER[base]
    person(s, who, Pose(eye=o[0], mouth=o[1], arm=(-.70, -.92), arm2=(.86, -.88), crouch=.18, sway=4) if over else Pose(**CAUGHT[base])); im, x, y = cut(s); return ('over_' if over else 'big_') + who, im, x, y, 2.6
if __name__ == '__main__':
    out = sys.argv[1]; what = sys.argv[2:] or ['people', 'past', 'big']; WHO.setdefault('dog', dict(h=60, head=(10, 10)))
    jobs = [(w, n, 1.45) for w in ('stork', 'ruler', 'rosa', 'finn', 'dot', 'otto', 'crumb', 'pickle', 'bell') for n in [q for q in poses(w) if not q.startswith('climb') or w in ('finn', 'dot')] + (['bed', 'bedup'] if w in BED else [])] + [('porter', n, 1.45) for n in ('stand', 'doze')]
    then = [(w + '2', n, 1.45) for w in ('rosa', 'finn', 'otto', 'crumb', 'pickle') for n in [q for q in poses(w + '2') if not q.startswith('climb') or w in ('finn', 'otto')] + (['bed', 'bedup'] if w in BED else [])] + [('dog', n, 1.45) for n in ('sit', 'bark')]
    with Pool(4) as p:
        if 'people' in what: pack(p.map(make, jobs, chunksize=4), 4096, out + '/people.webp', out + '/people.txt')
        if 'past' in what: pack(p.map(make, then, chunksize=4), 2048, out + '/past.webp', out + '/past.txt')
        if 'big' in what: pack(p.map(big, [(w, o) for w in list(CAUGHT) + [w + '2' for w in ('rosa', 'finn', 'otto', 'crumb', 'pickle')] for o in (False, True)]), 2048, out + '/big.webp', out + '/big.txt')
