package fish.sim;

/** Small sums used everywhere. */
public final class U {
    private U() { }

    public static final float PI = (float) Math.PI;

    public static float sin(float a) { return (float) Math.sin(a); }
    public static float cos(float a) { return (float) Math.cos(a); }
    public static float atan2(float y, float x) { return (float) Math.atan2(y, x); }
    public static float sqrt(float a) { return (float) Math.sqrt(a); }
    public static float exp(float a) { return (float) Math.exp(a); }
    public static float abs(float a) { return a < 0 ? -a : a; }
    public static float len(float x, float y) { return (float) Math.sqrt(x * x + y * y); }
    public static float clamp(float v, float a, float b) { return v < a ? a : v > b ? b : v; }
    public static float sat(float v) { return v < 0 ? 0 : v > 1 ? 1 : v; }
    public static float mix(float a, float b, float t) { return a + (b - a) * t; }
    public static float step(float a, float b, float v) {
        float t = sat((v - a) / (b - a));
        return t * t * (3 - 2 * t);
    }
    /** How far to go towards an aim in dt seconds, for a pull that closes the gap at the given rate. */
    public static float ease(float rate, float dt) { return 1 - (float) Math.exp(-rate * dt); }
    /** The shortest turn from a to b. */
    public static float turn(float a, float b) {
        float d = (b - a) % (2 * PI);
        return d > PI ? d - 2 * PI : d < -PI ? d + 2 * PI : d;
    }
    /** A fixed scatter of 0..1 for every whole number. */
    public static float hash(int n) {
        n = n * 0x9E3779B1 ^ n >>> 15;
        n = (n ^ n >>> 13) * 0x85EBCA6B;
        n ^= n >>> 16;
        return (n & 0xFFFFFF) / 16777216f;
    }
    /** Smooth wandering between -1 and 1. */
    public static float drift(float t, int seed) {
        return 0.5f * sin(t * 0.73f + seed * 1.7f) + 0.3f * sin(t * 1.31f + seed * 4.1f) + 0.2f * sin(t * 2.17f + seed * 2.3f);
    }
}
