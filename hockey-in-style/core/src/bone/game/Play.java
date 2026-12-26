package bone.game;

import bone.gfx.*;
import bone.sim.*;

/** A match on the glass: fingers, pictures, camera, score. */
public final class Play {
    static final String[] WHY = {"Keeper not there yet", "Rebound!", "Keeper could not see it", "Too close to stop", "Too hard to stop", "Keeper a step late", "Loose puck", "Empty net"};
    /** The same in the count after a match. */
    static final String[] COUNT = {"Keeper out of place", "Rebound", "Keeper could not see", "From close up", "Hard shot", "Keeper a step late", "Loose puck", "Empty net", "Pass across the keeper", "Quick shot after a pass", "Won the puck, shot at once", "Skated round the keeper"};
    static final int ACROSS = 8;

    public final Match m;
    final World w;
    final App app;
    final int place;
    final Coat[] coat;
    private final Puppet[] puppets = new Puppet[8];
    final Actor[] film = new Actor[9];
    private final Actor puck;
    private final Actor[] crowd = new Actor[22];
    final Actor coach;
    private final Reel reel = new Reel();
    /** How much of the ice is in view: 1 close, 1.25 wide. */
    float wide = 1.08f;
    private float cx, cz = 3, kick, gold0, gold1, goldSide;
    private float clock;
    float cheer;

    // Looking back.
    float back = -1;
    private float dark;
    /** In a lesson: the pieces are about to be set up afresh. */
    boolean darken;

    /** Everybody stands where he was put, without gliding there in plain sight. */
    void placed() {
        darken = false;
        if (puppets == null || puppets[0] == null) return;
        for (Puppet p : puppets) p.placed();
        aim(1);
    }
    float shotFrame = -1;
    private float freeze;
    private int looks;
    private final boolean[] seen = new boolean[8];
    boolean lookBacks = true;

    /** What happened to the person's team, for the coach. */
    private boolean ours;
    static final int STILL = 0, WHITE = 1, KNOCKED = 2, MISSED = 3, LOOSE = 4, FOULS = 5, CUT = 6;
    final int[] count = new int[7];
    private float lungeAge = -1, lungeFar;

    // Words.
    private String word;
    private float wordFor;
    private int wordColour;
    private final int[] said = new int[8];

    // The sweep between periods.
    float sweep = -1;
    boolean swept;

    Play(App app, World w, Match m, int place, Coat mine, Coat theirs, Coat puckCoat, Coat keeperCoat) {
        this.app = app;
        this.w = w;
        this.m = m;
        this.place = place;
        coat = new Coat[]{mine, theirs};
        Places.dress(w, place, m.rink, true);
        w.actors.clear();
        w.lines = 1;
        for (int i = 0; i < 6; i++) puppets[i] = new Puppet(m.all[i], coat[m.all[i].side]);
        puppets[6] = new Puppet(m.keeper[0], keeperCoat);
        puppets[7] = new Puppet(m.keeper[1], theirs);
        for (int i = 0; i < 8; i++) { film[i] = puppets[i].a; w.actors.add(film[i]); }
        puck = new Actor("thing.puck", puckCoat);
        puck.scale = 0.26f / Actor.SIZE;
        film[8] = puck;
        w.actors.add(puck);
        String[] n = {"watch.hood", "watch.cap", "watch.seal", "watch.owl"};
        for (int i = 0; i < crowd.length; i++) {
            float a = U.hash(i * 11 + place * 71), b = U.hash(i * 5 + 3 + place);
            boolean end = i >= 16;
            Actor c = crowd[i] = new Actor(n[(int) (U.hash(i * 3 + place * 17) * 3.99f)], coat[i % 3 == 0 ? 1 : 0]);
            float s = i % 2 == 0 ? -1 : 1;
            c.x = end ? (i - 18.5f) * 2.3f + a : s * (m.rink.w + 2.2f + 0.9f * b);
            c.z = end ? -m.rink.l - 2.4f - b : -m.rink.l + 1.5f + (i / 2) * 3.7f + a * 1.3f;
            if (!end && Math.abs(c.z - (s < 0 ? 1.2f : -1.2f)) < 1.6f) c.z += 2.4f;
            c.face = end ? 0.3f * (a - 0.5f) : -s * U.PI / 2 + (b - 0.5f) * 0.6f;
            c.scale = 0.72f + 0.16f * a;
            c.y = crowdY();
            w.actors.add(c);
        }
        coach = new Actor("coach", COACH);
        coach.scale = 1.1f;
        cz = 2;
        aim(1);
    }

