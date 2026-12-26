package slip.gfx;

/** 4 x 4 matrices, column by column. */
public final class M4 {
    private M4() { }

    public static void mul(float[] o, float[] a, float[] b) {
        for (int c = 0; c < 4; c++) for (int r = 0; r < 4; r++) {
            float s = 0;
            for (int k = 0; k < 4; k++) s += a[k * 4 + r] * b[c * 4 + k];
            o[c * 4 + r] = s;
        }
    }

    public static void perspective(float[] m, float fovY, float aspect, float near, float far) {
        float f = (float) (1 / Math.tan(fovY / 2));
        java.util.Arrays.fill(m, 0);
        m[0] = f / aspect;
        m[5] = f;
        m[10] = (far + near) / (near - far);
        m[11] = -1;
        m[14] = 2 * far * near / (near - far);
    }

    /** Looks from e along f with u as roughly up. */
    public static void look(float[] m, float[] e, float[] f, float[] u) {
        float[] z = {-f[0], -f[1], -f[2]};
        unit(z);
        float[] x = cross(u, z);
        unit(x);
        float[] y = cross(z, x);
        for (int i = 0; i < 3; i++) {
            m[i * 4] = x[i];
            m[i * 4 + 1] = y[i];
            m[i * 4 + 2] = z[i];
            m[i * 4 + 3] = 0;
        }
        m[12] = -(x[0] * e[0] + x[1] * e[1] + x[2] * e[2]);
        m[13] = -(y[0] * e[0] + y[1] * e[1] + y[2] * e[2]);
        m[14] = -(z[0] * e[0] + z[1] * e[1] + z[2] * e[2]);
        m[15] = 1;
    }

    public static float[] cross(float[] a, float[] b) {
        return new float[]{a[1] * b[2] - a[2] * b[1], a[2] * b[0] - a[0] * b[2], a[0] * b[1] - a[1] * b[0]};
    }

    public static void unit(float[] v) {
        float l = (float) (1 / Math.sqrt(Math.max(1e-12, v[0] * v[0] + v[1] * v[1] + v[2] * v[2])));
        v[0] *= l;
        v[1] *= l;
        v[2] *= l;
    }
}
