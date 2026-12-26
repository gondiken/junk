package kickabout.test;

import java.util.List;
import kickabout.data.*;
import kickabout.sim.*;
import kickabout.U;

/** Plays many full matches without graphics and reports whether the football is believable. */
public final class SimTest {
    static float[] sum;
    public static void main(String[] a) {
        final int n = a.length > 0 ? Integer.parseInt(a[0]) : 60;
        List<Club> cl = Clubs.clubs();
        final List<Club> clubs = cl;
        final String[] kinds = {"CPU ", "bot v ", "idle v "};
        final String[] out = new String[15];
        java.util.stream.IntStream.range(0, 15).parallel().forEach(j -> {
            int lv = j % 5, k = j / 5;
            out[j] = run(kinds[k] + Skill.NAMES[lv], k == 2 ? n / 2 : n, lv, k == 0 ? -1 : 0, clubs, k);
        });
        for (String o : out) System.out.print(o);
    }
    static String run(String name, int n, int lv, int human, List<Club> cl, int bot) {
        float[] s = new float[24];
        long t0 = System.nanoTime();
        long steps = 0;
        float[] third = new float[8];
        for (int i = 0; i < n; i++) {
            MatchConfig c = new MatchConfig();
            c.home = cl.get(10 + i % 10); c.away = cl.get(10 + (i * 3 + 1) % 10);
            if (c.home == c.away) c.away = cl.get(20);
            c.human = human; c.level = lv; c.seed = i * 77 + 5; c.knockout = i % 3 == 0;
            Match m = new Match(c);
            Bot b = bot == 0 ? null : new Bot(m, bot, i);
            int k = 0;
            float[] ph = new float[8];
            while (!m.over()) {
                m.step(b == null ? null : b.pad());
                ph[m.phase]++;
                if (m.phase == Match.PLAY) third[U.clampi((int) ((m.ball.x + 40) / 80 * 8), 0, 7)]++;
                if (m.phase == Match.HALFTIME && m.phaseT > 0.1f) m.resume();
                m.events.clear();
                if (++k > 120 * 900) { System.out.println("STUCK phase=" + m.phase + " seed " + c.seed + " period " + m.period); break; }
                if (Float.isNaN(m.ball.x) || Float.isNaN(m.ball.y)) throw new RuntimeException("NaN ball");
            }
            steps += k;
            Team h = m.teams[0], w = m.teams[1];
            float[] v = {h.score, w.score, h.shots, w.shots, h.onTarget, w.onTarget, 100 * h.possession / (h.possession + w.possession),
                100f * h.passesDone / Math.max(1, h.passes), 100f * w.passesDone / Math.max(1, w.passes), h.passes, w.passes, h.tackles, w.tackles,
                h.corners + w.corners, h.fouls + w.fouls, h.yellows + w.yellows, h.reds + w.reds, h.saves + w.saves, k / 120f,
                m.winner() == 0 ? 100 : 0, m.winner() < 0 ? 100 : 0, ph[Match.DEAD] / 120 + ph[Match.RESTART] / 120, m.period == 3 ? 1 : 0};
            for (int j = 0; j < v.length; j++) s[j] += v[j] / n;
        }
        return String.format("%-18s goals %.2f-%.2f shots %.1f-%.1f onT %.1f-%.1f poss %.0f pass%% %.0f/%.0f (%.0f/%.0f) tkl %.0f/%.0f cor %.1f foul %.1f Y %.2f R %.2f sav %.1f real %.0fs win %.0f draw %.0f dead %.0fs  %.1fus/step zones %s%n",
            name, s[0], s[1], s[2], s[3], s[4], s[5], s[6], s[7], s[8], s[9], s[10], s[11], s[12], s[13], s[14], s[15], s[16], s[17], s[18], s[19], s[20], s[21], (System.nanoTime() - t0) / 1000.0 / steps, zones(third));
    }
    static String zones(float[] t) {
        float q = 0; for (float f : t) q += f;
        StringBuilder b = new StringBuilder();
        for (float f : t) b.append(Math.round(100 * f / q)).append(' ');
        return b.toString();
    }
}
