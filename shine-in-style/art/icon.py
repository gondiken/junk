"""The icon: a flame laid in gold on the night. Usage: icon.py"""
import numpy as np, cv2, sys
from tess import *
from figure import C, GOLDS, WHITE, ell
from rooms import fans
S = 3.0; K = 160
def paint(back):
    b = Paint(0, 0, S, S, K); rng = np.random.default_rng(2)
    if back:
        yy, xx = np.mgrid[0:b.H, 0:b.W]; X = xx / K; Y = S - yy / K
        b._put(np.ones((b.H, b.W), np.uint8), col=[C(c) for c in ('0c1a44', '12265c', '1a3474', '24468e')], size=.105, mat=GLASS, tone=lambda x, y, d: 2.9 - np.hypot(x - 1.5, y - 1.4) * 1.9, bone=0, field=lambda P: np.hypot(X - 1.5, Y - 1.35) * K, aspect=1.)
        for i in range(16):
            a = i * 2 * np.pi / 16 + .1; w = .075 if i % 2 else .11; r0, r1 = .86, 1.10 if i % 2 else 1.32; b.fill([[1.5 + np.cos(a - w) * r0, 1.4 + np.sin(a - w) * r0], [1.5 + np.cos(a - w * .7) * r1, 1.4 + np.sin(a - w * .7) * r1], [1.5 + np.cos(a + w * .7) * r1, 1.4 + np.sin(a + w * .7) * r1], [1.5 + np.cos(a + w) * r0, 1.4 + np.sin(a + w) * r0]], GOLDS, .10, GOLD)
    else:
        f = curve([[1.5, 2.36], [1.66, 2.0], [1.95, 1.62], [2.03, 1.28], [1.86, .95], [1.5, .82], [1.14, .95], [.97, 1.28], [1.1, 1.62], [1.36, 1.95]])
        g = curve([[1.5, 1.95], [1.62, 1.66], [1.76, 1.36], [1.68, 1.08], [1.5, 1.0], [1.32, 1.08], [1.24, 1.36], [1.40, 1.68]])
        h = curve([[1.5, 1.62], [1.6, 1.36], [1.58, 1.16], [1.5, 1.1], [1.42, 1.16], [1.4, 1.36]])
        b.fill(f, [C('c8281c'), C('e0461c'), C('f07022')], .10); b.fill(g, [C('ffb428'), C('ffcc50'), C('ffd870')], .095, GOLD); b.fill(h, [C('fff2c8'), C('ffffff')], .08)
        b.fill([[1.05, .66], [1.95, .66], [1.80, .84], [1.20, .84]], GOLDS, .10, GOLD)
    return b.stones(3)
def draw(st, px, clear):
    z = px * 2 / S; im = np.zeros((px * 2, px * 2, 4), np.uint8); im[...] = (0, 0, 0, 0) if clear else (16, 8, 8, 255)
    if clear:
        for q in st: cv2.fillPoly(im, [np.round(cv2.boxPoints(((q[0] * z, (S - q[1]) * z), ((q[3] + .05) * z, (q[4] + .05) * z), -np.degrees(q[2])))).astype(np.int32)], (16, 8, 10, 255))
    r = np.random.default_rng(1)
    for q in st:
        k = r.uniform(.84, 1.16) * (1.12 if q[8] == GOLD else 1); c = [int(min(255, max(0, v * (255 if max(q[5:8]) <= 1.01 else 1)) * k)) for v in (q[7], q[6], q[5])]
        cv2.fillPoly(im, [(cv2.boxPoints(((float(q[0] * z), float((S - q[1]) * z)), (float(q[3] * z * .90), float(q[4] * z * .90)), -float(np.degrees(q[2])))) * 8).astype(np.int32)], (*c, 255), cv2.LINE_AA, 3)
    return cv2.resize(im, (px, px), interpolation=cv2.INTER_AREA)
B, F = paint(True), paint(False)
for d, s in (('mdpi', 48), ('hdpi', 72), ('xhdpi', 96), ('xxhdpi', 144), ('xxxhdpi', 192)):
    n = s * 9 // 4; b, f = draw(B, n, False), draw(F, n, True); cv2.imwrite(f'../android/res/mipmap-{d}/icon_back.png', b[..., :3]); cv2.imwrite(f'../android/res/mipmap-{d}/icon_front.png', f)
    a = f[..., 3:] / 255.; o = b[..., :3] * (1 - a) + f[..., :3] * a; m = n // 6; o = o[m:n - m, m:n - m]; o = cv2.resize(o.astype(np.uint8), (s, s), interpolation=cv2.INTER_AREA); y, x = np.mgrid[0:s, 0:s] + .5; r = s * .22; q = np.hypot(np.maximum(np.abs(x - s / 2) - s / 2 + r, 0), np.maximum(np.abs(y - s / 2) - s / 2 + r, 0)); cv2.imwrite(f'../android/res/mipmap-{d}/icon.png', np.dstack([o, np.clip((r - q + .5) * 255, 0, 255)]).astype(np.uint8))
    if s == 192: cv2.imwrite('/tmp/icon.png', cv2.resize(o, (512, 512), interpolation=cv2.INTER_CUBIC)); cv2.imwrite('../build/icon-512.png', cv2.resize(draw(np.concatenate([B, F]), 768, False)[128:640, 128:640, :3], (512, 512)))
