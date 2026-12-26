package farpost.gfx;

import farpost.U;

/** Where the hips, chest, head, hands and feet are; elbows and knees follow. Turns that into bone matrices. */
final class Pose {
    static final int PX = 0, PY = 1, PZ = 2, YAW = 3, PITCH = 4, ROLL = 5, CYAW = 6, CPITCH = 7, CROLL = 8, HYAW = 9, HPITCH = 10,
        /** Hands from their shoulder, in the chest's frame. */
        LH = 11, RH = 14,
        /** Ankles, in the figure's frame. */
        LF = 17, RF = 20, LFP = 23, RFP = 24, LTOE = 25, RTOE = 26,
        /** 0..1: hands reach for these points in the figure's frame instead. */
        REACH = 27, LW = 28, RW = 31,
        /** Head to one side; then 0..1: elbows point the way LE and RE say, in the chest's frame; then how far each knee turns out. */
        HROLL = 34, EW = 35, LE = 36, RE = 39, LK = 42, RK = 43, N = 44;
    final float[] v = new float[N];

    /** Rows of 3x4 matrices ready for the shader. */
    final float[] out = new float[Figure.BONES * 12];
    private final float[] rp = new float[9], rc = new float[9], rh = new float[9], rt = new float[9], base = new float[9], scaled = new float[9];
    private final float[] a = new float[3], b = new float[3], c = new float[3], s = new float[3], t = new float[3], pole = new float[3];

    static float[] stand() {
        float[] p = new float[N];
        p[PY] = 0.945f;
        p[LH] = 0.075f; p[LH + 1] = -0.485f; p[LH + 2] = 0.07f; p[RH] = -0.075f; p[RH + 1] = -0.485f; p[RH + 2] = 0.07f;
        p[LF] = 0.115f; p[LF + 1] = 0.085f; p[RF] = -0.115f; p[RF + 1] = 0.085f; p[LTOE] = 0.18f; p[RTOE] = -0.18f;
        return p;
    }

    static void blend(float[] o, float[] a, float[] b, float t) { for (int i = 0; i < N; i++) o[i] = a[i] + (b[i] - a[i]) * t; }

    /** Swaps left and right, for left-footers and dives the other way. */
    static void mirror(float[] p) {
        p[PX] = -p[PX]; p[YAW] = -p[YAW]; p[ROLL] = -p[ROLL]; p[CYAW] = -p[CYAW]; p[CROLL] = -p[CROLL]; p[HYAW] = -p[HYAW]; p[HROLL] = -p[HROLL];
        swap(p, LH, RH); swap(p, LF, RF); swap(p, LW, RW); swap(p, LE, RE);
        float f = p[LFP]; p[LFP] = p[RFP]; p[RFP] = f;
        f = p[LTOE]; p[LTOE] = -p[RTOE]; p[RTOE] = -f;
        f = p[LK]; p[LK] = -p[RK]; p[RK] = -f;
    }

    private static void swap(float[] p, int l, int r) {
        for (int i = 0; i < 3; i++) { float f = p[l + i]; p[l + i] = p[r + i] * (i == 0 ? -1 : 1); p[r + i] = f * (i == 0 ? -1 : 1); }
    }

    // 3x3 matrices, row major.
    static void rot(float[] o, float yaw, float pitch, float roll) {
        float cy = U.cos(yaw), sy = U.sin(yaw), cx = U.cos(pitch), sx = U.sin(pitch), cz = U.cos(roll), sz = U.sin(roll);
        // Ry * Rx * Rz
        o[0] = cy * cz + sy * sx * sz; o[1] = -cy * sz + sy * sx * cz; o[2] = sy * cx;
        o[3] = cx * sz; o[4] = cx * cz; o[5] = -sx;
        o[6] = -sy * cz + cy * sx * sz; o[7] = sy * sz + cy * sx * cz; o[8] = cy * cx;
    }

    static void mul(float[] o, float[] x, float[] y) {
        for (int r = 0; r < 3; r++) for (int k = 0; k < 3; k++) o[r * 3 + k] = x[r * 3] * y[k] + x[r * 3 + 1] * y[3 + k] + x[r * 3 + 2] * y[6 + k];
    }

