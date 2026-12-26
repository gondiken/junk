package qc.gfx;

/** All shader programs and their uniform locations. */
public final class Shaders {
    /** Light is added up in linear values and then brought to the screen with a film-like curve. */
    private static final String LIGHT =
        "uniform vec4 uSun;uniform vec4 uSunCol;uniform vec4 uSkyCol;uniform vec4 uGndCol;uniform vec4 uFog;uniform vec4 uEye;"
        + "vec3 lin(vec3 c){return c*c*(0.25*c+0.75);}"
        + "vec3 amb(vec3 n){return mix(uGndCol.rgb,uSkyCol.rgb,n.y*0.5+0.5);}"
        + "vec3 lit(vec3 c,vec3 n,float s){return c*(amb(n)+uSunCol.rgb*max(dot(n,uSun.xyz),0.0)*s);}"
        + "vec3 film(vec3 x){x=(x*(2.2*x+0.16))/(x*(2.0*x+0.72)+0.17);return sqrt(clamp(x,0.0,1.0));}";
    private static final String FOG =
        "vec3 fog(vec3 c,vec3 p){float d=distance(p,uEye.xyz);float f=1.0-exp(-pow(d*uFog.a,1.6));return mix(film(c),uFog.rgb,f);}";
    /** The cast shadow at a point of the ground: scenery from one wide map, each player from a finer one. */
    private static final String SHADE =
        "uniform sampler2D uS0;uniform sampler2D uS1;uniform sampler2D uS2;uniform vec4 uM0;uniform vec4 uM1;uniform vec4 uM2;"
        + "float sm(sampler2D t,vec4 m,vec2 p){vec2 q=(p-m.xy)*m.z;vec2 e=abs(q);if(max(e.x,e.y)>0.98)return 0.0;return texture2D(t,q*0.5+0.5).r*m.w;}"
        + "float shade(vec2 p){float a=sm(uS0,uM0,p),b=max(sm(uS1,uM1,p),sm(uS2,uM2,p));return 1.0-max(a,b);}";

    public final int scene, sceneVp, sceneTime, sceneMap, sceneTex, skin, skinVp, skinBones, skinCol, skinSet, skinNoise, skinSun, skinFade, cast, castMap, castSun, castBones, castScene, castSceneMap, castSceneSun, castSceneTex, castSceneTime, blur, blurTex, blurSet, 
            skyP, skyTop, skyHor, skySun, skyRay, skyMisc, water, waterVp, waterCol, waterDeep, waterTime,
            court, courtVp, courtTex, courtGrain, courtA, courtB, courtC, courtD, courtE, decal, decalVp, decalCol, decalTex,
            waterTex, ui, uiScreen, uiTex, uiTime, uiNoise, uiFaces, flat, flatVp, flatBones, flatDrop, flatCol, soft, softVp, softRight, softUp;
    public final int[] courtMap = new int[3], courtShade = new int[3], courtLeaf = new int[1];
    private final int[][] env = new int[4][7];

