"""The papers that kites, creatures, hills and signs are cut from.
papers.jpg: 16 sheets for kites and signs. land<i>.jpg: 4 sheets for each place. Usage: papers.py <assets folder>"""
import sys
from marble import *

CREAM, SOOT = '#f4ead6', '#2b2730'


def flower(s, x, y, r, cols, petals=5):
    """Hatip: rings dropped one in another, then a stick drawn in from the edge between the petals."""
    for i, c in enumerate(cols): s.drop(x, y, r * (1 - i / (len(cols) + .2)) ** .9 * .62, c)
    return s


def garden(base, dust, cols, seed):
    s = battal(base, dust, seed, 14, (.03, .06)); at = [((i + .5 + (j % 2) * .5) / 3 + .012 * (j - 1), (j + .5) / 3) for i in range(3) for j in range(3)]
    for x, y in at: flower(s, x, y, .17, cols)
    for i, (x, y) in enumerate(at): s.petals(x, y, 5 + i % 2, .2, i * 1.7)
    return s


KITES = [
    comb('#c8372d', ['#8d1f24', '#ef7b45', CREAM, '#c8372d', '#5c1420'], 21),                        # 0 the first red
    gelgit('#1d4e57', ['#0f3540', '#5fa39b', CREAM, '#1d4e57', '#d9a441'], 22),                      # 1 the rivals' deep teal
    nest('#e0a030', ['#b9591f', CREAM, '#f2c65c', '#7b3018', '#e0a030'], 23),                        # 2 honey nests
    shawl('#7a2e4d', ['#b5476a', '#f0c9b8', '#4b1a38', CREAM, '#7a2e4d'], 24),                       # 3 plum shawl
    battal('#2f6f4e', ['#1c4a36', '#8fbf7f', CREAM, '#2f6f4e', '#d8d28a'], 25, 40, (.02, .06)),      # 4 green stones
    garden('#f1dcc0', ['#ecd2ae', '#f6e8d2'], ['#5c1420', '#c8372d', '#f3b0a0', CREAM, '#e0a030'], 26),  # 5 red flowers
    comb('#33518f', ['#1d2f5e', '#7fa3cf', CREAM, '#33518f', '#e6c26a'], 27, fine=1 / 28),           # 6 blue comb
    shawl(CREAM, ['#2b2730', '#cfc3ac', CREAM, '#8d8478', '#e7dcc4'], 28, 2),                        # 7 soot on cream
    nest('#d9684f', ['#f6c9a8', '#8e2f3c', CREAM, '#f08f5b', '#5b2140'], 29, 3),                     # 8 coral whirls
    gelgit('#d8b13c', ['#8c6a14', '#f6e7a4', '#3c5a45', CREAM, '#d8b13c'], 30, gap=1 / 10),          # 9 gold and green
    garden('#23324f', ['#1b2740', '#2d4266'], ['#8fb6c9', CREAM, '#e8b04a', '#c8372d', '#f6d9b0'], 31),  # 10 night flowers
    battal('#b8455a', [CREAM, '#e79a9a', '#6e1f3a', '#b8455a', '#f3cfc0'], 32, 60, (.012, .04)),     # 11 rose speckle
    battal('#f6eedd', ['#efe3cb', '#f8f2e4', '#eadcc2'], 33, 20, (.03, .08)),                        # 12 plain cream, for signs
    gelgit('#3a3440', ['#25202b', '#5b5262', '#3a3440', '#8d8290', '#2b2730'], 34),                  # 13 soot
    comb('#c9b48a', ['#a78c5c', '#e7d8b4', '#8a6d40', '#c9b48a', CREAM], 35),                        # 14 bamboo brown
    battal('#ead9b8', ['#d8bd87', '#f2e6cc', '#c9a35a', '#f6eedd'], 36, 50, (.01, .035)),            # 15 gold dust
]


def land(far, mid, near, extra, seed):
    """Far hills, the middle ground, what we stand on, and the creatures of the place."""
    f = battal(far[0], far, seed, 30, (.03, .08)).tines('h', 1 / 8, .2, .04, both=True)
    m = gelgit(mid[0], mid, seed + 1, 1., 1 / 12)
    n = comb(near[0], near, seed + 2)
    e = gelgit(extra[0], extra, seed + 3, 1., 1 / 20, 40, (.02, .04))
    return [f, m, n, e]


LANDS = [
    land(['#dcb8a4', '#c99a88', '#e8cdb9', '#b98a80'], ['#b5563f', '#8f3a2e', '#d98a62', '#edc9a6', '#a04a38'], ['#6a2f2c', '#4a1f22', '#94483a', '#c98560', '#5a2627'], ['#2b3040', '#e9e2d4', '#454e66', '#1c202c', '#5f6d8c'], 50),
    land(['#a9cbc4', '#8bb5ae', '#c6ddd4', '#79a5a2'], ['#3f8583', '#27605f', '#7fb8ae', '#dbe6d3', '#2f706f'], ['#1f4b52', '#133840', '#3b7478', '#86b5a9', '#1a4048'], ['#7b5236', '#5c3a25', '#a87a50', '#d9bb8c', '#6b452c'], 60),
    land(['#d9cf92', '#c2bb78', '#e8dfb0', '#aeb06c'], ['#7f8f45', '#5d6e33', '#b4b765', '#e6dc9c', '#6d7d3a'], ['#4c5a2b', '#36431f', '#74833f', '#b9b66a', '#414e25'], ['#b98a58', '#8f6238', '#dbb688', '#f1ddba', '#a57444'], 70),
    land(['#b7b4cb', '#9d9cb8', '#d0cbd9', '#8a8bab'], ['#6d6f92', '#4f5276', '#9a9bb6', '#dcd6dc', '#5d6084'], ['#3c3f5c', '#2a2c44', '#5f6283', '#9c98ae', '#343650'], ['#e7dfd2', '#c9bca9', '#f5efe4', '#8f8272', '#d8ccba'], 80),
    land(['#e8b08a', '#d99672', '#f2c9a8', '#c98467'], ['#c96f45', '#a5502f', '#e59a68', '#f4d0a4', '#b75f3a'], ['#7f3a26', '#5e2819', '#a9583a', '#d99468', '#6e3120'], ['#dd9245', '#b56a28', '#f0bd78', '#f8e6c4', '#c97d36'], 90),
    land(['#3a4c74', '#2d3c60', '#4c628c', '#263353'], ['#223052', '#18223e', '#354a75', '#6f87a8', '#1c2847'], ['#121a30', '#0b1122', '#22304f', '#4b6184', '#0f1629'], ['#8a7a68', '#5f5144', '#b7a68e', '#e3d8c2', '#746453'], 100),
]


def grid(sheets, across, size):
    rows = [np.concatenate([s.paint(size) for s in sheets[i:i + across]], 1) for i in range(0, len(sheets), across)]
    return np.concatenate(rows, 0)


if __name__ == '__main__':
    o, only = sys.argv[1], sys.argv[2:]
    if 'kites' in only or not only: save(grid(KITES, 4, 512), o + '/papers.jpg', 90)
    if 'lands' in only or not only:
      for i, l in enumerate(LANDS): save(grid(l, 2, 512), o + '/land%d.jpg' % i, 88)
