package kickabout.data;

import kickabout.U;

/** Forty matches in a row across six grounds, each a touch harder than the last. Winning gives one known piece of gear; losing costs nothing. */
public final class Road {
    public static final int MATCHES = 40;
    /** First match at each ground, then the end. */
    public static final int[] STAGE = {0, 7, 14, 21, 28, 34, 40};
    /** Matches won so far, which is also the next match to play. */
    public int done;
    /** Chosen piece of each kind. */
    public final int[] worn = new int[Gear.KINDS];

    /** The club or country waiting at a match: from the bottom of the third division up to the best national sides. */
    public static int opponent(int i) { return i < 30 ? 29 - i : Book.NATION + 9 - (i - 30); }
    public static int stage(int i) { int s = 0; while (s < 5 && i >= STAGE[s + 1]) s++; return s; }

    /** How well the computer plays, 0 (Gentle) to 4 (Fierce). The person's own level setting moves the whole road up or down. */
    public static float grade(int i, int level) { return U.clamp(0.1f + 2.0f * i / (MATCHES - 1) + (level - 1) * 0.6f, 0, 4); }

    public boolean finished() { return done >= MATCHES; }
    public boolean owns(Gear g) { return g.match() < done; }
    public Gear wearing(int kind) { return Gear.ALL[kind][worn[kind]]; }

    /** Records a win. Returns the new piece, or null when this match had been won before. */
    public Gear win(int match) {
        if (match != done || finished()) return null;
        done++;
        return Gear.prize(match);
    }

    /** Put the chosen boots and gloves on a copy of the person's club, with their small lifts. */
    public void dress(Club c) {
        look(c);
        Gear b = wearing(Gear.BOOTS), k = wearing(Gear.GLOVES);
        for (PlayerInfo p : c.squad) {
            p.pace = Math.min(99, p.pace + b.pace); p.shooting = Math.min(99, p.shooting + b.shooting); p.passing = Math.min(99, p.passing + b.passing);
            if (p.role == 0) p.tackling = Math.min(99, p.tackling + k.keeping);
        }
    }

    public void look(Club c) { c.boots = worn[Gear.BOOTS]; c.gloves = worn[Gear.GLOVES]; }

    public String save() { return "R1\n" + done + "\n" + Store.ints(worn); }

    /** Always gives a usable road; damaged or missing text starts a new one. */
    public static Road load(String s) {
        Road r = new Road();
        if (s == null || !s.startsWith("R1\n")) return r;
        try {
            String[] l = s.split("\n");
            r.done = U.clampi(Store.num(l[1]), 0, MATCHES);
            int[] w = Store.ints(l[2]);
            for (int i = 0; i < w.length && i < r.worn.length; i++) if (w[i] >= 0 && w[i] < Gear.ALL[i].length && r.owns(Gear.ALL[i][w[i]])) r.worn[i] = w[i];
        } catch (RuntimeException e) { return new Road(); }
        return r;
    }
}
