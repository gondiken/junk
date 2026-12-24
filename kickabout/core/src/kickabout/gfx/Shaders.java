package kickabout.gfx;

final class Shaders {
    private Shaders() {}
    private static final String V = "#version 300 es\nprecision highp float;\n";
    private static final String F = "#version 300 es\nprecision highp float;\nout vec4 o;\n";

    /**
     * The look of the whole game: a poster printed in a few flat inks. Light is not a smooth gradient but an edge between
     * the colour, the colour overprinted with one dark ink, and a little bare paper. The edge is broken up by grain that
     * sticks to the surface and keeps its size on screen, so it never swims when the camera moves.
     */
    private static final String LIGHT =
        "uniform vec3 uSun,uSunCol,uInk,uPaper,uFog,uEye; uniform float uFogFar; uniform sampler2D uGrain;\n"
        + "float grain2(vec2 u,float s){ float l=log2(max(s,1e-5)*300.),k=floor(l); float g=mix(textureLod(uGrain,u*exp2(-k),0.).g,textureLod(uGrain,u*exp2(-k-1.),0.).b,l-k); return (g-.5)*2.1+.5; }\n"
        + "float grain(vec3 p,vec3 n){ vec3 q=abs(n); return grain2(q.y>.6?p.xz:q.x>.6?p.zy:p.xy,length(vec2(length(dFdx(p)),length(dFdy(p))))*.7); }\n"
        + "float shine(vec3 n){ return .28+.72*max(0.,dot(n,uSun))+.10*n.y; }\n"
        + "vec3 ink(vec3 c,float l,float g){ float s=smoothstep(.38,.62,(l-.46)*2.4+g),h=smoothstep(.38,.62,(l-1.02)*2.+g); c=mix(c*uInk,c,s)*uSunCol; return mix(c,mix(c,uPaper*uSunCol,.42),h); }\n"
        + "vec3 haze(vec3 c,vec3 p){ float d=length(p-uEye); return mix(c,uFog,smoothstep(60.,uFogFar,d)*.62); }\n"
        + "vec3 tooth(vec3 c){ return c*(.955+.09*textureLod(uGrain,gl_FragCoord.xy*(1./380.),0.).b); }\n";

