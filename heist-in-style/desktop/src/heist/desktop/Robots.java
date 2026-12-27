package heist.desktop;

import heist.game.*;
import heist.sim.*;

/** Plays jobs by touch with plans of the solver: Robots from to [picture prefix]; endless ones are -1, -2 and so on. */
public final class Robots {
    public static void main(String[] a) throws Exception { Levels l = new Levels(Desk.FILES); Robot r = new Robot(new DesktopGl(1080, 2160), Desk.FILES, null); if (a.length > 2 && !a[2].equals("v")) r.shots = a[2]; int bad = 0; for (int n = Integer.parseInt(a[0]); n < Integer.parseInt(a[1]); n++) { Job j = n >= 0 ? l.job(n) : l.endless(-1 - n); if (j == null) continue; String o = ""; int[][] ways = {null, {3, 2, 1, 0}, {2, 3, 1, 0}, {1, 3, 2, 0}, {0, 1, 2, 3}, {3, 0, 1, 2}, {3, 1, 0, 2}, {2, 0, 1, 3}}; for (int t = 0; t < 16; t++) { Solver s = new Solver(j, 5 + t / 8); int[] way = ways[t % 8]; if (way != null) { int m = 0; int[] z = new int[j.crew.length]; for (int q : way) if (q < z.length) z[m++] = q; way = z; } for (int i = 0; i < 60 && s.best == null; i++) s.solve(20, false); o = r.play(n, s.best, way); if (!o.startsWith("ok") && s.best != null) for (Plan p : s.best) o += "\n    " + p.text(); if (o.startsWith("ok")) break; if (a.length > 2 && a[2].equals("v")) System.out.println("  try " + t + " " + o); } if (!o.startsWith("ok")) bad++; System.out.println((n + 1) + " " + (n >= 0 ? l.name(n) : "endless") + ": " + o); } System.out.println("bad " + bad); }
}
