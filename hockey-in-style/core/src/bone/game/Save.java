package bone.game;

import bone.sim.Kind;

/** What is kept between days. */
public final class Save {
    public final boolean[] won = new boolean[Places.ALL], crown = new boolean[Places.ALL];
    public final int[] tries = new int[Places.ALL];
    public final boolean[] owned = new boolean[Gear.ALL.length];
    /** Things in use: stain, sticks, puck, keeper. */
    public final int[] worn = {0, 1, 2, 3};
    /** The three who play. */
    public final int[] line = {0, 0, 0};
    /** Lessons seen, and lessons done right. */
    public final boolean[] learnt = new boolean[Coach.COUNT], passed = new boolean[Coach.COUNT];
    public boolean sound = true, music = true, coach = true, begun;
    /** What the coach said last, so that he does not repeat himself. */
    public int lastAdvice = -1;
    public boolean wide;
    /** Rivals who take it easy, for as long as the player wants. */
    public boolean gentle;

    public Save() { for (int i : Gear.FIRST) owned[i] = true; }

    public int next() {
        for (int i = 0; i < won.length; i++) if (!won[i]) return i;
        return won.length - 1;
    }

    /** A team may stay unbeaten behind you once you have tried it this often. */
    public static final int TRIES = 3;

    public boolean open(int match) {
        // Every team before it is beaten, or has been tried often enough.
        if (!won[match]) for (int i = 0; i < match; i++) if (!won[i] && tries[i] < TRIES) return false;
        return true;
    }

    public boolean finished() { for (boolean w : won) if (!w) return false; return true; }

    public Kind[] kinds() {
        Kind[] k = new Kind[3];
        for (int i = 0; i < 3; i++) k[i] = Kind.values()[line[i]];
        return k;
    }

    private static void bits(StringBuilder s, String n, boolean[] b) {
        s.append(n);
        for (boolean v : b) s.append(v ? " 1" : " 0");
        s.append('\n');
    }

    private static void numbers(StringBuilder s, String n, int[] b) {
        s.append(n);
        for (int v : b) s.append(' ').append(v);
        s.append('\n');
    }

    public String text() {
        StringBuilder s = new StringBuilder();
        bits(s, "won", won);
        bits(s, "crown", crown);
        numbers(s, "tries", tries);
        bits(s, "owned", owned);
        numbers(s, "worn", worn);
        numbers(s, "line", line);
        bits(s, "learnt", learnt);
        bits(s, "passed", passed);
        bits(s, "set", new boolean[]{sound, music, coach, begun, wide, gentle});
        numbers(s, "advice", new int[]{lastAdvice});
        return s.toString();
    }

    private static int number(String[] q, int i, int low, int high, int or) {
        try {
            int v = Integer.parseInt(q[i]);
            return v < low || v > high ? or : v;
        } catch (NumberFormatException e) {
            // One spoilt number does not cost the rest.
            return or;
        }
    }

    public void read(String text) {
        if (text == null) return;
        for (String l : text.split("\n")) {
            String[] q = l.trim().split(" ");
            for (int i = 1; i < q.length; i++) {
                int k = i - 1;
                boolean on = q[i].equals("1");
                if (q[0].equals("won") && k < won.length) won[k] = on;
                else if (q[0].equals("crown") && k < crown.length) crown[k] = on;
                else if (q[0].equals("tries") && k < tries.length) tries[k] = number(q, i, 0, 1000000, 0);
                else if (q[0].equals("owned") && k < owned.length) owned[k] |= on;
                else if (q[0].equals("worn") && k < 4) worn[k] = number(q, i, 0, Gear.ALL.length - 1, worn[k]);
                else if (q[0].equals("line") && k < 3) line[k] = number(q, i, 0, 5, 0);
                else if (q[0].equals("learnt") && k < learnt.length) learnt[k] = on;
                else if (q[0].equals("passed") && k < passed.length) passed[k] = on;
                else if (q[0].equals("advice") && k == 0) lastAdvice = number(q, i, -1, 99, -1);
                else if (q[0].equals("set")) {
                    if (k == 0) sound = on;
                    if (k == 1) music = on;
                    if (k == 2) coach = on;
                    if (k == 3) begun = on;
                    if (k == 4) wide = on;
                    if (k == 5) gentle = on;
                }
            }
        }
        // What was won stays won, also when a later version gives it elsewhere.
        for (int i = 0; i < won.length; i++) if (won[i] && Gear.PRIZE[i] >= 0) owned[Gear.PRIZE[i]] = true;
        for (int i = 0; i < 4; i++) if (!owned[worn[i]] || Gear.ALL[worn[i]].type != i) worn[i] = i;
        for (int i = 0; i < 3; i++) if (!owned[Gear.piece(Kind.values()[line[i]])]) line[i] = 0;
    }
}
