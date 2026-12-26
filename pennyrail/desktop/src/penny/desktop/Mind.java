package penny.desktop;

import java.util.HashSet;
import java.util.PriorityQueue;
import java.util.Random;
import java.util.Set;
import penny.sim.Layout;
import penny.sim.Sim;

/** Plays layouts without a screen: finds the quickest answer, and imitates careless and careful players. */
final class Mind {
    static final int FAR = 1 << 20;
    final Layout lay;
    /** Units from the start of each rail and direction to the end of the line, per colour. */
    final int[][] way = new int[6][];

    Mind(Layout l) {
        lay = l;
        for (int c = 0; c < 6; c++) way[c] = ways(c);
    }

    private int[] ways(int colour) {
        int n = lay.rails.size() * 2;
        int[] d = new int[n];
        java.util.Arrays.fill(d, FAR);
        for (boolean more = true; more; ) {
            more = false;
            for (int code = 0; code < n; code++) {
                Layout.Rail r = lay.rails.get(code >> 1);
                int e = 1 - (code & 1), best = FAR;
                if (r.kind[e] == Layout.STATION && lay.ends.get(r.at[e]).colour == colour) best = 0;
                else if (r.kind[e] != Layout.POINT) best = d[code ^ 1];
                else {
                    Layout.Point p = lay.points.get(r.at[e]);
                    int port = r.port[e];
                    if (r.inside >= 0) best = d[p.out[port] * 2 + p.outEnd[port]];
                    else if (port == 0) best = Math.min(d[p.rail[0] * 2], d[p.rail[1] * 2]);
                    else best = d[p.rail[port - 1] * 2 + 1];
                }
                if (best + r.len < d[code]) {
                    d[code] = best + r.len;
                    more = true;
                }
            }
        }
        return d;
    }

    int left(Sim.Train t) {
        return t.gone || t.arriving ? 0 : way[t.colour][t.path[0]] - t.off;
    }

    private int guess(Sim s) {
        int m = 0;
        for (Sim.Train t : s.trains) m = Math.max(m, left(t) / t.speed + (t.gone ? 0 : t.len / t.speed));
        return m;
    }

    /** Which branch takes this train home soonest. */
    int best(Sim.Train t, int p) {
        Layout.Point q = lay.points.get(p);
        return way[t.colour][q.rail[0] * 2] <= way[t.colour][q.rail[1] * 2] ? 0 : 1;
    }

    private static final class Node implements Comparable<Node> {
        Sim s;
        int f, choices, taps;
        Node up;
        int point = -1, done = -1, born;

        @Override
        public int compareTo(Node o) {
            return f != o.f ? Integer.compare(f, o.f) : Integer.compare(o.s.tick, s.tick);
        }
    }

    /** What the quickest answer looks like. */
    static final class Answer {
        int ticks, choices, taps, seen;
        /** Pairs of tick and point: when to turn what. */
        int[] plan;
    }

    private static long key(Sim s) {
        long h = 17;
        for (Sim.Train t : s.trains) {
            h = h * 1000003 + (t.gone ? 1 : t.path[0] * 4099L + t.off * 7 + t.n + (t.arriving ? 91 : 0) + t.needs * 13 + (t.rev ? 5 : 0));
            if (!t.gone) for (int k = 1; k < t.n; k++) h = h * 31 + t.path[k];
        }
        for (int i : s.state) h = h * 3 + i;
        return h ^ h >>> 29;
    }

    Answer solve(int limit, int longest) {
        Set<Long> seen = new HashSet<Long>();
        PriorityQueue<Node> q = new PriorityQueue<Node>();
        Node first = new Node();
        first.s = new Sim(lay);
        q.add(first);
        int count = 0;
        while (!q.isEmpty() && count++ < limit) {
            Node n = q.poll();
            Sim s = n.s;
            while (true) {
                if (s.done()) {
                    Answer a = new Answer();
                    a.ticks = s.tick;
                    a.choices = n.choices;
                    a.taps = n.taps;
                    a.seen = count;
                    a.plan = new int[n.taps * 2];
                    int k = n.taps;
                    for (Node m = n; m.up != null; m = m.up) if (m.point >= 0) {
                        k--;
                        a.plan[k * 2] = m.choices;
                        a.plan[k * 2 + 1] = m.point;
                    }
                    int[] at = new int[n.choices + 1];
                    for (Node m = n; m.up != null; m = m.up) at[m.choices] = m.born;
                    for (int i = 0; i < n.taps; i++) a.plan[i * 2] = at[a.plan[i * 2]];
                    return a;
                }
                if (s.crashA >= 0 || s.tick > longest) break;
                int f = -1;
                for (int i = n.done + 1; i < s.trains.length && f < 0; i++) {
                    int p = s.facing(s.trains[i]);
                    if (p >= 0 && !lay.points.get(p).clockwork) {
                        f = p;
                        n.done = i;
                    }
                }
                if (f < 0) {
                    n.done = -1;
                    s.step();
                    continue;
                }
                if (!seen.add(key(s) * 7 + n.done)) break;
                for (int k = 0; k < 2; k++) {
                    if (k == 1 && !s.free(f)) continue;
                    Node m = new Node();
                    m.s = k == 0 ? s.copy() : s.copy();
                    m.done = n.done;
                    m.born = s.tick;
                    m.choices = n.choices + 1;
                    m.taps = n.taps + k;
                    m.point = k == 1 ? f : -1;
                    m.up = n;
                    if (k == 1) m.s.tap(f);
                    // Look ahead to the next choice at least before queueing.
                    m.f = m.s.tick + guess(m.s);
                    if (m.f < longest) q.add(m);
                }
                break;
            }
            if (n.up != null || !q.isEmpty()) n.s = null;
        }
        return null;
    }

