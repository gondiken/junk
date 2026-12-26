package qc.game;

import qc.audio.Sound;
import qc.gfx.*;
import qc.sim.*;

/** One match, rally or drill on screen: turns touches into shots, runs the simulation and draws it. */
public final class Play implements Match.Listener {
    private static final float INTRO = 3.0f;
    private static final float[] PACES = {0.72f, 0.86f, 1f, 1.14f};
    private static final float[] STRENGTH = {0.8f, 1f, 1.25f};

    public final Match m;
    public final Data.Rival rival;
    public final Venue venue;
    public final String title;
    private final App app;
    private final Save save;
    private final World w;
    private final Sound snd;
    private final Gesture[] g = {new Gesture(), new Gesture()};
    private final Shot shot = new Shot();
    private float acc, clock;
    private float camX, camZ = 24.6f;
    private String call = "", sub = "";
    private float callT = 9;
    private boolean waiting; // the opponent is waiting for a tap before serving
    private float hintT;
    private float stepT;
    private float markX, markZ, markA;
    public boolean done;
    private float doneT;
    /** Counts down while the camera settles behind the player before a match. */
    private float intro;
    private final String[] shown = {"", ""};
    private final float[] popped = {9, 9};
    private float swipeFade;
    private final float[] sx = new float[2], sy = new float[2];

    /** The colour of a weak ball: the moment to hit hard. */
    static final int GOLD = 0xFFB21E;
    /** Whether the coach speaks. */
    boolean coach;
    public Lesson lesson;
    private final Rewind again;
    /** Points by winner and reason. */
    final int[][] tally = new int[2][Why.COUNT];
    private String because = "";
    private float becauseT = 9;
    private int looks, due = -1;
    private float dueT;

    Play(App app, Lesson lesson, Venue venue, long seed) {
        this(app, Match.LESSON, null, venue, null, null, seed, Lesson.NAME[lesson.kind]);
        this.lesson = lesson;
        readSettings();
        app.showFigures(save.look(), save.hand(), Lesson.look(), 1);
        m.p[1].stats = new Stats(0.4f, 1, 0.5f, 0.9f, 0.9f, 0.9f);
        m.style[1] = Style.STEADY;
        m.teach(lesson);
    }

    public Play(App app, int mode, Data.Rival rival, Venue venue, Score score, Drill drill, long seed, String title) {
        this.app = app;
        this.rival = rival;
        this.venue = venue;
        this.title = title;
        save = app.save;
        w = app.world;
        snd = app.sound;
        Athlete me = new Athlete(1, save.hand(), save.stats());
        float shift = new float[]{-0.12f, 0, 0.10f}[save.at("strength", 1, 3)];
        Stats os = rival == null ? new Stats(.7f, 1, .5f, .7f, .7f, .6f) : rival.stats.plus(shift + save.practised(rival.venue * 5 + rival.index));
        Athlete other = new Athlete(-1, rival == null ? 1 : rival.hand, os);
        m = new Match(mode, venue.surface, me, other, score, drill, seed);
        m.style[1] = rival == null ? Style.PARTNER : rival.style;
        m.listener = this;
        again = new Rewind(m);
        readSettings();
        w.setVenue(venue);
        app.showFigures(save.look(), save.hand(), rival == null ? app.partnerLook() : rival.look, other.hand);
        snd.place = venue.ambience;
        gentle = drill != null && java.util.Arrays.asList(Drill.FIRST_STEPS).contains(drill);
        intro = mode == Match.PLAY ? INTRO : 0;
        Data.Ball b = Data.BALLS[save.pick("ball", Data.BALLS)];
        w.feltA = b.a;
        w.feltB = b.b;
        w.seam = b.seam;
    }

    /** Points one side has won for one reason. */
    public int count(int side, int why) {
        return tally[side][why];
    }

    public void readSettings() {
        m.footwork = lesson != null ? Math.max(1, save.at("footwork", 1, 3)) : save.at("footwork", 1, 3);
        coach = save.get("coach", 1) == 1;
        if (!coach) {
            due = -1;
            if (again.on) endLook();
            becauseT = 9;
        }
    }

    // ---- Touch -------------------------------------------------------------------------------------------------

    public void touch(int type, int id, float x, float y, double t) {
        if (intro > 0) {
            // Any touch ends the introduction early.
            if (type == App.DOWN) intro = Math.min(intro, 0.45f);
            return;
        }
        if (again.on) {
            // Looking back is over as soon as anybody touches the screen
            if (type == App.DOWN) endLook();
            return;
        }
        Gesture q = null;
        for (Gesture c : g) if (c.active && c.id == id) q = c;
        if (type == App.DOWN) {
            if (q == null) for (Gesture c : g) if (!c.active) { q = c; break; }
            if (q != null) q.down(id, x, y, t, app.unit);
            return;
        }
        if (q == null) return;
        if (type == App.MOVE) {
            q.move(x, y, t);
            if (q.moved && q.swipe) {
                // It was the start of a swipe after all
                q.moved = false;
                m.freeFeet();
            }
            if (q.usable()) use(q, false);
        } else if (type == App.UP) {
            q.move(x, y, t);
            q.active = false;
            if (q.usable()) use(q, true);
            else if (!q.moved && !q.swipe) tap(q.startX, q.startY);
        } else q.active = false;
    }

