"""Draws the leaf pictures used by the scenery: python3 leaves.py leaves.bin [preview.png]"""
import sys, math, random, numpy as np
from scipy.ndimage import uniform_filter
from PIL import Image, ImageDraw, ImageFilter
C=256; S=4; N=C*S
def cell(): im=Image.new('RGBA',(N,N),(0,0,0,0)); return im,ImageDraw.Draw(im)
def col(l,h=(1,1,1)): return tuple(int(max(0,min(255,l*c))) for c in h)+(255,)
def leaf(d,x,y,a,L,W,l,h=(1,1,1),tip=1.6,rib=True):
    """A leaf from (x,y) along angle a: two halves, one lighter, and a rib."""
    ca,sa=math.cos(a),math.sin(a); pts=lambda s:[(x+ca*L*t-sa*s*W*math.sin(math.pi*t**(1/tip))**.9,y+sa*L*t+ca*s*W*math.sin(math.pi*t**(1/tip))**.9) for t in[i/12 for i in range(13)]]
    d.polygon(pts(1)+pts(-1)[::-1],fill=col(l,h)); d.polygon(pts(1)+[(x+ca*L,y+sa*L),(x,y)],fill=col(l*.86,h))
    if rib: d.line([(x,y),(x+ca*L*.92,y+sa*L*.92)],fill=col(l*1.18,h),width=max(2,int(W*.10)))
G=(.98,1.02,.90)
def cluster(seed,n,L,W,spread=.40):
    r=random.Random(seed); im,d=cell(); q=[]
    for i in range(n):
        a=r.random()*2*math.pi; k=math.sqrt(r.random())*spread*N; q.append((r.random(),N/2+math.cos(a)*k,N/2+math.sin(a)*k*.92,a+r.uniform(-.9,.9)))
    q.sort()
    for z,x,y,a in q:
        l=70+95*z+r.uniform(-14,14); s=r.uniform(.75,1.15); leaf(d,x-math.cos(a)*L*N*.4,y-math.sin(a)*L*N*.4,a,L*N*s,W*N*s,l,(.94+.12*r.random(),1.02,.86+.1*r.random()))
    return im
def pine(snow):
    r=random.Random(5); im,d=cell()
    def twig(x,y,a,L,z):
        n=int(L/9); ca,sa=math.cos(a),math.sin(a)
        for i in range(n):
            t=i/n; px,py=x+ca*L*t,y+sa*L*t
            for s in(-1,1):
                b=a+s*r.uniform(.55,.95); m=r.uniform(50,74)*(1-t*.55); l=62+70*z+38*t+r.uniform(-16,16)
                d.line([(px,py),(px+math.cos(b)*m,py+math.sin(b)*m)],fill=col(l,(.92,1.02,.94)),width=9)
        d.line([(x,y),(x+ca*L,y+sa*L)],fill=col(92,(1.1,.95,.8)),width=9)
    for i in range(9):
        t=i/9; 
        for s in(-1,1): twig(N*(.03+.80*t),N*.5,s*(.92-.25*t),N*(.44*(1-t*.80))*(.8+.35*min(1,t*4)),r.random()*.8)
    twig(N*.02,N*.5,0,N*.95,.9)
    if snow:
        a=np.array(im).astype(float); g=np.array(Image.fromarray((np.random.RandomState(3).rand(32,32)*255).astype(np.uint8)).resize((N,N),Image.BICUBIC)).astype(float)/255
        m=np.clip((g-.42)*6,0,1)[...,None]*(a[...,3:]>0); a[...,:3]=a[...,:3]*(1-m)+np.array([232,240,250])*m; im=Image.fromarray(a.astype(np.uint8))
    return im
def frond():
    r=random.Random(2); im,d=cell(); n=46
    for i in range(n):
        t=i/(n-1); x=N*(.02+.93*t)
        for s in(-1,1):
            L=N*.47*math.sin(math.pi*(t*.86+.12))**.75; a=s*(1.12-.62*t)+r.uniform(-.05,.05); l=88+50*r.random()+(16 if s<0 else 0)
            leaf(d,x,N/2,a,L/max(.3,abs(math.sin(a)))*.98 if abs(math.sin(a))>.55 else L*1.2,N*.0125,l,G,2.4,False)
    d.line([(0,N/2),(N*.97,N/2)],fill=col(150,(1.05,1.05,.8)),width=14); return im
def fern():
    r=random.Random(9); im,d=cell(); n=30
    for i in range(n):
        t=i/(n-1); x=N*(.03+.92*t)
        for s in(-1,1): leaf(d,x,N/2,s*(1.25-.35*t),N*.40*math.sin(math.pi*(t*.80+.18)),N*.028,84+60*r.random(),G,1.9)
    d.line([(0,N/2),(N*.95,N/2)],fill=col(135,G),width=11); return im
