package tide.game;

import tide.sim.Battle;
import tide.sim.Board;
import tide.sim.Charm;

/**
 * The rules around the battles. Each side holds a hand of creatures, open to both. The two play a card in turn until
 * each has played two; every card can be played once a round, and all of them come back for the next. Nothing about a
 * match is left to chance.
 */
public final class Match {
    public static final int CREW = 6, PEARLS = 3, MAX_ROUNDS = 7, PICKS = 2;
    public static final int PICK = 0, READY = 1, DONE = 2;

    /** The cards in each hand, and which of them have been played in this round. */
    public final int[][] hand = new int[2][];
    public final boolean[][] played = new boolean[2][];
    public final int[][] charms;
    public final Board[] board = {new Board(), new Board()};
    /** The far side's view of the near side when the round began, used by the simpler opponents. */
    public Board before = new Board();
    public final int[] pearls = new int[2], left = new int[2];
    public int round = 1, turn, phase = PICK, first;
    public int lastWinner = -2;

    /** Each side brings the first cards of its crew, size of them, and one more with the right keepsake. */
    public Match(int[] mine, int[] theirs, int[] myCharms, int[] theirCharms, int size) {
        charms = new int[][]{myCharms, theirCharms};
        for (int s = 0; s < 2; s++) {
            int[] crew = s == 0 ? mine : theirs;
            hand[s] = java.util.Arrays.copyOf(crew, Math.min(crew.length, size(size, charms[s])));
        }
        first = 0;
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
            hand[s] = m.hand[s].clone();
            played[s] = m.played[s].clone();
            board[s] = m.board[s].copy();
            pearls[s] = m.pearls[s];
            left[s] = m.left[s];
        }
        before = m.before.copy();
        round = m.round; turn = m.turn; phase = m.phase; first = m.first; lastWinner = m.lastWinner;
    }

    /** Marks the text form of these rules; matches kept by older versions of the game cannot be carried on. */
    static final String FORM = "2;";

    /** Everything that changes during a match, as text, so that an interrupted one can go on later. */
    public String write() {
        StringBuilder o = new StringBuilder(FORM);
        for (int s = 0; s < 2; s++) {
            o.append(hand[s].length).append(',');
            for (int i = 0; i < hand[s].length; i++) o.append(hand[s][i]).append(',').append(played[s][i] ? 1 : 0).append(',');
            for (int i = 0; i < Board.SLOTS; i++) o.append(board[s].kind[i]).append(',').append(board[s].rank[i]).append(',');
            o.append(pearls[s]).append(',').append(left[s]).append(',');
        }
        for (int i = 0; i < Board.SLOTS; i++) o.append(before.kind[i]).append(',').append(before.rank[i]).append(',');
        return o.append(round).append(',').append(turn).append(',').append(phase).append(',').append(first).append(',').append(lastWinner).toString();
    }

    public void read(String text) {
        if (!text.startsWith(FORM)) throw new IllegalArgumentException("another form");
        String[] t = text.substring(FORM.length()).split(",");
        int p = 0;
        for (int s = 0; s < 2; s++) {
            hand[s] = new int[Integer.parseInt(t[p++])];
            played[s] = new boolean[hand[s].length];
            for (int i = 0; i < hand[s].length; i++) {
                hand[s][i] = Integer.parseInt(t[p++]);
                played[s][i] = t[p++].equals("1");
            }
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

    static int size(int size, int[] charms) {
        return size + (has(charms, Charm.BOTTLE) ? 1 : 0);
    }

    /** Whether both hold the same creatures and keepsakes on the near side, in whatever order. */
    boolean sameCrew(Match m) {
        return same(hand[0], m.hand[0]) && same(charms[0], m.charms[0]);
    }

    private static boolean same(int[] a, int[] b) {
        int[] x = a.clone(), y = b.clone();
        java.util.Arrays.sort(x);
        java.util.Arrays.sort(y);
        return java.util.Arrays.equals(x, y);
    }

    /** Puts the near side's cards in another order, played ones staying played. */
    void order(int[] cards) {
        boolean[] p = new boolean[cards.length];
        for (int i = 0; i < cards.length; i++) for (int j = 0; j < cards.length; j++) if (hand[0][j] == cards[i]) p[i] = played[0][j];
        hand[0] = cards.clone();
        played[0] = p;
    }

    public boolean canPlay(int side, int card) {
        return !played[side][card] && board[side].fits(hand[side][card]);
    }

    private void deal() {
        left[0] = left[1] = PICKS;
        for (int s = 0; s < 2; s++) played[s] = new boolean[hand[s].length];
        boolean a = has(charms[0], Charm.TABLE), b = has(charms[1], Charm.TABLE);
        if (a && !b) first = 1;
        if (b && !a) first = 0;
        turn = first;
        phase = PICK;
        before = board[0].copy();
        pass();
    }

    /** A side whose cards no longer fit anywhere is done for the round. */
    private void pass() {
        for (int s = 0; s < 2; s++) {
            boolean any = false;
            for (int i = 0; i < hand[s].length; i++) any |= canPlay(s, i);
            if (!any) left[s] = 0;
        }
        if (left[turn] == 0) turn = 1 - turn;
        if (left[0] + left[1] == 0) phase = READY;
    }

    public void pick(int side, int card, int slot) {
        board[side].place(slot, hand[side][card]);
        played[side][card] = true;
        left[side]--;
        if (left[1 - side] > 0) turn = 1 - side;
        pass();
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