    static final String WORLD_V = V
        + "layout(location=0) in vec3 aPos; layout(location=1) in vec4 aNor; layout(location=2) in vec4 aCol;\n"
        + "uniform mat4 uVP; uniform float uTime,uCheer; uniform vec4 uShadow; out vec3 vN,vP,vC; out float vK;\n"
        + "void main(){ vec3 p=aPos; float k=aCol.a*255.; vC=aCol.rgb; vN=aNor.xyz; vK=k;\n"
        + " if(k<64.){ float ph=k*.37+p.x*3.1+p.z*1.7; float j=sin(uTime*(2.+fract(k*.31))+ph)*.015; j+=max(0.,sin(uTime*7.5+k*1.9))*.30*uCheer; p.y+=j; }\n"
        + " else if(k<120.){ float s=sin(uTime*.9+p.x*.35+p.z*.2)*.05*max(0.,p.y-1.5)*.35; p.x+=s; }\n"
        + " if(uShadow.w>0.){ p.xz-=uShadow.xz*p.y; p.y=.015; }\n"
        + " vP=p; gl_Position=uVP*vec4(p,1.); }\n";
    /** Kinds: up to 63 crowd, 100 leaves, 130 planks, 135 rendered wall, 140 roof tiles, 145 concrete, 150 rock and hills, 255 plain. */
    static final String WORLD_F = F + LIGHT
        + "in vec3 vN,vP,vC; in float vK; uniform vec4 uShadow; uniform vec3 uSkyLow,uSkyTop; uniform sampler2D uTex;\n"
        + "void main(){ if(uShadow.w>0.){ o=vec4(uInk*.25,uShadow.w); return; }\n"
        + " vec3 c=vC,n=normalize(vN); if(vK>180.&&vK<195.){ float g=grain2(vP.xy*.02+vP.z*.013,.0009),t=clamp((vP.y-2.)/120.,0.,1.)*5.; t=floor(t)+smoothstep(.42,.58,fract(t)*1.0+(g-.5)*.8); o=vec4(tooth(mix(uSkyLow,uSkyTop,min(1.,t/5.))),1.); return; }\n"
        + " if(vK>195.&&vK<230.){ o=vec4(tooth(c),1.); return; }\n"
        + " vec3 q=abs(n); vec2 u=q.y>.62?vP.xz:q.x>.62?vP.zy:vP.xy; float g=grain(vP,n),dist=length(vP-uEye),near=1.-smoothstep(25.,75.,dist),dry=0.;\n"
        + " if(vK<64.){}\n"
        + " else if(vK<120.){ vec3 l1=texture(uTex,vP.xy*.42+vP.z*.13).rgb,l2=texture(uTex,vP.zy*1.15+vP.x*.2).rgb; float lf=l1.g*.6+l2.b*.4; vec3 v=normalize(uEye-vP); if(dot(normalize(vN),v)<(lf-.36)*.8) discard; n=normalize(n+(vec3(l1.g,l2.g,l2.b)-.5)*1.3); }\n"
        + " else if(vK<132.){ float b=u.y*5.; dry=(1.-smoothstep(.03,.12,fract(b))*smoothstep(1.,.93,fract(b)))*near; }\n"
        + " else if(vK<142.&&vK>137.){ float r=vP.y*2.6,row=floor(r); float cx=(q.x>q.z?vP.z:vP.x)*2.2+mod(row,2.)*.5; dry=max(1.-smoothstep(.06,.16,fract(r)),(1.-smoothstep(.02,.07,abs(fract(cx)-.5)))*.8)*near; dry=max(dry,step(.62,texture(uTex,vec2(floor(cx)*.13,row*.19)).g)*.45*near); }\n"
        + " else if(vK<147.&&vK>142.){ if(q.y<.5) dry=(1.-smoothstep(.0,.14,fract(vP.y*1.6129+.06)))*.6*near; }\n"
        + " else if(vK<152.&&vK>147.){ vec3 h=texture(uTex,vP.xz*.013+vP.y*.01).rgb; n=normalize(n+(vec3(h.g,h.r,h.b)-.5)*.7); }\n"
        + " float l=shine(n); if(vK>120.) l-=.16*(1.-smoothstep(0.,1.4,vP.y)); if(vK>120.) g=.5+(g-.5)*(vK>147.&&vK<152.?1.:.30); if(vK>253.) g=.5; c=ink(c,l,g); c=mix(c,c*uInk,dry*.75);\n"
        + " o=vec4(tooth(haze(c,vP)),1.); }\n";

