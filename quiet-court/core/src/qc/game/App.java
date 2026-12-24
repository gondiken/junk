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
        boolean live = screen == Screen.PLAY && play != null;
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
        if (fade > 0) {
            ui.slide = ui.dy = 0;
            float f = Math.min(1, fade);
            ui.rect(0, 0, 400, ui.h, 0, 0x1D4A52, f * f * (3 - 2 * f));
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
        float q = Math.max(0, 1 - screenT * 4.2f);
        ui.slide = 70 * q * q * q;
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

    /** The name of the game, with the ball for an "o" and rings spreading from it as on still water. */
    private void logo(float y) {
        ui.soft(-60, -90, 520, y + 190, 0, 0x14323A, 0.26f, 60);
        float size = 66, r = 19.5f, c = ui.width("C", size, true), u = ui.width("urt", size, true), all = c + 2 * r + 6 + u;
        float x = 200 - all / 2, bx = x + c + r + 2, by = y + 64;
        for (int i = 0; i < 3; i++) {
            float q = (clock / 7.8f + i / 3f) % 1, a = 0.30f * Math.min(1, q * 5) * (1 - q) * (1 - q);
            ui.ring(bx, by, r + 6 + 110 * q, 2.2f - 1.2f * q, 0xFFFFFF, a);
        }
        for (int k = 1; k >= 0; k--) {
            int col = k == 1 ? 0x14323A : 0xFFFFFF;
            float a = k == 1 ? 0.30f : 1, d = k * 2.2f;
            // Letters set a little apart, for a calmer line.
            String s = "quiet";
            float gap = 5, w = ui.width(s, 29, true) + gap * (s.length() - 1), at = x + 5;
            for (int i = 0; i < s.length(); i++) {
                String t = s.substring(i, i + 1);
                ui.text(t, at, y + 13 + d, 29, 0, col, a, true);
                at += ui.width(t, 29, true) + gap;
            }
            ui.text("C", x, by + d, size, 0, col, a, true);
            ui.text("urt", x + c + 2 * r + 6, by + d, size, 0, col, a, true);
            if (k == 1) ui.circle(bx, by + 4 + d, r, col, a);
        }
        picture(4, Data.BALLS[save.pick("ball", Data.BALLS)], bx, by + 4, r / 18.4f, 1);
    }

    private void home(float top) {
        logo(top + 40);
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
        ui.wrap(v.line, 200, top + 64, 14, 0.5f, 350, 0xFFFFFF, 0.95f, true);
        ui.text(v.surface.name + " court", 200, top + 88, 13, 0.5f, 0xFFFFFF, 0.9f, false);
        float bottom = insetBottom / ui.scale();
        float y = ui.h - bottom - 426;
        // Page dots and arrows
        for (int i = 0; i < 8; i++) ui.circle(200 + (i - 3.5f) * 15, y - 24, i == venue ? 5 : 3.4f, 0xFFFFFF, i == venue ? 1 : save.open(i) ? 0.75f : 0.35f);
        if (swiped != 0 && venue - swiped >= 0 && venue - swiped < 8) {
            venue -= swiped;
            sound.play(Sound.TAP, 0.5f, 0, 1);
            go(Screen.CIRCUIT);
            return;
        }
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
            face(ui, 52, yy + 29, 22, r.look, 1);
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

    /** A small portrait: hair, face and shirt in a round frame. */
    static void face(Ui ui, float x, float y, float r, Look l, float a) {
        ui.circle(x, y, r, Mesh.mix(l.trim, 0xFFFFFF, 0.62f), a);
        float k = r / 22, hy = y - 2 * k;
        // Shoulders, kept inside the frame.
        ui.rect(x - 12.5f * k, y + 10 * k, 25 * k, 9.5f * k, 8 * k, l.shirt, a);
        if (l.pattern != Look.PLAIN) ui.rect(x - 9 * k, y + 13.5f * k, 18 * k, 3 * k, 1.5f * k, l.second, a);
        if (l.style == Look.BOB) ui.rect(x - 11 * k, hy - 11 * k, 22 * k, 23 * k, 10 * k, l.hair, a);
        if (l.style == Look.TAIL) ui.rect(x + 5 * k, hy - 6 * k, 8 * k, 19 * k, 4 * k, l.hair, a);
        if (l.style == Look.BUN) ui.circle(x, hy - 12.5f * k, 4.8f * k, l.hair, a);
        if (l.style == Look.CURLY) for (int i = 0; i < 9; i++) {
            double t = Math.PI * (1.0 + (i - 0.5) / 7.0);
            ui.circle(x + (float) Math.cos(t) * 9.2f * k, hy - 1.5f * k + (float) Math.sin(t) * 9.2f * k, 4.2f * k, l.hair, a);
        }
        ui.rect(x - 3 * k, y + 5 * k, 6 * k, 7 * k, 3 * k, Mesh.mix(l.skin, 0, 0.12f), a);
        if (l.style != Look.SHAVED) ui.circle(x, hy - 1.2f * k, 10 * k, l.style == Look.CAP ? l.trim : l.hair, a);
        ui.rect(x - 8.6f * k, hy - (l.style == Look.SHAVED ? 10 : 5.2f) * k, 17.2f * k, (l.style == Look.SHAVED ? 19 : 14.2f) * k, 7.6f * k, l.skin, a);
        if (l.style == Look.CAP) ui.rect(x - 10.5f * k, hy - 5.6f * k, 21 * k, 3 * k, 1.5f * k, Mesh.mix(l.trim, 0, 0.18f), a);
        if (l.style == Look.BAND || l.style == Look.TAIL) ui.rect(x - 9.4f * k, hy - 5.8f * k, 18.8f * k, 3.2f * k, 1.2f * k, l.trim, a);
        for (int s = -1; s <= 1; s += 2) ui.circle(x + s * 3.5f * k, hy + 1.2f * k, 1.25f * k, 0x2E2A2C, a);
        ui.line(x - 2.2f * k, hy + 5.4f * k, x, hy + 6.2f * k, 1.1f * k, Mesh.mix(l.skin, 0x5A2018, 0.55f), a);
        ui.line(x, hy + 6.2f * k, x + 2.2f * k, hy + 5.4f * k, 1.1f * k, Mesh.mix(l.skin, 0x5A2018, 0.55f), a);
        ui.ring(x, y, r, 1.3f, INK, 0.14f * a);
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
        int met = save.get("beat" + rivalId, 0);
        ui.text(r.style.label + (r.hand < 0 ? ", left-handed" : "") + (met > 0 ? "  \u00b7  practising since you won" : ""), 28, y + 106, 14.5f, 0, TEAL, 1, true);
        Stats me = save.stats(), it = r.stats.plus(new float[]{-0.12f, 0, 0.10f}[save.at("strength", 1, 3)] + save.practised(rivalId));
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
            ui.rect(20, y, 360, 84, 18, SAND, 1);
            court(d, 52, y + 42);
            ui.text(d.name, 88, y + 23, 17, 0, INK, 1, true);
            ui.wrap(d.hint, 88, y + 44, 12.5f, 0, 214, INK, 0.75f, false);
            int best = save.get("drill" + i, 0);
            if (best > 0) {
                ui.text(best + " / 10", 360, y + 36, 16, 1, TEAL, 1, true);
                ui.text("best", 360, y + 54, 12, 1, INK, 0.6f, false);
            } else chevron(350, y + 42, 1, INK);
            if (hit(20, y + ui.dy, 360, 84) && py > top + 62) chosen = i;
            y += 94;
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

    /** A drill's court from above, with its target. */
    private void court(Drill d, float x, float y) {
        Venue v = Venue.ALL[venue];
        float k = 2.55f; // points per metre
        ui.rect(x - 17, y - 34, 34, 68, 5, v.apron, 1);
        ui.rect(x - 4.115f * k, y - 11.885f * k, 8.23f * k, 23.77f * k, 0, v.court, 1);
        for (int s = -1; s <= 1; s += 2) {
            ui.rect(x + s * 4.115f * k - 0.5f, y - 11.885f * k, 1, 23.77f * k, 0, v.lineCol, 0.9f);
            ui.rect(x - 4.115f * k, y + s * 11.885f * k - 0.5f, 8.23f * k, 1, 0, v.lineCol, 0.9f);
            ui.rect(x - 4.115f * k, y + s * 6.4f * k - 0.5f, 8.23f * k, 1, 0, v.lineCol, 0.9f);
        }
        ui.rect(x - 0.5f, y - 6.4f * k, 1, 12.8f * k, 0, v.lineCol, 0.9f);
        ui.rect(x - 13, y - 0.8f, 26, 1.6f, 0, INK, 0.75f);
        for (int i = 0; i < 2; i++) {
            float tx = d.targetX(i);
            if (i == 0 || tx != d.targetX(0)) ui.rect(x + (tx - d.hw) * k, y + (d.tz - d.hl) * k, 2 * d.hw * k, 2 * d.hl * k, 2, 0xFFE27A, 0.95f);
        }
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
        if (!l.same(shownNear) || shownHand != save.hand()) showNear(l, save.hand());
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
        int ng = choose(20, y + 2, 360, 34, new String[]{"Racket", "String", "Shoes", "Outfit", "Ball"}, gearTab);
        if (ng != gearTab) {
            gearTab = ng;
            scroll = 0;
        }
        String key = GEAR[gearTab];
        Data.Item[] items = SETS[gearTab];
        int at = save.pick(key, items);
        float listTop = y + 44;
        ui.clip(listTop, 1e9f);
        ui.dy = -scroll;
        float yy = listTop + 4;
        for (int i : order(items)) {
            Data.Item it = items[i];
            boolean ok = save.has(it), on = i == at;
            // Rows slide under the tabs, so fade them out as they get there.
            ui.alpha = Math.max(0, Math.min(1, (yy + ui.dy - listTop + 14) / 14));
            ui.rect(20, yy, 360, 72, 18, SAND, ok ? 1 : 0.55f);
            if (on) ui.ring2(20, yy, 360, 72, 18, 2.4f, TEAL);
            ui.rect(28, yy + 8, 56, 56, 14, 0xCBDDD6, ok ? 0.9f : 0.5f);
            picture(gearTab, it, 56, yy + 36, 1, ok ? 1 : 0.35f);
            ui.text(it.name, 98, yy + 19, 16.5f, 0, INK, ok ? 1 : 0.6f, true);
            if (ok) {
                float x = 98;
                boolean any = false;
                for (int k = 0; k < 6; k++) {
                    int v = Math.round(it.d[k] * 100);
                    if (v == 0) continue;
                    any = true;
                    String t = (v > 0 ? "+" : "\u2013") + Math.abs(v) + " " + Stats.NAMES[k].toLowerCase(java.util.Locale.ROOT);
                    if (x + ui.width(t, 11.5f, true) > 372) break;
                    ui.text(t, x, yy + 57, 11.5f, 0, v > 0 ? 0x2F7F68 : 0xB5573A, 1, true);
                    x += ui.width(t, 11.5f, true) + 9;
                }
                ui.text(it.line, 98, any ? yy + 38 : yy + 44, 12.5f, 0, INK, 0.7f, false);
            } else {
                ui.text(earn(it), 98, yy + 38, 12.5f, 0, INK, 0.75f, false);
                if (it.how != Data.CLUB) bar(98, yy + 55, 180, save.progress(it) / (float) it.wins, 0x6FAF9B);
            }
            if (ok && py > listTop && hit(20, yy + ui.dy, 360, 72)) save.put(key, i);
            yy += 80;
        }
        ui.alpha = 1;
        ui.dy = 0;
        ui.noClip();
        scrollMax = Math.max(0, yy - ui.h + 20);
    }

    /** A drawing of an item, about 50 points tall at scale 1. */
    private void picture(int set, Data.Item it, float x, float y, float k, float a) {
        if (set == 0) {
            float cx = x + 5 * k, cy = y - 7 * k, c = 0.80f, s = 0.60f; // leaning to the right
            for (int i = -2; i <= 2; i++) {
                float w = 9.4f * (float) Math.sqrt(1 - i * i / 8.5f), h = 12.2f * (float) Math.sqrt(1 - i * i / 8.5f);
                tilt(cx, cy, i * 3.6f, -h, i * 3.6f, h, c, s, 0.8f, 0x9AA6A8, 0.8f * a, k);
                tilt(cx, cy, -w, i * 4.6f, w, i * 4.6f, c, s, 0.8f, 0x9AA6A8, 0.8f * a, k);
            }
            tilt(cx, cy, -5.5f, 10.5f, 0, 20, c, s, 2.4f, it.color, a, k);
            tilt(cx, cy, 5.5f, 10.5f, 0, 20, c, s, 2.4f, it.color, a, k);
            for (int i = 0; i < 24; i++) {
                double t = 2 * Math.PI * i / 24, u = 2 * Math.PI * (i + 1) / 24;
                tilt(cx, cy, (float) Math.cos(t) * 10, (float) Math.sin(t) * 13, (float) Math.cos(u) * 10, (float) Math.sin(u) * 13, c, s, 2.8f, i >= 13 && i < 23 ? it.color2 : it.color, a, k);
            }
            tilt(cx, cy, 0, 20, 0, 33, c, s, 4.2f, 0x3B3E46, a, k);
        } else if (set == 1) {
            // A small coil.
            for (int i = 0; i < 4; i++) ui.ring(x, y, (19 - i * 3.4f) * k, 2.4f * k, i % 2 == 0 ? it.color : Mesh.mix(it.color, 0, 0.16f), a);
            ui.ring(x, y, 20 * k, 1, INK, 0.25f * a);
            ui.line(x + 14 * k, y + 12 * k, x + 21 * k, y + 19 * k, 2.2f * k, it.color, a);
        } else if (set == 2) {
            int d = Mesh.mix(it.color, 0, 0.18f);
            ui.rect(x - 19 * k, y - 11 * k, 17 * k, 21 * k, 6 * k, it.color, a);
            ui.rect(x - 19 * k, y - 1 * k, 39 * k, 12 * k, 7 * k, it.color, a);
            ui.line(x - 5 * k, y - 7 * k, x + 7 * k, y + 1 * k, 7 * k, it.color, a);
            ui.rect(x - 20 * k, y + 8 * k, 41 * k, 5 * k, 2.5f * k, light(it.color) ? 0xC9BFA8 : 0xF6F2E8, a);
            for (int i = 0; i < 3; i++) ui.line(x + (-4 + i * 4) * k, y + (-7 + i * 2.8f) * k, x + (-7.5f + i * 4) * k, y + (-1.5f + i * 2.8f) * k, 1.6f * k, light(it.color) ? d : 0xF6F2E8, a);
        } else if (set == 3) {
            Look l = save.look();
            if (it != Data.KITS[0]) Save.wear(l, (Data.Kit) it);
            else {
                l.shirt = Data.CLOTH[save.at("shirt", 0, 12)];
                l.trim = Data.CLOTH[save.at("trim", 7, 12)];
                l.bottom = Data.CLOTH[save.at("bottom", 2, 12)];
                l.pattern = Look.PLAIN;
            }
            shirt(l, x, y, k, a);
        } else {
            Data.Ball b = (Data.Ball) it;
            ui.circle(x, y, 18 * k, b.a, a);
            if (b.a != b.b) ui.rect(x - 18 * k, y, 36 * k, 18 * k, 18 * k, b.b, a);
            for (int s = -1; s <= 1; s += 2) for (int i = 0; i < 10; i++) {
                double t = -0.98 + 1.96 * i / 10, u = -0.98 + 1.96 * (i + 1) / 10;
                ui.line(x + s * (24.5f - 15 * (float) Math.cos(t)) * k, y + 15.5f * (float) Math.sin(t) * k, x + s * (24.5f - 15 * (float) Math.cos(u)) * k, y + 15.5f * (float) Math.sin(u) * k, 2.4f * k, b.seam, a);
            }
            ui.ring(x, y, 18.4f * k, 1.1f, INK, 0.22f * a);
        }
    }

    private void tilt(float cx, float cy, float ax, float ay, float bx, float by, float c, float s, float w, int col, float a, float k) {
        ui.line(cx + (ax * c - ay * s) * k, cy + (ax * s + ay * c) * k, cx + (bx * c - by * s) * k, cy + (bx * s + by * c) * k, w * k, col, a);
    }

    /** A folded-flat outfit, printed with the same design the character wears. */
    private void shirt(Look l, float x, float y, float k, float a) {
        int sleeve = l.pattern == Look.YOKE ? l.second : l.shirt;
        for (int s = -1; s <= 1; s += 2) {
            ui.line(x + s * 9 * k, y - 15 * k, x + s * 17 * k, y - 7 * k, 9 * k, s < 0 && l.pattern == Look.HALVES ? l.second : sleeve, a);
            ui.line(x + s * 14.5f * k, y - 3.4f * k, x + s * 20 * k, y - 8.6f * k, 2 * k, l.trim, a);
        }
        // The body is drawn as small cells that ask the design for their colour.
        int rows = 18, cols = 14;
        for (int i = 0; i < rows; i++) for (int j = 0; j < cols; j++) {
            double c = -1 + 2 * (j + 0.5) / cols;
            int col = l.pattern == Look.PLAIN ? l.shirt : l.clothAt(1.42f - 0.42f * (i + 0.5f) / rows, -Math.acos(c));
            ui.rect(x + (-11 + 22f * j / cols) * k, y + (-19 + 28f * i / rows) * k, (22f / cols + 0.25f) * k, (28f / rows + 0.25f) * k, 0, col, a);
        }
        ui.rect(x - 11 * k, y + 11 * k, 22 * k, 10 * k, 2.5f * k, l.bottom, a);
        ui.rect(x - 0.6f * k, y + 15 * k, 1.2f * k, 6 * k, 0, Mesh.mix(l.bottom, 0, 0.3f), a);
        ui.rect(x - 4.5f * k, y - 20 * k, 9 * k, 3.6f * k, 1.8f * k, l.trim, a);
    }

    static boolean light(int c) {
        return (c >> 16 & 255) * 0.3f + (c >> 8 & 255) * 0.59f + (c & 255) * 0.11f > 150;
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
        gained.clear();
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
        float h = 34 + n * 66, t = Math.max(0, 1 - Math.max(0, screenT - 0.35f) * 3);
        ui.slide = 60 * t * t;
        ui.alpha = 1 - t;
        float top = y - h - 14;
        ui.shadow(20, top, 360, h, 24, 0.22f);
        ui.rect(20, top, 360, h, 24, PAPER, 1);
        ui.text(n == 1 ? "New in your bag" : "New in your bag, " + gained.size() + " things", 200, top + 20, 14, 0.5f, TEAL, 1, true);
        for (int i = 0; i < n; i++) {
            int[] g = gained.get(i);
            Data.Item it = SETS[g[0]][g[1]];
            float yy = top + 34 + i * 66;
            picture(g[0], it, 60, yy + 28, 1, 1);
            ui.text(it.name, 98, yy + 18, 17, 0, INK, 1, true);
            ui.text(it.line, 98, yy + 38, 12, 0, INK, 0.7f, false);
            boolean on = save.pick(GEAR[g[0]], SETS[g[0]]) == g[1];
            float w = 66;
            ui.rect(306, yy + 10, w, 36, 18, on ? 0x6FAF9B : TEAL, 1);
            if (on) check(306 + w / 2, yy + 28, 0xFFFFFF);
            else ui.text("Use", 306 + w / 2, yy + 28, 14.5f, 0.5f, 0xFFFFFF, 1, true);
            if (!on && hit(298, yy + 4, w + 16, 48)) save.put(GEAR[g[0]], g[1]);
        }
        ui.alpha = 1;
        ui.slide = 0;
        return y;
    }

    private void result(float top) {
        Match m = play.m;
        float bottom = insetBottom / ui.scale();
        ui.rect(0, 0, 400, ui.h, 0, 0x14323A, 0.25f * Math.min(1, screenT * 3));
        float y = ui.h - bottom - (m.mode == Match.PLAY ? 440 : 390);
        if (m.mode == Match.PLAY && !gained.isEmpty()) y = prizes(y);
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
        ui.text("Longest rally: " + m.longestRally + " shots", 200, y + 224, 14.5f, 0.5f, INK, 0.8f, false);
        String line = earned == 1 ? "1 practice point" : earned + " practice points";
        ui.text(openedLine.isEmpty() ? line : line + "  \u00b7  " + openedLine, 200, y + 254, 14.5f, 0.5f, 0x2F7F68, 1, true);
        boolean more = cupRound >= 0 && cupRound < 2 && won;
        String go = more ? "Next: " + Data.ALL[cup[cupRound + 1]].name : cupRound >= 0 ? "Done" : "Play again";
        if (button(40, y + 282, 320, 56, go, CORAL, 0xFFFFFF)) {
            if (more) {
                cupRound++;
                startMatch(cup[cupRound], new Score(true, 5, cupRound & 1));
            } else if (cupRound >= 0) afterResult();
            else startMatch(rivalId, format());
            return;
        }
        if (cupRound < 0 || more) {
            ui.text(more ? "Stop here" : "Back to the circuit", 200, y + 370, 16, 0.5f, TEAL, 1, true);
            if (hit(80, y + 346, 240, 46)) afterResult();
        }
    }

    /** For checks: jump to a screen by name. */
    public void show(String name, int a, int b) {
        if (name.equals("RIVAL")) { rivalId = a; venue = a / 5; }
        if (name.equals("CIRCUIT") || name.equals("HOME")) venue = a;
        if (name.equals("PLAYER")) { tab = b; gearTab = Math.max(0, Math.min(4, a)); }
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
