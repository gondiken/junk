package rule.game;

import rule.sim.Land;
import rule.sim.Mind;
import rule.sim.World;

/** The journey: twenty-four carpets, each with something of its own, harder as it goes on. */
public final class Worlds {
    private Worlds() { }
    public static final class Plan {
        public String name, news;
        public int w, h, country, rows, goal, rule, extra;
        public long seed;
        /** Peoples of the rivals and their characters. */
        public int[] rivals, minds;
        public float skill;
        /** What winning brings: a people (0 to 5), a border (10 and up), or -1. */
        public int prize;
    }
    /** Characters of rivals. */
    public static final int CALM = 0, GROWER = 1, SETTLER = 2, WARRIOR = 3, BUILDER = 4, TRADER = 5, EVEN = 6;
    public static float[] mind(int k) {
        float[] t = Mind.even();
        switch (k) {
            case CALM: t[Mind.ARMY] = 0.3f; t[Mind.BOLD] = 0.2f; break;
            case GROWER: t[Mind.GROW] = 1.4f; t[Mind.SPREAD] = 0.8f; t[Mind.BOLD] = 0.5f; break;
            case SETTLER: t[Mind.SPREAD] = 1.6f; t[Mind.BOLD] = 0.8f; break;
            case WARRIOR: t[Mind.ARMY] = 1.8f; t[Mind.BOLD] = 2; break;
            case BUILDER: t[Mind.WONDER] = 1.9f; t[Mind.BOLD] = 0.6f; break;
            case TRADER: t[Mind.TRADE] = 1.7f; t[Mind.HONOUR] = 1.4f; t[Mind.BOLD] = 0.4f; break;
            default:
        }
        return t;
    }
    private static Plan p(String name, String news, int w, int h, int country, long seed, int rows, int goal, int rule, float skill, int extra, int prize, int... pairs) {
        Plan q = new Plan();
        q.name = name; q.news = news; q.w = w; q.h = h; q.country = country; q.seed = seed; q.rows = rows; q.goal = goal; q.rule = rule; q.skill = skill; q.extra = extra; q.prize = prize;
        q.rivals = new int[pairs.length / 2]; q.minds = new int[pairs.length / 2];
        for (int i = 0; i < q.rivals.length; i++) { q.rivals[i] = pairs[i * 2]; q.minds[i] = pairs[i * 2 + 1]; }
        return q;
    }
    static final int FOX = 0, RAM = 1, PEACOCK = 2, TURTLE = 3, WOLF = 4, CRANE = 5;
    public static final Plan[] ALL = {
        p("First Knots", "Grow a town, found another", 8, 10, Land.MEADOW, 252, 16, 9, World.PEACE, 0.05f, -3, RAM, RAM, CALM),
        p("Two Hills", "Soldiers may fight", 9, 11, Land.MEADOW, 258, 20, 15, 0, 0.05f, -3, 10, CRANE, CALM),
        p("Deep Woods", "Woods shelter whoever stands in them", 9, 11, Land.FOREST, 220, 22, 18, 0, 0.2f, -1, PEACOCK, PEACOCK, WARRIOR),
        p("Lake Country", "Fish, and boats to cross the water", 10, 12, Land.LAKES, 395, 24, 20, 0, 0f, -1, 11, TURTLE, SETTLER),
        p("Three Neighbours", "Two rivals: make friends by road", 11, 13, Land.MEADOW, 114, 26, 22, 0, 0.3f, -1, TURTLE, RAM, TRADER, CRANE, CALM),
        p("Stone Pass", "Mountains, walls and a warlike rival", 10, 12, Land.HILLS, 266, 25, 22, 0, 0.5f, -1, 12, WOLF, WARRIOR),
        p("The Wonder Race", "Wonders are worth 5 stars here", 11, 13, Land.MEADOW, 182, 26, 26, World.RACE, 0.25f, -2, WOLF, PEACOCK, BUILDER, RAM, BUILDER),
        p("Scattered Isles", "Every people has an island", 11, 13, Land.ISLANDS, 32, 26, 22, 0, 0.25f, -2, 13, TURTLE, TRADER, CRANE, SETTLER),
        p("Old Quarrel", "They are at war with you from the start", 10, 13, Land.FOREST, 306, 26, 24, World.FEUD, 0.55f, 0, CRANE, WOLF, EVEN),
        p("Dry Lands", "Few springs, far apart", 12, 14, Land.DRY, 264, 28, 24, 0, 0.7f, 0, 14, FOX, SETTLER, RAM, GROWER),
        p("Three Towns Each", "Nobody may found more than two towns", 11, 13, Land.MEADOW, 317, 28, 24, World.FEW, 0.35f, -1, 15, PEACOCK, GROWER, CRANE, BUILDER),
        p("Sworn Friends", "Your two rivals are allies", 11, 14, Land.LAKES, 56, 28, 26, World.ALLIES, 0.65f, -1, 16, WOLF, WARRIOR, FOX, EVEN),
        p("Quiet Years", "No fighting at all", 12, 14, Land.MEADOW, 167, 26, 28, World.PEACE, 0.5f, -1, 17, RAM, GROWER, TURTLE, TRADER),
        p("The Late Start", "The others already have two towns", 11, 14, Land.HILLS, 49, 28, 26, World.HEADSTART, 0.8f, 1, 18, CRANE, SETTLER, PEACOCK, CALM),
        p("Four Corners", "Three rivals", 13, 16, Land.MEADOW, 233, 28, 26, 0, 0.65f, -1, 19, FOX, EVEN, TURTLE, TRADER, WOLF, WARRIOR),
        p("Short Carpet", "Only 14 turns", 10, 12, Land.LAKES, 66, 14, 99, 0, 0.95f, -1, 20, PEACOCK, GROWER, RAM, SETTLER),
        p("Wolf Winter", "Two warlike rivals, at war with you", 11, 14, Land.FOREST, 135, 28, 26, World.FEUD, 0.7f, -1, 21, WOLF, WARRIOR, FOX, WARRIOR),
        p("Island Kings", "Three rivals across the sea", 13, 16, Land.ISLANDS, 380, 28, 26, 0, 0.95f, 0, 22, TURTLE, SETTLER, CRANE, TRADER, PEACOCK, BUILDER),
        p("Desert Wonders", "Few springs, wonders worth 5 stars", 12, 14, Land.DRY, 223, 28, 28, World.RACE, 0.8f, 0, 23, RAM, BUILDER, FOX, EVEN),
        p("The Great Carpet", "Everything you know", 13, 17, Land.LAKES, 150, 30, 30, 0, 1f, 2, 24, WOLF, EVEN, CRANE, SETTLER, TURTLE, BUILDER),
    };

