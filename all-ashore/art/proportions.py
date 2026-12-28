"""Measures the people in assets/people.bin: how many heads tall, shoulders against head and hair. A grown-up is about 7 heads tall with shoulders 2.5 to 3.3 heads wide in a coat: proportions.py assets/people.bin"""
import struct,numpy as np,sys
b=open(sys.argv[1],'rb').read();n=struct.unpack('>H',b[:2])[0];o=6
print('name height heads(chin-crown) headW hairW shoulderW(clothes) jointW shoulder/hair shoulder/head neck(chin to shoulder line)')
for _ in range(n):
    nm=b[o:o+12].strip().decode();nv,nt,nd,side=struct.unpack('>4H',b[o+12:o+20]);J=np.frombuffer(b,'>f4',78,o+20).reshape(-1,3);q=o+20+312
    p=np.frombuffer(b,'>i2',nv*3,q).reshape(-1,3)/12000;q+=nv*9;s=np.frombuffer(b,'u1',nv,q);q+=nv;bi=np.frombuffer(b,'u1',nv*4,q).reshape(-1,4)
    sk=p[:nd];sk=sk[s[:nd]==0];H=J[4];f=sk[(sk[:,1]>H[1]-.12)];front=f[(np.abs(f[:,0])<.02)&(f[:,2]>H[2]+.04)];chin=front[:,1].min()
    hair=p[(s==2)&(bi[:,0]==4)];hw=np.ptp(hair[:,0]) if len(hair) else np.ptp(f[:,0]);crown=max(p[(bi[:,0]==4)&(s!=9)][:,1].max(),0)
    top=p[(s==3)|(s==6)];y=J[6][1];t=top[(np.abs(top[:,1]-y+.03)<.05)];sw=np.ptp(t[:,0]);face=np.ptp(f[(f[:,1]>H[1])&(f[:,1]<H[1]+.06)][:,0])
    print('%-10s %.2f  %.1f  %.3f %.3f %.3f %.3f  %.2f  %.2f  %.3f'%(nm,crown,crown/(crown-chin),face,hw,sw,2*abs(J[6][0]),sw/hw,sw/face,chin-y))
    o+=20+312+nv*22+nd*36+nt*6+side*side
