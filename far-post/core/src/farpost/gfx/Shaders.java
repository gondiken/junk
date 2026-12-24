package farpost.gfx;

/**
 * Everything is drawn as if printed from carved blocks: a few flat tones with a cut edge between them, cool shadows,
 * graded skies, ink lines round whatever matters, and the grain of wood and paper through the lot.
 */
final class Shaders {
    private Shaders() {}
    private static final String V = "#version 300 es\nprecision highp float;\n";
    private static final String F = "#version 300 es\nprecision highp float;\nprecision highp sampler2DShadow;\nout vec4 o;\n";

    /** The sky in any direction; distant things fade into it, so the horizon never shows a seam. */
    private static final String SKY =
        "uniform vec3 uSkyTop,uSkyMid,uSkyLow,uSun,uSunCol,uGlow; uniform float uNight;\n"
        + "vec3 skyBase(vec3 d){ float y=max(d.y,0.); vec3 c=mix(uSkyLow,uSkyMid,smoothstep(0.,.20,y)); c=mix(c,uSkyTop,smoothstep(.12,.75,y));\n"
        + " float s=max(0.,dot(d,normalize(vec3(uSun.x,max(uSun.y*.55,.06),uSun.z)))); c+=uGlow*(pow(s,6.)*.20+pow(s,48.)*.35)*(1.-uNight); return c; }\n";

    private static final String LIGHT = SKY
        + "uniform vec3 uAmb,uGround,uEye; uniform float uHaze; uniform sampler2DShadow uShade; uniform mat4 uShVP;\n"
        + "float shade(vec3 p,vec3 n){ vec4 q=uShVP*vec4(p+n*.035,1.); vec3 s=q.xyz*.5+.5; if(s.x<.004||s.y<.004||s.x>.996||s.y>.996||s.z>1.) return 1.;\n"
        + " s.z-=.0012; const float t=1./2048.; float a=texture(uShade,s+vec3(-t,-t*.5,0.))+texture(uShade,s+vec3(t*.5,-t,0.))+texture(uShade,s+vec3(t,t*.5,0.))+texture(uShade,s+vec3(-t*.5,t,0.)); return a*.25; }\n"
        // Two printed tones with a little grading inside each; shade leans to indigo.
        + "const vec3 INK=vec3(.085,.095,.175);\n"
        + "vec3 lit(vec3 c,vec3 n,float wrap,float sh){ float d=max(0.,(dot(n,uSun)+wrap)/(1.+wrap))*sh; float k=.84*smoothstep(.26,.38,d)+.16*d; vec3 a=mix(uGround,uAmb,.35+.65*(n.y*.5+.5)); float lum=dot(c,vec3(.3,.59,.11)); vec3 dark=mix(c,vec3(lum),.10)*a*mix(vec3(.74,.80,1.06),vec3(1.),k); return dark+c*uSunCol*k; }\n"
        + "vec3 haze(vec3 c,vec3 p){ vec3 r=p-uEye; float d=length(r); float f=1.-exp(-max(0.,d-30.)*uHaze); vec3 dir=r/d; dir.y=max(dir.y,.0)*.6+.02; return mix(c,skyBase(normalize(dir)),f); }\n"
        + "vec3 film(vec3 c){ c=max(c,0.); c=c*(1.+c*.10)/(1.+c*.20); float g=dot(c,vec3(.3,.59,.11)); c=mix(vec3(g),c,.94); return INK*.55*(1.-min(g*2.2,1.))+c*vec3(1.,.985,.945); }\n";

    static final String SKY_V = V + "layout(location=0) in vec3 aPos; out vec2 vP; void main(){ vP=aPos.xy; gl_Position=vec4(aPos.xy,.9999,1.); }\n";
    /** A graded wash, darkest at the very top, flat clouds with cut edges, and the grain of the block. */
    static final String SKY_F = F + SKY
        + "in vec2 vP; uniform vec3 uRight,uUp,uFwd; uniform float uTime,uCloud,uAurora; uniform vec3 uCloudCol; uniform sampler2D uTex;\n"
        + "float h(vec2 p){ return fract(sin(dot(p,vec2(127.1,311.7)))*43758.5453); }\n"
        + "float puff(vec2 a,float t){ return texture(uTex,vec2(a.x*.32+t,a.y*1.15)).r*.60+texture(uTex,vec2(a.x*.95+t*1.6,a.y*2.6+.4)).r*.27+texture(uTex,vec2(a.x*2.7+t*2.,a.y*5.2)).g*.13; }\n"
        + "void main(){ vec3 d=normalize(uFwd+uRight*vP.x+uUp*vP.y); vec3 c=skyBase(d); float az=atan(d.x,-d.z); vec2 a=vec2(az*.62,d.y); float t=uTime*.0009;\n"
        + " float grain=texture(uTex,vec2(az*.23,d.y*7.+.05*sin(az*9.))).g+.5*texture(uTex,vec2(az*.5,d.y*23.)).b; c*=.955+.055*grain; c=mix(c,uSkyTop*.80,smoothstep(.42,.95,d.y+.06*texture(uTex,vec2(az*.4,.2)).r)*.55);\n"
        + " vec3 sd=normalize(uSun);\n"
        + " if(uNight>.01){ vec2 g=vec2(az*26.,d.y*30.); vec2 i=floor(g); float r=h(i); vec2 f=fract(g)-.5-vec2(h(i+7.)-.5,h(i+13.)-.5)*.6; float s=(1.-smoothstep(.045*r,.045*r+.03,length(f)))*step(.80,r); c=mix(c,vec3(.98,.95,.84),s*uNight*smoothstep(.02,.2,d.y)); }\n"
        + " if(uAurora>.01){ for(int k=0;k<3;k++){ float o=float(k); float w=.17+.13*o+.05*sin(az*2.3+o*1.9+uTime*.04)+.03*sin(az*6.1-uTime*.05+o); float x=d.y-w; float ray=.55+.45*smoothstep(.44,.56,texture(uTex,vec2(az*2.1+o*.37+uTime*.0015,o*.3+d.y*.05)).b); float b=smoothstep(-.008,.004,x)*(1.-smoothstep(.0,.13+.05*o,x)); c=mix(c,mix(vec3(.35,.86,.66),vec3(.52,.42,.80),clamp(x*8.+o*.25,0.,1.)),b*ray*uAurora*.72*(1.-.22*o)); } }\n"
        // Sun or moon: a plain disc.
        + " float s=dot(d,sd); float disc=smoothstep(.99860,.99868,s); if(uNight<.5) c=mix(c,mix(vec3(1.,.97,.88),uGlow,.35),disc); else c=mix(c,vec3(.97,.94,.82),smoothstep(.99890,.99898,s)); c+=uGlow*.10*smoothstep(.95,1.,s)*(1.-uNight);\n"
        + " if(d.y>.0){ float n=puff(a,t); float e0=1.-uCloud; for(int k=0;k<2;k++){ float o=float(k)*.055; float e=smoothstep(e0+o,e0+o+.012,n); float under=clamp((puff(a+vec2(0.,.028),t)-n)*9.+.5,0.,1.); vec3 k0=mix(uCloudCol,mix(uSkyMid,uSkyTop,.25),k==0?.42:.42*(1.-smoothstep(.42,.56,1.-under))); c=mix(c,k0*(.97+.03*grain),e*smoothstep(.015,.10,d.y)*(k==0?.72:.88)); } }\n"
        + " o=vec4(c,1.); }\n";

