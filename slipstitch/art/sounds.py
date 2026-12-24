"""Cuts and tunes the recordings, plays the music with them and packs everything into one file.
usage: sounds.py <folder with earshot's mp3 files> <assets folder>"""
import math
import subprocess
import sys
import numpy as np
from numba import njit
from scipy.signal import butter, fftconvolve, sosfilt, sosfiltfilt

R = 32000
SRC = ''
rng = np.random.default_rng(12)


def load(n):
    r = subprocess.run(['ffmpeg', '-v', 'error', '-i', '%s/%s.mp3' % (SRC, n), '-ac', '1', '-ar', str(R), '-f', 'f32le', '-'], capture_output=True, check=True)
    x = np.frombuffer(r.stdout, np.float32).astype(np.float64)
    a = np.abs(x)
    s = int(np.argmax(a > a.max() * 0.02))
    return x[max(0, s - 40):]


def filt(x, lo=None, hi=None, order=2):
    if lo:
        x = sosfiltfilt(butter(order, lo, 'high', fs=R, output='sos'), x)
    if hi:
        x = sosfiltfilt(butter(order, hi, 'low', fs=R, output='sos'), x)
    return x


def pitch(x, k):
    n = int(len(x) / k)
    return np.interp(np.arange(n) * k, np.arange(len(x)), x)


def fade(x, a=0.002, b=0.03):
    x = x.copy()
    n, m = int(a * R), int(b * R)
    x[:n] *= np.linspace(0, 1, n)
    x[-m:] *= np.linspace(1, 0, m) ** 1.5
    return x


def norm(x, p=0.8):
    return x / np.abs(x).max() * p


def mix(*parts):
    """(sound, seconds, gain) laid over one another."""
    n = max(int(t * R) + len(x) for x, t, _ in parts)
    o = np.zeros(n)
    for x, t, g in parts:
        i = int(t * R)
        o[i:i + len(x)] += x * g
    return o


def room(x, secs=0.9, wet=0.18, seed=3, dark=3200):
    n = int(secs * R)
    r = np.random.default_rng(seed).normal(0, 1, n) * np.exp(-np.arange(n) / R * 6.9 / secs)
    r = filt(r, 250, dark)
    r /= np.sqrt((r * r).sum())
    return np.concatenate([x, np.zeros(n)]) + fftconvolve(np.concatenate([x, np.zeros(n)]), r)[:len(x) + n] * wet


def ring(x, cross):
    """Makes the end run into the beginning."""
    c = int(cross * R)
    t = np.linspace(0, math.pi / 2, c)
    y = x[:-c].copy()
    y[:c] = x[:c] * np.sin(t) + x[-c:] * np.cos(t)
    return y


# ---- Snow ----------------------------------------------------------------------------------------------------------

def edge():
    """An edge cutting packed snow: a skate's scrape brought down low, with footsteps' crunch broken over it."""
    s = pitch(load('ice_skate-glide'), 0.62)
    s = filt(s, 110, 1500)
    s = s[int(0.8 * R):int(8.2 * R)]
    env = np.sqrt(np.convolve(s * s, np.ones(6000) / 6000, 'same')) + 1e-4
    s = s / env
    crunch = filt(pitch(load('step-snow'), 0.55), 90, 1700)
    o = np.zeros(len(s))
    t = 0
    while t < len(s) - len(crunch):
        k = rng.uniform(0.8, 1.25)
        c = pitch(crunch, k)
        c = c[:min(len(c), len(o) - t)]
        o[t:t + len(c)] += c * rng.uniform(0.5, 1.0)
        t += int(rng.uniform(0.05, 0.12) * R)
    o /= np.sqrt((o * o).mean())
    return norm(ring(s * 0.45 + o * 0.75, 0.4), 0.7)


