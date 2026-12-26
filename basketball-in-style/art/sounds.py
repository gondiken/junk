"""Cuts the recordings, plays the music on recorded instruments and packs everything into one file.
usage: sounds.py <folder with earshot's mp3 files> <folder with the basketball recordings> <assets folder> [folder for wav copies]
Where the recordings come from: assets/sound-credits.txt"""
import math
import subprocess
import sys
import wave
import numpy as np
from scipy.signal import butter, sosfiltfilt

R = 32000
SRC, COURT, OUT = sys.argv[1:4]


def load(n, start=0.0, length=None, where=None):
    r = subprocess.run(['ffmpeg', '-v', 'error', '-i', '%s/%s.mp3' % (where or SRC, n), '-ac', '1', '-ar', str(R), '-f', 'f32le', '-'], capture_output=True, check=True)
    x = np.frombuffer(r.stdout, np.float32).astype(np.float64)
    a = np.abs(x)
    x = x[int(start * R):] if where else x[max(0, int(np.argmax(a > a.max() * 0.02)) - 40) + int(start * R):]
    return x[:int(length * R)] if length else x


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
    n, m = max(1, int(a * R)), min(len(x), int(b * R))
    x[:n] *= np.linspace(0, 1, n)
    x[-m:] *= np.linspace(1, 0, m) ** 1.5
    return x


def norm(x, p=0.8):
    return x / np.abs(x).max() * p


def mix(*parts):
    """(sound, seconds, gain) laid over one another."""
    n = max(int(s * R) + len(x) for x, s, _ in parts)
    o = np.zeros(n)
    for x, s, g in parts:
        o[int(s * R):int(s * R) + len(x)] += x * g
    return o


# ---- Music ------------------------------------------------------------------------------------------------------

def tune_of(x):
    """The pitch of a recorded note, in hertz."""
    y = x[int(0.03 * R):int(0.03 * R) + 8192] * np.hanning(min(8192, len(x) - int(0.03 * R)))[:8192]
    n = 1 << 17
    f = np.abs(np.fft.rfft(y, n))
    k = np.arange(len(f)) * R / n
    f[(k < 60) | (k > 2500)] = 0
    # The lowest strong peak is the note itself.
    top = f.max()
    i = int(np.argmax(f > top * 0.35))
    while f[i + 1] > f[i]:
        i += 1
    return k[i]


class Voice:
    """One recorded note, played at any pitch."""

    def __init__(self, name, long, peak=0.8):
        self.x = norm(fade(load(name, 0, long), 0.001, 0.12), peak)
        self.f = tune_of(self.x)
        if abs(self.f / hz(72) - 1) < 0.03:
            # All of these were played as a C; a short note only measures a little off.
            self.f = hz(72)
        self.kept = {}
        print('%s sounds at %.1f Hz' % (name, self.f))

    def at(self, f):
        k = f / self.f
        if k not in self.kept:
            self.kept[k] = fade(pitch(self.x, k), 0.001, 0.05)
        return self.kept[k]


def hz(midi):
    return 440 * 2 ** ((midi - 69) / 12)


def lay(o, x, at, g):
    """Adds a note; what rings past the end comes round to the start, so the loop has no seam."""
    i = int(round(at * R)) % len(o)
    while len(x):
        n = min(len(x), len(o) - i)
        o[i:i + n] += x[:n] * g
        x = x[n:]
        i = 0



# Every tune is a list of parts that loop together. A bar has 16 steps; every second step comes a little late, which makes it swing.

class Band:
    def __init__(self, bpm, bars, swing=0.12):
        self.step = 60 / bpm / 4
        self.swing = swing * self.step
        self.bars = bars
        self.n = int(round(bars * 16 * self.step * R / 2)) * 2

    def track(self):
        return np.zeros(self.n)

    def hit(self, o, x, bar, step, g):
        lay(o, x, (bar * 16 + step) * self.step + (self.swing if step % 2 == 1 else 0), g)

    def beat(self, o, x, line, g, bars=None):
        """line: one sign a step; x loud, o soft, . nothing. Longer lines run over several bars."""
        n = len(line) // 16
        for bar in bars if bars is not None else range(self.bars):
            for i, c in enumerate(line[bar % n * 16:bar % n * 16 + 16]):
                if c != '.':
                    self.hit(o, x, bar, i, g * {'x': 1.0, 'o': 0.45, 'X': 1.25}[c])