    private void tap(float x, float y) {
        if (waiting) {
            waiting = false;
            m.hold = false;
        }
        if (w.cam.ground(x, y)) {
            float gx = w.cam.out[0], gz = w.cam.out[1];
            if (gz < 0.5f) return;
            m.tapMove(gx, gz);
            Athlete a = m.p[0];
            if (m.phase != Match.OVER) {
                markX = a.tx;
                markZ = a.tz;
                markA = 1;
            }
        }
    }

    private void endLook() {
        again.on = false;
        w.clearTrail();
        m.phaseT = Math.max(m.phaseT, 1.4f);
    }

    /** The shot being drawn or already asked for, shown as a path in the air. aimA fades it out. */
    private float aimA;
    private boolean aimServe;
    /** In the first lessons the ball hangs in the air until the player swipes. */
    private final boolean gentle;
    private float waitT;
    private final int[] outcome = new int[16];

    /** A swipe counts while the finger is still moving, so a late swipe is not lost to waiting for the lift. */
    private void use(Gesture q, boolean ended) {
        float k = STRENGTH[save.at("swipe", 1, 3)];
        boolean safe = save.get("safe", 1) == 1;
        sx[0] = q.startX; sy[0] = q.startY; sx[1] = q.curX; sy[1] = q.curY;
        swipeFade = 1;
        if (waiting) {
            waiting = false;
            m.hold = false;
        }
        if (m.serveWaiting(0)) {
            q.toServe(shot, m.p[0].x, m.boxSign(), k, safe);
            aimServe = true;
            aimA = 1;
            if (ended) m.serve(shot);
            return;
        }
        q.toShot(shot, m.p[0].x, k, safe);
        if (lesson != null && !ended) {
            // In a lesson the ball waits for the whole swipe
            if (m.phase == Match.RALLY && m.receiver == 0) {
                aimServe = false;
                aimA = 1;
            }
            return;
        }
        if (m.arm(shot)) {
            aimServe = false;
            aimA = 1;
        }
    }

    // ---- Frame -------------------------------------------------------------------------------------------------

    public void update(float dt, double now) {
        for (Gesture q : g) {
            // A finger resting in one place moves the player without waiting for it to lift.
            if (q.active && !q.moved && !q.swipe && now - q.startT > 0.08 && q.length() < 7) {
                q.moved = true;
                tap(q.startX, q.startY);
            }
        }
        for (int i = 0; i < 2; i++) popped[i] += dt;
        if (intro > 0) {
            intro -= dt;
            return;
        }
        if (again.on) {
            again.run(dt);
            if (!again.on) endLook();
            return;
        }
        becauseT += dt;
        if (due >= 0 && (dueT -= dt) <= 0) {
            due = -1;
            if (again.start(m.time - m.last.time, m.phaseT)) {
                callT = becauseT = 9;
                w.clearTrail();
                looks++;
                return;
            }
        }
        if (lesson != null) {
            lesson.spent += dt;
            lesson.alone += dt;
            for (Gesture q : g) if (q.active) lesson.alone = 0;
            lesson.toldT = Math.max(0, lesson.toldT - dt);
            if (lesson.late() && m.phase != Match.OVER) m.phase = Match.FINISHED; // also when nobody plays
        }
        float pace = PACES[save.at("pace", 1, 4)] * hang(dt);
        acc += dt * pace;
        int guard = 0;
        while (acc >= Ball.DT && guard++ < 24) {
            acc -= Ball.DT;
            m.step();
            again.keep(m);
        }
        if (guard >= 24) acc = 0;
        callT += dt;
        hintT += dt;
        markA = Math.max(0, markA - dt * 1.6f);
        boolean asked = m.p[0].armed || m.phase == Match.TOSS && m.server() == 0;
        for (Gesture q : g) asked |= q.active && q.usable();
        if (!asked) aimA = Math.max(0, aimA - dt * 5);
        swipeFade = Math.max(0, swipeFade - dt * 3.2f);
        Athlete a = m.p[0];
        float sp = (float) Math.sqrt(a.vx * a.vx + a.vz * a.vz);
        stepT -= dt * sp;
        if (sp > 2 && stepT < 0) {
            stepT = 1.45f;
            w.stepAt(a.x, a.z + 0.1f);
            snd.play(footstep(), 0.30f + 0.05f * Math.min(4, sp), a.x * 0.08f, 0.93f + 0.14f * (float) Math.random());
        }
        // Shoes grip or slide when the player stops short or turns back
        float turn = (a.vx - lastVx) / Math.max(dt, 0.005f);
        gripT -= dt;
        if (gripT < 0 && Math.abs(turn) > 26 && lastVx * turn < 0 && Math.abs(lastVx) > 2.5f && screechable()) {
            gripT = 1.6f;
            boolean clay = venue.surface == Surface.CLAY;
            snd.play(clay ? Sound.SLIDE : Sound.SQUEAK, clay ? 0.55f : 0.16f, a.x * 0.08f, 0.92f + 0.16f * (float) Math.random());
        }
        lastVx = a.vx;
        if (m.phase == Match.FINISHED && !done) {
            doneT += dt;
            if (doneT > (lesson != null ? 2.4f : 1.5f)) done = true;
        }
    }

    /** How much of its speed the game keeps while a lesson waits for a swipe. */
    private float hang(float dt) {
        Athlete a = m.p[0];
        float left = a.z - 1.7f - m.ball.z;
        if (lesson != null) return hangLesson(dt);
        boolean hold = gentle && !m.drill.serve && m.phase == Match.RALLY && m.receiver == 0 && !a.armed && m.bounces > 0 && left < 2.6f;
        float k = hold ? Math.max(0, left / 2.6f) : 1;
        waitT = k < 0.1f || gentle && m.serveWaiting(0) ? waitT + dt : 0;
        return k;
    }