def slide():
    """Skis pushed sideways: the same snow, broader and rougher."""
    c0 = filt(load('step-powder'), 120, 2300)
    c1 = filt(load('step-snow'), 120, 2300)
    n = 4 * R
    o = np.zeros(n + R)
    t = 0
    while t < n:
        c = pitch(c0 if rng.random() < 0.5 else c1, rng.uniform(0.55, 0.85))
        c = c[:min(len(c), len(o) - t)]
        o[t:t + len(c)] += c * rng.uniform(0.4, 1.0)
        t += int(rng.uniform(0.02, 0.05) * R)
    return norm(ring(o[:n], 0.4), 0.7)


# ---- Music ---------------------------------------------------------------------------------------------------------

ROOT = {'nylon_guitar': 57, 'upright_bass': 38, 'vibraphone': 65, 'glockenspiel': 84, 'felt_piano': 72, 'pizzicato': 72.15, 'harp': 72, 'kalimba': 72,
        'celesta': 72, 'dulcimer': 69, 'marimba': 72, 'hand_bell': 60, 'music_box': 84}
CACHE = {}


def tone(name, midi, vel=1.0, hold=None):
    if name not in CACHE:
        CACHE[name] = norm(load('note-' + name), 1)
    key = (name, midi)
    if key not in CACHE:
        CACHE[key] = pitch(CACHE[name], 2 ** ((midi - ROOT[name]) / 12))
    x = CACHE[key]
    if hold:
        n = min(len(x), int(hold * R))
        x = x[:n] * np.concatenate([np.ones(max(0, n - 2400)), np.linspace(1, 0, min(n, 2400)) ** 1.3])
    return x * vel


class Tape:
    """One part of a tune; what rings past the end comes back at the beginning."""

    def __init__(self, secs):
        self.n = int(secs * R)
        self.x = np.zeros(self.n)

    def add(self, x, t, g=1.0, loose=0.006):
        i = int((t + rng.uniform(-loose, loose)) * R) % self.n
        while len(x):
            m = min(len(x), self.n - i)
            self.x[i:i + m] += x[:m] * g
            x, i = x[m:], 0

    def done(self, wet=0.16, secs=1.3):
        y = room(self.x, secs, wet)
        o = y[:self.n].copy()
        o[:len(y) - self.n] += y[self.n:]
        return o


MAJ, MIN = (0, 4, 7), (0, 3, 7)


def waltz():
    """For the daylight mountains: a slow country waltz in D. A pair of turns takes about two bars."""
    beat = 60 / 118
    bar = 3 * beat
    D, G, AA, BM, EM, FM = (50, MAJ), (43, MAJ), (45, MAJ), (47, MIN), (40, MIN), (42, MIN)
    ch = [D, D, G, G, AA, AA, D, D, D, BM, G, EM, AA, AA, D, D, G, G, D, D, EM, AA, FM, BM, D, BM, G, EM, AA, AA, D, D]
    tune = """
    1:78 1:81 1:86|2:85 1:81|1:83 1:79 1:83|3:81|1:76 1:79 1:81|1.5:83 .5:81 1:79|2:78 1:76|3:74
    1:78 1:81 1:86|1:85 1:86 1:90|2:88 1:86|1:83 1:79 1:76|1:81 1:85 1:88|1.5:86 .5:85 1:83|2:86 1:81|3:86
    2:83 1:79|1:83 1:86 1:91|2:90 1:86|3:81|1:79 1:83 1:88|2:85 1:81|1:81 1:85 1:90|2:86 1:83
    1:78 1:81 1:86|2:85 1:83|1:83 1:86 1:91|2:88 1:86|1:85 1:81 1:76|1:81 1:83 1:85|3:86|3:0"""
    total = bar * 32
    low, mid, top, rhy = Tape(total), Tape(total), Tape(total), Tape(total)
    for i, (r, q) in enumerate(ch):
        t = i * bar
        nxt = ch[(i + 1) % 32][0]
        b = r if r >= 40 else r + 12
        if i % 2 and nxt == r:
            b = r + (7 if r + 7 < 53 else -5)
        low.add(tone('upright_bass', b, 0.95), t)
        for k in (1, 2):
            for j, n in enumerate(q):
                p = r + n + 12
                while p < 57:
                    p += 12
                while p > 70:
                    p -= 12
                low.add(tone('nylon_guitar', p, 0.26 if k == 1 else 0.21, 0.55), t + k * beat + j * 0.012)
        a = [r + 24 + n for n in (0, q[1], 7, 12, 7, q[1])]
        for k, p in enumerate(a):
            while p > 81:
                p -= 12
            mid.add(tone('pizzicato', p, 0.34 if k % 2 == 0 else 0.24), t + k * beat / 2)
        rhy.add(BRUSH, t + beat, 0.30)
        rhy.add(BRUSH, t + 2 * beat, 0.42)
        if i % 4 == 3:
            rhy.add(BRUSH, t + 2.5 * beat, 0.22)
        if i % 8 == 0:
            rhy.add(tone('hand_bell', 74, 0.18), t)
    for i, b in enumerate(q for l in tune.strip().split('\n') for q in l.split('|')):
        t = i * bar
        for e in b.split():
            d, p = e.split(':')
            if int(p):
                top.add(tone('dulcimer', int(p) - 12, 0.42), t)
                top.add(tone('glockenspiel', int(p), 0.10), t + 0.004)
            t += float(d) * beat
    return [low.done(), mid.done(), top.done(0.22), rhy.done(0.12)], total


