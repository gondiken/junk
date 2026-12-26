"""Everybody in the picture. Saved by place: only add at the end."""
import numpy as np
from figure import *
# groups: 1 arm, 2 shoes, 3 eye, 4 bell, 5 cloak
G = {'arm': {(ARU, ARL): 1, (ARL, ARL): 1}, 'shoe': {(LRL, LRL): 2, (LLL, LLL): 2}, 'eye': {'eye': 3}, 'bell': {'clasp': 4}, 'cloak': {(CHEST, CLK): 5}}
RED, BLUE, GREEN, CLOAK, BELL = C('c8302a'), C('2c62d0'), C('2fae62'), C('2a8a62'), C('ffcc50')
HERO = dict(skin=SKIN[0], hair=C('7a4426'), style='short', eyeL=GREEN, eyeR=C('5a3416'), robe=C('e0b45a'), hem=.60, sleeve=RED, sleeveL=C('8a5a9a'), shoe=BLUE, hose=C('8a4a3a'), hoseL=C('4a5a78'),
            cloak=CLOAK, clasp=BELL, prop='pole', head=1.14, patch=((C('7a4a90'), 1.5, 1.32, -.24, -.04),), belt=C('5a3018'), trim=C('a8482a'),
            group={**G['arm'], **G['shoe'], **G['eye'], **G['bell'], **G['cloak']})
