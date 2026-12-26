package tide.sim;

/** One side of the beach: four columns and two rows of places. Row 0 is the front. */
public final class Board {
    public static final int COLS = 4, ROWS = 2, SLOTS = COLS * ROWS, MAX_RANK = 3;
    public static final float COL_GAP = 2.4f, ROW_GAP = 2.7f, FRONT_Z = 1.9f;
    public final int[] kind = new int[SLOTS], rank = new int[SLOTS];

    public Board() {
        java.util.Arrays.fill(kind, -1);
    }

    public Board copy() {
        Board b = new Board();
        b.set(this);
        return b;
    }

    public void set(Board o) {
        System.arraycopy(o.kind, 0, kind, 0, SLOTS);
        System.arraycopy(o.rank, 0, rank, 0, SLOTS);
    }

    public Board put(int slot, int k, int r) {
        kind[slot] = k;
        rank[slot] = r;
        return this;
    }

    public boolean canPlace(int slot, int k) {
        return kind[slot] < 0 || kind[slot] == k && rank[slot] < MAX_RANK;
    }

    public void place(int slot, int k) {
        if (kind[slot] == k) rank[slot]++;
        else put(slot, k, 1);
    }

    public void swap(int a, int b) {
        int k = kind[a], r = rank[a];
        put(a, kind[b], rank[b]);
        put(b, k, r);
    }

    public int groups() {
        int n = 0;
        for (int k : kind) if (k >= 0) n++;
        return n;
    }

    public static float x(int slot) {
        return (slot % COLS - (COLS - 1) / 2f) * COL_GAP;
    }

    /** Distance from the middle line. */
    public static float z(int slot) {
        return FRONT_Z + slot / COLS * ROW_GAP;
    }

    private static final int[] FROM_MIDDLE = {1, 2, 0, 3};

    /** The place a card goes when the player does not choose one: its usual row, as near the middle as possible. */
    public int usual(int k) {
        int home = Kind.ALL[k].home == Kind.FRONT ? 0 : 1;
        for (int i = 0; i < ROWS; i++) {
            int r = i == 0 ? home : 1 - home;
            for (int c : FROM_MIDDLE)
                if (kind[r * COLS + c] < 0) return r * COLS + c;
        }
        for (int s = 0; s < SLOTS; s++) if (canPlace(s, k)) return s;
        return -1;
    }

    /** Where a card goes that is only tapped: onto the same creature if there is one that can still grow. */
    public int natural(int k) {
        for (int s = 0; s < SLOTS; s++) if (kind[s] == k && rank[s] < MAX_RANK) return s;
        return usual(k);
    }

    public boolean fits(int k) {
        for (int s = 0; s < SLOTS; s++) if (canPlace(s, k)) return true;
        return false;
    }
}
