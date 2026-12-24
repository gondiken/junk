package knot.gfx;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;

/** One of the carved players (art/carve.py): its net, and the joints worked out for a pose. */
public final class Figure {
    static final int[] SIZES = {3, 3, 3, 2, 3};
    static final int BONES = 16, HEAD = 2;
    private static final int PELVIS = 0, CHEST = 1, ARM = 3, LEG = 9, TAIL = 15;
    /** Height of a figure in the world. */
    public static final float TALL = 2.6f;
    // Joints at rest, left being +x, as in art/carve.py.
    private static final float[] HIPS = {0, .39f, 0}, BACK = {0, .50f, 0}, NECK = {0, .685f, 0}, SHOULDER = {.112f, .625f, 0}, ELBOW = {.205f, .515f, 0}, WRIST = {.297f, .405f, 0},
        HIP = {.066f, .355f, 0}, KNEE = {.074f, .205f, .006f}, ANKLE = {.078f, .052f, -.004f}, RUMP = {0, .37f, -.08f};
    /** Where the ball lies from the feet, in units of the figure's height. */
    public static final float BALL = .36f;

    final int mesh, count;

    private Figure(Gl gl, float[] v, int[] ix) { mesh = gl.mesh(v, v.length, SIZES, ix); count = ix.length; }

    static Figure[] read(Gl gl, byte[] file) {
        ByteBuffer b = ByteBuffer.wrap(Pose.inflate(file)).order(ByteOrder.LITTLE_ENDIAN);
        Figure[] all = new Figure[b.getInt()];
        for (int i = 0; i < all.length; i++) {
            int nv = b.getInt(), nf = b.getInt();
            float[] v = new float[nv * 14];
            for (int k = 0, o = 0; k < nv; k++, o += 14) {
                for (int e = 0; e < 3; e++) v[o + e] = b.getShort() / 20000f;
                for (int e = 0; e < 3; e++) v[o + 3 + e] = b.get() / 127f;
                for (int e = 0; e < 3; e++) v[o + 6 + e] = (b.get() & 255) / 255f;
                v[o + 9] = b.get();
                v[o + 10] = (b.get() & 255) / 255f;
                v[o + 11] = b.get(); v[o + 12] = b.get(); v[o + 13] = (b.get() & 255) / 255f;
            }
            int[] ix = new int[nf * 3];
            for (int k = 0; k < ix.length; k++) ix[k] = b.getShort() & 0xffff;
            all[i] = new Figure(gl, v, ix);
        }
        return all;
    }

    // ---- Joints ----------------------------------------------------------------------------------------------

    /** A posed figure: its joints as three rows of four for each, ready for the shader, and where it holds the club. */
    public static final class Stand {
        final float[] bones = new float[BONES * 12];
        /** Middle of the grip and the way the club points, in the world. */
        public final float[] grip = new float[3], club = new float[3];
        private final float[][] turn = new float[BONES][9];
        private final float[][] at = new float[BONES][3];
        private float x, y, z, yaw, size;
        /** -1 for the mirror image. */
        private float side = 1;

