package tide.gfx;

import java.util.Random;

/** Everything that stands around the pool of each shore. Built once; sway is stored where creatures keep their bone. */
public final class Scenery {
    private final Sculpt s = new Sculpt();
    private final Random r;
    private final int shore;

    private Scenery(int shore) {
        this.shore = shore;
        r = new Random(shore * 77 + 5);
    }

    public static Sculpt build(int shore) {
        Scenery c = new Scenery(shore);
        c.all();
        return c.s;
    }

    private float f(float a, float b) { return a + (b - a) * r.nextFloat(); }

    private static int mix(int a, int b, float t) {
        int o = 0;
        for (int i = 0; i < 24; i += 8) o |= (int) ((a >> i & 255) + ((b >> i & 255) - (a >> i & 255)) * t) << i;
        return o;
    }

    private static float hash(int x, int y, int z) {
        int h = x * 374761393 + y * 668265263 + z * 1274126177;
        h = (h ^ h >>> 13) * 1274126177;
        return ((h ^ h >>> 16) & 65535) / 65535f;
    }

    /** Smooth noise in space, from 0 to 1. */
    static float noise(float x, float y, float z) {
        int ix = (int) Math.floor(x), iy = (int) Math.floor(y), iz = (int) Math.floor(z);
        x -= ix; y -= iy; z -= iz;
        x = x * x * (3 - 2 * x); y = y * y * (3 - 2 * y); z = z * z * (3 - 2 * z);
        float o = 0;
        for (int k = 0; k < 8; k++) o += hash(ix + (k & 1), iy + (k >> 1 & 1), iz + (k >> 2)) * ((k & 1) == 0 ? 1 - x : x) * ((k >> 1 & 1) == 0 ? 1 - y : y) * ((k >> 2) == 0 ? 1 - z : z);
        return o;
    }

    /** One weathered stone: a lump cut by a few flat faces, then roughened. Darker towards the sand, tinted on top. */
    private void stone(float x, float y, float z, float w, float h, float d, int top, int low, int cover, int cols) {
        int rows = cols * 2 / 3;
        float seed = f(0, 90);
        float[][] cut = new float[7][4];
        for (float[] c : cut) {
            double a = f(0, 6.283f), e = f(-0.25f, 0.95f), q = Math.sqrt(1 - e * e);
            c[0] = (float) (Math.cos(a) * q); c[1] = (float) e; c[2] = (float) (Math.sin(a) * q); c[3] = f(0.66f, 0.9f);
        }
        float[][][] p = new float[rows + 1][cols + 1][6];
        for (int i = 0; i <= rows; i++) for (int j = 0; j <= cols; j++) {
            // The lowest part lies in the sand and is left out.
            double a = Math.PI * 0.72 * i / rows, b = -2 * Math.PI * (j % cols) / cols;
            float nx = (float) (Math.sin(a) * Math.cos(b)), ny = (float) Math.cos(a), nz = (float) (Math.sin(a) * Math.sin(b)), r = 1.02f;
            for (float[] c : cut) {
                float t = nx * c[0] + ny * c[1] + nz * c[2];
                if (t > 0.05f) { float v = c[3] / t; if (v < r + 0.06f) { float m = Math.max(0, r + 0.06f - v); r = Math.min(r, v) - Math.max(0, 0.12f - m) * 0.12f; } }
            }
            r *= 0.88f + 0.26f * noise(nx * 1.9f + seed, ny * 1.9f, nz * 1.9f) + 0.09f * noise(nx * 5 + seed, ny * 5 + 7, nz * 5);
            p[i][j][0] = nx * r * w; p[i][j][1] = ny * r * h; p[i][j][2] = nz * r * d;
        }
        for (int i = 0; i <= rows; i++) for (int j = 0; j <= cols; j++) {
            float[] u = p[Math.min(rows, i + 1)][j], v = p[Math.max(0, i - 1)][j], l = p[i][(j + cols - 1) % cols], r = p[i][(j + 1) % cols], o = p[i][j];
            float ax = u[0] - v[0], ay = u[1] - v[1], az = u[2] - v[2], bx = r[0] - l[0], by = r[1] - l[1], bz = r[2] - l[2];
            o[3] = ay * bz - az * by; o[4] = az * bx - ax * bz; o[5] = ax * by - ay * bx;
            if (i == 0 || o[3] * o[3] + o[4] * o[4] + o[5] * o[5] < 1e-12f) { o[3] = 0; o[4] = 1; o[5] = 0; }
            if (o[3] * o[0] + o[4] * o[1] * 1.0f + o[5] * o[2] < 0) { o[3] = -o[3]; o[4] = -o[4]; o[5] = -o[5]; }
        }
        for (int i = 0; i < rows; i++) for (int j = 0; j < cols; j++) {
            float[] a = p[i][j], b = p[i][j + 1], c = p[i + 1][j + 1], e = p[i + 1][j];
            float[][] t = i == 0 ? new float[][]{a, c, e} : new float[][]{a, b, c, a, c, e};
            for (float[] q : t) {
                float l = (float) Math.sqrt(q[3] * q[3] + q[4] * q[4] + q[5] * q[5]), ny = q[4] / l, wy = y + q[1], up = Math.max(0, Math.min(1, wy / (h * 1.1f)));
                int k = mix(low, top, Math.max(0, Math.min(1, 0.25f + 0.55f * up + 0.35f * ny)));
                float g = noise((x + q[0]) * 2.3f, wy * 2.3f, (z + q[2]) * 2.3f), m = Math.max(0, Math.min(1, (ny - 0.45f) * 2.6f + (g - 0.55f) * 2.4f));
                if (cover >= 0) k = mix(k, cover, m * 0.85f);
                float dark = 0.4f + 0.6f * Math.max(0, Math.min(1, wy / 0.7f + 0.1f));
                point(x + q[0], wy, z + q[2], q[3] / l, ny, q[5] / l, k, shine > 0.5f ? 0.6f + 0.4f * dark : dark, shine);
            }
        }
    }

