package kickabout.sim;

import kickabout.U;

import static kickabout.sim.Pitch.*;

/** Decisions for everyone the person is not steering. */
final class Brain {
    final Match m;
    /** Predicted ball path while it is loose, every STEP seconds. */
    static final int N = 36;
    static final float STEP = 0.08f;
    final float[] px = new float[N], py = new float[N], pz = new float[N];
    private final Ball sim = new Ball();
    private float predictT, shapeT;

    Brain(Match m) { this.m = m; }

    // ------------------------------------------------------------ evaluation

    /**
     * How safe a straight ball is: the smallest time in seconds by which it beats any opponent to a point on its line.
     * Negative means someone gets there first.
     */
    float lane(int side, float ax, float az, float bx, float bz, float speed) {
        float dx = bx - ax, dz = bz - az, len = U.len(dx, dz);
        if (len < 0.5f) return 1;
        dx /= len; dz /= len;
        float best = 2;
        for (Player o : m.teams[1 - side].p) {
            if (o.off || o.state == Player.FALL) continue;
            float rx = o.x + o.vx * 0.15f - ax, rz = o.z + o.vz * 0.15f - az;
            float s = rx * dx + rz * dz;
            if (s < -0.5f) continue;
            float s0 = U.clamp(s, 0.6f, len);
            float perp = U.dist(rx, rz, dx * s0, dz * s0);
            float margin = (perp - 0.8f) / 6.8f + 0.06f - s0 / speed;
            if (margin < best) best = margin;
        }
        return best;
    }

    /** Worth of having the ball at a point, 0..1. */
    float worth(float x, float z, float dir) {
        float t = U.clamp((x * dir + HL) / (2 * HL), 0, 1);
        float d = U.dist(x * dir, z, HL, 0);
        float central = 1 - 0.35f * Math.abs(z) / HW * t;
        return (0.03f + 0.10f * t + 0.24f * t * t) * central + 0.55f * U.exp(-d / 8.5f);
    }

    /** Rough chance of scoring from here. */
    float xg(Player p, float x, float z) {
        Team t = m.teams[p.side];
        float dx = HL - x * t.dir, d = U.len(dx, z);
        if (dx < 0.5f) return 0;
        float ang = U.atan2(GW - z, dx) - U.atan2(-GW - z, dx);
        float v = ang * 0.62f * U.exp(-Math.max(0, d - 6) / 11f);
        int block = 0;
        for (Player o : m.teams[1 - p.side].p) {
            if (o.off || o.keeper()) continue;
            if (U.segDist(o.x, o.z, x, z, t.dir * HL, 0) < 0.8f && U.dist(o.x, o.z, x, z) < d) block++;
        }
        v *= (float) Math.pow(0.62, block);
        return v;
    }

    // ------------------------------------------------------------ per step

    void think(float dt) {
        predictT -= dt;
        if (m.owner == null && predictT <= 0) { predict(); predictT = 0.05f; }
        if (m.owner != null) predictT = 0;
        if (m.drill != null) { m.drill.move(dt); return; }
        shapeT -= dt;
        boolean assign = shapeT <= 0;
        if (assign) shapeT = 0.12f;
        for (Team t : m.teams) {
            if (assign) assign(t);
            for (Player p : t.p) {
                if (p.off) continue;
                position(t, p, dt);
                p.think -= dt;
            }
        }
        Player o = m.owner;
        if (o == null || m.phase != Match.PLAY) return;
        Team t = m.teams[o.side];
        boolean person = o == m.controlled && t.human;
        if (person) {
            // Only step in for a keeper left holding the ball for a long time.
            if (o.state == Player.HOLD && o.holdTime > 7) m.keeperPass(o, 0, 0, false);
            return;
        }
        carry(t, o);
    }

    private void predict() {
        sim.copy(m.ball);
        for (int i = 0; i < N; i++) {
            for (int k = 0; k < 4; k++) sim.step(STEP / 4);
            px[i] = sim.x; py[i] = sim.y; pz[i] = sim.z;
        }
    }

