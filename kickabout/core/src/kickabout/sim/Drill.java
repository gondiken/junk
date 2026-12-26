package kickabout.sim;

import kickabout.U;

import static kickabout.sim.Pitch.*;

/**
 * One of the coach's lessons: a small real situation, played with the real controls, in which only the idea being taught works.
 * Three good tries finish it. It can never stall: after LIMIT seconds it ends by itself.
 */
public final class Drill {
    public static final String[] TITLE = {"Find the free player", "Get in the way", "Away from the keeper", "Over the top", "Run or pass?", "Stand or slide?", "Switch player"};
    /** What to do, said once, in a child's words. */
    public static final String[] LINE = {"Pass to the one nobody guards.", "Stand between the ball and your goal.", "Shoot at the empty side.", "Someone in the way? Hold PASS to lift it.",
        "Space ahead: run. Someone close: pass.", "Coming at you: stand. Running past: slide.", "SWITCH to the player nearest your goal."};
    public static final int TRY = 0, GOOD = 1, BAD = 2;
    public static final float LIMIT = 75;
    /** What each figure is doing. */
    private static final int STAY = 0, PRESS = 1, GUARD = 2, CARRY = 3;

    public final int id;
    private final Match m;
    public int state, goods, fails;
    /** Seconds in the current state, and in the whole lesson, slow time counted as real. */
    public float t, total;
    /** Two or three words about what just happened. */
    public String said = "";
    public boolean over;
    /** The second kind of situation, in the lessons about choosing. */
    public boolean second;
    private static final float Z = -4;
    private int tries, flip;
    private Player me, press, free, guarded, guard;
    private final int[][] job = new int[2][11];
    private float homeX, homeZ, startX;
    private boolean lifted, passed;
    private Player lastOwner;

    Drill(Match m, int id) { this.m = m; this.id = id; }

    // ------------------------------------------------------------ the situations

    private Player put(int side, int slot, float x, float z, int j) {
        Player p = m.teams[side].p[slot];
        p.off = false; p.x = x; p.z = z; p.y = 0; p.vx = p.vz = 0; p.tx = x; p.tz = z; p.effort = 0; p.energy = 1;
        p.noTouch = p.tackleCd = p.slow = 0; p.set(Player.NORMAL, 0);
        job[side][slot] = j;
        return p;
    }

