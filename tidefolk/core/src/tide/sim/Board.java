package tide.sim;

/** One side of the beach: five columns and three rows of places. Row 0 is the front. */
public final class Board {
    public static final int COLS = 5, ROWS = 3, SLOTS = COLS * ROWS, MAX_RANK = 3;
    public static final float COL_GAP = 2.05f, ROW_GAP = 1.9f, FRONT_Z = 1.75f;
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
        return (slot % COLS - 2) * COL_GAP;
    }

    /** Distance from the middle line. */
    public static float z(int slot) {
        return FRONT_Z + slot / COLS * ROW_GAP;
    }

    private static final int[] FROM_MIDDLE = {2, 1, 3, 0, 4};

    /** The place a card goes when the player does not choose one: its usual row, as near the middle as possible. */
    public int usual(int k) {
        int home = Kind.ALL[k].home;
        int[] rows = home == 0 ? new int[]{0, 1, 2} : home == 1 ? new int[]{1, 2, 0} : new int[]{2, 1, 0};
        for (int r : rows)
            for (int c : FROM_MIDDLE)
                if (kind[r * COLS + c] < 0) return r * COLS + c;
        for (int s = 0; s < SLOTS; s++) if (canPlace(s, k)) return s;
        return -1;
    }
}
