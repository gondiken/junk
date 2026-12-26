"""Usage: build.py male|female  ->  /tmp/pp/<sex>.pkl"""
from hair import *; from shoe import Shoe; import time
from PIL import Image
sex=sys.argv[1]; bpy.ops.wm.read_factory_settings(use_empty=True)
MAT='skin shirt bottom sock shoe sole outsole accent lace hair eye brow cloth lash'.split(); MI={m:i for i,m in enumerate(MAT)}
d=body(sex)*FIX; d[:,1]-=d[verts(group('body')),1].min(); SC=(1.78 if sex=='male' else 1.72)/d[verts(group('body')),1].max(); d*=SC
J0={'HEAD':joint(d,'head'),'HAND':joint(d,'wrist.R'),'HAND2':joint(d,'wrist.L')}
neutral=d.copy()
def full(raw,quiet=True):
    e=stylise(raw,sex,J0); e,gr=fingers(e,joint,1,True); e,gl=fingers(e,joint,-1,False); return e,gr,gl
D,GR,GL=full(d)
sh=lambda b,e='head':joint(D,b,e)
bf=[F[i] for i in group('body')]; bv,bfc,bu=compact(D,bf); bw=W[bu]
bvh=BVHTree.FromPolygons([Vector(p) for p in bv],bfc)
def wfrom(V,k=1.):
    out=[]
    for p in V:
        l,n,i,_=bvh.find_nearest(Vector(p)); f=bfc[i]; q=np.array([1/(np.linalg.norm(bv[v]-np.array(l))+1e-4) for v in f]); out.append((q[:,None]*bw[f]).sum(0)/q.sum())
    return np.array(out)
def push(V,Fc,m=.004,it=2):
    """Moves garment points that ended up inside the body back out."""
    for _ in range(it):
        for i,p in enumerate(V):
            l,n,_,_=bvh.find_nearest(Vector(p)); l=np.array(l);n=np.array(n); o=(p-l)@n
            if o<m: V[i]=p+n*(m-o)
    return V
tf=[F[i] for i in group('helper-tights')]
hipj=sh('upperleg01.R'); nk=sh('neck01'); kn=sh('lowerleg01.R'); waist=hipj[1]+.095
def armcut(V,Fc,share):
    for s_ in('.R','.L'):
        a,b=sh('upperarm01'+s_),sh('lowerarm01'+s_); n=b-a; L=np.linalg.norm(n); n/=L; p=a+n*L*share
        o=mesh('c',V,Fc); bm=bmesh.new(); bm.from_mesh(o.data)
        near=lambda q:np.linalg.norm((q-a)-n*((q-a)@n))<.125 and (q-a)@n>L*.2
        g=lambda v:np.array([v.co.x,v.co.z,-v.co.y])
        fs=[f for f in bm.faces if near(np.mean([g(v) for v in f.verts],0))]; es=list({e for f in fs for e in f.edges}); vs=list({v for f in fs for v in f.verts})
        bmesh.ops.bisect_plane(bm,geom=vs+es+fs,dist=1e-5,plane_co=(p[0],-p[2],p[1]),plane_no=(n[0],-n[2],n[1]))
        kill=[f for f in bm.faces if (lambda c:(c-p)@n>1e-4 and (c-a)@n>L*.2 and (np.linalg.norm((c-a)-n*((c-a)@n))<.135 or abs(c[0])>abs(p[0])-.03) and abs(c[0])>abs(a[0])+.03)(np.mean([g(v) for v in f.verts],0))]
        bmesh.ops.delete(bm,geom=kill,context='FACES'); bmesh.ops.remove_doubles(bm,verts=bm.verts[:],dist=.0015); bm.to_mesh(o.data); bm.free(); V,Fc=back(o); bpy.data.objects.remove(o)
    return compact(V,Fc)[:2]
