package qc.gfx;

import qc.sim.Athlete;

/**
 * A character: one skinned mesh, posed from scratch each frame. Feet and racket hand are placed first and the limbs
 * are solved to reach them, which is why the racket really meets the ball.
 */
public final class Figure {
    static final int PELVIS = 0, CHEST = 1, HEAD = 2, UARM = 3, FARM = 4, RACKET = 5, UARM2 = 6, FARM2 = 7, THIGH = 8,
            SHIN = 9, FOOT = 10, THIGH2 = 11, SHIN2 = 12, FOOT2 = 13, BONES = 14;
    public static final int[] LAYOUT = {3, 3, 3, 3};
    static final int STRIDE = 12;
    private static final float UP = 0.285f, LOW = 0.275f, TH = 0.43f, SH = 0.42f, GRIP = 0.50f;

    // Rest joints for a right-handed figure facing -z. The racket arm is on +x.
    private static final float[][] JOINT = {
        {0, 0.95f, 0}, {0, 1.08f, 0}, {0, 1.47f, 0}, {0.205f, 1.41f, 0}, {0.205f, 1.41f - UP, 0}, {0, 0, 0},
        {-0.205f, 1.41f, 0}, {-0.205f, 1.41f - UP, 0}, {0.1f, 0.93f, 0}, {0.1f, 0.93f - TH, 0}, {0.1f, 0.08f, 0},
        {-0.1f, 0.93f, 0}, {-0.1f, 0.93f - TH, 0}, {-0.1f, 0.08f, 0}};

    public final Look look;
    public final int hand; // +1 right-handed, -1 left-handed
    private float[] v = new float[STRIDE * 6000];
    private int n;
    private int buffer = -1;
    private int count;
    public final float[] bones = new float[BONES * 12];

    // Smoothed animation state.
    public float x, z, yaw;
    private float stride, speed, dirR, dirF, crouch, lean, twist, headYaw;
    private float breathe;
    private final float[] hr = new float[3], hl = new float[3], rd = new float[3];
    private boolean fresh = true;
    /** Point the character looks at. */
    public float lookX, lookY, lookZ;
    /** 0 = neutral, 1 = pleased, -1 = a small shrug; eases in after a point. */
    public float mood;
    /** 0 while the ball is in play, 1 between points: stands tall with the racket lowered. */
    public float calm;
    private float moodNow, calmNow, splitT = 9;

    /** The small hop every player makes as the opponent strikes. */
    public void split() {
        splitT = 0;
    }

    public Figure(Look look, int hand) {
        this.look = look;
        this.hand = hand;
        build();
    }

    // ---- Mesh --------------------------------------------------------------------------------------------------

    private float cr, cg, cb;
    private boolean cloth; // colours come from the shirt's design

    /** The same surface with more rings, so that a design printed on it has clean edges. */
    private static float[][] finer(float[][] g, int k) {
        float[][] o = new float[(g.length - 1) * k + 1][8];
        for (int i = 0; i < o.length; i++) {
            int a = Math.min(i / k, g.length - 2);
            float t = i / (float) k - a;
            for (int j = 0; j < 8; j++) o[i][j] = g[a][j] + (g[a + 1][j] - g[a][j]) * t;
            o[i][5] = g[a][5]; o[i][6] = g[a][6];
        }
        return o;
    }

    private void color(int c) {
        cr = (c >> 16 & 255) / 255f;
        cg = (c >> 8 & 255) / 255f;
        cb = (c & 255) / 255f;
    }

    private void put(float px, float py, float pz, float nx, float ny, float nz, int a, int b, float w) {
        if (n + STRIDE > v.length) v = java.util.Arrays.copyOf(v, v.length * 2);
        v[n++] = px; v[n++] = py; v[n++] = pz;
        v[n++] = nx; v[n++] = ny; v[n++] = nz;
        v[n++] = cr; v[n++] = cg; v[n++] = cb;
        v[n++] = a; v[n++] = b; v[n++] = w;
    }

    /** Rings are {y, centre x, centre z, radius x, radius z, bone a, bone b, weight of a}. */
    private void loft(float[][] g, int sides, int[] colors) {
        float[][][] p = new float[g.length][sides + 1][6];
        for (int i = 0; i < g.length; i++) {
            float[] a = g[Math.max(0, i - 1)], b = g[Math.min(g.length - 1, i + 1)];
            float dy = b[0] - a[0], dr = (b[3] + b[4] - a[3] - a[4]) * 0.5f;
            if (Math.abs(dy) < 1e-4f) dy = 1e-4f;
            for (int j = 0; j <= sides; j++) {
                double t = 2 * Math.PI * j / sides;
                float c = (float) Math.cos(t), s = (float) Math.sin(t);
                float[] q = p[i][j];
                q[0] = g[i][1] + c * g[i][3];
                q[1] = g[i][0];
                q[2] = g[i][2] + s * g[i][4];
                float sg = Math.signum(dy);
                float nx = c * dy * sg, ny = -dr * sg, nz = s * dy * sg;
                if (g[i][3] < 0.004f) { nx = 0; nz = 0; ny = i == 0 ? -sg : sg; }
                float l = (float) Math.sqrt(nx * nx + ny * ny + nz * nz) + 1e-6f;
                q[3] = nx / l; q[4] = ny / l; q[5] = nz / l;
            }
        }
        for (int i = 0; i + 1 < g.length; i++) {
            color(colors[Math.min(i, colors.length - 1)]);
            for (int j = 0; j < sides; j++) {
                if (cloth) color(look.clothAt((g[i][0] + g[i + 1][0]) / 2, 2 * Math.PI * (j + 0.5) / sides));
                vert(p[i][j], g[i]); vert(p[i + 1][j], g[i + 1]); vert(p[i + 1][j + 1], g[i + 1]);
                vert(p[i][j], g[i]); vert(p[i + 1][j + 1], g[i + 1]); vert(p[i][j + 1], g[i]);
            }
        }
    }

    private void vert(float[] q, float[] g) {
        put(q[0], q[1], q[2], q[3], q[4], q[5], (int) g[5], (int) g[6], g[7]);
    }

    private void ball(float cx, float cy, float cz, float rx, float ry, float rz, int bone, int rows, int sides) {
        float[][] g = new float[rows + 1][];
        for (int i = 0; i <= rows; i++) {
            double a = Math.PI * i / rows;
            float s = (float) Math.sin(a);
            g[i] = new float[]{cy + (float) Math.cos(a) * ry, cx, cz, Math.max(0.001f, s * rx), Math.max(0.001f, s * rz), bone, bone, 1};
        }
        int c = ((int) (cr * 255 + 0.5f) << 16) | ((int) (cg * 255 + 0.5f) << 8) | (int) (cb * 255 + 0.5f);
        loft(g, sides, new int[]{c});
    }

