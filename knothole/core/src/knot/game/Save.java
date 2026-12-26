package knot.game;

/** Everything that is remembered between visits, stored as "name=value" lines. */
public final class Save {
    public final boolean[] won = new boolean[Rival.MATCHES];
    /** Fewest strokes on each hole when playing alone; 0 is not yet. */
    public final int[] best = new int[48];
    public final int[] wear = new int[3];
    public boolean sound = true, music = true, buzz = true;
    public int level = 1, shots, puffs, match = -1, hole, mine, theirs, tries;
    /** Winner of each hole so far in the unfinished match: 0 open, 1 you, 2 them, 3 shared. */
    public final int[] marks = new int[4];
    public boolean ended;

    public boolean open(int world) {
        if (world == 0) return true;
        int n = 0;
        for (int i = 0; i < 4; i++) if (won[(world - 1) * 4 + i]) n++;
        return n >= 2;
    }

    public boolean has(int kind, int i) {
        if (i == 0) return true;
        for (int m = 0; m < Rival.MATCHES; m++) if (won[m] && Gear.prize(m) == kind * 100 + i) return true;
        return false;
    }
    /** The match that gives a piece. */
    public static int from(int kind, int i) {
        for (int m = 0; m < Rival.MATCHES; m++) if (Gear.prize(m) == kind * 100 + i) return m;
        return -1;
    }

    public int next() {
        for (int m = 0; m < Rival.MATCHES; m++) if (!won[m] && open(m / 4)) return m;
        return 31;
    }

    public String write() {
        StringBuilder b = new StringBuilder("v=1\nwon=");
        for (boolean q : won) b.append(q ? '1' : '0');
        return b.append("\nbest=").append(join(best)).append("\nwear=").append(join(wear)).append("\nmarks=").append(join(marks))
            .append("\nset=").append(join(new int[]{sound ? 1 : 0, music ? 1 : 0, buzz ? 1 : 0, level, shots, puffs, match, hole, mine, theirs, tries, ended ? 1 : 0})).append('\n').toString();
    }

    private static String join(int[] a) {
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < a.length; i++) b.append(i == 0 ? "" : ",").append(a[i]);
        return b.toString();
    }

    private static void split(String s, int[] a) {
        String[] q = s.split(",");
        for (int i = 0; i < a.length && i < q.length; i++) a[i] = Integer.parseInt(q[i].trim());
    }

    public void read(String s) {
        if (s == null) return;
        try {
            for (String l : s.split("\n")) {
                int e = l.indexOf('=');
                if (e < 0) continue;
                String k = l.substring(0, e), v = l.substring(e + 1);
                if (k.equals("won")) for (int i = 0; i < won.length && i < v.length(); i++) won[i] = v.charAt(i) == '1';
                else if (k.equals("best")) split(v, best);
                else if (k.equals("wear")) split(v, wear);
                else if (k.equals("marks")) split(v, marks);
                else if (k.equals("set")) {
                    int[] a = {1, 1, 1, 1, 0, 0, -1, 0, 0, 0, 0, 0};
                    split(v, a);
                    sound = a[0] == 1; music = a[1] == 1; buzz = a[2] == 1; level = Math.max(0, Math.min(2, a[3]));
                    shots = a[4]; puffs = a[5]; match = a[6]; hole = a[7]; mine = a[8]; theirs = a[9]; tries = a[10]; ended = a[11] == 1;
                }
            }
        } catch (RuntimeException e) {
            // A damaged line is skipped; what was read before it stays.
            match = -1;
        }
        for (int k = 0; k < 3; k++) if (wear[k] < 0 || wear[k] >= Gear.ALL[k].length || !has(k, wear[k])) wear[k] = 0;
        for (int i = 0; i < 4; i++) if (marks[i] < 0 || marks[i] > 3) marks[i] = 0;
        for (int i = 0; i < best.length; i++) best[i] = Math.max(0, best[i]);
        if (match < 0 || match >= Rival.MATCHES || hole < 0 || hole > 3) match = -1;
    }
}
