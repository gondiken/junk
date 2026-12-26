package tub.desktop;

import java.awt.image.BufferedImage;
import tub.gfx.Gl;

/** The game's renderer on a desktop, without a window, so that frames can be looked at as pictures. */
public final class DesktopGl implements Gl {
    private final int w, h;
    /** Leaves out drawing on the screen while time is only being moved on. */
    public boolean skip;

    public DesktopGl(int w, int h) {
        System.load(System.getProperty("tub.shim"));
        this.w = w;
        this.h = h;
        init(w, h);
    }

    static native void init(int w, int h);
    static native void read(byte[] out);
    static native int prog(String v, String f);
    static native int uni(int p, String n);
    static native void useP(int p);
    static native void u4(int l, float a, float b, float c, float d);
    static native void u1i(int l, int u);
    static native int tex(int w, int h, byte[] a, boolean m);
    static native void delTex(int t);
    static native void rep(int t);
    static native void bindT(int u, int t);
    static native void clr(float r, float g, float b, float a);
    static native int canv(int w, int h);
    static native void into2(boolean c);
    static native void quad(int[] d, int n);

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

    public int program(String v, String f) { return prog(v, f); }
    public int uniform(int p, String n) { return uni(p, n); }
    public void use(int p) { useP(p); }
    public void set4(int l, float a, float b, float c, float d) { if (l >= 0) u4(l, a, b, c, d); }
    public void setSampler(int l, int u) { u1i(l, u); }
    public int texture(int w, int h, byte[] d, boolean m) { return tex(w, h, d, m); }
    public void deleteTexture(int t) { delTex(t); }
    public void repeat(int t) { rep(t); }
    public void bind(int u, int t) { bindT(u, t); }
    public int canvas(int w, int h) { return canv(w, h); }
    public void into(boolean c) { into2(c); }
    public void clear(float r, float g, float b, float a) { if (!skip) clr(r, g, b, a); }
    public void quads(int[] d, int n) { if (!skip) quad(d, n); }
}
