package farpost.test;

import farpost.game.App;

/** Walks the menus and takes pictures. */
public final class Tour {
    static App app; static DeskGl gl; static int w, h; static String dir; static float now;
    static void run(float s) { gl.mute = true; for (float t = 0; t < s; t += 1 / 60f) { app.frame(1 / 60f); now += 1 / 60f; } gl.mute = false; }
    static void until(String s) { for (int i = 0; i < 120 && !app.where().equals(s); i++) run(0.1f); }
    static void shot(String n) { app.frame(1 / 60f); gl.save(dir + "/" + n + ".png"); System.out.println(n + " " + app.where()); }
    static float ux(float x) { float uh = Math.max(1180, 720f * h / w), uw = uh * w / h; return ((uw - 720) / 2 + x) / uw * w; }
    /** y counted from the bottom when negative. */
    static float uy(float y) { float uh = Math.max(1180, 720f * h / w); return (y < 0 ? uh - 18 + y : 18 + y) / uh * h; }
    static void tap(float x, float y) { app.down(1, ux(x), uy(y), now); app.frame(1 / 60f); app.up(1, ux(x), uy(y), now + 0.03f); app.frame(1 / 60f); }
    static void swipe(float x0, float y0, float x1, float y1, float bow, float secs) {
        app.down(1, x0 * w, y0 * h, now); int n = Math.max(3, (int) (secs * 120));
        for (int i = 1; i <= n; i++) { float q = i / (float) n; now += secs / n; if (i % 2 == 0) app.frame(1 / 60f); app.move(1, (x0 + (x1 - x0) * q + bow * 4 * q * (1 - q)) * w, (y0 + (y1 - y0) * q) * h, now); }
        app.up(1, x1 * w, y1 * h, now);
    }

