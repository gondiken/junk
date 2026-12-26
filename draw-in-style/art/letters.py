"""Writes assets/letters.png and assets/letters.txt: the lettering (Londrina Solid, OFL), rubbed on in chalk."""
import numpy as np
from PIL import Image, ImageDraw, ImageFont
W, H, S = 1024, 512, 74
rng = np.random.default_rng(4)
def noise(n):
    a = rng.random((H // n + 2, W // n + 2)).astype('f4')
    return np.asarray(Image.fromarray(a).resize((W, H), Image.BICUBIC))
grain = .45 * noise(2) + .25 * noise(5) + .3 * rng.random((H, W))
font = ImageFont.truetype('art/fonts/londrina-solid-latin-400-normal.woff', S)
im = Image.new('L', (W, H)); d = ImageDraw.Draw(im); x = y = 4; rows = []
for c in [chr(k) for k in range(33, 127)] + ['é', '’', '…', '×']:
    b = d.textbbox((0, 0), c, font=font); w, h = b[2] - b[0], b[3] - b[1]; adv = font.getlength(c)
    if x + w + 8 > W: x = 4; y += 80
    d.text((x - b[0], y - b[1]), c, font=font, fill=255)
    rows.append(f'{ord(c)} {x} {y} {w} {h} {b[0]} {b[1]} {adv:.2f}'); x += w + 8
print('used', y + 80)
a = np.asarray(im).astype('f4') / 255
a = a * np.clip(.62 + 1.5 * (grain - .28), .35, 1)
o = np.zeros((H, W, 4), 'u1'); o[..., :] = (a * 255)[..., None]
Image.fromarray(o, 'RGBA').save('assets/letters.png'); asc = font.getmetrics()[0]
open('assets/letters.txt', 'w').write(f'{S} {asc} {font.getlength(" "):.2f}\n' + '\n'.join(rows))
