import numpy as np,face,mesh,mh
from scipy.spatial import cKDTree
def skull(V):
    m=face.G=='body';F=face.F[m];F=F[V[F][:,:,1].min(1)>5.4];r=mesh.subdiv(V,F,levels=1);u=np.unique(r['L']);P=r['P'][u];N=r['N'][u]
    k=~((np.abs(P[:,0])>.60)&(P[:,1]>6.55)&(P[:,1]<7.25)&(P[:,2]<.75)&(P[:,2]>-.1));return P[k],N[k]    # without ears
def clumps(V,seed=7):
    r=np.random.default_rng(seed);SP,SN=skull(V);kd=cKDTree(SP);out=[]
    def surf(p):
        d,i=kd.query(p,k=6);w=1/(d+1e-3);w/=w.sum();return (SP[i]*w[:,None]).sum(0),mh.nz((SN[i]*w[:,None]).sum(0))
    PX=.20                                  # the parting, on her left
    def trace(p,ln,lift,flow,n=16,grav=.5,wind=0,curl=0):
        q,nn=surf(p);q=q+nn*.0;pts=[q];ns=[nn];d=flow(q);d=mh.nz(d-nn*(d@nn));h=ln/n
        for i in range(n):
            t=(i+1)/n;s,nn=surf(pts[-1]);f=flow(pts[-1]);d=mh.nz(d*.55+f*.34*np.clip((pts[-1][1]-6.5)/.5,.1,1)+np.array([wind,-grav*(.25+t)*1.3,0])*.42+np.cross(nn,d)*curl*np.sin(t*5)*.16);x=pts[-1]+d*h
            s,nn=surf(x);o=(x-s)@nn;need=lift*min(1,t*3.2+.02)+.15*np.exp(-((x[1]-6.88)/.30)**2-((x[2]-.18)/.34)**2)*(abs(x[0])>.40)
            hold=np.clip((x[1]-6.55)/.35,0,1)
            if o<need: x=x+nn*(need-o)
            elif hold>0: x=x-nn*(o-need)*.85*hold
            d=mh.nz(x-pts[-1]);pts.append(x);ns.append(nn)
        return np.array(pts),np.array(ns)
    def flow(q):
        sx=np.tanh((q[0]-.10)/.16);b=np.clip((.15-q[2])/.75,0,1);side=np.clip((abs(q[0])-.35)/.3,0,1);return mh.nz(np.array([sx*(.10+.12*(1-b)-.35*b*side),.30*np.clip((q[2]-.5)/.4,0,1)-.10-.30*side-1.15*b,-1+.75*b]))
    def add(p,ln,lift,w,th,**k):
        fl=k.pop('flow',flow);P,N=trace(np.array(p,float),ln,lift,fl,**k);out.append((P,N,w,th))
    # scalp points, laid from the inside out
    hl=lambda x:np.interp(abs(x),[0,.25,.42,.55,.62,.8],[7.70,7.73,7.63,7.40,7.12,6.95])
    top=SP[SP[:,1]>6.75];ok=np.array([(p[2]<.05) or p[1]>hl(p[0])+.20 for p in top]);top=top[ok]
    for n,lift,l0,l1,w,th in((105,.040,.7,.95,.24,.035),(105,.085,.75,1.1,.23,.036),(42,.125,.7,1.15,.21,.034)):
        pts=[]
        for i in r.permutation(len(top)):
            if all(np.linalg.norm(top[i]-q)>1.75/np.sqrt(n) for q in pts):pts.append(top[i])
            if len(pts)>=n:break
        for p in pts:
            hi=np.clip((p[1]-6.7)/1.5,0,1);fz=np.clip((p[2]+.4)/1.2,0,1);add(p,r.uniform(l0,l1)*(.42+.75*hi+.35*fz),lift*r.uniform(.8,1.2),w*r.uniform(.75,1.3)*(.55 if p[1]<7.35 and p[2]>-.55 else 1),th,grav=.35,curl=r.normal(0,.35))
    for lay,(k,lift) in enumerate(((38,.045),(30,.08),(18,.12))):      # combed back from the hairline
        for i in range(k):
            x=-.62+1.24*(i+r.uniform(.3,.7))/k;add((x,hl(x)-.01+.05*lay+r.normal(0,.012),.95 if abs(x)<.45 else .70),r.uniform(1.15,1.6)*(1-.25*abs(x)/.6),lift*r.uniform(.85,1.2),r.uniform(.085,.15),.032,grav=.22,curl=r.normal(0,.2))
    fall=lambda sx:(lambda q:mh.nz(np.array([sx*.55,-.55-.6*np.clip(abs(q[0])-.3,0,1)*2,.25])))
    for x,sx,l,w in((-.20,-1,.80,.070),(-.27,-1,.62,.050),(-.12,-1,.55,.035),(.36,1,.62,.045),(.50,1,.75,.055),(-.55,-1,.72,.050)):add((x,hl(x)+.10,.92),l,.05,w,.018,flow=fall(sx),grav=.5,curl=r.normal(0,.9))
    return out
