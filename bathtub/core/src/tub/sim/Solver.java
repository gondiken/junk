package tub.sim;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

/** Finds everybody who could have left exactly what was found. A night is fair when there is only one answer. */
public final class Solver {
    private Solver() {}
    private static final int[] STEP = {-1, 1, -3, 3};

    /** Every set of traces with which this person can reach the room, each with the shortest way that leaves it. */
    public static Map<Set<Integer>, int[]> ways(Night n, Who w, int to, int longest) {
        Map<Set<Integer>, int[]> all = new HashMap<Set<Integer>, int[]>(); if (w.home == to) return all;
        int[] path = new int[House.ROOMS]; path[0] = w.home; go(n, w, to, path, 1, 1 << w.home, longest, all); return all;
    }
    private static void go(Night n, Who w, int to, int[] path, int len, int seen, int longest, Map<Set<Integer>, int[]> all) {
        int at = path[len - 1];
        if (at == to) {
            int[] p = new int[len]; System.arraycopy(path, 0, p, 0, len); Set<Integer> k = new HashSet<Integer>();
            for (Night.Event e : n.walk(new Night.Walk(w, p), NONE)) k.add(e.trace);
            int[] old = all.get(k); if (old == null || old.length > len) all.put(k, p); return;
        }
        if (len >= longest) return;
        for (int d : STEP) { int q = at + d; if (q < 0 || q >= House.ROOMS || (seen & 1 << q) != 0 || !n.can(w, at, q)) continue; path[len] = q; go(n, w, to, path, len + 1, seen | 1 << q, longest, all); }
    }
    private static final TreeSet<Integer> NONE = new TreeSet<Integer>();

    /** The answers to a night of missing things, as names in the order of the things. */
    public static Set<String> answers(Night n, int longest) {
        Set<String> out = new HashSet<String>(); List<List<Way>> each = new ArrayList<List<Way>>();
        TreeSet<Integer> goal = new TreeSet<Integer>(); for (int t : n.found) goal.add(Trace.what(t) == Trace.SMOKE ? Trace.clue(Trace.room(t), House.LANTERN) : t);
        for (int room : n.rooms) {
            List<Way> l = new ArrayList<Way>();
            for (Who w : n.suspects) if (n.sleeper || w.shoe != Who.BARE) for (Map.Entry<Set<Integer>, int[]> e : ways(n, w, room, longest).entrySet()) if (goal.containsAll(e.getKey())) l.add(new Way(w, e.getValue()));
            each.add(l);
        }
        join(n, each, new ArrayList<Night.Walk>(), out); return out;
    }
    private static final class Way { final Who who; final int[] path; Way(Who w, int[] p) { who = w; path = p; } }
    private static void join(Night n, List<List<Way>> each, List<Night.Walk> so, Set<String> out) {
        if (so.size() == each.size()) {
            List<Night.Walk> order = new ArrayList<Night.Walk>(); StringBuilder b = new StringBuilder();
            for (Night.Walk w : so) { b.append(w.who.id).append(' '); if (w.who.shoe != Who.BARE) order.add(w); } for (Night.Walk w : so) if (w.who.shoe == Who.BARE) order.add(w);
            if (n.traces(order).equals(n.found)) out.add(b.toString().trim()); return;
        }
        next: for (Way w : each.get(so.size())) { for (Night.Walk o : so) if (o.who == w.who) continue next; so.add(new Night.Walk(w.who, w.path)); join(n, each, so, out); so.remove(so.size() - 1); }
    }
}
