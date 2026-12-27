"""A small studio for art/songs.py: players that phrase (slurs, scoops, falls, trills, vibrato, notes that swell and brighten), drums, a room and a mix.
set_up() takes the folders with the unpacked recordings: npm tonejs-instrument-*-mp3, earshot's mp3 files, and the two parts of npm @minicut/music-samples."""
import subprocess,glob,re,os
import numpy as np
from scipy.signal import fftconvolve,butter,sosfilt,sosfiltfilt
from scipy.ndimage import uniform_filter1d
SR=48000; NPM=EAR=VS=KEEP=None
def set_up(npm,ear,vs,keep):
    global NPM,EAR,VS,KEEP; NPM=npm+'/tonejs-instrument-%s-mp3/package/'; EAR=ear+'/'; VS=vs+'/'; KEEP=keep; os.makedirs(keep,exist_ok=True)
PC={'C':0,'D':2,'E':4,'F':5,'G':7,'A':9,'B':11}
def mid(s): m=re.match(r'([A-G])([#sb]?)(-?\d)',s); return PC[m[1]]+{'':0,'#':1,'s':1,'b':-1}[m[2]]+12*(int(m[3])+1)
def load(f):
    c=KEEP+'/'+re.sub(r'\W','_',f)+'.npy'
    if os.path.exists(c): return np.load(c)
    a=np.frombuffer(subprocess.run(['ffmpeg','-v','error','-i',f,'-ac','1','-ar',str(SR),'-f','f32le','-'],capture_output=True,check=True).stdout,np.float32).copy(); np.save(c,a); return a
def filt(a,lo=None,hi=None,o=2):
    if lo: a=sosfilt(butter(o,lo,'hp',fs=SR,output='sos'),a)
    if hi: a=sosfilt(butter(o,hi,'lp',fs=SR,output='sos'),a)
    return a
def bell(a,f,db,q=1.):
    from scipy.signal import lfilter
    A=10**(db/40); w=2*np.pi*f/SR; al=np.sin(w)/(2*q); b=[1+al*A,-2*np.cos(w),1-al*A]; c=[1+al/A,-2*np.cos(w),1-al/A]; return lfilter(np.array(b)/c[0],np.array(c)/c[0],a)
def f0(a,guess):
    """Measured pitch in midi close to guess."""
    x=a[int(.4*SR):int(.4*SR)+32768]; 
    if len(x)<16384: x=a[-16384:]
    X=np.abs(np.fft.rfft(x*np.hanning(len(x)),1<<19)); hz=SR/(1<<19); best=(0,guess)
    for c in np.arange(-1,1.001,.02):
        h=440*2**((guess+c-69)/12); s=sum(np.log1p(100*X[int(h*k/hz+.5)]/X.max()) for k in range(1,9) if h*k<9000)
        best=max(best,(s,guess+c))
    return best[1]
class Inst:
    """Recorded notes of one instrument: start trimmed, tuned, evened out."""
    def __init__(s,files,eq=None):
        s.n=[]
        for f,m in files:
            a=load(f).astype(np.float64); n=480; e=np.sqrt(np.maximum(uniform_filter1d(a**2,n),0)); mx=np.percentile(e,95); i=int(np.argmax(e>.06*mx)); a=a[max(0,i-240):]
            a=filt(a,max(25,440*2**((m-69)/12)*.6))
            e=np.sqrt(uniform_filter1d(a**2,int(.25*SR))+1e-12); body=np.median(e[int(.2*SR):int(1.5*SR)]); g=(body/np.maximum(e,body*.25))**.7; g[:int(.12*SR)]=g[int(.12*SR)]
            a=a*g/body*.1; e2=np.sqrt(np.maximum(uniform_filter1d(a**2,n),0)); j=int(np.argmax(e2>.06)); 
            if j>int(.05*SR): a=a[j-int(.05*SR):]
            a[:96]*=np.linspace(0,1,96)
            if eq: a=eq(a)
            e3=np.sqrt(np.maximum(uniform_filter1d(a**2,480),0)); j=int(np.argmax(e3>.05)); a=a[max(0,j-int(.018*SR)):]; a[:192]*=np.linspace(0,1,192)
            s.n.append((f0(a,m),a))
        s.n.sort(key=lambda x:x[0])
    def near(s,m,k=0): return sorted(s.n,key=lambda x:abs(x[0]-m))[min(k,len(s.n)-1)]
def tj(name,lo=0,hi=127): return [(f,mid(os.path.basename(f)[:-4])) for f in sorted(glob.glob(NPM%name+'*.mp3')) if lo<=mid(os.path.basename(f)[:-4])<=hi]
def vs(d,dyn,lo=0,hi=127):
    o=[]
    for f in sorted(glob.glob(VS+'1/package/VSCO-2-CE/Brass/'+d+'/sus/*.wav')):
        m=re.search(r'_sus_([A-G]#?\d)_v(\d)',f)
        if int(m[2])==dyn: k=mid(m[1])+12; o+=[(f,k)] if lo<=k<=hi else []
    return o
