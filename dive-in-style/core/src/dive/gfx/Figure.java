package dive.gfx;

import dive.sim.Body;

/** Draws a body the way the vase painters did: strong thighs, narrow waist, face from the side, the inside scratched with a point. */
public final class Figure {
    /** Who it is. */
    public static final int YOUTH = 0, GIRL = 1, BEARD = 2, OLD = 3, SATYR = 4, TRITON = 5, KING = 6, GOD = 7, KINDS = 8;
    /** The trainer, who never dives himself. */
    public static final int COACH = 8;
    /** What the face does. */
    public static final int CALM = 0, GLAD = 1, EFFORT = 2, HURT = 3, SAD = 4;

    public int who = YOUTH, hat, wrap;
    public int face = CALM;
    /** Seconds; for blinking and what flutters. */
    public float time;
    /** How it moves through the air, for hair and ribbons, in its own directions. */
    public float windX, windY;

    private Pen p;
    private Look k;
    private int skin, hair, line, rim, hairRim, white, red;
    private float yaw, cy, sy;
    private final float[] x = new float[Body.J], y = new float[Body.J], d = new float[Body.J];

    private static final int M = 18;
    private final float[] ax = new float[64], ay = new float[64], bx = new float[64], by = new float[64];

    // Half widths along each part, on the front and on the back.
    private static final float[] THIGH_F = {0.086f, 0.112f, 0.124f, 0.118f, 0.100f, 0.080f, 0.063f, 0.057f}, THIGH_B = {0.098f, 0.108f, 0.104f, 0.092f, 0.076f, 0.062f, 0.053f, 0.050f};
    private static final float[] SHIN_F = {0.054f, 0.050f, 0.047f, 0.044f, 0.039f, 0.034f, 0.030f, 0.030f}, SHIN_B = {0.048f, 0.074f, 0.096f, 0.094f, 0.070f, 0.043f, 0.031f, 0.030f};
    private static final float[] UPPER_F = {0.056f, 0.056f, 0.060f, 0.064f, 0.060f, 0.050f, 0.043f, 0.042f}, UPPER_B = {0.060f, 0.062f, 0.060f, 0.055f, 0.050f, 0.045f, 0.042f, 0.042f};
    private static final float[] FORE_F = {0.042f, 0.052f, 0.056f, 0.052f, 0.043f, 0.034f, 0.028f, 0.026f}, FORE_B = {0.042f, 0.048f, 0.048f, 0.044f, 0.037f, 0.031f, 0.026f, 0.025f};
    private static final float[] BODY_F = {0.055f, 0.088f, 0.084f, 0.074f, 0.076f, 0.100f, 0.128f, 0.128f, 0.095f, 0.052f}, BODY_B = {0.080f, 0.126f, 0.128f, 0.092f, 0.066f, 0.080f, 0.098f, 0.104f, 0.090f, 0.055f};
    private static final float[] BODY_W = {0.090f, 0.150f, 0.156f, 0.128f, 0.116f, 0.134f, 0.166f, 0.186f, 0.160f, 0.060f};
    private static final float[] FACE = {0.052f, 0.110f, 0.082f, 0.078f, 0.094f, 0.040f, 0.101f, 0.018f, 0.124f, -0.012f, 0.139f, -0.030f, 0.112f, -0.040f, 0.119f, -0.053f,
        0.107f, -0.060f, 0.114f, -0.071f, 0.100f, -0.083f, 0.104f, -0.104f, 0.082f, -0.124f, 0.030f, -0.106f, -0.030f, -0.110f, -0.085f, -0.075f, -0.118f, -0.010f, -0.112f, 0.065f, -0.060f, 0.120f, 0.000f, 0.132f};
    private static final float[] HAIR = {0.080f, 0.088f, 0.062f, 0.074f, 0.036f, 0.066f, 0.020f, 0.036f, 0.004f, 0.012f, 0.000f, -0.030f, -0.020f, -0.062f, -0.058f, -0.112f, -0.104f, -0.112f,
        -0.128f, -0.068f, -0.138f, 0.000f, -0.130f, 0.070f, -0.080f, 0.128f, -0.010f, 0.148f, 0.050f, 0.130f};
    private static final float[] SOLE = {-0.052f, 0.020f, -0.066f, -0.030f, -0.050f, -0.062f, 0.000f, -0.060f, 0.050f, -0.044f, 0.110f, -0.058f, 0.170f, -0.058f, 0.186f, -0.046f, 0.172f, -0.030f, 0.110f, -0.012f, 0.060f, 0.018f,
        0.036f, 0.050f, -0.030f, 0.052f};

    private static float at(float[] w, float t) {
        float u = Math.max(0, Math.min(1, t)) * (w.length - 1);
        int i = Math.min(w.length - 2, (int) u);
        return Pen.curve(w[Math.max(0, i - 1)], w[i], w[i + 1], w[Math.min(w.length - 1, i + 2)], u - i);
    }

    /** One bone with its flesh. From `from` to `to` of its length; grown by `grow`, which begins only after the root when `loose`. */
    private void bone(int a, int b, float[] front, float[] back, float thick, float from, float to, float grow, boolean loose, int col) {
        float dx = x[b] - x[a], dy = y[b] - y[a], l = (float) Math.sqrt(dx * dx + dy * dy);
        if (l < 1e-4f) return;
        dx /= l;
        dy /= l;
        int n = 0;
        float cap0 = from > 0 ? 0 : 1, cap1 = to < 1 ? 0 : 1;
        for (int i = -3; i < M + 3; i++) {
            if (i < 0 && cap0 == 0 || i >= M && cap1 == 0) continue;
            float t = i < 0 ? from : i >= M ? to : from + (to - from) * i / (M - 1);
            float f = at(front, t), g = at(back, t), sym = (f + g) / 2, k = cy * (f - g) / 2, w0 = (sym + k) * thick, w1 = (sym - k) * thick, along = t * l, round = 1;
            if (i < 0) { double q = -i / 3.0 * 1.45; round = (float) Math.cos(q); along -= (sym * thick + grow) * Math.sin(q); }
            if (i >= M) { double q = (i - M + 1) / 3.0 * 1.45; round = (float) Math.cos(q); along += (sym * thick + grow) * Math.sin(q); }
            float gr = loose ? grow * Math.max(0, Math.min(1, (t - 0.10f) * 6)) : grow;
            w0 = (w0 + gr) * round;
            w1 = (w1 + gr) * round;
            float px = x[a] + dx * along, py = y[a] + dy * along;
            ax[n] = px - dy * w0;
            ay[n] = py + dx * w0;
            bx[n] = px + dy * w1;
            by[n++] = py - dx * w1;
        }
        p.strip(ax, ay, bx, by, n, col);
    }

