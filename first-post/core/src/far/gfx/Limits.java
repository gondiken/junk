package far.gfx;

/**
 * What the joints of a person allow. Every joint has a way it turns and an end to that; whatever has worked out a body, planned movement,
 * recordings, physics or all of them at once, no joint is ever drawn beyond that end.
 */
public final class Limits {
    private static final int L = Body.LEFT;
    /** The joints that are watched, by the bone below them, on one side; and their names. */
    public static final int ANKLE = 0, KNEE = 1, HIP = 2, ELBOW = 3, SHOULDER = 4, WRIST = 5, TOES = 6, NECK = 7, BACK = 8, APART = 9, KINDS = 10;
    public static final String[] NAMES = {"ankle", "knee", "hip", "elbow", "shoulder", "wrist", "toes", "neck", "back", "out of joint"};
    private static final int[] FROM = {Body.SHIN, Body.THIGH, Body.PELVIS, Body.UARM, Body.CHEST, Body.FARM, Body.FOOT, Body.CHEST, Body.PELVIS}, TO = {Body.FOOT, Body.SHIN, Body.THIGH, Body.FARM, Body.UARM, Body.HAND, Body.TOE, Body.HEAD, Body.CHEST};
    private static final float DEG = (float) Math.PI / 180;

    private final Body b;
    private final float k;
    /** Angles of the joint looked at last, in degrees, for the check. */
    public final float[] at = new float[3];
    private final float[] q = new float[9];

    public Limits(Body b, float k) { this.b = b; this.k = k; }

    /** The lower bone seen from the upper one. */
    private void between(float[] m, int up, int low) {
        up *= 12; low *= 12;
        for (int y = 0; y < 3; y++) for (int x = 0; x < 3; x++) q[y * 3 + x] = (m[up + y] * m[low + x] + m[up + 4 + y] * m[low + 4 + x] + m[up + 8 + y] * m[low + 8 + x]) / (k * k);
    }

    private static float asin(float a) { return (float) Math.asin(Math.max(-1, Math.min(1, a))) / DEG; }
    private static float atan(float a, float b) { return (float) Math.atan2(a, b) / DEG; }