    private void point(float x, float y, float z, float nx, float ny, float nz, int c, float dark, float gloss) {
        if (s.n + Sculpt.STRIDE > s.v.length) s.v = java.util.Arrays.copyOf(s.v, s.v.length * 2);
        float[] v = s.v;
        v[s.n++] = x; v[s.n++] = y; v[s.n++] = z; v[s.n++] = nx; v[s.n++] = ny; v[s.n++] = nz;
        v[s.n++] = (c >> 16 & 255) / 255f * dark; v[s.n++] = (c >> 8 & 255) / 255f * dark; v[s.n++] = (c & 255) / 255f * dark;
        v[s.n++] = gloss; v[s.n++] = 0;
    }

    /** What grows or settles on the stones of each shore. */
    private static final int[] COVER = {0x8FA85A, 0xF3E4D2, 0x6FA046, 0x7F9A6A, 0x93A04E, 0x7E9A72, 0x57B7C9, 0xF6FCFF};

    private void rock(float x, float z, float w, int top, int low) {
        int hue = mix(top, r.nextBoolean() ? 0xFFE2C0 : 0x8090B0, f(0, 0.22f));
        stone(x, w * f(0.05f, 0.25f), z, w * f(0.85f, 1.1f), w * f(0.75f, 1.05f), w * f(0.75f, 1), hue, low, COVER[shore], 18);
        int n = r.nextInt(3);
        for (int i = 0; i < n; i++) {
            float k = w * f(0.28f, 0.5f), a = f(0, 6.28f);
            stone(x + (float) Math.cos(a) * w * 0.95f, k * 0.1f, z + (float) Math.sin(a) * w * 0.85f, k * f(0.8f, 1.1f), k * f(0.7f, 1), k, hue, low, COVER[shore], 11);
        }
    }

    /** Long ribbons of kelp with side leaves. */
    private void kelp(float x, float z, float h, int a, int b) {
        s.gloss(0.45f);
        int n = 2 + r.nextInt(3);
        for (int i = 0; i < n; i++) {
            float bx = x + f(-0.25f, 0.25f), bz = z + f(-0.25f, 0.25f), hh = h * f(0.7f, 1), w = f(0.09f, 0.15f), c = f(-3, 3);
            int from = s.n;
            float[] q = new float[7 * 4];
            for (int k = 0; k < 7; k++) {
                float y = k / 6f;
                q[k * 4] = bx + (float) Math.sin(y * 5 + c) * 0.17f * (0.3f + y); q[k * 4 + 1] = y * hh; q[k * 4 + 2] = bz + (float) Math.cos(y * 4 + c) * 0.1f;
                q[k * 4 + 3] = k == 0 ? w * 0.35f : k == 6 ? 0.008f : w * (1.1f - y * 0.5f);
            }
            s.bone(0).color(mix(a, b, f(0, 0.4f)), b).at(0, 0, 0).tube(7, 0.22f, q);
            if (h > 1.1f) for (int k = 1; k < 5; k++) {
                float sd = k % 2 == 0 ? 1 : -1, l = hh * 0.2f;
                float qx = q[k * 4], qy = q[k * 4 + 1], qz = q[k * 4 + 2];
                s.color(mix(a, 0xFFFFC0, 0.15f), a).tube(6, 0.25f, qx, qy, qz, w * 0.25f, qx + sd * l * 0.7f, qy + l * 0.35f, qz + 0.05f, w * 0.75f, qx + sd * l * 1.2f, qy + l * 0.95f, qz + 0.1f, 0.008f);
            }
            bend(from, hh);
        }
    }

