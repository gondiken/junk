import numpy as np,cv2
def render(S,lights,W,H,ppu,amb=.035,seed=1,eye=(0,0,9),out='/tmp/t/a.png',crop=None,holes=()):
    rng=np.random.default_rng(seed); n=len(S); ss=2; k=ppu*ss
    img=np.zeros((int(H*k),int(W*k),3),np.float32)
    mort=np.zeros_like(img[:,:,0])
    yy,xx=np.mgrid[0:img.shape[0]:8,0:img.shape[1]:8]; X=xx/k; Y=H-yy/k; L=np.zeros(X.shape+(3,),np.float32)+amb
    for (lx,ly,lz,I,c) in lights:
        d2=(X-lx)**2+(Y-ly)**2+lz*lz; L+=(I/d2/(1+d2*.02))[...,None]*np.array(c)
    img[:]=cv2.resize(L*np.array([.10,.085,.08]),(img.shape[1],img.shape[0]))
    for (M,lines,o0,pk,fx,fy,fl,sc) in holes:
        # bare plaster with trowel marks, and the painter's red lines
        sx=-1 if fl else 1
        A=np.float32([[sx*sc*k/pk,0,(fx+sx*o0[0]*sc)*k],[0,sc*k/pk,(H-fy-o0[1]*sc)*k]])
        m=cv2.warpAffine(M.astype(np.float32),A,(img.shape[1],img.shape[0]),flags=cv2.INTER_LINEAR)
        nz=cv2.GaussianBlur(rng.normal(0,1,m.shape).astype(np.float32),(0,0),14,sigmaY=5); nz/=nz.std(); n2=cv2.GaussianBlur(rng.normal(0,1,m.shape).astype(np.float32),(0,0),1.2); n2/=n2.std()
        ed=cv2.GaussianBlur(m,(0,0),6)
        base=np.array([.62,.56,.47])*(1+.10*nz+.05*n2)[...,None]*np.clip((ed-.45)*2.6,.25,1)[...,None]
        ln=np.zeros_like(m)
        for q in lines:
            q=np.c_[(fx+sx*q[:,0]*sc)*k,(H-fy-q[:,1]*sc)*k]; w=.042*k*sc
            for i in range(len(q)-1): cv2.line(ln,tuple(int(v*8) for v in q[i]),tuple(int(v*8) for v in q[i+1]),1.,max(1,int(w*(.65+.5*abs(np.sin(i*.35))))),cv2.LINE_AA,3)
        ln*=np.clip(.8+.25*n2,.3,1); base=base*(1-ln[...,None])+np.array([.36,.06,.035])*ln[...,None]
        LL=cv2.resize(L,(img.shape[1],img.shape[0])); img[:]=img*(1-m[...,None])+base*LL*m[...,None]
    x,y,a,w,h=S[:,:5].T; col=(S[:,5:8]/255)**2.2; mat=S[:,8]
    tilt=np.where(mat==1,.16,.07)[:,None]*rng.normal(0,1,(n,2)); N=np.c_[tilt,np.ones(n)]; N/=np.linalg.norm(N,axis=1)[:,None]
    P=np.c_[x,y,np.zeros(n)]; V=np.array([W/2,H/2,14.])-P; V/=np.linalg.norm(V,axis=1)[:,None]
    o=col*amb*np.where(mat==1,1.3,1)[:,None]
    for (lx,ly,lz,I,c) in lights:
        D=np.array([lx,ly,lz])-P; d2=(D**2).sum(1); D/=np.sqrt(d2)[:,None]; att=I/d2/(1+d2*.02)
        dif=np.clip((N*D).sum(1),0,1); Hh=D+V; Hh/=np.linalg.norm(Hh,axis=1)[:,None]; sp=np.clip((N*Hh).sum(1),0,1)
        g=mat==1; c=np.array(c)
        o+=(att*np.where(g,.45*dif,dif+.15))[:,None]*col*c
        o+=(att**.6*np.where(g,2.6*sp**60,.25*sp**120))[:,None]*np.where(g[:,None],col**.7,1)*c
    o[mat==4]=(col[mat==4]*2.2)
    o=o**1
    j=rng.normal(0,.045,(n,8)); gap=.90
    for i in range(n):
        ca,sa=np.cos(a[i]),np.sin(a[i]); q=[]
        for m,(u,v) in enumerate(((-1,-1),(1,-1),(1,1),(-1,1))):
            uu=u*w[i]*.5*gap+j[i,2*m]*w[i]; vv=v*h[i]*.5*gap+j[i,2*m+1]*h[i]
            q.append(((x[i]+uu*ca-vv*sa)*k*16,(H-(y[i]+uu*sa+vv*ca))*k*16))
        cv2.fillConvexPoly(img,np.round(q).astype(np.int32),tuple(map(float,o[i])),cv2.LINE_8,4)
    glow=cv2.GaussianBlur(cv2.resize(np.clip(img-.5,0,4),None,fx=.125,fy=.125,interpolation=cv2.INTER_AREA),(0,0),9)
    img+=cv2.resize(glow,(img.shape[1],img.shape[0]))*.5
    img=1-np.exp(-img*1.7)
    img=cv2.resize(np.clip(img,0,1)**(1/2.2),None,fx=1/ss,fy=1/ss,interpolation=cv2.INTER_AREA)
    cv2.imwrite(out,(img[:,:,::-1]*255).astype(np.uint8))
if __name__=='__main__':
    S=np.load('/tmp/t/s.npy'); L=[(5.4,10.0,1.6,9,(1,.78,.46)),(1.6,16.6,1.2,1.2,(1,.7,.4))]
    import pickle; render(S,L,9,18,90,holes=pickle.load(open('/tmp/t/h.pkl','rb')))
