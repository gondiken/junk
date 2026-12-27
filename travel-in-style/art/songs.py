"""Records the songs of the game into assets/songs.bin: songs.py <folder of the unpacked npm packages tonejs-instrument-*-mp3> <folder of earshot's mp3 files>
<folder with @minicut/music-samples-1 and -2 unpacked in 1/ and 2/> <folder for work files> [names of songs to record again]. Needs numpy, scipy, ffmpeg with libopus.
Every song has two layers that fit together: "low" (tuba, off-beats, light drums), which goes on by itself while people talk, and "top" (the tune and the big drums).
songs.bin: count; for each song its name (12 bytes), sixteenths a minute, sixteenths a bar, samples, bytes and packets of each layer; then the layers, each packet with its
length (2 bytes) before it: Opus, 48 kHz, stereo, 20 ms a packet, the first SKIP samples not to be played. All numbers little-endian."""
import os,struct,subprocess,sys,wave
from concurrent.futures import ProcessPoolExecutor
sys.path.insert(0,os.path.dirname(os.path.abspath(__file__)))
import band
from band import *
HIJ=[0,1,4,5,7,8,10]; MIN=[0,2,3,5,7,8,10]; MAJ=[0,2,4,5,7,9,11]; NIK=[0,2,3,6,7,9,10]
BASS_BAND='r..r..5.r..5..5.'; BASS_BEAT='r..r5.r.r.2.5.r.'
WED={'dum':'X.....x.x.....x. X.....x.x..x..x.','dumk':'X.....x.x.....x.','tek':'..xo..x.o.xo..xo ..xo..x.o.x.xoxo','stick':'o.oox.o.o.oox.oo','sn':'....X..o....X.oo','tamb':'x.o.x.o.x.o.x.o.'}
PARTY={'kick':'X...X...X...X...','dum':'X.....x...X.....','hat':'..x...x...x...x.','dar':'x.xoo.x.xoxoo.xo x.xoo.x.xoxoxxxo','doum':'x..o..x...x.....','clap':'....X.......X...','tamb':'x.oxx.oxx.oxx.ox'}
SEVEN={'dum':'X.......x.....','dumk':'X.......x.....','tek':'..xox.o.o.xoxo','stick':'o.o.x.o.o.o.x.','sn':'....X.....o.X.','tamb':'x.o.x.o.x.o.o.'}
# name: style, beats a minute, root and scale of the tune, chords and melody of the parts A and B, part C, a riff to begin with, the clarinet's
# fills (bar of four, figure), and the order: part, who has the tune, second voice, half tones up, 1 for a thin beginning.
SONGS={
'wedding':dict(k='band',bpm=126,root=62,sc=HIJ,low=38,ca='D D Gm D D Eb Cm D',cb='Gm Gm Cm D Gm Gm Cm D',
 a="""A4:3^ A4:3 Bb4:2/ ~A4:2 G4:2. F#4:2 ~G4:2|A4:3^m F#4:3 D4:2. D4:3^ r:5|Bb4:3^ Bb4:3 C5:2/ ~Bb4:2 A4:2. G4:2 ~A4:2|Bb4:3^m A4:3 G4:2. A4:5^t r:3
 |A4:3^ A4:3 Bb4:2/ ~A4:2 G4:2. F#4:2 ~G4:2|G4:3^m F#4:3 Eb4:2. Eb4:3^ r:5|Eb4:2^ ~F#4:2 G4:2. F#4:2. Eb4:2^ ~F#4:2 Eb4:2 ~C4:2|D4:3^. D4:3^. D4:4^\\ r:6""",
 b="""D5:6^v ~C5:2 Bb4:3^ A4:3 Bb4:2|C5:3^m Bb4:3 A4:2 G4:6v r:2|C5:6^v ~Bb4:2 A4:2 ~Bb4:2 C5:4^|A4:3^ Bb4:3 ~A4:2 F#4:6t r:2
 |D5:6^v ~C5:2 Bb4:3^ A4:3 Bb4:2|C5:3^m Bb4:3 A4:2 G4:6v r:2|Eb4:2^ ~F#4:2 G4:2. A4:2. Bb4:2^ ~A4:2 G4:2 ~F#4:2|D4:3^. D4:3^. D4:4^\\ r:6""",
 i="D4:3^. D4:3^. Eb4:2^. F#4:4^ r:4|G4:3^. F#4:3^. Eb4:2. D4:4^\\ r:4|D4:2^ ~Eb4:2 F#4:2. G4:2. A4:2^ ~Bb4:2 C5:2 ~Bb4:2|A4:12^t r:4",
 ans="r:16|r:9 D3:1 F#3:2^ G3:2. A3:2.|r:16|r:16|r:16|r:9 Bb2:1 Eb3:2^ D3:2. C3:2.|r:16|r:10 A3:2^. Bb3:2. A3:2.",cc='D D Cm D',
 c="""D4:1^ ~Eb4:1 ~F#4:1 ~G4:1 A4:2. A4:2. Bb4:1^ ~A4:1 ~G4:1 ~F#4:1 A4:2. A4:2.|D5:2^. A4:2. Bb4:1 ~A4:1 ~G4:1 ~F#4:1 G4:2. F#4:2. Eb4:2. D4:2.|C4:1^ ~D4:1 ~Eb4:1 ~F#4:1 G4:2. G4:2. A4:1^ ~G4:1 ~F#4:1 ~Eb4:1 G4:2. G4:2.|F#4:3^. Eb4:3^. D4:2^. r:8""",
 order=[('a', 'tr', 0), ('a', 'tr', 1), ('b', 'tr', 1), ('c', 'cl', 0), ('a', 'cl', 0, 0, 1), ('b', 'tr', 1), ('a', 'tr', 1)]),
'party':dict(k='beat',bpm=142,root=57,sc=HIJ,low=33,ca='A Gm Bb A A Gm Bb A',cb='Dm Dm Gm C F F Gm A',
 a="""E4:1^ ~F4:1 ~E4:2 D4:2. C#4:2. E4:2^. E4:2. r:2 E4:2.|D4:1^ ~E4:1 ~D4:2 C#4:2. Bb3:2. D4:2^. D4:2. r:2 D4:2.|C#4:1^ ~D4:1 ~C#4:2 Bb3:2. A3:2. C#4:2^ ~D4:2 E4:2. F4:2.|E4:7^t r:1 A4:2^. A4:2. r:4
 |E4:1^ ~F4:1 ~E4:2 D4:2. C#4:2. E4:2^. E4:2. r:2 E4:2.|D4:1^ ~E4:1 ~D4:2 C#4:2. Bb3:2. D4:2^. D4:2. r:2 D4:2.|C#4:1^ ~D4:1 ~C#4:2 Bb3:2. A3:2. C#4:2^ ~D4:2 E4:2. F4:2.|A3:3^. A3:3^. A3:2^. r:4 A4:4^\\""",
 b="""A4:5^v ~G4:1 F4:2. ~E4:2 F4:2^ ~G4:2 A4:2.|A4:3^m F4:3 D4:2. D4:6^v r:2|Bb4:5^v ~A4:1 G4:2. ~F4:2 G4:2^ ~A4:2 Bb4:2.|Bb4:3^m G4:3 E4:2. G4:6^v r:2
 |C5:5^v ~Bb4:1 A4:2. ~G4:2 A4:2^ ~Bb4:2 C5:2.|A4:3^m F4:3 C5:2. A4:6^v r:2|G4:2^ ~A4:2 Bb4:2 ~A4:2 G4:2^ ~F4:2 E4:2 ~D4:2|E4:3^. E4:3^. C#4:2. A3:3^. r:5""",
 i="A2:2^. A2:1. A2:1. E3:2. A2:2. Bb2:2^. A2:2. G2:2. E3:2.|A2:2^. A2:1. A2:1. E3:2. A2:2. Bb2:2^. A2:2. G2:2. E3:2.|A2:2^. A2:1. A2:1. E3:2. A2:2. Bb2:2^. A2:2. G2:2. E3:2.|A2:3^. A2:3^. A2:2^. r:8",
 ans="r:16|r:16|r:16|r:8 E3:2^. F3:2. E3:2. C#3:2.|r:16|r:16|r:16|r:16",cc='A Bb A A',
 c="""A4:1^ ~Bb4:1 ~A4:1 ~G4:1 F4:2. E4:2. A4:1^ ~G4:1 ~F4:1 ~E4:1 D4:2. C#4:2.|D4:1^ ~E4:1 ~F4:1 ~G4:1 F4:2. D4:2. Bb4:4^ A4:2. G4:2.|E4:1^ ~F4:1 ~E4:1 ~D4:1 C#4:2. E4:2. A4:2^. A4:2. r:2 G4:2.|F4:3^. E4:3^. C#4:2. A3:4^ r:4""",
 order=[('a', 'sx', 0), ('a', 'tr', 1), ('b', 'tr', 1), ('c', 'cl', 0), ('a', 'sx', 0, 0, 1), ('b', 'tr', 1), ('c', 'tr', 1), ('a', 'tr', 1)]),
'kolo':dict(k='band',bpm=138,root=65,sc=MAJ,low=41,ca='F C Gm F F C Bb C',cb='Dm Gm Dm A Dm Gm Bb C',
 a="""A4:2^ ~Bb4:1 ~A4:1 G4:2. A4:2. F4:2^. F4:2. C4:2. F4:2.|G4:2^ ~A4:1 ~G4:1 F4:2. G4:2. E4:2^. E4:2. C4:4|Bb4:2^ ~C5:1 ~Bb4:1 A4:2. Bb4:2. G4:2^. G4:2. D4:2. G4:2.|A4:2^ ~G4:2 F4:2. E4:2. F4:4^ r:4
 |A4:2^ ~Bb4:1 ~A4:1 G4:2. A4:2. F4:2^. F4:2. C4:2. F4:2.|G4:2^ ~A4:1 ~G4:1 F4:2. G4:2. E4:2^. E4:2. C4:4|Bb4:2^ D5:2. C5:2. Bb4:2. A4:2^ C5:2. Bb4:2. A4:2.|G4:2^ ~A4:2 G4:2. E4:2. F4:2^. F4:2. F4:2^. r:2""",
 b="""D4:3^ F4:3 A4:2 ~Bb4:2 A4:2. G4:2. F4:2|D4:3^ G4:3 Bb4:2 ~C5:2 Bb4:2. A4:2. G4:2|A4:3^ A4:3 D5:2/ ~C5:2 Bb4:2. A4:2. G4:2|A4:6^t r:2 A4:2^. A4:2. r:4
 |D4:3^ F4:3 A4:2 ~Bb4:2 A4:2. G4:2. F4:2|D4:3^ G4:3 Bb4:2 ~C5:2 Bb4:2. A4:2. G4:2|D5:3^ C5:3 Bb4:2 A4:3^ G4:3 F4:2|G4:2^ ~A4:2 G4:2. E4:2. C4:4^ r:4""",
 i="F4:2^. F4:1. F4:1. A4:2. F4:2. C5:4^ r:4|F4:2^. F4:1. F4:1. A4:2. F4:2. C5:4^ r:4|D5:2^ ~C5:2 Bb4:2. A4:2. Bb4:2^ ~A4:2 G4:2. F4:2.|G4:12^t r:4",
 ans="r:16|r:12 C3:2^. E3:2.|r:16|r:10 C3:2^. D3:2. E3:2.|r:16|r:12 C3:2^. E3:2.|r:16|r:16",cc='Bb F C F',
 c="""D5:1^ ~C5:1 ~Bb4:1 ~A4:1 Bb4:2. D5:2. C5:1^ ~Bb4:1 ~A4:1 ~G4:1 Bb4:2. r:2|C5:1^ ~Bb4:1 ~A4:1 ~G4:1 A4:2. C5:2. A4:1^ ~G4:1 ~F4:1 ~E4:1 F4:2. r:2|G4:1^ ~A4:1 ~Bb4:1 ~G4:1 E4:2. G4:2. Bb4:1^ ~A4:1 ~G4:1 ~E4:1 C4:2. E4:2.|F4:3^. A4:3^. C5:2^. F4:4^ r:4""",bass='r...5...r...5...',pah='..xx..x...xx..x.',fl=(3,0),kit={'dum':'X...x...X...x...','dumk':'X...x...X...x.x.','tek':'x.xxx.xxx.xxx.xx','stick':'..xo..xo..xo..xx','sn':'..X...X...X...Xo','tamb':'..x...x...x...x.'},
 order=[('a', 'cl', 0), ('b', 'tr', 1), ('a', 'tr', 1), ('c', 'sx', 0), ('b', 'tr', 0, 0, 1), ('a', 'tr', 1, 2), ('c', 'tr', 1, 2), ('a', 'tr', 1, 2)]),
'market':dict(k='beat',bpm=130,root=55,sc=HIJ,low=43,ca='G G Fm Cm G G Fm G',cb='Cm Cm Fm G Cm Cm Fm G',
 a="""D5:3^ C5:3 B4:2. C5:2^ ~B4:2 Ab4:2. B4:2.|G4:2^ ~Ab4:2 B4:2. C5:2. D5:4^ r:4|D5:3^ C5:3 B4:2. C5:3^ B4:3 Ab4:2.|G4:2^ ~F4:2 Eb4:2. F4:2. G4:4^ r:4
 |D5:3^ C5:3 B4:2. C5:2^ ~B4:2 Ab4:2. B4:2.|G4:2^ ~Ab4:2 B4:2. C5:2. D5:4^ r:4|Eb5:2/ ~D5:2 C5:2. B4:2. C5:2^ ~B4:2 Ab4:2. F4:2.|G4:4^. r:2 B4:2^. G4:4^\\ r:4""",
 b="""Eb4:2^ ~F4:2 G4:4v C5:2^. B4:2. C5:4|D5:3^ C5:3 B4:2 C5:6v r:2|F4:2^ ~G4:2 Ab4:4v C5:2^. B4:2. Ab4:4|G4:3^ Ab4:3 G4:2 D4:6v r:2
 |Eb4:2^ ~F4:2 G4:4v C5:2^. B4:2. C5:4|D5:3^ C5:3 B4:2 C5:6v r:2|F4:2^ ~Ab4:2 C5:2. B4:2. Ab4:2^ ~G4:2 F4:2. ~D4:2|G4:3^. G4:3^. G4:2^. r:8""",
 i="G2:3^. G2:3. Ab2:2^. G2:2. F2:2. G2:4^|G2:3^. G2:3. Ab2:2^. B2:2. Ab2:2. G2:4^|G2:3^. G2:3. Ab2:2^. G2:2. F2:2. G2:4^|G2:3^. G2:3^. G2:2^. r:8",
 ans="r:16|r:12 Ab3:2^. F3:2.|r:16|r:16|r:16|r:12 Ab3:2^. F3:2.|r:16|r:16",cc='G Cm Fm G',
 c="""D4:1^ ~Eb4:1 ~F4:1 ~G4:1 Ab4:2. G4:2. B4:4^ Ab4:2. G4:2.|C5:3^ B4:3 Ab4:2. G4:4^ Eb4:4|F4:1^ ~G4:1 ~Ab4:1 ~B4:1 C5:2. C5:2. D5:4^ C5:2. B4:2.|Ab4:3^. F4:3^. G4:2^. r:8""",bass='r..r..r.5..5..r.',pah='..x..x..x..x..x.',fl=(3,1),kit={'kick':'X...X...X...X...','dum':'X..x..x.X.......','hat':'..x...x...x...x.','dar':'X.oxo.x.X.oxo.xo','doum':'x.....x...x.....','clap':'....X..x....X...','tamb':'x..x..x.x..x..x.'},
 order=[('a', 'tr', 0), ('b', 'sx', 0), ('a', 'tr', 1), ('c', 'cl', 0), ('c', 'tr', 1), ('b', 'tr', 1, 0, 1), ('a', 'tr', 1), ('c', 'tr', 1)]),
'seven':dict(k='band',s=14,bpm=152,root=57,sc=MIN,low=45,ca='Am G F C Am G F Am',cb='Am G F E Am G Dm E',bass='r...5...r...5.',pah='..x...x...x.x.',kit=SEVEN,
 a="""E4:4^ E4:2. ~F4:2 E4:2. D4:2. C4:2.|D4:4^ D4:2. ~E4:2 D4:2. C4:2. B3:2.|C4:4^ E4:4 A4:6^v|G4:2^ ~A4:2 G4:2. F4:2. E4:6^t
 |E4:4^ E4:2. ~F4:2 E4:2. D4:2. C4:2.|D4:4^ D4:2. ~E4:2 D4:2. C4:2. B3:2.|C4:2^ ~D4:2 C4:2. B3:2. C4:2. D4:2. E4:2.|A3:4^. A3:4^. A4:4^\\ r:2""",
 b="""C5:4^ B4:2. A4:2. E4:6^v|D5:4^ C5:2. B4:2. G4:6^v|C5:2^ ~A4:2 F4:2. A4:2. C5:2^ ~B4:2 A4:2.|G#4:4^ B4:4 E4:6^t
 |C5:4^ B4:2. A4:2. E4:6^v|D5:4^ C5:2. B4:2. G4:6^v|F4:2^ ~A4:2 C5:2. D5:2. C5:2^ ~B4:2 A4:2.|G#4:4^. B4:4^. E4:4^ r:2""",
 i="A4:4^. A4:4^. G4:2. A4:4^|E4:4^. E4:4^. D4:2. E4:4^|A4:2^ ~G4:2 F4:2. E4:2. F4:2. E4:2. D4:2.|E4:12^t r:2",
 ans="r:14|r:14|r:14|r:8 E3:2^. D3:2. C3:2.|r:14|r:14|r:14|r:14",cc='Dm Am E Am',
 c="""D4:1^ ~E4:1 ~F4:1 ~G4:1 A4:2. A4:2. A4:2^ ~G4:2 F4:2.|E4:1^ ~D4:1 ~C4:1 ~B3:1 C4:2. E4:2. A4:4^ r:2|G#4:4^ B4:2. ~A4:2 G#4:2. F4:2. E4:2.|A4:4^. E4:4^. A4:4^ r:2""",fl=(3,2),
 order=[('a', 'sx', 0), ('b', 'tr', 1), ('a', 'tr', 1), ('c', 'cl', 0), ('a', 'cl', 0, 0, 1), ('b', 'tr', 1), ('c', 'tr', 1), ('a', 'tr', 1)]),
'strut':dict(k='beat',bpm=122,root=62,sc=HIJ,low=38,ca='D Cm D Gm D Cm Cm D',cb='D Gm Cm D D Gm Cm D',
 a="""A3:2^ ~D4:2 r:2 F#4:2. A4:4^ G4:2. F#4:2.|G4:2^ ~Eb4:2 r:2 C4:2. Eb4:4^ r:4|A3:2^ ~D4:2 r:2 F#4:2. A4:3^ Bb4:3 A4:2.|G4:4^ F#4:2. Eb4:2. D4:4^ r:4
 |A3:2^ ~D4:2 r:2 F#4:2. A4:4^ G4:2. F#4:2.|G4:2^ ~Eb4:2 r:2 C4:2. Eb4:4^ r:4|C5:3^ Bb4:3 A4:2. G4:2^ ~A4:2 G4:2. Eb4:2.|F#4:4^ r:2 Eb4:2. D4:4^\\ r:4""",
 b="""A4:6^v ~G4:2 F#4:3^ G4:3 A4:2.|Bb4:3^ A4:3 G4:2. Bb4:6v r:2|G4:6^v ~F#4:2 Eb4:3^ F#4:3 G4:2.|F#4:3^ Eb4:3 F#4:2. D4:6v r:2
 |A4:6^v ~G4:2 F#4:3^ G4:3 A4:2.|Bb4:3^ C5:3 D5:2. C5:4^ Bb4:4|A4:2^ ~Bb4:2 A4:2. G4:2. F#4:2^ ~G4:2 F#4:2. Eb4:2.|D4:3^. D4:3^. D4:2^. r:8""",
 i="D3:2^. D3:1. D3:1. Eb3:2^. D3:2. C3:2. D3:2. A2:4^|D3:2^. D3:1. D3:1. Eb3:2^. D3:2. C3:2. D3:2. A2:4^|D3:2^. D3:1. D3:1. Eb3:2^. D3:2. C3:2. D3:2. A2:4^|D3:3^. D3:3^. D3:2^. r:8",
 ans="r:16|r:16|r:16|r:10 A3:2^. C4:2. D4:2.|r:16|r:16|r:16|r:16",cc='Gm D Cm D',
 c="""Bb4:4^ ~A4:2 G4:2. r:2 G4:2. A4:2. Bb4:2.|A4:4^ ~G4:2 F#4:2. r:2 F#4:2. G4:2. A4:2.|G4:2^ ~F#4:2 Eb4:2. C4:2. Eb4:2^ ~F#4:2 G4:2. Eb4:2.|D4:3^. F#4:3^. A4:2^. D5:4^\\ r:4""",bass='r...r.5...r.5.2.',pah='....x.......x.x.',fl=(1,3),kit={'kick':'X.....X...X.....','dum':'X.....X...X.....','hat':'..x...x...x...x.','dar':'x.oox.ox..xox.oo','doum':'x.....x...x.....','clap':'....X.......X...','tamb':'....x.......x..o'},
 order=[('a', 'tb', 0), ('b', 'tr', 1), ('a', 'sx', 0), ('c', 'tr', 1), ('a', 'tr', 1), ('b', 'cl', 0, 0, 1), ('c', 'tr', 1), ('a', 'tr', 1)]),
'fiddler':dict(k='beat',bpm=136,root=60,sc=NIK,low=36,ca='Cm Gm Cm D Cm Gm D Cm',cb='Eb D D Gm Eb D Cm D',
 a="""C4:2^. Eb4:2. F#4:2. G4:2. A4:2^ ~G4:2 F#4:2. G4:2.|Bb4:3^ A4:3 G4:2. G4:6v r:2|C5:2^ ~Bb4:2 A4:2. G4:2. A4:2^ ~G4:2 F#4:2. Eb4:2.|F#4:3^ G4:3 F#4:2. D4:4^ r:4
 |C4:2^. Eb4:2. F#4:2. G4:2. A4:2^ ~G4:2 F#4:2. G4:2.|Bb4:3^ A4:3 G4:2. G4:6v r:2|A4:2^ ~G4:2 F#4:2. Eb4:2. F#4:2^ ~Eb4:2 D4:2. Eb4:2.|C4:2^. G4:2. C5:4^ r:8""",
 b="""G4:2^. G4:1. G4:1. Bb4:2. G4:2. C5:4^ Bb4:4|A4:2^ ~Bb4:2 A4:2. G4:2. F#4:7^t r:1|F#4:2^. F#4:1. F#4:1. A4:2. F#4:2. C5:4^ A4:4|G4:2^ ~A4:2 G4:2. F#4:2. G4:6v r:2
 |G4:2^. G4:1. G4:1. Bb4:2. G4:2. C5:4^ Bb4:4|A4:2^ ~Bb4:2 A4:2. G4:2. F#4:7^t r:1|C5:3^ A4:3 G4:2. Eb4:3^ F#4:3 A4:2.|G4:3^. F#4:3^. D4:2^. r:8""",
 i="C3:3^. C3:3. Eb3:2^. D3:2. C3:2. G2:4^|C3:3^. C3:3. Eb3:2^. F#3:2. Eb3:2. D3:4^|C3:3^. C3:3. Eb3:2^. D3:2. C3:2. G2:4^|C3:3^. C3:3^. C3:2^. r:8",
 ans="r:16|r:16|r:16|r:10 D3:2^. Eb3:2. D3:2.|r:16|r:16|r:16|r:16",cc='Cm D Gm Cm',
 c="""C5:1^ ~Bb4:1 ~A4:1 ~G4:1 F#4:2. G4:2. Eb4:1^ ~F#4:1 ~G4:1 ~A4:1 G4:2. r:2|D5:1^ ~C5:1 ~Bb4:1 ~A4:1 Bb4:2. A4:2. F#4:1^ ~G4:1 ~A4:1 ~Bb4:1 A4:2. r:2|Bb4:2^. G4:2. D4:2. G4:2. Bb4:4^ A4:2. G4:2.|F#4:3^. Eb4:3^. C4:2^. C4:4^ r:4""",bass='r.5.r.5.r.5.r.5.',pah='..x...x...x...x.',fl=None,kit={'kick':'X...X...X...X...','dum':'X.......X.......','hat':'..x...x...x...x.','dar':'x..x..x.x..x..xx','doum':'x...x...x...x...','clap':'....X.......X..x','tamb':'x.xox.xox.xox.xo'},
 order=[('a', 'cl', 0), ('a', 'tr', 1), ('c', 'cl', 0), ('b', 'tr', 1), ('a', 'sx', 0, 0, 1), ('c', 'tr', 1), ('b', 'tr', 1, 2), ('a', 'tr', 1, 2)]),
'dance':dict(k='band',bpm=156,root=55,sc=MAJ,low=43,ca='G D G D G D D G',cb='Em D C D Em D C D',
 a="""B4:2^ B4:1. B4:1. C5:2. B4:2. A4:2^ ~B4:2 A4:2. G4:2.|A4:2^ A4:1. A4:1. B4:2. A4:2. G4:2^ ~A4:2 F#4:2. D4:2.|D4:2^. G4:2. A4:2. B4:2. D5:4^ C5:2. B4:2.|A4:3^ B4:3 A4:2. A4:4^\\ r:4
 |B4:2^ B4:1. B4:1. C5:2. B4:2. A4:2^ ~B4:2 A4:2. G4:2.|A4:2^ A4:1. A4:1. B4:2. A4:2. G4:2^ ~A4:2 F#4:2. D4:2.|D5:2^ ~C5:2 B4:2. A4:2. B4:2^ ~A4:2 G4:2. F#4:2.|G4:3^. G4:3^. G4:2^. r:8""",
 b="""E4:2^ ~G4:2 B4:4 r:2 B4:2. C5:2. B4:2.|A4:3^ F#4:3 D4:2. A4:6^v r:2|C5:4^ ~B4:2 A4:2. G4:4^ E4:4|F#4:3^ G4:3 A4:2. D5:4^ r:4
 |E4:2^ ~G4:2 B4:4 r:2 B4:2. C5:2. B4:2.|A4:3^ F#4:3 D4:2. A4:6^v r:2|C5:2^ ~D5:2 C5:2. B4:2. A4:2^ ~B4:2 A4:2. G4:2.|F#4:4^ A4:4 D5:6^t r:2""",
 i="G4:3^. G4:3^. B4:2^. D5:4^ r:4|C5:3^. B4:3^. A4:2. G4:4^\\ r:4|D4:2^ ~E4:2 F#4:2. G4:2. A4:2^ ~B4:2 C5:2 ~B4:2|A4:12^t r:4",
 ans="r:16|r:16|r:16|r:10 D3:2^. E3:2. F#3:2.|r:16|r:16|r:16|r:10 D3:2^. B2:2. G2:2.",cc='C G D G',
 c="""E4:1^ ~F#4:1 ~G4:1 ~A4:1 G4:2. E4:2. C5:4^ B4:2. A4:2.|B4:1^ ~A4:1 ~G4:1 ~F#4:1 G4:2. B4:2. D5:4^ r:4|A4:1^ ~B4:1 ~C5:1 ~A4:1 F#4:2. A4:2. C5:4^ B4:2. A4:2.|G4:2^. B4:2. D5:2^. B4:2. G4:4^ r:4""",bass='r...5...r...5.2.',pah='..x...x...x...x.',fl=(3,2),kit={'dum':'X...x...X...x.x.','dumk':'X...x...X...x...','tek':'..xo..xo..xo..xx','stick':'o.x.o.x.o.x.o.xo','sn':'..X...X...X...Xo','tamb':'x.o.x.o.x.o.x.o.'},
 order=[('a', 'tr', 1), ('b', 'tr', 1), ('c', 'cl', 0), ('a', 'tr', 1), ('c', 'sx', 0, 0, 1), ('b', 'tr', 1, 2), ('a', 'tr', 1, 2)]),
}
NOTE=[('C',0),('C#',1),('Db',1),('D',2),('Eb',3),('E',4),('F',5),('F#',6),('G',7),('Ab',8),('A',9),('Bb',10),('B',11)]
def chord(c,low,up=0):
    """Its bass note, the fifth under or over it, and three voices in the middle."""
    m=c.endswith('m'); r=(dict(NOTE)[c[:-1] if m else c]+up)%12; b=r+24
    while b<low-7 or b<31: b+=12
    while b>43: b-=12
    v=sorted((r+x-54)%12+54 for x in (0,3 if m else 4,7)); return b,b+7 if b+7<=43 else b-5,v
