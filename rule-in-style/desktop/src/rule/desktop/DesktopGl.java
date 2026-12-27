package rule.desktop;

import java.awt.image.BufferedImage;
import rule.gfx.Gl;

/** The game's renderer on a desktop, without a window, so that frames can be looked at as pictures. */
public final class DesktopGl implements Gl {
    private final int w, h;
    /** Leaves out drawing on the screen while time is only being moved on. */
    public boolean skip;
    private boolean screen = true;

    public DesktopGl(int w, int h) {
        System.load(System.getProperty("rule.shim"));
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
    static native void targ(int w, int h, int[] o);
    static native void delT(int f, int t);
    static native void delTex(int t);
    static native void renewT(int t, int w, int y, int rows, int[] d);
    static native void rep(int t);
    static native void bindT(int u, int t);
    static native void intoT(int f, int w, int h);
    static native void clr(float r, float g, float b, float a);
    static native void quad(int[] d, int n);
    static native void mip(int t);
    static native int fld(int w, int h);
    static native void renewF(int t, int w, int h, float[] a);
    static native int keepB(int b, int[] d, int n);
    static native void keptB(int b, int n);
    static native void forgetB(int b);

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
            if (!e.getClassName().equals("rule.game.App")) continue;
            String m = e.getMethodName();
            if (m.equals("frame") || m.equals("created") || m.equals("resized")) return;
            game = true;
        }
        if (game) throw new IllegalStateException("Drawing outside a picture: fails on a phone");
    }

    public int program(String v, String f) { drawing(); return prog(v, f); }
    public int uniform(int p, String n) { return uni(p, n); }
    public void use(int p) { useP(p); }
    public void set4(int l, float a, float b, float c, float d) { if (l >= 0) u4(l, a, b, c, d); }
    public void setSampler(int l, int u) { u1i(l, u); }
    public int texture(int w, int h, byte[] d, boolean m) { drawing(); return tex(w, h, d, m); }
    public int[] target(int w, int h) { int[] o = new int[2]; targ(w, h, o); intoT(-1, 0, 0); return o; }
    public void delete(int[] t) { delT(t[0], t[1]); }
    public void deleteTexture(int t) { drawing(); delTex(t); }
    public void renew(int t, int w, int y, int rows, int[] d) { drawing(); renewT(t, w, y, rows, d); }
    public void mips(int t) { mip(t); }
    public int field(int w, int h) { drawing(); return fld(w, h); }
    public void renewField(int t, int w, int h, float[] a) { drawing(); renewF(t, w, h, a); }
    public int keep(int b, int[] d, int n) { drawing(); return keepB(b, d, n); }
    public void kept(int b, int n) { if (!skip || !screen) keptB(b, n); }
    public void forget(int b) { drawing(); forgetB(b); }
    public void repeat(int t) { rep(t); }
    public void bind(int u, int t) { bindT(u, t); }
    public void into(int f, int w, int h) { screen = f < 0; intoT(f, w, h); }
    public void clear(float r, float g, float b, float a) { if (!skip || !screen) clr(r, g, b, a); }
    public void quads(int[] d, int n) { if (!skip || !screen) quad(d, n); }
}
