package nail.sim;

/** What captains learn: after some battles each may take one of two things, three times. Saved by number: only add at the end. */
public final class Perks {
    /** Battles that a captain has to come along to for each rank. */
    public static final int[] AFTER = {1, 4, 8};
    /** For each captain and rank: 0 nothing yet, 1 or 2 what was chosen. */
    public final int[][] has = new int[Who.COUNT][3];
    /** Won back from rust once: holds a fifth more. */
    public final boolean[] back = new boolean[Who.COUNT];
    public static final String[][] SECOND = {{"Tougher tacks", "Cheaper tacks"}, {"Longer lock", "Locked chains bite"}, {"Wider pull", "Pull harder"}, {"Longer dart", "Wider dart"}, {"Louder ring", "Longer ring"}, {"Bigger stomp", "Longer jump"}, {"Wider snip", "Deeper snip"}, {"Shut for longer", "Shut and sting"}};
    public static final String[] FIRST = {"More filings", "Faster"}, THIRD = {"Longer reach", "Stronger chains"};
    public static final String[][] SECOND_MORE = {{"They stand three times as long", "7 filings instead of 12, up to 6"}, {"10 seconds instead of 6", "They wear rust down twice as fast"}, {"Draws from a third further", "What is pulled is dizzy for longer"}, {"Half as far again", "Hits twice as wide"}, {"Reaches a third further", "Rust is dizzy twice as long"}, {"Hits half as wide again", "Half as far again"}, {"Cuts chains further away", "Also hurts what is around"}, {"10 seconds instead of 6", "Filings hit twice as hard while shut"}};
    public static final String[] FIRST_MORE = {"Holds a quarter more", "Moves a fifth faster"}, THIRD_MORE = {"Chains reach a quarter further", "Chains take half the harm"};
    public static String name(int who, int rank, int which) { return (rank == 0 ? FIRST : rank == 1 ? SECOND[who] : THIRD)[which - 1]; }
    public static String more(int who, int rank, int which) { return (rank == 0 ? FIRST_MORE : rank == 1 ? SECOND_MORE[who] : THIRD_MORE)[which - 1]; }
    public static int rank(int battles) { int r = 0; while (r < 3 && battles >= AFTER[r]) r++; return r; }
    public boolean is(Pole p, int rank, int which) { return p.captain() && p.side == 0 && has[p.who][rank] == which; }
}
