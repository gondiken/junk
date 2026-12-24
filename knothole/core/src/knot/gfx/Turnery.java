package knot.gfx;

import knot.sim.Hole;
import knot.sim.Noise;
import knot.sim.Prop;

/** Turns every tree, toadstool, stone and wheel from glued-up wood. */
final class Turnery {
    private Turnery() {}

    static final float[] BRASS = {0.86f, 0.66f, 0.32f}, PEARL = {0.92f, 0.92f, 0.88f}, WALNUT = {0.42f, 0.27f, 0.17f}, HOLLY = {0.95f, 0.90f, 0.78f},
        PADAUK = {0.74f, 0.27f, 0.13f}, CHERRY = {0.72f, 0.42f, 0.25f}, EBONY = {0.16f, 0.13f, 0.12f}, OAK = {0.70f, 0.52f, 0.32f};

    /** Leaf woods of each world, darkest at the foot. */
    private static final float[][][] LEAF = {
        {{0.24f, 0.36f, 0.17f}, {0.32f, 0.46f, 0.20f}, {0.44f, 0.56f, 0.25f}, {0.60f, 0.66f, 0.32f}},
        {{0.30f, 0.40f, 0.28f}, {0.40f, 0.50f, 0.32f}, {0.52f, 0.60f, 0.38f}, {0.66f, 0.68f, 0.44f}},
        {{0.18f, 0.30f, 0.27f}, {0.22f, 0.40f, 0.33f}, {0.30f, 0.50f, 0.38f}, {0.44f, 0.60f, 0.42f}},
        {{0.20f, 0.36f, 0.30f}, {0.28f, 0.46f, 0.35f}, {0.42f, 0.57f, 0.40f}, {0.62f, 0.68f, 0.46f}},
        {{0.36f, 0.40f, 0.20f}, {0.46f, 0.48f, 0.24f}, {0.58f, 0.56f, 0.30f}, {0.70f, 0.64f, 0.38f}},
        {{0.52f, 0.24f, 0.13f}, {0.66f, 0.34f, 0.15f}, {0.78f, 0.47f, 0.18f}, {0.88f, 0.62f, 0.26f}},
        {{0.74f, 0.30f, 0.36f}, {0.86f, 0.42f, 0.42f}, {0.95f, 0.58f, 0.50f}, {1.0f, 0.76f, 0.62f}},
        {{0.40f, 0.42f, 0.56f}, {0.52f, 0.55f, 0.68f}, {0.68f, 0.70f, 0.78f}, {0.85f, 0.86f, 0.88f}}
    };

    static void all(Shapes s, Hole h) {
        for (Prop p : h.props) one(s, h, p);
    }

    /**
     * A crown as the tree carvers of the Ore Mountains make it: tier above tier of thin shavings, each still fixed to the trunk and
     * curled over at its end. shape gives the width of a tier at a height from 0 to 1.
     */
    private static void crown(Shapes s, float[][] leaf, float y0, float y1, float r, int kind, int seed, int tiers, int curls) {
        for (int k = 0; k < tiers; k++) {
            float t = (k + 0.5f) / tiers, x;
            if (kind == 0) x = (float) Math.sin(Math.acos(1 - 2 * (0.12f + 0.84f * t))); // ball
            else if (kind == 1) x = 1.04f - 0.86f * t; // cone
            else x = (float) Math.pow(Math.sin(Math.PI * Math.pow(0.08f + 0.88f * t, 0.62)), 0.8); // flame
            int n = Math.max(6, Math.round(curls * (0.5f + 0.5f * x)));
            float gap = (y1 - y0) / tiers, y = y0 + gap * k, spin = k * 0.38f + Noise.hash(seed, k, 5) * 0.3f;
            for (int i = 0; i < n; i++) {
                float h = Noise.hash(seed + i, k, 3), g = Noise.hash(seed + i, k, 7), e = Noise.hash(seed + i, k, 11);
                shaving(s, leaf, (i + spin + 0.4f * (h - 0.5f)) * 6.2832f / n, y + gap * 0.5f * (e - 0.5f), r * x * (0.80f + 0.30f * g), gap * (1.15f + 0.5f * e), 6.2832f / n * (0.34f + 0.1f * h), t + (h - 0.5f) * 0.5f, kind == 1 ? -0.35f : -0.1f + 0.7f * t);
            }
        }
    }

