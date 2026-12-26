package qc.game;

import java.util.Random;
import qc.gfx.Look;
import qc.sim.Stats;
import qc.sim.Style;

/** Players, opponents and equipment. */
public final class Data {
    private Data() {}

    public static final int[] SKIN = {0xF6D3B8, 0xEBBE98, 0xDDA57C, 0xC58A60, 0xA66F4A, 0x85563A, 0x65402C, 0x4A2F23};
    public static final int[] HAIR = {0x2A2224, 0x4A3226, 0x7A5236, 0xA97C48, 0xD8B46C, 0xB5573A, 0x9A9A9C, 0xE8E4DC, 0x3E5E7C, 0xB56C8A};
    public static final int[] CLOTH = {0xF6F2E8, 0x2F3E57, 0x3F7F86, 0x7FB2A0, 0x8FB3D9, 0x8D78B8, 0xC9728A, 0xE98F6B, 0xF0C060, 0x6C9A5B, 0x9C4B4B, 0x565A66};
    public static final String[] HAIR_NAMES = {"Short", "Bun", "Ponytail", "Curly", "Cap", "Bob", "Shaved", "Headband"};

    /** A way of playing the person can choose. */
    public static final class Kind {
        public final String name, line;
        public final Stats base;

        Kind(String name, String line, float a, float st, float se, float f, float b, float v) {
            this.name = name;
            this.line = line;
            base = new Stats(a, st, se, f, b, v);
        }
    }

    public static final Kind[] KINDS = {
        new Kind("Balanced", "A little of everything. A good place to begin.", .32f, .32f, .32f, .32f, .32f, .32f),
        new Kind("Quick feet", "Reaches almost anything and tires slowly.", .46f, .42f, .24f, .29f, .29f, .22f),
        new Kind("Big forehand", "One great shot to build every point around.", .28f, .28f, .34f, .50f, .24f, .28f),
        new Kind("Two-hander", "A backhand as sure as a handshake.", .32f, .32f, .26f, .28f, .50f, .24f),
        new Kind("Server", "Starts each point on the front foot.", .24f, .30f, .54f, .34f, .26f, .24f),
        new Kind("Net lover", "Comes forward and ends things early.", .34f, .26f, .32f, .27f, .27f, .46f),
        new Kind("Long distance", "Happy to stay out there all day.", .36f, .56f, .24f, .28f, .28f, .20f),
        new Kind("Shotmaker", "Bold from both sides, light on breath.", .28f, .20f, .32f, .43f, .41f, .28f),
    };

    /** One opponent on the circuit. */
    public static final class Rival {
        public final int venue, index;
        public final String name, line;
        public final Style style;
        public final Stats stats;
        public final Look look;
        public final int hand;

