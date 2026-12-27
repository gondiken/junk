package heist.sim;

import java.util.Arrays;
import java.util.Random;

/** Plans a whole job by itself: tries things one after another and always finds each thief's quickest unseen way for the next one. */
public final class Solver {
    private static final int FAR = 420;
    public final Job j; private final Random r; public int tasks;
    /** Things left out, to see whether a job can be done without them. */ public boolean noNana, noTrolley, noHide, noDuct; public final boolean[] without = new boolean[64]; public boolean noTea, noPhone, noClock, noLights, noBait, noSwitch;
    /** The best plans so far, how long they take, and how much they bring out. */ public Plan[] best; public int bestTime = 99999, bestLoot;
    private Night film; private int who, crew; private boolean heavy, metal;
    // search tables: time, then place and how one is there
    private int[] from; private short[] act; private int width;

    public Solver(Job j, long seed) { this.j = j; r = new Random(seed); }

    private static int key(int t, int s, int w) { return t * w + s; }
    /** How somebody is somewhere: openly, hidden, or in a porter's trolley. */
    private int modes() { return j.nodes * 2 + j.guards.size(); }

    /** The quickest way for thief k from the end of their plan to use a thing (or to stand at a node when what is -1, and be safe there for stay). Adds it to the plan. */
    public boolean go(Plan[] p, int k, int what, int node, int stay) {
        tasks++; Night whole = new Night(j, p, -1); int t0 = whole.end(k); if (whole.at(t0).caught() >= 0) return false; State s0 = whole.at(t0); film = new Night(j, p, k); who = k; crew = j.crew[k]; heavy = s0.heavy(k); metal = s0.metal(k);
        width = modes(); int size = (FAR + 80) * width; if (from == null || from.length != size) { from = new int[size]; act = new short[size]; } Arrays.fill(from, -2);
        int n0 = s0.thief(k, State.AT), m0 = s0.thief(k, State.HIDE) > 0 ? n0 + j.nodes : n0; if (s0.thief(k, State.RIDE) >= 0) m0 = j.nodes * 2 + s0.thief(k, State.RIDE);
        // the step made at moment t0 + 1 is the first one still to be told
        from[key(0, m0, width)] = -1; int need = what >= 0 ? State.task(j, crew, what) : 0; if (need < 0) return false;
        int T1 = t0 + 1;
        for (int t = 0; t < FAR; t++) {
            int now = T1 + t; if (now + 40 > Night.MOST) break; State b = film.at(now - 1);
            for (int m = 0; m < width; m++) {
                int id = key(t, m, width); if (from[id] == -2) continue; boolean hid = m >= j.nodes, ride = m >= j.nodes * 2; int n = ride ? -1 : m % j.nodes;
                if (ride) { State a = film.at(now); int g = m - j.nodes * 2; put(t + 1, m, id, 0); if (b.guard(g, State.PROG) == b.guard(g, State.DUR)) { int q = b.guard(g, State.AT); if (safe(now, q, false)) put(t + 1, q, id, 1); } continue; }
                // there already?
                if (what >= 0) { boolean ok = true; for (int i = 0; i < need && ok; i++) ok = film.at(now + i - 1).ready(k, what, n) && (hid || i == need - 1 && hides(what) || safe(now + i, n, hid)); if (ok && inPlace(what, n)) return tell(p, id, what, now + need - 1); }
                else if (n == node) { boolean ok = true; for (int i = 0; i < stay && ok; i++) ok = safe(now + i, n, hid); if (ok) return tell(p, id, -1, now); }
                if (safe(now, n, hid)) put(t + 1, m, id, 0);
                // go somewhere
                if (n < j.cells) { int x = n % j.w; if (x < j.w - 1) step(t, now, n, n + 1, id); if (x > 0) step(t, now, n, n - 1, id); if (n + j.w < j.cells) step(t, now, n, n + j.w, id); if (n >= j.w) step(t, now, n, n - j.w, id); if (!noDuct && j.grille[n]) step(t, now, n, n + j.cells, id); }
                else { int f = n - j.cells, x = f % j.w; if (x < j.w - 1) step(t, now, n, n + 1, id); if (x > 0) step(t, now, n, n - 1, id); if (f + j.w < j.cells) step(t, now, n, n + j.w, id); if (f >= j.w) step(t, now, n, n - j.w, id); if (j.grille[f]) step(t, now, n, f, id); }
                if (!hid && n < j.cells) {
                    if (!noHide && j.thing[n] >= 0) { int w = j.thing[n]; if (hides(w) && State.task(j, crew, w) > 0 && b.ready(k, w, n) && safe(now, n, false) && safe(now + 1, n, true)) put(t + 2, n + j.nodes, id, 2); }
                    if (!noTrolley && !heavy) for (int g = 0; g < j.guards.size(); g++) if (j.guards.get(g).kind == Job.PORTER && crew != Job.LEO && crew != Job.NANA && b.ready(k, Plan.RIDE + g, n) && film.at(now).ready(k, Plan.RIDE + g, n) && safe(now, n, false)) put(t + 2, j.nodes * 2 + g, id, 3);
                }
            }
        }
        return false;
    }
    private boolean hides(int w) { return w >= 0 && w < 1000 && (j.things.get(w).kind == Job.WARDROBE || j.things.get(w).kind == Job.VASE); }
    private boolean inPlace(int w, int n) { return w >= Plan.BAIT || w >= Plan.KEY || j.things.get(w).node == n; }
    private boolean safe(int at, int n, boolean hid) { return crew == Job.NANA || n >= j.cells || film.at(at).danger(n, hid) == 0; }
    private void put(int t, int m, int id, int a) { int q = key(t, m, width); if (from[q] == -2) { from[q] = id; act[q] = (short) a; } }