def players():
    P=dict(TR=Inst(tj('trumpet',57,77)),FL=Inst(vs('Tenor Trombone',3,57),lambda a:filt(a,140)),TB=Inst(vs('Tenor Trombone',3),lambda a:filt(a,70)),TU=Inst(vs('Tuba',3),lambda a:bell(bell(filt(a,34),90,2,.8),700,5,.7)))
    P.update(CL=Inst(tj('clarinet',50,88)),SX=Inst(tj('saxophone',49,81),lambda a:filt(a,100)),HN=Inst(vs('F Horn',3,40,66),lambda a:filt(a,90)),HM=Inst(tj('harmonium',45,74),lambda a:filt(a,130))); return P
def drums():
    bd=lambda n,o:[hit(f,n,lo=35,hi=5000,out=o) for f in sorted(glob.glob(band.VS+'2/package/VSCO-2-CE/VSCO 1 Percussion/drums/bass/bdrum_f*'))]
    return {'dum':(bd(.5,.3),.95,0),'dumk':([hit('tom-floor',.35,.9,hi=6000,out=.2)],.5,.02),'kick':([hit('kick-punch',.3)],1.1,0),'doum':([hit('tom-floor',.3,1.3,out=.2)],.4,.15),
     'tek':([hit('darbuka-hit',.18,r) for r in(1,1.03,.97)],.34,.15),'dar':([hit('darbuka-hit',.2,r) for r in(1,1.04,.96)],.34,.2),'stick':([hit('snare-tight',.14,1.25,lo=300,out=.08),hit('rim-click',.1,1.1)],.24,.1),
     'sn':([hit('snare-tight',.25,.98),hit('snare-tight',.25,1.02)],.40,-.1),'tamb':([hit('tambourine-hit',.22,lo=1500)],.16,-.4),'hat':([hit('hat-open',.16,out=.08)],.2,-.2),
     'clap':([hit('clap-group',.35),hit('clap-hands',.2)],.48,.0),'cr':([hit('crash-bright',2.6,out=1.)],.33,-.25)}
