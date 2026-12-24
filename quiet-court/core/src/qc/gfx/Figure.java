package qc.gfx;

import qc.sim.Athlete;

/**
 * A character: one skinned mesh, posed from scratch each frame. Feet and racket are placed first and the limbs are
 * solved to reach them, which is why the racket really meets the ball.
 */
public final class Figure {
    static final int PELVIS = 0, CHEST = 1, HEAD = 2, UARM = 3, FARM = 4, RACKET = 5, UARM2 = 6, FARM2 = 7, THIGH = 8,
            SHIN = 9, FOOT = 10, THIGH2 = 11, SHIN2 = 12, FOOT2 = 13, HAND = 14, HAND2 = 15, NECK = 16, SPINE = 17, CLAV = 18, CLAV2 = 19,
            TWIST = 20, TWIST2 = 21, TAIL = 22, BONES = 23;
    private static final String[] NAME = {"PELVIS", "CHEST", "HEAD", "UARM", "FARM", null, "UARM2", "FARM2", "THIGH", "SHIN", "FOOT", "THIGH2", "SHIN2", "FOOT2",
        "HAND", "HAND2", "NECK", "SPINE", "CLAV", "CLAV2", "FARM", "FARM2", "TAIL"};
    private static final float GRIP = 0.50f;

    public final Look look;
    public final int hand; // +1 right-handed, -1 left-handed
    private Models.Builder mesh = new Models.Builder();
    private int buffer = -1, index = -1, count, solid;
    /** What the graphics chip needs: for each bone, the change from the sculpted pose to the pose of this frame. */
    public final float[] bones = new float[BONES * 12];
    /** Each bone's frame in the world: axes in columns 0 to 2, joint in column 3. */
    private final float[] fr = new float[BONES * 12];
    /** Where each joint is in the sculpted pose, and that pose's axes. */
    private final float[][] rest = new float[BONES][3], axes = new float[BONES][9];
    private final float up1, low1, thigh1, shin1, hipY, ankleY;
    private final float[] wristFromGrip = new float[3], palmRest = new float[3], palmRest2 = new float[3], wristFromGrip2 = new float[3];
    private final float[][] handAxes = new float[2][9];

    // Smoothed animation state.
    public float x, z, yaw;
    private float stride, speed, dirR, dirF, crouch, lean, twist, headYaw;
    private float breathe;
    private final float[] hr = new float[3], hl = new float[3], rd = new float[3];
    private boolean fresh = true;
    /** Point the character looks at. */
    public float lookX, lookY, lookZ;
    /** 0 = neutral, 1 = pleased, -1 = a small shrug; eases in after a point. */
    public float mood;
    /** 0 while the ball is in play, 1 between points: stands tall with the racket lowered. */
    public float calm;
    private float moodNow, calmNow, splitT = 9;

    /** The small hop every player makes as the opponent strikes. */
    public void split() {
        splitT = 0;
    }

    // ---- Mesh --------------------------------------------------------------------------------------------------

    public Figure(Look look, int hand) {
        this.look = look;
        this.hand = hand;
        Models.load();
        Models.Body b = look.female() ? Models.female : Models.male;
        for (int i = 0; i < BONES; i++) {
            if (NAME[i] != null) rest[i] = b.joints.get(NAME[i]);
            axes[i] = new float[]{1, 0, 0, 0, 1, 0, 0, 0, 1};
        }
        limbAxes(UARM, FARM, HAND, false);
        limbAxes(UARM2, FARM2, HAND2, false);
        limbAxes(THIGH, SHIN, FOOT, true);
        limbAxes(THIGH2, SHIN2, FOOT2, true);
        axes[TWIST] = axes[FARM];
        axes[TWIST2] = axes[FARM2];
        up1 = dist(rest[UARM], rest[FARM]);
        low1 = dist(rest[FARM], rest[HAND]);
        thigh1 = dist(rest[THIGH], rest[SHIN]);
        shin1 = dist(rest[SHIN], rest[FOOT]);
        hipY = rest[THIGH][1];
        ankleY = rest[FOOT][1];
        for (int i = 0; i < 2; i++) {
            String q = i == 0 ? "" : "2";
            float[] a = b.joints.get("GRIP_axis" + q), p = b.joints.get("GRIP_palm" + q), c = b.joints.get("GRIP_centre" + q);
            float[] h = rest[i == 0 ? HAND : HAND2], w = i == 0 ? wristFromGrip : wristFromGrip2;
            frame(a[0], a[1], a[2], p[0], p[1], p[2], handAxes[i]);
            for (int k = 0; k < 3; k++) {
                w[k] = 0;
                for (int j = 0; j < 3; j++) w[k] += handAxes[i][j * 3 + k] * (h[j] - c[j]);
                (i == 0 ? palmRest : palmRest2)[k] = p[k];
            }
        }
        axes[HAND] = handAxes[0];
        axes[HAND2] = handAxes[1];
        build(b);
    }

    private static float dist(float[] a, float[] b) {
        float x = a[0] - b[0], y = a[1] - b[1], z = a[2] - b[2];
        return (float) Math.sqrt(x * x + y * y + z * z);
    }

    /** Rows x, y, z by columns right, up, back: up along (u), back as close to (b) as it can be. */
    private static void frame(float ux, float uy, float uz, float bx, float by, float bz, float[] o) {
        float l = (float) Math.sqrt(ux * ux + uy * uy + uz * uz) + 1e-9f;
        ux /= l; uy /= l; uz /= l;
        float k = bx * ux + by * uy + bz * uz;
        bx -= ux * k; by -= uy * k; bz -= uz * k;
        l = (float) Math.sqrt(bx * bx + by * by + bz * bz) + 1e-9f;
        bx /= l; by /= l; bz /= l;
        o[0] = uy * bz - uz * by; o[3] = uz * bx - ux * bz; o[6] = ux * by - uy * bx;
        o[1] = ux; o[4] = uy; o[7] = uz;
        o[2] = bx; o[5] = by; o[8] = bz;
    }

