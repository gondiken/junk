package kickabout.test;

import java.util.stream.IntStream;
import kickabout.*;
import kickabout.data.*;
import kickabout.sim.*;

/** Does following the coach win matches? One pair of thumbs plays the Road with and without each of the coach's ideas. */
public final class PlanTest {
    /** The coach's ideas. PASS: to a free player when pressed. HIGH: over a blocked line. CORNER: shoot away from the keeper. SIDE: defend from the goal side. WAIT: only slide when the ball runs loose. */
    static final int PASS = 1, HIGH = 2, CORNER = 4, SIDE = 8, WAIT = 16, ALL = 31;

    static final class Planner {
        final Match m; final int plan; final Rng r; final Pad pad = new Pad();
        float next, hold; int act;
        Planner(Match m, int plan, long seed) { this.m = m; this.plan = plan; r = new Rng(seed + 7); }
        boolean has(int f) { return (plan & f) != 0; }
        void to(float x, float z) { float d = U.len(x, z) + 1e-3f; pad.mx = x / d; pad.mz = z / d; }
        Pad pad() {
            m.setPad(pad);
            next -= Match.DT;
            if (act != 0) { hold -= Match.DT; if (hold <= 0) { act = 0; pad.pass = pad.shoot = false; } }
            Player c = m.controlled;
            if (c == null || next > 0) return pad;
            next = 0.2f + r.f() * 0.14f;
            if (m.phase == Match.PENALTY) {
                pad.mx = r.range(-1, 1); pad.mz = r.range(-1, 1);
                if (m.restartSide == 0 && !m.penStruck && act == 0 && m.phaseT > 0.8f) { act = 1; pad.shoot = true; hold = r.range(0.3f, 0.7f); }
                return pad;
            }
            if (act != 0) return pad;
            if (m.attacking()) attack(c); else defend(c);
            return pad;
        }
        void attack(Player c) {
            float gx = Pitch.HL - c.x, d = U.len(gx, c.z), near = 99; Player no = null;
            for (Player o : m.teams[1].p) if (!o.off) { float q = U.dist(o.x, o.z, c.x, c.z); if (q < near && o.x - c.x > -0.7f) { near = q; no = o; } }
            to(gx, -c.z * 0.6f);
            if (no != null && near < 4) pad.mz += no.z > c.z ? -0.8f : 0.8f;
            pad.sprint = near > 5;
            boolean restart = m.phase == Match.RESTART;
            if (m.owner != c && !restart) return;
            if (!restart && d < 15 && c.x < Pitch.HL - 1.5f) {
                float kz = m.teams[1].p[0].z;
                float side = has(CORNER) ? (kz > c.z * 0.15f ? -1 : 1) : r.chance(0.5f) ? 1 : -1;
                pad.mx = 0.6f; pad.mz = side * 0.8f; act = 2; pad.shoot = true; hold = has(CORNER) ? r.range(0.25f, 0.5f) : r.range(0.05f, 0.8f); return;
            }
            if (restart || near < 4.2f && (has(PASS) || r.chance(0.35f))) {
                Player b = null; float bs = -99; boolean high = false;
                for (Player q : m.teams[0].p) if (q != c && !q.off && !q.keeper()) {
                    float e = U.dist(q.x, q.z, c.x, c.z); if (e < 4 || e > 26) continue;
                    if (!has(PASS)) { float s = r.f() - e * 0.03f; if (s > bs) { bs = s; b = q; } continue; }
                    boolean open = m.open(c, q);
                    float s = (q.x - c.x) * 0.10f - Math.abs(e - 10) * 0.05f + (open ? 2 : 0) + r.f() * 0.5f;
                    boolean h = !open && has(HIGH) && e > 11 && m.space(q) > 3.5f;
                    if (h) s += 1.1f;
                    if (s > bs) { bs = s; b = q; high = h; }
                }
                if (b != null && (restart || !has(PASS) || bs > 0.8f || near < 2)) { to(b.x + b.vx * 0.3f - c.x, b.z + b.vz * 0.3f - c.z); act = 1; pad.pass = true; hold = high ? U.clamp(0.2f + (U.dist(b.x, b.z, c.x, c.z) - 14) / 24 * 0.48f, 0.27f, 0.6f) : 0.09f; }
            }
        }
        void defend(Player c) {
            float bx = m.ball.x + m.ball.vx * 0.25f, bz = m.ball.z + m.ball.vz * 0.25f;
            if (has(SIDE)) { float a = U.atan2(-bz, -Pitch.HL - bx), g = U.dist(c.x, c.z, bx, bz) > 2.5f ? 1.6f : 0.2f; bx += U.cos(a) * g; bz += U.sin(a) * g; }
            to(bx - c.x, bz - c.z);
            float d = U.dist(m.ball.x, m.ball.z, c.x, c.z);
            pad.sprint = d > 3;
            if (d > 10 && r.chance(0.3f)) { act = 1; pad.pass = true; hold = 0.08f; }
            if (d < 2.4f && c.free()) {
                boolean loose = m.owner != null && U.dist(m.owner.x, m.owner.z, m.ball.x, m.ball.z) > 0.95f;
                if (has(WAIT) ? loose && r.chance(0.35f) : r.chance(0.35f)) { act = 2; pad.shoot = true; hold = 0.08f; }
            }
        }
    }

    static String line(String name, int plan, int n) {
        StringBuilder b = new StringBuilder(String.format("%-14s", name));
        for (int i : new int[]{0, 11, 22, 33, 39}) {
            final int at = i; final float[] s = new float[4];
            IntStream.range(0, n).parallel().forEach(k -> {
                MatchConfig c = new MatchConfig(); Book book = new Book(); book.own = Clubs.own();
                Road w = new Road(); for (int j = 0; j < at; j++) { Gear g = w.win(j); w.worn[g.kind] = g.index; }
                c.home = Clubs.own().copy(); w.dress(c.home); c.away = book.get(Road.opponent(at)).copy();
                c.level = 1; c.grade = Road.grade(at, 1); c.knockout = true; c.seed = k * 91 + at;
                Match m = new Match(c); Planner p = new Planner(m, plan, k);
                while (!m.over()) { m.step(p.pad()); m.events.clear(); if (m.phase == Match.HALFTIME && m.phaseT > 0.05f) m.resume(); }
                synchronized (s) { if (m.winner() == 0) s[0]++; s[1] += m.teams[0].score; s[2] += m.teams[1].score; }
            });
            b.append(String.format("  %2d: %3.0f%% %.1f-%.1f", at + 1, 100 * s[0] / n, s[1] / n, s[2] / n));
        }
        return b.toString();
    }

    public static void main(String[] a) {
        int n = a.length > 0 ? Integer.parseInt(a[0]) : 80;
        System.out.println(line("nothing", 0, n));
        System.out.println(line("everything", ALL, n));
        String[] names = {"PASS", "HIGH", "CORNER", "SIDE", "WAIT"};
        for (int i = 0; i < 5; i++) System.out.println(line("without " + names[i], ALL & ~(1 << i), n));
        if (a.length > 1) for (int i = 0; i < 5; i++) System.out.println(line("only " + names[i], 1 << i, n));
    }
}
