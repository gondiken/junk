package gilt.sim;

/** What a top is like: its shape, its foot, and the crown painted on it. Saved by its place in ALL: only add at the end. */
public final class Design {
    public static final int CLASSIC = 0, PLATE = 1, ACORN = 2, DRUM = 3, SAUCER = 4, SNAIL = 5;
    public final int id, shape, teeth, hand;
    /** Millimetres and grams. */
    public final double radius, edge, tall, mass, foot, bite;

    private Design(int id, int shape, double radius, double edge, double tall, double mass, double foot, int teeth, double bite, int hand) {
        this.id = id; this.shape = shape; this.radius = radius; this.edge = edge; this.tall = tall; this.mass = mass; this.foot = foot; this.teeth = teeth; this.bite = bite; this.hand = hand;
    }

    public Top top() {
        Top t = new Top();
        t.radius = radius / 1000; t.edge = edge / 1000; t.tall = tall / 1000; t.mass = mass / 1000; t.foot = foot / 1000; t.bite = bite; t.hand = hand;
        return t.build();
    }

    private static Design d(int id, int shape, double r, double e, double t, double m, double f, int teeth, double bite, int hand) { return new Design(id, shape, r, e, t, m, f, teeth, bite, hand); }

    /** The first is yours from the start; the others are won. Order as in tools/motifs.py. */
    public static final Design[] ALL = {
        // Reeds
        d(0, CLASSIC, 26, 15, 44, 50, 4.0, 0, .20, 1), d(1, SNAIL, 24, 13, 26, 52, 4.5, 0, 0.2, 1), d(2, PLATE, 29, 14, 42, 50, 4.0, 0, 0.15, 1),
        d(3, DRUM, 24, 15, 40, 54, 5.0, 0, .22, 1), d(4, SAUCER, 28, 15, 44, 48, 6, 8, 0.34, 1), d(5, ACORN, 27, 16, 48, 62, 4.0, 0, .20, 1),
        // Waves
        d(6, CLASSIC, 26, 14, 40, 52, 7.0, 0, .24, 1), d(7, SAUCER, 29, 15, 42, 53, 4.5, 10, 0.36, -1), d(8, PLATE, 30, 14, 40, 46, 7.5, 0, .16, 1),
        d(9, SNAIL, 25, 13, 27, 60, 5.5, 12, 0.42, 1), d(10, CLASSIC, 28, 15, 44, 55, 7, 6, 0.36, -1), d(11, DRUM, 27, 16, 42, 70, 5.0, 0, .24, 1),
        // Plum
        d(12, ACORN, 24, 15, 46, 64, 4.5, 0, 0.18, 1), d(13, PLATE, 31, 14, 42, 64, 4.5, 0, 0.18, -1), d(14, SAUCER, 27, 15, 43, 56, 8.5, 6, 0.44, 1),
        d(15, CLASSIC, 28, 15, 45, 60, 5.0, 0, .24, 1), d(16, ACORN, 26, 16, 48, 58, 6.0, 0, .20, -1), d(17, DRUM, 29, 16, 44, 74, 4.0, 10, .34, 1),
        // Pine
        d(18, PLATE, 32, 15, 44, 68, 4, 0, 0.18, 1), d(19, SAUCER, 28, 15, 44, 54, 7.5, 8, 0.42, -1), d(20, SNAIL, 28, 14, 29, 80, 4.0, 0, .22, 1),
        d(21, CLASSIC, 27, 15, 44, 68, 8.5, 12, 0.48, 1), d(22, PLATE, 32, 15, 44, 71, 5.5, 9, 0.32, -1), d(23, ACORN, 30, 17, 52, 78, 6.0, 0, .24, 1),
        // Storm
        d(24, DRUM, 28, 16, 42, 76, 7.0, 0, .28, -1), d(25, PLATE, 33, 15, 44, 78, 4.5, 6, 0.32, 1), d(26, SAUCER, 29, 15, 44, 66, 9, 8, 0.52, 1),
        d(27, CLASSIC, 30, 16, 47, 72, 7.5, 5, .44, -1), d(28, SAUCER, 32, 16, 48, 74, 6.0, 12, .42, 1), d(29, ACORN, 32, 17, 54, 88, 7.0, 0, .30, 1),
        // The long bowl's own
        d(30, CLASSIC, 30, 16, 48, 88, 6, 0, 0.28, 1), d(31, PLATE, 33, 16, 46, 92, 7, 0, 0.26, -1),
    };
}