    /** In a lesson time slows, or waits, when the ball is there to be hit; less so each time it goes well. */
    private float hangLesson(float dt) {
        Athlete a = m.p[0];
        boolean air = lesson.now() == Lesson.COME;
        float left = a.z - (air ? 1.1f : 1.7f) - m.ball.z, help = lesson.help();
        boolean hold = m.phase == Match.RALLY && m.receiver == 0 && !a.armed && (air || m.bounces > 0) && left < 3 && left > -3;
        float k = hold ? Math.max(1 - help, left / 3) : 1;
        for (Gesture q : g) if (hold && q.active && q.swipe) k = Math.min(k, 0.05f);
        if (help >= 1 && k < 0.03f) k = 0;
        boolean wait = hold && k < 0.35f || m.phase == Match.READY && lesson.kind == Lesson.COME;
        waitT = wait ? waitT + dt : 0;
        return k;
    }

    private final Ball idle = new Ball();
    private float lastVx, gripT;

    private boolean screechable() {
        return venue.surface != Surface.GRASS && venue.theme != 7;
    }

    private int footstep() {
        return venue.theme == 7 ? Sound.STEP_SNOW : venue.surface == Surface.CLAY ? Sound.STEP_CLAY : venue.surface == Surface.GRASS ? Sound.STEP_GRASS : Sound.STEP;
    }

    public void draw(float dt) {
        clock += dt;
        Athlete[] who = again.on ? again.p : m.p;
        Ball seen = again.on ? again.ball : m.ball;
        Athlete a = who[0], b = who[1];
        Camera c = w.cam;
        float k = 1 - (float) Math.exp(-dt * 3.0f);
        camX += (a.x * 0.55f - camX) * k;
        float wantZ = 24.6f - Math.max(0, 11.5f - a.z) * 0.25f + Math.max(0, a.z - 13.6f) * 0.6f;
        if (m.phase == Match.FINISHED) wantZ -= 2.2f;
        camZ += (wantZ - camZ) * k;
        c.x = camX;
        c.y = 9.0f;
        c.z = camZ;
        c.yaw = 0;
        c.pitch = -0.372f;
        c.tanV = Math.max(0.55f, 0.254f / c.aspect());
        if (intro > 0) {
            // From beside the court, low enough to see the place, up to the usual view.
            float q = Math.min(1, intro / INTRO), e = q * q * (3 - 2 * q);
            c.x += (-2.6f - c.x) * e;
            c.y += (2.7f - c.y) * e;
            c.z += (18.6f - c.z) * e;
            c.pitch += (-0.045f - c.pitch) * e;
            c.yaw = -0.10f * e;
        }

        float sim = again.on ? again.standing() ? 0 : dt * 0.5f : dt * PACES[save.at("pace", 1, 4)];
        boolean toss = m.phase == Match.TOSS;
        for (int i = 0; i < 2; i++) {
            Figure f = i == 0 ? w.near : w.far;
            Athlete o = who[1 - i];
            if (m.ballVisible) {
                f.lookX = seen.x; f.lookY = seen.y; f.lookZ = seen.z;
            } else {
                f.lookX = o.x; f.lookY = 1.5f; f.lookZ = o.z;
            }
            boolean between = m.phase == Match.OVER || m.phase == Match.FINISHED || m.phase == Match.READY && m.server() == i || intro > 0;
            between &= !again.on;
            f.calm = between && !m.serveWaiting(i) ? 1 : m.phase == Match.READY && m.server() == i ? 0.6f : 0;
            f.mood = !again.on && m.phase == Match.OVER && m.lastWinner >= 0 || m.phase == Match.FINISHED ? (m.lastWinner == i ? 1 : m.phase == Match.FINISHED ? 0 : -0.6f) : 0;
            f.pose(who[i], i == 0 ? 0 : (float) Math.PI, sim, clock);
        }

        w.begin();
        openCourt(dt);
        if (again.on) moment();
        int accent = 0xFFFDF2;
        if (m.mode == Match.DRILL) {
            Drill d = m.drill;
            float tx = d.targetX(m.drillBall);
            boolean flash = m.phase == Match.OVER && m.lastDrillGood;
            int tn = m.phase == Match.OVER ? m.drillBall - 1 : m.drillBall;
            tx = d.targetX(Math.max(0, tn));
            w.box(tx, d.tz, d.hw, d.hl, App.BALL, flash ? 0.62f : 0.26f + 0.06f * (float) Math.sin(clock * 2));
        }
        if (m.phase == Match.RALLY && m.receiver == 0) {
            if (save.get("marker", 1) == 1 && m.bounces == 0 && m.path.firstBounce >= 0) {
                float left = Math.max(0, m.timeToBounce());
                float near = 1 - Math.min(1, left), show = Math.min(1, near * 4 + 0.35f);
                int mark = m.weak ? 0xFFD05A : accent;
                // On a darker patch it shows on every floor, also gold on wood
                w.disc(m.path.landX, m.path.landZ, 0.62f, 0x0A0814, 0.42f * show);
                w.disc(m.path.landX, m.path.landZ, 0.42f, mark, (0.16f + 0.22f * near) * show * (m.weak ? 2 : 1));
                w.ring(m.path.landX, m.path.landZ, 0.40f, 0.085f, mark, Math.min(1, 0.6f + 0.6f * show));
                w.ring(m.path.landX, m.path.landZ, 0.36f + 0.85f * (1 - near), 0.05f, mark, 0.50f * near);
            }
            if (a.armed && save.get("aim", 1) == 1) {
                // The ring is as large as the ball may stray: a hard swipe at an ordinary ball is a gamble
                w.ring(a.shot.x, a.shot.z, 0.25f + 1.1f * m.spread(a.shot), 0.13f, m.weak ? GOLD : 0xFFE9A8, 0.8f);
                w.disc(a.shot.x, a.shot.z, 0.2f, 0xFFE9A8, 0.7f);
            }
        }
        if ((toss && m.server() == 0 || m.serveWaiting(0) && aimA > 0) && save.get("aim", 1) == 1) w.ring(shot.x, shot.z, 0.5f, 0.13f, App.BALL, 0.9f);
        if (markA > 0) w.ring(markX, markZ, 0.28f + 0.2f * (1 - markA), 0.07f, accent, markA * 0.6f);
        if (m.serveWaiting(0)) {
            // The circle fills and empties: a serve struck when it is full is the cleanest.
            float br = m.breath();
            boolean full = br > 0.86f;
            w.ring(a.x, a.z, 1.12f, 0.07f, full ? App.BALL : accent, full ? 1 : 0.7f);
            w.disc(a.x, a.z, 0.2f + 0.92f * br, full ? App.BALL : accent, full ? 0.55f : 0.34f);
            // Where a serve has to land
            if (m.mode != Match.DRILL) w.box(m.boxSign() * 2.06f, -3.2f, 2.0f, 3.14f, App.BALL, 0.06f + 0.10f * br);
        }
        w.trail = true;
        w.portrait = false;
        w.motion = save.get("motion", 1) == 1;
        boolean mine = m.serveWaiting(0);
        if (mine) {
            // The server bounces the ball while there is time: it is plain whose serve it is.
            float u = clock * 1.45f % 1;
            idle.set(m.ball);
            idle.x = a.x - 0.42f * a.hand; idle.z = a.z - 0.42f;
            // Down fast from the hand, up again into it
            float d = Math.abs(2 * u - 1);
            idle.y = 0.06f + 0.80f * (1 - (1 - d) * (1 - d));
            idle.vx = idle.vz = 0;
            idle.vy = 0;
        }
        w.trail = !mine;
        w.weak = again.on ? again.weak : m.weak && m.phase == Match.RALLY && m.mode != Match.DRILL && m.mode != Match.FREE_RALLY;
        w.draw(m.ballVisible ? seen : mine ? idle : null, toss || mine || again.on ? 0 : acc, dt);
    }

