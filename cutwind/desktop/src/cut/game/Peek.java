package cut.game;

/** Lets checks look inside a match. */
public final class Peek {
    public static int kites(App a) { return a.match().n; }
    public static int state(App a) { return a.match() == null ? -1 : a.match().state; }
    public static boolean lesson(App a) { return a.match() != null && a.match().drill != null; }
    public static int won(App a, int s) { return a.match().won[s]; }
    public static cut.sim.Duel duel(App a) { return a.match().d; }
    /** Forgets wins and losses, so that each game is the same as the first try. */
    public static void fresh(App a, int r) { a.save.done = r; a.save.lost = 0; for (int k = 0; k < 4; k++) a.save.wear(k, 0); a.go(1, r / 5, r); }
    /** Side s cuts the other's lines at once, as often as it needs to; why: a reason to count, or 0. */
    public static void win(App a, int s, int why) {
        Match m = a.match();
        m.won[s] = m.need - 1;
        for (cut.sim.Kite k : m.d.kites) if (k.team != s) { k.strands = 0; k.cut = true; m.strand(k, m.d.kites[s], 5, 10, 0); }
        m.reasons[why]++;
    }
    private Peek() { }
}
