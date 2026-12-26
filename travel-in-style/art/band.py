"""Adds the road band to assets/sounds.bin, after the 49 sounds of sounds.py: drums, slap bass, brass and the like, single notes of the sound font
FluidR3 GM (MIT licence). Usage: band.py <FluidR3_GM.sf2> <assets folder>. Can be run again at any time."""
import struct
import subprocess
import sys
import tempfile
import numpy as np

R, FONT, OUT, KEEP = 32000, sys.argv[1], sys.argv[2], 49


def note(program, midi, hold, tail=.3, loud=110, drums=False, stop=None):
    def var(n):
        b = [n & 127]
        while n > 127: n >>= 7; b.insert(0, n & 127 | 128)
        return bytes(b)
    c = 9 if drums else 0
    t = bytes([0, 0xc0 | c, program, 0, 0x90 | c, midi, loud]) + var(int(hold * 960)) + bytes([0x80 | c, midi, 0]) + var(int(tail * 960)) + b'\xff\x2f\x00'
    d = tempfile.mkdtemp()
    open(d + '/a.mid', 'wb').write(b'MThd\x00\x00\x00\x06\x00\x00\x00\x01\x01\xe0MTrk' + struct.pack('>I', len(t)) + t)
    subprocess.run(['fluidsynth', '-ni', '-R', '0', '-C', '0', '-g', '1', '-r', str(R), '-F', d + '/a.wav', FONT, d + '/a.mid'], capture_output=True, check=True)
    b = open(d + '/a.wav', 'rb').read(); x = np.frombuffer(b[b.index(b'data') + 8:], '<i2').astype(float).reshape(-1, 2).mean(1)
    i = int(np.argmax(np.abs(x) > np.abs(x).max() * .02)); x = x[max(0, i - 30):][:int((hold + tail) * R)].copy()
    f = int(len(x) * .35); x[-f:] *= np.cos(np.linspace(0, np.pi / 2, f)) ** 1.5; x[:30] *= np.linspace(0, 1, 30)
    return x / np.abs(x).max()


def drum(kit, n, secs, loud=118): return note(kit, n, secs, .02, loud, True)
def add(*p):
    o = np.zeros(max(int(at * R) + len(x) for x, _, at in p))
    for x, k, at in p: i = int(at * R); o[i:i + len(x)] += k * x
    return o / np.abs(o).max()
def bend(x, k): p = np.cumsum(k(np.linspace(0, 1, len(x)))); p = p[p < len(x) - 1]; return np.interp(p, np.arange(len(x)), x)


whee = add((bend(note(48, 67, 1.0, .5), lambda u: .75 + 1.0 * u ** 1.4), 1, 0), (bend(note(56, 67, .9, .3), lambda u: .75 + 1.0 * u ** 1.4), .5, 0))
bump = add((drum(16, 41, .35), 1, 0), (drum(16, 36, .3), .8, 0), (drum(0, 54, .2), .18, .02), (drum(0, 37, .1), .3, .01))
SOUNDS = [(note(*b), b[1]) for b in ((36, 40, .6, .15), (7, 60, .5, .2), (61, 65, .6, .15), (17, 65, 1.2, .2), (66, 62, .8, .2), (56, 67, .8, .2), (48, 67, 1.6, .5), (28, 57, .22, .08))]
SOUNDS += [(x, 0) for x in (drum(16, 36, .30), drum(16, 38, .30), drum(24, 39, .28), drum(8, 42, .10), drum(8, 46, .38), drum(0, 54, .22), drum(8, 49, 1.6), drum(16, 47, .4), drum(0, 63, .3), drum(0, 56, .2), bump, whee[:int(1.2 * R)])]

b = open(OUT + '/sounds.bin', 'rb').read(); n = struct.unpack('<i', b[:4])[0]; at = 4 + 8 * n; old = []
for i in range(n):
    l, m = struct.unpack('<ii', b[4 + 8 * i:12 + 8 * i])
    if i < KEEP: old.append((l, m, b[at:at + 2 * l]))
    at += 2 * l
new = [(len(x), m, (x / np.abs(x).max() * .92 * 32767).astype('<i2').tobytes()) for x, m in SOUNDS]
al = old + new
open(OUT + '/sounds.bin', 'wb').write(struct.pack('<i', len(al)) + b''.join(struct.pack('<ii', l, m) for l, m, _ in al) + b''.join(q for _, _, q in al))
print(len(al), 'sounds')
