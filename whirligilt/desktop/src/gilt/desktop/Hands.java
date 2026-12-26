package gilt.desktop;

import gilt.game.App;
import gilt.sim.*;

/** Tries the awkward things that fingers and players do, and says of each whether it went right: leaving early, resting fingers, second fingers, swipes that come too soon, and where the camera looks. */
public final class Hands {
    static Desk desk; static App app; static int bad; static final int W = 540, H = 1170;
    static void start(String save) { desk = new Desk(); desk.saved = save.replace(';', '\n') + (save.contains("coach") ? "" : "\ncoach=0"); app = new App(desk); app.created(Tour.gl); app.resized(W, H); app.insets(40, 16); Tour.app = app; Tour.held = false; Tour.run(0.5f); }
    static void say(String what, boolean ok) { System.out.println((ok ? "right  " : "WRONG  ") + what); if (!ok) bad++; }
    static String kept(String key) { if (desk.saved != null) for (String l : desk.saved.split("\n")) if (l.startsWith(key + "=")) return l.substring(key.length() + 1); return "none"; }
    static void enter(int bowl) { app.go(bowl); Tour.run(2.5f); }
    static void swipe(int id, float x0, float y0, float x1, float y1) { app.touch(App.DOWN, id, x0, y0, Tour.clock); for (int k = 1; k <= 5; k++) { Tour.step(); app.touch(App.MOVE, id, x0 + (x1 - x0) * k / 5, y0 + (y1 - y0) * k / 5, Tour.clock); } Tour.step(); app.touch(App.UP, id, x1, y1, Tour.clock); Tour.step(); }
    static void launch() { swipe(0, 270, 900, 270, 600); Tour.run(0.6f); }
    static boolean running() { return app.where().startsWith("run"); }
    /** Lets a top, 0 being the player's, fall at once. */
    static void drop(int i) { app.fight().world.tops[i].down = true; Tour.step(); Tour.step(); }
    static void win(int falls) { for (int k = 0; k < falls; k++) { if (k > 0) { Tour.run(4); } launch(); for (int i = 1; i < app.fight().world.tops.length; i++) app.fight().world.tops[i].down = true; Tour.step(); Tour.step(); } }