    /** Index into the predicted path where p can first meet the ball, or N when never. */
    int meet(Player p, float speed) {
        for (int i = 0; i < N; i++) {
            if (py[i] > (i < 3 ? 2.4f : 1.9f)) continue;
            if (Math.abs(px[i]) > HL + 0.5f || Math.abs(pz[i]) > HW + 0.3f) return N;
            float d = U.dist(p.x, p.z, px[i], pz[i]) - 0.6f;
            if (d <= speed * (i + 1) * STEP) return i;
        }
        return N;
    }

    // ------------------------------------------------------------ team shape

    /** Where a player belongs given where the ball is. */
    void shape(Team t, Player p, float bx, float bz, boolean attack) {
        float dir = t.dir;
        if (p.keeper()) {
            float d = U.dist(bx, bz, -dir * HL, 0);
            float out = U.clamp(d * 0.12f, 0.7f, 5.5f);
            if (d < 16) out = U.clamp(d * 0.17f, 0.6f, 2.6f);
            float a = U.atan2(bz, bx * dir + HL);
            p.tx = -dir * (HL - U.cos(a) * out);
            p.tz = U.clamp(U.sin(a) * out * 1.15f, -GW + 0.4f, GW - 0.4f);
            return;
        }
        float fx = t.formation.x[p.slot], fz = t.formation.z[p.slot];
        float b = bx * dir;
        float push = (t.club.tactic - 1) * 3.5f;
        float centre = attack ? b * 0.68f + 5f + push : b * 0.62f - 6f + push * 0.6f;
        float length = attack ? 38 : 27, width = attack ? 0.88f : 0.62f;
        float x = centre + (fx - 0.5f) * length;
        float z = fz * HW * width + bz * (attack ? 0.12f : 0.34f);
        x = U.clamp(x, -HL + 5.5f, HL - 5);
        if (attack) {
            // Stay roughly level with the last defender unless the ball is already beyond.
            float line = lastLine(m.teams[1 - t.side]);
            x = Math.min(x, Math.max(line - 0.3f, b));
        }
        p.tx = x * dir;
        p.tz = U.clamp(z, -HW + 1.5f, HW - 1.5f);
    }

    /** Position of the deepest outfield defender, measured as the attackers see it. */
    float lastLine(Team d) {
        float line = -99;
        for (Player p : d.p) if (!p.off && !p.keeper()) line = Math.max(line, -p.x * d.dir);
        return Math.max(line, 0);
    }

    private void assign(Team t) {
        Ball b = m.ball;
        t.presser = t.second = t.chaser = null;
        java.util.Arrays.fill(t.marks, null);
        boolean dead = m.phase != Match.PLAY;
        if (m.owner == null) {
            int bi = N + 1;
            float bd = 1e9f;
            for (Player p : t.p) {
                if (p.off || !p.free()) continue;
                int i = meet(p, p.runSpeed() * 1.12f * t.skill.speed);
                float d = U.dist(p.x, p.z, b.x, b.z);
                if (p.keeper() && i < N && !m.inBox(px[i], pz[i], t.dir)) i = N;
                if (i < bi || i == bi && d < bd) { bi = i; bd = d; t.chaser = p; }
            }
            // The intended receiver goes to the ball unless someone else is clearly closer.
            Player r = m.receiver;
            if (r != null && r.side == t.side && !r.off && t.chaser != r && t.chaser != null && meet(r, r.runSpeed() * 1.2f) <= bi + 8 && !t.chaser.keeper()) t.chaser = r;
        }
        boolean defending = m.owner != null ? m.owner.side != t.side : m.lastSide != t.side;
        if (!defending || dead) return;
        // Closest goal-side player presses, the next one covers.
        float b1 = 1e9f, b2 = 1e9f;
        for (Player p : t.p) {
            if (p.off || p.keeper() || !p.free()) continue;
            float d = U.dist(p.x, p.z, b.x, b.z);
            float behind = (p.x - b.x) * t.dir;
            if (behind > 0) d += behind * 0.9f;
            if (d < b1) { b2 = b1; t.second = t.presser; b1 = d; t.presser = p; }
            else if (d < b2) { b2 = d; t.second = p; }
        }
        Team a = m.teams[1 - t.side];
        // Everyone else picks up the most dangerous free attacker near their own area.
        for (int n = 0; n < 7; n++) {
            Player worst = null;
            float wv = 0;
            for (Player q : a.p) {
                if (q.off || q.keeper() || q == m.owner || marked(t, q)) continue;
                float v = worth(q.x, q.z, a.dir);
                if (v > wv) { wv = v; worst = q; }
            }
            if (worst == null) break;
            Player by = null;
            float bd = 13;
            for (Player p : t.p) {
                if (p.off || p.keeper() || p == t.presser || p == t.second || p == m.controlled && t.human || t.marks[p.slot] != null) continue;
                float d = U.dist(p.x, p.z, worst.x, worst.z) + (t.formation.role[p.slot] == 3 ? 7 : 0);
                if (d < bd) { bd = d; by = p; }
            }
            if (by == null) { t.marks[0] = worst; continue; }
            t.marks[by.slot] = worst;
        }
    }

