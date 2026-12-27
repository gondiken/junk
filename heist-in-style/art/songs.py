"""Records the songs of the game into assets/songs.bin: songs.py <folder of the unpacked npm packages tonejs-instrument-*-mp3> <folder of earshot's mp3 files>
<folder with @minicut/music-samples-1 and -2 unpacked in 1/ and 2/> <folder for work files> [names of songs to record again]. Needs numpy, scipy, ffmpeg with libopus.
Every song has two layers that fit together: "low" (sneaking: bass, finger snaps, one tune) while a plan is drawn, and "top" (drums, brass) which comes in when the gang goes.
songs.bin: count; for each song its name (12 bytes), sixteenths a minute, sixteenths a bar, samples, bytes and packets of each layer; then the layers, each packet with its
length (2 bytes) before it: Opus, 48 kHz, stereo, 20 ms a packet, the first 312 samples not to be played. All numbers little-endian."""
import os,struct,subprocess,sys,wave,glob,re
from concurrent.futures import ProcessPoolExecutor
sys.path.insert(0,os.path.dirname(os.path.abspath(__file__)))
import band
from band import *
MIN=[0,2,3,5,7,8,10]; MAJ=[0,2,4,5,7,9,11]; HAR=[0,2,3,5,7,8,11]
# The tune of the gang: three steps on tiptoe, then a slide up to where the light is.
TA="""D4:2. r:2 F4:2. r:2 G#4:2^ ~A4:4 r:2|C5:2^ A4:2. r:2 G#4:2 ~G4:2 F4:2 D4:2. r:2|D4:2. r:2 F4:2. r:2 G#4:2^ ~A4:4 r:2|D5:3^ C5:3 A4:2 C5:6v r:2
|D4:2. r:2 F4:2. r:2 G#4:2^ ~A4:4 r:2|C5:2^ A4:2. r:2 G#4:2 ~G4:2 F4:2 D4:2. r:2|Bb4:3^ A4:3 G4:2 E4:3^ F4:3 G#4:2|A4:2.^ r:2 A3:2. r:2 D4:4^. r:4"""
TB="""F5:4^v ~E5:2 D5:2 A4:6v r:2|F5:2^ ~G5:2 F5:2 D5:2 C5:6v r:2|Bb4:2^ D5:2 F5:2 D5:2 E5:4^ ~D5:2 Bb4:2|A4:3^ C#5:3 E5:2 A5:6v r:2
|F5:4^v ~E5:2 D5:2 A4:6v r:2|F5:2^ ~G5:2 F5:2 D5:2 C5:6v r:2|Bb4:3^ A4:3 G4:2 G#4:3^ G4:3 E4:2|D4:2.^ r:2 A4:2. r:2 D5:4^. r:4"""
TAc='Dm F Dm Am Dm F A7 Dm'; TBc='Dm F Bb A7 Dm F A7 Dm'
WALK='0.....2.4...5.4.'; OOM='0...4...0...4...'; FUNK='0..0..5.0.4.7.5.'; BOSSA='0.....4.4.....0.'; TANGO='0.....0.4...0...'; SURF='0.0.0.0.4.4.5.4.'; WALK4='0...2...4...5...'
SONGS={
'crew':dict(bpm=116,sw=.60,sc=(62,HAR),ca=TAc,cb=TBc,a=TA,b=TB,form='iabab',lead=['cl','sx','xy','sx'],bass=(WALK4,'ub'),comp=('....x.....x.....','pi'),stab='......x.....x...',dr='swing'),
'toys':dict(bpm=132,sw=.56,sc=(65,MAJ),ca='F Dm Bb C F Dm Gm F',cb='Bb F G7 C7 Bb F C7 F',
 a="""C5:2. F5:2. A5:2.^ F5:2. C5:2. F5:2. A5:4^|A5:2.^ G5:2. F5:2. D5:2. F5:4^ r:4|Bb4:2. D5:2. F5:2.^ D5:2. Bb4:2. D5:2. F5:4^|E5:3^ F5:3 E5:2 C5:4. r:4
 |C5:2. F5:2. A5:2.^ F5:2. C5:2. F5:2. A5:4^|C6:2.^ A5:2. F5:2. A5:2. D5:4^ r:4|Bb5:2.^ A5:2. G5:2. F5:2. E5:2. D5:2. C5:2. E5:2.|F5:2.^ r:2 C5:2. r:2 F5:4^. r:4""",
 b="""D5:3^ F5:3 Bb5:2 A5:4 ~G5:2 F5:2|C5:3^ F5:3 A5:2 G5:4v ~F5:4|B4:3^ D5:3 G5:2 F5:4 ~E5:2 D5:2|C5:2.^ E5:2. G5:2. Bb5:2. A5:4^. G5:4.
 |D5:3^ F5:3 Bb5:2 A5:4 ~G5:2 F5:2|C5:3^ F5:3 A5:2 C6:6v r:2|Bb5:2.^ G5:2. E5:2. C5:2. A5:2.^ G5:2. E5:2. C5:2.|F5:2.^ A5:2. C6:2. A5:2. F5:4^. r:4""",form='iabab',lead=['xy','cl','xy','fl'],bass=(OOM,'be'),comp=('..x...x...x...x.','gn'),stab='x.....x.....x...',dr='march'),
'reel':dict(bpm=104,sw=.64,sc=(55,MIN),ca='Gm Gm Cm D7 Gm Gm Eb7 D7',cb='Cm Gm D7 Gm Cm Gm A7 D7',
 a="""r:2 G4:2 Bb4:2 C5:2 C#5:2^ ~D5:6v|r:2 Bb4:2 ~G4:2 F4:2 G4:6v r:2|r:2 C5:2 Eb5:2 F5:2 F#5:2^ ~G5:6v|F5:2^ ~Eb5:2 D5:2 C5:2 A4:6v r:2
 |r:2 G4:2 Bb4:2 C5:2 C#5:2^ ~D5:6v|r:2 F5:2 ~D5:2 Bb4:2 G4:6v r:2|G5:3^ ~F5:3 Eb5:2 C#5:3^ ~Bb4:3 G4:2|F#4:3^ A4:3 C5:2 D5:6v r:2""",
 b="""Eb5:6^v ~D5:2 C5:4 G4:4|D5:6^v ~C5:2 Bb4:4 G4:4|C5:3^ Bb4:3 A4:2 F#4:3 A4:3 C5:2|Bb4:6v ~A4:2 G4:6 r:2
 |Eb5:6^v ~F5:2 G5:4 Eb5:4|D5:6^v ~F5:2 D5:4 Bb4:4|C#5:3^ E5:3 G5:2 F5:3^ E5:3 C#5:2|D5:10v r:6""",form='iabab',lead=['sx','cl','sx','sx'],bass=(WALK4,'ub'),comp=('....x.........x.','pi'),stab='..x.....x.......',dr='swing'),
'masters':dict(bpm=122,sw=.5,sc=(60,HAR),ca='Cm G7 Cm Fm Bb7 Eb G7 Cm',cb='Fm Bb7 Eb Ab Fm G7 Cm G7',
 a="""C5:2. G4:2. C5:2. D5:2. Eb5:4^ C5:4|D5:2. G4:2. D5:2. Eb5:2. F5:4^ D5:4|Eb5:2.^ D5:2. C5:2. G4:2. Eb5:2. G5:2. F5:2. Eb5:2.|F5:4^ C5:4. Ab4:4. r:4
 |D5:2. Bb4:2. D5:2. F5:2. Ab5:4^ F5:4|G5:2.^ F5:2. Eb5:2. Bb4:2. G4:4. r:4|F5:2.^ Eb5:2. D5:2. C5:2. B4:2. D5:2. G5:2. B4:2.|C5:4^. G4:4. C5:4^. r:4""",
 b="""Ab5:6^v ~G5:2 F5:4 C5:4|Ab5:6^v ~G5:2 F5:4 D5:4|G5:6^v ~F5:2 Eb5:4 Bb4:4|Eb5:3^ D5:3 C5:2 Ab4:6v r:2
 |Ab5:6^v ~G5:2 F5:4 C5:4|D5:3^ F5:3 Ab5:2 G5:6v r:2|Eb5:2.^ C5:2. G5:2. Eb5:2. C6:4^ ~Bb5:2 Ab5:2|G5:4^. F5:4. D5:4. B4:4.""",form='iabab',lead=['pi','fl','vi','fl'],bass=(FUNK,'be'),comp=('..x..x....x..x..','gn'),stab='x..x......x..x..',dr='funk'),
'flour':dict(bpm=140,sw=.58,sc=(58,MAJ),ca='Bb G7 C7 F7 Bb G7 C7 Bb',cb='Eb Eb Bb G7 C7 F7 Bb F7',
 a="""F4:2 F#4:2 G4:2 Bb4:4^ G4:2 Bb4:4|B4:2 D5:2 F5:2 D5:4^ B4:2 G4:4|E4:2 G4:2 Bb4:2 C5:4^ Bb4:2 G4:4|A4:3^ C5:3 Eb5:2 F5:4^. r:4
 |F4:2 F#4:2 G4:2 Bb4:4^ G4:2 Bb4:4|D5:2 F5:2 G5:2 F5:4^ D5:2 B4:4|C5:2^ Bb4:2 G4:2 E4:2 F4:2 A4:2 C5:2 Eb5:2|D5:2.^ r:2 F5:2. r:2 Bb4:4^. r:4""",
 b="""G5:6^v ~F5:2 Eb5:4 Bb4:4|G5:2^ ~F5:2 Eb5:2 C5:2 Bb4:6v r:2|F5:6^v ~Eb5:2 D5:4 Bb4:4|B4:3^ D5:3 F5:2 G5:6v r:2
 |E5:3^ ~D5:3 C5:2 G4:4 Bb4:4|Eb5:3^ ~D5:3 C5:2 A4:4 F4:4|Bb4:2^ D5:2 F5:2 D5:2 Bb5:4^ F5:4|Eb5:3^ C5:3 A4:2 F4:4. r:4""",form='iabab',lead=['cl','gn','cl','vi'],bass=(OOM,'tu'),comp=('..x...x...x...x.','pi'),stab='......x.......x.',dr='rag'),
'lobby':dict(bpm=126,sw=.5,sc=(57,MIN),ca='Am Dm G7 C F Bm7 E7 Am',cb='Dm G7 C Am Dm E7 Am E7',
 a="""E5:3^ C5:3 A4:4 B4:2 ~C5:4|F5:3^ D5:3 A4:4 C5:2 ~B4:4|D5:3^ B4:3 G4:4 A4:2 ~B4:4|E5:6v ~D5:2 C5:6 r:2
 |C5:3^ A4:3 F4:4 E4:2 ~A4:4|D5:3^ B4:3 A4:4 F4:2 ~A4:4|G#4:3^ B4:3 D5:4 F5:2 ~E5:4|C5:3^ B4:3 A4:8v r:2""",
 b="""A5:6^v ~F5:2 D5:4 F5:4|G5:6^v ~F5:2 D5:4 B4:4|E5:3^ G5:3 E5:2 C5:3 E5:3 G5:2|A5:4^ ~G5:2 E5:2 C5:6v r:2
 |F5:3^ E5:3 D5:2 A4:3 D5:3 F5:2|E5:3^ D5:3 B4:2 G#4:3 B4:3 E5:2|A4:3^ C5:3 E5:2 A5:6v r:2|G#5:3^ E5:3 D5:2 B4:6v r:2""",form='iabab',lead=['fl','sx','gn','fl'],bass=(BOSSA,'be'),comp=('x..x..x...x..x..','gn'),stab='......x..x......',dr='bossa'),
'stage':dict(bpm=118,sw=.5,sc=(64,HAR),ca='Em Em B7 B7 Am Em F#7 B7',cb='Am D7 G C Am Em B7 Em',
 a="""B4:3^ ~C5:1 B4:2. A#4:2. B4:4^v r:4|G5:3^ ~F#5:1 E5:2. B4:2. G4:4^v r:4|A4:3^ ~B4:1 A4:2. G#4:2. A4:4^v C5:4|B4:2.^ D#5:2. F#5:2. A5:2. F#5:4^. r:4
 |C5:3^ ~D5:1 C5:2. B4:2. C5:4^ E5:4|B4:3^ ~C5:1 B4:2. A4:2. G4:4^ E4:4|A#4:2.^ C#5:2. E5:2. G5:2. F#5:4^ E5:4|D#5:4^. B4:4. B4:4^. r:4""",
 b="""E5:6^v ~D5:2 C5:4 A4:4|F#5:6^v ~E5:2 D5:4 C5:4|B4:6^v ~D5:2 G5:4 D5:4|E5:3^ G5:3 E5:2 C5:6v r:2
 |C5:4^ ~B4:2 A4:2 E5:6v ~C5:2|B4:4^ ~A4:2 G4:2 E5:6v ~B4:2|A4:3^ C5:3 F#5:2 D#5:3^ F#5:3 A5:2|G5:2.^ F#5:2. E5:4^. E4:4^. r:4""",form='iabab',lead=['vi','cl','vi','sx'],bass=(TANGO,'ub'),comp=('x.....x.x...x...','pi'),stab='x.....x.x.......',dr='tango'),
'vault':dict(bpm=144,sw=.5,sc=(64,MIN),ca='Em Em Am B7 Em Em C7 B7',cb='G D Am C G D C7 B7',
 a="""E4:2.^ E4:2. G4:2 E4:2 A4:2^ E4:2 A#4:2 ~B4:2|r:2 B4:2 A4:2 G4:2 E4:4^ D4:4|A4:2.^ A4:2. C5:2 A4:2 D5:2^ A4:2 D#5:2 ~E5:2|D#5:3^ C5:3 B4:2 A4:4 F#4:4
 |E4:2.^ E4:2. G4:2 E4:2 A4:2^ E4:2 A#4:2 ~B4:2|r:2 E5:2 D5:2 B4:2 G4:4^ E4:4|E5:3^ D5:3 C5:2 Bb4:3 A4:3 G4:2|F#4:2.^ A4:2. B4:2. D#5:2. B4:4^. r:4""",
 b="""B4:4^ D5:4 G5:6v ~F#5:2|F#5:4^ D5:4 A4:6v r:2|C5:4^ E5:4 A5:6v ~G5:2|G5:3^ E5:3 C5:2 G4:6v r:2
 |B4:4^ D5:4 G5:6v ~A5:2|F#5:4^ A5:4 D5:6v r:2|E5:3^ G5:3 Bb5:2 A5:3 G5:3 E5:2|D#5:3^ F#5:3 A5:2 B5:4^. r:4""",form='iabab',lead=['ge','sx','ge','sx'],bass=(SURF,'be'),comp=('....x.......x...','og'),stab='x..x..x.........',dr='rock'),
'runway':dict(bpm=138,sw=.5,sc=(62,HAR),ca=TAc,cb=TBc,a=TA,b=TB,form='iabab',lead=['ge','sx','xy','sx'],bass=(FUNK,'be'),comp=('..x..x....x..x..','ge'),stab='x..x..x...x.x...',dr='funk'),
'tale':dict(bpm=92,sw=.62,sc=(65,MAJ),ca='F D7 Gm C7 F D7 C7 F',cb='Bb Bbm F D7 Gm C7 F C7',
 a="""C5:2 r:2 A4:2. r:2 F4:3^ ~G4:1 A4:4|F#4:2 r:2 A4:2. r:2 C5:6v r:2|Bb4:3^ A4:3 G4:2 D4:4 G4:4|Bb4:3^ G4:3 E4:2 C4:6v r:2
 |C5:2 r:2 A4:2. r:2 F4:3^ ~G4:1 A4:4|D5:3^ C5:3 A4:2 F#4:6v r:2|G4:2^ Bb4:2 D5:2 F5:2 E5:3^ C5:3 G4:2|F4:6v r:2 C4:2. r:2 F4:4.""",
 b="""D5:6^v ~C5:2 Bb4:4 F4:4|Db5:6^v ~C5:2 Bb4:4 G4:4|C5:3^ A4:3 F4:2 A4:6v r:2|F#4:3^ A4:3 C5:2 D5:6v r:2
 |Bb4:3^ A4:3 G4:2 D5:4 Bb4:4|E5:3^ D5:3 C5:2 G4:4 Bb4:4|A4:6v ~G4:2 F4:6 r:2|E4:3^ G4:3 Bb4:2 C5:6v r:2""",form='iab',lead=['cl','pi'],bass=(WALK4,'ub'),comp=('....x.......x...','pi'),stab='................',dr='brush'),
'back':dict(bpm=108,sw=.58,sc=(62,MAJ),ca='D G D A7 D G E7 A7',cb='G D Em A7 G D A7 D',
 a="""D4:2. r:2 F#4:2. r:2 A4:2^ ~B4:4 r:2|D5:2^ B4:2. r:2 A4:2 ~G4:2 F#4:2 D4:2. r:2|D4:2. r:2 F#4:2. r:2 A4:2^ ~B4:4 r:2|E5:3^ D5:3 B4:2 C#5:6v r:2
 |D4:2. r:2 F#4:2. r:2 A4:2^ ~B4:4 r:2|D5:2^ B4:2. r:2 A4:2 ~G4:2 F#4:2 D4:2. r:2|B4:3^ A4:3 G#4:2 E4:3^ F#4:3 G#4:2|A4:2.^ r:2 C#5:2. r:2 E5:4^. r:4""",
 b="""B4:4^ D5:4 G5:6v ~F#5:2|F#5:3^ ~E5:3 D5:2 A4:6v r:2|G4:4^ B4:4 E5:6v ~D5:2|C#5:3^ D5:3 E5:2 A4:6v r:2|B4:4^ D5:4 G5:6v ~A5:2|F#5:3^ ~G5:3 A5:2 D5:6v r:2|C#5:3^ E5:3 G5:2 F#5:3^ E5:3 C#5:2|D5:10v r:6""",form='iab',lead=['cl','sx'],bass=(WALK4,'ub'),comp=('....x.....x.....','gn'),stab='......x.....x...',dr='swing')}
