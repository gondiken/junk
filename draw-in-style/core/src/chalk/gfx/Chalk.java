package chalk.gfx;

/** The board and everything drawn on it. One small picture of the tooth of slate decides where chalk sticks. */
public final class Chalk {
    static final String HEAD = "\n#ifdef GL_FRAGMENT_PRECISION_HIGH\nprecision highp float;\n#else\nprecision mediump float;\n#endif\n";
    private static final String VS = "attribute vec4 p,q,c;uniform vec4 cam,off;varying vec4 vp,vq,vc;varying vec2 g;void main(){vp=p;vq=q;vc=c;g=(p.xy+off.xy)*.234375;gl_Position=vec4((p.xy-cam.xy)*cam.zw,0.,1.);}";
    // across -11..-9 marks a round patch; soft 2 is powder
    private static final String FS = HEAD + "varying vec4 vp,vq,vc;varying vec2 g;uniform sampler2D tooth;uniform vec4 fx;" +
        "void main(){vec4 t=texture2D(tooth,g);float a=vc.a;if(vq.y>1.5){a*=.42+.95*t.r;}else{float px=fx.y;float d=vp.z<-8.?length(vec2(vp.z+10.,vp.w)):abs(vp.z);float hw=vq.z;" +
        "float e=1.-smoothstep(hw-.012-px*.9-hw*.22,hw-.006+px*.4,d*hw);float n=texture2D(tooth,vec2(vp.w*.21+vq.w*.137,vq.w*.311)).g;float pr=vq.x+.22*(n-.5);" +
        "float c=smoothstep(.78-pr,1.22-pr,t.r+.12*(e-1.));a*=mix(c,pr,min(vq.y,1.))*e;}gl_FragColor=vec4(vc.rgb*fx.z*(.93+.07*t.r),a*fx.x);}";
    static final String SLATE = "vec3 slate(vec2 w){float a=w.x+w.y*-.35+2.2*texture2D(tooth,w*.0043).b;float cl=texture2D(tooth,w*vec2(.0125,.019)).b,st=texture2D(tooth,vec2(a*.071,(w.y+w.x*.3)*.0074)).b,fi=texture2D(tooth,w*.234375).r;" +
        "float k=.150+.17*(cl-.5)+.12*(st-.5)+.014*(fi-.5);return vec3(k*.96,k*1.08,k*1.12);}";
    private static final String TVS = "attribute vec4 p;uniform vec4 cam;varying vec2 w,uv;void main(){w=p.xy;uv=p.zw;gl_Position=vec4((p.xy-cam.xy)*cam.zw,0.,1.);}";
    private static final String TFS = HEAD + "varying vec2 w,uv;uniform sampler2D tooth,pic,smu;uniform vec4 lim,sm,mid;" + SLATE +
        "void main(){vec3 c=texture2D(pic,uv).rgb;float e=lim.x+(mid.y-w.y)*-.2+.14*(texture2D(tooth,vec2(w.y*.11,.3)).g-.5);float m=1.-smoothstep(-.06,.03,w.x-e);" +
        "if(m>0.){float d=clamp((e-w.x)/6.,0.,1.);vec3 s=vec3(0.);for(int i=0;i<6;i++)s+=texture2D(pic,uv+vec2((float(i)-2.)*.018*(1.+3.*d),0.)).rgb;s/=6.;float k=.10+.55*texture2D(tooth,vec2(w.x*.012,w.y*.19)).b*(1.-.6*d);vec3 b=slate(w);c=mix(c,b+max(s-b,0.)*k,m);}" +
        "vec4 s=texture2D(smu,vec2(fract((w.x-sm.x)*sm.z),(w.y-sm.y)*sm.w));float g=texture2D(tooth,w*.234375).r;c=c*(1.-s.a*(.55+.6*g))+s.rgb*(.55+.6*g);" +
        "vec2 v=(w-mid.xy)*mid.zw;float vg=1.-.22*pow(min(1.,length(v)/1.41),2.2);gl_FragColor=vec4(c*vg*lim.y,1.);}";
    private static final String SVS = "attribute vec4 p,q,c;uniform vec4 cam;varying vec4 vp,vq,vc;void main(){vp=p;vq=q;vc=c;gl_Position=vec4((p.xy-cam.xy)*cam.zw,0.,1.);}";
    private static final String SFS = HEAD + "varying vec4 vp,vq,vc;uniform sampler2D tooth,pic,mask;uniform vec4 fx;" +
        "void main(){vec4 t=texture2D(pic,vp.zw);float m=texture2D(mask,vq.xy).r;float g=texture2D(tooth,vp.zw*vq.z).r;float k=1.-smoothstep(.30,.72,m+.55*(g-.5));k=max(k,vq.w*(1.-m*.0));t*=k*vc.a;t.rgb*=vc.rgb;gl_FragColor=t*fx.x;}";
    private static final String BVS = "attribute vec4 p;uniform vec4 cam;varying vec2 w;void main(){w=p.xy;gl_Position=vec4((p.xy-cam.xy)*cam.zw,0.,1.);}";
    private static final String BFS = HEAD + "varying vec2 w;uniform sampler2D tooth;" + SLATE + "void main(){gl_FragColor=vec4(slate(w),1.);}";

