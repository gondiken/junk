package far.gfx;

import far.sim.*;
import java.util.List;

/**
 * Moves one body. Steps are taken sixty times a second along a track that is known a little way ahead, so feet are put down where the
 * body will be and stay there, a kick is prepared on the run before the ball is met, and a header is timed from the leap.
 */
public final class Motion {
    private static final int P = Body.PELVIS, S = Body.SPINE, C = Body.CHEST, L = Body.LEFT;
    private static final float DT = 1 / 60f, PI = (float) Math.PI;

    private final Body b;
    private final float k, thigh, shin, ankle, hipY, hipX, footLen, footUp;
    /** Skinning matrices, twelve numbers a bone. */
    public final float[] out = new float[Body.BONES * 12];

    // Turning and place of every bone, row by row.
    private final float[][] r = new float[Body.BONES][9], p = new float[Body.BONES][3];
    private final float[][] restIn = new float[Body.BONES][];

    // Feet: 0 right, 1 left. Where each stands, or is on its way from and to.
    private final float[] fx = new float[2], fy = new float[2], fz = new float[2], yaw = new float[2], pitch = new float[2], lx = new float[2], ly = new float[2], lz = new float[2], lyaw = new float[2], lpitch = new float[2], u = new float[2], du = new float[2];
    private final boolean[] air = new boolean[2];
    private float phase, sp, svx, svz, hip, ax, az;
    private boolean going, fresh = true;
    private float seed;

    /** Channels of the trunk, head and arms; see base(). Arms: swing forward, out from the side, turned in, elbow. */
    private static final int UP = 0, YAW = 1, PITCH = 2, ROLL = 3, BEND = 4, TWIST = 5, SIDE = 6, LOOK = 7, NOD = 8, RARM = 9, LARM = 13, N = 17;
    private final float[] g = new float[N], c = new float[N], cv = new float[N];
    private float rate, gaze, after;
    /** Fingers: how far they are spread to take a ball (0 to 1), how far they are to be closed, and how far they are. */
    private float open;
    /** How much the hands still go where the track wants them. */
    private float reaching = 1, reach = 1, stretch;
    private final float[] grip = new float[2], curl = {0, 0};

    public Motion(Body b, float scale, int seed) {
        this.b = b; k = scale; this.seed = seed * 1.7f; id = seed; fit = new Limits(b, scale);
        float[][] q = b.rest;
        thigh = dist(q[Body.THIGH], q[Body.SHIN]) * k; shin = dist(q[Body.SHIN], q[Body.FOOT]) * k;
        ankle = q[Body.FOOT][1] * k; hipY = q[Body.THIGH][1] * k; hipX = q[Body.THIGH][0] * k;
        footLen = (q[Body.FOOT][2] - q[Body.TOE][2]) * k; footUp = (q[Body.FOOT][1] - q[Body.TOE][1]) * k;
        for (int s = 0; s <= L; s += L) {
            limb(s + Body.UARM, q[s + Body.UARM], q[s + Body.FARM], sub(q[s + Body.HAND], q[s + Body.FARM]), 1);
            limb(s + Body.FARM, q[s + Body.FARM], q[s + Body.HAND], sub(q[s + Body.UARM], q[s + Body.FARM]), 1);
            float[] fp = b.point[s / L], pp = b.palm[s / L];
            restIn[s + Body.HAND] = new float[9];
            basis(restIn[s + Body.HAND], fp[0], fp[1], fp[2], pp[0], pp[1], pp[2]);
            limb(s + Body.THIGH, q[s + Body.THIGH], q[s + Body.SHIN], new float[]{0, 0, -1}, 1);
            limb(s + Body.SHIN, q[s + Body.SHIN], q[s + Body.FOOT], new float[]{0, 0, -1}, 1);
        }
    }

    /** Remembers which way a limb and its bending side point in the modelled stance. */
    private void limb(int i, float[] a, float[] e, float[] pole, float sign) {
        float[] m = new float[9];
        basis(m, e[0] - a[0], e[1] - a[1], e[2] - a[2], pole[0] * sign, pole[1] * sign, pole[2] * sign);
        restIn[i] = m;
        b.frame[i] = m;
    }

    private static float[] sub(float[] a, float[] b) { return new float[]{a[0] - b[0], a[1] - b[1], a[2] - b[2]}; }
    private static float dist(float[] a, float[] b) { float[] d = sub(a, b); return (float) Math.sqrt(d[0] * d[0] + d[1] * d[1] + d[2] * d[2]); }
    private static float clamp(float x, float a, float b) { return x < a ? a : x > b ? b : x; }
    private static float ease(float a, float b, float x) { float t = clamp((x - a) / (b - a), 0, 1); return t * t * (3 - 2 * t); }
    private static float mix(float a, float b, float t) { return a + (b - a) * t; }
    private static float sin(float a) { return (float) Math.sin(a); }
    private static float cos(float a) { return (float) Math.cos(a); }
    private static float hyp(float a, float b) { return (float) Math.sqrt(a * a + b * b); }

    /** Straight lines between points of a table. */
    private static float table(float[] x, float[] y, float v) {
        if (v <= x[0]) return y[0];
        for (int i = 1; i < x.length; i++) if (v < x[i]) return y[i - 1] + (y[i] - y[i - 1]) * (v - x[i - 1]) / (x[i] - x[i - 1]);
        return y[y.length - 1];
    }

    // ---- Steps -------------------------------------------------------------------------------------------------

    /** By speed over the ground, for somebody of ordinary height: strides a second, share of a stride on the ground, height of a passing foot. */
    private static final float[] V = {0, 0.6f, 1.4f, 2.6f, 4, 6, 8}, FREQ = {0.75f, 0.80f, 0.98f, 1.32f, 1.44f, 1.62f, 1.90f}, DUTY = {0.68f, 0.66f, 0.61f, 0.43f, 0.33f, 0.28f, 0.24f}, LIFT = {0.05f, 0.09f, 0.16f, 0.27f, 0.41f, 0.51f, 0.56f};

    public void reset() { fresh = true; }

    private void start(Track t, int i) {
        fresh = false;
        stunt = null; stuntFor = refused = null; whole = shiftX = shiftZ = dropY = 0; leaving = false;
        float f = t.face(i);
        for (int s = 0; s < 2; s++) { plant(t, i, s, f); air[s] = false; fx[s] = lx[s]; fz[s] = lz[s]; fy[s] = 0; yaw[s] = lyaw[s]; pitch[s] = 0; }
        strain = 0; svx = t.vx(i); svz = t.vz(i); sp = hyp(svx, svz); going = false; hip = hipY; ax = az = 0; gaze = 0;
        phase = frac(seed);
        java.util.Arrays.fill(c, 0); java.util.Arrays.fill(cv, 0);
        c[RARM + 1] = c[LARM + 1] = 0.12f; c[RARM + 3] = c[LARM + 3] = 0.2f;
    }

    private static float frac(float a) { return a - (float) Math.floor(a); }

    /** Where a foot wants to be when standing at a step of the track; put into lx, lz, lyaw. */
    private void plant(Track t, int i, int s, float f) {
        int m = t.mood(i);
        float d = s == 0 ? 1 : -1, w = (m == Man.KEEPER ? 0.25f : m == Man.ALERT ? 0.17f : m == Man.POSE ? 0.15f : m == Man.KNEEL ? 0.10f : 0.115f) * k, on = (m == Man.ALERT || m == Man.NONE ? 0.05f : m == Man.POSE ? 0.06f : 0.02f) * k * (s == ((int) seed & 1) ? 1 : -1);
        lx[s] = t.x(i) + cos(f) * d * w + sin(f) * on; lz[s] = t.z(i) + sin(f) * d * w - cos(f) * on; lyaw[s] = f + d * (m == Man.POSE ? 0.35f : 0.16f);
    }

    private void walk(Track t, int i) {
        float vx = (t.x(i + 2) - t.x(i - 2)) * 15, vz = (t.z(i + 2) - t.z(i - 2)) * 15, f = t.face(i);
        if (i < 2 || i > t.n - 3) { vx = t.vx(i); vz = t.vz(i); }
        float ox = svx, oz = svz;
        svx += (vx - svx) * 0.30f; svz += (vz - svz) * 0.30f;
        ax += ((svx - ox) * 60 - ax) * 0.10f; az += ((svz - oz) * 60 - az) * 0.10f;
        sp = hyp(svx, svz) / k;
        float ahead = hyp(t.x(i + 16) - t.x(i), t.z(i + 16) - t.z(i));
        if (!going && (sp > 0.55f || ahead > 0.22f)) {
            going = true;
            // Off on whichever foot has been left behind.
            float a = fx[0] * svx + fz[0] * svz, e = fx[1] * svx + fz[1] * svz;
            int s = a < e ? 0 : 1;
            phase = DUTY[0] - s * 0.5f;
        } else if (going && sp < 0.40f && ahead < 0.15f) {
            going = false;
            for (int s = 0; s < 2; s++) if (air[s]) du[s] = (1 - u[s]) / Math.max(5, (1 - u[s]) * 18);
        }
        if (going) {
            for (int s = 0; s < 2; s++) if (!air[s] && !air[1 - s] && !stand && hyp(fx[s] - t.x(i), fz[s] - t.z(i)) > 0.62f * k) phase = table(V, DUTY, sp) + 0.01f - s * 0.5f;
            float along = sp > 0.1f ? (svx * sin(f) - svz * cos(f)) / (sp * k) : 1, small = 1 + 0.35f * (1 - Math.max(0, along)); straight += (ease(0.55f, 0.9f, along) - straight) * 0.12f;
            float q = table(V, FREQ, sp) * small, duty = table(V, DUTY, sp);
            phase += q * DT * hurry;
            for (int s = 0; s < 2; s++) {
                float h = frac(phase + s * 0.5f), d = s == 0 ? 1 : -1;
                if (h < duty) {
                    if (air[s] && u[s] < 0.98f && u[s] > 0) { du[s] = 0.25f; swing(s); if (u[s] < 1) continue; }
                    air[s] = stride[s] = false; u[s] = 0;
                    // The heel comes up late while the ball of the foot stays.
                    float g0 = h / duty, up = (0.45f + 0.50f * ease(1.5f, 5, sp)) * ease(0.50f, 1.0f, g0) * Math.max(0.25f, along);
                    pitch[s] = mix(pitch[s], up, 0.6f);
                } else {
                    if (air[s] && !stride[s] && u[s] > 0.4f) {
                        // A foot already on its way down from shuffling about is put down where it was going.
                        du[s] = 0.09f; swing(s);
                        if (u[s] >= 1) { air[s] = false; u[s] = 0; }
                        continue;
                    }
                    if (!air[s]) { lift(s); since[s] = Math.min(0.9f, h); }
                    else if (!stride[s]) { since[s] = clamp((h - u[s]) / Math.max(0.05f, 1 - u[s]), -9, 0.9f); turnOff[s] = true; }
                    stride[s] = true;
                    float left = (1 - h) / q, stay = duty / q * 0.5f;
                    int at = i + Math.round((left + stay) * 60);
                    float ff = t.face(Math.min(t.n - 1, i + (int) (left * 60))), w = mix(mix(0.095f, 0.055f, ease(1, 5, sp)), t.mood(i) == Man.KEEPER ? 0.20f : t.mood(i) == Man.ALERT ? 0.15f : 0.095f, 1 - Math.max(0, along)) * k, run = (float) Math.atan2(svx, -svz), da = wrap(run - ff);
                    // Feet point where the body goes, unless it goes sideways or back.
                    float to = ff + da * 0.6f * (1 - ease(0.8f, 1.6f, Math.abs(da)));
                    lx[s] = t.x(at) + cos(ff) * d * w + sin(run) * 0.02f; lz[s] = t.z(at) + sin(ff) * d * w - cos(run) * 0.02f; lyaw[s] = to + d * 0.10f;
                    // Never further ahead than a leg can be put down under the body.
                    int down = i + Math.round(left * 60);
                    float hx = t.x(down), hz = t.z(down), rx = lx[s] - hx, rz = lz[s] - hz, rl = hyp(rx, rz), most = mix(0.30f, 0.46f, ease(1, 6, sp)) * k;
                    if (rl > most) { lx[s] = hx + rx * most / rl; lz[s] = hz + rz * most / rl; }
                    u[s] = (h - since[s]) / (1 - since[s]); du[s] = 0;
                    if (turnOff[s]) { turnOff[s] = false; float a = u[s], e = mix(evenly(a), foot(0, a, ease(1.7f, 3.4f, sp)), straight); this.ox[s] = (fx[s] - lx[s] * e) / (1 - e); this.oz[s] = (fz[s] - lz[s] * e) / (1 - e); }
                    swing(s);
                }
            }
        } else for (int s = 0; s < 2; s++) {
            stride[s] = false;
            if (air[s]) { swing(s); if (u[s] >= 1) { air[s] = false; u[s] = 0; } }
            else {
                pitch[s] *= 0.8f;
                if (air[1 - s] && u[1 - s] < 0.9f) continue;
                float px = lx[s], pz = lz[s], py = lyaw[s];
                plant(t, i + 14, s, t.face(i + 14));
                float e = hyp(lx[s] - fx[s], lz[s] - fz[s]) + 0.18f * Math.abs(wrap(lyaw[s] - yaw[s]));
                if (e > 0.11f * k) { float x = lx[s], z = lz[s], y = lyaw[s]; lift(s); lx[s] = x; lz[s] = z; lyaw[s] = y; du[s] = 1 / (13f + 14 * Math.min(0.5f, e)); }
                else { lx[s] = px; lz[s] = pz; lyaw[s] = py; }
            }
        }
    }

    /** Part of the stride at which a foot left the ground. */
    private final float[] since = new float[2];
    private final boolean[] stride = new boolean[2], turnOff = new boolean[2];
    private float hurry = 1;
    private final float[] ox = new float[2], oy = new float[2], oz = new float[2], oyaw = new float[2];
    /** How far round a foot in the air is to turn; kept, so that it never changes its mind about which way. */
    private final float[] round = new float[2];

    /** A foot leaves the ground. */
    private void lift(int s) { air[s] = true; u[s] = 0; ox[s] = fx[s]; oz[s] = fz[s]; oyaw[s] = yaw[s]; round[s] = 0; lpitch[s] = pitch[s]; oy[s] = fy[s]; }

    private void swing(int s) {
        u[s] = Math.min(1, u[s] + du[s]);
        // Along the way a real foot takes, walking or running; shuffling about it goes straight there.
        float a = u[s], run = ease(1.7f, 3.4f, sp), h = table(V, LIFT, sp) * k, real = stride[s] ? straight : 0;
        float e = mix(evenly(a), foot(0, a, run), real);
        fx[s] = mix(ox[s], lx[s], e); fz[s] = mix(oz[s], lz[s], e);
        fy[s] = oy[s] * (1 - a) + h * mix(sin(PI * (float) Math.pow(a, 0.74)), foot(1, a, run), real);
        // The recorded run is a steady one: in a sprint the knee is driven higher.
        float drive = 1 - Math.min(1, Math.abs(a - 0.64f) / 0.28f);
        fy[s] += h * 0.30f * ease(4, 7, sp) * drive * drive * (3 - 2 * drive) * real;
        round[s] += wrap(lyaw[s] - oyaw[s] - round[s]);
        yaw[s] = oyaw[s] + round[s] * ease(0.15f, 0.85f, a);
        // Toes trail as the heel folds up, then come forward for the landing.
        float fold = mix(0.35f, 1.35f, run), land = mix(-0.28f, 0.02f, run), plain = a < 0.34f ? mix(lpitch[s], fold, ease(0, 0.34f, a)) : mix(fold, land, ease(0.34f, 0.92f, a));
        pitch[s] = mix(plain, mix(lpitch[s], foot(2, a, run), ease(0, 0.22f, a)), real);
    }

    /** How much of the stride goes straight ahead: sideways and backwards the feet have no recording to follow. */
    private float straight;
    private static float evenly(float a) { return a - 0.50f * sin(2 * PI * a) / (2 * PI); }
    private static float foot(int what, float a, float run) { return mix(Gait.way(Gait.WALK_FOOT[what], a), Gait.way(Gait.RUN_FOOT[what], a), run); }

    private static float wrap(float a) { return a - Math.round(a / (2 * PI)) * 2 * PI; }

    // ---- The whole body ----------------------------------------------------------------------------------------

    private float wKick, legs;
    /** Feet given a place by an action: x, y (of the ankle above where it stands flat), z, toes, turn; and how much. */
    private final float[][] put = new float[2][6];
    private static boolean lying(Act a) { return a.touch != null && a.touch.form >= Touch.OVERHEAD; }
    /** Legs somewhere no standing person's go: knees bend by the body's own front instead of the way the feet point. */
    private boolean aloft;

