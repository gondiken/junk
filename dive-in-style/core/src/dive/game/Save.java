package dive.game;

/** Progress, kept as a few lines of text. */
public final class Save {
    /** For each dive: 0 not yet, 1 won. */
    public final int[] done = new int[Level.COUNT];
    /** Lost in a row, for each dive: the next try is a little easier. */
    public final int[] lost = new int[Level.COUNT];
    public final int[] worn = new int[Gear.KINDS];
    public final Track[] best = new Track[Level.PLACES];
    public boolean sound = true, music = true;

    public Save() { for (int i = 0; i < best.length; i++) best[i] = new Track(); }

    public boolean owns(int kind, int item) {
        int l = Gear.level(kind, item);
        return item == 0 || l >= 0 && done[l] > 0;
    }

    public int next() {
        for (int i = 0; i < done.length; i++) if (done[i] == 0) return i;
        return done.length;
    }

    /** One dive may be left for later. */
    public boolean open(int i) { return done[i] > 0 || i <= next() + (next() > 1 ? 1 : 0); }

    public String write() {
        StringBuilder b = new StringBuilder("dive 1\n");
        row(b, done);
        row(b, lost);
        row(b, worn);
        b.append(sound ? 1 : 0).append(' ').append(music ? 1 : 0).append('\n');
        for (Track t : best) b.append(t.write()).append('\n');
        return b.toString();
    }

    private static void row(StringBuilder b, int[] v) {
        for (int i : v) b.append(i).append(' ');
        b.append('\n');
    }

    private static void fill(int[] o, String line, int most) {
        String[] p = line.trim().split(" ");
        for (int i = 0; i < o.length && i < p.length; i++) o[i] = Math.max(0, Math.min(most, Integer.parseInt(p[i])));
    }

    public void read(String text) {
        if (text == null) return;
        try {
            String[] l = text.split("\n");
            fill(done, l[1], 1);
            fill(lost, l[2], 99);
            fill(worn, l[3], 99);
            for (int i = 0; i < worn.length; i++) if (worn[i] >= Gear.COUNT[i] || !owns(i, worn[i])) worn[i] = 0;
            sound = l[4].charAt(0) == '1';
            music = l[4].charAt(2) == '1';
            for (int i = 0; i < best.length && 5 + i < l.length; i++) best[i].read(l[5 + i]);
        } catch (RuntimeException e) {
            // A damaged save keeps what could be read.
        }
    }
}
