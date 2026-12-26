package gilt.sim;

/**
 * The bowl. Its shape is a height over the table (metres), kept on a fine grid so that the physics and the picture use the same surface.
 * Beyond the rim it falls steeply to the table.
 */
public final class Dish {
    public static final int N = 301;
    public static final double SIZE = 0.28, TABLE = -0.022;
    public static final float TABLE_F = (float) TABLE;
    private static final double CELL = 2 * SIZE / (N - 1);

    /** Longer away from you than across, as the eye looks down at a slant. */
    public double tall = 1.0;
    /** Mean rim radius, rim height above the lowest point, and how much of that height rises evenly rather than at the rim. */
    public double radius = 0.20, depth = 0.05, even = 0.4;
    /** Petals around the rim and how deep they are cut. */
    public int petals; public double cut;
    /** Low places in the rim: how many, how low (0 to 1), how wide (radians), and where the first one is. */
    public int gaps; public double low, wide = 0.35, first;
    /** A hill in the middle (or, below zero, a well), and its width. */
    public double hill, hillWide = 0.05;
    /** Two hollows side by side, like a gourd: how far apart, 0 for none. */
    public double twin;
    /** A ring-shaped groove: depth and radius. */
    public double groove, grooveAt = 0.11;
    /** Inlaid patches: how many, their distance from the middle, their size, and their grip (1 is bare lacquer). */
    public int patches; public double patchAt = 0.10, patchSize = 0.035, patchGrip = 0.3, patchTurn;

    public final float[] h = new float[N * N];

    public Dish build() {
        for (int j = 0; j < N; j++) for (int i = 0; i < N; i++) h[j * N + i] = (float) shape(-SIZE + i * CELL, -SIZE + j * CELL);
        return this;
    }

    /** Distance of the rim from the middle in a direction. */
    public double rim(double angle) {
        double r = radius;
        if (tall != 1) { double c = Math.cos(angle), k = Math.sin(angle) / tall; r /= Math.sqrt(c * c + k * k); }
        if (petals > 0) r *= 1 - cut * Math.pow(0.5 - 0.5 * Math.cos(petals * (angle - Math.PI / 2)), 2);
        if (twin > 0) r *= 0.87 + 0.13 * Math.cos(2 * (angle - Math.PI / 2));
        return r;
    }

    /** 0 on the usual rim, up to `low` in a gap. */
    public double gap(double angle) {
        if (gaps == 0) return 0;
        double step = 2 * Math.PI / gaps, d = angle - first;
        d -= Math.rint(d / step) * step;
        double k = Math.abs(d) / wide;
        return k >= 1 ? 0 : low * smooth(Math.min(1, (1 - k) * 2.2));
    }

    private static double smooth(double t) { return t * t * (3 - 2 * t); }

    private double shape(double x, double y) {
        double r = Math.sqrt(x * x + y * y), a = r < 1e-9 ? 0 : Math.atan2(y, x);
        if (r > rim(a) && r > 1e-9) {
            // Over the rounded lip and down the outside to the table, so that nothing meets a sudden step there.
            double over = r - rim(a), k = rim(a) / r; return Math.max(TABLE, bowl(x * k, y * k) - Math.max(0, over - 0.005) * 4.5);
        }
        return bowl(x, y);
    }
    private double bowl(double x, double y) {
        double r = Math.sqrt(x * x + y * y), a = r < 1e-9 ? 0 : Math.atan2(y, x), q = Math.min(1, r / rim(a));
        double q2 = q * q, wall = q2 * q2 * q2;
        double z = depth * (even * q2 + (1 - even) * wall);
        if (gaps > 0) { double g = gap(a), t = smooth(Math.max(0, Math.min(1, (q - 0.45) / 0.55))); z -= depth * g * t * (even * 0.5 + (1 - even)) * Math.min(1, wall * 1.1 + 0.25 * t); }
        if (hill != 0) z += hill * Math.exp(-r * r / (hillWide * hillWide));
        if (groove != 0) { double k = (r - grooveAt) / 0.022; z -= groove * Math.exp(-k * k); }
        if (twin > 0) z += 0.010 * Math.exp(-y * y / (twin * twin * 0.30)) * (1 - wall * 0.6);
        return z;
    }

    /** Height of the bowl; beyond the rim that of its outside and the table. */
    public double height(double x, double y) {
        double u = (x + SIZE) / CELL, v = (y + SIZE) / CELL;
        int i = (int) Math.max(0, Math.min(N - 2, u)), j = (int) Math.max(0, Math.min(N - 2, v));
        u = Math.max(0, Math.min(1, u - i)); v = Math.max(0, Math.min(1, v - j));
        int o = j * N + i;
        return (h[o] * (1 - u) + h[o + 1] * u) * (1 - v) + (h[o + N] * (1 - u) + h[o + N + 1] * u) * v;
    }

    /** The upright direction of the surface. */
    public void normal(double x, double y, double[] n) {
        double e = 0.002;
        double gx = (height(x + e, y) - height(x - e, y)) / (2 * e), gy = (height(x, y + e) - height(x, y - e)) / (2 * e);
        double l = 1 / Math.sqrt(1 + gx * gx + gy * gy);
        n[0] = -gx * l; n[1] = -gy * l; n[2] = l;
    }

    /** Above zero inside the rim: how far it is to it. */
    public double inside(double x, double y) { return rim(Math.atan2(y, x)) - Math.sqrt(x * x + y * y); }

    /** How far it is from a place to the rim in a direction (a unit vector). */
    public double room(double x, double y, double ux, double uy) {
        double s = 0; while (s < 2 * SIZE && inside(x + ux * s, y + uy * s) > 0) s += 0.004;
        return s;
    }

    /** How near the rim must be behind a top for a strike to carry it out: further where the rim is low. */
    public double reach(double x, double y) { return 0.085 + 0.045 * gap(Math.atan2(y, x)); }

    public double grip(double x, double y) {
        for (int i = 0; i < patches; i++) {
            double a = patchTurn + i * 2 * Math.PI / patches, dx = x - patchAt * Math.cos(a), dy = y - patchAt * Math.sin(a);
            if (dx * dx + dy * dy < patchSize * patchSize) return patchGrip;
        }
        return 1;
    }
}
