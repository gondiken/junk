package farpost.gfx;

/**
 * Everything is dry pigment on a pale floor. Colours are laid on, never lit: the side towards the light is a thinner, paler
 * dusting and the other side a denser one, with grains instead of a smooth change between them. Far things are laid on thinly,
 * so the floor shows through. All of it is drawn into one picture first; FINAL then lets every edge crumble by a grain or two.
 */
final class Shaders {
    private Shaders() {}
    private static final String V = "#version 300 es\nprecision highp float;\n";
    private static final String F = "#version 300 es\nprecision highp float;\nprecision highp sampler2DShadow;\nout vec4 o;\n";

    /** grain(u): x single grains and y clumps, both about -1..1, for a point u on a surface in metres; always about the same size on the screen. */
    private static final String PIGMENT =
        "uniform sampler2D uTex; uniform vec3 uPaper,uSun,uEye; uniform float uDark,uHaze;\n"
        + "vec2 grain(vec2 u){ float w=max(length(dFdx(u)),length(dFdy(u)))*300.; float l=log2(max(w,1e-7)),f=floor(l),k=l-f,s=exp2(-f); vec4 a=textureLod(uTex,u*s,0.),b=textureLod(uTex,u*s*.5,0.); return vec2((mix(a.a,b.a,k)-.5)*4.7/sqrt(k*k+(1.-k)*(1.-k)),(textureLod(uTex,u*s*.36,0.).b*(1.-k)+textureLod(uTex,u*s*.18,0.).b*k-.5)*4.); }\n"
        // The same on ground seen at a slant, where grains would otherwise smear sideways: they are squeezed along the way we look.
        + "float speck(vec2 u){ float w=max(length(dFdx(u)),length(dFdy(u)))*300.; float l=log2(max(w,1e-7)),f=floor(l),k=l-f,s=exp2(-f); return (mix(textureLod(uTex,u*s,0.).a,textureLod(uTex,u*s*.5,0.).a,k)-.5)*4.7/sqrt(k*k+(1.-k)*(1.-k)); }\n"
        + "float ground(vec2 u){ float a=length(vec2(dFdx(u.x),dFdy(u.x))),b=length(vec2(dFdx(u.y),dFdy(u.y))); float l=log2(max(b/max(a,1e-7),1.)),f=floor(l),k=l-f; return mix(speck(u*vec2(1.,exp2(-f))),speck(u*vec2(1.,exp2(-f-1.))),k)/sqrt(k*k+(1.-k)*(1.-k)); }\n"
        // t: -1 the denser side, 1 the paler one. g: the grains there.
        + "vec3 lay(vec3 c,float t,vec2 g){ float s=clamp(t+g.x*.17+g.y*.05,-1.,1.); vec3 up=c+(1.-c)*.36,dn=c*mix(vec3(.76,.70,.88),vec3(.66,.67,.84),uDark); c=s>0.?mix(c,up,s*s*(3.-2.*s)):mix(c,dn,-s); return c*(1.+.075*g.x); }\n"
        // Thinly laid with distance.
        + "vec3 far(vec3 c,vec3 p,vec2 g){ float d=length(p-uEye); float a=1.-exp(-max(0.,d-20.)*uHaze); return mix(c,uPaper,clamp(a+.05*g.x*a,0.,1.)); }\n";
    private static final String SHADE =
        "uniform sampler2DShadow uShade; uniform mat4 uShVP;\n"
        + "float shade(vec3 p,vec3 n,vec2 g){ vec4 q=uShVP*vec4(p+n*.035,1.); vec3 s=q.xyz*.5+.5; if(s.x<.004||s.y<.004||s.x>.996||s.y>.996||s.z>1.) return 1.; s.z-=.0012; s.xy+=vec2(g.x,g.y)*.0007; return texture(uShade,s); }\n";

    static final String SKY_V = V + "layout(location=0) in vec3 aPos; out vec2 vP; void main(){ vP=aPos.xy; gl_Position=vec4(aPos.xy,.9999,1.); }\n";
    /** Clouds of pigment hanging in the air over the bare floor. */
    static final String SKY_F = F + PIGMENT
        + "in vec2 vP; uniform vec3 uRight,uUp,uFwd,uSky,uSky2,uGlow; uniform float uTime,uCloud,uAurora; uniform vec2 uPix;\n"
        + "float puff(vec2 a,float t){ return texture(uTex,a*.050+vec2(t,0.)).r*.60+texture(uTex,a*.13+vec2(t*1.6,.4)).r*.28+texture(uTex,a*.40+vec2(t*2.,.1)).g*.12; }\n"
        + "void main(){ vec3 d=normalize(uFwd+uRight*vP.x+uUp*vP.y); vec2 u=gl_FragCoord.xy*uPix; vec2 g=grain(u*1.4)*.62; float y=max(d.y,0.),az=atan(d.x,-d.z); vec2 a=d.xz/(y+.22); float t=uTime*.0012;\n"
        + " float n=puff(a,t),m=puff(a+vec2(.35,-.5),t); float big=smoothstep(.36,.66,n+.06*g.y*.5); float den=mix(.20,.92,smoothstep(.0,.55,y))*(.55+.55*big);\n"
        + " vec3 c=mix(uPaper,uSky,clamp(den*(1.+.16*g.x),0.,1.)); float low=smoothstep(.42,.03,y)*(.30+.7*smoothstep(.40,.62,puff(a.yx*.7+3.,t))); c=mix(c,uSky2,clamp(low*.50*(1.+.2*g.x),0.,1.)); c+=(n-m)*mix(.16,.30,uDark);\n"
        // The sun, or the moon: a handful thrown at the sky.
        + " float s=acos(clamp(dot(d,normalize(uSun)),-1.,1.)); float e=s+.010*g.x*(1.+s*9.)+.02*(texture(uTex,vec2(az*1.3,d.y*1.3)).b-.5); c=mix(c,uGlow,(1.-smoothstep(.066,.078,e))*.95+.55*exp(-s*9.)*step(.0,.8+g.x*.9-s*4.5)*step(.066,e));\n"
        + " if(uDark>.5){ float st=texture(uTex,vec2(az*1.7,d.y*1.9)).a; c=mix(c,vec3(1.,.97,.88),smoothstep(.93,.97,st)*.8*smoothstep(.03,.25,y)); }\n"
        + " if(uAurora>.01){ for(int k=0;k<3;k++){ float q=float(k); float w=.17+.13*q+.05*sin(az*2.+q*1.9+uTime*.10)+.03*sin(az*6.-uTime*.12+q); float x=d.y-w; float ray=.45+.75*smoothstep(.25,.75,textureLod(uTex,vec2(az*2.06901+q*.37+uTime*.004,q*.3+d.y*.05),1.).b); float b=smoothstep(-.03,.02,x)*exp(-max(0.,x)*(13.-3.*q)); c=mix(c,mix(vec3(.30,.92,.70),vec3(.80,.45,.95),clamp(x*7.+q*.3,0.,1.)),clamp(b*ray*uAurora*.85*(1.-.18*q)*(1.+.3*g.x),0.,1.)); } }\n"
        + " o=vec4(c,1.); }\n";

