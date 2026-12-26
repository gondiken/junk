package bone.desktop;

import java.awt.image.BufferedImage;
import bone.gfx.Gl;

/** The game's drawing on a desktop, without a window, so that frames can be checked as pictures. */
public final class DesktopGl implements Gl {
    private final int w, h;
    /** Leaves out the drawing itself while time is only being moved forward. */
    public boolean skip;
    public int draws, corners;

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
    static native void u1(int l, float a);
    static native void u4(int l, int n, float[] a);
    static native void um(int l, float[] a);
    static native void ui(int l, int u);
    static native int buf(int b, float[] a, int n);
    static native int ibuf(int[] a);
    static native void del(int b);
    static native void bindB(int b, int first, int[] s, boolean per);
    static native void unb(int first);
    static native void arr(int m, int f, int n);
    static native void idx(int b, int n, int k);
    static native int tex(int w, int h, int layers, byte[] a, boolean rep, boolean mips);
    static native void pat(int t, int y, int w, int h, byte[] a);
    static native void bindT(int u, int t, boolean array);
    static native void delT(int t);
    static native void tgt(int w, int h, int[] out);
    static native void intoT(int f);
    static native void view(int w, int h);
    static native void clr(float r, float g, float b);
    static native void clrD();
    static native void dep(boolean t, boolean w);
    static native void ofs(float a);
    static native void cul(boolean o);
    static native void bln(int m);
    static native void onc(boolean m);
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

    /** A phone has no drawing at hand while it handles a finger or a button; a desktop would not notice. */
    private static void drawing() {
        boolean game = false;
        for (StackTraceElement e : new Throwable().getStackTrace()) {
            if (!e.getClassName().equals("bone.game.App")) continue;
            String m = e.getMethodName();
            if (m.equals("frame") || m.equals("created") || m.equals("resized")) return;
            game = true;
        }
        if (game) throw new IllegalStateException("Drawing outside a picture: fails on a phone");
    }

    public int program(String v, String f, String[] a) { drawing(); return prog(v, f, a); }
    public int uniform(int p, String n) { return uni(p, n); }
    public void use(int p) { drawing(); useP(p); }
    public void set1(int l, float a) { u1(l, a); }
    public void set4(int l, float a, float b, float c, float d) { u4(l, 1, new float[]{a, b, c, d}); }
    public void set4v(int l, int n, float[] v) { u4(l, n, v); }
    public void setMatrix(int l, float[] m) { um(l, m); }
    public void sampler(int l, int u) { ui(l, u); }
    public int buffer(float[] d, int n, boolean ch) { drawing(); return buf(-1, d, n); }
    public void update(int b, float[] d, int n) { buf(b, d, n); }
    public int indices(int[] d) { drawing(); return ibuf(d); }
    public void delete(int b) { drawing(); del(b); }
    public void bind(int b, int first, int[] s, boolean per) { bindB(b, first, s, per); }
    public void unbind(int first) { unb(first); }
    private boolean count(int n) { draws++; corners += n; return !skip; }
    public void triangles(int f, int n) { if (count(n)) arr(0, f, n); }
    public void strip(int f, int n) { if (count(n * 3)) arr(1, f, n); }
    public void indexed(int b, int n, int k) { if (count(n * Math.max(1, k))) idx(b, n, k); }
    public int texture(int w, int h, int l, byte[] d, boolean rep, boolean mips) { drawing(); return tex(w, h, l, d, rep, mips); }
    public void patch(int t, int y, int w, int h, byte[] a) { drawing(); pat(t, y, w, h, a); }
    public void bindTexture(int u, int t, boolean ar) { bindT(u, t, ar); }
    public void deleteTexture(int t) { drawing(); delT(t); }
    public int[] target(int w, int h) { drawing(); int[] o = new int[4]; tgt(w, h, o); return o; }
    public void dropTarget(int[] t) { drawing(); delT(t[1]); delT(t[2]); }
    /** Whether the screen itself has depth and stencil: only what the game asks the phone for, less with -Dbare=true. */
    private static final boolean BARE = Boolean.getBoolean("bare"), DEPTH = !BARE && SCREEN_DEPTH >= 16, STENCIL = !BARE && SCREEN_STENCIL >= 8;
    private boolean screen = true;
    public void into(int[] t) { screen = t == null; intoT(t == null ? -1 : t[0]); }
    public void viewport(int w, int h) { view(w, h); }
    public void clear(float r, float g, float b) { draws = corners = 0; clr(r, g, b); }
    public void clearDepth() { clrD(); }
    public void depth(boolean t, boolean w) { dep(t && (DEPTH || !screen), w); }
    public void offset(float a) { ofs(a); }
    public void cull(boolean on) { cul(on); }
    public void blend(int m) { bln(m); }
    public void once(boolean on) { onc(on && (STENCIL || !screen)); }
    public void band(int y, int h) { bnd(y, h); }
}