    /** Kinds, from the colour's alpha: under 64 crowd, 100 leaves, 150 water, 200 glowing, 210 dark window, 255 plain. */
    static final String WORLD_V = V
        + "layout(location=0) in vec3 aPos; layout(location=1) in vec4 aNor; layout(location=2) in vec4 aCol;\n"
        + "uniform mat4 uVP,uM; uniform float uTime,uCheer; out vec3 vN,vP,vC; flat out float vK,vM;\n"
        + "void main(){ vec3 p=(uM*vec4(aPos,1.)).xyz; float k=floor(aCol.a*255.+.5); vC=aCol.rgb; vN=mat3(uM)*aNor.xyz; vK=k; vM=floor(aNor.w*127.+.5);\n"
        + " if(k<64.){ float ph=k*.37+p.x*3.1+p.z*1.7; p.y+=sin(uTime*(1.2+fract(k*.31))+ph)*.012+max(0.,sin(uTime*7.+k*1.9))*.26*uCheer; }\n"
        + " else if(k<120.){ float s=sin(uTime*.9+p.x*.35+p.z*.2)+.5*sin(uTime*1.7+p.x*.9); p.x+=s*.035*clamp((p.y-1.2)*.35,0.,1.6); p.z+=s*.02*clamp((p.y-1.2)*.35,0.,1.6); }\n"
        + " vP=p; gl_Position=uVP*vec4(p,1.); }\n";
    static final String WORLD_F = F + LIGHT
        + "in vec3 vN,vP,vC; flat in float vK,vM; uniform float uTime; uniform sampler2D uTex; uniform vec4 uTint; uniform float uCut;\n"
        // Surfaces: 1 plaster, 2 brick, 3 roof tiles, 4 stone blocks, 5 planks, 6 concrete, 7 open land, 8 paint, 9 bark, 10 cloth.
        + "float hh(vec2 p){ return fract(sin(dot(p,vec2(12.9898,78.233)))*43758.5453); }\n"
        + "vec3 made(vec3 b,vec3 p,vec3 n){ vec3 a=abs(n); vec2 u=a.y>.86?p.xz:a.x>a.z?p.zy:p.xy; float px=length(fwidth(u)); float big=texture(uTex,u*.071).r,mid=texture(uTex,u*.31).g,sm=texture(uTex,u*1.3).b; float m=vM;\n"
        + " if(m<.5) return b*(.94+.12*mid);\n"
        + " if(m<1.5){ float run=texture(uTex,vec2(u.x*.43,u.y*.035)).b; return b*(.84+.18*big+.10*mid+.06*sm)*(1.-.16*smoothstep(.52,.75,run)); }\n"
        + " if(m<2.5||(m>3.5&&m<4.5)){ vec2 z=m<2.5?vec2(.52,.19):vec2(1.05,.50); float y=u.y/z.y,row=floor(y),x=u.x/z.x+.5*mod(row,2.)+(m>3.?hh(vec2(row,3.))*.6:0.); vec2 id=vec2(floor(x),row),f=vec2(fract(x),fract(y)); vec2 e=min(f,1.-f)*z; float w=m<2.5?.014:.022; float j=smoothstep(w*.4,w+px,min(e.x,e.y)); float k=clamp(1.6-px/z.y*2.4,0.,1.);\n"
        + "  float t=.80+.34*hh(id); vec3 joint=m<2.5?mix(b,vec3(.80,.74,.66),.5)*.86:b*.62; vec3 c=mix(joint,b*t*(.88+.2*sm),j); c*=1.+.12*(smoothstep(.75,1.,f.y)-smoothstep(.25,.0,f.y)); return mix(b*(m<2.5?.97:.95),c,k)*(.88+.24*big); }\n"
        + " if(m<3.5){ float h=a.x>a.z?p.z:p.x; float y=p.y/.30,row=floor(y),fy=fract(y); float x=h/.34+.5*mod(row,2.); float k=clamp(1.6-length(fwidth(vec2(h,p.y)))*7.,0.,1.); float t=.78+.38*hh(vec2(floor(x),row)); float hump=.80+.30*sin(fract(x)*3.14159); vec3 c=b*t*hump*mix(.55,1.08,smoothstep(0.,.30,fy)); return mix(b*.93,c,k)*(.82+.32*big); }\n"
        + " if(m<5.5){ float x=u.x/.19; float id=floor(x),f=fract(x); float k=clamp(1.6-px*11.,0.,1.); float g=texture(uTex,vec2(u.x*1.9,u.y*.09+hh(vec2(id,1.)))).g; vec3 c=b*(.80+.22*hh(vec2(id,2.)))*(.80+.36*g)*mix(.55,1.,smoothstep(0.,.09,min(f,1.-f))); return mix(b*.95,c,k); }\n"
        + " if(m<6.5){ vec2 f=abs(fract(u/2.4)-.5)*2.4; float j=smoothstep(.01,.03+px,1.2-max(f.x,f.y)); return b*(.80+.24*big+.12*mid+.06*sm)*mix(.80,1.,j); }\n"
        + " if(m<7.5){ float q=texture(uTex,p.xz*.0061).r,w=texture(uTex,p.xz*.023).g,z=texture(uTex,p.xz*.11).b; float wood=smoothstep(.50,.58,q*.55+w*.45); vec3 c=b*(.86+.30*w)*(.92+.16*z); vec3 t=b*vec3(.58,.72,.62)*(.62+.75*z); return mix(c,t,wood*.80); }\n"
        + " if(m<8.5) return b*(.93+.10*mid+.03*sm);\n"
        + " if(m<9.5) return b*(.66+.60*texture(uTex,vec2(u.x*2.3,p.y*.22)).g);\n"
        + " return b*(.95+.10*sm); }\n"
        + "void main(){ if(vP.z<uCut) discard; vec3 n=normalize(vN); vec3 v=normalize(uEye-vP); if(vK!=100.&&dot(n,v)<0.&&vK>64.) n=-n; vec3 c;\n"
        + " if(vK>140.&&vK<160.){ vec2 q=vP.xz; vec3 w=vec3(texture(uTex,q*.021+uTime*.006).r+texture(uTex,q*.06-uTime*.011).g-1.,0.,texture(uTex,q*.024-uTime*.007).g+texture(uTex,q*.055+uTime*.009).r-1.); float far=clamp(length(vP-uEye)/160.,0.,1.);\n"
        + "  n=normalize(vec3(w.x*.16,1.,w.z*.16)); vec3 r=reflect(-v,n); r.y=abs(r.y)*.9+.03; vec3 base=mix(vC,vC*.62,1.-far); vec3 sky=skyBase(normalize(vec3(r.x,r.y*.75,r.z))); float fr=.22+.62*smoothstep(.0,.9,far); c=mix(base*(uAmb*.55+uSunCol*.45),sky,fr);\n"
        // Long cut strokes for ripples, closing up towards the horizon.
        + "  float st=texture(uTex,vec2(q.x*.012+uTime*.002+w.x*.03,q.y*.085+uTime*.004)).r*.6+texture(uTex,vec2(q.x*.035-uTime*.003,q.y*.26)).g*.4; float fade=1.-smoothstep(.35,1.,far); c=mix(c,sky*1.05+.05,smoothstep(.545,.560,st)*.55*fade); c=mix(c,vC*.42+INK*.3,(1.-smoothstep(.405,.420,st))*.50*fade); float gl=dot(normalize(vec3(r.x,0.,r.z)),normalize(vec3(uSun.x,0.,uSun.z))); c=mix(c,uSunCol*1.1,smoothstep(.90,1.,gl)*smoothstep(.47,.50,st)*.6*uNight+smoothstep(.93,1.,gl)*smoothstep(.50,.52,st)*.35*(1.-uNight)); }\n"
        + " else if(vK>195.&&vK<205.) c=vC*1.08;\n"
        + " else if(vK>205.&&vK<215.){ vec3 r=reflect(-v,n); r.y=abs(r.y)*.8+.05; c=vC*(uAmb*.5+uSunCol*.15)+skyBase(normalize(r))*(.30+.5*pow(1.-max(0.,dot(n,v)),3.)); c*=.88+.2*texture(uTex,vP.xy*.3+vP.z*.3).r; }\n"
        + " else { float sh=shade(vP,n); vec3 b=vC; if(vK==100.) b*=.86+.28*texture(uTex,vP.xz*.35+vP.y*.23).r; else if(vK>215.) b=made(b,vP,n); if(vM>.5&&vM<6.5) b*=mix(.70,1.,smoothstep(-.1,.7,vP.y));\n"
        + "  c=lit(b,n,vK==100.?.55:.18,sh); if(vK==100.) c+=b*uSunCol*pow(max(0.,dot(-v,uSun)),3.)*.35; c+=uSunCol*b*pow(1.-max(0.,dot(n,v)),3.)*.10*sh; float nv=dot(n,v); if(vK<64.) c=mix(INK*1.3,c,smoothstep(.10,.34,nv+.004*0.)); else if(vM>10.5) c=mix(INK,c,smoothstep(.34,.46,nv)); if(vM>6.5&&vM<7.5) c=mix(c,skyBase(vec3(-v.x,.05,-v.z)),(1.-smoothstep(-6.,22.,vP.y))*.42); }\n"
        + " c=haze(film(c),vP); o=vec4(mix(c,uTint.rgb,uTint.a),1.); }\n";

