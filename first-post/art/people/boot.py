import numpy as np, math
def cr(t,xs,ys): 
    from scipy.interpolate import PchipInterpolator
    return PchipInterpolator(xs,ys)(t)
class Boot:
    """A right football boot pointing along -z, sole on y=0, heel at z=+.085. Parts: (V,F,material,uv,ao)."""
    def __init__(s):
        s.parts=[]; Z0,Z1=.092,-.205
        T=.5-.5*np.cos(np.linspace(0,1,38)*math.pi); T=.5*T+.5*np.linspace(0,1,38)
        wo=lambda t:cr(t,[0,.04,.12,.3,.48,.66,.8,.9,.97,1],[.004,.022,.031,.033,.035,.046,.047,.040,.022,.004])   # outer half width
        wi=lambda t:cr(t,[0,.04,.12,.3,.48,.66,.8,.9,.97,1],[.004,.022,.030,.029,.028,.043,.042,.034,.018,.003])
        ht=lambda t:cr(t,[0,.05,.14,.24,.34,.46,.6,.75,.88,.96,1],[.074,.088,.089,.086,.087,.078,.060,.047,.041,.037,.030])
        toe=lambda t:cr(t,[0,.1,.6,.85,1],[.004,0,0,.003,.011])
        z=lambda t:Z0+(Z1-Z0)*t
        s.z,s.ht=z,ht
        # Upper
        n=20; V=[];F=[];U=[]
        for i,t in enumerate(T):
            b=toe(t)+.013; H=ht(t)
            for j in range(n+1):
                a=math.pi*j/n; c,q=math.cos(a),math.sin(a); w=wo(t) if c>0 else wi(t)
                e=.62 if t>.5 else .50
                x=math.copysign(abs(c)**e,c)*w*(1.0-.10*q); y=b+(H-b+0)*q**(.80)
                lean=.10*(1-t)*q
                x*=1-(.30 if t<.42 else .30*max(0,1-(t-.42)*6))*q**3
                V.append((x,y,z(t))); U.append((t,j/n))
        for i in range(len(T)-1):
            for j in range(n): a=i*(n+1)+j; F.append((a,a+1,a+n+2,a+n+1))
        s.parts.append((V,F,'shoe',U,None))
        def ring(k0,k1,y0,y1,mat,flare0,flare1,cap=None,rows=4,bulge=.0025):
            V=[];F=[];U=[]; TT=np.concatenate([T,T[::-1][1:-1]]); m=len(TT)
            for i,t in enumerate(TT):
                sd=1 if i<len(T) else -1; w=(wo(t) if sd>0 else wi(t))
                for j in range(rows+1):
                    r=j/rows; fl=flare0+(flare1-flare0)*r+bulge*math.sin(r*math.pi)
                    zz=z(t); 
                    ends=fl*(1 if t<.03 else -1 if t>.97 else 0)
                    V.append((sd*(w+fl),toe(t)*(1 if t>.5 else .4)+y0+(y1-y0)*r,zz+ends+(fl*.6*(1-t/.12) if t<.12 else 0))); U.append((t,r))
            for i in range(m):
                for j in range(rows): a=i*(rows+1)+j; b=((i+1)%m)*(rows+1)+j; F.append((a,b,b+1,a+1))
            if cap=='bottom':
                for i in range(1,len(T)-1):
                    a=i*(rows+1); b=(i+1)*(rows+1); c=(m-i)*(rows+1); d=((m-i-1)%m)*(rows+1); F.append((a,c,d,b) if i<len(T)-2 else (a,c,b,b))
                F=[tuple(dict.fromkeys(f)) for f in F]
            s.parts.append((V,F,mat,U,None))
        ring(0,1,.008,.017,'sole',.0015,.0006,bulge=.0006,rows=2)
        ring(0,1,.004,.009,'outsole',-.004,.0012,cap='bottom',rows=1,bulge=0)
        # Studs
        for t,sd in((.08,-1),(.08,1),(.17,-1),(.17,1),(.60,-1),(.60,1),(.72,-1),(.72,1),(.86,-1),(.86,1)):
            w=(wo(t) if sd>0 else wi(t))*.62; V=[];F=[]
            for y,r in((.006,.0065),(-.008,.0045)):
                for j in range(5): q=2*math.pi*j/5; V.append((sd*w+math.cos(q)*r,y,z(t)+math.sin(q)*r))
            for j in range(5): F.append((j,(j+1)%5,5+(j+1)%5,5+j))
            F.append((9,8,7,6,5)); s.parts.append((V,F,'outsole',[(0,0)]*10,None))
        def tube(path,r,mat,k=6,flat=1.):
            P=np.array(path); V=[];F=[]
            for i,p in enumerate(P):
                d=P[min(i+1,len(P)-1)]-P[max(i-1,0)]; d/=np.linalg.norm(d); a=np.cross(d,[0,1,.2]); a/=np.linalg.norm(a)+1e-9; b=np.cross(a,d)
                for j in range(k): q=2*math.pi*j/k; V.append(p+a*math.cos(q)*r+b*math.sin(q)*r*flat)
            for i in range(len(P)-1):
                for j in range(k): F.append((i*k+j,i*k+(j+1)%k,(i+1)*k+(j+1)%k,(i+1)*k+j))
            s.parts.append((V,F,mat,[(.5,.5)]*len(V),None))
        def onto(t,a,off=.0):
            c,q=math.cos(a),math.sin(a); w=(wo(t) if c>0 else wi(t))+off; b=toe(t)+.013; H=ht(t)+off; e=.62 if t>.5 else .50
            k=1-(.30 if t<.42 else .30*max(0,1-(t-.42)*6))*q**3
            return np.array([math.copysign(abs(c)**e,c)*w*(1-.10*q)*k,b+(H-b)*q**.80,z(t)])
        # Collar
        ts=[]
        cx=.0; path=[]
        for i in range(29):
            a=2*math.pi*i/28; path.append(np.array([.031*math.sin(a),.086+.005*math.cos(a)-.008*max(0,-math.cos(a)),z(.215)+.047*math.cos(a)]))
        tube(path,.0085,'accent',8)
        # Laces and eyestay
        for k in range(6):
            t=.40+.047*k; w=.32+.018*k
            for off,sg in((.003,1),):
                pa=[onto(t+(.018*(j/6-.5)*(1 if k%2 else -1)),math.pi/2-w+2*w*j/6,off+.0015*math.sin(j/6*math.pi)) for j in range(7)]; tube(pa,.0030,'lace',6,.6)
        for sd in(-1,1):
            pa=[onto(.375+.30*j/9,math.pi/2+sd*(.44+.014*j),.0012) for j in range(10)]; tube(pa,.0045,'accent',6,.45)
            # Three slim bars on each side, the shoe's own mark
            for k in range(3):
                pa=[onto(.36+.055*k+.05*(1-j/6),(math.pi/2-1.15 if sd<0 else math.pi/2+1.15)+(-sd)*-(.0)+sd*(-.62)*(j/6),.0010) for j in range(7)]; tube(pa,.0042,'accent',5,.30)
        # Tongue
        V=[];F=[];U=[]
        for i in range(8):
            t=.36-.012*i; 
            for j in range(7):
                a=math.pi/2+(j/6-.5)*.75; p=onto(max(t,.30),a,.002); p[1]+=.0036*i-.00022*i*i; p[2]=z(.40)+.0068*i-.004*math.cos((j/6-.5)*3); p[0]=(j/6-.5)*.040; V.append(p);U.append((.4,.5))
        for i in range(7):
            for j in range(6): a=i*7+j; F.append((a,a+1,a+8,a+7))
        s.parts.append((V,F,'shoe',U,None))
        # Heel tab
        pa=[np.array([0,.052+.040*j/6,z(0)-.004+.004*math.sin(j/6*3)]) for j in range(7)]; tube(pa,.007,'accent',8,.5)
