package wax.game;

/** What the game remembers, as lines of "name value". */
public final class Save {
    /** Best place in each race, 0 when never finished. */
    public final int[] best = new int[Journey.RACES];
    /** Things worn, by kind. */
    public final int[] worn = {0, 1, 2};
    public int race, ease = 1, pace = 1;
    public boolean sound = true, music = true, buzz = true, begun, told, coach = true;
    /** Which of the turtle's lessons were given and which went well, and the last tip it gave. */
    public final boolean[] given = new boolean[Lessons.COUNT], learnt = new boolean[Lessons.COUNT];
    public int tip = -1;
    public float zoom = 1;

    public boolean owns(int g) { return g < 3 || best[g - 3] == 1; }

    /** A race opens when the one before was finished in the front half of the fleet. */
    public boolean passed(int r) { return best[r] > 0 && best[r] * 2 <= Journey.rivals(r) + 1; }
    public boolean open(int r) { return r == 0 || best[r] > 0 || passed(r - 1); }

    /** The furthest race that is open and not yet won, else the last one open. */
    public int next() {
        int l = 0;
        for (int r = 0; r < Journey.RACES; r++) if (open(r)) l = r;
        return l;
    }

    public String text() {
        StringBuilder s = new StringBuilder("waxwind 1\n");
        list(s, "best", best);
        list(s, "worn", worn);
        s.append("race ").append(race).append("\nease ").append(ease).append("\npace ").append(pace).append("\nsound ").append(sound ? 1 : 0).append("\nmusic ").append(music ? 1 : 0)
            .append("\nbuzz ").append(buzz ? 1 : 0).append("\nbegun ").append(begun ? 1 : 0).append("\ntold ").append(told ? 1 : 0).append("\nzoom ").append(zoom)
            .append("\ncoach ").append(coach ? 1 : 0).append("\ntip ").append(tip).append("\nlessons");
        for (int i = 0; i < given.length; i++) s.append(' ').append(learnt[i] ? 2 : given[i] ? 1 : 0);
        s.append('\n');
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
        for (String l : t.split("\n")) {
            String[] q = l.trim().split(" ");
            try {
                if (q[0].equals("best")) for (int i = 1; i < q.length && i <= s.best.length; i++) s.best[i - 1] = Math.max(0, Math.min(6, Integer.parseInt(q[i])));
                else if (q[0].equals("worn")) for (int i = 1; i < q.length && i <= 3; i++) {
                    int g = Integer.parseInt(q[i]);
                    if (g >= 0 && g < Gear.ALL.length && Gear.ALL[g].kind == i - 1) s.worn[i - 1] = g;
                }
                else if (q[0].equals("race")) s.race = Math.max(0, Math.min(Journey.RACES - 1, Integer.parseInt(q[1])));
                else if (q[0].equals("ease")) s.ease = Math.max(0, Math.min(2, Integer.parseInt(q[1])));
                else if (q[0].equals("pace")) s.pace = Math.max(0, Math.min(2, Integer.parseInt(q[1])));
                else if (q[0].equals("sound")) s.sound = q[1].equals("1");
                else if (q[0].equals("music")) s.music = q[1].equals("1");
                else if (q[0].equals("buzz")) s.buzz = q[1].equals("1");
                else if (q[0].equals("begun")) s.begun = q[1].equals("1");
                else if (q[0].equals("told")) s.told = q[1].equals("1");
                else if (q[0].equals("coach")) s.coach = q[1].equals("1");
                else if (q[0].equals("tip")) s.tip = Integer.parseInt(q[1]);
                else if (q[0].equals("lessons")) for (int i = 1; i < q.length && i <= s.given.length; i++) {
                    s.given[i - 1] = !q[i].equals("0");
                    s.learnt[i - 1] = q[i].equals("2");
                }
                else if (q[0].equals("zoom")) s.zoom = Math.max(0.6f, Math.min(1.6f, Float.parseFloat(q[1])));
            } catch (RuntimeException e) {
                // A damaged line costs only itself.
            }
        }
        if (!(s.zoom >= 0.6f)) s.zoom = 1;
        for (int i = 0; i < 3; i++) if (!s.owns(s.worn[i])) s.worn[i] = i;
        if (!s.open(s.race)) s.race = s.next();
        return s;
    }
}
