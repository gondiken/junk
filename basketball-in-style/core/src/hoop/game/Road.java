package hoop.game;

import hoop.gfx.Look;
import hoop.gfx.Place;
import hoop.sim.*;

/** The way through the game: thirty-six stops in six places, each with rivals who play in their own way, a rule of the house and a prize. */
public final class Road {
    private Road() {}

    public static final int COUNT = 36, EACH = 6;

    /** What a star is given for. */
    public static final int SHEETS = 0, LEAD = 1, HOLD = 2, FAKES = 3, PASSES = 4, STEALS = 5, BLOCKS = 6, SWISHES = 7, BIG = 8, CROSSES = 9, FAR = 10, DUNKS = 11, GOLD = 12;

    /** Somebody to play against or with. */
    public static final class Player {
        public final String name;
        public final String says;
        final float[] a;
        final Look look;

        /** far, drive, trick, share, jumpy, thief, sag, then pace, touch, spring, size, hands. */
        Player(String name, String says, Look look, float... a) {
            this.name = name;
            this.says = says;
            this.look = look;
            this.a = a;
        }
    }

    public static final class Stop {
        public int n, place, target, lesson = -1, prize;
        public Player[] rivals;
        public int side = 1;
        public float[][] court;
        public int back;
        public boolean keep, swish, straight;
        public float ice;
        /** Points they start with. */
        public int ahead;
        /** The rule of the house in a few words, or null. */
        public String rule;
        public final int[] star = new int[2], much = new int[2];
    }

    // ---- Courts -------------------------------------------------------------------------------------------------

    /** Big number far, small number near. */
    static final float[][] PLAIN = {{0, 2.3f, 2}, {2.3f, 0, 2, 2, 2, 2}, {-1, 99, 3, 3, 3, 3, 3}},
        FIRST = {{0, 2.4f, 2}, {2.4f, 0, 2, 2, 2}, {-1, 99, 3, 3, 3}},
        CORNERS = {{0, 2.3f, 2}, {2.3f, 0, 2, 2, 2, 2}, {-1, 99, 4, 3, 3, 3, 4}},
        MIDDLE = {{0, 2.0f, 1}, {2.0f, 4.1f, 3, 2, 3}, {4.1f, 0, 2, 2, 2, 2}, {-1, 99, 3, 3, 3, 3, 3}},
        DEEP = {{0, 2.3f, 2}, {2.3f, 0, 2, 2, 2, 2}, {-1, 7.9f, 3, 3, 3, 3}, {7.9f, 99, 4, 4, 4}},
        ISLANDS = {{0, 2.3f, 1}, {2.3f, 0, 1, 3, 1, 3, 1}, {-1, 99, 2, 4, 2, 4, 2}},
        POOR = {{0, 2.3f, 1}, {2.3f, 0, 1, 2, 2, 1}, {-1, 99, 3, 2, 3, 2, 3}},
        SIDES = {{0, 2.3f, 2}, {2.3f, 0, 1, 1, 3, 3}, {-1, 99, 2, 2, 3, 4, 4}},
        RICH = {{0, 2.3f, 3}, {2.3f, 0, 3, 3, 3, 3}, {-1, 7.9f, 4, 4, 4, 4}, {7.9f, 99, 5, 5, 5}};

    // ---- People -------------------------------------------------------------------------------------------------

    private static Look look(int skin, int hair, int cut, int shirt, int trim, int shorts, int print, int number) {
        Look l = new Look();
        l.skin = skin; l.hair = hair; l.cut = cut; l.shirt = shirt; l.trim = trim; l.shorts = shorts; l.print = print; l.number = number;
        l.stripe = trim;
        l.sock = 0xF6EBD6;
        l.shoe = shorts == 0xF6EBD6 ? shirt : 0xF6EBD6;
        return l;
    }

    private static Look with(Look l, int band, int beard, int sleeve, float tall, float wide) { l.band = band; l.beard = beard; l.sleeve = sleeve; l.tall = tall; l.wide = wide; return l; }

    private static final int CREAM = 0xF6EBD6, INK = 0x2A1A3C, BLUE = 0x2B59B8, GREEN = 0x1F8A6B, PINK = 0xF07EA6, VIOLET = 0x6A3FA0, TEAL = 0x17837F, SKY = 0x5E9AC6, NAVY = 0x23306B, LEAF = 0x6BA644;