t0=time.time()
from scipy.spatial import ConvexHull
class Slices:
    """Convex outline of the trunk at every height, as a radius for each direction."""
    def __init__(s,V_,y0,y1,xmax,n=48,m=72):
        s.y=np.linspace(y0,y1,n); s.a=np.linspace(-math.pi,math.pi,m); s.R=np.zeros((n,m)); s.cz=np.zeros(n)
        for i,y in enumerate(s.y):
            q=V_[(abs(V_[:,1]-y)<.016)&(abs(V_[:,0])<xmax)][:,[0,2]]; s.cz[i]=(q[:,1].min()+q[:,1].max())/2; q=q-[0,s.cz[i]]; eq=ConvexHull(q).equations
            for j,a in enumerate(s.a):
                dn=eq[:,:2]@np.array([math.sin(a),-math.cos(a)]); s.R[i,j]=np.min(np.where(dn>1e-6,-eq[:,2]/np.maximum(dn,1e-6),9))
        from scipy.ndimage import gaussian_filter
        s.R=gaussian_filter(s.R,(1.2,1.),mode=('nearest','wrap')); s.cz=np.convolve(np.pad(s.cz,2,'edge'),np.ones(5)/5,'valid')
        from scipy.interpolate import RegularGridInterpolator as G
        s.f=G((s.y,s.a),s.R,bounds_error=False,fill_value=None)
    def mid(s,y): return np.interp(y,s.y,s.cz)
    def at(s,p):
        z=s.mid(p[1]); a=math.atan2(p[0],-(p[2]-z)); return float(s.f((np.clip(p[1],s.y[0],s.y[-1]),a))),z,math.hypot(p[0],p[2]-z)
arm_y=sh('upperarm01.R')[1]; pit=arm_y-.115
def shirt():
    V,Fc=cut(D,tf,[(np.array([0,hipj[1]-.005,0]),np.array([0,-1.,0])),(nk+np.array([0,-.012,-.02]),np.array([0,.93,-.36]))])
    V,Fc=compact(V,Fc)[:2]; V,Fc=armcut(V,Fc,.74); V,Fc=subdiv(V,Fc,1)
    hem_y=V[:,1].min()
    # Even out the anatomy: cloth spans the hollows of the chest and back
    ax=abs(sh('upperarm01.R')[0]); chest=np.clip((ax+.01-abs(V[:,0]))/.05,0,1)*np.clip((nk[1]-.035-V[:,1])/.05,0,1)
    n=normals(V,Fc); X=smooth(V,Fc,.7,14); V=V*(1-chest[:,None])+X*chest[:,None]
    arm=np.clip((abs(V[:,0])-ax)/.08,0,1); V=V+n*(.013+.007*arm)[:,None]
    trunk=np.concatenate([bv,PV]); S=Slices(trunk,hem_y,pit+.02,.235 if sex=='male' else .215)
    for i,p in enumerate(V):
        k=np.clip((pit+.035-p[1])/.07,0,1)
        if k<=0 or abs(p[0])>.27: continue
        R,z,r=S.at(p); g=np.clip((pit-p[1])/(pit-hem_y),0,1); goal=R+.012+(.016 if sex=='male' else .012)*g
        if r<1e-4: continue
        q=goal/r; V[i,0]=p[0]*(1-k)+p[0]*q*k; V[i,2]=p[2]*(1-k)+(z+(p[2]-z)*q)*k
    pin=np.where(V[:,1]>nk[1]-.045,1,0.)*(abs(V[:,0])<.11)
    cb=np.concatenate([bv,PV]); cf=[*bfc,*[[len(bv)+v for v in f] for f in PF_]]
    V,Fc=drape(V,Fc,cb,cf,pin,frames=40,stiff=5,shrink=-.035,gap=.005); V=smooth(V,Fc,.35,1); V=push(V,Fc,.006)
    return V,Fc
def shorts():
    P,Pf=cut(D,tf,[(np.array([0,waist,0]),np.array([0,1.,0])),(np.array([0,hipj[1]-(hipj[1]-kn[1])*.60,0]),np.array([0,-1.,0]))])
    P,Pf=compact(P,Pf)[:2]; P,Pf=subdiv(P,Pf,1); n=normals(P,Pf); P=P+n*(.007+.030*np.clip((hipj[1]+.06-P[:,1])/.3,0,1))[:,None]
    P,Pf=drape(P,Pf,bv,bfc,(P[:,1]>waist-.03)*1.,frames=32,shrink=-.05,gap=.005); return push(smooth(P,Pf,.3,1),Pf,.004),Pf
