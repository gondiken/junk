package knot.sim;

/** Smooth repeatable noise for shaping land. The same seed always gives the same land. */
public final class Noise {
    private Noise() {}

    public static float hash(int x, int y, int s) {
        int h = x * 374761393 + y * 668265263 + s * 982451653;
        h = (h ^ (h >>> 13)) * 1274126177;
        h ^= h >>> 16;
        return (h & 0xffffff) / (float) 0xffffff;
    }

    /** About -1 to 1, one bump per unit. */
    public static float at(float x, float y, int s) {
        int ix = (int) Math.floor(x), iy = (int) Math.floor(y);
        float fx = x - ix, fy = y - iy;
        float u = fx * fx * fx * (fx * (fx * 6 - 15) + 10), v = fy * fy * fy * (fy * (fy * 6 - 15) + 10);
        float a = hash(ix, iy, s), b = hash(ix + 1, iy, s), c = hash(ix, iy + 1, s), d = hash(ix + 1, iy + 1, s);
        return (a + (b - a) * u + (c - a) * v + (a - b - c + d) * u * v) * 2 - 1;
    }

    public static float hills(float x, float y, int s) {
        return at(x, y, s) * 0.65f + at(x * 2.1f + 7, y * 2.1f, s + 1) * 0.25f + at(x * 4.3f, y * 4.3f + 3, s + 2) * 0.1f;
    }

    public static float smooth(float a, float b, float x) {
        float t = (x - a) / (b - a);
        t = t < 0 ? 0 : t > 1 ? 1 : t;
        return t * t * (3 - 2 * t);
    }
}
