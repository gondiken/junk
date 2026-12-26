package kickabout.test;

import kickabout.*;
import kickabout.sim.*;

/** Stands in for a person: plays only through the stick and buttons, with human-like delays. Kind 2 never touches the screen. */
public final class Bot {
    final Match m; final Pad pad = new Pad(); final Rng r; final int kind;
    float next, hold; int act;
    public Bot(Match m, int kind, long seed) { this.m = m; this.kind = kind; r = new Rng(seed + 99); }
    public Pad pad() {
        m.setPad(pad);
        if (kind == 2) {
            // Even an idle person has to take their own restarts eventually: tap pass once in a while.
            boolean need = (m.phase == Match.RESTART || m.phase == Match.PENALTY) && m.restartSide == m.cfg.human && m.phaseT > 1.5f;
            pad.pass = need && ((int) (m.phaseT * 4)) % 2 == 0;
            return pad;
        }
        float dt = Match.DT;
        next -= dt;
        if (act != 0) {
            hold -= dt;
            if (hold <= 0) { act = 0; pad.pass = pad.shoot = false; }
        }
        Player c = m.controlled;
        if (c == null) return pad;
        if (next > 0) return pad;
        next = 0.22f + r.f() * 0.12f; // decision interval of a relaxed player
        if (m.phase == Match.PENALTY) {
            pad.mx = r.range(-1, 1); pad.mz = r.range(-1, 1);
            if (m.restartSide == m.cfg.human && !m.penStruck && act == 0 && m.phaseT > 0.8f) { act = 1; pad.shoot = true; hold = r.range(0.3f, 0.7f); }
            return pad;
        }
        Team t = m.human();
        if (m.attacking()) {
            float gx = t.dir * Pitch.HL, dx = gx - c.x, dz = -c.z, d = U.len(dx, dz);
            float near = 99; Player no = null;
            for (Player o : m.teams[1 - t.side].p) if (!o.off) { float q = U.dist(o.x, o.z, c.x, c.z); if (q < near && (o.x - c.x) * t.dir > -0.5f) { near = q; no = o; } }
            pad.mx = dx / d; pad.mz = dz / d * 0.5f;
            if (no != null && near < 4) pad.mz += no.z > c.z ? -0.8f : 0.8f;
            pad.sprint = near > 5;
            if (m.owner == c && act == 0) {
                if (d < 15) { act = 2; pad.shoot = true; hold = r.range(0.2f, 0.6f); pad.mz = r.chance(0.5f) ? 0.8f : -0.8f; pad.mx = 0.6f * t.dir; }
                else if (near < 3.2f || r.chance(0.10f)) {
                    act = 1; pad.pass = true; hold = r.chance(0.2f) ? 0.4f : 0.1f;
                    Player b = null; float bs = -99;
                    for (Player q : t.p) if (q != c && !q.off) { float e = U.dist(q.x, q.z, c.x, c.z); if (e > 22 || e < 3) continue; float s = (q.x - c.x) * t.dir * 0.3f + r.f() * 6 - Math.abs(e - 10) * 0.3f; if (s > bs) { bs = s; b = q; } }
                    if (b != null) { float e = U.dist(b.x, b.z, c.x, c.z); pad.mx = (b.x - c.x) / e; pad.mz = (b.z - c.z) / e; }
                } else if (m.phase == Match.RESTART) { act = 1; pad.pass = true; hold = 0.1f; }
            } else if (m.phase == Match.RESTART && act == 0) { act = 1; pad.pass = true; hold = 0.1f; }
        } else {
            float dx = m.ball.x + m.ball.vx * 0.2f - c.x - t.dir * 0.5f, dz = m.ball.z + m.ball.vz * 0.2f - c.z, d = U.len(dx, dz) + 0.01f;
            pad.mx = dx / d; pad.mz = dz / d; pad.sprint = d > 3;
            if (act == 0 && d < 1.8f && r.chance(0.06f)) { act = 2; pad.shoot = true; hold = 0.08f; }
            if (act == 0 && d > 12 && r.chance(0.3f)) { act = 1; pad.pass = true; hold = 0.08f; }
        }
        return pad;
    }
}
