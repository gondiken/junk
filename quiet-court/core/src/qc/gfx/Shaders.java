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
            ui, uiScreen, uiTex, soft, softVp, softRight, softUp;
    private final int[][] env = new int[3][6];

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
            + "float g=max(dot(d,uSunD.xyz),0.0);col+=uSunD.w*(pow(g,6.0)*0.16+pow(g,60.0)*0.22+smoothstep(0.9988,0.9993,g)*0.6)*vec3(1.0,0.86,0.66);"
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
            "precision highp float;varying vec3 vP;uniform float uTime;uniform vec4 uCol;uniform vec4 uDeep;" + LIGHT + FOG
            + "void main(){vec2 q=vP.xz;float a=sin(q.x*0.55+uTime*0.7+sin(q.y*0.31+uTime*0.3)*1.6);float b=sin(q.y*1.7-uTime*0.9+sin(q.x*0.42)*2.0);"
            + "float w=a*0.5+b*0.5;vec3 n=normalize(vec3(a*0.10,1.0,b*0.14));vec3 e=normalize(uEye.xyz-vP);"
            + "float fr=pow(1.0-max(dot(n,e),0.0),2.2);vec3 c=mix(uDeep.rgb,uCol.rgb,0.45+0.25*w);c=mix(c,uSkyCol.rgb*1.35,fr*0.55);"
            + "vec3 hv=normalize(e+uSun.xyz);c+=uSunCol.rgb*pow(max(dot(n,hv),0.0),90.0)*0.7;"
            + "gl_FragColor=vec4(fog(c,vP),1.0);}", new String[]{"aP", "aN", "aC"});
        waterVp = gl.uniform(water, "uVp");
        waterCol = gl.uniform(water, "uCol");
        waterDeep = gl.uniform(water, "uDeep");
        waterTime = gl.uniform(water, "uTime");
        env(gl, 2, water);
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
