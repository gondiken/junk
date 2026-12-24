package kickabout.data;

/** Everything that can be won on the Road. Each piece belongs to one fixed match: no chance, no price, no clock. */
public final class Gear {
    public static final int BALL = 0, BOOTS = 1, GLOVES = 2, SHIRT = 3, TRAIL = 4, PARTY = 5, KINDS = 6;
    public static final String[] KIND = {"Balls", "Boots", "Gloves", "Shirts", "Trails", "Celebrations"};
    public static final String[] ONE = {"Ball", "Boots", "Gloves", "Shirt design", "Ball trail", "Celebration"};

    public final int kind, index;
    public final String name;
    /** Main, second and accent colours. */
    public final int a, b, c;
    /** Balls: which pattern. Shirts: the club pattern number. */
    public final int style;
    /** Small lifts for everyone at your own club; gloves only help the keeper. */
    public final int pace, shooting, passing, keeping;

    private Gear(int kind, int index, String name, int a, int b, int c, int style, int pace, int shooting, int passing, int keeping) {
        this.kind = kind; this.index = index; this.name = name; this.a = a; this.b = b; this.c = c; this.style = style;
        this.pace = pace; this.shooting = shooting; this.passing = passing; this.keeping = keeping;
    }

    private static Gear ball(int i, String n, int a, int b, int c, int style) { return new Gear(BALL, i, n, a, b, c, style, 0, 0, 0, 0); }
    private static Gear boots(int i, String n, int a, int b, int pace, int shoot, int pass) { return new Gear(BOOTS, i, n, a, b, a, 0, pace, shoot, pass, 0); }
    private static Gear gloves(int i, String n, int a, int keep) { return new Gear(GLOVES, i, n, a, a, a, 0, 0, 0, 0, keep); }
    private static Gear plain(int kind, int i, String n, int a, int b, int style) { return new Gear(kind, i, n, a, b, a, style, 0, 0, 0, 0); }

    public static final Gear[][] ALL = {
        {ball(0, "Classic", 0xFAFAF7, 0x212638, 0xFAFAF7, 0), ball(1, "Sunrise", 0xFFF3DC, 0xF2643C, 0xF9B233, 1), ball(2, "Meadow", 0xF4FBE8, 0x3F9A54, 0xF6D243, 2),
            ball(3, "Bluebell", 0xF2F5FF, 0x4B62D8, 0x9CC4FF, 3), ball(4, "Chequers", 0xFFF6E3, 0xC8323C, 0xFFF6E3, 4), ball(5, "Harbour", 0xF6F6F0, 0x1D4F80, 0xF2643C, 5),
            ball(6, "Sherbet", 0xFFE3EF, 0xE8599A, 0x67D3CE, 1), ball(7, "Midnight", 0x232B58, 0xF6D86A, 0x7E8BE8, 2), ball(8, "Whirlpool", 0xD9FBFF, 0x139AA8, 0x0B4C6B, 3),
            ball(9, "Ember", 0x3A2025, 0xF25C2A, 0xFFC04A, 6), ball(10, "Gold", 0xF3C84B, 0xA8741A, 0xFFF2B8, 0)},
        {boots(0, "Own colours", 0x24262E, 0xFFFFFF, 0, 0, 0), boots(1, "Park Runners", 0x3FA66B, 0xFFFFFF, 1, 0, 1), boots(2, "Tangerines", 0xF27A2E, 0xFFF1C9, 1, 2, 0),
            boots(3, "Sky Walkers", 0x55B4EE, 0xFFFFFF, 2, 1, 2), boots(4, "Night Owls", 0x2A2F63, 0x9C8CF0, 2, 2, 3), boots(5, "Coral Kicks", 0xF0637A, 0xFFE2D6, 3, 3, 2),
            boots(6, "Lightning", 0xF6DC3A, 0x24262E, 5, 3, 3), boots(7, "Ice Studs", 0xDDF5FF, 0x4AB6E8, 4, 4, 5), boots(8, "Volcanoes", 0x3A2025, 0xF2502A, 5, 6, 5), boots(9, "Gold Standard", 0xEFC24A, 0xFFF7DA, 7, 7, 7)},
        {gloves(0, "Plain", 0xF6F6F0, 0), gloves(1, "Mitts", 0xF2A03C, 2), gloves(2, "Mint Grips", 0x74D6B0, 4), gloves(3, "Red Alert", 0xE0453F, 6), gloves(4, "Violets", 0x8C62D8, 8), gloves(5, "Golden Hands", 0xF0C44C, 10)},
        {plain(SHIRT, 0, "Club designs", 0x2F7DD1, 0xFFFFFF, 0), plain(SHIRT, 1, "Chevron", 0, 0, 6), plain(SHIRT, 2, "Checks", 0, 0, 7), plain(SHIRT, 3, "Pinstripe", 0, 0, 8),
            plain(SHIRT, 4, "Fade", 0, 0, 9), plain(SHIRT, 5, "Slant", 0, 0, 10), plain(SHIRT, 6, "Quarters", 0, 0, 11)},
        {plain(TRAIL, 0, "Plain", 0xFFFFFF, 0xFFFFFF, 0), plain(TRAIL, 1, "Mint", 0x9CF0C8, 0x36B98A, 0), plain(TRAIL, 2, "Sunset", 0xFFE08A, 0xF2643C, 0), plain(TRAIL, 3, "Skyline", 0xBFE6FF, 0x3A7BE0, 0),
            plain(TRAIL, 4, "Rainbow", 0xF0637A, 0x55B4EE, 1), plain(TRAIL, 5, "Gold dust", 0xFFF4C0, 0xEDB52E, 0)},
        {plain(PARTY, 0, "Arms wide", 0, 0, 0), plain(PARTY, 1, "Aeroplane", 0, 0, 1), plain(PARTY, 2, "Knee slide", 0, 0, 2), plain(PARTY, 3, "Big wave", 0, 0, 3), plain(PARTY, 4, "Robot", 0, 0, 4), plain(PARTY, 5, "Somersault", 0, 0, 5)}
    };

