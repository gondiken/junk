"""Usage: build.py male|female  ->  $OUT/<sex>.pkl: a body, a football kit draped over it, boots and hair, each in a full and a light version."""
from hair import *; from boot import Boot; import time, pickle
from scipy.spatial import cKDTree as KD, cKDTree
from PIL import Image
sex=sys.argv[1]; bpy.ops.wm.read_factory_settings(use_empty=True)
MAT='skin arm hand shirt bottom sock shoe sole outsole accent lace hair eye brow cloth peak teeth lash'.split(); MI={m:i for i,m in enumerate(MAT)}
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
        # Cloth hangs from the chest; it does not follow the waist in.
        hang=np.maximum.accumulate(s.R[::-1],0)[::-1]; k=.18+.47*np.cos(s.a)**2; s.R=s.R*(1-k)+hang*k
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
        R,z,r=S.at(p); g=np.clip((pit-p[1])/(pit-hem_y),0,1); goal=R+.012+.010*g
        if r<1e-4: continue
        q=goal/r; V[i,0]=p[0]*(1-k)+p[0]*q*k; V[i,2]=p[2]*(1-k)+(z+(p[2]-z)*q)*k
    pin=np.where(V[:,1]>nk[1]-.045,1,0.)*(abs(V[:,0])<.11)
    cb=np.concatenate([bv,PV]); cf=[*bfc,*[[len(bv)+v for v in f] for f in PF_]]
    V,Fc=drape(V,Fc,cb,cf,pin,frames=40,stiff=5,shrink=-.035,gap=.005); V=smooth(V,Fc,.35,1); V=sleeves(V,Fc); V=push(V,Fc,.006)
    return V,Fc
def sleeves(V,Fc):
    """Takes the sleeves in to the arm: a loose one hangs like a wing as soon as the arm goes up."""
    from scipy.sparse import coo_matrix; from scipy.sparse.csgraph import dijkstra
    V=V.copy(); moved=np.zeros(len(V),bool); e=np.array(sorted({(min(f[i],f[(i+1)%len(f)]),max(f[i],f[(i+1)%len(f)])) for f in Fc for i in range(len(f))})); l=np.linalg.norm(V[e[:,0]]-V[e[:,1]],axis=1)
    G=coo_matrix((np.r_[l,l],(np.r_[e[:,0],e[:,1]],np.r_[e[:,1],e[:,0]])),shape=(len(V),len(V))).tocsr(); rim=border(Fc,len(V))
    for s_,k in(('.R',''),('.L','2')):
        a,b=sh('upperarm01'+s_),sh('lowerarm01'+s_); n=b-a; L=np.linalg.norm(n); n/=L; sd=np.sign(a[0])
        # How far along the cloth it is to the cuff tells the sleeve from the shirt.
        cuff=[i for i in np.nonzero(rim)[0] if V[i,0]*sd>abs(a[0])+.02 and V[i,1]>b[1]-.09]; geo=dijkstra(G,indices=cuff,min_only=True); print('cuff',len(cuff),'sleeve',(geo<.14).sum())
        for i,p in enumerate(V):
            if geo[i]>.185: continue
            t=(p-a)@n; c=a+n*np.clip(t,-.02,L); d=p-a-n*t; r=np.linalg.norm(d)
            if r<1e-4: continue
            d/=r; l,_,_,_=bvh.ray_cast(Vector(a+n*max(t,.0)),Vector(d)); rb=min(np.linalg.norm(np.array(l)-(a+n*max(t,0))),.075) if l is not None else .05
            u=np.clip(t/L,0,1); want=rb+.0085+.0075*np.clip((u-.25)/.5,0,1)
            # Only below the arm near the shoulder does the cloth run on into the side of the shirt.
            w=np.clip((.185-geo[i])/.07,0,1); w=w*w*(3-2*w)
            if r>want: V[i]=p-d*(r-want)*w
            elif r<rb+.006: V[i]=p+d*(rb+.006-r)*w
            moved[i]=geo[i]<.14
    global SLEEVE
    X=smooth(V,Fc,.5,3); near=smooth(moved[:,None]*1.,Fc,.6,3); SLEEVE=near[:,0]; return V*(1-near*.8)+X*near*.8
