package bone.sim;

/** Decides for every piece of one side that no finger steers. */
public final class Brain {
    private final Match m;
    private final int side;
    public final Style style;
    /** Until the carrier decides again. */
    private float wait;
    private int thought;
    /** Winding up for a lunge: seconds left, and who. */
    public float winding;
    public Skater winder;
    private float windX, windZ, aimX, aimZ, calm;
    /** How long a rival leans back before a lunge. */
    /** How closely the one nearest to the puck goes at it: a team-mate does so all the more when a finger holds the pass. */
    private float keen;
    static final float PK = 0.9f;
    static final float LEAN = 0.44f;
    private float goX, goZ;
    private boolean firstTouch;
    private float heldFor;
    /** For lessons: somebody else moves these. */
    public boolean still;

    Brain(Match m, int side, Style style) {
        this.m = m;
        this.side = side;
        this.style = style;
    }

    void reset() {
        wait = 0.4f;
        winding = 0;
        winder = null;
        calm = 0.6f;
    }

    void got() {
        firstTouch = m.crossed < 0.05f || U.hash(m.seed + 5 * ++thought) < 0.35f;
        wait = firstTouch && U.hash(m.seed * 3 + thought) < style.first ? 0.05f : style.think * (0.5f + 0.6f * U.hash(m.seed + thought * 7));
        heldFor = 0;
        // Now and then it only tries its luck; else it works for a better chance.
        trying = U.hash(m.seed * 7 + thought * 3 + 1);
    }

    private float trying;

    private float ahead() { return side == 0 ? -1 : 1; }

    private boolean mine(Skater s) { return s.side == side && s.out <= 0 && (!(side == 0 && s == m.me) || m.resting()); }

    void run(float dt) {
        if (still) return;
        if (m.state == Match.GOAL) { rest(); return; }
        calm -= dt;
        Skater c = m.carrier;
        int has = c != null ? c.side : m.goingTo != null ? m.goingTo.side : m.keeper[0].hold > 0 ? 0 : m.keeper[1].hold > 0 ? 1 : -1;
        if (has == side) attack(dt, c);
        else if (has < 0) loose();
        else defend(dt, c);
        apart();
        // Without a finger it takes its place, but in no hurry.
        if (side == 0 && m.me != null && m.resting() && !m.coming() && m.me.out <= 0) { m.me.wantX *= idle(); m.me.wantZ *= idle(); }
    }

    /** Two of one side never stand shoulder to shoulder: whoever has nothing to do with the puck makes room. */
    private void apart() {
        for (Skater a : m.all) for (Skater b : m.all) {
            if (a == b || a.side != side || b.side != side || !mine(a) || b.out > 0 || a == m.carrier || a == m.goingTo || a == winder) continue;
            float dx = a.x - b.x, dz = a.z - b.z, d = U.len(dx, dz);
            boolean stays = U.len(a.x - m.px, a.z - m.pz) < U.len(b.x - m.px, b.z - m.pz) && b != m.carrier && b != m.goingTo && mine(b);
            if (d > ROOM || stays) continue;
            if (d < 0.05f) { dx = a.number > b.number ? 1 : -1; dz = 0; d = 1; }
            float k = 1.4f * (1 - d / ROOM);
            a.wantX += dx / d * k;
            a.wantZ += dz / d * k * 0.6f;
            float l = U.len(a.wantX, a.wantZ);
            if (l > 1) { a.wantX /= l; a.wantZ /= l; }
        }
    }

    private static final float ROOM = 2.4f;

    /** How keenly the player's piece skates while nobody steers it. */
    private float idle() { return 0.4f + 0.6f * helped(); }

    /** In the very first match the piece skates and passes well by itself, so that tapping about is enough; soon it is all up to the finger. */
    private float helped() { return m.brain[1].style.helps; }

