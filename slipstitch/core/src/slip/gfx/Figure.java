package slip.gfx;

import slip.sim.Course;
import slip.sim.Skier;
import slip.sim.U;

/**
 * Moves one skier's body. The skis lie on the snow, the hips swing to the inside of the turn, legs bend to fit between
 * them, and the upper body stays quieter than the legs, as on a real slope.
 */
public final class Figure {
    static final int PELVIS = 0, CHEST = 1, HEAD = 2, LEFT = 3, RIGHT = 9;
    static final int UARM = 0, FARM = 1, THIGH = 2, SHIN = 3, FOOT = 4, POLE = 5;
    /** 15 bones, three rows of four each. */
    public final float[] bones = new float[180];
    public final Outfit outfit;
    public float flex;
    /** The face: goggles up on the hat 0..1, eyelids open 0..1, where the eyes glance, gladness, resolve, an open mouth. */
    public float goggles = 1, lids = 1, glanceX, glanceY, glad = 0.6f, keen, mouth;
    private float idle = 1, sway, bounce, grab, grind;

    // Smoothed pose, each following its own aim.
    private float lean, crouch = 0.15f, tuck, turnTo, back, armOut = 0.3f, pitch, roll, spread, plantL, plantR, happy, stagger, tumble, skidTurn, lastSide, clock, look;
    private float up0 = 0, up1 = 1, up2 = 0;
    /** Scarf: two tails of points. */
    static final int KNOTS = 9;
    final float[][] tail = new float[2][KNOTS * 3], was = new float[2][KNOTS * 3];
    private boolean fresh = true;
    /** The way the back faces. */
    final float[] rear = {0, 0, -1};
    private final float[] neck = new float[3], g = new float[3];
    /** Joy after a good finish, 0..1. */
    public float cheer;
    public final float[] root = new float[3], hipAt = new float[3];

    public Figure(Outfit o) { outfit = o; }

    // Rest pose, the same numbers as art/skier.py.
    private static final float A = 0.62f, SA = U.sin(A), CA = U.cos(A);
    private static final float[] SH = {0.185f, 1.335f, -0.01f};
    private static final float UA = 0.27f, FA = 0.25f, TH = 0.4003f, SN = 0.3959f;
    private static final float[] HIP = {0.095f, 0.90f, 0}, KNEE = {0.105f, 0.50f, 0.012f}, ANK = {0.105f, 0.105f, -0.015f};

    private static float dot(float[] a, float[] b) { return a[0] * b[0] + a[1] * b[1] + a[2] * b[2]; }
    private static float[] v(float x, float y, float z) { return new float[]{x, y, z}; }
    private static float[] add(float[] a, float[] b, float k) { return new float[]{a[0] + b[0] * k, a[1] + b[1] * k, a[2] + b[2] * k}; }
    private static float[] unit(float[] a) { M4.unit(a); return a; }
    private static float[] turn(float[] p, float[] axis, float a) {
        float c = U.cos(a), s = U.sin(a), d = dot(p, axis) * (1 - c);
        float[] q = M4.cross(axis, p);
        return new float[]{p[0] * c + q[0] * s + axis[0] * d, p[1] * c + q[1] * s + axis[1] * d, p[2] * c + q[2] * s + axis[2] * d};
    }

    /** A direction as main axis and one roughly ahead of it: three unit vectors {across, axis, front}. */
    private static float[][] frame(float[] axis, float[] front) {
        float[] y = unit(new float[]{axis[0], axis[1], axis[2]});
        float[] x = unit(M4.cross(y, front));
        return new float[][]{x, y, M4.cross(x, y)};
    }

    /** Bone b takes rest frame r at rest point p to frame f at point q. */
    private void set(int b, float[][] r, float[] p, float[][] f, float[] q) {
        int o = b * 12;
        for (int i = 0; i < 3; i++) {
            float t = q[i];
            for (int j = 0; j < 3; j++) {
                float m = f[0][i] * r[0][j] + f[1][i] * r[1][j] + f[2][i] * r[2][j];
                bones[o + i * 4 + j] = m;
                t -= m * p[j];
            }
            bones[o + i * 4 + 3] = t;
        }
    }

