#!/usr/bin/env python3
"""Cuts two typefaces into plain polygons for assets/letters.bin. Needs numpy, fonttools, shapely, mapbox_earcut. Usage: letters.py DarumadropOne.ttf Grandstander-ExtraBold.ttf assets
Darumadrop One (big words and numbers) and Grandstander (small words) are under the SIL Open Font License."""
import struct, sys, zlib
import numpy as np, mapbox_earcut as ec
from fontTools.ttLib import TTFont
from shapely.geometry import Polygon
from shapely.ops import unary_union
from fontTools.pens.recordingPen import DecomposingRecordingPen
CHARS = ''.join(chr(c) for c in range(32, 127)) + '’–·×é'


def flat(font, ch, tol):
    gs = font.getGlyphSet(); cmap = font.getBestCmap(); em = font['head'].unitsPerEm; name = cmap.get(ord(ch), cmap.get(ord('?')))
    pen = DecomposingRecordingPen(gs); gs[name].draw(pen); out, cur = [], []
    for op, a in pen.value:
        if op == 'moveTo': cur = [np.array(a[0], float)]
        elif op == 'lineTo': cur.append(np.array(a[0], float))
        elif op == 'qCurveTo':
            pts = [np.array(p, float) for p in a if p is not None]
            if a[-1] is None: pts.append((pts[-1] + pts[0]) / 2) if len(pts) > 1 else None
            p0 = cur[-1]
            for i in range(len(pts) - 1):
                c = pts[i]; e = (pts[i] + pts[i + 1]) / 2 if i < len(pts) - 2 else pts[-1]
                for t in np.linspace(0, 1, 7)[1:]: cur.append((1 - t) ** 2 * p0 + 2 * t * (1 - t) * c + t * t * e)
                p0 = e
        elif op == 'curveTo':
            p0, (b, c, e) = cur[-1], (np.array(p, float) for p in a)
            for t in np.linspace(0, 1, 9)[1:]: cur.append((1 - t) ** 3 * p0 + 3 * t * (1 - t) ** 2 * b + 3 * t * t * (1 - t) * c + t ** 3 * e)
        elif op in ('closePath', 'endPath') and cur: out.append(np.array(cur) / em); cur = []
    return [simple(c, tol) for c in merged([c for c in out if len(c) > 2])], gs[name].width / em


def merged(cs):
    """Strokes of a letter may overlap; one sheet of paper has one outline."""
    if not cs: return cs
    way = np.sign(area(max(cs, key=lambda c: abs(area(c)))))
    body = unary_union([Polygon(c).buffer(0) for c in cs if area(c) * way > 0]).difference(unary_union([Polygon(c).buffer(0) for c in cs if area(c) * way < 0]))
    return [np.array(r.coords) for g in getattr(body, 'geoms', [body]) for r in [g.exterior, *g.interiors]]


def simple(c, tol):
    if np.linalg.norm(c[0] - c[-1]) < 1e-6: c = c[:-1]
    k = int(np.argmax(np.linalg.norm(c - c[0], axis=1))); a = dp(np.vstack([c[:k + 1]]), tol); b = dp(np.vstack([c[k:], c[:1]]), tol); return np.vstack([a[:-1], b[:-1]])


def dp(p, tol):
    if len(p) < 3: return p
    d = p[-1] - p[0]; n = np.linalg.norm(d); q = p - p[0]; h = np.abs(q[:, 0] * d[1] - q[:, 1] * d[0]) / n if n > 1e-9 else np.linalg.norm(q, axis=1); i = int(np.argmax(h))
    return np.vstack([p[0], p[-1]]) if h[i] < tol else np.vstack([dp(p[:i + 1], tol)[:-1], dp(p[i:], tol)])


area = lambda c: .5 * np.sum(c[:, 0] * np.roll(c[:, 1], -1) - np.roll(c[:, 0], -1) * c[:, 1])
inside = lambda p, c: sum(((c[i][1] > p[1]) != (c[i - 1][1] > p[1])) and p[0] < (c[i - 1][0] - c[i][0]) * (p[1] - c[i][1]) / (c[i - 1][1] - c[i][1]) + c[i][0] for i in range(len(c))) % 2
out = struct.pack('>h', len(CHARS)) + CHARS.encode('utf-16-be'); most = 0
for path, tol in ((sys.argv[1], .006), (sys.argv[2], .004)):
    f = TTFont(path); cap = [c for c in flat(f, 'H', tol)[0]][0][:, 1].max()
    for ch in CHARS:
        cs, w = flat(f, ch, tol); cs = [c / cap for c in cs]; w /= cap; depth = [sum(inside(c[0], o) for o in cs if o is not c) for c in cs]
        rings, tri, base = [], [], 0
        for i, c in enumerate(cs):
            if depth[i] % 2: continue
            holes = [o for j, o in enumerate(cs) if depth[j] == depth[i] + 1 and inside(o[0], c)]
            grp = [c if area(c) > 0 else c[::-1]] + [o if area(o) < 0 else o[::-1] for o in holes]; v = np.vstack(grp); t = ec.triangulate_float64(v, np.cumsum([len(g) for g in grp]).astype(np.uint32)); tri += [int(x) + base for x in t]; base += len(v); rings += grp
        n = sum(map(len, rings)); most = max(most, n); out += struct.pack('>fhhh', w, len(rings), n, len(tri)) + b''.join(struct.pack('>h', len(r)) for r in rings)
        for r in rings: out += np.round(r * 8000).astype('>i2').tobytes()
        out += np.array(tri, '>i2').tobytes()
open(sys.argv[3] + '/letters.bin', 'wb').write(zlib.compress(out, 9)); print(len(out), 'most points', most)
