package tide.gfx;

/** Bone transforms for one creature, ready to send to the shader: three rows of four for each bone. */
public final class Rig {
    public static final int BONES = 12;
    public final float[] b = new float[BONES * 12];
    private final float[] l = new float[12];
    public final float[] root = new float[12];

    /** Turns about x, then z, then y. */
    static void euler(float[] m, float rx, float ry, float rz) {
        float cx = (float) Math.cos(rx), sx = (float) Math.sin(rx), cy = (float) Math.cos(ry), sy = (float) Math.sin(ry), cz = (float) Math.cos(rz), sz = (float) Math.sin(rz);
        // Ry * Rz * Rx
        m[0] = cy * cz; m[1] = -cy * sz * cx + sy * sx; m[2] = cy * sz * sx + sy * cx;
        m[4] = sz; m[5] = cz * cx; m[6] = -cz * sx;
        m[8] = -sy * cz; m[9] = sy * sz * cx + cy * sx; m[10] = -sy * sz * sx + cy * cx;
    }

    public void begin(float x, float y, float z, float yaw, float sx, float sy, float sz) {
        euler(root, 0, yaw, 0);
        for (int r = 0; r < 3; r++) { root[r * 4] *= sx; root[r * 4 + 1] *= sy; root[r * 4 + 2] *= sz; }
        root[3] = x; root[7] = y; root[11] = z;
        for (int i = 0; i < BONES; i++) System.arraycopy(root, 0, b, i * 12, 12);
    }

    /** Bone i turns, stretches and moves about a pivot in the space of its parent (-1 for the whole creature). */
    public void bone(int i, int parent, float px, float py, float pz, float rx, float ry, float rz, float mx, float my, float mz, float sx, float sy, float sz) {
        euler(l, rx, ry, rz);
        for (int r = 0; r < 3; r++) { l[r * 4] *= sx; l[r * 4 + 1] *= sy; l[r * 4 + 2] *= sz; }
        l[3] = px + mx - (l[0] * px + l[1] * py + l[2] * pz);
        l[7] = py + my - (l[4] * px + l[5] * py + l[6] * pz);
        l[11] = pz + mz - (l[8] * px + l[9] * py + l[10] * pz);
        float[] a = parent < 0 ? root : b;
        int o = parent < 0 ? 0 : parent * 12, d = i * 12;
        for (int r = 0; r < 3; r++) {
            float a0 = a[o + r * 4], a1 = a[o + r * 4 + 1], a2 = a[o + r * 4 + 2], a3 = a[o + r * 4 + 3];
            for (int c = 0; c < 4; c++) b[d + r * 4 + c] = a0 * l[c] + a1 * l[4 + c] + a2 * l[8 + c] + (c == 3 ? a3 : 0);
        }
    }

    public void turn(int i, int parent, float px, float py, float pz, float rx, float ry, float rz) {
        bone(i, parent, px, py, pz, rx, ry, rz, 0, 0, 0, 1, 1, 1);
    }

    public void move(int i, int parent, float mx, float my, float mz) {
        bone(i, parent, 0, 0, 0, 0, 0, 0, mx, my, mz, 1, 1, 1);
    }
}
