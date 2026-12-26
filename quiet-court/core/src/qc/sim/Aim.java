package qc.sim;

/** Finds the launch velocity that lands the ball on a chosen spot. */
public final class Aim {
    private final Ball b = new Ball();

    /** Flies to the first bounce and returns the distance covered. The landing spot is left in b. */
    private float fly(Ball start, float vx, float vy, float vz, Surface s) {
        b.set(start);
        b.vx = vx; b.vy = vy; b.vz = vz;
        b.ghost = true;
        b.netGap = -9;
        for (int i = 0; i < 700; i++) if (b.step(s) == Ball.BOUNCE) break;
        return len(b.x - start.x, b.z - start.z);
    }

    /**
     * Sets out's velocity so it leaves from its current position and lands on (tx, tz). The pace (horizontal launch
     * speed) is a wish: when the ball would not clear the net by margin, it is slowed until it does. Returns the
     * pace used.
     */
    public float solve(Ball out, float tx, float tz, float pace, float margin, Surface s) {
        float dist = len(tx - out.x, tz - out.z);
        float want = (float) Math.atan2(tx - out.x, tz - out.z);
        for (int tries = 0; tries < 40; tries++) {
            float ang = want;
            for (int pass = 0; pass < 3; pass++) {
                float sx = (float) Math.sin(ang) * pace, sz = (float) Math.cos(ang) * pace;
                float lo = -pace * 0.7f, hi = pace * 1.2f + 14f, vy = 0;
                for (int i = 0; i < 15; i++) {
                    vy = (lo + hi) * 0.5f;
                    if (fly(out, sx, vy, sz, s) < dist) lo = vy; else hi = vy;
                }
                out.vx = sx; out.vy = vy; out.vz = sz;
                if (out.curl == 0) break;
                float err = want - (float) Math.atan2(b.x - out.x, b.z - out.z);
                if (err > Math.PI) err -= 6.2831853f;
                if (err < -Math.PI) err += 6.2831853f;
                if (Math.abs(err) < 0.002f) break;
                ang += err;
            }
            if (b.netGap >= margin || pace < 7f) break;
            pace *= 0.95f;
        }
        return pace;
    }

    private static float len(float a, float c) {
        return (float) Math.sqrt(a * a + c * c);
    }
}
