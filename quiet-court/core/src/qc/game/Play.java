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
        readSettings();
        w.setVenue(venue);
        app.showFigures(save.look(), save.hand(), rival == null ? app.partnerLook() : rival.look, other.hand);
        snd.place = venue.ambience;
        intro = mode == Match.PLAY ? INTRO : 0;
        Data.Ball b = Data.BALLS[save.pick("ball", Data.BALLS)];
        w.feltA = b.a;
        w.feltB = b.b;
        w.seam = b.seam;
    }

    public void readSettings() {
        m.footwork = save.at("footwork", 1, 3);
    }

    // ---- Touch -------------------------------------------------------------------------------------------------

    public void touch(int type, int id, float x, float y, double t) {
        if (intro > 0) {
            // Any touch ends the introduction early.
            if (type == App.DOWN) intro = Math.min(intro, 0.45f);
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
            if (!ended) return;
            q.toServe(shot, m.p[0].x, m.boxSign(), k, safe);
            m.serve(shot);
            return;
        }
        q.toShot(shot, m.p[0].x, k, safe);
        m.arm(shot);
    }

    // ---- Frame -------------------------------------------------------------------------------------------------

    public void update(float dt, double now) {
        for (Gesture q : g) {
            // A finger resting in one place moves the player without waiting for it to lift.
            if (q.active && !q.moved && !q.swipe && now - q.startT > 0.05 && q.length() < 7) {
                q.moved = true;
                tap(q.startX, q.startY);
            }
        }
        for (int i = 0; i < 2; i++) popped[i] += dt;
        if (intro > 0) {
            intro -= dt;
            return;
        }
        float pace = PACES[save.at("pace", 1, 4)];
        acc += dt * pace;
        int guard = 0;
        while (acc >= Ball.DT && guard++ < 24) {
            acc -= Ball.DT;
            m.step();
        }
        if (guard >= 24) acc = 0;
        callT += dt;
        hintT += dt;
        markA = Math.max(0, markA - dt * 1.6f);
        swipeFade = Math.max(0, swipeFade - dt * 3.2f);
        Athlete a = m.p[0];
        float sp = (float) Math.sqrt(a.vx * a.vx + a.vz * a.vz);
        stepT -= dt * sp;
        if (sp > 2 && stepT < 0) {
            stepT = 1.45f;
            w.stepAt(a.x, a.z + 0.1f);
            snd.play(Sound.STEP, 0.5f, a.x * 0.08f, 0.9f + 0.2f * (float) Math.random());
        }
        if (m.phase == Match.FINISHED && !done) {
            doneT += dt;
            if (doneT > 1.5f) done = true;
        }
    }

    public void draw(float dt) {
        clock += dt;
        Athlete a = m.p[0], b = m.p[1];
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

        float sim = dt * PACES[save.at("pace", 1, 4)];
        boolean toss = m.phase == Match.TOSS;
        for (int i = 0; i < 2; i++) {
            Figure f = i == 0 ? w.near : w.far;
            Athlete o = m.p[1 - i];
            if (m.ballVisible) {
                f.lookX = m.ball.x; f.lookY = m.ball.y; f.lookZ = m.ball.z;
            } else {
                f.lookX = o.x; f.lookY = 1.5f; f.lookZ = o.z;
            }
            boolean between = m.phase == Match.OVER || m.phase == Match.FINISHED || m.phase == Match.READY && m.server() == i || intro > 0;
            f.calm = between && !m.serveWaiting(i) ? 1 : m.phase == Match.READY && m.server() == i ? 0.6f : 0;
            f.mood = m.phase == Match.OVER && m.lastWinner >= 0 || m.phase == Match.FINISHED ? (m.lastWinner == i ? 1 : m.phase == Match.FINISHED ? 0 : -0.6f) : 0;
            f.pose(m.p[i], i == 0 ? 0 : (float) Math.PI, sim, clock);
        }

        w.begin();
        int accent = 0xFFFDF2;
        if (m.mode == Match.DRILL) {
            Drill d = m.drill;
            float tx = d.targetX(m.drillBall);
            boolean flash = m.phase == Match.OVER && m.lastDrillGood;
            int tn = m.phase == Match.OVER ? m.drillBall - 1 : m.drillBall;
            tx = d.targetX(Math.max(0, tn));
            w.box(tx, d.tz, d.hw, d.hl, flash ? 0xFFF0B0 : 0xFFFFFF, flash ? 0.42f : 0.20f + 0.03f * (float) Math.sin(clock * 2));
        }
        if (m.phase == Match.RALLY && m.receiver == 0) {
            if (save.get("marker", 1) == 1 && m.bounces == 0 && m.path.firstBounce >= 0) {
                float left = Math.max(0, m.timeToBounce());
                float near = 1 - Math.min(1, left), show = Math.min(1, near * 4 + 0.35f);
                w.disc(m.path.landX, m.path.landZ, 0.42f, accent, (0.16f + 0.22f * near) * show);
                w.ring(m.path.landX, m.path.landZ, 0.36f, 0.055f, accent, 0.75f * show);
                w.ring(m.path.landX, m.path.landZ, 0.36f + 0.85f * (1 - near), 0.05f, accent, 0.50f * near);
            }
            if (a.armed && save.get("aim", 1) == 1) {
                w.ring(a.shot.x, a.shot.z, 0.55f, 0.13f, 0xFFE9A8, 0.8f);
                w.disc(a.shot.x, a.shot.z, 0.2f, 0xFFE9A8, 0.7f);
            }
        }
        if (toss && m.server() == 0 && save.get("aim", 1) == 1) w.ring(shot.x, shot.z, 0.5f, 0.13f, 0xFFE9A8, 0.8f);
        if (markA > 0) w.ring(markX, markZ, 0.28f + 0.2f * (1 - markA), 0.07f, accent, markA * 0.6f);
        if (m.serveWaiting(0)) {
            // The breathing ring: swipe as it opens fully.
            float br = m.breath();
            w.ring(a.x, a.z, 1.12f, 0.07f, accent, 0.65f);
            w.ring(a.x, a.z, 0.35f + 0.77f * br, 0.12f, br > 0.86f ? 0xFFE9A8 : accent, 0.35f + 0.5f * br);
        }
        w.trail = true;
        w.portrait = false;
        w.motion = save.get("motion", 1) == 1;
        w.draw(m.ballVisible ? m.ball : null, toss ? 0 : acc, dt);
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
        float far = who == 0 ? 1 : 0.55f;
        snd.play(id, far * (0.55f + 0.35f * pace), a.x * 0.12f, (0.95f + 0.08f * q) * (who == 0 ? 1 : 0.96f));
        if (who == 0 && save.get("haptic", 1) == 1) app.os.tick(0.35f + 0.45f * pace);
        w.strikeAt(m.ball.x, m.ball.y, m.ball.z, pace);
        if (who == 1) w.near.split(); else w.far.split();
    }

    @Override
    public void onBounce(float x, float z, float speed, boolean good) {
        int id = venue.surface == Surface.CLAY ? Sound.BOUNCE_CLAY : venue.surface == Surface.WOOD ? Sound.BOUNCE_WOOD : Sound.BOUNCE;
        float d = (z + 14) / 28;
        w.bounceAt(x, z, m.ball.vx, m.ball.vz, Math.min(1, speed / 14));
        snd.play(id, (0.25f + 0.55f * Math.max(0, Math.min(1, d))) * Math.min(1, 0.35f + speed * 0.05f), x * 0.12f, 1);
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
            if (m.lastDrillGood) snd.play(Sound.TARGET, 0.8f, 0, 1);
            return;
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
        if (winner == 0) snd.play(Sound.POINT, 0.7f, 0, 1);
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
            board(ui, 56, y, 288, g);
            boolean mine = m.server() == 0;
            ui.text("You", 68, y + 19, 16, 0, ink, 1, true);
            String on = rival.name;
            ui.text(on, 332, y + 19, 16, 1, ink, 1, true);
            energy(ui, 68, y + 35, 70, 0, m.p[0].energy);
            energy(ui, 332 - 70, y + 35, 70, 1, m.p[1].energy);
            float sw = ui.width("You", 16, true), ow = ui.width(on, 16, true);
            if (mine) ui.circle(68 + sw + 10, y + 19, 4, App.BALL, 1);
            else ui.circle(332 - ow - 10, y + 19, 4, App.BALL, 1);
            Score s = m.score;
            float sy = y + (s.tiebreakOnly ? 25 : 19);
            ui.text(s.pointText(0), cx - 12, sy, pop(0), 1, popped[0] < 0.5f ? App.BALL : ink, 1, true);
            ui.rect(cx - 5, sy - 1, 10, 3, 0, ink, 0.8f);
            ui.text(s.pointText(1), cx + 12, sy, pop(1), 0, popped[1] < 0.5f ? App.BALL : ink, 1, true);
            if (!s.tiebreakOnly) ui.text("Games " + s.games[0] + " \u2013 " + s.games[1], cx, y + 39, 12, 0.5f, ink, 0.95f, true);
        } else {
            String t = m.mode == Match.FREE_RALLY ? "Rally  " + (m.phase == Match.RALLY ? m.rallyHits : 0) : title;
            String t2 = m.mode == Match.FREE_RALLY ? "Longest today " + m.longestRally : m.drillHits + " on target, ball " + Math.min(m.drill.balls, m.drillBall + 1) + " of " + m.drill.balls;
            board(ui, 56, y, 288, g);
            ui.text(t, cx, y + 18, 21, 0.5f, ink, 1, true);
            ui.text(t2, cx, y + 37, 13, 0.5f, ink, 0.95f, false);
            if (m.mode == Match.DRILL && m.drillBall < 2) pill(ui, m.drill.hint, ui.h * 0.80f, 0.95f, g);
        }
        if (callT < 1.5f && !call.isEmpty()) {
            float al = Math.min(1, callT * 6) * Math.min(1, (1.5f - callT) * 3);
            float yy = ui.h * 0.455f - 6 * (1 - Math.min(1, callT * 5));
            ui.text(call, cx + 1.5f, yy + 2, 48, 0.5f, 0x10202A, al * 0.45f, true);
            ui.text(call, cx, yy, 48, 0.5f, App.LINE, al, true);
            if (!sub.isEmpty()) {
                ui.text(sub, cx + 0.5f, yy + 35, 19, 0.5f, 0x10202A, al * 0.45f, true);
                ui.text(sub, cx, yy + 34, 19, 0.5f, App.LINE, al, true);
            }
        }
        if (waiting) pill(ui, "Tap when you are ready", ui.h * 0.80f, 0.95f, g);
        else if (m.serveWaiting(0) && m.mode != Match.DRILL && (save.get("matches", 0) < 3 || hintT > 6)) {
            pill(ui, "Swipe up as the ring opens fully", ui.h * 0.80f, Math.min(1, hintT * 2) * 0.95f, g);
        }
        if (swipeFade > 0) {
            float s = ui.scale();
            ui.line(sx[0] / s, sy[0] / s, sx[1] / s, sy[1] / s, 7, 0xFFFFFF, 0.28f * swipeFade);
            ui.circle(sx[1] / s, sy[1] / s, 6, 0xFFFFFF, 0.4f * swipeFade);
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
        app.face(ui, 301, y + 28, 72, rivalId(), a);
        App.stencil(ui, "You", 118, y + 46, 30, 0, App.LINE, a);
        App.stencil(ui, rival.name, 282, y + 84, 30, 1, App.LINE, a);
        App.block(ui, 118, y + 64, 164, 2, App.LINE, a);
        Score s = m.score;
        ui.text(venue.name + ", " + (s.tiebreakOnly ? "first to " + s.target : "first to " + s.target + " games"), 200, y + 130, 15, 0.5f, App.LINE, a, true);
    }

    int rivalId() {
        for (int i = 0; i < Data.ALL.length; i++) if (Data.ALL[i] == rival) return i;
        return 0;
    }

    /** The score board: a strip of the court with a line under it. */
    private void board(Ui ui, float x, float y, float w, int g) {
        ui.surface(x, y, w, 50, g, 0);
        App.block(ui, x, y + 47, w, 3, App.LINE, 1);
    }

    static void pill(Ui ui, String s, float y, float a, int g) {
        float w = Math.min(352, ui.width(s, 16, true)), lines = ui.width(s, 16, true) > 352 ? 2 : 1, h = 22 + lines * 22;
        ui.rect(200 - w / 2 - 16, y - h / 2, w + 32, h, 0, g, 0.88f * a);
        App.block(ui, 200 - w / 2 - 16, y + h / 2 - 3, w + 32, 3, App.LINE, a);
        ui.wrap(s, 200, y - (lines - 1) * 11 - 1, 16, 0.5f, 352, App.LINE, a, true);
    }

    private void energy(Ui ui, float x, float y, float w, float align, float e) {
        ui.rect(x, y - 0.6f, w, 1.2f, 0, App.LINE, 0.45f);
        float f = Math.max(4, w * e);
        ui.rect(align == 0 ? x : x + w - f, y - 2.5f, f, 5, 0, e > 0.35f ? App.LINE : 0xF0A060, 1);
    }

    public void cancelTouches() {
        for (Gesture q : g) q.active = false;
    }
}