def skirt():
    """A pleated skirt, wider at the hem."""
    seg,rows=168,16; V=[];Fc=[]; y0=waist; SK=Slices(bv,hipj[1]-(hipj[1]-kn[1])*.55,waist,.30 if sex=='male' else .24); y1=hipj[1]-(hipj[1]-kn[1])*.47
    for j in range(rows+1):
        t=j/rows; y=y0+(y1-y0)*t
        for i in range(seg):
            a=2*math.pi*i/seg; q=np.array([math.sin(a),0,-math.cos(a)]); r=0
            for yy in np.linspace(y,y0,4):
                r=max(r,SK.at(np.array([q[0],yy,q[2]]))[0])
            pl=((i%7)/7.0); r+=.010+.075*t**1.1+.011*t*(1 if pl<.5 else -1)*min(1,4*min(pl%.5,.5-pl%.5)+.2)
            V.append(q*r+np.array([0,y,0]))
    for j in range(rows):
        for i in range(seg): Fc.append([j*seg+i,j*seg+(i+1)%seg,(j+1)*seg+(i+1)%seg,(j+1)*seg+i])
    return push(np.array(V),Fc,.004),Fc
def hem(V,Fc,w=.012,t=.0022):
    """Gives open edges thickness: a folded band just inside each border."""
    V=[*V];n=normals(np.array(V),Fc); c={}
    for f in Fc:
        for i in range(len(f)): a,b=f[i],f[(i+1)%len(f)]; c.setdefault((min(a,b),max(a,b)),[]).append((a,b))
    ed=[e[0] for e in c.values() if len(e)==1]; m={}; nf=[]
    inw={}
    nb={}
    for f in Fc:
        for v in f: nb.setdefault(v,set()).update(f)
    bset={v for e in ed for v in e}
    for v in bset:
        inn=[u for u in nb[v] if u not in bset]; q=np.mean([V[u] for u in inn],0)-V[v] if inn else np.zeros(3); q/=np.linalg.norm(q)+1e-9
        k=len(V); V+=[V[v]-n[v]*t*1.6-q*.001, V[v]-n[v]*t*2+q*w]; m[v]=k
    for a,b in ed: nf+=[[b,a,m[a],m[b]],[m[b],m[a],m[a]+1,m[b]+1]]
    return np.array(V),[*Fc,*nf]
PV,PF_=shorts(); SV,SF=shirt(); print('shirt',len(SV),time.time()-t0); KV,KF=skirt(); print('bottoms',len(PV),len(KV),time.time()-t0)
sw,pw,kw=wfrom(SV),wfrom(PV),wfrom(KV)
for V_,w_ in((KV,kw),):
    q=np.clip((waist-.05-V_[:,1])/.2,0,1)[:,None]; w_*=1-.35*q; w_[:,BI['PELVIS']]+=.35*q[:,0]
    # Left and right legs share the middle of the skirt
    a,b=BI['THIGH'],BI['THIGH2']; tot=w_[:,a]+w_[:,b]; r=1/(1+np.exp(-V_[:,0]/.045)); w_[:,a]=tot*r; w_[:,b]=tot*(1-r)
# The part of the shirt below the waist follows the hips, not the legs
q=sw[:,BI['THIGH']]+sw[:,BI['THIGH2']]; sw[:,BI['PELVIS']]+=q*.75; sw[:,BI['THIGH']]*=.25; sw[:,BI['THIGH2']]*=.25
sw=np.stack([smooth(sw[:,i:i+1],SF,.6,6)[:,0] for i in range(sw.shape[1])],1)
def hemw(V0,F0,w,wd=.012):
    V1,F1=hem(V0,F0,wd); n0=len(V0); k=len(V1)-n0; ed=[]
    # hem adds two vertices for every border vertex, in set order; look the owner up by position
    from scipy.spatial import cKDTree
    _,o=cKDTree(V0).query(V1[n0:]); return V1,F1,np.concatenate([w,w[o]])
