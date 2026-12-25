package far.game;

import far.gfx.Island;
import far.gfx.Look;
import far.sim.Boots;

/** Everything there is to wear and kick, and how many stamps each piece waits for. Nothing is hidden and nothing is random. */
final class Gear {
    private Gear() {}

    static final class Kit {
        final String name; final int at, shirt, second, pattern, shorts, socks;
        Kit(String name, int at, int shirt, int second, int pattern, int shorts, int socks) { this.name = name; this.at = at; this.shirt = shirt; this.second = second; this.pattern = pattern; this.shorts = shorts; this.socks = socks; }
    }

    static final Kit[] KITS = {
        new Kit("Post Office Red", 0, 0xD9483B, 0xFFF6E3, Look.BAND, 0x22385A, 0xFFF6E3),
        new Kit("Quayside", 3, 0x2F7F86, 0xF7E9C6, Look.HOOPS, 0xF7E9C6, 0x2F7F86),
        new Kit("Heather Sash", 8, 0x7E4F92, 0xF4D9E6, Look.SASH, 0x4A2F5E, 0xF4D9E6),
        new Kit("Airmail", 13, 0xFFF8EA, 0xD5495A, Look.AIRMAIL, 0x35507E, 0xFFF8EA),
        new Kit("Cinder", 18, 0x33262F, 0xF0772E, Look.STRIPES, 0x33262F, 0xF0772E),
        new Kit("Night Ferry", 23, 0x1F2C55, 0x8FB3E0, Look.PINS, 0x1F2C55, 0x8FB3E0),
        new Kit("Sunflower", 28, 0xF2BE38, 0x6A3F23, Look.BAND, 0x6A3F23, 0xF2BE38),
        new Kit("Millworks", 33, 0xF3E7D0, 0xC65D35, Look.CHECK, 0xC65D35, 0xF3E7D0),
        new Kit("Reedbed", 39, 0x5F7F4E, 0xE9DDA8, Look.STRIPES, 0x3A4A35, 0xE9DDA8),
        new Kit("Raincoat", 44, 0xE9C644, 0x2B4B52, Look.PLAIN, 0x2B4B52, 0xE9C644),
        new Kit("Lagoon Halves", 49, 0x22A0A4, 0xFFF9EE, Look.HALVES, 0xFFF9EE, 0x22A0A4),
        new Kit("Coral Hoops", 54, 0xEF8576, 0xFFF9EE, Look.HOOPS, 0x1E5B66, 0xEF8576),
        new Kit("First Snow", 59, 0xF4F8FC, 0x6E9AC8, Look.BAND, 0x6E9AC8, 0xF4F8FC),
        new Kit("Woollen", 64, 0xB23A46, 0xF4EDE0, Look.CHECK, 0x263A5C, 0xB23A46),
        new Kit("Lantern", 69, 0x272B55, 0xF5B54F, Look.SASH, 0x272B55, 0xF5B54F),
        new Kit("Lighthouse", 74, 0xF5EAD6, 0xD0483E, Look.HOOPS, 0x272B55, 0xD0483E),
        new Kit("Postcard FC", 80, 0x1D6B57, 0xF3C95B, Look.PINS, 0xF7F0DC, 0x1D6B57)};

    static final class Shoe {
        final String name, note; final int at, colour, line; final Boots boots;
        /** The name with what it is, unless the name says so itself. */
        String pair() { return name.matches(".*(Boots|Shoes|Slips|Runners)") ? name : name + " boots"; }
        Shoe(String name, String note, int at, int colour, float bend, float shot) { this.name = name; this.note = note; this.at = at; this.colour = colour; line = LINES[made++]; boots = new Boots(bend, shot); }
    }

    /** Second colour of each pair. */
    private static final int[] LINES = {0xF1E4C8, 0xF4D9E6, 0xF0672E, 0xFFF3DA, 0x2B4B52, 0xFFFFFF, 0x3B62A0, 0x1D6B57};
    private static int made;

    static final Shoe[] SHOES = {
        new Shoe("Round Shoes", "What you deliver the mail in.", 0, 0x3A2F33, 0.170f, 22.5f),
        new Shoe("Moorland Boots", "A little more bend.", 10, 0x8D5A98, 0.195f, 22.5f),
        new Shoe("Obsidian", "Harder shots.", 20, 0x1B1B24, 0.195f, 24f),
        new Shoe("Harvest Tan", "More bend again.", 30, 0xC98B45, 0.225f, 24f),
        new Shoe("Wet Weather", "Steady in every way.", 42, 0xE9C644, 0.235f, 25f),
        new Shoe("Glass Slips", "The most bend there is.", 52, 0x7FE0D6, 0.27f, 25f),
        new Shoe("Ice Runners", "The hardest shot there is.", 62, 0xBFD8F2, 0.27f, 27f),
        new Shoe("Old Number Eleven", "Somebody looked after these.", 76, 0xF3C95B, 0.29f, 27.5f)};

