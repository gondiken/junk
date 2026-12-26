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


vib, glo, mar, hand = load('note-vibraphone'), load('note-glockenspiel'), load('note-marimba'), load('note-hand_bell')
up = lambda x, s: speed(x, 2 ** (s / 12))
chime = lambda x, notes, gap, *more: mix(*[(up(x, s), .7, i * gap) for i, s in enumerate(notes)], *more)
SOUNDS = [
    (cut(mix((hit(load('tick-metal')), .5, 0), (hit(load('knock-soft')), 1, 0)), .16), 0),                                     # tap
    (cut(mix((hit(load('keys-bunch')), .5, 0), (hit(load('tick-metal')), .8, 0)), .22), 0),                                    # grab
    (cut(speed(hit(load('tick-metal')), 1.5), .07), 0),                                                                    # pick
    (cut(mix((hit(load('chain-rattle')), .7, 0), (up(mar, 12), .5, .02)), .4), 0),                                           # taut
    (cut(mix((hit(load('whip-crack')), .5, 0), (hit(load('chain-rattle')), .8, .02)), .4), 0),                                # snap
    (cut(band(hit(load('step-gravel')), 900, 9000), .10), 0),                                                                # kill
    (cut(speed(hit(load('nail-drop')), .8), .12), 0),                                                                      # lost
    (cut(mix((load('reverse_swell-ring'), .5, 0), (up(vib, 7), .5, .05), (up(vib, 12), .5, .14)), .9, .05), 0),                 # close
    (cut(mix((hit(load('coins-handful')), .55, .03), (up(glo, 0), .6, 0), (up(glo, 4), .6, .05), (up(glo, 7), .6, .10), (up(vib, 12), .5, .15), (hit(load('kick-punch')), .6, 0)), 1.5), 0),   # won
    (cut(hit(load('hammer-nail')), .3), 0),                                                                                # tack
    (cut(hit(load('nail-drop')), .5), 0),                                                                                  # fell
    (cut(mix((hit(load('can-drop')), .7, 0), (up(mar, 7), .5, .04), (up(mar, 12), .5, .12)), .7), 0),                            # tin
    (cut(mix((hit(load('break-rock')), .8, 0), (hit(load('step-gravel')), .6, .1)), .8), 0),                                  # nest
    (cut(mix((load('shine-sweep'), .4, 0), (up(vib, 0), .6, .1), (up(vib, 4), .6, .2), (up(vib, 7), .6, .3), (up(vib, 12), .6, .42)), 2.2, .01), 0),   # cleaned
    (cut(mix((load('gate-metal'), .6, 0), (up(load('note-upright_bass'), -4), .8, .05), (up(load('note-upright_bass'), 2), .5, .2)), 1.3), 0),   # rusted
    (cut(mix((hit(load('metal-drop')), .9, 0), (hit(load('break-crate')), .5, .02), (up(load('note-tubular_bell'), -12), .5, .1)), 2.2), 0),   # broken
    (cut(mix((up(load('note-cowbell'), 0), .7, 0), (up(load('note-cowbell'), 0), .7, .14)), .4), 0),                             # warn
    (cut(speed(hit(load('knock-soft')), .7), .2), 0),                                                                      # no
    (cut(mix((hit(load('lock-key')), .9, 0), (hit(load('lock-latch')), .6, .12)), .5), 0),                                    # key
    (cut(mix((hit(load('anvil-strike')), .4, 0), (load('suck-in'), .7, 0)), .9, .01), 0),                                     # horseshoe
    (cut(load('swish-zing'), .5, .005), 0),                                                                                # needle
    (cut(mix((up(hand, 0), .9, 0), (up(hand, 0), .6, .16), (up(hand, 0), .5, .30)), 1.6), 0),                                    # bell
    (cut(load('jump-spring'), .6, .005), 0),                                                                               # spring
    (cut(mix((hit(load('scissors-snip')), 1, 0), (hit(load('scissors-snip')), .8, .16)), .4), 0),                               # scissors
    (cut(mix((hit(load('lock-latch')), .9, 0), (hit(load('slam-door')), .35, .02)), .5), 0),                                   # lock
    (cut(mix(*[(up(glo, n), .5, t) for n, t in ((0, 0), (4, .12), (7, .24), (12, .36), (7, .54), (12, .66), (16, .66))], *[(up(load('note-marimba'), n), .6, t) for n, t in ((-12, 0), (-5, .24), (-12, .36), (0, .66))], (hit(load('tambourine-hit')), .3, .66)), 2.6), 0),   # win
    (cut(chime(vib, (3, 2, 0, -5), .22, (up(load('note-upright_bass'), -5), .7, .66)), 2.4), 0),                               # loss
    (cut(mix((hit(load('water-drop')), .9, 0), (hit(load('saucepan-hit')), .3, .01)), .8), 0),                                 # drop
    (cut(speed(hit(load('tap-tone')), 1.0), .1), 0),                                                                       # talk
    (cut(load('coins-floor'), .8, .01), 0),                                                                                # pour
    (cut(hit(load('gate-metal')), .9), 0),                                                                                 # gate
    # The band: a kitchen full of things to hit, and a few real instruments.
    (cut(load('note-electric_piano'), 2.4), 60), (cut(load('note-muted_guitar'), .8), None), (cut(load('note-steel_guitar'), 2.0), None), (cut(vib, 2.4), 65), (cut(mar, 1.0), 72), (cut(load('note-pizzicato'), .8), None),
    (cut(load('note-music_box'), 2.0), None), (cut(load('note-round_bass'), 1.0), None), (cut(load('note-upright_bass'), 1.2), 38), (cut(load('note-reed_piano'), 2.0), None),
    (cut(load('kick-punch'), .4), 0), (cut(load('snare-tight'), .28), 0), (cut(load('rim-shot'), .22), 0), (cut(band(load('hat-closed'), 3000, 11000), .14), 0), (cut(load('hat-open'), .35), 0), (cut(load('tambourine-hit'), .22), 0),
    (cut(hit(load('saucepan-hit')), .4), 0), (cut(hit(load('spoon-stir')), .12), 0), (cut(hit(load('pot-clang')), .3), 0), (cut(load('clap-hands'), .3), 0), (cut(hit(load('bottle-clink')), .25), 0),
]


