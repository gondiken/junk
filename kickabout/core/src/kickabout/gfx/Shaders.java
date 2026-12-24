package kickabout.gfx;

final class Shaders {
    private Shaders() {}
    private static final String V = "#version 300 es\nprecision highp float;\n";
    private static final String F = "#version 300 es\nprecision highp float;\nout vec4 o;\n";

    private static final String LIGHT =
        "uniform vec3 uSun,uSunCol,uAmb,uGround,uFog,uEye; uniform float uFogFar;\n"
        + "vec3 lit(vec3 c,vec3 n,float wrap){ float d=max(0.,(dot(n,uSun)+wrap)/(1.+wrap)); vec3 a=mix(uGround,uAmb,n.y*.5+.5); return c*(a+uSunCol*d); }\n"
        + "vec3 haze(vec3 c,vec3 p){ float d=length(p-uEye); return mix(c,uFog,smoothstep(70.,uFogFar,d)*.72); }\n"
        + "vec3 grade(vec3 c){ c=clamp(c,0.,1.); float l=dot(c,vec3(.3,.59,.11)); c=mix(vec3(l),c,1.10); c=clamp(c,0.,1.); return mix(c,c*c*(3.-2.*c),.30); }\n";

    static final String WORLD_V = V
        + "layout(location=0) in vec3 aPos; layout(location=1) in vec4 aNor; layout(location=2) in vec4 aCol;\n"
        + "uniform mat4 uVP; uniform float uTime,uCheer; uniform vec4 uShadow; out vec3 vN,vP,vC; out float vK;\n"
        + "void main(){ vec3 p=aPos; float k=aCol.a*255.; vC=aCol.rgb; vN=aNor.xyz; vK=k;\n"
        + " if(k<64.){ float ph=k*.37+p.x*3.1+p.z*1.7; float j=sin(uTime*(2.+fract(k*.31))+ph)*.015; j+=max(0.,sin(uTime*7.5+k*1.9))*.30*uCheer; p.y+=j; }\n"
        + " else if(k<120.){ float s=sin(uTime*.9+p.x*.35+p.z*.2)*.05*max(0.,p.y-1.5)*.35; p.x+=s; }\n"
        + " if(uShadow.w>0.){ p.xz-=uShadow.xz*p.y; p.y=.015; }\n"
        + " vP=p; gl_Position=uVP*vec4(p,1.); }\n";
    static final String WORLD_F = F + LIGHT
        + "in vec3 vN,vP,vC; in float vK; uniform vec4 uShadow;\n"
        + "void main(){ if(uShadow.w>0.){ o=vec4(0.02,0.05,0.10,uShadow.w); return; }\n"
        + " vec3 c=vC; if(vK<180.||vK>230.) c=grade(haze(lit(vC,normalize(vN),.35),vP)); o=vec4(c,1.); }\n";

