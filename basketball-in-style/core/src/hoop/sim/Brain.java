package hoop.sim;

import hoop.M;

/** Plays for a computer player with the same wishes a person has: a direction and the buttons. It sees others a moment late. */
public final class Brain {
    private static final int LOOK = 0, GO = 1, DRIVE = 2, JUKE = 3, UP = 4;
    private final Man m;
    private int plan, count, shots;
    private float t, wait, spotX, spotZ, way = 1, letAt, react, guardWay;
    private Court.Sheet want;
    private boolean fake, saw;
    /** Off the ball: where to stand, and until when. */
    private float freeX, freeZ, freeT;
    /** For lessons: does as told instead of thinking. */
    public int order;
    /** Orders for lessons: stand off, stay close, jump at any raised ball, stand still. */
    public static final int NONE = 0, STAND_OFF = 1, STAY_CLOSE = 2, BITE = 3, STILL = 4, SHOOT_WHEN_OPEN = 5, FAKE_THEN_GO = 6, SWITCH = 7;

    Brain(Man m) { this.m = m; }

    void fresh() {
        plan = LOOK;
        t = 0;
        wait = (.25f + .3f * M.hash(m.id * 7 + m.team, count++)) * (1 + Math.max(0, m.shaky - .115f) * 60);
        fake = false;
        react = 0;
        saw = false;
        freeT = 0;
    }

    void shot() { shots++; }

    /** Another hand, so that no two matches run alike. */
    public void seed(int s) { count = shots = Math.abs(s * 37) % 9000; }

    void think(Match g, float dt) {
        t += dt;
        m.mx = m.mz = 0;
        Man h = g.handler();
        if (order == STILL) return;
        if (order == SWITCH && h == m) { m.sideTo = M.sin(g.clock * 2.2f) > 0 ? 1 : -1; return; }
        if (g.ball.state == Ball.FREE) { loose(g, dt); return; }
        if (g.ball.state == Ball.PASSED) {
            if (g.ball.by == m) { walk(g.ball.x + g.ball.vx * .1f, g.ball.z + g.ball.vz * .1f, .3f); return; }
            h = g.ball.by;
        }
        if (h == m) ball(g, dt);
        else if (h.team == m.team) free(g, h, dt);
        else guard(g, h, dt);
    }

    private void walk(float x, float z, float near) {
        float dx = x - m.x, dz = z - m.z, l = M.len(dx, dz), k = l < .02f ? 0 : Math.min(1, l / near) / l;
        m.mx = dx * k;
        m.mz = dz * k;
    }

    // ---- With the ball ------------------------------------------------------------------------------------------

    /** How likely this player is to make a throw from here with this much room. */
    private float make(Match g, float d, float room, boolean close) {
        float w = Match.base(d, close) * (.12f + .88f * room) * m.touch + .012f;
        // The share of a bell curve this wide that falls inside.
        float q = w / Math.max(.012f, m.shaky) * .7f;
        return M.clamp(1 - M.exp(-q * q * 1.15f) * .98f, .03f, .98f);
    }

    private float worth(Match g, float x, float z, float room) {
        float d = Court.toHoop(x, z);
        Court.Sheet s = g.court.at(x, z);
        float like = d > 5.8f ? .75f + .5f * m.far : d < 2.4f ? .75f + .5f * m.drive : .95f;
        return s.value * make(g, d, room, d < 2) * like;
    }

