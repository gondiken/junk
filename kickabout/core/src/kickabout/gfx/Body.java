package kickabout.gfx;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;

import kickabout.U;

/** The player figure: one mesh, thirteen bones, colour slots filled per player. Faces +x, right hand is +z. */
final class Body {
    static final int PELVIS = 0, TORSO = 1, HEAD = 2, UARM_L = 3, LARM_L = 4, UARM_R = 5, LARM_R = 6, THIGH_L = 7, SHIN_L = 8, FOOT_L = 9,
        THIGH_R = 10, SHIN_R = 11, FOOT_R = 12, BONES = 13;
    static final int SKIN = 0, HAIR = 1, SHIRT = 2, SHIRT2 = 3, SHORTS = 4, SOCKS = 5, BOOTS = 6, WHITE = 7, DARK = 8, SLEEVE = 9, HANDS = 10, SOLE = 11, SLOTS = 12;
    static final int HAIRS = 8;
    static final int STRIDE = 20;
    /** Joint offsets from the parent. */
    static final float HIP_Y = 0.795f, HIP_Z = 0.098f, THIGH = 0.36f, SHIN = 0.345f, CHEST = 0.08f, NECK = 0.475f, SHOULDER_Y = 0.36f, SHOULDER_Z = 0.222f, UARM = 0.255f;
    /** The figure is modelled part by part at an easy size, then every part is stretched to a footballer's build: girth, length. */
    private static final float HEAD_S = 0.665f;
    static final float[] GIRTH = {0.88f, 0.90f, HEAD_S, 0.94f, 0.94f, 0.94f, 0.94f, 0.94f, 0.92f, 0.90f, 0.94f, 0.92f, 0.90f}, LENGTH = {1, 1.06f, HEAD_S, 0.255f / 0.21f, 1.16f, 0.255f / 0.21f, 1.16f, 0.36f / 0.27f, 0.345f / 0.25f, 1, 0.36f / 0.27f, 0.345f / 0.25f, 0.94f};

    private float[] v = new float[1 << 15];
    private int nv, ni;
    private int[] ix = new int[1 << 15];
    int[] mesh;
    int bodyCount;
    final int[] hairFirst = new int[HAIRS], hairCount = new int[HAIRS];

    private int bone, slot;

    private int vert(float x, float y, float z, float nx, float ny, float nz) {
        int o = nv * 8;
        if (o + 8 > v.length) v = java.util.Arrays.copyOf(v, v.length * 2);
        float l = 1f / Math.max(1e-6f, U.sqrt(nx * nx + ny * ny + nz * nz));
        v[o] = x; v[o + 1] = y; v[o + 2] = z; v[o + 3] = nx * l; v[o + 4] = ny * l; v[o + 5] = nz * l; v[o + 6] = bone; v[o + 7] = slot;
        return nv++;
    }

    private void tri(int a, int b, int c) {
        if (ni + 3 > ix.length) ix = java.util.Arrays.copyOf(ix, ix.length * 2);
        ix[ni++] = a; ix[ni++] = b; ix[ni++] = c;
    }

    /** Rings of {y, radiusX, radiusZ, centreX, centreZ}, going up. */
    private void loft(int seg, float power, float[]... r) {
        int base = nv, n = r.length;
        for (int i = 0; i < n; i++) {
            float[] a = r[Math.max(0, i - 1)], b = r[Math.min(n - 1, i + 1)], c = r[i];
            float dy = b[0] - a[0], dx = b[1] - a[1], dz = b[2] - a[2];
            for (int k = 0; k <= seg; k++) {
                float t = k * U.TAU / seg, cs = U.cos(t), sn = U.sin(t);
                float px = Math.signum(cs) * (float) Math.pow(Math.abs(cs), power), pz = Math.signum(sn) * (float) Math.pow(Math.abs(sn), power);
                float slope = -(dx * Math.abs(cs) + dz * Math.abs(sn));
                float s = Math.max(0.0001f, Math.abs(dy));
                vert(c[3] + px * c[1], c[0], c[4] + pz * c[2], cs * s / Math.max(0.3f, c[1] / Math.max(c[1], c[2])), slope, sn * s / Math.max(0.3f, c[2] / Math.max(c[1], c[2])));
            }
        }
        for (int i = 0; i < n - 1; i++) for (int k = 0; k < seg; k++) {
            int a = base + i * (seg + 1) + k, b = a + seg + 1;
            tri(a, b, a + 1); tri(b, b + 1, a + 1);
        }
    }

