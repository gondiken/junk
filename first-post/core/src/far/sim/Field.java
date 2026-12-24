package far.sim;

/**
 * The state of a move and its rules. There is no randomness here: a touch is resolved the moment it is made, by asking
 * who can reach the ball's path first, and the players then act that out.
 */
public final class Field {
    public static final int NONE = 0, GOAL = 1, SAVED = 2, CUT = 3, OUT = 4, RECEIVED = 5, LOOSE = 6;
    public static final int SETTLE = 24;

    public Man[] men;
    public int holder, touches;
    public float ballX, ballY = Flight.R, ballZ;
    /** Defender pace and delay; keeper reach speed and delay. */
    public float dSpeed = 5.4f, dDelay = 0.34f, kSpeed = 4.4f, kDelay = 0.30f;
    public Boots boots = Boots.PLAIN;

    // The touch being played out.
    public final Flight flight = new Flight();
    public Kick kick;
    public int result, who = -1, when, step, settle;
    public boolean moving;

    public Field copy() {
        Field f = new Field();
        f.set(this);
        return f;
    }

    /** Copies everything except a touch in progress. */
    public void set(Field o) {
        men = new Man[o.men.length];
        for (int i = 0; i < men.length; i++) men[i] = o.men[i].copy();
        holder = o.holder; touches = o.touches; ballX = o.ballX; ballY = o.ballY; ballZ = o.ballZ;
        dSpeed = o.dSpeed; dDelay = o.dDelay; kSpeed = o.kSpeed; kDelay = o.kDelay; boots = o.boots;
        moving = false; result = NONE; who = -1; step = settle = 0; kick = null;
    }

    public Man keeper() {
        for (Man m : men) if (m.keeper) return m;
        return null;
    }

    /** Hands the ball to the holder's feet. */
    public void place() {
        Man h = men[holder];
        float d = (float) Math.hypot(h.x, h.z);
        ballX = h.x + foot(h, d, 0); ballZ = h.z + foot(h, d, 1); ballY = Flight.R;
        h.face = (float) Math.atan2(-h.x, h.z);
    }

    /** From the holder to the ball: a step towards goal, off the right boot so it can be seen from behind. */
    private static float foot(Man h, float d, int axis) { return axis == 0 ? (-h.x * 0.5f + h.z * 0.36f) / d : (-h.z * 0.5f - h.x * 0.36f) / d; }

    // ---- Deciding ----------------------------------------------------------------------------------------------

    /** Starts a touch and decides its outcome. */
    public void strike(Kick k) {
        kick = k;
        flight.build(ballX, ballY, ballZ, k, boots);
        decide();
        moving = true;
        step = 0;
        settle = 0;
        touches++;
        Man h = men[holder];
        h.act(ballY > 0.9f ? Man.HEAD : Man.KICK, flight.length / 30f, 0);
        h.face = (float) Math.atan2(flight.x[Math.min(3, flight.n - 1)] - ballX, -(flight.z[Math.min(3, flight.n - 1)] - ballZ));
        // A run that waits for its own pass starts now.
        if (h.from == 99) h.from = touches;
    }

    /** The team-mate who could reach a pass, leaving rivals out of it; -1 for nobody. */
    public int finds(Flight f) { mate(f, 6, Math.min(f.out >= 0 ? f.out : f.n - 1, f.n - 1) + 1); return who2; }
    public int when(Flight f, int man) { return man < 0 ? 0 : when2; }
    private int who2, when2;

    /** Team-mates go for the ball closest to where the line was drawn to, between two steps of its flight. */
    private void mate(Flight f, int start, int stop) {
        who2 = -1;
        float score = 1e9f;
        for (int i = 0; i < men.length; i++) {
            Man m = men[i];
            if (!m.ours || i == holder) continue;
            for (int t = start; t < stop; t++) {
                if (f.y[t] > 2.25f) continue;
                float d = (float) Math.hypot(f.x[t] - m.x, f.z[t] - m.z), can = 0.75f + 7.0f * Math.max(0, t * Flight.DT - 0.10f);
                if (d > can) continue;
                float s = Math.abs(t - f.end) + (f.y[t] > 1.2f ? 5 : 0) + d * 1.5f;
                if (s < score) { score = s; who2 = i; when2 = t; }
            }
        }
    }

