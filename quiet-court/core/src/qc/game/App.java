package qc.game;

import qc.audio.Sound;
import qc.gfx.*;
import qc.sim.*;

/** Screens and flow. Everything here runs on the drawing thread; touches arrive through a queue. */
public final class App {
    public static final int DOWN = 0, MOVE = 1, UP = 2, CANCEL = 3;
    /** Everything on the menus is light in the evening: warm white, and the yellow of a new ball for what matters now. */
    static final int LINE = 0xFFF4E2, BALL = 0xECF25C;
    /** Letters on a bright shape. */
    static final int DARK = 0x15203A;
    /** The coach's cards: plain dark print on lamplit paper. */
    static final int PAPER = 0xFFF1D9, INK = 0x1B2338;

    enum Screen { HOME, CIRCUIT, RIVAL, PRACTICE, COACH, PLAYER, JOURNAL, SETTINGS, PLAY, RESULT }

    public final Platform os;
    public final Save save;
    public final Sound sound;
    public World world;
    /** Pixels per density-independent point. */
    public float unit = 2.6f;

    private Ui ui;
    private final Ui.Font font;
    private Shaders shaders;
    private Gl gl;
    private Screen screen = Screen.HOME;
    private Play play;
    private boolean paused;
    private float clock, screenT;
    private float fade = 1;
    private int swiped; // -1 or 1 for one frame after a sideways swipe in a menu
    private double now;
    private float insetTop, insetBottom;

    /** Guards the game state between the drawing thread and the app leaving the screen. Touches never wait for it. */
    private final Object state = new Object();

    // Touch queue
    private final float[] qx = new float[256], qy = new float[256];
    private final double[] qt = new double[256];
    private final int[] qk = new int[256], qi = new int[256];
    private int qHead, qTail;
    private boolean backAsked;

    // Menu pointer
    private float px, py, pStartY, pStartX;
    private boolean held, tapped, dragged;
    private float scroll, scrollV, scrollMax;

    private int venue, rivalId, tab;
    private int cupRound = -1;
    private final int[] cup = new int[3];
    private int stepsAt = -1;
    private boolean askReset;
    private Look shownNear;
    private int shownHand;
    private float turn;
    // Result
    private boolean won, firstWin, cupWon;
    private int earned;
    private String openedLine = "";
    private final java.util.List<int[]> gained = new java.util.ArrayList<int[]>(); // set and place of each new item

    public App(Platform os, byte[] fontFile) {
        this.os = os;
        save = new Save(os);
        font = new Ui.Font(fontFile);
        sound = new Sound();
        volumes();
        venue = 0;
        for (int i = 0; i < 8; i++) if (save.open(i)) venue = i;
    }

    // ---- Device events -----------------------------------------------------------------------------------------

    /** The GL context is new; everything on the GPU has to be made again. */
    public void created(Gl g) {
        gl = g;
        shaders = new Shaders(g);
        Venue v = world == null ? Venue.ALL[venue] : world.venue;
        Figure near = world == null ? null : world.near, far = world == null ? null : world.far;
        world = new World(g, shaders, font);
        ui = new Ui(font);
        if (near == null) near = new Figure(save.look(), save.hand());
        near.lost();
        if (far != null) far.lost();
        world.near = near;
        world.far = far;
        shownNear = near.look;
        shownHand = near.hand;
        world.setVenue(v);
        if (screen != Screen.PLAY) sound.place = v.ambience;
    }

    public void resized(int w, int h) {
        world.cam.size(w, h);
    }

    public void insets(float topPx, float bottomPx) {
        insetTop = topPx;
        insetBottom = bottomPx;
    }

    /** May be called from any thread. Time is in seconds on a steady clock. */
    public synchronized void touch(int kind, int id, float x, float y, double t) {
        if (qHead - qTail >= 255) {
            if (kind == MOVE) return;
            qTail++;
        }
        int k = qHead++ & 255;
        qk[k] = kind; qi[k] = id; qx[k] = x; qy[k] = y; qt[k] = t;
    }

    public synchronized void back() {
        backAsked = true;
    }

    /** The app is leaving the screen. */
    public void background() {
        synchronized (state) {
            if (screen == Screen.PLAY && play != null && !play.done) paused = true;
            if (play != null) play.cancelTouches();
            save.flush();
        }
    }

    private void volumes() {
        float[] v = {0, 0.35f, 0.7f, 1};
        sound.effects = v[save.at("vEffects", 3, 4)];
        sound.ambience = v[save.at("vAmbience", 2, 4)];
        sound.music = v[save.at("vMusic", 1, 4)];
    }

    Look partnerLook() {
        return new Look(0xC58A60, 0x4A3226, Look.CAP, 0xF6F2E8, 0x565A66, 0x7FB2A0, false, 1.02f);
    }

    void showFigures(Look near, int hand, Look far, int farHand) {
        showNear(near, hand);
        if (world.far != null) world.far.free(gl);
        world.far = far == null ? null : new Figure(far, farHand);
    }

    private void showNear(Look near, int hand) {
        if (world.near != null) world.near.free(gl);
        world.near = new Figure(near, hand);
        shownNear = near;
        shownHand = hand;
    }

    private void go(Screen s) {
        if (s == Screen.PLAY || screen == Screen.PLAY && s != Screen.RESULT || screen == Screen.RESULT || (s == Screen.PLAYER || s == Screen.RIVAL || s == Screen.HOME) != (screen == Screen.PLAYER || screen == Screen.RIVAL || screen == Screen.HOME)) fade = 1;
        else if (s != Screen.RESULT) fade = Math.max(fade, 0.35f);
        screen = s;
        screenT = 0;
        scroll = scrollV = 0;
        askReset = false;
        if (s != Screen.PLAY && s != Screen.RESULT) {
            if (s == Screen.RIVAL) {
                Data.Rival r = Data.ALL[rivalId];
                showNear(r.look, r.hand);
            } else {
                showNear(save.look(), save.hand());
            }
            if (world.far != null) world.far.free(gl);
            world.far = null;
            world.setVenue(Venue.ALL[venue]);
            sound.place = Venue.ALL[venue].ambience;
        }
        save.flush();
    }

    // ---- Frame -------------------------------------------------------------------------------------------------

    public void frame(float dt, double time) {
        synchronized (state) {
            advance(dt, time);
        }
    }

    private void advance(float dt, double time) {
        now = time;
        dt = Math.min(dt, 0.1f);
        clock += dt;
        screenT += dt;
        tapped = false;
        swiped = 0;
        input();
        portraits();
        boolean live = screen == Screen.PLAY && play != null;
        world.finish = lighter || save.get("glow", 1) == 0 ? 1 : 2;
        if (live && !paused) {
            play.update(dt, now);
            if (play.done) finish();
        }
        if (screen == Screen.PLAY || screen == Screen.RESULT) {
            play.draw(paused ? 0 : dt);
        } else {
            showcase(dt);
        }
        ui.begin(world.cam.w, world.cam.h);
        world.lend(ui);
        ui.time = save.get("motion", 1) == 1 ? clock : 0;
        ground = ground(Venue.ALL[screen == Screen.PLAY || screen == Screen.RESULT ? play.venue.theme : venue]);
        float top = insetTop / ui.scale();
        if (!dragged && !held) {
            scroll += scrollV * dt;
            scrollV *= (float) Math.exp(-dt * 5);
        }
        scroll = Math.max(0, Math.min(scrollMax, scroll));
        ui.alpha = 1;
        switch (screen) {
            case HOME: home(top); break;
            case CIRCUIT: circuit(top); break;
            case RIVAL: rival(top); break;
            case PRACTICE: practice(top); break;
            case COACH: coach(top); break;
            case PLAYER: player(top); break;
            case JOURNAL: journal(top); break;
            case SETTINGS: settings(top); break;
            case PLAY: playing(top); break;
            default: result(top);
        }
        lay();
        if (fade > 0) {
            ui.slide = ui.dy = 0;
            float f = Math.min(1, fade);
            ui.rect(0, 0, 400, ui.h, 0, ground, f * f * (3 - 2 * f));
            fade -= dt * 3.6f;
        }
        ui.flush(gl, shaders);
    }

    private synchronized void input() {
        boolean court = screen == Screen.PLAY && !paused;
        while (qTail < qHead) {
            int k = qTail++ & 255;
            float s = world.cam.w / 400f;
            float x = qx[k] / s, y = qy[k] / s;
            if (court) {
                // The pause button is the only thing to press during play.
                if (qk[k] == DOWN && x > 340 && y < insetTop / s + 70) {
                    paused = true;
                    play.cancelTouches();
                    court = false;
                    sound.play(Sound.TAP, 0.6f, 0, 1);
                    continue;
                }
                play.touch(qk[k], qi[k], qx[k], qy[k], qt[k]);
                continue;
            }
            if (qk[k] == DOWN && !held) {
                held = true;
                dragged = false;
                pStartX = px = x;
                pStartY = py = y;
                scrollV = 0;
            } else if (qk[k] == MOVE && held) {
                if (Math.abs(y - pStartY) > 9 || Math.abs(x - pStartX) > 14) dragged = true;
                if (dragged) {
                    scroll -= y - py;
                    scrollV = -(y - py) * 45;
                }
                px = x;
                py = y;
            } else if (qk[k] == UP && held) {
                held = false;
                px = x;
                py = y;
                if (!dragged) tapped = true;
                else if (Math.abs(x - pStartX) > 55 && Math.abs(x - pStartX) > 2 * Math.abs(y - pStartY)) swiped = x > pStartX ? 1 : -1;
                dragged = false;
            } else if (qk[k] == CANCEL) {
                held = dragged = false;
            }
        }
        if (backAsked) {
            backAsked = false;
            goBack();
        }
    }

    private void goBack() {
        switch (screen) {
            case HOME: save.flush(); os.exit(); break;
            case PLAY: paused = !paused; if (play != null) play.cancelTouches(); break;
            case RESULT: afterResult(); break;
            case RIVAL: go(Screen.CIRCUIT); break;
            default: go(Screen.HOME);
        }
    }

