package knot.gfx;

/** Builds things as a wood-turner would: rings of glued segments, laths, plates. */
public final class Shapes {
    static final int STRIDE = 14;
    static final int[] SIZES = {3, 3, 2, 3, 3};
    float[] v = new float[STRIDE * 3000];
    int n;
    /** Current colour and wood; woods from 10 up run their grain the other way. */
    float r = 1, g = 1, b = 1, wood = 1;
    private float ox, oy, oz, sc = 1, cy = 1, sy, tiltX, tiltZ;

    Shapes at(float x, float y, float z, float size, float turn) {
        ox = x; oy = y; oz = z; sc = size; cy = (float) Math.cos(turn); sy = (float) Math.sin(turn); tiltX = tiltZ = 0;
        return this;
    }
    Shapes lean(float x, float z) { tiltX = x; tiltZ = z; return this; }
    Shapes paint(float[] c, float wood) { return paint(c[0], c[1], c[2], wood); }
    Shapes paint(float r, float g, float b, float wood) { this.r = r; this.g = g; this.b = b; this.wood = wood; return this; }

    void vertex(float x, float y, float z, float nx, float ny, float nz, float u, float t, float su, float st) {
        if (n + STRIDE > v.length) v = java.util.Arrays.copyOf(v, v.length * 2);
        x += y * tiltX; z += y * tiltZ;
        v[n] = ox + (x * cy + z * sy) * sc; v[n + 1] = oy + y * sc; v[n + 2] = oz + (-x * sy + z * cy) * sc;
        v[n + 3] = nx * cy + nz * sy; v[n + 4] = ny; v[n + 5] = -nx * sy + nz * cy;
        v[n + 6] = u; v[n + 7] = t;
        v[n + 8] = r; v[n + 9] = g; v[n + 10] = b;
        v[n + 11] = wood; v[n + 12] = su * sc; v[n + 13] = st * sc;
        n += STRIDE;
    }

    /**
     * One ring between two radii and heights, bowed outwards by bow, of segs glued segments. Rings with an odd row are
     * turned by half a segment, as bricks are.
     */
    Shapes ring(float r0, float y0, float r1, float y1, float bow, int segs, int row) {
        int fine = Math.max(1, Math.round(26f / segs)), m = segs * fine, up = bow == 0 ? 1 : 3;
        float wide = 6.2832f * Math.max(r0, r1) / segs, tall = (float) Math.hypot(r1 - r0, y1 - y0);
        float px = 0, py = 0, pnr = 0, pny = 0;
        for (int k = 0; k <= up; k++) {
            float t = k / (float) up, len = Math.max(tall, 1e-4f), dr = (r1 - r0) / len, dy = (y1 - y0) / len, q = 4 * t * (1 - t) * bow;
            float x = r0 + (r1 - r0) * t + dy * q, y = y0 + (y1 - y0) * t - dr * q;
            float tr = (r1 - r0) + dy * 4 * (1 - 2 * t) * bow, ty = (y1 - y0) - dr * 4 * (1 - 2 * t) * bow, tl = (float) Math.hypot(tr, ty);
            float nr = ty / tl, ny = -tr / tl;
            if (k > 0) for (int i = 0; i < m; i++) {
                float a0 = i * 6.28319f / m, a1 = (i + 1) * 6.28319f / m, off = (row & 1) * 0.5f, u0 = i / (float) fine + off, u1 = (i + 1) / (float) fine + off;
                float c0 = (float) Math.cos(a0), s0 = (float) Math.sin(a0), c1 = (float) Math.cos(a1), s1 = (float) Math.sin(a1);
                float t0 = row + (k - 1) / (float) up * 0.999f, t1 = row + t * 0.999f;
                vertex(px * c0, py, px * s0, pnr * c0, pny, pnr * s0, u0, t0, wide, tall);
                vertex(x * c0, y, x * s0, nr * c0, ny, nr * s0, u0, t1, wide, tall);
                vertex(x * c1, y, x * s1, nr * c1, ny, nr * s1, u1, t1, wide, tall);
                vertex(px * c0, py, px * s0, pnr * c0, pny, pnr * s0, u0, t0, wide, tall);
                vertex(x * c1, y, x * s1, nr * c1, ny, nr * s1, u1, t1, wide, tall);
                vertex(px * c1, py, px * s1, pnr * c1, pny, pnr * s1, u1, t0, wide, tall);
            }
            px = x; py = y; pnr = nr; pny = ny;
        }
        return this;
    }

