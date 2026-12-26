package fish.game;

import fish.sim.Kind;

/** What is kept between days: waters won, fish printed, things won and worn. */
public final class Save {
    public final boolean[] won = new boolean[Journey.COUNT];
    public final int[] tries = new int[Journey.COUNT];
    /** How well each water was won, 1 to 3. */
    public final int[] marks = new int[Journey.COUNT];
    /** The longest of each kind so far, in units; 0 not caught yet. */
    public final float[] best = new float[64];
    public final int[] count = new int[64];
    public final boolean[] owned = new boolean[Gear.ALL.length];
    public final int[] worn = {0, 1, 2, 3, 4};
    public boolean sound = true, music = true, begun;

    public Save() { for (int i = 0; i < Gear.FIRST; i++) owned[i] = true; }

    /** The first water not yet won, or the last. */
    public int next() {
        for (int i = 0; i < won.length; i++) if (!won[i]) return i;
        return won.length - 1;
    }

    public boolean open(int water) { return water <= next() || won[water]; }

    public float power() { return Gear.ALL[worn[Gear.ROD]].worth; }

    public float line() { return Gear.ALL[worn[Gear.REEL]].worth; }

    public String text() {
        StringBuilder s = new StringBuilder("won");
        for (boolean w : won) s.append(w ? " 1" : " 0");
        s.append("\ntries");
        for (int t : tries) s.append(' ').append(t);
        s.append("\nmarks");
        for (int m : marks) s.append(' ').append(m);
        s.append("\nbest");
        for (int i = 0; i < Kind.ALL.length; i++) s.append(' ').append(best[i]);
        s.append("\ncount");
        for (int i = 0; i < Kind.ALL.length; i++) s.append(' ').append(count[i]);
        s.append("\nowned");
        for (boolean o : owned) s.append(o ? " 1" : " 0");
        s.append("\nworn");
        for (int w : worn) s.append(' ').append(w);
        return s.append("\nset ").append(sound ? 1 : 0).append(' ').append(music ? 1 : 0).append(' ').append(begun ? 1 : 0).append('\n').toString();
    }

    public void read(String text) {
        if (text == null) return;
        for (String l : text.split("\n")) {
            String[] q = l.trim().split(" ");
            for (int i = 1; i < q.length; i++) {
                int k = i - 1;
                try {
                    if (q[0].equals("won") && k < won.length) won[k] = q[i].equals("1");
                    else if (q[0].equals("tries") && k < tries.length) tries[k] = Integer.parseInt(q[i]);
                    else if (q[0].equals("marks") && k < marks.length) marks[k] = Math.max(0, Math.min(3, Integer.parseInt(q[i])));
                    else if (q[0].equals("best") && k < best.length) best[k] = Float.parseFloat(q[i]);
                    else if (q[0].equals("count") && k < count.length) count[k] = Integer.parseInt(q[i]);
                    else if (q[0].equals("owned") && k < owned.length) owned[k] |= q[i].equals("1");
                    else if (q[0].equals("worn") && k < worn.length) {
                        int g = Integer.parseInt(q[i]);
                        if (g >= 0 && g < Gear.ALL.length && Gear.ALL[g].type == k) worn[k] = g;
                    } else if (q[0].equals("set")) {
                        if (k == 0) sound = q[i].equals("1");
                        if (k == 1) music = q[i].equals("1");
                        if (k == 2) begun = q[i].equals("1");
                    }
                } catch (NumberFormatException e) {
                    // One spoilt number does not cost the rest.
                }
            }
        }
        for (int i = 0; i < worn.length; i++) if (!owned[worn[i]]) worn[i] = i;
    }
}
