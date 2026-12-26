"""Makes the plaster and the wood: assets/plaster.jpg (colour), plaster_n.jpg (relief), wood.jpg, wood_n.jpg. All tile."""
import numpy as np
from PIL import Image
rng=np.random.default_rng(7)
def noise(h,w,p,ax=1,ay=1,seed=0):
    r=np.random.default_rng(seed); f=np.fft.fft2(r.standard_normal((h,w)).astype(np.float32)); fy=np.fft.fftfreq(h)[:,None]*h*ay; fx=np.fft.fftfreq(w)[None]*w*ax
    k=np.sqrt(fx*fx+fy*fy); k[0,0]=1; g=k**-p; g[0,0]=0; n=np.fft.ifft2(f*g).real; return (n/n.std()).astype(np.float32)
def save(a,n,q=90): Image.fromarray(np.clip(a,0,255).astype(np.uint8)).save('assets/'+n,quality=q,subsampling=0)
def relief(h,s):
    dx=(np.roll(h,-1,1)-np.roll(h,1,1))*s; dy=(np.roll(h,1,0)-np.roll(h,-1,0))*s; l=1/np.sqrt(dx*dx+dy*dy+1); return np.stack([-dx*l,-dy*l,l],-1)*127+128
N=1024; Y,X=np.mgrid[0:N,0:N].astype(np.float32)
# Trowel strokes laid over one another: each is a shallow, slightly tilted scale with a ridge where the steel left it.
H=noise(N,N,1.9,seed=1)*.5
for i in range(520):
    cx,cy=rng.uniform(0,N,2); L=rng.uniform(70,210); B=L*rng.uniform(.25,.5); a=rng.normal(.5,.7) if rng.random()<.7 else rng.uniform(0,3.1)
    x0,y0=int(cx-L),int(cy-L); n=int(2*L); yy,xx=np.mgrid[0:n,0:n].astype(np.float32); dx=xx-L; dy=yy-L; u=(dx*np.cos(a)+dy*np.sin(a))/L; v=(-dx*np.sin(a)+dy*np.cos(a)+.25*B*(dx*np.cos(a)/L)**2*4)/B
    r=u*u+v*v; m=np.clip((1-r)*2.6,0,1)*rng.uniform(.25,.7); t=rng.normal(0,.35)+u*rng.normal(0,.55)+v*rng.normal(0,.7)+np.exp(-((r-.88)/.16)**2)*.10
    iy=(np.arange(n)+y0)%N; ix=(np.arange(n)+x0)%N; q=H[np.ix_(iy,ix)]; H[np.ix_(iy,ix)]=q*(1-m)+(q*.45+t)*m
grain=noise(N,N,.55,seed=2); H2=H+grain*.05+noise(N,N,1.1,seed=3)*.10
# Pits, and a few hairline cracks that wander.
P=np.zeros((N,N),np.float32)
for i in range(420):
    x,y=rng.integers(0,N,2); r=rng.uniform(.8,2.8); k=int(r*3)+1; yy,xx=np.mgrid[-k:k+1,-k:k+1]; P[np.ix_((yy[:,0]+y)%N,(xx[0]+x)%N)]+=np.exp(-(xx**2+yy**2)/(r*r))*rng.uniform(.4,1)
C=np.zeros((N,N),np.float32)
for i in range(3):
    x,y=rng.uniform(0,N,2); a=rng.uniform(0,6.28)
    for s in range(int(rng.uniform(160,330))):
        a+=rng.normal(0,.16); x+=np.cos(a); y+=np.sin(a); xi,yi=int(x)%N,int(y)%N; C[yi,xi]=max(C[yi,xi],.9); C[yi,(xi+1)%N]=max(C[yi,(xi+1)%N],.35)
