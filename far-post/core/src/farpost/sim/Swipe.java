package farpost.sim;

import farpost.U;

/** The path of one finger, turned into a kick. The ball goes where the finger finished, along the bend it drew. */
public final class Swipe {
    private static final int MAX = 256;
    public final float[] px = new float[MAX], py = new float[MAX], pt = new float[MAX];
    public int n;
    /** Length of the straight line, bend (fraction of that length, right is positive) and pace, all in screen widths. */
    public float chord, bend, pace;

    public void begin(float x, float y, float t) { n = 0; add(x, y, t); }

    public void add(float x, float y, float t) {
        if (n > 0 && U.dist(px[n - 1], py[n - 1], x, y) < 0.5f) { pt[n - 1] = Math.max(pt[n - 1], n == 1 ? t : pt[n - 1]); return; }
        if (n == MAX) { for (int i = 1; i < MAX / 2; i++) { px[i] = px[i * 2]; py[i] = py[i * 2]; pt[i] = pt[i * 2]; } n = MAX / 2; }
        px[n] = x; py[n] = y; pt[n++] = t;
    }

    public float endX() { return px[n - 1]; }
    public float endY() { return py[n - 1]; }

    /** False when it was a tap, a wobble or a drag downwards. */
    public boolean read(float width) {
        if (n < 3) return n == 2 && plain(width);
        return plain(width);
    }

    private boolean plain(float width) {
        float x0 = px[0], y0 = py[0], dx = endX() - x0, dy = endY() - y0, c = U.len(dx, dy);
        chord = c / width;
        if (chord < 0.10f || -dy < 0.35f * c) return false;
        // Twice the area between the path and the straight line, as a fraction: a steady bend of depth d covers 2/3 d.
        float area = 0, path = 0;
        for (int i = 1; i < n; i++) {
            float ax = px[i - 1] - x0, ay = py[i - 1] - y0, bx = px[i] - x0, by = py[i] - y0;
            area += (ax * by - ay * bx) / 2;
            path += U.dist(px[i - 1], py[i - 1], px[i], py[i]);
        }
        bend = -area / (c * c) * 1.5f;
        // Pace over the last two thirds, so a slow start does not spoil a quick finish.
        float from = path * 0.34f, run = 0, t0 = pt[0], seen = 0;
        for (int i = 1; i < n; i++) {
            float l = U.dist(px[i - 1], py[i - 1], px[i], py[i]);
            if (run <= from && run + l > from) { float k = (from - run) / l; t0 = U.lerp(pt[i - 1], pt[i], k); seen = path - from; }
            run += l;
        }
        pace = seen / width / Math.max(0.03f, pt[n - 1] - t0);
        return true;
    }

    /** touch scales how hard a swipe has to be: 1 is normal. */
    public Strike strike(float aimX, float aimY, float touch) {
        Strike s = new Strike();
        s.aimX = aimX; s.aimY = aimY;
        s.curl = curlFor(bend);
        s.speed = Strike.pace(speedFor(pace * touch), s.curl);
        s.dip = Strike.dipFor(s.speed);
        return s;
    }

    public static float speedFor(float pace) { return 18f + 14f * (float) Math.pow(U.clamp((pace - 0.8f) / 5.0f, 0, 1), 0.8f); }

    /** Drawing a bow to the right sends the ball out to the right and back to the left. */
    public static float curlFor(float bend) {
        float a = Math.abs(bend), k = U.clamp((a - 0.018f) / 0.17f, 0, 1);
        return -Math.signum(bend) * Strike.MOST * (float) Math.pow(k, 0.85f);
    }
}
