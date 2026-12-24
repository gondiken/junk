package tide.gfx;

/** A camera that looks at a point from a distance, and can turn screen points into places on the sea floor. */
public final class Camera {
    public float x, y, z, pitch, yaw, tan, aspect;
    /** Moves the picture up or down on the screen, in halves of its height. */
    public float shift;
    public final float[] vp = new float[16];
    private final float[] p = new float[16], v = new float[16];
    public final float[] right = new float[3], up = new float[3], fwd = new float[3];

    public void look(float tx, float ty, float tz, float dist, float down, float yaw, float tan, float aspect) {
        pitch = -down;
        this.yaw = yaw;
        this.tan = tan;
        this.aspect = aspect;
        float cp = (float) Math.cos(pitch), sp = (float) Math.sin(pitch), cy = (float) Math.cos(yaw), sy = (float) Math.sin(yaw);
        fwd[0] = -sy * cp; fwd[1] = sp; fwd[2] = -cy * cp;
        x = tx - fwd[0] * dist; y = ty - fwd[1] * dist; z = tz - fwd[2] * dist;
        M4.perspective(p, tan, aspect, Math.max(0.3f, dist * 0.2f), dist * 3 + 30);
        p[9] = -shift;
        M4.view(v, x, y, z, yaw, pitch);
        M4.mul(vp, p, v);
        for (int i = 0; i < 3; i++) { right[i] = v[i * 4]; up[i] = v[i * 4 + 1]; }
    }

    /** Screen position from -1 to 1 of a point in the world. */
    public void project(float wx, float wy, float wz, float[] out) {
        float w = vp[3] * wx + vp[7] * wy + vp[11] * wz + vp[15];
        out[0] = (vp[0] * wx + vp[4] * wy + vp[8] * wz + vp[12]) / w;
        out[1] = (vp[1] * wx + vp[5] * wy + vp[9] * wz + vp[13]) / w;
    }

    /** Where a line through a screen point (-1 to 1) meets the height h. */
    public void ground(float sx, float sy, float h, float[] out) {
        float a = sx * tan * aspect, b = (sy - shift) * tan;
        float dx = fwd[0] + right[0] * a + up[0] * b, dy = fwd[1] + right[1] * a + up[1] * b, dz = fwd[2] + right[2] * a + up[2] * b;
        float t = dy > -1e-3f ? 100 : (h - y) / dy;
        out[0] = x + dx * t;
        out[1] = z + dz * t;
    }
}