    private static boolean marked(Team t, Player q) {
        for (Player p : t.marks) if (p == q) return true;
        return false;
    }

    // ------------------------------------------------------------ individual movement

    private void position(Team t, Player p, float dt) {
        Ball b = m.ball;
        if (p.keeper()) { keeper(t, p, dt); return; }
        boolean live = m.phase == Match.PLAY;
        boolean ours = m.owner != null ? m.owner.side == t.side : m.receiver != null ? m.receiver.side == t.side : m.lastSide == t.side;
        if (m.owner == p) return;
        if (live && m.owner == null && (t.chaser == p || m.receiver == p)) {
            int i = meet(p, p.runSpeed() * 1.15f * t.skill.speed);
            if (i < N) {
                p.tx = px[i]; p.tz = pz[i];
                float d = U.dist(p.x, p.z, p.tx, p.tz);
                p.effort = d > p.runSpeed() * (i + 1) * STEP * 0.75f ? 2 : 1;
                // Attack the ball rather than waiting for it when an opponent is close.
                if (m.receiver == p && m.nearestDist(m.teams[1 - p.side], p.x, p.z) < 3 && i > 4 && py[i / 2] < 1.6f) { p.tx = px[i / 2 + 1]; p.tz = pz[i / 2 + 1]; }
            } else { p.tx = U.clamp(px[N - 1], -HL, HL); p.tz = U.clamp(pz[N - 1], -HW, HW); p.effort = 2; }
            return;
        }
        if (ours) support(t, p, dt); else defend(t, p);
    }

