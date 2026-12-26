"""Cuts the game's sounds from the recordings of earshot: python3 art/sounds.py <package/files of npm @storytype/sounds-earshot 1.6.1>
Writes assets/sounds.bin (names, lengths, then 16-bit mono at 44.1 kHz) and assets/sound-credits.txt."""
import sys,subprocess,struct,re,os
import numpy as np
SRC=sys.argv[1]; R=44100
def rec(n):
    b=subprocess.run(['ffmpeg','-v','error','-i',f'{SRC}/{n}.mp3','-ac','1','-ar',str(R),'-f','f32le','-'],capture_output=True,check=True).stdout; a=np.frombuffer(b,np.float32).copy(); used.add(n); return a
used=set()
def onset(a,th=.03,pre=.002): i=int(np.argmax(np.abs(a)>th*np.abs(a).max()*1.0+1e-4)); return a[max(0,i-int(pre*R)):]
def pitch(a,r): x=np.arange(0,len(a)-1,r); return np.interp(x,np.arange(len(a)),a).astype(np.float32)
def fade(a,out=.02,length=None):
    if length: a=a[:int(length*R)]
    a=a.copy(); n=min(len(a),int(out*R)); a[-n:]*=np.linspace(1,0,n)**2; return a
def level(a,p): return a/np.abs(a).max()*p
def mix(*xs):
    n=max(int(t*R)+len(a) for a,t in xs); o=np.zeros(n,np.float32)
    for a,t in xs: i=int(t*R); o[i:i+len(a)]+=a
    return o
S={}
cl=onset(rec('clash-sword'),.12); hm=onset(rec('hit-metal')); ping=rec('note-metal_ping'); tri=rec('note-triangle'); spring=rec('jump-spring')
# Blade on blade: the clash, and thin steel ringing on.
for k,r in (('a',1.0),('b',1.09),('c',.93)): S['clash_'+k]=level(fade(mix((level(cl,.9),0),(level(pitch(hm,1.55*r),.42),0),(level(pitch(ping,1.22*r),.16),.004)),.25,.75),.86)
# A touch: the button knocks, then the whole wire figure hums like a spring.
S['touch']=level(fade(mix((level(onset(rec('knock-wood')),.6),0),(level(pitch(hm,1.2),.45),0),(level(pitch(spring,.86),.75),.012),(level(pitch(ping,.75),.12),.0)),.2,.9),.85)
S['spring']=level(fade(pitch(spring,1.2),.1),.7)
S['swish']=level(fade(onset(rec('swish-blade'),.05),.05),.6); S['leap']=level(fade(mix((onset(rec('swing-blade'),.05),0),(level(rec('whoosh_fast-tight')[int(.05*R):],.25),0)),.05),.6)
sh=rec('shine-blade'); S['tell']=level(fade(onset(sh,.08),.08),.5)
S['hop']=level(fade(rec('whoosh-cloth')[int(.12*R):],.06),.5); S['land']=level(fade(onset(rec('land-wood')),.05),.7)
st=onset(rec('tick-wood')); fl=onset(rec('step-floorboard'),.1); S['step_a']=level(fade(mix((level(st,.35),0),(level(fl,.5),0)),.05,.16),.6); S['step_b']=level(fade(mix((level(pitch(st,.88),.35),0),(level(pitch(fl,1.12),.5),0)),.05,.16),.6)
S['fall']=level(fade(mix((level(spring,.5),0),(level(onset(rec('metal-drop')),.9),.42),(level(pitch(onset(rec('metal-drop')),1.2),.5),.60),(level(onset(rec('coins-floor')),.22),.45)),.2),.85)
S['ring']=level(fade(mix((level(pitch(tri,1.0),.5),0),(level(onset(rec('coin-chip')),.4),0)),.5,1.1),.6)
S['tap']=level(fade(onset(rec('tick-metal')),.03,.10),.45); S['wear']=level(fade(onset(rec('coin-chip')),.1),.6); S['no']=level(fade(pitch(onset(rec('knock-wood')),.7),.04),.6)
S['meow']=level(fade(onset(rec('cat-meow')),.05),.5); S['purr']=level(fade(rec('cat-purr'),.1,1.4),.4)
for n,f,l in (('vibes','note-vibraphone',2.6),('bass','note-upright_bass',1.1),('keys','note-electric_piano',2.4),('piano','note-felt_piano',1.6),('guitar','note-muted_guitar',.3),('glock','note-glockenspiel',1.6),('kick','kick-soft',None),('brush','snare-brush',None),('hat','hat-closed',.18),('rim','rim-click',None),('shake','shaker-tick',.2)): S[n]=level(fade(onset(rec(f),.02,.001),.3 if l and l>1 else .03,l),.8)
S['clap']=level(fade(onset(rec('clap-group')),.06,.5),.7)
with open('assets/sounds.bin','wb') as f:
    f.write(struct.pack('<i',len(S)))
    for n,a in S.items(): b=n.encode(); d=(np.clip(a,-1,1)*32767).astype('<i2'); f.write(struct.pack('<i',len(b))+b+struct.pack('<i',len(d))+d.tobytes())
rows=[]
for l in open(f'{SRC}/CREDITS-RECORDINGS.md',encoding='utf8'):
    if l.startswith('- '):
        k=[u for u in used if f'`{u.split("-",1)[0]}/{u.split("-",1)[1]}`' in l or f'`{u.replace("-","/")}`' in l]
        if k: rows.append(re.sub(r': `.*','',l.strip())+' -> '+', '.join(sorted(k)))
lic=open(f'{SRC}/LICENSE-EARSHOT.md',encoding='utf8').read(); lic=lic[lic.index('MIT License'):]
open('assets/sound-credits.txt','w',encoding='utf8').write('SOUNDS OF FENCING IN STYLE\n\nMade by art/sounds.py from sounds of "earshot" by Leon Lin (https://github.com/Leonxlnx/earshot, MIT licence below), as published in the\nnpm package @storytype/sounds-earshot 1.6.1. The tunes were written for this game.\n\nUsed: '+', '.join(sorted(used))+'\n\nThose made from recordings go back to these, in the public domain (CC0 1.0 or an explicit dedication):\n\n'+'\n'.join(rows)+'\n\nLETTERING\n\nHershey Script Simplex, drawn by Dr. A. V. Hershey at the U.S. National Bureau of Standards. The font data in the machine-readable form\nused here was distributed by James Hurt, Cognition, Inc., and taken from the Python package Hershey-Fonts by apshu (MIT).\n\n'+lic)
print({k:round(len(a)/R,2) for k,a in S.items()},len(rows)); print(os.path.getsize('assets/sounds.bin'))