    /** Kinds, from the colour's alpha: under 64 crowd, 100 leaves, 150 water, 200 glowing, 210 dark window, 255 plain. */
    static final String WORLD_V = V
        + "layout(location=0) in vec3 aPos; layout(location=1) in vec4 aNor; layout(location=2) in vec4 aCol;\n"
        + "uniform mat4 uVP,uM; uniform float uTime,uCheer,uFat; out vec3 vN,vP,vC; flat out float vK,vM;\n"
        + "void main(){ vec3 p=(uM*vec4(aPos,1.)).xyz; float k=floor(aCol.a*255.+.5); vC=aCol.rgb; vN=mat3(uM)*aNor.xyz; p+=vN*uFat; vK=k; vM=floor(aNor.w*127.+.5);\n"
        + " if(k<64.){ float ph=k*.37; p.y+=sin(uTime*(1.6+fract(k*.31)*1.2)+ph)*.018+max(0.,sin(uTime*(6.+fract(k*.17)*2.)+k*1.9))*.34*uCheer; p.x+=sin(uTime*(1.1+fract(k*.23))+k)*.03; }\n"
        + " else if(k<120.){ float s=sin(uTime*.9+p.x*.35+p.z*.2)+.5*sin(uTime*1.7+p.x*.9); p.x+=s*.035*clamp((p.y-1.2)*.35,0.,1.6); p.z+=s*.02*clamp((p.y-1.2)*.35,0.,1.6); }\n"
        + " vP=p; gl_Position=uVP*vec4(p,1.); }\n";
    static final String WORLD_F = F + PIGMENT + SHADE
        + "in vec3 vN,vP,vC; flat in float vK,vM; uniform float uTime,uRim; uniform vec4 uTint; uniform float uCut; uniform vec3 uInk;\n"
        + "void main(){ if(vP.z<uCut) discard; vec3 n=normalize(vN),v=normalize(uEye-vP); if(vK!=100.&&dot(n,v)<0.&&vK>64.) n=-n; vec3 a=abs(n); vec2 u=a.y>.75?vP.xz:a.x>a.z?vP.zy:vP.xy; vec2 g=grain(u); vec3 c=vC;\n"
        // The crowd: a dab for everyone, some thinner than others.
        + " if(vK<64.){ float thin=.62+.30*fract(vK*.618); c=mix(uPaper,c,clamp(thin+.13*g.x+.13*g.y,0.,1.)); }\n"
        + " else if(vK>140.&&vK<160.){ float far_=clamp(length(vP-uEye)/160.,0.,1.); float st=texture(uTex,vec2(vP.x*.010+uTime*.003,vP.z*.07+uTime*.006)).r*.6+texture(uTex,vec2(vP.x*.03-uTime*.005,vP.z*.2)).g*.4; c=lay(c,(st-.5)*5.,g); c=mix(c,uPaper,smoothstep(.60,.72,st+.03*g.x)*.75*(1.-.5*far_)); }\n"
        + " else if(vK>195.&&vK<205.) c=mix(c,vec3(1.,.97,.86),.35)*(1.+.05*g.x);\n"
        + " else if(vK>205.&&vK<215.) c=mix(uInk,vC,.45)*(1.+.07*g.x);\n"
        + " else { float d=dot(n,uSun); float t=vK==100.?d*.8-.1:d*.75-.12; if(vK>215.&&vK<250.) t=0.; if(vP.z>-14.&&vP.z<34.&&t>-.4) t=mix(-.55,t,shade(vP,n,g)); float w=texture(uTex,u*.045).r+.5*texture(uTex,u*.21).g; c=lay(c,t+(w-.75)*.9,g); if(vM>.5) c=mix(uPaper,c,clamp(.72+.50*w-.28+.06*g.x,0.,1.)); }\n"
        + " if(uRim>0.) c=mix(uInk,c,smoothstep(uRim,uRim+.10,dot(n,v)+.04*g.x)); else c=far(c,vP,g); o=vec4(mix(c,uTint.rgb*(1.+.08*g.x),uTint.a),1.); }\n";