    private void rest() {
        for (Skater s : m.all) {
            if (s.side != side || s.out > 0) continue;
            // The scorers drift together; the others turn away, each in its own way.
            if (m.scorer == side && m.shooter != null && s != m.shooter) go(s, m.shooter.x + (s.number - 1) * 1.2f, m.shooter.z - ahead() * 1.1f, 0.5f);
            else if (m.scorer == side) { s.wantX = 0.3f * U.sin(m.time * 2.2f); s.wantZ = -ahead() * 0.45f; }
            else { s.wantX = 0.12f * (s.number - 1); s.wantZ = -ahead() * 0.22f; }
        }
    }

    // ---- Moving ----

    /** Skates to a place, slowing down in time, round whatever stands in the way. */
    void go(Skater s, float x, float z, float hurry) {
        x = U.clamp(x, -m.rink.w + 0.8f, m.rink.w - 0.8f);
        z = U.clamp(z, -m.rink.l + 0.8f, m.rink.l - 0.8f);
        float dx = x - s.x, dz = z - s.z, d = U.len(dx, dz);
        if (d < 0.25f) { s.wantX = s.wantZ = 0; return; }
        dx /= d;
        dz /= d;
        for (float[] q : m.rink.rocks) {
            float ex = q[0] - s.x, ez = q[1] - s.z, e = U.len(ex, ez), a = (ex * dx + ez * dz);
            if (a < 0 || e > q[2] + 2.2f || a > d) continue;
            float off = ex * -dz + ez * dx;
            if (Math.abs(off) < q[2] + 0.6f) { float t = off > 0 ? -1 : 1; dx += -dz * t * 0.9f; dz += dx * t * 0.9f; }
        }
        for (Keeper k : m.keeper) {
            // Round the back of a goal, not through it.
            float g = k.line(m.rink) + (k.side == 0 ? 0.4f : -0.4f);
            if (Math.abs(s.z - g) < 2.2f && U.line(0, g, s.x, s.z, x, z) < 1.6f && Math.abs(s.x) < 2.6f && d > 1.2f) { dx += (s.x < 0 ? -1 : 1) * 0.8f; }
        }
        float l = Math.max(1e-4f, U.len(dx, dz)), near = U.sat(d / 1.8f);
        float w = hurry * (0.25f + 0.75f * near);
        s.wantX = dx / l * w;
        s.wantZ = dz / l * w;
    }

    /** Goes to where the puck and this skater can meet soonest. */
    public void meet(Skater s) {
        float x = m.px, z = m.pz, vx = m.pvx, vz = m.pvz, top = Math.max(3, s.kind.speed * s.fit);
        for (float t = 0; t < 2.2f; t += 0.08f) {
            float d = U.len(x - s.x, z - s.z);
            if (d < 0.5f + top * t * 0.85f) break;
            float v = U.len(vx, vz), k = v < 0.1f ? 0 : Math.max(0, 1 - Match.drag(v, m.light ? 0 : m.rink.white(x, z)) * 0.08f / v);
            vx *= k;
            vz *= k;
            float nx = x + vx * 0.08f, nz = z + vz * 0.08f;
            if (Math.abs(nx) > m.rink.w) { vx = -vx * m.rink.bounce; nx = x; }
            if (Math.abs(nz) > m.rink.l) { vz = -vz * m.rink.bounce; nz = z; }
            x = nx;
            z = nz;
        }
        go(s, x, z, 1);
        float d = U.len(x - s.x, z - s.z);
        // Arrive with speed: no braking in front of a loose puck.
        if (d > 0.3f) { float l = U.len(s.wantX, s.wantZ); if (l > 0.01f) { s.wantX /= l; s.wantZ /= l; } }
    }

    private void loose() {
        Skater first = m.nearest(side, null);
        for (Skater s : m.all) {
            if (!mine(s)) continue;
            if (s == first || side == 0 && m.me != null && first == m.me && s == m.nearest(side, m.me) && U.len(s.x - m.px, s.z - m.pz) < 3) meet(s);
            else if (style.chase > 1 && s == m.nearest(side, first)) meet(s);
            else {
                // One stays between the puck and our goal, one looks for a good place.
                float home = m.keeper[side].line(m.rink);
                go(s, m.px * 0.35f + (s.number - 1) * 1.6f, U.mix(m.pz, home, 0.45f), 0.8f);
            }
        }
    }