def build(V,Tm=None,seed=7,sides=8):
    C=clumps(V,seed);Ps=[];Us=[];Fs=[];Ds=[];Hs=[];b=0;cols=int(round((len(C)/2.5)**.5));rows=int(np.ceil(len(C)/cols));r=np.random.default_rng(3)
    for i,(P,N,w,th) in enumerate(C):
        # finer
        n=len(P);t=np.linspace(0,n-1,22);from scipy.interpolate import CubicSpline as CS
        P=CS(np.arange(n),P)(t);N=CS(np.arange(n),N)(t);d=np.gradient(P,axis=0);d/=np.linalg.norm(d,axis=1,keepdims=True)
        N=N-d*(N*d).sum(1,keepdims=True);N/=np.linalg.norm(N,axis=1,keepdims=True);B=np.cross(d,N);s=np.linspace(0,1,len(P))
        prof=np.minimum(1,(s*4.5+.10)**.8)*np.where(s>.3,np.sqrt(np.clip(1-(np.clip(s-.3,0,1)/.705)**1.8,0,1)),1)
        tw=r.normal(0,.25)*s;Bn=B*np.cos(tw)[:,None]+N*np.sin(tw)[:,None];Nn=np.cross(Bn,d)*-1;Nn*=np.sign((Nn*N).sum(1,keepdims=True))
        a=np.linspace(0,2*np.pi,sides+1);x=np.cos(a);y=np.sin(a);y=np.where(y>0,y*(1-.15*np.cos(3*a)),y*.35)
        ring=P[:,None]+Bn[:,None]*(x*w*.5)[None,:,None]*prof[:,None,None]+Nn[:,None]*(y*th)[None,:,None]*prof[:,None,None]
        k=len(P);c,ro=i%cols,i//cols;u=(c+.01+.98*s)/cols;v=(ro+.04+.92*np.linspace(0,1,sides+1))/rows
        Ps.append(ring.reshape(-1,3));Us.append(np.stack(np.meshgrid(u,v,indexing='ij'),-1).reshape(-1,2));Ds.append(np.repeat(d,sides+1,0));Hs.append(np.c_[np.repeat(s,sides+1),np.full(k*(sides+1),r.random()),np.full(k*(sides+1),i/len(C))])
        g=np.arange(k*(sides+1)).reshape(k,sides+1)+b;q=np.stack([g[:-1,:-1],g[1:,:-1],g[1:,1:],g[:-1,1:]],-1).reshape(-1,4);Fs.append(q);b+=k*(sides+1)
    P=np.concatenate(Ps);U=np.concatenate(Us);D=np.concatenate(Ds);H=np.concatenate(Hs);F=np.concatenate(Fs);T=np.concatenate([F[:,[0,1,2]],F[:,[0,2,3]]])
    N=mesh.vnorm(P,T)
    # close the seam of each ring
    q=N.reshape(-1,sides+1,3);q[:,0]=q[:,-1]=mhn(q[:,0]+q[:,-1]);N=q.reshape(-1,3)
    if (N*(P-np.repeat(P.reshape(-1,sides+1,3).mean(1),sides+1,0))).sum()<0:N=-N;T=T[:,::-1].copy()
    if Tm is not None:
        M=Tm['head'];P=P@M[:3,:3].T+M[:3,3];N=N@M[:3,:3].T;D=D@M[:3,:3].T
    return dict(P=P,N=N,T=T,UV=U,D=D,H=H)
mhn=lambda v:v/np.maximum(np.linalg.norm(v,axis=-1,keepdims=True),1e-9)
