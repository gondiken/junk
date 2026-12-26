package tide.desktop;

import java.awt.image.BufferedImage;
import tide.gfx.Gl;

/** The game's renderer on a desktop, without a window, so frames can be checked as images. */
public final class DesktopGl implements Gl {
    private final int w, h;
    /** Skips the drawing itself while time is only being moved forward. */
    public boolean skip;

    public DesktopGl(int w, int h) {
        System.load(System.getProperty("tide.shim"));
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
    static native void bindT(int t);
    static native void det(int u, int n, byte[] a);
    static native void u1i(int l, int u);
    static native void view(int x, int y, int w, int h);
    static native void clrD();
    static native void bnd(int y, int h);
    static native void clr(float r, float g, float b);
    static native void dep(boolean t, boolean w);
    static native void cul(boolean o);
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
    public void bind(int b, int[] s) { bindB(b, s); }
    public void drawTriangles(int f, int n) { if (!skip) tris(f, n); }
    public int alphaTexture(int w, int h, byte[] d) { return tex(w, h, d); }
    public void bindTexture(int t) { bindT(t); }
    public void detail(int u, int n, byte[] d) { det(u, n, d); }
    public void sampler(int l, int u) { u1i(l, u); }
    public void viewport(int x, int y, int w, int h) { view(x, y, w, h); }
    public void band(int y, int h) { bnd(y, h); }
    public void clearDepth() { clrD(); }
    public void clear(float r, float g, float b) { clr(r, g, b); }
    public void depth(boolean t, boolean w) { dep(t, w); }
    public void cull(boolean on) { cul(on); }
    public void blend(int m) { bln(m); }
    public void stencil(int m) { ste(m); }
}