        /**
         * Works out the joints for a pose at a place, looking towards yaw (0 is +z, a quarter is +x). hold is how firmly both
         * hands keep to the club; toBall draws the club head to the ball at (0, BALL).
         */
        public void set(float[] p, float x, float y, float z, float yaw, float size, float hold, float toBall, float wag, boolean mirror) {
            side = mirror ? -1 : 1;
            this.x = x; this.y = y; this.z = z; this.yaw = yaw; this.size = size;
            quat(turn[PELVIS], p, Pose.HIPQ); quat(turn[CHEST], p, Pose.CHESTQ); quat(turn[HEAD], p, Pose.HEADQ);
            for (int k = 0; k < 3; k++) at[PELVIS][k] = p[Pose.HIP + k];
            joint(at[CHEST], PELVIS, HIPS, BACK, 1);
            joint(at[HEAD], CHEST, BACK, NECK, 1);
            float[][] hand = new float[2][3], sh = new float[2][3];
            for (int s = 0; s < 2; s++) {
                joint(sh[s], CHEST, BACK, SHOULDER, s == 0 ? 1 : -1);
                mul(hand[s], turn[CHEST], p, Pose.HAND + s * 3);
                for (int k = 0; k < 3; k++) hand[s][k] += sh[s][k];
            }
            float[] g = new float[3], c = {p[Pose.CLUB], p[Pose.CLUB + 1], p[Pose.CLUB + 2]};
            for (int k = 0; k < 3; k++) g[k] = (hand[0][k] + hand[1][k]) / 2;
            if (toBall > 0) {
                // The head rests just behind the ball, so that the ball stays in sight.
                float[] b = {-.040f - g[0], .02f - g[1], BALL - g[2]};
                unit(b);
                for (int k = 0; k < 3; k++) c[k] += (b[k] - c[k]) * toBall;
            }
            unit(c);
            if (hold > 0) {
                // Both hands must be able to reach.
                for (int pass = 0; pass < 3; pass++) for (int s = 0; s < 2; s++) {
                    float off = s == 0 ? -.022f : .030f, d = 0, max = .262f;
                    float[] w = new float[3];
                    for (int k = 0; k < 3; k++) { w[k] = g[k] + c[k] * off - sh[s][k]; d += w[k] * w[k]; }
                    d = (float) Math.sqrt(d);
                    if (d > max) for (int k = 0; k < 3; k++) g[k] -= w[k] * (1 - max / d) * hold;
                }
                for (int s = 0; s < 2; s++) for (int k = 0; k < 3; k++) hand[s][k] += (g[k] + c[k] * (s == 0 ? -.022f : .030f) - hand[s][k]) * hold;
            } else for (int k = 0; k < 3; k++) g[k] = hand[1][k];
            float[] pole = new float[3];
            for (int s = 0; s < 2; s++) {
                mul(pole, turn[CHEST], p, Pose.ELBOW + s * 3);
                limb(ARM + s * 3, CHEST, sh[s], hand[s], pole, SHOULDER, ELBOW, WRIST, s == 0 ? 1 : -1);
                float[] t = turn[ARM + s * 3 + 2], u = turn[ARM + s * 3 + 1];
                System.arraycopy(u, 0, t, 0, 9);
                float[] foot = {p[Pose.FOOT + s * 3], p[Pose.FOOT + s * 3 + 1], p[Pose.FOOT + s * 3 + 2]}, hip = new float[3];
                joint(hip, PELVIS, HIPS, HIP, s == 0 ? 1 : -1);
                mul(pole, turn[PELVIS], p, Pose.KNEE + s * 3);
                limb(LEG + s * 3, PELVIS, hip, foot, pole, HIP, KNEE, ANKLE, s == 0 ? 1 : -1);
                quat(turn[LEG + s * 3 + 2], p, Pose.FOOTQ + s * 4);
            }
            // The tail keeps to the hips but hangs, and swings a little behind.
            float a = wag, ca = (float) Math.cos(a), sa = (float) Math.sin(a);
            float[] r = {ca, 0, sa, 0, 1, 0, -sa, 0, ca}, h = turn[PELVIS];
            for (int i = 0; i < 3; i++) for (int j = 0; j < 3; j++) turn[TAIL][i * 3 + j] = h[i * 3] * r[j] + h[i * 3 + 1] * r[3 + j] + h[i * 3 + 2] * r[6 + j];
            joint(at[TAIL], PELVIS, HIPS, RUMP, 1);

            float cy = (float) Math.cos(yaw), sy = (float) Math.sin(yaw), mc = cy * side, ms = sy * side;
            float[][] rest = {HIPS, BACK, NECK, SHOULDER, ELBOW, WRIST, SHOULDER, ELBOW, WRIST, HIP, KNEE, ANKLE, HIP, KNEE, ANKLE, RUMP};
            for (int i = 0; i < BONES; i++) {
                float[] t = turn[i], o = at[i];
                float m = i >= 6 && i < 9 || i >= 12 && i < 15 ? -1 : 1, qx = rest[i][0] * m, qy = rest[i][1], qz = rest[i][2];
                float tx = o[0] - (t[0] * qx + t[1] * qy + t[2] * qz), ty = o[1] - (t[3] * qx + t[4] * qy + t[5] * qz), tz = o[2] - (t[6] * qx + t[7] * qy + t[8] * qz);
                int b = i * 12;
                for (int j = 0; j < 3; j++) {
                    bones[b + j] = (mc * t[j] + sy * t[6 + j]) * size; bones[b + 4 + j] = t[3 + j] * size; bones[b + 8 + j] = (-ms * t[j] + cy * t[6 + j]) * size;
                }
                bones[b + 3] = x + (mc * tx + sy * tz) * size; bones[b + 7] = y + ty * size; bones[b + 11] = z + (-ms * tx + cy * tz) * size;
            }
            world(grip, g, true); world(club, c, false);
        }

        private void world(float[] o, float[] v, boolean place) {
            float cy = (float) Math.cos(yaw), sy = (float) Math.sin(yaw), s = place ? size : 1;
            o[0] = (cy * side * v[0] + sy * v[2]) * s + (place ? x : 0); o[1] = v[1] * s + (place ? y : 0); o[2] = (-sy * side * v[0] + cy * v[2]) * s + (place ? z : 0);
        }

