from PIL import Image; import numpy as np
out=[]
for i in range(6):
    im=np.array(Image.open(f'assets/place{i}.png')).astype(float)/255; land=np.array(Image.open(f'assets/land{i}.jpg')).astype(float)/255
    sky=np.array(Image.open(f'assets/sky{i}.jpg').resize((1200,2400))).astype(float)/255
    o=sky[:620].copy()
    q=[land[:512,:512],land[:512,512:],land[512:,:512]]
    for l,off in ((0,120),(1,60),(2,0)):
        s=im[l*360:l*360+360]; y=620-360-off
        t=np.tile(q[l],(1,3,1))[:360,:1200]
        t2=np.tile(q[(l+1)%3 if l<2 else 1],(1,3,1))[:360,:1200]
        g,b,a,r=s[...,1:2],s[...,2:3],s[...,3:4],s[...,0:1]*2
        c=t*(1-b)+t2*b if l!=2 else t*(1-b)+t2*b; c=(c*(1-g)+np.array([.96,.92,.83])*g)*r
        o[y:y+360]=o[y:y+360]*(1-a)+c*a
    out.append(o)
W=np.concatenate([np.concatenate(out[k:k+2],1) for k in (0,2,4)],0)
Image.fromarray((W.clip(0,1)*255).astype('uint8')).resize((1600,1240)).save('build/art/places_view.png')
