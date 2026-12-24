"""The name in leaded glass; the o of House is the target. letters.py out.png font.ttf"""
import sys
from fontTools.ttLib import TTFont
from fontTools.pens.recordingPen import DecomposingRecordingPen
from shapely.geometry import Polygon
from glass import *


def outline(font, ch):
    gs = font.getGlyphSet()
    n = font.getBestCmap()[ord(ch)]
    pen = DecomposingRecordingPen(gs)
    gs[n].draw(pen)
    out, cur = [], []
    for op, a in pen.value:
        if op == 'moveTo':
            cur = [a[0]]
        elif op == 'lineTo':
            cur.append(a[0])
        elif op == 'curveTo':
            p0 = cur[-1]
            for t in np.linspace(0, 1, 9)[1:]:
                cur.append(tuple((1 - t)**3 * np.array(p0) + 3 * (1 - t)**2 * t * np.array(a[0]) + 3 * (1 - t) * t * t * np.array(a[1]) + t**3 * np.array(a[2])))
        elif op == 'qCurveTo':
            pts = list(a)
            p0 = cur[-1]
            for i in range(len(pts) - 1):
                c = pts[i]
                e = pts[i + 1] if i == len(pts) - 2 else ((pts[i][0] + pts[i + 1][0]) / 2, (pts[i][1] + pts[i + 1][1]) / 2)
                for t in np.linspace(0, 1, 7)[1:]:
                    cur.append(tuple((1 - t)**2 * np.array(p0) + 2 * (1 - t) * t * np.array(c) + t * t * np.array(e)))
                p0 = e
        else:
            out.append(cur)
    return out, gs[n].width


def area(p):
    p = np.array(p)
    x, y = p[:, 0], p[:, 1]
    return 0.5 * np.sum(x * np.roll(y, -1) - np.roll(x, -1) * y)


def logo(font, scale):
    f = TTFont(font)
    k = 62 / f['head'].unitsPerEm
    w = Window(200, 124)
    A, B, C = ('#f6f3e6', '#d6e8f2', '#a9cfe8'), ('#d6e8f2', '#f6f3e6', '#bcd9ec'), ('#fbe9b8', '#f6f3e6', '#d6e8f2')
    cols = {'Glass': [A, B, C, A, B], 'House': [C, None, A, B, A]}
    for li, (word, x0, base) in enumerate((('Glass', 20, 50), ('House', 14, 108))):
        x = x0
        kk = k * 1.14
        for ch, c in zip(word, cols[word]):
            o, adv = outline(f, ch)
            if c is None:
                cx, cy, r = x + 15.5, base - 14.5, 15.5
                n = 10
                for i in range(n):
                    a = i * 2 * np.pi / n
                    w.pane([(cx + r * np.cos(t), cy + r * np.sin(t)) for t in np.linspace(a, a + 2 * np.pi / n, 6)] + [(cx, cy)], ['#1f55a8', '#2f78c8'][i % 2], False)
                w.circle(cx, cy, 10.2, '#d8203a'); w.circle(cx, cy, 5.6, '#f0a81e'); w.circle(cx, cy, 2.4, '#fff6dc')
                x += 32.5
                continue
            s = np.sign(area(max(o, key=lambda p: abs(area(p)))))
            body = None
            for q in sorted(o, key=lambda p: -abs(area(p))):
                g = Polygon([(x + a * kk, base - b * kk) for a, b in q]).buffer(0)
                body = g if body is None else body.union(g) if np.sign(area(q)) == s else body.difference(g)
            # Each letter is cut from several sheets, the way a glazier would have to.
            x0_, y0_, x1_, y1_ = body.bounds
            r = np.random.default_rng(ord(ch) * 7 + li)
            ys = [y0_ - 9] + [y0_ + (y1_ - y0_) * t for t in (0.30 + r.uniform(-.07, .07), 0.66 + r.uniform(-.07, .07))] + [y1_ + 9]
            tilt = r.uniform(-5, 5, 4)
            for j in range(3):
                strip = Polygon([(x0_ - 5, ys[j] - tilt[j]), (x1_ + 5, ys[j] + tilt[j]), (x1_ + 5, ys[j + 1] + tilt[j + 1]), (x0_ - 5, ys[j + 1] - tilt[j + 1])])
                part = body.intersection(strip)
                for g in getattr(part, 'geoms', [part]):
                    if g.area > .5:
                        w.pane(list(g.exterior.coords), c[j], False)
            x += adv * kk + .6
    return w.render(scale, lead=.95, seed=12, bloom=.12, light=1.35, solder=False)


if __name__ == '__main__':
    im = logo(sys.argv[2], 1024 / 200)
    Image.fromarray((np.clip(im, 0, 1) * 255 + .5).astype(np.uint8)).save(sys.argv[1])