    private static void at(float[] o, float[] m, float x, float y, float z, float[] from) {
        for (int r = 0; r < 3; r++) o[r] = m[r * 3] * x + m[r * 3 + 1] * y + m[r * 3 + 2] * z + from[r];
    }

    /** Heads, hands and feet are drawn larger than life: these are carved figures, not photographs of people. */
    static final float HEAD_SIZE = 1.20f, HAND_SIZE = 1.14f, FOOT_SIZE = 1.10f;

    private void put(int bone, float[] m, float[] w, float jx, float jy, float jz) { put(bone, m, w, jx, jy, jz, 1, 1); }

    /** wide: across and along; tall: up. */
    private void put(int bone, float[] n, float[] w, float jx, float jy, float jz, float wide, float tall) {
        int o = bone * 12; float[] m = scaled;
        for (int r = 0; r < 3; r++) { m[r * 3] = n[r * 3] * wide; m[r * 3 + 1] = n[r * 3 + 1] * tall; m[r * 3 + 2] = n[r * 3 + 2] * wide; }
        for (int r = 0; r < 3; r++) {
            out[o + r * 4] = m[r * 3]; out[o + r * 4 + 1] = m[r * 3 + 1]; out[o + r * 4 + 2] = m[r * 3 + 2];
            out[o + r * 4 + 3] = w[r] - (m[r * 3] * jx + m[r * 3 + 1] * jy + m[r * 3 + 2] * jz);
        }
    }

    /** The same pose seen from another spot and heading, so that whoever takes over the figure can carry on from it. */
    static void rebase(float[] p, float x0, float z0, float h0, float x1, float z1, float h1) {
        float y = p[YAW], ty = U.wrap(y + h0 - h1);
        for (int i : new int[]{PX, LF, RF, LW, RW}) {
            float wx = x0 + p[i] * U.cos(h0) + p[i + 2] * U.sin(h0) - x1, wz = z0 - p[i] * U.sin(h0) + p[i + 2] * U.cos(h0) - z1;
            p[i] = wx * U.cos(h1) - wz * U.sin(h1); p[i + 2] = wx * U.sin(h1) + wz * U.cos(h1);
        }
        p[LTOE] = U.wrap(p[LTOE] + y * 0.5f + h0 - h1) - ty * 0.5f; p[RTOE] = U.wrap(p[RTOE] + y * 0.5f + h0 - h1) - ty * 0.5f; p[YAW] = ty;
    }

    /** Turns a pose about the figure's own root and moves it. */
    static void shift(float[] p, float x, float z, float turn) {
        float c = U.cos(turn), s = U.sin(turn);
        for (int i : new int[]{PX, LF, RF, LW, RW}) { float a = p[i], b = p[i + 2]; p[i] = a * c + b * s + x; p[i + 2] = -a * s + b * c + z; }
        p[YAW] += turn; p[LTOE] += turn * 0.5f; p[RTOE] += turn * 0.5f;
    }

    /** Where the joints ended up: hips, neck, crown, then for the left and the right shoulder, elbow, wrist, hip, knee, ankle. For tests. */
    void joints(float[] o) {
        int[] b = {Figure.PELVIS, Figure.HEAD, Figure.HEAD, 3, 4, 5, 9, 10, 11, 6, 7, 8, 12, 13, 14};
        float dc = U.cos(Figure.DROOP), ds = U.sin(Figure.DROOP);
        for (int i = 0; i < 15; i++) {
            float side = i < 9 ? 1 : -1, x = 0, y = 0; int k = i < 3 ? -1 : (i - 3) % 6;
            if (i == 0) y = Figure.PELVIS_Y; else if (i == 1) y = Figure.NECK_Y; else if (i == 2) y = Figure.NECK_Y + 0.27f;
            else if (k < 3) { float a = k == 0 ? 0 : k == 1 ? Figure.UARM : Figure.UARM + Figure.LARM; x = side * (Figure.SHOULDER_X + a * dc); y = Figure.SHOULDER_Y - a * ds; }
            else { x = side * Figure.HIP_X; y = k == 3 ? Figure.HIP_Y : k == 4 ? Figure.HIP_Y - Figure.THIGH : Figure.ANKLE; }
            for (int r = 0; r < 3; r++) o[i * 3 + r] = out[b[i] * 12 + r * 4] * x + out[b[i] * 12 + r * 4 + 1] * y + out[b[i] * 12 + r * 4 + 3];
        }
    }

