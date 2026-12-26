package hoop.game;

import hoop.M;
import hoop.audio.Sound;
import hoop.gfx.*;
import hoop.sim.*;
import java.util.ArrayList;

/** A match or a lesson as it is played: thumbs, camera, score strips, the gold ring, and a look back at what decided a basket. */
public final class Play {
    static final class Piece { int team, value, number, sheet, color, why; float t; }

    private Scene s;
    private Kit k;
    private Paper p;
    private final Save save;
    private final Sound sound;
    public final Road.Stop stop;
    public final Coach coach;
    public final Match g;
    public Man me;
    final Body[] body;
    private final Look[] looks;
    final ArrayList<Piece> strip = new ArrayList<Piece>();
    /** Points by what decided them, for both sides, and our misses by why. */
    final int[][] points = new int[2][Why.COUNT];
    final int[] missed = new int[Why.COUNT];
    int fakes, passes, steals, blocks, swishes, big, crosses, far, dunks, gold, sheets;
    boolean over;
    float overT;
    private float clock, speed = 1, cheer;
    private int first = 0;

    // Fingers
    private int stickId = -1, padId = -1, smallId = -1;
    private float ox, oy, sx, sy;
    private boolean press, letGo, small;
    private Man passTo;
    float padDown, smallDown;

    Play(Scene s, Kit k, Save save, Sound sound, Road.Stop stop, Coach coach, Look you, float level, int easier, int first) {
        this.s = s; this.k = k; this.save = save; this.sound = sound; this.stop = stop; this.coach = coach;
        p = s.p;
        if (coach != null) g = coach.g;
        else {
            Man[] ours = Road.mates(stop.side, level);
            g = Road.match(stop, ours, easier, first, level);
            for (int i = 0; i < stop.side; i++) g.men[stop.side + i].brain.seed(save.games * 131 + i * 7 + stop.n);
        }
        me = g.men[0];
        s.court(g.court);
        looks = new Look[g.men.length];
        body = new Body[g.men.length];
        Look theirs = coach != null ? Coach.look() : App.rivalLook(stop, 0, you);
        for (int i = 0; i < looks.length; i++) {
            int q = i % g.side;
            if (i == 0) looks[i] = you;
            else if (i < g.side) { looks[i] = Road.look(i == 1 ? Road.LOLA : Road.SAM, you); }
            else if (coach != null) looks[i] = i == g.side ? theirs : Road.look(Road.PIP, theirs);
            else looks[i] = q == 0 ? theirs : Road.look(stop.rivals[q], theirs);
            body[i] = new Body(looks[i], i * 5 + (coach != null ? 3 : stop.n));
        }
        for (int i = 0; i < g.score[1]; i++) { Piece c = new Piece(); c.team = 1; c.value = 1; c.sheet = -1; c.color = theirs.shirt; c.t = 9; strip.add(c); }
        for (int i = 0; i < ring.length; i++) ring[i] = new Still(g.men.length);
        aimCamera(0);
        camX = wantX; camZ = wantZ; camF = wantF;
    }

    /** The screen was made anew. */
    void moved(Scene s, Kit k) { this.s = s; this.k = k; p = s.p; }

    static boolean near(int a, int b) { return Math.abs((a >> 16 & 255) - (b >> 16 & 255)) + Math.abs((a >> 8 & 255) - (b >> 8 & 255)) + Math.abs((a & 255) - (b & 255)) < 130; }
    int color(int team) { return looks[team * g.side].shirt; }
    /** Our colour for marks and pads. Gold always means room to shoot, so a golden shirt lends its other colour. */
    private int tone() { Look l = looks[0]; return near(l.shirt, 0xF7B51F) ? near(l.trim, 0xF7B51F) ? Kit.CREAM : l.trim : l.shirt; }

    // ---- Time ---------------------------------------------------------------------------------------------------

    void update(float dt) {
        clock += dt;
        banner(dt);
        for (Piece c : strip) { if (c.t < .95f && c.t + dt >= .95f && c.sheet >= 0) sound.play("lay", .5f, 1, c.team == 0 ? -.4f : .4f); c.t += dt; }
        // The beat grows with the score; it stops for a look back and at the end.
        float most = Math.max(g.score[0], g.score[1]) / (float) g.target;
        sound.lively(coach != null ? .2f : g.phase == Match.OVER ? 0 : look != null ? .1f : .3f + .7f * most);
        cheer = Math.max(0, cheer - dt * .45f);
        lineGlow += ((g.mustClear && g.turn == 0 && g.phase == Match.LIVE ? 1 : g.mustClear && g.phase == Match.LIVE ? .35f : 0) - lineGlow) * M.ease(8, dt);
        if (look != null) { lookBack(dt); return; }
        boolean mine = me.raising() && me.let < 0 && me.state != Man.DUNK && me.state != Man.FAKE;
        float want = g.phase == Match.OVER && overT < .8f ? .55f : mine ? (coach != null && coach.got == 0 ? .5f : .72f) : coach != null ? coach.slow : 1;
        speed += (want - speed) * M.ease(mine ? 30 : 9, dt);
        choose();
        wishes();
        float sim = dt * speed;
        int n = Math.max(1, (int) Math.ceil(sim / Match.DT - .01f));
        for (int i = 0; i < n; i++) {
            if (i == 0) { me.press = press; me.letGo = letGo; if (small) { if (g.handler() == me) { me.pass = true; me.passTo = passTo == null ? target() : passTo; } else me.steal = true; } press = letGo = small = false; passTo = null; }
            g.step(sim / n);
            for (Event e : g.events) event(e);
            g.events.clear();
        }
        if (coach != null) coach.step(me, sim, dt);
        bodies(sim);
        keep(sim);
        aimCamera(sim);
        if (g.phase == Match.OVER) { overT += dt; if (overT > 2.6f && look == null) over = true; }
        if (coach != null && coach.done) over = true;
        if (pendingLook != null && g.phase != Match.LIVE && g.t > .85f && g.phase == Match.SCORED) { look = pendingLook; pendingLook = null; lookT = 0; lookAt = Math.max(oldest(), look.when - 1.0f); }
    }

