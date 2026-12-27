"""Cuts the game's sounds from the recordings of earshot: python3 art/sounds.py <folder with the mp3 files of npm @storytype/sounds-earshot 1.6.1>
Writes assets/sounds.bin (count; for each its name and length; then 16-bit mono at 32 kHz, big-endian numbers, little-endian samples) and assets/sound-credits.txt."""
import sys,subprocess,struct,re,os
import numpy as np
from scipy.signal import butter,sosfilt
SRC=sys.argv[1]; R=32000; used=set()
def rec(n):
    b=subprocess.run(['ffmpeg','-v','error','-i',f'{SRC}/{n}.mp3','-ac','1','-ar',str(R),'-f','f32le','-'],capture_output=True,check=True).stdout; used.add(n); return np.frombuffer(b,np.float32).copy()
def on(n,th=.03): a=rec(n); i=int(np.argmax(np.abs(a)>th*np.abs(a).max()+1e-4)); return a[max(0,i-60):]
def pitch(a,r): return np.interp(np.arange(0,len(a)-1,r),np.arange(len(a)),a).astype(np.float32)
def fade(a,out=.02,length=None):
    a=a[:int(length*R)].copy() if length else a.copy(); n=min(len(a),int(out*R)); a[-n:]*=np.linspace(1,0,n)**2; return a
def lp(a,f): return sosfilt(butter(2,f,'lp',fs=R,output='sos'),a).astype(np.float32)
def hp(a,f): return sosfilt(butter(2,f,'hp',fs=R,output='sos'),a).astype(np.float32)
def lv(a,p): return a/np.abs(a).max()*p
def mix(*xs):
    o=np.zeros(max(int(t*R)+len(a) for a,t in xs),np.float32)
    for a,t in xs: o[int(t*R):int(t*R)+len(a)]+=a
    return o