    // ---- With the puck ----

    /** The room a team-mate would find beside the keeper, shooting as soon as the pass arrives. */
    private float after(Skater from, float x, float z, float speed) {
        Keeper k = m.keeper[1 - side];
        float line = k.line(m.rink), d = U.len(x, line - z);
        if (d > 11 || Math.abs(line - z) < 0.9f || (line - z) * ahead() < 0) return -1;
        float t = m.travel(m.px, m.pz, x, z, speed * from.kind.pass, from.kind == Kind.QUEEN);
        if (t > 1.4f) return -1;
        if (k.away) return 1;
        // The keeper follows the puck across as fast as it can.
        float p = k.x, v = k.vx, dt = 1 / 40f;
        for (float s = 0; s < t; s += dt) {
            float f = U.sat((s - k.slow * 1.3f) / t), aim = Keeper.place(m.rink, line, k.out, U.mix(m.px, x, f), U.mix(m.pz, z, f), k.side);
            v = U.to(v, U.clamp((aim - p) * 11, -k.quick, k.quick), k.push() * dt);
            p += v * dt;
        }
        float a = k.room(m.rink, x, z, -(Rink.MOUTH - 0.2f), 24, p, v), b = k.room(m.rink, x, z, Rink.MOUTH - 0.2f, 24, p, v);
        return Math.max(a, b);
    }

    /** How clear the way is for a pass: metres between it and the nearest rival, less for those further along who have time to step in. */
    public float lane(float ax, float az, float bx, float bz, float speed) {
        float worst = 3, d = Math.max(0.1f, U.len(bx - ax, bz - az));
        for (Skater o : m.all) {
            if (o.side == side || !o.free()) continue;
            float t = U.sat(((o.x - ax) * (bx - ax) + (o.z - az) * (bz - az)) / (d * d));
            if (t < 0.03f) continue;
            float when = t * d / speed, x = o.x + o.vx * when * 0.7f, z = o.z + o.vz * when * 0.7f;
            float e = U.len(x - ax - (bx - ax) * t, z - az - (bz - az) * t) - 0.72f * o.kind.reach - when * 2.0f * o.fit;
            worst = Math.min(worst, e);
        }
        for (float[] q : m.rink.rocks) worst = Math.min(worst, U.line(q[0], q[1], ax, az, bx, bz) - q[2] - 0.2f);
        for (Keeper k : m.keeper) {
            float g = k.line(m.rink) + (k.side == 0 ? 0.5f : -0.5f);
            worst = Math.min(worst, U.line(0, g, ax, az, bx, bz) - 1.5f);
        }
        return worst;
    }

    private void attack(float dt, Skater c) {
        float goal = -m.keeper[side].line(m.rink);
        support(c, goal);
        if (c == null) {
            Skater t = m.goingTo;
            if (t != null && mine(t)) meet(t);
            return;
        }
        if (c.side != side || side == 0 && c == m.me && !m.resting()) return;
        heldFor += dt;
        if (side == 0 && c == m.me && helped() < 1) {
            // No finger on the glass: it glides slowly on and waits for one. Skating, passing and shooting are the player's.
            if (Math.abs(goal - c.z) > 9 - 4 * helped()) go(c, c.x, c.z + ahead() * 3, idle()); else c.wantX = c.wantZ = 0;
            return;
        }
        wait -= dt;
        // Someone coming in makes a good player look up at once: rushing at the puck with nobody in the pass helps them.
        if (side == 1 && !m.lesson && wait > 0.09f && pressure(c) > 0.3f) wait = Math.min(wait, 0.09f + 0.5f * (1 - U.sat(style.eyes)));
        if (wait <= 0) {
            wait = style.think * (0.8f + 0.4f * U.hash(m.seed + 11 * ++thought));
            if (!(side == 0 && c == m.me && (heldFor < 2.2f || m.idle < 2.2f || m.idle > 8)) && decide(c, goal)) return;
            path(c, goal);
        }
        go(c, goX, goZ, 1);
        float l = U.len(c.wantX, c.wantZ);
        if (l > 0.05f && l < 1) { c.wantX /= l; c.wantZ /= l; }
    }

