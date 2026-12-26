"""The people of the second chapter, painted with the tools of people.py."""
from people import *
from people import C, CX, SKIP


def grip(n, y, dx=40, a=8):
    """Both hands around a thing."""
    def g(s): [hand(s, CX + sd * dx, y, C[n]['skin'], sd * a, sd) for sd in (-1, 1)]
    return g
def crown(col, side=.0, top=88, low=40):
    """Short hair seen from the front, parted a little to one side."""
    return lambda s, x, y, d, t: painted(s, blob((x - 58 - d * .3, y - 6), (x - 62, y - 48), (x - 34, y - top), (x + 18, y - top - 4), (x + 58, y - 54), (x + 58, y - 8), (x + 47 + d * .3, y - low + 2), (x + 10 + d + side * 20, y - low - 14), (x - 26 + d + side * 10, y - low - 6), (x - 46 + d * .4, y - low + 8)), col, 25)
def nape(col, w=58, drop=14): return hairback(col, lambda x, y, d, t: [blob((x - w - d * .3, y - 40), (x + w - 3, y - 40), (x + w - 2 - d, y + drop - 4), (x - w - 1 - d * .3, y + drop))])


# Bruno: seventy, tall, ship's cook in his only good coat, white flower, hat in his hands
def bruno_wear(s, tor, low, pose):
    lapels(s, '#6b6f8a', '#fdf6ea', '#2f7f86', 150); front(s, tor, low, '#6b6f8a'); buttons(s, CX, 176, 262, 3, '#3b3a52', 6)
    s.line([(CX - 26, 132), (CX - 22, 156)], 4, '#4f7a45'); [s.fill(oval(CX - 28 + a, 120 + b, 9, 9), '#fffaf0', rough=.5) for a, b in ((-7, 0), (7, 0), (0, -7), (0, 7))]; s.fill(oval(CX - 28, 120, 5, 5), '#f6c453', rough=.3)
def fedora(s, pose, z):
    if z == 0: return
    y = 262; painted(s, blob((CX - 38, y + 24), (CX - 33, y - 30), (CX - 14, y - 36), (CX, y - 28), (CX + 14, y - 36), (CX + 33, y - 30), (CX + 38, y + 24)), '#4a4a60', 80); s.fill(box(CX - 38, y + 6, CX + 38, y + 22, 3), '#d8573a', ang=3)
    painted(s, blob((CX - 68, y + 26), (CX, y + 18), (CX + 68, y + 26), (CX + 58, y + 38), (CX, y + 33), (CX - 58, y + 38)), '#4a4a60', 4); grip('bruno', y + 30, 60)(s)
who('bruno', skin='#d9a077', hair='#efe9e2', coat='#6b6f8a', legs='#4a4a60', shoe='#3a2a2a', sh=63, hip=56, wear=bruno_wear, hold=fedora, standhold=1, reach=58, aw=42, long=460, elbow=14,
    back=nape('#ddd5cf', 56, 12), over=crown('#efe9e2', .9, 90, 42), rx=53, ry=73, jaw=.76, nose=(30, 13), bw=7, brow='#efe9e2')

# Amira: Sami's mother, swimming teacher: teal track suit, coral scarf over her hair, whistle, rolled towel
def amira_wear(s, tor, low, pose):
    s.fill(blob((CX - 40, 56), (CX, 70), (CX + 40, 56), (CX + 36, 82), (CX, 92), (CX - 36, 82)), '#f27a5e', ang=5)
    s.line([(CX, 90), (CX + 1, low)], 4, '#f7ecd4')
    for sd in (-1, 1): s.line([(CX + sd * 54, 100), (CX + sd * 58, low - 14)], 8, '#f7ecd4')
    s.line([(CX - 22, 84), (CX - 6, 150), (CX + 20, 86)], 3, '#2b2236'); s.fill(join(oval(CX - 8, 158, 11, 10), box(CX - 6, 149, CX + 12, 157, 2)), '#e6b23c', rough=.3)
