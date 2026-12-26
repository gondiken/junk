package farpost.game;

import farpost.gfx.Look;

/** Things to wear and kick. Each is won from one particular opponent or cup, always the same, always shown beforehand. */
public final class Gear {
    public static final int KIT = 0, BOOTS = 1, BALL = 2, GLOVES = 3, KINDS = 4;
    public static final String[] KIND = {"Kit", "Boots", "Ball", "Gloves"};
    public final String name;
    public final int kind;
    /** Kits: pattern, shirt, second colour, shorts, socks, trim. Boots: colour, trim. Balls: design and three colours. Gloves: two colours. */
    final int[] c;
    /** Boots: power and bend. Balls: dip and bend. Gloves: reach and grip. 0 to 5. */
    public final int a, b;

    private Gear(int kind, String name, int a, int b, int... c) { this.kind = kind; this.name = name; this.a = a; this.b = b; this.c = c; }

    public static final String[][] STATS = {{"", ""}, {"Power", "Bend"}, {"Dip", "Bend"}, {"Reach", "Grip"}};

    /** First of each kind is yours from the start. */
    public static final Gear[][] ALL = {
        {
            new Gear(KIT, "Sunday Blue", 0, 0, 0, 0x2F62F0, 0xFFC81E, 0xFFC81E, 0x2F62F0, 0xFFC81E),
            new Gear(KIT, "Harbour Stripe", 0, 0, 1, 0xF7F3EA, 0x12A2BA, 0x1B5FC0, 0x12A2BA, 0xFF7038),
            new Gear(KIT, "Orchard Hoops", 0, 0, 2, 0xEA3440, 0xFFF1D0, 0x2A9E58, 0xEA3440, 0xFFF1D0),
            new Gear(KIT, "Kite Halves", 0, 0, 3, 0xFFC01E, 0x2B7FE8, 0xF7F3EA, 0x2B7FE8, 0xE81E7F),
            new Gear(KIT, "Foundry Sash", 0, 0, 4, 0x43409C, 0xFF6A2A, 0x2A2C60, 0xFF6A2A, 0xFFC84A),
            new Gear(KIT, "Saffron Sleeves", 0, 0, 5, 0xFFA51E, 0x0E9C9C, 0x0E9C9C, 0xFFA51E, 0xFFF1D0),
            new Gear(KIT, "Skyline", 0, 0, 8, 0xFF5470, 0x5E46DC, 0x34299A, 0x5E46DC, 0xFFD25A),
            new Gear(KIT, "Pine Band", 0, 0, 6, 0xF2F6FF, 0x2358C8, 0x2358C8, 0xFF4A4A, 0xFF4A4A),
            new Gear(KIT, "Crescent Pinstripe", 0, 0, 7, 0x4A2FA8, 0xFFB81E, 0x4A2FA8, 0xFFB81E, 0xFFB81E),
            new Gear(KIT, "Coast Cup", 0, 0, 2, 0x17BAC4, 0xFFF6E6, 0xFF5C4A, 0x17BAC4, 0xFF5C4A),
            new Gear(KIT, "Valley Cup", 0, 0, 4, 0x9A2F8F, 0xFFB8A4, 0xFFB8A4, 0x9A2F8F, 0xFFF6E6),
            new Gear(KIT, "Night Cup", 0, 0, 8, 0x2A1F6A, 0xE83FA0, 0x2A1F6A, 0xE83FA0, 0xFFD23E),
        }, {
            new Gear(BOOTS, "Old Faithfuls", 0, 0, 0x2A2433, 0xFF8A1E),
            new Gear(BOOTS, "Tideline", 1, 1, 0x12A2BA, 0xFFF1D0), new Gear(BOOTS, "Windfall", 1, 2, 0xEA3440, 0xFFF1D0), new Gear(BOOTS, "Updraft", 1, 3, 0xF7F3EA, 0x2B7FE8),
            new Gear(BOOTS, "Hammer & Tongs", 4, 1, 0x43409C, 0xFF6A2A), new Gear(BOOTS, "Dune Runners", 3, 3, 0xFFB01E, 0x0E9C9C), new Gear(BOOTS, "Neon Nine", 4, 3, 0xFF4F9A, 0x2FE0C8),
            new Gear(BOOTS, "Black Ice", 3, 5, 0x23306E, 0x7FD8FF), new Gear(BOOTS, "Crescents", 5, 5, 0xF7F3EA, 0xFFB81E),
        }, {
            new Gear(BALL, "Clubhouse", 0, 0, 0, 0xFFFDF8, 0x2A2433, 0xFF8A1E),
            new Gear(BALL, "Beach Swirl", 0, 1, 3, 0xFFFDF8, 0x12A2BA, 0xFF5C4A), new Gear(BALL, "Windfall", 1, 1, 1, 0xFFF1D0, 0xEA3440, 0x2A9E58), new Gear(BALL, "Kite Tail", 1, 2, 3, 0xFFC81E, 0x2B7FE8, 0xFFFDF8),
            new Gear(BALL, "Rivet", 3, 1, 2, 0xFFF1D0, 0xFF6A2A, 0x43409C), new Gear(BALL, "Mosaic", 2, 3, 4, 0xFFF1D0, 0x0E9C9C, 0xEA3440), new Gear(BALL, "Afterglow", 3, 3, 1, 0x5E46DC, 0xFF5C9A, 0xFFD25A),
            new Gear(BALL, "Snowglobe", 3, 4, 2, 0xF7FAFF, 0x3E8EF0, 0xFF4A4A), new Gear(BALL, "The Crescent", 5, 5, 0, 0xFFF6E0, 0xFFA81E, 0x4A2FA8),
        }, {
            new Gear(GLOVES, "Garden Gloves", 0, 0, 0xFF8A1E, 0xFFF1D0),
            new Gear(GLOVES, "Deckhands", 1, 1, 0xFFF1D0, 0x12A2BA), new Gear(GLOVES, "Pickers", 1, 2, 0x7CC83E, 0xFFF1D0), new Gear(GLOVES, "Guy Ropes", 2, 2, 0xFFC01E, 0x2B7FE8),
            new Gear(GLOVES, "Furnace Mitts", 2, 3, 0xFF6A2A, 0x43409C), new Gear(GLOVES, "Gatekeepers", 3, 3, 0xFFA51E, 0x0E9C9C), new Gear(GLOVES, "Night Shift", 4, 3, 0x5E46DC, 0xFFD25A),
            new Gear(GLOVES, "Mittens", 4, 4, 0xFF4A4A, 0xF7FAFF), new Gear(GLOVES, "Safe Hands", 5, 5, 0xFFF6E0, 0xFFB81E),
        }};

    public void wear(Look l) {
        if (kind == KIT) { l.pattern = c[0]; l.shirt = c[1]; l.shirt2 = c[2]; l.shorts = c[3]; l.socks = c[4]; l.trim = c[5]; }
        else if (kind == BOOTS) { l.boots = c[0]; l.boots2 = c[1]; }
        else if (kind == GLOVES) { l.gloves = c[0]; l.gloves2 = c[1]; }
    }
    /** Puts this ball on the grass. */
    public void on(farpost.gfx.World w) { w.ballStyle = c[0]; w.ballA = c[1]; w.ballB = c[2]; w.ballC = c[3]; }
    /** Two colours that stand for it in lists. */
    public int swatch(int i) { return kind == KIT || kind == BALL ? c[1 + i] : c[i]; }
}