    /** A tuft of thin blades. */
    private void grass(float x, float z, float h, int a, int b) {
        s.gloss(0.35f);
        int from = s.n;
        for (int i = 0; i < 9; i++) {
            float t = f(0, 6.28f), o = f(0.05f, 0.4f) * h, hh = h * f(0.5f, 1), bx = x + f(-0.12f, 0.12f), bz = z + f(-0.12f, 0.12f);
            float ex = (float) Math.cos(t) * o, ez = (float) Math.sin(t) * o;
            s.bone(0).color(mix(a, b, r.nextFloat() * 0.6f), b).at(0, 0, 0).tube(5, 0.3f, bx, 0, bz, 0.02f, bx + ex * 0.3f, hh * 0.55f, bz + ez * 0.3f, 0.032f, bx + ex, hh, bz + ez, 0.005f);
        }
        bend(from, h);
    }

    /** A flat, finely branching fan. */
    private void fan(float x, float z, float h, int c, float yaw) {
        s.gloss(0.3f);
        int from = s.n;
        twig(x, 0, z, (float) Math.cos(yaw), (float) Math.sin(yaw), 1.57f, h * 0.36f, h * 0.055f, c, 4);
        for (int i = from; i < s.n; i += Sculpt.STRIDE) s.v[i + 10] = Math.max(0, s.v[i + 1] / h) * 0.4f;
    }

    private void twig(float x, float y, float z, float dx, float dz, float a, float l, float w, int c, int depth) {
        float ex = (float) Math.cos(a) * l, ey = (float) Math.sin(a) * l;
        s.bone(0).color(mix(c, 0xFFFFFF, 0.1f + 0.12f * (4 - depth)), c).at(0, 0, 0).tube(6, 1, x, y, z, w, x + ex * dx, y + ey, z + ex * dz, w * 0.72f);
        if (depth == 0) return;
        int n = depth > 2 ? 3 : 2;
        for (int i = 0; i < n; i++) twig(x + ex * dx, y + ey, z + ex * dz, dx, dz, a + (i - (n - 1) / 2f) * f(0.5f, 0.75f) + f(-0.12f, 0.12f), l * f(0.68f, 0.85f), w * 0.72f, c, depth - 1);
    }

    /** A small star resting on the sand. */
    private void star(float x, float z, float w, int c) {
        s.gloss(0.35f);
        float t0 = f(0, 6);
        for (int i = 0; i < 5; i++) {
            float t = t0 + i * 1.2566f, cx = (float) Math.cos(t), cz = (float) Math.sin(t);
            s.bone(0).color(mix(c, 0xFFFFFF, 0.2f), mix(c, 0x402020, 0.3f)).at(0, 0, 0).tube(8, 0.7f, x, w * 0.16f, z, w * 0.3f, x + cx * w * 0.6f, w * 0.12f, z + cz * w * 0.6f, w * 0.2f, x + cx * w, w * 0.08f, z + cz * w, w * 0.06f);
        }
    }

    /** Gives plant vertices a sway that grows with height. */
    private void bend(int from, float h) {
        for (int i = from; i < s.n; i += Sculpt.STRIDE) s.v[i + 10] = Math.max(0, s.v[i + 1] / h) * 1.6f;
    }

