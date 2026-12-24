package far.sim;

/**
 * The state of a move and its rules. There is no randomness here: the moment the ball is struck, the outcome is decided by asking
 * who can reach its path first, given how people really speed up, and the players then act that out.
 */
public final class Field {
    public static final int NONE = 0, GOAL = 1, SAVED = 2, CUT = 3, OUT = 4, RECEIVED = 5, LOOSE = 6;
    /** Steps of backswing before the boot meets the ball, and steps to bring a pass under control. */
    public static final int WIND = 13, SETTLE = 26;
    private static final float DT = Flight.DT, RUN = 7.4f;
    /** Ground covered and speed caught up after each number of steps; see Man.reaches. */
    private static final float[] GLIDE = new float[Flight.MAX + 1];
    static { for (int i = 0; i < GLIDE.length; i++) GLIDE[i] = Man.glide(i * DT); }

    public Man[] men;
    public int holder, touches;
    public float ballX, ballY = Flight.R, ballZ;
    /** Defender pace and delay; keeper quickness and delay. */
    public float dSpeed = 5.4f, dDelay = 0.34f, kSpeed = 4.4f, kDelay = 0.30f;
    public Boots boots = Boots.PLAIN;

    // The touch being played out.
    public final Flight flight = new Flight();
    public Kick kick;
    public int result, who = -1, when, step, settle, wind;
    public boolean moving;
    /** The ball once somebody has touched it and it is nobody's. */
    private final Ball loose = new Ball();
    private boolean free, held;
    private float bvx, bvy, bvz;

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
        moving = false; result = NONE; who = -1; step = settle = wind = 0; kick = null; free = held = false; diving = false;
    }

    public Man keeper() {
        for (Man m : men) if (m.keeper) return m;
        return null;
    }

    /** Puts the ball at the holder's feet. */
    public void place() {
        Man h = men[holder];
        float d = dist(h.x, h.z);
        ballX = h.x + foot(h, d, 0); ballZ = h.z + foot(h, d, 1); ballY = Flight.R;
        h.face = (float) Math.atan2(-h.x, h.z);
    }

    /** From the holder to the ball: a step towards goal, off the right boot so it can be seen from behind. */
    private static float foot(Man h, float d, int axis) { return axis == 0 ? (-h.x * 0.58f + h.z * 0.30f) / d : (-h.z * 0.58f - h.x * 0.30f) / d; }

    // ---- Deciding ----------------------------------------------------------------------------------------------

    /** Starts a touch: the backswing first, then contact. */
    public void strike(Kick k) {
        kick = k;
        moving = true;
        step = settle = 0;
        free = held = false;
        result = NONE;
        wind = high() ? 3 : WIND;
        Man h = men[holder];
        h.act(high() ? Man.HEAD : Man.KICK, Math.min(1, dist(k.tx - ballX, (k.shot ? 0 : k.tz) - ballZ) / 30f + (k.shot ? 0.35f : 0)), 0);
        if (high()) h.actT = 0.12f;
    }

    private boolean high() { return ballY > 0.9f; }

    /** How everybody will stand when the boot meets the ball. Touches are judged from here. */
    public Field ready() {
        Field f = copy();
        for (int i = f.high() ? 3 : WIND; i > 0; i--) f.others(-1);
        return f;
    }

    /** Works out what comes of a touch without moving anybody. Only meaningful on a field made by ready(), or at contact. */
    public int judge(Kick k) {
        kick = k;
        flight.build(ballX, ballY, ballZ, k, boots);
        decide();
        return result;
    }

    /**
     * Picks between a ball along the ground and one through the air the way a good player would: low unless somebody is in the way
     * or it falls short of the person it is meant for.
     */
    public Kick choose(Kick k) {
        k.lift = false;
        int low = judge(k), miss = Math.abs(when - flight.end);
        if (k.shot) {
            if (low != CUT) return k;
            k.lift = true;
            if (judge(k) == CUT) { k.lift = false; judge(k); }
            return k;
        }
        if (low == RECEIVED && miss < 24) return k;
        k.lift = true;
        if (judge(k) != RECEIVED || low == RECEIVED && Math.abs(when - flight.end) >= miss) { k.lift = false; judge(k); }
        return k;
    }

    private void contact() {
        judge(kick);
        touches++;
        Man h = men[holder];
        // A run that waits for its own pass starts now.
        if (h.from == 99) h.from = touches;
        if (flight.goal >= 0 || kick.shot) plan();
    }

    /** The team-mate who could reach a pass, leaving rivals out of it; -1 for nobody. */
    public int finds(Flight f) { mate(f, 6, Math.min(f.out >= 0 ? f.out : f.n - 1, f.n - 1) + 1); return who2; }
    public int when(Flight f, int man) { return man < 0 ? 0 : when2; }
    private int who2, when2;

    private boolean gets(Man m, Flight f, int t, float delay, float top, float room) {
        int s = Math.max(0, t - (int) (delay * Flight.RATE));
        float g = GLIDE[s], dx = f.x[t] - m.x - m.vx * g, dz = f.z[t] - m.z - m.vz * g, r = room + top * (s * DT - g);
        return dx * dx + dz * dz <= r * r;
    }

    /** Team-mates go for the ball closest to where the line was drawn to, between two steps of its flight. */
    private void mate(Flight f, int start, int stop) {
        who2 = -1;
        float score = 1e9f;
        for (int i = 0; i < men.length; i++) {
            Man m = men[i];
            if (!m.ours || i == holder) continue;
            for (int t = start; t < stop; t++) {
                if (f.y[t] > 2.25f || !gets(m, f, t, 0.08f, RUN, 0.65f)) continue;
                float s = Math.abs(t - f.end) + (f.y[t] > 1.2f ? 5 : 0) + 1.5f * (float) Math.hypot(f.x[t] - m.x, f.z[t] - m.z);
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
        mate(f, toGoal ? f.frame >= 0 ? f.frame + 8 : limit + 1 : 6, Math.min(best, limit + 1));
        if (who2 >= 0) { result = RECEIVED; who = who2; when = when2; return; }
        if (by >= 0) { result = men[by].keeper ? SAVED : CUT; who = by; when = best; return; }
        who = -1;
        if (f.goal >= 0) { result = GOAL; when = f.goal; }
        else if (f.out >= 0) { result = OUT; when = f.out; }
        else { result = LOOSE; when = Math.min(f.n - 1, f.end + 60); }
    }

    private int reach(Man m, int limit, boolean shot) {
        Flight f = flight;
        for (int t = 2; t <= limit; t++) {
            if (f.y[t] > (m.wall ? 1.95f : 2.05f)) continue;
            if (m.wall) { if (Math.hypot(f.x[t] - m.x, f.z[t] - m.z) < 0.38f) return t; }
            // A leg or a slide reaches further along the ground than a body does higher up.
            else if (gets(m, f, t, shot ? dDelay * 0.8f : dDelay, dSpeed * 1.12f, f.y[t] < 0.6f ? 0.85f : 0.5f)) {
                // Nobody has time to move for a ball struck at them, but only a body in the way stops it.
                if (t * DT < dDelay && Math.hypot(f.x[t] - m.x, f.z[t] - m.z) > 0.42f) continue;
                return t;
            }
        }
        return -1;
    }

    /** A keeper coming for a pass. */
    private int claim(Man m, int limit) {
        Flight f = flight;
        for (int t = 2; t <= limit; t++) {
            if (f.y[t] > 2.6f || f.z[t] > 11 || f.z[t] < 0.1f || Math.abs(f.x[t]) > 10) continue;
            if (gets(m, f, t, kDelay + 0.05f, 3.4f + 0.45f * kSpeed, 0.85f)) return t;
        }
        return -1;
    }

    // ---- The keeper --------------------------------------------------------------------------------------------

    /** How far to the side a keeper's hands can be after seeing the ball for t seconds. */
    private float span(float t) {
        if (t <= 0) return 0.5f;
        return 0.5f + 0.80f * Math.min(1, t / 0.26f) + (1.5f + 0.40f * kSpeed) * Math.max(0, t - 0.13f);
    }

    /** The highest and, for a ball near the ground, the slowest places to get to. */
    private static float ceiling(float side) { return side < 0.7f ? 2.72f : 2.72f - 0.21f * (side - 0.7f); }

    private int save(Man m, int limit) {
        Flight f = flight;
        // The keeper moves for where the ball seems to be going once it has been seen, so late bend buys a little room.
        int r = Math.max(1, Math.min(limit, (int) ((kDelay + 0.1f) * Flight.RATE)));
        float vz = f.z[r] - f.z[r - 1], guess = Math.abs(vz) < 0.02f ? f.x[limit] : f.x[r] + (f.x[r] - f.x[r - 1]) / vz * (f.z[limit] - f.z[r]);
        float fooled = Math.min(0.55f, Math.max(0, Math.abs(guess - f.x[limit]) - 0.15f) * 0.5f);
        for (int t = 1; t <= limit; t++) {
            float s = t * DT, y = f.y[t], dz = f.z[t] - m.z, dx = Math.abs(f.x[t] - m.x);
            if (Math.abs(dz) > 1.3f) continue;
            float side = Math.max(0.42f, span(s - kDelay - (y < 0.5f ? 0.05f : 0)) - fooled), d = (float) Math.sqrt(dx * dx + 0.6f * dz * dz);
            if (d <= side && y <= ceiling(d) && (s > kDelay || y < 1.9f)) return t;
        }
        return -1;
    }

    /** A keeper's leap: two quick steps, a push, a flight that gravity decides, a landing and a slide. Times count from when the ball was seen. */
    private boolean diving, parry;
    private int kMan;
    private float kx, kz, kd, kv, kzTo, tPush, tMeet, upV, phi, land, tx, ty, tz;
    private static final float ARMS = 1.20f, STAND = 0.97f, LEAP = 0.74f;

    private void plan() {
        Flight f = flight;
        diving = false;
        for (int i = 0; i < men.length; i++) if (men[i].keeper) {
            Man m = men[i];
            kMan = i;
            boolean saves = result == SAVED && who == i;
            int t = when;
            if (!saves) {
                // Goes for it all the same: to wherever the hands can get by the time the ball is level.
                int lim = f.goal >= 0 ? f.goal : f.out >= 0 ? f.out : f.n - 1;
                t = Math.min(lim, f.end);
                while (t > 1 && f.z[t] < m.z) t--;
                if (result == CUT || result == RECEIVED || Math.abs(f.x[t]) > Flight.GW + 1.4f || f.y[t] > Flight.GH + 1) return;
            }
            float avail = t * DT - kDelay, side = Math.signum(f.x[t] - m.x), d = Math.abs(f.x[t] - m.x), y = f.y[t];
            if (!saves) { d = Math.min(d, Math.max(0.5f, span(avail) - 0.22f)); y = Math.min(y, ceiling(d) - 0.10f); }
            if (avail < 0.10f && !saves) return;
            avail = Math.max(avail, 0.12f);
            diving = true;
            kx = m.x; kz = m.z; tMeet = avail; land = -1;
            tx = m.x + side * d; ty = y; tz = Math.max(m.z - 0.8f, Math.min(m.z + 0.9f, f.z[t]));
            parry = d > 1.75f || d > 0.9f && f.speed(t) > 20 || y > 2.4f;
            kd = side;
            if (d < 0.8f) { phi = -1; return; }
            // The lower the ball and the longer the stretch, the flatter the body.
            phi = Math.min(1.25f, 0.06f + 0.80f * Math.min(1, Math.max(0, y - 0.2f) / 2.1f) + Math.max(0, 1.7f - d) * 0.55f);
            float hx = d - ARMS * (float) Math.cos(phi), hy = Math.max(0.20f, Math.min(1.45f, y - ARMS * (float) Math.sin(phi)));
            float air = Math.min(avail * 0.58f, 0.22f + 0.07f * y);
            tPush = avail - air;
            kv = Math.max(0.2f, hx) / (tPush * 0.5f + air);
            kzTo = (tz + 0.15f - m.z) / (tPush * 0.5f + air);
            upV = (hy - LEAP + 0.5f * Ball.GRAV * air * air) / air;
            return;
        }
    }

    private void leap(Man m, float t) {
        if (t < 0) { m.hip += (-0.13f - m.hip) * 0.2f; m.vx *= 0.8f; m.vz *= 0.8f; m.hand = 0; return; }
        float ox = m.x, oz = m.z, up = 0;
        if (phi < 0) {
            // Close enough to take standing up: get behind it, crouch or jump as it needs.
            float left = tMeet - t, rise = ty > 1.95f ? ty - 1.95f : ty < 0.8f ? -0.42f * (1 - ty / 0.8f) : -0.05f;
            if (left > 0) { m.x += (tx - kd * 0.05f - m.x) * Math.min(1, DT / left * 1.6f); m.z += (Math.min(tz, kz + 0.2f) - m.z) * Math.min(1, DT / left) * 0.5f; }
            float k = left > 0 ? Math.max(0, 1 - left / 0.24f) : ty > 1.95f ? Math.max(0, 1 + left / 0.24f) : 1;
            m.hip += (rise * k - m.hip) * 0.45f;
            if (m.act != Man.CATCH) m.act(Man.CATCH, kd, ty);
            m.hand += (1 - m.hand) * 0.25f;
        } else {
            if (m.act != Man.DIVE) m.act(Man.DIVE, kd, ty);
            float lean = 1.5708f - phi, v = kv, y;
            if (t < tPush) {
                float u = t / tPush;
                v = kv * u;
                // Dip, then drive up off the far leg.
                y = STAND - 0.13f + (LEAP - STAND + 0.13f) * u - 0.10f * (float) Math.sin(Math.PI * u);
                m.roll = 0.30f * lean * u * u;
                m.hand = Math.max(0, u - 0.5f);
            } else {
                float a = t - tPush, whole = tMeet - tPush, q = a / whole;
                y = LEAP + upV * a - 0.5f * Ball.GRAV * a * a;
                m.roll = q < 1 ? lean * (0.30f + 0.70f * q) : Math.min(1.52f, lean + (a - whole) * 3.2f);
                m.hand = Math.min(1, 0.5f + q);
                if (land < 0 && y < 0.21f && (upV - Ball.GRAV * a < 0)) land = t;
                if (land >= 0) {
                    float s = t - land;
                    // A thump, a little give, and a slide to a stop.
                    y = 0.19f + 0.05f * (float) (Math.sin(Math.min(1, s / 0.22f) * Math.PI));
                    v = Math.max(0, kv - 7.5f * s);
                    m.roll = Math.min(1.52f, m.roll);
                    if (s > 1.1f) { float g = Math.min(1, (s - 1.1f) / 0.9f); g = g * g * (3 - 2 * g); m.roll *= 1 - g; y += (STAND - 0.1f - y) * g; up = g; if (!(result == SAVED && !parry)) m.hand *= 1 - g; }
                }
            }
            m.x += kd * v * DT; m.z += kzTo * v / kv * DT;
            m.hip = y - STAND;
        }
        m.vx = (m.x - ox) * Flight.RATE; m.vz = (m.z - oz) * Flight.RATE;
        if (t <= tMeet) { m.handX = tx; m.handY = ty; m.handZ = tz; }
        else if (phi >= 0) {
            float e = 1.5708f - m.roll;
            m.handX = m.x + kd * ARMS * (float) Math.cos(e); m.handY = Math.max(0.14f, m.hip + STAND + ARMS * (float) Math.sin(e) * 0.9f); m.handZ = m.z + 0.15f;
            if (up > 0) {
                // Up again with the ball held to the chest.
                m.handX += (m.x + (float) Math.sin(m.face) * 0.30f - m.handX) * up; m.handY += (m.hip + STAND + 0.12f - m.handY) * up; m.handZ += (m.z - (float) Math.cos(m.face) * 0.30f - m.handZ) * up;
            }
        } else if (result == SAVED && !parry) {
            // Gathered in to the chest.
            m.handX += (m.x + (float) Math.sin(m.face) * 0.30f - m.handX) * 0.10f; m.handY += (1.12f - m.handY) * 0.10f; m.handZ += (m.z - (float) Math.cos(m.face) * 0.30f - m.handZ) * 0.10f;
            m.hip *= 0.93f;
        } else m.hand *= 0.92f;
    }

    /** How far a defender's body covers; drawn as the ground at their feet. */
    public float cover() { return 0.5f + dSpeed * 0.35f; }

    // ---- Playing out -------------------------------------------------------------------------------------------

    /** One sixtieth of a second. Returns true when the touch is over. */
    public boolean tick() {
        if (!moving) return true;
        if (wind > 0) {
            others(-1);
            windUp(men[holder]);
            if (--wind == 0) contact();
            return false;
        }
        if (settle > 0) return control();
        step++;
        int i = Math.min(step, flight.n - 1);
        ballX = flight.x[i]; ballY = flight.y[i]; ballZ = flight.z[i];
        others(who);
        if (who >= 0 && !(diving && who == kMan)) meet(men[who], i);
        if (step < when) return false;
        bvx = (flight.x[i] - flight.x[i - 1]) * Flight.RATE; bvy = (flight.y[i] - flight.y[i - 1]) * Flight.RATE; bvz = (flight.z[i] - flight.z[i - 1]) * Flight.RATE;
        if (result == RECEIVED) {
            holder = who;
            Man h = men[holder];
            h.at = h.route.length;
            if (ballY > 1.2f) {
                // Up in the air: time stops with the ball at the forehead.
                moving = false;
                return true;
            }
            settle = 60;
            // Most of the pace is taken off by the foot, thigh or chest that meets it.
            bvx = bvx * 0.22f + h.vx * 0.4f; bvz = bvz * 0.22f + h.vz * 0.4f; bvy = Math.max(-1, bvy * -0.1f);
            return false;
        }
        moving = false;
        touched();
        return true;
    }

    /** The holder steps up to the ball and swings. */
    private void windUp(Man h) {
        float dx = kick.tx - ballX, dz = (kick.shot ? 0 : kick.tz) - ballZ, d = dist(dx, dz);
        dx /= d; dz /= d;
        if (!high()) h.meet(ballX - dx * 0.30f + dz * 0.13f, ballZ - dz * 0.30f - dx * 0.13f, wind * DT);
        h.face = turn(h.face, (float) Math.atan2(dx, -dz), 14 * DT);
        pose(h, false);
    }

    /** Bringing a pass under control while walking on towards goal. */
    private boolean control() {
        settle--;
        Man h = men[holder];
        float d = dist(h.x, h.z);
        others(-1);
        boolean clear = d > 6;
        for (Man m : men) if (!m.ours && Math.hypot(m.x - h.x + h.x / d, m.z - h.z + h.z / d) < 1.5f) clear = false;
        float k = clear ? 2.6f : 0.2f;
        h.legs(-h.x / d * k, -h.z / d * k);
        pose(h, false);
        h.face = turn(h.face, (float) Math.atan2(-h.x, h.z), 7 * DT);
        float ex = h.x + foot(h, d, 0) - ballX, ez = h.z + foot(h, d, 1) - ballZ;
        bvx += (62 * ex + 14 * (h.vx - bvx)) * DT; bvz += (62 * ez + 14 * (h.vz - bvz)) * DT; bvy -= Ball.GRAV * DT;
        ballX += bvx * DT; ballY += bvy * DT; ballZ += bvz * DT;
        if (ballY < Flight.R) { ballY = Flight.R; bvy = bvy < -1.2f ? -0.35f * bvy : 0; }
        if (settle > 60 - SETTLE || settle > 0 && (ex * ex + ez * ez > 0.004f || ballY > 0.13f)) return false;
        settle = 0;
        ballY = Flight.R;
        moving = false;
        return true;
    }

    private static float dist(float a, float b) { return Math.max(0.1f, (float) Math.hypot(a, b)); }

    /** What a rival's touch does to the ball. */
    private void touched() {
        if (who < 0) return;
        Man m = men[who];
        flight.at(when, loose);
        loose.vx = bvx; loose.vy = bvy; loose.vz = bvz;
        float v = (float) Math.sqrt(bvx * bvx + bvz * bvz);
        free = true;
        held = false;
        if (m.keeper) {
            if (kick.shot && diving && parry) {
                // Pushed away: outwards and up, never back where it was going.
                loose.vx = kd * (3.0f + 0.16f * v); loose.vy = ty > 1.7f ? 2.6f : 1.7f; loose.vz = 1.2f + 0.13f * v;
            } else { held = true; free = false; }
        } else {
            float side = Math.signum((ballX - m.x) * bvz - (ballZ - m.z) * bvx);
            if (kick.shot) { loose.vx = -bvx * 0.22f - side * bvz / v * 3; loose.vz = -bvz * 0.22f + side * bvx / v * 3; loose.vy = 2.2f; }
            else { loose.vx = bvx * 0.18f; loose.vz = bvz * 0.18f; loose.vy = Math.max(0, bvy * -0.2f); }
        }
    }

    /** Keeps moving after a goal or a lost ball, for show only. */
    public void after() {
        step++;
        int i = Math.min(step, flight.n - 1);
        if (free) { loose.step(); loose.step(); ballX = loose.x; ballY = loose.y; ballZ = loose.z; }
        else if (!held) { ballX = flight.x[i]; ballY = flight.y[i]; ballZ = flight.z[i]; }
        for (int k = 0; k < men.length; k++) {
            Man m = men[k];
            if (m.keeper && diving) { leap(m, step * DT - kDelay); pose(m, true); }
            else if (k == who && free && !kick.shot) m.go(ballX - (float) Math.sin(m.face) * 0.35f, ballZ + (float) Math.cos(m.face) * 0.35f, 3);
            else m.legs(0, 0);
            if (!(m.keeper && diving)) pose(m, false);
        }
        apart(who);
        if (held) {
            Man m = men[who];
            if (!diving) {
                m.hand += (1 - m.hand) * 0.2f;
                m.handX += (m.x + (float) Math.sin(m.face) * 0.30f - m.handX) * 0.12f; m.handY += (1.12f - m.handY) * 0.12f; m.handZ += (m.z - (float) Math.cos(m.face) * 0.30f - m.handZ) * 0.12f;
            }
            ballX += (m.handX - ballX) * 0.5f; ballY += (Math.max(Flight.R, m.handY) - ballY) * 0.5f; ballZ += (m.handZ - ballZ) * 0.5f;
        }
    }

    /** Everyone without a part in this touch keeps their run, mark or place. */
    private void others(int busy) {
        for (int i = 0; i < men.length; i++) {
            Man m = men[i];
            if (m.keeper && diving && step > 0) { leap(m, step * DT - kDelay); pose(m, true); continue; }
            if (i == busy || (settle > 0 || wind > 0) && i == holder) continue;
            if (m.ours) {
                if (touches >= m.from && m.running() && i != holder) {
                    float dx = m.route[m.at * 2] - m.x, dz = m.route[m.at * 2 + 1] - m.z, d = dist(dx, dz);
                    boolean last = m.at * 2 + 2 >= m.route.length;
                    float v = last ? Math.min(m.speed, d * 1.6f) : m.speed;
                    m.legs(dx / d * v, dz / d * v);
                    if (d < (last ? 0.5f : 1.2f)) m.at++;
                } else m.legs(0, 0);
            } else if (m.keeper) {
                float d = dist(ballX, ballZ), off = Math.max(0.7f, Math.min(3.2f, 0.6f + (d - 7) * 0.12f));
                m.go(Math.max(-3, Math.min(3, ballX / d * off * 1.25f)), Math.max(0.5f, ballZ / d * off), 3.4f);
            } else if (!m.wall) {
                if (m.mark >= 0) {
                    Man a = men[m.mark];
                    float d = dist(a.x, a.z), bx = ballX - a.x, bz = ballZ - a.z, bd = dist(bx, bz);
                    m.go(a.x - a.x / d * 1.5f + bx / bd * 0.7f, a.z - a.z / d * 1.5f + bz / bd * 0.7f, dSpeed);
                } else m.go(m.hx + (ballX - m.hx) * 0.22f, Math.max(1.5f, m.hz + Math.min(0, ballZ - 3 - m.hz) * 0.5f), dSpeed * 0.8f);
            }
            pose(m, false);
        }
        apart(busy);
    }

    /** Nobody runs through anybody: bodies ease each other aside, except whoever is about to play the ball. */
    private void apart(int busy) {
        for (int i = 0; i < men.length; i++) for (int j = 0; j < i; j++) {
            Man a = men[i], b = men[j];
            if (a.wall && b.wall) continue;
            float dx = a.x - b.x, dz = a.z - b.z, d2 = dx * dx + dz * dz;
            if (d2 > 0.72f || d2 < 1e-6f) continue;
            float d = (float) Math.sqrt(d2), p = (0.85f - d) * 0.22f / d;
            boolean fa = i == busy || i == holder || a.wall || a.keeper, fb = j == busy || j == holder || b.wall || b.keeper;
            float ka = fa ? 0 : fb ? 1 : 0.5f, kb = fb ? 0 : fa ? 1 : 0.5f;
            // Slides round to the side rather than being pushed straight back.
            float sx = -dz * 0.6f, sz = dx * 0.6f;
            a.x += (dx + sx) * p * ka; a.z += (dz + sz) * p * ka; b.x -= (dx + sx) * p * kb; b.z -= (dz + sz) * p * kb;
        }
    }

    /** Brings the player who reaches the ball to it on time. */
    private void meet(Man m, int i) {
        int left = when - step, w = Math.min(when, flight.n - 1);
        float bx = flight.x[w], bz = flight.z[w], by = flight.y[w], wait = m.ours ? 0.08f : m.keeper ? kDelay : dDelay;
        if (left > 0 && step * DT >= Math.min(wait, when * DT * 0.6f)) {
            // Stop short of it: the ball is met with the foot, the chest, the head or the hands.
            float dx = bx - m.x, dz = bz - m.z, d = dist(dx, dz), keep = Math.min(d, m.keeper ? 0.40f : by > 1.2f ? 0.22f : m.ours ? 0.38f : 0.55f);
            m.meet(bx - dx / d * keep, bz - dz / d * keep, left * DT);
        } else m.legs(0, 0);
        if (left == 14 && by > 1.2f) m.act(Man.HEAD, 0, by);
        if (left == 10 && m.keeper) m.act(Man.CATCH, 0, by);
        if (left == 11 && !m.keeper && by <= 1.2f) {
            if (m.ours) m.act(Man.TRAP, by, 0);
            else if (Math.hypot(bx - m.x, bz - m.z) > 1.0 && by < 0.6f) m.act(Man.SLIDE, 0, 0);
            else m.act(kick.shot ? Man.BLOCK : Man.TRAP, by, 0);
        }
        if (m.keeper && left < 12) { m.hand += (1 - m.hand) * 0.25f; m.handX = bx; m.handY = by; m.handZ = bz; if (by > 2) m.hip += (by - 1.95f - m.hip) * 0.2f; }
        pose(m, false);
        if (m.ours && by > 1.2f && left < 14) m.face = turn(m.face, (float) Math.atan2(ballX - m.x, -(ballZ - m.z)), 9 * DT);
    }

    static float turn(float a, float b, float max) {
        float d = b - a;
        while (d > Math.PI) d -= 2 * Math.PI;
        while (d < -Math.PI) d += 2 * Math.PI;
        return a + Math.max(-max, Math.min(max, d));
    }

    /** Ground covered in one full cycle of two steps. */
    public static float cycle(float speed) { return 0.75f + 0.40f * speed; }

    private void pose(Man m, boolean flying) {
        float sp = (float) Math.sqrt(m.vx * m.vx + m.vz * m.vz);
        m.stride += sp * DT / cycle(sp);
        m.actT += DT;
        if (flying && m.act == Man.DIVE) return;
        if (!flying && !m.keeper) { m.hip *= 0.85f; m.roll *= 0.85f; }
        float look = sp > 2.2f && !m.keeper ? (float) Math.atan2(m.vx, -m.vz) : (float) Math.atan2(ballX - m.x, -(ballZ - m.z));
        if (m.wall) return;
        if (m.act == Man.KICK && m.actT < 0.45f) return;
        m.face = turn(m.face, look, (sp > 2.2f ? 7 : 4.5f) * DT);
    }
}
