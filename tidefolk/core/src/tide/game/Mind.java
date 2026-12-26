package tide.game;

import tide.sim.Battle;
import tide.sim.Board;
import tide.sim.Kind;

/**
 * How a computer opponent chooses. It sees exactly what the player sees and uses the same creatures with the same
 * numbers; a stronger one only thinks further. The same situation always gives the same choice.
 *
 * 0 goes by habit. 1 plans against the player's crew as it was when the round began. 2 answers what is there now.
 * 3 also looks for better places. 4 also expects the player's next pick. 5 also rearranges at the end.
 */
public final class Mind {
    public static final int LEVELS = 6;

    private Mind() {}

    /** Returns {card, slot} for a side. Habit lists the cards this opponent is fond of, dearest first. */
    public static int[] choose(Match m, int side, int level, int[] habit) {
        int[] line = m.hand[side];
        Board me = m.board[side], foe = m.board[1 - side];
        int n = line.length;
        if (level == 0) {
            for (int k : habit)
                for (int i = 0; i < n; i++)
                    if (line[i] == k && !m.played[side][i]) {
                        int s = me.usual(k);
                        if (s >= 0) return new int[]{i, s};
                    }
        }
        if (level <= 1 && side == 1) foe = m.before;
        Board[] foes;
        if (foe.groups() == 0) foes = new Board[]{expected(m.hand[1 - side])};
        else if (level >= 4 && m.left[1 - side] > 0) foes = next(m, 1 - side);
        else foes = new Board[]{foe};
        int bc = -1, bs = -1;
        float best = -1e9f;
        int[] slots = new int[Board.SLOTS];
        for (int i = 0; i < n; i++) {
            int k = line[i];
            if (m.played[side][i] || twice(m, side, i)) continue;
            int c = 0, usual = me.usual(k);
            if (usual >= 0) slots[c++] = usual;
            for (int s = 0; s < Board.SLOTS; s++) if (s != usual && me.kind[s] == k && me.canPlace(s, k)) slots[c++] = s;
            if (level >= 3)
                for (int r = 0; r < Board.ROWS; r++)
                    for (int col = 0; col < Board.COLS; col++) {
                        int s = r * Board.COLS + col;
                        if (s != usual && me.kind[s] < 0) slots[c++] = s;
                    }
            for (int j = 0; j < c; j++) {
                Board t = me.copy();
                t.place(slots[j], k);
                float v = 0;
                for (Board f : foes) v += value(t, f, m, side);
                v = v / foes.length - j * 0.002f;
                if (v > best) { best = v; bc = i; bs = slots[j]; }
            }
        }
        if (bc < 0)
            for (int i = 0; i < n; i++)
                for (int s = 0; s < Board.SLOTS; s++) if (!m.played[side][i] && me.canPlace(s, line[i])) return new int[]{i, s};
        return new int[]{bc, bs};
    }

    private static boolean twice(Match m, int side, int i) {
        for (int j = 0; j < i; j++) if (m.hand[side][j] == m.hand[side][i] && !m.played[side][j]) return true;
        return false;
    }

    private static Board expected(int[] line) {
        Board b = new Board();
        for (int i = 0; i < Match.PICKS; i++) b.place(b.usual(line[i]), line[i]);
        return b;
    }

    /** What the other side may have after its next pick. */
    private static Board[] next(Match m, int side) {
        java.util.ArrayList<Board> l = new java.util.ArrayList<Board>();
        for (int i = 0; i < m.hand[side].length; i++) {
            if (m.played[side][i] || twice(m, side, i)) continue;
            Board b = m.board[side].copy();
            int k = m.hand[side][i], s = b.usual(k);
            if (s >= 0) b.place(s, k);
            l.add(b);
        }
        return l.toArray(new Board[0]);
    }

    private static float value(Board mine, Board foe, Match m, int side) {
        Battle b = side == 0 ? new Battle(mine, foe, m.charms[0], m.charms[1]) : new Battle(foe, mine, m.charms[0], m.charms[1]);
        b.finishNow();
        float v = side == 0 ? b.margin() : -b.margin();
        if (b.winner == side) v += 0.3f;
        else if (b.winner == 1 - side) v -= 0.3f;
        // Winning quickly and losing slowly are both better.
        return v + (b.winner == side ? -1 : 1) * 0.004f * b.time;
    }

    /** Lets a side move its creatures around once both are done picking; rounds is how many passes it may take. */
    public static void arrange(Match m, int side, int rounds) {
        Board me = m.board[side], foe = m.board[1 - side];
        float best = value(me, foe, m, side);
        for (int p = 0; p < rounds; p++) {
            int ba = -1, bb = -1;
            for (int a = 0; a < Board.SLOTS; a++) {
                if (me.kind[a] < 0) continue;
                for (int b = 0; b < Board.SLOTS; b += 1) {
                    if (b == a || me.kind[b] >= 0 && (b < a || me.kind[b] == me.kind[a])) continue;
                    if ((a * 7 + b + p) % 3 != 0) continue;
                    Board t = me.copy();
                    t.swap(a, b);
                    float v = value(t, foe, m, side);
                    if (v > best + 0.01f) { best = v; ba = a; bb = b; }
                }
            }
            if (ba < 0) return;
            me.swap(ba, bb);
        }
    }
}