    /** The thumb on the left as a wish to go somewhere, the pads as wishes of the hands. */
    private void wishes() {
        float dx = 0, dy = 0;
        if (stickId >= 0) {
            float full = 9 * k.u;
            dx = (sx - ox) / full;
            dy = (sy - oy) / full;
            float l = M.len(dx, dy);
            if (l < .16f) dx = dy = 0;
            else { float q = Math.min(1, (l - .16f) / .6f) / l; dx *= q; dy *= q; }
            // The place where the thumb rests follows a long drag, so turning back always answers at once.
            if (l > 1.25f) { ox += (sx - ox) * (1 - 1.25f / l); oy += (sy - oy) * (1 - 1.25f / l); }
        }
        if (g.phase == Match.LIVE) { me.mx = dx; me.mz = dy; }
        me.hold = padId >= 0;
    }

    /** Hands the person whoever matters: ours with the ball, or the one who guards theirs. */
    private void choose() {
        if (g.side == 1) return;
        Man h = g.ball.state == Ball.PASSED ? g.ball.by : g.handler(), c = me;
        if (h == null || g.phase != Match.LIVE) return;
        if (h.team == 0) c = h;
        else if (h.mark != null && h.mark.team == 0) c = h.mark;
        if (c == me || me.inAir()) return;
        me.person = false;
        me.hold = false;
        c.person = true;
        c.touch = me.touch;
        me = c;
    }

    /** The team-mate a pass would go to: the way the thumb points, else whoever has more room and a bigger number. */
    Man target() {
        Man b = null;
        float most = -9;
        float l = M.len(me.mx, me.mz);
        for (int i = 0; i < g.side; i++) {
            Man o = g.men[i];
            if (o == me) continue;
            float dx = o.x - me.x, dz = o.z - me.z, d = Math.max(.1f, M.len(dx, dz)), w = l > .4f ? (dx * me.mx + dz * me.mz) / d / l * 2 : 0;
            w += g.room(o) * .8f + .15f * g.court.at(o.x, o.z).value;
            if (w > most) { most = w; b = o; }
        }
        return b;
    }

    // ---- What happened ------------------------------------------------------------------------------------------

    private void event(Event e) {
        boolean ours = e.who != null && e.who.team == 0, mine = e.who == me;
        float pan = e.who == null ? M.clamp(g.ball.x / 9, -.6f, .6f) : M.clamp(e.who.x / 9, -.6f, .6f);
        if (coach != null) {
            int had = coach.got;
            coach.event(e, me);
            if (coach.got > had) sound.play("good", .7f, 1, 0);
        }
        switch (e.what) {
            case Event.SCORE: {
                Piece c = new Piece();
                c.team = e.who.team; c.value = e.value; c.sheet = e.sheet.id; c.why = e.why;
                c.number = g.swish && !g.ball.touchedRim && !g.ball.touchedBoard && g.shotKind == Man.SHOOT ? e.value - 1 : e.value;
                c.color = s.sheetColor(e.sheet, c.number);
                strip.add(c);
                points[c.team][Math.min(e.why, Why.COUNT - 1)] += e.value;
                sound.play(g.ball.touchedRim || g.ball.touchedBoard || g.shotKind != Man.SHOOT ? "net" : "swish", 1, 1, pan);
                sound.play("peel", .55f, 1, pan);
                if (ours) {
                    sheets |= 1 << e.sheet.id;
                    if (e.why == Why.FAKE) fakes++;
                    if (e.why == Why.PASS) passes++;
                    if (e.why == Why.CROSS) crosses++;
                    if (e.value >= 3) big++;
                    if (g.shotFar > Court.CORNER - .1f) far++;
                    if (g.shotKind == Man.DUNK) dunks++;
                    if (!g.ball.touchedRim && !g.ball.touchedBoard && g.shotKind == Man.SHOOT) swishes++;
                }
                cheer = 1;
                sound.play(ours ? "cheer" : "clap", ours ? .5f : .28f, 1, 0);
                if (coach == null) {
                    say((ours ? Why.OURS : Why.THEIRS)[e.why], "+" + e.value, color(e.who.team), 1.9f);
                    plan(e);
                }
                for (int i = 0; i < g.men.length; i++) {
                    boolean happy = g.men[i].team == e.who.team;
                    body[i].glad = happy ? (g.men[i] == e.who ? 1 : .7f) : -.5f;
                    reactT[i] = .15f + .5f * M.hash(i + (int) (clock * 60), 3);
                    react[i] = happy ? 1 : 2;
                    if (happy && g.men[i] != e.who && M.hash(i, (int) (clock * 30)) < .4f) react[i] = 0;
                }
                break;
            }
            case Event.SHOT:
                if (mine && Math.abs(g.shotError) <= g.shotWindow && g.shotKind == Man.SHOOT) { gold++; hitT = 0; }
                if (e.who.team == 0) hitGold = Math.abs(g.shotError) <= g.shotWindow;
                sound.play("throw", .25f, 1, pan);
                mark(e.who);
                break;
            case Event.MISS:
                if (ours) {
                    missed[e.why]++;
                    if (coach == null && (e.why == Why.EARLY || e.why == Why.LATE || e.why == Why.CROWDED || e.why == Why.FAR) && e.who.person) say(Why.OURS[e.why], null, 0x8C7C6A, 1.1f);
                    else if (coach == null && e.why == Why.TOUGH) say("So close!", null, 0x8C7C6A, 1.1f);
                } else if (coach == null && e.why == Why.CROWDED) say("Good defending", null, color(0), 1.1f);
                break;
            case Event.BLOCK: sound.play("slap", .9f, 1, pan); if (ours) blocks++; cheer = Math.max(cheer, .7f); if (coach == null) say("Blocked!", null, color(e.who.team), 1.2f); buzz = ours ? .8f : .5f; break;
            case Event.STEAL: sound.play("slap", .6f, 1.2f, pan); if (ours) steals++; if (coach == null) say(ours ? "Stolen!" : "They stole it", null, color(e.who.team), 1.2f); buzz = .6f; break;
            case Event.CUT_OFF: sound.play("slap", .5f, 1.1f, pan); if (ours) steals++; if (coach == null) say(ours ? "Pass caught!" : "They caught the pass", null, color(e.who.team), 1.2f); break;
            case Event.STUMBLE: if (coach == null) say(ours ? "They lost you" : "You lost them!", null, color(1 - e.who.team), 1.0f); cheer = Math.max(cheer, .5f); break;
            case Event.CROSS: sound.play("squeak", .35f, .95f + .15f * M.hash((int) (clock * 50), 1), pan); break;
            case Event.BOUNCE: sound.play("bounce" + (bounces++ % 3), M.clamp(e.force * .11f, .08f, .8f), .97f + .06f * M.hash((int) (clock * 70), 2), pan); break;
            case Event.RIM: sound.play("rim", M.clamp(e.force * .16f, .08f, .8f), .96f + .08f * M.hash((int) (clock * 70), 4), pan); break;
            case Event.BOARD: sound.play("board", M.clamp(e.force * .12f, .08f, .8f), 1, pan); break;
            case Event.CATCH: sound.play("catch", .35f, 1, pan); break;
            case Event.PASS: sound.play("throw", .4f, .9f, pan); break;
            case Event.LAND: sound.play("step", .5f, .9f, pan); break;
            case Event.JUMP: sound.play("squeak", .16f, 1.1f, pan); break;
            case Event.MUST_CLEAR: if (ours && coach == null && g.phase == Match.LIVE) { say(save.games < 5 || early() ? "Take it out over the line" : "Take it out", null, color(0), 1.5f); if (mine && e.who.press) sound.play("no", .4f, 1, 0); } break;
            case Event.CLEARED: if (ours) sound.play("tick", .4f, 1.2f, 0); break;
            case Event.START: if (coach == null) say(ours ? "Your ball" : "Their ball", null, color(e.who.team), .9f); for (Body b : body) b.glad = 0; break;
            case Event.OUT: sound.play("whistle", .4f, 1, 0); if (coach == null) say(g.turn == 0 ? "Out. Your ball" : "Out. Their ball", null, color(g.turn), 1.2f); break;
            case Event.END: sound.play("whistle", .7f, 1, 0); break;
            default:
        }
    }