    /** A scratched line beside a bone: pairs of place along it and place across, from -1 (back) to 1 (front). */
    private void scratch(int a, int b, float[] front, float[] back, float wide, int col, float... at) {
        float dx = x[b] - x[a], dy = y[b] - y[a], l = (float) Math.sqrt(dx * dx + dy * dy);
        if (l < 0.08f) return;
        dx /= l;
        dy /= l;
        int n = at.length / 2;
        float[] o = line(n);
        for (int i = 0; i < n; i++) {
            float t = at[i * 2], v = at[i * 2 + 1] * cy, f = at(front, t), g = at(back, t), sym = (f + g) / 2, q = v * sym + cy * (f - g) / 2 * Math.abs(v);
            o[i * 2] = x[a] + dx * l * t - dy * q;
            o[i * 2 + 1] = y[a] + dy * l * t + dx * q;
        }
        p.stroke(o, n, true, wide * 0.5f, wide, wide * 0.4f, col);
    }

    private final float[][] lines = new float[16][];

    private float[] line(int n) {
        if (lines[n] == null) lines[n] = new float[n * 2];
        return lines[n];
    }

    private float thick() { return who == GIRL ? 0.86f : who == OLD ? 0.84f : who == KING || who == GOD || who == TRITON ? 1.13f : who == BEARD ? 1.08f : 1; }

    /**
     * Draws with the pen's present place as the body's pelvis and its up as the body's up. `yaw` turns it about its own length: 0 looks to
     * the right, PI to the left.
     */
    public void draw(Pen pen, Look look, boolean sunk, Body b, float yaw) {
        p = pen;
        k = look;
        this.yaw = yaw;
        cy = (float) Math.cos(yaw);
        sy = (float) Math.sin(yaw);
        for (int i = 0; i < Body.J; i++) {
            x[i] = b.x[i] * cy + b.z[i] * sy;
            y[i] = b.y[i];
            d[i] = b.z[i] * cy - b.x[i] * sy;
        }
        colours(look, sunk);
        float t = thick();
        int near = cy >= 0 ? 0 : 1, far = 1 - near;
        arm(far, t, b);
        leg(far, t, b, true);
        if (who == SATYR) tail();
        trunk(b, t);
        leg(near, t, b, false);
        belt(b, t);
        skirt(near, t);
        head(b, near);
        arm(near, t, b);
    }

    private void colours(Look look, boolean sunk) {
        skin = sunk ? look.sunk : look.skin;
        line = sunk ? look.sunkLine : look.line;
        hair = sunk ? look.sunkLine : look.hair;
        white = look.extra;
        red = look.red;
        // Women were painted white.
        if (who == GIRL && !sunk) {
            skin = look == Look.PALE ? 0xFFD9A06C : Look.WHITE;
            line = Look.BLACK;
            hair = Look.BLACK;
        }
        if (who == OLD && !sunk) hair = look.ground == Look.BLACK ? 0xFFF0DEC0 : 0xFFE8D6B6;
        if (who == COACH) hair = 0xFFBBAA8C;
        rim = who == GIRL && !sunk ? Look.BLACK : line;
        hairRim = hair == skin ? line : who == GIRL ? (look.ground == Look.BLACK ? look.skin : look.ground) : skin == Look.BLACK ? line : skin;
    }

    private static final Body STILL = new Body();

    private void still(Pen pen, Look look, float yaw) {
        p = pen;
        k = look;
        this.yaw = yaw;
        cy = (float) Math.cos(yaw);
        sy = (float) Math.sin(yaw);
        for (int i = 0; i < Body.J; i++) {
            x[i] = STILL.x[i] * cy + STILL.z[i] * sy;
            y[i] = STILL.y[i];
        }
        colours(look, false);
    }

    /** Only the head and neck; the pen is at the middle of the head. */
    public void bust(Pen pen, Look look, float yaw) {
        still(pen, look, yaw);
        pen.push();
        pen.move(-x[Body.HEAD], -y[Body.HEAD]);
        float f = cy >= 0 ? 1 : -1, nx = x[Body.NECKB], ny = y[Body.NECKB], hx = x[Body.HEAD];
        for (int pass = 0; pass < 2; pass++) {
            float g = pass == 0 ? RIM : 0;
            // The neck widens to the shoulders and ends in a clean cut.
            for (int i = 0; i < 6; i++) {
                float t = i / 5f, w = 0.055f + 0.085f * t * t + g;
                ax[i] = hx + (nx - hx) * t + w * 0.85f * f;
                bx[i] = hx + (nx - hx) * t - w * f;
                ay[i] = by[i] = y[Body.HEAD] - 0.03f + (ny - y[Body.HEAD] + 0.005f) * t - (i == 5 ? g : 0);
            }
            p.strip(ax, ay, bx, by, 6, pass == 0 ? rim : skin);
        }
        if (who == COACH) cloak(f);
        head(STILL, 0);
        pen.pop();
    }

    /** The trainer's cloak over one shoulder, and the forked end of his stick. */
    private void cloak(float f) {
        float hx = x[Body.HEAD], y0 = y[Body.NECKB] + 0.035f;
        for (int q = 0; q < 2; q++) {
            int c = q == 0 ? Look.BLACK : Look.OCHRE;
            float g = q == 0 ? 0.040f : 0.024f;
            p.line(hx - f * 0.185f, y0 - 0.06f, hx - f * 0.175f, y0 + 0.14f, g, c);
            p.line(hx - f * 0.175f, y0 + 0.14f, hx - f * 0.145f, y0 + 0.22f, g, c);
            p.line(hx - f * 0.175f, y0 + 0.14f, hx - f * 0.200f, y0 + 0.22f, g, c);
        }
        float[] s = {hx - f * 0.155f, y0 - 0.055f, hx - f * 0.130f, y0 - 0.005f, hx - f * 0.060f, y0 + 0.040f, hx + f * 0.020f, y0 + 0.020f, hx + f * 0.105f, y0 - 0.030f, hx + f * 0.125f, y0 - 0.060f};
        p.shape(hx, y0 - 0.03f, s, false, red);
        p.line(hx - f * 0.045f, y0 + 0.018f, hx - f * 0.085f, y0 - 0.05f, CUT, white);
        p.line(hx + f * 0.020f, y0 + 0.006f, hx + f * 0.015f, y0 - 0.05f, CUT, white);
    }

