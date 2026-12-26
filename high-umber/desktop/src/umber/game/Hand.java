package umber.game;

import java.util.Random;
import umber.sim.*;

/** An imprecise finger for tests: plays the game's own touch input, with shaky, badly aimed drags. */
public final class Hand {
    final App app;
    final int w, h;
    final Random r;
    /** Aim error in metres of rock: a thumb is out by about 0.1. */
    final float miss;
    public int drags, wrong, slips;
    public Runnable frame;

    public Hand(App app, int w, int h, long seed, float miss) {
        this.app = app;
        this.w = w;
        this.h = h;
        this.miss = miss;
        r = new Random(seed);
    }

    public static boolean climbing(App a) { return a.play != null && a.screen == 2; }
    public static Climber climber(App a) { return a.play.climber; }
    public static Route route(App a) { return a.play.route; }
    public static float topped(App a) { return a.play.topped; }
    public static int ring(App a) { return a.play.ring; }
    public static int falls(App a) { return a.play.falls; }
    /** Where the view is: middle x, y and half its width. */
    public static float[] view(App a) { return new float[]{a.play.camX, a.play.camY, a.play.half}; }
    public static umber.gfx.Figure figure(App a) { return a.figure; }
    public static void begin(App a, int place, int route) { a.save.moves = 50; a.begin(place, route); }

    private float px(float x) { return ((x - app.play.camX) / app.play.half + 1) / 2 * w; }
    private float py(float y) { return (1 - (y - app.play.camY) / (app.play.half * h / w)) / 2 * h; }

    private float off() { return (float) r.nextGaussian() * miss * 0.6f; }

    /** Drags a limb to a hold. Returns whether it got there. */
    public boolean move(int limb, Hold to, float secs) {
        drags++;
        Climber c = app.play.climber;
        Climber.Limb l = c.limbs[limb];
        float ax = l.x + off(), ay = l.y + off() - 0.04f, bx = to.at(l.x) + off(), by = to.y + off(), wob = r.nextFloat() * 6;
        app.touch(App.DOWN, 0, px(ax), py(ay));
        int n = (int) (secs * 60);
        for (int i = 1; i <= n + 8; i++) {
            float t = Math.min(1, i / (float) n), s = t * t * (3 - 2 * t), bow = 4 * t * (1 - t) * 0.08f * (float) Math.sin(wob);
            app.touch(App.MOVE, 0, px(ax + (bx - ax) * s + bow), py(ay + (by - ay) * s + bow));
            frame.run();
            if (app.play == null) return false;
        }
        app.touch(App.UP, 0, px(bx), py(by));
        for (int i = 0; i < 80; i++) {
            frame.run();
            if (app.play == null || app.play.topped >= 0) return true;
            if (i % 8 == 0 && System.getProperty("trace") != null) System.out.printf("    %d state %d hand %.2f,%.2f root %.2f,%.2f body %.2f,%.2f,%.2f goal %.2f,%.2f,%.2f v %.2f,%.2f to %.2f,%.2f%s%n", i, l.state, l.x, l.y, l.rootX(), l.rootY(), c.cx, c.cy, c.turn, c.goalX, c.goalY, c.goalTurn, c.vx, c.vy, to.x, to.y, c.leaper != null ? " leap" : "");
            if (i > 8 && l.on() && c.leaper == null) break;
        }
        boolean ok = l.on() && l.hold == to;
        if (!ok) wrong++;
        return ok;
    }

    public void rest(int frames) { for (int i = 0; i < frames; i++) frame.run(); }
}