    private void support(Team t, Player p, float dt) {
        Ball b = m.ball;
        shape(t, p, b.x, b.z, true);
        p.effort = 1;
        float dir = t.dir;
        Player o = m.owner;
        p.runT -= dt;
        int role = t.formation.role[p.slot];
        if (p.runT <= 0) {
            p.runT = m.rng.range(0.7f, 1.3f);
            // Look for a pocket of space near the formation spot.
            float best = -99;
            p.sx = p.sz = 0;
            for (int i = 0; i < 6; i++) {
                float ox = i == 0 ? 0 : m.rng.range(-5, 6) * dir, oz = i == 0 ? 0 : m.rng.range(-6, 6);
                float x = U.clamp(p.tx + ox, -HL + 3, HL - 3), z = U.clamp(p.tz + oz, -HW + 1.5f, HW - 1.5f);
                float open = Math.min(m.nearestDist(m.teams[1 - t.side], x, z), 6);
                float l = U.clamp(lane(t.side, b.x, b.z, x, z, 14), -0.6f, 0.5f);
                float crowd = 0;
                for (Player q : t.p) if (q != p && !q.off && U.dist(q.x, q.z, x, z) < 4) crowd += 1.2f;
                float s = open * 0.5f + l * 3 + worth(x, z, dir) * 6 - crowd - U.len(ox, oz) * 0.08f;
                if (s > best) { best = s; p.sx = ox; p.sz = oz; }
            }
            // Runs in behind when a team-mate has the ball facing forward.
            if (o != null && o.side == t.side && role >= 2 && m.rng.chance(role == 3 ? 0.55f : 0.22f)) {
                float d = U.dist(p.x, p.z, o.x, o.z);
                if (d < 26 && (p.x - o.x) * dir > -4) { p.sx = dir * m.rng.range(8, 12); p.sz = -p.tz * 0.25f; p.runT = 1.5f; }
            }
        }
        p.tx = U.clamp(p.tx + p.sx, -HL + 2.5f, HL - 2.5f);
        p.tz = U.clamp(p.tz + p.sz, -HW + 1.2f, HW - 1.2f);
        if (Math.abs(p.sx) > 7) p.effort = 2;
        // Arrive in the box when the ball is wide.
        if (role == 3 && b.x * dir > HL - 14 && Math.abs(b.z) > 9) {
            float w = p.slot % 2 == 0 ? -1.8f : 1.8f;
            p.tx = dir * (HL - 5.5f - (p.slot % 3)); p.tz = w - Math.signum(b.z) * 1.2f; p.effort = 2;
        }
        // Give the person on the ball room to play.
        if (o != null && o != p) {
            float d = U.dist(p.tx, p.tz, o.x, o.z);
            if (d < 4.5f && d > 0.1f) { p.tx = o.x + (p.tx - o.x) / d * 4.5f; p.tz = o.z + (p.tz - o.z) / d * 4.5f; }
        }
        if (U.dist(p.x, p.z, p.tx, p.tz) > 11) p.effort = 2;
    }

    private void defend(Team t, Player p) {
        Ball b = m.ball;
        float dir = t.dir;
        shape(t, p, b.x, b.z, false);
        p.effort = U.dist(p.x, p.z, p.tx, p.tz) > 7 ? 2 : 1;
        Player o = m.owner;
        boolean held = o != null && o.state == Player.HOLD;
        if (held) return;
        boolean person = t.human && p == m.controlled;
        if (p == t.presser || person) {
            float gx = -dir * HL, a = U.atan2(-b.z * 0.8f, gx - b.x);
            float own = U.dist(b.x, b.z, gx, 0);
            float eager = t.skill.press;
            // Stand off a little far from goal; close right down near it.
            float gap = own < 20 ? 0.35f : U.lerp(3.2f, 0.4f, eager);
            float lead = 0.22f;
            p.tx = b.x + b.vx * lead + U.cos(a) * gap; p.tz = b.z + b.vz * lead + U.sin(a) * gap;
            float d = U.dist(p.x, p.z, b.x, b.z);
            p.effort = d > 3 ? 2 : 1;
            if (d < 1.9f && o != null) { p.tx = b.x + b.vx * 0.08f; p.tz = b.z + b.vz * 0.08f; }
            // An occasional slide when the carrier is getting away.
            if (!person && o != null && d < 2.6f && d > 1.2f && p.tackleCd <= 0 && p.state == Player.NORMAL) {
                p.tackleCd = 0.5f;
                boolean ahead = (b.x - p.x) * dir < -0.4f;
                boolean box = m.inBox(b.x, b.z, dir);
                if (ahead && m.rng.chance((box ? 0.03f : 0.08f) * t.skill.tackle)) m.slide(p, null);
            }
            return;
        }
        if (p == t.second) {
            float gx = -dir * HL;
            float a = U.atan2(-b.z, gx - b.x);
            p.tx = b.x + U.cos(a) * 4.2f; p.tz = b.z + U.sin(a) * 4.2f;
            p.effort = U.dist(p.x, p.z, p.tx, p.tz) > 3 ? 2 : 1;
            return;
        }
        Player q = t.marks[p.slot];
        if (q != null && p.slot > 0) {
            float gx = -dir * HL, a = U.atan2(-q.z, gx - q.x);
            float danger = U.dist(q.x, q.z, gx, 0);
            float gap = U.clamp(danger * 0.09f, 0.9f, 3.0f), pull = danger < 18 ? 0.9f : 0.5f;
            float mx = q.x + U.cos(a) * gap + q.vx * 0.2f, mz = q.z + U.sin(a) * gap + q.vz * 0.2f;
            p.tx = U.lerp(p.tx, mx, pull); p.tz = U.lerp(p.tz, mz, pull);
            float d = U.dist(p.x, p.z, p.tx, p.tz);
            p.effort = d > 3.5f && danger < 26 || d > 7 ? 2 : 1;
        }
    }

