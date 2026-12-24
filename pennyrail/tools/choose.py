"""Picks the layouts of the game from what Generate made: python3 tools/choose.py <folder of generated files> assets/layouts.txt"""
import re, sys, glob, os

# The first two are laid by hand: one train and one disc, then two trains that need the same disc turned between them.
HAND = ['''x 4 7
..4a..4#
..5 ..5 
..3 es9 
....5 ..
....5 ..
....5 ..
....1#..
set 2 2
train a 1 2 2 4 n
''', '''x 5 8
4a......4b
5 ......5 
3 a esa 9 
....5 ....
6 a 9 ....
5 ........
3 a a a c 
........1#
set 2 2
train a 1 2 0 5 n
train b 1 2 3 6 w
''']


def read(f):
    out = []
    for t in open(f).read().split('## ')[1:]:
        if t.count('\n') < 6: continue
        head, body = t.split('\n', 1)
        v = {k: float(x) for k, x in re.findall(r'(\w+)=([\d.]+)', head)}
        rows = body.strip('\n').split('\n')
        v['text'] = '\n'.join(r for r in rows if r) + '\n'
        v['w'], v['h'] = map(int, rows[0].split()[1:3])
        v['trains'] = v['text'].count('train ')
        v['effort'] = v['choices'] + v['taps'] + 3 * min(v['wound'], 8) + 2 * v['trains'] - v['luck'] / 2
        v['cells'] = [c for r in rows[1:1 + v['h']] for c in re.findall('..', r)]
        out.append(v)
    return out


# The endless boards by their place in the files of Generate, picked from the measures of `./run.sh Proof boards <file>`: always going
# the shortest way must end soon, thinking ahead must get far. The fifth was made later and put in by hand.
ENDLESS = [34, 10, 7, 9, 6, 6, 4, 2]
# Layouts that look fine in numbers but where an unsteady player got stuck, one per line: the train lines of the layout.
BAN = set(open(os.path.join(os.path.dirname(__file__), 'unfair.txt')).read().split('\n'))


def tag(v):
    return ' '.join(re.sub(r'\W', '', r) for r in v['text'].split('\n') if r.startswith('train')) + ' ' + re.sub(r'\W', '', v['text'].split('train')[0])


def kinds(v):
    """How many of the game's ideas a layout holds."""
    c = v['cells']
    return sum([any(x[1] == '+' for x in c), any(x[1] in '|-' for x in c), 'link ' in v['text'], '\nwagon ' in v['text'], any(x[1] in 'NESW' for x in c),
                bool(re.search(r'train \w \d 3', v['text']))])


def good(v):
    if tag(v) in BAN: return False
    c = v['cells']
    w, h = v['w'], v['h']
    full = [x[0] != '.' for x in c]
    if v['time'] > 45 or v['lost'] > 3: return False
    if v['discs'] > v['trains'] * 2 + 3: return False
    # The picture should fill its tray: no empty edge rows or columns.
    if not any(full[:w]) or not any(full[-w:]) or not any(full[::w]) or not any(full[w - 1::w]): return False
    k = sum(full) / (w * h)
    return .38 < k < .78


def main(src, dst):
    pool = {os.path.basename(f)[:-4]: [v for v in read(f) if good(v)] for f in glob.glob(src + '/w*.txt') if os.path.getsize(f)}
    for n in sorted(pool):
        e = sorted(v['effort'] for v in pool[n])
        if e: print(n, len(e), [round(e[int(q * (len(e) - 1))]) for q in (0, .1, .25, .5, .75, .9, 1)])
    # For each world its levels as pool and wished effort.
    plan = [
        [(0, 0), (1, 0), ('w1a', 8), ('w1b', 11), ('w1b', 13), ('w1c', 16), ('w1c', 19), ('w1c', 22)],
        [('w2a', 11), ('w2a', 14), ('w2b', 17), ('w2b', 20), ('w2b', 22), ('w2b', 25), ('w2c', 26), ('w2c', 29)],
        [('w3a', 17), ('w3a', 20), ('w3a', 23), ('w3a', 25), ('w3b', 27), ('w3b', 29), ('w3c', 30), ('w3c', 32)],
        [('w4a', 18), ('w4a', 21), ('w4a', 24), ('w4b', 26), ('w4b', 28), ('w4c', 30), ('w4c', 32), ('w4d', 35)],
        [('w5a', 13), ('w5a', 18), ('w5b', 22), ('w5b', 26), ('w5b', 29), ('w5b', 31), ('w5c', 33), ('w5c', 36)],
        [('w6a', 18), ('w6a', 22), ('w6b', 25), ('w6b', 28), ('w6b', 31), ('w6c', 33), ('w6c', 35), ('w6c', 38)],
        [('w7a', 20), ('w7a', 24), ('w7a', 27), ('w7b', 30), ('w7b', 33), ('w7b', 36), ('w7d', 38), ('w7d', 41)],
        [('w8c', 36), ('w8a', 40), ('w8c', 42), ('w8c', 45), ('w8b', 47), ('w8c', 49), ('w8a', 52), ('w8c', 55)]]
    used, out, rows = set(), [], []
    for w, levels in enumerate(plan):
        for l, (n, want) in enumerate(levels):
            if n in (0, 1):
                out.append(HAND[n].replace('x ', '1.%d ' % (l + 1), 1) + 'world 0\n')
                continue
            best, cost = None, 1e9
            for v in pool.get(n, []):
                if v['text'] in used or w == 7 and kinds(v) < 3: continue
                near = [o for o in rows[-6:]]
                same = max([sum(a[0] == b[0] for a, b in zip(v['cells'], o['cells'])) / len(v['cells']) for o in near if (o['w'], o['h']) == (v['w'], v['h'])] or [0])
                k = abs(v['effort'] - want) + 5 * max(0, same - .45) + .25 * abs(v['discs'] - v['trains'] * 1.7) + .03 * abs(v['time'] - 22)
                if k < cost: best, cost = v, k
            used.add(best['text'])
            rows.append(best)
            print(w + 1, l + 1, n, 'want', want, 'got', best['effort'], {k: best[k] for k in ('time', 'choices', 'taps', 'wound', 'luck', 'discs', 'trains')})
            out.append(best['text'].replace('x ', '%d.%d ' % (w + 1, l + 1), 1) + 'world %d\n' % w)
    open(dst, 'w').write('\n'.join(out))
    # The endless boards: where foresight gets far and going the shortest way does not.
    out = []
    for w in range(8):
        head, body = open(f'{src}/end/e{w}.txt').read().split('## ')[ENDLESS[w]].split('\n', 1)
        out.append('\n'.join(r for r in body.split('\n') if r) + '\nworld %d\n' % w)
    open(os.path.join(os.path.dirname(dst), 'endless.txt'), 'w').write('\n'.join(out))


main(sys.argv[1], sys.argv[2])