    private void coral(float x, float z, float h, int c, int kind) {
        s.bone(0).gloss(0.25f);
        if (kind == 0) {
            // Branches that fork twice.
            for (int i = 0; i < 6; i++) {
                float t = i * 1.05f + f(-0.3f, 0.3f), o = f(0.2f, 0.4f) * h, w = h * 0.085f, mx = x + (float) Math.cos(t) * o * 0.55f, mz = z + (float) Math.sin(t) * o * 0.55f, my = h * f(0.35f, 0.5f);
                s.color(mix(c, 0xFFFFFF, 0.12f), mix(c, 0x301828, 0.25f)).at(0, 0, 0).tube(7, 1, x, 0, z, w * 1.25f, mx, my, mz, w);
                for (int k = 0; k < 3; k++) {
                    float u = t + (k - 1) * 0.9f, ex = mx + (float) Math.cos(u) * o * 0.7f, ez = mz + (float) Math.sin(u) * o * 0.7f, ey = my + h * f(0.25f, 0.5f);
                    s.color(mix(c, 0xFFFFFF, 0.55f), c).tube(7, 1, mx, my, mz, w * 0.9f, (mx + ex) / 2 + 0.02f, (my + ey) / 2, (mz + ez) / 2, w * 0.75f, ex, ey, ez, w * 0.5f);
                }
            }
        } else if (kind == 1) {
            // Round brain coral.
            s.color(mix(c, 0xFFFFFF, 0.25f), mix(c, 0x203040, 0.35f)).at(x, h * 0.12f, z).ball(h * 0.6f, h * 0.45f, h * 0.55f, 0, 14);
            for (int i = 0; i < 16; i++) {
                double y = 0.95 - 0.8 * i / 16, q = Math.sqrt(1 - y * y), t = i * 2.4;
                s.color(mix(c, 0xFFFFFF, 0.5f), c).at(x + (float) (Math.cos(t) * q) * h * 0.58f, h * 0.12f + (float) y * h * 0.44f, z + (float) (Math.sin(t) * q) * h * 0.53f).ball(h * 0.09f, h * 0.05f, h * 0.09f, 0, 6);
            }
        } else {
            // Tubes.
            for (int i = 0; i < 5; i++) {
                float tx = x + f(-0.35f, 0.35f) * h, tz = z + f(-0.35f, 0.35f) * h, hh = h * f(0.4f, 0.95f), w = h * f(0.1f, 0.15f);
                s.color(mix(c, 0xFFFFFF, 0.2f), c).at(tx, 0, tz, f(-0.15f, 0.15f), 0, f(-0.15f, 0.15f)).lathe(9, 1, w, 0, w * 0.85f, hh * 0.7f, w * 1.15f, hh, w * 0.8f, hh * 0.98f, w * 0.6f, hh * 0.7f, 0.001f, hh * 0.68f);
            }
        }
    }

    private void scallop(float x, float z, float w, int c) {
        s.bone(0).gloss(0.5f);
        float yaw = f(0, 6.28f);
        for (int i = -3; i <= 3; i++) {
            float a = yaw + i * 0.27f, l = w * (1 - Math.abs(i) * 0.07f);
            s.color(i % 2 == 0 ? c : mix(c, 0xFFFFFF, 0.45f), mix(c, 0x604040, 0.3f)).at(x + (float) Math.sin(a) * l * 0.5f, w * 0.09f, z + (float) Math.cos(a) * l * 0.5f, 0.2f, a, 0).ball(w * 0.13f, w * 0.12f, l * 0.52f, -0.3f, 7);
        }
    }

    private void spiral(float x, float z, float w, int c) {
        float a = f(0, 6.28f);
        s.bone(0).gloss(0.6f).color(mix(c, 0xFFFFFF, 0.3f), mix(c, 0x604030, 0.25f)).at(x, w * 0.36f, z, 1.35f, a, 0).coil(w * 0.2f, w * 0.38f, w * 1.15f, 4, 0, 12);
        s.color(mix(c, 0x803020, 0.45f)).coil(w * 0.27f, w * 0.1f, w * 1.2f, 4, 0, 6);
    }

    private void pebbles(int n, int a, int b, float lo, float hi) {
        s.bone(0).gloss(0.3f);
        for (int i = 0; i < n; i++) {
            float x = f(-5.6f, 5.6f), z = f(-8.4f, 8.4f);
            // Keep most of the field itself clear, so creatures stay easy to read.
            if (Math.abs(x) < 4.9f && Math.abs(z) < 6.8f && r.nextFloat() < 0.72f) continue;
            float w = f(lo, hi);
            s.color(mix(a, b, r.nextFloat()), mix(b, 0x303848, 0.4f)).at(x, w * 0.2f, z, 0, f(0, 3), 0).ball(w, w * 0.55f, w * f(0.7f, 1), 0, 7);
        }
    }