class Note:
    def __init__(s,t,d,m,v=1,slur=False,orn='',stac=False): s.t,s.d,s.m,s.v,s.slur,s.orn,s.stac=t,d,m,v,slur,orn,stac
def line(text,bpm,t0=0,shift=0,harm=None,swing=.0):
    """'D4:3^ ~F4:2m r:2 | ...': a note, its length in sixteenths, then marks: ^ accent, . short, m turn, t trill, / scoop, \\ fall, v vibrato; ~ before it slurs."""
    six=60/bpm/4; out=[]; p=0
    for w in text.replace('|',' ').split():
        m=re.match(r'(~?)([A-G][#b]?\d|r):([\d.]+)(\S*)',w); d=float(m[3])
        if m[2]!='r':
            k=mid(m[2]); k=harm(k) if harm else k
            t=p*six+(swing*six if p%2==1 else 0); a=1+.16*('^' in m[4])+(.05 if p%4==0 else -.04 if p%2 else 0)
            out.append(Note(t0+t,d*six,k+shift,a,bool(m[1]),m[4].replace('^','').replace('.',''),'.' in m[4]))
        p+=d
    return out,t0+p*six
def scale(root,steps):
    def shift(k,n):
        ks=[o*12+root%12+s for o in range(11) for s in steps]; i=int(np.argmin([abs(x-k) for x in ks])); return ks[i+n]
    return shift
