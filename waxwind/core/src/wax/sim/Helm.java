package wax.sim;

/** Turns a pointing finger into a course. Pointing too near the wind sails as close to it as the boat can. */
public final class Helm {
    private Helm() { }

    /** The boat makes for the direction h; what the finger asks for within the dead arc picks a side of the wind. */
    public static void point(Boat b, float h) {
        // Rightward of the wind's eye means sailing with the wind over the left side.
        float off = U.wrap(h - b.airFrom), up = Polar.up(b.airSpeed);
        if (U.abs(off) < up) {
            int now = b.hug != 0 ? b.hug : U.wrap(b.airFrom - b.heading) > 0 ? 1 : -1;
            // Near the middle the boat stays on the side it is on, so a resting finger never makes it dither.
            boolean clear = U.abs(off) > 0.10f;
            close(b, clear ? (off < 0 ? 1 : -1) : now);
        } else {
            b.hug = 0;
            b.aim = U.wrap(h);
        }
    }

    /** As close to the wind as the boat can, with the wind over the given side. */
    public static void close(Boat b, int side) {
        b.hug = side;
        b.aim = b.airFrom - side * Polar.up(b.airSpeed);
    }

    /** With no hand on the glass for a while the sailor makes for the gate alone, straight and without cunning. */
    public static void alone(Race r, Boat b) {
        Course.Gate g = r.next(b);
        if (g != null) point(b, (float) Math.atan2(g.x - b.x, g.y - b.y));
    }

    /** Pointing roughly at the next gate, within reach, means through it: the course is drawn towards the opening. */
    public static float into(Race r, Boat b, float h, float reach) {
        Course.Gate g = r.next(b);
        if (g == null || r.holds(b)) return h;
        float room = g.half - 2.5f, al = U.clamp(g.along(b.x, b.y), -room, room);
        float best = 9;
        for (float k = -room; k <= room; k += room / 4) {
            float e = U.wrap((float) Math.atan2(g.x + g.ux * k - b.x, g.y + g.uy * k - b.y) - h);
            if (U.abs(e) < U.abs(best)) best = e;
        }
        return U.abs(best) < reach ? h + best : h;
    }
}
