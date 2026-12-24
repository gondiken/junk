package wick.game;

/** Progress, kept as a few lines of text. */
public final class Save {
    public static final int LANDS = 36;
    /** For each valley: 0 not yet, 1 done, 2 done with every animal home. */
    public final int[] done = new int[LANDS];
    public final int[] worn = new int[Gear.KINDS];
    public boolean sound = true, music = true, shake = true;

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
        b.append('\n').append(sound ? 1 : 0).append(' ').append(music ? 1 : 0).append(' ').append(shake ? 1 : 0).append('\n');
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
        } catch (RuntimeException e) {
            // A damaged save keeps what could be read.
        }
    }
}