    static final String BODY_V = V
        + "layout(location=0) in vec3 aPos; layout(location=1) in vec4 aNor; layout(location=2) in vec4 aIdx;\n"
        + "uniform mat4 uVP; uniform vec4 uBone[39]; uniform float uGirth[13],uLength[13]; uniform vec4 uSlot[12]; uniform vec4 uShadow; uniform float uLine,uPush; uniform vec3 uEye;\n"
        + "out vec3 vN,vP,vL; out vec3 vC; flat out float vS;\n"
        + "void main(){ int b=int(aIdx.x+.5)*3; vec4 q=vec4(aPos,1.); vec3 p=vec3(dot(uBone[b],q),dot(uBone[b+1],q),dot(uBone[b+2],q));\n"
        + " vec3 n=aNor.xyz; vN=vec3(dot(uBone[b].xyz,n),dot(uBone[b+1].xyz,n),dot(uBone[b+2].xyz,n));\n"
        + " vL=aPos/vec3(uGirth[b/3],uLength[b/3],uGirth[b/3]); vS=aIdx.y; vC=uSlot[int(aIdx.y+.5)].rgb;\n"
        + " if(uShadow.w>0.){ p.xz-=uShadow.xz*max(p.y,0.); p.y=.02; }\n"
        + " if(uLine>0.){ float d=length(p-uEye); p+=normalize(vN)*uLine*d; p+=normalize(p-uEye)*uPush*(.12+.88*smoothstep(0.,.6*uPush/.3,p.y)); }\n"
        + " vP=p; gl_Position=uVP*vec4(p,1.); }\n";
    static final String BODY_F = F + LIGHT
        + "in vec3 vN,vP,vL,vC; flat in float vS; uniform vec4 uShadow; uniform vec4 uAlt; uniform int uPattern; uniform vec4 uD0,uD1,uSlot[12]; uniform float uFade,uLine,uGroundShade; uniform vec3 uNum; uniform float uDigits; uniform sampler2D uTex;\n"
        + "float dig(vec2 p,vec4 r){ if(p.x<0.||p.x>1.||p.y<0.||p.y>1.) return 0.; float d=texture(uTex,mix(r.xy,r.zw,p)).r; float w=max(fwidth(d),.03); return smoothstep(.5-w,.5+w,d); }\n"
        + "float edge(float v,float f){ float w=fwidth(v)*.8+1e-4; return smoothstep(-w,w,v-f); }\n"
        + "void main(){ if(uShadow.w>0.){ o=vec4(uInk*.25,uShadow.w); return; }\n"
        + " if(uLine>0.){ o=vec4(uInk*.22,uFade); return; }\n"
        + " vec3 c=vC; vec3 n=normalize(vN);\n"
        + " if(vS>1.5&&vS<2.5){\n"
        + "  float k=0.; if(uPattern==1) k=edge(sin(vL.z*42.+1.57),.0); else if(uPattern==2) k=edge(sin(vL.y*38.),0.); else if(uPattern==3) k=edge(vL.z,0.);\n"
        + "  else if(uPattern==4) k=1.-edge(abs(vL.z*.8+(vL.y-.2)*1.1),.055);\n"
        + "  else if(uPattern==6) k=1.-edge(abs(vL.y-.17-abs(vL.z)*.75),.038); else if(uPattern==7) k=edge(sin(vL.z*30.)*sin(vL.y*30.),0.); else if(uPattern==8) k=edge(cos(vL.z*82.),.82);\n"
        + "  else if(uPattern==9) k=1.-smoothstep(.02,.36,vL.y); else if(uPattern==10) k=edge(sin((vL.z+vL.y*.9)*36.),.1); else if(uPattern==11) k=abs(edge(vL.z,0.)-edge(vL.y,.2));\n"
        + "  c=mix(c,uAlt.rgb,k); vec3 trim=uSlot[3].rgb;\n"
        + "  float side=1.-edge(abs(vL.x),.018); if(abs(vL.z)>.12&&vL.y<.27) c=mix(c,mix(c,trim,.85),side); c=mix(c,c*.72,1.-smoothstep(.002,.006,abs(vL.y+.034)));\n"
        + "  if(vL.x>.05){ vec2 q=(vL.zy-vec2(-.085,.295))/vec2(.030,.036); float sh=max(abs(q.x)-.86,max(q.y-.8,abs(q.x)*.75-q.y-1.05)); float in1=1.-edge(sh,-.16),out1=1.-edge(sh,.08); c=mix(c,uNum,out1*.95); c=mix(c,mix(trim,uSlot[2].rgb,step(0.,q.x)*.75),in1); }\n"
        + "  if(vL.x<-.04){ vec2 p=vec2(vL.z/.30+.5,(.335-vL.y)/.25); float a; if(uDigits<1.5) a=dig(vec2((p.x-.5)/.56+.5,p.y),uD0); else a=max(dig(vec2((p.x-.235)/.56+.5,p.y),uD0),dig(vec2((p.x-.765)/.56+.5,p.y),uD1)); c=mix(c,uNum,a); }\n"
        + " }\n"
        + " float cloth=0.; if(vS>1.5&&vS<2.5){ cloth=1.; float w=.35+.65*smoothstep(.16,.0,vL.y)+.7*smoothstep(.12,.21,abs(vL.z))*smoothstep(.40,.24,vL.y); float a=vL.y*52.+2.2*sin(vL.z*17.+vL.x*11.)+vL.z*14.; n.y+=.34*w*cos(a*.72); n.z+=.12*w*sin(a*.5+vL.x*12.); }\n"
        + " else if(vS>8.5&&vS<9.5){ cloth=1.; n.y+=.20*cos(vL.y*70.+2.*sin(vL.z*30.)); c=mix(c,uSlot[3].rgb,1.-edge(vL.y,-.140)); c*=1.-.25*(1.-smoothstep(.002,.006,abs(vL.y+.138))); }\n"
        + " else if(vS>3.5&&vS<4.5){ cloth=1.; n.y+=.20*cos(vL.y*46.+2.4*sin(vL.x*24.+vL.z*9.)); n.x+=.14*sin(vL.z*40.+vL.y*12.); if(abs(vL.z)>.08) c=mix(c,uSlot[2].rgb,1.-edge(abs(vL.x),.020)); c*=1.-.25*(1.-smoothstep(.002,.006,abs(vL.y+.172))); }\n"
        + " else if(vS>4.5&&vS<5.5){ cloth=.6; c=mix(c,uSlot[3].rgb,edge(vL.y,-.092)*(1.-edge(vL.y,-.072))+edge(vL.y,-.122)*(1.-edge(vL.y,-.112))); float rb=fwidth(vL.z*420.); c*=1.-.10*(1.-smoothstep(.6,2.5,rb))*(.5+.5*sin(atan(vL.z,vL.x)*34.)); }\n"
        + " else if(vS>5.5&&vS<6.5){ float st=edge(sin((vL.x+vL.y*.55)*105.),.35)*step(.012,vL.x)*step(vL.x,.105)*step(.030,abs(vL.z))*step(-.062,vL.y); c=mix(c,uSlot[11].rgb,st); c*=1.-.35*(1.-smoothstep(.0015,.004,abs(vL.x-.150+vL.y*.35))); c*=.90+.10*smoothstep(-.09,-.05,vL.y); }\n"
        + " else if(vS>.5&&vS<1.5){ float a=vL.z*95.+vL.x*30.+4.*sin(vL.y*19.+vL.x*13.); float d=1.-smoothstep(.8,3.,fwidth(a)); n.z+=.34*d*cos(a); n.y+=.2*d*sin(a*.6); }\n"
        + " if(vS<.5&&vL.x>.19&&vL.y>.04&&vL.y<.16){ float q=vL.z/.070,my=.090+.030*q*q,th=.0105*(1.-q*q*.55),d=abs(vL.y-my)-th; float w=fwidth(vL.y)*.8+1e-4; float m=(1.-smoothstep(-w,w,d))*(1.-smoothstep(.94,1.,abs(q))); c=mix(c,c*vec3(.30,.14,.14),m); c*=1.-.10*(1.-smoothstep(0.,.018,abs(vL.y-my+.030)))*(1.-smoothstep(.2,.6,abs(q))); }\n"
        + " n=normalize(n); vec3 nn=normalize(vN); float g=grain(vL,abs(nn.x)>.6?vec3(1.,0.,0.):vec3(0.,0.,1.));\n"
        + " float l=shine(n)+.10; if(vS>1.5&&vS<3.5) l-=.22*smoothstep(.30,.44,vL.y); l-=.16*(1.-smoothstep(0.,.5,vP.y))*uGroundShade;\n"
        + " if(vS<.5&&vL.x>.12&&vL.y>.08&&vL.y<.24&&abs(vL.z)<.24){ vec2 k=(vec2(abs(vL.z),vL.y)-vec2(.150,.150))*vec2(19.,24.); c=mix(c,c*vec3(1.02,.74,.68),smoothstep(.35,.65,exp(-dot(k,k))*1.1+g*.5-.45)*.8); }\n"
        + " if(vS>7.5&&vS<8.5) c=mix(c,uPaper,.0); else c=ink(c,l,g);\n"
        + " o=vec4(tooth(c),uFade); }\n";

