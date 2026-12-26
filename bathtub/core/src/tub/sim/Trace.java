package tub.sim;

/** One thing left behind, as a number: room * 64 + what. What is a clue 0..8, a put-out lantern 9, or a footprint. */
public final class Trace {
    private Trace() {}
    public static final int SMOKE = 9;
    public static int clue(int room, int clue) { return room * 64 + clue; }
    /** Prints: which shoe, soot or water, strong or faint, and whether they go right. */
    public static int print(int room, int shoe, boolean soot, boolean faint) { return room * 64 + 16 + shoe * 4 + (soot ? 2 : 0) + (faint ? 1 : 0); }
    public static int room(int t) { return t / 64; }
    public static int what(int t) { return t % 64; }
    public static boolean isPrint(int t) { return t % 64 >= 16; }
    public static int shoe(int t) { return (t % 64 - 16) / 4; }
    public static boolean soot(int t) { return (t % 64 - 16 & 2) != 0; }
    public static boolean faint(int t) { return (t % 64 - 16 & 1) != 0; }

    /** Reads what tools/nights.py writes: 31W, 60smallsoot2, 41bare. */
    public static int read(String s) {
        int room = (s.charAt(0) - '0') * 3 + s.charAt(1) - '0'; String k = s.substring(2);
        if (k.equals("smoke")) return clue(room, SMOKE);
        if (k.length() == 1) return clue(room, House.LETTERS.indexOf(k));
        if (k.equals("bare")) return print(room, Who.BARE, false, false);
        for (int i = 0; i < 4; i++) if (k.startsWith(Who.SHOE[i])) return print(room, i, k.contains("soot"), k.endsWith("1"));
        throw new IllegalArgumentException(s);
    }
}