    /** By how many degrees a joint is past its end, or centimetres for one that has come apart; 0 for a sound one. */
    public float past(float[] m, int kind, int side) {
        int s = side * L;
        if (kind == APART) {
            float most = 0;
            for (int j = 0; j < TO.length; j++) if (j != NECK && j != BACK && j != SHOULDER) most = Math.max(most, gap(m, FROM[j] + (FROM[j] > Body.CHEST ? s : 0), TO[j] + s));
            at[0] = most * 100; at[1] = at[2] = 0;
            return Math.max(0, most * 100 - 3);
        }
        int up = FROM[kind] + (FROM[kind] > Body.CHEST ? s : 0), low = TO[kind] + (TO[kind] > Body.HEAD ? s : 0);
        between(m, up, low);
        float d = side == 0 ? 1 : -1;
        switch (kind) {
            case ANKLE: case TOES:
                // Up, out and tilted, as seen from the shin.
                at[0] = asin(-q[5]); at[1] = atan(-q[2] * d, q[8]); at[2] = atan(q[3], q[4]);
                return kind == ANKLE ? over(at[0], -70, 38, at[1], -40, 50, at[2], -40, 40) : over(at[0], -50, 80, at[1], -20, 20, at[2], -20, 20);
            case NECK: case BACK:
                at[0] = asin(-q[5]); at[1] = atan(-q[2], q[8]); at[2] = atan(q[3], q[4]);
                return kind == NECK ? over(at[0], -50, 50, at[1], -75, 75, at[2], -42, 42) : over(at[0], -100, 45, at[1], -65, 65, at[2], -50, 50);
            case KNEE: case ELBOW: {
                // Seen along the hinge: how far bent, how far to the side of the hinge, and how far wrung.
                float[] a = hinge(up), c = hinge(low);
                float x = 0, y = 0, z = 0, w = 0, v = 0;
                for (int i = 0; i < 3; i++) for (int j = 0; j < 3; j++) { float n = q[i * 3 + j]; x += a[i * 3] * n * c[j * 3]; y += a[i * 3 + 1] * n * c[j * 3]; z += a[i * 3 + 2] * n * c[j * 3]; w += a[i * 3 + 2] * n * c[j * 3 + 2]; v += a[i * 3 + 2] * n * c[j * 3 + 1]; }
                at[0] = atan(kind == KNEE ? -y : y, x); at[1] = asin(z); at[2] = atan(v, w);
                if (at[0] < -120) at[0] += 360;
                return over(at[0], -8, kind == KNEE ? 158 : 160, at[1], -12, 12, at[2], -35, 35);
            }
            case HIP: {
                // Where the thigh points: forward, and out to its side; resting it points down.
                float[] a = hinge(low);
                float x = 0, y = 0, z = 0;
                for (int j = 0; j < 3; j++) { x += q[j] * a[j * 3]; y += q[3 + j] * a[j * 3]; z += q[6 + j] * a[j * 3]; }
                at[1] = asin(x * d); at[0] = atan(-z, -y); at[2] = 0;
                if (at[0] < -100) at[0] += 360;
                // Close to the split the front is hard to tell from the back.
                if (Math.abs(at[1]) > 70) at[0] = 0;
                return over(at[0], -50, 135, at[1], -45, 80, 0, -1, 1);
            }
            case SHOULDER: {
                float[] a = hinge(low);
                float x = 0, y = 0, z = 0;
                for (int j = 0; j < 3; j++) { x += q[j] * a[j * 3]; y += q[3 + j] * a[j * 3]; z += q[6 + j] * a[j * 3]; }
                // Across the body an arm goes in front of it, never behind.
                at[0] = asin(z); at[1] = asin(-x * d); at[2] = asin(y);
                return Math.max(Math.max(0, at[0] - asin(behind(x * d, y))), Math.max(0, at[1] - 62));
            }
            default:
                float tr = q[0] + q[4] + q[8];
                at[0] = (float) Math.acos(Math.max(-1, Math.min(1, (tr - 1) / 2))) / DEG; at[1] = at[2] = 0;
                return Math.max(0, at[0] - 85);
        }
    }

    private float[] hinge(int bone) { return b.frame[bone]; }

    private static float over(float a, float a0, float a1, float b, float b0, float b1, float c, float c0, float c1) {
        return Math.max(Math.max(Math.max(a0 - a, a - a1), Math.max(b0 - b, b - b1)), Math.max(Math.max(c0 - c, c - c1), 0));
    }

    /** How far a joint has come apart: where the upper bone has it and where the lower one has. */
    private float gap(float[] m, int up, int low) {
        float[] r = b.rest[low];
        float d = 0;
        for (int y = 0; y < 3; y++) { float e = 0; for (int x = 0; x < 3; x++) e += (m[up * 12 + y * 4 + x] - m[low * 12 + y * 4 + x]) * r[x]; e += m[up * 12 + y * 4 + 3] - m[low * 12 + y * 4 + 3]; d += e * e; }
        return (float) Math.sqrt(d);
    }

    /** How far back an arm can point that points so far out and up: a good way hanging down, little when raised, not at all across the chest. */
    private static float behind(float out, float up) {
        float free = up < -0.8f ? 0.75f : up < 0 ? 0.75f - 0.30f * (up + 0.8f) / 0.8f : up < 0.8f ? 0.45f - 0.10f * up / 0.8f : 0.37f;
        return Math.max(-0.75f, free - 1.5f * Math.max(0, -out - 0.10f));
    }

    // ---- Holding a body to them --------------------------------------------------------------------------------