    static final String BODY_V = V
        + "layout(location=0) in vec3 aPos; layout(location=1) in vec4 aNor; layout(location=2) in vec4 aIdx;\n"
        + "uniform mat4 uVP; uniform vec4 uBone[45]; uniform vec4 uSlot[15]; uniform float uInk;\n"
        + "out vec3 vN,vP,vL; out float vA; flat out vec3 vC; flat out float vS;\n"
        + "vec3 pt(int b,vec4 q){ return vec3(dot(uBone[b],q),dot(uBone[b+1],q),dot(uBone[b+2],q)); }\n"
        + "void main(){ int a=int(aIdx.x+.5)*3,b=int(aIdx.y+.5)*3; float w=aIdx.z/255.; vec3 p=mix(pt(a,vec4(aPos,1.)),pt(b,vec4(aPos,1.)),w);\n"
        + " vN=mix(pt(a,vec4(aNor.xyz,0.)),pt(b,vec4(aNor.xyz,0.)),w); vA=aNor.w; vL=aPos; vS=aIdx.w; vC=uSlot[int(aIdx.w+.5)].rgb; vP=p; vec4 q=uVP*vec4(p,1.); if(uInk>0.){ float v=.62+.38*sin(aPos.y*23.+aPos.x*31.+aPos.z*17.); p+=normalize(vN)*min(uInk*q.w*v,.0075); q=uVP*vec4(p,1.); } gl_Position=q; }\n";
    /** The ink line: the far side of a slightly swollen figure. */
    static final String INK_F = F + LIGHT + "in vec3 vN,vP,vL; in float vA; flat in vec3 vC; flat in float vS; void main(){ if(gl_FrontFacing) discard; o=vec4(haze(INK*.9+vC*.06,vP),1.); }\n";
    /** Faces, cloth and leather are painted from where a point was on the figure before it moved. */
    static final String BODY_F = F + LIGHT
        + "in vec3 vN,vP,vL; in float vA; flat in vec3 vC; flat in float vS; uniform vec3 uAlt,uHair,uTrim,uBoot2,uIris; uniform int uPattern; uniform vec4 uD0,uD1; uniform vec3 uNum; uniform float uDigits,uStubble,uCurl; uniform sampler2D uFont; uniform float uFade;\n"
        + "float dig(vec2 p,vec4 r){ if(p.x<0.||p.x>1.||p.y<0.||p.y>1.) return 0.; float d=texture(uFont,mix(r.xy,r.zw,p)).r; float w=max(fwidth(d),.03); return smoothstep(.5-w,.5+w,d); }\n"
        + "float edge(float v){ float w=fwidth(v)*.8+1e-4; return smoothstep(-w,w,v); }\n"
        + "float band(float v,float a,float b){ return edge(v-a)*edge(b-v); }\n"
        + "float hs(vec2 p){ return fract(sin(dot(p,vec2(12.9898,78.233)))*43758.5453); }\n"
        + "float vn(vec2 p){ vec2 i=floor(p),f=fract(p); f=f*f*(3.-2.*f); return mix(mix(hs(i),hs(i+vec2(1.,0.)),f.x),mix(hs(i+vec2(0.,1.)),hs(i+1.),f.x),f.y); }\n"
        // How finely we can see here: 1 close, 0 once details would shimmer.
        + "float fine(float size){ float w=length(fwidth(vL)); return clamp(1.6-w/size*2.2,0.,1.); }\n"
        + "vec3 face(vec3 c,vec3 q){ float x=abs(q.x),lum=dot(c,vec3(.3,.6,.1)); float f=smoothstep(.02,.06,q.z);\n"
        + " vec3 warm=c*mix(vec3(1.10,.80,.76),vec3(1.16,.90,.86),1.-lum);\n"
        + " c=mix(c,warm,f*(.24*(1.-smoothstep(.004,.034,length(vec2(x-.056,(q.y+.034)*1.1))))+.30*(1.-smoothstep(.004,.022,length(q.xy-vec2(0.,-.036)))))); c=mix(c,warm,.7*smoothstep(.098,.110,x)*(1.-smoothstep(.0,.05,abs(q.y+.01))));\n"
        // Stubble shadow over the jaw and lip.
        + " float jaw=smoothstep(-.046,-.074,q.y+x*x*-3.5)*smoothstep(-.01,.03,q.z)*smoothstep(-.135,-.11,q.y); c=mix(c,mix(c*.72,uHair,.25),jaw*uStubble);\n"
        + " if(q.z>.04){\n"
        // Eyebrows: short hairs along an arch.
        + "  float t=(x-.017)/.050; float mid=.0310+.0085*sin(clamp(t,0.,1.)*2.3)-.0035*t; float h=(.0052-.0026*smoothstep(.45,1.,t))*smoothstep(-.02,.10,t)*(1.-smoothstep(.82,1.04,t)); float d=abs(q.y-mid);\n"
        + "  float hair=.72+.28*mix(.5,vn(vec2((x+q.y*.9)*900.,q.y*160.)),fine(.002)); c=mix(c,uHair*.82,(1.-smoothstep(h*.55,h+.0012,d))*hair*step(.001,h)*.92);\n"
        // Lids: a soft crease, a dark lash line heavier above.
        + "  vec2 e=vec2((x-.0415)/.0208,(q.y-.0005)/.0090); float r=length(e); float up=step(0.,e.y); c=mix(c,c*.74,(1.-smoothstep(.0,.55,abs(r-1.70)))*smoothstep(0.,.9,e.y)*.45); c=mix(c,vec3(.07,.04,.035),(1.-smoothstep(1.02,1.20+.10*up,r))*mix(.30,.92,up)*smoothstep(-.2,.12,e.y+.2*up));\n"
        // Lips.
        + "  float y=q.y-6.5*x*x; float top=-.0632-.0026*exp(-x*x*60000.)-3.5*x*x,bot=-.0868+9.*x*x; float w=1.-smoothstep(.0225,.0272,x); float l=smoothstep(top+.0012,top-.0012,y)*smoothstep(bot-.0018,bot+.0018,y)*w; vec3 lip=mix(c*vec3(.93,.60,.58),vec3(.55,.20,.18),.22); c=mix(c,lip,l*.80); c=mix(c,c*.42,(1.-smoothstep(.0004,.0018,abs(y+.0743)))*(1.-smoothstep(.022,.028,x))*.85);\n"
        + " } return c; }\n"
        + "vec3 eye(vec3 c,vec3 q,inout float gloss){ vec2 p=vec2(abs(q.x)-.0405,q.y-.0015); float r=length(p); c=mix(vec3(.93,.91,.88),vec3(.80,.62,.57),smoothstep(.013,.022,abs(p.x))*.6);\n"
        + " vec3 i=uIris*(.75+.7*smoothstep(.003,.0095,r))*(.85+.3*vn(vec2(atan(p.y,p.x)*9.,r*300.))); i=mix(i,uIris*.25,smoothstep(.0085,.0105,r)); c=mix(i,c,smoothstep(.0102,.0112,r)); c=mix(vec3(.02),c,smoothstep(.0042,.0052,r)); c*=mix(1.,.45,smoothstep(.0035,.0115,q.y));\n"
        + " vec2 k=vec2(q.x-sign(q.x)*.0405,q.y-.0015)-vec2(-.0035,.0040); c+=vec3(.95)*(1.-smoothstep(.0014,.0024,length(k))); gloss=.7; return c; }\n"
        + "void main(){ vec3 c=vC,n=normalize(vN),v=normalize(uEye-vP); if(dot(n,v)<-.2) n=-n; float s=floor(vS+.5); float gloss=.03,power=24.,wrap=.22,fuzz=.10; vec3 l=vL,q=vec3(l.x,l.y-1.655,l.z-.012); float ax=abs(l.x);\n"
        + " vec3 ad=vec3(ax-.172,l.y-1.388,l.z); float al=ad.x*.6967-ad.y*.7174, ao=ad.x*.7174+ad.y*.6967;\n"
        + " if(s==2.){ float sl=ax>.10?edge(al+.10*ao-.012)*edge(ao+.074):0.; float k=0.; bool bodyP=sl<.5;\n"
        + "  if(uPattern==1) k=edge(sin(l.x*46.+1.57)); else if(uPattern==2) k=edge(sin(l.y*42.+.6)); else if(uPattern==3) k=edge(l.x); else if(uPattern==4) k=bodyP?1.-edge(abs(l.x*.75+(l.y-1.2)*sign(l.z+.001))-.055):0.; else if(uPattern==5) k=sl;\n"
        + "  else if(uPattern==6) k=bodyP?1.-edge(abs(l.y-1.235)-.040):0.; else if(uPattern==7) k=edge(sin(l.x*92.)-.80); else if(uPattern==8) k=smoothstep(1.38,.95,l.y);\n"
        // Woollen hats share this slot; only the shirt is patterned.
        + "  if(l.y<1.56){ c=mix(c,uAlt,k); vec3 base=c; float cuff=ax>.2?edge(al-.186):0.; float hem=1.-edge(l.y-.866); float tb=max(cuff,hem*.0); c=mix(c,uTrim,cuff);\n"
        + "   float pipe=(1.-smoothstep(.0,.0035,abs(al-.178)))*step(.2,ax)*.0+(1.-smoothstep(.0010,.0028,abs(al+.10*ao-.012)))*step(.10,ax)*smoothstep(1.24,1.27,l.y); c=mix(c,c*.72,pipe*.6*fine(.004)); c=mix(c,c*.78,(1.-smoothstep(.0008,.0022,abs(l.y-.868)))*.7*fine(.004));\n"
        + "   if(l.z<0.&&uDigits>.5){ vec2 p=vec2(.5-l.x/.23,(1.375-l.y)/.215); float a; if(uDigits<1.5) a=dig(vec2((p.x-.5)/.56+.5,p.y),uD0); else a=max(dig(vec2((p.x-.235)/.54+.5,p.y),uD0),dig(vec2((p.x-.765)/.54+.5,p.y),uD1)); c=mix(c,uNum,a); }\n"
        // The badge: a shield with a post and a flying ball.
        + "   if(l.z>0.){ vec2 p=(l.xy-vec2(.078,1.335))/vec2(.0235,.0285); float sd=max(abs(p.x)-1.,max(p.y-1.,abs(p.x)*.75-p.y-1.25)); if(sd<.4){ float inn=1.-edge(sd+.16); vec3 bc=mix(uNum,uTrim,.0); vec3 fc=mix(uTrim,uAlt,edge(p.x)); float mark=max(1.-edge(abs(p.x+.45)-.10),1.-edge(length(p-vec2(.32,.22))-.27)); fc=mix(fc,vec3(.98,.96,.90),mark); c=mix(c,mix(bc,fc,inn),1.-edge(sd)); } }\n"
        + "   float f=fine(.0030); float w=sin(l.x*2300.)*sin(l.y*2300.); c*=1.+.05*w*f; gloss=.05; power=14.; }\n"
        + "  else { float a=atan(q.x,q.z); c*=.84+.22*(.5+.5*sin(a*44.))*1.; if(l.y>1.80) c=mix(uTrim*.0+vC,uAlt,.0); fuzz=.35; } }\n"
        + " else if(s==3.){ if(l.y>1.56){ float a=atan(q.x,q.z); float w=.5+.5*sin(a*30.); if(l.y>1.60) c*=1.+(-.14+.20*w)*step(-.5,uCurl); c=mix(c,vC*1.12,.0); fuzz=.35; } else { c*=.97+.05*sin(atan(l.x,l.z)*150.)*fine(.003); fuzz=.2; } }\n"
        + " else if(s==4.){ float side=1.-edge(abs(l.z+.004)-.016*(1.+(.98-l.y)*1.2)); c=mix(c,uTrim,side*step(.09,ax)*step(.602,l.y)*smoothstep(1.,.98,l.y)); c=mix(c,c*.72,(1.-smoothstep(.0008,.0022,abs(l.y-.618)))*.7*fine(.004)); if(l.x>.03&&l.z>.03&&uDigits>.5){ vec2 p=vec2((l.x-.075)/.056,(.735-l.y)/.056); vec3 nc=dot(c,vec3(.3,.6,.1))>.5?vec3(.13,.16,.23):vec3(.97,.95,.90); float a; if(uDigits<1.5) a=dig(vec2((p.x-.5)/.56+.5,p.y),uD0); else a=max(dig(vec2((p.x-.235)/.54+.5,p.y),uD0),dig(vec2((p.x-.765)/.54+.5,p.y),uD1)); c=mix(c,nc,a); } c*=1.+.04*sin(l.x*1900.)*sin(l.y*1900.)*fine(.0032); gloss=.06; power=12.; }\n"
        + " else if(s==5.){ float b=max(edge(l.y-.4035),max(band(l.y,.374,.384),band(l.y,.354,.364))); c=mix(c,uTrim,b); float a=atan(ax-.092,l.z+.006); c*=1.+.035*sin(a*52.)*fine(.0040); c*=1.-.05*step(.5,fract(l.y*260.))*fine(.003); fuzz=.22; }\n"
        + " else if(s==0.){ wrap=.38; gloss=.10; power=18.; if(l.y>1.50) c=face(c,q); else if(ax>.3) c=mix(c,c*vec3(1.08,.84,.80),.40*smoothstep(.50,.60,al)+.25*(1.-smoothstep(.0,.05,abs(al-.27)))*smoothstep(.0,-.03,-ao)); else if(l.y<.60&&l.y>.44) c=mix(c,c*vec3(1.05,.86,.82),.35*(1.-smoothstep(.0,.05,abs(l.y-.50)))); c*=.97+.06*vn(l.xy*160.+l.z*90.)*fine(.004); }\n"
        + " else if(s==1.){ float a=atan(q.x,q.y+.02); float z=vn(vec2(a*46.+q.z*38.,q.z*14.+q.y*9.)); float zz=vn(vec2(a*150.+q.z*120.,q.z*26.)); float st=vn(q.xy*420.+q.z*260.)*fine(.003)+vn(q.xz*110.+q.y*70.)*.6; c*=mix(.74+.36*z*mix(1.,.7,1.-fine(.01))+.22*zz*fine(.0035),.72+.34*st,uCurl); gloss=.13; power=16.; wrap=.30; fuzz=.12; }\n"
        + " else if(s==6.){ float zz=l.z; float w=ax-.092; float sw=band(zz+.55*(l.y-.05),-.012+.02*sin(l.y*60.),.022+.02*sin(l.y*60.)); float sw2=band(zz+.55*(l.y-.05),.036,.046); float up=1.-smoothstep(.070,.074,l.y+.35*max(0.,zz-.02)); c=mix(c,uBoot2,max(sw,sw2)*up*step(.012,abs(w))); c=mix(c,uBoot2,1.-edge(zz+.062)); c=mix(c,uBoot2,edge(l.y-.097)*step(zz,.02)); c=mix(c,c*.8,(1.-smoothstep(.0008,.002,abs(zz-.112-w*w*6.)))*fine(.004)); c*=.97+.05*vn(l.xz*420.+l.y*200.)*fine(.003); gloss=.34; power=36.; fuzz=.16; }\n"
        + " else if(s==7.){ gloss=.25; power=30.; c*=l.y<.006?.80:1.; }\n"
        + " else if(s==10.){ float t=al-.52; if(ao<-.004){ c=mix(c,vec3(.93,.92,.88)*.97,.55); c*=.95+.05*sin(t*330.)*fine(.006); } c=mix(c,c*.75,(1.-smoothstep(.0008,.0022,abs(ao-.004)))*fine(.005)*.7); gloss=.05; power=10.; fuzz=.18; }\n"
        + " else if(s==11.){ float t=al-.52; if(t>-.031&&t<-.005&&ao<.06){ c*=1.10; } c*=.94+.08*sin(t*900.)*fine(.003); gloss=.12; power=20.; fuzz=.14; }\n"
        + " else if(s==12.){ c=eye(c,q,gloss); power=60.; wrap=.5; fuzz=0.; }\n"
        + " float occ=mix(.42,1.,smoothstep(.10,.95,vA)); occ=mix(occ,smoothstep(.50,.74,occ)*.45+.55,.40); float sh=shade(vP,n); float nd=dot(n,uSun); vec3 r=lit(c,n,wrap,sh); r*=mix(vec3(1.),vec3(occ),.90); if(s==0.){ r+=c*vec3(.22,.06,.03)*uSunCol*(1.-smoothstep(0.,.55,abs(nd)))*.55*sh*occ; r=mix(r,r*vec3(1.06,.97,.95),1.-occ); }\n"
        + " r*=.80+.20*smoothstep(0.,.45,vP.y); float nv=max(0.,dot(n,v)); vec3 h=normalize(uSun+v); float fres=.35+.65*pow(1.-max(0.,dot(h,v)),3.); float hot=pow(max(0.,dot(n,h)),power*1.4); r=mix(r,r*.55+uSunCol*.52,smoothstep(.45,.62,hot)*min(1.,gloss*1.7)*sh*step(0.,nd+.1));\n"
        + " float rim=pow(1.-nv,3.5); vec3 e=reflect(-v,n); r+=skyBase(vec3(e.x,abs(e.y),e.z))*gloss*.30*rim*occ; r+=c*mix(uAmb,uSunCol,.4)*smoothstep(.45,.6,rim)*fuzz*.7*max(0.,n.y)*occ;\n"
        + " o=vec4(haze(film(r),vP),uFade); }\n";

