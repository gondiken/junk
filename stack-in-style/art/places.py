"""The six places, as torn and pasted paper: places.py assets-dir [only]"""
import sys, os, numpy as np, cv2
from PIL import Image
W, H = 1024, 2048
Y, X = np.mgrid[0:H, 0:W].astype(np.float32)
rng = np.random.default_rng(5)
def noise(f, seed, stretch=1.0, h=None, w=W):
    h = h or H
    r = np.random.default_rng(seed); out = 0; a = 1; t = 0
    for o in range(4):
        gw, gh = max(2, int(f * 2**o) + 2), max(2, int(f * 2**o * h / w * stretch) + 2)
        out = out + a * cv2.resize(r.random((gh, gw)).astype(np.float32), (w, h), interpolation=cv2.INTER_CUBIC); t += a; a *= .5
    return out / t
def rgb(h): return (np.array([h >> 16, h >> 8 & 255, h & 255]) / 255.).astype(np.float32) ** 2.2
def patches(n, seed, h=H, w=W):
    """Height of overlapping scraps of paper."""
    r = np.random.default_rng(seed); z = np.zeros((h, w), np.float32)
    for i in range(n):
        cx, cy, a = r.uniform(-60, w+60), r.uniform(-60, h+60), r.uniform(0, 3.14); l, b = r.uniform(90, 220), r.uniform(40, 100)
        x0, x1, y0, y1 = int(max(0, cx-l-b)), int(min(w, cx+l+b)), int(max(0, cy-l-b)), int(min(h, cy+l+b))
        if x1 <= x0 or y1 <= y0: continue
        gx, gy = X[:1, x0:x1] - cx if w <= W else None, np.arange(y0, y1, dtype=np.float32)[:, None] - cy
        u, v = np.cos(a)*gx + np.sin(a)*gy, -np.sin(a)*gx + np.cos(a)*gy
        m = np.clip((np.minimum(l - abs(u), b - abs(v)) + 5*np.sin(u*.09+i) + 3*np.sin(v*.21)) / 3, 0, 1)
        z[y0:y1, x0:x1] = z[y0:y1, x0:x1]*(1-m) + m*r.random()
    return z
FIB = patches(420, 3); ROUGH = noise(150, 8); EDGE = noise(60, 11) * 2 - 1; EDGE2 = noise(200, 12) * 2 - 1
class Pic:
    def __init__(s, col): s.c = np.ones((H, W, 3), np.float32) * col; s.z = np.zeros((H, W), np.float32); s.k = 0
    def lay(s, d, col, lift=1.0, torn=7., tex=.12, seed=0):
        """Pastes a sheet where d (pixels inside its edge) is above zero."""
        s.k += 1; d = d + EDGE * 7 + EDGE2 * 3
        m = np.clip(d + .5, 0, 1); inner = np.clip(d - torn * (.25 + noise(26, 100 + s.k)) + .5, 0, 1)
        sh = cv2.GaussianBlur(np.roll(np.roll(m, int(8*lift), 1), int(10*lift), 0), (0, 0), 7*lift + 1)
        s.c *= (1 - .42 * sh * (1 - m))[..., None]
        streak = noise(9, 200 + s.k + seed, 7.0)
        col = col if getattr(col, 'ndim', 1) == 3 else np.ones((H, W, 3), np.float32) * col
        body = col * (1 - tex + 2 * tex * streak)[..., None]
        cream = rgb(0xf0e6d0) * (.86 + .2 * ROUGH)[..., None]
        sheet = cream * (1 - inner)[..., None] + body * inner[..., None]
        s.c = s.c * (1 - m)[..., None] + sheet * m[..., None]; s.z = s.z * (1 - m) + (s.z.max() * .0 + s.k * .5) * m
    def done(s, blur=1.2):
        z = FIB * 1.3 + noise(120, 77) * 1.1; gx, gy = cv2.Sobel(z, -1, 1, 0) / 8, cv2.Sobel(z, -1, 0, 1) / 8
        l = np.clip(1 - 1.0 * gx - 1.0 * gy, .7, 1.3)
        c = s.c * l[..., None]; r = np.hypot((X - W*.5) / W, (Y - H*.55) / H * 1.3)
        c = c * (1.06 - .5 * np.clip(r - .3, 0, 1))[..., None]
        return cv2.GaussianBlur(np.clip(c, 0, 1), (0, 0), blur)
