"""Records the songs of the game into assets/songs.bin: songs.py <folder of the unpacked npm packages tonejs-instrument-*-mp3> <folder of earshot's mp3 files>
<folder with @minicut/music-samples-1 and -2 unpacked in 1/ and 2/> <folder for work files> [names of songs to record again]. Needs numpy, scipy, ffmpeg with libopus.
Every song has two layers that fit together: "low" (the tune with a few players) and "top" (running strings, drums, horns), which comes in with danger.
songs.bin: count; for each song its name (12 bytes), sixteenths a minute, sixteenths a bar, samples, bytes and packets of each layer; then the layers, each packet with its
length (2 bytes) before it: Opus, 48 kHz, stereo, 20 ms a packet, the first 312 samples not to be played. All numbers little-endian."""
import os,struct,subprocess,sys,wave,glob,re
from concurrent.futures import ProcessPoolExecutor
sys.path.insert(0,os.path.dirname(os.path.abspath(__file__)))
import band
HEY=os.environ.get('HEY','') # a folder with hey0.wav, hey1.wav...: the crew, made by art/voices.py
from band import *
MIN=[0,2,3,5,7,8,10]; MAJ=[0,2,4,5,7,9,11]; PHR=[0,1,3,5,7,8,10]; LYD=[0,2,4,6,7,9,11]; HAR=[0,2,3,5,7,8,11]; DOR=[0,2,3,5,7,9,10]
# The theme of the game: a fifth thrown up like the hook, and the way back down along the rope.
TA="""D4:3^ A4:7v G4:2 ~F4:2 E4:2|F4:6v ~D4:2 Bb3:6 r:2|C4:3^ A4:7v G4:2 ~F4:2 G4:2|E4:6v ~F4:2 G4:6v r:2
|D4:3^ A4:5v Bb4:2 ~A4:2 G4:2 F4:2|D5:6^v ~C5:2 Bb4:6 r:2|Bb4:3^ A4:3 G4:2 F4:3^ G4:3 E4:2|A4:12v r:4"""
TB="""A4:4^ C5:4 F5:6v ~E5:2|E5:3^ ~D5:3 C5:2 G4:6v r:2|F4:4^ A4:4 D5:6v ~C5:2|C5:3^ ~Bb4:3 A4:2 D4:6v r:2
|A4:4^ C5:4 F5:6v ~G5:2|E5:3^ F5:3 G5:2 C5:6v r:2|Bb4:3^ D5:3 G5:2 F5:3^ E5:3 D5:2|C#5:6v ~E5:4 A4:4 r:2"""
TAc='Dm Bb F C Dm Bb Gm A'; TBc='F C Dm Bb F C Gm A'
# name: beats a minute, key, chords and tune of verse and chorus, the players of each part of the form, patterns.
SONGS={
'ashore':dict(bpm=104,sc=(62,MIN),ca=TAc,cb=TBc,a=TA,b=TB,form='iaabab',lead=['vi','hm','vs','fl','vs'],arp='0.2.4.2.0.2.4.2.',pl='pi',ost='0.0.2.0.0.0.4.2.',dr='party',gr='roll'),
# A shanty with a crew that shouts in the gaps.
'lowtide':dict(bpm=126,sc=(62,DOR),ca='Dm C Dm Am Dm G C Dm',cb='Dm C F C Dm F Am Dm',
 a="""D4:2^. D4:2 F4:2 G4:2 A4:4^ A4:2 G4:2|E4:2^. E4:2 G4:2 E4:2 C4:4 r:4|D4:2^. D4:2 F4:2 G4:2 A4:3^ C5:3 A4:2|G4:3^ F4:3 E4:2 E4:4 r:4
 |D4:2^. D4:2 F4:2 G4:2 A4:3^ A4:3 C5:2|D5:4^ B4:2 A4:2 G4:4 r:4|G4:3^ A4:3 G4:2 E4:3^ G4:3 E4:2|D4:8v r:8""",
 b="""D5:3^ D5:3 C5:2 A4:4 r:4|C5:3^ C5:3 A4:2 G4:4 r:4|A4:2^. A4:2 C5:2 A4:2 G4:2 F4:2 G4:2 A4:2|G4:3^ A4:3 G4:2 E4:4 r:4
 |D5:3^ D5:3 C5:2 A4:4 r:4|C5:3^ D5:3 E5:2 F5:6^v ~E5:2|E5:3^ D5:3 C5:2 A4:3^ G4:3 E4:2|D5:8v r:8""",form='iabaabb',lead=['hm','vi','fl','hm','vs','vi'],arp='0...2...0...3...',pl='gu',ost='0.4.2.4.0.4.2.4.',dr='party',gr='jump',hey=(1,3,5,7)),
'ropes':dict(bpm=130,sc=(57,MIN),ca='Am G F G Am G F E',cb='C G Am F C G F E',
 a="""A4:3^ B4:3 C5:2 B4:3 A4:3 E4:2|G4:3^ A4:3 B4:2 A4:3 G4:3 D4:2|F4:3^ G4:3 A4:2 C5:4 ~B4:2 A4:2|B4:10v r:6
 |A4:3^ B4:3 C5:2 E5:3 D5:3 C5:2|B4:3^ C5:3 D5:2 G4:6v r:2|A4:3^ G4:3 F4:2 E4:3 F4:3 A4:2|G#4:10v r:6""",
 b="""E5:3^ E5:3 G5:2 E5:4 ~D5:2 C5:2|D5:3^ D5:3 E5:2 D5:4 ~B4:2 G4:2|C5:3^ C5:3 E5:2 C5:4 ~B4:2 A4:2|A4:4^ C5:4 F5:6v r:2
 |E5:3^ E5:3 G5:2 E5:4 ~D5:2 C5:2|D5:3^ E5:3 F5:2 G5:4 D5:4|C5:3^ B4:3 A4:2 F4:3 A4:3 C5:2|B4:10v r:6""",form='iabacb',lead=['vi','hm','fl','vi','vs'],arp='0.2.4.0.2.4.0.2.',pl='gu',ost='0.0.4.0.2.0.4.0.',dr='party',gr='jump',hey=(3,7)),
'boiler':dict(bpm=120,sc=(64,PHR),ca='Em F Em F Em Dm F Em',cb='Am Em F Em Am Em F B',
 a="""E3:2^. E3:2. r:2 G3:2^ ~F3:2 E3:2 r:4|F3:2^. F3:2. r:2 A3:2^ ~G3:2 F3:2 r:4|E3:2^. E3:2. G3:2 B3:4^v ~A3:2 G3:2 E3:2|F3:6^v ~E3:2 F3:6 r:2
 |E3:2^. E3:2. r:2 G3:2^ B3:2 E4:4v r:2|D4:2^ ~C4:2 A3:2 F3:4 A3:4 r:2|C4:3^ B3:3 A3:2 G3:3 F3:3 G3:2|E3:8v r:8""",
 b="""C5:4^ ~B4:2 A4:2 E4:6v r:2|G4:4^ ~A4:2 B4:2 E4:6v r:2|A4:3^ G4:3 F4:2 C5:4 ~A4:4|B4:10v r:6
 |C5:4^ D5:2 C5:2 A4:6v r:2|B4:4^ ~G4:2 E4:2 G4:6v r:2|A4:2^ F4:2 A4:2 C5:2 F5:4^ ~E5:2 C5:2|D#5:6v ~B4:2 F#4:4 r:4""",form='iabaab',lead=['bn','vi','bn','ce','vs'],arp='0...4...0..3..2.',pl='pi',ost='0.0.0.2.0.0.4.3.',dr='clank',gr='stomp'),
'bones':dict(bpm=118,sc=(67,LYD),ca='G A G Em G A Em D',cb='Em D C G Em D A D',
 a="""D5:6^v ~C#5:2 B4:4 G4:4|A4:4^ C#5:4 E5:6v r:2|D5:3^ B4:3 G4:2 F#4:4 ~G4:4|B4:10v r:6
 |D5:6^v ~E5:2 F#5:4 D5:4|E5:4^ ~C#5:4 A4:6v r:2|B4:3^ C#5:3 D5:2 B4:4 ~G4:4|F#4:10v r:6""",
 b="""E4:2^ G4:2 B4:4 E5:6v ~D5:2|D5:4^ ~A4:4 F#4:6v r:2|E4:2^ G4:2 C5:4 E5:4 ~D5:2 C5:2|B4:10v r:6
 |E4:2^ G4:2 B4:4 G5:6v ~F#5:2|F#5:4^ ~D5:4 A4:6v r:2|C#5:3^ B4:3 A4:2 E5:4 ~C#5:4|D5:12v r:4""",form='iababb',lead=['ha','fl','vs','ce','vs'],arp='0.4.2.4.0.4.2.4.',pl='ha',ost='0..0..2.0..0..4.',dr='party',gr='roll'),
'deep':dict(bpm=100,sc=(60,HAR),ca='Cm Ab Fm G Cm Ab Fm G',cb='Ab Eb Fm Cm Ab Eb G Cm',
 a="""G3:6^v ~Ab3:2 G3:4 Eb3:4|C4:8^v ~Bb3:2 Ab3:2 r:4|Ab3:4^ ~C4:4 F4:6v ~Eb4:2|D4:10v r:6
 |G3:6^v ~Ab3:2 C4:4 Eb4:4|Eb4:6^v ~D4:2 C4:4 r:4|F4:4^ ~Eb4:2 C4:2 Ab3:4 F3:4|G3:10v r:6""",
 b="""Eb4:4^ C4:4 Ab4:6v ~G4:2|G4:4^ ~F4:4 Eb4:6v r:2|F4:4^ C4:4 Ab4:4 ~F4:4|G4:10v r:6
 |Eb4:4^ C4:4 Ab4:6v ~Bb4:2|G4:4^ Bb4:4 Eb5:6v r:2|D5:4^ ~B4:4 G4:4 F4:4|Eb4:6v ~D4:2 C4:6 r:2""",form='iabab',lead=['ce','hn','ce','vs'],arp='0.......4.......',pl='pi',ost='0...0...0...2.0.',dr='sneak',gr='sneak'),
'climb':dict(bpm=136,sc=(59,MIN),ca='Bm G D A Bm G Em F#',cb='D A Bm G D A Em F#',
 a="""B4:2^. B4:2. D5:2 B4:2 F#5:4v ~E5:2 D5:2|B4:2^. B4:2. D5:2 G4:2 D5:6v r:2|A4:2^. A4:2. D5:2 A4:2 F#5:4v ~E5:2 D5:2|E5:10v r:6
 |B4:2^. B4:2. D5:2 B4:2 F#5:4v ~G5:2 F#5:2|D5:2^. D5:2. G5:2 D5:2 B4:6v r:2|G4:3^ B4:3 E5:2 D5:3 C#5:3 B4:2|C#5:10v r:6""",
 b="""F#5:6^v ~E5:2 D5:4 A4:4|E5:6^v ~D5:2 C#5:4 A4:4|D5:3^ C#5:3 B4:2 F#4:3 B4:3 D5:2|B4:10v r:2 A4:2 B4:2
 |F#5:6^v ~G5:2 A5:4 F#5:4|E5:6^v ~F#5:2 A5:4 E5:4|G5:3^ F#5:3 E5:2 B4:3 E5:3 G5:2|F#5:12v r:4""",form='iabaab',lead=['pi','vs','vi','gu','vs'],arp='0.4.2.4.0.4.2.4.',pl='pi',ost='0.0.2.0.4.0.2.0.',dr='party',gr='jump',hey=(3,7)),
'gate':dict(bpm=124,sc=(65,MIN),ca='Fm Db Ab Eb Fm Db Bbm C',cb='Ab Eb Fm Db Ab Eb Bbm C',
 a="""F4:3^ C5:7v Bb4:2 ~Ab4:2 G4:2|Ab4:3^ G4:3 F4:2 Db4:6v r:2|Eb4:3^ C5:7v Bb4:2 ~Ab4:2 Bb4:2|G4:10v r:6
 |F4:3^ C5:5v Db5:2 ~C5:2 Bb4:2 Ab4:2|F5:6^v ~Eb5:2 Db5:6 r:2|Db5:3^ C5:3 Bb4:2 Ab4:3^ Bb4:3 G4:2|C5:12v r:4""",
 b="""C5:2^. C5:2. Eb5:4 Ab5:6v ~G5:2|G5:3^ ~F5:3 Eb5:2 Bb4:6v r:2|Ab4:2^. Ab4:2. C5:4 F5:6v ~Eb5:2|Eb5:3^ ~Db5:3 C5:2 Ab4:6v r:2
 |C5:2^. C5:2. Eb5:4 Ab5:6v ~Bb5:2|G5:3^ Ab5:3 Bb5:2 Eb5:6v r:2|Db5:3^ F5:3 Bb5:2 Ab5:3 G5:3 F5:2|E5:6v ~G5:4 C5:4 r:2""",form='iabab',lead=['ce','vs','vi','vs'],arp='0.2.4.2.0.2.4.2.',pl='pi',ost='0.0.2.0.0.0.4.2.',dr='party',gr='stomp'),
'claws':dict(bpm=144,sc=(62,HAR),ca='Dm Dm Bb A Dm Dm Gm A',cb='Gm Dm Bb F Gm Dm Bb A',
 a="""D4:2^. D4:2. F4:2 D4:2 A4:4^v ~G#4:2 A4:2|D4:2^. D4:2. F4:2 D4:2 Bb4:4^v ~A4:4|F4:2^. F4:2. Bb4:2 F4:2 D5:4^v ~C5:2 Bb4:2|A4:4^ ~C#5:4 E5:6v r:2
 |D4:2^. D4:2. F4:2 A4:2 D5:4^v ~C#5:2 D5:2|A4:2^. A4:2. D5:2 A4:2 F5:4^v ~E5:2 D5:2|Bb4:3^ D5:3 G5:2 F5:3 D5:3 Bb4:2|A4:4^. C#5:4^. E5:4^ r:4""",
 b="""G5:4^v ~F5:2 D5:2 Bb4:4 G4:4|A4:4^ D5:4 F5:6v r:2|D5:4^v ~C5:2 Bb4:2 F4:4 Bb4:4|A4:4^ C5:4 F5:6v r:2
 |G5:4^v ~A5:2 G5:2 D5:4 Bb4:4|A4:3^ D5:3 F5:2 A5:6v r:2|Bb5:3^ A5:3 F5:2 D5:3 F5:3 Bb4:2|A4:3^. C#5:3^. E5:2^. A5:4^ r:4""",form='iabaab',lead=['hn','vs','ce','hn','vs'],arp='0...0...0...4...',pl='pi',ost='0.002.000.004.20',dr='war',fight=1),
'teeth':dict(bpm=152,s=12,sc=(55,MIN),ca='Gm Eb Bb F Gm Eb Cm D',cb='Bb F Gm Eb Bb F Cm D',
 a="""G4:4^ Bb4:2 D5:4^v ~C5:2|Bb4:4^ ~G4:2 Eb4:4 G4:2|F4:4^ Bb4:2 D5:4v ~Eb5:2|C5:10v r:2|G4:4^ Bb4:2 D5:4^v ~F5:2|G5:4^ ~Eb5:2 Bb4:4 G4:2|C5:2^ D5:2 Eb5:2 G5:4 ~Eb5:2|D5:10v r:2""",
 b="""F5:6^v D5:4 Bb4:2|C5:6^v A4:4 F4:2|D5:6^v Bb4:4 G4:2|Bb4:2^ ~C5:2 D5:2 Eb5:6v|F5:6^v ~G5:4 F5:2|C5:4^ F5:2 A5:6v|G5:4^ Eb5:2 C5:4 Eb5:2|D5:4^. F#5:4^. A5:4^""",form='iabaab',lead=['vs','hn','ce','vi','vs'],arp='0.....4.....',pl='pi',ost='0.2.4.0.2.4.',dr='war6',fight=1),
'face':dict(bpm=132,sc=(62,MIN),ca=TAc,cb=TBc,a=TA,b=TB,form='iabab',lead=['hn','vs','ce','vs'],arp='0...4...0...4...',pl='pi',ost='0.000.200.000.42',dr='war',fight=1),
'lantern':dict(bpm=66,sc=(62,MIN),ca=TAc,cb=TBc,a=TA,b=TB,form='iab',lead=['pi','ce'],arp='0...2...4...2...',pl='pi',ost='................',dr='none'),
'hands':dict(bpm=92,sc=(65,MAJ),ca='F Dm Bb C F Dm C F',cb='Bb C Am Dm Bb C F F',
 a="""A4:3^ G4:3 F4:2 C4:4 F4:4|A4:3^ Bb4:3 A4:2 F4:6v r:2|D4:3^ F4:3 Bb4:2 A4:4 ~F4:4|G4:10v r:6|A4:3^ G4:3 F4:2 C5:4 A4:4|F4:3^ A4:3 D5:2 C5:6v r:2|Bb4:3^ A4:3 G4:2 E4:3 F4:3 G4:2|F4:10v r:6""",
 b="""D5:4^ ~C5:2 Bb4:2 F4:4 Bb4:4|C5:4^ ~Bb4:2 A4:2 G4:6v r:2|C5:4^ ~A4:4 E4:4 A4:4|D5:10v r:6|D5:4^ ~C5:2 Bb4:2 F4:4 Bb4:4|C5:3^ D5:3 E5:2 G5:4 ~E5:4|F5:4^ C5:4 A4:3 G4:3 F4:2|F4:10v r:6""",form='iab',lead=['gu','fl'],arp='0.2.4.2.0.2.4.2.',pl='gu',ost='0...2...4...2...',dr='none'),
'home':dict(bpm=100,sc=(62,MAJ),ca='D Bm G A D Bm Em A',cb='D A Bm G D A A D',
 a="""D4:3^ A4:7v G4:2 ~F#4:2 E4:2|F#4:6v ~D4:2 B3:6 r:2|D4:3^ B4:7v A4:2 ~G4:2 A4:2|E4:6v ~F#4:2 A4:6v r:2|D4:3^ A4:5v B4:2 ~A4:2 G4:2 F#4:2|D5:6^v ~C#5:2 B4:6 r:2|B4:3^ A4:3 G4:2 E4:3^ F#4:3 G4:2|A4:12v r:4""",
 b="""A4:4^ D5:4 F#5:6v ~E5:2|E5:3^ ~D5:3 C#5:2 A4:6v r:2|B4:4^ D5:4 F#5:6v ~D5:2|D5:3^ ~B4:3 A4:2 G4:6v r:2|A4:4^ D5:4 F#5:6v ~G5:2|A5:3^ G5:3 F#5:2 E5:6v r:2|D5:3^ B4:3 G4:2 E5:3^ D5:3 C#5:2|D5:12v r:4""",form='iabaab',lead=['gu','vs','ce','fl','vs'],arp='0.2.4.2.0.2.4.2.',pl='pi',ost='0.0.2.0.0.0.4.2.',dr='epic')}
