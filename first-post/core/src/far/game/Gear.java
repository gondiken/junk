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
        new Kit("Postcard FC", 80, 0x1D6B57, 0xF3C95B, Look.PINS, 0xF7F0DC, 0x1D6B57),
        new Kit("Swallowtail", 2, 0x2C4A7C, 0xFFF6E3, Look.CHEVRON, 0xFFF6E3, 0x2C4A7C),
        new Kit("Blackberry", 11, 0x5A2D5C, 0xF2D7E4, Look.QUARTERS, 0x2E1B36, 0xF2D7E4),
        new Kit("Ladybird", 16, 0xD23B34, 0x2A2228, Look.DOTS, 0x2A2228, 0xD23B34),
        new Kit("Kingfisher", 26, 0x1F7FB4, 0xF39B3B, Look.SLANT, 0x1E3A5C, 0xF39B3B),
        new Kit("Peppermint", 37, 0xF5FBF5, 0x3FAF86, Look.CHEVRON, 0x2B6F5C, 0xF5FBF5),
        new Kit("Chestnut", 46, 0x7A4A2C, 0xF0D9A8, Look.QUARTERS, 0x3E2A22, 0xF0D9A8),
        new Kit("Sunrise", 56, 0xF3A13C, 0xD9483B, Look.RAYS, 0x7A2B3A, 0xF3A13C),
        new Kit("Night Snow", 66, 0x2B4F8C, 0xEAF2FB, Look.DOTS, 0xEAF2FB, 0x2B4F8C),
        new Kit("Terracotta", 83, 0xC2512F, 0xF6D9A8, Look.CHEVRON, 0x5A2A28, 0xF6D9A8),
        new Kit("Desert Star", 87, 0x2A2A52, 0xE7A35A, Look.RAYS, 0x2A2A52, 0xE7A35A),
        new Kit("Blossom", 92, 0xF2A7BF, 0xFFF8F6, Look.DOTS, 0xFFF8F6, 0xF2A7BF),
        new Kit("Tea House", 96, 0x6E4A7C, 0xF6EBDD, Look.QUARTERS, 0xF6EBDD, 0x6E4A7C),
        new Kit("Tree House", 101, 0x3F7A4E, 0xD9B67A, Look.SLANT, 0x5A4030, 0xD9B67A),
        new Kit("Owl", 106, 0x4A3A34, 0xE0A030, Look.CHEVRON, 0x2A2422, 0xE0A030),
        new Kit("Candyfloss", 111, 0xF07FB0, 0xFFF3F8, Look.SLANT, 0xFFF3F8, 0xF07FB0),
        new Kit("Fairground", 115, 0xE0457B, 0xFFF3DC, Look.RAYS, 0x35507E, 0xFFF3DC),
        new Kit("Whoever Comes Next", 120, 0xF3C95B, 0x1D6B57, Look.QUARTERS, 0x1D6B57, 0xF3C95B)};

    static final class Shoe {
        final String name, note; final int at, colour, line; final Boots boots;
        /** The name with what it is, unless the name says so itself. */
        String pair() { return name.matches(".*(Boots|Shoes|Slips|Runners)") ? name : name + " boots"; }
        Shoe(String name, String note, int at, int colour, float bend, float shot) { this.name = name; this.note = note; this.at = at; this.colour = colour; line = LINES[made++]; boots = new Boots(bend, shot); }
    }

    /** Second colour of each pair. */
    private static final int[] LINES = {0xF1E4C8, 0xF4D9E6, 0xF0672E, 0xFFF3DA, 0x2B4B52, 0xFFFFFF, 0x3B62A0, 0x1D6B57, 0xF6D9A8, 0x9A3F68, 0xE0A030, 0xFFF3DC};
    private static int made;

    static final Shoe[] SHOES = {
        new Shoe("Round Shoes", "What you deliver the mail in.", 0, 0x3A2F33, 0.170f, 22.5f),
        new Shoe("Moorland Boots", "A little more bend.", 10, 0x8D5A98, 0.195f, 22.5f),
        new Shoe("Obsidian", "Harder shots.", 20, 0x1B1B24, 0.195f, 24f),
        new Shoe("Harvest Tan", "More bend again.", 30, 0xC98B45, 0.225f, 24f),
        new Shoe("Wet Weather", "Steady in every way.", 42, 0xE9C644, 0.235f, 25f),
        new Shoe("Glass Slips", "The most bend there is.", 52, 0x7FE0D6, 0.27f, 25f),
        new Shoe("Ice Runners", "The hardest shot there is.", 62, 0xBFD8F2, 0.27f, 27f),
        new Shoe("Old Number Eleven", "Somebody looked after these.", 76, 0xF3C95B, 0.29f, 27.5f),
        new Shoe("Red Dust", "As good as Number Eleven's.", 84, 0xC2512F, 0.29f, 27.5f),
        new Shoe("Petal Slips", "As good, and it rains blossom.", 94, 0xF2A7BF, 0.29f, 27.5f),
        new Shoe("Bark Boots", "As good, and hard to wear out.", 104, 0x6A4A36, 0.29f, 27.5f),
        new Shoe("Fair Day", "As good, and easy to spot.", 118, 0xE0457B, 0.29f, 27.5f)};

    static final class Ball {
        final String name; final int at, base, mark, kind;
        Ball(String name, int at, int base, int mark, int kind) { this.name = name; this.at = at; this.base = base; this.mark = mark; this.kind = kind; }
    }

    static final Ball[] BALLS = {
        new Ball("Schoolyard", 0, 0xFFFBF0, 0x1E3444, 0), new Ball("Parcel", 6, 0xC99A63, 0xF7EFDD, 4), new Ball("Buoy", 15, 0xE4604C, 0xFFFBF0, 1),
        new Ball("Ember", 25, 0x2B2028, 0xFF8A3C, 3), new Ball("Lemon", 36, 0xF6D24A, 0xFFFBE8, 2), new Ball("Beach", 47, 0xFFFBF0, 0x22A0A4, 2),
        new Ball("Snowglobe", 57, 0xF8FBFF, 0x6E9AC8, 0), new Ball("Half Moon", 67, 0x2A2F5E, 0xFFE9B8, 5), new Ball("Keepsake", 78, 0xF3C95B, 0x1D6B57, 0),
        new Ball("Orange", 31, 0xF08A2E, 0xFFE6B0, 2), new Ball("Eclipse", 41, 0x2A2530, 0xF08A5A, 5), new Ball("Cactus Flower", 81, 0x2F6B55, 0xF08AA8, 3),
        new Ball("Paper Lantern", 90, 0xF6EBDD, 0xD94F7E, 1), new Ball("Acorn", 99, 0xC98A4A, 0x5A3A28, 5), new Ball("Big Top", 113, 0xE0457B, 0xFFF3DC, 2)};

    static final class Ribbon {
        final String name; final int at, style, base, a, b;
        Ribbon(String name, int at, int style, int base, int a, int b) { this.name = name; this.at = at; this.style = style; this.base = base; this.a = a; this.b = b; }
    }

    static final Ribbon[] RIBBONS = {
        new Ribbon("Chalk", 0, 0, 0xFFFBF0, 0xE9DCBC, 0x2F4A5E), new Ribbon("Registered", 5, 1, 0xFFFBF0, 0x2F7F86, 0x2F7F86), new Ribbon("Candy", 21, 2, 0xFFF3F0, 0xEF7F8E, 0xEF7F8E),
        new Ribbon("Dotted", 34, 3, 0xF6D24A, 0x22385A, 0x22385A), new Ribbon("Aurora", 60, 4, 0xFFFFFF, 0x55D6A8, 0x8F7BEA), new Ribbon("Lamplight", 72, 5, 0x2A2F5E, 0xFFD37A, 0xFFD37A),
        new Ribbon("Twine", 51, 1, 0xE9CFA0, 0x7A5638, 0x7A5638), new Ribbon("Petals", 97, 2, 0xFFF8F6, 0xF2A7BF, 0xF2A7BF), new Ribbon("Fireflies", 108, 3, 0x2C4A38, 0xF6D97A, 0xF6D97A), new Ribbon("Streamers", 116, 4, 0xFFFFFF, 0xF07FB0, 0xF6C64A)};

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
        for (int s = stamps + 1; s <= Moves.ALL; s++) if (earned(s) != null) return new String[]{Integer.toString(s - stamps), earned(s)};
        return null;
    }

    static int pick(Save s, String kind, int[] at) {
        int i = s.get(kind, 0);
        return i >= 0 && i < at.length && at[i] <= s.solved() ? i : 0;
    }

    /** Places in a list in the order in which they are won. The lists themselves only ever grow at the end, since a piece is saved by its place. */
    static int[] order(int[] at) {
        int[] o = new int[at.length];
        for (int i = 0; i < o.length; i++) { int k = i; while (k > 0 && at[o[k - 1]] > at[i]) { o[k] = o[k - 1]; k--; } o[k] = i; }
        return o;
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
    static final int[][] AWAY = {{0x3E6FA8, 0xF6F1E2, 3}, {0x5E8C61, 0xF2E8C8, 2}, {0xE9A33C, 0x3A2A33, 1}, {0x2F6E8F, 0xFFF2CF, 2}, {0x9B5A3C, 0xEFE3C6, 5}, {0xF08A7B, 0xFFFFF5, 0}, {0x3B4F7D, 0xDDE8F4, 1}, {0xB24B73, 0xF6D9C0, 3}, {0x2C8C94, 0xFBE9CC, Look.CHEVRON}, {0x2F6E58, 0xF6EFDF, Look.QUARTERS}, {0x4A4F9A, 0xF8E9C8, Look.SLANT}, {0x7A3FA0, 0xF6C64A, Look.RAYS}};

    private static int apart(int c, int k) { return Math.abs((c >> 16 & 255) - (k >> 16 & 255)) + Math.abs((c >> 8 & 255) - (k >> 8 & 255)) + Math.abs((c & 255) - (k & 255)); }

    static int away(Save s, int island) {
        int c = AWAY[island][0], k = kit(s).shirt;
        // From across the pitch only a wide difference tells two sides apart: pink is red there. Otherwise they wear their other shirt.
        if (apart(c, k) > 250) return c;
        return apart(0x2C3350, k) > apart(0xF4EFE2, k) ? 0x2C3350 : 0xF4EFE2;
    }

    /** The first of two colours if it can be told from one, or else the second, or else the darker or the paler of the two there always are. */
    private static int unlike(int from, int a, int b) {
        if (apart(a, from) > 230) return a;
        if (apart(b, from) > 230) return b;
        return apart(0x2C3350, from) > apart(0xF4EFE2, from) ? 0x2C3350 : 0xF4EFE2;
    }

    /** The second colour of the shirt they wear. */
    static int trim(Save s, int island) { return away(s, island) == 0xF4EFE2 ? 0x2C3350 : AWAY[island][1]; }

    static Look rival(Save s, int island, int i, boolean keeper) {
        int c = away(s, island), t = trim(s, island);
        if (keeper) { int g = 0, best = -1; for (int q : new int[]{0xE8C93F, 0x7B4FA0, 0xE8743A, 0x3FA7A0}) { int far = Math.min(Math.min(apart(q, c), apart(q, Island.TINT[island])), Math.min(apart(q, kit(s).shirt), apart(q, kit(s).second) + 60)) + (q == 0xE8C93F && island != 3 ? 40 : 0); if (far > best) { best = far; g = q; } } return new Look(SKIN[(island * 2 + 3) % 7], HAIR[(island + 1) % 7], (island * 3 + 4) % 6, g, 0x22222C, Look.PLAIN, 0x22222C, g, 0x22222C, 0xFFFFFF).number(1).who(island * 3 + 2, island % 3 == 1).keeper(); }
        // Legs are half of what is seen of anybody: those are told apart as well.
        Look l = new Look(SKIN[(i * 2 + island) % 7], HAIR[(i * 3 + island) % 7], new int[]{4, 0, 3, 5, 1, 2}[(i + island) % 6], c, t, AWAY[island][2], unlike(kit(s).shorts, t, c), unlike(kit(s).socks, c, t), 0x26232C, t).number(new int[]{5, 4, 6, 3, 2, 8}[i % 6]);
        l.who(i * 5 + island * 3 + 9, l.style == Look.LONG || l.style == Look.BUN);
        l.beard = (i + island) % 4 == 1 && !l.her;
        return l;
    }
}