SV0,SF0=SV.copy(),SF; SV,SF,sw=hemw(SV,SF,sw,.014); PV,PF_,pw=hemw(PV,PF_,pw); KV,KF,kw=hemw(KV,KF,kw,.008)
# Which body faces can never be seen
from scipy.spatial import cKDTree
def covered(V_,F_,deep):
    b=border(F_,len(V_),deep); t=cKDTree(V_); dist,i=t.query(bv); return (dist<.055)&~b[i]
top=covered(SV,SF,5); low=covered(PV,PF_,5)
def under(V_,F_):
    y=SV[:,1].min()+.075; return [f for f in F_ if not all(V_[v][1]>y for v in f)]
PF_=under(PV,PF_); PV,PF_,q=compact(PV,PF_); pw=pw[q]; KF=under(KV,KF); KV,KF,q=compact(KV,KF); kw=kw[q]
ank=sh('foot.R')[1]
P=Parts()  # everything that belongs to every person
HF=[f for f in bfc if not all(top[v]|low[v] for v in f) and not all(bv[v,1]<ank+.070 for v in f)]
def shoes():
    out=Parts(); S=Shoe()
    for sd,s_ in((1,'.R'),(-1,'.L')):
        fj=sh('foot'+s_); sel=[i for i in range(len(bv)) if bv[i,1]<.03 and bv[i,0]*sd>0]; q=bv[sel]; heel=q[q[:,2]>q[:,2].max()-.02].mean(0); toe=q[q[:,2]<q[:,2].min()+.03].mean(0)
        dr=toe-heel; ang=math.atan2(dr[0],-dr[2])*.8; L=np.linalg.norm(dr[[0,2]]); k=(L+.030)/.297*1.03; C_,S_=math.cos(ang),math.sin(ang); R=np.array([[C_,0,-S_],[0,1,0],[S_,0,C_]])
        base=np.array([fj[0],0,fj[2]])
        for V_,F_,m,U_,_ in S.parts:
            v=np.array(V_)*k; v[:,2]+=.004; v[:,0]*=sd; v=v@R.T+base
            f_=[tuple(reversed(f)) if sd>0 else f for f in F_]
            ao=np.clip(.45+v[:,1]*7,.45,1) if m!='outsole' else .5
            out.add(v,f_,ao,MI[m],{'FOOT' if sd>0 else 'FOOT2':1.},U_)
    return out
SHO=shoes()
def socks():
    out=Parts()
    for sd,s_ in((1,'.R'),(-1,'.L')):
        y0,y1=.075,ank+.088; seg=28; V=[];F_=[]; 
        for j in range(15):
            t=j/14; y=y0+(y1-y0)*min(1,t*1.08); q=bv[(abs(bv[:,1]-y)<.012)&(bv[:,0]*sd>0)&(bv[:,2]>-.09)]; c=(q.max(0)+q.min(0))/2
            for i in range(seg):
                a=2*math.pi*i/seg; dv=np.array([math.sin(a),0,-math.cos(a)]); l,_,_,_=bvh.ray_cast(Vector(np.array([c[0],y,c[2]])),Vector(dv)); r=np.linalg.norm(np.array(l)-[c[0],y,c[2]]) if l is not None else .04
                r=min(r,.062)+(.0045 if t<.93 else .001)+(.0012*math.sin(t*46) if t>.70 else 0); V.append(np.array([c[0],y,c[2]])+dv*r)
        for j in range(14):
            for i in range(seg): F_.append((j*seg+i,j*seg+(i+1)%seg,(j+1)*seg+(i+1)%seg,(j+1)*seg+i))
        V=np.array(V); w=wfrom(V); out.add(V,[f[::-1] for f in F_],1.,MI['sock'],[*w],[(i/seg,j/14) for j in range(15) for i in range(seg)])
    return out
