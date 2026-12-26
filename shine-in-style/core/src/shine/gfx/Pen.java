package shine.gfx;

/** Draws stones: every stone keeps one shade, as it has one flat face, and gold ones flash when a light finds their angle. */
public final class Pen {
    private static final String VS =
        "attribute vec4 p,q,c,e;uniform vec4 bone[16];uniform vec4 cam,fig,fa,fb,wave,am,day;uniform vec4 act[12];uniform vec4 L[6],Lc[6];uniform vec4 lm,ex;" +
        "varying vec3 vA,vB,vC;varying vec4 vu;varying vec4 vm;varying vec2 vr;" +
        "float band(float d,float r){float x=d/r;if(x>=1.)return 0.;float k=1.-x;return (1.-smoothstep(.74,1.,x))*(.20+.80*k*k);}" +
        "void main(){float mg=p.w+.5,grp=floor(mg/16.),mat=floor(mg-grp*16.);float f=grp<.5?fa.x:grp<1.5?fa.y:grp<2.5?fa.z:grp<3.5?fa.w:grp<4.5?fb.x:fb.y;" +
        "vec2 pos=p.xy,o=q.xy;vec3 col=c.rgb;float al=c.a,z=0.;vec2 tilt=e.zw;float s=1.;" +
        "if(ex.x>.5){float bk=q.z+.5,b2=floor(bk/16.),b1=floor(bk-b2*16.);vec4 A=bone[int(b1)],B=bone[int(b2)];vec4 M=mix(A,B,q.w);M.xy=normalize(M.xy);" +
        "vec2 pa=vec2(A.x*pos.x-A.y*pos.y,A.y*pos.x+A.x*pos.y)+A.zw,pb=vec2(B.x*pos.x-B.y*pos.y,B.y*pos.x+B.x*pos.y)+B.zw;pos=mix(pa,pb,q.w);" +
        "o=vec2(M.x*o.x-M.y*o.y,M.y*o.x+M.x*o.y);" +
        "if(mat<4.5){float t=clamp((f-p.z)*10.,0.,1.);s=t<=0.?0.:.35+.65*t;pos+=(1.-t)*(1.-t)*vec2(sin(p.z*90.)*1.6,.9+cos(p.z*70.)*1.2);}else if(f>=1.09)s=0.;" +
        "pos=vec2(pos.x*fig.w,pos.y);o.x*=fig.w;pos.x*=ex.w;o.x*=ex.w;pos=fig.xy+pos*fig.z;o*=fig.z;z=.25;}" +
        "else if(mat<7.5){if(lm.w>.5){float k=clamp((lm.z-pos.y+fract(sin(dot(p.xy,vec2(12.9,78.2)))*43.7)*1.6)*.8,0.,1.);if(mat<6.5){pos.y-=k*k*2.4;pos.x+=k*k*sin(p.x*40.);tilt+=k*8.;s*=1.-k;}else col*=1.-k;}for(int i=0;i<12;i++){vec2 d=pos-act[i].xy;float r=act[i].z;if(r<=0.)continue;d.y*=.62;float l=length(d);if(l<r*2.2&&l>.001){float k=1.-l/(r*2.2);k*=k*act[i].w;vec2 n=d/l;pos+=n*k*.07*min(1.,l/r);tilt+=n*k*2.6;float g=n.x*.35*k;o=vec2(o.x-g*o.y,o.y+g*o.x);}}}" +
        "if(mat<3.5){float wd=length(pos-wave.xy)-wave.z,wk=max(0.,1.-abs(wd)*1.2)*wave.w;tilt+=normalize(pos-wave.xy+.001)*wk*5.;s*=1.+.25*wk;}" +
        "float gold=mat>.5&&mat<2.5?1.:0.;vec3 n=normalize(vec3(tilt*(gold>.5?.17:.06),1.));vec3 base=col*(gold>.5?.62:1.);" +
        "vA=vB=vec3(0.);float dn=wave.w>0.||day.w>0.?step(length(pos-wave.xy),wave.z)*day.w:0.;vec3 amb=mix(am.rgb,day.rgb,dn);vC=base*amb*(mat>4.5&&mat<6.5?1.9:1.);" +
        "if(gold>.5)vC+=col*amb*1.5*pow(max(0.,dot(n,normalize(vec3(.05+.2*sin(am.w*.21+pos.x*.3),.25+.1*cos(am.w*.17+pos.y*.2),1.)))),90.);" +
        "for(int i=0;i<6;i++){if(L[i].w<=0.)continue;vec3 D=vec3(L[i].xy-pos,1.5-z);float d=length(D.xy);float k=band(d,L[i].w);if(k<=0.)continue;vec3 u=normalize(D);" +
        "float df=.35+.65*max(0.,dot(n,u));vec3 hh=normalize(u+vec3(0.,.12,1.));float sp=pow(max(0.,dot(n,hh)),gold>.5?70.:160.);" +
        "vec3 r=(base*df*k*1.25+mix(vec3(.10),col*2.6+.05,gold)*sp*(k*.75+.25*sqrt(k)))*Lc[i].rgb;if(i==0)vA+=r;else if(i==1)vB+=r;else if(Lc[i].w>.5)vC+=r;else vC+=r;}" +
        "if(mat>3.5&&mat<4.5){vA=vB=vec3(0.);vC=col*(1.4+.5*sin(am.w*9.+p.x*40.+p.y*23.));}" +
        "if(mat>7.5){vA=vB=vec3(0.);vC=col;}" +
        "if(ex.y>.5&&mat<7.5&&mat!=4.){vA=vB=vec3(0.);vC=base*ex.z+(gold>.5?col*2.2*pow(max(0.,dot(n,normalize(vec3(sin(am.w*.5+pos.x*.8)*.25,.2,1.)))),60.)*ex.z:vec3(0.));}" +
        "vm=vec4(mat,al,p.x,p.y);vu=vec4(e.xy,q.w,mat);vr=pos*lm.xy;" +
        "vec2 w=pos+o*s;gl_Position=vec4((w-cam.xy)*cam.zw,0.,1.);}";
    private static final String FS =
        "\n#ifdef GL_FRAGMENT_PRECISION_HIGH\nprecision highp float;\n#else\nprecision mediump float;\n#endif\nvarying vec3 vA,vB,vC;varying vec4 vu;varying vec4 vm;varying vec2 vr;uniform sampler2D map;uniform vec4 fx;" +
        "void main(){vec4 m=texture2D(map,vr);vec3 c=vA*m.r+vB*m.g+vC;float a=vm.y;float t=vm.x;" +
        "if(t<4.5){float e=max(abs(vu.x),abs(vu.y));c*=1.-.42*smoothstep(.62,1.,e);c*=.96+.05*sin(vu.x*5.+vm.z*3.)*sin(vu.y*6.+vm.w*2.);}" +
        "else if(t<5.5){float n=sin(vm.z*31.+sin(vm.w*17.)*2.)*sin(vm.w*23.+sin(vm.z*13.)*2.);c*=.93+.09*n;}" +
        "else if(t<6.5){a*=1.-smoothstep(.6,1.,abs(vu.y))*.6;}" +
        "else if(t>7.5){float r=length(vu.xy);if(t<8.5)a*=1.-smoothstep(.35,1.,r);else{float g=max(0.,1.-r);a*=g*g;}}" +
        "c*=fx.x;c=1.-exp(-c*1.55);c=mix(vec3(dot(c,vec3(.3,.5,.2))),c,fx.y);gl_FragColor=vec4(pow(max(c,0.),vec3(.4545)),a*fx.z);}";