def drums():
    d = {}
    def one(name, src, long, lo, hi, b, rate=1.0):
        d[name] = norm(fade(filt(pitch(load(src, 0, long), rate), lo, hi), 0.0005, b))
    one('kick', 'kick-punch', 0.32, 40, 6000, 0.12)
    one('soft', 'cajon-bass', 0.30, 45, 5000, 0.12)
    one('snare', 'snare-tight', 0.30, 120, 11000, 0.12)
    one('fat', 'snare-fat', 0.40, 100, 9000, 0.18)
    one('clap', 'clap-group', 0.30, 300, 9000, 0.14)
    one('hat', 'hat-closed', 0.07, 4000, 15000, 0.05)
    one('open', 'hat-open', 0.26, 3500, 15000, 0.14)
    one('shaker', 'shaker-tick', 0.10, 3000, 15000, 0.06)
    one('rim', 'rim-click', 0.12, 300, 9000, 0.06)
    one('conga', 'conga-open', 0.35, 100, 6000, 0.15)
    one('muted', 'conga-muted', 0.16, 100, 7000, 0.08)
    one('cow', 'tambourine-hit', 0.22, 2000, 14000, 0.12)
    # The ball itself keeps time in some tunes.
    b = load('dribbeln', 0.20, 0.34, COURT)
    d['ball'] = norm(fade(filt(b, 60, 6000), 0.002, 0.12))
    return d


D = {}
V = {}


def note(name, long, midi, cut=None):
    if (name, long) not in V:
        V[(name, long)] = Voice(name, long)
    x = V[(name, long)].at(hz(midi))
    return fade(x[:int(cut * R)], 0.001, 0.05) if cut else x


def bassline(b, o, line, g, sound='note-pluck_bass'):
    """line: for each bar a list of (step, midi, length in steps)."""
    for bar in range(b.bars):
        for s, m, l in line[bar % len(line)]:
            b.hit(o, note(sound, 0.55 if 'pluck' in sound else 1.2, m, l * b.step * 0.95), bar, s, g)


def chords(b, o, seq, rhythm, g, sound, long, cut):
    for bar in range(b.bars):
        ns = seq[bar % len(seq)]
        for s in rhythm[bar % len(rhythm)]:
            for i, m in enumerate(ns):
                b.hit(o, note(sound, long, m, cut), bar, s, g * (1 if i < 3 else 0.85))


def melody(b, o, line, g, sound, long, bars):
    for bar in bars:
        for s, m in line[bar % len(line)]:
            b.hit(o, note(sound, long, m), bar, s, g)