    void begin() {
        for (Team t : m.teams) for (Player p : t.p) { p.off = true; p.x = 70; p.z = 0; }
        m.owner = m.receiver = m.controlled = null; m.lastKicker = m.lastTouch = null; m.sinceKick = 9;
        press = free = guarded = guard = null; lifted = passed = false;
        state = TRY; t = 0; said = "";
        flip = tries++ % 2 == 0 ? 1 : -1;
        second = goods % 2 == 1;
        float s = flip;
        switch (id) {
            case Watch.FREE: case Watch.RUN: {
                boolean run = id == Watch.RUN && !second;
                // A little up the pitch from the middle, so that both team-mates stay clear of the thumbs.
                me = put(0, 8, 0, Z, STAY);
                Player a = put(0, 9, 11, Z - 6.5f * s, STAY), b = put(0, 10, 11, Z + 6.5f * s, STAY);
                guarded = a;
                guard = put(1, 5, 7.5f, Z - 4.2f * s, GUARD);
                if (run) { put(1, 6, 7.5f, Z + 4.2f * s, GUARD); press = put(1, 7, -6.5f, Z + 0.6f * s, PRESS); }
                else { free = b; press = put(1, 7, id == Watch.RUN ? 7.5f : 10, Z + 0.4f * s, PRESS); }
                break;
            }
            case Watch.OVER:
                me = put(0, 8, 0, 0, STAY);
                free = put(0, 10, 15.5f, 2 * s - 2, STAY);
                guard = put(1, 5, 7.7f, s - 1, GUARD); guarded = free;
                press = put(1, 7, -9, -2 * s, PRESS);
                break;
            case Watch.CORNER:
                me = put(0, 9, 25.5f, 4 * s - 2, STAY);
                put(1, 0, HL - 0.8f, 1.75f * s * (goods == 1 ? -1 : 1), STAY);
                press = put(1, 5, 14, 5 * s - 2, PRESS);
                break;
            case Watch.SIDE:
                me = put(0, 4, 3, -3 * s, STAY);
                press = put(1, 9, -1, 6 * s, CARRY);
                put(0, 0, -HL + 1, 0, STAY);
                break;
            case Watch.SLIDE:
                put(0, 0, -HL + 1, 0, STAY);
                if (!second) { me = put(0, 4, -7, 1.5f * s, STAY); press = put(1, 9, 6, 1.5f * s, CARRY); }
                else { me = put(0, 4, 2.5f, 3 * s, STAY); press = put(1, 9, 5, 6 * s, CARRY); }
                break;
            default:
                me = put(0, 4, 11, 7 * s, STAY);
                free = put(0, 2, -11, -2 * s, STAY);
                press = put(1, 9, 1, -6 * s, CARRY);
                put(0, 0, -HL + 1, 0, STAY);
        }
        boolean mine = id == Watch.FREE || id == Watch.RUN || id == Watch.OVER || id == Watch.CORNER;
        Player o = mine ? me : press;
        me.heading = mine ? 0 : U.atan2(o.z - me.z, o.x - me.x); o.heading = mine ? 0 : U.PI;
        for (Team t : m.teams) for (Player p : t.p) if (!p.off && p != me && p != o) p.heading = U.atan2(o.z - p.z, o.x - p.x);
        m.ball.set(o.x + (mine ? 0.6f : -0.6f), BALL_R, o.z);
        m.ball.vx = m.ball.vy = m.ball.vz = m.ball.curl = 0;
        m.owner = o; o.holdTime = 0; m.lastTouch = o; m.lastSide = o.side; m.controlled = me; lastOwner = o;
        startX = me.x;
        m.setPhase(Match.PLAY);
        m.emit(Match.E_CUT, -1, 0, null);
    }

    // ------------------------------------------------------------ every step

    /** Instead of the brain: everyone does the one thing the situation needs. */
    void move(float dt) {
        Ball b = m.ball;
        for (Team t : m.teams) for (Player p : t.p) {
            if (p.off) continue;
            if (m.owner == null && (p == m.receiver || job[p.side][p.slot] == GUARD || state != TRY)) {
                // Loose ball: whoever it is meant for, and whoever guards its line, goes to meet it.
                int i = m.brain.meet(p, p.runSpeed());
                if (i < Brain.N) { p.tx = m.brain.px[i]; p.tz = m.brain.pz[i]; p.effort = 2; continue; }
                if (p == m.receiver) { p.tx = m.brain.px[Brain.N - 1]; p.tz = m.brain.pz[Brain.N - 1]; p.effort = 2; continue; }
            }
            if (p.keeper()) { if (m.owner == null && p.side == 1) m.brain.guard(m.teams[1], p, dt); else { p.effort = 0; } continue; }
            switch (job[p.side][p.slot]) {
                case PRESS:
                    p.effort = state == TRY && !passed ? 1 : 0;
                    p.tx = b.x + b.vx * 0.15f; p.tz = b.z + b.vz * 0.15f;
                    break;
                case GUARD: {
                    if (m.owner == null) { p.effort = 0; break; }
                    // On the line to the team-mate being guarded, wherever the ball goes.
                    Player q = p == guard ? guarded : m.teams[0].p[10];
                    float k = id == Watch.OVER ? 0.5f : 0.74f;
                    p.tx = U.lerp(b.x, q.x, k); p.tz = U.lerp(b.z, q.z, k); p.effort = 2;
                    break;
                }
                case CARRY: {
                    float gx = -HL - p.x, gz = (id == Watch.SLIDE && second ? 7 * flip : 0) - p.z, d = U.len(gx, gz);
                    p.tx = p.x + gx / d * 6; p.tz = p.z + gz / d * 6;
                    p.effort = m.owner != p || state != TRY ? 0 : id == Watch.SLIDE && second ? 2 : 1;
                    break;
                }
                default: p.effort = 0;
            }
        }
    }

