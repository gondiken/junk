package tub.sim;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.Set;

/** Makes nights without end. The same number always gives the same night, and every night has exactly one answer. */
public final class Maker {
    private Maker() {}
    private static final String[] THINGS = "umbrella kettle boot horn bucket mirror saw globe suitcase rope broom can hose teapot jar flute stick pillow metronome spoon alarm net accordion barrel bell candlestick book wheel raincoat scarf chess sewing dumbbell trumpet tyre drum pram skates key pin tray bellows funnel pan colander pipe fan washboard pegs bottle hat kite".split(" ");
    private static final String[] SAYS = {"You again!", "Old habits, dear porter.", "He asked for it. Really!", "I could not sleep. It was too quiet.", "Just borrowing. As always.", "I was sure you were asleep.", "Bring it back? Tomorrow. Maybe.", "One day I will wear better slippers.", "Do I really do that every time?", "It looked lonely.", "You should be a detective.", "Next time I will crawl.", "Not a word to the others!", "It is a surprise. For you!", "How do you do it?"};

    public static Night night(int number) {
        Random r = new Random(number * 7919L + 17);
        // Every fifth night is an easier one; the others grow until they are as hard as the story's last ones.
        int hard = number % 5 == 4 ? 0 : Math.min(3, 1 + number / 6);
        for (int turn = 0; ; turn++) {
            Night n = new Night(); n.number = 1000 + number; n.chapter = 7; n.kind = Night.FIND; n.rain = r.nextInt(5) < 2; n.soot = r.nextInt(5) < 2; n.sleeper = hard >= 2 && r.nextInt(3) == 0;
            List<Who> all = new ArrayList<Who>(); for (Who w : Who.NOW) if (w.shoe != Who.BARE) all.add(w); java.util.Collections.shuffle(all, r);
            int thieves = hard == 0 ? 1 : hard == 1 ? 1 + r.nextInt(2) : 2, sus = hard == 0 ? 6 : thieves == 2 ? 6 + r.nextInt(3) : 8; if (n.sleeper) sus = 8;
            for (int i = 0; i < sus; i++) n.suspects.add(all.get(i)); if (n.sleeper) { thieves = hard == 3 ? 3 : 2; n.suspects.add(Who.find(false, "bell")); }
            int shut = r.nextInt(3); for (int i = 0; i < shut; i++) { int q = 1 + 3 * r.nextInt(7); if (q != 1 && q != 4 && !n.shut.contains(q)) n.shut.add(q); }
            boolean ok = true; int least = 99;
            for (int i = 0; i < thieves && ok; i++) {
                Who w = i == thieves - 1 && n.sleeper ? Who.find(false, "bell") : all.get(i); int room = r.nextInt(House.ROOMS); if (room == House.LODGE || room == House.ORGAN || n.rooms.contains(room) || n.shut.contains(room) || room == w.home) { ok = false; break; }
                int[] p = walk(n, w, room, r); if (p == null || p.length < 4 || p.length > 8) { ok = false; break; }
                String t = THINGS[r.nextInt(THINGS.length)]; if (n.things.contains(t)) { ok = false; break; }
                n.things.add(t); n.rooms.add(room); Night.Walk k = new Night.Walk(w, p); n.truth.add(k); least = Math.min(least, n.walk(k, new java.util.TreeSet<Integer>()).size());
            }
            if (!ok || least < 2) continue;
            n.found = n.traces(n.truth); int c = n.found.size(), low = hard == 0 ? 2 : thieves == 1 ? 3 : 4; if (c < low || c > 12) continue;
            Set<String> a = Solver.answers(n, 9); if (a.size() != 1) continue;
            // The quick look goes nine rooms far; what passes it is checked for walks of any length.
            if (Solver.answers(n, House.ROOMS).size() != 1) continue;
            n.says = SAYS[r.nextInt(SAYS.length)]; return n;
        }
    }
    /** A walk at random that does not wander: each step is one of the possible ones, and it gives up when lost. */
    private static int[] walk(Night n, Who w, int to, Random r) {
        for (int go = 0; go < 30; go++) {
            int[] p = new int[9]; int len = 1; p[0] = w.home; int seen = 1 << w.home;
            while (len < 9 && p[len - 1] != to) {
                int at = p[len - 1], q = -1, c = 0; for (int d : new int[]{-1, 1, -3, 3}) { int x = at + d; if (x >= 0 && x < House.ROOMS && (seen & 1 << x) == 0 && n.can(w, at, x)) { c++; if (r.nextInt(c) == 0) q = x; } }
                if (q < 0) break; p[len++] = q; seen |= 1 << q;
            }
            if (p[len - 1] == to) { int[] o = new int[len]; System.arraycopy(p, 0, o, 0, len); return o; }
        }
        return null;
    }
}