LOWKIT=('dumk','tek','stick','tamb','dar','doum','dum')
db=lambda x:np.sqrt((x**2).mean())
both=lambda f,x:np.stack([f(x[:,0]),f(x[:,1])],1)
def song(name):
    s=SONGS[name]; beat=s['k']=='beat'; S=s.get('s',16); BPM=s['bpm']; six=15/BPM; bar=S*six; D=drums(); P=players(); H=scale(s['root'],s['sc']); up=lambda k:H(k,1); harm=lambda k:H(k,-2)
    od=[(tuple(x)+(0,0))[:5] for x in s['order']]; begin=[4]
    for x in od: begin.append(begin[-1]+len(s['c'+x[0]].split()))
    n=begin[-1]+1; T=n*bar+1.2; end=n-1; lows=s['i'][:2] and mid(s['i'][:2] if s['i'][1].isdigit() else s['i'][:3])<56
    add=lambda t,b:line(t,BPM,b*bar)[0]
    for q in ('a','b','c','ans','i'):
        for k,t in enumerate(s[q].split('|')): assert sum(float(w.split(':')[1].rstrip('^.mtv/\\')) for w in t.split())==S,(name,q,k)
    V=dict(tr=([P['TR'],P['FL'],P['TR']],[(-.25,1.),(-.1,.8),(-.4,.6)],0,(5.7,.17)),sx=([P['SX']],[(-.1,1.1),(.12,.6)],0,(5.6,.2)),cl=([P['CL']],[(-.15,1.15),(.1,.4)],0,(6.1,.2)),tb=([P['TB']],[(.15,1.1),(-.15,.7)],-12 if s['root']>=60 and name!='strut' else 0,(5.,.12)))
    top=np.zeros((int(T*SR)+SR,2)); ch=[('',0)]*4
    def under(m,b):
        """The second voice: a third below in the scale, but notes that last or end a phrase go to the chord."""
        o=[]
        for j,x in enumerate(m):
            c,sh=ch[min(len(ch)-1,int((x.t+.01)/bar))]; y=harm(x.m-sh)+sh; p=int(round((x.t%bar)/six))
            if c and (x.d>=2.9*six or x.stac and p%8 in(0,3,6) and x.v>1.1 or p%8==0):
                v=[q+12*k for q in chord(c,s['low'],sh)[2] for k in(-2,-1,0,1,2)]; v=[q for q in v if 3<=x.m-q<=9]; y=min(v,key=lambda q:abs(q-y)) if v else y
            o.append(Note(x.t,x.d,y,x.v*.95,x.slur,x.orn,x.stac))
        return o
    if lows: top+=section([P['TB'],P['SX']],[Note(x.t,x.d,x.m+12,x.v,x.slur,x.orn,x.stac) for x in add(s['i'],0)],T,[(.2,1.),(-.2,.8),(.4,.6)],3,vib=(5,.1),bright=1.5)
    if lows: low=[Note(x.t,x.d,x.m,x.v,x.slur,x.orn,x.stac) for x in add(s['i'],0)]
    else:
        intro=add(s['i'],0); top+=section(V['tr'][0],intro,T,V['tr'][1],1,up=up,bright=1.3); top+=section([P['FL'],P['TR']],under(intro,0),T,[(.25,.6),(.4,.45)],2,up=up,bright=1.2)
        low=[Note(x.t,x.d,x.m-24,1.05,False,x.orn.replace('t',''),x.stac) for x in intro if x.t<2*bar]+[Note((2+k/2)*bar,bar*.4,s['low']-(5 if k%2 else 0),1.0) for k in range(4)]
    figures=("A4:1^ ~Bb4:1 ~C5:1 ~D5:1 ~C5:1 ~Bb4:1","D5:1^ ~C5:1 ~Bb4:1 ~A4:1 ~G4:1 ~F4:1","E4:1^ ~F4:1 ~G4:1 ~A4:1 ~Bb4:1 ~C5:1","C5:2^ ~A4:1 ~Bb4:1 A4:2."); fl=s.get('fl',(1,0)); near=lambda k:H(k,0)
    for i,(q,who,two,sh,thin) in enumerate(od):
        b=begin[i]; ins,pl,oc,vib=V[who]; ch+=[(c,sh) for c in s['c'+q].split()]; mv=lambda t,b,o=0:[Note(x.t,x.d,x.m+sh+o,x.v,x.slur,x.orn,x.stac) for x in add(t,b)]; m=mv(s[q],b,oc)
        top+=section(ins,m,T,pl,10+i,up=lambda k,o=sh+oc:up(k-o)+o,vib=vib,bright=1.3)
        if two: top+=section([P['FL'],P['TR']],under(m,b),T,[(.25,.6),(.4,.45)],20+i,up=lambda k,o=sh:up(k-o)+o,bright=1.2)
        if q=='a':
            top+=section([P['TB'],P['SX']],mv(s['ans'],b),T,[(.35,.85),(.5,.55)],30+i,bright=1.4)
            if two and fl: r=[Note(x.t,x.d,near(x.m)+sh,x.v,x.slur,x.orn,x.stac) for k in(fl[0],fl[0]+4) for x in add('r:%d '%(S-6)+figures[fl[1]],b+k)]; top+=section([P['CL']],r,T,[(-.55,.45)],40+i,vib=(6.1,.2))
        elif q=='b' or two:
            top+=section([P['TB'],P['SX']],[Note(x.t,x.d,x.m-12,x.v,x.slur,x.orn.replace('t',''),x.stac) for x in m],T,[(.35,.8),(.5,.5)],30+i,up=up,bright=1.4)
            if q=='b' and i%2==0:
                o=[]
                for k,c in enumerate(s['cb'].split()): v=[x+12 for x in chord(c,40,sh)[2]]; o+=[Note((b+k)*bar,bar*.5,v[k%3],.9,k>0),Note((b+k+.5)*bar,bar*.5,v[(k+1)%3],.9,True)]      # the clarinet runs quietly over the chords
                top+=section([P['CL']],o,T,[(-.55,.42)],50+i,vib=(6.1,.2))
    where=lambda i:max(k for k in range(len(od)) if begin[k]<=i)
    bass=s.get('bass',BASS_BEAT if beat else BASS_BAND); pah=s.get('pah','..x...x...x...x.' if beat else '..x.x.x...x.x.x.'); off=[[],[],[]]
    for i in range(4,end):
        r,f,v=chord(ch[i][0],s['low'],ch[i][1]); w=where(i); stop=beat and w%2==1 and i+1==begin[w+1]; thin=od[w][4] and i-begin[w]<4
        for p,q in enumerate(bass):
            if q=='.' or stop and p>S//2-1 or thin and p: continue
            d=1
            while p+d<S and bass[p+d]=='.' and d<3 or thin and d<S-2: d+=1
            low.append(Note(i*bar+p*six,d*six,r if q in'r2' or q=='5' and p==S-2 and i%2 else f,1.12 if p==0 else 1.05 if p%8==0 else .9))
        for p,q in enumerate(pah):
            if q=='x':
                for k in(0,1,2): off[k].append(Note(i*bar+p*six,1.55*six,v[k],1.1 if p%8==6 else .92))
    low.append(Note(end*bar,4*six,chord(s['ca'].split()[-1],s['low'],od[-1][3])[0],1.2)); base=section([P['TU']],low,T,[(.05,1.),(-.08,.5)],5,vib=(5,.03),bright=1.25,human=.004); ps=0
    for k,(pan,g) in enumerate(((.45,.8),(.3,.85),(.6,.7))):
        ps=ps+section([P['TB'],P['TB'] if beat else P['HN']],off[k],T,[(pan,g),(pan-.15,g*.6)],6+k,vib=(5,0),human=.005,bright=1.6)
        if beat: ps=ps+section([P['HM']],off[k],T,[(-pan,.5*g)],17+k,vib=(5,0),human=.003,bright=1.6)
    for k,m in enumerate(chord(s['ca'].split()[-1],s['low'],od[-1][3])[2]+[od[-1][3]+s['root']+(12 if s['root']<62 else 0)]): top+=section([P['TR'] if k>2 else P['TB']],[Note(end*bar,3.6*six,m,1.2,False,'/')],T,[(-.3+.15*k,.6)],60+k)
    g=s.get('kit',PARTY if beat else WED); dl=np.zeros_like(top); dt=np.zeros_like(top); pt=lambda x:(x+'.'*S)[:S]
    dl+=kit({k:v for k,v in g.items() if k in LOWKIT},D,BPM,(end-4)*S/16,4*bar,T,1)
    dl+=kit({k:v for k,v in g.items() if k in('tek','stick','tamb','dar')},D,BPM,4*S/16,0,T,9)
    for i in range(len(od)):
        t=4 if od[i][4] else 0; big={k:v for k,v in g.items() if k not in LOWKIT}
        if t: dt+=kit({'clap':('....X.......X...' if S==16 else '....X.....X...')},D,BPM,t*S/16,begin[i]*bar,T,90+i)
        dt+=kit(big,D,BPM,(begin[i+1]-begin[i]-t)*S/16,(begin[i]+t)*bar,T,100+i)
    if beat: dt+=kit({'kick':g['kick'],'clap':g['clap'],'dar':g['dar']},D,BPM,2,0,T,3)+kit({'kick':g['kick'],'clap':g['clap'],'dar':g['dar']},D,BPM,2,2*bar,T,4)
    else:
        w=add(s['i'],0); hits=lambda b:''.join('X' if any(abs(x.t-(b*bar+p*six))<.01 and x.v>1.1 for x in w) else '.' for p in range(S))
        for b in(0,1): h=hits(b); dt+=kit({'dum':h,'dumk':h,'sn':h},D,BPM,1,b*bar,T,5+b) if S==16 else 0
        q='X...'*8; dt+=kit({'dum':pt(q),'dumk':pt(q),'sn':pt('o.o.x.x.oxoxxxxX')},D,BPM,S/16,2*bar,T,7)+kit({'dum':pt('X'),'sn':pt('xxxxxxxxxxxxXX')},D,BPM,S/16,3*bar,T,8)
    for i,b in enumerate(begin):
        dt+=kit({'cr':pt('X') if i==len(od) or i%2==0 and not od[i][4] or od[i][0]=='b' else pt(''),'dum':pt('X'),'dumk':pt('X') if not beat else pt('')},D,BPM,S/16,b*bar,T,40+i)
        if i: dt+=kit({'sn':'.'*(S-8)+('xoxxxxXX','X..X..X.','xxXoxxXX')[i%3]},D,BPM,S/16,(b-1)*bar,T,60+i)
    dt+=kit({'sn':pt('X'),'kick':pt('X') if beat else pt('')},D,BPM,S/16,end*bar,T,80)
    trs=both(lambda x:exc(shelf(x,1200,6),g=.3),top); ps=both(lambda x:shelf(x,1200,8),ps); base=both(lambda x:shelf(drive(x,2),500,5),base); dl,dt=(both(lambda x:shelf(x,2500,7),x) for x in(dl,dt))
    d=db(dl+dt); dl,dt=dl/d*.10,dt/d*.10; trs,base,ps=trs/db(trs)*.135,base/db(base)*.062,ps/db(ps)*.046
    if beat: t=np.arange(len(trs))/SR; p=(1-.3*np.exp(-((t%(4*six))/.09)))[:,None]; base,ps=base*p,ps*p
    ir=room(.62 if beat else .75); base,ps,dt,dl=base*.85,ps*1.5,dt*.74+dl*.3,dl*.42     # drums any louder and the brass drowns, which is what makes a mix sound cheap
    L=base+ps+dl; U=trs+dt; L,U=L+wet(ps*.5+dl*.4+base*.15,ir),U+wet(trs*.5+dt*.24,ir)
    return finish(L,U,T)+(BPM*4,S)
