package knot.desktop;

import java.awt.image.BufferedImage;
import knot.gfx.Gl;

/** The game's renderer on a desktop, without a window, so frames can be checked as images. */
public final class DesktopGl implements Gl {
    private final int w, h;
    /** Skips the drawing itself while time is only being moved forward. */
    public boolean skip;

    public DesktopGl(int w, int h) {
        System.load(System.getProperty("knot.shim"));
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
    static native void u1i(int l, int u);
    static native void um(int l, float[] a);
    static native int meshN(float[] a, int n, int[] s, int[] ix);
    static native void updN(int m, float[] a, int n);
    static native void drawN(int m, int f, int n);
    static native void delM(int m);
    static native int stackN(int n, int l);
    static native void layerN(int t, int l, int n, byte[] a);
    static native int texN(int w, int h, int c, byte[] a, boolean mip);
    static native int fieldN(int w, int h, float[] a);
    static native void delT(int t);
    static native void bindN(int u, int t, boolean s);
    static native int shMap(int n);
    static native void shBeg(int t, int n);
    static native void shEnd();
    static native void view(int x, int y, int w, int h);
    static native void clipN(int x, int y, int w, int h);
    static native void clrD();
    static native void clr(float r, float g, float b);
    static native void dep(boolean t, boolean w);
    static native void cul(boolean o);
    static native void bln(int m);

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
    public void sampler(int l, int u) { u1i(l, u); }
    public int mesh(float[] d, int n, int[] s, int[] ix) { return meshN(d, n, s, ix); }
    public void update(int m, float[] d, int n) { updN(m, d, n); }
    public void draw(int m, int f, int n) { if (!skip) drawN(m, f, n); }
    public void deleteMesh(int m) { delM(m); }
    public int stack(int n, int l) { return stackN(n, l); }
    public void layer(int t, int l, int n, byte[] d) { layerN(t, l, n, d); }
    public int texture(int w, int h, int c, byte[] d, boolean mip) { return texN(w, h, c, d, mip); }
    public int field(int w, int h, float[] d) { return fieldN(w, h, d); }
    public void deleteTexture(int t) { delT(t); }
    public void bind(int u, int t, boolean s) { bindN(u, t, s); }
    public int shadowMap(int n) { return shMap(n); }
    public void shadowBegin(int t, int n) { shBeg(t, n); }
    public void shadowEnd() { shEnd(); }
    public void viewport(int x, int y, int w, int h) { view(x, y, w, h); }
    public void clip(int x, int y, int w, int h) { clipN(x, y, w, h); }
    public void clear(float r, float g, float b) { clr(r, g, b); }
    public void clearDepth() { clrD(); }
    public void depth(boolean t, boolean w) { dep(t, w); }
    public void cull(boolean on) { cul(on); }
    public void blend(int m) { bln(m); }
}
