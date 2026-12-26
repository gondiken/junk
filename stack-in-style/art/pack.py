"""Packs what bake.c drew into the game's pictures and traces the solid outlines: pack.py baked-dir assets-dir"""
import sys, os, glob, numpy as np, cv2
from PIL import Image
src, dst = sys.argv[1], sys.argv[2]
os.makedirs(dst + '/art', exist_ok=True)
SOLID = 'elephant tortoise croc pig cat giraffe dachs bear whale rabbit snail hedgehog penguin frog hen puffer monkey camel egg melon boat plank saw sled crescent'.split()
def cross(o, a, b): return (a[0]-o[0])*(b[1]-o[1]) - (a[1]-o[1])*(b[0]-o[0])
def convex(p): return all(cross(p[i-2], p[i-1], p[i]) > -1e-7 for i in range(len(p)))
def ears(p):
    p = [tuple(q) for q in p]; out = []
    while len(p) > 3:
        best = None
        for i in range(len(p)):
            a, b, c = p[i-1], p[i], p[(i+1) % len(p)]
            if cross(a, b, c) <= 1e-9: continue
            if any(q not in (a, b, c) and cross(a, b, q) >= 0 and cross(b, c, q) >= 0 and cross(c, a, q) >= 0 for q in p): continue
            ls = [np.hypot(a[0]-b[0], a[1]-b[1]), np.hypot(c[0]-b[0], c[1]-b[1]), np.hypot(a[0]-c[0], a[1]-c[1])]
            s = cross(a, b, c) / max(ls) ** 2
            if best is None or s > best[0]: best = (s, i)
        if best is None: raise SystemExit('cannot cut up outline')
        i = best[1]; out.append([p[i-1], p[i], p[(i+1) % len(p)]]); del p[i]
    out.append(p); return out
def merge(t, most=10):
    t = [list(x) for x in t]
    while True:
        best = None
        for i in range(len(t)):
            for j in range(i+1, len(t)):
                for a in range(len(t[i])):
                    u, v = t[i][a], t[i][(a+1) % len(t[i])]
                    for b in range(len(t[j])):
                        if t[j][b] == v and t[j][(b+1) % len(t[j])] == u:
                            m = t[i][(a+1) % len(t[i]):] + t[i][:(a+1) % len(t[i])]
                            m = m + (t[j][(b+2) % len(t[j]):] + t[j][:(b+2) % len(t[j])])[:len(t[j])-2]
                            if len(m) <= most and convex(m):
                                l = np.hypot(u[0]-v[0], u[1]-v[1])
                                if best is None or l > best[0]: best = (l, i, j, m)
        if best is None: return t
        _, i, j, m = best; t[i] = m; del t[j]
def outline(a, x0, y0, s, eps):
    h, w = a.shape; k = 4
    big = cv2.resize(a, (w*k, h*k), interpolation=cv2.INTER_CUBIC)
    cs, _ = cv2.findContours((big > .5).astype(np.uint8), cv2.RETR_EXTERNAL, cv2.CHAIN_APPROX_NONE)
    c = max(cs, key=cv2.contourArea); c = cv2.approxPolyDP(c, eps / s * w * k, True)[:, 0].astype(float)
    p = [(x0 + (x+.5)/(w*k)*s, y0 + s*h/w - (y+.5)/(w*k)*s) for x, y in c]
    area = sum(p[i-1][0]*p[i][1] - p[i][0]*p[i-1][1] for i in range(len(p)))
    return p if area > 0 else p[::-1]
info = open(dst + '/art/models.txt', 'w'); total = 0
for f in sorted(glob.glob(src + '/*.txt')):
    q = open(f).read().split(); name, w, h = q[0], int(q[1]), int(q[2]); x0, y0, s, weight = map(float, q[3:7])
    n = 0
    for g in sorted(glob.glob(f'{src}/{name}_?.rgb')):
        a = np.fromfile(g, np.uint8).reshape(h, 3*w, 3)
        # Colour runs on past the edge, so that shrinking and packing never pull in black.
        c, m = a[:, :w].copy(), a[:, 2*w:, 0]
        nr = a[:, w:2*w].copy(); hole = (m < 250).astype(np.uint8)
        grow = m > 127; k = np.ones((3, 3), np.uint8)
        for im in (c, nr):
            known = grow.copy(); im[~known] = 0
            for _ in range(10):
                wt = cv2.boxFilter(known.astype(np.float32), -1, (3, 3), normalize=False); su = cv2.boxFilter(im.astype(np.float32), -1, (3, 3), normalize=False)
                new = (wt > 0) & ~known; im[new] = (su[new] / wt[new][:, None]).astype(np.uint8); known |= new
            mean = im[grow].mean(0); im[~known] = mean
        a = a.copy(); a[:, :w] = c; a[:, w:2*w] = nr
        o = f'{dst}/art/{name}_{n}.jpg'; Image.fromarray(a).save(o, quality=86, subsampling=0, optimize=True); total += os.path.getsize(o); n += 1
    pieces = []
    if name in SOLID:
        al = np.fromfile(f'{src}/{name}_0.rgb', np.uint8).reshape(h, 3*w, 3)[:, 2*w:, 0] / 255.
        p = outline(al.astype(np.float32), x0, y0, s, .018 if s < 4 else .012)
        pieces = merge(ears(p)); print(name, len(p), 'corners', len(pieces), 'pieces')
    e = q[7:]; ne = int(e[0])
    info.write(f"{name} {w} {h} {x0:g} {y0:g} {s:g} {weight:g} {n} {ne} {' '.join(e[1:1+4*ne])} {len(pieces)}")
    for p in pieces: info.write(f" {len(p)} " + ' '.join(f'{x:.4f} {y:.4f}' for x, y in p))
    info.write('\n')
print('pictures', total // 1024, 'KB')
