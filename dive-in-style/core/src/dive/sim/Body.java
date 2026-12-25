package dive.sim;

/** A body of jointed limbs with weights. Knows where every joint is, where its middle is and how hard it is to turn. */
public final class Body {
    /** What a pose is made of, in radians. Limbs count forward and up from hanging; 0 is the near side, 1 the far. */
    public static final int BEND = 0, NECK = 1, CHEST = 2, ARM0 = 3, ARM1 = 4, ELBOW0 = 5, ELBOW1 = 6, OUT0 = 7, OUT1 = 8, HIP0 = 9, HIP1 = 10,
        KNEE0 = 11, KNEE1 = 12, POINT0 = 13, POINT1 = 14, LEAN = 15, N = 16;

    //                                               bend  neck  chest arm0  arm1  elb0  elb1  out0  out1  hip0  hip1  kne0  kne1  pt0   pt1   lean
    public static final float[] STAND =             {0.02f, 0.02f, 0.45f, 0.10f, -0.12f, 0.30f, 0.34f, 0.14f, 0.12f, 0.12f, -0.12f, 0.10f, 0.08f, 0, 0, 0};
    public static final float[] CROUCH =            {0.75f, -0.45f, 0.35f, -1.05f, -0.85f, 0.35f, 0.30f, 0.1f, 0.1f, 1.45f, 1.30f, 1.75f, 1.60f, 0, 0, 0.30f};
    public static final float[] LEAP =              {-0.12f, -0.22f, 0.35f, 2.75f, 2.95f, 0.12f, 0.10f, 0.08f, 0.08f, -0.10f, 0.10f, 0.05f, 0.18f, 0.85f, 0.95f, 0};
    /** Open in the air: arms wide as wings. */
    public static final float[] WINGS =             {-0.16f, -0.24f, 0.45f, 2.35f, 2.65f, 0.14f, 0.12f, 0.25f, 0.25f, -0.12f, -0.05f, 0.04f, 0.04f, 0.95f, 0.95f, 0};
    public static final float[] TUCK =              {1.10f, 0.50f, 0.15f, 0.50f, 0.62f, 1.55f, 1.40f, 0.10f, 0.10f, 2.28f, 2.18f, 2.50f, 2.40f, 0.75f, 0.70f, 0};
    /** For entering with the hands first, and with the feet first. */
    public static final float[] HANDS =             {-0.04f, 0.06f, 0.12f, 3.10f, 3.18f, 0.02f, 0.02f, -0.12f, -0.12f, -0.02f, 0.02f, 0.02f, 0.02f, 1, 1, 0};
    public static final float[] FEET =              {-0.03f, -0.03f, 0.10f, 0.04f, -0.06f, 0.02f, 0.02f, 0.02f, 0.02f, 0.02f, -0.02f, 0.02f, 0.02f, 1, 1, 0};
    /** On the hands, ready to tip over. */
    public static final float[] HANDSTAND =         {-0.16f, -0.55f, 0.15f, 3.05f, 3.20f, 0.03f, 0.03f, 0.02f, 0.02f, -0.06f, 0.06f, 0.05f, 0.05f, 0.95f, 0.95f, 0};
    public static final float[] HANDSTAND_LOW =     {0.10f, -0.75f, 0.15f, 2.65f, 2.75f, 0.85f, 0.85f, 0.02f, 0.02f, 0.25f, 0.45f, 0.35f, 0.75f, 0.8f, 0.8f, 0};
    /** A dive gone wrong. */
    public static final float[] FLOP =              {-0.25f, -0.45f, 0.75f, 2.00f, 1.20f, 0.45f, 0.85f, 0.8f, 0.8f, -0.25f, 0.55f, 0.55f, 0.95f, 0.3f, 0.2f, 0};
    public static final float[] CHEER =             {-0.10f, -0.18f, 0.60f, 2.65f, 2.35f, 0.30f, 0.45f, 0.25f, 0.25f, 0.05f, -0.10f, 0.05f, 0.05f, 0, 0, 0};
    public static final float[] WAVE =              {0.02f, 0.05f, 0.55f, 2.75f, 0.30f, 0.55f, 0.50f, 0.2f, 0.2f, 0.08f, 0.00f, 0.08f, 0.05f, 0, 0, 0};
    public static final float[] SAD =               {0.35f, 0.55f, 0.35f, 0.15f, 0.05f, 0.15f, 0.12f, 0.05f, 0.05f, 0.15f, 0.00f, 0.25f, 0.12f, 0, 0, 0};
    /** Hand to the brow, looking down at the water. */
    public static final float[] LOOK_ =             {0.32f, 0.25f, 0.40f, 1.75f, -0.10f, 2.20f, 0.75f, 0.2f, 0.2f, 0.32f, 0.02f, 0.18f, 0.06f, 0, 0, 0};
    /** Treading water. */
    public static final float[] SWIM =              {0.05f, -0.05f, 0.75f, 1.25f, 1.05f, 0.40f, 0.60f, 0.8f, 0.8f, 0.55f, 0.15f, 0.75f, 0.55f, 0.5f, 0.5f, 0};
    public static final float[] SIT =               {0.18f, -0.10f, 0.50f, 0.55f, -0.45f, 0.80f, 0.10f, 0.2f, 0.2f, 1.50f, 1.38f, 1.45f, 1.20f, 0.2f, 0.2f, 0};