    static final String BODY_V = V
        + "layout(location=0) in vec3 aPos; layout(location=1) in vec4 aNor; layout(location=2) in vec4 aIdx;\n"
        + "uniform mat4 uVP; uniform vec4 uBone[51]; uniform vec4 uWas[51]; uniform float uShed; uniform vec4 uSway; uniform vec3 uEye; uniform float uPull; uniform vec4 uSlot[16]; uniform vec4 uFace,uFace2; \n"
        + "out vec3 vN,vP,vL; out float vA,vD; flat out vec3 vC; flat out float vS;\n"
        + "vec3 pt(int b,vec4 q){ return vec3(dot(uBone[b],q),dot(uBone[b+1],q),dot(uBone[b+2],q)); }\n"
        + "vec3 pw(int b,vec4 q){ return vec3(dot(uWas[b],q),dot(uWas[b+1],q),dot(uWas[b+2],q)); }\n"
        + "void main(){ int a=int(aIdx.x+.5)*3,b=int(aIdx.y+.5)*3; float w=aIdx.z/255.; vec3 at=aPos; float x=abs(at.x)-.0365;\n"
        // Eyes close towards a curve, and look about; brows rise and tilt.
        + " if(aIdx.w==12.){ float y=at.y-1.658; y=y*(1.-uFace.x)+uFace.x*(uFace2.w*(.0050-70.*x*x)-.002); at+=vec3(uFace2.y*.0042,y-(at.y-1.658)+uFace2.z*.0030,0.); }\n"
        + " else if(aIdx.w==15.) at+=vec3(0.,uFace.w*.0085-uFace2.x*x*.30,-abs(uFace.w)*.0012);\n"
        + " vec3 p=mix(pt(a,vec4(at,1.)),pt(b,vec4(at,1.)),w);\n"
        + " vN=mix(pt(a,vec4(aNor.xyz,0.)),pt(b,vec4(aNor.xyz,0.)),w);\n"
        // Loose cloth trails behind: it lifts off on the side away from where the body is going, and never sinks into it.
        + " if((aIdx.w==2.||aIdx.w==4.)&&aPos.y<1.5){ float o=(abs(aPos.x)-.172)*.6967-(aPos.y-1.388)*.7174,k=aIdx.w==4.?smoothstep(.76,.58,aPos.y)*.8:max(smoothstep(1.08,.80,aPos.y),smoothstep(.06,.22,o)*step(.19,abs(aPos.x))*.55); float g=length(uSway.xyz); if(g>1e-4&&k>0.){ vec3 d=uSway.xyz/g; float f=max(0.,dot(normalize(vN),d)); p+=(d*(f*g)+normalize(vN)*(f*g*.35*sin(uSway.w*17.+aPos.x*31.+aPos.y*24.)))*k; } }\n"
        // Packed powder lags behind quick movement: the trailing side is drawn out towards where it just was, and thins there.
        + " vD=0.; if(uShed>0.){ vec3 m=mix(pw(a,vec4(at,1.)),pw(b,vec4(at,1.)),w)-p; float g=length(m); if(g>.03){ m/=g; float f=max(0.,dot(normalize(vN),m)),k=smoothstep(.06,.40,g)*uShed*.8; if(aPos.y>1.5) k*=.12; float h=fract(sin(dot(floor(aPos*90.),vec3(12.99,78.23,37.72)))*43758.5); p+=m*f*f*k*min(g,.16)*(.6+.4*h); vD=f*f*k; } }\n"
        + "  vA=aNor.w; vL=aPos; vS=aIdx.w; vC=uSlot[int(aIdx.w+.5)].rgb; vP=p; vec4 q=uVP*vec4(p,1.);\n"
        // The hem lies over the shorts, even where a raised thigh would come through it.
        + " if(aIdx.w==2.&&aPos.y<1.&&uPull>0.){ vec4 e=uVP*vec4(p+normalize(uEye-p)*uPull*smoothstep(1.,.90,aPos.y),1.); q.z=e.z/e.w*q.w; } gl_Position=q; }\n";

