package rule.sim;

import java.util.ArrayList;
import java.util.Random;

/** Draws a new world. The same number always gives the same world, and every people starts with equally good land. */
public final class Land {
    /** Kinds of country. */
    public static final int MEADOW = 0, FOREST = 1, HILLS = 2, LAKES = 3, ISLANDS = 4, DRY = 5;
    private Land() { }

    public static World make(int w, int h, int players, int country, long seed, int rows, int goal) {
        World best = null;
        double least = 1e9;
        for (int n = 0; n < 40 || best == null; n++) {
            Random r = new Random(seed * 1000003 + n);
            World o = draw(w, h, players, country, r);
            if (o == null) continue;
            double e = unfair(o);
            if (e < least) { least = e; best = o; }
        }
        best.rows = rows;
        best.goal = goal;
        return best;
    }

    private static float[] cloud(int w, int h, Random r, float size) {
        int gw = (int) (w / size) + 3, gh = (int) (h / size) + 3;
        float[] g = new float[gw * gh], o = new float[w * h];
        for (int i = 0; i < g.length; i++) g[i] = r.nextFloat();
        for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) {
            float fx = x / size, fy = y / size;
            int ix = (int) fx, iy = (int) fy;
            fx -= ix; fy -= iy;
            fx = fx * fx * (3 - 2 * fx); fy = fy * fy * (3 - 2 * fy);
            float a = g[iy * gw + ix] * (1 - fx) + g[iy * gw + ix + 1] * fx, b = g[(iy + 1) * gw + ix] * (1 - fx) + g[(iy + 1) * gw + ix + 1] * fx;
            o[y * w + x] = a * (1 - fy) + b * fy + r.nextFloat() * 0.22f;
        }
        return o;
    }
    private static float cut(float[] c, float part) {
        float[] s = c.clone();
        java.util.Arrays.sort(s);
        return part <= 0 ? 9 : s[Math.min(s.length - 1, Math.max(0, (int) (s.length * (1 - part))))];
    }

    //                                      meadow forest hills lakes islands dry
    private static final float[] WET = {0.10f, 0.08f, 0.06f, 0.26f, 0.44f, 0.04f}, WOOD = {0.18f, 0.34f, 0.16f, 0.20f, 0.18f, 0.08f}, ROCK = {0.10f, 0.10f, 0.26f, 0.10f, 0.10f, 0.16f};

    private static World draw(int w, int h, int players, int country, Random r) {
        World o = new World(w, h, players);
        int n = w * h;
        float[] wet = cloud(w, h, r, 3.1f), wood = cloud(w, h, r, 2.2f), rock = cloud(w, h, r, 2.4f);
        float a = cut(wet, WET[country]), b = cut(wood, WOOD[country]), c = cut(rock, ROCK[country]);
        for (int i = 0; i < n; i++) o.land[i] = (byte) (wet[i] >= a ? World.WATER : rock[i] >= c ? World.HILL : wood[i] >= b ? World.FOREST : World.GRASS);
        // Homes: far apart, near the corners or the ends.
        int[] home = new int[players];
        int[][] spot = {{0, 1}, {1, 0}, {0, 0}, {1, 1}};
        int flip = r.nextInt(4);
        for (int i = 0; i < players; i++) {
            float fx = spot[i][0], fy = spot[i][1];
            if (players == 2) { fx = i == 0 ? 0.35f + 0.3f * r.nextFloat() : 0.35f + 0.3f * r.nextFloat(); fy = i == 0 ? 1 : 0; }
            if (players == 3) { fx = i == 0 ? 0.5f : i == 1 ? 0 : 1; fy = i == 0 ? 1 : 0.12f; }
            if ((flip & 1) != 0) fx = 1 - fx;
            int x = 1 + Math.round(fx * (w - 3)), y = (players == 3 ? 1 : 2) + Math.round(fy * (h - (players == 3 ? 3 : 5)));
            home[i] = y * w + x;
        }
        for (int i = 0; i < players; i++) for (int j = 0; j < i; j++) if (o.far(home[i], home[j]) < 5) return null;
        // Springs, where towns can grow, three or more steps apart.
        ArrayList<Integer> spring = new ArrayList<Integer>();
        for (int i = 0; i < players; i++) spring.add(home[i]);
        int want = Math.round(n / (country == DRY ? 21f : 18f)), tries = 0;
        while (spring.size() < want + players && tries++ < 3000) {
            int x = 1 + r.nextInt(w - 2), y = 1 + r.nextInt(h - 2), i = y * w + x;
            boolean ok = o.land[i] != World.WATER || country == ISLANDS;
            for (int s : spring) if (o.far(s, i) < 3) ok = false;
            if (ok) { spring.add(i); o.item[i] = World.SPRING; o.land[i] = World.GRASS; }
        }
        for (int i : home) { o.land[i] = World.GRASS; o.item[i] = 0; }
        // Good things lie within two steps of a spring; more of them close by.
        for (int i = 0; i < n; i++) {
            if (o.item[i] != 0) continue;
            int near = 9;
            for (int s : spring) near = Math.min(near, o.far(s, i));
            if (near == 0) continue;
            float k = near == 1 ? 1 : near == 2 ? 0.62f : 0.15f, d = r.nextFloat();
            switch (o.land[i]) {
                case World.GRASS: o.item[i] = (byte) (d < 0.17f * k ? World.FRUIT : d < 0.34f * k ? World.WHEAT : d < 0.50f * k ? World.SHEEP : 0); break;
                case World.FOREST: o.item[i] = (byte) (d < 0.45f * k ? World.DEER : 0); break;
                case World.HILL: o.item[i] = (byte) (d < 0.50f * k ? World.STONE : 0); break;
                default: o.item[i] = (byte) (d < 0.42f * k ? World.FISH : 0);
            }
        }
        // Homes: two fruits and two more things to begin with, and dry ground to walk out on.
        for (int i = 0; i < players; i++) {
            int[] ring = new int[8];
            for (int d = 0; d < 8; d++) ring[d] = o.next(home[i], d);
            int fruit = 0, other = 0, wetN = 0;
            for (int j : ring) { if (o.land[j] == World.WATER) wetN++; if (o.item[j] == World.FRUIT) fruit++; else if (o.item[j] != 0) other++; }
            for (int t = 0; t < 60 && (fruit != 2 || other != 2 || wetN > 3); t++) {
                int j = ring[r.nextInt(8)];
                if (wetN > 3 && o.land[j] == World.WATER) { o.land[j] = World.GRASS; if (o.item[j] != 0) other--; o.item[j] = 0; wetN--; }
                else if (fruit < 2 && o.item[j] == 0 && o.land[j] != World.WATER) { o.land[j] = World.GRASS; o.item[j] = World.FRUIT; fruit++; }
                else if (fruit > 2 && o.item[j] == World.FRUIT) { o.item[j] = 0; fruit--; }
                else if (other > 2 && o.item[j] > World.FRUIT) { o.item[j] = 0; other--; }
                else if (other < 2 && o.item[j] == 0) { o.item[j] = (byte) (o.land[j] == World.GRASS ? r.nextBoolean() ? World.WHEAT : World.SHEEP : o.land[j] == World.FOREST ? World.DEER : o.land[j] == World.HILL ? World.STONE : World.FISH); other++; }
            }
        }
        // Finds lie away from the homes.
        int finds = players + n / 60;
        for (int t = 0, k = 0; k < finds && t < 900; t++) {
            int i = r.nextInt(n);
            if (o.item[i] != 0 || o.land[i] == World.WATER || o.land[i] == World.HILL) continue;
            int near = 9;
            for (int s : home) near = Math.min(near, o.far(s, i));
            for (int j = 0; j < n; j++) if (o.item[j] >= World.BALE) near = Math.min(near, o.far(i, j));
            for (int s : spring) if (o.far(s, i) == 0) near = 0;
            if (near < 3) continue;
            o.item[i] = (byte) (World.BALE + k % 3);
            k++;
        }
        for (int i = 0; i < 3; i++) {
            int k;
            do k = r.nextInt(World.WONDERS); while (i > 0 && o.wonders[0] == k || i > 1 && o.wonders[1] == k);
            o.wonders[i] = k;
        }
        for (int i = 0; i < players; i++) o.found(i, home[i], true);
        for (int i = 0; i < players; i++) {
            o.add(i, World.WALKER, home[i]);
            int two = -1;
            for (int d = 0; d < 8; d++) { int j = o.next(home[i], d); if (o.land[j] == World.GRASS && (two < 0 || Math.abs(o.y(j) - h / 2) < Math.abs(o.y(two) - h / 2))) two = j; }
            if (two < 0) return null;
            o.add(i, World.WALKER, two);
        }
        return o;
    }

    /** How unlike the starts are: springs and good land within reach on foot. */
    private static double unfair(World o) {
        double lo = 1e9, hi = 0;
        for (int i = 0; i < o.players; i++) {
            double v = worth(o, o.towns.get(i).at) + 0.8 * nearest(o, i);
            lo = Math.min(lo, v);
            hi = Math.max(hi, v);
        }
        return hi - lo - 0.15 * lo + (lo < 2 ? 20 : 0);
    }
    /** How many springs are nearer to this home than to any other. */
    private static double nearest(World o, int who) {
        double n = 0;
        int[][] d = new int[o.players][];
        for (int i = 0; i < o.players; i++) d[i] = steps(o, o.towns.get(i).at);
        for (int i = 0; i < o.item.length; i++) if (o.item[i] == World.SPRING) {
            boolean mine = d[who][i] < 99;
            // Whoever moves first wins a race of equal length.
            for (int j = 0; j < o.players; j++) if (j != who && (d[j][i] < d[who][i] || d[j][i] == d[who][i] && j < who)) mine = false;
            if (mine) n++;
        }
        return n;
    }
    /** Dry-foot steps from a home to every tile. */
    static int[] steps(World o, int from) {
        int[] d = new int[o.w * o.h], q = new int[d.length];
        java.util.Arrays.fill(d, 99);
        int a = 0, b = 0;
        q[b++] = from;
        d[from] = 0;
        while (a < b) { int i = q[a++]; for (int k = 0; k < 8; k++) { int j = o.next(i, k); if (j >= 0 && d[j] == 99 && o.land[j] != World.WATER && o.land[j] != World.HILL) { d[j] = d[i] + 1; q[b++] = j; } } }
        return d;
    }
    private static double worth(World o, int home) {
        int[] d = steps(o, home);
        double v = 0;
        for (int i = 0; i < d.length; i++) {
            if (o.item[i] == World.SPRING && d[i] < 8) {
                double good = 0;
                for (int k = 0; k < 8; k++) { int j = o.next(i, k); if (j >= 0 && o.item[j] != 0) good++; }
                v += (1 + 0.15 * good) * 3 / (2 + d[i]);
            }
            if (o.item[i] >= World.BALE && d[i] < 9) v += 0.8 / (1 + d[i]);
            if (o.item[i] != 0 && o.far(home, i) == 2 && o.item[i] < World.SPRING) v += 0.12;
        }
        return v;
    }
}