def finish(L,U,T,loud=-14.5):
    """The same levelling for both layers, worked out on their sum."""
    L,U=(both(lambda x:filt(x,32),x)[:int(T*SR)] for x in(L,U)); m=L+U; k=.17/db(m); g=glue(np.ones_like(m)*0+m*k,-17,2.2); q=np.where(np.abs(m).max(1)>1e-5,(np.abs(g).max(1))/(np.abs(m*k).max(1)+1e-9),1.); q=uniform_filter1d(q,96)[:,None]*k
    f=np.ones(len(m)); f[-int(.5*SR):]=np.linspace(1,0,int(.5*SR)); L,U=L*q*f[:,None],U*q*f[:,None]; x=wav('/tmp/_%d.wav'%os.getpid(),L+U)
    o=subprocess.run(['ffmpeg','-hide_banner','-i',x,'-af','ebur128','-f','null','-'],capture_output=True,text=True).stderr; i=float(o.rsplit('I:',1)[1].split()[0]); os.remove(x); k=10**((loud-i)/20); return L*k,U*k
def wav(f,x):
    w=wave.open(f,'wb'); w.setnchannels(2); w.setsampwidth(2); w.setframerate(SR); w.writeframes((np.clip(x,-1,1)*32767).astype('<i2').tobytes()); w.close(); return f