    /** Running speeds that make the point: nobody outruns the idea. */
    float pace(Player p) {
        if (p == m.controlled && p.side == 0) return 1;
        switch (job[p.side][p.slot]) {
            case PRESS: return id == Watch.CORNER ? 0.55f : id == Watch.OVER ? 0.62f : id == Watch.RUN && !second ? 1.12f : 0.72f;
            case CARRY: return id == Watch.SLIDE && second ? 0.98f : id == Watch.SLIDE ? 0.6f : fails >= 2 ? 0.7f : 0.85f;
            case GUARD: return 1.15f;
            default: return 1;
        }
    }

    /** Whether a standing challenge wins the ball: always from the front, never from behind. */
    float tackle(Player q) {
        if (state != TRY) return 0;
        if (q.side == 1) return 1;
        return m.watch.goalside(q, m.owner) ? 1 : 0;
    }

    /** A guard may not cut out a ball played over their head. */
    boolean cannotReach(Player p) { return lifted && p.side == 1 && !p.keeper(); }

    void kicked(Player p, boolean pass, boolean high) { if (p.side == 0 && pass) { passed = true; lifted = high; } }

    private void end(boolean good, String words) {
        if (state != TRY) return;
        state = good ? GOOD : BAD; t = 0; said = words;
        if (good) { goods++; fails = 0; } else fails++;
    }

    /** After each step of the match: has the try worked, or failed? */
    void judge(float dt) {
        // Slow time is counted in full, so the limit holds by the clock on the wall.
        float real = dt / slow();
        t += real; total += real;
        if (state != TRY) {
            if (t > (state == GOOD ? 1.25f : 1.7f)) { if (goods >= 3 || total > LIMIT) over = true; else begin(); }
            return;
        }
        Player o = m.owner;
        boolean ours = o != null && o.side == 0, turned = o != null && o != lastOwner;
        if (o != null) lastOwner = o;
        switch (id) {
            case Watch.FREE: case Watch.RUN: case Watch.OVER:
                if (o != null && o.side == 1) end(false, passed ? "Cut out" : id == Watch.RUN && second && t > 1.5f ? "Too close to run" : "Too slow");
                else if (id == Watch.RUN && !second) { if (ours && o.x > startX + 13) end(true, "All that space!"); else if (turned && o != me) end(false, "There was space to run"); }
                else if (turned && ours && passed) end(true, id == Watch.OVER ? "Over the top!" : "Free player!");
                break;
            case Watch.CORNER:
                if (m.phase == Match.GOAL) end(true, "Empty side!");
                else if (o != null && o.side == 1) end(false, o.keeper() ? "Straight at the keeper" : "Too slow");
                else if (m.phase != Match.PLAY) end(false, m.ball.y > GH ? "Too high. Let go sooner" : "Wide");
                else if (o == null && m.sinceKick > 0.3f && m.ball.vx < 0 && m.lastSide == 0) end(false, "Off the post");
                else if (o == null && m.sinceKick > 0.4f && !m.shotLive && m.lastSide == 1) end(false, "Straight at the keeper");
                break;
            default:
                if (ours) end(true, id == Watch.SLIDE ? second ? "Good slide!" : "Stood firm!" : id == Watch.SWITCH ? "Right player!" : "Good. You stood in the way");
                else if (id == Watch.SLIDE && second && m.lastTouch == me && o == null) end(true, "Good slide!");
                else if (m.lastTouch != null && m.lastTouch.side == 0 && o == null) end(true, "Won it!");
                else if (press.x < -HL + 15) end(false, id == Watch.SLIDE && second ? "Got away. Slide!" : id == Watch.SWITCH ? "Nobody in the way" : "Always behind");
        }
        if (state == TRY && (m.phase != Match.PLAY && m.phase != Match.GOAL)) end(false, "Out of play");
        if (state == TRY && (t > 15 || total > LIMIT)) end(false, "Too slow");
    }

