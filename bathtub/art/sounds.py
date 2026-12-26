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


def organ(midi, secs):
    """A soft flue pipe: the only sound that is not a recording. A breath of chiff, then a few quiet partials that waver a little."""
    t = np.arange(int(secs * R)) / R; f = 440 * 2 ** ((midi - 69) / 12); o = np.zeros(len(t)); g = np.random.default_rng(4)
    for n, a, on in ((1, 1, .05), (2, .42, .035), (3, .16, .03), (4, .20, .025), (6, .05, .02), (8, .04, .02), (.5, .35, .08)):
        o += a * np.sin(2 * np.pi * f * n * t + .02 * np.sin(2 * np.pi * 4.6 * t + n) + n) * (1 - np.exp(-t / on))
    o += band(g.standard_normal(len(t)), f * 1.5, f * 6) * .35 * np.exp(-t / .03); return cut(o, secs, .01, .12)


# In the order of Sound.NAMES, then the instruments.
SOUNDS = [
    (cut(hit(load('tap-soft')), .15), 0),                                                                                             # tap
    (cut(band(load('snore-person'), 90, 3500), 1.6, .05), 0),                                                                         # snore
    (cut(hit(load('bed-creak'), .03), .45, .01), 0),                                                                                  # up
    (cut(hit(load('step-floorboard')), .22), 0),                                                                                      # step
    (cut(band(hit(load('step-wood')), 60, 1800), .18), 0),                                                                            # bare
    (cut(hit(load('step-wood')), .24), 0),                                                                                            # stair
    (cut(speed(hit(load('knock-soft')), .7), .2), 0),                                                                                 # no
    (cut(mix((load('note-celesta'), .8, 0), (speed(load('note-celesta'), 2 ** (7 / 12)), .7, .08)), 1.1), 0),                          # chime
    (cut(mix((load('note-celesta'), .8, 0), (hit(load('pencil-write')), .18, 0)), .8), 0),                                             # find
    (cut(mix((hit(load('switch-lamp')), 1, 0), (speed(load('note-vibraphone'), .5), .35, .05)), 2.0), 0),                              # night
    (cut(hit(load('blow-puff'), .05), .5, .02), 0),                                                                                   # puff
    (cut(mix((hit(load('pot_lid-set')), .7, 0), (hit(load('swing-creak'), .02), .35, .10)), .8), 0),                                   # lamp
    (cut(mix((hit(load('floor-creak'), .05), .6, 0), (hit(load('break-crate')), 1, .08)), .7), 0),                                     # board
    (cut(mix((hit(load('knock-wood')), .8, 0), (hit(load('tap-table')), .6, .13)), .35), 0),                                           # picture
    (cut(mix((hit(load('ratchet-wrench'), .02), .7, 0), (hit(load('clock-tick')), 1, .42), (hit(load('clock-tick')), .8, .75)), 1.0), 0),  # clock
    (cut(load('water-pour'), .8, .04), 0),                                                                                            # plant
    (cut(mix((hit(load('bin-lid')), .5, 0), (hit(load('apple-bite')), 1, .16)), .7), 0),                                               # tin
    (cut(hit(load('cat-meow'), .1), .8, .02), 0),                                                                                     # cat
    (cut(hit(load('chirp-robin'), .05), .9, .02), 0),                                                                                 # bird
    (cut(hit(load('match-strike'), .03), .8, .01), 0),                                                                                # lantern
    (cut(hit(load('paper-crumple'), .03), .5, .01), 0),                                                                               # wrong
    (cut(mix(*[(speed(load('note-vibraphone'), 2 ** (s / 12)), .7, i * .09) for i, s in enumerate((-5, 0, 4, 7, 12))]), 2.4), 0),       # solved
    (cut(mix((speed(load('note-felt_piano'), 2 ** (-3 / 12)), .8, 0), (speed(load('note-felt_piano'), 2 ** (-6 / 12)), .8, .22)), 1.4), 0),  # fail
    (cut(hit(load('page-turn'), .1), .7, .02), 0),                                                                                    # page
    (cut(hit(load('dog-small'), .02), .5), 0),                                                                                        # dog
    (cut(hit(load('drip-plink')), .4), 0),                                                                                            # drip
    (cut(hit(load('jump-spring'), .02), .6), 0),                                                                                      # boing
    (cut(hit(load('gasp-breath'), .12), .6, .02), 0),                                                                                 # gasp
    (cut(hit(load('whoosh-fast'), .12), .45, .02), 0),                                                                                # swish
    (cut(mix((hit(load('pop-mouth')), 1, 0), (hit(load('clap-hands')), .5, .09)), .4), 0),                                            # pop
    # The band.
    (cut(load('note-felt_piano'), 3.0), 72), (cut(load('note-electric_piano'), 3.0), 60), (cut(load('note-vibraphone'), 3.0), 65), (cut(load('note-celesta'), 1.8), 72), (cut(speed(load('note-pizzicato'), 2 ** (-.19 / 12)), .5), 72),
    (cut(load('note-upright_bass'), 1.3), 38), (cut(load('note-nylon_guitar'), 2.2), 57), (cut(load('note-marimba'), 1.2), 72), (organ(65, 5), 65),
    (cut(load('kick-soft'), .5), 0), (cut(load('snare-brush'), .3), 0), (cut(load('rim-click'), .3), 0), (cut(band(load('hat-closed'), 3000, 11000), .16), 0), (cut(load('shaker-tick'), .25), 0), (cut(load('snap-finger'), .25), 0),
    (cut(load('note-harpsichord'), 1.6), 60), (cut(load('note-muted_guitar'), .4), 52), (cut(load('note-banjo'), 1.0), 62), (cut(load('note-reed_piano'), 1.8), 60), (cut(load('note-xylophone'), .4), 84), (cut(hit(load('brass-low')), .9, .01), 55),
    (cut(load('note-cowbell'), .3), 0), (cut(hit(load('clap-hands')), .25), 0), (cut(hit(load('snare-tight')), .3), 0), (cut(hit(load('conga-open')), .5), 0), (cut(hit(load('conga-muted')), .3), 0), (cut(band(load('hat-open'), 3000, 12000), .35), 0),
]


out = []
for x, note in SOUNDS:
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
open(OUT + '/sound-credits.txt', 'w', encoding='utf-8').write("""SOUNDS OF WHO TOOK THE BATHTUB?

Made from sounds of "earshot" by Leon Lin (https://github.com/Leonxlnx/earshot, MIT licence below), taken from the npm package
@storytype/sounds-earshot 1.6.1, then cut, pitched, filtered and mixed by art/sounds.py. The organ pipe is our own, and so are the tunes.

Sounds used: %s

Those made from recordings go back to these, all in the public domain (CC0 1.0 or an explicit dedication):

%s

%s""" % (', '.join(names), '\n'.join(lines), open(SRC + '/LICENSE-EARSHOT.md', encoding='utf-8').read()))
print(len(lines), 'recordings credited')