    private void ball(Match g, float dt) {
        Man d = g.nearest(m);
        float dist = Court.toHoop(m.x, m.z), room = g.room(m), gap = d == null ? 9 : M.len(d.x - m.x, d.z - m.z);
        if (m.state == Man.SHOOT || m.state == Man.LAYUP || m.state == Man.DUNK) {
            // Finishes what was begun, with this player's own unsteadiness.
            m.hold = !(m.t >= letAt);
            if (!m.hold && m.let < 0) m.letGo = true;
            return;
        }
        if (m.state == Man.FAKE) { m.hold = false; return; }
        if (m.busy() && m.state != Man.CATCH) return;
        if (g.mustClear) {
            // Out past the line, away from whoever presses.
            float a = Court.angle(m.x, m.z), side = d == null ? 0 : M.clamp((m.x - d.x) * 1.5f, -1, 1);
            a = M.clamp(a + side * .35f, -1.0f, 1.0f);
            walk(M.sin(a) * 7.4f, Court.HOOP_Z + M.cos(a) * 7.4f, .3f);
            plan = LOOK;
            t = 0;
            wait = .15f;
            return;
        }
        if (order == SHOOT_WHEN_OPEN) { if (t > .7f && room > .6f) raise(g, false); else if (t > .7f && dist > 2) walk(0, Court.HOOP_Z, .5f); return; }
        if (order == FAKE_THEN_GO) {
            if (count % 1000 < 990 && m.sinceFake > 2.4f && t > .8f) { raise(g, true); return; }
            if (m.sinceFake < 1.6f && m.sinceFake > .2f) { drive(g, d, dt); return; }
            return;
        }
        // Somebody free and better placed gets the ball.
        if (g.side > 1 && m.had > .5f && plan != UP) {
            Man best = null;
            float most = worth(g, m.x, m.z, room) * (1.15f + .5f * (1 - m.share)) + .12f;
            for (Man o : g.men) {
                if (o == m || o.team != m.team || o.busy()) continue;
                float w = worth(g, o.x, o.z, g.room(o));
                if (w > most && lane(g, o) > .85f) { most = w; best = o; }
            }
            if (best != null && t > .25f) { m.pass = true; m.passTo = best; fresh(); return; }
        }
        float hurry = M.smooth(6, 13, m.had), here = worth(g, m.x, m.z, room);
        boolean set = m.speed() < 3.2f || dist < 2.6f;
        switch (plan) {
            case LOOK:
                // Sizes up the defender with a slow dribble, then chooses.
                walk(m.x + way * .8f, m.z, 2.2f);
                if (d != null && gap < 1.15f && d.z < m.z) { m.mz += .5f; }
                if (t < wait) return;
                choose(g, d, gap, room);
                return;
            case GO: {
                walk(spotX, spotZ, .5f);
                around(d, gap, .8f);
                float l = M.len(spotX - m.x, spotZ - m.z);
                boolean there = g.court.at(m.x, m.z) == want;
                if (there && set && room > M.lerp(.62f, .22f, hurry)) { raise(g, false); return; }
                if (l < .35f || t > 2.4f) {
                    if (there && gap < 1.9f && d.trust > .3f && M.hash(count, m.id) < m.trick) { raise(g, true); return; }
                    if (room > .45f && here > .8f || hurry > .8f) { raise(g, false); return; }
                    beat(g, d);
                }
                return;
            }
            case JUKE:
                // One way first, then sharply the other: the defender has to lean before the turn pays.
                m.mx = way;
                m.mz = -.25f;
                if (t > wait) { way = -way; plan = DRIVE; t = 0; }
                return;
            case DRIVE:
                drive(g, d, dt);
                return;
            default:
                fresh();
        }
    }

    /** Somebody reached for the ball and missed: go, on the other side of them. */
    void reachedAt(Match g, Man d) {
        if (m.person || g.mustClear || order != NONE || plan == UP) return;
        plan = DRIVE;
        t = 0;
        way = d.x > m.x ? -1 : 1;
    }

    private void drive(Match g, Man d, float dt) {
        float dist = Court.toHoop(m.x, m.z), room = g.room(m), hurry = M.smooth(6, 13, m.had);
        if (plan != DRIVE) { plan = DRIVE; t = 0; if (d != null) way = d.x > m.x ? -1 : 1; }
        // Aims beside the defender until past them, then at the hoop.
        float aimX = 0, aimZ = Court.HOOP_Z + .4f;
        if (d != null && !Match.behind(d, m) && t < .75f) { aimX = d.x + way * 1.5f; aimZ = d.z - .2f; }
        walk(aimX, aimZ, .2f);
        Court.Sheet s = g.court.at(m.x, m.z);
        if (dist < 2.6f && (room > .25f || dist < 1.4f)) { raise(g, false); return; }
        // Stopped short with room on a good sheet: up from here.
        if (dist > 2.6f && s.value >= 2 && room > .7f && t > .35f && m.far > .3f && s.value > g.court.at(0, Court.HOOP_Z + 1).value) { raise(g, false); return; }
        if (t > 1.6f || (room < .15f && t > .9f && dist > 2.2f)) {
            if (dist < 3.4f && d != null && d.trust > .3f && M.hash(count, m.id + 3) < m.trick + .15f) raise(g, true);
            else if (hurry > .6f || dist < 2) raise(g, false);
            else fresh();
        }
    }

