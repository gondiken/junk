package far.gfx;

import java.io.*;
import java.util.HashMap;
import java.util.Map;

/** The modelled people: two bodies in football kit with boots and hair, each in a full and a light version. Made by art/people. */
public final class Body {
    /** Bones; add LEFT for the left limb. The fingers follow at the end, two joints of the right hand and then two of the left. */
    public static final int PELVIS = 0, SPINE = 1, CHEST = 2, NECK = 3, HEAD = 4, CLAV = 5, UARM = 6, FARM = 7, HAND = 8, THIGH = 9, SHIN = 10, FOOT = 11, TOE = 12, LEFT = 8, FINGERS = 21, BONES = 25;
    static final int SKIN = 0, ARM = 1, HANDS = 2, SHIRT = 3, SHORTS = 4, SOCK = 5, BOOT = 6, SOLE = 7, STUD = 8, ACCENT = 9, LACE = 10, HAIR = 11, EYE = 12, BROW = 13, CLOTH = 14, PEAK = 15, TEETH = 16, LASH = 17, MATERIALS = 18;
    static final int FACES = 11;
    /** After whose face it is come the things a face does: blink, smile, cheer, look sad, strain. */
    private static final int MOODS = 5;
    static final int[] LAYOUT = {3, 3, 4, 4, 4, 2}, LIVELY = {3, 3, 4, 4, 4, 2, 3, 3, 3, 3, 3};
    private static final int STRIDE = 20;
    private static final String[] NAMES = {"PELVIS", "SPINE", "CHEST", "NECK", "HEAD", "CLAV", "UARM", "FARM", "HAND", "THIGH", "SHIN", "FOOT", "TOE"};

    static final class Piece {
        /** Everything the shader wants, point by point. */
        float[] v;
        short[] f;
        /** Changes of place for each way a face can differ. */
        float[][] morph;
        int buf = -1, idx = -1;

        void bind(Gl gl) {
            if (buf < 0) { float[] d = live == null ? v : woven(); buf = gl.buffer(d, d.length, false); idx = gl.indices(f); }
            gl.bind(buf, live == null ? LAYOUT : LIVELY);
        }
        /** Changes of place for each thing a face does, or null. */
        float[][] live;

        private float[] woven() {
            int n = v.length / STRIDE, s = STRIDE + 3 * MOODS;
            float[] d = new float[n * s];
            for (int i = 0; i < n; i++) {
                System.arraycopy(v, i * STRIDE, d, i * s, STRIDE);
                for (int k = 0; k < MOODS; k++) System.arraycopy(live[k], i * 3, d, i * s + STRIDE + k * 3, 3);
            }
            return d;
        }
        void draw(Gl gl) { bind(gl); gl.drawIndexed(idx, f.length); }
    }

    /** Where every joint is in the modelled stance, and a few more places. */
    final float[][] rest = new float[BONES][];
    /** For each limb, row by row, along it, across it on the side it bends to, and its hinge, in the modelled stance; see Motion. */
    final float[][] frame = new float[BONES][];
    final float[] finger, eye, top;
    /** What the fingers of each hand close about. */
    final float[][] hinge = new float[2][], palm = new float[2][], point = new float[2][];
    private final float[][] thumb = new float[2][];
    private final float hand;
    final Map<String, Piece> pieces = new HashMap<String, Piece>();
    private final Map<Integer, Piece> heads = new HashMap<Integer, Piece>();

    /** How far a thigh is wrung about its own length, for checks. */
    public float wrung(float[] m, int side) { return Habit.wrung(m, this, side, null); }

    /** The packed file; read from the folder of assets when nobody has set it. */
    public static byte[] file;
    private static Body man, woman;

    public static synchronized Body of(boolean her) {
        if (man == null) try {
            InputStream s = file != null ? new ByteArrayInputStream(file) : new BufferedInputStream(new FileInputStream("assets/people.bin"));
            DataInputStream in = new DataInputStream(s);
            Body m = new Body(in);
            woman = new Body(in);
            man = m;
            in.close();
            file = null;
        } catch (IOException e) { throw new RuntimeException(e); }
        return her ? woman : man;
    }