    /** What hangs from a bone, itself included; the right limb, and those in the middle. */
    private static final int[][] BELOW = new int[Body.BONES][];
    static {
        int l = L, f = Body.FINGERS;
        for (int s = 0; s < 2; s++) {
            int o = s * l;
            BELOW[Body.UARM + o] = new int[]{Body.UARM + o, Body.FARM + o, Body.HAND + o, f + s * 2, f + s * 2 + 1};
            BELOW[Body.FARM + o] = new int[]{Body.FARM + o, Body.HAND + o, f + s * 2, f + s * 2 + 1};
            BELOW[Body.HAND + o] = new int[]{Body.HAND + o, f + s * 2, f + s * 2 + 1};
            BELOW[Body.THIGH + o] = new int[]{Body.THIGH + o, Body.SHIN + o, Body.FOOT + o, Body.TOE + o};
            BELOW[Body.SHIN + o] = new int[]{Body.SHIN + o, Body.FOOT + o, Body.TOE + o};
            BELOW[Body.FOOT + o] = new int[]{Body.FOOT + o, Body.TOE + o};
            BELOW[Body.TOE + o] = new int[]{Body.TOE + o};
        }
        BELOW[Body.HEAD] = new int[]{Body.HEAD};
        BELOW[Body.CHEST] = new int[]{Body.CHEST, Body.NECK, Body.HEAD, Body.CLAV, Body.UARM, Body.FARM, Body.HAND, Body.CLAV + l, Body.UARM + l, Body.FARM + l, Body.HAND + l, f, f + 1, f + 2, f + 3};
    }
    private final float[] n = new float[9], t = new float[9], turn = new float[9], u0 = new float[3], u1 = new float[3], p0 = new float[3], p1 = new float[3], r0 = new float[3], r1 = new float[3], c0 = new float[3], c1 = new float[3];
    /** How far the last body had to be changed, in degrees at the joint that was furthest out. */
    public float changed;

    private static float clip(float a, float lo, float hi) { return Math.max(lo, Math.min(hi, a)); }

    /** Brings every joint that is past its end back to it, limb by limb from the trunk outwards, and takes arms and legs out of the body. */
    public void hold(float[] m) {
        changed = 0;
        for (int s = 0; s < 2; s++) for (int j = 0; j < LIMBS.length; j++) seat(m, j == 0 ? Body.PELVIS : LIMBS[j] - 1 + s * L, LIMBS[j] + s * L);
        free(m, Body.CHEST, Body.PELVIS, 1, BACK);
        free(m, Body.HEAD, Body.CHEST, 1, NECK);
        for (int s = 0; s < 2; s++) {
            aim(m, s, HIP); aim(m, s, SHOULDER);
            hinged(m, s, KNEE); hinged(m, s, ELBOW);
        }
        feet(m);
        for (int i = 0; i < 8; i++) {
            if (!apart(m, i)) break;
            for (int s = 0; s < 2; s++) { aim(m, s, SHOULDER); aim(m, s, HIP); hinged(m, s, ELBOW); }
        }
        for (int s = 0; s < 2; s++) wrist(m, s);
        neck(m);
    }

    private static final int[] LIMBS = {Body.THIGH, Body.SHIN, Body.FOOT, Body.UARM, Body.FARM, Body.HAND};
    /** As far as a joint may come apart, in metres: less than anybody can see. */
    private static final float LOOSE = 0.02f;

    /** A limb knocked out of its joint goes back into it, with all that hangs on it. */
    private void seat(float[] m, int up, int low) {
        float g = gap(m, up, low);
        if (g <= LOOSE) return;
        changed = Math.max(changed, g * 100);
        float[] r = b.rest[low];
        spot(m, up, r, p0); spot(m, low, r, p1);
        float k = 1 - LOOSE / g;
        for (int j : BELOW[low]) for (int y = 0; y < 3; y++) m[j * 12 + y * 4 + 3] += (p0[y] - p1[y]) * k;
    }

    /** The feet and the neck, for somebody nothing else has touched. */
    public void ends(float[] m) { feet(m); free(m, Body.HEAD, Body.CHEST, 1, NECK); neck(m); }

