from person import *
class Head:
    def __init__(s,V,Fc,d,sex):
        """V,Fc: body mesh; d: full vertices for landmarks."""
        s.eye=(d[verts(group('helper-l-eye'))].mean(0)+d[verts(group('helper-r-eye'))].mean(0))/2
        hj=joint(d,'head'); s.hj=hj
        hv=V[(V[:,1]>hj[1]-.02)&(abs(V[:,0])<.125)]
        s.top=hv[:,1].max(); s.front=hv[:,2].min(); s.back=hv[:,2].max(); s.c=np.array([0,s.eye[1]+.25*(s.top-s.eye[1]),(s.front+s.back)/2+.004])
        s.half=np.array([hv[abs(hv[:,1]-s.eye[1]-.05)<.02][:,0].max(),s.top-s.c[1],(s.back-s.front)/2])
        # Skull without ears: head vertices smoothed
        ear=(abs(V[:,0])>s.half[0]*.93)&(V[:,1]<s.eye[1]+.045)&(V[:,1]>s.eye[1]-.075)&(V[:,2]>s.eye[2]+.045)
        s.ear=ear
        X=smooth(V,Fc,1,14,mask=ear); X=smooth(X,Fc,.5,3); q=normals(X,Fc); X=X+q*(np.clip(((V-X)*q).sum(1),0,.02)*(~ear)*(V[:,1]>hj[1]-.05))[:,None]
        keep=[f for f in Fc if all(V[v,1]>hj[1]-.14 for v in f)]
        s.X=X; s.n=normals(X,Fc); s.F=keep
        s.bvh=BVHTree.FromPolygons([Vector(p) for p in X],keep)
        # Garment shoulders push long hair outwards too
    def near(s,p):
        l,n,_,_=s.bvh.find_nearest(Vector(p)); return np.array(l),np.array(n)
    def phi(s,p): return math.atan2(abs(p[0]-s.c[0]),-(p[2]-s.c[2]))
    def line(s,ph):
        xs=[0,.45,.75,1.05,1.22,1.36,1.46,1.62,1.95,2.2,2.5,3.2]; ys=[.60,.585,.50,.36,.16,-.12,.02,.17,.15,-.25,-.58,-.66]
        return np.interp(ph,xs,ys)
    def u(s,p): return (p[1]-s.eye[1])/(s.top-s.eye[1])
    def grows(s,p,m=0): return s.u(p)>s.line(s.phi(p))+m
    def roots(s,n,seed,m=0.02):
        r=np.random.RandomState(seed); fs=[f for f in s.F if s.grows(s.X[f].mean(0),m)]
        tri=[(f[0],f[i],f[i+1]) for f in fs for i in range(1,len(f)-1)]; A=np.array([np.linalg.norm(np.cross(s.X[b]-s.X[a],s.X[c]-s.X[a])) for a,b,c in tri]); 
        # Even spacing by dart throwing
        out=[];cd=np.cumsum(A)/A.sum(); rad=math.sqrt(A.sum()/2/n)*.80
        for _ in range(n*40):
            a,b,c=tri[min(len(tri)-1,np.searchsorted(cd,r.rand()))]; x,y=r.rand(2)
            if x+y>1: x,y=1-x,1-y
            p=s.X[a]*(1-x-y)+s.X[b]*x+s.X[c]*y
            if all(np.linalg.norm(p-q)>rad for q in out): out.append(p)
            if len(out)>=n: break
        return out
class Parts:
    """Collects vertices with material, shade and an extra value."""
    def __init__(s): s.V=[];s.F=[];s.A=[];s.E=[];s.W=[];s.U=[]
    def add(s,V,F,ao,e,w,uv=None):
        b=len(s.V); s.V+=[np.array(v) for v in V]; s.F+=[[b+i for i in f] for f in F]
        s.A+=list(np.broadcast_to(ao,(len(V),))); s.E+=list(np.broadcast_to(e,(len(V),))); s.W+=[w]*len(V) if isinstance(w,dict) else w
        s.U+=list(uv) if uv is not None else [(0,0)]*len(V)
