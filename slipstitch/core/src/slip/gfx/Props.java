package slip.gfx;

import slip.sim.Course;
import slip.sim.Rng;
import slip.sim.U;

/** The things that stand about on a mountain, each sewn from thread, felt and stuffing. Heights are 1 where not noted. */
final class Props {
    private Props() { }

    static final int SATIN = 0, KNIT = 1, LINEN = 2, FLEECE = 3;
    static final int SNOW = 0, DARK = 1, GREEN = 2, LIGHT = 3, TRUNK = 4, ROCK = 5, GATE = 6, WOOD = 8, ROOF = 9, GLOW = 10,
        CARROT = 11, BLACK = 12, CREAM = 13, RED = 14, TEAL = 15, GOLD = 16, PLUM = 17;

    /** A fir built from rows of loose stitches. */
    static Mesh fir(int seed, boolean far) {
        Mesh m = new Mesh();
        Rng r = new Rng(seed);
        m.with(TRUNK, 0.9f, SATIN).rod(0, -0.06f, 0, 0, 0.3f, 0, 0.030f, 0.024f, far ? 4 : 7);
        int tiers = far ? 5 : 8;
        for (int k = 0; k < tiers; k++) {
            float t = k / (float) (tiers - 1), y = U.mix(0.17f, 0.90f, (float) Math.pow(t, 0.9)), rad = U.mix(0.245f, 0.055f, t) * r.range(0.92f, 1.08f);
            int num = far ? 6 : Math.round(U.mix(13, 6, t));
            float drop = U.mix(0.13f, 0.09f, t), turn = r.range(0, 6.28f);
            for (int i = 0; i < num; i++) {
                float a = turn + (i + r.range(-0.22f, 0.22f)) * 2 * U.PI / num, c = U.cos(a), s = U.sin(a), R = rad * r.range(0.86f, 1.14f);
                float wide = 2 * U.PI * rad / num * (far ? 0.62f : 0.50f);
                float q = r.next();
                m.with(q < 0.24f ? DARK : q < 0.74f ? GREEN : LIGHT, r.range(0.86f, 1.08f), SATIN);
                float ty = y - drop + r.range(-0.012f, 0.012f);
                m.stitch(c * 0.012f, y + 0.075f, s * 0.012f, c * R, ty, s * R, wide, 0.030f, far ? 1 : 3);
                // Snow lies on some of them as a second, shorter stitch.
                if (r.next() < (far ? 0.35f : 0.42f)) {
                    m.with(SNOW, 1.02f, SATIN);
                    float e = r.range(0.55f, 0.86f);
                    m.stitch(c * R * 0.22f, y + 0.066f, s * R * 0.22f, c * R * e, U.mix(y + 0.075f, ty, e) + 0.024f, s * R * e, wide * 0.72f, 0.024f, far ? 1 : 2);
                }
            }
        }
        // The tip: a closed tuft with a dab of snow.
        for (int i = 0; i < 5; i++) {
            float a = i * 1.2566f, c = U.cos(a), s = U.sin(a);
            m.with(i % 2 == 0 ? GREEN : LIGHT, 1, SATIN).stitch(c * 0.002f, 1.06f, s * 0.002f, c * 0.040f, 0.90f, s * 0.040f, 0.036f, 0.012f, far ? 1 : 2);
        }
        m.with(SNOW, 1, SATIN).stitch(0.004f, 1.065f, 0.004f, 0.016f, 1.00f, 0.016f, 0.020f, 0.004f, 1);
        return m;
    }

    static Mesh rock(int seed) {
        Mesh m = new Mesh();
        m.with(ROCK, 0.95f, FLEECE).ball(0, 0.22f, 0, 0.78f, 0.62f, 0.70f, 16, 0.32f, seed);
        m.with(SNOW, 1.02f, FLEECE).ball(0.02f, 0.52f, -0.02f, 0.60f, 0.36f, 0.54f, 14, 0.25f, seed);
        return m;
    }

