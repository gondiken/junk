package ashore.gfx;

/** Everybody in the game: bodies, joints, faces and recorded movement, read from people.bin and clips.bin. */
public final class People {
    public static final int PELVIS = 0, SPINE = 1, CHEST = 2, NECK = 3, HEAD = 4, CLAV_L = 5, ARM_L = 6, FORE_L = 7, HAND_L = 8, FING_L = 9, CLAV_R = 10, ARM_R = 11, FORE_R = 12, HAND_R = 13, FING_R = 14, THIGH_L = 15, SHIN_L = 16, FOOT_L = 17, THIGH_R = 18, SHIN_R = 19, FOOT_R = 20, FLAP = 21, TAIL = 25, N = 26;
    public static final int BLINK = 0, FEAR = 1, ANGER = 2, JOY = 3, SAD = 4, FACES = 5;

    /** The shape of one kind of person. */
    public static final class Shape { public String name; public final float[] joint = new float[N * 3]; Body body; public Body body() { return body; } float[] vd, sd; float tall; }
    public static final class Clip { public String name; public int n; public float way, sec; public float[] v; }

    private final Shape[] shapes; private final Clip[] clips;
    private byte[] b; private int o;

    public People(Files f) {
        b = f.file("people.bin"); o = 0; int n = u16(), bones = u16(); if (bones != N) throw new IllegalStateException("bones"); shapes = new Shape[n]; for (int i = 0; i < n; i++) shapes[i] = shape();
        b = f.file("clips.bin"); o = 0; clips = new Clip[u16()]; for (int i = 0; i < clips.length; i++) { Clip c = clips[i] = new Clip(); c.name = text(8); c.n = u16(); c.way = f32(); c.sec = f32(); c.v = i16(c.n * 57, 12000); } b = null;
    }
    public Shape shape(String name) { for (Shape s : shapes) if (s.name.equals(name)) return s; throw new IllegalArgumentException(name); }
    public Clip clip(String name) { for (Clip c : clips) if (c.name.equals(name)) return c; throw new IllegalArgumentException(name); }

    private int u8() { return b[o++] & 255; }
    private int u16() { return u8() << 8 | u8(); }
    private float f32() { return Float.intBitsToFloat(u16() << 16 | u16()); }
    private String text(int n) { StringBuilder s = new StringBuilder(); for (int i = 0; i < n; i++) s.append((char) u8()); return s.toString().trim(); }
    private float[] i16(int n, float k) { float[] a = new float[n]; for (int i = 0; i < n; i++) a[i] = (short) u16() / k; return a; }
    private float[] i8(int n) { float[] a = new float[n]; for (int i = 0; i < n; i++) a[i] = b[o++] / 127f; return a; }
    private int[] bytes(int n) { int[] a = new int[n]; for (int i = 0; i < n; i++) a[i] = u8(); return a; }

    private Shape shape() {
        Shape s = new Shape(); s.name = text(12); int nv = u16(), nt = u16(), ne = u16(), np = u16(); for (int i = 0; i < N * 3; i++) s.joint[i] = f32(); Body d = s.body = new Body(true);
        float[] p = i16(nv * 3, 12000), m = i8(nv * 3); int[] sl = bytes(nv), bi = bytes(nv * 4), bw = bytes(nv * 4); s.vd = i16(nv * 3 * FACES, 100000);
        d.verts = new float[nv * 11]; for (int i = 0; i < nv; i++) { int k = i * 11; for (int j = 0; j < 3; j++) { d.verts[k + j] = p[i * 3 + j]; d.verts[k + 3 + j] = m[i * 3 + j]; } d.verts[k + 6] = sl[i]; pack(bi, bw, i, d.verts, k + 7); s.tall = Math.max(s.tall, p[i * 3 + 1]); }
        d.tris = new short[nt * 3]; d.nTris = nt; for (int i = 0; i < nt * 3; i++) d.tris[i] = (short) u16();
        int[] e = new int[ne * 2]; for (int i = 0; i < e.length; i++) e[i] = u16(); float[] fa = i8(ne * 3), fb = i8(ne * 3); d.edges = new float[ne * 17]; d.nEdges = ne;
        for (int i = 0; i < ne; i++) { int k = i * 17; for (int j = 0; j < 3; j++) { d.edges[k + j] = p[e[i * 2] * 3 + j]; d.edges[k + 3 + j] = p[e[i * 2 + 1] * 3 + j]; d.edges[k + 6 + j] = fa[i * 3 + j]; d.edges[k + 9 + j] = fb[i * 3 + j]; } pack(bi, bw, e[i * 2], d.edges, k + 13); }
        p = i16(np * 3, 12000); m = i8(np * 3); float[] t = i8(np * 3); sl = bytes(np); int[] c = bytes(np * 3), z = bytes(np); bi = bytes(np * 4); bw = bytes(np * 4); s.sd = i16(np * 3 * FACES, 100000); d.strokes = new float[np * 17]; d.nStrokes = np;
        for (int i = 0; i < np; i++) { int k = i * 17; for (int j = 0; j < 3; j++) { d.strokes[k + j] = p[i * 3 + j]; d.strokes[k + 3 + j] = m[i * 3 + j]; d.strokes[k + 6 + j] = t[i * 3 + j]; } d.strokes[k + 9] = sl[i]; d.strokes[k + 10] = c[i * 3] + c[i * 3 + 1] * 256 + c[i * 3 + 2] * 65536; d.strokes[k + 11] = z[i] / 100f; d.strokes[k + 12] = (i + .5f) / np; pack(bi, bw, i, d.strokes, k + 13); }
        d.width = .034f * s.tall / 1.72f; d.reach = s.tall; return s;
    }
    private static void pack(int[] bi, int[] bw, int i, float[] o, int k) { o[k] = bi[i * 4] + bi[i * 4 + 1] * 64 + bi[i * 4 + 2] * 4096 + bi[i * 4 + 3] * 262144; for (int j = 0; j < 3; j++) o[k + 1 + j] = bw[i * 4 + j] / 255f; if (bw[i * 4 + 3] == 0) o[k + 1] = 1 - o[k + 2] - o[k + 3]; }

    /** A body of its own for somebody whose face moves by itself; the others share one. */
    public static Body own(Shape s) { Body a = s.body, b = new Body(true); b.verts = a.verts.clone(); b.strokes = a.strokes.clone(); b.edges = a.edges; b.tris = a.tris; b.nTris = a.nTris; b.nEdges = a.nEdges; b.nStrokes = a.nStrokes; b.width = a.width; b.reach = a.reach; return b; }
    /** Moves the face: how much of each expression. */
    public static void face(Shape s, Body b, float[] w) {
        move(s.body.verts, b.verts, 11, s.vd, w); move(s.body.strokes, b.strokes, 17, s.sd, w); b.changed();
    }
    private static void move(float[] from, float[] to, int st, float[] d, float[] w) { for (int i = 0, k = 0; k < from.length; i++, k += st) for (int j = 0; j < 3; j++) { float x = from[k + j]; for (int e = 0; e < FACES; e++) if (w[e] != 0) x += d[(i * FACES + e) * 3 + j] * w[e]; to[k + j] = x; } }
}