def towel(s, pose, z):
    if z == 0: return
    y = 258; b = box(CX - 52, y, CX + 52, y + 44, 20); painted(s, b, '#fbe3b0', 3); [s.fill(box(CX + k, y + 2, CX + k + 9, y + 42), '#e8523f', inside=b) for k in (-36, -18, 24)]; s.fill(oval(CX + 50, y + 22, 12, 21), '#f7d38a'); s.line([(CX + 50, y + 12), (CX + 56, y + 22), (CX + 49, y + 31), (CX + 45, y + 22)], 3, '#c98a3a'); grip('amira', y + 24, 34)(s)
def amira_over(s, x, y, d, t):
    painted(s, blob((x - 58, y - 14), (x - 40 + d * .4, y - 40), (x + d, y - 46), (x + 46 + d * .3, y - 38), (x + 58, y - 12), (x + 62, y - 46), (x, y - 74), (x - 64, y - 48)), '#2a1a1c', 30)
    painted(s, blob((x - 66, y - 26), (x - 60, y - 78), (x - 10, y - 100), (x + 46, y - 86), (x + 66, y - 40), (x + 52, y - 48), (x, y - 62), (x - 52, y - 44)), '#f27a5e', 12)
who('amira', skin='#b07048', hair='#2a1a1c', coat='#2f8f96', legs='#2b6f78', shoe='#f7ecd4', sh=58, hip=58, wear=amira_wear, hold=towel, standhold=1, reach=34, aw=40, long=370, cheek='#c8503c', lip='#7a2b2a',
    back=hairback('#e0644c', lambda x, y, d, t: [blob((x - 64 - d * .4, y - 50), (x + 58, y - 50), (x + 62 - d, y + 30), (x + 34 - d, y + 66), (x - 44 - d * .4, y + 66), (x - 68 - d * .4, y + 26))]), over=amira_over, rx=54, ry=64, eye=6, nose=(20, 11), mouth=16)

# Pia: eight, two red plaits, green pinafore, a music box she should not have
def pia_wear(s, tor, low, pose):
    s.fill(blob((CX - 46, 58), (CX, 72), (CX + 46, 58), (CX + 56, 120), (CX - 56, 120)), '#fbeed2', ang=5, inside=tor); s.fill(blob((CX - 34, 60), (CX, 78), (CX + 34, 60), (CX + 42, 84), (CX + 10, 96), (CX, 80), (CX - 10, 96), (CX - 42, 84)), '#fffaf0', rough=.5)
    for sd in (-1, 1): s.line([(CX + sd * 34, 72), (CX + sd * 30, 130)], 13, '#4f8f5f'); s.fill(oval(CX + sd * 30, 128, 6, 6), '#e6b23c', rough=.3)
def musicbox(s, pose, z):
    if z == 0: return
    y = 246 if pose != 'stand' else 254; b = box(CX - 38, y + 6, CX + 38, y + 58, 6); painted(s, b, '#7a3f6a', 4); s.fill(box(CX - 42, y - 2, CX + 42, y + 13, 4), '#9a5a86'); [s.fill(oval(CX - 20 + i * 20, y + 34, 6, 8, 20 * i), '#f0b43a', rough=.4) for i in range(3)]
    s.line([(CX + 38, y + 34), (CX + 58, y + 34), (CX + 58, y + 18)], 5, '#c69a3a', soft=False); s.fill(oval(CX + 58, y + 15, 7, 7), '#fbeed2', rough=.3); grip('pia', y + 40, 36)(s)
def pia_over(s, x, y, d, t):
    painted(s, blob((x - 60 - d * .3, y + 2), (x - 64, y - 46), (x - 32, y - 84), (x + 20, y - 86), (x + 60, y - 48), (x + 60, y + 2), (x + 48 + d * .3, y - 24), (x + d, y - 40), (x - 44 + d * .3, y - 22)), '#d8632a', 60)
    [s.fill(oval(x + d + a, y + 20 + b, 2.6, 2.4), '#b8623a', rough=.2, a=.8) for a, b in ((-30, 0), (-22, 5), (-34, 7), (24, 1), (32, 5), (22, 8))]
