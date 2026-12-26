"""Writes figures for the game. Usage: pack.py people"""
import numpy as np, struct, sys
from concurrent.futures import ProcessPoolExecutor
def blob(s, k=1000):
    """16 bytes a stone."""
    n = len(s); d = np.zeros(n, dtype=[('x', '>i2'), ('y', '>i2'), ('a', '>i2'), ('w', 'u1'), ('h', 'u1'), ('r', 'u1'), ('g', 'u1'), ('b', 'u1'), ('m', 'u1'), ('b1', 'u1'), ('b2', 'u1'), ('wt', 'u1'), ('o', 'u1')])
    d['x'] = np.round(s[:, 0] * k); d['y'] = np.round(s[:, 1] * k); a = (s[:, 2] + np.pi) % (2 * np.pi) - np.pi; d['a'] = np.round(a * 10000)
    d['w'] = np.round(s[:, 3] * 500).clip(1, 255); d['h'] = np.round(s[:, 4] * 500).clip(1, 255)
    for i, k in enumerate('rgb'): d[k] = s[:, 5 + i].clip(0, 255)
    d['m'] = s[:, 8] + 16 * s[:, 13]; d['b1'] = s[:, 9]; d['b2'] = s[:, 10]; d['wt'] = np.round(s[:, 11] * 255); d['o'] = np.round(s[:, 12] * 255); return d.tobytes()
def one(i):
    import cast; from figure import Man
    q = .62 if 1 <= i <= 6 else 1.
    s = Man(cast.ALL[i], q, seed=i + 3).out(); return blob(s), len(s), cast.SIZE[i]
if __name__ == '__main__':
    import cast
    with ProcessPoolExecutor(4) as ex: r = list(ex.map(one, range(len(cast.ALL))))
    with open('../assets/people.bin', 'wb') as f:
        f.write(struct.pack('>i', len(r)))
        for b, n, z in r: f.write(struct.pack('>if', n, z)); f.write(b)
    print(len(r), 'people', sum(x[1] for x in r), 'stones', max(x[1] for x in r))