    private static float[] ring(float y, float rx, float rz, float cx, float cz) { return new float[]{y, rx, rz, cx, cz}; }

    private void ball(float cx, float cy, float cz, float rx, float ry, float rz, int seg, int rings) {
        float[][] r = new float[rings + 1][];
        for (int i = 0; i <= rings; i++) {
            float a = -U.PI / 2 + U.PI * i / rings;
            r[i] = ring(cy + U.sin(a) * ry, U.cos(a) * rx, U.cos(a) * rz, cx, cz);
        }
        int first = nv;
        loft(seg, 1, r);
        for (int i = first; i < nv; i++) {
            int o = i * 8;
            float nx = (v[o] - cx) / (rx * rx), ny = (v[o + 1] - cy) / (ry * ry), nz = (v[o + 2] - cz) / (rz * rz);
            float l = 1f / Math.max(1e-6f, U.sqrt(nx * nx + ny * ny + nz * nz));
            v[o + 3] = nx * l; v[o + 4] = ny * l; v[o + 5] = nz * l;
        }
    }

    /** Half width of the head at a height: a ball, a little fuller at the cheeks. */
    private static float headR(float y) {
        float q = (y - 0.235f) / 0.262f, k = (y - 0.145f) / 0.085f;
        return 0.262f * U.sqrt(Math.max(0, 1 - q * q)) * (1 + 0.07f * (float) Math.exp(-k * k));
    }

    /** A small dab on the front of the head, seated on its surface. */
    private void face(float z, float y, float ry, float rz) {
        float r = headR(y);
        ball(0.02f + U.sqrt(Math.max(0, r * r - z * z)), y, z, 0.012f, ry, rz, 6, 3);
    }

    private void part(int b, int s) { bone = b; slot = s; }

    /** Tube running forwards. Rows of {x, bottom, top, half width}; power below 1 squares off the section. */
    private void tube(int seg, float power, float[]... r) {
        int base = nv, n = r.length;
        float[][][] p = new float[n][seg][3];
        for (int i = 0; i < n; i++) for (int k = 0; k < seg; k++) {
            float t = k * U.TAU / seg, cs = U.cos(t), sn = U.sin(t);
            float pc = Math.signum(cs) * (float) Math.pow(Math.abs(cs), power), ps = Math.signum(sn) * (float) Math.pow(Math.abs(sn), power);
            // Wider towards the ground, as a foot is.
            float w = r[i][3] * (1 - 0.16f * Math.max(0, ps));
            p[i][k][0] = r[i][0]; p[i][k][1] = (r[i][1] + r[i][2]) / 2 + ps * (r[i][2] - r[i][1]) / 2; p[i][k][2] = pc * w;
        }
        for (int i = 0; i < n; i++) for (int k = 0; k <= seg; k++) {
            float[] a = p[Math.max(0, i - 1)][k % seg], b = p[Math.min(n - 1, i + 1)][k % seg], e = p[i][(k + 1) % seg], f = p[i][(k + seg - 1) % seg], q = p[i][k % seg];
            float ux = b[0] - a[0], uy = b[1] - a[1], uz = b[2] - a[2], vx = e[0] - f[0], vy = e[1] - f[1], vz = e[2] - f[2];
            float nx = vy * uz - vz * uy, ny = vz * ux - vx * uz, nz = vx * uy - vy * ux;
            float cy = (r[i][1] + r[i][2]) / 2;
            if ((q[1] - cy) * ny + q[2] * nz < 0) { nx = -nx; ny = -ny; nz = -nz; }
            if (r[i][3] < 0.012f) { nx = i == 0 ? -1 : 1; ny = nz = 0; }
            vert(q[0], q[1], q[2], nx, ny, nz);
        }
        for (int i = 0; i < n - 1; i++) for (int k = 0; k < seg; k++) {
            int a = base + i * (seg + 1) + k, b = a + seg + 1;
            tri(a, b, a + 1); tri(b, b + 1, a + 1);
        }
    }