    /** Works out step i. (lookX, lookY, lookZ) is what the eyes are on; acts are all touches known so far. */
    public void step(Track t, int i, List<Act> acts, int me, float lookX, float lookY, float lookZ) {
        if (fresh) { start(t, i); settle = true; }
        Act now = null;
        for (int j = acts.size() - 1; j >= 0; j--) { Act a = acts.get(j); if (a.man == me && i < a.off && i >= a.at - before(a) && i <= a.at + after(a) && (now == null || Math.abs(a.at - i) < Math.abs(now.at - i) || now.kind == Act.NUDGE)) now = a; }
        hurry = 1;
        put[0][5] = put[1][5] = 0;
        // Whoever jumped for a header comes down from it before doing anything else.
        for (Act a : acts) if (a.man == me && a.kind == Act.HEAD && i >= a.at && (i - a.at) * DT < Math.sqrt(2 * Math.max(0.03f, a.y - 1.67f * k) / Ball.GRAV) + 0.05f) now = a;
        fly = false;
        flyY = 0;
        fall = 0;
        aloft = false;
        swing.trunk = swing.arms = 0;
        open = 0;
        reaching = 1;
        rate = 0.38f;
        float f = t.face(i);
        // The hands of a dive are part of the movement it is made of.
        if (t.roll(i) > 0.004f || t.loose(i) > 0) reaching = 0;
        if (now != null && (now.kind == Act.TRAP || now.kind == Act.NUDGE || now.kind == Act.BLOCK)) meet(now, i, f);
        walk(t, i);
        base(t, i, f, lookX, lookY, lookZ);
        mood(t, i, f);
        record(t, i, f, now);
        soonBall = now != null && now.at > i && now.at - i < 20;
        onward = now != null && stunt != null && !stunt.down && now != stuntFor && i > stuntAt + 3 && now.at >= i && now.at - i < 14;
        // Whoever lies on the ground gets up when it is time to.
        if (stunt != null && stunt.down && i > stuntAt + 20 && whole >= 1) {
            boolean keeps = stuntFor.kind == Act.DIVE || stuntFor.kind == Act.CATCH;
            if (keeps ? t.loose(i) < 1 && i > stuntAt + 30 : i > stuntAt + (stuntFor.kind == Act.SLIDE ? 34 : 70)) upAgain(t, i, stuntFor.power > 0.9f && keeps);
        }
        if (now != null) switch (now.kind) {
            case Act.KICK: if (now.touch != null && now.touch.form == Touch.OVERHEAD && begin(t, now, i, f, now.touch.face, 1.2f, Stunt.OVERHEAD) || !lying(now) && now.y > 0.36f && begin(t, now, i, f, (float) Math.atan2(now.dx, -now.dz), 0.9f, Stunt.VOLLEY)) break;
                if (lying(now)) flung(t, now, i, f); else kick(t, now, i, f); break;
            case Act.HEAD: header(t, now, i, f); break;
            case Act.TRAP: case Act.NUDGE: case Act.BLOCK: if (now.kind == Act.BLOCK ? !begin(t, now, i, f, 9, 1.1f, Stunt.BLOCK, Stunt.KNEE, Stunt.CHEST) : now.kind == Act.NUDGE || now.y < 0.36f || !begin(t, now, i, f, 9, 0.8f, Stunt.KNEE)) touch(now, i, f); break;
            case Act.CHEST: if (!begin(t, now, i, f, 9, 0.9f, Stunt.CHEST)) chest(now, i); break;
            case Act.SLIDE: if (!begin(t, now, i, f, 9, 9, Stunt.SLIDE) && now.at < i) slide(t, now, i, f); break;
            case Act.DIVE: case Act.CATCH: save(t, now, i, f); break;
        }
        // Quick actions follow their keys; everything else gathers speed and slows down like something with weight.
        for (int j = 0; j < N; j++) {
            if (rate > 0.5f) { float was = c[j]; c[j] += (g[j] - c[j]) * rate; cv[j] = (c[j] - was) * 60; continue; }
            float w = rate * 80, h = DT / 2;
            for (int n = 0; n < 2; n++) { cv[j] += ((g[j] - c[j]) * w * w - 2 * w * cv[j]) * h; c[j] += cv[j] * h; }
        }
        slow = fall > 0 ? 1 : slow * 0.95f;
        limp += (Math.min(1, Math.max(0, fall) * 1.5f) - limp) * 0.16f;
        for (int s = 0; s < 2; s++) if (put[s][5] > 0.5f) System.arraycopy(put[s], 0, held[s], 0, 5);
        body(t, i, f);
        // Nobody even means to do what a body cannot.
        if (whole < 0.5f) fit.hold(out);
        meetBall(whole <= 0.02f || stunt != null && stunt.kind == Stunt.SAVE ? now : null, i);
        clear();
    }

    private final float[] near = new float[9];
    private final float[][] shy = new float[2][3];
    private boolean free;
    private final float[] m3 = new float[9], pt = new float[3];

    /** Where the ball is and soon will be, which hands keep clear of. For everybody but a keeper, and whoever holds it. */
    public void sees(Reel r, int i, int me) {
        free = !r.field.men[me].keeper && r.held(i) != me && r.drops(i) != me;
        for (int j = 0; j < 3; j++) for (int c0 = 0; c0 < 3; c0++) near[j * 3 + c0] = r.ball(i + j * 5, c0);
    }

    /** Nobody handles the ball: an arm that would come to it is turned away at the shoulder. */
    private void clear() {
        for (int s = 0; s < 2; s++) {
            int l = s * L;
            float best = 9, px = 0, py = 0, pz = 0, nx = 0, ny = 0, nz = 0, tx = 0, ty = 0, tz = 0;
            float[] tip = b.rest[Body.FINGERS + s * 2], el = b.rest[l + Body.FARM], sh = b.rest[l + Body.UARM];
            spot(l + Body.UARM, sh[0], sh[1], sh[2]); float sx = part[0], sy = part[1], sz = part[2];
            if (free && Math.abs(near[0] - sx) + Math.abs(near[2] - sz) < 9) {
                spot(l + Body.FARM, el[0], el[1], el[2]); float ex = part[0], ey = part[1], ez = part[2];
                spot(l + Body.HAND, tip[0], tip[1], tip[2]); float hx = part[0] - ex, hy = part[1] - ey, hz = part[2] - ez, hh = hx * hx + hy * hy + hz * hz;
                for (int j = 0; j < 9; j += 3) {
                    float u = clamp(((near[j] - ex) * hx + (near[j + 1] - ey) * hy + (near[j + 2] - ez) * hz) / hh, 0, 1);
                    float x = ex + hx * u, y = ey + hy * u, z = ez + hz * u, d = dist3(x - near[j], y - near[j + 1], z - near[j + 2]);
                    if (d < best) { best = d; px = x - sx; py = y - sy; pz = z - sz; nx = x - near[j]; ny = y - near[j + 1]; nz = z - near[j + 2]; }
                }
            }
            if (best < CLEAR) {
                // Out to its own side, where there is no better way.
                float d = s == 0 ? 1 : -1, o = 0.5f * k; int c0 = Body.CHEST * 12;
                nx += out[c0] / k * d * o; ny += out[c0 + 4] / k * d * o; nz += out[c0 + 8] / k * d * o;
                float a = (CLEAR - best) * 1.25f / ((dist3(nx, ny, nz) + 1e-4f) * Math.max(0.05f, px * px + py * py + pz * pz));
                tx = (py * nz - pz * ny) * a; ty = (pz * nx - px * nz) * a; tz = (px * ny - py * nx) * a;
                float big = dist3(tx, ty, tz); if (big > 1.0f) { tx /= big; ty /= big; tz /= big; }
            }
            float[] v = shy[s]; float w = best < CLEAR ? 0.35f : 0.10f;
            v[0] += (tx - v[0]) * w; v[1] += (ty - v[1]) * w; v[2] += (tz - v[2]) * w;
            float a = dist3(v[0], v[1], v[2]);
            if (a < 0.003f) continue;
            float x = v[0] / a, y = v[1] / a, z = v[2] / a, c0 = cos(a), s0 = sin(a), t0 = 1 - c0;
            m3[0] = c0 + x * x * t0; m3[1] = x * y * t0 - z * s0; m3[2] = x * z * t0 + y * s0;
            m3[3] = x * y * t0 + z * s0; m3[4] = c0 + y * y * t0; m3[5] = y * z * t0 - x * s0;
            m3[6] = x * z * t0 - y * s0; m3[7] = y * z * t0 + x * s0; m3[8] = c0 + z * z * t0;
            for (int j = 0; j < 5; j++) {
                int o = 12 * (j < 3 ? l + Body.UARM + j : Body.FINGERS + s * 2 + j - 3);
                for (int q = 0; q < 4; q++) {
                    pt[0] = out[o + q]; pt[1] = out[o + 4 + q]; pt[2] = out[o + 8 + q];
                    if (q == 3) { pt[0] -= sx; pt[1] -= sy; pt[2] -= sz; }
                    for (int y0 = 0; y0 < 3; y0++) out[o + y0 * 4 + q] = m3[y0 * 3] * pt[0] + m3[y0 * 3 + 1] * pt[1] + m3[y0 * 3 + 2] * pt[2] + (q < 3 ? 0 : y0 == 0 ? sx : y0 == 1 ? sy : sz);
                }
            }
        }
    }
    private static final float CLEAR = 0.44f;
    private static float dist3(float x, float y, float z) { return (float) Math.sqrt(x * x + y * y + z * z); }

    private final float[] off = new float[3], part = new float[3];
    /**
     * Whatever is worked out about somebody's run and leap, hands, head or chest have to be at the ball when it is played with them: the
     * last few centimetres are made good on the way there, by the whole body.
     */
    private void meetBall(Act a, int i) {
        boolean save = a != null && (a.kind == Act.DIVE || a.kind == Act.CATCH), up = a != null && (a.kind == Act.HEAD || a.kind == Act.CHEST);
        int n = a == null ? 99 : i - a.at;
        if ((save || up) && n >= -14 && n <= 1) {
            float w = ease(-14, -1, n), most = 9, ex = 0, ey = 0, ez = 0;
            for (int s = 0; s < (save ? 2 : 1); s++) {
                float[] o;
                float fx = 0, fy = 0, fz = 0;
                if (save) o = b.rest[Body.FINGERS + s * 2];
                else { o = b.rest[a.kind == Act.HEAD ? Body.HEAD : Body.CHEST]; fy = a.kind == Act.HEAD ? 0.10f : 0.02f; fz = -0.10f; }
                spot(save ? Body.HAND + s * L : a.kind == Act.HEAD ? Body.HEAD : Body.CHEST, o[0] + fx, o[1] + fy, o[2] + fz);
                float x = a.x - part[0], y = a.y - part[1], z = a.z - part[2], d = (float) Math.sqrt(x * x + y * y + z * z), left = Math.max(0, d - 0.11f) / Math.max(d, 1e-4f);
                if (d < most) { most = d; ex = x * left; ey = y * left; ez = z * left; }
            }
            // Feet on the grass stay on it.
            if (!fly && whole < 0.1f && c[UP] < 0.05f && Math.abs(c[ROLL]) < 0.4f) ey = 0;
            float l = (float) Math.sqrt(ex * ex + ey * ey + ez * ez), k0 = l > 0.45f ? 0.45f / l : 1;
            off[0] = ex * w * k0; off[1] = Math.max(-0.1f, ey * w * k0); off[2] = ez * w * k0;
        } else if (a != null && a.kind == Act.KICK && lying(a) && n >= -8 && n <= 1) {
            // The foot, for a ball that is met lying in the air.
            int ft = Body.FOOT + (a.side < 0 ? L : 0);
            boolean over = a.touch.form == Touch.OVERHEAD;
            spot(ft, b.rest[ft][0], b.rest[ft][1], b.rest[ft][2]);
            float w = ease(-8, 0, n), ex = a.x - (over ? a.dx * 0.18f : 0) * k - part[0], ey = a.y + (over ? 0.02f : -0.19f) * k - part[1], ez = a.z - (over ? a.dz * 0.18f : 0) * k - part[2], l = (float) Math.sqrt(ex * ex + ey * ey + ez * ez), k0 = l > 0.45f ? 0.45f / l : 1;
            off[0] = ex * w * k0; off[1] = ey * w * k0; off[2] = ez * w * k0;
        } else for (int j = 0; j < 3; j++) off[j] *= 0.88f;
        if (Math.abs(off[0]) + Math.abs(off[1]) + Math.abs(off[2]) < 1e-4f) return;
        for (int j = 0; j < Body.BONES; j++) for (int j2 = 0; j2 < 3; j2++) out[j * 12 + j2 * 4 + 3] += off[j2];
    }
    private void spot(int bone, float x, float y, float z) { bone *= 12; for (int j = 0; j < 3; j++) part[j] = out[bone + j * 4] * x + out[bone + j * 4 + 1] * y + out[bone + j * 4 + 2] * z + out[bone + j * 4 + 3]; }
    private final Limits fit;

    private static int before(Act a) { switch (a.kind) { case Act.KICK: return 17; case Act.HEAD: return 22; case Act.TRAP: return 14; case Act.NUDGE: return 9; case Act.DIVE: case Act.CATCH: return 60; case Act.SLIDE: return 16; default: return 14; } }
    private static int after(Act a) { switch (a.kind) { case Act.KICK: return !lying(a) ? 25 : a.touch.form == Touch.OVERHEAD ? 126 : 110; case Act.HEAD: return 24; case Act.TRAP: return 10; case Act.NUDGE: return 7; case Act.DIVE: case Act.CATCH: return 330; case Act.SLIDE: return 84; case Act.CHEST: return 16; default: return 18; } }

    /** Running, walking and standing, from the hips up. */
    private void base(Track t, int i, float f, float lookX, float lookY, float lookZ) {
        float run = ease(1.6f, 4.5f, sp), go = going ? ease(0.2f, 1.2f, sp) : 0, sF = sin(f), cF = cos(f), breath = sin((i * DT) * 1.7f + seed);
        float along = sp > 0.2f ? (svx * sF - svz * cF) / (sp * k) : 1, big = 0.55f + 0.45f * ease(3, 7.5f, sp);
        // The trunk follows its keys a moment late, so they are read a moment early.
        float beat = phase + table(V, FREQ, sp) * 0.066f;
        // Hips, shoulders and arms go as they went in people who were recorded walking and running.
        g[YAW] = gait(1, beat, run) * go * along; g[TWIST] = gait(5, beat, run) * (1 + 0.8f * run) * go * along;
        g[SIDE] = gait(6, beat, run) * 0.8f * go; g[ROLL] = gait(3, beat, run) * 0.7f * go;
        float push = (ax * sF - az * cF) / 9.8f, turn = (ax * cF + az * sF) / 9.8f;
        push = clamp(push, -0.45f, 0.55f); turn = clamp(turn, -0.45f, 0.45f);
        g[PITCH] = (gait(2, beat, run) - mix(0.05f, 0.29f, run)) * go * along + push * 0.42f; g[BEND] = 0.03f + (gait(4, beat, run) + 0.02f * run) * go + push * 0.35f + breath * 0.008f * (1 - go);
        g[ROLL] += turn * 0.65f; g[SIDE] -= turn * 0.25f;
        g[UP] = -mix(0.012f + 0.02f * go, 0.045f, run) * k - Math.abs(push) * 0.05f;
        // Up over the standing leg when walking, up between steps when running.
        g[UP] += gait(0, beat, run) * mix(1, 0.75f, run) * go * k;
        g[ROLL] += (1 - go) * 0.025f * sin(i * DT * 0.6f + seed);
        for (int s = 0; s < 2; s++) {
            int q = s == 0 ? RARM : LARM;
            // The left arm is half a stride on. The faster, the further they go.
            float at = beat + s * 0.5f, w = 0.85f + 0.35f * big, fore = Math.max(0, along);
            g[q] = go * gait(7, at, run) * along * w + (1 - go) * 0.02f;
            g[q + 1] = mix(0.13f, mix(0.16f, mix(gait(8, at, run) * 0.7f, gait(8, at, run) * 0.42f, run), fore), go) + 0.10f * (1 - along) * go + breath * 0.006f;
            g[q + 2] = mix(0.1f, gait(9, at, run) * fore, go);
            g[q + 3] = mix(0.24f, mix(0.35f + 0.9f * run, gait(10, at, run), fore), go);
        }
        // Never quite open and never quite still: closed a little more when running.
        for (int s = 0; s < 2; s++) grip[s] = -0.30f + 0.62f * run + 0.04f * breath;
        look(t, i, f, lookX, lookY, lookZ);
    }

    /** One channel of the recorded stride, between walking and running. */
    private static float gait(int what, float part, float run) { return mix(Gait.at(Gait.WALK[what], part), Gait.at(Gait.RUN[what], part), run); }

    /** How far the plan has the hips up or down, as long as it has them over the feet. */
    private static float upright(Track t, int i) { return t.roll(i) > 0.004f || t.loose(i) > 0 ? Math.max(-0.10f, Math.min(0, t.hip(i))) : t.hip(i); }

    private void look(Track t, int i, float f, float x, float y, float z) {
        float dx = x - t.x(i), dz = z - t.z(i), d = hyp(dx, dz) + 0.01f, a = d < 0.6f ? 0 : clamp(wrap((float) Math.atan2(dx, -dz) - f), -1.9f, 1.9f);
        gaze += (clamp(a, -1.15f, 1.15f) - gaze) * 0.12f;
        g[LOOK] = gaze; g[NOD] = clamp((float) Math.atan2(1.6f * k - y, Math.max(1.2f, d)), -0.5f, 0.55f) * (d < 25 ? 1 : 0.4f);
    }

    private void arms(float a, float b, float c0, float d, float a2, float b2, float c2, float d2) {
        g[RARM] = a; g[RARM + 1] = b; g[RARM + 2] = c0; g[RARM + 3] = d; g[LARM] = a2; g[LARM + 1] = b2; g[LARM + 2] = c2; g[LARM + 3] = d2;
    }
    private void both(float a, float b, float c0, float d) { arms(a, b, c0, d, a, b, c0, d); }

