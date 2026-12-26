package sis.game;

import sis.sim.*;

/** The road: six places of six stops, what each asks and what it gives. */
public final class Road {
    /** A match, reaching the ribbon, stacking all that is given, and adding to a pile without waking anyone. */
    public static final int DUEL = 0, BELL = 1, ALL = 2, SAVE = 3, TALL = 4, TWO = 5, LESSON = 6;
    public static final int ANIMAL = 0, COAT = 1, HEAD = 2;
    public static final int PLACES = 6, STOPS = 36;
    /** Players' heads in saved order; the first is yours from the start. */
    public static final String[] HEAD_NAME = {"sun", "tomato", "teapot", "cactus", "pumpkin", "snowman", "volcano", "pear", "onion", "mushroom", "moon", "owl"};
    static final int SUN = 0, TOMATO = 1, TEAPOT = 2, CACTUS = 3, PUMPKIN = 4, SNOWMAN = 5, VOLCANO = 6, PEAR = 7, ONION = 8, MUSHROOM = 9, MOON = 10, OWL = 11;

    public static final class Stop {
        public int index, kind, base, place, prize, prizeId;
        public int[] rivals = {};
        public Brain[] brains = {};
        /** The animals in the bag, or in ALL, BELL and SAVE the ones to stack, in order. */
        public int[] set;
        public float ribbon;
        /** Bells that hang on their own: place and height by turns. Without any, a ribbon runs right across. */
        public float[] bells = {};
        /** How many may fall before it is lost. */
        public int seats = 3;
        /** What already stands there: animal, place, turn. */
        public float[] ready = {};
    }

    private static final int EL = 0, PI = 1, CR = 2, BE = 3, RA = 4, WH = 5, CA = 6, TO = 7, DA = 8, PE = 9, SN = 10, FR = 11, GI = 12, HE = 13, CM = 14, HN = 15, PU = 16, MO = 17;

    private static Stop duel(int base, int prize, int id, int[] set, Object... r) {
        Stop s = new Stop();
        s.kind = DUEL; s.base = base; s.prize = prize; s.prizeId = id; s.set = set;
        int n = r.length / 5;
        s.rivals = new int[n]; s.brains = new Brain[n];
        for (int i = 0; i < n; i++) {
            s.rivals[i] = (Integer) r[i * 5];
            s.brains[i] = new Brain((Integer) r[i * 5 + 1], (Integer) r[i * 5 + 2], (Double) r[i * 5 + 3], (Double) r[i * 5 + 4]);
        }
        return s;
    }
    private static Stop solo(int kind, int base, int prize, int id, double ribbon, int... set) {
        Stop s = new Stop();
        s.kind = kind; s.base = base; s.prize = prize; s.prizeId = id; s.set = set; s.ribbon = (float) ribbon;
        if (kind == ALL || kind == SAVE) s.seats = 2;
        return s;
    }
    private static Stop with(Stop s, double... ready) { s.ready = new float[ready.length]; for (int i = 0; i < ready.length; i++) s.ready[i] = (float) ready[i]; return s; }
    private static Stop bells(Stop s, double... b) { s.bells = new float[b.length]; for (int i = 0; i < b.length; i++) s.bells[i] = (float) b[i]; return s; }
    private static int[] set(int... k) { return k; }

    private static final int ME = Pile.MELON, BO = Pile.BOAT, SW = Pile.SWING, SA = Pile.SAW, SL = Pile.SLED, CS = Pile.CRESCENT;
    private static final int ST = Brain.STEADY, LE = Brain.LEANER, TA = Brain.TALL, HV = Brain.HEAVY, HA = Brain.HASTY;