def street():
    """D minor funk, 104 beats a minute: electric piano on the off-beats, guitar, a tune on the vibraphone, brass answers."""
    b = Band(104, 16)
    o, q = b.track(), b.track()
    full = range(b.bars)
    b.beat(q, D['kick'], 'x.....x..x......' 'x.....x..x....o.', 0.62)
    b.beat(q, D['fat'], '....x.......x...' '....x.......x..o', 0.40)
    b.beat(q, D['clap'], '....x.......x...', 0.26, [i for i in full if i >= 8])
    b.beat(q, D['hat'], 'x.oxx.oxx.oxx.ox', 0.20)
    b.beat(q, D['open'], '..............x.', 0.16, range(1, 16, 2))
    b.beat(q, D['conga'], '...x......x..x..', 0.18, range(4, 16))
    b.beat(q, D['muted'], '.o....o....o...o', 0.20, range(4, 16))
    bl = [[(0, 38, 3), (6, 38, 1), (7, 41, 1), (9, 43, 2), (12, 45, 2), (14, 41, 2)], [(0, 43, 3), (6, 43, 1), (9, 41, 2), (12, 40, 2), (14, 38, 2)],
          [(0, 36, 3), (6, 36, 1), (7, 40, 1), (9, 43, 2), (12, 40, 2), (14, 38, 2)], [(0, 33, 3), (6, 33, 1), (9, 37, 2), (12, 40, 2), (14, 37, 2)]]
    bassline(b, o, bl, 0.62)
    ch = [(60, 64, 65, 69), (59, 64, 65, 69), (59, 64, 67, 71), (61, 64, 67, 71)]
    chords(b, o, ch, [[2, 7, 10], [2, 7, 11, 14]], 0.13, 'note-electric_piano', 0.9, 0.30)
    chords(b, o, [c[1:] for c in ch], [[4, 5, 12, 13]], 0.09, 'note-muted_guitar', 0.4, 0.12)
    tune = [[(0, 74), (3, 77), (6, 76), (8, 74), (11, 72)], [(2, 71), (4, 72), (7, 74), (12, 69)], [(0, 72), (3, 76), (6, 79), (9, 76), (12, 74)], [(2, 73), (5, 76), (8, 79), (10, 76), (14, 73)]]
    up = [[(0, 81), (2, 79), (4, 77), (7, 76), (10, 77)], [(0, 74), (4, 77), (6, 79), (10, 77), (12, 74)], [(0, 79), (2, 76), (6, 79), (8, 83), (12, 79)], [(0, 81), (3, 79), (6, 76), (9, 73), (12, 76)]]
    melody(b, o, tune, 0.26, 'note-vibraphone', 0.9, range(4, 8))
    melody(b, o, up, 0.24, 'note-vibraphone', 0.9, range(8, 12))
    melody(b, o, tune, 0.26, 'note-vibraphone', 0.9, range(12, 16))
    for bar in (9, 11, 13, 15):
        for m in ch[bar % 4][1:]:
            b.hit(o, note('note-reed_piano', 0.8, m + 12, 0.18), bar, 13, 0.10)
            b.hit(o, note('note-reed_piano', 0.8, m + 12, 0.30), bar, 15, 0.12)
    return b, [o, q]


def bright():
    """A flat major, 118 beats a minute: four on the floor, marimba and steel drum."""
    b = Band(118, 16, 0.05)
    o, q = b.track(), b.track()
    b.beat(q, D['kick'], 'x...x...x...x...', 0.55)
    b.beat(q, D['clap'], '....x.......x...', 0.38)
    b.beat(q, D['hat'], '..x...x...x...x.', 0.24)
    b.beat(q, D['shaker'], 'oxooxoxooxooxoxo', 0.22)
    b.beat(q, D['rim'], '...x..x....x....', 0.20, range(4, 16))
    b.beat(q, D['cow'], '....x.......x...', 0.14, range(8, 16))
    b.beat(q, D['snare'], '............o.oo', 0.24, [7, 15])
    roots = [(41, 48), (37, 44), (44, 51), (39, 46)]
    bl = [[(0, a, 2), (3, a, 2), (6, c, 2), (10, a, 2), (12, c, 1), (14, a + 12, 1)] for a, c in roots]
    bassline(b, o, bl, 0.60, 'note-round_bass')
    ch = [(60, 63, 68), (60, 65, 68), (60, 63, 67), (58, 63, 67)]
    chords(b, o, ch, [[0, 3, 6, 10], [0, 3, 6, 10, 14]], 0.15, 'note-warm_keys', 0.7, 0.20)
    a = [[(0, 72), (2, 75), (4, 80), (7, 79), (10, 75)], [(0, 77), (3, 75), (6, 72), (10, 68), (12, 70)], [(0, 72), (2, 75), (4, 79), (7, 80), (10, 82)], [(0, 82), (3, 79), (6, 75), (10, 74), (12, 70)]]
    c = [[(0, 84), (3, 80), (6, 77), (8, 80), (11, 84)], [(0, 85), (3, 84), (6, 80), (10, 77)], [(0, 84), (3, 82), (6, 79), (8, 75), (12, 79)], [(0, 82), (4, 79), (6, 77), (8, 75), (10, 74), (12, 70)]]
    melody(b, o, a, 0.34, 'note-marimba', 0.8, list(range(0, 4)) + list(range(4, 8)))
    melody(b, o, c, 0.30, 'note-marimba', 0.8, range(8, 12))
    melody(b, o, a, 0.30, 'note-marimba', 0.8, range(12, 16))
    melody(b, o, [[(0, 72), (8, 75)], [(0, 73), (8, 77)], [(0, 75), (8, 72)], [(0, 74), (8, 70)]], 0.16, 'note-steel_drum', 0.7, range(4, 16))
    return b, [o, q]


