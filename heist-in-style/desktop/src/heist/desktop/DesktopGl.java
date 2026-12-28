package heist.desktop;

import heist.gfx.Gl;
import java.awt.image.BufferedImage;

/** The game's renderer on a desktop, without a window, so frames can be checked as pictures. */
public final class DesktopGl implements Gl {
    private final int w, h;
    /** Skips the drawing while time is only being moved forward. */ public boolean skip;
    /** Counts what is drawn. */ public int calls, corners;
    /** True only while a frame is drawn: making pictures or buffers from anywhere else would fail on a phone. */ public static Thread owner;

    public DesktopGl(int w, int h) { System.load(System.getProperty("heist.shim")); this.w = w; this.h = h; init(w, h); owner = Thread.currentThread(); }
    private static void here() { if (Thread.currentThread() != owner) throw new IllegalStateException("graphics from another thread"); }

    static native void init(int w, int h);
    static native void read(byte[] out);
    static native int prog(String v, String f, String[] a);
    static native int uni(int p, String n);
    static native void useP(int p);
    static native void u4(int l, int n, float[] a);
    static native void samp(int l, int u);
    static native int buf(int b, float[] a, int n);
    static native int ibuf(short[] a, int n);
    static native void del(int b);
    static native void bindB(int b, int[] s);
    static native void tris(int f, int n);
    static native void itris(int b, int f, int n);
    static native int tex(int w, int h, int ch, byte[] a, boolean s);
    static native void bindT(int u, int t);
    static native void filmN(int w, int h, int n, int[] o);
    static native void dropN(int a, int b, int t, int r);
    static native void exposeN(int a, int w, int h);
    static native void developN(int a, int b, int w, int h);
    static native void screenN(int w, int h, float r, float g, float b);
    static native void bln(int m);

    public BufferedImage image() {
        byte[] b = new byte[w * h * 4]; read(b); BufferedImage im = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB); int[] row = new int[w];
        for (int y = 0; y < h; y++) { for (int x = 0, o = (h - 1 - y) * w * 4; x < w; x++, o += 4) row[x] = (b[o] & 255) << 16 | (b[o + 1] & 255) << 8 | (b[o + 2] & 255); im.setRGB(0, y, w, 1, row, 0, w); }
        return im;
    }
    public void save(String name) { try { java.io.File f = new java.io.File(name); if (name.endsWith(".png")) { javax.imageio.ImageIO.write(image(), "png", f); return; }
        javax.imageio.ImageWriter q = javax.imageio.ImageIO.getImageWritersByFormatName("jpg").next(); javax.imageio.ImageWriteParam p = q.getDefaultWriteParam(); p.setCompressionMode(2); p.setCompressionQuality(.92f); f.delete(); javax.imageio.stream.ImageOutputStream o = javax.imageio.ImageIO.createImageOutputStream(f); q.setOutput(o); q.write(null, new javax.imageio.IIOImage(image(), null, null), p); o.close(); } catch (java.io.IOException e) { throw new RuntimeException(e); } }

    public int program(String v, String f, String[] a) { here(); return prog(v, f, a); }
    public int uniform(int p, String n) { return uni(p, n); }
    public void use(int p) { useP(p); }
    public void set4(int l, float a, float b, float c, float d) { u4(l, 1, new float[]{a, b, c, d}); }
    public void set4v(int l, int n, float[] v) { u4(l, n, v); }
    public void sampler(int l, int u) { samp(l, u); }
    public int buffer(float[] d, int n, boolean dyn) { here(); return buf(-1, d, n); }
    public void update(int b, float[] d, int n) { buf(b, d, n); }
    public int places(short[] d, int n) { here(); return ibuf(d, n); }
    public void delete(int b) { del(b); }
    public void bind(int b, int[] s) { bindB(b, s); }
    public void triangles(int f, int n) { if (!skip) { tris(f, n); calls++; corners += n; } }
    public void triangles(int b, int f, int n) { if (!skip) { itris(b, f, n); calls++; corners += n; } }
    public int texture(int w, int h, int ch, byte[] d, boolean s) { here(); return tex(w, h, ch, d, s); }
    public void bindTexture(int u, int t) { bindT(u, t); }
    public int[] film(int w, int h, int n) { here(); int[] o = new int[4]; filmN(w, h, n, o); return o; }
    public void dropFilm(int[] f) { dropN(f[0], f[1], f[2], f[3]); }
    public void expose(int[] f, int w, int h) { if (!skip) exposeN(f[0], w, h); }
    public void develop(int[] f, int w, int h) { if (!skip) developN(f[0], f[1], w, h); }
    public void screen(int w, int h, float r, float g, float b) { if (!skip) screenN(w, h, r, g, b); }
    public void blend(int m) { bln(m); }
}
