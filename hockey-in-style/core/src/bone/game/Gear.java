package bone.game;

import bone.gfx.*;
import bone.sim.Kind;

/** Everything that can be won. Saved by its place in the list: only add at the end. */
public final class Gear {
    public static final int STAIN = 0, STICK = 1, PUCK = 2, KEEPER = 3, PIECE = 4;
    public static final String[] TYPE = {"Stain", "Sticks", "Puck", "Keeper", "Pieces"};

    public static final class Item {
        public final int type, a, b;
        public final String name;

        Item(int type, String name, int a, int b) {
            this.type = type;
            this.name = name;
            this.a = a;
            this.b = b;
        }
    }

    public static final Item[] ALL = {
        new Item(STAIN, "Plain Ivory", 0xE8D5AE, 0x2E6F78), new Item(STICK, "Ash", 0x9A6A38, 0), new Item(PUCK, "Amber", 0xF0962A, 0), new Item(KEEPER, "Sea Shield", 0xE8D5AE, 0x2E6F78),
        new Item(PIECE, "Page", 0, 0), new Item(PIECE, "Knight", 1, 0), new Item(PIECE, "Bishop", 2, 0), new Item(PIECE, "Rook", 3, 0), new Item(PIECE, "Queen", 4, 0), new Item(PIECE, "King", 5, 0),
        new Item(STAIN, "Sea Green", 0x3F8478, 0xE4C98C), new Item(STAIN, "Honey", 0xD89A3C, 0x5A3018), new Item(STAIN, "Woad Blue", 0x3A6CA8, 0xE8DCC0), new Item(STAIN, "Rose Hip", 0xD2685A, 0xF0DDB8),
        new Item(STAIN, "Birch Leaf", 0xA9B24A, 0x4A5A2A), new Item(STAIN, "Heather", 0x9478B4, 0xEEE2C8), new Item(STAIN, "Winter Sky", 0x9CC8DC, 0x2A4A6A), new Item(STAIN, "White Gold", 0xF4E6C0, 0xD8982C),
        new Item(STICK, "Cherry", 0x8A2E1E, 0), new Item(STICK, "Willow", 0xD0B46A, 0), new Item(STICK, "Black Oak", 0x2E211A, 0), new Item(STICK, "Blue Pine", 0x2E5C86, 0), new Item(STICK, "Whalebone", 0xECE0C4, 0), new Item(STICK, "Holly", 0x2E6A3C, 0), new Item(STICK, "Gilded", 0xE0A030, 0),
        new Item(PUCK, "Ruby Glass", 0xE8442E, 0), new Item(PUCK, "Lime Glass", 0xB4D83A, 0), new Item(PUCK, "Copper", 0xE07848, 0), new Item(PUCK, "Moonstone", 0xF2EBD8, 0), new Item(PUCK, "Turquoise", 0x3CD0C0, 0), new Item(PUCK, "Rose Quartz", 0xF49AA8, 0),
        new Item(KEEPER, "Fire Shield", 0xE8D5AE, 0xC8502A), new Item(KEEPER, "Forest Shield", 0xC9B98A, 0x3E6A3A), new Item(KEEPER, "Night Shield", 0xDCD0B8, 0x2C3464), new Item(KEEPER, "Sun Shield", 0xE8D5AE, 0xE4A82E), new Item(KEEPER, "Berry Shield", 0xE4CFC0, 0x8A2A52),
        new Item(STAIN, "Coral", 0xE88A5E, 0x3A6A70), new Item(STAIN, "Old Rose", 0xC48A8A, 0x5A2A3A), new Item(STAIN, "Royal", 0x4A3A8A, 0xE4B040), new Item(KEEPER, "Royal Shield", 0xE8D5AE, 0x4A3A8A),
    };
    /** The first ten are pieces and what everybody starts with; owned from the start: */
    static final int[] FIRST = {0, 1, 2, 3, 4};

    /** What each match gives. */
    static final int[] PRIZE = {5, 10, 7, 18, 25, 32, 31, 12, 6, 19, 26, 35, 13, 8, 20, 14, 27, 33, 15, 21, 28, 34, 16, 22, 29, 36, 23, 9, 11, 30, 37, 24, 39, 17, 38, -1};

    static int find(int type, int from, int step, boolean[] owned) {
        for (int i = from + step; i >= 0 && i < ALL.length; i += step) if (ALL[i].type == type && owned[i]) return i;
        return -1;
    }

    /** The match that gives a thing, or -1. */
    static int from(int item) {
        for (int i = 0; i < PRIZE.length; i++) if (PRIZE[i] == item) return i;
        return -1;
    }

    static Coat team(Save s) {
        Item c = ALL[s.worn[STAIN]];
        return new Coat("mine" + s.worn[STAIN] + "." + s.worn[STICK], c.a, c.b, ALL[s.worn[STICK]].a);
    }

    /** What rivals wear against us: their own colours, or their second set when those look like ours. */
    static Coat rival(Save s, Coat own) {
        int mine = ALL[s.worn[STAIN]].a;
        if (apart(mine, own.rgb(0)) >= 224) return own;
        int best = 0;
        for (int i = 1; i < AWAY.length; i++) if (apart(mine, AWAY[i][0]) > apart(mine, AWAY[best][0])) best = i;
        return new Coat("away" + best, AWAY[best][0], AWAY[best][1], 0x3A2418);
    }

    private static final int[][] AWAY = {{0xB02A20, 0xF0D8A8}, {0x587492, 0xD2DCE2}, {0xD89A3C, 0x5A3018}};

    /** How different two colours look, 0 to about 700. */
    static float apart(int a, int b) {
        float r = ((a >> 16 & 255) + (b >> 16 & 255)) / 2f, x = (a >> 16 & 255) - (b >> 16 & 255), y = (a >> 8 & 255) - (b >> 8 & 255), z = (a & 255) - (b & 255);
        return (float) Math.sqrt((2 + r / 256) * x * x + 4 * y * y + (3 - r / 256) * z * z);
    }

    static Coat keeper(Save s) {
        Item c = ALL[s.worn[KEEPER]];
        return new Coat("keep" + s.worn[KEEPER] + "." + s.worn[STICK] + "." + s.worn[STAIN], ALL[s.worn[STAIN]].a, c.b, ALL[s.worn[STICK]].a);
    }

    static Coat puck(int item) { return new Coat("puck" + item, 0, 0, 0).gilt(ALL[item].a); }

    static Kind kind(int item) { return Kind.values()[ALL[item].a]; }

    static int piece(Kind k) { return 4 + k.ordinal(); }
}
