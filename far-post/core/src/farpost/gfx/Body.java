package farpost.gfx;

import farpost.U;

import static farpost.gfx.Pose.*;

/**
 * One moving person. Others say what pose is wanted or where to go; this keeps it bodily: feet stay where they are put until
 * they step, one movement runs into the next without a jump, arms and head follow the trunk a little late, and walking and
 * running are recordings of a person, paced to the ground they cover.
 */
final class Body {
    final Pose pose = new Pose();
    /** The pose wanted, in the frame of the root below. Filled in by whoever is in charge, or by roam(). */
    final float[] want = new float[N];
    /** Where the figure stands and which way it faces (0 looks along +z). */
    float x, z, h;
    /** Metres a second. */
    float speed;
    /** Seconds since roaming began, or below 0 when someone else is in charge of the pose. */
    float free = -1;
    int seed;
    /** What the arms and back are doing while roaming, and for how long. */
    int act; float actT, lookT;
    /** The recording being played from start to end, or -1. */
    int playing = -1; float playT, playRate = 1;
    /** How many recordings have been played since roaming began. */
    int played;
    /** Sliding on the knees: seconds, or below 0. */
    float slide = -1;
    /** Hands stay on the ball. */
    boolean carrying;
    private float phase, gait, bend, slideX, slideZ, slideV, vx, vz;
    private boolean joined, fresh = true;
    private final float[] off = new float[N], offV = new float[N], last = new float[N], vel = new float[N], soft = new float[N], softV = new float[N], cyc = new float[N], tmp = new float[N];
    private final float[] turnOff = new float[3], turnV = new float[3];
    private final Turn turn = new Turn();
    private float lastX, lastZ, lastH;

    private static final class Foot { float x, z, a, fx, fz, fa, u, ex, ez; boolean down, step; }
    private final Foot[] foot = {new Foot(), new Foot()};
    /** For each foot: must it be on the ground? Set with want. */
    final boolean[] down = {true, true};
    /** How long a step takes, and how far a foot may be out of place before it takes one. */
    float stepTime = 0.30f, slack = 0.12f;
    /** How loosely the arms and head follow, 0 not at all. */
    float loose = 1;

    /** The next pose comes from somebody else: run into it from here instead of jumping. */
    void join() { joined = true; }
    void reset() { fresh = true; free = -1; playing = -1; slide = -1; act = Acts.NONE; carrying = false; speed = 0; gait = 0; bend = 0; }

    // ---------------------------------------------------------------- roaming

    /** Takes over from whatever the figure was doing, standing where its hips are. */
    void roam(int seed) {
        if (free >= 0) return;
        float[] v = pose.v; float hx = x + v[PX] * U.cos(h) + v[PZ] * U.sin(h), hz = z - v[PX] * U.sin(h) + v[PZ] * U.cos(h), nh = U.wrap(h + (Math.abs(v[PITCH]) < 0.9f ? v[YAW] : 0));
        // Whatever way the hips were carried is kept up.
        float wx = vel[PX] * U.cos(h) + vel[PZ] * U.sin(h), wz = -vel[PX] * U.sin(h) + vel[PZ] * U.cos(h);
        speed = U.clamp(wx * U.sin(nh) + wz * U.cos(nh), 0, 3); free = 0; played = 0; act = Acts.NONE; actT = 0; this.seed = seed; phase = foot[1].z > 0 ? 0 : 0.5f; gait = speed > 0.3f ? 1 : 0;
        rebaseTo(hx, hz, nh); join();
    }

    private void rebaseTo(float nx, float nz, float nh) { x = nx; z = nz; h = nh; }

    void play(int clip, float from, float rate) { playing = clip; playT = from; playRate = rate; played++; act = Acts.NONE; speed = 0; gait = 0; join(); }
    /** The nth recording since roaming began, once. True while it runs. */
    boolean once(int nth, int clip, float from, float rate) { if (played == nth - 1 && playing < 0) play(clip, from, rate); return played == nth && playing >= 0; }
    void act(int a) { if (act != a) { act = a; actT = 0; join(); } }

    /** Down on both knees and sliding on. */
    void slide() { if (slide >= 0) return; slide = 0; slideV = Math.max(2.2f, speed); speed = 0; gait = 0; join(); }
    void rise() { if (slide < 0) return; slide = -1; join(); }