def nocturne():
    """For the two night mountains: harp, vibraphone and kalimba in E minor."""
    beat = 60 / 84
    bar = 4 * beat
    EM, C, G, D, AM, B = (40, MIN), (48, MAJ), (43, MAJ), (50, MAJ), (45, MIN), (47, MIN)
    ch = [EM, C, G, D, EM, C, AM, B, C, G, AM, EM, C, D, EM, EM]
    tune = """2:76 1:79 1:83|3:79 1:76|2:74 1:79 1:78|4:74|2:76 1:79 1:83|2:84 2:83|1:81 1:79 2:76|4:78
    2:79 1:76 1:72|2:74 2:79|1:76 1:81 2:84|3:83 1:79|2:79 1:84 1:83|2:81 1:78 1:74|4:76|4:0"""
    total = bar * 16
    low, mid, top, rhy = Tape(total), Tape(total), Tape(total), Tape(total)
    for i, (r, q) in enumerate(ch):
        t = i * bar
        low.add(tone('upright_bass', r, 0.9), t)
        low.add(tone('upright_bass', r + 7 if r < 46 else r - 5, 0.55), t + 2.5 * beat)
        pat = [0, 7, 12, 12 + q[1], 19, 12 + q[1], 12, 7]
        for k, p in enumerate(pat):
            low.add(tone('harp', r + 12 + p, 0.30 if k % 4 == 0 else 0.20), t + k * beat / 2)
        for k, p in ((1.5, 24 + q[1]), (2.0, 31), (3.5, 24)):
            pp = r + p
            while pp > 84:
                pp -= 12
            mid.add(tone('kalimba', pp, 0.42), t + k * beat)
        for k in (1, 3):
            rhy.add(BRUSH, t + k * beat, 0.30)
        rhy.add(tone('marimba', r + 24 if r < 46 else r + 12, 0.16), t + 3.5 * beat)
    for i, b in enumerate(q for l in tune.strip().split('\n') for q in l.split('|')):
        t = i * bar
        for e in b.split():
            d, p = e.split(':')
            if int(p):
                top.add(tone('vibraphone', int(p) - 12, 0.20, float(d) * beat + 0.8), t)
                top.add(tone('celesta', int(p), 0.09), t)
            t += float(d) * beat
    return [low.done(0.22), mid.done(0.24), top.done(0.26), rhy.done(0.14)], total


