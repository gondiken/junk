package far.sim;

/**
 * A football as it really behaves: pushed back by the air, curved and lifted by its spin, slowed by grass, thrown back by the
 * posts and caught by the net. Distances in metres; x is to the right, y up, and the goal line is z = 0 with the pitch in front (z > 0).
 */
public final class Ball {
    public static final float DT = 1f / 120, R = 0.11f, GRAV = 9.81f;
    /** Goal: inner half width and height; post radius. */
    public static final float GW = 3.66f, GH = 2.44f, POST = 0.06f;
    /** Depth of the net at the ground and at the bar. */
    public static final float DEEP = 1.9f, DEEP_TOP = 1.0f;
    /** The painted field: the middle of the touchlines, the goal line at the other end, and half the width of a line. */
    public static final float SIDE = 30, LONG = 96, PAINT = 0.075f;
    /** Out of play: the whole of the ball over the whole of a line, on the ground or in the air. The only place where this is decided. */
    public static boolean out(float x, float z) { return Math.abs(x) > SIDE + PAINT + R || z < -PAINT - R || z > LONG + PAINT + R; }
    public float x, y, z, vx, vy, vz;
    /** How fast the path turns to the left (radians a second), and upward pull as a share of speed; both come from spin. */
    public float turn, rise;
    /** Speed of the surface where it meets the ground, for skidding and rolling. */
    public float roll;
    public boolean in, wood, bounced, rolling;
    /** Passes through the goal frame; used while working out how to strike it. */
    boolean ghost;

    /** Drag falls sharply once the air behind a fast ball becomes turbulent. */
    private static float drag(float v) {
        float u = Math.max(0, Math.min(1, (v - 9) / 6));
        return 0.053f * (0.44f - 0.23f * u * u * (3 - 2 * u));
    }

    public void step() {
        wood = bounced = false;
        float h2 = vx * vx + vz * vz, h = (float) Math.sqrt(h2), v = (float) Math.sqrt(h2 + vy * vy), d = drag(v) * v;
        rolling = y <= R + 0.004f && Math.abs(vy) < 0.55f;
        float ax = -d * vx, ay = -GRAV - d * vy + rise * h, az = -d * vz;
        float t = turn * (rolling ? 0.75f : 1);
        ax += t * vz; az -= t * vx;
        if (rolling) {
            y = R; vy = ay = 0;
            // Grass: a sliding ball is held back hard until it rolls, then only a little.
            float g = roll < h * 0.95f ? 2.6f : 0.95f;
            roll = Math.min(h, roll + 14 * DT);
            float k = h > g * DT ? g / h : 1 / DT;
            ax -= vx * k; az -= vz * k;
            turn *= 1 - 0.5f * DT;
        }
        vx += ax * DT; vy += ay * DT; vz += az * DT;
        float px = x, py = y, pz = z;
        x += vx * DT; y += vy * DT; z += vz * DT;
        if (!ghost && pz > -0.3f && z < 0.4f && Math.abs(x) < 4.3f && y < 3.1f) frame(px, py, pz);
        if (y < R && vy < 0) {
            float fall = -vy, slip = (float) Math.sqrt(vx * vx + vz * vz) - roll, f = Math.min(0.42f * 1.6f * fall, 0.4f * Math.abs(slip)) * Math.signum(slip), s = (float) Math.sqrt(vx * vx + vz * vz);
            y = R;
            vy = fall < 0.9f ? 0 : fall * (0.64f - 0.008f * fall);
            if (s > 0.01f) { float k = Math.max(0, s - f) / s; vx *= k; vz *= k; }
            roll += f * 1.5f;
            bounced = fall > 0.9f;
            turn *= 0.6f; rise = 0;
        }
        // A goal: the whole of the ball over the whole of the line, between the posts at that moment.
        if (!in && z < -PAINT - R && pz >= -PAINT - R) { float q = (pz + PAINT + R) / (pz - z); if (Math.abs(px + (x - px) * q) < GW && py + (y - py) * q < GH) in = true; }
        if (in) net(); else if (z < 0) behind(px, py, pz);
        // The low fence along the sides.
        if (y < 1.1f && x * vx > 0 && Math.abs(x) > RAIL && Math.abs(px) <= RAIL) { x = Math.signum(x) * RAIL; vx *= -0.35f; vz *= 0.7f; }
    }

