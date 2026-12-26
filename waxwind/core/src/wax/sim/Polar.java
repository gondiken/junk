package wax.sim;

/** How fast the boat settles for each angle to the wind and wind speed, found by sailing it. */
public final class Polar {
    private Polar() { }

    /** How far the boat slides below its heading when it climbs the wind. */
    public static final float LEEWAY = 0.07f;
    private static final int A = 91, W = 13;
    private static final float[][] SPEED = new float[W][A];
    private static final float[] UP = new float[W], DOWN = new float[W], UP_MADE = new float[W], DOWN_MADE = new float[W];

    static {
        for (int w = 0; w < W; w++) {
            float air = w + 1;
            for (int a = 0; a < A; a++) {
                float h = a * 2 * U.PI / 180, v = 2;
                for (int i = 0; i < 260; i++) {
                    // Wind from the north at the given speed, hull along h.
                    float ax = -U.sin(h) * v, ay = -air - U.cos(h) * v, f2 = ax * ax + ay * ay;
                    float felt = U.wrap((float) Math.atan2(-ax, -ay) - h);
                    float skim = 1.10f - 0.24f * U.step(4.5f, 8f, v), d = Boat.drive(felt);
                    v = Math.max(0, v + (0.034f * (f2 * d - skim * v * v) - 0.02f * v - Boat.spray(v)) * 0.1f);
                }
                SPEED[w][a] = v;
                float made = v * U.cos(h);
                if (made > UP_MADE[w]) { UP_MADE[w] = made; UP[w] = h; }
                if (-made > DOWN_MADE[w]) { DOWN_MADE[w] = -made; DOWN[w] = h; }
            }
        }
    }

    private static float along(float[] t, float air) {
        float q = U.clamp(air - 1, 0, W - 1.001f);
        int i = (int) q;
        return U.mix(t[i], t[i + 1], q - i);
    }

    /** Best angle to the wind for climbing it, a little wide so the sail keeps drawing. */
    public static float up(float air) { return along(UP, air) + 0.01f; }
    public static float down(float air) { return along(DOWN, air); }

    public static float speed(float angle, float air) {
        float q = U.clamp(U.abs(U.wrap(angle)) / (U.PI / 90), 0, A - 1.001f), r = U.clamp(air - 1, 0, W - 1.001f);
        int i = (int) q, j = (int) r;
        return U.mix(U.mix(SPEED[j][i], SPEED[j][i + 1], q - i), U.mix(SPEED[j + 1][i], SPEED[j + 1][i + 1], q - i), r - j);
    }

    /** Seconds to sail (dx, dy) in an even wind from the given angle, tacking or gybing where that is quicker. */
    public static float time(float dx, float dy, float from, float air) {
        float d = U.sqrt(dx * dx + dy * dy);
        if (d < 0.01f) return 0;
        // A little is always lost sideways.
        float a = U.abs(U.wrap((float) Math.atan2(dx, dy) - from)), u = up(air) + LEEWAY, w = down(air);
        if (a < u) return zigzag(d, a, u, air);
        if (a > w) return zigzag(d, U.PI - a, U.PI - w, air);
        return d / Math.max(0.3f, speed(a, air));
    }

    private static float zigzag(float d, float a, float u, float air) {
        // Two legs at plus and minus u that add up to d at angle a.
        float s = U.sin(2 * u), p = d * U.sin(u + a) / s, q = d * U.sin(u - a) / s;
        boolean up = u == up(air) + LEEWAY;
        // Changing sides costs time too, unless there is hardly a second leg.
        return (p + q) / Math.max(0.3f, speed(up ? u - LEEWAY : U.PI - u, air)) + (up ? 2.4f : 0.8f) * U.sat(Math.min(p, q) / 8);
    }
}
