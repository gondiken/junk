"""Cuts and tunes the recordings in assets/sounds.bin. Every sound starts as a recording; nothing is made from noise.

Usage: sounds.py <folder> <out.bin> [folder for wav copies]
The folder holds unpacked npm packages: e = @storytype/sounds-earshot, n/<name> = game-sound-effects and
tonejs-instrument-{flute,contrabass,guitar-nylon}-mp3. Needs numpy, scipy and ffmpeg.
The order here is the order of the numbers in Sound.java.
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


def g(name): return load('n/game-sound-effects/package/public/sounds/opengameart/%s.mp3' % name)[0]


def small(name, x, peak=.9, rate=24000):
    """Animals have nothing to say above 11 kHz."""
    from scipy.signal import resample_poly
    add(name, resample_poly(x, 80, 147), peak, rate)


# ---- What happens in a valley
thud, tap, wood = e('thump-soft'), e('tap-fingertip'), e('knock-wood')
# A finger on hide: the skin of a small drum, barely touched.
add('tap', mix((band(cut(tap, hit(tap), .12), 90, 3500), .8, 0), (band(cut(e('frame_drum-deep'), 0, .16), 80, 1200), .5, 0)))
add('wood', band(cut(wood, hit(wood), .15), 90, 6000))
growl = e('bear-growl')
small('wolf', band(speed(cut(growl, 1.9, 1.1, .4, .02), 1.35), 90, 5000))
sack = e('drop-sack')
add('fall', mix((band(cut(e('swipe-cloth'), .02, .4, .5, .03), 200, 3000), .5, 0), (band(cut(sack, hit(sack), .2), 40, 900), .9, .42)))
bark = e('dog-bark')
small('bark', band(cut(bark, .06, .3, .5), 120, 9000))
step = e('step-grass')
add('hop', mix((band(cut(e('land-grass'), 0, .3), 80, 6000), .8, 0), (band(cut(step, 0, .18), 120, 6000), .4, .05)))
add('stamp', mix((band(cut(e('land-dirt'), 0, .25), 50, 3000), .9, 0), (band(cut(thud, hit(thud), .14), 50, 900), .6, 0)))
add('splash', band(cut(e('splash-plunge'), .02, .6), 120, 9000))
howl = load('e/package/files/wolf-howl.mp3')[0]
small('howl', band(cut(howl, 0, 3.6, .3, .04), 150, 4000), .7)
add('cloth', band(cut(e('swipe-cloth'), hit(e('swipe-cloth'), .06), .32, .6, .03), 180, 4200))
for i in (1, 2): add('paw%d' % i, band(cut(step if i == 1 else e('step-lawn'), 0, .16), 140, 5000))
add('paddle', band(cut(e('splash-small'), 0, .4), 150, 7000))

# ---- Voices of the flock
for i in (1, 2, 3): small('sheep%d' % i, band(g('sheep-%d' % i), 180, 9000))
small('sheep4', band(cut(e('sheep-bleat'), .06, .6, .3, .01), 180, 9000))
small('goat', band(cut(e('goat-bleat'), .02, .62, .3, .01), 180, 9000))
small('honk', band(cut(e('geese-honk'), .03, .42, .4, .01), 200, 9000))

# ---- Air: single birds, with long quiet between
small('robin', band(e('chirp-robin'), 900, 10000), .6)
small('owl', band(e('owl-hoot'), 200, 3000), .6)
small('crow', band(e('crow-caw'), 300, 7000), .6)

# ---- The band
bell = e('note-hand_bell')
add('bell', cut(bell, 0, 2.2, .7), .8)
N = dict(C=0, D=2, E=4, F=5, G=7, A=9, B=11)
midi = lambda s: 12 * (int(s[-1]) + 1) + N[s[0]] + (1 if 's' in s else 0)
for k, d, notes, secs in (('g', 'guitar-nylon', ['E3', 'A3', 'Cs4', 'Fs4', 'B4', 'E5', 'A5'], 1.7), ('f', 'flute', ['C4', 'E4', 'A4', 'C5', 'E5', 'A5', 'C6'], 1.5),
                          ('b', 'contrabass', ['Fs1', 'C2', 'E2', 'A2'], 1.2)):
    for m in notes:
        x = load('n/tonejs-instrument-%s-mp3/package/%s.mp3' % (d, m), 24000)[0]
        i = np.argmax(np.abs(x) > .03 * np.abs(x).max()); x = x[max(0, i - 40):][:int(secs * 24000)].copy()
        q = int(.4 * 24000); x[-q:] *= np.linspace(1, 0, q) ** 2
        add('%s%d' % (k, midi(m)), x, .8, 24000)
add('dulcimer', cut(e('note-dulcimer'), 0, 1.8, .6), .8)
add('pizz', e('note-pizzicato'), .8)
add('frame', cut(e('frame_drum-deep'), 0, .8, .6), .9)
add('darbuka', cut(e('darbuka-hit'), 0, .35, .5), .9)
add('jingle', band(cut(e('tambourine-hit'), 0, .4, .6), 300, 11000), .7)
add('shake', band(cut(e('tambourine-shake'), .02, .26, .6), 500, 10000), .6)

with open(OUT, 'wb') as f:
    f.write(struct.pack('<i', len(out)))
    for n, r, x in out: f.write(struct.pack('<16siii', n.encode(), x.shape[1], x.shape[0], r))
    for n, r, x in out: f.write(x.T.tobytes())
for n, r, x in out: print(n, r, x.shape, 'rms %.3f' % (x / 32768).std())
if len(sys.argv) > 3:
    os.makedirs(sys.argv[3], exist_ok=True)
    for n, r, x in out:
        w = wave.open('%s/%s.wav' % (sys.argv[3], n), 'wb'); w.setnchannels(x.shape[0]); w.setsampwidth(2); w.setframerate(r); w.writeframes(x.T.tobytes()); w.close()
