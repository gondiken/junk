package wax.gfx;

/**
 * The dye bath. The game is drawn as amounts of three dyes and, beside them, as numbered areas; the last step waxes the
 * borders between areas, lets dye gather along the wax and lights the cloth through it.
 */
public final class Cloth {
    private static final String HEAD = "#version 300 es\nprecision highp float;\nprecision highp sampler2DArray;\n";
    private static final String OUT = "layout(location=0) out vec4 dye;\nlayout(location=1) out vec4 area;\n";
    /** Reads one of the 24 patterns: 1 wax, 0.5 second dye, 0 ground. */
    private static final String PATTERN = "uniform sampler2DArray patterns;\n"
        + "float pat(float n, vec2 uv){ float l=floor(n/4.0); vec4 t=texture(patterns,vec3(uv,l)); float c=n-l*4.0; return c<0.5?t.r:c<1.5?t.g:c<2.5?t.b:t.a; }\n";

    /** Solid things: hulls, sails, people, islands, and the cloths of the menus. */
    private static final String INK_V = HEAD + "in vec3 aPos; in vec3 aNrm; in vec2 aUv; in vec4 aA; in vec4 aB;\nuniform mat4 view;\n"
        + "out vec3 vN; out vec2 vUv; out vec4 vA; flat out vec4 vB; out vec3 vP;\n"
        + "void main(){ gl_Position=view*vec4(aPos,1.0); vN=aNrm; vUv=aUv; vA=aA; vB=aB; vP=aPos; }\n";
    private static final String INK_F = HEAD + OUT + PATTERN + "uniform sampler2D cloth; uniform vec4 lamp;\n"
        + "in vec3 vN; in vec2 vUv; in vec4 vA; flat in vec4 vB; in vec3 vP;\n"
        + "void main(){\n"
        + " vec3 d=vA.rgb; float wax=0.0; float n=floor(vA.a+0.5);\n"
        + " vec4 c=texture(cloth,vUv*0.29+vB.a*0.0137); vec4 f=texture(cloth,vUv*0.83);\n"
        + " if(n>=0.0){ float m=pat(n,vUv); d=mix(d,vB.rgb,smoothstep(0.18,0.40,m)); wax=smoothstep(0.60,0.84,m); d*=1.0-0.95*wax; }\n"
        + " float l=lamp.w;\n"
        + " if(l>0.0){ vec3 N=normalize(vN); if(!gl_FrontFacing) N=-N; float s=dot(N,lamp.xyz)+(c.g-0.5)*0.5;\n"
        // Light is laid on in dips: each turn away from the lamp gets one more bath.
        + "  float w1=fwidth(s)+0.03; float dips=1.0-smoothstep(0.42-w1,0.42+w1,s)+0.8*(1.0-smoothstep(0.02-w1,0.02+w1,s));\n"
        + "  d*=1.0+0.34*dips*l; d+=vec3(0.05,0.03,0.01)*dips*l; }\n"
        + " d*=0.80+0.40*c.g;\n"
        + " d+=vec3(0.50,0.20,0.05)*c.r*(0.16+0.55*wax);\n"
        + " d*=0.90+0.20*f.a;\n"
        + " dye=vec4(d,1.0); area=vec4(vB.a/255.0,1.0,0.0,1.0);\n"
        + "}\n";

    /** Shadows and other plain tints: the same corners, only a tint. */
    private static final String TINT_F = HEAD + OUT + "uniform vec4 tint;\nvoid main(){ dye=tint; area=vec4(0.0); }\n";

