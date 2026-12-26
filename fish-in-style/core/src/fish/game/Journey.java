package fish.game;

import fish.gfx.Person;
import fish.sim.*;

/** The thirty-six waters, from the mill pond down to the deep sea. */
public final class Journey {
    private Journey() { }

    public static final String[] REGIONS = {"Mill Pond", "Salmon River", "Frozen Lake", "Night Marsh", "Rocky Coast", "Deep Sea"};
    public static final int COUNT = 36;
    private static final int W = Lure.WORM, F = Lure.FEATHER, S = Lure.SPOON, M = Lure.MINNOW, T = Lure.STRING, L = Lure.LAMP;
    private static final int WEEDS = Water.WEEDS, ROOTS = Water.ROOTS, ROCK = Water.ROCK;
    private static final int ROACH = 0, PERCH = 1, CARP = 2, TROUT = 3, GRAYLING = 4, SALMON = 5, CHAR = 6, BURBOT = 7, STURGEON = 8, EEL = 9, CATFISH = 10, PIKE = 11, MACKEREL = 12, BASS = 13,
        FLOUNDER = 14, OCTOPUS = 15, TUNA = 16, SWORDFISH = 17, SQUID = 18, ANGLER = 19, COELACANTH = 20;

    /** What a won water gives: a place in Gear.ALL, or -1 where the fish itself is the prize. */
    public static final int[] PRIZE = {5, 6, -1, 7, 9, 8, -1, 10, -1, 11, 12, 13, -1, 14, 16, -1, -1, 15, -1, 17, 18, -1, 19, 20, 21, -1, -1, 22, -1, 23, -1, 24, -1, -1, -1, 25};

    public static int region(int water) { return water / 6; }

    /** The rivals, one at the end of each region. */
    public static final Person.Look[] RIVALS = {
        new Person.Look("head_gran", null, "vest", "boat_basket", "rod_cane"),
        new Person.Look("head_captain", "hat_cap", "oil", "boat_dory", "rod_bamboo"),
        new Person.Look("head_heron", "hat_wool", "vest", "boat_plank", "rod_bone"),
        new Person.Look("head_cat", "hat_straw", "stripe", "boat_canoe", "rod_twig"),
        new Person.Look("head_walrus", "hat_oil", "oil", "boat_dory", "rod_bone"),
        new Person.Look("head_gran", "hat_flowers", "stripe", "boat_dragon", "rod_glass")};

    private static Water w(int[] box, int[][] fish, int[][] want, int[]... cover) {
        Water q = new Water();
        q.box = box;
        q.fish = fish;
        q.want = want;
        q.cover = cover;
        return q;
    }

    private static int[] a(int... v) { return v; }
    private static int[][] m(int[]... v) { return v; }

