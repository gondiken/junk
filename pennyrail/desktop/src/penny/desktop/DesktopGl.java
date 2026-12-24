package penny.desktop;

import penny.gfx.Gl;
import penny.gfx.Picture;

/** The renderer's graphics calls on a computer without a screen. */
final class DesktopGl implements Gl {
    static native void init(int w, int h);
    static native void read(byte[] out);
    private static native int prog(String v, String f, String[] a);
    private static native int uni(int p, String n);
    private static native void useP(int p);
    private static native void u1(int l, float a);
    private static native void u3(int l, float a, float b, float c);
    private static native void u4(int l, float a, float b, float c, float d);
    private static native void um(int l, float[] m);
    private static native void u1i(int l, int u);
    private static native int buf(float[] d);
    private static native void delB(int b);
    private static native void tris(int b, int n);
    private static native int tex(int w, int h, int k, byte[] d, boolean r);
    private static native void delT(int t);
    private static native void bindT(int u, int t);
    private static native void targ(int s, int[] o);
    private static native void to(int f, int w, int h);
    private static native void clr(float r, float g, float b);
    private static native void clrD();
    private static native void md(int b, boolean t, boolean w);

    static int draws, corners;
    /** Moves the game on without drawing, for the frames nobody looks at. */
    static boolean quiet;

    @Override public int program(String v, String f, String[] a) { return prog(v, f, a); }
    @Override public int uniform(int p, String n) { return uni(p, n); }
    @Override public void use(int p) { useP(p); }
    @Override public void set1(int l, float a) { u1(l, a); }
    @Override public void set2(int l, float a, float b) { }
    @Override public void set3(int l, float a, float b, float c) { u3(l, a, b, c); }
    @Override public void set4(int l, float a, float b, float c, float d) { u4(l, a, b, c, d); }
    @Override public void matrix(int l, float[] m) { um(l, m); }
    @Override public void sampler(int l, int u) { u1i(l, u); }
    @Override public int buffer(float[] d) { return buf(d); }
    @Override public void deleteBuffer(int b) { delB(b); }
    @Override public void draw(int b, int n) { draws++; corners += n; if (!quiet) tris(b, n); }
    @Override public int texture(Picture p, boolean r) { return tex(p.w, p.h, p.channels, p.data, r); }
    @Override public void delete(int t) { delT(t); }
    @Override public void bind(int u, int t) { bindT(u, t); }
    @Override public int[] target(int s) { int[] o = new int[2]; targ(s, o); return o; }
    @Override public void into(int f, int w, int h) { to(f, w, h); }
    @Override public void clear(float r, float g, float b) { if (!quiet) clr(r, g, b); }
    @Override public void clearDepth() { if (!quiet) clrD(); }
    @Override public void mode(int b, boolean t, boolean w) { md(b, t, w); }
}
