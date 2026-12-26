"""Every pose of everybody, cut out and packed: frames.py OUT [people|past|big ...]"""
import sys, os
from multiprocessing import Pool
from people import *
from PIL import Image

def poses(who):
    h = WHO[who]['h']; hd = WHO[who]['head']; P = {}; up = (h * .30, -h * .42); 
    mouth = (hd[0] * .9, -hd[1] * .55) if who not in ('dot', 'pickle') else (hd[0] * 1.2, -hd[1] * .2)
    for i in range(8): P['walk%d' % i] = Pose(phase=i / 8)
    if who == 'bell':
        for i in range(8): P['walk%d' % i] = Pose(phase=i / 8, eye='shut', arm=(h * .42, -2), arm2=(h * .44, 2), look=-.05)
    P['stand'] = Pose(); P['doze'] = Pose(eye='shut', look=.12, lean=.02)
    P['reach'] = Pose(arm=up, look=-.18, hold=1); P['give'] = Pose(arm=(h * .36, h * .10), hold=1, eye='down')
    P['eat'] = Pose(arm=mouth, hold=1, mouth='smile', eye='shut'); P['sing'] = Pose(mouth='o', look=-.22, eye='shut', arm=(h * .2, h * .2))
    P['pet'] = Pose(lean=.16, crouch=.9, arm=(h * .24, h * .34), look=.15, mouth='smile'); P['ouch'] = Pose(eye='wide', mouth='o', look=-.16, lean=-.05, arm=(hd[0] * .5, -hd[1] * 1.6), arm2=(h * .3, 0))
    P['hold'] = Pose(arm=(h * .30, h * .12), arm2=(h * .32, h * .10), hold=1)
    st = h * .13
    for i in range(4):
        a = [0, .5, 1, .5][i]; P['climb%d' % i] = Pose(arm=(h * .20, -h * (.10 + .26 * a)), arm2=(h * .21, -h * (.36 - .26 * a)), feet=((4, -st * a - 2), (6, -st * (1 - a) - 2)), look=-.3, hold=1, crouch=.3)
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
    for x, d in ((-16, .3), (-10, .1), (13, .3), (19, .1)): p = s.stroke_path([(x, -22), (x - 1, -1), (x + 5, -1)], 6, taper=0); s.paper(p, .5); s.wash(p, .5 + d); s.pen([[(x - 3, -20), (x - 4, 0), (x + 7, 0)], [(x + 3, -20), (x + 2, -4)]], 1.2)
    b = [(-28, -34), (-24, -44), (0, -46), (20, -46), (26, -32), (16, -20), (-10, -18), (-26, -22)]; s.paper(blob(b)); s.wash(blob(b), .6, pool=.8); s.pen(b, 1.5, closed=True); g = np.random.default_rng(3)
    s.pen([[(x, y), (x - 3, y + 7)] for x, y in zip(g.uniform(-22, 20, 26), g.uniform(-42, -24, 26))], 1, 1.4); s.pen([(-26, -38), (-38, -50), (-37, -62)], 5)
    s.push(28, -54, -.35 if bark else 0); h = [(-14, -4), (-10, -15), (4, -16), (14, -8), (26, -6), (27, 0), (14, 4), (0, 12), (-12, 8)]; s.paper(blob(h)); s.wash(blob(h), .6); s.pen(h, 1.5, closed=True)
    e = [(-10, -13), (-20, -8), (-18, 10), (-9, 6)]; s.paper(blob(e)); s.wash(blob(e), 1.3); s.pen(e, 1.3, closed=True); s.fill(poly(oval(26, -5, 3.4, 3))); s.fill(poly(oval(6, -7, 1.8, 2.2)))
    if bark: m = [(10, 3), (24, 0), (22, 11), (10, 10)]; s.paper(blob(m)); s.fill(blob(m)); s.pen([[(36, -10), (46, -15)], [(38, -1), (50, -1)], [(36, 8), (45, 14)]], 3)
    s.pop(); s.pen([(17, -42), (24, -36), (32, -38)], 4)