    /** One frame of moving about: towards (gx, gz) at pace metres a second, or on the spot looking towards the point when pace is 0. */
    void roam(float gx, float gz, float pace, float clock, float dt) {
        free += dt; actT += dt;
        float dx = gx - x, dz = gz - z, far = U.len(dx, dz), to = far > 0.05f ? U.atan2(dx, dz) : h, d = U.wrap(to - h);
        stepTime = 0.30f; slack = 0.12f; down[0] = down[1] = true;
        if (playing >= 0) {
            Clip c = Clip.all[playing];
            playT += dt * playRate; c.at(want, playT, turn); down[0] = c.down(playT, 0); down[1] = c.down(playT, 1); slack = 0.4f;
            if (carrying) Acts.carry(want, 1);
            else if (act != Acts.NONE) Acts.play(want, act, actT, clock, seed, playing == Clip.RISE ? U.smooth(2.2f, 2.8f, playT) : 1);
            if (playT < c.seconds()) return;
            // Over: whatever comes next starts from where the recording left the body.
            float[] v = want; float hx = x + v[PX] * U.cos(h) + v[PZ] * U.sin(h), hz = z - v[PX] * U.sin(h) + v[PZ] * U.cos(h); playing = -1; rebaseTo(hx, hz, U.wrap(h + v[YAW])); join();
            dx = gx - x; dz = gz - z; far = U.len(dx, dz); to = far > 0.05f ? U.atan2(dx, dz) : h; d = U.wrap(to - h); down[0] = down[1] = true; slack = 0.12f;
        }
        if (slide >= 0) {
            slide += dt; slideV = Math.max(0, slideV - dt * 3.0f); x += U.sin(h) * slideV * dt; z += U.cos(h) * slideV * dt;
            Acts.knees(want, slide, slideV, clock, seed); Acts.play(want, act, actT, clock, seed, 1); down[0] = down[1] = false;
            return;
        }
        // Turn, then go; the sharper the turn the slower.
        float most = U.lerp(5.2f, 2.6f, U.clamp(speed / 4, 0, 1)), w = pace > 0 && far < 0.10f ? 0 : U.clamp(d * 5, -most, most), wish = pace <= 0 || far < 0.10f ? 0 : Math.min(pace, U.sqrt(2 * 2.6f * far) * 0.8f) * U.smooth(2.0f, 0.5f, Math.abs(d));
        if (pace <= 0 && Math.abs(d) < 0.30f && speed < 0.2f) w *= U.smooth(0.10f, 0.30f, Math.abs(d));
        bend += (w - bend) * U.ease(7, dt); h = U.wrap(h + w * dt); speed += U.clamp(wish - speed, -3.4f * dt, 3.0f * dt);
        x += U.sin(h) * speed * dt; z += U.cos(h) * speed * dt;
        Acts.idle(want, clock, seed);
        gait += (U.smooth(0.12f, 0.5f, speed) - gait) * U.ease(10, dt);
        if (gait > 0.01f) {
            Clip a = Clip.all[Clip.WALK], b = Clip.all[Clip.RUN];
            float r = U.smooth(1.5f, 2.7f, speed), la = a.speed * a.seconds(), lb = b.speed * b.seconds(), sa = (float) Math.pow(U.clamp(speed / a.speed, 0.2f, 2.2f), 0.55f), sb = (float) Math.pow(U.clamp(speed / b.speed, 0.4f, 1.6f), 0.7f), l = U.lerp(la * sa, lb * sb, r);
            phase += speed / l * dt;
            a.at(cyc, phase, turn); cyc[LF + 2] *= sa; cyc[RF + 2] *= sa;
            if (r > 0) { b.at(tmp, phase, turn); tmp[LF + 2] *= sb; tmp[RF + 2] *= sb; blend(cyc, cyc, tmp, r); }
            blend(want, want, cyc, gait);
            Clip c = r > 0.5f ? b : a;
            if (gait > 0.5f) { down[0] = c.down(phase, 0); down[1] = c.down(phase, 1); slack = 0.5f; }
            // Lean into the bend.
            want[ROLL] -= U.clamp(bend * speed * 0.035f, -0.22f, 0.22f) * gait; want[CROLL] -= U.clamp(bend * speed * 0.012f, -0.1f, 0.1f) * gait;
        }
        if (carrying) Acts.carry(want, 1); else if (act != Acts.NONE) Acts.play(want, act, actT, clock, seed, 1);
    }

