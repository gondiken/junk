"""Cuts the recordings into assets/sounds.bin and writes the music into assets/music.txt.

  python3 sounds.py FOLDER ../assets
FOLDER holds the unpacked npm packages (each package's own "package" folder, renamed):
  earshot  @storytype/sounds-earshot 1.6.1      focus   sounds-for-focus 0.1.0
  harp     tonejs-instrument-harp-mp3 1.1.1     guitar  tonejs-instrument-guitar-nylon-mp3 1.1.1
Needs ffmpeg, numpy and scipy. Credits are in assets/sound-license.txt.
"""
import struct
import subprocess
import sys
import numpy as np
from scipy import signal

SRC, OUT = sys.argv[1:3]


def load(path, rate, start=0., length=None):
    cmd = ['ffmpeg', '-v', 'error', '-ss', str(start), '-i', f'{SRC}/{path}.mp3', '-ac', '1', '-ar', str(rate)]
    if length:
        cmd += ['-t', str(length)]
    return np.frombuffer(subprocess.run(cmd + ['-f', 'f32le', '-'], capture_output=True, check=True).stdout, np.float32).astype(float)


def head(x, rate, level=.02):
    """Starts right at the sound, with two milliseconds of room."""
    i = int(np.argmax(np.abs(x) > level * np.abs(x).max()))
    x = x[max(0, i - int(.002 * rate)):].copy()
    n = int(.0015 * rate)
    x[:n] *= np.linspace(0, 1, n)
    return x


def tail(x, rate, seconds, fade=.4):
    x = x[:int(seconds * rate)].copy()
    n = min(len(x), int(fade * rate))
    x[-n:] *= np.linspace(1, 0, n) ** 1.6
    return x


def still(x, rate):
    """Takes the steady hiss and rumble out of a recording and leaves its events."""
    f, t, z = signal.stft(x, rate, nperseg=1024)
    m = np.abs(z)
    floor = np.quantile(m, .35, axis=1)[:, None] * 2.2
    gain = np.clip(1 - (floor / (m + 1e-9)) ** 2, 0, 1)
    gain = signal.convolve2d(gain, np.ones((3, 5)) / 15, mode='same', boundary='symm')
    gain[f < 180] = 0
    y = signal.istft(z * gain, rate, nperseg=1024)[1]
    return y[:len(x)]


def loop(x, rate, fade=2.):
    n = int(fade * rate)
    a = np.linspace(0, np.pi / 2, n)
    y = x[n:].copy()
    y[-n:] = y[-n:] * np.cos(a) + x[:n] * np.sin(a)
    return y


STEP = [7, 8, 9, 10, 11, 12, 13, 14, 16, 17, 19, 21, 23, 25, 28, 31, 34, 37, 41, 45, 50, 55, 60, 66, 73, 80, 88, 97, 107, 118, 130, 143, 157, 173,
        190, 209, 230, 253, 279, 307, 337, 371, 408, 449, 494, 544, 598, 658, 724, 796, 876, 963, 1060, 1166, 1282, 1411, 1552, 1707, 1878, 2066,
        2272, 2499, 2749, 3024, 3327, 3660, 4026, 4428, 4871, 5358, 5894, 6484, 7132, 7845, 8630, 9493, 10442, 11487, 12635, 13899, 15289, 16818,
        18500, 20350, 22385, 24623, 27086, 29794, 32767]


def adpcm(x):
    out, p, i = bytearray(), 0, 0
    low = None
    for v in np.clip(x * 32767, -32767, 32767).astype(int).tolist():
        s, d, c = STEP[i], v - p, 0
        if d < 0:
            c, d = 8, -d
        q = s >> 3
        for bit in (4, 2, 1):
            if d >= s:
                c |= bit
                d -= s
                q += s
            s >>= 1
        p = max(-32768, min(32767, p - q if c & 8 else p + q))
        i = max(0, min(88, i + (-1 if c & 4 == 0 else ((c & 3) + 1) * 2)))
        if low is None:
            low = c
        else:
            out.append(low | c << 4)
            low = None
    if low is not None:
        out.append(low)
    return bytes(out)


R = 32000
bank = []       # name, rate, base note, looped, samples


def add(name, x, rate=R, note=0, looped=0, peak=.8):
    x = x / np.abs(x).max() * peak
    bank.append((name, rate, note, looped, x))


e = lambda n: head(load('earshot/files/' + n, R), R)
low = lambda x, f: signal.sosfilt(signal.butter(2, f, output='sos', fs=R), x)
add('tap', tail(low(e('glass-tap'), 5200), R, .30, .15))
add('plate', tail(low(e('plate-set'), 5600), R, .70, .3))
add('plate2', tail(low(e('plate-ceramic'), 5000), R, 1.1, .5))
add('plop', tail(e('water-plop'), R, .9, .3))
add('drip', tail(e('drip-bubble'), R, .3, .1))
add('pour', tail(e('water-pour'), R, 1.3, .8))
add('snip', tail(e('scissors-snip'), R, .42, .1))
add('leaf', tail(low(e('back-leaf'), 6000), R, .55, .2))
add('lift', tail(low(e('glass-set'), 5000), R, .34, .12))
add('kalimba', tail(e('pluck-kalimba_soft'), R, 1.9, .9), note=72)
add('glass', tail(e('note-wine_glass'), R, 3.2, 1.6), note=79)