    static final Coat COACH = new Coat("coach", 0xB8402E, 0xE8D5AE, 0x6A4322).plain(0xB99A74);

    private float crowdY() { return m.rink.bounce > 0.5f ? 0.62f : 0.72f; }

    boolean lookingBack() { return back >= 0; }

    // ---- Fingers ----

    private static final class Finger {
        int id = -1;
        float x0, y0, x, y;
        float age;
        final float[] hx = new float[24], hy = new float[24], ht = new float[24];
        int n;

        void add(float x, float y, float t) {
            this.x = x;
            this.y = y;
            hx[n % 24] = x;
            hy[n % 24] = y;
            ht[n % 24] = t;
            n++;
        }

        /** Movement over the last s seconds before now: x, y and seconds. */
        float[] recent(float now, float s) {
            int i = n - 1;
            while (i > 0 && n - i < 23 && now - ht[(i - 1) % 24] <= s) i--;
            return new float[]{x - hx[i % 24], y - hy[i % 24], Math.max(0.012f, now - ht[i % 24])};
        }
    }

    private final Finger[] fingers = {new Finger(), new Finger(), new Finger()};
    private int stick = -1;
    private final float[] p0 = new float[2], p1 = new float[2];
    /** For the picture: what the last swipe did. */
    private float trailX, trailZ, trailX2, trailZ2, trailFor;
    /** Counts what a person has done, for lessons. */
    int steered, flicked, tapped;

    /** x, y in units of the glass; time in seconds of the touch itself. */
    void touch(int kind, int id, float x, float y, float time) {
        Finger f = null;
        int at = -1;
        for (int i = 0; i < 3; i++) if (fingers[i].id == id) { f = fingers[i]; at = i; }
        if (kind == App.DOWN) {
            if (lookingBack() || sweep >= 0 && swept) { app.skip(); return; }
            if (sweep >= 0) return;
            for (int i = 0; i < 3 && f == null; i++) if (fingers[i].id < 0) { f = fingers[i]; at = i; }
            if (f == null) return;
            f.id = id;
            f.n = 0;
            f.x0 = x;
            f.y0 = y;
            f.age = time;
            f.add(x, y, time);
            if (stick < 0) stick = at;
            held();
            return;
        }
        if (f == null) return;
        if (kind == App.MOVE) {
            f.add(x, y, time);
            if (at == stick) steer(f, time);
            return;
        }
        boolean was = at == stick;
        f.id = -1;
        if (was) {
            stick = -1;
            m.steerX = m.steerZ = 0;
            for (int i = 0; i < 3; i++) if (fingers[i].id >= 0) { stick = i; fingers[i].x0 = fingers[i].x; fingers[i].y0 = fingers[i].y; }
        }
        held();
        if (kind == App.CANCEL) return;
        f.add(x, y, time);
        float held = time - f.age, all = U.len(f.x - f.x0, f.y - f.y0);
        if (held < 0.24f && all < 26) { tap(x, y); return; }
        float[] r = held < 0.26f ? new float[]{f.x - f.x0, f.y - f.y0, Math.max(0.03f, held)} : f.recent(time, 0.085f);
        float d = U.len(r[0], r[1]), v = d / r[2];
        if (held < 0.26f ? all > 34 : d > 55 && v > 900) flick(f.x, f.y, r[0], r[1], v);
    }

    private static final float FULL = 74;

    private void held() { m.holding = stick >= 0; }

    private void steer(Finger f, float time) {
        float dx = f.x - f.x0, dy = f.y - f.y0, d = U.len(dx, dy);
        // The middle of the steering follows the thumb, so turning round is always a short way.
        if (d > FULL * 1.5f) { f.x0 += dx * (1 - FULL * 1.5f / d); f.y0 += dy * (1 - FULL * 1.5f / d); }
        if (time - f.age < 0.09f && d < FULL) return;
        if (d < 14) { m.steerX = m.steerZ = 0; return; }
        steered++;
        world(dx, dy, d, U.sat((d - 8) / (FULL - 8)));
    }

    /** From a direction on the glass to one on the ice. */
    private void world(float dx, float dy, float d, float k) {
        Skater s = m.me != null ? m.me : m.all[0];
        float[] o = new float[2];
        dir(s.x, s.z, dx / d, dy / d, o);
        m.steerX = o[0] * k;
        m.steerZ = o[1] * k;
    }

    private void dir(float x, float z, float dx, float dy, float[] o) {
        w.spot(x, 0, z, p0);
        float h = app.ui.tall / app.ui.wide;
        w.under(p0[0] + dx * 0.06f, p0[1] + dy * 0.06f / h, p1);
        float ax = p1[0] - x, az = p1[1] - z, l = Math.max(1e-4f, U.len(ax, az));
        o[0] = ax / l;
        o[1] = az / l;
    }