    public Shaders(Gl gl) {
        String head = "precision mediump float;";
        // Scenery. uv.x < -5 means a plain painted surface; otherwise the picture atlas is used.
        String sway = "vec3 sw(vec3 p,float s){float k=max(s,0.0);p.x+=k*(sin(uTime*1.1+p.x*0.35+p.z*0.5)*0.10+sin(uTime*2.7+p.x*2.1+p.y*1.7)*0.022);p.z+=k*sin(uTime*0.8+p.z*0.4)*0.05;return p;}";
        scene = gl.program(
            "uniform mat4 uVp;uniform float uTime;attribute vec3 aP;attribute vec3 aN;attribute vec4 aC;attribute vec2 aU;varying vec3 vC;varying vec3 vN;varying vec3 vP;varying vec3 vU;" + sway
            + "void main(){vec3 p=sw(aP,aC.a);vC=aC.rgb;vN=aN;vP=p;vU=vec3(aU,aC.a);gl_Position=uVp*vec4(p,1.0);}",
            "precision highp float;varying vec3 vC;varying vec3 vN;varying vec3 vP;varying vec3 vU;uniform sampler2D uT;uniform sampler2D uN;" + LIGHT + FOG
            + "void main(){vec3 c=lin(vC);vec3 n=normalize(vN);vec3 e=normalize(uEye.xyz-vP);"
            + "if(vU.z<-0.5){gl_FragColor=vec4(fog(vC*vC*2.4,vP),1.0);return;}"
            + "if(vU.x>-5.0){vec4 t=texture2D(uT,vU.xy);if(t.a<0.36)discard;c*=t.rgb*t.rgb*4.2;"
            // Leaves let some of the sun through
            + "float d=dot(n,uSun.xyz);vec3 r=c*(amb(n)*(0.6+0.9*t.g)+uSunCol.rgb*(clamp(d*0.75+0.25,0.0,1.0)*0.85+vec3(0.30,0.34,0.05)*pow(max(dot(-e,uSun.xyz),0.0),3.0)));gl_FragColor=vec4(fog(r,vP),1.0);return;}"
            + "float k=floor(-vU.x-8.5);vec2 hd=normalize(n.xz+vec2(1e-4,0.0));vec2 q=abs(n.y)>0.75?vP.xz:vec2(dot(vP.xz,vec2(-hd.y,hd.x)),vP.y/max(length(n.xz),0.3));"
            + "float a=texture2D(uN,q*0.17).a,b=texture2D(uN,q*0.9).a;float gl=0.05,pw=24.0,ds=length(uEye.xyz-vP);float det=clamp(1.6-ds*0.022,0.0,1.0);"
            + "if(k<0.5)c*=0.80+0.26*a+0.18*b;"
            + "else if(k<1.5){float r=q.y/0.35;float f=fract(r);c*=(0.72+0.25*texture2D(uN,vec2(q.x*0.10,q.y*2.3+floor(r)*0.37)).a+0.30*b)*(1.0-0.45*(1.0-smoothstep(0.0,0.07,min(f,1.0-f))));}"
            + "else if(k<2.5){float r=q.y/0.30;float i=floor(r),f=fract(r);float w=q.x/0.26+mod(i,2.0)*0.5;float g=fract(w);float h=fract(sin(floor(w)*12.9+i*78.2)*4375.5);"
            + "c*=mix(1.0,(0.78+0.40*h)*(0.62+0.42*smoothstep(0.0,0.35,f))*(1.0-0.30*(1.0-smoothstep(0.0,0.10,min(g,1.0-g)))),det);n=normalize(n+vec3(0.0,0.0,0.0));gl=0.08;}"
            + "else if(k<3.5){float r=q.y/0.42;float i=floor(r),f=fract(r);float w=q.x/0.80+mod(i,2.0)*0.5;float g=fract(w);float h=fract(sin(floor(w)*12.9+i*78.2)*4375.5);"
            + "float j=max(1.0-smoothstep(0.0,0.09,min(f,1.0-f)),1.0-smoothstep(0.0,0.05,min(g,1.0-g)));c*=(0.84+0.20*b)*mix(1.0,(0.86+0.24*h)*(1.0-0.30*j),det);}"
            + "else if(k<5.5){float r=texture2D(uN,vec2(q.x*2.6,q.y*0.35)).a;c*=0.55+0.75*r;}"
            + "else if(k<6.5){float g=texture2D(uN,vP.xz*0.035).a,h=texture2D(uN,vP.xz*0.16+vP.y*0.05).a;c*=0.62+0.42*g+0.36*h;}"
            + "else if(k<7.5){float w=sin(vP.x*3.1+vP.z*5.3+8.0*texture2D(uN,vP.xz*0.03).a);c*=0.86+0.05*w*det+0.20*a+0.06*b;}"
            + "else if(k<8.5){c*=0.90+0.12*a+0.05*b;gl=0.25*step(0.86,texture2D(uN,q*2.3).a);pw=6.0;}"
            + "else if(k<9.5){float r=abs(fract(atan(n.z,n.x)*3.82)-0.5);c*=(0.86+0.18*a)*(1.0-0.30*(1.0-smoothstep(0.0,0.05,r)));gl=0.7;pw=18.0;}"
            + "else c*=0.68+0.40*texture2D(uN,vP.xz*0.6+vP.y*0.7).a+0.25*texture2D(uN,vP.xy*2.1+vP.z).a;"
            + "vec3 h2=normalize(e+uSun.xyz);"
            + "gl_FragColor=vec4(fog(lit(c,n,1.0)+uSunCol.rgb*pow(max(dot(n,h2),0.0),pw)*gl,vP),1.0);}", new String[]{"aP", "aN", "aC", "aU"});
        sceneVp = gl.uniform(scene, "uVp");
        sceneTime = gl.uniform(scene, "uTime");
        sceneTex = gl.uniform(scene, "uT");
        sceneMap = gl.uniform(scene, "uN");
        env(gl, 0, scene);
        String bones = "uniform vec4 uB[69];attribute vec4 aB;vec3 sk(vec4 p,vec3 v,out vec3 n){vec4 i=floor(aB);vec4 w=(aB-i)/0.95;w/=dot(w,vec4(1.0));ivec4 k=ivec4(i+0.5)*3;"
            + "vec4 a=uB[k.x]*w.x+uB[k.y]*w.y+uB[k.z]*w.z+uB[k.w]*w.w;vec4 b=uB[k.x+1]*w.x+uB[k.y+1]*w.y+uB[k.z+1]*w.z+uB[k.w+1]*w.w;vec4 c=uB[k.x+2]*w.x+uB[k.y+2]*w.y+uB[k.z+2]*w.z+uB[k.w+2]*w.w;"
            + "n=vec3(dot(a.xyz,v),dot(b.xyz,v),dot(c.xyz,v));return vec3(dot(a,p),dot(b,p),dot(c,p));}";
        // People and their gear. uK: a colour for every material. aM: material, light that reaches the spot, an extra value.
        skin = gl.program(
            "uniform mat4 uVp;uniform vec4 uK[19];attribute vec3 aP;attribute vec3 aN;attribute vec4 aM;attribute vec2 aU;varying vec3 vC;varying vec3 vN;varying vec3 vP;varying vec3 vR;varying vec4 vM;varying vec2 vU;"
            + bones + "void main(){vec3 n;vec3 p=sk(vec4(aP,1.0),aN,n);vN=n;vP=p;vR=aP;vM=aM;vU=aU;int m=int(aM.x+0.5);vC=uK[m].rgb;gl_Position=uVp*vec4(p,1.0);"
            // A shirt hangs over the shorts, whatever the hips do below it
            + "if(m==1)gl_Position.z-=0.09/gl_Position.w*step(aP.y,1.12);}",
            "precision highp float;varying vec3 vC;varying vec3 vN;varying vec3 vP;varying vec3 vR;varying vec4 vM;varying vec2 vU;"
            + "uniform sampler2D uN;uniform vec4 uA[5];uniform float uSh;uniform float uFd;uniform vec4 uLy;" + LIGHT + FOG
            // uA: 0 second colour and pattern, 1 trim, 2 racket tip, 3 hair, 4 eye colour and portrait
            + "float T(vec2 p){return texture2D(uN,p).a;}"
            + "float bl(float a,float b,float x){return smoothstep(a,b,x);}"
            + "vec3 cloth(vec3 c){float k=uA[0].a;vec3 s=uA[0].rgb;float y=vR.y,x=vR.x,ax=abs(x);float f=vR.z<0.0?1.0:0.0;float e=0.0015;"
            + "float t=clamp((ax-0.20)/0.14,0.0,1.0);float along=ax>0.21?1.40-(ax-0.21)*1.1:y;"
            + "if(k<0.5)return c;"
            + "if(k<1.5){float q=abs(fract((y+ax*0.28)/0.124)-0.5)*0.124;return mix(c,s,bl(0.031-e,0.031+e,q));}"
            + "if(k<2.5){float q=abs(fract(x/0.034+0.5)-0.5)*0.034;return mix(s,c,bl(0.0020,0.0020+2.0*e,q));}"
            + "if(k<3.5)return mix(s,c,bl(-e,e,x));"
            + "if(k<4.5){float q=abs((y-1.22)+x*0.85*(f*2.0-1.0));return ax>0.24?c:mix(s,c,bl(0.055-e,0.055+e,q));}"
            + "if(k<5.5){float q=y+0.05*cos(x*9.0)-1.345;return mix(c,s,bl(-e,e,q));}"
            + "if(k<6.5){return mix(s,c,bl(0.98,1.36,y+(T(vR.xy*1.3)-0.5)*0.10));}"
            + "if(k<7.5){vec2 q=vR.xy*34.0+vec2(floor(vR.y*34.0)*0.5,0.0);vec2 i=floor(q);float h=fract(sin(dot(i,vec2(12.99,78.23)))*4375.5);vec2 g=fract(q)-0.5-(vec2(h,fract(h*7.7))-0.5)*0.5;return mix(s,c,bl(0.10,0.15,length(g*vec2(0.7,1.0))+step(h,0.55)));}"
            + "if(k<8.5){vec2 q=abs(fract(vec2(x,y)/0.105)-0.5)*0.105;float a=1.0-bl(0.0085,0.0100,q.x),b=1.0-bl(0.0085,0.0100,q.y);return mix(c,s,(a+b)*0.5);}"
            + "return mix(s,c,bl(0.062-e,0.062+e,abs(y-1.235)));}"
            + "void main(){float m=floor(vM.x+0.5);vec3 n=normalize(vN);vec3 e=normalize(uEye.xyz-vP);if(dot(n,e)<0.0&&(m<2.5||m>8.5))n=-n;"
            + "vec3 c=lin(vC);float ao=vM.y,gl=0.0,pw=20.0,sheen=0.0,sun=uSh;vec3 wrap=vec3(0.0);"
            + "if(m<0.5){float g=T(vR.xy*9.0+vR.z*5.0);c*=0.93+0.14*g;c=mix(c,c*vec3(0.78,0.36,0.34)+vec3(0.035,0.004,0.004),vU.x*0.75);c=mix(c,c*vec3(1.12,0.62,0.55),vU.y*0.34);"
            + "c=mix(c,lin(uA[3].rgb)*0.8,vM.z*0.85);gl=0.05+0.05*g;pw=14.0;wrap=vec3(0.36,0.14,0.08);sheen=0.02;}"
            + "else if(m<2.5){vec2 q=vR.xy*vec2(5.0,2.2)+vR.z*2.0;float w0=T(q*0.35),w1=T(q*0.35+vec2(0.012,0.0)),w2=T(q*0.35+vec2(0.0,0.012));vec3 d=vec3(w0-w1,(w0-w2)*0.6,0.0);n=normalize(n+d*(m<1.5?1.5:1.1)*ao);"
            + "if(m<1.5){c=lin(cloth(vC));vec3 t=lin(uA[1].rgb);c=mix(t,c,bl(0.034,0.038,vU.x));c=mix(t,c,bl(0.030,0.034,vU.y));"
            + "c*=1.0-0.35*(1.0-bl(0.0,0.004,abs(vU.x-0.040)))-0.22*(1.0-bl(0.0,0.004,abs(vM.z-0.045)))-0.22*(1.0-bl(0.0,0.004,abs(vU.y-0.048)));}"
            + "else{float h=vM.z*0.25;c=mix(lin(uA[1].rgb),c,bl(0.017,0.019,abs(h-(vU.x>0.5?0.018:0.0))+(vU.x>0.5?0.010:0.0)));if(vU.x<0.5)c=mix(lin(uA[1].rgb),c,bl(0.012,0.014,abs(vR.z)+step(abs(vR.x),0.10)));}"
            + "c*=0.92+0.16*T(vR.xy*31.0+vR.z*17.0);sheen=0.10;wrap=vec3(0.10);}"
            + "else if(m<3.5){c*=0.86+0.14*sin(vU.x*175.9);if(vU.y>0.62&&vU.y<0.90)c=mix(c,lin(uA[1].rgb),step(0.5,fract((vU.y-0.62)/0.14)));sheen=0.10;wrap=vec3(0.10);}"
            + "else if(m<4.5){float k=T(vR.zy*vec2(26.0,30.0)+vR.x*20.0);c*=0.84+0.24*k;c*=vU.x>0.62?0.90+0.10*sin(vU.x*420.0)*sin(vU.y*150.0):1.0;gl=0.10;pw=16.0;sheen=0.06;}"
            + "else if(m<5.5){c*=0.93+0.07*sin(vU.x*260.0)*step(0.35,vU.y)*step(vU.y,0.65);gl=0.16;pw=30.0;}"
            + "else if(m<8.5){gl=0.14;pw=26.0;}"
            + "else if(m<9.5){float s=T(vec2(vU.x*0.9+vM.z*7.3,vU.y*0.10+vM.z));c*=(0.62+0.40*vM.z+0.55*s);ao*=ao;"
            + "vec3 h=normalize(e+uSun.xyz+vec3(0.0,0.35*(s-0.5),0.0));gl_FragColor=vec4(0.0);gl=0.55*(0.5+s);pw=16.0;sheen=0.06;wrap=vec3(0.15);}"
            + "else if(m<10.5){float r=length(vU);vec3 w=vec3(0.80,0.78,0.76);vec3 i=lin(uA[4].rgb)*(1.1+1.2*bl(0.22,0.50,r))*(0.75+0.5*T(vec2(atan(vU.y,vU.x)*0.9,r*0.3)));"
            + "c=mix(i,w,bl(0.50,0.56,r));c*=1.0-0.75*(bl(0.40,0.52,r)-bl(0.52,0.62,r));c=mix(vec3(0.004),c,bl(0.20,0.25,r));c*=1.0-0.55*bl(0.05,0.60,vU.y);"
            + "gl=1.6;pw=160.0;wrap=vec3(0.4);vec2 g=vU-vec2(-0.17,0.20);if(r<1.5)c+=0.85*(1.0-bl(0.07,0.11,length(g)));}"
            + "else if(m<11.5){c=lin(uA[3].rgb)*0.55*(0.7+0.6*T(vU*vec2(1.3,0.2)));c=mix(c,lin(vC),0.12);}"
            + "else if(m<12.5){c*=0.90+0.2*T(vR.xz*23.0+vR.y*19.0);sheen=0.12;wrap=vec3(0.1);}"
            + "else if(m<13.5){}"
            + "else if(m<14.5){vec3 a=lin(vC),b=lin(uA[2].rgb);float y=vR.y,x=abs(vR.x);float q=y-0.50+(vR.x)*0.55;c=mix(a,b,bl(-0.004,0.004,q));"
            + "vec3 l=lin(uA[1].rgb);c=mix(c,l,(bl(-0.030,-0.026,q)-bl(-0.018,-0.014,q))+(bl(-0.012,-0.009,q)-bl(-0.006,-0.004,q)));"
            + "c=mix(c,l,(bl(0.205,0.208,y)-bl(0.262,0.265,y))*step(0.004,abs(vR.z)));c=mix(c,vec3(0.02),(bl(0.590,0.594,y+x*0.30))*step(abs(vR.z),0.0062));"
            + "gl=1.3;pw=90.0;float fr=pow(1.0-max(dot(n,e),0.0),4.0);vec3 rf=reflect(-e,n);c=c*0.9;gl_FragColor=vec4(0.0);sheen=0.0;"
            + "vec3 r=lit(c,n,sun)*ao+mix(uGndCol.rgb,uSkyCol.rgb*1.5,bl(-0.15,0.25,rf.y))*(0.05+0.55*fr)+uSunCol.rgb*sun*pow(max(dot(rf,uSun.xyz),0.0),pw)*gl;gl_FragColor=vec4(fog(r,vP),uFd);return;}"
            + "else if(m<15.5){float w=fract(vU.x/0.024+vU.y);c*=0.70+0.38*bl(0.0,0.18,w)*(0.92+0.16*T(vR.yx*25.0));c*=1.0-0.35*(1.0-bl(0.0,0.05,abs(w-0.5)))*0.4;gl=0.08;pw=12.0;}"
            + "else if(m<16.5){gl=0.3;pw=30.0;}"
            + "else if(m<17.5){vec2 q=vR.xy-vec2(0.0,0.468);float px=length(uEye.xyz-vP)*uA[4].a;float g=0.0132;vec2 d=abs(fract(q/g)-0.5)*g;float w=0.0011;"
            + "float hw=max(w,px*0.6);vec2 l=clamp((hw-d)/px+0.5,0.0,1.0)*(w/hw);float a=max(l.x,l.y);a=mix(a,0.30,clamp((px-0.004)/0.006,0.0,1.0));gl_FragColor=vec4(fog(c*(amb(n)+uSunCol.rgb*0.6*sun),vP),a*uFd);return;}"
            // Felt: a seam curve on a unit ball, soft fuzz at the edge
            + "else{vec3 q=normalize(vR);float w=q.z-1.75*q.x*q.y;float sm=1.0-bl(0.075,0.115,abs(w));vec3 f=lin(w>0.0?vC:uA[0].rgb);float z=T(q.xy*3.1+q.z*2.0),z2=T(q.yz*7.0+q.x);c=mix(f*(0.72+0.36*z+0.24*z2),lin(uA[1].rgb)*0.95,sm);"
            + "n=normalize(n+(vec3(z,z2,z)-0.45)*0.25*(1.0-sm));sheen=0.55;wrap=vec3(0.25);ao=1.0-0.18*bl(0.06,0.13,abs(w))*(1.0-bl(0.13,0.20,abs(w)));}"
            + "float d=dot(n,uSun.xyz);vec3 ld=clamp((d+wrap)/(1.0+wrap),0.0,1.0);vec3 a=amb(n)*ao;float fr=1.0-max(dot(n,e),0.0);"
            + "vec3 h=normalize(e+uSun.xyz);float sp=pow(max(dot(n,h),0.0),pw)*gl;vec3 r=c*(a+uSunCol.rgb*ld*sun*mix(ao,1.0,0.45));"
            + "r+=uSunCol.rgb*sp*sun*ao*max(d+0.2,0.0)*(m>8.5&&m<9.5?c*3.0+0.03:vec3(1.0));r+=(c*1.5+0.02)*uSkyCol.rgb*pow(fr,3.0)*(sheen*4.0+0.35)*ao;"
            + "r+=c*uLy.r*(0.35+0.65*max(dot(n,e),0.0))+uSkyCol.rgb*pow(fr,2.5)*uLy.g;gl_FragColor=vec4(fog(r,vP),uFd);}",
            new String[]{"aP", "aN", "aM", "aU", "aB"});
        skinVp = gl.uniform(skin, "uVp");
        skinBones = gl.uniform(skin, "uB");
        skinCol = gl.uniform(skin, "uK");
        skinSet = gl.uniform(skin, "uA");
        skinNoise = gl.uniform(skin, "uN");
        skinSun = gl.uniform(skin, "uSh");
        skinFade = gl.uniform(skin, "uFd");
        gl.use(skin);
        gl.set1(skinFade, 1);
        env(gl, 1, skin);
        // Shadows are drawn from the sun's side into pictures of the ground, then softened.
        String drop = "uniform vec4 uMap;uniform vec4 uS;varying float vH;vec4 dr(vec3 p){float t=p.y/uS.y;vH=p.y;return vec4((p.xz-uS.xz*t-uMap.xy)*uMap.z,0.0,1.0);}";
        cast = gl.program(drop + "attribute vec3 aP;attribute vec3 aN;attribute vec4 aM;attribute vec2 aU;" + bones + "void main(){vec3 n;gl_Position=dr(sk(vec4(aP,1.0),aN,n));}",
            head + "varying float vH;void main(){gl_FragColor=vec4(1.0,clamp(vH*0.33,0.0,1.0),0.0,1.0);}", new String[]{"aP", "aN", "aM", "aU", "aB"});
        castMap = gl.uniform(cast, "uMap");
        castSun = gl.uniform(cast, "uS");
        castBones = gl.uniform(cast, "uB");
        castScene = gl.program(drop + "uniform float uTime;attribute vec3 aP;attribute vec3 aN;attribute vec4 aC;attribute vec2 aU;varying vec3 vU;" + sway + "void main(){vU=vec3(aU,aC.a);gl_Position=dr(sw(aP,aC.a));}",
            "precision highp float;varying float vH;varying vec3 vU;uniform sampler2D uT;void main(){if(vH<0.12)discard;if(vU.x>-5.0&&texture2D(uT,vU.xy).a<0.36)discard;gl_FragColor=vec4(1.0,clamp(vH*0.2,0.0,1.0),0.0,1.0);}",
            new String[]{"aP", "aN", "aC", "aU"});
        castSceneMap = gl.uniform(castScene, "uMap");
        castSceneSun = gl.uniform(castScene, "uS");
        castSceneTex = gl.uniform(castScene, "uT");
        castSceneTime = gl.uniform(castScene, "uTime");
        // The higher the part that casts the shadow, the softer its edge.
        String taps = "";
        for (int i = 0; i < 20; i++) {
            double r = Math.sqrt((i + 0.5) / 20), t = i * 2.39996;
            taps += "s+=texture2D(uT,vL+w*vec2(" + f(r * Math.cos(t)) + "," + f(r * Math.sin(t)) + ")).r;";
        }
        String wide = "";
        for (int i = 0; i < 8; i++) wide += "g=texture2D(uT,vL+uR.y*vec2(" + f(Math.cos(i * 0.785)) + "," + f(Math.sin(i * 0.785)) + ")*" + (i % 2 == 0 ? "1.0" : "0.5") + ").rg;h+=g;";
        blur = gl.program("attribute vec2 aP;varying vec2 vL;void main(){vL=aP*0.5+0.5;gl_Position=vec4(aP,0.0,1.0);}",
            "precision highp float;varying vec2 vL;uniform sampler2D uT;uniform vec4 uR;void main(){if(uR.w>0.5){vec2 o=vec2(uR.x,-uR.x);gl_FragColor=0.25*(texture2D(uT,vL+o.xx)+texture2D(uT,vL+o.xy)+texture2D(uT,vL+o.yx)+texture2D(uT,vL+o.yy));return;}vec2 g=texture2D(uT,vL).rg,h=g;" + wide
            + "float a=h.y/max(h.x,0.001);float w=mix(uR.x,uR.y,clamp(a*uR.z,0.0,1.0));float s=0.0;" + taps + "gl_FragColor=vec4(s/20.0,0.0,0.0,1.0);}", new String[]{"aP"});
        blurTex = gl.uniform(blur, "uT");
        blurSet = gl.uniform(blur, "uR");
        skyP = gl.program("attribute vec2 aP;varying vec2 vP;void main(){vP=aP;gl_Position=vec4(aP,0.999,1.0);}",
            "precision highp float;varying vec2 vP;uniform vec4 uTop;uniform vec4 uHor;uniform vec4 uSunD;uniform vec4 uRay;uniform vec4 uMisc;"
            // uRay: tan half width, tan half height, pitch, yaw; uMisc: time, aurora, stars, clouds
            + "float h(vec2 p){return fract(sin(dot(p,vec2(12.9898,78.233)))*43758.5453);}"
            + "float ns(vec2 p){vec2 i=floor(p),f=fract(p);f=f*f*(3.0-2.0*f);return mix(mix(h(i),h(i+vec2(1,0)),f.x),mix(h(i+vec2(0,1)),h(i+vec2(1,1)),f.x),f.y);}"
            + "void main(){vec3 d=vec3(vP.x*uRay.x,vP.y*uRay.y,-1.0);float c=cos(uRay.z),s=sin(uRay.z);d=vec3(d.x,d.y*c-d.z*s,d.y*s+d.z*c);"
            + "c=cos(uRay.w);s=sin(uRay.w);d=vec3(d.x*c+d.z*s,d.y,d.z*c-d.x*s);d=normalize(d);"
            + "float t=clamp(d.y*2.6+0.03,0.0,1.0);vec3 col=mix(uHor.rgb,uTop.rgb,pow(t,0.62));"
            + "float g=max(dot(d,uSunD.xyz),0.0);col+=uSunD.w*(pow(g,6.0)*0.16+pow(g,60.0)*0.22+smoothstep(0.99935,0.99965,g)*0.6)*vec3(1.0,0.86,0.66);"
            + "if(uMisc.w>0.0&&d.y>0.02){vec2 q=d.xz/(d.y+0.22)*1.3+vec2(uMisc.x*0.006,0.0);float n=ns(q)*0.55+ns(q*2.1+7.0)*0.3+ns(q*4.3)*0.15;"
            + "col=mix(col,mix(uHor.rgb,vec3(1.0),0.65),smoothstep(0.52,0.85,n)*uMisc.w*smoothstep(0.02,0.2,d.y));}"
            + "if(uMisc.z>0.0){vec2 q=vec2(atan(d.x,-d.z)*42.0,d.y*42.0);vec2 i=floor(q);float r=h(i);vec2 f=fract(q)-0.5-0.6*(vec2(h(i+3.1),h(i+7.7))-0.5);"
            + "col+=uMisc.z*step(0.86,r)*smoothstep(0.09,0.0,length(f))*(0.5+0.3*sin(uMisc.x*0.7+r*90.0));}"
            + "if(uMisc.y>0.0){float a=atan(d.x,-d.z);float w=0.13+0.035*sin(a*4.6+uMisc.x*0.10)+0.02*sin(a*11.0-uMisc.x*0.17);"
            + "float b=smoothstep(w-0.015,w+0.05,d.y)*smoothstep(w+0.20,w,d.y);b*=0.65+0.35*ns(vec2(a*16.0,uMisc.x*0.25));"
            + "col+=uMisc.y*b*mix(vec3(0.16,0.62,0.48),vec3(0.34,0.26,0.62),smoothstep(w,w+0.17,d.y));}"
            + "gl_FragColor=vec4(col,1.0);}", new String[]{"aP"});
        skyTop = gl.uniform(skyP, "uTop");
        skyHor = gl.uniform(skyP, "uHor");
        skySun = gl.uniform(skyP, "uSunD");
        skyRay = gl.uniform(skyP, "uRay");
        skyMisc = gl.uniform(skyP, "uMisc");
        water = gl.program(
            "uniform mat4 uVp;attribute vec3 aP;attribute vec3 aN;attribute vec4 aC;varying vec3 vP;void main(){vP=aP;gl_Position=uVp*vec4(aP,1.0);}",
            "precision highp float;varying vec3 vP;uniform float uTime;uniform vec4 uCol;uniform vec4 uDeep;uniform sampler2D uN;" + LIGHT + FOG
            + "float T(vec2 p){return texture2D(uN,p).a;}"
            + "void main(){vec2 q=vP.xz;float t=uTime;float a=T(q*vec2(0.020,0.052)+vec2(t*0.006,t*0.010)),b=T(q*vec2(0.047,0.11)+vec2(-t*0.009,t*0.013)),s=T(q*vec2(0.006,0.013)+t*0.002);"
            + "float w=a*0.6+b*0.4;vec3 n=normalize(vec3((a-b)*0.55,1.0,(w-0.45)*0.75));vec3 e=normalize(uEye.xyz-vP);"
            + "float fr=pow(1.0-max(dot(n,e),0.0),2.4);vec3 c=mix(lin(uDeep.rgb),lin(uCol.rgb),clamp(0.18+0.75*s+0.35*(w-0.45),0.0,1.0));"
            // The lagoon is shallow and pale near the sand, with a slow line of foam.
            + "float an=atan(q.y/1.35,q.x)*7.0028;float ed=1.09*(19.5+1.7*sin(an*1.9)+1.1*sin(an*0.7+1.0));float r=length(vec2(q.x,q.y/1.35))-ed;"
            + "c=mix(c,vec3(0.36,0.78,0.72),0.60*exp(-max(r,0.0)*0.20));c=mix(c,uSkyCol.rgb*1.30,fr*0.50);"
            + "float f=r-0.5-0.55*sin(t*0.55+an*0.8)-1.3*(b-0.45);c=mix(c,vec3(1.0),0.62*smoothstep(0.42,0.0,abs(f))*(0.45+0.8*a));"
            + "vec3 hv=normalize(e+uSun.xyz);c+=uSunCol.rgb*pow(max(dot(n,hv),0.0),110.0)*0.55;"
            + "gl_FragColor=vec4(fog(c,vP),1.0);}", new String[]{"aP", "aN", "aC"});
        waterVp = gl.uniform(water, "uVp");
        waterCol = gl.uniform(water, "uCol");
        waterDeep = gl.uniform(water, "uDeep");
        waterTime = gl.uniform(water, "uTime");
        waterTex = gl.uniform(water, "uN");
        env(gl, 2, water);
        // The ground: every surface is computed per pixel, with lines that stay crisp at any distance.
        court = gl.program(
            "uniform mat4 uVp;attribute vec3 aP;varying vec3 vP;void main(){vP=aP;gl_Position=uVp*vec4(aP,1.0);}",
            "precision highp float;varying vec3 vP;uniform sampler2D uN;uniform sampler2D uG;uniform vec4 uCo;uniform vec4 uAp;uniform vec4 uGr;uniform vec4 uLi;uniform vec4 uEx;"
            // uCo.a surface kind, uAp.a theme, uGr.a metres per pixel at one metre, uLi.a time, uEx: wear colour and cloud shade
            + LIGHT + FOG + SHADE
            + "float T(vec2 p){return texture2D(uN,p).a;}"
            + "float ln(float d,float hw,float a){hw=max(hw,a*0.55);return clamp((hw-abs(d))/a+0.5,0.0,1.0);}"
            + "float bx(float d,float e,float a){return clamp((e-abs(d))/a+0.5,0.0,1.0);}"
            + "void main(){vec2 p=vP.xz;vec2 q0=vec2(p.x*0.80-p.y*0.60,p.x*0.60+p.y*0.80);vec3 ev=uEye.xyz-vP;float d=length(ev);float ax=d*uGr.a,az=ax*d/max(ev.y,0.5);"
            + "float n1=T(p*0.21),n2=T(p*0.037+0.3),n3=T(q0*0.83+0.1),n4=texture2D(uG,q0*0.16).a,n5=texture2D(uG,p*0.37).a;float k=uCo.a,th=uAp.a;"
            + "float inC=bx(p.x,5.485,ax)*bx(p.y,11.885,az),inA=bx(p.x,8.8,ax*2.0)*bx(p.y,18.6,az*2.0);"
            + "vec3 g=uGr.rgb*(0.90+0.14*n1+0.12*(n2-0.3)+0.10*(n3-0.5));"
            + "vec3 c=mix(uAp.rgb,uCo.rgb,inC);"
            // Feet wear the court behind each baseline and around the middle of the service line.
            + "float by=(abs(p.y)-12.1);float w=exp(-by*by*0.9-p.x*p.x*0.11)+0.45*exp(-pow(abs(p.y)-6.6,2.0)*0.5-p.x*p.x*0.35);"
            + "float gl=0.0;"
            + "if(k<0.5){c*=0.955+0.055*n3+0.07*(n2-0.35)+0.16*(n4-0.5)+0.20*(n5-0.5);w*=0.35+0.9*n1;c=mix(c,c*1.09+0.018,clamp(w,0.0,1.0)*0.75);gl=0.10;}"
            + "else if(k<1.5){float s=T(vec2(p.x*0.55,p.y*0.022))*0.6+T(vec2(p.x*1.7+0.4,p.y*0.05))*0.4;"
            + "c*=0.88+0.14*n3+0.10*(n1-0.4)+0.13*(s-0.45)+0.24*(n4-0.5)+0.24*(n5-0.5);"
            + "float sk=smoothstep(0.60,0.74,T(vec2(p.x*0.16+p.y*0.05,p.y*0.95+p.x*0.22)))*clamp(w*1.6,0.0,1.0);c*=1.0-0.13*sk;w*=0.3+1.1*n1;c=mix(c,uEx.rgb,clamp(w,0.0,1.0)*0.42);}"
            + "else if(k<2.5){float b=T(p*vec2(1.7,0.5));float st=sin(p.y*1.5859);st=clamp(st/(az*1.6)+0.0,-1.0,1.0);"
            + "c*=0.90+0.055*st*inA+0.07*(b-0.45)+0.10*(n1-0.45)+0.30*(texture2D(uG,p*vec2(0.27,0.085)).a-0.5)+0.36*(texture2D(uG,p*vec2(0.51,0.17)+0.3).a-0.5);w=clamp(w*1.25*(0.25+1.3*n1)-0.12,0.0,1.0);c=mix(c,uEx.rgb*(0.85+0.3*n3),w*0.62);}"
            + "else if(k<3.5){float q=p.x/0.24;float i=floor(q),f=fract(q);float z=p.y/2.6+fract(i*0.37)*1.0+fract(i*i*0.113);float j=floor(z);"
            + "float h=fract(sin(i*12.99+j*78.2)*43758.5);float gr=T(vec2(p.x*1.9+h*3.0,p.y*0.045+h));c*=0.86+0.13*h+0.20*(gr-0.42);"
            + "float sm=max(ln(min(f,1.0-f)*0.24,0.004,ax),ln(min(fract(z),1.0-fract(z))*2.6,0.004,az));c*=1.0-0.20*sm*clamp(0.02/ax,0.0,1.0);gl=1.0;}"
            + "else{float t=T(p*vec2(2.4,2.4));c*=0.90+0.10*t+0.16*(n5-0.5)+0.05*(n1-0.45)+0.05*(n2-0.4);}"
            // Lines
            + "float ay=abs(p.y),xx=abs(p.x);float L=ln(xx-4.115,0.030,ax)*bx(p.y,11.91,az);L=max(L,ln(xx-5.485,0.030,ax)*bx(p.y,11.91,az));"
            + "L=max(L,ln(ay-11.86,0.050,az)*bx(p.x,5.515,ax));L=max(L,ln(ay-6.4,0.030,az)*bx(p.x,4.115,ax));"
            + "L=max(L,ln(p.x,0.030,ax)*bx(p.y,6.4,az));L=max(L,ln(p.x,0.030,ax)*step(11.7,ay)*bx(ay-11.8,0.1,az));"
            + "float wr=k>0.5&&k<2.5?0.74+0.36*n1-0.22*clamp(w,0.0,1.0):0.93+0.07*n3;c=mix(c,uLi.rgb,L*min(wr,1.0));"
            // A thin trim and a shaded edge finish the painted area.
            + "float ed=max(ln(xx-8.55,0.035,ax)*bx(p.y,18.35,az),ln(ay-18.32,0.05,az)*bx(p.x,8.58,ax));if(k>2.6||k<0.5)c=mix(c,uLi.rgb,ed*0.30);"
            + "float od=max(xx-8.8,ay-18.6);float ragged=k>0.5&&k<2.5?smoothstep(-0.30,0.35,od+0.7*(n1-0.45)):1.0-inA;c=mix(c,g,ragged);"
            + "c*=1.0-0.16*smoothstep(0.55,0.0,abs(od))*step(0.0,od);"
            // Soft contact shade under the net.
            + "c*=1.0-0.26*exp(-p.y*p.y*9.0)*bx(p.x,5.3,0.3);"
            + "float sh=shade(p);if(uEx.a>0.0)sh*=1.0-uEx.a*smoothstep(0.42,0.66,T(p*0.0052+vec2(uLi.a*0.0011,uLi.a*0.0004)));"
            + "vec3 r=lit(lin(c),vec3(0.0,1.0,0.0),sh)*mix(0.72,1.0,inA)+vec3(1.0,0.93,0.80)*L*min(wr,1.0)*0.42;"
            + "vec3 e=ev/d;float fr=pow(1.0-max(e.y,0.0),4.0);vec3 hv=normalize(e+uSun.xyz);"
            + "r+=gl*inA*(uSkyCol.rgb*fr*0.55+uSunCol.rgb*sh*pow(max(hv.y,0.0),60.0)*0.10);"
            + "if(th>6.5&&k>3.5)r+=(1.0-inA)*step(0.965,T(p*1.9))*0.12;"
            + "gl_FragColor=vec4(fog(r,vP),1.0);}", new String[]{"aP"});
        courtVp = gl.uniform(court, "uVp");
        courtTex = gl.uniform(court, "uN");
        courtGrain = gl.uniform(court, "uG");
        courtA = gl.uniform(court, "uCo");
        courtB = gl.uniform(court, "uAp");
        courtC = gl.uniform(court, "uGr");
        courtD = gl.uniform(court, "uLi");
        courtE = gl.uniform(court, "uEx");
        for (int i = 0; i < 3; i++) {
            courtMap[i] = gl.uniform(court, "uM" + i);
            courtShade[i] = gl.uniform(court, "uS" + i);
        }
        env(gl, 3, court);
        decal = gl.program("uniform mat4 uVp;attribute vec3 aP;attribute vec2 aL;varying vec2 vL;void main(){vL=aL;gl_Position=uVp*vec4(aP,1.0);}",
            "precision highp float;varying vec2 vL;uniform sampler2D uT;uniform vec4 uCol;void main(){float a=smoothstep(0.46,0.56,texture2D(uT,vL).a);gl_FragColor=vec4(uCol.rgb,uCol.a*a);}",
            new String[]{"aP", "aL"});
        decalVp = gl.uniform(decal, "uVp");
        decalCol = gl.uniform(decal, "uCol");
        decalTex = gl.uniform(decal, "uT");
        // Interface shapes: rounded boxes, rings and distance-field text, all from one batch.
        ui = gl.program(
            "uniform vec4 uScr;attribute vec2 aP;attribute vec2 aL;attribute vec4 aC;attribute vec4 aS;varying vec2 vL;varying vec4 vC;varying vec4 vS;"
            + "void main(){vL=aL;vC=aC;vS=aS;gl_Position=vec4(aP.x*uScr.x-1.0,1.0-aP.y*uScr.y,0.0,1.0);}",
            "precision highp float;varying vec2 vL;varying vec4 vC;varying vec4 vS;uniform sampler2D uT;uniform sampler2D uN;uniform sampler2D uF;uniform vec4 uTm;"
            + "float h(vec2 p){return fract(sin(dot(p,vec2(12.9898,78.233)))*43758.5453);}"
            // The path of a bouncing ball, caught by a lamp that flashes: discs along arches from (x, y), w apart, n high, d between flashes
            + "float hop(vec2 p,vec2 o,float w,float n,float d,float r){float s=0.0,i=floor((p.x-o.x)/d+0.5);for(int k=-1;k<=1;k++){float j=i+float(k),x=j*d,u=fract(x/w);"
            + "float y=n*4.0*u*(1.0-u)*exp(-0.16*floor(x/w));vec2 q=p-vec2(o.x+x,o.y-y);float l=length(q)/r,go=fract(j*0.021-uTm.x*0.11);"
            + "s+=smoothstep(1.0,0.86,l)*(0.35+0.75*pow(go,5.0));}return s;}"
            // vS.w: -1 text, -2 evening air, -3 portrait, -4 stroke of light, otherwise the edge softness of a box
            // vS: half width, half height, corner radius, edge softness; a ring has its width in place of the height
            + "void main(){float a;float al=vC.a;vec3 k=vC.rgb;"
            + "if(vS.w<-3.5){vec2 q=abs(vL);float dx=q.x-vS.x,dy=q.y-vS.y;float row=floor((vL.y+vS.y)/2.6),f=fract((vL.y+vS.y)/2.6)-0.5;float r=h(vec2(row,vS.z+sign(vL.x))),r2=h(vec2(row+9.0,vS.z));"
            + "float end=-9.0+26.0*r*r;float s=1.0-smoothstep(end-14.0-10.0*r2,end,dx);float near=smoothstep(-16.0,0.0,dx);s*=mix(1.0,1.0-smoothstep(0.18,0.42,abs(f)),near);"
            + "float body=s*(1.0-smoothstep(-0.4,0.4,dy));vec2 g=max(vec2(dx+6.0,dy),0.0);float halo=0.30*exp(-dot(g,g)*0.012)*smoothstep(22.0,8.0,max(dx,dy));"
            + "gl_FragColor=vec4(k*mix(vec3(1.0,0.93,0.82),vec3(1.0),clamp(0.5-vL.x/vS.x*0.5,0.0,1.0)),al*max(body,halo));return;}"
            + "if(vS.w<-2.5){vec2 o=vec2(0.35,-0.35)/1536.0;vec4 t=0.25*(texture2D(uF,vL+o.xx)+texture2D(uF,vL+o.xy)+texture2D(uF,vL+o.yx)+texture2D(uF,vL+o.yy));gl_FragColor=vec4(t.rgb,t.a*al);return;}"
            + "if(vS.w<-1.5){vec2 p=vL,g=p+vec2(0.0,vS.x);float y=clamp(p.y/vS.y,0.0,1.0);float n=texture2D(uN,p*0.0016+uTm.x*0.0012).a;"
            + "vec3 c=k*k*(1.12-0.55*y+0.35*(n-0.4));if(vS.z>0.5)c+=vec3(0.98,0.87,0.53)*(0.052*hop(g,vec2(-70.0,610.0),190.0,150.0,14.6,8.5)+0.032*hop(g*vec2(-1.0,1.0)+vec2(400.0,0.0),vec2(-95.0,1010.0),240.0,210.0,16.0,6.5)+0.030*hop(g*vec2(-1.0,1.0)+vec2(400.0,0.0),vec2(-40.0,300.0),210.0,150.0,13.1,5.5));"
            + "c=sqrt(max(c,0.0))+(h(floor(gl_FragCoord.xy))-0.5)*0.016;gl_FragColor=vec4(c,1.0);return;}"
            + "if(vS.w<0.0){float d=texture2D(uT,vL).a;a=smoothstep(0.5-vS.x,0.5+vS.x,d+vS.y);}"
            + "else{vec2 h=vS.xy;float st=0.0;if(h.x<0.0){st=h.y;h=vec2(-h.x);}"
            + "vec2 q=abs(vL)-h+vS.z;float d=length(max(q,0.0))+min(max(q.x,q.y),0.0)-vS.z;if(st>0.0)d=abs(d+st*0.5)-st*0.5;"
            + "a=1.0-smoothstep(-vS.w,vS.w,d);}"
            + "gl_FragColor=vec4(k,al*a);}",
            new String[]{"aP", "aL", "aC", "aS"});
        uiScreen = gl.uniform(ui, "uScr");
        uiTex = gl.uniform(ui, "uT");
        uiTime = gl.uniform(ui, "uTm");
        uiNoise = gl.uniform(ui, "uN");
        uiFaces = gl.uniform(ui, "uF");
        // The shadow of a thing lying on a page: every point slides away from the light by its height above the page.
        flat = gl.program("uniform mat4 uVp;uniform vec4 uD;attribute vec3 aP;attribute vec3 aN;attribute vec4 aM;attribute vec2 aU;" + bones
            + "void main(){vec3 n;vec3 p=sk(vec4(aP,1.0),aN,n);float t=max(p.z-uD.z,0.0);p.xy+=uD.xy*t;p.z=uD.z;gl_Position=uVp*vec4(p,1.0);}",
            head + "uniform vec4 uCol;void main(){gl_FragColor=uCol;}", new String[]{"aP", "aN", "aM", "aU", "aB"});
        flatVp = gl.uniform(flat, "uVp");
        flatBones = gl.uniform(flat, "uB");
        flatDrop = gl.uniform(flat, "uD");
        flatCol = gl.uniform(flat, "uCol");
        // Soft round sprites in the world: petals, snow, fireflies, the ball's trail.
        soft = gl.program(
            "uniform mat4 uVp;uniform vec4 uR;uniform vec4 uU;attribute vec3 aP;attribute vec3 aL;attribute vec4 aC;varying vec2 vL;varying vec4 vC;"
            + "void main(){vL=aL.xy;vC=aC;gl_Position=uVp*vec4(aP+(uR.xyz*aL.x+uU.xyz*aL.y)*aL.z,1.0);}",
            head + "varying vec2 vL;varying vec4 vC;void main(){float d=1.0-dot(vL,vL);gl_FragColor=vec4(vC.rgb,vC.a*smoothstep(0.0,0.6,d));}",
            new String[]{"aP", "aL", "aC"});
        softVp = gl.uniform(soft, "uVp");
        softRight = gl.uniform(soft, "uR");
        softUp = gl.uniform(soft, "uU");
    }