def shorts():
    P,Pf=cut(D,tf,[(np.array([0,waist,0]),np.array([0,1.,0])),(np.array([0,hipj[1]-(hipj[1]-kn[1])*.70,0]),np.array([0,-1.,0]))])
    P,Pf=compact(P,Pf)[:2]; P,Pf=subdiv(P,Pf,1); own=wfrom(P); n=normals(P,Pf); P=P+n*(.008+.040*np.clip((hipj[1]+.06-P[:,1])/.3,0,1))[:,None]
    P,Pf=drape(P,Pf,bv,bfc,(P[:,1]>waist-.03)*1.,frames=32,shrink=-.05,gap=.005); P=push(smooth(P,Pf,.3,1),Pf,.004)
    # Each leg of the shorts stays on its own side, or they are taken for one skirt further on.
    sd=own[:,BI['THIGH']]-own[:,BI['THIGH2']]; to=np.sign((sd*P[:,0]).sum()); m=abs(sd)>.45; g=to*np.sign(sd[m]); P[m,0]=g*np.maximum(g*P[m,0],.008)
    return P,Pf,own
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
PV,PF_,pw=shorts(); SV,SF=shirt(); print('shirt',len(SV),time.time()-t0); print('shorts',len(PV),time.time()-t0)
sw=wfrom(SV)
# The side of the shirt belongs to the trunk, however close the arm hangs to it.
TF=[f for f in bfc if bw[f][:,[BI[b+q] for b in('UARM','FARM','HAND') for q in('','2')]].sum(1).max()<.35]; tb=BVHTree.FromPolygons([Vector(p) for p in bv],TF)
side=np.clip(1-SLEEVE*1.6,0,1)*np.clip((arm_y-.055-SV[:,1])/.03,0,1)
for i in np.nonzero(side)[0]:
    l,_,fi,_=tb.find_nearest(Vector(SV[i])); f=TF[fi]; q=np.array([1/(np.linalg.norm(bv[v]-np.array(l))+1e-4) for v in f]); sw[i]=sw[i]*(1-side[i])+(q[:,None]*bw[f]).sum(0)/q.sum()*side[i]
# The part of the shirt below the waist follows the hips, not the legs
q=sw[:,BI['THIGH']]+sw[:,BI['THIGH2']]; sw[:,BI['PELVIS']]+=q*.75; sw[:,BI['THIGH']]*=.25; sw[:,BI['THIGH2']]*=.25
sw=np.stack([smooth(sw[:,i:i+1],SF,.6,6)[:,0] for i in range(sw.shape[1])],1)
def hemw(V0,F0,w,wd=.012):
    V1,F1=hem(V0,F0,wd); n0=len(V0); k=len(V1)-n0; ed=[]
    # hem adds two vertices for every border vertex, in set order; look the owner up by position
    from scipy.spatial import cKDTree
    _,o=cKDTree(V0).query(V1[n0:]); return V1,F1,np.concatenate([w,w[o]])
SV0,SF0=SV.copy(),SF; SV,SF,sw=hemw(SV,SF,sw,.014); PV,PF_,pw=hemw(PV,PF_,pw)
# Which body faces can never be seen
from scipy.spatial import cKDTree
def covered(V_,F_,deep):
    b=border(F_,len(V_),deep); t=cKDTree(V_); dist,i=t.query(bv); return (dist<.055)&~b[i]
top=covered(SV,SF,5); low=covered(PV,PF_,5)
def under(V_,F_):
    y=SV[:,1].min()+.075; return [f for f in F_ if not all(V_[v][1]>y for v in f)]
PF_=under(PV,PF_); PV,PF_,q=compact(PV,PF_); pw=pw[q]
ank=sh('foot.R')[1]; SOCK=kn[1]-.052
P=Parts()  # everything that belongs to every person
HF=[f for f in bfc if not all(top[v]|low[v] for v in f) and not all(bv[v,1]<SOCK-.03 for v in f)]
def shoes():
    out=Parts()
    for sd,s_ in((1,'.R'),(-1,'.L')):
        fj=sh('foot'+s_); q=bv[(bv[:,1]<.16)&(bv[:,0]*sd>0)]; f=q[q[:,1]<.03]; heel=f[f[:,2]>f[:,2].max()-.02].mean(0); toe=f[f[:,2]<f[:,2].min()+.03].mean(0)
        dr=toe-heel; ang=math.atan2(dr[0],-dr[2])
        for V_,F_,m,U_ in Boot(q,fj,ang,sd).parts:
            ao=np.clip(.45+V_[:,1]*7,.45,1) if m!='outsole' else .5
            # The rim gives with the ankle.
            up=np.clip((V_[:,1]-.062)/.05,0,1)*.45; w=np.zeros((len(V_),len(BI))); a='' if sd>0 else '2'
            w[:,BI['SHIN'+a]]=up; w[:,BI['FOOT'+a]]=1-up
            out.add(V_,F_,ao,MI[m],[*w],U_)
    return out