# drums: sneaking, and going
DR={
'swing':({'snap':'....x.......x...','ride':'x...x.x.x...x.x.'},{'kick':'x.....o...x.....','snare':'....X.......X..o','ride':'X...X.x.X...X.x.','hat':'....x.......x...'}),
'march':({'snap':'....x.......x...','block':'x...x.x.x...x.x.'},{'kick':'X.......X.......','snare':'..x.X.xx..x.X.xx','hat':'x.x.x.x.x.x.x.x.','tamb':'....x.......x...'}),
'funk':({'snap':'....x.......x...','hat':'x.o.x.o.x.o.x.o.'},{'kick':'X..x..x...x.....','snare':'....X..o.o..X..o','hat':'x.xxx.xxx.xxx.xx','tamb':'..x...x...x...x.'}),
'rag':({'snap':'..x...x...x...x.','block':'x...o...x...o...'},{'kick':'X...x...X...x...','snare':'..X...X...X...Xx','hat':'x.x.x.x.x.x.x.x.'}),
'bossa':({'rim':'x..x..x...x..x..','shake':'x.xxx.xxx.xxx.xx'},{'kick':'X..xX..xX..xX..x','snare':'....x..x....x...','conga':'..x..xx...x..xx.','hat':'x.x.x.x.x.x.x.x.'}),
'tango':({'snap':'x.....x.x...x...','rim':'....x.......x.x.'},{'kick':'X.....X.X...X...','snare':'o.o.x.o.o.o.X.xx','tamb':'....x.......x...'}),
'rock':({'snap':'....x.......x...','hat':'x.o.x.o.x.o.x.o.'},{'kick':'X.....X.X.X.....','snare':'....X.xo..o.X..x','hat':'x.x.x.x.x.x.x.x.','tom':'..............xx'}),
'brush':({'brush':'x..xx..xx..xx..x','snap':'............x...'},{'brush':'x..xx..xx..xx..x'})}
CH={'':(0,4,7,12),'m':(0,3,7,12),'7':(0,4,7,10),'m7':(0,3,7,10)}
def chord(c): m=re.match(r'([A-G][#b]?)(m7|m|7)?',c); return PC[m[1][0]]+{'':0,'#':1,'b':-1}[m[1][1:]],CH[m[2] or '']
class Plucked:
    """Notes that ring out by themselves: piano, guitars, xylophone, bass."""
    def __init__(s,files,cut=4.):
        s.n=[]
        for f,m in files:
            a=load(f).astype(np.float64); i=int(np.argmax(np.abs(a)>.04*np.abs(a).max())); a=a[max(0,i-48):][:int(cut*SR)]; a=filt(a,28); a[:48]*=np.linspace(0,1,48); k=np.sqrt((a[:int(.3*SR)]**2).mean()); s.n.append((m,a/k*.1))
        s.n.sort(key=lambda x:x[0])
    def play(s,notes,total,seed=0,pan=0,ring=.12,human=.006,bright=1.):
        r=np.random.default_rng(seed); L=np.zeros((int(total*SR)+SR,2))
        for n in notes:
            m,a=min(s.n,key=lambda x:abs(x[0]-n.m)); rt=2**((n.m-m)/12); l=min(n.d*(.55 if n.stac else .97)+ring,3.4); x=np.arange(0,min(len(a)-2,l*SR*rt),rt); y=np.interp(x,np.arange(len(a)),a); k=min(len(y),int(min(.12,ring+.02)*SR)); y[-k:]*=np.linspace(1,0,k)**2
            v=n.v*(1+r.normal(0,.05)); y=filt(y,None,(1800+6500*max(0,v-.3))*bright,1); q=int(max(0,n.t+r.normal(0,human))*SR); y=y[:max(0,len(L)-q)]*v; L[q:q+len(y),0]+=y*np.cos((pan+1)*np.pi/4)*1.2; L[q:q+len(y),1]+=y*np.sin((pan+1)*np.pi/4)*1.2
        return L