    private void decide() {
        Flight f = flight;
        int limit = f.goal >= 0 ? f.goal : f.out >= 0 ? f.out : f.n - 1;
        int best = limit + 1, by = -1;
        boolean toGoal = f.goal >= 0 || kick.shot;
        for (int i = 0; i < men.length; i++) {
            Man m = men[i];
            if (m.ours) continue;
            int t = m.keeper ? toGoal ? save(m, limit) : claim(m, limit) : reach(m, limit, toGoal && f.frame < 0);
            if (t >= 0 && t < best) { best = t; by = i; }
        }
        // Team-mates only get it if they are there before any opponent.
        mate(f, toGoal ? f.frame >= 0 ? f.frame + 6 : limit + 1 : 6, Math.min(best, limit + 1));
        int pick = who2, pt = when2;
        if (pick >= 0) { result = RECEIVED; who = pick; when = pt; return; }
        if (by >= 0) { result = men[by].keeper ? SAVED : CUT; who = by; when = best; return; }
        who = -1;
        if (f.goal >= 0) { result = GOAL; when = f.goal; }
        else if (f.out >= 0) { result = OUT; when = f.out; }
        else { result = LOOSE; when = Math.min(f.n - 1, f.end + 60); }
    }

    private int reach(Man m, int limit, boolean shot) {
        Flight f = flight;
        for (int t = 2; t <= limit; t++) {
            float dx = f.x[t] - m.x, dz = f.z[t] - m.z, d = dx * dx + dz * dz;
            if (f.y[t] > (m.wall ? 2.0f : 2.1f)) continue;
            float s = t * Flight.DT, r = 0.5f;
            if (!m.wall) r += shot ? Math.min(0.55f, 3f * Math.max(0, s - dDelay * 0.7f)) : dSpeed * Math.max(0, s - dDelay);
            if (d <= r * r) return t;
        }
        return -1;
    }

    /** A keeper coming for a pass. */
    private int claim(Man m, int limit) {
        Flight f = flight;
        for (int t = 2; t <= limit; t++) {
            if (f.y[t] > 2.5f || f.z[t] > 10 || Math.abs(f.x[t]) > 9) continue;
            float d = (float) Math.hypot(f.x[t] - m.x, f.z[t] - m.z);
            if (d <= 0.8f + kSpeed * 0.95f * Math.max(0, t * Flight.DT - kDelay - 0.05f)) return t;
        }
        return -1;
    }

    /** Whether a shot is stopped, and when. */
    private int save(Man m, int limit) {
        Flight f = flight;
        // The keeper moves for where the ball seems to be going once it has been seen, so late bend buys room.
        int r = Math.max(1, Math.min(limit, (int) (kDelay * Flight.RATE)));
        float vz = f.z[r] - f.z[r - 1], guess = Math.abs(vz) < 0.02f ? f.x[limit] : f.x[r] + (f.x[r] - f.x[r - 1]) / vz * (f.z[limit] - f.z[r]);
        float fooled = Math.min(1.1f, Math.max(0, Math.abs(guess - f.x[limit]) - 0.15f) * 0.6f), top = 1.35f + kSpeed * 0.3f;
        for (int t = 1; t <= limit; t++) {
            float s = t * Flight.DT;
            // Under a high ball the keeper backs towards the line.
            float kz = kick.lift ? Math.max(Math.min(m.z, 0.35f), m.z - 3.4f * Math.max(0, s - kDelay)) : m.z;
            float dx = f.x[t] - m.x, dz = f.z[t] - kz, y = f.y[t], side = Math.max(0.55f, 0.55f + Math.min(top, kSpeed * Math.max(0, s - kDelay)) + 1.7f * Math.max(0, s - 0.65f) - fooled);
            float up = Math.min(1.7f, 0.95f + 1.9f * Math.max(0, s - kDelay * 0.7f)), hy = (y - 0.95f) / (y > 0.95f ? up : 1.6f);
            if ((dx * dx + dz * dz) / (side * side) + hy * hy <= 1) return t;
        }
        return -1;
    }

