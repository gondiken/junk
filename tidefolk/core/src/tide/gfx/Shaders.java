package tide.gfx;

/**
 * All shader programs and their uniform locations. Everything is drawn as if it were printed or brushed onto handmade
 * paper: creatures are pressed ink, shores are ink wash, and the interface is brush strokes, seals and torn sheets.
 */
public final class Shaders {
    private static final String INK =
        // Paper colour and the size of a pixel in interface points; the dark ink, and 1 when ink is lighter than paper.
        "uniform vec4 uPaper;uniform vec4 uK;uniform vec4 uPig;uniform vec4 uSun;uniform vec4 uMisc;uniform sampler2D uBrush;uniform sampler2D uPap;"
        + "vec3 paper(){vec2 q=gl_FragCoord.xy*uPaper.w;float f=texture2D(uPap,q*0.0046).r,b=texture2D(uPap,q.yx*0.0013).g;return uPaper.rgb*(0.83+0.22*f+0.12*b);}"
        + "vec4 press(vec3 o,vec3 n){vec3 w=abs(n);w=w*w;w/=w.x+w.y+w.z;return texture2D(uBrush,o.zy)*w.x+texture2D(uBrush,o.xz)*w.y+texture2D(uBrush,o.xy)*w.z;}";

    /** Rounded shapes, letters and the brushed shapes. vL: place in the shape, vS: half size, seed or corner, and kind. */
    private static final String SHAPE =
        "uniform sampler2D uT;uniform sampler2D uBrush;uniform sampler2D uPap;uniform vec4 uUnit;varying vec2 vL;varying vec4 vC;varying vec4 vS;"
        + "float n1(vec2 p){return texture2D(uBrush,p).g-0.5;}"
        + "void main(){float a;vec3 c=vC.rgb;if(vS.w<0.0){float d=texture2D(uT,vL).a;a=smoothstep(0.5-vS.x,0.5+vS.x,d+vS.y);}"
        + "else if(vS.w<9.0){vec2 h=vS.xy;float st=0.0;if(h.x<0.0){st=h.y;h=vec2(-h.x);}"
        + "vec2 q=abs(vL)-h+vS.z;float d=length(max(q,0.0))+min(max(q.x,q.y),0.0)-vS.z;if(st>0.0)d=abs(d+st*0.5)-st*0.5;a=1.0-smoothstep(-vS.w,vS.w,d);}"
        + "else{float m=floor(vS.w*0.1),t=vS.w-m*10.0,s=vS.z;vec2 h=vS.xy*uUnit.x,l=vL*uUnit.x;"
        // 1: one pull of a loaded brush from left to right, drier towards its end. t is how much of it has been drawn.
        + "if(m<1.5){float x=(l.x/h.x+1.0)*0.5,y=l.y/h.y;float b=texture2D(uBrush,vec2(l.x*0.0032+s*3.1,y*0.21+s*7.3)).r;"
        + "float w=0.80+n1(vec2(l.x*0.0021+s,s*5.0))*0.36-0.30*smoothstep(0.80,1.0,x);w*=smoothstep(-0.03,0.05,x+(b-0.5)*0.05);"
        + "float e=w-abs(y+n1(vec2(l.x*0.0016+s*9.0,0.7))*0.30);a=smoothstep(0.0,0.10,e+(b-0.5)*0.34);"
        + "float dry=smoothstep(0.52,1.02,x)*0.66;a*=smoothstep(dry-0.10,dry+0.10,b+0.10);a*=smoothstep(0.0,0.05,0.99-x+(b-0.5)*0.14);a*=smoothstep(0.0,0.10,t*1.15-x+(b-0.5)*0.12);"
        + "c*=0.90+0.22*b;}"
        // 2: a sheet with a torn edge.
        + "else if(m<2.5){vec2 q=abs(l)-h+s;float d=length(max(q,0.0))+min(max(q.x,q.y),0.0)-s;vec2 g=(vL*uUnit.x+vC.rg*37.0);"
        + "d+=n1(g*0.0075)*5.0+n1(g*0.031)*2.6;a=1.0-smoothstep(-1.0,0.6,d);float f=texture2D(uPap,g*0.0046).r,b=texture2D(uPap,g.yx*0.0013).g;c*=0.84+0.22*f+0.10*b;c=mix(c,c*0.90+0.10,smoothstep(-3.5,-0.5,d));}"
        // 3: a ring drawn in one turn of the brush.
        + "else if(m<3.5){float r=length(l),k=h.y;float g=fract((atan(l.y,l.x)-s)*0.15915494);float o=h.x-k*0.6;"
        + "float b=texture2D(uBrush,vec2(g*0.9+s,(r-o)/k*0.23+s*3.0)).r;float w=k*(0.60-0.34*g+n1(vec2(g*0.35+s,0.2))*0.30);a=smoothstep(0.0,0.9,w-abs(r-o+n1(vec2(g*0.4,s))*k*0.8)+(b-0.5)*k*0.40);"
        + "float dry=smoothstep(0.45,1.0,g)*0.62;a*=smoothstep(dry-0.1,dry+0.1,b+0.10);a*=smoothstep(0.0,0.05,t*1.08-g);}"
        // 4: a stamped seal, worn at the edges.
        + "else if(m<4.5){vec2 q=abs(l)-h+h.y*0.22;float d=length(max(q,0.0))+min(max(q.x,q.y),0.0)-h.y*0.22;float w=min(h.y*0.05,1.0);d+=n1(l*0.02+s)*w*7.0;"
        + "a=1.0-smoothstep(-0.7,0.7,d);a*=0.45+0.55*smoothstep(-0.34,-0.12,n1(l*0.011+s*2.0)+(texture2D(uBrush,l*0.02+s).a-0.6)*0.18);c*=0.94+0.2*n1(l*0.01);}"
        // 5: a drop of ink that has spread.
        + "else if(m<5.5){float r=length(l)/h.x;vec2 d=l/max(length(l),0.01);float e=0.66+n1(d*0.09+s)*0.85+n1(d*0.31+s*3.0)*0.38;a=1.0-smoothstep(e-0.05,e+0.05,r);a*=0.68+0.32*smoothstep(e-0.22,e-0.03,r)+n1(l*0.006+s)*0.35;}"
        // 6: ink spreading over, or drying off, the whole page.
        + "else{float g=texture2D(uBrush,l*0.0011+s).g*0.62+texture2D(uPap,l.yx*0.0017).g*0.38;a=smoothstep(g-0.06,g+0.06,t*1.35-0.17);}"
        + "}gl_FragColor=vec4(c,vC.a*clamp(a,0.0,1.0));}";