    /** The prize for each match of the Road, in order: kind and index. */
    private static final int[][] PRIZE = {
        {BALL, 1}, {BOOTS, 1}, {TRAIL, 1}, {SHIRT, 1}, {GLOVES, 1}, {PARTY, 1}, {BALL, 2},
        {BOOTS, 2}, {SHIRT, 2}, {BALL, 3}, {PARTY, 2}, {GLOVES, 2}, {TRAIL, 2}, {BOOTS, 3},
        {BALL, 4}, {SHIRT, 3}, {BOOTS, 4}, {PARTY, 3}, {BALL, 5}, {GLOVES, 3}, {TRAIL, 3},
        {BOOTS, 5}, {SHIRT, 4}, {BALL, 6}, {PARTY, 4}, {BOOTS, 6}, {BALL, 7}, {GLOVES, 4},
        {SHIRT, 5}, {BALL, 8}, {BOOTS, 7}, {TRAIL, 4}, {PARTY, 5}, {BALL, 9},
        {SHIRT, 6}, {BOOTS, 8}, {GLOVES, 5}, {TRAIL, 5}, {BALL, 10}, {BOOTS, 9}
    };

    public static Gear prize(int match) { int[] p = PRIZE[match]; return ALL[p[0]][p[1]]; }

    /** Which match of the Road gives this piece, or -1 when it was there from the start. */
    public int match() { for (int i = 0; i < PRIZE.length; i++) if (PRIZE[i][0] == kind && PRIZE[i][1] == index) return i; return -1; }

    /** What it does, in a few words; empty when it is only for looks. */
    /** The same in few letters, for small tiles. */
    public String brief() { return keeping > 0 ? "Saves +" + keeping : pace + shooting + passing == 0 ? "" : "Skills up to +" + Math.max(pace, Math.max(shooting, passing)); }

    public String effect() {
        if (keeping > 0) return "Goalkeeping +" + keeping;
        if (pace + shooting + passing == 0) return "";
        StringBuilder b = new StringBuilder();
        if (pace > 0) b.append("Pace +").append(pace);
        if (shooting > 0) b.append(b.length() > 0 ? ", " : "").append("Shooting +").append(shooting);
        if (passing > 0) b.append(b.length() > 0 ? ", " : "").append("Passing +").append(passing);
        return b.toString();
    }
}