    private void limbAxes(int a, int b, int c, boolean leg) {
        float[] p = rest[a], q = rest[b], r = rest[c];
        float[] w = {r[0] - p[0], r[1] - p[1], r[2] - p[2]}, m = {q[0] - p[0], q[1] - p[1], q[2] - p[2]};
        float t = (m[0] * w[0] + m[1] * w[1] + m[2] * w[2]) / (w[0] * w[0] + w[1] * w[1] + w[2] * w[2]);
        float bx = leg ? 0 : m[0] - w[0] * t, by = leg ? 0 : m[1] - w[1] * t, bz = leg ? 1 : m[2] - w[2] * t;
        axes[a] = new float[9];
        axes[b] = new float[9];
        frame(p[0] - q[0], p[1] - q[1], p[2] - q[2], bx, by, bz, axes[a]);
        frame(q[0] - r[0], q[1] - r[1], q[2] - r[2], bx, by, bz, axes[b]);
    }

    private static final String[] HAIR = {"hair_short", "hair_bun", "hair_tail", "hair_curly", "hair_cap", "hair_bob", null, "hair_band"};

    private void build(Models.Body b) {
        float[] face = look.face();
        mesh.add(b.pieces.get("skin"), face);
        mesh.add(b.pieces.get("eyes"), face);
        mesh.add(b.pieces.get("brows"), face);
        if (b.pieces.containsKey("lashes")) mesh.add(b.pieces.get("lashes"), face);
        mesh.add(b.pieces.get("shirt"), null);
        mesh.add(b.pieces.get(look.skirt ? "skirt" : "shorts"), null);
        mesh.add(b.pieces.get("socks"), null);
        mesh.add(b.pieces.get("shoes"), null);
        if (HAIR[look.style] != null) mesh.add(b.pieces.get(HAIR[look.style]), null);
        if (look.style == Look.TAIL) mesh.add(b.pieces.get("tie"), null);
        if (look.style == Look.BAND) mesh.add(b.pieces.get("band"), null);
        if (look.style == Look.CAP) mesh.add(b.pieces.get("cap"), null);
        mesh.add(Models.racket, null);
        solid = mesh.faces;
        mesh.add(Models.strings, null);
        count = mesh.faces;
    }

    // ---- Pose --------------------------------------------------------------------------------------------------

    private float px, py, pz, cosY, sinY; // body frame: r = right of the racket side, f = forward

    /** Body-frame (racket side, up, forward) to world. */
    private void world(float r, float y, float f, float[] o) {
        float rr = r * hand;
        o[0] = x + rr * cosY - f * sinY;
        o[1] = y;
        o[2] = z - rr * sinY - f * cosY;
    }

    private static float ease(float t) {
        t = t < 0 ? 0 : t > 1 ? 1 : t;
        return t * t * (3 - 2 * t);
    }

    private static float mix(float a, float b, float t) {
        return a + (b - a) * t;
    }

    private final float[] t0 = new float[3], t1 = new float[3], t2 = new float[3], hip = new float[3], foot = new float[3];

