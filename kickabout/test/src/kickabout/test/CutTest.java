package kickabout.test;

import kickabout.*;
import kickabout.data.*;
import kickabout.sim.*;

/** Does the line of dots tell the truth? Every low pass a robot plays is compared with what the line showed just before. */
public final class CutTest {
    public static void main(String[] a) {
        int[][] n = new int[2][2]; int[] free = new int[2];
        for (int k = 0; k < 120; k++) {
            int at = k % 40; MatchConfig c = new MatchConfig(); Book book = new Book(); book.own = Clubs.own(); c.home = Clubs.own().copy(); c.away = book.get(Road.opponent(at)).copy();
            c.level = 1; c.grade = Road.grade(at, 1); c.seed = k * 13 + 1; c.human = 0;
            Match m = new Match(c); PlanTest.Planner p = new PlanTest.Planner(m, k % 2 == 0 ? 0 : PlanTest.ALL, k);
            int seen = 0, shown = -1; float wait = 0; boolean pre = false, preFree = false, wasFree = false;
            while (!m.over()) {
                Pad pad = p.pad(); Player b = m.controlled;
                if (m.owner == b && b != null && m.phase == Match.PLAY) { Player t = m.meant(b, pad, 13, false); pre = t != null && m.cutter(b, t.x + t.vx * 0.4f, t.z + t.vz * 0.4f) != null; preFree = t != null && !pre && m.space(t) > Match.FREE_ROOM; if (t == null) pre = false; }
                int h = m.watch.high; m.step(pad); m.events.clear();
                if (m.phase == Match.HALFTIME && m.phaseT > 0.05f) m.resume();
                if (m.watch.passes != seen) { seen = m.watch.passes; if (m.watch.high == h && m.phase == Match.PLAY) { shown = pre ? 1 : 0; wasFree = preFree; wait = 0; } }
                else if (shown >= 0) {
                    wait += Match.DT;
                    if (m.phase != Match.PLAY || wait > 3) shown = -1;
                    else if (m.owner != null) { int lost = m.owner.side == 1 ? 1 : 0; n[shown][lost]++; if (wasFree) free[lost]++; shown = -1; }
                }
            }
        }
        float clear = 100f * n[0][1] / (n[0][0] + n[0][1]), cut = 100f * n[1][1] / (n[1][0] + n[1][1]), f = 100f * free[1] / (free[0] + free[1]);
        if (clear > 25 || cut < 60) throw new RuntimeException("FAILED: the line of dots misleads");
        System.out.printf("low passes lost: %.0f%% of %d shown as clear, %.0f%% of %d shown as cut out, %.0f%% of %d to a free player%n", clear, n[0][0] + n[0][1], cut, n[1][0] + n[1][1], f, free[0] + free[1]);
    }
}
