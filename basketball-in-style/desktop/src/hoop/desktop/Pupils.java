package hoop.desktop;

import hoop.M;
import hoop.game.Road;
import hoop.sim.*;

/**
 * Stand-ins for people of different kinds, playing every stop of the road: Pupils [games a stop] [kind...].
 * tapper: thumbs anywhere. rush: always runs at the hoop. lazy: always throws from where the ball comes. bomb: always the nearest high number.
 * faker: fakes every time, then runs. plan: follows the coach with unsteady hands. sharp: the same with good hands. grabby: throws at once and presses Steal all the time.
 */
public final class Pupils {
    static final String[] KINDS = {"tapper", "rush", "lazy", "bomb", "faker", "plan", "sharp", "grabby"};

    static final class Hand {
        final int kind;
        final float shaky, lag;
        int seed, n;
        float t, until, letAt, way = 1, mode;
        boolean down, wasMine;

        Hand(int kind, int seed) { this.kind = kind; this.seed = seed; shaky = kind == 6 ? .032f : kind == 0 ? .2f : .058f; lag = kind == 6 ? .20f : .30f; }

        float r() { return M.hash(seed * 7919 + n++, 5); }

        /** One step of wishes for the person's player. */
        void step(Match g, Man m, float dt) {
            t += dt;
            boolean mine = g.handler() == m;
            if (mine != wasMine) { wasMine = mine; t = 0; until = .25f + .3f * r(); mode = 0; if (down) { down = false; m.letGo = true; } }
            m.hold = down;
            if (kind == 0) { tap(g, m, dt); return; }
            if (g.phase != Match.LIVE) { if (down) { down = false; m.letGo = true; m.hold = false; } return; }
            if (mine) attack(g, m); else defend(g, m);
        }

        void tap(Match g, Man m, float dt) {
            // A thumb that wanders, the other drums on the pad; mostly towards the hoop, as anybody would try.
            if (t > until) { t = 0; until = .3f + .7f * r(); way = r() * 6.28f; mode = r(); }
            if (mode < .75f) { m.mx = M.sin(way); m.mz = M.cos(way); if (mode < .4f) { float d = Court.toHoop(m.x, m.z); m.mx = -m.x / d; m.mz = (Court.HOOP_Z - m.z) / d; } }
            if (!down && r() < dt * 1.6f) { down = true; m.press = true; letAt = .05f + .8f * r(); mode = 1; t = 0; }
            else if (down) { letAt -= dt; if (letAt < 0) { down = false; m.letGo = true; m.hold = false; } }
            if (r() < dt * .5f) m.steal = true;
        }

        void go(Man m, float x, float z) { float dx = x - m.x, dz = z - m.z, l = M.len(dx, dz); m.mx = l < .12f ? 0 : dx / l; m.mz = l < .12f ? 0 : dz / l; }

        void up(Man m, float ideal) { down = true; m.press = true; m.hold = true; letAt = ideal + (r() + r() - 1) * 2.4f * shaky; }