_P={}
def P(n):
    if n in _P: return _P[n]
    if n in('pi','gn','ge','xy','be'): q=Plucked(tj({'pi':'piano','gn':'guitar-nylon','ge':'guitar-electric','xy':'xylophone','be':'bass-electric'}[n]))
    elif n=='ub': f=band.EAR+'note-upright_bass.mp3'; a=load(f); q=Plucked([(f,int(round(low_pitch(a))))])
    elif n=='og': q=Plucked(tj('organ'))
    else: q=Inst(tj({'sx':'saxophone','cl':'clarinet','fl':'flute','vi':'violin','tr':'trumpet','tb':'trombone','tu':'tuba'}[n]))
    _P[n]=q; return q
def low_pitch(a):
    x=a[int(.1*SR):int(.1*SR)+32768]; X=np.abs(np.fft.rfft(x*np.hanning(len(x)),1<<19)); hz=SR/(1<<19); best=(0,40)
    for m in np.arange(24,64,.05): h=440*2**((m-69)/12); best=max(best,(sum(np.log1p(60*X[int(h*k/hz+.5)]/X.max()) for k in range(1,9))-.02*abs(m-40),m))
    return best[1]
def drums():
    W=band.VS+'1/package/VCSL/Idiophones/Struck Idiophones/Woodblock/'
    return {'snap':([hit('snap-finger',.25,1,300),hit('snap-finger',.25,1.05,300)],.20,.15),'ride':([hit('ride-ping',.6,1,900,11000,.4)],.045,.3),'kick':([hit('kick-punch',.3,.95,35,5000)],.46,0),'snare':([hit('snare-tight',.25,1,140),hit('snare-tight',.25,1.03,140)],.26,-.05),
        'hat':([hit('hat-closed',.08,1,3500,12000)],.075,.3),'tamb':([hit('tambourine-hit',.25,1,1500)],.09,-.3),'block':([hit(f,.2,1,300) for f in sorted(glob.glob(W+'*_f_*.wav'))],.07,-.35),'rim':([hit('rim-click',.12,1,300)],.12,-.25),'shake':([hit('shaker-tick',.08,1,3000)],.05,.35),
        'conga':([hit('conga-open',.4,1,80),hit('conga-muted',.25,1,80)],.17,-.3),'tom':([hit('tom-mid',.5,1,60),hit('tom-floor',.6,1,50)],.3,.1),'brush':([hit('snare-brush',.3,1,250)],.12,-.1),'crash':([hit('crash-bright',1.8,1,400,12000,1.2)],.13,.2),'fill':([hit('snare-tight',.25,1,140)],.3,0)}