    private void arm(int u, int f, float x) {
        int sl = look.pattern == Look.HALVES && x < 0 || look.pattern == Look.YOKE ? look.second : look.shirt, sk = look.skin, cu = look.pattern == Look.PLAIN ? sl : look.trim;
        float y = 1.41f;
        loft(new float[][]{
            {y + 0.040f, x * 0.84f, 0, 0.006f, 0.006f, CHEST, u, 0.8f}, {y + 0.034f, x * 0.87f, 0, 0.036f, 0.034f, CHEST, u, 0.7f}, {y + 0.014f, x * 0.92f, 0, 0.054f, 0.052f, CHEST, u, 0.55f},
            {y - 0.02f, x * 0.98f, 0, 0.058f, 0.060f, CHEST, u, 0.25f}, {y - 0.08f, x, 0, 0.057f, 0.060f, u, u, 1}, {y - 0.15f, x, 0, 0.061f, 0.064f, u, u, 1},
            {y - 0.151f, x, 0, 0.049f, 0.050f, u, u, 1}, {y - 0.22f, x, 0, 0.045f, 0.046f, u, u, 1}, {y - UP + 0.03f, x, 0, 0.042f, 0.042f, u, f, 0.75f},
            {y - UP - 0.03f, x, 0, 0.042f, 0.042f, u, f, 0.25f}, {y - UP - 0.09f, x, 0, 0.043f, 0.042f, f, f, 1}, {y - UP - 0.19f, x, 0, 0.033f, 0.032f, f, f, 1},
            {y - UP - 0.191f, x, 0, 0.039f, 0.038f, f, f, 1}, {y - UP - 0.235f, x, 0, 0.038f, 0.037f, f, f, 1}, {y - UP - 0.236f, x, 0, 0.031f, 0.028f, f, f, 1},
            {y - UP - LOW, x, 0, 0.041f, 0.034f, f, f, 1}, {y - UP - LOW - 0.045f, x, 0, 0.036f, 0.030f, f, f, 1}, {y - UP - LOW - 0.075f, x, 0, 0.004f, 0.004f, f, f, 1}},
            12, new int[]{sl, sl, sl, sl, cu, cu, sk, sk, sk, sk, sk, u == UARM ? look.trim : sk, u == UARM ? look.trim : sk, sk, sk, sk, sk});
    }

    private void leg(int t, int s, int f, float x) {
        int sk = look.skin, bo = look.skirt ? shade(look.bottom, 0.86f) : look.bottom, so = 0xF7F4EC;
        float y = 0.93f, k = y - TH, hem = look.skirt ? 0.11f : 0.24f, q = look.skirt ? 0.84f : 1;
        loft(new float[][]{
            {y + 0.02f, x * 0.95f, 0, 0.088f * q, 0.098f * q, PELVIS, t, 0.7f}, {y - 0.06f, x, 0, 0.096f * q, 0.104f * q, PELVIS, t, 0.35f}, {y - hem + 0.05f, x, 0, 0.096f * q, 0.100f * q, t, t, 1},
            {y - hem, x, 0, 0.098f * q, 0.101f * q, t, t, 1}, {y - hem - 0.001f, x, 0, 0.074f, 0.078f, t, t, 1}, {k + 0.09f, x, 0, 0.060f, 0.063f, t, t, 1},
            {k + 0.03f, x, -0.004f, 0.054f, 0.058f, t, s, 0.72f}, {k - 0.03f, x, -0.002f, 0.050f, 0.053f, t, s, 0.28f}, {k - 0.12f, x, 0.014f, 0.055f, 0.060f, s, s, 1},
            {k - 0.25f, x, 0.006f, 0.040f, 0.042f, s, s, 1}, {k - 0.251f, x, 0.006f, 0.045f, 0.047f, s, s, 1}, {0.10f, x, 0.004f, 0.040f, 0.043f, s, f, 0.6f},
            {0.06f, x, 0.004f, 0.040f, 0.043f, f, f, 1}},
            12, new int[]{bo, bo, bo, bo, sk, sk, sk, sk, sk, so, so, so});
        // Shoe
        color(look.shoe);
        loft(new float[][]{{0.105f, x, 0.012f, 0.046f, 0.052f, f, f, 1}, {0.075f, x, -0.012f, 0.052f, 0.088f, f, f, 1}, {0.045f, x, -0.042f, 0.056f, 0.128f, f, f, 1},
            {0.022f, x, -0.045f, 0.060f, 0.136f, f, f, 1}, {0.021f, x, -0.045f, 0.063f, 0.140f, f, f, 1}, {0.0f, x, -0.045f, 0.061f, 0.136f, f, f, 1},
            {0.0f, x, -0.045f, 0.001f, 0.001f, f, f, 1}}, 14, new int[]{look.shoe, look.shoe, look.shoe, look.trim, look.trim, look.trim});
    }

    static int shade(int c, float k) {
        int r = Math.min(255, (int) ((c >> 16 & 255) * k)), g = Math.min(255, (int) ((c >> 8 & 255) * k)), b = Math.min(255, (int) ((c & 255) * k));
        return r << 16 | g << 8 | b;
    }

