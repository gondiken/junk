# the head laid out flat, and the lines of the hero's face in front view
import numpy as np,mh
S=3072
def layout():
    d=np.load('mh/headuv.npz');uv=d['uv'].copy();F=d['F'];q=np.round(uv,5)
    # islands
    key={};par=[]
    def fd(a):
        while par[a]!=a:par[a]=par[par[a]];a=par[a]
        return a
    ii=[]
    for u in map(tuple,q):
        if u not in key:key[u]=len(par);par.append(len(par))
        ii.append(key[u])
    ii=np.array(ii).reshape(-1,4)
    for f in ii:
        for b in f[1:]:par[fd(b)]=fd(f[0])
    lab=np.array([fd(a) for a in ii.ravel()]);L,c=np.unique(lab,return_counts=True)
    L=L[np.argsort(-c)];cen={l:uv[lab==l].mean(0) for l in L}
    face_=max(L[:3],key=lambda l:(cen[l][1]>.55)*(cen[l][0]>.5));big=lambda l:(uv[lab==l].min(0),uv[lab==l].max(0)-uv[lab==l].min(0))
    x=.0;placed=[]
    def put(l,x,y,s):
        mn,sz=big(l);m=lab==l;uv[m]=(uv[m]-mn)*s+np.array([x,y]);return sz*s
    others=[l for l in L if l!=face_];put(face_,.004,.004,2.02);yy=.004;tx=.004
    area=lambda l:np.prod(big(l)[1]);others.sort(key=area,reverse=True)
    put(others[0],.80,.004,.62)   # neck
    k=.004
    for l in others[1:]:
        s=2.4 if big(l)[1].max()<.08 else .8;sz=put(l,k,.80,s);k+=sz[0]+.01
    assert uv.max()<1,(uv.max(0));return d['ids'],F,uv
def curve(pts,n=22):
    p=np.array(pts,float);t=np.r_[0,np.cumsum(np.linalg.norm(np.diff(p,axis=0),axis=1))];from scipy.interpolate import PchipInterpolator as I
    u=np.linspace(0,t[-1],n);return np.c_[I(t,p[:,0])(u),I(t,p[:,1])(u)]
def curve2(pts,n):
    """a smooth line through points in space"""
    p=np.array(pts,float);t=np.r_[0,np.cumsum(np.linalg.norm(np.diff(p,axis=0),axis=1))];from scipy.interpolate import PchipInterpolator as I
    u=np.linspace(0,t[-1],n);return np.stack([I(t,p[:,i])(u) for i in range(3)],1)
def dist(X,Y,c):
    """distance to polyline and position along 0..1"""
    b=np.full(X.shape,9.,'f4');s=np.zeros(X.shape,'f4');n=len(c)-1
    for i in range(n):
        a,d=c[i],c[i+1]-c[i];t=np.clip(((X-a[0])*d[0]+(Y-a[1])*d[1])/(d@d+1e-9),0,1);r=np.hypot(X-a[0]-t*d[0],Y-a[1]-t*d[1]);m=r<b;b[m]=r[m];s[m]=((i+t)/n)[m]
    return b,s
sm=lambda a,b,x:(lambda t:t*t*(3-2*t))(np.clip((x-a)/(b-a),0,1))
def g(X,Y,x,y,sx,sy=None): return np.exp(-(((X-x)/sx)**2+((Y-y)/(sy or sx))**2))
BROW=curve([(.095,7.252),(.17,7.285),(.27,7.312),(.37,7.303),(.445,7.262),(.500,7.21)])
UPLID=curve([(.118,7.068),(.15,7.098),(.20,7.13),(.29,7.147),(.37,7.139),(.43,7.108),(.445,7.088)])
LOLID=curve([(.125,7.062),(.17,7.043),(.24,7.028),(.30,7.026),(.37,7.043),(.435,7.082)])
