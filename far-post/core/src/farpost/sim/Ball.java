package farpost.sim;

import farpost.U;

/** A football in the air and on the grass. Curl and dip are sideways and downward pulls (m/s² at 25 m/s). */
public final class Ball {
    public static final float DT = 1 / 240f, G = 9.81f, DRAG = 0.0085f;
    public float x, y, z, vx, vy, vz, curl, dip;
    /** Spin for drawing: axis times radians a second. */
    public float wx, wy, wz;
    public boolean bounced;
    /** Speed of the last landing, or 0. */
    public float landed;

    public void set(Ball b) {
        x = b.x; y = b.y; z = b.z; vx = b.vx; vy = b.vy; vz = b.vz; curl = b.curl; dip = b.dip; bounced = b.bounced;
        wx = b.wx; wy = b.wy; wz = b.wz;
    }

    public void place(float px, float pz) { x = px; y = Goal.BALL; z = pz; vx = vy = vz = curl = dip = wx = wy = wz = 0; bounced = false; }

    public float speed() { return U.sqrt(vx * vx + vy * vy + vz * vz); }

    public void step() {
        landed = 0;
        float v = speed();
        boolean rolling = y <= Goal.BALL + 0.004f && Math.abs(vy) < 0.35f;
        float ax = -DRAG * v * vx, ay = -G - DRAG * v * vy, az = -DRAG * v * vz;
        if (rolling) {
            y = Goal.BALL; vy = 0; ay = 0;
            float h = U.len(vx, vz), f = 1.1f;
            if (h > 0.02f) { ax -= vx / h * f; az -= vz / h * f; } else { vx = vz = 0; ax = az = 0; }
            wx = vz / Goal.BALL; wz = -vx / Goal.BALL; wy *= 0.99f;
        }
        float h = U.len(vx, vz);
        if (h > 0.5f) {
            // Positive curl bends the ball towards the kicker's right.
            float k = Math.min(1.35f, v / 25f);
            ax += -vz / h * curl * k; az += vx / h * curl * k;
            if (!rolling) ay -= dip * k;
        }
        vx += ax * DT; vy += ay * DT; vz += az * DT;
        x += vx * DT; y += vy * DT; z += vz * DT;
        if (y < Goal.BALL && vy < 0) {
            y = Goal.BALL;
            landed = -vy;
            vy = landed > 0.6f ? landed * 0.58f : 0;
            vx *= 0.86f; vz *= 0.86f;
            curl *= 0.45f; dip = 0; bounced = true;
        }
    }

    /** Bounce off something: n is the surface direction, e how lively it is, grip how much sideways speed is lost. */
    public void bounce(float nx, float ny, float nz, float e, float grip) {
        float d = vx * nx + vy * ny + vz * nz;
        if (d >= 0) return;
        float tx = vx - d * nx, ty = vy - d * ny, tz = vz - d * nz;
        vx = tx * (1 - grip) - d * e * nx; vy = ty * (1 - grip) - d * e * ny; vz = tz * (1 - grip) - d * e * nz;
        curl *= 0.25f; dip *= 0.25f;
        wx = -wx * 0.5f + vz * 3; wz = -wz * 0.5f - vx * 3; wy *= 0.5f;
    }
}