    private void build() {
        float w = look.build;
        int sh = look.shirt, bo = look.bottom, tr = look.trim;
        // Hips and torso
        loft(new float[][]{
            {0.868f, 0, 0, 0.02f, 0.02f, PELVIS, PELVIS, 1}, {0.875f, 0, 0, 0.10f * w, 0.070f * w, PELVIS, PELVIS, 1}, {0.90f, 0, 0, 0.155f * w, 0.104f * w, PELVIS, PELVIS, 1}, {0.94f, 0, 0, 0.176f * w, 0.128f * w, PELVIS, PELVIS, 1},
            {0.98f, 0, 0, 0.150f * w, 0.106f * w, PELVIS, PELVIS, 1}, {1.02f, 0, 0, 0.120f * w, 0.085f * w, PELVIS, PELVIS, 1}},
            20, new int[]{bo});
        float[][] shirt = {
            {0.972f, 0, 0, 0.176f * w, 0.131f * w, PELVIS, CHEST, 1f}, {1.0f, 0, 0, 0.170f * w, 0.126f * w, PELVIS, CHEST, 0.8f}, {1.05f, 0, 0, 0.160f * w, 0.118f * w, PELVIS, CHEST, 0.55f}, {1.13f, 0, 0, 0.160f * w, 0.116f * w, PELVIS, CHEST, 0.2f},
            {1.24f, 0, 0, 0.180f * w, 0.126f * w, CHEST, CHEST, 1}, {1.33f, 0, 0, 0.197f * w, 0.128f * w, CHEST, CHEST, 1}, {1.392f, 0, 0, 0.199f * w, 0.114f * w, CHEST, CHEST, 1},
            {1.430f, 0, 0, 0.176f * w, 0.098f * w, CHEST, CHEST, 1}, {1.456f, 0, 0, 0.120f * w, 0.080f * w, CHEST, CHEST, 1}, {1.474f, 0, 0, 0.070f, 0.064f, CHEST, CHEST, 1}};
        if (look.pattern == Look.PLAIN) loft(shirt, 24, new int[]{sh, sh, sh, sh, tr, sh, sh, sh});
        else {
            cloth = true;
            loft(finer(shirt, look.pattern == Look.SASH ? 9 : 5), look.pattern == Look.SASH ? 64 : look.pattern == Look.PINS ? 48 : 40, new int[]{sh});
            cloth = false;
        }
        loft(new float[][]{{1.470f, 0, 0, 0.074f, 0.067f, CHEST, CHEST, 1}, {1.484f, 0, 0, 0.060f, 0.057f, CHEST, CHEST, 1}, {1.480f, 0, 0, 0.050f, 0.05f, CHEST, CHEST, 1}}, 18, new int[]{tr});
        if (look.skirt) {
            loft(new float[][]{{1.0f, 0, 0, 0.140f * w, 0.100f * w, PELVIS, PELVIS, 1}, {0.93f, 0, 0, 0.190f * w, 0.146f * w, PELVIS, PELVIS, 1},
                {0.80f, 0, 0, 0.246f * w, 0.218f * w, PELVIS, PELVIS, 1}, {0.775f, 0, 0, 0.255f * w, 0.228f * w, PELVIS, PELVIS, 1}, {0.79f, 0, 0, 0.18f * w, 0.14f * w, PELVIS, PELVIS, 1}},
                24, new int[]{bo, bo, tr, bo});
        }
        // Neck
        int sk = look.skin;
        loft(new float[][]{{1.42f, 0, 0.005f, 0.05f, 0.05f, CHEST, CHEST, 1}, {1.49f, 0, 0.002f, 0.047f, 0.048f, CHEST, HEAD, 0.5f}, {1.56f, 0, 0, 0.05f, 0.05f, HEAD, HEAD, 1}}, 12, new int[]{sk});
        head();
        arm(UARM, FARM, 0.205f * (0.5f + 0.5f * w));
        arm(UARM2, FARM2, -0.205f * (0.5f + 0.5f * w));
        leg(THIGH, SHIN, FOOT, 0.1f);
        leg(THIGH2, SHIN2, FOOT2, -0.1f);
        racket();
        count = n / STRIDE;
    }

    private void head() {
        int sk = look.skin, ha = look.hair;
        float cy = 1.665f;
        loft(new float[][]{
            {cy + 0.148f, 0, 0.006f, 0.002f, 0.002f, HEAD, HEAD, 1}, {cy + 0.138f, 0, 0.006f, 0.052f, 0.058f, HEAD, HEAD, 1}, {cy + 0.105f, 0, 0.006f, 0.092f, 0.103f, HEAD, HEAD, 1},
            {cy + 0.05f, 0, 0.004f, 0.114f, 0.126f, HEAD, HEAD, 1}, {cy, 0, 0, 0.117f, 0.126f, HEAD, HEAD, 1}, {cy - 0.05f, 0, -0.006f, 0.108f, 0.116f, HEAD, HEAD, 1},
            {cy - 0.095f, 0, -0.016f, 0.082f, 0.094f, HEAD, HEAD, 1}, {cy - 0.128f, 0, -0.026f, 0.045f, 0.058f, HEAD, HEAD, 1}, {cy - 0.138f, 0, -0.03f, 0.002f, 0.002f, HEAD, HEAD, 1}},
            18, new int[]{sk});
        for (int s = -1; s <= 1; s += 2) {
            color(sk);
            ball(s * 0.117f, cy - 0.01f, 0.008f, 0.018f, 0.032f, 0.022f, HEAD, 5, 8);
            color(0x2E2A2C);
            ball(s * 0.044f, cy - 0.004f, -0.121f, 0.0125f, 0.0175f, 0.008f, HEAD, 5, 8);
            color(shade(ha, 0.8f));
            ball(s * 0.045f, cy + 0.034f, -0.119f, 0.024f, 0.0055f, 0.009f, HEAD, 4, 8);
        }
        color(shade(sk, 0.93f));
        ball(0, cy - 0.028f, -0.125f, 0.014f, 0.019f, 0.017f, HEAD, 5, 8);
        color(shade(sk, 0.62f));
        ball(0, cy - 0.066f, -0.112f, 0.026f, 0.0055f, 0.008f, HEAD, 4, 8);
        if (look.style != Look.SHAVED) hair(cy, ha);
        if (look.style == Look.BAND || look.style == Look.TAIL) {
            loft(new float[][]{{cy + 0.080f, 0, 0.004f, 0.114f, 0.124f, HEAD, HEAD, 1}, {cy + 0.078f, 0, 0.004f, 0.137f, 0.149f, HEAD, HEAD, 1},
                {cy + 0.042f, 0, 0.004f, 0.139f, 0.151f, HEAD, HEAD, 1}, {cy + 0.040f, 0, 0.004f, 0.114f, 0.124f, HEAD, HEAD, 1}}, 24, new int[]{look.trim});
        }
        color(ha);
        if (look.style == Look.BUN) ball(0, cy + 0.12f, 0.115f, 0.062f, 0.060f, 0.060f, HEAD, 7, 12);
        if (look.style == Look.TAIL) {
            ball(0, cy + 0.06f, 0.145f, 0.040f, 0.042f, 0.046f, HEAD, 6, 10);
            ball(0, cy - 0.02f, 0.172f, 0.044f, 0.085f, 0.040f, HEAD, 7, 10);
            ball(0, cy - 0.11f, 0.172f, 0.030f, 0.080f, 0.028f, HEAD, 7, 10);
        }
        if (look.style == Look.CAP) {
            color(look.trim);
            loft(new float[][]{{cy + 0.056f, 0, -0.10f, 0.085f, 0.09f, HEAD, HEAD, 1}, {cy + 0.050f, 0, -0.125f, 0.092f, 0.105f, HEAD, HEAD, 1}, {cy + 0.042f, 0, -0.125f, 0.09f, 0.103f, HEAD, HEAD, 1},
                {cy + 0.042f, 0, -0.11f, 0.002f, 0.002f, HEAD, HEAD, 1}}, 18, new int[]{look.trim});
        }
    }

