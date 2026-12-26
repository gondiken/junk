package sis.sim;

/** One kind of solid thing: convex pieces around its centre of mass. */
public final class Shape {
    /** Corners of each piece, x and y in turn, anticlockwise. */
    public final float[][] piece, normal;
    /** Middle and reach of each piece. */
    public final float[] mx, my, mr;
    public final float area, inertia, reach;
    /** Where the centre of mass lies in the coordinates the pieces were given in. */
    public final float cx, cy;

    public Shape(float[][] raw) { this(raw, Float.NaN, 0, 0, 0); }

    /** Pieces may overlap, so the true area, spin inertia per area and centre can be given instead of added up. */
    public Shape(float[][] raw, float givenArea, float givenInertia, float givenX, float givenY) {
        double a = 0, x = 0, y = 0, in = 0;
        for (float[] p : raw) {
            int n = p.length / 2;
            for (int i = 0; i < n; i++) {
                int j = (i + 1) % n;
                double c = p[2 * i] * p[2 * j + 1] - p[2 * j] * p[2 * i + 1];
                a += c / 2;
                x += c * (p[2 * i] + p[2 * j]) / 6;
                y += c * (p[2 * i + 1] + p[2 * j + 1]) / 6;
                in += c * (sq(p, i, i) + sq(p, i, j) + sq(p, j, j)) / 12;
            }
        }
        x /= a; y /= a;
        in = in / a - x * x - y * y;
        if (!Float.isNaN(givenArea)) { a = givenArea; in = givenInertia; x = givenX; y = givenY; }
        area = (float) a; inertia = (float) in; cx = (float) x; cy = (float) y;
        int k = raw.length;
        piece = new float[k][]; normal = new float[k][]; mx = new float[k]; my = new float[k]; mr = new float[k];
        float far = 0;
        for (int s = 0; s < k; s++) {
            int n = raw[s].length / 2;
            float[] p = piece[s] = new float[2 * n], q = normal[s] = new float[2 * n];
            for (int i = 0; i < n; i++) {
                p[2 * i] = raw[s][2 * i] - cx;
                p[2 * i + 1] = raw[s][2 * i + 1] - cy;
                mx[s] += p[2 * i] / n;
                my[s] += p[2 * i + 1] / n;
                far = Math.max(far, len(p[2 * i], p[2 * i + 1]));
            }
            for (int i = 0; i < n; i++) {
                int j = (i + 1) % n;
                float ex = p[2 * j] - p[2 * i], ey = p[2 * j + 1] - p[2 * i + 1], l = len(ex, ey);
                q[2 * i] = ey / l;
                q[2 * i + 1] = -ex / l;
                mr[s] = Math.max(mr[s], len(p[2 * i] - mx[s], p[2 * i + 1] - my[s]));
            }
        }
        reach = far;
    }

    private static double sq(float[] p, int i, int j) { return p[2 * i] * p[2 * j] + p[2 * i + 1] * p[2 * j + 1]; }
    static float len(float x, float y) { return (float) Math.sqrt(x * x + y * y); }
}
