package tub.desktop;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import tub.sim.House;
import tub.sim.Night;
import tub.sim.Trace;
import tub.sim.Who;

/** Every way to bring the things to the attic without a trace, with only so many clues put away. */
final class Quiet {
    static final class Way {
        final List<Night.Walk> walks;
        final Set<Integer> away;
        Way(List<Night.Walk> w, Set<Integer> a) { walks = w; away = a; }
        String crew() { StringBuilder b = new StringBuilder(); for (Night.Walk w : walks) b.append(w.who.id).append(' '); return b.toString(); }
    }
    private static final class Leg { int to; int[] path; Set<Integer> marks; }
    private final Night n;
    private final int hands, most;
    private final List<Way> out = new ArrayList<Way>();
    private final Map<String, List<Leg>> legs = new HashMap<String, List<Leg>>();
    private final Set<String> seen = new HashSet<String>();
    private Quiet(Night n, int hands, int most) { this.n = n; this.hands = hands; this.most = most; }

    /** At most `most` ways that differ in who carries, or in what is put away. */
    static List<Way> solve(Night n, int hands, int most) {
        Quiet q = new Quiet(n, hands, most);
        if (hands >= 0) q.go(0, n.rooms.get(0), new ArrayList<Night.Walk>(), new TreeSet<Integer>());
        return q.out;
    }
    private void go(int thing, int at, List<Night.Walk> so, Set<Integer> away) {
        if (out.size() >= most) return;
        StringBuilder key = new StringBuilder(thing + " " + at + " " + away);
        for (Night.Walk w : so) key.append(w.who.id).append(' ');
        if (!seen.add(key.toString())) return;
        if (at == House.ORGAN) {
            if (thing + 1 < n.rooms.size()) go(thing + 1, n.rooms.get(thing + 1), so, away);
            else out.add(new Way(new ArrayList<Night.Walk>(so), new TreeSet<Integer>(away)));
            return;
        }
        next: for (Who w : n.suspects) {
            for (Night.Walk o : so) if (o.who == w) continue next;
            for (Leg l : legs(w, at)) {
                Set<Integer> a = new TreeSet<Integer>(away);
                a.addAll(l.marks);
                if (a.size() > hands) continue;
                so.add(new Night.Walk(w, l.path));
                go(thing, l.to, so, a);
                so.remove(so.size() - 1);
            }
        }
    }
    private List<Leg> legs(Who w, int from) {
        List<Leg> l = legs.get(w.id + from);
        if (l == null) {
            l = new ArrayList<Leg>();
            legs.put(w.id + from, l);
            walk(w, from, new int[]{w.home}, l);
        }
        return l;
    }
    private void walk(Who w, int from, int[] p, List<Leg> l) {
        Set<Integer> marks = new HashSet<Integer>();
        for (Night.Event e : n.walk(new Night.Walk(w, p), new TreeSet<Integer>())) {
            if (Trace.isPrint(e.trace)) return;
            marks.add(e.trace);
        }
        if (marks.size() > hands) return;
        int up = -1;
        for (int i = 0; i < p.length; i++) if (p[i] == from) up = i;
        int at = p[p.length - 1];
        if (up >= 0 && at != from) {
            Leg g = new Leg();
            g.to = at;
            g.path = p;
            g.marks = marks;
            boolean worse = false;
            for (int i = l.size() - 1; i >= 0; i--) {
                Leg o = l.get(i);
                if (o.to != at) continue;
                if (marks.containsAll(o.marks) && (o.path.length <= p.length || !o.marks.equals(marks))) worse = true;
                else if (o.marks.containsAll(marks)) l.remove(i);
            }
            if (!worse) l.add(g);
        }
        if (up >= 0 && p.length - 1 - up >= n.arms || p.length >= 12) return;
        for (int d : new int[]{-1, 1, -3, 3}) {
            int q = at + d;
            if (q < 0 || q >= House.ROOMS || !n.can(w, at, q)) continue;
            boolean been = false;
            for (int o : p) been |= o == q;
            if (been) continue;
            int[] m = java.util.Arrays.copyOf(p, p.length + 1);
            m[p.length] = q;
            walk(w, from, m, l);
        }
    }
}
