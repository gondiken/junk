package far.gfx;

import java.io.*;

/**
 * What people do with their arms and legs. Joints have their ends, see Limits, but a leg can be crossed, wrung and lifted into places
 * nobody would ever put it while every joint is still within its own. So each limb is held against a few thousand attitudes real people
 * were recorded in, made by art/motion/people.py, and whoever strays too far from all of them is brought back towards the nearest one.
 */
final class Habit {
    private static final int D = 9, L = Body.LEFT;
    /** As far from anything recorded as a limb may go. */
    private static final float FAR = 0.29f;
    public static byte[] file;
    private static float[][] all;

    private final Body b;
    private final float k;
    /** For each of the four limbs: how it is being brought back, and the attitude it was last nearest to. */
    private final float[][] back = new float[4][6];
    private final int[] near = new int[4];
    private final float[] q = new float[D], ja = new float[3], jb = new float[3], jc = new float[3], u = new float[3], v = new float[3], n = new float[9], c0 = new float[3];

    Habit(Body b, float k) { this.b = b; this.k = k; load(); }

    void reset() { for (float[] a : back) java.util.Arrays.fill(a, 0); }

    private static synchronized void load() {
        if (all != null) return;
        try {
            DataInputStream in = new DataInputStream(file != null ? new ByteArrayInputStream(file) : new BufferedInputStream(new FileInputStream("assets/habit.bin")));
            float[][] a = new float[2][];
            for (int j = 0; j < 2; j++) {
                byte[] d = new byte[in.readInt() * D];
                in.readFully(d);
                a[j] = new float[d.length];
                for (int i = 0; i < d.length; i++) a[j][i] = d[i] / 120f;
            }
            in.close();
            all = a; file = null;
        } catch (IOException e) { throw new RuntimeException(e); }
    }

    private void joint(float[] m, int j, float[] o) { float[] r = b.rest[j]; for (int y = 0; y < 3; y++) { int e = j * 12 + y * 4; o[y] = m[e] * r[0] + m[e + 1] * r[1] + m[e + 2] * r[2] + m[e + 3]; } }

    /** Whether anything had to be brought back. */
    boolean changed;

    void hold(float[] m) {
        changed = false;
        for (int i = 0; i < 4; i++) limb(m, i);
        for (int s = 0; s < 2; s++) unwring(m, s);
    }

    private float off(float[] a, int i) { float s = 0; for (int c = 0; c < D; c++) { float e = a[i + c] - q[c]; s += e * e; } return s; }

