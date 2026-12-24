package knot.gfx;

/** Where the picture is taken from. Yaw 0 looks down the hole, towards negative z; x is to the right. */
public final class Camera {
    public float x, y, z, yaw, pitch, tan = 0.55f, aspect = 0.5f;
    public final float[] vp = new float[16], right = new float[3], up = new float[3], fwd = new float[3];
    private final float[] p = new float[16], v = new float[16];

    public void update() {
        M4.perspective(p, tan, aspect, 0.25f, 1400);
        M4.view(v, x, y, z, yaw, pitch);
        M4.mul(vp, p, v);
        for (int i = 0; i < 3; i++) { right[i] = v[i * 4]; up[i] = v[i * 4 + 1]; fwd[i] = -v[i * 4 + 2]; }
    }

    public void lookAt(float tx, float ty, float tz) {
        float dx = tx - x, dy = ty - y, dz = tz - z;
        yaw = (float) Math.atan2(-dx, -dz);
        pitch = (float) Math.atan2(dy, Math.sqrt(dx * dx + dz * dz));
    }

    /** Screen position, -1 to 1 each way, and in out[2] the distance ahead (not in front when 0 or less). */
    public void project(float wx, float wy, float wz, float[] out) {
        float w = vp[3] * wx + vp[7] * wy + vp[11] * wz + vp[15];
        out[2] = w;
        if (w < 0.01f) w = 0.01f;
        out[0] = (vp[0] * wx + vp[4] * wy + vp[8] * wz + vp[12]) / w;
        out[1] = (vp[1] * wx + vp[5] * wy + vp[9] * wz + vp[13]) / w;
    }

    public float distance(float wx, float wy, float wz) {
        float a = wx - x, b = wy - y, c = wz - z;
        return (float) Math.sqrt(a * a + b * b + c * c);
    }
}
