package far.sim;

/**
 * The whole path of the ball after a touch, worked out in advance as if nobody were in the way: find the strike that sends a real
 * ball where the line was drawn, then let it run. The line on screen, the players and the ball all use this one path.
 */
public final class Flight {
    public static final int RATE = 60, MAX = 300;
    public static final float DT = 1f / RATE, R = Ball.R, GRAV = Ball.GRAV, GW = Ball.GW, GH = Ball.GH, POST = Ball.POST;
    public final float[] x = new float[MAX], y = new float[MAX], z = new float[MAX];
    /** Steps filled; step where the drawn line ends; step the ball goes in, leaves the pitch or strikes the frame (-1 = never). */
    public int n, end, goal, out, frame;
    public float length;
    /** Speed off the boot. */
    public float speed;
    /** Shares of the full pace and bend that this touch allows; see Touch. */
    public float ease = 1, curl = 1;
    /** Off the head, which can only do so much. */
    public boolean head;
    private final Ball b = new Ball();

    /** Longest bow at the middle that spin can give over a distance, by kind of touch. */
    public static float maxBend(float len, Kick k, boolean high, Boots s) {
        float t = k.shot ? len / (pace(len, k, high, s) * 0.80f) : k.lift ? 0.55f + 0.052f * len : len / Math.max(7, 0.72f * ground(len));
        float a = k.shot || k.lift ? 11 : 3.6f;
        return Math.min(0.15f * len, a * t * t / 8 * s.bend / Boots.PLAIN.bend);
    }

    /** Speed for a pass along the ground so that it arrives firm but playable. */
    private static float ground(float len) {
        float v = 7.6f + 0.13f * len, k = 0.0135f, c = 1.25f / k;
        return (float) Math.sqrt((v * v + c) * Math.exp(2 * k * len) - c);
    }

    private static float pace(float len, Kick k, boolean high, Boots s) {
        float top = s.shot * 1.29f;
        if (high) return Math.min(top, 14.5f);
        return k.lift ? Math.min(top * 0.80f, 14 + 0.46f * len) : Math.min(top, 19 + 0.70f * len);
    }

    public void build(float x0, float y0, float z0, Kick k, Boots boots) {
        n = 0; goal = out = frame = -1;
        boolean high = head, air = k.shot || k.lift || y0 > 0.9f;
        float tx = k.tx, tz = k.shot ? 0 : k.tz, ty = k.shot ? Math.max(R, k.ty) : R, dx = tx - x0, dz = tz - z0, far = (float) Math.sqrt(dx * dx + dz * dz), len = Math.max(0.6f, far);
        // A place right under the ball still has to lie in some direction.
        if (far < 0.01f) { dx = 0; dz = -1; } else { dx /= far; dz /= far; }
        length = len;
        float lim = maxBend(len, k, high, boots) * curl, bend = Math.max(-lim, Math.min(lim, k.bend)), full = 8 * bend / len;
        float hard = lim > 0 ? Math.abs(bend) / lim : 0, s, up = 0, t;
        float rise = k.shot ? k.lift ? -0.13f : 0.03f : k.lift ? 0.08f : 0;
        if (k.shot) {
            s = pace(len, k, high, boots) * (1 - 0.16f * hard) * ease;
            t = len / (0.88f * s);
            up = (ty - y0) / t + 0.5f * (GRAV - rise * s) * t;
        } else if (air) {
            // Steeper for short balls, flatter for long ones.
            float a = y0 > 0.9f && !k.lift ? 0.05f : Math.max(0.46f, 0.78f - 0.012f * len), drop = y0 - R, c = (float) Math.tan(a);
            s = (float) Math.sqrt(GRAV * len * len / (2 * Math.max(0.2f, len * c + drop))) * (1 + 0.006f * len);
            up = s * c; t = len / s;
        } else { s = ground(len) * (1 - 0.30f * (1 - ease)); t = len / (0.8f * s); }
        // Grass holds back some of the spin.
        if (!air) full *= 1.5f;
        // However short the ball, nobody spins it faster than this.
        float yaw = Math.max(-1.2f, Math.min(1.2f, full / 2)), turn = Math.max(-SPIN, Math.min(SPIN, full / t));
        b.ghost = true;
        // A few goes at it, each correcting what the last one missed by.
        for (int go = 0; go < 5; go++) {
            aim(x0, y0, z0, dx, dz, s, yaw, up, turn, rise, air);
            float px = x0, py = y0, pz = z0, along = 0, last = 0;
            int i = 0;
            for (; i < 600; i++) {
                px = b.x; py = b.y; pz = b.z; last = along;
                b.step();
                along = (b.x - x0) * dx + (b.z - z0) * dz;
                if (along >= len || !k.shot && air && b.bounced || b.in) break;
                if (i > 20 && b.vx * dx + b.vz * dz < 0.3f) break;
            }
            float q = along > len && along > last ? (len - last) / (along - last) : 1, ex = px + (b.x - px) * q - x0, ez = pz + (b.z - pz) * q - z0, ey = py + (b.y - py) * q, side = -ex * dz + ez * dx, got = Math.max(0.5f, (i + q) * Ball.DT), run = Math.min(len, ex * dx + ez * dz);
            float missY = 0, missL = 0;
            if (k.shot) { missY = ty - ey; up += missY / got; }
            else if (air) {
                missL = b.bounced ? len - run : -(ey - R) / Math.max(0.4f, -b.vy / Math.max(1, Math.abs(b.vx * dx + b.vz * dz)));
                float g = Math.max(0.75f, Math.min(1.3f, 1 + 0.55f * missL / len));
                s *= g; if (up > 0) up *= g;
            } else if (run < len * 0.98f) s *= 1.08f;
            yaw -= side / len;
            yaw = Math.max(-1.5f, Math.min(1.5f, yaw));
            s = Math.min(s, 45);
            turn = Math.max(-SPIN, Math.min(SPIN, full / got));
            if (Math.abs(side) < 0.03f && Math.abs(missY) < 0.02f && Math.abs(missL) < 0.12f) break;
        }
        speed = s;
        b.ghost = false;
        aim(x0, y0, z0, dx, dz, s, yaw, up, turn, rise, air);
        run(b, x0, z0, dx, dz, len, k.shot);
    }