    /** Things painted flat: strokes, wakes, dotted lines, signs and letters. */
    private static final String PAINT_V = HEAD + "in vec3 aPos; in vec2 aUv; in vec4 aDye; in vec3 aKind;\nuniform mat4 view;\n"
        + "out vec2 vUv; out vec4 vD; flat out vec3 vK;\nvoid main(){ gl_Position=view*vec4(aPos,1.0); vUv=aUv; vD=aDye; vK=aKind; }\n";
    private static final String PAINT_F = HEAD + OUT + "uniform sampler2D stamps; uniform sampler2D cloth; in vec2 vUv; in vec4 vD; flat in vec3 vK;\n"
        + "void main(){\n float a=vD.a, k=vK.x; vec3 d=vD.rgb; float mark=0.0;\n"
        // 0: a wax stroke, a drop with a long tail; uv runs from tail 0 to head 1, and -1..1 across.
        + " if(k<0.5){ float w=0.16+0.84*smoothstep(0.0,0.86,vUv.x); w*=vUv.x>0.86?sqrt(max(0.0,1.0-pow((vUv.x-0.86)/0.14,2.0))):1.0;"
        + " float e=(w-abs(vUv.y)); a*=smoothstep(0.0,fwidth(vUv.y)*1.4,e)*smoothstep(0.0,0.25,vUv.x+0.05); }\n"
        // 1: a soft-edged band; 2: a row of dots; 3: a disc; 4: a ring.
        + " else if(k<1.5){ a*=smoothstep(0.0,vK.y+fwidth(vUv.y)*1.5,1.0-abs(vUv.y)); }\n"
        + " else if(k<2.5){ vec2 p=vec2((fract(vUv.x)-0.5)*2.0*vK.y,vUv.y); float r=length(p); a*=smoothstep(0.0,fwidth(r)*1.5+0.02,0.92-r); }\n"
        + " else if(k<3.5){ float r=length(vUv); a*=smoothstep(0.0,fwidth(r)*1.5+vK.y,1.0-r); }\n"
        + " else if(k<4.5){ float r=length(vUv); float f=fwidth(r)*1.5; a*=smoothstep(0.0,f,1.0-r)*smoothstep(0.0,f,r-vK.y); }\n"
        // 10: a letter or sign from the atlas with its inner lines left in wax; vK.z numbers its area, 0 for none.
        + " else { vec4 t=texture(stamps,vUv); float f=max(fwidth(t.r),0.004); a*=smoothstep(0.5-f*0.7,0.5+f*0.7,t.r+vK.y);"
        + "  float g=max(fwidth(t.g),0.004); d*=1.0-0.93*smoothstep(0.5-g*0.7,0.5+g*0.7,t.g); mark=step(0.5,t.r+vK.y); }\n"
        + " vec4 c=texture(cloth,gl_FragCoord.xy/700.0); d*=0.84+0.32*c.g; d+=vec3(0.35,0.12,0.03)*c.r*0.5;\n"
        + " if(a<0.003) discard;\n"
        + " dye=vec4(d,a); area=vec4(vK.z/255.0,1.0,0.0,vK.z>0.5?mark:0.0);\n}\n";