    private static final String GRASS =
        "uniform vec3 uA,uB; uniform sampler2D uTex; uniform float uSnow;\n"
        + "vec3 turf(vec2 p,float w,float lod){ vec3 n1=textureLod(uTex,p*.041,lod*.2).rgb,n2=textureLod(uTex,p*.23,lod).rgb; float st=sin(p.y*3.14159/4.5); st=smoothstep(-w-.03,w+.03,st+(n2.b-.5)*.22); vec3 g=mix(uA,uB,st); g*=.90+.18*n1.r; g*=.955+.09*smoothstep(.47,.53,n2.g);\n"
        + " vec2 q=abs(p); float worn=(1.-smoothstep(0.,3.4,length(vec2(q.x*.62,p.y-.5))))*.42+(1.-smoothstep(.1,.9,length(p-vec2(0.,10.))))*.25; return mix(g,mix(vec3(.60,.52,.34),uB*1.05,uSnow),worn*(.35+.9*n2.r)); }\n";

    static final String GRASS_V = V + "layout(location=0) in vec3 aPos; uniform mat4 uVP; out vec3 vP; void main(){ vP=aPos; gl_Position=uVP*vec4(aPos,1.); }\n";
    static final String GRASS_F = F + LIGHT + GRASS
        + "in vec3 vP; uniform vec3 uOut,uLine; uniform vec4 uField; uniform vec4 uSpots[8];\n"
        + "float ln(float d){ float w=max(fwidth(d),.0001); float h=.055; return clamp((h-d)/w+.5,0.,1.)*min(1.,h*2.4/w); }\n"
        + "float bx(vec2 p,vec2 b){ vec2 d=vec2(abs(p.x)-b.x,p.y-b.y); return abs(max(d.x,d.y)); }\n"
        + "void main(){ vec2 p=vP.xz; float dist=length(vP-uEye); vec2 e=vec2(abs(p.x)-uField.x,max(-p.y,p.y-uField.y)); float out_=max(e.x,e.y);\n"
        + " float lod=clamp(log2(dist*.10),0.,5.); vec3 g=turf(p,fwidth(p.y)*.8,lod);\n"
        + " float near=smoothstep(26.,3.,dist); vec3 f=texture(uTex,p*1.7).rgb; vec3 f2=texture(uTex,p*vec2(5.1,3.7)).rgb; vec3 f3=texture(uTex,p*vec2(3.1,.55)).rgb; float cutS=smoothstep(.555,.575,f3.g)-smoothstep(.425,.405,f3.b); g*=1.+((f.g-.5)*.12+(f2.b-.5)*.16)*near+cutS*.085*smoothstep(44.,6.,dist);\n"
        + " float l=0.; if(out_<.3){ l=max(l,ln(abs(out_))); if(out_<.055&&p.y>-.055){ l=max(l,ln(bx(p,vec2(7.7,4.5)))); l=max(l,ln(bx(p,vec2(15.5,13.5)))); float r=length(p-vec2(0.,10.)); l=max(l,1.-smoothstep(.10,.14,r)); if(p.y>13.5) l=max(l,ln(abs(r-7.))); l=max(l,ln(abs(p.y-uField.y*.98))); } }\n"
        + " float rough=.72+.5*f.r*near+(1.-near)*.2; g=mix(g,uLine,clamp(l*rough,0.,.93));\n"
        + " vec3 ou=uOut*(.86+.24*texture(uTex,p*.05).g+.12*texture(uTex,p*.4).r); g=mix(g,ou,smoothstep(uField.z,uField.z+.5,max(e.x,e.y*uField.w)));\n"
        + " float occ=1.; for(int i=0;i<8;i++){ vec4 s=uSpots[i]; if(s.w>0.){ float r=length((p-s.xy)/s.z); occ*=1.-s.w*(1.-smoothstep(.15,1.,r)); } }\n"
        + " float sh=shade(vP,vec3(0.,1.,0.)); vec3 v=(uEye-vP)/dist; vec3 c=g*(uAmb*.92+uSunCol*max(0.,uSun.y*.45+.12)*sh)*occ; c+=uSunCol*g*pow(max(0.,dot(-v,normalize(vec3(uSun.x,0.,uSun.z)))),4.)*.30*sh*(1.-uNight);\n"
        + " o=vec4(haze(film(c),vP),1.); }\n";