    /** Builds the bones for a figure standing at (x, y, z) facing heading (0 looks along +z). size scales the whole body. */
    void bones(float x, float y, float z, float heading) {
        float[] o = {x, y, z}, hip = new float[3], chest = new float[3], neck = new float[3];
        rot(base, heading, 0, 0);
        rot(rt, v[YAW], v[PITCH], v[ROLL]); mul(rp, base, rt);
        at(hip, base, v[PX], v[PY], v[PZ], o);
        put(Figure.PELVIS, rp, hip, 0, Figure.PELVIS_Y, 0);
        rot(rt, v[CYAW], v[CPITCH], v[CROLL]); mul(rc, rp, rt);
        at(chest, rp, 0, Figure.CHEST_Y - Figure.PELVIS_Y, 0, hip);
        put(Figure.CHEST, rc, chest, 0, Figure.CHEST_Y, 0);
        rot(rt, v[HYAW], v[HPITCH], v[HROLL]); mul(rh, rc, rt);
        at(neck, rc, 0, Figure.NECK_Y - Figure.CHEST_Y, 0, chest);
        put(Figure.HEAD, rh, neck, 0, Figure.NECK_Y, 0, HEAD_SIZE, HEAD_SIZE);
        for (int k = 0; k < 2; k++) {
            float side = k == 0 ? 1 : -1;
            int h = k == 0 ? LH : RH, w = k == 0 ? LW : RW;
            at(s, rc, side * Figure.SHOULDER_X, Figure.SHOULDER_Y - Figure.CHEST_Y, 0, chest);
            at(t, rc, side * Figure.SHOULDER_X + v[h], Figure.SHOULDER_Y - Figure.CHEST_Y + v[h + 1], v[h + 2], chest);
            float r = v[REACH];
            if (r > 0) { at(a, base, v[w], v[w + 1], v[w + 2], o); for (int i = 0; i < 3; i++) t[i] = U.lerp(t[i], a[i], r); }
            // The shoulder goes along with an arm that is lifted or stretched across.
            float lift = U.smooth(-0.05f, 0.45f, t[1] - s[1]);
            if (lift > 0) { dir(a, rc, -side * 0.022f * lift, 0.050f * lift, 0); for (int i = 0; i < 3; i++) s[i] += a[i]; }
            // A hand on its way past the shoulder goes round in front of it.
            float close = 0.30f - U.sqrt((t[0] - s[0]) * (t[0] - s[0]) + (t[1] - s[1]) * (t[1] - s[1]) + (t[2] - s[2]) * (t[2] - s[2]));
            if (close > 0) { dir(a, rc, side * 0.5f, -0.2f, 1.2f); for (int i = 0; i < 3; i++) t[i] += a[i] * close; }
            if (r < 1) clear(rp, hip, s, t, 1 - r);
            // Elbows point back, down and out; more outward when the arms are up.
            float up = U.clamp((t[1] - s[1]) / 0.4f, 0, 1);
            float own = 1 - U.clamp(v[EW], 0, 1); int e = k == 0 ? LE : RE;
            dir(pole, rc, side * (0.35f + 0.6f * up) * own + v[e], -0.55f * own + v[e + 1], (-0.8f + 0.3f * up) * own + v[e + 2]);
            t[1] = Math.max(t[1], 0.05f);
            // At full stretch the shoulder is pulled out after the hand, and the arm gives a little: a reach that is meant should look it.
            float give = 1;
            if (r > 0) {
                float gx = t[0] - s[0], gy = t[1] - s[1], gz = t[2] - s[2], d = Math.max(0.01f, U.sqrt(gx * gx + gy * gy + gz * gz)), over = U.clamp(d - Figure.UARM - Figure.LARM + 0.02f, 0, 0.07f) * r;
                s[0] += gx / d * over; s[1] += gy / d * over; s[2] += gz / d * over; give = 1 + r * U.clamp((d - over) / (Figure.UARM + Figure.LARM) - 1, 0, 0.20f);
            }
            limb(k, s, t, Figure.UARM * give, Figure.LARM * give, pole);
            int bone = k == 0 ? Figure.UARM_L : Figure.UARM_R;
            float sx = side * Figure.SHOULDER_X;
            float dc = U.cos(Figure.DROOP), ds = U.sin(Figure.DROOP);
            aimX(rt, s, b, pole, side); longer(rt, give); put(bone, rt, s, sx, Figure.SHOULDER_Y, 0);
            aimX(rt, b, t, pole, side); longer(rt, give); put(bone + 1, rt, b, sx + side * Figure.UARM * dc, Figure.SHOULDER_Y - Figure.UARM * ds, 0); longer(rt, 1 / give);
            put(bone + 2, rt, t, sx + side * (Figure.UARM + Figure.LARM) * dc, Figure.SHOULDER_Y - (Figure.UARM + Figure.LARM) * ds, 0, HAND_SIZE, HAND_SIZE);
        }
        for (int k = 0; k < 2; k++) {
            float side = k == 0 ? 1 : -1;
            int f = k == 0 ? LF : RF, bone = k == 0 ? Figure.THIGH_L : Figure.THIGH_R;
            float toe = v[k == 0 ? LTOE : RTOE], fp = v[k == 0 ? LFP : RFP];
            at(s, rp, side * Figure.HIP_X, Figure.HIP_Y - Figure.PELVIS_Y, 0, hip);
            at(t, base, v[f], v[f + 1], v[f + 2], o);
            dir(pole, rp, side * 0.12f + U.sin(toe) * 0.8f + v[k == 0 ? LK : RK], 0.05f + 0.9f * U.sin(U.clamp(v[PITCH], 0, 1.3f)) * U.smooth(1.0f, 0.4f, Math.abs(v[ROLL])), 1); // knees keep pointing ahead of someone bent over
            t[1] = Math.max(t[1], 0.07f); limb(2 + k, s, t, Figure.THIGH, Figure.SHIN, pole);
            aimY(rt, s, b, pole); put(bone, rt, s, side * Figure.HIP_X, Figure.HIP_Y, 0);
            aimY(rt, b, t, pole); put(bone + 1, rt, b, side * Figure.HIP_X, Figure.HIP_Y - Figure.THIGH, 0);
            // The ball of the foot goes no lower than the grass; the toes stay flat on it while the heel comes up.
            float drop = Figure.ANKLE - Figure.TOE_Y, ahead = Figure.TOE_Z * FOOT_SIZE, ball = 0;
            for (int i = 0; i < 4; i++) { ball = t[1] - drop * U.cos(fp) - ahead * U.sin(fp); if (ball >= Figure.TOE_Y - 0.003f || fp <= 0) break; fp = Math.max(0, fp - (Figure.TOE_Y - ball) / 0.10f); }
            float flat = Math.abs(v[ROLL]) < 0.9f ? U.smooth(0.085f, 0.030f, ball) : 0;
            rot(c9, toe + v[YAW] * 0.5f, fp, 0); mul(rt, base, c9);
            put(bone + 2, rt, t, side * Figure.HIP_X, Figure.ANKLE, 0, FOOT_SIZE, 1);
            at(b, rt, 0, -drop, ahead, t);
            rot(c9, toe + v[YAW] * 0.5f, fp - U.clamp(fp, 0, 1.05f) * flat, 0); mul(rt, base, c9);
            put(Figure.TOE_L + k, rt, b, side * Figure.HIP_X, Figure.TOE_Y, Figure.TOE_Z, FOOT_SIZE, 1);
        }
        if (size != 1) grow(x, z);
    }

