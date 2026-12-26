package kickabout.test;

import java.util.*;
import kickabout.*;
import kickabout.data.*;
import kickabout.sim.*;

/** The coach's lessons, taken by different pupils: only the idea may work, and none may stall. */
public final class DrillTest {
    static final String[] WHO = {"follows", "slow", "idle", "runs at it", "taps all", "wrong"};

    public static void main(String[] a) {
        boolean ok = true;
        for (int id = 0; id < Watch.IDEAS; id++) for (int who = 0; who < WHO.length; who++) {
            int good = 0, bad = 0, done = 0; float time = 0; Map<String, Integer> said = new TreeMap<>();
            final int n = 40;
            for (int k = 0; k < n; k++) {
                Match m = match(id, k); Drill d = m.drill; Pad p = new Pad(); Rng r = new Rng(k + 5);
                m.setPad(p);
                float next = 0, hold = 0, real = 0; int b = -1, seen = 0; float[] h = new float[4]; int last = Drill.TRY;
                while (!d.over) {
                    float dt = Match.DT / d.slow(); real += dt; next -= dt; hold -= dt;
                    if (real > Drill.LIMIT + 15) throw new RuntimeException("FAILED: lesson " + id + " stalls for " + WHO[who]);
                    if (hold <= 0 && b >= 0) { p.pass = p.shoot = false; b = -1; }
                    if (d.state != Drill.TRY) { p.mx = p.mz = 0; p.sprint = false; next = who == 1 ? 0.9f : 0.35f; }
                    else if (next <= 0 && b < 0) {
                        next = who == 1 ? 1f : 0.5f;
                        boolean on = d.hint(h);
                        if (who < 2 && on) { p.mx = h[0]; p.mz = h[1]; p.sprint = h[2] == 2; if (h[2] == 0) { p.pass = true; b = 0; hold = h[3] * (who == 1 ? 1.15f : 1); } if (h[2] == 1) { p.shoot = true; b = 1; hold = h[3]; } }
                        if (who == 3) { boolean at = m.attacking(); float x = at ? 1 : m.ball.x - m.controlled.x, z = at ? 0 : m.ball.z - m.controlled.z, l = U.len(x, z) + 1e-3f; p.mx = x / l; p.mz = z / l; p.sprint = true; }
                        if (who == 4) { b = r.i(2); if (b == 0) p.pass = true; else p.shoot = true; hold = 0.1f; float t = r.range(-3, 3); p.mx = U.cos(t); p.mz = U.sin(t); }
                        if (who == 5 && on) { p.mx = h[0]; p.mz = id == Watch.OVER ? h[1] : -h[1]; if (id == Watch.OVER || id == Watch.FREE || id == Watch.CORNER) { b = id == Watch.CORNER ? 1 : 0; if (b == 1) p.shoot = true; else p.pass = true; hold = 0.1f; } else if (id == Watch.RUN) { if (h[2] == 0) p.sprint = true; else { p.pass = true; b = 0; hold = 0.1f; p.mz = 0.7f; } } else if (id == Watch.SLIDE && !d.second) { p.mx = h[0]; p.mz = h[1]; p.shoot = true; b = 1; hold = 0.1f; } else { p.mx = m.ball.x - m.controlled.x; p.mz = m.ball.z - m.controlled.z; } }
                    }
                    m.step(p); m.events.clear();
                    if (d.state != last) { if (d.state == Drill.GOOD) good++; else if (d.state == Drill.BAD) bad++; if (d.state != Drill.TRY) said.merge(d.said, 1, Integer::sum); last = d.state; }
                }
                time += real; if (d.goods >= 3) done++;
            }
            System.out.printf("%-22s %-10s learnt %3d%%  good %3d bad %3d  %4.0f s  %s%n", Drill.TITLE[id], WHO[who], 100 * done / n, good, bad, time / n, said);
            if (who < 2 && done < n * 0.95f) ok = false;
        }
        if (!ok) throw new RuntimeException("FAILED: a pupil who does as shown must finish");
    }

    static Match match(int id, long seed) {
        MatchConfig c = new MatchConfig(); c.home = Clubs.own(); c.away = Clubs.clubs().get(5).copy();
        c.drill = id; c.practice = true; c.autoSwitch = false; c.fouls = false; c.level = 2; c.seed = seed * 31 + 1;
        return new Match(c);
    }
}