    private void hair(float cy, int c) {
        int rows = 11, sides = 24;
        boolean cap = look.style == Look.CAP, curly = look.style == Look.CURLY, bob = look.style == Look.BOB;
        float[][][] p = new float[rows + 1][sides + 1][];
        for (int i = 0; i <= rows; i++) {
            double a = Math.PI * 0.80 * i / rows;
            for (int j = 0; j <= sides; j++) {
                double t = 2 * Math.PI * (j % sides) / sides;
                float s = (float) Math.sin(a), y = (float) Math.cos(a);
                float px = (float) Math.cos(t) * s, pz = (float) Math.sin(t) * s;
                float front = -pz; // the face is towards -z
                float edge = front > 0 ? 0.36f + 0.10f * front : bob ? -0.95f : -0.52f;
                if (front > -0.35f && front <= 0.05f) edge = bob ? -0.8f : 0.02f;
                if (cap) edge = front > 0.3f ? 0.36f : 0.22f;
                float k = curly ? 1.32f + 0.10f * (float) Math.sin(j * 2.6 + i * 1.9) : cap ? 1.13f : 1.10f + (front > 0.2f && y > 0.5f ? 0.04f : 0);
                if (bob && y < 0.1f) k = 1.16f;
                if (y < edge) k = 0.86f;
                float hy = y < 0 && bob ? 0.150f : 0.143f;
                p[i][j] = new float[]{px * 0.117f * k, cy + y * hy * k, 0.004f + pz * 0.128f * k, px, y, pz};
            }
        }
        color(cap ? look.trim : c);
        for (int i = 0; i < rows; i++) for (int j = 0; j < sides; j++) {
            hv(p[i][j]); hv(p[i][j + 1]); hv(p[i + 1][j + 1]);
            hv(p[i][j]); hv(p[i + 1][j + 1]); hv(p[i + 1][j]);
        }
        if (cap) {
            color(c);
            ball(0, cy - 0.015f, 0.04f, 0.121f, 0.075f, 0.098f, HEAD, 6, 14);
        }
    }

    private void hv(float[] q) {
        put(q[0], q[1], q[2], q[3], q[4], q[5], HEAD, HEAD, 1);
    }

    /** Racket along +y from the hand at the origin; the string bed faces z. */
    private void racket() {
        color(0x3B3E46);
        loft(new float[][]{{-0.09f, 0, 0, 0.019f, 0.016f, RACKET, RACKET, 1}, {0.12f, 0, 0, 0.016f, 0.014f, RACKET, RACKET, 1}, {0.2f, 0, 0, 0.012f, 0.011f, RACKET, RACKET, 1}}, 8, new int[]{0x3B3E46});
        float cy = 0.475f, rx = 0.128f, ry = 0.165f;
        int seg = 26;
        for (int s = -1; s <= 1; s += 2) tube(0, 0.18f, s * 0.062f, cy - 0.142f, 0.009f, look.racket);
        for (int i = 0; i < seg; i++) {
            double a = 2 * Math.PI * i / seg, b = 2 * Math.PI * (i + 1) / seg;
            tube((float) Math.cos(a) * rx, cy + (float) Math.sin(a) * ry, (float) Math.cos(b) * rx, cy + (float) Math.sin(b) * ry, 0.0115f, a > 0.45 && a < Math.PI - 0.45 ? look.racketTip : look.racket);
        }
        for (int i = -4; i <= 4; i++) {
            float x = i * 0.026f, h = ry * (float) Math.sqrt(1 - x * x / (rx * rx));
            strip(x - 0.0022f, cy - h, x + 0.0022f, cy + h);
        }
        for (int i = -5; i <= 5; i++) {
            float y = i * 0.028f, h = rx * (float) Math.sqrt(1 - y * y / (ry * ry));
            strip(-h, cy + y - 0.0022f, h, cy + y + 0.0022f);
        }
    }

    private void strip(float x0, float y0, float x1, float y1) {
        color(look.strings);
        for (int s = -1; s <= 1; s += 2) {
            put(x0, y0, 0, 0, 0, s, RACKET, RACKET, 1); put(x1, y0, 0, 0, 0, s, RACKET, RACKET, 1); put(x1, y1, 0, 0, 0, s, RACKET, RACKET, 1);
            put(x0, y0, 0, 0, 0, s, RACKET, RACKET, 1); put(x1, y1, 0, 0, 0, s, RACKET, RACKET, 1); put(x0, y1, 0, 0, 0, s, RACKET, RACKET, 1);
        }
    }

    private void tube(float ax, float ay, float bx, float by, float r, int c) {
        color(c);
        float dx = bx - ax, dy = by - ay, l = (float) Math.sqrt(dx * dx + dy * dy);
        float px = -dy / l, py = dx / l;
        for (int i = 0; i < 6; i++) {
            double a = Math.PI * i / 3, b = Math.PI * (i + 1) / 3;
            float ca = (float) Math.cos(a), sa = (float) Math.sin(a), cb2 = (float) Math.cos(b), sb = (float) Math.sin(b);
            float[][] q = {{ax + px * ca * r, ay + py * ca * r, sa * r}, {bx + px * ca * r, by + py * ca * r, sa * r},
                {bx + px * cb2 * r, by + py * cb2 * r, sb * r}, {ax + px * cb2 * r, ay + py * cb2 * r, sb * r}};
            int[] o = {0, 1, 2, 0, 2, 3};
            for (int k : o) {
                boolean f = k < 2;
                put(q[k][0], q[k][1], q[k][2], px * (f ? ca : cb2), py * (f ? ca : cb2), f ? sa : sb, RACKET, RACKET, 1);
            }
        }
    }

    // ---- Pose --------------------------------------------------------------------------------------------------

    private float px, py, pz, cosY, sinY; // body frame: r = right of the racket side, f = forward

    /** Body-frame (racket side, up, forward) to world. */
    private void world(float r, float y, float f, float[] o) {
        float rr = r * hand;
        o[0] = x + rr * cosY - f * sinY;
        o[1] = y;
        o[2] = z - rr * sinY - f * cosY;
    }

    private static float ease(float t) {
        t = t < 0 ? 0 : t > 1 ? 1 : t;
        return t * t * (3 - 2 * t);
    }

    private static float mix(float a, float b, float t) {
        return a + (b - a) * t;
    }

    private final float[] t0 = new float[3], t1 = new float[3], t2 = new float[3], hip = new float[3], foot = new float[3];

