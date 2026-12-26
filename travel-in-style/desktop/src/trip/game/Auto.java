package trip.game;

import java.util.ArrayList;
import java.util.List;
import trip.desktop.Robots;
import trip.story.Trip;

/** Plays the real game by touching the screen, as a player would. Lives in the game's package to see what is going on. */
public final class Auto {
    public final App a;
    public final Runnable frame;
    /** "best", "beginner" or "random"; how forks are taken: a bit each. */
    public String who = "beginner";
    public int ways;
    /** The gas: -1 as a sensible driver, 0 never, 1 always. */
    public int foot = -1;
    public String drove() { return a.motor.flights + " flights, " + String.format("%.1f", a.motor.aloft) + " s in the air, " + a.motor.bumps + " hard landings, rolls " + a.motor.took + " of " + a.motor.hung + ", tickets " + seen.punched.size() + ", " + a.ties + " ties"; }
    private Trip seen;
    private Object planned;
    private int[] want;
    private int tries;
    public Auto(App a, Runnable frame) { this.a = a; this.frame = frame; }

    public String at() {
        if (a.page != null) return a.page.getClass().getSimpleName();
        if (a.now == null) return "none";
        String n = a.now.getClass().getSimpleName();
        if (a.now instanceof App.Say) { App.Say s = (App.Say) a.now; return "Say " + (s.line == null || s.line.text == null ? "?" : s.line.text); }
        return n.isEmpty() ? "wait" : n;
    }
    public String kind() { String s = at(); return s.startsWith("Say") ? "Say" : s; }
    /** What holds her up, when a check finds that nothing happens. */
    public String why() { return a.motor.on + " v " + a.motor.v + " at " + a.w.travelled + " stop " + a.motor.stopAt + " beasts " + a.motor.beasts.size() + " air " + a.motor.air + (a.now instanceof App.Leap ? " up " + ((App.Leap) a.now).up + " over " + ((App.Leap) a.now).over + " buttons " + a.buttonNames() : ""); }
    public Object beat() { return a.now; }
    public Trip trip() { return a.t; }
    public World world() { return a.w; }
    public boolean ended() { return a.page instanceof App.Post; }
    /** Somebody who should be seen and has no picture: people are drawn, not loaded, so nobody can be missing any more. */
    public String missing() { return null; }
    public void start(int part) { while (a.covered()) { try { Thread.sleep(5); } catch (InterruptedException e) { } frame.run(); } a.page = null; if (part == 1 && a.save.past.isEmpty()) a.save.past = " ruth A hana B otto A "; a.beats.clear(); a.now = null; a.begin(part); }
    public boolean canResume() { return !a.save.trip.isEmpty(); }
    public int cards() { return a.save.cards.size(); }
    public void go(String p) { a.page = p.equals("menu") ? a.new Menu() : p.equals("album") ? a.new Album(null) : p.equals("tips") ? a.new Tips(null) : null; }

    /** Reads as fast as it can. */
    public boolean hurry;
    void run(int n) { for (int i = 0; i < n; i++) frame.run(); }
    private boolean gas;
    private void gas(boolean on) { if (on == gas) return; gas = on; a.touch(on ? App.DOWN : App.UP, 0, 400 * a.ink.k, 1200 * a.ink.k); }
    public void tap(float x, float y) { gas(false); float k = a.ink.k; a.touch(App.DOWN, 0, x * k, y * k); run(3); a.touch(App.UP, 0, x * k, y * k); run(2); }
    public void drag(float x0, float y0, float x1, float y1) {
        float k = a.ink.k; gas(false);
        a.touch(App.DOWN, 0, x0 * k, y0 * k); run(2);
        for (int i = 1; i <= 14; i++) { a.touch(App.MOVE, 0, (x0 + (x1 - x0) * i / 14) * k, (y0 + (y1 - y0) * i / 14) * k); run(1); }
        run(3); a.touch(App.UP, 0, x1 * k, y1 * k); run(20);
    }
    public boolean press(String n) { float[] p = a.button(n); if (p == null) return false; tap(p[0] / a.ink.k, p[1] / a.ink.k); return true; }
    private float x(World.Body b) { return sx(a.w.footX(b)); }
    /** From the place in the picture to the one on the screen. */
    private float sx(float x) { return x * a.w.zoom + a.w.camX(); }
    private float sy(float y) { return y * a.w.zoom + a.w.camY(); }
    private float y(World.Body b) { return sy(a.w.footY(b) - 175); }