    /** Shoots or passes if that is worth more than carrying on. */
    private boolean decide(Skater c, float goal) {
        Keeper k = m.keeper[1 - side];
        float in = Math.abs(goal - m.pz), d = U.len(m.px, in);
        boolean front = (goal - m.pz) * ahead() > 0.8f, first = heldFor < 0.12f;
        float sp = m.shotSpeed(c, 0.8f, first), e = Rink.MOUTH - 0.20f, l = k.room(m.rink, m.px, m.pz, -e, sp), r = k.room(m.rink, m.px, m.pz, e, sp), room = Math.max(l, r);
        float clear = 9;
        for (Skater o : m.all) if (o.side != side && o.out <= 0) clear = Math.min(clear, U.line(o.x, o.z, m.px, m.pz, 0, goal));
        float hurry = pressure(c);
        boolean shoots = front && d < (m.empty && style.helps >= 1 ? 6 : style.range) && (room > style.greed + 0.05f * d * 0.3f && clear > 0.55f || room > 0.02f && clear > 0.4f);
        // A free way to the goal is worth a try, also when the keeper stands right: he may drop it.
        if (side == 1 && !m.lesson && front && d < style.range + style.tries && clear > 0.6f && trying < style.bold * (style.slips ? 0.3f : 1)) shoots = true;
        if (front && d < 5.2f && heldFor > 0.8f && clear > 0.5f) shoots = true;
        // Passing: the best place for the next touch.
        Skater best = null;
        float top = hurry > 0.3f ? 0.10f : 0.32f;
        for (Skater t : m.all) {
            if (t.side != side || t == c || !t.free()) continue;
            float w = U.len(t.x - m.px, t.z - m.pz) / 16, x = t.x + t.vx * w * 0.8f, z = t.z + t.vz * w * 0.8f;
            float way = lane(m.px, m.pz, x, z, 16);
            if (way < 0.02f || side == 1 && !m.lesson && m.room(t) < -0.6f + 0.8f * style.eyes + (Math.abs(m.keeper[1].line(m.rink) - m.pz) < 8 ? 0.35f : 0)) continue;
            float white = c.kind == Kind.QUEEN ? 0 : m.rink.white(m.px, m.pz, x, z);
            float v = 0.12f * U.clamp((z - m.pz) * ahead() / 6, -1, 1) + 0.10f * U.sat(way) + 0.30f * hurry - 0.45f * U.sat(white - 0.25f);
            float a = after(c, x, z, 17);
            // A passing team plays it across even when the keeper may just get there, and also over some white ice.
            if (a > (style.slips ? -0.7f : -0.3f)) v += style.slips ? 0.35f * U.sat(Math.abs(x - m.px) / 4) + U.sat(a + 0.7f) * 0.8f : style.eyes * U.sat(a + 0.35f) * 1.25f;
            if (heldFor < 0.25f) v -= 0.08f;
            if (v > top) { top = v; best = t; }
        }
        boolean cross = best != null && style.eyes > 0.5f && after(c, best.x, best.z, 17) > Math.max(room, 0) + 0.12f;
        if (shoots && !cross) {
            float tx = l > r ? -e : e;
            m.shoot(c, tx, 0.8f, first);
            return true;
        }
        if (best != null) {
            m.pass(c, best, 16.5f);
            return true;
        }
        if (hurry > 0.55f && style.planks) {
            for (Skater t : m.all) if (t.side == side && t != c && t.free() && (t.z - c.z) * ahead() > -1 && Math.abs(c.x) > 1.5f && m.bank(c, t, 17)) return true;
        }
        // Pressed near its own goal a good team takes no risks: out along the planks and away.
        if (side == 1 && !m.lesson && hurry > 0.95f - 0.6f * style.eyes - 0.15f && Math.abs(m.keeper[side].line(m.rink) - c.z) < 9) {
            clear(c);
            return true;
        }
        if (hurry > 0.7f && style.dump && !front(c, 9)) {
            m.play(c, c.x < 0 ? -0.35f : 0.35f, ahead(), 0.6f, false);
            return true;
        }
        return false;
    }