    static final class Ball {
        final String name; final int at, base, mark, kind;
        Ball(String name, int at, int base, int mark, int kind) { this.name = name; this.at = at; this.base = base; this.mark = mark; this.kind = kind; }
    }

    static final Ball[] BALLS = {
        new Ball("Schoolyard", 0, 0xFFFBF0, 0x1E3444, 0), new Ball("Parcel", 6, 0xC99A63, 0xF7EFDD, 4), new Ball("Buoy", 15, 0xE4604C, 0xFFFBF0, 1),
        new Ball("Ember", 25, 0x2B2028, 0xFF8A3C, 3), new Ball("Lemon", 36, 0xF6D24A, 0xFFFBE8, 2), new Ball("Beach", 47, 0xFFFBF0, 0x22A0A4, 2),
        new Ball("Snowglobe", 57, 0xF8FBFF, 0x6E9AC8, 0), new Ball("Half Moon", 67, 0x2A2F5E, 0xFFE9B8, 5), new Ball("Keepsake", 78, 0xF3C95B, 0x1D6B57, 0)};

    static final class Ribbon {
        final String name; final int at, style, base, a, b;
        Ribbon(String name, int at, int style, int base, int a, int b) { this.name = name; this.at = at; this.style = style; this.base = base; this.a = a; this.b = b; }
    }

    static final Ribbon[] RIBBONS = {
        new Ribbon("Chalk", 0, 0, 0xFFFBF0, 0xE9DCBC, 0x2F4A5E), new Ribbon("Registered", 5, 1, 0xFFFBF0, 0x2F7F86, 0x2F7F86), new Ribbon("Candy", 21, 2, 0xFFF3F0, 0xEF7F8E, 0xEF7F8E),
        new Ribbon("Dotted", 34, 3, 0xF6D24A, 0x22385A, 0x22385A), new Ribbon("Aurora", 60, 4, 0xFFFFFF, 0x55D6A8, 0x8F7BEA), new Ribbon("Lamplight", 72, 5, 0x2A2F5E, 0xFFD37A, 0xFFD37A)};

    static final int[] SKIN = {0xE6B08A, 0xDBA278, 0xCF9468, 0xB57A50, 0x8C5B3C, 0x69422D, 0x472C20};
    static final int[] HAIR = {0x1F1A1E, 0x4A2F22, 0x7B4B2A, 0xB87B3E, 0xE2BC6A, 0xB1452C, 0x8D8A93, 0xF0EDE6, 0x3F6FA8, 0xC05C8E};
    static final String[] HAIRS = {"Short", "Curls", "Bun", "Long", "Crop", "Quiff", "Mail cap", "Headband", "Bob"};

    /** Kit, boots, ball and ribbon names earned by exactly this many stamps. */
    static String earned(int stamps) {
        StringBuilder b = new StringBuilder();
        for (Kit k : KITS) if (k.at == stamps) b.append(b.length() > 0 ? " and " : "").append(k.name).append(" kit");
        for (Shoe k : SHOES) if (k.at == stamps) b.append(b.length() > 0 ? " and " : "").append(k.pair());
        for (Ball k : BALLS) if (k.at == stamps) b.append(b.length() > 0 ? " and " : "").append(k.name).append(" ball");
        for (Ribbon k : RIBBONS) if (k.at == stamps) b.append(b.length() > 0 ? " and " : "").append(k.name).append(" ribbon");
        return b.length() == 0 ? null : b.toString();
    }

    /** The next piece to come, as {stamps still needed, name}. */
    static String[] coming(int stamps) {
        for (int s = stamps + 1; s <= 80; s++) if (earned(s) != null) return new String[]{Integer.toString(s - stamps), earned(s)};
        return null;
    }

    static int pick(Save s, String kind, int[] at) {
        int i = s.get(kind, 0);
        return i >= 0 && i < at.length && at[i] <= s.solved() ? i : 0;
    }

    static int[] at(int kind) {
        int n = kind == 0 ? KITS.length : kind == 1 ? SHOES.length : kind == 2 ? BALLS.length : RIBBONS.length;
        int[] a = new int[n];
        for (int i = 0; i < n; i++) a[i] = kind == 0 ? KITS[i].at : kind == 1 ? SHOES[i].at : kind == 2 ? BALLS[i].at : RIBBONS[i].at;
        return a;
    }