S={}
def put(name,p,out,length,*xs): S[name]=lv(fade(mix(*[(lv(a,g),t) for a,g,t in xs]),out,length),p)
put('throw',.6,.12,.45,(on('whoosh-rope',.1),.7,0),(on('whip-swish'),.5,.02))
put('grip',.7,.2,.6,(on('hit-metal'),.5,0),(pitch(on('chain-rattle'),1.1)[:12000],.35,.02),(on('leather-grab'),.5,.03))
put('grab',.5,.08,.3,(on('leather-grab'),.6,0),(on('swipe-cloth'),.4,0)); put('letgo',.5,.12,.4,(on('whoosh-cloth',.1),.6,0),(on('swish-soft'),.3,0))
put('land_w',.6,.06,.3,(on('land-wood'),.8,0)); put('land_s',.55,.06,.3,(on('land-dirt'),.8,0)); put('land_h',.8,.2,.6,(on('land-heavy'),.8,0),(on('impact-punch'),.4,0))
for k,n in enumerate(('step-floorboard','step-wood','step-floorboard')): put('stepw%d'%k,.4,.04,.16,(pitch(on(n),1+.07*k),.8,0))
for k,n in enumerate(('step-powder','step-mud','step-snow')): put('steps%d'%k,.35,.05,.18,(lp(pitch(on(n),1+.05*k),4500),.8,0))
for k,n in enumerate(('step-metal','step-metal','step-stone')): put('stepm%d'%k,.35,.05,.18,(lp(pitch(on(n),.9+.08*k),5000),.8,0))
put('hurt',.9,.15,.55,(on('hit-punch'),.8,0),(on('impact-punch'),.5,.01),(on('cloth-tear')[:5000],.25,.03)); put('toss',.55,.1,.35,(on('swing-heavy',.1),.7,0)); put('bump',.6,.08,.3,(on('thump-soft'),.7,0),(on('knock-hollow'),.4,0))
put('break',.85,.3,1.,(on('break-crate'),.9,0),(on('impact-deep'),.5,0)); put('sign',.8,1.2,3.2,(lp(on('rumble-quake',.05),900),.8,0),(lp(on('waves-pebbles',.05),2500),.35,.4)); put('wave',.95,1.5,4.,(on('splash-big'),.6,.1),(lp(on('waves-rocks',.05),4000),.7,0),(on('impact-deep'),.7,0),(lp(on('whoosh_big-deep',.05),2000),.6,0))
put('sea',.5,.8,6.,(lp(on('waves-rocks',.02),2600),.7,0),(lp(on('stream-river',.02),1500),.5,0)); put('ebb',.55,1.2,2.6,(lp(on('waves-sand',.05),3500),.7,0),(on('drain-gurgle'),.35,.3))
put('flip',.6,.1,.35,(on('knuckles-crack'),.5,0),(on('swish-flick'),.6,0)); put('snap',.75,.08,.3,(pitch(on('clave-click'),.55),.8,0),(on('trap-snap'),.6,0)); put('found',.7,.4,1.4,(on('pluck-kalimba_ring'),.6,0),(pitch(on('pluck-kalimba_ring'),1.5),.5,.12),(pitch(on('pluck-kalimba_ring'),2.0),.4,.24),(on('glass-clink'),.3,0))
put('lit',.6,.3,1.,(on('match-light'),.6,0),(on('fire-whoosh',.1),.5,.1)); put('bell',.9,1.2,3.2,(on('note-church_bell'),.8,0)); put('lost',.8,.6,1.8,(on('scream-person')[:14000]*.4,.25,0),(on('splash-plunge'),.7,.1),(lp(on('fall-sub'),900),.6,.1)); put('saved',.6,.4,1.1,(on('note-felt_piano'),.6,0),(pitch(on('note-felt_piano'),1.26),.5,.1),(pitch(on('note-felt_piano'),1.5),.5,.2))
put('plate',.7,.08,.3,(on('click-thock'),.7,0),(on('switch-industrial'),.5,0)); put('door',.8,.4,1.4,(on('gate-metal'),.8,0),(on('impact-metal'),.4,.5)); put('bounce',.7,.2,.6,(lp(on('jump-spring'),3000),.5,0),(on('drip-bloop'),.6,0),(pitch(on('ball-bounce'),.6),.5,0))
put('roar',.9,.5,1.7,(pitch(on('bear-growl',.05),.6),.8,0),(pitch(on('ship_horn-blast',.05),.7)[:40000],.3,0)); put('seacall',.9,1.2,3.6,(pitch(on('elephant-trumpet',.05),.28),.7,0),(pitch(on('note-singing_bowl'),.35),.5,0))
put('tear',.9,.4,1.3,(pitch(on('cloth-tear'),.6),.7,0),(on('impact-slam'),.7,.05),(pitch(on('bear-growl',.05),.8),.5,.1)); put('free',.8,.8,2.6,(on('gate-metal'),.4,0),(on('note-harp'),.5,.2),(pitch(on('note-harp'),1.26),.5,.35),(pitch(on('note-harp'),1.5),.5,.5),(pitch(on('note-harp'),2),.5,.65),(on('shine-sweep'),.15,.3))
put('slam',.95,.5,1.4,(on('impact-deep'),.9,0),(on('break-rock'),.5,.01),(on('land-heavy'),.6,0)); put('jump',.4,.08,.25,(on('whoosh-cloth',.1),.6,0),(on('jump-soft') if False else on('cloth-flag')[:8000],.4,0)); put('creak',.5,.2,.8,(on('swing-creak',.05),.7,0)); put('washed',.9,.8,2.2,(on('splash-plunge'),.8,0),(lp(on('underwater-deep',.05),1200),.7,.3))
put('heal',.6,.4,1.,(on('pluck-kalimba_soft'),.6,0),(pitch(on('pluck-kalimba_soft'),1.5),.5,.1)); put('iron',.9,.5,1.5,(on('impact-metal'),.7,0),(on('gate-metal'),.7,.02),(on('hammer-drop'),.5,.05)); put('no',.6,.15,.5,(on('knock-hollow'),.6,0),(on('door-creak',.05)[:12000],.4,.03)); put('glide',.4,.2,.6,(on('cloth-flag',.05),.7,0))
put('ink',.6,.3,.9,(on('splash-small'),.7,0),(on('bubble-rise'),.4,.1)); put('spark',.7,.15,.5,(on('glass-tap'),.4,0),(on('zap-laser')[:6000],.12,0),(on('crackle-vinyl')[:9000],.6,0),(on('whip-crack'),.5,0)); put('page',.45,.1,.4,(on('swish-stick'),.5,0),(on('swipe-paper'),.6,0)); put('tap',.55,.06,.2,(on('knock-wood'),.6,0),(on('tap-soft'),.5,0))
put('over',.8,1.2,3.0,(pitch(on('note-felt_piano'),.5),.7,0),(pitch(on('note-felt_piano'),.6),.5,.35),(lp(on('impact-deep'),500),.5,0)); put('clear',.75,1.,2.6,(on('note-felt_piano'),.5,0),(pitch(on('note-felt_piano'),1.498),.5,.16),(pitch(on('note-felt_piano'),2.),.5,.32),(pitch(on('note-felt_piano'),2.52),.5,.48),(on('timpani-hit'),.5,.48))
put('dive',.5,.4,1.2,(lp(on('underwater-deep',.05),1500),.7,0))
with open('assets/sounds.bin','wb') as f:
    f.write(struct.pack('>i',len(S)))
    for n,a in S.items(): b=n.encode(); f.write(struct.pack('>i',len(b))+b+struct.pack('>i',len(a)))
    for n,a in S.items(): f.write((np.clip(a,-1,1)*32767).astype('<i2').tobytes())