    /** Faces, cloth and leather are laid on from where a point was on the figure before it moved. */
    static final String BODY_F = F + PIGMENT + SHADE
        + "in vec3 vN,vP,vL; in float vA,vD; flat in vec3 vC; flat in float vS; uniform vec3 uAlt,uHair,uTrim,uBoot2,uIris; uniform int uPattern; uniform vec4 uD0,uD1; uniform vec3 uNum; uniform float uDigits,uStubble,uCurl; uniform sampler2D uFont; uniform float uFade; uniform vec4 uFace;\n"
        + "float dig(vec2 p,vec4 r){ if(p.x<0.||p.x>1.||p.y<0.||p.y>1.) return 0.; float d=texture(uFont,mix(r.xy,r.zw,p)).r; float w=max(fwidth(d),.03); return smoothstep(.5-w,.5+w,d); }\n"
        + "float edge(float v){ float w=fwidth(v)*.8+1e-4; return smoothstep(-w,w,v); }\n"
        + "float band(float v,float a,float b){ return edge(v-a)*edge(b-v); }\n"
        + "vec3 face(vec3 c,vec3 q){ float x=abs(q.x),lum=dot(c,vec3(.3,.6,.1)); float f=smoothstep(.02,.06,q.z);\n"
        + " vec3 warm=c*mix(vec3(1.12,.70,.62),vec3(1.10,.74,.68),1.-lum);\n"
        + " c=mix(c,warm,f*(.50*(1.-smoothstep(.004,.030,length(vec2(x-.056,(q.y+.034)*1.1))))+.30*(1.-smoothstep(.004,.020,length(q.xy-vec2(0.,-.036)))))); c=mix(c,warm,.6*smoothstep(.098,.110,x)*(1.-smoothstep(.0,.05,abs(q.y+.01))));\n"
        + " float jaw=smoothstep(-.046,-.074,q.y+x*x*-3.5)*smoothstep(-.01,.03,q.z)*smoothstep(-.135,-.11,q.y); c=mix(c,mix(c*.72,uHair,.25),jaw*uStubble);\n"
        + " if(q.z>.04){\n"
        // The mouth: a line that bends, or an open one with teeth and a tongue.
        + "  float hw=.0235+.0050*abs(uFace.y)*(1.-uFace.z*.4)-.004*uFace.z*(1.-abs(uFace.y)),t=q.x/hw,in2=max(0.,1.-t*t); float top=-.0690+uFace.y*(11.*x*x-.0022)+uFace.z*.0035*sqrt(in2),bot=top-.0030-uFace.z*.0260*sqrt(in2); float w=max(length(fwidth(q.xy)),.0002); float in1=smoothstep(-w,w,top-q.y)*smoothstep(-w,w,q.y-bot)*smoothstep(hw+w,hw-w,x);\n"
        + "  vec3 mo=mix(c*vec3(.45,.24,.28),vec3(.30,.07,.12),smoothstep(.05,.3,uFace.z)); if(uFace.z>.05){ float tg=length(vec2(q.x*.9,q.y-bot-.001)/vec2(.0135,.0095*min(1.,uFace.z*1.4))); mo=mix(vec3(.93,.34,.40),mo,smoothstep(.85,1.05,tg)); mo=mix(mo,vec3(1.,.98,.94),smoothstep(w,-w,top-.0068*uFace.z-q.y)*smoothstep(.15,.35,uFace.z)); } c=mix(c,mo,in1);\n"
        + " } return c; }\n"
        + "void main(){ vec3 c=vC,n=normalize(vN),v=normalize(uEye-vP); if(dot(n,v)<-.2) n=-n; float s=floor(vS+.5); vec3 l=vL,q=vec3(l.x,l.y-1.655,l.z-.012); float ax=abs(l.x); vec2 g=grain(l.xy+l.z*vec2(.7,.45));\n"
        + " if(vD>.30&&vD+.16*g.x>1.02) discard;\n"
        + " vec3 ad=vec3(ax-.172,l.y-1.388,l.z); float al=ad.x*.6967-ad.y*.7174, ao=ad.x*.7174+ad.y*.6967; float tone=0.,soft=1.;\n"
        + " if(s==2.){ float sl=ax>.10?edge(al+.10*ao-.012)*edge(ao+.074):0.; float k=0.; bool bodyP=sl<.5;\n"
        + "  if(uPattern==1) { float u=ax*(1.-.24*smoothstep(1.06,.87,l.y))*46.; k=edge(cos(bodyP?min(u,7.3):u)); } else if(uPattern==2) k=edge(sin(l.y*42.+.6)); else if(uPattern==3) k=edge(l.x); else if(uPattern==4) k=bodyP&&l.z>0.?1.-edge(abs(l.x*.75+l.y-1.2)-.055):0.; else if(uPattern==5) k=sl;\n"
        + "  else if(uPattern==6) k=bodyP?1.-edge(abs(l.y-1.235)-.040):0.; else if(uPattern==7) k=edge(sin(l.x*92.)-.80); else if(uPattern==8) k=smoothstep(-.35,.35,(1.17-l.y)*5.+.35*g.x+.35*g.y);\n"
        // Woollen hats share this slot; only the shirt is patterned.
        + "  if(l.y<1.56){ c=mix(c,uAlt,k); float cuff=ax>.2&&ao>-.15?edge(al-.204):0.; c=mix(c,uTrim,cuff);\n"
        + "   if(l.z<0.&&uDigits>.5){ vec2 p=vec2(.5-l.x/.25,(1.385-l.y)/.235); float a; if(uDigits<1.5) a=dig(vec2((p.x-.5)/.56+.5,p.y),uD0); else a=max(dig(vec2((p.x-.235)/.54+.5,p.y),uD0),dig(vec2((p.x-.765)/.54+.5,p.y),uD1)); c=mix(c,uNum,a); }\n"
        + "   if(l.z>0.){ float r=length((l.xy-vec2(.078,1.335))/vec2(.0235,.0235)); c=mix(c,uNum,1.-edge(r-1.)); c=mix(c,mix(uTrim,uAlt,edge(l.x-.078)),1.-edge(r-.68)); } }\n"
        + "  else tone+=.35*sin(atan(q.x,q.z)*44.); }\n"
        + " else if(s==3.){ if(l.y>1.60) tone+=.3*sin(atan(q.x,q.z)*30.)*step(-.5,uCurl); }\n"
        + " else if(s==4.){ float side=1.-edge(abs(l.z+.004)-.016*(1.+(.98-l.y)*1.2)); c=mix(c,uTrim,side*step(.09,ax)*step(.586,l.y)*smoothstep(1.,.98,l.y)); if(l.x>.03&&l.z>.03&&uDigits>.5){ vec2 p=vec2((l.x-.075)/.056,(.735-l.y)/.056); vec3 nc=dot(c,vec3(.3,.6,.1))>.5?vec3(.16,.14,.24):vec3(1.,.97,.90); float a; if(uDigits<1.5) a=dig(vec2((p.x-.5)/.56+.5,p.y),uD0); else a=max(dig(vec2((p.x-.235)/.54+.5,p.y),uD0),dig(vec2((p.x-.765)/.54+.5,p.y),uD1)); c=mix(c,nc,a); } }\n"
        + " else if(s==5.){ float b=max(edge(l.y-.4035),max(band(l.y,.374,.384),band(l.y,.354,.364))); c=mix(c,uTrim,b); }\n"
        + " else if(s==0.){ soft=.62; if(l.y>1.50) c=face(c,q); else if(ax>.3) c=mix(c,c*vec3(1.08,.80,.76),.40*smoothstep(.50,.60,al)); }\n"
        + " else if(s==1.){ float a=atan(q.x,q.y+.02); tone+=(texture(uTex,vec2(a*.55+q.z*.8,q.z*.35+q.y*.2)).b-.5)*2.6; soft=.6; c=mix(c,vec3(.17,.14,.22),.18); }\n"
        + " else if(s==6.){ float w=ax-.092; float sw=band(l.z+.55*(l.y-.05),-.012+.02*sin(l.y*60.),.022+.02*sin(l.y*60.)); float sw2=band(l.z+.55*(l.y-.05),.036,.046); float up=1.-smoothstep(.070,.074,l.y+.35*max(0.,l.z-.02)); c=mix(c,uBoot2,max(sw,sw2)*up*step(.012,abs(w))); c=mix(c,uBoot2,1.-edge(l.z+.060)); c=mix(c,uBoot2,edge(l.y-.0930)*step(l.z,.022)); }\n"
        + " else if(s==10.){ if(ao<-.004) c=mix(c,vec3(1.,.98,.94),.45); }\n"
        + " else if(s==12.){ soft=0.; c=mix(uIris*.40,vec3(.10,.07,.13),smoothstep(.55,.95,length(vec2(ax-.0365,q.y-.003)/vec2(.0122,.0178)))*.8+.2); vec2 k=vec2(q.x-sign(q.x)*.0365,q.y-.003); float w=max(length(fwidth(q.xy)),.0002); c=mix(c,vec3(1.,.98,.95),smoothstep(w,-w,length(k-vec2(-.0034,.0066))-.0040)); }\n"
        + " else if(s==15.) soft=.3;\n"
        + " float sh=shade(vP,n,g),d=dot(n,uSun),occ=smoothstep(.10,.85,vA); bool skin=s==0.||s==12.||s==15.; float t=min(d*1.05-.10,mix(-.5,1.,sh))-(1.-occ)*.45; if(!skin&&s!=1.) t=mix(-.62,.42,smoothstep(-.34,.12,t+.13*g.x+.03*g.y))+t*.14; c=lay(c,(t+tone)*soft,g*(skin?.14:s==1.?.6:.55));"
        // Silhouettes are where a pressed shape gives way first.
        + "  if(!skin&&dot(n,v)<.10+.09*g.x) discard; if(uDark>.5) c=mix(c,vec3(1.),.05);\n"
        + " o=vec4(far(c,vP,g),uFade); }\n";