GROOVE={ # bass, plucked: root, fifth, octave; chords strummed short, off the beat; how much the sixteenths swing
'jump':('0..2..1.0.2.1.2.','..x...x...x..xx.',.12),'roll':('0...1.2.0..0..1.','..x..x..x.x...x.',.0),'stomp':('0.0...2.0.0.1.2.','....x.......x.x.',.0),'sneak':('0.....2...1.0...','......x.......x.',.2)}
DRUM={ # which kit plays: low layer, top layer
'none':({},{}),
'epic':({'frame':'x.......o.......','shake':'..o...o...o...o.'},{'bass':'X......x..X.....','frame':'..x.x...x...x.xo','snare':'....X.......X..o','hat':'o.x.o.x.o.x.o.x.','tim':'X...............'}),
'roll':({'frame':'x.....o...x.....','shake':'o.x.o.x.o.x.o.x.'},{'bass':'X.....x...X.....','frame':'..x..x..x..x..xo','snare':'....x.......X...','hat':'x.o.x.o.x.o.x.oo'}),
'party':({'kick':'X.....x.X.....x.','clap':'....X.......X...','tamb':'..x...x...x...xo','shake':'o.x.o.x.o.x.o.xo'},{'bass':'X.....x...X.....','frame':'x..x..x.x..x..xo','snare':'..o.X..o..o.X.oo','hat':'x.xox.xox.xox.xo'}),
'sneak':({'kick':'X.....x...X.....','wood':'....x..x....x.xo','shake':'..x...x...x...x.'},{'bass':'X..x......x.....','frame':'..x..x..x..x..xo','snare':'....x.......X..o'}),
'drive':({'frame':'x..o..x...x..o..','shake':'..x...x...x...x.'},{'kick':'X.....X...X.....','snare':'....X.......X...','frame':'x..x..x.x..x..xo','hat':'x.xox.xox.xox.xo','bass':'X...............'}),
'clank':({'metal':'....x.......x..o','frame':'x...............','shake':'..o...o...o...o.'},{'kick':'X...X...X...X...','metal':'....X..x....X.x.','bass':'X.........X.....','frame':'..xo..xo..xo..xx','hat':'..x...x...x...x.'}),
'heart':({'frame':'x..o............'},{'bass':'X..x............','frame':'........x..o..oo','tim':'X.......x.......'}),
'war':({'frame':'X..x..x.X..x..x.','bass':'X...............'},{'bass':'X.....X.....X...','tim':'X...x...X...x.xx','snare':'..oo..oox.oo..xX','kick':'X...X...X...X...','frame':'x.xxx.xxx.xxx.xx'}),
'war6':({'frame':'X..x..X..x..','bass':'X...........'},{'bass':'X.....X.....','tim':'X...x.X...xx','snare':'..o..ox.o.oX','kick':'X.....X.....','frame':'x.xx.xx.xx.x'})}
CH={'':(0,4,7),'m':(0,3,7)}
def chord(c):
    m=re.match(r'([A-G][#b]?)(m?)',c); return PC[m[1][0]]+{'':0,'#':1,'b':-1}[m[1][1:]],CH[m[2]]