    private float follow(float now, float aim, float dt, float t) { return now + (aim - now) * U.ease(dt, t); }

    private static final float[][] UP = {{1, 0, 0}, {0, 1, 0}, {0, 0, 1}};

    public void step(Skier s, Course c, float dt) {
        clock += dt;
        boolean ride = s.state == Skier.RIDE, fall = s.state == Skier.TUMBLE;
        lean = follow(lean, fall ? 0 : s.lean, dt, 0.03f);
        tuck = follow(tuck, ride && !s.finished ? U.step(0.15f, 1, s.tuck) : 0, dt, 0.10f);
        float want = 0.16f + s.squat * 0.72f + 0.14f * U.clamp(s.load - 1.1f, 0, 1.2f);
        if (s.state == Skier.STAND) want = 0.20f + 0.05f * U.sin(clock * 2.3f + s.id);
        // Between two turns the body rises and lightens, then sinks into the next.
        float change = U.sat(U.abs(s.leanRate) / 5.5f);
        want -= 0.16f * change * (1 - tuck);
        crouch = follow(crouch, U.clamp(want, 0.03f, 0.95f), dt, 0.07f);
        turnTo = follow(turnTo, U.clamp(-s.yawRate * 0.42f, -0.5f, 0.5f), dt, 0.10f);
        look = follow(look, s.steering ? U.clamp(U.wrap(s.want - s.heading) * 0.8f, -0.7f, 0.7f) : 0, dt, 0.09f);
        armOut = follow(armOut, s.air ? 1.0f : s.bump > 0 ? 0.9f : 0.32f + 0.25f * U.abs(s.lean), dt, 0.09f);
        spread = follow(spread, s.state == Skier.STAND ? 0.5f : s.air ? 0.3f : U.abs(s.lean) * 0.7f, dt, 0.1f);
        stagger = follow(stagger, s.bump, dt, 0.04f);
        happy = follow(happy, cheer, dt, 0.25f);
        // Joy comes in waves: both poles up, one pump with the right, one with the left, and a hop from the knees.
        party = cheer > 0 ? party + dt : 0;
        tumble = fall ? Math.min(1, tumble + dt * 7) : follow(tumble, 0, dt, 0.24f);
        float side = Math.signum(s.lean);
        // The inside pole touches the snow as one turn becomes the next.
        if (ride && !s.air && side != lastSide && U.abs(s.leanRate) > 1.0f && tuck < 0.5f) { if (side > 0) plantL = 1; else plantR = 1; }
        if (U.abs(s.lean) > 0.06f) lastSide = side;
        plantL = Math.max(0, plantL - dt * 3.1f);
        plantR = Math.max(0, plantR - dt * 3.1f);
        face(s, dt);
        pose(s, c, dt);
        scarf(s, dt);
    }

    /** Someone waiting shifts from ski to ski, looks about and bounces in the knees; the face goes with the day. */
    private void face(Skier s, float dt) {
        boolean stand = s.state == Skier.STAND, done = s.finished;
        float me = clock + s.id * 3.7f;
        idle = follow(idle, stand ? 1 : done && s.speed() < 4 ? 0.6f : 0, dt, 0.15f);
        sway = 0.045f * U.sin(me * 1.15f) + 0.02f * U.sin(me * 2.6f + 1);
        float beat = me % 7.3f;
        bounce = beat < 1.5f ? U.abs(U.sin(beat * 6.283f)) * (1 - beat / 1.5f) : 0;
        // Eyes jump to a new place now and then, and the head comes after them.
        int look = (int) (me / 1.7f);
        float gx = U.hash(look * 13 + s.id) * 2 - 1, gy = U.hash(look * 29 + s.id) - 0.5f;
        glanceX = follow(glanceX, stand || done ? gx : 0, dt, 0.03f);
        glanceY = follow(glanceY, stand || done ? gy : 0, dt, 0.03f);
        idleTurn = follow(idleTurn, gx * 0.42f, dt, 0.22f);
        float b = me % 3.1f;
        lids = b < 0.14f ? U.abs(b - 0.07f) / 0.07f : 1;
        goggles = follow(goggles, stand || done ? 1 : 0, dt, 0.22f);
        float joy = Math.max(happy, 0);
        glad = follow(glad, done ? joy : s.state == Skier.TUMBLE ? 0 : 0.55f, dt, 0.2f);
        keen = follow(keen, s.state == Skier.RIDE && !done ? 0.8f : done && joy < 0.3f ? 0.35f : 0, dt, 0.2f);
        mouth = follow(mouth, s.state == Skier.TUMBLE ? 1 : done ? joy : s.air && s.airTime > 0.25f ? 0.9f : 0.12f, dt, 0.08f);
    }

