package far.sim;

/**
 * The whole path of the ball after a touch, worked out in advance at 60 steps a second as if nobody were in the way.
 * The line on screen, the players' decisions and the ball itself all use this one path, so they can never disagree.
 */
public final class Flight {
    public static final int RATE = 60, MAX = 270;
    public static final float DT = 1f / RATE, R = 0.11f, GRAV = 9.8f;
    /** Goal: inner half width and height; post radius. */
    public static final float GW = 3.66f, GH = 2.44f, POST = 0.07f;
    public final float[] x = new float[MAX], y = new float[MAX], z = new float[MAX];
    /** Steps filled; step where the drawn line ends; step the ball goes in, leaves the pitch or hits the frame (-1 = never). */
    public int n, end, goal, out, frame;
    public float length;
    private final float[] cum = new float[65];

    /** Longest bow allowed for a distance. */
    public static float maxBend(float len, Boots b) { return len * b.bend; }

    public void build(float x0, float y0, float z0, Kick k, Boots boots) {
        n = 0; goal = out = frame = -1;
        float tx = k.tx, tz = k.shot ? 0 : k.tz, dx = tx - x0, dz = tz - z0, len = Math.max(0.5f, (float) Math.sqrt(dx * dx + dz * dz));
        float lim = maxBend(len, boots), b = Math.max(-lim, Math.min(lim, k.bend));
        // Right of the direction of travel, seen from above with x to the right and -z ahead.
        float px = -dz / len, pz = dx / len, cx = (x0 + tx) / 2 + px * b * 2, cz = (z0 + tz) / 2 + pz * b * 2;
        float lx = x0, lz = z0;
        cum[0] = 0;
        for (int i = 1; i <= 64; i++) {
            float t = i / 64f, u = 1 - t, qx = u * u * x0 + 2 * u * t * cx + t * t * tx, qz = u * u * z0 + 2 * u * t * cz + t * t * tz;
            cum[i] = cum[i - 1] + (float) Math.hypot(qx - lx, qz - lz);
            lx = qx; lz = qz;
        }
        float L = cum[64];
        length = L;
        boolean high = y0 > 0.9f;
        float T, s0, dec = 0, arc = 0, endY = R;
        if (k.shot) {
            endY = Math.max(R, k.ty);
            if (k.lift) { arc = Math.max(1.5f, Math.min(3.8f, 1.1f + 0.1f * L)); T = Math.max(1.75f * (float) Math.sqrt(2 * arc / GRAV), L / 19f); }
            else { arc = 0.12f + 0.011f * L; T = L / (high ? boots.shot * 0.72f : boots.shot); }
            T *= 1 + 0.022f * Math.max(0, L - 15);
            s0 = L / T;
        } else if (k.lift) {
            arc = Math.max(high ? 0.5f : 1.6f, Math.min(4.5f, 0.15f * L));
            T = 2 * (float) Math.sqrt(2 * arc / GRAV);
            s0 = L / T;
        } else {
            s0 = Math.max(10, Math.min(21, 8 + 0.6f * L)) * (high ? 0.8f : 1);
            dec = s0 * s0 * 0.64f / (2 * L);
            T = L / (0.8f * s0);
        }
        int seg = 0;
        float vx = 0, vy = 0, vz = 0;
        for (int i = 0; ; i++) {
            float t = i * DT;
            if (t > T || i >= MAX) { end = Math.min(i, MAX - 1); break; }
            float d = Math.min(L, s0 * t - 0.5f * dec * t * t), s = t / T;
            while (seg < 63 && cum[seg + 1] < d) seg++;
            float q = (seg + Math.min(1, (d - cum[seg]) / Math.max(1e-5f, cum[seg + 1] - cum[seg]))) / 64f, u = 1 - q;
            float h = k.shot || k.lift ? y0 + (endY - y0) * s + 4 * arc * s * (1 - s) : Math.max(R, y0 - (y0 - R) * 2.2f * s);
            if (put(u * u * x0 + 2 * u * q * cx + q * q * tx, Math.max(R, h), u * u * z0 + 2 * u * q * cz + q * q * tz)) { end = n - 1; tail(); return; }
        }
        if (n < 2) { put(tx, endY, tz); }
        vx = (x[n - 1] - x[n - 2]) * RATE; vy = k.shot || k.lift ? (y[n - 1] - y[n - 2]) * RATE : 0; vz = (z[n - 1] - z[n - 2]) * RATE;
        free(vx, vy, vz);
    }

