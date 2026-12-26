package hoop.desktop;

import java.awt.image.BufferedImage;
import hoop.gfx.Gl;

/** The game's drawing on a desktop, without a window, so that frames can be checked as pictures. */
public class DesktopGl implements Gl {
    private final int w, h;
    /** Leaves out the drawing itself while time is only being moved forward. */
    public boolean skip;

    public DesktopGl(int w, int h) {
        System.load(System.getProperty("shim"));
        this.w = w;
        this.h = h;
        init(w, h);
    }

    static native void init(int w, int h);
    static native void read(byte[] out);
    static native int prog(String v, String f, String[] a);
    static native int uni(int p, String n);
    static native void useP(int p);
    static native void u2(int l, float a, float b);
    static native void u4(int l, float a, float b, float c, float d);
    static native void ui(int l, int u);
    static native int buf();
    static native int tex(int w, int h, byte[] a, boolean rep);
    static native void bindT(int u, int t);
    static native void tgt(int w, int h, int[] out);
    static native void drop(int f, int t);
    static native void intoT(int f);
    static native void view(int w, int h);
    static native void clr(float r, float g, float b, float a);
    static native void bln(int m);
    static native void sht(int m);
    static native void win(int x, int y, int w, int h);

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

    /** A phone has no drawing at hand while it handles a finger or a button; a desktop would not notice. */
    private static void drawing() {
        boolean game = false;
        for (StackTraceElement e : new Throwable().getStackTrace()) {
            if (!e.getClassName().equals("hoop.game.App")) continue;
            String m = e.getMethodName();
            if (m.equals("frame") || m.equals("created") || m.equals("resized")) return;
            game = true;
        }
        if (game) throw new IllegalStateException("Drawing outside a picture: fails on a phone");
    }

    public int program(String v, String f, String[] a) { drawing(); return prog(v, f, a); }
    public int uniform(int p, String n) { return uni(p, n); }
    public void use(int p) { drawing(); useP(p); }
    public void set2(int l, float a, float b) { u2(l, a, b); }
    public void set4(int l, float a, float b, float c, float d) { u4(l, a, b, c, d); }
    public void sampler(int l, int u) { ui(l, u); }
    public int buffer() { drawing(); return buf(); }
    public void draw(int b, float[] d, int n, int[] s, short[] c, int m) { if (!skip) drawN(b, d, n, s, c, m); }
    static native void drawN(int b, float[] a, int n, int[] s, short[] c, int m);
    public int texture(int w, int h, byte[] d, boolean rep) { drawing(); return tex(w, h, d, rep); }
    public void bindTexture(int u, int t) { bindT(u, t); }
    public int[] target(int w, int h) { drawing(); int[] o = new int[2]; tgt(w, h, o); return o; }
    public void dropTarget(int[] t) { drawing(); drop(t[0], t[1]); }
    public void into(int[] t) { intoT(t == null ? -1 : t[0]); }
    public void viewport(int w, int h) { view(w, h); }
    public void clear(float r, float g, float b, float a) { clr(r, g, b, a); }
    public void blend(int m) { bln(m); }
    public void sheet(int m) { sht(m); }
    public void window(int x, int y, int w, int h) { win(x, y, w, h); }
}