    // ------------------------------------------------------------ keeper

    void guard(Team t, Player k, float dt) { keeper(t, k, dt); }

    private void keeper(Team t, Player k, float dt) {
        Ball b = m.ball;
        if (m.owner == k) return;
        shape(t, k, b.x, b.z, false);
        k.effort = 1;
        if (m.phase != Match.PLAY || k.state == Player.DIVE) return;
        float gx = -t.dir * HL;
        Player o = m.owner;
        if (o != null && o.side != t.side) {
            // Narrow the angle on someone clean through.
            float d = U.dist(b.x, b.z, gx, 0);
            if (d < 13 && Math.abs(b.z) < 8) {
                Player df = m.nearest(t, b.x + (gx - b.x) * 0.25f, b.z * 0.75f, false);
                boolean clear = df == null || U.dist(df.x, df.z, b.x, b.z) > 2.2f;
                if (clear) {
                    float out = U.clamp(d * 0.42f, 1.2f, 4.5f);
                    float a = U.atan2(b.z, b.x - gx);
                    k.tx = gx + U.cos(a) * out; k.tz = U.sin(a) * out;
                    if (d < 5.5f) { k.tx = b.x; k.tz = b.z; k.effort = 2; }
                }
            }
            return;
        }
        if (o != null) return;
        // Shot on its way?
        float toward = -b.vx * t.dir;
        if (toward > 5 && m.sinceKick < 3 && m.lastSide != t.side) {
            float time = (b.x - k.x) / -b.vx;
            if (time > 0 && time < 1.1f) {
                int i = U.clampi((int) (time / STEP), 0, N - 1);
                float z = pz[i], y = py[i];
                float gi = (b.x - gx) / -b.vx;
                int j = U.clampi((int) (gi / STEP), 0, N - 1);
                boolean onGoal = Math.abs(pz[j]) < GW + 0.7f && py[j] < GH + 0.5f;
                if (onGoal) {
                    if (k.react < 0) k.react = t.skill.keeperReact * m.rng.range(0.75f, 1.3f);
                    k.react -= dt;
                    if (k.react > 0) { k.tx = k.x; k.tz = k.z; return; }
                    float dz = z - k.z;
                    k.tx = k.x; k.tz = z; k.effort = 2;
                    if (k.state != Player.NORMAL) return;
                    if (Math.abs(dz) > 0.55f || y > 1.9f) {
                        float walk = Math.max(0, time - 0.42f) * 5;
                        if (Math.abs(dz) - 0.5f > walk && time < 0.6f) m.dive(k, dz, y, Math.max(0.1f, time));
                    } else if (Math.abs(dz) < 0.55f) k.tz = z;
                    return;
                }
            }
        }
        // Collect loose balls and crosses in the box.
        if (t.chaser == k) {
            int i = meet(k, k.runSpeed() * 1.2f);
            if (i < N && m.inBox(px[i], pz[i], t.dir)) {
                Team a = m.teams[1 - t.side];
                int oi = a.chaser != null ? meet(a.chaser, a.chaser.runSpeed() * 1.15f) : N;
                if (i <= oi + 1) { k.tx = px[i]; k.tz = pz[i]; k.effort = 2; }
            }
        }
    }

    // ------------------------------------------------------------ on the ball

