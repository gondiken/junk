package shine.desktop;

import java.awt.image.BufferedImage;
import shine.gfx.Gl;

/** The game's renderer on a desktop, without a window, so frames can be checked as images. */
public final class DesktopGl implements Gl {
    private final int w, h;
    /** Skips the drawing itself while time is only being moved forward. */
    public boolean skip;
    private boolean part;
    private final java.util.Set<Integer> still = new java.util.HashSet<Integer>();

    public DesktopGl(int w, int h) {
        System.load(System.getProperty("shine.shim"));
        this.w = w;
        this.h = h;
        init(w, h);
    }

    static native void init(int w, int h);
    static native void read(byte[] out);
    static native int prog(String v, String f, String[] a);
    static native int uni(int p, String n);
    static native void useP(int p);
    static native void u4(int l, int n, float[] a);
    static native void u1(int l, float a);
    static native void um(int l, float[] a);
    static native int buf(int b, float[] a, int n);
    static native void del(int b);
    static native void bindB(int b, int[] s);
    static native void tris(int f, int n);
    static native int tex(int w, int h, byte[] a);
    static native void bindT(int u, int t);
    static native void samp(int l, int u);
    static native int texc(int w, int h, byte[] a, boolean r);
    static native int ibuf(int b, short[] a, int n);
    static native void itris(int b, int n);
    static native void targ(int w, int h, boolean smooth, int[] out);
    static native void intoT(int t);
    static native void clr4(float r, float g, float b, float a);
    static native void readT(int t, int size, byte[] out);
    static native void view(int x, int y, int w, int h);
    static native void clr(float r, float g, float b);
    static native void dep(boolean t, boolean w);
    static native void cul(boolean o);
    static native void fro(boolean u);
    static native void bln(int m);
    static native void ste(int m);

    public BufferedImage image() {
        byte[] b = new byte[w * h * 4];
        read(b);
        BufferedImage im = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        int[] row = new int[w];
        for (int y = 0; y < h; y++) {
            for (int x = 0, o = (h - 1 - y) * w * 4; x < w; x++, o += 4) row[x] = (b[o] & 255) << 16 | (b[o + 1] & 255) << 8 | (b[o + 2] & 255);
            im.setRGB(0, y, w, 1, row, 0, w);
        }
        return im;
    }

    public int program(String v, String f, String[] a) { return prog(v, f, a); }
    public int uniform(int p, String n) { return uni(p, n); }
    public void use(int p) { useP(p); }
    public void set1(int l, float a) { u1(l, a); }
    public void set4(int l, float a, float b, float c, float d) { u4(l, 1, new float[]{a, b, c, d}); }
    public void set4v(int l, int n, float[] v) { u4(l, n, v); }
    public void setMatrix(int l, float[] m) { um(l, m); }
    public int buffer(float[] d, int n, boolean dyn) { return buf(-1, d, n); }
    public void update(int b, float[] d, int n) { buf(b, d, n); }
    public void delete(int b) { del(b); }
    static native int liveT(int t, int w, int h, byte[] a);
    public int live(int t, int w, int h, byte[] d) { return liveT(t, w, h, d); }
    public void freeTexture(int t) { delT(t); }
    static native void delT(int t);
    public void bind(int b, int[] s) { bindB(b, s); }
    public void drawTriangles(int f, int n) { if (!skip) tris(f, n); }
    public int alphaTexture(int w, int h, byte[] d) { return tex(w, h, d); }
    public void bindTexture(int t) { bindT(0, t); }
    public void bindTexture(int u, int t) { bindT(u, t); }
    public void sampler(int l, int u) { samp(l, u); }
    public int texture(int w, int h, byte[] d, boolean r) { return texc(w, h, d, r); }
    public int places(short[] d, int n, boolean dyn) { return ibuf(-1, d, n); }
    public void updatePlaces(int b, short[] d, int n) { ibuf(b, d, n); }
    public void drawPlaces(int b, int n) { if (!skip) itris(b, n); }
    public int[] target(int w, int h, boolean smooth) { int[] o = new int[2]; targ(w, h, smooth, o); still.add(o[0]); return o; }
    public void into(int t) { part = still.contains(t); intoT(t); }
    public void clear(float r, float g, float b, float a) { if (!skip) clr4(r, g, b, a); }
    public void viewport(int w, int h) { view(0, 0, w, h); }
    public void viewport(int x, int y, int w, int h) { part = true; view(x, y, w, h); }
    public void clear(float r, float g, float b) { if (!skip) clr(r, g, b); }
    public void depth(boolean t, boolean w) { dep(t, w); }
    public void cull(boolean on) { cul(on); }
    public void front(boolean u) { fro(u); }
    public void blend(int m) { bln(m); }
    public void stencil(int m) { ste(m); }
}
