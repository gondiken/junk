"""Cuts every piece and packs them: assets/art.jpg (light), assets/art.png (outline), assets/art.txt (where each piece is and its
joint), assets/tile.png (what the ground is patterned with). Usage: python3 tools/make_art.py [folder]"""
import os, sys
os.environ.setdefault('OPENBLAS_NUM_THREADS', '1')
import numpy as np, cv2
from PIL import Image
from scipy import ndimage
from scenery import *

OUT = sys.argv[1] if len(sys.argv) > 1 else 'assets'
W, H = 4096, 2048


def everything():
    l = sheep('sheep') + sheep('dark', dark=True) + sheep('lamb', lamb=True) + ram() + goat() + goose() + wolf() + shepherd()
    for n, b in BREEDS: l += dog(n, b)
    l += [lantern('lamp.0', 0), lantern('lamp.1', 1), lantern('lamp.2', 1, gold=True)] + neckwear() + flockwear() + scenery()
    return l


def blob_piece():
    y, x = np.mgrid[0:64, 0:64]; d = np.hypot(x - 31.5, y - 31.5) / 31; a = np.clip(1 - d, 0, 1); a = a * a * (3 - 2 * a)
    return np.dstack([np.full((64, 64, 3), 255.), a * 255]).astype(np.uint8)


def pack(items):
    """Skyline packing, tallest first."""
    sky = [(0, 0, W)]; at = {}
    for i in sorted(range(len(items)), key=lambda i: -items[i][1].shape[0]):
        h, w = items[i][1].shape[:2]; h += 6; w += 6; best = None
        for k in range(len(sky)):
            x = sky[k][0]
            if x + w > W: break
            y, j, left = 0, k, w
            while left > 0: y = max(y, sky[j][1]); left -= sky[j][2]; j += 1
            if best is None or y < best[1]: best = (x, y)
        x, y = best; at[i] = (x + 3, y + 3); assert y + h <= H, ('full', i, len(items)); new = []
        for (sx, sy, sw) in sky:
            if sx + sw <= x or sx >= x + w: new.append((sx, sy, sw)); continue
            if sx < x: new.append((sx, sy, x - sx))
            if sx + sw > x + w: new.append((x + w, sy, sx + sw - x - w))
        new.append((x, y + h, w)); sky = sorted(new)
    return at


def periodic(n, cell, seed):
    r = np.random.RandomState(seed); f = np.fft.fft2(r.randn(n, n)); k = np.hypot(*np.meshgrid(np.fft.fftfreq(n), np.fft.fftfreq(n))); g = np.real(np.fft.ifft2(f * np.exp(-(k * cell) ** 2 * 2)))
    return np.clip(.5 + g / g.std() * .19, 0, 1)


def tile():
    n = 1024; r = random.Random(5); mott = periodic(n, 150, 1) * .55 + periodic(n, 46, 2) * .3 + periodic(n, 14, 3) * .15; mott = (mott - mott.min()) / (mott.max() - mott.min())
    def wrap(draw):
        s = skia.Surface.MakeRasterN32Premul(n * 2, n * 2); c = s.getCanvas(); c.scale(2, 2); p = skia.Paint(AntiAlias=True, Color=skia.ColorBLACK)
        for (path, x, y, a) in draw:
            for dx in (-n, 0, n):
                for dy in (-n, 0, n):
                    if -90 < x + dx < n + 90 and -90 < y + dy < n + 90: c.drawPath(place(path, x + dx, y + dy, a), p)
        m = s.makeImageSnapshot().toarray(colorType=skia.kRGBA_8888_ColorType)[..., 3].astype(np.float32); return cv2.resize(m, (n, n), interpolation=cv2.INTER_AREA) / 255
    # Grass: little fans of three cuts, in loose rows. One tile is 8 units.
    g = []; m = 11
    for j in range(m):
        for i in range(m):
            x, y = (i + .5 * (j % 2) + r.uniform(-.28, .28)) * n / m, (j + r.uniform(-.28, .28)) * n / m
            if r.random() < .30: continue
            for k in (-1, 0, 1): g.append((comma(17 - 4 * abs(k), 3.6, .2 * k), x + 5 * k, y, -math.pi / 2 + .42 * k))
    # Water: rows of scales, as carvers cut waves.
    w = []; m = 12
    for j in range(m * 2):
        for i in range(m): w.append((crescent(n / m * .54, 5.5, -2.75, -.39), (i + .5 * (j % 2)) * n / m, (j + .7) * n / m / 2, 0)); w.append((crescent(n / m * .30, 4.5, -2.6, -.54), (i + .5 * (j % 2)) * n / m, (j + .7) * n / m / 2, 0))
    x = np.arange(n); weave = (.5 + .5 * np.sin(x * 2 * np.pi / 4)[None, :]) * .5 + (.5 + .5 * np.sin(x * 2 * np.pi / 4)[:, None]) * .5; weave = weave * .4 + periodic(n, 5, 9) * .35 + (periodic(n, 3, 10) * .25)
    return np.dstack([mott, wrap(g), wrap(w), np.clip(weave, 0, 1)])


if __name__ == '__main__':
    parts = render_all(everything()); names = [p.name for p in parts]; assert len(set(names)) == len(names), [n for n in names if names.count(n) > 1]
    def trim(p):
        ys, xs = np.where(p.img[..., 3] > 2); y0, y1, x0, x1 = max(0, ys.min() - 2), ys.max() + 3, max(0, xs.min() - 2), xs.max() + 3
        return (p.name, p.img[y0:y1, x0:x1], p.pivot[0] - x0, p.pivot[1] - y0, p.scale, getattr(p, 'wide', 0))
    items = [trim(p) for p in parts] + [('blob', blob_piece(), 32, 32, 64, 0)]
    print(sum(i[1].shape[0] * i[1].shape[1] for i in items) / 1e6, 'Mpx of', W * H / 1e6)
    at = pack(items); rgb = np.zeros((H, W, 3), np.uint8); al = np.zeros((H, W), np.uint8); lines = []
    for i, (n, im, px, py, sc, wd) in enumerate(items):
        x, y = at[i]; h, w = im.shape[:2]; rgb[y:y + h, x:x + w] = im[..., :3]; al[y:y + h, x:x + w] = im[..., 3]; lines.append('%s %d %d %d %d %.2f %.2f %g %g' % (n, x, y, w, h, px, py, sc, wd))
    near = ndimage.distance_transform_edt(al < 40, return_distances=False, return_indices=True); rgb = rgb[near[0], near[1]]
    Image.fromarray(rgb).save(OUT + '/art.jpg', quality=90, subsampling=0); Image.fromarray(al).save(OUT + '/art.png'); open(OUT + '/art.txt', 'w').write('\n'.join(lines) + '\n')
    Image.fromarray((tile() * 255).astype(np.uint8)).save(OUT + '/tile.png')
    os.system('ls -l ' + OUT)