    /** Only the cloth, as if someone wore it. */
    public void cloth(Pen pen, Look look) {
        still(pen, look, 0);
        belt(STILL, 1.1f);
        skirt(1, 1.1f);
        belt(STILL, 1.1f);
        skirt(0, 1.1f);
    }

    private static final float RIM = 0.0135f, CUT = 0.0125f;

    private void leg(int s, float t, Body b, boolean far) {
        int h = Body.HIPJ0 + s, n = Body.KNE0 + s, a = Body.ANK0 + s;
        for (int pass = 0; pass < 2; pass++) {
            float g = pass == 0 ? RIM : 0;
            int c = pass == 0 ? rim : skin;
            foot(s, b, g, c);
            bone(n, a, SHIN_F, SHIN_B, t, 0, 1, g, false, c);
            bone(h, n, THIGH_F, THIGH_B, t, 0, 1, g, true, c);
        }
        // Knee, the long muscle of the thigh, the calf, the ankle.
        float kn = b.now[Body.KNEE0 + s];
        scratch(h, n, THIGH_F, THIGH_B, CUT, line, 0.90f, 0.95f, 0.88f, 0.35f, 0.96f, -0.05f);
        scratch(h, n, THIGH_F, THIGH_B, CUT, line, 0.42f, 0.15f, 0.60f, 0.38f, 0.80f, 0.42f);
        if (kn < 2) scratch(n, a, SHIN_F, SHIN_B, CUT, line, 0.08f, 0.55f, 0.13f, 0.10f, 0.05f, -0.25f);
        scratch(n, a, SHIN_F, SHIN_B, CUT, line, 0.20f, -0.10f, 0.42f, -0.22f, 0.62f, -0.12f);
        scratch(n, a, SHIN_F, SHIN_B, CUT * 0.9f, line, 0.93f, -0.1f, 0.97f, 0.35f, 1.0f, 0.1f);
        if (far) skirt(s, t);
        if (who == TRITON) fin(a, n);
    }

    private final float[] pts = new float[80];

    /** A small closed shape given in a frame: along (ux, uy) and up (vx, vy) from (ox, oy). */
    private int frame(float[] s, float ox, float oy, float ux, float uy, float vx, float vy, float grow, float gx, float gy) {
        int n = s.length / 2;
        for (int i = 0; i < n; i++) {
            float a = s[i * 2], b = s[i * 2 + 1];
            if (grow > 0) {
                float qx = a - gx, qy = b - gy, l = (float) Math.sqrt(qx * qx + qy * qy);
                a += qx / l * grow;
                b += qy / l * grow;
            }
            pts[i * 2] = ox + ux * a + vx * b;
            pts[i * 2 + 1] = oy + uy * a + vy * b;
        }
        return n;
    }

    private final java.util.HashMap<Integer, float[]> cut = new java.util.HashMap<Integer, float[]>();

    private void patch(float[] s, float ox, float oy, float ux, float uy, float vx, float vy, float grow, float gx, float gy, boolean smooth, int col) {
        int n = frame(s, ox, oy, ux, uy, vx, vy, grow, gx, gy);
        float[] q = cut.get(n);
        if (q == null) cut.put(n, q = new float[n * 2]);
        System.arraycopy(pts, 0, q, 0, n * 2);
        p.shape(ox + ux * gx + vx * gy, oy + uy * gx + vy * gy, q, smooth, col);
    }

    private void foot(int s, Body b, float grow, int col) {
        int a = Body.ANK0 + s;
        float t = b.footTurn(s), f = Math.abs(cy) < 0.4f ? 0.4f * (cy < 0 ? -1 : 1) : cy;
        float ux = (float) Math.sin(t) * f, uy = -(float) Math.cos(t), vx = (float) Math.cos(t) * f, vy = (float) Math.sin(t);
        patch(SOLE, x[a], y[a], ux, uy, vx, vy, grow, 0.045f, -0.022f, true, col);
        if (grow > 0) return;
        for (int i = 0; i < 2; i++) {
            float u = 0.150f - i * 0.016f;
            p.line(x[a] + ux * u + vx * -0.055f, y[a] + uy * u + vy * -0.055f, x[a] + ux * (u + 0.004f) + vx * -0.036f, y[a] + uy * (u + 0.004f) + vy * -0.036f, CUT * 0.7f, line);
        }
    }

    private void arm(int s, float t, Body b) {
        int h = Body.SHO0 + s, e = Body.ELB0 + s, w = Body.WRI0 + s, f = Body.FIN0 + s;
        for (int pass = 0; pass < 2; pass++) {
            float g = pass == 0 ? RIM : 0;
            int c = pass == 0 ? rim : skin;
            hand(w, f, g, c, s);
            bone(e, w, FORE_F, FORE_B, t, 0, 1, g, false, c);
            bone(h, e, UPPER_F, UPPER_B, t, 0, 1, g, true, c);
        }
        scratch(h, e, UPPER_F, UPPER_B, CUT, line, 0.12f, 0.85f, 0.34f, 0.15f, 0.42f, -0.55f);
        scratch(h, e, UPPER_F, UPPER_B, CUT * 0.9f, line, 0.52f, 0.25f, 0.68f, 0.35f, 0.86f, 0.15f);
        scratch(e, w, FORE_F, FORE_B, CUT * 0.9f, line, 0.10f, 0.35f, 0.30f, 0.25f, 0.52f, 0.05f);
    }

    private static final float[] HAND_F = {0.026f, 0.036f, 0.040f, 0.038f, 0.032f, 0.026f, 0.016f}, HAND_B = {0.026f, 0.034f, 0.036f, 0.032f, 0.026f, 0.020f, 0.013f};

    private void hand(int w, int f, float grow, int col, int s) {
        float dx = x[f] - x[w], dy = y[f] - y[w], l = (float) Math.sqrt(dx * dx + dy * dy);
        if (l < 0.02f) return;
        dx /= l;
        dy /= l;
        float side = cy >= 0 ? 1 : -1;
        // The thumb, then the palm with the fingers.
        float tx = x[w] + dx * 0.030f - dy * 0.018f * side, ty = y[w] + dy * 0.030f + dx * 0.018f * side;
        float an = (float) Math.atan2(dy, dx) + side * 0.55f;
        p.leaf(tx - (float) Math.cos(an) * grow, ty - (float) Math.sin(an) * grow, an, 0.080f + grow * 2, 0.034f + grow * 2, col);
        bone(w, f, HAND_F, HAND_B, 1, 0, 1, grow, false, col);
        if (grow > 0) return;
        for (int i = -1; i < 2; i++) {
            float v = i * 0.013f * side, u0 = l * 0.56f, u1 = l * 0.97f;
            p.line(x[w] + dx * u0 - dy * v * 1.2f, y[w] + dy * u0 + dx * v * 1.2f, x[w] + dx * u1 - dy * v * 0.9f, y[w] + dy * u1 + dx * v * 0.9f, CUT * 0.6f, line);
        }
    }

