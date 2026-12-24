package tide.gfx;

/**
 * Models shapes out of rounded pieces. Vertices hold position, normal, colour with a gloss value, and a bone number;
 * half a bone extra marks parts that take the colour of the crew.
 */
public final class Sculpt {
    public static final int[] LAYOUT = {3, 3, 4, 1};
    public static final int STRIDE = 11;
    public float[] v = new float[STRIDE * 4000];
    public int n;
    private float tr, tg, tb, br, bg, bb, gloss = 0.35f, bone;
    /** Placement of the next piece: rotation then offset. */
    private final float[] m = {1, 0, 0, 0, 0, 1, 0, 0, 0, 0, 1, 0};
    private boolean mirror;
    /** Less detail for creatures that come in numbers. */
    public float detail = 1;
    /** Raised only for large pictures such as the app icon. */
    public static float quality = 1;

    public Sculpt bone(int b) { bone = b; return this; }
    public Sculpt crew(boolean on) { bone = (float) Math.floor(bone) + (on ? 0.5f : 0); return this; }
    public Sculpt gloss(float g) { gloss = g; return this; }

    public Sculpt color(int c) { return color(c, c); }

    /** Fades from one colour on top to another underneath. */
    public Sculpt color(int top, int below) {
        tr = (top >> 16 & 255) / 255f; tg = (top >> 8 & 255) / 255f; tb = (top & 255) / 255f;
        br = (below >> 16 & 255) / 255f; bg = (below >> 8 & 255) / 255f; bb = (below & 255) / 255f;
        return this;
    }

    public Sculpt at(float x, float y, float z) { return at(x, y, z, 0, 0, 0); }

    public Sculpt at(float x, float y, float z, float rx, float ry, float rz) {
        Rig.euler(m, rx, ry, rz);
        m[3] = x; m[7] = y; m[11] = z;
        return this;
    }

    /** Everything after this is flipped left to right. */
    public Sculpt mirror(boolean on) { mirror = on; return this; }

    private void put(float x, float y, float z, float nx, float ny, float nz) {
        if (n + STRIDE > v.length) v = java.util.Arrays.copyOf(v, v.length * 2);
        float wx = m[0] * x + m[1] * y + m[2] * z + m[3], wy = m[4] * x + m[5] * y + m[6] * z + m[7], wz = m[8] * x + m[9] * y + m[10] * z + m[11];
        float vx = m[0] * nx + m[1] * ny + m[2] * nz, vy = m[4] * nx + m[5] * ny + m[6] * nz, vz = m[8] * nx + m[9] * ny + m[10] * nz;
        float l = (float) Math.sqrt(vx * vx + vy * vy + vz * vz) + 1e-9f;
        vx /= l; vy /= l; vz /= l;
        if (mirror) { wx = -wx; vx = -vx; }
        float k = vy * 0.5f + 0.5f;
        k = k * k * (3 - 2 * k);
        v[n++] = wx; v[n++] = wy; v[n++] = wz; v[n++] = vx; v[n++] = vy; v[n++] = vz;
        v[n++] = br + (tr - br) * k; v[n++] = bg + (tg - bg) * k; v[n++] = bb + (tb - bb) * k;
        v[n++] = gloss; v[n++] = bone;
    }

    private void tri(float[] a, float[] b, float[] c) {
        if (mirror) { float[] t = b; b = c; c = t; }
        put(a[0], a[1], a[2], a[3], a[4], a[5]);
        put(b[0], b[1], b[2], b[3], b[4], b[5]);
        put(c[0], c[1], c[2], c[3], c[4], c[5]);
    }

    private void grid(float[][][] p, int rows, int cols) {
        for (int i = 0; i < rows; i++)
            for (int j = 0; j < cols; j++) {
                float[] a = p[i][j], b = p[i][j + 1], c = p[i + 1][j + 1], d = p[i + 1][j];
                if (!same(a, b)) tri(a, b, c);
                if (!same(c, d)) tri(a, c, d);
            }
    }

