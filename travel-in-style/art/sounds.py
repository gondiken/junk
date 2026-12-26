"""Cuts the recordings into assets/sounds.bin. Usage: sounds.py <folder of earshot's mp3 files> <FluidR3_GM.sf2> <assets folder>
File: count, then for each sound its samples and its note (0 if none); then all 16-bit samples at 32 kHz, little-endian.
Also writes assets/sound-credits.txt from the credits that lie beside the recordings."""
import os
import struct
import subprocess
import sys
import tempfile
import numpy as np
from scipy.signal import butter, sosfiltfilt

R, SRC, FONT, OUT = 32000, sys.argv[1], sys.argv[2], sys.argv[3]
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
    i = int(np.argmax(e)); top = e[i]
    while i > 0 and e[i] > .12 * top: i -= 1
    return x[max(0, i - int(back * R)):]


def cut(x, secs, attack=.003, fade=.5):
    x = x[:int(secs * R)].copy()
    a, f = int(attack * R), int(len(x) * fade)
    x[:a] *= np.linspace(0, 1, a)
    x[-f:] *= np.cos(np.linspace(0, np.pi / 2, f)) ** 1.5
    return x


def mix(*p):
    o = np.zeros(max(int(at * R) + len(x) for x, _, at in p))
    for x, k, at in p: i = int(at * R); o[i:i + len(x)] += k * x / np.abs(x).max()
    return o


def note(program, midi, hold, tail=.5, loud=96):
    """One note of an instrument of the sound font."""
    def var(n):
        b = [n & 127]
        while n > 127: n >>= 7; b.insert(0, n & 127 | 128)
        return bytes(b)
    t = bytes([0, 0xc0, program, 0, 0x90, midi, loud]) + var(int(hold * 960)) + bytes([0x80, midi, 0]) + var(int(tail * 960)) + b'\xff\x2f\x00'
    d = tempfile.mkdtemp()
    open(d + '/a.mid', 'wb').write(b'MThd\x00\x00\x00\x06\x00\x00\x00\x01\x01\xe0MTrk' + struct.pack('>I', len(t)) + t)
    subprocess.run(['fluidsynth', '-ni', '-R', '0', '-C', '0', '-g', '1', '-r', str(R), '-F', d + '/a.wav', FONT, d + '/a.mid'], capture_output=True, check=True)
    b = open(d + '/a.wav', 'rb').read(); x = np.frombuffer(b[b.index(b'data') + 8:], '<i2').astype(float).reshape(-1, 2).mean(1)
    i = int(np.argmax(np.abs(x) > np.abs(x).max() * .01))
    x = x[max(0, i - 40):][:int((hold + tail) * R)]
    return cut(x, len(x) / R, .002, .35)


vib = note(11, 65, 1.6, 1.4)
def bell(*s): return mix(*[(speed(vib, 2 ** (k / 12)), .7, i * .08) for i, k in enumerate(s)])