def corner():
    """A minor, 96 beats a minute with a heavy swing: upright bass, guitar and a bouncing ball for a bass drum."""
    b = Band(96, 16, 0.26)
    o, q = b.track(), b.track()
    b.beat(q, D['ball'], 'x......x..x.....' 'x......x..x..o..', 0.52)
    b.beat(q, D['kick'], 'x......x..x.....', 0.34)
    b.beat(q, D['snare'], '....x.......x...' '....x.......x.o.', 0.42)
    b.beat(q, D['hat'], 'x.x.x.xxx.x.x.xo', 0.20)
    b.beat(q, D['cow'], '....x.......x...', 0.14, range(8, 16))
    b.beat(q, D['muted'], '..x...o...x..o..', 0.18, range(4, 16))
    bl = [[(0, 45, 4), (7, 45, 2), (10, 48, 2), (12, 50, 2), (14, 51, 2)], [(0, 52, 4), (7, 50, 2), (10, 48, 2), (12, 47, 4)], [(0, 41, 4), (7, 41, 2), (10, 45, 2), (12, 48, 4)], [(0, 43, 4), (7, 43, 2), (10, 47, 2), (12, 44, 4)]]
    bassline(b, o, bl, 0.62, 'note-upright_bass')
    ch = [(60, 64, 67, 71), (59, 62, 67, 71), (60, 64, 69, 72), (59, 62, 65, 71)]
    chords(b, o, ch, [[4, 10], [4, 7, 12]], 0.13, 'note-electric_piano', 1.0, 0.42)
    riff = [[(0, 69), (2, 72), (3, 74), (6, 76), (10, 74), (12, 72)], [(0, 71), (3, 74), (6, 71), (10, 67)], [(0, 69), (2, 72), (3, 76), (6, 77), (10, 76), (12, 72)], [(0, 74), (3, 71), (6, 74), (8, 77), (12, 80)]]
    high = [[(0, 81), (4, 79), (6, 76), (10, 79)], [(0, 78), (4, 74), (7, 76), (11, 71)], [(0, 81), (3, 84), (6, 81), (10, 77)], [(0, 79), (4, 77), (6, 74), (8, 71), (12, 68)]]
    melody(b, o, riff, 0.30, 'note-nylon_guitar', 0.7, range(0, 8))
    melody(b, o, high, 0.26, 'note-electric_piano', 1.0, range(8, 12))
    melody(b, o, riff, 0.24, 'note-nylon_guitar', 0.7, range(8, 16))
    return b, [o, q]


def after():
    """E flat, 110: what plays over the result."""
    b = Band(110, 8, 0.10)
    o, q = b.track(), b.track()
    b.beat(q, D['kick'], 'x..x..x...x.....', 0.55)
    b.beat(q, D['clap'], '....x.......x...', 0.36)
    b.beat(q, D['hat'], 'x.xxx.xxx.xxx.xx', 0.18)
    b.beat(q, D['conga'], '..x...x....x.x..', 0.18)
    bl = [[(0, 39, 3), (3, 39, 2), (6, 46, 2), (10, 43, 2), (12, 46, 2)], [(0, 44, 3), (3, 44, 2), (6, 51, 2), (10, 48, 2), (14, 46, 2)], [(0, 36, 3), (3, 36, 2), (6, 43, 2), (10, 39, 2), (12, 43, 2)], [(0, 46, 3), (3, 46, 2), (6, 41, 2), (10, 44, 2), (12, 46, 2)]]
    bassline(b, o, bl, 0.6)
    chords(b, o, [(58, 62, 67), (60, 63, 67), (58, 63, 67), (56, 62, 65)], [[2, 6, 10, 13]], 0.15, 'note-warm_keys', 0.7, 0.2)
    melody(b, o, [[(0, 79), (4, 82), (6, 79), (10, 75)], [(0, 80), (4, 84), (6, 80), (10, 79)], [(0, 75), (4, 79), (6, 82), (10, 87)], [(0, 86), (4, 82), (8, 77), (12, 74)]], 0.26, 'note-vibraphone', 0.8, range(8))
    return b, [o, q]