    static final String GRASS_V = V + "layout(location=0) in vec3 aPos; uniform mat4 uVP; out vec3 vP; void main(){ vP=aPos; gl_Position=uVP*vec4(aPos,1.); }\n";
    static final String GRASS_F = F + LIGHT
        + "in vec3 vP; uniform vec3 uA,uB,uOut,uLine; uniform float uCross; uniform sampler2D uTex;\n"
        + "const vec2 H=vec2(40.,26.);\n"
        + "float ln(float d){ float w=max(fwidth(d),.0001); float h=.065; return clamp((h-d)/w+.5,0.,1.)*min(1.,h*2.4/w); }\n"
        + "float bx(vec2 p,float d,float w){ return p.x<=H.x+.065? abs(max(H.x-d-p.x,p.y-w)) : 9.; }\n"
        + "void main(){ vec2 p=vP.xz,q=abs(p); vec3 n1=texture(uTex,p*.045).rgb,n2=texture(uTex,p*.31).rgb;\n"
        + " vec2 e=q-H; float outside=max(e.x,e.y);\n"
        + " float st=sin((p.x+40.)*3.14159/5.+(texture(uTex,p*.35).b-.5)*.22); float w=fwidth(p.x)*.8; st=smoothstep(-w-.02,w+.02,st);\n"
        + " vec3 g=mix(uA,uB,st); float cr=sin(p.y*3.14159/5.2+1.57); g*=1.+uCross*(smoothstep(-.10,.10,cr)-.5); \n"
        + " float worn=(1.-smoothstep(0.,5.5,length(vec2(q.x-38.6,p.y)*vec2(1.,.62))))*.34+(1.-smoothstep(0.,2.4,length(p)))*.16;\n"
        + " float gr=grain(vP,vec3(0.,1.,0.)); g=mix(g,vec3(.78,.66,.42),smoothstep(.40,.60,worn*1.1+(gr-.5)*.7)*.7); g=mix(g,g*.945,smoothstep(.55,.75,gr*.6+n1.g*.45));\n"
        + " float l=0.; if(outside<.3){\n"
        + "  l=max(l,ln(abs(outside))); if(q.y<H.y) l=max(l,ln(q.x)); float r=length(p); l=max(l,ln(abs(r-6.8))); l=max(l,1.-smoothstep(.16,.2,r));\n"
        + "  if(outside<.065){ l=max(l,ln(bx(q,11.5,13.5))); l=max(l,ln(bx(q,4.2,6.6))); }\n"
        + "  float s=length(vec2(q.x-31.8,p.y)); l=max(l,1.-smoothstep(.14,.18,s)); if(q.x<28.5) l=max(l,ln(abs(s-5.6)));\n"
        + "  if(outside<0.) l=max(l,ln(abs(length(H-q)-.9))); }\n"
        + " g=mix(g,uLine,l*(.86+.14*n2.b));\n"
        + " float far=smoothstep(2.9,3.6,max(e.x,e.y-(-.5))); vec3 ou=uOut*(.92+.16*n1.g); g=mix(g,ou,far);\n"
        + " vec3 c=haze(g*uSunCol,vP); float vg=smoothstep(30.,64.,length(p*vec2(.85,1.15))); c=mix(c,c*mix(vec3(1.),uInk,.35),smoothstep(.40,.60,vg*.7+(gr-.5)*.6)); o=vec4(tooth(c),1.); }\n";