    /** The place t along the spine, 0 the seat and 1 the neck: leaves it in qx, qy and its direction in ux, uy. */
    private float qx, qy, ux, uy;

    private void spine(float t) {
        int a = Body.PELVIS, b = Body.WAIST, c = Body.NECKB;
        float u = t * 1.10f - 0.10f;
        float mx = x[b], my = y[b], x0 = x[a], y0 = y[a], x1 = x[c], y1 = y[c];
        // A bow through three points.
        float px = 2 * mx - 0.5f * (x0 + x1), py = 2 * my - 0.5f * (y0 + y1);
        float mid = 0.40f, v = u < mid ? u / mid * 0.5f : 0.5f + (u - mid) / (1 - mid) * 0.5f;
        qx = (1 - v) * (1 - v) * x0 + 2 * v * (1 - v) * px + v * v * x1;
        qy = (1 - v) * (1 - v) * y0 + 2 * v * (1 - v) * py + v * v * y1;
        ux = 2 * (1 - v) * (px - x0) + 2 * v * (x1 - px);
        uy = 2 * (1 - v) * (py - y0) + 2 * v * (y1 - py);
        float l = (float) Math.sqrt(ux * ux + uy * uy);
        ux /= l;
        uy /= l;
    }

    private float open;

    /** Half widths of the trunk at t, on the side where the front is, and on the other; from the side or from the front. */
    private float side(float t, boolean front) {
        float w = at(BODY_W, t), f = at(BODY_F, t), b = at(BODY_B, t), o = Math.min(1, open * (0.35f + 0.65f * Math.max(0, Math.min(1, (t - 0.25f) * 2.2f))));
        float s = front ? f : b;
        if (who == GIRL) { w *= t > 0.5f ? 0.90f : 1.06f; if (front && t > 0.55f && t < 0.85f) s += 0.02f; }
        if (who == BEARD || who == KING) { if (front && t < 0.62f) s += 0.028f * (float) Math.sin(t / 0.62f * Math.PI); }
        return s + (w - s) * o;
    }

    private void trunk(Body b, float thick) {
        float c = Math.abs((float) Math.sin(b.now[Body.CHEST])), s = Math.abs(sy);
        open = Math.min(1, (float) Math.sqrt(c * c * cy * cy + s * s));
        float f = cy >= 0 ? 1 : -1;
        // Neck first, under the head.
        int nb = Body.NECKB, hd = Body.HEAD;
        float hx = x[hd] - x[nb], hy = y[hd] - y[nb], l = (float) Math.sqrt(hx * hx + hy * hy);
        for (int pass = 0; pass < 2; pass++) {
            float g = pass == 0 ? RIM : 0;
            int n = 0, col = pass == 0 ? rim : skin;
            for (int i = 0; i <= 22; i++) {
                float t = i / 22f, w = 1;
                if (i < 3) w = (float) Math.sqrt(1 - (1 - i / 3f) * (1 - i / 3f)) * 0.9f + 0.1f;
                spine(t);
                float w0 = side(t, true) * thick * w + g, w1 = side(t, false) * thick * w + g;
                // y is up here, so the front of one looking right lies clockwise of the spine.
                ax[n] = qx + uy * w0 * f;
                ay[n] = qy - ux * w0 * f;
                bx[n] = qx - uy * w1 * f;
                by[n++] = qy + ux * w1 * f;
            }
            p.strip(ax, ay, bx, by, n, col);
            n = 0;
            for (int i = 0; i < 6; i++) {
                float t = i / 5f, w = (0.074f - 0.022f * (float) Math.sin(t * 2.4)) * (0.4f + 0.6f * thick) + g;
                ax[n] = x[nb] + hx * (t * 1.0f - 0.18f) + hy / l * w * 0.86f * f;
                ay[n] = y[nb] + hy * (t * 1.0f - 0.18f) - hx / l * w * 0.86f * f;
                bx[n] = x[nb] + hx * (t * 1.0f - 0.18f) - hy / l * w * f;
                by[n++] = y[nb] + hy * (t * 1.0f - 0.18f) + hx / l * w * f;
            }
            p.strip(ax, ay, bx, by, n, col);
        }
        // Breast, ribs, belly, and the line of the back.
        mark(CUT, line, 0.93f, 0.15f, 0.80f, 0.10f, 0.70f, 0.30f, 0.71f, 0.62f, 0.78f, 0.88f);
        if (open > 0.3f) mark(CUT, line, 0.72f, 0.05f, 0.69f, -0.25f, 0.74f, -0.55f);
        mark(CUT * 0.9f, line, 0.64f, 0.80f, 0.57f, 0.45f, 0.60f, 0.12f);
        mark(CUT * 0.9f, line, 0.56f, 0.72f, 0.49f, 0.42f, 0.52f, 0.14f);
        mark(CUT * 0.9f, line, 0.66f, 0.18f, 0.50f, 0.20f, 0.36f, 0.24f);
        if (who == OLD) for (int i = 0; i < 3; i++) mark(CUT * 0.8f, line, 0.68f - i * 0.05f, -0.1f, 0.62f - i * 0.05f, 0.4f, 0.66f - i * 0.05f, 0.75f);
        if (who == SATYR || who == TRITON) for (int i = 0; i < 9; i++) mark(CUT * 0.7f, line, 0.82f - i * 0.062f, (i % 3 - 1) * 0.45f, 0.77f - i * 0.062f, (i % 3 - 1) * 0.45f + 0.10f);
    }

    /** A scratch on the trunk: pairs of place along the spine and across, -1 back to 1 front. */
    private void mark(float wide, int col, float... at) {
        int n = at.length / 2;
        float[] o = line(n);
        float f = cy >= 0 ? 1 : -1, t = thick();
        for (int i = 0; i < n; i++) {
            spine(at[i * 2]);
            float v = at[i * 2 + 1], w = side(at[i * 2], v > 0) * v * t;
            o[i * 2] = qx + uy * w * f;
            o[i * 2 + 1] = qy - ux * w * f;
        }
        p.stroke(o, n, true, wide * 0.5f, wide, wide * 0.4f, col);
    }

    // ---- The cloth about the hips -------------------------------------------------------------------------------------------

