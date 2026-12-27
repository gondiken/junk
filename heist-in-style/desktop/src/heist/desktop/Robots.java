package heist.desktop;

import heist.game.*;
import heist.sim.*;

/** Plays jobs by touch with plans of the solver: Robots from to [picture prefix]; endless ones are -1, -2 and so on. */
public final class Robots {
    public static void main(String[] a) throws Exception { Levels l = new Levels(Desk.FILES); Robot r = new Robot(new DesktopGl(1080, 2160), Desk.FILES, null); if (a.length > 2) r.shots = a[2]; int bad = 0; for (int n = Integer.parseInt(a[0]); n < Integer.parseInt(a[1]); n++) { Job j = n >= 0 ? l.job(n) : l.endless(-1 - n); if (j == null) continue; String o = ""; for (int t = 0; t < 3; t++) { Solver s = new Solver(j, 5 + t); for (int i = 0; i < 60 && s.best == null; i++) s.solve(20, false); o = r.play(n, s.best); if (o.startsWith("ok")) break; } if (!o.startsWith("ok")) bad++; System.out.println((n + 1) + " " + (n >= 0 ? l.name(n) : "endless") + ": " + o); } System.out.println("bad " + bad); }
}