    /**
     * Poses the character.
     * facing: angle about the vertical; 0 looks towards -z, PI towards +z.
     */
    public void pose(Athlete a, float facing, float dt, float time) {
        float vx = a == null ? 0 : a.vx, vz = a == null ? 0 : a.vz;
        if (a != null) {
            x = a.x;
            z = a.z;
        }
        float k = fresh ? 1 : 1 - (float) Math.exp(-dt * 14);
        float slow = fresh ? 1 : 1 - (float) Math.exp(-dt * 8);
        yaw = facing;
        cosY = (float) Math.cos(facing);
        sinY = (float) Math.sin(facing);
        float vr = (vx * cosY - vz * sinY) * hand, vf = -vx * sinY - vz * cosY;
        float sp = (float) Math.sqrt(vr * vr + vf * vf);
        speed += (sp - speed) * k;
        if (sp > 0.3f) {
            dirR += (vr / sp - dirR) * k;
            dirF += (vf / sp - dirF) * k;
        }
        float run = Math.min(1, speed / 3.2f);
        stride += dt * (2.6f + speed * 2.15f) * (speed > 0.25f ? 1 : 0);
        breathe += dt * 1.7f;

        boolean st = a != null && a.stroking;
        float u = st ? a.strokeT < 0 ? a.strokeT / (a.stroke == Athlete.SERVE ? 0.85f : Athlete.WIND) : a.strokeT / Athlete.FOLLOW : 2;
        int stroke = st ? a.stroke : -1;
        // Where the ball will be met, in the body frame.
        float cR = 0.72f, cY = 1.0f, cF = 0.4f;
        if (st) {
            float dx = a.hitX - x, dz = a.hitZ - z;
            cR = (dx * cosY - dz * sinY) * hand;
            cF = -dx * sinY - dz * cosY;
            cY = a.hitY;
            if (u > 0) {
                cR = Math.max(-1.7f, Math.min(1.7f, cR));
                cF = Math.max(-0.4f, Math.min(0.8f, cF));
            }
        }
        boolean back = stroke == Athlete.BACKHAND || stroke == Athlete.BACK_VOLLEY;
        boolean volley = stroke == Athlete.FORE_VOLLEY || stroke == Athlete.BACK_VOLLEY;
        boolean over = stroke == Athlete.SMASH || stroke == Athlete.SERVE;
        float near = st ? (u < 0 ? ease(1 + u) : 1 - ease(u * 1.15f)) : 0; // how fully the stroke owns the body

        // Body: bend, lean and turn.
        splitT += dt;
        moodNow += (mood - moodNow) * slow * 0.5f;
        calmNow += (calm - calmNow) * slow * 0.6f;
        float rest0 = a == null || st ? 0 : calmNow * (1 - run);
        float land = splitT < 0.42f && !st ? bump(splitT, 0.27f, 0.15f) : 0;
        float wantCrouch = a == null ? 0 : mix(0.075f, 0.015f, rest0) + 0.035f * run + 0.07f * land;
        if (st && !over) wantCrouch += near * Math.max(0, Math.min(0.30f, (0.95f - cY) * 0.55f));
        if (stroke == Athlete.SERVE && u < 0) wantCrouch = 0.02f + 0.13f * bump(1 + u, 0.72f, 0.28f);
        crouch += (wantCrouch - crouch) * k;
        float hop = 0;
        if (over && u > -0.22f && u < 0.30f) hop = 0.13f * bump(u, 0.02f, 0.27f);
        if (splitT < 0.24f && !st && a != null) hop = 0.075f * bump(splitT, 0.12f, 0.12f) * (1 - run * 0.6f);
        float tw = 0;
        if (st) {
            float wind = back ? -1.15f : volley ? 0.45f : over ? 1.05f : 1.0f;
            if (back && volley) wind = -0.55f;
            float hit = back ? -0.45f : 0.12f, end = back ? 0.35f : volley ? 0.0f : -0.65f;
            tw = u < -0.5f ? wind * ease((1 + u) * 2) : u < 0 ? mix(wind, hit, accel(1 + u * 2)) : mix(hit, end, ease(u * 2.6f)) * (1 - ease((u - 0.5f) * 2));
        }
        twist += (tw - twist) * (fresh ? 1 : 1 - (float) Math.exp(-dt * 30));
        float reachShift = st && !over ? Math.signum(cR) * Math.max(0, Math.abs(cR) - 0.85f) * 0.55f * near : 0;
        lean += ((st ? -reachShift * 0.55f : -dirR * run * 0.10f) - lean) * k;
        float sway = a == null ? 0.012f * (float) Math.sin(breathe * 0.5f) : (1 - run) * (st ? 0 : 1) * mix(0.030f * (float) Math.sin(breathe * 1.7f), 0.015f * (float) Math.sin(breathe * 0.5f), rest0);
        float bob = run * 0.028f * (float) Math.abs(Math.sin(stride)) + (a == null ? 0 : (1 - run) * (1 - rest0) * 0.012f * (float) Math.sin(breathe * 3.4f));
        world(reachShift + sway, hipY - 0.035f - crouch + bob + hop, 0, t0);
        px = t0[0]; py = t0[1]; pz = t0[2];

        // Pelvis and chest orientation: turn (about y), pitch forward and roll.
        float hipTurn = facing - twist * 0.45f * hand - dirR * hand * run * 0.45f * (st ? 0.3f : 1) - (st ? 0 : run * 0.13f * (float) Math.sin(stride));
        float chestTurn = facing - twist * hand - dirR * hand * run * 0.22f * (st ? 0 : 1) + (st ? 0 : run * 0.20f * (float) Math.sin(stride));
        float pitch = a == null ? 0.02f : mix(0.17f, 0.03f, rest0) + 0.16f * run * dirF + crouch * 0.6f;
        if (stroke == Athlete.SERVE || stroke == Athlete.SMASH) pitch = u < 0 ? mix(0.05f, -0.24f, bump(1 + u, 0.62f, 0.4f)) : 0.42f * (1 - ease(u * 1.1f)) * ease(u * 6);
        basis(PELVIS, hipTurn, pitch * 0.4f, lean * hand * 0.5f);
        place(PELVIS, px, py + rest[PELVIS][1] - hipY, pz);
        float roll = lean * hand;
        if (stroke == Athlete.SERVE) roll += hand * 0.28f * bump(u < 0 ? 1 + u : 1 - u * 2, 0.95f, 0.5f);
        basis(CHEST, chestTurn, pitch, roll);
        between(SPINE, PELVIS, CHEST);
        join(SPINE, PELVIS, 0);
        join(CHEST, SPINE, 0);

        // Head follows the ball.
        offset(CHEST, HEAD, 0, t0);
        float want = (float) Math.atan2(-(lookX - t0[0]), -(lookZ - t0[2]));
        float d = wrap(want - facing);
        d = Math.max(-1.0f, Math.min(1.0f, d));
        headYaw += (d - headYaw) * slow;
        float dist = (float) Math.sqrt((lookX - t0[0]) * (lookX - t0[0]) + (lookZ - t0[2]) * (lookZ - t0[2])) + 0.3f;
        float hp = -(float) Math.atan2(lookY - t0[1] - 0.05f, dist);
        basis(HEAD, facing + headYaw, Math.max(-0.7f, Math.min(0.4f, hp)) + 0.30f * rest0 * Math.max(0, -moodNow), 0);
        between(NECK, CHEST, HEAD);
        join(NECK, CHEST, 0);
        join(HEAD, NECK, 0);

        legs(run, st, near, stroke, u, hop, back, a == null);
        arms(st, u, stroke, back, volley, over, cR, cY, cF, run, k, a == null, a, rest0);
        hair(dt);
        finish();
        fresh = false;
    }

    private static float bump(float t, float at, float width) {
        float q = Math.abs(t - at) / width;
        return q >= 1 ? 0 : 1 - ease(q);
    }

    private static float accel(float t) {
        t = t < 0 ? 0 : t > 1 ? 1 : t;
        return t * t * t * 0.6f + t * 0.4f;
    }

    private static float wrap(float a) {
        while (a > Math.PI) a -= 6.2831853f;
        while (a < -Math.PI) a += 6.2831853f;
        return a;
    }