    public static final int[] CLOTH = {Look.WHITE, Look.RED, Look.OCHRE, 0xFF3F5A5E, Look.WHITE, Look.RED, 0xFF4A2C52, Look.OCHRE, Look.WHITE, 0xFF3F5A5E, Look.RED, Look.WHITE, 0xFF20331F, Look.OCHRE};
    private static final int[] TRIM = {Look.RED, Look.WHITE, Look.RED, Look.WHITE, 0xFF3F5A5E, Look.OCHRE, Look.OCHRE, Look.BLACK, Look.BLACK, Look.OCHRE, Look.BLACK, Look.RED, Look.OCHRE, Look.WHITE};
    /** 0 a band, 1 dots, 2 a zigzag, 3 stripes, 4 checks. */
    private static final int[] KIND = {0, 0, 1, 2, 3, 1, 0, 2, 4, 1, 3, 2, 1, 4};

    private void skirt(int s, float t) {
        int h = Body.HIPJ0 + s, n = Body.KNE0 + s, c = CLOTH[wrap % CLOTH.length], q = TRIM[wrap % TRIM.length];
        float end = 0.31f;
        // On the ground colour it needs an edge.
        bone(h, n, THIGH_F, THIGH_B, t * 1.04f, 0, end + 0.03f, RIM * 0.8f, true, Look.BLACK);
        bone(h, n, THIGH_F, THIGH_B, t * 1.04f, 0, end, 0, true, c);
        int kind = KIND[wrap % KIND.length];
        bone(h, n, THIGH_F, THIGH_B, t * 1.035f, end - 0.085f, end - 0.03f, 0, false, q);
        if (kind == 1) for (int i = 0; i < 5; i++) scratch(h, n, THIGH_F, THIGH_B, 0.026f, q, 0.12f + (i % 2) * 0.10f, -0.7f + i * 0.35f, 0.135f + (i % 2) * 0.10f, -0.68f + i * 0.35f);
        if (kind == 2) scratch(h, n, THIGH_F, THIGH_B, CUT * 1.2f, q, 0.12f, -0.9f, 0.24f, -0.55f, 0.12f, -0.2f, 0.24f, 0.15f, 0.12f, 0.5f, 0.24f, 0.85f);
        if (kind == 3) for (int i = -1; i < 2; i++) scratch(h, n, THIGH_F, THIGH_B, CUT * 1.6f, q, 0.02f, i * 0.6f, 0.15f, i * 0.6f, 0.30f, i * 0.6f);
        if (kind == 4) for (int i = 0; i < 6; i++) scratch(h, n, THIGH_F, THIGH_B, 0.038f, q, 0.07f + (i % 2) * 0.10f, -0.8f + i * 0.32f, 0.13f + (i % 2) * 0.10f, -0.8f + i * 0.32f);
        // Folds.
        scratch(h, n, THIGH_F, THIGH_B, CUT * 0.7f, Look.BLACK, 0.06f, 0.30f, 0.18f, 0.12f, 0.36f, 0.10f);
        scratch(h, n, THIGH_F, THIGH_B, CUT * 0.7f, Look.BLACK, 0.08f, -0.35f, 0.20f, -0.45f, 0.36f, -0.40f);
    }

    private void belt(Body b, float thick) {
        int c = CLOTH[wrap % CLOTH.length], q = TRIM[wrap % TRIM.length];
        float f = cy >= 0 ? 1 : -1;
        for (int pass = 0; pass < 3; pass++) {
            float g = pass == 0 ? RIM * 0.8f : 0.004f, from = pass == 2 ? 0.325f : 0.03f, to = pass == 0 ? 0.40f : 0.385f;
            int n = 0;
            for (int i = 0; i < 9; i++) {
                float t = from + (to - from) * i / 8;
                spine(t);
                float w = pass < 2 && i < 4 ? 0.70f + 0.075f * i : 1, w0 = side(t, true) * thick * w + g, w1 = side(t, false) * thick * w + g;
                ax[n] = qx + uy * w0 * f;
                ay[n] = qy - ux * w0 * f;
                bx[n] = qx - uy * w1 * f;
                by[n++] = qy + ux * w1 * f;
            }
            p.strip(ax, ay, bx, by, n, pass == 0 ? Look.BLACK : pass == 1 ? c : q);
        }
    }

    // ---- The head --------------------------------------------------------------------------------------------------------------

    private float hx, hy, fx, fy, tx, ty;

    private void on(float[] s, float grow, float gx, float gy, boolean smooth, int col) { patch(s, hx, hy, fx, fy, tx, ty, grow, gx, gy, smooth, col); }

    private void cut(float wide, int col, float... s) {
        int n = s.length / 2;
        float[] o = line(n);
        for (int i = 0; i < n; i++) {
            o[i * 2] = hx + fx * s[i * 2] + tx * s[i * 2 + 1];
            o[i * 2 + 1] = hy + fy * s[i * 2] + ty * s[i * 2 + 1];
        }
        p.stroke(o, n, n > 2, wide * 0.5f, wide, wide * 0.4f, col);
    }

    private void blob(float u, float v, float r, int col) { p.dot(hx + fx * u + tx * v, hy + fy * u + ty * v, r, col); }

    private static final float[] BUN = {-0.110f, 0.010f, -0.150f, 0.030f, -0.190f, 0.005f, -0.195f, -0.045f, -0.160f, -0.075f, -0.115f, -0.050f};
    private static final float[] CHIN = {0.108f, -0.046f, 0.122f, -0.080f, 0.135f, -0.130f, 0.150f, -0.185f, 0.110f, -0.180f, 0.060f, -0.150f, 0.020f, -0.095f, 0.012f, -0.030f, 0.030f, -0.030f, 0.050f, -0.062f, 0.085f, -0.066f};
    private static final float[] LONG = {0.108f, -0.046f, 0.130f, -0.090f, 0.150f, -0.160f, 0.135f, -0.250f, 0.085f, -0.255f, 0.045f, -0.200f, 0.010f, -0.120f, 0.010f, -0.030f, 0.030f, -0.030f, 0.050f, -0.062f, 0.085f, -0.066f};

