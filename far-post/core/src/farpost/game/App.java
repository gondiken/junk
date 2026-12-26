package farpost.game;

import farpost.Platform;
import farpost.Rng;
import farpost.U;
import farpost.gfx.Font;
import farpost.gfx.Gl;
import farpost.gfx.Look;
import farpost.gfx.World;
import farpost.sim.Kick;

/** The whole game: one of these lives as long as the program does. */
public final class App {
    /** What stands behind the menus. */
    static final int RELAXED = 0, HAPPY = 1, WITH_PRIZE = 2, RIVAL = 3, BALL = 4, GLOVES = 5, BOOTS = 6, VIEW = 7, FACE = 8, BEATEN = 9;

    final Platform os;
    final Save save;
    final Rng rng = new Rng(System.nanoTime());
    private Gl gl;
    World world;
    Ui ui;
    final Menus menus = new Menus(this);
    Play play;
    Cup cup;
    boolean paused;
    float fade = 1;
    private int pw = 720, ph = 1560;
    private float cutTop, cutBottom, clock;
    private int scene = RELAXED, sceneOf;
    private final Kick still = new Kick(1);
    private boolean cutTo = true;
    private float turn;
    private int uiFinger = -1, detail = 2;
    private boolean first;
    /** Leaves everything but the pitch out, for taking pictures. */
    public boolean bare;

    public App(Platform os) {
        this.os = os;
        save = new Save(os);
        first = save.fresh;
        still.hasKeeper = false; still.cloth = true; still.setup(0, 12, 0);
        cup = save.cup.length() > 0 ? Cup.read(save.cup) : null;
    }

    /** Builds everything that lives in graphics memory. Called again if the phone takes that memory away. */
    public void attach(Gl gl) {
        this.gl = gl;
        Font f = new Font(gl, os);
        ui = new Ui(gl, f);
        ui.d.picture(os.asset("pictures.dat"), 1008, 1520);
        int old = world == null ? save.place : world.place.id;
        world = new World(gl, f, os);
        weigh(); ui.d.noise = world.noise;
        world.visit(old);
        ui.size(pw, ph, cutTop, cutBottom);
        cutTo = true;
        if (play != null) { play.dress(); play.cancel(); } else scene(scene);
    }

    public void resize(int w, int h, float cutTop, float cutBottom) {
        pw = w; ph = h; this.cutTop = cutTop; this.cutBottom = cutBottom;
        ui.size(w, h, cutTop, cutBottom);
        cutTo = true;
    }

    /** For a phone that cannot keep up: a coarser picture under the grains and fewer loose ones first. False when there is nothing left to leave out. */
    public boolean lighter() { if (detail == 0) return false; detail--; weigh(); return true; }
    private void weigh() { world.fine = detail == 2 ? 1 : detail == 1 ? 0.8f : 0.66f; world.powder.plenty = detail == 2 ? 1 : detail == 1 ? 0.6f : 0.35f; }

    /** Going to or coming back from the background. */
    public void focus(boolean on) {
        if (on) return;
        if (play != null) { play.cancel(); if (play.stage != Play.DONE) paused = true; }
        ui.cancel(); uiFinger = -1;
        save.write();
    }

    // ------------------------------------------------------------------ fingers, in pixels; t in seconds

    private boolean playing() { return play != null && !paused && play.stage != Play.DONE; }

    public void down(int id, float x, float y, float t) {
        float ux = x / pw * ui.w, uy = y / ph * ui.h;
        // Buttons first; anywhere else on a pitch is for the ball.
        if (uiFinger < 0 && (!playing() || play.owns(ui, ux, uy))) { uiFinger = id; ui.press(ux, uy); }
        else if (playing()) play.down(id, x / pw, y / ph, t);
    }
    public void move(int id, float x, float y, float t) {
        if (id == uiFinger) ui.move(x / pw * ui.w, y / ph * ui.h);
        else if (playing()) play.move(id, x / pw, y / ph, t);
    }
    public void up(int id, float x, float y, float t) {
        if (id == uiFinger) { ui.release(x / pw * ui.w, y / ph * ui.h); uiFinger = -1; }
        else if (playing()) play.up(id, x / pw, y / ph, t);
    }
    public void cancelTouches() { ui.cancel(); uiFinger = -1; if (play != null) play.cancel(); }
    public void back() {
        if (play != null) { if (paused) paused = false; else play.back(); }
        else menus.back();
        ui.consume();
    }

    // ------------------------------------------------------------------ a frame

    public void frame(float dt) {
        dt = Math.min(dt, 0.1f);
        clock += dt;
        // A new player starts with a ball at their feet, not with a menu.
        if (first) { first = false; if (play == null) duel(0, false); }
        Ui.tone(world.tone); ui.begin(dt); menus.use(ui);
        gl.viewport(pw, ph);
        { int q = world.tone.paper; gl.clear((q >> 16 & 255) / 255f, (q >> 8 & 255) / 255f, (q & 255) / 255f); }
        Play p = play;
        if (p != null && p.stage != Play.DONE) p.frame(paused ? 0 : dt, !paused, pw, ph);
        else menuScene(dt);
        if (bare) { }
        else if (p != null) { p.hud(ui, dt); ui.enabled = true; if (paused && play != null) menus.paused(); }
        else menus.draw(dt);
        if (fade > 0) { fade = Math.max(0, fade - dt * 4.5f); ui.veil(U.mix(world.tone.paper, world.tone.sky, 0.35f), fade); }
        ui.end();
        ambience(dt);
    }

