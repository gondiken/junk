package heist.game;

import heist.sim.*;

/** Somebody who never waits, looks or helps: everybody runs straight to what they can take and out again. Says which jobs that does. Lazy from to; endless ones are negative. */
public final class Lazy {
    public static void main(String[] a) {
        Levels l = new Levels(heist.desktop.Desk.FILES); int won = 0, top = 0, all = 0; StringBuilder s = new StringBuilder();
        for (int n = Integer.parseInt(a[0]); n < Integer.parseInt(a[1]); n++) {
            Job j = n >= 0 ? l.job(n) : l.endless(-1 - n); all++; int best = 0;
            for (int turn = 0; turn < j.crew.length; turn++) {
                Night g = new Night(j); boolean ok = true; for (Job.Loot o : j.loots) { boolean had = false; for (int i = 0; i < j.crew.length && !had; i++) { int k = (i + turn) % j.crew.length; if (State.task(j, j.crew[k], o.thing) < 0) continue; g.changed(0); State e = g.at(g.end(k)); if (e.caught() >= 0) break; int[] w = Path.find(j, e, k, e.thief(k, State.AT), o.node, new int[1], 99); if (w == null) continue; for (int c : w) g.plan[k].add(Plan.GO, c); g.plan[k].add(Plan.USE, o.thing); had = true; } if (!had && o.main) ok = false; }
                if (!ok) continue; for (int k = 0; k < j.crew.length; k++) { if (g.plan[k].n == 0) continue; g.changed(0); State e = g.at(g.end(k)); int[] w = null; for (int c = 0; c < j.cells; c++) if (j.exit[c]) { int[] z = Path.find(j, e, k, e.thief(k, State.AT), c, new int[1], 99); if (z != null && (w == null || z.length < w.length)) w = z; } if (w != null) for (int c : w) g.plan[k].add(Plan.GO, c); }
                g.changed(0); if (g.won()) { int e = g.end(); best = Math.max(best, 1 + (g.at(e + 1).stolen() == j.loots.size() ? 1 : 0) + (Play.quick(e, j.par) ? 1 : 0)); }
            }
            if (best > 0) { won++; if (best == 3) top++; s.append(n >= 0 ? n + 1 : n).append(':').append(best).append(' '); }
        }
        System.out.println(won + " of " + all + " done by running straight in, " + top + " with every star: " + s);
    }
}
