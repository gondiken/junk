package qc.gfx;

import java.io.DataInputStream;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

/** The sculpted parts: two bodies with their clothes and hair, and the racket. Made by art/people (see its README). */
public final class Models {
    /** Materials, in the order the asset uses. */
    public static final int SKIN = 0, SHIRT = 1, BOTTOM = 2, SOCK = 3, SHOE = 4, SOLE = 5, OUTSOLE = 6, ACCENT = 7, LACE = 8, HAIR = 9, EYE = 10,
            BROW = 11, CLOTH = 12, LASH = 13, FRAME = 14, GRIP = 15, BUTT = 16, STRINGS = 17, FELT = 18, MATERIALS = 19;

    public static final class Piece {
        public int n;
        public short[] p, uv;             // position in 1/16000 m, uv in 1/16000
        public byte[] mat, ao, e, bone, weight;
        public int[] f;                   // triangle corners
        public byte[][] morph;            // position changes in 1/127 of the scale
        public float[] morphScale;
    }

    public static final class Body {
        public final Map<String, float[]> joints = new HashMap<String, float[]>();
        public final Map<String, Piece> pieces = new HashMap<String, Piece>();
    }

    public static Body male, female;
    public static Piece racket, strings;

    private Models() {}

    public static synchronized void load() {
        if (racket != null) return;
        DataInputStream in = Assets.open("models.bin");
        try {
            in.readUnsignedByte();
            male = body(in);
            female = body(in);
            in.readUnsignedByte();
            name(in);
            Piece r = piece(in);
            name(in);
            strings = piece(in);
            racket = r;
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    private static String name(DataInputStream in) throws IOException {
        byte[] b = new byte[in.readUnsignedByte()];
        in.readFully(b);
        return new String(b, "US-ASCII");
    }

    private static Body body(DataInputStream in) throws IOException {
        Body b = new Body();
        int n = in.readUnsignedByte();
        for (int i = 0; i < n; i++) b.joints.put(name(in), new float[]{in.readFloat(), in.readFloat(), in.readFloat()});
        n = in.readUnsignedByte();
        for (int i = 0; i < n; i++) b.pieces.put(name(in), piece(in));
        return b;
    }

    /** Values are stored as differences, column after column, with high and low bytes apart. */
    private static byte[] bytes(DataInputStream in, int n, int columns) throws IOException {
        byte[] d = new byte[n * columns], o = new byte[n * columns];
        in.readFully(d);
        int v = 0, k = 0;
        for (int c = 0; c < columns; c++) for (int i = 0; i < n; i++) o[i * columns + c] = (byte) (v += d[k++]);
        return o;
    }

    private static short[] shorts(DataInputStream in, int n, int columns) throws IOException {
        int m = n * columns, v = 0, k = 0;
        byte[] d = new byte[m * 2];
        in.readFully(d);
        short[] o = new short[m];
        for (int c = 0; c < columns; c++)
            for (int i = 0; i < n; i++, k++) o[i * columns + c] = (short) (v += (d[k] & 255) << 8 | d[k + m] & 255);
        return o;
    }

    private static Piece piece(DataInputStream in) throws IOException {
        Piece p = new Piece();
        p.n = in.readUnsignedShort();
        int f = in.readInt(), morphs = in.readUnsignedByte();
        p.p = shorts(in, p.n, 3);
        p.mat = bytes(in, p.n, 1);
        p.ao = bytes(in, p.n, 1);
        p.e = bytes(in, p.n, 1);
        p.uv = shorts(in, p.n, 2);
        p.bone = bytes(in, p.n, 4);
        p.weight = bytes(in, p.n, 4);
        short[] a = shorts(in, f, 1), b = shorts(in, f, 1), c = shorts(in, f, 1);
        p.f = new int[f * 3];
        for (int i = 0; i < f; i++) {
            int q = a[i] & 65535;
            p.f[i * 3] = q;
            p.f[i * 3 + 1] = q + b[i] & 65535;
            p.f[i * 3 + 2] = q + c[i] & 65535;
        }
        p.morph = new byte[morphs][];
        p.morphScale = new float[morphs];
        for (int i = 0; i < morphs; i++) {
            p.morphScale[i] = in.readFloat();
            p.morph[i] = bytes(in, p.n, 3);
        }
        return p;
    }

    /** Collects pieces into one indexed mesh ready for the graphics chip. */
    public static final class Builder {
        public static final int STRIDE = 16;
        public static final int[] LAYOUT = {3, 3, 4, 2, 4};
        public float[] v = new float[STRIDE * 30000];
        public short[] f = new short[90000];
        public int n, faces; // vertices, index entries

        /** face: strength of each morph, or null. */
        public void add(Piece p, float[] face) {
            if ((n + p.n) * STRIDE > v.length) v = java.util.Arrays.copyOf(v, Math.max(v.length * 3 / 2, (n + p.n) * STRIDE));
            if (faces + p.f.length > f.length) f = java.util.Arrays.copyOf(f, Math.max(f.length * 3 / 2, faces + p.f.length));
            int base = n;
            for (int i = 0; i < p.n; i++) {
                int o = (base + i) * STRIDE;
                for (int k = 0; k < 3; k++) {
                    float q = p.p[i * 3 + k] / 16000f;
                    if (face != null) for (int m = 0; m < p.morph.length; m++) q += p.morph[m][i * 3 + k] / 127f * p.morphScale[m] * face[m];
                    v[o + k] = q;
                    v[o + 3 + k] = 0;
                }
                v[o + 6] = p.mat[i];
                v[o + 7] = (p.ao[i] & 255) / 255f;
                v[o + 8] = (p.e[i] & 255) / 255f;
                v[o + 9] = 0;
                v[o + 10] = p.uv[i * 2] / 16000f;
                v[o + 11] = p.uv[i * 2 + 1] / 16000f;
                for (int k = 0; k < 4; k++) v[o + 12 + k] = p.bone[i * 4 + k] + (p.weight[i * 4 + k] & 255) / 255f * 0.95f;
            }
            for (int i = 0; i < p.f.length; i += 3) {
                int a = (base + p.f[i]) * STRIDE, b = (base + p.f[i + 1]) * STRIDE, c = (base + p.f[i + 2]) * STRIDE;
                float ux = v[b] - v[a], uy = v[b + 1] - v[a + 1], uz = v[b + 2] - v[a + 2], wx = v[c] - v[a], wy = v[c + 1] - v[a + 1], wz = v[c + 2] - v[a + 2];
                float nx = uy * wz - uz * wy, ny = uz * wx - ux * wz, nz = ux * wy - uy * wx;
                for (int k = 0; k < 3; k++) {
                    int o = k == 0 ? a : k == 1 ? b : c;
                    v[o + 3] += nx; v[o + 4] += ny; v[o + 5] += nz;
                    f[faces++] = (short) (base + p.f[i + k]);
                }
            }
            for (int i = base; i < base + p.n; i++) {
                int o = i * STRIDE;
                float l = (float) Math.sqrt(v[o + 3] * v[o + 3] + v[o + 4] * v[o + 4] + v[o + 5] * v[o + 5]) + 1e-12f;
                v[o + 3] /= l; v[o + 4] /= l; v[o + 5] /= l;
            }
            n += p.n;
        }
    }
}
