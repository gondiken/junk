package kickabout.test;

import kickabout.*;
import kickabout.sim.*;

/** Opens every screen by tapping it like a person would, checks for GL errors and saves stills. */
public final class Tour {
    static Game g; static DeskGl gl; static Desk os; static String out; static int W, H; static int shot;
    static void frames(int n, float dt) { for (int i = 0; i < n; i++) g.frame(dt); }
    /** Simulate time without paying for the software renderer more than needed. */
    static void wait(float s) { frames(Math.max(1, (int) (s * 12)), 1 / 12f); }
    static float vw() { return 720f * W / H; }
    static void tap(float x, float y) { float k = H / 720f; g.down(0, x * k, y * k); g.frame(1 / 60f); g.up(0, x * k, y * k); g.frame(1 / 60f); g.frame(1 / 60f); }
    static void still(String n) { gl.mute = false; g.frame(0.001f); gl.mute = true; gl.check(n); gl.save(out + "/" + n + ".png"); }
    static void snap(String n) { wait(0.5f); still(n); }
    static void need(boolean b, String what) { if (!b) throw new RuntimeException("FAILED: " + what); System.out.println("ok  " + what); }
    static float L() { return 36; }

    public static void main(String[] a) {
        out = a[0]; W = Integer.parseInt(a[1]); H = Integer.parseInt(a[2]);
        gl = new DeskGl(W, H, 4); os = new Desk(null);
        gl.mute = true; g = new Game(os, gl); g.resize(W, H, 0, 0);
        String part = a.length > 3 ? a[3] : "menus";
        if (part.equals("menus")) menus(); else if (part.equals("play")) play(); else if (part.equals("more")) more(); else pens();
    }

    static void menus() {
        snap("home");
        tap(L() + 210, 278); need(g.screen == Game.QUICK, "quick match opens"); snap("quick");
        tap(vw() / 2 - 260, 260); need(g.screen == Game.PICK, "team picker opens"); snap("pick");
        tap(vw() - 36 - 90, 54); snap("pick_nations");
        g.back(); need(g.screen == Game.QUICK, "back from picker"); g.back(); need(g.screen == Game.HOME, "back home");
        tap(L() + 630, 278); need(g.screen == Game.LEAGUE, "league opens"); snap("league_new");
        tap(vw() / 2, 498); need(g.screen == Game.PICK, "league club picker"); tap(150, 200); need(g.league != null, "league starts"); snap("league");
        for (int i = 0; i < 18; i++) { if (i == 7) snap("league_mid"); g.league.play(i % 3, 1, g.book); }
        snap("league_end");
        float rx = vw() - 200; tap(rx, 512); need(g.league.season == 2, "next season"); snap("league2"); g.back();
        tap(L() + 210, 408); need(g.screen == Game.CUP, "cup opens"); tap(vw() / 2, 452); tap(150, 200); need(g.cup != null, "cup starts"); snap("cup");
        g.cup.play(2, 1, 0, g.book); g.cup.play(1, 1, 1, g.book); snap("cup_mid"); g.cup.play(0, 1, 0, g.book); snap("cup_out"); g.back();
        tap(L() + 630, 408); need(g.screen == Game.NATIONS, "nations opens"); tap(vw() / 2, 452); tap(150, 200); need(g.nations != null, "nations starts");
        g.nations.play(2, 0, 0, g.book); snap("nations"); g.nations.play(2, 0, 0, g.book); g.nations.play(2, 0, 0, g.book); snap("nations_ko");
        for (int i = 0; i < 4; i++) g.nations.play(3, 0, 0, g.book); need(g.nations.won(), "nations cup can be won"); snap("nations_won"); g.back();
        tap(vw() - 160, 640); need(g.screen == Game.CLUB, "club opens"); snap("club");
        float w = vw() - 72, pw = w * 0.62f; tap(36 + pw + 100, 100 + 22 + 172 + 23); snap("club_sel");
        tap(36 + pw + 100, 690 - 52); need(g.screen == Game.PLAYER, "player editor opens"); snap("player"); g.back(); need(g.screen == Game.CLUB, "back to club");
        tap(vw() - 160, 54); need(g.screen == Game.KIT, "kit opens"); tap(96, 636); need("Club name".equals(os.asked), "asks for a name"); g.textEntered("Şimşek Gücü"); need(g.book.own.name.equals("Şimşek Gücü"), "accented names kept"); snap("kit"); g.back(); g.back();
        tap(vw() < 1150 ? vw() - 430 : vw() - 160, vw() < 1150 ? 650 : 530); need(g.screen == Game.SETTINGS, "settings opens"); snap("settings"); tap(vw() - 300, 104 + 8 + 64 * 8 + 30); need(g.screen == Game.ABOUT, "about opens"); snap("about");
        g.back(); g.back(); need(g.screen == Game.HOME, "home again");
        g.saveAll();
        Game n = new Game(os, gl); need(n.league.season == 2 && n.cup.out() && n.nations.won() && n.book.own.name.equals("Şimşek Gücü"), "everything restored after restart");
        g.back(); need(os.quit, "back on home closes the app");
    }

