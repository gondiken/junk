package farpost.game;

import farpost.Rng;
import farpost.U;

/** A knockout for eight: quarter-final, semi-final, final. The others' results are played out on paper. */
public final class Cup {
    public static final String[] NAMES = {"Coast Cup", "Valley Cup", "Night Cup"};
    public static final String[] LINES = {"Eight friendly faces by the water.", "Through the hills to the old fort.", "Three nights under the lights."};
    /** Where each round is played. */
    static final int[][] AT = {{0, 1, 2}, {2, 3, 4}, {5, 6, 7}};
    private static final int[][] FIELD = {{0, 1, 2, 4, 5, 3, 7}, {8, 9, 12, 14, 11, 16, 19}, {20, 22, 25, 28, 23, 27, 31}};
    static final String[] ROUND = {"Quarter-final", "Semi-final", "Final"};

    public final int id;
    /** Players still in order of the draw; -1 is you. */
    public final int[] draw = new int[8];
    /** Winners of each round: four, two, one. -2 not played. */
    public final int[] semi = {-2, -2, -2, -2}, fin = {-2, -2};
    public int champion = -2, round;
    private final long seed;

    public Cup(int id, long seed) {
        this.id = id; this.seed = seed;
        Rng r = new Rng(seed);
        int[] f = FIELD[id].clone();
        // The strongest three are kept apart from you until later rounds; the rest are shuffled.
        for (int i = 3; i > 0; i--) { int j = r.i(i + 1), t = f[i]; f[i] = f[j]; f[j] = t; }
        draw[0] = -1; draw[1] = f[0]; draw[2] = f[1]; draw[3] = f[4]; draw[4] = f[2]; draw[5] = f[5]; draw[6] = f[3]; draw[7] = f[6];
    }

    public int opponent() { return round == 0 ? draw[1] : round == 1 ? semi[1] : fin[1]; }
    public int place() { return AT[id][Math.min(round, 2)]; }
    public boolean over() { return champion != -2; }

    private static int meet(int a, int b, Rng r) { float p = 0.5f + (Rival.ALL[a].level - Rival.ALL[b].level) * 1.2f; return r.chance(U.clamp(p, 0.15f, 0.85f)) ? a : b; }

    /** Your result; everyone else's round is settled with it. */
    public void played(boolean won) {
        Rng r = new Rng(seed + 31 * (round + 1));
        if (round == 0) { semi[0] = won ? -1 : draw[1]; for (int i = 1; i < 4; i++) semi[i] = meet(draw[i * 2], draw[i * 2 + 1], r); }
        else if (round == 1) { fin[0] = won ? -1 : semi[1]; fin[1] = meet(semi[2], semi[3], r); }
        else champion = won ? -1 : fin[1];
        if (!won) { if (round == 0) { fin[0] = meet(semi[0], semi[1], r); fin[1] = meet(semi[2], semi[3], r); } if (round <= 1) champion = meet(fin[0], fin[1], r); }
        round++;
    }

    public String write() { return id + "," + seed + "," + round; }
    /** Only cups still being played are kept, so every earlier round was won. */
    public static Cup read(String s) {
        try {
            String[] p = s.split(",");
            if (p.length != 3) return null;
            int id = Integer.parseInt(p[0]), n = Integer.parseInt(p[2]);
            if (id < 0 || id >= NAMES.length || n < 0 || n > 2) return null;
            Cup c = new Cup(id, Long.parseLong(p[1]));
            for (int i = 0; i < n; i++) c.played(true);
            return c;
        } catch (NumberFormatException e) { return null; }
    }
}
