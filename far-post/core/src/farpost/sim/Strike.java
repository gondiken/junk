package farpost.sim;

import farpost.U;

/** What the kicker asks of the ball, and the search for the launch that delivers it. Curl and dip are the pulls sideways and down at 25 m/s, in m/s2. */
public final class Strike {
    /** Where the ball should cross the goal line. Below the grass means: along the ground, in that direction. */
    public float aimX, aimY, speed, curl, dip;
    public boolean low;
    public float yaw, pitch;

    private final Ball b = new Ball();

    public Strike copy() { Strike s = new Strike(); s.aimX = aimX; s.aimY = aimY; s.speed = speed; s.curl = curl; s.dip = dip; return s; }

    public static float dipFor(float speed) { return U.lerp(1.6f, 3.4f, U.clamp((speed - 17) / 13, 0, 1)); }

    /** The most a boot can spin a ball: about ten turns a second. */
    public static final float MOST = 9.5f;
    /** Slicing across the ball costs pace. */
    public static float pace(float speed, float curl) { float k = Math.min(1.2f, Math.abs(curl) / MOST); return speed * (1 - 0.17f * k * k); }

    /** Sets b on its way. */
    public void launch(Ball o) {
        float c = U.cos(pitch);
        o.vx = U.sin(yaw) * c * speed; o.vz = -U.cos(yaw) * c * speed; o.vy = U.sin(pitch) * speed;
        // Spin about the upright axis bends it sideways; topspin about the level one pulls it down.
        float per = 1 / (Ball.LIFT * 25), f = low ? speed / Goal.BALL * 0.5f : dip * per;
        o.wy = -curl * per; o.wx = o.vz / speed * f; o.wz = -o.vx / speed * f;
    }

    /** Fills hit with where a ball struck this way crosses z = plane, ignoring everything in its path. {x, y, time} */
    void cross(float x0, float z0, float plane, float[] hit) {
        b.place(x0, z0);
        launch(b);
        follow(b, plane, hit);
    }

    /** Runs c on until it crosses the plane. Time is -1 if it never does. */
    static void follow(Ball c, float plane, float[] hit) {
        for (int i = 1; i < 900; i++) {
            float px = c.x, py = c.y, pz = c.z;
            c.step();
            if (c.z <= plane) {
                float t = (pz - plane) / Math.max(1e-6f, pz - c.z);
                hit[0] = U.lerp(px, c.x, t); hit[1] = U.lerp(py, c.y, t); hit[2] = (i - 1 + t) * Ball.DT;
                return;
            }
            if (c.vz > -0.4f) break;
        }
        hit[0] = c.x; hit[1] = 0; hit[2] = -1;
    }

    /** Finds the launch angles that take the ball from (x0, z0) to the aim point. */
    public void solve(float x0, float z0) {
        float d = z0;
        yaw = U.atan2(aimX - x0, d);
        low = aimY < 0.16f;
        float[] h = new float[3];
        float t = U.len(aimX - x0, d) / (speed * 0.9f);
        yaw -= curl * t / 2 / speed;
        if (low) {
            pitch = 0.012f;
            for (int i = 0; i < 5; i++) { cross(x0, z0, 0, h); if (h[2] < 0) { speed += 3; continue; } yaw -= (h[0] - aimX) / d; }
            return;
        }
        pitch = U.clamp((aimY - 0.11f) / d + (Ball.G + dip) * t / 2 / speed, 0, 0.75f);
        float[] a = new float[3], c = new float[3];
        float e = 0.003f;
        for (int i = 0; i < 40; i++) {
            cross(x0, z0, 0, h);
            if (h[2] < 0 || b.bounced) {
                // Not enough on it to get there: lift it, and once lifting stops helping, hit it harder.
                if (pitch < 0.42f) pitch += 0.05f; else { speed += 1.5f; pitch = 0.22f; }
                continue;
            }
            float ex = aimX - h[0], ey = aimY - h[1];
            if (Math.abs(ex) < 0.004f && Math.abs(ey) < 0.004f) return;
            // Newton's method on both angles at once: a strong bend ties them together.
            yaw += e; cross(x0, z0, 0, a); yaw -= e;
            pitch += e; cross(x0, z0, 0, c); pitch -= e;
            float xa = (a[0] - h[0]) / e, ya = (a[1] - h[1]) / e, xc = (c[0] - h[0]) / e, yc = (c[1] - h[1]) / e, det = xa * yc - xc * ya;
            if (a[2] < 0 || c[2] < 0 || det < d * d * 0.12f) { speed += 1f; pitch = Math.min(pitch, 0.3f); continue; }
            yaw += U.clamp((ex * yc - ey * xc) / det, -0.15f, 0.15f);
            pitch = U.clamp(pitch + U.clamp((ey * xa - ex * ya) / det, -0.1f, 0.1f), -0.05f, 0.7f);
            if (pitch >= 0.7f) { speed += 1f; pitch = 0.45f; }
        }
    }
}