    /** The neck shares out the turn between chest and head, and stands on the one and carries the other. */
    private void neck(float[] m) {
        int c = Body.CHEST * 12, h = Body.HEAD * 12, e = Body.NECK * 12;
        // Halfway between two turns, made square again.
        for (int x = 0; x < 3; x++) for (int y = 0; y < 3; y++) n[y * 3 + x] = m[c + y * 4 + x] + m[h + y * 4 + x];
        float l = (float) Math.sqrt(n[1] * n[1] + n[4] * n[4] + n[7] * n[7]);
        if (l < 1e-4f) return;
        n[1] /= l; n[4] /= l; n[7] /= l;
        float d = n[0] * n[1] + n[3] * n[4] + n[6] * n[7];
        n[0] -= d * n[1]; n[3] -= d * n[4]; n[6] -= d * n[7];
        l = (float) Math.sqrt(n[0] * n[0] + n[3] * n[3] + n[6] * n[6]);
        if (l < 1e-4f) return;
        n[0] /= l; n[3] /= l; n[6] /= l;
        n[2] = n[3] * n[7] - n[6] * n[4]; n[5] = n[6] * n[1] - n[0] * n[7]; n[8] = n[0] * n[4] - n[3] * n[1];
        float[] a = b.rest[Body.NECK], q = b.rest[Body.HEAD];
        spot(m, Body.CHEST, a, p0);
        for (int y = 0; y < 3; y++) {
            for (int x = 0; x < 3; x++) m[e + y * 4 + x] = n[y * 3 + x] * k;
            m[e + y * 4 + 3] = p0[y] - m[e + y * 4] * a[0] - m[e + y * 4 + 1] * a[1] - m[e + y * 4 + 2] * a[2];
        }
        spot(m, Body.NECK, q, p0); spot(m, Body.HEAD, q, p1);
        for (int y = 0; y < 3; y++) m[h + y * 4 + 3] += p0[y] - p1[y];
    }

    private void feet(float[] m) {
        for (int s = 0; s < 2; s++) {
            float d = s == 0 ? 1 : -1;
            free(m, Body.FOOT + s * L, Body.SHIN + s * L, d, ANKLE);
            free(m, Body.TOE + s * L, Body.FOOT + s * L, d, TOES);
        }
    }

    /** Ball joints that are told by how far up, out and tilted they are. */
    private void free(float[] m, int low, int up, float d, int kind) {
        float o = past(m, kind, low >= Body.CLAV + L ? 1 : 0);
        if (o <= 0) return;
        changed = Math.max(changed, o);
        float a, b, c;
        if (kind == ANKLE) { a = clip(at[0], -70, 38); b = clip(at[1], -40, 50); c = clip(at[2], -40, 40); }
        else if (kind == TOES) { a = clip(at[0], -50, 80); b = clip(at[1], -20, 20); c = clip(at[2], -20, 20); }
        else if (kind == BACK) { a = clip(at[0], -100, 45); b = clip(at[1], -65, 65); c = clip(at[2], -50, 50); }
        else { a = clip(at[0], -50, 50); b = clip(at[1], -75, 75); c = clip(at[2], -42, 42); }
        a *= DEG; b *= -d * DEG; c *= DEG;
        float sa = (float) Math.sin(a), ca = (float) Math.cos(a), sb = (float) Math.sin(b), cb = (float) Math.cos(b), sc = (float) Math.sin(c), cc = (float) Math.cos(c);
        n[0] = cb * cc + sb * sa * sc; n[1] = -cb * sc + sb * sa * cc; n[2] = sb * ca;
        n[3] = ca * sc; n[4] = ca * cc; n[5] = -sa;
        n[6] = -sb * cc + cb * sa * sc; n[7] = sb * sc + cb * sa * cc; n[8] = cb * ca;
        set(m, up, low);
        // The small of the back is half way between the two.
        if (kind == BACK) for (int i = 0; i < 12; i++) m[Body.SPINE * 12 + i] = (m[Body.PELVIS * 12 + i] + m[Body.CHEST * 12 + i]) / 2;
    }

    private void wrist(float[] m, int s) {
        float o = past(m, WRIST, s);
        if (o <= 0) return;
        changed = Math.max(changed, o);
        // The same way, only less far.
        float x = q[7] - q[5], y = q[2] - q[6], z = q[3] - q[1], l = (float) Math.sqrt(x * x + y * y + z * z);
        if (l < 1e-4f) return;
        spin(n, x / l, y / l, z / l, 85 * DEG);
        set(m, Body.FARM + s * L, Body.HAND + s * L);
    }