    /** The pitch: raked green powder. Its lines are where the floor was kept bare, and what falls on it stays. */
    static final String GRASS_V = V + "layout(location=0) in vec3 aPos; uniform mat4 uVP; out vec3 vP; void main(){ vP=aPos; gl_Position=uVP*vec4(aPos,1.); }\n";
    static final String GRASS_F = F + PIGMENT + SHADE
        + "in vec3 vP; uniform vec3 uA,uB,uOut,uLine; uniform vec4 uField; uniform vec4 uSpots[8]; uniform sampler2D uStain; uniform vec4 uMap;\n"
        + "float ln(float d){ float w=max(fwidth(d),.0001); float h=.058; return clamp((h-d)/w+.5,0.,1.)*min(1.,h*2.4/w); }\n"
        + "float bx(vec2 p,vec2 b){ vec2 d=vec2(abs(p.x)-b.x,p.y-b.y); return abs(max(d.x,d.y)); }\n"
        + "void main(){ vec2 g=vec2(ground(vP.xz),(textureLod(uTex,vP.xz*.5,0.).b-.5)*1.2); vec4 wv=texture(uTex,vP.xz*.09); vec2 p=vP.xz+(wv.rb-.5)*.10; float dist=length(vP-uEye); vec2 e=vec2(abs(p.x)-uField.x,max(-p.y,p.y-uField.y)); float out_=max(e.x,e.y);\n"
        + " float cl=texture(uTex,vP.xz*.035).r,st=smoothstep(-.10,.10,sin(p.y*3.14159/5.5)+.05*g.x+(wv.g-.5)*.16); vec3 c=mix(mix(uA,uB,.18),mix(uA,uB,.88),st); float near=smoothstep(30.,4.,dist); float rake=sin((p.x+.35*sin(p.y*.8)+(wv.g-.5)*.5)*30.); float t=(cl-.5)*.34+rake*.13*near*(1.-smoothstep(.02,.12,fwidth(p.x)));\n"
        + " float thin=smoothstep(.60,.80,cl*.55+textureLod(uTex,vP.xz*vec2(.012,.05)+.3,0.).b*.45)*.20+.55*(1.-smoothstep(.2,1.,length(vP.xz/vec2(4.6,1.5))+(wv.r-.5)*.8))+.40*(1.-smoothstep(.2,1.,length(vP.xz-vec2(0.,11.))+(wv.r-.5)))+.30*smoothstep(13.,27.,abs(p.x)+(wv.g-.5)*6.); thin=thin*(.75+.25*rake*near)+.10*g.x*step(.02,thin); c=mix(c,mix(uPaper,uB,.10),clamp(thin*.72,0.,.50)); vec3 ou=uOut; c=mix(c,ou,smoothstep(-.05,.05,max(e.x-uField.z,(e.y-uField.z)*uField.w)+(wv.g-.5)*.9+.05*g.x));\n"
        + " float sh=shade(vP,vec3(0.,1.,0.),g); float occ=1.; for(int i=0;i<8;i++){ vec4 s=uSpots[i]; if(s.w>0.){ float r=length((vP.xz-s.xy)/s.z); occ*=1.-s.w*(1.-smoothstep(.1,1.,r+.12*g.x)); } } sh=min(sh,occ);\n"
        + " c=lay(c,t*.7+mix(.16,.02,uDark),g); c*=mix(vec3(.66,.69,.86),vec3(1.),smoothstep(.15,.85,sh+.12*g.x));\n"
        + " float l=0.; if(out_<.3){ l=max(l,ln(abs(out_))); if(out_<.055&&p.y>-.055){ l=max(l,ln(bx(p,vec2(9.16,5.5)))); l=max(l,ln(bx(p,vec2(20.16,16.5)))); float r=length(p-vec2(0.,11.)); l=max(l,1.-smoothstep(.10,.14,r)); if(p.y>16.5) l=max(l,ln(abs(r-9.15))); l=max(l,ln(abs(p.y-uField.y+.06))); } }\n"
        + " c=mix(c,uLine*mix(vec3(.80,.80,.92),vec3(1.),sh)*(1.+.03*g.x),clamp(l*1.15+.16*g.x*l*(1.5-l),0.,.97));\n"
        + " vec2 m=(vP.xz-uMap.xy)*uMap.zw; if(m.x>0.&&m.y>0.&&m.x<1.&&m.y<1.){ vec4 q=texture(uStain,m+g*.0006); float a=clamp(q.a*1.25+(.28*g.x+.22*g.y)*min(1.,q.a*3.)*(1.-q.a),0.,.94); if(q.a>.004) c=mix(c,lay(q.rgb/q.a,.12+.2*g.y,g)*mix(vec3(.66,.66,.82),vec3(1.),sh),a); }\n"
        + " o=vec4(far(c,vP,g),1.); }\n";