    /** Sends every train by its own shortest way and looks at nothing else. True when all came home. */
    boolean lazy() {
        Sim s = new Sim(lay);
        while (!s.done() && s.crashA < 0 && s.tick < 3000) {
            for (Sim.Train t : s.trains) {
                int p = s.facing(t);
                if (p >= 0 && !lay.points.get(p).clockwork && s.state[p] != best(t, p) && s.free(p)) s.tap(p);
            }
            s.step();
        }
        return s.done();
    }

    /** Plays an endless board with foresight until two trains meet; returns how many came home. */
    int endless(Random r, float slip, int ahead) {
        Sim s = new Sim(lay);
        while (s.crashA < 0 && s.delivered < 70 && s.tick < 9000) {
            for (Sim.Train t : s.trains) {
                int p = s.facing(t);
                if (p < 0 || lay.points.get(p).clockwork || !s.free(p)) continue;
                int want = better(s, t, p, ahead, r);
                if (r.nextFloat() < slip) want ^= 1;
                if (s.state[p] != want) s.tap(p);
            }
            s.step();
        }
        return s.delivered;
    }

    private int better(Sim s, Sim.Train t, int p, int ahead, Random r) {
        if (ahead < 2) return best(t, p);
        int[] v = new int[2];
        for (int k = 0; k < 2; k++) {
            Sim c = s.copy();
            if (c.state[p] != k) c.tap(p);
            int until = c.tick + ahead;
            while (c.crashA < 0 && c.tick < until) {
                c.step();
                for (Sim.Train u : c.trains) {
                    int f = c.facing(u);
                    if (f >= 0 && !lay.points.get(f).clockwork && c.state[f] != best(u, f) && c.free(f)) c.tap(f);
                }
            }
            int sum = 0;
            for (Sim.Train u : c.trains) sum += Math.min(4000, left(u));
            v[k] = c.crashA >= 0 ? 100000 - (c.tick - s.tick) * 50 : sum;
        }
        return v[0] == v[1] ? r.nextInt(2) : v[0] < v[1] ? 0 : 1;
    }

    /** Taps discs at random. */
    boolean random(Random r, int longest) {
        Sim s = new Sim(lay);
        while (!s.done() && s.crashA < 0 && s.tick < longest) {
            if (lay.points.size() > 0 && r.nextInt(23) == 0) s.tap(r.nextInt(lay.points.size()));
            s.step();
        }
        return s.done();
    }

    /**
     * Someone who thinks a few seconds ahead but slips now and then. Returns how often time had to be wound back before all
     * trains were home, or -1 if they never got there.
     */
    int careful(Random r, float slip, int ahead, int tries) {
        Sim s = new Sim(lay);
        java.util.ArrayList<Sim> past = new java.util.ArrayList<Sim>();
        int wound = 0;
        while (!s.done()) {
            if (s.tick % 12 == 0) past.add(s.copy());
            if (s.tick > 6000) return -1;
            for (Sim.Train t : s.trains) {
                int p = s.facing(t);
                if (p < 0 || lay.points.get(p).clockwork || !s.free(p)) continue;
                int[] v = new int[2];
                for (int k = 0; k < 2; k++) {
                    Sim c = s.copy();
                    if (c.state[p] != k) c.tap(p);
                    int until = c.tick + ahead;
                    while (c.crashA < 0 && c.tick < until && !c.done()) {
                        c.step();
                        for (Sim.Train u : c.trains) {
                            int f = c.facing(u);
                            if (f >= 0 && !lay.points.get(f).clockwork && c.state[f] != best(u, f) && c.free(f)) c.tap(f);
                        }
                    }
                    int sum = 0;
                    for (Sim.Train u : c.trains) sum += Math.min(4000, left(u));
                    v[k] = c.crashA >= 0 ? 100000 - (c.tick - s.tick) * 50 : sum;
                }
                int want = v[0] == v[1] ? r.nextInt(2) : v[0] < v[1] ? 0 : 1;
                if (r.nextFloat() < slip) want ^= 1;
                if (s.state[p] != want) s.tap(p);
            }
            s.step();
            if (s.crashA >= 0) {
                if (++wound > tries) return -1;
                int back = 5 + r.nextInt(14);
                while (past.size() > 1 && back-- > 0) past.remove(past.size() - 1);
                s = past.remove(past.size() - 1);
            }
        }
        return wound;
    }
}