    private static final Stop[] ALL_STOPS = {
        // Market: plain animals, then the cat and the tortoise.
        duel(ME, ANIMAL, CA, set(EL, PI, CR, BE, RA, WH, CA), PEAR, ST, 1, .36, 1.0),
        duel(ME, COAT, EL, set(EL, PI, CR, BE, WH, CA), TOMATO, HA, 3, .12, .7),
        solo(BELL, ME, ANIMAL, TO, 3.4, EL, WH, BE, PI, CR, CA, RA),
        duel(ME, COAT, PI, set(EL, PI, CR, TO, BE, CA, TO), PEAR, ST, 4, .10, .6),
        solo(ALL, ME, COAT, CA, 0, CR, EL, TO, PI, WH, BE),
        with(duel(ME, HEAD, TOMATO, set(EL, PI, CR, TO, BE, CA, RA, WH), TOMATO, HA, 8, .10, .30), RA, 0, 0),
        // Seaside: a boat, the long dog and the slippery penguin.
        duel(BO, ANIMAL, DA, set(EL, PI, CR, DA, BE, CA, DA), ONION, ST, 8, .09, .30),
        with(duel(BO, COAT, BE, set(DA, PI, CR, TO, BE, WH), TEAPOT, LE, 10, .09, .27), RA, 0, 0, CA, -1, 0),
        bells(solo(BELL, BO, ANIMAL, PE, 0, WH, CR, EL, DA, BE, PI, CA, RA), -1.4, 3.1),
        with(duel(BO, COAT, CR, set(PE, EL, PI, DA, BE, PE, CR), ONION, LE, 16, .07, .18), PE, .1, 0, BE, 1.1, 0),
        with(solo(SAVE, BO, COAT, TO, 0, PE, BE, PI, CR, CA), EL, -1.0, 0, DA, .75, 0),
        with(duel(BO, HEAD, TEAPOT, set(PE, EL, PI, DA, BE, TO, CR, CA), TEAPOT, LE, 13, .08, .25), PE, -.1, 0, PI, 1.2, 0),
        // Orchard: a swing, the snail that sticks and the frog that hops.
        with(duel(SW, ANIMAL, SN, set(SN, EL, PI, CR, BE, DA, SN), MUSHROOM, LE, 12, .08, .24), CA, 0, 0, BE, 1.3, 0),
        with(duel(SW, COAT, DA, set(SN, PE, PI, TO, WH, CA, CR), CACTUS, LE, 13, .08, .23), PE, .1, 0, TO, -1.2, 0),
        solo(ALL, SW, ANIMAL, FR, 0, PI, SN, RA, FR, EL, PE, CA, DA),
        with(duel(SW, COAT, WH, set(FR, SN, EL, PI, CR, FR, DA), MUSHROOM, LE, 17, .07, .22), FR, 0, 0, PI, 1.2, 0),
        bells(solo(BELL, SW, COAT, SN, 0, FR, EL, CR, SN, BE, PI, DA, CA, SN), 1.5, 3.5),
        with(duel(SW, HEAD, CACTUS, set(FR, SN, PE, EL, BE, TO, CR, CA), CACTUS, LE, 16, .07, .20), SN, 0, 0, RA, -1.2, 0),
        // Fairground: a seesaw, the giraffe and the hedgehog.
        duel(SA, ANIMAL, GI, set(GI, EL, PI, CR, BE, DA, SN), PUMPKIN, HV, 13, .08, .23),
        with(duel(SA, COAT, RA, set(GI, FR, CR, WH, CA, TO, PI), ONION, LE, 12, .08, .24), GI, 0, 0),
        bells(solo(BELL, SA, ANIMAL, HE, 0, WH, CR, GI, EL, BE, SN, DA, PI, CA), -1.6, 3.0, 1.6, 2.6),
        duel(SA, COAT, PE, set(HE, EL, PI, CR, SN, BE, HE, DA), PUMPKIN, HV, 14, .075, .20),
        with(solo(SAVE, SA, COAT, FR, 0, HE, GI, PI, CR, SN, FR), HE, 0, 0, BE, -1.0, 0, DA, 1.1, 0),
        with(duel(SA, HEAD, PUMPKIN, set(HE, GI, EL, FR, CR, PE, BE, TO), PUMPKIN, LE, 22, .055, .14, TOMATO, LE, 21, .06, .12), HE, 0, 0, FR, -1.2, 0),
        // Snow: a sled with little grip, the camel and the hen.
        with(duel(SL, ANIMAL, CM, set(CM, PE, EL, PI, CR, SN, CM), SNOWMAN, LE, 20, .065, .17), PE, .1, 0, SN, -1.2, 0),
        with(duel(SL, COAT, GI, set(CM, GI, HE, WH, DA, BE, CA), TEAPOT, TA, 17, .07, .18), RA, 0, 0, BE, 1.2, 0),
        with(solo(SAVE, SL, ANIMAL, HN, 0, CR, PE, CM, DA, EL, BE), RA, .1, 0, SN, -1.3, 0),
        duel(SL, COAT, HE, set(HN, CM, EL, PI, CR, HN, TO, SN), SNOWMAN, ST, 18, .065, .16),
        bells(solo(BELL, SL, COAT, CM, 0, HN, WH, CR, CM, EL, SN, DA, GI, BE, PI), -1.5, 3.1, 1.3, 3.1),
        duel(SL, HEAD, SNOWMAN, set(HN, CM, PE, FR, HE, CR, EL, CA), SNOWMAN, ST, 21, .06, .14),
        // Night carnival: a crescent moon, the round puffer, the monkey, and three at the table.
        duel(CS, ANIMAL, PU, set(PU, EL, PI, CR, BE, SN, PU), MOON, LE, 20, .06, .14),
        with(duel(CS, COAT, HN, set(PU, GI, HN, WH, DA, CA, FR), CACTUS, LE, 21, .05, .11, MUSHROOM, LE, 18, .05, .12), PU, 0, 0),
        bells(solo(BELL, CS, ANIMAL, MO, 0, PU, EL, CR, PU, SN, BE, DA, CM, GI, PI), -1.5, 3.0, 1.4, 3.6),
        duel(CS, COAT, PU, set(MO, PU, CR, HE, EL, MO, HN, TO), MOON, LE, 22, .06, .12),
        solo(ALL, CS, COAT, MO, 0, PU, HE, MO, WH, PE, GI, FR, CM, CR),
        duel(CS, HEAD, VOLCANO, set(MO, PU, GI, HE, CM, FR, PE, HN, EL, CR), VOLCANO, ST, 32, .04, .06, MOON, LE, 28, .045, .10)
    };

