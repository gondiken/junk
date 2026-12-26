package penny.gfx;

/** 4 by 4 matrices, column by column as OpenGL wants them. */
public final class M4 {
    public final float[] m = new float[16];

    public M4() {
        id();
    }

    public M4 id() {
        java.util.Arrays.fill(m, 0);
        m[0] = m[5] = m[10] = m[15] = 1;
        return this;
    }

    public M4 set(M4 o) {
        System.arraycopy(o.m, 0, m, 0, 16);
        return this;
    }

    private final float[] t = new float[16];

    /** this = this * o. */
    public M4 mul(float[] o) {
        for (int c = 0; c < 4; c++)
            for (int r = 0; r < 4; r++)
                t[c * 4 + r] = m[r] * o[c * 4] + m[4 + r] * o[c * 4 + 1] + m[8 + r] * o[c * 4 + 2] + m[12 + r] * o[c * 4 + 3];
        System.arraycopy(t, 0, m, 0, 16);
        return this;
    }

    public M4 move(float x, float y, float z) {
        for (int r = 0; r < 4; r++) m[12 + r] += m[r] * x + m[4 + r] * y + m[8 + r] * z;
        return this;
    }

    public M4 scale(float x, float y, float z) {
        for (int r = 0; r < 4; r++) {
            m[r] *= x;
            m[4 + r] *= y;
            m[8 + r] *= z;
        }
        return this;
    }

    private M4 turn(int a, int b, float by) {
        float c = (float) Math.cos(by), s = (float) Math.sin(by);
        for (int r = 0; r < 4; r++) {
            float p = m[a * 4 + r], q = m[b * 4 + r];
            m[a * 4 + r] = p * c + q * s;
            m[b * 4 + r] = q * c - p * s;
        }
        return this;
    }

    public M4 rx(float a) {
        return turn(1, 2, a);
    }

    public M4 ry(float a) {
        return turn(2, 0, a);
    }

    public M4 rz(float a) {
        return turn(0, 1, a);
    }

    /** Puts the local axes x and y along two directions; z follows. */
    public M4 axes(float ax, float ay, float az, float ux, float uy, float uz) {
        float zx = ay * uz - az * uy, zy = az * ux - ax * uz, zz = ax * uy - ay * ux;
        return mul(new float[] {ax, ay, az, 0, ux, uy, uz, 0, zx, zy, zz, 0, 0, 0, 0, 1});
    }

    public M4 perspective(float fov, float aspect, float near, float far) {
        id();
        float f = 1 / (float) Math.tan(fov / 2);
        m[0] = f / aspect;
        m[5] = f;
        m[10] = (far + near) / (near - far);
        m[11] = -1;
        m[14] = 2 * far * near / (near - far);
        m[15] = 0;
        return this;
    }

    public M4 box(float l, float r, float b, float t, float n, float f) {
        id();
        m[0] = 2 / (r - l);
        m[5] = 2 / (t - b);
        m[10] = -2 / (f - n);
        m[12] = -(r + l) / (r - l);
        m[13] = -(t + b) / (t - b);
        m[14] = -(f + n) / (f - n);
        return this;
    }

    /** Where a point lands: x, y, z after division, and the depth it was divided by. */
    public void project(float x, float y, float z, float[] o) {
        float w = m[3] * x + m[7] * y + m[11] * z + m[15];
        o[0] = (m[0] * x + m[4] * y + m[8] * z + m[12]) / w;
        o[1] = (m[1] * x + m[5] * y + m[9] * z + m[13]) / w;
        o[2] = (m[2] * x + m[6] * y + m[10] * z + m[14]) / w;
        o[3] = w;
    }
}