SHO=shoes()
def socks():
    """Up to just under the knee, over a shin guard, with the top turned down."""
    out=Parts(); seg=26; n=17
    for sd,s_ in((1,'.R'),(-1,'.L')):
        f0,k0=sh('foot'+s_),sh('lowerleg01'+s_); V=[];F_=[]
        for j in range(n):
            t=j/(n-1); y=.058+(SOCK-.058)*min(1,t*1.07); q=bv[(abs(bv[:,1]-y)<.035)&(bv[:,0]*sd>0)&(bv[:,2]>-.09)]; c=(q.max(0)+q.min(0))/2; u=(y-ank)/(SOCK-ank)
            for i in range(seg):
                a=2*math.pi*i/seg; dv=np.array([math.sin(a),0,-math.cos(a)]); o=np.array([c[0],y,c[2]]); l,_,_,_=bvh.ray_cast(Vector(o),Vector(dv)); r=np.linalg.norm(np.array(l)-o) if l is not None else .04
                g=.007*max(0,-dv[2])**.7*math.sin(np.clip((u-.12)/.72,0,1)*math.pi)**.5
                r=min(r,.078)+.0042+g+(.0035 if .84<t<.985 else 0)-(.005 if t>.985 else 0); V.append(o+dv*r)
        for j in range(n-1):
            for i in range(seg): F_.append((j*seg+i,j*seg+(i+1)%seg,(j+1)*seg+(i+1)%seg,(j+1)*seg+i))
        V=np.array(V); w=wfrom(V); out.add(V,[f[::-1] for f in F_],1.,MI['sock'],[*w],[(i/seg,j/(n-1)) for j in range(n) for i in range(seg)])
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
for name,fn in FACES+MOODS:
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
for q in range(len(FACES)): morph[q]=((morph[q]-morph[q][sidx].mean(0)*np.clip(hw[:len(morph[q])],0,1))*(1-g[:len(morph[q])]))
print('morphs',[round(float(abs(q).max()),3) for q in morph])
# ---- Output: pieces in two weights, each point with its normal from the full shape
out={}
def along(V_,wi):
    """How far round-the-body lines have climbed: height on the trunk and legs, distance from the shoulder on the arms."""
    s_=V_[:,1]+V_[:,2]*.22
    for k,q in(('','.R'),('2','.L')):
        a,b=sh('upperarm01'+q),sh('wrist'+q); n=(b-a)/np.linalg.norm(b-a); arm=np.isin(wi[:,0],[BI['UARM'+k],BI['FARM'+k],BI['HAND'+k]]); s_=np.where(arm,1.4-(V_-a)@n,s_)
    return s_
def light(V_,F_,tris,keep=None):
    if len(F_)<=tris: return V_,F_
    o=mesh('dec',V_,F_); bm=bmesh.new(); bm.from_mesh(o.data); bmesh.ops.remove_doubles(bm,verts=bm.verts[:],dist=.0003); bmesh.ops.triangulate(bm,faces=bm.faces[:]); bm.to_mesh(o.data); bm.free()
    md=o.modifiers.new('d','DECIMATE'); md.ratio=min(1,tris/len(o.data.polygons)); v,f=back(o,True); bpy.data.objects.remove(o); return v,np.array(f)
def piece(name,V_,F_,mat,ao_,e,uv_,w,mo=None,lod=(0,0),nrm=None):
    tri=np.array([(f[0],f[i],f[i+1]) for f in F_ for i in range(1,len(f)-1) if len({f[0],f[i],f[i+1]})==3])
    V_=np.array(V_,float); n_=len(V_)
    if isinstance(w,list): w=np.array([[x.get(b,0) for b in B] if isinstance(x,dict) else x for x in w])
    w=np.array(w); N_=nrm if nrm is not None else normals(V_,tri)
    full_=lambda x:np.broadcast_to(x,(n_,)).astype(float)
    at=np.concatenate([w,full_(mat)[:,None],full_(ao_)[:,None],full_(e)[:,None],np.array(uv_,float).reshape(-1,2)],1); mo=np.zeros((len(FACES)+len(MOODS),n_,3)) if mo is None else mo
    for k in(0,1):
        v,f=light(V_,tri,lod[k]) if lod[k] else (V_,tri)
        d,i=KD(V_).query(v,k=4); q=1/(d+1e-5); q/=q.sum(1,keepdims=True)
        near=i[:,0]
        # Neighbours on the other side of a thin piece must not be mixed in
        nn=N_[near]; same=(np.einsum('ijk,ik->ij',N_[i],nn)>.3)*q; same/=same.sum(1,keepdims=True); nn=(N_[i]*same[:,:,None]).sum(1); nn/=np.linalg.norm(nn,axis=1,keepdims=True)+1e-9
        W_=(w[i]*same[:,:,None]).sum(1); wi=np.argsort(-W_,1)[:,:4]; ww=np.take_along_axis(W_,wi,1); ww/=ww.sum(1,keepdims=True)
        a_=at[near]; g=len(B); ao2=(at[i][:,:,g+1]*same).sum(1); uv2=(at[i][:,:,g+3:]*same[:,:,None]).sum(1) if name not in('eyes',) else a_[:,g+3:]
        out[name+str(k)]=dict(V=v,F=np.array(f),N=nn,m=a_[:,g],ao=ao2,e=a_[:,g+2],uv=uv2,wi=wi,ww=ww,s=along(v,wi),mo=mo[:,near])
        print(name,k,len(v),len(f))