    private void legs(float run, boolean st, float near, int stroke, float u, float hop, boolean back, boolean idle) {
        for (int i = 0; i < 2; i++) {
            float s = i == 0 ? 1 : -1; // racket side first
            float ph = stride + (i == 0 ? 0 : 3.1415927f);
            float amp = 0.43f * run, lift = Math.max(0, (float) Math.sin(ph)) * 0.25f * run;
            float along = (float) Math.cos(ph) * amp;
            float wide = idle ? 0.115f : mix(0.25f, 0.13f, run * Math.abs(dirF)) + crouch * 0.25f;
            float r = s * wide + dirR * along, f = dirF * along + (idle ? 0 : 0.02f * s);
            if (st) {
                // Step across towards the ball, sideways on.
                float stance = near * (1 - run * 0.5f);
                float fr = back ? s : -s; // the front foot is the one away from the hitting side
                f = mix(f, stroke == Athlete.SERVE ? -s * 0.24f : fr * 0.24f, stance);
                r = mix(r, s * 0.17f + (stroke == Athlete.SERVE ? 0 : (back ? -0.08f : 0.08f)), stance);
                if (stroke == Athlete.SERVE && u > 0 && s > 0) f = mix(f, 0.45f, bump(u, 0.3f, 0.4f));
            }
            world(r, ankleY + lift + hop * (s > 0 ? 1.3f : 0.9f), f, foot);
            int t = i == 0 ? THIGH : THIGH2, sh = i == 0 ? SHIN : SHIN2, ft = i == 0 ? FOOT : FOOT2;
            offset(PELVIS, t, 0, hip);
            // Knees bend forwards and slightly out.
            world(s * 0.25f, 0, 1f, t2);
            limb(t, sh, hip, foot, thigh1, shin1, t2[0] - x, 0, t2[2] - z, t1);
            float toe = Math.max(0, -(float) Math.sin(ph)) * 0.0f + lift * 1.8f + (hop > 0 ? hop * 3 : 0);
            basis(ft, yaw - s * hand * 0.06f - dirR * hand * run * 0.5f, toe, 0);
            place(ft, t1[0], t1[1], t1[2]);
        }
    }