    static Mesh snowman() {
        Mesh m = new Mesh();
        m.with(SNOW, 1.04f, FLEECE);
        m.ball(0, 0.36f, 0, 0.47f, 0.43f, 0.47f, 18, 0.05f, 1);
        m.ball(0, 0.96f, 0, 0.35f, 0.33f, 0.35f, 16, 0.05f, 2);
        m.ball(0, 1.42f, 0, 0.25f, 0.24f, 0.25f, 16, 0.04f, 3);
        m.with(RED, 1, KNIT).rod(0, 1.19f, 0, 0, 1.27f, 0, 0.255f, 0.235f, 14);
        m.sheet(new float[]{0.10f, 1.22f, 0.25f}, new float[]{0.25f, 1.22f, 0.21f}, new float[]{0.30f, 0.80f, 0.40f}, new float[]{0.14f, 0.80f, 0.42f}, 3);
        m.sheet(new float[]{0.10f, 1.22f, -0.25f}, new float[]{0.25f, 1.22f, -0.21f}, new float[]{0.30f, 0.80f, -0.40f}, new float[]{0.14f, 0.80f, -0.42f}, 3);
        // The nose points up the hill, at whoever comes.
        m.with(CARROT, 1, SATIN).rod(0, 1.42f, -0.22f, 0, 1.39f, -0.52f, 0.045f, 0.008f, 8);
        m.with(BLACK, 1, SATIN);
        m.ball(0.09f, 1.50f, -0.215f, 0.030f, 0.030f, 0.018f, 8, 0, 1);
        m.ball(-0.09f, 1.50f, -0.215f, 0.030f, 0.030f, 0.018f, 8, 0, 1);
        for (int i = 0; i < 3; i++) m.ball(0, 1.10f - i * 0.15f, -0.335f + (i == 2 ? 0.01f : i == 0 ? 0.02f : 0), 0.034f, 0.034f, 0.018f, 8, 0, 1);
        m.with(TEAL, 1, KNIT).rod(0, 1.55f, 0, 0, 1.63f, 0, 0.225f, 0.215f, 14);
        m.ball(0, 1.62f, 0, 0.205f, 0.17f, 0.205f, 14, 0, 1);
        m.with(CREAM, 1, FLEECE).ball(0, 1.82f, 0, 0.075f, 0.075f, 0.075f, 10, 0.2f, 3);
        m.with(WOOD, 0.8f, SATIN).rod(0.30f, 1.02f, 0, 0.78f, 1.32f, 0.02f, 0.022f, 0.012f, 6);
        m.rod(-0.30f, 1.02f, 0, -0.80f, 1.22f, 0.02f, 0.022f, 0.012f, 6);
        return m;
    }