SOC=socks()
# ---- Skin detail: lips from the UV mask, plus painted cheeks and shadows under the brow
uv=np.zeros((N,2)); 
for i in group('body'):
    for v,t in zip(F[i],FT[i]): uv[v]=VT[t]
def mask(name):
    im=np.asarray(Image.open(D_+'textures/'+name).convert('L'),float)/255; h_,w_=im.shape; return im[np.clip(((1-uv[:,1])*h_).astype(int),0,h_-1),np.clip((uv[:,0]*w_).astype(int),0,w_-1)]
D_='/tmp/anny/anny/data/mpfb2/'
lips=mask('mpfb_lips.jpg')
H=Head(bv,bfc,D,sex)
# ---- Morphs of the face
morph=[]
for name,fn in FACES:
    e=neutral+fn(sex)*FIX*SC*(W[:,BI['HEAD']]+.4*W[:,BI['NECK']])[:,None]
    # keep the neck joined to the body
    m=stylise(e,sex,J0)-stylise(neutral,sex,J0); eyef=(W[:,BI['HEAD']]>.5); morph.append(m)
morph=np.array(morph)
# ---- Eyes: a sphere each; coordinates across the front pole drive the iris
def eyes():
    out=[]
    for g in('helper-l-eye','helper-r-eye'):
        v,f,u=compact(D,[F[i] for i in group(g)]); v,f=subdiv(v,f,1); c=(v.max(0)+v.min(0))/2; r=(v.max(0)-v.min(0)).max()/2; out.append((v,f,np.array([[(p[0]-c[0])/r,(p[1]-c[1])/r] if p[2]<c[2] else [2,2] for p in v]),cKDTree(D[u]).query(v)[1],u))
    return out
EY=eyes()
def brows():
    out=[]; r=np.random.RandomState(4)
    for sd in(-1,1):
        V=[];F_=[];U_=[]
        ec=D[verts(group('helper-l-eye' if D[verts(group('helper-l-eye'))].mean(0)[0]*sd>0 else 'helper-r-eye'))].mean(0); wd=.026 if sex=='male' else .024; th=.0052 if sex=='male' else .0036
        for i in range(13):
            t=i/12; x=ec[0]+sd*(-.70+1.62*t)*wd; y=ec[1]+.0225+.0055*math.sin(t*2.3)-.0045*t*t; k=th*(math.sin(min(1,t*2.2+.32)*math.pi/2))*(1-.72*t**1.7)
            for j in range(5):
                yy=y+(j/4*2-1)*k; l,n,_,_=bvh.ray_cast(Vector((x,yy,-.4)),Vector((0,0,1))); V.append(np.array(l)+np.array(n)*(.0004+.0019*math.sin(j/4*math.pi))); U_.append((t,j/4))
        for i in range(12):
            for j in range(4): a=i*5+j; F_.append((a,a+1,a+6,a+5))
        out.append((V,F_,U_))
    return out
BR=brows()
def lashes():
    out=[]
    for g in('helper-l-eyelashes-1','helper-l-eyelashes-2','helper-r-eyelashes-1','helper-r-eyelashes-2'):
        v,f,u=compact(D,[F[i] for i in group(g)]); out.append((v,f,u))
    return out
LA=lashes()
# ---- Occlusion baked by casting rays
from concurrent.futures import ThreadPoolExecutor
def ao(V_,N_,occ,dist=.22,n=48,floor=.32):
    r=np.random.RandomState(1); dr=r.normal(size=(n,3)); dr/=np.linalg.norm(dr,axis=1)[:,None]; out=np.empty(len(V_))
    for i,(p,nn) in enumerate(zip(V_,N_)):
        h=0;s_=0; o=Vector(p+nn*.004)
        for q in dr:
            c=q@nn
            if c<0: q=q-2*c*nn; c=-c
            s_+=c
            l,_,_,L=occ.ray_cast(o,Vector(q),dist)
            if l is not None: h+=c*(1-(L/dist)**1.0*.6)
        out[i]=max(floor,1-h/s_)
    return out