def tunnel():
    """Under the mountain: a low drone, far horns, a lonely clarinet, and a drum like a heart."""
    P=players(); D=drums(); BPM=66; bar=16*15/BPM; T=12*bar+3; ch=[(38,(50,57,62)),(38,(50,57,65)),(34,(50,58,65)),(33,(49,57,64))]*3; H=scale(62,HIJ); up=lambda k:H(k,1)
    lo=[Note(i*bar,bar*1.0,c[0],.82,i%4>0) for i,c in enumerate(ch)]; L=section([P['TU'],P['HN']],lo,T,[(-.2,.8),(.2,.7)],1,vib=(4.6,.04),bright=.5)
    for k in(0,1,2): L+=section([P['HN']],[Note(i*bar+.02*k,bar,c[1][k],.8,i%4>0) for i,c in enumerate(ch)],T,[(-.4+.4*k,.5)],3+k,vib=(4.8,.06),bright=.6)
    m=line("""r:16|r:16|D4:6v ~Eb4:2 ~D4:8v|r:4 C#4:4 ~E4:8v|r:16|A4:6v ~G4:2 ~F4:4 ~E4:4|D4:12v r:4|r:4 E4:4 ~C#4:8v|r:16|F4:6v ~E4:2 ~D4:8v|r:4 D4:4 ~F4:4 ~D4:4|C#4:14v r:2""",BPM)[0]; U=section([P['CL']],m,T,[(.25,1.)],9,up=up,vib=(5.2,.2),bright=.7)
    d=kit({'dumk':'X..x............ X..o............'},D,BPM,12,0,T,1); L,U,d=both(lambda x:filt(x,None,1800,1),L)/db(L)*.07,U/db(U)*.05,both(lambda x:filt(x,None,500,1),d)/db(d)*.05
    ir=room(2.6,hi=3000); return finish(L+d+wet(L*.8+d,ir),U*.7+wet(U*1.3,ir),T,-22)+(BPM*4,16)