        Rival(int id, String name, Style style, String line) {
            venue = id / 5;
            index = id % 5;
            this.name = name;
            this.style = style;
            this.line = line;
            float b = 0.21f + venue * 0.108f - venue * venue * 0.0016f + index * 0.014f - 0.03f * Math.max(0, 3 - id) - (id == 0 ? 0.06f : 0) + 0.022f * Math.max(0, venue - 2);
            float a = 0, st = 0, se = 0, f = 0, bh = 0, v = 0;
            if (style == Style.HITTER) { f = .10f; bh = .04f; a = -.07f; st = -.05f; }
            else if (style == Style.WALL) { a = .08f; st = .12f; f = -.06f; se = -.08f; v = -.06f; }
            else if (style == Style.NET) { v = .08f; se = .02f; bh = -.07f; st = -.05f; }
            else if (style == Style.ARTIST) { v = .06f; a = .04f; f = -.03f; se = -.05f; }
            else if (style == Style.SERVER) { se = .17f; f = .03f; a = -.08f; bh = -.05f; }
            stats = new Stats(cl(b + a), cl(b + st), cl(b + se), cl(b + f), cl(b + bh), cl(b + v));
            Random r = new Random(4021L * (id + 3));
            for (int i = 0; i < 5; i++) r.nextInt();
            int hs = r.nextInt(8);
            int shirt = CLOTH[(id * 5 + 2) % CLOTH.length], bottom = CLOTH[(id * 7 + 1) % CLOTH.length], trim = CLOTH[(id * 5 + 7) % CLOTH.length];
            if (bottom == shirt) bottom = CLOTH[1];
            boolean skirt = (hs == Look.BUN || hs == Look.TAIL || hs == Look.BOB) && r.nextInt(3) > 0;
            look = new Look(SKIN[(id * 3 + r.nextInt(3)) % 8], HAIR[r.nextInt(8)], hs, shirt, bottom, trim, skirt, 0.94f + r.nextFloat() * 0.18f);
            look.racket = CLOTH[r.nextInt(CLOTH.length)];
            look.racketTip = CLOTH[(id * 11 + 3) % CLOTH.length];
            int[] designs = {Look.PLAIN, Look.HOOPS, Look.PLAIN, Look.YOKE, Look.SASH, Look.PLAIN, Look.PINS, Look.HALVES, Look.BAND_WIDE, Look.CHECKS, Look.FADE};
            look.pattern = designs[(id * 4 + venue) % designs.length];
            look.second = trim == shirt ? CLOTH[0] : trim;
            look.trim = trim == shirt ? CLOTH[1] : trim;
            hand = id % 7 == 4 ? -1 : 1;
        }

        private static float cl(float v) {
            return Math.max(.05f, Math.min(1f, v));
        }
    }

    private static final Object[][] RIVALS = {
        {"Tobi", Style.STEADY, "Counts gulls between points."},
        {"Iria", Style.ARTIST, "Paints boats, and drop shots."},
        {"Castor", Style.HITTER, "Rows out to the buoy and back before breakfast."},
        {"Maren", Style.WALL, "Repairs nets by morning, returns everything by noon."},
        {"Wen", Style.ROUNDED, "Keeps the lagoon court swept and the kettle warm."},

        {"Alder", Style.STEADY, "Speaks mostly to dogs and trees."},
        {"Pilar", Style.NET, "Likes grass, short points and long lunches."},
        {"Oskar", Style.SERVER, "Splits logs. Serves like it."},
        {"Junia", Style.WALL, "Has never once been in a hurry."},
        {"Bram", Style.HITTER, "Built the cabin, then the court, then a forehand."},

        {"Suki", Style.ARTIST, "Folds paper cranes at the changeover."},
        {"Devan", Style.STEADY, "Picks the top terrace, the one with the view."},
        {"Linh", Style.WALL, "Says clay is just patience you can stand on."},
        {"Marlo", Style.HITTER, "Swings big, bows after."},
        {"Asha", Style.ROUNDED, "Hangs a new lantern for every season played."},

        {"Colette", Style.STEADY, "Ties lavender while the ball is in the air."},
        {"Benoit", Style.WALL, "Moves with the mill: slowly, and always."},
        {"Zora", Style.NET, "Would rather be at the net than anywhere."},
        {"Emeric", Style.SERVER, "Tosses the ball as if weighing flour."},
        {"Vita", Style.ROUNDED, "Beekeeper. Calm hands, quick feet."},

        {"Nico", Style.HITTER, "Night baker with a loud forehand."},
        {"Priya", Style.ROUNDED, "Knows which roofs catch the last light."},
        {"Lucan", Style.SERVER, "Plays piano on the floor below."},
        {"Tamsin", Style.ARTIST, "Finds angles between chimneys."},
        {"Odell", Style.WALL, "Waters forty plants before each match."},

        {"Samir", Style.STEADY, "Reads the wind in the dunes and the ball."},
        {"Noor", Style.HITTER, "Practises at noon, when nobody else will."},
        {"Idris", Style.WALL, "Walks for days. A rally is nothing."},
        {"Leila", Style.ARTIST, "Planted these palms, and plants the ball."},
        {"Yaro", Style.ROUNDED, "Carries water, stories and a very good slice."},

        {"Fern", Style.WALL, "Grew up between the orchids. Yes, that is the name."},
        {"Anselm", Style.NET, "Fast boards suit fast hands."},
        {"Ottilie", Style.ARTIST, "Labels every plant, and most of your weaknesses."},
        {"Kaito", Style.HITTER, "Strikes the ball so cleanly the glass hums."},
        {"Beatrix", Style.ROUNDED, "Head gardener. Notices everything."},

        {"Runa", Style.STEADY, "Charts comets and second serves."},
        {"Halvard", Style.SERVER, "The snow slides off the roof at every serve."},
        {"Sefa", Style.HITTER, "Warm gloves, warm heart, very heavy ball."},
        {"Ilmari", Style.WALL, "Once rallied through an entire aurora."},
        {"Estelle", Style.ROUNDED, "Keeper of the observatory. The last quiet word."},
    };