    /**
     * Poses the character.
     * facing: angle about the vertical; 0 looks towards -z, PI towards +z.
     */
    public void pose(Athlete a, float facing, float dt, float time) {
        float vx = a == null ? 0 : a.vx, vz = a == null ? 0 : a.vz;
        if (a != null) {
            x = a.x;
            z = a.z;
        }
        float k = fresh ? 1 : 1 - (float) Math.exp(-dt * 14);
        float slow = fresh ? 1 : 1 - (float) Math.exp(-dt * 8);
        yaw = facing;
        cosY = (float) Math.cos(facing);
        sinY = (float) Math.sin(facing);
        float vr = (vx * cosY - vz * sinY) * hand, vf = -vx * sinY - vz * cosY;
        float sp = (float) Math.sqrt(vr * vr + vf * vf);
        speed += (sp - speed) * k;
        if (sp > 0.3f) {
            dirR += (vr / sp - dirR) * k;
            dirF += (vf / sp - dirF) * k;
        }
        float run = Math.min(1, speed / 3.2f);
        stride += dt * (2.6f + speed * 2.15f) * (speed > 0.25f ? 1 : 0);
        breathe += dt * 1.7f;

        boolean st = a != null && a.stroking;
        float u = st ? a.strokeT < 0 ? a.strokeT / (a.stroke == Athlete.SERVE ? 0.85f : Athlete.WIND) : a.strokeT / Athlete.FOLLOW : 2;
        int stroke = st ? a.stroke : -1;
        // Where the ball will be met, in the body frame.
        float cR = 0.72f, cY = 1.0f, cF = 0.4f;
        if (st) {
            float dx = a.hitX - x, dz = a.hitZ - z;
            cR = (dx * cosY - dz * sinY) * hand;
            cF = -dx * sinY - dz * cosY;
            cY = a.hitY;
            if (u > 0) {
                cR = Math.max(-1.7f, Math.min(1.7f, cR));
                cF = Math.max(-0.4f, Math.min(0.8f, cF));
            }
        }
        boolean back = stroke == Athlete.BACKHAND || stroke == Athlete.BACK_VOLLEY;
        boolean volley = stroke == Athlete.FORE_VOLLEY || stroke == Athlete.BACK_VOLLEY;
        boolean over = stroke == Athlete.SMASH || stroke == Athlete.SERVE;
        float near = st ? (u < 0 ? ease(1 + u) : 1 - ease(u * 1.15f)) : 0; // how fully the stroke owns the body

        // Body: bend, lean and turn.
        splitT += dt;
        moodNow += (mood - moodNow) * slow * 0.5f;
        calmNow += (calm - calmNow) * slow * 0.6f;
        float rest = a == null || st ? 0 : calmNow * (1 - run);
        float land = splitT < 0.42f && !st ? bump(splitT, 0.27f, 0.15f) : 0;
        float wantCrouch = a == null ? 0 : mix(0.075f, 0.015f, rest) + 0.035f * run + 0.07f * land;
        if (st && !over) wantCrouch += near * Math.max(0, Math.min(0.30f, (0.95f - cY) * 0.55f));
        if (stroke == Athlete.SERVE && u < 0) wantCrouch = 0.02f + 0.13f * bump(1 + u, 0.72f, 0.28f);
        crouch += (wantCrouch - crouch) * k;
        float hop = 0;
        if (over && u > -0.22f && u < 0.30f) hop = 0.13f * bump(u, 0.02f, 0.27f);
        if (splitT < 0.24f && !st && a != null) hop = 0.075f * bump(splitT, 0.12f, 0.12f) * (1 - run * 0.6f);
        float tw = 0;
        if (st) {
            float wind = back ? -1.15f : volley ? 0.45f : over ? 1.05f : 1.0f;
            if (back && volley) wind = -0.55f;
            float hit = back ? -0.45f : 0.12f, end = back ? 0.35f : volley ? 0.0f : -0.65f;
            tw = u < -0.5f ? wind * ease((1 + u) * 2) : u < 0 ? mix(wind, hit, accel(1 + u * 2)) : mix(hit, end, ease(u * 2.6f)) * (1 - ease((u - 0.5f) * 2));
        }
        twist += (tw - twist) * (fresh ? 1 : 1 - (float) Math.exp(-dt * 30));
        float reachShift = st && !over ? Math.signum(cR) * Math.max(0, Math.abs(cR) - 0.85f) * 0.55f * near : 0;
        lean += ((st ? -reachShift * 0.55f : -dirR * run * 0.10f) - lean) * k;
        float sway = a == null ? 0.012f * (float) Math.sin(breathe * 0.5f) : (1 - run) * (st ? 0 : 1) * mix(0.030f * (float) Math.sin(breathe * 1.7f), 0.015f * (float) Math.sin(breathe * 0.5f), rest);
        float bob = run * 0.028f * (float) Math.abs(Math.sin(stride)) + (a == null ? 0 : (1 - run) * (1 - rest) * 0.012f * (float) Math.sin(breathe * 3.4f));
        world(reachShift + sway, 0.93f - crouch + bob + hop, 0, t0);
        px = t0[0]; py = t0[1]; pz = t0[2];

        // Pelvis and chest orientation: turn (about y), pitch forward and roll.
        float hipTurn = facing - twist * 0.45f * hand - dirR * hand * run * 0.45f * (st ? 0.3f : 1) - (st ? 0 : run * 0.13f * (float) Math.sin(stride));
        float chestTurn = facing - twist * hand - dirR * hand * run * 0.22f * (st ? 0 : 1) + (st ? 0 : run * 0.20f * (float) Math.sin(stride));
        float pitch = a == null ? 0.02f : mix(0.17f, 0.03f, rest) + 0.16f * run * dirF + crouch * 0.6f;
        if (stroke == Athlete.SERVE || stroke == Athlete.SMASH) pitch = u < 0 ? mix(0.05f, -0.24f, bump(1 + u, 0.62f, 0.4f)) : 0.42f * (1 - ease(u * 1.1f)) * ease(u * 6);
        basis(PELVIS, hipTurn, pitch * 0.4f, lean * hand * 0.5f);
        place(PELVIS, px, py + 0.02f, pz);
        attach(PELVIS, 0, JOINT[CHEST][1] - JOINT[PELVIS][1], 0, t0);
        float roll = lean * hand;
        if (stroke == Athlete.SERVE) roll += hand * 0.28f * bump(u < 0 ? 1 + u : 1 - u * 2, 0.95f, 0.5f);
        basis(CHEST, chestTurn, pitch, roll);
        place(CHEST, t0[0], t0[1], t0[2]);

        // Head follows the ball.
        attach(CHEST, 0, JOINT[HEAD][1] - JOINT[CHEST][1], -0.004f, t0);
        float want = (float) Math.atan2(-(lookX - t0[0]), -(lookZ - t0[2]));
        float d = wrap(want - facing);
        d = Math.max(-1.0f, Math.min(1.0f, d));
        headYaw += (d - headYaw) * slow;
        float dist = (float) Math.sqrt((lookX - t0[0]) * (lookX - t0[0]) + (lookZ - t0[2]) * (lookZ - t0[2])) + 0.3f;
        float hp = -(float) Math.atan2(lookY - t0[1] - 0.15f, dist);
        basis(HEAD, facing + headYaw, Math.max(-0.7f, Math.min(0.4f, hp)) + 0.30f * rest * Math.max(0, -moodNow), 0);
        place(HEAD, t0[0], t0[1], t0[2]);

        legs(run, st, near, stroke, u, hop, back, a == null);
        arms(st, u, stroke, back, volley, over, cR, cY, cF, run, k, a == null, a, rest);
        fresh = false;
    }

    private static float bump(float t, float at, float width) {
        float q = Math.abs(t - at) / width;
        return q >= 1 ? 0 : 1 - ease(q);
    }

