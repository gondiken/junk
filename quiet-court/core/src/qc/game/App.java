package qc.game;

import qc.audio.Sound;
import qc.gfx.*;
import qc.sim.*;

/** Screens and flow. Everything here runs on the drawing thread; touches arrive through a queue. */
public final class App {
    public static final int DOWN = 0, MOVE = 1, UP = 2, CANCEL = 3;
    static final int INK = 0x1F3B42, PAPER = 0xFBF7EC, CORAL = 0xDD7F5C, TEAL = 0x3F7F86, SAND = 0xEFE7D3, GOLD = 0xD9A441;

    enum Screen { HOME, CIRCUIT, RIVAL, PRACTICE, PLAYER, JOURNAL, SETTINGS, PLAY, RESULT }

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
        world = new World(g, shaders);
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
        input();
        boolean live = screen == Screen.PLAY && play != null;
        if (live && !paused) {
            play.update(dt, now);
            if (play.done) finish();
        }
        if (screen == Screen.PLAY || screen == Screen.RESULT) {
            play.draw(paused || screen == Screen.RESULT ? 0 : dt);
        } else {
            showcase(dt);
        }
        ui.begin(world.cam.w, world.cam.h);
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
            case PLAYER: player(top); break;
            case JOURNAL: journal(top); break;
            case SETTINGS: settings(top); break;
            case PLAY: playing(top); break;
            default: result(top);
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
            case PLAY: paused = !paused; break;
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
            c.z = 12 + (close ? 5.6f : 6.6f);
            c.yaw = c.x * 0.2f;
            // Put the character in the middle of the part that stays visible.
            c.y = close ? 1.12f : 1.3f;
            c.pitch = -(float) Math.atan(sheet * 0.90f * c.tanV);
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

    private boolean hit(float x, float y, float w, float h) {
        if (!tapped || !over(x, y, w, h) || screenT < 0.12f) return false;
        tapped = false;
        sound.play(Sound.TAP, 0.6f, 0, 1);
        return true;
    }

    private boolean button(float x, float y, float w, float h, String s, int bg, int fg) {
        boolean down = held && !dragged && over(x, y + ui.dy, w, h);
        float k = down ? 0.97f : 1, g = (1 - k) / 2;
        ui.shadow(x, y, w, h, h / 2, down ? 0.10f : 0.18f);
        ui.rect(x + w * g, y + h * g, w * k, h * k, h / 2, bg, 1);
        ui.text(s, x + w / 2, y + h / 2, h > 50 ? 20 : 16, 0.5f, fg, 1, true);
        return hit(x, y + ui.dy, w, h);
    }

    private void sheet(float y) {
        ui.shadow(0, y - 4, 400, ui.h, 28, 0.25f);
        ui.rect(0, y, 400, ui.h - y + 60, 28, PAPER, 1);
    }

    private boolean header(float top, String title) {
        ui.rect(0, -20, 400, top + 82, 0, PAPER, 1);
        ui.rect(0, top + 61.5f, 400, 1, 0, INK, 0.10f);
        ui.text(title, 200, top + 32, 21, 0.5f, INK, 1, true);
        return backButton(top);
    }

    private boolean backButton(float top) {
        ui.circle(36, top + 32, 19, SAND, 1);
        chevron(33.5f, top + 32, -1, INK);
        return hit(8, top + 4, 60, 58);
    }

    private void chevron(float x, float y, int dir, int c) {
        ui.line(x - dir * 1, y - 6, x + dir * 5, y, 2.6f, c, 1);
        ui.line(x + dir * 5, y, x - dir * 1, y + 6, 2.6f, c, 1);
    }

    private void check(float x, float y, int c) {
        ui.line(x - 5, y, x - 1.5f, y + 4, 2.6f, c, 1);
        ui.line(x - 1.5f, y + 4, x + 5.5f, y - 4.5f, 2.6f, c, 1);
    }

    /** A row of choices; returns the new choice. */
    private int choose(float x, float y, float w, float h, String[] names, int at) {
        ui.rect(x, y, w, h, h / 2, INK, 0.08f);
        float cw = w / names.length;
        for (int i = 0; i < names.length; i++) {
            if (i == at) ui.rect(x + i * cw + 3, y + 3, cw - 6, h - 6, h / 2, TEAL, 1);
            ui.text(names[i], x + (i + 0.5f) * cw, y + h / 2, 14, 0.5f, i == at ? 0xFFFFFF : INK, 1, true);
            if (hit(x + i * cw, y + ui.dy, cw, h)) at = i;
        }
        return at;
    }

    private void bar(float x, float y, float w, float v, int c) {
        ui.rect(x, y - 3, w, 6, 3, INK, 0.11f);
        ui.rect(x, y - 3, Math.max(6, w * v), 6, 3, c, 1);
    }