    /** The cat's lesson that helps most in each world, or -1. */
    public static final int[] LESSON = {-1, 3, 4, 2, 6, 7, 5, 1, 8, 9, 0, -1, -1, -1, -1, -1, -1, -1, -1, -1};

    /** How strong the rivals are, in a word. */
    public static String strength(Plan q) { float v = q.skill + q.extra * 0.3f; return v < -0.4f ? "very gentle" : v < 0.05f ? "gentle" : v < 0.45f ? "fair" : v < 0.8f ? "strong" : v < 1.05f ? "very strong" : "masters"; }

    /** A game for people number `mine` against the plan's rivals. */
    public static World make(Plan q, int mine) {
        World w = Land.make(q.w, q.h, q.rivals.length + 1, q.country, q.seed, q.rows, q.goal);
        w.human = true;
        w.rule = q.rule;
        w.p[0].people = mine;
        for (int i = 0; i < q.rivals.length; i++) {
            int k = q.rivals[i];
            // Nobody meets their own people: the place is taken by whoever is left over.
            boolean used = true;
            while (used) { used = k == mine; for (int j = 0; j < i; j++) if (w.p[j + 1].people == k) used = true; if (used) k = (k + 1) % 6; }
            w.p[i + 1].people = k;
            w.extra[i + 1] = q.extra;
        }
        w.start();
        return w;
    }
    public static Mind[] minds(Plan q) {
        Mind[] m = new Mind[q.rivals.length + 1];
        for (int i = 1; i < m.length; i++) m[i] = new Mind(i, mind(q.minds[i - 1]), q.skill, (int) q.seed * 31 + i);
        return m;
    }

    public static final String[] BORDER = {"Madder", "Indigo", "Walnut", "Moss", "Saffron", "Rose", "Lagoon", "Aubergine", "Ivory", "Ember", "Night", "Meadow", "Terracotta", "Storm", "Plum blossom", "Gold"};
    /** Field, stripes, stripes, inner edge. */
    public static final int[][] DYE = {{0x8E2A28, 0xDEA43A, 0xEEE1C6, 0x20365C}, {0x24406E, 0xDEA43A, 0xEEE1C6, 0x9C2E28}, {0x4A3228, 0xD0A060, 0xEEE1C6, 0x8E2A28}, {0x4E6238, 0xE6C468, 0xEEE1C6, 0x7A2A24}, {0xC88A28, 0x7A2A24, 0xF4E6C4, 0x24406E},
        {0xB4685E, 0xF0D8A0, 0xF4E6D4, 0x5A2A44}, {0x1C6E70, 0xF0C860, 0xE8E4CC, 0x8E3A28}, {0x5A2A46, 0xD89A50, 0xEAD8C8, 0x2A4870}, {0xD6C49C, 0x9C3A2C, 0x3A5A7C, 0x4A3228}, {0xB04E24, 0xF2C04C, 0xF2E2C0, 0x3A2A30}, {0x232A3E, 0x8CB0C4, 0xE8DCC0, 0xC8902E},
        {0x7A8E4A, 0xF2D88A, 0xF6ECD0, 0xA8483A}, {0xA85A3C, 0x2E5A5E, 0xF0E0C2, 0x3A2822}, {0x4E5E6C, 0xC8D4D4, 0xEEE4D0, 0x9A3A30}, {0x7E3658, 0xF0B8A8, 0xF6E6DA, 0x3E5A3A}, {0xB98A2C, 0xF6E2A0, 0x6A1E22, 0x1E1A20}};
}