    private void mood(Track t, int i, float f) {
        int m = t.mood(i);
        float go = going ? ease(0.6f, 3f, sp) : 0, on = 1 - go, s = (i * DT) + seed;
        switch (m) {
            case Man.ALERT:
                g[UP] -= 0.055f * k * on; g[BEND] += 0.16f * on; g[PITCH] += 0.10f * on;
                for (int q = RARM; q <= LARM; q += 4) { g[q] = mix(g[q], 0.25f, on * 0.8f); g[q + 1] += 0.18f * (1 - 0.6f * go); g[q + 3] = mix(g[q + 3], 0.85f, on * 0.8f); }
                break;
            case Man.KEEPER:
                g[UP] -= 0.21f * k * (0.55f + 0.45f * on); g[UP] += upright(t, i) * k; open = 0.8f; g[BEND] += 0.26f; g[PITCH] += 0.24f; g[NOD] -= 0.10f;
                both(0.50f, 0.52f, 0.10f, 1.05f);
                if (upright(t, i) > 0.012f) leave(t, i, f, t.hip(i), 0.24f);
                break;
            case Man.WALL: g[BEND] += 0.10f; g[UP] -= 0.02f * k; both(0.30f, 0.02f, 0.95f, 0.62f);
                // Up on the toes together as the ball is struck, and off the ground.
                g[UP] += t.hip(i) * k;
                if (t.hip(i) > 0.012f) leave(t, i, f, t.hip(i), 0.10f);
                break;
            case Man.WINGS: { float w = 0.28f * sin(s * 4.2f); g[ROLL] += w * 0.5f; arms(0.05f, 1.50f + w, 0, 0.10f, 0.05f, 1.50f - w, 0, 0.10f); g[NOD] = -0.12f; g[BEND] -= 0.05f; break; }
            case Man.FISTS: { float w = Math.max(0, sin(s * 5.5f)); arms(0.35f + 0.55f * w, 0.55f, -0.35f, 1.95f - 0.35f * w, 0.20f, 0.50f, -0.25f, 1.55f); g[NOD] = -0.1f; break; }
            case Man.SKY: arms(2.75f, 0.12f, 0, 0.12f, 2.75f, 0.12f, 0, 0.12f); g[NOD] = -0.55f; g[BEND] -= 0.10f; break;
            case Man.ARMS_UP: { float w = 0.12f * sin(s * 5); arms(0.35f, 2.58f + w, 0, 0.30f, 0.35f, 2.58f - w, 0, 0.30f); g[NOD] = -0.15f; g[BEND] -= 0.06f; break; }
            case Man.LEAP: {
                // Up and down on the spot, both arms or one fist in the air as each likes it.
                float up = clamp(t.hip(i) / 0.12f, -0.6f, 1), w = 0.10f * sin(s * 4), one = sin(seed * 2.3f);
                if (one > 0.2f) arms(0.55f, 2.45f + 0.18f * up + w, 0, 0.55f - 0.25f * up, 0.55f, 2.45f + 0.18f * up - w, 0, 0.55f - 0.25f * up);
                else if (one > -0.45f) arms(1.85f + 0.50f * up, 0.40f, 0, 0.95f - 0.70f * up, 0.10f, 0.55f + w, 0.2f, 0.95f);
                else arms(0.10f, 0.55f + w, 0.2f, 0.95f, 1.85f + 0.50f * up, 0.40f, 0, 0.95f - 0.70f * up);
                g[BEND] += 0.05f - 0.08f * up; g[NOD] = -0.05f; g[UP] += t.hip(i) * k;
                if (t.hip(i) > 0.012f) leave(t, i, f, t.hip(i), 0.10f);
                break;
            }
            case Man.CLAP: { float w = 0.5f + 0.5f * sin(s * 13); both(0.95f + 0.05f * w, 0.10f + 0.18f * w, 0.55f, 1.15f); g[NOD] = 0; break; }
            case Man.HANDS_ON_HEAD: both(1.75f, 1.05f, 0.35f, 2.35f); g[NOD] = 0.10f; g[BEND] = -0.05f; break;
            case Man.HIPS: both(-0.42f, 0.75f, 0.75f, 1.62f); g[NOD] = 0.42f; g[BEND] = 0.10f; break;
            case Man.KNEES: g[UP] -= 0.14f * k; g[PITCH] = 0.45f; g[BEND] = 0.62f; g[NOD] = 0.25f; both(1.12f, 0.12f, 0.1f, 0.22f); break;
            case Man.POSE: arms(-0.40f, 0.62f, 0.75f, 1.55f, 0.10f, 0.16f, 0.1f, 0.30f); g[ROLL] += 0.05f; g[SIDE] -= 0.06f; g[YAW] += 0.10f; break;
            case Man.FLAG: arms(2.95f, 0.10f, 0, 0.05f, 0.02f, 0.12f, 0.1f, 0.15f); g[BEND] = -0.05f; g[NOD] = 0; break;
            case Man.WAIT: both(0.05f + 0.03f * sin(s), 0.14f, 0.2f, 0.32f); break;
            case Man.KNEEL: g[UP] -= 0.42f * k; g[BEND] = -0.12f; g[PITCH] = -0.05f; { float w = 0.1f * sin(s * 5); arms(0.5f, 1.9f + w, 0, 0.9f, 0.5f, 1.9f - w, 0, 0.9f); } break;
            default:
        }
        // Arms that were up come down in their own time.
        after = m >= Man.WINGS ? 1 : after * 0.95f;
        if (m < Man.WINGS) rate = mix(rate, 0.13f, after);
        if (m >= Man.WINGS && m <= Man.LEAP || m == Man.ARMS_UP || m == Man.CLAP) rate = 0.22f; else if (m >= Man.WAIT) rate = 0.12f; else if (m >= Man.HANDS_ON_HEAD && m <= Man.KNEES) rate = 0.10f;
    }

    // ---- Recorded people ---------------------------------------------------------------------------------------

    /** A recording laid over what was worked out: which way it faces, and how much of trunk, arms, head, and hips with feet it decides. */
    private static final class Layer { final float[] v = new float[Clip.W]; float way, trunk, arms, head, feet; }
    private final Layer act = new Layer(), swing = new Layer();
    private final float[] other = new float[Clip.W];
    private final int id;
    /** The recording being followed and the one it is taking over from; where in them; how far the change has got. */
    private Clip clip, before;
    private int kind = -1, turnNo, idle;
    private boolean frozen;
    private final float[] froze = new float[Clip.W], hips = new float[3];
    private float at, was0, change = 1;
    /** Where each foot was put down, so that it stays there. */
    private final float[] offX = new float[2], offZ = new float[2], stoodX = new float[2], stoodZ = new float[2];
    private final boolean[] stood = new boolean[2];

    private static float odd(int a, int b) { int h = a * 374761393 + b * 668265263; h = (h ^ h >>> 13) * 1274126177; return ((h ^ h >>> 16) & 0xFFFF) / 65535f; }

    /** What somebody does who has nothing to do with the ball right now: like a person, and like nobody else on the pitch. */
    private void record(Track t, int i, float f, Act now) {
        int m = t.mood(i), want = -1;
        boolean still = !going && sp < 0.45f, joy = m >= Man.WINGS && m <= Man.LEAP || m == Man.ARMS_UP || m == Man.CLAP || m == Man.KNEEL;
        float trunk = 1, arms = 1, head = 0.85f, feet = 1;
        idle = still ? idle + 1 : 0;
        if (now != null && now.kind != Act.TRAP && now.kind != Act.NUDGE || limp > 0.03f || t.hand(i) > 0.04f || Math.abs(t.roll(i)) > 0.05f) want = -1;
        else if (joy) { want = still ? m == Man.CLAP && id % 3 != 0 ? Clip.LAUGH : Clip.CHEER : Clip.RUNJOY; if (!still) { feet = 0; trunk = 0.55f; head = 0.6f; } }
        else if (m >= Man.HANDS_ON_HEAD && m <= Man.KNEES) { if (still) want = Clip.SULK; else if (sp < 2.4f) { want = Clip.TRUDGE; feet = 0; trunk = 0.6f; arms = 0.85f; head = 0.7f; } }
        else if (m == Man.NONE || m == Man.WAIT || m == Man.POSE) { if (still && idle > 6) { want = Clip.IDLE; head = 0.35f; } }
        else if (m == Man.ALERT) { if (sp < 1.8f) { want = Clip.READY; head = 0.25f; if (!still) { feet = 0; arms = 0.7f; trunk = 0.4f; } } }
        // The feet are needed for the ball.
        if (now != null) feet = 0;
        if (want >= 0 && (want != kind || clip == null || at > clip.n - 14)) {
            // On to another one, never the one a neighbour is on.
            boolean first = want != kind;
            Clip[] all = Clip.of(want);
            before = act.arms > 0.02f || act.trunk > 0.02f ? clip : null; was0 = at;
            // Changing again before the last change was through: go on from the pose itself.
            frozen = before != null && change < 1;
            if (frozen) System.arraycopy(act.v, 0, froze, 0, Clip.W);
            clip = all[((id * 3 + (first ? 0 : ++turnNo) * 2) % all.length + all.length) % all.length];
            kind = want; change = before == null ? 1 : 0;
            at = (want == Clip.IDLE || want == Clip.READY || want == Clip.TRUDGE || want == Clip.RUNJOY) && first ? odd(id, i) * clip.n * 0.6f : 0;
        }
        float on = want >= 0 ? 1 : 0, fast = now != null ? 0.14f : 0.055f;
        act.trunk = near(act.trunk, trunk * on, fast); act.arms = near(act.arms, arms * on, fast); act.head = near(act.head, head * on, fast); act.feet = near(act.feet, feet * on, want >= 0 && feet > 0 ? 0.05f : 0.10f);
        act.way = f;
        if (clip == null || act.arms + act.trunk <= 0) { kind = -1; stood[0] = stood[1] = false; return; }
        float pace = Clip.RATE * DT * (0.96f + 0.08f * odd(id, 77));
        at += pace; was0 += pace;
        clip.at(at, false, act.v);
        if (change < 1) { change = Math.min(1, change + 0.036f); if (frozen) System.arraycopy(froze, 0, other, 0, Clip.W); else before.at(was0, false, other); Clip.mix(act.v, other, 1 - change * change * (3 - 2 * change)); }
        // Where the hips are only counts for somebody on the spot; a recorded run covers ground of its own.
        for (int c = 0; c < 3; c++) if (want >= 0 && feet > 0 || act.feet <= 0) hips[c] = act.v[Clip.ROOT + c]; else act.v[Clip.ROOT + c] = hips[c];
        // A foot that is down stays where it was put.
        for (int s = 0; s < 2; s++) {
            int o = Clip.FOOT + s * 5;
            float leg = thigh + shin, fx0 = t.x(i) + (act.v[o] * cos(f) - act.v[o + 2] * sin(f)) * leg, fz0 = t.z(i) + (act.v[o] * sin(f) + act.v[o + 2] * cos(f)) * leg;
            boolean down = act.v[o + 1] < 0.012f && act.feet > 0.05f;
            if (down && stood[s]) { offX[s] = stoodX[s] - fx0; offZ[s] = stoodZ[s] - fz0; }
            float far = hyp(offX[s], offZ[s]), let = down && far < 0.10f ? 1 : down ? 0.95f : 0.86f;
            offX[s] *= let; offZ[s] *= let;
            stood[s] = down; stoodX[s] = fx0 + offX[s]; stoodZ[s] = fz0 + offZ[s];
        }
    }

    private static float near(float a, float b, float most) { return a + clamp(b - a, -most, most); }

    private final float[] m0 = new float[9], m1 = new float[9], m2 = new float[9];

    private static void times(float[] a, float[] b, float[] o) { for (int y = 0; y < 9; y += 3) for (int x = 0; x < 3; x++) o[y + x] = a[y] * b[x] + a[y + 1] * b[x + 3] + a[y + 2] * b[x + 6]; }

    /** Turns pelvis and trunk the way the recorded person had them. */
    private void lay(Layer l, int bone, int parent, int part, float w) {
        if (w <= 0) return;
        Clip.matrix(l.v, part, m0);
        if (parent < 0) { id(m1); turn(m1, 1, -l.way); times(m1, m0, m2); } else times(r[parent], m0, m2);
        Clip.towards(r[bone], m2, w);
    }

    // ---- Playing the ball --------------------------------------------------------------------------------------

    /** Values over time: time, then one row of numbers; smooth in between. */
    private final float[] key = new float[17];
    private void keys(float[][] q, float t) {
        int n = q.length, a = 0;
        while (a < n - 2 && t >= q[a + 1][0]) a++;
        float[] k0 = q[a], k1 = q[a + 1], b0 = q[Math.max(0, a - 1)], b1 = q[Math.min(n - 1, a + 2)];
        float d = k1[0] - k0[0], w = clamp((t - k0[0]) / d, 0, 1), w2 = w * w, w3 = w2 * w;
        for (int j = 1; j < k0.length; j++) {
            float m0 = b0 == k0 ? 0 : (k1[j] - b0[j]) / (k1[0] - b0[0]) * d, m1 = b1 == k1 ? 0 : (b1[j] - k0[j]) / (b1[0] - k0[0]) * d;
            key[j] = (2 * w3 - 3 * w2 + 1) * k0[j] + (w3 - 2 * w2 + w) * m0 + (3 * w2 - 2 * w3) * k1[j] + (w3 - w2) * m1;
        }
    }

    /**
     * The kicking foot on its way through the ball, seen from where it is at contact: steps from contact, how far along the way the ball
     * goes, height, toes down, and how far the foot has turned to the way it meets the ball. From side-foot to full drive and beyond.
     */
    private static final float[][] DRIVE = {{-11, -.82f, .10f, .8f, .3f}, {-7, -.90f, .54f, 1.5f, .6f}, {-3, -.46f, .26f, 1.35f, 1}, {0, 0, 0, .95f, 1}, {3, .50f, .20f, .85f, 1}, {8, 1.10f, .78f, .55f, .6f}, {12, 1.10f, .50f, .35f, .2f}, {17, 1.02f, 0, 0, 0}},
        PLACE = {{-11, -.62f, .06f, .5f, .3f}, {-7, -.66f, .26f, .8f, .7f}, {-3, -.36f, .12f, .3f, 1}, {0, 0, 0, .05f, 1}, {3, .35f, .07f, .0f, 1}, {7, .62f, .20f, .05f, .7f}, {11, .66f, .11f, .05f, .3f}, {17, .60f, 0, 0, 0}},
        FLICK = {{-11, -.26f, .08f, .3f, .4f}, {-7, -.36f, .12f, .4f, .8f}, {-3, -.20f, .05f, .35f, 1}, {0, 0, 0, .30f, 1}, {3, .26f, .06f, .25f, 1}, {7, .38f, .14f, .2f, .8f}, {11, .26f, .08f, .1f, .3f}, {17, .1f, 0, 0, 0}},
        JAB = {{-11, -.50f, .06f, .5f, .5f}, {-7, -.52f, .22f, .7f, .9f}, {-3, -.30f, .08f, .25f, 1}, {0, 0, 0, .10f, 1}, {3, .34f, .10f, .05f, 1}, {7, .62f, .20f, .1f, .8f}, {11, .70f, .10f, .1f, .3f}, {17, .62f, 0, 0, 0}},
        SCOOP = {{-11, -.70f, .08f, .7f, .3f}, {-7, -.74f, .40f, 1.2f, .7f}, {-3, -.38f, .14f, .7f, 1}, {0, 0, 0, .30f, 1}, {3, .30f, .17f, .10f, 1}, {7, .55f, .33f, .05f, .8f}, {11, .66f, .20f, .1f, .3f}, {17, .62f, 0, 0, 0}},
        // The heel: over the ball first, then back into it, and on with the stride.
        BACK = {{-13, -.06f, .20f, .2f, .6f}, {-8, -.36f, .22f, -.05f, 1}, {-4, -.30f, .06f, -.10f, 1}, {0, 0, 0, .05f, 1}, {3, .22f, .12f, .40f, 1}, {7, .32f, .26f, .75f, 1}, {11, .10f, .20f, .6f, .6f}, {17, 0, 0, 0, 0}},
        // The sole: down on top of it and drawn away.
        DRAG = {{-12, -.20f, .16f, .1f, .8f}, {-7, -.16f, .12f, -.25f, 1}, {-3, -.07f, .03f, -.22f, 1}, {0, 0, 0, -.15f, 1}, {4, .20f, -.03f, .0f, 1}, {8, .30f, -.05f, .25f, .8f}, {12, .16f, -.04f, .2f, .3f}, {17, 0, -.18f, 0, 0}};
    /** Trunk for a kick with the right foot: hips up, yaw, pitch, roll, bend, twist, side, nod, then the arm on the kicking side and the other one. */
    private static final float[][] SWING = {{-13, -.03f, .10f, -.02f, .0f, .02f, -.15f, 0, .40f, .15f, .35f, .1f, .7f, -.2f, .55f, 0, .5f}, {-7, -.05f, .42f, -.16f, -.16f, -.06f, -.72f, .05f, .52f, .55f, .50f, .1f, .8f, -.55f, 1.35f, 0, .35f}, {-2, -.05f, .16f, -.10f, -.26f, .10f, -.30f, .08f, .60f, .10f, .62f, .1f, .6f, -.15f, 1.35f, 0, .30f},
        {2, -.02f, -.16f, -.02f, -.24f, .24f, .16f, .06f, .55f, -.45f, .62f, .1f, .5f, .45f, 1.05f, .1f, .35f}, {8, .02f, -.34f, -.02f, -.14f, .22f, .42f, 0, .20f, -.72f, .55f, .1f, .4f, .95f, .60f, .2f, .55f}, {16, -.02f, -.12f, .04f, -.02f, .10f, .16f, 0, .1f, -.30f, .35f, .1f, .6f, .40f, .35f, .1f, .7f}, {25, -.02f, 0, .04f, 0, .06f, 0, 0, .05f, 0, .2f, .1f, .6f, 0, .2f, .1f, .6f}};

    private final float[] keep = new float[16];