    static final String BODY_V = V
        + "layout(location=0) in vec3 aPos; layout(location=1) in vec4 aNor; layout(location=2) in vec4 aIdx;\n"
        + "uniform mat4 uVP; uniform vec4 uBone[39]; uniform vec4 uSlot[12]; uniform vec4 uShadow;\n"
        + "out vec3 vN,vP,vL; out vec3 vC; flat out float vS;\n"
        + "void main(){ int b=int(aIdx.x+.5)*3; vec4 q=vec4(aPos,1.); vec3 p=vec3(dot(uBone[b],q),dot(uBone[b+1],q),dot(uBone[b+2],q));\n"
        + " vec3 n=aNor.xyz; vN=vec3(dot(uBone[b].xyz,n),dot(uBone[b+1].xyz,n),dot(uBone[b+2].xyz,n));\n"
        + " vL=aPos; vS=aIdx.y; vC=uSlot[int(aIdx.y+.5)].rgb;\n"
        + " if(uShadow.w>0.){ p.xz-=uShadow.xz*max(p.y,0.); p.y=.02; }\n"
        + " vP=p; gl_Position=uVP*vec4(p,1.); }\n";
    static final String BODY_F = F + LIGHT
        + "in vec3 vN,vP,vL,vC; flat in float vS; uniform vec4 uShadow; uniform vec4 uAlt; uniform int uPattern; uniform vec4 uD0,uD1; uniform vec3 uNum; uniform float uDigits; uniform sampler2D uTex;\n"
        + "float dig(vec2 p,vec4 r){ if(p.x<0.||p.x>1.||p.y<0.||p.y>1.) return 0.; float d=texture(uTex,mix(r.xy,r.zw,p)).r; float w=max(fwidth(d),.03); return smoothstep(.5-w,.5+w,d); }\n"
        + "float edge(float v,float f){ float w=fwidth(v)*.8+1e-4; return smoothstep(-w,w,v-f); }\n"
        + "void main(){ if(uShadow.w>0.){ o=vec4(0.02,0.05,0.10,uShadow.w); return; }\n"
        + " vec3 c=vC; vec3 n=normalize(vN);\n"
        + " if(vS>1.5&&vS<2.5){\n"
        + "  float k=0.; if(uPattern==1) k=edge(sin(vL.z*42.+1.57),.0); else if(uPattern==2) k=edge(sin(vL.y*38.),0.); else if(uPattern==3) k=edge(vL.z,0.);\n"
        + "  else if(uPattern==4) k=1.-edge(abs(vL.z*.8+(vL.y-.2)*1.1),.055);\n"
        + "  else if(uPattern==6) k=1.-edge(abs(vL.y-.17-abs(vL.z)*.75),.038); else if(uPattern==7) k=edge(sin(vL.z*30.)*sin(vL.y*30.),0.); else if(uPattern==8) k=edge(cos(vL.z*82.),.82);\n"
        + "  else if(uPattern==9) k=1.-smoothstep(.02,.36,vL.y); else if(uPattern==10) k=edge(sin((vL.z+vL.y*.9)*36.),.1); else if(uPattern==11) k=abs(edge(vL.z,0.)-edge(vL.y,.2));\n"
        + "  c=mix(c,uAlt.rgb,k);\n"
        + "  if(vL.x<-.04){ vec2 p=vec2(vL.z/.30+.5,(.335-vL.y)/.25); float a; if(uDigits<1.5) a=dig(vec2((p.x-.5)/.56+.5,p.y),uD0); else a=max(dig(vec2((p.x-.235)/.56+.5,p.y),uD0),dig(vec2((p.x-.765)/.56+.5,p.y),uD1)); c=mix(c,uNum,a); }\n"
        + " }\n"
        + " vec3 v=normalize(uEye-vP); float rim=pow(1.-max(0.,dot(n,v)),3.);\n"
        + " float ao=mix(.70,1.,smoothstep(0.,.62,vP.y)); if(vS>1.5&&vS<3.5) ao*=1.-.30*smoothstep(.30,.44,vL.y); if(vS<.5) ao*=.90+.10*smoothstep(-.2,.3,n.y);\n"
        + " vec3 l=lit(c,n,.38)*ao*1.05+uSunCol*rim*.22*(.35+.65*max(0.,n.y)); if(vS>.5&&vS<1.5) l+=uSunCol*pow(max(0.,dot(reflect(-uSun,n),v)),10.)*.10; if(vS>7.5&&vS<8.5) l=c+pow(max(0.,dot(reflect(-uSun,n),v)),24.)*.5;\n"
        + " o=vec4(grade(l),1.); }\n";

