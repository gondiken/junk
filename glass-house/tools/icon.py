"""The icon: the ruby stone of the game before a rose window. icon.py stone.png android/res [preview.png]"""
import os, sys
from glass import *

BACK, SIZE = 108, 864           # units (= dp of an adaptive icon), pixels


def window():
    w = Window(BACK, BACK)
    c = BACK / 2
    P = lambda r, a: (c + r * np.cos(a), c + r * np.sin(a))
    w.pane([(0, 0), (BACK, 0), (BACK, BACK), (0, BACK)], '#0a2450', False)
    n = 8
    s = 2 * np.pi / n
    for i in range(n):
        a = i * s
        w.pane([P(20, a), P(90, a), P(90, a + s), P(20, a + s)], '#0f3f8f' if i % 2 else '#0b2f74', False, a)
        x, y = P(41, a + s / 2)
        w.circle(x, y, 6.4, '#24b4c4' if i % 2 else '#f2b43a', 40)
    for i in range(n):
        a = i * s
        w.pane([P(31, t) for t in np.linspace(a, a + s, 14)] + [P(8, t) for t in np.linspace(a + s, a, 8)], '#ffc95a', False, a)
        w.pane([P(10, a) + (1,), P(21, a - s * 0.32), P(31, a) + (1,), P(21, a + s * 0.32)], '#ffedb4')
    w.circle(c, c, 9, '#ffffff', 40)
    return w


def main(stone, res, preview=None):
    k = SIZE / BACK
    sun = lambda h, w: np.exp(-((np.hypot(*np.mgrid[-1:1:h * 1j, -1:1:w * 1j])) / 0.75) ** 2).astype(np.float32) * 0.75 + 0.42 + 0.05 * noise(h, w, h / 6, 4, 3)
    bg = window().render(k, lead=1.25, seed=5, back=sun, depth=0.5, bloom=0.10, light=1.15)[..., :3]
    # Behind the stone the window falls into shade a little, so the ruby reads first.
    y, x = np.mgrid[0:SIZE, 0:SIZE].astype(np.float32) / k
    bg *= (1 - 0.55 * np.exp(-(((x - 54) / 27) ** 2 + ((y - 70) / 13) ** 2) ** 1.3))[..., None]
    st = Image.open(stone).convert('RGBA')
    box = st.getbbox()
    st = st.crop(box)
    wd = int(54 * k)
    st = st.resize((wd, wd * st.height // st.width), Image.LANCZOS)
    fg = Image.new('RGBA', (SIZE, SIZE))
    fg.alpha_composite(st, ((SIZE - wd) // 2, int(54 * k - st.height * 0.50)))
    back = Image.fromarray((np.clip(bg, 0, 1) * 255).astype(np.uint8))
    full = back.convert('RGBA')
    full.alpha_composite(fg)
    for d, m in (('mdpi', 1), ('hdpi', 1.5), ('xhdpi', 2), ('xxhdpi', 3), ('xxxhdpi', 4)):
        p = os.path.join(res, 'mipmap-' + d)
        os.makedirs(p, exist_ok=True)
        n = int(108 * m)
        back.resize((n, n), Image.LANCZOS).save(p + '/icon_back.png')
        fg.resize((n, n), Image.LANCZOS).save(p + '/icon_front.png')
        q = int(48 * m)
        small = full.crop([int(18 * k), int(18 * k), int(90 * k), int(90 * k)]).resize((q * 4, q * 4), Image.LANCZOS)
        mask = Image.new('L', (q * 4, q * 4))
        ImageDraw.Draw(mask).ellipse([4, 4, q * 4 - 5, q * 4 - 5], fill=255)
        small.putalpha(mask)
        small.resize((q, q), Image.LANCZOS).save(p + '/icon.png')
    if preview:
        cut = full.crop([int(18 * k), int(18 * k), int(90 * k), int(90 * k)])
        im = Image.new('RGB', (1000, 600), '#d8dde4')
        for x0, q, rr in ((20, 540, 150), (600, 192, 96), (820, 96, 48), (820, 48, 13)):
            t = cut.resize((q, q), Image.LANCZOS)
            ma = Image.new('L', (q * 4, q * 4)); ImageDraw.Draw(ma).rounded_rectangle([0, 0, q * 4 - 1, q * 4 - 1], rr * 4, fill=255)
            im.paste(t, (x0, 30 if q != 48 else 200), ma.resize((q, q), Image.LANCZOS))
        im.save(preview)


if __name__ == '__main__':
    main(*sys.argv[1:])