    private void carry(Team t, Player p) {
        float dir = t.dir;
        if (p.state == Player.HOLD) {
            p.tx = -dir * (HL - 7); p.tz = p.z * 0.9f; p.effort = 1;
            if (p.think <= 0) {
                if (m.rng.chance(0.6f)) m.keeperPass(p, 0, 0, false); else m.punt(p, 0, m.rng.range(-0.8f, 0.8f));
            }
            return;
        }
        Team opp = m.teams[1 - t.side];
        if (p.think <= 0 && p.free()) {
            p.think = t.skill.think * m.rng.range(0.7f, 1.3f);
            decide(t, p, opp);
            if (m.owner != p) return;
            steer(t, p, opp);
        }
    }

    private void decide(Team t, Player p, Team opp) {
        float dir = t.dir, x = p.x, z = p.z;
        float gd = U.dist(x, z, dir * HL, 0);
        float near = 99;
        for (Player o : opp.p) if (!o.off && (o.x - x) * dir > -1) near = Math.min(near, U.dist(o.x, o.z, x, z));
        float gamble = m.rng.f();
        float chance = xg(p, x, z);
        // Shooting: always when the chance is good, sometimes from range.
        if (gd < 24) {
            float want = 0.17f + (near > 3 && gd > 9 ? 0.10f : 0) - (near < 1.6f ? 0.04f : 0) - gamble * 0.10f;
            if (chance > want) {
                Player k = opp.p[0];
                float open = k.z > z * 0.2f ? -1 : 1;
                float aim = m.rng.chance(0.68f) ? open : -open;
                m.shoot(p, aim * m.rng.range(0.55f, 0.98f), m.rng.range(0.3f, 0.78f), near < 1.5f ? 1.25f : 1);
                return;
            }
        }
        float keep = near > 6 ? 0.99f : near > 3.2f ? 0.93f : near > 1.7f ? 0.76f : 0.5f;
        float carryV = worth(x + dir * 4, z * 0.96f, dir) * keep + 0.012f + 0.02f * m.rng.gauss() * t.skill.error;
        if (p.holdTime < 0.7f && near > 2.4f || p.holdTime < 0.3f) return;
        if (!bestPassAbove(t, p, carryV)) {
            // Nothing on, deep and under pressure: clear it.
            if (near < 1.5f && x * dir < -HL + 14 && m.rng.chance(0.35f)) {
                Player to = t.p[9 + m.rng.i(2)];
                m.loft(p, to.off ? null : to, x + dir * m.rng.range(20, 30), U.clamp(z + m.rng.range(-8, 8), -HW + 2, HW - 2), 0);
            }
        }
    }

    private Player pickTo;
    private boolean pickHigh, through;
    private float pickX, pickZ;

