import numpy as np,json,os
R=os.getcwd()+'/mh/'
def load():
    V=[];VT=[];F=[];FT=[];G=[];g=''
    for l in open(R+'base.obj'):
        p=l.split()
        if not p: continue
        if p[0]=='v':V.append([float(x) for x in p[1:4]])
        elif p[0]=='vt':VT.append([float(x) for x in p[1:3]])
        elif p[0]=='g':g=p[1]
        elif p[0]=='f':
            q=[x.split('/') for x in p[1:]]
            F.append([int(x[0])-1 for x in q]);FT.append([int(x[1])-1 for x in q]);G.append(g)
    return np.array(V),np.array(VT),np.array(F),np.array(FT),np.array(G)
def target(name):
    I=[];D=[]
    for l in open(R+'targets/'+name+'.target'):
        if l[0]=='#' or not l.strip():continue
        p=l.split();I.append(int(p[0]));D.append([float(x) for x in p[1:4]])
    return np.array(I,int),np.array(D).reshape(-1,3)
def morph(V,spec):
    V=V.copy()
    for n,w in spec.items():
        names=[n.replace('@','l'),n.replace('@','r')] if '@' in n else [n]
        for m in names:
            i,d=target(m); V[i]+=w*d
    return V
SK=json.load(open(R+'rigs/default.mhskel'))
W=json.load(open(R+'rigs/default_weights.mhw'))['weights']
def joints(V): return {k:V[v].mean(0) for k,v in SK['joints'].items()}
def order():
    done=[];b=SK['bones']
    while len(done)<len(b):
        for k,x in b.items():
            if k not in done and (not x['parent'] or x['parent'] in done): done.append(k)
    return done
ORD=order()
def bvh():
    names=[];ch=[];rows=[];stack=[];mot=False
    L=open(R+'poseunits/face-poseunits.bvh').read().split('\n');
    for l in L:
        p=l.split()
        if not p:continue
        if mot:
            try: rows.append([float(x) for x in p])
            except: pass
            continue
        if p[0] in('ROOT','JOINT'):names.append(p[1])
        elif p[0]=='CHANNELS':ch.append(p[2:])
        elif p[0]=='MOTION':mot=True
    rows=[r for r in rows if len(r)>5]
    return names,ch,np.array(rows)
def rot(ax,a):
    a=np.radians(a);c,s=np.cos(a),np.sin(a)
    return {'X':np.array([[1,0,0],[0,c,-s],[0,s,c]]),'Y':np.array([[c,0,s],[0,1,0],[-s,0,c]]),'Z':np.array([[c,-s,0],[s,c,0],[0,0,1]])}[ax]
_B=None
def unit_rots(units):
    """{unit:weight} -> {bone: 3x3 } by rotation vectors added"""
    global _B
    from scipy.spatial.transform import Rotation as Ro
    if _B is None:_B=bvh()
    n,ch,rows=_B;fm=json.load(open(R+'poseunits/face-poseunits.json'))['framemapping']
    acc={}
    for u,w in units.items():
        for uu in ([u.replace('@','Left'),u.replace('@','Right')] if '@' in u else [u]):
            r=rows[fm.index(uu)];k=0
            for name,c in zip(n,ch):
                M=np.eye(3)
                for a in c:
                    if a.endswith('rotation'):M=M@rot(a[0],r[k])
                    k+=1
                v=Ro.from_matrix(M).as_rotvec()
                if np.abs(v).sum()>1e-6: acc[name]=acc.get(name,0)+w*v
    return {k:Ro.from_rotvec(v).as_matrix() for k,v in acc.items()}
def pose(V,rots,extra=None):
    """rots: bone->3x3 (axis aligned, parent frame). returns posed V and bone transforms"""
    J=joints(V);T={}
    for b in ORD:
        x=SK['bones'][b];h=J[x['head']];Rm=rots.get(b,np.eye(3))
        M=np.eye(4);M[:3,:3]=Rm;M[:3,3]=h-Rm@h
        T[b]=(T[x['parent']]@M) if x['parent'] else M
    out=np.zeros_like(V);tot=np.zeros(len(V));Vh=np.c_[V,np.ones(len(V))]
    for b,lw in W.items():
        if b not in T or not lw:continue
        a=np.array(lw);i=a[:,0].astype(int);w=a[:,1]
        out[i]+=w[:,None]*(Vh[i]@T[b].T)[:,:3];tot[i]+=w
    m=tot<1e-6;out[~m]/=tot[~m][:,None];out[m]=V[m]
    return out,T
# ---- posing by where limbs point
def nz(v): v=np.array(v,float);return v/np.linalg.norm(v)
def frame(a,b):
    x=nz(a);z=nz(np.cross(a,b));return np.c_[x,np.cross(z,x),z]
def solve(V,glob,loc=None):
    """glob: bone -> absolute 3x3, others follow their parent (times loc)"""
    J=joints(V);T={};loc=loc or {}
    for b in ORD:
        x=SK['bones'][b];h=J[x['head']];p=T[x['parent']] if x['parent'] else np.eye(4)
        Rm=glob[b] if b in glob else p[:3,:3]@loc.get(b,np.eye(3))
        M=np.eye(4);M[:3,:3]=Rm;M[:3,3]=(p[:3,:3]@h+p[:3,3])-Rm@h;T[b]=M
    return T