    private int bounces;
    private boolean early() { return stop != null && stop.n < 3; }
    private float hitT = 9;
    private boolean hitGold;
    float buzz;

    // ---- Words --------------------------------------------------------------------------------------------------

    private String word, extra;
    private int wordColor, wordSide = -1;
    private float wordT = 9, wordFor;

    private void say(String w, String more, int color, float time) {
        // A basket's words are not pushed away by smaller news.
        if (extra != null && more == null && wordT < 1.2f) return;
        word = w; extra = more; wordColor = color; wordSide = color == color(1) ? 1 : -1; wordT = 0; wordFor = time;
    }

    private void banner(float dt) { if (look == null) wordT += dt; hitT += dt; }

    // ---- People -------------------------------------------------------------------------------------------------

    private final float[] reactT = new float[6], stepT = {0, .3f, .6f, .9f, 1.2f, 1.5f};
    private final int[] react = new int[6];

    private void bodies(float dt) {
        Man h = g.handler();
        for (int i = 0; i < body.length; i++) {
            Man m = g.men[i];
            Body b = body[i];
            b.lookX = g.ball.x;
            b.lookZ = g.ball.z;
            if (h == m) { b.lookX = 0; b.lookZ = Court.HOOP_Z; }
            Man d = null;
            for (Man o : g.men) if (o.team != m.team && (d == null || M.len(o.x - m.x, o.z - m.z) < M.len(d.x - m.x, d.z - m.z))) d = o;
            if ((g.phase == Match.SCORED || g.phase == Match.OVER) && react[i] > 0 && m.state == Man.FREE && m.speed() < .8f && coach == null) {
                reactT[i] -= dt;
                if (reactT[i] <= 0) { b.show(react[i] == 1 ? "cheer" + (int) (M.hash(i + strip.size() * 5, 8) * 6.99f) : "sulk" + (int) (M.hash(i + strip.size() * 5, 9) * 2.99f)); react[i] = 0; }
            }
            if (g.phase == Match.CHECK || g.phase == Match.LIVE) { if (b.show != null) b.show(null); if (g.phase == Match.LIVE) b.glad *= 1 - dt; }
            if (m.speed() > 2.4f && !m.inAir()) { stepT[i] -= dt * m.speed(); if (stepT[i] < 0) { stepT[i] += 1.9f; sound.play("step", m == me ? .13f : .07f, .9f + .2f * M.hash(i + bounces, (int) (clock * 9)), M.clamp(m.x / 9, -.6f, .6f)); } }
            b.update(dt, m, g.ball, h != null && h.team != m.team && g.phase == Match.LIVE, d != null && M.len(d.x - m.x, d.z - m.z) < 1.8f);
        }
    }

    // ---- Camera -------------------------------------------------------------------------------------------------

    private float camX, camZ = 8, camF = 34, wantX, wantZ, wantF;

    /** Stands behind the player with the ball, so that their feet and the whole hoop are always in the picture. */
    private void aimCamera(float dt) {
        Man h = g.handler();
        float x = h != null ? M.lerp(h.x, me.x, .4f) : M.lerp(g.ball.x, me.x, .5f), z = h != null ? Math.max(h.z, me.z) : Math.max(Math.min(g.ball.z, 9), me.z);
        for (Man m : g.men) if (g.side > 1) z = Math.max(z, Math.min(m.z, z + 1.2f));
        wantX = x;
        wantZ = M.clamp(z, 4.6f, 9.8f);
        if (Math.abs(x) > 1.2f) sideTo = Math.signum(x);
        camSide += (sideTo - camSide) * M.ease(1.1f, dt);
        if (dt > 0) { camX += (wantX - camX) * M.ease(3.2f, dt); camZ += (wantZ - camZ) * M.ease(wantZ > camZ ? 4.2f : 1.7f, dt); }
        else { camX = wantX; camZ = wantZ; }
        eye(camX, camZ);
    }

    private void eye(float cx, float cz) {
        // A little to one side, so that nobody hides exactly behind the player in front.
        float ex = cx * .74f + camSide * (2.7f - 1.3f * Math.min(1, Math.abs(cx) / 3)), ez = cz + 6.5f, ey = 4.2f, low = M.atan2(ey, 5.75f), high = M.atan2(ey - 4.05f, ez - Court.BOARD_Z);
        s.eye.fov = (float) Math.toDegrees(low - high) / .86f;
        float pitch = -(low + high) / 2 - .012f, far = 10, side = M.atan2(cx * .50f - ex, ez - 3.2f);
        s.eye.shiftX = 0;
        // The hoop stays between the two score strips, whatever corner the ball is in.
        float half = (float) Math.atan(Math.tan(Math.toRadians(s.eye.fov / 2)) * p.w / p.h), gap = 1 - (k.left + 29 + stripWide()) / (k.wide / 2), free = Math.max(.02f, (float) Math.atan(Math.tan(half) * gap) - .085f), hoop = M.atan2(-ex, ez - 1.4f);
        side = M.clamp(side, hoop - free, hoop + free);
        s.eye.aim(ex, ey, ez, ex + M.sin(side) * far, ey + M.sin(pitch) / M.cos(pitch) * far, ez - M.cos(side) * far);
    }
    private float camSide = 1, sideTo = 1;