    /** A hut one unit wide. */
    static Mesh hut() {
        Mesh m = new Mesh();
        float w = 0.5f, d = 0.62f, h = 0.52f, top = 0.98f;
        for (int i = 0; i < 6; i++) {
            float y = 0.02f + i * 0.092f;
            m.with(WOOD, i % 2 == 0 ? 1 : 0.88f, SATIN);
            m.rod(-w - 0.03f, y, -d, w + 0.03f, y, -d, 0.052f, 0.052f, 7);
            m.rod(-w - 0.03f, y, d, w + 0.03f, y, d, 0.052f, 0.052f, 7);
            m.rod(-w, y, -d - 0.03f, -w, y, d + 0.03f, 0.052f, 0.052f, 7);
            m.rod(w, y, -d - 0.03f, w, y, d + 0.03f, 0.052f, 0.052f, 7);
        }
        for (int s = -1; s <= 1; s += 2) {
            m.with(WOOD, 0.95f, SATIN);
            m.sheet(new float[]{-w, h, s * d}, new float[]{w, h, s * d}, new float[]{0.02f, top - 0.05f, s * d}, new float[]{-0.02f, top - 0.05f, s * d}, 3);
            // A lit window with a cross of thread.
            m.with(GLOW, 1.1f, LINEN).sheet(new float[]{-0.17f, 0.16f, s * (d + 0.060f)}, new float[]{0.17f, 0.16f, s * (d + 0.060f)}, new float[]{0.17f, 0.42f, s * (d + 0.060f)}, new float[]{-0.17f, 0.42f, s * (d + 0.060f)}, 6);
            m.with(CREAM, 1, SATIN);
            m.rod(-0.19f, 0.29f, s * (d + 0.066f), 0.19f, 0.29f, s * (d + 0.066f), 0.014f, 0.014f, 5);
            m.rod(0, 0.15f, s * (d + 0.066f), 0, 0.43f, s * (d + 0.066f), 0.014f, 0.014f, 5);
            m.with(RED, 1, SATIN);
            m.sheet(new float[]{0.18f, 0.15f, s * (d + 0.062f)}, new float[]{0.30f, 0.15f, s * (d + 0.062f)}, new float[]{0.30f, 0.43f, s * (d + 0.062f)}, new float[]{0.18f, 0.43f, s * (d + 0.062f)}, 6);
            m.sheet(new float[]{-0.30f, 0.15f, s * (d + 0.062f)}, new float[]{-0.18f, 0.15f, s * (d + 0.062f)}, new float[]{-0.18f, 0.43f, s * (d + 0.062f)}, new float[]{-0.30f, 0.43f, s * (d + 0.062f)}, 6);
            m.with(GLOW, 1.1f, LINEN).sheet(new float[]{s * (w + 0.060f), 0.16f, -0.16f}, new float[]{s * (w + 0.060f), 0.16f, 0.16f}, new float[]{s * (w + 0.060f), 0.42f, 0.16f}, new float[]{s * (w + 0.060f), 0.42f, -0.16f}, 6);
        }
        // The roof is a folded quilt with snow on it.
        for (int s = -1; s <= 1; s += 2) for (int i = 0; i < 5; i++) {
            float a = i / 5f, b = (i + 1) / 5f, x0 = s * 0.66f * (1 - a), x1 = s * 0.66f * (1 - b), y0 = U.mix(0.42f, 1.03f, a), y1 = U.mix(0.42f, 1.03f, b);
            m.with(i == 0 ? ROOF : SNOW, 1, i == 0 ? SATIN : FLEECE);
            m.rod((x0 + x1) / 2, (y0 + y1) / 2, -d - 0.13f, (x0 + x1) / 2, (y0 + y1) / 2, d + 0.13f, i == 0 ? 0.075f : 0.088f, i == 0 ? 0.075f : 0.088f, 8);
        }
        m.with(SNOW, 1, FLEECE).rod(0, 1.05f, -d - 0.13f, 0, 1.05f, d + 0.13f, 0.085f, 0.085f, 8);
        m.with(ROCK, 0.9f, LINEN).rod(0.28f, 0.7f, 0.25f, 0.28f, 1.12f, 0.25f, 0.08f, 0.08f, 6);
        m.with(SNOW, 1, FLEECE).ball(0.28f, 1.15f, 0.25f, 0.10f, 0.05f, 0.10f, 8, 0.1f, 2);
        return m;
    }

    /** One side of a gate, in metres: a tall needle with a pennant that points at the way through (+x). */
    static Mesh gate() {
        Mesh m = new Mesh();
        m.with(CREAM, 1.05f, SATIN).rod(0, -0.2f, 0, 0, 2.05f, 0, 0.055f, 0.050f, 10);
        // The needle's eye.
        for (int i = 0; i < 10; i++) {
            float a = i * U.PI / 5, b = (i + 1) * U.PI / 5;
            m.rod(U.sin(a) * 0.085f, 2.27f - U.cos(a) * 0.23f, 0, U.sin(b) * 0.085f, 2.27f - U.cos(b) * 0.23f, 0, 0.032f, 0.032f, 6);
        }
        // Three bound rings and the pennant, in rows of satin stitch.
        m.with(GATE, 1, SATIN);
        for (int i = 0; i < 3; i++) m.rod(0, 0.30f + i * 0.16f, 0, 0, 0.38f + i * 0.16f, 0, 0.068f, 0.068f, 10);
        int rows = 9;
        for (int i = 0; i < rows; i++) {
            float y = 1.98f - i * 0.115f, L = 1.18f * (1 - i / (float) rows * 0.98f) + 0.06f;
            m.with(GATE, i % 2 == 0 ? 1.02f : 0.93f, SATIN).rod(0.03f, y, 0, L, y - 0.02f * L, 0.02f, 0.062f, 0.045f, 7);
        }
        return m;
    }