    public static final Rival[] ALL = new Rival[40];

    static {
        for (int i = 0; i < 40; i++) ALL[i] = new Rival(i, (String) RIVALS[i][0], (Style) RIVALS[i][1], ((String) RIVALS[i][2]));
    }

    /** What earns an item: different people beaten, matches won, or the club day at one venue. Never chance. */
    public static final int PEOPLE = 0, MATCHES = 1, CLUB = 2;

    /** Anything that can be earned. The position in its list is what gets saved, so new ones go at the end. */
    public static class Item {
        public final String name, line;
        /** Effects on play. Each one gives something and takes something; none is simply better. */
        public final float[] d;
        public final int how, wins;
        public final int color;
        public int color2;

        Item(String name, String line, int how, int wins, int color, int color2) {
            this.name = name;
            this.line = line;
            this.how = how;
            this.wins = wins;
            this.color = color;
            this.color2 = color2;
            d = new float[Stats.N];
        }

        Item two(int c) {
            color2 = c;
            return this;
        }

        Item(String name, String line, int wins, int color, float... d) {
            this.name = name;
            this.line = line;
            how = PEOPLE;
            this.wins = wins;
            this.color = color2 = color;
            this.d = d;
        }
    }

    // Order of effects: footwork, stamina, serve, forehand, backhand, net play.
    public static final Item[] RACKETS = {
        new Item("Driftwood", "Plain and honest.", 0, 0xC7A67A, 0, 0, 0, 0, 0, 0).two(0xA98556),
        new Item("Sandpiper", "Light in the hand, quick at the net.", 3, 0xE98F6B, .02f, 0, -.05f, 0, 0, .07f).two(0xF6F2E8),
        new Item("Old Cedar", "Heavy head for a heavy forehand.", 8, 0x9C4B4B, -.04f, 0, .02f, .07f, 0, -.02f).two(0xD9A05A),
        new Item("Paper Crane", "Balanced for a long, tidy backhand.", 13, 0x3F7F86, 0, 0, -.03f, -.02f, .08f, 0).two(0xF6F2E8),
        new Item("Millwright", "Long handle, tall serve.", 18, 0x8D78B8, -.03f, -.02f, .10f, .01f, -.02f, 0).two(0xD8CFEA),
        new Item("Lamplighter", "Rewards both wings, asks for breath.", 23, 0xF0C060, 0, -.09f, 0, .05f, .05f, 0).two(0x2F3E57),
        new Item("Oasis", "Soft and tireless.", 29, 0x7FB2A0, .02f, .09f, -.04f, -.02f, -.02f, 0).two(0xF0C060),
        new Item("Polaris", "For meeting the ball early.", 35, 0x8FB3D9, .03f, -.03f, .03f, .02f, .02f, -.06f).two(0x2F3E57),
        new Item("Kingfisher", "Darts to the ball and thinks later.", 5, 0x2E7FA8, .06f, -.03f, 0, .01f, -.03f, 0).two(0xE98F6B),
        new Item("Stonecutter", "Two firm wings, two heavy feet.", 16, 0x565A66, -.06f, 0, 0, .04f, .05f, -.02f).two(0xC9CDD4),
        new Item("Ferryman", "Carries you across long rallies.", 26, 0x6C9A5B, 0, .07f, -.05f, 0, .02f, -.02f).two(0xF6F2E8),
        new Item("Last Light", "For someone who has met everyone.", 40, 0x2A2F55, .03f, .02f, .03f, .03f, .03f, .03f).two(0xF0B45C),
    };
    public static final Item[] STRINGS = {
        new Item("House string", "Nothing to think about.", 0, 0xF6F2E8, 0, 0, 0, 0, 0, 0),
        new Item("Rain line", "Steadier from the back.", 5, 0x8FB3D9, 0, 0, -.03f, .02f, .03f, -.02f),
        new Item("Copper thread", "A firmer serve.", 11, 0xE98F6B, 0, 0, .06f, 0, -.03f, -.02f),
        new Item("Silk twist", "Touch and feel up close.", 17, 0xC9728A, 0, 0, -.02f, -.02f, 0, .06f),
        new Item("Harp wire", "A cleaner forehand, a stiffer arm.", 25, 0xF0C060, 0, -.04f, 0, .06f, 0, -.01f),
        new Item("Moss gut", "Easy on the body.", 32, 0x6C9A5B, .01f, .06f, -.04f, -.01f, -.01f, 0),
        new Item("Kitchen twine", "Cheap, cheerful and quick to the net.", 2, 0xC7A67A, .02f, 0, -.03f, -.02f, 0, .04f),
        new Item("Night cello", "Low, warm and very sure.", 38, 0x3B3F6B, 0, .02f, .02f, .03f, .03f, -.04f),
    };
    public static final Item[] SHOES = {
        new Item("Canvas", "Soft soles, no fuss.", 0, 0xF6F2E8, 0, 0, 0, 0, 0, 0),
        new Item("Trail", "Made for going on and on.", 6, 0x6C9A5B, -.02f, .07f, 0, 0, 0, -.03f),
        new Item("Swift", "Quick off the mark, quicker to tire.", 12, 0xE98F6B, .06f, -.06f, 0, 0, 0, 0),
        new Item("Anchor", "Planted feet for a planted serve.", 20, 0x2F3E57, -.05f, 0, .05f, .02f, 0, 0),
        new Item("Glide", "Forward and back like water.", 27, 0x3F7F86, .02f, -.01f, -.03f, 0, -.02f, .05f),
        new Item("Snowstep", "Light, sure and a little shy at the net.", 37, 0x8FB3D9, .05f, .02f, -.02f, 0, 0, -.05f),
        new Item("Boardwalk", "Grips when you lean into a shot.", 9, 0xC7A67A, -.02f, -.02f, 0, .03f, .03f, 0),
        new Item("Hare", "All start, no stop.", 31, 0x9C4B4B, .08f, -.04f, 0, -.02f, 0, 0),
    };