    /** The background of the menus: the venue, with the chosen character standing in it. */
    private void showcase(float dt) {
        Camera c = world.cam;
        Figure f = world.near;
        boolean close = screen == Screen.PLAYER || screen == Screen.RIVAL;
        boolean portrait = close || screen == Screen.HOME;
        f.x = 0;
        f.z = 12;
        if (close) turn += dt * 0.35f; else turn = 0;
        float drift = (float) Math.sin(clock * 0.16f);
        if (portrait) {
            f.lookX = 0.4f * (float) Math.sin(clock * 0.3f); f.lookY = 1.7f; f.lookZ = 17;
            f.pose(null, (float) Math.PI + 0.30f + (close ? 0.35f * (float) Math.sin(turn) : 0.12f * drift), dt, clock);
            c.tanV = Math.max(0.36f, 0.23f / c.aspect());
            float sheet = close ? 0.54f : 0.44f; // share of the screen under the sheet
            c.x = 0.35f * drift;
            c.z = 12 + (close ? 5.6f : 7.1f);
            c.yaw = c.x * 0.2f;
            // Put the character in the middle of the part that stays visible.
            c.y = close ? 1.12f : 1.42f;
            c.pitch = -(float) Math.atan(sheet * 0.90f * c.tanV);
            if (!close) {
                // On short screens the character stands further off, below the name of the game.
                float squat = Math.max(0, 8.3f - 4f * c.h / c.w) / 1.2f;
                c.z += 2.6f * squat;
                c.y += 0.42f * squat;
            }
        } else {
            f.pose(null, (float) Math.PI, dt, clock);
            c.tanV = Math.max(0.52f, 0.305f / c.aspect());
            c.x = 1.1f * drift;
            c.y = 6.6f;
            c.z = 20;
            c.yaw = c.x * 0.03f;
            c.pitch = -0.36f;
        }
        Figure keep = world.near;
        if (!portrait) world.near = null;
        world.motion = save.get("motion", 1) == 1;
        world.portrait = true;
        world.begin();
        world.draw(null, 0, dt);
        world.near = keep;
    }

    // ---- Widgets -----------------------------------------------------------------------------------------------

    private boolean over(float x, float y, float w, float h) {
        return px >= x && px <= x + w && py >= y && py <= y + h;
    }

    /** On pages that scroll under a header, touches above this line belong to the header. */
    private float veil;

    private boolean hit(float x, float y, float w, float h) {
        if (!tapped || py < veil || !over(x, y, w, h) || screenT < 0.12f) return false;
        tapped = false;
        sound.play(Sound.TAP, 0.6f, 0, 1);
        return true;
    }

    /** The colour of the evening on the menus; follows the court of the place. */
    private int ground = 0x123848;

    /** A court's colour at dusk, deep enough for light letters to stand out. */
    static int ground(Venue v) {
        int c = Mesh.mix(v.court, v.tone[0], 0.38f);
        for (int i = 0; i < 12 && light(c) > 66; i++) c = Mesh.mix(c, v.tone[0], 0.12f);
        return c;
    }

    static float light(int c) {
        return (c >> 16 & 255) * 0.3f + (c >> 8 & 255) * 0.59f + (c & 255) * 0.11f;
    }

    /** A filled shape of light; thin ones become fine glowing lines. */
    static void block(Ui ui, float x, float y, float w, float h, int c, float a) {
        ui.lit = a > 0.7f;
        float t = Math.min(w, h), f = t * 0.6f;
        if (t > 5) ui.rect(x, y, w, h, Math.min(3, t * 0.3f), c, a);
        else if (w < h) ui.rect(x + (w - f) / 2, y, f, h, 0, c, a);
        else ui.rect(x, y + (h - f) / 2, w, f, 0, c, a);
        ui.lit = false;
    }

    /** The outline of a box in the same light. */
    static void box(Ui ui, float x, float y, float w, float h, float t, int c, float a) {
        block(ui, x, y, w, t, c, a);
        block(ui, x, y + h - t, w, t, c, a);
        block(ui, x, y + t * 0.2f, t, h - t * 0.4f, c, a);
        block(ui, x + w - t, y + t * 0.2f, t, h - t * 0.4f, c, a);
    }

    /** Lettering that glows. */
    static void shine(Ui ui, String t, float x, float y, float size, float align, int c, float a) {
        ui.lit = true;
        ui.text(t, x, y, size, align, c, a, true);
        ui.lit = false;
    }

    /** The main thing to press on a screen: a broad stroke of light with dark letters on it. */
    private boolean button(float x, float y, float w, float h, String s) {
        boolean down = held && !dragged && over(x, y + ui.dy, w, h);
        ui.sweep(x, y, w, h, down ? BALL : LINE, 1);
        ui.text(s, x + w / 2, y + h / 2, h > 60 ? 34 : h > 50 ? 27 : 21, 0.5f, DARK, 1, true);
        return hit(x, y + ui.dy, w, h);
    }

    /** A quieter choice: words with a line painted under them. */
    private boolean link(float x, float y, String t) {
        float w = ui.width(t, 15, true);
        boolean down = held && !dragged && over(x - w / 2 - 20, y + ui.dy - 22, w + 40, 44);
        ui.text(t, x, y, 15, 0.5f, down ? BALL : LINE, 1, true);
        block(ui, x - w / 2, y + 11, w, 1.6f, down ? BALL : LINE, 0.8f);
        return hit(x - w / 2 - 24, y + ui.dy - 24, w + 48, 48);
    }

    /** Lays the ground over part of the screen. Its grain scrolls with the page and the leaf shadows stay. */
    private void ground(float y, float h) {
        ui.surface(0, y, 400, h, ground, scroll);
    }

    /** The lower part of a screen: a piece of court that slides up, edged by its baseline. */
    private void sheet(float y) {
        float q = Math.max(0, 1 - screenT * 4.2f);
        ui.slide = 70 * q * q * q;
        ui.surface(0, y, 400, ui.h - y + 80, ground, 0);
        block(ui, 0, y, 400, 5, LINE, 1);
    }

    private boolean header(float top, String title) {
        ground(-20, top + 82);
        block(ui, 0, top + 58, 400, 4, LINE, 1);
        shine(ui, title, 58, top + 31, 30, 0, LINE, 1);
        return backButton(top);
    }

    private boolean backButton(float top) {
        arrow(26, top + 31, -1);
        return hit(4, top + 2, 60, 58);
    }

    /** A large painted chevron, for going back or turning a page. */
    private void arrow(float x, float y, int dir) {
        ui.soft(x - 8, y - 8, 16, 16, 8, ground, 0.75f, 22);
        ui.lit = true;
        ui.line(x - dir * 5, y - 10, x + dir * 5, y, 3.6f, LINE, 1);
        ui.line(x + dir * 5, y, x - dir * 5, y + 10, 3.6f, LINE, 1);
        ui.lit = false;
    }

    private void chevron(float x, float y, int dir, int c) {
        ui.line(x - dir * 1, y - 6, x + dir * 5, y, 2.6f, c, 1);
        ui.line(x + dir * 5, y, x - dir * 1, y + 6, 2.6f, c, 1);
    }

    private void check(float x, float y, int c) {
        ui.line(x - 5, y, x - 1.5f, y + 4, 2.6f, c, 1);
        ui.line(x - 1.5f, y + 4, x + 5.5f, y - 4.5f, 2.6f, c, 1);
    }

    /** A row of choices between painted lines; returns the new choice. */
    private int choose(float x, float y, float w, float h, String[] names, int at) {
        float cw = w / names.length;
        for (int i = 0; i < names.length; i++) {
            if (i == at) ui.rect(x + i * cw, y, cw, h, 0, LINE, 1);
            else if (i > 0 && i - 1 != at) block(ui, x + i * cw - 0.7f, y, 1.4f, h, LINE, 0.55f);
            ui.text(names[i], x + (i + 0.5f) * cw, y + h / 2, 14, 0.5f, i == at ? DARK : LINE, 1, true);
            if (hit(x + i * cw, y + ui.dy, cw, h)) at = i;
        }
        box(ui, x, y, w, h, 1.4f, LINE, 0.55f);
        return at;
    }

    private void bar(float x, float y, float w, float v, int c) {
        ui.rect(x, y - 0.6f, w, 1.2f, 0, LINE, 0.45f);
        block(ui, x, y - 3, Math.max(3, w * v), 6, c, 1);
    }

    // ---- Things and people on the menus ------------------------------------------------------------------------

    private static final class Thing {
        int kind;
        Look look;
        Data.Ball ball;
        float x, y, size, turn, a;
    }

    private final java.util.List<Thing> things = new java.util.ArrayList<Thing>();

    /** Puts an item on the page, to be drawn by the next call of lay. */
    private void picture(int set, Data.Item it, float x, float y, float size, float a) {
        if (y + ui.dy < -size || y + ui.dy > ui.h + size) return;
        Thing t = new Thing();
        t.kind = set;
        t.look = save.look();
        t.x = x; t.y = y + ui.dy; t.size = size; t.a = a;
        t.turn = set == 0 ? 0.82f : set == 1 ? 0.5f : 0;
        if (set == 0) {
            t.look.racket = it.color;
            t.look.racketTip = it.color2;
        } else if (set == 1) t.look.strings = it.color;
        else if (set == 2) t.look.shoe = it.color;
        else if (set == 4) t.ball = (Data.Ball) it;
        else if (it == Data.KITS[0]) save.plain(t.look);
        else Save.wear(t.look, (Data.Kit) it);
        things.add(t);
    }

    /** Draws what has been collected so far, then the items on top of it. */
    private void lay() {
        ui.flush(gl, shaders);
        float dy = ui.dy;
        ui.dy = 0;
        for (Thing t : things) {
            if (t.ball != null) world.itemBall(t.ball.a, t.ball.b, t.ball.seam);
            world.item(ui, t.kind, t.look, t.x, t.y, t.size, t.turn, t.a);
        }
        ui.dy = dy;
        things.clear();
    }

    private static final int YOU = 40, COACH = 41;
    private int wanted = -1;
    private final Look[] wants = new Look[64];