    private float openA, gapA;
    private boolean goldShown;

    /** The empty side of the far court brightens while it is the player's turn; their own side when they have left a gap. */
    private void openCourt(float dt) {
        boolean live = coach && !again.on && m.phase == Match.RALLY && m.mode != Match.DRILL && m.mode != Match.FREE_RALLY && (lesson == null || lesson.kind != Lesson.WHICH);
        float off = m.p[1].x, mine = m.p[0].x;
        boolean go = live && m.receiver == 0 && Math.abs(off) > 0.9f, gap = live && m.receiver == 1 && Math.abs(mine) > 1.7f;
        openA += ((go ? Math.min(1, (Math.abs(off) - 0.5f) / 1.8f) : 0) - openA) * Math.min(1, dt * 7);
        gapA += ((gap ? Math.min(1, (Math.abs(mine) - 1.2f) / 2.2f) : 0) - gapA) * Math.min(1, dt * 7);
        if (openA > 0.02f) side(off, -1, openA * 0.15f);
        if (gapA > 0.02f) side(mine, 1, gapA * 0.09f);
    }

    /** Paints the part of a court that a player standing at x leaves free. */
    private void side(float x, int half, float a) {
        float from = Math.max(0, 1.7f - Math.abs(x)), hw = (Court.HALF_WID - from) / 2, c = -Math.signum(x) * (from + hw);
        w.box(c, half * 5.94f, hw - 0.05f, 5.86f, App.BALL, a);
    }

    /** Points at what decided the point, while the picture stands still. */
    private void moment() {
        if (again.still <= 0) return;
        Stroke s = m.last;
        float a = again.still;
        boolean error = m.why >= Why.TROUBLE;
        if (error) w.ring(s.x, s.z, 1.15f, 0.12f, GOLD, 0.9f * a);
        else {
            w.ring(s.ox, s.oz, 1.0f, 0.10f, App.LINE, 0.9f * a);
            w.disc(s.landX, s.landZ, 0.35f, GOLD, 0.9f * a);
            for (int i = 1; i < 9; i++) {
                float q = i / 9f, len = (float) Math.hypot(s.landX - s.ox, s.landZ - s.oz);
                if (q * len > 1.1f) w.disc(s.ox + (s.landX - s.ox) * q, s.oz + (s.landZ - s.oz) * q, 0.12f, GOLD, 0.9f * a);
            }
        }
    }

    // ---- What happened -----------------------------------------------------------------------------------------

    private void say(String s, String t) {
        call = s;
        sub = t;
        callT = 0;
    }

