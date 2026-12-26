package farpost.gfx;

/**
 * Everything is lit the way a camera would find it: one sun (or moon, or bank of lamps), the light of the sky around it,
 * air that thickens with distance and glows towards the sun, and a film-like curve from light to screen.
 * Colours in the models are screen colours; they are squared on the way in and rooted by film() on the way out.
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
        // Light arriving on matt stuff: sun round the form, sky from above, and what the ground throws back.
        + "vec3 lit(vec3 c,vec3 n,float wrap,float sh){ float d=max(0.,(dot(n,uSun)+wrap)/(1.+wrap)); vec3 a=mix(uGround,uAmb,smoothstep(-1.,1.,n.y)); return c*(a+uSunCol*d*sh); }\n"
        + "vec3 haze(vec3 c,vec3 p){ vec3 r=p-uEye; float d=length(r); vec3 dir=r/d; float s=max(0.,dot(dir,uSun)); float f=1.-exp(-max(0.,d-16.)*uHaze*(1.+1.6*s*s*s)); dir.y=max(dir.y,.0)*.6+.02; return mix(c,skyBase(normalize(dir)),f); }\n"
        + "vec3 film(vec3 c){ c=max(c,0.); c=c*(2.51*c+.03)/(c*(2.43*c+.59)+.14); c=sqrt(clamp(c,0.,1.)); float g=dot(c,vec3(.3,.59,.11)); return mix(c*vec3(.965,.99,1.05)+vec3(.004,.006,.014),c*vec3(1.02,1.,.965),smoothstep(.12,.75,g)); }\n";

    static final String SKY_V = V + "layout(location=0) in vec3 aPos; out vec2 vP; void main(){ vP=aPos.xy; gl_Position=vec4(aPos.xy,.9999,1.); }\n";
    /** Open air, and clouds that are bright where the sun comes through and grey underneath. */
    static final String SKY_F = F + SKY
        + "in vec2 vP; uniform vec3 uRight,uUp,uFwd; uniform float uTime,uCloud,uAurora; uniform vec3 uCloudCol; uniform sampler2D uTex;\n"
        + "float h(vec2 p){ return fract(sin(dot(p,vec2(127.1,311.7)))*43758.5453); }\n"
        + "float puff(vec2 a,float t){ return texture(uTex,a*.052+vec2(t,0.)).r*.58+texture(uTex,a*.15+vec2(t*1.7,.4)).r*.28+texture(uTex,a*.43+vec2(t*2.2,.1)).g*.14; }\n"
        + "void main(){ vec3 d=normalize(uFwd+uRight*vP.x+uUp*vP.y); vec3 c=skyBase(d); float az=atan(d.x,-d.z); vec2 a=d.xz/(max(d.y,0.)+.16); float t=uTime*.0009;\n"
        + " c=mix(c,uSkyTop*.86,smoothstep(.42,1.,d.y)*.5);\n"
        + " vec3 sd=normalize(uSun);\n"
        + " if(uNight>.01){ vec2 g=vec2(az*26.,d.y*30.); vec2 i=floor(g); float r=h(i); vec2 f=fract(g)-.5-vec2(h(i+7.)-.5,h(i+13.)-.5)*.6; float s=(1.-smoothstep(.045*r,.045*r+.03,length(f)))*step(.80,r); c=mix(c,vec3(.98,.95,.84),s*uNight*smoothstep(.02,.2,d.y)); }\n"
        + " if(uAurora>.01){ for(int k=0;k<3;k++){ float o=float(k); float w=.17+.13*o+.05*sin(az*2.+o*1.9+uTime*.04)+.03*sin(az*6.-uTime*.05+o); float x=d.y-w; float ray=.55+.45*smoothstep(.25,.75,textureLod(uTex,vec2(az*2.06901+o*.37+uTime*.0015,o*.3+d.y*.05),1.).b); float b=smoothstep(-.03,.02,x)*exp(-max(0.,x)*(15.-3.*o)); c=mix(c,mix(vec3(.35,.86,.66),vec3(.52,.42,.80),clamp(x*8.+o*.25,0.,1.)),b*ray*uAurora*.72*(1.-.22*o)); } }\n"
        // The sun is a glare rather than a shape; the moon has an edge.
        + " float s=max(0.,dot(d,sd)); if(uNight<.5) c+=(uGlow*.55+.35)*(pow(s,900.)*1.6+pow(s,120.)*.42+pow(s,14.)*.16); else c=mix(c,vec3(.97,.95,.88),smoothstep(.99935,.99950,s)); c+=uGlow*uNight*(pow(s,300.)*.30+pow(s,30.)*.08);\n"
        + " if(d.y>.0){ float n=puff(a,t),toward=puff(a+sd.xz*.22,t); float e0=1.-uCloud; float k=smoothstep(e0-.02,e0+.17,n); float thick=smoothstep(e0+.04,e0+.26,n),lightd=clamp(.62+(n-toward)*7.-thick*.38,0.,1.); vec3 grey=mix(uSkyMid,uSkyTop,.42)*.92+uCloudCol*.10; vec3 cc=mix(grey,uCloudCol*1.02,lightd)+uGlow*(1.-uNight)*pow(s,7.)*(1.-thick)*.55; c=mix(c,cc,k*smoothstep(.02,.20,d.y)*.92); }\n"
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
        + "  n=normalize(vec3(w.x*.16,1.,w.z*.16)); vec3 r=reflect(-v,n); r.y=abs(r.y)*.9+.03; vec3 base=mix(vC,vC*.50,1.-far); vec3 sky=skyBase(normalize(vec3(r.x,r.y*.75,r.z))); float fr=.22+.62*smoothstep(.0,.9,far); c=mix(base*(.35+.55*sqrt(uAmb+uSunCol*max(uSun.y,.05))),sky,fr);\n"
        // Ripples: darker troughs, and the sun broken up along its path.
        + "  float st=texture(uTex,vec2(q.x*.012+uTime*.002+w.x*.03,q.y*.085+uTime*.004)).r*.6+texture(uTex,vec2(q.x*.035-uTime*.003,q.y*.26)).g*.4; float fade=1.-smoothstep(.25,1.,far); c*=1.-.30*fade*smoothstep(.55,.38,st); c=mix(c,sky*1.04,smoothstep(.48,.64,st)*.35*fade); float gl=max(0.,dot(normalize(vec3(r.x,0.,r.z)),normalize(vec3(uSun.x,0.,uSun.z)))); c+=(uGlow+.2)*pow(gl,26.)*smoothstep(.50,.62,st+w.x*.25)*.85; o=vec4(haze(c,vP),1.); return; }\n"
        + " else if(vK>195.&&vK<205.) c=vC*vC*1.9;\n"
        + " else if(vK>205.&&vK<215.){ vec3 r=reflect(-v,n); r.y=abs(r.y)*.8+.05; vec3 sk=skyBase(normalize(r)); c=vC*vC*(uAmb*.7+uSunCol*.10)+sk*sk*(.25+.6*pow(1.-max(0.,dot(n,v)),3.)); c*=.88+.2*texture(uTex,vP.xy*.3+vP.z*.3).r; }\n"
        + " else { float sh=shade(vP,n); vec3 b=vC; if(vK==100.) b*=.86+.28*texture(uTex,vP.xz*.35+vP.y*.23).r; else if(vK>215.) b=made(b,vP,n); if(vM>.5&&vM<6.5) b*=mix(.70,1.,smoothstep(-.1,.7,vP.y));\n"
        + "  b*=b; c=lit(b,n,vK==100.?.45:vK<64.?.15:.04,sh); float into=max(0.,dot(-v,uSun)); if(vK==100.) c+=b*vec3(1.1,1.15,.5)*uSunCol*(pow(into,3.)*.9+.10)*max(sh,.35); float nv=max(0.,dot(n,v)); c+=uSunCol*b*pow(1.-nv,4.)*into*into*1.2*sh; if(vM>7.5&&vM<8.5){ vec3 h=normalize(uSun+v); c+=uSunCol*.05*pow(max(0.,dot(n,h)),40.)*sh; } }\n"
        + " c=haze(film(c),vP); o=vec4(mix(c,uTint.rgb,uTint.a),1.); }\n";

    static final String BODY_V = V
        + "layout(location=0) in vec3 aPos; layout(location=1) in vec4 aNor; layout(location=2) in vec4 aIdx;\n"
        + "uniform mat4 uVP; uniform vec4 uBone[51]; uniform vec4 uSway; uniform vec3 uEye; uniform float uPull; uniform vec4 uSlot[16]; uniform vec4 uFace,uFace2; \n"
        + "out vec3 vN,vP,vL; out float vA,vF; flat out vec3 vC; flat out float vS;\n"
        + "vec3 pt(int b,vec4 q){ return vec3(dot(uBone[b],q),dot(uBone[b+1],q),dot(uBone[b+2],q)); }\n"
        + "void main(){ int a=int(aIdx.x+.5)*3,b=int(aIdx.y+.5)*3; float w=aIdx.z/255.; vec3 at=aPos; float x=abs(at.x)-.0365;\n"
        // Eyes close towards a curve, and look about; brows rise and tilt.
        + " if(aIdx.w==12.){ float y=at.y-1.658; y=y*(1.-uFace.x)+uFace.x*(uFace2.w*(.0050-70.*x*x)-.002); at+=vec3(uFace2.y*.0042,y-(at.y-1.658)+uFace2.z*.0030,0.); }\n"
        + " else if(aIdx.w==15.) at+=vec3(0.,uFace.w*.0085-uFace2.x*x*.30,-abs(uFace.w)*.0012);\n"
        + " vec3 p=mix(pt(a,vec4(at,1.)),pt(b,vec4(at,1.)),w);\n"
        + " vN=mix(pt(a,vec4(aNor.xyz,0.)),pt(b,vec4(aNor.xyz,0.)),w);\n"
        // Loose cloth trails behind: it lifts off on the side away from where the body is going, and never sinks into it.
        + " if((aIdx.w==2.||aIdx.w==4.)&&aPos.y<1.5){ float o=(abs(aPos.x)-.172)*.6967-(aPos.y-1.388)*.7174,k=aIdx.w==4.?smoothstep(.76,.58,aPos.y)*.8:max(smoothstep(1.08,.80,aPos.y),smoothstep(.06,.22,o)*step(.19,abs(aPos.x))*.55); float g=length(uSway.xyz); if(g>1e-4&&k>0.){ vec3 d=uSway.xyz/g; float f=max(0.,dot(normalize(vN),d)); p+=(d*(f*g)+normalize(vN)*(f*g*.35*sin(uSway.w*17.+aPos.x*31.+aPos.y*24.)))*k; } }\n"
        + "  vA=aNor.w; vL=aPos; vF=w*(1.-w)*4.*min(1.6,length(uBone[a].xyz-uBone[b].xyz)+length(uBone[a+1].xyz-uBone[b+1].xyz)); vS=aIdx.w; vC=uSlot[int(aIdx.w+.5)].rgb; vP=p; vec4 q=uVP*vec4(p,1.);\n"
        // The hem lies over the shorts, even where a raised thigh would come through it.
        + " if(aIdx.w==2.&&aPos.y<1.&&uPull>0.){ vec4 e=uVP*vec4(p+normalize(uEye-p)*uPull*smoothstep(1.,.90,aPos.y),1.); q.z=e.z/e.w*q.w; } gl_Position=q; }\n";
    /** Faces, cloth and leather are painted from where a point was on the figure before it moved. */
    static final String BODY_F = F + LIGHT
        + "in vec3 vN,vP,vL; in float vA,vF; flat in vec3 vC; flat in float vS; uniform vec3 uAlt,uHair,uTrim,uBoot2,uIris; uniform int uPattern; uniform vec4 uD0,uD1; uniform vec3 uNum; uniform float uDigits,uStubble,uCurl; uniform sampler2D uFont; uniform float uFade; uniform vec4 uFace;\n"
        + "float dig(vec2 p,vec4 r){ if(p.x<0.||p.x>1.||p.y<0.||p.y>1.) return 0.; float d=texture(uFont,mix(r.xy,r.zw,p)).r; float w=max(fwidth(d),.03); return smoothstep(.5-w,.5+w,d); }\n"
        + "float edge(float v){ float w=fwidth(v)*.8+1e-4; return smoothstep(-w,w,v); }\n"
        + "float band(float v,float a,float b){ return edge(v-a)*edge(b-v); }\n"
        + "float hs(vec2 p){ return fract(sin(dot(p,vec2(12.9898,78.233)))*43758.5453); }\n"
        + "float vn(vec2 p){ vec2 i=floor(p),f=fract(p); f=f*f*(3.-2.*f); return mix(mix(hs(i),hs(i+vec2(1.,0.)),f.x),mix(hs(i+vec2(0.,1.)),hs(i+1.),f.x),f.y); }\n"
        // How finely we can see here: 1 close, 0 once details would shimmer.
        + "float fine(float size){ float w=length(fwidth(vL)); return clamp(1.6-w/size*2.2,0.,1.); }\n"
        // How cloth hangs, in metres: soft drapes from the chest and seat, and tight creases wherever a joint is bent.
        + "vec2 gr(vec2 i){ vec3 a=fract(vec3(i.xyx)*vec3(.1031,.1030,.0973)); a+=dot(a,a.yzx+33.33); return fract((a.xx+a.yz)*a.zy)*2.6-1.3; }\n"
        + "float gn(vec2 p){ vec2 i=floor(p),f=p-i,e=vec2(1.,0.); vec2 w=f*f*f*(f*(f*6.-15.)+10.); return mix(mix(dot(gr(i),f),dot(gr(i+e),f-e),w.x),mix(dot(gr(i+e.yx),f-e.yx),dot(gr(i+1.),f-1.),w.x),w.y); }\n"
        + "float ridge(vec2 p){ float g=gn(p)*2.2; return exp(-g*g*7.); }\n"
        + "float drape(vec3 l,float s){ float al=(sqrt(l.x*l.x+1e-5)-.172)*.6967-(l.y-1.388)*.7174,ao=(sqrt(l.x*l.x+1e-5)-.172)*.7174+(l.y-1.388)*.6967,slv=smoothstep(-.05,.07,al)*smoothstep(-.17,-.07,ao); float u=l.x+l.z*.7,ax=sqrt(l.x*l.x+.0009);\n"
        + "  if(s>3.) return ridge(vec2(u*13.+l.y*3.,l.y*3.6))*.0062*smoothstep(.95,.70,l.y)+ridge(vec2(u*5.,l.y*17.+ax*14.)+3.)*(.0010+.0080*vF);\n"
        + "  float t=ridge(vec2(u*8.+l.y*6.,l.y*2.6-u*2.))*.0066*smoothstep(1.36,1.02,l.y)+ridge(vec2(u*4.+ax*5.,l.y*13.+ax*17.)+5.)*(.0016+.0110*vF)+gn(vec2(u*7.,l.y*7.))*.004;\n"
        + "  float a=ridge(vec2(al*19.+l.z*8.,(l.y+l.z)*8.-al*5.))*(.0040+.0060*vF); return mix(t,a,slv)*smoothstep(1.475,1.43,l.y); }\n"
        + "vec3 bump(vec3 n,float hx,float hy){ vec3 a=dFdx(vP),b=dFdy(vP),r1=cross(b,n),r2=cross(n,a); float d=dot(a,r1); return normalize(abs(d)*n-sign(d)*(hx*r1+hy*r2)); }\n"
        + "vec3 face(vec3 c,vec3 q){ float x=abs(q.x),lum=dot(c,vec3(.3,.6,.1)); float f=smoothstep(.02,.06,q.z);\n"
        + " vec3 warm=c*mix(vec3(1.10,.80,.76),vec3(1.16,.90,.86),1.-lum);\n"
        + " c=mix(c,warm,f*(.24*(1.-smoothstep(.004,.034,length(vec2(x-.056,(q.y+.034)*1.1))))+.30*(1.-smoothstep(.004,.022,length(q.xy-vec2(0.,-.036)))))); c=mix(c,warm,.7*smoothstep(.098,.110,x)*(1.-smoothstep(.0,.05,abs(q.y+.01))));\n"
        // Stubble shadow over the jaw and lip.
        + " float jaw=smoothstep(-.046,-.074,q.y+x*x*-3.5)*smoothstep(-.01,.03,q.z)*smoothstep(-.135,-.11,q.y); c=mix(c,mix(c*.72,uHair,.25),jaw*uStubble);\n"
        + " if(q.z>.04){\n"
        // The mouth: a line that bends, or an open one with teeth and a tongue.
        + "  float hw=.0235+.0050*abs(uFace.y)*(1.-uFace.z*.4)-.004*uFace.z*(1.-abs(uFace.y)),t=q.x/hw,in2=max(0.,1.-t*t); float top=-.0690+uFace.y*(11.*x*x-.0022)+uFace.z*.0035*sqrt(in2),bot=top-.0024-uFace.z*.0260*sqrt(in2); float w=max(length(fwidth(q.xy)),.0002); float in1=smoothstep(-w,w,top-q.y)*smoothstep(-w,w,q.y-bot)*smoothstep(hw+w,hw-w,x);\n"
        + "  c=mix(c,c*.80,(1.-smoothstep(.0,.009,abs(q.y-bot+.006)))*smoothstep(hw,.0,x)*.55); vec3 mo=mix(c*vec3(.40,.26,.26),vec3(.20,.045,.05),smoothstep(.05,.3,uFace.z)); if(uFace.z>.05){ float tg=length(vec2(q.x*.9,q.y-bot-.001)/vec2(.0135,.0095*min(1.,uFace.z*1.4))); mo=mix(vec3(.72,.28,.28),mo,smoothstep(.85,1.05,tg)); mo=mix(mo,vec3(.95,.93,.89),smoothstep(w,-w,top-.0068*uFace.z-q.y)*smoothstep(.15,.35,uFace.z)); } c=mix(c,mo,in1);\n"
        + " } return c; }\n"
        + "vec3 eye(vec3 c,vec3 q,inout float gloss){ vec2 p=vec2(abs(q.x)-.0365,q.y-.003); c=mix(uIris*.30,vec3(.045,.032,.030),smoothstep(.55,.95,length(p/vec2(.0122,.0178)))*.8+.2); vec2 k=vec2(q.x-sign(q.x)*.0365,q.y-.003); float w=max(length(fwidth(q.xy)),.0002);\n"
        + " c=mix(c,vec3(1.35),smoothstep(w,-w,length(k-vec2(-.0036,.0068))-.0036)); c=mix(c,vec3(.55),smoothstep(w,-w,length(k-vec2(.0040,-.0070))-.0018)); gloss=.5; return c; }\n"
        + "void main(){ vec3 c=vC,n=normalize(vN),v=normalize(uEye-vP); if(dot(n,v)<-.2) n=-n; float s=floor(vS+.5); float gloss=.03,power=24.,wrap=.22,fuzz=.10; vec3 l=vL,q=vec3(l.x,l.y-1.655,l.z-.012); float ax=abs(l.x);\n"
        + " vec3 ad=vec3(ax-.172,l.y-1.388,l.z); float al=ad.x*.6967-ad.y*.7174, ao=ad.x*.7174+ad.y*.6967;\n"
        + " if(s==2.){ float sl=ax>.10?edge(al+.10*ao-.012)*edge(ao+.074):0.; float k=0.; bool bodyP=sl<.5;\n"
        + "  if(uPattern==1) { float u=ax*(1.-.24*smoothstep(1.06,.87,l.y))*46.; k=edge(cos(bodyP?min(u,7.3):u)); } else if(uPattern==2) k=edge(sin(l.y*42.+.6)); else if(uPattern==3) k=edge(l.x); else if(uPattern==4) k=bodyP&&l.z>0.?1.-edge(abs(l.x*.75+l.y-1.2)-.055):0.; else if(uPattern==5) k=sl;\n"
        + "  else if(uPattern==6) k=bodyP?1.-edge(abs(l.y-1.235)-.040):0.; else if(uPattern==7) k=edge(sin(l.x*92.)-.80); else if(uPattern==8) k=smoothstep(1.38,.95,l.y);\n"
        // Woollen hats share this slot; only the shirt is patterned.
        + "  if(l.y<1.56){ c=mix(c,uAlt,k); vec3 base=c; float cuff=ax>.2&&ao>-.15?edge(al-.204):0.; float hem=1.-edge(l.y-.866); float tb=max(cuff,hem*.0); c=mix(c,uTrim,cuff);\n"
        + "   float pipe=(1.-smoothstep(.0,.0035,abs(al-.178)))*step(.2,ax)*.0+(1.-smoothstep(.0010,.0028,abs(al+.10*ao-.012)))*step(.10,ax)*smoothstep(1.24,1.27,l.y); c=mix(c,c*.72,pipe*.6*fine(.004)); c=mix(c,c*.78,(1.-smoothstep(.0008,.0022,abs(l.y-(.834+.018*smoothstep(.11,.20,ax)-.008*smoothstep(0.,-.10,l.z)))))*.7*fine(.004));\n"
        + "   if(l.z<0.&&uDigits>.5){ vec2 p=vec2(.5-l.x/.23,(1.375-l.y)/.215); float a; if(uDigits<1.5) a=dig(vec2((p.x-.5)/.56+.5,p.y),uD0); else a=max(dig(vec2((p.x-.235)/.54+.5,p.y),uD0),dig(vec2((p.x-.765)/.54+.5,p.y),uD1)); c=mix(c,uNum,a); }\n"
        // The badge: a shield with a post and a flying ball.
        + "   if(l.z>0.){ vec2 p=(l.xy-vec2(.078,1.335))/vec2(.0235,.0285); float sd=max(abs(p.x)-1.,max(p.y-1.,abs(p.x)*.75-p.y-1.25)); if(sd<.4){ float inn=1.-edge(sd+.16); vec3 bc=mix(uNum,uTrim,.0); vec3 fc=mix(uTrim,uAlt,edge(p.x)); float mark=max(1.-edge(abs(p.x+.45)-.10),1.-edge(length(p-vec2(.32,.22))-.27)); fc=mix(fc,vec3(.98,.96,.90),mark); c=mix(c,mix(bc,fc,inn),1.-edge(sd)); } }\n"
        + "   float f=fine(.0030); float w=sin(l.x*2300.)*sin(l.y*2300.); c*=1.+.05*w*f; gloss=.05; power=14.; }\n"
        + "  else { float a=atan(q.x,q.z); c*=.84+.22*(.5+.5*sin(a*44.))*1.; if(l.y>1.80) c=mix(uTrim*.0+vC,uAlt,.0); fuzz=.35; } }\n"
        + " else if(s==3.){ if(l.y>1.56){ float a=atan(q.x,q.z); float w=.5+.5*sin(a*30.); if(l.y>1.60) c*=1.+(-.14+.20*w)*step(-.5,uCurl); c=mix(c,vC*1.12,.0); fuzz=.35; } else { c*=.97+.05*sin(atan(l.x,l.z)*150.)*fine(.003); fuzz=.2; } }\n"
        + " else if(s==4.){ float side=1.-edge(abs(l.z+.004)-.016*(1.+(.98-l.y)*1.2)); c=mix(c,uTrim,side*step(.09,ax)*step(.586,l.y)*smoothstep(1.,.98,l.y)); c=mix(c,c*.72,(1.-smoothstep(.0008,.0022,abs(l.y-.602)))*.7*fine(.004)); if(l.x>.03&&l.z>.03&&uDigits>.5){ vec2 p=vec2((l.x-.075)/.056,(.735-l.y)/.056); vec3 nc=dot(c,vec3(.3,.6,.1))>.5?vec3(.13,.16,.23):vec3(.97,.95,.90); float a; if(uDigits<1.5) a=dig(vec2((p.x-.5)/.56+.5,p.y),uD0); else a=max(dig(vec2((p.x-.235)/.54+.5,p.y),uD0),dig(vec2((p.x-.765)/.54+.5,p.y),uD1)); c=mix(c,nc,a); } c*=1.+.04*sin(l.x*1900.)*sin(l.y*1900.)*fine(.0032); gloss=.06; power=12.; }\n"
        + " else if(s==5.){ float b=max(edge(l.y-.4035),max(band(l.y,.374,.384),band(l.y,.354,.364))); c=mix(c,uTrim,b); float a=atan(ax-.092,l.z+.006); c*=1.+.035*sin(a*52.)*fine(.0040); c*=1.-.05*step(.5,fract(l.y*260.))*fine(.003); fuzz=.22; }\n"
        + " else if(s==0.){ wrap=.38; gloss=.045; power=14.; if(l.y>1.50) c=face(c,q); else if(ax>.3) c=mix(c,c*vec3(1.08,.84,.80),.40*smoothstep(.50,.60,al)+.25*(1.-smoothstep(.0,.05,abs(al-.27)))*smoothstep(.0,-.03,-ao)); else if(l.y<.60&&l.y>.44) c=mix(c,c*vec3(1.05,.86,.82),.35*(1.-smoothstep(.0,.05,abs(l.y-.50)))); c*=.97+.06*vn(l.xy*160.+l.z*90.)*fine(.004); }\n"
        + " else if(s==1.){ float a=atan(q.x,q.y+.02); float z=vn(vec2(a*46.+q.z*38.,q.z*14.+q.y*9.)); float zz=vn(vec2(a*150.+q.z*120.,q.z*26.)); float st=vn(q.xy*420.+q.z*260.)*fine(.003)+vn(q.xz*110.+q.y*70.)*.6; c*=mix(.74+.36*z*mix(1.,.7,1.-fine(.01))+.22*zz*fine(.0035),.72+.34*st,uCurl); gloss=.13; power=16.; wrap=.30; fuzz=.12; }\n"
        + " else if(s==6.){ float zz=l.z; float w=ax-.092; float sw=band(zz+.55*(l.y-.05),-.012+.02*sin(l.y*60.),.022+.02*sin(l.y*60.)); float sw2=band(zz+.55*(l.y-.05),.036,.046); float up=1.-smoothstep(.070,.074,l.y+.35*max(0.,zz-.02)); c=mix(c,uBoot2,max(sw,sw2)*up*step(.012,abs(w))); c=mix(c,uBoot2,1.-edge(zz+.060)); c=mix(c,uBoot2,edge(l.y-.0930)*step(zz,.022)); c=mix(c,c*.8,(1.-smoothstep(.0008,.002,abs(zz-.118-w*w*6.)))*fine(.004)); c*=.97+.05*vn(l.xz*420.+l.y*200.)*fine(.003); gloss=.34; power=36.; fuzz=.16; }\n"
        + " else if(s==7.){ gloss=.25; power=30.; c*=l.y<.006?.80:1.; }\n"
        + " else if(s==10.){ float t=al-.52; if(ao<-.004){ c=mix(c,vec3(.93,.92,.88)*.97,.55); c*=.95+.05*sin(t*330.)*fine(.006); } c=mix(c,c*.75,(1.-smoothstep(.0008,.0022,abs(ao-.004)))*fine(.005)*.7); gloss=.05; power=10.; fuzz=.18; }\n"
        + " else if(s==11.){ float t=al-.52; if(t>-.031&&t<-.005&&ao<.06){ c*=1.10; } c*=.94+.08*sin(t*900.)*fine(.003); gloss=.12; power=20.; fuzz=.14; }\n"
        + " else if(s==15.){ c*=.86+.28*vn(vec2(q.x*260.+q.y*500.,q.y*120.))*fine(.004); gloss=.05; fuzz=.05; }\n"
        + " else if(s==12.){ c=eye(c,q,gloss); power=60.; wrap=.5; fuzz=0.; }\n"
        + " float cl=(s==2.&&l.y<1.56||s==4.)?fine(.030):0.; if(cl>0.){ float h0=drape(l,s); vec3 nn=bump(n,drape(l+dFdx(vL),s)-h0,drape(l+dFdy(vL),s)-h0); n=normalize(mix(n,nn,.85*cl)); if(dot(n,v)<0.) n=normalize(n-v*dot(n,v)*1.02); c*=1.+(16.*min(h0,.0085)-.10)*cl; }\n"
        + " c=max(c,0.); c*=c*(s==0.?.58:.66); float occ=mix(.25,1.,smoothstep(.10,.95,vA)); float sh=shade(vP,n),nd=dot(n,uSun),nv=max(0.,dot(n,v)); vec3 amb=mix(uGround,uAmb,smoothstep(-1.,1.,n.y))*occ*(.72+.28*smoothstep(0.,.5,vP.y)); float d=max(0.,(nd+wrap)/(1.+wrap)); d=mix(d,d*d,wrap*.5); vec3 r=c*(amb+uSunCol*d*sh*mix(1.,occ,.55));\n"
        // Blood under the skin: the edge of the light runs red, and thin parts glow.
        + " if(s==0.){ r+=c*vec3(1.,.22,.10)*uSunCol*smoothstep(-.35,.05,nd)*smoothstep(.55,.05,nd)*.34*sh*occ; r*=mix(vec3(1.13,.98,.86),vec3(1.03,1.,.96),smoothstep(-.1,.6,nd)*sh); r=mix(r,r*vec3(1.10,.94,.90),(1.-occ)*.6); }\n"
        + " vec3 h=normalize(uSun+v); float fr=.04+.96*pow(1.-max(0.,dot(h,v)),5.),into=max(0.,dot(-v,uSun)); float pw=power*1.5; r+=uSunCol*pow(max(0.,dot(n,h)),pw)*(pw+8.)*.040*(fr*4.+.5)*gloss*sh*step(0.,nd+.05)*occ;\n"
        // Against the light, cloth and hair keep a bright edge.
        + " float rim=pow(1.-nv,3.); vec3 e=reflect(-v,n),sk=skyBase(vec3(e.x,abs(e.y),e.z)); r+=sk*sk*(gloss*.55+.035)*rim*occ; r+=(c+.03)*uSunCol*pow(1.-nv,2.2)*into*into*(fuzz*5.+.6)*max(sh,.25)*smoothstep(-.6,.2,nd);\n"
        + " o=vec4(haze(film(r),vP),uFade); }\n";

    private static final String GRASS =
        "uniform vec3 uA,uB; uniform sampler2D uTex; uniform float uSnow;\n"
        + "vec3 turf(vec2 p,float w,float lod){ vec3 n1=textureLod(uTex,p*.041,lod*.2).rgb,n2=textureLod(uTex,p*.23,lod).rgb; float st=sin(p.y*3.14159/5.5); st=smoothstep(-w-.22,w+.22,st+(n2.b-.5)*.5); vec3 g=mix(uA,uB,st); g*=.82+.34*n1.r; g*=.90+.20*n2.g; g=mix(g,g*vec3(1.12,1.03,.80),smoothstep(.45,.75,n1.g)*.5);\n"
        + " vec2 q=abs(p); float worn=(1.-smoothstep(0.,3.4,length(vec2(q.x*.62,p.y-.5))))*.42+(1.-smoothstep(.1,.9,length(p-vec2(0.,11.))))*.25; return mix(g,mix(vec3(.47,.40,.25),uB*1.05,uSnow),worn*(.35+.9*n2.r)); }\n";

    static final String GRASS_V = V + "layout(location=0) in vec3 aPos; uniform mat4 uVP; out vec3 vP; void main(){ vP=aPos; gl_Position=uVP*vec4(aPos,1.); }\n";
    static final String GRASS_F = F + LIGHT + GRASS
        + "in vec3 vP; uniform vec3 uOut,uLine; uniform vec4 uField; uniform vec4 uSpots[8];\n"
        + "float ln(float d){ float w=max(fwidth(d),.0001); float h=.055; return clamp((h-d)/w+.5,0.,1.)*min(1.,h*2.4/w); }\n"
        + "float bx(vec2 p,vec2 b){ vec2 d=vec2(abs(p.x)-b.x,p.y-b.y); return abs(max(d.x,d.y)); }\n"
        + "void main(){ vec2 p=vP.xz; float dist=length(vP-uEye); vec2 e=vec2(abs(p.x)-uField.x,max(-p.y,p.y-uField.y)); float out_=max(e.x,e.y);\n"
        + " float lod=clamp(log2(dist*.10),0.,5.); vec3 g=turf(p,fwidth(p.y)*.8,lod);\n"
        + " float near=smoothstep(26.,3.,dist); vec3 f=texture(uTex,p*1.7).rgb; vec3 f2=texture(uTex,p*vec2(5.1,3.7)).rgb; vec3 f3=texture(uTex,p*vec2(3.1,.55)).rgb; vec3 f4=texture(uTex,p*vec2(11.3,4.9)).rgb; float near2=smoothstep(12.,2.,dist); g*=1.+((f.g-.5)*.34+(f2.b-.5)*.42)*near+(f3.g-.5)*.16*smoothstep(44.,6.,dist)+(f4.b-.5)*.6*near2;\n"
        + " float l=0.; if(out_<.3){ l=max(l,ln(abs(out_))); if(out_<.055&&p.y>-.055){ l=max(l,ln(bx(p,vec2(9.16,5.5)))); l=max(l,ln(bx(p,vec2(20.16,16.5)))); float r=length(p-vec2(0.,11.)); l=max(l,1.-smoothstep(.10,.14,r)); if(p.y>16.5) l=max(l,ln(abs(r-9.15))); l=max(l,ln(abs(p.y-uField.y+.06))); } }\n"
        + " float rough=.72+.5*f.r*near+(1.-near)*.2; g=mix(g,uLine,clamp(l*rough,0.,.93));\n"
        + " vec3 ou=uOut*(.86+.24*texture(uTex,p*.05).g+.12*texture(uTex,p*.4).r); g=mix(g,ou,smoothstep(uField.z,uField.z+.5,max(e.x,e.y*uField.w)));\n"
        + " float occ=1.; for(int i=0;i<8;i++){ vec4 s=uSpots[i]; if(s.w>0.){ float r=length((p-s.xy)/s.z); occ*=1.-s.w*(1.-smoothstep(.15,1.,r)); } }\n"
        + " float sh=shade(vP,vec3(0.,1.,0.)); vec3 v=(uEye-vP)/dist; g*=g*.58; g=mix(vec3(dot(g,vec3(.3,.6,.1))),g,.86); float to=max(0.,dot(-v,normalize(vec3(uSun.x,0.,uSun.z)))),up=1.-abs(v.y); vec3 c=g*(uAmb*.85+uSunCol*(uSun.y*.75+.13)*sh)*occ; c+=uSunCol*g*vec3(1.1,1.08,.62)*pow(to,3.)*up*.55*sh*(1.-uNight*.8); c+=uSunCol*.010*pow(to,8.)*up*up*sh;\n"
        + " o=vec4(haze(film(c),vP),1.); }\n";

    /** Real blades around the ball. aPos: foot x, foot z, which corner; aNor: lean and height. */
    static final String BLADE_V = V + "uniform vec3 uEye; uniform float uTime; uniform vec4 uAt; uniform mat4 uVP;\n" + GRASS
        + "layout(location=0) in vec3 aPos; layout(location=1) in vec4 aNor; out vec3 vP,vC; out float vT;\n"
        + "void main(){ vec2 f=aPos.xy+uAt.xz; float r=length(aPos.xy)/uAt.w; float tip=aPos.z>1.5?1.:0.; float side=aPos.z<.5?-1.:aPos.z<1.5?1.:0.; float h=(.020+.030*aNor.w)*smoothstep(1.,.55,r);\n"
        + " vec2 d=normalize(aNor.xz+.001); float wind=sin(uTime*1.6+f.x*1.3+f.y*.9)*.25; vec3 p=vec3(f.x+side*.0048*d.y,tip*h,f.y-side*.0048*d.x); p.xz+=tip*h*(aNor.xz*.8+vec2(wind,wind*.4)); vP=p; vC=turf(f,.05,0.)*mix(.88,1.30+.25*aNor.y,tip); vT=tip; gl_Position=uVP*vec4(p,1.); }\n";
    static final String BLADE_F = F + LIGHT
        + "in vec3 vP,vC; in float vT; void main(){ float sh=shade(vP,vec3(0.,1.,0.)); vec3 v=normalize(uEye-vP); vec3 b=vC*vC*.62; b=mix(vec3(dot(b,vec3(.3,.6,.1))),b,.86); float to=max(0.,dot(-v,normalize(vec3(uSun.x,0.,uSun.z)))); vec3 c=b*(uAmb*.85+uSunCol*(uSun.y*.75+.13)*sh)*(.80+.25*vT); c+=b*uSunCol*vec3(1.15,1.1,.6)*(.06+pow(to,3.)*1.1)*sh*vT*(1.-uNight*.8); o=vec4(haze(film(c),vP),1.); }\n";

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
        + " c*=1.-seam*.22; vec3 n=normalize(vN),v=normalize(uEye-vP); float sh=shade(vP,n); c*=c; vec3 l=lit(c,n,.12,sh); float nv=max(0.,dot(n,v)); vec3 e=reflect(-v,n),sk=skyBase(vec3(e.x,abs(e.y),e.z)); l*=mix(1.,.45,smoothstep(.35,-.9,n.y)*smoothstep(.6,.1,vP.y)); l+=uSunCol*pow(max(0.,dot(normalize(uSun+v),n)),70.)*.55*sh+sk*sk*(.03+.30*pow(1.-nv,4.)); l+=(c+.02)*uSunCol*pow(1.-nv,3.)*pow(max(0.,dot(-v,uSun)),2.)*1.4*max(sh,.3); l=film(l); o=vec4(haze(l,vP),1.); }\n";

    static final String SHADOW_F = F + "void main(){ o=vec4(1.); }\n";

    static final String SHADOW_CUT_F = F + "in vec3 vP; uniform float uCut; void main(){ if(vP.z<uCut) discard; o=vec4(1.); }\n";

    static final String FX_V = V + "layout(location=0) in vec3 aPos; layout(location=1) in vec3 aUv; layout(location=2) in vec4 aCol; uniform mat4 uVP; out vec3 vU; out vec4 vC; void main(){ vU=aUv; vC=aCol; gl_Position=uVP*vec4(aPos,1.); }\n";
    /** 0 ring, 1 soft disc, 2 target, 3 plain, 4 ribbon (a soft streak), 5 spark. */
    static final String FX_F = F
        + "in vec3 vU; in vec4 vC; void main(){ float k=floor(vU.z+.001),t=fract(vU.z+.001)/.9; float r=length(vU.xy),a=1.; vec3 c=vC.rgb; float w=fwidth(r)*1.2;\n"
        + " if(k<.5){ float th=.05+.2*t; a=(1.-smoothstep(1.-w,1.,r))*smoothstep(1.-th-w,1.-th,r); }\n"
        + " else if(k<1.5) a=1.-smoothstep(min(t,.98),1.,r);\n"
        + " else if(k<2.5){ a=1.-smoothstep(1.-w,1.,r); float b=smoothstep(.70-w,.70+w,r)+(1.-smoothstep(.36-w,.36+w,r)); c=mix(vec3(1.,.98,.93),c,clamp(b,0.,1.)); }\n"
        + " else if(k<3.5) a=1.; else if(k<4.5){ float y=abs(vU.y); a=(1.-y)*(1.-y)*(.6+.4*(1.-y)); } else { float s=max(0.,1.-r); a=s*s*s+.5*max(0.,1.-abs(vU.x)*14.)*s+.5*max(0.,1.-abs(vU.y)*14.)*s; }\n"
        + " o=vec4(c,vC.a*a); if(o.a<.004) discard; }\n";

    static final String NET_V = V + "layout(location=0) in vec3 aPos; layout(location=1) in vec2 aUv; uniform mat4 uVP; out vec2 vU; out vec3 vP; void main(){ vP=aPos; vU=aUv; gl_Position=uVP*vec4(aPos,1.); }\n";
    /** Square mesh, eleven centimetres; thins to an even veil far away instead of shimmering. */
    static final String NET_F = F
        + "in vec2 vU; in vec3 vP; uniform vec4 uTint; void main(){ vec2 q=vU/.115; vec2 g=abs(fract(q)-.5)*2.; vec2 w=fwidth(q)*2.; float th=.085; vec2 l=clamp((g-(1.-th))/max(w,vec2(.001))+.5,0.,1.)*min(vec2(1.),vec2(th*2.2)/max(w,vec2(.001))); float a=max(l.x,l.y); a=mix(a,.20,smoothstep(.7,1.6,max(w.x,w.y))); o=vec4(uTint.rgb,a*uTint.a); if(o.a<.01) discard; }\n";

    static final String UI_V = V
        + "layout(location=0) in vec2 aPos; layout(location=1) in vec4 aUv; layout(location=2) in vec4 aPar; layout(location=3) in vec4 aCol; uniform vec4 uScale; out vec4 vU,vA; out vec4 vC;\n"
        + "void main(){ vU=aUv; vA=aPar; vC=aCol; gl_Position=vec4(aPos*uScale.xy+uScale.zw,0.,1.); }\n";
    /** vA.w: 0 a shape, 1 a letter, 2 a picture, -1 dusk rising from the bottom, -2 light fading out to the right, -3 a plain dimmer, -4 the darker corners of a lens, -5 dusk from the top. */
    static final String UI_F = F
        + "in vec4 vU,vA; in vec4 vC; uniform sampler2D uTex,uImg; uniform float uPx;\n"
        + "void main(){ float a; vec3 c=vC.rgb; if(vA.w>1.5){ o=texture(uImg,vU.xy); o.a*=vC.a; if(o.a<.003) discard; return; }\n"
        + " if(vA.w>.5){ float d=texture(uTex,vU.xy).r; float w=max(fwidth(d)*.75,.004); w=max(w,vA.z); a=smoothstep(.5-vA.x-w,.5-vA.x+w,d); }\n"
        + " else { vec2 q=abs(vU.xy)-vU.zw+vA.x; float d=length(max(q,0.))+min(max(q.x,q.y),0.)-vA.x; float s=max(vA.z,uPx*.5); a=clamp(.5-d/(2.*s),0.,1.); if(vA.z>uPx) a=a*a*(3.-2.*a); if(vA.y>0.) a*=clamp(.5+(d+vA.y)/(2.*s),0.,1.);\n"
        + "  float n=fract(52.9829189*fract(dot(gl_FragCoord.xy,vec2(.06711056,.00583715))))-.5;\n"
        + "  if(vA.w<-.5&&vA.w>-1.5) a*=smoothstep(-1.,1.,vU.y/vU.w)*(1.+n*.03); else if(vA.w<-1.5&&vA.w>-2.5) a*=1.-smoothstep(-.9,1.,vU.x/vU.z); else if(vA.w<-4.5) a*=(1.-smoothstep(-1.,1.,vU.y/vU.w))*(1.+n*.03); else if(vA.w<-3.5){ vec2 e=vU.xy/vU.zw; a=smoothstep(.55,1.75,dot(e,e))+n*.012; } }\n"
        + " o=vec4(c,vC.a*a); if(o.a<.003) discard; }\n";
}