def plaits(s, x, y, d, t):
    painted(s, blob((x - 60 - d * .4, y - 40), (x + 56, y - 40), (x + 56 - d, y + 16), (x - 60 - d * .4, y + 20)), '#c4551f')
    for sd in (-1, 1):
        bx = x + sd * 60 - d * .8
        for i in range(4): painted(s, oval(bx + sd * (4 + i * 5), y + 26 + i * 19, 15 - i * 1.5, 13), '#d8632a', 40 * sd)
        s.fill(oval(bx + sd * 22, y + 100, 9, 8), '#4f8f5f', rough=.5)
who('pia', skin='#f5cfae', hair='#c4551f', coat='#4f8f5f', skirt='#4f8f5f', sleeve='#fbeed2', legs='#c8402f', shoe='#4a3a34', sh=47, hip=50, small=72, hem=500, long=430, flare=22, wear=pia_wear, hold=musicbox, standhold=1, reach=34, aw=37,
    back=plaits, over=pia_over, rx=56, ry=60, eye=6.4, nose=(14, 8), gap=22)

# Jun: piano tuner, fifty, mustard waistcoat, white sleeves, tuning fork
def jun_wear(s, tor, low, pose):
    lapels(s, '#c9962e', '#fdf6ea', '#33456b', 130); front(s, tor, low, '#c9962e'); buttons(s, CX, 156, 236, 4, '#7b4a2b', 5); s.line([(CX - 6, 200), (CX - 30, 214), (CX - 48, 204)], 3, '#e8dcc0')
def fork(s, pose, z):
    if z == 0: return
    y = 200; s.line([(CX, y + 58), (CX, y + 108)], 10, '#aab2b8'); s.line([(CX - 13, y - 12), (CX - 13, y + 44), (CX, y + 58), (CX + 13, y + 44), (CX + 13, y - 12)], 8, '#aab2b8', soft=False); s.line([(CX - 15, y - 10), (CX - 15, y + 40)], 2.4, '#f4f6f2')
    for sd in (-1, 1): hand(s, CX + sd * 9, y + 86 + sd * 10, C['jun']['skin'], sd * 40, sd)
who('jun', skin='#eebf92', hair='#2a2530', coat='#c9962e', sleeve='#f7efe0', legs='#4b4a5e', shoe='#6b3a22', sh=57, hip=52, wear=jun_wear, hold=fork, standhold=1, reach=22, aw=39, long=370,
    back=nape('#2a2530', 56, 16), over=lambda s, x, y, d, t: (crown('#2a2530', -.6, 92, 34)(s, x, y, d, t), [s.dry(oval(x + sd * 54 - d * .4, y - 14, 7, 18), '#cfc7c8', ang=84, much=.8, soft=4) for sd in ((-1, 1) if not t else (-1,))]), rx=52, ry=68, jaw=.74, nose=(22, 10), eye=4.8, bw=5)

# Bo: ship's captain, large, white cap, sea-green about the cheeks, a plant in a pot
def bo_wear(s, tor, low, pose):
    s.fill(blob((CX - 34, 54), (CX, 62), (CX + 34, 54), (CX + 34, 82), (CX, 92), (CX - 34, 82)), '#fdf6ea', ang=88); front(s, tor, low, '#3a4a78'); [buttons(s, CX + sd * 24, 122, 250, 4, '#e6b23c', 6) for sd in (-1, 1)]
    for sd in (-1, 1): s.fill(poly((CX + sd * 40, 74), (CX + sd * 78, 90), (CX + sd * 76, 102), (CX + sd * 40, 88)), '#e6b23c', rough=.8)