    private static float accel(float t) {
        t = t < 0 ? 0 : t > 1 ? 1 : t;
        return t * t * t * 0.6f + t * 0.4f;
    }

    private static float wrap(float a) {
        while (a > Math.PI) a -= 6.2831853f;
        while (a < -Math.PI) a += 6.2831853f;
        return a;
    }

    private void legs(float run, boolean st, float near, int stroke, float u, float hop, boolean back, boolean idle) {
        for (int i = 0; i < 2; i++) {
            float s = i == 0 ? 1 : -1; // racket side first
            float ph = stride + (i == 0 ? 0 : 3.1415927f);
            float amp = 0.43f * run, lift = Math.max(0, (float) Math.sin(ph)) * 0.25f * run;
            float along = (float) Math.cos(ph) * amp;
            float wide = idle ? 0.115f : mix(0.25f, 0.13f, run * Math.abs(dirF)) + crouch * 0.25f;
            float r = s * wide + dirR * along, f = dirF * along + (idle ? 0 : 0.02f * s);
            if (st) {
                // Step across towards the ball, sideways on.
                float stance = near * (1 - run * 0.5f);
                float fr = back ? s : -s; // the front foot is the one away from the hitting side
                f = mix(f, stroke == Athlete.SERVE ? -s * 0.24f : fr * 0.24f, stance);
                r = mix(r, s * 0.17f + (stroke == Athlete.SERVE ? 0 : (back ? -0.08f : 0.08f)), stance);
                if (stroke == Athlete.SERVE && u > 0 && s > 0) f = mix(f, 0.45f, bump(u, 0.3f, 0.4f));
            }
            world(r, 0.08f + lift + hop * (s > 0 ? 1.3f : 0.9f), f, foot);
            int t = i == 0 ? THIGH : THIGH2, sh = i == 0 ? SHIN : SHIN2, ft = i == 0 ? FOOT : FOOT2;
            attach(PELVIS, s * hand * 0.1f, JOINT[THIGH][1] - JOINT[PELVIS][1], 0, hip);
            // Knees bend forwards and slightly out.
            world(s * 0.25f, 0, 1f, t2);
            limb(t, sh, hip, foot, TH, SH, t2[0] - x, 0, t2[2] - z, t1);
            float toe = Math.max(0, -(float) Math.sin(ph)) * 0.0f + lift * 1.8f + (hop > 0 ? hop * 3 : 0);
            basis(ft, yaw - s * hand * 0.22f - dirR * hand * run * 0.5f, toe, 0);
            place(ft, t1[0], t1[1], t1[2]);
        }
    }