    private float scan(Team t, Player p) {
        float best = -1, dir = t.dir;
        pickTo = null; through = false;
        for (Player q : t.p) {
            if (q == p || q.off || q.state == Player.FALL) continue;
            float d = U.dist(p.x, p.z, q.x, q.z);
            if (d < 3.5f || d > 40) continue;
            float T = Math.min(0.3f + d / 15, 1.6f);
            float x = U.clamp(q.x + q.vx * T * 0.8f, -HL + 1.5f, HL - 1.5f), z = U.clamp(q.z + q.vz * T * 0.8f, -HW + 1.2f, HW - 1.2f);
            float w = worth(x, z, dir), open = m.nearestDist(m.teams[1 - t.side], x, z);
            float noise = m.rng.gauss() * 0.016f * t.skill.error;
            if (d < 27) {
                float l = lane(t.side, m.ball.x, m.ball.z, x, z, 13.5f);
                float pr = 1 / (1 + U.exp(-(l + 0.02f) * 9)) * U.clamp(0.55f + open * 0.14f, 0, 1);
                if (q.keeper()) pr *= 0.75f;
                float s = w * pr - (1 - pr) * 0.07f + noise;
                if (s > best) { best = s; pickTo = q; pickHigh = false; through = false; }
            }
            // A ball into the space ahead of a runner.
            if (t.formation.role[q.slot] >= 2 && d < 26 && (q.x - p.x) * dir > -3) {
                for (int i = 0; i < 2; i++) {
                    float ahead = i == 0 ? 6 : 10;
                    float ax = q.x + dir * ahead, az = q.z * (1 - ahead * 0.02f);
                    if (ax * dir > HL - 4) continue;
                    float run = U.dist(q.x + q.vx * 0.25f, q.z + q.vz * 0.25f, ax, az) / (q.runSpeed() * 1.2f);
                    float od = 99;
                    for (Player o2 : m.teams[1 - t.side].p) if (!o2.off) od = Math.min(od, U.dist(o2.x + o2.vx * 0.2f, o2.z + o2.vz * 0.2f, ax, az) / 7.6f + (o2.keeper() ? 0.35f : 0.1f));
                    float dist = U.dist(p.x, p.z, ax, az), sp = Math.min(dist / Math.max(run, 0.4f), 17);
                    float mg = Math.min(od - run, lane(t.side, m.ball.x, m.ball.z, ax, az, sp));
                    float pr = 0.92f / (1 + U.exp(-(mg - 0.02f) * 8));
                    float s = worth(ax, az, dir) * pr - (1 - pr) * 0.05f + noise;
                    if (s > best) { best = s; pickTo = q; pickHigh = false; pickX = ax; pickZ = az; through = true; }
                }
            }
            if (d > 11) {
                boolean cross = Math.abs(p.z) > 11 && p.x * dir > HL - 15 && Math.abs(q.z) < 7 && q.x * dir > HL - 12;
                float pr = U.clamp(0.02f + open * 0.07f, 0, 0.5f) * (d > 28 ? 0.7f : 1);
                if (cross) pr = Math.max(pr, 0.5f);
                float s = w * pr - (1 - pr) * 0.06f + noise;
                if (s > best) { best = s; pickTo = q; pickHigh = true; through = false; }
            }
        }
        return best;
    }

    private boolean bestPassAbove(Team t, Player p, float floor) {
        float s = scan(t, p);
        if (pickTo == null || s < floor) return false;
        play(p, 1);
        return true;
    }

    /** Make the best pass available, whatever it is. Used for restarts. */
    void bestPass(Player p, boolean unused) {
        Team t = m.teams[p.side];
        scan(t, p);
        if (pickTo == null) pickTo = m.nearest(t, p.x + t.dir * 8, p.z, false);
        play(p, 0.7f);
    }

    private void play(Player p, float lead) {
        if (!through) { m.passTo(p, pickTo, pickHigh, lead); return; }
        pickTo.runT = 1.6f; pickTo.sx = pickX - pickTo.x; pickTo.sz = pickZ - pickTo.z;
        m.pass(p, pickTo, pickX, pickZ, 4.2f);
    }

    /** Choose a dribbling direction: towards goal, away from trouble. */
    private void steer(Team t, Player p, Team opp) {
        float dir = t.dir;
        float base = U.atan2(-p.z * 0.75f, dir * HL - p.x);
        if (p.x * dir < HL - 16) base = U.atan2(-p.z * 0.15f, dir * 14);
        float best = -99, ba = base;
        for (int i = -4; i <= 4; i++) {
            float a = base + i * 0.42f;
            float x = p.x + U.cos(a) * 4, z = p.z + U.sin(a) * 4;
            float s = U.cos(a - base) * 1.3f + m.rng.f() * 0.25f * t.skill.error;
            for (Player o : opp.p) {
                if (o.off) continue;
                float d = U.segDist(o.x + o.vx * 0.2f, o.z + o.vz * 0.2f, p.x, p.z, x, z);
                if (d < 2.6f) s -= (2.6f - d) * 0.9f;
            }
            if (Math.abs(z) > HW - 1.5f) s -= 3;
            if (Math.abs(x) > HL - 1.5f) s -= 3;
            if (s > best) { best = s; ba = a; }
        }
        p.tx = p.x + U.cos(ba) * 6; p.tz = p.z + U.sin(ba) * 6;
        float ahead = 99;
        for (Player o : opp.p) if (!o.off) ahead = Math.min(ahead, U.dist(o.x, o.z, p.x + U.cos(ba) * 4, p.z + U.sin(ba) * 4));
        p.effort = ahead > 5 ? 2 : 1;
    }
}