    /** Adds a step; true once the ball has crossed the goal line. */
    private boolean put(float px, float py, float pz) {
        if (n >= MAX) return true;
        x[n] = px; y[n] = py; z[n] = pz;
        n++;
        if (n > 1 && goal < 0 && out < 0) {
            float zb = z[n - 2];
            if (zb > 0.02f && pz <= 0.02f) {
                float f = (zb - 0.02f) / Math.max(1e-5f, zb - pz), ax = x[n - 2] + (px - x[n - 2]) * f, ay = y[n - 2] + (py - y[n - 2]) * f;
                float side = Math.abs(ax) - GW - POST, top = ay - GH - POST, hit = R + POST;
                if ((Math.abs(side) < hit && ay < GH + 2 * POST) || (Math.abs(top) < hit && Math.abs(ax) < GW + 2 * POST)) { frame = n - 1; x[n - 1] = ax; y[n - 1] = ay; z[n - 1] = 0.03f; }
                else if (side < 0 && top < 0) goal = n - 1;
                else out = n - 1;
                return true;
            }
            if (Math.abs(px) > 31.5f || pz > 60) { out = n - 1; return true; }
        }
        return false;
    }

    /** What happens after the line is crossed or the frame is struck. */
    private void tail() {
        int i = n - 1;
        if (i < 1) return;
        float dt = DT, vx = (x[i] - x[i - 1]) / dt, vy = (y[i] - y[i - 1]) / dt, vz = (z[i] - z[i - 1]) / dt;
        if (frame == i) {
            // Off the wood and back into play, a little to the outside it was struck on.
            float side = Math.abs(Math.abs(x[i]) - GW - POST) < R + POST ? Math.signum(Math.abs(x[i]) - GW - POST) * Math.signum(x[i]) : 0;
            float sp = Math.max(6, Math.abs(vz));
            vx = vx * 0.4f + side * 2.5f; vz = sp * 0.34f; vy = y[i] > GH - 0.1f ? 1.5f : Math.max(0, vy * 0.4f);
        }
        free(vx, vy, vz);
    }

    private void free(float vx, float vy, float vz) {
        while (n < MAX) {
            float px = x[n - 1], py = y[n - 1], pz = z[n - 1];
            boolean ground = py <= R + 0.005f && Math.abs(vy) < 0.8f;
            float sp = (float) Math.sqrt(vx * vx + vz * vz), slow = ground ? 3.6f * DT : 0.35f * DT;
            float k = sp > slow ? (sp - slow) / sp : 0;
            vx *= k; vz *= k;
            if (ground) { vy = 0; py = R; } else vy -= GRAV * DT;
            px += vx * DT; py += vy * DT; pz += vz * DT;
            if (py < R) { py = R; vy = -vy * 0.5f; vx *= 0.8f; vz *= 0.8f; if (vy < 0.9f) vy = 0; }
            if (goal >= 0) {
                // The net takes the pace off.
                float back = -1.7f + 0.4f * py / GH;
                if (pz < back) { pz = back; vz = Math.abs(vz) * 0.08f; vx *= 0.3f; vy *= 0.3f; }
                if (Math.abs(px) > GW - R) { px = Math.signum(px) * (GW - R); vx *= -0.1f; }
                if (py > GH - R) { py = GH - R; vy = 0; }
            }
            if (put(px, py, pz) && goal != n - 1 && out != n - 1) {
                if (n >= MAX) return;
                if (frame == n - 1) { vz = Math.abs(vz) * 0.4f; vx *= 0.5f; }
            }
        }
    }

    public float speed(int i) {
        if (i < 1) i = 1;
        if (i >= n) return 0;
        return (float) Math.hypot(x[i] - x[i - 1], z[i] - z[i - 1]) * RATE;
    }
}