    public final float[] now = STAND.clone();
    private final float[] pace = new float[N];

    /** Joints: x forward, y up, z towards who looks. */
    public static final int PELVIS = 0, WAIST = 1, NECKB = 2, HEAD = 3, SHO0 = 4, SHO1 = 5, ELB0 = 6, ELB1 = 7, WRI0 = 8, WRI1 = 9, FIN0 = 10, FIN1 = 11,
        HIPJ0 = 12, HIPJ1 = 13, KNE0 = 14, KNE1 = 15, ANK0 = 16, ANK1 = 17, TOE0 = 18, TOE1 = 19, J = 20;
    public final float[] x = new float[J], y = new float[J], z = new float[J];
    /** Which way the head, the chest and the feet point. */
    public float headTurn, chestTurn;
    /** The middle of the weight, and how hard it is to turn about it, for a body of weight 1. */
    public float cx, cy, inertia;

    public static final float UPPER = 0.31f, FORE = 0.28f, HAND = 0.17f, THIGH = 0.45f, SHIN = 0.45f, FOOT = 0.19f, SOLE = 0.062f;

    public Body() { joints(); }

    /** Moves towards a pose like muscle does: quickly, a little past it, arms after the trunk. `speed` is roughly 1 / seconds. */
    public void go(float[] to, float speed, float dt) { go(to, to, 0, speed, dt); }

    public void go(float[] a, float[] b, float mix, float speed, float dt) {
        for (float left = dt; left > 1e-5f; left -= 1 / 120f) {
            float t = Math.min(left, 1 / 120f);
            for (int i = 0; i < N; i++) {
                float to = a[i] + (b[i] - a[i]) * mix;
                float w = speed * (i == ELBOW0 || i == ELBOW1 || i == POINT0 || i == POINT1 ? 1.15f : i == ARM1 || i == HIP1 || i == KNEE1 ? 0.90f : 1);
                // Damped a little under the critical amount, for life.
                pace[i] += ((to - now[i]) * w * w - 1.72f * w * pace[i]) * t;
                now[i] += pace[i] * t;
            }
        }
        // Knees and elbows only bend one way.
        for (int i = ELBOW0; i <= ELBOW1; i++) if (now[i] < 0) { now[i] = 0; pace[i] = Math.max(0, pace[i]); }
        for (int i = KNEE0; i <= KNEE1; i++) if (now[i] < 0) { now[i] = 0; pace[i] = Math.max(0, pace[i]); }
        joints();
    }

    public void set(float[] pose) {
        for (int i = 0; i < N; i++) {
            now[i] = pose[i];
            pace[i] = 0;
        }
        joints();
    }

    public void copy(Body b) {
        System.arraycopy(b.now, 0, now, 0, N);
        System.arraycopy(b.pace, 0, pace, 0, N);
        joints();
    }

    private static float sin(float a) { return (float) Math.sin(a); }
    private static float cos(float a) { return (float) Math.cos(a); }

    private void out(int from, int to, float turn, float side, float len) {
        x[to] = x[from] + sin(turn) * cos(side) * len;
        y[to] = y[from] - cos(turn) * cos(side) * len;
        z[to] = z[from] + sin(side) * len;
    }

