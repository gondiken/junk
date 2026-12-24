package gilt.sim;

/** One bowl on the way: its shape, who waits in it, and how many falls win it. The first rival's top is the prize. */
public final class Match {
    /** Set by desktop/.../Tune so that the bowls get steadily harder for a robot of steady skill. */
    public static final double[] TUNE = {0.05, 0.00, 0.00, 0.00, 0.10, -0.04, -0.08, -0.04, -0.16, -0.06, -0.20, 0.04, -0.03, -0.24, 0.00, -0.38, -0.20, -0.50, -0.38, -0.32, -0.12, -0.10, -0.18, -0.42, -0.02, -0.28, -0.34, -0.46, -0.08, -0.26};
    public final int id, place, falls;
    public final int[] tops, style; public final double[] skill, spin;
    public final Dish dish;

    private double[] skill0, spin0;
    public void tune(double k) {
        if (skill0 == null) { skill0 = skill.clone(); spin0 = spin.clone(); }
        for (int i = 0; i < skill.length; i++) { skill[i] = Math.max(0, skill0[i] + k); spin[i] = spin0[i] + k * share(); }
    }

    /** Several rivals stay together only if none of them tires long before the player does. */
    private double share() { return tops.length > 1 ? 0.12 : 0.45; }

    private Match(int id, int falls, Dish d, double... who) {
        this.id = id; place = id == 30 ? 3 : id / 6; this.falls = falls; dish = d;
        int n = who.length / 4; tops = new int[n]; style = new int[n]; skill = new double[n]; spin = new double[n];
        double k = id < TUNE.length ? TUNE[id] : 0;
        for (int i = 0; i < n; i++) { tops[i] = (int) who[i * 4]; style[i] = (int) who[i * 4 + 1]; skill[i] = Math.max(0, who[i * 4 + 2] + k); spin[i] = who[i * 4 + 3] + k * share(); }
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

    /** The road: top, style, skill and share of a full throw for each rival. The top won in bowl n is top n + 1. */
    public static final Match[] ROAD = {
        // Reeds: plain round bowls, one thing at a time.
        m(0, 1, round(.165, .046, .45), 1, D, .00, .38), m(1, 1, round(.165, .044, .45), 2, M, .10, .48), m(2, 1, round(.168, .042, .40), 3, H, .12, .66),
        m(3, 2, round(.165, .040, .40), 4, H, .25, .84), m(4, 2, round(.168, .042, .35), 5, S, .26, 1.06), m(5, 2, round(.172, .040, .40), 6, R, .49, 1.0),
        // Waves: low places in the rim.
        m(6, 2, gaps(round(.166, .046, .35), 2, .75, .42, 0), 7, M, .24, .90), m(7, 2, gaps(round(.166, .046, .35), 2, .75, .42, P / 2), 8, S, .42, .92), m(8, 2, gaps(round(.166, .048, .30), 3, .80, .34, P / 2), 9, H, .46, .94),
        m(9, 2, gaps(round(.168, .046, .30), 3, .85, .36, -P / 2), 10, R, .50, .95), m(10, 2, gaps(round(.166, .046, .30), 4, .80, .30, P / 4), 11, M, .55, .96), m(11, 2, gaps(round(.170, .048, .30), 6, .50, .18, 0), 12, R, .70, 1.03),
        // Plum: petals to hide in, and company.
        m(12, 2, petals(round(.176, .046, .35), 5, .16), 13, M, .48, .93), m(13, 2, petals(round(.176, .046, .35), 5, .16), 14, D, .35, .92, 1, D, .30, .87), m(14, 2, petals(round(.178, .046, .30), 4, .20), 15, R, .60, .98),
        m(15, 2, petals(round(.178, .048, .30), 6, .15), 16, S, .46, 1.06, 13, M, .44, .88), m(16, 2, gaps(petals(round(.178, .046, .30), 5, .16), 5, .7, .22, -P / 2), 17, H, .66, .99), m(17, 2, petals(round(.180, .048, .30), 8, .13), 18, S, .50, 1.04, 15, D, .44, .92),
        // Pine: hills, rings and hollows.
        m(18, 2, hill(round(.172, .046, .30), .016, .045), 19, H, .60, .93), m(19, 2, hill(round(.172, .046, .30), -.012, .05), 20, M, .70, 1.0), m(20, 2, twin(round(.166, .046, .30), .10), 21, R, .72, 1.0),
        m(21, 2, gaps(hill(round(.172, .046, .30), .018, .05), 2, .8, .4, P / 2), 22, S, .74, 1.0), m(22, 2, twin(gaps(round(.168, .046, .30), 2, .8, .34, 0), .10), 23, H, .76, 1.0), m(23, 3, hill(petals(round(.180, .048, .28), 5, .14), .015, .045), 24, M, .82, 1.02),
        // Storm: slippery shell and rough red gold.
        m(24, 2, inlay(round(.172, .046, .28), 3, .085, .036, .12, P / 2), 25, R, .80, 1.0), m(25, 2, inlay(gaps(round(.172, .046, .28), 3, .8, .32, -P / 2), 3, .10, .034, 1.9, P / 2), 26, M, .84, 1.02), m(26, 2, inlay(twin(round(.168, .046, .30), .10), 1, 0, .045, .12, 0), 27, H, .86, 1.02),
        m(27, 2, inlay(petals(round(.180, .048, .28), 6, .14), 6, .092, .024, .12, 0), 28, S, .56, 1.01, 26, D, .50, .88), m(28, 2, inlay(gaps(round(.174, .048, .28), 4, .85, .30, 0), 4, .095, .030, .12, P / 4), 29, S, .92, 1.04), m(29, 3, gaps(hill(round(.182, .048, .26), .014, .04), 8, .8, .14, 0), 30, H, .97, 1.06),
    };
    /** The long bowl, where one rival follows another. */
    public static final Match LONG = m(30, 1, gaps(petals(round(.184, .048, .32), 6, .10), 2, .6, .4, 0), 1, D, .2, .6);
}