    /** The sea: every corner of a grid knows the wind there, and the wind is dyed in dips like a clouded cloth. */
    private static final String SEA_V = HEAD + "in vec2 aPos;\nuniform mat4 view; uniform vec4 at; uniform vec4 gustA[8]; uniform vec4 gustB[8]; uniform vec4 leeA[12]; uniform vec4 leeB[12];\n"
        + "uniform vec4 swell; uniform vec4 tide;\nout vec2 w; out float s; out float wave; out float flow;\n"
        + "void main(){\n w=at.xy+aPos*at.zw; float g=1.0;\n"
        + " for(int i=0;i<8;i++){ if(gustB[i].x==0.0) continue; vec2 d=(w-gustA[i].xy)/gustA[i].zw; float r=dot(d,d); if(r<1.0) g+=gustB[i].x*(1.0-r*r); }\n"
        + " float keep=1.0;\n"
        + " for(int i=0;i<12;i++){ if(leeB[i].w<=0.0) continue; vec2 d=w-leeA[i].xy; float a=dot(d,leeA[i].zw); if(a<-1.0||a>leeB[i].x) continue;"
        + " float q=(d.x*leeA[i].w-d.y*leeA[i].z)/(leeB[i].y+leeB[i].z*a); keep*=1.0-leeB[i].w*exp(-q*q)*(1.0-a/leeB[i].x)*clamp((a+1.0)*0.5,0.0,1.0); }\n"
        + " s=clamp(g,0.25,1.65)*keep; wave=(w.y+0.18*w.x+swell.z)*swell.y;\n"
        + " flow=abs(w.x-tide.y)/tide.z; float z=swell.x*sin(wave);\n"
        + " gl_Position=view*vec4(w,z,1.0); }\n";
    private static final String SEA_F = HEAD + OUT + PATTERN + "uniform sampler2D cloth; uniform vec4 swell; uniform vec4 tide; uniform vec4 hem; uniform vec4 mood;\n"
        + "in vec2 w; in float s; in float wave; in float flow;\n"
        + "void main(){\n vec4 c=texture(cloth,w/19.0), q=texture(cloth,w/2.6);\n"
        // Four readings a little apart: one alone moves in steps that show as a comb along the wax lines.
        + " vec2 at4=w/85.0+0.3; float o4=0.011; vec4 b=0.25*(textureLod(cloth,at4+vec2(o4,o4*0.4),3.2)+textureLod(cloth,at4+vec2(-o4*0.4,o4),3.2)+textureLod(cloth,at4+vec2(-o4,-o4*0.4),3.2)+textureLod(cloth,at4+vec2(o4*0.4,-o4),3.2));\n"
        // Billows bend the borders of a gust into the lobes of a cloud.
        + " float k=(s+(b.b-0.34)*0.17*smoothstep(0.02,0.12,abs(s-1.0))-0.28)/0.16;\n"
        + " if(k>5.0) k=5.0+(k-5.0)*1.5;\n float band=floor(k), px=abs(fract(k-0.5)-0.5)/max(fwidth(k),mood.y);\n"
        + " float dip=band<5.5?clamp(0.13+0.105*band,0.10,1.0):min(0.655+(band-5.0)*0.13,1.35);\n"
        + " float line=(1.0-smoothstep(mood.x*0.8,mood.x*0.8+1.2,px))*smoothstep(0.03,0.09,abs(s-1.0));\n"
        + " float gust=smoothstep(4.9,5.0,k), calm=1.0-smoothstep(3.0,3.9,k);\n"
        + " line*=0.26+0.52*gust*(1.0-0.62*smoothstep(5.4,5.6,k));\n"
        + " float d=dip;\n"
        // A gust is worked with fine dots, a lee shows the bare, crackled cloth.
        + " float dots=pat(0.0,w/7.0); d*=1.0-0.62*dots*gust;\n"
        + " d+=c.r*(0.05+0.28*calm);\n"
        + " vec3 e=vec3(d,0.0,0.0);\n"
        + " if(tide.x!=0.0){ float in1=1.0-smoothstep(0.93,0.95,flow+(b.b-0.4)*0.10); float m=pat(9.0,vec2(w.x,w.y-tide.w)/13.0*vec2(1.0,-sign(tide.x)));\n"
        + "  float rim=1.0-smoothstep(0.0,0.02,abs(flow+(b.b-0.4)*0.10-0.94)); e.g+=in1*0.22; e.r*=1.0-in1*(1.0-0.8*gust)*(0.40*smoothstep(0.6,0.8,m)-0.10*(1.0-smoothstep(0.1,0.3,m))); line=max(line,rim*0.8); }\n"
        + " if(swell.x>0.0){ float z=sin(wave), h=cos(wave); e.r*=1.0-0.17*z; float cr=(1.0-smoothstep(0.03,0.09,abs(sin(wave*0.5-0.785+(b.b-0.4)*0.5))))*step(0.0,z); line=max(line,cr*0.75*smoothstep(0.30,0.55,b.g+0.12*sin(w.x*0.7))); }\n"
        + " e*=1.0-0.90*line;\n"
        + " e*=0.84+0.32*c.g; e*=0.92+0.16*q.a;\n"
        // Past the hem: a waxed cord, a row of spears, then the cloth as it was before the first bath.
        + " vec2 o=vec2(abs(w.x)-hem.x, abs(w.y-hem.y)-hem.z); float out1=max(o.x,o.y), run=o.x>o.y?w.y:w.x;\n"
        + " if(out1>0.0){ vec3 h=vec3(0.95,0.25,0.10);\n"
        + "  if(out1<0.35) h=vec3(0.03); else if(out1<0.8) h=vec3(0.1,0.55,0.75); else if(out1<1.1) h=vec3(0.03);\n"
        + "  else if(out1<8.1){ float m=pat(4.0,vec2(run/11.0,(out1-1.1)/7.0)); h=mix(vec3(0.05,0.12,0.08),vec3(0.10,0.82,0.78),smoothstep(0.18,0.40,m)); h=mix(h,vec3(0.05,0.30,0.75),smoothstep(0.60,0.84,m)); }\n"
        + "  else if(out1<8.5) h=vec3(0.10,0.80,0.80); else { float m=pat(5.0,w/9.0); h=vec3(0.06,0.12,0.08)+vec3(0.12,0.12,0.04)*smoothstep(0.6,0.8,m); }\n"
        + "  h+=vec3(0.4,0.15,0.0)*c.r*0.7; e=h*(0.84+0.32*c.g)*(0.92+0.16*q.a); }\n"
        + " dye=vec4(e,1.0); area=vec4(0.0,0.0,0.0,1.0);\n}\n";