    public static void main(String[] a) {
        dir = a[0]; w = Integer.parseInt(a[1]); h = Integer.parseInt(a[2]);
        gl = new DeskGl(w, h, 4);
        Desk os = new Desk();
        String part = a[3];
        if (!part.equals("new")) os.saved.put("save", "beaten=11111111111100000000000000000000\npieces=111111111110\ncups=100\nworn=3,2,2,1\nplayed=0\ntargets=12,0,7\nk1=1\nk2=1\nk3=1\nset=0,8,5,2,5,1,0,2\n");
        app = new App(os); app.attach(gl); app.resize(w, h, 0, 0);
        run(0.8f);
        if (part.startsWith("ball")) {
            // The ball against every ground, lying, flying away and coming, in the longest score line there is.
            int one = part.length() > 4 ? part.charAt(4) - '0' : -1;
            for (int g = 0; g < 8; g++) if (one < 0 || g % 4 == one) {
                app.test("extra", g * 4 + 1); until("play0.0"); run(1.0f); shot(g + "a"); swipe(0.5f, 0.78f, 0.62f, 0.40f, 0, 0.16f);
                for (int i = 0; i < 300 && app.phase() < farpost.sim.Kick.FLIGHT; i++) run(1 / 60f);
                run(0.25f); shot(g + "b"); run(0.35f); shot(g + "c"); run(1f); tap(360, 900); run(0.5f); until("play0.0"); run(1.2f);
                app.down(1, 0.5f * w, 0.8f * h, now); for (int i = 0; i < 400 && app.shot() == null; i++) run(1 / 60f);
                run(0.25f); shot(g + "d"); run(0.3f); shot(g + "e"); app.up(1, 0.5f * w, 0.8f * h, now); app.back(); app.test("leave", 0); run(0.3f);
            }
            return;
        }
        if (part.equals("new")) {
            // The first five minutes of a new player.
            shot("a0"); run(0.4f); shot("a1");
            app.down(1, 0.5f * w, 0.78f * h, now); for (int i = 1; i <= 8; i++) { now += 0.02f; app.move(1, (0.5f - 0.022f * i) * w, (0.78f - 0.045f * i) * h, now); app.frame(1 / 60f); } shot("a2");
            app.up(1, 0.32f * w, 0.42f * h, now); run(0.5f); shot("a3"); run(0.9f); shot("a4");
            until("play0.0"); run(0.2f); shot("b0"); run(1.5f); shot("b1");
            app.down(1, 0.5f * w, 0.8f * h, now); app.frame(1 / 60f); app.up(1, 0.5f * w, 0.8f * h, now);
            for (int i = 0; i < 400 && app.shot() == null; i++) run(1 / 60f);
            run(0.8f); shot("b2"); run(0.35f); shot("b3"); run(0.5f); app.down(1, 0.3f * w, 0.55f * h, now); run(0.3f); shot("b4"); app.up(1, 0.3f * w, 0.55f * h, now); run(1); shot("b5");
            until("play0.0"); run(0.8f); shot("c0"); swipe(0.5f, 0.78f, 0.5f, 0.44f, 0, 0.16f); run(1.5f); shot("c1");
            until("play0.0"); run(0.8f); app.down(1, 0.5f * w, 0.8f * h, now); run(1.2f); app.move(1, 0.6f * w, 0.74f * h, now); run(0.3f); shot("d0"); app.up(1, 0.6f * w, 0.74f * h, now);
            until("play0.0"); run(1.2f); for (int i = 0; i < 5; i++) { run(0.4f); shot("e" + i); }
            app.test("win", 0); run(1.2f); shot("f0"); app.back(); run(0.8f); shot("home");
        } else if (part.equals("scenes")) {
            // Little pictures of the modes, for tools/make_icon.py.
            app.bare = true;
            app.test("duel", 12); run(0.8f); shot("scene0"); app.test("piece", 7); run(0.8f); shot("scene1"); app.test("targets", 4); run(0.8f); shot("scene2"); app.test("free", 0); run(0.8f); shot("scene3");
        } else if (part.startsWith("piece")) {
            int from = Integer.parseInt(part.substring(5)), step = 5;
            for (int i = from; i < 48; i += 4 * step) { app.test("piece", i); run(0.9f); shot("p" + (i / 10) + i % 10); }
        } else if (part.equals("sheets")) {
            // What covers a match, and the sheet about one rival.
            app.test("duel", 13); run(1); app.focus(false); app.focus(true); run(0.5f); shot("pause"); app.test("leave", 0); run(0.5f);
            app.down(1, 0.25f * w, 0.76f * h, now); run(0.05f); app.up(1, 0.25f * w, 0.76f * h, now); run(1); shot("rivals");
            app.down(1, 0.4f * w, 0.72f * h, now); run(0.05f); app.up(1, 0.4f * w, 0.72f * h, now); run(1.2f); shot("rival");
        } else if (part.equals("modes")) {
            app.test("targets", 5); run(0.8f); shot("targets0");
            swipe(0.5f, 0.75f, 0.45f, 0.42f, 0.08f, 0.2f); run(1.6f); shot("targets1");
            app.test("leave", 0); app.test("free", 0); run(0.8f); shot("free");
            app.test("leave", 0); app.test("saves", 0); run(0.8f); shot("saves");
            app.test("leave", 0); app.test("win", 13); run(1.2f); shot("win"); app.test("win", 4); run(1.2f); shot("win2"); app.test("lose", 13); run(1.2f); shot("lose");
            app.test("leave", 0); app.test("pdone", 7); run(1.2f); shot("pdone"); app.test("tdone", 7); run(1.2f); shot("tdone");
        } else if (part.equals("filmsave")) {
            // A save from the kicker's first step to getting up again, then the first moments of its replay from two places.
            app.test("saves", 0); run(1.5f);
            app.down(1, 0.5f * w, 0.8f * h, now); run(0.05f);
            for (int i = 0; i < 400 && app.shot() == null; i++) run(1 / 60f);
            shot("g0"); run(0.35f); shot("g1");
            float[] q = app.shot();
            for (int i = 1; i <= 5; i++) { app.move(1, (0.5f + q[0] * i / 5) * w, 0.8f * h + q[1] * w * i / 5, now); run(1 / 60f); }
            for (int i = 2; i < 14; i++) { shot("g" + (char) ('a' + i)); run(i < 10 ? 0.10f : 0.3f); }
        } else if (part.equals("filmglad")) {
            // What there is to see for five seconds after three goals.
            int goals = 0;
            for (int g = 0; g < 24 && goals < 3; g++) {
                app.test("duel", 29 - g); run(0.6f);
                app.down(1, 0.5f * w, 0.75f * h, now); float to = -0.23f + 0.02f * (g % 5), bend = 0.32f;
                for (int i = 1; i <= 12; i++) { float q = i / 12f; now += 0.015f; app.move(1, (0.5f + to * q + bend * q * (1 - q)) * w, (0.75f - 0.33f * q) * h, now); app.frame(1 / 60f); }
                app.up(1, (0.5f + to) * w, 0.42f * h, now);
                for (int i = 0; i < 300 && app.ended() < 0; i++) run(1 / 60f);
                System.out.println("try " + g + " ends " + app.ended()); if (app.ended() != farpost.sim.Kick.GOAL) continue;
                for (int i = 0; i < 11; i++) { shot("j" + goals + (char) ('a' + i)); run(0.35f); }
                goals++;
            }
        } else if (part.equals("filmmiss")) {
            // High over the bar into the netting, and one against the post, seen from the side in the replay.
            app.test("free", 0); run(0.8f);
            swipe(0.5f, 0.75f, 0.42f, 0.33f, 0.05f, 0.15f);
            for (int i = 0; i < 12; i++) { shot("m" + (char) ('a' + i)); run(i < 2 ? 0.4f : 0.16f); }
            run(0.6f); tap(230, -60); for (int i = 0; i < 8; i++) { run(0.42f); shot("r" + (char) ('a' + i)); }
        } else if (part.equals("filmpost")) {
            // The first post or bar hit in free practice, from the touch on.
            for (int g = 0; g < 60; g++) {
                app.test("free", 0); run(0.8f);
                float[] to = app.goalAt(g % 2 == 0 ? 3.72f : -1.5f, g % 2 == 0 ? 1.4f : 2.5f);
                swipe(0.5f, 0.75f, to[0] + 0.002f * (g % 7 - 3), to[1], 0, 0.13f);
                for (int i = 0; i < 200 && app.ended() < 0 && app.trembling() == 0; i++) run(1 / 60f);
                if (app.trembling() == 0) continue;
                for (int i = 0; i < 12; i++) { shot("p" + (char) ('a' + i)); run(i < 6 ? 0.034f : 0.10f); }
                break;
            }
        } else if (part.equals("film")) {
            for (int g = 0; g < 2; g++) {
                app.test("duel", g == 0 ? 14 : 29); run(0.6f);
                app.down(1, 0.5f * w, 0.75f * h, now);
                for (int i = 1; i <= 12; i++) { float q = i / 12f; now += 0.015f; app.move(1, (0.5f + (g == 0 ? 0.14f : -0.2f) * q + 0.32f * q * (1 - q)) * w, (0.75f - 0.33f * q) * h, now); app.frame(1 / 60f); }
                app.up(1, (g == 0 ? 0.64f : 0.3f) * w, 0.42f * h, now);
                for (int i = 0; i < 14; i++) { shot("f" + g + (char) ('a' + i)); run(i < 4 ? 0.06f : 0.14f); }
            }
        } else {
            shot("home2");
            float[][] tiles = {{190, -340}, {520, -340}, {190, -220}, {520, -220}, {190, -90}, {520, -90}};
            String[] n = {"tour", "cups", "pieces", "targets", "practice", "locker"};
            for (int i = 0; i < 6; i++) {
                tap(tiles[i][0], tiles[i][1]); run(0.8f); shot(n[i]);
                if (i == 1) { tap(300, -550); run(0.8f); shot("bracket"); app.back(); }
                if (i == 5) for (int k = 1; k < 5; k++) { tap(100 + k * 128, -615); run(0.8f); if (k == 2) { tap(480, -510); run(0.5f); } shot("locker" + k); }
                app.back(); run(0.4f);
            }
            tap(660, -614); run(0.5f); shot("settings"); app.back(); run(0.3f); tap(60, -614); run(0.5f); shot("journal");
        }
        gl.check("tour");
    }
}