    void hopped() { end(false, "Too soon"); }

    /** Time runs slowly while the idea is new, or keeps failing. */
    public float slow() { return state != TRY ? 1 : fails >= 2 || goods == 0 ? 0.5f : goods == 1 ? 0.75f : 1; }

    /** Whether the hand still shows how. */
    public boolean showing() { return state == TRY && (goods == 0 || goods == 1 && (id == Watch.RUN || id == Watch.SLIDE) || fails >= 2); }

    /** What a good player would do now: stick x and z in out[0], out[1]; button in out[2] (-1 none, 0 pass, 1 shoot or slide, 2 sprint); seconds to hold it in out[3]. */
    public boolean hint(float[] out) {
        out[0] = out[1] = 0; out[2] = -1; out[3] = 0.1f;
        if (state != TRY) return false;
        Player c = m.controlled;
        if (c == null) return false;
        float x, z;
        switch (id) {
            case Watch.FREE: case Watch.OVER:
                if (passed) return false;
                x = free.x - c.x; z = free.z - c.z; out[2] = 0; if (id == Watch.OVER) out[3] = 0.42f;
                break;
            case Watch.RUN:
                if (passed) return false;
                if (second) { x = free.x - c.x; z = free.z - c.z; out[2] = 0; } else { x = 1; z = 0; out[2] = 2; }
                break;
            case Watch.CORNER:
                if (m.owner != c) return false;
                x = 0.35f; z = m.teams[1].p[0].z > 0 ? -1 : 1; out[2] = 1; out[3] = 0.3f;
                break;
            case Watch.SWITCH:
                if (c != free) { out[2] = 0; return true; }
            // fall through: once switched, get in the way
            default: {
                if (id == Watch.SLIDE && second) { x = m.ball.x + m.ball.vx * 0.3f - c.x; z = m.ball.z + m.ball.vz * 0.3f - c.z; if (m.loose() && U.dist(c.x, c.z, m.ball.x, m.ball.z) < 3.2f) out[2] = 1; else out[2] = 2; break; }
                if (m.watch.goalside(c, press)) {
                    // In the way: wait for them, then step in.
                    if (U.dist(c.x, c.z, m.ball.x, m.ball.z) > 2.6f) return true;
                    x = m.ball.x - c.x; z = m.ball.z - c.z;
                } else {
                    if (!stand(spot)) return false;
                    x = spot[0] - c.x; z = spot[1] - c.z;
                    if (U.len(x, z) > 3) out[2] = 2;
                }
            }
        }
        float d = U.len(x, z) + 1e-3f;
        out[0] = x / d; out[1] = z / d;
        return true;
    }

    private final float[] spot = new float[2];

    /** Where the idea points on the pitch right now, to be marked while the hand still helps. */
    public boolean place(float[] out) {
        if (!showing()) return false;
        if (press != null && job[1][press.slot] == CARRY) return !m.watch.goalside(m.controlled, press) && stand(out);
        if (passed || id == Watch.CORNER) return false;
        if (id == Watch.RUN && !second) { out[0] = startX + 13; out[1] = Z; return true; }
        out[0] = free.x; out[1] = free.z;
        return true;
    }

    /** The place in the way: on the line from the ball to the middle of your goal, a few steps ahead of it. False in lessons without one. */
    public boolean stand(float[] out) {
        if (press == null || job[1][press.slot] != CARRY || id == Watch.SLIDE && second || state != TRY || m.owner != press) return false;
        float dx = -HL - m.ball.x, dz = -m.ball.z, d = U.len(dx, dz), a = Math.min(5, d * 0.5f);
        out[0] = m.ball.x + dx / d * a; out[1] = m.ball.z + dz / d * a;
        return true;
    }
}