    private void flick(float x, float y, float dx, float dy, float v) {
        flicked++;
        float d = U.len(dx, dy);
        float[] o = new float[2];
        boolean with = m.carrier != null && m.carrier == m.me;
        float sx = with ? m.px : m.me != null ? m.me.x : 0, sz = with ? m.pz : m.me != null ? m.me.z : 0;
        dir(sx, sz, dx / d, dy / d, o);
        float hard = U.sat((v - 900) / 2600);
        m.flick(o[0], o[1], hard);
        trailX = sx;
        trailZ = sz;
        trailX2 = sx + o[0] * (4 + 4 * hard);
        trailZ2 = sz + o[1] * (4 + 4 * hard);
        trailFor = 0.35f;
    }

    private void tap(float x, float y) {
        tapped++;
        w.under((x + app.ui.left) / app.ui.wide, y / app.ui.tall, p0);
        m.tap(p0[0], p0[1]);
    }

    void letGo() {
        for (Finger f : fingers) f.id = -1;
        stick = -1;
        held();
        m.steerX = m.steerZ = 0;
    }

    // ---- Time ----

    void say(String s, int rgb, float secs) {
        word = s;
        wordColour = rgb;
        wordFor = secs;
    }

    /** One picture's worth of time. */
    void run(float dt) {
        clock += dt;
        wordFor -= dt;
        trailFor -= dt;
        if (lookingBack()) { look(dt); return; }
        if (sweep >= 0) { sweeping(dt); return; }
        boolean before = m.state == Match.DRAW;
        // Going back to the middle happens in a short dark moment, not in plain sight.
        if (m.lesson) dark = darken ? Math.min(1, dark + dt / 0.2f) : Math.max(0, dark - dt / 0.3f);
        else dark = m.state == Match.GOAL && m.time > Match.GOAL_FOR - 0.22f && m.clock > 0 && !m.sudden && Math.max(m.score[0], m.score[1]) < Match.ENOUGH ? Math.min(1, dark + dt / 0.2f) : Math.max(0, dark - dt / 0.3f);
        m.run(dt);
        if (!m.lesson && !before && m.state == Match.DRAW) { dark = 1; aim(1); if (app.match < 2 && !app.save.won[1]) once(5, LANDS, 2); }
        ways(dt);
        events(dt);
        for (Puppet p : puppets) p.move(m, dt);
        puck.x = m.px;
        puck.y = m.py + 0.075f;
        puck.z = m.pz;
        puck.face += dt * 5 * U.sat(U.len(m.pvx, m.pvz) / 8);
        puck.glow[0] = 1.0f;
        puck.glow[1] = 0.62f;
        puck.glow[2] = 0.16f;
        puck.glow[3] = 0.45f;
        skates();
        crowd(dt);
        gold(dt);
        reel.keep(film, gold0, gold1, (int) goldSide, dt);
        kick = Math.max(0, kick - 1.8f * dt);
        aim(1 - (float) Math.exp(-3.2f * dt));
        marks();
        if (m.state == Match.GOAL && !m.lesson && m.time > 1.75f && lookBacks && worth()) startLook();
        if (m.state == Match.BREAK && m.time > 0.8f) startSweep();
    }

    private void skates() {
        for (int i = 0; i < 6; i++) {
            Skater s = m.all[i];
            float c = U.cos(s.face) * 0.18f, n = U.sin(s.face) * 0.18f, side = U.abs(s.vx * U.cos(s.face) - s.vz * U.sin(s.face));
            float deep = m.rink.gentle || s.out > 0 || s.speed() < 0.4f ? 0 : 0.10f + 0.10f * U.sat(U.len(s.leanX, s.leanZ) / 14) + 0.12f * U.sat(side / 3);
            w.worn.skate(i * 2, s.x + c, s.z - n, deep);
            w.worn.skate(i * 2 + 1, s.x - c, s.z + n, deep);
        }
        for (int i = 0; i < 2; i++) {
            Keeper k = m.keeper[i];
            w.worn.skate(12 + i * 2, k.x - 0.25f, k.z, U.abs(k.vx) > 0.3f ? 0.10f : 0);
            w.worn.skate(13 + i * 2, k.x + 0.25f, k.z, U.abs(k.vx) > 0.3f ? 0.10f : 0);
        }
    }

