package ashore.gfx;

/** Small sums with vectors, turns and 4x4 matrices. x is right, y up, z ahead. */
public final class V {
    private V() { }
    public static float clamp(float a, float lo, float hi) { return a < lo ? lo : a > hi ? hi : a; }
    public static float mix(float a, float b, float t) { return a + (b - a) * t; }
    public static float step(float a, float b, float x) { float t = clamp((x - a) / (b - a), 0, 1); return t * t * (3 - 2 * t); }
    public static float len(float x, float y, float z) { return (float) Math.sqrt(x * x + y * y + z * z); }
    public static float hyp(float x, float y) { return (float) Math.sqrt(x * x + y * y); }
    public static float sin(double a) { return (float) Math.sin(a); }
    public static float cos(double a) { return (float) Math.cos(a); }
    /** The same number between 0 and 1 for the same n. */
    public static float hash(double n) { double s = Math.sin(n * 12.9898) * 43758.5453; return (float) (s - Math.floor(s)); }
    public static float turn(float a) { while (a > Math.PI) a -= 2 * Math.PI; while (a < -Math.PI) a += 2 * Math.PI; return a; }
    public static float near(float from, float to, float rate, float dt) { return from + (to - from) * (1 - (float) Math.exp(-rate * dt)); }
    public static void unit(float[] v, int o) { float l = len(v[o], v[o + 1], v[o + 2]); if (l < 1e-8f) return; v[o] /= l; v[o + 1] /= l; v[o + 2] /= l; }
    public static void cross(float[] a, int i, float[] b, int j, float[] o, int k) { float x = a[i + 1] * b[j + 2] - a[i + 2] * b[j + 1], y = a[i + 2] * b[j] - a[i] * b[j + 2], z = a[i] * b[j + 1] - a[i + 1] * b[j]; o[k] = x; o[k + 1] = y; o[k + 2] = z; }
    public static float dot(float[] a, int i, float[] b, int j) { return a[i] * b[j] + a[i + 1] * b[j + 1] + a[i + 2] * b[j + 2]; }

    // 3x3 turns, row by row
    public static void mul3(float[] a, float[] b, float[] o) {
        float[] r = o == a || o == b ? new float[9] : o;
        for (int i = 0; i < 3; i++) for (int j = 0; j < 3; j++) r[i * 3 + j] = a[i * 3] * b[j] + a[i * 3 + 1] * b[3 + j] + a[i * 3 + 2] * b[6 + j];
        if (r != o) System.arraycopy(r, 0, o, 0, 9);
    }
    public static void app(float[] m, float x, float y, float z, float[] o, int k) { o[k] = m[0] * x + m[1] * y + m[2] * z; o[k + 1] = m[3] * x + m[4] * y + m[5] * z; o[k + 2] = m[6] * x + m[7] * y + m[8] * z; }
    public static float[] id3() { return new float[]{1, 0, 0, 0, 1, 0, 0, 0, 1}; }
    /** Turn about up (yaw, positive to the right), then about the right (pitch, positive bows ahead), then about ahead (roll, positive to the right). */
    public static float[] euler(float yaw, float pitch, float roll) {
        float[] a = {cos(yaw), 0, sin(yaw), 0, 1, 0, -sin(yaw), 0, cos(yaw)}, b = {1, 0, 0, 0, cos(pitch), -sin(pitch), 0, sin(pitch), cos(pitch)}, c = {cos(roll), sin(roll), 0, -sin(roll), cos(roll), 0, 0, 0, 1}, o = new float[9];
        mul3(a, b, o); mul3(o, c, o); return o;
    }
    public static void fromQuat(float[] q, int k, float[] o) {
        float x = q[k], y = q[k + 1], z = q[k + 2], w = q[k + 3], n = (float) Math.sqrt(x * x + y * y + z * z + w * w); x /= n; y /= n; z /= n; w /= n;
        o[0] = 1 - 2 * (y * y + z * z); o[1] = 2 * (x * y - w * z); o[2] = 2 * (x * z + w * y); o[3] = 2 * (x * y + w * z); o[4] = 1 - 2 * (x * x + z * z); o[5] = 2 * (y * z - w * x); o[6] = 2 * (x * z - w * y); o[7] = 2 * (y * z + w * x); o[8] = 1 - 2 * (x * x + y * y);
    }
    public static void toQuat(float[] m, float[] o, int k) {
        float w = (float) Math.sqrt(Math.max(0, 1 + m[0] + m[4] + m[8])) / 2, x = (float) Math.sqrt(Math.max(0, 1 + m[0] - m[4] - m[8])) / 2, y = (float) Math.sqrt(Math.max(0, 1 - m[0] + m[4] - m[8])) / 2, z = (float) Math.sqrt(Math.max(0, 1 - m[0] - m[4] + m[8])) / 2;
        o[k] = m[7] < m[5] ? -x : x; o[k + 1] = m[2] < m[6] ? -y : y; o[k + 2] = m[3] < m[1] ? -z : z; o[k + 3] = w;
    }