def perform(inst,notes,total,seed=0,late=0.,human=.006,cents=5,vib=(5.6,.16),glide=.035,bright=1.,gain=1.,pick=0,legato=.93,breath=0.,up=None):
    """One player plays a line."""
    r=np.random.default_rng(seed); out=np.zeros(int(total*SR)+SR); drift=r.normal(0,cents/100); lag=late+r.normal(0,human*.6); six=.11
    turn=up or (lambda k:k+1)
    ev=[]
    for i,n in enumerate(notes):   # ornaments become slurred notes of their own
        if 'm' in n.orn and n.d>.1: g=min(.062,n.d*.22); ev+=[Note(n.t,g,n.m,n.v,n.slur),Note(n.t+g,g,turn(n.m),n.v*.95,True),Note(n.t+2*g,n.d-2*g,n.m,n.v,True,n.orn.replace('m',''),n.stac)]
        elif 't' in n.orn:
            g=.066; c=int(n.d*.8/g)//2*2; ev+=[Note(n.t+q*g,g,n.m if q%2==0 else turn(n.m),n.v*(.9+.15*q/c),n.slur or q>0) for q in range(c)]; ev.append(Note(n.t+c*g,n.d-c*g,n.m,n.v,True,'',n.stac))
        else: ev.append(n)
    prev=None
    for i,n in enumerate(ev):
        nx=ev[i+1] if i+1<len(ev) else None; tied=nx is not None and nx.slur and abs(nx.t-(n.t+n.d))<.03
        t=n.t+lag+(0 if n.slur and prev else r.normal(0,human)); d=n.d*(.52 if n.stac else legato) if not tied else n.d+.03
        if '\\' in n.orn: d=max(d,.30)
        rel=.03 if tied else .05; L=int((d+rel)*SR); x=np.arange(L)/SR
        p=np.full(L,n.m+drift+r.normal(0,cents/160))
        if n.slur and prev: p+=(prev.m-n.m)*np.exp(-(x/(glide*.45))**1.5)
        else: p-=(.9 if '/' in n.orn else .12+.1*r.random())*np.exp(-x/(.055 if '/' in n.orn else .018))
        q=np.clip((x-.16)/.22,0,1); w=vib[0]*(1+r.normal(0,.04)); p+=vib[1]*(1.7 if 'v' in n.orn else 1)*q*np.sin(2*np.pi*w*x+r.random()*6)
        w2=np.cumsum(r.normal(0,1,L//480+2)); w2-=np.linspace(w2[0],w2[-1],len(w2)); p+=.012*np.interp(x*100,np.arange(len(w2)),w2)
        if '\\' in n.orn: q=np.clip((x-d*.45)/(d*.6),0,1); p-=5.5*q**1.6
        sm,a=inst.near(n.m,pick); st=int((.14+.1*r.random())*SR) if n.slur and prev else 0
        pos=st+np.concatenate([[0],np.cumsum(2**((p-sm)/12))[:-1]]); end=len(a)-2
        if pos[-1]>end: pos=np.minimum(pos,2*end-pos); pos=np.clip(pos,0,end)
        j=pos.astype(int); f=pos-j; y=a[j]+(a[j+1]-a[j])*f
        # strength over the note: a push at the start, settles, long notes grow again
        dyn=n.v*(.80+.28*np.exp(-x/.07)+(.22*np.clip((x-.18)/.5,0,1)if d>.35 else 0)) if not(n.slur and prev) else n.v*(.90+.1*np.clip(x/.2,0,1))
        dyn*=1+.03*np.interp(x*100,np.arange(len(w2)),w2)/3
        dark=filt(y,None,900+350*(n.m-55)/12,1); b=np.clip(.45+(dyn-.72)*2.6*bright,.15,2.2); y=dark+(y-dark)*b
        at=.022 if n.slur and prev else .004; e=np.minimum(1,x/at)*np.clip((d+rel-x)/rel,0,1)**1.3
        if '\\' in n.orn: e*=1-.75*np.clip((x-d*.45)/(d*.6),0,1)
        k=int(max(0,t)*SR); o=y*dyn*e; o=o[:max(0,len(out)-k)]; out[k:k+len(o)]+=o; prev=n if tied else None
    return out*gain
def section(inst,notes,total,players,seed=0,**k):
    """Several players on one line: (pan, gain) each; nobody quite together."""
    L=np.zeros((int(total*SR)+SR,2)); insts=inst if isinstance(inst,list) else [inst]
    for i,(pan,g) in enumerate(players):
        y=perform(insts[i%len(insts)],notes,total,seed*17+i,pick=i//len(insts)%3,late=.004*i,**k)*g; L[:,0]+=y*np.cos((pan+1)*np.pi/4); L[:,1]+=y*np.sin((pan+1)*np.pi/4)
    return L
def hit(f,length=None,rate=1.,lo=None,hi=None,out=.04):
    a=load(f if '/' in f else EAR+f+'.mp3').astype(np.float64); i=int(np.argmax(np.abs(a)>.03*np.abs(a).max())); a=a[max(0,i-24):]
    if rate!=1: a=np.interp(np.arange(0,len(a)-1,rate),np.arange(len(a)),a)
    if length: a=a[:int(length*SR)].copy(); k=min(len(a),int(out*SR)); a[-k:]*=np.linspace(1,0,k)**2
    a=filt(a,lo,hi); return a/np.abs(a).max()
def kit(pattern,sounds,bpm,bars,t0,total,seed=1,human=.004,swing=0.):
    """pattern: {name:'x..o' sixteenths, repeated; X loud, x plain, o soft}; sounds: {name:([recordings],gain,pan)}"""
    r=np.random.default_rng(seed); L=np.zeros((int(total*SR)+SR,2)); six=60/bpm/4
    for n,s in pattern.items():
        s=s.replace(' ',''); rec,g,pan=sounds[n]
        for i in range(int(bars*16)):
            c=s[i%len(s)]
            if c=='.': continue
            v={'X':1.,'x':.72,'o':.42,',':.2}[c]*(1+r.normal(0,.07)); a=rec[r.integers(len(rec))]; a=a if v>.6 else filt(a,None,3000+7000*v,1)
            rt=1+r.normal(0,.008); a=np.interp(np.arange(0,len(a)-1,rt),np.arange(len(a)),a); k=int(max(0,t0+i*six+(swing*six if i%2 else 0)+r.normal(0,human))*SR); a=a[:max(0,len(L)-k)]*v*g
            L[k:k+len(a),0]+=a*np.cos((pan+1)*np.pi/4)*1.2; L[k:k+len(a),1]+=a*np.sin((pan+1)*np.pi/4)*1.2
    return L
def room(sec=.9,pre=.012,seed=3,hi=5500):
    r=np.random.default_rng(seed); n=int((sec*1.4+pre)*SR); o=np.zeros((n,2)); t=np.arange(n)/SR
    for c in (0,1):
        w=r.normal(0,1,n); tail=filt(w,180,hi,1)*np.exp(-6.9*t/sec)+.5*filt(w,180,1800,1)*np.exp(-6.9*t/(sec*1.25)); tail*=np.clip((t-pre)/.02,0,1); o[:,c]=tail*.02
        for k in range(14): i=int((pre*.6+.055*r.random()**1.3)*SR); o[i,c]+=.32*r.choice([-1,1])*np.exp(-i/SR/.03)
    return o
def shelf(a,f,db):
    h=filt(a,f,None,1); return a+(10**(db/20)-1)*h
def exc(x,k=2.5,g=.5,f=2500):
    h=filt(x,900); h=h/np.sqrt((h**2).mean())*.3; h=np.tanh(h*k+.35)-np.tanh(.35); return x+g*np.sqrt((x**2).mean())/.3*filt(h,f,9000,1)
def drive(x,k): return np.tanh(x*k)/k
def wet(x,ir): return np.stack([fftconvolve(x[:,c],ir[:,c])[:len(x)] for c in(0,1)],1)
def glue(x,thr=-16,ratio=2.5,att=.012,rel=.12):
    e=np.sqrt(uniform_filter1d((x**2).mean(1),int(.01*SR))+1e-12); h=e[::48]; g=np.zeros(len(h)); s=0.; A=np.exp(-.001/att);R=np.exp(-.001/rel)
    for i,v in enumerate(20*np.log10(h)):
        w=max(0,v-thr)*(1-1/ratio); s=w+(s-w)*(A if w>s else R); g[i]=s
    return x*(10**(-np.interp(np.arange(len(x)),np.arange(len(h))*48,g)/20))[:,None]
