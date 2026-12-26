package rule.game;

import static rule.sim.Rules.*;
import rule.sim.Land;
import rule.sim.Mind;
import rule.sim.World;

/** The journey: twenty-four worlds, larger and longer as it goes on, each with something of its own. */
public final class Worlds {
    private Worlds() { }
    public static final class Plan {
        public String name, news;
        public int w, h, country, rows, goal, rule;
        /** Threads and ideas each rival gathers a turn beyond the rules (or less); always told on the world's card. */
        public int extra;
        public long seed;
        public int[] rivals;
        public float skill;
        /** What winning brings: a people (0 to 5), a loom (10 for the second, and so on), or -1. */
        public int prize;
    }
    private static Plan p(String name, String news, int w, int h, int country, long seed, int rows, int goal, int rule, float skill, int extra, int prize, int... rivals) {
        Plan q = new Plan();
        q.name = name; q.news = news; q.w = w; q.h = h; q.country = country; q.seed = seed; q.rows = rows; q.goal = goal; q.rule = rule; q.skill = skill; q.extra = extra; q.prize = prize; q.rivals = rivals;
        return q;
    }
    public static final Plan[] ALL = {
        p("First Threads", "A short one first: grow, and found a town", 12, 15, Land.MEADOW, 252, 30, 36, PEACE, 0, -6, RAM, RAM),
        p("Two Hills", "Soldiers may fight here", 14, 17, Land.MEADOW, 258, 36, 54, 0, 0.05f, -3, 10, CRANE),
        p("Deep Woods", "Woods shelter whoever stands in them", 15, 19, Land.WOODS, 1203, 42, 80, 0, 0.1f, -2, PEACOCK, PEACOCK, TURTLE),
        p("Lake Country", "Fish, nets, and ways over the water", 16, 20, Land.LAKES, 1301, 45, 90, 0, 0.1f, -2, 11, TURTLE, FOX),
        p("Good Neighbours", "Swap dyes and become allies", 17, 21, Land.MEADOW, 1406, 48, 100, 0, 0.1f, -2, TURTLE, RAM, CRANE),
        p("Stone Pass", "Hills, walls, and hungry wolves", 17, 21, Land.HILLS, 1501, 50, 100, 0, 0.2f, -2, 12, WOLF, RAM),
        p("The Wonder Race", "Wonders are worth 7 stars here", 18, 22, Land.MEADOW, 1602, 52, 120, RACE, 0.2f, -2, WOLF, PEACOCK, CRANE, RAM),
        p("Scattered Isles", "Every people has an island", 20, 24, Land.ISLANDS, 32, 55, 110, 0, 0.2f, -2, 13, TURTLE, CRANE, FOX),
        p("Old Quarrel", "At war with you from the first turn", 18, 23, Land.WOODS, 1803, 55, 115, FEUD, 0.15f, -2, CRANE, WOLF, FOX),
        p("Dry Lands", "Good land is far apart", 21, 25, Land.DRY, 1903, 60, 120, 0, 0.15f, -2, 14, FOX, RAM, PEACOCK),
        p("Three Towns Each", "Nobody may found more than three towns", 20, 24, Land.MEADOW, 2004, 55, 100, FEW, 0.3f, -1, 15, PEACOCK, CRANE, WOLF),
        p("Sworn Friends", "Your rivals are allies", 21, 26, Land.LAKES, 2102, 60, 130, ALLIES, 0.3f, -1, 16, WOLF, FOX),
        p("Quiet Years", "No fighting at all", 22, 27, Land.MEADOW, 2203, 60, 150, PEACE, 0.3f, -1, 17, RAM, TURTLE, PEACOCK),
        p("The Late Start", "The others began before you", 21, 26, Land.HILLS, 2305, 62, 140, HEADSTART, 0.4f, -1, 18, CRANE, PEACOCK, RAM),
        p("Moth Summer", "Nests everywhere, and they never rest", 22, 27, Land.WOODS, 2402, 62, 140, SWARM, 0.3f, -1, 19, FOX, TURTLE, CRANE),
        p("Short Rope", "Only 30 turns, and most stars win", 18, 22, Land.LAKES, 2505, 30, 999, 0, 0.5f, -1, 20, PEACOCK, RAM, FOX),
        p("Wolf Winter", "Two warlike peoples, at war with you", 22, 28, Land.WOODS, 2607, 65, 150, FEUD, 0.5f, -1, 21, WOLF, FOX),
        p("Island Kings", "Four rivals across the sea", 26, 32, Land.ISLANDS, 380, 75, 170, 0, 0.3f, -1, 22, TURTLE, CRANE, PEACOCK, WOLF),
        p("Desert Wonders", "Far-off towns, wonders worth 7 stars", 25, 31, Land.DRY, 2803, 75, 190, RACE, 0.3f, -1, 23, RAM, FOX, PEACOCK),
        p("Open Skies", "The whole world is known from the start", 24, 30, Land.HILLS, 2907, 72, 180, OPEN, 0.35f, -1, 24, WOLF, CRANE, TURTLE),
        p("Five Peoples", "Four rivals, much land", 28, 34, Land.MEADOW, 3007, 85, 210, 0, 0.3f, -1, 25, FOX, RAM, CRANE, WOLF),
        p("The Long Sea", "Harbours, ships, pearls", 30, 36, Land.ISLANDS, 3108, 90, 210, 0, 0.3f, -1, -1, TURTLE, PEACOCK, FOX, CRANE),
        p("Iron Winter", "They all know how to fight", 28, 34, Land.HILLS, 3203, 85, 210, FEUD, 0.3f, -1, -1, WOLF, RAM, FOX),
        p("The Great World", "Six peoples, one world, all you know", 32, 40, Land.LAKES, 3305, 100, 250, 0, 0.5f, 0, 26, WOLF, CRANE, TURTLE, PEACOCK, RAM),
    };