root=SRC
while not os.path.exists(f'{root}/CREDITS-RECORDINGS.md'): root=os.path.dirname(root)
rows=[]
for l in open(f'{root}/CREDITS-RECORDINGS.md',encoding='utf8'):
    if l.startswith('- '):
        k=[u for u in used if f'`{u.split("-",1)[0]}/{u.split("-",1)[1]}`' in l]
        if k: rows.append(re.sub(r': `.*','',l.strip())+' -> '+', '.join(sorted(k)))
lic=open(f'{root}/LICENSE-EARSHOT.md',encoding='utf8').read(); lic=lic[lic.index('MIT License'):]
head='''SOUNDS OF ALL ASHORE

The songs were written for this game (art/songs.py) and recorded note by note with real instruments:

- violins, cellos, French horn, trombone, timpani and orchestral drum from "VSCO 2 Community Edition" by Versilian Studios (public domain, CC0 1.0,
  https://github.com/sgossner/VSCO-2-CE), taken from the npm packages @minicut/music-samples-1 and @minicut/music-samples-2 1.0.0;
- solo cello, solo violin, contrabass, piano, nylon guitar, harp, flute and bassoon from "tonejs-instruments" by Nicholaus P. Brosowsky
  (https://github.com/nbrosowsky/tonejs-instruments), whose samples come from public domain sources and are under the licence Creative Commons
  Attribution 3.0 (https://creativecommons.org/licenses/by/3.0/), taken from the npm packages tonejs-instrument-*-mp3. Notes were tuned, shaped, filtered and mixed;
- small drums and cymbals from earshot, below.

The songs are read by "Concentus" 1.0.2 (lib/, https://github.com/jaredmdobson/concentus, after https://github.com/lostromb/concentus), an Opus decoder in
Java by Logan Stromberg, published by Jared Dobson, from the work of Xiph.Org, Skype, CSIRO, Microsoft and others; its licence is in lib/.

The other sounds are made from "earshot" by Leon Lin (https://github.com/Leonxlnx/earshot, MIT licence below), taken from the npm
package @storytype/sounds-earshot 1.6.1, then cut, pitched, filtered and mixed by art/sounds.py.

Used: '''
open('assets/sound-credits.txt','w',encoding='utf8').write(head+', '.join(sorted(used))+'\n\nRecordings behind them:\n'+'\n'.join(rows)+'\n\n'+lic)
print(len(S),os.path.getsize('assets/sounds.bin'),len(rows))
