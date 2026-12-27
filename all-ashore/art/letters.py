"""Makes assets/letters.bin from a font: each letter as a soft-edged shape, so it stays sharp at any size.
Usage: letters.py <caveat-brush .woff2> assets/letters.bin      (Caveat Brush, SIL Open Font License 1.1)"""
import sys, struct, io
import numpy as np, cv2
from PIL import Image, ImageDraw, ImageFont
from fontTools.ttLib import TTFont

f = TTFont(sys.argv[1]); f.flavor = None; b = io.BytesIO(); f.save(b); S = 56; K = 4; big = ImageFont.truetype(io.BytesIO(b.getvalue()), S * K)
chars = [chr(c) for c in range(33, 127)] + list('’…é'); W, H = 1024, 512; A = np.zeros((H, W), 'u1'); x = y = 2; row = 0; out = []; asc, desc = big.getmetrics()
for c in chars:
    l, t, r, bt = big.getbbox(c); P = 6; w, h = (r - l + K - 1) // K + 2 * P, (bt - t + K - 1) // K + 2 * P; im = Image.new('L', (w * K, h * K)); ImageDraw.Draw(im).text((P * K - l, P * K - t), c, font=big, fill=255); a = np.array(im) > 127
    d = cv2.distanceTransform(a.astype('u1'), cv2.DIST_L2, 5) - cv2.distanceTransform((~a).astype('u1'), cv2.DIST_L2, 5); d = cv2.resize(d, (w, h), interpolation=cv2.INTER_AREA) / K; d = np.clip(.5 + d / 10, 0, 1)
    if x + w + 2 > W: x = 2; y += row + 2; row = 0
    A[y:y + h, x:x + w] = np.round(d * 255); out.append(struct.pack('>HHHHH', ord(c), x, y, w, h) + struct.pack('>fff', l / K - P, t / K - P - asc / K, big.getlength(c) / K)); x += w + 2; row = max(row, h)
print('rows used', y + row, 'of', H); assert y + row < H
open(sys.argv[2], 'wb').write(struct.pack('>HHHHf', W, H, len(out), S, big.getlength(' ') / K) + b''.join(out) + A.tobytes())
