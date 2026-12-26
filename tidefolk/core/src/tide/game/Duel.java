package tide.game;

import tide.sim.Battle;
import tide.sim.Board;
import tide.sim.Kind;

/** Who beats whom when two creatures meet alone, each in its usual place. Always fought out by the real rules. */
public final class Duel {
    /** From this much health left over on, one is said to beat the other. */
    public static final float CLEAR = 0.25f;
    private static final int[] NONE = {};
    private static final int S = Board.MAX_RANK;
    private static final float[] KNOWN = new float[Kind.COUNT * S * Kind.COUNT * S];

    static { java.util.Arrays.fill(KNOWN, Float.NaN); }

    private Duel() {}

    private static Board alone(int k, int rank) {
        Board b = new Board();
        return b.put(b.usual(k), k, rank);
    }

    /** From -1, a clear loss for a, to 1. */
    public static float margin(int a, int ra, int b, int rb) {
        int i = ((a * S + ra - 1) * Kind.COUNT + b) * S + rb - 1;
        float v = KNOWN[i];
        if (v != v) KNOWN[i] = v = new Battle(alone(a, ra), alone(b, rb), NONE, NONE).finishNow().margin();
        return v;
    }

    /** 1 when a beats b, -1 when b beats a, 0 when it is close. */
    public static int verdict(int a, int ra, int b, int rb) {
        float v = margin(a, ra, b, rb);
        return v > CLEAR ? 1 : v < -CLEAR ? -1 : 0;
    }

    /** How a creature does against a whole hand, on average. */
    public static int against(int a, int[] hand, int n) {
        float v = 0;
        for (int i = 0; i < n; i++) v += margin(a, 1, hand[i], 1) / n;
        return v > 0.15f ? 1 : v < -0.15f ? -1 : 0;
    }

    /** Those a creature beats (way 1), or loses to (way -1), the clearest first. */
    public static int[] list(int a, int way, int most) {
        int[] l = new int[Kind.COUNT];
        int n = 0;
        for (int b = 0; b < Kind.COUNT; b++) {
            if (b == a || b == Kind.DRIFTWOOD || b == Kind.KELP || way * margin(a, 1, b, 1) <= CLEAR) continue;
            int i = n++;
            while (i > 0 && way * margin(a, 1, l[i - 1], 1) < way * margin(a, 1, b, 1)) { l[i] = l[i - 1]; i--; }
            l[i] = b;
        }
        return java.util.Arrays.copyOf(l, Math.min(n, most));
    }

    /** Works everything out ahead, beside the game, so that no screen has to wait for it. */
    static void prepare() {
        Thread t = new Thread(new Runnable() {
            @Override
            public void run() {
                for (int a = 0; a < Kind.COUNT; a++) for (int b = 0; b < Kind.COUNT; b++) margin(a, 1, b, 1);
            }
        }, "duels");
        t.setDaemon(true);
        t.setPriority(Thread.MIN_PRIORITY);
        t.start();
    }
}
