package farpost.gfx;

import farpost.U;
import farpost.sim.Goal;
import farpost.sim.Keeper;

import static farpost.gfx.Pose.*;

/** The movements, written as poses to pass through. Each fills a pose for a moment in time. */
final class Moves {
    private Moves() {}

    private static float[] p(float px, float py, float pz, float yaw, float pitch, float roll, float cyaw, float cpitch, float croll, float hyaw, float hpitch,
                             float lhx, float lhy, float lhz, float rhx, float rhy, float rhz, float lfx, float lfy, float lfz, float rfx, float rfy, float rfz, float lfp, float rfp) {
        float[] v = new float[N];
        float[] s = {px, py, pz, yaw, pitch, roll, cyaw, cpitch, croll, hyaw, hpitch, lhx, lhy, lhz, rhx, rhy, rhz, lfx, lfy, lfz, rfx, rfy, rfz, lfp, rfp, 0.12f, -0.12f};
        System.arraycopy(s, 0, v, 0, s.length);
        return v;
    }

    // ---------------------------------------------------------------- striking the ball. The ball is at the origin, the goal along +z, right-footed.

    /** One stride back, weight on the toes. */
    private static final float[] READY = p(0.47f, 0.90f, -0.98f, -0.22f, 0.10f, 0, 0.08f, 0.06f, 0, 0.10f, 0.02f, 0.13f, -0.42f, 0.14f, -0.14f, -0.42f, 0.06f, 0.56f, 0.085f, -0.80f, 0.36f, 0.10f, -1.24f, 0, 0.25f);
    private static final float[] STEP = p(0.38f, 0.885f, -0.60f, -0.24f, 0.13f, 0, 0.18f, 0.06f, 0, 0.05f, 0.10f, 0.20f, -0.36f, -0.10f, -0.16f, -0.34f, 0.22f, 0.40f, 0.24f, -0.42f, 0.28f, 0.10f, -0.84f, 0.1f, 0.45f);
    private static final float[] BACK = p(0.27f, 0.855f, -0.26f, -0.42f, 0.02f, 0.06f, 0.62f, 0.05f, -0.06f, -0.10f, 0.28f, 0.42f, -0.06f, 0.26f, -0.30f, -0.28f, -0.26f, 0.235f, 0.085f, -0.03f, 0.05f, 0.50f, -0.80f, 0, 1.15f);
    private static final float[] HIT = p(0.235f, 0.865f, -0.11f, 0.12f, -0.04f, 0.10f, -0.10f, 0.16f, -0.06f, 0.0f, 0.30f, 0.44f, -0.14f, -0.12f, -0.24f, -0.34f, 0.14f, 0.235f, 0.085f, -0.03f, 0.0f, 0.155f, -0.10f, 0, 0.80f);
    private static final float[] THROUGH = p(0.21f, 0.93f, 0.08f, 0.42f, -0.16f, 0.06f, -0.55f, 0.24f, 0.0f, 0.06f, 0.04f, 0.42f, -0.10f, -0.30f, -0.26f, -0.20f, 0.34f, 0.235f, 0.135f, 0.02f, 0.12f, 0.74f, 0.62f, 0.32f, 0.25f);
    private static final float[] DOWN = p(0.20f, 0.90f, 0.36f, 0.12f, 0.08f, 0, -0.12f, 0.06f, 0, 0.0f, -0.04f, 0.22f, -0.38f, 0.02f, -0.20f, -0.38f, 0.12f, 0.24f, 0.10f, 0.12f, 0.14f, 0.085f, 0.62f, 0.35f, 0);
    private static final float[] WATCH = p(0.20f, 0.935f, 0.42f, 0, 0.02f, 0, 0, 0, 0, 0, -0.04f, 0.11f, -0.46f, 0.07f, -0.11f, -0.46f, 0.07f, 0.33f, 0.085f, 0.38f, 0.07f, 0.085f, 0.46f, 0, 0);