    private void kick(Track t, Act a, int i, float f) {
        float n = i - a.at, pw = a.power, high = Math.max(0, a.y - Ball.R), goes = (float) Math.atan2(a.dx, -a.dz);
        Touch h = a.touch;
        int how = h == null ? Touch.LACES : h.how;
        float d = a.side < 0 ? -1 : 1, at = h == null ? 0 : h.at, body = h == null ? goes : h.face, off = wrap(goes - body), ab = Math.abs(at), round = 0;
        // Struck off the front of the foot far out to its own side, the leg only gets there if the hips come round with it.
        if (h != null && ab < 40 && off * d > 0.60f) { round = (off * d - 0.60f) * d; body += round; off -= round; }
        int kf = d > 0 ? 0 : 1, sf = 1 - kf;
        boolean heel = how == Touch.HEEL, sole = how == Touch.SOLE, flick = how == Touch.OUTSIDE && at < -50, front = !heel && !sole;
        // bx, bz: the way the body goes; qx, qz: to the side of the kicking foot; hx, hz: the way that foot points as it meets the ball.
        float bx = sin(body), bz = -cos(body), qx = -bz * d, qz = bx * d, to = sole ? body + d * 0.15f : goes + at * PI / 180 * d;
        // The standing foot goes down beside the ball, clear of the way of the other.
        float ahead = heel ? 0.02f : sole ? -0.24f : flick ? -0.16f : -0.10f - 0.10f * high, wide = (flick ? 0.40f : heel ? 0.25f : 0.27f + 0.05f * Math.min(1, Math.abs(off))) + 0.22f * high, turnS = body + clamp(off, -0.5f, 0.5f) * (front ? 0.5f : 0);
        float px = a.x + (bx * ahead - qx * wide) * k, pz = a.z + (bz * ahead - qz * wide) * k;
        if (n < -5) {
            if (!stand) { stand = true; ox[sf] = fx[sf]; oz[sf] = fz[sf]; oy[sf] = fy[sf]; oyaw[sf] = yaw[sf]; lpitch[sf] = pitch[sf]; from = i; ox[kf] = fx[kf]; oz[kf] = fz[kf]; oy[kf] = fy[kf]; oyaw[kf] = yaw[kf]; lpitch[kf] = pitch[kf]; }
            float q = clamp((i - from + 1f) / Math.max(1, a.at - 5 - from), 0, 1), e = q * q * (3 - 2 * q);
            set(sf, mix(ox[sf], px, e), oy[sf] * (1 - q) * (1 - q) + 0.13f * sin(PI * q), mix(oz[sf], pz, e), mix(lpitch[sf], -0.18f, Math.min(1, q * 1.5f)), oyaw[sf] + wrap(turnS - oyaw[sf]) * e);
        } else if (stand) {
            // It leaves the ground once the body has gone past it.
            float hx = t.x(i) - px, hz = t.z(i) - pz, gone = hyp(hx, hz), up = n < 2 ? 0 : Math.max(ease(5, 17, n) * (0.5f + 0.5f * pw), ease(0.40f * k, 0.62f * k, gone)), trail = Math.max(0, gone - 0.62f * k) / Math.max(0.1f, gone);
            loose = up > 0.25f;
            set(sf, px + bx * 0.10f * up + hx * trail, up * up * 0.14f, pz + bz * 0.10f * up + hz * trail, mix(-0.18f * (1 - ease(-5, -3, n)), 1.0f, up), turnS);
        }
        // How much of a swing it is, for the trunk and the arms.
        float big = how == Touch.LACES || how == Touch.INSTEP ? pw : how == Touch.CHIP ? 0.35f : how == Touch.TOE ? 0.4f : how == Touch.INSIDE ? 0.25f + 0.35f * pw : how == Touch.OUTSIDE && !flick ? 0.8f * pw : 0.1f;
        // The other one draws back, comes through and lands ahead.
        if (stand) {
            float full = how == Touch.LACES || how == Touch.INSTEP ? pw * (1 - 0.35f * clamp(ab / 60, 0, 1)) : how == Touch.INSIDE ? 0.15f * pw : 0.75f * pw;
            keys(heel ? BACK : sole ? DRAG : flick ? FLICK : how == Touch.TOE ? JAB : how == Touch.CHIP ? SCOOP : PLACE, n);
            System.arraycopy(key, 0, keep, 0, 5);
            boolean plain = how == Touch.LACES || how == Touch.INSTEP || how == Touch.INSIDE || how == Touch.OUTSIDE && !flick;
            if (plain) { keys(DRIVE, n); for (int c0 = 1; c0 < 5; c0++) keep[c0] = mix(keep[c0], key[c0], full); }
            // Where the ankle is when that part of the foot touches the ball.
            float fore = heel ? -0.075f : how == Touch.TOE ? 0.175f : how == Touch.CHIP ? 0.13f : flick ? 0.09f : 0.085f * (1 - 0.35f * clamp(ab / 90, 0, 1)), inner = heel ? 0 : 0.048f * sin(at * PI / 180), reach = how == Touch.CHIP ? 0.075f : Ball.R;
            float cx, cz, low = heel ? 0.05f : how == Touch.CHIP ? 0.01f : how == Touch.INSIDE ? 0.045f : 0.06f;
            if (sole) { cx = a.x - bx * 0.05f * k; cz = a.z - bz * 0.05f * k; low = 0.20f; }
            else {
                // The inside of a right foot is on its left.
                float ix = -cos(to) * d, iz = -sin(to) * d;
                cx = a.x - a.dx * reach - (sin(to) * fore + ix * inner) * k; cz = a.z - a.dz * reach - (-cos(to) * fore + iz * inner) * k;
            }
            float lift = high * ease(-9, -1, n) * (1 - ease(4, 18, n)), in = ease(-17, -9, n);
            // A leg swings from the hip: drawn back behind the body, and through after the ball.
            float share = !front || flick ? 0 : n < 0 ? 0.45f : 0.35f, sx = a.dx * (1 - share) + bx * share, sz = a.dz * (1 - share) + bz * share, sl = hyp(sx, sz) + 0.01f;
            if (sl < 0.5f) { sx = a.dx; sz = a.dz; sl = 1; }
            float al = keep[1] * k, y = (keep[2] * (n > 0 ? 1 - 0.55f * Math.min(1, high) : 1) * k + low * k * (1 - ease(8, 16, n))) + lift, toe = keep[3], hd = body + wrap(to - body) * keep[4];
            if (y < 0) y = 0;
            float x = cx + sx / sl * al, z = cz + sz / sl * al;
            float land = heel || sole ? 4 : 7;
            if (n > land) {
                // Comes down in front of the body wherever that has got to.
                float q = ease(land, 16, n), vx = t.vx(i), vz = t.vz(i), v = hyp(vx, vz) + 0.3f, lx = t.x(a.at + 17) + vx / v * 0.30f * k + qx * 0.05f, lz = t.z(a.at + 17) + vz / v * 0.30f * k + qz * 0.05f;
                x = mix(x, lx, q); z = mix(z, lz, q);
            }
            // What was planted for the last stride stays until it pushes off.
            if (n < -9) set(kf, mix(ox[kf], x, in), oy[kf] * (1 - ease(-17, -13, n)) + y * in, mix(oz[kf], z, in), mix(lpitch[kf], toe, in), oyaw[kf] + wrap(hd - oyaw[kf]) * in);
            else set(kf, x, y, z, toe, hd);
        }
        if (stand && n >= 17) {
            // The kicking foot is down: the run goes on from it, and the other leg follows through.
            stand = loose = false;
            for (int q = 0; q < 2; q++) { fx[q] = put[q][0]; fy[q] = put[q][1]; fz[q] = put[q][2]; yaw[q] = put[q][4]; pitch[q] = put[q][3]; air[q] = false; u[q] = 0; put[q][5] = 0; }
            going = true; phase = 0.02f - kf * 0.5f;
            lift(sf); since[sf] = 0.52f; stride[sf] = true; stride[kf] = false;
        }
        // Trunk and arms, and most of the way of the foot, as in people who were recorded kicking footballs.
        Clip[] kicks = Clip.of(Clip.KICK);
        Clip real = kicks[Math.abs(id * 3 + a.at) % kicks.length];
        real.at(real.hit + n * DT * Clip.RATE * (0.95f + 0.2f * pw), d < 0, swing.v);
        // The trunk goes some of the way round with the leg.
        swing.way = body + (front ? clamp(off, -1.2f, 1.2f) * 0.45f : 0);
        swing.trunk = ease(-18, -9, n) * (1 - ease(13, 25, n)) * (front ? 0.40f + 0.55f * big : 0.12f) * (1 - 0.8f * Math.min(1, high * 1.5f)); swing.arms = ease(-18, -9, n) * (1 - ease(13, 25, n)) * (front ? 0.5f + 0.5f * big : 0.35f);
        keys(SWING, n);
        float w = ease(-17, -11, n) * (1 - ease(17, 26, n)), m = front ? 0.35f + 0.65f * big : 0.15f;
        int ka = d > 0 ? RARM : LARM, oa = d > 0 ? LARM : RARM;
        g[UP] = mix(g[UP], key[1] * k, w); g[YAW] = mix(g[YAW], (key[2] * m + 0) * d, w); g[PITCH] = mix(g[PITCH], key[3] * m, w); g[ROLL] = mix(g[ROLL], key[4] * d * m - high * 0.55f * d * ease(-8, 0, n) * (1 - ease(4, 16, n)), w); g[BEND] = mix(g[BEND], key[5] * m, w); g[TWIST] = mix(g[TWIST], key[6] * m * d, w); g[SIDE] = mix(g[SIDE], key[7] * d * m + high * 0.2f * d, w);
        g[NOD] = mix(g[NOD], key[8], w); // A look at who it is for, before the eyes go to the ball.
        float glance = ease(-17, -13, n) * (1 - ease(-8, -4, n));
        g[LOOK] = mix(g[LOOK], n < 5 ? wrap(goes - f) * 0.3f : g[LOOK], w); g[LOOK] = mix(g[LOOK], clamp(wrap(goes - f), -1.3f, 1.3f), glance * (heel || sole ? 0.9f : 0.7f)); g[NOD] = mix(g[NOD], 0.05f, glance * 0.7f);
        strain = ease(-10, -2, n) * (1 - ease(2, 10, n)); reachFoot = kf;
        if (strain > 0.05f) fall = -0.98f * strain;
        g[YAW] += round * ease(-15, -4, n) * (1 - ease(6, 22, n));
        if (heel) { g[BEND] += 0.16f * w; g[TWIST] += d * 0.22f * w; }
        if (sole) { g[UP] -= 0.03f * k * w; g[BEND] += 0.10f * w; }
        if (how == Touch.CHIP) g[BEND] -= 0.10f * w * ease(-3, 3, n);
        for (int j = 0; j < 4; j++) { float s = j == 1 ? 0.35f + 0.65f * m : m; g[ka + j] = mix(g[ka + j], j == 3 ? key[9 + j] : key[9 + j] * s, w); g[oa + j] = mix(g[oa + j], j == 3 ? key[13 + j] : key[13 + j] * s, w); }
        rate = 0.55f;
    }

    /** One leg: how far it has swung from hanging straight down forwards and up past level, 0 to 3, or backwards below 0; and how long it is, of all it could be. */
    private void swung(Track t, int i, float f, int s, float way, float len, float toes, float w) {
        float l = (thigh + shin) * len, side = hipX * (s == 0 ? 1 : -1), h = hipY + flyY;
        set(s, t.x(i) + sin(f) * sin(way) * l + cos(f) * side, Math.max(0, h - cos(way) * l - ankle), t.z(i) - cos(f) * sin(way) * l + sin(f) * side, toes, f);
        put[s][5] = w;
        if (w > 0.9f) { fx[s] = lx[s] = ox[s] = put[s][0]; fz[s] = lz[s] = oz[s] = put[s][2]; fy[s] = 0; air[s] = false; yaw[s] = f; pitch[s] = 0; }
    }

    /** Lying in the air: over one's own head with the back to goal, one leg after the other; or diving forward with a heel coming over the back. Then down by one's own weight, and up again. */
    private void flung(Track t, Act a, int i, float f) {
        float n = i - a.at, d = a.side < 0 ? -1 : 1, up = clamp((n - (over(a) ? 78 : 66)) / 46, 0, 1);
        boolean over = over(a);
        int kf = d > 0 ? 0 : 1, sf = 1 - kf;
        aloft = n > -12 && up < 0.2f;
        if (up > 0) { rise(t, i, f, up, d, 0, over ? -1.40f : 1.35f, over ? 0.30f : -0.05f); fall = 1 - ease(0, 0.28f, up); rate = 0.4f; return; }
        float off = over ? -13 : -9, lie = ease(off - 1, over ? -1 : 1, n), leave = ease(off - 1, off + 4, n);
        // Knees first, then up off the ground.
        g[UP] = -0.17f * k * ease(-17, off - 1, n) * (1 - ease(off - 1, off + 3, n)); g[YAW] = g[TWIST] = g[SIDE] = g[ROLL] = 0;
        g[PITCH] = mix(g[PITCH], over ? -1.36f : 1.12f, lie);
        g[BEND] = mix(g[BEND], over ? 0.24f : -0.22f, lie); g[NOD] = mix(g[NOD], over ? 0.35f : -0.45f, lie); g[LOOK] = mix(g[LOOK], 0, lie);
        float hips = clamp(a.y - (over ? 0.76f : 0.44f) * k, 0.72f * k, 1.30f * k) - hipY, T = -off * DT, v = hips / T - Ball.GRAV * T / 2, s = n * DT;
        if (n >= off) { fly = true; flyY = Math.max(0.20f * k - hipY, hips + v * s - Ball.GRAV * s * s / 2); }
        rate = 0.72f;
        float then = ease(6, 26, n);
        if (over) {
            // The other leg goes up first and comes down as this one passes it.
            float w1 = n < -5 ? 1.95f * ease(-13, -5, n) : mix(1.95f, 0.75f, ease(-5, 5, n)), w2 = 2.75f * ease(-9, 0, n) * (1 - 0.12f * ease(0, 6, n));
            swung(t, i, f, sf, mix(w1, 1.05f, then), mix(0.80f, 0.72f, then), mix(0.6f - 1.3f * w1 / 1.95f, -0.5f, then), leave);
            swung(t, i, f, kf, mix(w2, 1.25f, then), mix(mix(0.72f, 0.92f, ease(-5, 0, n)), 0.74f, then), mix(0.6f - 2.8f * w2 / 2.75f, -0.6f, then), leave);
            float q = ease(-15, -7, n);
            both(mix(g[RARM], mix(0.25f, -0.55f, then), q), mix(g[RARM + 1], mix(1.25f, 0.80f, then), q), 0.1f, mix(g[RARM + 3], mix(0.35f, 0.55f, then), q));
        } else {
            float w1 = -1.25f * ease(-9, 1, n), w2 = -2.1f * ease(-9, 0, n);
            swung(t, i, f, sf, mix(w1, -1.45f, then), mix(0.78f, 0.95f, then), mix(0.5f + 1.3f * ease(-9, 1, n), 1.7f, then), leave);
            swung(t, i, f, kf, mix(w2, -1.45f, then), mix(mix(0.80f, 0.56f, ease(-7, 0, n)), 0.95f, then), mix(0.5f + 2.2f * ease(-9, 0, n), 1.7f, then), leave);
            float q = ease(-12, -2, n);
            both(mix(g[RARM], mix(0.9f, 1.9f, then), q), mix(g[RARM + 1], mix(0.95f, 0.45f, then), q), 0.1f, mix(g[RARM + 3], mix(0.6f, 0.9f, then), q));
        }
        if (n > -7 && n < 6) {
            // This is where the ball is.
            float w = ease(-7, 0, n) * (1 - ease(0, 6, n)), bx = a.x - (over ? a.dx * 0.18f : 0) * k, bz = a.z - (over ? a.dz * 0.18f : 0) * k, by = a.y + (over ? 0.02f : -0.19f) * k - ankle;
            put[kf][0] = mix(put[kf][0], bx, w); put[kf][1] = mix(put[kf][1], by, w); put[kf][2] = mix(put[kf][2], bz, w);
        }
        fall = n > -12 && n < 3 ? -1 : ease(2, 6, n);
    }
    private static boolean over(Act a) { return a.touch.form == Touch.OVERHEAD; }

    private boolean stand, loose;
    private int from;

    private void set(int s, float x, float y, float z, float toes, float turn) { float[] q = put[s]; q[0] = x; q[1] = y; q[2] = z; q[3] = toes; q[4] = turn; q[5] = 1; }

