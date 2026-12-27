"""Makes the icon: Nell's face as the game paints it, torn across by the red frame of a big blow. icon.py <start of the names of the three pictures from ashore.game.Portrait> <android/res> <folder for the 512 picture>.
Needs numpy and opencv."""
import sys,cv2,numpy as np
a,res,out=sys.argv[1:4]; WAVE=float(sys.argv[7]); P={k:cv2.imread('%s%d.png'%(a,k)).astype(np.float32) for k in(0,1,3)}; N=P[0].shape[0]; r=np.random.default_rng(12)
def strokes(edge,n,wide,seed,amp):
    """What lies right of a torn edge: broad dry horizontal strokes that end raggedly."""
    q=np.random.default_rng(seed); m=np.zeros((N,N),np.float32)
    for i in range(n):
        y=(i+.5)/n*N+q.normal(0,3); x=edge(y/N)*N+q.normal(0,amp)*N; h=wide*N*q.uniform(.8,1.3); s=q.uniform(-.10,-.02)
        for k in range(int(h)):
            v=k/h-.5; x0=x+abs(q.normal(0,.010))*N+.035*N*(4*v*v); yy=y+(v*h); cv2.line(m,(int(x0),int(yy-s*x0+s*N*.5)),(N+50,int(yy-s*(N+50)+s*N*.5)),1.,2)
    return m[...,None]
edge=lambda v:.645-.16*v+.02*np.sin(v*9)
R=strokes(edge,15,.095,5,.028); W=strokes(lambda v:edge(v)-.004,15,.088,5,.028)
c=P[0].copy(); hsv=cv2.cvtColor(np.clip(c,0,255).astype(np.uint8),cv2.COLOR_BGR2HSV).astype(np.float32); hsv[...,2]=255*(hsv[...,2]/255)**.68; hsv[...,1]=np.clip(hsv[...,1]*1.12,0,255); c=cv2.cvtColor(np.clip(hsv,0,255).astype(np.uint8),cv2.COLOR_HSV2BGR).astype(np.float32)
im=c*(1-W)+np.float32([210,233,243])*W; im=im*(1-R)+P[1]*R
for y0,h,dx in((.235,.034,.06),(.485,.024,-.05),(.655,.034,.06)): # slices that have jumped aside
    i,j=int(y0*N),int((y0+h)*N); im[i:j]=np.roll(im[i:j],int(dx*N),1)
# the sea runs through her as it runs through the name of the game
u=np.arange(N)/N; wave=N*(WAVE+.018*np.sin(u*11+.6)+.010*np.sin(u*25)); yy=np.arange(N)[:,None]; under=(yy>wave[None])[...,None].astype(np.float32); l=(im@np.float32([.114,.587,.299])/255)[...,None]; ink,teal,foam=(np.float32(c[::-1]) for c in((13,40,66),(28,190,186),(243,233,210)))
wet=np.where(l<.5,ink+(teal-ink)*np.clip(l*2,0,1),teal+(foam-teal)*np.clip(l*2-1,0,1)); im=im*(1-under)+wet*under
for k,(col,w) in enumerate((((28,16,13),.034),((210,233,243),.022),((186,224,53),.007))):
    for x in range(0,N,3): cv2.circle(im,(x,int(wave[x]+(0 if k<2 else .026*N)+r.normal(0,.0012)*N)),int(w*N/2*(.8+.35*np.sin(x*.013+k))),col,-1)
im=np.clip(im,0,255).astype(np.uint8)
z=1.0; cx,cy=float(sys.argv[4])*N,float(sys.argv[5])*N; half=float(sys.argv[6])*N/2; M=np.float32([[864/(2*half),0,432-cx*864/(2*half)],[0,864/(2*half),432-cy*864/(2*half)]]); full=cv2.warpAffine(im,M,(864,864),flags=cv2.INTER_AREA,borderMode=cv2.BORDER_REFLECT)
def rounded(p,rad):
    n=p.shape[0]; m=np.zeros((n*4,n*4),np.uint8); k=int(rad*4); cv2.rectangle(m,(k,0),(n*4-k,n*4),255,-1); cv2.rectangle(m,(0,k),(n*4,n*4-k),255,-1)
    for x in(k,n*4-k):
        for y in(k,n*4-k): cv2.circle(m,(x,y),k,255,-1)
    return np.dstack([p,cv2.resize(m,(n,n),interpolation=cv2.INTER_AREA)])
mid=full[144:720,144:720]; cv2.imwrite(out+'/icon-512.png',cv2.resize(mid,(512,512),interpolation=cv2.INTER_AREA))
for d,s in(('mdpi',48),('hdpi',72),('xhdpi',96),('xxhdpi',144),('xxxhdpi',192)):
    cv2.imwrite('%s/mipmap-%s/icon.png'%(res,d),rounded(cv2.resize(mid,(s,s),interpolation=cv2.INTER_AREA),s*.22)); cv2.imwrite('%s/mipmap-%s/icon_back.png'%(res,d),cv2.resize(full,(s*9//4,)*2,interpolation=cv2.INTER_AREA))