        void attack(Match g, Man m) {
            Man d = g.men[g.side + indexOf(g, m)];
            for (int i = 0; i < g.side; i++) { Man o = g.men[g.side + i]; if (M.len(o.x - m.x, o.z - m.z) < M.len(d.x - m.x, d.z - m.z)) d = o; }
            if (down) {
                if (m.t >= letAt || !m.raising()) { down = false; m.hold = false; m.letGo = true; }
                return;
            }
            if (m.raising()) return;
            float dist = Court.toHoop(m.x, m.z), gap = M.len(d.x - m.x, d.z - m.z), room = g.room(m);
            if (g.mustClear) { float a = Court.angle(m.x, m.z) + (m.x > d.x ? .3f : -.3f); a = M.clamp(a, -1, 1); go(m, M.sin(a) * 7.2f, Court.HOOP_Z + M.cos(a) * 7.2f); t = 0; return; }
            if (t < until) return;
            boolean close = g.closeIn(m);
            if (kind == 1) { go(m, 0, Court.HOOP_Z + .4f); if (dist < 2.3f) { up(m, .56f); } return; }
            if (kind == 2 || kind == 7) { up(m, close ? .56f : .47f); return; }
            if (kind == 3) {
                Court.Sheet b = best(g, m, d, 9);
                go(m, b.x, b.z);
                if (g.court.at(m.x, m.z) == b && m.speed() < 3.5f) up(m, .47f);
                return;
            }
            if (kind == 4) {
                if (mode == 0) { down = true; m.press = true; m.hold = true; letAt = .06f; mode = 1; until = t + .45f; return; }
                go(m, d.x > m.x ? d.x - 1.4f : d.x + 1.4f, Court.HOOP_Z);
                if (Match2.behind(d, m) || dist < 3) go(m, 0, Court.HOOP_Z + .4f);
                if (dist < 2.3f) up(m, .56f);
                return;
            }
            // Follows the coach: space means throw, from a high number; close means go past, or fake somebody who jumps.
            Court.Sheet s = g.court.at(m.x, m.z);
            if (g.side > 1 && m.had > .6f) {
                Man f = null;
                float most = Math.max(.35f, room) * s.value;
                for (int i = 0; i < g.side; i++) { Man o = g.men[i]; float w = g.room(o) * g.court.at(o.x, o.z).value; if (o != m && !o.busy() && w > most * 1.25f && Match2.lane(g, m, o) > .9f) { most = w; f = o; } }
                if (f != null) { m.pass = true; m.passTo = f; until = t + .3f; return; }
            }
            if (close && dist < 2.2f) { up(m, .56f); return; }
            if (room > .62f && s.value >= 2 && m.speed() < 3) { up(m, .47f); return; }
            if (mode == 0) { mode = gap < 1.7f && d.trust > .5f && r() < .5f ? 2 : r() < .55f ? 3 : 4; way = r() < .5f ? -1 : 1; if (mode == 2) { down = true; m.press = true; m.hold = true; letAt = .06f; until = t + .45f; return; } }
            if (mode == 3) {
                Court.Sheet b = best(g, m, d, 4);
                go(m, b.x, b.z);
                if (M.len(b.x - m.x, b.z - m.z) < .5f) { if (room > .5f && b.value > 1) up(m, .47f); else mode = 4; }
                if (t > 3) mode = 4;
                return;
            }
            if (mode == 4) { m.mx = way; m.mz = -.2f; if (t > until + .45f) { way = -way; mode = 5; } if (M.hash(seed, n) < 0) mode = 5; return; }
            if (!Match2.behind(d, m) && dist > 2.6f && t < until + 1.3f) go(m, d.x + way * 1.4f, d.z - .3f);
            else go(m, 0, Court.HOOP_Z + .4f);
            if (t > 3.2f) { t = until; mode = 0; }
            if (m.had > 9) up(m, close ? .56f : .47f);
        }

        Court.Sheet best(Match g, Man m, Man d, float most) {
            Court.Sheet b = g.court.at(m.x, m.z);
            float w = -9;
            for (Court.Sheet s : g.court.sheets) { float l = M.len(s.x - m.x, s.z - m.z), v = s.value * (kind == 3 ? 1 : 1 - .05f * Court.toHoop(s.x, s.z)) - .12f * l + (kind == 3 ? 0 : .05f * M.len(s.x - d.x, s.z - d.z)); if (l < most && v > w) { w = v; b = s; } }
            return b;
        }

        float since;

        void defend(Match g, Man m) {
            if (kind == 7) { since += 1 / 60f; Man o = g.handler(); if (o != null && o.team != m.team && M.len(o.x - m.x, o.z - m.z) < 1.4f && since > .45f + .3f * r()) { m.steal = true; since = 0; } }
            if (down) { down = false; m.hold = false; m.letGo = true; }
            Man h = g.handler();
            if (h == null) {
                Ball b = g.ball;
                float x = b.x + b.vx * .25f, z = b.z + b.vz * .25f;
                go(m, x, Math.max(1, z));
                if (b.vy < 1 && b.y < 3.2f && b.y > 2.2f && M.len(x - m.x, z - m.z) < .8f && r() < .1f) { m.press = true; }
                return;
            }
            if (h.team == m.team) return;
            float d = Court.toHoop(h.x, h.z), ux = -h.x / d, uz = (Court.HOOP_Z - h.z) / d, off = Math.min(d - .2f, kind >= 5 ? .95f : 1.4f), late = lag;
            go(m, h.x - h.vx * late * .5f + ux * off, h.z - h.vz * late * .5f + uz * off);
            float l = M.len(h.x - m.x, h.z - m.z);
            // The careful wait until the feet leave the floor.
            boolean up = kind >= 5 ? h.inAir() || h.state == Man.LAYUP && h.t > .2f : h.raising();
            if (up && l < 1.7f && h.t > .1f && !m.busy()) { if (mode < 1) { mode = 1; until = t + (kind >= 5 ? lag * .4f : lag * .5f) * (.5f + r()); } else if (t > until) { m.press = true; mode = 0; } }
            else if (kind >= 5 && l < 1.1f && h.state == Man.FREE && g.ball.y < .8f && r() < .012f) m.steal = true;
        }

        static int indexOf(Match g, Man m) { for (int i = 0; i < g.side; i++) if (g.men[i] == m) return i; return 0; }
    }

