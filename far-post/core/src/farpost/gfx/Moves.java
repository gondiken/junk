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

    // ---------------------------------------------------------------- the goalkeeper

    /**
     * Waiting for the kick. crouch: 0 standing about, 1 set, on the toes, weight ahead; move: speed along the line;
     * since: seconds from the kick, for the little hop that sets the feet.
     */
    static void keeperReady(float[] o, float clock, float crouch, float move, float since, int seed) {
        Acts.idle(o, clock, seed);
        float[] q = o; float n = Acts.drift(clock, seed, 21, 1.5f), m = Acts.drift(clock, seed, 22, 1.2f), b = Math.max(0, U.sin(clock * 5.2f)) * U.smooth(-0.2f, 0.5f, Acts.drift(clock, seed, 23, 0.9f)), c = crouch;
        float hop = since >= 0 && since < 0.22f ? U.sin(since / 0.22f * U.PI) * 0.045f : 0, set = since < 0 ? 0 : U.smooth(0.12f, 0.28f, since);
        q[PX] = U.lerp(q[PX], 0.030f * n * (1 - set), c); q[PY] = U.lerp(q[PY], 0.835f - 0.030f * set + 0.010f * b * (1 - set) + hop, c); q[PZ] = U.lerp(q[PZ], -0.13f, c);
        q[YAW] = U.lerp(q[YAW], 0.05f * m * (1 - set), c); q[PITCH] = U.lerp(q[PITCH], 0.40f + 0.05f * set, c); q[ROLL] = U.lerp(q[ROLL], 0.03f * n * (1 - set) - 0.07f * U.clamp(move, -1, 1), c);
        q[CYAW] = U.lerp(q[CYAW], -0.05f * m, c); q[CPITCH] = U.lerp(q[CPITCH], 0.20f, c); q[CROLL] = U.lerp(q[CROLL], -0.03f * n, c); q[HYAW] *= 1 - c; q[HPITCH] = U.lerp(q[HPITCH], -0.48f, c); q[HROLL] *= 1 - c;
        float wide = 0.205f + 0.055f * set;
        q[LF] = U.lerp(q[LF], wide, c); q[RF] = U.lerp(q[RF], -wide, c); q[LF + 2] = U.lerp(q[LF + 2], 0.01f, c); q[RF + 2] = U.lerp(q[RF + 2], -0.01f, c); q[LTOE] = U.lerp(q[LTOE], 0.30f, c); q[RTOE] = U.lerp(q[RTOE], -0.30f, c);
        q[LFP] = (0.13f + 0.12f * b) * c + hop * 6; q[RFP] = (0.13f + 0.12f * b) * c + hop * 6; q[LF + 1] = 0.085f + (0.015f + 0.012f * b) * c + hop * 0.8f; q[RF + 1] = q[LF + 1];
        // Gloves ahead of the hips, palms open, never quite still.
        Acts.arm(q, 1, 0.115f + 0.03f * set, -0.300f + 0.02f * m + 0.03f * set, 0.270f + 0.02f * n, 0.8f, -0.25f, -0.75f, c); Acts.arm(q, -1, 0.115f + 0.03f * set, -0.300f - 0.02f * m + 0.03f * set, 0.270f - 0.02f * n, 0.8f, -0.25f, -0.75f, c);
    }

    /** A save made on the feet: hips and gloves where the simulation has them. The feet are left to step for themselves. */
    static void keeperStop(float[] o, Keeper k, float clock, int seed) {
        float hx = k.hx - k.x, hy = k.hy, side = U.clamp((k.tx - k.x) * 3, -1, 1);
        keeperReady(o, clock, 1, 0, 9, seed);
        float low = U.smooth(1.0f, 0.25f, hy), high = U.smooth(1.4f, 2.2f, hy), hop = Math.max(0, k.y - 0.95f), on = U.smooth(0, 0.12f, k.t);
        o[PY] = k.y + 0.02f + 0.12f * low + 0.08f * high; o[PX] = U.clamp(hx, -0.3f, 0.3f) * 0.35f; o[PZ] = -0.13f - 0.20f * low + 0.10f * high; o[PITCH] = U.lerp(0.32f, 0.92f, low) * (1 - high * 0.95f); o[CPITCH] = 0.16f + 0.44f * low - 0.22f * high; o[HPITCH] = -0.25f - 0.40f * low - 0.28f * high;
        o[ROLL] = -U.clamp(hx, -0.5f, 0.5f) * 0.34f; o[CROLL] = -U.clamp(hx, -0.5f, 0.5f) * 0.30f; o[YAW] = side * 0.12f * (1 - high); o[LK] = -0.45f * low * U.clamp(-side + 0.5f, 0, 1); o[RK] = 0.45f * low * U.clamp(side + 0.5f, 0, 1);
        o[LF + 1] = 0.085f + hop; o[RF + 1] = 0.085f + hop; o[LFP] = 0.5f * high + 0.10f; o[RFP] = o[LFP]; int far = side > 0 ? RF : LF;
        o[far + 2] -= 0.26f * low; o[far == LF ? LFP : RFP] += 0.7f * low;
        o[REACH] = on; hands(o, hx, hy, 0.30f - 0.06f * low, k.holding ? 0.085f : 0.11f, 0, 1);
    }

    /** The keeper in a dive, hips and gloves where the simulation has them. Figure space is centred on k.x. */
    static void keeperDive(float[] o, Keeper k, float clock, int seed) {
        float hx = k.hx - k.x, hy = k.hy, side = Math.signum(k.tx - k.startX + 1e-5f), t = k.t - k.push;
        keeperReady(o, clock, 1, 0, 9, seed);
        int near = side > 0 ? LF : RF, far = side > 0 ? RF : LF, nk = side > 0 ? LK : RK, fk = side > 0 ? RK : LK, nfp = side > 0 ? LFP : RFP, ffp = side > 0 ? RFP : LFP, nw = side > 0 ? LW : RW, fw = side > 0 ? RW : LW;
        float off = U.smooth(-0.05f, 0.18f, t), down = U.smooth(k.land - 0.08f, k.land + 0.10f, k.t), after = U.smooth(k.land, k.land + 0.45f, k.t);
        // Going down on the pushing leg and out of it again, whatever came before.
        float load = U.smooth(-0.26f, -0.10f, t) * U.smooth(0.03f, -0.08f, t), begun = U.smooth(0, 0.12f, k.t), plant = U.smooth(-0.24f, -0.09f, t);
        float l = Math.max(0.25f, U.len(hx, hy - k.y)), dx = hx / l, dy = (hy - k.y) / l;
        // The arms shoot out early and wait for the ball at full length.
        float shoot = Math.max(0, k.span() - l) * U.smooth(0, 0.16f, t) * U.smooth(k.arrive + 0.05f, k.arrive, k.t); if (!k.holding) { hx += dx * shoot; hy += dy * shoot; }
        // Through the air: long, then turning over, then braced for the grass.
        float air = U.clamp(t / Math.max(0.1f, k.land - k.push), 0, 1), wave = U.sin(air * U.PI), turn = U.smooth(0.35f, 1, air), hit = U.clamp((k.t - k.land) / 0.28f, 0, 1), shock = U.sin(hit * U.PI) * (1 - hit * 0.4f);
        // The trunk leads with the near shoulder, then lies along the line from hips to gloves; the chest stays open to the field and closes over the ball on the ground.
        float lean = -U.atan2(dx, Math.max(-0.1f, dy)) * off - side * (0.12f * begun + 0.42f * plant) * (1 - off);
        o[PX] = 0; o[PY] = U.lerp(k.y + 0.02f - 0.13f * load, k.y, off); o[PZ] = U.lerp(-0.12f - 0.05f * load, 0.0f, off);
        o[ROLL] = lean * U.lerp(0.80f, 0.94f, off) + side * (0.20f * U.smooth(0, 0.5f, air) - 0.24f * turn) * off; o[CROLL] = lean * U.lerp(0.25f, 0.10f, off) - side * (0.26f * U.sin(Math.min(1, air * 1.6f) * U.PI) - 0.14f * turn) * off + side * (0.10f * after - 0.12f * shock);
        o[PITCH] = U.lerp(0.38f + 0.16f * load, 0.02f, off); o[CPITCH] = U.lerp(0.20f + 0.10f * load, -0.10f, off) + 0.10f * turn + 0.22f * down; o[YAW] = side * (0.24f * plant * (1 - off) + (0.12f + 0.34f * turn) * off * (1 - 0.3f * down)); o[CYAW] = -side * (0.30f - 0.16f * turn) * off + side * 0.16f * after;
        o[HPITCH] = -0.22f + 0.10f * after + 0.16f * shock; o[HYAW] = -side * 0.1f * off; o[HROLL] = side * 0.22f * off * (1 - after) - side * 0.14f * shock;
        // Footwork: side steps for as far as the body travels, the leading foot first, then the near foot set wide for the push.
        float steps = k.steps(), at = k.x - k.startX, s = Math.abs(at) / STRIDE, i = (float) Math.floor(s), f = s - i, a = U.smooth(0, 0.58f, f), c = U.smooth(0.42f, 1, f), quick = U.smooth(0.05f, 0.25f, Math.abs(steps));
        float nx = side * (0.21f + STRIDE * (i + a)) - at, fx = side * (-0.21f + STRIDE * (i + c)) - at, ny = 0.085f + U.sin(a * U.PI) * 0.09f * quick, fy = 0.085f + U.sin(c * U.PI) * 0.07f * quick;
        o[PY] += 0.035f * U.sin(f * U.PI) * quick * (1 - plant) * (1 - off);
        nx = U.lerp(nx, side * 0.40f + steps - at, plant); ny = U.lerp(ny, 0.085f, plant) + U.sin(plant * U.PI) * 0.08f;
        fx = U.lerp(fx, -side * 0.16f + steps - at, plant); fy = U.lerp(fy, 0.085f, plant) + U.sin(plant * U.PI) * 0.03f;
        // The far knee is thrown up to help the push, then both legs stream out behind, bent a little and crossing; they flick up as the body lands and go slack.
        float drive = 1 - U.smooth(0.20f, 0.85f, air), long1 = U.lerp(0.80f, 0.70f, turn) - 0.05f * after, long2 = U.lerp(0.30f, 0.66f, 1 - drive);
        float tx = -dx * long1, ty = Math.max(0.095f, k.y - Math.max(-0.05f, dy) * long1 - 0.02f + 0.10f * turn * (1 - down)) + 0.15f * shock;
        float qx = -dx * long2 - dy * side * 0.10f, qy = Math.max(0.13f, k.y - Math.max(0, dy) * (0.46f + 0.10f * (1 - drive)) + (0.06f + 0.16f * drive) * Math.abs(dx) * (1 - down) + 0.05f) + 0.20f * shock;
        float nearOff = U.smooth(-0.01f, 0.13f, t), farOff = U.smooth(-0.10f, 0.08f, t);
        o[near] = U.lerp(nx, tx, nearOff); o[near + 1] = U.lerp(ny, ty, nearOff); o[near + 2] = U.lerp(0, -0.08f - 0.24f * turn + 0.10f * after, nearOff);
        o[far] = U.lerp(fx, qx, farOff); o[far + 1] = U.lerp(fy, qy, farOff); o[far + 2] = U.lerp(0, 0.10f + 0.24f * drive * wave - 0.06f * turn, farOff);
        o[nfp] = U.lerp(0.75f * U.smooth(-0.08f, 0, t), 0.95f, nearOff); o[ffp] = U.lerp(0.8f * U.smooth(-0.12f, -0.03f, t), 0.75f, farOff); o[fk] = -side * 0.30f * farOff * (1 - down); o[nk] = side * 0.10f * off;
        o[LTOE] = U.lerp(0.30f, 0.05f, off); o[RTOE] = U.lerp(-0.30f, -0.05f, off);
        // Before the push the arms drop back and swing through; the gloves reach the ball together, the upper one behind it.
        float wind = Math.max(load, 0.3f * begun * (1 - plant)) * (1 - off);
        Acts.arm(o, 1, 0.20f, -0.40f, 0.18f - 0.34f * load, 0.8f, -0.2f, -0.8f, wind); Acts.arm(o, -1, 0.20f, -0.40f, 0.18f - 0.34f * load, 0.8f, -0.2f, -0.8f, wind);
        for (int n = 0; n < 2; n++) { int e = n == 0 ? LE : RE; o[e] = U.lerp(o[e], (n == 0 ? 1 : -1) * 0.75f, off); o[e + 1] = U.lerp(o[e + 1], -0.55f, off); o[e + 2] = U.lerp(o[e + 2], -0.35f, off); }
        o[REACH] = U.smooth(-0.09f, 0.09f, t);
        // Up in a corner one hand gets further than two: the upper arm goes alone and the lower one follows.
        float one = k.holding ? 0 : (0.25f + 0.75f * U.smooth(1.5f, 2.0f, k.ty)) * U.smooth(0.02f, 0.18f, t) * (1 - down), gap = k.holding ? 0.085f : 0.11f;
        hands(o, hx, hy, U.lerp(0.22f, 0.13f, down), gap, dx, dy);
        o[fw] += dx * 0.03f * one + dy * side * gap * 0.8f * one; o[fw + 1] += dy * 0.03f * one - Math.abs(dx) * gap * 0.8f * one;
        o[nw] -= dx * 0.20f * one; o[nw + 1] = Math.max(0.07f, o[nw + 1] - dy * 0.20f * one - 0.05f * one); o[nw + 2] += 0.10f * one;
    }
    /** Metres of one side step. */
    private static final float STRIDE = 0.70f;

    /** Wrists either side of a point, a little short of it so that the palms are on it. */
    private static void hands(float[] o, float hx, float hy, float z, float gap, float dx, float dy) {
        float wx = hx - dx * 0.10f, wy = hy - dy * 0.10f;
        o[LW] = wx + dy * gap; o[LW + 1] = Math.max(0.07f, wy - dx * gap); o[LW + 2] = z;
        o[RW] = wx - dy * gap; o[RW + 1] = Math.max(0.07f, wy + dx * gap); o[RW + 2] = z;
    }

    /** Turns the head, and a little of the chest, towards something. heading: which way the figure faces. */
    static void watch(float[] o, float x, float z, float heading, float tx, float ty, float tz, float k) {
        float a = U.wrap(U.atan2(tx - x, tz - z) - heading), body = o[YAW] + o[CYAW], rest = a - body;
        // People do not look over the back of their own shoulder.
        k *= U.smooth(2.6f, 1.9f, Math.abs(rest));
        o[CYAW] += U.clamp(rest * 0.25f, -0.30f, 0.30f) * k;
        o[HYAW] = U.lerp(o[HYAW], U.clamp(rest * 0.75f, -1.05f, 1.05f), k * 0.9f); o[HPITCH] = U.lerp(o[HPITCH], U.clamp(-U.atan2(ty - 1.6f, U.len(tx - x, tz - z)) - o[PITCH] - o[CPITCH], -0.7f, 0.5f), k * 0.8f);
    }
}