    private static boolean same(float[] a, float[] b) {
        return Math.abs(a[0] - b[0]) + Math.abs(a[1] - b[1]) + Math.abs(a[2] - b[2]) < 1e-5f;
    }

    private int seg(int s) { return Math.max(5, Math.round(s * detail * quality)); }

    /** Rounded body. pinch narrows it towards +z, as fish and snails do. */
    public Sculpt ball(float rx, float ry, float rz) { return ball(rx, ry, rz, 0, 14); }

    public Sculpt ball(float rx, float ry, float rz, float pinch, int segs) {
        int cols = seg(segs), rows = Math.max(4, cols * 2 / 3);
        float[][][] p = new float[rows + 1][cols + 1][];
        for (int i = 0; i <= rows; i++) {
            double a = Math.PI * i / rows;
            for (int j = 0; j <= cols; j++) {
                double c = -2 * Math.PI * j / cols;
                float x = (float) (Math.sin(a) * Math.cos(c)), y = (float) Math.cos(a), z = (float) (Math.sin(a) * Math.sin(c));
                float k = 1 - pinch * (z * 0.5f + 0.5f);
                p[i][j] = new float[]{x * rx * k, y * ry * k, z * rz, x / rx, y / ry, z / rz + pinch * 0.5f * (x * x + y * y) / rz};
            }
        }
        grid(p, rows, cols);
        return this;
    }

    /** Turned shape: pairs of radius and height from bottom to top. */
    public Sculpt lathe(int segs, float squash, float... q) {
        int cols = seg(segs), rows = q.length / 2 - 1;
        float[][][] p = new float[rows + 1][cols + 1][];
        for (int i = 0; i <= rows; i++) {
            int lo = Math.max(0, i - 1), hi = Math.min(rows, i + 1);
            float dr = q[hi * 2] - q[lo * 2], dy = q[hi * 2 + 1] - q[lo * 2 + 1];
            for (int j = 0; j <= cols; j++) {
                double a = 2 * Math.PI * j / cols;
                float c = (float) Math.cos(a), s = (float) Math.sin(a), r = q[i * 2];
                p[rows - i][j] = new float[]{c * r, q[i * 2 + 1], -s * r * squash, c * dy, -dr, -s * dy / squash};
            }
        }
        grid(p, rows, cols);
        return this;
    }

    /** A smooth tube through points; each point is x, y, z, radius. */
    public Sculpt tube(int sides, float flat, float... q) {
        int k = q.length / 4, sub = k > 2 ? 3 : 1, rows = (k - 1) * sub, cols = seg(sides);
        float[][] c = new float[rows + 1][4];
        for (int i = 0; i <= rows; i++) {
            int s = Math.min(k - 2, i / sub);
            float t = i / (float) sub - s;
            for (int d = 0; d < 4; d++) {
                float a = q[Math.max(0, s - 1) * 4 + d], b = q[s * 4 + d], e = q[(s + 1) * 4 + d], f = q[Math.min(k - 1, s + 2) * 4 + d];
                c[i][d] = sub == 1 ? b + (e - b) * t : 0.5f * (2 * b + (e - a) * t + (2 * a - 5 * b + 4 * e - f) * t * t + (3 * b - a - 3 * e + f) * t * t * t);
            }
            c[i][3] = Math.max(0.0005f, c[i][3]);
        }
        float[][][] p = new float[rows + 1][cols + 1][];
        float ux = 0, uy = 1, uz = 0;
        for (int i = 0; i <= rows; i++) {
            float[] a = c[Math.max(0, i - 1)], b = c[Math.min(rows, i + 1)];
            float dx = b[0] - a[0], dy = b[1] - a[1], dz = b[2] - a[2], l = (float) Math.sqrt(dx * dx + dy * dy + dz * dz) + 1e-9f;
            dx /= l; dy /= l; dz /= l;
            if (i == 0 && Math.abs(dy) > 0.95f) { ux = 0; uy = 0; uz = 1; }
            float dot = ux * dx + uy * dy + uz * dz;
            ux -= dx * dot; uy -= dy * dot; uz -= dz * dot;
            l = (float) Math.sqrt(ux * ux + uy * uy + uz * uz) + 1e-9f;
            ux /= l; uy /= l; uz /= l;
            float wx = dy * uz - dz * uy, wy = dz * ux - dx * uz, wz = dx * uy - dy * ux;
            for (int j = 0; j <= cols; j++) {
                double t = 2 * Math.PI * j / cols;
                float e = (float) Math.cos(t), f = (float) Math.sin(t) * flat, r = c[i][3];
                float nx = ux * e * flat + wx * f / flat, ny = uy * e * flat + wy * f / flat, nz = uz * e * flat + wz * f / flat;
                p[i][j] = new float[]{c[i][0] + (ux * e + wx * f) * r, c[i][1] + (uy * e + wy * f) * r, c[i][2] + (uz * e + wz * f) * r, nx, ny, nz};
            }
        }
        grid(p, rows, cols);
        ball2(c[0]);
        ball2(c[rows]);
        return this;
    }