    //                                                                                  far  drive trick share jumpy thief sag   pace touch spring size hands
    static final Player
        PIP = new Player("Pip", "Stands far away", look(0xE0A070, 0x7A3B1E, 0, SKY, CREAM, NAVY, 0, 1), .4f, .3f, 0, .5f, .2f, 0, 1.25f, .92f, 1, .9f, .94f, .9f),
        TESS = new Player("Tess", "Stands very close", look(0x8A4B2E, 0x241A22, 2, GREEN, CREAM, CREAM, 1, 8), .4f, .5f, 0, .5f, .15f, .1f, -.25f, .96f, 1, .95f, .95f, .95f),
        BRUNO = new Player("Bruno", "Loves high numbers", with(look(0xC9845A, 0x3B2118, 5, NAVY, 0x8AD3CC, NAVY, 2, 33), 0, 1, 0, 1.03f, 1.12f), 1, .1f, .1f, .5f, .3f, .1f, .45f, .92f, 1.05f, .95f, 1.03f, 1),
        KITO = new Player("Kito", "Jumps at everything", look(0x4E2A24, 0x241A22, 3, VIOLET, CREAM, CREAM, 5, 5), .4f, .6f, .1f, .5f, 1.6f, .1f, .25f, 1, 1, 1.15f, .97f, 1),
        SUNNY = new Player("Sunny", "Shoots when free", with(look(0xEBB88C, 0xD9A441, 4, TEAL, CREAM, INK, 6, 12), 0, 0, 1, .98f, .95f), 1, 0, .1f, .5f, .4f, .1f, .55f, .98f, 1.2f, 1, .98f, 1),
        JUNO = new Player("Juno", "Fakes, then goes", look(0x6B3A2A, 0x241A22, 7, INK, PINK, PINK, 4, 21), .4f, .8f, 1, .5f, .3f, .2f, .3f, 1.02f, 1.05f, 1, 1, 1),
        OTTO = new Player("Otto", "Waits in the corners", with(look(0xE0A070, 0xE8E0D2, 0, BLUE, CREAM, BLUE, 7, 40), 0, 1, 0, 1, 1.06f), 1, .1f, .3f, .5f, .4f, .1f, .5f, .95f, 1.15f, .95f, 1, 1),
        RIO = new Player("Rio", "Runs at the hoop", look(0xB4693F, 0x3B2118, 6, GREEN, 0xF2D43A, CREAM, 2, 10), 0, 1, .1f, .5f, .4f, .2f, .35f, 1.09f, 1, 1.08f, 1, 1),
        MINA = new Player("Mina", "Grabs at the ball", with(look(0xC9845A, 0x241A22, 8, NAVY, PINK, NAVY, 5, 17), PINK, 0, 0, .96f, .94f), .5f, .5f, .3f, .5f, .3f, 1.0f, .05f, 1.04f, 1, .95f, .97f, 1.08f),
        DEV = new Player("Dev", "Passes early", look(0x8A4B2E, 0x241A22, 0, TEAL, CREAM, CREAM, 1, 4), .5f, .4f, .2f, 1, .4f, .2f, .35f, 1, 1.05f, 1, 1, 1),
        FAYE = new Player("Faye", "Shoots from far", look(0x4E2A24, 0x7A3B1E, 1, SKY, INK, INK, 6, 30), 1, .3f, .3f, .7f, .4f, .2f, .5f, 1, 1.2f, 1, .99f, 1),
        BO = new Player("Bo", "Tall. Blocks shots", with(look(0xE0A070, 0x3B2118, 3, INK, SKY, INK, 1, 55), 0, 0, 0, 1.13f, 1.08f), .2f, .7f, .1f, .5f, 1.0f, .1f, .35f, .97f, 1, 1.1f, 1.09f, 1.12f),
        LUX = new Player("Lux", "Turns very sharply", with(look(0x6B3A2A, 0xD9A441, 1, VIOLET, 0xF2D43A, VIOLET, 3, 0), 0xF2D43A, 0, 0, .98f, .96f), .5f, .9f, .5f, .5f, .4f, .4f, .25f, 1.1f, 1.05f, 1, .98f, 1),
        NICO = new Player("Nico", "Never misses when free", with(look(0xEBB88C, 0x241A22, 7, NAVY, CREAM, CREAM, 5, 9), 0, 0, 2, 1, 1), 1, .3f, .5f, .5f, .4f, .3f, .4f, 1.03f, 1.35f, 1, 1, 1),
        IVY = new Player("Ivy", "Guards big numbers", look(0xC9845A, 0x7A3B1E, 4, LEAF, INK, INK, 3, 14), .7f, .5f, .5f, .7f, .35f, .5f, .1f, 1.05f, 1.1f, 1, 1, 1.03f),
        ZED = new Player("Zed", "Fast hands", with(look(0x4E2A24, 0x241A22, 5, INK, LEAF, LEAF, 4, 99), LEAF, 0, 0, 1.02f, 1), .5f, .7f, .5f, .5f, .4f, 1.1f, .05f, 1.07f, 1.08f, 1, 1, 1.12f),
        NORA = new Player("Nora", "Slides on the ice", with(look(0xEBB88C, 0xE8E0D2, 2, SKY, NAVY, NAVY, 7, 25), NAVY, 0, 2, 1, 1), .8f, .6f, .5f, .7f, .4f, .4f, .3f, 1.08f, 1.12f, 1, 1, 1),
        BEAR = new Player("Bear", "Strong under the hoop", with(look(0xB4693F, 0x3B2118, 0, NAVY, SKY, SKY, 1, 77), 0, 1, 0, 1.12f, 1.2f), .1f, 1, .3f, .5f, .7f, .2f, .3f, .97f, 1.05f, 1.12f, 1.09f, 1.15f),
        VERA = new Player("Vera", "Has every trick", look(0x8A4B2E, 0x3B2118, 8, VIOLET, SKY, CREAM, 6, 11), .7f, .8f, .9f, .7f, .3f, .7f, .2f, 1.08f, 1.15f, 1.05f, 1, 1.05f),
        ACE = new Player("Ace", "Champion of the fair", with(look(0x6B3A2A, 0x241A22, 3, INK, 0xF2D43A, INK, 6, 1), 0xF2D43A, 0, 2, 1.05f, 1), .8f, .8f, .7f, .8f, .35f, .7f, .15f, 1.1f, 1.25f, 1.12f, 1.04f, 1.08f),
        // Those who play with you.
        LOLA = new Player("Lola", "Good from far", look(0xE0A070, 0x7A3B1E, 1, 0, 0, 0, 0, 6), .9f, .4f, .2f, 1, .3f, .3f, .3f, 1, 1.1f, 1, .98f, 1),
        SAM = new Player("Sam", "Strong rebounder", with(look(0x4E2A24, 0x241A22, 0, 0, 0, 0, 0, 15), 0, 1, 0, 1.08f, 1.08f), .3f, .8f, .2f, 1, .5f, .3f, .3f, 1, 1, 1.08f, 1.05f, 1.08f);