    private int tune = -1; private float tuneT; private boolean wasOn = true;
    private void ambience(float dt) {
        boolean on = play != null && play.stage != Play.DONE;
        float s = save.sound / 10f, q = on ? 1 : 0.5f;
        os.loop(0, s * q * 0.55f * world.place.crowd * (1 + 0.5f * Math.min(1, world.cheer)));
        // A tune is played twice through at most, and coming back from the pitch always brings another one.
        float m = save.music / 10f;
        if (on != wasOn || !on && (tuneT += dt) > 2 * Sfx.LASTS[Math.max(0, tune)]) { if (!on) tune = (tune + 1) % Sfx.TUNES.length; tuneT = 0; wasOn = on; }
        for (int i = 0; i < Sfx.TUNES.length; i++) os.loop(Sfx.TUNES[i], !on && i == tune ? m * 0.62f : 0);
        os.loop(Sfx.BEAT, on ? m * 0.34f : 0);
        os.loop(2, s * q * 0.55f * world.place.birds);
        os.loop(3, s * q * 0.6f * world.place.waves);
    }

    private int takes;
    void sfx(int id, float v, float pitch, float pan) { float s = v * save.sound / 10f; if (s > 0.005f) os.sound(Sfx.take(id, takes++), Math.min(1, s), pitch, pan); }
    void tap() { sfx(Sfx.TAP, 0.5f, 1, 0); buzz(6, 40); }
    void buzz(int ms, int strength) { if (save.buzz) os.vibrate(ms, strength); }

    // ------------------------------------------------------------------ starting and stopping

    private long seed() { return rng.next() ^ System.nanoTime(); }
    private void start(Play p) {
        play = p; paused = false;
        p.seed0 = rng.next() >>> 8;
        ui.consume();
        p.enter();
    }
    void duel(int r, boolean inCup) { start(new Play(this, Play.DUEL, inCup ? cup.place() : Rival.ALL[r].place, Rival.ALL[r], inCup, seed())); }
    void piece(int n) { Play p = new Play(this, Play.PIECE, n / Pieces.PER, null, false, seed()); p.piece = n; start(p); }
    void targets(int place) { start(new Play(this, Play.TARGETS, place, null, false, seed())); }
    void practise(boolean goal) { start(new Play(this, goal ? Play.SAVES : Play.FREE, save.place, null, false, seed())); }

    /** Back from the pitch to the menu it was started from. */
    void leave() {
        play = null; paused = false; fade = 0.8f;
        ui.consume();
        save.write();
        menus.returned();
    }

    void cupPlayed(boolean won) {
        cup.played(won);
        if (cup.champion == -1) { save.cups[cup.id] = true; save.cupWins[cup.id]++; }
        save.cup = cup.over() ? "" : cup.write();
    }

    // ------------------------------------------------------------------ the scene behind the menus

    void ball() { save.wears(Gear.BALL).on(world); }

    void scene(int s) { scene(s, 0); }
    void scene(int s, int of) {
        if (scene != s || sceneOf != of) turn = 0;
        scene = s; sceneOf = of;
        world.hideAll(); world.clearTrail(); world.markA = world.spotA = 0; world.showBall = world.showNet = true;
        ball();
        still.setup(s == BALL ? 0 : 0.55f, s == BALL ? 12 : 12.25f, 0);
        still.wallX = new float[0]; still.wallZ = new float[0];
        world.kicker.look = s == RIVAL ? Rival.ALL[of].look : save.me(s == GLOVES);
    }
    /** Tries something on without putting it on for good. */
    void tryOn(Gear g) {
        Look l = save.me(g.kind == Gear.GLOVES);
        g.wear(l);
        world.kicker.look = l;
        if (g.kind == Gear.BALL) g.on(world);
    }
    void visit(int place) { if (world.place.id != place) { world.visit(place); cutTo = true; fade = Math.max(fade, 0.6f); } }