    // ---- Looking back -------------------------------------------------------------------------------------------

    /** Everything needed to show a moment again. */
    private static final class Still {
        final float[][] world;
        final float[] lid, brow, mouth, open, gaze, fist, swing, x, z;
        final float[] turn = new float[9];
        float bx, by, bz, nx, ny, nz, camX, camZ, side, t = -1, room;
        /** The numbers on the floor, and how many pieces lay on the strips. */
        final int[] sheet = new int[24];
        int pieces;
        int holder;
        boolean in;

        Still(int n) { world = new float[n][63]; lid = new float[n]; brow = new float[n]; mouth = new float[n]; open = new float[n]; gaze = new float[n]; fist = new float[n]; swing = new float[n]; x = new float[n]; z = new float[n]; }
    }

    private static final class Look2 { float when, end; int why, shooter, guard; boolean ours; }

    private final Still[] ring = new Still[420];
    private int at;
    private Look2 look, pendingLook, decide;
    private float lookT, lookAt;
    private int looks2;

    private void keep(float dt) {
        Still q = ring[at];
        at = (at + 1) % ring.length;
        q.t = g.clock;
        for (int i = 0; i < body.length; i++) {
            Body b = body[i];
            System.arraycopy(b.world, 0, q.world[i], 0, Math.min(63, b.world.length));
            q.lid[i] = b.mood.lid; q.brow[i] = b.mood.brow; q.mouth[i] = b.mood.mouth; q.open[i] = b.mood.open; q.gaze[i] = b.mood.look; q.fist[i] = b.fist; q.swing[i] = b.swing();
            q.x[i] = g.men[i].x; q.z[i] = g.men[i].z;
        }
        System.arraycopy(g.ball.turn, 0, q.turn, 0, 9);
        q.bx = g.ball.x; q.by = g.ball.y; q.bz = g.ball.z; q.nx = g.ball.netX; q.ny = g.ball.netY; q.nz = g.ball.netZ; q.in = g.ball.in;
        for (int i = 0; i < g.court.sheets.size(); i++) q.sheet[i] = g.court.sheets.get(i).value;
        q.pieces = strip.size();
        q.camX = camX; q.camZ = camZ; q.side = camSide;
        Man h = g.handler();
        q.holder = -1;
        for (int i = 0; i < body.length; i++) if (g.men[i] == h) { q.holder = i; q.room = g.room(h); }
    }

    private float oldest() { float t = 1e9f; for (Still q : ring) if (q.t >= 0) t = Math.min(t, q.t); return t; }

    /** Remembers when the throw was decided. */
    private void mark(Man m) {
        Look2 l = new Look2();
        l.ours = m.team == 0;
        l.why = g.shotWhy;
        float now = g.clock, up = now - m.t;
        for (int i = 0; i < body.length; i++) if (g.men[i] == m) l.shooter = i;
        l.guard = -1;
        float best = 9;
        for (int i = 0; i < body.length; i++) if (g.men[i].team != m.team) { float d = M.len(g.men[i].x - m.x, g.men[i].z - m.z); if (d < best) { best = d; l.guard = i; } }
        l.when = l.why == Why.FAKE ? now - m.sinceFooled + .22f : l.why == Why.CROSS ? now - m.sinceBeaten + .12f : l.why == Why.BOARD ? now - m.sinceBoard : l.why == Why.PASS ? now - m.sinceCatch + .1f : l.why == Why.REACHED ? now - m.sinceReached + .1f : l.why == Why.STOOD ? now : l.why == Why.PAST ? up - .05f : up + .12f;
        decide = l;
    }

    /** A reason that is new, or that comes back, is worth a second look; at most two in a match. */
    private void plan(Event e) {
        if (!save.coach || looks2 >= 2 || decide == null || g.phase == Match.OVER || e.why == Why.TOUGH || e.why == Why.STOOD && e.who.team == 0 || e.why == Why.STEAL) return;
        int id = e.why + (e.who.team == 0 ? 0 : 16), times = 0;
        for (Piece c : strip) if (c.team == e.who.team && c.why == e.why && c.sheet >= 0) times++;
        if (!(save.seen[id] == 0 || (save.seen[id] < 4 && times >= 2 && e.who.team == 1))) return;
        save.seen[id]++;
        looks2++;
        pendingLook = decide;
        pendingLook.end = g.clock + .55f;
        pendingLook.why = e.why;
    }

    /** Slower and slower up to the moment that decided it, a rest there, and on until the ball has dropped through. */
    private void lookBack(float dt) {
        lookT += dt;
        if (lookAt < look.when) lookAt = Math.min(look.when, lookAt + dt * M.lerp(1, .42f, M.smooth(look.when - .8f, look.when - .3f, lookAt)));
        else if (heldT < 1.5f) heldT += dt;
        else lookAt += dt * M.lerp(.5f, 1.1f, M.smooth(look.when, look.when + .4f, lookAt));
        if (lookAt > look.end || lookT > 9) endLook();
    }
    private float heldT;
    /** The moment of the past that is being drawn. */
    private Still shown;

    private void endLook() { look = null; shown = null; heldT = 0; aimCamera(.0001f); }

    private Still still(float t) {
        Still b = null;
        for (Still q : ring) if (q.t >= 0 && q.t <= t + .001f && (b == null || q.t > b.t)) b = q;
        return b == null ? ring[0] : b;
    }

    private final Ball past = new Ball();
    private float lookSide;