    // ---- Stops --------------------------------------------------------------------------------------------------

    private static Stop stop(int n, float[][] court, int target, String rule, int a, int am, int b, int bm, Player... r) {
        Stop s = new Stop();
        s.n = n;
        s.place = n / EACH;
        s.court = court;
        s.target = target;
        s.rule = rule;
        s.star[0] = a; s.much[0] = am;
        s.star[1] = b; s.much[1] = bm;
        s.rivals = r;
        s.side = r.length;
        s.prize = n;
        return s;
    }

    private static Stop teach(Stop s, int lesson) { s.lesson = lesson; return s; }
    private static Stop keep(Stop s) { s.keep = true; return s; }
    private static Stop swish(Stop s) { s.swish = true; return s; }
    private static Stop back(Stop s) { s.back = 2; return s; }
    private static Stop ice(Stop s) { s.ice = 1; return s; }
    private static Stop straight(Stop s) { s.straight = true; return s; }
    private static Stop ahead(Stop s, int n) { s.ahead = n; return s; }

    public static final Stop[] STOPS = {
        // The courtyard: the basic ideas, one at a time.
        teach(stop(0, FIRST, 7, null, LEAD, 3, SHEETS, 3, PIP), Coach.SPACE),
        teach(stop(1, FIRST, 7, null, LEAD, 3, BIG, 1, TESS), Coach.PAST),
        teach(stop(2, PLAIN, 9, null, BIG, 2, SHEETS, 4, BRUNO), Coach.BIG),
        teach(stop(3, PLAIN, 9, null, FAKES, 2, LEAD, 4, KITO), Coach.FAKE),
        teach(stop(4, PLAIN, 11, null, HOLD, 7, BIG, 2, SUNNY), Coach.GUARD),
        teach(stop(5, PLAIN, 11, null, BLOCKS, 1, HOLD, 6, JUNO), Coach.WAIT),
        // The beach: other numbers, and a friend.
        teach(stop(6, CORNERS, 11, "Corners are 4", BIG, 2, GOLD, 3, OTTO), Coach.OUT),
        teach(stop(7, MIDDLE, 11, "3 close to the hoop", CROSSES, 2, SHEETS, 5, RIO), Coach.CROSS),
        teach(stop(8, PLAIN, 11, null, STEALS, 1, HOLD, 7, MINA), Coach.STEAL),
        teach(stop(9, PLAIN, 11, null, PASSES, 2, LEAD, 4, DEV, FAYE), Coach.PASS),
        stop(10, CORNERS, 11, "Corners are 4", PASSES, 3, BIG, 3, OTTO, RIO),
        stop(11, DEEP, 13, "Far away is 4", SHEETS, 5, HOLD, 8, FAYE, JUNO),
        // The rooftop: whoever scores goes on.
        keep(stop(12, PLAIN, 11, "Score and keep the ball", LEAD, 5, SHEETS, 5, SUNNY)),
        keep(stop(13, CORNERS, 11, "Score and keep the ball", FAKES, 2, HOLD, 6, BO)),
        swish(stop(14, PLAIN, 13, "Only net: 1 more", SWISHES, 2, STEALS, 1, LUX)),
        keep(stop(15, DEEP, 13, "Score and keep the ball", PASSES, 3, LEAD, 5, DEV, MINA)),
        swish(stop(16, MIDDLE, 13, "Only net: 1 more", SWISHES, 3, BLOCKS, 1, BO, SUNNY)),
        keep(swish(stop(17, CORNERS, 15, "Keep the ball. Only net: 1 more", HOLD, 9, SHEETS, 6, NICO))),
        // The glass garden: numbers grow again, and there are three of you.
        back(stop(18, PLAIN, 13, "Numbers grow back", BIG, 4, LEAD, 4, IVY)),
        back(stop(19, ISLANDS, 13, "Numbers grow back", FAKES, 2, STEALS, 2, ZED)),
        back(stop(20, PLAIN, 13, "Numbers grow back", PASSES, 4, HOLD, 8, IVY, RIO, FAYE)),
        back(stop(21, SIDES, 13, "Right side pays more. Grow back", BIG, 4, CROSSES, 2, LUX, KITO)),
        back(stop(22, ISLANDS, 15, "Numbers grow back", SHEETS, 6, BLOCKS, 2, ZED, BO, DEV)),
        back(keep(stop(23, CORNERS, 15, "Grow back. Keep the ball", LEAD, 5, GOLD, 5, IVY, ZED))),
        // The snow village: slippery ground, poor numbers.
        ice(stop(24, PLAIN, 13, "Slippery", LEAD, 4, FAKES, 2, NORA)),
        ice(stop(25, POOR, 11, "Slippery. Few high numbers", CROSSES, 2, HOLD, 6, BEAR)),
        ice(stop(26, CORNERS, 13, "Slippery", PASSES, 4, BIG, 3, NORA, OTTO)),
        straight(ice(stop(27, DEEP, 13, "Slippery. Numbers drop to 1", SHEETS, 7, LEAD, 4, NICO))),
        ice(ahead(stop(28, PLAIN, 15, "Slippery. They start with 2", HOLD, 11, STEALS, 2, BEAR, OTTO, NORA), 2)),
        ice(straight(stop(29, ISLANDS, 15, "Slippery. Numbers drop to 1", SHEETS, 7, PASSES, 4, BEAR, NORA))),
        // The night fair: everything together.
        stop(30, RICH, 21, "High numbers everywhere", BIG, 6, LEAD, 6, VERA),
        swish(back(stop(31, ISLANDS, 17, "Grow back. Only net: 1 more", SWISHES, 3, HOLD, 11, NICO, LUX))),
        keep(ahead(stop(32, DEEP, 17, "They start with 2. Keep the ball", LEAD, 3, STEALS, 2, VERA, ZED), 2)),
        straight(stop(33, RICH, 21, "Numbers drop to 1", SHEETS, 8, BLOCKS, 2, VERA, BEAR, FAYE)),
        keep(swish(stop(34, SIDES, 17, "Keep the ball. Only net: 1 more", FAKES, 3, HOLD, 11, ACE))),
        back(stop(35, RICH, 25, "The last match. Numbers grow back", LEAD, 6, SHEETS, 9, ACE, VERA, NICO)),
    };