    /** Builds a water; try n shifts the fish a little. */
    public static Water water(int n, int again) {
        Water q;
        switch (n) {
            // ---- Mill Pond: wait, strike, pull
            case 0: q = w(a(W), m(a(ROACH, 4, 115)), m(a(ROACH, 2)), a(ROCK, 88, 16, 9)); break;
            case 1: q = w(a(W), m(a(ROACH, 3, 100), a(PERCH, 3, 105)), m(a(ROACH, 1), a(PERCH, 1)), a(ROCK, 60, 18, 10)); break;
            case 2: q = w(a(W), m(a(ROACH, 3, 105), a(PERCH, 3, 120)), m(a(PERCH, 2)), a(WEEDS, 80, 20, 40)); break;
            case 3: q = w(a(W), m(a(ROACH, 2, 90), a(CARP, 2, 100)), m(a(CARP, 2)), a(WEEDS, 84, 16, 34), a(ROCK, 40, 16, 9)); break;
            case 4: q = w(a(W, S), m(a(PERCH, 3, 115), a(CARP, 2, 105), a(ROACH, 2, 100)), m(a(PERCH, 1), a(CARP, 1), a(ROACH, 1)), a(WEEDS, 55, 18, 30)); break;
            case 5: q = w(a(S, W), m(a(CARP, 3, 105), a(PERCH, 4, 110), a(ROACH, 2, 95)), m(), a(WEEDS, 86, 16, 26)); q.rival = 0.062f; q.hooks = 3; break;
            // ---- Salmon River: current, leaps, roots
            case 6: q = w(a(F), m(a(GRAYLING, 3, 105)), m(a(GRAYLING, 2)), a(ROCK, 70, 18, 11)); q.flow = 0.45f; break;
            case 7: q = w(a(F, S), m(a(TROUT, 3, 105), a(GRAYLING, 2, 95)), m(a(TROUT, 2)), a(ROCK, 60, 22, 12)); q.flow = 0.3f; break;
            case 8: q = w(a(F, S), m(a(TROUT, 3, 110), a(GRAYLING, 3, 100)), m(a(TROUT, 1), a(GRAYLING, 1)), a(ROOTS, 82, 22, 42)); q.flow = 0.35f; break;
            case 9: q = w(a(S, F), m(a(SALMON, 2, 100), a(TROUT, 2, 100)), m(a(SALMON, 1), a(TROUT, 1)), a(ROCK, 50, 20, 12)); q.flow = 0.5f; break;
            case 10: q = w(a(S, F, W), m(a(SALMON, 2, 105), a(TROUT, 2, 105), a(GRAYLING, 2, 105)), m(a(SALMON, 1), a(TROUT, 1), a(GRAYLING, 1)), a(ROOTS, 78, 20, 38), a(ROCK, 38, 16, 10)); q.flow = -0.45f; break;
            case 11: q = w(a(S, F, W), m(a(SALMON, 3, 110), a(TROUT, 4, 110), a(GRAYLING, 3, 100)), m(), a(ROOTS, 50, 18, 34)); q.flow = 0.3f; q.rival = 0.35f; q.hooks = 4; break;
            // ---- Frozen Lake: a hole, a sulker, a thief
            case 12: q = w(a(S, W), m(a(CHAR, 4, 105)), m(a(CHAR, 2)), a(ROCK, 80, 18, 10)); break;
            case 13: q = w(a(W, S), m(a(BURBOT, 2, 100), a(CHAR, 2, 95)), m(a(BURBOT, 1), a(CHAR, 1)), a(ROCK, 60, 24, 12)); break;
            case 14: q = w(a(S, W), m(a(CHAR, 4, 100), a(PIKE, 1, 85, 90)), m(a(CHAR, 2)), a(WEEDS, 86, 18, 40)); q.thief = true; break;
            case 15: q = w(a(S, W), m(a(CHAR, 3, 85), a(PERCH, 3, 90), a(PIKE, 1, 100, 78)), m(a(PIKE, 1)), a(WEEDS, 84, 16, 34)); q.thief = true; q.lures = 2; break;
            case 16: q = w(a(W, S), m(a(STURGEON, 1, 100, 62), a(BURBOT, 1, 100), a(CHAR, 2, 100)), m(a(STURGEON, 1)), a(ROCK, 86, 18, 12)); break;
            case 17: q = w(a(W, S), m(a(STURGEON, 2, 80), a(BURBOT, 3, 105), a(CHAR, 5, 110)), m(), a(WEEDS, 86, 14, 26)); q.rival = 0.09f; q.hooks = 3; break;
            // ---- Night Marsh: dark, crayfish, cats
            case 18: q = w(a(L), m(a(EEL, 3, 100)), m(a(EEL, 2)), a(WEEDS, 82, 20, 36)); q.night = true; break;
            case 19: q = w(a(L, W), m(a(CATFISH, 2, 95), a(EEL, 2, 95)), m(a(CATFISH, 1), a(EEL, 1)), a(ROOTS, 80, 22, 40)); q.night = true; break;
            case 20: q = w(a(W, L), m(a(CARP, 2, 110), a(EEL, 2, 105), a(ROACH, 2, 100)), m(a(CARP, 1), a(EEL, 1)), a(WEEDS, 86, 16, 34), a(ROCK, 50, 14, 8)); q.night = true; q.crabs = 1; break;
            case 21: q = w(a(M, L), m(a(PIKE, 2, 100), a(PERCH, 3, 105), a(CATFISH, 1, 90)), m(a(PIKE, 1), a(PERCH, 1)), a(WEEDS, 80, 20, 42), a(ROOTS, 45, 14, 26)); q.night = true; q.lures = 2; break;
            case 22: q = w(a(L, W, M), m(a(CATFISH, 1, 84, 70), a(EEL, 2, 105), a(PIKE, 1, 95, 85)), m(a(CATFISH, 1), a(EEL, 1)), a(ROOTS, 60, 18, 34)); q.night = true; q.flow = 0.2f; q.crabs = 1; q.thief = true; break;
            case 23: q = w(a(L, W, M), m(a(CATFISH, 2, 110), a(EEL, 4, 105), a(PIKE, 2, 95), a(PERCH, 3, 110)), m(), a(WEEDS, 14, 16, 32)); q.night = true; q.rival = 0.60f; q.hooks = 4; break;
            // ---- Rocky Coast: three on a line, swell, flatfish, jellyfish, octopus
            case 24: q = w(a(T), m(a(MACKEREL, 9, 107)), m(a(MACKEREL, 6)), a(ROCK, 78, 22, 13)); q.swell = 0.06f; q.lures = 2; break;
            case 25: q = w(a(M, T), m(a(BASS, 3, 105), a(MACKEREL, 3, 95)), m(a(BASS, 2), a(MACKEREL, 1)), a(WEEDS, 80, 20, 46), a(ROCK, 45, 18, 11)); q.swell = 0.13f; break;
            case 26: q = w(a(W, S), m(a(FLOUNDER, 3, 105), a(BASS, 2, 100)), m(a(FLOUNDER, 2)), a(ROCK, 84, 16, 10)); q.crabs = 1; q.swell = 0.06f; break;
            case 27: q = w(a(M, T, W), m(a(BASS, 2, 115), a(MACKEREL, 4, 100), a(FLOUNDER, 1, 105)), m(a(BASS, 1), a(MACKEREL, 2), a(FLOUNDER, 1)), a(WEEDS, 86, 14, 40)); q.jellies = 2; q.swell = 0.06f; break;
            case 28: q = w(a(L, W, M), m(a(OCTOPUS, 2, 105), a(FLOUNDER, 2, 100), a(BASS, 1, 110)), m(a(OCTOPUS, 1), a(BASS, 1)), a(ROCK, 72, 26, 18), a(WEEDS, 14, 12, 30)); q.swell = 0.10f; q.crabs = 1; break;
            case 29: q = w(a(M, T, L, W), m(a(OCTOPUS, 1, 110, 50), a(BASS, 4, 115), a(MACKEREL, 5, 105), a(FLOUNDER, 2, 110)), m(), a(ROCK, 50, 22, 14)); q.jellies = 1; q.swell = 0.10f; q.rival = 0.69f; q.hooks = 5; break;
            // ---- Deep Sea
            case 30: q = w(a(L), m(a(SQUID, 4, 105)), m(a(SQUID, 3)), a(ROCK, 80, 20, 14)); q.night = true; q.jellies = 1; break;
            case 31: q = w(a(S, T), m(a(TUNA, 2, 68), a(MACKEREL, 3, 100)), m(a(TUNA, 1), a(MACKEREL, 2)), a(ROCK, 30, 16, 10)); q.swell = 0.13f; q.lures = 2; break;
            case 32: q = w(a(L), m(a(ANGLER, 2, 105), a(SQUID, 2, 95)), m(a(ANGLER, 1), a(SQUID, 1)), a(ROCK, 55, 26, 18)); q.night = true; q.crabs = 1; break;
            case 33: q = w(a(M, S), m(a(SWORDFISH, 1, 84, 66), a(TUNA, 1, 80, 45)), m(a(SWORDFISH, 1), a(TUNA, 1)), a(ROCK, 80, 18, 12)); q.swell = 0.16f; q.jellies = 1; break;
            case 34: q = w(a(L), m(a(COELACANTH, 1, 69, 70), a(ANGLER, 1, 100), a(SQUID, 2, 100)), m(a(COELACANTH, 1), a(SQUID, 1)), a(ROCK, 50, 30, 20)); q.night = true; q.jellies = 1; break;
            default: q = w(a(M, L, S, T), m(a(SWORDFISH, 1, 95, 50), a(TUNA, 2, 95), a(SQUID, 3, 110), a(ANGLER, 1, 110), a(MACKEREL, 4, 110)), m(), a(ROCK, 50, 24, 16)); q.swell = 0.10f; q.rival = 0.72f; q.hooks = 5;
        }
        q.place = n;
        q.name = REGIONS[region(n)];
        q.seed = 3 + n * 7 + again * 5;
        q.on = region(n) == 1 && !q.contest() ? Water.JETTY : region(n) == 2 && !q.contest() ? Water.ICE : Water.BOAT;
        if (q.on == Water.ICE) q.seat = 0.24f;
        if (q.contest()) q.seat = 0.22f;
        q.hard = HARD[n];
        q.kind = n == 0;
        if (n >= 6 && n != 10 && n != 19 && n != 22) q.lures = Math.min(q.lures, 2);
        // A single big fish has to be a fight, not a formality; nor may luck be enough for the first mackerel.
        if (n == 5) q.hard += 0.32f;
        if (n == 15) q.hard += 0.10f;
        if (n == 21) q.hard += 0.10f;
        if (n == 24) q.hard += 0.05f;
        if (n == 31) q.hard += 0.08f;
        return q;
    }

    /** How long each kind grows, in centimetres, by place in Kind.ALL. */
    private static final int[] CM = {28, 34, 70, 45, 42, 90, 55, 70, 220, 90, 160, 105, 38, 68, 42, 95, 210, 300, 110, 100, 170};

    public static int cm(int kind, float scale) { return Math.round(CM[kind] * scale); }

    private static final float[] HARD = new float[COUNT];
    static { for (int i = 0; i < COUNT; i++) HARD[i] = i < 3 ? 0 : 0.10f + 0.78f * (float) Math.pow((i - 3) / 32.0, 0.75); }
}