    /** From which side the one who scored is not hidden by anybody, before, at and after the moment that decided it. */
    private float side(Look2 l) {
        float best = 1e9f, side = 1;
        float now = camSide, first = still(l.when).side;
        for (int n = 0; n < 11; n++) {
            float c = n == 0 ? first : (n % 2 == 0 ? 1 : -1) * (.7f + (n - 1) / 2 * .6f), bad = n == 0 ? 0 : .08f + .05f * Math.abs(c - first);
            for (int j = 0; j < 4; j++) {
                Still q = still(l.when - .5f + j * .3f);
                camSide = c;
                eye(q.camX, q.camZ);
                s.eye.ready(p.w, p.h);
                if (!s.eye.see(q.x[l.shooter], 1.2f, q.z[l.shooter])) { bad += 3; continue; }
                float x = s.eye.px, d = s.eye.depth, m = s.eye.scale(d);
                if (x < p.w * .06f || x > p.w * .94f) bad += 2;
                for (int i = 0; i < body.length; i++) {
                    if (i == l.shooter || !s.eye.see(q.x[i], 1.2f, q.z[i])) continue;
                    // Somebody behind hides nothing, but the two still melt into one another.
                    bad += (s.eye.depth < d ? 2.4f : i == l.guard ? .6f : .2f) * M.smooth(.85f, .25f, Math.abs(s.eye.px - x) / m) * (j == 1 || j == 2 ? 2.2f : 1);
                }
            }
            if (bad < best) { best = bad; side = c; }
        }
        camSide = now;
        return side;
    }

    private void drawLook() {
        if (shown == null) lookSide = side(look);
        Still q = shown = still(lookAt);
        int[] numbers = new int[g.court.sheets.size()];
        for (int i = 0; i < numbers.length; i++) { Court.Sheet c = g.court.sheets.get(i); numbers[i] = c.value; c.value = q.sheet[i]; }
        float now = camSide;
        camSide = lookSide;
        eye(q.camX, q.camZ);
        camSide = now;
        float close = M.smooth(0, .7f, heldT) * (1 - M.smooth(look.when, look.when + .4f, lookAt));
        s.eye.fov *= 1.09f - .47f * close;
        if (close > 0) {
            // Leans in on the two it is about, and back out for the flight of the ball.
            float ax = q.x[look.shooter], az = q.z[look.shooter], far = M.len(ax - s.eye.x, az - s.eye.z), in = .75f * close, up = s.eye.y + M.sin(s.eye.pitch) / M.cos(s.eye.pitch) * far;
            s.eye.aim(s.eye.x, s.eye.y, s.eye.z, M.lerp(s.eye.x + M.sin(s.eye.yaw) * far, ax, in), M.lerp(up, 1.35f, in), M.lerp(s.eye.z - M.cos(s.eye.yaw) * far, az, in));
        }
        s.eye.shiftY = -.05f;
        s.eye.ready(p.w, p.h);
        System.arraycopy(q.turn, 0, past.turn, 0, 9);
        past.x = q.bx; past.y = q.by; past.z = q.bz; past.netX = q.nx; past.netY = q.ny; past.netZ = q.nz; past.in = q.in;
        Body[] b = body;
        float[][] kept = new float[b.length][];
        float[] mood = new float[b.length * 7];
        for (int i = 0; i < b.length; i++) {
            kept[i] = b[i].world.clone();
            System.arraycopy(q.world[i], 0, b[i].world, 0, 63);
            Figure.Mood m = b[i].mood;
            int o = i * 7;
            mood[o] = m.lid; mood[o + 1] = m.brow; mood[o + 2] = m.mouth; mood[o + 3] = m.open; mood[o + 4] = m.look; mood[o + 5] = b[i].fist;
            m.lid = q.lid[i]; m.brow = q.brow[i]; m.mouth = q.mouth[i]; m.open = q.open[i]; m.look = q.gaze[i]; b[i].fist = q.fist[i];
        }
        s.clock = clock;
        s.begin();
        s.shadows(b, past);
        s.stoodOn = -1;
        s.lineGlow = 0;
        s.backdrop();
        if (q.holder >= 0) s.space(q.x[q.holder], q.z[q.holder], q.room, 1);
        if (look.guard >= 0 && close > 0) {
            float ax = q.x[look.shooter], az = q.z[look.shooter], bx = q.x[look.guard], bz = q.z[look.guard];
            s.circle(bx, bz, .42f, .05f, looks[look.guard].shirt, close);
        }
        s.players(b, g.men, past);
        for (int i = 0; i < numbers.length; i++) g.court.sheets.get(i).value = numbers[i];
        for (int i = 0; i < b.length; i++) {
            System.arraycopy(kept[i], 0, b[i].world, 0, kept[i].length);
            Figure.Mood m = b[i].mood;
            int o = i * 7;
            m.lid = mood[o]; m.brow = mood[o + 1]; m.mouth = mood[o + 2]; m.open = mood[o + 3]; m.look = mood[o + 4]; b[i].fist = mood[o + 5];
        }
    }

    // ---- Drawing ------------------------------------------------------------------------------------------------

    private float lineGlow, stood;
    private int stoodOn = -1;

    void draw() {
        s.eye.shiftY = 0;
        if (look != null) drawLook();
        else {
            s.clock = clock;
            s.cheer = cheer;
            s.lookX = g.ball.x;
            s.lineGlow = lineGlow;
            Man h = g.handler();
            Court.Sheet on = h != null && h.team == 0 && g.phase == Match.LIVE ? g.court.at(h.x, h.z) : null;
            int id = on == null ? -1 : on.id;
            if (id != stoodOn) { stood = 0; if (id >= 0) stoodOn = id; }
            stood += ((id >= 0 ? 1 : 0) - stood) * .2f;
            s.stoodOn = stoodOn;
            s.stood = stood;
            s.eye.ready(p.w, p.h);
            s.begin();
            s.shadows(body, g.ball);
            s.backdrop();
            marks(h);
            s.players(body, g.men, g.ball);
        }
        if (look == null) meter();
        p.flush();
        if (coach == null) scores();
        if (look == null) pads();
        k.shift = -.8f * k.top;
        if (coach != null) card();
        k.shift = 0;
        if (look == null) words();
        else {
            k.sheet(k.wide / 2, 88, 74, 13, look.ours ? 0xFFF6E0 : Kit.CREAM, -.01f, 1.4f, 61);
            k.sheet(k.wide / 2 - 35, 87, 9, 16, looks[look.ours ? 0 : g.side].shirt, .04f, 1.0f, 62);
            face(looks[look.ours ? 0 : g.side], k.wide / 2 - 35, 86.5f, 7);
            k.fit(Letters.SMALL, (look.ours ? Why.OURS : Why.THEIRS)[look.why], k.wide / 2 + 4, 87.2f, 6, .5f, 60, Kit.INK, 0);
            k.sheet(k.wide / 2 + 4, 95.4f, 38, 5.8f, Kit.INK, .006f, .4f, 63);
            k.text("Tap to go on", k.wide / 2 + 4, 95.4f, 3.6f, .5f, Kit.CREAM);
        }
    }