    static final String GRASS_V = V + "layout(location=0) in vec3 aPos; uniform mat4 uVP; out vec3 vP; void main(){ vP=aPos; gl_Position=uVP*vec4(aPos,1.); }\n";
    static final String GRASS_F = F + LIGHT
        + "in vec3 vP; uniform vec3 uA,uB,uOut,uLine; uniform float uCross; uniform sampler2D uTex;\n"
        + "const vec2 H=vec2(40.,26.);\n"
        + "float ln(float d){ float w=max(fwidth(d),.0001); float h=.065; return clamp((h-d)/w+.5,0.,1.)*min(1.,h*2.4/w); }\n"
        + "float bx(vec2 p,float d,float w){ return p.x<=H.x+.065? abs(max(H.x-d-p.x,p.y-w)) : 9.; }\n"
        + "void main(){ vec2 p=vP.xz,q=abs(p); vec3 n1=texture(uTex,p*.045).rgb,n2=texture(uTex,p*.31).rgb;\n"
        + " vec2 e=q-H; float outside=max(e.x,e.y);\n"
        + " float st=sin((p.x+40.)*3.14159/5.); float w=fwidth(p.x)*.8; st=smoothstep(-w-.08,w+.08,st);\n"
        + " vec3 g=mix(uA,uB,st); float cr=sin(p.y*3.14159/5.2+1.57); g*=1.+uCross*(smoothstep(-.10,.10,cr)-.5); g*=.91+.18*n1.r; g*=.94+.12*n2.g;\n"
        + " vec3 bl=texture(uTex,p*vec2(2.6,1.5)).rgb,b2=texture(uTex,p.yx*vec2(.9,1.3)).rgb; g*=.86+.17*bl.b+.11*b2.g; g=mix(g,g*vec3(1.10,1.05,.78),smoothstep(.55,.9,n1.g)*.35);\n"
        + " float worn=(1.-smoothstep(0.,5.5,length(vec2(q.x-38.6,p.y)*vec2(1.,.62))))*.30+(1.-smoothstep(0.,2.4,length(p)))*.10; g=mix(g,vec3(.62,.55,.36),worn*(.45+.75*n2.r));\n"
        + " float l=0.; if(outside<.3){\n"
        + "  l=max(l,ln(abs(outside))); if(q.y<H.y) l=max(l,ln(q.x)); float r=length(p); l=max(l,ln(abs(r-6.8))); l=max(l,1.-smoothstep(.16,.2,r));\n"
        + "  if(outside<.065){ l=max(l,ln(bx(q,11.5,13.5))); l=max(l,ln(bx(q,4.2,6.6))); }\n"
        + "  float s=length(vec2(q.x-31.8,p.y)); l=max(l,1.-smoothstep(.14,.18,s)); if(q.x<28.5) l=max(l,ln(abs(s-5.6)));\n"
        + "  if(outside<0.) l=max(l,ln(abs(length(H-q)-.9))); }\n"
        + " g=mix(g,uLine,l*(.80+.16*n2.b));\n"
        + " float far=smoothstep(2.9,3.6,max(e.x,e.y-(-.5))); vec3 ou=uOut*(.92+.16*n1.g); g=mix(g,ou,far);\n"
        + " vec3 c=haze(g*(mix(uGround,uAmb,1.)+uSunCol*uSun.y),vP); c*=1.05-.20*smoothstep(12.,62.,length(p*vec2(.85,1.15))); c=grade(c); c=mix(vec3(dot(c,vec3(.3,.59,.11))),c,.80); o=vec4(c,1.); }\n";

