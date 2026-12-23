package kickabout.sim;

import kickabout.U;

/** Ball flight, bounce, roll, posts and net. */
public final class Ball {
    static final float ROLL = 4.2f, DRAG_GROUND = 0.16f, DRAG_AIR = 0.05f;
    public float x, y = Pitch.BALL_R, z, vx, vy, vz;
    /** Sideways bend: acceleration as a fraction of speed, positive turns left of travel seen from above. */
    public float curl;
    /** Set by step: strongest bounce this step, whether woodwork or net was hit. */
    public float bounced;
    public boolean hitPost, hitNet;

    public void set(float px, float py, float pz) {
        x = px; y = py; z = pz; vx = vy = vz = curl = 0;
    }

    public void copy(Ball b) {
        x = b.x; y = b.y; z = b.z; vx = b.vx; vy = b.vy; vz = b.vz; curl = b.curl;
    }

    public float speed() { return U.len(vx, vz); }

    public void step(float dt) {
        bounced = 0; hitPost = false; hitNet = false;
        float r = Pitch.BALL_R;
        boolean ground = y <= r + 0.02f && Math.abs(vy) < 0.6f;
        float sp = speed();
        if (ground) {
            y = r; vy = 0; curl *= 0.98f;
            if (sp > 1e-4f) {
                float ns = Math.max(0, sp - (ROLL + DRAG_GROUND * sp) * dt);
                vx *= ns / sp; vz *= ns / sp;
            }
        } else {
            vy -= Pitch.GRAVITY * dt;
            float k = 1 - DRAG_AIR * dt;
            vx *= k; vz *= k;
        }
        if (curl != 0 && sp > 3) {
            float ax = vz * curl * dt, az = -vx * curl * dt;
            vx += ax; vz += az;
        }
        float px = x;
        x += vx * dt; y += vy * dt; z += vz * dt;
        if (y < r) {
            y = r;
            if (vy < -0.8f) {
                bounced = -vy;
                vy = -vy * 0.58f;
                vx *= 0.86f; vz *= 0.86f; curl *= 0.5f;
            } else vy = 0;
        }
        goals(px);
    }

    private void goals(float px) {
        float s = x < 0 ? -1 : 1, ax = Math.abs(x);
        if (ax < Pitch.HL - 1 || ax > Pitch.HL + 4) return;
        float r = Pitch.BALL_R + Pitch.POST_R;
        // Uprights.
        for (int i = -1; i <= 1; i += 2) {
            float dx = x - s * Pitch.HL, dz = z - i * (Pitch.GW + Pitch.POST_R);
            float d = U.len(dx, dz);
            if (y < Pitch.GH + 0.1f && d < r && d > 1e-4f) bouncePost(dx / d, 0, dz / d, r - d);
        }
        // Crossbar.
        if (Math.abs(z) < Pitch.GW + Pitch.POST_R) {
            float dx = x - s * Pitch.HL, dy = y - (Pitch.GH + Pitch.POST_R);
            float d = U.len(dx, dy);
            if (d < r && d > 1e-4f) bouncePost(dx / d, dy / d, 0, r - d);
        }
        // Net: soft walls behind the line.
        float in = ax - Pitch.HL;
        if (in > 0.05f && y < Pitch.GH + 0.3f) {
            boolean wasIn = Math.abs(px) > Pitch.HL;
            if (Math.abs(z) < Pitch.GW) {
                float back = Pitch.GD - 0.6f * U.clamp(y / Pitch.GH, 0, 1);
                if (in > back && wasIn && in < back + 1.2f) {
                    if (Math.abs(vx) > 2) hitNet = true;
                    x = s * (Pitch.HL + back);
                    vx = -vx * 0.12f; vz *= 0.4f; vy *= 0.5f; curl = 0;
                }
                if (y > Pitch.GH - 0.12f && in < 1.4f && y < Pitch.GH) { y = Pitch.GH - 0.12f; vy = -Math.abs(vy) * 0.2f; }
                if (y >= Pitch.GH && vy < 0 && in < 1.4f) { y = Pitch.GH + 0.3f; vy = Math.abs(vy) * 0.3f; vx += s * 1.5f; }
                float side = Pitch.GW - 0.15f;
                if (Math.abs(z) > side && y < Pitch.GH - 0.1f) {
                    if (Math.abs(vz) > 2) hitNet = true;
                    z = Math.signum(z) * side;
                    vz = -vz * 0.12f; vx *= 0.5f; curl = 0;
                }
            } else if (in < Pitch.GD && Math.abs(z) < Pitch.GW + 0.35f) {
                if (Math.abs(vz) > 2) hitNet = true;
                z = Math.signum(z) * (Pitch.GW + 0.35f);
                vz = -vz * 0.15f; vx *= 0.6f;
            }
        }
    }

    private void bouncePost(float nx, float ny, float nz, float push) {
        x += nx * push; y += ny * push; z += nz * push;
        float d = vx * nx + vy * ny + vz * nz;
        if (d < 0) {
            if (d < -2) hitPost = true;
            vx -= 1.62f * d * nx; vy -= 1.62f * d * ny; vz -= 1.62f * d * nz;
            curl = 0;
        }
    }

    /** Starting speed for a ground pass that covers d and arrives at about va. */
    static float groundSpeed(float d, float va) {
        float v = va;
        for (int i = 0; i < 3; i++) v = U.sqrt(va * va + 2 * (ROLL + DRAG_GROUND * (v + va) * 0.5f) * d);
        return v;
    }

    /** Travel time of a ground pass started at v0 over d, or 99 when it stops short. */
    static float groundTime(float v0, float d) {
        float a = ROLL + DRAG_GROUND * v0 * 0.8f;
        float q = v0 * v0 - 2 * a * d;
        return q <= 0 ? 99 : (v0 - U.sqrt(q)) / a;
    }
}