    private void arms(boolean st, float u, int stroke, boolean back, boolean volley, boolean over, float cR, float cY, float cF,
                      float run, float k, boolean idle, Athlete a, float rest) {
        // Resting positions: racket held in front, other hand supporting it.
        float swing = 0.19f * run * (float) Math.sin(stride);
        float r = 0.27f + 0.03f * run, y = 1.00f - crouch * 0.6f + 0.02f * (float) Math.sin(breathe * 1.7f), f = 0.33f + swing - 0.08f * run;
        float dr = 0.62f, dy = 0.50f, df = 0.50f;
        float lr = -0.19f, ly = 1.08f - crouch * 0.6f + 0.05f * run, lf = 0.34f - swing * 1.3f - 0.08f * run;
        if (rest > 0) {
            // Between points the racket hangs loosely; a point won earns a small raised hand.
            float up = rest * Math.max(0, moodNow);
            r = mix(r, 0.33f, rest); y = mix(y, 0.84f, rest); f = mix(f, 0.12f, rest);
            dr = mix(dr, 0.22f, rest); dy = mix(dy, -0.62f, rest); df = mix(df, 0.62f, rest);
            lr = mix(lr, -0.31f, rest); ly = mix(ly, 0.86f, rest); lf = mix(lf, 0.06f, rest);
            lr = mix(lr, -0.27f, up); ly = mix(ly, 1.38f + 0.05f * (float) Math.sin(breathe * 5), up); lf = mix(lf, 0.27f, up);
        }
        if (idle) {
            r = 0.24f; y = 1.17f + 0.008f * (float) Math.sin(breathe); f = 0.23f; dr = 0.34f; dy = 0.86f; df = -0.36f;
            lr = -0.225f; ly = 1.00f; lf = 0.02f;
            if (mood > 0) {
                float m = ease(mood);
                lr = mix(lr, -0.34f, m); ly = mix(ly, 1.62f + 0.03f * (float) Math.sin(breathe * 3), m); lf = mix(lf, 0.20f, m);
            }
        }
        float sharp = k;
        if (st) {
            sharp = fresh ? 1 : 1;
            float w = u < 0 ? ease((1 + u) * 2.2f) : 1 - ease((u - 0.55f) / 0.45f);
            float hr0, hy, hf, qr, qy, qf;
            if (over) {
                boolean serve = stroke == Athlete.SERVE;
                float t = 1 + u; // 0 at start, 1 at contact
                if (u < 0) {
                    // Take-back, racket drop, then up to the ball.
                    float a1 = ease(t / 0.5f), a2 = ease((t - 0.52f) / 0.26f), a3 = accel((t - 0.76f) / 0.24f);
                    hr0 = mix(mix(0.42f, 0.42f, a1), mix(0.34f, 0.20f, a3), a2);
                    hy = mix(mix(0.85f, 1.52f, a1), mix(1.55f, 2.02f, a3), a2);
                    hf = mix(mix(0.1f, -0.28f, a1), mix(-0.30f, 0.20f, a3), a2);
                    qr = mix(mix(0.2f, 0.10f, a1), mix(-0.15f, 0.05f, a3), a2);
                    qy = mix(mix(-0.4f, 0.98f, a1), mix(-0.75f, 1f, a3), a2);
                    qf = mix(mix(-0.5f, -0.2f, a1), mix(-0.65f, 0.12f, a3), a2);
                } else {
                    float e = ease(u * 2.4f);
                    hr0 = mix(0.20f, -0.38f, e); hy = mix(2.02f, 0.86f, e); hf = mix(0.20f, 0.36f, e) + 0.22f * bump(e, 0.5f, 0.5f);
                    qr = mix(0.05f, -0.55f, e); qy = mix(1f, -0.7f, e); qf = mix(0.12f, 0.1f, e) + 0.9f * bump(e, 0.5f, 0.5f);
                }
                if (u < 0) {
                    float up = serve ? ease((t - 0.12f) / 0.3f) : ease(t / 0.4f), down = ease((t - 0.70f) / 0.28f);
                    lr = mix(mix(-0.10f, -0.14f, up), -0.10f, down);
                    ly = mix(mix(0.98f, 2.02f, up), 1.15f, down);
                    lf = mix(mix(0.34f, 0.28f, up), 0.18f, down);
                } else {
                    lr = -0.14f; ly = 1.08f; lf = 0.20f;
                }
                if (!serve) w = u < 0 ? 1 : w;
            } else {
                float sg = back ? -1 : 1;
                float side = Math.max(0.35f, Math.abs(cR));
                // Hand position that puts the middle of the strings on the ball.
                float ang = Math.max(-0.75f, Math.min(0.85f, (cY - 1.02f) * 0.9f));
                float tr = sg * (float) Math.cos(ang), ty = (float) Math.sin(ang), tf = 0.10f;
                float mR = sg * side - tr * GRIP * 0.95f, mY = cY - ty * GRIP * 0.95f, mF = cF - tf * GRIP;
                float bR = sg * (volley ? 0.42f : back ? 0.40f : 0.62f), bY = volley ? 1.28f : 1.22f + 0.1f * (cY - 1), bF = volley ? 0.18f : -0.34f;
                float bqr = sg * (volley ? 0.45f : 0.42f), bqy = volley ? 0.85f : 0.80f, bqf = volley ? 0.15f : -0.42f;
                if (u < -0.42f) {
                    hr0 = bR; hy = bY; hf = bF; qr = bqr; qy = bqy; qf = bqf;
                } else if (u < 0) {
                    float e = accel((u + 0.42f) / 0.42f);
                    float dip = volley ? 0 : -0.24f * bump(e, 0.45f, 0.5f);
                    hr0 = mix(bR, mR, e); hy = mix(bY, mY, e) + dip; hf = mix(bF, mF, e);
                    qr = mix(bqr, tr, e); qy = mix(bqy, ty, e) + dip * 1.6f; qf = mix(bqf, tf, e) - 0.5f * bump(e, 0.5f, 0.5f);
                } else {
                    float e = ease(u * (volley ? 2.2f : 2.7f));
                    float eR = volley ? mR * 0.85f : -sg * (back ? 0.42f : 0.26f), eY = volley ? mY - 0.10f : back ? 1.45f : 1.48f, eF = volley ? mF + 0.22f : back ? 0.20f : 0.24f;
                    hr0 = mix(mR, eR, e); hy = mix(mY, eY, e); hf = mix(mF, eF, e) + (volley ? 0 : 0.32f * bump(e, 0.45f, 0.5f));
                    qr = mix(tr, volley ? tr : -sg * 0.55f, e); qy = mix(ty, volley ? ty + 0.2f : 0.55f, e); qf = mix(tf, volley ? 0.35f : -0.6f, e) + (volley ? 0 : 1.2f * bump(e, 0.5f, 0.5f));
                }
                if (back && !volley) {
                    lr = -0.05f; ly = 1.10f; lf = 0.36f;
                } else {
                    float e = u < 0 ? ease((u + 0.5f) * 2) : 1;
                    lr = mix(back ? 0.1f : 0.10f, -0.32f, e); ly = mix(1.28f, 1.18f, e); lf = mix(0.46f, 0.16f, e);
                }
            }
            r = mix(r, hr0, w); y = mix(y, hy, w); f = mix(f, hf, w);
            dr = mix(dr, qr, w); dy = mix(dy, qy, w); df = mix(df, qf, w);
        }
        float body = (px - x) * cosY - (pz - z) * sinY;
        // Keep targets relative to the body when it leans out to reach.
        world(r + (st && !over ? 0 : body * hand), y, f, t0);
        world(lr + body * hand, ly, lf, t1);
        float q = st ? 1 - (float) Math.pow(1 - k, 3.2) : k;
        if (fresh) q = 1;
        // Near contact, follow the target exactly so the racket is where the ball is.
        if (st && Math.abs(u) < 0.12f) q = Math.max(q, 0.85f);
        for (int i = 0; i < 3; i++) {
            float base = i == 0 ? x : i == 2 ? z : 0;
            hr[i] += (t0[i] - base - hr[i]) * q;
            hl[i] += (t1[i] - base - hl[i]) * Math.max(q * 0.8f, k);
        }
        float rx = dr * hand * cosY - df * sinY, rz = -dr * hand * sinY - df * cosY;
        rd[0] += (rx - rd[0]) * q;
        rd[1] += (dy - rd[1]) * q;
        rd[2] += (rz - rd[2]) * q;

        t2[0] = hr[0] + x; t2[1] = hr[1]; t2[2] = hr[2] + z;
        attach(CHEST, hand * 0.205f, JOINT[UARM][1] - JOINT[CHEST][1], 0, hip);
        // Elbows point down, out and a little back.
        world(0.8f, 0, -0.5f, foot);
        limb(UARM, FARM, hip, t2, UP, LOW, foot[0] - x, -0.9f, foot[2] - z, t1);
        float gx = t1[0], gy = t1[1], gz = t1[2];
        float ax = rd[0], ay = rd[1], az = rd[2];
        if (st && Math.abs(u) < 0.10f && a != null) {
            // Aim the strings exactly at the contact point.
            float w = 1 - Math.abs(u) / 0.10f;
            float l = (float) Math.sqrt(ax * ax + ay * ay + az * az) + 1e-4f;
            float bx = a.hitX - gx, by = a.hitY - gy, bz = a.hitZ - gz, m = (float) Math.sqrt(bx * bx + by * by + bz * bz) + 1e-4f;
            ax = mix(ax / l, bx / m, w); ay = mix(ay / l, by / m, w); az = mix(az / l, bz / m, w);
        }
        racketBone(gx, gy, gz, ax, ay, az, over && u < 0 && u > -0.3f);

        t2[0] = hl[0] + x; t2[1] = hl[1]; t2[2] = hl[2] + z;
        if (st && back && !volley) {
            // The second hand sits on the grip just above the first, wherever the arm really got to.
            float w = u < 0 ? ease((1 + u) * 2.5f) : 1 - ease((u - 0.6f) / 0.4f);
            int o = RACKET * 12;
            t2[0] = mix(t2[0], gx + bones[o + 1] * 0.10f, w);
            t2[1] = mix(t2[1], gy + bones[o + 5] * 0.10f, w);
            t2[2] = mix(t2[2], gz + bones[o + 9] * 0.10f, w);
        }
        attach(CHEST, -hand * 0.205f, JOINT[UARM][1] - JOINT[CHEST][1], 0, hip);
        world(idle ? -1.4f : -0.8f, 0, idle ? -0.2f : -0.5f, foot);
        limb(UARM2, FARM2, hip, t2, UP, LOW, foot[0] - x, -0.9f, foot[2] - z, t1);
    }

