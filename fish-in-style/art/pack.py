"""Packs the prints into the game's files. usage: pack.py BUILD_DIR ASSETS_DIR"""
import glob
import os
import sys
import numpy as np
from PIL import Image

B, OUT = sys.argv[1], sys.argv[2]


def line_sheet():
    """Soft strokes, a ring, dots: what the game draws itself. Each row of a stroke runs along it."""
    o = {}
    def sp(n, d):
        d = np.clip(d, 0, 1)
        z = np.zeros_like(d)
        o[n] = Image.fromarray((np.stack([np.ones_like(d) * 0.98, z, z, d], -1) * 255).astype(np.uint8), 'RGBA')
    v = np.abs(np.linspace(-1, 1, 64))[:, None] * np.ones((1, 64))
    sp('stroke', np.clip((0.72 - v) / 0.22, 0, 1))
    sp('soft', np.clip(1 - v, 0, 1) ** 1.6)
    y, x = np.mgrid[-1:1:128j, -1:1:128j]
    r = np.hypot(x, y)
    sp('dot', np.clip((0.9 - r) / 0.08, 0, 1))
    sp('glow', np.clip(1 - r, 0, 1) ** 2)
    sp('ring', np.exp(-((r - 0.80) / 0.055) ** 2))
    sp('bubble', np.exp(-((r - 0.80) / 0.07) ** 2) + 0.22 * (r < 0.8) * r ** 2 + np.exp(-(np.hypot(x + .35, y + .38) / 0.14) ** 2))
    # Rods: bamboo with rings, split cane, whalebone, a twig, glass. Length runs along x, thick end left.
    t = np.linspace(0, 1, 1024)[None]
    vv = np.linspace(-1, 1, 40)[:, None]
    rng = np.random.default_rng(3)
    for i, n in enumerate(('rod_twig', 'rod_bamboo', 'rod_cane', 'rod_bone', 'rod_glass')):
        w = 0.80 - 0.30 * t
        if i == 0:
            w = w * (1 + 0.16 * np.sin(t * 40) + 0.12 * np.sin(t * 93))
        d = np.clip((w - np.abs(vv)) / 0.12, 0, 1)
        k = np.full_like(d, 0.88)
        if i == 1:
            for c in np.arange(0.10, 1, 0.115):
                d = np.maximum(d, np.clip((w * 1.22 - np.abs(vv)) / 0.12, 0, 1) * (np.abs(t - c) < 0.006))
                k = k * (1 - 0.75 * np.exp(-((t - c - 0.010) / 0.003) ** 2))
        if i == 2:
            k = k * (0.75 + 0.25 * np.sign(np.sin(t * 260 + vv * 3)))
        if i == 3:
            k = 0.62 + 0.36 * np.abs(vv) + 0.2 * np.sin(t * 90) ** 8
        if i == 4:
            k = 0.45 + 0.55 * np.exp(-((vv + 0.2) / 0.22) ** 2)
        k = np.broadcast_to(k, d.shape)
        z = np.zeros_like(d)
        o[n] = Image.fromarray((np.clip(np.stack([k, z, z, d], -1), 0, 1) * 255).astype(np.uint8), 'RGBA')
    return o


def bleed(im):
    """Density just outside a shape takes the shape's own, so that small copies keep clean edges."""
    a = np.asarray(im).astype(np.float32) / 255
    from scipy.ndimage import gaussian_filter
    c = a[..., 3]
    for ch in (0, 1, 2):
        w = gaussian_filter(c, 3) + 1e-4
        f = gaussian_filter(a[..., ch] * c, 3) / w
        a[..., ch] = np.where(c > 0.5, a[..., ch], f * (1 - c * 2).clip(0, 1) + a[..., ch] * (c * 2).clip(0, 1))
    return Image.fromarray((a.clip(0, 1) * 255).astype(np.uint8), 'RGBA')


def straight(im):
    """Plants and people are stored as density over nothing; the game wants density where there is cover."""
    a = np.asarray(im).astype(np.float32) / 255
    d, c = a[..., 0], a[..., 3]
    k = np.where(c > 0.004, d / np.maximum(c, 0.004), 0)
    # Thin things keep their thinness in the cover, their brightness in the density.
    a[..., 0] = np.clip(np.maximum(k, d), 0, 1)
    return Image.fromarray((a.clip(0, 1) * 255).astype(np.uint8), 'RGBA')


