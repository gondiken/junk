package tide.gfx;

/** All shader programs and their uniform locations. */
public final class Shaders {
    /** Light bent by the surface: a slowly moving net of bright lines. */
    private static final String CAUSTIC =
        "float caus(vec2 p,float t){vec2 q=p*0.95;q+=0.55*vec2(sin(q.y*1.1+t*0.55),sin(q.x*0.9-t*0.45));"
        + "float a=1.0-abs(sin(q.x*1.25+0.9*sin(q.y*1.15+t*0.4)));float b=1.0-abs(sin(q.y*1.35+0.9*sin(q.x*0.95-t*0.5)+1.7));"
        + "float c=1.0-abs(sin((q.x+q.y)*0.85+0.8*sin((q.x-q.y)*0.8+t*0.35)+0.6));"
        + "a=a*a*a*a;b=b*b*b*b;c=c*c*c*c;return a*b*2.4+b*c*2.4+c*a*2.4+(a+b+c)*0.13;}";
    private static final String LIGHT =
        "uniform vec4 uSun;uniform vec4 uSunCol;uniform vec4 uSky;uniform vec4 uGnd;uniform vec4 uDeep;uniform vec4 uEye;uniform vec4 uMisc;"
        // uMisc: time, caustic strength, half width of the bright pool, half length
        + "vec3 lit(vec3 c,vec3 n,vec3 p,float gloss,float ca){float d=clamp((dot(n,uSun.xyz)+0.3)/1.3,0.0,1.0);"
        + "vec3 h=mix(uGnd.rgb,uSky.rgb,n.y*0.5+0.5);vec3 o=c*(h+uSunCol.rgb*d*(0.86+ca*uMisc.y*max(n.y,0.0)));"
        + "vec3 e=normalize(uEye.xyz-p);float s=pow(max(dot(n,normalize(e+uSun.xyz)),0.0),12.0+gloss*70.0);"
        + "float r=pow(1.0-max(dot(n,e),0.0),3.0);return o+uSunCol.rgb*s*gloss*0.75+uSky.rgb*r*(0.18+gloss*0.3);}"
        + "vec3 deep(vec3 c,vec3 p){float f=length(vec2(max(abs(p.x)-uMisc.z,0.0),max(abs(p.z)-uMisc.w,0.0)));return mix(c,uDeep.rgb,uDeep.a*(1.0-exp(-f*0.27)));}";

    public final int body, bodyVp, bodyBones, bodyCrew, bodyFlash, shadow, shadowVp, shadowBones, shadowSun, shadowCol,
            ground, groundVp, groundA, groundB, scene, sceneVp, decal, decalVp, soft, softVp, softRight, softUp, ui, uiScreen, uiTex, back, backA, backB, backT;
    private final int[][] env = new int[3][7];