class Plucked:
    """Notes that ring out by themselves: piano, guitar, harp."""
    def __init__(s,files):
        s.n=[]
        for f,m in files:
            a=load(f).astype(np.float64); i=int(np.argmax(np.abs(a)>.04*np.abs(a).max())); a=a[max(0,i-48):][:int(4*SR)]; a=filt(a,40); a[:48]*=np.linspace(0,1,48); k=np.sqrt((a[:int(.35*SR)]**2).mean()); s.n.append((m,a/k*.1))
        s.n.sort(key=lambda x:x[0])
    def play(s,notes,total,seed=0,pan=0,ring=1.2,human=.007,soft=.0):
        r=np.random.default_rng(seed); L=np.zeros((int(total*SR)+SR,2))
        for n in notes:
            m,a=min(s.n,key=lambda x:abs(x[0]-n.m)); rt=2**((n.m-m)/12); l=min(n.d+ring,3.4); x=np.arange(0,min(len(a)-2,l*SR*rt),rt); y=np.interp(x,np.arange(len(a)),a); k=min(len(y),int(.25*SR)); y[-k:]*=np.linspace(1,0,k)**2
            v=n.v*(1+r.normal(0,.05)); y=filt(y,None,1400+5200*max(0,v-.35-soft),1); q=int(max(0,n.t+r.normal(0,human))*SR); y=y[:max(0,len(L)-q)]*v; p=pan+(n.m-60)/90; L[q:q+len(y),0]+=y*np.cos((p+1)*np.pi/4); L[q:q+len(y),1]+=y*np.sin((p+1)*np.pi/4)
        return L
