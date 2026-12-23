package qc.sim;

/** Ball flight: gravity, drag, spin, bounce and the net. The same step is used for play and for prediction. */
public final class Ball {
    public static final float DT = 1f / 120f;
    public static final int NONE = 0, BOUNCE = 1, NET = 2, CORD = 3;

    private static final float G = 9.81f, DRAG = 0.014f, LIFT = 0.24f, CURL = 0.13f;

    public float x, y, z, vx, vy, vz;
    /** Topspin is positive, slice negative, both within about -1..1. */
    public float spin;
    /** Sideways curl relative to the direction of travel. */
    public float curl;
    public boolean netTouched;
    /** When set, the ball passes through the net and netGap records how far above the tape it crossed. */
    public boolean ghost;
    public float netGap;

    public void set(Ball b) {
        x = b.x; y = b.y; z = b.z; vx = b.vx; vy = b.vy; vz = b.vz;
        spin = b.spin; curl = b.curl; netTouched = b.netTouched;
    }

    public float speed() {
        return (float) Math.sqrt(vx * vx + vy * vy + vz * vz);
    }

    public int step(Surface s) {
        float v = speed();
        float h = (float) Math.sqrt(vx * vx + vz * vz) + 1e-5f;
        float ux = vx / h, uz = vz / h;
        float d = DRAG * v;
        float lift = LIFT * spin * v;
        // Topspin pushes at right angles to the flight, downwards when the ball travels flat.
        float ax = -d * vx + lift * ux * vy / (v + 1e-5f) - CURL * curl * v * uz;
        float az = -d * vz + lift * uz * vy / (v + 1e-5f) + CURL * curl * v * ux;
        float ay = -G - d * vy - lift * h / (v + 1e-5f);
        vx += ax * DT;
        vy += ay * DT;
        vz += az * DT;
        float ox = x, oy = y, oz = z;
        x += vx * DT;
        y += vy * DT;
        z += vz * DT;

        if (oz != 0 && (oz > 0) != (z > 0)) {
            float t = oz / (oz - z);
            float cy = oy + (y - oy) * t, cx = ox + (x - ox) * t;
            float net = Court.netHeight(cx);
            if (ghost) {
                netGap = cy - net - Court.BALL_R;
            } else if (Math.abs(cx) < Court.NET_HALF && cy < net + Court.BALL_R) {
                netTouched = true;
                float sgn = oz > 0 ? 1 : -1;
                if (cy > net - 0.035f) {
                    vx *= 0.55f;
                    vz *= 0.42f;
                    vy = 1.3f + Math.abs(vy) * 0.2f;
                    y = net + Court.BALL_R + 0.01f;
                    spin *= 0.3f;
                    curl = 0;
                    return CORD;
                }
                x = cx;
                y = Math.max(cy, Court.BALL_R);
                z = sgn * 0.06f;
                vz = sgn * Math.abs(vz) * 0.06f;
                vx *= 0.15f;
                vy *= 0.2f;
                spin = 0;
                curl = 0;
                return NET;
            }
        }
        if (y < Court.BALL_R && vy < 0) {
            y = Court.BALL_R;
            float in = -vy;
            vy = in * s.bounce * (1f + 0.10f * spin);
            float keep = 1f - s.friction + 0.14f * spin;
            vx *= keep;
            vz *= keep;
            spin *= 0.35f;
            curl *= 0.25f;
            if (vy < 0.35f) vy = 0;
            return BOUNCE;
        }
        return NONE;
    }
}
