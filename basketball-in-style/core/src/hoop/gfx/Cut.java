package hoop.gfx;

import java.util.ArrayList;

/** A shape cut out of paper: one or more closed outlines and the triangles that fill them. */
public final class Cut {
    /** Outline points; every outline runs counter-clockwise, holes the other way. */
    public final float[] x, y;
    /** Where each outline ends. */
    public final int[] end;
    public final int[] tri;

    public Cut(float[] x, float[] y, int[] end, int[] tri) {
        this.x = x;
        this.y = y;
        this.end = end;
        this.tri = tri;
    }

    private float half = -1;

    /** How far it reaches to either side of its middle. */
    public float half() {
        if (half < 0) for (float q : x) half = Math.max(half, Math.abs(q));
        return half;
    }

    /** Straight cuts between points given as x, y, x, y... */
    public static Cut of(float... p) {
        int n = p.length / 2;
        float a = 0;
        for (int i = 0, j = n - 1; i < n; j = i++) a += p[j * 2] * p[i * 2 + 1] - p[i * 2] * p[j * 2 + 1];
        float[] x = new float[n], y = new float[n];
        for (int i = 0; i < n; i++) {
            int k = a > 0 ? i : n - 1 - i;
            x[i] = p[k * 2];
            y[i] = p[k * 2 + 1];
        }
        return new Cut(x, y, new int[]{n}, fill(x, y));
    }

    /** A flowing cut through the points; steps is how many short snips the scissors make between two of them. */
    public static Cut curve(int steps, float... p) {
        int n = p.length / 2;
        float[] o = new float[n * steps * 2];
        for (int i = 0, k = 0; i < n; i++) {
            int a = (i + n - 1) % n, b = i, c = (i + 1) % n, d = (i + 2) % n;
            for (int s = 0; s < steps; s++) {
                float t = s / (float) steps;
                for (int e = 0; e < 2; e++) {
                    float pa = p[a * 2 + e], pb = p[b * 2 + e], pc = p[c * 2 + e], pd = p[d * 2 + e];
                    o[k++] = pb + 0.5f * t * (pc - pa + t * (2 * pa - 5 * pb + 4 * pc - pd + t * (3 * (pb - pc) + pd - pa)));
                }
            }
        }
        return of(o);
    }

    /** A round snipped with n cuts, a little uneven, as by hand. */
    public static Cut round(int n, float rx, float ry, float uneven, int seed) {
        float[] p = new float[n * 2];
        for (int i = 0; i < n; i++) {
            float a = (i + 0.25f * uneven * (hoop.M.hash(i, seed) - 0.5f) * 4) * 2 * hoop.M.PI / n, k = 1 + uneven * (hoop.M.hash(i, seed + 9) - 0.5f) * 0.2f;
            p[i * 2] = hoop.M.cos(a) * rx * k;
            p[i * 2 + 1] = hoop.M.sin(a) * ry * k;
        }
        return of(p);
    }

    /** A sheet with four slightly crooked cuts, w by h, centred. */
    public static Cut sheet(float w, float h, float crooked, int seed) {
        float[] p = {-w / 2, -h / 2, w / 2, -h / 2, w / 2, h / 2, -w / 2, h / 2};
        for (int i = 0; i < 8; i++) p[i] += (hoop.M.hash(i, seed) - 0.5f) * 2 * crooked;
        return of(p);
    }

    /** Cuts the corners off a list of outline points one by one. */
    private static int[] fill(float[] x, float[] y) {
        int n = x.length;
        ArrayList<Integer> left = new ArrayList<Integer>();
        for (int i = 0; i < n; i++) left.add(i);
        int[] t = new int[(n - 2) * 3];
        int k = 0, guard = 0;
        for (int i = 0; left.size() > 3 && guard < n * n; guard++) {
            int m = left.size(), a = left.get((i + m - 1) % m), b = left.get(i % m), c = left.get((i + 1) % m);
            if (corner(x, y, a, b, c, left)) {
                t[k++] = a;
                t[k++] = b;
                t[k++] = c;
                left.remove(i % m);
                i++;
            } else i++;
            i %= left.size();
        }
        if (left.size() == 3) for (int q : left) t[k++] = q;
        return k == t.length ? t : java.util.Arrays.copyOf(t, k);
    }

    private static float side(float[] x, float[] y, int a, int b, int c) { return (x[b] - x[a]) * (y[c] - y[a]) - (x[c] - x[a]) * (y[b] - y[a]); }

    private static boolean corner(float[] x, float[] y, int a, int b, int c, ArrayList<Integer> left) {
        if (side(x, y, a, b, c) <= 0) return false;
        for (int p : left)
            if (p != a && p != b && p != c && side(x, y, a, b, p) >= 0 && side(x, y, b, c, p) >= 0 && side(x, y, c, a, p) >= 0) return false;
        return true;
    }

    public Cut scaled(float sx, float sy) {
        float[] p = new float[x.length * 2];
        for (int i = 0; i < x.length; i++) {
            p[i * 2] = x[i] * sx;
            p[i * 2 + 1] = y[i] * sy;
        }
        return of(p);
    }
}
