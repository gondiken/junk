package hoop.sim;

import hoop.M;

/** A real basketball: 24 cm across, 0.6 kg. */
public final class Ball {
    public static final float R = .12f, G = 9.81f;
    /** While bounced: how much higher it still is than the bounce, after a catch. */
    float off = Float.NaN;
    public static final int HELD = 0, DRIBBLED = 1, FREE = 2, PASSED = 3;
    public int state = FREE;
    public Man by;
    public float x, y = R, z = 6, vx, vy, vz;
    /** How it is turned: three rows, and how fast it spins about each axis. */
    public final float[] turn = {1, 0, 0, 0, 1, 0, 0, 0, 1};
    public float wx, wy, wz;
    /** What it touched since the last time somebody asked. */
    public float hitRim, hitBoard, hitFloor, hitNet;
    /** How hard the ring and the board were hit in this very step. */
    public float knockRim, knockBoard;
    /** Seconds since it left somebody's hands. */
    public float gone;
    public boolean touchedRim, touchedBoard, throughRim, bounced;
    /** How far the net is pushed: sideways, and stretched down. */
    public float netX, netZ, netY;
    private float netVx, netVz, netVy;
    /** 0 between baskets, 1 just fallen through. */
    public boolean in;

    void release(float vx, float vy, float vz) {
        state = FREE;
        this.vx = vx;
        this.vy = vy;
        this.vz = vz;
        gone = 0;
        touchedRim = touchedBoard = throughRim = bounced = in = false;
    }

    /** Moves the ball on its own. Returns true in the moment it drops through the ring. */
    boolean fly(float dt) {
        gone += dt;
        vy -= G * dt;
        float d = 1 - .012f * M.len(vx, vy, vz) * dt;
        vx *= d;
        vy *= d;
        vz *= d;
        float oy = y;
        x += vx * dt;
        y += vy * dt;
        z += vz * dt;
        board();
        rim();
        if (y < R && vy < 0) {
            y = R;
            if (vy < -.4f) hitFloor = Math.max(hitFloor, -vy);
            vy = -vy * .76f;
            if (vy < .5f) vy = 0;
            // Spin and slide trade places on the floor.
            float sx = vx - wz * -R, sz = vz + wx * -R;
            vx -= sx * .22f;
            vz -= sz * .22f;
            wz = -vx / R;
            wx = vz / R;
            bounced = true;
        }
        if (y <= R + .001f && vy == 0) { vx *= 1 - .5f * dt; vz *= 1 - .5f * dt; }
        boolean score = false;
        float dx = x, dz = z - Court.HOOP_Z, r = M.len(dx, dz);
        if (oy >= Court.RIM && y < Court.RIM && vy < 0 && r < Court.RING) { throughRim = true; in = true; }
        if (in && y < Court.RIM + .05f && y > Court.RIM - .55f) {
            // The net slows it, gathers it to the middle and swings with it.
            float k = M.smooth(Court.RIM + .02f, Court.RIM - .25f, y);
            vx += (-dx * 60 - vx * 7) * dt * k;
            vz += (-dz * 60 - vz * 7) * dt * k;
            if (vy < -2.6f) vy += (-2.6f - vy) * Math.min(1, 14 * dt * k);
            netVx += (dx * 160 - netX * 20) * dt;
            netVz += (dz * 160 - netZ * 20) * dt;
            netVy += 26 * dt * k;
            if (throughRim && y < Court.RIM - .18f) { throughRim = false; score = true; hitNet = 1; }
        } else if (in && y < Court.RIM - .55f) in = false;
        return score;
    }

    void swingNet(float dt) {
        netVx += (-netX * 90 - netVx * 5) * dt;
        netVz += (-netZ * 90 - netVz * 5) * dt;
        netVy += (-netY * 220 - netVy * 9) * dt;
        netX += netVx * dt;
        netZ += netVz * dt;
        netY += netVy * dt;
    }

    private void board() {
        float back = Court.BOARD_Z - .04f;
        if (Math.abs(x) > Court.BOARD_HALF + R || y < Court.BOARD_LOW - R || y > Court.BOARD_HIGH + R || z > Court.BOARD_Z + R || z < back - R) return;
        float px = M.clamp(x, -Court.BOARD_HALF, Court.BOARD_HALF), py = M.clamp(y, Court.BOARD_LOW, Court.BOARD_HIGH), pz = M.clamp(z, back, Court.BOARD_Z);
        float nx = x - px, ny = y - py, nz = z - pz, l = M.len(nx, ny, nz);
        if (l >= R) return;
        if (l < 1e-4f) { nx = 0; ny = 0; nz = 1; l = 1; z = Court.BOARD_Z + R; } else { nx /= l; ny /= l; nz /= l; x = px + nx * R; y = py + ny * R; z = pz + nz * R; }
        float v = vx * nx + vy * ny + vz * nz;
        if (v >= 0) return;
        hitBoard = Math.max(hitBoard, -v);
        knockBoard = Math.max(knockBoard, -v);
        touchedBoard = true;
        vx -= 1.66f * v * nx;
        vy -= 1.66f * v * ny;
        vz -= 1.66f * v * nz;
        vx *= .97f;
        vy *= .97f;
        wx *= .6f;
    }