    /** What lies on the ground: who you are, the room round the ball, and who a pass would reach. */
    private void marks(Man h) {
        if (g.phase == Match.OVER) return;
        if (h != null && g.phase == Match.LIVE && !(g.mustClear)) s.space(h.x, h.z, h.raising() ? h.open : g.room(h), h.inAir() ? .5f : 1);
        if (me != h || g.mustClear || g.phase != Match.LIVE) s.circle(me.x, me.z, .46f, .07f, tone(), .95f);
        if (g.side > 1 && h == me && g.phase == Match.LIVE) {
            Man t = target();
            if (t != null) s.circle(t.x, t.z, .42f + .03f * M.sin(clock * 6), .05f, g.room(t) > .5f ? 0xF7B51F : 0xF6EBD6, .9f);
        }
    }

    /** The ring that closes round the ball: let go while it lies in the gold. */
    private void meter() {
        Man m = me;
        if (!(m.raising() && m.let < 0 && g.ball.state == Ball.HELD) || m.state == Man.DUNK || m.state == Man.FAKE) { if (hitT < .5f && hitGold) burst(); return; }
        if (m.t < .05f || !s.eye.see(g.ball.x, g.ball.y, g.ball.z)) return;
        float cx = s.eye.px, cy = s.eye.py, rb = s.eye.scale(s.eye.depth) * Ball.R, base = rb * 2.5f, rate = rb * 11, left = m.ideal - m.t, win = g.window(m, Math.min(m.open, (m.open + g.room(m)) / 2), m.state == Man.LAYUP);
        boolean in = Math.abs(left) <= win;
        float thick = Math.max(3, 2 * win * rate);
        p.edge = 0;
        band(cx, cy, base, thick + rb * .5f, 0x2A1A3C, .55f);
        band(cx, cy, base, thick, in ? 0xFFD75A : 0xF7B51F, 1);
        band(cx, cy, Math.max(rb * 1.1f, base + left * rate), rb * (in ? .62f : .42f), in ? 0xFFFFFF : 0xFFF6E0, 1);
        p.edge = Math.max(1.5f, p.h / 420f);
    }

    private final float[] q = new float[31 * 3];

    private void band(float x, float y, float r, float thick, int color, float a) {
        for (int i = 0; i <= 30; i++) { float t = i * 2 * M.PI / 30; q[i * 3] = x + M.cos(t) * r; q[i * 3 + 1] = y + M.sin(t) * r; q[i * 3 + 2] = 1; }
        p.ribbon(q, 31, thick, thick, color, a);
    }

    private void burst() {
        if (!s.eye.see(g.ball.x, g.ball.y, g.ball.z)) return;
        float r = s.eye.scale(s.eye.depth) * Ball.R * (2.6f + hitT * 7);
        band(s.eye.px, s.eye.py, r, r * .22f * (1 - hitT * 2), 0xF7B51F, 1 - hitT * 2);
    }

    // ---- Score --------------------------------------------------------------------------------------------------

    float stripWide() { return Math.min(46, k.wide / 2 - k.left - 53); }

    /** Two strips that fill up to the number needed. Every piece is as wide as the basket was worth. */
    private void scores() {
        for (int team = 0; team < 2; team++) strip(team, team == 0 ? k.left + 3 : k.wide - k.right - 16, 3 - k.top * .8f, stripWide(), 1, true);
        if (stop.rule != null) {
            float w = Kit.wide(Letters.SMALL, stop.rule, 2.9f) + 5;
            k.sheet(k.left + 3 + w / 2, 18.5f - k.top * .8f, w, 6, Kit.CREAM, .008f, .6f, 71);
            k.text(stop.rule, k.left + 3 + w / 2, 18.6f - k.top * .8f, 2.9f, .5f, Kit.INK);
        }
    }

    /** x is the outer end; the strip of theirs runs the other way. */
    void strip(int team, float x, float y, float w, float size, boolean fly) {
        int d = team == 0 ? 1 : -1, sum = 0;
        float h = 8.4f * size, one = w / g.target, x0 = x + d * 25 * size, mid = y + h / 2;
        k.sheet(x + d * 12 * size, mid + .3f, 24 * size, h + 1.6f, color(team), 0, .9f, 40 + team);
        int ink = Scene.ink(color(team));
        face(looks[team * g.side], x + d * 5.4f * size, mid + .2f, 7.2f * size);
        k.sheet(x0 + d * w / 2, mid, w + 1.4f, h * .78f, Kit.INK, 0, .7f, 42 + team);
        for (int i = 1; i < g.target; i++) k.sheet(x0 + d * i * one, mid, .25f, h * .5f, 0x55466B, 0, 0, 2);
        for (int i = 0; i < pieces(); i++) {
            Piece c = strip.get(i);
            if (c.team != team) continue;
            float a = sum * one, b = Math.min(g.target, sum + c.value) * one, cx = x0 + d * (a + b) / 2, f = c.sheet < 0 || !fly ? 1 : M.clamp((c.t - .1f) / .85f, 0, 1);
            sum += c.value;
            if (b - a < .1f) continue;
            float pop = f >= 1 && fly ? 1 + .25f * Math.max(0, 1 - (c.t - .95f) * 4) : 1;
            if (f < 1) { s.peel(c.sheet, f, (cx - (b - a) / 2) * k.u, (mid + k.top - h * .33f) * k.u, (cx + (b - a) / 2) * k.u, (mid + k.top + h * .33f) * k.u, c.number); continue; }
            k.sheet(cx, mid, b - a - .5f, h * .66f * pop, c.color, 0, .3f, 80 + sum);
            if (c.sheet >= 0) k.big("" + c.value, cx, mid + .1f, h * .36f * pop, .5f, Scene.ink(c.color), 0);
        }
        k.fit(Letters.BIG, "" + (fly ? shown(team) : g.score[team]), x + d * 16.4f * size, mid + .2f, 5.6f * size, .5f, 13 * size, ink, 0);
    }

    /** The number changes when the piece arrives. */
    private int shown(int team) { int n = 0; for (int i = 0; i < pieces(); i++) { Piece c = strip.get(i); if (c.team == team && (c.t > .9f || c.sheet < 0)) n += c.value; } return n; }
    private int pieces() { return shown == null ? strip.size() : Math.min(shown.pieces, strip.size()); }

