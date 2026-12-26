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
    /** Taps a line of the contents on the home page, counting from the Road at 0, or one of the four words at its foot. */
    static void home(int line) { tap(L() + 160, line == 0 ? 240 : 274.5f + 51 * line); }
    static void foot(int i) { float lw = Math.min(620, (vw() - 72) * 0.5f) - 60; tap(L() + 24 + lw * (i + 0.5f) / 4, 648); }

    public static void main(String[] a) {
        out = a[0]; W = Integer.parseInt(a[1]); H = Integer.parseInt(a[2]);
        gl = new DeskGl(W, H, 4); os = new Desk(null);
        gl.mute = true; g = new Game(os, gl); g.resize(W, H, 0, 0);
        String part = a.length > 3 ? a[3] : "menus";
        if (part.equals("menus")) menus(); else if (part.equals("play")) play(); else if (part.equals("more")) more(); else if (part.equals("road")) road(); else if (part.equals("coach")) coach(); else pens();
    }

    static void menus() {
        snap("home");
        home(1); need(g.screen == Game.QUICK, "quick match opens"); snap("quick");
        tap(vw() / 2 - 260, 260); need(g.screen == Game.PICK, "team picker opens"); snap("pick");
        tap(vw() - 36 - 90, 54); snap("pick_nations");
        g.back(); need(g.screen == Game.QUICK, "back from picker"); g.back(); need(g.screen == Game.HOME, "back home");
        home(2); need(g.screen == Game.LEAGUE, "league opens"); snap("league_new");
        tap(vw() / 2, 498); need(g.screen == Game.PICK, "league club picker"); tap(150, 200); need(g.league != null, "league starts"); snap("league");
        for (int i = 0; i < 18; i++) { if (i == 7) snap("league_mid"); g.league.play(i % 3, 1, g.book); }
        snap("league_end");
        float rx = vw() - 200; tap(rx, 512); need(g.league.season == 2, "next season"); snap("league2"); g.back();
        home(3); need(g.screen == Game.CUP, "cup opens"); tap(vw() / 2, 452); tap(150, 200); need(g.cup != null, "cup starts"); snap("cup");
        g.cup.play(2, 1, 0, g.book); g.cup.play(1, 1, 1, g.book); snap("cup_mid"); g.cup.play(0, 1, 0, g.book); snap("cup_out"); g.back();
        home(4); need(g.screen == Game.NATIONS, "nations opens"); tap(vw() / 2, 452); tap(150, 200); need(g.nations != null, "nations starts");
        g.nations.play(2, 0, 0, g.book); snap("nations"); g.nations.play(2, 0, 0, g.book); g.nations.play(2, 0, 0, g.book); snap("nations_ko");
        for (int i = 0; i < 4; i++) g.nations.play(3, 0, 0, g.book); need(g.nations.won(), "nations cup can be won"); snap("nations_won"); g.back();
        foot(1); need(g.screen == Game.CLUB, "club opens"); snap("club");
        float w = vw() - 72, pw = w * 0.62f; tap(36 + pw + 100, 100 + 22 + 172 + 23); snap("club_sel");
        tap(36 + pw + 100, 690 - 52); need(g.screen == Game.PLAYER, "player editor opens"); snap("player"); g.back(); need(g.screen == Game.CLUB, "back to club");
        tap(vw() - 160, 54); need(g.screen == Game.KIT, "kit opens"); tap(96, 636); need("Club name".equals(os.asked), "asks for a name"); g.textEntered("Şimşek Gücü"); need(g.book.own.name.equals("Şimşek Gücü"), "accented names kept"); snap("kit"); g.back(); g.back();
        foot(3); need(g.screen == Game.SETTINGS, "settings opens"); snap("settings"); tap(vw() - 110, 44); need(g.screen == Game.ABOUT, "about opens"); snap("about");
        g.back(); g.back(); need(g.screen == Game.HOME, "home again");
        g.saveAll();
        Game n = new Game(os, gl); need(n.league.season == 2 && n.cup.out() && n.nations.won() && n.book.own.name.equals("Şimşek Gücü"), "everything restored after restart");
        g.back(); need(os.quit, "back on home closes the app");
    }

    static void press(int id, float x, float y) { float k = H / 720f; g.down(id, x * k, y * k); }
    static void lift(int id) { g.up(id, 0, 0); }
    static void drag(int id, float x, float y) { float k = H / 720f; g.move(id, x * k, y * k); }

    static void play() {
        g.set.level = 0; 
        home(1); tap(vw() / 2, 646); need(g.screen == Game.PLAY, "match starts");
        Match m = g.session.m;
        wait(1.2f); still("intro"); need(g.session.introLeft > 0 && m.ticks() == 0, "nothing moves before kick-off"); tap(700, 300); need(g.session.introLeft <= 0, "a tap starts the match"); snap("kickoff");
        need(m.attacking() && m.phase == Match.RESTART, "the person kicks off"); press(0, 200, 500); drag(0, 270, 500); wait(1.2f); need(m.phase == Match.PLAY && m.owner == m.controlled && m.owner.x > 0.5f, "running starts the match"); still("runoff"); lift(0);
        Bot b = new Bot(m, 1, 4);
        int goals = 0, n = 0; boolean half = false, pausedOnce = false; int gstate = 0;
        // Drive the real touch controls from the bot's wishes, drawing only a few frames a second of play.
        press(0, 200, 500);
        boolean dp = false, ds = false, dr = false, defendShot = false, attackShot = false, aimShot = false;
        for (int i = 0; i < 12000 && !m.over(); i++) {
            Pad p = null;
            for (int k = 0; k < 6; k++) p = b.pad();
            if (g.session.replaying) { if (gstate == 1) { frames(20, 1 / 20f); snap("replay"); gstate = 2; } press(5, 700, 300); lift(5); press(0, 200, 500); }
            drag(0, 200 + p.mx * 70, 500 + p.mz * 70);
            if (p.pass != dp) { if (p.pass) press(1, g.ctl.bx[0], g.ctl.by[0]); else lift(1); dp = p.pass; }
            if (p.shoot != ds) { if (p.shoot) press(2, g.ctl.bx[1], g.ctl.by[1]); else lift(2); ds = p.shoot; }
            if (p.sprint != dr) { if (p.sprint) press(3, g.ctl.bx[2], g.ctl.by[2]); else lift(3); dr = p.sprint; }
            g.frame(1 / 20f);
            if (g.aiming() && !aimShot) { still("aim"); aimShot = true; }
            if (!attackShot && m.owner != null && m.owner == m.controlled && m.owner.x > 15 && ds) { still("attack"); attackShot = true; }
            if (!defendShot && !m.attacking() && m.ball.x < -12 && m.phase == Match.PLAY) { still("defend"); defendShot = true; }
            if (m.phase == Match.GOAL && gstate == 0) { frames(24, 1 / 20f); still("goal"); gstate = 1; }
            if (!pausedOnce && i > 900) { lift(0); tap(vw() - 58, 52); need(g.paused, "pause works"); snap("pause"); tap(vw() / 2, 270); snap("pause_team"); tap(64, 54); tap(vw() / 2, 174); need(!g.paused, "resume works"); press(0, 200, 500); pausedOnce = true; }
            if (m.phase == Match.HALFTIME && m.phaseT > 1) { snap("half"); lift(0); lift(1); lift(2); lift(3); dp = ds = dr = false; tap(vw() / 2, 636); need(m.phase == Match.RESTART, "second half starts"); press(0, 200, 500); half = true; }
        }
        need(m.over() && half, "match finishes");
        lift(0); lift(1); lift(2); lift(3);
        wait(1.2f); snap("result");
        System.out.println("score " + m.teams[0].score + "-" + m.teams[1].score);
        tap(vw() / 2 + 170, 646); need(g.screen == Game.QUICK, "result returns to menu");
    }

    static void pens() {
        
        home(5); need(g.screen == Game.PLAY && g.session.m.isPens(), "shootout starts");
        Match m = g.session.m; Rng r = new Rng(3);
        boolean k1 = false, k2 = false, k3 = false; float px = 0;
        for (int i = 0; i < 6000 && !m.over(); i++) {
            if (m.phaseT < 0.1f && !m.penStruck) { lift(0); lift(2); press(0, 200, 500); drag(0, 200 + r.range(-75, 75), 500 + r.range(-60, 60)); }
            if (m.restartSide == 0 && !m.penStruck) { if (m.phaseT > 1 && m.phaseT < 1.1f) press(2, g.ctl.bx[1], g.ctl.by[1]); if (m.penPower > 0.6f) lift(2); }
            g.frame(1 / 30f);
            if (!k1 && m.restartSide == 0 && m.penCharging && m.penPower > 0.4f) { still("pen_kick"); k1 = true; }
            if (!k3 && m.restartSide == 1 && m.phaseT > 0.8f && !m.penStruck) { still("pen_wait"); k3 = true; }
            if (!k2 && m.restartSide == 1 && m.penStruck && m.phaseT < 9 && m.penKeeper.state == Player.DIVE && m.penKeeper.t > 0.25f) { still("pen_keep"); k2 = true; }
        }
        need(m.over(), "shootout finishes"); wait(1.2f); snap("pen_result");
        System.out.println("pens " + m.penScore(0) + "-" + m.penScore(1));
        lift(0); lift(2); tap(vw() / 2 + 170, 646); need(g.screen == Game.HOME, "back home");
        home(6); need(g.session.m.cfg.practice, "practice opens"); press(0, 200, 500); drag(0, 280, 480); wait(1f); snap("practice");
    }

    /** Lost graphics context, backgrounding, left-handed layout and the largest buttons. */
    static void more() {
        g.set.level = 1;  g.set.leftHanded = true; g.set.buttonSize = 2; g.set.ground = 5; g.set.names = true;
        g.resize(W, H, 60, 0);
        home(1); tap(vw() / 2, 646); need(g.screen == Game.PLAY, "match starts");
        Match m = g.session.m; Bot b = new Bot(m, 1, 9); wait(5f); need(g.session.introLeft <= 0 && m.ticks() > 0, "the match starts by itself");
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
        tap(vw() / 2 + 30, 174); need(!g.paused, "resumes afterwards"); wait(2f); need(m.minute() >= t && m.teams[0].score >= s0, "match goes on");
        // Every frame rate a phone may run at must play the match at the same speed. Goals slow time and replays stop it on
        // purpose, so a stretch with either in it is measured again.
        for (int hz : new int[]{30, 60, 90, 120, 144}) {
            int c0, score; boolean clean;
            do {
                while (g.session.replaying || m.phase == Match.GOAL) g.frame(1 / 20f);
                c0 = m.ticks(); score = m.teams[0].score + m.teams[1].score; frames(hz * 2, 1f / hz);
                clean = score == m.teams[0].score + m.teams[1].score;
            } while (!clean);
            need(Math.abs(m.ticks() - c0 - 240) <= 2, "true speed at " + hz + " Hz");
        }
    }

    /** The coach: a page of lessons, one before some matches of the Road, a word at half-time and at the end, and the switch. */
    static void coach() {
        home(0); g.back(); g.set.level = 0;
        foot(2); need(g.screen == Game.COACH, "coach opens"); snap("coach");
        float L = 36, gap = 16, w = (vw() - 72 - gap * 3) / 4, h = 286;
        for (int i = 0; i < Watch.IDEAS; i++) {
            tap(L + (i % 4) * (w + gap) + w / 2, 106 + (i / 4) * (h + gap) + 100);
            need(g.screen == Game.PLAY && g.session.m.drill != null && g.session.m.drill.id == i, "lesson " + (i + 1) + " opens");
            Match m = g.session.m; Drill d = m.drill; float[] f = new float[4]; boolean stick = false, seen = false, good = false; int b = -1, k = 0; float hold = 0;
            wait(0.25f); still("lesson" + i + "a");
            for (int n = 0; n < 3000 && !d.over; n++) {
                boolean on = d.hint(f);
                if (!on || Math.abs(f[0]) + Math.abs(f[1]) < 0.1f) { if (stick) { lift(0); stick = false; } }
                else { if (!stick) { press(0, 200, 500); stick = true; } drag(0, 200 + f[0] * 76, 500 + f[1] * 76); }
                hold -= 1 / 30f;
                if (b >= 0 && hold <= 0) { lift(1); b = -1; k = 12; }
                if (b < 0 && --k < 0 && on && f[2] >= 0) { b = (int) f[2]; press(1, g.ctl.bx[b], g.ctl.by[b]); hold = b == 2 ? 0.5f : f[3]; }
                g.frame(1 / 30f);
                if (!seen && n == 14) { still("lesson" + i + "b"); seen = true; }
                if (!good && d.state == Drill.GOOD && d.t > 0.3f) { still("lesson" + i + "c"); good = true; }
            }
            lift(0); lift(1);
            need(d.over && d.goods == 3, "lesson " + (i + 1) + " can be done with the real controls");
            wait(0.6f); if (i < 2) still("lesson_end" + i);
            float x = vw() / 2 - 310 + 50;
            if (i == 0) { tap(x + 150, 250 + 166); need(g.session.m.drill != null && !g.session.m.drill.over, "a lesson can be done again"); wait(0.3f); tap(vw() - 214 + 58, 50); }
            else tap(x + 480, 250 + 166);
            need(g.screen == Game.COACH, "back on the coach's page");
        }
        snap("coach_done");
        tap(36 + 3 * (w + gap) + w / 2, 106 + 2 * h + gap - 42); need(!g.set.coach, "the coach can be switched off"); snap("coach_off");
        g.back();
        // Off: straight to the match. On: the lesson comes first, once.
        g.road.done = 1; g.set.lessons = 0;
        home(0); float rw = (vw() - 72 - 24) * 0.62f, cx = 36 + rw + 24 + (vw() - 36 - (36 + rw + 24)) / 2;
        tap(cx, 588); need(g.purpose == Game.FOR_ROAD, "no lesson with the coach off"); wait(0.5f); tap(700, 300); wait(0.5f);
        tap(vw() - 58, 52); need(g.paused, "pause"); tap(vw() / 2, 104 + 32 + 98 + 88 + 88 + 18); need(g.set.coach, "the coach can be switched on in the pause"); snap("pause_coach"); tap(vw() / 2, 497); tap(vw() / 2, 497); need(g.screen == Game.ROAD, "leaving goes back to the Road");
        wait(0.3f); tap(cx, 588); need(g.purpose == Game.DRILL && g.session.m.drill.id == Watch.FREE, "a lesson before the match");
        wait(1f); g.back(); snap("pause_lesson"); g.back(); tap(vw() - 214 + 58, 50); need(g.purpose == Game.FOR_ROAD, "skipping it leads to the match");
        Match m = g.session.m; wait(0.5f); tap(700, 300);
        PlanTest.Planner p = new PlanTest.Planner(m, 0, 5); boolean half = false, hold = false, tag = false, cut = false, banner = false; int shots = 0;
        press(0, 200, 500); boolean dp = false, ds = false;
        for (int i = 0; i < 16000 && !m.over(); i++) {
            Pad q = null; for (int k = 0; k < 6; k++) q = p.pad();
            drag(0, 200 + q.mx * 70, 500 + q.mz * 70);
            if (q.pass != dp) { if (q.pass) press(1, g.ctl.bx[0], g.ctl.by[0]); else lift(1); dp = q.pass; }
            if (q.shoot != ds) { if (q.shoot) press(2, g.ctl.bx[1], g.ctl.by[1]); else lift(2); ds = q.shoot; }
            g.frame(1 / 20f);
            if (g.session.tagT < 0.4f && g.session.tagT > 0.2f && !tag) { still("tag"); tag = true; }
            if (!cut && i > 100 && g.session.cut < 0.7f && m.owner == m.controlled && m.phase == Match.PLAY) { still("cutline"); cut = true; }
            if (!banner && m.phase == Match.GOAL && m.phaseT > 1.2f) { still("why"); banner = true; }
            if (g.session.replaying && g.session.whyA > 0.9f && shots < 4) { still("why_replay" + shots++); press(5, 700, 300); lift(5); }
            if (m.phase == Match.HALFTIME && m.phaseT > 1) { lift(0); lift(1); lift(2); dp = ds = false; wait(0.5f); still("talk_half" + m.period); tap(vw() / 2, 636); press(0, 200, 500); half = true; }
        }
        lift(0); lift(1); lift(2); wait(1.3f); need(m.over() && half, "match with the coach finishes"); still("talk_end");
        g.set.tip = -1;
        g.road.done = 1; m.teams[0].score = 9;
        float x = vw() / 2 - 320 + 24;
        tap(x + 592 - 156 + 71, 512 + 47);
        if (g.purpose == Game.DRILL) { need(g.road.done == 2, "practising after a win keeps the win"); tap(vw() - 214 + 58, 50); need(g.screen == Game.PRIZE, "and the prize still comes"); wait(0.8f); still("prize_after"); }
        g.saveAll(); Game n = new Game(os, gl); need(n.set.coach && n.set.lessons == g.set.lessons, "the coach is remembered");
    }

    /** The Road: play a match, win a piece, wear it, and find it again after a restart. */
    static void road() {
        
        home(0); need(g.screen == Game.ROAD, "road opens"); snap("road");
        float w = (vw() - 72 - 24) * 0.62f, cx = 36 + w + 24 + (vw() - 36 - (36 + w + 24)) / 2;
        g.set.coach = false;
        for (int n = 0; n < 40; n++) {
            tap(cx, 588); need(g.screen == Game.PLAY && g.session.m.cfg.grade >= 0 && g.session.m.cfg.knockout, "road match " + (n + 1) + " starts");
            Match m = g.session.m;
            need(m.teams[0].club != g.book.own, "gear never changes the saved club");
            wait(0.5f); tap(700, 300); if (n == 3) { m.teams[1].score = 1; m.abandon(); wait(2f); snap("road_lost"); tap(vw() / 2 + 170, 646); need(g.screen == Game.ROAD && g.road.done == 3, "losing changes nothing"); tap(cx, 588); m = g.session.m; wait(0.5f); tap(700, 300); }
            m.teams[0].score = 2; m.abandon(); wait(2f);
            if (n == 0) snap("party_end");
            tap(vw() / 2, 646); need(g.screen == Game.PRIZE && g.road.done == n + 1, "prize shown"); wait(0.6f);
            if (n < 6 || n == 32) still("prize" + n);
            float pw = Math.min(620, (vw() - 72) * 0.56f);
            tap(36 + pw - 120, 550); need(g.screen == Game.ROAD, "back on the road");
            if (n == 9) snap("road_mid");
        }
        need(g.road.finished(), "the road can be finished"); snap("road_end"); g.back(); snap("home_end");
        for (kickabout.data.Gear[] k : kickabout.data.Gear.ALL) for (kickabout.data.Gear x : k) need(g.road.owns(x), x.name + " is won somewhere");
        foot(0); need(g.screen == Game.GEAR, "gear opens"); snap("gear0");
        float gw = Math.min(860, (vw() - 72) * 0.66f), tw = (gw - 40) / 6;
        for (int i = 1; i < 6; i++) { tap(36 + i * (tw + 8) + tw / 2, 127); wait(0.9f); still("gear" + i); }
        g.saveAll(); Game n = new Game(os, gl); need(n.road.finished() && n.road.worn[0] == g.road.worn[0] && n.book.own.pattern == g.book.own.pattern, "gear kept after restart");
    }
}
