"""The name in leaded glass; the dot of the i is the target. letters.py out.png font.ttf"""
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
    w = Window(200, 120)
    # Each letter of the big word in one jewel, from pale at the top to deep at the foot.
    R, S, G, V, T = ('#ffd0c8', '#ff6a62', '#d8203a'), ('#d8ecff', '#6fb4ff', '#2468d8'), ('#fff0b0', '#ffcf4a', '#ee9a18'), ('#ecdcff', '#b48cff', '#7440d0'), ('#d4fbe8', '#5fdca0', '#149a62')
    W = ('#fff4d6',)
    line(w, f, 'Curling', 6, 188, 58, (S, G, R, T, V, S, G), 0.8)
    line(w, f, 'in Style', 25, 150, 107, (W,) * 8, 1.6, cut=False)
    return np.asarray(w.render(scale, lead=.95, seed=12, bloom=.12, light=1.35, solder=False))


def line(w, f, word, x, width, base, colours, gap, cut=True):
    after_l = 3.5 if word == 'Curling' else 0
    wide = sum(outline(f, ch)[1] for ch in word)
    kk = (width - after_l - gap * (len(word) - 1)) / wide
    for ch, c in zip(word, colours):
        o, adv = outline(f, ch)
        if not o:
            x += adv * kk + gap
            continue
        if ch == 'i' and word == 'Curling':
            # The dot of the i is the target.
            dot = max(o, key=lambda p: min(b for _, b in p))
            o = [p for p in o if p is not dot]
            d = np.array(dot)
            cx, cy, r = x + 3 + (d[:, 0].min() + d[:, 0].max()) / 2 * kk, base - (d[:, 1].min() + d[:, 1].max()) / 2 * kk - 7, 10.0
            n = 10
            for i in range(n):
                a = i * 2 * np.pi / n
                w.pane([(cx + r * np.cos(t), cy + r * np.sin(t)) for t in np.linspace(a, a + 2 * np.pi / n, 6)] + [(cx, cy)], ['#1f55a8', '#2f78c8'][i % 2], False)
            w.circle(cx, cy, r * .66, '#d8203a'); w.circle(cx, cy, r * .30, '#ffd873')
        s = np.sign(area(max(o, key=lambda p: abs(area(p)))))
        body = None
        for q in sorted(o, key=lambda p: -abs(area(p))):
            g = Polygon([(x + a * kk, base - b * kk) for a, b in q]).buffer(0)
            body = g if body is None else body.union(g) if np.sign(area(q)) == s else body.difference(g)
        if not cut:
            for g in getattr(body, 'geoms', [body]):
                hole = [list(q.coords) for q in g.interiors]
                w.pane(list(g.exterior.coords), c[0], False)
                for q in hole:
                    w.pane(q, None, False)
            x += adv * kk + gap
            continue
        # Each letter is cut from several sheets, the way a glazier would have to.
        x0_, y0_, x1_, y1_ = body.bounds
        r = np.random.default_rng(ord(ch) * 7)
        ys = [y0_ - 9] + [y0_ + (y1_ - y0_) * t for t in (0.30 + r.uniform(-.07, .07), 0.66 + r.uniform(-.07, .07))] + [y1_ + 9]
        tilt = r.uniform(-5, 5, 4) * min(1, (y1_ - y0_) / 45)
        for j in range(3):
            strip = Polygon([(x0_ - 5, ys[j] - tilt[j]), (x1_ + 5, ys[j] + tilt[j]), (x1_ + 5, ys[j + 1] + tilt[j + 1]), (x0_ - 5, ys[j + 1] - tilt[j + 1])])
            part = body.intersection(strip)
            for g in getattr(part, 'geoms', [part]):
                if g.area > .5:
                    w.pane(list(g.exterior.coords), c[j], False)
        x += adv * kk + gap + (after_l if ch == 'l' else 0)


if __name__ == '__main__':
    im = logo(sys.argv[2], 1200 / 200)
    # Stored in a size every phone can shrink smoothly; the game draws it 200 by 120.
    Image.fromarray((np.clip(im, 0, 1) * 255 + .5).astype(np.uint8)).resize((1024, 512), Image.LANCZOS).save(sys.argv[1])
