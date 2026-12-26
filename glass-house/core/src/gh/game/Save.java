package gh.game;

/** What is remembered between sessions, as lines of "name value value ...". */
public final class Save {
    public boolean taught, sound = true, music = true;
    public final boolean[] won = new boolean[Data.RIVALS.length];
    public final boolean[] solved = new boolean[Puzzles.COUNT];
    /** What is carried: cut, glass, broom, player. */
    public final int[] kit = new int[4];
    /** A match left half way: match, end, points, first thrower, and each finished end. */
    public int[] open = new int[0];

    /** Whether the coach speaks; for each lesson 0 new, 1 seen, 2 done; how often each of the coach's ideas was carried out; the last advice. */
    public boolean coach = true;
    public final int[] lessons = new int[Lessons.COUNT], good = new int[Coach.KINDS];
    public int advised;

    public static Save read(String s) {
        Save o = new Save();
        if (s == null) return o;
        for (String line : s.split("\n")) {
            String[] p = line.trim().split(" ");
            try {
                if (p[0].equals("taught")) o.taught = true;
                else if (p[0].equals("sound")) o.sound = p[1].equals("1");
                else if (p[0].equals("music")) o.music = p[1].equals("1");
                else if (p[0].equals("coach")) { o.coach = p[1].equals("1"); o.advised = Integer.parseInt(p[2]); }
                else if (p[0].equals("lessons")) for (int i = 1; i < p.length; i++) o.lessons[i - 1] = Integer.parseInt(p[i]);
                else if (p[0].equals("good")) for (int i = 1; i < p.length; i++) o.good[i - 1] = Integer.parseInt(p[i]);
                else if (p[0].equals("won")) for (int i = 1; i < p.length; i++) o.won[Integer.parseInt(p[i])] = true;
                else if (p[0].equals("solved")) for (int i = 1; i < p.length; i++) o.solved[Integer.parseInt(p[i])] = true;
                else if (p[0].equals("kit")) for (int i = 0; i < 4; i++) o.kit[i] = Integer.parseInt(p[i + 1]);
                else if (p[0].equals("open")) { o.open = new int[p.length - 1]; for (int i = 1; i < p.length; i++) o.open[i - 1] = Integer.parseInt(p[i]); }
            } catch (RuntimeException e) {
                // A damaged line loses only itself.
            }
        }
        if (o.taught && o.lessons[0] == 0) o.lessons[0] = 2;
        for (int k = 0; k < 4; k++) if (!o.has(k, o.kit[k])) o.kit[k] = 0;
        return o;
    }

    public String write() {
        StringBuilder b = new StringBuilder("v 1\n");
        if (taught) b.append("taught\n");
        b.append("sound ").append(sound ? 1 : 0).append("\nmusic ").append(music ? 1 : 0).append("\nwon");
        for (int i = 0; i < won.length; i++) if (won[i]) b.append(' ').append(i);
        b.append("\nsolved");
        for (int i = 0; i < solved.length; i++) if (solved[i]) b.append(' ').append(i);
        b.append("\nkit");
        for (int k : kit) b.append(' ').append(k);
        b.append("\ncoach ").append(coach ? 1 : 0).append(' ').append(advised).append("\nlessons");
        for (int k : lessons) b.append(' ').append(k);
        b.append("\ngood");
        for (int k : good) b.append(' ').append(k);
        b.append("\nopen");
        for (int k : open) b.append(' ').append(k);
        return b.append('\n').toString();
    }

    /** Whether a thing has been won. The first of each kind is always there. */
    public boolean has(int kind, int n) {
        if (n == 0) return true;
        if (n < 0) return false;
        if (kind == Data.PLAYER) {
            for (int i = 0; i < won.length; i++) if (won[i] && Data.RIVALS[i].beast == n) return true;
            return false;
        }
        for (int i = 0; i < won.length; i++) if (won[i] && Data.PRIZES[i][0] == kind && Data.PRIZES[i][1] == n) return true;
        return false;
    }

    /** The next rival, or -1 when all are beaten. */
    public int next() {
        for (int i = 0; i < won.length; i++) if (!won[i]) return i;
        return -1;
    }

    /** Rivals of a hall can be met in any order; the next hall opens once three of its four are beaten. */
    public boolean open(int hall) {
        for (int h = 0; h < hall; h++) {
            int n = 0;
            for (int i = 0; i < 4; i++) if (won[h * 4 + i]) n++;
            if (n < 3) return false;
        }
        return true;
    }
}
