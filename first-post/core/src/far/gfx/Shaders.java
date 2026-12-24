package far.gfx;

/** All shader programs. The world is lit in full and then engraved: see GRAVE. */
public final class Shaders {
    /** Light in one place: a warm sun with soft shadows, sky above, light thrown back by the ground, haze with distance, and a gentle film curve. */
    private static final String LIGHT =
        "uniform vec4 uSun,uLit,uSky,uGnd,uFog,uEye;uniform mat4 uM0,uM1;uniform sampler2D uS0,uS1;uniform vec4 uQ;"
        + "float un(vec4 c){return dot(c.rgb,vec3(1.0,1.0/255.0,1.0/65025.0));}"
        // Four neighbours, blended by where between them the point lies: an edge one pixel of the shadow picture wide.
        + "float sh(sampler2D t,vec3 q,float n){if(q.x<0.004||q.y<0.004||q.x>0.996||q.y>0.996||q.z>0.998)return 1.0;"
        + "vec2 p=q.xy*n-0.5,i=floor(p),f=p-i;vec2 a=(i+0.5)/n;float e=1.0/n;f=f*f*(3.0-2.0*f);"
        + "float x=step(q.z,un(texture2D(t,a)));"
        + "if(uQ.x<0.5)return x;"
        + "float y=step(q.z,un(texture2D(t,a+vec2(e,0.0)))),z=step(q.z,un(texture2D(t,a+vec2(0.0,e)))),w=step(q.z,un(texture2D(t,a+vec2(e,e))));"
        + "return mix(mix(x,y,f.x),mix(z,w,f.x),f.y);}"
        + "float sun(vec3 p,vec3 n,float b){vec3 o=p+n*b;float a=uQ.y>0.0?sh(uS0,(uM0*vec4(o,1.0)).xyz,uQ.y):1.0;return min(a,uQ.z>0.0?sh(uS1,(uM1*vec4(o,1.0)).xyz,uQ.z):1.0);}"
        + "vec3 film(vec3 x){x*=uQ.w;return sqrt(clamp((x*(2.51*x+0.03))/(x*(2.43*x+0.59)+0.14),0.0,1.0));}"
        + "vec3 haze(vec3 o,vec3 p){float d=distance(p,uEye.xyz);return mix(o,uFog.rgb,1.0-exp(-pow(d*uFog.a,1.7)));}"
        + "vec3 sky(vec3 n){return mix(uGnd.rgb,uSky.rgb,n.y*0.5+0.5);}";
    /**
     * The engraver's hand. A lit colour becomes a pale printed tint with lines of dark ink cut over it: the lines follow t.y over the
     * surface, swell where it is dark, cross where it is darkest, and keep the same distance on the page however far away the surface is.
     */
    private static final String GRAVE =
        "uniform vec4 uInk,uPaper,uTint,uSpot;"
        // uInk: key ink and the distance between lines in pixels. uPaper: paper colour, and how much of it shows through.
        + "float cut(float t,float tone){float f=length(vec2(dFdx(t),dFdy(t)))+1e-7,s=log2(f*uInk.a),l=floor(s),r=s-l,k=exp2(-l),q=t*k,i=floor(q+0.5),d=abs(q-i),a=f*k;"
        + "float w=tone*0.5*(mod(i,2.0)<0.5?1.0+r:1.0-r);return clamp((w-d)/a+0.5,0.0,1.0)*clamp(w/a*1.6,0.0,1.0);}"
        // The scenery is printed in three inks only: line ink, one tint over paper, and a spot colour for whatever was warm. uTint.a: how strictly.
        + "vec3 press(vec3 u){float g=dot(u,vec3(0.30,0.59,0.11)),w=clamp((u.r-max(u.g,u.b))*3.4-0.30,0.0,1.0);vec3 b=mix(mix(uInk.rgb,uTint.rgb,smoothstep(0.02,0.36,g)),uPaper.rgb,smoothstep(0.42,0.90,g));"
        + "b=mix(b,mix(uInk.rgb,uSpot.rgb,smoothstep(0.0,0.42,g))+0.25*max(0.0,g-0.5),w);return mix(u,b,uTint.a);}"
        + "vec3 grave(vec3 c,vec3 b,vec2 t,float m){float g=dot(c,vec3(0.30,0.59,0.11)),k=clamp(1.04-g*1.12,0.0,1.0);float e=cut(t.y,k*0.78*m);"
        + "e=max(e,cut((t.x+t.y)*0.7071,clamp((k-0.52)*1.9,0.0,1.0)*0.62*m));"
        + "vec3 u=mix(mix(c,b,0.45),uPaper.rgb,uPaper.a);u=mix(u,uPaper.rgb,0.10*smoothstep(0.55,0.95,g));return mix(press(u),uInk.rgb,e*0.86);}";
    private static final String BONES =
        "uniform vec4 uB[39];vec3 at(vec3 p,float b){int i=int(b+0.5)*3;vec4 q=vec4(p,1.0);return vec3(dot(uB[i],q),dot(uB[i+1],q),dot(uB[i+2],q));}"
        + "vec3 to(vec3 n,float b){int i=int(b+0.5)*3;return vec3(dot(uB[i].xyz,n),dot(uB[i+1].xyz,n),dot(uB[i+2].xyz,n));}"
        + "vec3 sk(vec3 p,vec4 b){return at(p,b.x)*b.z+at(p,b.y)*(1.0-b.z);}vec3 rt(vec3 n,vec4 b){return to(n,b.x)*b.z+to(n,b.y)*(1.0-b.z);}";
    private static final String HP = "#extension GL_OES_standard_derivatives : enable\nprecision highp float;";
    private static final String PACK = "varying float vD;vec4 pk(float d){vec3 e=fract(d*vec3(1.0,255.0,65025.0));e.xy-=e.yz/255.0;return vec4(e,1.0);}";

    public final Prog scene, leaf, grass, figure, line, ball, cast, castLeaf, castMan, sky, sea, ui, soft, ribbon;