    static final String BALL_V = V
        + "layout(location=0) in vec3 aPos; layout(location=1) in vec4 aNor; layout(location=2) in vec4 aCol; uniform mat4 uVP; uniform vec4 uRot[3]; uniform vec4 uAt; out vec3 vN,vP,vL;\n"
        + "void main(){ vL=aPos; vN=vec3(dot(uRot[0].xyz,aPos),dot(uRot[1].xyz,aPos),dot(uRot[2].xyz,aPos)); vP=uAt.xyz+vN*uAt.w; gl_Position=uVP*vec4(vP,1.); }\n";

    /** Panel layouts are worked out from the directions of a regular solid's faces, so nothing needs a texture. */
    static final String BALL_F = F + PIGMENT + SHADE
        + "in vec3 vN,vP,vL; uniform vec3 uC0,uC1,uC2,uInk; uniform float uRim; uniform int uStyle; const float A=.5257311,B=.8506508;\n"
        + "void main(){ vec3 d=normalize(vL),q=abs(d); vec3 c; float seam;\n"
        + " vec3 i1=vec3(0.,A,B),i2=vec3(A,B,0.),i3=vec3(B,0.,A); float a1=dot(q,i1),a2=dot(q,i2),a3=dot(q,i3); float m=max(max(a1,a2),a3); float w=fwidth(m)+.0008;\n"
        + " if(uStyle==0){ float k=smoothstep(.935-w,.935+w,m); float x=max(min(a1,a2),max(min(a2,a3),min(a1,a3))); seam=(1.-smoothstep(.004,.012+w,abs(m-x)))*step(m,.935); c=mix(uC0,uC1,k); }\n"
        + " else if(uStyle==1){ vec3 s=vec3(sin(d.x*4.2+d.y*2.),sin(d.y*4.2+d.z*2.),sin(d.z*4.2+d.x*2.)); float f=s.x+s.y+s.z; float g=fwidth(f)+.01; c=mix(uC0,uC1,smoothstep(.75-g,.75+g,f)); c=mix(c,uC2,smoothstep(1.35-g,1.35+g,f)); seam=1.-smoothstep(.0,.05+g,abs(f)); }\n"
        + " else if(uStyle==2){ float r=max(q.x,max(q.y,q.z)); float e=fwidth(r)+.001; float k=smoothstep(.90-e,.90+e,r); c=mix(uC0,uC1,k); float r2=smoothstep(.955-e,.955+e,r); c=mix(c,uC2,r2); float t=(q.x+q.y+q.z)*.57735; seam=1.-smoothstep(.0,.012+e,abs(t-.86)); }\n"
        + " else if(uStyle==3){ float a=atan(d.z,d.x)+d.y*1.7; float f=sin(a*3.); float e=fwidth(f)+.02; c=mix(uC0,uC1,smoothstep(.35-e,.35+e,f)*smoothstep(.98,.90,abs(d.y))); c=mix(c,uC2,smoothstep(.93,.95,abs(d.y))); seam=1.-smoothstep(0.,.08+e,abs(f)); }\n"
        + " else { float f=dot(floor(d*3.2+16.),vec3(1.)); vec3 fr=abs(fract(d*3.2)-.5); c=mix(uC0,uC1,step(.5,fract(f*.5))); c=mix(c,uC2,smoothstep(.93,.95,m)); seam=smoothstep(.46,.49,max(fr.x,max(fr.y,fr.z))); }\n"
        + " vec2 g=grain((d.xy+d.z*vec2(.7,.45))*.11); vec3 n=normalize(vN),v=normalize(uEye-vP); float sh=shade(vP,n,g); c=mix(c,vec3(1.,.99,.96),smoothstep(.50,.62,uRim)*.35); c=mix(c,uInk,seam*.55); c=lay(c,min(dot(n,uSun)*.9+.15,mix(-.4,1.,sh))-.5*smoothstep(-.2,-.9,n.y),g*.7); c=mix(c,uInk,smoothstep(uRim+.07,uRim-.07,dot(n,v)+.03*g.x)*.95); o=vec4(c,1.); }\n";

    static final String SHADOW_F = F + "void main(){ o=vec4(1.); }\n";

    static final String SHADOW_CUT_F = F + "in vec3 vP; uniform float uCut; void main(){ if(vP.z<uCut) discard; o=vec4(1.); }\n";