    /** Out of its own end the way that is freest, along the planks if possible. */
    private void clear(Skater c) {
        float best = -9, bx = 0, bz = 1;
        for (int i = -5; i <= 5; i++) {
            float x = U.sin(i * 0.26f), z = U.cos(i * 0.26f) * ahead(), free = 2.5f;
            for (Skater o : m.all) {
                if (o.side == side || o.out > 0) continue;
                float along = (o.x - m.px) * x + (o.z - m.pz) * z;
                if (along > 0.2f && along < 14) free = Math.min(free, Math.abs((o.x + o.vx * 0.2f - m.px) * z - (o.z + o.vz * 0.2f - m.pz) * x) - 0.08f * along);
            }
            free += 0.10f * i * Math.signum(c.x);
            if (free > best) { best = free; bx = x; bz = z; }
        }
        m.play(c, bx, bz, 1, false);
    }

    private boolean front(Skater c, float d) { return Math.abs(-m.keeper[side].line(m.rink) - c.z) < d; }

    /** How soon a rival will be on the puck, 0..1. */
    private float pressure(Skater c) {
        float p = 0;
        for (Skater o : m.all) {
            if (o.side == side || !o.free()) continue;
            float d = U.len(o.x + o.vx * 0.25f - m.px, o.z + o.vz * 0.25f - m.pz);
            p = Math.max(p, U.sat((3.2f - d) / 2.4f));
        }
        return p;
    }

    /** Looks at eleven ways to skate and takes the most promising. */
    private void path(Skater c, float goal) {
        float best = -99;
        for (int i = -5; i <= 5; i++) {
            float a = (side == 0 ? U.PI : 0) + i * 0.42f, x = c.x + U.sin(a) * 3.2f, z = c.z + U.cos(a) * 3.2f;
            if (Math.abs(x) > m.rink.w - 0.7f || Math.abs(z) > m.rink.l - 1.2f) continue;
            float v = -Math.abs(i) * 0.03f, dg = Math.abs(goal - z);
            // Towards the goal, but not behind it, and best a little off the middle.
            v += 0.22f * (Math.abs(goal - c.z) - Math.max(dg, 3.4f)) * U.sat((Math.abs(goal - c.z) - 2.5f) / 4);
            if ((goal - z) * ahead() < 2.0f) v -= 1.2f;
            v -= (style.lane < 1 ? 0.30f : 0.10f) * Math.abs(Math.abs(x) - style.lane);
            for (Skater o : m.all) {
                if (o.side == side || !o.free()) continue;
                float d = U.line(o.x + o.vx * 0.2f, o.z + o.vz * 0.2f, c.x, c.z, x, z);
                v -= 1.5f * U.sat((1.9f - d) / 1.9f);
            }
            for (float[] q : m.rink.rocks) if (U.line(q[0], q[1], c.x, c.z, x, z) < q[2] + 0.6f) v -= 1;
            v += 0.12f * U.hash(m.seed + thought * 13 + i);
            if (v > best) { best = v; goX = x; goZ = z; }
        }
    }