    private void crowd(float dt) {
        cheer = Math.max(0, cheer - dt * 0.4f);
        for (int i = 0; i < crowd.length; i++) {
            Actor c = crowd[i];
            boolean ours = i % 3 != 0, party = m.state == Match.GOAL && (m.scorer == 0) == ours;
            float r = 2.6f + 1.9f * U.hash(i * 17), k = party ? 1 : 0.12f * cheer;
            c.y = crowdY() + 0.34f * k * Math.max(0, U.sin(clock * r * 2 + i * 2.1f));
            c.tiltX = 0.05f * U.sin(clock * (0.5f + 0.4f * U.hash(i)) + i);
            float t = U.clamp(U.turn(c.face, U.atan2(m.px - c.x, m.pz - c.z)), -0.5f, 0.5f);
            c.twist = U.ease(c.twist, t, 3, dt);
        }
    }

    private void gold(float dt) {
        int side = m.carrier != null ? m.carrier.side : m.goingTo != null ? m.goingTo.side : (int) goldSide;
        if (side != goldSide) { goldSide = side; gold0 = gold1 = 0; }
        float l = m.open(side, -1), r = m.open(side, 1);
        gold0 = l > gold0 ? U.ease(gold0, l, 40, dt) : U.ease(gold0, l, 12, dt);
        gold1 = r > gold1 ? U.ease(gold1, r, 40, dt) : U.ease(gold1, r, 12, dt);
    }

    private void net(float a, float b, int side) {
        Keeper k = m.keeper[1 - side];
        float z = k.line(m.rink) + (k.side == 0 ? -0.02f : 0.02f);
        w.pane(-Rink.MOUTH, -0.02f, z, Rink.HIGH, 0xFFC13A, 0.88f * a);
        w.pane(0.02f, Rink.MOUTH, z, Rink.HIGH, 0xFFC13A, 0.88f * b);
        float o = z + (k.side == 0 ? -0.7f : 0.7f);
        w.mark(1, -0.75f, o, 1.1f, 0.9f, 0, 0, 0xFFB52A, 0.55f * a);
        w.mark(1, 0.75f, o, 1.1f, 0.9f, 0, 0, 0xFFB52A, 0.55f * b);
    }

    /** Where the ice slopes, loose snow runs downhill: which way the puck will drift is there to see. */
    private void drift() {
        float d = m.rink.slopeX;
        if (d == 0) return;
        for (int i = 0; i < 44; i++) {
            float all = 2 * m.rink.w - 1, a = U.hash(i * 7 + 1) * all + clock * Math.abs(d) * (0.7f + 0.6f * U.hash(i * 3)), t = a % all / all;
            float x = (t - 0.5f) * all * Math.signum(d), z = (U.hash(i * 5 + 2 + (int) (a / all) * 13) - 0.5f) * 2 * (m.rink.l - 1.5f);
            w.mark(1, x, z, 0.95f, 0.10f, 0, 0, 0xF4FAFC, 0.95f * U.sat(Math.min(t, 1 - t) * 8));
        }
    }

    private float stands, fromX, fromZ, streak;
    private Skater ringOn;