    public Shaders(Gl gl) {
        String hi = "precision highp float;";
        String bones = "uniform vec4 uB[36];vec3 sk(vec4 p,float b,out vec4 a0,out vec4 a1,out vec4 a2){int i=int(floor(b)+0.25)*3;a0=uB[i];a1=uB[i+1];a2=uB[i+2];return vec3(dot(a0,p),dot(a1,p),dot(a2,p));}";
        body = gl.program(
            "uniform mat4 uVp;uniform vec4 uCrew;attribute vec3 aP;attribute vec3 aN;attribute vec4 aC;attribute float aB;varying vec4 vC;varying vec3 vN;varying vec3 vP;"
            + bones + "void main(){vec4 a,b,c;vec3 p=sk(vec4(aP,1.0),aB,a,b,c);vN=vec3(dot(a.xyz,aN),dot(b.xyz,aN),dot(c.xyz,aN));vP=p;"
            + "vC=vec4(mix(aC.rgb,aC.rgb*uCrew.rgb,step(0.25,fract(aB))),aC.a);gl_Position=uVp*vec4(p,1.0);}",
            hi + "varying vec4 vC;varying vec3 vN;varying vec3 vP;uniform vec4 uFlash;" + LIGHT + CAUSTIC
            + "void main(){vec3 n=normalize(vN);vec3 c=deep(lit(vC.rgb,n,vP,vC.a,caus(vP.xz,uMisc.x)*0.6),vP);gl_FragColor=vec4(mix(c,uFlash.rgb,uFlash.a),1.0);}",
            new String[]{"aP", "aN", "aC", "aB"});
        bodyVp = gl.uniform(body, "uVp");
        bodyBones = gl.uniform(body, "uB");
        bodyCrew = gl.uniform(body, "uCrew");
        bodyFlash = gl.uniform(body, "uFlash");
        env(gl, 0, body);
        shadow = gl.program(
            "uniform mat4 uVp;uniform vec4 uS;attribute vec3 aP;attribute vec3 aN;attribute vec4 aC;attribute float aB;" + bones
            + "void main(){vec4 a,b,c;vec3 p=sk(vec4(aP,1.0),aB,a,b,c);p-=uS.xyz*(max(p.y,0.0)/uS.y);gl_Position=uVp*vec4(p.x,0.015,p.z,1.0);}",
            "precision mediump float;uniform vec4 uCol;void main(){gl_FragColor=uCol;}", new String[]{"aP", "aN", "aC", "aB"});
        shadowVp = gl.uniform(shadow, "uVp");
        shadowBones = gl.uniform(shadow, "uB");
        shadowSun = gl.uniform(shadow, "uS");
        shadowCol = gl.uniform(shadow, "uCol");
        // Sea floor: rippled sand with grains and slow broad patches of colour.
        ground = gl.program(
            "uniform mat4 uVp;attribute vec3 aP;varying vec3 vP;void main(){vP=aP;gl_Position=uVp*vec4(aP,1.0);}",
            hi + "varying vec3 vP;uniform vec4 uA;uniform vec4 uC;" + LIGHT + CAUSTIC
            + "float h(vec2 p){p=fract(p*vec2(0.3183,0.3679)+0.1);p*=17.0;return fract(p.x*p.y*(p.x+p.y));}"
            + "float ns(vec2 p){vec2 i=floor(p),f=fract(p);f=f*f*(3.0-2.0*f);return mix(mix(h(i),h(i+vec2(1.0,0.0)),f.x),mix(h(i+vec2(0.0,1.0)),h(i+vec2(1.0,1.0)),f.x),f.y);}"
            + "void main(){vec2 p=vP.xz;float b=ns(p*0.32+3.0)*0.65+ns(p*0.9)*0.35;float w=p.y*3.1+p.x*0.5+2.6*ns(p*0.42)+0.7*sin(p.x*0.9);"
            + "float amp=smoothstep(0.25,0.75,ns(p*0.23+9.0))*uC.a;float s=sin(w),k=cos(w);vec3 n=normalize(vec3(-k*0.16*amp-(ns(p*3.0)-0.5)*0.16,1.0,-k*0.42*amp+(ns(p*3.0+5.0)-0.5)*0.16));"
            + "vec3 c=mix(uA.rgb,uC.rgb,smoothstep(0.3,0.75,b)*0.75);c*=0.97+0.05*s*amp+(h(floor(p*60.0))-0.5)*0.075;"
            + "gl_FragColor=vec4(deep(lit(c,n,vP,0.0,caus(p,uMisc.x)*0.62),vP),1.0);}", new String[]{"aP"});
        groundVp = gl.uniform(ground, "uVp");
        groundA = gl.uniform(ground, "uA");
        groundB = gl.uniform(ground, "uC");
        env(gl, 1, ground);
        // Scenery: the same lighting, with a sway for plants. Colour alpha is gloss; the last value is sway.
        scene = gl.program(
            "uniform mat4 uVp;uniform vec4 uMisc;attribute vec3 aP;attribute vec3 aN;attribute vec4 aC;attribute float aB;varying vec4 vC;varying vec3 vN;varying vec3 vP;"
            + "void main(){vec3 p=aP;p.x+=aB*sin(uMisc.x*0.9+aP.x*0.7+aP.y*0.9)*0.13;p.z+=aB*sin(uMisc.x*0.7+aP.z*0.6+aP.y*0.7)*0.1;vP=p;vN=aN;vC=aC;gl_Position=uVp*vec4(p,1.0);}",
            hi + "varying vec4 vC;varying vec3 vN;varying vec3 vP;" + LIGHT + CAUSTIC
            // A gloss above one marks things that shine by themselves.
            + "void main(){vec3 n=normalize(vN);float g=min(vC.a,1.0);vec3 c=lit(vC.rgb,n,vP,g*0.7,caus(vP.xz,uMisc.x));c=mix(deep(c,vP),vC.rgb*1.1,clamp(vC.a-1.0,0.0,1.0)*0.8);gl_FragColor=vec4(c,1.0);}",
            new String[]{"aP", "aN", "aC", "aB"});
        sceneVp = gl.uniform(scene, "uVp");
        env(gl, 2, scene);
        String shape = "float a;if(vS.w<0.0){float d=texture2D(uT,vL).a;a=smoothstep(0.5-vS.x,0.5+vS.x,d+vS.y);}"
            + "else{vec2 h=vS.xy;float st=0.0;if(h.x<0.0){st=h.y;h=vec2(-h.x);}"
            + "vec2 q=abs(vL)-h+vS.z;float d=length(max(q,0.0))+min(max(q.x,q.y),0.0)-vS.z;if(st>0.0)d=abs(d+st*0.5)-st*0.5;"
            + "a=1.0-smoothstep(-vS.w,vS.w,d);}gl_FragColor=vec4(vC.rgb,vC.a*a);}";
        ui = gl.program(
            "uniform vec4 uScr;attribute vec2 aP;attribute vec2 aL;attribute vec4 aC;attribute vec4 aS;varying vec2 vL;varying vec4 vC;varying vec4 vS;"
            + "void main(){vL=aL;vC=aC;vS=aS;gl_Position=vec4(aP.x*uScr.x-1.0,1.0-aP.y*uScr.y,0.0,1.0);}",
            hi + "varying vec2 vL;varying vec4 vC;varying vec4 vS;uniform sampler2D uT;void main(){" + shape, new String[]{"aP", "aL", "aC", "aS"});
        uiScreen = gl.uniform(ui, "uScr");
        uiTex = gl.uniform(ui, "uT");
        // The same rounded shapes, lying on the sea floor or facing the camera.
        decal = gl.program(
            "uniform mat4 uVp;attribute vec3 aP;attribute vec2 aL;attribute vec4 aC;attribute vec4 aS;varying vec2 vL;varying vec4 vC;varying vec4 vS;"
            + "void main(){vL=aL;vC=aC;vS=aS;gl_Position=uVp*vec4(aP,1.0);}",
            hi + "varying vec2 vL;varying vec4 vC;varying vec4 vS;uniform sampler2D uT;void main(){" + shape, new String[]{"aP", "aL", "aC", "aS"});
        decalVp = gl.uniform(decal, "uVp");
        // Round sprites facing the camera. Style 0 is a soft puff, 1 a bubble, 2 a crisp drop.
        soft = gl.program(
            "uniform mat4 uVp;uniform vec4 uR;uniform vec4 uU;attribute vec3 aP;attribute vec4 aL;attribute vec4 aC;varying vec3 vL;varying vec4 vC;"
            + "void main(){vL=aL.xyw;vC=aC;gl_Position=uVp*vec4(aP+(uR.xyz*aL.x+uU.xyz*aL.y)*aL.z,1.0);}",
            hi + "varying vec3 vL;varying vec4 vC;void main(){float r=length(vL.xy);float a;"
            + "if(vL.z<0.5)a=smoothstep(1.0,0.15,r);else if(vL.z<1.5){a=smoothstep(0.62,0.86,r)*smoothstep(1.0,0.92,r)*0.75+0.12*step(r,0.9)+smoothstep(0.26,0.1,length(vL.xy-vec2(-0.36,0.4)));}"
            + "else a=smoothstep(1.0,0.82,r);gl_FragColor=vec4(vC.rgb,vC.a*min(a,1.0));}", new String[]{"aP", "aL", "aC"});
        softVp = gl.uniform(soft, "uVp");
        softRight = gl.uniform(soft, "uR");
        softUp = gl.uniform(soft, "uU");
        // Full-screen water behind the menus.
        back = gl.program("attribute vec3 aP;varying vec2 vP;void main(){vP=aP.xy;gl_Position=vec4(aP.xy,0.999,1.0);}",
            hi + "varying vec2 vP;uniform vec4 uA;uniform vec4 uC;uniform vec4 uT;" + CAUSTIC
            + "void main(){float y=vP.y*0.5+0.5;vec2 p=vec2(vP.x*3.2,vP.y*3.2*uT.y);float c=caus(p,uT.x)*(0.25+0.75*y);vec3 o=mix(uC.rgb,uA.rgb,y);"
            + "float ray=0.5+0.5*sin(vP.x*3.4-vP.y*0.9+uT.x*0.13+sin(vP.x*1.7+uT.x*0.07)*1.4);o+=vec3(0.10,0.12,0.10)*ray*y*y;gl_FragColor=vec4(o+c*0.075*vec3(0.9,1.0,0.9),1.0);}", new String[]{"aP"});
        backA = gl.uniform(back, "uA");
        backB = gl.uniform(back, "uC");
        backT = gl.uniform(back, "uT");
    }

    private void env(Gl gl, int i, int p) {
        String[] n = {"uSun", "uSunCol", "uSky", "uGnd", "uDeep", "uEye", "uMisc"};
        for (int k = 0; k < 7; k++) env[i][k] = gl.uniform(p, n[k]);
    }

    /** Sends the light of a shore to one of the lit programs (0 creatures, 1 ground, 2 scenery), which must be in use. */
    public void light(Gl gl, int i, Look w, Camera c, float time) {
        int[] e = env[i];
        gl.set4(e[0], w.sx, w.sy, w.sz, 0);
        rgb(gl, e[1], w.sun, w.sunK, 1);
        rgb(gl, e[2], w.sky, w.skyK, 1);
        rgb(gl, e[3], w.bounce, w.skyK, 1);
        rgb(gl, e[4], w.deep, 1, w.deepK);
        gl.set4(e[5], c.x, c.y, c.z, 0);
        gl.set4(e[6], time, w.caustic, 5.4f, 8.2f);
    }

    static void rgb(Gl gl, int loc, int c, float k, float a) {
        gl.set4(loc, (c >> 16 & 255) / 255f * k, (c >> 8 & 255) / 255f * k, (c & 255) / 255f * k, a);
    }
}
