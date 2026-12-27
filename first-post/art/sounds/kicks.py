"""Cuts the kicks from recordings of people kicking footballs on grass. Usage: python3 kicks.py folder-with-recordings ../../assets/sounds

The folder holds musita.wav, r_kick.wav, r_pass.wav and r_touch.wav; SOUNDS.txt says where they come from. A real kick is a short
slap of leather and, right with it, a low thud from the air in the ball that is over within a tenth of a second: nothing rings.
"""
import sys
import numpy as np
from scipy.io import wavfile
from scipy.signal import butter, sosfilt, resample_poly

RATE = 44100


def load(path):
    rate, x = wavfile.read(path)
    x = x.astype(float) / 32768
    if x.ndim > 1:
        x = x.mean(1)
    if rate != RATE:
        x = resample_poly(x, RATE, rate)
    # From just before the boot touches the ball.
    e = np.abs(x)
    return x[max(0, int(np.argmax(e > 0.25 * e.max())) - int(0.002 * RATE)):]


def pitch(x, by):
    return np.interp(np.arange(0, len(x) - 1, by), np.arange(len(x)), x)


def band(x, lo=None, hi=None):
    if lo:
        x = sosfilt(butter(2, lo, 'high', fs=RATE, output='sos'), x)
    if hi:
        x = sosfilt(butter(2, hi, 'low', fs=RATE, output='sos'), x)
    return x


def die(x, hold, dec):
    """Full for hold seconds, then falling away; what is left of the room goes with it."""
    t = np.arange(len(x)) / RATE
    return x * np.where(t < hold, 1, np.exp(-(t - hold) / dec))


def mix(secs, *parts):
    o = np.zeros(int(secs * RATE))
    for x, gain in parts:
        x = x / np.abs(x).max()
        n = min(len(o), len(x))
        o[:n] += gain * x[:n]
    return o


def save(path, x, peak):
    x = band(x, 65)
    x = x / np.abs(x).max()
    # A little squeezed, so that a small loudspeaker still gives it some body.
    x = np.tanh(1.5 * x)
    x *= peak / np.abs(x).max()
    n = int(0.01 * RATE)
    x[-n:] *= np.linspace(1, 0, n)
    wavfile.write(path, RATE, np.round(x * 32767).astype(np.int16))


def main(src, out):
    thud, kick, tap, touch = (load(f'{src}/{n}.wav') for n in ('musita', 'r_kick', 'r_pass', 'r_touch'))
    thud = die(thud, 0.05, 0.03)
    for name, a, b in (('shot', 1.0, 1.0), ('shot_b', 0.95, 1.07)):
        save(f'{out}/{name}.wav', mix(0.32, (pitch(thud, 0.80 * b), 1.0), (die(pitch(kick, a), 0.035, 0.05), 0.75), (die(band(pitch(tap, a), 300), 0.02, 0.03), 0.25)), 0.95)
    for name, a, b in (('kick', 1.0, 1.0), ('kick_b', 1.06, 0.93)):
        save(f'{out}/{name}.wav', mix(0.24, (pitch(thud, 1.05 * b), 0.70), (die(pitch(tap, a), 0.03, 0.035), 0.70), (die(band(pitch(kick, a), 1500), 0.01, 0.015), 0.15)), 0.80)
    save(f'{out}/kick_c.wav', mix(0.18, (die(pitch(touch, 1.0), 0.025, 0.03), 0.8), (pitch(thud, 1.35), 0.35)), 0.70)


if __name__ == '__main__':
    main(sys.argv[1], sys.argv[2])