    private float idleTurn, party;

    /** How far an arm is thrown up while cheering, -1..1. */
    private float pump(int arm) {
        float t = party % 3.2f;
        if (t < 1.2f) return U.sin(t * 10.5f);
        return (t < 2.2f) == (arm == 0) ? U.sin((t - 1.2f) * 12.6f) : -0.9f;
    }

    private void pose(Skier s, Course c, float dt) {
        float inv = 1 / U.sqrt(1 + s.ground[1] * s.ground[1] + s.ground[2] * s.ground[2]);
        // The snow's own up, kept calm over small lumps and in the air.
        float k = U.ease(dt, s.air ? 0.35f : 0.05f);
        if (fresh) k = 1;
        up0 += (-s.ground[1] * inv - up0) * k;
        up1 += (inv - up1) * k;
        up2 += (-s.ground[2] * inv - up2) * k;
        float[] N = unit(v(up0, up1, up2));
        float[] F = v(U.sin(s.heading), 0, U.cos(s.heading));
        float d = dot(F, N);
        F = unit(add(F, N, -d));
        float[] L = M4.cross(N, F);
        float airUp = U.sat(s.airTime * 3) * (s.air ? 1 : 0);
        float[] base = v(s.x, s.y, s.z);
        if (tumble > 0.01f) {
            // Rolls over like a rag doll, turning about its own middle.
            float a = s.state == Skier.TUMBLE ? s.tumbleSpin * s.tumbleSide : 0;
            float[] mid = add(base, N, 0.42f);
            N = turn(N, F, a);
            L = turn(L, F, a);
            float[] X = L;
            float p = 0.5f * U.sin(a) * tumble;
            N = turn(N, X, p);
            F = turn(F, X, p);
            base = add(add(mid, N, -0.42f), v(0, 1, 0), 0.10f * tumble);
        }
        // A trick goes round the middle of the body; sliding along a rail the skis lie across it.
        grab = follow(grab, s.trick != 0 ? 1 : 0, dt, 0.07f);
        grind = follow(grind, s.grind, dt, 0.06f);
        float[] SKY = v(0, 1, 0);
        if (s.flip != 0 || s.twirl != 0) {
            float[] mid = add(base, N, 0.75f);
            N = turn(N, L, s.flip); F = turn(F, L, s.flip);
            F = turn(F, N, s.twirl); L = turn(L, N, s.twirl);
            base = add(mid, N, -0.75f);
            if (s.flip != 0) SKY = N;
        }
        if (grind > 0.01f) { F = turn(F, N, 1.15f * grind); L = turn(L, N, 1.15f * grind); }
        System.arraycopy(base, 0, root, 0, 3);
        float th = lean * 0.96f, cr = U.mix(U.mix(U.mix(crouch, 0.92f, tumble), 0.95f, grab), 0.5f, grind);
        // Hips: over the feet, leaned into the turn, a little behind when low.
        float hip = U.mix(0.885f, 0.50f, cr);
        float[] B = add(v(N[0] * U.cos(th), N[1] * U.cos(th), N[2] * U.cos(th)), L, U.sin(th));
        float[] P = add(add(base, B, hip), F, -0.06f - 0.17f * cr);
        P = add(P, L, U.sin(clock * 23) * 0.03f * stagger);
        P = add(add(P, L, sway * idle), N, -0.055f * bounce * idle - 0.075f * happy * (0.5f - 0.5f * U.sin(party * 10.5f)));
        System.arraycopy(P, 0, hipAt, 0, 3);
        // Upper body: more upright than the legs, turned to where the run goes, folded forward when low.
        float upper = th * 0.42f + 0.13f * happy * U.sin(party * 2), bend = 0.26f + 0.42f * cr + 0.50f * tuck + 0.12f * U.sat(U.abs(th)) - 0.35f * happy + 0.25f * tumble;
        float[] FF = turn(F, N, turnTo * 0.6f + idleTurn * 0.25f * idle), LL = M4.cross(N, FF);
        float[] C = unit(add(v(N[0] * U.cos(upper), N[1] * U.cos(upper), N[2] * U.cos(upper)), LL, U.sin(upper)));
        float[] axis = unit(add(v(C[0] * U.cos(bend), C[1] * U.cos(bend), C[2] * U.cos(bend)), FF, U.sin(bend)));
        float[][] chest = frame(axis, FF);
        float[] pa = unit(add(add(v(0, 0, 0), B, 0.6f), axis, 0.7f));
        float[][] pel = frame(pa, turn(F, N, turnTo * 0.25f));
        set(PELVIS, UP, v(0, 0.92f, 0), pel, P);
        float[] waist = add(P, pel[1], 0.11f);
        set(CHEST, UP, v(0, 1.03f, 0), chest, waist);
        float[] nk = add(waist, chest[1], 0.39f);
        // The head stays level and looks where they want to go.
        float bow = s.finished ? 0.28f * (1 - happy) * idle : 0;
        float[] hf = turn(FF, SKY, look + idleTurn * idle - 1.0f * grind);
        if (s.flip == 0) hf[1] = hf[1] * 0.35f - 0.06f + 0.10f * glanceY * idle - bow;
        float[] hu = unit(add(SKY, axis, 0.35f));
        float[] hs = unit(M4.cross(hu, hf));
        hu = unit(add(M4.cross(unit(hf), hs), L, U.sin(th) * 0.25f));
        set(HEAD, UP, v(0, 1.42f, 0), frame(hu, hf), nk);
        front[0] = U.sin(s.heading);
        front[1] = U.cos(s.heading);
        rear[0] = -chest[2][0];
        neck[0] = nk[0] - chest[2][0] * 0.10f + chest[1][0] * 0.02f;
        rear[1] = -chest[2][1];
        neck[1] = nk[1] - chest[2][1] * 0.10f + chest[1][1] * 0.02f;
        rear[2] = -chest[2][2];
        neck[2] = nk[2] - chest[2][2] * 0.10f + chest[1][2] * 0.02f;

        // ---- Legs
        float edge = U.clamp(lean * 0.92f, -1.0f, 1.0f);
        for (int i = 0; i < 2; i++) {
            int sd = i == 0 ? 1 : -1, bone = i == 0 ? LEFT : RIGHT;
            // The inside ski runs a little ahead and the feet part as the lean grows.
            float ahead = 0.10f * U.clamp(lean * sd * 1.3f, -1, 1), out = 0.115f + 0.07f * spread + 0.05f * tuck + 0.13f * s.plough;
            float[] foot = add(add(base, L, sd * out), F, ahead);
            float splay = s.air ? sd * 0.03f : -sd * 0.30f * s.plough, tip = s.air ? 0.10f + 0.16f * U.sin(Math.min(3, s.airTime * 2)) : 0;
            if (tumble > 0.02f) { foot = add(foot, L, sd * 0.16f * tumble); splay += sd * 0.5f * tumble; tip += 0.4f * tumble * (i == 0 ? 1 : -0.6f); }
            else if (!s.air && s.on == null) {
                float h = c.height(foot[0], foot[2], g);
                foot[1] = U.clamp(h, foot[1] - 0.12f, foot[1] + 0.12f);
            }
            // Rolled on its edge the ski turns about that edge, so the boot lifts a little.
            foot = add(foot, N, 0.028f + 0.045f * U.abs(U.sin(edge)));
            float[] ff = turn(turn(F, N, splay), L, -tip), fn = turn(N, F, -edge);
            fn = unit(add(fn, ff, -dot(fn, ff)));
            float[][] fr = frame(fn, ff);
            set(bone + FOOT, UP, v(sd * 0.105f, 0.0f, 0), fr, foot);
            float[] ank = add(add(foot, fr[1], ANK[1]), fr[2], ANK[2]);
            float[] hj = add(add(P, pel[0], sd * HIP[0]), pel[1], HIP[1] - 0.92f);
            // Knees go forward over the toes and drive into the turn.
            float[] pole = add(add(F, L, U.sin(th) * 0.55f + sd * 0.05f), N, 0.15f);
            float[] knee = joint(hj, ank, TH, SN, pole);
            float[][] rest = frame(unit(v(-(KNEE[0] - HIP[0]) * sd, HIP[1] - KNEE[1], -KNEE[2])), v(0, 0, 1));
            set(bone + THIGH, rest, v(sd * HIP[0], HIP[1], 0), frame(add(hj, knee, -1), pole), hj);
            float[][] rest2 = frame(unit(v(0, KNEE[1] - ANK[1], KNEE[2] - ANK[2])), v(0, 0, 1));
            float[] shin = add(knee, ank, -1);
            set(bone + SHIN, rest2, v(sd * ANK[0], ANK[1], ANK[2]), frame(shin, add(pole, fr[2], 0.6f)), ank);
        }

        // ---- Arms and poles
        for (int i = 0; i < 2; i++) {
            int sd = i == 0 ? 1 : -1, bone = i == 0 ? LEFT : RIGHT;
            float plant = i == 0 ? plantL : plantR, pl = U.sin(U.PI * U.sat(plant));
            float[] sh = add(add(add(waist, chest[0], sd * SH[0]), chest[1], SH[1] - 1.03f), chest[2], SH[2]);
            // Hand from the shoulder, in the frame of the chest: out, down, ahead.
            float ox = 0.20f + 0.20f * armOut, oy = -0.27f + 0.22f * armOut * (s.air ? 1 : 0.3f), oz = 0.27f - 0.10f * armOut;
            ox += pl * -0.04f; oz += pl * 0.13f; oy += pl * 0.07f;
            if (s.air) { oy += 0.05f * U.sin(clock * 9 + i * 2); oz -= 0.05f; }
            ox = U.mix(ox, -0.09f, tuck); oy = U.mix(oy, -0.10f, tuck); oz = U.mix(oz, 0.40f, tuck);
            float st = s.state == Skier.STAND ? 1 : 0, pu = s.push > 0 && !s.finished && s.state == Skier.RIDE && s.stateTime < 1.2f ? U.sin(U.sat(s.push) * U.PI) : 0;
            ox = U.mix(ox, 0.22f, st); oy = U.mix(oy, -0.20f, st); oz = U.mix(oz, 0.32f, st);
            oz = U.mix(oz, -0.30f, pu); oy = U.mix(oy, -0.36f, pu);
            ox = U.mix(ox, 0.26f, happy); oy = U.mix(oy, 0.30f + 0.17f * pump(i), happy); oz = U.mix(oz, 0.12f - 0.10f * pump(i), happy);
            if (grab > 0.01f) { ox = U.mix(ox, i == 0 ? 0.05f : 0.42f, grab); oy = U.mix(oy, i == 0 ? -0.42f : 0.16f, grab); oz = U.mix(oz, i == 0 ? 0.26f : 0.02f, grab); }
            if (grind > 0.01f) { ox = U.mix(ox, 0.44f, grind); oy = U.mix(oy, 0.02f + 0.05f * U.sin(clock * 7 + i * 2), grind); oz = U.mix(oz, 0.06f, grind); }
            ox = U.mix(ox, 0.34f, tumble); oy = U.mix(oy, 0.10f * sd, tumble);
            float[] hand = add(add(add(sh, chest[0], sd * ox), chest[1], oy), chest[2], oz);
            float[] elbowTo = add(add(add(v(0, 0, 0), chest[0], sd * (0.55f + 0.4f * tuck)), chest[1], -0.75f + 0.3f * tuck), chest[2], -0.45f);
            float[] el = joint(sh, hand, UA, FA + 0.045f, elbowTo);
            float[] ra = v(-SA * sd, CA, 0);
            // Elbows bend about the same line the sleeve was cut on.
            float[][] rest = frame(ra, v(0, 0, 1));
            float[] ua = add(sh, el, -1), fa = add(el, hand, -1);
            float[] fwd = add(chest[2], chest[0], -sd * 0.3f);
            set(bone + UARM, rest, v(SH[0] * sd, SH[1], SH[2]), frame(ua, fwd), sh);
            float[] re = v((SH[0] + SA * UA) * sd, SH[1] - CA * UA, SH[2]);
            float[][] ff = frame(fa, add(fwd, chest[1], 0.5f));
            set(bone + FARM, rest, re, ff, el);
            float[] grip = add(el, unit(add(hand, el, -1)), FA + 0.055f);
            // Poles trail behind, swing forward to touch the snow, and lie under the arms in a tuck.
            float[] down = add(add(v(-N[0], -N[1], -N[2]), F, U.mix(-0.95f, 0.18f, pl)), L, sd * (0.10f + 0.25f * armOut * (1 - pl)));
            float[] tk = add(add(v(-F[0], -F[1], -F[2]), N, -0.02f), L, sd * 0.10f);
            float[] dr = new float[3];
            for (int q = 0; q < 3; q++) dr[q] = U.mix(down[q], tk[q], tuck);
            if (st > 0) dr = add(v(-N[0], -N[1], -N[2]), F, 0.12f);
            if (happy > 0.01f) for (int q = 0; q < 3; q++) dr[q] = U.mix(dr[q], -N[q] * 0.5f + L[q] * sd * 0.7f, happy);
            float[] rh = v((SH[0] + SA * (UA + FA + 0.055f)) * sd, SH[1] - CA * (UA + FA + 0.055f), SH[2]);
            set(bone + POLE, UP, rh, frame(v(-dr[0], -dr[1], -dr[2]), F), grip);
        }
        flex = s.air ? 0.02f : -0.030f * U.sat(U.abs(lean)) - 0.01f * U.clamp(s.load - 1, 0, 1);
    }

