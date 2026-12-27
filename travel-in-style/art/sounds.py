"""Cuts the recordings into assets/sounds.bin. Usage: sounds.py <folder of earshot's mp3 files> <folder with the unpacked npm packages tonejs-instrument-*-mp3>
<folder with @minicut/music-samples-1 and -2 unpacked in 1/ and 2/> <folder for work files> <assets folder>
File: count; then for each sound its samples and its group (0 effects, else the voice whose syllable it is); then all 16-bit samples at 24 kHz, little-endian.
The voices are wind players who talk through their instruments, with a hand over the bell. Also writes assets/sound-credits.txt."""
import glob
import os
import re
import struct
import subprocess
import sys
import numpy as np
from scipy.signal import butter, sosfiltfilt

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import band as studio
from band import Inst, Note, perform, tj, vs

R, SRC, NPM, OUT = 24000, sys.argv[1], sys.argv[2], sys.argv[5]
studio.set_up(NPM, SRC, sys.argv[3], sys.argv[4])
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


BRASS = dict(trombone=Inst(vs('Tenor Trombone', 3)), horn=Inst(vs('F Horn', 3, 40, 64)), tuba=Inst(vs('Tuba', 3)), trumpet=Inst(tj('trumpet', 55, 74)), clarinet=Inst(tj('clarinet', 50, 77)), sax=Inst(tj('saxophone', 49, 74)))


def blown(name, midi, secs, orn='', v=1.15, seed=1, bright=1.5):
    """One note, really played: pushed, held and let go."""
    x = perform(BRASS[name], [Note(.05, secs, midi, v, False, orn)], secs + .5, seed, vib=(5.4, .1), bright=bright); x = x[int(.03 * 48000):int((secs + .2) * 48000)]
    return studio.filt(x, None, 10000)[::2]


def syllable(name, midi, k):
    """Wah: the pitch wanders as in talk, and the hand opens and closes."""
    r = np.random.default_rng(k * 31 + int(midi)); secs = (.13, .17, .11, .21, .15, .25)[k]; x = blown(name, midi, secs + .05, '', 1.1, k)[:int((secs + .08) * R)]
    u = np.linspace(0, 1, len(x)); go = (1.5, -2, 2.5, -3, 1, 3)[k]; x = bend(x, lambda t: 2 ** ((go * (t - .4) + .8 * np.sin(t * 6 + k)) / 12)); u = np.linspace(0, 1, len(x))
    dark = band(x, 90, 520); wah = band(x, 420, 1500) * 1.7; high = band(x, 1300, 3600) * 1.2; o = np.sin(np.pi * np.clip(u * 1.15, 0, 1)) ** 1.2 * r.uniform(.7, 1)
    y = dark * (1 - .3 * o) + wah * o + high * o ** 3; return cut(y, len(y) / R, .008, .35)


VOICES = [('trombone', 50), ('horn', 53), ('tuba', 43), ('trumpet', 62), ('clarinet', 60), ('sax', 57)]
NOTES = []
for g, (name, m) in enumerate(VOICES):
    q = [syllable(name, m + d, k) for k, d in enumerate((0, 2, -1, 3, 1, -2))]; NOTES += [(x / np.sqrt((x * x).mean()) * .16, 0, g + 1) for x in q]
NOTES = [(x * min(1, .95 / np.abs(x).max()), n, g) for x, n, g in NOTES]


# ---- Everything else --------------------------------------------------------------------------------------------------------------------
def horns(*chords):
    """A short word from the horns: (when, how long, notes)."""
    p = []
    for w, l, c in chords:
        for i, m in enumerate(c): x = blown(('trombone', 'trombone', 'trumpet')[min(i, 2)], m, l, 'v' if l > .5 else '', 1.2, i + 1); p.append((x, (.8, .8, .7)[min(i, 2)], w + .006 * i))
    return mix(*p)


def strum(notes, secs): return mix(*[(at('guitar-nylon', m, secs, 5000), .8, i * .035) for i, m in enumerate(notes)])