    private void aim(float x0, float y0, float z0, float dx, float dz, float s, float yaw, float up, float turn, float rise, boolean air) {
        float c = (float) Math.cos(yaw), q = (float) Math.sin(yaw);
        b.x = x0; b.y = y0; b.z = z0;
        // Out to the right of the target first, then turning left onto it.
        b.vx = (dx * c - dz * q) * s; b.vz = (dz * c + dx * q) * s; b.vy = air ? up : 0;
        b.turn = turn; b.rise = rise; b.roll = air ? 0 : s; b.in = false;
    }

    /** Follows the ball until the time is up, noting what happens on the way. */
    private void run(Ball b, float x0, float z0, float dx, float dz, float len, boolean shot) {
        end = -1;
        x[0] = b.x; y[0] = b.y; z[0] = b.z; n = 1;
        while (n < MAX) {
            boolean wood = false;
            for (int i = 0; i < RATE_SUB; i++) { b.step(); wood |= b.wood; }
            x[n] = b.x; y[n] = b.y; z[n] = b.z;
            if (wood && frame < 0) frame = n;
            if (goal < 0 && out < 0) {
                if (b.in) goal = n;
                else if (b.z < -R || Math.abs(b.x) > 31.5f || b.z > 60) out = n;
            }
            if (end < 0 && ((b.x - x0) * dx + (b.z - z0) * dz >= len - (shot ? 0.02f : 0.05f) || goal >= 0 || out >= 0 || frame >= 0)) end = n;
            n++;
        }
        if (end < 0) end = Math.min(n - 1, 90);
    }

    private static final int RATE_SUB = 2;
    private static final float SPIN = 9;

    /** Puts a loose ball where this path was at a step, moving as it was. */
    public void at(int i, Ball o) {
        i = Math.max(0, Math.min(n - 1, i));
        int a = Math.max(0, i - 1);
        o.x = x[i]; o.y = y[i]; o.z = z[i];
        float k = i > a ? RATE : 0;
        o.vx = (x[i] - x[a]) * k; o.vy = (y[i] - y[a]) * k; o.vz = (z[i] - z[a]) * k;
        o.turn = o.rise = 0; o.roll = o.y < 0.13f ? (float) Math.hypot(o.vx, o.vz) : 0; o.in = goal >= 0 && i >= goal;
    }

    public float speed(int i) {
        if (i < 1) i = 1;
        if (i >= n) return 0;
        return (float) Math.hypot(x[i] - x[i - 1], z[i] - z[i - 1]) * RATE;
    }
}
