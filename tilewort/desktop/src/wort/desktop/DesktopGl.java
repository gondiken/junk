package wort.desktop;

import java.awt.image.BufferedImage;
import wort.gfx.Gl;
import wort.gfx.Picture;

/** The game's renderer on a desktop, without a window, so frames can be checked as images. */
public final class DesktopGl implements Gl {
    private final int w, h;
    /** Skips the drawing itself while time is only being moved forward. */
    public boolean skip;

    public DesktopGl(int w, int h) {
        System.load(System.getProperty("wort.shim"));
        this.w = w;
        this.h = h;
        init(w, h);
    }

    static native void init(int w, int h);
    static native void read(byte[] out);
    static native int prog(String v, String f, String[] a);
    static native int uni(int p, String n);
    static native void useP(int p);
    static native void u1(int l, float a);
    static native void u4(int l, float a, float b, float c, float d);
    static native void u3v(int l, int n, float[] a);
    static native void u1i(int l, int u);
    static native int buf();
    static native void strm(int b, float[] a, int n, int[] s);
    static native void tris(int n);
    static native int tex(int w, int h, int c, byte[] a, boolean repeat);
    static native void delT(int t);
    static native void bindT(int u, int t);
    static native void view(int w, int h);
    static native void clr(float r, float g, float b);
    static native void bnd(int y, int h);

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
    public void set4(int l, float a, float b, float c, float d) { u4(l, a, b, c, d); }
    public void set3v(int l, int n, float[] v) { u3v(l, n, v); }
    public void sampler(int l, int u) { u1i(l, u); }
    public int buffer() { return buf(); }
    public void stream(int b, float[] d, int n, int[] s) { if (!skip) strm(b, d, n, s); }
    public void drawTriangles(int n) { if (!skip) tris(n); }
    public int texture(Picture p, boolean r) { return tex(p.w, p.h, p.channels, p.data, r); }
    public void delete(int t) { delT(t); }
    public void bind(int u, int t) { bindT(u, t); }
    public void viewport(int w, int h) { view(w, h); }
    public void clear(float r, float g, float b) { clr(r, g, b); }
    public void band(int y, int h) { bnd(y, h); }
}