    private void head(Body b, int near) {
        float t = b.headTurn, f = Math.abs(cy) < 0.5f ? 0.5f * (cy < 0 ? -1 : 1) : cy, s = who == GIRL ? 0.98f : 1.06f;
        hx = x[Body.HEAD];
        hy = y[Body.HEAD];
        fx = (float) Math.cos(t) * f * s;
        fy = -(float) Math.sin(t) * s;
        tx = (float) Math.sin(t) * f * s;
        ty = (float) Math.cos(t) * s;
        ribbons();
        boolean longHair = who == GIRL || who == TRITON || who == GOD;
        if (who == GIRL) {
            on(BUN, 0.010f, -0.15f, -0.02f, true, hairRim);
            on(BUN, 0, -0.15f, -0.02f, true, hair);
            cut(CUT, red, -0.118f, 0.02f, -0.128f, -0.02f, -0.122f, -0.055f);
        } else if (longHair || who == KING) locks();
        on(FACE, 0.0125f, 0, 0, true, rim);
        on(FACE, 0, 0, 0, true, skin);
        if (who == SATYR) {
            // A blunt nose.
            blob(0.118f, -0.018f, 0.022f, skin);
        }
        on(HAIR, 0.0105f, -0.04f, 0.03f, true, hairRim);
        on(HAIR, 0, -0.04f, 0.03f, true, hair);
        int strand = hair == Look.BLACK ? (hairRim == Look.BLACK ? Look.CLAY : hairRim) : Look.BLACK;
        for (int i = 0; i < 5; i++) {
            float a = 0.5f + i * 0.52f, c = (float) Math.cos(a), q = (float) Math.sin(a);
            cut(CUT * 0.62f, strand, -0.02f + c * 0.055f, 0.045f + q * 0.045f, -0.028f + c * 0.085f, 0.030f + q * 0.075f, -0.030f + c * 0.108f, 0.028f + q * 0.108f);
        }
        for (int i = 0; i < 3; i++) cut(CUT * 0.62f, strand, -0.030f - i * 0.026f, -0.010f, -0.036f - i * 0.028f, -0.050f, -0.040f - i * 0.024f, -0.095f);
        // The ear.
        if (who == SATYR || who == TRITON) {
            float[] e = {-0.005f, 0.000f, -0.040f, 0.030f, -0.075f, 0.085f, -0.030f, 0.070f, 0.010f, 0.030f};
            on(e, 0.009f, -0.025f, 0.035f, true, line);
            on(e, 0, -0.025f, 0.035f, true, skin);
        } else {
            blob(0.004f, -0.008f, 0.024f, line);
            blob(0.004f, -0.008f, 0.0165f, skin);
            cut(CUT * 0.6f, line, 0.010f, 0.002f, -0.003f, 0.000f, 0.002f, -0.016f);
        }
        if (who == BEARD || who == SATYR || who == KING || who == OLD || who == TRITON || who == GOD || who == COACH) {
            float[] c = who == BEARD || who == SATYR ? CHIN : LONG;
            on(c, 0.0105f, 0.055f, -0.095f, true, hairRim);
            on(c, 0, 0.055f, -0.095f, true, hair);
            for (int i = 0; i < 4; i++) {
                float e = c == CHIN ? -0.155f : -0.215f;
                cut(CUT * 0.62f, strand, 0.030f + i * 0.022f, -0.075f, 0.050f + i * 0.022f, (e - 0.075f) / 2, 0.072f + i * 0.020f, e);
            }
        }
        features();
        hat(strand);
    }

    private void features() {
        boolean blink = face != HURT && (time % 3.7f < 0.11f || time % 8.3f < 0.10f);
        float ex = 0.062f, ey = 0.020f;
        if (face == HURT) {
            cut(CUT * 1.1f, line, ex - 0.022f, ey + 0.018f, ex + 0.020f, ey - 0.016f);
            cut(CUT * 1.1f, line, ex - 0.022f, ey - 0.016f, ex + 0.020f, ey + 0.018f);
        } else if (blink || face == EFFORT) {
            cut(CUT, line, ex - 0.030f, ey + 0.002f, ex, ey - 0.008f, ex + 0.026f, ey + 0.004f);
            if (face == EFFORT) cut(CUT * 0.8f, line, ex - 0.026f, ey + 0.016f, ex, ey + 0.006f, ex + 0.024f, ey + 0.010f);
        } else {
            float h = face == GLAD ? 0.0165f : 0.0145f;
            float[] e = {ex - 0.034f, ey, ex - 0.010f, ey + h, ex + 0.014f, ey + h * 0.9f, ex + 0.030f, ey + 0.001f, ex + 0.012f, ey - h * 0.75f, ex - 0.012f, ey - h * 0.8f};
            int whiteOf = skin == Look.BLACK ? 0xFFF0DCBC : line;
            on(e, 0, ex, ey, true, whiteOf);
            blob(ex + 0.004f, ey + 0.001f, 0.0098f, skin == Look.BLACK ? Look.BLACK : skin == Look.WHITE ? 0xFFF0DCBC : skin);
            blob(ex + 0.004f, ey + 0.001f, 0.0042f, skin == Look.BLACK ? whiteOf : line);
        }
        float lift = face == GLAD ? 0.008f : 0, tilt = face == SAD || face == HURT ? 0.014f : face == EFFORT ? -0.012f : 0;
        cut(CUT * 0.85f, line, ex - 0.034f, ey + 0.026f + lift - tilt, ex - 0.002f, ey + 0.040f + lift, ex + 0.028f, ey + 0.030f + lift + tilt);
        cut(CUT * 0.7f, line, 0.106f, -0.026f, 0.112f, -0.020f, 0.120f, -0.020f);
        float up = face == GLAD ? 0.020f : face == SAD || face == HURT ? -0.018f : 0.004f;
        if (who == GIRL || who == YOUTH) cut(CUT * 0.85f, line, 0.112f, -0.059f, 0.092f, -0.060f, 0.070f, -0.056f + up);
        else cut(CUT * 0.85f, line, 0.112f, -0.056f, 0.095f, -0.057f, 0.080f, -0.054f + up * 0.6f);
        if (who == OLD) {
            cut(CUT * 0.6f, line, 0.085f, 0.062f, 0.065f, 0.066f, 0.045f, 0.060f);
            cut(CUT * 0.6f, line, 0.020f, 0.012f, 0.012f, 0.004f, 0.018f, -0.008f);
        }
    }

    /** Long hair that trails in the air. */
    private void locks() {
        float sway = (float) Math.sin(time * 2.1f) * 0.012f;
        for (int pass = 0; pass < 2; pass++) for (int i = 0; i < 4; i++) {
            float bx = -0.055f - i * 0.022f, dx = windX * 0.16f - 0.02f - i * 0.012f + sway, dy = -0.20f + windY * 0.22f + i * 0.012f;
            float w = 0.034f + (pass == 0 ? 0.018f : 0);
            float x1 = bx + dx * 0.35f, y1 = -0.06f + dy * 0.5f, x2 = bx + dx, y2 = -0.06f + dy;
            cut(w * 1.6f, pass == 0 ? hairRim : hair, bx, -0.03f, x1 - 0.012f, y1, x2 + 0.010f, y2);
        }
    }