    @Override
    public void onHit(int who, int stroke, float pace, float q) {
        Athlete a = m.p[who];
        int id = pace < 0.28f ? Sound.HIT_SOFT : pace > 0.68f || stroke >= Athlete.SMASH ? Sound.HIT_HARD : Sound.HIT;
        float back = Math.max(0, Math.min(1, (12 - a.z) / 24));
        snd.play(id, (0.95f - 0.42f * back) * (0.62f + 0.38f * pace), a.x * 0.12f, 0.97f + 0.05f * q, back);
        snd.play(Sound.SWING, (0.03f + 0.10f * pace) * (1 - 0.7f * back), a.x * 0.12f, 0.9f + 0.3f * pace, back);
        if (who == 0 && save.get("haptic", 1) == 1) app.os.tick(0.35f + 0.45f * pace);
        if (pace > 0.6f) w.hard(who);
        w.strikeAt(m.ball.x, m.ball.y, m.ball.z, pace);
        // The first gold balls of all are pointed out while they fly
        if (m.weak && who == 1 && m.mode == Match.PLAY && coach) {
            goldShown = save.get("goldtold", 0) < 3;
            if (goldShown) save.add("goldtold", 1);
        }
        if (m.weak && who == 1 && m.mode != Match.DRILL && m.mode != Match.FREE_RALLY) snd.play(Sound.READY, 0.55f, 0, 1.12f);
        if (who == 1) w.near.split(); else w.far.split();
    }

    @Override
    public void onBounce(float x, float z, float speed, boolean good) {
        Surface u = venue.surface;
        int id = u == Surface.CLAY ? Sound.BOUNCE_CLAY : u == Surface.WOOD ? Sound.BOUNCE_WOOD : u == Surface.GRASS ? Sound.BOUNCE_GRASS : u == Surface.CARPET ? Sound.BOUNCE_CARPET : Sound.BOUNCE;
        float d = (z + 14) / 28;
        w.bounceAt(x, z, m.ball.vx, m.ball.vz, Math.min(1, speed / 14));
        snd.play(id, (0.25f + 0.55f * Math.max(0, Math.min(1, d))) * Math.min(1, 0.35f + speed * 0.05f), x * 0.12f, 0.97f + 0.06f * (float) Math.random(), 1 - Math.max(0, Math.min(1, d)));
    }

    @Override
    public void onNet(boolean cord) {
        snd.play(cord ? Sound.CORD : Sound.NET, 0.7f, 0, 1);
    }

    @Override
    public void onServeReady(int who) {
        w.clearTrail();
        if (who == 0) {
            snd.play(Sound.READY, 0.8f, 0, 1);
            hintT = 0;
        } else if (save.get("wait", 0) == 1) {
            waiting = true;
            m.hold = true;
        }
    }

    @Override
    public void onPoint(int winner, int result) {
        if (m.mode == Match.DRILL) {
            outcome[Math.max(0, Math.min(15, m.drillBall - 1))] = m.lastDrillGood ? 1 : 2;
            if (m.lastDrillGood) snd.play(Sound.TARGET, 0.8f, 0, 1);
            return;
        }
        if (lesson != null) {
            if (lesson.good) snd.play(Sound.TARGET, 0.8f, 0, 1);
            return;
        }
        if (m.mode == Match.PLAY && winner >= 0) {
            tally[winner][m.why]++;
            if (coach) {
                because = result == Match.R_ACE ? "" : Words.point(m.why, winner);
                becauseT = 0;
                // New reasons are worth a second look; so is one that keeps costing points
                String key = "look" + winner + "_" + m.why;
                boolean plain = m.why == Why.ACE || m.why == Why.DOUBLE || m.why == Why.SLIP || m.why == Why.REACH;
                if (!plain && looks < 2 && m.score.winner < 0 && (save.get(key, 0) < 2 || winner == 1 && tally[1][m.why] == 3)) {
                    save.add(key, 1);
                    due = m.why;
                    dueT = 0.9f;
                }
            }
        }
        int n = m.rallyHits + 1;
        String rally = n >= 6 ? n + " shots" : "";
        switch (result) {
            case Match.R_ACE: say("Ace", winner == 0 ? "" : rival == null ? "" : rival.name); break;
            case Match.R_OUT: say("Out", rally); break;
            case Match.R_NET: say("Net", rally); break;
            case Match.R_DOUBLE: say("Double fault", ""); break;
            case Match.R_FAULT: say("Second serve", ""); break;
            case Match.R_LET: say("Let", "Play it again"); break;
            default: say(winner == 0 ? "Well played" : rally, winner == 0 ? rally : "");
        }
        if (m.mode == Match.FREE_RALLY) {
            say(m.rallyHits + (m.rallyHits == 1 ? " shot" : " shots"), "Whenever you like");
            return;
        }
        if (m.score.winner >= 0) {
            say(winner == 0 ? "Your match" : rival.name + "\u2019s match", winner == 0 ? "Beautifully done" : "Well fought");
            return;
        }
        if (winner == 0) snd.play(Sound.POINT, n >= 8 || result == Match.R_ACE ? 0.75f : 0.45f, 0, 1);
        else if (winner == 1) snd.play(Sound.REST, 0.5f, 0, 1);
        if (m.score.gameJustWon) say(winner == 0 ? "Game to you" : "Game to " + rival.name, m.score.games[0] + " \u2013 " + m.score.games[1]);
    }

    // ---- Overlay -----------------------------------------------------------------------------------------------

