package far.desktop;

import far.gfx.Body;
import java.io.*;
import java.nio.file.*;

/**
 * What real people have been seen to do with an arm or a leg: a few ten thousand attitudes out of 1,242 recordings of the Carnegie Mellon
 * motion capture database (walking, sport, dancing, falling, getting up), none of which had a hand in how our players move. An attitude is
 * where the upper half points as seen from the trunk, where the lower half points, and which way the joint between them bends. Whoever holds
 * a limb as nobody ever did is not a person, whatever our own rules for joints say. Packed by art/motion/people.py.
 */
final class People {
    /** Further than FAR from anything ever seen happens to one recording in a hundred when it is held against all the others; ODD to one in a thousand. */
    static final float FAR = 0.36f, ODD = 0.60f;
    private static final int D = 9;
    private final float[][] tree = new float[2][];
    private final int[][] cut = new int[2][];
    private final float[] q = new float[D];

    People() throws IOException {
        DataInputStream in = new DataInputStream(new BufferedInputStream(Files.newInputStream(Paths.get("desktop/people/limbs.bin"))));
        for (int k = 0; k < 2; k++) {
            int n = in.readInt();
            byte[] b = new byte[n * D];
            in.readFully(b);
            float[] v = new float[n * D];
            for (int i = 0; i < v.length; i++) v[i] = b[i] / 120f;
            tree[k] = v; cut[k] = new int[n];
            build(k, 0, n);
        }
        in.close();
    }

    private void swap(float[] v, int a, int b) { if (a != b) for (int c = 0; c < D; c++) { float t = v[a * D + c]; v[a * D + c] = v[b * D + c]; v[b * D + c] = t; } }

    /** A tree in place: the middle one of a stretch parts the rest along the way they differ most. */
    private void build(int k, int lo, int hi) {
        if (hi - lo < 2) return;
        float[] v = tree[k];
        int c = 0;
        float most = -1;
        for (int d = 0; d < D; d++) { float a = 9, b = -9; for (int i = lo; i < hi; i++) { a = Math.min(a, v[i * D + d]); b = Math.max(b, v[i * D + d]); } if (b - a > most) { most = b - a; c = d; } }
        int m = (lo + hi) / 2, l = lo, h = hi - 1;
        while (l < h) {
            float p = v[(l + h) / 2 * D + c];
            int i = l, j = h;
            while (i <= j) { while (v[i * D + c] < p) i++; while (v[j * D + c] > p) j--; if (i <= j) swap(v, i++, j--); }
            if (m <= j) h = j; else if (m >= i) l = i; else break;
        }
        cut[k][m] = c;
        build(k, lo, m); build(k, m + 1, hi);
    }

    private float near(int k, int lo, int hi, float best) {
        if (lo >= hi) return best;
        int m = (lo + hi) / 2;
        float[] v = tree[k];
        float s = 0;
        for (int c = 0; c < D && s < best; c++) { float e = v[m * D + c] - q[c]; s += e * e; }
        best = Math.min(best, s);
        if (hi - lo < 2) return best;
        float e = q[cut[k][m]] - v[m * D + cut[k][m]];
        best = e < 0 ? near(k, lo, m, best) : near(k, m + 1, hi, best);
        return e * e < best ? e < 0 ? near(k, m + 1, hi, best) : near(k, lo, m, best) : best;
    }

    /** How far a limb is from the nearest attitude anybody was seen in; joints as Flesh.joints gives them, bones as they are drawn. */
    float far(float[] m, float[] j, boolean leg, int side) {
        int o = side * Body.LEFT, up = (leg ? Body.THIGH : Body.UARM) + o, t = (leg ? Body.PELVIS : Body.CHEST) * 12;
        float k = (float) Math.sqrt(m[t] * m[t] + m[t + 4] * m[t + 4] + m[t + 8] * m[t + 8]), d = side == 0 ? 1 : -1;
        for (int h = 0; h < 2; h++) {
            float x = j[(up + h + 1) * 3] - j[(up + h) * 3], y = j[(up + h + 1) * 3 + 1] - j[(up + h) * 3 + 1], z = j[(up + h + 1) * 3 + 2] - j[(up + h) * 3 + 2], l = (float) Math.sqrt(x * x + y * y + z * z);
            for (int c = 0; c < 3; c++) q[h * 3 + c] = (m[t + c] * x + m[t + 4 + c] * y + m[t + 8 + c] * z) / (k * l) * (c == 0 ? d : 1);
        }
        float x = q[1] * q[5] - q[2] * q[4], y = q[2] * q[3] - q[0] * q[5], z = q[0] * q[4] - q[1] * q[3], l = (float) Math.sqrt(x * x + y * y + z * z) + 1e-6f, w = Math.min(1, l * 1.4f) * 0.8f / l;
        q[6] = x * w; q[7] = y * w; q[8] = z * w;
        int kind = leg ? 0 : 1;
        return (float) Math.sqrt(near(kind, 0, cut[kind].length, 9));
    }

    /** How far the front of a thigh is turned about its own length, in degrees, from where it would be if the leg had been swung straight there. */
    static float wrung(float[] m, Body b, int side) { return (float) Math.toDegrees(Math.abs(b.wrung(m, side))); }
}
