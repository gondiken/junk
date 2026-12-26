package wax.gfx;

import wax.sim.U;

/** Collects solid shapes for one frame. Everything has a ground dye, a pattern with a second dye, and an area number. */
public final class Ink {
    private static final int[] SIZES = {3, 3, 2, 4, 4};
    private static final int STRIDE = 16;
    private final Gl g;
    private float[] v = new float[STRIDE * 30000];
    private int n;
    private int buffer = -1;

    /** The dyes, pattern and area for what is added next. */
    public final float[] a = new float[3], b = new float[3];
    public float pattern = -1, area = 1;

    public Ink(Gl g) { this.g = g; }

    public void clear() { n = 0; }
    public int count() { return n / STRIDE; }

    public Ink dye(float r, float s, float t) {
        a[0] = r;
        a[1] = s;
        a[2] = t;
        pattern = -1;
        return this;
    }

    public Ink dye(float[] d) { return dye(d[0], d[1], d[2]); }

    public Ink with(int pattern, float r, float s, float t) {
        this.pattern = pattern;
        b[0] = r;
        b[1] = s;
        b[2] = t;
        return this;
    }

    public Ink with(int pattern, float[] d) { return with(pattern, d[0], d[1], d[2]); }

    public Ink area(float n) {
        area = n;
        return this;
    }

    public void corner(float x, float y, float z, float nx, float ny, float nz, float s, float t) {
        if (n + STRIDE > v.length) v = java.util.Arrays.copyOf(v, v.length * 2);
        float[] o = v;
        int i = n;
        o[i] = x;
        o[i + 1] = y;
        o[i + 2] = z;
        o[i + 3] = nx;
        o[i + 4] = ny;
        o[i + 5] = nz;
        o[i + 6] = s;
        o[i + 7] = t;
        o[i + 8] = a[0];
        o[i + 9] = a[1];
        o[i + 10] = a[2];
        o[i + 11] = pattern;
        o[i + 12] = b[0];
        o[i + 13] = b[1];
        o[i + 14] = b[2];
        o[i + 15] = area;
        n += STRIDE;
    }

    /** A grid of points {x, y, z, u, v} with normals worked out from its neighbours. */
    public void grid(float[] p, int cols, int rows) {
        float[] m = new float[cols * rows * 3];
        for (int j = 0; j < rows; j++) for (int i = 0; i < cols; i++) {
            int l = (j * cols + Math.max(0, i - 1)) * 5, r = (j * cols + Math.min(cols - 1, i + 1)) * 5;
            int d = (Math.max(0, j - 1) * cols + i) * 5, u = (Math.min(rows - 1, j + 1) * cols + i) * 5;
            float ax = p[r] - p[l], ay = p[r + 1] - p[l + 1], az = p[r + 2] - p[l + 2], bx = p[u] - p[d], by = p[u + 1] - p[d + 1], bz = p[u + 2] - p[d + 2];
            float x = ay * bz - az * by, y = az * bx - ax * bz, z = ax * by - ay * bx, q = 1 / Math.max(1e-6f, U.sqrt(x * x + y * y + z * z));
            int o = (j * cols + i) * 3;
            m[o] = x * q;
            m[o + 1] = y * q;
            m[o + 2] = z * q;
        }
        for (int j = 0; j + 1 < rows; j++) for (int i = 0; i + 1 < cols; i++) {
            int q = j * cols + i;
            at(p, m, q);
            at(p, m, q + 1);
            at(p, m, q + cols);
            at(p, m, q + 1);
            at(p, m, q + cols + 1);
            at(p, m, q + cols);
        }
    }

    private void at(float[] p, float[] m, int i) { corner(p[i * 5], p[i * 5 + 1], p[i * 5 + 2], m[i * 3], m[i * 3 + 1], m[i * 3 + 2], p[i * 5 + 3], p[i * 5 + 4]); }

    /** A flat piece on the screen, for menus: corners in order round it. */
    public void quad(float x0, float y0, float x1, float y1, float u0, float v0, float u1, float v1) {
        corner(x0, y0, 0, 0, 0, 1, u0, v0);
        corner(x1, y0, 0, 0, 0, 1, u1, v0);
        corner(x0, y1, 0, 0, 0, 1, u0, v1);
        corner(x1, y0, 0, 0, 0, 1, u1, v0);
        corner(x1, y1, 0, 0, 0, 1, u1, v1);
        corner(x0, y1, 0, 0, 0, 1, u0, v1);
    }

    private void send() {
        if (buffer < 0) buffer = g.buffer(v, n, true);
        else g.update(buffer, v, n);
        g.bind(buffer, 0, SIZES, false);
        g.unbind(SIZES.length);
    }

    /** light: how strongly the lamp shapes things, 0 for flat cloth. */
    public void draw(Cloth c, float[] view, float light) {
        if (n == 0) return;
        c.use(c.ink, view);
        g.set4(c.ink.at("lamp"), -0.50f, -0.26f, 0.826f, light);
        send();
        g.triangles(0, n / STRIDE);
    }

    public void drawTint(Cloth c, float[] view, float r, float s, float t, float cover) {
        if (n == 0) return;
        c.use(c.tint, view);
        g.set4(c.tint.at("tint"), r, s, t, cover);
        send();
        g.triangles(0, n / STRIDE);
    }

    public void lost() { buffer = -1; }
}