def db(x): return np.sqrt((x**2).mean()+1e-12)
def both(f,x): return np.stack([f(x[:,0]),f(x[:,1])],1)
def near(pc,lo): return lo+(pc-lo)%12
def song(name):
    s=SONGS[name]; BPM=s['bpm']; six=60/BPM/4; bar=16*six; form=s['form']; parts=[]; b=0; sw=s['sw']
    for c in form: parts.append((c,b)); b+=4 if c=='i' else 8
    end=b; T=(end+1)*bar+1.2; ch=[]
    for c,_ in parts: q=(s['cb'] if c=='b' else s['ca']).split(); ch+=q[:4] if c=='i' else q
    def warp(t):
        """Swung quavers: the second of two comes late."""
        p=t/(4*six); k=np.floor(p+1e-6); f=p-k; return (k+(f*2*sw if f<.5 else sw+(f-.5)*2*(1-sw)))*4*six
    def w(ns):
        for n in ns: e=warp(n.t+n.d); n.t=warp(n.t); n.d=max(.04,e-n.t)
        return ns
    root,steps=s['sc']; sh=scale(root,steps); up=lambda k:sh(k,1); low=np.zeros((int(T*SR)+SR,2)); tl=low*0; tt=low*0; li=0
    level=lambda y,b0,v:y*v/(np.sqrt((y[int(b0*bar*SR):int((b0+8)*bar*SR)]**2).mean())+1e-9)
    for c,b0 in parts:
        if c=='i': continue
        who=s['lead'][li]; li+=1; notes,e=line(s['b'] if c=='b' else s['a'],BPM,b0*bar); assert abs(e-(b0+8)*bar)<1e-6,(name,c,(e/bar-b0)*16); w(notes); ms=np.mean([n.m for n in notes]); lift=0
        if who=='xy' and ms<76: lift=12
        if who=='sx' and ms>72: lift=-12 if ms>76 else 0
        if who=='ge' and ms>74: lift=-12
        k=[Note(n.t,n.d,n.m+lift,n.v,n.slur,n.orn,n.stac) for n in notes]
        if who in('pi','gn','ge','xy'):
            y=P(who).play(k,T,li,0,.5 if who!='xy' else .3)
            if who=='pi': y+=P(who).play([Note(n.t,n.d,n.m-12,n.v*.6,False,'',n.stac) for n in k],T,li+50,0,.3)*.6
            if who=='ge': y=both(lambda x:drive(x*2.4,1.),y); y+=.3*np.roll(y,int(six*3*SR),0)
        else: y=section([P(who)],k,T,[(-.05,1.)],li,up=up,vib=(5.3,.13 if who!='cl' else .05),glide=.06)
        tl+=level(y,b0,.082 if who!='xy' else .07)
        # going: brass takes the tune along, in two voices
        a=[Note(n.t,n.d,n.m-(12 if ms>74 else 0),n.v*1.05,n.slur,n.orn,n.stac) for n in notes]; h=[Note(n.t,n.d,sh(n.m-(12 if ms>74 else 0),-2)-(0),n.v,n.slur,'',n.stac) for n in notes]; z=section([P('tr')],a,T,[(-.3,.8),(.05,.6)],li+20,up=up,vib=(5.6,.08),bright=1.3)+.75*section([P('tb'),P('sx')],[Note(n.t,n.d,n.m-12 if n.m>64 else n.m,n.v,n.slur,'',n.stac) for n in h],T,[(.35,.8),(.15,.6)],li+30,bright=1.3,vib=(5,.05))
        tt+=level(z,b0,.062 if c=='b' or li>2 else .042)
    bs=[]; co=[]; st=[]; pat,bw=s['bass']; cp,cw=s['comp']
    for i,c in enumerate(ch):
        pc,q=chord(c); r=near(pc,31 if bw=='ub' else 28); deg={'0':0,'2':q[1],'4':q[2],'5':9 if q[1]==4 else 8 if q[3]==12 else 10,'7':12}; nx=near(chord(ch[(i+1)%len(ch)])[0],31 if bw=='ub' else 28); pp=[p for p in range(16) if pat[p]!='.']
        for k,p in enumerate(pp):
            m=r+deg[pat[p]]; m-=12 if m>r+9 and r>36 else 0
            if k==len(pp)-1 and i%2==1 and pat in(WALK4,WALK): m=nx+(1 if nx<m else -1)  # a chromatic step into the next chord
            d=(pp[k+1] if k+1<len(pp) else 16)-p; bs.append(Note(i*bar+p*six,min(d,4)*six,m,1. if p%8==0 else .82,False,'',bw=='tu' or pat in(OOM,)))
        v=sorted(near(pc+z,57 if cw!='og' else 60) for z in q[:4])
        for p in range(16):
            if cp[p]!='.':
                for z in v: co.append(Note(i*bar+p*six,six*1.6,z,.62 if p%4 else .72,False,'',True))
            if s['stab'][p]!='.':
                for g,z in enumerate(sorted(near(pc+x,60) for x in q[1:4])): st.append((g,Note(i*bar+p*six,six*(1.4 if p<12 else 2.4),z,1.,False,'',True)))
    pc,q=chord(s['ca'].split()[0]); bs.append(Note(end*bar,six*3,near(pc,31),1.1)); 
    for z in q: co.append(Note(end*bar,six*4,near(pc+z,57),.9))
    for g,z in enumerate(q[1:4]): st.append((g,Note(end*bar,six*3,near(pc+z,60),1.2,False,'',True)))
    w(bs); w(co); w([n for _,n in st])
    bass=section([P('tu')],bs,T,[(0,1.)],80,vib=(5,.0)) if bw=='tu' else P(bw).play(bs,T,80,0,.06,.004,.55); comp=P(cw).play(co,T,81,.28,.1)
    stab=sum(section([P(('tr','sx','tb')[g])],[Note(n.t,n.d,n.m-(12 if g==2 else 0),n.v) for h,n in st if h==g],T,[(-.4+.4*g,1.)],90+g,vib=(5,0),bright=1.6) for g in range(3))
    D=drums(); lo,hi=DR[s['dr']]
    def kitw(pattern,b0,bars,seed):
        r=np.random.default_rng(seed); L=low*0
        for n,pt in pattern.items():
            rec,g,pan=D[n]
            for i in range(bars*16):
                c=pt[i%16]
                if c=='.': continue
                v={'X':1.,'x':.72,'o':.38}[c]*(1+r.normal(0,.06)); a=rec[r.integers(len(rec))]*v*g; k=int(max(0,warp((b0*16+i)*six)+r.normal(0,.003))*SR); a=a[:max(0,len(L)-k)]; L[k:k+len(a),0]+=a*np.cos((pan+1)*np.pi/4)*1.2; L[k:k+len(a),1]+=a*np.sin((pan+1)*np.pi/4)*1.2
        return L
    kl=kitw(lo,0,end,1); kt=kitw(hi,0,end,2)
    for i,(c,b0) in enumerate(parts):
        kt+=kitw({'crash':'X...............'},b0,1,30+i)
        if b0: kt+=kitw({'fill':'........x.xxX.XX'},b0-1,1,50+i)
    kt+=kitw({'crash':'X...............','kick':'X...............'},end,1,60)
    n=lambda x,v:x/db(x)*v if db(x)>1e-5 else x
    comp=both(lambda x:filt(x,170,5200,1),comp); bass=both(lambda x:filt(x,32,2400 if bw!='tu' else 1800,1),bass)
    full=s['dr']!='brush'; L=tl+n(bass,.046)+n(comp,.017)+n(kl,.017); U=(tt+n(stab,.030) if full else tt*.45)+n(kt,.056 if full else .008)
    ir=room(.55,.008,4,6500); L=L+wet(tl*.22+n(comp,.006)+n(kl,.007),ir); U=U+wet(tt*.25+(n(stab,.012) if full else 0)+n(kt,.009),ir)
    return finish(L,U,T-.9)+(BPM*4,16)
