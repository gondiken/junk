"""Chooses the nights of the story, chapter by chapter, and writes assets/nights.txt: compose.py OUT. The same seed always gives the same nights."""
import random, sys, collections, itertools
from nights import *
THINGS = {(0,0):'hat horn mirror umbrella saw globe suitcase', (0,1):'rope broom bucket', (1,0):'can hose teapot jar flute', (1,1):'umbrella stick broom', (1,2):'pillow metronome spoon alarm', (2,0):'net accordion rope boot barrel', (2,1):'bell candlestick book',
    (2,2):'wheel raincoat stick scarf', (3,0):'chess sewing mirror book globe', (3,1):'broom umbrella candlestick flute', (3,2):'dumbbell trumpet tyre drum', (4,0):'pram trumpet wheel skates drum', (4,1):'pram boot skates', (4,2):'horn sewing teapot jar scarf', (5,1):'bell raincoat umbrella key suitcase',
    (5,2):'pin tray bellows funnel pan colander', (6,0):'bucket saw bellows', (6,1):'pipe barrel fan', (6,2):'washboard pegs kettle bottle funnel'}
# What each says when caught, in the order in which they are caught. Nobody says why, until the end.
SAYS = dict(
    dot=['Don’t tell him!', 'Is he awake? No? Good.', 'I can keep a secret. Can you?', 'He still walks at night, you know.', 'I counted. We need three more.', 'It is nearly singing!'],
    stork=['Please. Not a word to him.', 'I never lose a thing. I only move it.', 'One long letter I never forgot.', 'It has to go up. All the way up.', 'I am too tall for secrets.', 'Do you hear it hum?'],
    otto=['Shh! He must not know.', 'It is for something heavy. No, light!', 'I once climbed that ladder. Long ago.', 'Strong arms, soft feet. I try!', 'We pull it up on ropes.', 'I miss sleeping.'],
    ruler=['I will put it to good use.', 'Everything has its place. Even this.', 'Nobody sleeps here. Have you noticed?', 'It is not stealing. It is tidying.', 'I once wrote something. I wonder…', 'It must be exactly in tune.'],
    rosa=['Oh! You did not see me.', 'It needs a new voice, that is all.', 'I sang to it. It almost sang back.', 'He used to smile, you know.', 'Ask me again in spring.', 'Eleven years without a song!'],
    finn=['Aye. You caught me. Not a word!', 'She will need air. Plenty of air.', 'We all sail in the same ship here.', 'I hear music in the wind. Don’t you?', 'Every ship needs a bell.', 'Up to the crow’s nest with it!'],
    crumb=['I bake at night. Who can sleep?', 'It must breathe, like good dough.', 'Take a bun. Forget my face.', 'He never comes for bread any more.', 'Almost done. It only needs to rise.', 'You are too clever for a porter.'],
    pickle=['I am an old lady. I forget things.', 'My eyes are bad. My ears are not.', 'The pipes, dear. Listen to the pipes.', 'I had a dog once. How he barked!', 'We are all so tired, dear.', 'Soon, dear. Soon.'])
OLD = dict(finn=['He plays so well! I brought a present.', 'Best music on the seven seas.'], otto=['I always listen on the stairs.', 'I only wanted to hear the next song.'], rosa=['I sing along every night.', 'A flower for each song.'], crumb=['Fresh rolls for the music man.', 'I bake to his waltzes.'],
    ruler=['The music is lovely. But that dog!', 'That dog barks all night long.'], pickle=['My dog loves the high notes.', 'He only barks at the moon, dear.'], stork=['Post must always arrive.', 'I never bring a letter to the wrong door.'])

def solve1(sus, t, block, T, rain, soot, mx=11): return table(sus, t, block, T, rain, soot, mx)
def lone(tr, sus, T): return sum(1 for f in {f for _, f in tr} if sum((f in T[v][0]) if len(f) == 1 else f.startswith(T[v][2]) for v in sus) == 1)
def decoys(tr, sus, w, d):
    """People who could have left everything that was found, if one forgets to look at what was not touched."""
    return sum(1 for v in sus if v != w and any(tr < k for k in d[v]))
