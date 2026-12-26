package wax.sim;

/** Who must keep clear when two boats meet: wind over the left side yields, then windward, then the boat behind. */
public final class Rules {
    private Rules() { }

    /** True when a must keep clear of b. */
    public static boolean yields(Boat a, Boat b) {
        boolean ra = U.wrap(a.airFrom - a.heading) > 0, rb = U.wrap(b.airFrom - b.heading) > 0;
        // The wind over the right side has right of way.
        if (ra != rb) return !ra;
        float dx = b.x - a.x, dy = b.y - a.y;
        float ahead = dx * U.sin(a.heading) + dy * U.cos(a.heading);
        if (ahead > Boat.LENGTH) return true;
        if (ahead < -Boat.LENGTH) return false;
        // Overlapped: the one nearer the wind yields.
        return dx * U.sin(a.airFrom) + dy * U.cos(a.airFrom) < 0;
    }

    /** Seconds until two boats come closest, if that is nearer than near metres within the horizon; else -1. */
    public static float meets(Boat a, float vx, float vy, Boat b, float near, float horizon) {
        float dx = b.x - a.x, dy = b.y - a.y, wx = b.gx - vx, wy = b.gy - vy, w = wx * wx + wy * wy;
        float t = w < 0.01f ? 0 : U.clamp(-(dx * wx + dy * wy) / w, 0, horizon);
        float cx = dx + wx * t, cy = dy + wy * t;
        return cx * cx + cy * cy < near * near ? t : -1;
    }
}