    /** A complete outfit. Purely for looks. */
    public static final class Kit extends Item {
        public final int pattern, bottom, trim;

        Kit(String name, String line, int how, int wins, int pattern, int shirt, int second, int bottom, int trim) {
            super(name, line, how, wins, shirt, second);
            this.pattern = pattern;
            this.bottom = bottom;
            this.trim = trim;
        }
    }

    public static final Kit[] KITS = {
        new Kit("Your own colours", "Whatever you picked under Look.", MATCHES, 0, Look.PLAIN, 0xF6F2E8, 0x3F7F86, 0x3F7F86, 0xE98F6B),
        new Kit("Lagoon stripes", "The club shirt of Heron Lagoon.", CLUB, 0, Look.HOOPS, 0xF6F2E8, 0x3F8F95, 0x2F5E6E, 0xE98F6B),
        new Kit("Woodland check", "Worn at Pine Hollow, warm as a blanket.", CLUB, 1, Look.CHECKS, 0x4C7A52, 0x3B6243, 0xEFE7D3, 0xD9A441),
        new Kit("Blossom fall", "Tea Terraces in the second week of spring.", CLUB, 2, Look.FLECKS, 0xF7DDD8, 0xD9798A, 0x7A4B52, 0xD9798A),
        new Kit("Mill sash", "Lavender Mill, for days with a breeze.", CLUB, 3, Look.SASH, 0xF6F2E8, 0x8D78B8, 0x6C5A97, 0x8D78B8),
        new Kit("City dusk", "Rooftop Seven at ten past eight.", CLUB, 4, Look.FADE, 0x3C4A7C, 0xF2A07E, 0x2A3358, 0xF2C08E),
        new Kit("Dune halves", "Dune Garden, sun on one side.", CLUB, 5, Look.HALVES, 0xF0C489, 0xB9694A, 0x7D4634, 0xF6F2E8),
        new Kit("Fern band", "The Glasshouse, freshly watered.", CLUB, 6, Look.BAND_WIDE, 0xF1F4E6, 0x4F8F6B, 0x2F5F48, 0xC9CF6E),
        new Kit("Star chart", "North Observatory, after closing time.", CLUB, 7, Look.FLECKS, 0x1F2A52, 0xF4E6A8, 0x121C3E, 0x86A3D6),
        new Kit("Pinstripe", "A little formal, for a third win.", MATCHES, 3, Look.PINS, 0x2F3E57, 0xDDE3EC, 0xF6F2E8, 0xF6F2E8),
        new Kit("Honey yoke", "Ten wins and still polite.", MATCHES, 10, Look.YOKE, 0xF6F2E8, 0xF0C060, 0x565A66, 0xF0C060),
        new Kit("Sea mist", "Soft at the edges.", MATCHES, 20, Look.FADE, 0xEAF4F2, 0x7FB2C6, 0x3F6F86, 0xF6F2E8),
        new Kit("Coral club", "Bright enough for cloudy days.", MATCHES, 32, Look.HOOPS, 0xE98F6B, 0xF6E3D3, 0xF6F2E8, 0x9C4B4B),
        new Kit("Quiet black", "Fifty wins. Nothing to prove.", MATCHES, 50, Look.BAND_WIDE, 0x2B2D34, 0x3A3D46, 0x2B2D34, 0xD9A441),
    };