    /** A plate or bar with the given half sizes. */
    Shapes box(float x, float y, float z, float hx, float hy, float hz) {
        float[][] f = {{1, 0, 0}, {-1, 0, 0}, {0, 1, 0}, {0, -1, 0}, {0, 0, 1}, {0, 0, -1}};
        for (float[] q : f) {
            float ax = q[1] != 0 || q[2] != 0 ? 1 : 0, az = q[0] != 0 ? 1 : 0, bx = 0, by = q[1] != 0 ? 0 : 1, bz = q[1] != 0 ? 1 : 0;
            float su = 2 * (ax * hx + az * hz), sv = 2 * (by * hy + bz * hz);
            for (int k : new int[]{0, 1, 2, 0, 2, 3}) {
                float s = k == 0 || k == 3 ? -1 : 1, t = k < 2 ? -1 : 1;
                vertex(x + (q[0] + ax * s + bx * t) * hx, y + (q[1] + by * t) * hy, z + (q[2] + az * s + bz * t) * hz, q[0], q[1], q[2], (s + 1) * 0.4999f, (t + 1) * 0.4999f, su, sv);
            }
        }
        return this;
    }

    /** A round bar along points of x, y, z, radius. */
    Shapes bar(int round, float per, float... p) {
        int m = p.length / 4;
        float along = 0;
        float[] was = null;
        for (int i = 0; i < m; i++) {
            int a = Math.max(0, i - 1) * 4, c = Math.min(m - 1, i + 1) * 4, o = i * 4;
            float tx = p[c] - p[a], ty = p[c + 1] - p[a + 1], tz = p[c + 2] - p[a + 2], l = (float) Math.sqrt(tx * tx + ty * ty + tz * tz);
            tx /= l; ty /= l; tz /= l;
            float sx = -tz, sz = tx, q = (float) Math.sqrt(sx * sx + sz * sz);
            float syy = 0;
            if (q < 0.05f) { sx = 1; sz = 0; } else { sx /= q; sz /= q; }
            float bx = ty * sz - tz * syy, by = tz * sx - tx * sz, bz = tx * syy - ty * sx;
            if (i > 0) along += Math.sqrt((p[o] - p[o - 4]) * (p[o] - p[o - 4]) + (p[o + 1] - p[o - 3]) * (p[o + 1] - p[o - 3]) + (p[o + 2] - p[o - 2]) * (p[o + 2] - p[o - 2]));
            float[] now = new float[(round + 1) * 7];
            for (int k = 0; k <= round; k++) {
                float an = k * 6.28319f / round, co = (float) Math.cos(an), si = (float) Math.sin(an), nx = sx * co + bx * si, ny = by * si, nz = sz * co + bz * si;
                float[] w = {p[o] + nx * p[o + 3], p[o + 1] + ny * p[o + 3], p[o + 2] + nz * p[o + 3], nx, ny, nz, along / per};
                System.arraycopy(w, 0, now, k * 7, 7);
            }
            if (was != null) for (int k = 0; k < round; k++) for (int e : new int[]{0, 1, 2, 0, 2, 3}) {
                float[] s = e == 0 || e == 3 ? was : now;
                int j = (e == 2 || e == 3 ? k + 1 : k) * 7;
                vertex(s[j], s[j + 1], s[j + 2], s[j + 3], s[j + 4], s[j + 5], s[j + 6], (j / 7) / (float) round * 0.999f, per, 6.28f * p[o + 3]);
            }
            was = now;
        }
        return this;
    }

    float[] data() { return v; }
}
