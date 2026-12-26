"""Sews the icon round the game's own skier: icon.py <skier picture from IconArt> <resource folder of the app> [preview]"""
import math
import os
import sys
import numpy as np
from PIL import Image
from scipy.ndimage import distance_transform_edt, gaussian_filter
from needle import dye, fill, hexc, sew
from patches import Piece, line

N = 1024
Z1 = np.zeros((1, 1), np.float32)


def ground():
    """A sky of long threads that swirl round the letter."""
    y, x = np.mgrid[0:N, 0:N].astype(np.float32)
    ang = np.arctan2(y - 420, x - 640) + 1.25 + 0.25 * np.sin(x / 130) * np.cos(y / 150)
    r = np.hypot(x - 640, y - 420)
    t = np.clip(r / 760, 0, 1)[..., None]
    c = hexc('49c6d2') * (1 - t) + hexc('1a86a2') * t
    c = c * (1 + 0.07 * np.sin(r / 27))[..., None]
    img = (c * 0.8).astype(np.float32)
    ids = np.zeros((N, N), np.int32)
    for k in range(2):
        sew(img, Z1, dye(fill(ids, ang, 62.0, 10.5, 3 + k), c.astype(np.float32), 0.05, 4 + k), shade=0.2)
    return np.clip(img, 0, 1)


def curve(p, n=16):
    """A smooth line through points."""
    p = np.array([p[0]] + p + [p[-1]], float)
    o = []
    for i in range(1, len(p) - 2):
        a, b, c, d = p[i - 1:i + 3]
        for t in np.linspace(0, 1, n, endpoint=False):
            o.append(0.5 * (2 * b + (c - a) * t + (2 * a - 5 * b + 4 * c - d) * t * t + (3 * b - a - 3 * c + d) * t ** 3))
    return np.array(o + [p[-2]])


def side(q, off):
    d = np.gradient(q, axis=0)
    d /= np.linalg.norm(d, axis=1)[:, None]
    return q + np.stack([-d[:, 1], d[:, 0]], 1) * off


def letter(skier):
    p = Piece(N, N)
    q = curve([(742, 330), (660, 262), (540, 244), (428, 282), (384, 372), (440, 456), (548, 508), (656, 570), (690, 668), (632, 760), (520, 800), (400, 786)])
    p.sew(line(p, [tuple(v) for v in q], 146), 'fff8ea', w=9, light=1.16)
    for off in (-27, 27):
        track = side(q, off)
        m = line(p, [tuple(v) for v in track], 20)
        p.sew(m, '23408a', w=7.5, light=1.12)
    img, a = p.img, p.a
    # The skier, with a shadow on the cloth.
    s = Image.open(skier)
    box = s.getbbox()
    s = s.crop(box)
    k = 490 / s.height
    s = s.resize((int(s.width * k), 490), Image.LANCZOS)
    f = np.asarray(s).astype(np.float32) / 255
    lay = np.zeros((N, N, 4), np.float32)
    x0, y0 = 222, 352
    lay[y0:y0 + f.shape[0], x0:x0 + f.shape[1]] = f
    sh = gaussian_filter(np.roll(np.roll(lay[..., 3], 16, 0), 12, 1), 9) * 0.45
    img = img * (1 - sh)[..., None]
    a = np.maximum(a, sh * (1 - a) * 0.9 + a)
    fa = lay[..., 3:]
    img = img * (1 - fa) + np.clip(lay[..., :3] * 1.22, 0, 1)
    return np.clip(np.dstack([img, np.maximum(a, lay[..., 3])]), 0, 1)


def shade_under(back, top):
    d = gaussian_filter(np.roll(np.roll(top[..., 3], 10, 0), 6, 1), 12) * 0.42
    return back * (1 - d)[..., None]


def put(img, path, size):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    Image.fromarray((np.clip(img, 0, 1) * 255 + 0.5).astype(np.uint8)).resize((size, size), Image.LANCZOS).save(path)


def main(skier, res, preview=None):
    back, top = ground(), letter(skier)
    under = shade_under(back, top)
    whole = under * (1 - top[..., 3:]) + top[..., :3] * top[..., 3:]
    for name, k in (('mdpi', 1), ('hdpi', 1.5), ('xhdpi', 2), ('xxhdpi', 3), ('xxxhdpi', 4)):
        put(under, '%s/mipmap-%s/icon_back.png' % (res, name), int(108 * k))
        put(top, '%s/mipmap-%s/icon_front.png' % (res, name), int(108 * k))
        # Older phones: the middle of it as a round patch with a sewn edge.
        c = whole[128:896, 128:896]
        p = Piece(768, 768)
        y, x = np.mgrid[0:768, 0:768].astype(np.float32)
        m = np.clip(376 - np.hypot(x - 384, y - 384), 0, 1)
        p.img, p.a = c.astype(np.float32).copy(), m
        p.rim(m, 'f7eedd', 11, 30)
        put(np.dstack([p.img, p.a]), '%s/mipmap-%s/icon.png' % (res, name), int(48 * k))
        if preview and k == 4:
            os.makedirs(preview, exist_ok=True)
            put(np.dstack([p.img, p.a]), preview + '/icon.png', 768)
            put(whole[171:853, 171:853], preview + '/square.png', 512)


if __name__ == '__main__':
    main(*sys.argv[1:])
