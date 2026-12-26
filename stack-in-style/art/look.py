"""Lights baked figures roughly as the game does, to judge them: look.py dir out.jpg name..."""
import sys, numpy as np
from PIL import Image
def load(d, n, s=0):
    a = np.fromfile(f'{d}/{n}_{s}.rgb', np.uint8); _, w, h = open(f'{d}/{n}.txt').read().split()[:3]; w, h = int(w), int(h)
    k = len(a) // 9; q = (k * w / h) ** .5; w, h = round(q), round(k / q)
    a = a.reshape(h, w * 3, 3).astype(np.float32) / 255
    return a[:, :w], a[:, w:2*w], a[:, 2*w:]
def light(c, n, m):
    nx, ny = n[..., 0]*2-1, n[..., 1]*2-1; nz = np.sqrt(np.clip(1-nx*nx-ny*ny, .0, 1)); ao = n[..., 2]
    L = np.array([-.45, .68, .58]); L /= np.linalg.norm(L)
    d = np.clip(nx*L[0]+ny*L[1]+nz*L[2], 0, 1); H = L+[0, 0, 1]; H /= np.linalg.norm(H)
    s = np.clip(nx*H[0]+ny*H[1]+nz*H[2], 0, 1) ** 38 * m[..., 1]
    up = ny*.5+.5; col = c ** 2.2
    k = d[..., None]*np.array([1.22, 1.12, .95]) + ao[..., None]*(up[..., None]*np.array([.42, .47, .55]) + (1-up[..., None])*np.array([.30, .22, .18]))
    return np.clip(col*k*(.45+.55*ao[..., None]) + s[..., None]*.22, 0, 1), m[..., 0]
if __name__ == '__main__':
    d, out, names = sys.argv[1], sys.argv[2], sys.argv[3:]; cols = 4; cell = 300
    rows = -(-len(names)//cols); sheet = Image.new('RGB', (cols*cell, rows*cell), (214, 196, 160))
    for i, nm in enumerate(names):
        n, _, s = nm.partition(':'); c, a = light(*load(d, n, int(s or 0)))
        im = Image.fromarray((np.dstack([c ** (1/2.2), a])*255).astype(np.uint8), 'RGBA').resize((cell, cell * a.shape[0] // a.shape[1]), Image.LANCZOS)
        sheet.paste(im, (i % cols*cell, i//cols*cell), im)
    sheet.save(out, quality=90)