    /** A ball. Purely for looks; all of them are easy to see on every court. */
    public static final class Ball extends Item {
        public final int a, b, seam;

        Ball(String name, String line, int wins, int a, int b, int seam) {
            super(name, line, MATCHES, wins, a, b);
            this.a = a;
            this.b = b;
            this.seam = seam;
        }
    }

    public static final Ball[] BALLS = {
        new Ball("Club felt", "The one everybody knows.", 0, 0xE6F06C, 0xE6F06C, 0xFBFBEF),
        new Ball("Clementine", "Peels off the strings.", 2, 0xFFA24D, 0xFFA24D, 0xFFF3DC),
        new Ball("Half moon", "Two sides to every point.", 5, 0xF8F4E4, 0xE6F06C, 0x8FA046),
        new Ball("Peony", "Easy on the eyes.", 9, 0xFF9DB4, 0xFF9DB4, 0xFFF1F3),
        new Ball("Bumblebee", "Hums on the way over.", 14, 0xFFD23F, 0xFFE88A, 0x4A3B22),
        new Ball("Glacier", "Cool under pressure.", 20, 0xBFEBFF, 0xF4FBFF, 0x5FA9CF),
        new Ball("Beach day", "Sun, sea, sun, sea.", 27, 0xFF8A70, 0xFFF4DE, 0x3FA6A6),
        new Ball("Mint cream", "Fresh every bounce.", 36, 0xA8F0CB, 0xFBFBEF, 0x4F8F6B),
        new Ball("Paper lantern", "Glows a little, or seems to.", 48, 0xFFC56B, 0xFFE7B0, 0xD8563A),
        new Ball("Pearl", "Kept in its own small box.", 65, 0xFDF8F0, 0xF3E3EE, 0xD9A441),
    };
}