    /** Where a knee or elbow goes between a and b, bending towards pole. */
    private static float[] joint(float[] a, float[] b, float la, float lb, float[] pole) {
        float[] d = add(b, a, -1);
        float L = U.sqrt(dot(d, d)), m = (la + lb) * 0.998f;
        float l = U.clamp(L, U.abs(la - lb) + 0.02f, m);
        for (int i = 0; i < 3; i++) d[i] /= Math.max(1e-4f, L);
        float x = (la * la - lb * lb + l * l) / (2 * l), h = U.sqrt(Math.max(0, la * la - x * x));
        float[] p = unit(add(pole, d, -dot(pole, d)));
        return add(add(a, d, x), p, h);
    }

    private void scarf(Skier s, float dt) {
        float seg = 0.095f;
        for (int t = 0; t < 2; t++) {
            float[] p = tail[t], w = was[t];
            float sx = (t == 0 ? 0.05f : -0.03f);
            float ax = neck[0] + U.cos(s.heading) * sx, ay = neck[1], az = neck[2] - U.sin(s.heading) * sx;
            if (fresh) for (int i = 0; i < KNOTS; i++) { p[i * 3] = w[i * 3] = ax; p[i * 3 + 1] = w[i * 3 + 1] = ay - i * seg; p[i * 3 + 2] = w[i * 3 + 2] = az - 0.12f; }
            // The whole tail rides along; only the air and its own weight pull at it.
            float mx = s.vx * dt, my = s.vy * dt, mz = s.vz * dt, v = s.speed();
            float flap = U.sat(v / 14);
            for (int i = 1; i < KNOTS; i++) {
                int o = i * 3;
                float vx = p[o] - w[o], vy = p[o + 1] - w[o + 1], vz = p[o + 2] - w[o + 2];
                w[o] = p[o]; w[o + 1] = p[o + 1]; w[o + 2] = p[o + 2];
                // Speed through the air slows it towards still air.
                float k = 1 - U.exp(-dt * (1.2f + 0.16f * v));
                float gx = U.sin(clock * (13 + t * 2) - i * 0.95f + t * 2) * 7.5f * flap * i / KNOTS, gy = U.sin(clock * (10.5f + t) - i * 0.8f + t) * 8f * flap * i / KNOTS;
                p[o] += vx * (1 - k) + gx * U.cos(s.heading) * dt * dt * 6;
                p[o + 1] += vy * (1 - k) - 9.8f * dt * dt * (1 - 0.35f * flap) + gy * dt * dt * 6;
                p[o + 2] += vz * (1 - k) - gx * U.sin(s.heading) * dt * dt * 6;
            }
            p[0] = ax; p[1] = ay; p[2] = az;
            for (int it = 0; it < 6; it++) for (int i = 1; i < KNOTS; i++) {
                int o = i * 3;
                float dx = p[o] - p[o - 3], dy = p[o + 1] - p[o - 2], dz = p[o + 2] - p[o - 1], l = Math.max(1e-4f, U.sqrt(dx * dx + dy * dy + dz * dz));
                float e = (l - seg) / l, a = i == 1 ? 1 : 0.5f;
                if (i > 1) {
                    // Knitted wool does not fold sharply.
                    float fx = p[o] - p[o - 6], fy = p[o + 1] - p[o - 5], fz = p[o + 2] - p[o - 4], fl = Math.max(1e-4f, U.sqrt(fx * fx + fy * fy + fz * fz)), least = 1.72f * seg;
                    if (fl < least) { float q = (least - fl) / fl * 0.5f; p[o] += fx * q; p[o + 1] += fy * q; p[o + 2] += fz * q; }
                    dx = p[o] - p[o - 3]; dy = p[o + 1] - p[o - 2]; dz = p[o + 2] - p[o - 1];
                    l = Math.max(1e-4f, U.sqrt(dx * dx + dy * dy + dz * dz));
                    e = (l - seg) / l;
                }
                p[o] -= dx * e * a; p[o + 1] -= dy * e * a; p[o + 2] -= dz * e * a;
                if (tumble < 0.3f && it > 2) behind(p, o);
                if (i > 1) { p[o - 3] += dx * e * 0.5f; p[o - 2] += dy * e * 0.5f; p[o - 1] += dz * e * 0.5f; }
            }
        }
        fresh = false;
    }