low = lambda x, hi: band(x, None, hi)
slide = bend(blown('trombone', 53, 1.3), lambda u: .84 + .75 * u ** 1.3)
bump = mix((low(hit(load('kick-deep')), 3000), 1, 0), (low(hit(load('knock-soft')), 3000), .6, .01), (low(hit(load('ratchet-wrench')), 3500), .16, .03))
EFFECTS = [
    cut(mix((hit(load('knock-soft')), 1, 0), (hit(load('tap-soft')), .4, 0)), .16),                                             # tap
    cut(hit(load('paper-page'), .05), .45, .02),                                                                                  # paper
    cut(mix(*[(blown(i, m, l), k, w) for i, m, k in (('trombone', 53, 1), ('trombone', 57, .9), ('tuba', 41, .7)) for w, l in ((0, .22), (.34, .50))]), 1.05, .005, .15),  # horn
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
for x, n, g in SOUNDS: head += struct.pack('<ii', len(x), g); body.append((x * 32767).astype('<i2').tobytes())
open(OUT + '/sounds.bin', 'wb').write(head + b''.join(body))
print(len(EFFECTS), 'effects', len(NOTES), 'syllables', len(head) + sum(map(len, body)), 'bytes')

used.update(('darbuka-hit', 'crash-bright', 'clap-hands'))    # in the songs
names = sorted(used); lines = []
for l in open(SRC + '/CREDITS-RECORDINGS.md', encoding='utf-8'):
    if not l.startswith('- ') or '>:' not in l: continue
    who, what = l.strip().rsplit('>:', 1)
    mine = [n for n in names if '`%s`' % n.replace('-', '/', 1) in what]
    if mine: lines.append('%s> -> %s' % (who, ', '.join(mine)))
open(OUT + '/sound-credits.txt', 'w', encoding='utf-8').write("""SOUNDS OF TRAVEL IN STYLE

The songs are our own (art/songs.py), recorded note by note with real instruments:

- tuba, trombone, French horn and concert drum from "VSCO 2 Community Edition" by Versilian Studios (public domain, CC0 1.0,
  https://github.com/sgossner/VSCO-2-CE), taken from the npm packages @minicut/music-samples-1 and @minicut/music-samples-2 1.0.0;
- trumpet, saxophone, clarinet, harmonium and nylon guitar from "tonejs-instruments" by Nicholaus P. Brosowsky (https://github.com/nbrosowsky/tonejs-instruments),
  whose samples come from public domain sources and are under the licence Creative Commons Attribution 3.0
  (https://creativecommons.org/licenses/by/3.0/), taken from the npm packages tonejs-instrument-*-mp3. Notes were tuned, shaped, filtered and mixed;
- small drums, claps and cymbals from earshot, below.

The voices of the people on the bus are the same trombone, horn, tuba, trumpet, clarinet and saxophone.

The songs are read by "Concentus" 1.0.2 (lib/, https://github.com/jaredmdobson/concentus, after https://github.com/lostromb/concentus), an Opus decoder in Java by Logan Stromberg,
published by Jared Dobson, from the work of Xiph.Org,
Skype, CSIRO, Microsoft and others; its licence stands at the end.

The other sounds are made from "earshot" by Leon Lin (https://github.com/Leonxlnx/earshot, MIT licence below), taken from the npm
package @storytype/sounds-earshot 1.6.1, then cut, pitched, filtered and mixed by art/sounds.py.

Sounds used: %s

Those made from recordings go back to these, all in the public domain (CC0 1.0 or an explicit dedication):

%s

%s

CONCENTUS

%s""" % (', '.join(names), '\n'.join(lines), open(SRC + '/LICENSE-EARSHOT.md', encoding='utf-8').read(), open(os.path.dirname(os.path.abspath(__file__)) + '/../lib/LICENSE-concentus.txt').read()))
print(len(lines), 'recordings credited')