    /** Against the posts and the bar, judged along the whole step so that a fast ball cannot jump through. */
    private void frame(float px, float py, float pz) {
        float s = x < 0 ? -1 : 1;
        if (y < GH + 2 * POST + R && hit(px, pz, x, z, s * (GW + POST), 0)) {
            float nx = hx - s * (GW + POST), nz = hz, l = (float) Math.sqrt(nx * nx + nz * nz);
            x = hx; z = hz; y = py + (y - py) * hq;
            knock(nx / l, 0, nz / l);
        } else if (Math.abs(x) < GW + 2 * POST && hit(py, pz, y, z, GH + POST, 0)) {
            float ny = hx - GH - POST, nz = hz, l = (float) Math.sqrt(ny * ny + nz * nz);
            y = hx; z = hz; x = px + (x - px) * hq;
            knock(0, ny / l, nz / l);
        }
    }

    private float hx, hz, hq;

    /** Where a moving point first comes within a ball and a post of a fixed one. */
    private boolean hit(float ax, float az, float bx, float bz, float cx, float cz) {
        float dx = bx - ax, dz = bz - az, ex = ax - cx, ez = az - cz, r = R + POST, a = dx * dx + dz * dz, b = ex * dx + ez * dz, c = ex * ex + ez * ez - r * r;
        if (a < 1e-12f || b >= 0) return false;
        float q = b * b - a * c;
        if (q < 0) return false;
        hq = c <= 0 ? 0 : (-b - (float) Math.sqrt(q)) / a;
        if (hq > 1) return false;
        hx = ax + dx * hq; hz = az + dz * hq;
        return true;
    }

    /** Off the wood: most of the pace straight back, a little rubbed off along it. */
    private void knock(float nx, float ny, float nz) {
        float n = vx * nx + vy * ny + vz * nz;
        if (n > 0) return;
        float tx = vx - n * nx, ty = vy - n * ny, tz = vz - n * nz;
        vx = tx * 0.88f - n * nx * 0.68f; vy = ty * 0.88f - n * ny * 0.68f; vz = tz * 0.88f - n * nz * 0.68f;
        turn *= 0.3f; rise = 0;
        wood = true;
    }

    /** How far the net is pushed out of shape at the moment, for drawing it. */
    public float bulge;

    private void net() {
        float back = -DEEP + (DEEP - DEEP_TOP) * Math.min(1, y / GH) + R, side = GW - R, soft = 1;
        bulge = 0;
        if (z < back) {
            bulge = back - z;
            // Cord gives, takes the pace out and lets the ball drop.
            float push = 150 * bulge - 9 * vz;
            vz += Math.max(0, push) * DT;
            if (vz > 0.9f) vz = 0.9f;
            soft = 1 - 5 * DT;
        }
        if (Math.abs(x) > side) {
            float s = Math.signum(x), p = Math.abs(x) - side;
            vx -= s * (150 * p + 9 * Math.max(0, vx * s)) * DT;
            if (vx * s < -0.9f) vx = -0.9f * s;
            // Taut at the posts, and never far out even at the back.
            float most = side + Math.min(0.20f, 0.03f - 0.12f * z);
            if (Math.abs(x) > most) { x = s * most; vx *= -0.1f; }
            soft = 1 - 5 * DT;
        }
        if (y > GH - R) { y = GH - R; vy = Math.min(vy, 0) * 0.5f; soft = 0.8f; }
        // Nothing gets back out through the front.
        if (z > -0.25f && vz > 0) vz = 0;
        vx *= soft; vy *= soft; vz *= soft;
    }

    /** Off the pitch: the outside of the net, and the low fence the crowd leans on. */
    private void behind(float px, float py, float pz) {
        float w = GW + 0.05f + R;
        if (z > -DEEP && y < GH && Math.abs(px) >= w && Math.abs(x) < w) { x = Math.signum(px) * w; vx *= -0.15f; vz *= 0.6f; vy *= 0.6f; }
        if (z > -DEEP && y < GH + R && py >= GH + R - 0.01f && Math.abs(x) < GW) { y = GH + R; vy *= -0.2f; vx *= 0.9f; vz *= 0.9f; }
        // From behind, the net holds as well.
        if (z > -DEEP && z < 0 && vz > 0 && pz <= -DEEP && Math.abs(x) < w && y < GH) { z = -DEEP - 0.01f; vz *= -0.1f; vx *= 0.5f; }
        if (z < -DEEP && z < FENCE && y < 1.1f && vz < 0) { z = FENCE; vz *= -0.35f; vx *= 0.7f; }
    }

    public static final float FENCE = -4.45f;
    private static final float RAIL = 32.62f;

    void set(Ball o) { x = o.x; y = o.y; z = o.z; vx = o.vx; vy = o.vy; vz = o.vz; turn = o.turn; rise = o.rise; roll = o.roll; in = o.in; ghost = false; }

    public float speed() { return (float) Math.sqrt(vx * vx + vy * vy + vz * vz); }
}