    private static void spin(float[] n, float x, float y, float z, float a) {
        float s = (float) Math.sin(a), c = (float) Math.cos(a), i = 1 - c;
        n[0] = c + x * x * i; n[1] = x * y * i - z * s; n[2] = x * z * i + y * s;
        n[3] = y * x * i + z * s; n[4] = c + y * y * i; n[5] = y * z * i - x * s;
        n[6] = z * x * i - y * s; n[7] = z * y * i + x * s; n[8] = c + z * z * i;
    }

    /** Knees and elbows. */
    private void hinged(float[] m, int s, int kind) {
        float o = past(m, kind, s);
        if (o <= 0) return;
        changed = Math.max(changed, o);
        int up = FROM[kind] + s * L, low = TO[kind] + s * L;
        float b = clip(at[0], -8, kind == KNEE ? 158 : 160) * DEG * (kind == KNEE ? -1 : 1), e = clip(at[1], -12, 12) * DEG, w = clip(at[2], -35, 35) * DEG;
        float cb = (float) Math.cos(b), sb = (float) Math.sin(b), ce = (float) Math.cos(e), se = (float) Math.sin(e), cw = (float) Math.cos(w), sw = (float) Math.sin(w);
        // Along the limb, across it, and the hinge.
        float ax = ce * cb, ay = ce * sb, az = se, yx = -sb, yy = cb, zx = -az * yy, zy = az * yx, zz = ax * yy - ay * yx;
        t[0] = ax; t[3] = ay; t[6] = az;
        t[1] = cw * yx + sw * zx; t[4] = cw * yy + sw * zy; t[7] = sw * zz;
        t[2] = cw * zx - sw * yx; t[5] = cw * zy - sw * yy; t[8] = cw * zz;
        float[] a = hinge(up), c = hinge(low);
        for (int i = 0; i < 3; i++) for (int j = 0; j < 3; j++) {
            float v = 0;
            for (int k = 0; k < 3; k++) for (int l = 0; l < 3; l++) v += a[i * 3 + k] * t[k * 3 + l] * c[j * 3 + l];
            n[i * 3 + j] = v;
        }
        set(m, up, low);
    }

    /** Hips and shoulders, by where the limb points; how it is wrung stays as it was. */
    private void aim(float[] m, int s, int kind) {
        float o = past(m, kind, s);
        if (o <= 0) return;
        changed = Math.max(changed, o);
        int up = kind == HIP ? Body.PELVIS : Body.CHEST, low = TO[kind] + s * L;
        float d = s == 0 ? 1 : -1, x = 0, y = 0, z = 0;
        float[] a = hinge(low);
        for (int j = 0; j < 3; j++) { x += q[j] * a[j * 3]; y += q[3 + j] * a[j * 3]; z += q[6 + j] * a[j * 3]; }
        if (kind == HIP) {
            float f = clip(at[0], -50, 135) * DEG, w = clip(at[1], -45, 80) * DEG, c = (float) Math.cos(w);
            u1[0] = (float) Math.sin(w) * d; u1[1] = -c * (float) Math.cos(f); u1[2] = -c * (float) Math.sin(f);
        } else {
            float out = Math.max(x * d, -0.88f), up2 = y, back = z;
            for (int i = 0; i < 6; i++) {
                back = Math.min(back, behind(out, up2));
                float r = (float) Math.sqrt(Math.max(1e-6, (1 - back * back) / Math.max(1e-6, out * out + up2 * up2)));
                out = Math.max(out * r, -0.88f); up2 *= r;
            }
            float l = (float) Math.sqrt(out * out + up2 * up2 + back * back);
            u1[0] = out / l * d; u1[1] = up2 / l; u1[2] = back / l;
        }
        // The shortest turn from the one to the other.
        float vx = y * u1[2] - z * u1[1], vy = z * u1[0] - x * u1[2], vz = x * u1[1] - y * u1[0], l = (float) Math.sqrt(vx * vx + vy * vy + vz * vz), c = x * u1[0] + y * u1[1] + z * u1[2];
        if (l < 1e-5f) return;
        spin(t, vx / l, vy / l, vz / l, (float) Math.atan2(l, c));
        for (int i = 0; i < 3; i++) for (int j = 0; j < 3; j++) n[i * 3 + j] = t[i * 3] * q[j] + t[i * 3 + 1] * q[3 + j] + t[i * 3 + 2] * q[6 + j];
        set(m, up, low);
    }