    // ---- What the head wears -----------------------------------------------------------------------------------------------------

    /** Hats, in the order in which they are saved. */
    public static final int BAND = 0, LAUREL = 1, PILOS = 2, WIDE = 3, IVY = 4, WINGS = 5, HELMET = 6, DIADEM = 7, SHELL = 8, HORNS = 9, CREST = 10, FISH = 11, SUN = 12, OWL = 13, CROWN = 14, GOLD = 15, HATS = 16;

    private void ribbons() {
        if (hat != BAND && hat != LAUREL && hat != GOLD && hat != IVY && hat != DIADEM) return;
        int c = hat == LAUREL || hat == IVY ? red : hat == GOLD ? Look.OCHRE : hat == DIADEM ? Look.OCHRE : who == GIRL ? red : hat == BAND && bandColour != 0 ? bandColour : red;
        for (int i = 0; i < 2; i++) {
            float w = (float) Math.sin(time * 5 + i * 1.3f) * 0.018f, dx = -0.10f + windX * 0.14f + w, dy = -0.075f - i * 0.045f + windY * 0.20f;
            cut(0.024f, c, -0.118f, 0.040f, -0.128f + dx * 0.5f, 0.040f + dy * 0.35f + w, -0.122f + dx, 0.030f + dy);
        }
    }

    /** The band of a rival. */
    public int bandColour;

    private void hat(int strand) {
        int gold = Look.OCHRE, w = Look.WHITE, b = Look.BLACK;
        // Something black on black hair is edged.
        switch (hat) {
            case LAUREL: case IVY: case GOLD: {
                int c = hat == GOLD ? gold : hat == LAUREL ? 0xFF6E7F35 : w;
                cut(0.013f, c, 0.088f, 0.062f, 0.000f, 0.072f, -0.070f, 0.060f, -0.128f, 0.035f);
                for (int i = 0; i < 7; i++) {
                    float u = 0.070f - i * 0.030f, v = 0.068f - i * i * 0.0006f, a = (float) Math.atan2(fy, fx);
                    float px = hx + fx * u + tx * v, py = hy + fy * u + ty * v, up = cy >= 0 ? 1 : -1;
                    p.leaf(px, py, a + up * 0.75f, 0.058f, 0.026f, c);
                    p.leaf(px, py, a - up * 0.55f, 0.046f, 0.022f, c);
                }
                return;
            }
            case PILOS: {
                float[] s = {0.098f, 0.060f, 0.080f, 0.115f, 0.040f, 0.180f, -0.020f, 0.225f, -0.080f, 0.170f, -0.128f, 0.095f, -0.142f, 0.030f, -0.020f, 0.048f};
                on(s, 0.010f, -0.02f, 0.10f, true, b); on(s, 0, -0.02f, 0.10f, true, w);
                cut(0.018f, red, 0.094f, 0.076f, -0.020f, 0.066f, -0.138f, 0.050f);
                cut(CUT * 0.7f, b, 0.020f, 0.090f, 0.010f, 0.140f, -0.015f, 0.195f);
                return;
            }
            case WIDE: {
                float[] s = {0.200f, 0.062f, 0.120f, 0.092f, 0.070f, 0.140f, 0.010f, 0.165f, -0.060f, 0.150f, -0.120f, 0.100f, -0.215f, 0.070f, -0.110f, 0.058f, 0.000f, 0.064f, 0.100f, 0.056f};
                on(s, 0.010f, -0.01f, 0.09f, true, b); on(s, 0, -0.01f, 0.09f, true, gold);
                cut(0.016f, red, 0.098f, 0.094f, 0.000f, 0.092f, -0.110f, 0.090f);
                return;
            }
            case WINGS: {
                float[] s = {0.092f, 0.058f, 0.070f, 0.120f, 0.000f, 0.160f, -0.080f, 0.140f, -0.136f, 0.070f, -0.138f, 0.030f, -0.020f, 0.050f};
                on(s, 0.010f, -0.02f, 0.09f, true, b); on(s, 0, -0.02f, 0.09f, true, red);
                float f = (float) Math.sin(time * 9) * 0.02f;
                for (int i = 0; i < 4; i++) {
                    cut(0.040f, b, 0.000f - i * 0.018f, 0.085f, -0.055f - i * 0.026f, 0.150f - i * 0.022f + f, -0.150f - i * 0.012f, 0.215f - i * 0.045f + f * 2);
                    cut(0.024f, w, 0.000f - i * 0.018f, 0.085f, -0.055f - i * 0.026f, 0.150f - i * 0.022f + f, -0.150f - i * 0.012f, 0.215f - i * 0.045f + f * 2);
                }
                return;
            }
            case HELMET: case CREST: {
                float[] s = {0.112f, 0.052f, 0.100f, 0.110f, 0.030f, 0.165f, -0.060f, 0.155f, -0.135f, 0.080f, -0.140f, -0.020f, -0.150f, -0.120f, -0.090f, -0.125f, -0.060f, -0.040f, 0.000f, 0.020f, 0.050f, 0.048f};
                on(s, 0.010f, -0.04f, 0.07f, true, b); on(s, 0, -0.04f, 0.07f, true, hat == CREST ? w : gold);
                cut(CUT, b, 0.108f, 0.066f, 0.020f, 0.068f, -0.040f, 0.010f, -0.080f, -0.090f);
                float sway = windX * 0.05f;
                float[] c = {0.090f, 0.150f, 0.060f, 0.225f, -0.020f, 0.265f, -0.120f, 0.250f, -0.205f + sway, 0.170f, -0.240f + sway, 0.040f, -0.225f + sway, -0.080f, -0.180f, -0.020f, -0.150f, 0.080f, -0.080f, 0.165f, 0.020f, 0.180f};
                ribbon(c, hat == CREST ? red : b, hat == CREST ? b : w);
                return;
            }
            case DIADEM: case CROWN: case SUN: {
                int c = gold;
                cut(0.034f, b, 0.096f, 0.066f, 0.000f, 0.078f, -0.080f, 0.066f, -0.132f, 0.040f);
                cut(0.022f, c, 0.094f, 0.066f, 0.000f, 0.078f, -0.080f, 0.066f, -0.130f, 0.040f);
                int n = hat == DIADEM ? 1 : hat == CROWN ? 5 : 9;
                for (int i = 0; i < n; i++) {
                    float u = n == 1 ? 0.060f : 0.080f - i * 0.20f / (n - 1), v = 0.074f - Math.max(0, -u - 0.02f) * 0.2f, l = hat == SUN ? 0.13f : hat == CROWN ? 0.075f : 0.06f, lean = u * (hat == SUN ? 0.9f : 0.3f);
                    cut(hat == SUN ? 0.020f : 0.040f, b, u, v, u + lean * 0.5f, v + l * 0.5f, u + lean, v + l + 0.008f);
                    cut(hat == SUN ? 0.012f : 0.028f, c, u, v, u + lean * 0.5f, v + l * 0.5f, u + lean, v + l);
                    if (hat != SUN) blob(u + lean, v + l, 0.012f, hat == CROWN ? w : red);
                }
                return;
            }
            case SHELL: {
                float[] s = {0.080f, 0.075f, 0.105f, 0.150f, 0.070f, 0.215f, -0.010f, 0.245f, -0.090f, 0.215f, -0.130f, 0.150f, -0.105f, 0.070f, -0.010f, 0.085f};
                on(s, 0.010f, -0.01f, 0.14f, true, b); on(s, 0, -0.01f, 0.14f, true, w);
                for (int i = -2; i < 3; i++) cut(CUT, red, -0.010f + i * 0.012f, 0.090f, -0.010f + i * 0.030f, 0.160f, -0.010f + i * 0.042f, 0.228f - i * i * 0.008f);
                return;
            }
            case HORNS: {
                for (int q = 0; q < 2; q++) {
                    cut(0.052f - q * 0.022f, q == 0 ? b : w, 0.050f, 0.110f, 0.105f, 0.165f, 0.100f, 0.245f);
                    cut(0.052f - q * 0.022f, q == 0 ? b : w, -0.030f, 0.130f, -0.020f, 0.200f, -0.060f, 0.265f);
                }
                cut(0.026f, red, 0.090f, 0.066f, 0.000f, 0.080f, -0.080f, 0.066f, -0.132f, 0.040f);
                return;
            }
            case FISH: {
                float w1 = (float) Math.sin(time * 4) * 0.02f;
                float[] s = {0.150f, 0.150f, 0.090f, 0.200f, 0.000f, 0.205f, -0.090f, 0.170f, -0.170f, 0.215f + w1, -0.150f, 0.145f, -0.180f, 0.080f + w1, -0.090f, 0.110f, 0.000f, 0.090f, 0.090f, 0.100f};
                on(s, 0.010f, 0, 0.15f, false, b); on(s, 0, 0, 0.15f, false, w);
                blob(0.095f, 0.158f, 0.011f, b);
                cut(CUT, red, 0.055f, 0.195f, 0.040f, 0.150f, 0.055f, 0.105f);
                for (int i = 0; i < 3; i++) cut(CUT * 0.7f, b, 0.010f - i * 0.035f, 0.180f, -0.005f - i * 0.035f, 0.150f, 0.010f - i * 0.035f, 0.120f);
                return;
            }
            case OWL: {
                float[] s = {0.060f, 0.110f, 0.075f, 0.190f, 0.055f, 0.250f, 0.060f, 0.285f, 0.010f, 0.265f, -0.040f, 0.285f, -0.036f, 0.240f, -0.075f, 0.180f, -0.090f, 0.100f, -0.010f, 0.125f};
                on(s, 0.010f, -0.005f, 0.19f, true, b); on(s, 0, -0.005f, 0.19f, true, w);
                boolean shut = time % 4.3f < 0.15f;
                for (int i = 0; i < 2; i++) {
                    float u = 0.034f - i * 0.046f;
                    blob(u, 0.232f, 0.019f, b);
                    if (!shut) blob(u, 0.232f, 0.0125f, gold);
                    if (!shut) blob(u, 0.232f, 0.006f, b);
                }
                cut(0.014f, red, 0.013f, 0.222f, 0.016f, 0.205f);
                for (int i = 0; i < 5; i++) blob(-0.045f + i * 0.022f, 0.165f - (i % 2) * 0.022f, 0.006f, b);
                return;
            }
            default: {
                int c = bandColour != 0 ? bandColour : red;
                cut(0.030f, c, 0.092f, 0.060f, 0.000f, 0.070f, -0.080f, 0.058f, -0.134f, 0.036f);
            }
        }
    }

