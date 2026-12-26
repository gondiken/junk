package dive.desktop;

import dive.gfx.Gl;
import java.awt.image.BufferedImage;

/** The game's renderer on a desktop, without a window, so that frames can be looked at as pictures. */
public final class DesktopGl implements Gl {
    private final int w, h;
    /** Leaves out drawing while time is only being moved on. */
    public boolean skip;
    public int calls, corners;

    public DesktopGl(int w, int h) {
        System.load(System.getProperty("dive.shim"));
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
    static native int tex(int w, int h, byte[] a);
    static native void sheetN(int w, int h, int[] out);
    static native void delS(int t, int f);
    static native void ontoN(int f, int w, int h);
    static native void bindT(int u, int t);
    static native void clr(float r, float g, float b);
    static native void bandN(int a, int b);
    static native void paintN(int[] d, int n);
    static native void solidN(float[] d, int n);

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
    public int texture(int w, int h, byte[] d) { return tex(w, h, d); }
    public int[] sheet(int w, int h) { int[] o = new int[2]; sheetN(w, h, o); return o; }
    public void deleteSheet(int[] s) { delS(s[0], s[1]); }
    public void onto(int[] s, int w, int h) { ontoN(s == null ? -1 : s[1], w, h); }
    public void bind(int u, int t) { bindT(u, t); }
    public void clear(float r, float g, float b) { if (!skip) clr(r, g, b); }
    public void band(int a, int b) { bandN(a, b); }
    public void paint(int[] d, int n) { if (!skip) { calls++; corners += n; paintN(d, n); } }
    public void solid(float[] d, int n) { if (!skip) { calls++; solidN(d, n); } }
}
