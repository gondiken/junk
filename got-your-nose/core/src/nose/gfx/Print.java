package nose.gfx;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;

/** Everything flat on top of the scene: letters with a glossy bulge, stickers, bubbles and rings. The screen is 1000 wide, however large it is. */
public final class Print {
    public static final int BIG = 0, PLAIN = 1;
    private static final int F = 20, MOST = 3000; private static final int[] SIZES = {2, 2, 4, 4, 4, 4};
    private static final String[] ATTR = {"aP", "aU", "aB", "aC", "aD", "aE"};
    private final short[][][] sign = new short[2][256][]; private final short[][] odd = new short[2][]; private final byte[] pic; private final int pw, ph;
    private final float[] v = new float[MOST * 4 * F]; private int n; private Gl gl; private int prog, buf, ind, tex, uS, uT; private float w = 1080, h = 2160;
    /** How strongly everything shows. */
    public float all = 1;

    public Print(Files f) {
        byte[] b = f.file("letters.bin"); ByteBuffer q = ByteBuffer.wrap(b).order(ByteOrder.LITTLE_ENDIAN); pw = q.getInt(); ph = q.getInt();
        for (int i = 0; i < 2; i++) { int c = q.getInt(); for (int k = 0; k < c; k++) { int code = q.getShort() & 0xffff; short[] s = new short[7]; q.asShortBuffer().get(s); q.position(q.position() + 14); if (code == 0x2019) code = 1; if (code == 0x2018) code = 2; if (code == 0x201c) code = 3; if (code == 0x201d) code = 4; if (code == 0x2026) code = 5; if (code == 0x2013) code = 6; sign[i][code] = s; } }
        pic = new byte[pw * ph]; q.get(pic);
    }
    public void created(Gl g) {
        gl = g; prog = g.program(VS, FS, ATTR); uS = g.uniform(prog, "uS"); uT = g.uniform(prog, "uT"); tex = g.texture(pw, ph, 1, pic, true); short[] t = new short[MOST * 6]; for (int i = 0; i < MOST; i++) { int a = i * 4; short[] c = {(short) a, (short) (a + 1), (short) (a + 2), (short) (a + 2), (short) (a + 1), (short) (a + 3)}; System.arraycopy(c, 0, t, i * 6, 6); }
        ind = g.places(t, t.length); buf = g.buffer(v, v.length, true); n = 0;
    }
    public void size(int w, int h) { this.w = w; this.h = h; }
    /** How high the screen is when it is 1000 wide. */
    public float tall() { return h / w * 1000; }

    private void corner(float x, float y, float u, float t, float bx, float by, float br, float mode, int c, float ca, int d, float da, float e0, float e1, float e2, float e3) {
        int o = n++ * F; v[o] = x; v[o + 1] = y; v[o + 2] = u; v[o + 3] = t; v[o + 4] = bx; v[o + 5] = by; v[o + 6] = br; v[o + 7] = mode; put(o + 8, c, ca * all); put(o + 12, d, da * all); v[o + 16] = e0; v[o + 17] = e1; v[o + 18] = e2; v[o + 19] = e3;
    }
    private void put(int o, int c, float a) { v[o] = (c >> 16 & 255) / 255f; v[o + 1] = (c >> 8 & 255) / 255f; v[o + 2] = (c & 255) / 255f; v[o + 3] = a; }
    private boolean room() { return n + 4 <= MOST * 4; }

    private short[] sign(int font, char c) { int i = c; if (c == '’' || c == '\'') i = 1; else if (c == '‘') i = 2; else if (c == '“') i = 3; else if (c == '”') i = 4; else if (c == '…') i = 5; else if (c == '–') i = 6; short[] s = i < 256 ? sign[font][i] : null; return s == null ? sign[font]['?'] : s; }
    public float width(int font, String t, float size) { float s = 0; for (int i = 0; i < t.length(); i++) s += sign(font, t.charAt(i))[6]; return s * size / 1000; }

