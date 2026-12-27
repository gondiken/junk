package nose.gfx;

/** 4x4 matrices, column by column, for placing things: each call works on the matrix it is given. */
public final class M {
    private M() { }
    public static float[] id() { return new float[]{1, 0, 0, 0, 0, 1, 0, 0, 0, 0, 1, 0, 0, 0, 0, 1}; }
    public static float[] copy(float[] a) { return a.clone(); }
    public static float[] move(float[] m, float x, float y, float z) { for (int r = 0; r < 3; r++) m[12 + r] += m[r] * x + m[4 + r] * y + m[8 + r] * z; return m; }
    public static float[] size(float[] m, float x, float y, float z) { for (int r = 0; r < 3; r++) { m[r] *= x; m[4 + r] *= y; m[8 + r] *= z; } return m; }
    public static float[] size(float[] m, float s) { return size(m, s, s, s); }
    /** Bows forward for positive a: what is up comes towards the viewer. */
    public static float[] pitch(float[] m, float a) { return turn(m, 4, 8, -a); }
    /** Looks to the viewer's right for positive a. */
    public static float[] yaw(float[] m, float a) { return turn(m, 0, 8, -a); }
    /** Leans to the viewer's right for positive a. */
    public static float[] roll(float[] m, float a) { return turn(m, 0, 4, -a); }
    private static float[] turn(float[] m, int i, int j, float a) {
        float c = V.cos(a), s = V.sin(a);
        for (int r = 0; r < 3; r++) { float x = m[i + r], y = m[j + r]; m[i + r] = x * c + y * s; m[j + r] = y * c - x * s; }
        return m;
    }
    /** Turns so that what looked at the viewer (-z) looks along d, up staying as upright as it can. */
    public static float[] face(float[] m, float dx, float dy, float dz) {
        float l = Math.max(1e-6f, V.len(dx, dy, dz)); float[] z = {-dx / l, -dy / l, -dz / l}, up = Math.abs(dy / l) > .98f ? new float[]{0, 0, dy > 0 ? 1 : -1} : new float[]{0, 1, 0}, x = new float[3], y = new float[3];
        V.cross(up, 0, z, 0, x, 0); V.unit(x, 0); V.cross(z, 0, x, 0, y, 0);
        float[] t = {x[0], x[1], x[2], 0, y[0], y[1], y[2], 0, z[0], z[1], z[2], 0, 0, 0, 0, 1}, o = new float[16];
        V.mul4(m, t, o); System.arraycopy(o, 0, m, 0, 16); return m;
    }
    public static float[] mul(float[] a, float[] b) { float[] o = new float[16]; V.mul4(a, b, o); return o; }
    public static void at(float[] m, float x, float y, float z, float[] o) { for (int r = 0; r < 3; r++) o[r] = m[r] * x + m[4 + r] * y + m[8 + r] * z + m[12 + r]; }
}