    /** The finish, in metres, for a run 2 * half wide: posts, a quilted banner and strings of pennants. */
    static Mesh arch(float half, boolean finish) {
        Mesh m = new Mesh();
        // The finish hangs high enough for the eye to pass below it.
        float up = finish ? 2.4f : 0;
        for (int s = -1; s <= 1; s += 2) {
            m.with(finish ? RED : WOOD, 1, SATIN).rod(s * half, -1, 0, s * half, 5.2f + up, 0, 0.16f, 0.15f, 12);
            m.with(CREAM, 1, SATIN);
            for (int i = 0; i < (finish ? 6 : 4); i++) m.rod(s * half, 0.7f + i * 1.1f, 0, s * half, 1.05f + i * 1.1f, 0, 0.172f, 0.172f, 12);
            m.with(GOLD, 1, FLEECE).ball(s * half, 5.35f + up, 0, 0.30f, 0.30f, 0.30f, 12, 0.1f, 4);
        }
        int n = finish ? 16 : 12;
        float a = -half * 0.62f, w = half * 1.24f / n;
        for (int i = 0; i < n; i++) for (int k = 0; k < 2; k++) {
            float x = a + i * w, u0 = (i - n / 2f) / (n / 2f), u1 = (i + 1 - n / 2f) / (n / 2f);
            float y0 = 4.35f + up + 0.45f * u0 * u0 - k * 0.62f, y1 = 4.35f + up + 0.45f * u1 * u1 - k * 0.62f;
            boolean on = (i + k) % 2 == 0;
            m.with(finish ? on ? CREAM : BLACK : on ? TEAL : CREAM, 1, SATIN);
            m.sheet(new float[]{x, y0 - 0.62f, 0}, new float[]{x + w, y1 - 0.62f, 0}, new float[]{x + w, y1, 0}, new float[]{x, y0, 0}, 2.4f);
        }
        for (int s = -1; s <= 1; s += 2) m.with(BLACK, 1, SATIN).rod(s * half * 0.62f, 4.8f + up, 0, s * half, 5.1f + up, 0, 0.03f, 0.03f, 5);
        return m;
    }

    /** A string of little flags along the run's edge, 6 m long. */
    static Mesh bunting() {
        Mesh m = new Mesh();
        int[] cols = {RED, GOLD, TEAL, CREAM, PLUM};
        m.with(WOOD, 0.9f, SATIN).rod(0, -0.2f, 0, 0, 1.5f, 0, 0.045f, 0.04f, 7);
        for (int i = 0; i < 8; i++) {
            float t = i / 8f, u = (i + 1) / 8f, y0 = 1.45f - 1.4f * t * (1 - t), y1 = 1.45f - 1.4f * u * (1 - u), z0 = t * 6, z1 = u * 6;
            m.with(BLACK, 1.3f, SATIN).rod(0, y0, z0, 0, y1, z1, 0.012f, 0.012f, 4);
            m.with(cols[i % 5], 1, SATIN);
            m.sheet(new float[]{0, y0, z0 + 0.1f}, new float[]{0, y1, z1 - 0.1f}, new float[]{0.04f, (y0 + y1) / 2 - 0.55f, (z0 + z1) / 2 + 0.02f}, new float[]{0.04f, (y0 + y1) / 2 - 0.55f, (z0 + z1) / 2 - 0.02f}, 3);
        }
        return m;
    }

    // ---- Things to do, sewn right on to the snow -------------------------------------------------------------------

    /** A place seen from a thing: metres along, across and up from the snow. */
    private static float[] at(Course c, Course.Thing t, float along, float across, float up) {
        float sn = U.sin(t.dir), cs = U.cos(t.dir), x = t.x + along * sn + across * cs, z = t.z + along * cs - across * sn;
        return new float[]{x, World.snow(c, x, z) + up, z};
    }

    private static void sew(Mesh m, float[] a, float[] b, float wide, float bow, int parts) { m.stitch(a[0], a[1], a[2], b[0], b[1], b[2], wide, bow, parts); }
    private static void rod(Mesh m, float[] a, float[] b, float ra, float rb, int seg) { m.rod(a[0], a[1], a[2], b[0], b[1], b[2], ra, rb, seg); }

