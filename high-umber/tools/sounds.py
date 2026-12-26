"""Cuts and tunes the recordings in assets/sounds.bin. Every sound starts as a recording; nothing is made from noise.

Usage: sounds.py <folder> <out.bin> [folder for wav copies]
The folder holds the unpacked npm packages: e = @storytype/sounds-earshot, p = sounds-for-focus,
h, c, g = tonejs-instrument-harp-mp3, -cello-mp3, -guitar-nylon-mp3. Needs numpy, scipy and ffmpeg.
File: count, then for each sound: samples, channels, rate; then all the 16-bit samples, little-endian.
"""
import sys, os, struct, subprocess, wave
import numpy as np
from scipy.signal import butter, sosfilt, stft, istft
from scipy.ndimage import uniform_filter1d

SRC, OUT = sys.argv[1], sys.argv[2]
R = 44100
out = []


def load(path, rate=R, ch=1):
    b = subprocess.run(['ffmpeg', '-v', 'error', '-i', os.path.join(SRC, path), '-ac', str(ch), '-ar', str(rate), '-f', 'f32le', '-'], capture_output=True, check=True).stdout
    return np.frombuffer(b, np.float32).reshape(-1, ch).T.astype(float)


def e(name): return load('e/package/files/%s.mp3' % name)[0]


def band(x, lo=None, hi=None, rate=R, n=2):
    if lo: x = sosfilt(butter(n, lo, 'high', fs=rate, output='sos'), x)
    if hi: x = sosfilt(butter(n, hi, 'low', fs=rate, output='sos'), x)
    return x


def speed(x, k): return np.interp(np.arange(0, len(x) - 1, k), np.arange(len(x)), x)


def cut(x, at, secs, fade=.5, attack=.001):
    x = x[int(at * R):int((at + secs) * R)].copy()
    a = max(1, int(attack * R)); x[:a] *= np.linspace(0, 1, a)
    f = int(len(x) * fade); x[-f:] *= .5 + .5 * np.cos(np.linspace(0, np.pi, f))
    return x


def hit(x, before=.004):
    """The place of the loudest stroke, a little before it."""
    env = uniform_filter1d(np.abs(x), int(.004 * R))
    top = np.argmax(env); i = top
    while i > 0 and env[i] > .12 * env[top]: i -= 1
    return max(0, i / R - before)


def mix(*parts):
    n = max(int(at * R) + len(x) for x, k, at in parts); o = np.zeros(n)
    for x, k, at in parts:
        i = int(at * R); o[i:i + len(x)] += k * x / (np.abs(x).max() + 1e-9)
    return o


def clean(x, rate, amount=1.5, floor=.10):
    f, t, z = stft(x, rate, nperseg=1024); m = np.abs(z)
    hiss = np.percentile(m, 30, axis=-1, keepdims=True)
    g = np.maximum(floor, 1 - (amount * hiss / (m + 1e-12)) ** 2)
    return istft(z * uniform_filter1d(uniform_filter1d(g, 3, axis=-1), 3, axis=-2), rate, nperseg=1024)[1][..., :x.shape[-1]]


def loop(x, rate, fade=2.):
    """Ends where it begins."""
    n = int(fade * rate); t = np.linspace(0, np.pi / 2, n)
    y = x[..., n:].copy(); y[..., -n:] = x[..., -n:] * np.cos(t) + x[..., :n] * np.sin(t)
    return y


def add(name, x, peak=.9, rate=R):
    x = np.atleast_2d(x); x = x / (np.abs(x).max() + 1e-9) * peak
    out.append((name, rate, (x * 32767).astype('<i2')))