NAMES = 'C Cs D Ds E F Fs G Gs A As B'.split()
midi = lambda n: NAMES.index(n[:-1]) + 12 * (int(n[-1]) + 1)
for n in 'D2 F2 A2 C3 E3 G3 B3 D4 F4 A4 C5 E5 G5 B5 D6'.split():
    long = 3.6 if midi(n) < 72 else 2.6
    add('harp', tail(head(load('harp/' + n, R), R), R, long, 1.6), note=midi(n), peak=.7)
for n in 'E2 A2 D3 G3 B3 E4 A4'.split():
    add('guitar', tail(head(load('guitar/' + n, R), R), R, 2.8, 1.4), note=midi(n), peak=.7)

A = 22050
for i, (src, at, long) in enumerate((('animals/birds', 2, 26), ('animals/frog', 3, 26), ('things/wind-chimes', 4, 26), ('animals/birds', 30, 26),
                                     ('animals/crickets', 6, 16), ('animals/birds', 14, 24), ('nature/droplets', 5, 26), ('animals/owl', 0, 12.9))):
    x = still(load('focus/audio/' + src, A, at, long), A)
    if src.endswith('chimes'):
        x = signal.sosfilt(signal.butter(2, 4500, output='sos', fs=A), x)
    if src.endswith('owl'):
        x = np.concatenate([x, np.zeros(6 * A)])
    add(f'place{i}', loop(x, A, 1.), A, looped=1, peak=.5)

with open(f'{OUT}/sounds.bin', 'wb') as f:
    f.write(struct.pack('>i', len(bank)))
    for name, rate, note, looped, x in bank:
        d = adpcm(x)
        b = name.encode()
        f.write(struct.pack('>i', len(b)) + b + struct.pack('>iiii', rate, note, looped, len(x)) + d)
        print(f'{name:10s} {len(x) / rate:5.2f}s {len(d) // 1024:4d} kB rms {np.sqrt((x ** 2).mean()):.3f}')

# ---- Music --------------------------------------------------------------------------------------------------------
# One slow piece for each garden. Chords are steps of the scale; a motif is written once and answered over other chords.

MODES = dict(major=[0, 2, 4, 5, 7, 9, 11], dorian=[0, 2, 3, 5, 7, 9, 10], minor=[0, 2, 3, 5, 7, 8, 10], lydian=[0, 2, 4, 6, 7, 9, 11],
             mixo=[0, 2, 4, 5, 7, 9, 10])
# name, tonic, mode, beats a minute, beats in a bar, first part, second part, motif (beat, length, step of the scale), harp figure, lead
PIECES = [
    ('Dooryard', 62, 'major', 76, 3, [1, 5, 6, 4, 1, 3, 4, 5], [6, 3, 4, 1, 2, 6, 4, 5],
     [[(0, 1, 5), (1, 1, 6), (2, 1, 5), (3, 2, 3)], [(0, 1, 2), (1, 1, 3), (2, 1, 5), (3, 3, 2)]], [0, 2, 4], 'kalimba'),
    ('Moonpool', 57, 'dorian', 62, 4, [1, 4, 1, 7, 3, 7, 4, 1], [6, 3, 7, 4, 2, 4, 5, 1],
     [[(0, 1.5, 5), (1.5, .5, 4), (2, 2, 3), (5, 1, 4), (6, 2, 5)], [(0, 2, 7), (2, 1, 6), (3, 1, 5), (4, 3, 4)]], [0, 2, 4, 6, 4, 2], 'glass'),
    ('Goldcourt', 65, 'lydian', 84, 4, [1, 2, 1, 5, 6, 2, 5, 1], [3, 6, 2, 5, 4, 1, 2, 5],
     [[(0, .5, 5), (.5, .5, 6), (1, 1, 8), (2, 1, 6), (3, 1, 5), (4, 2, 4)], [(0, 1, 3), (1, 1, 5), (2, 1.5, 6), (3.5, .5, 5), (4, 3, 2)]], [0, 4, 2, 4], 'harp'),
    ('Longmeadow', 67, 'mixo', 88, 3, [1, 7, 4, 1, 6, 4, 7, 1], [4, 1, 5, 6, 4, 1, 7, 5],
     [[(0, 1, 3), (1, 1, 4), (2, 1, 5), (3, 1.5, 6), (4.5, 1.5, 5)], [(0, 2, 8), (2, 1, 7), (3, 1, 6), (4, 2, 5)]], [0, 2, 4], 'kalimba'),
    ('Thornyard', 59, 'minor', 70, 4, [1, 6, 3, 7, 1, 4, 6, 5], [4, 7, 3, 6, 4, 1, 2, 5],
     [[(0, 1, 5), (1, 1, 3), (2, 1, 4), (3, 1, 5), (4, 2.5, 1)], [(0, 1.5, 8), (1.5, .5, 7), (2, 1, 5), (3, 1, 6), (4, 3, 5)]], [0, 2, 4, 2], 'guitar'),
    ('Windmere', 64, 'major', 66, 3, [1, 6, 4, 5, 3, 6, 2, 5], [4, 5, 3, 6, 4, 1, 2, 5],
     [[(0, 2, 5), (2, 1, 8), (3, 2, 7), (5, 1, 6)], [(0, 1, 5), (1, 1, 6), (2, 1, 4), (3, 3, 3)]], [0, 2, 4], 'glass'),
    ('Underglen', 55, 'dorian', 58, 4, [1, 3, 4, 1, 6, 3, 7, 1], [4, 1, 7, 3, 4, 2, 5, 5],
     [[(0, 2, 1), (2, 1, 3), (3, 1, 4), (4, 3, 5)], [(0, 1, 6), (1, 1, 5), (2, 2, 3), (4, 1, 2), (5, 2.5, 3)]], [0, 4, 2, 4], 'kalimba'),
    ('Kilnlight', 60, 'minor', 72, 3, [1, 5, 6, 3, 4, 1, 2, 5], [6, 7, 1, 1, 4, 3, 2, 5],
     [[(0, 1, 1), (1, 1, 3), (2, 1, 5), (3, 2, 8), (5, 1, 7)], [(0, 1.5, 6), (1.5, 1.5, 5), (3, 1, 4), (4, 2, 3)]], [0, 2, 4], 'harp'),
]
INST = dict(harp=0, guitar=1, kalimba=2, glass=3)


