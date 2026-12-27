package ashore.gfx;

/** How a body is held: hips, pelvis, chest and head, and which way every limb points, seen from the way the person faces. */
public final class Pose {
    /** 0 hips (leg lengths above standing), 3 pelvis, 7 chest, 11 head; from 15 each arm: upper, fore, elbow side; from 33 each leg: thigh, shin, knee side, toes. The side at plus x first. */
    public final float[] v = new float[57];
    /** How far fingers are closed, 0 to 1. */
    public float gripL = .25f, gripR = .25f;

    public Pose() { v[6] = v[10] = v[14] = 1; for (int s = 0; s < 2; s++) { int a = 15 + s * 9, l = 33 + s * 12; float x = s == 0 ? 1 : -1; set(a, x * .15f, -1, .02f); set(a + 3, x * .08f, -1, .12f); set(a + 6, 0, 0, 1); set(l, x * .04f, -1, .02f); set(l + 3, 0, -1, -.05f); set(l + 6, 0, 0, 1); set(l + 9, x * .1f, -.45f, .9f); } }
    public Pose set(int o, float x, float y, float z) { v[o] = x; v[o + 1] = y; v[o + 2] = z; return this; }
    public Pose copy(Pose p) { System.arraycopy(p.v, 0, v, 0, 57); gripL = p.gripL; gripR = p.gripR; return this; }

    /** A moment of a recording; u counts in whole clips when it loops, else in seconds. */
    public Pose read(People.Clip c, float u, boolean loop) {
        float f = loop ? (u - (float) Math.floor(u)) * c.n : V.clamp(u / c.sec, 0, .9999f) * (c.n - 1); int i = (int) f; float t = f - i; int j = loop ? (i + 1) % c.n : Math.min(c.n - 1, i + 1); i = Math.min(i, c.n - 1);
        for (int k = 0; k < 57; k++) v[k] = c.v[i * 57 + k] * (1 - t) + c.v[j * 57 + k] * t;
        return this;
    }
    /** Goes part of the way towards another pose; a and b limit it to some channels. */
    public Pose blend(Pose p, float t, int a, int b) {
        if (t <= 0) return this; if (t > 1) t = 1;
        for (int k = a; k < b; ) {
            if (k < 3) { v[k] += (p.v[k] - v[k]) * t; k++; continue; }
            if (k < 15) { float d = 0; for (int i = 0; i < 4; i++) d += v[k + i] * p.v[k + i]; float s = d < 0 ? -1 : 1; for (int i = 0; i < 4; i++) v[k + i] += (p.v[k + i] * s - v[k + i]) * t; k += 4; continue; }
            for (int i = 0; i < 3; i++) v[k + i] += (p.v[k + i] - v[k + i]) * t; k += 3;
        }
        if (b > 15) { gripL += (p.gripL - gripL) * t; gripR += (p.gripR - gripR) * t; } return this;
    }
    public Pose blend(Pose p, float t) { return blend(p, t, 0, 57); }
    public Pose arm(int side, float ux, float uy, float uz, float fx, float fy, float fz, float t) { int o = 15 + side * 9; mix(o, ux, uy, uz, t); mix(o + 3, fx, fy, fz, t); return this; }
    public Pose elbow(int side, float x, float y, float z, float t) { mix(21 + side * 9, x, y, z, t); return this; }
    public Pose leg(int side, float ux, float uy, float uz, float fx, float fy, float fz, float t) { int o = 33 + side * 12; mix(o, ux, uy, uz, t); mix(o + 3, fx, fy, fz, t); return this; }
    private void mix(int o, float x, float y, float z, float t) { float l = V.len(x, y, z); v[o] += (x / l - v[o]) * t; v[o + 1] += (y / l - v[o + 1]) * t; v[o + 2] += (z / l - v[o + 2]) * t; }
    /** Turns pelvis (0), chest (1) or head (2) further. */
    public Pose twist(int part, float yaw, float pitch, float roll) { float[] a = new float[9], b = V.euler(yaw, pitch, roll); V.fromQuat(v, 3 + part * 4, a); V.mul3(b, a, a); V.toQuat(a, v, 3 + part * 4); return this; }
    public Pose turnTo(int part, float yaw, float pitch, float roll, float t) { float[] q = new float[4]; V.toQuat(V.euler(yaw, pitch, roll), q, 0); int k = 3 + part * 4; float d = 0; for (int i = 0; i < 4; i++) d += v[k + i] * q[i]; float s = d < 0 ? -1 : 1; for (int i = 0; i < 4; i++) v[k + i] += (q[i] * s - v[k + i]) * t; return this; }
}