    private static String f(double v) {
        return String.format(java.util.Locale.ROOT, "%.4f", v);
    }

    private void env(Gl gl, int i, int p) {
        String[] n = {"uSun", "uSunCol", "uSkyCol", "uGndCol", "uFog", "uEye"};
        for (int k = 0; k < 6; k++) env[i][k] = gl.uniform(p, n[k]);
        if (i == 1) env[i][6] = gl.uniform(p, "uLy");
    }

    /** Sends the light set-up of a venue to one of the lit programs (0 scene, 1 skin, 2 water), which must be in use.
     *  In a portrait the light comes from beside the camera so that the face is lit. */
    public void light(Gl gl, int i, Venue w, Camera c, boolean portrait) {
        if (portrait) gl.set4(env[i][0], -0.46f, 0.52f, 0.72f, 0);
        else gl.set4(env[i][0], w.sunX, w.sunY, w.sunZ, 0);
        linear(gl, env[i][1], w.sunCol, w.sunPower * (portrait ? 2.1f : 2.0f));
        linear(gl, env[i][2], w.ambSky, w.ambPower * 0.74f);
        linear(gl, env[i][3], w.ambGround, w.ambPower * 0.55f);
        gl.set4(env[i][4], (w.fog >> 16 & 255) / 255f, (w.fog >> 8 & 255) / 255f, (w.fog & 255) / 255f, w.fogDensity * 0.72f);
        gl.set4(env[i][5], c.x, c.y, c.z, 0);
    }