    public void hud(Ui ui, float top) {
        float cx = 200, y = top + 12;
        int ink = App.LINE, g = App.ground(venue);
        if (intro > 0) {
            card(ui);
            return;
        }
        if (m.mode == Match.PLAY) {
            for (int i = 0; i < 2; i++) {
                String t = m.score.pointText(i);
                if (!t.equals(shown[i])) {
                    popped[i] = shown[i].isEmpty() ? 9 : 0;
                    shown[i] = t;
                }
            }
            boolean mine = m.server() == 0;
            Score s = m.score;
            float sy = y + 20;
            shade(ui, y);
            ui.lit = true;
            ui.text(s.pointText(0), cx - 14, sy, 1.2f * pop(0), 1, popped[0] < 0.5f ? App.BALL : ink, 1, true);
            ui.rect(cx - 6, sy - 1.2f, 12, 2.4f, 0, ink, 0.9f);
            ui.text(s.pointText(1), cx + 14, sy, 1.2f * pop(1), 0, popped[1] < 0.5f ? App.BALL : ink, 1, true);
            ui.lit = false;
            ui.text("You", 50, sy - 4, 18, 0, ink, 1, false);
            ui.text(rival.name, 340, sy - 4, 18, 1, ink, 1, false);
            energy(ui, 50, sy + 14, 62, 0, m.p[0].energy);
            energy(ui, 340 - 62, sy + 14, 62, 1, m.p[1].energy);
            // A ball beside whoever serves
            ui.lit = true;
            ui.circle(mine ? 50 + ui.width("You", 18, false) + 11 : 340 - ui.width(rival.name, 18, false) - 11, sy - 4, 4, App.BALL, 1);
            ui.lit = false;
            if (!s.tiebreakOnly) ui.text("Games " + s.games[0] + " \u2013 " + s.games[1], cx, y + 48, 14, 0.5f, ink, 1, false);
        } else if (lesson != null) {
            lessonHud(ui, y, g);
        } else {
            shade(ui, y);
            if (m.mode == Match.FREE_RALLY) {
                ui.text("Rally  " + (m.phase == Match.RALLY ? m.rallyHits : 0), cx, y + 18, 21, 0.5f, ink, 1, true);
                ui.text("Longest today " + m.longestRally, cx, y + 37, 13, 0.5f, ink, 0.95f, false);
            } else {
                // One box for each ball, painted in when it lands on target
                int n = m.drill.balls;
                float bw = 22, gap = 5, x0 = cx - (n * (bw + gap) - gap) / 2, by = gentle ? y + 14 : y + 27;
                if (!gentle) ui.text(title, cx, y + 14, 17, 0.5f, ink, 1, true);
                for (int i = 0; i < n; i++) {
                    float x = x0 + i * (bw + gap);
                    boolean now = i == m.drillBall && m.phase != Match.FINISHED;
                    if (outcome[i] == 1) App.block(ui, x, by, bw, gentle ? 20 : 13, App.BALL, 1);
                    else {
                        App.box(ui, x, by, bw, gentle ? 20 : 13, now ? 2.4f : 1.2f, App.LINE, now ? 1 : 0.55f);
                        if (outcome[i] == 2) ui.line(x + 5, by + (gentle ? 10 : 6.5f), x + bw - 5, by + (gentle ? 10 : 6.5f), 1.6f, ink, 0.55f);
                    }
                }
                if (!gentle && m.drillBall < 1) pill(ui, m.drill.hint, ui.h * 0.80f, 0.95f, g);
            }
        }
        glow(ui);
        flight(ui);
        if (again.on) {
            stripes(ui, g);
            if (again.still > 0) says(ui, because, ui.h * 0.80f, again.still);
        } else if (coach && becauseT < 1.9f && !because.isEmpty() && m.phase >= Match.OVER) {
            says(ui, because, ui.h * 0.62f, Math.min(1, becauseT * 5) * Math.min(1, (1.9f - becauseT) * 4));
        }
        if (!again.on && callT < 1.5f && !call.isEmpty()) {
            float al = Math.min(1, callT * 6) * Math.min(1, (1.5f - callT) * 3);
            // Low on the near court, where nobody plays once the point is over
            float yy = ui.h * 0.80f - 6 * (1 - Math.min(1, callT * 5));
            ui.soft(40, yy - 14, 320, 40, 20, 0x0A1020, al * 0.34f, 40);
            ui.lit = true;
            ui.text(call, cx, yy, 46, 0.5f, App.LINE, al, true);
            ui.lit = false;
            if (!sub.isEmpty() && !(coach && m.mode == Match.PLAY && !m.score.gameJustWon && m.lastWinner >= 0)) {
                ui.text(sub, cx, yy + 38, 20, 0.5f, App.LINE, al, false);
            }
        }
        if (coach && m.mode == Match.PLAY && m.weak && m.receiver == 0 && m.phase == Match.RALLY && goldShown) says(ui, "Gold ball! Swipe fast", ui.h * 0.80f, 1);
        if (waiting) pill(ui, "Tap when you are ready", ui.h * 0.80f, 0.95f, g);
        if (swipeFade > 0) {
            float s = ui.scale();
            ui.line(sx[0] / s, sy[0] / s, sx[1] / s, sy[1] / s, 5, App.LINE, 0.34f * swipeFade);
            ui.circle(sx[1] / s, sy[1] / s, 6, 0xFFFFFF, 0.4f * swipeFade);
        }
    }

