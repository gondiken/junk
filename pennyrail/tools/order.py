"""Puts the layouts of each world in order of difficulty: python3 tools/order.py <output of ./run.sh Proof> assets/layouts.txt"""
import re, sys

seen = {}
for l in open(sys.argv[1]):
    m = re.match(r'(\d)\.(\d)\s+[\d.]+\s+(\d+)\s+\w+\s+(\d+)\s+([\d.]+)\s+(\d+)', l)
    if m: seen[int(m[1]) - 1, int(m[2]) - 1] = int(m[3]) + 3 * float(m[5]) + int(m[6]) / 5 - int(m[4]) / 4
all_ = [t.strip('\n') for t in open(sys.argv[2]).read().split('\n\n') if t.strip()]
out = []
for w in range(8):
    own = list(range(8))
    # The first two of all are laid by hand and stay.
    keep = own[:2] if w == 0 else []
    own = keep + sorted(own[len(keep):], key=lambda k: seen[w, k] + 1.5 * all_[w * 8 + k].count('\ntrain '))
    for i, k in enumerate(own): out.append(re.sub(r'^\d\.\d', '%d.%d' % (w + 1, i + 1), all_[w * 8 + k]) + '\n')
    print(w + 1, [k + 1 for k in own])
open(sys.argv[2], 'w').write('\n'.join(out))