def blossom():
    r=random.Random(4); im,d=cell(); q=[]
    for i in range(22): leaf(d,N/2+r.uniform(-.3,.3)*N,N/2+r.uniform(-.3,.3)*N,r.random()*6.28,N*.16,N*.035,88,(.9,1.0,.62))
    for i in range(110):
        a=r.random()*6.28; k=math.sqrt(r.random())*.42*N; q.append((r.random(),N/2+math.cos(a)*k,N/2+math.sin(a)*k))
    for z,x,y in sorted(q):
        R=N*r.uniform(.030,.044); l=140+48*z; o=r.random()
        for p in range(5):
            a=o+p*1.2566; X,Y=x+math.cos(a)*R*.62,y+math.sin(a)*R*.62; d.ellipse([X-R*.55,Y-R*.55,X+R*.55,Y+R*.55],fill=col(l*(.92+.12*r.random())))
        d.ellipse([x-R*.22,y-R*.22,x+R*.22,y+R*.22],fill=col(l*.95,(1,.82,.45)))
    return im
def grass():
    r=random.Random(8); im,d=cell(); q=[]
    for i in range(74):
        x=N*(.5+r.gauss(0,.13)); a=-math.pi/2+(x/N-.5)*2.2+r.uniform(-.22,.22); q.append((r.random(),x,a))
    for z,x,a in sorted(q): leaf(d,x,N,a,N*r.uniform(.50,.96),N*.013,72+84*z,G,2.6,False)
    return im
def lavender():
    r=random.Random(3); im,d=cell(); q=[(r.random(),N*(.5+r.gauss(0,.12)),0) for i in range(30)]
    for z,x,_ in sorted(q):
        a=-math.pi/2+(x/N-.5)*1.7+r.uniform(-.12,.12); L=N*r.uniform(.68,.95); ca,sa=math.cos(a),math.sin(a); d.line([(x,N),(x+ca*L,N+sa*L)],fill=col(92+35*z,(.95,1.05,.80)),width=8)
        for k in range(13):
            t=.55+.45*k/12; w=N*.021*math.sin(math.pi*min(1,(k+2)/14))+4
            for s in(-1,1): X,Y=x+ca*L*t+s*w*.75+r.uniform(-4,4),N+sa*L*t; d.ellipse([X-w,Y-w*.85,X+w,Y+w*.85],fill=col(105+55*z+r.uniform(-12,16),(.94,.80,1.30)))
    return im
def agave():
    r=random.Random(6); im,d=cell()
    for i in range(17):
        a=-math.pi/2+(i%2*2-1)*(1.38-1.38*(i//2)/8.5); leaf(d,N/2,N*.98,a,N*(.60+.32*(i/17)),N*.050,84+4.2*i,(.92,1.04,.96),1.5)
    return im
def flower():
    r=random.Random(12); im=grass(); d=ImageDraw.Draw(im)
    for i in range(13):
        x,y=N*r.uniform(.16,.84),N*r.uniform(.08,.55); R=N*r.uniform(.045,.06)
        for p in range(6): a=p*1.047; X,Y=x+math.cos(a)*R*.7,y+math.sin(a)*R*.6; d.ellipse([X-R*.5,Y-R*.42,X+R*.5,Y+R*.42],fill=col(188+r.uniform(-14,10)))
        d.ellipse([x-R*.3,y-R*.25,x+R*.3,y+R*.25],fill=col(175,(1,.8,.3)))
    return im
CELLS=[cluster(1,85,.21,.050),cluster(2,190,.12,.030,.43),pine(False),frond(),blossom(),grass(),lavender(),fern(),pine(True),agave(),flower(),cluster(7,60,.26,.036)]
sheet=np.zeros((1024,1024,4),np.uint8)
for i,im in enumerate(CELLS):
    im=im.resize((C,C),Image.LANCZOS) ; a=np.array(im).astype(float); m=a[...,3:]/255
    # Spread colour under the clear parts so that edges have no dark rim
    p=a[...,:3]*m; w=m.copy(); f=a[...,:3].copy(); done=m[...,0]>.6
    for rad in(1,2,4,8,24,70):
        P=uniform_filter(p,(2*rad+1,2*rad+1,1)); Q=uniform_filter(w[...,0],2*rad+1)
        ok=(~done)&(Q>.02); f[ok]=P[ok]/Q[ok][:,None]; done|=ok
    a[...,:3]=np.where(m>.98,a[...,:3],f); a[[0,1,-1,-2]]*=[1,1,1,0] if i not in(5,6,9,10) else 1; a[:,[0,1,-1,-2],3]*=0 if i not in(2,3,7,8) else 1
    if i in(5,6,9,10): a[[0,1],:,3]=0
    sheet[(i//4)*C:(i//4+1)*C,(i%4)*C:(i%4+1)*C]=np.clip(a,0,255)
rgb=np.asarray(Image.fromarray(sheet[...,:3]).resize((512,512),Image.BOX)); out=bytearray()
for k in range(3): out+=np.diff((rgb[...,k]>>2).astype(np.int16),axis=1,prepend=0).astype(np.uint8).tobytes()
out+=(sheet[...,3]>>3).tobytes(); open(sys.argv[1],'wb').write(out)
import zlib; print(len(zlib.compress(bytes(out),9)))
if len(sys.argv)>2: b=Image.new('RGB',(1024,1024),(120,160,190)); im=Image.fromarray(sheet); b.paste(im.convert('RGB'),(0,0),im.split()[3]); b.save(sys.argv[2])