    public static void main(String[] a) throws Exception {
        Tour.gl = new DesktopGl(W, H); Tour.s = W / 400f; Tour.gl.skip = true;
        for (float t : new float[]{0.05f, 0.6f, 1.7f, 2.5f}) { start("won=9;top=6;thrown=1"); enter(9); win(2); Tour.run(t); app.back(); Tour.run(1); say("a win counts when left after " + t + " s: won " + kept("won") + ", top " + kept("top"), kept("won").equals("10") && kept("top").equals("10")); }
        start("won=9;top=6;thrown=1"); enter(9); win(2); say("a win is written down at once", kept("won").equals("10"));
        start("won=29;top=6;thrown=1"); enter(29); win(3); app.back(); Tour.run(1); say("the last bowl's top is yours: top " + kept("top"), kept("won").equals("30") && kept("top").equals("30"));

        start("won=30;top=6;thrown=1"); enter(30); launch();
        for (int k = 0; k < 8; k++) { int n = app.fight().beaten; app.fight().world.tops[1].down = true; for (int q = 0; q < 200 && app.fight().beaten == n; q++) Tour.step(); for (int q = 0; q < 200 && app.fight().gone(1); q++) { Tour.step(); } }
        say("the long bowl's best is kept while it goes on: " + kept("best"), Integer.parseInt(kept("best")) >= 8);
        app.back(); Tour.run(1); say("its top is yours: top " + kept("top"), kept("top").equals("31"));
        enter(3); for (int k = 0; k < 2; k++) { if (k > 0) Tour.run(4); launch(); drop(0); } boolean show = false; for (int k = 0; k < 240; k++) { Tour.step(); show |= app.where().equals("prize"); } say("a lost match elsewhere brings no prize", !show);
        start("won=30;top=6;thrown=1"); enter(30); launch(); for (int k = 0; k < 8; k++) { int n = app.fight().beaten; app.fight().world.tops[1].down = true; for (int q = 0; q < 200 && app.fight().beaten == n; q++) Tour.step(); for (int q = 0; q < 200 && app.fight().gone(1); q++) Tour.step(); }
        drop(0); show = false; for (int k = 0; k < 200; k++) { Tour.step(); show |= app.where().equals("prize"); } say("the long bowl shows its prize", show);

        start("won=9;top=6;thrown=1"); enter(5); launch(); app.touch(App.DOWN, 0, 270, 560, Tour.clock); Tour.run(0.3f); drop(0); Tour.run(4); app.touch(App.UP, 0, 270, 560, Tour.clock); Tour.run(0.5f); say("lifting a finger held since the last fall throws nothing", !running());
        for (float t : new float[]{0.05f, 0.2f, 0.5f, 1.2f}) { start("won=9;top=6;thrown=1"); enter(5); launch(); drop(0); Tour.run(t); swipe(0, 270, 900, 270, 600); Tour.run(2.2f); say("a swipe " + t + " s after a fall throws the next", running() || app.fight().won + app.fight().lost > 1); }
        start("won=9;top=6;thrown=1"); enter(5); launch(); app.touch(App.DOWN, 0, 270, 560, Tour.clock); Tour.run(0.3f); drop(0); Tour.run(4); swipe(1, 300, 900, 300, 600); Tour.run(1); say("with one finger resting, another throws", running() || app.fight().won + app.fight().lost > 1); app.touch(App.UP, 0, 270, 560, Tour.clock);

        double before = 0, most = 0; Top me = null; boolean leads = false;
        for (int t = 0; t < 8 && !leads; t++) {
            // Tried again when the fall happens to end in the middle of it.
            start("won=9;top=6;thrown=1"); enter(5); launch(); app.touch(App.DOWN, 0, 250, 560, Tour.clock); Tour.run(0.2f); me = app.fight().world.tops[0]; before = most = me.tired;
            app.touch(App.DOWN, 1, 200, 800, Tour.clock); for (int k = 1; k <= 5; k++) { Tour.step(); app.touch(App.MOVE, 1, 200 + k * 30, 800 - k * 30, Tour.clock); } for (int k = 0; k < 6; k++) { Tour.step(); most = Math.max(most, me.tired); }
            leads = running();
        }
        say("one finger leads while another flicks", most > before + 0.1 && me.steer); app.touch(App.UP, 1, 350, 650, Tour.clock); Tour.step(); say("the first goes on leading", me.steer || !running());
        app.touch(App.UP, 0, 250, 560, Tour.clock);

        start("won=9;top=6;thrown=1"); enter(5); app.touch(App.DOWN, 0, 60, 1000, Tour.clock); Tour.run(0.5f); swipe(1, 300, 900, 300, 600); Tour.run(0.4f); say("a thumb rests while the tops stand ready and another finger throws", running()); app.touch(App.UP, 0, 60, 1000, Tour.clock);
        start("won=9;top=6;thrown=1"); enter(5); app.touch(App.DOWN, 0, 60, 1000, Tour.clock); app.touch(App.DOWN, 1, 300, 900, Tour.clock); Tour.run(0.3f); app.touch(App.UP, 0, 60, 1000, Tour.clock); Tour.run(0.2f); for (int k = 1; k <= 5; k++) { Tour.step(); app.touch(App.MOVE, 1, 300, 900 - k * 60, Tour.clock); } Tour.step(); app.touch(App.UP, 1, 300, 600, Tour.clock); Tour.run(0.4f); say("the first of two fingers lifts and the second throws", running());
        start("won=9;top=6;thrown=1"); enter(5); app.touch(App.DOWN, 0, 200, 600, Tour.clock); app.touch(App.DOWN, 1, 340, 600, Tour.clock); for (int k = 1; k <= 10; k++) { Tour.step(); app.touch(App.MOVE, 0, 200 - k * 10, 600, Tour.clock); app.touch(App.MOVE, 1, 340 + k * 10, 600, Tour.clock); } app.touch(App.UP, 0, 100, 600, Tour.clock); Tour.step(); app.touch(App.UP, 1, 440, 600, Tour.clock); Tour.run(0.5f); say("zooming throws nothing", !running());

        for (int deg = 12; deg <= 60; deg += 16) { start("won=9;top=6;thrown=1"); enter(5); float ex = 170 * (float) Math.cos(Math.toRadians(deg)), ey = 170 * (float) Math.sin(Math.toRadians(deg)); swipe(0, 270, 620, 270 + ex, 620 - ey); Tour.run(0.4f); say("a flat swipe in the bowl, at " + deg + " degrees, throws and keeps the top", running() && (kept("top").equals("6") || kept("top").equals("none"))); }
        start("won=9;top=6;thrown=1"); enter(5); swipe(0, 400, 870, 230, 865); Tour.run(0.4f); say("a level swipe along the row chooses another top: " + kept("top"), !running() && !kept("top").equals("6"));

        // The camera while a loser rolls away.
        int falls = 0, far = 0; double worst = 0; Tour.rnd.setSeed(3);
        for (int b = 6; b < 30; b += 4) { start("won=29;top=" + b + ";thrown=1"); enter(b); for (int k = 0; k < 60 * 25; k++) { Tour.finger(1); Tour.step(); if (app.where().startsWith("over")) { float[] c = app.spot(-1); double off = Math.abs(c[0] - W / 2.0) / W; worst = Math.max(worst, off); if (off > 0.3) far++; falls++; } } }
        say(String.format("the bowl stays in view after a fall: worst %.0f%% of the width aside in %d frames", worst * 100, falls), far == 0);
        // The coach.
        String on = "won=9;top=6;thrown=1;coach=1;seen="; float stand = H * 0.9f;
        start(on + "0"); Tour.run(0.6f); swipe(0, 270, stand, 270, stand); Tour.run(1.2f); say("a lesson comes before the bowl: " + app.where(), app.where().startsWith("lesson 0"));
        app.back(); Tour.run(1.5f); say("back ends the lesson and the bowl follows: " + app.where(), app.where().startsWith("ready bowl 10") && kept("seen").equals("1"));
        app.back(); Tour.run(1.2f); swipe(0, 270, stand, 270, stand); Tour.run(1.2f); say("one lesson a bowl, the next one with the next visit: " + app.where(), app.where().startsWith("lesson 1"));
        start(on + "63"); Tour.run(0.6f); swipe(0, 270, stand, 270, stand); Tour.run(1.5f); say("no lesson is given twice: " + app.where(), app.where().startsWith("ready"));
        start(on + "63"); enter(9); win(2); Tour.run(3.2f); say("the coach sums up a match: " + app.where(), app.where().startsWith("summary")); swipe(0, 270, 1100, 270, 1100); Tour.run(0.4f); say("a tap goes on to the prize", app.where().equals("prize")); app.back(); Tour.run(1); say("and the top is yours", kept("top").equals("10"));
        for (float t : new float[]{0.05f, 0.9f, 2.6f, 3.5f}) { start(on + "63"); enter(9); win(2); Tour.run(t); app.back(); Tour.run(1); say("a win counts when left after " + t + " s with the coach on: " + app.where(), kept("won").equals("10") && kept("top").equals("10") && app.where().startsWith("table")); }
        start(on + "63"); enter(5); for (int k = 0; k < 2; k++) { if (k > 0) Tour.run(5); launch(); drop(0); } Tour.run(2.8f); say("it sums up a lost match too: " + app.where(), app.where().startsWith("summary")); Tour.run(9); say("and goes on by itself: " + app.where(), app.where().startsWith("ready bowl 6 0:0"));
        start(on + "63"); enter(5); swipe(0, W - 30, 70, W - 30, 70); say("the owl in the corner turns the coach off", kept("coach").equals("0")); launch(); drop(0); Tour.run(4); say("then a fall ends as before: " + app.where(), app.where().startsWith("ready"));
        start(on + "63"); Tour.run(0.6f); swipe(0, 340, 70, 340, 70); Tour.run(0.6f); say("the owl on the table opens its page: " + app.where(), app.where().startsWith("coach")); swipe(0, 270, 350, 270, 350); Tour.run(1.2f); say("a lesson can be played again: " + app.where(), app.where().startsWith("lesson 0")); app.back(); Tour.run(1.5f); say("and leads back to the page: " + app.where(), app.where().startsWith("coach")); app.back(); Tour.run(1); say("and to the table: " + app.where(), app.where().startsWith("table"));

        System.out.println(bad == 0 ? "all right" : bad + " wrong"); System.exit(bad == 0 ? 0 : 1);
    }
}