    private static final int ARM = 3, CURL = 6;
    private static final float[] PATH = new float[(ARM + CURL + 1) * 5];

    /** One shaving: out from the trunk at height y to a reach, then rolled up into a curl. wide is half its angle, rise lifts the arm. */
    private static void shaving(Shapes s, float[][] leaf, float turn, float y, float reach, float roll, float wide, float shade, float rise) {
        float q = Math.min(roll * 0.5f, reach * 0.42f), ca = (float) Math.cos(turn), sa = (float) Math.sin(turn), bx = reach - q, by = y + rise * reach * 0.5f;
        float[] p = PATH;
        int n = ARM + CURL;
        for (int i = 0; i <= n; i++) {
            float x, h;
            if (i <= ARM) { float t = i / (float) ARM; x = 0.03f + (bx - 0.03f) * t; h = y + (by - y) * t * t; }
            else {
                // Up round the outside and back in, ever tighter.
                float t = (i - ARM) / (float) CURL, a = -1.5708f + 5.2f * t, e = q * (1 - 0.62f * t);
                x = bx + (float) Math.cos(a) * e; h = by + q + (float) Math.sin(a) * e - q * 0.15f * t;
            }
            p[i * 5] = x; p[i * 5 + 1] = h;
            p[i * 5 + 4] = reach * wide * (i <= ARM ? 0.25f + 0.75f * i / ARM : 1 - 0.35f * (i - ARM) / CURL);
        }
        for (int i = 0; i <= n; i++) {
            int a = Math.max(0, i - 1) * 5, b = Math.min(n, i + 1) * 5;
            float dx = p[b] - p[a], dy = p[b + 1] - p[a + 1], l = (float) Math.sqrt(dx * dx + dy * dy) + 1e-6f;
            p[i * 5 + 2] = dy / l; p[i * 5 + 3] = -dx / l;
        }
        for (int i = 0; i < n; i++) {
            float t = clamp(shade * 2.2f + 1.5f * i / n - 0.4f), pale = i / (float) n * 0.22f;
            int c = Math.min(2, (int) t);
            float f = t - c;
            s.paint(mix(leaf[c][0], leaf[c + 1][0], f, pale, 0.96f), mix(leaf[c][1], leaf[c + 1][1], f, pale, 0.88f), mix(leaf[c][2], leaf[c + 1][2], f, pale, 0.62f), 21);
            for (int k : CORNERS) {
                int o = (i + (k == 1 || k == 2 || k == 4 ? 1 : 0)) * 5, side = k == 2 || k == 4 || k == 5 ? 1 : -1;
                float x = p[o], w = p[o + 4] * side, nx = p[o + 2], tilt = 0.45f * side;
                float mx = nx * ca - sa * tilt, mz = nx * sa + ca * tilt, ml = (float) Math.sqrt(mx * mx + mz * mz + p[o + 3] * p[o + 3]);
                s.vertex(x * ca - w * sa, p[o + 1], x * sa + w * ca, mx / ml, p[o + 3] / ml, mz / ml, 0.1f + 0.8f * (o / 5) / n, 0.5f + 0.4f * side, reach * 2.5f, reach * wide * 2.5f);
            }
        }
    }
    private static final int[] CORNERS = {0, 1, 2, 3, 4, 5};
    private static float clamp(float t) { return t < 0 ? 0 : t > 3 ? 3 : t; }
    private static float mix(float a, float b, float t, float pale, float to) { float v = a + (b - a) * t; return v + (to - v) * pale; }