    /** Real blades around the ball. aPos: foot x, foot z, which corner; aNor: lean and height. */
    static final String BLADE_V = V + "uniform vec3 uEye; uniform float uTime; uniform vec4 uAt; uniform mat4 uVP;\n" + GRASS
        + "layout(location=0) in vec3 aPos; layout(location=1) in vec4 aNor; out vec3 vP,vC; out float vT;\n"
        + "void main(){ vec2 f=aPos.xy+uAt.xz; float r=length(aPos.xy)/uAt.w; float tip=aPos.z>1.5?1.:0.; float side=aPos.z<.5?-1.:aPos.z<1.5?1.:0.; float h=(.020+.030*aNor.w)*smoothstep(1.,.55,r);\n"
        + " vec2 d=normalize(aNor.xz+.001); float wind=sin(uTime*1.6+f.x*1.3+f.y*.9)*.25; vec3 p=vec3(f.x+side*.0048*d.y,tip*h,f.y-side*.0048*d.x); p.xz+=tip*h*(aNor.xz*.8+vec2(wind,wind*.4)); vP=p; vC=turf(f,.05,0.)*mix(.88,1.30+.25*aNor.y,tip); vT=tip; gl_Position=uVP*vec4(p,1.); }\n";
    static final String BLADE_F = F + LIGHT
        + "in vec3 vP,vC; in float vT; void main(){ float sh=shade(vP,vec3(0.,1.,0.)); vec3 v=normalize(uEye-vP); vec3 c=vC*(uAmb*.92+uSunCol*max(0.,uSun.y*.45+.12)*sh); c+=vC*uSunCol*pow(max(0.,dot(-v,normalize(vec3(uSun.x,0.,uSun.z)))),4.)*.45*sh*vT*(1.-uNight); o=vec4(haze(film(c),vP),1.); }\n";

