import numpy as np, math
"""A racket along +y with the grip's middle at the origin and the strings facing z."""
def ring_path(cy=.468,a=.128,b=.172,n=56):
    # Head outline: an egg, a little wider towards the tip
    out=[]
    for i in range(n):
        t=2*math.pi*i/n; x=math.sin(t); y=-math.cos(t); w=a*(1+.06*y-.03*y*y); out.append((x*w,cy+y*b))
    return np.array(out)
class Parts2:
    def __init__(s): s.V=[];s.F=[];s.U=[];s.M=[]
    def add(s,V,F,m,U): b=len(s.V); s.V+=[tuple(map(float,v)) for v in V]; s.F+=[[b+i for i in f] for f in F]; s.U+=list(U); s.M+=[m]*len(V)
def sweep(P,path,prof,m,closed,cum):
    """path: list of (point2d, normal2d outwards, width scale, depth scale). prof: (out, depth) outline."""
    k=len(prof); V=[];U=[]
    for i,(p,n,w,d) in enumerate(path):
        for j,(o,z) in enumerate(prof): V.append((p[0]+n[0]*o*w,p[1]+n[1]*o*w,z*d)); U.append((cum(i),j/k))
    F=[]; N=len(path)
    for i in range(N if closed else N-1):
        for j in range(k): a=i*k+j; b=((i+1)%N)*k+j; F.append([a,i*k+(j+1)%k,((i+1)%N)*k+(j+1)%k,b])
    P.add(V,F,m,U)
def build(FR,GRIP,CAP,STR):
    P=Parts2(); H=ring_path()
    n=len(H); path=[]
    for i in range(n):
        d=H[(i+1)%n]-H[i-1]; d/=np.linalg.norm(d); path.append((H[i],np.array([d[1],-d[0]]),1.,1.+.12*math.cos(4*math.pi*i/n)))
    # Beam: rounded box with a groove on the outside for the bumper
    pr=[]
    for j in range(16):
        t=2*math.pi*j/16; c,s=math.cos(t),math.sin(t); e=.62; o=math.copysign(abs(c)**e,c)*.0068; z=math.copysign(abs(s)**e,s)*.0118
        if abs(s)<.2 and c>0: o-=.0018
        pr.append((o,z))
    sweep(P,path,pr,FR,True,lambda i:i/n)
    # Throat: two arms from the shaft to the head
    for sd in(-1,1):
        pts=[]; A=np.array([sd*.0085,.150]); B=np.array([sd*.062,.318]); K=np.array([sd*.014,.235])
        for i in range(15): t=i/14; pts.append(A*(1-t)**2+2*K*t*(1-t)+B*t*t)
        pa=[]
        for i in range(15):
            d=pts[min(14,i+1)]-pts[max(0,i-1)]; d/=np.linalg.norm(d); pa.append((pts[i],np.array([d[1],-d[0]])*sd,1.12,1.02))
        sweep(P,pa,pr,FR,False,lambda i:-1-i/14)
    # Shaft and grip: rounded octagon, overlapping spiral wrap
    def lathe(prof,m,k=16,wrap=False):
        V=[];U=[]
        for y,rx,rz in prof:
            for j in range(k):
                t=2*math.pi*(j+.5)/k; c,s=math.cos(t),math.sin(t); q=1/max(abs(math.cos(((t+math.pi/8)%(math.pi/4))-math.pi/8)),.92)
                r=q*.97
                if wrap: r+=.045*(((y/.024+j/k)%1.)-.5)
                V.append((c*rx*r,y,s*rz*r)); U.append((y,j/k))
        F=[[i*k+j,i*k+(j+1)%k,(i+1)*k+(j+1)%k,(i+1)*k+j][::-1] for i in range(len(prof)-1) for j in range(k)]
        F.append(list(range(k))); F.append(list(range((len(prof)-1)*k,len(prof)*k))[::-1]); P.add(V,F,m,U)
    lathe([(.095,.0135,.0125),(.125,.0135,.0128),(.150,.0150,.0128),(.165,.0165,.0122),(.176,.0120,.0112)],FR)
    lathe([(-.088+.0046*i,.0158 if i<38 else .0150,.0144 if i<38 else .0138) for i in range(42)],GRIP,18,True)
    lathe([(.100,.0170,.0158),(.108,.0172,.0160),(.112,.0150,.0140)],CAP)
    lathe([(-.112,.0165,.0150),(-.109,.0192,.0176),(-.096,.0190,.0174),(-.084,.0162,.0148)],CAP)
    # Strings: one disc, drawn by the shader
    c=np.array([0,.468]); V=[(0,.468,0)]+[(p[0]*.962,c[1]+(p[1]-c[1])*.97,0) for p in H]; S=(V,[[0,1+i,1+(i+1)%n] for i in range(n)])
    return P,S