def skin(V,T):
    out=np.zeros_like(V);tot=np.zeros(len(V));Vh=np.c_[V,np.ones(len(V))]
    for b,lw in W.items():
        if b not in T or not lw:continue
        a=np.array(lw);i=a[:,0].astype(int);w=a[:,1];out[i]+=w[:,None]*(Vh[i]@T[b].T)[:,:3];tot[i]+=w
    m=tot<1e-6;out[~m]/=tot[~m][:,None];out[m]=V[m];return out
def axang(ax,deg):
    from scipy.spatial.transform import Rotation as Ro
    return Ro.from_rotvec(nz(ax)*np.radians(deg)).as_matrix()
def half(A,B,t=.5):
    from scipy.spatial.transform import Rotation as Ro
    return A@Ro.from_rotvec(Ro.from_matrix(A.T@B).as_rotvec()*t).as_matrix()
def body_pose(V,spec):
    """spec: torso (rx,ry,rz) deg, head, armL/armR=(upper dir, lower dir, hand dir, palm normal, curl list or number, thumb), legL/legR=(upper,lower,toe dir), hips"""
    J=joints(V);B=SK['bones'];h=lambda b:J[B[b]['head']];g={}
    from scipy.spatial.transform import Rotation as Ro
    E=lambda r:Ro.from_euler('YXZ',[r[1],r[0],r[2]],degrees=True).as_matrix()
    hip=E(spec.get('hips',(0,0,0)));tor=hip@E(spec.get('torso',(0,0,0)));g['root']=hip
    sp=['spine05','spine04','spine03','spine02','spine01']
    for i,b in enumerate(sp):g[b]=half(hip,tor,(i+1)/5)
    hd=tor@E(spec.get('head',(0,0,0)))
    for i,b in enumerate(['neck01','neck02','neck03','head']):g[b]=half(tor,hd,(i+1)/4)
    for s in 'LR':
        a=spec.get('arm'+s)
        if a:
            ud,ld,hdn,pal,curl=a[:5];cl=spec.get('clav'+s,0);sx=1 if s=='L' else -1
            g['clavicle.'+s]=g['shoulder01.'+s]=tor@axang((0,0,1),sx*cl)
            U0=h('lowerarm01.'+s)-h('upperarm01.'+s);L0=h('wrist.'+s)-h('lowerarm01.'+s)
            U=frame(ud,ld)@frame(U0,L0).T;g['upperarm01.'+s]=half(g['clavicle.'+s],U,.75);g['upperarm02.'+s]=U
            g['upperarm01.'+s]=U
            Lg=frame(ld,-np.array(ud))@frame(L0,-U0).T;H0=h('finger3-1.'+s)-h('wrist.'+s);K=h('finger5-1.'+s)-h('finger2-1.'+s)
            pn0=nz(np.cross(H0,K))*(1 if s=='R' else -1)   # out of the palm
            if np.dot(pn0,h('finger1-3.'+s)-h('finger1-1.'+s))<0 : pn0=pn0
            H=frame(hdn,pal)@frame(H0,pn0).T;g['lowerarm01.'+s]=Lg
            # twist shared along the forearm
            g['lowerarm02.'+s]=half(Lg,frame(ld,H@pn0)@frame(L0,pn0).T,.6);g['wrist.'+s]=H
            for f in range(2,6):
                c=curl[f-2] if hasattr(curl,'__len__') else curl;c=c if hasattr(c,'__len__') else (c*.85,c,c*.7);ac=0
                fd=h(f'finger{f}-2.{s}')-h(f'finger{f}-1.{s}');ax=np.cross(fd,pn0);g[f'metacarpal{f-1}.{s}']=H
                spd=spec.get('spread'+s,0)*(f-3.5)*sx
                for k in(1,2,3):ac+=c[k-1];g[f'finger{f}-{k}.{s}']=H@axang(pn0,spd)@axang(ax,ac)
            tq=a[5] if len(a)>5 else (0,0,0)
            td=h('finger1-2.'+s)-h('finger1-1.'+s);R1=H@axang(H0,tq[0]*sx)@axang(pn0,tq[1]*sx);g['finger1-1.'+s]=R1
            tax=np.cross(td,h('finger2-1.'+s)-h('finger1-2.'+s));g['finger1-2.'+s]=R1@axang(tax,tq[2]*.6);g['finger1-3.'+s]=R1@axang(tax,tq[2])
        l=spec.get('leg'+s)
        if l:
            ud,ld,toe=l[:3];U0=h('lowerleg01.'+s)-h('upperleg01.'+s);L0=h('foot.'+s)-h('lowerleg01.'+s);f0=np.array([0,0,1.])
            fw=np.array(l[3]) if len(l)>3 else np.array(toe)*[1,0,1]
            fo=l[4] if len(l)>4 else fw
            U=frame(ud,fw)@frame(U0,f0).T;g['pelvis.'+s]=hip;g['upperleg01.'+s]=half(hip,U,.8);g['upperleg01.'+s]=U;g['upperleg02.'+s]=U
            Lg=frame(ld,fw)@frame(L0,f0).T;g['lowerleg01.'+s]=Lg;g['lowerleg02.'+s]=Lg
            t0=np.array([.18 if s=='L' else -.18,0,1.]);g['foot.'+s]=frame(toe,l[5] if len(l)>5 else (0,1,0))@frame(t0,(0,1,0)).T
    return g