    static final String BALL_V = V
        + "layout(location=0) in vec3 aPos; layout(location=1) in vec4 aNor; layout(location=2) in vec4 aCol; uniform mat4 uVP; uniform vec4 uRot[3]; uniform vec4 uAt; out vec3 vN,vP,vL;\n"
        + "void main(){ vL=aPos; vN=vec3(dot(uRot[0].xyz,aPos),dot(uRot[1].xyz,aPos),dot(uRot[2].xyz,aPos)); vP=uAt.xyz+vN*uAt.w; gl_Position=uVP*vec4(vP,1.); }\n";
    /** Panel layouts are worked out from the directions of a regular solid's faces, so nothing needs a texture. */
    static final String BALL_F = F + LIGHT
        + "in vec3 vN,vP,vL; uniform vec3 uC0,uC1,uC2; uniform int uStyle; const float A=.5257311,B=.8506508;\n"
        + "void main(){ vec3 d=normalize(vL),q=abs(d); vec3 c; float seam;\n"
        + " vec3 i1=vec3(0.,A,B),i2=vec3(A,B,0.),i3=vec3(B,0.,A); float a1=dot(q,i1),a2=dot(q,i2),a3=dot(q,i3); float m=max(max(a1,a2),a3); float w=fwidth(m)+.0008;\n"
        + " if(uStyle==0){ float k=smoothstep(.935-w,.935+w,m); float x=max(min(a1,a2),max(min(a2,a3),min(a1,a3))); seam=(1.-smoothstep(.004,.012+w,abs(m-x)))*step(m,.935); c=mix(uC0,uC1,k); }\n"
        + " else if(uStyle==1){ vec3 s=vec3(sin(d.x*4.2+d.y*2.),sin(d.y*4.2+d.z*2.),sin(d.z*4.2+d.x*2.)); float f=s.x+s.y+s.z; float g=fwidth(f)+.01; c=mix(uC0,uC1,smoothstep(.75-g,.75+g,f)); c=mix(c,uC2,smoothstep(1.35-g,1.35+g,f)); seam=1.-smoothstep(.0,.05+g,abs(f)); }\n"
        + " else if(uStyle==2){ float r=max(q.x,max(q.y,q.z)); float e=fwidth(r)+.001; float k=smoothstep(.90-e,.90+e,r); c=mix(uC0,uC1,k); float r2=smoothstep(.955-e,.955+e,r); c=mix(c,uC2,r2); float t=(q.x+q.y+q.z)*.57735; seam=1.-smoothstep(.0,.012+e,abs(t-.86)); }\n"
        + " else if(uStyle==3){ float a=atan(d.z,d.x)+d.y*1.7; float f=sin(a*3.); float e=fwidth(f)+.02; c=mix(uC0,uC1,smoothstep(.35-e,.35+e,f)*smoothstep(.98,.90,abs(d.y))); c=mix(c,uC2,smoothstep(.93,.95,abs(d.y))); seam=1.-smoothstep(0.,.08+e,abs(f)); }\n"
        + " else { float f=dot(floor(d*3.2+16.),vec3(1.)); vec3 fr=abs(fract(d*3.2)-.5); c=mix(uC0,uC1,step(.5,fract(f*.5))); c=mix(c,uC2,smoothstep(.93,.95,m)); seam=smoothstep(.46,.49,max(fr.x,max(fr.y,fr.z))); }\n"
        + " c*=1.-seam*.22; vec3 n=normalize(vN),v=normalize(uEye-vP); float sh=shade(vP,n); vec3 l=lit(c,n,.35,sh)+c*uAmb*.30; l*=.72+.28*smoothstep(-.9,.3,n.y); l+=uSunCol*pow(max(0.,dot(reflect(-uSun,n),v)),36.)*.28*sh;  l=mix(INK,film(l),smoothstep(.24,.36,dot(n,v))); o=vec4(haze(l,vP),1.); }\n";

