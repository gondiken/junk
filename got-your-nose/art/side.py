"""Puts pictures side by side at one height: side.py out.jpg height a.jpg b.jpg ..."""
import sys
from PIL import Image
h = int(sys.argv[2])
p = [Image.open(f).convert('RGB') for f in sys.argv[3:]]
p = [i.resize((round(i.width * h / i.height), h), Image.LANCZOS) for i in p]
o = Image.new('RGB', (sum(i.width for i in p), h))
x = 0
for i in p:
    o.paste(i, (x, 0))
    x += i.width
o.save(sys.argv[1], quality=90)