def pot(s, pose, z):
    if z == 0: return
    y = 244
    for a, h in ((-26, 26), (0, 46), (24, 30)): s.line([(CX, y + 12), (CX + a * .6, y - h * .5), (CX + a, y - h)], 4, '#4f7a45'); s.fill(oval(CX + a, y - h, 14, 8, a * 1.4 - 20), '#7fae5a', rough=.6)
    b = poly((CX - 34, y + 10), (CX + 34, y + 10), (CX + 25, y + 66), (CX - 25, y + 66)); painted(s, b, '#c8683f', 5); s.fill(box(CX - 39, y + 4, CX + 39, y + 20, 4), '#d87a4c'); grip('bo', y + 40, 34)(s)
def bo_cap(s, x, y, d, t):
    painted(s, blob((x - 60 - d * .3, y - 6), (x - 60, y - 46), (x, y - 60), (x + 58, y - 46), (x + 58, y - 10), (x + 48 + d * .3, y - 34), (x + d, y - 44), (x - 46, y - 32)), '#c9b48a', 40); cap('#f7f2e6', '#2b3a5e', '#e6b23c')(s, x, y - 2, d, t)
def bo_under(s, x, y, d, t, face): s.dry(oval(x + d, y + 12, 52, 30), '#b9c48a', ang=10, much=.42, soft=14, inside=face)
who('bo', skin='#e8bd98', hair='#c9b48a', coat='#3a4a78', legs='#2f3a5a', shoe='#2b2a33', sh=74, hip=74, wear=bo_wear, hold=pot, standhold=1, reach=34, aw=48, long=430, elbow=16,
    back=lambda s, x, y, d, t: (nape('#c9b48a', 60, 24)(s, x, y, d, t), [painted(s, oval(x + 52 - d * 1.6 + i * 3, y + 40 + i * 20, 15 - i, 13), '#c9b48a', 30) for i in range(4)]), over=bo_cap, under=bo_under, cheek='#c9a070', rx=61, ry=66, jaw=.9, nose=(24, 14), bw=6)

# Dora: net-mender, round, copper bun with two needles in it, patchwork cardigan, knitting
def dora_wear(s, tor, low, pose):
    cols = ('#d8573a', '#f0b43a', '#6fa08a', '#8a5a8f', '#e8a08a', '#4f7fa0')
    for i in range(6):
        for j in range(8): s.fill(box(CX - 108 + i * 36, 60 + j * 38, CX - 74 + i * 36, 96 + j * 38, 3), cols[(i * 2 + j * 3) % 6], ang=(i + j) % 2 * 90, inside=tor, rough=1)
    s.fill(poly((CX - 22, 60), (CX + 22, 60), (CX, 128)), '#fbeed2', rough=.6); front(s, tor, low, '#7a4a3a'); buttons(s, CX + 10, 150, 260, 4, '#fbeed2', 6)
def knitting(s, pose, z):
    if z == 0: return
    y = 250; p = blob((CX - 40, y + 14), (CX + 36, y + 10), (CX + 44, y + 74), (CX + 6, y + 88), (CX - 46, y + 78)); painted(s, p, '#c8402f', 88); [s.line([(CX - 34 + i * 12, y + 24 + j * 14), (CX - 30 + i * 12, y + 30 + j * 14), (CX - 26 + i * 12, y + 24 + j * 14)], 2.6, '#f09a7a') for i in range(6) for j in range(4)]
    s.line([(CX - 62, y - 18), (CX + 30, y + 20)], 5, '#f0dcb0', soft=False); s.line([(CX + 62, y - 22), (CX - 26, y + 18)], 5, '#f0dcb0', soft=False); grip('dora', y + 6, 34, 24)(s)
def dora_over(s, x, y, d, t):
    painted(s, oval(x - 4 - d * .4, y - 88, 34, 28), '#b85a2a', 20); s.line([(x - 44, y - 112), (x + 34, y - 66)], 5, '#f0dcb0', soft=False); s.line([(x + 38, y - 112), (x - 40, y - 68)], 5, '#f0dcb0', soft=False)
    crown('#c8683a', 0, 78, 36)(s, x, y, d, t)