    private static final String LAST_V = HEAD + "in vec2 aPos; out vec2 uv;\nvoid main(){ uv=aPos*0.5+0.5; gl_Position=vec4(aPos,0.0,1.0); }\n";
    private static final String LAST_F = HEAD + "uniform sampler2D dyes; uniform sampler2D areas; uniform sampler2D cloth; uniform vec4 px; uniform vec4 bath[4]; in vec2 uv; out vec4 color;\n"
        + "const vec2 R[8]=vec2[8](vec2(1.0,0.0),vec2(0.707,0.707),vec2(0.0,1.0),vec2(-0.707,0.707),vec2(-1.0,0.0),vec2(-0.707,-0.707),vec2(0.0,-1.0),vec2(0.707,-0.707));\n"
        + "void main(){\n vec3 d=texture(dyes,uv).rgb; vec4 a=texture(areas,uv);\n"
        // The canting's line is never quite even.
        + " vec4 c=texture(cloth,gl_FragCoord.xy*px.w/620.0); float wob=0.72+0.56*c.g+0.3*(c.b-0.4);\n"
        + " vec2 r=px.xy*px.z*wob; float n=0.0, m=0.0;\n"
        + " for(int i=0;i<8;i++){ float x=texture(areas,uv+R[i]*r).r, y=texture(areas,uv+R[i]*r*0.5).r, z=texture(areas,uv+R[i]*r*2.3).r;\n"
        + "  n+=step(0.002,abs(x-a.r))+step(0.002,abs(y-a.r)); m+=step(0.002,abs(z-a.r)); }\n"
        + " float line=smoothstep(0.06,0.44,n/16.0), pool=smoothstep(0.05,0.5,m/8.0)*(1.0-line);\n"
        + " d*=1.0-0.94*line; d*=1.0+0.34*pool;\n"
        + " d+=vec3(0.30,0.10,0.03)*c.r*line*0.6;\n"
        + " d=max(d,0.0);\n"
        + " vec3 l=bath[3].rgb*pow(bath[0].rgb,vec3(d.r))*pow(bath[1].rgb,vec3(d.g))*pow(bath[2].rgb,vec3(d.b));\n"
        + " color=vec4(l,1.0);\n}\n";

    public static final class Shader {
        final int id;
        private final Gl g;
        private final java.util.HashMap<String, Integer> at = new java.util.HashMap<String, Integer>();

        Shader(Gl g, String v, String f, String... attributes) {
            this.g = g;
            id = g.program(v, f, attributes);
        }

        int at(String n) {
            Integer i = at.get(n);
            if (i == null) at.put(n, i = g.uniform(id, n));
            return i;
        }
    }

    final Gl g;
    final Shader ink, tint, paint, sea, last;
    private final int patterns, cloth, stamps, quad;
    private int[] target;
    private int w, h;
    private static final int[] ONE = {2};

    /** Light coming through each dye at full strength, and the bare cloth. */
    private final float[] bath = new float[16];