    /** Hexagonal basalt columns. */
    private void columns(float x, float z, int n, float h) {
        s.bone(0).gloss(0.15f);
        for (int i = 0; i < n; i++) {
            float cx = x + (i % 3 - 1) * 0.78f + (i / 3 % 2) * 0.39f, cz = z + (i / 3) * 0.68f, hh = h * f(0.35f, 1);
            int c = mix(0x5A6473, 0x414A59, r.nextFloat());
            for (int k = 0; k < 6; k++) {
                double a = k * Math.PI / 3 + 0.52, b = a + Math.PI / 3;
                side(cx + (float) Math.cos(a) * 0.43f, cz + (float) Math.sin(a) * 0.43f, cx + (float) Math.cos(b) * 0.43f, cz + (float) Math.sin(b) * 0.43f, cx, cz, hh, c);
            }
        }
    }

    private void side(float ax, float az, float bx, float bz, float cx, float cz, float h, int c) {
        float nx = (ax + bx) / 2 - cx, nz = (az + bz) / 2 - cz;
        flat(ax, 0, az, bx, 0, bz, bx, h, bz, nx, 0, nz, c);
        flat(ax, 0, az, bx, h, bz, ax, h, az, nx, 0, nz, c);
        flat(cx, h, cz, ax, h, az, bx, h, bz, 0, 1, 0, mix(c, 0xA9B4C0, 0.35f));
    }

    private void flat(float ax, float ay, float az, float bx, float by, float bz, float cx, float cy, float cz, float nx, float ny, float nz, int c) {
        if (s.n + Sculpt.STRIDE * 3 > s.v.length) s.v = java.util.Arrays.copyOf(s.v, s.v.length * 2);
        float l = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
        float[] p = {ax, ay, az, bx, by, bz, cx, cy, cz};
        for (int i = 0; i < 3; i++) {
            float[] v = s.v;
            v[s.n++] = p[i * 3]; v[s.n++] = p[i * 3 + 1]; v[s.n++] = p[i * 3 + 2];
            v[s.n++] = nx / l; v[s.n++] = ny / l; v[s.n++] = nz / l;
            v[s.n++] = (c >> 16 & 255) / 255f; v[s.n++] = (c >> 8 & 255) / 255f; v[s.n++] = (c & 255) / 255f;
            v[s.n++] = 0.12f; v[s.n++] = 0;
        }
    }

    private void box(float x, float y, float z, float w, float h, float d, float yaw, int c) {
        float co = (float) Math.cos(yaw), si = (float) Math.sin(yaw);
        float[][] q = {{-1, -1}, {1, -1}, {1, 1}, {-1, 1}};
        for (int k = 0; k < 4; k++) {
            float[] a = q[k], b = q[(k + 1) % 4];
            float ax = a[0] * w / 2, az = a[1] * d / 2, bx = b[0] * w / 2, bz = b[1] * d / 2, mx = (ax + bx) / 2, mz = (az + bz) / 2;
            float x0 = x + ax * co + az * si, z0 = z + az * co - ax * si, x1 = x + bx * co + bz * si, z1 = z + bz * co - bx * si;
            float nx = mx * co + mz * si, nz = mz * co - mx * si;
            flat(x0, y, z0, x1, y, z1, x1, y + h, z1, nx, 0, nz, c);
            flat(x0, y, z0, x1, y + h, z1, x0, y + h, z0, nx, 0, nz, c);
            flat(x, y + h, z, x0, y + h, z0, x1, y + h, z1, 0, 1, 0, mix(c, 0xFFFFFF, 0.12f));
        }
    }

    private void rope(float... q) { s.bone(0).gloss(0.1f).color(0xCDB083, 0x8A6E4C).at(0, 0, 0).tube(6, 1, q); }

    private float shine = 0.1f;

    private void ice(float x, float z, float w, float h) {
        shine = 0.95f;
        stone(x, h * 0.1f, z, w * 0.75f, h * f(1.2f, 1.7f), w * 0.7f, 0xF4FCFF, 0x6FB4DC, -1, 14);
        for (int i = 0; i < 2; i++) stone(x + f(-0.8f, 0.8f) * w, h * 0.05f, z + f(-0.7f, 0.7f) * w, w * f(0.25f, 0.45f), h * f(0.4f, 0.9f), w * f(0.25f, 0.45f), 0xF4FCFF, 0x7FC0E2, -1, 10);
        shine = 0.1f;
    }

