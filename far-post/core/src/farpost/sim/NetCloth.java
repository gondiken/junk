package farpost.sim;

import farpost.U;

/** The goal net as cloth: one sheet for roof and back, one for each side. Points are tied to the frame at the edges. */
public final class NetCloth {
    /** Columns and rows of points in the big sheet, and in the two side sheets. */
    public static final int CX = 33, CY = 17, SX = 9, SY = 11, N = CX * CY + 2 * SX * SY;
    /** Rows of the big sheet that belong to the roof. */
    public static final int ROOF_ROWS = 5;
    public final float[] p = new float[N * 3];
    private final float[] q = new float[N * 3], rest = new float[N * 3];
    private final boolean[] fixed = new boolean[N];
    private final int[] la = new int[N * 2], lb = new int[N * 2];
    private final float[] ll = new float[N * 2];
    private int links;
    /** How the net hangs when left alone, worked out once. */
    private static float[] hung;
    private float awake;
    private int tick;

    public NetCloth() {
        for (int j = 0; j < CY; j++) for (int i = 0; i < CX; i++) {
            float x = U.lerp(-Goal.HW, Goal.HW, i / (CX - 1f)), y, z;
            if (j < ROOF_ROWS) { y = Goal.H; z = -Goal.ROOF * j / (ROOF_ROWS - 1f); }
            else { float s = (j - ROOF_ROWS + 1f) / (CY - ROOF_ROWS); y = Goal.H * (1 - s); z = -Goal.back(y); }
            put(j * CX + i, x, y, z, j == 0 || i == 0 || i == CX - 1 || j == CY - 1);
        }
        for (int s = 0; s < 2; s++) for (int j = 0; j < SY; j++) for (int i = 0; i < SX; i++) {
            float y = Goal.H * (1 - j / (SY - 1f)), z = -Goal.back(y) * i / (SX - 1f);
            put(side(s, i, j), s == 0 ? -Goal.HW : Goal.HW, y, z, j == 0 || i == 0 || i == SX - 1 || j == SY - 1);
        }
        for (int j = 0; j < CY; j++) for (int i = 0; i < CX; i++) { if (i + 1 < CX) link(j * CX + i, j * CX + i + 1); if (j + 1 < CY) link(j * CX + i, j * CX + CX + i); }
        for (int s = 0; s < 2; s++) for (int j = 0; j < SY; j++) for (int i = 0; i < SX; i++) { if (i + 1 < SX) link(side(s, i, j), side(s, i + 1, j)); if (j + 1 < SY) link(side(s, i, j), side(s, i, j + 1)); }
        synchronized (NetCloth.class) {
            if (hung == null) { for (int k = 0; k < 240; k++) relax(null, 1 / 60f); hung = p.clone(); }
            System.arraycopy(hung, 0, rest, 0, p.length);
        }
        calm();
    }

    public static int side(int s, int i, int j) { return CX * CY + s * SX * SY + j * SX + i; }
    private void put(int n, float x, float y, float z, boolean f) { p[n * 3] = q[n * 3] = x; p[n * 3 + 1] = q[n * 3 + 1] = y; p[n * 3 + 2] = q[n * 3 + 2] = z; fixed[n] = f; }

    private void link(int a, int b) {
        if (fixed[a] && fixed[b]) return;
        float dx = p[a * 3] - p[b * 3], dy = p[a * 3 + 1] - p[b * 3 + 1], dz = p[a * 3 + 2] - p[b * 3 + 2];
        // A touch of slack, so it hangs.
        la[links] = a; lb[links] = b; ll[links++] = U.sqrt(dx * dx + dy * dy + dz * dz) * 1.022f;
    }

    public void calm() { System.arraycopy(rest, 0, p, 0, p.length); System.arraycopy(rest, 0, q, 0, q.length); awake = 0; }
    public boolean moving() { return awake > 0; }

    /** The frame was struck at (x, y): the netting tied to it shivers, most of all close by. */
    void knock(float x, float y, float hard) {
        for (int n = 0; n < N; n++) {
            if (fixed[n]) continue;
            int o = n * 3;
            float d = U.dist(p[o], p[o + 1], x, y) - p[o + 2] * 0.5f, a = hard * 0.030f / (1 + d * d * 0.8f);
            q[o + 2] += a * (((n * 7) & 3) - 0.4f) * 0.5f; q[o + 1] += a * (((n * 5) & 3) - 1.2f) * 0.35f;
        }
        awake = 1.8f;
    }

    /** Called on every ball step; the cloth itself moves on every second one. */
    void step(Ball b, float dt, boolean live) {
        boolean near = live && b.z < 0.2f && b.z > -4 && Math.abs(b.x) < 4.6f && b.y < 3.4f;
        if (near) awake = 1.8f;
        if (awake <= 0) return;
        awake -= dt;
        if ((++tick & 1) == 0) relax(near ? b : null, dt * 2);
    }

    private void relax(Ball b, float dt) {
        float damp = 1 - 2.2f * dt, g = -5f * dt * dt;
        for (int n = 0; n < N; n++) {
            if (fixed[n]) continue;
            int o = n * 3;
            for (int k = 0; k < 3; k++) { float c = p[o + k], v = (c - q[o + k]) * damp; q[o + k] = c; p[o + k] = c + v + (k == 1 ? g : 0); }
            if (rest[1] != 0) for (int k = 0; k < 3; k++) p[o + k] += (rest[o + k] - p[o + k]) * 6 * dt * dt * 8;
        }
        for (int it = 0; it < 4; it++) {
            for (int l = 0; l < links; l++) {
                int a = la[l] * 3, c = lb[l] * 3;
                float dx = p[c] - p[a], dy = p[c + 1] - p[a + 1], dz = p[c + 2] - p[a + 2], d = U.sqrt(dx * dx + dy * dy + dz * dz);
                if (d <= ll[l]) continue;
                boolean fa = fixed[la[l]], fb = fixed[lb[l]];
                float k = (d - ll[l]) / d * (fa || fb ? 1 : 0.5f);
                if (!fa) { p[a] += dx * k; p[a + 1] += dy * k; p[a + 2] += dz * k; }
                if (!fb) { p[c] -= dx * k; p[c + 1] -= dy * k; p[c + 2] -= dz * k; }
            }
            if (b != null) for (int n = 0; n < N; n++) {
                if (fixed[n]) continue;
                int o = n * 3;
                float dx = p[o] - b.x, dy = p[o + 1] - b.y, dz = p[o + 2] - b.z, d2 = dx * dx + dy * dy + dz * dz, r = 0.17f;
                if (d2 > r * r || d2 < 1e-8f) continue;
                float d = U.sqrt(d2), k = (r - d) / d;
                p[o] += dx * k; p[o + 1] += dy * k; p[o + 2] += dz * k;
            }
        }
    }
}