    /** Gives a bone the attitude in n towards the one above it; whatever hangs from it comes along. */
    private void set(float[] m, int up, int low) {
        up *= 12; int e = low * 12;
        for (int i = 0; i < 3; i++) for (int j = 0; j < 3; j++) t[i * 3 + j] = (m[up + i * 4] * n[j] + m[up + i * 4 + 1] * n[3 + j] + m[up + i * 4 + 2] * n[6 + j]) / k;
        for (int i = 0; i < 3; i++) for (int j = 0; j < 3; j++) turn[i * 3 + j] = (t[i * 3] * m[e + j * 4] + t[i * 3 + 1] * m[e + j * 4 + 1] + t[i * 3 + 2] * m[e + j * 4 + 2]) / k;
        square(turn);
        spot(m, low, b.rest[low == Body.CHEST ? Body.SPINE : low], p0);
        carry(m, low);
    }

    /** Small errors, multiplied from limb to limb and step to step, would grow: a turn stays a turn. */
    private static void square(float[] t) {
        float l = (float) Math.sqrt(t[0] * t[0] + t[1] * t[1] + t[2] * t[2]);
        t[0] /= l; t[1] /= l; t[2] /= l;
        float d = t[0] * t[3] + t[1] * t[4] + t[2] * t[5];
        t[3] -= d * t[0]; t[4] -= d * t[1]; t[5] -= d * t[2];
        l = (float) Math.sqrt(t[3] * t[3] + t[4] * t[4] + t[5] * t[5]);
        t[3] /= l; t[4] /= l; t[5] /= l;
        t[6] = t[1] * t[5] - t[2] * t[4]; t[7] = t[2] * t[3] - t[0] * t[5]; t[8] = t[0] * t[4] - t[1] * t[3];
    }

    /** Turns a bone and what hangs from it, by the turn worked out, about p0. */
    private void carry(float[] m, int low) {
        for (int j : BELOW[low]) {
            int e = j * 12;
            for (int x = 0; x < 4; x++) {
                float a = m[e + x], c = m[e + 4 + x], d = m[e + 8 + x];
                if (x == 3) { a -= p0[0]; c -= p0[1]; d -= p0[2]; }
                for (int y = 0; y < 3; y++) m[e + y * 4 + x] = turn[y * 3] * a + turn[y * 3 + 1] * c + turn[y * 3 + 2] * d + (x == 3 ? p0[y] : 0);
            }
        }
    }

    private static void spot(float[] m, int bone, float[] r, float[] o) { spot(m, bone, r[0], r[1], r[2], o); }
    private static void spot(float[] m, int bone, float x, float y, float z, float[] o) {
        bone *= 12;
        for (int c = 0; c < 3; c++) o[c] = m[bone + c * 4] * x + m[bone + c * 4 + 1] * y + m[bone + c * 4 + 2] * z + m[bone + c * 4 + 3];
    }

    // ---- Limbs and the body they belong to ---------------------------------------------------------------------

    /** Round-ended rods: the trunk, the neck and the head; then of each limb. */
    private static final int HIPS = 0, BELLY = 1, RIBS = 2, NAPE = 3, SKULL = 4, TRUNK = 5;
    private static final float[] WIDE = {0.105f, 0.095f, 0.10f, 0.055f, 0.085f};
    private static final float ARM = 0.036f, HAND = 0.026f, THIGH = 0.046f, SHIN = 0.038f, SOLE = 0.030f;