    /** Everything of one stretch that never moves; null when there is nothing. */
    static Mesh works(Course c, float z0, float z1) {
        Mesh m = null;
        for (Course.Thing t : c.works) {
            if (t.z < z0 || t.z >= z1 || t.sway > 0 || t.kind == Course.BUTTON) continue;
            if (m == null) m = new Mesh();
            Rng r = new Rng(t.id * 7 + 3);
            switch (t.kind) {
                case Course.PAD: pad(m, c, t); break;
                case Course.STREAM: stream(m, c, t, r); break;
                case Course.RAMP: ramp(m, c, t); break;
                case Course.RAIL: rail(m, c, t); break;
                case Course.LOG: if (t.id % 3 == 2) hurdle(m, c, t); else log(m, c, t); break;
                default:
            }
        }
        return m;
    }

    /** Fat golden arrows bordered in red, each laid from cords side by side. */
    private static void pad(Mesh m, Course c, Course.Thing t) {
        for (int i = 0; i < 4; i++) for (int s = -1; s <= 1; s += 2) for (int k = 0; k < 6; k++) {
            float a = -1.85f + i * 1.6f - k * 0.145f, y = k == 0 || k == 5 ? 0.035f : 0.06f;
            m.with(k == 0 || k == 5 ? RED : GOLD, k % 2 == 0 ? 1.15f : 1.02f, SATIN);
            float[] was = at(c, t, a, 0, y);
            for (int q = 1; q <= 3; q++) {
                float[] now = at(c, t, a - q * 0.30f, s * q * 0.45f, y);
                rod(m, was, now, 0.088f, 0.088f, 6);
                was = now;
            }
        }
    }

    /** Running water: long loose stitches across the whole run. */
    private static void stream(Mesh m, Course c, Course.Thing t, Rng r) {
        int rows = 11;
        for (int i = 0; i < rows; i++) {
            float a = (i / (rows - 1f) - 0.5f) * (t.len - 0.3f), b = -t.wide / 2 + r.range(0, 1.6f);
            boolean edge = i == 0 || i == rows - 1;
            while (b < t.wide / 2) {
                float l = edge ? r.range(0.7f, 1.2f) : r.range(1.7f, 3.0f), wave = 0.22f * U.sin(b * 0.9f);
                m.with(edge ? CREAM : r.next() < 0.16f ? CREAM : TEAL, edge ? 1 : r.range(0.85f, 1.3f), SATIN);
                sew(m, at(c, t, a + wave, b, edge ? 0.03f : 0.01f), at(c, t, a + 0.22f * U.sin((b + l) * 0.9f), b + l, edge ? 0.03f : 0.01f), edge ? 0.20f : 0.25f, edge ? 0.10f : 0.05f, 3);
                b += l * 0.94f;
            }
        }
    }

    /** A padded ramp in broad stripes, with a pennant on each side of its edge. */
    private static void ramp(Mesh m, Course c, Course.Thing t) {
        int n = 14;
        float w = t.wide / 2, step = t.len / n, rad = step * 0.62f;
        for (int i = 0; i < n; i++) {
            float a = (i + 0.5f) * step, h = Course.rise(t, a) - rad * 0.8f;
            m.with(i == n - 1 ? GOLD : (i / 2) % 2 == 0 ? GATE : CREAM, 1.05f, SATIN);
            float[] p = at(c, t, a - t.len / 2, 0, h);
            rod(m, at(c, t, a - t.len / 2, -w, h), p, rad, rad, 8);
            rod(m, at(c, t, a - t.len / 2, w, h), p, rad, rad, 8);
            // Closed at the sides down to the snow.
            if (i > 2) for (int s = -1; s <= 1; s += 2) {
                m.with(PLUM, 0.9f, SATIN);
                float a0 = i * step - t.len / 2, a1 = a0 + step;
                m.sheet(at(c, t, a0, s * w, -0.1f), at(c, t, a1, s * w, -0.1f), at(c, t, a1, s * w, h), at(c, t, a0, s * w, h), 2);
            }
        }
        m.with(PLUM, 0.8f, SATIN).sheet(at(c, t, t.len / 2, -w, -0.1f), at(c, t, t.len / 2, w, -0.1f), at(c, t, t.len / 2, w, t.high - 0.1f), at(c, t, t.len / 2, -w, t.high - 0.1f), 2);
        for (int s = -1; s <= 1; s += 2) {
            float x = s * (w + 0.35f);
            m.with(CREAM, 1.05f, SATIN);
            rod(m, at(c, t, t.len / 2, x, -0.2f), at(c, t, t.len / 2, x, t.high + 1.5f), 0.05f, 0.045f, 7);
            m.with(GOLD, 1, SATIN);
            for (int i = 0; i < 6; i++) rod(m, at(c, t, t.len / 2, x, t.high + 1.42f - i * 0.11f), at(c, t, t.len / 2, x + s * (0.85f - i * 0.14f), t.high + 1.40f - i * 0.11f), 0.06f, 0.045f, 6);
        }
    }

