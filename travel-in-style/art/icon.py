"""The app's icon, drawn by the game itself (./run.sh trip.game.Icon FILE), cut to size. Usage: icon.py FILE android/res"""
import sys
from PIL import Image, ImageDraw

im = Image.open(sys.argv[1]).convert('RGB'); S = im.width
m = Image.new('L', (S, S)); ImageDraw.Draw(m).rounded_rectangle((0, 0, S - 1, S - 1), S * .22, 255)
old = im.crop((S // 9, S // 9, S - S // 9, S - S // 9)).resize((S, S), 1).convert('RGBA'); old.putalpha(m)
for d, k in (('mdpi', 1), ('hdpi', 1.5), ('xhdpi', 2), ('xxhdpi', 3), ('xxxhdpi', 4)):
    old.resize((int(48 * k),) * 2, Image.LANCZOS).save('%s/mipmap-%s/icon.png' % (sys.argv[2], d)); im.resize((int(108 * k),) * 2, Image.LANCZOS).save('%s/mipmap-%s/icon_back.png' % (sys.argv[2], d))
