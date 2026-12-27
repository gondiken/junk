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
W='VCSL'
# steps on a hard floor and on wooden stairs, heavier with something on the back
for k,n in enumerate(('step-tile','step-wood','step-concrete')): put('step%d'%k,.35,.04,.14,(pitch(on(n),1+.06*k),.8,0))
put('stair',.4,.05,.18,(on('step-floorboard'),.8,0)); put('duct',.5,.15,.4,(lp(on('step-metal'),3200),.8,0),(lp(on('hit-metal'),900),.3,.01)); put('climb',.45,.1,.3,(on('leather-grab'),.5,0),(lp(on('tick-metal'),3000),.5,.05))
put('take',.7,.3,.9,(on('swipe-cloth'),.4,0),(on('note-vibraphone'),.55,.03),(pitch(on('note-vibraphone'),1.335),.5,.13)); put('gold',.6,.25,.8,(on('coins-handful'),.6,0),(pitch(on('note-vibraphone'),1.5),.35,.05)); put('safe',.85,.3,1.,(on('dial-click'),.5,0),(on('dial-click'),.5,.10),(on('lock-latch'),.7,.22),(lp(on('gate-metal'),2500),.4,.3),(on('note-vibraphone'),.4,.35))
put('heavy',.7,.2,.6,(on('drop-sack'),.6,0),(on('note-vibraphone'),.4,.1)); put('door',.5,.15,.5,(on('door-open'),.7,0)); put('lock',.6,.15,.55,(on('lock-key'),.8,0)); put('pick',.5,.1,.6,(on('tick-metal'),.5,0),(on('tick-key'),.5,.12),(on('lock-latch'),.7,.3))
put('key',.7,.25,.7,(on('keys-jingle'),.7,0),(pitch(on('note-vibraphone'),1.335),.35,.05)); put('beep',.75,.05,.62,*[(pitch(on('alarm-chip'),1)[:4200],.6,.0),(pitch(on('alarm-chip'),1)[:4200],.6,.2),(pitch(on('alarm-chip'),1)[:4200],.6,.4)]); put('hip',.5,.05,.35,(pitch(on('alarm-chip'),1)[:4200],.6,0),(on('tap-soft'),.3,.2))
put('ring',.6,.2,1.4,(on('phone-ring',.05),.7,0)); put('kettle',.5,.3,1.3,(on('kettle-whistle',.1),.6,0)); put('tea',.5,.2,.8,(on('cup-set'),.6,0),(on('drink-pour'),.4,.1)); put('flush',.55,.5,1.8,(on('toilet-flush',.05),.7,0)); put('shutter',.7,.2,.8,(on('garage_door-open',.05),.6,0),(on('gate-metal'),.4,.4))
put('switch',.7,.1,.3,(on('switch-industrial'),.8,0)); put('plate',.6,.1,.3,(on('click-thock'),.8,0)); put('light',.6,.08,.2,(on('switch-light'),.8,0)); put('clock',.7,.9,2.2,(on('note-hand_bell'),.6,0),(pitch(on('note-hand_bell'),.8),.6,.55)); put('lift',.6,.4,1.,(on('elevator-ding'),.7,0))
put('bark',.7,.1,.5,(on('dog-small'),.8,0)); put('growl',.7,.2,.9,(on('dog-bark'),.8,0),(on('dog-bark'),.7,.32)); put('munch',.5,.1,.6,(on('apple-bite'),.6,0),(on('apple-bite'),.5,.25)); put('scared',.6,.15,.7,(pitch(on('gasp-breath',.1),1.25),.7,0),(on('step-tile'),.4,.25),(on('step-tile'),.4,.38),(on('step-tile'),.4,.5))
put('alert',.65,.15,.6,(on('braam-hit',.1)[:9000]*.3,.25,0),(pitch(on('note-pizzicato'),.75),.7,0),(pitch(on('note-pizzicato'),1.06),.7,.13)); put('hide',.5,.12,.4,(on('door-slide',.1),.4,0),(on('swipe-cloth'),.5,.05)); put('wheels',.4,.2,.8,(lp(on('skateboard-roll',.05),2500),.7,0)); put('chat',.5,.1,.5,(pitch(on('note-pizzicato'),1.5),.5,0),(pitch(on('note-pizzicato'),1.68),.5,.12),(pitch(on('note-pizzicato'),2),.5,.24)); put('laser',.4,.1,.3,(lp(on('switch-electronic'),5000),.6,0)); put('fish',.6,.15,.7,(on('tape-roll'),.4,0),(on('keys-jingle'),.6,.3))
put('caught',.95,.7,1.7,(on('whistle-referee')[:9000],.35,0),(on('timpani-hit'),.7,0),(pitch(on('stab-chord',.1),.8),.35,0),(on('record-scratch'),.45,.02)); put('out',.7,.4,1.3,(on('car_door-slam'),.6,0),(on('note-vibraphone'),.45,.15),(pitch(on('note-vibraphone'),1.26),.45,.27),(pitch(on('note-vibraphone'),1.5),.5,.39))
put('grab',.45,.06,.16,(on('marker-whiteboard',.1)[:4000],.7,0)); put('locked',.6,.08,.3,(on('door-knock')[:5000],.4,0),(on('tick-metal'),.6,.02)); put('undo',.45,.06,.2,(on('swish-flick'),.7,0)); put('go',.9,.5,1.4,(on('snap-finger'),.8,0),(on('snap-finger'),.8,.22),(on('car_engine-start',.05)[:26000],.35,.35)); put('win',.9,1.2,3.4,*[(pitch(on('note-vibraphone'),2**(k/12)),.45,t) for k,t in ((0,0),(4,.13),(7,.26),(12,.42),(16,.42))],(on('crowd-cheer',.05),.10,.4),(on('cash_register-open'),.5,.62))
put('page',.4,.1,.4,(on('page-turn'),.7,0)); put('press',.5,.05,.12,(on('click-thock'),.8,0)); put('robbed',.8,.6,1.8,(pitch(on('note-pizzicato'),1),.7,0),(pitch(on('note-pizzicato'),.944),.7,.2),(pitch(on('note-pizzicato'),.89),.7,.4),(pitch(on('note-pizzicato'),.667),.9,.65),(on('laugh-person',.1),.15,.5)); put('set',.6,.08,.3,(on('stamp-press'),.7,0))
used|={'note-upright_bass','snap-finger','ride-ping','kick-punch','snare-tight','hat-closed','tambourine-hit','rim-click','shaker-tick','conga-open','conga-muted','tom-mid','tom-floor','snare-brush','crash-bright'}  # in the songs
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
head='''SOUNDS OF HEIST IN STYLE

The songs were written for this game (art/songs.py) and recorded note by note with real instruments:

- piano, nylon guitar, electric guitar, electric bass, organ, xylophone, saxophone, clarinet, flute, trumpet, trombone, tuba and violin from "tonejs-instruments"
  by Nicholaus P. Brosowsky (https://github.com/nbrosowsky/tonejs-instruments), whose samples come from public domain sources and are under the licence Creative
  Commons Attribution 3.0 (https://creativecommons.org/licenses/by/3.0/), taken from the npm packages tonejs-instrument-*-mp3. Notes were tuned, shaped, filtered and mixed;
- woodblocks from the "Versilian Community Sample Library" by Versilian Studios (public domain, CC0 1.0), taken from the npm package @minicut/music-samples-1 1.0.0;
- upright bass, drums, cymbals and finger snaps from earshot, below.

The songs are read by "Concentus" 1.0.2 (lib/, https://github.com/jaredmdobson/concentus, after https://github.com/lostromb/concentus), an Opus decoder in
Java by Logan Stromberg, published by Jared Dobson, from the work of Xiph.Org, Skype, CSIRO, Microsoft and others; its licence is in lib/.

The other sounds are made from "earshot" by Leon Lin (https://github.com/Leonxlnx/earshot, MIT licence below), taken from the npm
package @storytype/sounds-earshot 1.6.1, then cut, pitched, filtered and mixed by art/sounds.py.

Used: '''
open('assets/sound-credits.txt','w',encoding='utf8').write(head+', '.join(sorted(used))+'\n\nRecordings behind them:\n'+'\n'.join(rows)+'\n\n'+lic)
print(len(S),os.path.getsize('assets/sounds.bin'),len(rows))