    static void one(Shapes s, Hole h, Prop p) {
        float[][] leaf = LEAF[h.world];
        s.at(p.x, p.y, p.z, p.size, p.turn);
        float a = Noise.hash(p.seed, 9, 1);
        switch (p.kind) {
            case Prop.ROUND:
                s.paint(WALNUT, 10); s.ring(0.15f, 0, 0.075f, 0.16f, -0.02f, 6, 0); s.ring(0.075f, 0.16f, 0.05f, 1.75f, 0, 6, 1);
                crown(s, leaf, 0.55f, 1.7f, 0.72f, 0, p.seed, 6, 15);
                break;
            case Prop.CONE:
                s.paint(WALNUT, 10); s.ring(0.11f, 0, 0.07f, 0.12f, -0.01f, 6, 0); s.ring(0.07f, 0.12f, 0.02f, 1.95f, 0, 6, 1);
                crown(s, leaf, 0.24f, 2.1f, 0.64f, 1, p.seed, 8, 15);
                break;
            case Prop.POPLAR:
                s.paint(WALNUT, 10); s.ring(0.08f, 0, 0.02f, 2.45f, 0, 6, 0);
                crown(s, leaf, 0.2f, 2.65f, 0.36f, 2, p.seed, 10, 9);
                break;
            case Prop.BUSH:
                crown(s, leaf, -0.05f, 0.62f, 0.66f, 0, p.seed, 3, 14);
                break;
            case Prop.TOADSTOOL: {
                s.paint(HOLLY, 11); s.ring(0.24f, -0.05f, 0.15f, 0.25f, -0.02f, 8, 0); s.ring(0.15f, 0.25f, 0.19f, 0.78f, 0, 8, 1);
                s.paint(0.93f, 0.78f, 0.58f, 11); s.ring(0.19f, 0.72f, 0.96f, 0.66f, 0, 24, 2);
                float[][] c = a < 0.5f ? new float[][]{{0.70f, 0.20f, 0.12f}, {0.80f, 0.28f, 0.14f}, {0.86f, 0.38f, 0.17f}, {0.90f, 0.50f, 0.22f}}
                    : new float[][]{{0.62f, 0.24f, 0.36f}, {0.73f, 0.32f, 0.42f}, {0.82f, 0.43f, 0.48f}, {0.90f, 0.58f, 0.56f}};
                float px = 1, py = 0.72f;
                s.paint(HOLLY, 1); s.ring(0.96f, 0.66f, 1, 0.72f, 0, 24, 3);
                for (int k = 1; k <= 5; k++) {
                    double t = k / 5.0 * Math.PI / 2;
                    float x = (float) Math.cos(t), y = 0.72f + 0.5f * (float) Math.sin(t);
                    s.paint(c[Math.min(3, k - 1)], k % 2 == 0 ? 5 : 3);
                    s.ring(px, py, Math.max(0.002f, x), y, 0.012f, k > 3 ? 8 : 16, k);
                    px = x; py = y;
                }
                s.paint(PEARL, 6);
                for (int k = 0; k < 7; k++) {
                    double t = k * 0.9 + a * 6, e = 0.5 + 0.45 * Noise.hash(p.seed, k, 8);
                    stud(s, (float) (Math.cos(t) * Math.cos(e)), (float) (0.72 + 0.5 * Math.sin(e)), (float) (Math.sin(t) * Math.cos(e)), 0.075f + 0.04f * Noise.hash(p.seed, k, 6), 0.55f);
                }
                break;
            }
            case Prop.BOULDER: {
                float px = 0.55f, py = -0.25f;
                for (int k = 1; k <= 6; k++) {
                    float t = k / 6f, x = (float) Math.sqrt(Math.max(0, 1 - Math.pow((t * 1.05f - 0.25f) / 0.8f, 2))) * 0.75f;
                    if (k == 6) x = 0.002f;
                    float y = -0.25f + 1.05f * t, c = 0.85f + 0.3f * Noise.hash(p.seed, k, 4);
                    float[] w = h.world == 7 ? (k % 2 == 0 ? new float[]{0.46f, 0.47f, 0.58f} : new float[]{0.36f, 0.37f, 0.48f}) : k % 3 == 0 ? OAK : k % 3 == 1 ? CHERRY : WALNUT;
                    s.paint(w[0] * c, w[1] * c, w[2] * c, 2);
                    s.ring(px, py, x, y, 0.02f, 9, 0);
                    px = x; py = y;
                }
                break;
            }
            case Prop.SPIRE: {
                float px = 0.42f, py = -0.4f;
                for (int k = 1; k <= 9; k++) {
                    float t = k / 9f, x = 0.40f - 0.13f * t + 0.10f * (Noise.hash(p.seed, k, 5) - 0.5f) + (k == 9 ? 0.07f : k == 8 ? -0.05f : 0), c = 0.86f + 0.26f * Noise.hash(p.seed, k, 4);
                    float[] w = k == 9 ? OAK : k % 4 == 0 ? new float[]{0.86f, 0.56f, 0.34f} : k % 2 == 1 ? PADAUK : CHERRY;
                    s.paint(w[0] * c, w[1] * c, w[2] * c, 2);
                    float y = -0.4f + 3.4f * t;
                    s.ring(px, py, x, py + 0.05f, 0, 9, 0); s.ring(x, py + 0.05f, x, y, 0.01f, 9, 1);
                    px = x; py = y;
                }
                s.ring(px, py, 0.002f, py + 0.06f, 0, 9, 0);
                break;
            }
            case Prop.CACTUS:
                s.paint(leaf[1], 10); s.ring(0.15f, -0.1f, 0.16f, 1.9f, 0.02f, 8, 0); s.paint(leaf[2], 10); s.ring(0.16f, 1.9f, 0.002f, 2.1f, 0.05f, 8, 1);
                s.paint(leaf[1], 0); s.bar(8, 0.4f, 0, 0.8f, 0, 0.1f, 0.34f, 0.84f, 0, 0.1f, 0.46f, 1f, 0, 0.1f, 0.47f, 1.45f, 0, 0.1f, 0.47f, 1.55f, 0, 0.02f);
                s.paint(leaf[2], 0); s.bar(8, 0.4f, 0, 1.05f, 0, 0.09f, -0.3f, 1.1f, 0, 0.09f, -0.4f, 1.22f, 0, 0.09f, -0.4f, 1.6f, 0, 0.09f, -0.4f, 1.7f, 0, 0.02f);
                break;
            case Prop.RIB: {
                s.paint(HOLLY, 1);
                float[] q = new float[13 * 4];
                for (int k = 0; k <= 12; k++) {
                    double t = Math.PI * k / 12;
                    q[k * 4] = (float) Math.cos(t); q[k * 4 + 1] = (float) Math.sin(t) * 1.15f - 0.12f; q[k * 4 + 2] = 0.12f * (float) Math.sin(t); q[k * 4 + 3] = 0.075f + 0.035f * (float) Math.abs(Math.cos(t));
                }
                s.bar(9, 0.42f, q);
                break;
            }
            case Prop.TAIL: {
                float[] c = {0.24f, 0.36f, 0.44f};
                s.paint(c, 0);
                s.bar(10, 0.5f, 0, -0.5f, 0.5f, 0.34f, 0, 0.25f, 0.2f, 0.27f, 0, 0.8f, 0, 0.17f, 0, 1.15f, -0.05f, 0.12f);
                for (int side = -1; side <= 1; side += 2) fluke(s, side);
                break;
            }
            case Prop.GEAR: {
                s.paint(BRASS, 7);
                int teeth = 12;
                float y0 = -0.1f, y1 = 0.34f;
                for (int k = 0; k < teeth * 2; k++) {
                    float t0 = k * 3.14159f / teeth, t1 = (k + 1) * 3.14159f / teeth, q = (k & 1) == 0 ? 0.72f : 0.6f, q2 = (k & 1) == 0 ? 0.6f : 0.72f;
                    float x0 = (float) Math.cos(t0) * q, z0 = (float) Math.sin(t0) * q, x1 = (float) Math.cos(t1) * q, z1 = (float) Math.sin(t1) * q, mx = (float) Math.cos((t0 + t1) / 2), mz = (float) Math.sin((t0 + t1) / 2);
                    quad(s, x0, y0, z0, x0, y1, z0, x1, y1, z1, x1, y0, z1, mx, 0, mz);
                    float e = (k & 1) == 0 ? 1 : -1, xx = (float) Math.cos(t1) * q2, zz = (float) Math.sin(t1) * q2;
                    quad(s, x1, y0, z1, x1, y1, z1, xx, y1, zz, xx, y0, zz, -mz * e, 0, mx * e);
                    s.vertex(0, y1, 0, 0, 1, 0, 0.5f, 0.5f, 1, 1); s.vertex(x0, y1, z0, 0, 1, 0, 0.5f + x0 * 0.4f, 0.5f + z0 * 0.4f, 1, 1); s.vertex(x1, y1, z1, 0, 1, 0, 0.5f + x1 * 0.4f, 0.5f + z1 * 0.4f, 1, 1);
                }
                s.paint(WALNUT, 5); s.ring(0.42f, y1, 0.42f, y1 + 0.05f, 0, 10, 0); s.ring(0.42f, y1 + 0.05f, 0.12f, y1 + 0.05f, 0, 10, 1);
                s.paint(BRASS, 7); s.ring(0.12f, y1 + 0.02f, 0.1f, y1 + 0.2f, 0.01f, 6, 0); s.ring(0.1f, y1 + 0.2f, 0.002f, y1 + 0.24f, 0.01f, 6, 1);
                break;
            }
            case Prop.PEARL: {
                float px = 0, py = -0.02f;
                s.paint(PEARL, 6);
                for (int k = 1; k <= 8; k++) {
                    double t = Math.PI * k / 8;
                    float x = Math.max(0.002f, 0.62f * (float) Math.sin(t)), y = 0.6f - 0.62f * (float) Math.cos(t);
                    s.ring(px, py, x, y, 0.016f, 14, 0);
                    px = x; py = y;
                }
                break;
            }
            default:
        }
    }