    private void limb(float[] m, int i) {
        boolean leg = i < 2;
        int s = i % 2, up = (leg ? Body.THIGH : Body.UARM) + s * L, t = (leg ? Body.PELVIS : Body.CHEST) * 12;
        float d = s == 0 ? 1 : -1, lu = 0, lv = 0;
        joint(m, up, ja); joint(m, up + 1, jb); joint(m, up + 2, jc);
        for (int c = 0; c < 3; c++) { u[c] = jb[c] - ja[c]; v[c] = jc[c] - jb[c]; lu += u[c] * u[c]; lv += v[c] * v[c]; }
        lu = 1 / (float) Math.sqrt(lu); lv = 1 / (float) Math.sqrt(lv);
        for (int c = 0; c < 3; c++) { u[c] *= lu; v[c] *= lv; }
        for (int c = 0; c < 3; c++) {
            float g = (c == 0 ? d : 1) / k;
            q[c] = (m[t + c] * u[0] + m[t + 4 + c] * u[1] + m[t + 8 + c] * u[2]) * g; q[3 + c] = (m[t + c] * v[0] + m[t + 4 + c] * v[1] + m[t + 8 + c] * v[2]) * g;
        }
        float x = q[1] * q[5] - q[2] * q[4], y = q[2] * q[3] - q[0] * q[5], z = q[0] * q[4] - q[1] * q[3], l = (float) Math.sqrt(x * x + y * y + z * z) + 1e-6f, w = Math.min(1, l * 1.4f) * 0.8f / l;
        q[6] = x * w; q[7] = y * w; q[8] = z * w;
        float[] a = all[leg ? 0 : 1], o = back[i];
        float best = off(a, near[i]);
        // Most of the time it is still near what it was near a moment ago.
        if (best > FAR * FAR) for (int j = 0; j < a.length; j += D) { float e = off(a, j); if (e < best) { best = e; near[i] = j; } }
        float far = (float) Math.sqrt(best), g = far > FAR ? 1 - FAR / far : 0, most = 0;
        for (int c = 0; c < 6; c++) { o[c] += ((a[near[i] + c] - q[c]) * g - o[c]) * (g > 0 ? 0.6f : 0.3f); most = Math.max(most, Math.abs(o[c])); }
        if (most < 0.004f) return;
        changed = true;
        int foot = (up + 2) * 12, toe = (up + 3) * 12;
        if (leg) { System.arraycopy(m, foot, was, 0, 12); System.arraycopy(m, toe, was, 12, 12); }
        // The upper half goes to its place with all that hangs on it, then the lower half to its own.
        world(m, t, o, 0, d, c0); turn(m, up, i, 0, ja, u, c0, v);
        joint(m, up + 1, jb);
        world(m, t, o, 3, d, c0); turn(m, up, i, 1, jb, v, c0, null);
        if (leg) {
            // A foot keeps the way it points.
            joint(m, up + 2, u);
            System.arraycopy(was, 0, m, foot, 12); System.arraycopy(was, 12, m, toe, 12);
            for (int c = 0; c < 3; c++) { m[foot + c * 4 + 3] += u[c] - jc[c]; m[toe + c * 4 + 3] += u[c] - jc[c]; }
        }
    }
    private final float[] was = new float[24];

    /** The way half a limb should point, in the world. */
    private void world(float[] m, int t, float[] o, int from, float d, float[] to) {
        float x = (q[from] + o[from]) * d, y = q[from + 1] + o[from + 1], z = q[from + 2] + o[from + 2], l = 1 / ((float) Math.sqrt(x * x + y * y + z * z) + 1e-6f) / k;
        for (int c = 0; c < 3; c++) to[c] = (m[t + c * 4] * x + m[t + c * 4 + 1] * y + m[t + c * 4 + 2] * z) * l;
    }

    /** Turns a limb from one of its joints down, the shortest way from one direction to another; and another direction with it. */
    private void turn(float[] m, int up, int i, int from, float[] at, float[] f, float[] t, float[] with) {
        float x = f[1] * t[2] - f[2] * t[1], y = f[2] * t[0] - f[0] * t[2], z = f[0] * t[1] - f[1] * t[0], s = (float) Math.sqrt(x * x + y * y + z * z), c = f[0] * t[0] + f[1] * t[1] + f[2] * t[2];
        if (s < 1e-5f) return;
        spin(x / s, y / s, z / s, (float) Math.atan2(s, c));
        below(m, up, i, from, at);
        if (with != null) { float a = with[0], e = with[1], g = with[2]; for (int r = 0; r < 3; r++) with[r] = n[r * 3] * a + n[r * 3 + 1] * e + n[r * 3 + 2] * g; }
    }

    private void below(float[] m, int up, int i, int from, float[] at) {
        int s = i % 2, many = i < 2 ? 4 : 5;
        for (int j = from; j < many; j++) {
            int e = (j > 2 && i > 1 ? Body.FINGERS + s * 2 + j - 3 : up + j) * 12;
            for (int c = 0; c < 4; c++) {
                float x = m[e + c], y = m[e + 4 + c], z = m[e + 8 + c];
                if (c == 3) { x -= at[0]; y -= at[1]; z -= at[2]; }
                for (int r = 0; r < 3; r++) m[e + r * 4 + c] = n[r * 3] * x + n[r * 3 + 1] * y + n[r * 3 + 2] * z + (c == 3 ? at[r] : 0);
            }
        }
    }