def grad(a, b, y0=0, y1=H): t = np.clip((Y - y0) / (y1 - y0), 0, 1)[..., None]; return rgb(a) * (1 - t) + rgb(b) * t
def hill(y, amp, f, ph, amp2=0, f2=0): return Y - (y + amp * np.sin(X / W * f * 6.283 + ph) + amp2 * np.sin(X / W * f2 * 6.283 + ph * 2.3))
def disc(x, y, r, sq=1.0): return r - np.hypot(X - x, (Y - y) * sq)
def box(x0, y0, x1, y1): return np.minimum(np.minimum(X - x0, x1 - X), np.minimum(Y - y0, y1 - Y))
def tri(x, y, w, h): return np.minimum((Y - y) * w / h / 2 - abs(X - x), y + h - Y)
def cloud(p, x, y, s, c): p.lay(np.maximum.reduce([disc(x, y, 60*s, 1.3), disc(x-70*s, y+18*s, 42*s, 1.3), disc(x+75*s, y+15*s, 48*s, 1.3), disc(x+20*s, y+22*s, 60*s, 1.9)]), rgb(c), .8)
def bunting(p, y, sag, cols, n=9, w=80, h=95):
    def yy(x): return y + sag * (1 - ((x - W/2) / (W/2)) ** 2)
    p.lay(3.5 - abs(Y - yy(X)), rgb(0x8a5a40), .5, 0)
    for i in range(n):
        x = (i + .5) * W / n; p.lay(np.minimum((yy(x) + h - Y) * w / h / 2 - abs(X - x), Y - yy(x)), rgb(cols[i % len(cols)]), .7, 4)
def market():
    p = Pic(1); p.lay(X*0+99, grad(0xf4d9a6, 0xf6e9c8, 200, 1500), 1, 0); p.lay(disc(760, 520, 150), rgb(0xf7e3a0), .8); cloud(p, 230, 480, 1.3, 0xfbf1da); cloud(p, 700, 820, 1.0, 0xfbf1da)
    p.lay(hill(1130, 40, 1.2, .5), rgb(0xc9cf9a)); p.lay(hill(1230, 30, 1.7, 2.), rgb(0xb4c48b))
    r = np.random.default_rng(4); x = -30
    for i, c in enumerate([0xdf9f7c, 0xead0a0, 0xc98a78, 0xe6b878, 0xd9a08c, 0xeed9b4, 0xd4917a]):
        w = r.integers(130, 190); t = 1240 + r.integers(0, 130); p.lay(box(x, t, x+w, 2100), rgb(c)); p.lay(tri(x+w/2, t-95, w+46, 110), rgb([0xb5654e, 0xa96a5a, 0x9c5c50][i % 3]))
        for a in range(2):
            for b in range(3): p.lay(box(x+w*.2+a*w*.34, t+50+b*120, x+w*.2+a*w*.34+w*.22, t+50+b*120+66), rgb(0x8fa9a0 if (a+b+i) % 3 else 0xf5dd94), .5, 3)
        x += w - 6
    bunting(p, 150, 130, [0xdb8a72, 0xf0cf84, 0x93b8b0, 0xf6ecd2]); return p
def seaside():
    p = Pic(1); p.lay(X*0+99, grad(0xa8d6d4, 0xf3ead0, 100, 1250), 1, 0); p.lay(disc(270, 620, 130), rgb(0xf8e0a0), .8); cloud(p, 720, 420, 1.5, 0xf3f3ea); cloud(p, 330, 930, 1.0, 0xf3f3ea); cloud(p, 880, 1000, .8, 0xf3f3ea)
    p.lay(np.minimum(tri(800, 1090, 330, 330), Y*0+99), rgb(0xf3ead6)); p.lay(np.minimum(tri(770, 1140, 150, 280), 762 - X), rgb(0xe9a58c)); p.lay(np.minimum(box(690, 1390, 940, 1450), 99 + 0*X), rgb(0xa9785e))
    for i, c in enumerate([0x8cc4c4, 0x74b3ba, 0x5fa2b0, 0x4f93a6]): p.lay(hill(1420 + i*110, 20, 6 + i*.7, i*1.9, 10, 3), rgb(c))
    p.lay(hill(1880, 20, 1.3, 1), rgb(0xecd7a4)); return p