    private static void quad(Shapes s, float ax, float ay, float az, float bx, float by, float bz, float cx, float cy, float cz, float dx, float dy, float dz, float nx, float ny, float nz) {
        s.vertex(ax, ay, az, nx, ny, nz, 0.02f, 0.02f, 0.3f, 0.3f); s.vertex(bx, by, bz, nx, ny, nz, 0.02f, 0.98f, 0.3f, 0.3f); s.vertex(cx, cy, cz, nx, ny, nz, 0.98f, 0.98f, 0.3f, 0.3f);
        s.vertex(ax, ay, az, nx, ny, nz, 0.02f, 0.02f, 0.3f, 0.3f); s.vertex(cx, cy, cz, nx, ny, nz, 0.98f, 0.98f, 0.3f, 0.3f); s.vertex(dx, dy, dz, nx, ny, nz, 0.98f, 0.02f, 0.3f, 0.3f);
    }

    /** A flat round inlay lying on a cap. */
    private static void stud(Shapes s, float x, float y, float z, float r, float flat) {
        float nx = x, ny = (y - 0.72f) / (flat * flat) * 1.2f, nz = z, l = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
        nx /= l; ny /= l; nz /= l;
        float ax = nz, az = -nx, q = (float) Math.sqrt(ax * ax + az * az) + 1e-5f;
        ax /= q; az /= q;
        float bx = -az * ny, by = az * nx - ax * nz, bz = ax * ny;
        for (int i = 0; i < 12; i++) {
            for (int k = 0; k < 3; k++) {
                double t = (k == 0 ? 0 : i + k - 1) * Math.PI / 6;
                float c = k == 0 ? 0 : (float) Math.cos(t) * r, e = k == 0 ? 0 : (float) Math.sin(t) * r, up = k == 0 ? 0.022f : 0.004f;
                s.vertex(x + ax * c + bx * e + nx * up, y + by * e + ny * up, z + az * c + bz * e + nz * up, nx, ny, nz, 0.5f + c, 0.5f + e, 1, 1);
            }
        }
    }

    private static void fluke(Shapes s, int side) {
        int m = 8;
        for (int i = 0; i < m; i++) {
            float t0 = i / (float) m, t1 = (i + 1) / (float) m;
            float[] a = edge(t0), b = edge(t1);
            for (int f = -1; f <= 1; f += 2) {
                float n = f;
                float[][] q = {{a[0], a[1]}, {a[0], a[2]}, {b[0], b[2]}, {b[0], b[1]}};
                for (int k : new int[]{0, 1, 2, 0, 2, 3}) s.vertex(q[k][0] * side, q[k][1], -0.05f + f * 0.045f * (1 - q[k][0] * 0.8f), 0, 0.15f, n, i + (k == 0 || k == 1 ? 0 : 0.999f), k == 0 || k == 3 ? 0.01f : 0.99f, 0.14f, 0.4f);
            }
        }
    }
    private static float[] edge(float t) {
        float x = t * 1.05f;
        return new float[]{x, 1.0f + 0.62f * t + 0.1f * (float) Math.sin(t * 3), 1.16f + 0.5f * (float) Math.pow(t, 0.7) + 0.12f * (float) Math.sin(t * 3.14)};
    }
}
