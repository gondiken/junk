import sys
from PIL import Image; import numpy as np
im=np.array(Image.open('assets/cuts.png')).astype(float)/255
r,g,b,a=[im[...,i] for i in range(4)]
base=np.array([.78,.3,.22]);sec=np.array([.93,.66,.25]);cr=np.array([.97,.93,.84])
c=base*(1-b[...,None])+sec*b[...,None]; c=c*(1-g[...,None])+cr*g[...,None]; c=c*(r*2)[...,None]
o=np.array([.6,.72,.72])*(1-a[...,None])+c*a[...,None]
o=Image.fromarray((o.clip(0,1)*255).astype('uint8')); o.save('build/art/cuts_full.png'); o.resize((1500,1500*o.height//o.width)).save('build/art/cuts_view.png')