    private void arms(boolean st, float u, int stroke, boolean back, boolean volley, boolean over, float cR, float cY, float cF,
                      float run, float k, boolean idle, Athlete a, float rest) {
        // Resting positions: racket held in front, other hand supporting it.
        float swing = 0.19f * run * (float) Math.sin(stride);
        float r = 0.27f + 0.03f * run, y = 1.00f - crouch * 0.6f + 0.02f * (float) Math.sin(breathe * 1.7f), f = 0.33f + swing - 0.08f * run;
        float dr = 0.62f, dy = 0.50f, df = 0.50f;
        float lr = -0.19f, ly = 1.08f - crouch * 0.6f + 0.05f * run, lf = 0.34f - swing * 1.3f - 0.08f * run;
        if (rest > 0) {
            // Between points the racket hangs loosely; a point won earns a small raised hand.
            float up = rest * Math.max(0, moodNow);
            r = mix(r, 0.33f, rest); y = mix(y, 0.84f, rest); f = mix(f, 0.12f, rest);
            dr = mix(dr, 0.22f, rest); dy = mix(dy, -0.62f, rest); df = mix(df, 0.62f, rest);
            lr = mix(lr, -0.31f, rest); ly = mix(ly, 0.86f, rest); lf = mix(lf, 0.06f, rest);
            lr = mix(lr, -0.27f, up); ly = mix(ly, 1.38f + 0.05f * (float) Math.sin(breathe * 5), up); lf = mix(lf, 0.27f, up);
        }
        if (idle) {
            r = 0.24f; y = 1.17f + 0.008f * (float) Math.sin(breathe); f = 0.23f; dr = 0.34f; dy = 0.86f; df = -0.36f;
            lr = -0.225f; ly = 1.00f; lf = 0.02f;
            if (mood > 0) {
                float m = ease(mood);
                lr = mix(lr, -0.34f, m); ly = mix(ly, 1.62f + 0.03f * (float) Math.sin(breathe * 3), m); lf = mix(lf, 0.20f, m);
            }
        }
        float sharp = k;
        if (st) {
            sharp = fresh ? 1 : 1;
            float w = u < 0 ? ease((1 + u) * 2.2f) : 1 - ease((u - 0.55f) / 0.45f);
            float hr0, hy, hf, qr, qy, qf;
            if (over) {
                boolean serve = stroke == Athlete.SERVE;
                float t = 1 + u; // 0 at start, 1 at contact
                if (u < 0) {
                    // Take-back, racket drop, then up to the ball.
                    float a1 = ease(t / 0.5f), a2 = ease((t - 0.52f) / 0.26f), a3 = accel((t - 0.76f) / 0.24f);
                    hr0 = mix(mix(0.42f, 0.42f, a1), mix(0.34f, 0.20f, a3), a2);
                    hy = mix(mix(0.85f, 1.52f, a1), mix(1.55f, 2.02f, a3), a2);
                    hf = mix(mix(0.1f, -0.28f, a1), mix(-0.30f, 0.20f, a3), a2);
                    qr = mix(mix(0.2f, 0.10f, a1), mix(-0.15f, 0.05f, a3), a2);
                    qy = mix(mix(-0.4f, 0.98f, a1), mix(-0.75f, 1f, a3), a2);
                    qf = mix(mix(-0.5f, -0.2f, a1), mix(-0.65f, 0.12f, a3), a2);
                } else {
                    float e = ease(u * 2.4f);
                    hr0 = mix(0.20f, -0.38f, e); hy = mix(2.02f, 0.86f, e); hf = mix(0.20f, 0.36f, e) + 0.22f * bump(e, 0.5f, 0.5f);
                    qr = mix(0.05f, -0.55f, e); qy = mix(1f, -0.7f, e); qf = mix(0.12f, 0.1f, e) + 0.9f * bump(e, 0.5f, 0.5f);
                }
                if (u < 0) {
                    float up = serve ? ease((t - 0.12f) / 0.3f) : ease(t / 0.4f), down = ease((t - 0.70f) / 0.28f);
                    lr = mix(mix(-0.10f, -0.14f, up), -0.10f, down);
                    ly = mix(mix(0.98f, 2.02f, up), 1.15f, down);
                    lf = mix(mix(0.34f, 0.28f, up), 0.18f, down);
                } else {
                    lr = -0.14f; ly = 1.08f; lf = 0.20f;
                }
                if (!serve) w = u < 0 ? 1 : w;
            } else {
                float sg = back ? -1 : 1;
                float side = Math.max(0.35f, Math.abs(cR));
                // Hand position that puts the middle of the strings on the ball.
                float ang = Math.max(-0.75f, Math.min(0.85f, (cY - 1.02f) * 0.9f));
                float tr = sg * (float) Math.cos(ang), ty = (float) Math.sin(ang), tf = 0.10f;
                float mR = sg * side - tr * GRIP * 0.95f, mY = cY - ty * GRIP * 0.95f, mF = cF - tf * GRIP;
                float bR = sg * (volley ? 0.42f : back ? 0.40f : 0.62f), bY = volley ? 1.28f : 1.22f + 0.1f * (cY - 1), bF = volley ? 0.18f : -0.34f;
                float bqr = sg * (volley ? 0.45f : 0.42f), bqy = volley ? 0.85f : 0.80f, bqf = volley ? 0.15f : -0.42f;
                if (u < -0.42f) {
                    hr0 = bR; hy = bY; hf = bF; qr = bqr; qy = bqy; qf = bqf;
                } else if (u < 0) {
                    float e = accel((u + 0.42f) / 0.42f);
                    float dip = volley ? 0 : -0.24f * bump(e, 0.45f, 0.5f);
                    hr0 = mix(bR, mR, e); hy = mix(bY, mY, e) + dip; hf = mix(bF, mF, e);
                    qr = mix(bqr, tr, e); qy = mix(bqy, ty, e) + dip * 1.6f; qf = mix(bqf, tf, e) - 0.5f * bump(e, 0.5f, 0.5f);
                } else {
                    float e = ease(u * (volley ? 2.2f : 2.7f));
                    float eR = volley ? mR * 0.85f : -sg * (back ? 0.42f : 0.26f), eY = volley ? mY - 0.10f : back ? 1.45f : 1.48f, eF = volley ? mF + 0.22f : back ? 0.20f : 0.24f;
                    hr0 = mix(mR, eR, e); hy = mix(mY, eY, e); hf = mix(mF, eF, e) + (volley ? 0 : 0.32f * bump(e, 0.45f, 0.5f));
                    qr = mix(tr, volley ? tr : -sg * 0.55f, e); qy = mix(ty, volley ? ty + 0.2f : 0.55f, e); qf = mix(tf, volley ? 0.35f : -0.6f, e) + (volley ? 0 : 1.2f * bump(e, 0.5f, 0.5f));
                }
                if (back && !volley) {
                    lr = -0.05f; ly = 1.10f; lf = 0.36f;
                } else {
                    float e = u < 0 ? ease((u + 0.5f) * 2) : 1;
                    lr = mix(back ? 0.1f : 0.10f, -0.32f, e); ly = mix(1.28f, 1.18f, e); lf = mix(0.46f, 0.16f, e);
                }
            }
            r = mix(r, hr0, w); y = mix(y, hy, w); f = mix(f, hf, w);
            dr = mix(dr, qr, w); dy = mix(dy, qy, w); df = mix(df, qf, w);
        }
        float body = (px - x) * cosY - (pz - z) * sinY;
        // Keep targets relative to the body when it leans out to reach.
        world(r + (st && !over ? 0 : body * hand), y, f, t0);
        world(lr + body * hand, ly, lf, t1);
        float q = st ? 1 - (float) Math.pow(1 - k, 3.2) : k;
        if (fresh) q = 1;
        // Near contact, follow the target exactly so the racket is where the ball is.
        if (st && Math.abs(u) < 0.12f) q = Math.max(q, 0.85f);
        for (int i = 0; i < 3; i++) {
            float base = i == 0 ? x : i == 2 ? z : 0;
            hr[i] += (t0[i] - base - hr[i]) * q;
            hl[i] += (t1[i] - base - hl[i]) * Math.max(q * 0.8f, k);
        }
        float rx = dr * hand * cosY - df * sinY, rz = -dr * hand * sinY - df * cosY;
        rd[0] += (rx - rd[0]) * q;
        rd[1] += (dy - rd[1]) * q;
        rd[2] += (rz - rd[2]) * q;

        // How the palm sits round the handle: behind it for a forehand, in front for a backhand, on its side otherwise.
        float wantPalm = !st ? 1.0f : over ? 0.9f : back ? volley ? 1.9f : 2.7f : volley ? 0.7f : 0.25f;
        palm += (wantPalm - palm) * (fresh ? 1 : 1 - (float) Math.pow(1 - k, 1.6));

        // Shoulder girdle rises with the arm.
        t2[0] = hr[0] + x; t2[1] = hr[1]; t2[2] = hr[2] + z;
        shoulder(CLAV, UARM, t2, 1);
        offset(CLAV, UARM, 0, hip);
        // Elbows point down, out and a little back.
        world(over ? 1.0f : 0.8f, 0, -0.5f, foot);
        float ax = rd[0], ay = rd[1], az = rd[2];
        for (int pass = 0; pass < 2; pass++) {
            if (pass == 1) {
                // Aim the strings exactly at the contact point.
                if (!st || Math.abs(u) >= 0.10f || a == null) break;
                float w = 1 - Math.abs(u) / 0.10f;
                float l = (float) Math.sqrt(ax * ax + ay * ay + az * az) + 1e-4f;
                float bx = a.hitX - t2[0], by = a.hitY - t2[1], bz = a.hitZ - t2[2], m = (float) Math.sqrt(bx * bx + by * by + bz * bz) + 1e-4f;
                ax = mix(ax / l, bx / m, w); ay = mix(ay / l, by / m, w); az = mix(az / l, bz / m, w);
            }
            racketBone(t2[0], t2[1], t2[2], ax, ay, az);
            grip(HAND, palm, wristFromGrip, t2[0], t2[1], t2[2], t0);
            limb(UARM, FARM, hip, t0, up1, low1, foot[0] - x, -0.9f, foot[2] - z, t1);
            place(HAND, t1[0], t1[1], t1[2]);
            for (int i = 0; i < 3; i++) t2[i] += t1[i] - t0[i];
        }
        fr[RACKET * 12 + 3] = t2[0]; fr[RACKET * 12 + 7] = t2[1]; fr[RACKET * 12 + 11] = t2[2];
        twist(TWIST, FARM, HAND, palmRest);

        t2[0] = hl[0] + x; t2[1] = hl[1]; t2[2] = hl[2] + z;
        float two = 0;
        if (st && back && !volley) {
            // The second hand sits on the grip just above the first, wherever the arm really got to.
            two = u < 0 ? ease((1 + u) * 2.5f) : 1 - ease((u - 0.6f) / 0.4f);
            int o = RACKET * 12;
            grip(HAND2, 0.35f, wristFromGrip2, fr[o + 3] + fr[o + 1] * 0.095f, fr[o + 7] + fr[o + 5] * 0.095f, fr[o + 11] + fr[o + 9] * 0.095f, t0);
            for (int i = 0; i < 3; i++) t2[i] = mix(t2[i], t0[i], two);
        }
        shoulder(CLAV2, UARM2, t2, -1);
        offset(CLAV2, UARM2, 0, hip);
        world(idle ? -1.4f : -0.8f, 0, idle ? -0.2f : -0.5f, foot);
        limb(UARM2, FARM2, hip, t2, up1, low1, foot[0] - x, -0.9f, foot[2] - z, t1);
        // A free hand simply continues the forearm.
        follow(HAND2, FARM2, two);
        place(HAND2, t1[0], t1[1], t1[2]);
        twist(TWIST2, FARM2, HAND2, palmRest2);
    }