    /** The cat's lesson that helps most in each world, or -1. */
    public static final int[] LESSON = {-1, 3, 4, 8, 9, 11, 2, 1, 10, 5, 6, 7, 0, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1};

    /** How strong the rivals are, in a word. */
    public static String strength(Plan q) { float v = q.skill; return v < 0.12f ? "very gentle" : v < 0.25f ? "gentle" : v < 0.4f ? "fair" : v < 0.7f ? "strong" : v < 1f ? "very strong" : "masters"; }
    /** What the rivals gather beyond the rules, said openly. */
    public static String edge(Plan q) { return q.extra < 0 ? "They gather " + -q.extra + " less a turn" : q.extra > 0 ? "They gather " + q.extra + " more a turn" : ""; }

    /** The rivals' peoples in a game for people `mine`: nobody meets their own. */
    static int[] rivals(Plan q, int mine) {
        int[] r = new int[q.rivals.length];
        for (int i = 0; i < r.length; i++) {
            int k = q.rivals[i];
            boolean used = true;
            while (used) { used = k == mine; for (int j = 0; j < i; j++) if (r[j] == k) used = true; if (!used) for (int j = i + 1; j < r.length; j++) if (k != q.rivals[i] && q.rivals[j] == k) used = true; if (used) k = (k + 1) % 6; }
            r[i] = k;
        }
        return r;
    }
    public static World make(Plan q, int mine) {
        World w = Land.make(q.w, q.h, q.rivals.length + 1, q.country, q.seed, q.rows, q.goal, q.rule);
        w.human = true;
        w.p[0].people = mine;
        int[] r = rivals(q, mine);
        for (int i = 0; i < r.length; i++) { w.p[i + 1].people = r[i]; w.p[i + 1].extra = q.extra; }
        w.start();
        return w;
    }
    public static Mind[] minds(Plan q, World w) {
        Mind[] m = new Mind[w.players];
        for (int i = 1; i < m.length; i++) m[i] = new Mind(i, Mind.temper(w.p[i].people), q.skill, (int) q.seed * 31 + i);
        return m;
    }

    /** A free game from its choices: size, country, rivals, strength, length. */
    public static Plan free(int[] f, long seed) {
        int[][] size = {{14, 17, 45}, {19, 23, 58}, {25, 31, 78}, {32, 40, 98}};
        int n = Math.min(f[2] + 1, mostRivals(f[0]));
        float[] skill = {0.15f, 0.5f, 0.85f, 1};
        Plan q = p("Free game", "", size[f[0]][0], size[f[0]][1], f[1], seed, Math.round(size[f[0]][2] * new float[]{0.7f, 1, 1.35f}[f[4]] / 5) * 5, 0, 0, skill[f[3]], f[3] == 0 ? -1 : f[3] == 3 ? 2 : 0, -1, new int[n]);
        q.goal = Math.round(q.rows * new float[]{2.0f, 2.2f, 2.35f, 2.5f}[f[0]] / 10) * 10;
        int first = (int) (seed / 7 % 6), step = seed / 3 % 2 == 0 ? 1 : 5;
        for (int i = 0; i < n; i++) q.rivals[i] = (first + i * step) % 6;
        return q;
    }
    /** How many rivals find room in a world of this size. */
    public static int mostRivals(int size) { return size == 0 ? 2 : size == 1 ? 4 : 5; }

    /** Looms: the beams that the world hangs in, won along the way. */
    public static final String[] LOOM = {"Oak", "Indigo", "Walnut", "Moss", "Saffron", "Rose", "Lagoon", "Plum", "Ivory", "Ember", "Night", "Meadow", "Terracotta", "Storm", "Blossom", "Gold", "Rainbow", "Sunrise"};
    /** Two plies for the upright beams, two for the others. */
    public static final int[][] BEAM = {{0x7A4C2C, 0x8E5C36, 0x9A6438, 0x84522E}, {0x24406E, 0x4E78B8, 0xDEA43A, 0x24406E}, {0x4A3228, 0x6E4C3A, 0xD0A060, 0x4A3228}, {0x4E6238, 0x86A058, 0xE6C468, 0x4E6238}, {0xC88A28, 0xF6CC60, 0x7A2A24, 0xC88A28},
        {0xB4485E, 0xF0A8B0, 0xF4E6D4, 0xB4485E}, {0x1C6E70, 0x4CB8AE, 0xF0C860, 0x1C6E70}, {0x5A2A56, 0xA060A0, 0xD89A50, 0x5A2A56}, {0xD6C49C, 0xFFF6DC, 0x9C3A2C, 0xD6C49C}, {0xC04E1C, 0xF6A040, 0x3A2A30, 0xC04E1C}, {0x232A3E, 0x58688C, 0x8CB0C4, 0x232A3E},
        {0x7A9E3A, 0xC4E070, 0xE86048, 0x7A9E3A}, {0xB0603C, 0xE8A078, 0x2E5A5E, 0xB0603C}, {0x4E5E6C, 0x94A8B4, 0xC8D4D4, 0x4E5E6C}, {0x9E3668, 0xF0B8D0, 0x3E6A3A, 0x9E3668}, {0xC9921C, 0xFFE48A, 0x6A1E22, 0xF0B828}, {0xD93A2A, 0xF6B828, 0x2A6FD0, 0x6DB04E}, {0xE0506A, 0xFFC04A, 0x4A2A6A, 0xF08A3A}};
}