    private void marks() {
        drift();
        net(gold0, gold1, (int) goldSide);
        // A warm light round the puck, so that it is never lost.
        if (m.state != Match.OVER) {
            w.mark(1, m.px, m.pz, 0.75f, 0.75f, 0, 0, 0xFFB030, 0.60f);
            float v = U.len(m.pvx, m.pvz);
            if (m.carrier == null && v > 5 && m.state == Match.PLAY) {
                float l = Math.min(2.6f, v * 0.10f);
                w.mark(1, m.px - m.pvx / v * l * 0.5f, m.pz - m.pvz / v * l * 0.5f, l * 0.75f, 0.22f, U.atan2(m.pvz, m.pvx), 0, 0xFFC860, 0.55f);
            }
        }
        Skater me = m.me;
        if (me != null && (m.state == Match.PLAY || m.state == Match.DRAW)) {
            float p = 0.93f + 0.05f * U.sin(clock * 5);
            // When another piece takes over, a streak leads the eye across.
            if (ringOn != me) { if (ringOn != null && m.state == Match.PLAY) { fromX = ringOn.x; fromZ = ringOn.z; streak = 1; } ringOn = me; }
            if (streak > 0) {
                float t = 1 - streak, a = U.step(0.45f, 1, t);
                w.path(U.mix(fromX, me.x, a), U.mix(fromZ, me.z, a), me.x, me.z, 0.13f, -clock * 14, 0xFFF0C8, 0.9f);
                streak -= 1 / 60f / 0.45f;
            }
            // Stopped in their pass, he reaches further, and the ring shows how far.
            stands = U.ease(stands, m.standsReady(me) ? 1 : 0, 9, 1 / 60f);
            float r = (0.98f + 0.75f * stands) * p;
            w.mark(0, me.x, me.z, r * 1.07f, r * 1.07f, clock * 0.4f, 0.10f, DARK, 0.45f);
            w.mark(0, me.x, me.z, r, r, clock * 0.4f, 0.055f / (1 + 0.6f * stands), 0xFFF0C8, 0.95f);
            for (Skater s : m.all) if (s.side == 0 && s != me && s.out <= 0) {
                // (Not in the lesson about the planks, where the way round is the idea.) With the puck: a red ring where a pass would be cut out, a thin trail where the way is free.
                float on = m.state == Match.PLAY && m.carrier == me && !(m.lesson && place == 1) ? way[s.number] : -1;
                if (on >= 0 && on < 0.5f) w.mark(0, s.x, s.z, 0.82f, 0.82f, 0.3f, 0.055f, 0xE0402C, 0.85f);
                else {
                    w.mark(0, s.x, s.z, 0.88f, 0.88f, 0.3f, 0.09f, DARK, on < 0 ? 0.18f : 0.40f);
                    w.mark(0, s.x, s.z, 0.82f, 0.82f, 0.3f, on < 0 ? 0.03f : 0.045f, 0xFFF0C8, on < 0 ? 0.30f : 0.65f);
                }
                if (on >= 0.5f) w.path(m.px, m.pz, s.x, s.z, 0.05f, -clock * 5, 0xFFF0C8, 0.26f);
            }
            float l = U.len(m.steerX, m.steerZ);
            if (l > 0.1f) w.mark(1, me.x + m.steerX * 1.25f, me.z + m.steerZ * 1.25f, 0.28f, 0.28f, 0, 0, 0xFFF0C8, 0.7f * l);
        }
        if (m.state == Match.DRAW && m.time > 0.2f) {
            // The ring closes as the puck comes down: swipe when it is there.
            float t = U.sat((m.time - m.dropAt) / 0.42f), r = U.mix(2.3f, 0.55f, t);
            w.mark(0, 0, 0, r, r, 0, 0.05f / r + 0.03f, m.dropped() >= 0 ? 0xFFC04A : 0xFFF0C8, 0.4f + 0.5f * t);
        }
        if (m.goingTo != null && m.carrier == null && m.goingTo.side == 0 && m.state == Match.PLAY) {
            w.path(m.px, m.pz, m.goingTo.x, m.goingTo.z, 0.05f, clock * 12, 0xFFF0C8, 0.35f);
            if (m.ready > 0 && !m.readyTap) w.path(m.goingTo.x, m.goingTo.z, m.goingTo.x + m.readyX * 4, m.goingTo.z + m.readyZ * 4, 0.10f, -clock * 14, 0xFFC04A, 0.85f);
        }
        if (trailFor > 0) w.path(trailX, trailZ, trailX2, trailZ2, 0.08f, -clock * 14, 0xFFF0C8, trailFor * 1.6f);
        for (Skater s : m.all) if (s.out > 0) w.mark(0, s.x, s.z, 0.9f, 0.9f, 0, 0.05f, 0xB03426, 0.7f);
    }

    /** Edges the pale rings, so that they show on white ice too. */
    private static final int DARK = 0x0A2230;

    /** The picture while the match stands still. */
    void still() { if (!lookingBack() && sweep < 0) marks(); }

    /** Moves the camera a part k of the way to where it belongs. */
    void aim(float k) {
        float aspect = app.ui.wide / app.ui.tall, half = Math.min(m.rink.w + 0.9f, 6.3f * wide), tan = 0.46f;
        float room = m.rink.w + 0.9f - half;
        float tx = U.clamp(m.px * 0.75f, -room, room), tz = U.clamp(m.pz * 0.62f - 0.8f, -m.rink.l * 0.42f, m.rink.l * 0.40f);
        if (m.state == Match.DRAW) { tx = 0; tz = -0.5f; }
        cx += (tx - cx) * k;
        cz += (tz - cz) * k;
        float d = half / (tan * Math.min(aspect, 0.50f)), pitch = 0.99f;
        w.yaw = 0;
        w.pitch = -pitch;
        w.tan = tan;
        w.shift = 0;
        w.camX = cx + kick * 0.25f * U.sin(clock * 70);
        w.camY = d * U.sin(pitch);
        w.camZ = cz + d * U.cos(pitch) + kick * 0.2f * U.sin(clock * 57);
    }

    // ---- Things that happen ----

    /** How free the way to each team-mate is, 0 to 1, as it is shown on the ice; and whether the last pass went to a red ring. */
    private final float[] way = {1, 1, 1};
    private boolean asked, passed;