    private static void through(float[] o, float t, float[] times, float[]... poses) {
        int i = 0;
        while (i < times.length - 2 && t > times[i + 1]) i++;
        float k = U.clamp((t - times[i]) / (times[i + 1] - times[i]), 0, 1);
        float[] a = poses[Math.max(0, i - 1)], b = poses[i], c = poses[i + 1], d = poses[Math.min(poses.length - 1, i + 2)];
        float h = times[i + 1] - times[i], h0 = i > 0 ? h / (times[i + 1] - times[i - 1]) : 0, h1 = i + 2 < times.length ? h / (times[i + 2] - times[i]) : 0;
        float k2 = k * k, k3 = k2 * k;
        for (int n = 0; n < N; n++) {
            float m0 = (c[n] - a[n]) * h0, m1 = (d[n] - b[n]) * h1;
            o[n] = (2 * k3 - 3 * k2 + 1) * b[n] + (k3 - 2 * k2 + k) * m0 + (-2 * k3 + 3 * k2) * c[n] + (k3 - k2) * m1;
        }
    }

    private static final float[] LEAD_T = {0, 0.09f, 0.17f}, SWING_T = {-0.06f, 0, 0.13f, 0.42f, 0.85f};

    /** Waiting beside the ball, breathing. */
    static void ready(float[] o, float clock) {
        System.arraycopy(READY, 0, o, 0, N);
        float b = U.sin(clock * 2.4f), c = U.sin(clock * 1.1f);
        o[PY] += b * 0.006f - 0.004f; o[PX] += c * 0.012f; o[CPITCH] += b * 0.02f; o[LH + 1] += b * 0.008f; o[RH + 1] -= b * 0.008f; o[HYAW] += c * 0.05f;
    }

    /** t seconds into a short run-up that holds at the top of the back-swing. */
    static void lead(float[] o, float t) { through(o, Math.min(t, LEAD_T[2]), LEAD_T, READY, STEP, BACK); if (t > LEAD_T[2]) { o[PY] -= 0.006f * U.sin((t - 0.17f) * 9); o[RF + 1] += 0.02f * U.sin((t - 0.17f) * 7); } }

    /** t seconds from contact, from just before to well after. */
    static void swing(float[] o, float t) { through(o, U.clamp(t, -0.06f, 0.85f), SWING_T, BACK, HIT, THROUGH, DOWN, WATCH); }

    /** A longer run-up for the computer's kicks: from three strides back to the back-swing, over run seconds. */
    static void approach(float[] o, float t, float run, float[] tmp) {
        float left = run - t, to = 0.24f;
        if (left < to) { float k = 1 - left / to; run(tmp, 5.4f * (t), 5.2f, 0.42f, -0.98f - Math.max(0, left - 0.17f) * 4.4f); lead(o, U.lerp(0.02f, 0.17f, k)); blend(o, tmp, o, U.smooth(0, 0.55f, k)); return; }
        run(o, 5.4f * t, 5.2f * U.smooth(-0.1f, 0.15f, t), 0.42f + (left - to) * 0.45f, -1.28f - (left - to) * 4.6f);
    }

    /** Running along +z at speed v; dist is how far, in metres, for the stride. */
    static void run(float[] o, float dist, float v, float x, float z) {
        System.arraycopy(stand(), 0, o, 0, N);
        float amp = U.clamp(v / 5.5f, 0, 1.1f), ph = dist / 2.5f * U.TAU, s = U.sin(ph), c = U.cos(ph);
        o[PX] = x; o[PZ] = z; o[PY] = 0.905f + 0.03f * Math.abs(s) * amp; o[PITCH] = 0.13f * amp; o[YAW] = -s * 0.14f * amp; o[CYAW] = s * 0.42f * amp; o[CPITCH] = 0.05f; o[HYAW] = -s * 0.2f * amp;
        foot(o, LF, LFP, ph, amp, x + 0.09f, z); foot(o, RF, RFP, ph + U.PI, amp, x - 0.09f, z);
        o[LH] = 0.10f; o[LH + 1] = -0.33f; o[LH + 2] = 0.10f - 0.26f * s * amp; o[RH] = -0.10f; o[RH + 1] = -0.33f; o[RH + 2] = 0.10f + 0.26f * s * amp;
        if (amp < 0.5f) { o[LH + 1] = -0.44f; o[RH + 1] = -0.44f; }
    }