    /** A small head with somebody's own skin and hair, in the colours of their shirt. */
    void face(Look l, float x, float y, float r) { App.face(k, l, x, y, r); }

    private void words() {
        if (word == null || wordT > wordFor || g.phase == Match.OVER && extra == null) return;
        float in = M.smooth(0, .16f, wordT), out = M.smooth(wordFor - .18f, wordFor, wordT), y = 31 - k.top * .8f - (1 - in) * 6;
                // On the side of whoever it is about, so that the hoop stays free.
        float w = Kit.wide(Letters.SMALL, word, 4.6f), more = extra == null ? 0 : 15, all = w + 7 + more, size = 1;
        if (s.eye.see(0, Court.RIM, Court.HOOP_Z)) {
            float hoop = s.eye.px / k.u, half = 1.05f * s.eye.scale(s.eye.depth) / k.u, free = wordSide < 0 ? hoop - half - k.left - 5 : k.wide - k.right - 5 - hoop - half;
            size = M.clamp(free / all, .6f, 1);
        }
        all *= size; more *= size;
        float x = wordSide < 0 ? k.left + 4 + all / 2 : k.wide - k.right - 4 - all / 2;
        x += wordSide * out * (all + 30);
        k.sheet(x, y, all, 10, Kit.CREAM, -.012f, 1.2f, 63);
        k.sheet(x - all / 2, y, 2.4f, 11, wordColor, .02f, .5f, 64);
        k.text(word, x + more / 2 + .6f, y + .1f, 4.6f * size, .5f, Kit.INK);
        if (extra != null) { k.sheet(x - all / 2 + 7.6f, y, 13, 13, wordColor, .05f, 1, 65); k.big(extra, x - all / 2 + 7.4f, y + .2f, 6.6f, .5f, Scene.ink(wordColor), 0); }
    }

    /** What the coach says during a lesson. */
    private void card() {
        float x = k.left + 3, w = Math.min(84, k.wide / 2 - k.left - 23);
        k.sheet(x + w / 2 + 5, 12, w, 20, Kit.CREAM, -.006f, 1.3f, 66);
        k.sheet(x + 8, 12.4f, 15, 21, 0x1F8A6B, .03f, 1, 67);
        face(Coach.look(), x + 8, 11.5f, 14);
        k.lines(Coach.SAY[coach.lesson], x + 18, 4.6f, 3.5f, 0, w - 16, Kit.INK);
        int need = Coach.NEED[coach.lesson];
        for (int i = 0; i < need; i++) k.cut(Kit.STAR, x + w + 1 - i * 7, 22.5f, 3, 3, .1f, coach.got >= need - i ? Kit.GOLD : Kit.PALE, .4f, i);
        if (coach.word != null && coach.wordT < 1.7f) {
            float in = M.smooth(0, .15f, coach.wordT), ww = Kit.wide(Letters.SMALL, coach.word, 5) + 9;
            k.sheet(k.wide / 2, 36 - (1 - in) * 5, ww, 11, coach.good ? Kit.GOLD : Kit.CREAM, .012f, 1.2f, 68);
            k.text(coach.word, k.wide / 2, 36.1f - (1 - in) * 5, 5, .5f, Kit.INK);
        }
        k.button(App.SKIP, 0, k.wide - k.right - 14, 9, 22, 10, Kit.CREAM, 69);
        k.text("Skip", k.wide - k.right - 14, 9.1f, 4.2f, .5f, Kit.INK);
        // A hand shows the thumb what to do, as long as it has not worked yet.
        k.shift = 0;
        int hand = Coach.HAND[coach.lesson];
        if (coach.got > 0 || hand == 0) return;
        if (hand == 3 && stickId < 0) {
            float a = clock % 1.6f / 1.6f, hx = k.left + 24, hy = padY() - 2;
            float[] way = lessonWay();
            float go = M.smooth(.15f, .7f, a) * 12;
            k.cut(Kit.HAND, hx + way[0] * go + 1, hy + way[1] * go + 5, 5, 6, 0, Kit.CREAM, .8f, 5);
        }
        if (hand == 1 && padId < 0 && g.handler() == me) k.cut(Kit.HAND, padX() + 1, Math.min(94 + k.top, padY() + 17.5f) + 1.5f * M.sin(clock * 7), 5, 6, 0, Kit.CREAM, .8f, 5);
        if (hand == 2 && smallId < 0) k.cut(Kit.HAND, smallX() - 2, smallY() - 14 + 1.5f * M.sin(clock * 7), 4.4f, 5.4f, M.PI, Kit.CREAM, .8f, 5);
    }

    private float[] lessonWay() {
        Man c = g.men[g.side];
        switch (coach.lesson) {
            case Coach.PAST: case Coach.FAKE: return new float[]{.6f, -.8f};
            case Coach.BIG: return new float[]{me.x > 0 ? 1 : -1, .1f};
            case Coach.OUT: return new float[]{me.x > 0 ? .5f : -.5f, .85f};
            case Coach.CROSS: return new float[]{M.sin(clock * 4), 0};
            default: { float dx = c.x - me.x, dz = c.z - 1.0f - me.z, l = Math.max(.2f, M.len(dx, dz)); return new float[]{dx / l, dz / l}; }
        }
    }

    // ---- Pads ---------------------------------------------------------------------------------------------------

    public Look[] looks() { return looks; }
    float padX() { return k.wide - k.right - 19; }
    float padY() { return 76 + k.top * .8f; }
    float smallX() { return k.wide - k.right - 44; }
    float smallY() { return 86 + k.top * .8f; }