HW=[{'HEAD':1.}]
face=np.zeros(len(u)); eyc=H.eye
for sd in(-1,1):
    c=eyc+np.array([sd*.040,-.036,0]); q=bv[u]-c; face=np.maximum(face,np.exp(-(q[:,0]**2+q[:,1]**2)/.0005)*(bv[u][:,2]<eyc[2]+.03))
nose=np.exp(-((bv[u][:,0])**2+(bv[u][:,1]-eyc[1]+.040)**2)/.00022)*(bv[u][:,2]<eyc[2]-.012)
wu=bw[u]; top_=np.argmax(wu,1); arm=np.isin(top_,[BI[x] for x in('UARM','FARM','UARM2','FARM2')]); hand=np.isin(top_,[BI['HAND'],BI['HAND2']])
mouthin=[]; sm=np.where(hand,MI['hand'],np.where(arm,MI['arm'],MI['skin'])); nb=normals(bv,bfc)[u]; isH=(bv[u][:,1]>nk[1]-.07)&(abs(bv[u][:,0])<.2)

# The inside of the mouth: whatever has lips or cheeks in front of it.
lipv=[i for i,v in enumerate(u) if lips[bu[v]]>.5]; lc=bv[u][lipv]; lz=lc[:,2].min()
for i,v in enumerate(u):
    p=bv[v]
    if isH[i] and abs(p[0])<.035 and lc[:,1].min()-.02<p[1]<lc[:,1].max()+.02 and lz+.010<p[2]<lz+.075:
        l,_,_,_=bvh.ray_cast(Vector(p+np.array([0,0,-.0015])),Vector((0,0,-1.)))
        if l is not None and p[2]-l[2]>.004: sm[i]=MI['teeth']; mouthin.append(i)
print('inside of the mouth',len(mouthin))
uvs=np.stack([lips[[bu[v] for v in u]],np.clip(face*.8+nose*.6,0,1)],1); uvs[mouthin,0]=2.; uvs[np.array([sum(Wraw['finger1-%d%s'%(k,q)][bu[v]] for k in(1,2,3) for q in('.R','.L')) for v in u])>.3,0]=-1.; mu=morph[:,[bu[v] for v in u]]; hf=[[re[v] for v in f] for f in HF]
for nme,sel,lod in(('head',isH,(0,560)),('limbs',~isH,(2600,640))):
    ff=[f for f in hf if all(sel[v] for v in f)]; ids=sorted({v for f in ff for v in f}); r_={v:i for i,v in enumerate(ids)}
    piece(nme,bv[u][ids],[[r_[v] for v in f] for f in ff],sm[ids],skA[ids],scalp[u][ids],uvs[ids],wu[ids],mu[:,ids],lod,nb[ids])
piece('shirt',SV,SF,MI['shirt'],shA,np.clip(sw[:,BI['UARM']]+sw[:,BI['UARM2']]+sw[:,BI['FARM']]+sw[:,BI['FARM2']],0,1),np.stack([sdd[0]*2,sdd[1]*2],1),sw,lod=(3400,760))
hb=PV[:,1].min(); piece('shorts',PV,PF_,MI['bottom'],pA,np.clip((PV[:,1]-hb)*4,0,1),np.zeros((len(PV),2)),pw,lod=(1500,320))
sw_=[]
toe_z=(sh('toe1-1.R')[2]+sh('toe3-1.R')[2])/2
for v,w_ in zip(SHO.V,SHO.W):
    k=np.clip((toe_z+.012-v[2])/.03,0,1); b_='FOOT' if w_[BI['FOOT']]>w_[BI['FOOT2']] else 'FOOT2'; w_=np.array(w_); w_[BI[b_.replace('FOOT','TOE')]]=w_[BI[b_]]*k; w_[BI[b_]]*=1-k; sw_.append(w_)