    /** One sensible touch for whatever is on the screen; then a moment goes by. */
    public void act() {
        App.Beat b = a.now; if (a.t != null) seen = a.t;
        // At the wheel: gas between the talks, and all the way to a jump; the horn when somebody is in the way.
        boolean fly = b instanceof App.Leap && ((App.Leap) b).up, talk = b instanceof App.Say && !((App.Say) b).asking;
        gas(foot >= 0 ? (foot == 1 || foot == 2 && !a.motor.air) && a.page == null && a.motor.on && !fly && !(b instanceof App.Say && ((App.Say) b).asking) : a.page == null && a.motor.on && !fly && !(b instanceof App.Say) && b != null && !who.equals("random"));
        if (a.page == null && a.motor.on && !fly) for (Motor.Beast q : a.motor.beasts) if (!q.off && q.x > a.w.travelled + 900 && q.x - a.w.travelled < 1700) { gas(false); press("toot"); run(4); return; }
        if (b instanceof App.Leap && !fly || a.motor.on && talk) { run(8); return; }
        if (a.page != null || b == null || b.done) { run(3); return; }
        if (b instanceof App.Seats) { seats((App.Seats) b); return; }
        if (b instanceof App.Pick) { pick((App.Pick) b); return; }
        if (b instanceof App.Fork) { if (b.age > 0.5f) press("way" + (ways >> (((App.Fork) b).to / 2) & 1)); run(20); return; }
        if (b instanceof App.Say) {
            App.Say s = (App.Say) b;
            if (s.asking) { run(20); float[] p = s.press(); if (p != null) tap(p[0], p[1]); }
            else { run(hurry ? 22 : 40 + s.letters() * 2); if (hurry && a.now == b) { tap(500, 900); run(8); } if (a.now == b) tap(500, 900); }
            return;
        }
        float[] p = b.press();
        if (p == null) { run(6); return; }
        if (p.length < 3) { run(20); tap(p[0], p[1]); return; }
        float k = a.ink.k;
        a.touch(App.DOWN, 0, p[0] * k, p[1] * k); run(1);
        for (int i = 0; i < 500 && a.now == b && !b.done; i++) { float[] q = b.press(); if (q == null) break; a.touch(App.MOVE, 0, q[0] * k, q[1] * k); run(1); }
        a.touch(App.UP, 0, p[0] * k, p[1] * k); run(1);
    }
    private Trip again(Trip t) { Trip c = Trip.read(a.story, t.write()); c.past = t.past; return c; }
    private void seats(App.Seats s) {
        Trip t = a.t;
        run(8);
        if (s.warn != null) { press("yes"); return; }
        // The first jump: a new player follows the finger.
        if (s instanceof App.Leap && s.shown() >= 0 && tries++ < 6) { int[] o = ((App.Leap) s).one(); World.Body b = a.w.body(o[0]); drag(x(b), y(b), sx(a.w.busX() + App.SX[o[2]]), sy(a.w.busY() + App.seatY(o[2]) - 170)); return; }
        if (!s.left.isEmpty()) {
            World.Body b = a.w.body(s.left.get(0));
            for (int i = Trip.SEATS - 1; i >= 0; i--) if (t.seat[i] < 0 && !t.gone(i)) { run(30); drag(x(b), y(b), sx(a.w.busX() + App.SX[i]), sy(a.w.busY() + App.seatY(i) - 170)); return; }
            for (int pass = 0; pass < 2; pass++) for (int i = 0; i < Trip.SEATS; i++) if (t.seat[i] >= 0 && (pass == 1 || t.needed(t.seat[i]) < 0) && t.done(t.seat[i]) && t.seat[i] != t.BRUNO && t.seat[i] != t.SAMI && !(t.seat[i] == t.PIA && !t.done(t.VIKTOR))) { World.Body o = a.w.body(t.seat[i]); drag(x(o), y(o), 760, a.w.road + 260); return; }
            press("horn"); return;
        }
        if (tries++ < 40 && (!who.equals("random") || t.place % 2 == 0)) for (int i = 0; i < t.things.size(); i++) for (int q = 0; q < Trip.SEATS; q++) if (t.seat[q] >= 0 && t.give(t.things.get(i), t.seat[q]) != null) {
            World.Body o = a.w.body(t.seat[q]); planned = null; drag(s.thingX(i), s.thingY(), x(o), y(o)); return;
        }
        if (planned != s) { planned = s; tries = 0; Trip c = again(t); Robots.arrangeFor(c, who); want = c.seat.clone(); }
        for (int i = 0; i < Trip.SEATS; i++) if (want[i] >= 0 && t.seat[i] != want[i]) {
            World.Body o = a.w.body(want[i]);
            if (o == null || tries++ > 60) break;
            drag(x(o), y(o), sx(a.w.busX() + App.SX[i]), sy(a.w.busY() + App.seatY(i) - 170)); return;
        }
        tries = 0; run(10); press("horn"); run(5);
    }
    private void pick(App.Pick p) {
        if (p.age < 0.6f) { run(10); return; }
        List<Integer> l = new ArrayList<Integer>();
        for (int r : a.t.seat) if (r >= 0) l.add(r);
        if (a.t.emilAboard && p.need == 2) l.add(a.t.EMIL);
        int ba = -1, bb = -1, bv = -1;
        if (p.need == 1) { for (int r : l) { Trip.Event e = a.t.together(a.t.EMIL, r); int v = 0; if (e != null && e.kind == Trip.HELP) for (trip.story.Story.Talk k : e.help) if (k.who == a.t.EMIL) v = 5; if (v > bv) { bv = v; ba = r; } } }
        else for (int x : l) for (int y : l) if (x < y) { Trip.Event e = a.t.together(x, y); int v = e == null ? 0 : e.kind == Trip.HELP ? 10 * e.help.size() : e.kind == Trip.BROTHERS ? 20 : 1; if (v > bv) { bv = v; ba = x; bb = y; } }
        if (who.equals("random") && !l.isEmpty()) { int n = l.size(), k = a.t.place * 5 + a.t.driven; ba = l.get(k % n); bb = p.need == 1 || n < 2 ? -1 : l.get((k + 1 + k % (n - 1)) % n); }
        for (int r : new int[]{ba, bb}) if (r >= 0 && !p.on.contains(r)) { World.Body o = a.w.body(r); tap(x(o), y(o)); run(15); }
        press("sit"); run(5);
    }
}