    // ---- Home --------------------------------------------------------------------------------------------------

    private int next() {
        for (int v = 0; v < 8; v++) if (save.open(v)) for (int i = 0; i < 5; i++) if (!save.beaten(v * 5 + i)) return v * 5 + i;
        return -1;
    }

    private void home(float top) {
        ui.text("Quiet Court", 200.8f, top + 63.5f, 44, 0.5f, 0x14323A, 0.28f, true);
        ui.text("Quiet Court", 200, top + 62, 44, 0.5f, 0xFFFFFF, 1, true);
        float bottom = insetBottom / ui.scale();
        float y = ui.h - bottom - 330;
        sheet(y);
        int n = next();
        boolean fresh = save.get("steps", 0) == 0;
        String line = fresh ? "A few easy balls to learn the swipe" : n < 0 ? "Everyone beaten. Play whoever you like." : "Next: " + Data.ALL[n].name + " at " + Venue.ALL[n / 5].name;
        if (button(40, y + 26, 320, 60, fresh ? "First steps" : "Play", CORAL, 0xFFFFFF)) {
            if (fresh) steps(0);
            else if (n < 0) go(Screen.CIRCUIT);
            else {
                venue = n / 5;
                rivalId = n;
                go(Screen.RIVAL);
            }
            return;
        }
        ui.text(line, 200, y + 104, 14, 0.5f, INK, 0.75f, false);
        String[] a = {"Circuit", "Practice", "Player", "Journal"};
        Screen[] to = {Screen.CIRCUIT, Screen.PRACTICE, Screen.PLAYER, Screen.JOURNAL};
        for (int i = 0; i < 4; i++) {
            float x = 40 + (i % 2) * 164, yy = y + 128 + (i / 2) * 62;
            if (button(x, yy, 156, 50, a[i], SAND, INK)) {
                go(to[i]);
                return;
            }
            if (i == 2 && save.get("points", 0) > 0) {
                ui.circle(x + 142, yy + 10, 10, GOLD, 1);
                ui.text(Integer.toString(Math.min(99, save.get("points", 0))), x + 142, yy + 10, 11, 0.5f, 0xFFFFFF, 1, true);
            }
        }
        ui.text("Settings", 200, y + 276, 16, 0.5f, TEAL, 1, true);
        if (hit(120, y + 252, 160, 48)) go(Screen.SETTINGS);
    }

    // ---- Circuit -----------------------------------------------------------------------------------------------

    private void circuit(float top) {
        Venue v = Venue.ALL[venue];
        boolean open = save.open(venue);
        ui.soft(-80, -80, 560, top + 200, 0, 0x14323A, 0.30f, 55);
        ui.circle(36, top + 32, 19, PAPER, 0.95f);
        chevron(33.5f, top + 32, -1, INK);
        if (hit(8, top + 4, 60, 58)) {
            go(Screen.HOME);
            return;
        }
        ui.text(v.name, 200, top + 34, 26, 0.5f, 0xFFFFFF, 1, true);
        ui.wrap(v.line, 200, top + 64, 14.5f, 0.5f, 300, 0xFFFFFF, 0.95f, true);
        ui.text(v.surface.name + " court", 200, top + 104, 13, 0.5f, 0xFFFFFF, 0.9f, false);
        float bottom = insetBottom / ui.scale();
        float y = ui.h - bottom - 426;
        // Page dots and arrows
        for (int i = 0; i < 8; i++) ui.circle(200 + (i - 3.5f) * 15, y - 24, i == venue ? 5 : 3.4f, 0xFFFFFF, i == venue ? 1 : save.open(i) ? 0.75f : 0.35f);
        if (venue > 0) {
            ui.circle(34, y - 24, 19, PAPER, 0.95f);
            chevron(31.5f, y - 24, -1, INK);
            if (hit(6, y - 54, 64, 58)) {
                venue--;
                go(Screen.CIRCUIT);
                return;
            }
        }
        if (venue < 7) {
            ui.circle(366, y - 24, 19, PAPER, 0.95f);
            chevron(364, y - 24, 1, INK);
            if (hit(330, y - 54, 64, 58)) {
                venue++;
                go(Screen.CIRCUIT);
                return;
            }
        }
        sheet(y);
        if (!open) {
            ui.text("Not open yet", 200, y + 60, 22, 0.5f, INK, 1, true);
            int left = 3 - save.beatenAt(venue - 1);
            ui.wrap("Beat " + left + " more at " + Venue.ALL[venue - 1].name + " to play here. If you would rather wander, all places can be opened in Settings.",
                    200, y + 96, 15, 0.5f, 310, INK, 0.8f, false);
            return;
        }
        for (int i = 0; i < 5; i++) {
            Data.Rival r = Data.ALL[venue * 5 + i];
            float yy = y + 16 + i * 64;
            boolean down = held && over(20, yy, 360, 58);
            ui.rect(20, yy, 360, 58, 18, SAND, down ? 0.7f : 1);
            ui.circle(52, yy + 29, 19, r.look.shirt, 1);
            ui.ring(52, yy + 29, 19, 1.4f, INK, 0.18f);
            ui.text(r.name.substring(0, 1), 52, yy + 29, 19, 0.5f, light(r.look.shirt) ? INK : 0xFFFFFF, 1, true);
            ui.text(r.name, 84, yy + 20, 18, 0, INK, 1, true);
            ui.text(r.style.label, 84, yy + 40, 13, 0, INK, 0.7f, false);
            if (save.beaten(venue * 5 + i)) {
                ui.circle(352, yy + 29, 12, 0x6FAF9B, 1);
                check(352, yy + 29, 0xFFFFFF);
            } else chevron(350, yy + 29, 1, INK);
            if (hit(20, yy, 360, 58)) {
                rivalId = venue * 5 + i;
                go(Screen.RIVAL);
                return;
            }
        }
        boolean had = save.get("cup" + venue, 0) > 0;
        if (button(20, y + 344, 360, 50, had ? "Club day  \u00b7  won" : "Club day  \u00b7  three short matches", TEAL, 0xFFFFFF)) startCup();
    }