who('dora', skin='#f0c4a2', hair='#b85a2a', coat='#d8923a', skirt='#5a4a70', legs='#f0c4a2', bare=1, shoe='#3f7f6e', sh=68, hip=76, small=24, hem=548, long=430, wear=dora_wear, hold=knitting, standhold=1, reach=32, aw=44,
    back=nape('#b85a2a', 60, 20), over=dora_over, rx=62, ry=62, jaw=.9, nose=(18, 12), cheek='#e8604a', lip='#a8322d')

# Yrsa: keeper of the pass, tallest of all, white parka with a fur hood, steaming mug
def yrsa_wear(s, tor, low, pose):
    s.line([(CX, 100), (CX + 1, low)], 5, '#8a9ab0'); [s.line([(CX - 13, 140 + i * 40), (CX + 13, 138 + i * 40)], 8, '#7b4a2b') for i in range(4)]; s.fill(box(CX - 58, 112, CX - 26, 140, 3), '#d8402f', rough=.6, inside=tor); s.line([(CX - 42, 116), (CX - 42, 136)], 6, '#fffaf0'); s.line([(CX - 52, 126), (CX - 32, 126)], 6, '#fffaf0')
def mug(s, pose, z):
    if z == 0: return
    y = 246; b = box(CX - 27, y, CX + 27, y + 54, 7); painted(s, b, '#4f7fa0', 86); s.fill(oval(CX, y + 2, 26, 6), '#5b3423', rough=.3); s.fill(cut(oval(CX + 32, y + 28, 15, 17), oval(CX + 32, y + 28, 8, 10)), '#4f7fa0'); [s.line([(CX + a, y - 8), (CX + a + 7, y - 20), (CX + a, y - 32)], 4, '#fffaf0', a=.7) for a in (-12, 8)]; grip('yrsa', y + 30, 28)(s)
def yrsa_back(s, x, y, d, t):
    painted(s, blob((x - 84 - d * .2, y - 20), (x - 66, y - 88), (x, y - 114), (x + 66, y - 88), (x + 84 - d * .4, y - 20), (x + 74 - d, y + 62), (x, y + 92), (x - 76 - d * .4, y + 62)), '#e4e9ee', 60); painted(s, blob((x - 60, y - 40), (x + 58, y - 40), (x + 60 - d, y + 30), (x - 62, y + 34)), '#1f1a24')
def yrsa_over(s, x, y, d, t):
    crown('#1f1a24', 0, 78, 38)(s, x, y, d, t)
    for i in range(23): a = -2.45 + i * 4.9 / 22; p = oval(x + math.sin(a) * 76 - d * .15, y - 8 - math.cos(a) * 88, 17, 14, math.degrees(a)); s.fill(p, '#c9a882', ang=math.degrees(a)); s.dry(moved(p, 3, 4), '#7b5a42', ang=math.degrees(a), much=.55, soft=4, inside=p)
who('yrsa', skin='#a8683f', hair='#1f1a24', coat='#eef1f2', legs='#5a6a80', shoe='#7b4a2b', sh=76, hip=70, wear=yrsa_wear, hold=mug, standhold=1, reach=30, aw=50, long=440, elbow=14, cuff='#c9a882',
    back=yrsa_back, over=yrsa_over, rx=56, ry=66, jaw=.86, nose=(20, 13), cheek='#d8503c', lip='#7a2b2a', mouth=15)