    /** Makes a stride come out so that a foot is on its way through when the ball gets there. */
    private void meet(Act a, int i, float f) {
        int left = a.at - i;
        if (left < 0) return;
        if (left >= before(a) - 1 || a.side == 0) {
            // Whichever foot will be closer to the middle of its swing.
            float q = table(V, FREQ, sp), h = frac(phase + q * left * DT), r0 = Math.abs(wrap((h - 0.84f) * 2 * PI)), r1 = Math.abs(wrap((h + 0.5f - 0.84f) * 2 * PI));
            a.side = r0 < r1 ? 1 : -1;
            if (a.kind == Act.TRAP && a.touch != null) {
                // The ball comes from there, seen from the body: the inside of one foot if hip and knee allow it, or the outside of the other.
                Touch m = a.touch;
                float r = wrap(m.face - f), best = 1e9f, y = a.y;
                for (int d = -1; d <= 1; d += 2) for (int o = 0; o < 3; o++) {
                    float at = o == 0 ? 88 : o == 1 ? 62 : -72, turn = wrap(r + at * PI / 180 * d) * d, c = Math.max(0, Math.max(turn - 1.25f, -0.5f - turn)) + o * 0.09f + 0.12f * Math.abs(turn - 0.5f) + (d == a.side ? 0 : 0.10f);
                    if (o == 2 && m.hard > 0.7f) c -= 0.15f;
                    if (c < best) { best = c; m.foot = d; m.at = at; m.how = o == 2 ? Touch.OUTSIDE : Touch.INSIDE; }
                }
                a.side = m.foot;
                if (y > 0.58f) m.how = Touch.THIGH;
                else if (y > 0.30f) { m.how = Touch.LACES; m.at = 0; }
                else if (Math.abs(r) < 0.7f && y < 0.2f && m.hard < 0.34f) m.how = Touch.SOLE;
                // From behind: it is taken along in the stride.
                else if (Math.abs(r) > 2.1f) { m.how = Touch.INSTEP; m.at = 25; }
            }
        }
        if (going && left > 0) {
            float q = table(V, FREQ, sp), h = phase + (a.side > 0 ? 0 : 0.5f) + q * left * DT, e = wrap((0.86f - h) * 2 * PI) / (2 * PI);
            hurry = clamp(1 + e / (q * left * DT), 0.70f, 1.45f);
        }
    }

    /** A foot goes to the ball and comes back into its stride. */
    private void touch(Act a, int i, float f) {
        float n = i - a.at, d = a.side < 0 ? -1 : 1;
        int s = d > 0 ? 0 : 1;
        boolean light = a.kind == Act.NUDGE, block = a.kind == Act.BLOCK;
        float w = light ? ease(-6, -1, n) * (1 - ease(1, 6, n)) : block ? ease(-11, -1, n) * (1 - ease(3, 13, n)) : ease(-10, -2, n) * (1 - ease(2, 10, n));
        float yw = f + (light ? -d * 0.1f : d * 1.0f), reach = light ? 0.20f : 0.12f, bx = a.x - sin(f) * reach * k, bz = a.z + cos(f) * reach * k, h = Math.max(0, a.y - 0.06f) + (light ? 0.02f : 0.04f), toe = light ? 0.35f : -0.15f;
        if (light) {
            // Straight on with the laces, to one side with the outside of the foot on that side or the inside of the other.
            float goes = (float) Math.atan2(a.dx, -a.dz), r = clamp(wrap(goes - f), -1.4f, 1.4f), at = r * d > 0.12f ? -Math.min(62, r * d * 90) : r * d < -0.12f ? Math.min(80, -r * d * 95) : -10;
            yw = f + r + at * PI / 180 * d;
            float fore = 0.085f, inner = 0.045f * sin(at * PI / 180), on = n > 0 ? Math.min(0.12f, n * 0.03f) : n * 0.025f;
            bx = a.x + a.dx * (on - Ball.R) - (sin(yw) * fore - cos(yw) * d * inner) * k; bz = a.z + a.dz * (on - Ball.R) - (-cos(yw) * fore - sin(yw) * d * inner) * k;
            toe = mix(0.45f, 0.1f, Math.abs(at) / 80); h = 0.05f * k;
        } else if (!block && a.touch != null) {
            Touch t = a.touch;
            float from = t.face, give = n > 0 ? Math.min(0.10f, n * 0.02f) : 0, dx = sin(from), dz = -cos(from);
            if (t.how == Touch.THIGH) { yw = f + d * 0.1f; bx = a.x - sin(f) * 0.12f * k; bz = a.z + cos(f) * 0.12f * k; h = Math.max(0.26f, a.y - 0.37f - give * 0.8f); toe = 0.7f; }
            else if (t.how == Touch.SOLE) { yw = f + d * 0.15f; bx = a.x - sin(f) * 0.05f * k; bz = a.z + cos(f) * 0.05f * k; h = 0.20f * k; toe = -0.2f; }
            else if (t.how == Touch.LACES) { yw = f + d * 0.15f; bx = a.x - sin(yw) * 0.19f * k; bz = a.z + cos(yw) * 0.19f * k; h = Math.max(0.03f, a.y - Ball.R - 0.10f - give); toe = 0.30f; }
            else {
                boolean along = t.how == Touch.INSTEP;
                float to = along ? f : from, fore = 0.075f, inner = 0.047f * sin(t.at * PI / 180), nx = along ? sin(f) : dx, nz = along ? -cos(f) : dz;
                yw = to + t.at * PI / 180 * d;
                bx = a.x - nx * (Ball.R + (along ? 0 : give)) - (sin(yw) * fore - cos(yw) * d * inner) * k; bz = a.z - nz * (Ball.R + (along ? 0 : give)) - (-cos(yw) * fore - sin(yw) * d * inner) * k;
                h = Math.max(0.05f, a.y - 0.07f); toe = t.how == Touch.OUTSIDE ? 0.25f : 0;
            }
        }
        set(s, bx, h, bz, toe, yw);
        put[s][5] = w;
        if (light) { g[NOD] = mix(g[NOD], 0.45f, w); return; }
        float q = block ? 1 : 0.6f;
        g[UP] -= (block ? 0.12f : 0.045f) * k * w; g[BEND] += 0.10f * w; g[NOD] = mix(g[NOD], 0.5f, w); g[ROLL] -= d * 0.10f * w; 
        for (int j = RARM; j <= LARM; j += 4) { g[j + 1] = mix(g[j + 1], 0.75f, w * q); g[j + 3] = mix(g[j + 3], 0.7f, w * q); g[j] = mix(g[j], -0.05f, w * q); }
    }

    private void chest(Act a, int i) {
        float n = i - a.at, w = ease(-12, -1, n) * (1 - ease(4, 16, n));
        g[PITCH] = mix(g[PITCH], -0.16f, w); g[BEND] = mix(g[BEND], -0.34f, w); g[UP] -= 0.05f * k * w; g[NOD] = mix(g[NOD], 0.55f, w);
        for (int j = RARM; j <= LARM; j += 4) { g[j] = mix(g[j], -0.35f, w); g[j + 1] = mix(g[j + 1], 1.05f, w); g[j + 3] = mix(g[j + 3], 0.9f, w); }
        rate = 0.45f;
    }

    /** Off the ground: hips follow a throw's path, and the feet hang from them. */
    private boolean fly;
    private float flyY;

    private void header(Track t, Act a, int i, float f) {
        float n = (i - a.at) * DT, need = a.y - 1.67f * k, h = Math.max(0.03f, need), up = (float) Math.sqrt(2 * h / Ball.GRAV);
        float arch = ease(-up - 0.02f, -0.07f, n) * (1 - ease(-0.05f, 0.02f, n)), snap = ease(-0.06f, 0.015f, n) * (1 - ease(0.08f, 0.35f, n)), w = ease(-up - 0.14f, -up, n) * (1 - ease(up, up + 0.2f, n));
        // Gather before the leap.
        g[UP] -= 0.10f * k * ease(-up - 0.16f, -up - 0.05f, n) * (1 - ease(-up - 0.05f, -up + 0.03f, n)) + 0.09f * k * ease(up - 0.02f, up + 0.06f, n) * (1 - ease(up + 0.06f, up + 0.28f, n));
        if (need < 0) { g[UP] += Math.max(-0.3f, need * 0.6f) * w; g[BEND] += -need * 0.7f * w; }
        g[BEND] += -0.34f * arch + 0.42f * snap; g[PITCH] += -0.12f * arch + 0.10f * snap; g[NOD] = mix(g[NOD], -0.22f * arch + 0.38f * snap, w);
        float turn = wrap((float) Math.atan2(a.dx, -a.dz) - f);
        g[TWIST] += clamp(turn, -0.7f, 0.7f) * 0.6f * snap;
        for (int j = RARM; j <= LARM; j += 4) { g[j] = mix(g[j], 0.75f * arch - 0.35f * snap + 0.15f, w); g[j + 1] = mix(g[j + 1], 0.95f - 0.25f * snap, w); g[j + 2] = mix(g[j + 2], 0.1f, w); g[j + 3] = mix(g[j + 3], 1.25f, w); }
        rate = 0.5f;
        if (need > 0.05f && n >= up && n < up + DT * 1.01f && sp > 0.5f) { for (int s = 0; s < 2; s++) { air[s] = false; u[s] = 0; } going = true; phase = 0.02f - 0.5f; }
        if (need > 0.05f && n > -up && n < up) {
            fly = true;
            flyY = h - 0.5f * Ball.GRAV * n * n;
            float q = (n + up) / (2 * up), kn = (1 - ease(0.3f, 0.75f, q)), back = ease(0.05f, 0.45f, q) * (1 - ease(0.55f, 1, q)), reach = 0.13f * ease(0.6f, 1, q), leave = ease(0, 0.17f, n + up + DT);
            hang(t, i, f, 0, mix(0.10f, -0.05f, ease(0, 0.4f, q)) - 0.36f * back + 0.10f * ease(0.6f, 1, q), 0.10f, -0.86f + 0.34f * back - reach, mix(0.6f, 0.15f, reach / 0.13f) + 0.5f * back, leave);
            hang(t, i, f, 1, 0.18f * kn - 0.24f * back + 0.04f, 0.10f, -0.85f + 0.36f * kn + 0.14f * back - reach, mix(0.7f, 0.15f, reach / 0.13f), leave);
        }
    }

    /** Puts a foot a given way from the hips: forward, out, and up from them. */
    private void hang(Track t, int i, float f, int s, float on, float side, float down, float toes, float w) {
        float d = s == 0 ? 1 : -1, wx = fx[s], wz = fz[s], wy = air[s] ? fy[s] : 0;
        fx[s] = t.x(i) + (sin(f) * on + cos(f) * side * d) * k; fz[s] = t.z(i) + (-cos(f) * on + sin(f) * side * d) * k;
        fy[s] = Math.max(0, hipY + flyY + g[UP] * (flyY == 0 ? 1 : 0) + down * hipY); air[s] = true; u[s] = 0.9f; du[s] = 0.1f; yaw[s] = f + d * 0.1f; pitch[s] = toes;
        lx[s] = ox[s] = fx[s]; lz[s] = oz[s] = fz[s]; oy[s] = 0; lyaw[s] = oyaw[s] = yaw[s]; round[s] = 0;
        set(s, fx[s], fy[s], fz[s], toes, yaw[s]);
        // Leaving the ground, the foot peels off from where it stood.
        if (w < 1) { put[s][5] = w; fx[s] = lx[s] = ox[s] = wx; fz[s] = lz[s] = oz[s] = wz; fy[s] = wy; }
    }

    /** Down on one hip, the leading leg through the ball. */
    private void slide(Track t, Act a, int i, float f) {
        float n = i - a.at, d = a.side < 0 ? -1 : 1, down = ease(-15, -4, n), up = clamp((n - 40) / 44, 0, 1);
        int s = d > 0 ? 0 : 1;
        if (up <= 0) {
            g[UP] = mix(g[UP], -(hipY - 0.17f * k), down); g[PITCH] = mix(g[PITCH], -0.95f, down); g[ROLL] = mix(g[ROLL], -d * 0.42f, down); g[BEND] = mix(g[BEND], 0.42f, down); g[NOD] = mix(g[NOD], 0.35f, down);
            int in = d > 0 ? LARM : RARM, o = d > 0 ? RARM : LARM;
            g[in] = mix(g[in], -0.85f, down); g[in + 1] = mix(g[in + 1], 0.55f, down); g[in + 3] = mix(g[in + 3], 0.25f, down); g[o] = mix(g[o], 0.4f, down); g[o + 1] = mix(g[o + 1], 1.2f, down); g[o + 3] = mix(g[o + 3], 0.5f, down);
            float x = t.x(i), z = t.z(i), sF = sin(f), cF = cos(f), fold = ease(10, 34, n);
            set(s, x + (sF * mix(0.88f, 0.62f, fold) + cF * d * 0.05f) * k, 0.05f * down, z + (-cF * mix(0.88f, 0.62f, fold) + sF * d * 0.05f) * k, 0.55f, f + d * 0.3f); put[s][5] = down;
            set(1 - s, x + (sF * 0.30f - cF * d * 0.22f) * k, 0.03f, z + (-cF * 0.30f - sF * d * 0.22f) * k, 0.8f, f - d * 0.9f); put[1 - s][5] = down;
            for (int q = 0; q < 2; q++) if (down > 0.98f) { fx[q] = put[q][0]; fz[q] = put[q][2]; fy[q] = 0; yaw[q] = put[q][4]; air[q] = false; }
            // Down on the grass, it is the grass that stops them.
            fall = ease(0, 3, n);
        } else if (up < 1) { rise(t, i, f, up, -d, -0.42f, -0.95f, 0.42f); fall = 1 - ease(0, 0.28f, up); }
        rate = 0.4f;
    }

    private static final float[] RISE = {0, 0.30f, 0.62f, 1}, HEIGHT = {0.20f, 0.36f, 0.50f, 0.93f};
    private final float[] curve = new float[4];
    private float along(float a, float b, float c0, float d, float x) { curve[0] = a; curve[1] = b; curve[2] = c0; curve[3] = d; return table(RISE, curve, x); }

    /** Up from the ground, 0 to 1: over on to the hands, a knee under the body, the other foot down, and then the legs do it. side is where they lie, 1 on their right. */
    private void rise(Track t, int i, float f, float u, float side, float roll, float pitch, float bend) {
        float e = u * u * (3 - 2 * u) * 0.5f + u * 0.5f, x = t.x(i), z = t.z(i), sF = sin(f), cF = cos(f);
        g[UP] = table(RISE, HEIGHT, e) * hipY / 0.93f - hipY; g[ROLL] = along(roll, roll * 0.62f, 0.18f * side, 0, e); g[PITCH] = along(pitch, 0.55f, 0.62f, 0.04f, e); g[BEND] = along(bend, 0.50f, 0.42f, 0.06f, e);
        g[TWIST] = along(0, 0.35f * side, 0.15f * side, 0, e); g[YAW] = 0; g[SIDE] = along(0, -0.12f * side, 0, 0, e); g[NOD] = along(0, 0.15f, -0.1f, 0.1f, e); g[LOOK] = 0;
        int near = side > 0 ? 0 : 1, q = near == 0 ? RARM : LARM, o = near == 0 ? LARM : RARM;
        // The hand on the low side presses the ground away, the other goes from the ground to the knee.
        g[q] = along(0.8f, 0.95f, 0.75f, 0.05f, e); g[q + 1] = along(0.6f, 0.45f, 0.20f, 0.14f, e); g[q + 2] = 0.1f; g[q + 3] = along(0.7f, 0.35f, 0.45f, 0.35f, e);
        g[o] = along(0.9f, 1.15f, 0.85f, 0.05f, e); g[o + 1] = along(0.2f, 0.10f, 0.15f, 0.14f, e); g[o + 2] = 0.1f; g[o + 3] = along(0.9f, 0.40f, 0.85f, 0.35f, e);
        float stand = ease(0.66f, 0.98f, e);
        for (int s = 0; s < 2; s++) {
            boolean low = s == near;
            float d = s == 0 ? 1 : -1, on = low ? along(0.10f, -0.32f, -0.42f, -0.06f, e) : along(0.45f, 0.40f, 0.24f, 0.04f, e), out = low ? 0.10f : along(0.05f, 0.16f, 0.17f, 0.13f, e), y = low ? along(0.05f, 0.03f, 0.03f, 0, e) + 0.10f * sin(PI * stand) : along(0.12f, 0.06f, 0, 0, e), to = low ? along(0.9f, 1.25f, 1.1f, 0, e) : along(0.5f, 0.1f, 0, 0, e);
            set(s, x + (sF * on + cF * out * d) * k, y, z + (-cF * on + sF * out * d) * k, to, f + d * 0.16f);
            // From wherever the leg lay, not all at once.
            for (int j = 0; j < 5; j++) put[s][j] = held[s][j] + (j == 4 ? wrap(put[s][j] - held[s][j]) : put[s][j] - held[s][j]) * 0.13f;
            fx[s] = put[s][0]; fz[s] = put[s][2]; fy[s] = 0; air[s] = false; yaw[s] = put[s][4]; this.pitch[s] = Math.min(0.5f, to);
        }
    }

    private float limp, slow;
    private final float[][] lastKnee = new float[2][3];
    private final float[][] lastFoot = new float[2][9];
    private final float[][] held = new float[2][5];

    /** How far the body is let go, to fall and land by its own weight. */
    public float fall;

    // ---- The keeper --------------------------------------------------------------------------------------------

