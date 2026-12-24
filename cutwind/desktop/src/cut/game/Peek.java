package cut.game;

/** Lets checks look inside a match. */
public final class Peek {
    public static int kites(App a) { return a.match().n; }
    public static int state(App a) { return a.match() == null ? -1 : a.match().state; }
    public static int won(App a, int s) { return a.match().won[s]; }
    public static cut.sim.Duel duel(App a) { return a.match().d; }
    /** Forgets wins and losses, so that each game is the same as the first try. */
    public static void fresh(App a, int r) { a.save.done = r; a.save.lost = 0; for (int k = 0; k < 4; k++) a.save.wear(k, 0); a.go(1, r / 5, r); }
    private Peek() { }
}
