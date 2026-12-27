package far.gfx;

import java.util.*;

/**
 * Looks at the skin and the clothes themselves, as the picture shows them, and not at the joints underneath: how far each stretch of
 * them that spans two bones is pulled out of the length it was modelled with. Whatever goes wrong inside, a neck drawn out, a shoulder
 * pulled off, a knee folded flat, shows here.
 */
public final class Skin {
    private static final int MANY = 260;
    public static final String[] PARTS = {"neck", "trunk", "shoulder", "elbow", "wrist", "hip", "knee", "ankle"};
    private final float[][] v = new float[PARTS.length][];
    private final float[] a = new float[3], b = new float[3], all = new float[MANY];

    private static int part(int p, int q) {
        int a = Math.min(p, q), b = Math.max(p, q);
        if (a > 12 && a < 21) a -= 8; if (b > 12 && b < 21) b -= 8;
        if (a > b) { int t = a; a = b; b = t; }
        if (a >= 21 || b >= 21) return -1;
        if (b == Body.HEAD || b == Body.NECK) return 0;
        if (b <= Body.CHEST) return 1;
        if (b == Body.UARM || b == Body.CLAV) return 2;
        if (b == Body.FARM) return 3;
        if (b == Body.HAND) return 4;
        if (b == Body.THIGH) return 5;
        if (b == Body.SHIN) return 6;
        return b == Body.FOOT ? 7 : -1;
    }

    public Skin(Body body) {
        List<List<float[]>> found = new ArrayList<List<float[]>>();
        for (String s : PARTS) found.add(new ArrayList<float[]>());
        for (Map.Entry<String, Body.Piece> e : body.pieces.entrySet()) {
            Body.Piece p = e.getValue();
            int n = 20;
            for (int t = 0; t + 2 < p.f.length; t += 3) for (int c = 0; c < 3; c++) {
                int i = (p.f[t + c] & 0xFFFF) * n, j = (p.f[t + (c + 1) % 3] & 0xFFFF) * n;
                float dx = p.v[i] - p.v[j], dy = p.v[i + 1] - p.v[j + 1], dz = p.v[i + 2] - p.v[j + 2], l = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
                if (l < 0.012f || p.v[i + 1] < p.v[j + 1]) continue;
                int[] two = most(p.v, i, j);
                int k = part(two[0], two[1]);
                if (two[0] == two[1] || k < 0) continue;
                float[] q = new float[23];
                System.arraycopy(p.v, i, q, 0, 3); System.arraycopy(p.v, i + 6, q, 3, 8); System.arraycopy(p.v, j, q, 11, 3); System.arraycopy(p.v, j + 6, q, 14, 8); q[22] = l;
                found.get(k).add(q);
            }
        }
        Random r = new Random(7);
        for (int k = 0; k < PARTS.length; k++) {
            List<float[]> f = found.get(k);
            Collections.shuffle(f, r);
            int m = Math.min(MANY, f.size());
            v[k] = new float[m * 23];
            for (int i = 0; i < m; i++) System.arraycopy(f.get(i), 0, v[k], i * 23, 23);
        }
    }

    /** The two bones that pull hardest at the ends of an edge. */
    private static int[] most(float[] v, int i, int j) {
        float[] w = new float[32];
        for (int c = 0; c < 4; c++) { w[(int) v[i + 6 + c]] += v[i + 10 + c]; w[(int) v[j + 6 + c]] += v[j + 10 + c]; }
        int a = 0, b = -1;
        for (int k = 1; k < 32; k++) if (w[k] > w[a]) a = k;
        for (int k = 0; k < 32; k++) if (k != a && w[k] > 0.12f && (b < 0 || w[k] > w[b])) b = k;
        return new int[]{a, b < 0 ? a : b};
    }

    private static void spot(float[] m, float[] v, int o, float[] to) {
        float x = 0, y = 0, z = 0;
        for (int c = 0; c < 4; c++) {
            float w = v[o + 7 + c];
            if (w == 0) continue;
            int e = (int) v[o + 3 + c] * 12;
            x += w * (m[e] * v[o] + m[e + 1] * v[o + 1] + m[e + 2] * v[o + 2] + m[e + 3]);
            y += w * (m[e + 4] * v[o] + m[e + 5] * v[o + 1] + m[e + 6] * v[o + 2] + m[e + 7]);
            z += w * (m[e + 8] * v[o] + m[e + 9] * v[o + 1] + m[e + 10] * v[o + 2] + m[e + 11]);
        }
        to[0] = x; to[1] = y; to[2] = z;
    }

    /** How long the most drawn out tenth of a part is, against how long it should be. */
    public float pulled(float[] m, int k) {
        int n = v[k].length / 23;
        if (n < 10) return 1;
        for (int i = 0; i < n; i++) {
            spot(m, v[k], i * 23, a); spot(m, v[k], i * 23 + 11, b);
            all[i] = (float) Math.sqrt((a[0] - b[0]) * (a[0] - b[0]) + (a[1] - b[1]) * (a[1] - b[1]) + (a[2] - b[2]) * (a[2] - b[2])) / v[k][i * 23 + 22];
        }
        Arrays.sort(all, 0, n);
        return all[n * 9 / 10];
    }
}