    private void ways(float dt) {
        if (m.carrier == null || m.carrier != m.me) return;
        for (int i = 0; i < 3; i++) if (m.all[i] != m.me && m.all[i].out <= 0) way[i] = U.to(way[i], m.room(m.all[i]) > (way[i] > 0.5f ? Match.FREE - 0.2f : Match.FREE + 0.1f) ? 1 : 0, dt * 9);
    }

    private void events(float dt) {
        if (lungeAge >= 0) {
            lungeAge += dt;
            if (lungeAge > 0.55f) { if (lungeFar > 2.2f) count[MISSED]++; lungeAge = -1; }
        }
        // The first time a rival comes with the puck: what a finger can do then.
        if (!m.lesson && place == 0 && !app.save.passed[4] && m.state == Match.PLAY && m.me != null && m.carrier != null && m.carrier.side == 1 && U.len(m.px - m.me.x, m.pz - m.me.z) < 3.5f) once(3, "Flick at him to lunge", 2);
        Sounds.hear(app, m, this);
        for (Match.Event e : m.events) {
            switch (e.what) {
                case Match.SHOT: shotFrame = reel.now; passed = false; ours = e.side == 0; if (!m.lesson) m.passWhite = 0; break;
                case Match.PASS:
                    passed = e.side == 0 && m.goingTo != null && m.idle < 0.1f;
                    asked = passed && way[m.goingTo.number] < 0.5f;
                    break;
                case Match.HIT: kick = Math.max(kick, 0.5f * e.force); app.tick(0.7f * e.force); break;
                case Match.LUNGE: if (e.who == m.me && m.carrier != null && m.carrier.side == 1) { lungeAge = 0; lungeFar = U.len(m.px - e.x, m.pz - e.z); } break;
                case Match.SAVE:
                    // Only a shot of ours, and only once: a loose puck that the keeper picks up is no shot.
                    if (e.side == 1 && ours && m.shotAge < 1.5f) {
                        if (Math.abs(m.keeperV) < 0.8f && m.crossed > 1.2f) count[STILL]++;
                        if (m.keeper[1].hold <= 0) count[LOOSE]++;
                        ours = false;
                    }
                    if (e.force > 0.4f) { cheer = 1; app.tick(0.4f); if (e.side == 1 && m.shotAge < 1 && place == 0) once(0, "The keeper was ready", 2); } break;
                case Match.POST: cheer = 1; app.tick(0.6f); break;
                case Match.SCORED:
                    kick = 0.8f;
                    cheer = 2;
                    app.tick(1);
                    say(m.score[e.side] >= Match.ENOUGH ? "Seven goals: match over" : e.side == 0 ? "Goal!" : "They score", e.side == 0 ? Ui.GOLD : Ui.PALE, 1.7f);
                    break;
                case Match.FOUL: if (e.side == 0) count[FOULS]++; say(e.side == 0 ? "He had no puck: you are one down" : "You had no puck: they are one down", Ui.PALE, 2.4f); break;
                case Match.CATCH: case Match.STEAL:
                    if (e.side == 0) lungeAge = -1;
                    if (e.what == Match.STEAL && e.side == 1 && passed && m.passWhite <= 0.4f && e.force < 0.5f) {
                        count[CUT]++;
                        if (asked) once(4, "Red ring: he was in the way", 3);
                    }
                    passed = false;
                    if (e.what == Match.STEAL && e.side == 1 && e.force > 0.9f) count[KNOCKED]++;
                    if (e.side == 1 && m.passWhite > 0.4f && m.flying < 0.1f && e.force < 0.5f) count[WHITE]++;
                    if (m.passWhite > 0.5f && e.what == Match.STEAL && e.side == 1 && m.flying < 0.1f && e.force < 0.5f) once(1, "White ice slowed it", 3);
                    if (!m.lesson) m.passWhite = 0;
                    break;
                default:
            }
        }
        if (m.state == Match.DRAW && m.drawEarly > 0 && m.time - m.drawEarly < 0.05f) once(2, "Too soon", 9);
        heard.clear();
        heard.addAll(m.events);
        m.events.clear();
    }

    /** What happened in the last picture, for the coach. */
    final java.util.ArrayList<Match.Event> heard = new java.util.ArrayList<Match.Event>();

    /** Said at the first face-offs. */
    static final String LANDS = "Swipe when the puck lands!";

    private void once(int which, String s, int most) {
        if (said[which]++ < most) say(s, Ui.PALE, 1.5f);
    }

    // ---- Looking back ----