    private Body(DataInputStream in) throws IOException {
        Map<String, float[]> j = new HashMap<String, float[]>();
        for (int n = in.readUnsignedByte(); n > 0; n--) { String k = name(in); j.put(k, new float[]{in.readFloat(), in.readFloat(), in.readFloat()}); }
        for (int i = 0; i < NAMES.length; i++) { rest[i] = j.get(NAMES[i]); if (i >= CLAV) rest[i + LEFT] = j.get(NAMES[i] + "2"); }
        finger = j.get("FINGER"); eye = j.get("EYE"); top = j.get("TOP");
        float[] h = rest[HAND], d = {finger[0] - h[0], finger[1] - h[1], finger[2] - h[2]}, p = {-0.606f, -0.775f, 0.17f};
        float l = (float) Math.sqrt(d[0] * d[0] + d[1] * d[1] + d[2] * d[2]), q = 0;
        for (int c = 0; c < 3; c++) { d[c] /= l; q += p[c] * d[c]; }
        for (int c = 0; c < 3; c++) p[c] -= d[c] * q;
        q = (float) Math.sqrt(p[0] * p[0] + p[1] * p[1] + p[2] * p[2]);
        hand = l / 0.1267f;
        for (int s = 0; s < 2; s++) {
            float m = s == 0 ? 1 : -1;
            palm[s] = new float[]{p[0] / q * m, p[1] / q, p[2] / q};
            point[s] = new float[]{d[0] * m, d[1], d[2]};
            float[] a = {(d[1] * p[2] - d[2] * p[1]) / q, (d[2] * p[0] - d[0] * p[2]) / q, (d[0] * p[1] - d[1] * p[0]) / q};
            thumb[s] = new float[]{a[0] * m, a[1], a[2]};
            // Mirrored, a turn goes the other way about.
            hinge[s] = new float[]{a[0], a[1] * m, a[2] * m};
            for (int f = 0; f < 2; f++) {
                float on = (f == 0 ? 0.122f : 0.162f) * hand, deep = (f == 0 ? 0.006f : 0.010f) * hand;
                float[] w = rest[HAND + s * LEFT];
                rest[FINGERS + s * 2 + f] = new float[]{w[0] + (d[0] * on + p[0] / q * deep) * m, w[1] + d[1] * on + p[1] / q * deep, w[2] + d[2] * on + p[2] / q * deep};
            }
        }
        for (int n = in.readUnsignedByte(); n > 0; n--) { String k = name(in); pieces.put(k, piece(in)); fingers(pieces.get(k).v); }
    }

    private static float soft(float a, float b, float x) { float t = Math.max(0, Math.min(1, (x - a) / (b - a))); return t * t * (3 - 2 * t); }

    /** The model's hands are of one piece; what lies beyond the knuckles is given to the finger joints here, thumbs apart. */
    private void fingers(float[] v) {
        for (int o = 0; o < v.length; o += STRIDE) {
            if ((int) (v[o + 18] + 0.5f) != HANDS) continue;
            // Thumbs were marked when the body was made.
            boolean apart = v[o + 14] < -0.4f;
            v[o + 14] = 0;
            if (apart) continue;
            int s = v[o] > 0 ? 0 : 1;
            float on = 0, by = 0;
            for (int c = 0; c < 3; c++) { float e = v[o + c] - rest[HAND + s * LEFT][c]; on += e * point[s][c]; by += e * thumb[s][c]; }
            on /= hand; by /= hand;
            // The knuckles run back towards the little finger.
            if (by < 0) on -= by * 0.45f;
            float a = soft(0.108f, 0.134f, on), b = soft(0.150f, 0.174f, on);
            if (a <= 0) continue;
            v[o + 6] = HAND + s * LEFT; v[o + 7] = FINGERS + s * 2; v[o + 8] = FINGERS + s * 2 + 1; v[o + 9] = 0;
            v[o + 10] = 1 - a; v[o + 11] = a * (1 - b); v[o + 12] = a * b; v[o + 13] = 0;
        }
    }

    private static String name(DataInputStream in) throws IOException {
        byte[] b = new byte[in.readUnsignedByte()];
        in.readFully(b);
        return new String(b, "US-ASCII");
    }

    /** Values are stored as differences, column after column. */
    private static byte[] bytes(DataInputStream in, int n) throws IOException {
        byte[] d = new byte[n];
        in.readFully(d);
        int v = 0;
        for (int i = 0; i < n; i++) d[i] = (byte) (v += d[i]);
        return d;
    }

    private static short[] shorts(DataInputStream in, int n) throws IOException {
        byte[] d = new byte[n * 2];
        in.readFully(d);
        short[] o = new short[n];
        int v = 0;
        for (int i = 0; i < n; i++) o[i] = (short) (v += (d[i] & 255) << 8 | d[n + i] & 255);
        return o;
    }

