"""Makes the distance-field picture of a lettering from its font file: font.py FILE OUT [NAME]."""
import sys
import numpy as np
from PIL import Image, ImageDraw, ImageFont
from scipy import ndimage as nd

src, out = sys.argv[1:3]
name = sys.argv[3] if len(sys.argv) > 3 else 'font'
CHARS = ''.join(chr(c) for c in range(33, 127)) + ('×·–’éüöşçğı' if name == 'font' else '’')
K, S, PAD, W = 6, 60, 9, 1024
f = ImageFont.truetype(src, S * K)
base = f.getmetrics()[0]
x = y = tall = 0
sheet = np.zeros((1024, W), np.uint8)
lines = [f'space {f.getlength(" ") / K / S:.4f}']
for c in CHARS:
    b = f.getbbox(c)
    w, h = (b[2] - b[0]) // K + 2 * PAD + 2, (b[3] - b[1]) // K + 2 * PAD + 2
    im = Image.new('L', (w * K, h * K))
    ImageDraw.Draw(im).text((PAD * K - b[0], PAD * K - b[1]), c, font=f, fill=1)
    a = np.asarray(im, bool)
    d = (nd.distance_transform_edt(a) - nd.distance_transform_edt(~a)) / K
    d = d.reshape(h, K, w, K).mean((1, 3))
    if x + w > W:
        x, y, tall = 0, y + tall, 0
    sheet[y:y + h, x:x + w] = np.clip(d / PAD * 127 + 128, 0, 255)
    # code, place on the sheet, offset from the pen on the base line, advance; the last five in letter heights
    lines.append(f'{ord(c)} {x} {y} {w} {h} {(b[0] / K - PAD) / S:.4f} {((b[1] - base) / K - PAD) / S:.4f} {f.getlength(c) / K / S:.4f}')
    x, tall = x + w, max(tall, h)
Image.fromarray(sheet[:512] if y + tall <= 512 else sheet).save(f'{out}/{name}.png')
open(f'{out}/{name}.txt', 'w').write('\n'.join(lines) + '\n')
print(y + tall)