    private void pads() {
        if (g.phase == Match.OVER) return;
        Man h = g.ball.state == Ball.PASSED ? g.ball.by : g.handler();
        boolean attack = h != null ? h.team == 0 : g.turn == 0 && !g.mustClear, mine = g.handler() == me, may = g.mayShoot(me);
        boolean live = g.phase == Match.LIVE;
        // Where the left thumb is, or could go.
        float a = clock;
        if (stickId >= 0) {
            float bx = ox / k.u, by = oy / k.u - k.top, dx = (sx - ox) / k.u, dy = (sy - oy) / k.u, l = M.len(dx, dy), q = l > 10 ? 10 / l : 1;
            p.alpha = .55f;
            k.cut(Kit.DISC, bx, by, 9.5f, 9.5f, 0, Kit.CREAM, 0, 7);
            p.alpha = 1;
            k.cut(Kit.DISC, bx + dx * q, by + dy * q, 5.2f, 5.2f, 0, tone(), .8f, 8);
        } else {
            p.alpha = .5f;
            k.cut(Kit.DISC, k.left + 24, padY(), 9.5f, 9.5f, 0, Kit.CREAM, 0, 7);
            p.alpha = 1;
            for (int i = 0; i < 4; i++) { float t = i * M.PI / 2; k.cut(Kit.TRI, k.left + 24 + M.cos(t) * 6.3f, padY() + M.sin(t) * 6.3f, 1.6f, 1.6f, t, Kit.INK, 0, 7); }
        }
        boolean down = padId >= 0;
        float px = padX(), py = padY() + (down ? .8f : 0);
        boolean gold = attack && mine && may && live && g.room(me) > .5f && !me.raising();
        int c = !live ? Kit.PALE : attack && !may ? Kit.PALE : gold ? Kit.GOLD : tone();
        k.cut(PAD, px, py, 13.5f, 13.5f, .03f, c, down ? .5f : 1.6f, 9);
        int ink = Scene.ink(c);
        if (attack) { k.cut(Kit.HOOP, px + 2.6f, py + .6f, 5.6f, 5.0f, 0, ink, 0, 3); k.cut(Kit.DISC, px - 3.6f, py - 5.4f, 2.9f, 2.9f, 0, s.ballColor, .3f, 3); }
        else k.cut(Kit.HAND, px, py - 1.4f, 5.4f, 6.0f, 0, ink, 0, 3);
        k.text(attack ? "Shoot" : "Jump", px, py + 8.0f, 3.5f, .5f, ink);
        if (attack && g.side == 1) return;
        down = smallId >= 0;
        px = smallX();
        py = smallY() + (down ? .7f : 0);
        boolean can = !attack && live && g.grabbable(me);
        Man t = attack && mine ? target() : null;
        c = !live ? Kit.PALE : can || (t != null && g.room(t) > .6f) ? Kit.GOLD : Kit.CREAM;
        k.cut(PAD, px, py, 9.2f, 9.2f, -.05f, c, down ? .4f : 1.2f, 10);
        if (attack) { k.cut(Kit.HAND_ARROW, px + 1.4f, py - 1.4f, 3.6f, 3.2f, 0, Kit.INK, 0, 3); k.cut(Kit.DISC, px - 4.0f, py - 1.4f, 1.9f, 1.9f, 0, s.ballColor, .2f, 3); }
        else { k.cut(Kit.DISC, px + 2.2f, py + .6f, 2.4f, 2.4f, 0, s.ballColor, .2f, 3); k.cut(Kit.HAND, px - 1.6f, py - 2.2f, 2.9f, 3.4f, 1.9f, Kit.INK, 0, 3); }
        k.text(attack ? "Pass" : "Steal", px, py + 5.4f, 2.9f, .5f, Kit.INK);
    }

    private static final Cut PAD = Cut.round(11, 1, 1, .07f, 12);

    // ---- Fingers ------------------------------------------------------------------------------------------------

    void touch(int kind, int id, float x, float y) {
        if (kind == App.DOWN) {
            if (look != null) { if (lookT > .25f) endLook(); return; }
            float ux = x / k.u, uy = y / k.u - k.top;
            if (ux < k.wide * .46f) { if (stickId < 0) { stickId = id; ox = sx = x; oy = sy = y; } return; }
            boolean one = g.side == 1 && g.handler() == me;
            if (!one && M.len(ux - smallX(), uy - smallY()) < 11.5f && M.len(ux - smallX(), uy - smallY()) < M.len(ux - padX(), uy - padY())) { smallId = id; small = true; sound.play("tick", .2f, 1, .3f); return; }
            // A tap on a team-mate passes to them.
            if (g.side > 1 && g.handler() == me && M.len(ux - padX(), uy - padY()) > 17)
                for (int i = 0; i < g.side; i++) {
                    Man o = g.men[i];
                    if (o == me || !s.eye.see(o.x, 1.1f, o.z)) continue;
                    float r = s.eye.scale(s.eye.depth);
                    if (Math.abs(s.eye.px - x) < r * .7f && Math.abs(s.eye.py - y) < r * 1.2f) { small = true; passTo = o; smallId = id; return; }
                }
            if (padId < 0) { padId = id; press = true; }
        } else if (kind == App.MOVE) { if (id == stickId) { sx = x; sy = y; } }
        else {
            if (id == stickId) stickId = -1;
            if (id == padId) { padId = -1; letGo = true; }
            if (id == smallId) smallId = -1;
        }
    }

    void lift() { stickId = smallId = -1; if (padId >= 0) { padId = -1; letGo = true; } }

    /** Whether an extra star was earned. */
    boolean earned(int which) {
        int n = stop.much[which];
        switch (stop.star[which]) {
            case Road.SHEETS: return Integer.bitCount(sheets) >= n;
            case Road.LEAD: return g.score[0] - g.score[1] >= n;
            case Road.HOLD: return g.score[0] >= g.target && g.score[1] <= n;
            case Road.FAKES: return fakes >= n;
            case Road.PASSES: return passes >= n;
            case Road.STEALS: return steals >= n;
            case Road.BLOCKS: return blocks >= n;
            case Road.SWISHES: return swishes >= n;
            case Road.BIG: return big >= n;
            case Road.CROSSES: return crosses >= n;
            case Road.FAR: return far >= n;
            case Road.DUNKS: return dunks >= n;
            default: return gold >= n;
        }
    }

    boolean won() { return g.score[0] >= g.target && g.score[0] > g.score[1]; }

    /** One thing worth trying next time: what cost the most points, but never the same thing twice running. */
    int advice(int last) {
        float[] w = new float[Coach.COUNT];
        for (int i = 0; i < Why.COUNT; i++) {
            int l = Kit.reasonLesson(i, true);
            if (l >= 0) w[l] += points[1][i];
            l = Kit.reasonLesson(i, false);
            if (l >= 0) w[l] += missed[i] * 1.1f;
        }
        int b = -1;
        for (int i = 0; i < w.length; i++) if (i != last && w[i] > 0 && (b < 0 || w[i] > w[b])) b = i;
        return b < 0 ? last == Coach.BIG ? Coach.SPACE : Coach.BIG : b;
    }
}
