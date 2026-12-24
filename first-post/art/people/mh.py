import numpy as np, gzip, json, os
D=os.environ.get('MPFB','/tmp/anny/anny/data/mpfb2/')
def load_obj():
    V=[];F=[];G=[];VT=[];FT=[];cur=''
    for l in open(D+'3dobjs/base.obj'):
        p=l.split()
        if not p: continue
        if p[0]=='v': V.append([float(a) for a in p[1:4]])
        elif p[0]=='vt': VT.append([float(a) for a in p[1:3]])
        elif p[0]=='g': cur=p[1]
        elif p[0]=='f':
            F.append([int(a.split('/')[0])-1 for a in p[1:]]);G.append(cur)
            FT.append([int(a.split('/')[1])-1 for a in p[1:]])
    return np.array(V),F,G,np.array(VT),FT
_c={}
def T(name,n=19158):
    if name in _c: return _c[name]
    d=np.zeros((n,3))
    with gzip.open(D+'targets/'+name+'.target.gz','rt') as f:
        for l in f:
            if l.startswith('#') or not l.strip(): continue
            a=l.split(); d[int(a[0])]=[float(x) for x in a[1:4]]
    _c[name]=d; return d
V0,F,G,VT,FT=load_obj()
N=len(V0)
def macro(sex,muscle=.75,weight=.35,height=.55,race=(1/3,1/3,1/3),prop=.8):
    d=V0.copy()
    for r,w in zip(('caucasian','asian','african'),race): d+=w*T(f'macrodetails/{r}-{sex}-young')
    def lab(x,n): # min/average/max weights
        return [(f'min{n}',max(0,1-2*x)),(f'average{n}',1-abs(2*x-1)),(f'max{n}',max(0,2*x-1))]
    for m,a in lab(muscle,'muscle'):
        for w,b in lab(weight,'weight'):
            if a*b<=0: continue
            d+=a*b*T(f'macrodetails/universal-{sex}-young-{m}-{w}')
            h=('maxheight',2*height-1) if height>.5 else ('minheight',1-2*height)
            if h[1]>0: d+=a*b*h[1]*T(f'macrodetails/height/{sex}-young-{m}-{w}-{h[0]}')
            p=('idealproportions',2*prop-1) if prop>.5 else ('uncommonproportions',1-2*prop)
            d+=a*b*p[1]*T(f'macrodetails/proportions/{sex}-young-{m}-{w}-{p[0]}')
    return d
def group(*names): return [i for i,g in enumerate(G) if g in names]
def verts(faces): return sorted({v for f in faces for v in F[f]})
rig=json.load(open(D+'rigs/standard/rig.default.json'))
weights=json.load(open(D+'rigs/standard/weights.default.json'))['weights']
joints={}
for i,g in enumerate(G):
    if g.startswith('joint'): joints.setdefault(g,set()).update(F[i])
def joint(d,b,end='head'):
    h=rig[b][end]
    if h['strategy']=='CUBE': return d[list(joints[h['cube_name']])].mean(0)
    if h['strategy']=='VERTEX': return d[h['vertex_index']]
    if h['strategy']=='MEAN': return d[h['vertex_indices']].mean(0)
    return np.array(h['default_position'])