    /** A program with its uniforms looked up by name once. */
    public static final class Prog {
        final Gl gl;
        public final int id;
        private final java.util.HashMap<String, Integer> at = new java.util.HashMap<String, Integer>();
        Prog(Gl gl, String v, String f, String... a) { this.gl = gl; id = gl.program(v, f, a); }
        public int u(String n) {
            Integer i = at.get(n);
            if (i == null) at.put(n, i = gl.uniform(id, n));
            return i;
        }
        /** A colour as light, ready to be added up; k is its strength. */
        public void light(String n, int c, float k, float a) { float r = (c >> 16 & 255) / 255f, g = (c >> 8 & 255) / 255f, b = (c & 255) / 255f; gl.set4(u(n), r * r * k, g * g * k, b * b * k, a); }
        public void rgb(String n, int c, float a) { gl.set4(u(n), (c >> 16 & 255) / 255f, (c >> 8 & 255) / 255f, (c & 255) / 255f, a); }
    }

    public Shaders(Gl gl) {
        String wind = "uniform float uTime;vec3 wd(vec3 a,float s){float k=max(s,0.0);return a+vec3(k*sin(uTime*1.1+a.x*0.35+a.z*0.5)*0.12+k*sin(uTime*2.7+a.x*1.9+a.y*2.3)*0.025,0.0,k*sin(uTime*0.8+a.z*0.4)*0.05);}";
        scene = new Prog(gl,
            "uniform mat4 uVp;" + wind + "attribute vec3 aP;attribute vec3 aN;attribute vec4 aC;attribute vec3 aM;varying vec3 vC,vN,vP;varying float vS,vK;varying vec2 vU;varying vec4 vW;"
            + "void main(){vec3 p=wd(aP,aC.a);vC=aC.rgb*aC.rgb;vN=aN;vP=p;vS=aC.a;vU=aM.xy;float k=floor(aM.z);vK=fract(aM.z);vW=vec4(step(k,0.5),step(0.5,k)*step(k,1.5),step(1.5,k)*step(k,2.5),step(2.5,k));gl_Position=uVp*vec4(p,1.0);}",
            HP + "varying vec3 vC,vN,vP;varying float vS,vK;varying vec2 vU;varying vec4 vW;uniform sampler2D uD;" + LIGHT + GRAVE
            + "void main(){float d=dot(texture2D(uD,vU),vW),e=dot(texture2D(uD,vU*0.23),vec4(1.0,0.0,0.0,0.0));vec3 c=vC*(1.0+(d-0.5)*2.0*vK)*(1.0+(e-0.5)*0.35);vec3 o;"
            // Lamps, lava and windows give their own light.
            + "if(vS<-0.5)o=vC*(1.6+0.4*d);else{vec3 n=normalize(vN);float l=dot(n,uSun.xyz);vec3 v=normalize(uEye.xyz-vP);"
            + "float s=l>-0.1?sun(vP,n,0.10):0.0;float ao=0.60+0.40*smoothstep(-0.1,1.3,vP.y);ao=mix(ao,1.0,step(0.9,n.y)*step(vP.y,0.3));"
            + "o=c*(uLit.rgb*max(0.0,l*0.92+0.08)*s+sky(n)*ao);float r=1.0-max(0.0,dot(n,v));o+=uSky.rgb*r*r*r*0.10*ao;}"
            + "vec2 t=vU*4.0;t.y+=(e-0.5)*0.9*vW.w+(d-0.5)*0.05*vW.w;vec3 f=film(haze(o,vP));gl_FragColor=vec4(vS<-0.5?f:grave(f,film(haze(vC*uLit.rgb*0.8,vP)),t,1.0),1.0);}", "aP", "aN", "aC", "aM");
        leaf = new Prog(gl,
            "uniform mat4 uVp;" + wind + "attribute vec3 aP;attribute vec3 aN;attribute vec4 aC;attribute vec3 aM;varying vec3 vC,vN,vP,vL;varying vec2 vU;"
            + "void main(){vec3 p=wd(aP,aC.a);vC=aC.rgb*aC.rgb;vN=aN;vP=p;vU=aM.xy;vL=vec3(0.0,0.0,aM.z);gl_Position=uVp*vec4(p,1.0);}",
            HP + "varying vec3 vC,vN,vP,vL;varying vec2 vU;uniform sampler2D uD;" + LIGHT + GRAVE
            + "void main(){vec4 t=texture2D(uD,vU);if(t.a<0.42)discard;vec3 n=normalize(vN);float l=dot(n,uSun.xyz);"
            + "vec3 c=vC*(0.35+1.25*t.r*t.r+0.25*t.r);"
            // Blossom keeps the colour; its leaves stay green.
            + "if(vL.z>0.5)c=t.g>0.75?vC*(0.35+0.95*t.r):t.g>0.25?vec3(0.85,0.62,0.12)*t.r:vec3(0.10,0.21,0.07)*(0.5+1.4*t.r);"
            + "float s=l>-0.35?sun(vP,n,0.35):0.0;float thin=max(0.0,dot(normalize(vP-uEye.xyz),uSun.xyz));"
            + "vec3 o=c*(uLit.rgb*(max(0.0,l*0.75+0.25)*s)+uLit.rgb*vec3(1.05,1.15,0.4)*thin*thin*0.35*s+sky(n)*(0.62+0.38*t.r));"
            + "vec3 f2=film(haze(o,vP));gl_FragColor=vec4(grave(f2*(0.75+0.35*t.r),film(haze(c*uLit.rgb*0.8,vP)),vec2(vP.x+vP.z,vP.y+t.r*0.5+0.25*sin(vP.x*1.7+vP.z*1.3)),0.95),1.0);}", "aP", "aN", "aC", "aM");
        grass = new Prog(gl,
            "uniform mat4 uVp;attribute vec3 aP;varying vec3 vP;void main(){vP=aP;gl_Position=uVp*vec4(aP,1.0);}",
            HP + "varying vec3 vP;uniform sampler2D uD;uniform vec4 uA,uBb,uR,uDirt,uK;" + LIGHT + GRAVE
            // uK: how much snow or sand lies over it, how rough the rough is, sheen.
            + "void main(){vec2 q=vP.xz;float dist=distance(vP,uEye.xyz);vec4 f=texture2D(uD,q*0.42),m=texture2D(uD,vec2(q.y,-q.x)*0.093),w=texture2D(uD,q*0.017);"
            + "float blade=mix(f.g,m.g,0.35),edge=max(abs(q.x)-33.3,max(-q.y-5.0,q.y-53.0))+(m.r-0.5)*2.2;float field=1.0-smoothstep(-0.25,0.35,edge);"
            // Mown one way, then the other: each band leans toward or away from the eye.
            + "vec3 v=normalize(uEye.xyz-vP);float band=smoothstep(-0.10,0.10,sin(q.y*0.71400+0.9+(m.r-0.5)*0.10));float lean=(band*2.0-1.0);"
            + "vec3 c=mix(uA.rgb,uBb.rgb,band)*(1.0+lean*0.10*(0.4+0.6*abs(v.z)));c*=0.52+0.95*blade;c*=0.86+0.28*w.r;c=mix(c,c*vec3(1.12,1.04,0.80),smoothstep(0.45,0.8,w.r)*0.6);"
            // Worn ground in the goalmouth and round the penalty spot.
            + "vec2 a=vec2(q.x*0.24,(q.y-0.6)*0.55),b=vec2(q.x,q.y-11.0)*0.8,e=vec2(q.x*0.09,(q.y-8.0)*0.14);"
            + "float worn=0.95*exp(-dot(a,a))+0.75*exp(-dot(b,b))+0.24*exp(-dot(e,e));worn=smoothstep(0.42,0.80,worn+(m.a-0.5)*0.55+(f.r-0.5)*0.30)*uDirt.a;c=mix(c,uDirt.rgb*(0.55+0.8*f.r),worn*0.85);"
            + "vec3 r=uR.rgb*mix(0.50+1.0*blade,0.70+0.6*m.r+0.3*(f.a-0.5),uK.x)*(0.80+0.4*w.r);r=mix(r,r*vec3(1.25,1.08,0.7),smoothstep(0.4,0.75,w.g*0.5+w.r*0.5)*uK.y);c=mix(r,c,field);"
            + "vec3 n=normalize(vec3((f.r-0.5)*0.5*(1.0-uK.x*0.5),1.0,lean*0.10*field+(m.r-0.5)*0.35));"
            + "float s=sun(vP,vec3(0.0,1.0,0.0),0.02);vec3 o=c*(uLit.rgb*max(0.0,dot(n,uSun.xyz))*s+uSky.rgb*(0.75+0.25*blade));"
            + "float g=1.0-max(0.0,v.y);o+=uLit.rgb*c*pow(g,4.0)*(0.35*s+0.1)*blade;"
            + "float wv=(m.r-0.5)*0.9+(f.r-0.5)*0.10;vec2 t=mix(vec2(q.x+q.y,q.x*0.5-q.y),vec2(q.x-q.y,q.x*0.5+q.y),band);t=mix(q+vec2(0.0,wv*2.5),t+wv*0.35,field);"
            + "vec3 z=film(haze(o,vP));gl_FragColor=vec4(grave(z,film(haze(mix(uR.rgb,mix(uA.rgb,uBb.rgb,band),field)*uLit.rgb*0.75,vP)),t,0.80),1.0);}", "aP");
        figure = new Prog(gl,
            "uniform mat4 uVp;uniform vec4 uC[17];attribute vec3 aP;attribute vec3 aN;attribute vec4 aB;attribute vec3 aT;varying vec3 vC,vN,vP,vQ,vT,vO;varying float vK,vM;" + BONES
            + "void main(){vec3 p=sk(aP,aB);vN=rt(aN,aB);vO=aN;vP=p;vQ=aP-vec3(0.0,1.07,0.0);vec4 c=uC[int(aB.w+0.5)];vC=c.rgb*c.rgb;vM=c.a;vK=aB.w;vT=aT;gl_Position=c.a<0.0?vec4(2.0,2.0,2.0,1.0):uVp*vec4(p,1.0);}",
            HP + "varying vec3 vC,vN,vP,vQ,vT,vO;varying float vK,vM;uniform vec4 uTone,uKit,uTrim,uNum,uInk2,uFace,uIris,uBrow;uniform sampler2D uD,uF;" + LIGHT + GRAVE
            // Shirt patterns, drawn from the shirt's own coordinates. uKit: second colour and pattern number.
            + "float st(float e,float x){return smoothstep(e-0.012,e+0.012,x);}float w2(float x){float f=fract(x);return smoothstep(0.23,0.27,f)-smoothstep(0.73,0.77,f);}"
            + "float pat(vec3 q,float t){if(t<0.5)return 0.0;if(t<1.5)return w2(q.y*7.0+0.35);if(t<2.5)return w2(q.x*8.0);"
            + "if(t<3.5)return (1.0-st(0.05,abs(q.y-0.27-q.x*1.1)))*step(abs(q.x),0.185);if(t<4.5)return st(0.0,q.x);if(t<5.5)return 1.0-smoothstep(0.050,0.054,abs(q.y-0.27));"
            + "if(t<6.5)return abs(step(0.5,fract(q.x*9.0+0.25))-step(0.5,fract(q.y*9.0)));"
            + "if(t<7.5)return step(abs(q.y-0.27),0.045)*w2((q.x+q.y)*11.0);return smoothstep(0.80,0.85,fract(q.x*22.0+0.4));}"
            + "float dig(float d,vec2 u){if(u.x<0.0||u.x>1.0||u.y<0.0||u.y>1.0)return 0.0;vec2 k=(vec2(mod(d,5.0),floor(d/5.0))+u)*vec2(0.2,0.5);float a=texture2D(uF,k).a;return a;}"
            + "void main(){vec3 c=vC,n=normalize(vN),v=normalize(uEye.xyz-vP);float ao=vT.z,gl=0.0,sh=20.0,wrap=0.08;vec3 deep=vec3(0.0);float shade=1.0;"
            + "if(vM<0.5){"
            // Cloth: knit, creases that bend the light, piping, crest and number.
            + "vec2 u=vec2(vT.x*2.0+vQ.x*1.3,vT.y*1.9+vQ.x*0.9);float e=0.018,h=texture2D(uD,u).g,hx=texture2D(uD,u+vec2(e,0.0)).g,hy=texture2D(uD,u+vec2(0.0,e)).g;"
            + "vec3 t=normalize(cross(vec3(0.0,1.0,0.0),n)+vec3(1e-4)),b=cross(n,t);float am=vK>4.5&&vK<5.5?0.30:1.15;n=normalize(n+am*((h-hx)*t+(h-hy)*b));ao*=mix(1.0,0.72+0.45*h,am);"
            + "bool top=vK<2.5||(vK>10.5&&vK<11.5);if(top){vec3 k=uKit.rgb*uKit.rgb;c=mix(c,k,pat(vQ,uKit.a));"
            + "if(vK<2.5){c=mix(c,uTrim.rgb,(1.0-smoothstep(0.010,0.013,abs(abs(vO.x)-0.985)*0.6+0.0*vQ.y))*step(vQ.y,0.34)*uTrim.a);"
            + "if(vO.z<-0.1){vec2 q=(vec2(-vQ.x,vQ.y)-vec2(0.092,0.345))/vec2(0.026,0.032);vec2 a=abs(q);float inb=max(a.x,a.y);float tooth=0.10*step(0.5,fract((a.x>a.y?q.y:q.x)*2.5));if(inb<1.0+tooth-0.1)c=vec3(0.95,0.90,0.78);if(inb<0.74)c=dot(uTrim.rgb,vec3(0.33))>0.45?vec3(0.62,0.05,0.05):uTrim.rgb;if(length(q-vec2(0.0,-0.05))<0.36)c=vec3(0.95,0.90,0.78);}"
            + "if(vO.z>0.1&&uNum.z>0.5){vec2 q=vec2(vQ.x,0.365-vQ.y);float w=0.100,hh=0.215,m=0.0;if(uNum.z<1.5)m=dig(uNum.x,vec2(q.x/w+0.5,q.y/hh));else m=max(dig(uNum.x,vec2(q.x/w+1.0,q.y/hh)),dig(uNum.y,vec2(q.x/w,q.y/hh)));c=mix(c,vec3(dot(uInk2.rgb,vec3(0.33))>0.3?0.02:0.75),smoothstep(0.30,0.38,m)*0.85);c=mix(c,uInk2.rgb,smoothstep(0.47,0.55,m));}}}"
            + "else if(vK>4.5&&vK<5.5){float y=vT.y;c=mix(c,uTrim.rgb,step(0.429,y)*step(y,0.436)+step(0.446,y)*step(y,0.453));c*=0.86+0.22*abs(sin(vT.x*125.0));}"
            + "else if(vK>3.5&&vK<4.5){float x=abs(vQ.x);c=mix(c,uTrim.rgb,(1.0-smoothstep(0.10,0.13,abs(abs(vO.x)-1.0)))*step(vQ.y,-0.12)*uTrim.a);}"
            + "float kn=texture2D(uD,vec2(vT.x*9.0+vQ.x*7.0,vT.y*17.0)).r;c*=0.80+0.30*kn;gl=0.05;sh=10.0;wrap=0.16;"
            + "}else if(vM<2.5){"
            // Skin, and on the face the features: blush, brows, lips, stubble.
            + "float po=texture2D(uD,vT.xy*7.0+vQ.xy*3.0).a;c*=0.93+0.14*po;wrap=0.22;deep=vec3(0.30,0.075,0.03);gl=0.16;sh=22.0;"
            + "if(vM>1.5){vec2 q=vT.xy;float a=abs(q.x);c=mix(c,c*vec3(1.06,0.72,0.66),0.55*exp(-pow(length(vec2(a-0.062,q.y+0.030))/0.030,2.0))+0.30*exp(-pow(length(vec2(q.x,q.y+0.030))/0.017,2.0)));"
            + "float st2=smoothstep(-0.020,-0.055,q.y)*(1.0-smoothstep(0.075,0.115,a))*uBrow.a;c=mix(c,uBrow.rgb,st2*0.42*(0.6+0.6*po));"
            // Shadow and lash line round the eye.
            + "vec2 y=vec2(a-0.0425,q.y-0.016);float ed=length(y/vec2(0.0245,0.0165));c*=1.0-0.28*exp(-pow((ed-1.0)/0.30,2.0));"
            + "float bx=clamp((a-0.018)/0.052,0.0,1.0),by=0.043+0.011*sin(bx*2.6)+uFace.z*0.010-uFace.w*0.010*(1.0-bx),bw=0.0062*(1.0-0.65*bx)*smoothstep(-0.02,0.10,bx+0.02)*step(a,0.070)*step(0.018,a);"
            + "float br=1.0-smoothstep(bw*0.6,bw,abs(q.y-by));c=mix(c,uBrow.rgb,br*(0.72+0.35*po));"
            // Mouth: uFace.x smiles, uFace.y opens.
            + "float mx=a/(0.031+0.010*max(0.0,uFace.x)),cv=-0.064+uFace.x*0.0105*mx*mx-uFace.y*0.004;float in1=step(mx,1.0),gap=uFace.y*0.0135*(1.0-mx*mx);float my=q.y-cv;"
            + "float up=0.0068*(1.0-mx*mx)*(1.0-0.30*exp(-pow(q.x/0.006,2.0))),lo=0.0088*(1.0-mx*mx);vec3 lip=c*vec3(0.92,0.52,0.50);"
            + "c=mix(c,lip,in1*0.80*smoothstep(-lo-gap-0.0015,-lo-gap,my)*(1.0-smoothstep(up,up+0.0015,my)));"
            + "c=mix(c,c*0.35,in1*(1.0-smoothstep(0.0006,0.0018,abs(my)))*(1.0-smoothstep(0.85,1.0,mx)));"
            + "if(in1>0.5&&my<0.0&&my>-gap){c=my>-gap*0.42?vec3(0.86,0.83,0.77):vec3(0.16,0.035,0.035);gl=0.0;}}"
            + "}else if(vM<3.5){"
            // Hair: strands along each lock, and a band of light across them.
            + "float a=texture2D(uD,vec2(vT.x*1.7,vT.y*0.35)).b;c*=0.50+0.85*a;ao*=0.85+0.15*a;vec3 hv=normalize(uSun.xyz+v);float th=dot(normalize(vec3(0.0,1.0,0.0)-n*n.y+vec3(1e-4)),hv);"
            + "shade=1.0;gl=0.0;wrap=0.14;deep=vec3(0.0);float sp=pow(max(0.0,1.0-th*th),26.0)*(0.35+0.8*a);c+=(c*1.6+0.012)*sp*0.55;"
            + "}else if(vM<4.5){"
            // Leather or plastic: two tones and a crisp highlight.
            + "if(vK>5.5&&vK<6.5){float z=vT.x*0.2,y=vT.y*0.125;float a=smoothstep(0.003,0.005,0.011-abs((z+0.035)*0.55-(0.072-y)))*step(0.05,abs(vO.x))*step(z,0.03)*step(-0.115,z);c=mix(c,uTrim.rgb,a);c=mix(c,c*0.55,smoothstep(0.045,0.055,z)*0.6);float seam=1.0-smoothstep(0.0008,0.0020,abs(z+0.120+0.02*vO.x*vO.x));c*=1.0-0.35*seam;}"
            + "c*=0.94+0.12*texture2D(uD,vT.xy*1.5).a;gl=0.55;sh=48.0;"
            + "}else if(vM<5.5){"
            // Eyes, with lids that close.
            + "vec2 q=vec2(vT.x,vT.y);float a=length((q-uFace.xy*0.0-vec2(0.0,0.02))*vec2(1.0,1.0));if(vT.x>2.0)a=2.0;c=vec3(0.80,0.78,0.75)*(1.0-0.35*smoothstep(0.1,0.7,q.y));"
            + "float ir=1.0-smoothstep(0.45,0.50,a);c=mix(c,uIris.rgb*(0.55+0.9*smoothstep(0.42,0.18,a)),ir);c=mix(c,c*0.3,ir*smoothstep(0.37,0.47,a));c=mix(c,vec3(0.006),1.0-smoothstep(0.21,0.25,a));"
            + "gl=0.9;sh=120.0;wrap=0.25;float lid=mix(0.34-0.22*max(0.0,uFace.x)*uFace.y,-0.9,uIris.a)-0.22*q.x*q.x,ll=-0.52+0.20*q.x*q.x+0.14*max(0.0,uFace.x);"
            + "if(q.y>lid||q.y<ll){vec3 k=uTone.rgb*uTone.rgb;c=k*0.86;gl=0.10;sh=20.0;deep=vec3(0.30,0.075,0.03);if(q.y<lid+0.13&&q.y>lid)c=uBrow.rgb*0.25;}"
            + "else{float hl=1.0-smoothstep(0.07,0.12,length(q-vec2(0.15,0.17)));c+=vec3(0.9)*hl;}"
            + "}else{gl=vM<6.5?1.1:0.10;sh=vM<6.5?34.0:12.0;}"
            + "float l=dot(n,uSun.xyz);float s=sun(vP,normalize(vN),0.045);if(vM>1.5&&vM<2.5||vM>4.5&&vM<5.5)s=0.55+0.45*s;"
            + "vec3 d=max(vec3(0.0),(vec3(l)+wrap+deep)/(1.0+wrap+deep));vec3 o=c*(uLit.rgb*d*mix(vec3(s),vec3(1.0),deep*0.35)*mix(1.0,ao,0.55)+sky(n)*ao);"
            + "vec3 hh=normalize(uSun.xyz+v);float f=pow(1.0-max(0.0,dot(n,v)),4.0);float sp=pow(max(0.0,dot(n,hh)),sh)*gl*s;vec3 sc=vM>5.5&&vM<6.5?c*2.5:vec3(1.0);"
            + "o+=uLit.rgb*sp*sc*0.55+uSky.rgb*f*(0.22+gl*0.5)*ao;if(vM>5.5&&vM<6.5)o+=c*sky(reflect(-v,n))*1.2;"
            + "vec2 t=vec2(vT.x*0.5+vQ.x,vQ.y+vO.y*0.020+vQ.z*0.18);if(vM<0.5)t.y+=(texture2D(uD,vec2(vT.x*2.0+vQ.x*1.3,vT.y*1.9+vQ.x*0.9)).g-0.5)*0.026;"
            + "if(vM>2.5&&vM<3.5)t=vec2(vT.y,vT.x*0.35);vec3 z=film(haze(o,vP));float lum=vM>4.5&&vM<5.5?0.0:vM>0.5&&vM<2.5?0.62:0.80;gl_FragColor=vec4(grave(z,film(haze(c*uLit.rgb*0.85,vP)),t,lum),1.0);}", "aP", "aN", "aB", "aT");
        ball = new Prog(gl,
            "uniform mat4 uVp;attribute vec3 aP;attribute vec3 aN;attribute vec4 aC;varying vec3 vN,vP,vO;void main(){vN=aN;vP=aP;vO=aC.rgb*2.0-1.0;gl_Position=uVp*vec4(aP,1.0);}",
            HP + "varying vec3 vN,vP,vO;uniform sampler2D uD;uniform vec4 uA,uBb;" + LIGHT + GRAVE
            // uBb.a is the way the panels are laid out. The twelve corners of an icosahedron are the middles of the five-sided panels.
            + "float g1=0.0,g2=0.0;void co(vec3 c,vec3 d){float a=abs(dot(c,d));if(a>g1){g2=g1;g1=a;}else if(a>g2)g2=a;}"
            + "void main(){vec3 d=normalize(vO),n=normalize(vN);float k=uBb.a,q=0.8506508,w=0.5257311;co(vec3(0.0,w,q),d);co(vec3(0.0,-w,q),d);co(vec3(w,q,0.0),d);co(vec3(-w,q,0.0),d);co(vec3(q,0.0,w),d);co(vec3(-q,0.0,w),d);"
            + "float on,seam;if(k<0.5){on=smoothstep(0.925,0.935,g1);seam=smoothstep(0.020,0.006,abs(g1-g2))*step(g1,0.93);}"
            + "else if(k<1.5){on=smoothstep(0.30,0.28,abs(d.y));seam=smoothstep(0.03,0.015,abs(abs(d.y)-0.29))+smoothstep(0.035,0.02,abs(d.x))*step(0.3,abs(d.y));}"
            + "else if(k<2.5){float a=atan(d.z,d.x)*0.95493,f=fract(a);on=step(0.5,fract(a*0.5));seam=smoothstep(0.035,0.015,min(f,1.0-f)*length(d.xz));}"
            + "else if(k<3.5){on=smoothstep(0.885,0.875,g1);seam=smoothstep(0.02,0.008,abs(g1-0.88));}"
            + "else if(k<4.5){float a=min(abs(d.x),min(abs(d.y),abs(d.z)));on=smoothstep(0.165,0.15,a);seam=smoothstep(0.03,0.015,abs(a-0.16));}"
            + "else{on=smoothstep(0.03,0.05,d.y+0.10*sin(atan(d.z,d.x)*3.0));seam=smoothstep(0.04,0.02,abs(d.y+0.10*sin(atan(d.z,d.x)*3.0)-0.04));}"
            + "vec3 c=mix(uA.rgb,uBb.rgb,on);c*=1.0-0.55*clamp(seam,0.0,1.0);vec3 b=c;float l=dot(n,uSun.xyz),s=sun(vP,n,0.10);vec3 v=normalize(uEye.xyz-vP);"
            + "vec3 o=c*(uLit.rgb*max(0.0,l*0.9+0.1)*mix(s,1.0,step(0.4,l))+sky(n)*(0.55+0.45*smoothstep(-1.0,0.3,n.y)));o+=uLit.rgb*pow(max(0.0,dot(n,normalize(uSun.xyz+v))),40.0)*0.35;"
            + "gl_FragColor=vec4(grave(film(haze(o,vP)),film(haze(b*uLit.rgb,vP)),vec2(atan(n.z,n.x)*0.3,n.y*0.3),0.62),1.0);}", "aP", "aN", "aC");
        line = new Prog(gl,
            "uniform mat4 uVp;uniform float uW;attribute vec3 aP;attribute vec3 aN;attribute vec4 aB;" + BONES
            + "void main(){vec4 a=uVp*vec4(sk(aP,aB),1.0);vec3 n=rt(aN,aB);gl_Position=uVp*vec4(sk(aP,aB)+n*uW*a.w,1.0);}",
            "precision mediump float;uniform vec4 uCol;void main(){gl_FragColor=uCol;}", "aP", "aN", "aB");
        // Depth as seen from the sun, for shadows.
        cast = new Prog(gl, "uniform mat4 uVp;attribute vec3 aP;" + "varying float vD;void main(){vec4 p=uVp*vec4(aP,1.0);vD=p.z*0.5+0.5;gl_Position=p;}", HP + PACK + "void main(){gl_FragColor=pk(vD);}", "aP");
        castLeaf = new Prog(gl, "uniform mat4 uVp;attribute vec3 aP;attribute vec3 aN;attribute vec4 aC;attribute vec3 aM;varying float vD;varying vec2 vU;void main(){vec4 p=uVp*vec4(aP,1.0);vD=p.z*0.5+0.5;vU=aM.xy;gl_Position=p;}",
            HP + PACK + "varying vec2 vU;uniform sampler2D uD;void main(){if(texture2D(uD,vU).a<0.4)discard;gl_FragColor=pk(vD);}", "aP", "aN", "aC", "aM");
        castMan = new Prog(gl, "uniform mat4 uVp;attribute vec3 aP;attribute vec3 aN;attribute vec4 aB;varying float vD;" + BONES + "void main(){vec4 p=uVp*vec4(sk(aP,aB),1.0);vD=p.z*0.5+0.5;gl_Position=p;}", HP + PACK + "void main(){gl_FragColor=pk(vD);}", "aP", "aN", "aB");
        String far = "uniform vec4 uTop,uLow,uGlow,uDisc,uCl;uniform sampler2D uD;uniform float uTime;"
            // uGlow: where the sun or moon stands, how strong. uDisc: colour and size. uCl: cloud colour and amount.
            + "float cov;vec3 air(vec3 d,float cl){cov=0.0;float y=max(d.y,0.0);vec3 o=mix(uLow.rgb,uTop.rgb,1.0-exp(-y*6.0));float g=max(0.0,dot(d,uGlow.xyz));o+=uDisc.rgb*(pow(g,10.0)*0.10+pow(g,90.0)*0.28)*uGlow.w;"
            + "if(cl>0.0&&d.y>0.004){vec2 p=d.xz/(d.y+0.10);vec4 a=texture2D(uD,p*0.045+vec2(uTime*0.0011,0.0)),b=texture2D(uD,p*0.13+vec2(uTime*0.0017,0.3));float m=a.r*0.68+b.r*0.32;"
            + "float k=smoothstep(0.50,0.64,m+(uCl.a-0.5)*0.55-0.02)*smoothstep(0.004,0.10,d.y);float li=texture2D(uD,p*0.045+vec2(uTime*0.0011,0.0)+uGlow.xz*0.012).r;"
            + "vec3 c=uCl.rgb*(0.86+0.5*clamp((a.r-li)*3.0+0.25,0.0,1.0));c=mix(c,uLow.rgb,0.25+0.35*exp(-d.y*7.0));cov=k;o=mix(o,c,k*0.92);}return o;}";
        String film = "uniform vec4 uQ;vec3 film(vec3 x){x*=uQ.w;return sqrt(clamp((x*(2.51*x+0.03))/(x*(2.43*x+0.59)+0.14),0.0,1.0));}";
        sky = new Prog(gl, "attribute vec2 aP;varying vec2 vP;void main(){vP=aP;gl_Position=vec4(aP,0.9999,1.0);}",
            HP + "varying vec2 vP;uniform vec4 uRay,uAt;" + film + far + GRAVE
            // uRay: half-width and half-height slopes, pitch, yaw. uAt.w: stars.
            + "float h(vec2 p){return fract(sin(dot(p,vec2(12.9898,78.233)))*43758.5453);}"
            + "void main(){vec3 d=vec3(vP.x*uRay.x,vP.y*uRay.y,-1.0);float c=cos(uRay.z),s=sin(uRay.z);d=vec3(d.x,d.y*c-d.z*s,d.y*s+d.z*c);c=cos(uRay.w);s=sin(uRay.w);d=normalize(vec3(d.x*c+d.z*s,d.y,d.z*c-d.x*s));"
            + "vec3 o=air(d,1.0);"
            + "if(uAt.w>0.0&&d.y>0.0){vec2 k=vec2(atan(d.x,-d.z),d.y)*60.0,i=floor(k),f=fract(k)-0.5;float n=h(i);f+=(vec2(h(i+3.0),h(i+7.0))-0.5)*0.6;o+=vec3(1.0,0.93,0.8)*step(0.80,n)*smoothstep(0.10+0.05*fract(n*77.0),0.0,length(f))*uAt.w*(0.5+0.5*sin(uTime*1.5+n*600.0))*smoothstep(0.02,0.25,d.y);}"
            + "float r=acos(clamp(dot(d,uGlow.xyz),-1.0,1.0));o=mix(o,uDisc.rgb*(uAt.w>0.0?1.1*(0.85+0.3*texture2D(uD,d.xy*2.2).r):2.6),smoothstep(uDisc.a+0.003,uDisc.a-0.001,r)*step(0.001,uDisc.a));"
            + "vec3 z=film(o);float n=texture2D(uD,vec2(d.x,d.y)*0.55).r-0.5;gl_FragColor=vec4(mix(press(z),uInk.rgb,0.60*cut(d.y+n*0.045+0.004*sin(d.x*30.0),(0.10+0.42*smoothstep(0.0,0.5,d.y))*(1.0-0.92*cov)*step(uDisc.a,r))),1.0);}", "aP");
        sea = new Prog(gl, "uniform mat4 uVp;attribute vec3 aP;varying vec3 vP;void main(){vP=aP;gl_Position=uVp*vec4(aP,1.0);}",
            HP + "varying vec3 vP;uniform vec4 uA,uBb,uC2,uFog,uEye;" + film + far + GRAVE
            + "void main(){vec3 e=vP-uEye.xyz;float d=length(e);vec3 v=e/d;vec2 q=vP.xz;"
            + "vec4 a=texture2D(uD,q*0.040+vec2(uTime*0.010,uTime*0.004)),b=texture2D(uD,q*0.097-vec2(uTime*0.012,uTime*0.009)),c=texture2D(uD,vec2(q.y,q.x)*0.011+vec2(uTime*0.002));"
            + "float k=1.0/(1.0+d*0.010);vec3 n=normalize(vec3((a.r+b.r-1.0)*0.55*k,1.0,(a.a+b.r-1.15)*0.55*k));"
            + "vec3 r=reflect(v,n);r.y=abs(r.y);float f=0.03+0.97*pow(1.0-max(0.0,dot(-v,n)),5.0);vec3 deep=mix(uA.rgb,uBb.rgb,smoothstep(0.3,0.7,c.r));"
            + "vec3 o=mix(deep*(0.75+0.5*a.r),air(r,0.0),clamp(f,0.0,0.50));o+=uDisc.rgb*pow(max(0.0,dot(r,uGlow.xyz)),220.0)*3.0*uGlow.w;"
            + "o=mix(o,uC2.rgb,smoothstep(0.74,0.84,a.r*0.55+b.r*0.45+0.10*c.r)*0.55*k);"
            + "vec3 z=film(mix(o,uFog.rgb,1.0-exp(-pow(d*uFog.a*0.6,1.7))));gl_FragColor=vec4(grave(z,z,vec2(q.x,q.y+(a.r+b.r-1.0)*5.0),0.85),1.0);}", "aP");
        ui = new Prog(gl,
            "uniform vec4 uScr;attribute vec2 aP;attribute vec2 aL;attribute vec4 aC;attribute vec4 aS;varying vec2 vL;varying vec4 vC;varying vec4 vS;"
            + "void main(){vL=aL;vC=aC;vS=aS;gl_Position=vec4(aP.x*uScr.x-1.0,1.0-aP.y*uScr.y,0.0,1.0);}",
            HP + "varying vec2 vL;varying vec4 vC;varying vec4 vS;uniform sampler2D uT;"
            // vS: half width, half height, corner radius, edge softness (negative = text); a negative half width marks a ring.
            // Below zero vS.w names a printed thing: -1 letters, -2 lines, -3 rosette, -4 toothed paper, -5 seal; 9 is a picture.
            + "float ln(float d,float w,float f){return clamp((w-abs(d))/f+0.5,0.0,1.0);}"
            + "void main(){vec3 c=vC.rgb;float a;"
            + "if(vS.w>8.0){vec4 t=texture2D(uT,vL);gl_FragColor=vec4(t.rgb,t.a*vC.a);return;}"
            + "if(vS.w<-4.5){float r=length(vL),t=atan(vL.y,vL.x);a=clamp(vS.x-0.9*(0.5+0.5*cos(t*vS.y))-r+0.5,0.0,1.0);}"
            + "else if(vS.w<-3.5){float p=abs(vS.z);vec2 h=vS.xy,q=abs(vL);vec2 n=floor(h*2.0/p+0.5),s=h*2.0/n;vec2 m=abs(fract(vL/s+n*0.5)-0.5)*s;float r=p*0.31;"
            + "float d=min(min(h.x-q.x,h.y-q.y),min(length(vec2(m.x,q.y-h.y)),length(vec2(q.x-h.x,m.y)))-r);if(vS.z<0.0)d=-d;"
            + "a=clamp(d/fwidth(vL.x)+0.5,0.0,1.0);}"
            + "else if(vS.w<-2.5){float r=length(vL),t=atan(vL.y,vL.x),f=fwidth(r)+1e-4,n=floor(vS.y),w=f*fract(vS.y)*10.0*0.55,mid=(1.0+vS.x)*0.5,am=(1.0-vS.x)*0.5-f*2.0;a=0.0;"
            + "for(int i=0;i<6;i++){float k=float(i)*1.0471976;float u=mid+am*sin(n*t+k+vS.z)*(0.72+0.28*cos(n*0.5*t+k*2.0));float sl=1.0+abs(am*n*cos(n*t+k+vS.z))*0.45/max(r,0.2);a=max(a,ln((r-u)/sl,w,f));}"
            + "a=max(a,ln(r-0.995+f*2.0,w*1.4,f));a=max(a,ln(r-vS.x,w*1.4,f));if(r>1.0)a=0.0;}"
            + "else if(vS.w<-1.5){float d=abs(fract(vL.y)-0.5),t=mix(vS.x,vS.y,clamp(vL.y/vS.z,0.0,1.0))*0.5,f=fwidth(vL.y);a=clamp((t-d)/f+0.5,0.0,1.0)*step(0.001,t);}"
            + "else if(vS.w<0.0){float d=texture2D(uT,vL).a+vS.y;a=smoothstep(0.5-vS.x,0.5+vS.x,d);"
            // Engraved letters: a firm edge, with lines inside.
            + "if(vS.z>0.0){float g=abs(fract(gl_FragCoord.y/vS.z)-0.5);a*=max(1.0-smoothstep(0.56,0.56+vS.x*2.0,d),clamp((0.30-g)*vS.z+0.5,0.0,1.0));}}"
            + "else{vec2 h=vS.xy;float st=0.0;if(h.x<0.0){st=h.y;h=vec2(-h.x);}"
            + "vec2 q=abs(vL)-h+vS.z;float d=length(max(q,0.0))+min(max(q.x,q.y),0.0)-vS.z;if(st>0.0)d=abs(d+st*0.5)-st*0.5;"
            + "a=1.0-smoothstep(-vS.w,vS.w,d);}"
            // Everything is on the same stock: a trace of fibre in the paper.
            + "float n=fract(sin(dot(floor(gl_FragCoord.xy*0.5),vec2(12.9898,78.233)))*43758.5453);c*=0.975+0.03*n;gl_FragColor=vec4(c,vC.a*a);}", "aP", "aL", "aC", "aS");
        soft = new Prog(gl,
            "uniform mat4 uVp;uniform vec4 uR,uU;attribute vec3 aP;attribute vec3 aL;attribute vec4 aC;varying vec2 vL;varying vec4 vC;"
            + "void main(){vL=aL.xy;vC=aC;gl_Position=uVp*vec4(aP+(uR.xyz*aL.x+uU.xyz*aL.y)*aL.z,1.0);}",
            HP + "varying vec2 vL;varying vec4 vC;void main(){float d=length(vL);gl_FragColor=vec4(vC.rgb,vC.a*smoothstep(1.0,0.8,d));}", "aP", "aL", "aC");
        // Ribbons and ground marks: aL is metres along, -1..1 across, and the kind of mark.
        ribbon = new Prog(gl,
            "uniform mat4 uVp;attribute vec3 aP;attribute vec3 aL;attribute vec4 aC;varying vec3 vL;varying vec4 vC;void main(){vL=aL;vC=aC;gl_Position=uVp*vec4(aP,1.0);}",
            HP + "varying vec3 vL;varying vec4 vC;uniform vec4 uA,uBb,uT;"
            // uT: time, ribbon style.
            + "void main(){float k=vL.z,a=vC.a;vec3 c=vC.rgb;if(k<0.5){float v=vL.y,s=fract((vL.x-uT.x*2.2)*0.55+v*0.22),t=uT.y;"
            + "if(t<0.5){if(s<0.25)c=uA.rgb;else if(s>0.5&&s<0.75)c=uBb.rgb;}else if(t<1.5){if(abs(v)>0.55)c=uA.rgb;}"
            + "else if(t<2.5){if(s<0.5)c=uA.rgb;}else if(t<3.5){vec2 g=vec2(fract(vL.x*1.1-uT.x*2.0)-0.5,v*0.55);if(length(g)<0.27)c=uA.rgb;}"
            + "else if(t<4.5){c=mix(uA.rgb,uBb.rgb,0.5+0.5*sin(vL.x*0.9-uT.x*3.0));}else{float w=sin(vL.x*2.6-uT.x*5.0)*0.45;if(abs(v-w)<0.3)c=uA.rgb;}"
            + "if(abs(v)>0.86)c*=0.62;}"
            // Dashes for runs, thin rings for the space a defender guards.
            + "else if(k<1.5){if(fract(vL.x*0.9-uT.x*0.8)>0.55)discard;}"
            + "else if(k<2.5){float r=length(vL.xy);a*=smoothstep(1.0,0.97,r)*(0.28+0.72*smoothstep(0.86,0.90,r));}"
            // Ground a rival covers: engraved hatching, closing up towards the middle.
            + "else if(k>4.5){float r=length(vL.xy),h=abs(fract((vL.x+vL.y)*5.0)-0.5)*2.0;a*=smoothstep(1.0,0.96,r)*(0.10+0.90*max(smoothstep(0.90,0.94,r),smoothstep(0.62-0.30*(1.0-r),0.42-0.30*(1.0-r),h)));}"
            + "else if(k>3.5){a*=smoothstep(1.0,0.8,length(vL.xy));}"
            + "gl_FragColor=vec4(c,a);}", "aP", "aL", "aC");
    }
}