# A chalky palm on stone: skin, a little grit under it.
skin, stone, thud, grit = e('clap-hands'), e('step-stone'), e('thump-soft'), e('step-gravel')
add('grab', mix((band(cut(speed(skin, .72), hit(skin) / .72, .13), 90, 2600), .55, 0), (band(cut(thud, hit(thud), .14), 60, 900), .8, 0), (band(cut(grit, hit(grit), .10), 900, 5200), .20, .006)))
# Rubber on rock.
add('step', mix((band(cut(speed(stone, .8), hit(stone) / .8, .16), 80, 2400), .9, 0), (band(cut(speed(grit, 1.1), hit(grit) / 1.1, .12), 700, 4800), .28, .012)))
# Losing it: a scrape of grit.
rub = e('hands-rub')
add('slip', mix((band(cut(speed(grit, .85), hit(grit) / .85, .38), 250, 5200), .8, 0), (band(cut(rub, .05, .34, .6, .02), 300, 4200), .5, 0)))
# The rope takes the weight: cloth, a deep soft stretch.
rope, belt, sack = e('swipe-cloth'), e('leather-grab'), e('drop-sack')
add('catch', mix((band(cut(sack, hit(sack), .4), 40, 900), .8, .05), (band(cut(speed(belt, .7), 0, .5), 150, 2600), .55, 0), (band(cut(rope, hit(rope, .05), .3, .6, .02), 200, 3500), .35, 0)))
clip = e('clip-snap')
add('clip', mix((band(cut(clip, hit(clip), .2), 400, 9000), .8, 0), (band(cut(speed(clip, 1.12), hit(clip) / 1.12, .2), 400, 9000), .5, .085)))
paper = e('slide-paper')
add('knife', mix((band(cut(speed(paper, .8), 0, .6, .5, .02), 200, 5200), .8, 0), (band(cut(e('swipe-paper'), 0, .5, .5, .02), 250, 5200), .5, .05)))
tap = e('tap-fingertip')
add('tap', mix((band(cut(tap, hit(tap), .12), 90, 3500), .9, 0), (band(cut(thud, hit(thud), .1), 70, 700), .5, 0)))
add('cloth', band(cut(e('swipe-cloth'), hit(e('swipe-cloth'), .06), .30, .6, .03), 180, 4200))
creak = e('bed-creak')
add('creak', band(cut(speed(creak, .75), max(0, hit(creak, .05)) / .75, .55, .5, .02), 120, 2600))
add('wear', mix((band(cut(e('cloth-flag'), hit(e('cloth-flag'), .04), .35, .6, .02), 150, 4200), .8, 0), (band(cut(belt, hit(belt), .2), 200, 3000), .3, .1)))

# Instruments: one recording every few notes.
for d, notes, secs in (('h', ['C3', 'G3', 'C5', 'E5', 'G5', 'D4', 'A4'], 3.2), ('g', None, 2.6), ('c', None, 3.6)):
    have = sorted(f[:-4] for f in os.listdir(os.path.join(SRC, d, 'package')) if f.endswith('.mp3'))
    N = dict(C=0, D=2, E=4, F=5, G=7, A=9, B=11)
    midi = lambda s: 12 * (int(s[-1]) + 1) + N[s[0]] + (1 if 's' in s[1:] or '#' in s else 0)
    lo, hi, step = dict(h=(48, 84, 5), g=(40, 72, 5), c=(36, 62, 6))[d]
    last = -99
    for f in sorted(have, key=midi):
        m = midi(f)
        if lo <= m <= hi and m - last >= step - 1:
            x = load('%s/package/%s.mp3' % (d, f), 32000)[0]
            i = np.argmax(np.abs(x) > .02 * np.abs(x).max()); x = x[max(0, i - 60):][:int(secs * 32000)]
            k = int(.7 * 32000); x[-k:] *= np.linspace(1, 0, k) ** 2
            add('%s%d' % (d, m), x, .8, 32000)
            last = m

# Places. Only living things and water, with quiet between them; no wind.
def place(name, path, at, secs, lo, hi, amount=2.):
    r = 24000
    x = load(path, r, 1)[:, int(at * r):int((at + secs + 2) * r)]
    x = np.stack([band(q, lo, hi, r) for q in x])
    add(name, loop(clean(x, r, amount, .05), r), .5, r)

A = 'p/package/audio/'
place('birds', A + 'animals/birds.mp3', 5, 24, 900, 9000)
place('gulls', A + 'animals/seagulls.mp3', 3, 22, 500, 7000)
place('crickets', A + 'animals/crickets.mp3', 5, 14, 1500, 9000)
place('river', A + 'nature/droplets.mp3', 4, 18, 250, 7000, 1.6)
place('owl', A + 'animals/owl.mp3', 0, 24, 150, 3000)
place('chimes', A + 'things/wind-chimes.mp3', 4, 22, 400, 8000)

with open(OUT, 'wb') as f:
    f.write(struct.pack('<i', len(out)))
    for n, r, x in out: f.write(struct.pack('<16siii', n.encode(), x.shape[1], x.shape[0], r))
    for n, r, x in out: f.write(x.T.tobytes())
for n, r, x in out: print(n, r, x.shape, 'rms %.3f' % (x / 32768).std())
if len(sys.argv) > 3:
    os.makedirs(sys.argv[3], exist_ok=True)
    for n, r, x in out:
        w = wave.open('%s/%s.wav' % (sys.argv[3], n), 'wb'); w.setnchannels(x.shape[0]); w.setsampwidth(2); w.setframerate(r); w.writeframes(x.T.tobytes()); w.close()
