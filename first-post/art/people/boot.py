"""A football boot built round the foot that wears it: every level of the boot is the outline of that foot with leather about it, so that
heel, instep and ankle sit where they belong, and the sock goes in at the top without a gap."""
import numpy as np, math
from scipy.spatial import ConvexHull
from scipy.ndimage import gaussian_filter
M=44; ROWS=17
def outline(q,c,a):
    """How far the outline of flat points reaches from c in every direction a; 0 is ahead."""
    h=ConvexHull(q-c).equations; d=np.stack([np.sin(a),-np.cos(a)],1)@h[:,:2].T; r=np.where(d>1e-6,-h[:,2]/np.maximum(d,1e-6),9); return r.min(1)
class Boot:
    """Parts: (points, faces, material, uv). foot: points of one bare foot and shin, standing at y=0; ankle: its joint; ang: which way it points."""
    def __init__(s,foot,ankle,ang,sd):
        s.parts=[]; s.c=np.array([ankle[0],ankle[2]]); s.ang=ang; s.sd=sd
        C,S=math.cos(ang),math.sin(ang); s.R=np.array([[C,-S],[S,C]])          # own frame (x right, z back) to the world's
        q=foot.copy(); q[:,[0,2]]=(q[:,[0,2]]-s.c)@s.R
        # Angles closer together towards the toes, where the outline is far away.
        u=np.linspace(-1,1,M+1)[:-1]; s.a=math.pi*np.sign(u)*(.55*abs(u)+.45*abs(u)**2.2)
        back=np.clip((np.cos(s.a)*-1-.2)/.8,0,1); ahead=np.clip((np.cos(s.a)-.55)/.45,0,1)
        s.top=.070+.018*back**1.5+.020*ahead                                  # the opening: up at the heel and over the tongue
        r=np.zeros((ROWS,M)); s.y=np.zeros((ROWS,M)); fine=np.linspace(0,.10,41); fr=np.zeros((41,M))
        shin=q[:,1]>.12
        for i,y in enumerate(fine):
            on=(q[:,1]>y-.007)&(q[:,1]<max(y+.022,.03))&~shin; fr[i]=outline(q[on][:,[0,2]],0,s.a)
        for i in range(39,-1,-1): fr[i]=np.maximum(fr[i],fr[i+1])
        fr=gaussian_filter(fr,(2.2,.8),mode=('nearest','wrap'))
        for j in range(ROWS):
            v=j/(ROWS-1); s.y[j]=.012+(s.top-.012)*v
            for i in range(M): r[j,i]=np.interp(s.y[j,i],fine,fr[:,i])
        # Leather: thicker at the sole, a round toe, close about the ankle.
        v=np.linspace(0,1,ROWS)[:,None]; r=r+.0068-.0014*v+.003*ahead*(1-v)
        s.r=r; s.base=r[0]
        s.upper(); s.sole(); s.collar(); s.trim()
    def world(s,p):
        p=np.array(p,float); p[:,[0,2]]=p[:,[0,2]]@s.R.T+s.c; return p
    def add(s,p,f,mat,uv=None):
        s.parts.append((s.world(p),f,mat,uv if uv is not None else [(.5,.5)]*len(p)))
    def spring(s,x,z): return .010*np.clip((-z-.10)/.09,0,1)**2                 # toes turn up a little
    def ring(s,r,y):
        x=np.sin(s.a)*r; z=-np.cos(s.a)*r; return np.stack([x,y+s.spring(x,z),z],1)
    def upper(s):
        P=np.concatenate([s.ring(s.r[j],s.y[j]) for j in range(ROWS)]); U=[(.5+.5*math.cos(s.a[i]),j/(ROWS-1)) for j in range(ROWS) for i in range(M)]
        s.add(P,[(j*M+i,j*M+(i+1)%M,(j+1)*M+(i+1)%M,(j+1)*M+i) for j in range(ROWS-1) for i in range(M)],'shoe',U)
    def sole(s):
        for mat,rows in(('sole',((.0000,.0165),(.0024,.0150),(.0026,.0095),(.0010,.0075))),('outsole',((.0010,.0080),(-.002,.0040)))):
            P=np.concatenate([s.ring(s.base+o,np.full(M,y)) for o,y in rows][::-1]); n=len(rows); F=[(j*M+i,j*M+(i+1)%M,(j+1)*M+(i+1)%M,(j+1)*M+i) for j in range(n-1) for i in range(M)]
            if mat=='outsole':
                k=len(P); P=np.concatenate([P,s.ring(s.base*.0+.001,np.full(M,.004))[:1]]); F+=[(i,k,(i+1)%M) for i in range(M)]
            s.add(P,F,mat)
        L0,L1=s.base[0],s.base[M//2] if False else s.base.min()
        for t,w in((-.036,.019),(-.012,.020),(.066,.024),(.098,.027),(.128,.022)):
            for e in(-1,1):
                z=-t*L0/.17; cx=e*w; P=[];
                for y,r in((.006,.0068),(-.008,.0046)):
                    for j in range(5): q=2*math.pi*j/5; P.append((cx+math.cos(q)*r,y+(s.spring(0,z) if y>0 else s.spring(0,z)*.6),z+math.sin(q)*r))
                s.add(P,[(j,5+j,5+(j+1)%5,(j+1)%5) for j in range(5)]+[(5,6,7,8,9)],'outsole')
    def on(s,a,v,off=0.):
        """A point of the leather: direction and height, 0 at the sole and 1 at the opening."""
        i=np.interp(a%(2*math.pi) if a<s.a[0] else a,s.a,np.arange(M)); j=np.clip(v,0,1)*(ROWS-1); i0,j0=int(i)%M,min(int(j),ROWS-2); fi,fj=i-int(i),j-j0; g=lambda T:(T[j0,i0]*(1-fi)+T[j0,(i0+1)%M]*fi)*(1-fj)+(T[j0+1,i0]*(1-fi)+T[j0+1,(i0+1)%M]*fi)*fj
        r,y=g(s.r)+off,g(s.y); x,z=math.sin(a)*r,-math.cos(a)*r; return np.array([x,y+float(s.spring(x,z))+off*.6,z])
    def tube(s,path,r,mat,k=6,flat=1.,loop=False):
        P=np.array(path); V=[]; n=len(P)
        for i,p in enumerate(P):
            d=(P[(i+1)%n]-P[i-1]) if loop else P[min(i+1,n-1)]-P[max(i-1,0)]; d=d/np.linalg.norm(d); o=np.array([p[0],.02,p[2]*.6]); o/=np.linalg.norm(o); a=np.cross(d,o); a/=np.linalg.norm(a)+1e-9; b=np.cross(a,d)
            for j in range(k): q=2*math.pi*j/k; V.append(p+a*math.cos(q)*r+b*math.sin(q)*r*flat)
        F=[(i*k+j,i*k+(j+1)%k,((i+1)%n)*k+(j+1)%k,((i+1)%n)*k+j) for i in range(n if loop else n-1) for j in range(k)]
        s.add(V,F,mat)
    def collar(s):
        # A soft rim that rolls in to the sock.
        P=[]; k=7
        for o,h in((.0000,-.004),(.0014,.0002),(.0004,.0036),(-.0024,.0044),(-.0050,.0020),(-.0062,-.004),(-.0070,-.012)): P.append(s.ring(s.r[-1]+o,s.y[-1]+h))
        s.add(np.concatenate(P),[(j*M+i,j*M+(i+1)%M,(j+1)*M+(i+1)%M,(j+1)*M+i) for j in range(k-1) for i in range(M)],'accent')
    def trim(s):
        # Laces over the instep, wider apart further down.
        for k in range(5):
            v=.93-.095*k; r=float(np.interp(v,np.linspace(0,1,ROWS),s.r[:,M//2])); w=.0125+.0016*k; e=.004*(1 if k%2 else -1)
            s.tube([s.on(math.atan2(w*(j/3-1),r),v+e*(j/3-1)*4,.0022+.0010*math.cos((j/3-1)*1.5)) for j in range(7)],.0021,'lace',6,.6)
        # Three slim bars leaning forward on either side.
        for e in(-1,1):
            for k in range(3): s.tube([s.on(e*(.92-.20*k-.16*t),.10+.62*t,.0004) for t in np.linspace(0,1,7)],.0032,'accent',5,.26)
        s.tube([s.on(math.pi*.9999,v,.0004) for v in np.linspace(.35,1,6)],.0058,'accent',6,.35)
