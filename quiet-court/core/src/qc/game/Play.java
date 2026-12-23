package qc.game;

import qc.audio.Sound;
import qc.gfx.*;
import qc.sim.*;

/** One match, rally or drill on screen: turns touches into shots, runs the simulation and draws it. */
public final class Play implements Match.Listener {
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
    private float camX, camZ = 21.4f;
    private String call = "", sub = "";
    private float callT = 9;
    private boolean waiting; // the opponent is waiting for a tap before serving
    private float hintT;
    private float stepT;
    private float markX, markZ, markA;
    public boolean done;
    private float doneT;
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
        Stats os = rival == null ? new Stats(.7f, 1, .5f, .7f, .7f, .6f) : rival.stats.plus(shift);
        Athlete other = new Athlete(-1, rival == null ? 1 : rival.hand, os);
        m = new Match(mode, venue.surface, me, other, score, drill, seed);
        m.style[1] = rival == null ? Style.PARTNER : rival.style;
        m.listener = this;
        readSettings();
        w.setVenue(venue);
        app.showFigures(save.look(), save.hand(), rival == null ? app.partnerLook() : rival.look, other.hand);
        snd.place = venue.ambience;
    }

    public void readSettings() {
        m.footwork = save.at("footwork", 1, 3);
    }

    // ---- Touch -------------------------------------------------------------------------------------------------

    public void touch(int type, int id, float x, float y, double t) {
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
            snd.play(Sound.STEP, 0.5f, a.x * 0.08f, 0.9f + 0.2f * (float) Math.random());
        }
        if (m.phase == Match.FINISHED && !done) {
            doneT += dt;
            if (doneT > 0.4f) done = true;
        }
    }

    public void draw(float dt) {
        clock += dt;
        Athlete a = m.p[0], b = m.p[1];
        Camera c = w.cam;
        float k = 1 - (float) Math.exp(-dt * 3.0f);
        camX += (a.x * 0.52f - camX) * k;
        float wantZ = 21.4f - Math.max(0, 11.5f - a.z) * 0.22f;
        camZ += (wantZ - camZ) * k;
        c.x = camX;
        c.y = 8.3f;
        c.z = camZ;
        c.yaw = 0;
        c.pitch = -0.415f;
        c.tanV = Math.max(0.52f, 0.305f / c.aspect());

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
                float r = 0.34f + 0.9f * Math.min(1, left);
                w.ring(m.path.landX, m.path.landZ, r, 0.10f, accent, 0.55f * (1 - 0.5f * Math.min(1, left)));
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
        w.clearTrail();
    }

    @Override
    public void onBounce(float x, float z, float speed, boolean good) {
        int id = venue.surface == Surface.CLAY ? Sound.BOUNCE_CLAY : venue.surface == Surface.WOOD ? Sound.BOUNCE_WOOD : Sound.BOUNCE;
        float d = (z + 14) / 28;
        snd.play(id, (0.25f + 0.55f * Math.max(0, Math.min(1, d))) * Math.min(1, 0.35f + speed * 0.05f), x * 0.12f, 1);
    }

    @Override
    public void onNet(boolean cord) {
        snd.play(cord ? Sound.CORD : Sound.NET, 0.7f, 0, 1);
    }

    @Override
    public void onServeReady(int who) {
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
        if (m.score.winner >= 0) return;
        if (winner == 0) snd.play(Sound.POINT, 0.7f, 0, 1);
        else if (winner == 1) snd.play(Sound.REST, 0.5f, 0, 1);
        if (m.score.gameJustWon) say(winner == 0 ? "Game to you" : "Game to " + rival.name, m.score.games[0] + " \u2013 " + m.score.games[1]);
    }

    // ---- Overlay -----------------------------------------------------------------------------------------------

    public void hud(Ui ui, float top) {
        float cx = 200, y = top + 12;
        int ink = App.INK;
        if (m.mode == Match.PLAY) {
            ui.shadow(62, y, 276, 50, 25, 0.22f);
            ui.rect(62, y, 276, 50, 25, App.PAPER, 0.95f);
            boolean mine = m.server() == 0;
            ui.text("You", 86, y + 18, 15, 0, ink, 1, true);
            String on = rival.name;
            ui.text(on, 314, y + 18, 15, 1, ink, 1, true);
            energy(ui, 86, y + 34, 62, 0, m.p[0].energy);
            energy(ui, 314 - 62, y + 34, 62, 1, m.p[1].energy);
            float sw = ui.width("You", 15, true), ow = ui.width(on, 15, true);
            if (mine) ui.circle(86 + sw + 9, y + 18, 3.6f, 0xC9CF3E, 1);
            else ui.circle(314 - ow - 9, y + 18, 3.6f, 0xC9CF3E, 1);
            Score s = m.score;
            ui.text(s.pointText(0), cx - 12, y + (s.tiebreakOnly ? 26 : 20), 25, 1, ink, 1, true);
            ui.text("\u2013", cx, y + (s.tiebreakOnly ? 26 : 20), 18, 0.5f, ink, 0.5f, false);
            ui.text(s.pointText(1), cx + 12, y + (s.tiebreakOnly ? 26 : 20), 25, 0, ink, 1, true);
            if (!s.tiebreakOnly) ui.text("Games " + s.games[0] + " \u2013 " + s.games[1], cx, y + 40, 11, 0.5f, ink, 0.7f, false);
        } else {
            String t = m.mode == Match.FREE_RALLY ? "Rally  " + (m.phase == Match.RALLY ? m.rallyHits : 0) : title;
            String t2 = m.mode == Match.FREE_RALLY ? "Longest today " + m.longestRally : m.drillHits + " on target  \u00b7  ball " + Math.min(m.drill.balls, m.drillBall + 1) + " of " + m.drill.balls;
            ui.shadow(70, y, 260, 50, 25, 0.22f);
            ui.rect(70, y, 260, 50, 25, App.PAPER, 0.95f);
            ui.text(t, cx, y + 18, 17, 0.5f, ink, 1, true);
            ui.text(t2, cx, y + 36, 12, 0.5f, ink, 0.75f, false);
            if (m.mode == Match.DRILL && m.drillBall < 2) pill(ui, m.drill.hint, ui.h * 0.80f, 0.95f);
        }
        if (callT < 1.5f && !call.isEmpty()) {
            float al = Math.min(1, callT * 6) * Math.min(1, (1.5f - callT) * 3);
            float yy = ui.h * 0.455f - 6 * (1 - Math.min(1, callT * 5));
            ui.text(call, cx + 0.6f, yy + 1.4f, 34, 0.5f, 0x14323A, al * 0.45f, true);
            ui.text(call, cx, yy, 34, 0.5f, 0xFFFFFF, al, true);
            if (!sub.isEmpty()) {
                ui.text(sub, cx + 0.5f, yy + 28 + 1, 16, 0.5f, 0x14323A, al * 0.45f, true);
                ui.text(sub, cx, yy + 28, 16, 0.5f, 0xFFFFFF, al, true);
            }
        }
        if (waiting) pill(ui, "Tap when you are ready", ui.h * 0.80f, 0.95f);
        else if (m.serveWaiting(0) && m.mode != Match.DRILL && (save.get("matches", 0) < 3 || hintT > 6)) {
            pill(ui, "Swipe up as the ring opens fully", ui.h * 0.80f, Math.min(1, hintT * 2) * 0.95f);
        }
        if (swipeFade > 0) {
            float s = ui.scale();
            ui.line(sx[0] / s, sy[0] / s, sx[1] / s, sy[1] / s, 7, 0xFFFFFF, 0.28f * swipeFade);
            ui.circle(sx[1] / s, sy[1] / s, 6, 0xFFFFFF, 0.4f * swipeFade);
        }
    }

    static void pill(Ui ui, String s, float y, float a) {
        float w = ui.width(s, 15, true) + 40;
        if (w < 372) {
            ui.rect(200 - w / 2, y - 19, w, 38, 19, 0x173A42, 0.72f * a);
            ui.text(s, 200, y, 15, 0.5f, 0xFFFFFF, a, true);
        } else {
            ui.rect(24, y - 28, 352, 56, 24, 0x173A42, 0.72f * a);
            ui.wrap(s, 200, y - 10, 15, 0.5f, 310, 0xFFFFFF, a, true);
        }
    }

    private void energy(Ui ui, float x, float y, float w, float align, float e) {
        ui.rect(x, y - 2, w, 4, 2, App.INK, 0.14f);
        float f = Math.max(4, w * e);
        ui.rect(align == 0 ? x : x + w - f, y - 2, f, 4, 2, e > 0.35f ? 0x6FAF9B : 0xE0A458, 1);
    }

    public void cancelTouches() {
        for (Gesture q : g) q.active = false;
    }
}
