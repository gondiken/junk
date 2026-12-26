package slip.game;

/** What the game remembers, as lines of "name value". */
public final class Save {
    /** Best place in each race, 0 when never finished. */
    public final int[] best = new int[Journey.RACES];
    /** Things worn, by kind. */
    public final int[] worn = {0, 1, 2, 3, 4, 5};
    /** The last race looked at. */
    public int race;
    public int level = 1;
    public boolean sound = true, music = true, buzz = true, begun;
    /** What has been tried once, one bit each: jump, speed, trick, brake. */
    public int knows;
    /** Your best line down each race: how far from the middle every 8 m, as text. */
    public final String[] line = new String[Journey.RACES];
    public final float[] time = new float[Journey.RACES];

    public boolean owns(int g) { return g < 6 || g - 6 < best.length && best[g - 6] == 1; }

    /** A race is open when the one before has been finished among the first three, or won between two. */
    public boolean open(int r) { return r == 0 || best[r] > 0 || passed(r - 1); }
    public boolean passed(int r) { return best[r] > 0 && best[r] <= (Journey.kind(r) == Journey.TWIN ? 1 : 3); }

    public int next() {
        for (int r = 0; r < Journey.RACES; r++) if (best[r] != 1 && open(r)) return r;
        return Journey.RACES - 1;
    }

    public String text() {
        StringBuilder s = new StringBuilder("slipstitch 2\n");
        list(s, "best", best);
        list(s, "worn", worn);
        s.append("race ").append(race).append("\nlevel ").append(level).append("\nsound ").append(sound ? 1 : 0).append("\nmusic ").append(music ? 1 : 0)
            .append("\nbuzz ").append(buzz ? 1 : 0).append("\nbegun ").append(begun ? 1 : 0).append("\nknows ").append(knows).append('\n');
        for (int i = 0; i < line.length; i++) if (line[i] != null) s.append("line").append(i).append(' ').append((int) (time[i] * 1000)).append(' ').append(line[i]).append('\n');
        return s.toString();
    }

    private static void list(StringBuilder s, String n, int[] v) {
        s.append(n);
        for (int i : v) s.append(' ').append(i);
        s.append('\n');
    }

    public static Save read(String t) {
        Save s = new Save();
        if (t == null) return s;
        // Before 1.2 the slopes were others, so the lines sewn on them no longer fit.
        boolean same = !t.startsWith("slipstitch 1\n");
        for (String l : t.split("\n")) {
            String[] q = l.trim().split(" ");
            try {
                if (q[0].equals("best")) for (int i = 1; i < q.length && i <= s.best.length; i++) s.best[i - 1] = Integer.parseInt(q[i]);
                else if (q[0].equals("worn")) for (int i = 1; i < q.length && i <= 6; i++) {
                    int g = Integer.parseInt(q[i]);
                    if (g >= 0 && g < Gear.ALL.length && Gear.ALL[g].kind == i - 1) s.worn[i - 1] = g;
                }
                else if (q[0].equals("race")) s.race = Math.max(0, Math.min(Journey.RACES - 1, Integer.parseInt(q[1])));
                else if (q[0].equals("level")) s.level = Math.max(0, Math.min(2, Integer.parseInt(q[1])));
                else if (q[0].equals("sound")) s.sound = q[1].equals("1");
                else if (q[0].equals("music")) s.music = q[1].equals("1");
                else if (q[0].equals("buzz")) s.buzz = q[1].equals("1");
                else if (q[0].equals("begun")) s.begun = q[1].equals("1");
                else if (q[0].equals("knows")) s.knows = Integer.parseInt(q[1]);
                else if (same && q[0].startsWith("line")) {
                    int i = Integer.parseInt(q[0].substring(4));
                    if (i < s.line.length) { s.time[i] = Integer.parseInt(q[1]) / 1000f; s.line[i] = q[2]; }
                }
            } catch (RuntimeException e) {
                // A damaged line costs only itself.
            }
        }
        for (int i = 0; i < 6; i++) if (!s.owns(s.worn[i])) s.worn[i] = i;
        return s;
    }
}
