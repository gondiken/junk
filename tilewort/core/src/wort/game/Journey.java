package wort.game;

import java.util.ArrayList;
import java.util.List;
import wort.rules.Plot;

/** The gardens, their keepers and matches, the puzzles, and everything that can be earned. */
public final class Journey {
    public static final int FLOWER = 0, GLAZE = 1, TILE = 2, SEED = 3;
    /** Your flowers in the order they are earned; the first is there from the start. The names are picture files. */
    public static final String[] FLOWERS = {"marigold", "windlass", "fivestar", "thimble", "oxeye", "ruffle", "lantern", "swirl", "crownwort",
        "button", "pinwheel", "moonrose", "fanwort", "needle", "heartleaf", "dovewing", "emberbell", "lacecap", "sunwheel", "bridalmoss"};
    private static final String[] THEIRS = {"frostcup", "spindle", "nightiris", "glassthistle", "snowsail", "bluecandle", "hoarfern", "inkcrown"};
    /** Your glazes: light and deep tone. */
    public static final int[][] GLAZES = {{0xc23a22, 0x6d130e}, {0xe06a2c, 0x8f300c}, {0xd99a26, 0x864208}, {0xb8485c, 0x5c1428},
        {0xa85c34, 0x4c1f0c}, {0xa01f3e, 0x460818}, {0xec7c60, 0xa03824}, {0xc79a34, 0x5e3a06}};
    /** Glazes of the bare tiles. */
    public static final int[][] TILES = {{0xf3ead6, 0xcdb890}, {0xd3e4d0, 0x93b39a}, {0xf4dccf, 0xcf9f8c}, {0xdce4ec, 0x9fb0c4},
        {0xf3e2ac, 0xc8a254}, {0xf6f5f0, 0xbfbab6}, {0xc6d3ae, 0x8a9c62}, {0xe6dcee, 0xad9cc2}};

    public static final class Match {
        /** Its number among the tiny first gardens, or -1. */
        public int sprout = -1;
        public int index, garden, depth, slack, seeds, kind, item;
        public Plot plot;
    }

    public static final class Garden {
        public String name, keeper, flower;
        /** Raw clay around the board, mortar, and the rival's glaze in two tones. */
        public int table, mortar, light, deep;
        public final Match[] matches = new Match[5];
    }

    public static final class Puzzle {
        public int seeds;
        public Plot plot;
    }

    public final List<Garden> gardens = new ArrayList<Garden>();
    public final List<Match> matches = new ArrayList<Match>();
    /** Tiny gardens that come before everything else; each shows one idea and is over in a few moves. */
    public final List<Match> sprouts = new ArrayList<Match>();
    public final List<Puzzle> puzzles = new ArrayList<Puzzle>();

    public Journey(String sproutText, String gardenText, String puzzleText) {
        Garden g = null;
        int k = 0;
        for (String line : gardenText.trim().split("\n")) {
            String[] f = line.trim().split(" ");
            if (f[0].equals("garden")) {
                g = new Garden();
                g.name = f[1];
                g.keeper = f[2];
                g.table = Integer.parseInt(f[3], 16);
                g.mortar = Integer.parseInt(f[4], 16);
                g.light = Integer.parseInt(f[5], 16);
                g.deep = Integer.parseInt(f[6], 16);
                g.flower = f[7];
                gardens.add(g);
                k = 0;
            } else {
                Match m = new Match();
                m.index = matches.size();
                m.garden = gardens.size() - 1;
                m.depth = Integer.parseInt(f[1]);
                m.slack = Integer.parseInt(f[2]);
                for (char c : f[3].toCharArray()) if (c > '0') m.seeds |= 1 << (c - '0');
                char r = f[4].charAt(0);
                m.kind = r == 'f' ? FLOWER : r == 'g' ? GLAZE : r == 't' ? TILE : SEED;
                m.item = Integer.parseInt(f[4].substring(1));
                m.plot = new Plot(f[5].split("/"));
                matches.add(m);
                g.matches[k++] = m;
            }
        }
        for (String line : sproutText.trim().split("\n")) {
            String[] f = line.trim().split(" ");
            Match m = new Match();
            m.index = -1;
            m.sprout = sprouts.size();
            m.depth = Integer.parseInt(f[0]);
            m.slack = Integer.parseInt(f[1]);
            m.plot = new Plot(f[2].split("/"));
            sprouts.add(m);
        }
        for (String line : puzzleText.trim().split("\n")) {
            String[] f = line.trim().split(" ");
            Puzzle p = new Puzzle();
            p.seeds = Integer.parseInt(f[0]);
            p.plot = new Plot(f[2].split("/"));
            puzzles.add(p);
        }
    }

    /** Where a flower stands on the sheet with all of them. */
    public static int sign(String flower) {
        for (int i = 0; i < FLOWERS.length; i++) if (FLOWERS[i].equals(flower)) return i;
        for (int i = 0; i < THEIRS.length; i++) if (THEIRS[i].equals(flower)) return FLOWERS.length + i;
        return 0;
    }

    /** The match that brings an item, or null for what is there from the start. */
    public Match source(int kind, int item) {
        for (Match m : matches) if (m.kind == kind && m.item == item) return m;
        return null;
    }
}
