package knot.game;

/**
 * Everything that can be won. Saves refer to pieces by their place in these lists, so new ones go at the end.
 * Colours are for the main wood, the second wood and the trim.
 */
public final class Gear {
    public static final int BALLS = 0, CLUBS = 1, FEATHERS = 2;

    public static final class Piece {
        public final String name;
        /** 0 to 5: how steady a ball is in wind, how far clubs reach, how strong a feather's puff is. */
        public final int good;
        public final float[] a, b, c;
        /** Woods of the first two colours, and a pattern number. */
        public final int wa, wb, form;

        Piece(String name, int good, int a, int wa, int b, int wb, int c, int form) {
            this.name = name; this.good = good; this.a = rgb(a); this.b = rgb(b); this.c = rgb(c); this.wa = wa; this.wb = wb; this.form = form;
        }
        private static float[] rgb(int c) { return new float[]{(c >> 16) / 255f, (c >> 8 & 255) / 255f, (c & 255) / 255f}; }
    }

    public static final Piece[][] ALL = {
        {
            new Piece("Holly", 0, 0xfaf0dc, 1, 0xf2e2c0, 1, 0xe65c38, 0),
            new Piece("Bird\u2019s eye", 1, 0xf6e2b8, 3, 0xf0d49c, 3, 0xb8562a, 1),
            new Piece("Red cap", 1, 0xe8603c, 0, 0xfaf0dc, 1, 0xfaf0dc, 2),
            new Piece("Zebrano", 2, 0xf2dcb0, 5, 0xe8c890, 5, 0x3a2416, 0),
            new Piece("Sea glass", 2, 0xc8ece4, 1, 0x8fd0d4, 1, 0xf2b45c, 1),
            new Piece("Amber", 3, 0xffc65c, 4, 0xf0a040, 4, 0x7a3c18, 3),
            new Piece("Cogwheel", 3, 0xf0c878, 7, 0xfaf0dc, 1, 0x5a3420, 4),
            new Piece("Rosewood", 4, 0xf2a08c, 5, 0xfae0d0, 1, 0x8c2c2c, 3),
            new Piece("Full moon", 4, 0xf4f6f0, 6, 0xe4e8f0, 6, 0x6c78a8, 1),
            new Piece("Burl", 4, 0xf0c48c, 4, 0xe0a868, 4, 0x40688c, 2),
            new Piece("Pearl", 5, 0xffffff, 6, 0xfff4e4, 6, 0xf0c060, 4),
            new Piece("Maple curl", 2, 0xf8dca4, 1, 0xf0c47c, 1, 0x48785c, 3)
        }, {
            new Piece("Orchard", 0, 0xb87844, 0, 0xe8cc98, 1, 0xdca850, 0),
            new Piece("Smoked oak", 1, 0x7c6048, 2, 0xc8a878, 2, 0xdca850, 0),
            new Piece("Padauk", 1, 0xc04a24, 5, 0xf0d8a8, 1, 0xdca850, 1),
            new Piece("Toadstool", 2, 0xd8483c, 3, 0xfaf0dc, 1, 0xf0e4c8, 2),
            new Piece("Deep water", 2, 0x2c6488, 0, 0xc8dcd8, 1, 0xe8c070, 1),
            new Piece("Satinwood", 3, 0xe8ac54, 3, 0x8c4c28, 0, 0xf0d088, 0),
            new Piece("Escapement", 3, 0xe0b058, 7, 0x4c3020, 5, 0xf4d890, 3),
            new Piece("Blossom", 4, 0xe08890, 4, 0xfae0d4, 1, 0xf0c878, 2),
            new Piece("Ebony", 4, 0x342a28, 0, 0xf2e8d4, 1, 0xf0c868, 1),
            new Piece("Night sky", 5, 0x383c64, 5, 0xc4c8dc, 6, 0xe8e8f0, 3),
            new Piece("Mother-of-pearl", 5, 0xf2f2ec, 6, 0x3a2c28, 0, 0xf0c868, 1),
            new Piece("Bog oak", 3, 0x4a5450, 2, 0xd8c8a0, 1, 0xe0a860, 2)
        }, {
            new Piece("Wren", 0, 0xc89c68, 1, 0x8c5c34, 0, 0xf0e0c0, 0),
            new Piece("Jay", 1, 0x5c98b8, 0, 0xf0f0e8, 1, 0x283c54, 1),
            new Piece("Robin", 1, 0xe06c3c, 0, 0xe8d0a8, 1, 0x6c4428, 0),
            new Piece("Bracken", 2, 0x8c9c48, 5, 0xd8cc80, 1, 0x4c5424, 1),
            new Piece("Gull", 2, 0xf4f0e4, 1, 0xa8b0b4, 1, 0x3c4448, 0),
            new Piece("Hoopoe", 3, 0xf0b070, 1, 0x3c2820, 0, 0xfaf0dc, 1),
            new Piece("Rooster", 3, 0xa83c24, 5, 0x2c5450, 0, 0xf0b448, 0),
            new Piece("Flamingo", 4, 0xf49c94, 1, 0xfad0c4, 1, 0xc84c58, 1),
            new Piece("Peacock", 4, 0x2c8c84, 6, 0x38508c, 0, 0xf0c050, 1),
            new Piece("Moonlight", 5, 0xe4ecf4, 6, 0x8c98c8, 6, 0xf4e4a8, 0),
            new Piece("Kingfisher", 3, 0x2c94b0, 1, 0xf09048, 1, 0xf4ead0, 1)
        }
    };

    /** What each of the 32 matches gives, as kind times 100 plus place. */
    private static final int[] PRIZE = {
        1, 201, 101, 202, 2, 102, 203, 3, 103, 204, 4, 104, 205, 11, 105, 5, 210, 111, 206, 6, 106, 207, 7, 107, 208, 8, 108, 9, 209, 109, 10, 110
    };

    public static int prize(int match) { return PRIZE[match]; }

    public static Piece piece(int code) { return ALL[code / 100][code % 100]; }
}