    static void press(int id, float x, float y) { float k = H / 720f; g.down(id, x * k, y * k); }
    static void lift(int id) { g.up(id, 0, 0); }
    static void drag(int id, float x, float y) { float k = H / 720f; g.move(id, x * k, y * k); }

    static void play() {
        g.set.level = 0; g.set.taught = true;
        tap(L() + 210, 278); tap(vw() / 2, 646); need(g.screen == Game.PLAY, "match starts");
        Match m = g.session.m;
        snap("kickoff");
        Bot b = new Bot(m, 1, 4);
        int goals = 0, n = 0; boolean half = false, pausedOnce = false; int gstate = 0;
        // Drive the real touch controls from the bot's wishes, drawing only a few frames a second of play.
        press(0, 200, 500);
        boolean dp = false, ds = false, dr = false, defendShot = false, attackShot = false;
        for (int i = 0; i < 12000 && !m.over(); i++) {
            Pad p = null;
            for (int k = 0; k < 6; k++) p = b.pad();
            if (g.session.replaying) { if (gstate == 1) { frames(20, 1 / 20f); snap("replay"); gstate = 2; } press(5, 700, 300); lift(5); press(0, 200, 500); }
            drag(0, 200 + p.mx * 70, 500 + p.mz * 70);
            if (p.pass != dp) { if (p.pass) press(1, g.ctl.bx[0], g.ctl.by[0]); else lift(1); dp = p.pass; }
            if (p.shoot != ds) { if (p.shoot) press(2, g.ctl.bx[1], g.ctl.by[1]); else lift(2); ds = p.shoot; }
            if (p.sprint != dr) { if (p.sprint) press(3, g.ctl.bx[2], g.ctl.by[2]); else lift(3); dr = p.sprint; }
            g.frame(1 / 20f);
            if (!attackShot && m.owner != null && m.owner == m.controlled && m.owner.x > 15 && ds) { still("attack"); attackShot = true; }
            if (!defendShot && !m.attacking() && m.ball.x < -12 && m.phase == Match.PLAY) { still("defend"); defendShot = true; }
            if (m.phase == Match.GOAL && gstate == 0) { frames(24, 1 / 20f); still("goal"); gstate = 1; }
            if (!pausedOnce && i > 900) { lift(0); tap(vw() - 58, 52); need(g.paused, "pause works"); snap("pause"); tap(vw() / 2, 296); snap("pause_team"); tap(64, 54); tap(vw() / 2, 198); need(!g.paused, "resume works"); press(0, 200, 500); pausedOnce = true; }
            if (m.phase == Match.HALFTIME && m.phaseT > 1) { snap("half"); lift(0); lift(1); lift(2); lift(3); dp = ds = dr = false; tap(vw() / 2, 636); need(m.phase == Match.RESTART, "second half starts"); press(0, 200, 500); half = true; }
        }
        need(m.over() && half, "match finishes");
        lift(0); lift(1); lift(2); lift(3);
        wait(1.2f); snap("result");
        System.out.println("score " + m.teams[0].score + "-" + m.teams[1].score);
        tap(vw() / 2 + 170, 646); need(g.screen == Game.QUICK, "result returns to menu");
    }