    /** The path of the asked-for shot as a string of small balls, from the racket to where it will land. */
    private void flight(Ui ui) {
        float a = aimA, head = 1;
        float tx = shot.x, tz = shot.z, pace = shot.pace, curl = shot.curl;
        if (a <= 0 && waitT > 1.1f) {
            // Nobody has swiped for a while: the ball shows where it would like to go.
            boolean sv = m.serveWaiting(0);
            if (lesson != null) {
                if (!lesson.shows() || m.phase != Match.RALLY) return;
                lesson.show(hint, m);
                tx = hint.x; tz = hint.z; pace = hint.pace;
                finger(ui, hint);
            } else {
                tx = m.drill.targetX(m.drillBall); tz = m.drill.tz; pace = sv ? 0.6f : 0.35f;
            }
            curl = 0;
            float u = (waitT - 1.1f) % 1.9f / 1.9f;
            head = Math.min(1, u * 1.8f);
            a = Math.min(1, (1 - u) * 3);
            aimServe = sv;
        }
        if (a <= 0 || save.get("aim", 1) == 0) return;
        Athlete p = m.p[0];
        boolean hung = m.phase == Match.RALLY && m.ballVisible;
        float x0 = aimServe ? p.x + 0.2f : hung && m.receiver == 0 && m.bounces > 0 ? m.ball.x : p.x, z0 = aimServe ? p.z - 0.5f : p.z - 0.6f, y0 = aimServe ? 2.7f : 1;
        float dx = tx - x0, dz = tz - z0, far = (float) Math.sqrt(dx * dx + dz * dz), up = aimServe ? 0.15f : far * (0.07f + 0.20f * (1 - pace) * (1 - pace));
        // High enough to pass the net where it crosses
        float n0 = z0 / (z0 - tz), need = 1.25f - (y0 * (1 - n0));
        up = Math.max(up, need / Math.max(0.2f, 4 * n0 * (1 - n0)));
        float s = ui.scale();
        int n = 18;
        for (int i = hung && waitT > 0 ? 0 : 2; i <= n; i++) {
            float q = i / (float) n;
            if (q > head) break;
            float bow = curl * 4 * q * (1 - q) * far * 0.06f;
            float[] o = w.cam.project(x0 + dx * q - bow, y0 * (1 - q) + up * 4 * q * (1 - q), z0 + dz * q);
            if (o[2] <= 0) continue;
            float r = Math.max(2f, 50 / o[2]);
            ui.circle(o[0] / s, o[1] / s, r, App.BALL, a * (0.95f - 0.35f * q));
        }
    }

    private final Shot hint = new Shot();

    /** A fingertip that draws the swipe: how long it is and how fast tells as much as where it goes. */
    private void finger(Ui ui, Shot h) {
        Athlete p = m.p[0];
        float depth = Math.abs(h.z), len = Math.max(44, 36 + 135 * (depth - 2.6f) / 8), tan = (h.x - p.x) / (9.5f * (0.55f + 0.45f * (depth + 11) / 21.5f));
        // As long on the screen as this player's setting for swipes asks for
        len *= app.unit / ui.scale() / STRENGTH[save.at("swipe", 1, 3)];
        float a = (float) Math.atan(tan), secs = h.pace > 0.5f ? 0.07f : h.pace < 0.2f ? 0.8f : 0.17f;
        float u = (waitT - 1.1f) % 1.9f, k = Math.max(0, Math.min(1, (u - 0.25f) / secs)), al = Math.min(1, u * 6) * Math.min(1, (1.9f - u) * 3);
        float x0 = 200 - (float) Math.sin(a) * len / 2, y0 = ui.h * 0.86f, x1 = x0 + (float) Math.sin(a) * len * k, y1 = y0 - (float) Math.cos(a) * len * k;
        for (int i = 0; i < 8; i++) {
            float q = i / 8f;
            ui.line(x0 + (x1 - x0) * q, y0 + (y1 - y0) * q, x0 + (x1 - x0) * (q + 0.125f), y0 + (y1 - y0) * (q + 0.125f), 4 + 9 * q, App.LINE, al * (0.25f + 0.6f * q));
        }
        fingertip(ui, x1, y1, al);
    }

    private void fingertip(Ui ui, float x, float y, float a) {
        ui.circle(x + 1.5f, y + 2.5f, 17, 0x0A1020, 0.30f * a);
        ui.circle(x, y, 16, App.LINE, a);
        ui.ring(x, y, 11, 2.2f, App.BALL, a);
    }

    /** A light around the ball while it is weak, whoever is to hit it. */
    private void glow(Ui ui) {
        boolean weak = again.on ? again.weak : m.weak && m.phase == Match.RALLY;
        if (!weak || !m.ballVisible || m.mode == Match.DRILL || m.mode == Match.FREE_RALLY) return;
        Ball b = again.on ? again.ball : m.ball;
        float s = ui.scale();
        float[] o = w.cam.project(b.x, b.y, b.z);
        if (o[2] <= 0) return;
        float r = Math.max(8, 190 / o[2]);
        // Rings of light run outwards from it
        for (int i = 0; i < 2; i++) {
            float u = (clock * 1.5f + i * 0.5f) % 1;
            ui.ring(o[0] / s, o[1] / s, r * (0.9f + 1.1f * u), 2.2f, 0xFFCB45, 0.95f * (1 - u));
        }
    }