    // ---------------------------------------------------------------- making it bodily

    private static boolean isLoose(int i) { return i >= CYAW && i <= RH + 2 || i >= HROLL && i <= RE + 2; }

    /** From the pose wanted to the bones. snap: no past to join on to. */
    void finish(boolean snap, float dt) {
        float[] v = pose.v;
        if (fresh) snap = true;
        if (snap) {
            System.arraycopy(want, 0, v, 0, N); System.arraycopy(want, 0, soft, 0, N); java.util.Arrays.fill(off, 0); java.util.Arrays.fill(offV, 0); java.util.Arrays.fill(softV, 0); java.util.Arrays.fill(vel, 0);
            for (int i = 0; i < 3; i++) turnOff[i] = turnV[i] = 0;
            fresh = joined = false;
            for (int i = 0; i < 2; i++) { foot[i].down = foot[i].step = false; foot[i].ex = foot[i].ez = 0; }
        } else {
            if (joined) {
                joined = false;
                System.arraycopy(last, 0, tmp, 0, N); rebase(tmp, lastX, lastZ, lastH, x, z, h);
                for (int i = 0; i < N; i++) { off[i] = i == LTOE || i == RTOE ? U.wrap(tmp[i] - want[i]) : tmp[i] - want[i]; offV[i] = U.clamp(i < YAW ? 0 : vel[i], -6, 6) * 0.5f; }
                turn.between(turnOff, tmp, want); turnV[0] = turnV[1] = turnV[2] = 0;
                for (Foot f : foot) f.ex = f.ez = 0;
            }
            // What is left of the old movement dies away; lying down takes longer to leave.
            float big = U.sqrt(turnOff[0] * turnOff[0] + turnOff[1] * turnOff[1] + turnOff[2] * turnOff[2]), k = big > 0.8f ? 8f : 11f;
            for (int i = 0; i < N; i++) { fall(off, offV, i, k, dt); v[i] = want[i] + off[i]; }
            for (int i = 0; i < 3; i++) fall(turnOff, turnV, i, k, dt);
            v[YAW] = want[YAW]; v[PITCH] = want[PITCH]; v[ROLL] = want[ROLL];
            turn.by(v, turnOff[0], turnOff[1], turnOff[2]);
            // Arms, chest and head on soft springs.
            for (int i = CYAW; i < N; i++) if (isLoose(i)) {
                if (loose <= 0) { soft[i] = v[i]; softV[i] = 0; continue; }
                float f = (i < HYAW ? 22 : i < LH || i == HROLL ? 15 : 19) / loose, left = Math.min(dt, 0.05f);
                while (left > 0) { float s = Math.min(left, 0.008f); softV[i] += ((v[i] - soft[i]) * f * f - 2 * 0.72f * f * softV[i]) * s; soft[i] += softV[i] * s; left -= s; }
                v[i] = soft[i];
            }
        }
        feet(v, snap, dt);
        // Never further off the ground than the legs are long. A foot left too far behind comes along rather than drag the hips down.
        for (int i = 0; i < 2; i++) if (foot[i].down) {
            int f = i == 0 ? LF : RF; float bx = v[PX] + (i == 0 ? 1 : -1) * Figure.HIP_X, a = v[f] - bx, b = v[f + 2] - v[PZ], r = U.len(a, b);
            float least = v[PY] - 0.05f - 0.045f - v[f + 1], far = U.sqrt(Math.max(0.04f, 0.828f * 0.828f - least * least));
            if (r > far && !snap) {
                float e = far / r; a *= e; b *= e; v[f] = bx + a; v[f + 2] = v[PZ] + b;
                Foot g = foot[i]; float c = U.cos(h), s = U.sin(h), ox = g.x, oz = g.z; g.x = x + v[f] * c + v[f + 2] * s; g.z = z - v[f] * s + v[f + 2] * c; g.ex += g.x - ox; g.ez += g.z - oz; g.fx += g.x - ox; g.fz += g.z - oz;
            }
            v[PY] = Math.min(v[PY], v[f + 1] + U.sqrt(Math.max(0.05f, 0.828f * 0.828f - a * a - b * b)) + 0.045f);
        }
        if (dt > 1e-4f && !snap) {
            System.arraycopy(last, 0, tmp, 0, N); rebase(tmp, lastX, lastZ, lastH, x, z, h);
            for (int i = 0; i < N; i++) vel[i] += ((v[i] - tmp[i]) / dt - vel[i]) * 0.5f;
        }
        System.arraycopy(v, 0, last, 0, N); lastX = x; lastZ = z; lastH = h;
        pose.dt = snap ? 0 : dt; pose.bones(x, 0, z, h);
    }