    private static float[] row(float x, float lo, float hi, float w) { return new float[]{x, lo, hi, w}; }

    /** A football boot, toe forwards. fine adds the studs and laces that only show from close by. */
    private void boot(int b, boolean fine) {
        part(b, BOOTS);
        tube(16, 0.86f, row(-0.108f, -0.045f, -0.005f, 0.008f), row(-0.104f, -0.072f, 0.030f, 0.036f), row(-0.085f, -0.080f, 0.052f, 0.056f), row(-0.035f, -0.082f, 0.060f, 0.064f), row(0.015f, -0.082f, 0.046f, 0.062f),
            row(0.060f, -0.082f, 0.020f, 0.066f), row(0.105f, -0.082f, -0.004f, 0.073f), row(0.150f, -0.081f, -0.024f, 0.069f), row(0.182f, -0.078f, -0.038f, 0.052f), row(0.198f, -0.070f, -0.048f, 0.028f), row(0.203f, -0.062f, -0.056f, 0.006f));
        part(b, SOLE);
        tube(14, 0.7f, row(-0.109f, -0.088f, -0.074f, 0.010f), row(-0.104f, -0.092f, -0.070f, 0.044f), row(-0.060f, -0.092f, -0.070f, 0.064f), row(0.0f, -0.092f, -0.072f, 0.060f), row(0.060f, -0.092f, -0.071f, 0.068f),
            row(0.110f, -0.092f, -0.069f, 0.077f), row(0.160f, -0.090f, -0.066f, 0.068f), row(0.192f, -0.085f, -0.062f, 0.042f), row(0.207f, -0.078f, -0.062f, 0.008f));
        if (fine) studs(b);
    }

    private void studs(int b) {
        part(b, SOLE);
        for (int i = 0; i < 6; i++) {
            float x = new float[]{-0.075f, -0.075f, 0.070f, 0.070f, 0.140f, 0.140f}[i], z = (i % 2 == 0 ? 1 : -1) * (i < 2 ? 0.036f : 0.046f);
            loft(7, 1, ring(-0.118f, 0.0f, 0.0f, x, z), ring(-0.117f, 0.010f, 0.010f, x, z), ring(-0.088f, 0.016f, 0.016f, x, z));
        }
        part(b, WHITE);
        for (int i = 0; i < 4; i++) { float x = 0.026f + i * 0.022f, y = 0.044f - i * 0.0135f; ball(x, y, 0, 0.0065f, 0.0060f, 0.034f - i * 0.002f, 7, 4); }
        for (int k = -1; k <= 1; k += 2) ball(0.012f, 0.054f, k * 0.018f, 0.011f, 0.007f, 0.017f, 7, 4);
    }

    /** A hand hanging down: palm, four fingers and a thumb. fat is for a goalkeeper's glove. */
    private void hand(int b, int s, float fat) {
        part(b, HANDS);
        ball(0.004f, -0.200f, 0, 0.030f * fat, 0.050f * fat, 0.046f * fat, 10, 7);
        for (int i = 0; i < 4; i++) {
            float x = (0.034f - i * 0.0225f) * fat, l = (i == 0 || i == 3 ? 0.030f : 0.036f) * fat;
            // Fingers side by side across the hand, curling a little towards the thigh.
            ball(0.010f * fat, -0.200f - 0.046f * fat - l * 0.62f, x, 0.0150f * fat, l, 0.0135f * fat, 7, 6);
        }
        ball(0.030f * fat, -0.200f - 0.006f * fat, -s * 0.030f * fat, 0.017f * fat, 0.034f * fat, 0.016f * fat, 7, 6);
        if (fat > 1.1f) {
            loft(12, 1, ring(-0.176f, 0.046f, 0.052f, 0, 0), ring(-0.168f, 0.052f, 0.058f, 0, 0), ring(-0.128f, 0.056f, 0.060f, 0, 0), ring(-0.120f, 0.050f, 0.054f, 0, 0));
            part(b, SHORTS);
            loft(12, 1, ring(-0.160f, 0.0525f, 0.0585f, 0, 0), ring(-0.158f, 0.0565f, 0.0625f, 0, 0), ring(-0.142f, 0.0585f, 0.0640f, 0, 0), ring(-0.140f, 0.0545f, 0.0595f, 0, 0));
        }
    }