H2-=P*.5+C*.5
lo=noise(N,N,1.6,seed=5); mott=noise(N,N,1.25,seed=6)
v=214+lo*5+mott*4+grain*1.6+np.clip(H,-2,2)*4-P*26-C*48
w=noise(N,N,1.8,seed=8)*3.0
save(np.stack([v+w*.6,v,v-w],-1),'plaster.jpg',88); save(relief(H2,1.5),'plaster_n.jpg',90)
# Oak: long rings seen from the side, pores, two knots; top half is the board, bottom half its front edge.
h,w=512,2048; Y,X=np.mgrid[0:h,0:w].astype(np.float32)
warp=noise(h,w,1.9,ax=1.0,ay=1.6,seed=11)*10+noise(h,w,1.4,ax=1,ay=6,seed=12)*3
for kx,ky,r in ((430,120,34),(1500,190,24),(980,395,20)):
    d2=((X-kx)/2.6)**2+(Y-ky)**2; warp+=np.sign(Y-ky+.01)*r*1.5*np.exp(-d2/(2*(r*1.7)**2))
ph=(Y+warp)/h*2*np.pi; ring=np.sin(ph*17+2.0*np.sin(ph*3))*.5+np.sin(ph*41+1.5*np.sin(ph*5))*.3
fib=noise(h,w,.75,ax=14,ay=1,seed=13); pore=np.clip(noise(h,w,.55,ax=22,ay=1,seed=14)-1.35,0,3)
v=150+ring*20+fib*8-pore*34+noise(h,w,1.7,ax=1,ay=1,seed=15)*8
for kx,ky,r in ((430,120,34),(1500,190,24),(980,395,20)):
    d=np.sqrt(((X-kx)/1.35)**2+(Y-ky)**2); v-=np.exp(-(d/(r*.42))**2)*66; v-=np.exp(-((d-r*.62)/3.)**2)*18*(1+.4*np.sin(d*1.6))
v-=np.exp(-((Y-256)/1.6)**2)*70+np.exp(-((Y-0)/1.6)**2)*50+np.exp(-((h-Y)/1.6)**2)*50
# A shelf that has been used: rubbed pale patches, dents, cuts across the grain, cracks along it, a glue ring, ink and paint, old nail holes.
rng=np.random.default_rng(23); D=np.zeros((h,w),np.float32); dirt=np.zeros((h,w),np.float32); pale=np.clip(noise(h,w,1.5,ax=1.2,ay=2.2,seed=31)-.30,0,2)*19
def spot(x,y,rx,ry,a=0.):
    dx=(X-x+w/2)%w-w/2; dy=(Y-y+h/2)%h-h/2; return ((dx*np.cos(a)+dy*np.sin(a))/rx)**2+((-dx*np.sin(a)+dy*np.cos(a))/ry)**2
for i in range(46): D+=np.exp(-spot(rng.uniform(0,w),rng.uniform(6,320),rng.uniform(4,15),rng.uniform(2.5,7),rng.normal(0,.6)))*rng.uniform(.4,1)
for i in range(70): D+=np.exp(-spot(rng.uniform(0,w),rng.uniform(4,320),rng.uniform(14,70),rng.uniform(.7,1.5),rng.normal(0,1.0) if i%3 else rng.normal(1.5,.2)))*rng.uniform(.4,1.1)
for x,y,L in ((300,64,190),(1180,150,260),(1760,40,150),(820,290,210),(1500,282,170)):
    t=np.clip(1-((X-x)/L)**2,0,1); D+=1.6*np.sqrt(t)*np.exp(-((Y-y-5*np.sin(X*.021+y)-2*np.sin(X*.083))/(1.0+1.3*t))**2)
for x,y,r in ((690,110,40),(1890,170,33)):
    q=np.sqrt(spot(x,y,1,.62)); dirt+=np.exp(-((q-r)/2.6)**2)*(.55+.45*np.sin(np.arctan2(Y-y,X-x)*2+x))*.8
for i in range(26): dirt+=np.clip(1.4-spot(rng.uniform(0,w),rng.uniform(4,250),(r:=rng.uniform(1.5,5)),r*.6),0,1)*rng.uniform(.4,1)
for x in (120,1010,1940): dirt+=np.clip(1.5-spot(x,284,4.5,4.5),0,1)*1.6
soil=np.clip(noise(h,w,1.7,ax=1,ay=1.5,seed=33)-.4,0,2)*15
v=v+pale-soil-np.clip(D,0,2)*30-np.clip(dirt,0,1.6)*46
save(np.stack([v*1.06+16-pale*.3,v*.90+8+pale*.25,v*.70+2+pale*.7],-1),'wood.jpg',88); save(relief(ring*.35+fib*.16-pore*.6-D*2.2,.9),'wood_n.jpg',88)