    /** Letters on a line at y; at: 0 from x, .5 around x, 1 up to x. */
    public void text(int font, String t, float x, float y, float size, float at, int c) { text(font, t, x, y, size, at, c, 1, 0, 0, 0, 0); }
    /** rim: colour and width (of the size, up to .11) of the edge; gloss: how much the letters bulge; tilt turns the line around x, y. */
    public void text(int font, String t, float x, float y, float size, float at, int c, float a, int rim, float edge, float gloss, float tilt) {
        float p = -width(font, t, size) * at, k = size / 1000, co = V.cos(tilt), si = V.sin(tilt);
        for (int i = 0; i < t.length(); i++) {
            short[] s = sign(font, t.charAt(i)); if (s[2] > 0 && room()) { float x0 = p + s[4] * k, y0 = s[5] * k, x1 = x0 + s[2] / 64f * size, y1 = y0 + s[3] / 64f * size; for (int q = 0; q < 4; q++) { float a0 = (q & 1) == 0 ? x0 : x1, b0 = q < 2 ? y0 : y1; corner(x + a0 * co - b0 * si, y + a0 * si + b0 * co, (s[0] + ((q & 1) == 0 ? 0 : s[2])) / (float) pw, (s[1] + (q < 2 ? 0 : s[3])) / (float) ph, 0, -b0 / size, 0, 0, c, a, rim, edge > 0 ? a : 0, edge, gloss, 0, 0); } }
            p += s[6] * k;
        }
    }
    /** Breaks a text into lines and prints it from y down; gives the height. Without a colour (a = 0) it only measures. */
    public float lines(int font, String t, float x, float y, float size, float wide, float at, int c, float a) {
        float lead = size * (font == BIG ? 1.12f : 1.06f), top = y; StringBuilder l = new StringBuilder(); for (String word : t.split(" ")) { boolean cut = word.equals("|"); if (l.length() > 0 && (cut || width(font, l + " " + word, size) > wide)) { if (a > 0) text(font, l.toString(), x, y + size * .78f, size, at, c, a, 0, 0, 0, 0); y += lead; l.setLength(0); } if (cut) continue; if (l.length() > 0) l.append(' '); l.append(word); }
        if (l.length() > 0) { if (a > 0) text(font, l.toString(), x, y + size * .78f, size, at, c, a, 0, 0, 0, 0); y += lead; } return y - top;
    }

    /** A box with round corners around x, y; rim is its edge, gloss how much it shines. */
    public void box(float x, float y, float bw, float bh, float r, int c, float a, int rim, float edge, float gloss, float tilt) { shape(1, x, y, bw / 2, bh / 2, Math.min(r, Math.min(bw, bh) / 2), c, a, rim, edge, gloss, tilt, 0, 0); }
    /** The same as an oval. */
    public void oval(float x, float y, float bw, float bh, int c, float a, int rim, float edge, float gloss, float tilt) { shape(2, x, y, bw / 2, bh / 2, 0, c, a, rim, edge, gloss, tilt, 0, 0); }
    /** A ring of which a part from the top on is there. */
    public void ring(float x, float y, float r, float thick, int c, float a, float part) { shape(3, x, y, r + thick, r + thick, r, c, a, c, thick, 0, 0, part, 0); }
    /** A soft dark spot. */
    public void shade(float x, float y, float bw, float bh, float r, float a) { shape(4, x, y, bw / 2 + 30, bh / 2 + 30, r, 0x200818, a, 0, 30, 0, 0, 0, 0); }
    private void shape(int mode, float x, float y, float hw, float hh, float r, int c, float a, int rim, float edge, float gloss, float tilt, float part, float e3) {
        if (!room()) return; float co = V.cos(tilt), si = V.sin(tilt), m = 3; for (int q = 0; q < 4; q++) { float u = (q & 1) == 0 ? -hw - m : hw + m, t = q < 2 ? -hh - m : hh + m; corner(x + u * co - t * si, y + u * si + t * co, u, t, hw, hh, r, mode, c, a, rim, a, edge, gloss, part, e3); }
    }
    /** A three-cornered piece, the tail of a bubble. */
    public void tail(float x0, float y0, float x1, float y1, float x2, float y2, int c, float a) { if (!room()) return; float[] p = {x0, y0, x1, y1, x2, y2, x2, y2}; for (int q = 0; q < 4; q++) corner(p[q * 2], p[q * 2 + 1], 0, 0, 99, 99, 0, 1, c, a, c, a, 0, 0, 0, 0); }
    /** The whole screen in one colour. */
    public void sheet(int c, float a) { if (a > .003f) shape(1, 500, tall() / 2, 520, tall() / 2 + 20, 0, c, a, c, 0, 0, 0, 0, 0); }