class Composer:
    def __init__(s, seed): s.R = random.Random(seed); s.used = set(); s.old = set(); s.caught = collections.Counter(); s.last = []; s.targets = []; s.said = collections.Counter(); s.lines = []
    def thing(s, t, extra=()):
        o = [x for x in THINGS[t].split() if x not in s.used and x not in extra]; o = [x for x in o if x not in s.old] or o; return s.R.choice(o) if o else None
    def one(s, chapter, sus_n, n, rain=False, soot=False, blocks=0, dec=0, T=NOW, pool=None, need=None, only=None, target=None, ask='', plen=3, maxlone=9, feet=False):
        best = None
        for turn in range(24000):
            if turn and turn % 6000 == 0: dec -= 1; maxlone += 1; n = (n[0] - turn // 12000, n[1])
            pl = pool or [w for w in T if w != 'bell']; w = only or s.R.choice(pl)
            if not only and (w in s.last[-2:] or s.caught[w] > min(s.caught[v] for v in pl) + 1): continue
            sus = [w] + s.R.sample([v for v in pl if v != w], min(sus_n, len(pl)) - 1); t = target or s.R.choice([q for q in THINGS])
            if t in s.targets[-3:] and not target or HOME[w] == t: continue
            th = s.thing(t)
            if not th: continue
            bl = [(5,0)] + s.R.sample([q for q in F if q[1] == 1 and q != t], blocks); d = {v: collections.defaultdict(list) for v in sus}
            for v in sus:
                if HOME[v] != t:
                    for p in paths(v, t, bl, T, 9): d[v][traces(v, p, T, rain, soot)].append(p)
            if not d[w]: continue
            tr = s.R.choice(sorted(d[w], key=lambda k: sorted(map(str, k)))); ps = d[w][tr]
            if not n[0] <= len(tr) <= n[1] or len(ps) > 1 and blocks + chapter > 1 or min(map(len, ps)) < plen or any(tr in d[v] for v in sus if v != w): continue
            if blocks and any(len(p) <= len(min(ps, key=len)) for p in paths(w, t, [(5,0)], T, 9) if traces(w, p, T, rain, soot) == tr and tuple(p) not in map(tuple, ps)): pass
            if chapter == 1 and any(a[0] != b[0] and a[1] != 1 for a, b in zip(ps[0], ps[0][1:])): continue
            if feet and not any(len(f) > 1 for _, f in tr): continue
            if need and need not in {f for _, f in tr}: continue
            if decoys(tr, sus, w, d) < dec or lone(tr, sus, T) > maxlone: continue
            best = (w, t, th, min(ps, key=len), sus, bl[1:]); break
        if not best: raise SystemExit('no night for %s' % ((chapter, sus_n, n),))
        w, t, th, p, sus, bl = best; s.used.add(th); s.caught[w] += 1; s.last.append(w); s.targets.append(t)
        k = SAYS if T is NOW else OLD; line = k[w][min(s.said[w, T is NOW], len(k[w]) - 1)]; s.said[w, T is NOW] += 1; s.R.shuffle(sus)
        s.put(chapter, 'find', [(th, t)], [(w, p)], sus, bl, rain, soot, T is THEN, False, line + (' ~ ' + ask if ask else ''))
    def two(s, chapter, sus_n, n, rain=False, soot=False, blocks=0, T=NOW, pool=None, need=None, bell=False, dec=False):
        slack = 1
        for turn in range(40000):
            if turn == 15000: slack = 2
            if turn == 25000: slack = 3; n = (n[0] - 1, n[1] + 1)
            pl = pool or [w for w in T if w != 'bell']; sus = s.R.sample(pl, min(sus_n, len(pl))); w, v = s.R.sample(sus, 2)
            if s.caught[w] > min(s.caught.values()) + slack or s.caught[v] > min(s.caught.values()) + slack or w in s.last[-1:] or v in s.last[-1:]: continue
            t1, t2 = s.R.sample([q for q in THINGS], 2)
            if t1 in s.targets[-3:] or t2 in s.targets[-3:]: continue
            a, b = s.thing(t1), None
            if a: b = s.thing(t2, (a,))
            if not b: continue
            bl = [(5,0)] + s.R.sample([q for q in F if q[1] == 1 and q not in (t1, t2)], blocks); A, B = (table(sus, t, bl, T, rain, soot, 8) for t in (t1, t2))
            if not A[w] or not B[v]: continue
            x, y = (s.R.choice(sorted(m, key=lambda k: sorted(map(str, k)))) for m in (A[w], B[v])); u = x | y
            if not n[0] <= len(u) <= n[1] or len(x) < 2 or len(y) < 2 or min(map(len, A[w][x])) < 3 or min(map(len, B[v][y])) < 3: continue
            if need and need not in {f for _, f in u}: continue
            sol = [(p, q, i, j) for p in sus for q in sus if p != q for i in A[p] if i <= u for j in B[q] if j <= u and i | j == u]
            if {(p, q) for p, q, _, _ in sol} != {(w, v)}: continue
            if dec and len({f[0] for _, f in x} & {f[0] for _, f in y}) == 0: continue
            break
        else: raise SystemExit('no double for %s' % ((chapter, n),))
        for w_, t_, th in ((w, t1, a), (v, t2, b)): s.used.add(th); s.caught[w_] += 1; s.last.append(w_); s.targets.append(t_)
        s.said[v, True] += 0; line = SAYS[w][min(s.said[w, True], 5)]; s.said[w, True] += 1
        s.put(chapter, 'find', [(a, t1), (b, t2)], [(w, min(A[w][x], key=len)), (v, min(B[v][y], key=len))], sus, bl[1:], rain, soot, False, False, line)
    def bell(s, chapter, others, n, smoke=0, rain=False, soot=False, blocks=0, bmin=4):
        """Mr. Bell walks in his sleep, last of all, and puts out the lanterns he passes."""
        ppl = [w for w in NOW if w != 'bell']
        for turn in range(40000):
            if turn == 20000: n = (n[0] - 2, n[1] + 1)
            low = min(s.caught[v] for v in ppl); ws = s.R.sample(ppl, others); ts = s.R.sample([q for q in THINGS], others + 1)
            if any(s.caught[w] > low + 1 + turn // 8000 or w in s.last[-1:] for w in ws) or any(t in s.targets[-2:] for t in ts) or ts[-1] == (1, 2): continue
            th = []
            for t in ts: th.append(s.thing(t, th))
            if None in th: continue
            bl = [(5,0)] + s.R.sample([q for q in F if q[1] == 1 and q not in ts], blocks); bp = [p for p in paths('bell', ts[-1], bl, NOW, 8) if len(p) >= bmin]
            if not bp: continue
            bp = s.R.choice(bp); tabs = [table(ppl, t, bl, NOW, rain, soot, 8) for t in ts]; xs = []
            for w, tab in zip(ws, tabs):
                if not tab[w]: break
                xs.append(s.R.choice(sorted(tab[w], key=lambda k: sorted(map(str, k)))))
            if len(xs) < others or any(len(x) < 1 or min(map(len, tab[w][x])) < 3 for x, w, tab in zip(xs, ws, tabs)): continue
            def out(u, b): return frozenset((q, 'smoke') if f == 'D' and q in b[1:] else (q, f) for q, f in u) | {(q, 'bare') for q in b[1:]}
            u = out(frozenset().union(*xs), bp)
            if not n[0] <= len(u) <= n[1] or sum(f == 'smoke' for _, f in u) < smoke: continue
            # Everybody who could have done it, whichever thing Mr. Bell carried.
            sols = set(); bare = {q for q, f in u if f == 'bare'}
            for i, t in enumerate(ts):
                for b in paths('bell', t, bl, NOW, 9):
                    if set(b[1:]) != bare: continue
                    rest = [k for k in range(len(ts)) if k != i]; goal = frozenset(x for x in u if x[1] != 'bare'); T_ = [table(ppl, ts[k], bl, NOW, rain, soot, 8) for k in rest]
                    c = [[(w, out(k, b) - {(q, 'bare') for q in b[1:]}) for w in ppl for k in t_[w]] for t_ in T_]; c = [{x for x in l if x[1] <= goal} for l in c]
                    for combo in itertools.product(*c):
                        if len({w for w, _ in combo}) == len(combo) and frozenset().union(*[k for _, k in combo]) == goal: sols.add((i,) + tuple(w for w, _ in combo))
            if sols != {(others,) + tuple(ws)}: continue
            break
        else: raise SystemExit('no bell night %s' % ((others, n, dict(s.caught), s.last[-3:]),))
        for w, t, x in zip(ws + ['bell'], ts, th): s.used.add(x); s.targets.append(t); s.last.append(w); s.caught[w] += w != 'bell'
        line = 'Zzz… play… zzz…'
        if ws: line = SAYS[ws[0]][min(s.said[ws[0], True], 5)]; s.said[ws[0], True] += 1
        s.put(chapter, 'find', list(zip(th, ts)), [(w, min(tab[w][x], key=len)) for w, x, tab in zip(ws, xs, tabs)] + [('bell', bp)], ppl + ['bell'], bl[1:], rain, soot, False, True, line)
    def quiet(s, chapter, things, bl, rain=False, soot=False, gone=(), want=(2, 4), sus=None):
        """Hand the things on to the attic without a trace."""
        keep = dict(F)
        for g in gone: q = (int(g[0]), int(g[1])); F[q] = F[q].replace(g[2], '')
        ppl = sus or [w for w in NOW if w != 'bell']; blk = [(5,0)] + bl; go = collections.defaultdict(dict)
        import nights; was = nights.ok; nights.ok = lambda q, b: q in F and q not in b
        for w in ppl:
            def dfs(seen):
                if traces(w, seen, NOW, rain, soot): return
                for i, a in enumerate(seen[:-1]): go[a, seen[-1]].setdefault(w, tuple(seen))
                if len(seen) < 9:
                    for q in steps(seen[-1], NOW[w][1], blk):
                        if q not in seen: dfs(seen + [q])
            dfs([HOME[w]])
        nights.ok = was
        def best(k, used):
            if k == len(things): return []
            q = collections.deque([(things[k][1], used, [])]); seen = {(things[k][1], used)}; top = None
            while q:
                a, u, w = q.popleft()
                if top is not None and len(w) >= top[0]: continue
                if a == (0, 2):
                    r = best(k + 1, u)
                    if r is not None and (top is None or len(w) + len(r) < top[0]): top = (len(w) + len(r), w + r)
                    continue
                for (x, b), d in go.items():
                    if x == a and b != a:
                        for v, p in d.items():
                            if v not in u and (b, u | {v}) not in seen: seen.add((b, u | {v})); q.append((b, u | {v}, w + [(v, p)]))
            return top[1] if top else None
        r = best(0, frozenset()); F.clear(); F.update(keep)
        if not r or not want[0] <= len(r) <= want[1]: return None
        # Written so that each path is a walk from bed, through where the thing lies, to where it is put down.
        return r
    def put(s, chapter, kind, things, walks, sus, bl, rain, soot, past, sleeper, line):
        flags = ' '.join(k for k, v in (('rain', rain), ('soot', soot), ('past', past), ('sleeper', sleeper)) if v)
        s.lines.append('%d %s | %s | %s | %s | %s | %s | %s' % (chapter, kind, ' '.join('%s@%d%d' % ((x,) + t) for x, t in things), ' '.join('%s:%s' % (w, show(p)) for w, p in walks), ' '.join(sus), ' '.join('%d%d' % q for q in bl), flags, line))

def bathtub():
    """The way of the dripping tub through eight rooms: everybody leaves wet prints, and only one order of eight people explains all that is found. As few habits as possible show, so that what is missing has to be read too."""
    ppl = ['rosa','finn','stork','ruler','otto','dot','pickle','crumb']; st = [(2,2),(3,2),(3,1),(3,0),(2,0),(2,1),(1,1),(0,1)]; c = collections.defaultdict(list)
    for p in itertools.permutations(ppl): c[tuple((NOW[w][2], ''.join(f for f in F[q] if f in NOW[w][0])) for q, w in zip(st, p))].append(p)
    one = [k for k, v in c.items() if len(v) == 1]; print('tub', len(one)); best = min(one, key=lambda k: (any(HOME[w] == q for q, w in zip(st, c[k][0])), abs(sum(map(lambda x: len(x[1]), k)) - 4), k)); return st, c[best][0]
if __name__ == '__main__':
    c = Composer(int(sys.argv[2]) if len(sys.argv) > 2 else 5); four = ['dot', 'otto', 'stork', 'crumb']; six = four + ['rosa', 'ruler']; L = c.lines
    L += ['1 find | umbrella@42 | dot:404142 | dot | | | Don’t tell him!']; c.used.add('umbrella'); c.caught['dot'] += 1; c.last.append('dot'); c.targets.append((4,2)); c.said['dot', True] = 1
    c.old = {'metronome', 'kite', 'candlestick', 'horn', 'dumbbell', 'wheel', 'sewing', 'can'}
    c.one(1, 2, (1, 2), pool=['otto', 'stork'], plen=4)
    c.one(1, 3, (2, 2), pool=four)
    c.one(1, 4, (2, 3), pool=four + ['ruler'], blocks=1)
    c.one(1, 4, (2, 3), pool=six, blocks=1, dec=1)
    c.one(1, 5, (3, 4), pool=six, blocks=1, dec=1)
    c.one(1, 6, (3, 4), pool=six, blocks=1, dec=1, maxlone=1)
    # Rain on the ladder, soot in the cellar, the lift for food.
    c.one(2, 5, (2, 5), rain=True, blocks=1, only='finn', feet=True)
    c.one(2, 6, (2, 5), soot=True, only='pickle', feet=True)
    c.one(2, 8, (3, 5), rain=True, blocks=1, feet=True, only='dot')
    c.one(2, 8, (3, 6), soot=True, blocks=1, feet=True, dec=0, maxlone=1)
    c.one(2, 8, (3, 5), blocks=2, dec=1, maxlone=1, rain=True)
    c.one(2, 8, (4, 7), rain=True, soot=True, blocks=1, maxlone=0)
    c.one(2, 8, (3, 5), blocks=2, dec=2, maxlone=1, soot=True)
    c.one(2, 8, (5, 7), rain=True, soot=True, blocks=1, maxlone=1, plen=6)
    # Two in one night.
    c.two(3, 4, (4, 5)); c.two(3, 5, (5, 6), blocks=1); c.two(3, 6, (5, 7), rain=True); c.two(3, 6, (5, 8), blocks=1, dec=True); c.two(3, 8, (6, 9), soot=True, dec=True); c.two(3, 8, (6, 9), rain=True, blocks=1, dec=True); c.two(3, 8, (7, 10), rain=True, soot=True, dec=True)
    # Bare feet.
    c.old |= c.used; c.used = set(); c.targets = c.targets[-2:]
    c.bell(4, 0, (4, 7)); c.bell(4, 1, (5, 8)); c.bell(4, 1, (6, 9), smoke=1); c.bell(4, 1, (7, 10), smoke=1, soot=True, blocks=1); c.bell(4, 1, (7, 10), smoke=1, rain=True); c.bell(4, 2, (8, 12), rain=True); c.bell(4, 2, (9, 13), smoke=1, soot=True)
    # Eleven years ago.
    T = THEN; old = [w for w in THEN if w != 'bell']; c.used -= {'tray', 'candlestick', 'rope', 'stick', 'raincoat', 'trumpet', 'teapot', 'pillow', 'net', 'hat', 'horn', 'broom', 'chess'}; c.caught.clear(); c.last = []; c.targets = []
    past = [dict(only='crumb', target=(1,2), th='cake', ask='Who left a cake for Mr. Bell?'), dict(only='rosa', target=(0,1), th='jar', ask='Who left some jam up here?'), dict(only='otto', target=(1,1), th='trumpet', ask='Who played along on the stairs?'),
            dict(only='finn', target=(1,2), th='fish', ask='Who left a fish for Mr. Bell?'), dict(only='pickle', target=(6,2), th='bone', ask='Who hid the dog’s bone?'), dict(only='ruler', target=(2,2), th='note', ask='Who wrote the note?')]
    for i, d in enumerate(past):
        t = d['target']; keep = THINGS.get(t, ''); THINGS[t] = d['th']; c.used.discard(d['th']); c.last = []
        c.one(5, 7, (1, 6), T=T, only=d['only'], target=t, ask=d['ask'], blocks=min(1, i), rain=i in (2, 3), soot=i in (4,), dec=0, plen=3); THINGS[t] = keep
    L += ['5 find | note@12 | stork:22211112 | %s | | past | It was so dark. I never bring a letter to the wrong door… ~ Who brought it here?' % ' '.join(old)]
    # Nights without a trace. Behind the minus: what the porter can put away so that it works. There may be other ways.
    q = [('metronome@22', '51', '-11P -21K', 'stork ruler finn rosa crumb'), ('kite@41', '', '-22B -41S', 'ruler crumb rosa pickle finn otto'), ('candlestick@31', '', '-22B -41S', 'crumb ruler otto stork pickle'),
         ('horn@42', '', '-11P -30P', 'pickle finn crumb rosa otto'), ('dumbbell@32 wheel@22', '', '-11P -22B -30P', 'rosa stork finn pickle otto crumb'), ('sewing@42 can@10', '41', '-11P', 'pickle ruler rosa finn otto dot')]
    says = ['Not a creak!', 'He turned over once. Only once.', 'Three pairs of hands. No sound.', 'We are getting good at this.', 'One more night. Then the big one.', 'Everything is up there now. Almost.']
    for (th, bl, gone, sus), say in zip(q, says):
        things = [(t[:-3], (int(t[-2]), int(t[-1]))) for t in th.split()]; blk = [(int(x[0]), int(x[1])) for x in bl.split()]
        r = c.quiet(6, things, blk, gone=[g[1:] for g in gone.split()], want=(2, 9), sus=sus.split())
        if not r: raise SystemExit('no quiet way ' + th)
        L.append('6 quiet | %s | %s | %s | %s | %s | %s' % (th, ' '.join('%s:%s' % (w, show(p)) for w, p in r), sus, bl, gone, say))
    st, p = bathtub()
    L += ['6 relay | %s | %s bell:1202 | rosa finn stork ruler otto dot pickle crumb bell | | rain sleeper | Everybody. Even him. ~ Who took the bathtub?' % (' '.join('bathtub@' + show([q]) for q in st + [(0,2)]), ' '.join('%s:%s' % (w, show((HOME[w], q))) for q, w in zip(st, p)))]
    # Nothing vanishes twice: what comes again is swapped for something that has not been missed yet.
    import re; pool = [x for q in sorted(THINGS) for x in THINGS[q].split()]; seen = set(re.findall(r'([a-z]+)@', ' '.join(l for l in L if ' past' in l))) - {'trumpet', 'jar'}; every = set(re.findall(r'([a-z]+)@', ' '.join(L)))
    for i, l in enumerate(L):
        if ' past' in l or 'relay' in l: continue
        def new(m):
            x = m.group(1)
            if x in seen:
                t = (int(m.group(2)[0]), int(m.group(2)[1])); o = [y for y in THINGS[t].split() + pool if y not in every]
                if o: x = o[0]; every.add(x)
                else: print('twice', x)
            seen.add(x); return x + '@' + m.group(2)
        L[i] = re.sub(r'([a-z]+)@(\d\d)', new, l)
    open(sys.argv[1], 'w').write('# chapter kind | what is missing and where | who went where | awake | rooms nobody passed | weather, -clues taken away | words ~ question\n' + '\n'.join(L) + '\n'); print(len(L), 'nights', dict(c.caught))