    /** The leap itself, hips and lean, is on the track; here the limbs go with it. */
    private void save(Track t, Act a, int i, float f) {
        float hipUp = t.hip(i), roll = t.roll(i), hand = t.hand(i);
        // side: 1 when the ball is on the keeper's own right.
        float side = (a.x - t.x(Math.max(0, a.at - 40))) * cos(f) + (a.z - t.z(Math.max(0, a.at - 40))) * sin(f) >= 0 ? 1 : -1;
        open = Math.max(open, 1 - ease(40, 70, i - a.at));
        if (begin(t, a, i, f, 9, a.kind == Act.CATCH ? 1.2f : 9, Stunt.SAVE)) { reaching = 0; return; }
        if (a.kind == Act.DIVE) { if (i < a.at) g[UP] = Math.max(-0.14f, t.hip(i)) * k; reaching = 0; return; }
        if (a.kind == Act.CATCH) {
            float w = hand, low = ease(1.3f, 0.3f, a.y) * (1 - ease(12, 46, i - a.at));
            g[UP] = hipUp * k; g[BEND] = mix(g[BEND], 0.10f + 0.75f * low, w); g[PITCH] = mix(g[PITCH], 0.45f * low, w); g[NOD] = mix(g[NOD], 0.2f, w);
            // A jump is as quick as gravity has it; bending down takes its time.
            rate = Math.abs(hipUp) > 0.05f ? 0.75f : 0.35f;
            if (hipUp > 0.012f) leave(t, i, f, hipUp, 0.10f);
            return;
        }
        if (roll < 0.004f && hipUp > -0.2f) { g[UP] = hipUp * k; return; }
        rate = 0.6f;
        fall = t.loose(i);
        if (fall < 1 && i > a.at + 30) { rise(t, i, f, clamp(1 - roll / 1.5f, 0, 1), side, 1.5f * side, 0.10f, 0.25f); return; }
        float flat = clamp(roll / 1.25f, 0, 1), down = fall > 0 ? ease(8, 30, i - a.at) : 0, press = ease(0, 0.30f, roll) * (1 - ease(0.35f, 0.75f, roll));
        g[UP] = hipUp * k; g[ROLL] = roll * side; g[PITCH] = 0.16f * press + 0.05f; g[BEND] = mix(0.18f, -0.10f, flat) + 0.24f * down; g[SIDE] = mix(-0.16f * press, 0.12f, flat) * side * (1 - down); g[TWIST] = mix(0.10f, -0.22f, flat) * side; g[YAW] = 0.10f * side * flat; g[NOD] = -0.35f * down; g[LOOK] = 0.35f * side * (1 - flat);
        both(0.6f, 0.4f + 1.9f * flat, 0, 0.5f * (1 - flat) + 0.12f);
        if (fall > 0) {
            // The ball is caught or gone: in to the chest with it, or arms out long to land on.
            float n = i - a.at, in = a.power > 0.9f ? ease(2, 16, n) : 0;
            reaching = 1 - ease(0, 9, n);
            both(mix(mix(0.6f, 1.15f, down), 0.85f, in), mix(mix(2.3f, 1.5f, down), 0.12f, in), 0.75f * in, mix(mix(0.15f, 0.55f, down), 1.75f, in));
        }
        int near = side > 0 ? 0 : 1;
        for (int s = 0; s < 2; s++) {
            boolean n = s == near;
            // The leg nearer the ball drives and is left behind long and straight; the other knee comes up and across to give the lift.
            float d = s == 0 ? 1 : -1, on = n ? mix(0.02f, -0.12f, flat) + 0.22f * down : mix(0.16f, 0.40f, flat) - 0.06f * down, len = n ? mix(0.98f, 0.95f, flat) - 0.25f * down : mix(0.86f, 0.62f, flat) - 0.04f * down, wide = n ? mix(0.16f, 0.06f, flat) : mix(0.20f, 0.02f, flat) + 0.06f * down;
            float cr = cos(roll * side), sr = sin(roll * side), lat = d * wide, vx = lat * cr - len * hipY * sr / k, vy = -lat * sr - len * hipY * cr / k;
            float x = t.x(i) + (cos(f) * vx + sin(f) * on) * k, z = t.z(i) + (sin(f) * vx - cos(f) * on) * k, y = Math.max(0.02f, hipY + hipUp * k + vy * k), w = n ? ease(0.36f, 0.62f, roll) : ease(0.03f, 0.34f, roll);
            set(s, x, y, z, n ? 1.15f : 0.7f, f + d * 0.2f);
            put[s][5] = w;
            if (n && w < 1) pitch[s] = Math.max(pitch[s], 0.9f * ease(0.10f, 0.40f, roll));
            if (w > 0.95f) { fx[s] = x; fz[s] = z; fy[s] = 0; air[s] = false; yaw[s] = f; pitch[s] = 0; }
        }
    }

    /** Straight up off both feet. */
    private void leave(Track t, int i, float f, float up, float wide) {
        fly = true; flyY = 0;
        for (int s = 0; s < 2; s++) hang(t, i, f, s, 0.02f, wide, -0.96f + Math.min(0.1f, up * 0.3f), Math.min(0.7f, up * 6), Math.min(1, 0.08f + up * 11));
        flyY = 0;
    }

    // ---- Whole movements ---------------------------------------------------------------------------------------

    /** Above another: which bone each hangs from. */
    private static final int[] FROM = {-1, P, S, C, Body.NECK, C, Body.CLAV, Body.UARM, Body.FARM, P, Body.THIGH, Body.SHIN, Body.FOOT, C, L + Body.CLAV, L + Body.UARM, L + Body.FARM, P, L + Body.THIGH, L + Body.SHIN, L + Body.FOOT, Body.HAND, Body.FINGERS, L + Body.HAND, Body.FINGERS + 2};
    /** The movement being made, the act it is made for, which way round, the way it faces, where it began and how far from the ball it would have ended. */
    private Stunt stunt;
    private Act stuntFor;
    private boolean turned0;
    private float stuntWay, stuntX, stuntZ, stuntPace, endWay;
    private final float[] miss = new float[3], over = new float[2], moment = new float[Stunt.W];
    private int stuntFrom, stuntAt, stuntEnd;
    /** How much of the body it has, and how far the change from the last attitude to this one has got. */
    private float whole, melt = 1;
    private final float[][] had = new float[Body.BONES][9], drawn = new float[Body.BONES][9];
    private final float[] hadAt = new float[3], drawnAt = new float[3];
    /** Where a movement has left somebody who by the plan is elsewhere: they walk it off. */
    private float shiftX, shiftZ, dropY;

    /** Begins the movement of a kind that needs the least help to get to the ball, or says that none would do. way is how the body is to face, or 9 for as it likes. */
    private boolean begin(Track t, Act a, int i, float f, float way, float worst, int... kinds) {
        if (stuntFor == a) return stunt != null;
        boolean late = i > a.at - 5;
        if (refused == a || late && !settle) return false;
        // On from wherever the last movement has got to.
        if (stunt != null && whole > 0.05f) { shiftX = drawnAt[0] - t.x(i); shiftZ = drawnAt[2] - t.z(i); }
        Stunt best = null;
        boolean turned = false;
        float least = worst, bw = 0, bp = 1;
        int bf = 0;
        for (int kind : kinds) for (Stunt c : Stunt.of(kind)) for (int m = 0; m < 2; m++) {
            if (a.kind == Act.CATCH && c.down) continue;
            // Time enough for all of it, or a little quicker, or only its end.
            int have = late ? 99 : a.at - i, lead = Math.min(c.hit, have);
            float pace = Math.min(1.35f, c.hit / (float) lead);
            int from = a.at - lead;
            float mx = m == 0 ? c.x : -c.x, sx = t.x(from) + shiftX, sz = t.z(from) + shiftZ, dx = a.x - sx, dz = a.z - sz, face = t.face(from), w = way;
            c.at(c.hit - lead * pace, m == 1, moment);
            float bx = mx * k - moment[0] * leg() , bz = c.z * k - moment[2] * leg();
            if (kind == Stunt.VOLLEY) {
                // Where the ball goes from the foot is part of the movement.
                float out = c.id == Stunt.of(kind)[0].id ? 0 : c.x < -0.5f ? -0.785f : 9;
                if (out > 8) continue;
                w = way - (m == 0 ? out : -out);
            } else if (way > 8) w = face + clamp(wrap((float) Math.atan2(dx, -dz) - (float) Math.atan2(bx, -bz) - face), -0.5f, 0.5f);
            float ex = dx - (bx * cos(w) - bz * sin(w)), ez = dz - (bx * sin(w) + bz * cos(w)), ey = a.y - c.y * k, cost = hyp(ex, ez) + Math.abs(ey) * 1.8f + Math.abs(wrap(w - face)) * 0.30f + (pace - 1) * 0.8f + (c.id == last ? 0.12f : 0) + (a.kind == Act.DIVE && !c.down ? 0.7f : 0) + (kind == Stunt.SAVE && a.power > 0.9f && !c.both ? 0.20f : 0);
            if (cost < least) { least = cost; best = c; turned = m == 1; bw = w; bp = pace; bf = from; }
        }
        if (best == null) { if (a.at - i < 8) refused = a; return false; }
        if (bf > i) return false;
        turned0 = turned; last = best.id;
        start(best, t, bf, bw, bp);
        stuntFor = a; stuntAt = a.at;
        if (late) { whole = 1; melt = 1; }
        best.at(best.hit - (a.at - bf) * bp, turned, moment);
        hadFrom[0] = moment[0]; hadFrom[1] = moment[2];
        float bx = ((turned ? -best.x : best.x) * k - moment[0] * leg()), bz = best.z * k - moment[2] * leg();
        miss[0] = a.x - stuntX - (bx * cos(bw) - bz * sin(bw)); miss[2] = a.z - stuntZ - (bx * sin(bw) + bz * cos(bw)); miss[1] = a.y - best.y * k;
        // On the feet at the end, it ends where the plan has them.
        best.at(best.n, turned, moment);
        float rx = (moment[0] - hadFrom[0]) * leg(), rz = (moment[2] - hadFrom[1]) * leg();
        int e = a.at + Math.round((best.n - best.hit) / RECOVER);
        over[0] = t.x(e) - stuntX - (rx * cos(bw) - rz * sin(bw)) - miss[0]; over[1] = t.z(e) - stuntZ - (rx * sin(bw) + rz * cos(bw)) - miss[2];
        float l = hyp(over[0], over[1]);
        if (best.down) over[0] = over[1] = 0; else if (l > 0.7f) { over[0] *= 0.7f / l; over[1] *= 0.7f / l; }
        return true;
    }
    private static final float RECOVER = 0.9f;
    private Act refused;
    private int last = -1;
    private final float[] hadFrom = new float[2];
    private float leg() { return thigh + shin; }

    private static final boolean DBG = System.getProperty("stunts") != null;
    private void start(Stunt c, Track t, int from, float way, float pace) {
        if (DBG) System.out.println("stunt man " + id + " clip " + c.id + " kind " + c.kind + " from " + from + " way " + way + " pace " + pace + " melt " + (whole > 0.05f));
        stunt = c; stuntFrom = from; stuntWay = way; stuntPace = pace; stuntX = t.x(from) + shiftX; stuntZ = t.z(from) + shiftZ;
        if (whole > 0.05f) { for (int j = 0; j < Body.BONES; j++) System.arraycopy(drawn[j], 0, had[j], 0, 9); System.arraycopy(drawnAt, 0, hadAt, 0, 3); melt = 0; } else melt = 1;
    }

    /** Up from the ground, over on to the hands and knees or off the back, whichever way they lie. */
    private void upAgain(Track t, int i, boolean ball) {
        if (stunt.kind >= Stunt.UP_FRONT && stunt.kind <= Stunt.UP_BALL) return;
        float[] q = drawn[P];
        // Which way the front of the hips looks, and which way the head lies.
        boolean face = -q[5] < 0.15f;
        Stunt c = Stunt.of(face ? ball ? Stunt.UP_BALL : Stunt.UP_FRONT : Stunt.UP_BACK)[0];
        turned0 = false;
        c.at(0, false, moment);
        Clip.matrix(moment, Stunt.PELVIS, m0);
        float lies = (float) Math.atan2(q[1], -q[7]), its = (float) Math.atan2(m0[1], -m0[7]);
        start(c, t, i, wrap(lies - its), 1);
        hadFrom[0] = moment[0]; hadFrom[1] = moment[2];
        stuntX = drawnAt[0]; stuntZ = drawnAt[2]; stuntAt = i; miss[0] = miss[1] = miss[2] = over[0] = over[1] = 0;
        c.at(c.n, false, moment);
        Clip.matrix(moment, Stunt.PELVIS, m0);
        endWay = (float) Math.atan2(-m0[2], m0[8]) ;
    }

    /** Lays the movement over what the body would do by itself. */
    private void perform(Track t, int i, float f) {
        // Walked off, the sooner the faster they go.
        float was = hyp(shiftX, shiftZ);
        if (was > 0) { float less = Math.max(0, 1 - (Math.min(0.05f, sp * DT * 0.45f) + (soonBall ? was * 0.15f : 0)) / (was + 1e-5f)); shiftX *= less; shiftZ *= less; }
        boolean on = stunt != null;
        float w = whole;
        if (on) {
            int n = i - stuntAt;
            boolean rising = stunt.kind >= Stunt.UP_FRONT && stunt.kind <= Stunt.UP_BALL;
            float at = rising ? n * 0.74f : n <= 0 ? stunt.hit + n * stuntPace : stunt.hit + n * RECOVER;
            boolean end = at > stunt.n - 1;
            stunt.at(at, turned0, moment);
            float before = rising || stuntAt == stuntFrom ? 1 : clamp((i - stuntFrom) / (float) (stuntAt - stuntFrom), 0, 1), after = clamp((at - stunt.hit) / Math.max(1, stunt.n - 1 - stunt.hit), 0, 1);
            float way = stuntWay;
            if (rising) way += wrap(f - stuntWay - endWay) * ease(0.35f, 1, after);
            else if (!stunt.down) way += wrap(f - stuntWay) * ease(0.1f, 1, after);
            float rx = (moment[0] - hadFrom[0]) * leg(), rz = (moment[2] - hadFrom[1]) * leg(), q = before * before * (1.5f - 0.5f * before), e = after * after * (3 - 2 * after);
            float x = stuntX + rx * cos(stuntWay) - rz * sin(stuntWay) + miss[0] * q + over[0] * e, z = stuntZ + rx * sin(stuntWay) + rz * cos(stuntWay) + miss[2] * q + over[1] * e;
            float y = hipY + moment[1] * leg() + miss[1] * before * before * (1 - ease(0, 14, n)) * (rising ? 0 : 1);
            // From the plan's own attitude into it, and out of it once on the feet again.
            boolean off = !rising && stuntFor != null && i >= stuntFor.off || !rising && onward;
            if (off || end && !(stunt.down && !rising)) {
                if (!leaving) { leaving = true; shiftX = x - t.x(i); shiftZ = z - t.z(i); }
                w = Math.max(0, w - (onward ? 1 / 9f : 1 / 16f));
            } else { leaving = false; w = Math.min(1, w + (stunt.hit < 8 ? 0.20f : 0.13f)); }
            whole = w;
            build(way, x, y, z, w * w * (3 - 2 * w), t, i);
            fall = -0.98f;
            if (w <= 0) { stunt = null; leaving = false; }
        } else if (was > 0) move(shiftX, 0, shiftZ);
        for (int j = 0; j < Body.BONES; j++) System.arraycopy(r[j], 0, drawn[j], 0, 9);
        System.arraycopy(p[P], 0, drawnAt, 0, 3);
        drawnAt[0] = (p[Body.THIGH][0] + p[Body.THIGH + L][0]) / 2; drawnAt[1] = (p[Body.THIGH][1] + p[Body.THIGH + L][1]) / 2; drawnAt[2] = (p[Body.THIGH][2] + p[Body.THIGH + L][2]) / 2;
    }
    private boolean leaving, soonBall;
    /** The next touch comes before this movement is over: straight out of it. */
    private boolean onward;

    private void move(float x, float y, float z) {
        for (int j = 0; j < Body.BONES; j++) { p[j][0] += x; p[j][1] += y; p[j][2] += z; }
        for (int s = 0; s < 2; s++) { ank[s][0] += x; ank[s][1] += y; ank[s][2] += z; }
    }

    private final float[][] new0 = new float[Body.BONES][9];

    private void build(float way, float x, float y, float z, float w, Track t, int i) {
        if (hyp(shiftX, shiftZ) > 0) move(shiftX, 0, shiftZ);
        float bx = (p[Body.THIGH][0] + p[Body.THIGH + L][0]) / 2, by = (p[Body.THIGH][1] + p[Body.THIGH + L][1]) / 2, bz = (p[Body.THIGH][2] + p[Body.THIGH + L][2]) / 2;
        // What the movement would have, bone by bone.
        float[][] o = new0;
        float[] v = moment;
        id(m1); turn(m1, 1, -way);
        Clip.matrix(v, Stunt.PELVIS, m0); times(m1, m0, o[P]);
        Clip.matrix(v, Stunt.TRUNK, m0); times(o[P], m0, o[C]);
        System.arraycopy(o[P], 0, o[S], 0, 9); Clip.towards(o[S], o[C], 0.45f);
        Clip.matrix(v, Stunt.HEAD, m0); times(o[C], m0, o[Body.HEAD]);
        System.arraycopy(o[C], 0, o[Body.NECK], 0, 9); Clip.towards(o[Body.NECK], o[Body.HEAD], 0.5f);
        for (int s = 0; s < 2; s++) {
            int l = s * L, a = Stunt.ARM + s * 9, g0 = Stunt.LEG + s * 9;
            float d = s == 0 ? 1 : -1, up = Math.max(0, (float) Math.acos(clamp(-v[a + 1], -1, 1)) - 0.9f) * 0.36f;
            System.arraycopy(o[C], 0, o[l + Body.CLAV], 0, 9); turn(o[l + Body.CLAV], 2, d * up);
            two(o, o[C], a, l + Body.UARM, l + Body.FARM, -1);
            two(o, o[P], g0, l + Body.THIGH, l + Body.SHIN, 1);
            System.arraycopy(o[l + Body.FARM], 0, o[l + Body.HAND], 0, 9);
            bend(o[l + Body.HAND], s, 0.18f * (1 - open) - 0.25f * open);
            for (int j = 0; j < 2; j++) { int to = Body.FINGERS + s * 2 + j; System.arraycopy(o[j == 0 ? l + Body.HAND : to - 1], 0, o[to], 0, 9); bend(o[to], s, curl[s] * (j == 0 ? 1 : 1.15f)); }
            Clip.matrix(v, Stunt.FOOT + s * 4, m0); times(m1, m0, o[l + Body.FOOT]); System.arraycopy(o[l + Body.FOOT], 0, o[l + Body.TOE], 0, 9);
        }
        if (melt < 1) {
            melt = Math.min(1, melt + 1 / 14f);
            float q = 1 - melt * melt * (3 - 2 * melt);
            for (int j = 0; j < Body.BONES; j++) Clip.towards(o[j], had[j], q);
            y += (hadAt[1] - y) * q;
        }
        for (int j = 0; j < Body.BONES; j++) Clip.towards(r[j], o[j], w);
        chain();
        float cx = (p[Body.THIGH][0] + p[Body.THIGH + L][0]) / 2, cy = (p[Body.THIGH][1] + p[Body.THIGH + L][1]) / 2, cz = (p[Body.THIGH][2] + p[Body.THIGH + L][2]) / 2;
        move(mix(bx, x, w) - cx, mix(by, y, w) - cy, mix(bz, z, w) - cz);
        // Nothing of anybody is under the grass.
        float low = 9;
        for (int s = 0; s < 2; s++) {
            int l = s * L;
            low = Math.min(low, Math.min(p[l + Body.FOOT][1] - 0.075f * k, Math.min(p[l + Body.TOE][1] - 0.025f * k, Math.min(p[l + Body.SHIN][1] - 0.055f * k, p[l + Body.THIGH][1] - 0.10f * k))));
            low = Math.min(low, Math.min(p[l + Body.HAND][1] - 0.03f * k, Math.min(p[l + Body.FARM][1] - 0.04f * k, p[l + Body.UARM][1] - 0.09f * k)));
        }
        low = Math.min(low, p[Body.HEAD][1] - 0.05f * k);
        float need = low < 0 ? -low : 0;
        dropY += (need - dropY) * (need > dropY ? 0.8f : 0.25f);
        if (dropY > 0.0005f) move(0, dropY * w, 0);
        for (int s = 0; s < 2; s++) { float[] a = p[s * L + Body.FOOT]; for (int c0 = 0; c0 < 3; c0++) ank[s][c0] = a[c0]; }
        if (w >= 1) for (int s = 0; s < 2; s++) { fx[s] = t.x(i) + cos(way) * hipX * (s == 0 ? 1 : -1); fz[s] = t.z(i) + sin(way) * hipX * (s == 0 ? 1 : -1); fy[s] = 0; yaw[s] = way; pitch[s] = 0; air[s] = false; u[s] = 0; }
    }