def finish(L,U,T,loud=-15.):
    """The same levelling for both layers, worked out on their sum; the sneaking layer alone is not much quieter."""
    L,U=(both(lambda x:filt(x,30),x)[:int(T*SR)] for x in(L,U)); m=L+U; k=.17/db(m); g=glue(m*k,-17,2.); q=np.where(np.abs(m).max(1)>1e-5,(np.abs(g).max(1))/(np.abs(m*k).max(1)+1e-9),1.); q=uniform_filter1d(q,96)[:,None]*k
    f=np.ones(len(m)); f[-int(1.*SR):]=np.linspace(1,0,int(1.*SR)); L,U=L*q*f[:,None],U*q*f[:,None]; x=wav('/tmp/_%d.wav'%os.getpid(),(L+U)*.7)
    o=subprocess.run(['ffmpeg','-hide_banner','-i',x,'-af','ebur128','-f','null','-'],capture_output=True,text=True).stderr; i=float(o.rsplit('I:',1)[1].split()[0])+3.1; os.remove(x); k=10**((loud-i)/20); L,U=L*k,U*k; pk=np.abs(L+U).max(1); lim=np.minimum(1,.97/np.maximum(pk,1e-6)); from scipy.ndimage import minimum_filter1d; lim=uniform_filter1d(minimum_filter1d(lim,480),480)[:,None]; return L*lim,U*lim