def parlour():
    """For the menus: the waltz again, half as busy, on a felt piano and a harp."""
    beat = 60 / 92
    bar = 3 * beat
    ch = [(50, MAJ), (47, MIN), (43, MAJ), (45, MAJ), (50, MAJ), (42, MIN), (43, MAJ), (45, MAJ),
          (47, MIN), (43, MAJ), (50, MAJ), (45, MAJ), (43, MAJ), (45, MAJ), (50, MAJ), (50, MAJ)]
    tune = '2:78 1:81|3:86|2:83 1:79|3:76|1:78 1:81 1:86|2:85 1:81|2:83 1:86|3:85|2:86 1:83|2:79 1:83|1:81 1:78 1:74|3:76|1:79 1:83 1:86|2:85 1:81|3:86|3:0'
    total = bar * 16
    x = Tape(total)
    for i, (r, q) in enumerate(ch):
        t = i * bar
        x.add(tone('felt_piano', r, 0.40), t)
        for k, n in ((1, q[1] + 12), (1.5, 19), (2, 24), (2.5, 19)):
            x.add(tone('harp', r + n, 0.20), t + k * beat)
    for i, b in enumerate(tune.split('|')):
        t = i * bar
        for e in b.split():
            d, p = e.split(':')
            if int(p):
                x.add(tone('felt_piano', int(p) - 12, 0.42), t)
            t += float(d) * beat
    return x.done(0.26, 1.6), total


# ---- Packing -------------------------------------------------------------------------------------------------------

STEP = np.array([int(v) for v in """7 8 9 10 11 12 13 14 16 17 19 21 23 25 28 31 34 37 41 45 50 55 60 66 73 80 88 97 107 118 130 143 157 173 190 209 230 253
279 307 337 371 408 449 494 544 598 658 724 796 876 963 1060 1166 1282 1411 1552 1707 1878 2066 2272 2499 2749 3024 3327 3660 4026 4428 4871 5358 5894 6484 7132
7845 8630 9493 10442 11487 12635 13899 15289 16818 18500 20350 22385 24623 27086 29794 32767""".split()])