    public void draw() {
        if (n == 0) return; gl.use(prog); gl.depth(false, false); gl.blend(Gl.OVER); gl.set4(uS, 2 / 1000f, 2 / tall(), w / 1000, 0); gl.sampler(uT, 0); gl.bindTexture(0, tex); gl.patch(buf, v, n * F); gl.bind(buf, SIZES, 0, false); gl.triangles(ind, 0, n / 4 * 6); gl.blend(Gl.OFF); n = 0;
    }

    private static final String VS = "#version 300 es\nprecision highp float;in vec2 aP,aU;in vec4 aB,aC,aD,aE;uniform vec4 uS;out vec2 vU;out vec4 vB,vC,vD,vE;void main(){vU=aU;vB=aB;vC=aC;vD=aD;vE=aE;gl_Position=vec4(aP.x*uS.x-1.,1.-aP.y*uS.y,0.,1.);}";
    private static final String FS = "#version 300 es\nprecision highp float;in vec2 vU;in vec4 vB,vC,vD,vE;uniform sampler2D uT;uniform vec4 uS;out vec4 oC;\n"
        + "float dist(vec2 p,int m){if(m==2){vec2 q=p/vB.xy;float k=length(q);return k<.001?-min(vB.x,vB.y):(k-1.)*k/length(q/vB.xy);}vec2 q=abs(p)-vB.xy+vB.z;return length(max(q,0.))+min(max(q.x,q.y),0.)-vB.z;}\n"
        + "void main(){int m=int(vB.w+.5);\n"
        + " if(m==0){float t=texture(uT,vU).r;float d=(t-.502)*.25,e=max(fwidth(d),1e-5);float in_=clamp(d/e+.5,0.,1.),out_=vE.x>0.?clamp((d+vE.x)/e+.5,0.,1.):in_;\n"
        + "  vec3 c=vC.rgb;if(vE.y>0.){vec2 g=vec2(dFdx(d),dFdy(d));float l=length(g)+1e-6;vec2 q=g/l;float k=exp(-d*d*900.);c*=1.+vE.y*(.55*k*dot(q,vec2(.45,-.9)));c=mix(c,vec3(1.),vE.y*.75*smoothstep(.028,.05,d)*smoothstep(.40,.62,vB.y)*(1.-smoothstep(.62,.66,vB.y)));c*=.90+.16*clamp(vB.y/.7,0.,1.);}\n"
        + "  c=mix(vD.rgb,c,in_);float a=max(in_*vC.a,out_*(vE.x>0.?vD.a:vC.a));oC=vec4(c*a,a);return;}\n"
        + " if(m==3){float r=length(vU),d=abs(r-vB.z)-vE.x*.5,e=1./uS.z;float a=clamp(.5-d/e,0.,1.);float g=atan(vU.x,-vU.y)/6.2832;g=g<0.?g+1.:g;a*=vE.z>=1.?1.:smoothstep(vE.z+.004,vE.z-.004,g);oC=vec4(vC.rgb,1.)*(vC.a*a);return;}\n"
        + " if(m==4){vec2 q=abs(vU)-(vB.xy-30.)+vB.z;float d=length(max(q,0.))+min(max(q.x,q.y),0.)-vB.z;oC=vec4(vC.rgb,1.)*(vC.a*smoothstep(30.,-30.,d));return;}\n"
        + " float d=dist(vU,m),e=1./uS.z,a=clamp(.5-d/e,0.,1.);vec3 c=vC.rgb;\n"
        + " if(vE.y>0.){float k=vU.y/vB.y;c*=1.+vE.y*(-.24*k);float hi=smoothstep(.0,-3.,dist((vU-vec2(0.,-vB.y*.40))*vec2(1.16,2.7),m)+vE.x);c=mix(c,vec3(1.),vE.y*.34*hi*(1.-smoothstep(-.9,.0,k)));float ed=exp(-pow((d+vE.x+5.)/5.,2.));c*=1.-.22*vE.y*ed*step(0.,k);}\n"
        + " c=mix(c,vD.rgb,vE.x>0.?clamp((d+vE.x)/e+.5,0.,1.):0.);oC=vec4(c,1.)*(vC.a*a);}";
}