def orchard():
    p = Pic(1); p.lay(X*0+99, grad(0xcfe3c4, 0xf7efcf, 100, 1300), 1, 0); cloud(p, 250, 560, 1.4, 0xfaf6e4); cloud(p, 790, 760, 1.1, 0xfaf6e4)
    p.lay(hill(1120, 60, 1.1, 1.0), rgb(0xb9cf9a)); p.lay(hill(1260, 50, 1.4, 3.), rgb(0xa0bf83))
    for x, y, s, c in [(120, 1190, 1.1, 0x86ad6c), (880, 1150, 1.3, 0x7ca665), (640, 1290, .8, 0x8fb573), (330, 1330, .9, 0x7ba364)]:
        p.lay(box(x-14*s, y, x+14*s, y+230*s), rgb(0x9a7050), .8); p.lay(np.maximum.reduce([disc(x, y, 95*s), disc(x-70*s, y+35*s, 65*s), disc(x+70*s, y+35*s, 65*s)]), rgb(c))
        for k in range(6): p.lay(disc(x+75*s*np.cos(k*1.9+x), y+15*s+55*s*np.sin(k*2.7+x), 13*s), rgb(0xe08a6a), .4, 3)
    p.lay(hill(1530, 40, 1.6, 0), rgb(0x8db373)); p.lay(hill(1700, 30, 1.2, 2.), rgb(0x79a263)); return p
def rooftop():
    p = Pic(1); p.lay(X*0+99, grad(0xe9b7a8, 0xf8e2b8, 100, 1350), 1, 0); cloud(p, 200, 420, 1.2, 0xf7d9c8); cloud(p, 820, 640, 1.4, 0xf7d9c8); cx, cy = 700, 1130
    p.lay(np.maximum(10 - abs(np.hypot(X-cx, Y-cy) - 250), 6 - abs(np.hypot(X-cx, Y-cy) - 205)), rgb(0xc47f86), .7, 3)
    for k in range(6):
        a = k * np.pi / 6 + .2; p.lay(np.minimum(5 - abs(-np.sin(a)*(X-cx) + np.cos(a)*(Y-cy)), 250 - np.hypot(X-cx, Y-cy)), rgb(0xc47f86), .5, 2)
    p.lay(np.minimum(14 - abs(abs(X-cx) - (Y-cy)*.33), Y-cy), rgb(0xb06e78), .7, 3)
    for k in range(12): a = k * np.pi / 6 + .2; p.lay(disc(cx+250*np.cos(a), cy+250*np.sin(a)+16, 30), rgb([0xf3dca0, 0x9db9b4, 0xe39a84][k % 3]), .6, 4)
    for x, w, h, c in [(150, 400, 360, 0xd98d7e), (560, 330, 260, 0x9db4ad), (930, 380, 330, 0xe0a878)]:
        y = 1330; b = tri(x, y, w, h*.55); p.lay(b, rgb(c)); d = box(x-w/2+8, y+h*.55-14, x+w/2-8, 2100); st = np.where(np.floor((X-x)/38) % 2 == 0, 1., 0.)[..., None]; p.lay(d, rgb(c)*(1-st) + rgb(0xf6e8cc)*st); p.lay(tri(x+22, y-50, 50, 36), rgb(0xf0d080), .5, 3)
    p.lay(hill(1800, 12, 2, 0), rgb(0xc08a72)); bunting(p, 110, 170, [0xf6e8cc, 0xd98d7e, 0x9db4ad], 10); return p
def snow():
    p = Pic(1); p.lay(X*0+99, grad(0xa9c4dc, 0xe8eef0, 100, 1300), 1, 0); p.lay(disc(800, 430, 95), rgb(0xf6f1dc), .8); cloud(p, 260, 640, 1.3, 0xdfe9f0)
    for x, y, w, h, c in [(260, 820, 800, 800, 0x94afc9), (800, 900, 760, 800, 0x86a3c0), (520, 1060, 640, 600, 0x9db7ce)]:
        t = tri(x, y, w, h); p.lay(t, rgb(c)); p.lay(np.minimum(t - 4, y + h*.3 + 34*np.sin(X*.045) - Y), rgb(0xf4f6f4), .5)
    p.lay(hill(1440, 40, 1.2, 1), rgb(0xe6edf0))
    for x, y, s in [(90, 1330, 1.2), (930, 1290, 1.4), (250, 1460, .8), (760, 1480, .8), (560, 1430, .6)]:
        for k in range(3): p.lay(tri(x, y + k*70*s, (110 + k*45)*s, 130*s), rgb([0x7fa394, 0x739a8a, 0x688f80][k]))
    p.lay(hill(1660, 30, 1.5, 3), rgb(0xf0f3f3)); p.lay(hill(1830, 26, 1.1, 1), rgb(0xdfe8ee)); r = np.random.default_rng(2)
    for i in range(46): p.lay(disc(r.uniform(0, W), r.uniform(60, 1300), r.uniform(5, 11)), rgb(0xfbfbf8), .4, 0)
    return p