    /** Hands stay outside the shirt and shorts: the wrist, and the palm a little further on, are pushed out of an oval round the hips. */
    private void clear(float[] m, float[] hip, float[] from, float[] to, float k) {
        float l = Math.max(0.05f, U.sqrt((to[0] - from[0]) * (to[0] - from[0]) + (to[1] - from[1]) * (to[1] - from[1]) + (to[2] - from[2]) * (to[2] - from[2])));
        for (int n = 0; n < 2; n++) {
            float on = n == 0 ? 0 : 0.10f / l, x = to[0] + (to[0] - from[0]) * on - hip[0], y = to[1] + (to[1] - from[1]) * on - hip[1], z = to[2] + (to[2] - from[2]) * on - hip[2];
            float bx = m[0] * x + m[3] * y + m[6] * z, by = m[1] * x + m[4] * y + m[7] * z, bz = m[2] * x + m[5] * y + m[8] * z, e = U.sqrt(bx * bx / (WIDE * WIDE) + bz * bz / (DEEP * DEEP));
            if (e >= 1 || e < 0.05f) continue;
            float out = (1 / e - 1) * k * U.smooth(-0.42f, -0.30f, by) * U.smooth(0.42f, 0.30f, by); dir(a, m, bx * out, 0, bz * out);
            for (int i = 0; i < 3; i++) to[i] += a[i];
        }
    }
    private static final float WIDE = 0.235f, DEEP = 0.190f;