    /** Takes one missing portrait per frame, so that no frame has to wait for more. */
    private void portraits() {
        if (wanted < 0) return;
        Look l = wants[wanted];
        world.takeFace(wanted, l, wanted >= YOU ? 0x3E6A84 : Mesh.mix(Venue.ALL[wanted / 5].tone[1], Venue.ALL[wanted / 5].tone[2], 0.30f));
        wanted = -1;
    }

    /** A small photograph of a rival, or of the player. */
    void face(Ui ui, float x, float y, float size, int id, float a) {
        Look l = id == COACH ? Lesson.look() : id == YOU ? save.look() : Data.ALL[id].look;
        ui.lit = true;
        ui.rect(x - 1.5f, y - 1.5f, size + 3, size + 3, 0, LINE, a);
        ui.lit = false;
        ui.rect(x, y, size, size, 0, 0x3E5A70, a);
        if (world.hasFace(id, l)) ui.portrait(x, y, size, size, id % 8 / 8f, id / 8 / 8f, 1 / 8f, 1 / 8f, a);
        else {
            wants[id] = l;
            wanted = id;
        }
    }

    void coachFace(Ui ui, float x, float y, float size, float a) {
        face(ui, x, y, size, COACH, a);
    }

    void you(Ui ui, float x, float y, float size, float a) {
        face(ui, x, y, size, YOU, a);
    }

    // ---- Home --------------------------------------------------------------------------------------------------

    private int next() {
        for (int v = 0; v < 8; v++) if (save.open(v)) for (int i = 0; i < 5; i++) if (!save.beaten(v * 5 + i)) return v * 5 + i;
        return -1;
    }

    /** The name of the game, drawn in the air with a racket, with the player's own ball for the dot of the "i". */
    private void logo(float y) {
        ui.soft(-60, -90, 520, y + 190, 0, ground, 0.55f, 60);
        float[] dot = Logo.draw(ui, y, Math.min(1, screenT * 1.3f + (logoSeen ? 1 : 0)));
        if (screenT > 1) logoSeen = true;
        picture(4, Data.BALLS[save.pick("ball", Data.BALLS)], dot[0], dot[1], 27, 1);
    }

    private boolean logoSeen;

    /** Set when the phone cannot keep up; the light around bright things is the first thing to go. */
    public volatile boolean lighter;

    private void home(float top) {
        logo(top + 40);
        float bottom = insetBottom / ui.scale();
        float y = ui.h - bottom - 342;
        ui.flashes = true;
        sheet(y);
        ui.flashes = false;
        int n = next(), due = lessonDue();
        boolean fresh = save.get("steps", 0) == 0;
        String line = fresh ? "A few easy balls to learn the swipe" : n < 0 ? "Everyone beaten. Play whoever you like." : (due >= 0 ? "Next: a short lesson, then " : "Next: ") + Data.ALL[n].name + " at " + Venue.ALL[n / 5].name;
        if (button(24, y + 26, 352, 66, "Play")) {
            if (fresh) steps(0);
            else if (n < 0) go(Screen.CIRCUIT);
            else {
                venue = n / 5;
                rivalId = n;
                go(Screen.RIVAL);
            }
            return;
        }
        ui.text(line, 200, y + 110, 14.5f, 0.5f, LINE, 0.95f, false);
        // Six boxes, painted like service boxes
        int pts = save.get("points", 0), longest = save.get("longest", 0), learnt = learnt();
        String[] a = {"Circuit", "Coach", "Practice", "Player", "Journal", "Settings"};
        String[] b = {save.beatenTotal() + " of 40 beaten", learnt == 0 ? "Learn what wins points" : learnt + " of " + Lesson.COUNT + " lessons learnt", "Free rally and drills",
            pts > 0 ? pts + (pts == 1 ? " point to train" : " points to train") : "Style, training, gear", longest > 0 ? "Longest rally " + longest : "Your story so far", "Help, pace and sound"};
        Screen[] to = {Screen.CIRCUIT, Screen.COACH, Screen.PRACTICE, Screen.PLAYER, Screen.JOURNAL, Screen.SETTINGS};
        float x0 = 24, y0 = y + 130, w = 176, h = 65;
        for (int i = 0; i < 6; i++) {
            float x = x0 + i % 2 * w, yy = y0 + i / 2 * h;
            boolean down = held && !dragged && over(x, yy, w, h), gold = i == 3 && pts > 0;
            if (down) block(ui, x, yy, w, h, BALL, 1);
            shine(ui, a[i], x + 14, yy + 24, 24, 0, down ? DARK : LINE, 1);
            ui.text(b[i], x + 14, yy + 46, 13, 0, down ? DARK : gold ? BALL : LINE, gold ? 1 : 0.9f, false);
        }
        box(ui, x0, y0, 2 * w, 3 * h, 3, LINE, 1);
        block(ui, x0 + w - 1.5f, y0, 3, 3 * h, LINE, 1);
        for (int i = 1; i < 3; i++) block(ui, x0, y0 + i * h - 1.5f, 2 * w, 3, LINE, 1);
        for (int i = 0; i < 6; i++) if (hit(x0 + i % 2 * w, y0 + i / 2 * h, w, h)) {
            go(to[i]);
            return;
        }
    }

    // ---- The coach ---------------------------------------------------------------------------------------------

    /** The match that follows the lesson being given, or -1 when it was opened from the coach's page. */
    private int matchAfter = -1;
    private int lastAdvice = -1;
    /** The player has said no to a lesson; the next one is offered after another match. */
    private boolean skipped;

    private int learnt() {
        int n = 0;
        for (int i = 0; i < Lesson.COUNT; i++) n += save.get("learnt" + i, 0);
        return n;
    }

    /** The next lesson that would help now, at most one before each match; -1 when there is none. */
    private int lessonDue() {
        if (save.get("coach", 1) == 0 || save.get("steps", 0) == 0) return -1;
        if (skipped) return -1;
        for (int i : Lesson.ORDER) if (save.get("offered" + i, 0) == 0) return Lesson.AFTER[i] <= save.beatenTotal() ? i : -1;
        return -1;
    }

    private void lesson(int kind, int then) {
        matchAfter = then;
        save.put("offered" + kind, 1);
        start(new Play(this, new Lesson(kind), Venue.ALL[venue], 11 + kind));
    }

    private void afterLesson(boolean finished) {
        if (finished && play.lesson.got >= play.lesson.need) save.put("learnt" + play.lesson.kind, 1);
        if (matchAfter >= 0) {
            int id = matchAfter;
            matchAfter = -1;
            startMatch(id, format());
        } else go(Screen.COACH);
    }

    private static final String[][] SWIPES = {
        {"Easy swipe", "Safe. Use it most of the time."}, {"Fast swipe", "Hard. For gold balls."}, {"Long and slow", "High ball. When in trouble, or over someone at the net."},
        {"Short and slow", "Drop shot. When they are far away."}, {"Swipe down", "A cut ball. Takes the speed off a very hard one."}, {"Tap the court", "Run there. Near the net when they are far wide."}};

    private void coach(float top) {
        veil = top + 62;
        ground(0, ui.h);
        ui.dy = -scroll;
        float y = top + 78;
        int on = save.get("coach", 1);
        coachFace(ui, 24, y, 64, 1);
        ui.wrap(on == 1 ? "I show why points are won, and give a short lesson before some matches." : "I stay quiet. The lessons here still work.", 104, y + 12, 15.5f, 0, 272, LINE, 1, false);
        int c = choose(24, y + 80, 352, 38, new String[]{"Coach off", "Coach on"}, on);
        if (c != on && py > top + 62) save.put("coach", c);
        y += 138;
        int chosen = -1;
        for (int i = 0; i < Lesson.COUNT; i++) {
            if (held && !dragged && py > top + 62 && over(24, y + ui.dy, 352, 74)) ui.rect(24, y, 352, 70, 0, BALL, 1);
            else ui.rect(24, y, 352, 70, 0, PAPER, 1);
            sketch(i, 53, y + 35);
            ui.text(Lesson.NAME[i], 90, y + 18, 18.5f, 0, INK, 1, false);
            ui.wrap(Lesson.ABOUT[i], 90, y + 38, 13.5f, 0, 244, INK, 0.92f, false);
            if (save.get("learnt" + i, 0) == 1) check(355, y + 35, 0x2E7D4F); else chevron(353, y + 35, 1, INK);
            if (hit(24, y + ui.dy, 352, 72) && py > top + 62) chosen = i;
            y += 78;
        }
        y += 22;
        shine(ui, "Every swipe", 24, y, 27, 0, LINE, 1);
        y += 22;
        for (String[] q : SWIPES) {
            block(ui, 24, y, 352, 1.4f, LINE, 0.6f);
            ui.text(q[0], 24, y + 20, 16.5f, 0, BALL, 1, false);
            y += 24 + ui.wrap(q[1], 24, y + 41, 14.5f, 0, 352, LINE, 1, false) + 12;
        }
        boolean first = link(200, y + 24, "The very first steps again") && py > top + 62;
        scrollMax = Math.max(0, y + 70 - ui.h);
        ui.dy = 0;
        veil = 0;
        if (header(top, "Coach")) go(Screen.HOME);
        else if (chosen >= 0) lesson(chosen, -1);
        else if (first) steps(0);
    }

    /** What a lesson is about, seen from above: you below, the coach above, and where the ball goes. */
    private void sketch(int kind, float x, float y) {
        float w = 34, l = 28;
        ui.rect(x - w / 2, y - l, w, 2 * l, 0, ground, 1);
        box(ui, x - w / 2, y - l, w, 2 * l, 1.2f, LINE, 1);
        ui.rect(x - w / 2 - 3, y - 0.8f, w + 6, 1.6f, 0, LINE, 1);
        float[][] p = {{0, 22, 9, -22, -9, -17}, {0, 16, 0, -22, 10, -18}, {-14, 23, 0, -22, 3, -23}, {0, 18, 13, -25, -6, -6}, {0, 22, -2, -6, 11, -18}, {0, 6, 13, -21, -9, -12}, {0, 22, 0, -20, 0, 0}};
        float[] q = p[kind];
        ui.circle(x + q[2], y + q[3], 3.6f, 0xD8563A, 1);
        ui.circle(x + q[0], y + q[1], 3.6f, LINE, 1);
        if (kind == Lesson.WHICH) {
            ui.text("?", x, y + 1, 26, 0.5f, BALL, 1, true);
            return;
        }
        int c = kind == Lesson.GOLD ? Play.GOLD : BALL;
        for (int i = 1; i <= 8; i++) {
            float u = i / 8f, bow = kind == Lesson.HIGH ? 9 * 4 * u * (1 - u) : 0;
            ui.circle(x + q[0] + (q[4] - q[0]) * u + bow, y + q[1] + (q[5] - q[1]) * u, i == 8 ? 3 : 1.2f, c, 1);
        }
    }