    /** Places for the two without the puck: across from it, and in the slot behind. They look for a clear way and black ice. */
    private void support(Skater c, float goal) {
        float a = ahead(), px = m.goingTo != null && c == null ? m.goingTo.x : m.px, pz = m.goingTo != null && c == null ? m.goingTo.z : m.pz;
        Skater holder = c != null ? c : m.goingTo;
        int k = 0;
        Skater far = null, high = null;
        for (Skater s : m.all) {
            if (s.side != side || s.out > 0 || s == holder) continue;
            if (far == null) far = s; else high = s;
            k++;
        }
        if (k == 2) {
            // Whoever is further across already takes the far side.
            float s = px < 0 ? 1 : -1;
            if (high.x * s + high.z * a * 0.4f > far.x * s + far.z * a * 0.4f) { Skater t = far; far = high; high = t; }
        }
        float sx = Math.abs(px) < 0.8f ? (far != null && far.x < px ? -1 : 1) : px < 0 ? 1 : -1;
        float deep = Math.min(Math.abs(goal - pz) - 0.5f, Math.max(3.4f, Math.abs(goal - pz) - 3.0f));
        if (far != null && mine(far)) spot(far, sx * 3.4f, goal - a * Math.max(3.2f, deep), px, pz);
        if (high != null && mine(high)) spot(high, -sx * 0.4f, goal - a * Math.max(7.2f, Math.abs(goal - pz) + 2.6f), px, pz);
    }

    private void spot(Skater s, float x, float z, float px, float pz) {
        float best = -99, bx = x, bz = z;
        for (int i = 0; i < 9; i++) {
            float tx = U.clamp(x + (i % 3 - 1) * 1.35f, -m.rink.w + 0.9f, m.rink.w - 0.9f), tz = z + (i / 3 - 1) * 1.7f;
            float v = 0.55f * U.clamp(lane(px, pz, tx, tz, 16), -1, 0.8f) - 0.2f * m.rink.white(px, pz, tx, tz) - (i == 4 ? 0 : 0.12f);
            v -= 0.05f * U.len(tx - s.x, tz - s.z);
            for (float[] q : m.rink.rocks) if (U.len(q[0] - tx, q[1] - tz) < q[2] + 0.8f) v -= 1;
            if (v > best) { best = v; bx = tx; bz = tz; }
        }
        go(s, bx, bz, 0.95f);
    }

    // ---- Without it ----

    private void defend(float dt, Skater c) {
        float home = m.keeper[side].line(m.rink), x = m.px, z = m.pz;
        if (c == null && m.goingTo != null) { x = U.mix(m.px, m.goingTo.x, 0.75f); z = U.mix(m.pz, m.goingTo.z, 0.75f); }
        if (winder != null) {
            winding -= dt;
            winder.wantX = windX * -0.12f;
            winder.wantZ = windZ * -0.12f;
            if (winding <= 0 || !winder.free() || !mine(winder)) {
                if (winder.free() && mine(winder) && c != null) {
                    // It goes where the puck was heading when the lean began: whoever has turned since is past.
                    float ex = aimX - winder.x, ez = aimZ - winder.z;
                    if (U.len(ex, ez) < 3.4f) m.lunge(winder, ex, ez);
                }
                winder = null;
                calm = style.wild ? 0.5f : 3.6f - 2.0f * keen;
            }
        }
        // Whoever stands off with a finger leaves the puck to a team-mate and has one of the passes.
        Skater off = side == 0 && c != null && m.me != null && !m.resting() && m.me.out <= 0 && U.len(m.me.x - m.px, m.me.z - m.pz) > 2.4f ? m.me : null;
        keen = off != null ? PK : style.press;
        Skater first = null, second = null;
        for (int r = 0; r < 2; r++) {
            float best = 1e9f;
            Skater b = null;
            for (Skater s : m.all) {
                if (s.side != side || s.out > 0 || s == first || r == 0 && s == off) continue;
                // Coming from behind the puck counts as further away.
                float d = U.len(s.x - x, s.z - z) + Math.max(0, (s.z - z) * ahead()) * 0.9f + (s.dizzy > 0 ? 4 : 0);
                if (d < best) { best = d; b = s; }
            }
            if (r == 0) first = b; else second = b;
        }
        if (off != null) second = off;
        for (Skater s : m.all) {
            if (!mine(s) || s == winder) continue;
            if (side == 0 && s != m.me && !m.lesson && z < -3) back(s, x);
            else if (s == first) press(s, c, x, z, home);
            else if (s == second && side == 1 && lone(c, home)) press(s, c, x, z, home);
            else if (s == second && style.chase > 1 && (z - home) * ahead() > 7) press(s, c, x, z, home);
            else cover(s, first, second, c, home);
        }
    }