def sec(pat,hi=127,lo=0,up=12):
    o=[]
    for f in sorted(glob.glob(band.VS+pat)):
        m=re.search(r'_([A-G]#?\d)_',os.path.basename(f)); k=mid(m[1])+up
        if lo<=k<=hi: o.append((f,k))
    return o
_P={}
def P(n):
    if n in _P: return _P[n]
    S2='2/package/VSCO-2-CE/Strings/'
    if n=='pi': q=Plucked(tj('piano'))
    elif n=='gu': q=Plucked(tj('guitar-nylon'))
    elif n=='ga': q=Plucked(tj('guitar-acoustic'))
    elif n=='pb': q=Plucked(tj('contrabass'))
    elif n=='ha': q=Plucked(tj('harp'))
    elif n=='sp': q=Plucked(sec(S2+'Cello Section/spic/*_v*_RR1.wav'))
    elif n=='sp2': q=Plucked(sec(S2+'Cello Section/spic/*_v*_RR2.wav') or sec(S2+'Cello Section/spic/*_v*_RR1.wav'))
    elif n=='vs': q=Inst(sec(S2+'Violin Section/susVib/*_v*.wav'))
    elif n=='cs': q=Inst(sec(S2+'Cello Section/susvib/*_v*.wav'))
    elif n=='hn': q=Inst(vs('F Horn',3))
    elif n=='tb': q=Inst(vs('Tenor Trombone',3))
    else: q=Inst(tj({'ce':'cello','vi':'violin','cb':'contrabass','fl':'flute','bn':'bassoon','cl':'clarinet','hm':'harmonium'}[n]))
    _P[n]=q; return q
