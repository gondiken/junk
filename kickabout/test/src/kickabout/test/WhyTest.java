package kickabout.test;

import java.util.*;
import kickabout.*;
import kickabout.data.*;
import kickabout.sim.*;

/** Is the reason given for a goal true? Matches are followed from outside, by position and owner only, and every reason is held against that record. */
public final class WhyTest {
    public static void main(String[] a) {
        int n = a.length > 0 ? Integer.parseInt(a[0]) : 160, total = 0, wrong = 0, talks = 0, praise = 0;
        Map<String, Integer> count = new TreeMap<>(), advice = new TreeMap<>(), bad = new TreeMap<>();
        for (int k = 0; k < n; k++) {
            int at = new int[]{0, 11, 22, 33, 39}[k % 5];
            MatchConfig c = new MatchConfig(); Book book = new Book(); book.own = Clubs.own(); c.home = Clubs.own().copy(); c.away = book.get(Road.opponent(at)).copy();
            c.level = 1; c.grade = Road.grade(at, 1); c.knockout = true; c.seed = k * 17 + 3;
            Match m = new Match(c); PlanTest.Planner p = new PlanTest.Planner(m, k % 3 == 0 ? 0 : k % 3 == 1 ? PlanTest.ALL : PlanTest.PASS | PlanTest.SIDE, k);
            // The outside record: each spell of possession {side, slot, time gained, x gained, time lost, x lost}, and the ball's highest point in between.
            List<float[]> own = new ArrayList<>(); Player last = null; float t = 0, top = 0, hop = -99; int seen = 0;
            float restartT = -99; boolean waiting = false;
            while (!m.over()) {
                m.step(p.pad()); t += Match.DT;
                for (Match.Event e : m.events) if (e.kind == Match.E_HOP && e.side == 1) hop = t;
                m.events.clear();
                if (m.phase == Match.HALFTIME && m.phaseT > 0.05f) m.resume();
                if (m.phase == Match.RESTART) { restartT = t; waiting = true; }
                else if (waiting) {
                    // A kick or throw that was just taken counts as having had the ball there.
                    waiting = false;
                    if (last == null) own.add(new float[]{m.restartSide, -1, t, m.ball.x, t, m.ball.x, top, 0});
                }
                top = Math.max(top, m.ball.y);
                if (m.owner != last) {
                    if (last != null) { float[] l = own.get(own.size() - 1); if (l[1] < 0) l = own.get(own.size() - 2); l[4] = t; l[5] = m.ball.x; }
                    if (m.owner != null) { own.add(new float[]{m.owner.side, m.owner.slot, t, m.owner.x, 0, 0, top, m.space(m.owner)}); }
                    top = 0; last = m.owner;
                }
                if (m.goals.size() > seen) {
                    Match.Goal g = m.goals.get(seen++); if (g.pen && m.phase != Match.GOAL) continue;
                    total++;
                    String s = (g.side == 0 ? "ours: " : "theirs: ") + Watch.say(g.why, g.side == 0);
                    count.merge(s, 1, Integer::sum);
                    int i = own.size() - 1; boolean ok = true;
                    float dir = m.teams[g.side].dir;
                    // The last time the other side had the ball.
                    int o = i; while (o >= 0 && own.get(o)[0] == g.side) o--;
                    float[] lost = o >= 0 ? own.get(o) : null, shot = i >= 0 ? own.get(i) : null;
                    // Someone who lets the ball run and catches it up again had it all along: their first touch counts.
                    while (i > o + 1 && own.get(i - 1)[1] == shot[1]) shot = own.get(--i);
                    float[] won = o + 1 <= i ? own.get(o + 1) : null;
                    switch (g.why) {
                        case Watch.LOST_DEEP: case Watch.CUT_OUT: ok = lost != null && won != null && t - won[2] < 9 && won[3] * dir > 12; break;
                        case Watch.WON_HIGH: ok = won != null && won[3] * dir > 12 && t - won[2] < 9; break;
                        case Watch.MISSED_SLIDE: ok = t - hop < 7 && (lost == null || lost[4] <= hop + 0.1f); break;
                        case Watch.OVER_TOP: ok = shot != null && shot[6] > 1.9f; break;
                        case Watch.FREE_PLAYER: ok = shot != null && shot[7] > 2.8f; break;
                        case Watch.SPOT: case Watch.FROM_CORNER: case Watch.FREE_KICK: ok = t - restartT < 10; break;
                        default:
                    }
                    if (!ok) { wrong++; bad.merge(s, 1, Integer::sum); if (a.length > 1) System.out.println(s + " t=" + t + " before=" + g.before + " lost=" + Arrays.toString(lost) + " won=" + Arrays.toString(won) + " shot=" + Arrays.toString(shot)); }
                }
            }
            int[] v = m.watch.advice(-1); String w = m.watch.words(v); talks++;
            advice.merge((v == null ? "praise: " : "advice " + v[0] + ": ") + (w == null ? "-" : w.replaceAll("[0-9]+", "#")), 1, Integer::sum);
        }
        System.out.println(n + " matches, " + total + " goals, " + wrong + " reasons don't hold: " + bad);
        for (Map.Entry<String, Integer> e : count.entrySet()) System.out.printf("  %4d  %s%n", e.getValue(), e.getKey());
        for (Map.Entry<String, Integer> e : advice.entrySet()) System.out.printf("  %4d  %s%n", e.getValue(), e.getKey());
        if (wrong * 100 > total) throw new RuntimeException("FAILED: more than one reason in a hundred is untrue");
    }
}