    static final String BALL_V = V
        + "layout(location=0) in vec3 aPos; layout(location=1) in vec4 aNor; layout(location=2) in vec4 aCol; uniform mat4 uVP; uniform vec4 uRot[3]; uniform vec4 uAt; uniform vec4 uShadow; uniform float uLine; uniform vec3 uEye; out vec3 vN,vP,vL;\n"
        + "void main(){ vL=aNor.xyz; vN=vec3(dot(uRot[0].xyz,aNor.xyz),dot(uRot[1].xyz,aNor.xyz),dot(uRot[2].xyz,aNor.xyz)); vec3 p=uAt.xyz+vN*(uAt.w+uLine); if(uShadow.w>0.){ p.xz-=uShadow.xz*p.y; p.y=.025; } if(uLine>0.) p+=normalize(p-uEye)*uAt.w*1.05; vP=p; gl_Position=uVP*vec4(p,1.); }\n";
    static final String BALL_F = F + LIGHT
        + "in vec3 vN,vP,vL; uniform vec4 uShadow; uniform vec3 uBase,uDark,uAcc; uniform float uLine; uniform int uStyle; const float A=.5257311,B=.8506508,C=.3568221,D=.9341724,E=.5773503;\n"
        + "const vec3 H[10]=vec3[10](vec3(E),vec3(-E,E,E),vec3(E,-E,E),vec3(E,E,-E),vec3(C,0.,D),vec3(-C,0.,D),vec3(0.,D,C),vec3(0.,D,-C),vec3(D,C,0.),vec3(D,-C,0.));\n"
        + "void main(){ if(uShadow.w>0.){ o=vec4(uInk*.25,uShadow.w); return; } if(uLine>0.){ o=vec4(uInk*.18,1.); return; } vec3 e=normalize(vL),q=abs(e); float d=max(max(dot(q,vec3(0.,A,B)),dot(q,vec3(A,B,0.))),dot(q,vec3(B,0.,A)));\n"
        + " float w=fwidth(d); float k=smoothstep(.935-w,.935+w,d); float seam=(1.-smoothstep(0.,.012,abs(d-.80)))*.10; vec3 c; float a=length(e.xz)>.02?atan(e.z,e.x):0.;\n"
        + " if(uStyle==1){ float s=mod(floor(a/6.2832*6.+3.),3.); c=s<.5?uBase:s<1.5?uDark:uAcc; c=mix(c,uBase,smoothstep(.955,.965,q.y)); }\n"
        + " else if(uStyle==2){ c=mix(uBase,uDark,smoothstep(.905-w,.905+w,d)); c=mix(c,uAcc,smoothstep(.965-w,.965+w,d)); }\n"
        + " else if(uStyle==3){ float s=sin(a*3.+e.y*5.); c=mix(uBase,uDark,smoothstep(-.06,.06,s)); c=mix(c,uAcc,smoothstep(.80,.86,s)); }\n"
        + " else if(uStyle==4){ float s=sin(a*4.)*sin(asin(clamp(e.y,-1.,1.))*6.); c=mix(uBase,uDark,smoothstep(-.05,.05,s)); }\n"
        + " else if(uStyle==5){ c=mix(uBase,uDark,smoothstep(-.02,.02,e.y)); c=mix(c,uAcc,1.-smoothstep(.15,.17,q.y)); }\n"
        + " else if(uStyle==6){ float s=sin(e.x*7.+sin(e.y*5.)*2.)+sin(e.z*6.+e.x*4.+1.); c=mix(uBase,uDark,smoothstep(.1,.5,s)); c=mix(c,uAcc,smoothstep(.95,1.3,s)); }\n"
        + " else { seam=0.; float h1=0.,h2=0.,h; for(int i=0;i<10;i++){ h=dot(q,H[i]); if(h>h1){ h2=h1; h1=h; } else h2=max(h2,h); }\n"
        + "  float p5=d/1.02654,g=p5-h1,m=max(fwidth(h1),fwidth(p5))+.0015; c=mix(uBase,uDark,smoothstep(-m,m,g)); if(g<0.) c*=1.-.42*(1.-smoothstep(.007,.007+m*2.,min(h1-h2,-g))); }\n"
        + " c-=seam; vec3 n=normalize(vN); o=vec4(tooth(ink(c,shine(n)+.16,grain(vP,vec3(0.,0.,1.)))),1.); }\n";

