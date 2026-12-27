"""Records the voices of the story into assets/voices.bin: voices.py <file from ashore.game.Script> <kokoro-v1.0.onnx> <voices-v1.0.bin> <folder for work files> [part/parts].
The voices are made by Kokoro 82M (Apache 2.0), run on this computer; no real person speaks. Needs kokoro-onnx, numpy, scipy, ffmpeg with libopus. With 0/2 and 1/2 two of these can
share the work; without a part everything missing is made and the file is put together.
voices.bin: count; for each line the hash of "who|words" as Java counts it, samples at 48 kHz, bytes; then the lines in the same order, each packet with its length (2 bytes)
before it: Opus, mono, 20 ms a packet, the first 312 samples not to be played. All numbers little-endian."""
import sys,os,re,struct,subprocess,wave
import numpy as np
from scipy.signal import resample_poly,butter,sosfilt
from fractions import Fraction
HERE=os.path.dirname(os.path.abspath(__file__)); SR=48000
# who: voice, how fast, how much higher than the voice is by itself
CAST={'Nell':('bf_emma',1.0,1.07),'Bo':('bf_lily',1.0,1.24),'Captain':('bm_george',.94,.95),'Cook':('bm_fable',1.06,1.0),'Warden':('bm_lewis',.95,.93),'Diver':('am_onyx',.95,.95),'Stoker':('af_kore',1.0,.93),'Net mender':('bf_isabella',.93,.93),
 'Bell girl':('af_sky',.98,1.2),'Fiddler':('am_puck',1.0,1.0),'Sailmaker':('bm_daniel',.95,1.0),'Keeper':('am_michael',.92,.92),'Woman':('af_sarah',1.0,1.0),'Voices':('af_nicole',1.0,1.05)}
OTHERS=['af_bella','am_fenrir','bf_alice','am_echo']
def lines(script):
    L=[tuple(l.rstrip('\n').split('\t')) for l in open(script,encoding='utf-8')]; a=open(HERE+'/../core/src/ashore/game/App.java',encoding='utf-8').read()
    for m in re.finditer(r'say\((CAPT|"Nell"), ([^;]*?), [\d.]+f?\)',a):
        for q in re.findall(r'"([^"]{6,})"',m[2]): L.append(('Captain' if m[1]=='CAPT' else 'Nell',q))
    for n in('LET','WHY'): L+=[('Captain',q) for q in re.findall(r'"([^"]+)"',re.search(r' %s = \{(.*?)\};'%n,a)[1])]
    L+=[('Nell',q) for q in re.findall(r'"([^"]{4,})"',re.search(r'String changes\(.*',a)[0]) if q[-1] in '.!']; o=[]; [o.append(x) for x in L if x not in o and not x[1].startswith(' ')]; return o
def key(t):
    h=0
    for c in t: h=(h*31+ord(c))&0xffffffff
    return h-(1<<32) if h>>31 else h
def file(work,l): return '%s/%d'%(work,key(l[0]+'|'+l[1]))
def turn(x,p): f=Fraction(1/p).limit_denominator(60); return resample_poly(x,f.numerator,f.denominator)
def trim(x):
    e=np.sqrt(np.convolve(x**2,np.ones(480)/480,'same')); on=np.where(e>.012*max(1e-6,np.abs(x).max()))[0]; return x[max(0,on[0]-720):min(len(x),on[-1]+2400)]
def record(k,l,work):
    who,words=l; say=words.replace('Halcyon','Hal-see-on')
    cast=[CAST.get(who,('af_nova',1.,1.))]
    if who in('Voices','Six people','Nine people','Eight people'): cast=[(v,1.02,1+.04*i) for i,v in enumerate(OTHERS)]
    if words.startswith('Nell! There you are! Come here to me'): cast=[('bm_george',.8,.8),('bm_george',.8,1.02)]
    out=np.zeros(1)
    for i,(v,sp,p) in enumerate(cast):
        x,_=k.create(say,voice=v,speed=sp/p,lang='en-gb' if v[0]=='b' else 'en-us'); x=trim(resample_poly(turn(np.asarray(x,float),p),2,1)); x=np.pad(x,(i*1700,0)); n=max(len(x),len(out)); out=np.pad(out,(0,n-len(out)))+np.pad(x,(0,n-len(x)))/len(cast)
    x=sosfilt(butter(2,90,'hp',fs=SR,output='sos'),out); e=np.abs(x); lv=np.sqrt(np.mean(x[e>.05*e.max()]**2)); x=x*.13/lv; x=np.tanh(x*1.05)/1.05*.95; n=240; x[:n]*=np.linspace(0,1,n); x[-n*4:]*=np.linspace(1,0,n*4)
    f=file(work,l); w=wave.open(f+'.wav','wb'); w.setnchannels(1); w.setsampwidth(2); w.setframerate(SR); w.writeframes((np.clip(x,-1,1)*32767).astype('<i2').tobytes()); w.close()
def packets(f):
    subprocess.run(['ffmpeg','-v','error','-y','-i',f+'.wav','-c:a','libopus','-b:a','24k','-application','voip','-frame_duration','20',f+'.opus'],check=True); b=open(f+'.opus','rb').read(); o=[]; part=b''; i=0
    while i<len(b):
        n=b[i+26]; seg=b[i+27:i+27+n]; i+=27+n
        for z in seg:
            part+=b[i:i+z]; i+=z
            if z<255: o.append(part); part=b''
    assert o[0][:8]==b'OpusHead' and struct.unpack('<H',o[0][10:12])[0]==312; return b''.join(struct.pack('<H',len(x))+x for x in o[2:])
def crew(k,work):
    """The shouts in the songs."""
    for i,(v,p) in enumerate([('bm_george',.95),('am_fenrir',1.),('bf_alice',1.),('af_bella',1.05),('bf_lily',1.25),('am_puck',1.)]):
        x,_=k.create('Hey!',voice=v,speed=1/p,lang='en-gb' if v[0]=='b' else 'en-us'); x=trim(resample_poly(turn(np.asarray(x,float),p),2,1)); w=wave.open('%s/hey%d.wav'%(work,i),'wb'); w.setnchannels(1); w.setsampwidth(2); w.setframerate(SR); w.writeframes((x/np.abs(x).max()*30000).astype('<i2').tobytes()); w.close()
if __name__=='__main__':
    script,model,voices,work=sys.argv[1:5]; os.makedirs(work,exist_ok=True); L=lines(script); part=sys.argv[5] if len(sys.argv)>5 else None; a,b=map(int,part.split('/')) if part else (0,1); todo=[l for i,l in enumerate(L) if i%b==a and not os.path.exists(file(work,l)+'.wav')]
    if todo:
        import onnxruntime as rt; from kokoro_onnx import Kokoro; o=rt.SessionOptions(); o.intra_op_num_threads=2; k=Kokoro.from_session(rt.InferenceSession(model,o),voices)
        if a==0: crew(k,work)
        for l in todo: record(k,l,work)
    print(len(L),'lines',len(todo),'made')
    if not part:
        assert len(set(key(w+'|'+t) for w,t in L))==len(L); head=b''; body=b''; secs=0
        for l in L:
            f=file(work,l); q=packets(f); n=wave.open(f+'.wav').getnframes(); head+=struct.pack('<iii',key(l[0]+'|'+l[1]),n,len(q)); body+=q; secs+=n/SR
        open(HERE+'/../assets/voices.bin','wb').write(struct.pack('<i',len(L))+head+body); print('%.0f s, %.2f MB'%(secs,len(head+body)/1e6))