    // ---- Circuit -----------------------------------------------------------------------------------------------

    private void circuit(float top) {
        Venue v = Venue.ALL[venue];
        boolean open = save.open(venue);
        ui.soft(-80, -80, 560, top + 210, 0, ground, 0.62f, 50);
        if (backButton(top)) {
            go(Screen.HOME);
            return;
        }
        shine(ui, v.name, 58, top + 31, 34, 0, LINE, 1);
        ui.text(v.line, 58, top + 62, 14.5f, 0, LINE, 1, false);
        ui.text(v.surface.name + " court", 58, top + 83, 14.5f, 0, LINE, 1, true);
        float bottom = insetBottom / ui.scale();
        float y = ui.h - bottom - 436;
        // The eight places as a row to turn through, just above the list
        ui.soft(40, y - 46, 320, 32, 16, ground, 0.80f, 24);
        for (int i = 0; i < 8; i++) ui.rect(107 + i * 24, y - (i == venue ? 33 : 31.5f), 18, i == venue ? 6 : 3, 0, i == venue ? BALL : LINE, i == venue ? 1 : save.open(i) ? 0.9f : 0.4f);
        if (swiped != 0 && venue - swiped >= 0 && venue - swiped < 8) {
            venue -= swiped;
            sound.play(Sound.TAP, 0.5f, 0, 1);
            go(Screen.CIRCUIT);
            return;
        }
        if (venue > 0) {
            arrow(62, y - 30, -1);
            if (hit(24, y - 62, 70, 60)) {
                venue--;
                go(Screen.CIRCUIT);
                return;
            }
        }
        if (venue < 7) {
            arrow(338, y - 30, 1);
            if (hit(306, y - 62, 70, 60)) {
                venue++;
                go(Screen.CIRCUIT);
                return;
            }
        }
        sheet(y);
        if (!open) {
            shine(ui, "Not open yet", 24, y + 50, 32, 0, LINE, 1);
            int left = 3 - save.beatenAt(venue - 1);
            ui.wrap("Beat " + left + " more at " + Venue.ALL[venue - 1].name + " to play here. If you would rather wander, all places can be opened in Settings.",
                    24, y + 90, 16, 0, 340, LINE, 0.95f, false);
            for (int i = 0; i < 5; i++) {
                face(ui, 24 + i * 73, y + 186, 60, venue * 5 + i, 1);
                ui.text(Data.ALL[venue * 5 + i].name, 54 + i * 73, y + 264, 14, 0.5f, LINE, 1, true);
            }
            return;
        }
        for (int i = 0; i < 5; i++) {
            Data.Rival r = Data.ALL[venue * 5 + i];
            float yy = y + 12 + i * 66;
            if (held && over(0, yy, 400, 64)) ui.rect(0, yy, 400, 64, 0, LINE, 0.16f);
            face(ui, 24, yy + 8, 48, venue * 5 + i, 1);
            shine(ui, r.name, 88, yy + 24, 23, 0, LINE, 1);
            ui.text(r.style.label, 88, yy + 46, 13.5f, 0, LINE, 0.9f, false);
            if (save.beaten(venue * 5 + i)) check(362, yy + 32, BALL);
            else chevron(360, yy + 32, 1, LINE);
            block(ui, 24, yy + 63, 352, 1.4f, LINE, 0.6f);
            if (hit(0, yy, 400, 64)) {
                rivalId = venue * 5 + i;
                go(Screen.RIVAL);
                return;
            }
        }
        boolean had = save.get("cup" + venue, 0) > 0;
        if (button(24, y + 348, 352, 52, had ? "Club day, won" : "Club day")) startCup();
        ui.text("Three short matches, the strongest last", 200, y + 414, 13, 0.5f, LINE, 0.9f, false);
    }



    private void startCup() {
        java.util.Random r = new java.util.Random(System.nanoTime());
        int skip = r.nextInt(5), at = 0;
        // Three of the five, meeting the strongest last.
        int skip2 = (skip + 1 + r.nextInt(4)) % 5;
        for (int i = 0; i < 5 && at < 3; i++) if (i != skip && i != skip2) cup[at++] = venue * 5 + i;
        cupRound = 0;
        startMatch(cup[0], new Score(true, 5, r.nextInt(2)));
    }

    // ---- Opponent ----------------------------------------------------------------------------------------------

    private static final String[] FORMATS = {"To 5", "To 7", "3 games", "6 games"};

    private Score format() {
        int f = save.at("format", 1, 4), first = (int) (System.nanoTime() >> 8 & 1);
        return f == 0 ? new Score(true, 5, first) : f == 1 ? new Score(true, 7, first) : new Score(false, f == 2 ? 3 : 6, first);
    }

    private void rival(float top) {
        Data.Rival r = Data.ALL[rivalId];
        if (backButton(top)) {
            go(Screen.CIRCUIT);
            return;
        }
        float bottom = insetBottom / ui.scale();
        float y = ui.h - bottom - 440;
        sheet(y);
        shine(ui, r.name, 24, y + 38, 42, 0, LINE, 1);
        ui.text(Venue.ALL[r.venue].name, 376, y + 42, 14, 1, LINE, 0.95f, false);
        ui.wrap(r.line, 24, y + 74, 15, 0, 352, LINE, 0.95f, false);
        int met = save.get("beat" + rivalId, 0);
        ui.text(r.style.label + (r.hand < 0 ? ", left-handed" : "") + (met > 0 ? ". Practising since you won." : ""), 24, y + 118, 14.5f, 0, LINE, 1, true);
        Stats me = save.stats(), it = r.stats.plus(new float[]{-0.12f, 0, 0.10f}[save.at("strength", 1, 3)] + save.practised(rivalId));
        int due = lessonDue();
        // On short screens the coach's card would hide the person; it then takes the place of the bars.
        boolean tight = due >= 0 && ui.h < 780;
        float yy0 = tight ? y + 180 : y - 70;
        if (!tight) strengths(y, r, me, it);
        int f = save.at("format", 1, 4), nf = choose(24, y + 294, 352, 38, FORMATS, f);
        save.put("format", nf);
        if (due >= 0) {
            float yy = yy0;
            ui.rect(24, yy, 352, 60, 0, PAPER, 1);
            coachFace(ui, 30, yy + 6, 48, 1);
            ui.text("First, a short lesson", 92, yy + 19, 14, 0, INK, 0.95f, false);
            ui.text(Lesson.NAME[due], 92, yy + 41, 18.5f, 0, INK, 1, false);
            ui.text("Skip", 350, yy + 30, 16, 0.5f, 0xA8402A, 1, false);
            if (hit(316, yy, 66, 60)) {
                save.put("offered" + due, 1);
                skipped = true;
                return;
            }
        }
        if (button(24, y + 350, 352, 66, "Start")) {
            cupRound = -1;
            if (due >= 0) lesson(due, rivalId); else startMatch(rivalId, format());
        }
    }

    private void strengths(float y, Data.Rival r, Stats me, Stats it) {
        ui.text("You", 124, y + 142, 13, 0, BALL, 1, true);
        ui.text(r.name, 256, y + 142, 13, 0, LINE, 1, true);
        for (int i = 0; i < Stats.N; i++) {
            float yy = y + 162 + i * 21;
            ui.text(Stats.NAMES[i], 24, yy, 14.5f, 0, LINE, 0.95f, false);
            bar(124, yy, 120, me.v[i], BALL);
            bar(256, yy, 120, it.v[i], LINE);
        }
    }

    private void startMatch(int id, Score s) {
        rivalId = id;
        skipped = false;
        Data.Rival r = Data.ALL[id];
        venue = r.venue;
        start(new Play(this, Match.PLAY, r, Venue.ALL[r.venue], s, null, System.nanoTime(), r.name));
    }

    private void start(Play p) {
        play = p;
        paused = false;
        held = dragged = false;
        go(Screen.PLAY);
    }

    // ---- Practice ----------------------------------------------------------------------------------------------

    private Screen stepsFrom = Screen.HOME;

    private void steps(int i) {
        if (i == 0) stepsFrom = screen == Screen.PRACTICE || screen == Screen.COACH ? screen : Screen.HOME;
        stepsAt = i;
        start(new Play(this, Match.DRILL, null, Venue.ALL[0], null, Drill.FIRST_STEPS[i], i + 7, "First steps " + (i + 1) + " of 3"));
    }

    private int drillAt = -1;

    private void drill(int i) {
        drillAt = i;
        start(new Play(this, Match.DRILL, null, Venue.ALL[venue], null, Drill.ALL[i], System.nanoTime(), Drill.ALL[i].name));
    }