    static final String FX_V = V + "layout(location=0) in vec3 aPos; layout(location=1) in vec3 aUv; layout(location=2) in vec4 aCol; uniform mat4 uVP; out vec3 vU; out vec4 vC; void main(){ vU=aUv; vC=aCol; gl_Position=uVP*vec4(aPos,1.); }\n";
    static final String FX_F = F
        + "in vec3 vU; in vec4 vC; void main(){ float k=floor(vU.z+.001),t=fract(vU.z+.001)/.9; float r=length(vU.xy),a=1.;\n"
        + " if(k<.5){ float w=fwidth(r)*1.2; float th=.10+.14*t; a=(1.-smoothstep(1.-w,1.,r))*smoothstep(1.-th-w,1.-th,r)+.16*(1.-smoothstep(.85,1.,r)); }\n"
        + " else if(k<1.5){ a=1.-smoothstep(min(t,.99),1.,r); }\n"
        + " else if(k<2.5){ vec2 p=vU.xy; float d=max(abs(p.y)-(.75-p.x*.75)*.8,-p.x-.25+abs(p.y)*-.35); float w=fwidth(d); a=1.-smoothstep(-w,w,d); }\n"
        + " o=vec4(vC.rgb,vC.a*a); if(o.a<.004) discard; }\n";