    private static Piece piece(DataInputStream in) throws IOException {
        int n = in.readUnsignedShort(), t = in.readUnsignedShort(), k = in.readUnsignedByte();
        short[] p = shorts(in, n * 3);
        byte[] nr = bytes(in, n * 3), m = bytes(in, n), ao = bytes(in, n), e = bytes(in, n);
        short[] uv = shorts(in, n * 2), s = shorts(in, n);
        byte[] b = bytes(in, n * 4), w = bytes(in, n * 4);
        short[] a0 = shorts(in, t), a1 = shorts(in, t), a2 = shorts(in, t);
        Piece q = new Piece();
        float[] v = q.v = new float[n * STRIDE];
        for (int i = 0; i < n; i++) {
            int o = i * STRIDE;
            float sum = 0;
            for (int c = 0; c < 4; c++) sum += w[c * n + i] & 255;
            for (int c = 0; c < 3; c++) { v[o + c] = p[c * n + i] / 16000f; v[o + 3 + c] = nr[c * n + i] / 127f; }
            for (int c = 0; c < 4; c++) { v[o + 6 + c] = b[c * n + i]; v[o + 10 + c] = (w[c * n + i] & 255) / sum; }
            v[o + 14] = uv[i] / 16000f; v[o + 15] = uv[n + i] / 16000f; v[o + 16] = (ao[i] & 255) / 255f; v[o + 17] = (e[i] & 255) / 255f;
            v[o + 18] = m[i]; v[o + 19] = s[i] / 16000f;
        }
        q.f = new short[t * 3];
        for (int i = 0; i < t; i++) { q.f[i * 3] = a0[i]; q.f[i * 3 + 1] = (short) (a0[i] + a1[i]); q.f[i * 3 + 2] = (short) (a0[i] + a2[i]); }
        float[][] all = new float[k][];
        for (int i = 0; i < k; i++) {
            float g = in.readFloat() / 127;
            byte[] d = bytes(in, n * 3);
            all[i] = new float[n * 3];
            for (int c = 0; c < 3; c++) for (int r = 0; r < n; r++) all[i][r * 3 + c] = d[c * n + r] * g;
        }
        q.morph = java.util.Arrays.copyOf(all, Math.min(k, FACES));
        if (k > FACES) q.live = java.util.Arrays.copyOfRange(all, FACES, FACES + MOODS);
        return q;
    }

    private static final String[] FACE = {"head", "eyes", "brows", "lashes", "teeth"};
    private static final String[] HAIRS = {"short", "curly", "bun", "tail", "crop", "quiff", "cap", "band", "bob"};
    private static final String[] KIT = {"limbs", "shirt", "shorts", "boots", "socks"};

    static int kits() { return KIT.length; }

    /** One part of somebody: the kit and limbs everybody shares, then hair, then a head of their own. */
    Piece part(int i, int lod, Look l) {
        if (i < KIT.length) return pieces.get(KIT[i] + lod);
        i -= KIT.length;
        if (i == 0) return pieces.get("hair_" + HAIRS[l.style] + lod);
        i--;
        if (i >= FACE.length) return null;
        Piece b = pieces.get(FACE[i] + lod);
        if (lod == 1) return b;
        int key = l.face * 8 + i;
        Piece q = heads.get(key);
        if (q == null) {
            q = new Piece();
            q.f = b.f;
            q.live = b.live;
            q.v = b.v.clone();
            float[] mix = mix(l.face);
            for (int k = 0; k < b.morph.length; k++) if (mix[k] != 0) for (int r = 0, n = q.v.length / STRIDE; r < n; r++) for (int c = 0; c < 3; c++) q.v[r * STRIDE + c] += b.morph[k][r * 3 + c] * mix[k];
            heads.put(key, q);
        }
        return q;
    }
    static final int PARTS = 11;

    /** Where the top of the head is, for somebody posed like this. */
    /** Where a joint is in the body at rest. */
    public float[] joint(int j) { return rest[j]; }
    public void crown(float[] m, float[] o) { for (int c = 0; c < 3; c++) { int e = HEAD * 12 + c * 4; o[c] = m[e] * top[0] + m[e + 1] * top[1] + m[e + 2] * top[2] + m[e + 3]; } }

    /** A face from a number: the last digit leans it towards where people come from, the rest shapes nose, jaw and cheeks. */
    private static float[] mix(int face) {
        float[] m = new float[FACES];
        int k = face % 10, r = face / 10;
        if (k < 3) m[k] = 1.1f; else if (k < 6) { m[k - 3] = 0.7f; m[(k + 1) % 3] = 0.4f; }
        for (int i = 0; i < 3; i++) { r = r * 73 + 41; m[3 + (r >> 3 & 7)] += 0.25f + (r & 7) * 0.06f; }
        return m;
    }
}