    private void practice(float top) {
        veil = top + 62;
        ground(0, ui.h);
        ui.dy = -scroll;
        float y = top + 80;
        boolean down = held && !dragged && over(24, y + ui.dy, 352, 96);
        ui.sweep(24, y, 352, 96, down ? BALL : LINE, 1);
        ui.text("Free rally", 50, y + 30, 30, 0, DARK, 1, true);
        ui.wrap("No score and no end. A patient partner sends every ball back to you.", 50, y + 58, 14.5f, 0, 285, DARK, 1, false);
        chevron(344, y + 48, 1, DARK);
        boolean tapFree = hit(24, y + ui.dy, 352, 96) && py > top + 62;
        y += 112;
        int chosen = -1;
        for (int i = 0; i < Drill.ALL.length; i++) {
            Drill d = Drill.ALL[i];
            if (held && !dragged && py > top + 62 && over(0, y + ui.dy, 400, 92)) ui.rect(0, y, 400, 92, 0, LINE, 0.16f);
            court(d, 48, y + 46);
            shine(ui, d.name, 88, y + 27, 23, 0, LINE, 1);
            ui.wrap(d.hint, 88, y + 50, 13.5f, 0, 252, LINE, 0.95f, false);
            int best = save.get("drill" + i, 0);
            if (best > 0) {
                shine(ui, Integer.toString(best), 376, y + 38, 30, 1, BALL, 1);
                ui.text("best of 10", 376, y + 61, 12, 1, LINE, 0.9f, false);
            } else chevron(362, y + 46, 1, LINE);
            block(ui, 24, y + 91, 352, 1.4f, LINE, 0.6f);
            if (hit(0, y + ui.dy, 400, 92) && py > top + 62) chosen = i;
            y += 94;
        }
        boolean again = link(200, y + 28, "Replay first steps") && py > top + 62;
        y += 60;
        scrollMax = Math.max(0, y - ui.h + 30);
        ui.dy = 0;
        veil = 0;
        if (header(top, "Practice")) go(Screen.HOME);
        else if (tapFree) start(new Play(this, Match.FREE_RALLY, null, Venue.ALL[venue], null, null, System.nanoTime(), "Free rally"));
        else if (chosen >= 0) {
            stepsAt = -1;
            drill(chosen);
        } else if (again) steps(0);
    }

    /** A drill's court from above, with its target. */
    private void court(Drill d, float x, float y) {
        float k = 3.1f, w = 8.23f * k, l = 11.885f * k; // points per metre
        ui.rect(x - w / 2, y - l, w, 2 * l, 0, LINE, 0.14f);
        for (int i = 0; i < 2; i++) {
            float tx = d.targetX(i);
            if (i == 0 || tx != d.targetX(0)) ui.rect(x + (tx - d.hw) * k, y + (d.tz - d.hl) * k, 2 * d.hw * k, 2 * d.hl * k, 0, BALL, 1);
        }
        box(ui, x - w / 2, y - l, w, 2 * l, 1.3f, LINE, 1);
        for (int s = -1; s <= 1; s += 2) block(ui, x - w / 2, y + s * 6.4f * k - 0.6f, w, 1.2f, LINE, 1);
        block(ui, x - 0.6f, y - 6.4f * k, 1.2f, 12.8f * k, LINE, 1);
        ui.rect(x - w / 2 - 4, y - 1, w + 8, 2, 0, LINE, 1);
    }

    // ---- Player ------------------------------------------------------------------------------------------------

    private void player(float top) {
        if (backButton(top)) {
            go(Screen.HOME);
            return;
        }
        float bottom = insetBottom / ui.scale();
        float y = ui.h - bottom - 440;
        sheet(y);
        int nt = pages(y + 5, TABS, tab);
        if (nt != tab) {
            tab = nt;
            scroll = 0;
        }
        float y0 = y + 66;
        sheetTop = y;
        if (tab == 0) tabStyle(y0);
        else if (tab == 1) tabTraining(y0);
        else if (tab == 2) tabGear(y0);
        else tabLook(y0);
        Look l = save.look();
        if (!l.same(shownNear) || shownHand != save.hand()) showNear(l, save.hand());
    }

    private static final String[] TABS = {"Style", "Training", "Gear", "Look"};
    private float sheetTop;

    /** Large tabs; the open one is lit. */
    private int pages(float y, String[] names, int at) {
        for (int i = 0; i < names.length; i++) {
            if (i == at) block(ui, i * 100, y, 100, 44, LINE, 1);
            else {
                if (i > 0 && i - 1 != at) block(ui, i * 100 - 1, y, 2, 44, LINE, 1);
            }
            ui.text(names[i], i * 100 + 50, y + 22, 20, 0.5f, i == at ? DARK : LINE, 1, true);
        }
        block(ui, 0, y + 44, 400, 3, LINE, 1);
        for (int i = 0; i < names.length; i++) if (hit(i * 100, y, 100, 48)) at = i;
        return at;
    }

    private void tabStyle(float y) {
        int at = save.at("kind", 0, 8);
        scrollMax = 0;
        float w = 176, h = 45;
        for (int i = 0; i < 8; i++) {
            float x = 24 + i % 2 * w, yy = y + 2 + i / 2 * h;
            if (i == at) block(ui, x, yy, w, h, LINE, 1);
            ui.text(Data.KINDS[i].name, x + 14, yy + h / 2, 19, 0, i == at ? DARK : LINE, 1, true);
            if (hit(x, yy, w, h)) save.put("kind", i);
        }
        box(ui, 24, y + 2, 2 * w, 4 * h, 2, LINE, 1);
        block(ui, 24 + w - 1, y + 2, 2, 4 * h, LINE, 1);
        for (int i = 1; i < 4; i++) block(ui, 24, y + 1 + i * h, 2 * w, 2, LINE, 1);
        ui.text(Data.KINDS[at].line, 24, y + 206, 15, 0, LINE, 1, true);
        Stats s = save.stats();
        for (int i = 0; i < 6; i++) {
            float yy = y + 232 + i * 20;
            ui.text(Stats.NAMES[i], 24, yy, 14, 0, LINE, 0.95f, false);
            bar(124, yy, 252, s.v[i], BALL);
        }
        ui.text("Change this whenever you like. Your training stays.", 24, y + 358, 13, 0, LINE, 0.9f, false);
    }

    /** A practice point: a small ball with its seam. */
    private void coin(float x, float y, float r, float a, boolean onPaint) {
        if (onPaint) ui.circle(x, y, r + 1, DARK, a);
        ui.circle(x, y, r, BALL, a);
        ui.line(x - r * 0.55f, y - r * 0.62f, x - r * 0.25f, y, 1.1f, 0xFFFFFF, a);
        ui.line(x - r * 0.25f, y, x - r * 0.55f, y + r * 0.62f, 1.1f, 0xFFFFFF, a);
        ui.line(x + r * 0.55f, y - r * 0.62f, x + r * 0.25f, y, 1.1f, 0xFFFFFF, a);
        ui.line(x + r * 0.25f, y, x + r * 0.55f, y + r * 0.62f, 1.1f, 0xFFFFFF, a);
    }

    private void tabTraining(float y) {
        scrollMax = 0;
        int pts = save.get("points", 0);
        shine(ui, pts == 1 ? "1 practice point" : pts + " practice points", 24, y + 14, 25, 0, pts > 0 ? BALL : LINE, 1);
        for (int i = 0; i < Math.min(pts, 21); i++) coin(31 + i * 16.8f, y + 43, 6, 1, false);
        if (pts == 0) ui.text("Every finished match gives one, win or lose.", 24, y + 41, 14, 0, LINE, 0.95f, false);
        for (int i = 0; i < 6; i++) {
            float yy = y + 74 + i * 44;
            int lv = save.level(i), cost = Save.cost(lv);
            ui.text(Stats.NAMES[i], 24, yy + 11, 15.5f, 0, LINE, 1, true);
            // Ten boxes to fill in, like a score card
            for (int k = 0; k < 10; k++) {
                if (k < lv) block(ui, 24 + k * 26, yy + 22, 22, 10, BALL, 1);
                else box(ui, 24 + k * 26, yy + 22, 22, 10, 1.2f, LINE, 0.6f);
            }
            boolean can = lv < 10 && pts >= cost;
            if (lv >= 10) ui.text("Full", 344, yy + 20, 15, 0.5f, LINE, 1, true);
            else {
                // What it costs is shown in balls, like the ones at the top
                if (can) block(ui, 312, yy + 3, 64, 34, LINE, 1); else box(ui, 312, yy + 3, 64, 34, 1.4f, LINE, 0.45f);
                int c = can ? DARK : LINE;
                float cx = 344 - cost * 7;
                ui.rect(cx - 9, yy + 18.6f, 13, 2.8f, 0, c, can ? 1 : 0.6f);
                ui.rect(cx - 3.9f, yy + 13.5f, 2.8f, 13, 0, c, can ? 1 : 0.6f);
                for (int k = 0; k < cost; k++) coin(cx + 15 + k * 15, yy + 20, 6, can ? 1 : 0.5f, can);
                if (can && hit(304, yy, 82, 42)) {
                    save.put("lv" + i, lv + 1);
                    save.add("points", -cost);
                    pts -= cost;
                    sound.play(Sound.TARGET, 0.6f, 0, 1);
                }
            }
        }
        if (link(200, y + 352, "Start training again")) {
            int back = 0;
            for (int i = 0; i < 6; i++) {
                for (int k = 0; k < save.level(i); k++) back += Save.cost(k);
                save.put("lv" + i, 0);
            }
            save.add("points", back);
        }
    }

    private static final String[] GEAR = {"racket", "string", "shoe", "kit", "ball"};
    private static final Data.Item[][] SETS = {Data.RACKETS, Data.STRINGS, Data.SHOES, Data.KITS, Data.BALLS};
    private int gearTab;

    /** What still has to happen before an item is earned. */
    private String earn(Data.Item it) {
        if (it.how == Data.CLUB) return "Win the club day at " + Venue.ALL[it.wins].name;
        int left = it.wins - save.progress(it);
        return it.how == Data.PEOPLE ? "Beat " + left + " more " + (left == 1 ? "person" : "people") : "Win " + left + " more " + (left == 1 ? "match" : "matches");
    }

    /** Places in a set, the earned ones first and then by how soon the rest can be earned. */
    private Integer[] order(final Data.Item[] set) {
        Integer[] o = new Integer[set.length];
        for (int i = 0; i < o.length; i++) o[i] = i;
        java.util.Arrays.sort(o, new java.util.Comparator<Integer>() {
            public int compare(Integer a, Integer b) {
                return rank(set[a]) - rank(set[b]);
            }

            private int rank(Data.Item it) {
                return (save.has(it) ? 0 : 1000) + (it.how == Data.CLUB ? 4 + it.wins * 6 : it.wins);
            }
        });
        return o;
    }