# the five great ones, each lacking what the child wears
GREAT = [
    dict(robe=RED, veil=C('f0e2c0'), sleeve=RED, apron=C('3a5a8a'), skin=SKIN[1], wide=1.18, trim=C('f0d080'), group=G['arm'], left=0, head=1.02),
    dict(robe=C('f0e6cc'), hem=.60, hose=SKIN[2], style='curly', hair=C('1c1210'), skin=SKIN[2], shoe=BLUE, hat=('band', BLUE), sash=BLUE, sleeve=C('f0e6cc'), trim=BLUE, group=G['shoe'], left=1),
    dict(robe=C('7a8a3a'), eyes=GREEN, eyeR=GREEN, beard=C('d8d0c0'), beardlen=1.0, hair=C('d8d0c0'), hat=('straw', C('d8b050')), prop='staff', skin=SKIN[1], pattern='dots', patcol=C('e8d070'), group={'eye': 3, 'eyeR': 3}, left=0),
    dict(robe=C('6a3a8a'), style='long', hair=C('201018'), skin=SKIN[3], trim=BELL, trimmat=GOLD, clasp=BELL, cloak=C('b84a7a'), hat=('crown', C('ffcc50')), pattern='bands', patcol=C('d87aa0'), group=G['bell'], left=1),
    dict(robe=C('8a2430'), hat=('helm', C('a8b4bc')), prop='spear', hem=.58, hose=C('c8b890'), cloak=CLOAK, beard=C('3a2a20'), beardlen=.55, wide=1.18, belt=C('ffcc50'), beltmat=GOLD, group=G['cloak'], left=0),
]
MAKER = dict(robe=C('28407a'), veil=C('5a7ac0'), sleeve=C('28407a'), cufcol=C('ffcc50'), cufmat=GOLD, skin=SKIN[0], hair=C('7a4426'), eyes=C('5a3416'), head=1.04, trim=C('ffcc50'), trimmat=GOLD, left=0)
COPIES = [dict(HERO, sleeve=C('5a8a4a'), robe=C('8a9ab0'), cloak=C('a85a3a'), shoe=C('8a3a4a'), left=1), dict(HERO, sleeve=C('d8a040'), robe=C('a04a5a'), cloak=C('3a5a9a'), shoe=C('d8c8a0'), left=0), dict(HERO, sleeve=C('4a5aa8'), robe=C('5a9a8a'), cloak=C('8a4a9a'), shoe=C('3a3a3a'), left=2)]
CRAFT = {  # people with a trade, freed at chosen places
    'glass': dict(robe=C('d88a2c'), style='curly', hair=C('3a2016'), hem=.62, hose=C('3a5a7a'), wide=1.15, beard=C('3a2016'), prop='jug', propcol=C('3a9ac8'), apron=C('7a5034')),
    'smith': dict(robe=C('5a5048'), style='bald', hair=C('2a1a14'), beard=C('b85a28'), beardlen=.8, hem=.62, hose=C('7a3a2a'), wide=1.2, prop='hammer', apron=C('8a4a2a'), skin=SKIN[1], bare=True, bareL=True),
    'garden': dict(robe=C('4a8a54'), hem=.62, hose=C('7a3a5a'), hat=('straw', C('d8b050')), prop='basket', skin=SKIN[2], hair=C('2a1a14')),
    'harp': dict(robe=C('b8406a'), trim=BELL, trimmat=GOLD, style='long', hair=C('7a3a1a'), prop='harp', hat=('band', C('ffcc50')), hatmat=GOLD),
    'falcon': dict(robe=C('2a6a7a'), hem=.6, hose=C('c8a060'), cloak=C('8a3a2a'), hair=C('1c1210'), prop='bird', propcol=C('3a9a8a'), skin=SKIN[3], hat=('cap', C('c84a2a'))),
}
def folk(n=280, seed=11):
    r = np.random.default_rng(seed); robes = [C(c) for c in 'b8402e 2f5a9c 4a8a54 6a3a8a d8982c 9c2c3c 2a7a80 e8d8b8 7a8a3a c86a3a 4a4a8a b85a7a 88a8b8 5a7a3a d8b878 a84a8a'.split()]
    hairs = [C(c) for c in '1c1210 3a2016 5a3018 8a4a20 c89040 b85a28 d8d0c4 6a6058'.split()]; out = []; last = None
    props = ['fish', 'basket', 'jug', 'staff', 'bird', None, None, None, 'hammer', None]
    for i in range(n):
        d = {}; R = lambda l: l[r.integers(len(l))]
        c = R(robes)
        while c is last: c = R(robes)
        last = c; c2 = R([x for x in robes if x is not c]); d['robe'] = c; d['skin'] = SKIN[i % 4]; d['hair'] = R(hairs[:6] if i % 5 else hairs[6:]); d['eyes'] = R([C('3a2414'), C('2a3a5a'), C('3a4a2a')])
        kid = i % 7 == 3; woman = r.random() < .5
        if kid: d.update(kid=1, head=1.22, hem=.55, hose=c2, style=R(['short', 'curly', 'long']))
        elif woman:
            if r.random() < .45: d['veil'] = R([x for x in robes if x is not c])
            else: d['style'] = R(['long', 'curly', 'parted', 'long']); d['hat'] = R([None, None, ('band', c2)])
            if r.random() < .4: d['cloak'] = c2
        else:
            d['style'] = R(['short', 'curly', 'bald', 'short'])
            if r.random() < .65: d['beard'] = d['hair']; d['beardlen'] = R([.55, .62, .8, 1.0])
            if r.random() < .5: d['hem'] = .62; d['hose'] = R(robes)
            d['hat'] = R([None, None, ('cap', c2), ('straw', C('d8b050')), ('cone', c2), ('band', c2)])
            if r.random() < .3: d['cloak'] = c2
        k = r.integers(5)
        if k == 0: d['pattern'] = 'dots'; d['patcol'] = R([C('f4ead2'), C('f0c850')])
        if k == 1: d['pattern'] = 'bands'; d['patcol'] = c2
        if k == 2: d['pattern'] = 'clavi'; d['patcol'] = c2
        if k == 3: d['apron'] = c2
        if r.random() < .5: d['trim'] = c2
        d['prop'] = props[r.integers(len(props))] if not kid else R([None, 'fish', 'bird', None]); d['wide'] = float(r.uniform(.92, 1.2)) if not kid else .95
        d['load'] = [C('d04038'), C('e8a030'), C('7a9a3a')]; d['propcol'] = R(robes); out.append(d)
    return out
ALL = [HERO] + GREAT + [MAKER] + COPIES + list(CRAFT.values()) + folk()
SIZE = [.86] + [1.0] * 6 + [.86] * 3 + [1.] * 5 + [.74 if d.get('kid') else 1. for d in folk()]