    /** An arm or a leg from the three ways it is kept as. sign: which side of the limb the bend is on, as basis() has it. */
    private void two(float[][] o, float[] m, int a, int up, int low, int sign) {
        float[] v = moment, d = way3;
        for (int q = 0; q < 3; q++) for (int y = 0; y < 3; y++) d[q * 3 + y] = m[y * 3] * v[a + q * 3] + m[y * 3 + 1] * v[a + q * 3 + 1] + m[y * 3 + 2] * v[a + q * 3 + 2];
        float n = 1 / ((float) Math.sqrt(d[0] * d[0] + d[1] * d[1] + d[2] * d[2]) + 1e-6f), e = 1 / ((float) Math.sqrt(d[3] * d[3] + d[4] * d[4] + d[5] * d[5]) + 1e-6f);
        for (int y = 0; y < 3; y++) { d[y] *= n; d[3 + y] *= e; }
        float on = d[0] * d[3] + d[1] * d[4] + d[2] * d[5], so = (float) Math.sqrt(Math.max(0, 1 - on * on)), sq = d[0] * d[6] + d[1] * d[7] + d[2] * d[8], l = 0;
        for (int y = 0; y < 3; y++) { d[6 + y] -= d[y] * sq; l += d[6 + y] * d[6 + y]; }
        l = 1 / ((float) Math.sqrt(l) + 1e-6f);
        for (int y = 0; y < 3; y++) d[6 + y] *= l;
        float[] keepR = r[up], keepF = r[low];
        r[up] = o[up]; r[low] = o[low];
        limb(up, d[0], d[1], d[2], d[6], d[7], d[8]);
        // The elbow bends to the side its forearm goes, the knee away from it.
        float s = sign < 0 ? -so : so;
        limb(low, d[3], d[4], d[5], d[6] * on + d[0] * s, d[7] * on + d[1] * s, d[8] * on + d[2] * s);
        r[up] = keepR; r[low] = keepF;
    }
    private final float[] way3 = new float[9];

    private void chain() { for (int j = 1; j < Body.BONES; j++) place(p[j], j, FROM[j]); }

    // ---- Bones -------------------------------------------------------------------------------------------------

    private final float[] tmp = new float[3];

    /** How much the hips give so that the kicking foot gets to the ball, from 0 to 1, and which foot that is. */
    private float strain;
    private int reachFoot;

    private void body(Track t, int i, float f) {
        // The hips can be no higher than the legs reach.
        float want = hipY + c[UP] + (fly ? flyY : 0), x = t.x(i), z = t.z(i), wf = act.feet * act.feet * (3 - 2 * act.feet);
        if (wf > 0) {
            float leg = thigh + shin, ox = act.v[Clip.ROOT] * leg * wf, oz = act.v[Clip.ROOT + 2] * leg * wf;
            want = mix(want, ankle + leg * (1 + act.v[Clip.ROOT + 1]), wf);
            x += ox * cos(f) - oz * sin(f); z += ox * sin(f) + oz * cos(f);
        }
        boolean lying = Math.abs(c[ROLL]) > 0.6f || c[UP] < -0.5f * k;
        float[] fr = {0, 0, 0};
        float top = 9;
        for (int s = 0; s < 2; s++) {
            foot(s);
            if (wf > 0) step(s, f, wf); else gone[s] = 0;
            float d = s == 0 ? 1 : -1, hx = x + cos(f) * hipX * d, hz = z + sin(f) * hipX * d, q = hyp(ank[s][0] - hx, ank[s][2] - hz), l = (thigh + shin) * 0.997f;
            boolean carry = !air[s] && put[s][5] < 0.5f || put[s][5] >= 0.5f && put[s][1] < (loose ? 0.004f : 0.03f);
            if (carry && !fly && !lying && wf < 0.5f) top = Math.min(top, ank[s][1] + (float) Math.sqrt(Math.max(0.10f * k, l * l - q * q)));
        }
        // Nobody sinks to their knees because a foot was left behind: the heel comes up instead.
        if (want > top) want = Math.max(top, Math.min(want, hipY - 0.13f * k));
        if (strain > 0) {
            // The kicking leg gets to the ball: the hips dip for it, and lean over to it if that is not enough.
            int s = reachFoot;
            float d = s == 0 ? 1 : -1, hx = x + cos(f) * hipX * d, hz = z + sin(f) * hipX * d, qx = ank[s][0] - hx, qz = ank[s][2] - hz, q = hyp(qx, qz), l = (thigh + shin) * 0.985f;
            float low = Math.max(hipY - 0.15f * k, Math.min(want, ank[s][1] + (float) Math.sqrt(Math.max(0, l * l - q * q)))), tall = low - ank[s][1], far = q - (float) Math.sqrt(Math.max(0, l * l - tall * tall));
            want = mix(want, low, Math.min(1, strain * 1.6f));
            if (far > 0) { far = Math.min(far, 0.17f * k) * strain / q; x += qx * far; z += qz * far; }
        }
        float quick = strain > 0.3f ? 0.6f : lying || fly || wf > 0.9f ? 1 : want < hip ? 0.45f : 0.30f;
        hip += (want - hip) * quick;
        float[] a = r[P];
        id(a);
        turn(a, 1, -(f + c[YAW])); turn(a, 2, -c[ROLL]); turn(a, 0, -c[PITCH]);
        lay(act, P, -1, Clip.PELVIS, act.trunk); lay(swing, P, -1, Clip.PELVIS, swing.trunk);
        float[] h = b.rest[Body.THIGH], o = b.rest[P];
        // Leaning turns the body about the hips, so the hips stay over the track.
        p[P][0] = x + a[2] * (o[2] - h[2]) * k + a[1] * (o[1] - h[1]) * k; p[P][1] = hip + a[4] * (o[1] - h[1]) * k + a[5] * (o[2] - h[2]) * k; p[P][2] = z + a[8] * (o[2] - h[2]) * k + a[7] * (o[1] - h[1]) * k;
        child(S, P); turn(r[S], 0, -c[BEND] * 0.40f); turn(r[S], 2, -c[SIDE] * 0.5f); turn(r[S], 1, -c[TWIST] * 0.4f);
        child(C, S); turn(r[C], 0, -c[BEND] * 0.60f); turn(r[C], 2, -c[SIDE] * 0.5f); turn(r[C], 1, -c[TWIST] * 0.6f);
        float worn = Math.max(act.trunk, swing.trunk);
        if (worn > 0) {
            lay(act, C, P, Clip.CHEST, act.trunk); lay(swing, C, P, Clip.CHEST, swing.trunk);
            System.arraycopy(r[P], 0, m2, 0, 9); Clip.towards(m2, r[C], 0.45f); Clip.towards(r[S], m2, worn);
            place(p[C], C, S);
        }
        // The eyes stay level and on the ball whatever the trunk does.
        float face = clamp(c[LOOK] - c[YAW] - c[TWIST], -1.25f, 1.25f), nod = c[NOD] - (c[PITCH] + c[BEND]) * (lying ? 0.35f : 0.85f), tilt = lying ? 0 : -(c[ROLL] + c[SIDE]) * 0.6f;
        nod = clamp(nod, -0.75f, 0.75f);
        child(Body.NECK, C); turn(r[Body.NECK], 1, -face * 0.4f); turn(r[Body.NECK], 0, -nod * 0.4f); turn(r[Body.NECK], 2, -tilt * 0.5f);
        child(Body.HEAD, Body.NECK); turn(r[Body.HEAD], 1, -face * 0.6f); turn(r[Body.HEAD], 0, -nod * 0.6f); turn(r[Body.HEAD], 2, -tilt * 0.5f);
        if (act.head > 0) {
            lay(act, Body.HEAD, C, Clip.HEAD, act.head * act.trunk);
            System.arraycopy(r[C], 0, m2, 0, 9); Clip.towards(m2, r[Body.HEAD], 0.5f); Clip.towards(r[Body.NECK], m2, act.head * act.trunk);
            place(p[Body.HEAD], Body.HEAD, Body.NECK);
        }
        for (int s = 0; s < 2; s++) {
            int l = s * L, q = s == 0 ? RARM : LARM;
            float d = s == 0 ? 1 : -1, up = Math.max(0, c[q + 1] - 0.9f) * 0.40f + Math.max(0, c[q] - 1.3f) * 0.22f;
            for (int q0 = 0; q0 < 2; q0++) {
                Layer y = q0 == 0 ? act : swing;
                // Lifted arms take the shoulder with them.
                if (y.arms > 0) up = mix(up, Math.max(0, (float) Math.acos(clamp(-y.v[Clip.ARM + s * 9 + 1], -1, 1)) - 0.9f) * 0.36f, y.arms);
            }
            child(l + Body.CLAV, C); turn(r[l + Body.CLAV], 2, d * up);
            place(p[l + Body.UARM], l + Body.UARM, l + Body.CLAV);
            float[] m = r[l + Body.UARM];
            System.arraycopy(r[C], 0, m, 0, 9);
            turn(m, 2, d * c[q + 1]); turn(m, 0, c[q]); turn(m, 1, d * c[q + 2]);
            float ex = -m[1], ey = -m[4], ez = -m[7], bx = -m[2], by = -m[5], bz = -m[8];
            float lu = dist(b.rest[l + Body.UARM], b.rest[l + Body.FARM]) * k, lf = dist(b.rest[l + Body.FARM], b.rest[l + Body.HAND]) * k;
            float e = Math.max(0.05f, c[q + 3]), ce = cos(e), se = sin(e), gx = ex * ce + bx * se, gy = ey * ce + by * se, gz = ez * ce + bz * se, wx = bx * ce - ex * se, wy = by * ce - ey * se, wz = bz * ce - ez * se;
            for (int q0 = 0; q0 < 2; q0++) {
                Layer y = q0 == 0 ? act : swing;
                float wa = y.arms;
                if (wa <= 0) continue;
                wa = wa * wa * (3 - 2 * wa);
                float[] v = y.v, cr = r[C];
                int ao = Clip.ARM + s * 9;
                float qx = mix(ex, cr[0] * v[ao] + cr[1] * v[ao + 1] + cr[2] * v[ao + 2], wa), qy = mix(ey, cr[3] * v[ao] + cr[4] * v[ao + 1] + cr[5] * v[ao + 2], wa), qz = mix(ez, cr[6] * v[ao] + cr[7] * v[ao + 1] + cr[8] * v[ao + 2], wa), l0 = 1 / ((float) Math.sqrt(qx * qx + qy * qy + qz * qz) + 1e-5f);
                ex = qx * l0; ey = qy * l0; ez = qz * l0;
                qx = mix(gx, cr[0] * v[ao + 3] + cr[1] * v[ao + 4] + cr[2] * v[ao + 5], wa); qy = mix(gy, cr[3] * v[ao + 3] + cr[4] * v[ao + 4] + cr[5] * v[ao + 5], wa); qz = mix(gz, cr[6] * v[ao + 3] + cr[7] * v[ao + 4] + cr[8] * v[ao + 5], wa);
                l0 = 1 / ((float) Math.sqrt(qx * qx + qy * qy + qz * qz) + 1e-5f);
                gx = qx * l0; gy = qy * l0; gz = qz * l0;
                bx = mix(bx, cr[0] * v[ao + 6] + cr[1] * v[ao + 7] + cr[2] * v[ao + 8], wa); by = mix(by, cr[3] * v[ao + 6] + cr[4] * v[ao + 7] + cr[5] * v[ao + 8], wa); bz = mix(bz, cr[6] * v[ao + 6] + cr[7] * v[ao + 7] + cr[8] * v[ao + 8], wa);
                float on = ex * gx + ey * gy + ez * gz, sq = ex * bx + ey * by + ez * bz;
                bx -= ex * sq; by -= ey * sq; bz -= ez * sq;
                l0 = 1 / ((float) Math.sqrt(bx * bx + by * by + bz * bz) + 1e-5f);
                bx *= l0; by *= l0; bz *= l0;
                float so = (float) Math.sqrt(Math.max(0, 1 - on * on));
                wx = bx * on - ex * so; wy = by * on - ey * so; wz = bz * on - ez * so;
            }
            {
                // Arms have weight: they gather speed, swing and settle, whoever is moving them.
                float[] v = arm[s], cr = r[C];
                float[] to = {ex, ey, ez, gx, gy, gz, bx, by, bz};
                for (int j = 0; j < 9; j += 3) for (int c0 = 0; c0 < 3; c0++) {
                    float goal = to[j] * cr[c0] + to[j + 1] * cr[c0 + 3] + to[j + 2] * cr[c0 + 6];
                    int n = j + c0;
                    if (settle) { v[n] = goal; v[n + 9] = 0; }
                    else for (int half = 0; half < 2; half++) { v[n + 9] += ((goal - v[n]) * 44 * 44 - 2 * 44 * v[n + 9]) * DT / 2; v[n] += v[n + 9] * DT / 2; }
                }
                for (int j = 0; j < 9; j += 3) for (int y = 0; y < 3; y++) to[j + y] = cr[y * 3] * v[j] + cr[y * 3 + 1] * v[j + 1] + cr[y * 3 + 2] * v[j + 2];
                float l0 = 1 / ((float) Math.sqrt(to[0] * to[0] + to[1] * to[1] + to[2] * to[2]) + 1e-5f), l1 = 1 / ((float) Math.sqrt(to[3] * to[3] + to[4] * to[4] + to[5] * to[5]) + 1e-5f);
                ex = to[0] * l0; ey = to[1] * l0; ez = to[2] * l0; gx = to[3] * l1; gy = to[4] * l1; gz = to[5] * l1;
                float on = ex * gx + ey * gy + ez * gz, sq = ex * to[6] + ey * to[7] + ez * to[8];
                bx = to[6] - ex * sq; by = to[7] - ey * sq; bz = to[8] - ez * sq;
                l0 = 1 / ((float) Math.sqrt(bx * bx + by * by + bz * bz) + 1e-5f);
                bx *= l0; by *= l0; bz *= l0;
                float so = (float) Math.sqrt(Math.max(0, 1 - on * on));
                wx = bx * on - ex * so; wy = by * on - ey * so; wz = bz * on - ez * so;
                if (s == 1) settle = false;
            }
            if (s == 0) reach += clamp(reaching - reach, -0.2f, 0.05f);
            if (s == 0) stretch += clamp(t.hand(i) - stretch, -0.05f, 1);
            float hd = stretch * reach;
            if (hd > 0.02f) {
                // Reaching: the elbow is found from where the hand has to be.
                float[] sh = p[l + Body.UARM], cr = r[C];
                float px = sh[0] + ex * lu + gx * lf, py = sh[1] + ey * lu + gy * lf, pz = sh[2] + ez * lu + gz * lf, off = d * 0.10f * k, w = ease(0, 1, hd), ax1 = t.handX(i), ay1 = t.handY(i), az1 = t.handZ(i);
                float tx = mix(px, ax1 + cr[0] * off, w) - sh[0], ty = mix(py, ay1 + cr[3] * off, w) - sh[1], tz = mix(pz, az1 + cr[6] * off, w) - sh[2];
                float n = (float) Math.sqrt(tx * tx + ty * ty + tz * tz) + 1e-5f, len = clamp(n, (lu + lf) * 0.34f, (lu + lf) * 0.996f);
                tx /= n; ty /= n; tz /= n;
                float al = (lu * lu + len * len - lf * lf) / (2 * len), he = (float) Math.sqrt(Math.max(0, lu * lu - al * al));
                // Elbows point out and down.
                float qx = cr[0] * d * 0.7f - cr[1] * 0.7f, qy = cr[3] * d * 0.7f - cr[4] * 0.7f, qz = cr[6] * d * 0.7f - cr[7] * 0.7f, dt;
                float[] el = lastElbow[s];
                // An elbow swings round, it does not change its mind.
                float much = ease(0, 0.7f, hd);
                qx = mix(-bx, qx, much); qy = mix(-by, qy, much); qz = mix(-bz, qz, much);
                qx = mix(el[0], qx, 0.22f); qy = mix(el[1], qy, 0.22f); qz = mix(el[2], qz, 0.22f);
                dt = qx * tx + qy * ty + qz * tz;
                qx -= tx * dt; qy -= ty * dt; qz -= tz * dt;
                float ql = (float) Math.sqrt(qx * qx + qy * qy + qz * qz) + 1e-5f;
                qx /= ql; qy /= ql; qz /= ql;
                ex = (tx * al + qx * he) / lu; ey = (ty * al + qy * he) / lu; ez = (tz * al + qz * he) / lu;
                gx = (tx * len - ex * lu) / lf; gy = (ty * len - ey * lu) / lf; gz = (tz * len - ez * lu) / lf;
                bx = -qx; by = -qy; bz = -qz; wx = -qx; wy = -qy; wz = -qz;
            }
            lastElbow[s][0] = -bx; lastElbow[s][1] = -by; lastElbow[s][2] = -bz;
            limb(l + Body.UARM, ex, ey, ez, bx, by, bz);
            float[] a0 = p[l + Body.UARM], a1 = p[l + Body.FARM], a2 = p[l + Body.HAND];
            a1[0] = a0[0] + ex * lu; a1[1] = a0[1] + ey * lu; a1[2] = a0[2] + ez * lu;
            limb(l + Body.FARM, gx, gy, gz, wx, wy, wz);
            curl[s] += (mix(grip[s], -0.52f, Math.max(open, t.hand(i))) - curl[s]) * 0.16f;
            a2[0] = a1[0] + gx * lf; a2[1] = a1[1] + gy * lf; a2[2] = a1[2] + gz * lf;
            System.arraycopy(r[l + Body.FARM], 0, r[l + Body.HAND], 0, 9);
            // A loose wrist hangs a little, and the fingers close from the knuckles.
            bend(r[l + Body.HAND], s, 0.18f * (1 - Math.max(open, t.hand(i))) - 0.25f * t.hand(i));
            for (int j = 0; j < 2; j++) {
                int to = Body.FINGERS + s * 2 + j;
                child(to, j == 0 ? l + Body.HAND : to - 1); bend(r[to], s, curl[s] * (j == 0 ? 1 : 1.15f));
            }
            leg(s, f);
        }
        perform(t, i, f);
        for (int j = 0; j < Body.BONES; j++) {
            float[] m = r[j], q = p[j], n = b.rest[j];
            for (int y = 0; y < 3; y++) {
                int e = j * 12 + y * 4;
                out[e] = m[y * 3] * k; out[e + 1] = m[y * 3 + 1] * k; out[e + 2] = m[y * 3 + 2] * k;
                out[e + 3] = q[y] - out[e] * n[0] - out[e + 1] * n[1] - out[e + 2] * n[2];
            }
        }
    }