    private void menuScene(float dt) {
        World w = world;
        turn += dt;
        still.advance(dt);
        float asp = pw / (float) ph, half = Math.max(0.165f, 0.36f * asp);
        if (scene == VIEW) { w.kicker.on = false; w.showBall = true; w.frameShot(U.sin(clock * 0.12f) * 3, 19, asp, 0); w.cam.wy = 3.2f; }
        else if (scene == BALL) {
            w.kicker.on = false;
            still.ball.y = 0.11f; w.spin(0.25f, 1.1f, 0, dt);
            w.cam.want(0.10f, 0.46f, 13.25f, 0, 0.20f, 12, half * 1.5f);
        } else {
            float sway = (scene == RELAXED || scene == RIVAL ? 0.06f : 0.22f) * U.sin(turn * 0.5f), h = scene == RIVAL ? -0.12f : 0.16f;
            w.portrait(w.kicker, 0, 12, h + sway + (scene == BOOTS ? 0.5f : 0), dt, scene == HAPPY || scene == WITH_PRIZE ? 1 : scene == BEATEN ? 4 : scene == GLOVES ? 2 : scene == BOOTS || scene == FACE ? 3 : 0, still.ball);
            if (scene == BOOTS) w.cam.want(0.5f, 0.55f, 14.0f, 0.05f, 0.26f, 12, half * 1.35f);
            else if (scene == FACE) w.cam.want(0.25f, 1.62f, 14.2f, 0, 1.45f, 12, half * 1.35f);
            else w.cam.want(0.3f, 1.35f, 17.2f, 0.06f, 0.98f, 12, half);
        }
        w.cam.wLift = menus.lift();
        if (cutTo) { w.cam.cut(); cutTo = false; } else w.cam.glide(5, dt);
        w.draw(still, dt, pw, ph);
    }

    // ------------------------------------------------------------------ for the tests, which play through the touch screen

    public String where() { return play != null ? "play" + play.mode + "." + play.stage + (paused ? "p" : "") : "menu" + menus.screen; }
    public boolean kicking() { return play != null && play.mine; }
    /** How the last kick ended, or -1. */
    public int last() { return play == null || play.stage != Play.AFTER ? -1 : play.k.result; }
    public String tally() { return Play.goals(play.me) + "/" + play.me.size() + "-" + Play.goals(play.them) + "/" + play.them.size(); }
    public boolean won() { return play.won; }
    /** Where a point in the goal is on the screen, 0 to 1. */
    public float[] goalAt(float x, float y) { float[] o = {0.5f, 0.4f}; world.project(x, y, 0, o); return o; }
    /** Once a shot is on its way: the flick, in screen widths, that would meet it. */
    public int ended() { return play == null || play.k == null || play.k.phase != farpost.sim.Kick.OVER ? -1 : play.k.result; }
    public float[] shot() {
        if (play == null || play.k.phase != Kick.FLIGHT || play.mine) return null;
        float g = 9.6f * (0.7f + 0.15f * save.touch) * ui.w / 720;
        return new float[]{-(play.k.strike.aimX - play.k.keeper.x) / g, -(play.k.strike.aimY - 1.05f) / g / 0.62f};
    }
    /** Where the ring round a coming shot is on the screen. */
    /** The side of the goal the wall leaves open: 1 right, -1 left, 0 without a wall. For tests that aim like a person who looks. */
    public int open() { if (play == null || play.k.wallX.length == 0) return 0; float m = 0; for (float v : play.k.wallX) m += v / play.k.wallX.length; float at = m * play.k.bz / Math.max(1, play.k.bz - play.k.wallZ[0]) - play.k.bx * play.k.wallZ[0] / Math.max(1, play.k.bz - play.k.wallZ[0]); return at > 0 ? -1 : 1; }
    public float[] ring() { if (play == null || play.mine || world.markA <= 0) return null; float[] o = new float[2]; world.project(world.markX, world.markY, farpost.sim.Keeper.Z, o); return o; }
    /** The keeper of the kick being played, for the tests. */
    public farpost.sim.Keeper keeper() { return play.k.keeper; }
    public int phase() { return play.k.phase; }
    /** Metres of the run-up still to go. */
    public float toKick() { return play.k.runUp() - play.k.gone; }
    /** How much the goal frame is trembling from a hit. */
    public float trembling() { return world.rang; }
    public boolean checkDuel() { return play.decided() && play.won == Play.goals(play.me) > Play.goals(play.them) && save.beaten[play.rival.id] | !play.won; }
    public String state() { return os.load("save") + (cup == null || cup.over() ? "" : cup.write()); }
    public boolean test(String what, int n) {
        if (what.equals("duel")) duel(n, false);
        else if (what.equals("cup")) { cup = new Cup(n, 5 + n); save.cup = cup.write(); save.write(); }
        else if (what.equals("cupduel")) { if (cup == null || cup.over()) return false; duel(cup.opponent(), true); }
        else if (what.equals("piece")) piece(n); else if (what.equals("targets")) targets(n); else if (what.equals("free") || what.equals("saves")) practise(what.equals("saves"));
        else if (what.equals("extra")) { duel(n, false); play.level(6); }
        else if (what.equals("win") || what.equals("lose")) { duel(n, false); play.finishAs(what.equals("win")); }
        else if (what.equals("pdone")) { piece(n); play.tries = 3; play.stage = Play.DONE; scene(HAPPY); }
        else if (what.equals("tdone")) { targets(n); play.score = 14; for (int i = 0; i < 10; i++) play.shots[i] = i % 4; play.best = true; play.stage = Play.DONE; scene(HAPPY); }
        else if (what.equals("leave") && play != null) leave();
        return true;
    }
}