    /** Stretches a bone along its length. */
    private static void longer(float[] m, float k) { m[0] *= k; m[3] *= k; m[6] *= k; }

    /** How tall this person is, 1 being usual. */
    float size = 1;
    private void grow(float x, float z) {
        for (int i = 0; i < out.length; i++) out[i] *= size;
        for (int b = 0; b < Figure.BONES; b++) { out[b * 12 + 3] += x * (1 - size); out[b * 12 + 11] += z * (1 - size); }
    }

    private final float[] c9 = new float[9];
    /** Which way each elbow and knee points, and the time since they last did; 0 forgets. */
    private final float[][] bend = new float[4][3]; float dt;
    /** How near the ground the middle of a knee or an elbow comes. */
    private static final float LOW = 0.055f;

    private static void dir(float[] o, float[] m, float x, float y, float z) { for (int r = 0; r < 3; r++) o[r] = m[r * 3] * x + m[r * 3 + 1] * y + m[r * 3 + 2] * z; }

    /** Two-bone reach: puts the middle joint in b, pulls the target t in if it is too far. */
    private void limb(int which, float[] from, float[] to, float l1, float l2, float[] pole) {
        float dx = to[0] - from[0], dy = to[1] - from[1], dz = to[2] - from[2], d = Math.max(1e-4f, U.sqrt(dx * dx + dy * dy + dz * dz));
        float max = (l1 + l2) * 0.997f, min = Math.abs(l1 - l2) + 0.06f, e = U.clamp(d, min, max);
        // A leg about to be straight eases into it: the knee would snap otherwise.
        if (which >= 2) { float soft = max * 0.985f; if (e > soft) e = soft + (max - soft) * (1 - U.exp(-(d - soft) / (max - soft))); }
        dx /= d; dy /= d; dz /= d;
        if (e != d) { to[0] = from[0] + dx * e; to[1] = from[1] + dy * e; to[2] = from[2] + dz * e; }
        float q = (l1 * l1 - l2 * l2 + e * e) / (2 * e), h = U.sqrt(Math.max(0, l1 * l1 - q * q));
        float p = pole[0] * dx + pole[1] * dy + pole[2] * dz, ux = pole[0] - p * dx, uy = pole[1] - p * dy, uz = pole[2] - p * dz, l = U.sqrt(ux * ux + uy * uy + uz * uz);
        if (l < 1e-3f) { ux = 0; uy = 0; uz = 1; l = 1; }
        ux /= l; uy /= l; uz /= l; float turn = 11;
        // An elbow or knee that would go into the ground swings round until it rests on it.
        if (from[1] + dy * q + uy * h < LOW && h > 0.01f && from[1] + dy * q + h > LOW) {
            float wx = dy * uz - dz * uy, wy = dz * ux - dx * uz, wz = dx * uy - dy * ux, m = h * U.sqrt(uy * uy + wy * wy), phi = U.atan2(wy, uy);
            float g = m < 1e-4f ? 0 : (float) Math.acos(U.clamp((LOW - from[1] - dy * q) / m, -1, 1)), t1 = U.wrap(phi + g), t2 = U.wrap(phi - g), th = Math.abs(t1) < Math.abs(t2) ? t1 : t2, c = U.cos(th), n = U.sin(th);
            float gx = ux * c + wx * n, gy = uy * c + wy * n; uz = uz * c + wz * n; ux = gx; uy = gy; pole[0] = ux; pole[1] = uy; pole[2] = uz; turn = 32;
        }
        // A knee or elbow swings round no faster than one can, however the wish turns.
        float[] k = bend[which]; p = k[0] * dx + k[1] * dy + k[2] * dz; float vx = k[0] - p * dx, vy = k[1] - p * dy, vz = k[2] - p * dz, vl = U.sqrt(vx * vx + vy * vy + vz * vz);
        if (dt > 0 && vl > 0.05f) {
            vx /= vl; vy /= vl; vz /= vl;
            float wx = dy * vz - dz * vy, wy = dz * vx - dx * vz, wz = dx * vy - dy * vx, a = U.atan2(ux * wx + uy * wy + uz * wz, ux * vx + uy * vy + uz * vz), most = turn * dt;
            if (Math.abs(a) > most) { a = Math.signum(a) * most; float c = U.cos(a), n = U.sin(a); ux = vx * c + wx * n; uy = vy * c + wy * n; uz = vz * c + wz * n; pole[0] = ux; pole[1] = uy; pole[2] = uz; }
        }
        k[0] = ux; k[1] = uy; k[2] = uz;
        b[0] = from[0] + dx * q + ux * h; b[1] = from[1] + dy * q + uy * h; b[2] = from[2] + dz * q + uz * h;
    }

