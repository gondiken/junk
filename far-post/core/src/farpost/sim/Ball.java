package farpost.sim;

import farpost.U;

/**
 * A football: 0.43 kg, 11 cm in radius. Air slows it, spin bends it, and whatever it hits changes both its path and its spin.
 */
public final class Ball {
    public static final float DT = 1 / 240f, G = 9.81f, R = Goal.BALL;
    /** Half the air's density times the ball's cross-section, over its mass. */
    static final float AIR = 0.053f;
    /** Sideways pull for each radian a second of spin and each metre a second of speed. */
    public static final float LIFT = AIR * R;
    public float x, y, z, vx, vy, vz;
    /** Spin: axis times radians a second. */
    public float wx, wy, wz;
    public boolean bounced;
    /** Speed of the last landing, or 0. */
    public float landed;

    public void set(Ball b) {
        x = b.x; y = b.y; z = b.z; vx = b.vx; vy = b.vy; vz = b.vz; bounced = b.bounced;
        wx = b.wx; wy = b.wy; wz = b.wz;
    }

    public void place(float px, float pz) { x = px; y = R; z = pz; vx = vy = vz = wx = wy = wz = 0; bounced = false; }

    public float speed() { return U.sqrt(vx * vx + vy * vy + vz * vz); }

    /** A slow ball drags a thick wake behind it; a fast one slips through. */
    static float dragAt(float v) { return U.lerp(0.45f, 0.20f, U.smooth(7, 13, v)); }

    public void step() {
        landed = 0;
        float v = speed();
        boolean rolling = y <= R + 0.004f && Math.abs(vy) < 0.3f;
        float d = AIR * dragAt(v) * v, ax = -d * vx, ay = -G - d * vy, az = -d * vz;
        // Spin pushes the ball across its path; past a point more spin adds nothing.
        float w = U.sqrt(wx * wx + wy * wy + wz * wz), k = LIFT;
        if (w * R > 0.38f * v) k *= 0.38f * v / (w * R);
        ax += k * (wy * vz - wz * vy); ay += k * (wz * vx - wx * vz); az += k * (wx * vy - wy * vx);
        if (rolling) {
            y = R; vy = 0; ay = 0;
            float h = U.len(vx, vz);
            // Skidding first, then rolling, then the grass has it.
            float ux = vx + wz * R, uz = vz - wx * R, s = U.len(ux, uz);
            if (s > 0.15f) { float f = 4.5f * DT; vx -= ux / s * f; vz -= uz / s * f; wx += 1.5f * uz / s * f / R; wz -= 1.5f * ux / s * f / R; }
            else { wx = vz / R; wz = -vx / R; }
            if (h > 0.03f) { float f = 0.75f + 0.05f * h; ax -= vx / h * f; az -= vz / h * f; } else { vx = vz = 0; ax = az = 0; wx = wz = 0; }
            wy *= 0.985f;
        }
        vx += ax * DT; vy += ay * DT; vz += az * DT;
        x += vx * DT; y += vy * DT; z += vz * DT;
        float keep = 1 - 0.09f * DT; wx *= keep; wy *= keep; wz *= keep;
        if (y < R && vy < 0) {
            y = R;
            landed = -vy; bounced = true;
            // Turf gives more under a hard landing.
            if (landed > 0.5f) hit(0, 1, 0, U.lerp(0.64f, 0.52f, U.smooth(3, 11, landed)), 0.42f); else vy = 0;
        }
    }

    /**
     * Strikes something solid. n is the surface direction, e how lively it is, mu how much it grips.
     * Grip turns sliding into spin and spin into sliding, as it does for a hollow ball.
     */
    public void hit(float nx, float ny, float nz, float e, float mu) {
        float d = vx * nx + vy * ny + vz * nz;
        if (d >= 0) return;
        // How fast the skin of the ball is sliding over the surface: v + w x (-R n), less the part along n.
        float sx = vx - d * nx - R * (wy * nz - wz * ny), sy = vy - d * ny - R * (wz * nx - wx * nz), sz = vz - d * nz - R * (wx * ny - wy * nx);
        float s = U.sqrt(sx * sx + sy * sy + sz * sz), j = -(1 + e) * d;
        vx += j * nx; vy += j * ny; vz += j * nz;
        if (s < 1e-4f) return;
        float f = Math.min(mu * j, 0.4f * s);
        sx *= -f / s; sy *= -f / s; sz *= -f / s;
        vx += sx; vy += sy; vz += sz;
        // The same push, at the rim, on a hollow ball of inertia 2/3 m R2: r x f with r = -R n.
        float q = -1.5f / R;
        wx += q * (ny * sz - nz * sy); wy += q * (nz * sx - nx * sz); wz += q * (nx * sy - ny * sx);
    }

    /** Bodies and netting take the spin off. */
    void deaden(float keep) { wx *= keep; wy *= keep; wz *= keep; }
}
