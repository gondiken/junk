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


kal, vib, cel = load('note-kalimba'), load('note-vibraphone'), load('note-celesta')
up = lambda x, s: speed(x, 2 ** (s / 12))
chime = lambda x, notes, gap, *more: mix(*[(up(x, s), .7, i * gap) for i, s in enumerate(notes)], *more)
SOUNDS = [
    (cut(mix((hit(load('knock-soft')), 1, 0), (hit(load('tap-soft')), .4, 0)), .16), 0),                                    # tap
    (cut(mix((hit(load('tick-wood')), .8, 0), (band(hit(load('cloth-rustle')), 300, 6000), .35, .01), (up(kal, 5), .22, 0)), .34), 0),  # weave
    (cut(mix((hit(load('tock-wood')), .7, 0), (up(kal, 0), .7, .02), (up(kal, 7), .6, .10)), .9), 0),                        # done
    (cut(band(load('whoosh-cloth'), 200, 7000), .6, .05), 0),                                                              # open
    (cut(hit(load('step-grass')), .16), 0),                                                                                # step
    (cut(load('horse-trot'), .5), 0),                                                                                      # hoof
    (cut(load('splash-small'), .5, .02), 0),                                                                               # splash
    (cut(mix((hit(load('shield-block')), .6, 0), (hit(load('thump-soft')), .8, .01)), .35), 0),                              # hit
    (cut(mix((load('bow-shot'), .7, 0), (hit(load('arrow-hit')), .7, .16)), .5), 0),                                        # arrow
    (cut(mix((hit(load('impact-deep')), .8, 0), (hit(load('land-heavy')), .8, .02)), .7), 0),                                # stomp
    (cut(band(load('cloth-tear'), 200, 6000), .45, .03), 0),                                                               # gone
    (cut(mix((hit(load('bell-shop')), .3, .25), (hit(load('hammer-nail')), .6, 0), (up(vib, 0), .7, .12), (up(vib, 4), .7, .24), (up(vib, 7), .7, .36)), 2.0), 0),   # town
    (cut(chime(kal, (0, 4, 7, 12), .075, (load('shine-glint'), .12, .2)), 1.4), 0),                                        # grow
    (cut(mix((load('page-turn'), .7, 0), (up(cel, 0), .4, .2), (up(cel, 7), .4, .3)), 1.3, .01), 0),                         # learn
    (cut(mix((load('cloth-rustle'), .5, 0), (up(cel, 4), .4, .1), (up(cel, 9), .4, .2)), 1.1, .01), 0),                      # gift
    (cut(mix((hit(load('open-lift')), .5, 0), (up(kal, 7), .6, .08), (up(kal, 11), .6, .16)), 1.0), 0),                      # find
    (cut(chime(vib, (0, 5, 9), .10), 1.6), 0),                                                                             # friend
    (cut(mix((up(load('note-upright_bass'), 0), .8, 0), (up(load('note-upright_bass'), 1), .5, .12)), .9), 0),               # cross
    (cut(mix((hit(load('cabasa-hit')), .5, 0), (hit(load('tock-wood')), .8, .03)), .3), 0),                                  # comb
    (cut(mix((load('swipe-cloth'), .7, 0), (hit(load('knock-wood')), .7, .2)), .6, .02), 0),                                 # shuttle
    (cut(mix((hit(load('tock-wood')), .5, 0), (up(cel, -5), .4, .03)), .8), 0),                                             # turn
    (cut(chime(vib, (-5, 0, 4, 7, 12), .09, (load('swell-cymbal'), .15, 0)), 2.6), 0),                                       # wonder
    (cut(chime(vib, (-5, 0, 2, 4, 7, 12, 16), .11, (load('sparkle-magic'), .2, .4)), 3.2), 0),                                # win
    (cut(chime(vib, (4, 2, -1, -5), .24), 2.4), 0),                                                                        # loss
    (cut(speed(hit(load('knock-soft')), .7), .2), 0),                                                                      # no
    (cut(speed(load('cat-meow'), 1.12), .8, .02), 0),                                                                      # cat
    (cut(mix((hit(load('step-floorboard')), .7, 0), (hit(load('belt-buckle')), .3, .05)), .4), 0),                           # soldier
    # The band.
    (cut(load('note-felt_piano'), 3.6), 72), (cut(load('note-electric_piano'), 3.4), 60), (cut(load('note-nylon_guitar'), 2.4), 57), (cut(vib, 3.0), 65), (cut(kal, 1.2), 72),
    (cut(load('note-soft_pluck'), 1.6), 60), (cut(load('note-marimba'), 1.2), 72), (cut(load('note-upright_bass'), 1.4), 38),
    (cut(load('kick-soft'), .5), 0), (cut(load('snare-brush'), .3), 0), (cut(load('rim-click'), .3), 0), (cut(band(load('hat-closed'), 3000, 11000), .16), 0), (cut(load('shaker-tick'), .25), 0), (cut(load('conga-muted'), .3), 0),
]


out = []
for x, note in SOUNDS:
    x = x / np.abs(x).max() * .92
    # Instruments and effects of the same strength sound equally loud.
    k = min(1, .17 / np.sqrt((x[:int(.35 * R)] ** 2).mean()))
    out.append((x * k, note))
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
open(OUT + '/sound-credits.txt', 'w', encoding='utf-8').write("""SOUNDS OF RULE IN STYLE

Made from sounds of "earshot" by Leon Lin (https://github.com/Leonxlnx/earshot, MIT licence below), taken from the npm package
@storytype/sounds-earshot 1.6.1, then cut, pitched, filtered and mixed by art/sounds.py. The tunes are our own.

Sounds used: %s

Those made from recordings go back to these, all in the public domain (CC0 1.0 or an explicit dedication):

%s

%s""" % (', '.join(names), '\n'.join(lines), open(SRC + '/LICENSE-EARSHOT.md', encoding='utf-8').read()))
print(len(lines), 'recordings credited')