    private void tabGear(float y) {
        String key = GEAR[gearTab];
        Data.Item[] items = SETS[gearTab];
        int at = save.pick(key, items);
        float listTop = y + 40, row = 92;
        ui.dy = -scroll;
        float yy = listTop + 2;
        for (int i : order(items)) {
            Data.Item it = items[i];
            boolean ok = save.has(it), on = i == at;
            float sy = yy + ui.dy;
            if (sy > listTop - row && sy < ui.h) {
                if (on) box(ui, 6, yy + 4, 388, row - 10, 3, BALL, 1);
                else if (ok && held && !dragged && py > listTop && over(0, sy, 400, row)) ui.rect(0, yy, 400, row, 0, LINE, 0.16f);
                picture(gearTab, it, 58 + (gearTab == 0 ? 3 : 0), yy + row / 2 - 1, gearTab == 4 ? 52 : gearTab == 2 ? 70 : gearTab == 3 ? 80 : gearTab == 0 ? 96 : 68, ok ? 1 : 0.38f);
                ui.text(it.name, 126, yy + 23, 20, 0, LINE, ok ? 1 : 0.75f, true);
                if (ok) {
                    ui.text(it.line, 126, yy + 45, 13.5f, 0, LINE, 0.95f, false);
                    float x = 126;
                    for (int k = 0; k < 6; k++) {
                        int v = Math.round(it.d[k] * 100);
                        if (v == 0) continue;
                        String t = (v > 0 ? "+" : "\u2013") + Math.abs(v) + " " + Stats.NAMES[k].toLowerCase(java.util.Locale.ROOT);
                        if (x + ui.width(t, 13, true) > 380) break;
                        ui.text(t, x, yy + 66, 13, 0, v > 0 ? BALL : LINE, v > 0 ? 1 : 0.85f, true);
                        x += ui.width(t, 13, true) + 10;
                    }
                    if (on) check(368, yy + 24, BALL);
                } else {
                    ui.text(earn(it), 126, yy + 45, 13.5f, 0, LINE, 0.95f, false);
                    if (it.how != Data.CLUB) bar(126, yy + 65, 200, save.progress(it) / (float) it.wins, BALL);
                }
                block(ui, 24, yy + row - 2, 352, 1.4f, LINE, 0.6f);
            }
            if (ok && py > listTop && hit(0, sy, 400, row)) save.put(key, i);
            yy += row;
        }
        ui.dy = 0;
        scrollMax = Math.max(0, yy - ui.h + 20);
        // The tabs lie over the list
        lay();
        ui.surface(0, sheetTop, 400, listTop - sheetTop, ground, 0);
        block(ui, 0, sheetTop, 400, 5, LINE, 1);
        pages(sheetTop + 5, TABS, tab);
        int ng = choose(24, y - 6, 352, 36, new String[]{"Racket", "String", "Shoes", "Outfit", "Ball"}, gearTab);
        block(ui, 0, listTop - 2, 400, 2, LINE, 1);
        if (ng != gearTab) {
            gearTab = ng;
            scroll = 0;
        }
    }

    /** Daubs of paint to choose from. */
    private void swatches(float y, String label, String key, int[] c, int d) {
        ui.text(label, 24, y, 14.5f, 0, LINE, 1, true);
        int at = save.at(key, d, c.length);
        float w = 290f / c.length;
        for (int i = 0; i < c.length; i++) {
            float x = 86 + i * w;
            if (i == at) ui.rect(x, y - 15, w, 30, 0, LINE, 1);
            float e = i == at ? 4.5f : 1.5f;
            if (i == at) ui.rect(x + 2, y - 13, w - 4, 26, 0, DARK, 1);
            ui.rect(x + e, y - 15 + e, w - 2 * e, 30 - 2 * e, 0, c[i], 1);
            if (hit(x, y - 18, w, 36)) save.put(key, i);
        }
    }

    private void tabLook(float y) {
        scrollMax = 0;
        swatches(y + 12, "Skin", "skin", Data.SKIN, 2);
        swatches(y + 48, "Hair", "hair", Data.HAIR, 1);
        int hs = save.at("hairstyle", 7, 8);
        for (int k = 0; k < 2; k++) {
            int n = choose(24, y + 74 + k * 36, 352, 36, new String[]{Data.HAIR_NAMES[k * 4], Data.HAIR_NAMES[k * 4 + 1], Data.HAIR_NAMES[k * 4 + 2], Data.HAIR_NAMES[k * 4 + 3]}, hs / 4 == k ? hs % 4 : -1);
            if (n >= 0 && n + k * 4 != hs) save.put("hairstyle", n + k * 4);
        }
        swatches(y + 172, "Shirt", "shirt", Data.CLOTH, 0);
        swatches(y + 208, save.get("skirt", 0) == 1 ? "Skirt" : "Shorts", "bottom", Data.CLOTH, 2);
        swatches(y + 244, "Trim", "trim", Data.CLOTH, 7);
        save.put("skirt", choose(24, y + 272, 170, 36, new String[]{"Shorts", "Skirt"}, save.get("skirt", 0)));
        save.put("left", choose(206, y + 272, 170, 36, new String[]{"Right", "Left"}, save.get("left", 0)));
        save.put("build", choose(24, y + 318, 352, 36, new String[]{"Slim", "Medium", "Broad"}, save.at("build", 1, 3)));
    }

    // ---- Journal -----------------------------------------------------------------------------------------------

    private void journal(float top) {
        ground(0, ui.h);
        ui.dy = -scroll;
        float y = top + 96;
        String[][] big = {{"" + save.get("won", 0), "matches won"}, {"" + save.beatenTotal(), "of 40 beaten"}, {"" + save.get("longest", 0), "longest rally"}};
        for (int i = 0; i < 3; i++) {
            shine(ui, big[i][0], 24 + i * 120, y + 14, 58, 0, i == 1 ? BALL : LINE, 1);
            ui.text(big[i][1], 26 + i * 120, y + 52, 14, 0, LINE, 1, false);
        }
        y += 82;
        block(ui, 24, y, 352, 3, LINE, 1);
        y += 24;
        String[][] rows = {
            {"Matches finished", "" + save.get("matches", 0)}, {"Longest free rally", save.get("longestFree", 0) + " shots"},
            {"Balls struck", "" + save.get("struck", 0)}, {"Aces", "" + save.get("aces", 0)}, {"Winners", "" + save.get("winners", 0)}};
        for (String[] r : rows) {
            ui.text(r[0], 24, y, 16, 0, LINE, 0.95f, false);
            ui.text(r[1], 376, y, 16, 1, LINE, 1, true);
            block(ui, 24, y + 17, 352, 1.2f, LINE, 0.5f);
            y += 36;
        }
        y += 20;
        shine(ui, "Places", 24, y, 30, 0, LINE, 1);
        y += 28;
        for (int v = 0; v < 8; v++) {
            Venue q = Venue.ALL[v];
            boolean open = save.open(v);
            float al = open ? 1 : 0.55f;
            // A corner of the court in its own colours
            ui.rect(24, y + 8, 46, 46, 0, q.apron, al);
            ui.rect(24, y + 8, 33, 33, 0, q.court, al);
            ui.rect(24, y + 38.5f, 35.5f, 2.6f, 0, q.lineCol, al);
            ui.rect(57, y + 8, 2.6f, 33, 0, q.lineCol, al);
            ui.text(q.name, 84, y + 21, 20, 0, LINE, open ? 1 : 0.75f, true);
            ui.text(save.get("cup" + v, 0) > 0 ? "Club day won" : open ? "Club day still to win" : "Not open yet", 84, y + 43, 13.5f, 0, save.get("cup" + v, 0) > 0 ? BALL : LINE, open ? 0.95f : 0.75f, false);
            for (int i = 0; i < 5; i++) {
                float x = 294 + i * 17;
                if (save.beaten(v * 5 + i)) block(ui, x, y + 25, 13, 13, BALL, 1); else box(ui, x, y + 25, 13, 13, 1.2f, LINE, 0.6f);
            }
            block(ui, 24, y + 63, 352, 1.2f, LINE, 0.5f);
            y += 66;
        }
        scrollMax = Math.max(0, y - ui.h + 40);
        ui.dy = 0;
        if (header(top, "Journal")) go(Screen.HOME);
    }

    // ---- Settings ----------------------------------------------------------------------------------------------

    private float setY;
    private float setTop;

    private void option(String name, String note, String key, int d, String... v) {
        ui.text(name, 24, setY, 16.5f, 0, LINE, 1, true);
        float h = note.isEmpty() ? 0 : ui.wrap(note, 24, setY + 21, 13.5f, 0, 352, LINE, 0.92f, false);
        int at = save.at(key, d, v.length);
        boolean ok = py > setTop;
        boolean keep = tapped;
        if (!ok) tapped = false;
        int n = choose(24, setY + 18 + h, 352, 36, v, at);
        if (!ok) tapped = keep;
        if (n != at) {
            save.put(key, n);
            volumes();
            if (play != null) play.readSettings();
        }
        setY += 78 + h;
    }

