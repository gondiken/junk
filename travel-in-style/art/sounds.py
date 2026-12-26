"""Cuts the recordings into assets/sounds.bin. Usage: sounds.py <folder of earshot's mp3 files> <folder with the unpacked npm packages tonejs-instrument-*-mp3> <assets folder>
File: count; then for each sound its samples, its note in hundredths of a half tone (0 if none) and its instrument (0 if none); then all 16-bit samples at 24 kHz, little-endian.
Every instrument is a real one, recorded on many notes, so that no note is stretched far from how it was played. Also writes assets/sound-credits.txt."""
import glob
import os
import re
import struct
import subprocess
import sys
import numpy as np
from scipy.signal import butter, sosfiltfilt

R, SRC, NPM, OUT = 24000, sys.argv[1], sys.argv[2], sys.argv[3]
used, players = set(), set()


def read(path):
    b = subprocess.run(['ffmpeg', '-v', 'error', '-i', path, '-ac', '1', '-ar', str(R), '-f', 'f32le', '-'], capture_output=True, check=True).stdout
    return np.frombuffer(b, np.float32).astype(float)


def load(n): used.add(n); return read('%s/%s.mp3' % (SRC, n))


def band(x, lo=None, hi=None):
    if lo: x = sosfiltfilt(butter(2, lo, 'high', fs=R, output='sos'), x)
    if hi: x = sosfiltfilt(butter(2, hi, 'low', fs=R, output='sos'), x)
    return x


def speed(x, k): return np.interp(np.arange(0, len(x) - 1, k), np.arange(len(x)), x)
def bend(x, k): p = np.cumsum(k(np.linspace(0, 1, len(x)))); p = p[p < len(x) - 1]; return np.interp(p, np.arange(len(x)), x)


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


# ---- The instruments --------------------------------------------------------------------------------------------------------------------
NAMES = {'C': 0, 'Cs': 1, 'D': 2, 'Ds': 3, 'E': 4, 'F': 5, 'Fs': 6, 'G': 7, 'Gs': 8, 'A': 9, 'As': 10, 'B': 11}


def notes(name):
    """What was recorded of an instrument: the file of each note."""
    o = {}
    for f in glob.glob('%s/tonejs-instrument-%s-mp3/package/*.mp3' % (NPM, name)):
        m = re.fullmatch(r'([A-G]s?)(\d)', os.path.basename(f)[:-4])
        if m: o[NAMES[m.group(1)] + 12 * int(m.group(2)) + 12] = f
    return o


def tuned(x, midi):
    """How the note really sounds, found from how the wave repeats itself."""
    y = x[int(.1 * R):int(.6 * R)]; p = R / (440 * 2 ** ((midi - 69) / 12)); k = max(1, int(1200 / p))
    a = np.fft.irfft(np.abs(np.fft.rfft(y * np.hanning(len(y)), 1 << 17)) ** 2); w = .45 / k
    l = np.arange(int(k * p * (1 - min(w, .03))), int(k * p * (1 + min(w, .03))) + 1); j = l[np.argmax(a[l])]
    c = 12 * np.log2(k * p / j)
    return midi + (c if abs(c) < .45 else 0)


def play(name, midi, secs, dark=7000, fade=.3):
    """One note, from the recording nearest to it, equally strong for all notes of the instrument."""
    n = notes(name); m = min(n, key=lambda k: abs(k - midi)); players.add(name)
    x = read(n[m]); i = int(np.argmax(np.abs(x) > .04 * np.abs(x).max())); x = band(x[max(0, i - 60):][:int((secs + .1) * R)], 25, dark)
    x = cut(x, secs, .002, fade); h = x[:int(.4 * R)]
    return x / np.sqrt((h * h).mean()), tuned(x, m), m


def at(name, midi, secs, dark=7000): x, t, _ = play(name, midi, secs, dark); return speed(x, 2 ** ((midi - t) / 12))