    private void glow(float x, float z, float h, int c) {
        for (int i = 0; i < 4; i++) {
            float gx = x + f(-0.4f, 0.4f), gz = z + f(-0.4f, 0.4f), hh = h * f(0.5f, 1);
            int from = s.n;
            s.bone(0).gloss(0.4f).color(0x4B5AA6, 0x2C3672).at(0, 0, 0).tube(5, 1, gx, 0, gz, 0.04f, gx + 0.05f, hh, gz, 0.03f);
            s.gloss(1.9f).color(mix(c, 0xFFFFFF, 0.5f), c).at(gx + 0.05f, hh + 0.03f, gz).lathe(10, 1, 0.05f, -0.03f, 0.15f, -0.01f, 0.13f, 0.06f, 0.06f, 0.11f, 0.001f, 0.12f);
            bend(from, hh * 2);
        }
    }

    private interface Edge { void put(float x, float z, float near); }

    /** Walks around the pool. near is 1 along the sides, less at the far and near ends. */
    private void around(float step, Edge e) {
        for (float z = -9.6f; z < 9.8f; z += step) {
            for (int i = -1; i <= 1; i += 2) e.put(i * (f(6.0f, 6.9f)), z + f(-0.3f, 0.3f), 1);
        }
        for (float x = -5.2f; x < 5.4f; x += step) {
            e.put(x + f(-0.3f, 0.3f), -9.2f - f(0, 0.9f), 0.6f);
            e.put(x + f(-0.3f, 0.3f), 9.4f + f(0, 0.8f), 0.6f);
        }
    }

