package wick.game;

/** Progress, kept as a few lines of text. */
public final class Save {
    public static final int LANDS = 36;
    /** For each valley: 0 not yet, 1 done, 2 done with every animal home. */
    public final int[] done = new int[LANDS];
    public final int[] worn = new int[Gear.KINDS];
    public boolean sound = true, music = true, shake = true;

    /** Won in version 1.0, and new since: a bit for each valley. */
    private long fresh;
    private static final int[] CHANGED = {8, 9, 10, 11, 12, 15, 18, 20, 22, 23, 24, 25, 26, 27, 28, 29, 30, 31, 32, 33, 34, 35};

    public boolean fresh(int land) { return (fresh >> land & 1) != 0; }
    public void seen(int land) { fresh &= ~(1L << land); }

    /** The words that need not be shown any more, a bit for each. */
    private int known;

    public boolean knows(int word) { return (known >> word & 1) != 0; }
    public void learn(int word) { known |= 1 << word; }

    public boolean owns(int kind, int item) {
        int v = Gear.valley(kind, item);
        return item == 0 || v >= 0 && done[v] > 0;
    }

    public int next() {
        for (int i = 0; i < LANDS; i++) if (done[i] == 0) return i;
        return LANDS;
    }

    /** One valley may be left for later. */
    public boolean open(int i) { return done[i] > 0 || i <= next() + (next() > 0 ? 1 : 0); }

    public String write() {
        StringBuilder b = new StringBuilder("wick 1\n");
        for (int v : done) b.append(v).append(' ');
        b.append('\n');
        for (int v : worn) b.append(v).append(' ');
        b.append('\n').append(sound ? 1 : 0).append(' ').append(music ? 1 : 0).append(' ').append(shake ? 1 : 0).append(' ').append(known).append(' ').append(fresh).append('\n');
        return b.toString();
    }

    private static int bound(String s, int most) { return Math.max(0, Math.min(most, Integer.parseInt(s))); }

    public void read(String text) {
        if (text == null) return;
        try {
            String[] l = text.split("\n"), a = l[1].trim().split(" "), w = l[2].trim().split(" "), o = l[3].trim().split(" ");
            for (int i = 0; i < LANDS && i < a.length; i++) done[i] = bound(a[i], 2);
            for (int i = 0; i < worn.length && i < w.length; i++) {
                worn[i] = bound(w[i], Gear.COUNT[i] - 1);
                if (!owns(i, worn[i])) worn[i] = 0;
            }
            sound = o[0].equals("1");
            music = o[1].equals("1");
            shake = o[2].equals("1");
            if (o.length > 3) known = Integer.parseInt(o[3]);
            if (o.length > 4) fresh = Long.parseLong(o[4]);
            if (o.length == 3) {
                // From version 1.0: what those valleys had to teach then. How to steer has changed since.
                int[] had = {0, -1, 2, 5, 13, 18, 24, 30};
                for (int i = 0; i < had.length; i++) if (had[i] >= 0 && done[had[i]] > 0) learn(i);
                for (int i : CHANGED) if (done[i] > 0) fresh |= 1L << i;
            }
        } catch (RuntimeException e) {
            // A damaged save keeps what could be read.
        }
    }
}
