package hoop.desktop;

import hoop.M;
import hoop.game.Coach;
import hoop.sim.*;

/** Test pupils in the coach's lessons: Lessons [goes]. right does the idea slowly, wrong does the usual mistake, nothing only looks, wild taps anywhere. */
public final class Lessons {
    static final String[] KINDS = {"right", "wrong", "nothing", "wild"};

    public static void main(String[] a) {
        Desk.files();
        int goes = a.length > 0 ? Integer.parseInt(a[0]) : 12;
        for (int l = 0; l < Coach.COUNT; l++) {
            StringBuilder o = new StringBuilder(String.format("%-14s", Coach.TITLES[l]));
            for (int kind = 0; kind < 4; kind++) {
                float stars = 0, time = 0;
                java.util.TreeMap<String, Integer> said = new java.util.TreeMap<String, Integer>();
                for (int n = 0; n < goes; n++) {
                    Coach c = new Coach(l);
                    Match g = c.g;
                    Man me = g.men[0];
                    me.person = true;
                    Pupils.Hand h = new Pupils.Hand(kind == 3 ? 0 : 5, n * 31 + l + 1);
                    float t = 0, mark = 0;
                    boolean flag = false;
                    
                    while (!c.done && t < 90) {
                        me.mx = me.mz = 0;
                        me.press = me.letGo = me.steal = me.pass = false;
                        if (kind == 3) h.step(g, me, 1 / 60f);
                        else if (kind < 2) act(l, kind == 0, g, me, h);
                        float dt = 1 / 60f * c.slow;
                        g.step(dt);
                        for (Event e : g.events) c.event(e, me);
                        g.events.clear();
                        c.step(me, dt, 1 / 60f);
                        if (c.wordT < dt * 1.5f) said.merge(c.word, 1, Integer::sum);
                        t += 1 / 60f;
                        if (a.length > 1 && l == Integer.parseInt(a[1]) && kind == 0 && n == 0 && (int) (t * 5) != (int) ((t - 1 / 60f) * 5) && t < 12) System.out.printf("%.1f me %.1f %.1f they %.1f %.1f room %.2f state %d %s%n", t, me.x, me.z, g.men[g.side].x, g.men[g.side].z, g.room(g.men[g.side]), g.men[g.side].state, c.word);
                    }
                    stars += c.got;
                    time += t;
                }
                o.append(String.format("  %s %.1f stars %2.0f s", KINDS[kind], stars / goes, time / goes));
                if (kind < 2) o.append(" ").append(said);
            }
            System.out.println(o);
        }
    }

    static float since;

    static void act(int l, boolean right, Match g, Man m, Pupils.Hand h) {
        float dt = 1 / 60f;
        boolean mine = g.handler() == m;
        Man d = g.men[g.side];
        if (mine != h.wasMine) { h.wasMine = mine; h.t = 0; h.mode = 0; h.until = .5f + .4f * h.r(); if (h.down) { h.down = false; m.letGo = true; } h.way = h.r() < .5f ? -1 : 1; }
        h.t += dt;
        m.hold = h.down;
        if (h.down) { if (m.t >= h.letAt || !m.raising() && !m.press) { h.down = false; m.hold = false; m.letGo = true; } return; }
        if (g.phase != Match.LIVE) return;
        float hoop = Court.toHoop(m.x, m.z);
        if (mine) {
            if (h.t < h.until) return;
            if (m.raising()) return;
            if (!right) { if (l == Coach.CROSS || l == Coach.FAKE) { h.go(m, 0, Court.HOOP_Z); if (hoop < 2.3f) h.up(m, .56f); } else h.up(m, l == Coach.SPACE ? .15f : .49f); return; }
            switch (l) {
                case Coach.SPACE: h.up(m, .49f); break;
                case Coach.PAST: if (h.t < h.until + .5f) h.go(m, d.x + h.way * 1.5f, d.z); else h.go(m, 0, Court.HOOP_Z + .4f); if (hoop < 2.2f) h.up(m, .56f); break;
                case Coach.BIG: Court.Sheet b = null; for (Court.Sheet s : g.court.sheets) if (s.value >= 3 && (b == null || M.len(s.x - m.x, s.z - m.z) < M.len(b.x - m.x, b.z - m.z))) b = s; if (b == null || b == g.court.at(m.x, m.z)) h.up(m, .49f); else h.go(m, b.x, b.z); break;
                case Coach.FAKE: if (h.mode == 0) { h.mode = 1; h.up(m, .07f); h.until = h.t + .5f; } else { if (h.t < h.until + .5f) h.go(m, d.x + h.way * 1.5f, d.z); else h.go(m, 0, Court.HOOP_Z + .4f); if (hoop < 2.4f) h.up(m, .56f); } break;
                case Coach.OUT: h.go(m, m.x * 1.2f, 9); break;
                case Coach.CROSS: float q = (h.t - h.until) % 1.5f; m.mx = q < .7f ? h.way : -h.way; m.mz = -.3f; break;
                case Coach.PASS: m.pass = true; m.passTo = g.men[1]; h.until = h.t + 1; break;
                default:
            }
            return;
        }
        Man o = g.handler();
        if (o == null || o.team == 0) { if (l == Coach.OUT || right) h.go(m, g.ball.x, Math.max(1, g.ball.z)); return; }
        float len = M.len(o.x - m.x, o.z - m.z), dd = Court.toHoop(o.x, o.z), ux = -o.x / dd, uz = (Court.HOOP_Z - o.z) / dd;
        if (l == Coach.GUARD) { if (right) h.go(m, o.x + ux * .8f, o.z + uz * .8f); return; }
        if (l == Coach.WAIT) { h.go(m, o.x + ux, o.z + uz); if (len < 1.8f && !m.busy() && (right ? o.inAir() : o.raising()) && o.t > .1f) m.press = true; return; }
        if (l == Coach.STEAL) { if (right) h.go(m, o.x + ux * .8f, o.z + uz * .8f); since -= dt; if (since < 0 && (right ? len < 1.15f && M.len(g.ball.x - m.x, g.ball.z - m.z) < M.len(o.x - m.x, o.z - m.z) - .05f : true)) { m.steal = true; since = .7f; } return; }
        h.go(m, o.x + ux, o.z + uz);
    }
}