    public final int body, bodyVp, bodyBones, bodyCrew, bodyInk, bodyFlash, line, lineVp, lineBones, lineSize, lineCol, shadow, shadowVp, shadowBones, shadowSun, shadowCol,
            ground, groundVp, scene, sceneVp, decal, decalVp, decalUnit, soft, softVp, softRight, softUp, ui, uiScreen, uiTex, uiUnit, back;
    private final int[][] env = new int[4][5];

    public Shaders(Gl gl) {
        String hi = "precision highp float;";
        String bones = "uniform vec4 uB[36];vec3 sk(vec4 p,float b,out vec4 a0,out vec4 a1,out vec4 a2){int i=int(floor(b)+0.25)*3;a0=uB[i];a1=uB[i+1];a2=uB[i+2];return vec3(dot(a0,p),dot(a1,p),dot(a2,p));}";
        String[] solid = {"aP", "aN", "aC", "aB"}, flat = {"aP", "aL", "aC", "aS"};
        body = gl.program(
            "uniform mat4 uVp;uniform vec4 uCrew;attribute vec3 aP;attribute vec3 aN;attribute vec4 aC;attribute float aB;varying vec4 vC;varying vec3 vN;varying vec3 vO;varying vec3 vM;"
            + bones + "void main(){vec4 a,b,c;vec3 p=sk(vec4(aP,1.0),aB,a,b,c);vN=vec3(dot(a.xyz,aN),dot(b.xyz,aN),dot(c.xyz,aN));vO=aP;vM=aN;"
            + "vC=vec4(aC.rgb,aC.a+(step(0.25,fract(aB))*8.0));gl_Position=uVp*vec4(p,1.0);}",
            // uInk: the ink of a crew, and how fresh the print is. uCrew.x: 1 when finished with gold leaf.
            hi + "varying vec4 vC;varying vec3 vN;varying vec3 vO;varying vec3 vM;uniform vec4 uFlash;uniform vec4 uInk;uniform vec4 uGold;" + INK
            // The whole part of the last colour value says what kind of skin this is, 8 more marks the badge of a crew.
            + "void main(){float k=floor(vC.a+0.01),mark=step(7.5,k);k-=mark*8.0;vec3 n=normalize(vN);float L=pow(dot(vC.rgb,vec3(0.36,0.46,0.18)),0.62);"
            + "vec4 t=press(vO*0.9,vM),q=press(vO*2.3+0.31,vM);float z=0.0;"
            + "if(k<0.5)z=(q.b-0.5)*0.35;"
            // Freckled shell and skin.
            + "else if(k<1.5)z=(q.b-0.5)*0.30+(smoothstep(0.42,0.70,t.a)-0.35)*0.42;"
            // Scales, the most typical mark of a fish print.
            + "else if(k<2.5){vec2 g=vec2(vO.z*15.0,(vO.y+abs(vO.x)*0.4)*16.0);float r=floor(g.y);vec2 f=vec2(fract(g.x+r*0.5)-0.5,fract(g.y));float d=length(vec2(f.x*1.1,f.y-0.05));z=0.16-0.62*smoothstep(0.36,0.56,d)*(1.0-smoothstep(0.66,0.95,d));}"
            // Bark, then growth lines on a shell.
            + "else if(k<3.5)z=(texture2D(uBrush,vec2(vO.x*0.18,(vO.y+vO.z)*0.5)).r-0.5)*1.5;"
            + "else if(k<4.5)z=(0.5*sin((vO.y-vO.z*0.35)*50.0+t.b*7.0))*0.42+(q.b-0.5)*0.3;"
            // Jelly takes only a thin wash, with rays towards the rim and the four rings of a moon jelly.
            + "else if(k<5.5){float r=length(vO.xz);float g=atan(vO.z,vO.x);z=-0.02+0.10*sin(g*24.0+t.b*3.0)*smoothstep(0.16,0.4,r)*step(0.55,vO.y)-0.34*smoothstep(0.06,0.0,abs(length(vec2(abs(vO.x)-0.13,abs(vO.z)-0.13))-0.085))*step(0.8,vO.y);}"
            + "float d=clamp(dot(n,uSun.xyz)*0.62+0.42,0.0,1.0),eye=step(5.5,k);vec3 P=paper(),I=uInk.rgb;"
            + "float v=L*0.62+d*0.62+z+(q.g-0.5)*0.22;"
            + "vec3 W=mix(P,I,0.46),D=mix(I*0.42,uK.rgb,0.62);"
            + "vec3 o=mix(W,P,smoothstep(1.02,1.12,v)*0.85);o=mix(o,I*(0.86+0.28*q.b),smoothstep(0.86,0.72,v));o=mix(o,D,smoothstep(0.50,0.38,v)*0.92);"
            // Flakes of gold leaf that caught in the wet ink.
            + "float fl=smoothstep(0.50,0.55,t.b*0.55+q.g*0.45+0.02)*smoothstep(0.35,0.75,d)*uGold.x*(1.0-eye);o=mix(o,vec3(0.86,0.66,0.26)*(0.72+0.62*d*q.b+0.25*smoothstep(0.8,1.0,d)),fl*0.92);"
            // Eyes are painted in by hand afterwards, as the old printers did.
            + "vec3 E=mix(vec3(0.09,0.075,0.08),vec3(0.985,0.955,0.88),smoothstep(0.42,0.66,L));o=mix(o,E,eye);"
            + "o=mix(o,uFlash.rgb,uFlash.a*(1.0-eye*0.7));gl_FragColor=vec4(mix(P,o,uInk.a),1.0);}", solid);
        bodyVp = gl.uniform(body, "uVp");
        bodyBones = gl.uniform(body, "uB");
        bodyCrew = gl.uniform(body, "uGold");
        bodyInk = gl.uniform(body, "uInk");
        bodyFlash = gl.uniform(body, "uFlash");
        env(gl, 0, body);
        // The brush line around a shape: the shape once more, a little larger and just behind itself.
        line = gl.program("uniform mat4 uVp;uniform vec4 uSize;attribute vec3 aP;attribute vec3 aN;attribute vec4 aC;attribute float aB;varying vec3 vO;" + bones
            + "void main(){vec4 a,b,c;vO=aP;vec3 p=sk(vec4(aP,1.0),aB,a,b,c);vec3 n=normalize(vec3(dot(a.xyz,aN),dot(b.xyz,aN),dot(c.xyz,aN)));vec4 q=uVp*vec4(p,1.0),m=uVp*vec4(p+n*0.05,1.0);"
            + "vec2 d=m.xy/m.w-q.xy/q.w;d.x*=uSize.y;d/=max(length(d),0.0008);d.x/=uSize.y;"
            + "float w=uSize.x*(0.85+0.75*sin(aP.x*uSize.z*1.3+aP.z*uSize.z+aP.y*uSize.z*0.7)*sin(aP.y*uSize.z*1.5+aP.x*uSize.z*0.6+1.0));q.xy+=d*w*q.w;q.z+=uSize.w*q.w;gl_Position=q;}",
            hi + "varying vec3 vO;uniform vec4 uCol;uniform sampler2D uBrush;void main(){if(texture2D(uBrush,vec2(vO.x+vO.z,vO.y-vO.z*0.3)*uCol.a).g<0.30)discard;gl_FragColor=vec4(uCol.rgb,1.0);}", solid);
        lineVp = gl.uniform(line, "uVp");
        lineBones = gl.uniform(line, "uB");
        lineSize = gl.uniform(line, "uSize");
        lineCol = gl.uniform(line, "uCol");
        shadow = gl.program(
            "uniform mat4 uVp;uniform vec4 uS;attribute vec3 aP;attribute vec3 aN;attribute vec4 aC;attribute float aB;" + bones
            + "void main(){vec4 a,b,c;vec3 p=sk(vec4(aP,1.0),aB,a,b,c);p-=uS.xyz*(max(p.y,0.0)/uS.y);gl_Position=uVp*vec4(p.x,0.015,p.z,1.0);}",
            "precision mediump float;uniform vec4 uCol;void main(){gl_FragColor=uCol;}", solid);
        shadowVp = gl.uniform(shadow, "uVp");
        shadowBones = gl.uniform(shadow, "uB");
        shadowSun = gl.uniform(shadow, "uS");
        shadowCol = gl.uniform(shadow, "uCol");
        String mist = "float mist(vec3 p){return clamp(max((abs(p.x)-6.6)*0.30,max((-p.z-8.4)*0.42,(p.z-8.0)*0.34)),0.0,1.0);}";
        // The sea floor is bare paper, with raked brush lines that drift like slow water, and a wash towards the edges.
        ground = gl.program(
            "uniform mat4 uVp;attribute vec3 aP;varying vec3 vP;void main(){vP=aP;gl_Position=uVp*vec4(aP,1.0);}",
            hi + "varying vec3 vP;" + INK + mist
            + "void main(){vec2 p=vP.xz;float t=uMisc.x;vec3 P=paper();float a=texture2D(uPap,p*0.12+0.02*vec2(sin(t*0.21),sin(t*0.17+1.0))).b,m=texture2D(uPap,p*vec2(0.036,0.05)+vec2(t*0.0021,0.13)).g;"
            + "float b=texture2D(uBrush,p*vec2(0.10,0.27)).r,g=texture2D(uBrush,p*0.085+0.4).g,g2=texture2D(uBrush,p*0.21).g;"
            + "float ed=max(smoothstep(4.1,7.2,abs(p.x)),max(smoothstep(-5.6,-9.5,p.y),smoothstep(5.8,9.0,p.y)));float e=ed*1.25+(g-0.5)*0.85+(g2-0.5)*0.3;"
            // Wash in three passes, each with the darker rim that drying water leaves.
            + "float w=smoothstep(0.24,0.29,e)*0.20+smoothstep(0.52,0.57,e)*0.22+smoothstep(0.86,0.92,e)*0.22;w+=0.10*(smoothstep(0.235,0.265,e)-smoothstep(0.27,0.34,e))+0.10*(smoothstep(0.515,0.545,e)-smoothstep(0.55,0.62,e));"
            + "vec3 o=mix(P,mix(P*uPig.rgb*1.15,uPig.rgb,0.35),clamp(w*uPig.a,0.0,1.0));"
            + "float amp=smoothstep(0.36,0.64,m);float l=smoothstep(0.985-amp*0.20,1.04-amp*0.17,a+(b-0.5)*0.30);o=mix(o,mix(P,mix(uK.rgb,uPig.rgb,0.55),0.50),l*uMisc.y*(1.0-0.5*ed));"
            + "gl_FragColor=vec4(mix(o,P,mist(vP)),1.0);}", new String[]{"aP"});
        groundVp = gl.uniform(ground, "uVp");
        env(gl, 1, ground);
        // Rocks and plants in ink wash. Colour alpha is gloss; the last value is sway.
        scene = gl.program(
            "uniform mat4 uVp;uniform vec4 uMisc;attribute vec3 aP;attribute vec3 aN;attribute vec4 aC;attribute float aB;varying vec4 vC;varying vec3 vN;varying vec3 vP;"
            + "void main(){vec3 p=aP;p.x+=aB*sin(uMisc.x*0.9+aP.x*0.7+aP.y*0.9)*0.13;p.z+=aB*sin(uMisc.x*0.7+aP.z*0.6+aP.y*0.7)*0.1;vP=p;vN=aN;vC=aC;gl_Position=uVp*vec4(p,1.0);}",
            hi + "varying vec4 vC;varying vec3 vN;varying vec3 vP;" + INK + mist
            + "void main(){vec3 n=normalize(vN),P=paper();float st=1.0-step(0.17,vC.a);vec4 t=press(vP*0.24+0.37,n);float b=texture2D(uBrush,vec2((vP.x+vP.z)*0.11,vP.y*0.35+vP.x*0.1)).r;"
            + "float d=clamp(dot(n,uSun.xyz)*0.6+0.42,0.0,1.0),L=pow(dot(vC.rgb,vec3(0.36,0.46,0.18)),0.7);"
            // Stone: broad pale washes, dry brush in the cracks, and dark ink pooling at the foot.
            + "float v=L*0.62+d*0.60+(t.b-0.5)*1.25*st+(b-0.5)*0.55*st+(t.g-0.5)*0.35+(1.0-st)*((press(vP*1.1,n).b-0.5)*0.7+(press(vP*1.7,n).r-0.5)*0.6);vec3 G=mix(uK.rgb,uPig.rgb,0.25);"
            + "vec3 o=mix(P,mix(P,mix(uK.rgb,uPig.rgb,0.6),0.30),smoothstep(1.02,0.94,v));o=mix(o,mix(P,G,0.52),smoothstep(0.80,0.72,v));o=mix(o,mix(P,G,0.80),smoothstep(0.60,0.52,v));o=mix(o,uK.rgb,smoothstep(0.42,0.33,v)*0.95);"
            // What grows is painted with the one colour of the shore.
            + "vec3 c=mix(mix(P,uPig.rgb,0.55),uPig.rgb,smoothstep(1.05,0.85,v));c=mix(c,uPig.rgb*0.60,smoothstep(0.78,0.66,v));c=mix(c,mix(uK.rgb,uPig.rgb*0.4,0.35),smoothstep(0.52,0.42,v));o=mix(c,o,st);"
            + "o=mix(o,mix(P,vC.rgb,0.85),clamp(vC.a-1.0,0.0,1.0));gl_FragColor=vec4(mix(o,P,mist(vP)),1.0);}", solid);
        sceneVp = gl.uniform(scene, "uVp");
        env(gl, 2, scene);
        ui = gl.program(
            "uniform vec4 uScr;attribute vec2 aP;attribute vec2 aL;attribute vec4 aC;attribute vec4 aS;varying vec2 vL;varying vec4 vC;varying vec4 vS;"
            + "void main(){vL=aL;vC=aC;vS=aS;gl_Position=vec4(aP.x*uScr.x-1.0,1.0-aP.y*uScr.y,0.0,1.0);}", hi + SHAPE, flat);
        uiScreen = gl.uniform(ui, "uScr");
        uiTex = gl.uniform(ui, "uT");
        uiUnit = gl.uniform(ui, "uUnit");
        // The same shapes, lying on the sea floor or facing the camera.
        decal = gl.program(
            "uniform mat4 uVp;attribute vec3 aP;attribute vec2 aL;attribute vec4 aC;attribute vec4 aS;varying vec2 vL;varying vec4 vC;varying vec4 vS;"
            + "void main(){vL=aL;vC=aC;vS=aS;gl_Position=uVp*vec4(aP,1.0);}", hi + SHAPE, flat);
        decalVp = gl.uniform(decal, "uVp");
        decalUnit = gl.uniform(decal, "uUnit");
        // Round sprites facing the camera. Style 0 is a soft wash, 1 a bubble drawn with a fine brush, 2 a drop of ink.
        soft = gl.program(
            "uniform mat4 uVp;uniform vec4 uR;uniform vec4 uU;attribute vec3 aP;attribute vec4 aL;attribute vec4 aC;varying vec4 vL;varying vec4 vC;"
            + "void main(){vL=vec4(aL.xy,aL.w,fract(aL.z*37.0+aP.x*0.13));vC=aC;gl_Position=uVp*vec4(aP+(uR.xyz*aL.x+uU.xyz*aL.y)*aL.z,1.0);}",
            hi + "varying vec4 vL;varying vec4 vC;uniform sampler2D uBrush;void main(){float r=length(vL.xy);float a;"
            + "if(vL.z<0.5)a=smoothstep(1.0,0.1,r+(texture2D(uBrush,vL.xy*0.11+0.3).g-0.5)*0.7);"
            + "else if(vL.z<1.5){float g=atan(vL.y,vL.x);float w=0.09+0.07*sin(g+0.9);a=smoothstep(w,w-0.07,abs(r-0.84))+0.8*smoothstep(0.17,0.09,length(vL.xy-vec2(-0.32,0.36)));}"
            + "else{float e=0.80+(texture2D(uBrush,vL.xy/max(r,0.01)*0.12+0.6).g-0.5)*0.5;a=smoothstep(e,e-0.14,r);}gl_FragColor=vec4(vC.rgb,vC.a*min(a,1.0));}", new String[]{"aP", "aL", "aC"});
        softVp = gl.uniform(soft, "uVp");
        softRight = gl.uniform(soft, "uR");
        softUp = gl.uniform(soft, "uU");
        // The page behind the menus: paper, a wash hanging from the top, and brushed swell along the bottom.
        back = gl.program("attribute vec3 aP;varying vec2 vP;void main(){vP=aP.xy;gl_Position=vec4(aP.xy,0.999,1.0);}",
            hi + "varying vec2 vP;" + INK
            + "void main(){vec2 q=gl_FragCoord.xy*uPaper.w;float h=uMisc.z,y=h-q.y,t=uMisc.x;vec3 P=paper();float g=texture2D(uBrush,vec2(q.x*0.0011,q.y*0.0019)+0.2).g,g2=texture2D(uPap,vec2(q.x*0.0009,q.y*0.0022)).g;"
            + "float e=1.0-y/235.0+(g-0.5)*0.95;float w=smoothstep(0.0,0.10,e)*0.20+smoothstep(0.34,0.42,e)*0.24+smoothstep(0.66,0.76,e)*0.22+0.08*(smoothstep(0.0,0.05,e)-smoothstep(0.06,0.2,e));"
            + "vec3 o=mix(P,mix(P*uPig.rgb*1.15,uPig.rgb,0.35),w*uPig.a);float b=texture2D(uBrush,q*vec2(0.0028,0.0075)).r;"
            + "float l=texture2D(uPap,q*vec2(0.0021,0.0031)+vec2(t*0.0015,0.01*sin(t*0.2))).b;float amp=smoothstep(h*0.74,h*1.04,y+(g2-0.5)*150.0);"
            + "o=mix(o,mix(P,mix(uK.rgb,uPig.rgb,0.5),0.36),smoothstep(1.2-amp*0.52,1.25-amp*0.46,l+(b-0.5)*0.34));gl_FragColor=vec4(o,1.0);}", new String[]{"aP"});
        env(gl, 3, back);
        for (int p : new int[]{body, line, ground, scene, back, ui, decal, soft}) {
            gl.use(p);
            gl.sampler(gl.uniform(p, "uBrush"), 1);
            gl.sampler(gl.uniform(p, "uPap"), 2);
        }
    }

    private void env(Gl gl, int i, int p) {
        String[] n = {"uPaper", "uK", "uPig", "uSun", "uMisc"};
        for (int k = 0; k < 5; k++) env[i][k] = gl.uniform(p, n[k]);
    }

    /** Sends the paper and inks of a shore to a program in use (0 creatures, 1 ground, 2 scenery, 3 page). */
    public void page(Gl gl, int i, Look w, float point, float height, float time) {
        int[] e = env[i];
        rgb(gl, e[0], w.paper, 1, point);
        rgb(gl, e[1], w.ink, 1, w.night ? 1 : 0);
        rgb(gl, e[2], w.pigment, 1, w.wash);
        gl.set4(e[3], w.sx, w.sy, w.sz, 0);
        gl.set4(e[4], time, w.ripple, height, 0);
    }

    static void rgb(Gl gl, int loc, int c, float k, float a) {
        gl.set4(loc, (c >> 16 & 255) / 255f * k, (c >> 8 & 255) / 255f * k, (c & 255) / 255f * k, a);
    }
}