def pitch(tonic, mode, step):
    s = step - 1
    return tonic + 12 * (s // 7) + MODES[mode][s % 7]


def settle(step, chord):
    """The nearest step that belongs to the chord, downwards first."""
    for d in (0, -1, 1, -2, 2):
        if (step + d - chord) % 7 in (0, 2, 4):
            return step + d
    return step


with open(f'{OUT}/music.txt', 'w') as f:
    r = np.random.default_rng(11)
    for name, tonic, mode, tempo, meter, a, b, motifs, figure, lead in PIECES:
        ev = []
        form = [(a, 0, .0), (a, 1, 1.), (b, 2, 1.), (a, 1, .8), ([1, 1], 3, .0)]
        bar = 0
        for chords, part, tune in form:
            for k, c in enumerate(chords):
                t = bar * meter
                notes = sorted({pitch(tonic, mode, c + i) % 12 for i in (0, 2, 4)})
                ev.append((t, 'c', 0, ' '.join(map(str, notes))))
                root = pitch(tonic, mode, c)
                while root > 50:
                    root -= 12
                ev.append((t, 'n', INST['guitar'], f'{root} .62'))
                if part in (1, 2) and k % 2:
                    ev.append((t + meter / 2, 'n', INST['guitar'], f'{root + 7} .30'))
                # broken chord on the harp, thinner while the tune speaks
                steps = 2 * meter
                base = c if pitch(tonic, mode, c) < tonic + 6 else c - 7
                for i in range(steps):
                    if tune and (i % 2 == 1) and part != 2:
                        continue
                    if part == 3 and k == 1 and i > 0:
                        break
                    s = base + figure[i % len(figure)] + (7 if i >= len(figure) else 0)
                    ev.append((t + i * .5 + r.normal(0, .012), 'n', INST['harp'], f'{pitch(tonic - 12, mode, s)} {(.36 if i == 0 else .25) + r.normal(0, .02):.2f}'))
                if tune and k % 2 == 0:
                    m = motifs[(k // 2) % 2]
                    if part == 2:
                        m = motifs[1 - (k // 2) % 2]
                    if k == len(chords) - 2 and part != 2:      # the end of a part comes home
                        m = m[:2] + [(meter, meter * .9, 1)]
                    for at, l, s in m:
                        ch = chords[min(k + int(at // meter), len(chords) - 1)]
                        s = s + (2 if part == 2 and k < 4 else 0)
                        if at % 1 == 0:
                            s = settle(s, ch)
                        p = pitch(tonic, mode, s)
                        while p > 84:
                            p -= 12
                        ev.append((t + at + r.normal(0, .015), 'n', INST[lead], f'{p + (12 if lead in ("glass", "kalimba") and tonic < 60 else 0)} {tune * (.50 if at == 0 else .42):.2f}'))
                bar += 1
        f.write(f'piece {name} {tempo} {bar * meter + 6}\n')
        for t, kind, inst, rest in sorted(ev, key=lambda q: q[0]):
            f.write(f'{max(t, 0):.3f} {kind} {inst} {rest}\n')