    private static void foot(float[] o, int f, int fp, float ph, float amp, float x, float z) {
        float s = U.sin(ph), c = U.cos(ph), lift = Math.max(0, c);
        o[f] = x; o[f + 2] = z + s * 0.42f * amp + 0.02f - lift * 0.12f * amp; o[f + 1] = 0.085f + lift * 0.34f * amp; o[fp] = (s < 0 ? -s * 0.75f : -s * 0.25f) * amp + lift * 0.5f * amp;
    }

    // ---------------------------------------------------------------- everyone else

    static void wall(float[] o, float jump, float clock, int who) {
        System.arraycopy(stand(), 0, o, 0, N);
        float b = U.sin(clock * 2.1f + who * 1.7f);
        o[PY] = 0.93f + b * 0.004f; o[CPITCH] = 0.05f; o[PITCH] = 0.03f; o[HYAW] = 0.12f * U.sin(clock * 0.7f + who * 2.3f); o[HPITCH] = 0.04f;
        // Hands together, low.
        o[LH] = -0.150f; o[LH + 1] = -0.460f; o[LH + 2] = 0.165f; o[RH] = 0.150f; o[RH + 1] = -0.475f; o[RH + 2] = 0.185f;
        if (jump > 0) {
            float k = U.clamp(jump / 0.3f, 0, 1);
            o[PY] += jump; o[LF + 1] += jump * 0.86f + 0.03f * k; o[RF + 1] += jump * 0.86f + 0.05f * k; o[LF + 2] -= 0.13f * k; o[RF + 2] -= 0.18f * k; o[LFP] = 0.85f * k; o[RFP] = 0.95f * k; o[HPITCH] = -0.12f * k; o[HYAW] *= 1 - k; o[PITCH] = -0.05f * k;
        }
    }

    static void keeperReady(float[] o, float clock, float move) {
        System.arraycopy(stand(), 0, o, 0, N);
        float b = U.sin(clock * 3.3f), c = U.sin(clock * 1.25f);
        o[PY] = 0.775f + b * 0.014f; o[PZ] = -0.10f; o[PITCH] = 0.32f; o[CPITCH] = 0.10f; o[HPITCH] = -0.32f; o[PX] = c * 0.02f; o[ROLL] = -c * 0.02f;
        o[LF] = 0.285f; o[RF] = -0.285f; o[LTOE] = 0.42f; o[RTOE] = -0.42f; o[LF + 1] = 0.09f + Math.max(0, b) * 0.012f; o[RF + 1] = 0.09f + Math.max(0, -b) * 0.012f; o[LFP] = 0.06f; o[RFP] = 0.06f;
        o[LH] = 0.17f; o[LH + 1] = -0.20f + b * 0.012f; o[LH + 2] = 0.34f; o[RH] = -0.17f; o[RH + 1] = -0.20f - b * 0.012f; o[RH + 2] = 0.34f;
        o[PX] += move * 0.05f;
    }

