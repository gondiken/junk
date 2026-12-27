"""Records the songs into assets/songs.bin: songs.py <folder of the unpacked npm packages tonejs-instrument-*-mp3> <folder of earshot's mp3 files> <folder with
@minicut/music-samples-1 and -2 unpacked in 1/ and 2/> <folder for work files> [names of songs to record again]. Needs numpy, scipy, ffmpeg with libopus.
A small street band: plucked bass, guitar and piano on the off-beats, trumpet, saxophone, trombone, clarinet, xylophone, and a kitchen: pops of the mouth, pan, bottle, glass.
songs.bin: count; for each song its name (12 bytes), samples, bytes, and Opus packets (48 kHz, stereo, 20 ms) with their length (2 bytes) before each; the first 312 samples are not played."""
import os, struct, subprocess, sys, wave
from concurrent.futures import ProcessPoolExecutor
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from band import *

MAJ, MIX, MIN, HIJ = [0, 2, 4, 5, 7, 9, 11], [0, 2, 4, 5, 7, 9, 10], [0, 2, 3, 5, 7, 8, 10], [0, 1, 4, 5, 7, 8, 10]
FUNK = dict(kick='X.....X.X..x....', sn='....X..o.o..X..o', hat='x.xxx.xxx.xxx.xx', clap='....X.......X...', pop='..x...x...x..xx.', pan='x..x..x...x.x...')
STOMP = dict(kick='X...X...X...X...', sn='....X.......X..o', hat='..x...x...x...x.', clap='....X.......X...', pop='x..x..x...x...xx', pan='..xx..xx..xx..xx')
SKA = dict(kick='X.......X.x.....', sn='....X.......X...', hat='x.x.x.x.x.x.x.x.', clap='............X...', pop='......x.......xx', pan='..x...x...x...x.')
MAMBO = dict(kick='X.....x.X.....x.', sn='...x..x...x.x...', hat='x.x.x.x.x.x.x.x.', clap='....X.......X.X.', pop='x.xx.xx.x.x.xx.x', pan='X.xxX.xxX.xxX.xx')
# name: speed, root, scale, drums, bass (r root, 5 fifth, 8 octave, - rest, . goes on), chops, chords and tunes, who plays: first, second
SONGS = {
 'nose': dict(bpm=112, root=55, sc=MAJ, kit=FUNK, bass='r..r-.8.r-.5-.67', chop='..x...x...x..x..', ca='G G C D G Em C G', cb='C D Bm Em C D G G', who=('TR', 'SX'),
  a="""r:2 D4:1 ~E4:1 G4:3^ G4:1. r:2 E4:2. G4:2. A4:2|B4:3^ A4:1. G4:4^ r:4 D4:2. E4:2.|G4:3^ G4:1. r:2 A4:2 G4:2. E4:2. D4:4^|r:4 A4:2. B4:2. A4:2^ G4:2. F#4:4
  |r:2 D4:1 ~E4:1 G4:3^ G4:1. r:2 E4:2. G4:2. A4:2|B4:3^ C5:1. B4:4^ G4:4 E4:4^|C5:3^ B4:1. A4:2. G4:2. A4:3^ B4:1. A4:4|G4:4^ D4:2. E4:2. G4:6^\\ r:2""",
  b="""E4:2 ~G4:2 C5:6^v ~B4:2 A4:4^|A4:2 ~B4:2 A4:6^v F#4:2 D4:4^|D4:2 ~F#4:2 B4:6^v ~A4:2 F#4:4^|G4:8^v E4:4^ r:4|E4:2 ~G4:2 C5:4^ C5:2. B4:2. A4:4^|A4:3^ A4:1. B4:2. C5:2. B4:2^ A4:2. F#4:4|G4:3^ G4:1. r:2 G4:2. B4:3^ A4:1. r:2 G4:2.|G4:4^\\ r:12"""),
 'pantry': dict(bpm=124, root=53, sc=MAJ, kit=SKA, bass='r.r.5.5.8.8.5.3.', chop='..x...x...x...x.', ca='F F Bb C F Dm Bb C', cb='Bb C Am Dm Gm C F F', who=('CL', 'TR'),
  a="""C4:2. F4:2. A4:3^ ~G4:1 F4:2. A4:2. C5:4^|A4:3^ F4:1. C4:4 r:4 C4:2. D4:2.|D4:2. F4:2. Bb4:3^ ~A4:1 G4:2. F4:2. D4:4|E4:2. G4:2. C5:2^. Bb4:2. G4:4^ r:4
  |C4:2. F4:2. A4:3^ ~G4:1 F4:2. A4:2. C5:4^|A4:3^ G4:1. F4:4 r:4 F4:2. G4:2.|Bb4:3^ A4:1. G4:2. F4:2. G4:3^ A4:1. Bb4:2. G4:2.|A4:2^. F4:2. G4:2. E4:2. F4:4^ r:4""",
  b="""D4:2. D4:2. F4:4^ Bb4:4v ~A4:2 F4:2.|E4:2. E4:2. G4:4^ C5:4v ~Bb4:2 G4:2.|C5:3^ A4:1. E4:4 A4:3^ G4:1. E4:4|F4:6^v ~E4:2 D4:4 r:4|D4:2. G4:2. Bb4:4^ Bb4:2. A4:2. G4:4|C4:2. E4:2. G4:4^ Bb4:2. A4:2. G4:4|A4:3^ C5:1. A4:2. F4:2. G4:3^ A4:1. G4:2. E4:2.|F4:4^ C4:2. C4:2. F4:4^ r:4"""),
 'market': dict(bpm=118, root=50, sc=MIX, kit=STOMP, bass='r-r-8-r-r-r-57r-', chop='....x..x....x.x.', ca='D D G D D C G D', cb='G D A D G D C A', who=('SX', 'TR'),
  a="""D4:2^. D4:1. D4:1. F#4:2. A4:2. r:2 A4:2^. G4:2. F#4:2.|E4:3^ F#4:1. D4:4 r:4 A3:2. C4:2.|D4:2^. D4:1. D4:1. G4:2. B4:2. r:2 B4:2^. A4:2. G4:2.|F#4:3^ G4:1. A4:6^t r:2 A4:4^
  |D4:2^. D4:1. D4:1. F#4:2. A4:2. r:2 A4:2^. G4:2. F#4:2.|E4:3^ G4:1. C5:4^ G4:4 E4:4|G4:2^. B4:2. A4:2. G4:2. B4:2^. A4:2. G4:2. E4:2.|D4:4^ A3:2. C4:2. D4:4^\\ r:4""",
  b="""B4:3^ B4:1. A4:2. B4:2. G4:6^ r:2|A4:3^ A4:1. F#4:2. A4:2. D4:6^ r:2|E4:2. F#4:2. G4:2. E4:2. C#4:4^ E4:4|F#4:3^ G4:1. F#4:2. E4:2. D4:4^ r:4|B4:3^ B4:1. A4:2. B4:2. G4:6^ r:2|A4:3^ C5:1. A4:2. F#4:2. D4:6^ r:2|E4:2. G4:2. C5:4^ B4:2. G4:2. E4:4|A4:2^. A4:2. r:2 G4:2. E4:4^ C#4:4^"""),
 'juggler': dict(bpm=132, root=60, sc=MAJ, kit=SKA, bass='r.5.r.5.8.5.3.5.', chop='..x...x...x...x.', ca='C C F G C Am Dm G', cb='F G Em Am F G C C', who=('XY', 'CL'),
  a="""G4:2. E4:2. G4:2. C5:2^. B4:2. G4:2. E4:4^|G4:2. E4:2. G4:2. C5:2^. G4:4^ r:4|A4:2. F4:2. A4:2. C5:2^. A4:2. G4:2. F4:4^|D4:2. E4:2. F4:2. F#4:2. G4:4^ G3:4^
  |G4:2. E4:2. G4:2. C5:2^. B4:2. G4:2. E4:4^|A4:2. G4:2. E4:2. C4:2^. E4:4^ r:4|F4:2. A4:2. C5:2^. A4:2. F4:2. D4:2. F4:2^. A4:2.|G4:2^. B3:2. D4:2. F4:2. E4:2. D4:2. C4:4^""",
  b="""C5:4^ A4:2. F4:2. A4:4^ C5:4|B4:4^ G4:2. D4:2. G4:4^ B4:4|G4:4^ E4:2. B3:2. E4:4^ G4:4|A4:6^v ~G4:2 E4:4^ r:4|C5:3^ A4:1. F4:2. A4:2. C5:3^ A4:1. F4:2. A4:2.|B4:3^ G4:1. D4:2. G4:2. B4:3^ A4:1. G4:2. F4:2.|E4:2^. G4:2. C5:2^. G4:2. A4:2^. G4:2. E4:2. D4:2.|C4:4^ G4:2. G4:2. C5:4^ r:4"""),
 'steam': dict(bpm=104, root=57, sc=MIN, kit=FUNK, bass='r--r--8-r--r-57-', chop='....x.......x..x', ca='Am Am Dm Am F G Am E', cb='Dm G C F Dm E Am Am', who=('SX', 'TR'),
  a="""A3:2. C4:1 ~D4:1 E4:3^ E4:1. r:2 D4:2. C4:2. A3:2.|C4:2^. D4:2. E4:6^t r:2 G4:2. E4:2.|F4:3^ F4:1. r:2 E4:2. D4:2^. C4:2. D4:4|E4:3^ D4:1. C4:2. A3:2. A3:4^ r:4
  |C4:2. D4:1 ~E4:1 F4:3^ A4:1. r:2 G4:2. F4:2. C4:2.|D4:2. E4:1 ~F4:1 G4:3^ B4:1. r:2 A4:2. G4:2. D4:2.|C5:3^ B4:1. A4:2. G4:2. A4:2^. G4:2. E4:2. C4:2.|E4:2^. E4:2. G#4:2. B4:2. E4:4^\\ r:4""",
  b="""A4:6^v ~G4:2 F4:4^ D4:4|B4:6^v ~A4:2 G4:4^ D4:4|G4:3^ E4:1. C4:2. E4:2. G4:4^ C5:4|A4:6^v ~G4:2 F4:4^ r:4|F4:2. A4:2. D4:2. F4:2. A4:3^ G4:1. F4:4|E4:2. G#4:2. B4:4^ B4:2. A4:2. G#4:4|A4:3^ E4:1. C4:2. E4:2. A4:3^ G4:1. E4:2. D4:2.|A3:4^ E4:2. G4:2. A4:4^ r:4"""),
 'tent': dict(bpm=138, root=58, sc=MAJ, kit=STOMP, bass='r---5---r---5-3-', chop='..x...x...x...x.', ca='Bb Bb F F F F Bb Bb', cb='Eb Eb Bb Bb C C F F', who=('TR', 'CL'),
  a="""F4:2^. D4:2. F4:2. Bb4:2^. A4:1 ~Bb4:1 A4:1 ~G4:1 F4:4^|F4:2^. D4:2. F4:2. Bb4:2^. F4:4^ r:4|G4:2^. Eb4:2. G4:2. C5:2^. Bb4:1 ~C5:1 Bb4:1 ~A4:1 G4:4^|A4:2^. F4:2. G4:2. A4:2. F4:4^ r:4
  |A4:2^. A4:2. A4:2. C5:2^. Bb4:2. A4:2. G4:4^|G4:2^. G4:2. G4:2. Bb4:2^. A4:2. G4:2. F4:4^|D4:2. F4:2. Bb4:2^. F4:2. G4:2^. F4:2. Eb4:2. C4:2.|D4:2^. F4:2. Bb4:4^ F4:2^. F4:2. Bb3:4^""",
  b="""G4:4^ Bb4:4^ G4:2. F4:2. Eb4:4|G4:2. Bb4:2. G4:4^ Eb4:4^ r:4|F4:4^ Bb4:4^ F4:2. Eb4:2. D4:4|F4:2. Bb4:2. F4:4^ D4:4^ r:4|E4:2^. G4:2. C5:4^ Bb4:2. G4:2. E4:4|C4:2^. E4:2. G4:4^ Bb4:2. A4:2. G4:4|F4:2^. A4:2. C5:4^ A4:2. F4:2. Eb4:4|F4:2^. F4:2. F4:2. F4:2. F4:4^\\ r:4"""),
 'velvet': dict(bpm=120, root=52, sc=HIJ, kit=MAMBO, bass='r..5..8.r.5.8.5.', chop='..x..x....x..x..', ca='E E F E E F G E', cb='Am Am Dm E Am F G E', who=('CL', 'TR'),
  a="""B3:2. E4:2. G#4:3^ ~A4:1 G#4:2. F4:2. E4:4|r:2 E4:2. F4:2. G#4:2. A4:2^ ~G#4:1 ~F4:1 E4:4^|A4:3^ G#4:1. F4:2. G#4:2. A4:3^ B4:1. C5:4^|B4:6^t A4:2. G#4:4^ r:4
  |B3:2. E4:2. G#4:3^ ~A4:1 G#4:2. F4:2. E4:4|C5:3^ B4:1. A4:2. G#4:2. A4:4^ F4:4|D4:2. G4:2. B4:3^ A4:1. G4:2. F4:2. D4:4|E4:2^. F4:2. G#4:2. F4:2. E4:4^ r:4""",
  b="""A4:4^v ~B4:2 C5:6^ A4:4|E4:2. A4:2. C5:2^. B4:2. A4:4^ r:4|F4:4^v ~A4:2 C5:6^ A4:4|B4:2^. A4:2. G#4:2. F4:2. E4:4^ r:4|C5:3^ B4:1. A4:2. B4:2. C5:3^ B4:1. A4:4|A4:3^ G4:1. F4:2. G4:2. A4:3^ G4:1. F4:4|G4:3^ F4:1. E4:2. D4:2. G4:3^ A4:1. B4:4|E4:3^. E4:3^. E4:4^\\ r:6"""),
 'crown': dict(bpm=126, root=62, sc=MIN, kit=FUNK, bass='r-rr8-r-r-rr8-57', chop='..x..x....x...x.', ca='Dm Dm Bb C Dm Dm Gm A', cb='Bb C Am Dm Bb C Dm A', who=('TR', 'SX'),
  a="""D4:3^ D4:1. F4:2. D4:2. A4:4^ r:2 G4:2.|F4:3^ E4:1. D4:4 r:4 A3:2. C4:2.|D4:3^ D4:1. F4:2. D4:2. Bb4:4^ r:2 A4:2.|G4:3^ A4:1. E4:4^ C4:4 r:4
  |D4:3^ D4:1. F4:2. D4:2. A4:4^ r:2 G4:2.|A4:2^. C5:2. A4:2. F4:2. D4:4^ r:4|Bb4:3^ A4:1. G4:2. F4:2. G4:3^ A4:1. Bb4:4|A4:2^. A4:2. G4:2. E4:2. C#4:4^\\ r:4""",
  b="""Bb4:4^v ~A4:2 F4:2. D4:4^ F4:4|C5:4^v ~Bb4:2 G4:2. E4:4^ G4:4|A4:4^ C5:2. A4:2. E4:4^ G4:4|F4:6^v ~E4:2 D4:4^ r:4|D4:2. F4:2. Bb4:4^ Bb4:2. A4:2. F4:4|E4:2. G4:2. C5:4^ C5:2. Bb4:2. G4:4|A4:3^ F4:1. D4:2. F4:2. A4:3^ G4:1. F4:2. E4:2.|A3:2^. C#4:2. E4:2. G4:2. A4:4^ r:4"""),
}
ORDER = [('A', 0, 0), ('A', 1, 1), ('B', 0, 1), ('A', 0, 1), ('C', 1, 0), ('B', 1, 1), ('A', 0, 2), ('A', 1, 2)]
PCN = {'C': 0, 'D': 2, 'E': 4, 'F': 5, 'G': 7, 'A': 9, 'B': 11}