    static final class Match2 {
        static boolean behind(Man a, Man b) { return Court.toHoop(b.x, b.z) < Court.toHoop(a.x, a.z) - .25f; }
        static float lane(Match g, Man from, Man to) {
            float dx = to.x - from.x, dz = to.z - from.z, l = Math.max(.1f, M.len(dx, dz)), best = 9;
            for (int i = g.side; i < g.side * 2; i++) { Man o = g.men[i]; float a = M.clamp(((o.x - from.x) * dx + (o.z - from.z) * dz) / l, .4f, l); best = Math.min(best, M.len(from.x + dx / l * a - o.x, from.z + dz / l * a - o.z)); }
            return best;
        }
    }

    /** Gives the person whoever matters: our player with the ball, or the one guarding theirs. */
    static Man chosen(Match g, Man now) {
        Man h = g.handler();
        if (g.ball.state == Ball.PASSED) h = g.ball.by;
        if (h == null || g.side == 1) return now;
        return h.team == 0 ? h : h.mark == null || h.mark.team != 0 ? now : h.mark;
    }

    static int[] play(Road.Stop s, int kind, int seed, float[] sum) {
        float level = Road.level(s.n, 0);
        Man[] ours = Road.mates(s.side, level);
        Match g = Road.match(s, ours, 0, seed & 1, level);
        for (int i = 0; i < s.side; i++) g.men[g.side + i].brain.seed(seed * 13 + i);
        Hand h = new Hand(kind, seed);
        Man me = ours[0];
        while (g.phase != Match.OVER && g.clock < 600) {
            Man c = chosen(g, me);
            if (c != me) { me.person = false; c.person = true; me = c; }
            h.step(g, me, Match.DT);
            g.step();
            for (Event e : g.events) {
                if (e.what == Event.SCORE && e.who.team == 0) { sum[10 + e.why]++; sum[0]++; }
                if (e.what == Event.SCORE && e.who.team == 1) { sum[25 + e.why]++; sum[1]++; }
                if (e.what == Event.SHOT && e.who.team == 0) sum[2]++;
                if (e.what == Event.SHOT && e.who.team == 1) sum[3]++;
                if (e.what == Event.BLOCK) sum[4 + e.who.team]++;
                if (e.what == Event.REACHED) sum[22 + e.who.team]++;
                if (e.what == Event.STEAL) sum[6 + e.who.team]++;
            }
            g.events.clear();
        }
        sum[8] += g.clock;
        return g.score;
    }

    public static void main(String[] a) {
        int games = a.length > 0 ? Integer.parseInt(a[0]) : 20;
        boolean[] on = new boolean[KINDS.length];
        for (int i = 0; i < on.length; i++) on[i] = a.length < 2;
        for (int i = 1; i < a.length; i++) for (int k = 0; k < KINDS.length; k++) if (a[i].equals(KINDS[k])) on[k] = true;
        float[][] sums = new float[KINDS.length][40];
        int[][] won = new int[KINDS.length][Road.COUNT];
        java.util.stream.IntStream.range(0, KINDS.length * Road.COUNT).parallel().forEach(i -> {
            int k = i % KINDS.length, n = i / KINDS.length;
            if (!on[k]) return;
            float[] sum = new float[40];
            for (int j = 0; j < games; j++) { int[] sc = play(Road.STOPS[n], k, j * 31 + n * 7 + 1, sum); if (sc[0] >= Road.STOPS[n].target) won[k][n]++; }
            synchronized (sums) { for (int j = 0; j < 40; j++) sums[k][j] += sum[j]; }
        });
        System.out.print("stop    ");
        for (int n = 0; n < Road.COUNT; n++) System.out.printf("%3d", n + 1);
        System.out.println();
        for (int k = 0; k < KINDS.length; k++) {
            if (!on[k]) continue;
            System.out.printf("%-8s", KINDS[k]);
            int all = 0;
            for (int n = 0; n < Road.COUNT; n++) { System.out.printf("%3d", won[k][n] * 10 / games); all += won[k][n]; }
            float g = games * Road.COUNT;
            float[] s = sums[k];
            System.out.printf("  %2d%%  %.0f s  in %.1f/%.1f of %.1f/%.1f  blocks %.1f/%.1f steals %.1f/%.1f of %.1f/%.1f%n", all * 100 / (games * Road.COUNT), s[8] / g, s[0] / g, s[1] / g, s[2] / g, s[3] / g, s[4] / g, s[5] / g, s[6] / g, s[7] / g, s[22] / g, s[23] / g);
            System.out.print("   ours:");
            for (int w = 0; w < 8; w++) System.out.printf(" %s %.1f,", Why.OURS[w], s[10 + w] / g);
            System.out.print("\n   theirs:");
            for (int w = 0; w < 8; w++) System.out.printf(" %s %.1f,", Why.THEIRS[w], s[25 + w] / g);
            System.out.println();
        }
    }
}
