"""Makes assets/letters.bin: hand lettering, pen strokes and small pictures for the pen. Usage: letters.py art/fonts/kalam-latin-700-normal.woff2 assets/letters.bin
Format: size of the picture; number of letters; for each: code, place and size in the picture, offset, advance (in 1/64 of the letter height of 64); then the picture, one byte a dot, packed by zlib."""
import io, struct, sys, zlib
import numpy as np
from fontTools.ttLib import TTFont
from PIL import Image, ImageDraw, ImageFont, ImageFilter
f = TTFont(sys.argv[1]); f.flavor = None; b = io.BytesIO(); f.save(b); S = 64; F = ImageFont.truetype(io.BytesIO(b.getvalue()), S)
W = H = 1024; im = Image.new('L', (W, H)); d = ImageDraw.Draw(im); x = y = 4; row = 0; out = []
have = f.getBestCmap(); chars = [c for c in list(range(33, 127)) + [0xe9, 0xe8, 0xe4, 0xf6, 0xfc, 0x2019, 0x2026, 0xd7] if c in have]
for c in chars:
    s = chr(c); l, t, r, q = F.getbbox(s); w, h = r - l, q - t
    if x + w + 8 > W: x, y, row = 4, y + row + 8, 0
    d.text((x - l, y - t), s, 255, font=F); out.append((c, x - 2, y - 2, w + 4, h + 4, l - 2, t - 2, F.getlength(s))); x += w + 8; row = max(row, h)
print('letters end at', y + row)
A = np.array(im)
# a felt pen: even in the middle, a little dry along its length, uneven rims; it runs across the picture and repeats
g = np.random.default_rng(3); L = 1024; hh = 56; y0 = H - hh - 4
k = np.fft.rfftfreq(L) * L
def run(n, hi): z = np.fft.irfft((g.normal(size=(n, len(k))) + 1j * g.normal(size=(n, len(k)))) * np.exp(-(k / hi) ** 2), L); return z / z.std()
top, bot = run(1, 60)[0] * .035 + run(1, 12)[0] * .02, run(1, 60)[0] * .035 + run(1, 12)[0] * .02; v = (np.arange(hh) + .5)[:, None] / hh; dry = np.array([np.roll(r, 0) for r in run(hh, 26)]); dry = (dry + np.roll(dry, 1, 0) + np.roll(dry, 2, 0)) / 3
a = np.clip((v - .10 - top) / .05, 0, 1) * np.clip((.90 - bot - v) / .05, 0, 1); a *= .93 + .05 * np.clip(dry, -1.5, 1); a *= 1 - .14 * np.clip(1 - np.abs(v - .5) / .5, 0, 1) ** .7
A[y0:y0 + hh] = np.round(np.clip(a, 0, 1) * 255)
# a soft round spot and a plain full one, at fixed places
yy, xx = np.mgrid[0:128, 0:128]; r = np.hypot(xx - 63.5, yy - 63.5) / 63.5; A[y0 - 136:y0 - 8, 8:136] = np.round(np.clip(1 - r, 0, 1) ** 1.6 * 255); A[y0 - 136:y0 - 8, 144:272] = np.round(np.clip((1 - r) * 40, 0, 1) * 255); A[y0 - 40:y0 - 8, 280:312] = 255
assert y + row < y0 - 140
o = struct.pack('>HHHHH', W, H, len(out), y0, hh) + b''.join(struct.pack('>HHHHHhhH', c, x, y, w, h, l, t, int(round(a * 64))) for c, x, y, w, h, l, t, a in out); z = zlib.compress(A.tobytes(), 9)
open(sys.argv[2], 'wb').write(o + z); print(len(o) + len(z)); Image.fromarray(A).save('/tmp/w/out/letters.png')