    private void around(Man d, float gap, float k) {
        if (d == null || gap > 1.5f) return;
        float dx = m.x - d.x, dz = m.z - d.z, l = Math.max(.1f, gap), to = -(dx * m.mx + dz * m.mz) / l;
        if (to <= 0) return;
        float s = dx * m.mz - dz * m.mx > 0 ? 1 : -1;
        m.mx += (dx / l * .3f + -dz / l * -s) * k * to;
        m.mz += (dz / l * .3f + dx / l * -s) * k * to;
    }

    private void beat(Match g, Man d) {
        plan = JUKE;
        t = 0;
        count++;
        wait = .30f + .22f * M.hash(count, m.id + 11);
        way = d != null && d.x > m.x ? 1 : -1;
        if (M.hash(count, m.id + 12) < .4f) way = -way;
    }

    private void choose(Match g, Man d, float gap, float room) {
        count++;
        float dist = Court.toHoop(m.x, m.z);
        Court.Sheet here = g.court.at(m.x, m.z);
        // Every sheet a few steps away, weighed by its number, the throw, and how far the defender would have to go.
        float best = -1;
        Court.Sheet b = here;
        float bx = m.x, bz = m.z;
        for (Court.Sheet s : g.court.sheets) {
            float x = s.x, z = s.z, l = M.len(x - m.x, z - m.z);
            if (s.r0 < 1) { x = 0; z = Court.HOOP_Z + 1; }
            float r = s == here ? room : .45f + .12f * M.hash(count, s.id), w = worth(g, x, z, r) - l * .05f + .12f * M.hash(count + 5, s.id * 3 + m.id);
            if (x * m.x < -4) w -= .2f;
            for (Man o : g.men) if (o.team == m.team && o != m && M.len(o.x - x, o.z - z) < 2.5f) w -= .5f;
            if (w > best) { best = w; b = s; bx = s == here ? m.x : x; bz = s == here ? m.z : z; }
        }
        want = b;
        t = 0;
        if (b == here && room > .6f && dist > 1.5f) { raise(g, false); return; }
        if (b.r0 < 1 || (gap < 1.5f && M.hash(count, m.id + 1) < m.drive)) {
            if (gap < 1.7f && M.hash(count, m.id + 2) < m.trick && d.trust > .3f && here.value > 1) { raise(g, true); return; }
            beat(g, d);
            return;
        }
        spotX = bx + (M.hash(count, 1) - .5f) * .6f;
        spotZ = bz + (M.hash(count, 2) - .5f) * .6f;
        if (b.r0 > 5) { float a = Court.angle(spotX, spotZ), r = Math.max(Court.toHoop(spotX, spotZ), Court.arc(a) + .25f); spotX = M.sin(a) * r; spotZ = Court.HOOP_Z + M.cos(a) * r; }
        plan = GO;
    }

    private void raise(Match g, boolean only) {
        if (!g.mayShoot(m)) return;
        m.press = true;
        m.hold = true;
        fake = only;
        plan = LOOK;
        t = 0;
        wait = only ? 0 : .3f;
        count++;
        if (only) letAt = .05f;
        else {
            // Two fixed numbers make a spread like a hand that is never quite steady.
            float a = M.hash(shots * 5 + m.id * 131, m.team + 17), b = M.hash(shots * 5 + m.id * 131 + 1, m.team + 29), e = (a + b - 1) * 2.4f * m.shaky;
            letAt = (g.closeIn(m) ? .56f : .47f) + e;
            letAt = Math.max(.25f, letAt);
        }
        // Right after a fake that somebody jumped at, there is no need to think.
        if (only) { plan = DRIVE; Man d = g.nearest(m); way = d != null && d.x > m.x ? -1 : 1; }
    }

    /** How far the nearest rival is from the way of a pass. */
    static float lane(Match g, Man from, Man to) {
        float dx = to.x - from.x, dz = to.z - from.z, l = Math.max(.1f, M.len(dx, dz)), best = 9;
        dx /= l;
        dz /= l;
        for (Man o : g.men) {
            if (o.team == from.team) continue;
            float a = M.clamp((o.x - from.x) * dx + (o.z - from.z) * dz, .4f, l), d = M.len(from.x + dx * a - o.x, from.z + dz * a - o.z);
            best = Math.min(best, d);
        }
        return best;
    }

    private float lane(Match g, Man to) { return lane(g, m, to); }

    // ---- Without the ball, attacking ----------------------------------------------------------------------------

