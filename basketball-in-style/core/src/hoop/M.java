package hoop;

/** Small sums used everywhere. */
public final class M {
    public static final float PI = 3.1415927f;

    private M() {}

    public static float sin(float a) { return (float) Math.sin(a); }
    public static float cos(float a) { return (float) Math.cos(a); }
    public static float sqrt(float a) { return (float) Math.sqrt(a); }
    public static float len(float a, float b) { return (float) Math.sqrt(a * a + b * b); }
    public static float len(float a, float b, float c) { return (float) Math.sqrt(a * a + b * b + c * c); }
    public static float atan2(float y, float x) { return (float) Math.atan2(y, x); }
    public static float exp(float a) { return (float) Math.exp(a); }
    public static float clamp(float v, float a, float b) { return v < a ? a : v > b ? b : v; }
    public static float lerp(float a, float b, float t) { return a + (b - a) * t; }
    /** 0 below a, 1 above b, eased in between; a may be larger than b. */
    public static float smooth(float a, float b, float v) { float t = clamp((v - a) / (b - a), 0, 1); return t * t * (3 - 2 * t); }
    /** The part of a gap closed in dt by something that settles at this rate a second. */
    public static float ease(float rate, float dt) { return 1 - (float) Math.exp(-rate * dt); }
    /** An angle brought into -PI..PI. */
    public static float wrap(float a) { a = (a + PI) % (2 * PI); return (a < 0 ? a + 2 * PI : a) - PI; }
    /** A fixed number in 0..1 for a pair of whole numbers. Never changes, so nothing in the game depends on luck. */
    public static float hash(int a, int b) {
        int h = a * 374761393 + b * 668265263;
        h = (h ^ h >>> 13) * 1274126177;
        h ^= h >>> 16;
        return (h & 0xffffff) / 16777216f;
    }
    /** Smooth wandering between -1 and 1. */
    public static float drift(float t, int seed) {
        int i = (int) Math.floor(t);
        float f = t - i, a = hash(i, seed), b = hash(i + 1, seed);
        return (a + (b - a) * f * f * (3 - 2 * f)) * 2 - 1;
    }
    public static int mix(int a, int b, float t) {
        int r = 0;
        for (int s = 0; s < 24; s += 8) r |= Math.round(lerp(a >> s & 255, b >> s & 255, t)) << s;
        return r;
    }
}
