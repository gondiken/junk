package gilt.game;

import gilt.desktop.*;
import gilt.sim.*;
import java.util.Random;

/**
 * Sends pupils of several kinds through every lesson by way of the touch screen and says how each got on. keen: does what the coach says, a moment
 * late and with an unsteady hand. slow: the same, much later. wild: flicks all the time. holder: never lifts its finger. idle: does nothing. No lesson may stall. Pupils [tries [first last [all]]].
 */
public final class Pupils {
    static final int W = 270, H = 585; static final String[] KIND = {"keen", "slow", "wild", "holder", "idle"};
    static App app; static float lx, ly; static boolean down;
    static void press(float x, float y) { app.touch(down ? App.MOVE : App.DOWN, 0, x, y, Tour.clock()); down = true; lx = x; ly = y; }
    static void lift() { if (down) app.touch(App.UP, 0, lx, ly, Tour.clock()); down = false; }
    static void flick(Random r, int foe, double shaky) {
        lift(); float[] a = app.spot(0), b = app.spot(foe); double e = Math.atan2(b[1] - a[1], b[0] - a[0]) + r.nextGaussian() * shaky; float l = W * 0.32f;
        for (int k = 0; k <= 4; k++) { press((float) (a[0] + Math.cos(e) * l * k / 4), (float) (a[1] + Math.sin(e) * l * k / 4)); Tour.once(); } lift(); Tour.once();
    }
    public static void main(String[] v) throws Exception {
        int tries = v.length > 0 ? Integer.parseInt(v[0]) : 6; Tour.open(W, H); boolean bad = false;
        int from = v.length > 1 ? Integer.parseInt(v[1]) - 1 : 0, to = v.length > 2 ? Integer.parseInt(v[2]) : Coach.LESSONS;
        for (int k = from; k < to; k++) for (int kind = 0; kind < KIND.length; kind++) {
            int well = 0; double sum = 0, most = 0; String seen = "";
            for (int g = 0; g < tries; g++) {
                if (app == null) { Desk d = new Desk(); d.saved = "won=20\ntop=0\nthrown=1"; app = Tour.start(d, W, H); } app.save.seen = app.save.done = 0; down = false; Random r = new Random(g * 31 + kind + k * 7); app.coach.begin(k, 5); double t = 0, seenGold = 0, wait = 0, red = 0; for (int i = 0; i < 20 + g * 7; i++) Tour.once();
                if (app.coach.lesson != k) throw new Error("no lesson " + k);
                while (app.coach.lesson == k && t < 130) {
                    double t0 = Tour.clock(); boolean run = app.bout.state == Bout.RUN; Top me = app.bout.world.tops[0]; double late = kind == 1 ? 0.55 : 0.2; seenGold = app.goldNow && run ? seenGold + 1 / 60.0 : 0; red = app.redNow && run ? red + 1 / 60.0 : 0; wait -= 1 / 60.0;
                    float[] mid = app.spot(-1); int foe = app.bout.gone(1) && app.bout.world.tops.length > 2 ? 2 : 1; if (app.bout.world.tops.length > 2 && !app.bout.gone(2) && !app.bout.gone(1)) { double a = app.bout.world.open(me, app.bout.world.tops[1], null), b = app.bout.world.open(me, app.bout.world.tops[2], null); foe = b > a ? 2 : 1; }
                    if (kind <= 1) {
                        boolean far = Math.hypot(me.p[0], me.p[1]) > 0.06, burn = k == Coach.REST && app.coach.first();
                        if (seenGold > late && wait <= 0 && k != Coach.REST && k != Coach.MIDDLE) { wait = 1; flick(r, foe, .12); } else if (red > late || burn && t > late || far && !app.goldNow && k != Coach.REST) press(mid[0], mid[1]); else lift();
                    } else if (kind == 2) { if (wait <= 0) { wait = 0.5; flick(r, foe, .15); } } else if (kind == 3) press(mid[0] + W * .1f, mid[1]);
                    String s = app.coach.say(); if (!seen.contains(s)) seen += " / " + s;
                    Tour.once(); t += Tour.clock() - t0;
                }
                lift(); for (int i = 0; i < 90; i++) Tour.once(); if ((app.save.done >> k & 1) == 1) well++; sum += t / tries; most = Math.max(most, t); if (t > 125 || app.at != 5) { bad = true; System.out.println("STALLED"); }
            }
            System.out.printf("lesson %d %-7s learnt %d of %d, %.0f s, longest %.0f%s%n", k + 1, KIND[kind], well, tries, sum, most, kind == 0 || v.length > 3 ? seen : "");
        }
        System.exit(bad ? 1 : 0);
    }
}