BED = dict(rosa=(.22, 122, 'dots'), bell=(.4, 124, 'stripe'), stork=(.28, 118, 'check'), ruler=(.75, 112, None), otto=(.7, 126, None), dot=(.2, 96, 'dots'), pickle=(.25, 116, 'check'), finn=(.35, 164, 'net'))
def bed_(s, who, name):
    """Somebody lying in their own bed: 0, 0 is the bed's left end on the floor."""
    d, w, q = BED[who]; c = WHO[who]; eye = 'open' if name == 'bedup' else 'shut'; y = -34
    if who == 'finn': s.push(20, -58, .18)
    else: s.push(24, y - 12 - c['head'][0] * .55)
    s.push(0, 0, -1.35); p = Pose(eye=eye, mouth='flat'); hair(s, who, c, p, True); face(s, who, p, c); hair(s, who, c, p, False); s.pop(); s.pop()
    if who == 'finn': h = [(40, -66), (62, -84), (100, -80), (140, -84), (160, -92), (166, -86), (140, -58), (98, -48), (60, -52)]
    else: h = [(44, y + 23), (41, y - 6), (54, y - 27), (w * .62, y - 24), (w - 14, y - 27), (w + 2, y - 10), (w + 1, y + 24), (w * .7, y + 27)]
    z = blob(h); s.paper(z, .8); s.wash(z, d, pool=.8); s.pen(h, 1.6, closed=True)
    if q == 'check': s.pen([[(46 + i * 16, y - 22 + 2 * (i % 2)), (45 + i * 16, y + 23)] for i in range(1, int((w - 46) / 16))] + [[(47, y + j), (w, y + j + 1)] for j in (-12, 0, 12)], .8, 1)
    if q == 'stripe':
        for i in range(1, int((w - 46) / 14)): s.wash(s.stroke_path([(46 + i * 14, y - 22), (45 + i * 14, y + 24)], 5, taper=0), .5, wob=.3)
    if q == 'dots':
        for i in range(int((w - 60) / 13) * 2): s.wash(oval(58 + (i // 2) * 13, y + (4 if i % 2 else 16) - 14 + 4 * (i // 2 % 2), 2.6, 2.6), .8)
    s.pen([[(w * .6, y - 22), (w * .64, y)], [(w * .8, y - 24), (w * .78, y - 6)]] if q != 'net' else [[(70, -80), (76, -56)], [(120, -80), (116, -54)]], .9, 1.1)

def pack(items, W, out, listing, fmt='WEBP', q=88):
    """Shelves, tallest first. The list: name x y w h ox oy k (offset of the top left from the anchor, in house units)."""
    items = sorted(items, key=lambda t: -t[1].height); x = y = 2; row = 0; at = []
    for n, im, ox, oy, k in items:
        if x + im.width + 2 > W: x = 2; y += row + 3; row = 0
        at.append((n, im, x, y, ox, oy, k)); x += im.width + 3; row = max(row, im.height)
    H_ = (y + row + 5) // 4 * 4; sheet = Image.new('RGBA', (W, H_), (120, 117, 111, 0))
    for n, im, x, y, *_ in at: sheet.paste(im, (x, y))
    sheet.save(out, quality=q, method=6, exact=True) if out.endswith('webp') else sheet.save(out)
    with open(listing, 'w') as f:
        for n, im, x, y, ox, oy, k in at: f.write('%s %d %d %d %d %.2f %.2f %.3f\n' % (n, x, y, im.width, im.height, ox, oy, k))
    print(out, sheet.size, os.path.getsize(out) // 1024, 'KB')
SHY = dict(stork=dict(eye='down'), ruler=dict(eye='wide'), rosa=dict(eye='wide'), finn=dict(eye='wide'), dot=dict(eye='open', mouth='grin'), otto=dict(eye='down'), crumb=dict(eye='wide'), pickle=dict(eye='open', mouth='smile'), bell=dict(eye='shut'))
def big(who):
    """Caught, each in their own way: a finger on the lips, a salute, a shrug, hands clasped, a scratch of the head."""
    base = who.rstrip('2'); s = Sheet(240, 310, 4.2, hash_(who) % 97, -110, -290); hd = WHO[who]['head']; o = dict(mouth='flat', look=-.04); o.update(SHY[base])
    if base != 'bell': o['arm'] = (hd[0] * (1.05 if base not in ('dot', 'pickle') else 1.5), -hd[1] * (.62 if base not in ('dot', 'pickle') else .25)); o['hold'] = 1
    h = WHO[who]['h']; o.update(dict(finn=dict(arm=(hd[0] * .1, -hd[1] * 1.8), arm2=(-4, h * .4)), otto=dict(arm=(34, 34), arm2=(-6, h * .4)), rosa=dict(arm=(24, 16), arm2=(27, 19)), crumb=dict(arm=(44, 14), arm2=(-42, 14)), ruler=dict(arm=(22, 30), arm2=(25, 32))).get(base, {}))
    person(s, who, Pose(**o)); im, x, y = cut(s); return 'big_' + who, im, x, y, 4.2
if __name__ == '__main__':
    out = sys.argv[1]; what = sys.argv[2:] or ['people', 'past', 'big']; WHO.setdefault('dog', dict(h=60, head=(10, 10)))
    jobs = [(w, n, 1.7) for w in ('stork', 'ruler', 'rosa', 'finn', 'dot', 'otto', 'crumb', 'pickle', 'bell') for n in [q for q in poses(w) if not q.startswith('climb') or w in ('finn', 'dot')] + (['bed', 'bedup'] if w in BED else [])] + [('porter', n, 1.7) for n in ('stand', 'doze')]
    then = [(w + '2', n, 1.7) for w in ('rosa', 'finn', 'otto', 'crumb', 'pickle') for n in [q for q in poses(w + '2') if not q.startswith('climb') or w in ('finn', 'otto')] + (['bed', 'bedup'] if w in BED else [])] + [('dog', n, 1.7) for n in ('sit', 'bark')]
    with Pool(4) as p:
        if 'people' in what: pack(p.map(make, jobs, chunksize=4), 2048, out + '/people.webp', out + '/people.txt')
        if 'past' in what: pack(p.map(make, then, chunksize=4), 2048, out + '/past.webp', out + '/past.txt')
        if 'big' in what: pack(p.map(big, list(SHY) + [w + '2' for w in ('rosa', 'finn', 'otto', 'crumb', 'pickle')]), 2048, out + '/big.webp', out + '/big.txt', q=84)