    /** New reasons are worth a look, twice a match at most; and always the goal that ends it. */
    private boolean worth() {
        if (m.lesson || shotFrame < 0 || reel.now - shotFrame > 330 || m.why == Match.OTHER || m.why == Match.EMPTY) return false;
        if (m.sudden) return true;
        return looks < 2 && !seen[m.why];
    }

    private void startLook() {
        looks++;
        seen[m.why] = true;
        back = Math.max(reel.first(), shotFrame - 62);
        freeze = -1;
        cut = true;
        letGo();
    }

    private boolean cut;

    /** Whether the beaten keeper was on the move when the shot came. */
    private boolean sliding() { return Math.abs(m.keeperV) > 0.7f; }

    void skipLook() {
        if (!lookingBack()) return;
        back = -1;
        shotFrame = -1;
        m.time = 9;
    }

    private void look(float dt) {
        float end = shotFrame + 34;
        if (back < shotFrame || freeze >= 1.25f) back += dt * 60 * 0.42f;
        else { back = shotFrame; freeze = Math.max(0, freeze) + dt; }
        float[] g = reel.show(film, back);
        gold0 = g[0];
        gold1 = g[1];
        goldSide = m.scorer;
        if (back >= shotFrame && m.why != Match.REBOUND && m.why != Match.OTHER) {
            // The gold stays as it was in play; the way of the shot shows where it went in.
            Keeper k = m.keeper[1 - m.scorer];
            w.path(m.shotFromX, m.shotFromZ, m.shotTo, k.line(m.rink), 0.08f, -clock * 9, 0xFFC04A, 0.8f);
        }
        if (m.why == Match.SLID && sliding() && back > shotFrame - 20) {
            // Which way he was sliding.
            Actor c = film[6 + 1 - m.scorer];
            float to = Math.signum(m.keeperV), z = c.z + (m.scorer == 0 ? 0.75f : -0.75f);
            w.path(c.x - to * 0.7f, z, c.x + to * 1.5f, z, 0.13f, -clock * 9, 0xFFC04A, 0.9f * U.sat((back - shotFrame + 20) / 8));
        }
        if (m.why == Match.SLID && back > shotFrame - 20) {
            // A ring where he belonged at that moment: the way he had still to go is there to see.
            Actor c = film[6 + 1 - m.scorer];
            float on = U.sat((back - shotFrame + 20) / 8), to = Math.signum(m.standX - c.x);
            w.mark(0, m.standX, c.z, 0.80f, 0.80f, 0.3f, 0.07f, 0xFFC04A, on);
            if (!sliding() && U.abs(m.standX - c.x) > 0.25f) { float z = c.z + (m.scorer == 0 ? 0.95f : -0.95f); w.path(c.x, z, m.standX + to * 0.2f, z, 0.11f, -clock * 9, 0xFFC04A, 0.9f * on); }
        }
        net(gold0, gold1, m.scorer);
        w.mark(1, puck.x, puck.z, 0.8f, 0.8f, 0, 0, 0xFFB030, 0.7f);
        // Behind the one who shoots, looking at the goal, with the puck and the whole goal in the picture.
        Keeper k = m.keeper[1 - m.scorer];
        float line = k.line(m.rink), a = m.scorer == 0 ? -1 : 1, deep = Math.max(2.5f, (line - m.shotFromZ) * a);
        float turn = 0.85f * U.clamp(U.atan2(m.shotFromX, deep), -0.8f, 0.8f), c = U.cos(turn), s = U.sin(turn);
        float fx = -s, fz = a * c, rx = -fz, rz = fx;
        float ax = puck.x, az = puck.z, l0 = 9, l1 = -9, f0 = 99, f1 = -99;
        for (int i = 0; i < 3; i++) {
            float px = i == 0 ? ax : (i * 2 - 3) * (Rink.MOUTH + 0.3f), pz = i == 0 ? az : line;
            float l = px * rx + pz * rz, f = px * fx + pz * fz;
            l0 = Math.min(l0, l);
            l1 = Math.max(l1, l);
            f0 = Math.min(f0, f);
            f1 = Math.max(f1, f);
        }
        float side = (l0 + l1) / 2, wide = 0.52f * Math.min(1.2f, app.ui.wide / app.ui.tall);
        float far = Math.max(3.2f, ((l1 - l0) / 2 + 0.9f) / wide - 0.4f * (f1 - f0)), high = 3.0f + 0.46f * (far + f1 - f0), mid = (f0 + f1) / 2, from = f0 - far;
        float gx = rx * side + fx * from, gz = rz * side + fz * from, yaw = U.atan2(-fx, -fz), pitch = -U.atan2(high - 0.5f, mid - from);
        if (cut) { cut = false; w.camX = gx; w.camY = high; w.camZ = gz; w.yaw = yaw; w.pitch = pitch; }
        w.camX = U.ease(w.camX, gx, 5, dt);
        w.camY = U.ease(w.camY, high, 5, dt);
        w.camZ = U.ease(w.camZ, gz, 5, dt);
        w.yaw = yaw;
        w.pitch = U.ease(w.pitch, pitch, 5, dt);
        w.tan = 0.52f;
        if (back > end) skipLook();
    }

