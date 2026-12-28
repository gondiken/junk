package heist.gfx;

/** The bodies one sees through and recorded movement, read from people.bin and clips.bin. */
public final class People {
    public static final int PELVIS = 0, SPINE = 1, CHEST = 2, NECK = 3, HEAD = 4, CLAV_L = 5, ARM_L = 6, FORE_L = 7, HAND_L = 8, FING_L = 9, CLAV_R = 10, ARM_R = 11, FORE_R = 12, HAND_R = 13, FING_R = 14, THIGH_L = 15, SHIN_L = 16, FOOT_L = 17, THIGH_R = 18, SHIN_R = 19, FOOT_R = 20, N = 21;

    public static final class Shape { public String name; public final float[] joint = new float[N * 3]; float[] v; short[] t; int vb, ib; Gl owner; public float tall;
        void ready(Gl gl) { if (owner == gl) return; owner = gl; vb = gl.buffer(v, v.length, false); ib = gl.places(t, t.length); } }
    public static final class Clip { public String name; public int n; public float way, sec; public float[] v; }

    public final Shape[] shapes; private final Clip[] clips; private byte[] b; private int o;

    public People(Files f) {
        Rig.ELBOWS = f.file("elbows.bin");
        b = f.file("people.bin"); o = 0; shapes = new Shape[u16()]; for (int i = 0; i < shapes.length; i++) shapes[i] = shape();
        b = f.file("clips.bin"); o = 0; clips = new Clip[u16()]; for (int i = 0; i < clips.length; i++) { Clip c = clips[i] = new Clip(); c.name = text(8); c.n = u16(); c.way = f32(); c.sec = f32(); c.v = new float[c.n * 57]; for (int k = 0; k < c.v.length; k++) c.v[k] = (short) u16() / 12000f; } b = null;
    }
    public Clip clip(String name) { for (Clip c : clips) if (c.name.equals(name)) return c; throw new IllegalArgumentException(name); }
    private int u8() { return b[o++] & 255; }
    private int u16() { return u8() << 8 | u8(); }
    private float f32() { return Float.intBitsToFloat(u16() << 16 | u16()); }
    private String text(int n) { StringBuilder s = new StringBuilder(); for (int i = 0; i < n; i++) s.append((char) u8()); return s.toString().trim(); }
    /** x y z, way out, stuff, half thickness, bone, bone, share of the first */
    static final int[] LAYOUT = {3, 3, 2, 3};
    private Shape shape() {
        Shape s = new Shape(); s.name = text(8); int nv = u16(), nt = u16(); for (int i = 0; i < N * 3; i++) s.joint[i] = f32(); s.v = new float[nv * 11];
        for (int i = 0; i < nv * 3; i++) { float q = (short) u16() / 12000f; s.v[i / 3 * 11 + i % 3] = q; if (i % 3 == 1) s.tall = Math.max(s.tall, q); } for (int i = 0; i < nv * 3; i++) s.v[i / 3 * 11 + 3 + i % 3] = b[o++] / 127f;
        for (int i = 0; i < nv; i++) s.v[i * 11 + 6] = u8(); for (int i = 0; i < nv; i++) s.v[i * 11 + 7] = u16() / 200000f; for (int i = 0; i < nv * 2; i++) s.v[i / 2 * 11 + 8 + i % 2] = u8(); for (int i = 0; i < nv; i++) s.v[i * 11 + 10] = u8() / 255f;
        s.t = new short[nt * 3]; for (int i = 0; i < nt * 3; i++) s.t[i] = (short) u16(); return s;
    }
}
