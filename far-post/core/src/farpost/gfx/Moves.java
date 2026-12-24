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

    /** Hips where the standing foot goes in, the kicking leg cocked behind. */
    private static final float[] BACK = p(0.40f, 0.845f, -0.42f, -0.62f, -0.06f, 0.10f, 0.66f, 0.02f, -0.08f, -0.06f, 0.30f, 0.44f, 0.02f, 0.30f, -0.28f, -0.30f, -0.22f, 0.245f, 0.085f, -0.03f, 0.10f, 0.52f, -1.02f, -0.10f, 1.25f);
    private static final float[] HIT = p(0.265f, 0.865f, -0.11f, 0.10f, -0.06f, 0.14f, -0.06f, 0.18f, -0.08f, 0.0f, 0.30f, 0.44f, -0.10f, -0.10f, -0.24f, -0.34f, 0.14f, 0.245f, 0.085f, -0.03f, 0.0f, 0.150f, -0.10f, 0, 0.85f);
    private static final float[] THROUGH = p(0.21f, 0.905f, 0.16f, 0.46f, -0.20f, 0.08f, -0.62f, 0.26f, 0.0f, 0.06f, 0.10f, 0.42f, -0.12f, -0.30f, -0.26f, -0.16f, 0.36f, 0.240f, 0.125f, 0.00f, 0.10f, 0.60f, 0.86f, 0.42f, 0.45f);
    private static final float[] HOP = p(0.15f, 0.985f, 0.50f, 0.52f, -0.14f, 0.02f, -0.66f, 0.22f, 0.04f, 0.10f, -0.04f, 0.36f, -0.20f, -0.26f, -0.24f, -0.14f, 0.36f, 0.225f, 0.27f, 0.12f, 0.03f, 0.88f, 1.18f, 0.85f, 0.10f);
    private static final float[] LAND = p(0.08f, 0.855f, 0.80f, 0.16f, 0.14f, -0.04f, -0.20f, 0.10f, 0.02f, 0.02f, -0.10f, 0.26f, -0.34f, 0.10f, -0.22f, -0.34f, 0.06f, 0.19f, 0.36f, 0.42f, 0.0f, 0.085f, 0.98f, 1.05f, 0.0f);
    private static final float[] STEP = p(0.30f, 0.905f, 1.04f, -0.04f, 0.08f, 0.02f, 0.06f, 0.04f, 0, 0.0f, -0.08f, 0.16f, -0.42f, 0.04f, -0.16f, -0.38f, 0.14f, 0.44f, 0.15f, 1.14f, 0.05f, 0.105f, 0.98f, 0.15f, 0.30f);
    private static final float[] WATCH = p(0.52f, 0.935f, 1.16f, 0, 0.02f, 0, 0, 0, 0, 0, -0.04f, 0.11f, -0.46f, 0.07f, -0.11f, -0.46f, 0.07f, 0.65f, 0.085f, 1.22f, 0.40f, 0.085f, 1.10f, 0, 0);
    /** Where the follow-through ends, for whatever comes next. */
    static final float END_X = 0.52f, END_Z = 1.16f;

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

    private static final float[] SWING_T = {-0.074f, 0, 0.09f, 0.22f, 0.40f, 0.60f, 0.92f};
    /** t seconds from contact, from the standing foot going in to well after. */
    static void swing(float[] o, float t) { through(o, U.clamp(t, -0.074f, 0.92f), SWING_T, BACK, HIT, THROUGH, HOP, LAND, STEP, WATCH); }

    /** The run comes in at an angle: which way is back from the ball, and which way the body faces. */
    private static final float BX = 0.407f, BZ = -0.914f, FACE = -0.42f;
    /** How far the hips still are from the moment of contact each time a foot comes down: left, right, left... and how long each stays. */
    private static final float[] FALLS = {0.34f, 1.32f, 1.95f, 2.62f, 3.28f, 3.92f, 4.60f};
    private static final float STAY = 0.58f, AHEAD = 0.27f, GO = 0.80f;

    /** The run-up with left metres to go of from. The feet stay where they land, so the stride fits the ground at any speed. */
    static void runUp(float[] o, float left, float from, float pace, float clock) {
        if (left <= 0.34f) { swing(o, -left / 0.34f * 0.074f); return; }
        System.arraycopy(stand(), 0, o, 0, N);
        float amp = U.clamp(pace / 4.6f, 0, 1), still = 1 - U.clamp(pace / 1.2f, 0, 1);
        float l = foot(o, LF, LFP, 0, left, from, 0.09f, amp), r = foot(o, RF, RFP, 1, left, from, -0.09f, amp);
        // Which foot leads, for the arms and hips to answer.
        float s = U.clamp((r - l) / 0.75f, -1.1f, 1.1f), b = U.sin(clock * 2.4f), sway = U.sin(clock * 1.3f);
        o[PX] = HIT[PX] + BX * left + sway * 0.012f * still; o[PZ] = HIT[PZ] + BZ * left;
        o[PY] = 0.915f - 0.035f * amp - 0.02f * Math.abs(s) + b * 0.005f * still;
        o[YAW] = FACE + s * 0.16f * amp; o[PITCH] = 0.05f + 0.13f * amp; o[CYAW] = -s * 0.42f * amp; o[CPITCH] = 0.05f + b * 0.015f * still; o[HYAW] = s * 0.22f * amp; o[HPITCH] = 0.16f; o[ROLL] = sway * 0.015f * still;
        float bend = U.lerp(-0.45f, -0.30f, amp);
        o[LH] = 0.12f; o[LH + 1] = bend + b * 0.006f * still; o[LH + 2] = 0.09f - 0.30f * s * amp; o[RH] = -0.12f; o[RH + 1] = bend - b * 0.006f * still; o[RH + 2] = 0.09f + 0.30f * s * amp;
        if (left < GO) {
            // The last stride: the hips open and the kicking leg swings up behind while the other reaches for the ground.
            float k = (GO - left) / (GO - 0.34f), e = k * k * (3 - 2 * k), hx = o[PX], hz = o[PZ], lx = o[LF], ly = o[LF + 1], lz = o[LF + 2];
            for (int i = 0; i < N; i++) o[i] += (BACK[i] - o[i]) * e;
            o[PX] = hx + (BACK[PX] - HIT[PX] - BX * 0.34f) * e; o[PZ] = hz + (BACK[PZ] - HIT[PZ] - BZ * 0.34f) * e;
            o[LF] = lx; o[LF + 1] = ly; o[LF + 2] = lz;
        }
    }

    /** Puts one foot down and picks it up again. Returns how far it is from the ball along the run. */
    private static float foot(float[] o, int f, int fp, int first, float left, float from, float side, float amp) {
        int i = first;
        while (i + 2 < FALLS.length && FALLS[i] < left) i += 2;
        // Down since FALLS[i], if that is behind us; otherwise that is where it is going.
        float a, b, u;
        if (FALLS[i] >= left) { a = FALLS[i]; b = i >= 2 ? FALLS[i - 2] : -1; u = b < 0 ? 0 : U.clamp((a - STAY - left) / (a - STAY - b), 0, 1); }
        else { a = b = FALLS[i]; u = 0; }
        float down = Math.min(a - AHEAD, from + (first == 1 ? -0.10f : 0.12f)), to = b < 0 ? down : b - AHEAD, at = U.lerp(down, to, u * u * (3 - 2 * u)), lift = U.sin(U.PI * U.clamp(u, 0, 1));
        float past = U.clamp((a - AHEAD - left) / 0.31f, 0, 1.2f);
        // Across the run, and for the standing foot into its place beside the ball.
        o[f] = HIT[PX] + BX * at + side * 0.914f; o[f + 2] = HIT[PZ] + BZ * at + side * 0.407f;
        if (first == 0 && b == FALLS[0]) { float e = u * u * (3 - 2 * u); o[f] = U.lerp(HIT[PX] + BX * down + side * 0.914f, BACK[LF], e); o[f + 2] = U.lerp(HIT[PZ] + BZ * down + side * 0.407f, BACK[LF + 2], e); }
        o[f + 1] = 0.085f + lift * (0.10f + 0.24f * amp) * (1.35f - 0.7f * u) + 0.07f * past * past * (u > 0 ? 1 - u : 1) * amp;
        o[fp] = u > 0 ? U.lerp(0.95f, -0.30f, U.smooth(0.15f, 0.9f, u)) * U.lerp(0.4f, 1, amp) : 0.75f * past * past * amp - 0.18f * (1 - U.smooth(0, 0.12f, a - left)) * amp;
        return at;
    }

    // ---------------------------------------------------------------- everyone else

    /** up: metres off the ground; load: 0..1 sinking before the jump or taking the landing. */
    static void wall(float[] o, float up, float load, float clock, int who) {
        System.arraycopy(stand(), 0, o, 0, N);
        float b = U.sin(clock * 2.1f + who * 1.7f), one = (who * 37 % 10) / 10f - 0.45f;
        o[PY] = 0.93f + b * 0.004f - 0.15f * load; o[PZ] = -0.05f * load; o[CPITCH] = 0.05f + 0.10f * load; o[PITCH] = 0.03f + 0.22f * load; o[HYAW] = 0.10f * U.sin(clock * 0.7f + who * 2.3f); o[HPITCH] = 0.04f - 0.28f * load; o[YAW] = one * 0.16f; o[ROLL] = U.sin(clock * 0.9f + who) * 0.012f;
        o[LF] = 0.13f; o[RF] = -0.13f;
        // Hands together, low.
        o[LH] = -0.150f; o[LH + 1] = -0.460f; o[LH + 2] = 0.165f; o[RH] = 0.150f; o[RH + 1] = -0.475f; o[RH + 2] = 0.185f;
        if (up > 0) {
            // Legs straighten off the ground, then fold a little; no two alike.
            float k = U.smooth(0, 0.22f, up);
            o[PY] += up; o[LF + 1] += up + 0.03f * k; o[RF + 1] += up + (0.06f + 0.05f * one) * k; o[LF + 2] -= (0.10f + 0.08f * one) * k; o[RF + 2] -= (0.17f - 0.10f * one) * k;
            o[LFP] = 0.80f * U.smooth(0, 0.06f, up); o[RFP] = 0.95f * U.smooth(0, 0.06f, up); o[HPITCH] = -0.14f * k; o[PITCH] = -0.06f * k; o[CROLL] = one * 0.12f * k; o[LH + 1] += 0.03f * k; o[RH + 1] += 0.03f * k;
        }
    }

    /** On the toes. move: speed along the line; at: where on the line; since: seconds from the kick, for the little hop that sets the feet. */
    static void keeperReady(float[] o, float clock, float move, float at, float since) {
        System.arraycopy(stand(), 0, o, 0, N);
        float b = U.sin(clock * 3.3f), c = U.sin(clock * 1.25f), m = U.clamp(Math.abs(move) / 1.2f, 0, 1);
        float hop = since >= 0 && since < 0.20f ? U.sin(since / 0.20f * U.PI) * 0.05f : 0, set = since < 0 ? 0 : U.smooth(0.10f, 0.26f, since);
        o[PY] = 0.79f + b * 0.012f * (1 - set) + hop - 0.05f * set; o[PZ] = -0.10f; o[PITCH] = 0.32f + 0.06f * set; o[CPITCH] = 0.10f; o[HPITCH] = -0.32f; o[PX] = c * 0.02f * (1 - m); o[ROLL] = -c * 0.02f - 0.06f * U.clamp(move, -1, 1);
        float wide = 0.27f + 0.05f * set;
        o[LF] = wide; o[RF] = -wide; o[LTOE] = 0.36f; o[RTOE] = -0.36f; o[LF + 1] = 0.09f + Math.max(0, b) * 0.012f + hop * 0.8f; o[RF + 1] = 0.09f + Math.max(0, -b) * 0.012f + hop * 0.8f; o[LFP] = 0.08f + hop * 6; o[RFP] = 0.08f + hop * 6;
        // Side steps: one foot waits on the ground while the other goes.
        float ph = at / 0.42f, f = ph - (float) Math.floor(ph), l = f < 0.5f ? f * 2 : 1, r = f < 0.5f ? 0 : f * 2 - 1;
        o[LF] += (l - f - 0.25f) * 0.42f * m; o[RF] += (r - f + 0.25f) * 0.42f * m; o[LF + 1] += f < 0.5f ? U.sin(l * U.PI) * 0.06f * m : 0; o[RF + 1] += f >= 0.5f ? U.sin(r * U.PI) * 0.06f * m : 0;
        o[LH] = 0.17f + 0.05f * set; o[LH + 1] = -0.20f + b * 0.012f; o[LH + 2] = 0.34f; o[RH] = -0.17f - 0.05f * set; o[RH + 1] = -0.20f - b * 0.012f; o[RH + 2] = 0.34f;
    }

    /** The keeper with hips and gloves where the simulation has them. Figure space is centred on k.x. rise: seconds since getting up began, or below 0. */
    static void keeperDive(float[] o, Keeper k, float[] tmp, float clock, float rise) {
        float hx = k.hx - k.x, hy = k.hy;
        keeperReady(tmp, clock, 0, 0, 9);
        System.arraycopy(tmp, 0, o, 0, N);
        o[REACH] = U.smooth(0.0f, 0.09f, k.t);
        float gap = k.holding ? 0.085f : 0.11f;
        if (k.standing) {
            // On the feet: up on the toes, or down on one knee behind the ball.
            float low = U.smooth(1.0f, 0.25f, hy), high = U.smooth(1.4f, 2.2f, hy), on = U.smooth(0, k.arrive, k.t), hop = Math.max(0, k.y - 0.95f);
            o[PY] = k.y - 0.12f * low; o[PX] = hx * 0.10f; o[PZ] = -0.12f - 0.08f * low; o[PITCH] = U.lerp(0.26f, 0.60f, low) * (1 - high * 0.95f); o[CPITCH] = 0.12f + 0.28f * low - 0.14f * high; o[HPITCH] = -0.2f - 0.3f * low - 0.28f * high; o[ROLL] = -hx * 0.25f;
            float side = Math.signum(k.tx - k.startX + 1e-5f), step = (k.x - k.startX);
            // The near foot steps across, the other is drawn after it.
            float a = U.smooth(0, k.arrive * 0.8f, k.t), c = U.smooth(k.arrive * 0.6f, k.arrive * 1.3f, k.t), total = (k.tx - k.startX) * 0.72f;
            int near = side > 0 ? LF : RF, far = side > 0 ? RF : LF;
            o[near] = side * 0.26f + total * a - step; o[near + 1] = 0.085f + U.sin(a * U.PI) * 0.07f + hop; o[far] = -side * 0.26f + total * c - step; o[far + 1] = 0.085f + U.sin(c * U.PI) * 0.05f + hop;
            o[far + 2] = -0.24f * low * on; o[far == LF ? LFP : RFP] = 0.9f * low * on + 0.5f * high; o[near == LF ? LFP : RFP] = 0.45f * high;
            hands(o, hx, hy, 0.24f, gap, 0, 1);
            return;
        }
        float side = Math.signum(k.tx - k.startX + 1e-5f);
        int near = side > 0 ? LF : RF, far = side > 0 ? RF : LF;
        float u = U.clamp(k.t / k.push, 0, 1), off = U.smooth(k.push - 0.04f, k.push + 0.17f, k.t), down = U.smooth(k.land - 0.10f, k.land + 0.06f, k.t);
        float l = Math.max(0.25f, U.len(hx, hy - k.y)), dx = hx / l, dy = (hy - k.y) / l;
        // The trunk leads with the near shoulder, then lies along the line from hips to gloves.
        float lean = -U.atan2(dx, Math.max(-0.1f, dy)) * off - side * 0.42f * U.smooth(0.2f, 1, u) * (1 - off);
        o[PX] = 0; o[PY] = k.y; o[PZ] = U.lerp(-0.10f, -0.02f, off); o[ROLL] = lean * 0.92f; o[CROLL] = lean * 0.14f;
        o[PITCH] = U.lerp(0.34f, 0.04f, off); o[CPITCH] = U.lerp(0.12f, 0.02f, off); o[YAW] = side * 0.30f * off * (1 - 0.4f * down); o[CYAW] = -side * 0.24f * off; o[HPITCH] = -0.18f; o[HYAW] = -side * 0.1f * off;
        // Footwork: the near foot goes first and takes the weight, the far one pushes and follows.
        float steps = k.steps(), at = k.x - k.startX, a = U.smooth(0, 0.62f, u), c = U.smooth(0.40f, 0.92f, u);
        float nx = side * 0.27f + steps * a + side * 0.10f * a - at, fx = -side * 0.27f + steps * c + side * 0.16f * c - at, big = U.clamp(Math.abs(steps) * 1.4f, 0.25f, 1);
        float ny = 0.085f + U.sin(a * U.PI) * 0.10f * big, fy = 0.085f + U.sin(c * U.PI) * 0.09f * big;
        // In the air: the pushing leg trails long, the other knee is pulled up in front.
        float wave = U.sin(U.clamp((k.t - k.push) / (k.land - k.push), 0, 1) * U.PI);
        float tx = -dx * 0.80f, ty = Math.max(0.09f, k.y - Math.max(-0.05f, dy) * 0.80f - 0.02f), qx = -dx * 0.42f + dy * side * -0.10f, qy = Math.max(0.12f, k.y - Math.max(0, dy) * 0.52f + 0.10f * Math.abs(dx) * (1 - down) + 0.05f);
        float nearOff = U.smooth(k.push, k.push + 0.13f, k.t), farOff = U.smooth(k.push - 0.05f, k.push + 0.10f, k.t);
        o[near] = U.lerp(nx, tx, nearOff); o[near + 1] = U.lerp(ny, ty, nearOff); o[near + 2] = U.lerp(0, -0.10f, nearOff);
        o[far] = U.lerp(fx, qx - side * 0.22f * down, farOff); o[far + 1] = U.lerp(fy, qy, farOff); o[far + 2] = U.lerp(0, 0.04f + 0.20f * wave, farOff);
        o[near == LF ? LFP : RFP] = U.lerp(0.55f * U.smooth(0.7f, 1, u), 0.95f, nearOff); o[far == LF ? LFP : RFP] = U.lerp(0.5f * U.smooth(0.8f, 1, u), 0.7f, farOff);
        o[LTOE] = 0.36f * (1 - off); o[RTOE] = -0.36f * (1 - off);
        hands(o, hx, hy, U.lerp(0.24f, 0.10f, down), gap, U.lerp(0, dx, off), U.lerp(1, dy, off));
        if (rise > 0) {
            // On to a knee, then up.
            float[] q = tmp;
            q[PY] = 0.50f; q[PITCH] = 0.42f; q[CPITCH] = 0.12f; q[PX] = 0; q[PZ] = 0; q[near] = side * 0.20f; q[near + 1] = 0.10f; q[near + 2] = -0.34f; q[near == LF ? LFP : RFP] = 1.0f; q[far] = -side * 0.20f; q[far + 1] = 0.085f; q[far + 2] = 0.20f; q[HPITCH] = -0.1f;
            float first = U.smooth(0, 0.45f, rise), then = U.smooth(0.42f, 0.95f, rise);
            blend(o, o, q, first); o[REACH] = k.holding ? 1 : 1 - first;
            if (k.holding) { o[LW] = U.lerp(o[LW], 0.10f, first); o[RW] = U.lerp(o[RW], -0.10f, first); o[LW + 1] = o[RW + 1] = U.lerp(o[LW + 1], 0.95f, first); o[LW + 2] = o[RW + 2] = U.lerp(o[LW + 2], 0.32f, first); }
            if (then > 0) { react(q, HIPS, rise, clock, 0, 0); blend(o, o, q, then); }
        }
    }

    /** Wrists either side of a point, a little short of it so that the palms are on it. */
    private static void hands(float[] o, float hx, float hy, float z, float gap, float dx, float dy) {
        float wx = hx - dx * 0.10f, wy = hy - dy * 0.10f;
        o[LW] = wx + dy * gap; o[LW + 1] = Math.max(0.07f, wy - dx * gap); o[LW + 2] = z;
        o[RW] = wx - dy * gap; o[RW + 1] = Math.max(0.07f, wy + dx * gap); o[RW + 2] = z;
    }

    /** Turns the head towards something. heading: which way the figure faces. */
    static void watch(float[] o, float x, float z, float heading, float tx, float ty, float tz, float k) {
        float a = U.atan2(tx - x, tz - z) - heading; while (a > U.PI) a -= U.TAU; while (a < -U.PI) a += U.TAU;
        float body = o[YAW] + o[CYAW];
        o[HYAW] = U.lerp(o[HYAW], U.clamp(a - body, -1.1f, 1.1f), k * 0.85f); o[HPITCH] = U.lerp(o[HPITCH], U.clamp(-U.atan2(ty - 1.6f, U.len(tx - x, tz - z)) - o[PITCH] - o[CPITCH], -0.7f, 0.5f), k * 0.8f);
    }

    static final int JOY = 0, FIST = 1, HANDS_HEAD = 2, HIPS = 3, CLAP = 4, EASE = 5;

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
            case EASE: o[HPITCH] = -0.02f; o[LH + 1] += b * 0.006f; break;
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
        o[LF] += x; o[RF] += x; o[LF + 2] += z; o[RF + 2] += z;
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