allV=np.concatenate([bv,SV,PV]); allF=[*bfc,*[[len(bv)+v for v in f] for f in SF],*[[len(bv)+len(SV)+v for v in f] for f in PF_]]
occ=BVHTree.FromPolygons([Vector(p) for p in allV],allF)
u=sorted({v for f in HF for v in f}); re={v:i for i,v in enumerate(u)}
def shade(V_,F_,mult=1.): return ao(V_,normals(V_,F_),occ)
skA=ao(bv[u],normals(bv,bfc)[u],occ); shA=shade(SV,SF); pA=shade(PV,PF_)
occ=BVHTree.FromPolygons([Vector(p) for p in np.concatenate([bv,KV])],[*bfc,*[[len(bv)+v for v in f] for f in KF]]); kA=shade(KV,KF)
print('ao',time.time()-t0)
from scipy.spatial import cKDTree as KD
def edges(V_,F_):
    b=border(F_,len(V_)); q=V_[b]; return q
SB=edges(SV0,SF0); isn=(SB[:,1]>nk[1]-.09)&(abs(SB[:,0])<.12); ish=SB[:,1]<SV0[:,1].min()+.05
cl=lambda d:np.clip(d,0,1.9)
sdd=[cl(KD(SB[m]).query(SV)[0]) for m in(isn,~isn&~ish,ish)]
scalp=np.array([1. if H.grows(p,.0) and p[1]>H.hj[1]-.05 else 0. for p in bv]); scalp=smooth(scalp[:,None],bfc,.5,2)[:,0]; scalp[abs(bv[:,0])>H.half[0]*1.04]=0
# The hair is modelled on one skull, so faces change below the hairline only
sidx=[bu[i] for i in np.where(scalp>.6)[0]]; hw=(W[:,BI['HEAD']]+.4*W[:,BI['NECK']])[:,None]
near_=KD(D[sidx]).query(D[:N])[0]; g=np.clip(1-near_/.045,0,1); g=(g*g*(3-2*g))[:,None]
for q in range(len(morph)): morph[q]=((morph[q]-morph[q][sidx].mean(0)*np.clip(hw[:len(morph[q])],0,1))*(1-g[:len(morph[q])]))
print('morphs',[round(float(abs(q).max()),3) for q in morph])
# ---- Output: a list of pieces, each with its own vertices
out={}
def piece(name,V_,F_,mat,ao_,e,uv_,w,mo=None):
    tri=[(f[0],f[i],f[i+1]) for f in F_ for i in range(1,len(f)-1) if len({f[0],f[i],f[i+1]})==3]
    V_=np.array(V_,float); n_=len(V_)
    if isinstance(w,list): w=np.array([[x.get(b,0) for b in B] if isinstance(x,dict) else x for x in w])
    w=np.array(w); k=np.argsort(-w,1)[:,:4]; q=np.take_along_axis(w,k,1); q/=q.sum(1,keepdims=True)
    out[name]=dict(V=V_,F=np.array(tri),m=np.broadcast_to(mat,(n_,)).astype(float),ao=np.broadcast_to(ao_,(n_,)).astype(float),e=np.broadcast_to(e,(n_,)).astype(float),uv=np.array(uv_,float).reshape(-1,2),wi=k,ww=q,mo=mo if mo is not None else np.zeros((len(FACES),0,3)))
HW=[{'HEAD':1.}]
face=np.zeros(len(u)); 
eyc=H.eye
for sd in(-1,1):
    c=eyc+np.array([sd*.040,-.036,0]); q=bv[u]-c; face=np.maximum(face,np.exp(-(q[:,0]**2+q[:,1]**2)/.0005)*(bv[u][:,2]<eyc[2]+.03))