    static { for (int i = 0; i < STOPS; i++) { ALL_STOPS[i].index = i; ALL_STOPS[i].place = i / 6; } ALL_STOPS[14].seats = ALL_STOPS[34].seats = ALL_STOPS[10].seats = ALL_STOPS[22].seats = ALL_STOPS[26].seats = 1; }

    public static Stop stop(int i) { return ALL_STOPS[i]; }

    /** As high as you can, on the base of a place, with the animals you have. */
    public static Stop tall(int place, int[] owned) { Stop s = solo(TALL, ALL_STOPS[place * 6].base, -1, 0, 0, owned); s.place = place; s.index = -1; return s; }
    /** A lesson with the coach, before the backdrop of a place. */
    static Stop lesson(int kind, int place) {
        java.util.TreeSet<Integer> k = new java.util.TreeSet<Integer>(), b = new java.util.TreeSet<Integer>();
        for (Drill.Pose p : Drill.POSE[kind]) { for (int t : p.tray) if (t >= 0) k.add(t); for (int i = 0; i < p.ready.length; i += 3) k.add((int) p.ready[i]); b.add(p.base); }
        int[] set = new int[k.size()]; int n = 0; for (int q : k) set[n++] = q;
        Stop s = solo(LESSON, Drill.POSE[kind][0].base, -1, 0, 0, set); s.place = place; s.index = -1; s.rivals = new int[]{OWL}; s.brains = new Brain[]{new Brain(ST, 1, 0, 1)}; return s;
    }
    public static Stop two(int place, int[] owned) { Stop s = solo(TWO, ALL_STOPS[place * 6].base, -1, 0, 0, owned); s.place = place; s.index = -1; return s; }
}