    public void joints() {
        float[] p = now;
        float low = p[BEND] * 0.30f, b = p[BEND], k = p[CHEST];
        x[PELVIS] = y[PELVIS] = z[PELVIS] = 0;
        x[WAIST] = sin(low) * 0.20f;
        y[WAIST] = cos(low) * 0.20f;
        x[NECKB] = x[WAIST] + sin(b) * 0.34f;
        y[NECKB] = y[WAIST] + cos(b) * 0.34f;
        z[WAIST] = z[NECKB] = z[HEAD] = 0;
        chestTurn = b;
        headTurn = b * 0.75f + p[NECK];
        float nk = b * 0.85f + p[NECK] * 0.6f;
        x[HEAD] = x[NECKB] + sin(nk) * 0.195f + cos(nk) * 0.02f;
        y[HEAD] = y[NECKB] + cos(nk) * 0.195f - sin(nk) * 0.02f;
        for (int s = 0; s < 2; s++) {
            float side = s == 0 ? 1 : -1, wide = 0.165f;
            float raised = Math.max(0, Math.min(1, (p[ARM0 + s] - 1.6f) / 1.4f));
            // A raised arm lifts its shoulder.
            float down = 0.075f - 0.055f * raised;
            wide -= 0.03f * raised;
            // The near shoulder swings back as the chest opens towards us.
            x[SHO0 + s] = x[NECKB] - sin(b) * down - cos(b) * side * wide * sin(k);
            y[SHO0 + s] = y[NECKB] - cos(b) * down + sin(b) * side * wide * sin(k);
            z[SHO0 + s] = side * wide * cos(k);
            float a = p[ARM0 + s] - b, o = p[OUT0 + s] * side;
            out(SHO0 + s, ELB0 + s, a, o, UPPER);
            out(ELB0 + s, WRI0 + s, a + p[ELBOW0 + s], o * 0.6f, FORE);
            out(WRI0 + s, FIN0 + s, a + p[ELBOW0 + s] * 1.06f, o * 0.5f, HAND);
            x[HIPJ0 + s] = -side * 0.03f * sin(k);
            y[HIPJ0 + s] = 0;
            z[HIPJ0 + s] = side * 0.085f;
            float h = p[HIP0 + s];
            out(HIPJ0 + s, KNE0 + s, h, side * 0.04f, THIGH);
            out(KNE0 + s, ANK0 + s, h - p[KNEE0 + s], side * 0.02f, SHIN);
            out(ANK0 + s, TOE0 + s, footTurn(s), 0, FOOT);
        }
        weigh();
    }

    /** The direction of a foot, counted like the limbs. */
    public float footTurn(int s) { return now[HIP0 + s] - now[KNEE0 + s] + (float) Math.PI / 2 * (1 - 0.86f * now[POINT0 + s]); }

    private float sum, sx, sy, sq;

    private void part(int a, int b, float at, float mass, float len) {
        float px = x[a] + (x[b] - x[a]) * at, py = y[a] + (y[b] - y[a]) * at;
        sum += mass;
        sx += px * mass;
        sy += py * mass;
        sq += (px * px + py * py) * mass + mass * len * len / 12;
    }

    /** Shares of the weight as measured on people. */
    private void weigh() {
        sum = sx = sy = sq = 0;
        part(HEAD, HEAD, 0, 0.081f, 0.25f);
        part(PELVIS, WAIST, 0.5f, 0.21f, 0.22f);
        part(WAIST, NECKB, 0.5f, 0.287f, 0.34f);
        for (int s = 0; s < 2; s++) {
            part(SHO0 + s, ELB0 + s, 0.44f, 0.028f, UPPER);
            part(ELB0 + s, WRI0 + s, 0.43f, 0.016f, FORE);
            part(WRI0 + s, FIN0 + s, 0.5f, 0.006f, HAND);
            part(HIPJ0 + s, KNE0 + s, 0.43f, 0.100f, THIGH);
            part(KNE0 + s, ANK0 + s, 0.43f, 0.0465f, SHIN);
            part(ANK0 + s, TOE0 + s, 0.5f, 0.0145f, FOOT);
        }
        cx = sx / sum;
        cy = sy / sum;
        inertia = sq / sum - cx * cx - cy * cy;
    }

    /** How far below the pelvis the lowest sole is, when leaning by the pose's own lean. */
    public float floor() {
        float l = now[LEAN], low = 0;
        for (int s = 0; s < 2; s++) {
            float ax = x[ANK0 + s], ay = y[ANK0 + s], tx = x[TOE0 + s], ty = y[TOE0 + s];
            low = Math.min(low, Math.min(-ax * sin(l) + ay * cos(l), -tx * sin(l) + ty * cos(l) + 0.02f) - SOLE);
        }
        return low;
    }

    /** The furthest any joint reaches along a direction, from the middle of the weight. */
    public float reach(float turn, float facing) {
        float c = cos(turn), s = sin(turn), low = 1e9f;
        for (int i = 0; i < J; i++) low = Math.min(low, -(x[i] - cx) * facing * s + (y[i] - cy) * c);
        return low;
    }

    public static void main(String[] a) {
        String[] n = {"stand", "crouch", "leap", "wings", "tuck", "hands", "feet"};
        float[][] p = {STAND, CROUCH, LEAP, WINGS, TUCK, HANDS, FEET};
        Body b = new Body();
        for (int i = 0; i < p.length; i++) {
            b.set(p[i]);
            System.out.printf("%s inertia %.4f middle %.2f %.2f floor %.2f%n", n[i], b.inertia, b.cx, b.cy, b.floor());
        }
    }
}
