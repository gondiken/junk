package gilt.sim;

/** A match in progress: throws, falls, and who won them. Top 0 is the player's. */
public final class Bout {
    public static final int READY = 0, RUN = 1, OVER = 2;
    public final Match match; public final Design mine; public final Design[] design; public final World world; public Brain[] brain;
    public int state = READY, won, lost;
    /** Set when a fall is decided. */
    public boolean lastWon, decided;
    /** Seconds in this state. */
    public double time;
    /** Makes rivals easier after losses. */
    public double ease;
    private long seed;
    /** The long bowl: a new rival comes for each one that falls. */
    public final boolean chain; public int beaten; private double next = -1;
    /** Counts up whenever a rival has come in. */
    public int arrivals;

    public Bout(Match m, Design mine, long seed, double ease) {
        chain = m == Match.LONG; match = m; this.mine = mine; this.seed = seed; this.ease = ease;
        int n = m.tops.length + 1; design = new Design[n]; Top[] t = new Top[n]; design[0] = mine; t[0] = mine.top();
        for (int i = 1; i < n; i++) { design[i] = Design.ALL[m.tops[i - 1]]; t[i] = design[i].top(); }
        world = new World(m.dish, t);
        ready();
    }

    /** Where a rival stands before its throw: on the far rim. */
    public static double angle(int i, int n) { return Math.PI / 2 + (i - (n - 1) / 2.0) * 0.75; }

    public void ready() {
        state = READY; time = 0; int n = match.tops.length; brain = new Brain[n + 1];
        Dish d = world.dish;
        for (int i = 0; i <= n; i++) {
            double a = i == 0 ? -Math.PI / 2 : angle(i - 1, n), r = d.rim(a) + (i == 0 ? 0.030 : 0.066); Top t = world.tops[i];
            t.place(Math.cos(a) * r, Math.sin(a) * r, Dish.TABLE + 0.03, 0, 0, 0);
            if (i > 0) brain[i] = new Brain(match.style[i - 1], Math.max(0, match.skill[i - 1] - 0.25 * ease), seed * 31 + i + (won + lost) * 7);
            if (i > 0 && match.id > 2) brain[i].thrift = 0.9;
        }
    }

    /** Throws all the tops at once. The direction is a unit vector, power 0 to 1. */
    public void launch(double dx, double dy, double power) {
        Dish d = world.dish; java.util.Random r = new java.util.Random(seed * 17 + won * 5 + lost);
        state = RUN; time = 0; decided = false; next = -1; felled = 0;
        for (int i = 0; i < world.tops.length; i++) {
            double a = i == 0 ? -Math.PI / 2 : angle(i - 1, world.tops.length - 1), q = d.rim(a) * 0.74, x = Math.cos(a) * q, y = Math.sin(a) * q, vx, vy, spin;
            if (i == 0) { double k = Math.hypot(dx, dy) + 1e-9, v = 0.25 + 0.55 * power; vx = dx / k * v; vy = dy / k * v; spin = Top.FULL * (0.90 + 0.10 * power); }
            else { double b = a + Math.PI + (r.nextDouble() - 0.5) * 1.3, v = 0.25 + 0.35 * r.nextDouble(); vx = Math.cos(b) * v; vy = Math.sin(b) * v; spin = Top.FULL * match.spin[i - 1] * (1 - 0.7 * ease); }
            world.tops[i].place(x, y, d.height(x, y) + 0.012, vx, vy, spin);
        }
    }

    /** Starts a stretch of practice from where the tops have been put. */
    public void practise(Brain... b) { state = RUN; time = 0; decided = false; next = -1; felled = 0; brain = b; won = lost = 0; }

    public void run(double dt) {
        time += dt;
        if (state == READY) return;
        if (state == RUN) for (int i = 1; i < brain.length; i++) brain[i].run(world, i, dt);
        world.run(dt);
        if (state == RUN) {
            if (chain && !gone(0) && gone(1)) {
                if (next < 0) { next = 1.1; beaten++; relief(70); }
                else if ((next -= dt) <= 0) { next = -1; rival(); }
                return;
            }
            // With more than one rival, each that falls gives some of its spin to the player.
            int fell = 0; for (int i = 1; i < world.tops.length; i++) if (gone(i)) fell++;
            if (fell > felled && fell < world.tops.length - 1 && !gone(0)) relief(110); felled = fell;
            boolean me = gone(0), all = true; for (int i = 1; i < world.tops.length; i++) all &= gone(i);
            if (chain) all = false;
            if (me || all) { lastWon = all; decided = true; if (all) won++; else lost++; state = OVER; time = 0; for (Top t : world.tops) t.steer = false; }
        }
    }
    private int felled;
    /** Counts up whenever the player's top has gained spin from a fallen rival. */
    public int gains;
    private void relief(double more) { gains++; Top t = world.tops[0]; double s = t.spin(), k = Math.min(Top.FULL, Math.abs(s) + more) / Math.max(1, Math.abs(s)); for (int i = 0; i < 3; i++) t.l[i] *= k; }
    private void rival() {
        arrivals++;
        java.util.Random r = new java.util.Random(seed * 101 + beaten); int k = 1 + Math.min(28, beaten + r.nextInt(6)); if (k == mine.id) k = k % 28 + 1;
        design[1] = Design.ALL[k]; Top t = design[1].top(); t.id = 1; world.tops[1] = t;
        brain[1] = new Brain(1 + r.nextInt(4), Math.min(0.9, 0.05 + beaten * 0.045), seed + beaten);
        double q = world.dish.rim(Math.PI / 2) * 0.72; t.place(0, q, world.dish.height(0, q) + 0.012, (r.nextDouble() - .5) * .3, -0.35, Top.FULL * Math.min(1, 0.55 + 0.03 * beaten));
    }
    public boolean gone(int i) { return world.tops[i].out || world.tops[i].down; }
    public boolean finished() { return won >= match.falls || lost >= match.falls; }
}
