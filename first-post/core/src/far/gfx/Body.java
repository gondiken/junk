package far.gfx;

import java.io.*;
import java.util.HashMap;
import java.util.Map;

/** The modelled people: two bodies in football kit with boots and hair, each in a full and a light version. Made by art/people. */
public final class Body {
    /** Bones; add LEFT for the left limb. */
    public static final int PELVIS = 0, SPINE = 1, CHEST = 2, NECK = 3, HEAD = 4, CLAV = 5, UARM = 6, FARM = 7, HAND = 8, THIGH = 9, SHIN = 10, FOOT = 11, TOE = 12, LEFT = 8, BONES = 21;
    static final int SKIN = 0, ARM = 1, HANDS = 2, SHIRT = 3, SHORTS = 4, SOCK = 5, BOOT = 6, SOLE = 7, STUD = 8, ACCENT = 9, LACE = 10, HAIR = 11, EYE = 12, BROW = 13, CLOTH = 14, PEAK = 15, MATERIALS = 16;
    static final int FACES = 11;
    static final int[] LAYOUT = {3, 3, 4, 4, 4, 2};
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
            if (buf < 0) { buf = gl.buffer(v, v.length, false); idx = gl.indices(f); }
            gl.bind(buf, LAYOUT);
        }
        void draw(Gl gl) { bind(gl); gl.drawIndexed(idx, f.length); }
    }

    /** Where every joint is in the modelled stance, and a few more places. */
    final float[][] rest = new float[BONES][];
    final float[] finger, eye, top;
    final Map<String, Piece> pieces = new HashMap<String, Piece>();
    private final Map<Integer, Piece> heads = new HashMap<Integer, Piece>();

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
        for (int n = in.readUnsignedByte(); n > 0; n--) { String k = name(in); pieces.put(k, piece(in)); }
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
        q.morph = new float[k][];
        for (int i = 0; i < k; i++) {
            float g = in.readFloat() / 127;
            byte[] d = bytes(in, n * 3);
            q.morph[i] = new float[n * 3];
            for (int c = 0; c < 3; c++) for (int r = 0; r < n; r++) q.morph[i][r * 3 + c] = d[c * n + r] * g;
        }
        return q;
    }

    private static final String[] FACE = {"head", "eyes", "brows"};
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
            q.v = b.v.clone();
            float[] mix = mix(l.face);
            for (int k = 0; k < b.morph.length; k++) if (mix[k] != 0) for (int r = 0, n = q.v.length / STRIDE; r < n; r++) for (int c = 0; c < 3; c++) q.v[r * STRIDE + c] += b.morph[k][r * 3 + c] * mix[k];
            heads.put(key, q);
        }
        return q;
    }
    static final int PARTS = 9;

    /** A face from a number: the last digit leans it towards where people come from, the rest shapes nose, jaw and cheeks. */
    private static float[] mix(int face) {
        float[] m = new float[FACES];
        int k = face % 10, r = face / 10;
        if (k < 3) m[k] = 1.5f; else if (k < 6) { m[k - 3] = 0.9f; m[(k + 1) % 3] = 0.5f; }
        for (int i = 0; i < 3; i++) { r = r * 73 + 41; m[3 + (r >> 3 & 7)] += 0.35f + (r & 7) * 0.09f; }
        return m;
    }
}
