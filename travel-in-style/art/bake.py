"""Paints everything into ../assets: bake.py [people|land|memories|parts|bus|font] (all without a word).
A picture is a jpg with its colours and a png with its cover; sheets come with a list: name x y w h ox oy, the offset of the cut piece."""
import os
import sys
import subprocess
from multiprocessing import Pool
import numpy as np
import skia
from PIL import Image
import people as P
import land as L
import things as T
import bus as B
import memories as M
from paint import Sheet, dark

OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'assets')


def save(im, name, q=84, cover=True):
    im.convert('RGB').save('%s/%s.jpg' % (OUT, name), quality=q, subsampling=0)
    if cover: im.getchannel('A').save('%s/%s.png' % (OUT, name))


def pack(items, width, name, q=84):
    """items: name -> picture. Rows of falling height."""
    cut = {}
    for n, im in items.items():
        b = im.getchannel('A').point(lambda v: 255 if v > 3 else 0).getbbox() or (0, 0, 1, 1)
        b = (max(0, b[0] - 3), max(0, b[1] - 3), min(im.width, b[2] + 3), min(im.height, b[3] + 3))
        cut[n] = (im.crop(b), b)
    x = y = h = 0
    at = {}
    for n in sorted(cut, key=lambda n: -cut[n][0].height):
        i = cut[n][0]
        if x + i.width > width: x, y, h = 0, y + h + 4, 0
        at[n] = (x, y); x += i.width + 4; h = max(h, i.height)
    H = (y + h + 3) // 4 * 4
    o = Image.new('RGBA', (width, H), (150, 120, 110, 0))
    for n, (x, y) in at.items(): o.paste(cut[n][0], (x, y))
    save(o, name, q)
    with open('%s/%s.txt' % (OUT, name), 'w') as f:
        for n, (x, y) in at.items(): i, b = cut[n]; f.write('%s %d %d %d %d %d %d %d %d\n' % (n, x, y, i.width, i.height, b[0], b[1], items[n].width, items[n].height))
    return o.size


# Those who are never seen on a seat, or only there.
ONLY = {'josef': ('sit', 'up', 'out'), 'felix': ('sit', 'up', 'out'), 'you': ('stand', 'sup', 'dance', 'dance2', 'pair')}


def person(n):
    it = {}
    for p in ('sit', 'stand') if n == 'goat' else ('sit', 'up', 'out', 'stand', 'sup', 'dance', 'dance2', 'pair'):
        if p not in ONLY.get(n, ()): it[p] = P.bodyof(n, p).image()
    for p, l in P.DOES.items():
        if n in l: it[p] = P.bodyof(n, p).image()
    if n in P.DOES['play']: it['over'] = P.instrument(n).image()
    if n not in ('goat', 'josef', 'felix'): it['shin'] = P.shin(n).image()
    for t, ms in ((0, ('calm', 'blink', 'talk', 'glad')), (1, ('calm', 'blink', 'talk', 'glad', 'sad', 'wow'))):
        for m in ms: it['%s%d' % (m, t)] = P.headof(n, t, m).image()
    return n, pack(it, 1024, 'who_' + n, 76)


def loop(im, n=110):
    """The strokes run on over the edge where the band meets itself again; things that stand there are left alone."""
    from scipy.ndimage import gaussian_filter1d
    a = np.asarray(im).astype(np.float32); c = a[..., :3]
    l, r = c[:, :n].copy(), c[:, ::-1][:, :n].copy()
    same = np.clip(1.6 - np.abs(l[:, :14].mean(1) - r[:, :14].mean(1)).max(-1) / 26, 0, 1) * (a[:, 0, 3] > 200) * (a[:, -1, 3] > 200)
    w = gaussian_filter1d(same, 3)[:, None] * (np.cos(np.linspace(0, np.pi, n)) * .25 + .25)[None]
    a[:, :n, :3] = l + (r - l) * w[..., None]
    a[:, -n:, :3] = (r + (l - r) * w[..., None])[:, ::-1]
    return Image.fromarray(np.clip(a + .5, 0, 255).astype(np.uint8), 'RGBA')


def region(n):
    f, m, g, s, k = L.REGIONS[n]()
    save(k.image(), 'sky_' + n, 82, False)
    for b, i in (('far', f), ('mid', m), ('near', g), ('set', s)): save(i.image() if b == 'set' else loop(i.image()), b + '_' + n, 80)
    w, h = 1080, 1500
    c = Image.new('RGBA', (w, h)); z = lambda i, a, b: i.image().resize((a, b), 1)
    c.alpha_composite(z(k, 1080, 1500), (0, 0)); c.alpha_composite(z(f, *L.FAR).crop((0, 0, 1080, 720)), (0, 250)); c.alpha_composite(z(m, *L.MID).crop((0, 0, 1080, 800)), (0, 460)); c.alpha_composite(z(g, *L.NEAR).crop((0, 0, 1080, 440)), (0, 1060))
    t = z(s, *L.SET); off = {'village': 180, 'tunnel': 260, 'houses': 60, 'forest': 300, 'sea': 100}.get(n, 60); c.alpha_composite(t.crop((off, 0, off + 1080, 1150)), (0, 296))
    c.crop((0, 100, 1080, 1420)).resize((360, 440), 1).convert('RGB').save('%s/thumb_%s.jpg' % (OUT, n), quality=86, subsampling=0)
    return n


