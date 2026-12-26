package qc.game;

import qc.sim.Shot;

/** One finger on the court: works out whether it is a tap or a swipe, and what shot a swipe asks for. */
public final class Gesture {
    private static final int N = 24;
    private final float[] x = new float[N], y = new float[N];
    private final double[] t = new double[N];
    private int n;
    public boolean active;
    public int id = -1;
    public float startX, startY, curX, curY;
    public double startT, curT;
    public boolean swipe;
    /** Set once this finger's quick press has already moved the player. */
    public boolean moved;
    private float peak, bend;
    private float unit = 1;
    /** Finger speeds, in points per millisecond, that ask for the slowest and the hardest stroke. */
    private static final float SLOW = 0.3f, FAST = 3.2f;

    /** Positions are in pixels, unit is pixels per density-independent point, time is in seconds. */
    public void down(int id, float px, float py, double time, float unit) {
        this.id = id;
        this.unit = unit;
        active = true;
        swipe = false;
        moved = false;
        n = 0;
        peak = 0;
        bend = 0;
        startX = curX = px;
        startY = curY = py;
        startT = curT = time;
        add(px, py, time);
    }

    private void add(float px, float py, double time) {
        if (n == N) {
            System.arraycopy(x, 1, x, 0, N - 1);
            System.arraycopy(y, 1, y, 0, N - 1);
            System.arraycopy(t, 1, t, 0, N - 1);
            n--;
        }
        x[n] = px; y[n] = py; t[n] = time;
        n++;
    }

    public void move(float px, float py, double time) {
        // A finger that rested says nothing meanwhile: its speed counts from when it started to move
        if (time - t[n - 1] > 0.05) add(curX, curY, time - 0.02);
        curX = px;
        curY = py;
        curT = time;
        add(px, py, time);
        if (length() > 15) swipe = true;
        // Speed over roughly the last 60 ms, in points per millisecond.
        int i = n - 1;
        while (i > 0 && time - t[i] < 0.06) i--;
        double dt = time - t[i];
        if (dt > 0.012) {
            float dx = px - x[i], dy = py - y[i];
            peak = Math.max(peak, (float) (Math.sqrt(dx * dx + dy * dy) / unit / (dt * 1000)));
        }
        // How far the path bows away from the straight line, relative to its length.
        float ex = curX - startX, ey = curY - startY, l = (float) Math.sqrt(ex * ex + ey * ey);
        if (l > 40 * unit) {
            float m = 0;
            for (int k = 0; k < n; k++) {
                float d = ((x[k] - startX) * ey - (y[k] - startY) * ex) / l;
                if (Math.abs(d) > Math.abs(m)) m = d;
            }
            bend = m / l;
        }
    }

    public float length() {
        float dx = curX - startX, dy = curY - startY;
        return (float) Math.sqrt(dx * dx + dy * dy) / unit;
    }

    /** True once the swipe is long enough to stand for a shot. */
    public boolean usable() {
        return swipe && length() > 24;
    }

    private static float clamp(float v, float a, float b) {
        return v < a ? a : v > b ? b : v;
    }

    /**
     * Fills in the shot. The direction of the swipe is the direction of the ball, its length sets the depth, its speed
     * the pace, and a bowed path bends the flight. A swipe towards the player plays a slice.
     * strength: 0.75..1.3, how much a swipe counts for. safe keeps the aim inside the lines.
     */
    public void toShot(Shot s, float fromX, float strength, boolean safe) {
        float dx = curX - startX, dy = startY - curY;
        boolean slice = dy < 0 && Math.abs(dy) > Math.abs(dx) * 0.7f;
        dy = Math.max(Math.abs(dy), Math.abs(dx) * 0.35f + 1e-3f);
        float tan = clamp(dx / dy, -2.4f, 2.4f);
        float len = length() * strength;
        float pace = clamp((peak * strength - SLOW) / (FAST - SLOW), 0, 1);
        float depth = 2.6f + 8.0f * clamp((len - 36) / 135, 0, 1.12f);
        if (pace > 0.45f) depth = Math.max(depth, 6.5f);
        float x = fromX + 9.5f * tan * (0.55f + 0.45f * (depth + 11) / 21.5f);
        if (safe) {
            x = clamp(x, -3.65f, 3.65f);
            depth = Math.min(depth, 10.6f);
        } else {
            x = clamp(x, -5.6f, 5.6f);
            depth = Math.min(depth, 12.4f);
        }
        if (active) {
            // The finger is still moving: a slow swipe is on its way to being a long one, and a short one is not over yet
            depth = Math.max(depth, 8.6f);
            if (len < 75) pace = Math.max(pace, 0.3f);
        }
        if (slice) pace = Math.min(pace, 0.4f);
        float c = Math.abs(bend) < 0.07f ? 0 : clamp(bend * 4.5f, -1, 1);
        s.set(x, -depth, pace, c, slice);
    }

    /** The same swipe read as a serve into the box on the xSign side. */
    public void toServe(Shot s, float fromX, int xSign, float strength, boolean safe) {
        float dx = curX - startX, dy = Math.max(1e-3f, Math.abs(startY - curY));
        dy = Math.max(dy, Math.abs(dx) * 0.4f);
        float tan = clamp(dx / dy, -2, 2);
        float pace = clamp((peak * strength - 0.35f) / 2.35f, 0, 1);
        float len = length() * strength;
        // Straight up aims at the middle of the box; leaning the swipe finds the corners.
        float x = xSign * 2.05f + tan * 5.2f;
        float depth = 3.6f + 2.2f * clamp((len - 40) / 110, 0, 1.15f);
        if (safe) {
            x = xSign * clamp(x * xSign, 0.45f, 3.7f);
            depth = Math.min(depth, 5.75f);
        }
        float c = Math.abs(bend) < 0.07f ? 0 : clamp(bend * 4.5f, -1, 1);
        s.set(x, -depth, pace, c, false);
    }
}