    private void trunk(float[] m, int i) {
        float[] a, c;
        switch (i) {
            case HIPS: a = b.rest[Body.THIGH]; c = b.rest[Body.THIGH + L]; spot(m, Body.PELVIS, a[0] - 0.045f, a[1] + 0.05f, a[2] + 0.01f, r0); spot(m, Body.PELVIS, c[0] + 0.045f, c[1] + 0.05f, c[2] + 0.01f, r1); break;
            case BELLY: a = b.rest[Body.UARM]; c = b.rest[Body.UARM + L]; spot(m, Body.CHEST, a[0] - 0.13f, a[1] - 0.24f, a[2] + 0.01f, r0); spot(m, Body.CHEST, c[0] + 0.13f, c[1] - 0.24f, c[2] + 0.01f, r1); break;
            case RIBS: a = b.rest[Body.UARM]; c = b.rest[Body.UARM + L]; spot(m, Body.CHEST, a[0] - 0.09f, a[1] - 0.07f, a[2] + 0.01f, r0); spot(m, Body.CHEST, c[0] + 0.09f, c[1] - 0.07f, c[2] + 0.01f, r1); break;
            case NAPE: spot(m, Body.CHEST, b.rest[Body.NECK], r0); spot(m, Body.HEAD, b.rest[Body.HEAD], r1); break;
            default: a = b.rest[Body.HEAD]; spot(m, Body.HEAD, a[0], a[1] + 0.02f, a[2] - 0.01f, r0); c = b.top; spot(m, Body.HEAD, c[0], c[1] - 0.095f, c[2] - 0.01f, r1);
        }
    }

    /** The rods of a limb: upper arm from its middle, forearm, hand; thigh from its middle, shin, foot. */
    private float limb(float[] m, int s, int i) {
        int o = s * L;
        switch (i) {
            case 0: spot(m, Body.UARM + o, b.rest[Body.UARM + o], c0); spot(m, Body.UARM + o, b.rest[Body.FARM + o], c1); for (int c = 0; c < 3; c++) c0[c] += (c1[c] - c0[c]) * 0.6f; return ARM;
            case 1: spot(m, Body.FARM + o, b.rest[Body.FARM + o], c0); spot(m, Body.FARM + o, b.rest[Body.HAND + o], c1); return ARM;
            case 2: { float[] f = b.finger; spot(m, Body.HAND + o, b.rest[Body.HAND + o], c0); spot(m, Body.HAND + o, s == 0 ? f[0] : -f[0], f[1], f[2], c1); return HAND; }
            case 3: spot(m, Body.THIGH + o, b.rest[Body.THIGH + o], c0); spot(m, Body.THIGH + o, b.rest[Body.SHIN + o], c1); for (int c = 0; c < 3; c++) c0[c] += (c1[c] - c0[c]) * 0.5f; return THIGH;
            case 4: spot(m, Body.SHIN + o, b.rest[Body.SHIN + o], c0); spot(m, Body.SHIN + o, b.rest[Body.FOOT + o], c1); return SHIN;
            default: { float[] h = b.rest[Body.FOOT + o], t = b.rest[Body.TOE + o]; spot(m, Body.FOOT + o, h[0], h[1] - 0.03f, h[2] + 0.04f, c0); spot(m, Body.FOOT + o, t[0], t[1], t[2] - 0.03f, c1); return SOLE; }
        }
    }

    private float near;
    private final float[] way = new float[3], spot = new float[3];

    /** The nearest places of the rods c and r: how far apart, which way, and where on c. */
    private void nearest() {
        float dx = c1[0] - c0[0], dy = c1[1] - c0[1], dz = c1[2] - c0[2], ex = r1[0] - r0[0], ey = r1[1] - r0[1], ez = r1[2] - r0[2], rx = c0[0] - r0[0], ry = c0[1] - r0[1], rz = c0[2] - r0[2];
        float a = dx * dx + dy * dy + dz * dz + 1e-9f, e = ex * ex + ey * ey + ez * ez + 1e-9f, f = ex * rx + ey * ry + ez * rz, c = dx * rx + dy * ry + dz * rz, g = dx * ex + dy * ey + dz * ez, den = a * e - g * g;
        float s = den > 1e-9f ? clip((g * f - c * e) / den, 0, 1) : 0, u = (g * s + f) / e;
        if (u < 0) { u = 0; s = clip(-c / a, 0, 1); } else if (u > 1) { u = 1; s = clip((g - c) / a, 0, 1); }
        spot[0] = c0[0] + dx * s; spot[1] = c0[1] + dy * s; spot[2] = c0[2] + dz * s;
        way[0] = spot[0] - r0[0] - ex * u; way[1] = spot[1] - r0[1] - ey * u; way[2] = spot[2] - r0[2] - ez * u;
        near = (float) Math.sqrt(way[0] * way[0] + way[1] * way[1] + way[2] * way[2]);
        if (near > 1e-5f) for (int i = 0; i < 3; i++) way[i] /= near;
    }