    /** A long bolster to slide along, striped like a stick of rock. */
    private static void rail(Mesh m, Course c, Course.Thing t) {
        int[] cols = {PLUM, GOLD, TEAL, CREAM};
        float rad = 0.19f;
        int n = (int) (t.len / 0.85f);
        for (int i = 0; i < n; i++) {
            float a = i * t.len / n, b = (i + 1) * t.len / n;
            m.with(cols[i % 4], 1.08f, SATIN);
            rod(m, at(c, t, a - t.len / 2, 0, Course.rise(t, a) - rad), at(c, t, b - t.len / 2, 0, Course.rise(t, b) - rad), rad, rad, 10);
            if (i % 4 == 3) {
                m.with(WOOD, 0.9f, SATIN);
                rod(m, at(c, t, b - t.len / 2, -0.24f, -0.2f), at(c, t, b - t.len / 2, 0, Course.rise(t, b) - rad), 0.06f, 0.05f, 6);
                rod(m, at(c, t, b - t.len / 2, 0.24f, -0.2f), at(c, t, b - t.len / 2, 0, Course.rise(t, b) - rad), 0.06f, 0.05f, 6);
            }
        }
        m.with(GOLD, 1.1f, FLEECE);
        float[] e = at(c, t, t.len / 2, 0, t.high - rad);
        m.ball(e[0], e[1], e[2], 0.24f, 0.24f, 0.24f, 10, 0.1f, 2);
    }

    /** A felled trunk, wound with bright bands so that nobody overlooks it. */
    private static void log(Mesh m, Course c, Course.Thing t) {
        int n = 10;
        float w = t.wide / 2;
        for (int i = 0; i < n; i++) {
            float a = -w + i * t.wide / n, b = a + t.wide / n;
            boolean band = i % 3 == 1;
            float rad = band ? 0.285f : 0.26f;
            m.with(band ? GATE : WOOD, band ? 1.05f : i % 2 == 0 ? 1 : 0.9f, SATIN);
            rod(m, at(c, t, 0, a, 0.24f), at(c, t, 0, b, 0.24f), rad, rad, 10);
        }
        m.with(CREAM, 1, LINEN);
        for (int s = -1; s <= 1; s += 2) rod(m, at(c, t, 0, s * (w - 0.02f), 0.24f), at(c, t, 0, s * (w + 0.03f), 0.24f), 0.22f, 0.22f, 10);
        m.with(SNOW, 1.02f, FLEECE);
        for (int i = 0; i < 4; i++) { float[] p = at(c, t, 0.03f, -w + (i + 0.5f) * t.wide / 4, 0.46f); m.ball(p[0], p[1], p[2], 0.42f, 0.09f, 0.20f, 10, 0.3f, i + t.id); }
    }

    /** A bar in two colours on short posts. */
    private static void hurdle(Mesh m, Course c, Course.Thing t) {
        int n = 9;
        float w = t.wide / 2;
        for (int i = 0; i < n; i++) {
            float a = -w + i * t.wide / n, b = a + t.wide / n;
            m.with(i % 2 == 0 ? GATE : CREAM, 1.05f, SATIN);
            rod(m, at(c, t, 0, a, 0.44f), at(c, t, 0, b, 0.44f), 0.10f, 0.10f, 9);
        }
        m.with(WOOD, 0.95f, SATIN);
        for (int i = 0; i <= 3; i++) { float a = -w + i * t.wide / 3; rod(m, at(c, t, 0, a, -0.2f), at(c, t, 0, a, 0.66f), 0.075f, 0.07f, 8); }
    }

