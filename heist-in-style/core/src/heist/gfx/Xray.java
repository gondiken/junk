package heist.gfx;

/** Lights a film through everything at once: first how much stuff the rays meet is added up, then the film is developed into colours. Nothing hides anything. */
public final class Xray {
    /** How strongly each stuff holds back red, green and blue, for every metre of it. */
    static final float[] MU = new float[64];
    private static void mu(int m, double r, double g, double b) { MU[m * 4] = (float) r; MU[m * 4 + 1] = (float) g; MU[m * 4 + 2] = (float) b; }
    static {
        mu(Thing.FLESH, .33, 1.75, 4.6); mu(Thing.BONE, 5.6, 17, 31); mu(Thing.TOOTH, 9, 20, 30); mu(Thing.ORGAN, .1, .5, 1.1); mu(Thing.HEART, 1.6, 7, 9); mu(Thing.GUT, 1.0, 3.6, 7); mu(Thing.BLADDER, 5, 1.6, 7); mu(Thing.BRAIN, .8, 2.6, 4);
        mu(Thing.METAL, 24, 12, 3.2); mu(Thing.PLASTIC, 11, 2.6, 9.5); mu(Thing.GLASS, 9, 2.2, 7); mu(Thing.DENSE, 38, 34, 22); mu(Thing.WALL, .42, .36, .30); mu(Thing.WOOD, .25, 1.35, 3.6); mu(Thing.FOOD, 4, 5, 11); mu(Thing.PAPER, .6, 1.0, 1.9);
    }
    private static final String HEAD = "#version 300 es\nprecision highp float;\n";
    private static final String STUFF = HEAD + "in vec3 n;in vec3 m;in vec2 h;out vec4 o;void main(){float c=abs(normalize(n).z);o=vec4(m*(h.x*c+h.y/max(c,.09))*.25,1.);}";
    private static final String THING = HEAD + "in vec3 p;in vec3 q;in vec3 s;uniform vec4 cam[3],to[3],mu[16],tone;out vec3 n;out vec3 m;out vec2 h;"
        + "void main(){vec4 a=vec4(p,1.);vec4 w=vec4(dot(to[0],a),dot(to[1],a),dot(to[2],a),1.);vec3 d=vec3(dot(to[0].xyz,q),dot(to[1].xyz,q),dot(to[2].xyz,q));gl_Position=vec4(dot(cam[0],w),dot(cam[1],w),0.,1.);n=vec3(dot(cam[0].xyz,d)*tone.z,dot(cam[1].xyz,d)*tone.w,dot(cam[2].xyz,d));m=mu[int(s.x+.5)].rgb*tone.x;h=s.yz*vec2(tone.y,1.);}";
    private static final String BODY = HEAD + "in vec3 p;in vec3 q;in vec2 s;in vec3 b;uniform vec4 cam[3],bone[63],mu[16],tone,put,fat,skip;out vec3 n;out vec3 m;out vec2 h;"
        + "vec3 go(int i,vec4 a){i*=3;return vec3(dot(bone[i],a),dot(bone[i+1],a),dot(bone[i+2],a));}"
        + "void main(){int k=int(s.x+.5);float f=k==0?1.:0.;float by=f*fat.x*exp(-pow((p.y-fat.y)/.15,2.))*step(abs(p.x),.19)*smoothstep(-.05,.06,p.z);vec3 e=p+q*f*fat.z+vec3(0,0,by);"
        + "vec4 a=vec4(e,1.),c=vec4(q,0.);int i=int(b.x+.5),j=int(b.y+.5);vec3 w=mix(go(j,a),go(i,a),b.z),d=mix(go(j,c),go(i,c),b.z);w=w*put.w+put.xyz;vec4 g=vec4(w,1.);"
        + "gl_Position=vec4(dot(cam[0],g),dot(cam[1],g),0.,1.);n=vec3(dot(cam[0].xyz,d)*tone.z,dot(cam[1].xyz,d)*tone.w,dot(cam[2].xyz,d));m=mu[k].rgb*tone.x;float z=s.y+by*.5+f*fat.z;if(k>=3)z*=(k==4?skip.x:k==5?skip.y:k==6?skip.z:1.);h=vec2(z*put.w,0.);}";
    private static final String FILL = HEAD + "in vec2 p;out vec2 u;void main(){u=p*.5+.5;gl_Position=vec4(p,0.,1.);}";
    private static final String SHOW = HEAD + "in vec2 u;uniform sampler2D film;uniform vec4 px,look;out vec4 o;"
        + "vec3 f(vec2 d){vec3 t=texture(film,u+d).rgb*4.;return exp(-2.6*(1.-exp(-t/2.6)));}"
        + "float r(vec2 q){return fract(sin(dot(floor(q),vec2(12.9898,78.233))+look.x)*43758.5453);}"
        + "void main(){vec3 a=f(vec2(0));vec2 d=px.xy*px.z;vec3 g=(f(vec2(d.x,d.y))+f(vec2(-d.x,d.y))+f(vec2(d.x,-d.y))+f(-d)+a)*.2;a=clamp(a+(a-g)*.8,0.,1.);"
        + "vec2 c=u*2.-1.;vec3 b=vec3(.965,.985,.975)*(1.-.10*clamp(dot(c,c)*.5,0.,1.));a*=b;"
        + "a+=(r(gl_FragCoord.xy/px.w)-.5)*.022;a=mix(a,vec3(dot(a,vec3(.3,.6,.1)))*vec3(.62,.66,.72),look.y);o=vec4(a*look.z,1.);}";