    /** The keeper with gloves where the simulation has them. Figure space is centred on k.x, on the goal line side. */
    static void keeperDive(float[] o, Keeper k, float[] tmp, float clock) {
        float hx = k.hx - k.x, hy = k.hy, span = Math.abs(k.tx - k.startX), side = Math.signum(k.tx - k.startX + 1e-5f), in = U.smooth(0, 0.10f, k.t);
        keeperReady(tmp, clock, 0);
        System.arraycopy(tmp, 0, o, 0, N);
        o[REACH] = U.smooth(0.0f, 0.09f, k.t);
        float gap = k.holding ? 0.085f : 0.11f;
        if (span < 0.9f) {
            // On the feet: up on the toes, or down to a crouch.
            float low = U.smooth(1.0f, 0.2f, hy), high = U.smooth(1.5f, 2.3f, hy);
            o[PY] = U.lerp(0.80f, 0.50f, low) + 0.17f * high; o[PZ] = -0.12f - 0.10f * low; o[PX] = hx * 0.45f; o[PITCH] = U.lerp(0.24f, 0.62f, low) * (1 - high * 0.9f); o[CPITCH] = 0.12f + 0.25f * low - 0.12f * high; o[HPITCH] = -0.2f - 0.3f * low - 0.25f * high; o[ROLL] = -hx * 0.18f;
            float hop = Math.max(0, hy - 2.05f) * 0.75f;
            o[PY] += hop; o[LF + 1] += hop; o[RF + 1] += hop; o[LF] = 0.24f; o[RF] = -0.24f; if (hop > 0.02f) { o[LFP] = o[RFP] = 0.6f; }
            hands(o, hx, hy, 0.20f, gap, 0, 1);
            return;
        }
        // Stretched out sideways: the body lies along the line from the pushing foot to the gloves.
        float footX = -side * U.lerp(0.22f, 0.10f, in), stretch = U.smooth(0.15f, 1.6f, Math.abs(hx - footX));
        float dx = hx - footX, dy = Math.max(-0.1f, hy - U.lerp(0.10f, 0.32f, stretch)), l = Math.max(0.3f, U.len(dx, dy));
        dx /= l; dy /= l;
        float px = hx - dx * 1.08f, py = Math.max(0.19f, U.lerp(0.70f, hy - dy * 1.08f, stretch));
        float land = U.smooth(0.55f, 0.16f, hy);
        o[PX] = U.lerp(tmp[PX], px, in); o[PY] = U.lerp(tmp[PY], py, in); o[PZ] = U.lerp(-0.10f, -0.02f, in);
        float roll = -U.atan2(dx, dy);
        o[ROLL] = roll * in; o[PITCH] = U.lerp(0.32f, 0.06f, in); o[CPITCH] = 0.04f; o[CROLL] = roll * 0.10f * in; o[HPITCH] = -0.12f; o[HYAW] = 0; o[YAW] = side * 0.22f * in; o[CYAW] = -side * 0.18f * in;
        // Legs trail; the lower one long, the upper one bent.
        int low = side > 0 ? LF : RF, up = side > 0 ? RF : LF;
        float ux = -dx, uy = -dy, nx = -dy * side, ny = Math.abs(dx);
        leg(o, low, px + ux * 0.80f - nx * 0.03f, Math.max(0.09f, py + uy * 0.80f), -0.10f, in, tmp);
        leg(o, up, px + ux * 0.60f + nx * U.lerp(0.10f, 0.22f, stretch), Math.max(0.10f, py + uy * 0.60f + ny * U.lerp(0.05f, 0.24f, stretch)), 0.02f - 0.16f * stretch, in, tmp);
        o[low == LF ? LFP : RFP] = 0.75f * in; o[up == LF ? LFP : RFP] = 0.95f * in; o[LTOE] = 0.42f * (1 - in); o[RTOE] = -0.42f * (1 - in);
        hands(o, hx, hy, U.lerp(0.18f, 0.10f, land), gap, dx, dy);
    }

    private static void leg(float[] o, int f, float x, float y, float z, float k, float[] from) { o[f] = U.lerp(from[f], x, k); o[f + 1] = U.lerp(from[f + 1], y, k); o[f + 2] = U.lerp(from[f + 2], z, k); }

    /** Wrists either side of a point, a little short of it so that the palms are on it. */
    private static void hands(float[] o, float hx, float hy, float z, float gap, float dx, float dy) {
        float wx = hx - dx * 0.10f, wy = hy - dy * 0.10f;
        o[LW] = wx + dy * gap; o[LW + 1] = Math.max(0.07f, wy - dx * gap); o[LW + 2] = z;
        o[RW] = wx - dy * gap; o[RW + 1] = Math.max(0.07f, wy + dx * gap); o[RW + 2] = z;
    }