# Instrument, notes wanted, seconds, top of what is left in (hertz). The numbers of the instruments are their places here, from 1; Sound.java has the same list.
BAND = [('bass-electric', range(28, 53, 3), .8, 4500), ('guitar-nylon', range(45, 73, 3), 1.1, 6500), ('guitar-electric', range(48, 73, 3), 1.0, 5000), ('piano', range(45, 76, 3), 1.6, 6000), ('organ', range(48, 73, 3), 1.0, 4500),
        ('saxophone', range(49, 76, 2), 1.1, 6500), ('trombone', range(44, 68, 2), 1.1, 6000), ('trumpet', range(53, 76, 3), 1.0, 5000), ('clarinet', range(50, 75, 4), 1.0, 5000), ('bassoon', range(43, 66, 4), .9, 5000),
        ('tuba', range(34, 58, 4), .8, 4000), ('french-horn', range(48, 66, 3), 1.2, 4500), ('cello', range(43, 65, 3), 1.3, 5000), ('harp', range(48, 74, 4), 1.2, 6000), ('guitar-acoustic', range(45, 73, 3), 1.0, 6500), ('contrabass', range(33, 58, 4), .9, 4000), ('harmonium', range(48, 72, 4), 1.0, 4500)]
SKIP = {('cello', 40), ('cello', 56), ('cello', 58), ('cello', 65), ('tuba', 29)}                                                          # out of tune

NOTES = []
for g, (name, want, secs, dark) in enumerate(BAND):
    have = [m for m in notes(name) if (name, m) not in SKIP]
    for m in sorted({min(have, key=lambda k: abs(k - w)) for w in want}):
        x, t, _ = play(name, m, secs, dark); NOTES.append((x, t, g + 1))
top = {g: max(np.abs(x).max() for x, _, h in NOTES if h == g) for g in range(1, len(BAND) + 1)}
NOTES = [(x * min(.2, .92 / top[g]), t, g) for x, t, g in NOTES]


# ---- Everything else --------------------------------------------------------------------------------------------------------------------
def horns(*chords):
    """A short word from the horns: (when, how long, notes)."""
    p = []
    for w, l, c in chords:
        for i, m in enumerate(c): x = at(('trombone', 'saxophone', 'trumpet')[min(i, 2)], m, l + .12, 4500); p.append((cut(x, l + .12, .004, .25), (.9, .8, .5)[min(i, 2)], w + .006 * i))
    return mix(*p)


def strum(notes, secs): return mix(*[(at('guitar-nylon', m, secs, 5000), .8, i * .035) for i, m in enumerate(notes)])