def clump(P,path,nrm,width,thick,e,w,taper=.75,round_=False):
    n=len(path); V=[];U=[];A=[]
    for i,p in enumerate(path):
        t=i/(n-1); d=path[min(n-1,i+1)]-path[max(0,i-1)]; d/=np.linalg.norm(d)+1e-9
        s=np.cross(d,nrm[i]); s/=np.linalg.norm(s)+1e-9; up=np.cross(s,d)
        k=(1-t**2.6*taper)*(.55+.45*min(1,t*5)) ; ww=width*k/2; h=thick*k
        if i==n-1: ww*=.25;h*=.3
        V+=[p-s*ww-up*h*.35,p-s*ww*.45+up*h*.75,p+s*ww*.45+up*h*.75,p+s*ww-up*h*.35]; U+=[(0,t),(.33,t),(.67,t),(1,t)]; A+=[.50+.5*min(1,t*2.2)]*4
        A[-4]*=.72;A[-1]*=.72
    F=[]
    for i in range(n-1):
        for j in range(3): a=i*4+j; F.append([a,a+4,a+5,a+1])
        if round_: a=i*4; F.append([a+3,a+7,a+4,a])
    P.add(V,F,A,e,w,U)
H1={'HEAD':1.}
def strand(h,p,dirf,length,seg,off,lift,fall=0,rnd=None,hang=False):
    path=[];nr=[]; st=length/seg; q=np.array(p); l,n=h.near(q)
    for i in range(seg+1):
        t=i/seg; o=off+lift*math.sin(min(1,t*1.15)*math.pi*.62)
        l,n=h.near(q); out=(q-l)@n
        if hang and h.u(q)<.15 and out>o: pos=q.copy()
        else: pos=l+n*o
        path.append(pos); nr.append(n)
        d=dirf(pos,n,t)
        if not hang or h.u(q)>.15: d=d-n*(d@n)
        d=d+np.array([0,-fall*t,0]); d/=np.linalg.norm(d)+1e-9; q=pos+d*st
    return path,nr
def scalp(h,P,off,m=0,shade=.75,e=.5):
    f=[f for f in h.F if h.grows(h.X[f].mean(0),m)]
    u=sorted({v for x in f for v in x}); r={v:i for i,v in enumerate(u)}
    edge=border([[r[v] for v in x] for x in f],len(u))
    P.add([h.X[v]+h.n[v]*(off*(0.15 if edge[i] else 1)) for i,v in enumerate(u)],[[r[v] for v in x] for x in f],shade,e,H1,[(.5,.3)]*len(u))
def radial(h,crown):
    def f(p,n,t):
        d=p-crown; return d/(np.linalg.norm(d)+1e-6)
    return f
