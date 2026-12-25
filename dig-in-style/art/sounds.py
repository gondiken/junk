"""Cuts the recordings into assets/sounds.bin. Usage: sounds.py <folder of earshot's mp3 files> <assets folder>
File: count, then for each sound its samples and its note (0 if none); then all 16-bit samples at 32 kHz, little-endian.
Also writes assets/sound-credits.txt from the credits that lie beside the recordings."""
import re
import struct
import subprocess
import sys
import numpy as np
from scipy.signal import butter, sosfiltfilt

R, SRC, OUT = 32000, sys.argv[1], sys.argv[2]
used = set()


def load(n):
    used.add(n)
    b = subprocess.run(['ffmpeg', '-v', 'error', '-i', '%s/%s.mp3' % (SRC, n), '-ac', '1', '-ar', str(R), '-f', 'f32le', '-'], capture_output=True, check=True).stdout
    return np.frombuffer(b, np.float32).astype(float)


def band(x, lo=None, hi=None):
    if lo: x = sosfiltfilt(butter(2, lo, 'high', fs=R, output='sos'), x)
    if hi: x = sosfiltfilt(butter(2, hi, 'low', fs=R, output='sos'), x)
    return x


def speed(x, k): return np.interp(np.arange(0, len(x) - 1, k), np.arange(len(x)), x)


def hit(x, back=.008):
    """From just before the loudest stroke."""
    e = np.convolve(np.abs(x), np.ones(160) / 160, 'same')
    i = int(np.argmax(e))
    top = e[i]
    while i > 0 and e[i] > .15 * top: i -= 1
    return x[max(0, i - int(back * R)):]


def cut(x, secs, attack=.003, fade=.5):
    x = x[:int(secs * R)].copy()
    a, f = int(attack * R), int(len(x) * fade)
    x[:a] *= np.linspace(0, 1, a)
    x[-f:] *= np.cos(np.linspace(0, np.pi / 2, f)) ** 1.5
    return x


def mix(*p):
    o = np.zeros(max(int(at * R) + len(x) for x, _, at in p))
    for x, k, at in p:
        i = int(at * R)
        o[i:i + len(x)] += k * x / np.abs(x).max()
    return o


def piece(n, at, secs, lo=None, hi=None): return cut(band(load(n), lo, hi)[int(at * R):], secs, secs * .4, .5)