def sunday():
    """F, 100: the other tune for the result, with guitar and a walking bass."""
    b = Band(100, 8, 0.20)
    o, q = b.track(), b.track()
    b.beat(q, D['kick'], 'x.....x.x.......' 'x.....x.x....x..', 0.52)
    b.beat(q, D['snare'], '....x.......x..o', 0.36)
    b.beat(q, D['hat'], 'x.xox.xox.xox.xo', 0.18)
    b.beat(q, D['cow'], '....x.......x...', 0.12, range(4, 8))
    bassline(b, o, [[(0, 41, 4), (4, 45, 4), (8, 48, 4), (12, 45, 4)], [(0, 38, 4), (4, 41, 4), (8, 45, 4), (12, 43, 4)], [(0, 43, 4), (4, 46, 4), (8, 50, 4), (12, 46, 4)], [(0, 36, 4), (4, 40, 4), (8, 43, 4), (12, 40, 4)]], 0.55, 'note-upright_bass')
    chords(b, o, [(57, 60, 64), (57, 60, 65), (58, 62, 65), (58, 64, 67)], [[2, 6, 11, 14]], 0.15, 'note-nylon_guitar', 0.7, 0.24)
    melody(b, o, [[(0, 81), (3, 84), (6, 81), (8, 79), (12, 77)], [(2, 77), (4, 81), (8, 77), (11, 74)], [(0, 74), (3, 77), (6, 82), (10, 81), (12, 77)], [(0, 79), (4, 76), (6, 79), (8, 84), (12, 82)]], 0.25, 'note-marimba', 0.8, range(8))
    return b, [o, q]


def game(which):
    """During play only a beat, in three layers that come in as the match gets close: drums, percussion, bass."""
    b = Band((100, 112, 92)[which], 8, (0.16, 0.08, 0.20)[which])
    p = [b.track() for _ in range(3)]
    if which == 0:
        b.beat(p[0], D['kick'], 'x.....x...x.....' 'x.....x...x..x..', 0.5)
        b.beat(p[0], D['snare'], '....x.......x...', 0.34)
        b.beat(p[1], D['hat'], 'x.oxx.oxx.oxx.ox', 0.24)
        b.beat(p[1], D['conga'], '...x......x..x..', 0.26)
        b.beat(p[1], D['muted'], '.o....o....o...o', 0.24)
        bassline(b, p[2], [[(0, 38, 3), (6, 38, 1), (9, 41, 2), (12, 43, 2)], [(0, 38, 3), (6, 38, 1), (9, 36, 2), (14, 37, 1)]], 0.5)
    elif which == 2:
        b.beat(p[0], D['kick'], 'x..x......x.....' 'x..x....x.x.....', 0.5)
        b.beat(p[0], D['clap'], '....x.......x...', 0.34)
        b.beat(p[1], D['shaker'], 'x.xxx.xxx.xxx.xx', 0.24)
        b.beat(p[1], D['rim'], '..x....x..x....x', 0.24)
        b.beat(p[1], D['muted'], 'o......o.o......', 0.24)
        bassline(b, p[2], [[(0, 40, 3), (3, 47, 1), (7, 50, 2), (10, 47, 3)], [(0, 43, 3), (3, 50, 1), (7, 47, 2), (10, 45, 2), (14, 42, 1)]], 0.5)
    else:
        b.beat(p[0], D['soft'], 'x...x...x...x...' 'x...x...x..xx...', 0.5)
        b.beat(p[0], D['rim'], '....x..x....x...', 0.36)
        b.beat(p[1], D['shaker'], 'xoxoxoxoxoxoxoxo', 0.26)
        b.beat(p[1], D['clap'], '....x.......x...', 0.30)
        b.beat(p[1], D['conga'], 'x.....x..x....x.', 0.22)
        bassline(b, p[2], [[(0, 45, 2), (3, 45, 1), (6, 48, 2), (10, 45, 2), (14, 43, 2)], [(0, 41, 2), (3, 41, 1), (6, 45, 2), (10, 43, 2), (14, 44, 2)]], 0.5, 'note-round_bass')
    return b, p