    private void step(int t, int now, int n, int to, int id) {
        int d = State.way(j, crew, heavy, n, to); if (d < 0) return; State b = film.at(now - 1); int wait = 0;
        if (n < j.cells && to < j.cells) {
            if (n / j.w == to / j.w) {
                int e = Math.min(n, to), q = j.edge[e];
                if (q >= Job.LOCK && q < Job.LOCK + 3 && !b.opened(e)) { boolean key = false; for (int i = 0; i < j.keys.size(); i++) if (b.key(i) == who && j.keys.get(i).shape == q - Job.LOCK) key = true; if (!key && crew != Job.ME) return; wait = key ? 2 : 11; for (int i = 0; i < wait; i++) if (!safe(now + i, n, false)) return; }
                if (film.at(now + wait - 1).shut(e)) return; if (q == Job.LASER || q == Job.LASER + 1) for (int i = 0; i <= d; i++) if (b.beam(e, now + i)) return;
                if (q == Job.DETECTOR && metal && crew != Job.NANA) { int h = now + wait + (d + 1) / 2; if (!film.at(h - 1).covered(e) && !film.at(h).covered(e) && film.at(h - 1).ears(n / j.w)) return; }
            } else if (j.up[Math.min(n, to)] == Job.LIFT) { boolean in = from[id] >= 0 && act[id] == 5; int c = Math.abs(b.car() - n / j.w); if (!in) wait = c * 4 + (c > 0 ? 1 : 0); for (int i = 0; i < wait; i++) if (!safe(now + i, n, false)) return; put(t + wait + d, to, id, 5); return; }
        }
        for (int i = 0; i < d; i++) if (!safe(now + wait + i, i * 2 < d ? n : to, false)) return;
        put(t + wait + d, to, id, 4);
    }

    private boolean tell(Plan[] p, int id, int what, int done) {
        int c = 0, q = id; while (from[q] >= 0) { c++; q = from[q]; } int[] way = new int[c]; q = id; while (from[q] >= 0) { way[--c] = q; q = from[q]; }
        Plan l = p[who].copy(); boolean riding = q % width >= j.nodes * 2;
        for (int i : way) { int m = i % width, t = i / width; switch (act[i]) { case 0: l.add(Plan.WAIT, 1); break; case 1: l.add(Plan.GO, m); break; case 2: l.add(Plan.USE, j.thing[m - j.nodes]); break; case 3: l.add(Plan.USE, Plan.RIDE + m - j.nodes * 2); break; default: l.add(Plan.GO, m); } }
        // waiting inside a trolley needs no telling: they get out where they are told to
        if (what >= 0) l.add(Plan.USE, what);
        Plan old = p[who]; p[who] = l; Night n = new Night(j, p, who); int e = n.end(who); if (n.at(e).caught() >= 0 || e >= Night.MOST) { p[who] = old; return false; } n = new Night(j, p, -1);
        for (int k = 0; k < p.length; k++) { int z = n.end(k); if (n.at(z).caught() >= 0) { p[who] = old; return false; } } return true;
    }

    // ---- what to do next -------------------------------------------------------------------------------------------------
    private Plan[] plans; private boolean[] parked;
    private State last() { Night n = new Night(j, plans, -1); return n.at(n.end()); }

    /** Plays plans at random but sensibly; stops after so many tries. all: every bag of gold too. */
    public boolean solve(int tries, boolean all) {
        boolean found = false; for (int i = 0; i < tries; i++) if (attempt(all)) { found = true; int t = new Night(j, plans, -1).end(); if (t < bestTime) { bestTime = t; best = new Plan[plans.length]; for (int k = 0; k < best.length; k++) best[k] = plans[k].copy(); } } return found;
    }
    private boolean usable(int k) { return !(noNana && j.crew[k] == Job.NANA); }