        /** Where a part of the head is in the world; v is in rest units. */
        public void head(float[] o, float vx, float vy, float vz) {
            int b = HEAD * 12;
            for (int k = 0; k < 3; k++) o[k] = bones[b + k * 4] * vx + bones[b + k * 4 + 1] * vy + bones[b + k * 4 + 2] * vz + bones[b + k * 4 + 3];
        }

        private void joint(float[] o, int bone, float[] from, float[] to, int side) {
            float[] t = turn[bone];
            float a = to[0] * side - from[0], b = to[1] - from[1], c = to[2] - from[2];
            for (int k = 0; k < 3; k++) o[k] = at[bone][k] + t[k * 3] * a + t[k * 3 + 1] * b + t[k * 3 + 2] * c;
        }

        /** Two bars from a to b, bent towards the pole. */
        private void limb(int first, int from, float[] a, float[] b, float[] pole, float[] r0, float[] r1, float[] r2, int side) {
            float l1 = dist(r0, r1), l2 = dist(r1, r2);
            float[] d = {b[0] - a[0], b[1] - a[1], b[2] - a[2]};
            float l = (float) Math.sqrt(d[0] * d[0] + d[1] * d[1] + d[2] * d[2]) + 1e-6f, q = Math.max(Math.abs(l1 - l2) + .004f, Math.min(l, l1 + l2 - .002f));
            for (int k = 0; k < 3; k++) d[k] /= l;
            float e = pole[0] * d[0] + pole[1] * d[1] + pole[2] * d[2];
            float[] n = {pole[0] - d[0] * e, pole[1] - d[1] * e, pole[2] - d[2] * e};
            unit(n);
            float along = (l1 * l1 - l2 * l2 + q * q) / (2 * q), up = (float) Math.sqrt(Math.max(0, l1 * l1 - along * along));
            float[] mid = at[first + 1], end = at[first + 2], v = new float[3], w = new float[3];
            for (int k = 0; k < 3; k++) { at[first][k] = a[k]; mid[k] = a[k] + d[k] * along + n[k] * up; end[k] = a[k] + d[k] * q; v[k] = (mid[k] - a[k]) / l1; w[k] = (end[k] - mid[k]) / l2; }
            aim(turn[first], turn[from], new float[]{(r1[0] - r0[0]) * side / l1, (r1[1] - r0[1]) / l1, (r1[2] - r0[2]) / l1}, v);
            aim(turn[first + 1], turn[first], new float[]{(r2[0] - r1[0]) * side / l2, (r2[1] - r1[1]) / l2, (r2[2] - r1[2]) / l2}, w);
        }
    }

    /** The shortest turn that, after base, brings rest onto want. */
    private static void aim(float[] o, float[] base, float[] rest, float[] want) {
        float[] u = new float[3];
        mul(u, base, rest, 0);
        float x = u[1] * want[2] - u[2] * want[1], y = u[2] * want[0] - u[0] * want[2], z = u[0] * want[1] - u[1] * want[0], c = u[0] * want[0] + u[1] * want[1] + u[2] * want[2], k = 1 / Math.max(.02f, 1 + c);
        float[] r = {c + x * x * k, x * y * k - z, x * z * k + y, x * y * k + z, c + y * y * k, y * z * k - x, x * z * k - y, y * z * k + x, c + z * z * k};
        for (int i = 0; i < 3; i++) for (int j = 0; j < 3; j++) o[i * 3 + j] = r[i * 3] * base[j] + r[i * 3 + 1] * base[3 + j] + r[i * 3 + 2] * base[6 + j];
    }

    private static float dist(float[] a, float[] b) { float x = a[0] - b[0], y = a[1] - b[1], z = a[2] - b[2]; return (float) Math.sqrt(x * x + y * y + z * z); }
    private static void unit(float[] v) { float l = (float) Math.sqrt(v[0] * v[0] + v[1] * v[1] + v[2] * v[2]) + 1e-9f; v[0] /= l; v[1] /= l; v[2] /= l; }
    private static void mul(float[] o, float[] m, float[] v, int i) { for (int k = 0; k < 3; k++) o[k] = m[k * 3] * v[i] + m[k * 3 + 1] * v[i + 1] + m[k * 3 + 2] * v[i + 2]; }
    private static void quat(float[] m, float[] p, int i) {
        float w = p[i], x = p[i + 1], y = p[i + 2], z = p[i + 3];
        m[0] = 1 - 2 * (y * y + z * z); m[1] = 2 * (x * y - z * w); m[2] = 2 * (x * z + y * w);
        m[3] = 2 * (x * y + z * w); m[4] = 1 - 2 * (x * x + z * z); m[5] = 2 * (y * z - x * w);
        m[6] = 2 * (x * z - y * w); m[7] = 2 * (y * z + x * w); m[8] = 1 - 2 * (x * x + y * y);
    }
}