    /** A coat button a skier can bounce on. */
    static Mesh button() {
        Mesh m = new Mesh();
        m.with(PLUM, 0.8f, SATIN).rod(0, -0.35f, 0, 0, 0.10f, 0, 0.75f, 0.95f, 24);
        m.with(GOLD, 1.05f, SATIN).rod(0, 0.08f, 0, 0, 0.24f, 0, 1.36f, 1.42f, 32);
        for (int i = 0; i < 28; i++) {
            float a = i * U.PI / 14, b = (i + 1) * U.PI / 14;
            m.with(i % 4 < 2 ? RED : CREAM, 1.05f, SATIN).rod(U.sin(a) * 1.33f, 0.26f, U.cos(a) * 1.33f, U.sin(b) * 1.33f, 0.26f, U.cos(b) * 1.33f, 0.12f, 0.12f, 7);
        }
        for (int i = 0; i < 4; i++) {
            float x = (i & 1) == 0 ? 0.36f : -0.36f, z = i < 2 ? 0.36f : -0.36f;
            m.with(BLACK, 1, SATIN).rod(x, 0.2f, z, x, 0.252f, z, 0.19f, 0.19f, 12);
        }
        m.with(RED, 1.05f, SATIN);
        for (int k = -1; k <= 1; k++) {
            m.stitch(-0.36f + k * 0.07f, 0.26f, -0.36f - k * 0.07f, 0.36f + k * 0.07f, 0.26f, 0.36f - k * 0.07f, 0.05f, 0.07f, 5);
            m.stitch(-0.36f + k * 0.07f, 0.28f, 0.36f + k * 0.07f, 0.36f + k * 0.07f, 0.28f, -0.36f + k * 0.07f, 0.05f, 0.07f, 5);
        }
        return m;
    }

    /** A ball of wool, one unit in radius, wound every which way. */
    static Mesh wool() {
        Mesh m = new Mesh();
        m.with(GATE, 0.85f, SATIN).ball(0, 0, 0, 0.94f, 0.94f, 0.94f, 20, 0, 1);
        Rng r = new Rng(8);
        for (int k = 0; k < 15; k++) {
            float yaw = r.range(0, 6.28f), tip = r.range(0, 3.14f), off = r.range(-0.55f, 0.55f), rad = U.sqrt(1 - off * off) * 0.97f;
            float nx = U.sin(tip) * U.cos(yaw), ny = U.cos(tip), nz = U.sin(tip) * U.sin(yaw);
            float[] n = {nx, ny, nz}, u = M4.cross(n, U.abs(ny) > 0.9f ? new float[]{1, 0, 0} : new float[]{0, 1, 0});
            M4.unit(u);
            float[] w = M4.cross(n, u);
            m.with(k % 4 == 0 ? CREAM : k % 4 == 1 ? GOLD : GATE, k % 4 == 2 ? 1.15f : 1, SATIN);
            for (int i = 0; i < 16; i++) {
                float a = i * U.PI / 8, b = (i + 1) * U.PI / 8, ca = U.cos(a) * rad, sa = U.sin(a) * rad, cb = U.cos(b) * rad, sb = U.sin(b) * rad;
                m.rod(nx * off + u[0] * ca + w[0] * sa, ny * off + u[1] * ca + w[1] * sa, nz * off + u[2] * ca + w[2] * sa,
                    nx * off + u[0] * cb + w[0] * sb, ny * off + u[1] * cb + w[1] * sb, nz * off + u[2] * cb + w[2] * sb, 0.075f, 0.075f, 5);
            }
        }
        return m;
    }