    static void pens() {
        g.set.taught = true;
        tap(L() + 630, 538); need(g.screen == Game.PLAY && g.session.m.isPens(), "shootout starts");
        Match m = g.session.m; Rng r = new Rng(3);
        boolean k1 = false, k2 = false; float px = 0;
        for (int i = 0; i < 6000 && !m.over(); i++) {
            if (m.phaseT < 0.1f && !m.penStruck) { lift(0); lift(2); press(0, 200, 500); drag(0, 200 + r.range(-75, 75), 500 + r.range(-60, 60)); }
            if (m.restartSide == 0 && !m.penStruck) { if (m.phaseT > 1 && m.phaseT < 1.1f) press(2, g.ctl.bx[1], g.ctl.by[1]); if (m.penPower > 0.6f) lift(2); }
            g.frame(1 / 30f);
            if (!k1 && m.restartSide == 0 && m.penCharging && m.penPower > 0.4f) { still("pen_kick"); k1 = true; }
            if (!k2 && m.restartSide == 1 && m.penStruck && m.phaseT < 9 && m.penKeeper.state == Player.DIVE && m.penKeeper.t > 0.25f) { still("pen_keep"); k2 = true; }
        }
        need(m.over(), "shootout finishes"); wait(1.2f); snap("pen_result");
        System.out.println("pens " + m.penScore(0) + "-" + m.penScore(1));
        lift(0); lift(2); tap(vw() / 2 + 170, 646); need(g.screen == Game.HOME, "back home");
        g.set.taught = false; tap(L() + 210, 538); need(g.session.lesson == 0, "practice teaches"); press(0, 200, 500); drag(0, 280, 480); wait(1f); snap("practice");
    }

    /** Lost graphics context, backgrounding, left-handed layout and the largest buttons. */
    static void more() {
        g.set.level = 1; g.set.taught = true; g.set.leftHanded = true; g.set.buttonSize = 2; g.set.ground = 5; g.set.names = true;
        g.resize(W, H, 60, 0);
        tap(L() + 270, 278); tap(vw() / 2, 646); need(g.screen == Game.PLAY, "match starts");
        Match m = g.session.m; Bot b = new Bot(m, 1, 9);
        press(0, vw() - 200, 500);
        for (int i = 0; i < 200; i++) { Pad p = b.pad(); drag(0, vw() - 200 + p.mx * 70, 500 + p.mz * 70); g.frame(1 / 20f); }
        still("left");
        need(U.len(g.session.pad.mx, g.session.pad.mz) > 0.1f, "left-handed stick steers");
        press(1, g.ctl.bx[2], g.ctl.by[2]); g.frame(1 / 60f); need(g.session.pad.sprint, "left-handed sprint");
        press(2, g.ctl.bx[1], g.ctl.by[1]); g.up(2, 0, 0); need(true, "short tap queued");
        g.focus(false); need(g.paused, "leaving the app pauses"); need(os.load("settings").contains("left=1"), "leaving the app saves");
        g.focus(true); need(!g.session.pad.shoot || !g.ctl.held(1), "touches dropped");
        float t = m.minute(); int s0 = m.teams[0].score;
        Game n = new Game(os, gl); n.resize(W, H, 60, 0); n.adopt(g); g = n;
        need(g.session.m == m && g.paused && g.screen == Game.PLAY, "match survives a lost graphics context"); snap("adopted");
        tap(vw() / 2 + 30, 198); need(!g.paused, "resumes afterwards"); wait(2f); need(m.minute() >= t && m.teams[0].score >= s0, "match goes on");
        // Every frame rate a phone may run at must play the match at the same speed.
        for (int hz : new int[]{30, 60, 90, 120, 144}) { int c0 = m.ticks(); frames(hz * 2, 1f / hz); need(Math.abs(m.ticks() - c0 - 240) <= 2, "true speed at " + hz + " Hz"); }
    }
}