SOUNDS = [
    (cut(mix((hit(load('knock-soft')), 1, 0), (hit(load('tap-soft')), .4, 0)), .16), 0),                                        # tap
    (cut(hit(load('paper-page'), .05), .45, .02), 0),                                                                             # paper
    (cut(mix((load('car_horn-honk') if False else band(note(56, 53, .34, .1), 200, 5000), 1, 0), (band(note(56, 57, .34, .1), 200, 5000), .8, .01), (band(note(56, 53, .5, .1), 200, 5000), 1, .42), (band(note(56, 57, .5, .1), 200, 5000), .8, .43)), 1.0, .005, .2), 0),  # horn
    (cut(mix((hit(load('stapler-press')), 1, 0), (hit(load('toggle-latch')), .5, .02)), .4), 0),                                  # punch
    (cut(hit(load('sofa-sit'), .03), .45, .01), 0),                                                                               # sit
    (cut(hit(load('pop-soft')), .2), 0),                                                                                          # pick
    (cut(speed(hit(load('knock-soft')), .7), .2), 0),                                                                             # no
    (cut(bell(0, 4, 7, 12), 1.9), 0),                                                                                             # help
    (cut(mix((load('sparkle-magic'), .5, 0), (load('whoosh-soft'), .7, 0), (bell(-5, 2, 7), .25, .1)), 1.5, .03), 0),              # wash
    (cut(hit(load('swipe-cloth'), .05), .30, .03), 0),                                                                            # rub
    (cut(hit(load('ratchet-wrench')), .20), 0),                                                                                   # crank
    (cut(load('car_engine-start'), 2.2, .02, .4), 0),                                                                             # engine
    (cut(hit(load('swing-creak'), .04), .5, .03), 0),                                                                             # rope
    (cut(hit(load('pencil-write'), .05), .7, .02), 0),                                                                            # chalk
    (cut(hit(load('stamp-press')), .35), 0),                                                                                      # stamp
    (cut(hit(load('step-snow'), .04), .32, .02), 0),                                                                              # snow
    (cut(hit(load('goat-bleat'), .08), .9, .02), 0),                                                                              # meh
    (cut(load('bell-desk'), 1.1), 0),                                                                                             # bell
    (cut(hit(load('door-slide'), .1), .7, .03), 0),                                                                               # door
    (cut(load('waves-sand'), 2.6, .5), 0),                                                                                        # gull: a wave at the last stop
    (cut(bell(7, 12), 1.1), 0),                                                                                                   # match
]
# The band: programs of the sound font with the note that is sampled.
BAND = [(4, 60, 2.6, .6), (32, 38, 1.0, .3), (24, 60, 1.6, .5), (11, 65, 1.8, 1.0), (108, 72, .6, .5), (12, 60, .6, .4), (8, 76, 1.2, .8), (59, 65, .9, .25), (71, 65, .9, .25), (73, 72, .9, .25), (70, 50, .8, .25), (45, 55, .4, .4), (22, 69, .9, .25), (26, 57, 1.4, .5), (9, 84, .8, .8), (13, 72, .4, .4), (42, 50, 1.2, .3), (68, 67, .9, .25), (58, 43, .7, .25), (114, 65, .8, .7), (0, 65, 1.8, .6)]
SOUNDS += [(note(*b), b[1]) for b in BAND]
SOUNDS += [(cut(load('kick-soft'), .5), 0), (cut(load('snare-brush'), .3), 0), (cut(load('rim-click'), .3), 0), (cut(band(load('hat-closed'), 3000, 11000), .16), 0), (cut(load('shaker-tick'), .25), 0), (cut(load('snap-finger'), .25), 0), (cut(hit(load('drip-plink')), .5), 0)]

head, body = struct.pack('<i', len(SOUNDS)), b''
for x, n in SOUNDS:
    x = x / np.abs(x).max() * .92
    head += struct.pack('<ii', len(x), n); body += (x * 32767).astype('<i2').tobytes()
open(OUT + '/sounds.bin', 'wb').write(head + body)
print(len(SOUNDS), len(head + body))

names = sorted(used); lines = []
for l in open(SRC + '/CREDITS-RECORDINGS.md', encoding='utf-8'):
    if not l.startswith('- ') or '>:' not in l: continue
    who, what = l.strip().rsplit('>:', 1)
    mine = [n for n in names if '`%s`' % n.replace('-', '/', 1) in what]
    if mine: lines.append('%s> -> %s' % (who, ', '.join(mine)))
open(OUT + '/sound-credits.txt', 'w', encoding='utf-8').write("""SOUNDS OF TRAVEL IN STYLE

The tunes are our own. They are played on single notes of the sound font FluidR3 GM by Frank Wen (MIT licence).

The other sounds are made from "earshot" by Leon Lin (https://github.com/Leonxlnx/earshot, MIT licence below), taken from the npm
package @storytype/sounds-earshot 1.6.1, then cut, pitched, filtered and mixed by art/sounds.py.

Sounds used: %s

Those made from recordings go back to these, all in the public domain (CC0 1.0 or an explicit dedication):

%s

%s""" % (', '.join(names), '\n'.join(lines), open(SRC + '/LICENSE-EARSHOT.md', encoding='utf-8').read()))
print(len(lines), 'recordings credited')
