package bone.sim;

/** Small sums used everywhere. */
public final class U {
    private U() { }

    public static final float PI = (float) Math.PI;

    public static float clamp(float v, float a, float b) { return v < a ? a : v > b ? b : v; }
    public static float sat(float v) { return clamp(v, 0, 1); }
    public static float abs(float v) { return v < 0 ? -v : v; }
    public static float len(float x, float y) { return (float) Math.sqrt(x * x + y * y); }
    public static float mix(float a, float b, float t) { return a + (b - a) * t; }
    public static float sin(float a) { return (float) Math.sin(a); }
    public static float cos(float a) { return (float) Math.cos(a); }
    public static float atan2(float y, float x) { return (float) Math.atan2(y, x); }

    public static float step(float a, float b, float v) {
        float t = sat((v - a) / (b - a));
        return t * t * (3 - 2 * t);
    }

    /** Moves a towards b by at most d. */
    public static float to(float a, float b, float d) { return a < b ? Math.min(b, a + d) : Math.max(b, a - d); }

    /** The way from angle a to angle b, the short way round. */
    public static float turn(float a, float b) {
        float d = (b - a) % (2 * PI);
        return d > PI ? d - 2 * PI : d < -PI ? d + 2 * PI : d;
    }

    /** Follows b smoothly, whatever the frame rate. */
    public static float ease(float a, float b, float rate, float dt) { return b + (a - b) * (float) Math.exp(-rate * dt); }

    /** The same number 0..1 for the same n, always. */
    public static float hash(int n) {
        n = (n ^ 61) ^ (n >>> 16);
        n *= 9;
        n ^= n >>> 4;
        n *= 0x27d4eb2d;
        n ^= n >>> 15;
        return (n & 0xffffff) / 16777216f;
    }

    /** Distance from point p to the line from a to b. */
    public static float line(float px, float pz, float ax, float az, float bx, float bz) {
        float dx = bx - ax, dz = bz - az, l = dx * dx + dz * dz;
        float t = l < 1e-6f ? 0 : sat(((px - ax) * dx + (pz - az) * dz) / l);
        return len(px - ax - dx * t, pz - az - dz * t);
    }
}