# Tilda: astronomer, silver cloud of hair, midnight cape with stars, brass telescope
def tilda_wear(s, tor, low, pose):
    s.fill(blob((CX - 40, 54), (CX, 66), (CX + 40, 54), (CX + 38, 80), (CX, 92), (CX - 38, 80)), '#e6b23c', ang=5); front(s, tor, low, '#2f3566')
    for a, b, r in ((-50, 130, 5), (-24, 170, 4), (-56, 210, 4), (30, 126, 4), (54, 168, 5), (26, 206, 5), (52, 250, 4), (-30, 250, 5), (-14, 126, 3)): s.fill(poly(*[(CX + a + math.sin(k * math.pi / 5) * r * (2 if k % 2 == 0 else .9), b - math.cos(k * math.pi / 5) * r * (2 if k % 2 == 0 else .9)) for k in range(10)]), '#fbe3a0', rough=.2, inside=tor)
def telescope(s, pose, z):
    if z == 0: return
    y = 272
    for a, b, w in ((-76, -20, 26), (-24, 34, 21), (30, 80, 16)): q = stroke([(CX + a, y + 14 - (a + 76) * .22), (CX + b, y + 14 - (b + 76) * .22)], w, soft=False); painted(s, q, '#c69a3a', 80); s.line([(CX + b, y + 14 - (b + 76) * .22 - w / 2), (CX + b, y + 14 - (b + 76) * .22 + w / 2)], 5, '#7b4a2b')
    hand(s, CX - 34, y + 8, C['tilda']['skin'], -10, -1); hand(s, CX + 30, y - 6, C['tilda']['skin'], 14, 1)
def tilda_back(s, x, y, d, t): [painted(s, oval(x + math.sin(a) * 58 - d * .5, y - 26 - math.cos(a) * 50, 36, 33), '#cfd0da', 40 * i) for i, a in enumerate((-2.0, -1.35, -.65, 0, .65, 1.35, 2.0))]
def tilda_over(s, x, y, d, t): [painted(s, oval(x + math.sin(a) * 46 + d * .2, y - 34 - math.cos(a) * 34, 24, 20), '#dfe0e6', 50 * i) for i, a in enumerate((-1.45, -.9, -.3, .3, .9, 1.45))]
who('tilda', skin='#6b4030', hair='#cfd0da', coat='#2f3566', skirt='#3f4a86', legs='#3f3550', shoe='#c69a3a', sh=64, hip=66, hem=560, long=400, flare=26, wear=tilda_wear, hold=telescope, standhold=1, reach=30, aw=44,
    back=tilda_back, over=tilda_over, rx=55, ry=65, nose=(21, 13), cheek='#a84a3a', lip='#8a2f3a', brow='#b9bac6')

# Rico: nineteen, plum hoodie, black curls, a sling sticking out of the front pocket
def rico_wear(s, tor, low, pose):
    s.fill(blob((CX - 52, 56), (CX, 84), (CX + 52, 56), (CX + 46, 96), (CX, 118), (CX - 46, 96)), dark('#a0415f', .28), ang=10); [s.line([(CX + sd * 14, 104), (CX + sd * 16, 160)], 4, '#fbeed2') for sd in (-1, 1)]; s.fill(blob((CX - 44, 230), (CX + 44, 230), (CX + 56, 290), (CX - 56, 290)), dark('#a0415f', .16), ang=4, inside=tor)
def sling(s, pose, z):
    if z == 0: return
    y = 240; s.line([(CX, y + 72), (CX, y + 34)], 12, '#9a6a3a'); s.line([(CX - 22, y), (CX - 17, y + 24), (CX, y + 38), (CX + 17, y + 24), (CX + 22, y)], 10, '#9a6a3a', soft=False); s.line([(CX - 22, y + 4), (CX, y + 18), (CX + 22, y + 4)], 4, '#c8402f'); grip('rico', y + 58, 14, 30)(s)
def rico_over(s, x, y, d, t): [painted(s, oval(x + math.sin(a) * 50 + d * .15, y - 40 - math.cos(a) * r, 21, 19), '#241a20', 60 * i) for i, (a, r) in enumerate(((-1.5, 26), (-1.0, 34), (-.45, 44), (.1, 46), (.6, 42), (1.1, 33), (1.55, 24), (-.7, 14), (0, 18), (.7, 13)))]
who('rico', skin='#c98a5e', hair='#241a20', coat='#a0415f', legs='#4a5a7a', shoe='#f0b43a', sh=60, hip=52, wear=rico_wear, hold=sling, standhold=1, reach=16, aw=44, long=390, elbow=24,
    back=nape('#241a20', 57, 14), over=rico_over, rx=52, ry=65, jaw=.76, nose=(21, 11), bw=6)