def night():
    p = Pic(1); p.lay(X*0+99, grad(0x565a9a, 0xc08aa8, 100, 1450), 1, 0); r = np.random.default_rng(9)
    for i in range(38):
        x, y, q = r.uniform(0, W), r.uniform(60, 1150), r.uniform(9, 20); a = np.arctan2(Y-y, X-x); p.lay(q*(.62+.38*np.cos(5*a+i)) - np.hypot(X-x, Y-y), rgb(0xf5e3ae), .4, 0)
    cloud(p, 230, 760, 1.3, 0x8d82b4); cloud(p, 800, 980, 1.2, 0x9a86b4)
    for x, w, h, c in [(120, 420, 420, 0x7d6aa6), (520, 460, 500, 0x8f6ea4), (920, 400, 420, 0x7a72ac)]:
        y = 1190; p.lay(tri(x, y, w, h*.5), rgb(c)); st = np.where(np.floor((X-x)/44) % 2 == 0, 1., 0.)[..., None]; p.lay(box(x-w/2+10, y+h*.5-14, x+w/2-10, 2100), rgb(c)*(1-st) + rgb(0xb99bbd)*st); p.lay(tri(x+24, y-54, 54, 38), rgb(0xf0c97a), .5, 3)
    p.lay(hill(1760, 14, 2, 0), rgb(0x6a5a94))
    for q, y in enumerate((170, 330)):
        sag = 150; p.lay(3.5 - abs(Y - (y + sag*(1-((X-W/2)/(W/2))**2))), rgb(0x3f3a6a), .5, 0)
        for i in range(8): x = (i+.5+q*.5)*W/8; yy = y+sag*(1-((x-W/2)/(W/2))**2)+34; p.lay(disc(x, yy, 30, .8), rgb([0xf3c66a, 0xe88a74, 0xf0dca0, 0x8fc0b8][(i+q) % 4]), .7, 3)
    return p
def table(i):
    """Top of the table, then the cloth that hangs in front."""
    global H, X, Y, FIB, ROUGH, EDGE, EDGE2
    keep = (H, X, Y, FIB, ROUGH, EDGE, EDGE2); H = 512; X, Y, FIB, ROUGH, EDGE, EDGE2 = (a[:H] for a in keep[1:])
    a, b, c, e = [(0xd98f5a, 0xc8503c, 0xf3e2bd, 0xf0b840), (0xe2c48a, 0x2f7f95, 0xf3ead2, 0xf0a93f), (0xb98a5a, 0x5c8f4e, 0xf4ecc8, 0xe0785a), (0xc98a68, 0x8f4f7a, 0xf5dfb8, 0xeeb04c), (0xdfe8ee, 0x476fa8, 0xf6f8f6, 0xd8604c), (0x8a6aa0, 0x43377e, 0xf0cf84, 0xd8587a)][i]
    p = Pic(rgb(a)); p.lay(Y*0+99, np.ones((H, W, 3), np.float32)*rgb(a)*(.72+.42*np.clip(Y/120, 0, 1))[..., None], 1, 0)
    if i in (0, 2, 3): 
        for k in range(5): p.lay(1.6 - abs(Y - 14 - k*22 - 2*np.sin(X*.01+k)), rgb(a)*.6, .3, 0)
    p.lay(Y - 128, rgb(b), 1.2)
    for k in range(17): x = (k+.5)*W/16 - 32; p.lay(np.minimum(disc(x, 128, 42), Y - 118), rgb(c), .8, 3); p.lay(disc(x, 142, 10), rgb(e), .3, 0)
    for k in range(9):
        x = (k+.0)*W/8; a0 = np.arctan2(Y-280, X-x); p.lay(44*(.6+.4*np.abs(np.cos(a0*3))) - np.hypot(X-x, Y-280), rgb(b)*1.35+.008, .25, 0); p.lay(disc(x, 280, 14), rgb(b)*.8, .1, 0)
        x += W/16; u = np.abs(X-x) + np.abs(Y-280)*.8; p.lay(22 - u, rgb(b)*1.3+.006, .2, 0)
    p.lay(np.minimum(Y - 392, 402 - Y), rgb(b)*1.3+.006, .2, 0); im = p.done(.7); H, X, Y, FIB, ROUGH, EDGE, EDGE2 = keep; return im
if __name__ == '__main__':
    out = sys.argv[1] + '/art'; os.makedirs(out, exist_ok=True)
    for i, f in enumerate([market, seaside, orchard, rooftop, snow, night]):
        if len(sys.argv) > 2 and sys.argv[2] != str(i): continue
        for n, im in (('place', f().done()), ('table', table(i))): Image.fromarray((np.clip(im, 0, 1) ** (1/2.2) * 255).astype(np.uint8)).save(f'{out}/{n}{i}.jpg', quality=84)