AIR="G4:2 G4:1 C5:2 ~B4:1 ~A4:2 G4:2 E4:1 G4:3 F4:2 F4:1 ~A4:2 G4:1 ~F4:2 ~E4:2 D4:1 ~C4:4 r:2"
def solo(who):
    """Somebody on the bus plays or hums by themselves: the old song that everybody knows."""
    P=players(); BPM=15/.27/4*4; T=30*.27+1.2; n=[Note(x.t,x.d,x.m+(2 if who!='hum' else -3),x.v,x.slur,'v' if x.d>.5 else '',False) for x in line(AIR,BPM)[0]]
    x=section([P[dict(trumpet='FL',squeeze='HM',hum='HN')[who]]],n,T,[(0,1.)] if who!='squeeze' else [(-.1,1.),(.1,.7)],4,vib=(5.3,.16),bright=dict(trumpet=1.2,squeeze=1.4,hum=.35)[who]); x=both(lambda a:shelf(a,1200,5 if who!='hum' else -4),x); x=x/db(x)*.1
    L=x+.5*wet(x,room(.7)); return finish(L,L*0,T,-19)+(int(BPM*4),16)
ALL=list(SONGS)+['tunnel','trumpet','squeeze','hum']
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
    name,work=a; set_up(sys.argv[1],sys.argv[2],sys.argv[3],work+'/keep'); L,U,six,S=tunnel() if name=='tunnel' else song(name) if name in SONGS else solo(name); wav('%s/%s.wav'%(work,name),L+U); wav('%s/%s-low.wav'%(work,name),L)
    skip,p=packets(L,work+'/'+name+'_l','64k'); _,q=packets(U,work+'/'+name+'_t','88k' if name in SONGS else '56k'); assert skip==312
    with open('%s/%s.song'%(work,name),'wb') as f:
        bl,bt=(b''.join(struct.pack('<H',len(x))+x for x in y) for y in(p,q)); f.write(struct.pack('<12s7i',name.encode(),six,S,len(L),len(bl),len(p),len(bt),len(q))+bl+bt)
    return '%s %.0f s %.2f MB'%(name,len(L)/SR,(len(bl)+len(bt))/1e6)
if __name__=='__main__':
    work=sys.argv[4]; os.makedirs(work,exist_ok=True); set_up(sys.argv[1],sys.argv[2],sys.argv[3],work+'/keep'); players(); want=sys.argv[5:] or ALL
    with ProcessPoolExecutor(4) as e:
        for r in e.map(record,[(n,work) for n in want]): print(r,flush=True)
    b=[open('%s/%s.song'%(work,n),'rb').read() for n in ALL]; open(os.path.join(os.path.dirname(os.path.abspath(__file__)),'../assets/songs.bin'),'wb').write(struct.pack('<i',len(b))+b''.join(b)); print(sum(map(len,b)),'bytes')
