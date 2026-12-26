package tub.desktop;

import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import tub.sim.House;
import tub.sim.Night;
import tub.sim.Solver;
import tub.sim.Trace;
import tub.sim.Who;

/** Proves that every night of the story can be solved as written and has one answer only, however long people walk. */
public final class Check {
    public static void main(String[] a) throws Exception {
        List<Night> all = Night.read(new String(Files.readAllBytes(Paths.get(a.length > 0 ? a[0] : "assets/nights.txt")), "UTF-8")); int bad = 0;
        for (Night n : all) {
            String truth = ""; for (Night.Walk w : n.truth) { truth += w.who.id + " "; for (int i = 1; i < w.path.length; i++) if (n.kind != Night.RELAY && !n.can(w.who, w.path[i - 1], w.path[i])) { bad++; System.out.println(n.number + " cannot walk: " + w.who.id + " step " + i); } }
            truth = truth.trim(); String word = "";
            if (n.kind == Night.FIND) { Set<String> s = Solver.answers(n, House.ROOMS); if (s.size() != 1 || !s.contains(truth)) { bad++; word = "  NOT FAIR " + s; } }
            else if (n.kind == Night.QUIET) {
                n.away.addAll(n.key); if (!n.traces(n.truth).isEmpty()) { bad++; word = "  NOT QUIET " + show(n.traces(n.truth)); }
                int[] at = new int[n.things.size()]; for (int i = 0; i < at.length; i++) at[i] = n.rooms.get(i);
                for (Night.Walk w : n.truth) carry: for (int q : w.path) for (int i = 0; i < at.length; i++) if (q == at[i] && q != House.ORGAN) { at[i] = w.path[w.path.length - 1]; break carry; }
                for (int r : at) if (r != House.ORGAN) { bad++; word += "  NOT UP"; }
                n.away.clear();
                // With one thing less put away, or carried further than anybody can, it must not work.
                if (!Quiet.solve(n, n.hands - 1, 1).isEmpty()) { bad++; word += "  TOO MANY HANDS"; }
                java.util.List<Quiet.Way> ways = Quiet.solve(n, n.hands, 200); int few = 99; java.util.Set<String> crews = new java.util.HashSet<String>(); for (Quiet.Way w : ways) { few = Math.min(few, w.walks.size()); crews.add(w.crew()); }
                if (ways.isEmpty()) { bad++; word += "  NO WAY"; } word += "  at least " + few + " people, " + crews.size() + " crews";
            } else { int c = relay(n); if (c != 1) { bad++; word = "  NOT FAIR " + c; } }
            System.out.println(n.number + " (" + n.chapter + ") " + n.things.get(0) + " " + truth + " : " + show(n.found) + word);
        }
        System.out.println(all.size() + " nights, " + bad + " faults"); if (bad > 0) System.exit(1);
    }
    private static String show(TreeSet<Integer> l) { StringBuilder b = new StringBuilder(); for (int t : l) b.append(Trace.room(t) / 3).append(Trace.room(t) % 3).append(Trace.isPrint(t) ? Who.SHOE[Trace.shoe(t)] + (Trace.soot(t) ? "soot" : "wet") : Trace.what(t) == Trace.SMOKE ? "smoke" : House.CLUE[Trace.what(t)]).append(' '); return b.toString().trim(); }
    /** In how many orders eight people and the sleeper explain the way of the tub. */
    private static int relay(Night n) { return place(n, 0, 0); }
    private static int place(Night n, int i, int used) {
        if (i == n.rooms.size()) return 1; int c = 0, room = n.rooms.get(i); TreeSet<Integer> here = new TreeSet<Integer>(); for (int t : n.found) if (Trace.room(t) == room) here.add(t);
        for (int k = 0; k < n.suspects.size(); k++) { Who w = n.suspects.get(k); if ((used & 1 << k) != 0) continue; TreeSet<Integer> s = new TreeSet<Integer>(); for (Night.Event e : n.stand(w, room)) s.add(e.trace); if (s.equals(here)) c += place(n, i + 1, used | 1 << k); }
        return c;
    }
}