    private float palm = 1;

    private void shoulder(int c, int arm, float[] target, int side) {
        System.arraycopy(fr, CHEST * 12, fr, c * 12, 12);
        join(c, CHEST, 0);
        offset(CHEST, arm, 0, hip);
        float dx = target[0] - hip[0], dy = target[1] - hip[1], dz = target[2] - hip[2];
        float l = (float) Math.sqrt(dx * dx + dy * dy + dz * dz) + 1e-4f;
        int o = c * 12;
        float up = (dx * fr[o + 1] + dy * fr[o + 5] + dz * fr[o + 9]) / l;
        float t = side * (0.55f * Math.max(0, up + 0.15f) - 0.06f * Math.max(0, -up)), cs = (float) Math.cos(t), sn = (float) Math.sin(t);
        for (int i = 0; i < 3; i++, o += 4) {
            float a = fr[o], b = fr[o + 1];
            fr[o] = a * cs + b * sn;
            fr[o + 1] = b * cs - a * sn;
        }
    }

    /** Closes a hand round the racket at a point of the handle. turn 0 puts the palm behind the strings; out is the wrist. */
    private void grip(int h, float turn, float[] wrist, float gx, float gy, float gz, float[] out) {
        int r = RACKET * 12, o = h * 12;
        float c = (float) Math.cos(turn), s = (float) Math.sin(turn) * hand;
        for (int i = 0; i < 3; i++) {
            fr[o + i * 4 + 1] = fr[r + i * 4 + 1];
            fr[o + i * 4 + 2] = fr[r + i * 4 + 2] * c + fr[r + i * 4] * s;
        }
        cross(o);
        for (int i = 0; i < 3; i++) {
            float g = i == 0 ? gx : i == 1 ? gy : gz;
            out[i] = g + fr[o + i * 4] * wrist[0] + fr[o + i * 4 + 1] * wrist[1] + fr[o + i * 4 + 2] * wrist[2];
        }
    }

    /** First axis from the other two; mirrored for left-handers. */
    private void cross(int o) {
        float ux = fr[o + 1], uy = fr[o + 5], uz = fr[o + 9], bx = fr[o + 2], by = fr[o + 6], bz = fr[o + 10];
        fr[o] = (uy * bz - uz * by) * hand;
        fr[o + 4] = (uz * bx - ux * bz) * hand;
        fr[o + 8] = (ux * by - uy * bx) * hand;
    }

    private void square(int o) {
        float l = (float) Math.sqrt(fr[o + 1] * fr[o + 1] + fr[o + 5] * fr[o + 5] + fr[o + 9] * fr[o + 9]) + 1e-6f;
        for (int i = 1; i < 12; i += 4) fr[o + i] /= l;
        float k = fr[o + 1] * fr[o + 2] + fr[o + 5] * fr[o + 6] + fr[o + 9] * fr[o + 10];
        for (int i = 1; i < 12; i += 4) fr[o + i + 1] -= fr[o + i] * k;
        l = (float) Math.sqrt(fr[o + 2] * fr[o + 2] + fr[o + 6] * fr[o + 6] + fr[o + 10] * fr[o + 10]) + 1e-6f;
        for (int i = 2; i < 12; i += 4) fr[o + i] /= l;
        cross(o);
    }

    private void between(int m, int a, int b) {
        for (int i = 0; i < 12; i++) if (i % 4 != 3) fr[m * 12 + i] = (fr[a * 12 + i] + fr[b * 12 + i]) * 0.5f;
        square(m * 12);
    }

    /** Gives hand h the direction it has in the sculpted pose relative to forearm f, except for a share kept as it is. */
    private void follow(int h, int f, float keep) {
        int o = h * 12, q = f * 12;
        for (int c = 1; c < 3; c++)
            for (int i = 0; i < 3; i++) {
                float v = 0;
                for (int j = 0; j < 3; j++) {
                    // Column c of the hand's axes, seen in the forearm's sculpted axes
                    float e = 0;
                    for (int m = 0; m < 3; m++) e += axes[f][m * 3 + j] * axes[h][m * 3 + c];
                    v += fr[q + i * 4 + j] * e;
                }
                fr[o + i * 4 + c] = mix(v, fr[o + i * 4 + c], keep);
            }
        square(o);
    }