    /** Loose powder. Every grain knows where, when and how it was thrown; where it is now is worked out here, so thousands cost the processor nothing. */
    static final String POWDER_V = V
        + "layout(location=0) in vec4 aAt; layout(location=1) in vec4 aGo; layout(location=2) in vec4 aCol; uniform mat4 uVP; uniform vec3 uEye; uniform float uNow,uPx,uFlat; uniform vec4 uMap; uniform sampler2D uTex; out vec4 vC; out vec4 vQ;\n"
        + "void main(){ float t=uNow-aAt.w,life=.3+8.*aCol.a,sz=abs(aGo.w); bool puff=aGo.w<0.; vC=vec4(aCol.rgb,1.); vQ=vec4(0.); gl_Position=vec4(9.); gl_PointSize=1.; if(t<0.||t>life) return;\n"
        + " float k=puff?2.4:2.1,G=puff?.30:3.4; float vt=G/k,tl=max(.05,(aAt.y+aGo.y/k)/vt+1./k); if(uFlat>.5) t=tl; float s=min(t,tl),e=(1.-exp(-k*s))/k; vec3 r=textureLod(uTex,aAt.xz*.31+aAt.yw*vec2(.17,.013)+aGo.xz*.02,0.).rgb-.5; vec3 p=aAt.xyz+aGo.xyz*e; p.y-=vt*(s-e); p+=r*vec3(1.1,.5,1.1)*min(s,1.6)*(puff?.8:1.); p.y=max(p.y,puff?sz*.30:.012);\n"
        + " float a=t/life; float grow=puff?.45+1.35*(1.-exp(-3.2*t)):1.;\n"
        + " if(uFlat>.5){ vec2 m=(p.xz-uMap.xy)*uMap.zw; if(p.z<-1.6&&abs(p.x)<4.6&&p.y>1.) return; gl_Position=vec4(m*2.-1.,0.,1.); gl_PointSize=puff?clamp(sz*1.6*uPx,3.,60.):5.; vC.a=puff?.16:.10; vQ=vec4(1.,.35,fract(aAt.w*7.31+sz*91.),0.); return; }\n"
        + " vec3 q=puff?p+normalize(uEye-p)*sz*.8:p; gl_Position=uVP*vec4(q,1.); float px=sz*grow*uPx/gl_Position.w; if(puff){ gl_PointSize=clamp(px*2.,2.,420.); vQ=vec4(1.,a,fract(aAt.w*7.31+sz*91.),1.); if(px>210.) vC.a=clamp(2.-px/210.,0.,1.); } else { gl_PointSize=clamp(px,1.5,9.); vC.a=1.-smoothstep(.72,1.,a); } }\n";
    static final String POWDER_F = F
        + "in vec4 vC; in vec4 vQ; uniform sampler2D uTex; void main(){ if(vQ.x<.5){ vec2 r=gl_PointCoord-.5; if(dot(r,r)>.25) discard; o=vC; return; } vec2 p=gl_PointCoord-.5; float r=length(p)*2.; vec2 u=p*.34+vec2(vQ.z,vQ.z*3.7); vec4 n=texture(uTex,u); vec4 m=texture(uTex,u+vec2(-.035,-.045)); float g=(textureLod(uTex,gl_FragCoord.xy/256.,0.).a-.5)*4.7; float e=vQ.y;\n"
        + " float d=(1.-r)*1.45+(n.r-.5)*1.5+(n.g-.5)*.6-.12-e*1.0+g*.30; float a=smoothstep(.05,1.0,d)*smoothstep(1.,.86,r)*vC.a; if(a<.01) discard; float t=clamp((n.r-m.r)*7.*vQ.w+.10,-.8,.9)+g*.12; vec3 c=t>0.?mix(vC.rgb,vC.rgb+(1.-vC.rgb)*.5,t):vC.rgb*(1.+.40*t); o=vec4(c*(1.+.07*g),a*(1.-smoothstep(.75,1.,e))); }\n";

    static final String FX_V = V + "layout(location=0) in vec3 aPos; layout(location=1) in vec3 aUv; layout(location=2) in vec4 aCol; uniform mat4 uVP; out vec3 vU; out vec4 vC; void main(){ vU=aUv; vC=aCol; gl_Position=uVP*vec4(aPos,1.); }\n";
    /** 0 ring, 1 soft disc, 2 target, 3 plain, 4 ribbon of grains, 5 spark. */
    static final String FX_F = F
        + "in vec3 vU; in vec4 vC; uniform sampler2D uTex; uniform vec3 uPaper; void main(){ float k=floor(vU.z+.001),t=fract(vU.z+.001)/.9; float r=length(vU.xy),a=1.; vec3 c=vC.rgb; float w=fwidth(r)*1.2; vec4 q=textureLod(uTex,gl_FragCoord.xy/256.,0.); float g=(q.a-.5)*4.7;\n"
        + " if(k<.5){ float th=.05+.2*t; r+=g*w*1.2; a=(1.-smoothstep(1.-w,1.,r))*smoothstep(1.-th-w,1.-th,r); }\n"
        + " else if(k<1.5) a=1.-smoothstep(min(t,.98),1.,r);\n"
        + " else if(k<2.5){ r+=g*w*1.4; a=1.-smoothstep(1.-w,1.,r); float b=smoothstep(.70-w,.70+w,r)+(1.-smoothstep(.36-w,.36+w,r)); c=mix(vec3(1.,.99,.95),c,clamp(b,0.,1.)); c*=1.+.07*g; }\n"
        + " else if(k<3.5) a=1.; else if(k<4.5){ float y=abs(vU.y); float n=texture(uTex,vec2(vU.x*.09,vU.y*.10)).b; a=smoothstep(.0,.35,(1.-y)*1.25-.30+(n-.5)*1.2+g*.16+vC.a*.55-.45)*min(1.,vC.a*3.); c*=1.+.10*g; o=vec4(c,a); if(a<.02) discard; return; } else { float s=max(0.,1.-r); a=s*s; }\n"
        + " o=vec4(c,vC.a*a); if(o.a<.004) discard; }\n";

