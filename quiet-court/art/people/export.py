"""Packs both people and the racket into one file for the game."""
import pickle,struct,sys,numpy as np
from racket import build
out=bytearray(); w=out.extend
def planar(a,dt):
    """Differences between neighbours, high bytes and low bytes apart: compresses well."""
    a=np.asarray(np.round(a),dt).ravel(order='F' if a.ndim>1 else 'C'); u=a.astype(np.int64); d=np.diff(u,prepend=0)
    if np.dtype(dt).itemsize==1: w((d&255).astype(np.uint8).tobytes())
    else: d&=65535; w((d>>8).astype(np.uint8).tobytes()); w((d&255).astype(np.uint8).tobytes())
def order(F,n):
    """Renumbers vertices by first use so that differences stay small."""
    m=np.full(n,-1); k=0
    for v in F.ravel():
        if m[v]<0: m[v]=k;k+=1
    keep=np.argsort(np.where(m<0,1<<30,m))[:k]; return m[F],keep
def s(t): b=t.encode(); w(struct.pack('>B',len(b))); w(b)
def piece(name,p):
    F,k=order(p['F'],len(p['V'])); n=len(k); mo=p['mo'][:,k] if p['mo'].shape[1] else None
    s(name); w(struct.pack('>HIB',n,len(F),0 if mo is None else len(mo)))
    planar(p['V'][k]*16000,np.int16); planar(p['m'][k],np.uint8); planar(p['ao'][k]*255,np.uint8); planar(np.clip(p['e'][k],0,1)*255,np.uint8); planar(np.clip(p['uv'][k],-2,2)*16000,np.int16)
    ww=np.round(p['ww'][k]*255); planar(p['wi'][k],np.uint8); planar(ww,np.uint8); planar(F[:,0].astype(float),np.uint16); planar((F[:,1]-F[:,0]).astype(float),np.int16); planar((F[:,2]-F[:,0]).astype(float),np.int16)
    if mo is not None:
        for q in mo:
            m=max(1e-5,abs(q).max()); w(struct.pack('>f',m)); planar(q/m*127,np.int8)
    return n
P=[pickle.load(open('/tmp/pp/%s.pkl'%x,'rb')) for x in('male','female')]
MAT=P[0]['mats']+['frame','grip','butt','strings']; w(struct.pack('>B',len(P)))
for q in P:
    J=q['joints']; w(struct.pack('>B',len(J)))
    for k,v in J.items(): s(k); w(struct.pack('>fff',*v))
    w(struct.pack('>B',len(q['pieces']))); 
    for n,p in q['pieces'].items(): piece(n,p)
R,S=build(*[MAT.index(x) for x in('frame','grip','butt','strings')])
def simple(V,F,m,U):
    n=len(V); T=np.array([(f[0],f[i],f[i+1]) for f in F for i in range(1,len(f)-1)]); wi=np.zeros((n,4)); wi[:]=[5,0,0,0]; ww=np.zeros((n,4)); ww[:,0]=1
    return dict(V=np.array(V,float),F=T,m=np.broadcast_to(m,(n,)).astype(float),ao=np.ones(n),e=np.zeros(n),uv=np.array(U,float).reshape(-1,2),wi=wi,ww=ww,mo=np.zeros((0,0,3)))
w(struct.pack('>B',2)); piece('racket',simple(R.V,R.F,R.M,R.U)); piece('strings',simple(S[0],S[1],MAT.index('strings'),[(0,0)]*len(S[0])))
open(sys.argv[1],'wb').write(out); import zlib; print(MAT,P[0]['bones'],P[0]['faces'],list(P[0]['joints']),len(out),len(zlib.compress(bytes(out),9)))