    void layer(Gl gl, float r, float g, float b) {
        gl.set4(env[1][6], r, g, b, 0);
    }

    void fade(Gl gl, float a) {
        gl.set1(skinFade, a);
    }

    /** Warm evening light from the upper left, for things shown on their own. The eye is far away and there is no haze. */
    void studio(Gl gl) {
        gl.set4(env[1][0], -0.46f, 0.56f, 0.69f, 0);
        linear(gl, env[1][1], 0xFFE4C8, 1.22f);
        linear(gl, env[1][2], 0xAFC8EC, 0.52f);
        linear(gl, env[1][3], 0x9FA89C, 0.42f);
        gl.set4(env[1][4], 0, 0, 0, 0);
        gl.set4(env[1][5], 0, 0, 100, 0);
    }

    /** A colour of light, in linear values. */
    static void linear(Gl gl, int loc, int c, float k) {
        float r = (c >> 16 & 255) / 255f, g = (c >> 8 & 255) / 255f, b = (c & 255) / 255f;
        gl.set4(loc, r * r * k, g * g * k, b * b * k, 1);
    }

    static void rgb(Gl gl, int loc, int c, float k) {
        gl.set4(loc, (c >> 16 & 255) / 255f * k, (c >> 8 & 255) / 255f * k, (c & 255) / 255f * k, 1);
    }
}