    private void ball2(float[] c) {
        if (c[3] < 0.012f) return;
        int cols = seg(8), rows = 4;
        float[][][] p = new float[rows + 1][cols + 1][];
        for (int i = 0; i <= rows; i++) {
            double a = Math.PI * i / rows;
            for (int j = 0; j <= cols; j++) {
                double t = -2 * Math.PI * j / cols;
                float x = (float) (Math.sin(a) * Math.cos(t)), y = (float) Math.cos(a), z = (float) (Math.sin(a) * Math.sin(t));
                p[i][j] = new float[]{c[0] + x * c[3], c[1] + y * c[3], c[2] + z * c[3], x, y, z};
            }
        }
        grid(p, rows, cols);
    }

    /** A thin fin in the yz plane, given as an outline of z, y pairs; both sides are visible. */
    public Sculpt fin(float thick, float... q) {
        int k = q.length / 2;
        float cz = 0, cy = 0;
        for (int i = 0; i < k; i++) { cz += q[i * 2] / k; cy += q[i * 2 + 1] / k; }
        for (int s = -1; s <= 1; s += 2)
            for (int i = 0; i < k; i++) {
                int j = (i + 1) % k;
                float[] a = {s * thick, cy, cz, s, 0.15f, 0}, b = {0, q[i * 2 + 1], q[i * 2], s, 0.15f, 0}, c = {0, q[j * 2 + 1], q[j * 2], s, 0.15f, 0};
                float turn = (q[i * 2] - cz) * (q[j * 2 + 1] - cy) - (q[i * 2 + 1] - cy) * (q[j * 2] - cz);
                if (turn * s < 0) tri(a, b, c); else tri(a, c, b);
            }
        return this;
    }

    /** A big friendly eye looking along +z. */
    public Sculpt eye(float x, float y, float z, float r, float yaw, float pitch) {
        float g = gloss;
        at(x, y, z, pitch, yaw, 0).gloss(0.9f).color(0xFFFFFF, 0xE4ECEF).ball(r, r, r, 0, 12);
        at(x, y, z, pitch, yaw, 0).color(0x1B2430);
        float[] keep = m.clone();
        m[3] += m[2] * r * 0.42f; m[7] += m[6] * r * 0.42f; m[11] += m[10] * r * 0.42f;
        ball(r * 0.68f, r * 0.74f, r * 0.66f, 0, 10);
        System.arraycopy(keep, 0, m, 0, 12);
        m[3] += (m[0] * 0.26f + m[1] * 0.32f + m[2] * 0.96f) * r;
        m[7] += (m[4] * 0.26f + m[5] * 0.32f + m[6] * 0.96f) * r;
        m[11] += (m[8] * 0.26f + m[9] * 0.32f + m[10] * 0.96f) * r;
        color(0xFFFFFF).ball(r * 0.2f, r * 0.2f, r * 0.15f, 0, 6);
        gloss = g;
        return this;
    }

    /** Both eyes at once. */
    public Sculpt eyes(float x, float y, float z, float r, float yaw, float pitch) {
        eye(x, y, z, r, yaw, pitch);
        return eye(-x, y, z, r, -yaw, pitch);
    }
}