    static final int JOY = 0, FIST = 1, HANDS_HEAD = 2, HIPS = 3, CLAP = 4;

    /** Reactions, played on the spot at (x, z). */
    static void react(float[] o, int kind, float t, float clock, float x, float z) {
        System.arraycopy(stand(), 0, o, 0, N);
        o[PX] = x; o[PZ] = z;
        float b = U.sin(clock * 2.2f);
        switch (kind) {
            case JOY: {
                // Arms up, a couple of small jumps.
                float j = t < 1.5f ? Math.abs(U.sin(t * 5.4f)) * 0.17f * U.smooth(1.5f, 0.9f, t) : 0;
                o[PY] += j; o[LF + 1] += j * 0.9f; o[RF + 1] += j * 0.9f; o[LFP] = o[RFP] = j * 4;
                o[LH] = 0.20f; o[LH + 1] = 0.45f; o[LH + 2] = 0.05f; o[RH] = -0.20f; o[RH + 1] = 0.45f; o[RH + 2] = 0.05f; o[HPITCH] = -0.22f; o[CPITCH] = -0.10f; o[CROLL] = U.sin(t * 5.4f) * 0.06f;
                break;
            }
            case FIST: {
                float k = U.smooth(0, 0.22f, t) * U.smooth(1.6f, 1.0f, t), pump = Math.max(0, U.sin(t * 7.5f)) * k;
                o[RH] = U.lerp(-0.09f, -0.13f, k); o[RH + 1] = U.lerp(-0.46f, 0.02f - 0.22f * pump, k); o[RH + 2] = U.lerp(0.07f, 0.26f, k); o[PY] -= 0.05f * pump; o[CYAW] = 0.22f * k; o[HPITCH] = 0.05f * pump; o[PITCH] = 0.04f; o[LH] = 0.14f; o[LH + 1] = -0.44f;
                break;
            }
            case HANDS_HEAD:
                o[LH] = -0.055f; o[LH + 1] = 0.28f; o[LH + 2] = 0.03f; o[RH] = 0.055f; o[RH + 1] = 0.28f; o[RH + 2] = 0.03f; o[HPITCH] = 0.24f + 0.03f * b; o[CPITCH] = 0.05f;
                break;
            case CLAP: {
                float c = Math.abs(U.sin(t * 9)) * 0.10f;
                o[LH] = -0.125f + c; o[LH + 1] = -0.10f; o[LH + 2] = 0.33f; o[RH] = 0.125f - c; o[RH + 1] = -0.10f; o[RH + 2] = 0.33f; o[HPITCH] = -0.03f;
                break;
            }
            default:
                o[LH] = 0.02f; o[LH + 1] = -0.345f; o[LH + 2] = 0.05f; o[RH] = -0.02f; o[RH + 1] = -0.345f; o[RH + 2] = 0.05f; o[HPITCH] = 0.10f + 0.02f * b; o[PX] += 0.02f; o[ROLL] = 0.03f;
        }
    }

    /** At ease, for menus: weight on one leg, breathing. */
    static void relax(float[] o, float clock) {
        System.arraycopy(stand(), 0, o, 0, N);
        float b = U.sin(clock * 1.9f), c = U.sin(clock * 0.45f), w = U.smooth(-0.6f, 0.6f, c) * 2 - 1;
        o[PX] = 0.028f * w; o[PY] = 0.938f + b * 0.003f; o[ROLL] = 0.045f * w; o[CROLL] = -0.055f * w; o[YAW] = 0.05f * w; o[CPITCH] = 0.01f + b * 0.012f; o[HYAW] = 0.16f * U.sin(clock * 0.31f); o[HPITCH] = 0.02f * U.sin(clock * 0.53f);
        o[LF] = 0.13f; o[RF] = -0.13f; o[RF + 2] = 0.05f;
        o[LH] = 0.06f; o[LH + 1] = -0.478f + b * 0.004f; o[LH + 2] = 0.09f; o[RH] = -0.06f; o[RH + 1] = -0.478f + b * 0.004f; o[RH + 2] = 0.09f;
    }
}