    private void settings(float top) {
        ground(0, ui.h);
        ui.dy = -scroll;
        setTop = top + 62;
        setY = top + 92;
        option("Footwork help", "Light moves you towards the ball unless you tap. Full does all the running. Off leaves it to you.", "footwork", 1, "Off", "Light", "Full");
        option("Game pace", "", "pace", 1, "Slow", "Easy", "Normal", "Brisk");
        option("Opponents", "", "strength", 1, "Gentle", "Even", "Testing");
        option("Keep my aim inside the lines", "Balls can still drift out when you are stretched or tired.", "safe", 1, "Off", "On");
        option("Coach", "Shows why points are won, gives a short lesson before some matches and advice after them.", "coach", 1, "Off", "On");
        option("Swipe strength", "How far and how hard the same swipe sends the ball.", "swipe", 1, "Softer", "Normal", "Stronger");
        option("Wait for me", "Opponents serve only after you tap.", "wait", 0, "Off", "On");
        option("Show where the ball will land", "", "marker", 1, "Off", "On");
        option("Show where I am aiming", "", "aim", 1, "Off", "On");
        option("Sounds of play", "", "vEffects", 3, "Off", "Low", "Medium", "Full");
        option("Sounds of the place", "", "vAmbience", 2, "Off", "Low", "Medium", "Full");
        option("Music", "", "vMusic", 1, "Off", "Low", "Medium", "Full");
        option("Vibration", "", "haptic", 1, "Off", "On");
        option("Moving scenery", "Petals, snow, leaves and water.", "motion", 1, "Still", "On");
        option("Glow", "Light that shines around bright things. Off is easier for a slow phone.", "glow", 1, "Off", "On");
        option("Open every place", "Play anywhere without beating anyone first.", "openall", 0, "Off", "On");
        boolean reset = link(200, setY + 8, askReset ? "Tap again to erase everything" : "Erase progress");
        setY += 50;
        ui.wrap("Everything is kept on this phone. The game never goes online.", 200, setY + 8, 13, 0.5f, 340, LINE, 0.9f, false);
        setY += 60;
        scrollMax = Math.max(0, setY - ui.h + 20);
        ui.dy = 0;
        if (header(top, "Settings")) go(Screen.HOME);
        else if (reset && py > setTop) {
            if (askReset) {
                save.clear();
                volumes();
                venue = 0;
                go(Screen.HOME);
            } else askReset = true;
        }
    }

    // ---- Playing -----------------------------------------------------------------------------------------------

    private void playing(float top) {
        play.hud(ui, top);
        if (!paused) {
            ui.lit = true;
            ui.rect(365, top + 28, 3.4f, 17, 1.7f, LINE, 1);
            ui.rect(374, top + 28, 3.4f, 17, 1.7f, LINE, 1);
            ui.lit = false;
            return;
        }
        ui.rect(0, 0, 400, ui.h, 0, 0x0A1020, 0.45f);
        boolean match = play.m.mode == Match.PLAY;
        float tall = match ? 384 : 320, y = ui.h * 0.5f - tall / 2;
        ui.surface(0, y, 400, tall, ground, 0);
        block(ui, 0, y, 400, 5, LINE, 1);
        block(ui, 0, y + tall - 5, 400, 5, LINE, 1);
        shine(ui, "Paused", 24, y + 42, 38, 0, LINE, 1);
        if (button(24, y + 76, 352, 62, "Carry on")) {
            paused = false;
            held = false;
            return;
        }
        ui.text("Footwork help", 24, y + 164, 14.5f, 0, LINE, 1, true);
        int f = save.at("footwork", 1, 3), nf = choose(24, y + 180, 352, 38, new String[]{"Off", "Light", "Full"}, f);
        if (nf != f) {
            save.put("footwork", nf);
            play.readSettings();
        }
        if (match) {
            ui.text("The coach shows why points are won", 24, y + 236, 14.5f, 0, LINE, 1, true);
            int c = save.get("coach", 1), nc = choose(24, y + 252, 352, 38, new String[]{"Off", "On"}, c);
            if (nc != c) {
                save.put("coach", nc);
                play.readSettings();
            }
            y += 68;
            ui.text("Nothing is lost by stopping.", 200, y + 284, 13, 0.5f, LINE, 0.9f, false);
        }
        String out = play.lesson != null ? matchAfter >= 0 ? "Skip to the match" : "Leave the lesson" : play.m.mode == Match.FREE_RALLY ? "Finish" : "Leave the court";
        if (link(200, y + 254, out)) {
            paused = false;
            if (play.lesson != null) {
                afterLesson(false);
                return;
            }
            if (play.m.mode == Match.FREE_RALLY) free();
            cupRound = -1;
            Screen back = play.m.mode == Match.PLAY ? Screen.CIRCUIT : stepsAt >= 0 ? stepsFrom : Screen.PRACTICE;
            if (stepsAt >= 0) save.put("steps", 1);
            stepsAt = -1;
            go(back);
        }
    }

    private void free() {
        save.max("longestFree", play.m.longestRally);
        save.max("longestFree", play.m.rallyHits);
        save.add("struck", play.m.strokes / 2);
    }

    private void finish() {
        Match m = play.m;
        earned = 0;
        firstWin = cupWon = false;
        gained.clear();
        openedLine = "";
        if (m.mode == Match.LESSON) {
            afterLesson(true);
            return;
        }
        if (m.mode == Match.DRILL) {
            if (stepsAt >= 0) {
                if (stepsAt < 2) {
                    steps(stepsAt + 1);
                    return;
                }
                boolean first = save.get("steps", 0) == 0;
                save.put("steps", 1);
                save.add("struck", m.drillBall);
                stepsAt = -1;
                // Straight on to the first opponent, or back to where the lesson was opened
                if (first) {
                    rivalId = Math.max(0, next());
                    venue = rivalId / 5;
                    go(Screen.RIVAL);
                } else go(stepsFrom);
                return;
            } else save.max("drill" + drillAt, m.drillHits);
            save.add("struck", m.drillBall);
            won = true;
            go(Screen.RESULT);
            return;
        }
        int openBefore = opened();
        boolean[][] had = new boolean[SETS.length][];
        for (int i = 0; i < had.length; i++) {
            had[i] = new boolean[SETS[i].length];
            for (int k = 0; k < had[i].length; k++) had[i][k] = save.has(SETS[i][k]);
        }
        won = m.score.winner == 0;
        save.add("matches", 1);
        save.max("longest", m.longestRally);
        save.add("aces", m.aces[0]);
        save.add("winners", m.winners[0]);
        save.add("struck", m.strokes / 2);
        earned = 1;
        if (won) {
            save.add("won", 1);
            if (!save.beaten(rivalId)) {
                firstWin = true;
                earned++;
            }
            save.add("beat" + rivalId, 1);
            if (cupRound == 2) {
                cupWon = true;
                if (save.get("cup" + venue, 0) == 0) earned++;
                save.add("cup" + venue, 1);
            }
        }
        save.add("points", earned);
        if (opened() > openBefore) openedLine = Venue.ALL[opened() - 1].name + " is open";
        for (int i = 0; i < had.length; i++) for (int k = 0; k < had[i].length; k++) if (!had[i][k] && save.has(SETS[i][k])) gained.add(new int[]{i, k});
        advise();
        sound.play(won ? Sound.WIN : Sound.REST, 0.8f, 0, 1);
        go(Screen.RESULT);
    }

    private int opened() {
        int n = 0;
        for (int i = 0; i < 8; i++) if (save.open(i)) n++;
        return n;
    }

    private void afterResult() {
        boolean match = play.m.mode == Match.PLAY;
        boolean steps = stepsAt >= 0;
        stepsAt = -1;
        cupRound = -1;
        go(match ? Screen.CIRCUIT : steps ? Screen.HOME : Screen.PRACTICE);
    }

    /** New things sit on a card above the result, ready to be used at once. Returns where the result starts. */
    private float prizes(float y) {
        int n = Math.min(3, gained.size());
        float h = 46 + n * 72, t = Math.max(0, 1 - Math.max(0, screenT - 0.35f) * 3);
        ui.slide = 60 * t * t;
        ui.alpha = 1 - t;
        float top = y - h;
        ui.surface(0, top, 400, h + 20, ground, 0);
        block(ui, 0, top, 400, 5, LINE, 1);
        shine(ui, n == 1 ? "New in your bag" : "New in your bag, " + gained.size() + " things", 24, top + 26, 23, 0, BALL, 1);
        for (int i = 0; i < n; i++) {
            int[] g = gained.get(i);
            Data.Item it = SETS[g[0]][g[1]];
            float yy = top + 42 + i * 72;
            picture(g[0], it, 58, yy + 36 + ui.slide, g[0] == 4 ? 42 : g[0] == 2 ? 52 : 62, 1 - t);
            ui.text(it.name, 108, yy + 26, 20, 0, LINE, 1, true);
            ui.wrap(it.line, 108, yy + 46, 13, 0, 186, LINE, 0.95f, false);
            boolean on = save.pick(GEAR[g[0]], SETS[g[0]]) == g[1];
            float w = 66;
            if (on) check(343, yy + 36, BALL);
            else {
                block(ui, 310, yy + 18, w, 36, LINE, 1);
                ui.text("Use", 310 + w / 2, yy + 36, 19, 0.5f, DARK, 1, true);
            }
            if (!on && hit(302, yy + 8, w + 16, 56)) save.put(GEAR[g[0]], g[1]);
        }
        ui.alpha = 1;
        ui.slide = 0;
        lay();
        return y;
    }

