package cut.game;

/** Lets checks look inside a match. */
public final class Peek {
    public static int kites(App a) { return a.match().n; }
    public static int state(App a) { return a.match() == null ? -1 : a.match().state; }
    public static int won(App a, int s) { return a.match().won[s]; }
    public static cut.sim.Duel duel(App a) { return a.match().d; }
    private Peek() { }
}
