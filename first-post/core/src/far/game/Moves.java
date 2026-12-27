package far.game;

import far.sim.*;
import java.util.*;

/** The moves that come with the game, and small top-down drawings of finished ones for the stamps. */
public final class Moves {
    /** Story moves: [island * 10 + number][part]. */
    /** Ten moves on every island. */
    public static final int ALL = far.gfx.Island.N * 10;
    public final Move[][] story = new Move[ALL][];
    /** Extra moves for Open water, by tier. */
    public final List<Move>[] extra;
    private final Map<String, float[][]> drawn = new HashMap<String, float[][]>();

    @SuppressWarnings("unchecked")
    public Moves(byte[] file) {
        extra = new List[3];
        for (int i = 0; i < 3; i++) extra[i] = new ArrayList<Move>();
        String s;
        try { s = new String(file, "UTF-8"); } catch (java.io.UnsupportedEncodingException e) { throw new RuntimeException(e); }
        for (String line : s.split("\n")) {
            if (line.trim().isEmpty()) continue;
            int bar = line.indexOf('|');
            String[] h = line.substring(0, bar).split(" ");
            Move m = new Move(line.substring(bar + 1));
            if (h[0].equals("E")) { extra[Integer.parseInt(h[1])].add(m); continue; }
            int id = Integer.parseInt(h[1]) * 10 + Integer.parseInt(h[2]), part = Integer.parseInt(h[3]);
            Move[] old = story[id];
            story[id] = new Move[part + 1];
            if (old != null) System.arraycopy(old, 0, story[id], 0, old.length);
            story[id][part] = m;
        }
    }

    /** Plays touches from the start of a move without drawing anything. */
    public static Field play(Move m, Kick[] k, Boots b) {
        Field f = m.ready.copy();
        f.boots = b;
        for (Kick q : k) {
            f.strike(new Kick(q.tx, q.ty, q.tz, q.bend, q.lift, q.shot));
            while (!f.tick()) { }
            if (f.result != Field.RECEIVED) break;
        }
        return f;
    }

    /** The lines of the last part of a finished move: one x, z list for each touch. */
    float[][] drawing(int level, String touches, Boots b) {
        String key = level + touches;
        float[][] d = drawn.get(key);
        if (d != null) return d;
        String[] parts = touches.split("/");
        int p = Math.min(parts.length, story[level].length) - 1;
        Kick[] k = Move.kicks(parts[p]);
        Field f = story[level][p].ready.copy();
        f.boots = b;
        d = new float[k.length][];
        for (int i = 0; i < k.length; i++) {
            f.strike(k[i]);
            while (f.wind > 0) f.tick();
            int n = Math.min(12, Math.max(2, f.when / 4));
            d[i] = new float[n * 2];
            for (int j = 0; j < n; j++) { int t = Math.min(f.flight.n - 1, f.when * j / (n - 1)); d[i][j * 2] = f.flight.x[t]; d[i][j * 2 + 1] = f.flight.z[t]; }
            while (!f.tick()) { }
        }
        drawn.put(key, d);
        return d;
    }
}
