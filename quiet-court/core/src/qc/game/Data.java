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
            float b = 0.15f + venue * 0.1f - venue * venue * 0.0022f + index * 0.018f;
            float a = 0, st = 0, se = 0, f = 0, bh = 0, v = 0;
            if (style == Style.HITTER) { f = .10f; bh = .04f; a = -.07f; st = -.05f; }
            else if (style == Style.WALL) { a = .08f; st = .12f; f = -.06f; se = -.08f; v = -.06f; }
            else if (style == Style.NET) { v = .13f; se = .03f; bh = -.06f; st = -.04f; }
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
            hand = id % 7 == 4 ? -1 : 1;
        }

        private static float cl(float v) {
            return Math.max(.05f, Math.min(.95f, v));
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

    /** A racket, string or shoe. Each one gives something and takes something; none is simply better. */
    public static final class Item {
        public final String name, line;
        public final float[] d;
        /** Different opponents beaten before it appears. */
        public final int wins;
        public final int color;

        Item(String name, String line, int wins, int color, float... d) {
            this.name = name;
            this.line = line;
            this.wins = wins;
            this.color = color;
            this.d = d;
        }
    }

    // Order of effects: footwork, stamina, serve, forehand, backhand, net play.
    public static final Item[] RACKETS = {
        new Item("Driftwood", "Plain and honest.", 0, 0xC7A67A, 0, 0, 0, 0, 0, 0),
        new Item("Sandpiper", "Light in the hand, quick at the net.", 3, 0xE98F6B, .02f, 0, -.05f, 0, 0, .07f),
        new Item("Old Cedar", "Heavy head for a heavy forehand.", 8, 0x9C4B4B, -.04f, 0, .02f, .07f, 0, -.02f),
        new Item("Paper Crane", "Balanced for a long, tidy backhand.", 13, 0x3F7F86, 0, 0, -.03f, -.02f, .08f, 0),
        new Item("Millwright", "Long handle, tall serve.", 18, 0x8D78B8, -.03f, -.02f, .10f, .01f, -.02f, 0),
        new Item("Lamplighter", "Rewards both wings, asks for breath.", 23, 0xF0C060, 0, -.09f, 0, .05f, .05f, 0),
        new Item("Oasis", "Soft and tireless.", 29, 0x7FB2A0, .02f, .09f, -.04f, -.02f, -.02f, 0),
        new Item("Polaris", "For meeting the ball early.", 35, 0x8FB3D9, .03f, -.03f, .03f, .02f, .02f, -.06f),
    };
    public static final Item[] STRINGS = {
        new Item("House string", "Nothing to think about.", 0, 0xF6F2E8, 0, 0, 0, 0, 0, 0),
        new Item("Rain line", "Steadier from the back.", 5, 0x8FB3D9, 0, 0, -.03f, .02f, .03f, -.02f),
        new Item("Copper thread", "A firmer serve.", 11, 0xE98F6B, 0, 0, .06f, 0, -.03f, -.02f),
        new Item("Silk twist", "Touch and feel up close.", 17, 0xC9728A, 0, 0, -.02f, -.02f, 0, .06f),
        new Item("Harp wire", "A cleaner forehand, a stiffer arm.", 25, 0xF0C060, 0, -.04f, 0, .06f, 0, -.01f),
        new Item("Moss gut", "Easy on the body.", 32, 0x6C9A5B, .01f, .06f, -.04f, -.01f, -.01f, 0),
    };
    public static final Item[] SHOES = {
        new Item("Canvas", "Soft soles, no fuss.", 0, 0xF6F2E8, 0, 0, 0, 0, 0, 0),
        new Item("Trail", "Made for going on and on.", 6, 0x6C9A5B, -.02f, .07f, 0, 0, 0, -.03f),
        new Item("Swift", "Quick off the mark, quicker to tire.", 12, 0xE98F6B, .06f, -.06f, 0, 0, 0, 0),
        new Item("Anchor", "Planted feet for a planted serve.", 20, 0x2F3E57, -.05f, 0, .05f, .02f, 0, 0),
        new Item("Glide", "Forward and back like water.", 27, 0x3F7F86, .02f, -.01f, -.03f, 0, -.02f, .05f),
        new Item("Snowstep", "Light, sure and a little shy at the net.", 37, 0x8FB3D9, .05f, .02f, -.02f, 0, 0, -.05f),
    };
}