    /** A felt penguin about one unit tall and a half, looking to +z. */
    static Mesh penguin() {
        Mesh m = new Mesh();
        m.with(BLACK, 1.25f, FLEECE).ball(0, 0.78f, 0, 0.52f, 0.74f, 0.46f, 18, 0.03f, 2);
        m.ball(0, 1.62f, 0.02f, 0.40f, 0.38f, 0.38f, 16, 0.02f, 3);
        m.with(CREAM, 1.05f, FLEECE).ball(0, 0.72f, 0.13f, 0.42f, 0.62f, 0.38f, 16, 0.02f, 4);
        for (int s = -1; s <= 1; s += 2) {
            m.with(CREAM, 1.05f, FLEECE).ball(s * 0.14f, 1.64f, 0.20f, 0.18f, 0.20f, 0.20f, 12, 0, 1);
            m.with(BLACK, 0.7f, SATIN).ball(s * 0.15f, 1.69f, 0.385f, 0.050f, 0.060f, 0.03f, 8, 0, 1);
            m.with(CARROT, 1, SATIN).ball(s * 0.20f, 0.05f, 0.18f, 0.17f, 0.07f, 0.27f, 10, 0.05f, 1);
            m.with(BLACK, 1.15f, FLEECE);
            m.stitch(s * 0.42f, 1.16f, 0, s * 0.78f, 0.50f, 0.04f, 0.17f, 0.06f, 4);
            m.stitch(s * 0.42f, 1.16f, 0.02f, s * 0.76f, 0.50f, 0.06f, 0.15f, -0.06f, 4);
        }
        m.with(CARROT, 1.05f, SATIN).rod(0, 1.56f, 0.34f, 0, 1.52f, 0.66f, 0.10f, 0.015f, 9);
        // A scarf, as is proper up here.
        m.with(RED, 1, KNIT).rod(0, 1.26f, 0, 0, 1.38f, 0, 0.41f, 0.37f, 16);
        m.sheet(new float[]{0.16f, 1.30f, 0.40f}, new float[]{0.36f, 1.30f, 0.33f}, new float[]{0.38f, 0.86f, 0.48f}, new float[]{0.18f, 0.86f, 0.54f}, 3);
        return m;
    }

    /** What the big pompom hangs from: two posts and a beam, in metres. */
    static Mesh gallows() {
        Mesh m = new Mesh();
        for (int s = -1; s <= 1; s += 2) for (int i = 0; i < 6; i++) {
            float x = s * (Course.FRAME - 0.18f * i), y = -0.8f + i * 1.45f;
            m.with(i % 2 == 0 ? GATE : CREAM, 1, SATIN).rod(x, y, 0, x - s * 0.18f, y + 1.45f, 0, 0.17f, 0.17f, 10);
        }
        float b = Course.FRAME - 0.95f, l = 2 * b / 15;
        for (int i = 0; i < 15; i++) m.with(i % 2 == 0 ? CREAM : GATE, 1, SATIN).rod(-b + i * l, 7.75f, 0, -b + (i + 1) * l, 7.75f, 0, 0.15f, 0.15f, 9);
        for (int s = -1; s <= 1; s += 2) m.with(GOLD, 1, FLEECE).ball(s * b, 7.95f, 0, 0.30f, 0.30f, 0.30f, 12, 0.1f, 4);
        return m;
    }

    static Mesh pom() {
        Mesh m = new Mesh();
        Rng r = new Rng(4);
        m.with(PLUM, 0.9f, FLEECE).ball(0, 0, 0, 0.72f, 0.72f, 0.72f, 14, 0.2f, 3);
        // Tufts sticking out all round.
        for (int i = 0; i < 150; i++) {
            float y = 1 - 2 * (i + 0.5f) / 150, a = i * 2.39996f, q = U.sqrt(1 - y * y), x = U.cos(a) * q, z = U.sin(a) * q, k = r.range(0.94f, 1.10f);
            m.with(i % 3 == 0 ? GOLD : PLUM, r.range(0.9f, 1.25f), SATIN).stitch(x * 0.55f, y * 0.55f, z * 0.55f, x * k, y * k, z * k, 0.11f, 0.02f, 2);
        }
        return m;
    }

    static Mesh bead() {
        Mesh m = new Mesh();
        m.with(GOLD, 1, SATIN).ball(0, 0, 0, 1, 1, 1, 8, 0, 1);
        return m;
    }
}