    // ---- The walrus sweeps the ice ----

    private void startSweep() {
        sweep = 0;
        letGo();
        w.actors.add(coach);
        app.intermission(this);
    }

    private void sweeping(float dt) {
        sweep += dt;
        float t = U.sat(sweep / 3.6f), z = U.mix(-m.rink.l - 1.5f, m.rink.l + 2.5f, t * t * (3 - 2 * t));
        coach.x = Math.min(m.rink.w - 2.2f, 6.3f * wide - 2.0f) * U.sin(t * 13);
        coach.z = z;
        coach.y = 0;
        coach.face = 0.9f * U.cos(t * 13);
        coach.tiltX = 0.12f * U.cos(t * 13);
        coach.tiltZ = 0.55f;
        m.rink.sweep(z);
        w.worn.sweep(z);
        for (Puppet p : puppets) p.move(m, dt);
        crowd(dt);
        if (t >= 1) swept = true;
        cx = U.ease(cx, 0, 3, dt);
        cz = U.ease(cz, -0.5f, 3, dt);
        aim(0);
    }

    void nextPeriod() {
        if (sweep < 0) return;
        sweep = -1;
        swept = false;
        w.actors.remove(coach);
        m.rink.sweep();
        w.worn.sweep(99);
        m.next();
        dark = 1;
        aim(1);
        app.sound.another();
        say(m.empty ? "Empty nets!" : m.sudden ? "Next goal wins" : "Period " + m.period, Ui.PALE, 1.6f);
    }

    // ---- On the glass ----

    void hud(Ui u) {
        if (dark > 0 && !lookingBack()) u.shade(dark);
        float y = u.top + 14;
        u.tablet("bone", 250, y, 500, 122, 1);
        dab(u, 318, y + 60, coat[0]);
        dab(u, 682, y + 60, coat[1]);
        u.text(false, "" + m.score[0], 408, y + 62, 92, 1, Ui.INK, 1);
        u.text(false, "" + m.score[1], 592, y + 62, 92, 1, Ui.INK, 1);
        int c = Math.max(0, (int) Math.ceil(m.clock));
        u.text(false, c / 60 + ":" + (c % 60 < 10 ? "0" : "") + c % 60, 500, y + 48, 40, 1, Ui.INK, 1);
        for (int i = 0; i < 3; i++) u.sign("dot", 476 + i * 24, y + 88, 8, i < m.period ? Ui.RED : 0xB79C74, 1);
        if (word != null && wordFor > 0) {
            float a = U.sat(wordFor * 4), s = lookingBack() ? 64 : 58, l = Math.min(820, u.width(true, word, s));
            u.tablet("dark", 500 - l / 2 - 46, y + 150, l + 92, 104, a);
            u.fit(true, word, 500, y + 204, s, 820, 1, wordColour, a);
        }
        if (lookingBack()) {
            boolean held = back >= shotFrame;
            if (held) {
                String t = m.why == Match.SLID && sliding() && m.wrongWay ? "Keeper slid the wrong way" : WHY[m.why];
                if (m.scorer == 1 && t.startsWith("Keeper")) t = "Your k" + t.substring(1);
                float l = Math.min(860, u.width(true, t, 66)), a = U.sat(freeze * 6);
                float yy = u.tall - u.bottom - 262;
                u.tablet(m.scorer == 0 ? "amber" : "bone", 500 - l / 2 - 50, yy, l + 100, 124, a);
                u.fit(true, t, 500, yy + 64, 66, 860, 1, Ui.INK, a);
            }
            float yy = u.tall - u.bottom - 112;
            u.tablet("dark", 350, yy, 300, 84, 0.9f);
            u.text(false, "Play on", 392, yy + 43, 42, 0, Ui.PALE, 1);
            u.sign("next", 612, yy + 42, 34, Ui.PALE, 1);
        }
    }

    private void dab(Ui u, float x, float y, Coat c) {
        u.token("dark", x, y, 40, 1);
        u.sign("dot", x, y, 29, c.rgb(0), 1);
        u.sign("dot", x, y, 13, c.rgb(6), 1);
    }
}
