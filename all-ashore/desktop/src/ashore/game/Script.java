package ashore.game;

import ashore.sim.*;
import java.io.*;
import java.util.*;

/** Everything that is said, one line each: who, a tab, the words. Script file; art/voices.py reads it and records the voices. */
public final class Script {
    private static void take(Set<String> o, List<Story.Shot> l) { for (Story.Shot q : l) { if (!q.words.isEmpty()) o.add((q.who.isEmpty() ? "Nell" : q.who) + "\t" + q.words); if (q.ifYes != null) take(o, q.ifYes); if (q.ifNo != null) take(o, q.ifNo); } }
    public static void main(String[] a) throws Exception {
        Set<String> o = new LinkedHashSet<String>(); Random r = new Random(4); for (int k = 0; k < 400; k++) {
            Save v = new Save(); for (int i = 1; i < 9; i++) v.friend[i] = k == 0 ? 1 : 1 + r.nextInt(2); for (int i = 1; i < 7; i++) v.great[i] = k == 0 ? 2 : 1 + r.nextInt(2); for (int i = 0; i < 3; i++) { v.group[i] = k == 0 ? 1 : 1 + r.nextInt(2); v.told[i] = k == 0 ? 1 : 1 + r.nextInt(2); } for (int i = 0; i < Levels.ALL; i++) { v.marks[i] = k % 2 == 0 ? 3 : 1; if (k > 0 && r.nextInt(12) == 0) v.lost[i] = r.nextInt(5); }
            for (int n = 0; n < Levels.ALL; n++) { take(o, Story.before(n, v)); take(o, Story.after(n, v)); }
        }
        for (int i = 12; i <= 215; i++) o.add("Captain\t" + Story.number(i) + "."); for (int n = 0; n < Levels.ALL; n++) for (Object[] q : Levels.make(n).says) o.add(q[1] + "\t" + q[2]);
        PrintWriter w = new PrintWriter(a[0], "UTF-8"); for (String q : o) w.println(q); w.close(); System.out.println(o.size());
    }
}