    public final Gl gl; private final int ink, iCam, iOff, iTooth, iFx, tile, tCam, tTooth, tPic, tSmu, tLim, tSm, tMid, spr, sCam, sTooth, sPic, sMask, sFx, bare, bCam, bTooth; public final int tooth; private final int quads; private int dyn = -1, few = -1;
    public float cx, cy, hw, hh, px = .01f; /** Pixels for one unit. */ public float ppu = 120;
    public Chalk(Gl gl) {
        this.gl = gl; ink = gl.program(VS, FS, new String[]{"p", "q", "c"}); iCam = gl.uniform(ink, "cam"); iOff = gl.uniform(ink, "off"); iTooth = gl.uniform(ink, "tooth"); iFx = gl.uniform(ink, "fx");
        tile = gl.program(TVS, TFS, new String[]{"p"}); tCam = gl.uniform(tile, "cam"); tTooth = gl.uniform(tile, "tooth"); tPic = gl.uniform(tile, "pic"); tSmu = gl.uniform(tile, "smu"); tLim = gl.uniform(tile, "lim"); tSm = gl.uniform(tile, "sm"); tMid = gl.uniform(tile, "mid");
        spr = gl.program(SVS, SFS, new String[]{"p", "q", "c"}); sCam = gl.uniform(spr, "cam"); sTooth = gl.uniform(spr, "tooth"); sPic = gl.uniform(spr, "pic"); sMask = gl.uniform(spr, "mask"); sFx = gl.uniform(spr, "fx"); bare = gl.program(BVS, BFS, new String[]{"p"}); bCam = gl.uniform(bare, "cam"); bTooth = gl.uniform(bare, "tooth");
        short[] s = new short[Ink.PIECE * 6]; for (int i = 0; i < Ink.PIECE; i++) { int o = i * 6, v = i * 4; s[o] = (short) v; s[o + 1] = (short) (v + 1); s[o + 2] = (short) (v + 2); s[o + 3] = (short) v; s[o + 4] = (short) (v + 2); s[o + 5] = (short) (v + 3); }
        quads = gl.places(s, s.length, false); tooth = gl.texture(512, 512, slate(), true); gl.depth(false, false); gl.cull(false); gl.stencil(Gl.STENCIL_OFF);
    }
    // ---- the tooth of the slate
    private static float h(int x, int y) { int h = x * 374761393 + y * 668265263; h = (h ^ h >>> 13) * 1274126177; h ^= h >>> 16; return (h & 0xffffff) / 16777215f; }
    private static float vn(float x, float y, int per) { int i = (int) Math.floor(x), j = (int) Math.floor(y); float u = x - i, v = y - j; u = u * u * (3 - 2 * u); v = v * v * (3 - 2 * v); int a = Math.floorMod(i, per), b = Math.floorMod(i + 1, per), c = Math.floorMod(j, per), d = Math.floorMod(j + 1, per); float p = h(a, c), q = h(b, c), r = h(a, d), s = h(b, d); return p + (q - p) * u + (r + (s - r) * u - p - (q - p) * u) * v; }
    private static byte[] slate() { byte[] o = new byte[512 * 512 * 4]; for (int y = 0; y < 512; y++) for (int x = 0; x < 512; x++) { float f = 1 / 512f, g = .40f * vn(x * 317 * f, y * 317 * f, 317) + .24f * vn(x * 139 * f, y * 149 * f + .3f, 139 * 149) + .12f * vn(x * 46 * f, y * 51 * f, 46 * 51) + .24f * h(x, y); g = (g - .2f) / .6f; float n = vn(x * 32 * f, y * 32 * f, 32), b = 0, a = .5f; int p = 5; for (int k = 0; k < 5; k++) { b += a * vn(x * p * f + 3 * k, y * p * f + 7 * k, p); a *= .5f; p *= 2; } b = .5f + (b / .97f - .5f) * 1.5f; int i = (y * 512 + x) * 4; o[i] = b(g); o[i + 1] = b(n); o[i + 2] = b(b); o[i + 3] = -1; } return o; }
    private static byte b(float v) { return (byte) Math.max(0, Math.min(255, Math.round(v * 255))); }