def drums():
    V2=band.VS+'2/package/VSCO-2-CE/'; b=sorted(glob.glob(V2+'VSCO 1 Percussion/drums/bass/*ff*.wav')) or sorted(glob.glob(V2+'VSCO 1 Percussion/drums/bass/*.wav')); t=sorted(glob.glob(V2+'Percussion/Timpani/*.wav'))
    return {'bass':([hit(f,1.6,1.,28,2200,.5) for f in b],.5,0),'tim':([hit(f,1.4,1.,40,3500,.5) for f in t[:3]],.32,.15),'kick':([hit('kick-deep',.4,1,30)],.42,0),'snare':([hit('snare-fat',.35,.9,120),hit('snare-tight',.3,.86,120)],.24,-.06),'frame':([hit('frame_drum-deep',.6),hit('frame_drum-deep',.6,1.03)],.26,.22),
        'hat':([hit('hat-closed',.12,1,3000,11000)],.055,.35),'shake':([hit('hat-closed',.08,1.3,4000,12000)],.05,-.35),'clap':([hit('clap-group',.35,1,300),hit('clap-hands',.25,1,400)],.40,.05),'tamb':([hit('tambourine-hit',.22,1,2500),hit('tambourine-hit',.22,1.05,2500)],.15,.3),'wood':([hit('anvil-strike',.09,2.2,900,5000)],.08,-.25),'metal':([hit('anvil-strike',.7,.8,200,5500)] ,.1,.3),'cr':([hit(f,1.6,.8,60,3000,.8) for f in b],.35,0)}