    static final String NET_V = V
        + "layout(location=0) in vec3 aPos; layout(location=1) in vec4 aNor; layout(location=2) in vec4 aCol; uniform mat4 uVP; uniform vec4 uHit; uniform float uTime; out vec2 vU; out vec3 vP;\n"
        + "void main(){ vec3 p=aPos; float f=aCol.r; float d=length(p-uHit.xyz); p.x+=sign(p.x)*uHit.w*exp(-d*d*.55)*f; p.x+=sin(uTime*1.3+p.z*1.7+p.y)*.012*f; vP=p; vU=vec2(aCol.g*255.,aCol.b*255.)/16.+aNor.xy*0.; gl_Position=uVP*vec4(p,1.); }\n";
    static final String NET_F = F
        + "in vec2 vU; in vec3 vP; uniform vec4 uTint; void main(){ vec2 g=abs(fract(vU*2.)-.5)*2.; vec2 w=fwidth(vU*2.)*2.; vec2 l=smoothstep(1.-.10-w,vec2(1.),g); float a=max(l.x,l.y); a=mix(a,.22,clamp(max(w.x,w.y)-.5,0.,1.)); o=vec4(uTint.rgb,a*uTint.a); if(o.a<.01) discard; }\n";

    /** Lettering on the boards round the pitch. */
    static final String SIGN_V = V + "layout(location=0) in vec3 aPos; layout(location=1) in vec3 aUv; layout(location=2) in vec4 aCol; uniform mat4 uVP; out vec2 vU; out vec4 vC; void main(){ vU=aUv.xy; vC=aCol; gl_Position=uVP*vec4(aPos,1.); }\n";
    static final String SIGN_F = F + "in vec2 vU; in vec4 vC; uniform sampler2D uTex; uniform vec3 uTint; void main(){ float d=texture(uTex,vU).r,w=max(fwidth(d)*.75,.004); float a=smoothstep(.5-w,.5+w,d); if(a<.01) discard; o=vec4(vC.rgb*uTint,a); }\n";

    static final String UI_V = V
        + "layout(location=0) in vec2 aPos; layout(location=1) in vec4 aUv; layout(location=2) in vec4 aPar; layout(location=3) in vec4 aCol; uniform vec4 uScale; out vec4 vU,vA; out vec4 vC;\n"
        + "void main(){ vU=aUv; vA=aPar; vC=aCol; gl_Position=vec4(aPos*uScale.xy+uScale.zw,0.,1.); }\n";
    static final String UI_F = F
        + "in vec4 vU,vA; in vec4 vC; uniform sampler2D uTex; uniform float uPx;\n"
        + "void main(){ float a; if(vA.w>.5){ float d=texture(uTex,vU.xy).r; float w=max(fwidth(d)*.75,.004); a=smoothstep(.5-vA.x-w,.5-vA.x+w,d); }\n"
        + " else { vec2 q=abs(vU.xy)-vU.zw+vA.x; float d=length(max(q,0.))+min(max(q.x,q.y),0.)-vA.x; float s=max(vA.z,uPx*.5); a=clamp(.5-d/(2.*s),0.,1.); if(vA.z>uPx) a=a*a*(3.-2.*a); if(vA.y>0.) a*=clamp(.5+(d+vA.y)/(2.*s),0.,1.); }\n"
        + " vec3 c=vC.rgb; if(vA.w<.5&&vA.y<=0.&&vA.z<=0.&&vU.w>20.){ float t=vU.y/vU.w; vec2 q=abs(vU.xy)-vU.zw+vA.x; float d=length(max(q,0.))+min(max(q.x,q.y),0.)-vA.x; c*=1.05-.09*t; c+=(1.-smoothstep(1.2,3.4,-d))*max(0.,-t)*.16; c-=(1.-smoothstep(1.5,5.,-d))*max(0.,t)*.10; }\n"
        + " o=vec4(c,vC.a*a); if(o.a<.003) discard; }\n";

    static final String LOGO_V = V + "layout(location=0) in vec2 aPos; uniform vec4 uAt; out vec2 vU; void main(){ vU=aPos; gl_Position=vec4(uAt.xy+aPos*uAt.zw,0.,1.); }\n";
    static final String LOGO_F = F + "in vec2 vU; uniform sampler2D uTex; void main(){ o=texture(uTex,vU); if(o.a<.003) discard; }\n";
}
