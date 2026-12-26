package farpost.gfx;

import farpost.U;

/** Turning the hips smoothly between any two ways of lying, kneeling or standing, which yaw, pitch and roll on their own cannot. */
final class Turn {
    private final float[] a = new float[9], b = new float[9], c = new float[9], r = new float[3];

    /** The turn that takes the hips of q to the hips of p, as an axis times an angle. */
    void between(float[] out, float[] p, float[] q) {
        Pose.rot(a, p[Pose.YAW], p[Pose.PITCH], p[Pose.ROLL]); Pose.rot(b, q[Pose.YAW], q[Pose.PITCH], q[Pose.ROLL]);
        // c = a * transpose(b)
        for (int i = 0; i < 3; i++) for (int j = 0; j < 3; j++) c[i * 3 + j] = a[i * 3] * b[j * 3] + a[i * 3 + 1] * b[j * 3 + 1] + a[i * 3 + 2] * b[j * 3 + 2];
        float x = c[7] - c[5], y = c[2] - c[6], z = c[3] - c[1], s = U.sqrt(x * x + y * y + z * z) / 2, t = (c[0] + c[4] + c[8] - 1) / 2, ang = U.atan2(s, t);
        if (s < 1e-4f) {
            if (t > 0) { out[0] = x / 2; out[1] = y / 2; out[2] = z / 2; return; }
            // Exactly the other way round.
            x = U.sqrt(Math.max(0, (c[0] + 1) / 2)); y = U.sqrt(Math.max(0, (c[4] + 1) / 2)) * (c[1] < 0 ? -1 : 1); z = U.sqrt(Math.max(0, (c[8] + 1) / 2)) * (c[2] < 0 ? -1 : 1); s = 0.5f;
        }
        float k = ang / (2 * s); out[0] = x * k; out[1] = y * k; out[2] = z * k;
    }

    /** Turns the hips of o by an axis times an angle. */
    void by(float[] o, float x, float y, float z) {
        float ang = U.sqrt(x * x + y * y + z * z);
        if (ang < 1e-5f) return;
        x /= ang; y /= ang; z /= ang;
        float s = U.sin(ang), t = 1 - U.cos(ang), k = 1 - t;
        a[0] = t * x * x + k; a[1] = t * x * y - s * z; a[2] = t * x * z + s * y;
        a[3] = t * x * y + s * z; a[4] = t * y * y + k; a[5] = t * y * z - s * x;
        a[6] = t * x * z - s * y; a[7] = t * y * z + s * x; a[8] = t * z * z + k;
        Pose.rot(b, o[Pose.YAW], o[Pose.PITCH], o[Pose.ROLL]); Pose.mul(c, a, b);
        o[Pose.PITCH] = (float) Math.asin(U.clamp(-c[5], -1, 1));
        if (Math.abs(c[5]) > 0.9995f) { o[Pose.YAW] = U.atan2(-c[6], c[0]); o[Pose.ROLL] = 0; }
        else { o[Pose.YAW] = U.atan2(c[2], c[8]); o[Pose.ROLL] = U.atan2(c[3], c[4]); }
    }

    /** Puts the hips of o a part t of the way from p to q. */
    void mix(float[] o, float[] p, float[] q, float t) {
        between(r, q, p);
        o[Pose.YAW] = p[Pose.YAW]; o[Pose.PITCH] = p[Pose.PITCH]; o[Pose.ROLL] = p[Pose.ROLL];
        by(o, r[0] * t, r[1] * t, r[2] * t);
    }
}