def db(x): return np.sqrt((x**2).mean()+1e-12)
def both(f,x): return np.stack([f(x[:,0]),f(x[:,1])],1)
def near(pc,lo): return lo+(pc-lo)%12
def song(name):
    s=SONGS[name]; S=s.get('s',16); BPM=s['bpm']; six=60/BPM/4; bar=S*six; form=s['form']; parts=[]; b=0
    for c in form: parts.append((c,b)); b+=4 if c=='i' else 8
    gr=GROOVE.get(s.get('gr')); sw=gr[2] if gr else 0
    end=b; T=(end+1)*bar+1.6; ch=[]; fight=s.get('fight',0)
    for c,_ in parts: q=(s['cb'] if c=='b' else s['ca']).split(); ch+=q[:4] if c=='i' else q
    ch.append(s['ca'].split()[0]); root,steps=s['sc']; sh=scale(root,steps); up=lambda k:sh(k,1)
    low=np.zeros((int(T*SR)+SR,2)); top=low.copy(); LEAD=['vs' if False else x for x in s['lead']]
    # the tune
    li=0; tl=low*0; tt=low*0
    for c,b0 in parts:
        if c=='i': continue
        who=LEAD[li%len(LEAD)]; li+=1; txt=s['b'] if c=='b' else s['a']; notes,_=line(txt,BPM,b0*bar,swing=sw); lift=0; ms=[n.m for n in notes]; mean=np.mean(ms); last=li==len(form)-1
        if who in('ce','bn') and mean>64: lift=-12
        if who=='hn' and mean>66: lift=-12
        for n in notes: n.m+=lift
        if who in('pi','gu','ha'): y=P(who).play(notes,T,li,0,1.4)*1.15; y+=P(who).play([Note(n.t,n.d,n.m-12,n.v*.55) for n in notes if n.d>.25],T,li+50,0,1.)*.5
        elif who=='vs': y=section([P('vs')],notes,T,[(-.35,.8),(-.1,.7),(.2,.6)],li,up=up,vib=(5.4,.07),bright=.9,glide=.05)+.6*section([P('ce')],[Note(n.t,n.d,n.m-12,n.v,n.slur,n.orn) for n in notes],T,[(.25,.8)],li+7,up=up)
        elif who=='hn': y=section([P('hn')],notes,T,[(-.15,.9),(.2,.7)],li,up=up,vib=(5,.04),bright=1.3)
        else: y=section([P(who)],notes,T,[(-.08,1.)],li,up=up,vib=(5.5,.17),glide=.05)
        y=y/ (np.sqrt((y[int(b0*bar*SR):int((b0+8)*bar*SR)]**2).mean())+1e-9)*.075; tl+=y*(1 if who!='vs' else 1.05)
        # the big version: violins and horns double it where danger adds the second layer
        if c=='b' or last or fight:
            k=[Note(n.t,n.d,n.m-lift+(0 if mean<72 else 0),n.v,n.slur,n.orn) for n in notes]; hn=[Note(n.t,n.d,n.m-lift-12,n.v,n.slur,'') for n in notes]; z=section([P('vs')],k,T,[(-.45,.8),(.1,.7)],li+20,up=up,vib=(5.4,.07),bright=1.2)+.9*section([P('hn')],hn,T,[(.35,.9),(.1,.6)],li+30,bright=1.5,vib=(5,.03)); tt+=z/(np.sqrt((z[int(b0*bar*SR):int((b0+8)*bar*SR)]**2).mean())+1e-9)*.055
    # chords held by the strings, the bass, broken chords, running strings
    pad=[[],[],[]]; bs=[]; arp=[]; ost=[]; ost2=[]
    for i,c in enumerate(ch):
        pc,q=chord(c); part=[p for p in parts if p[1]<=i][-1] if i<end else ('z',end); pd=[near(pc+z,55+(2 if k else 0)) for k,z in enumerate(q)]; pd=sorted(pd)
        for k in range(3): pad[k].append(Note(i*bar,bar*(1 if i<end else .9),pd[k],.75 if part[0]!='b' else .9,False))
        r=near(pc,33); bs.append(Note(i*bar,bar*.98 if not fight else bar*.45,r,1.)); 
        if fight and i<end: bs.append(Note(i*bar+bar*.5,bar*.45,r if i%2==0 else r+7,.85))
        tones=[near(pc,48)+z for z in(0,q[1],q[2],12,12+q[1],12+q[2])]
        if i<end:
            for p,d in enumerate(s['arp']):
                if d!='.': arp.append(Note(i*bar+p*six,six*3,tones[int(d)],(.62 if p%8 else .8)*(1.1 if part[0]=='b' else 1)))
            for p,d in enumerate(s['ost']):
                if d!='.': (ost if p%2==0 else ost2).append(Note(i*bar+p*six,six*.9,near(pc,41)+[0,q[1],q[2],12,12+q[1]][min(4,int(d))],1. if p%4==0 else .7))
        else: arp.append(Note(i*bar,1.5,tones[0],.8)); arp.append(Note(i*bar+.03,1.5,tones[4],.7)); ost.append(Note(i*bar,.5,near(pc,41),1.1))
    pads=sum(section([P('cs' if k==0 else 'vs')],pad[k],T,[(-.5+.5*k,.8),(.5-.4*k,.6)],70+k,vib=(5,.03),bright=.35,human=.02,legato=1.) for k in range(3)); bass=section([P('cb')],bs,T,[(0,1.)],80,vib=(5,.03),bright=.8); ar=P(s['pl']).play(arp,T,90,-.12,1.1)
    os_=P('sp').play(ost,T,91,.2,.12,.004)+P('sp2').play(ost2,T,92,-.2,.12,.004) if ost else pads*0
    # horns hold the roots in the second layer
    hb=section([P('hn'),P('tb')],[Note(n.t,n.d,near(n.m%12,45),.9) for n in bs[:len(bs)]],T,[(.4,.7),(.55,.6)],85,vib=(5,.02),bright=1. if fight else .7)
    D=drums(); lo,hi=DRUM[s['dr']]; kl=low*0; kt=low*0
    def kitn(pat,t0,bars,seed):
        # band.kit counts in sixteens; other bars are written out in full
        return kit(pat,D,BPM,bars*S/16,t0,T,seed,swing=sw)
    if lo: kl+=kitn(lo,(4 if not gr else 2)*bar,end-(4 if not gr else 2),1)
    if gr:
        plucks=[]; chops=[]; at=lambda i,p: i*bar+p*six+(sw*six if p%2 else 0)
        for i,c in enumerate(ch[:end]):
            pc,q=chord(c); r=near(pc,33); tones=sorted(near(pc+z,57) for z in q)
            for p,d in enumerate(gr[0]):
                if d!='.': plucks.append(Note(at(i,p),six*1.6,r+[0,7,12][int(d)],1. if p%4==0 else .8))
            if i>=2:
                for p,d in enumerate(gr[1]):
                    if d=='x': chops+=[Note(at(i,p)+.007*k,six*.7,m,.75) for k,m in enumerate(tones+[tones[0]+12])]
        gb=P('pb').play(plucks,T,95,0,.10,.004); x=np.arange(len(gb))/SR; sub_=np.zeros(len(gb))
        for n in plucks:
            a=int(n.t*SR); l=int(min(n.d*1.3,.32)*SR); u=np.arange(l)/SR; sub_[a:a+l]+=np.sin(2*np.pi*440*2**((n.m-69)/12)*u)*np.exp(-u*7)*np.minimum(1,u/.004)*np.minimum(1,(l/SR-u)/.02)*n.v
        gc=P('ga').play(chops,T,96,.3,.05,.004); norm=lambda y,v:y/db(y)*v; groove=norm(gb,.036)+norm(np.stack([sub_,sub_],1),.030)+norm(both(lambda y:filt(y,220),gc),.022)
        if s.get('hey'):
            shout=[hit(f,.5,1,180) for f in sorted(glob.glob(HEY+'/hey*.wav'))]
            for c,b0 in parts:
                for k in s['hey'] if c!='i' else (3,):
                    if k<8:
                        for v,a in enumerate(shout): q=int((at(b0+k,12)+.008*v)*SR); z=a*.075; pan=-.7+1.4*v/max(1,len(shout)-1); kl[q:q+len(z),0]+=z*np.cos((pan+1)*np.pi/4); kl[q:q+len(z),1]+=z*np.sin((pan+1)*np.pi/4)
    if hi:
        kt+=kitn(hi,0,end,2)
        for k,(c,b0) in enumerate(parts):
            kt+=kitn({'cr':'X'+'.'*(S-1)},b0*bar,1,30+k)
            if b0: kt+=kitn({'frame':('........xoxxxxXX' if S==16 else '......xxxxXX'),'snare':('............oxxX' if S==16 else '.........oxX')},(b0-1)*bar,1,50+k)
        kt+=kitn({'bass':'X'+'.'*(S-1),'cr':'X'+'.'*(S-1)},end*bar,1,60)
    n=lambda x,v: x/db(x)*v if db(x)>1e-5 else x
    pads=both(lambda x:filt(x,110,4200,1),pads); bass=both(lambda x:filt(x,30,1400,1),bass); os_=both(lambda x:shelf(x,1800,3),os_)
    L=tl*1.+n(pads,.012 if gr else .026 if not fight else .02)+(groove if gr else n(bass,.036))+n(ar,.02 if gr else .034 if s['pl']!='ha' else .03)+n(kl,.052 if gr else .022 if lo else 0); U=tt*1.+n(os_,.05 if not fight else .058)+n(hb,.024)+n(kt,.062 if fight else .052 if hi else 0)
    ir=room(1.7,.02,4,5000); L=L+wet(tl*.38+n(pads,.016)+n(ar,.012),ir); U=U+wet(tt*.45+n(os_,.012)+n(hb,.012)+n(kt,.014) if hi else tt*.45,ir)
    return finish(L,U,T-1.2)+(BPM*4,S)