# Nils: woodcarver, very large, long fair beard, green checked shirt, a wooden head in his lap
def nils_wear(s, tor, low, pose):
    for i in range(-3, 4): s.line([(CX + i * 24, 78 + abs(i) * 5), (CX + i * 25, low)], 7, '#2f5f45', a=.8)
    for j in range(6): s.fill(box(CX - 100, 96 + j * 38, CX + 100, 104 + j * 38), '#2f5f45', a=.8, inside=tor)
    for sd in (-1, 1): s.line([(CX + sd * 40, 62), (CX + sd * 36, low - 20)], 12, '#7b4a2b')
def carving(s, pose, z):
    if z == 0: return
    y = 256; f = oval(CX, y + 20, 32, 40); painted(s, f, '#d9a566', 86); [s.line([(CX + sd * 12 - 6, y + 14), (CX + sd * 12 + 6, y + 14)], 3, '#7b4a22') for sd in (-1, 1)]; s.line([(CX, y + 14), (CX + 3, y + 28)], 3, '#7b4a22'); s.line([(CX - 10, y + 38), (CX, y + 41), (CX + 10, y + 37)], 3, '#7b4a22'); s.line([(CX - 26, y - 4), (CX, y - 14), (CX + 26, y - 4)], 7, '#a9743a'); grip('nils', y + 32, 34)(s)
who('nils', skin='#efbf9c', hair='#d9b56a', coat='#5f9a6a', legs='#6b5236', shoe='#4a3a34', sh=84, hip=78, wear=nils_wear, hold=carving, standhold=1, reach=34, aw=52, long=390, elbow=14,
    back=nape('#cfa850', 64, 30), front=beard('#d9b56a'), over=crown('#d9b56a', .4, 86, 44), rx=61, ry=68, jaw=.9, nose=(25, 15), bw=8, mouth=10, eye=4.8)

# Marta: Petra's mother, red checked coat, short dark hair with one grey streak, a pot of soup
def marta_wear(s, tor, low, pose):
    for i in range(-2, 3): s.line([(CX + i * 24, 84), (CX + i * 25, low)], 5, '#7a2430', a=.75)
    for j in range(7): s.fill(box(CX - 100, 84 + j * 34, CX + 100, 89 + j * 34), '#7a2430', a=.75, inside=tor)
    s.fill(blob((CX - 40, 56), (CX, 68), (CX + 40, 56), (CX + 36, 82), (CX, 92), (CX - 36, 82)), '#5f9aa0', ang=5); front(s, tor, low, '#c8483a'); buttons(s, CX + 10, 130, 262, 4, '#fbeed2', 6.5)
def soup(s, pose, z):
    if z == 0: return
    y = 246; b = blob((CX - 46, y + 12), (CX + 46, y + 12), (CX + 44, y + 58), (CX + 26, y + 70), (CX - 26, y + 70), (CX - 44, y + 58)); painted(s, b, '#3f7f8a', 5); s.fill(blob((CX - 50, y + 12), (CX, y - 8), (CX + 50, y + 12), (CX, y + 20)), '#5f9aa0', ang=5); s.fill(oval(CX, y - 8, 9, 7), '#e6b23c', rough=.4)
    [s.line([(CX + a, y - 18), (CX + a + 7, y - 29), (CX + a, y - 40)], 4, '#fffaf0', a=.7) for a in (-20, 14)]; grip('marta', y + 32, 49)(s)