    /** Arm bones are modelled along x with the elbow behind. */
    private static void aimX(float[] m, float[] from, float[] to, float[] pole, float side) {
        float ax = (to[0] - from[0]) * side, ay = (to[1] - from[1]) * side, az = (to[2] - from[2]) * side, l = 1 / Math.max(1e-5f, U.sqrt(ax * ax + ay * ay + az * az));
        ax *= l; ay *= l; az *= l;
        float p = pole[0] * ax + pole[1] * ay + pole[2] * az, zx = p * ax - pole[0], zy = p * ay - pole[1], zz = p * az - pole[2];
        l = 1 / Math.max(1e-5f, U.sqrt(zx * zx + zy * zy + zz * zz)); zx *= l; zy *= l; zz *= l;
        float yx = zy * az - zz * ay, yy = zz * ax - zx * az, yz = zx * ay - zy * ax, c = U.cos(Figure.DROOP), n = U.sin(Figure.DROOP) * side;
        // The model's arm already hangs by DROOP: undo that first.
        cols(m, ax * c + yx * n, ay * c + yy * n, az * c + yz * n, yx * c - ax * n, yy * c - ay * n, yz * c - az * n, zx, zy, zz);
    }

    /** Leg bones are modelled hanging down with the knee in front. */
    private static void aimY(float[] m, float[] from, float[] to, float[] pole) {
        float ax = from[0] - to[0], ay = from[1] - to[1], az = from[2] - to[2], l = 1 / Math.max(1e-5f, U.sqrt(ax * ax + ay * ay + az * az));
        ax *= l; ay *= l; az *= l;
        float p = pole[0] * ax + pole[1] * ay + pole[2] * az, zx = pole[0] - p * ax, zy = pole[1] - p * ay, zz = pole[2] - p * az;
        l = 1 / Math.max(1e-5f, U.sqrt(zx * zx + zy * zy + zz * zz)); zx *= l; zy *= l; zz *= l;
        cols(m, ay * zz - az * zy, az * zx - ax * zz, ax * zy - ay * zx, ax, ay, az, zx, zy, zz);
    }

    private static void cols(float[] m, float a, float b, float c, float d, float e, float f, float g, float h, float i) {
        m[0] = a; m[3] = b; m[6] = c; m[1] = d; m[4] = e; m[7] = f; m[2] = g; m[5] = h; m[8] = i;
    }
}
