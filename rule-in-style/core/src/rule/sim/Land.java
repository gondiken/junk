package rule.sim;

import static rule.sim.Rules.*;
import java.util.ArrayList;
import java.util.Random;

/** Draws a new world. The same number always gives the same world, and every people starts with about equally good land. */
public final class Land {
    /** Kinds of country. */
    public static final int MEADOW = 0, WOODS = 1, HILLS = 2, LAKES = 3, ISLANDS = 4, DRY = 5;
    private Land() { }

    /** Peoples have to be set before start(); springs, folk and the rest are the same whoever plays. */
    public static World make(int w, int h, int players, int country, long seed, int rows, int goal, int rule) {
        World best = null;
        double least = 1e9;
        int tries = w * h > 700 ? 14 : 24;
        for (int n = 0; n < tries || best == null && n < 900; n++) {
            // If a country has no room for so many peoples, take one with more dry land.
            World o = draw(w, h, players, n < 150 ? country : n < 250 ? LAKES : MEADOW, new Random(seed * 1000003 + n), rule);
            if (o == null) continue;
            double e = unfair(o);
            if (e < least) { least = e; best = o; }
        }
        best.rows = rows;
        best.goal = goal;
        best.pace = 60 + rows * 2 / 3;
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
            o[y * w + x] = a * (1 - fy) + b * fy + r.nextFloat() * 0.18f;
        }
        return o;
    }
    private static float cut(float[] c, float part) {
        float[] s = c.clone();
        java.util.Arrays.sort(s);
        return part <= 0 ? 9 : s[Math.min(s.length - 1, Math.max(0, (int) (s.length * (1 - part))))];
    }

    //                                      meadow woods hills lakes islands dry
    private static final float[] WET = {0.14f, 0.12f, 0.10f, 0.30f, 0.52f, 0.06f}, WOOD = {0.17f, 0.34f, 0.17f, 0.19f, 0.17f, 0.09f}, ROCK = {0.09f, 0.10f, 0.24f, 0.09f, 0.09f, 0.14f}, BARE = {0.05f, 0.02f, 0.06f, 0.04f, 0.07f, 0.34f};

    private static World draw(int w, int h, int players, int country, Random r, int rule) {
        World o = new World(w, h, players);
        o.rule = rule;
        int n = w * h;
        float big = Math.min(w, h) / 3.6f;
        float[] wet = cloud(w, h, r, Math.max(3.2f, country == ISLANDS ? 4.2f : big * 0.8f)), wood = cloud(w, h, r, 2.6f), rock = cloud(w, h, r, 2.8f), bare = cloud(w, h, r, 4.5f);
        float a = cut(wet, WET[country]), b = cut(wood, WOOD[country]), c = cut(rock, ROCK[country]), e = cut(bare, BARE[country]);
        for (int i = 0; i < n; i++) o.land[i] = (byte) (wet[i] >= a ? WATER : rock[i] >= c ? HILL : wood[i] >= b ? FOREST : bare[i] >= e ? SAND : GRASS);
        // Water that touches no land is deep.
        byte[] was = o.land.clone();
        for (int i = 0; i < n; i++) if (was[i] == WATER) { boolean coast = false; for (int d = 0; d < 8; d++) { int j = o.next(i, d); if (j >= 0 && was[j] != WATER) coast = true; } if (!coast) o.land[i] = DEEP; }

        // Homes: as far apart as a few hundred tries can bring them.
        int[] home = null;
        double most = -1;
        for (int t = 0; t < 300; t++) {
            int[] q = new int[players];
            double near = 99;
            boolean ok = true;
            for (int i = 0; i < players && ok; i++) {
                int x = 2 + r.nextInt(w - 4), y = 2 + r.nextInt(h - 4);
                q[i] = y * w + x;
                int dry = 0;
                for (int yy = y - 2; yy <= y + 2; yy++) for (int xx = x - 2; xx <= x + 2; xx++) { int l = o.land[yy * w + xx]; if (l != WATER && l != DEEP && l != HILL) dry++; }
                if (dry < 16 || o.land[q[i]] == WATER || o.land[q[i]] == DEEP) ok = false;
                for (int j = 0; j < i; j++) near = Math.min(near, Math.hypot(q[i] % w - q[j] % w, (q[i] / w - q[j] / w)));
            }
            if (!ok) continue;
            if (players == 1) near = 1;
            // Nobody should begin right on top of somebody, nor hopelessly far from everybody on a large world.
            if (near > most) { most = near; home = q; }
        }
        if (home == null || players > 1 && most < Math.min(8, Math.min(w, h) * 0.55)) return null;
        for (int i : home) { o.land[i] = GRASS; }
        if (country != ISLANDS) { int[] d = steps(o, home[0]); for (int i : home) if (d[i] > 90) return null; }

        // Springs: the best places for towns.
        ArrayList<Integer> spring = new ArrayList<Integer>();
        for (int i : home) spring.add(i);
        int want = Math.round(n / (country == DRY ? 36f : 30f)) + players, tries = 0;
        while (spring.size() < want && tries++ < 4000) {
            int i = (1 + r.nextInt(h - 2)) * w + 1 + r.nextInt(w - 2);
            boolean ok = !o.wet(i) && o.land[i] != HILL;
            for (int s : spring) if (o.far(s, i) < 4) { ok = false; break; }
            if (ok) { spring.add(i); o.item[i] = SPRING; o.land[i] = GRASS; }
        }
        // One spring lies three or four steps from every home, for the first founder.
        for (int i : home) {
            int near = 99;
            for (int k = players; k < spring.size(); k++) near = Math.min(near, o.far(spring.get(k), i));
            if (near > 4) return null;
        }
        // Good things: many near springs, a few everywhere.
        for (int i = 0; i < n; i++) {
            if (o.item[i] != 0) continue;
            int near = 9;
            for (int s : spring) near = Math.min(near, o.far(s, i));
            if (near == 0) continue;
            float k = near == 1 ? 1 : near == 2 ? 0.75f : 0.32f, d = r.nextFloat();
            switch (o.land[i]) {
                case GRASS: o.item[i] = (byte) (d < 0.15f * k ? FRUIT : d < 0.31f * k ? WHEAT : d < 0.45f * k ? SHEEP : 0); break;
                case FOREST: o.item[i] = (byte) (d < 0.40f * k ? DEER : 0); break;
                case HILL: o.item[i] = (byte) (d < 0.50f * k ? STONE : 0); break;
                case WATER: o.item[i] = (byte) (d < 0.34f * k ? FISH : 0); break;
                case DEEP: o.item[i] = (byte) (d < 0.09f ? PEARL : 0); break;
                default: o.item[i] = (byte) (d < 0.08f * k ? SHEEP : 0);
            }
        }
        // Homes: two fruits and two more things to begin with.
        for (int i = 0; i < players; i++) {
            int fruit = 0, other = 0;
            for (int d = 0; d < 8; d++) { int j = o.next(home[i], d); if (o.item[j] == FRUIT) fruit++; else if (o.item[j] != 0) other++; }
            for (int t = 0; t < 90 && (fruit != 2 || other != 2); t++) {
                int j = o.next(home[i], r.nextInt(8));
                if (fruit < 2 && o.item[j] == 0 && !o.wet(j)) { o.land[j] = GRASS; o.item[j] = FRUIT; fruit++; }
                else if (fruit > 2 && o.item[j] == FRUIT) { o.item[j] = 0; fruit--; }
                else if (other > 2 && o.item[j] > FRUIT) { o.item[j] = 0; other--; }
                else if (fruit == 2 && other < 2 && o.item[j] == 0) { o.item[j] = (byte) (o.land[j] == GRASS || o.land[j] == SAND ? r.nextBoolean() ? WHEAT : SHEEP : o.land[j] == FOREST ? DEER : o.land[j] == HILL ? STONE : o.land[j] == WATER ? FISH : 0); if (o.item[j] != 0) other++; }
            }
        }
        // Dyes: one kind close to every home, and all kinds somewhere.
        int shift = r.nextInt(DYES), dyes = Math.max(players + 2, Math.min(DYES * 3, Math.round(n / 48f)));
        for (int k = 0; k < dyes; k++) {
            int dye = (shift + k) % DYES, at = -1;
            for (int t = 0; t < 500 && at < 0; t++) {
                int i = r.nextInt(n);
                if (o.wet(i) || o.land[i] == HILL || o.item[i] != 0) continue;
                int near = 99, same = 99;
                for (int s : home) near = Math.min(near, o.far(s, i));
                if (k < players ? o.far(home[k], i) != 2 && o.far(home[k], i) != 3 : near < 5) continue;
                for (int j = 0; j < n; j++) if (o.item[j] >= DYE) same = Math.min(same, o.far(i, j));
                if (same < 3 && t < 300) continue;
                boolean by = false;
                for (int s : spring) if (o.far(s, i) <= 2) by = true;
                if (!by && t < 400) continue;
                at = i;
            }
            if (at >= 0) { o.item[at] = (byte) (DYE + dye); if (o.land[at] == FOREST) o.land[at] = GRASS; }
        }
        // The small folk live where nobody else does.
        ArrayList<Integer> huts = new ArrayList<Integer>();
        int many = n < 200 ? 1 + players / 2 : players + n / 220;
        for (int t = 0; t < 3000 && huts.size() < many; t++) {
            int i = (1 + r.nextInt(h - 2)) * w + 1 + r.nextInt(w - 2);
            if (o.wet(i) || o.land[i] == HILL || o.item[i] != 0) continue;
            int near = 99;
            for (int s : home) near = Math.min(near, o.far(s, i));
            for (int s : huts) near = Math.min(near, o.far(s, i) - 1);
            if (near < 4 || huts.size() == 0 && o.far(home[0], i) > 6 && t < 1500) continue;
            for (int s : spring) if (o.far(s, i) < 2) near = 0;
            if (near == 0) continue;
            o.land[i] = GRASS;
            huts.add(i);
        }
        // Moth nests, in the woods where they can be.
        int nests = (rule & QUIET) != 0 ? 0 : Math.max(players, Math.round(n / ((rule & SWARM) != 0 ? 55f : 105f)));
        ArrayList<Integer> nest = new ArrayList<Integer>();
        for (int t = 0; t < 4000 && nest.size() < nests; t++) {
            int i = (1 + r.nextInt(h - 2)) * w + 1 + r.nextInt(w - 2), k = nest.size();
            if (o.wet(i) || o.land[i] == HILL || o.item[i] != 0 || huts.contains(i) || o.land[i] != FOREST && t < 1500) continue;
            int near = 99;
            for (int s : home) near = Math.min(near, o.far(s, i));
            for (int s : nest) near = Math.min(near, o.far(s, i) - 1);
            if (near < 4 || k < players && o.far(home[k], i) > 7) continue;
            nest.add(i);
        }
        // Finds lie away from the homes.
        int finds = players * 2 + n / 45;
        for (int t = 0, k = 0; k < finds && t < 3000; t++) {
            int i = r.nextInt(n);
            if (o.item[i] != 0 || o.wet(i) || o.land[i] == HILL || huts.contains(i) || nest.contains(i)) continue;
            int near = 9;
            for (int s : home) near = Math.min(near, o.far(s, i));
            if (near < 3) continue;
            boolean close = false;
            for (int j = 0; j < n && !close; j++) if (o.item[j] >= BALE && o.item[j] <= MAP && o.far(i, j) < 3) close = true;
            if (close) continue;
            o.item[i] = (byte) (BALE + (k % 5 == 0 ? 0 : k % 4));
            k++;
        }
        int ws = n < 200 ? 3 : n < 330 ? 4 : n < 560 ? 5 : n < 900 ? 6 : 7;
        o.wonders = new int[ws]; o.wonderBy = new int[ws]; o.wonderAt = new int[ws];
        for (int i = 0; i < ws; i++) {
            boolean twice;
            do { o.wonders[i] = r.nextInt(WONDERS); twice = (country == DRY || country == MEADOW) && (o.wonders[i] == LIGHTHOUSE || o.wonders[i] == STARGAZER); for (int j = 0; j < i; j++) if (o.wonders[j] == o.wonders[i]) twice = true; } while (twice);
            o.wonderBy[i] = o.wonderAt[i] = -1;
        }
        o.fairs = new int[9];
        for (int i = 0; i < 9; i++) { int k; do k = r.nextInt(FAIRS); while (i > 0 && o.fairs[i - 1] == k || i > 1 && o.fairs[i - 2] == k || i == 0 && (k == F_DYES || k == F_FRIENDS) || k == F_SWORD && ((rule & PEACE) != 0 && (rule & QUIET) != 0)); o.fairs[i] = k; }

        for (int i : nest) o.add(o.wild, NEST, i);
        int[] wish = {WISH_GIFT, WISH_NEST, WISH_ROAD, WISH_DYE, WISH_BOOK};
        for (int k = 0; k < huts.size(); k++) {
            World.Folk f = new World.Folk();
            f.at = huts.get(k); f.name = k; f.brings = (k + shift) % 3;
            f.unit = o.add(o.small, HUT, f.at).id;
            f.wish = wish[(k + (k > 0 ? shift : 0)) % 5];
            if (f.wish == WISH_NEST) { int near = 9; f.arg = -1; for (World.Unit u : o.units) if (u.kind == NEST && o.far(u.at, f.at) < near) { near = o.far(u.at, f.at); f.arg = u.id; } if (f.arg < 0) f.wish = WISH_GIFT; }
            if (f.wish == WISH_DYE) f.arg = (shift + 2 + k) % DYES;
            if (f.wish == WISH_BOOK) f.arg = new int[]{MILLS, RIDING, ARCHERY, SHIELDS, WRITING, SPINNING, MARKETS}[r.nextInt(7)];
            o.folk.add(f);
        }
        for (int i = 0; i < players; i++) o.found(i, home[i], true);
        for (int i = 0; i < players; i++) {
            // Room for the first founder and the first scout beside the town.
            int[] by = {-1, -1};
            for (int k = 0, d = r.nextInt(8), t = 0; t < 8 && k < 2; t++, d = (d + 3) % 8) { int j = o.next(home[i], d); if (!o.wet(j) && o.land[j] != HILL && o.unit(j) == null) by[k++] = j; }
            if (by[1] < 0) return null;
            o.add(i, SPEAR, home[i]);
            // The scout stands on the side of the nearest neighbour, the founder on the side of its spring.
            int rival = -1, well = -1;
            for (int j = 0; j < players; j++) if (j != i && (rival < 0 || o.far(home[j], home[i]) < o.far(rival, home[i]))) rival = home[j];
            for (int j = 0; j < n; j++) if (o.item[j] == SPRING && (well < 0 || o.far(j, home[i]) < o.far(well, home[i]))) well = j;
            o.add(i, SCOUT, two(o, home[i], rival, by[0]));
            o.add(i, FOUNDER, two(o, home[i], well, by[1]));
            if (country == ISLANDS) o.p[i].known |= 1L << FISHING;
        }
        return o;
    }

    /** A free dry tile two steps from home, on the side of `to`; or else `other`. */
    private static int two(World o, int home, int to, int other) {
        int best = other;
        double least = 1e9;
        for (int k = 0; k < 8; k++) {
            int a = o.next(home, k);
            if (a < 0 || o.wet(a) || o.land[a] == HILL) continue;
            for (int d = 0; d < 8; d++) {
                int j = o.next(a, d);
                if (j < 0 || o.far(j, home) != 2 || o.wet(j) || o.land[j] == HILL || o.unit(j) != null || o.townAt(j) >= 0 || o.item[j] >= SPRING) continue;
                double q = Math.hypot(o.x(j) - o.x(to), o.y(j) - o.y(to)) + 0.01 * d;
                if (q < least) { least = q; best = j; }
            }
        }
        return best;
    }

    /** How unlike the starts are: springs and good land within reach on foot, and how far the neighbours are. */
    private static double unfair(World o) {
        double lo = 1e9, hi = 0;
        int[][] d = new int[o.players][];
        for (int i = 0; i < o.players; i++) d[i] = steps(o, o.towns.get(i).at);
        for (int i = 0; i < o.players; i++) {
            double v = worth(o, o.towns.get(i).at, d[i]);
            for (int k = 0; k < o.item.length; k++) if (o.item[k] == SPRING && d[i][k] < 14) { boolean mine = true; for (int j = 0; j < o.players; j++) if (j != i && d[j][k] < d[i][k]) mine = false; if (mine) v += 0.8; }
            lo = Math.min(lo, v);
            hi = Math.max(hi, v);
        }
        return hi - lo - 0.15 * lo + (lo < 3 ? 20 : 0);
    }
    /** Dry-foot steps from a home to every tile. */
    static int[] steps(World o, int from) {
        int[] d = new int[o.w * o.h], q = new int[d.length];
        java.util.Arrays.fill(d, 99);
        int a = 0, b = 0;
        q[b++] = from;
        d[from] = 0;
        while (a < b) { int i = q[a++]; for (int k = 0; k < 8; k++) { int j = o.next(i, k); if (j >= 0 && d[j] == 99 && !o.wet(j) && o.land[j] != HILL) { d[j] = Math.min(98, d[i] + 1); q[b++] = j; } } }
        return d;
    }
    private static double worth(World o, int home, int[] d) {
        double v = 0;
        for (int i = 0; i < d.length; i++) {
            if (o.item[i] == SPRING && d[i] < 9) {
                double good = 0;
                for (int k = 0; k < 8; k++) { int j = o.next(i, k); if (j >= 0 && o.item[j] != 0) good++; }
                v += (1 + 0.15 * good) * 4 / (2 + d[i]);
            }
            if (o.item[i] >= BALE && o.item[i] <= MAP && d[i] < 9) v += 0.8 / (1 + d[i]);
            if (o.item[i] != 0 && o.far(home, i) == 2 && o.item[i] < SPRING) v += 0.2;
        }
        return v;
    }
}