    /** Marks a look back: two bands, so that it cannot be taken for play. */
    private void stripes(Ui ui, int g) {
        ui.rect(0, ui.h - 74, 400, 74, 0, g, 0.94f);
        App.block(ui, 0, ui.h - 74, 400, 4, App.LINE, 1);
        ui.text("Look again, slowly. Tap to go on.", 200, ui.h - 40, 17, 0.5f, App.LINE, 1, false);
    }

    /** The coach's words: plain dark print on a pale card, beside a small portrait. */
    void says(Ui ui, String t, float y, float a) {
        float size = 22, most = 286;
        while (ui.width(t, size, false) > most && size > 17) size -= 0.5f;
        float tw = ui.width(t, size, false), h = 54, wide = 54 + 14 + tw + 16, x = 200 - wide / 2;
        ui.rect(x + 2, y - h / 2 + 3, wide, h, 0, 0x0A1020, 0.25f * a);
        ui.rect(x, y - h / 2, wide, h, 0, App.PAPER, a);
        app.coachFace(ui, x + 4, y - h / 2 + 4, 46, a);
        ui.text(t, x + 68, y, size, 0, App.INK, a, false);
    }

    private void lessonHud(Ui ui, float y, int g) {
        shade(ui, y);
        ui.text(title, 200, y + 14, 17, 0.5f, App.LINE, 1, false);
        float bw = 30, gap = 6, x0 = 200 - (lesson.need * (bw + gap) - gap) / 2;
        for (int i = 0; i < lesson.need; i++) {
            float x = x0 + i * (bw + gap);
            if (i < lesson.got) App.block(ui, x, y + 26, bw, 13, App.BALL, 1);
            else App.box(ui, x, y + 26, bw, 13, i == lesson.got ? 2.4f : 1.2f, App.LINE, i == lesson.got ? 1 : 0.55f);
        }
        String t = lesson.toldT > 0 ? lesson.told : lesson.done() ? lesson.got >= lesson.need ? "You have got it!" : "We can go on with this later" : lesson.touched ? lesson.told : lesson.ask();
        says(ui, t, y + 92, 1);
        if (lesson.kind == Lesson.COME && !lesson.came && m.phase == Match.READY && waitT > 0.6f) {
            float[] o = w.cam.project(0, 0, 4.2f);
            float s = ui.scale(), u = waitT % 1.4f / 1.4f;
            ui.ring(o[0] / s, o[1] / s, 12 + 26 * u, 3, App.BALL, 1 - u);
            fingertip(ui, o[0] / s, o[1] / s + 14 * (1 - Math.min(1, u * 4)), 1);
        }
    }

    /** The size of a score, larger for a moment after it changes. */
    private float pop(int i) {
        float t = popped[i] / 0.35f;
        return t >= 1 ? 30 : 30 + 7 * (1 - t) * (1 - t);
    }

    /** Who is playing, where and for how long. */
    private void card(Ui ui) {
        float in = Math.min(1, (INTRO - intro) * 3), out = Math.min(1, intro * 3), a = Math.min(in, out);
        float y = ui.h * 0.60f + 14 * (1 - in);
        int g = App.ground(venue);
        ui.rect(0, y, 400, 164, 0, g, 0.94f * a);
        App.block(ui, 0, y, 400, 5, App.LINE, a);
        App.block(ui, 0, y + 159, 400, 5, App.LINE, a);
        app.you(ui, 27, y + 28, 72, a);
        if (coach) app.coachFace(ui, -99, 0, 1, 0); // taken now, so that it is ready when the coach speaks
        app.face(ui, 301, y + 28, 72, rivalId(), a);
        App.shine(ui, "You", 118, y + 46, 30, 0, App.LINE, a);
        App.shine(ui, rival.name, 282, y + 84, 30, 1, App.LINE, a);
        App.block(ui, 118, y + 64, 164, 2, App.LINE, a);
        Score s = m.score;
        ui.text(venue.name + ", " + (s.tiebreakOnly ? "first to " + s.target : "first to " + s.target + " games"), 200, y + 130, 15, 0.5f, App.LINE, a, true);
    }

    int rivalId() {
        for (int i = 0; i < Data.ALL.length; i++) if (Data.ALL[i] == rival) return i;
        return 0;
    }

    /** The evening gets a little darker behind the words at the top. */
    private static void shade(Ui ui, float y) {
        ui.soft(-40, -80, 480, y + 118, 0, 0x0A1020, 0.42f, 44);
    }

    static void pill(Ui ui, String s, float y, float a, int g) {
        float w = Math.min(352, ui.width(s, 16, true)), lines = ui.width(s, 16, true) > 352 ? 2 : 1, h = 22 + lines * 22;
        ui.rect(200 - w / 2 - 16, y - h / 2, w + 32, h, 0, g, 0.88f * a);
        App.block(ui, 200 - w / 2 - 16, y + h / 2 - 3, w + 32, 3, App.LINE, a);
        ui.wrap(s, 200, y - (lines - 1) * 11 - 1, 16, 0.5f, 352, App.LINE, a, true);
    }

    private void energy(Ui ui, float x, float y, float w, float align, float e) {
        ui.rect(x, y - 2, w, 4, 2, App.LINE, 0.34f);
        float f = Math.max(9, w * e);
        ui.rect(align == 0 ? x : x + w - f, y - 2, f, 4, 2, e > 0.35f ? App.LINE : 0xFFA552, 1);
    }

    public void cancelTouches() {
        for (Gesture q : g) q.active = false;
    }
}
