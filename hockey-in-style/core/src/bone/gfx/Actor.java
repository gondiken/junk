package bone.gfx;

import bone.sim.U;

/** One carved piece as it stands in the picture: a body, a head and the arms with the stick, each stiff, moving against each other. */
public final class Actor {
    public static final float SIZE = 2.15f;
    public String kind;
    public Coat coat;
    public float x, y, z, face, scale = 1;
    /** Leaning over the foot: the way and how far. */
    public float tiltX, tiltZ;
    public float headTurn, headNod, headTilt, armTurn, armLift, twist;
    /** 0 watchful, 1 glad, -1 glum. */
    public int mood;
    /** Light laid over it: red, green, blue, amount. */
    public final float[] glow = new float[4];
    public boolean fine, whole;

    final float[] body = new float[16], head = new float[16], arms = new float[16];

    public Actor(String kind, Coat coat) {
        this.kind = kind;
        this.coat = coat;
        whole = kind.equals("coach") || kind.startsWith("watch") || kind.startsWith("thing");
    }

    static float neck(String k) {
        return k.equals("page") ? 0.665f : k.equals("knight") ? 0.715f : k.equals("king") || k.equals("keeper") ? 0.680f : 0.675f;
    }

    private static final float[] A = new float[16], B = new float[16], C = new float[16];

    static void place(float[] m, float x, float y, float z) {
        java.util.Arrays.fill(m, 0);
        m[0] = m[5] = m[10] = m[15] = 1;
        m[12] = x;
        m[13] = y;
        m[14] = z;
    }

    /** Turns about the upright axis, then nods about the side axis, then tips over to the side. */
    static void turn(float[] m, float yaw, float nod, float tip) {
        float sy = U.sin(yaw), cy = U.cos(yaw), sn = U.sin(nod), cn = U.cos(nod), st = U.sin(tip), ct = U.cos(tip);
        // Rows of yaw * nod * tip, column by column.
        float[] y = {cy, 0, -sy, 0, 1, 0, sy, 0, cy}, n = {1, 0, 0, 0, cn, sn, 0, -sn, cn}, t = {ct, st, 0, -st, ct, 0, 0, 0, 1};
        float[] a = three(three(y, n), t);
        java.util.Arrays.fill(m, 0);
        for (int c = 0; c < 3; c++) for (int r = 0; r < 3; r++) m[c * 4 + r] = a[c * 3 + r];
        m[15] = 1;
    }

    private static float[] three(float[] a, float[] b) {
        float[] o = new float[9];
        for (int c = 0; c < 3; c++) for (int r = 0; r < 3; r++) o[c * 3 + r] = a[r] * b[c * 3] + a[3 + r] * b[c * 3 + 1] + a[6 + r] * b[c * 3 + 2];
        return o;
    }

    void pose() {
        float s = SIZE * scale, tilt = U.len(tiltX, tiltZ);
        place(A, x, y, z);
        if (tilt > 1e-4f) {
            // It tips over the edge of its foot, as a chessman does.
            float ux = tiltX / tilt, uz = tiltZ / tilt, c = U.cos(tilt), n = U.sin(tilt), k = 1 - c;
            float ax = uz, az = -ux, rim = 0.17f * s * U.sat(tilt * 2.5f);
            java.util.Arrays.fill(B, 0);
            B[0] = c + ax * ax * k;
            B[1] = az * n;
            B[2] = ax * az * k;
            B[4] = -az * n;
            B[5] = c;
            B[6] = ax * n;
            B[8] = ax * az * k;
            B[9] = -ax * n;
            B[10] = c + az * az * k;
            B[15] = 1;
            B[12] = ux * rim - (B[0] * ux + B[8] * uz) * rim;
            B[13] = -(B[1] * ux + B[9] * uz) * rim;
            B[14] = uz * rim - (B[2] * ux + B[10] * uz) * rim;
            M4.mul(C, A, B);
            System.arraycopy(C, 0, A, 0, 16);
        }
        turn(B, face + twist, 0, 0);
        for (int i = 0; i < 12; i++) if (i % 4 != 3) B[i] *= s;
        M4.mul(body, A, B);
        if (whole) return;
        place(B, 0, neck(kind), 0);
        turn(C, headTurn - twist, headNod, headTilt);
        M4.mul(A, B, C);
        M4.mul(head, body, A);
        // The arms turn about the spine and lift about the shoulders.
        float hi = kind.equals("knight") ? 0.60f + 0.03f : 0.575f;
        place(B, 0, hi, 0);
        turn(C, armTurn - twist, -armLift, 0);
        M4.mul(A, B, C);
        place(B, 0, -0.575f, 0);
        M4.mul(C, A, B);
        M4.mul(arms, body, C);
    }
}
