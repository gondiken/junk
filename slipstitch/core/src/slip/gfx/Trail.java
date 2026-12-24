package slip.gfx;

import slip.sim.Course;
import slip.sim.Skier;
import slip.sim.U;

/** The line of thread one skier has sewn into the mountain. */
public final class Trail {
    /** x, y, z, dir x, dir z, metres along, skid, strength, height of the snow under both edges */
    public static final int F = 10;
    /** Half as wide as a pair of skis stands. */
    static final float HALF = 0.46f;
    public float[] p = new float[F * 512];
    public int n;
    private float along;

    public void clear() { n = 0; along = 0; }

    public void step(Skier s, Course c) {
        if (s.state == Skier.STAND) return;
        int o = (n - 1) * F;
        float dx = n == 0 ? 1 : s.x - p[o], dz = n == 0 ? 0 : s.z - p[o + 2], d = U.sqrt(dx * dx + dz * dz);
        if (n > 0 && d < 0.55f) return;
        if ((n + 1) * F > p.length) p = java.util.Arrays.copyOf(p, p.length * 2);
        o = n * F;
        if (n > 0) along += d;
        p[o] = s.x;
        p[o + 1] = s.y;
        p[o + 2] = s.z;
        p[o + 3] = U.sin(s.heading);
        p[o + 4] = U.cos(s.heading);
        p[o + 5] = along;
        p[o + 6] = U.sat(s.skid * 1.5f);
        p[o + 7] = s.air || s.state == Skier.TUMBLE ? 0 : 1;
        float px = p[o + 4] * HALF, pz = -p[o + 3] * HALF;
        p[o + 8] = World.snow(c, s.x - px, s.z - pz);
        p[o + 9] = World.snow(c, s.x + px, s.z + pz);
        n++;
    }
}