    static boolean light(int c) {
        return (c >> 16 & 255) * 0.3f + (c >> 8 & 255) * 0.59f + (c & 255) * 0.11f > 150;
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
        ui.circle(36, top + 32, 19, PAPER, 0.95f);
        chevron(33.5f, top + 32, -1, INK);
        if (hit(8, top + 4, 60, 58)) {
            go(Screen.CIRCUIT);
            return;
        }
        float bottom = insetBottom / ui.scale();
        float y = ui.h - bottom - 440;
        sheet(y);
        ui.text(r.name, 28, y + 34, 28, 0, INK, 1, true);
        ui.text(Venue.ALL[r.venue].name, 372, y + 34, 13, 1, INK, 0.65f, false);
        ui.wrap(r.line, 28, y + 64, 14.5f, 0, 344, INK, 0.85f, false);
        ui.text(r.style.label + (r.hand < 0 ? ", left-handed" : ""), 28, y + 106, 14.5f, 0, TEAL, 1, true);
        Stats me = save.stats(), it = r.stats.plus(new float[]{-0.12f, 0, 0.10f}[save.at("strength", 1, 3)]);
        ui.text("You", 226, y + 128, 12, 0.5f - 0.5f, TEAL, 1, true);
        ui.text(r.name, 372, y + 128, 12, 1, CORAL, 1, true);
        for (int i = 0; i < Stats.N; i++) {
            float yy = y + 150 + i * 22;
            ui.text(Stats.NAMES[i], 28, yy, 14, 0, INK, 0.9f, false);
            bar(128, yy, 118, me.v[i], TEAL);
            bar(254, yy, 118, it.v[i], CORAL);
        }
        ui.text("Match", 28, y + 304, 14, 0, INK, 0.9f, true);
        int f = save.at("format", 1, 4), nf = choose(92, y + 286, 280, 36, FORMATS, f);
        save.put("format", nf);
        if (button(40, y + 346, 320, 60, "Start", CORAL, 0xFFFFFF)) {
            cupRound = -1;
            startMatch(rivalId, format());
        }
    }