    public Cloth(Gl g) {
        this.g = g;
        ink = new Shader(g, INK_V, INK_F, "aPos", "aNrm", "aUv", "aA", "aB");
        tint = new Shader(g, INK_V, TINT_F, "aPos", "aNrm", "aUv", "aA", "aB");
        paint = new Shader(g, PAINT_V, PAINT_F, "aPos", "aUv", "aDye", "aKind");
        sea = new Shader(g, SEA_V, SEA_F, "aPos");
        last = new Shader(g, LAST_V, LAST_F, "aPos");
        int[] s = new int[3];
        byte[] b = Assets.tile("patterns.bin", s);
        patterns = g.texture(s[0], s[1], s[2], b, true, true);
        b = Assets.tile("cloth.bin", s);
        cloth = g.texture(s[0], s[1], 1, b, true, true);
        b = Assets.tile("stamps.bin", s);
        stamps = g.texture(s[0], s[1], 1, b, false, true);
        quad = g.buffer(new float[]{-1, -1, 1, -1, -1, 1, 1, 1}, 8, false);
        dyes(0);
    }

    /** Seas have their own first dye; gold and red stay what they are, so a boat is known everywhere. */
    private static final float[][] SEAS = {
        {0.075f, 0.170f, 0.400f}, {0.060f, 0.270f, 0.270f}, {0.215f, 0.135f, 0.330f}, {0.200f, 0.215f, 0.110f}, {0.100f, 0.205f, 0.285f}, {0.045f, 0.100f, 0.235f}};
    private static final float[][] CLOTHS = {{0.965f, 0.915f, 0.800f}, {0.960f, 0.925f, 0.790f}, {0.975f, 0.905f, 0.820f}, {0.965f, 0.915f, 0.760f}, {0.965f, 0.900f, 0.820f}, {0.950f, 0.925f, 0.850f}};

    public void dyes(int s) { mix(s, s, 0); }

    public void mix(int s, int t, float k) {
        for (int i = 0; i < 3; i++) {
            bath[i] = SEAS[s][i] + (SEAS[t][i] - SEAS[s][i]) * k;
            bath[12 + i] = CLOTHS[s][i] + (CLOTHS[t][i] - CLOTHS[s][i]) * k;
        }
        bath[4] = 0.86f;
        bath[5] = 0.56f;
        bath[6] = 0.130f;
        bath[8] = 0.70f;
        bath[9] = 0.115f;
        bath[10] = 0.095f;
    }

    public void size(int w, int h) {
        if (target != null && this.w == w && this.h == h) return;
        if (target != null) g.dropTarget(target);
        this.w = w;
        this.h = h;
        target = g.target(w, h);
    }

    public void begin() {
        g.into(target);
        g.viewport(w, h);
        g.clear(0, 0, 0);
        g.bindTexture(0, cloth, false);
        g.bindTexture(1, patterns, true);
        g.bindTexture(2, stamps, false);
    }

    void use(Shader s, float[] view) {
        g.use(s.id);
        g.setMatrix(s.at("view"), view);
        if (s != tint) g.sampler(s.at("cloth"), 0);
        if (s == ink || s == sea) g.sampler(s.at("patterns"), 1);
        if (s == paint) g.sampler(s.at("stamps"), 2);
    }

    /** Waxes, dyes and shows the picture. line is the width of the wax lines in thousandths of the screen's width. */
    public void show(float line) {
        g.into(null);
        g.viewport(w, h);
        g.depth(false, false);
        g.blend(Gl.OFF);
        g.cull(false);
        g.use(last.id);
        g.bindTexture(3, target[1], false);
        g.bindTexture(4, target[2], false);
        g.sampler(last.at("dyes"), 3);
        g.sampler(last.at("areas"), 4);
        g.sampler(last.at("cloth"), 0);
        g.set4(last.at("px"), 1f / w, 1f / h, line * w / 1000f, 1080f / w);
        g.set4v(last.at("bath"), 4, bath);
        g.bind(quad, 0, ONE, false);
        g.unbind(1);
        g.strip(0, 4);
        g.bindTexture(3, 0, false);
        g.bindTexture(4, 0, false);
    }
}
