package farpost.gfx;

import farpost.U;

/** Column-major 4x4 matrices, written to avoid allocation while playing. */
public final class M4 {
    private M4() {}

    public static float[] id() { float[] m = new float[16]; m[0] = m[5] = m[10] = m[15] = 1; return m; }

    /** Only a shift. */
    public static void shift(float[] m, float x, float y, float z) { java.util.Arrays.fill(m, 0); m[0] = m[5] = m[10] = m[15] = 1; m[12] = x; m[13] = y; m[14] = z; }

    public static void mul(float[] o, float[] a, float[] b) {
        for (int c = 0; c < 16; c += 4) {
            float b0 = b[c], b1 = b[c + 1], b2 = b[c + 2], b3 = b[c + 3];
            o[c] = a[0] * b0 + a[4] * b1 + a[8] * b2 + a[12] * b3;
            o[c + 1] = a[1] * b0 + a[5] * b1 + a[9] * b2 + a[13] * b3;
            o[c + 2] = a[2] * b0 + a[6] * b1 + a[10] * b2 + a[14] * b3;
            o[c + 3] = a[3] * b0 + a[7] * b1 + a[11] * b2 + a[15] * b3;
        }
    }

    public static void perspective(float[] m, float fovY, float aspect, float n, float f) {
        java.util.Arrays.fill(m, 0);
        float t = 1f / (float) Math.tan(fovY / 2);
        m[0] = t / aspect; m[5] = t; m[10] = (f + n) / (n - f); m[11] = -1; m[14] = 2 * f * n / (n - f);
    }

    public static void lookAt(float[] m, float ex, float ey, float ez, float cx, float cy, float cz) {
        float fx = cx - ex, fy = cy - ey, fz = cz - ez;
        float l = 1f / U.sqrt(fx * fx + fy * fy + fz * fz);
        fx *= l; fy *= l; fz *= l;
        float sx = -fz, sz = fx;
        l = 1f / U.len(sx, sz);
        sx *= l; sz *= l;
        float ux = -sz * fy, uy = sz * fx - sx * fz, uz = sx * fy;
        m[0] = sx; m[4] = 0; m[8] = sz;
        m[1] = ux; m[5] = uy; m[9] = uz;
        m[2] = -fx; m[6] = -fy; m[10] = -fz;
        m[3] = m[7] = m[11] = 0; m[15] = 1;
        m[12] = -(sx * ex + sz * ez);
        m[13] = -(ux * ex + uy * ey + uz * ez);
        m[14] = fx * ex + fy * ey + fz * ez;
    }
}