def small_speaker(x, much=0.20):
    """A phone gives little below 200 Hz: low notes get overtones there."""
    low = filt(x, 42)
    k = np.abs(low).max()
    return low * 0.8 + filt(np.tanh(low / k * 3), 180, 2400) * k * much

# ---- Packing -----------------------------------------------------------------------------------------------------

INDEX = [-1, -1, -1, -1, 2, 4, 6, 8] * 2
STEP = [7, 8, 9, 10, 11, 12, 13, 14, 16, 17, 19, 21, 23, 25, 28, 31, 34, 37, 41, 45, 50, 55, 60, 66, 73, 80, 88, 97, 107, 118, 130, 143, 157, 173, 190, 209, 230, 253,
        279, 307, 337, 371, 408, 449, 494, 544, 598, 658, 724, 796, 876, 963, 1060, 1166, 1282, 1411, 1552, 1707, 1878, 2066, 2272, 2499, 2749, 3024, 3327, 3660,
        4026, 4428, 4871, 5358, 5894, 6484, 7132, 7845, 8630, 9493, 10442, 11487, 12635, 13899, 15289, 16818, 18500, 20350, 22385, 24623, 27086, 29794, 32767]


def squeeze(x):
    """Four bits a sample (IMA ADPCM)."""
    v = np.clip(np.round(x * 32767), -32767, 32767).astype(int).tolist()
    if len(v) % 2:
        v.append(0)
    out, p, ix = bytearray(len(v) // 2), 0, 0
    for i, s in enumerate(v):
        st = STEP[ix]
        d = s - p
        c = 8 if d < 0 else 0
        d = abs(d)
        q = st >> 3
        if d >= st:
            c |= 4
            d -= st
            q += st
        if d >= st >> 1:
            c |= 2
            d -= st >> 1
            q += st >> 1
        if d >= st >> 2:
            c |= 1
            q += st >> 2
        p = max(-32768, min(32767, p - q if c & 8 else p + q))
        ix = max(0, min(88, ix + INDEX[c]))
        out[i >> 1] |= c << (4 * (i & 1))
    return len(v), bytes(out)


def main():
    s = {}
    D.update(drums())

    def cut(name, src, long, lo=60, hi=11000, a=0.002, b=0.12, p=0.8, rate=1, start=0, where=None):
        s[name] = norm(fade(filt(pitch(load(src, start, long, where), rate), lo, hi), a, b), p)

    # The ball on a hard court, the board, the ring and the net.
    for i, at in enumerate((1.09, 1.59, 2.09)):
        x = load('ballaufprall', at, 0.42, COURT)
        x = x[max(0, int(np.argmax(np.abs(x) > np.abs(x).max() * 0.12)) - 30):]
        s['bounce%d' % i] = norm(fade(filt(x[:int(0.30 * R)], 55, 9000), 0.001, 0.14), 0.85)
    ring = norm(fade(filt(pitch(load('gate-metal', 0, 0.8), 0.8), 180, 6000), 0.001, 0.35))
    pan = norm(fade(filt(pitch(load('saucepan-hit', 0, 0.7), 0.42), 140, 4200), 0.001, 0.4))
    ball = s['bounce1']
    s['rim'] = norm(mix((pan, 0, 0.55), (ring, 0, 0.30), (filt(ball, 120, 5000), 0, 0.55)), 0.8)
    s['board'] = norm(mix((norm(fade(filt(pitch(load('knock-hollow', 0, 0.35), 0.7), 80, 3500), 0.001, 0.2)), 0, 0.7), (filt(ball, 100, 3000), 0, 0.6)), 0.8)
    net = norm(fade(filt(load('swipe-cloth', 0, 0.45), 500, 11000), 0.015, 0.22))
    cord = norm(fade(filt(load('whip-swish', 0, 0.35), 900, 11000), 0.01, 0.2))
    s['net'] = norm(mix((net, 0, 0.7), (cord, 0.03, 0.35)), 0.7)
    s['swish'] = norm(mix((net, 0, 0.7), (cord, 0.02, 0.6), (norm(fade(filt(load('cloth-flag', 0, 0.3), 700, 11000), 0.01, 0.15)), 0.05, 0.4)), 0.8)
    cut('catch', 'hit-slap', 0.16, 90, 4500, b=0.09, p=0.6, rate=0.8)
    cut('slap', 'hit-slap', 0.30, 90, 9000, b=0.15, p=0.85)
    cut('throw', 'swipe-hand', 0.25, 200, 8000, 0.01, 0.12, 0.5)
    cut('step', 'step-concrete', 0.16, 90, 7000, b=0.08, p=0.6)
    sq = load('tyres-screech', 0.2, 0.16)
    s['squeak'] = norm(fade(filt(pitch(sq, 1.7), 900, 8000), 0.006, 0.06), 0.5)
    # Paper.
    cut('peel', 'paper-tear', 0.45, 200, 11000, 0.003, 0.18, 0.6)
    cut('lay', 'flick-paper', 0.25, 200, 11000, 0.002, 0.1, 0.6)
    cut('tick', 'paper-card', 0.18, 250, 11000, 0.002, 0.08, 0.6)
    cut('page', 'slide-paper', 0.45, 200, 10000, 0.01, 0.2, 0.5)
    cut('no', 'knock-soft', 0.25, 90, 4000, b=0.12, p=0.6)
    # People.
    cut('whistle', 'whistle-referee', 0.7, 600, 9000, 0.004, 0.2, 0.5)
    cut('cheer', 'publikum_jubel', 2.4, 150, 9000, 0.12, 1.3, 0.8, start=5.0, where=COURT)
    cut('clap', 'applause-audience', 1.4, 250, 9000, 0.05, 0.8, 0.7)
    vib = Voice('note-vibraphone', 1.2)
    ep = Voice('note-electric_piano', 1.4)
    row = lambda v, notes, gap, g=0.4: norm(mix(*[(v.at(hz(m)), i * gap, g) for i, m in enumerate(notes)]), 0.75)
    s['good'] = row(vib, (77, 81, 84), 0.07)
    s['win'] = norm(mix((row(vib, (74, 77, 81, 86, 89), 0.09), 0, 0.7), (row(ep, (62, 65, 69, 72, 76), 0.0), 0.45, 0.6), (D['kick'], 0.45, 0.6), (D['clap'], 0.45, 0.5)), 0.85)
    s['lose'] = row(ep, (69, 67, 64, 62), 0.16)
    s['prize'] = row(vib, (81, 84, 89, 93), 0.09)
    s['star'] = row(vib, (86, 93), 0.06)
    songs = {'menu0': street(), 'menu1': bright(), 'menu2': corner(), 'after0': after(), 'after1': sunday(), 'play0': game(0), 'play1': game(1), 'play2': game(2)}
    for n, (b, parts) in songs.items():
        if not n.startswith('play'):
            parts = [sum(parts)]
        parts = [small_speaker(p) for p in parts]
        top = np.abs(sum(parts)).max()
        # Rounds off single peaks, so that the whole can be louder.
        for i, p in enumerate(parts):
            y = p / top * 1.6
            s['%%%s_%d' % (n, i)] = np.tanh(y) * 0.72
    head, body, at = [], [], 0
    for n, x in s.items():
        k, b = squeeze(x)
        head.append('%s %d %d' % (n, k, at))
        body.append(b)
        at += len(b)
        if len(sys.argv) > 4:
            with wave.open('%s/%s.wav' % (sys.argv[4], n.strip('%')), 'wb') as w:
                w.setparams((1, 2, R, 0, 'NONE', ''))
                w.writeframes((np.clip(x, -1, 1) * 32767).astype('<i2').tobytes())
        f = np.abs(np.fft.rfft(x)) ** 2
        print('%-10s %.2f s  peak %.2f  loud %.3f  centre %5.0f Hz' % (n, len(x) / R, np.abs(x).max(), np.sqrt((x ** 2).mean()), (f * np.arange(len(f))).sum() / f.sum() * R / 2 / len(f)))
    t = '\n'.join(head).encode()
    with open(OUT + '/sounds.bin', 'wb') as f:
        f.write(len(t).to_bytes(4, 'little') + t + b''.join(body))


main()