    private void free(Match g, Man h, float dt) {
        freeT -= dt;
        Man d = m.mark;
        float gap = d == null ? 9 : M.len(d.x - m.x, d.z - m.z);
        if (g.mustClear) { float s = m.id % g.side == 0 ? 0 : (m.id % g.side == 1 ? -1 : 1); if (g.side == 2) s = h.x > 0 ? -1 : 1; walk(s * 5.2f, 6.2f, .6f); freeT = 0; return; }
        // A clear way to the hoop is worth a run.
        if (d != null && Match.behind(d, m) && Court.toHoop(m.x, m.z) > 2 && Court.toHoop(h.x, h.z) > 3) { walk(M.clamp(m.x, -1.2f, 1.2f), Court.HOOP_Z + .8f, .3f); freeT = 0; return; }
        if (freeT <= 0) {
            float best = -9;
            count++;
            for (Court.Sheet s : g.court.sheets) {
                float w = s.value * (s.outside() ? .5f + .4f * m.far : .45f) - .06f * M.len(s.x - m.x, s.z - m.z) + .15f * M.hash(count, s.id + m.id * 13);
                for (Man o : g.men) if (o != m && o.team == m.team) w -= 1.4f * M.smooth(3.6f, 1.2f, M.len(o.x - s.x, o.z - s.z));
                if (s.r0 < 1) w -= Court.toHoop(h.x, h.z) < 4 ? 1.5f : .5f;
                if (w > best) { best = w; freeX = s.x; freeZ = s.z; }
            }
            freeT = 2.2f + 1.6f * M.hash(count, m.id + 40);
        }
        // Small steps away from the defender while waiting.
        float ox = 0, oz = 0;
        if (gap < 1.4f && d != null) { ox = (m.x - d.x) * .7f; oz = (m.z - d.z) * .7f; }
        walk(freeX + ox, freeZ + oz, .8f);
        if (M.len(m.mx, m.mz) < .25f) m.mx = m.mz = 0;
    }

    // ---- Defending ----------------------------------------------------------------------------------------------

    private void guard(Match g, Man h, float dt) {
        int late = (int) ((g.clock - m.lag) * 120) & 127;
        Man of = m.mark == null ? h : m.mark;
        float hx = of.pastX[late], hz = of.pastZ[late], gx, gz;
        // A little of what the eye missed is guessed from the way they were going.
        int older = (int) ((g.clock - m.lag - .08f) * 120) & 127;
        float vx = (hx - of.pastX[older]) / .08f, vz = (hz - of.pastZ[older]) / .08f;
        if (g.clock < 1) { hx = of.x; hz = of.z; vx = vz = 0; }
        vx = M.clamp(vx, -6, 6);
        vz = M.clamp(vz, -6, 6);
        hx += vx * m.lag * .38f;
        hz += vz * m.lag * .38f;
        float d = Court.toHoop(hx, hz), ux = -hx / Math.max(.1f, d), uz = (Court.HOOP_Z - hz) / Math.max(.1f, d);
        if (of == h) {
            Court.Sheet s = g.court.at(hx, hz);
            float threat = g.mustClear ? .1f : M.clamp((s.value - .6f) / 2.4f, 0, 1), sag = Math.min(m.sag, m.sag * (1 - .9f * g.onto[h.team])), away = M.lerp(1.15f + 1.5f * sag, 1.0f + .75f * sag, threat) - .22f * g.onto[h.team];
            if (order == STAND_OFF) away = 3.4f;
            if (order == STAY_CLOSE) away = .85f;
            if (d < 3) away = Math.min(away, .85f);
            away = Math.min(away, d - .2f);
            gx = hx + ux * away;
            gz = hz + uz * away;
            if (Match.behind(m, h)) { // Left behind: runs to the hoop side, not after the player.
                float ahead = Math.max(.6f, d - 1.4f);
                gx = -ux * ahead * .75f;
                gz = Court.HOOP_Z - uz * ahead * .75f;
            }
            hands(g, h, late, dt);
        } else {
            // Off the ball: between their player and the hoop, a step towards the ball; helps when somebody runs through.
            float r = h == null ? 9 : Court.toHoop(h.x, h.z);
            boolean through = h != null && h.mark != null && Match.behind(h.mark, h) && r < 5.2f && r > 1;
            float away = M.lerp(1.0f, 1.9f, M.smooth(2, 6, M.len(of.x - h.x, of.z - h.z)));
            gx = hx + ux * away + (h.x - hx) * .10f;
            gz = hz + uz * away + (h.z - hz) * .10f;
            if (through && nearestHelper(g, h)) {
                gx = h.x * .45f;
                gz = Court.HOOP_Z + (h.z - Court.HOOP_Z) * .45f;
                hands(g, h, late, dt);
            }
        }
        walk(gx, gz, .28f);
    }