kal, pan, vib = load('note-kalimba'), load('note-handpan'), load('note-vibraphone')
SOUNDS = [
    (cut(mix((hit(load('knock-soft')), 1, 0), (hit(load('tap-soft')), .4, 0)), .16), 0),                                                 # tap
    (cut(band(hit(load('step-gravel')), 500, 8000), .18, .02), 0),                                                                        # scrape
    (cut(mix((hit(load('step-stone')), 1, 0), (hit(load('knock-hollow')), .5, .004)), .30), 0),                                           # bump
    (cut(band(mix((load('waves-pebbles')[int(.3 * R):int(1.2 * R)], .5, 0), (hit(load('land-dirt'), .05), 1, .02)), 200, 7000), .75, .05), 0),  # pour
    (cut(mix((hit(load('drip-plink')), 1, 0), (hit(load('drip-drop')), .7, .11)), .5), 0),                                              # sip
    (cut(mix((kal, .8, 0), (speed(kal, 2 ** (4 / 12)), .7, .07), (speed(kal, 2 ** (7 / 12)), .7, .14), (speed(kal, 2), .6, .21), (load('sparkle-magic'), .22, .1)), 1.6), 0),  # bloom
    (cut(load('water-sizzle'), .8, .03), 0),                                                                                           # hiss
    (cut(hit(load('ice-crack')), .35), 0),                                                                                            # crack
    (cut(hit(load('dog-small'), .02), .5), 0),                                                                                        # yelp
    (cut(mix((hit(load('cork-bottle')), .5, 0), (hit(load('cork-pop')), 1, 0)), .5), 0),                                                 # cork
    (cut(mix((hit(load('whoosh-soft'), .2), .6, 0), (hit(load('ice-cubes')), .25, .1)), .7, .06), 0),                                    # turn
    (cut(mix((load('waves-sand')[int(.6 * R):int(.95 * R)][::-1], .6, 0), (hit(load('knock-soft')), .7, .2)), .45, .05), 0),             # back
    (cut(mix((load('waves-pebbles')[int(.4 * R):int(1.1 * R)], .6, 0), (hit(load('glass-set')), .7, .12)), .8, .05), 0),                 # again
    (cut(mix(*[(speed(vib, 2 ** (s / 12)), .7, i * .09) for i, s in enumerate((-5, 0, 4, 7, 12))], (load('sparkle-magic'), .3, .3)), 2.6), 0),  # prize
    (cut(speed(hit(load('knock-soft')), .7), .2), 0),                                                                                  # no
    (cut(hit(load('bottle-open')), .4), 0),                                                                                           # open
    (cut(hit(load('glass-tap')), .45), 0),                                                                                            # glass
    (cut(speed(pan, 1), 1.0), 0),                                                                                                     # leaf
    (cut(hit(load('water-plop')), .4), 0),                                                                                            # splash
    (cut(band(load('straw-bubbles'), 150)[int(.1 * R):], .28, .02), 0),                                                               # sponge
    # Sand under the finger, in small pieces, and water running, in longer ones that overlap.
    (piece('step-gravel', .10, .13, 700, 9000), 0), (piece('waves-pebbles', .5, .13, 700, 9000), 0), (piece('waves-pebbles', .9, .13, 700, 9000), 0), (piece('land-dirt', .02, .12, 500, 8000), 0),
    (piece('stream-trickle', .2, .8, 250, 2400), 0), (piece('stream-trickle', 1.0, .8, 250, 2400), 0), (piece('drink-pour', .4, .7, 200, 2200), 0), (piece('drink-pour', .9, .7, 200, 2200), 0),
    (cut(hit(load('drip-tiny')), .2), 0),
    # The band.
    (cut(load('note-electric_piano'), 3.4), 60), (cut(load('note-nylon_guitar'), 2.2), None), (cut(vib, 3.0), 65), (cut(kal, 1.2), 72), (cut(pan, 2.2), None), (cut(load('note-marimba'), 1.2), None),
    (cut(load('note-round_bass'), 1.15), 28), (cut(load('kick-soft'), .5), 0), (cut(load('snare-brush'), .3), 0), (cut(load('rim-click'), .3), 0),
    (cut(band(load('hat-closed'), 3000, 11000), .16), 0), (cut(load('shaker-tick'), .25), 0), (cut(load('snap-finger'), .25), 0),
]


def pitch(x):
    """The note a recording plays."""
    y = x[int(.05 * R):int(.55 * R)]
    y = y * np.hanning(len(y))
    s = np.abs(np.fft.rfft(y, 1 << 18))
    f = np.arange(len(s)) * R / (1 << 18)
    k = np.argmax(np.where((f > 60) & (f < 1500), s, 0))
    return 69 + 12 * np.log2(f[k] / 440)


out = []
for x, note in SOUNDS:
    if note is None:
        p = pitch(x)
        note = int(round(p))
        print('plays', round(p, 2))
        x = speed(x, 2 ** ((note - p) / 12))
    out.append((x / np.abs(x).max() * .92, note))
head, body = struct.pack('<i', len(out)), b''
for x, note in out:
    head += struct.pack('<ii', len(x), note)
    body += (x * 32767).astype('<i2').tobytes()
open(OUT + '/sounds.bin', 'wb').write(head + body)
print(len(out), len(head + body))

names = sorted(used)
lines = []
for l in open(SRC + '/CREDITS-RECORDINGS.md', encoding='utf-8'):
    if not l.startswith('- ') or '>:' not in l: continue
    who, what = l.strip().rsplit('>:', 1)
    mine = [n for n in names if '`%s`' % n.replace('-', '/', 1) in what]
    if mine: lines.append('%s> -> %s' % (who, ', '.join(mine)))
open(OUT + '/sound-credits.txt', 'w', encoding='utf-8').write("""SOUNDS OF DIG IN STYLE

Made from sounds of "earshot" by Leon Lin (https://github.com/Leonxlnx/earshot, MIT licence below), taken from the npm package
@storytype/sounds-earshot 1.6.1, then cut, pitched, filtered and mixed by art/sounds.py. The tunes are our own.

Sounds used: %s

Those made from recordings go back to these, all in the public domain (CC0 1.0 or an explicit dedication):

%s

%s""" % (', '.join(names), '\n'.join(lines), open(SRC + '/LICENSE-EARSHOT.md', encoding='utf-8').read()))
print(len(lines), 'recordings credited')