    private void result(float top) {
        Match m = play.m;
        float bottom = insetBottom / ui.scale();
        ui.rect(0, 0, 400, ui.h, 0, 0x0A1020, 0.25f * Math.min(1, screenT * 3));
        float y = ui.h - bottom - (m.mode != Match.PLAY ? 390 : save.get("coach", 1) == 0 ? 440 : gained.size() > 1 ? 432 : 454);
        if (m.mode == Match.PLAY && !gained.isEmpty()) y = prizes(y);
        sheet(y);
        if (m.mode == Match.DRILL) {
            boolean s = stepsAt >= 0;
            shine(ui, s ? "That is all there is to it" : m.drill.name, 24, y + 46, s ? 28 : 36, 0, LINE, 1);
            if (s) ui.wrap("Swipe to hit, tap to move, and serve as the ring opens. You can change how much help you get in Settings.", 24, y + 90, 16, 0, 340, LINE, 0.95f, false);
            else {
                shine(ui, Integer.toString(m.drillHits), 24, y + 136, 120, 0, BALL, 1);
                ui.text("of " + m.drill.balls + " on target", 26, y + 202, 17, 0, LINE, 1, false);
            }
            if (button(24, y + 246, 352, 66, s ? "Done" : "Once more")) {
                if (s) afterResult(); else drill(drillAt);
                return;
            }
            if (!s) {
                if (link(200, y + 346, "Back to practice")) afterResult();
            }
            return;
        }
        if (save.get("coach", 1) == 1) {
            explained(y);
            return;
        }
        Score sc = m.score;
        String head = cupWon ? "Club day is yours" : won ? "Your match" : play.rival.name + "\u2019s match";
        shine(ui, head, 24, y + 40, 32, 0, LINE, 1);
        String a = Integer.toString(sc.tiebreakOnly ? sc.points[0] : sc.games[0]), b = Integer.toString(sc.tiebreakOnly ? sc.points[1] : sc.games[1]);
        you(ui, 27, y + 75, 62, 1);
        face(ui, 311, y + 75, 62, play.rivalId(), 1);
        shine(ui, a, 178, y + 107, 74, 1, won ? BALL : LINE, 1);
        block(ui, 192, y + 104, 16, 5, LINE, 1);
        shine(ui, b, 222, y + 107, 74, 0, won ? LINE : BALL, 1);
        String[] n = {"Winners", "Aces", "Errors"};
        int[][] v = {m.winners, m.aces, m.errors};
        for (int i = 0; i < 3; i++) {
            float yy = y + 164 + i * 23;
            ui.text(n[i], 200, yy, 15, 0.5f, LINE, 0.95f, false);
            ui.text("" + v[i][0], 58, yy, 16, 0.5f, LINE, 1, true);
            ui.text("" + v[i][1], 342, yy, 16, 0.5f, LINE, 1, true);
            block(ui, 24, yy + 11, 352, 1.2f, LINE, 0.4f);
        }
        ui.text("Longest rally, " + m.longestRally + " shots", 200, y + 234, 15, 0.5f, LINE, 0.95f, false);
        String line = earned == 1 ? "1 practice point" : earned + " practice points";
        ui.text(openedLine.isEmpty() ? line : line + ". " + openedLine + ".", 200, y + 262, 15, 0.5f, BALL, 1, true);
        onward(y + 286);
    }

    /** What comes after a match: the big button and the way back. */
    private void onward(float y) {
        boolean more = cupRound >= 0 && cupRound < 2 && won;
        boolean onward = cupRound < 0 && firstWin && next() >= 0;
        String go = more ? "Next: " + Data.ALL[cup[cupRound + 1]].name : cupRound >= 0 ? "Done" : onward ? "Next: " + Data.ALL[next()].name : "Play again";
        if (button(24, y, 352, 62, go)) {
            if (more) {
                cupRound++;
                startMatch(cup[cupRound], new Score(true, 5, cupRound & 1));
            } else if (cupRound >= 0) afterResult();
            else if (onward) {
                rivalId = next();
                venue = rivalId / 5;
                go(Screen.RIVAL);
            }
            else startMatch(rivalId, format());
            return;
        }
        if (cupRound < 0 || more) {
            if (link(200, y + 96, more ? "Stop here" : "Back to the circuit")) afterResult();
        }
    }

    /** What the coach says after a match, and the lesson that goes with it; never the same twice running. */
    private String word = "";
    private int wordLesson = -1;

    private void advise() {
        int[][] t = play.tally;
        int mine = 0, earned = 0;
        for (int i = 0; i < Why.COUNT; i++) {
            mine += t[0][i];
            if (Why.earned(i)) earned += t[0][i];
        }
        wordLesson = -1;
        if (won && earned * 2 >= mine) {
            word = earned == mine ? "Well played! You won every point by good play" : "Well played! You won " + earned + " of your " + mine + " points by good play";
            return;
        }
        int[] sum = new int[Lesson.COUNT];
        for (int i = 0; i < Why.COUNT; i++) if (Words.lesson(i) >= 0) sum[Words.lesson(i)] += t[1][i];
        if ((t[0][Why.OPEN] + t[0][Why.GOLD] + t[0][Why.TROUBLE]) * 3 <= mine) sum[Lesson.OPEN] += won ? 9 : 3;
        Style st = play.rival.style;
        if (!won && st == Style.NET) sum[Lesson.NET] += 2;
        if (!won && st == Style.WALL) sum[Lesson.DROP] += 2;
        int best = -1;
        for (int i = 0; i < sum.length; i++) if (sum[i] > 0 && i != lastAdvice && (best < 0 || sum[i] > sum[best])) best = i;
        if (best < 0) {
            lastAdvice = -1;
            Score sc = play.m.score;
            int gap = sc.tiebreakOnly ? sc.points[1] - sc.points[0] : 2 * (sc.games[1] - sc.games[0]);
            word = won ? "Good win! They made many mistakes" : "A close one. Play them again";
            if (!won && gap > 2) word = "They were strong. Train a little, then try again";
            return;
        }
        lastAdvice = wordLesson = best;
        word = (won ? "Good win! Next: " : "Next time: ") + (best == Lesson.GOLD && t[1][Why.MISSED] > t[1][Why.HARD] ? "gold ball: hard, but further inside" : Words.advice(best).toLowerCase(java.util.Locale.ROOT));
    }

    /** The result with the coach: how every point was won, by whom, and one thing to take along. */
    private void explained(float y) {
        Score sc = play.m.score;
        String head = cupWon ? "Club day is yours" : won ? "Your match" : play.rival.name + "\u2019s match";
        shine(ui, head, 24, y + 32, 28, 0, LINE, 1);
        String a = Integer.toString(sc.tiebreakOnly ? sc.points[0] : sc.games[0]), b = Integer.toString(sc.tiebreakOnly ? sc.points[1] : sc.games[1]);
        you(ui, 27, y + 58, 44, 1);
        face(ui, 329, y + 58, 44, play.rivalId(), 1);
        shine(ui, a, 116, y + 82, 46, 0.5f, won ? BALL : LINE, 1);
        shine(ui, b, 284, y + 82, 46, 0.5f, won ? LINE : BALL, 1);
        ui.text("How points were won", 200, y + 72, 15, 0.5f, LINE, 1, false);
        ui.circle(200 - ui.width("by good play", 13, false) / 2 - 8, y + 92, 3.6f, BALL, 1);
        ui.text("by good play", 202, y + 92, 13, 0.5f, BALL, 1, false);
        int[][] t = play.tally;
        java.util.List<Integer> rows = new java.util.ArrayList<Integer>();
        // One row for each reason, and for mistakes one for each side. Row numbers: reason + COUNT * (0 both, 1 mine, 2 theirs)
        int[] r0 = new int[3 * Why.COUNT], r1 = new int[3 * Why.COUNT];
        for (int i = 0; i < r0.length; i++) {
            int why = i % Why.COUNT, part = i / Why.COUNT;
            if (Words.mistake(why) == (part == 0)) continue;
            if (part < 2) r0[i] = t[0][why];
            if (part != 1) r1[i] = t[1][why];
            if (r0[i] + r1[i] == 0) continue;
            int k = 0;
            while (k < rows.size() && 2 * r0[rows.get(k)] + r1[rows.get(k)] >= 2 * r0[i] + r1[i]) k++;
            rows.add(k, i);
        }
        int most = gained.size() > 1 ? 4 : 5, shown = rows.size() > most ? most - 1 : rows.size();
        float yy = y + 122;
        int m0 = 0, m1 = 0;
        for (int i = 0; i < rows.size(); i++) {
            int w = rows.get(i);
            if (i < shown) row(yy + i * 22, Words.sum(w % Why.COUNT, w / Why.COUNT == 2 ? 1 : 0), r0[w], r1[w], Why.earned(w % Why.COUNT));
            else {
                m0 += r0[w];
                m1 += r1[w];
            }
        }
        if (rows.size() > shown) row(yy + shown * 22, "Other ways", m0, m1, false);
        float c = yy + most * 22;
        boolean tap = wordLesson >= 0 && cupRound < 0;
        ui.rect(24, c, 352, 62, 0, PAPER, 1);
        coachFace(ui, 31, c + 7, 48, 1);
        ui.wrap(word, 92, ui.width(word, 16.5f, false) > (tap ? 218 : 272) ? c + 20 : c + 31, 16.5f, 0, tap ? 218 : 272, INK, 1, false);
        if (tap) {
            ui.text("Lesson", 344, c + 31, 14, 0.5f, 0xA8402A, 1, false);
            if (hit(306, c, 74, 62)) {
                cupRound = -1;
                lesson(wordLesson, -1);
                return;
            }
        }
        String line = earned == 1 ? "1 practice point" : earned + " practice points";
        ui.text(openedLine.isEmpty() ? line : line + ". " + openedLine + ".", 200, c + 82, 15, 0.5f, BALL, 1, true);
        onward(c + 100);
    }

    /** One reason with the points it gave to each side; good play is marked with a ball. */
    private void row(float y, String t, int a, int b, boolean good) {
        ui.text(t, 200, y, 15.5f, 0.5f, LINE, 1, false);
        if (good) ui.circle(200 - ui.width(t, 15.5f, false) / 2 - 11, y, 4, BALL, 1);
        ui.text(a == 0 ? "\u2013" : "" + a, 49, y, 17, 0.5f, good && a > 0 ? BALL : LINE, a == 0 ? 0.5f : 1, false);
        ui.text(b == 0 ? "\u2013" : "" + b, 351, y, 17, 0.5f, good && b > 0 ? BALL : LINE, b == 0 ? 0.5f : 1, false);
        block(ui, 24, y + 11, 352, 1.2f, LINE, 0.4f);
    }

    /** For checks: jump to a screen by name. */
    public void show(String name, int a, int b) {
        if (name.equals("RIVAL")) { rivalId = a; venue = a / 5; }
        if (name.equals("CIRCUIT") || name.equals("HOME")) venue = a;
        if (name.equals("PLAYER")) { tab = b; gearTab = Math.max(0, Math.min(4, a)); }
        if (name.equals("MATCH")) { cupRound = -1; startMatch(a, format()); return; }
        if (name.equals("DRILL")) { drill(a); return; }
        if (name.equals("LESSON")) { lesson(a, b - 1); return; }
        if (name.equals("STEPS")) { steps(a); return; }
        go(Screen.valueOf(name));
    }

    public String lessonName(int k) {
        return Lesson.NAME[k];
    }

    public Play play() {
        return screen == Screen.PLAY ? play : null;
    }

    public String screen() {
        return screen.name();
    }
}
