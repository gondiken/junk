package tide.game;

import tide.sim.Battle;
import tide.sim.Board;
import tide.sim.Charm;

/**
 * The rules around the battles. Each side has a crew of six cards in a line. The front three are on offer; the one that
 * is picked goes to the back of the line. Both lines are always in view, so nothing about a match is left to chance.
 */
public final class Match {
    public static final int CREW = 6, PEARLS = 3, MAX_ROUNDS = 7;
    public static final int PICK = 0, READY = 1, DONE = 2;

    public final int[][] line = new int[2][];
    public final int[][] charms;
    public final Board[] board = {new Board(), new Board()};
    /** The far side's view of the near side when the round began, used by the simpler opponents. */
    public Board before = new Board();
    public final int[] pearls = new int[2], left = new int[2];
    public int round = 1, turn, phase = PICK, first;
    public int lastWinner = -2;

    public Match(int[] mine, int[] theirs, int[] myCharms, int[] theirCharms) {
        line[0] = mine.clone();
        line[1] = theirs.clone();
        charms = new int[][]{myCharms, theirCharms};
        first = 1;
        deal();
    }

    private Match(Match m) {
        charms = m.charms;
        set(m);
    }

    public Match copy() {
        return new Match(this);
    }

    public void set(Match m) {
        for (int s = 0; s < 2; s++) {
            line[s] = m.line[s].clone();
            board[s] = m.board[s].copy();
            pearls[s] = m.pearls[s];
            left[s] = m.left[s];
        }
        before = m.before.copy();
        round = m.round; turn = m.turn; phase = m.phase; first = m.first; lastWinner = m.lastWinner;
    }

    /** Everything that changes during a match, as text, so that an interrupted one can go on later. */
    public String write() {
        StringBuilder o = new StringBuilder();
        for (int s = 0; s < 2; s++) {
            for (int k : line[s]) o.append(k).append(',');
            for (int i = 0; i < Board.SLOTS; i++) o.append(board[s].kind[i]).append(',').append(board[s].rank[i]).append(',');
            o.append(pearls[s]).append(',').append(left[s]).append(',');
        }
        for (int i = 0; i < Board.SLOTS; i++) o.append(before.kind[i]).append(',').append(before.rank[i]).append(',');
        return o.append(round).append(',').append(turn).append(',').append(phase).append(',').append(first).append(',').append(lastWinner).toString();
    }

    public void read(String text) {
        String[] t = text.split(",");
        int p = 0;
        for (int s = 0; s < 2; s++) {
            for (int i = 0; i < CREW; i++) line[s][i] = Integer.parseInt(t[p++]);
            for (int i = 0; i < Board.SLOTS; i++) board[s].put(i, Integer.parseInt(t[p++]), Integer.parseInt(t[p++]));
            pearls[s] = Integer.parseInt(t[p++]);
            left[s] = Integer.parseInt(t[p++]);
        }
        for (int i = 0; i < Board.SLOTS; i++) before.put(i, Integer.parseInt(t[p++]), Integer.parseInt(t[p++]));
        round = Integer.parseInt(t[p++]);
        turn = Integer.parseInt(t[p++]);
        phase = Integer.parseInt(t[p++]);
        first = Integer.parseInt(t[p++]);
        lastWinner = Integer.parseInt(t[p]);
    }

    private static boolean has(int[] l, int c) {
        for (int x : l) if (x == c) return true;
        return false;
    }

    public int window(int side) {
        return has(charms[side], Charm.BOTTLE) ? 4 : 3;
    }

    private void deal() {
        left[0] = left[1] = round == 1 ? 3 : 2;
        boolean a = has(charms[0], Charm.TABLE), b = has(charms[1], Charm.TABLE);
        if (a && !b) first = 1;
        if (b && !a) first = 0;
        turn = first;
        phase = PICK;
        before = board[0].copy();
    }

    public void pick(int side, int card, int slot) {
        int[] l = line[side];
        int k = l[card];
        board[side].place(slot, k);
        for (int i = card; i < l.length - 1; i++) l[i] = l[i + 1];
        l[l.length - 1] = k;
        left[side]--;
        if (left[1 - side] > 0) turn = 1 - side;
        if (left[0] + left[1] == 0) phase = READY;
    }

    public Battle battle() {
        return new Battle(board[0], board[1], charms[0], charms[1]);
    }

    /** Takes the result of a battle and prepares the next round. Whoever lost picks last, and so sees more. */
    public void finish(int winner) {
        lastWinner = winner;
        if (winner >= 0) {
            pearls[winner]++;
            first = winner;
        }
        if (pearls[0] == PEARLS || pearls[1] == PEARLS || round == MAX_ROUNDS) {
            phase = DONE;
            return;
        }
        round++;
        deal();
    }

    /** Side that won the match, or -1 for a draw. */
    public int winner() {
        return pearls[0] > pearls[1] ? 0 : pearls[1] > pearls[0] ? 1 : -1;
    }
}