piece('boots',SHO.V,SHO.F,np.array(SHO.E),SHO.A,0,SHO.U,sw_,lod=(3000,420))
piece('socks',SOC.V,SOC.F,np.array(SOC.E),SOC.A,0,SOC.U,SOC.W,lod=(1500,260))
V_=[];F_=[];U_=[];M_=[]
for v,f,q,near_,uu in EY: b=len(V_);V_+=[*v];F_+=[[b+i for i in x] for x in f];U_+=[*q];M_.append(morph[:,[uu[i] for i in near_]])
piece('eyes',V_,F_,MI['eye'],1.,0,U_,HW*len(V_),np.concatenate(M_,1),lod=(0,60))
tr=KD(bv)
def follow(V_): return morph[:,[bu[i] for i in tr.query(np.array(V_))[1]]]
V_=[];F_=[];U_=[]
for v,f,q in BR: b=len(V_);V_+=[*v];F_+=[[b+i for i in x] for x in f];U_+=[*q]
piece('brows',V_,F_,MI['brow'],1.,.5,U_,HW*len(V_),follow(V_),lod=(0,40))
for nme,gs,mt in(('teeth',('helper-upper-teeth','helper-lower-teeth'),'teeth'),('lashes',('helper-l-eyelashes-2','helper-r-eyelashes-2'),'lash')):
    V_=[];F_=[];U_=[];M_=[]
    for g in gs:
        v,f,u_=compact(D,[F[i] for i in group(g)]); b=len(V_); V_+=[*v]; F_+=[[b+i for i in x] for x in f]; U_+=[(1. if 'tongue' in g else 0.,0.)]*len(v); M_.append(morph[:,u_])
    piece(nme,V_,F_,MI[mt],1.,0,U_,HW*len(V_),np.concatenate(M_,1),lod=(900,60))
for st in('short','curly','bun','tail','crop','quiff','cap','band','bob'):
    p=make(H,st)
    if hasattr(p,'tie') and st=='tail': p.add(p.tie[0],p.tie[1],1.,0,{'HEAD':1.})
    w_=[{'HEAD':1.} if 'TAIL' in x else x for x in p.W]; mt=np.full(len(p.V),float(MI['hair'])); 
    if st=='tail': mt[-len(p.tie[0]):]=MI['cloth']
    if st=='band': v,f=band(H,.44,.66,.030); n0=len(p.V); p.add(v,f,1.,0,{'HEAD':1.}); w_+=[{'HEAD':1.}]*len(v); mt=np.concatenate([mt,np.full(len(v),float(MI['cloth']))])
    if st=='cap':
        v,f,pv,pf=cap(H); p.add(v,f,1.,0,{'HEAD':1.}); p.add(pv,pf,1.,1.,{'HEAD':1.}); w_+=[{'HEAD':1.}]*(len(v)+len(pv)); mt=np.concatenate([mt,np.full(len(v),float(MI['cloth'])),np.full(len(pv),float(MI['peak']))])
    piece('hair_'+st,p.V,p.F,mt,p.A,p.E,p.U,w_,lod=(4200,620))
jn={}
def pt(n,p): jn[n]=np.array(p)
for s_,k in(('.R',''),('.L','2')):
    for a,b in(('CLAV','clavicle'),('UARM','upperarm01'),('FARM','lowerarm01'),('HAND','wrist'),('THIGH','upperleg01'),('SHIN','lowerleg01'),('FOOT','foot')): pt(a+k,sh(b+s_))
    pt('TOE'+k,(sh('toe1-1'+s_)+sh('toe3-1'+s_))/2); pt('FINGER'+k,sh('finger3-1'+s_)); pt('PALM'+k,(GR if k=='' else GL)['palm'])
pt('PELVIS',sh('spine05')); pt('SPINE',sh('spine04')); pt('CHEST',sh('spine02')); pt('NECK',sh('neck01')); pt('HEAD',sh('head')); pt('EYE',H.eye); pt('TOP',np.array([0,H.top,H.c[2]]))
OUT=os.environ.get('OUT','/tmp/fp'); os.makedirs(OUT,exist_ok=True)
pickle.dump(dict(pieces=out,joints=jn,mats=MAT,bones=B,faces=[f[0] for f in FACES]),open('%s/%s.pkl'%(OUT,sex),'wb')); print('done',time.time()-t0)
for k,v in jn.items(): print(k,np.round(v,3).tolist(),end='; ')