    private void torso() {
        part(TORSO, SHIRT);
        loft(24, 0.90f, ring(-0.058f, 0.160f, 0.216f, 0, 0), ring(-0.055f, 0.176f, 0.236f, 0, 0), ring(-0.030f, 0.181f, 0.240f, 0, 0), ring(0.02f, 0.170f, 0.224f, 0.002f, 0), ring(0.08f, 0.161f, 0.212f, 0.004f, 0), ring(0.15f, 0.164f, 0.216f, 0.007f, 0), ring(0.23f, 0.170f, 0.227f, 0.008f, 0),
            ring(0.30f, 0.161f, 0.232f, 0.003f, 0), ring(0.35f, 0.143f, 0.215f, -0.003f, 0), ring(0.39f, 0.116f, 0.170f, -0.004f, 0), ring(0.415f, 0.092f, 0.115f, -0.002f, 0), ring(0.425f, 0.078f, 0.088f, 0, 0));
        part(TORSO, SHIRT2);
        loft(16, 1, ring(0.404f, 0.094f, 0.106f, 0, 0), ring(0.418f, 0.098f, 0.108f, 0, 0), ring(0.436f, 0.092f, 0.098f, 0, 0), ring(0.441f, 0.082f, 0.086f, 0, 0), ring(0.424f, 0.074f, 0.078f, 0, 0));
    }

    private void sleeve(int u) {
        part(u, SLEEVE);
        loft(14, 1, ring(-0.166f, 0.070f, 0.070f, 0, 0), ring(-0.169f, 0.082f, 0.082f, 0, 0), ring(-0.160f, 0.087f, 0.087f, 0, 0), ring(-0.11f, 0.086f, 0.085f, 0, 0), ring(-0.05f, 0.084f, 0.083f, 0, 0), ring(0.02f, 0.079f, 0.076f, 0, 0), ring(0.055f, 0.056f, 0.056f, 0, 0), ring(0.075f, 0.028f, 0.028f, 0, 0), ring(0.080f, 0, 0, 0, 0));
    }

    /** Pieces that menus show on their own. */
    int kitFirst, kitCount, bootFirst, bootCount, gloveFirst, gloveCount;
    /** Details drawn only for figures near the camera, and the hands of outfield players and of keepers. */
    int suitFirst, suitCount, fineFirst, fineCount, keeperFirst, keeperCount, bareFirst, bareCount;