def cave():
    """The tunnel from inside."""
    b = L.Band(2160, 1700, .6); b.fill(B.box(-40, -40, 2200, 1740), '#5f5a78', ang=2, vary=.12)
    for j in range(15):
        for i in range(9): b.each(120 + i * 240 + (j % 2) * 120, 130, lambda s: (s.fill(L.blob((-112, 34), (-114, -40), (-60, -50), (100, -48), (114, -30), (112, 40), (0, 50)), L.mix('#7a748e', '#5a5474', L.R.random()), ang=5), s.dry(L.box(-110, 10, 116, 54), '#2b2640', ang=4, much=.55, soft=12)), 60 + j * 112, 1, i + j * 11)
    return b


def bus():
    k = B.back().image(); f = B.front().image(); w = B.wheel().image()
    # The dusty bus is the whole of it under one coat.
    d = Image.new('RGBA', k.size); d.alpha_composite(k); [d.alpha_composite(w, (x - 80, 860)) for x in (300, 900)]; d.alpha_composite(f)
    a = np.asarray(d).astype(np.float32) / 255
    s = Sheet(1080, 1020, 1); s.fill(B.box(-20, -20, 1100, 1040), '#8f8078', ang=4, vary=.10); s.dry(B.box(-20, -20, 1100, 500), '#b3a59a', ang=8, much=.5, soft=60); s.dry(B.box(-20, 500, 1100, 1040), '#5f5458', ang=5, much=.55, soft=60)
    c = s.c * .84 + a[..., :3].mean(-1, keepdims=True) * np.array([.9, .8, .75]) * .16
    al = L.gaussian_filter(np.where(a[..., 3] > .4, 1, 0).astype(np.float32), 2)
    # Windows of the dusty bus are covered as well.
    from scipy.ndimage import binary_fill_holes
    al = np.maximum(al, L.gaussian_filter(binary_fill_holes(a[..., 3] > .4).astype(np.float32), 1.5))
    dust = Image.fromarray((np.dstack([np.clip(c, 0, 1), np.clip(al, 0, 1)]) * 255).astype(np.uint8), 'RGBA')
    sl = Sheet(640, 640, .9); L.sails(sl)
    return pack({'back': k, 'front': f, 'wheel': w, 'dust': dust, 'drift': T.drift().image(), 'sails': sl.image()}, 2190, 'bus', 86)


def parts():
    it = {n: f().image() for n, f in T.THINGS.items()}
    for n in P.NAMES: h = P.headof(n, 0, 'calm', 200).image(); it['h_' + n] = h.resize((150, 169), 1)
    print('parts', pack(it, 2048, 'parts', 88)); save(T.lens().image(), 'lens', 90); save(T.grain().image(), 'grain', 90); save(cave().image(), 'cave', 80, False)


def memory(n): save(M.ALL[n]().image().resize((840, 630), 1), 'mem_' + n, 76, False); return n


def font():
    d = os.path.dirname(os.path.abspath(__file__)) + '/fonts/'
    chars = [chr(c) for c in range(32, 127)] + list('’“”…é×')
    im = Image.new('L', (1024, 1024)); x = y = h = 0; out = []
    s = skia.Surface.MakeRaster(skia.ImageInfo.Make(1024, 1024, skia.kRGBA_8888_ColorType, skia.kPremul_AlphaType)); c = s.getCanvas(); x, y, h = 4, 4, 0
    for i, (f, z) in enumerate((('andika-latin-400-normal', 58), ('andika-latin-700-normal', 58), ('lilita-one-latin-400-normal', 76))):
        t = skia.Font(skia.Typeface.MakeFromFile(d + f + '.ttf'), z); t.setEdging(skia.Font.Edging.kAntiAlias); t.setSubpixel(True)
        for ch in chars:
            g = t.textToGlyphs(ch); b = t.getBounds(g)[0]; w = t.getWidths(g)[0]
            a, e = int(np.floor(b.left())) - 2, int(np.floor(b.top())) - 2; W, H = int(np.ceil(b.right())) + 2 - a, int(np.ceil(b.bottom())) + 2 - e
            if x + W + 4 > 1024: x, y, h = 4, y + h + 4, 0
            c.drawString(ch, x - a, y - e, t, skia.Paint(AntiAlias=True, Color=0xffffffff)); out.append('%d %d %d %d %d %d %d %d %.2f' % (i, ord(ch), x, y, W, H, a, e, w)); x += W + 4; h = max(h, H)
    print('font', y + h); Image.fromarray(s.toarray()[:, :, 3]).save(OUT + '/font.png'); open(OUT + '/font.txt', 'w').write('\n'.join(out))


if __name__ == '__main__':
    what = sys.argv[1:] or ['people', 'land', 'memories', 'parts', 'bus', 'font']
    with Pool(4) as p:
        if 'people' in what: print(p.map(person, P.NAMES, 1))
        if 'land' in what: print(p.map(region, list(L.REGIONS), 1))
        if 'memories' in what: print(p.map(memory, list(M.ALL), 1))
        j = [p.apply_async(f) for k, f in (('bus', bus), ('parts', parts), ('font', font)) if k in what]
        [print(q.get()) for q in j]
