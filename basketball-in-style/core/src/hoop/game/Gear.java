package hoop.game;

import hoop.gfx.Look;

/** Clothes and balls. Each is won at one stop of the road; the first few are there from the start. Saved by place in the list: only add at the end. */
public final class Gear {
    private Gear() {}

    public static final int SHIRT = 0, SHORTS = 1, SHOES = 2, BALL = 3, EXTRA = 4, KINDS = 5;
    public static final String[] TITLES = {"Shirts", "Shorts", "Shoes", "Balls", "Extras"};

    public static final class Item {
        public int id, kind, a, b, c;
        public String name;
        /** The stop that gives it, or -1 if it was there from the start. */
        public int stop = -1;
    }

    private static final int CREAM = 0xF6EBD6, INK = 0x2A1A3C, RED = 0xE4502F, GOLD = 0xF2B21B, BLUE = 0x2B59B8, PINK = 0xF07EA6, TEAL = 0x1FA79C, LEAF = 0x6BA644, VIOLET = 0x6A3FA0, SKY = 0x8AD3CC, NAVY = 0x23306B;

    private static Item i(int kind, String name, int a, int b, int c) { Item i = new Item(); i.kind = kind; i.name = name; i.a = a; i.b = b; i.c = c; return i; }

    /** Extras: a is the sort: 0 band, 1 long socks, 2 sleeve. */
    public static final Item[] FIRST = {i(SHIRT, "Yellow shirt", GOLD, RED, 0), i(SHORTS, "Red shorts", RED, CREAM, 0), i(SHOES, "White shoes", CREAM, INK, 0), i(BALL, "Orange ball", 0xEE8130, 0x2A1A2A, 0)};
    public static final Item[] WON = {
        i(SHIRT, "Half and half shirt", RED, GOLD, 4), i(BALL, "Blue and white ball", 0x3E7FD0, CREAM, 0), i(SHOES, "Red shoes", RED, CREAM, 0), i(EXTRA, "Red headband", 0, RED, 0), i(SHORTS, "Night shorts", INK, GOLD, 0), i(SHIRT, "Leaf shirt", CREAM, 0x1F8A6B, 3),
        i(SHORTS, "Sea shorts", TEAL, CREAM, 0), i(BALL, "Melon ball", 0x4FA36B, 0x173F35, 0), i(EXTRA, "Long socks", 1, 0, 0), i(SHIRT, "Wave shirt", TEAL, CREAM, 7), i(SHOES, "Sea shoes", TEAL, INK, 0), i(SHIRT, "Sun shirt", 0xF26B3A, 0xFCE08A, 6),
        i(SHOES, "Violet shoes", VIOLET, CREAM, 0), i(EXTRA, "Arm sleeve", 2, 0, 0), i(BALL, "Night ball", INK, GOLD, 0), i(SHIRT, "Skyline shirt", VIOLET, 0xF9C74A, 5), i(SHORTS, "Violet shorts", VIOLET, 0xF9C74A, 0), i(EXTRA, "Gold headband", 0, GOLD, 0),
        i(SHIRT, "Garden shirt", PINK, 0x14614F, 3), i(SHORTS, "Garden shorts", 0x14614F, PINK, 0), i(BALL, "Pink ball", PINK, INK, 0), i(SHOES, "Leaf shoes", LEAF, INK, 0), i(SHIRT, "Slanted shirt", LEAF, CREAM, 2), i(EXTRA, "Pink headband", 0, PINK, 0),
        i(SHORTS, "Ice shorts", 0xCFE3EE, NAVY, 0), i(SHIRT, "Winter shirt", NAVY, 0xD9363E, 1), i(BALL, "Snowball", 0xFBFBF6, 0x5E9AC6, 0), i(SHOES, "Ice shoes", 0x5E9AC6, CREAM, 0), i(SHIRT, "Snow wave shirt", 0x5E9AC6, 0xFBFBF6, 7), i(EXTRA, "White headband", 0, CREAM, 0),
        i(SHOES, "Gold shoes", GOLD, INK, 0), i(SHORTS, "Gold shorts", GOLD, INK, 0), i(SHIRT, "Fair shirt", INK, PINK, 5), i(BALL, "Golden ball", 0xF7C531, 0x7A3B1E, 0), i(SHIRT, "Star shirt", 0xD9363E, CREAM, 6), i(SHIRT, "Champion shirt", 0xF7C531, INK, 6)};

    public static final Item[] ALL = new Item[FIRST.length + WON.length];

    static {
        for (int k = 0; k < ALL.length; k++) {
            ALL[k] = k < FIRST.length ? FIRST[k] : WON[k - FIRST.length];
            ALL[k].id = k;
            ALL[k].stop = k - FIRST.length;
        }
        for (Item f : FIRST) f.stop = -1;
    }

    public static Item prize(int stop) { return WON[stop]; }

    public static final int[] SKIN = {0xF0C8A0, 0xE0A070, 0xC9845A, 0xB4693F, 0x8A4B2E, 0x6B3A2A, 0x4E2A24}, HAIR = {0x241A22, 0x3B2118, 0x7A3B1E, 0xB5522B, 0xD9A441, 0xE8E0D2, 0x2B59B8, 0xE2608F};

    /** Dresses somebody in what is worn. */
    public static void wear(Look l, Save s) {
        l.skin = SKIN[s.skin % SKIN.length];
        l.hair = HAIR[s.hair % HAIR.length];
        l.cut = s.cut % 9;
        l.number = s.number;
        l.band = 0;
        l.sleeve = 0;
        l.socks = 1;
        Item i = ALL[s.worn[SHIRT]];
        l.shirt = i.a; l.trim = i.b; l.print = i.c;
        i = ALL[s.worn[SHORTS]];
        l.shorts = i.a; l.stripe = i.b;
        i = ALL[s.worn[SHOES]];
        l.shoe = i.a; l.sole = i.b;
        for (int k = 0; k < 3; k++) {
            if (s.extra[k] <= 0) continue;
            i = ALL[s.extra[k]];
            if (k == 0) l.band = i.b;
            if (k == 1) { l.socks = 2; }
            if (k == 2) l.sleeve = 1;
        }
        l.sock = l.shoe == CREAM ? RED : CREAM;
    }
}
