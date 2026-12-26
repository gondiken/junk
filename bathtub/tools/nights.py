"""Finds fair nights. A night is fair when only one person (or one set of people) can have left exactly these traces.
nights.py CHAPTER COUNT SEED prints candidates, easiest first, as lines for assets/nights.txt."""
import random, sys, collections, itertools
F = {(0,0):'D',(0,1):'SW',(1,0):'W',(1,1):'LP',(1,2):'K',(2,0):'V',(2,1):'KS',(2,2):'B',(3,0):'P',(3,1):'WD',(3,2):'L',(4,0):'C',(4,1):'LS',(4,2):'BV',(5,1):'KP',(5,2):'B',(6,0):'',(6,1):'D',(6,2):'C',(0,2):''}
NOW = dict(stork=('LK','','long'), ruler=('KPW','','heel'), rosa=('LWV','','heel'), finn=('VCP','n','big'), dot=('CB','ns','small'), otto=('BS','','big'), crumb=('SD','','big'), pickle=('DB','s','small'), bell=('','','bare'))
# Eleven years ago: no Dot; Otto a thin quick boy, Rosa with short hair, Mr. Crumb slim, Mrs. Pickle upright.
THEN = dict(stork=('LK','','long'), ruler=('KPW','','heel'), rosa=('WV','','heel'), finn=('VCP','n','big'), otto=('BV','ns','small'), crumb=('DB','','big'), pickle=('DCW','','heel'))
HOME = {'rosa':(1,0),'bell':(1,2),'finn':(2,0),'stork':(2,2),'ruler':(3,0),'otto':(3,2),'dot':(4,0),'pickle':(4,2),'crumb':(5,2)}
LADDER = [1,2,3,4]
def ok(q, block): return q in F and q not in block and q != (0,2)
def steps(p, ab, block):
    r, c = p
    for q in ((r,c-1),(r,c+1),(r-1,c),(r+1,c)):
        if not ok(q, block): continue
        if q[0] != r:
            if c == 0 and not ('n' in ab and r in LADDER and q[0] in LADDER): continue
            if c == 2 and not ('s' in ab and 1 <= min(r, q[0])): continue
        yield q
def paths(who, t, block, T, mx=11, start=None):
    ab = T[who][1]; out = []; s = start or HOME[who]
    def go(p, seen):
        if p == t: out.append(tuple(seen)); return
        if len(seen) >= mx: return
        for q in steps(p, ab, block):
            if q not in seen: go(q, seen + [q])
    go(s, [s]); return out
def traces(who, path, T, rain, soot):
    h, _, shoe = T[who]; s = set(); wet = 0; dirt = 0
    for a, q in zip(path, path[1:]):
        if a[0] != q[0] and q[1] == 0 and rain: wet, dirt = 2, 0
        if who == 'bell': s.add((q, 'bare'))
        elif wet: s.add((q, shoe + 'wet' + str(wet))); wet -= 1
        elif dirt: s.add((q, shoe + 'soot' + str(dirt))); dirt -= 1
        if q == (6,1) and soot: dirt = 2
        for f in F[q]:
            if f in h: s.add((q, f))
    return frozenset(s)
def table(sus, t, block, T, rain, soot, mx=11):
    d = {}
    for w in sus:
        m = collections.defaultdict(list)
        if T is NOW and HOME[w] == t or HOME[w] == t: d[w] = m; continue
        for p in paths(w, t, block, T, mx): m[traces(w, p, T, rain, soot)].append(p)
        d[w] = m
    return d
def fmt(tr): return ' '.join('%d%d%s' % (q[0], q[1], f) for q, f in sorted(tr))
def show(p): return ''.join('%d%d' % q for q in p)