    private void all() {
        final int[][] stone = {{0xC4A98C, 0x7D6A60}, {0xE8D6C8, 0xA98F8A}, {0x7F8E62, 0x46553F}, {0x6A7484, 0x3A4250}, {0x8C7452, 0x54432F}, {0x9B948A, 0x5E5A58}, {0x5F6CB0, 0x2E3870}, {0xCFE2EE, 0x86AAC4}};
        final int a = stone[shore][0], b = stone[shore][1];
        around(shore == 3 ? 1.7f : 1.05f, new Edge() {
            @Override
            public void put(float x, float z, float near) {
                if (shore == 7 && r.nextFloat() < 0.65f) ice(x, z, f(0.8f, 1.3f), f(0.5f, 1.1f));
                else if (shore == 4 && r.nextFloat() < 0.35f) return;
                else rock(x, z, f(0.55f, 0.95f), a, b);
            }
        });
        // A second, larger row behind the first.
        around(2.3f, new Edge() {
            @Override
            public void put(float x, float z, float near) {
                float k = near == 1 ? 1.22f : 1;
                rock(x * k, near == 1 ? z : z * 1.15f, f(1.1f, 1.7f), mix(a, b, 0.4f), b);
            }
        });
        dress();
        switch (shore) {
            case 0:
                pebbles(90, 0xE9D9BE, 0xB59B80, 0.06f, 0.16f);
                for (int i = 0; i < 12; i++) kelp(side(i) * f(5.6f, 6.6f), f(-8.5f, 8.5f), f(0.9f, 1.8f), 0x8FC36A, 0x3F8F6A);
                for (int i = 0; i < 6; i++) coral(side(i) * f(5.5f, 6.3f), f(-8, 8), f(0.6f, 0.9f), i % 2 == 0 ? 0xF0785F : 0xF3A64E, i % 3);
                scallop(-5.2f, 0.2f, 0.42f, 0xF3A58F); spiral(5.15f, -0.4f, 0.42f, 0xE9C08E);
                break;
            case 1:
                pebbles(60, 0xFFF7EC, 0xE7C9BC, 0.05f, 0.12f);
                for (int i = 0; i < 26; i++) {
                    float x = side(i) * f(5.05f, 6), z = f(-8.4f, 8.4f);
                    if (i % 2 == 0) scallop(x, z, f(0.3f, 0.62f), new int[]{0xF4A7A0, 0xF7CFA2, 0xC9A7D8, 0xF2E3D0}[i / 2 % 4]);
                    else spiral(x, z, f(0.3f, 0.6f), new int[]{0xE8B48C, 0xD98E8E, 0xEAD3B4}[i / 2 % 3]);
                }
                for (int i = 0; i < 7; i++) coral(side(i) * f(5.7f, 6.4f), f(-8, 8), f(0.6f, 1), i % 2 == 0 ? 0xF7B0B5 : 0xF6D7A0, i % 3);
                break;
            case 2:
                pebbles(50, 0xA9B585, 0x6D7D57, 0.06f, 0.15f);
                for (int i = 0; i < 46; i++) kelp(side(i) * f(5.5f, 7.4f), f(-9.5f, 9.5f), f(1.3f, 3.0f), i % 3 == 0 ? 0xC2C653 : 0x74B05A, 0x2E7350);
                for (int i = 0; i < 12; i++) kelp(f(-5.5f, 5.5f), -8.7f - f(0, 1.2f), f(1.2f, 2.2f), 0x9CBF57, 0x2E7350);
                break;
            case 3:
                pebbles(80, 0x8C97A6, 0x505B6B, 0.07f, 0.2f);
                for (int i = 0; i < 10; i++) columns(side(i) * f(6.5f, 7.1f), -9 + i * 1.8f, 6, 1.9f);
                columns(-3, -10.4f, 9, 1.6f); columns(1, -10.6f, 9, 2); columns(4.2f, -10.3f, 6, 1.4f);
                for (int i = 0; i < 8; i++) coral(side(i) * f(5.5f, 6), f(-8, 8), f(0.5f, 0.8f), i % 2 == 0 ? 0xE2695A : 0xE9A23F, 2 - i % 3);
                break;
            case 4:
                pebbles(40, 0xB08F66, 0x6E5638, 0.06f, 0.15f);
                for (int i = 0; i < 18; i++) {
                    float sd = side(i), z = -9 + i * 1.05f, x = sd * f(5.3f, 5.8f);
                    s.bone(0).gloss(0.1f).color(0x9A7850, 0x5A432C).at(0, 0, 0).tube(8, 1, x, -0.1f, z, 0.11f, x + sd * 0.5f, 0.8f, z + f(-0.3f, 0.3f), 0.15f, x + sd * 1.3f, 1.5f, z + f(-0.6f, 0.6f), 0.2f, x + sd * 2.6f, 1.9f, z + f(-0.8f, 0.8f), 0.3f);
                }
                for (int i = 0; i < 16; i++) {
                    // Fallen leaves.
                    s.bone(0).gloss(0.2f).color(i % 2 == 0 ? 0xD9A441 : 0x9DAF4C).at(side(i) * f(4.7f, 5.6f), 0.05f, f(-8, 8), 0.1f, f(0, 6), 0).ball(0.1f, 0.025f, 0.24f, 0.3f, 7);
                }
                for (int i = 0; i < 10; i++) kelp(side(i) * f(5.5f, 6.4f), f(-8.5f, 8.5f), f(0.7f, 1.3f), 0xB2C06A, 0x5F7A3E);
                break;
            case 5:
                pebbles(60, 0xB6ACA0, 0x6F6A66, 0.06f, 0.15f);
                for (int i = 0; i < 5; i++) {
                    float x = side(i) * f(6, 6.5f), z = -7.5f + i * 3.6f, y = f(0.1f, 0.7f);
                    box(x, 0, z, 1.15f, 0.85f, 0.95f, y, 0x9A6B48);
                    for (int k = 0; k < 3; k++) box(x, 0.12f + k * 0.27f, z, 1.21f, 0.08f, 1.01f, y, 0xC08F62);
                }
                rope(-5.6f, 0.1f, 8, 0.1f, -5.1f, 0.1f, 5, 0.1f, -5.7f, 0.1f, 2.5f, 0.1f, -5.15f, 0.1f, -1, 0.1f, -5.8f, 0.3f, -4, 0.1f);
                rope(5.8f, 0.6f, 4.5f, 0.1f, 5.2f, 0.1f, 2, 0.1f, 5.5f, 0.1f, -2, 0.1f, 5.1f, 0.1f, -5, 0.1f, 6, 0.4f, -8, 0.1f);
                // An old anchor at the far end.
                s.bone(0).gloss(0.3f).color(0xA5653F, 0x5F3B2E).at(0, 0, 0).tube(8, 1, -2.4f, 0.2f, -8.4f, 0.13f, 0.4f, 0.75f, -9.1f, 0.13f).tube(8, 1, -2.9f, 0.2f, -7.7f, 0.05f, -2.75f, 0.2f, -8.3f, 0.13f, -2.5f, 0.25f, -8.75f, 0.13f, -2.1f, 0.2f, -9.4f, 0.05f);
                s.at(0.6f, 0.8f, -9.15f, 1.3f, 0.4f, 0).lathe(12, 1, 0.24f, -0.05f, 0.33f, 0, 0.24f, 0.05f, 0.16f, 0, 0.24f, -0.05f);
                for (int i = 0; i < 8; i++) kelp(side(i) * f(5.6f, 6.6f), f(-8.5f, 8.5f), f(0.8f, 1.5f), 0x7FA06A, 0x3F6A58);
                break;
            case 6:
                pebbles(50, 0x8F9AD8, 0x4A5698, 0.06f, 0.15f);
                for (int i = 0; i < 22; i++) glow(side(i) * f(5.5f, 6.5f), f(-9, 9), f(0.5f, 1.2f), new int[]{0x7DF3E1, 0xB79CFF, 0xFFD58A}[i % 3]);
                for (int i = 0; i < 8; i++) glow(f(-5, 5), -8.7f - f(0, 1), f(0.5f, 1.2f), 0x7DF3E1);
                for (int i = 0; i < 8; i++) coral(side(i) * f(5.7f, 6.3f), f(-8, 8), f(0.6f, 0.9f), i % 2 == 0 ? 0x7E6BE0 : 0x4FA3D9, i % 3);
                break;
            default:
                pebbles(60, 0xF3FAFF, 0xA9C9DC, 0.06f, 0.17f);
                for (int i = 0; i < 9; i++) coral(side(i) * f(5.5f, 6), f(-8, 8), f(0.45f, 0.75f), i % 2 == 0 ? 0xF29BA8 : 0xE8D6F2, i % 3);
                for (int i = 0; i < 6; i++) kelp(side(i) * f(5.6f, 6.4f), f(-8.5f, 8.5f), f(0.6f, 1.1f), 0x9CCFB0, 0x4F9C96);
        }
    }