    static Kit kit(Save s) { return KITS[pick(s, "kit", at(0))]; }
    static Shoe shoe(Save s) { return SHOES[pick(s, "shoe", at(1))]; }
    static Ball ball(Save s) { return BALLS[pick(s, "ball", at(2))]; }
    static Ribbon ribbon(Save s) { return RIBBONS[pick(s, "ribbon", at(3))]; }

    static Look hero(Save s) {
        Kit k = kit(s);
        int skin = Math.max(0, Math.min(SKIN.length - 1, s.get("skin", 2))), hair = Math.max(0, Math.min(HAIR.length - 1, s.get("hair", 1)));
        return new Look(SKIN[skin], HAIR[hair], Math.max(0, Math.min(Look.HAIRS - 1, s.get("style", Look.CAP))), k.shirt, k.second, k.pattern, k.shorts, k.socks, shoe(s).colour, 0x22385A).number(7).who(4, s.get("her", 0) == 1);
    }

    static Look mate(Save s, int i) {
        Kit k = kit(s);
        Look l = new Look(SKIN[(i * 3 + 1) % SKIN.length], HAIR[(i * 5) % 6], new int[]{1, 5, 2, 4, 3, 0, 8}[i % 7], k.shirt, k.second, k.pattern, k.shorts, k.socks, 0x3A2F33, k.second).number(new int[]{10, 9, 4, 11, 8, 6, 5}[i % 7]).who(i * 5 + 1, i % 7 == 2 || i % 7 == 4 || i % 7 == 6);
        l.beard = i % 7 == 3 || i % 7 == 1;
        return l;
    }

    /** Your own side's keeper: old Bram's place, seen when the others attack. */
    static Look keep(Save s, int island) {
        Kit k = kit(s);
        int g = apart(0x2F7D5B, k.shirt) > 200 && apart(0x2F7D5B, away(s, island)) > 160 ? 0x2F7D5B : 0xE8C93F;
        Look l = new Look(SKIN[1], HAIR[3], Look.SHORT, g, 0x22222C, Look.PLAIN, 0x22222C, g, 0x22222C, 0xFFFFFF).number(1).who(31, false).keeper();
        l.beard = true;
        return l;
    }

    /** Opponents' first and second colours by island, with a change of shirt when yours looks too close. */
    static final int[][] AWAY = {{0x3E6FA8, 0xF6F1E2, 3}, {0x5E8C61, 0xF2E8C8, 2}, {0xE9A33C, 0x3A2A33, 1}, {0x2F6E8F, 0xFFF2CF, 2}, {0x9B5A3C, 0xEFE3C6, 5}, {0xF08A7B, 0xFFFFF5, 0}, {0x3B4F7D, 0xDDE8F4, 1}, {0xB24B73, 0xF6D9C0, 3}};

    private static int apart(int c, int k) { return Math.abs((c >> 16 & 255) - (k >> 16 & 255)) + Math.abs((c >> 8 & 255) - (k >> 8 & 255)) + Math.abs((c & 255) - (k & 255)); }

    static int away(Save s, int island) {
        int c = AWAY[island][0], k = kit(s).shirt;
        if (apart(c, k) > 150) return c;
        int l = (k >> 16 & 255) + (k >> 8 & 255) + (k & 255);
        return l > 380 ? 0x2C3350 : 0xF4EFE2;
    }

    static Look rival(Save s, int island, int i, boolean keeper) {
        int c = away(s, island), t = AWAY[island][1];
        if (keeper) { int g = 0, best = -1; for (int q : new int[]{0xE8C93F, 0x7B4FA0, 0xE8743A, 0x3FA7A0}) { int far = Math.min(Math.min(apart(q, c), apart(q, Island.TINT[island])), Math.min(apart(q, kit(s).shirt), apart(q, kit(s).second) + 60)) + (q == 0xE8C93F && island != 3 ? 40 : 0); if (far > best) { best = far; g = q; } } return new Look(SKIN[(island * 2 + 3) % 7], HAIR[(island + 1) % 7], (island * 3 + 4) % 6, g, 0x22222C, Look.PLAIN, 0x22222C, g, 0x22222C, 0xFFFFFF).number(1).who(island * 3 + 2, island % 3 == 1).keeper(); }
        Look l = new Look(SKIN[(i * 2 + island) % 7], HAIR[(i * 3 + island) % 7], new int[]{4, 0, 3, 5, 1, 2}[(i + island) % 6], c, t, AWAY[island][2], t, c, 0x26232C, t).number(new int[]{5, 4, 6, 3, 2, 8}[i % 6]);
        l.who(i * 5 + island * 3 + 9, l.style == Look.LONG || l.style == Look.BUN);
        l.beard = (i + island) % 4 == 1 && !l.her;
        return l;
    }
}