    void build(Gl gl) {
        // Shorts.
        part(PELVIS, SHORTS);
        loft(14, 0.9f, ring(-0.09f, 0.135f, 0.20f, 0, 0), ring(-0.03f, 0.165f, 0.225f, 0, 0), ring(0.06f, 0.165f, 0.215f, 0, 0), ring(0.13f, 0.15f, 0.20f, 0, 0));
        for (int s = -1; s <= 1; s += 2) {
            part(s < 0 ? THIGH_L : THIGH_R, SHORTS);
            loft(10, 1, ring(-0.19f, 0.128f, 0.122f, 0, s * 0.006f), ring(-0.185f, 0.135f, 0.128f, 0, s * 0.006f), ring(-0.05f, 0.122f, 0.114f, 0, 0), ring(0.03f, 0.07f, 0.07f, 0, 0));
            part(s < 0 ? THIGH_L : THIGH_R, SKIN);
            loft(14, 1, ring(-0.27f - 0.055f, 0.050f, 0.050f, 0, 0), ring(-0.27f - 0.02f, 0.071f, 0.070f, 0, 0), ring(-0.27f + 0.03f, 0.077f, 0.075f, 0, 0), ring(-0.14f, 0.088f, 0.086f, 0, 0));
            part(s < 0 ? SHIN_L : SHIN_R, SKIN);
            loft(14, 1, ring(-0.08f, 0.074f, 0.072f, 0, 0), ring(-0.01f, 0.074f, 0.072f, 0, 0), ring(0.03f, 0.066f, 0.064f, 0, 0), ring(0.055f, 0.045f, 0.045f, 0, 0), ring(0.066f, 0, 0, 0, 0));
            part(s < 0 ? SHIN_L : SHIN_R, SOCKS);
            loft(14, 1, ring(-0.25f - 0.02f, 0.062f, 0.060f, 0, 0), ring(-0.17f, 0.078f, 0.074f, -0.006f, 0), ring(-0.09f, 0.092f, 0.088f, -0.008f, 0), ring(-0.055f, 0.094f, 0.09f, -0.004f, 0), ring(-0.045f, 0.075f, 0.072f, 0, 0));
            boot(s < 0 ? FOOT_L : FOOT_R, false);
        }
        // Shirt.
        torso();
        part(TORSO, SKIN);
        loft(10, 1, ring(0.38f, 0.072f, 0.074f, 0, 0), ring(0.50f, 0.068f, 0.070f, 0.005f, 0));
        for (int s = -1; s <= 1; s += 2) {
            int u = s < 0 ? UARM_L : UARM_R, l = s < 0 ? LARM_L : LARM_R;
            sleeve(u);
            part(u, SKIN);
            loft(12, 1, ring(-0.21f - 0.045f, 0.034f, 0.034f, 0, 0), ring(-0.21f - 0.015f, 0.048f, 0.048f, 0, 0), ring(-0.21f + 0.02f, 0.052f, 0.052f, 0, 0), ring(-0.13f, 0.057f, 0.057f, 0, 0));
            part(l, SKIN);
            loft(12, 1, ring(-0.17f, 0.038f, 0.038f, 0, 0), ring(-0.06f, 0.050f, 0.050f, 0, 0), ring(0.0f, 0.050f, 0.050f, 0, 0), ring(0.030f, 0.040f, 0.040f, 0, 0), ring(0.048f, 0, 0, 0, 0));
        }
        // Head: large and round, the friendliest part.
        part(HEAD, SKIN);
        float[][] skull = new float[19][];
        for (int i = 0; i < skull.length; i++) { float y = 0.235f - 0.262f * U.cos(U.PI * i / (skull.length - 1)); skull[i] = ring(y, headR(y), headR(y), 0.02f, 0); }
        loft(28, 1, skull);
        ball(0.0f, 0.20f, -0.262f, 0.045f, 0.062f, 0.032f, 8, 6);
        ball(0.0f, 0.20f, 0.262f, 0.045f, 0.062f, 0.032f, 8, 6);
        ball(0.285f, 0.175f, 0, 0.034f, 0.030f, 0.034f, 8, 6);
        for (int s = -1; s <= 1; s += 2) {
            // White, iris and a spot of light, under a lid.
            part(HEAD, WHITE);
            ball(0.246f, 0.234f, s * 0.094f, 0.026f, 0.050f, 0.040f, 14, 10);
            ball(0.2765f, 0.250f, s * 0.079f, 0.006f, 0.010f, 0.009f, 7, 5);
            part(HEAD, DARK);
            ball(0.2575f, 0.232f, s * 0.088f, 0.0185f, 0.034f, 0.026f, 14, 10);
            part(HEAD, SKIN);
            ball(0.238f, 0.272f, s * 0.096f, 0.034f, 0.021f, 0.046f, 12, 6);
            part(HEAD, HAIR);
            // Raised brows that follow the curve of the head.
            for (int i = 0; i < 7; i++) { float z = 0.055f + i * 0.014f, q = (i - 3) / 3f; face(z * s, 0.330f - 0.011f * q * q, 0.013f, 0.016f); }
        }
        bodyCount = ni;
        for (int h = 0; h < HAIRS; h++) {
            hairFirst[h] = ni;
            part(HEAD, HAIR);
            hair(h);
            hairCount[h] = ni - hairFirst[h];
        }
        bareFirst = ni; hand(LARM_L, -1, 1); hand(LARM_R, 1, 1); bareCount = ni - bareFirst;
        keeperFirst = ni; hand(LARM_L, -1, 1.34f); hand(LARM_R, 1, 1.34f); keeperCount = ni - keeperFirst;
        suitFirst = ni;
        // Long sleeves and legs, a zip, a flat cap and a moustache.
        for (int s = -1; s <= 1; s += 2) {
            part(s < 0 ? THIGH_L : THIGH_R, SHORTS);
            loft(14, 1, ring(-0.335f, 0.096f, 0.094f, 0, 0), ring(-0.26f, 0.110f, 0.107f, 0, 0), ring(-0.19f, 0.139f, 0.132f, 0, s * 0.006f), ring(-0.05f, 0.134f, 0.126f, 0, 0), ring(0.02f, 0.09f, 0.09f, 0, 0));
            part(s < 0 ? SHIN_L : SHIN_R, SHORTS);
            loft(14, 1, ring(-0.285f, 0.078f, 0.076f, 0, 0), ring(-0.275f, 0.098f, 0.096f, 0, 0), ring(-0.09f, 0.104f, 0.100f, -0.004f, 0), ring(0.02f, 0.094f, 0.092f, 0, 0), ring(0.06f, 0.05f, 0.05f, 0, 0), ring(0.07f, 0, 0, 0, 0));
            part(s < 0 ? UARM_L : UARM_R, SLEEVE);
            loft(14, 1, ring(-0.275f, 0.062f, 0.062f, 0, 0), ring(-0.21f, 0.074f, 0.074f, 0, 0), ring(-0.15f, 0.084f, 0.084f, 0, 0));
            part(s < 0 ? LARM_L : LARM_R, SLEEVE);
            loft(14, 1, ring(-0.166f, 0.048f, 0.048f, 0, 0), ring(-0.160f, 0.060f, 0.060f, 0, 0), ring(-0.06f, 0.068f, 0.068f, 0, 0), ring(0.02f, 0.068f, 0.068f, 0, 0), ring(0.06f, 0.03f, 0.03f, 0, 0), ring(0.066f, 0, 0, 0, 0));
        }
        part(TORSO, SHIRT2);
        loft(8, 1, ring(-0.03f, 0.008f, 0.010f, 0.180f, 0), ring(0.15f, 0.008f, 0.010f, 0.168f, 0), ring(0.30f, 0.008f, 0.010f, 0.160f, 0), ring(0.40f, 0.008f, 0.010f, 0.112f, 0));
        part(HEAD, SHORTS);
        ball(-0.01f, 0.415f, 0, 0.318f, 0.105f, 0.300f, 26, 10); ball(0.235f, 0.392f, 0, 0.170f, 0.026f, 0.205f, 22, 6); ball(0.0f, 0.515f, 0, 0.022f, 0.016f, 0.022f, 8, 5);
        part(HEAD, HAIR);
        for (int s = -1; s <= 1; s += 2) ball(0.272f, 0.115f, s * 0.052f, 0.026f, 0.022f, 0.062f, 12, 6);
        suitCount = ni - suitFirst;
        fineFirst = ni;
        studs(FOOT_L); studs(FOOT_R);
        fineCount = ni - fineFirst;
        kitFirst = ni; torso(); sleeve(UARM_L); sleeve(UARM_R);
        part(TORSO, SOCKS); ball(0, 0.405f, 0, 0.080f, 0.010f, 0.085f, 14, 4); kitCount = ni - kitFirst;
        bootFirst = ni; boot(PELVIS, true); part(PELVIS, SOCKS); ball(-0.035f, 0.052f, 0, 0.050f, 0.012f, 0.046f, 14, 4); bootCount = ni - bootFirst;
        gloveFirst = ni; hand(PELVIS, -1, 1.34f); gloveCount = ni - gloveFirst;
        ByteBuffer b = ByteBuffer.allocateDirect(nv * STRIDE).order(ByteOrder.nativeOrder());
        for (int i = 0; i < nv; i++) {
            int o = i * 8;
            int part = (int) v[o + 6];
            float girth = GIRTH[part], length = LENGTH[part];
            b.putFloat(v[o] * girth).putFloat(v[o + 1] * length).putFloat(v[o + 2] * girth);
            b.put((byte) (v[o + 3] * 127)).put((byte) (v[o + 4] * 127)).put((byte) (v[o + 5] * 127)).put((byte) 0);
            b.put((byte) v[o + 6]).put((byte) v[o + 7]).put((byte) 0).put((byte) 0);
        }
        b.flip();
        ByteBuffer ib = ByteBuffer.allocateDirect(ni * 4).order(ByteOrder.nativeOrder());
        for (int i = 0; i < ni; i++) ib.putInt(ix[i]);
        ib.flip();
        mesh = gl.mesh(STRIDE, new int[][]{{3, 0, 0}, {4, 2, 12}, {4, 3, 16}});
        gl.upload(mesh, b, nv * STRIDE, ib, ni * 4, false);
        v = null; ix = null;
    }