    private void startMatch(int id, Score s) {
        rivalId = id;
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

    private void steps(int i) {
        stepsAt = i;
        start(new Play(this, Match.DRILL, null, Venue.ALL[0], null, Drill.FIRST_STEPS[i], i + 7, "First steps " + (i + 1) + " of 3"));
    }

    private int drillAt = -1;

    private void drill(int i) {
        drillAt = i;
        start(new Play(this, Match.DRILL, null, Venue.ALL[venue], null, Drill.ALL[i], System.nanoTime(), Drill.ALL[i].name));
    }

    private void practice(float top) {
        ui.rect(0, 0, 400, ui.h, 0, PAPER, 0.93f);
        ui.dy = -scroll;
        float y = top + 80;
        ui.rect(20, y, 360, 92, 22, TEAL, 1);
        ui.text("Free rally", 42, y + 28, 21, 0, 0xFFFFFF, 1, true);
        ui.wrap("No score and no end. A patient partner sends every ball back to you.", 42, y + 52, 14, 0, 280, 0xFFFFFF, 0.95f, false);
        chevron(354, y + 46, 1, 0xFFFFFF);
        boolean tapFree = hit(20, y + ui.dy, 360, 92) && py > top + 62;
        y += 108;
        int chosen = -1;
        for (int i = 0; i < Drill.ALL.length; i++) {
            Drill d = Drill.ALL[i];
            ui.rect(20, y, 360, 70, 18, SAND, 1);
            ui.text(d.name, 40, y + 23, 17, 0, INK, 1, true);
            ui.wrap(d.hint, 40, y + 43, 12.5f, 0, 250, INK, 0.75f, false);
            int best = save.get("drill" + i, 0);
            if (best > 0) {
                ui.text(best + " / 10", 360, y + 29, 16, 1, TEAL, 1, true);
                ui.text("best", 360, y + 47, 12, 1, INK, 0.6f, false);
            } else chevron(350, y + 35, 1, INK);
            if (hit(20, y + ui.dy, 360, 70) && py > top + 62) chosen = i;
            y += 80;
        }
        ui.text("Replay first steps", 200, y + 18, 15, 0.5f, TEAL, 1, true);
        boolean again = hit(100, y + ui.dy, 200, 40) && py > top + 62;
        y += 60;
        scrollMax = Math.max(0, y - ui.h + 30);
        ui.dy = 0;
        if (header(top, "Practice")) go(Screen.HOME);
        else if (tapFree) start(new Play(this, Match.FREE_RALLY, null, Venue.ALL[venue], null, null, System.nanoTime(), "Free rally"));
        else if (chosen >= 0) {
            stepsAt = -1;
            drill(chosen);
        } else if (again) steps(0);
    }

    // ---- Player ------------------------------------------------------------------------------------------------

    private void player(float top) {
        ui.circle(36, top + 32, 19, PAPER, 0.95f);
        chevron(33.5f, top + 32, -1, INK);
        if (hit(8, top + 4, 60, 58)) {
            go(Screen.HOME);
            return;
        }
        float bottom = insetBottom / ui.scale();
        float y = ui.h - bottom - 440;
        sheet(y);
        int nt = choose(20, y + 16, 360, 38, new String[]{"Style", "Training", "Gear", "Look"}, tab);
        if (nt != tab) {
            tab = nt;
            scroll = 0;
        }
        float y0 = y + 66;
        if (tab == 0) tabStyle(y0);
        else if (tab == 1) tabTraining(y0);
        else if (tab == 2) tabGear(y0);
        else tabLook(y0);
        Look l = save.look();
        Look s = shownNear;
        if (l.skin != s.skin || l.hair != s.hair || l.style != s.style || l.shirt != s.shirt || l.bottom != s.bottom || l.trim != s.trim
                || l.skirt != s.skirt || l.build != s.build || l.racket != s.racket || l.shoe != s.shoe || shownHand != save.hand()) showNear(l, save.hand());
    }

    private void tabStyle(float y) {
        int at = save.at("kind", 0, 8);
        scrollMax = 0;
        for (int i = 0; i < 8; i++) {
            float x = 20 + (i % 2) * 182, yy = y + 4 + (i / 2) * 50;
            boolean on = i == at;
            ui.rect(x, yy, 178, 43, 15, on ? TEAL : SAND, 1);
            ui.text(Data.KINDS[i].name, x + 89, yy + 21.5f, 15.5f, 0.5f, on ? 0xFFFFFF : INK, 1, true);
            if (hit(x, yy, 178, 43)) save.put("kind", i);
        }
        ui.text(Data.KINDS[at].line, 200, y + 220, 14.5f, 0.5f, INK, 0.9f, true);
        Stats s = save.stats();
        for (int i = 0; i < 6; i++) {
            float x = 24 + (i % 2) * 182, yy = y + 250 + (i / 2) * 30;
            ui.text(Stats.NAMES[i], x, yy, 13, 0, INK, 0.9f, false);
            bar(x + 72, yy, 98, s.v[i], CORAL);
        }
        ui.text("Change this whenever you like. Your training stays with you.", 200, y + 347, 12.5f, 0.5f, INK, 0.65f, false);
    }

    private void tabTraining(float y) {
        scrollMax = 0;
        int pts = save.get("points", 0);
        ui.text(pts == 1 ? "1 practice point" : pts + " practice points", 28, y + 16, 18, 0, INK, 1, true);
        ui.wrap("Every finished match gives one, win or lose. The first win over someone gives another.", 28, y + 38, 12.5f, 0, 344, INK, 0.7f, false);
        Stats s = save.stats();
        for (int i = 0; i < 6; i++) {
            float yy = y + 92 + i * 44;
            int lv = save.level(i), cost = Save.cost(lv);
            ui.text(Stats.NAMES[i], 28, yy - 7, 15.5f, 0, INK, 1, true);
            for (int k = 0; k < 10; k++) ui.rect(28 + k * 23, yy + 8, 19, 6, 3, k < lv ? CORAL : INK, k < lv ? 1 : 0.12f);
            boolean can = lv < 10 && pts >= cost;
            if (lv >= 10) ui.text("Full", 346, yy + 2, 14, 0.5f, TEAL, 1, true);
            else {
                ui.rect(312, yy - 16, 66, 36, 18, can ? TEAL : INK, can ? 1 : 0.10f);
                ui.text("+  " + cost, 345, yy + 2, 16, 0.5f, can ? 0xFFFFFF : INK, can ? 1 : 0.5f, true);
                if (can && hit(304, yy - 20, 82, 44)) {
                    save.put("lv" + i, lv + 1);
                    save.add("points", -cost);
                    pts -= cost;
                    sound.play(Sound.TARGET, 0.6f, 0, 1);
                }
            }
        }
        ui.text("Start training again", 200, y + 354, 13.5f, 0.5f, TEAL, 0.95f, true);
        if (hit(100, y + 338, 200, 34)) {
            int back = 0;
            for (int i = 0; i < 6; i++) {
                for (int k = 0; k < save.level(i); k++) back += Save.cost(k);
                save.put("lv" + i, 0);
            }
            save.add("points", back);
        }
    }

    private int gearTab;

    private void tabGear(float y) {
        int ng = choose(60, y + 2, 280, 32, new String[]{"Racket", "String", "Shoes"}, gearTab);
        if (ng != gearTab) {
            gearTab = ng;
            scroll = 0;
        }
        String key = new String[]{"racket", "string", "shoe"}[gearTab];
        Data.Item[] items = gearTab == 0 ? Data.RACKETS : gearTab == 1 ? Data.STRINGS : Data.SHOES;
        int at = save.pick(key, items), have = save.beatenTotal();
        float listTop = y + 42;
        ui.clip(listTop, 1e9f);
        ui.dy = -scroll;
        float yy = listTop + 4;
        for (int i = 0; i < items.length; i++) {
            Data.Item it = items[i];
            boolean ok = it.wins <= have, on = i == at;
            // Rows slide under the tabs, so fade them out as they get there.
            float a = Math.max(0, Math.min(1, (yy + ui.dy - listTop + 14) / 14));
            ui.alpha = a;
            ui.rect(20, yy, 360, 68, 18, SAND, ok ? 1 : 0.55f);
            if (on) ui.ring2(20, yy, 360, 68, 18, 2.4f, TEAL);
            ui.circle(46, yy + 34, 12, it.color, ok ? 1 : 0.35f);
            ui.text(it.name, 70, yy + 18, 16, 0, INK, ok ? 1 : 0.55f, true);
            if (ok) {
                ui.text(it.line, 70, yy + 36, 12.5f, 0, INK, 0.7f, false);
                float x = 70;
                for (int k = 0; k < 6; k++) {
                    int v = Math.round(it.d[k] * 100);
                    if (v == 0) continue;
                    String t = (v > 0 ? "+" : "\u2013") + Math.abs(v) + " " + Stats.NAMES[k].toLowerCase(java.util.Locale.ROOT);
                    ui.text(t, x, yy + 54, 11.5f, 0, v > 0 ? 0x2F7F68 : 0xB5573A, 1, true);
                    x += ui.width(t, 11.5f, true) + 9;
                }
            } else {
                int left = it.wins - have;
                ui.text("Yours after beating " + left + " more " + (left == 1 ? "person" : "people"), 70, yy + 40, 12.5f, 0, INK, 0.65f, false);
            }
            if (ok && py > listTop && hit(20, yy + ui.dy, 360, 68)) save.put(key, i);
            yy += 76;
        }
        ui.alpha = 1;
        ui.dy = 0;
        ui.noClip();
        scrollMax = Math.max(0, yy - ui.h + 20);
    }

    private void swatches(float y, String label, String key, int[] c, int d) {
        ui.text(label, 28, y, 14, 0, INK, 0.9f, true);
        int at = save.at(key, d, c.length);
        float w = 272f / c.length, r = Math.min(12.5f, w * 0.44f);
        for (int i = 0; i < c.length; i++) {
            float x = 104 + (i + 0.5f) * w;
            if (i == at) ui.ring(x, y, r + 3, 2, INK, 1);
            ui.circle(x, y, i == at ? r - 0.5f : r, c[i], 1);
            ui.ring(x, y, r, 0.8f, INK, 0.2f);
            if (hit(x - w / 2, y - 17, w, 34)) save.put(key, i);
        }
    }

    private void tabLook(float y) {
        scrollMax = 0;
        swatches(y + 18, "Skin", "skin", Data.SKIN, 2);
        swatches(y + 54, "Hair", "hair", Data.HAIR, 1);
        int hs = save.at("hairstyle", 7, 8);
        for (int i = 0; i < 8; i++) {
            float x = 24 + (i % 4) * 89, yy = y + 78 + (i / 4) * 38;
            ui.rect(x, yy, 84, 32, 14, i == hs ? TEAL : SAND, 1);
            ui.text(Data.HAIR_NAMES[i], x + 42, yy + 16, 13, 0.5f, i == hs ? 0xFFFFFF : INK, 1, true);
            if (hit(x, yy, 84, 34)) save.put("hairstyle", i);
        }
        swatches(y + 176, "Shirt", "shirt", Data.CLOTH, 0);
        swatches(y + 212, save.get("skirt", 0) == 1 ? "Skirt" : "Shorts", "bottom", Data.CLOTH, 2);
        swatches(y + 248, "Trim", "trim", Data.CLOTH, 7);
        save.put("skirt", choose(24, y + 276, 170, 34, new String[]{"Shorts", "Skirt"}, save.get("skirt", 0)));
        save.put("left", choose(206, y + 276, 170, 34, new String[]{"Right", "Left"}, save.get("left", 0)));
        save.put("build", choose(24, y + 320, 352, 34, new String[]{"Slim", "Medium", "Broad"}, save.at("build", 1, 3)));
    }

    // ---- Journal -----------------------------------------------------------------------------------------------

    private void journal(float top) {
        ui.rect(0, 0, 400, ui.h, 0, PAPER, 0.95f);
        ui.dy = -scroll;
        float y = top + 92;
        String[][] rows = {
            {"Matches finished", "" + save.get("matches", 0)}, {"Matches won", "" + save.get("won", 0)},
            {"People beaten", save.beatenTotal() + " of 40"}, {"Longest rally in a match", save.get("longest", 0) + " shots"},
            {"Longest free rally", save.get("longestFree", 0) + " shots"}, {"Balls struck", "" + save.get("struck", 0)},
            {"Aces", "" + save.get("aces", 0)}, {"Winners", "" + save.get("winners", 0)}};
        for (String[] r : rows) {
            ui.text(r[0], 28, y, 16, 0, INK, 0.85f, false);
            ui.text(r[1], 372, y, 17, 1, INK, 1, true);
            ui.rect(28, y + 18, 344, 1, 0, INK, 0.08f);
            y += 38;
        }
        y += 18;
        ui.text("Places", 28, y, 19, 0, INK, 1, true);
        y += 26;
        for (int v = 0; v < 8; v++) {
            Venue q = Venue.ALL[v];
            boolean open = save.open(v);
            ui.rect(20, y, 360, 54, 17, SAND, open ? 1 : 0.5f);
            ui.rect(32, y + 11, 32, 32, 10, q.court, open ? 1 : 0.4f);
            ui.rect(36, y + 26, 24, 2, 1, q.lineCol, 0.9f);
            ui.text(q.name, 78, y + 19, 16, 0, INK, open ? 1 : 0.5f, true);
            ui.text(save.get("cup" + v, 0) > 0 ? "Club day won" : open ? "Club day still to win" : "Not open yet", 78, y + 37, 12.5f, 0, INK, open ? 0.7f : 0.45f, false);
            for (int i = 0; i < 5; i++) ui.circle(290 + i * 16, y + 27, 5, save.beaten(v * 5 + i) ? 0x6FAF9B : INK, save.beaten(v * 5 + i) ? 1 : 0.15f);
            y += 62;
        }
        scrollMax = Math.max(0, y - ui.h + 40);
        ui.dy = 0;
        if (header(top, "Journal")) go(Screen.HOME);
    }

    // ---- Settings ----------------------------------------------------------------------------------------------

    private float setY;
    private float setTop;

    private void option(String name, String note, String key, int d, String... v) {
        ui.text(name, 24, setY, 16.5f, 0, INK, 1, true);
        float h = note.isEmpty() ? 0 : ui.wrap(note, 24, setY + 21, 12.5f, 0, 352, INK, 0.7f, false);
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
        ui.rect(0, 0, 400, ui.h, 0, PAPER, 0.96f);
        ui.dy = -scroll;
        setTop = top + 62;
        setY = top + 92;
        option("Footwork help", "Light moves you towards the ball unless you tap. Full does all the running. Off leaves it to you.", "footwork", 1, "Off", "Light", "Full");
        option("Game pace", "", "pace", 1, "Slow", "Easy", "Normal", "Brisk");
        option("Opponents", "", "strength", 1, "Gentle", "Even", "Testing");
        option("Keep my aim inside the lines", "Balls can still drift out when you are stretched or tired.", "safe", 1, "Off", "On");
        option("Swipe strength", "How far and how hard the same swipe sends the ball.", "swipe", 1, "Softer", "Normal", "Stronger");
        option("Wait for me", "Opponents serve only after you tap.", "wait", 0, "Off", "On");
        option("Show where the ball will land", "", "marker", 1, "Off", "On");
        option("Show where I am aiming", "", "aim", 1, "Off", "On");
        option("Sounds of play", "", "vEffects", 3, "Off", "Low", "Medium", "Full");
        option("Sounds of the place", "", "vAmbience", 2, "Off", "Low", "Medium", "Full");
        option("Music", "", "vMusic", 1, "Off", "Low", "Medium", "Full");
        option("Vibration", "", "haptic", 1, "Off", "On");
        option("Moving scenery", "Petals, snow, leaves and water.", "motion", 1, "Still", "On");
        option("Open every place", "Play anywhere without beating anyone first.", "openall", 0, "Off", "On");
        ui.text(askReset ? "Tap again to erase everything" : "Erase progress", 200, setY + 8, 15, 0.5f, 0xB5573A, 1, true);
        boolean reset = py > setTop && hit(80, setY - 14 + ui.dy, 240, 44);
        setY += 50;
        ui.wrap("Everything is kept on this phone. Quiet Court never goes online.", 200, setY + 8, 12.5f, 0.5f, 300, INK, 0.6f, false);
        setY += 60;
        scrollMax = Math.max(0, setY - ui.h + 20);
        ui.dy = 0;
        if (header(top, "Settings")) go(Screen.HOME);
        else if (reset) {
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
            ui.circle(371, top + 37, 18, PAPER, 0.92f);
            ui.rect(364.5f, top + 30, 4, 14, 2, INK, 1);
            ui.rect(373.5f, top + 30, 4, 14, 2, INK, 1);
            return;
        }
        ui.rect(0, 0, 400, ui.h, 0, 0x14323A, 0.45f);
        float y = ui.h * 0.5f - 150;
        ui.shadow(40, y, 320, 300, 28, 0.3f);
        ui.rect(40, y, 320, 300, 28, PAPER, 1);
        ui.text("Paused", 200, y + 38, 24, 0.5f, INK, 1, true);
        if (button(70, y + 72, 260, 54, "Carry on", CORAL, 0xFFFFFF)) {
            paused = false;
            held = false;
            return;
        }
        ui.text("Footwork help", 200, y + 150, 13, 0.5f, INK, 0.75f, false);
        int f = save.at("footwork", 1, 3), nf = choose(70, y + 164, 260, 36, new String[]{"Off", "Light", "Full"}, f);
        if (nf != f) {
            save.put("footwork", nf);
            play.readSettings();
        }
        ui.text(play.m.mode == Match.FREE_RALLY ? "Finish" : "Leave the court", 200, y + 244, 16, 0.5f, TEAL, 1, true);
        ui.text(play.m.mode == Match.PLAY ? "Nothing is lost by stopping." : "", 200, y + 268, 12.5f, 0.5f, INK, 0.65f, false);
        if (hit(80, y + 220, 240, 60)) {
            paused = false;
            if (play.m.mode == Match.FREE_RALLY) free();
            cupRound = -1;
            Screen back = play.m.mode == Match.PLAY ? Screen.CIRCUIT : stepsAt >= 0 ? Screen.HOME : Screen.PRACTICE;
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
        openedLine = "";
        if (m.mode == Match.DRILL) {
            if (stepsAt >= 0) {
                if (stepsAt < 2) {
                    steps(stepsAt + 1);
                    return;
                }
                save.put("steps", 1);
            } else save.max("drill" + drillAt, m.drillHits);
            save.add("struck", m.drillBall);
            won = true;
            go(Screen.RESULT);
            return;
        }
        int wins = save.beatenTotal(), openBefore = opened();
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
            save.put("beat" + rivalId, 1);
            if (cupRound == 2) {
                cupWon = true;
                if (save.get("cup" + venue, 0) == 0) earned++;
                save.add("cup" + venue, 1);
            }
        }
        save.add("points", earned);
        int now2 = save.beatenTotal();
        if (opened() > openBefore) openedLine = Venue.ALL[opened() - 1].name + " is open";
        else for (Data.Item[] set : new Data.Item[][]{Data.RACKETS, Data.STRINGS, Data.SHOES}) for (Data.Item it : set)
            if (it.wins > wins && it.wins <= now2) openedLine = it.name + " is in your bag";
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

    private void result(float top) {
        Match m = play.m;
        float bottom = insetBottom / ui.scale();
        ui.rect(0, 0, 400, ui.h, 0, 0x14323A, 0.25f * Math.min(1, screenT * 3));
        float y = ui.h - bottom - 450 + 24 * Math.max(0, 1 - screenT * 4);
        sheet(y);
        if (m.mode == Match.DRILL) {
            boolean s = stepsAt >= 0;
            ui.text(s ? "That is all there is to it" : m.drill.name, 200, y + 44, 24, 0.5f, INK, 1, true);
            if (s) ui.wrap("Swipe to hit, tap to move, and serve as the ring opens. You can change how much help you get in Settings.", 200, y + 92, 16, 0.5f, 320, INK, 0.85f, false);
            else {
                ui.text(Integer.toString(m.drillHits), 200, y + 126, 64, 0.5f, TEAL, 1, true);
                ui.text("of " + m.drill.balls + " on target", 200, y + 172, 16, 0.5f, INK, 0.8f, false);
            }
            if (button(40, y + 250, 320, 58, s ? "Done" : "Once more", CORAL, 0xFFFFFF)) {
                if (s) afterResult(); else drill(drillAt);
                return;
            }
            if (!s) {
                ui.text("Back to practice", 200, y + 344, 16, 0.5f, TEAL, 1, true);
                if (hit(80, y + 320, 240, 48)) afterResult();
            }
            return;
        }
        Score sc = m.score;
        String head = cupWon ? "Club day is yours" : won ? "Your match" : play.rival.name + "\u2019s match";
        ui.text(head, 200, y + 40, 26, 0.5f, INK, 1, true);
        String a = Integer.toString(sc.tiebreakOnly ? sc.points[0] : sc.games[0]), b = Integer.toString(sc.tiebreakOnly ? sc.points[1] : sc.games[1]);
        ui.text(a + " \u2013 " + b, 200, y + 86, 40, 0.5f, TEAL, 1, true);
        ui.text("You", 118, y + 124, 13, 0.5f, INK, 0.7f, true);
        ui.text(play.rival.name, 282, y + 124, 13, 0.5f, INK, 0.7f, true);
        String[] n = {"Winners", "Aces", "Errors"};
        int[][] v = {m.winners, m.aces, m.errors};
        for (int i = 0; i < 3; i++) {
            float yy = y + 148 + i * 25;
            ui.text(n[i], 200, yy, 14.5f, 0.5f, INK, 0.8f, false);
            ui.text("" + v[i][0], 118, yy, 16, 0.5f, INK, 1, true);
            ui.text("" + v[i][1], 282, yy, 16, 0.5f, INK, 1, true);
        }
        ui.text("Longest rally: " + m.longestRally + " shots", 200, y + 226, 14.5f, 0.5f, INK, 0.8f, false);
        ui.rect(40, y + 246, 320, openedLine.isEmpty() ? 34 : 56, 17, SAND, 1);
        ui.text(earned == 1 ? "1 practice point" : earned + " practice points", 200, y + 263, 14.5f, 0.5f, INK, 1, true);
        if (!openedLine.isEmpty()) ui.text(openedLine, 200, y + 285, 14.5f, 0.5f, 0x2F7F68, 1, true);
        boolean more = cupRound >= 0 && cupRound < 2 && won;
        String go = more ? "Next: " + Data.ALL[cup[cupRound + 1]].name : cupRound >= 0 ? "Done" : "Play again";
        if (button(40, y + 316, 320, 56, go, CORAL, 0xFFFFFF)) {
            if (more) {
                cupRound++;
                startMatch(cup[cupRound], new Score(true, 5, cupRound & 1));
            } else if (cupRound >= 0) afterResult();
            else startMatch(rivalId, format());
            return;
        }
        if (cupRound < 0 || more) {
            ui.text(more ? "Stop here" : "Back to the circuit", 200, y + 402, 16, 0.5f, TEAL, 1, true);
            if (hit(80, y + 380, 240, 46)) afterResult();
        }
    }

    /** For checks: jump to a screen by name. */
    public void show(String name, int a, int b) {
        if (name.equals("RIVAL")) { rivalId = a; venue = a / 5; }
        if (name.equals("CIRCUIT") || name.equals("HOME")) venue = a;
        if (name.equals("PLAYER")) tab = b;
        if (name.equals("MATCH")) { cupRound = -1; startMatch(a, format()); return; }
        if (name.equals("DRILL")) { drill(a); return; }
        if (name.equals("STEPS")) { steps(a); return; }
        go(Screen.valueOf(name));
    }

    public Play play() {
        return screen == Screen.PLAY ? play : null;
    }

    public String screen() {
        return screen.name();
    }
}
