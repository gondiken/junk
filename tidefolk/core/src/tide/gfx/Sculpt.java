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
    /** Kinds of skin, drawn by the shader. */
    public static final int SMOOTH = 0, FRECKLED = 1, SCALES = 2, BARK = 3, SHELL = 4, JELLY = 5, PLAIN = 6;
    private int skin;
    public Sculpt skin(int k) { skin = k; return this; }
    private int lid = 0x888888;
    private float lidDown = 0.3f;
    /** Colour and height of the eyelids (0 wide open, 1 half closed). */
    public Sculpt look(int lidColor, float down) { lid = lidColor; lidDown = down; return this; }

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

    float[] place() { return m.clone(); }

    /** The same placement as before, moved a little in its own directions. */
    Sculpt nudge(float[] was, float x, float y, float z) {
        System.arraycopy(was, 0, m, 0, 12);
        push(was, 1, x, y, z);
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
        v[n++] = skin == 0 ? gloss : skin + Math.min(0.95f, gloss); v[n++] = bone;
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

    public Sculpt ball(float rx, float ry, float rz, float pinch, int segs) { return cap(rx, ry, rz, pinch, segs, Math.PI); }

    /** The upper part of a ball, down to an angle from its top. */
    private Sculpt cap(float rx, float ry, float rz, float pinch, int segs, double end) {
        int cols = seg(segs), rows = Math.max(3, (int) Math.ceil(Math.max(4, cols * 2 / 3) * end / Math.PI));
        float[][][] p = new float[rows + 1][cols + 1][];
        for (int i = 0; i <= rows; i++) {
            double a = end * i / rows;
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

    /** A shell wound like a snail's: a tube that shrinks as it climbs around an axis, widest at the opening. */
    public Sculpt coil(float r, float thick, float height, float turns, float start, int sides) {
        int k = Math.round(turns * 7);
        float[] q = new float[(k + 1) * 4];
        for (int i = 0; i <= k; i++) {
            float t = i / (float) k, s = (float) Math.pow(0.035, t) * (1 - t * 0.12f), a = start + t * turns * 6.283f;
            q[i * 4] = (float) Math.cos(a) * r * s; q[i * 4 + 1] = height * (1 - s); q[i * 4 + 2] = (float) Math.sin(a) * r * s; q[i * 4 + 3] = thick * s;
        }
        return tube(sides, 1, q);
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

    /**
     * A fin in the yz plane, given as an outline of z, y pairs that begins and ends where it is attached. Rays run from
     * there to a slightly notched edge; the fin is thicker at the root.
     */
    public Sculpt fin(float thick, float... q) {
        int k = q.length / 2, sub = detail < 0.7f ? 3 : 4, n = (k - 1) * sub;
        float hz = (q[0] + q[k * 2 - 2]) / 2, hy = (q[1] + q[k * 2 - 1]) / 2;
        float[] ez = new float[n + 1], ey = new float[n + 1];
        for (int i = 0; i <= n; i++) {
            int s = Math.min(k - 2, i / sub);
            float t = i / (float) sub - s;
            for (int d = 0; d < 2; d++) {
                float a = q[Math.max(0, s - 1) * 2 + d], b = q[s * 2 + d], c = q[(s + 1) * 2 + d], e = q[Math.min(k - 1, s + 2) * 2 + d];
                // Half way between straight and rounded, so that tips stay tips.
                float r = 0.5f * (2 * b + (c - a) * t + (2 * a - 5 * b + 4 * c - e) * t * t + (3 * b - a - 3 * c + e) * t * t * t), v = (r + b + (c - b) * t) / 2;
                if (d == 0) ez[i] = v; else ey[i] = v;
            }
            if (i % 2 == 1) { ez[i] += (hz - ez[i]) * 0.07f; ey[i] += (hy - ey[i]) * 0.07f; }
        }
        float r0 = tr, g0 = tg, b0 = tb, r1 = br, g1 = bg, b1 = bb;
        for (int side = -1; side <= 1; side += 2)
            for (int i = 0; i < n; i++)
                for (int ring = 0; ring < 3; ring++) {
                    float u = ring / 3f, w = (ring + 1) / 3f;
                    float[][] p = new float[4][];
                    for (int c = 0; c < 4; c++) {
                        int e = i + (c == 1 || c == 2 ? 1 : 0);
                        float d = c < 2 ? u : w, ridge = e % 2 == 0 ? 1 : 0.45f;
                        float nz = (e % 2 == 0 ? 0 : (i % 2 == 0) == (c == 1 || c == 2) ? 0.25f : -0.25f);
                        p[c] = new float[]{side * thick * (1 - d) * (0.55f + 0.45f * ridge), hy + (ey[e] - hy) * d, hz + (ez[e] - hz) * d, side, 0.1f, nz};
                    }
                    for (int t = 0; t < 2; t++) {
                        float[] a = p[0], b = p[t + 1], c = p[t + 2];
                        if (ring == 0 && t == 0) continue;
                        float turn = (b[2] - a[2]) * (c[1] - a[1]) - (b[1] - a[1]) * (c[2] - a[2]);
                        float[][] o = turn * side < 0 ? new float[][]{a, b, c} : new float[][]{a, c, b};
                        for (float[] x : o) {
                            int e = x == p[0] || x == p[3] ? i : i + 1;
                            float d = x == p[0] || x == p[1] ? u : w, m = d * 0.8f, k2 = e % 2 == 0 ? 1 : 0.8f;
                            // Root in the first colour, edge in the second, with darker skin between the rays.
                            tr = br = (r0 + (r1 - r0) * m) * k2; tg = bg = (g0 + (g1 - g0) * m) * k2; tb = bb = (b0 + (b1 - b0) * m) * k2;
                            put(x[0], x[1], x[2], x[3], x[4], x[5]);
                        }
                    }
                }
        tr = r0; tg = g0; tb = b0; br = r1; bg = g1; bb = b1;
        return this;
    }

    /** An eye looking along +z, painted as on a fish print: paper white, a thin black ring, a round pupil. And an eyelid. */
    public Sculpt eye(float x, float y, float z, float r, float yaw, float pitch) {
        r *= 0.86f;
        float g = gloss;
        int sk = skin;
        skin = PLAIN;
        at(x, y, z, pitch, yaw, 0).gloss(0.9f).color(0xFFFFFF, 0xD9E2E8).ball(r, r, r, 0, 14);
        float[] keep = m.clone();
        disc(keep, r, 0.68f, 0.70f, 0x0B0E14, 0x0B0E14);
        disc(keep, r, 0.55f, 0.755f, 0xFFFFFF, 0xFFFFFF);
        disc(keep, r, 0.38f, 0.82f, 0x0B0E14, 0x0B0E14);
        push(keep, r, 0.16f, 0.2f, 1.09f);
        color(0xFFFFFF).gloss(0).ball(r * 0.11f, r * 0.11f, r * 0.06f, 0, 8);
        // The lid is a shallow cap, a little larger than the eye, tipped forward.
        System.arraycopy(keep, 0, m, 0, 12);
        float[] l = new float[12], o = keep.clone();
        Rig.euler(l, 0.15f + lidDown * 0.5f, 0, x > 0 ? -0.16f : 0.16f);
        for (int a = 0; a < 3; a++) for (int b = 0; b < 3; b++) m[a * 4 + b] = o[a * 4] * l[b] + o[a * 4 + 1] * l[4 + b] + o[a * 4 + 2] * l[8 + b];
        skin = sk == JELLY ? SMOOTH : sk;
        gloss(0.35f).color(lid, dim(lid, 0.8f)).cap(r * 1.09f, r * 1.09f, r * 1.09f, 0, 14, 1.05 + lidDown * 0.45);
        gloss = g;
        skin = sk;
        return this;
    }

    private static int dim(int c, float k) { return (int) ((c >> 16 & 255) * k) << 16 | (int) ((c >> 8 & 255) * k) << 8 | (int) ((c & 255) * k); }

    private void push(float[] keep, float r, float x, float y, float z) {
        for (int a = 0; a < 3; a++) m[a * 4 + 3] = keep[a * 4 + 3] + (keep[a * 4] * x + keep[a * 4 + 1] * y + keep[a * 4 + 2] * z) * r;
    }

    /** A flat lens on the front of an eye. */
    private void disc(float[] keep, float r, float w, float z, int top, int low) {
        System.arraycopy(keep, 0, m, 0, 12);
        push(keep, r, 0, 0, z);
        color(top, low).gloss(0.9f).ball(r * w, r * w, r * 0.36f, 0, 14);
    }

    /** Darkens creases and places close to other parts, as soft light would. Call once, when the shape is complete. */
    public Sculpt creases() {
        final int N = 34;
        float[] lo = {9, 9, 9}, hi = {-9, -9, -9};
        for (int i = 0; i < n; i += STRIDE) for (int d = 0; d < 3; d++) { lo[d] = Math.min(lo[d], v[i + d]); hi[d] = Math.max(hi[d], v[i + d]); }
        float c = Math.max(hi[0] - lo[0], Math.max(hi[1] - lo[1], hi[2] - lo[2])) / (N - 6);
        for (int d = 0; d < 3; d++) lo[d] -= c * 3;
        boolean[] full = new boolean[N * N * N];
        for (int i = 0; i < n; i += STRIDE * 3)
            for (int k = 0; k < 7; k++) {
                float a = k < 3 ? k == 0 ? 1 : 0 : k == 6 ? 0.34f : k == 5 ? 0 : 0.5f, b = k < 3 ? k == 1 ? 1 : 0 : k == 6 ? 0.33f : k == 4 ? 0 : 0.5f, e = 1 - a - b;
                full[cell(i, a, b, e, 0, lo, c) + N * cell(i, a, b, e, 1, lo, c) + N * N * cell(i, a, b, e, 2, lo, c)] = true;
            }
        float[] step = {2.2f, 3.4f, 5, 7}, weight = {1, 0.8f, 0.55f, 0.3f};
        for (int i = 0; i < n; i += STRIDE) {
            float open = 0, all = 0;
            for (int k = 0; k < 20; k++) {
                double y = 1 - 2 * (k + 0.5) / 20, h = Math.sqrt(1 - y * y), t = k * 2.39996;
                float dx = (float) (Math.cos(t) * h), dy = (float) y, dz = (float) (Math.sin(t) * h), dot = dx * v[i + 3] + dy * v[i + 4] + dz * v[i + 5];
                if (dot < 0.15f) continue;
                float hit = 0;
                for (int s = 0; s < 4 && hit == 0; s++) {
                    float px = v[i] + v[i + 3] * c * 0.9f + dx * step[s] * c, py = v[i + 1] + v[i + 4] * c * 0.9f + dy * step[s] * c, pz = v[i + 2] + v[i + 5] * c * 0.9f + dz * step[s] * c;
                    int ix = (int) ((px - lo[0]) / c), iy = (int) ((py - lo[1]) / c), iz = (int) ((pz - lo[2]) / c);
                    if (ix < 0 || iy < 0 || iz < 0 || ix >= N || iy >= N || iz >= N) break;
                    if (full[ix + N * iy + N * N * iz]) hit = weight[s];
                }
                open += dot * (1 - hit);
                all += dot;
            }
            float a = all == 0 ? 1 : open / all;
            if (v[i + 9] >= PLAIN) a = 0.6f + 0.4f * a;
            a = 0.36f + 0.64f * Math.min(1, a * 1.12f);
            for (int d = 6; d < 9; d++) v[i + d] = (float) Math.pow(v[i + d], 1 + (1 - a) * 0.5) * a;
        }
        return this;
    }

    private int cell(int i, float a, float b, float e, int d, float[] lo, float c) {
        return (int) ((v[i + d] * a + v[i + STRIDE + d] * b + v[i + STRIDE * 2 + d] * e - lo[d]) / c);
    }

    /** Both eyes at once. */
    public Sculpt eyes(float x, float y, float z, float r, float yaw, float pitch) {
        eye(x, y, z, r, yaw, pitch);
        return eye(-x, y, z, r, -yaw, pitch);
    }
}