    /** Keeps a knot on the outside of the back instead of hanging through the body. */
    private void behind(float[] p, int o) {
        float bx = neck[0] - hipAt[0], by = neck[1] - hipAt[1], bz = neck[2] - hipAt[2], l2 = bx * bx + by * by + bz * bz;
        float t = U.clamp(((p[o] - hipAt[0]) * bx + (p[o + 1] - hipAt[1]) * by + (p[o + 2] - hipAt[2]) * bz) / l2, -0.5f, 1.5f);
        float dx = p[o] - hipAt[0] - bx * t, dy = p[o + 1] - hipAt[1] - by * t, dz = p[o + 2] - hipAt[2] - bz * t;
        float out = dx * rear[0] + dy * rear[1] + dz * rear[2], rx = dx - out * rear[0], ry = dy - out * rear[1], rz = dz - out * rear[2];
        // A rounded back, fading out below the hem.
        float side2 = (rx * rx + ry * ry + rz * rz) / (0.27f * 0.27f), deep = 0.215f * U.sqrt(Math.max(0, 1 - side2)) * (t < 0 ? 1 + 2 * t : 1);
        if (side2 >= 1 || out >= deep) return;
        p[o] += rear[0] * (deep - out);
        p[o + 1] += rear[1] * (deep - out);
        p[o + 2] += rear[2] * (deep - out);
    }

    private final float[] front = {0, 1};

    public void reset() { fresh = true; }
}