    private final Gl gl; private final int thing, body, show, quad;
    private final int tCam, tTo, tMu, tTone, bCam, bBone, bMu, bTone, bPut, bFat, bSkip, sFilm, sPx, sLook;
    private int[] film; private int w, h, fw, fh; private float grain;
    /** Screen pixels for a metre, where the middle of the picture looks, and how it is turned. */
    public float zoom = 135, cx, cy, yaw = .297f, pitch = .122f; public int samples = 4;
    /** How grey and how bright the picture is. */ public float grey, bright = 1;
    private final float[] cam = new float[12], one = {1, 0, 0, 0, 0, 1, 0, 0, 0, 0, 1, 0};

    public Xray(Gl gl) {
        this.gl = gl; thing = gl.program(THING, STUFF, new String[]{"p", "q", "s"}); body = gl.program(BODY, STUFF, new String[]{"p", "q", "s", "b"}); show = gl.program(FILL, SHOW, new String[]{"p"});
        tCam = gl.uniform(thing, "cam"); tTo = gl.uniform(thing, "to"); tMu = gl.uniform(thing, "mu"); tTone = gl.uniform(thing, "tone"); bCam = gl.uniform(body, "cam"); bBone = gl.uniform(body, "bone"); bMu = gl.uniform(body, "mu"); bTone = gl.uniform(body, "tone"); bPut = gl.uniform(body, "put"); bFat = gl.uniform(body, "fat"); bSkip = gl.uniform(body, "skip");
        sFilm = gl.uniform(show, "film"); sPx = gl.uniform(show, "px"); sLook = gl.uniform(show, "look"); quad = gl.buffer(new float[]{-1, -1, 3, -1, -1, 3}, 6, false);
        gl.use(thing); gl.set4v(tMu, 16, MU); gl.use(body); gl.set4v(bMu, 16, MU);
    }
    /** The size of the screen and of the film, which may be smaller. */
    public void size(int w, int h, float share) { int a = Math.max(1, Math.round(w * share)), b = Math.max(1, Math.round(h * share)); if (film != null && a == fw && b == fh) { this.w = w; this.h = h; return; } if (film != null) gl.dropFilm(film); this.w = w; this.h = h; fw = a; fh = b; film = gl.film(a, b, samples); }

    /** Where a place in the building is on the screen. */
    public float sx(float x, float y, float z) { return w / 2f + zoom * (V.cos(yaw) * (x - cx) - V.sin(yaw) * z); }
    public float sy(float x, float y, float z) { return h / 2f - zoom * (-V.sin(yaw) * V.sin(pitch) * (x - cx) + V.cos(pitch) * (y - cy) - V.cos(yaw) * V.sin(pitch) * z); }
    /** The place in the middle plane of the building under a point of the screen. */
    public float wx(float px, float py) { return cx + (px - w / 2f) / zoom / V.cos(yaw); }
    public float wy(float px, float py) { return cy + (-(py - h / 2f) / zoom + V.sin(yaw) * V.sin(pitch) * (wx(px, py) - cx)) / V.cos(pitch); }

    public void begin() {
        float cy_ = V.cos(yaw), sy = V.sin(yaw), cp = V.cos(pitch), sp = V.sin(pitch), a = 2 * zoom / w, b = 2 * zoom / h;
        cam[0] = cy_ * a; cam[1] = 0; cam[2] = -sy * a; cam[3] = -cy_ * a * cx; cam[4] = -sy * sp * b; cam[5] = cp * b; cam[6] = -cy_ * sp * b; cam[7] = sy * sp * b * cx - cp * b * cy; cam[8] = sy * cp; cam[9] = sp; cam[10] = cy_ * cp; cam[11] = 0;
        gl.expose(film, fw, fh); gl.blend(Gl.ADD); nx = 1 / a; ny = 1 / b; gl.use(thing); gl.set4v(tCam, 3, cam); gl.use(body); gl.set4v(bCam, 3, cam); now = 1;
    }
    private float nx, ny; private int now;

    public void draw(Thing t) { draw(t, one, 1); }
    /** to: three rows of four. */
    public void draw(Thing t, float[] to, float gain) {
        if (t.nt == 0 || gain <= .003f) return; t.ready(gl); if (now != 0) { gl.use(thing); now = 0; }
        float s = V.len(to[0], to[4], to[8]); gl.set4v(tTo, 3, to); gl.set4(tTone, gain, s, nx, ny); gl.bind(t.vb, new int[]{3, 3, 3}); gl.triangles(t.ib, 0, t.nt);
    }
    /** heart, stomach, bladder: how clearly they show, 1 usual. */
    public void person(People.Shape s, float[] bones, float x, float y, float z, float size, float belly, float thick, float heart, float gut, float bladder, float gain) {
        s.ready(gl); if (now != 1) { gl.use(body); now = 1; }
        gl.set4v(bBone, 63, bones); gl.set4(bTone, gain, 1, nx, ny); gl.set4(bPut, x, y, z, size); gl.set4(bFat, belly, 1.10f * s.tall / 1.72f, thick, 0); gl.set4(bSkip, heart, gut, bladder, 0); gl.bind(s.vb, People.LAYOUT); gl.triangles(s.ib, 0, s.t.length);
    }
    public void end() {
        gl.develop(film, fw, fh); gl.screen(w, h, 1, 1, 1); gl.blend(Gl.OFF); gl.use(show); gl.bindTexture(0, film[2]); gl.sampler(sFilm, 0); grain = (grain + 7.31f) % 100; gl.set4(sPx, 1f / fw, 1f / fh, Math.max(1, 1.9f * fw / 1080f), Math.max(1, w / 1080f)); gl.set4(sLook, grain, grey, bright, 0);
        gl.bind(quad, new int[]{2}); gl.triangles(0, 3); gl.blend(Gl.OVER);
    }
}
