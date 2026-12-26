package umber.sim;

/** Something on the wall that takes a hand or a foot. Lengths are metres; forces are shares of body weight. */
public final class Hold {
    /** A deep lip, a thin edge, an upright edge for leaning, a round dome, a chip for feet, a hanging root, a ledge to stand on, the top. */
    public static final int JUG = 0, EDGE = 1, SIDE = 2, DOME = 3, CHIP = 4, ROOT = 5, LEDGE = 6, TOP = 7;
    /** What a hand can hold, and what a foot can, when loaded the right way. */
    private static final float[] HAND = {1.7f, 0.85f, 0.95f, 0.62f, 0.3f, 1.7f, 1.9f, 2.5f};
    private static final float[] FOOT = {2.2f, 1.9f, 0.7f, 1.3f, 1.6f, 0.5f, 3f, 3f};
    /** Cosines of the angles up to which a hand holds fully, and beyond which it does not hold at all. */
    private static final float[] FULL = {0.35f, 0.8f, 0.7f, 0.93f, 0.9f, 0.96f, 0.3f, 0f};
    private static final float[] NONE = {-0.7f, 0f, -0.15f, 0.45f, 0.2f, 0.6f, -0.6f, -0.8f};

    public final int type;
    /** Where it is now; a root moves, all others stay. */
    public float x, y;
    /** The way it can push the climber best. */
    public float nx, ny;
    /** Half its usable width. */
    public final float wide;
    /** For its looks only. */
    public final int seed;
    /** Roots hang from a fixed point. */
    public final float px, py, length;
    float ox, oy;
    /** What is special about it: nothing, a crust that breaks away under load, or water running over it. */
    public static final int FIRM = 0, CRUST = 1, WET = 2;
    public int trait;
    /** Of a crust: how much of it has gone, and then the seconds until it is whole again. */
    public float worn, away;
    /** Seconds of a climber's weight that a crust bears, and how long the rock takes to grow a new one. */
    static final float BEARS = 7, GROWS = 6;

    public boolean gone() { return away > 0; }

    public void renew() { worn = away = 0; }

    public Hold(int type, float x, float y, float nx, float ny, float wide, int seed) {
        this(type, x, y, nx, ny, wide, seed, 0);
    }

    private Hold(int type, float x, float y, float nx, float ny, float wide, int seed, float length) {
        this.type = type;
        this.x = ox = x;
        this.y = oy = y;
        float d = (float) Math.sqrt(nx * nx + ny * ny);
        this.nx = nx / d;
        this.ny = ny / d;
        this.wide = wide;
        this.seed = seed;
        this.length = length;
        px = x;
        py = y + length;
    }

    public static Hold root(float x, float top, float length, int seed) {
        return new Hold(ROOT, x, top - length, 0, 1, 0.02f, seed, length);
    }

    public boolean moves() { return type == ROOT; }

    /** What it can take in the direction (fx, fy), a unit vector: the way it would push the climber. */
    float strength(boolean foot, float fx, float fy) {
        if (foot) return most(true) * ramp(fy, 0.25f, 0.8f);
        return most(false) * ramp(fx * nx + fy * ny, NONE[type], FULL[type]);
    }

    float most(boolean foot) { return foot ? FOOT[type] * (trait == WET ? 0.75f : 1) : HAND[type] * (trait == WET ? 0.62f : 1); }

    /** The cosine beyond which it gives nothing, measured from its best direction. */
    float limit(boolean foot) { return foot ? 0.35f : NONE[type] + 0.12f; }

    static float ramp(float v, float a, float b) {
        float t = Math.max(0, Math.min(1, (v - a) / (b - a)));
        return t * t * (3 - 2 * t);
    }

    /** The point of it nearest to x. */
    public float at(float wx) { return Math.max(x - wide, Math.min(x + wide, wx)); }

    public float distance(float wx, float wy) {
        float dx = wx - at(wx), dy = wy - y;
        return (float) Math.sqrt(dx * dx + dy * dy);
    }
}