    private void racketBone(float gx, float gy, float gz, float ax, float ay, float az, boolean unused) {
        float l = (float) Math.sqrt(ax * ax + ay * ay + az * az) + 1e-5f;
        ax /= l; ay /= l; az /= l;
        // Strings face the net as far as the racket's direction allows.
        float fx = -sinY, fy = 0.05f, fz = -cosY;
        float d = fx * ax + fy * ay + fz * az;
        if (Math.abs(d) > 0.94f) { fx = 0; fy = 1; fz = 0; d = ay; }
        fx -= ax * d; fy -= ay * d; fz -= az * d;
        l = (float) Math.sqrt(fx * fx + fy * fy + fz * fz) + 1e-5f;
        fx /= l; fy /= l; fz /= l;
        float sx = ay * fz - az * fy, sy = az * fx - ax * fz, sz = ax * fy - ay * fx;
        int o = RACKET * 12;
        bones[o] = sx; bones[o + 1] = ax; bones[o + 2] = fx; bones[o + 3] = gx;
        bones[o + 4] = sy; bones[o + 5] = ay; bones[o + 6] = fy; bones[o + 7] = gy;
        bones[o + 8] = sz; bones[o + 9] = az; bones[o + 10] = fz; bones[o + 11] = gz;
    }

    /** Centre of the strings in the world. */
    public void sweetSpot(float[] o) {
        int b = RACKET * 12;
        for (int i = 0; i < 3; i++) o[i] = bones[b + i * 4 + 1] * 0.475f + bones[b + i * 4 + 3];
    }

    /** Rotation: turn about y, then pitch forward, then roll. Mirroring for left-handers happens in the mesh x. */
    private void basis(int b, float turn, float pitch, float roll) {
        float c = (float) Math.cos(turn), s = (float) Math.sin(turn), cp = (float) Math.cos(pitch), sp = (float) Math.sin(pitch);
        float cr = (float) Math.cos(roll), sr = (float) Math.sin(roll);
        // Forward is -z; a positive pitch tips the top forwards.
        float ux = -s * sp, uy = cp, uz = -c * sp;           // up
        float bx = s * cp, by = sp, bz = c * cp;             // back (+z axis)
        float rx = c, ry = 0, rz = -s;                       // right
        float ax = rx * cr + ux * sr, ay = ry * cr + uy * sr, az = rz * cr + uz * sr;
        float qx = ux * cr - rx * sr, qy = uy * cr - ry * sr, qz = uz * cr - rz * sr;
        int o = b * 12;
        float m = hand;
        bones[o] = ax * m; bones[o + 1] = qx; bones[o + 2] = bx;
        bones[o + 4] = ay * m; bones[o + 5] = qy; bones[o + 6] = by;
        bones[o + 8] = az * m; bones[o + 9] = qz; bones[o + 10] = bz;
    }

    /** Moves bone b so that its rest joint lands on the given point. */
    private void place(int b, float wx, float wy, float wz) {
        int o = b * 12;
        float[] j = JOINT[b];
        bones[o + 3] = wx - bones[o] * j[0] - bones[o + 1] * j[1] - bones[o + 2] * j[2];
        bones[o + 7] = wy - bones[o + 4] * j[0] - bones[o + 5] * j[1] - bones[o + 6] * j[2];
        bones[o + 11] = wz - bones[o + 8] * j[0] - bones[o + 9] * j[1] - bones[o + 10] * j[2];
    }

    /** World position of a point given relative to bone b's joint, with x already mirrored for the hand. */
    private void attach(int b, float lx, float ly, float lz, float[] out) {
        int o = b * 12;
        float[] j = JOINT[b];
        float ax = lx * hand + j[0], ay = ly + j[1], az = lz + j[2];
        for (int i = 0; i < 3; i++) out[i] = bones[o + i * 4] * ax + bones[o + i * 4 + 1] * ay + bones[o + i * 4 + 2] * az + bones[o + i * 4 + 3];
    }

    /** Two-bone reach from root to target, bending towards the pole. end receives where the limb really got to. */
    private void limb(int a, int b, float[] root, float[] target, float l1, float l2, float polX, float polY, float polZ, float[] end) {
        float dx = target[0] - root[0], dy = target[1] - root[1], dz = target[2] - root[2];
        float d = (float) Math.sqrt(dx * dx + dy * dy + dz * dz) + 1e-5f;
        dx /= d; dy /= d; dz /= d;
        d = Math.max(0.12f, Math.min((l1 + l2) * 0.998f, d));
        float c = (l1 * l1 + d * d - l2 * l2) / (2 * l1 * d);
        float s = (float) Math.sqrt(Math.max(0, 1 - c * c));
        float k = polX * dx + polY * dy + polZ * dz;
        float qx = polX - dx * k, qy = polY - dy * k, qz = polZ - dz * k;
        float l = (float) Math.sqrt(qx * qx + qy * qy + qz * qz) + 1e-5f;
        qx /= l; qy /= l; qz /= l;
        float mx = root[0] + (dx * c + qx * s) * l1, my = root[1] + (dy * c + qy * s) * l1, mz = root[2] + (dz * c + qz * s) * l1;
        end[0] = root[0] + dx * d; end[1] = root[1] + dy * d; end[2] = root[2] + dz * d;
        segment(a, root[0], root[1], root[2], mx, my, mz, qx, qy, qz, a >= THIGH);
        segment(b, mx, my, mz, end[0], end[1], end[2], qx, qy, qz, a >= THIGH);
    }

    /** Points a bone's rest direction (-y) from one joint to the next; the bend direction fixes the roll. */
    private void segment(int b, float ax, float ay, float az, float ex, float ey, float ez, float qx, float qy, float qz, boolean leg) {
        float ux = ax - ex, uy = ay - ey, uz = az - ez;
        float l = (float) Math.sqrt(ux * ux + uy * uy + uz * uz) + 1e-6f;
        ux /= l; uy /= l; uz /= l;
        // Knees bend towards the front (-z), elbows towards the back (+z).
        float s = leg ? -1 : 1;
        float bx = qx * s, by = qy * s, bz = qz * s;
        float k = bx * ux + by * uy + bz * uz;
        bx -= ux * k; by -= uy * k; bz -= uz * k;
        l = (float) Math.sqrt(bx * bx + by * by + bz * bz) + 1e-6f;
        bx /= l; by /= l; bz /= l;
        float rx = uy * bz - uz * by, ry = uz * bx - ux * bz, rz = ux * by - uy * bx;
        int o = b * 12;
        bones[o] = rx * hand; bones[o + 1] = ux; bones[o + 2] = bx;
        bones[o + 4] = ry * hand; bones[o + 5] = uy; bones[o + 6] = by;
        bones[o + 8] = rz * hand; bones[o + 9] = uz; bones[o + 10] = bz;
        place(b, ax, ay, az);
    }

    // ---- Drawing -----------------------------------------------------------------------------------------------

    public int vbo(Gl gl) {
        if (buffer < 0) buffer = gl.buffer(v, n, false);
        return buffer;
    }

    public int count() {
        return count;
    }

    public void lost() {
        buffer = -1;
    }

    public void free(Gl gl) {
        if (buffer >= 0) gl.delete(buffer);
        buffer = -1;
    }
}