def chord(c):
    minor = c.endswith('m')
    n = c[:-1] if minor else c
    r = PCN[n[0]] + (1 if n[1:] == '#' else -1 if n[1:] == 'b' else 0)
    return r % 12, (0, 3 if minor else 4, 7)


def near(pc, mid_):
    return min((pc + 12 * o for o in range(11)), key=lambda k: abs(k - mid_))


class Plucked:
    """Notes that ring out by themselves: bass, guitar, piano, xylophone."""
    def __init__(s, name, lo=0, hi=127):
        s.n = []
        for f, m in tj(name, lo, hi):
            a = load(f).astype(float)
            i = int(np.argmax(np.abs(a) > .05 * np.abs(a).max()))
            a = a[max(0, i - 60):]
            s.n.append((f0(a, m) if name != 'xylophone' else m, a / np.sqrt((a[:SR // 4] ** 2).mean()) * .1))

    def play(s, out, t, m, d, v, pan, bright=None, tail=.05):
        k, a = min(s.n, key=lambda x: abs(x[0] - m))
        r = 2 ** ((m - k) / 12)
        n = min(int((d + tail) * SR), int(len(a) / r) - 2)
        x = np.interp(np.arange(n) * r, np.arange(len(a)), a) * v
        q = min(n, int(tail * SR))
        x[-q:] *= np.linspace(1, 0, q) ** 1.5
        if bright:
            x = filt(x, None, bright, 1)
        i = int(max(0, t) * SR)
        x = x[:max(0, len(out) - i)]
        out[i:i + len(x), 0] += x * np.cos((pan + 1) * np.pi / 4)
        out[i:i + len(x), 1] += x * np.sin((pan + 1) * np.pi / 4)


db = lambda x: np.sqrt((x ** 2).mean()) + 1e-9
both = lambda f, x: np.stack([f(x[:, 0]), f(x[:, 1])], 1)


def kitchen():
    return {'kick': ([hit('kick-punch', .32), hit('kick-punch', .32, .97)], 1.15, 0), 'sn': ([hit('snare-fat', .24, 1.08), hit('snare-tight', .22)], .62, .05), 'hat': ([hit('hat-closed', .09), hit('hat-closed', .09, 1.05)], .17, .35),
            'clap': ([hit('clap-group', .3), hit('clap-hands', .2)], .42, -.1), 'pop': ([hit('pop-mouth', .16), hit('pop-mouth', .16, 1.25), hit('pop-mouth', .16, .82)], .34, -.45),
            'pan': ([hit('saucepan-hit', .16, 1.5, lo=500, out=.1), hit('bottle-clink', .12, 1.1, out=.08), hit('tick-glass', .1)], .13, .5), 'cr': ([hit('crash-bright', 2.4, out=1.2)], .30, -.25), 'tom': ([hit('tom-mid', .3), hit('tom-floor', .35)], .6, .1)}


def song(name):
    s = SONGS[name]
    six = 15 / s['bpm']
    bar = 16 * six
    K = kitchen()
    H = scale(s['root'], s['sc'])
    up = lambda k: H(k, 1)
    P = dict(TR=Inst(tj('trumpet', 57, 77)), SX=Inst(tj('saxophone', 49, 81), lambda a: filt(a, 100)), CL=Inst(tj('clarinet', 50, 88)), TB=Inst(vs('Tenor Trombone', 3), lambda a: filt(a, 70)))
    BS, GT, PN, XY = Plucked('bass-electric'), Plucked('guitar-nylon', 45, 80), Plucked('piano', 45, 84), Plucked('xylophone')
    begin, plan = 4, []
    for q, who, much in ORDER:
        plan.append((begin, q, who, much))
        begin += 4 if q == 'C' else 8
    end, T = begin, (begin + 1) * bar + 1.5
    Z = lambda: np.zeros((int(T * SR) + SR, 2))
    lead, brass, bass, chops, drums = Z(), Z(), Z(), Z(), Z()
    ch = {}
    for b in range(4):
        ch[b] = s['ca'].split()[b % 2]
    for b0, q, _, _ in plan:
        c = s['cb' if q == 'B' else 'ca'].split()
        for i in range(4 if q == 'C' else 8):
            ch[b0 + i] = c[i]
    ch[end] = s['ca'].split()[0] if name != 'crown' else 'Dm'
    for q in 'ab':
        for i, t in enumerate(s[q].split('|')):
            n = sum(float(re.match(r'~?(?:[A-G][#b]?\d|r):([\d.]+?)\.?(?:[^\d.]|$)', w)[1]) for w in t.split())
            assert abs(n - 16) < .01, (name, q, i, n)
    r = np.random.default_rng(5)
    # the tune, its second voice from the chord, and the section behind it
    def under(m):
        o = []
        for x in m:
            c, th = chord(ch[min(end, int((x.t + .02) / bar))])
            v = [k for t in th for k in (near((c + t) % 12, x.m - 5),) if 3 <= x.m - k <= 9]
            y = min(v, key=lambda k: abs(x.m - k - 4)) if v else H(x.m, -2)
            o.append(Note(x.t, x.d, y, x.v * .95, x.slur, x.orn, x.stac))
        return o
    def tune(who, m, g, seed):
        if who == 'XY':
            for x in m:
                XY.play(lead, x.t, x.m + 12, .4, x.v * 1.1 * g, .12)
                PN.play(lead, x.t, x.m, max(.12, x.d * .8), x.v * .45 * g, -.1)
            return
        lead[:] += section([P[who]], m, T, [(-.12, 1.05 * g), (.10, .55 * g)], seed, up=up, vib=(5.6, .17), bright=1.35)
    for k, (b0, q, w, much) in enumerate(plan):
        if q == 'C':       # only bass, claps and pops, and short calls between them
            t = s['a'].split('|')[0]
            m = [n for n in line(t, s['bpm'], (b0 + 1) * bar)[0]] + [n for n in line(s['a'].split('|')[4 % len(s['a'].split('|'))], s['bpm'], (b0 + 3) * bar)[0]]
            brass += section([P['TR'], P['SX'], P['TB']], m, T, [(-.3, .8), (.3, .7), (.1, .5)], 70 + k, up=up, bright=1.4)
            continue
        m = line(s[q.lower()], s['bpm'], b0 * bar)[0]
        tune(s['who'][w], m, 1, 10 + k)
        if much:
            u = under(m)
            o = 'SX' if s['who'][w] != 'SX' else 'TR'
            brass += section([P[o]], u, T, [(.35, .62)], 20 + k, up=up, bright=1.1)
        if much == 2 or q == 'B':     # the whole section puts in short stabs
            st = []
            for i in range(8):
                c, th = chord(ch[b0 + i])
                for p in ((6, 14) if i % 2 == 0 else (0, 6, 10)):
                    for z, t in enumerate(th):
                        st.append((z, Note((b0 + i) * bar + p * six, 1.5 * six, near((c + t) % 12, 60), 1.15, False, '', True)))
            for z in range(3):
                brass += section([P['TB'], P['TR']], [n for a, n in st if a == z], T, [(-.4 + .35 * z, .42), (.2, .2)], 40 + k * 3 + z, bright=1.5)
    # bass and chops
    for b in range(end):
        c, th = chord(ch[b])
        ro = near(c, 38)
        ro = ro - 12 if ro > 43 else ro
        pat = s['bass'] if b % 8 != 7 else s['bass'][:8] + 'r-5-r-5-'
        for p, q in enumerate(pat):
            if q in '.-':
                continue
            d = 1
            while p + d < 16 and pat[p + d] == '.':
                d += 1
            n = ro + {'r': 0, '5': 7 if ro < 38 else -5, '8': 12, '3': th[1], '6': 9, '7': 10}[q]
            BS.play(bass, b * bar + p * six + r.normal(0, .003), n, d * six * .9, (1.1 if p % 8 == 0 else .92) + r.normal(0, .03), 0)
        if b < 2:
            continue
        for p, q in enumerate(s['chop']):
            if q == 'x':
                for z, t in enumerate(th):
                    n = near((c + t) % 12, 64)
                    GT.play(chops, b * bar + p * six + .006 * z, n, .10, 1.0, .45)
                    PN.play(chops, b * bar + p * six, near((c + t) % 12, 60), .09, .7, -.45)
    g = s['kit']
    drums += kit({k: g[k] for k in ('pop', 'pan')}, K, s['bpm'], end, 0, T, 1)
    drums += kit({k: g[k] for k in ('kick', 'clap')}, K, s['bpm'], 2, 2 * bar, T, 2)
    for k, (b0, q, w, much) in enumerate(plan):
        n = 4 if q == 'C' else 8
        use = ('kick', 'clap') if q == 'C' else ('kick', 'sn', 'hat', 'clap')
        drums += kit({k: g[k] for k in use}, K, s['bpm'], n - .5, b0 * bar, T, 10 + k)
        drums += kit({'sn': ('x.xxX.XX', 'X..X.xXX', 'xxxxX.X.')[k % 3], 'tom': '....x.xx', 'kick': 'X...X...'}, K, s['bpm'], .5, (b0 + n - .5) * bar, T, 30 + k)
        if much or q == 'B':
            drums += kit({'cr': 'X' + '.' * 15}, K, s['bpm'], 1, b0 * bar, T, 50 + k)
    # all together at the end
    c, th = chord(ch[end])
    for z, t in enumerate((0,) + th):
        brass += section([P['TB'], P['TR'], P['SX']], [Note(end * bar, 6 * six, near((c + t) % 12, 55 + 4 * z), 1.2, False, '\\')], T, [(-.3 + .2 * z, .5)], 90 + z, bright=1.4)
    BS.play(bass, end * bar, near(c, 36), 6 * six, 1.1, 0)
    drums += kit({'kick': 'X...............', 'cr': 'X...............', 'sn': 'X...............', 'pop': '..........x.x.X.'}, K, s['bpm'], 1, end * bar, T, 99)
    lead, brass = (both(lambda x: exc(shelf(x, 1400, 5), g=.25), a) for a in (lead, brass))
    bass = both(lambda x: shelf(drive(filt(x, 34) / db(x) * .16, 2.2), 700, 4), bass)
    chops = both(lambda x: shelf(filt(x, 180), 2200, 4), chops)
    t = np.arange(len(lead)) / SR
    duck = (1 - .28 * np.exp(-((t % (4 * six)) / .08)))[:, None] if g is STOMP else 1
    L = lead / db(lead) * .135 + brass / db(brass) * .085 + bass / db(bass) * .095 * duck + chops / db(chops) * .040 * duck
    drums = both(lambda x: shelf(x, 3500, 3), drums) / db(drums) * .105
    ir = room(.7)
    x = both(lambda a: filt(a, 32), L + drums + wet(lead / db(lead) * .06 + brass / db(brass) * .06 + chops / db(chops) * .02 + drums * .16, ir))[:int(T * SR)]
    x = both(lambda a: shelf(bell(bell(a, 75, 4, .7), 330, -3.5, .8), 4500, 7), x)      # full below, clear above
    x = glue(x * (.17 / db(x)), -16, 2.4)
    f = np.ones(len(x))
    f[-SR // 2:] = np.linspace(1, 0, SR // 2)
    x = x * f[:, None]
    return np.tanh(x * (.20 / db(x)) * 1.05) * .92


def wav(f, x):
    w = wave.open(f, 'wb')
    w.setnchannels(2)
    w.setsampwidth(2)
    w.setframerate(SR)
    w.writeframes((np.clip(x, -1, 1) * 32767).astype('<i2').tobytes())
    w.close()


def packets(f):
    """The Opus packets of a recording, out of the Ogg file that ffmpeg makes."""
    subprocess.run(['ffmpeg', '-v', 'error', '-y', '-i', f + '.wav', '-c:a', 'libopus', '-b:a', '64k', '-frame_duration', '20', f + '.opus'], check=True)
    b, o, part, i = open(f + '.opus', 'rb').read(), [], b'', 0
    while i < len(b):
        n = b[i + 26]
        seg = b[i + 27:i + 27 + n]
        i += 27 + n
        for z in seg:
            part += b[i:i + z]
            i += z
            if z < 255:
                o.append(part)
                part = b''
    assert o[0][:8] == b'OpusHead' and struct.unpack('<H', o[0][10:12])[0] == 312
    return o[2:]


def record(a):
    name, work = a
    set_up(*sys.argv[1:4], work + '/keep')
    x = song(name)
    wav('%s/%s.wav' % (work, name), x)
    p = b''.join(struct.pack('<H', len(q)) + q for q in packets(work + '/' + name))
    open('%s/%s.song' % (work, name), 'wb').write(struct.pack('<12sii', name.encode(), len(x), len(p)) + p)
    return '%s %.0f s %.2f MB, level %.3f' % (name, len(x) / SR, len(p) / 1e6, db(x))


if __name__ == '__main__':
    work = sys.argv[4]
    os.makedirs(work, exist_ok=True)
    with ProcessPoolExecutor(4) as e:
        for r in e.map(record, [(n, work) for n in sys.argv[5:] or SONGS]):
            print(r, flush=True)
    b = [open('%s/%s.song' % (work, n), 'rb').read() for n in SONGS]
    open(os.path.join(os.path.dirname(os.path.abspath(__file__)), '../assets/songs.bin'), 'wb').write(struct.pack('<i', len(b)) + b''.join(b))
    print(sum(map(len, b)), 'bytes')
