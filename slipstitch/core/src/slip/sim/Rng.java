package slip.sim;

/** A repeatable sequence: the same slope is the same slope every time. */
public final class Rng {
    private long s;

    public Rng(long seed) { s = seed * 0x9E3779B97F4A7C15L + 0x1234567L; next(); next(); }

    public float next() {
        s ^= s << 13;
        s ^= s >>> 7;
        s ^= s << 17;
        return ((s >>> 24) & 0xffffff) / 16777216f;
    }

    public float range(float a, float b) { return a + (b - a) * next(); }
    public int below(int n) { return Math.min(n - 1, (int) (next() * n)); }
}