    private void spin(float x, float y, float z, float a) {
        float s = (float) Math.sin(a), c = (float) Math.cos(a), i = 1 - c;
        n[0] = c + x * x * i; n[1] = x * y * i - z * s; n[2] = x * z * i + y * s;
        n[3] = y * x * i + z * s; n[4] = c + y * y * i; n[5] = y * z * i - x * s;
        n[6] = z * x * i - y * s; n[7] = z * y * i + x * s; n[8] = c + z * z * i;
    }

    /** How far a thigh is wrung about its own length, against one that has only been swung to where it is: to the right about the way it points. */
    static float wrung(float[] m, Body b, int s, float[] axis) {
        int e = (Body.THIGH + s * L) * 12, t = Body.PELVIS * 12;
        float[] f = b.frame[Body.THIGH + s * L];
        float[] a = new float[6];
        // Its length and its kneecap, as the pelvis sees them.
        for (int h = 0; h < 2; h++) {
            float x = 0, y = 0, z = 0;
            for (int c = 0; c < 3; c++) { x += m[e + c] * f[c * 3 + h]; y += m[e + 4 + c] * f[c * 3 + h]; z += m[e + 8 + c] * f[c * 3 + h]; }
            if (h == 0 && axis != null) { float l = 1 / (float) Math.sqrt(x * x + y * y + z * z); axis[0] = x * l; axis[1] = y * l; axis[2] = z * l; }
            for (int c = 0; c < 3; c++) a[h * 3 + c] = m[t + c] * x + m[t + 4 + c] * y + m[t + 8 + c] * z;
            float l = 1 / (float) Math.sqrt(a[h * 3] * a[h * 3] + a[h * 3 + 1] * a[h * 3 + 1] + a[h * 3 + 2] * a[h * 3 + 2]);
            for (int c = 0; c < 3; c++) a[h * 3 + c] *= l;
        }
        // The kneecap of a leg swung there from hanging straight down, facing front: first forwards, then out.
        float x = a[0], y = a[1], z = a[2], r = (float) Math.sqrt(y * y + z * z) + 1e-5f, kx = 0, ky = -z / r, kz = y / r;
        float cx = y * kz - z * ky, cy = z * kx - x * kz, cz = x * ky - y * kx;
        return (float) Math.atan2(cx * a[3] + cy * a[4] + cz * a[5], kx * a[3] + ky * a[4] + kz * a[5]);
    }

    /** A straight leg shows nothing of where its knee points but the way it is wrung, and hips go only so far. */
    private void unwring(float[] m, int s) {
        float a = wrung(m, b, s, u), over = Math.abs(a) - 0.70f;
        if (over <= 0) return;
        int up = Body.THIGH + s * L;
        joint(m, up, ja); joint(m, up + 1, jb); joint(m, up + 2, jc);
        // A bent knee points where it has to for the foot to be where it is.
        float x = 0, y = 0, z = 0;
        for (int c = 0; c < 3; c++) { x += (jb[c] - ja[c]) * (jc[c] - jb[c]); y += (jb[c] - ja[c]) * (jb[c] - ja[c]); z += (jc[c] - jb[c]) * (jc[c] - jb[c]); }
        over *= Math.max(0, Math.min(1, (x / (float) Math.sqrt(y * z) - 0.86f) * 10));
        if (over <= 0) return;
        changed = true;
        System.arraycopy(m, (up + 2) * 12, was, 0, 12); System.arraycopy(m, (up + 3) * 12, was, 12, 12);
        spin(u[0], u[1], u[2], a > 0 ? -over : over);
        below(m, up, s, 0, ja);
        joint(m, up + 2, jb);
        System.arraycopy(was, 0, m, (up + 2) * 12, 12); System.arraycopy(was, 12, m, (up + 3) * 12, 12);
        for (int c = 0; c < 3; c++) for (int j = 2; j < 4; j++) m[(up + j) * 12 + c * 4 + 3] += jb[c] - jc[c];
    }
}
