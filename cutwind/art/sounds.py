"""Cuts the recordings into assets/sounds.bin. Usage: sounds.py <folder of earshot's mp3 files> <assets folder>
File: count, then for each sound its samples and its note (0 if none); then all 16-bit samples at 32 kHz, little-endian."""
import subprocess, sys, struct
import numpy as np
from scipy.signal import butter, sosfiltfilt

R, SRC, OUT = 32000, sys.argv[1], sys.argv[2]


def load(n):
    b = subprocess.run(['ffmpeg', '-v', 'error', '-i', '%s/%s.mp3' % (SRC, n), '-ac', '1', '-ar', str(R), '-f', 'f32le', '-'], capture_output=True, check=True).stdout
    return np.frombuffer(b, np.float32).astype(float)


def band(x, lo=None, hi=None):
    if lo: x = sosfiltfilt(butter(2, lo, 'high', fs=R, output='sos'), x)
    if hi: x = sosfiltfilt(butter(2, hi, 'low', fs=R, output='sos'), x)
    return x


def speed(x, k): return np.interp(np.arange(0, len(x) - 1, k), np.arange(len(x)), x)


def hit(x, back=.008):
    """From just before the loudest stroke."""
    e = np.convolve(np.abs(x), np.ones(160) / 160, 'same'); i = int(np.argmax(e)); top = e[i]
    while i > 0 and e[i] > .15 * top: i -= 1
    return x[max(0, i - int(back * R)):]


def cut(x, secs, attack=.003, fade=.5):
    x = x[:int(secs * R)].copy(); a = int(attack * R); f = int(len(x) * fade)
    x[:a] *= np.linspace(0, 1, a); x[-f:] *= np.cos(np.linspace(0, np.pi / 2, f)) ** 1.5
    return x


def mix(*p):
    o = np.zeros(max(int(at * R) + len(x) for x, _, at in p))
    for x, k, at in p: i = int(at * R); o[i:i + len(x)] += k * x / np.abs(x).max()
    return o


zipper = band(load('zip_tie-pull'), 500, 9000); peel = band(load('tape-peel'), 400, 7000); crack = hit(load('whip-crack'), .02)
# A steel string, tuned up from A to D.
string = speed(load('note-steel_guitar'), 2 ** (5 / 12)); paper = load('paper-page'); crumple = load('paper-crumple')
SOUNDS = [
    (cut(band(mix((hit(load('whoosh-rope'), .1), 1, 0), (hit(load('swipe-paper'), .06), .5, .03)), 150, 7000), .5, .03), 0),        # dart
    (cut(band(hit(load('cloth-flag'), .02), 180, 6000), .22, .006), 0),                                                                    # flutter
    (cut(mix((zipper[int(.12 * R):int(.27 * R)], 1, 0), (peel[int(.36 * R):int(.5 * R)], .55, 0), (cut(speed(string, 2.4), .14), .30, 0)), .15, .004), 0),  # saw
    (cut(mix((crack, 1, 0), (speed(string, .5), .8, .015), (hit(load('paper-tear')), .4, .05)), 1.3), 0),                                    # snap
    (cut(mix((crack, .55, 0), (speed(string, 1.33), .9, .005)), .7), 0),                                                                     # strand
    (cut(mix((hit(load('bag-drop')), 1, 0), (hit(crumple), .5, .02)), .5), 0),                                                             # bump
    (cut(hit(load('paper-card')), .16), 0),                                                                                              # tap
    (cut(hit(load('page-turn'), .12), .7, .02), 0),                                                                                      # paper
    (cut(load('stamp-press'), .34), 0),                                                                                                  # press
    (cut(band(load('crowd-cheer')[int(2.2 * R):], 200, 6500), 2.2, .25, .6), 0),                                                           # cheer
    (cut(mix((cut(speed(string, 3.0), .2), 1, 0), (zipper[int(.15 * R):int(.2 * R)], .4, 0)), .2), 0),                                       # cross
    (cut(mix((hit(load('whoosh-cloth'), .2), .8, 0), (hit(load('cloth-flag')), .5, .15)), .75, .05), 0),                                   # launch
    (cut(hit(load('flick-paper')), .3), 0),                                                                                              # wear
    (cut(load('bicycle-freewheel'), .4), 0),                                                                                             # reel
    # The band.
    (cut(load('note-electric_piano'), 3.4), 60), (cut(load('note-felt_piano'), 2.4), 72), (cut(load('note-vibraphone'), 3.0), 65), (cut(load('note-kalimba'), 1.2), 72),
    (cut(load('note-steel_guitar'), 2.4), 57), (cut(load('note-round_bass'), 1.15), 28), (cut(load('kick-soft'), .5), 0), (cut(load('snare-brush'), .3), 0),
    (cut(load('rim-click'), .3), 0), (cut(band(load('hat-closed'), 3000, 11000), .16), 0), (cut(load('shaker-tick'), .25), 0), (cut(load('clap-hands'), .26), 0),
    # Heard now and then: robin, goose, crow, goat, cricket's few strokes, owl.
    (cut(band(load('chirp-robin'), 900), 2.0, .02), 0), (cut(load('geese-honk'), 2.4, .02), 0), (cut(load('crow-caw'), 1.4, .02), 0), (cut(load('goat-bleat'), .98, .02), 0), (cut(load('owl-hoot'), 1.1, .02), 0),
]
head, body = struct.pack('<i', len(SOUNDS)), b''
for x, note in SOUNDS:
    x = x / np.abs(x).max() * .92
    head += struct.pack('<ii', len(x), note); body += (x * 32767).astype('<i2').tobytes()
open(OUT + '/sounds.bin', 'wb').write(head + body); print(len(head + body))
