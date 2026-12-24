package farpost.sim;

import farpost.Rng;
import farpost.U;

/** How a computer opponent takes a free kick. */
public final class Kicker {
    /** 0..1 each. */
    public float power = 0.5f, bend = 0.5f, aim = 0.5f;

    public Kicker() {}
    public Kicker(float power, float bend, float aim) { this.power = power; this.bend = bend; this.aim = aim; }

    /** Picks a corner and a way there that clears the wall, then misses it by a human amount. */
    public Strike choose(Kick k, Rng r) {
        Strike best = null;
        for (int i = 0; i < 24; i++) {
            Strike s = new Strike();
            float side = r.chance(0.5f) ? 1 : -1, wide = U.lerp(1.1f, 3.3f, (float) Math.sqrt(r.f()) * U.lerp(0.7f, 1, aim));
            s.aimX = side * wide; s.aimY = r.chance(0.3f) ? r.range(0.3f, 0.7f) : r.range(0.7f, 2.1f);
            s.speed = U.lerp(20.5f, 27f, power) + r.range(-1.2f, 1.8f);
            s.curl = r.range(-1, 1) * U.lerp(2.5f, 9.5f, bend); s.speed = Strike.pace(s.speed, s.curl);
            s.dip = Strike.dipFor(s.speed);
            s.solve(k.bx, k.bz);
            if (best == null) best = s;
            if (clears(k, s)) { best = s; break; }
        }
        float miss = U.lerp(0.70f, 0.42f, aim);
        best.aimX += r.gauss() * miss; best.aimY = Math.max(0.2f, best.aimY + r.gauss() * miss * 0.6f);
        return best;
    }

    static boolean clears(Kick k, Strike s) {
        if (k.wallX.length == 0) return true;
        Ball b = new Ball();
        b.place(k.bx, k.bz);
        s.launch(b);
        for (int i = 0; i < 500 && b.z > 0; i++) {
            b.step();
            for (int w = 0; w < k.wallX.length; w++)
                if (U.dist(b.x, b.z, k.wallX[w], k.wallZ[w]) < 0.45f && b.y < 1.95f + (k.wallJumps ? k.wallJump * 0.9f : 0)) return false;
        }
        return true;
    }
}