def tuned(x):
    """The note a recording sounds, from its strongest repeating length."""
    y = x[int(.06 * R):int(.36 * R)]; y = y - y.mean(); f = np.fft.rfft(y * np.hanning(len(y)), 1 << 17); p = np.abs(f); hz = np.arange(len(p)) * R / (1 << 17)
    best, most = 0, 0
    for m in np.arange(28, 97, .1):
        k = 440 * 2 ** ((m - 69) / 12); s = sum(p[max(0, int(k * h / hz[1]) - 6):int(k * h / hz[1]) + 7].max() / h ** .5 for h in (1, 2, 3, 4, 5) if k * h < R / 2 - 50)
        if s > most * 1.02: best, most = m, s
    return best


out = []
for x, note in SOUNDS:
    if note is None: m = tuned(x); note = int(round(m)); print('tuned to %.1f' % m); x = speed(x, 2 ** ((note - m) / 12))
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
open(OUT + '/sound-credits.txt', 'w', encoding='utf-8').write("""SOUNDS OF NO NAIL LEFT BEHIND

Made from sounds of "earshot" by Leon Lin (https://github.com/Leonxlnx/earshot, MIT licence below), taken from the npm package
@storytype/sounds-earshot 1.6.1, then cut, pitched, filtered and mixed by art/sounds.py. The tunes are our own.

Sounds used: %s

Those made from recordings go back to these, all in the public domain (CC0 1.0 or an explicit dedication):

%s

%s""" % (', '.join(names), '\n'.join(lines), open(SRC + '/LICENSE-EARSHOT.md', encoding='utf-8').read()))
print(len(lines), 'recordings credited')

who = sorted(set(m.group(1).strip() for l in lines for m in [re.search(r' by ([^()"]+?) \((?:bigsoundbank|kenney|CC0|public)', l)] if m), key=str.lower)
open(OUT + '/credits.txt', 'w', encoding='utf-8').write("""The sounds were made from "earshot" by Leon Lin (MIT licence), cut, pitched and mixed for this game.

The recordings behind them are in the public domain. Thanks to %s.

The tunes are our own.

Lettering: Barlow Semi Condensed by Jeremy Tribby (SIL Open Font License).
""" % ', '.join(who))