nose=np.exp(-((bv[u][:,0])**2+(bv[u][:,1]-eyc[1]+.040)**2)/.00022)*(bv[u][:,2]<eyc[2]-.012)
piece('skin',bv[u],[[re[v] for v in f] for f in HF],MI['skin'],skA,scalp[u],np.stack([lips[[bu[v] for v in u]],np.clip(face*.8+nose*.6,0,1)],1),bw[u],morph[:,[bu[v] for v in u]])
piece('shirt',SV,SF,MI['shirt'],shA,np.clip(sdd[2]*2,0,1),np.stack([sdd[0]*2,sdd[1]*2],1),sw)
hb=PV[:,1].min(); piece('shorts',PV,PF_,MI['bottom'],pA,np.clip((PV[:,1]-hb)*4,0,1),np.zeros((len(PV),2)),pw)
piece('skirt',KV,KF,MI['bottom'],kA,np.clip((KV[:,1]-KV[:,1].min())*4,0,1),np.ones((len(KV),2)),kw)
for nme,p in(('shoes',SHO),('socks',SOC)):
    piece(nme,p.V,p.F,np.array(p.E),p.A,0,p.U,p.W)
V_=[];F_=[];U_=[];M_=[]
for v,f,q,near_,uu in EY: b=len(V_);V_+=[*v];F_+=[[b+i for i in x] for x in f];U_+=[*q];M_.append(morph[:,[uu[i] for i in near_]])
piece('eyes',V_,F_,MI['eye'],1.,0,U_,HW*len(V_),np.concatenate(M_,1))
from scipy.spatial import cKDTree as KD
tr=KD(bv); 
def follow(V_): return morph[:,[bu[i] for i in tr.query(np.array(V_))[1]]]
V_=[];F_=[];U_=[]
for v,f,q in BR: b=len(V_);V_+=[*v];F_+=[[b+i for i in x] for x in f];U_+=[*q]
piece('brows',V_,F_,MI['brow'],1.,.5,U_,HW*len(V_),follow(V_))
V_=[];F_=[];M_=[]
for v,f,uu in ([LA[0],LA[2]] if sex=='female' else LA[:0]): b=len(V_);V_+=[*v];F_+=[[b+i for i in x] for x in f];M_.append(morph[:,uu])
if V_: piece('lashes',V_,F_,MI['lash'],1.,0,np.zeros((len(V_),2)),HW*len(V_),np.concatenate(M_,1))
for st in('short','bun','tail','curly','cap','bob','band'):
    p=make(H,st); piece('hair_'+st,p.V,p.F,MI['hair'],p.A,p.E,p.U,p.W)
    if hasattr(p,'tie') and st=='tail': piece('tie',p.tie[0],p.tie[1],MI['cloth'],1.,0,[(0,0)]*len(p.tie[0]),HW*len(p.tie[0]))
v,f=band(H,.44,.66,.030); piece('band',v,f,MI['cloth'],1.,0,[(0,(i%7)/6) for i in range(len(v))],HW*len(v))
v,f,pv,pf=cap(H); a=np.array(v); piece('cap',[*v,*pv],[*f,*[[len(v)+i for i in x] for x in pf]],MI['cloth'],1.,np.array([0.]*len(v)+[1.]*len(pv)),[(0,0)]*(len(v)+len(pv)),HW*(len(v)+len(pv)))
jn={}
def pt(n,p): jn[n]=np.array(p)
for s_,k in(('.R',''),('.L','2')):
    pt('CLAV'+k,sh('clavicle'+s_)); pt('UARM'+k,sh('upperarm01'+s_)); pt('FARM'+k,sh('lowerarm01'+s_)); pt('HAND'+k,sh('wrist'+s_)); pt('THIGH'+k,sh('upperleg01'+s_)); pt('SHIN'+k,sh('lowerleg01'+s_)); pt('FOOT'+k,sh('foot'+s_))
pt('PELVIS',sh('spine05')); pt('SPINE',sh('spine04')); pt('CHEST',sh('spine02')); pt('NECK',sh('neck01')); pt('HEAD',sh('head')); pt('TAIL',np.array([0,H.c[1]+H.half[1]*.30,H.back+.012]))
for k,g in(('',GR),('2',GL)):
    for n in('axis','palm','centre'): pt('GRIP_'+n+k,g[n])