    public final Gl gl; private final int prog; private final int[] u; private final int quads; private int dyn = -1, white;
    private static final String[] U = {"bone", "cam", "fig", "fa", "fb", "wave", "am", "day", "act", "L", "Lc", "lm", "ex", "map", "fx"};
    private static final int BONE = 0, CAM = 1, FIG = 2, FA = 3, FB = 4, WAVE = 5, AM = 6, DAY = 7, ACT = 8, LI = 9, LC = 10, LM = 11, EX = 12, MAP = 13, FX = 14;
    /** The view: middle, and half its size in units. */
    public float cx, cy, hw, hh;
    /** The dark that eats the floor from below, below -100 when there is none. */
    public float dark = -999;
    public final float[] act = new float[48], li = new float[24], lc = new float[24];
    public float time;
    public int drawn;

    public Pen(Gl gl) {
        this.gl = gl; prog = gl.program(VS, FS, new String[]{"p", "q", "c", "e"}); u = new int[U.length]; for (int i = 0; i < u.length; i++) u[i] = gl.uniform(prog, U[i]);
        short[] s = new short[Mesh.PIECE * 6]; for (int i = 0; i < Mesh.PIECE; i++) { int o = i * 6, v = i * 4; s[o] = (short) v; s[o + 1] = (short) (v + 1); s[o + 2] = (short) (v + 2); s[o + 3] = (short) v; s[o + 4] = (short) (v + 2); s[o + 5] = (short) (v + 3); }
        quads = gl.places(s, s.length, false); byte[] w = new byte[16]; java.util.Arrays.fill(w, (byte) 255); white = gl.texture(2, 2, w, false);
    }
    public void begin(float r, float g, float b) {
        gl.clear(r, g, b); gl.depth(false, false); gl.cull(false); gl.stencil(Gl.STENCIL_OFF); gl.blend(Gl.BLEND_ALPHA); gl.use(prog); gl.sampler(u[MAP], 0); drawn = 0;
        java.util.Arrays.fill(li, 0); java.util.Arrays.fill(lc, 0); java.util.Arrays.fill(act, 0); look(1, 1, 1); wave(0, 0, 0, 0); day(0, 0, 0, 0); plain(0);
    }
    public void view(float x, float y, float halfW, float halfH) { cx = x; cy = y; hw = halfW; hh = halfH; gl.set4(u[CAM], x, y, 1 / halfW, 1 / halfH); }
    public void ambient(float r, float g, float b) { gl.set4(u[AM], r, g, b, time); }
    /** Colours of the room once its light is back; how strongly it shows inside the wave. */
    public void day(float r, float g, float b, float k) { gl.set4(u[DAY], r, g, b, k); }
    public void wave(float x, float y, float r, float k) { gl.set4(u[WAVE], x, y, r, k); }
    /** Brightness, fullness of colour, and how solid everything is. */
    public void look(float bright, float full, float solid) { gl.set4(u[FX], bright, full, solid, 0); }
    /** Above 0: evenly lit, for signs and pages. */
    private float even; public void plain(float k) { even = k; }
    public void light(int i, float x, float y, float r, float cr, float cg, float cb) { li[i * 4] = x; li[i * 4 + 1] = y; li[i * 4 + 2] = 0; li[i * 4 + 3] = r; lc[i * 4] = cr; lc[i * 4 + 1] = cg; lc[i * 4 + 2] = cb; lc[i * 4 + 3] = i > 1 ? 1 : 0; }
    /** Narrower than it is, for curtains. */
    float squeeze = 1;
    public void lights() { gl.set4v(u[LI], 6, li); gl.set4v(u[LC], 6, lc); }
    public void actors() { gl.set4v(u[ACT], 12, act); }
    public void map(Light l) {
        float e = dark > -100 ? 1 : 0; if (l == null) { gl.bindTexture(0, white); gl.set4(u[LM], 0, 0, dark, e); return; }
        l.tex = gl.live(l.tex, l.tw, l.th, l.px); gl.bindTexture(0, l.tex); gl.set4(u[LM], (float) Light.S / l.tw, (float) Light.S / l.th, dark, e);
    }
    public void drop(Light l) { if (l != null && l.tex >= 0) { gl.freeTexture(l.tex); l.tex = -1; } }
    private void ex(boolean fig) { gl.set4(u[EX], fig ? 1 : 0, even > 0 ? 1 : 0, even, squeeze); }

