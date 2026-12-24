package qc.gfx;

/** All shader programs and their uniform locations. */
public final class Shaders {
    private static final String LIGHT =
        "uniform vec4 uSun;uniform vec4 uSunCol;uniform vec4 uSkyCol;uniform vec4 uGndCol;uniform vec4 uFog;uniform vec4 uEye;"
        + "vec3 lit(vec3 c,vec3 n,float s){float d=dot(n,uSun.xyz);d=clamp((d+0.25)/1.25,0.0,1.0);"
        + "vec3 h=mix(uGndCol.rgb,uSkyCol.rgb,n.y*0.5+0.5);return c*(h+uSunCol.rgb*d*s);}";
    private static final String FOG =
        "vec3 fog(vec3 c,vec3 p){float d=distance(p,uEye.xyz);float f=1.0-exp(-pow(d*uFog.a,1.6));return mix(c,uFog.rgb,f);}";

    public final int scene, sceneVp, sceneTime, skin, skinVp, skinBones, shadow, shadowVp, shadowBones, shadowSun, shadowCol,
            skyP, skyTop, skyHor, skySun, skyRay, skyMisc, water, waterVp, waterCol, waterDeep, waterTime,
            court, courtVp, courtTex, courtA, courtB, courtC, courtD, courtE, decal, decalVp, decalCol, decalTex,
            waterTex, ui, uiScreen, uiTex, soft, softVp, softRight, softUp;
    private final int[][] env = new int[4][6];