    private boolean nearestHelper(Match g, Man h) {
        float mine = M.len(m.x - h.x * .5f, m.z - (Court.HOOP_Z + h.z) / 2);
        for (Man o : g.men) if (o != m && o.team == m.team && o.mark != h && M.len(o.x - h.x * .5f, o.z - (Court.HOOP_Z + h.z) / 2) < mine) return false;
        return true;
    }

    /** Goes up against a throw, or reaches for the ball. */
    private void hands(Match g, Man h, int late, float dt) {
        float l = M.len(h.x - m.x, h.z - m.z);
        int s = h.pastS[late];
        boolean raised = s == Man.SHOOT || s == Man.LAYUP || s == Man.DUNK || s == Man.FAKE;
        if (raised && !saw) {
            saw = true;
            // Trust falls every time a raised ball comes down again: the same trick does not work for ever.
            boolean bite = order == BITE || h.state != Man.FAKE && (h.inAir() || h.t > .2f) || m.trust > 1 - m.jumpy;
            if (h.state == Man.FAKE && bite && order != BITE) m.trust = Math.max(0, m.trust - .42f);
            if (bite && l < 2.0f && m.state == Man.FREE) react = .001f;
        }
        if (!raised) saw = false;
        if (react > 0 && order != STAND_OFF) {
            react += dt;
            float dx = (h.x - m.x) / Math.max(.1f, l), dz = (h.z - m.z) / Math.max(.1f, l);
            m.press = true;
            m.vx += dx * 1.1f;
            m.vz += dz * 1.1f;
            react = 0;
        }
        // Reaches when the ball bounces on the near side.
        if (l < 1.25f && h.state == Man.FREE && m.state == Man.FREE && g.ball.state == Ball.DRIBBLED && m.tired <= 0) {
            float bx = g.ball.x - h.x, bz = g.ball.z - h.z, safe = (bx * (m.x - h.x) + bz * (m.z - h.z)) / Math.max(.05f, M.len(bx, bz) * l);
            guardWay = safe > .15f && h.speed() < 2.2f + 2 * m.thief ? guardWay + dt : Math.max(0, guardWay - dt * .5f);
            if (guardWay > M.lerp(2.2f, .42f, m.thief) * M.lerp(1, .4f, M.smooth(4, 9, h.had))) { m.steal = true; guardWay = 0; }
        } else guardWay = 0;
    }

    // ---- When the ball belongs to nobody ------------------------------------------------------------------------

    /** Goes where the ball will come down to reaching height, and jumps for it. */
    private void loose(Match g, float dt) {
        Ball b = g.ball;
        react = 0;
        if (g.shooter == m && b.gone < .5f) return;
        float x = b.x, z = b.z, top = m.reach() - .3f;
        boolean flying = b.gone < 3 && !b.touchedRim && !b.touchedBoard && !b.bounced;
        if (flying) {
            // Where a miss would fall: opposite to where it was thrown from, further for longer throws.
            float a = Court.angle(g.shotFrom.x, g.shotFrom.z), far = .9f + .13f * g.shotFar;
            x = -M.sin(a) * far * .5f + (m.team == g.turn ? .3f : -.3f);
            z = Court.HOOP_Z + far * (.6f + .4f * Math.abs(M.cos(a)));
        } else if (b.y > top) {
            float v = b.vy, time = (v + M.sqrt(Math.max(0, v * v + 2 * Ball.G * (b.y - top)))) / Ball.G;
            x += b.vx * time;
            z += b.vz * time;
        } else { x += b.vx * .18f; z += b.vz * .18f; }
        // Each has a side of the hoop; those further from the ball than a team-mate keep back.
        for (Man o : g.men) if (o != m && o.team == m.team && M.len(o.x - x, o.z - z) < M.len(m.x - x, m.z - z) - .2f) { x += (m.x > x ? 1.7f : -1.7f); z += 1.2f; break; }
        walk(M.clamp(x, -Court.WIDE, Court.WIDE), M.clamp(z, .5f, Court.DEEP), .25f);
        float l = M.len(b.x + b.vx * .22f - m.x, b.z + b.vz * .22f - m.z), up = b.y + b.vy * .3f - 4.905f * .09f;
        if (!flying && l < .75f && b.vy < 1 && up > m.reach() - .2f && up < m.reach() + .55f && M.hash(shots + count, m.id + 7) < .55f + .4f * m.spring - 2 * m.shaky) m.press = true;
    }
}