    public void view(float x, float y, float halfW, float halfH) { cx = x; cy = y; hw = halfW; hh = halfH; }
    private void cam(int u) { gl.set4(u, cx, cy, 1 / hw, 1 / hh); }
    /** Marks take away instead of adding. */ public boolean rub;
    /** Draws marks. ox, oy move the tooth along with a figure; bright darkens. */
    public void ink(Ink m, float ox, float oy, float solid, float bright) {
        if (m.n == 0) return; setInk(ox, oy, solid, bright);
        for (int at = 0; at < m.n; at += Ink.PIECE) { int c = Math.min(Ink.PIECE, m.n - at), z = c * 4 * Ink.V; float[] p = at == 0 ? m.d : java.util.Arrays.copyOfRange(m.d, at * 4 * Ink.V, at * 4 * Ink.V + z); if (dyn < 0) dyn = gl.buffer(p, z, true); else gl.update(dyn, p, z); gl.bind(dyn, Ink.SIZES); gl.drawPlaces(quads, c * 6); }
    }
    private void setInk(float ox, float oy, float solid, float bright) { gl.use(ink); gl.sampler(iTooth, 0); gl.bindTexture(0, tooth); cam(iCam); gl.set4(iOff, ox, oy, 0, 0); gl.set4(iFx, solid, 1 / ppu, bright, 0); gl.blend(rub ? Gl.BLEND_RUB : Gl.BLEND_ALPHA); }
    /** Marks that stay the same are kept on the card. */
    public void keep(Ink m) { drop(m); int k = (m.n + Ink.PIECE - 1) / Ink.PIECE; m.buf = new int[k]; m.cnt = new int[k]; for (int i = 0; i < k; i++) { m.cnt[i] = Math.min(Ink.PIECE, m.n - i * Ink.PIECE); float[] p = java.util.Arrays.copyOfRange(m.d, i * Ink.PIECE * 4 * Ink.V, (i * Ink.PIECE + m.cnt[i]) * 4 * Ink.V); m.buf[i] = gl.buffer(p, p.length, false); } }
    public void kept(Ink m, float solid, float bright) { setInk(0, 0, solid, bright); if (m.buf != null) for (int i = 0; i < m.buf.length; i++) { gl.bind(m.buf[i], Ink.SIZES); gl.drawPlaces(quads, m.cnt[i] * 6); } }
    public void drop(Ink m) { if (m.buf != null) for (int b : m.buf) gl.delete(b); m.buf = null; }
    /** Clean slate over the whole view. */
    public void bare() { gl.use(bare); gl.sampler(bTooth, 0); gl.bindTexture(0, tooth); cam(bCam); gl.blend(Gl.BLEND_OFF); rect(cx - hw, cy - hh, cx + hw, cy + hh, 0, 0, 1, 1); }
    private final float[] r4 = new float[16]; private static final int[] ONE = {4};
    private void rect(float x0, float y0, float x1, float y1, float u0, float v0, float u1, float v1) { float[] f = r4; f[0] = x0; f[1] = y0; f[2] = u0; f[3] = v0; f[4] = x1; f[5] = y0; f[6] = u1; f[7] = v0; f[8] = x1; f[9] = y1; f[10] = u1; f[11] = v1; f[12] = x0; f[13] = y1; f[14] = u0; f[15] = v1; if (few < 0) few = gl.buffer(f, 16, true); else gl.update(few, f, 16); gl.bind(few, ONE); gl.drawPlaces(quads, 6); }
    /** A finished piece of the board. wiped: everything left of that place has met the eraser. */
    public void tile(int tex, float x0, float y0, float x1, float y1, float wiped, float bright, int smudge, float[] sm) { gl.use(tile); gl.sampler(tTooth, 0); gl.sampler(tPic, 1); gl.sampler(tSmu, 2); gl.bindTexture(1, tex); gl.bindTexture(2, smudge); gl.bindTexture(0, tooth); cam(tCam); gl.set4(tLim, wiped, bright, 0, 0); gl.set4(tSm, sm[0], sm[1], 1 / sm[2], 1 / sm[3]); gl.set4(tMid, cx, cy, 1 / hw, 1 / hh); gl.blend(Gl.BLEND_OFF); rect(x0, y0, x1, y1, 0, 0, 1, 1); }
    /** Cut-out pieces: see Cut. */
    public void cuts(float[] d, int n, int pic, int mask, float solid) { if (n == 0) return; gl.use(spr); gl.sampler(sTooth, 0); gl.sampler(sPic, 1); gl.sampler(sMask, 2); gl.bindTexture(1, pic); gl.bindTexture(2, mask); gl.bindTexture(0, tooth); cam(sCam); gl.set4(sFx, solid, 0, 0, 0); gl.blend(Gl.BLEND_DONE); if (dyn < 0) dyn = gl.buffer(d, n * 48, true); else gl.update(dyn, d, n * 48); gl.bind(dyn, Ink.SIZES); gl.drawPlaces(quads, n * 6); }
}