    /** How deep, in centimetres, the worst place of any limb is inside the body or another limb. */
    public float inside(float[] m) {
        float most = 0;
        for (int s = 0; s < 2; s++) for (int i = 0; i < 3; i++) for (int j = i == 0 ? NAPE : 0; j < TRUNK; j++) { trunk(m, j); float w = limb(m, s, i); nearest(); float deep = (WIDE[j] + w) * k - near; if (deep > most) { most = deep; at[0] = i; at[1] = j; at[2] = s; } }
        for (int i = 3; i < 6; i++) for (int j = 3; j < 6; j++) { float w = other(m, 1, j); w += limb(m, 0, i); nearest(); float deep = w * k - near; if (deep > most) { most = deep; at[0] = i; at[1] = j + 10; at[2] = 0; } }
        return most * 100;
    }

    private float other(float[] m, int s, int j) { float w = limb(m, s, j); System.arraycopy(c0, 0, r0, 0, 3); System.arraycopy(c1, 0, r1, 0, 3); return w; }

    /** Swings a limb about where it hangs so that the place found moves that far along the way found. */
    private void swing(float[] m, int bone, float far) {
        spot(m, bone, b.rest[bone], p0);
        float x = spot[0] - p0[0], y = spot[1] - p0[1], z = spot[2] - p0[2], l = (float) Math.sqrt(x * x + y * y + z * z);
        float vx = y * way[2] - z * way[1], vy = z * way[0] - x * way[2], vz = x * way[1] - y * way[0], v = (float) Math.sqrt(vx * vx + vy * vy + vz * vz);
        if (l < 0.05f || v < 0.15f * l) return;
        spin(turn, vx / v, vy / v, vz / v, clip(far / v, 0, 0.6f));
        carry(m, bone);
    }

    private static final float SOFT = 0.012f;

    /** Takes limbs out of the body and of one another. False when there was nothing to do. */
    private boolean apart(float[] m, int time) {
        boolean any = false;
        for (int s = 0; s < 2; s++) for (int i = 0; i < 3; i++) for (int j = i == 0 ? NAPE : 0; j < TRUNK; j++) {
            trunk(m, j);
            float w = limb(m, s, i);
            nearest();
            float deep = (WIDE[j] + w) * k - near - SOFT;
            if (deep <= 0) continue;
            any = true;
            // Out to its own side is always a way out; straight back or across is not.
            float d = (s == 0 ? 0.7f : -0.7f) * (1 + time * 0.4f) / k, v = 0;
            for (int c = 0; c < 3; c++) { way[c] += m[Body.CHEST * 12 + c * 4] * d; v += way[c] * way[c]; }
            v = (float) Math.sqrt(v) + 1e-6f;
            for (int c = 0; c < 3; c++) way[c] /= v;
            // Where the shoulder gives no more, the elbow has to.
            swing(m, (i > 0 && time > 1 && time % 2 == 0 ? Body.FARM : Body.UARM) + s * L, deep * 1.2f);
        }
        for (int i = 3; i < 6; i++) for (int j = 3; j < 6; j++) {
            float w = other(m, 1, j) + limb(m, 0, i);
            nearest();
            float deep = w * k - near - SOFT;
            if (deep <= 0) continue;
            any = true;
            swing(m, Body.THIGH, deep / 2 * 1.2f);
            float w2 = other(m, 0, i) + limb(m, 1, j);
            nearest();
            deep = w2 * k - near - SOFT;
            if (deep > 0) swing(m, Body.THIGH + L, deep * 1.2f);
        }
        return any;
    }
}