    /** Things close to the pool that every shore has in its own colours. */
    private void dress() {
        int[][] g = {{0x9CCB5A, 0x3E8A55}, {0xB9D77C, 0x5E9E74}, {0xB4D85C, 0x2F7A48}, {0x7FB59A, 0x2F5F62}, {0xB7C95E, 0x4F7A3E}, {0x8FBF82, 0x35685C}, {0x59D6D0, 0x3B4FB0}, {0x9FE0C8, 0x3F96A0}};
        int[][] c = {{0xF2705C, 0xF7A64A, 0xE86FA0}, {0xF59AA6, 0xF9C987, 0xC79BE0}, {0xE8784E, 0xE9B93E, 0xD65F8E}, {0xF0604A, 0xF3A33C, 0xE2527E}, {0xE07A46, 0xD9A93C, 0xB85C7A}, {0xE07052, 0xD8A25A, 0x8E6FB0}, {0xA06BF0, 0x4FC3F0, 0xF07AC8}, {0xF58FB0, 0x9FB4F5, 0xF7C9DD}};
        for (int i = 0; i < 20; i++) grass(side(i) * f(4.95f, 5.6f), -8.2f + i * 0.82f, f(0.5f, 0.95f), g[shore][0], g[shore][1]);
        for (int i = 0; i < 9; i++) grass(f(-5, 5), -7.7f - f(0, 0.8f), f(0.5f, 1), g[shore][0], g[shore][1]);
        for (int i = 0; i < 7; i++) coral(-4.9f + i * 1.63f + f(-0.3f, 0.3f), -7.9f - f(0, 0.5f), f(0.7f, 1.15f), c[shore][i % 3], (i + shore) % 3);
        for (int i = 0; i < 8; i++) coral(side(i) * f(5.3f, 5.8f), -7 + i * 1.75f, f(0.55f, 0.95f), c[shore][(i + 1) % 3], (i / 2 + shore) % 3);
        fan(-4.3f, -8.5f, 1.7f, c[shore][2], 0.15f); fan(4.6f, -8.4f, 1.5f, c[shore][0], -0.2f);
        fan(-5.75f, -2.4f, 1.3f, c[shore][1], 0.5f); fan(5.8f, 1.5f, 1.3f, c[shore][2], -0.5f);
        star(-4.75f, -4.6f, 0.24f, c[shore][0]); star(4.8f, 3.9f, 0.26f, c[shore][1]); star(4.6f, -6.6f, 0.2f, c[shore][2]);
    }

    private static int side(int i) { return (i & 1) == 0 ? -1 : 1; }
}
