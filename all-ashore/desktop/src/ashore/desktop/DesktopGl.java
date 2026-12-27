package ashore.desktop;

import ashore.gfx.Gl;
import java.awt.image.BufferedImage;

/** The game's renderer on a desktop, without a window, so frames can be checked as pictures. */
public final class DesktopGl implements Gl {
    private final int w, h;
    /** Skips the drawing while time is only being moved forward. */
    public boolean skip;

    public DesktopGl(int w, int h) { System.load(System.getProperty("ashore.shim")); this.w = w; this.h = h; init(w, h); }

    static native void init(int w, int h);
    static native void read(byte[] out);
    static native int prog(String v, String f, String[] a);
    static native int uni(int p, String n);
    static native void useP(int p);
    static native void u4(int l, int n, float[] a);
    static native void u1(int l, float a);
    static native void um(int l, float[] a);
    static native void samp(int l, int u);
    static native int buf(int b, float[] a, int n);
    static native int ibuf(short[] a, int n);
    static native void del(int b);
    static native void bindB(int b, int[] s, int row, boolean per);
    static native void tris(int f, int n);
    static native void itris(int b, int f, int n);
    static native void strip(int v, int n);
    static native int tex(int w, int h, int ch, byte[] a, boolean s);
    static native void bindT(int u, int t);
    static native void delT(int t);
    static native void dtarg(int n, int[] o);
    static native void canv(int w, int h, int[] k, boolean d, int[] o);
    static native void fcanv(int[] c);
    static native void mip(int t);
    static native void readT(int t, int w, int h, byte[] o);
    static native void intoT(int t);
    static native void view(int w, int h);
    static native void clr(float r, float g, float b);
    static native void dep(boolean t, boolean w);
    static native void bln(int m);

    public BufferedImage image() {
        byte[] b = new byte[w * h * 4]; read(b); BufferedImage im = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB); int[] row = new int[w];
        for (int y = 0; y < h; y++) { for (int x = 0, o = (h - 1 - y) * w * 4; x < w; x++, o += 4) row[x] = (b[o] & 255) << 16 | (b[o + 1] & 255) << 8 | (b[o + 2] & 255); im.setRGB(0, y, w, 1, row, 0, w); }
        return im;
    }

    public int program(String v, String f, String[] a) { return prog(v, f, a); }
    public int uniform(int p, String n) { return uni(p, n); }
    public void use(int p) { useP(p); }
    public void set1(int l, float a) { u1(l, a); }
    public void set4(int l, float a, float b, float c, float d) { u4(l, 1, new float[]{a, b, c, d}); }
    public void set4v(int l, int n, float[] v) { u4(l, n, v); }
    public void setMatrix(int l, float[] m) { um(l, m); }
    public void sampler(int l, int u) { samp(l, u); }
    public int buffer(float[] d, int n, boolean dyn) { return buf(-1, d, n); }
    public void update(int b, float[] d, int n) { buf(b, d, n); }
    static native void pat(int b, float[] a, int n);
    public void patch(int b, float[] d, int n) { pat(b, d, n); }
    public int places(short[] d, int n) { return ibuf(d, n); }
    public void delete(int b) { del(b); }
    public void bind(int b, int[] s, int row, boolean per) { bindB(b, s, row, per); }
    public void triangles(int f, int n) { if (!skip) tris(f, n); }
    public void triangles(int b, int f, int n) { if (!skip) itris(b, f, n); }
    public void strips(int v, int n) { if (!skip && n > 0) strip(v, n); }
    public int texture(int w, int h, int ch, byte[] d, boolean s) { return tex(w, h, ch, d, s); }
    public void bindTexture(int u, int t) { bindT(u, t); }
    public void freeTexture(int t) { delT(t); }
    public int[] depthTarget(int n) { int[] o = new int[2]; dtarg(n, o); return o; }
    public int[] canvas(int w, int h, int[] k, boolean d) { int[] o = new int[k.length + 2]; canv(w, h, k, d, o); return o; }
    public void freeCanvas(int[] c) { fcanv(c); }
    public void mips(int t) { mip(t); }
    private int askT = -1, askW, askH;
    public void ask(int t, int w, int h) { askT = t; askW = w; askH = h; }
    public boolean answer(byte[] o) { if (askT < 0) return false; readT(askT, askW, askH, o); askT = -1; return true; }
    public void into(int t) { intoT(t); }
    public void viewport(int w, int h) { view(w, h); }
    public void clear(float r, float g, float b) { if (!skip) clr(r, g, b); }
    public void depth(boolean t, boolean w) { dep(t, w); }
    public void blend(int m) { bln(m); }
}
