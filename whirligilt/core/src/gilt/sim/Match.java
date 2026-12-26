package gilt.sim;

/** One bowl on the way: its shape, who waits in it, and how many falls win it. The first rival's top is the prize. */
public final class Match {
    public final int id, place, falls;
    public final int[] tops, style; public final double[] skill, spin;
    public final Dish dish;

    private Match(int id, int falls, Dish d, double... who) {
        this.id = id; place = id == 30 ? 3 : id / 6; this.falls = falls; dish = d;
        int n = who.length / 4; tops = new int[n]; style = new int[n]; skill = new double[n]; spin = new double[n];
        for (int i = 0; i < n; i++) { tops[i] = (int) who[i * 4]; style[i] = (int) who[i * 4 + 1]; skill[i] = who[i * 4 + 2]; spin[i] = who[i * 4 + 3]; }
    }

    private static Dish round(double radius, double depth, double even) { Dish d = new Dish(); d.radius = radius; d.depth = depth * 0.92; d.even = even; d.tall = 1.18; return d; }
    private static Dish gaps(Dish d, int n, double low, double wide, double first) { d.gaps = n; d.low = low; d.wide = wide; d.first = first; return d; }
    private static Dish petals(Dish d, int n, double cut) { d.petals = n; d.cut = cut; return d; }
    private static Dish hill(Dish d, double h, double w) { d.hill = h; d.hillWide = w; return d; }
    private static Dish twin(Dish d, double t) { d.twin = t; d.radius *= 1.12; d.tall = 1.22; return d; }
    private static Dish inlay(Dish d, int n, double at, double size, double grip, double turn) { d.patches = n; d.patchAt = at; d.patchSize = size; d.patchGrip = grip; d.patchTurn = turn; return d; }
    private static final double P = Math.PI;
    private static final int D = Brain.DRIFT, H = Brain.HUNT, M = Brain.HOLD, R = Brain.RING, S = Brain.SLY;

    private static Match m(int id, int falls, Dish d, double... who) { return new Match(id, falls, d.build(), who); }

    /** The road: top, style, skill and share of a full throw for each rival. The top won in bowl n is top n + 1. Skill and spin are set by desktop/.../Tune so that the bowls get steadily harder. */
    public static final Match[] ROAD = {
        // Reeds: plain round bowls, one thing at a time.
        m(0, 1, round(.165, .046, .45), 1, D, .05, .40), m(1, 1, round(.165, .044, .45), 2, M, .10, .48), m(2, 1, round(.168, .042, .40), 3, H, .12, .66),
        m(3, 2, round(.165, .040, .40), 4, H, .35, .72), m(4, 2, round(.168, .042, .35), 5, S, .46, 1.10), m(5, 2, round(.172, .040, .40), 6, R, .75, 1.03),
        // Waves: low places in the rim.
        m(6, 2, gaps(round(.166, .046, .35), 2, .75, .42, 0), 7, M, .26, .85), m(7, 2, gaps(round(.166, .046, .35), 2, .75, .42, P / 2), 8, S, .60, .88), m(8, 2, gaps(round(.166, .048, .30), 3, .80, .34, P / 2), 9, H, .20, .91),
        m(9, 2, gaps(round(.168, .046, .30), 3, .85, .36, -P / 2), 10, H, .30, 1.09), m(10, 2, gaps(round(.166, .046, .30), 4, .80, .30, P / 4), 11, M, .15, .99), m(11, 2, gaps(round(.170, .048, .30), 6, .50, .18, 0), 12, R, .74, 1.06),
        // Plum: petals to hide in, and company.
        m(12, 2, petals(round(.176, .046, .35), 5, .16), 13, M, .66, .74), m(13, 2, petals(round(.176, .046, .35), 5, .16), 14, D, .30, .94, 1, D, .24, .86), m(14, 2, petals(round(.178, .046, .30), 4, .20), 15, R, .70, 1.11),
        m(15, 2, petals(round(.178, .048, .30), 6, .15), 16, S, .58, .94, 13, D, .56, .76), m(16, 2, gaps(petals(round(.178, .046, .30), 5, .16), 5, .7, .22, -P / 2), 17, H, .36, .74), m(17, 2, petals(round(.180, .048, .30), 8, .13), 18, S, .30, .98, 15, D, .30, .86),
        // Pine: hills, rings and hollows.
        m(18, 2, hill(round(.172, .046, .30), .011, .045), 19, H, .50, .97), m(19, 2, hill(round(.172, .046, .30), -.007, .05), 20, R, .70, .98), m(20, 2, twin(round(.166, .046, .30), .10), 21, M, .60, .92),
        m(21, 2, gaps(hill(round(.172, .046, .30), .018, .05), 2, .8, .4, P / 2), 22, S, .74, .96), m(22, 2, twin(gaps(round(.168, .046, .30), 2, .8, .34, 0), .10), 23, H, .38, .91), m(23, 3, hill(petals(round(.180, .048, .28), 5, .14), .011, .045), 24, R, .58, .95),
        // Storm: slippery shell and rough red gold.
        m(24, 2, inlay(round(.172, .046, .28), 3, .085, .036, .12, P / 2), 25, R, .90, .82), m(25, 2, inlay(gaps(round(.172, .046, .28), 3, .8, .32, -P / 2), 3, .10, .034, 1.9, P / 2), 26, M, .66, 1.11), m(26, 2, inlay(twin(round(.168, .046, .30), .10), 1, 0, .045, .12, 0), 27, H, .74, .80),
        m(27, 2, inlay(petals(round(.180, .048, .28), 6, .14), 6, .092, .024, .12, 0), 28, S, .54, .94, 26, D, .48, .76), m(28, 2, inlay(gaps(round(.174, .048, .28), 4, .85, .30, 0), 4, .095, .030, .12, P / 4), 29, S, .84, .89), m(29, 3, gaps(hill(round(.182, .048, .26), .014, .04), 8, .8, .14, 0), 30, H, .55, 1.10),
    };
    /** Where the coach gives its lessons: the bowl of each on the road, and how many tops of the coach stand in it. */
    public static final int[] HOME = {1, 2, 4, 6, 9, 13};
    public static final Match[] PRACTICE = new Match[HOME.length];
    static { for (int i = 0; i < HOME.length; i++) PRACTICE[i] = i == 5 ? new Match(HOME[i], 1, ROAD[HOME[i]].dish, 1, D, .3, .8, 3, D, .3, .8) : new Match(HOME[i], 1, ROAD[HOME[i]].dish, 1, i == 4 ? H : D, .35, .8); }
    /** The long bowl, where one rival follows another. */
    public static final Match LONG = m(30, 1, gaps(petals(round(.184, .048, .32), 6, .10), 2, .6, .4, 0), 1, D, .2, .6);
}
