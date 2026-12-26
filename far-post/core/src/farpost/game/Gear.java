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
            new Gear(KIT, "Sunday White", 0, 0, 0, 0xF6F0E2, 0x2E6E5E, 0x1F2A44, 0xF6F0E2, 0xF0A53A),
            new Gear(KIT, "Harbour Stripe", 0, 0, 1, 0xF6F0E2, 0x2C7F93, 0x23485E, 0xF6F0E2, 0x2C7F93),
            new Gear(KIT, "Orchard Hoops", 0, 0, 2, 0x3F7D4E, 0xF3EAD3, 0xF3EAD3, 0x3F7D4E, 0xD8412F),
            new Gear(KIT, "Kite Halves", 0, 0, 3, 0xE4A63C, 0x3E7FC0, 0xF6F0E0, 0x3E7FC0, 0xF6F0E0),
            new Gear(KIT, "Foundry Sash", 0, 0, 4, 0x31485E, 0xC4602E, 0x26323F, 0xC4602E, 0xE9DFC8),
            new Gear(KIT, "Saffron Sleeves", 0, 0, 5, 0xE8A93A, 0x2F7F86, 0x2F7F86, 0xE8A93A, 0xF3E3C2),
            new Gear(KIT, "Skyline", 0, 0, 8, 0xE86F53, 0x3D4A86, 0x2B3350, 0x3D4A86, 0xF6E3C4),
            new Gear(KIT, "Pine Band", 0, 0, 6, 0xEAF1FB, 0x274E7C, 0x274E7C, 0xD9573F, 0xD9573F),
            new Gear(KIT, "Crescent Pinstripe", 0, 0, 7, 0x2B3A6B, 0xF0A53A, 0x2B3A6B, 0xF0A53A, 0xF0A53A),
            new Gear(KIT, "Coast Cup", 0, 0, 2, 0x5FB3B8, 0xF6F0E2, 0xE4683F, 0x5FB3B8, 0xE4683F),
            new Gear(KIT, "Valley Cup", 0, 0, 4, 0x6B3F5E, 0xE8B9A0, 0xE8B9A0, 0x6B3F5E, 0xF6F0E2),
            new Gear(KIT, "Night Cup", 0, 0, 8, 0x1B2036, 0x7C5FC0, 0x1B2036, 0x7C5FC0, 0xF0C860),
        }, {
            new Gear(BOOTS, "Old Faithfuls", 0, 0, 0x24262E, 0xF0A53A),
            new Gear(BOOTS, "Tideline", 1, 1, 0x2C7F93, 0xF3E7CE), new Gear(BOOTS, "Windfall", 1, 2, 0xD8412F, 0xF3EAD3), new Gear(BOOTS, "Updraft", 1, 3, 0xF4F1E8, 0x3E7FC0),
            new Gear(BOOTS, "Hammer & Tongs", 4, 1, 0x3A3F4A, 0xE0703A), new Gear(BOOTS, "Dune Runners", 3, 3, 0xD9A23E, 0x2F7F86), new Gear(BOOTS, "Neon Nine", 4, 3, 0xE86F9A, 0x3FE0C8),
            new Gear(BOOTS, "Black Ice", 3, 5, 0x1C2A48, 0x9FD4F0), new Gear(BOOTS, "Crescents", 5, 5, 0xF4F1E8, 0xE8B23F),
        }, {
            new Gear(BALL, "Clubhouse", 0, 0, 0, 0xFBF8F0, 0x1F2A44, 0xF0A53A),
            new Gear(BALL, "Beach Swirl", 0, 1, 3, 0xF6F0E2, 0x2C9FB0, 0xE86F53), new Gear(BALL, "Windfall", 1, 1, 1, 0xF6E6C0, 0xD8412F, 0x3F7D4E), new Gear(BALL, "Kite Tail", 1, 2, 3, 0xF4C23C, 0x3E7FC0, 0xF6F0E2),
            new Gear(BALL, "Rivet", 3, 1, 2, 0xE9DFC8, 0xC4602E, 0x31485E), new Gear(BALL, "Mosaic", 2, 3, 4, 0xF3E3C2, 0x2F7F86, 0xD9573F), new Gear(BALL, "Afterglow", 3, 3, 1, 0x3D4A86, 0xE86F9A, 0xF6C46A),
            new Gear(BALL, "Snowglobe", 3, 4, 2, 0xF4F8FF, 0x5E9AD0, 0xD9573F), new Gear(BALL, "The Crescent", 5, 5, 0, 0xFBF4E0, 0xD9A02E, 0x2B3A6B),
        }, {
            new Gear(GLOVES, "Garden Gloves", 0, 0, 0xF4F1E8, 0xE4683F),
            new Gear(GLOVES, "Deckhands", 1, 1, 0xF3E7CE, 0x2C7F93), new Gear(GLOVES, "Pickers", 1, 2, 0x7DB55A, 0xF3EAD3), new Gear(GLOVES, "Guy Ropes", 2, 2, 0xF2B441, 0x3E7FC0),
            new Gear(GLOVES, "Furnace Mitts", 2, 3, 0xC4602E, 0x31485E), new Gear(GLOVES, "Gatekeepers", 3, 3, 0xE8A93A, 0x2F7F86), new Gear(GLOVES, "Night Shift", 4, 3, 0x3D4A86, 0xFFCB83),
            new Gear(GLOVES, "Mittens", 4, 4, 0xD9573F, 0xF4F8FF), new Gear(GLOVES, "Safe Hands", 5, 5, 0xF6EEDC, 0xE8B23F),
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