    /** How far a defender's body covers right now; drawn as the ring at their feet. */
    public float cover() { return 0.5f + dSpeed * 0.35f; }

    // ---- Playing out -------------------------------------------------------------------------------------------

    /** One sixtieth of a second. Returns true when the touch is over. */
    public boolean tick() {
        if (!moving) return true;
        if (settle > 0) {
            settle--;
            Man h = men[holder];
            float d = (float) Math.hypot(h.x, h.z);
            others(-1);
            boolean clear = d > 6;
            for (Man m : men) if (!m.ours && Math.hypot(m.x - h.x + h.x / d, m.z - h.z + h.z / d) < 1.5f) clear = false;
            h.go(h.x - h.x / d * 4, h.z - h.z / d * 4, clear ? 3.6f : 0.4f, 30);
            pose(h, true);
            h.face = turn(h.face, (float) Math.atan2(-h.x, h.z), 9 * Flight.DT);
            float k = 0.14f;
            ballX += (h.x + foot(h, d, 0) - ballX) * k + h.vx * Flight.DT * (1 - k);
            ballZ += (h.z + foot(h, d, 1) - ballZ) * k + h.vz * Flight.DT * (1 - k);
            ballY += (Flight.R - ballY) * 0.25f;
            if (settle == 0) { place(); moving = false; return true; }
            return false;
        }
        step++;
        int i = Math.min(step, flight.n - 1);
        ballX = flight.x[i]; ballY = flight.y[i]; ballZ = flight.z[i];
        others(who);
        if (who >= 0) meet(men[who], i);
        if (step < when) return false;
        if (result == RECEIVED) {
            holder = who;
            Man h = men[holder];
            h.at = h.route.length;
            if (ballY > 1.2f) {
                // Up in the air: time stops with the ball at the forehead.
                h.x = ballX + ballX / dist(ballX, ballZ) * 0.3f; h.z = ballZ + ballZ / dist(ballX, ballZ) * 0.3f;
                h.face = (float) Math.atan2(-h.x, h.z);
                moving = false;
                return true;
            }
            settle = SETTLE;
            return false;
        }
        moving = false;
        return true;
    }

    private static float dist(float a, float b) { return Math.max(0.1f, (float) Math.hypot(a, b)); }

    /** Keeps moving after a goal or a lost ball, for show only. */
    public void after() {
        step++;
        int i = Math.min(step, flight.n - 1);
        if (result == GOAL || result == OUT || result == LOOSE) { ballX = flight.x[i]; ballY = flight.y[i]; ballZ = flight.z[i]; }
        for (int k = 0; k < men.length; k++) {
            Man m = men[k];
            if (k == who) {
                // A keeper who has dived stays down with the ball.
                if (m.act == Man.DIVE) m.actT = Math.min(m.actT, 0.9f);
                boolean down = m.act == Man.DIVE && step > when + 14;
                if (m.act != Man.DIVE) m.go(m.x, m.z, 1, 14);
                ballX += (m.x + (m.act == Man.DIVE ? 0 : (float) Math.sin(m.face) * 0.35f) + (m.act == Man.DIVE ? m.actX * 1.25f : 0) - ballX) * 0.25f;
                ballZ += (m.z - (float) Math.cos(m.face) * 0.35f - ballZ) * 0.2f;
                ballY += ((!m.keeper ? Flight.R : m.act == Man.DIVE ? down ? 0.22f : m.actY : Math.max(0.9f, Math.min(1.7f, m.actY))) - ballY) * 0.25f;
            } else m.go(m.x, m.z, 1, 9);
            pose(m, false);
        }
    }