    static final String SHADOW_F = F + "void main(){ o=vec4(1.); }\n";

    static final String SHADOW_CUT_F = F + "in vec3 vP; uniform float uCut; void main(){ if(vP.z<uCut) discard; o=vec4(1.); }\n";

    static final String FX_V = V + "layout(location=0) in vec3 aPos; layout(location=1) in vec3 aUv; layout(location=2) in vec4 aCol; uniform mat4 uVP; out vec3 vU; out vec4 vC; void main(){ vU=aUv; vC=aCol; gl_Position=uVP*vec4(aPos,1.); }\n";
    /** 0 ring, 1 soft disc, 2 target, 3 plain, 4 ribbon (a cut band between two fine lines), 5 spark. */
    static final String FX_F = F
        + "in vec3 vU; in vec4 vC; void main(){ float k=floor(vU.z+.001),t=fract(vU.z+.001)/.9; float r=length(vU.xy),a=1.; vec3 c=vC.rgb; float w=fwidth(r)*1.2;\n"
        + " if(k<.5){ float th=.05+.2*t; a=(1.-smoothstep(1.-w,1.,r))*smoothstep(1.-th-w,1.-th,r); }\n"
        + " else if(k<1.5) a=1.-smoothstep(min(t,.98),1.,r);\n"
        + " else if(k<2.5){ a=1.-smoothstep(1.-w,1.,r); float b=smoothstep(.70-w,.70+w,r)+(1.-smoothstep(.36-w,.36+w,r)); c=mix(vec3(1.,.98,.93),c,clamp(b,0.,1.)); }\n"
        + " else if(k<3.5) a=1.; else if(k<4.5){ float y=abs(vU.y),e=max(fwidth(vU.y)*.8,.02),q=vU.x; float cut=.62+.10*sin(q*.7)+.06*sin(q*2.3); a=1.-smoothstep(cut-e,cut+e,y); a=max(a,(smoothstep(.76-e,.76+e,y)-smoothstep(.94-e,.94+e,y))*step(fract(q*.055),.8)); } else { float s=max(0.,1.-r); a=s*s*s+.5*max(0.,1.-abs(vU.x)*14.)*s+.5*max(0.,1.-abs(vU.y)*14.)*s; }\n"
        + " o=vec4(c,vC.a*a); if(o.a<.004) discard; }\n";