    private void rim() {
        float dx = x, dz = z - Court.HOOP_Z, r = M.len(dx, dz);
        if (Math.abs(y - Court.RIM) > R + .02f || r > Court.RING + R + .02f) return;
        float ux = r < 1e-4f ? 1 : dx / r, uz = r < 1e-4f ? 0 : dz / r, ring = Court.RING + .010f;
        // The nearest place on the ring, a bar a centimetre thick; behind, a plate joins it to the board.
        float px = ux * ring, pz = uz * ring, nx = dx - px, ny = y - Court.RIM, nz = dz - pz, l = M.len(nx, ny, nz), reach = R + .009f;
        if (l >= reach || l < 1e-4f) return;
        nx /= l;
        ny /= l;
        nz /= l;
        x = px + nx * reach;
        y = Court.RIM + ny * reach;
        z = Court.HOOP_Z + pz + nz * reach;
        float v = vx * nx + vy * ny + vz * nz;
        if (v >= 0) return;
        hitRim = Math.max(hitRim, -v);
        knockRim = Math.max(knockRim, -v);
        touchedRim = true;
        float k = 1 + .58f * M.clamp(1.12f - .03f * -v, .7f, 1.1f);
        vx -= k * v * nx;
        vy -= k * v * ny;
        vz -= k * v * nz;
        // Backspin bites on iron and takes speed away.
        vx *= .94f;
        vz *= .94f;
        wx *= .5f;
        wz *= .5f;
    }

    /** Turns the ball by its spin. */
    void roll(float dt) {
        float a = M.len(wx, wy, wz) * dt;
        if (a < 1e-5f) return;
        float k = dt / a, ax = wx * k, ay = wy * k, az = wz * k, c = M.cos(a), s = M.sin(a), t = 1 - c;
        float[] m = {t * ax * ax + c, t * ax * ay - s * az, t * ax * az + s * ay, t * ax * ay + s * az, t * ay * ay + c, t * ay * az - s * ax, t * ax * az - s * ay, t * ay * az + s * ax, t * az * az + c}, o = new float[9];
        for (int i = 0; i < 3; i++) for (int j = 0; j < 3; j++) o[i * 3 + j] = m[i * 3] * turn[j] + m[i * 3 + 1] * turn[3 + j] + m[i * 3 + 2] * turn[6 + j];
        System.arraycopy(o, 0, turn, 0, 9);
    }

    /** The throw that would drop into the target from here at this angle, as {along, up}; the drag is small enough to make up for by hand. */
    /** Speeds along the floor and upwards that carry the ball this far and this high, air included; it comes down steeply enough to fit the ring. */
    static float[] arc(float flat, float rise, float angle) {
        float t = Math.max((float) Math.tan(angle), .95f + 2 * rise / flat);
        // From close by it also has to pass the near side of the ring on its way up.
        if (flat < 2.2f && rise > 0) { float x1 = Math.max(.12f, flat - .39f), r = x1 / flat; t = Math.max(t, (rise * (1 + r) + .05f / (1 - r)) / x1); }
        t = Math.min(6.5f, t);
        float l = M.sqrt(1 + t * t), c = 1 / l, k = Math.max(.05f, flat * t - rise);
        float v = M.sqrt(G * flat * flat / (2 * c * c * k));
        for (int n = 0; n < 8; n++) {
            float vx = v * c, vy = v * t * c, x = 0, y = 0, dt = 1 / 240f, ox = 0, oy = 0;
            for (int i = 0; i < 900; i++) {
                vy -= G * dt;
                float d = 1 - .012f * M.len(vx, vy) * dt;
                vx *= d;
                vy *= d;
                ox = x;
                oy = y;
                x += vx * dt;
                y += vy * dt;
                if (vy < 0 && y < rise) break;
            }
            float got = oy > y ? ox + (x - ox) * M.clamp((oy - rise) / (oy - y), 0, 1) : x;
            if (Math.abs(got - flat) < .004f) break;
            v *= 1 + .5f * (flat / Math.max(.1f, got) - 1);
        }
        return new float[]{v * c, v * t * c};
    }
}