    /** The crest of a helmet: hairs across a curved band. */
    private void ribbon(float[] c, int col, int hairs) {
        int m = c.length / 2, half = 6;
        for (int pass = 0; pass < 2; pass++) {
            for (int i = 0; i < half; i++) {
                int o = i, q = i < 5 ? m - 1 - i : 6;
                ax[i] = hx + fx * c[o * 2] + tx * c[o * 2 + 1];
                ay[i] = hy + fy * c[o * 2] + ty * c[o * 2 + 1];
                bx[i] = hx + fx * c[q * 2] + tx * c[q * 2 + 1];
                by[i] = hy + fy * c[q * 2] + ty * c[q * 2 + 1];
            }
            if (pass == 0) p.strip(ax, ay, bx, by, half, col);
        }
        for (int i = 0; i + 1 < half; i++) for (int j = 0; j < 3; j++) {
            float t = j / 3f;
            p.line(ax[i] + (ax[i + 1] - ax[i]) * t, ay[i] + (ay[i + 1] - ay[i]) * t, bx[i] + (bx[i + 1] - bx[i]) * t, by[i] + (by[i + 1] - by[i]) * t, CUT * 0.7f, hairs);
        }
    }

    private void tail() {
        float f = cy, w = (float) Math.sin(time * 3) * 0.05f, x0 = x[Body.PELVIS] - 0.09f * f, y0 = 0.04f;
        float[] o = line(5);
        o[0] = x0; o[1] = y0; o[2] = x0 - 0.12f * f; o[3] = y0 + 0.05f; o[4] = x0 - 0.22f * f; o[5] = y0 - 0.08f + w; o[6] = x0 - 0.24f * f; o[7] = y0 - 0.28f + w; o[8] = x0 - (0.30f + w) * f; o[9] = y0 - 0.46f;
        p.stroke(o, 5, true, 0.05f, 0.13f, 0.02f, rim);
        p.stroke(o, 5, true, 0.03f, 0.10f, 0.01f, hair);
    }

    private void fin(int a, int n) {
        float dx = x[a] - x[n], dy = y[a] - y[n], an = (float) Math.atan2(dy, dx), f = cy >= 0 ? -1 : 1;
        for (int i = 0; i < 3; i++) p.leaf(x[n] + dx * (0.45f + i * 0.13f) , y[n] + dy * (0.45f + i * 0.13f), an + f * (0.9f - i * 0.12f), 0.17f - i * 0.03f, 0.05f, red);
    }
}