    /** Everyone without a part in this touch keeps their run, mark or place. */
    private void others(int busy) {
        for (int i = 0; i < men.length; i++) {
            Man m = men[i];
            if (i == busy || settle > 0 && i == holder) continue;
            if (m.ours) {
                if (i == holder && step < 14) { m.go(m.x, m.z, 1, 22); pose(m, true); continue; }
                if (touches >= m.from && m.running()) {
                    float tx = m.route[m.at * 2], tz = m.route[m.at * 2 + 1];
                    m.go(tx + (tx - m.x) * 0.3f, tz + (tz - m.z) * 0.3f, m.speed, 20);
                    if (Math.hypot(tx - m.x, tz - m.z) < 0.7f) m.at++;
                } else m.go(m.x, m.z, 1, 14);
            } else if (m.keeper) {
                float d = dist(ballX, ballZ), off = Math.max(0.7f, Math.min(3.6f, 0.6f + (d - 7) * 0.13f));
                m.go(ballX / d * off * 1.25f, ballZ / d * off, 3.6f, 14);
            } else if (!m.wall) {
                if (m.mark >= 0) {
                    Man a = men[m.mark];
                    float d = dist(a.x, a.z), bx = ballX - a.x, bz = ballZ - a.z, bd = dist(bx, bz);
                    m.go(a.x - a.x / d * 1.5f + bx / bd * 0.7f, a.z - a.z / d * 1.5f + bz / bd * 0.7f, dSpeed * 0.92f, 16);
                } else m.go(m.hx + (ballX - m.hx) * 0.22f, Math.max(1.5f, m.hz + Math.min(0, ballZ - 3 - m.hz) * 0.5f), dSpeed * 0.8f, 14);
            }
            pose(m, true);
        }
    }

    /** Brings the player who reaches the ball to it on time. */
    private void meet(Man m, int i) {
        int left = when - step;
        float tx = flight.x[Math.min(when, flight.n - 1)], tz = flight.z[Math.min(when, flight.n - 1)], ty = flight.y[Math.min(when, flight.n - 1)];
        if (m.keeper) {
            if (left <= 0 || step < (int) (kDelay * Flight.RATE)) { if (step >= when) endKeeper(m, tx, ty, tz); pose(m, true); return; }
            boolean dive = Math.abs(tx - m.x) > 0.8f;
            if (dive && m.act != Man.DIVE) m.act(Man.DIVE, Math.signum(tx - m.x), ty);
            // The hands arrive, not the feet.
            float gx = dive ? tx - Math.signum(tx - m.x) * 0.9f : tx;
            m.vx = (gx - m.x) / (left * Flight.DT); m.vz = (Math.min(tz, m.z + 2) - m.z) / (left * Flight.DT);
            m.x += m.vx * Flight.DT; m.z += m.vz * Flight.DT;
            pose(m, true);
            return;
        }
        if (left <= 0) { pose(m, true); return; }
        // Stop a stride short: the ball is met with the foot, the chest or the head.
        float dx = tx - m.x, dz = tz - m.z, d = (float) Math.sqrt(dx * dx + dz * dz), keep = m.ours ? 0.3f : 0.4f, go = Math.max(0, d - keep), sp = go / (left * Flight.DT);
        float nx = d > 0.01f ? dx / d * sp : 0, nz = d > 0.01f ? dz / d * sp : 0, blend = left < 12 ? 1 : 0.16f;
        m.vx += (nx - m.vx) * blend; m.vz += (nz - m.vz) * blend;
        m.x += m.vx * Flight.DT; m.z += m.vz * Flight.DT;
        if (left == 9) {
            if (ty > 1.5f) m.act(Man.HEAD, 0, 0);
            else if (!m.ours && d > 0.8f) m.act(Man.SLIDE, 0, 0);
        }
        pose(m, true);
    }

    private void endKeeper(Man m, float tx, float ty, float tz) {
        if (m.act != Man.DIVE) m.act(Man.CATCH, 0, ty);
    }

    static float turn(float a, float b, float max) {
        float d = b - a;
        while (d > Math.PI) d -= 2 * Math.PI;
        while (d < -Math.PI) d += 2 * Math.PI;
        return a + Math.max(-max, Math.min(max, d));
    }

    private void pose(Man m, boolean live) {
        float sp = (float) Math.sqrt(m.vx * m.vx + m.vz * m.vz);
        m.stride += sp * Flight.DT;
        m.actT += Flight.DT;
        if (m.act == Man.DIVE && m.actT < 1.2f) return;
        float look = sp > 1.6f && !m.keeper ? (float) Math.atan2(m.vx, -m.vz) : (float) Math.atan2(ballX - m.x, -(ballZ - m.z));
        if (m.actT > 0.25f || m.act != Man.KICK) m.face = turn(m.face, look, 8 * Flight.DT);
    }
}