    /** Skull cap: a shell from a front hairline up and over to the nape. */
    private void cap(float r, float front, float back, float lift) {
        int seg = 26, rings = 10, base = nv;
        float cx = 0.005f, cy = 0.238f;
        for (int i = 0; i <= rings; i++) for (int k = 0; k <= seg; k++) {
            float a = k * U.TAU / seg;
            // Lowest angle depends on direction: high at the forehead, low behind.
            float f = 0.5f + 0.5f * U.cos(a);
            float low = U.lerp(back, front, U.smooth(0.25f, 0.85f, f));
            float e = U.lerp(low, U.PI / 2, i / (float) rings);
            float rr = r * (i == 0 ? 0.955f : 1) + lift * Math.max(0, U.sin(e));
            float ce = U.cos(e), se = U.sin(e);
            vert(cx + U.cos(a) * ce * rr, cy + se * rr, U.sin(a) * ce * rr, U.cos(a) * ce, se, U.sin(a) * ce);
        }
        for (int i = 0; i < rings; i++) for (int k = 0; k < seg; k++) {
            int a = base + i * (seg + 1) + k, b = a + seg + 1;
            tri(a, b, a + 1); tri(b, b + 1, a + 1);
        }
    }

    private void hair(int h) {
        switch (h) {
            case 0: cap(0.283f, 0.62f, -0.45f, 0.015f); break;
            case 1: // Side part with volume.
                cap(0.285f, 0.60f, -0.50f, 0.03f);
                ball(0.13f, 0.455f, 0.05f, 0.15f, 0.075f, 0.17f, 18, 10);
                ball(0.09f, 0.455f, -0.10f, 0.14f, 0.06f, 0.11f, 16, 9);
                break;
            case 2: // Curls.
                cap(0.29f, 0.62f, -0.40f, 0.02f);
                for (int i = 0; i < 26; i++) {
                    float e = U.lerp(0.25f, 1.45f, (i % 13) / 12f), a = i * 2.4f;
                    if (U.cos(a) > 0.55f && e < 0.75f) e = 0.85f;
                    ball(0.005f + U.cos(a) * U.cos(e) * 0.285f, 0.245f + U.sin(e) * 0.285f, U.sin(a) * U.cos(e) * 0.285f, 0.075f, 0.075f, 0.075f, 9, 6);
                }
                break;
            case 3: // Rounded afro.
                cap(0.31f, 0.56f, -0.35f, 0.075f);
                ball(-0.05f, 0.33f, 0, 0.325f, 0.285f, 0.345f, 26, 15);
                break;
            case 4: // Long, tied back.
                cap(0.285f, 0.66f, -0.55f, 0.015f);
                ball(-0.30f, 0.33f, 0, 0.075f, 0.075f, 0.075f, 8, 6);
                ball(-0.36f, 0.22f, 0, 0.06f, 0.13f, 0.065f, 8, 7);
                break;
            case 5: // Quiff.
                cap(0.282f, 0.62f, -0.40f, 0.01f);
                loft(20, 1, ring(0.40f, 0.17f, 0.15f, 0.06f, 0), ring(0.47f, 0.19f, 0.16f, 0.075f, 0), ring(0.545f, 0.14f, 0.125f, 0.11f, 0), ring(0.575f, 0.05f, 0.06f, 0.13f, 0), ring(0.578f, 0, 0, 0.13f, 0));
                break;
            case 6: // Shoulder length.
                cap(0.292f, 0.60f, -0.95f, 0.02f);
                ball(-0.10f, 0.05f, 0, 0.17f, 0.15f, 0.25f, 12, 8);
                break;
            default: // Close shave: just a shadow of hair.
                cap(0.268f, 0.66f, -0.35f, 0.002f);
        }
    }
}