    static final String BALL_V = V
        + "layout(location=0) in vec3 aPos; layout(location=1) in vec4 aNor; layout(location=2) in vec4 aCol; uniform mat4 uVP; uniform vec4 uRot[3]; uniform vec4 uAt; uniform vec4 uShadow; out vec3 vN,vP,vL;\n"
        + "void main(){ vL=aNor.xyz; vN=vec3(dot(uRot[0].xyz,aNor.xyz),dot(uRot[1].xyz,aNor.xyz),dot(uRot[2].xyz,aNor.xyz)); vec3 p=uAt.xyz+vN*uAt.w; if(uShadow.w>0.){ p.xz-=uShadow.xz*p.y; p.y=.025; } vP=p; gl_Position=uVP*vec4(p,1.); }\n";
    static final String BALL_F = F + LIGHT
        + "in vec3 vN,vP,vL; uniform vec4 uShadow; uniform vec3 uBase,uInk,uAcc; uniform int uStyle; const float A=.5257311,B=.8506508,C=.3568221,D=.9341724,E=.5773503;\n"
        + "const vec3 H[10]=vec3[10](vec3(E),vec3(-E,E,E),vec3(E,-E,E),vec3(E,E,-E),vec3(C,0.,D),vec3(-C,0.,D),vec3(0.,D,C),vec3(0.,D,-C),vec3(D,C,0.),vec3(D,-C,0.));\n"
        + "void main(){ if(uShadow.w>0.){ o=vec4(0.02,0.05,0.10,uShadow.w); return; } vec3 e=normalize(vL),q=abs(e); float d=max(max(dot(q,vec3(0.,A,B)),dot(q,vec3(A,B,0.))),dot(q,vec3(B,0.,A)));\n"
        + " float w=fwidth(d); float k=smoothstep(.935-w,.935+w,d); float seam=(1.-smoothstep(0.,.012,abs(d-.80)))*.10; vec3 c; float a=length(e.xz)>.02?atan(e.z,e.x):0.;\n"
        + " if(uStyle==1){ float s=mod(floor(a/6.2832*6.+3.),3.); c=s<.5?uBase:s<1.5?uInk:uAcc; c=mix(c,uBase,smoothstep(.955,.965,q.y)); }\n"
        + " else if(uStyle==2){ c=mix(uBase,uInk,smoothstep(.905-w,.905+w,d)); c=mix(c,uAcc,smoothstep(.965-w,.965+w,d)); }\n"
        + " else if(uStyle==3){ float s=sin(a*3.+e.y*5.); c=mix(uBase,uInk,smoothstep(-.06,.06,s)); c=mix(c,uAcc,smoothstep(.80,.86,s)); }\n"
        + " else if(uStyle==4){ float s=sin(a*4.)*sin(asin(clamp(e.y,-1.,1.))*6.); c=mix(uBase,uInk,smoothstep(-.05,.05,s)); }\n"
        + " else if(uStyle==5){ c=mix(uBase,uInk,smoothstep(-.02,.02,e.y)); c=mix(c,uAcc,1.-smoothstep(.15,.17,q.y)); }\n"
        + " else if(uStyle==6){ float s=sin(e.x*7.+sin(e.y*5.)*2.)+sin(e.z*6.+e.x*4.+1.); c=mix(uBase,uInk,smoothstep(.1,.5,s)); c=mix(c,uAcc,smoothstep(.95,1.3,s)); }\n"
        + " else { seam=0.; float h1=0.,h2=0.,h; for(int i=0;i<10;i++){ h=dot(q,H[i]); if(h>h1){ h2=h1; h1=h; } else h2=max(h2,h); }\n"
        + "  float p5=d/1.02654,g=p5-h1,m=max(fwidth(h1),fwidth(p5))+.0015; c=mix(uBase,uInk,smoothstep(-m,m,g)); if(g<0.) c*=1.-.42*(1.-smoothstep(.007,.007+m*2.,min(h1-h2,-g))); }\n"
        + " c-=seam; vec3 n=normalize(vN),v=normalize(uEye-vP); o=vec4(grade(lit(c,n,.5)*1.04+uSunCol*pow(max(0.,dot(reflect(-uSun,n),v)),18.)*.16),1.); }\n";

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
        + " o=vec4(vC.rgb,vC.a*a); if(o.a<.003) discard; }\n";

    static final String LOGO_V = V + "layout(location=0) in vec2 aPos; uniform vec4 uAt; out vec2 vU; void main(){ vU=aPos; gl_Position=vec4(uAt.xy+aPos*uAt.zw,0.,1.); }\n";
    static final String LOGO_F = F + "in vec2 vU; uniform sampler2D uTex; void main(){ o=texture(uTex,vU); if(o.a<.003) discard; }\n";
}