    public static final String[] ASK = {"Score from # places", "Win by # points", "They get # or less", "# baskets after a fake", "# baskets after a pass", "Steal it # times", "Block # shots", "Only net # times",
        "# baskets worth 3 or more", "# baskets after a sharp turn", "# baskets from far", "Dunk # times", "# throws in the gold"};

    public static String ask(int kind, int n) {
        String s = ASK[kind].replace("#", "" + n);
        return n != 1 ? s : kind == STEALS ? "Steal it once" : kind == BLOCKS ? "Block a shot" : s.replace("1 baskets", "1 basket").replace("1 throws", "1 throw").replace("1 times", "once");
    }

    /** How strong somebody plays at a stop, 0..1; easier takes some off again. */
    public static float level(int n, int easier) { float t = n / 35f; return Math.max(0, .98f * (float) Math.pow(t, .66) - .13f * easier); }

    public static Man man(Player p, int team, int id, float level) {
        Man m = new Man(team, id);
        float[] a = p.a;
        float k = .88f + .13f * level;
        m.far = a[0]; m.drive = a[1]; m.trick = a[2]; m.share = a[3]; m.jumpy = a[4]; m.thief = a[5]; m.sag = a[6];
        m.pace = a[7] * k; m.touch = a[8]; m.spring = a[9]; m.size = a[10]; m.hands = a[11];
        float raw = Math.max(0, 1 - level * 5);
        m.shaky = .108f - .076f * level + .15f * raw;
        m.lag = .42f - .28f * level + .22f * raw;
        m.pace *= 1 - .10f * raw;
        return m;
    }

