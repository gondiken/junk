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
        REACH = 27, LW = 28, RW = 31, N = 34;
    final float[] v = new float[N];

    /** Rows of 3x4 matrices ready for the shader. */
    final float[] out = new float[Figure.BONES * 12];
    private final float[] rp = new float[9], rc = new float[9], rh = new float[9], rt = new float[9], base = new float[9];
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
        p[PX] = -p[PX]; p[YAW] = -p[YAW]; p[ROLL] = -p[ROLL]; p[CYAW] = -p[CYAW]; p[CROLL] = -p[CROLL]; p[HYAW] = -p[HYAW];
        swap(p, LH, RH); swap(p, LF, RF); swap(p, LW, RW);
        float f = p[LFP]; p[LFP] = p[RFP]; p[RFP] = f;
        f = p[LTOE]; p[LTOE] = -p[RTOE]; p[RTOE] = -f;
    }

    private static void swap(float[] p, int l, int r) {
        for (int i = 0; i < 3; i++) { float f = p[l + i]; p[l + i] = p[r + i] * (i == 0 ? -1 : 1); p[r + i] = f * (i == 0 ? -1 : 1); }
    }

    // 3x3 matrices, row major.
    private static void rot(float[] o, float yaw, float pitch, float roll) {
        float cy = U.cos(yaw), sy = U.sin(yaw), cx = U.cos(pitch), sx = U.sin(pitch), cz = U.cos(roll), sz = U.sin(roll);
        // Ry * Rx * Rz
        o[0] = cy * cz + sy * sx * sz; o[1] = -cy * sz + sy * sx * cz; o[2] = sy * cx;
        o[3] = cx * sz; o[4] = cx * cz; o[5] = -sx;
        o[6] = -sy * cz + cy * sx * sz; o[7] = sy * sz + cy * sx * cz; o[8] = cy * cx;
    }

    private static void mul(float[] o, float[] x, float[] y) {
        for (int r = 0; r < 3; r++) for (int k = 0; k < 3; k++) o[r * 3 + k] = x[r * 3] * y[k] + x[r * 3 + 1] * y[3 + k] + x[r * 3 + 2] * y[6 + k];
    }

    private static void at(float[] o, float[] m, float x, float y, float z, float[] from) {
        for (int r = 0; r < 3; r++) o[r] = m[r * 3] * x + m[r * 3 + 1] * y + m[r * 3 + 2] * z + from[r];
    }

    private void put(int bone, float[] m, float[] w, float jx, float jy, float jz) {
        int o = bone * 12;
        for (int r = 0; r < 3; r++) {
            out[o + r * 4] = m[r * 3]; out[o + r * 4 + 1] = m[r * 3 + 1]; out[o + r * 4 + 2] = m[r * 3 + 2];
            out[o + r * 4 + 3] = w[r] - (m[r * 3] * jx + m[r * 3 + 1] * jy + m[r * 3 + 2] * jz);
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
        rot(rt, v[HYAW], v[HPITCH], 0); mul(rh, rc, rt);
        at(neck, rc, 0, Figure.NECK_Y - Figure.CHEST_Y, 0, chest);
        put(Figure.HEAD, rh, neck, 0, Figure.NECK_Y, 0);
        for (int k = 0; k < 2; k++) {
            float side = k == 0 ? 1 : -1;
            int h = k == 0 ? LH : RH, w = k == 0 ? LW : RW;
            at(s, rc, side * Figure.SHOULDER_X, Figure.SHOULDER_Y - Figure.CHEST_Y, 0, chest);
            at(t, rc, side * Figure.SHOULDER_X + v[h], Figure.SHOULDER_Y - Figure.CHEST_Y + v[h + 1], v[h + 2], chest);
            float r = v[REACH];
            if (r > 0) { at(a, base, v[w], v[w + 1], v[w + 2], o); for (int i = 0; i < 3; i++) t[i] = U.lerp(t[i], a[i], r); }
            // Elbows point back, down and out; more outward when the arms are up.
            float up = U.clamp((t[1] - s[1]) / 0.4f, 0, 1);
            dir(pole, rc, side * (0.35f + 0.6f * up), -0.55f, -0.8f + 0.3f * up);
            limb(s, t, Figure.UARM, Figure.LARM, pole);
            int bone = k == 0 ? Figure.UARM_L : Figure.UARM_R;
            float sx = side * Figure.SHOULDER_X;
            float dc = U.cos(Figure.DROOP), ds = U.sin(Figure.DROOP);
            aimX(rt, s, b, pole, side); put(bone, rt, s, sx, Figure.SHOULDER_Y, 0);
            aimX(rt, b, t, pole, side); put(bone + 1, rt, b, sx + side * Figure.UARM * dc, Figure.SHOULDER_Y - Figure.UARM * ds, 0);
            put(bone + 2, rt, t, sx + side * (Figure.UARM + Figure.LARM) * dc, Figure.SHOULDER_Y - (Figure.UARM + Figure.LARM) * ds, 0);
        }
        for (int k = 0; k < 2; k++) {
            float side = k == 0 ? 1 : -1;
            int f = k == 0 ? LF : RF, bone = k == 0 ? Figure.THIGH_L : Figure.THIGH_R;
            float toe = v[k == 0 ? LTOE : RTOE], fp = v[k == 0 ? LFP : RFP];
            at(s, rp, side * Figure.HIP_X, Figure.HIP_Y - Figure.PELVIS_Y, 0, hip);
            at(t, base, v[f], v[f + 1], v[f + 2], o);
            dir(pole, rp, side * 0.12f + U.sin(toe) * 0.8f, 0.05f, 1);
            limb(s, t, Figure.THIGH, Figure.SHIN, pole);
            aimY(rt, s, b, pole); put(bone, rt, s, side * Figure.HIP_X, Figure.HIP_Y, 0);
            aimY(rt, b, t, pole); put(bone + 1, rt, b, side * Figure.HIP_X, Figure.HIP_Y - Figure.THIGH, 0);
            rot(c9, toe + v[YAW] * 0.5f, fp, 0); mul(rt, base, c9);
            put(bone + 2, rt, t, side * Figure.HIP_X, Figure.ANKLE, 0);
        }
    }

    private final float[] c9 = new float[9];

    private static void dir(float[] o, float[] m, float x, float y, float z) { for (int r = 0; r < 3; r++) o[r] = m[r * 3] * x + m[r * 3 + 1] * y + m[r * 3 + 2] * z; }

    /** Two-bone reach: puts the middle joint in b, pulls the target t in if it is too far. */
    private void limb(float[] from, float[] to, float l1, float l2, float[] pole) {
        float dx = to[0] - from[0], dy = to[1] - from[1], dz = to[2] - from[2], d = Math.max(1e-4f, U.sqrt(dx * dx + dy * dy + dz * dz));
        float max = (l1 + l2) * 0.997f, min = Math.abs(l1 - l2) + 0.06f, e = U.clamp(d, min, max);
        dx /= d; dy /= d; dz /= d;
        if (e != d) { to[0] = from[0] + dx * e; to[1] = from[1] + dy * e; to[2] = from[2] + dz * e; }
        float q = (l1 * l1 - l2 * l2 + e * e) / (2 * e), h = U.sqrt(Math.max(0, l1 * l1 - q * q));
        float p = pole[0] * dx + pole[1] * dy + pole[2] * dz, ux = pole[0] - p * dx, uy = pole[1] - p * dy, uz = pole[2] - p * dz, l = U.sqrt(ux * ux + uy * uy + uz * uz);
        if (l < 1e-3f) { ux = 0; uy = 0; uz = 1; l = 1; }
        b[0] = from[0] + dx * q + ux / l * h; b[1] = from[1] + dy * q + uy / l * h; b[2] = from[2] + dz * q + uz / l * h;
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