low = lambda x, hi: band(x, None, hi)
slide = bend(np.concatenate([play('trombone', 53, 1.5)[0]]), lambda u: .84 + .75 * u ** 1.3)
bump = mix((low(hit(load('kick-deep')), 3000), 1, 0), (low(hit(load('knock-soft')), 3000), .6, .01), (low(hit(load('ratchet-wrench')), 3500), .16, .03))
EFFECTS = [
    cut(mix((hit(load('knock-soft')), 1, 0), (hit(load('tap-soft')), .4, 0)), .16),                                             # tap
    cut(hit(load('paper-page'), .05), .45, .02),                                                                                  # paper
    cut(mix(*[(at(i, m, l, 4000), k, w) for i, m, k in (('trombone', 53, 1), ('trombone', 57, .9), ('tuba', 41, .7)) for w, l in ((0, .30), (.40, .55))]), 1.0, .005, .2),  # horn
    cut(mix((hit(load('stapler-press')), 1, 0), (hit(load('toggle-latch')), .5, .02)), .4),                                       # punch
    cut(hit(load('sofa-sit'), .03), .45, .01),                                                                                    # sit
    cut(low(hit(load('pop-soft')), 4000), .2),                                                                                    # pick
    cut(speed(hit(load('knock-soft')), .7), .2),                                                                                  # no
    cut(horns((0, .13, (48, 55, 64)), (.15, .13, (48, 55, 64)), (.30, .95, (48, 60, 67))), 1.5, .003, .3),                        # help: ba-da-daa
    cut(mix((low(load('whoosh-soft'), 3500), .8, 0), (strum((48, 55, 60, 64, 67), 1.4), .8, .1)), 1.5, .03),                       # wash
    cut(hit(load('swipe-cloth'), .05), .30, .03),                                                                                 # rub
    cut(hit(load('ratchet-wrench')), .20),                                                                                        # crank
    cut(load('car_engine-start'), 2.2, .02, .4),                                                                                  # engine
    cut(hit(load('swing-creak'), .04), .5, .03),                                                                                  # rope
    cut(hit(load('pencil-write'), .05), .7, .02),                                                                                 # chalk
    cut(hit(load('stamp-press')), .35),                                                                                           # stamp
    cut(hit(load('step-snow'), .04), .32, .02),                                                                                   # snow
    cut(hit(load('goat-bleat'), .08), .9, .02),                                                                                   # meh
    cut(low(speed(load('bell-desk'), .75), 4500), 1.1),                                                                           # bell
    cut(hit(load('door-slide'), .1), .7, .03),                                                                                    # door
    cut(load('waves-sand'), 2.6, .5),                                                                                             # a wave at the last stop
    cut(strum((55, 60, 64), .9), .9),                                                                                             # match
    cut(bump, .5),                                                                                                                # bump
    cut(slide, .75, .01, .3),                                                                                                     # whee: a trombone slides up
    cut(low(load('kick-punch'), 5000), .35), cut(low(hit(load('snare-tight')), 7500), .28), cut(low(hit(load('clap-group')), 6000), .28), cut(band(hit(load('hat-closed')), 2500, 9000), .10), cut(band(hit(load('hat-open')), 2000, 9000), .35),
    cut(band(hit(load('tambourine-hit')), 1500, 8000), .22), cut(low(hit(load('crash-dark')), 7000), 1.5), cut(low(hit(load('tom-floor')), 4000), .45), cut(low(hit(load('conga-open')), 5000), .32), cut(low(hit(load('note-cowbell')), 4000), .2),
    cut(low(hit(load('rim-click')), 6000), .2), cut(low(hit(load('snap-finger')), 6000), .25), cut(band(hit(load('shaker-tick')), 1500, 8000), .2), cut(low(hit(load('drip-plink')), 3000), .5)]
SOUNDS = [(x / np.abs(x).max() * .92, 0, 0) for x in EFFECTS] + NOTES

head, body = struct.pack('<i', len(SOUNDS)), []
for x, n, g in SOUNDS: head += struct.pack('<iii', len(x), round(n * 100), g); body.append((x * 32767).astype('<i2').tobytes())
open(OUT + '/sounds.bin', 'wb').write(head + b''.join(body))
print(len(EFFECTS), 'effects', len(NOTES), 'notes', len(head) + sum(map(len, body)), 'bytes')

names = sorted(used); lines = []
for l in open(SRC + '/CREDITS-RECORDINGS.md', encoding='utf-8'):
    if not l.startswith('- ') or '>:' not in l: continue
    who, what = l.strip().rsplit('>:', 1)
    mine = [n for n in names if '`%s`' % n.replace('-', '/', 1) in what]
    if mine: lines.append('%s> -> %s' % (who, ', '.join(mine)))
open(OUT + '/sound-credits.txt', 'w', encoding='utf-8').write("""SOUNDS OF TRAVEL IN STYLE

The tunes are our own. They are played on recorded notes of real instruments from "tonejs-instruments" by Nicholaus P. Brosowsky
(https://github.com/nbrosowsky/tonejs-instruments), whose samples come from public domain sources and are under the licence
Creative Commons Attribution 3.0 (https://creativecommons.org/licenses/by/3.0/). They were taken from the npm packages
tonejs-instrument-*-mp3, then shortened, filtered and made equally loud by art/sounds.py. Instruments used: %s

The other sounds are made from "earshot" by Leon Lin (https://github.com/Leonxlnx/earshot, MIT licence below), taken from the npm
package @storytype/sounds-earshot 1.6.1, then cut, pitched, filtered and mixed by art/sounds.py.

Sounds used: %s

Those made from recordings go back to these, all in the public domain (CC0 1.0 or an explicit dedication):

%s

%s""" % (', '.join(sorted(players)), ', '.join(names), '\n'.join(lines), open(SRC + '/LICENSE-EARSHOT.md', encoding='utf-8').read()))
print(len(lines), 'recordings credited')
