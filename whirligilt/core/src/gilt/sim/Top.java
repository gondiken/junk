package gilt.sim;

/** A spinning top as a rigid body: where it is, how it leans, and how it turns. Metres, kilograms, seconds. */
public final class Top {
    // ---- How it is made ----
    /** Radius of the body, how far its widest edge is above the foot, and the height of the whole top. */
    public double radius = 0.026, edge = 0.014, tall = 0.040;
    public double mass = 0.050;
    /** Roundness of the foot: a needle is about 0.0015, a broad foot 0.008. */
    public double foot = 0.004;
    /** How rough the edge is: 0.1 polished, 0.5 toothed. */
    public double bite = 0.2;
    /** +1 turns left (seen from above, against the clock), -1 right. */
    public int hand = 1;

    // ---- How it moves ----
    /** Middle of mass, its speed, the direction of the axis, and the turning momentum. */
    public final double[] p = new double[3], v = new double[3], a = {0, 0, 1}, l = new double[3];
    public double i1, i3;
    /** Middle of mass above the foot. */
    public double low;

    // ---- What its owner asks for ----
    public boolean steer; public double tx, ty;
    /** A thrust in this direction, asked for once. */
    public double thrustX, thrustY; public boolean thrust;
    double push, pushX, pushY;
    /** How weary of leaning, 0 to 1. */
    public double strain;
    /** How weary of striking, 0 to 1.7. */
    public double tired;
    /** How long it still reels from a blow it had no room to take. */
    public double dazed;
    /** Energy after the last step (below -1: not known), what the bent surface could hold, and what it does hold. */
    double had = -9, bent, lent;

    // ---- What happened ----
    public boolean out, down, onFoot;
    public double scraped, downFor, age;
    public int id;
    /** The last real blow it took: when (in its own age), from whom, how hard, and whether the edge was close behind it. */
    public double struckAt = -9, struckHard; public int struckBy = -1; public boolean struckOpen;
    /** Whether that blow was a strike: whoever dealt it had thrown itself forward just before. */
    public boolean struckByLeap;
    /** Strikes of this top that landed on another one, and those with the edge open behind it; each leap counts once. */
    public int landed, golden;
    /** Leaps that touched another top at all. */
    public int met; private double metAt = -9, landedAt = -9, goldenAt = -9;
    void meets() { if (age - leaptAt < 0.5 && metAt != leaptAt) { metAt = leaptAt; met++; } }
    void lands(boolean open) { if (landedAt != leaptAt) { landedAt = leaptAt; landed++; } if (open && goldenAt != leaptAt) { goldenAt = leaptAt; golden++; } }
    /** When it last threw itself forward, in its own age. */
    public double leaptAt = -9;
    /** When it went over the rim or fell down, in its own age. */
    public double goneAt = -9;

    public static final double FULL = 300;

    public Top build() {
        low = edge + (tall - edge) * 0.10;
        i3 = 0.56 * mass * radius * radius;
        i1 = 0.62 * i3 + mass * tall * tall / 16;
        return this;
    }

    public double spin() { return (l[0] * a[0] + l[1] * a[1] + l[2] * a[2]) / i3; }

    /** 1 for a fresh throw, 0 when it falls over. */
    public double life() {
        double s = Math.abs(spin());
        return down || out ? 0 : Math.max(0, Math.min(1, (s - 45) / (FULL - 45)));
    }

    public double lean() { return Math.acos(Math.max(-1, Math.min(1, a[2]))); }

    public void place(double x, double y, double z, double vx, double vy, double spin) {
        p[0] = x; p[1] = y; p[2] = z + low;
        v[0] = vx; v[1] = vy; v[2] = 0;
        a[0] = 0; a[1] = 0; a[2] = 1;
        l[0] = 0; l[1] = 0; l[2] = i3 * spin * hand;
        steer = thrust = out = down = false;
        had = -9; lent = 0; struckAt = leaptAt = goneAt = -9; struckBy = -1; struckHard = 0; struckOpen = struckByLeap = false; metAt = landedAt = goldenAt = -9; push = tired = dazed = strain = scraped = downFor = age = 0;
    }
}