    // 4x4, column by column, as OpenGL wants them
    public static void mul4(float[] a, float[] b, float[] o) { for (int c = 0; c < 4; c++) for (int r = 0; r < 4; r++) o[c * 4 + r] = a[r] * b[c * 4] + a[4 + r] * b[c * 4 + 1] + a[8 + r] * b[c * 4 + 2] + a[12 + r] * b[c * 4 + 3]; }
    /** What stands at eye and looks at the target sees x to the right and z ahead; depth comes out as z. */
    public static float[] look(float[] e, float[] t, float roll) {
        float[] z = {t[0] - e[0], t[1] - e[1], t[2] - e[2]}; unit(z, 0); float[] up = {0, 1, 0}, x = new float[3], y = new float[3]; if (Math.abs(z[1]) > .999f) up = new float[]{0, 0, 1};
        cross(up, 0, z, 0, x, 0); unit(x, 0); cross(z, 0, x, 0, y, 0); float c = cos(roll), s = sin(roll); float[] a = new float[3], b = new float[3]; for (int i = 0; i < 3; i++) { a[i] = x[i] * c + y[i] * s; b[i] = y[i] * c - x[i] * s; }
        return new float[]{a[0], b[0], z[0], 0, a[1], b[1], z[1], 0, a[2], b[2], z[2], 0, -dot(a, 0, e, 0), -dot(b, 0, e, 0), -dot(z, 0, e, 0), 1};
    }
    public static float[] eyes(float fovY, float aspect, float n, float f) { float g = 1 / (float) Math.tan(fovY / 2); return new float[]{g / aspect, 0, 0, 0, 0, g, 0, 0, 0, 0, (f + n) / (f - n), 1, 0, 0, -2 * n * f / (f - n), 0}; }
    public static float[] flat(float r, float n, float f) { return new float[]{1 / r, 0, 0, 0, 0, 1 / r, 0, 0, 0, 0, 2 / (f - n), 0, 0, 0, -(f + n) / (f - n), 1}; }
    public static boolean invert(float[] m, float[] o) {
        float[] a = new float[32]; for (int r = 0; r < 4; r++) { for (int c = 0; c < 4; c++) a[r * 8 + c] = m[c * 4 + r]; a[r * 8 + 4 + r] = 1; }
        for (int i = 0; i < 4; i++) {
            int p = i; for (int r = i + 1; r < 4; r++) if (Math.abs(a[r * 8 + i]) > Math.abs(a[p * 8 + i])) p = r;
            if (Math.abs(a[p * 8 + i]) < 1e-12f) return false;
            for (int c = 0; c < 8; c++) { float t = a[i * 8 + c]; a[i * 8 + c] = a[p * 8 + c]; a[p * 8 + c] = t; }
            float d = 1 / a[i * 8 + i]; for (int c = 0; c < 8; c++) a[i * 8 + c] *= d;
            for (int r = 0; r < 4; r++) if (r != i) { float k = a[r * 8 + i]; for (int c = 0; c < 8; c++) a[r * 8 + c] -= k * a[i * 8 + c]; }
        }
        for (int r = 0; r < 4; r++) for (int c = 0; c < 4; c++) o[c * 4 + r] = a[r * 8 + 4 + c];
        return true;
    }
}