    private boolean attempt(boolean all) {
        int nt = j.crew.length; plans = new Plan[nt]; parked = new boolean[nt]; for (int k = 0; k < nt; k++) plans[k] = new Plan(); int helped = 0; int[] order = new int[nt];
        for (int round = 0; round < 26; round++) {
            State s = last(); if (s.caught() >= 0) return false; boolean left = false, did = false; for (int k = 0; k < nt; k++) order[k] = k; for (int k = nt - 1; k > 0; k--) { int q = r.nextInt(k + 1), h = order[k]; order[k] = order[q]; order[q] = h; }
            int nl = j.loots.size(), o = r.nextInt(Math.max(1, nl));
            if (helped == 0 || r.nextInt(4) > 0) for (int x = 0; x < nl && !did; x++) { Job.Loot l = j.loots.get((x + o) % nl); if (!l.main && !all) continue; if (s.loot(l.id) != -1) continue; left = true; for (int k : order) if (!parked[k] && usable(k) && !(l.heavy && s.thief(k, State.LOOT) != 0 && false) && State.task(j, j.crew[k], l.thing) > 0 && go(plans, k, l.thing, -1, 0)) { did = true; break; } }
            else for (Job.Loot l : j.loots) if ((l.main || all) && s.loot(l.id) == -1) left = true;
            if (did) continue;
            if (!left) return leave(s);
            if (helped > 9) return false; helped++; if (!help(s, order)) { if (helped > 6) return false; }
        }
        return false;
    }
    /** Something that may open the way for the others. */
    private boolean help(State s, int[] order) {
        for (int i = 0; i < 14; i++) {
            int k = order[r.nextInt(order.length)]; if (parked[k] || !usable(k)) continue; int pick = r.nextInt(8);
            if (pick <= 1 && j.keys.size() > 0) { int y = r.nextInt(j.keys.size()); if (s.key(y) < 0 && State.task(j, j.crew[k], Plan.KEY + y) > 0 && go(plans, k, Plan.KEY + y, -1, 0)) return true; continue; }
            if (pick == 2 && j.crew[k] == Job.NANA && j.guards.size() > 0) { Job.Guard g = j.guards.get(r.nextInt(j.guards.size())); if (g.kind != Job.GUARD) continue; int at = g.node[r.nextInt(g.node.length)] + r.nextInt(5) - 2; if (at < 0 || at >= j.cells || !j.floor[at] || j.exit[at]) continue; if (go(plans, k, -1, at, 1)) { parked[k] = true; return true; } continue; }
            if (j.things.size() == 0) continue; Job.Thing t = j.things.get(r.nextInt(j.things.size())); if (without[t.id]) continue;
            switch (t.kind) {
                case Job.PLATE: if (go(plans, k, -1, t.node, j.crew[k] == Job.NANA ? 1 : 100)) { parked[k] = true; return true; } break;
                case Job.PHONE: if (!noPhone && go(plans, k, t.id, -1, 0)) { parked[k] = true; return true; } break;
                case Job.SWITCH: if (!noSwitch && go(plans, k, t.id, -1, 0)) return true; break;
                case Job.CLOCK: if (!noClock && go(plans, k, t.id, -1, 0)) return true; break;
                case Job.LIGHT: if (!noLights && go(plans, k, t.id, -1, 0)) return true; break;
                case Job.KETTLE: if (!noTea && go(plans, k, t.id, -1, 0)) return true; break;
                case Job.FRIDGE: { if (noBait) break; if (s.thief(k, State.BAIT) == 0 && !go(plans, k, t.id, -1, 0)) break; for (Job.Guard g : j.guards) if (g.kind == Job.DOG) { for (int q = 0; q < 6; q++) { int at = g.node[r.nextInt(g.node.length)] / j.w * j.w + r.nextInt(j.w); Plan old = plans[k].copy(); if (j.floor[at] && go(plans, k, -1, at, 1)) { if (go(plans, k, Plan.BAIT, at, 0)) return true; plans[k] = old; } } } break; }
                default:
            }
        }
        return false;
    }
    private boolean leave(State s) {
        int nt = plans.length, when = 0;
        for (int pass = 0; pass < 2; pass++) for (int k = 0; k < nt; k++) if (parked[k] == (pass == 1)) {
            if (pass == 1) { int e = new Night(j, plans, -1).end(k); if (e < when) plans[k].add(Plan.WAIT, when - e); }
            boolean ok = false; int first = r.nextInt(j.cells); for (int i = 0; i < j.cells && !ok; i++) { int c = (i + first) % j.cells; if (j.exit[c]) ok = go(plans, k, -1, c, 1); } if (!ok) return false; when = Math.max(when, new Night(j, plans, -1).end(k));
        }
        return new Night(j, plans, -1).won();
    }
}