@njit(cache=True)
def ima(x, STEP):
    out = np.zeros((len(x) + 1) // 2, np.uint8)
    p, ix = 0, 0
    move = (-1, -1, -1, -1, 2, 4, 6, 8)
    for i in range(len(x)):
        st = STEP[ix]
        d = x[i] - p
        v = 0
        if d < 0:
            v, d = 8, -d
        q = st >> 3
        if d >= st:
            v |= 4
            d -= st
            q += st
        if d >= st >> 1:
            v |= 2
            d -= st >> 1
            q += st >> 1
        if d >= st >> 2:
            v |= 1
            q += st >> 2
        p = max(-32768, min(32767, p - q if v & 8 else p + q))
        ix = max(0, min(88, ix + move[v & 7]))
        out[i // 2] |= v << (4 * (i & 1))
    return out


def main():
    global SRC, BRUSH
    SRC, out = sys.argv[1], sys.argv[2]
    BRUSH = norm(filt(load('snare-brush'), 150, 4200), 0.8)
    cow = load('note-cowbell')
    snow, powder = load('step-snow'), load('step-powder')
    cloth, flag = load('swipe-cloth'), load('cloth-flag')
    s = {}
    s['~edge'] = edge()
    s['~slide'] = slide()
    s['~flap'] = norm(ring(filt(np.tile(pitch(flag[:int(0.9 * R)], 1.25), 4), 90, 1800), 0.2), 0.6)
    s['push'] = fade(mix((filt(pitch(snow, 0.8), 90, 2600), 0, 1.0), (filt(pitch(snow, 0.7), 90, 2600), 0.24, 0.8), (pitch(cloth, 1.1), 0.02, 0.6)))
    s['land'] = fade(mix((filt(pitch(powder, 0.62), 60, 1500), 0, 0.9), (pitch(load('thump-soft'), 0.8), 0, 0.9)))
    s['thump'] = fade(mix((pitch(load('hurt-thud'), 0.9), 0, 0.9), (filt(pitch(powder, 0.7), 80, 1800), 0.03, 0.7), (pitch(cloth, 0.8), 0.05, 0.7)))
    s['poof'] = fade(mix((pitch(load('blow-puff'), 0.8), 0, 0.7), (pitch(cloth, 0.75), 0, 0.8), (filt(pitch(powder, 0.75), 80, 2000), 0.04, 0.6)))
    s['brush'] = fade(pitch(load('whoosh-cloth'), 0.95))
    s['tree'] = fade(mix((filt(load('cloth-rustle'), 200, 4200), 0, 0.7), (filt(pitch(load('cloth-rustle'), 0.7), 200, 3600), 0.09, 0.5), (pitch(cloth, 0.9), 0, 0.8)))
    s['tap'] = fade(mix((filt(load('knock-soft')[:int(0.2 * R)], 80, 3600), 0, 0.8), (pitch(cloth, 1.5), 0.0, 0.35)))
    s['turn'] = fade(filt(pitch(cloth, 1.3), 80, 3000))
    s['pull'] = fade(filt(pitch(load('swish-soft'), 0.9), 120, 3000))
    s['note'] = fade(norm(tone('dulcimer', 74), 0.7)[:int(1.6 * R)], 0.001, 0.8)
    s['bell'] = fade(norm(tone('kalimba', 76), 0.7), 0.001, 0.3)
    herd = [(pitch(cow, rng.choice([0.66, 0.75, 0.84, 1.0, 1.12])), rng.uniform(0, 2.4), rng.uniform(0.12, 0.42)) for _ in range(34)]
    cheer = load('crowd-cheer')
    chord = [(tone('dulcimer', p), 0.10 * i, 0.34) for i, p in enumerate((62, 66, 69, 74, 78, 81, 86))]
    chord += [(tone('glockenspiel', 86), 0.62, 0.16), (tone('upright_bass', 38), 0, 0.5)]
    s['win'] = fade(norm(room(mix(*herd, (filt(cheer, 200, 4200), 0.1, 0.30), *chord), 1.2, 0.18), 0.85), 0.002, 1.0)
    herd = [(pitch(cow, rng.choice([0.66, 0.75, 0.84])), rng.uniform(0, 1.6), rng.uniform(0.08, 0.26)) for _ in range(14)]
    s['done'] = fade(norm(room(mix(*herd, *[(tone('dulcimer', p), 0.12 * i, 0.34) for i, p in enumerate((62, 69, 74, 78))], (tone('upright_bass', 38), 0, 0.5)), 1.2, 0.18), 0.7), 0.002, 1.0)
    s['prize'] = fade(norm(room(mix(*[(tone('harp', p), 0.075 * i, 0.3) for i, p in enumerate((62, 66, 69, 74, 78, 81, 86, 90))], (tone('glockenspiel', 98 - 12), 0.62, 0.22)), 1.4, 0.24), 0.7), 0.001, 1.0)
    for k in list(s):
        if k[0] != '~':
            s[k] = norm(s[k], 0.8)
    for name, f in (('day', waltz), ('night', nocturne)):
        parts, total = f()
        peak = np.abs(sum(parts)).max()
        for i, p in enumerate(parts):
            s['%%%s%d' % (name, i)] = p / peak * 0.75
        print(name, round(total, 1), 's')
    p, total = parlour()
    s['%menu0'] = norm(p, 0.6)
    head, body = [], b''
    for k, x in s.items():
        q = np.clip(np.round(x * 32767), -32768, 32767).astype(np.int64)
        e = ima(q, STEP).tobytes()
        head.append('%s %d %d' % (k, len(q), len(body)))
        body += e
    h = '\n'.join(head).encode()
    with open(out + '/sounds.bin', 'wb') as f:
        f.write(len(h).to_bytes(4, 'little') + h + body)
    print('\n'.join(head))
    if len(sys.argv) > 3:
        import soundfile
        for k, x in s.items():
            soundfile.write('%s/%s.wav' % (sys.argv[3], k.strip('~%')), x, R)


if __name__ == '__main__':
    main()