    /** One offset on its way to nothing, critically damped. */
    private static void fall(float[] o, float[] w, int i, float k, float dt) {
        float e = U.exp(-k * dt), j = w[i] + k * o[i];
        o[i] = (o[i] + j * dt) * e; w[i] = (w[i] - k * j * dt) * e;
    }

    private void feet(float[] v, boolean snap, float dt) {
        float c = U.cos(h), s = U.sin(h);
        for (int i = 0; i < 2; i++) {
            Foot f = foot[i], other = foot[1 - i];
            int a = i == 0 ? LF : RF, toe = i == 0 ? LTOE : RTOE, fp = i == 0 ? LFP : RFP;
            float wx = x + v[a] * c + v[a + 2] * s, wz = z - v[a] * s + v[a + 2] * c, wa = h + v[YAW] * 0.5f + v[toe];
            if (!down[i]) {
                // In the air: what was held back is given up on the way.
                f.down = f.step = false; float e = U.exp(-9 * dt); f.ex *= e; f.ez *= e; f.x = wx + f.ex; f.z = wz + f.ez; f.a = wa;
            } else {
                if (!f.down) { f.down = true; f.step = false; f.x = wx + f.ex; f.z = wz + f.ez; f.a = wa; }
                float d = U.dist(f.x, f.z, wx, wz), t = Math.abs(U.wrap(wa - f.a));
                if (f.step) {
                    f.u += dt / stepTime;
                    float u = Math.min(1, f.u), e = u * u * (3 - 2 * u);
                    f.x = U.lerp(f.fx, wx, e); f.z = U.lerp(f.fz, wz, e); f.a = f.fa + U.wrap(wa - f.fa) * e;
                    float len = U.dist(f.fx, f.fz, wx, wz), up = U.sin(u * U.PI) * (0.035f + 0.13f * Math.min(1, len + t * 0.1f));
                    v[a + 1] += up; v[fp] += U.sin(Math.min(1, u * 1.6f) * U.PI) * 0.35f * Math.min(1, len * 3) - U.sin(U.clamp(u * 2 - 1, 0, 1) * U.PI) * 0.12f;
                    if (f.u >= 1) f.step = false;
                } else if ((d > slack || t > 0.45f) && slack < 0.3f && (!other.step || d > 0.5f)) { f.step = true; f.u = 0; f.fx = f.x; f.fz = f.z; f.fa = f.a; }
                else if (slack >= 0.3f && d > 0.03f) { float e = U.ease(d > 0.25f ? 12 : 1.5f, dt); f.x += (wx - f.x) * e; f.z += (wz - f.z) * e; f.a += U.wrap(wa - f.a) * e; }
                f.ex = f.x - wx; f.ez = f.z - wz;
            }
            float dx = f.x - x, dz = f.z - z;
            v[a] = dx * c - dz * s; v[a + 2] = dx * s + dz * c; v[toe] = U.wrap(f.a - h - v[YAW] * 0.5f);
        }
    }

    /** Between the wrists, a hand's length on: where a held ball is. In the world. */
    void held(float[] o) {
        float[] m = pose.out; float sx = 0, sy = 0, sz = 0;
        for (int b = Figure.HAND_L; b <= Figure.HAND_R; b += 3) {
            float side = b == Figure.HAND_L ? 1 : -1, r = Figure.UARM + Figure.LARM + 0.09f, lx = side * (Figure.SHOULDER_X + r * U.cos(Figure.DROOP)), ly = Figure.SHOULDER_Y - r * U.sin(Figure.DROOP);
            sx += (m[b * 12] * lx + m[b * 12 + 1] * ly + m[b * 12 + 3]) / 2; sy += (m[b * 12 + 4] * lx + m[b * 12 + 5] * ly + m[b * 12 + 7]) / 2; sz += (m[b * 12 + 8] * lx + m[b * 12 + 9] * ly + m[b * 12 + 11]) / 2;
        }
        o[0] = sx; o[1] = sy; o[2] = sz;
    }
}