    /** Ankles as they are now, with an action's wishes mixed in. */
    private final float[][] ank = new float[2][3];
    private final float[] toes = new float[2], turned = new float[2];

    private void foot(int s) {
        float w = put[s][5], x = fx[s], z = fz[s], y = air[s] ? fy[s] : 0, to = pitch[s], ya = yaw[s];
        if (w > 0) { x = mix(x, put[s][0], w); y = mix(y, put[s][1], w); z = mix(z, put[s][2], w); to = mix(to, put[s][3], w); ya += wrap(put[s][4] - ya) * w; }
        toes[s] = to; turned[s] = ya;
        // On the ground a foot turns about its ball, or its heel; in the air about the ankle.
        float on = 1 - clamp(y / (0.12f * k), 0, 1), t0 = Math.max(0, to), back = footLen * (1 - cos(t0)) + footUp * sin(t0), up = footLen * sin(t0) - footUp * (1 - cos(t0));
        ank[s][0] = x + sin(ya) * back * on; ank[s][2] = z - cos(ya) * back * on; ank[s][1] = ankle + y + up * on + Math.max(0, -to) * 0.05f * on;
    }

    /** The foot of the recorded person, and from now on this one's. */
    private void step(int s, float f, float w) {
        int o = Clip.FOOT + s * 5;
        float y = ankle + act.v[o + 1] * (thigh + shin), to = act.v[o + 4], ya = f + act.v[o + 3];
        // What is left of the old place shrinks as the recording takes over, so that nothing jumps halfway.
        boolean leaving = w < gone[s];
        float in = leaving ? 0 : w >= 1 ? 1 : 1 - (1 - w) / (1 - gone[s]);
        float[] b = base[s];
        if (gone[s] <= 0) { b[0] = ank[s][0]; b[1] = ank[s][1]; b[2] = ank[s][2]; b[3] = toes[s]; b[4] = turned[s]; }
        b[0] += (stoodX[s] - b[0]) * in; b[2] += (stoodZ[s] - b[2]) * in; b[4] += wrap(ya - b[4]) * in;
        // Giving it back, the foot comes down flat where it is.
        if (leaving) { b[1] = ankle + (b[1] - ankle) * w / gone[s]; b[3] *= w / gone[s]; } else { b[1] += (y - b[1]) * in; b[3] += (to - b[3]) * in; }
        gone[s] = w;
        ank[s][0] = b[0]; ank[s][1] = b[1]; ank[s][2] = b[2]; toes[s] = b[3]; turned[s] = b[4];
        fx[s] = lx[s] = b[0]; fz[s] = lz[s] = b[2]; fy[s] = 0; yaw[s] = lyaw[s] = b[4]; pitch[s] = 0; air[s] = stride[s] = false; u[s] = 0;
    }

    private final float[][] base = new float[2][5];
    private final float[] gone = new float[2];

    /** How far a knee goes along with its foot: not all the way, and not at all when the foot points backwards. */
    private static float apart(float a) { return clamp(a, -0.9f, 0.9f) * clamp((PI - Math.abs(a)) / 0.9f, 0, 1); }

    private final float[][] lastElbow = new float[2][3], arm = new float[2][18];
    private boolean settle = true;

    private void leg(int s, float f) {
        int l = s * L, th = l + Body.THIGH, sh = l + Body.SHIN, ft = l + Body.FOOT;
        place(p[th], th, P);
        float[] h = p[th], a = ank[s];
        float dx = a[0] - h[0], dy = a[1] - h[1], dz = a[2] - h[2], n = (float) Math.sqrt(dx * dx + dy * dy + dz * dz) + 1e-5f, len = clamp(n, Math.abs(thigh - shin) + 0.06f, (thigh + shin) * 0.999f);
        dx /= n; dy /= n; dz /= n;
        // Knees point between the way the hips and the foot face.
        float d = s == 0 ? 1 : -1, ya = f + c[YAW] + apart(wrap(turned[s] - f - c[YAW])) * 0.55f;
        float[] pr = r[P];
        float kx = mix(sin(ya), -pr[2], 0.35f), ky = -pr[5] * 0.6f + 0.05f, kz = mix(-cos(ya), -pr[8], 0.35f), q = kx * dx + ky * dy + kz * dz;
        // When the leg points forward the knee goes up instead.
        if (q > 0.80f || q < -0.80f) { float w = (Math.abs(q) - 0.80f) * 5; ky += w * Math.signum(q); q = kx * dx + ky * dy + kz * dz; }
        if (aloft) {
            // The kneecap keeps to the front of the thigh, however far that has swung.
            float fw = -(pr[2] * dx + pr[5] * dy + pr[8] * dz), dn = -(pr[1] * dx + pr[4] * dy + pr[7] * dz), fl = (float) Math.sqrt(fw * fw + dn * dn) + 1e-5f, cf = dn / fl, sfl = fw / fl;
            kx = -pr[2] * cf + pr[1] * sfl; ky = -pr[5] * cf + pr[4] * sfl; kz = -pr[8] * cf + pr[7] * sfl; q = kx * dx + ky * dy + kz * dz;
        }
        kx -= dx * q; ky -= dy * q; kz -= dz * q;
        q = (float) Math.sqrt(kx * kx + ky * ky + kz * kz) + 1e-5f;
        kx /= q; ky /= q; kz /= q;
        float[] kn = lastKnee[s];
        if (kn[0] != 0 || kn[2] != 0) {
            // A knee, most of all when falling or getting up, swings round, it does not change its mind.
            float dot = kn[0] * dx + kn[1] * dy + kn[2] * dz, a0 = kn[0] - dx * dot, a1 = kn[1] - dy * dot, a2 = kn[2] - dz * dot, l0 = (float) Math.sqrt(a0 * a0 + a1 * a1 + a2 * a2) + 1e-5f;
            a0 /= l0; a1 /= l0; a2 /= l0;
            float cs = clamp(a0 * kx + a1 * ky + a2 * kz, -1, 1), an = (float) Math.acos(cs), most = aloft ? 0.45f : 0.09f + 0.13f * (1 - slow);
            if (an > most) {
                // Square to the leg, on the side of where it is going.
                float b0 = dy * a2 - dz * a1, b1 = dz * a0 - dx * a2, b2 = dx * a1 - dy * a0, sg = b0 * kx + b1 * ky + b2 * kz < 0 ? -1 : 1, co = cos(most), si = sin(most) * sg;
                kx = a0 * co + b0 * si; ky = a1 * co + b1 * si; kz = a2 * co + b2 * si;
            }
        }
        kn[0] = kx; kn[1] = ky; kn[2] = kz;
        float al = (thigh * thigh + len * len - shin * shin) / (2 * len), he = (float) Math.sqrt(Math.max(0, thigh * thigh - al * al));
        float tx = (dx * al + kx * he) / thigh, ty = (dy * al + ky * he) / thigh, tz = (dz * al + kz * he) / thigh;
        float ux = (dx * len - tx * thigh) / shin, uy = (dy * len - ty * thigh) / shin, uz = (dz * len - tz * thigh) / shin;
        limb(th, tx, ty, tz, kx, ky, kz);
        // The shin's front: square to it, in the plane of the leg.
        float px = kx - ux * (kx * ux + ky * uy + kz * uz), py = ky - uy * (kx * ux + ky * uy + kz * uz), pz = kz - uz * (kx * ux + ky * uy + kz * uz);
        // Folded past level, the front of the shin faces down: use the thigh's hinge.
        float hx = dy * kz - dz * ky, hy = dz * kx - dx * kz, hz = dx * ky - dy * kx;
        px = hy * uz - hz * uy; py = hz * ux - hx * uz; pz = hx * uy - hy * ux;
        limb(sh, ux, uy, uz, px, py, pz);
        float[] m1 = p[sh], m2 = p[ft];
        m1[0] = h[0] + tx * thigh; m1[1] = h[1] + ty * thigh; m1[2] = h[2] + tz * thigh;
        m2[0] = m1[0] + ux * shin; m2[1] = m1[1] + uy * shin; m2[2] = m1[2] + uz * shin;
        float[] fm = r[ft];
        id(fm); turn(fm, 1, -turned[s]); turn(fm, 0, -toes[s]);
        if (limp > 0.01f) {
            // Off the ground a foot hangs from its shin instead of minding the grass.
            System.arraycopy(fm, 0, was, 0, 9);
            System.arraycopy(r[sh], 0, fm, 0, 9); turn(fm, 0, -0.45f);
            blend(fm, was, limp);
        }
        // An ankle has its own top speed.
        if (slow > 0.01f) ease(fm, lastFoot[s], 0.17f);
        System.arraycopy(fm, 0, lastFoot[s], 0, 9);
        place(p[ft + 1], ft + 1, ft);
        float on = 1 - clamp((a[1] - ankle) / (0.22f * k), 0, 1);
        System.arraycopy(fm, 0, r[ft + 1], 0, 9);
        // Toes stay flat while the heel comes up.
        turn(r[ft + 1], 0, Math.max(0, toes[s]) * 0.85f * (toes[s] < 1.0f ? on : 0) + (toes[s] > 0 ? 0 : 0));
    }

    private final float[] was = new float[9];

    /** Keeps an attitude from turning away from the last one by more than so much. */
    private static void ease(float[] m, float[] a, float most) {
        float tr = 0, x = 0, y = 0, z = 0;
        for (int i = 0; i < 9; i++) tr += m[i] * a[i];
        for (int c = 0; c < 3; c++) { x += m[6 + c] * a[3 + c] - m[3 + c] * a[6 + c]; y += m[c] * a[6 + c] - m[6 + c] * a[c]; z += m[3 + c] * a[c] - m[c] * a[3 + c]; }
        float s = (float) Math.sqrt(x * x + y * y + z * z), an = (float) Math.atan2(s / 2, (tr - 1) / 2);
        if (an <= most || s < 1e-4f) return;
        x /= s; y /= s; z /= s;
        float co = cos(most), si = sin(most), n = 1 - co;
        for (int c = 0; c < 3; c++) {
            float p = a[c], q = a[3 + c], r = a[6 + c], d = (x * p + y * q + z * r) * n;
            m[c] = p * co + (y * r - z * q) * si + x * d; m[3 + c] = q * co + (z * p - x * r) * si + y * d; m[6 + c] = r * co + (x * q - y * p) * si + z * d;
        }
    }

    /** Part of the way from the second attitude to the first, square again. */
    private static void blend(float[] m, float[] a, float w) {
        if (w >= 1) return;
        for (int i = 0; i < 9; i++) m[i] = a[i] + (m[i] - a[i]) * w;
        basis(m, m[0], m[3], m[6], m[1], m[4], m[7]);
    }

    /** Turns a hand's part towards the palm. */
    private void bend(float[] m, int s, float a) {
        float[] h = b.hinge[s];
        float co = cos(a), si = sin(a), x = h[0], y = h[1], z = h[2], n = 1 - co;
        float a0 = co + x * x * n, a1 = x * y * n - z * si, a2 = x * z * n + y * si, a3 = y * x * n + z * si, a4 = co + y * y * n, a5 = y * z * n - x * si, a6 = z * x * n - y * si, a7 = z * y * n + x * si, a8 = co + z * z * n;
        for (int q = 0; q < 9; q += 3) { float u = m[q], v = m[q + 1], w = m[q + 2]; m[q] = u * a0 + v * a3 + w * a6; m[q + 1] = u * a1 + v * a4 + w * a7; m[q + 2] = u * a2 + v * a5 + w * a8; }
    }

    private static void id(float[] m) { java.util.Arrays.fill(m, 0); m[0] = m[4] = m[8] = 1; }

    /** Turns about a local axis: 0 x, 1 y, 2 z. */
    private static void turn(float[] a, int axis, float t) {
        if (t == 0) return;
        int i = (axis + 1) % 3, j = (axis + 2) % 3;
        float co = cos(t), si = sin(t);
        for (int q = 0; q < 9; q += 3) { float x = a[q + i], y = a[q + j]; a[q + i] = x * co + y * si; a[q + j] = y * co - x * si; }
    }

    /** Starts a bone where its parent carries it, turned the same way. */
    private void child(int i, int parent) { System.arraycopy(r[parent], 0, r[i], 0, 9); place(p[i], i, parent); }

    private void place(float[] o, int i, int parent) {
        float[] m = r[parent], q = p[parent], a = b.rest[i], e = b.rest[parent];
        float x = (a[0] - e[0]) * k, y = (a[1] - e[1]) * k, z = (a[2] - e[2]) * k;
        for (int c0 = 0; c0 < 3; c0++) o[c0] = q[c0] + m[c0 * 3] * x + m[c0 * 3 + 1] * y + m[c0 * 3 + 2] * z;
    }

    /** Three directions as columns: along a limb, across it on its bending side, and square to both. */
    private static void basis(float[] m, float dx, float dy, float dz, float px, float py, float pz) {
        float n = 1 / ((float) Math.sqrt(dx * dx + dy * dy + dz * dz) + 1e-6f);
        dx *= n; dy *= n; dz *= n;
        float q = px * dx + py * dy + pz * dz;
        px -= dx * q; py -= dy * q; pz -= dz * q;
        n = 1 / ((float) Math.sqrt(px * px + py * py + pz * pz) + 1e-6f);
        px *= n; py *= n; pz *= n;
        m[0] = dx; m[3] = dy; m[6] = dz; m[1] = px; m[4] = py; m[7] = pz;
        m[2] = dy * pz - dz * py; m[5] = dz * px - dx * pz; m[8] = dx * py - dy * px;
    }

    private final float[] bas = new float[9];

    private void limb(int i, float dx, float dy, float dz, float px, float py, float pz) {
        basis(bas, dx, dy, dz, px, py, pz);
        float[] q = restIn[i], o = r[i];
        for (int y = 0; y < 3; y++) for (int x = 0; x < 3; x++) o[y * 3 + x] = bas[y * 3] * q[x * 3] + bas[y * 3 + 1] * q[x * 3 + 1] + bas[y * 3 + 2] * q[x * 3 + 2];
    }

    /** Where a foot is on the ground, for its shadow; height in the third number. */
    public void sole(int s, float[] o) { o[0] = ank[s][0]; o[1] = ank[s][2]; o[2] = ank[s][1] - ankle; o[3] = turned[s]; }

    /** Middle of the hips and of the head, for the camera and for checks. */
    public float[] joint(int i) { return p[i]; }
}