def finish(L,U,T,loud=-15.5):
    """The same levelling for both layers, worked out on their sum."""
    L,U=(both(lambda x:filt(x,30),x)[:int(T*SR)] for x in(L,U)); m=L+U; k=.17/db(m); g=glue(m*k,-17,2.); q=np.where(np.abs(m).max(1)>1e-5,(np.abs(g).max(1))/(np.abs(m*k).max(1)+1e-9),1.); q=uniform_filter1d(q,96)[:,None]*k
    f=np.ones(len(m)); f[-int(1.2*SR):]=np.linspace(1,0,int(1.2*SR)); L,U=L*q*f[:,None],U*q*f[:,None]; x=wav('/tmp/_%d.wav'%os.getpid(),(L+U)*.7)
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
    skip,p=packets(L,work+'/'+name+'_l','48k'); _,q=packets(U,work+'/'+name+'_t','44k' if db(U)>1e-4 else '8k'); assert skip==312
    with open('%s/%s.song'%(work,name),'wb') as f:
        bl,bt=(b''.join(struct.pack('<H',len(x))+x for x in y) for y in(p,q)); f.write(struct.pack('<12s7i',name.encode(),six,S,len(L),len(bl),len(p),len(bt),len(q))+bl+bt)
    return '%s %.0f s %.2f MB, low %.3f top %.3f'%(name,len(L)/SR,(len(bl)+len(bt))/1e6,db(L),db(U))
if __name__=='__main__':
    work=sys.argv[4]; os.makedirs(work+'/keep',exist_ok=True); want=sys.argv[5:] or list(SONGS)
    with ProcessPoolExecutor(4) as e:
        for r in e.map(record,[(n,work) for n in want]): print(r,flush=True)
    if all(os.path.exists('%s/%s.song'%(work,n)) for n in SONGS):
        b=[open('%s/%s.song'%(work,n),'rb').read() for n in SONGS]; open(os.path.join(os.path.dirname(os.path.abspath(__file__)),'../assets/songs.bin'),'wb').write(struct.pack('<i',len(b))+b''.join(b)); print(sum(map(len,b)),'bytes')
