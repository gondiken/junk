"""Plain print for everything that is to be read, and the pale card behind it: print.py Andika-Bold.ttf <assets>. Makes print.png and print.txt (one line for each sign: code, x, y, width, height, left, top, step, all in the picture's pixels)."""
import sys
import numpy as np, skia
from PIL import Image
FONT, OUT = sys.argv[1:3]; W, H, SIZE, PAD = 1024, 512, 58, 4
SIGNS = ''.join(chr(c) for c in range(32, 127)) + '\u2019'
s = skia.Surface(W, H); c = s.getCanvas(); c.clear(skia.ColorBLACK); f = skia.Font(skia.Typeface.MakeFromFile(FONT), SIZE); f.setEdging(skia.Font.Edging.kAntiAlias)
white = skia.Paint(AntiAlias=True, Color=skia.ColorWHITE); x, y, row, lines = PAD, PAD, 0, []
for ch in SIGNS:
    g = f.textToGlyphs(ch)[0]; b = f.getBounds([g])[0]; step = f.getWidths([g])[0]; w, h = int(np.ceil(b.width())) + 2, int(np.ceil(b.height())) + 2
    if x + w + PAD > W - 200: x, y, row = PAD, y + row + PAD, 0
    if b.width() > 0: c.drawString(ch, x + 1 - b.left(), y + 1 - b.top(), f, white)
    lines.append('%d %d %d %d %d %.2f %.2f %.2f' % (ord(ch), x, y, w, h, b.left() - 1, b.top() - 1, step)); x += w + PAD; row = max(row, h)
assert y + row < H, 'the signs do not fit'
# A card's corner work: the field, and the line that runs inside its edge. Both are stretched from their middles.
c.drawRRect(skia.RRect.MakeRectXY(skia.Rect.MakeXYWH(832, 8, 176, 176), 60, 60), white)
line = skia.Paint(AntiAlias=True, Color=skia.ColorWHITE, Style=skia.Paint.kStroke_Style, StrokeWidth=9)
c.drawRRect(skia.RRect.MakeRectXY(skia.Rect.MakeXYWH(836.5, 204.5, 167, 167), 55.5, 55.5), line)
# A tick, a cross, and a finger's round tip.
tick = skia.Paint(AntiAlias=True, Color=skia.ColorWHITE, Style=skia.Paint.kStroke_Style, StrokeWidth=13, StrokeCap=skia.Paint.kRound_Cap, StrokeJoin=skia.Paint.kRound_Join)
p = skia.Path(); p.moveTo(842, 428); p.lineTo(860, 446); p.lineTo(892, 404); c.drawPath(p, tick)
Image.fromarray(np.asarray(s.makeImageSnapshot().toarray())[..., :3]).save(OUT + '/print.png'); open(OUT + '/print.txt', 'w').write('\n'.join(lines) + '\n'); print(len(lines), 'signs, lowest', y + row)
