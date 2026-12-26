package kickabout;

/** Small seeded generator (xorshift64*), so matches can be replayed exactly in tests. */
public final class Rng {
    private long s;

    public Rng(long seed) {
        s = seed * 0x9E3779B97F4A7C15L + 0x632BE59BD9B4E019L;
        if (s == 0) s = 88172645463325252L;
        for (int i = 0; i < 4; i++) next();
    }

    public long next() {
        s ^= s >>> 12;
        s ^= s << 25;
        s ^= s >>> 27;
        return s * 2685821657736338717L;
    }

    public float f() { return (next() >>> 40) / (float) (1 << 24); }
    public float range(float a, float b) { return a + (b - a) * f(); }
    public int i(int n) { return (int) ((next() >>> 33) % n); }
    public boolean chance(float p) { return f() < p; }

    /** Roughly normal, mean 0, standard deviation 1, never beyond about 3. */
    public float gauss() { return (f() + f() + f() + f() + f() + f() - 3f) * 1.414f; }

    public int poisson(float mean) {
        double l = Math.exp(-mean), p = 1;
        int k = 0;
        do { k++; p *= f(); } while (p > l && k < 12);
        return k - 1;
    }
}
