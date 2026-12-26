package bone.gfx;

/** Column-major 4x4 matrix helpers. */
public final class M4 {
    private M4() {}

    public static void mul(float[] o, float[] a, float[] b) {
        for (int c = 0; c < 4; c++)
            for (int r = 0; r < 4; r++)
                o[c * 4 + r] = a[r] * b[c * 4] + a[4 + r] * b[c * 4 + 1] + a[8 + r] * b[c * 4 + 2] + a[12 + r] * b[c * 4 + 3];
    }

    public static void perspective(float[] m, float tanHalfV, float aspect, float near, float far) {
        java.util.Arrays.fill(m, 0);
        m[0] = 1 / (tanHalfV * aspect);
        m[5] = 1 / tanHalfV;
        m[10] = -(far + near) / (far - near);
        m[11] = -1;
        m[14] = -2 * far * near / (far - near);
    }

    public static void ortho(float[] m, float halfW, float halfH, float near, float far) {
        java.util.Arrays.fill(m, 0);
        m[0] = 1 / halfW;
        m[5] = 1 / halfH;
        m[10] = -2 / (far - near);
        m[14] = -(far + near) / (far - near);
        m[15] = 1;
    }

    /** View matrix for a camera at (x, y, z), turned by yaw about the vertical and then pitched (negative looks down). */
    public static void view(float[] m, float x, float y, float z, float yaw, float pitch) {
        float cy = (float) Math.cos(yaw), sy = (float) Math.sin(yaw);
        float cp = (float) Math.cos(pitch), sp = (float) Math.sin(pitch);
        float rx = cy, rz = -sy;
        float fx = -sy * cp, fy = sp, fz = -cy * cp;
        float ux = sy * sp, uy = cp, uz = cy * sp;
        m[0] = rx; m[4] = 0; m[8] = rz; m[12] = -(rx * x + rz * z);
        m[1] = ux; m[5] = uy; m[9] = uz; m[13] = -(ux * x + uy * y + uz * z);
        m[2] = -fx; m[6] = -fy; m[10] = -fz; m[14] = fx * x + fy * y + fz * z;
        m[3] = 0; m[7] = 0; m[11] = 0; m[15] = 1;
    }
}
