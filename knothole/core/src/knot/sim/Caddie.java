package knot.sim;

/** Works out good shots by trying them. Rivals play through it, and it sets the first aim for the person. */
public final class Caddie {
    public static final class Plan {
        public int club;
        public float dir, power, worth;
        public Plan() {}
        Plan(int c, float d, float p) { club = c; dir = d; power = p; }
    }

    private final Hole h;
    private final Ball b;
    public int tried;

    public Caddie(Hole h) {
        this.h = h;
        b = new Ball(h);
    }

    /** Strokes still to come from a place, on average. */
    public static float toGo(Hole h, float x, float z) {
        float d = (float) Math.hypot(x - h.cupX, z - h.cupZ);
        if (h.inside(1, x, z) > 0) return 1 + Math.min(1.1f, d < 1 ? 0.05f * d : 0.05f + (d - 1) * 0.075f);
        float[] g = new float[3];
        h.ground(x, z, g);
        int on = h.surface(x, z, g[0], (float) Math.hypot(g[1], g[2]));
        float lie = on == Hole.SAND ? 0.45f : on == Hole.ROUGH ? 0.2f : 0;
        return lie + way(h, x, z, 0);
    }

    private static float way(Hole h, float x, float z, int from) {
        float d = (float) Math.hypot(x - h.cupX, z - h.cupZ), best = d < 20 ? 1.75f + d * 0.025f : d < 175 ? 2.2f + d * 0.0035f : 4.2f + (d - 175) * 0.02f;
        for (int i = Math.max(1, from); i < h.route.size() - 1; i++) {
            float[] q = h.route.get(i);
            float e = (float) Math.hypot(x - q[0], z - q[1]), left = (float) Math.hypot(q[0] - h.cupX, q[1] - h.cupZ);
            if (e > 200 || left > d - 15) continue;
            best = Math.min(best, 1.05f + e * 0.0004f + way(h, q[0], q[1], i + 1));
        }
        return best;
    }

    /** Plays a shot to its end and says how many strokes the hole would then take. */
    float worth(float x, float z, float lie, int club, float dir, float power) {
        tried++;
        b.place(x, z);
        Club.hit(b, club, dir, power, lie, 1);
        while (b.moving()) b.step();
        if (b.state == Ball.SUNK) return 1;
        if (b.state == Ball.LOST) return 2 + toGo(h, b.safeX, b.safeZ);
        return 1 + toGo(h, b.x, b.z);
    }

    /** Club for a distance: the shortest that gets there. */
    public static int club(Hole h, float x, float z, float d) {
        if (h.inside(1, x, z) > -1.5f && d < 28) return Club.PUTTER;
        return d < Club.REACH[Club.WEDGE] * 0.95f ? Club.WEDGE : d < Club.REACH[Club.IRON] * 0.98f ? Club.IRON : Club.WOOD;
    }

    /** The point a sensible player would look at from here. */
    public static float[] target(Hole h, float x, float z) {
        float d = (float) Math.hypot(x - h.cupX, z - h.cupZ);
        if (d < 178) return h.route.get(h.route.size() - 1);
        float[] best = h.route.get(h.route.size() - 1);
        float score = 1e9f;
        for (int i = 1; i < h.route.size() - 1; i++) {
            float[] q = h.route.get(i);
            float e = (float) Math.hypot(x - q[0], z - q[1]), left = (float) Math.hypot(q[0] - h.cupX, q[1] - h.cupZ);
            if (e < 40 || e > 196) continue;
            if (left < score) { score = left; best = q; }
        }
        return best;
    }

    /** care: 1 quick, 2 or 3 more thorough. */
    public Plan find(float x, float z, int care) {
        float d = (float) Math.hypot(x - h.cupX, z - h.cupZ);
        Plan best = new Plan(Club.IRON, 0, 0.5f);
        best.worth = 99;
        float[] t0 = target(h, x, z), cup = {h.cupX, h.cupZ};
        float[][] aims = t0[0] == cup[0] && t0[1] == cup[1] ? new float[][]{cup} : d < 240 ? new float[][]{t0, cup} : new float[][]{t0};
        for (float[] t : aims) {
            float e = (float) Math.hypot(x - t[0], z - t[1]), dir = (float) Math.atan2(t[0] - x, z - t[1]);
            int c0 = club(h, x, z, e);
            for (int c = c0; c >= Math.max(0, c0 - 1); c--) {
                if (c0 != Club.PUTTER && c == Club.PUTTER) continue;
                float lie = Club.lie(h, x, z, c), p0 = Math.min(1, e / Club.REACH[c] / lie);
                for (float a = -2; a <= 2; a++) for (float k = c == Club.PUTTER ? 0.8f : 0.72f; k < 1.35f; k += 0.09f) {
                    if (p0 * k > 1.02f && k > 0.8f) continue;
                    attempt(best, x, z, lie, c, dir + a * (c == Club.PUTTER ? 0.03f + 0.25f / (3 + e) : 0.045f), Math.min(1, p0 * k));
                }
                if (c0 == Club.PUTTER) break;
            }
        }
        // Close under a steep bank, or with something in the way: high pitches of every strength.
        if (d < 60 && best.club != Club.PUTTER) {
            float up = (float) Math.atan2(h.cupX - x, z - h.cupZ), l = Club.lie(h, x, z, Club.WEDGE);
            for (float a = -0.12f; a < 0.13f; a += 0.06f) for (float p = 0.12f; p < 0.9f; p += 0.07f) attempt(best, x, z, l, Club.WEDGE, up + a, p);
        }
        float lie = Club.lie(h, x, z, best.club), sd = best.club == Club.PUTTER ? 0.02f : 0.02f, sp = 0.045f;
        for (int r = 0; r < care * 2; r++) {
            float bd = best.dir, bp = best.power;
            for (int i = 0; i < 8; i++) attempt(best, x, z, lie, best.club, bd + (i % 3 - 1) * sd * (i < 4 ? 1 : 0.5f), Math.min(1, bp * (1 + ((i / 3) - 1) * sp)));
            sd *= 0.6f; sp *= 0.6f;
        }
        return best;
    }

    private void attempt(Plan best, float x, float z, float lie, int c, float dir, float p) {
        float w = worth(x, z, lie, c, dir, p);
        if (w < best.worth) { best.worth = w; best.club = c; best.dir = dir; best.power = p; }
    }
}