pt('EYE',H.eye)
tot=0
for n,p in out.items(): print(n,len(p['V']),len(p['F'])); tot+=len(p['F'])
import pickle; pickle.dump(dict(pieces=out,joints=jn,mats=MAT,bones=B,faces=[f[0] for f in FACES]),open('/tmp/pp/%s.pkl'%sex,'wb')); print('done',time.time()-t0)
for k,v in jn.items(): print(k,np.round(v,3).tolist(),end='; ')

# ---- Spectators: the same people sitting down, with far fewer triangles
def between(a,b):
    a=a/np.linalg.norm(a); b=np.array(b,float)/np.linalg.norm(b); v=np.cross(a,b); c=a@b; K=np.array([[0,-v[2],v[1]],[v[2],0,-v[0]],[-v[1],v[0],0]]); return np.eye(3)+K+K@K/(1+c)
def seated():
    M={b:(np.eye(3),np.zeros(3)) for b in B}
    def turn(R,j,at): return (R,at-R@j)
    for k,sd in(('',1),('2',-1)):
        T_=between(jn['SHIN'+k]-jn['THIGH'+k],(sd*.10,-.10,-1)); M['THIGH'+k]=turn(T_,jn['THIGH'+k],jn['THIGH'+k]); kn_=M['THIGH'+k][0]@jn['SHIN'+k]+M['THIGH'+k][1]
        S_=between(jn['FOOT'+k]-jn['SHIN'+k],(0,-1,.12)); M['SHIN'+k]=turn(S_,jn['SHIN'+k],kn_); an=M['SHIN'+k][0]@jn['FOOT'+k]+M['SHIN'+k][1]; M['FOOT'+k]=(np.eye(3),an-jn['FOOT'+k])
        U_=between(jn['FARM'+k]-jn['UARM'+k],(sd*.16,-.95,-.22)); M['UARM'+k]=turn(U_,jn['UARM'+k],jn['UARM'+k]); el=M['UARM'+k][0]@jn['FARM'+k]+M['UARM'+k][1]
        for b_ in('FARM','TWIST','HAND'): M[b_+k]=turn(between(jn['HAND'+k]-jn['FARM'+k],(-sd*.42,-.28,-.86)),jn['FARM'+k],el)
    def pose(p):
        o=np.zeros_like(p['V'])
        for c in range(4):
            for b_ in np.unique(p['wi'][:,c]): m=p['wi'][:,c]==b_; R_,t_=M[B[b_]]; o[m]+=p['ww'][m,c][:,None]*(p['V'][m]@R_.T+t_)
        return o
    V_=[];F_=[];m_=[];k=0
    for nme,tris in(('skin',900),('shirt',420),('shorts',300),('socks',80),('shoes',360),('hair_short' if sex=='male' else 'hair_bob',460)):
        p=out[nme]; v=pose(p); mats=[None] if nme!='shoes' else [None]
        o=mesh('dec',v,p['F']); bm=bmesh.new(); bm.from_mesh(o.data); bmesh.ops.remove_doubles(bm,verts=bm.verts[:],dist=.0004); bm.to_mesh(o.data); bm.free()
        md=o.modifiers.new('d','DECIMATE'); md.ratio=min(1,tris/len(o.data.polygons)); v2,f2=back(o,True); bpy.data.objects.remove(o)
        near=cKDTree(v).query(v2)[1]; V_.append(v2); F_+=[[k+i for i in f] for f in f2]; m_.append(p['m'][near]); k+=len(v2)
    V_=np.concatenate(V_); V_[:,1]-=jn['THIGH'][1]-.09
    b1=[{'PELVIS':1.}]*len(V_); piece('sitter',V_,F_,np.concatenate(m_),1.,0,np.zeros((len(V_),2)),b1); print('sitter',len(V_),len(F_))
seated(); pickle.dump(dict(pieces=out,joints=jn,mats=MAT,bones=B,faces=[f[0] for f in FACES]),open('/tmp/pp/%s.pkl'%sex,'wb'))
