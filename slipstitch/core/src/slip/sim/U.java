package slip.sim;

/** Small number helpers. */
public final class U {
    private U() { }

    public static final float PI = 3.14159265f;

    public static float clamp(float v, float a, float b) { return v < a ? a : v > b ? b : v; }
    public static float sat(float v) { return v < 0 ? 0 : v > 1 ? 1 : v; }
    public static float mix(float a, float b, float t) { return a + (b - a) * t; }
    public static float step(float a, float b, float v) { float t = sat((v - a) / (b - a)); return t * t * (3 - 2 * t); }
    public static float sin(float a) { return (float) Math.sin(a); }
    public static float cos(float a) { return (float) Math.cos(a); }
    public static float abs(float a) { return a < 0 ? -a : a; }
    public static float sqrt(float a) { return (float) Math.sqrt(a); }
    public static float exp(float a) { return (float) Math.exp(a); }
    public static float wrap(float a) { while (a > PI) a -= 2 * PI; while (a < -PI) a += 2 * PI; return a; }
    /** The share of the way to go in dt for something that settles with time constant t. */
    public static float ease(float dt, float t) { return 1 - (float) Math.exp(-dt / t); }

    /** Repeatable pseudo-random value 0..1 for a whole number. */
    public static float hash(int n) {
        n = (n << 13) ^ n;
        n = n * (n * n * 15731 + 789221) + 1376312589;
        n ^= n >>> 15;
        return (n & 0xffffff) / 16777216f;
    }

    /** Smooth noise -1..1 along a line. */
    public static float noise(float x, int seed) {
        int i = (int) Math.floor(x);
        float f = x - i;
        f = f * f * (3 - 2 * f);
        return mix(hash(i * 7 + seed * 1013), hash((i + 1) * 7 + seed * 1013), f) * 2 - 1;
    }

    /** Smooth noise -1..1 over a plane. */
    public static float noise(float x, float y, int seed) {
        int i = (int) Math.floor(y);
        float f = y - i;
        f = f * f * (3 - 2 * f);
        return mix(noise(x, seed + i * 57), noise(x, seed + (i + 1) * 57), f);
    }
}
