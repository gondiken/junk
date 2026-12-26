"""Packs both bodies into one file for the game: export.py out.bin  (reads $OUT/male.pkl and female.pkl)."""
import os, pickle, struct, sys, zlib, numpy as np
out=bytearray(); w=out.extend
def planar(a,dt):
    """Differences between neighbours, high bytes and low bytes apart: compresses well."""
    a=np.asarray(np.round(a),dt).ravel(order='F' if a.ndim>1 else 'C'); d=np.diff(a.astype(np.int64),prepend=0)
    if np.dtype(dt).itemsize==1: w((d&255).astype(np.uint8).tobytes())
    else: d&=65535; w((d>>8).astype(np.uint8).tobytes()); w((d&255).astype(np.uint8).tobytes())
def order(F,n):
    """Renumbers points by first use, so that differences stay small and the phone can reuse them."""
    m=np.full(n,-1); k=0
    for v in F.ravel():
        if m[v]<0: m[v]=k;k+=1
    return m[F],np.argsort(np.where(m<0,1<<30,m))[:k]
def s(t): b=t.encode(); w(struct.pack('>B',len(b))); w(b)
def piece(name,p):
    F,k=order(np.asarray(p['F']),len(p['V'])); mo=p['mo'][:,k]; mo=mo if abs(mo).max()>1e-4 else mo[:0]
    s(name); w(struct.pack('>HHB',len(k),len(F),len(mo)))
    planar(p['V'][k]*16000,np.int16); planar(np.clip(p['N'][k],-1,1)*127,np.int8); planar(p['m'][k],np.uint8); planar(p['ao'][k]*255,np.uint8); planar(np.clip(p['e'][k],0,1)*255,np.uint8)
    planar(np.clip(p['uv'][k],-2,2)*16000,np.int16); planar(p['s'][k]*16000,np.int16); planar(p['wi'][k],np.uint8); planar(p['ww'][k]*255,np.uint8)
    planar(F[:,0].astype(float),np.uint16); planar((F[:,1]-F[:,0]).astype(float),np.int16); planar((F[:,2]-F[:,0]).astype(float),np.int16)
    for q in mo: m=max(1e-5,abs(q).max()); w(struct.pack('>f',m)); planar(q/m*127,np.int8)
P=[pickle.load(open(os.environ.get('OUT','/tmp/fp')+'/%s.pkl'%x,'rb')) for x in('male','female')]
for q in P:
    J=q['joints']; w(struct.pack('>B',len(J)))
    for k,v in J.items(): s(k); w(struct.pack('>fff',*v))
    w(struct.pack('>B',len(q['pieces'])))
    for n,p in q['pieces'].items(): piece(n,p)
open(sys.argv[1],'wb').write(out); print(P[0]['mats'],P[0]['bones'],P[0]['faces'],len(out),len(zlib.compress(bytes(out),9)))