def make(h,style,seed=3):
    P=Parts(); r=np.random.RandomState(seed); c=h.c; H=h.half
    crown=np.array([.012,h.top,c[2]+H[2]*.30]); tie=np.array([0,c[1]+H[1]*.30,h.back+.012])
    def E(): return float(np.clip(.5+.23*r.randn(),0,1))
    if style in('short','band','cap','quiff','crop'):
        scalp(h,P,.006)
        for p in h.roots(260,seed):
            u=h.u(p);ph=h.phi(p)
            if style=='cap' and u>.36: continue
            topness=np.clip((u-.45)/.4,0,1)
            base=radial(h,crown)
            def D(q,n,t,p=p,tp=topness):
                d=base(q,n,t)*(1-.35*tp)+np.array([.55*tp,0,-.35*tp])
                if h.u(q)<.55: d=d+np.array([0,-1.2,.25])
                return d+ .12*r.randn(3)
            L=(.030+.030*topness)*(1+.25*r.randn()) ; lift=.004+.016*topness*(1 if style=='short' else .6)
            if ph<.7 and style=='short': lift+=.010
            if style=='quiff': L*=1+1.1*topness*(ph<1.3); lift+=.026*topness*(1 if ph<1.1 else .3)
            if style=='crop': L*=.55; lift*=.25
            pa,nr=strand(h,p,D,max(.014,L),4,.004 if style!='crop' else .002,lift)
            clump(P,pa,nr,.017+.005*r.rand(),.0065,E(),H1)
    elif style=='curly':
        scalp(h,P,.010)
        for p in h.roots(190,seed,.03):
            l,n=h.near(p); u=h.u(p); R=.0085+.003*r.rand(); a0=r.rand()*6.28
            t1=np.cross(n,[.3,1,.2]);t1/=np.linalg.norm(t1);t2=np.cross(n,t1); L=.022+.018*np.clip(u,0,1)
            pa=[];nr=[]; dr=np.array([0,-.35,0])+.35*r.randn(3)
            for i in range(9):
                t=i/8; a=a0+t*6.28*1.35; rr=R*(1-.35*t); q=l+n*(.006+L*t)+dr*L*t*t+t1*math.cos(a)*rr+t2*math.sin(a)*rr
                pa.append(q); nr.append(t1*math.cos(a)+t2*math.sin(a)+n*.4)
            clump(P,pa,nr,.0125,.0055,E(),H1,taper=.5,round_=True)
    elif style in('tail','bun'):
        scalp(h,P,.006)
        for p in h.roots(230,seed,.0):
            def D(q,n,t):
                d=tie-q; return d/(np.linalg.norm(d)+1e-6)+.05*r.randn(3)
            dist=np.linalg.norm(tie-p)
            pa,nr=strand(h,p,D,dist*1.02+.004,9,.003,.007+.006*r.rand())
            clump(P,pa,nr,.015+.006*r.rand(),.0048,E(),H1,taper=.35)
        if style=='bun':
            R=.040
            for i in range(90):
                a=r.rand()*6.28;b=r.rand()*6.28; pa=[];nr=[]
                for k in range(8):
                    th=a+k*.32; ph=b+k*.22; rr=.021+.017*math.cos(ph); 
                    q=tie+np.array([math.cos(th)*rr,.012+math.sin(th)*rr,.020+.016*math.sin(ph)]); pa.append(q); nr.append(np.array([math.cos(th)*math.cos(ph),math.sin(th)*math.cos(ph),math.sin(ph)]))
                clump(P,pa,nr,.013,.006,E(),H1,taper=.3)
        else:
            for i in range(80):
                a=r.rand()*6.28; rr=math.sqrt(r.rand()); ofs=np.array([math.cos(a)*rr,math.sin(a)*rr*.8]); L=.24+.07*r.rand(); pa=[];nr=[];ww=[]
                for k in range(10):
                    t=k/9; s=.011+.024*math.sin(min(1,t*1.5)*math.pi*.5)*(1-.55*t*t)
                    cen=tie+np.array([0,.010+.018*math.sin(t*3.0)-L*t*t*.95-.03*t,.010+.062*math.sin(min(1,t*1.4)*math.pi/2)*(1-.25*t)])
                    pa.append(cen+np.array([ofs[0]*s,ofs[1]*s*(1-t)*.8,ofs[1]*s])); nr.append(np.array([ofs[0],.2,ofs[1]+.15]))
                n0=len(P.V); clump(P,pa,nr,.016,.006,E(),H1,taper=.8)
                for j in range(len(P.V)-n0): 
                    t=(j//4)/9; P.W[n0+j]={'HEAD':max(0,1-t*2.2),'TAIL':min(1,t*2.2)}
        # Hair tie
        a=np.linspace(0,2*math.pi,17)[:-1]; V=[];F=[]
        for i,x in enumerate(a):
            for j in range(6):
                y=j/6*2*math.pi; rr=.0145+.0055*math.cos(y); V.append(tie+np.array([math.cos(x)*rr,.010+math.sin(x)*rr,.008+.006*math.sin(y)])); F.append([i*6+j,((i+1)%16)*6+j,((i+1)%16)*6+(j+1)%6,i*6+(j+1)%6])
        P.tie=(V,F)
    elif style=='bob':
        scalp(h,P,.007)
        part=np.array([.028,h.top,c[2]])
        for layer,(cnt,offs) in enumerate(((150,.006),(170,.013))):
            for p in h.roots(cnt,seed+layer,.02):
                side=1 if p[0]>part[0] else -1
                def D(q,n,t,side=side):
                    d=np.array([side*.8*max(0,h.u(q)-.1),-1.0,.18 if q[2]<c[2] else -.05]); 
                    if q[2]<h.eye[2]+.055 and h.u(q)<.75: d=d+np.array([side*.9,0,.55])
                    return d+.05*r.randn(3)
                end=h.eye[1]-.098+.010*r.randn(); L=max(.05,(p[1]-end)*1.22+.03*(1-abs(p[0])/H[0])*(h.u(p)>.7))
                pa,nr=strand(h,p,D,L,11,offs,.012,hang=True)
                pa=[np.array([q[0],max(q[1],end-.012*(1 if i<11 else 1.3)),q[2]]) for i,q in enumerate(pa)]
                clump(P,pa,nr,.021+.006*r.rand(),.0062,E(),H1,taper=.30)
    return P
def band(h,y0,y1,off,rows=5,seg=48,bulge=.004):
    """A strip round the head between two heights (as shares of eye to crown)."""
    V=[];F=[]
    for i in range(seg):
        a=2*math.pi*i/seg; d=np.array([math.sin(a),0,-math.cos(a)])
        for j in range(rows+2):
            jj=min(max(j-1,0),rows-1); t=jj/(rows-1); tilt=.10*d[2]
            y=h.eye[1]+(y0+(y1-y0)*t-tilt)*(h.top-h.eye[1])
            o=Vector((d[0]*.3,y,h.c[2]+d[2]*.3)); l,n,_,_=h.bvh.ray_cast(o,Vector(-d))
            l=np.array(l) if l is not None else h.near(np.array(o))[0]
            k=off+bulge*math.sin(t*math.pi) if 0<j<rows+1 else off*.2
            V.append(l+d*k)
    m=rows+2
    for i in range(seg):
        for j in range(m-1): F.append([i*m+j,((i+1)%seg)*m+j,((i+1)%seg)*m+j+1,i*m+j+1])
    return V,F
def cap(h):
    """Six-panel cap with a curved peak. Returns crown and peak separately."""
    seg,rows=48,12; V=[];F=[]
    base=lambda d:.40+.05*d[2]*-1
    for j in range(rows+1):
        t=j/rows
        for i in range(seg):
            a=2*math.pi*i/seg; d=np.array([math.sin(a),0,-math.cos(a)]); y=h.eye[1]+base(d)*(h.top-h.eye[1])
            o=Vector((d[0]*.3,y,h.c[2]+d[2]*.3)); l,_,_,_=h.bvh.ray_cast(o,Vector(-d)); l=np.array(l); r=np.array([l[0],0,l[2]-h.c[2]]); R=np.linalg.norm(r)+.011
            hgt=h.top+.017-y; e=t*math.pi/2; seam=-.0016*(abs((i%8))==0)
            V.append(np.array([d[0]*(R+seam)*math.cos(e)**.72,y+hgt*math.sin(e),h.c[2]+d[2]*(R+seam)*math.cos(e)**.72]))
    for j in range(rows):
        for i in range(seg): F.append([j*seg+i,j*seg+(i+1)%seg,(j+1)*seg+(i+1)%seg,(j+1)*seg+i])
    k=len(V)
    # Peak
    PV=[];PF=[];n=18;m=7
    for side in(0,1):
        for i in range(n+1):
            a=-1.12+2.24*i/n; d=np.array([math.sin(a),0,-math.cos(a)]); idx=int(round(a/(2*math.pi)*seg))%seg; b=V[idx]
            for j in range(m):
                t=j/(m-1); ext=.092*math.cos(a*1.32)**.8 if abs(a)<1.18 else 0
                p=b+np.array([d[0]*ext*.35,0,-ext])*t-d*.003; p[1]+=-.012*t*t-.020*(math.sin(a)**2)*t+.002-(.0035 if side else 0); PV.append(p)
    for side in(0,1):
        o=side*(n+1)*m
        for i in range(n):
            for j in range(m-1): f=[o+i*m+j,o+(i+1)*m+j,o+(i+1)*m+j+1,o+i*m+j+1]; PF.append(f if not side else f[::-1])
    o=(n+1)*m
    for i in range(n): PF.append([i*m+m-1,(i+1)*m+m-1,o+(i+1)*m+m-1,o+i*m+m-1])
    return V,F,PV,PF