    /** While the others still have it at their own end, the team-mates fall back and leave going after it to the finger. */
    private void back(Skater s, float x) {
        float w = 0;
        for (Skater o : m.all) if (o.side == side && o != s && o != m.me) w = s.x > o.x || s.x == o.x && s.number > o.number ? 2.2f : -2.2f;
        go(s, x * 0.3f + w, 1.5f, 0.85f);
    }

    /** One who keeps the puck near our goal and never passes soon has two on him, and leaves a team-mate free. */
    private boolean lone(Skater c, float home) {
        return c != null && !m.lesson && U.len(c.x, c.z - home) < 8 && m.heldFor() > 1.3f - 1.2f * style.eyes;
    }

    private void press(Skater s, Skater c, float x, float z, float home) {
        float d = U.len(s.x - x, s.z - z), gx = 0 - x, gz = home - z, g = Math.max(0.1f, U.len(gx, gz));
        // Stays on the line to our goal; closer the keener it is.
        float gap = U.clamp(2.6f - 2.0f * keen - (g < 7 ? 0.5f : 0), 0.5f, 3);
        float lead = c == null ? 0 : 0.28f;
        float tx = x + gx / g * gap + (c == null ? 0 : c.vx * lead), tz = z + gz / g * gap + (c == null ? 0 : c.vz * lead);
        go(s, tx, tz, 1);
        if (c != null && s != m.me && calm <= 0 && winder == null && d < (style.wild ? 3.6f : 3.0f) && s.free() && s.slow <= 0 && c.side != side) {
            winder = s;
            winding = LEAN;
            float t = LEAN + 0.12f;
            aimX = m.px + c.vx * t;
            aimZ = m.pz + c.vz * t;
            float l = Math.max(0.1f, U.len(aimX - s.x, aimZ - s.z));
            windX = (aimX - s.x) / l;
            windZ = (aimZ - s.z) / l;
        }
    }

    private void cover(Skater s, Skater first, Skater second, Skater c, float home) {
        // The most dangerous of the others: nearest to our goal and across from the puck.
        Skater a = null, b = null;
        float da = 1e9f;
        for (Skater o : m.all) {
            if (o.side == side || o.out > 0 || o == c || o == m.goingTo) continue;
            float d = U.len(o.x, o.z - home) - 0.35f * Math.abs(o.x - m.px);
            if (d < da) { b = a; a = o; da = d; } else b = o;
        }
        Skater t = s == second || b == null ? a : b;
        if (side == 0 && second == m.me && m.me != null && s != second && b != null
            && U.line(m.me.x, m.me.z, m.px, m.pz, b.x, b.z) < U.line(m.me.x, m.me.z, m.px, m.pz, a.x, a.z)) t = a;
        if (t == null) { go(s, 0, home + ahead() * 3.5f, 0.9f); return; }
        if (style.guard == 0) {
            // Stands off: guards the front of the goal and leaves the edges.
            go(s, U.clamp(t.x * (s == second ? 0.35f : 0.7f), -3.2f, 3.2f), home + ahead() * (s == second ? 3.4f : 6.2f), 0.85f);
        } else if (style.guard == 1) {
            float gx = -t.x, gz = home - t.z, g = Math.max(0.1f, U.len(gx, gz));
            go(s, t.x + gx / g * 0.9f + t.vx * 0.2f, t.z + gz / g * 0.9f + t.vz * 0.2f, 1);
        } else {
            // In the way of the pass, nearer to the one waiting for it.
            float f = 0.62f;
            float tx = t.x + t.vx * 0.25f, tz = t.z + t.vz * 0.25f;
            go(s, U.mix(m.px, tx, f), U.mix(m.pz, tz, f) + (home > 0 ? 0.35f : -0.35f), 1);
        }
    }
}