    /** Floor and walls. */
    public void ground(Mesh m) {
        if (m.buf == null) m.upload(gl); ex(false);
        for (int i = 0; i < m.buf.length; i++) { if (m.lo[i] > cy + hh + 0.5f || m.hi[i] < cy - hh - 0.5f) continue; gl.bind(m.buf[i], Mesh.SIZES); gl.drawPlaces(quads, m.cnt[i] * 6); drawn += m.cnt[i]; }
    }
    /** Somebody or something on bones. fill: how much of each group of stones is there. */
    public void figure(Mesh m, float[] bones, float x, float y, float s, boolean flip, float[] fill) {
        if (m.buf == null) m.upload(gl); ex(true); gl.set4v(u[BONE], 16, bones); gl.set4(u[FIG], x, y, s, flip ? -1 : 1);
        gl.set4(u[FA], fill[0], fill[1], fill[2], fill[3]); gl.set4(u[FB], fill[4], fill[5], 0, 0);
        for (int i = 0; i < m.buf.length; i++) { gl.bind(m.buf[i], Mesh.SIZES); gl.drawPlaces(quads, m.cnt[i] * 6); drawn += m.cnt[i]; }
    }
    /** Stones that change every frame. */
    public void loose(Mesh m) {
        if (m.n == 0) return; ex(false); int at = 0;
        while (at < m.n) { int c = Math.min(Mesh.PIECE, m.n - at); float[] p = at == 0 ? m.d : java.util.Arrays.copyOfRange(m.d, at * Mesh.V, (at + c) * Mesh.V); if (dyn < 0) dyn = gl.buffer(p, c * Mesh.V, true); else gl.update(dyn, p, c * Mesh.V); gl.bind(dyn, Mesh.SIZES); gl.drawPlaces(quads, c * 6); at += c; }
        drawn += m.n;
    }
}