def hull(im):
    """A hull hides whoever sits in it: covered all over, also where its seams let the blue through."""
    from scipy.ndimage import binary_closing, binary_erosion, binary_fill_holes, gaussian_filter
    a = np.asarray(im).astype(np.float32) / 255
    s = np.pad(a[..., 3] > 0.3, 12)
    s = binary_erosion(binary_fill_holes(binary_closing(s, iterations=8)), iterations=2)[12:-12, 12:-12]
    c = np.maximum(a[..., 3], gaussian_filter(s.astype(np.float32), 1))
    d = np.asarray(straight(im)).astype(np.float32)[..., 0] / 255 * a[..., 3]
    a[..., 0] = np.where(c > 0.004, d / np.maximum(c, 0.004), 0)
    a[..., 3] = c
    return Image.fromarray((a.clip(0, 1) * 255).astype(np.uint8), 'RGBA')


def pack(items, size, name, index, sheet):
    im = Image.new('RGBA', (size, size + 200))
    x = y = row = 0
    for n, p in sorted(items.items(), key=lambda q: -q[1].height):
        if x + p.width + 4 > size:
            x, y, row = 0, y + row + 4, 0
        if y + p.height > size + 200:
            sys.exit('%s is full at %s' % (name, n))
        im.paste(p, (x, y))
        index.append('%s %d %d %d %d %d' % (n, sheet, x, y, p.width, p.height))
        x += p.width + 4
        row = max(row, p.height)
    im.crop((0, 0, size, y + row)).save(OUT + '/' + name + '.png')
    print(name, 'used to', y + row, 'of', size)


index = []
things = line_sheet()
people = {os.path.basename(f)[:-4]: Image.open(f) for f in glob.glob(B + '/people/*.png')}
big = {n: hull(p) if n.startswith('boat') else straight(p) for n, p in people.items() if n.startswith('boat') or n in ('jetty',)}
small = {n: straight(p) for n, p in people.items() if n not in big}
small.update(things)
pack(small, 2304, 'people', index, 0)
plants = {os.path.basename(f)[:-4]: straight(Image.open(f)) for f in glob.glob(B + '/plants/*.png')}
for n in ('rock', 'ruin', 'roots'):
    # Their feet sink into the sand.
    a = np.asarray(plants[n]).astype(np.float32)
    h, w = a.shape[:2]
    x = np.arange(w)
    edge = h * (0.90 + 0.05 * np.sin(x / w * 9) + 0.03 * np.sin(x / w * 31))
    a[..., 3] *= np.clip((edge[None] - np.arange(h)[:, None]) / (h * 0.10), 0, 1)
    plants[n] = Image.fromarray(a.astype(np.uint8), 'RGBA')
a = np.asarray(plants['reeds']).astype(np.float32)
h = a.shape[0]
a[..., 3] *= np.clip((h - np.arange(h)[:, None]) / (h * 0.13), 0, 1) ** 1.3
plants['reeds'] = Image.fromarray(a.astype(np.uint8), 'RGBA')
pack(plants, 2304, 'plants', index, 1)
big['title'] = straight(Image.open(B + '/misc/title.png'))
big['font'] = Image.open(B + '/misc/font.png')
pack(big, 2700, 'boats', index, 2)
thumbs = {}
os.makedirs(OUT + '/fish', exist_ok=True)
for f in glob.glob(B + '/fish/*.png'):
    p = bleed(Image.open(f))
    p.save(OUT + '/fish/' + os.path.basename(f))
    thumbs['t_' + os.path.basename(f)[:-4]] = p.resize((340, 170), Image.LANCZOS)
pack(thumbs, 1408, 'thumbs', index, 3)
Image.open(B + '/misc/paper.png').save(OUT + '/paper.png')
open(OUT + '/index.txt', 'w').write('\n'.join(index) + '\n--font\n' + open(B + '/misc/font.txt').read())