    /** The look of somebody in the colours of a team; null keeps their own. */
    public static Look look(Player p, Look team) {
        Look l = p.look.copy();
        if (team != null) { l.shirt = team.shirt; l.trim = team.trim; l.shorts = team.shorts; l.stripe = team.stripe; l.print = team.print; l.shoe = team.shoe; l.sock = team.sock; }
        return l;
    }

    public static Match match(Stop s, Man[] ours, int easier, int first, float level) {
        Man[] r = new Man[s.side];
        for (int i = 0; i < r.length; i++) r[i] = man(s.rivals[i], 1, 3 + i + s.n * 7, level);
        Match m = new Match(new Court(s.court, s.back), ours, r, s.target, first);
        m.winnersOut = s.keep;
        m.swish = s.swish;
        m.court.straight = s.straight;
        m.ice = s.ice;
        m.score[1] = Math.max(0, s.ahead - easier);
        m.help = Math.max(.15f, .55f - .4f * level);
        return m;
    }

    /** Who plays beside you. */
    public static Man[] mates(int side, float level) {
        Man[] m = new Man[side];
        m[0] = new Man(0, 0);
        m[0].person = true;
        // The first stops forgive an unsteady thumb.
        for (int i = 0; i < 1; i++) m[i].touch = 1 + 2.4f * (float) Math.pow(Math.max(0, 1 - level * 2.4f), 1.5);
        for (int i = 1; i < side; i++) m[i] = man(i == 1 ? LOLA : SAM, 0, i, .35f + .4f * level);
        return m;
    }
}