    public Shaders(Gl gl) {
        String head = "precision mediump float;";
        scene = gl.program(
            "uniform mat4 uVp;uniform float uTime;attribute vec3 aP;attribute vec3 aN;attribute vec4 aC;varying vec3 vC;" + LIGHT + FOG
            + "void main(){vec3 p=aP;float s=aC.a;float k=max(s,0.0);p.x+=k*sin(uTime*1.1+aP.x*0.35+aP.z*0.5)*0.10;p.z+=k*sin(uTime*0.8+aP.z*0.4)*0.05;"
            + "vC=fog(s<-0.5?aC.rgb:lit(aC.rgb,aN,1.0),p);gl_Position=uVp*vec4(p,1.0);}",
            head + "varying vec3 vC;void main(){gl_FragColor=vec4(vC,1.0);}", new String[]{"aP", "aN", "aC"});
        sceneVp = gl.uniform(scene, "uVp");
        sceneTime = gl.uniform(scene, "uTime");
        env(gl, 0, scene);
        String bones = "uniform vec4 uB[42];vec3 sk(vec4 p,vec3 b,out mat3 m){int i=int(b.x+0.5)*3;int j=int(b.y+0.5)*3;"
            + "vec4 a0=mix(uB[j],uB[i],b.z);vec4 a1=mix(uB[j+1],uB[i+1],b.z);vec4 a2=mix(uB[j+2],uB[i+2],b.z);"
            + "m=mat3(a0.x,a1.x,a2.x,a0.y,a1.y,a2.y,a0.z,a1.z,a2.z);return vec3(dot(a0,p),dot(a1,p),dot(a2,p));}";
        skin = gl.program(
            "uniform mat4 uVp;attribute vec3 aP;attribute vec3 aN;attribute vec3 aC;attribute vec3 aB;varying vec3 vC;varying vec3 vN;varying vec3 vP;"
            + bones + "void main(){mat3 m;vec3 p=sk(vec4(aP,1.0),aB,m);vN=m*aN;vP=p;vC=aC;gl_Position=uVp*vec4(p,1.0);}",
            "precision highp float;varying vec3 vC;varying vec3 vN;varying vec3 vP;" + LIGHT + FOG
            + "void main(){vec3 n=normalize(vN);vec3 e=normalize(uEye.xyz-vP);float r=pow(1.0-max(dot(n,e),0.0),3.0);"
            + "vec3 c=lit(vC,n,1.0)+uSunCol.rgb*r*0.16;gl_FragColor=vec4(fog(c,vP),1.0);}",
            new String[]{"aP", "aN", "aC", "aB"});
        skinVp = gl.uniform(skin, "uVp");
        skinBones = gl.uniform(skin, "uB");
        env(gl, 1, skin);
        shadow = gl.program(
            "uniform mat4 uVp;uniform vec4 uS;attribute vec3 aP;attribute vec3 aN;attribute vec3 aC;attribute vec3 aB;" + bones
            + "void main(){mat3 m;vec3 p=sk(vec4(aP,1.0),aB,m);float t=(p.y-uS.w)/uS.y;p-=uS.xyz*t;gl_Position=uVp*vec4(p.x,uS.w,p.z,1.0);}",
            head + "uniform vec4 uCol;void main(){gl_FragColor=uCol;}", new String[]{"aP", "aN", "aC", "aB"});
        shadowVp = gl.uniform(shadow, "uVp");
        shadowBones = gl.uniform(shadow, "uB");
        shadowSun = gl.uniform(shadow, "uS");
        shadowCol = gl.uniform(shadow, "uCol");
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
            + "float fr=pow(1.0-max(dot(n,e),0.0),2.4);vec3 c=mix(uDeep.rgb,uCol.rgb,clamp(0.18+0.75*s+0.35*(w-0.45),0.0,1.0));"
            // The lagoon is shallow and pale near the sand, with a slow line of foam.
            + "float an=atan(q.y/1.35,q.x)*7.0028;float ed=1.09*(19.5+1.7*sin(an*1.9)+1.1*sin(an*0.7+1.0));float r=length(vec2(q.x,q.y/1.35))-ed;"
            + "c=mix(c,vec3(0.62,0.90,0.86),0.60*exp(-max(r,0.0)*0.20));c=mix(c,uSkyCol.rgb*1.30,fr*0.50);"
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
            "precision highp float;varying vec3 vP;uniform sampler2D uN;uniform vec4 uCo;uniform vec4 uAp;uniform vec4 uGr;uniform vec4 uLi;uniform vec4 uEx;"
            // uCo.a surface kind, uAp.a theme, uGr.a metres per pixel at one metre, uLi.a time, uEx: wear colour and cloud shade
            + LIGHT + FOG
            + "float T(vec2 p){return texture2D(uN,p).a;}"
            + "float ln(float d,float hw,float a){hw=max(hw,a*0.55);return clamp((hw-abs(d))/a+0.5,0.0,1.0);}"
            + "float bx(float d,float e,float a){return clamp((e-abs(d))/a+0.5,0.0,1.0);}"
            + "void main(){vec2 p=vP.xz;vec3 ev=uEye.xyz-vP;float d=length(ev);float ax=d*uGr.a,az=ax*d/max(ev.y,0.5);"
            + "float n1=T(p*0.21),n2=T(p*0.037+0.3),n3=T(p*0.83+0.1);float k=uCo.a,th=uAp.a;"
            + "float inC=bx(p.x,5.485,ax)*bx(p.y,11.885,az),inA=bx(p.x,8.8,ax*2.0)*bx(p.y,18.6,az*2.0);"
            + "vec3 g=uGr.rgb*(0.90+0.14*n1+0.12*(n2-0.3)+0.10*(n3-0.5));"
            + "vec3 c=mix(uAp.rgb,uCo.rgb,inC);"
            // Feet wear the court behind each baseline and around the middle of the service line.
            + "float by=(abs(p.y)-12.1);float w=exp(-by*by*0.9-p.x*p.x*0.11)+0.45*exp(-pow(abs(p.y)-6.6,2.0)*0.5-p.x*p.x*0.35);"
            + "float gl=0.0;"
            + "if(k<0.5){c*=0.955+0.055*n3+0.07*(n2-0.35)+0.03*T(p*2.9);w*=0.35+0.9*n1;c=mix(c,c*1.09+0.018,clamp(w,0.0,1.0)*0.75);gl=0.10;}"
            + "else if(k<1.5){float s=T(vec2(p.x*0.55,p.y*0.022))*0.6+T(vec2(p.x*1.7+0.4,p.y*0.05))*0.4;"
            + "c*=0.88+0.14*n3+0.10*(n1-0.4)+0.13*(s-0.45)+0.07*T(p*3.3);w*=0.3+1.1*n1;c=mix(c,uEx.rgb,clamp(w,0.0,1.0)*0.42);}"
            + "else if(k<2.5){float b=T(p*vec2(1.7,0.5));float st=sin(p.y*1.5859);st=clamp(st/(az*1.6)+0.0,-1.0,1.0);"
            + "c*=0.90+0.055*st*inA+0.16*(b-0.45)+0.10*(n1-0.45)+0.10*(T(p*2.6)-0.4);w=clamp(w*1.25*(0.25+1.3*n1)-0.12,0.0,1.0);c=mix(c,uEx.rgb*(0.85+0.3*n3),w*0.62);}"
            + "else if(k<3.5){float q=p.x/0.24;float i=floor(q),f=fract(q);float z=p.y/2.6+fract(i*0.37)*1.0+fract(i*i*0.113);float j=floor(z);"
            + "float h=fract(sin(i*12.99+j*78.2)*43758.5);float gr=T(vec2(p.x*1.9+h*3.0,p.y*0.045+h));c*=0.86+0.13*h+0.20*(gr-0.42);"
            + "float sm=max(ln(min(f,1.0-f)*0.24,0.004,ax),ln(min(fract(z),1.0-fract(z))*2.6,0.004,az));c*=1.0-0.20*sm*clamp(0.02/ax,0.0,1.0);gl=1.0;}"
            + "else{float t=T(p*vec2(2.4,2.4));c*=0.93+0.10*t+0.05*(n1-0.45)+0.05*(n2-0.4);}"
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
            + "float sh=1.0;if(uEx.a>0.0)sh=1.0-uEx.a*smoothstep(0.42,0.66,T(p*0.0052+vec2(uLi.a*0.0011,uLi.a*0.0004)));"
            + "vec3 r=lit(c,vec3(0.0,1.0,0.0),sh);"
            + "vec3 e=ev/d;float fr=pow(1.0-max(e.y,0.0),4.0);vec3 hv=normalize(e+uSun.xyz);"
            + "r+=gl*inA*(uSkyCol.rgb*fr*0.55+uSunCol.rgb*pow(max(hv.y,0.0),60.0)*0.10);"
            + "if(th>6.5&&k>3.5)r+=(1.0-inA)*step(0.965,T(p*1.9))*0.12;"
            + "gl_FragColor=vec4(fog(r,vP),1.0);}", new String[]{"aP"});
        courtVp = gl.uniform(court, "uVp");
        courtTex = gl.uniform(court, "uN");
        courtA = gl.uniform(court, "uCo");
        courtB = gl.uniform(court, "uAp");
        courtC = gl.uniform(court, "uGr");
        courtD = gl.uniform(court, "uLi");
        courtE = gl.uniform(court, "uEx");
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
            "precision highp float;varying vec2 vL;varying vec4 vC;varying vec4 vS;uniform sampler2D uT;"
            // vS: half width, half height, corner radius, edge softness (negative = text); a ring encodes its width in the fraction trick below
            + "void main(){float a;if(vS.w<0.0){float d=texture2D(uT,vL).a;a=smoothstep(0.5-vS.x,0.5+vS.x,d+vS.y);}"
            + "else{vec2 h=vS.xy;float st=0.0;if(h.x<0.0){st=h.y;h=vec2(-h.x);}"
            + "vec2 q=abs(vL)-h+vS.z;float d=length(max(q,0.0))+min(max(q.x,q.y),0.0)-vS.z;if(st>0.0)d=abs(d+st*0.5)-st*0.5;"
            + "a=1.0-smoothstep(-vS.w,vS.w,d);}gl_FragColor=vec4(vC.rgb,vC.a*a);}",
            new String[]{"aP", "aL", "aC", "aS"});
        uiScreen = gl.uniform(ui, "uScr");
        uiTex = gl.uniform(ui, "uT");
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

    private void env(Gl gl, int i, int p) {
        String[] n = {"uSun", "uSunCol", "uSkyCol", "uGndCol", "uFog", "uEye"};
        for (int k = 0; k < 6; k++) env[i][k] = gl.uniform(p, n[k]);
    }

    /** Sends the light set-up of a venue to one of the lit programs (0 scene, 1 skin, 2 water), which must be in use.
     *  In a portrait the light comes from beside the camera so that the face is lit. */
    public void light(Gl gl, int i, Venue w, Camera c, boolean portrait) {
        if (portrait) gl.set4(env[i][0], -0.42f, 0.55f, 0.72f, 0);
        else gl.set4(env[i][0], w.sunX, w.sunY, w.sunZ, 0);
        rgb(gl, env[i][1], w.sunCol, w.sunPower);
        rgb(gl, env[i][2], w.ambSky, w.ambPower);
        rgb(gl, env[i][3], w.ambGround, w.ambPower);
        gl.set4(env[i][4], (w.fog >> 16 & 255) / 255f, (w.fog >> 8 & 255) / 255f, (w.fog & 255) / 255f, w.fogDensity);
        gl.set4(env[i][5], c.x, c.y, c.z, 0);
    }

    static void rgb(Gl gl, int loc, int c, float k) {
        gl.set4(loc, (c >> 16 & 255) / 255f * k, (c >> 8 & 255) / 255f * k, (c & 255) / 255f * k, 1);
    }
}