    static final String NET_V = V + "layout(location=0) in vec3 aPos; layout(location=1) in vec2 aUv; uniform mat4 uVP; out vec2 vU; out vec3 vP; void main(){ vP=aPos; vU=aUv; gl_Position=uVP*vec4(aPos,1.); }\n";
    /** Square mesh, eleven centimetres; thins to an even veil far away instead of shimmering. */
    static final String NET_F = F
        + "in vec2 vU; in vec3 vP; uniform vec4 uTint; uniform float uVeil; uniform vec3 uPaper; uniform sampler2D uTex; void main(){ vec2 q=vU/.115; vec2 g=abs(fract(q)-.5)*2.; vec2 w=fwidth(q)*2.; float th=.105; vec2 l=clamp((g-(1.-th))/max(w,vec2(.001))+.5,0.,1.)*min(vec2(1.),vec2(th*2.2)/max(w,vec2(.001))); float a=max(l.x,l.y); vec3 nc=uTint.rgb; a=mix(a,.24,smoothstep(.7,1.6,max(w.x,w.y))); if(uVeil>0.){ float al=a*uTint.a; a=al+uVeil*(1.-al); nc=mix(uPaper,uTint.rgb,al/max(a,.01)); } a*=1.+.30*(textureLod(uTex,gl_FragCoord.xy/256.,0.).a-.5)*4.7; o=vec4(nc,clamp(a,0.,1.)*(uVeil>0.?1.:uTint.a)); if(o.a<.01) discard; }\n";

    /** The whole picture, every edge crumbled by its own grains. */
    static final String FINAL_F = F
        + "uniform sampler2D uTex,uPic; uniform vec2 uOne; uniform float uRough; void main(){ ivec2 i=ivec2(gl_FragCoord.xy); vec4 n=texelFetch(uTex,i&255,0),m=texelFetch(uTex,(i+ivec2(97,41))&255,0); vec2 f=(vec2(n.a,m.a)-.5)*4.7*.60+(vec2(textureLod(uTex,gl_FragCoord.xy*.0117,0.).b,textureLod(uTex,gl_FragCoord.yx*.0117+.37,0.).b)-.5)*1.0; vec2 u=gl_FragCoord.xy*uOne; vec3 c=texture(uPic,u+f*uRough*uOne).rgb; o=vec4(c*(1.+.028*(n.a-.5)*4.7),1.); }\n";

    static final String UI_V = V
        + "layout(location=0) in vec2 aPos; layout(location=1) in vec4 aUv; layout(location=2) in vec4 aPar; layout(location=3) in vec4 aCol; uniform vec4 uScale; out vec4 vU,vA; out vec4 vC;\n"
        + "void main(){ vU=aUv; vA=aPar; vC=aCol; gl_Position=vec4(aPos*uScale.xy+uScale.zw,0.,1.); }\n";

    /** vA.w: 0 a shape of powder, 1 a letter, 2 a picture, -1 powder dusted up from the bottom, -2 thinning out to the right, -3 an even dusting, -4 nothing, -5 dusted down from the top, -6 a veil that falls away grain by grain, 3 a smooth shape. */
    static final String UI_F = F
        + "in vec4 vU,vA; in vec4 vC; uniform sampler2D uTex,uImg,uGrain; uniform float uPx;\n"
        + "void main(){ float a; vec3 c=vC.rgb; if(vA.w>1.5&&vA.w<2.5){ o=texture(uImg,vU.xy); o.a*=vC.a; if(o.a<.003) discard; return; }\n"
        + " vec4 n=textureLod(uGrain,gl_FragCoord.xy/256.,0.); float g=(n.a-.5)*4.7,cl=(textureLod(uGrain,gl_FragCoord.xy*.0105,0.).b-.5)*3.;\n"
        + " if(vA.w>.5&&vA.w<1.5){ float d=texture(uTex,vU.xy).r; float w=max(fwidth(d)*.75,.004); d+=(g*.30+cl*.22)*w*(1.-smoothstep(0.,.02,vA.z)); w=max(w,vA.z); a=smoothstep(.5-vA.x-w,.5-vA.x+w,d); if(vA.y>0.) a*=smoothstep(.80,.88,n.a+(vA.y-2.)*.22+.06); }\n"
        + " else { vec2 q=abs(vU.xy)-vU.zw+vA.x; float d=length(max(q,0.))+min(max(q.x,q.y),0.)-vA.x; float s=max(vA.z,uPx*.5); if(vA.w<-.5) d=d<0.?-9.*s:9.*s; else if(vA.w<2.5) d+=(g*.7+cl*1.1)*uPx*min(1.,min(vU.z,vU.w)/(uPx*13.)); a=clamp(.5-d/(2.*s),0.,1.); if(vA.z>uPx) a=smoothstep(.28,.72,a*a*(3.-2.*a)+(g*.10+cl*.10)*4.*a*(1.-a)); if(vA.y>0.) a*=clamp(.5+(d+vA.y)/(2.*s),0.,1.);\n"
        + "  if(vA.w<-.5){ float y=vU.y/vU.w,x=vU.x/vU.z; if(vA.w>-1.5) a*=smoothstep(.10,.90,smoothstep(-1.,1.,y)+(g*.10+cl*.12)*(1.-abs(y))); else if(vA.w>-2.5) a*=smoothstep(.1,.9,1.-smoothstep(-.9,1.,x)+g*.08); else if(vA.w>-3.5) a*=1.; else if(vA.w>-4.5) a=0.; else if(vA.w>-5.5) a*=smoothstep(.10,.90,1.-smoothstep(-1.,1.,y)+(g*.10+cl*.12)*(1.-abs(y)));\n"
        + "   else { float big=textureLod(uGrain,gl_FragCoord.xy*.0011,0.).r*.7+n.b*.15+n.a*.15; a=smoothstep(1.-vC.a*1.25-.05,1.-vC.a*1.25+.10,1.-big); o=vec4(c*(1.+.05*g),a); if(a<.01) discard; return; } } }\n"
        + " o=vec4(c*(1.+.055*g+.03*cl),vC.a*a); if(o.a<.003) discard; }\n";
}
