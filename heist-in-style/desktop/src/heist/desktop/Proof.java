package heist.desktop;

import heist.game.Levels;
import heist.sim.*;

/** Every job can be done: the solver's best plan is played again by the strict rules. Proof from to; endless ones are -1, -2 and so on. */
public final class Proof {
    public static void main(String[] a) { Levels l = new Levels(Desk.FILES); int bad = 0, all = 0; for (int n = Integer.parseInt(a[0]); n < Integer.parseInt(a[1]); n++) { Job j = n >= 0 ? l.job(n) : l.endless(-1 - n); if (j == null) continue; all++; Solver s = new Solver(j, 11); for (int i = 0; i < 100 && s.best == null; i++) s.solve(20, false); if (s.best == null) { System.out.println(n + " NO PLAN"); bad++; continue; }
        Night g = new Night(j); for (int k = 0; k < g.plan.length; k++) g.plan[k] = s.best[k]; boolean won = g.won(); if (!won) { bad++; System.out.println(n + " " + (n >= 0 ? l.name(n) : "") + " FAILS"); } } System.out.println(all + " jobs, bad " + bad); }
}