    /** The lower forearm turns half way with the hand. */
    private void twist(int t, int f, int h, float[] palmDir) {
        int o = f * 12, q = h * 12, r = t * 12;
        System.arraycopy(fr, o, fr, r, 12);
        float ux = fr[o + 1], uy = fr[o + 5], uz = fr[o + 9];
        float[] a = tw0, b = tw1;
        turned(o, axes[f], palmDir, a);
        turned(q, axes[h], palmDir, b);
        float ka = a[0] * ux + a[1] * uy + a[2] * uz, kb = b[0] * ux + b[1] * uy + b[2] * uz;
        a[0] -= ux * ka; a[1] -= uy * ka; a[2] -= uz * ka;
        b[0] -= ux * kb; b[1] -= uy * kb; b[2] -= uz * kb;
        float c = a[0] * b[0] + a[1] * b[1] + a[2] * b[2];
        float s = ux * (a[1] * b[2] - a[2] * b[1]) + uy * (a[2] * b[0] - a[0] * b[2]) + uz * (a[0] * b[1] - a[1] * b[0]);
        double w = Math.atan2(s, c + 1e-6) * 0.5;
        float cs = (float) Math.cos(w), sn = (float) Math.sin(w);
        for (int k = 0; k < 3; k += 2) {
            float x0 = fr[r + k], y0 = fr[r + 4 + k], z0 = fr[r + 8 + k];
            fr[r + k] = x0 * cs + (uy * z0 - uz * y0) * sn;
            fr[r + 4 + k] = y0 * cs + (uz * x0 - ux * z0) * sn;
            fr[r + 8 + k] = z0 * cs + (ux * y0 - uy * x0) * sn;
        }
    }

    private final float[] tw0 = new float[3], tw1 = new float[3];

    /** A direction of the sculpted pose as a bone now carries it. */
    private void turned(int o, float[] ax, float[] d, float[] out) {
        for (int i = 0; i < 3; i++) {
            out[i] = 0;
            for (int j = 0; j < 3; j++) out[i] += fr[o + i * 4 + j] * (ax[j] * d[0] + ax[3 + j] * d[1] + ax[6 + j] * d[2]);
        }
    }

    private float tailX, tailY, tailZ, tailVx, tailVy, tailVz;

    /** A ponytail hangs from the head and swings as it moves. */
    private void hair(float dt) {
        join(TAIL, HEAD, 0);
        int o = TAIL * 12, h = HEAD * 12;
        float ax = fr[o + 3], ay = fr[o + 7], az = fr[o + 11], len = 0.24f;
        if (fresh || Math.abs(tailX - ax) + Math.abs(tailZ - az) > 1.5f) {
            tailX = ax; tailY = ay - len; tailZ = az;
            tailVx = tailVy = tailVz = 0;
        }
        for (float left = Math.min(dt, 0.05f); left > 0; left -= 0.008f) {
            float t = Math.min(left, 0.008f);
            tailVy -= 22f * t;
            float drag = 1 - 9f * t, ox = tailX, oy = tailY, oz = tailZ;
            tailX += tailVx * drag * t; tailY += tailVy * drag * t; tailZ += tailVz * drag * t;
            // Stay behind the head, then at the length of the hair
            float bx = fr[h + 2], by = fr[h + 6], bz = fr[h + 10];
            float d = (tailX - ax) * bx + (tailY - ay) * by + (tailZ - az) * bz;
            if (d < 0.035f) { tailX += bx * (0.035f - d); tailY += by * (0.035f - d); tailZ += bz * (0.035f - d); }
            // It never lifts far above hanging
            tailY = Math.min(tailY, ay - len * 0.5f);
            float dx = tailX - ax, dy = tailY - ay, dz = tailZ - az, l = (float) Math.sqrt(dx * dx + dy * dy + dz * dz) + 1e-5f;
            tailX = ax + dx / l * len; tailY = ay + dy / l * len; tailZ = az + dz / l * len;
            tailVx = (tailX - ox) / t; tailVy = (tailY - oy) / t; tailVz = (tailZ - oz) / t;
        }
        fr[o + 1] = (ax - tailX) / len; fr[o + 5] = (ay - tailY) / len; fr[o + 9] = (az - tailZ) / len;
        fr[o + 2] = fr[h + 2]; fr[o + 6] = fr[h + 6]; fr[o + 10] = fr[h + 10];
        square(o);
    }

    /** Turns the frames into the changes the graphics chip applies to the sculpted mesh. */
    private void finish() {
        for (int b = 0; b < BONES; b++) {
            float[] a = axes[b], j = rest[b];
            for (int i = 0; i < 3; i++) {
                int o = b * 12 + i * 4;
                float m = 0;
                for (int c = 0; c < 3; c++) {
                    bones[o + c] = fr[o] * a[c * 3] + fr[o + 1] * a[c * 3 + 1] + fr[o + 2] * a[c * 3 + 2];
                    m += bones[o + c] * j[c];
                }
                bones[o + 3] = fr[o + 3] - m;
            }
        }
    }

    private void racketBone(float gx, float gy, float gz, float ax, float ay, float az) {
        float l = (float) Math.sqrt(ax * ax + ay * ay + az * az) + 1e-5f;
        ax /= l; ay /= l; az /= l;
        // Strings face the net as far as the racket's direction allows.
        float fx = -sinY, fy = 0.05f, fz = -cosY;
        float d = fx * ax + fy * ay + fz * az;
        if (Math.abs(d) > 0.94f) { fx = 0; fy = 1; fz = 0; d = ay; }
        fx -= ax * d; fy -= ay * d; fz -= az * d;
        l = (float) Math.sqrt(fx * fx + fy * fy + fz * fz) + 1e-5f;
        fx /= l; fy /= l; fz /= l;
        float sx = ay * fz - az * fy, sy = az * fx - ax * fz, sz = ax * fy - ay * fx;
        int o = RACKET * 12;
        fr[o] = sx; fr[o + 1] = ax; fr[o + 2] = fx; fr[o + 3] = gx;
        fr[o + 4] = sy; fr[o + 5] = ay; fr[o + 6] = fy; fr[o + 7] = gy;
        fr[o + 8] = sz; fr[o + 9] = az; fr[o + 10] = fz; fr[o + 11] = gz;
    }

    /** Centre of the strings in the world. */
    public void sweetSpot(float[] o) {
        int b = RACKET * 12;
        for (int i = 0; i < 3; i++) o[i] = bones[b + i * 4 + 1] * 0.475f + bones[b + i * 4 + 3];
    }