def wav(f,x):
    w=wave.open(f,'wb'); w.setnchannels(2); w.setsampwidth(2); w.setframerate(SR); w.writeframes((np.clip(x,-1,1)*32767).astype('<i2').tobytes()); w.close(); return f
def packets(x,f,rate):
    """The Opus packets of a layer, out of the Ogg file that ffmpeg makes."""
    w=wav(f+'.wav',x); subprocess.run(['ffmpeg','-v','error','-y','-i',w,'-c:a','libopus','-b:a',rate,'-frame_duration','20',f+'.opus'],check=True); b=open(f+'.opus','rb').read(); o=[]; part=b''; i=0
    while i<len(b):
        n=b[i+26]; seg=b[i+27:i+27+n]; i+=27+n
        for z in seg:
            part+=b[i:i+z]; i+=z
            if z<255: o.append(part); part=b''
    assert o[0][:8]==b'OpusHead'; return struct.unpack('<H',o[0][10:12])[0],o[2:]
def record(a):
    name,work=a; set_up(sys.argv[1],sys.argv[2],sys.argv[3],work+'/keep'); L,U,six,S=song(name); wav('%s/%s.wav'%(work,name),L+U); wav('%s/%s-low.wav'%(work,name),L)
    skip,p=packets(L,work+'/'+name+'_l','56k'); _,q=packets(U,work+'/'+name+'_t','56k'); assert skip==312
    with open('%s/%s.song'%(work,name),'wb') as f:
        bl,bt=(b''.join(struct.pack('<H',len(x))+x for x in y) for y in(p,q)); f.write(struct.pack('<12s7i',name.encode(),six,S,len(L),len(bl),len(p),len(bt),len(q))+bl+bt)
    return '%s %.0f s %.2f MB, low %.3f top %.3f'%(name,len(L)/SR,(len(bl)+len(bt))/1e6,db(L),db(U))
if __name__=='__main__':
    work=sys.argv[4]; os.makedirs(work+'/keep',exist_ok=True); want=sys.argv[5:] or list(SONGS)
    with ProcessPoolExecutor(4) as e:
        for r in e.map(record,[(n,work) for n in want]): print(r,flush=True)
    if all(os.path.exists('%s/%s.song'%(work,n)) for n in SONGS):
        b=[open('%s/%s.song'%(work,n),'rb').read() for n in SONGS]; open(os.path.join(os.path.dirname(os.path.abspath(__file__)),'../assets/songs.bin'),'wb').write(struct.pack('<i',len(b))+b''.join(b)); print(sum(map(len,b)),'bytes')