    static final String NET_V = V + "layout(location=0) in vec3 aPos; layout(location=1) in vec2 aUv; uniform mat4 uVP; out vec2 vU; out vec3 vP; void main(){ vP=aPos; vU=aUv; gl_Position=uVP*vec4(aPos,1.); }\n";
    /** Square mesh, eleven centimetres; thins to an even veil far away instead of shimmering. */
    static final String NET_F = F
        + "in vec2 vU; in vec3 vP; uniform vec4 uTint; void main(){ vec2 q=vU/.115; vec2 g=abs(fract(q)-.5)*2.; vec2 w=fwidth(q)*2.; float th=.085; vec2 l=clamp((g-(1.-th))/max(w,vec2(.001))+.5,0.,1.)*min(vec2(1.),vec2(th*2.2)/max(w,vec2(.001))); float a=max(l.x,l.y); a=mix(a,.20,smoothstep(.7,1.6,max(w.x,w.y))); o=vec4(uTint.rgb,a*uTint.a); if(o.a<.01) discard; }\n";

    static final String UI_V = V
        + "layout(location=0) in vec2 aPos; layout(location=1) in vec4 aUv; layout(location=2) in vec4 aPar; layout(location=3) in vec4 aCol; uniform vec4 uScale; out vec4 vU,vA; out vec4 vC;\n"
        + "void main(){ vU=aUv; vA=aPar; vC=aCol; gl_Position=vec4(aPos*uScale.xy+uScale.zw,0.,1.); }\n";
    /** vA.w: 0 a printed shape, 1 a letter, 2 a picture, -1 a sheet of paper, -2 a wash fading out to the right, -3 a plain dimmer. */
    static final String UI_F = F
        + "in vec4 vU,vA; in vec4 vC; uniform sampler2D uTex,uImg,uGrain; uniform float uPx;\n"
        + "void main(){ float a; vec3 c=vC.rgb; if(vA.w>1.5){ o=texture(uImg,vU.xy); o.a*=vC.a; if(o.a<.003) discard; return; }\n"
        + " if(vA.w>.5){ float d=texture(uTex,vU.xy).r; float w=max(fwidth(d)*.75,.004); w=max(w,vA.z); if(vA.z<=0.) d+=(texture(uGrain,vU.xy*7.).b-.5)*min(.10,.004/max(fwidth(d),.004)*.10); a=smoothstep(.5-vA.x-w,.5-vA.x+w,d); }\n"
        + " else { vec2 g=vU.xy+vU.zw*1.37; float solid=vA.z>0.||vA.w<-2.5?0.:step(.6,vC.a)*step(14.,min(vU.z,vU.w)*2.); vec2 q=abs(vU.xy)-vU.zw+vA.x; float d=length(max(q,0.))+min(max(q.x,q.y),0.)-vA.x; float n1=texture(uGrain,g*.0085).b,n2=texture(uGrain,g*.031).g; d+=(vA.y>0.?.5:1.)*solid*((n1-.5)*1.7+(n2-.5)*1.2); float s=max(vA.z,uPx*.5); a=clamp(.5-d/(2.*s),0.,1.); if(vA.z>uPx) a=a*a*(3.-2.*a); if(vA.y>0.) a*=clamp(.5+(d+vA.y)/(2.*s),0.,1.);\n"
        + "  if(vA.w<-.5&&vA.w>-1.5){ float f=texture(uGrain,vec2(g.x*.0016,g.y*.0195)).b,h=texture(uGrain,g*.012).g,k=texture(uGrain,g*.0021).r; c*=.945+.05*h+.045*k; c=mix(c,c*vec3(.88,.85,.78),smoothstep(.62,.70,f)*.45); c=mix(c,c*vec3(1.05,1.045,1.03),smoothstep(.36,.30,f)*.7); }\n"
        + "  else if(solid>.5){ float m=texture(uGrain,vec2(g.x*.0042,g.y*.047)).g; c*=.94+.10*m; c=mix(c,c*1.13+.02,smoothstep(.60,.68,texture(uGrain,g*.0235).b)*.45); }\n"
        + "  if(vA.w<-1.5&&vA.w>-2.5) a*=1.-smoothstep(-.55,1.,vU.x/vU.z+(n1-.5)*.35); }\n"
        + " o=vec4(c,vC.a*a); if(o.a<.003) discard; }\n";
}