    /** Rotation: turn about y, then pitch forward, then roll. Mirroring for left-handers happens in the mesh x. */
    private void basis(int b, float turn, float pitch, float roll) {
        float c = (float) Math.cos(turn), s = (float) Math.sin(turn), cp = (float) Math.cos(pitch), sp = (float) Math.sin(pitch);
        float cr = (float) Math.cos(roll), sr = (float) Math.sin(roll);
        // Forward is -z; a positive pitch tips the top forwards.
        float ux = -s * sp, uy = cp, uz = -c * sp;           // up
        float bx = s * cp, by = sp, bz = c * cp;             // back (+z axis)
        float rx = c, ry = 0, rz = -s;                       // right
        float ax = rx * cr + ux * sr, ay = ry * cr + uy * sr, az = rz * cr + uz * sr;
        float qx = ux * cr - rx * sr, qy = uy * cr - ry * sr, qz = uz * cr - rz * sr;
        int o = b * 12;
        float m = hand;
        fr[o] = ax * m; fr[o + 1] = qx; fr[o + 2] = bx;
        fr[o + 4] = ay * m; fr[o + 5] = qy; fr[o + 6] = by;
        fr[o + 8] = az * m; fr[o + 9] = qz; fr[o + 10] = bz;
    }

    /** Puts a bone's joint at a point. */
    private void place(int b, float wx, float wy, float wz) {
        fr[b * 12 + 3] = wx;
        fr[b * 12 + 7] = wy;
        fr[b * 12 + 11] = wz;
    }

    /** Where the joint of bone b is when it is carried by bone a. */
    private void offset(int a, int b, float lift, float[] out) {
        int o = a * 12;
        float dx = rest[b][0] - rest[a][0], dy = rest[b][1] - rest[a][1] + lift, dz = rest[b][2] - rest[a][2];
        for (int i = 0; i < 3; i++) out[i] = fr[o + i * 4] * dx + fr[o + i * 4 + 1] * dy + fr[o + i * 4 + 2] * dz + fr[o + i * 4 + 3];
    }

    private final float[] jo = new float[3];

    private void join(int b, int a, float lift) {
        offset(a, b, lift, jo);
        place(b, jo[0], jo[1], jo[2]);
    }

    /** Two-bone reach from root to target, bending towards the pole. end receives where the limb really got to. */
    private void limb(int a, int b, float[] root, float[] target, float l1, float l2, float polX, float polY, float polZ, float[] end) {
        float dx = target[0] - root[0], dy = target[1] - root[1], dz = target[2] - root[2];
        float d = (float) Math.sqrt(dx * dx + dy * dy + dz * dz) + 1e-5f;
        dx /= d; dy /= d; dz /= d;
        d = Math.max(0.12f, Math.min((l1 + l2) * 0.998f, d));
        float c = (l1 * l1 + d * d - l2 * l2) / (2 * l1 * d);
        float s = (float) Math.sqrt(Math.max(0, 1 - c * c));
        float k = polX * dx + polY * dy + polZ * dz;
        float qx = polX - dx * k, qy = polY - dy * k, qz = polZ - dz * k;
        float l = (float) Math.sqrt(qx * qx + qy * qy + qz * qz) + 1e-5f;
        qx /= l; qy /= l; qz /= l;
        float mx = root[0] + (dx * c + qx * s) * l1, my = root[1] + (dy * c + qy * s) * l1, mz = root[2] + (dz * c + qz * s) * l1;
        end[0] = root[0] + dx * d; end[1] = root[1] + dy * d; end[2] = root[2] + dz * d;
        segment(a, root[0], root[1], root[2], mx, my, mz, qx, qy, qz, a >= THIGH);
        segment(b, mx, my, mz, end[0], end[1], end[2], qx, qy, qz, a >= THIGH);
    }

    /** Points a bone's rest direction (-y) from one joint to the next; the bend direction fixes the roll. */
    private void segment(int b, float ax, float ay, float az, float ex, float ey, float ez, float qx, float qy, float qz, boolean leg) {
        float ux = ax - ex, uy = ay - ey, uz = az - ez;
        float l = (float) Math.sqrt(ux * ux + uy * uy + uz * uz) + 1e-6f;
        ux /= l; uy /= l; uz /= l;
        // Knees bend towards the front (-z), elbows towards the back (+z).
        float s = leg ? -1 : 1;
        float bx = qx * s, by = qy * s, bz = qz * s;
        float k = bx * ux + by * uy + bz * uz;
        bx -= ux * k; by -= uy * k; bz -= uz * k;
        l = (float) Math.sqrt(bx * bx + by * by + bz * bz) + 1e-6f;
        bx /= l; by /= l; bz /= l;
        float rx = uy * bz - uz * by, ry = uz * bx - ux * bz, rz = ux * by - uy * bx;
        int o = b * 12;
        fr[o] = rx * hand; fr[o + 1] = ux; fr[o + 2] = bx;
        fr[o + 4] = ry * hand; fr[o + 5] = uy; fr[o + 6] = by;
        fr[o + 8] = rz * hand; fr[o + 9] = uz; fr[o + 10] = bz;
        place(b, ax, ay, az);
    }

    // ---- Drawing -----------------------------------------------------------------------------------------------

    /** Draws the solid parts, or the strings of the racket, which let the background through. */
    public void draw(Gl gl, boolean strings) {
        if (buffer < 0) {
            buffer = gl.buffer(mesh.v, mesh.n * Models.Builder.STRIDE, false);
            index = gl.indices(mesh.f, mesh.faces);
        }
        gl.bind(buffer, Models.Builder.LAYOUT);
        if (strings) gl.drawIndexed(index, solid, count - solid);
        else gl.drawIndexed(index, 0, solid);
    }

    public int triangles() {
        return count / 3;
    }

    public void lost() {
        buffer = index = -1;
    }

    public void free(Gl gl) {
        if (buffer >= 0) {
            gl.delete(buffer);
            gl.delete(index);
        }
        lost();
    }
}