def marta_over(s, x, y, d, t):
    painted(s, blob((x - 62 - d * .3, y + 22), (x - 64, y - 44), (x - 26, y - 82), (x + 20, y - 82), (x + 60, y - 48), (x + 62, y + 18), (x + 47 + d * .3, y - 12), (x + 40 + d, y - 34), (x + d, y - 30), (x - 38 + d, y - 32), (x - 46 + d * .3, y - 6)), '#3a2a34', 80); s.line([(x + 14, y - 80), (x + 26 + d * .5, y - 58), (x + 32 + d, y - 32)], 9, '#dcd4d8')
who('marta', skin='#e0a988', hair='#3a2a34', coat='#c8483a', legs='#4a4a60', shoe='#5b3a2a', sh=62, hip=64, wear=marta_wear, hold=soup, standhold=1, reach=48, aw=42, long=440,
    back=hairback('#3a2a34', lambda x, y, d, t: [blob((x - 64 - d * .4, y - 40), (x + 60, y - 40), (x + 64 - d, y + 34), (x + 46 - d, y + 46), (x - 52 - d * .4, y + 46), (x - 68 - d * .4, y + 30))]), over=marta_over, rx=55, ry=65, nose=(21, 11), mouth=16)

# Viktor: the collector, thin, black coat with a velvet collar, white gloves, monocle, silver pointed beard
def viktor_wear(s, tor, low, pose):
    lapels(s, '#6a2f4a', '#fdf6ea', '#2f7f86', 140); front(s, tor, low, '#35303f'); buttons(s, CX, 170, 262, 3, '#c9b48a', 5.5); s.line([(CX - 46, 150), (CX - 20, 176), (CX + 2, 170)], 3, '#e6b23c')
def dome(s, pose, z):
    if z == 0: return
    y = 214; g = join(oval(CX, y + 30, 36, 38), box(CX - 36, y + 30, CX + 36, y + 76)); s.fill(g, '#dcebec', a=.72, rough=.4); s.fill(oval(CX, y + 48, 21, 21), '#c69a3a'); s.fill(oval(CX, y + 48, 16, 16), '#fffaf0', rough=.4); s.line([(CX, y + 38), (CX, y + 48), (CX + 8, y + 50)], 3, INK, soft=False); s.line([(CX - 26, y + 16), (CX - 28, y + 62)], 4, '#ffffff', a=.9)
    s.fill(box(CX - 46, y + 74, CX + 46, y + 88, 4), '#5b3423'); [hand(s, CX + sd * 42, y + 78, '#fdf8ee', sd * 12, sd) for sd in (-1, 1)]
def viktor_front(s, x, y, d, t):
    my = y + 34; bx = x + d; s.fill(blob((bx + 3, my - 3), (bx + 26, my + 2), (bx + 30, my + 6), (bx + 3, my + 6), (bx - 26, my + 6), (bx - 22, my + 2)), '#dcd6da', rough=.4)
    painted(s, blob((bx - 15, my + 24), (bx + 2, my + 18), (bx + 20, my + 24), (bx + 14, my + 46), (bx + 2, my + 64), (bx - 10, my + 46)), '#dcd6da', 88)
def viktor_over(s, x, y, d, t):
    crown('#cfc8ce', .8, 84, 46)(s, x, y, d, t); ex = x + d + 23 - 5 * t; s.fill(cut(oval(ex, y + 3, 17, 17), oval(ex, y + 3, 13.5, 13.5)), '#e6b23c', rough=.3); s.line([(ex + 14, y + 14), (ex + 20, y + 60)], 2.4, '#e6b23c')
who('viktor', skin='#ecc7ac', hair='#cfc8ce', coat='#35303f', legs='#2b2733', shoe='#1f1a24', sh=58, hip=50, wear=viktor_wear, hold=dome, standhold=1, reach=40, aw=38, long=450, cuff='#fdf8ee',
    back=nape('#cfc8ce', 53, 12), front=viktor_front, over=viktor_over, rx=49, ry=72, jaw=.66, nose=(31, 10), bw=5, mouth=9)
