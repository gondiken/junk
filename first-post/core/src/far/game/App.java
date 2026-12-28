package far.game;

import far.audio.Sound;
import far.gfx.*;
import far.sim.*;
import java.util.*;

/** Screens and flow. Touches arrive from the system thread and are handled at the start of the next frame. */
public final class App {
    public static final int DOWN = 0, MOVE = 1, UP = 2, CANCEL = 3;
    static final int HOME = 0, ROUTE = 1, PLAY = 2, LETTER = 3, BAG = 4, ALBUM = 5, WATER = 6, SETTINGS = 7;
    private static final int INK = Art.INK, PAPER = Art.PAPER, RED = Art.RED, NAVY = Art.NAVY, TEAL = Art.TEAL, FAINT = Art.FAINT;

    public final Sound sound = new Sound();
    public final Save save;
    private final Platform os;
    private final Ui ui;
    private final Art art;
    final Moves moves;
    final Island[] islands = new Island[Island.N];
    private Shaders shaders;
    World world;
    private Gl gl;
    Play play;
    private int w = 1, h = 1;
    private float top = 14, bottom = 10, inTop, inBottom;

    int screen = HOME, island;
    private int next = -1, tab, letterIsland, tier;
    private boolean leaving, paused, eraseAsk, watching;
    /** Watching something out of the album, rather than the move just finished. */
    private boolean fromAlbum;
    private float fade = 1, scroll, scrollV, scrollMax, clock, slam, letterT;
    private String earned;
    private Runnable then;

    // Pressable areas of the frame being shown.
    private static final class Zone { float x, y, w, h; int id; }
    private final List<Zone> zones = new ArrayList<Zone>(), last = new ArrayList<Zone>();
    private int held = -1, heldFinger = -1;
    private float hx, hy, hx0, hy0, hTime;
    private boolean dragging;

    // Touch queue between threads.
    private final Object lock = new Object();
    private final List<float[]> queue = new ArrayList<float[]>();
    private boolean backAsked, away;

    private final Man hero = new Man();
    private Motion heroMotion;
    private final Track heroStands = new Track();
    private int heroAt;
    private boolean heroHer;

    public App(Platform p, byte[] font, byte[] moveFile) {
        final Platform real = p;
        save = new Save(p);
        os = new Platform() {
            public String load() { return real.load(); }
            public void save(String t) { real.save(t); }
            public void tick(float s) { if (App.this.save.get("buzz", 1) == 1) real.tick(s); }
            public void exit() { real.exit(); }
            public void width(int n) { real.width(n); }
        };
        letters = new Ui.Font(font);
        ui = new Ui(letters);
        art = new Art(ui);
        moves = new Moves(moveFile);
        for (int i = 0; i < islands.length; i++) islands[i] = new Island(i);
        renew();
        int n = save.next();
        island = n < 0 ? Island.N - 1 : n / 10;
        sound.menus = save.get("songs", 0); sound.parties = save.get("cheers", 0);
        volumes();
    }

    /** The ball and the moves changed in 1.1, 1.2, 1.3 and 1.4. Stamps earned before keep their place and get the new move's own line. */
    private void renew() {
        if (save.get("rules", 1) >= 14) return;
        save.put("rules", 14);
        for (int l = 0; l < Moves.ALL; l++) if (save.solved(l)) {
            StringBuilder b = new StringBuilder();
            for (Move m : moves.story[l]) { if (b.length() > 0) b.append('/'); for (int i = 0; i < m.way.length; i++) b.append(i > 0 ? " " : "").append(m.way[i]); }
            save.text("move" + l, b.toString());
            save.put("boots" + l, 0);
        }
    }

    private final Ui.Font letters;
    private static final float[] VOL = {0, 0.35f, 0.65f, 1};

    private void volumes() {
        sound.effects = VOL[Math.max(0, Math.min(3, save.get("fx", 3)))];
        sound.music = VOL[Math.max(0, Math.min(3, save.get("music", 2)))];
        sound.ambience = VOL[Math.max(0, Math.min(3, save.get("air", 2)))];
    }

    // ---- From the device ---------------------------------------------------------------------------------------

    public void created(Gl g) {
        gl = g;
        shaders = new Shaders(g);
        World old = world;
        world = new World(g, shaders, letters);
        ui.lost();
        detail();
        world.cam.size(w, h);
        world.island(islands[island]);
        // A lost surface restarts the part being played; touches already finished are kept.
        if (old != null && screen == PLAY && play != null) { Play p = play; play = new Play(world, sound, os, save); play.book = moves; play.start(p.level, p.parts, islands[old.island.id], null); }
        else play = new Play(world, sound, os, save); play.book = moves;
    }

    public void resized(int w, int h) { this.w = Math.max(1, w); this.h = Math.max(1, h); if (world != null) world.cam.size(w, h); }
    public void insets(float t, float b) { inTop = t; inBottom = b; }

    public void touch(int action, int id, float x, float y, double time) {
        synchronized (lock) { if (queue.size() < 2000) queue.add(new float[]{action, id, x, y}); }
    }

    public void back() { synchronized (lock) { backAsked = true; } }

    /** Called when the app loses the screen: store progress and fall silent. */
    public void background() { synchronized (lock) { away = true; } sound.master = 0; }
    public void foreground() { sound.master = 1; }

    // ---- Moving about ------------------------------------------------------------------------------------------

    private void go(int s) {
        if (next >= 0) return;
        next = s;
        sound.play(Sound.PAGE, 0.5f, 0, 1);
    }

    private void go(int s, Runnable r) { if (next < 0) { go(s); then = r; } }

    void startLevel(final int level, final String replay) {
        final int is = level / 10;
        // The very first move starts at once; its island's letter comes before the second.
        if (replay == null && level != 0 && !save.solved(is * 10 + 1) && save.get("met" + is, 0) == 0) {
            letterIsland = is;
            leaving = false;
            save.put("met" + is, 1);
            go(LETTER, new Runnable() { public void run() { letterT = 0; } });
            after = level;
            return;
        }
        go(PLAY, new Runnable() { public void run() { watching = replay != null; paused = false; earned = null; play.start(level, moves.story[level], islands[is], replay); } });
    }

    private int after = -1;

    private void startWater(final int t) {
        tier = t;
        final int n = save.get("water" + t, 0), size = moves.extra[t].size();
        go(PLAY, new Runnable() { public void run() {
            watching = false; paused = false; earned = null;
            Move m = moves.extra[tier].get(n % size);
            Move other = n / size % 2 == 1 ? mirror(m) : null;
            if (other != null) m = other;
            play.start(-1, new Move[]{m}, islands[(n * 5 + tier) % Island.N], null);
        } });
    }

    /** The free move just finished, once more. It isn't kept in the album, so it is remembered only until the next one. */
    private void watchWater() {
        if (!watching) lastWater = play.record();
        final String r = lastWater;
        go(PLAY, new Runnable() { public void run() { watching = true; paused = false; earned = null; play.start(-1, play.parts, world.island, r); } });
    }
    private String lastWater;

    /** The same move the other way round, so the second time through feels new. Null when the mirrored way does not quite work out. */
    static Move mirror(Move m) {
        Field f = m.start.copy();
        for (Man q : f.men) { q.x = -q.x; q.hx = -q.hx; float[] r = q.route.clone(); for (int i = 0; i < r.length; i += 2) r[i] = -r[i]; q.route = r; r = q.carry.clone(); for (int i = 0; i < r.length; i += 2) r[i] = -r[i]; q.carry = r; }
        f.ballX = -f.ballX;
        StringBuilder b = new StringBuilder(Move.text(f)).append('|');
        for (int i = 0; i < m.way.length; i++) { Kick k = m.way[i]; b.append(i > 0 ? " " : "").append(new Kick(-k.tx, k.ty, k.tz, -k.bend, k.lift, k.shot)); }
        Move o = new Move(b.toString());
        return Moves.play(o, o.way, Boots.PLAIN).result == Field.GOAL ? o : null;
    }

    private void finish() {
        slam = 0;
        if (watching) return;
        if (play.level < 0) { save.put("water" + tier, save.get("water" + tier, 0) + 1); save.put("waterdone", save.get("waterdone", 0) + 1); save.flush(); return; }
        int before = save.solved(), l = play.level;
        boolean was = save.solved(l), wasFirst = save.first(l);
        // A clean stamp is never replaced by a messier one.
        if (!wasFirst || play.first) {
            save.text("move" + l, play.record());
            save.put("boots" + l, Gear.pick(save, "shoe", Gear.at(1)));
        }
        if (play.first) save.put("first" + l, 1);
        earned = was ? null : Gear.earned(before + 1);
        save.flush();
    }

    /** Where "Next" leads after a move. */
    private void onward() {
        if (play.level < 0) { startWater(tier); return; }
        if (watching && fromAlbum) { go(ALBUM); return; }
        final int is = play.level / 10;
        if (save.solvedAt(is) == 10 && save.get("left" + is, 0) == 0) {
            save.put("left" + is, 1);
            letterIsland = is; leaving = true; after = -1;
            go(LETTER, new Runnable() { public void run() { letterT = 0; } });
            return;
        }
        for (int k = 1; k <= 10; k++) {
            int l = is * 10 + (play.level % 10 + k) % 10;
            if (!save.solved(l) && playable(l)) { startLevel(l, null); return; }
        }
        toRoute(is);
    }

    private void toRoute(final int is) { go(ROUTE, new Runnable() { public void run() { island = is; } }); }

    /** The last match on an island waits for six of the others. */
    private boolean playable(int l) { return save.open(l / 10) && (l % 10 < 9 || save.solvedAt(l / 10) >= 6 || save.get("openall", 0) == 1); }

    // ---- Every frame -------------------------------------------------------------------------------------------

    public void frame(float dt, double time) {
        clock += dt;
        top = Math.max(14, inTop / (w / 400f)); bottom = Math.max(12, inBottom / (w / 400f));
        input();
        if (next >= 0) {
            fade += dt * 5.5f;
            if (fade >= 1) { fade = 1; screen = next; next = -1; scroll = scrollV = 0; eraseAsk = false; if (then != null) { Runnable r = then; then = null; r.run(); } }
        } else fade = Math.max(0, fade - dt * 4.5f);
        // Lists keep gliding after a flick.
        if (!dragging) { scroll += scrollV * dt; scrollV *= (float) Math.exp(-3.5 * dt); }
        if (scroll < 0) { scroll -= scroll * Math.min(1, dt * 14); if (!dragging) scrollV = 0; }
        if (scroll > scrollMax) { scroll -= (scroll - scrollMax) * Math.min(1, dt * 14); if (!dragging) scrollV = 0; }
        scrollMax = 0;
        ui.begin(w, h);
        zones.clear();
        // Next time the band goes on with the song after this one.
        if (save.get("songs", 0) != sound.menus) save.put("songs", sound.menus);
        if (save.get("cheers", 0) != sound.parties) save.put("cheers", sound.parties);
        if (screen == PLAY) {
            int was = play.state;
            play.frame(paused ? 0 : dt);
            if (was != Play.DONE && play.state == Play.DONE) finish();
            sound.place = world.island.id;
            sound.scene = play.cheering() ? Sound.PARTY : Sound.MATCH;
            hud(dt);
        } else {
            sound.scene = Sound.MENU; sound.heat = 0.7f;
            int is = screen == LETTER ? letterIsland : screen == HOME || screen == ROUTE || screen == BAG || screen == WATER ? island : world.island.id;
            // A new backdrop only while the curtain is closed, or gently when leafing through islands.
            world.island(islands[is]);
            sound.place = is;
            // Pages that cover the whole screen need nothing drawn behind them.
            if (screen != ALBUM && screen != SETTINGS) backdrop(dt);
            switch (screen) {
                case HOME: home(); break;
                case ROUTE: route(); break;
                case LETTER: letter(dt); break;
                case BAG: bag(); break;
                case ALBUM: album(); break;
                case WATER: water(); break;
                default: settings();
            }
        }
        if (fade > 0) curtain(fade);
        ui.flush(gl, shaders);
        last.clear();
        last.addAll(zones);
        if (heldFinger >= 0) hTime += dt;
        pace(dt);
    }

    private float slow, watch;

    /** Watches the time between frames; a phone that cannot keep up gets simpler shadows, then a smaller picture, and that is remembered. */
    private void pace(float dt) {
        if (fade > 0 || clock < 3) return;
        watch += dt;
        if (dt > 1 / 50f) slow += dt;
        if (watch < 4) return;
        if (slow > watch * 0.4f) { int q = Math.max(0, save.get("detail", 2) - 1); save.put("detail", q); save.flush(); detail(); clock = 0; }
        watch = slow = 0;
    }

    private void detail() {
        int q = save.get("detail", 2);
        world.quality = q == 2 ? 2 : 1;
        if (os != null) os.width(q == 0 ? 720 : 1080);
    }

    /** A sheet of security paper slides over the screen between places, its rosette turning. */
    private void curtain(float f) {
        float e = f * f * (3 - 2 * f), y = ui.h * (1 - e);
        ui.noClip();
        ui.dx = ui.dy = 0;
        ui.rect(0, y, 400, ui.h + 60, 0, PAPER, 1);
        ui.hatch(0, y, 400, ui.h + 60, 3.2f, 0.10f, 0.10f, INK, 0.35f);
        art.stripes(-10, y - 8, 430, 12);
        float cy = y + ui.h * 0.5f;
        ui.rosette(200, cy, 96, 168, 24, clock * 0.8f, 0.5f, NAVY, 0.75f);
        ui.rosette(200, cy, 52, 112, 14, -clock * 1.1f, 0.5f, RED, 0.75f);
        ui.circle(200, cy, 50, PAPER, 1);
        art.football(200, cy, 34, 0xFFFFFF, INK, clock * 3);
        art.ballShade(200, cy, 34);
    }

    // ---- Input -------------------------------------------------------------------------------------------------

    private void input() {
        List<float[]> q;
        boolean b, gone;
        synchronized (lock) {
            q = new ArrayList<float[]>(queue);
            queue.clear();
            b = backAsked; backAsked = false;
            gone = away; away = false;
        }
        float k = 400f / w;
        for (float[] e : q) {
            int a = (int) e[0], id = (int) e[1];
            float x = e[2] * k, y = e[3] * k;
            if (a == CANCEL) { held = heldFinger = -1; dragging = false; if (play != null) play.cancel(); continue; }
            if (a == DOWN) {
                if (next >= 0) continue;
                if (heldFinger < 0) {
                    Zone z = find(x, y);
                    if (z != null || screen != PLAY) { heldFinger = id; held = z == null ? -1 : z.id; hx = hx0 = x; hy = hy0 = y; hTime = 0; dragging = false; scrollV = 0; continue; }
                }
                if (screen == PLAY && !paused) play.down(id, e[2], e[3]);
            } else if (a == MOVE) {
                if (id == heldFinger) {
                    if (screen != PLAY && !dragging && Math.abs(y - hy0) > 8) { dragging = true; held = -1; }
                    if (dragging) { float d = hy - y; scroll += scroll < 0 || scroll > scrollMaxSeen ? d * 0.4f : d; scrollV = scrollV * 0.6f + d * 60 * 0.4f; }
                    hx = x; hy = y;
                } else if (screen == PLAY) play.move(id, e[2], e[3]);
            } else if (a == UP) {
                if (id == heldFinger) {
                    Zone z = find(x, y);
                    int was = held;
                    heldFinger = -1; held = -1;
                    boolean flick = screen == ROUTE && Math.abs(x - hx0) > 60 && Math.abs(x - hx0) > Math.abs(y - hy0) * 1.5f;
                    if (flick) turn(x < hx0 ? 1 : -1);
                    else if (z != null && z.id == was && next < 0) press(was);
                    dragging = false;
                } else if (screen == PLAY) play.up(id, e[2], e[3]);
            }
        }
        if (b && next < 0) backPressed();
        if (gone) { if (play != null) play.cancel(); held = heldFinger = -1; if (screen == PLAY && play.state != Play.DONE) paused = true; save.flush(); }
    }

    private float scrollMaxSeen;

    private Zone find(float x, float y) {
        for (int i = last.size() - 1; i >= 0; i--) { Zone z = last.get(i); if (x >= z.x && x <= z.x + z.w && y >= z.y && y <= z.y + z.h) return z; }
        return null;
    }

    private boolean zone(int id, float x, float y, float ww, float hh) {
        Zone z = new Zone();
        z.x = x; z.y = y; z.w = ww; z.h = hh; z.id = id;
        zones.add(z);
        return held == id;
    }

    /** Text buttons with their press area. */
    private void button(int id, float x, float y, float ww, float hh, String s, int fill, int ink, float size) { art.button(x, y, ww, hh, s, fill, ink, size, zone(id, x, y - 3, ww, hh + 8)); }

    private void backPressed() {
        if (screen == PLAY) {
            if (play.state == Play.DONE || watching) leave();
            else paused = !paused;
        } else if (screen == HOME) { save.flush(); os.exit(); }
        else if (screen == LETTER) closeLetter();
        else go(HOME);
    }

    private void leave() {
        if (watching && fromAlbum) go(ALBUM);
        else if (play.level < 0) go(WATER);
        else toRoute(play.level / 10);
        save.flush();
    }

    private void closeLetter() {
        if (after >= 0) { int l = after; after = -1; startLevel(l, null); }
        else if (leaving && letterIsland < Island.N - 1) toRoute(letterIsland + 1);
        else go(leaving ? HOME : ROUTE);
    }

    private void turn(int d) {
        int i = island + d;
        if (i < 0 || i >= Island.N) return;
        island = i;
        sound.play(Sound.PAGE, 0.5f, d * 0.4f, 1.1f);
    }

    private static final int CONT = 1, B_ROUTE = 2, B_BAG = 3, B_ALBUM = 4, B_WATER = 5, B_SET = 6, B_BACK = 7, PREV = 8, NEXT = 9, OPENED = 10,
            PAUSE = 11, UNDO = 12, LIFT = 13, RESUME = 14, AGAIN = 15, WAY = 16, LEAVE = 17, RETRY = 18, ON = 19, WATCH = 20, STORY = 21, ERASE = 22, KEEP = 23, SKIPW = 24,
            SEE = 60, TAB = 200, ITEM = 220, SKINS = 300, HAIRC = 320, STYLE = 340, BUILD = 355, TIER = 360, SETS = 400, LEVEL = 500, OLD = 1000;

    private void press(int id) {
        sound.play(Sound.TAP, 0.5f, 0, 1);
        os.tick(0.2f);
        if (id >= OLD) { fromAlbum = true; startLevel(id - OLD, save.text("move" + (id - OLD))); return; }
        if (id >= LEVEL) { if (playable(id - LEVEL)) startLevel(id - LEVEL, null); return; }
        if (id >= SETS) { set(id - SETS); return; }
        if (id >= TIER) { startWater(id - TIER); return; }
        if (id >= BUILD) { save.put("her", id - BUILD); return; }
        if (id >= STYLE) { save.put("style", id - STYLE); return; }
        if (id >= HAIRC) { save.put("hair", id - HAIRC); return; }
        if (id >= SKINS) { save.put("skin", id - SKINS); return; }
        if (id >= ITEM) {
            int i = id - ITEM;
            if (Gear.at(tab)[i] <= save.solved()) save.put(new String[]{"kit", "shoe", "ball", "ribbon"}[tab], i);
            return;
        }
        if (id >= TAB) { tab = id - TAB; scroll = 0; return; }
        if (id >= SEE) { play.visit(id - SEE); return; }
        switch (id) {
            case CONT: { int n = save.next(); if (n >= 0) startLevel(n % 10 == 9 && !playable(n) ? n - 9 : n, null); else go(WATER); break; }
            case B_ROUTE: go(ROUTE); break;
            case B_BAG: tab = 0; go(BAG); break;
            case B_ALBUM: go(ALBUM); break;
            case B_WATER: go(WATER); break;
            case B_SET: go(SETTINGS); break;
            case B_BACK: go(HOME); break;
            case PREV: turn(-1); break;
            case NEXT: turn(1); break;
            case OPENED: closeLetter(); break;
            case PAUSE: paused = true; break;
            case UNDO: case RETRY: play.rewind(); break;
            case LIFT: play.recentre(); break;
            case RESUME: paused = false; break;
            case AGAIN: paused = false; if (play.state == Play.DONE) { if (play.level < 0) save.put("water" + tier, Math.max(0, save.get("water" + tier, 1) - 1)); play.start(play.level, play.parts, world.island, null); } else play.again(); break;
            case WAY: paused = false; play.showWay(); break;
            case LEAVE: leave(); break;
            case ON: onward(); break;
            case WATCH: if (!watching) fromAlbum = false; if (play.level < 0) watchWater(); else startLevel(play.level, save.text("move" + play.level)); break;
            case STORY: letterIsland = island; leaving = save.get("left" + island, 0) == 1 && !leaving; after = -1; go(LETTER, new Runnable() { public void run() { letterT = 9; } }); break;
            case ERASE: if (eraseAsk) { save.clear(); save.flush(); island = 0; volumes(); go(HOME); } else eraseAsk = true; break;
            case KEEP: eraseAsk = false; break;
            default:
        }
    }

    // ---- Menus -------------------------------------------------------------------------------------------------

    private void backdrop(float dt) {
        world.calm = save.get("still", 0) == 1;
        float k = world.calm ? 0 : clock;
        Camera c = world.cam;
        c.tanV = 0.5f;
        boolean near = screen == HOME || screen == BAG;
        if (screen == BAG) {
            // Closer to whatever is being chosen.
            float g = 1 - (float) Math.exp(-6 * dt), low = tab == 1 || tab == 2 ? 1 : 0, face = tab == 4 ? 1 : 0;
            lookLow += (low - lookLow) * g; lookFace += (face - lookFace) * g;
            c.x = hero.x + 0.35f * (float) Math.sin(k * 0.21) - 0.1f * lookLow; c.y = 2.0f - 0.75f * lookLow - 0.05f * lookFace; c.z = hero.z + 5.6f - 2.5f * lookLow - 2.4f * lookFace;
            c.yaw = 0.03f * (float) Math.sin(k * 0.21); c.pitch = -0.36f - 0.20f * lookLow + 0.05f * lookFace;
        } else if (near) {
            c.x = hero.x + 0.35f * (float) Math.sin(k * 0.21); c.y = 2.15f;
            // On short screens step back, and always keep the boots just inside the picture.
            float back = 8.6f + 0.016f * Math.max(0, 860 - ui.h), foot = 1 - 2 * (ui.h - bottom - 256) / ui.h;
            c.z = hero.z + back;
            c.yaw = 0.03f * (float) Math.sin(k * 0.21); c.pitch = -(float) (Math.atan2(2.15, back - 0.6) + Math.atan(foot * c.tanV));
        } else if (screen == WATER || screen == LETTER) {
            c.x = world.island.boatX + 2 * (float) Math.sin(k * 0.07); c.y = screen == WATER ? 7 : 11; c.z = world.island.boatZ + (screen == WATER ? 42 : 50); c.yaw = 0.04f * (float) Math.sin(k * 0.07); c.pitch = screen == WATER ? -0.24f : 0.09f;
        } else {
            c.x = 5 * (float) Math.sin(k * 0.07); c.y = 7.5f; c.z = 27; c.yaw = 0.05f * (float) Math.sin(k * 0.07); c.pitch = -0.20f;
        }
        c.update();
        hero.x = 1.5f; hero.z = 14; hero.face = (float) Math.PI - 0.30f;
        world.begin(dt);
        Gear.Ball b = Gear.ball(save);
        world.ballLook(save.get("ball", 0), b.base, b.mark, b.kind);
        float hf = hero.face + 0.24f, hd = 0.60f;
        world.ballAt(hero.x + hd * (float) Math.sin(hf), Flight.R, hero.z - hd * (float) Math.cos(hf));
        world.netRest();
        if (near) {
            Look me = Gear.hero(save);
            if (heroMotion == null || me.her != heroHer) { heroHer = me.her; heroMotion = new Motion(Body.of(me.her), me.tall, 2); }
            hero.mood = Man.POSE;
            heroStands.cut(0); heroStands.add(hero);
            heroMotion.step(heroStands, ++heroAt, new ArrayList<Act>(), -9, c.x, c.y, c.z);
            world.close(true);
            world.person(heroMotion.out, me, hero.x, hero.z, 39, 0.28f);
        }
        world.scenery();
        if (!near) { world.particles(); return; }
        world.ballShade();
        Gear.Ribbon r = Gear.ribbon(save);
        world.marks(0, r.a, r.b, false);
        world.people();
        world.drawBall();
        world.particles();
    }

    /**
     * Every menu is one large stamp: toothed edge, a picture in the upper part and printed matter below it. The picture ends at y.
     * Returns the top of the picture.
     */
    private float stampPage(float y) {
        float t = Math.max(8, top - 6), b = ui.h - Math.max(6, bottom - 6), in = 17;
        int dark = Art.Mix.of(world.island.ink, 0x0C1020, 0.45f);
        ui.noClip();
        ui.rect(0, 0, 400, t + in, 0, PAGE, 1); ui.rect(0, t, in, y - t, 0, PAGE, 1); ui.rect(400 - in, t, in, y - t, 0, PAGE, 1);
        ui.rect(0, y, 400, ui.h - y, 0, PAGE, 1);
        ui.rule(in - 1, t + in - 1, 402 - 2 * in, y - t - in + 2, 1.4f, INK, 1);
        ui.rule(in - 4.5f, t + in - 4.5f, 409 - 2 * in, y - t - in + 9, 0.6f, INK, 0.7f);
        ui.window(5, t, 390, b - t, 12, dark, 1);
        pageBottom = b;
        return t + in;
    }

    /** The large sheets are a shade deeper than the pieces that lie on them. */
    private static final int PAGE = 0xF3E7CD;
    private float pageBottom, lookLow, lookFace;

    private void backSeal(float x, float y) {
        art.round(x, y, 17, zone(B_BACK, x - 29, y - 29, 60, 60));
        art.arrow(x - 1, y, 13, -1, INK);
    }

    /** Heading under the picture, between engraved bands. */
    private void title(String s, float y, float size) {
        ui.track = size * 0.10f;
        float ww = ui.width(s.toUpperCase(java.util.Locale.ROOT), size, true) / 2 + 14;
        ui.track = 0;
        art.cutText(s.toUpperCase(java.util.Locale.ROOT), 200, y, size, 0.5f, PAPER, INK, size * 0.10f);
        for (int i = -1; i <= 1; i += 2) for (int k = 0; k < 3; k++) { float a = 200 + i * ww, b = i < 0 ? 26 : 374; if (Math.abs(a - b) > 6) ui.rect(Math.min(a, b), y - 3.4f + k * 3, Math.abs(a - b), k == 1 ? 1.5f : 0.7f, 0, INK, 0.9f); }
    }

    private void home() {
        float y = ui.h - bottom - 236;
        float t = stampPage(y);
        art.logo(200, t + 24, Math.min(60, (y - t) * 0.19f), world.calm ? 0 : clock);
        int n = save.next(), s = save.solved();
        art.caps(n < 0 ? "Every letter delivered" : Island.NAME[n / 10] + "  \u00b7  " + (n % 10 + 1) + " of 10", 200, y + 20, 11.5f, 0.5f, INK, 1);
        button(CONT, 30, y + 34, 340, 66, n < 0 ? "Free play" : s == 0 ? "Play" : "Continue", RED, PAPER, 25);
        String[] name = {"Islands", "Stamps", "Kit bag", "Free play"};
        int[] id = {B_ROUTE, B_ALBUM, B_BAG, B_WATER}, c = {TEAL, 0xB8743A, NAVY, 0x5B6E9A};
        // Four stamps still joined together.
        for (int i = 0; i < 4; i++) {
            float x = 30 + i * 85, yy = y + 112;
            boolean d = zone(id[i], x, yy, 85, 98);
            if (d) yy += 2;
            ui.teeth(x + 1, yy + 2.5f, 85, 92, 7.1f, INK, 0.35f);
            ui.teeth(x, yy, 85, 92, 7.1f, PAPER, 1);
            ui.rect(x + 6, yy + 6, 73, 80, 0, c[i], 1);
            ui.hatch(x + 6, yy + 6, 73, 62, 2.1f, 0.60f, 0.06f, INK, 0.42f);
            art.sign(i, x + 42.5f, yy + 38, 25);
            ui.rect(x + 6, yy + 68, 73, 18, 0, PAPER, 1);
            ui.rule(x + 6, yy + 6, 73, 80, 1, INK, 1);
            ui.rect(x + 6, yy + 67.5f, 73, 0.8f, 0, INK, 1);
            art.caps(name[i], x + 42.5f, yy + 77, i == 3 ? 7.4f : 8.6f, 0.5f, INK, 1);
        }
        art.round(362, t + 20, 15, zone(B_SET, 334, t - 8, 60, 58));
        art.cog(362, t + 20, 8.5f, INK);
    }

    private void header(String s) {
        backSeal(40, top + 26);
        title(s, top + 26, 21);
    }

    /** Paper page covering the whole screen, with its title. */
    private void page(String s) {
        float t = top + 56;
        ui.noClip();
        ui.rect(0, 0, 400, t, 0, PAPER, 1);
        art.stripes(-10, t, 420, 7);
        ui.track = 21 * 0.10f;
        float ww = ui.width(s.toUpperCase(java.util.Locale.ROOT), 21, true) / 2 + 12;
        ui.track = 0;
        art.cutText(s.toUpperCase(java.util.Locale.ROOT), 200, top + 24, 21, 0.5f, PAPER, INK, 2.1f);
        for (int k = 0; k < 3; k++) { ui.rect(66, top + 20.6f + k * 3, Math.max(0, 134 - ww), k == 1 ? 1.5f : 0.7f, 0, INK, 0.9f); ui.rect(200 + ww, top + 20.6f + k * 3, Math.max(0, 184 - ww), k == 1 ? 1.5f : 0.7f, 0, INK, 0.9f); }
        backSeal(36, top + 24);
    }

    private void route() {
        Island is = islands[island];
        float gh = 268 + bottom, y = ui.h - gh - 28;
        float t = stampPage(y);
        backSeal(44, t + 24);
        title(is.NAME[island], y + 26, 22);
        y += 28;
        // The boat's track along the top of the sheet.
        for (int i = 0; i < Island.N; i++) {
            float x = 67 + i * 24.2f;
            if (i > 0) for (int k = 1; k < 3; k++) ui.circle(x - 24.2f + k * 8.07f, y + 28, 1, INK, 0.7f);
            int c = save.open(i) ? save.solvedAt(i) == 10 ? TEAL : RED : 0xCBBD9C;
            ui.circle(x, y + 28, i == island ? 9 : 5.2f, i == island ? INK : c, 1);
            if (i == island) ui.circle(x, y + 28, 6.8f, c, 1);
        }
        if (island > 0) art.round(38, y + 28, 15, zone(PREV, 12, y, 50, 54));
        if (island > 0) art.arrow(37, y + 28, 11, -1, INK);
        if (island < Island.N - 1) art.round(362, y + 28, 15, zone(NEXT, 338, y, 50, 54));
        if (island < Island.N - 1) art.arrow(363, y + 28, 11, 1, INK);
        if (!save.open(island)) {
            art.lock(200, y + 116, 30, FAINT);
            int need = 6 - save.solvedAt(island - 1);
            ui.wrap("The boat sails here after " + need + " more " + (need == 1 ? "stamp" : "stamps") + " from " + Island.NAME[island - 1] + ".", 200, y + 160, 15, 0.5f, 280, INK, 1, false);
            return;
        }
        int nxt = -1;
        for (int i = 0; i < 10 && nxt < 0; i++) if (!save.solved(island * 10 + i) && playable(island * 10 + i)) nxt = i;
        for (int i = 0; i < 10; i++) {
            float sw = 60, x = 26 + (i % 5) * 72, yy = y + 56 + (i / 5) * 90;
            int l = island * 10 + i;
            boolean d = zone(LEVEL + l, x - 5, yy - 4, 70, 86);
            if (d) yy += 2;
            if (save.solved(l)) art.stamp(x, yy, sw, is, i + 1, moves.drawing(l, save.text("move" + l), Gear.SHOES[Math.min(Gear.SHOES.length - 1, save.get("boots" + l, 0))].boots), save.first(l), 1);
            else art.empty(x, yy, sw, i + 1, playable(l), i == nxt);
        }
        if (save.get("met" + island, 0) == 1) {
            float ww = 150;
            boolean d = zone(STORY, 200 - ww / 2, y + 230, ww, 38);
            ui.italic = true;
            ui.text("Read the letter again", 200, y + 246, 15, 0.5f, d ? RED : NAVY, 1, false);
            ui.italic = false;
            ui.rect(136, y + 255, 128, 0.8f, 0, d ? RED : NAVY, 0.8f);
        }
    }

    private void letter(float dt) {
        letterT += dt;
        String[] a = Story.ARRIVE[letterIsland];
        float x = 26, ww = 348, hh = leaving ? 300 : 356, y = Math.max(top + 60, (ui.h - hh) / 2 - 20);
        float in = Math.min(1, letterT * 2.2f);
        in = 1 - (1 - in) * (1 - in);
        ui.dy = (1 - in) * 60;
        ui.rect(0, -80, 400, ui.h + 160, 0, 0x101A33, 0.30f);
        ui.shadow(x, y, ww, hh, 2, 0.35f);
        ui.rect(x, y, ww, hh, 0, PAPER, 1);
        ui.rosette(x + ww / 2, y + hh * 0.62f, 40, 120, 18, 0, 0.35f, NAVY, 0.10f);
        art.stripes(x + 1, y, ww - 2, 9);
        art.stripes(x + 1, y + hh - 9, ww - 2, 9);
        Island is = islands[letterIsland];
        art.stamp(x + ww - 80, y + 24, 54, is, letterIsland + 1, null, false, 1);
        art.postmark(x + ww - 84, y + 82, 17, INK, 0.45f);
        ui.text(leaving ? "Cast off" : a[0], x + 26, y + 44, 25, 0, INK, 1, true);
        art.caps(Island.NAME[letterIsland], x + 26, y + 70, 11.5f, 0, RED, 1);
        ui.italic = true;
        float yy = y + 122;
        if (leaving) ui.wrap(Story.LEAVE[letterIsland], x + 26, yy, 17, 0, ww - 52, INK, 1, false);
        else {
            yy += ui.wrap(a[1], x + 26, yy, 17, 0, ww - 52, INK, 1, false) + 12;
            ui.wrap(a[2], x + 26, yy, 17, 0, ww - 52, INK, Math.max(0, Math.min(1, letterT * 1.6f - 0.8f)), false);
        }
        ui.italic = false;
        button(OPENED, x + 74, y + hh + 24, 200, 54, leaving ? letterIsland == 7 ? "Same time next week" : letterIsland == Island.N - 1 ? "Post it" : "Sail on" : after >= 0 ? "Play" : "Back", RED, PAPER, leaving && letterIsland == 7 ? 17 : 20);
        ui.dy = 0;
    }

    private static final String[] TABS = {"Kits", "Boots", "Balls", "Ribbons", "You"};

    private void bag() {
        float y = ui.h * 0.47f;
        float t = stampPage(y);
        ui.sheet = pictures();
        backSeal(44, t + 24);
        float listTop = y + 48;
        int solved = save.solved();
        ui.clip(listTop + 4, pageBottom - 6);
        ui.dy = 0;
        if (tab == 4) {
            float yy = listTop + 24;
            ui.text("Skin", 24, yy, 14, 0, INK, 1, true);
            for (int i = 0; i < Gear.SKIN.length; i++) swatch(SKINS + i, 104 + i * 41, yy, Gear.SKIN[i], save.get("skin", 2) == i);
            yy += 52;
            ui.text("Hair", 24, yy, 14, 0, INK, 1, true);
            for (int i = 0; i < Gear.HAIR.length; i++) swatch(HAIRC + i, 92 + i * 30, yy, Gear.HAIR[i], save.get("hair", 1) == i);
            yy += 34;
            for (int i = 0; i < Gear.HAIRS.length; i++) {
                float x = 20 + (i % 4) * 91, z = yy + (i / 4) * 50;
                boolean on = save.get("style", Look.CAP) == i;
                label(x, z, 86, 42, on);
                ui.text(Gear.HAIRS[i], x + 43, z + 21, 13, 0.5f, on ? PAPER : INK, 1, true);
                zone(STYLE + i, x, z, 86, 42);
            }
            for (int i = 0; i < 2; i++) {
                float x = 202 + i * 91, z = yy + 100;
                boolean on = save.get("her", 0) == i;
                label(x, z, 86, 42, on);
                ui.text(i == 0 ? "He" : "She", x + 43, z + 21, 13, 0.5f, on ? PAPER : INK, 1, true);
                zone(BUILD + i, x, z, 86, 42);
            }
            scrollMax = 0;
        } else {
            int[] at = Gear.at(tab);
            int cur = Gear.pick(save, new String[]{"kit", "shoe", "ball", "ribbon"}[tab], at), cols = tab == 1 ? 1 : 3;
            float ch = tab == 1 ? 76 : 122, cw = tab == 1 ? 364 : 116;
            int[] order = Gear.order(at);
            for (int p = 0; p < at.length; p++) {
                int i = order[p];
                float x = 18 + (p % cols) * 124, yy = listTop + 14 + (p / cols) * (ch + 8) - scroll;
                if (yy > ui.h || yy + ch < listTop) continue;
                boolean open = at[i] <= solved, on = cur == i;
                ui.rect(x, yy, cw, ch, 0, on ? 0xE3E6E2 : Art.SAND, open ? 1 : 0.55f);
                ui.hatch(x, yy, cw, tab == 1 ? ch : ch - 28, 2.1f, 0.42f, 0.05f, on ? NAVY : INK, open ? 0.34f : 0.16f);
                if (tab != 1) ui.rect(x, yy + ch - 28, cw, 28, 0, PAPER, 1);
                ui.rule(x, yy, cw, ch, on ? 2.4f : 1, on ? RED : INK, open ? 1 : 0.5f);
                if (on) ui.rule(x + 4, yy + 4, cw - 8, ch - 8, 0.7f, RED, 0.9f);
                if (tab != 1) ui.rect(x, yy + ch - 28, cw, 0.8f, 0, INK, 0.8f);
                float a = open ? 1 : 0.42f;
                String name = tab == 0 ? Gear.KITS[i].name : tab == 1 ? Gear.SHOES[i].name : tab == 2 ? Gear.BALLS[i].name : Gear.RIBBONS[i].name;
                if (tab == 1) {
                    Gear.Shoe sh = Gear.SHOES[i];
                    thing(Gear.KITS.length + i, x + 4, yy + 2, 72, a);
                    ui.text(name, x + 84, yy + 21, 15.5f, 0, INK, a + .1f, true);
                    ui.italic = true;
                    ui.text(sh.note, x + 84, yy + 40, 12.5f, 0, INK, a, false);
                    ui.italic = false;
                    bar(x + 84, yy + 59, "Bend", (sh.boots.bend - .12f) / .17f, a);
                    bar(x + 216, yy + 59, "Shot", (sh.boots.shot - 18) / 9.5f, a);
                } else {
                    if (tab == 0) thing(i, x + 13, yy + 2, 90, a);
                    else if (tab == 2) thing(Gear.KITS.length + Gear.SHOES.length + i, x + 17, yy + 6, 82, a);
                    else art.ribbon(x + 58, yy + 48, 74, Gear.RIBBONS[i], a);
                    float nz = 11.5f;
                    while (ui.width(name, nz, true) > cw - 8) nz -= 0.4f;
                    ui.text(name, x + 58, yy + (open ? ch - 14 : ch - 19), nz, 0.5f, INK, a + .15f, true);
                }
                if (!open) {
                    if (tab == 1) art.caps("at " + at[i], x + cw - 10, yy + 21, 9, 1, NAVY, 1);
                    else art.caps("at " + at[i] + " stamps", x + 58, yy + ch - 8, 7.4f, 0.5f, NAVY, 1);
                }
                zone(ITEM + i, x, Math.max(listTop, yy), cw, Math.max(0, Math.min(ch, yy + ch - listTop)));
            }
            scrollMax = Math.max(0, (at.length + cols - 1) / cols * (ch + 8) + 30 + bottom - (ui.h - listTop));
        }
        ui.noClip();
        for (int i = 0; i < 5; i++) {
            float x = 18 + i * 73;
            boolean on = tab == i;
            zone(TAB + i, x, y + 2, 73, 48);
            label(x, y + 10, 72, 32, on);
            art.caps(TABS[i], x + 36, y + 26, 9.2f, 0.5f, on ? PAPER : INK, 1);
        }
        scrollMaxSeen = scrollMax;
    }

    /** A square printed label; the chosen one is inked in. */
    private void label(float x, float y, float ww, float hh, boolean on) {
        ui.rect(x, y, ww, hh, 0, on ? NAVY : PAPER, 1);
        ui.hatch(x, y, ww, hh, 2.1f, on ? 0.2f : 0.03f, on ? 0.6f : 0.26f, INK, on ? 0.5f : 0.35f);
        ui.rule(x, y, ww, hh, 1, INK, 1);
        if (on) ui.rule(x + 2.6f, y + 2.6f, ww - 5.2f, hh - 5.2f, 0.6f, PAPER, 0.8f);
    }

    /** One picture from the sheet of things. */
    private void thing(int i, float x, float y, float size, float a) { float k = 1f / World.WARD; ui.picture(x, y, size, size, i % World.WARD * k, i / World.WARD * k, k, k, a); }

    private int pictures() {
        Look[] a = new Look[Gear.KITS.length], b = new Look[Gear.SHOES.length];
        int[][] c = new int[Gear.BALLS.length][];
        for (int i = 0; i < a.length; i++) { Gear.Kit k = Gear.KITS[i]; a[i] = new Look(0, 0, 0, k.shirt, k.second, k.pattern, k.shorts, k.socks, 0, 0); }
        for (int i = 0; i < b.length; i++) b[i] = new Look(0, 0, 0, 0, Gear.SHOES[i].line, 0, 0, 0, Gear.SHOES[i].colour, 0);
        for (int i = 0; i < c.length; i++) c[i] = new int[]{Gear.BALLS[i].base, Gear.BALLS[i].mark, Gear.BALLS[i].kind};
        return world.wardrobe(a, b, c);
    }

    private void bar(float x, float y, String s, float v, float a) {
        ui.text(s, x, y, 11, 0, INK, a, true);
        for (int i = 0; i < 8; i++) { ui.rect(x + 34 + i * 9.3f, y - 4, 7.4f, 8, 0, i < Math.round(1 + 7 * Math.max(0, Math.min(1, v))) ? TEAL : PAPER, a); ui.rule(x + 34 + i * 9.3f, y - 4, 7.4f, 8, 0.7f, INK, a); }
    }

    private void swatch(int id, float x, float y, int c, boolean on) {
        if (on) { ui.seal(x, y, 16, 20, RED, 1); ui.circle(x, y, 13, PAPER, 1); }
        ui.circle(x, y, 11, c, 1);
        ui.ring(x, y, 11, 1, INK, 1);
        zone(id, x - 15, y - 21, 30, 42);
    }

    private void album() {
        ui.rect(0, 0, 400, ui.h + 40, 0, 0xEDE1C6, 1);
        ui.hatch(0, 0, 400, ui.h + 40, 4.2f, 0.10f, 0.10f, INK, 0.22f);
        int solved = save.solved(), firsts = 0;
        for (int i = 0; i < Moves.ALL; i++) if (save.first(i)) firsts++;
        float y = top + 78 - scroll, y0 = y;
        ui.text(solved + " of " + Moves.ALL + " stamps", 24, y, 15, 0, INK, 1, true);
        ui.text(firsts + " first class", 376, y, 15, 1, RED, 1, true);
        y += 22;
        String[] c = Gear.coming(solved);
        ui.text(c == null ? "Everything in the kit bag is yours." : "Next in " + c[0] + ": " + c[1], 24, y, 12.5f, 0, INK, 0.8f, false);
        y += 26;
        if (solved == 0) ui.wrap("Every move you finish becomes a stamp, drawn from your own passes and shots. Tap one to watch it again.", 200, y + 50, 16, 0.5f, 290, INK, 0.9f, false);
        for (int i = 0; i < Island.N; i++) {
            int n = save.solvedAt(i);
            if (n == 0) continue;
            float rows = (n + 3) / 4, bh = 48 + rows * 114;
            if (y < ui.h && y + bh > 0) {
                ui.rect(12, y, 376, bh, 0, PAPER, 1);
                ui.rule(16, y + 4, 368, bh - 8, 1, INK, 0.9f);
                ui.rule(19, y + 7, 362, bh - 14, 0.5f, INK, 0.6f);
                art.caps(Island.NAME[i], 30, y + 24, 14, 0, INK, 1);
                ui.italic = true;
                ui.text(n + " of 10", 370, y + 24, 14, 1, INK, 0.8f, false);
                ui.italic = false;
                int k = 0;
                for (int j = 0; j < 10; j++) {
                    int l = i * 10 + j;
                    if (!save.solved(l)) continue;
                    float x = 25 + (k % 4) * 90, yy = y + 42 + (k / 4) * 114;
                    k++;
                    if (yy > ui.h || yy + 110 < 0) continue;
                    if (yy + 100 > top + 56) if (zone(OLD + l, x, Math.max(yy, top + 60), 80, Math.min(100, yy + 100 - top - 60))) yy += 2;
                    art.stamp(x, yy, 80, islands[i], j + 1, moves.drawing(l, save.text("move" + l), Gear.SHOES[Math.min(Gear.SHOES.length - 1, save.get("boots" + l, 0))].boots), save.first(l), 1);
                }
            }
            y += bh + 12;
        }
        scrollMax = scrollMaxSeen = Math.max(0, y - y0 + top + 78 + bottom - ui.h);
        page("Stamp album");
    }

    private void water() {
        float y = ui.h - 372 - bottom;
        float t = stampPage(y);
        backSeal(44, t + 24);
        title("Free play", y + 28, 22);
        ui.italic = true;
        ui.wrap("One move after another, for as long as you like. Nothing is counted against you.", 200, y + 62, 15, 0.5f, 310, INK, 0.95f, false);
        ui.italic = false;
        int[] c = {TEAL, NAVY, RED};
        for (int i = 0; i < 3; i++) {
            float yy = y + 112 + i * 78;
            boolean d = zone(TIER + i, 28, yy, 344, 66);
            art.button(28, yy, 344, 68, "", c[i], PAPER, 10, d);
            if (d) yy += 2.2f;
            for (int q = 0; q < 2; q++) { ui.weightUp = q == 0 ? 0.13f : 0; float o = q == 0 ? 0.6f : 0; int ic = q == 0 ? INK : PAPER; art.caps(Story.TIERS[i], 48 + o, yy + 25 + o, 16, 0, ic, 1); ui.text(Story.TIER_NOTES[i], 48 + o, yy + 46 + o, 13, 0, ic, 1, true); }
            ui.weightUp = 0;
            art.arrow(348, yy + 34, 17, 1, PAPER);
        }
    }

    private static final String[] STEPS = {"Off", "Low", "Mid", "Full"};
    private static final String[][] SW = {{"buzz", "Vibration", "1"}, {"rings", "Show how far defenders reach", "1"}, {"still", "Keep the scenery still", "0"}, {"openall", "Open every island", "0"}};

    private void settings() {
        ui.rect(0, 0, 400, ui.h + 40, 0, 0xEDE1C6, 1);
        ui.hatch(0, 0, 400, ui.h + 40, 4.2f, 0.10f, 0.10f, INK, 0.22f);
        page("Settings");
        float y = top + 82;
        String[] n = {"Effects", "Music", "Birds"}, k = {"fx", "music", "air"};
        int[] d = {3, 2, 2};
        for (int i = 0; i < 3; i++) {
            ui.text(n[i], 24, y + 20, 16, 0, INK, 1, true);
            for (int j = 0; j < 4; j++) {
                boolean on = save.get(k[i], d[i]) == j;
                label(130 + j * 63, y, 59, 40, on);
                ui.text(STEPS[j], 159.5f + j * 63, y + 20, 14, 0.5f, on ? PAPER : INK, 1, true);
                zone(SETS + i * 4 + j, 130 + j * 63, y - 4, 60, 48);
            }
            y += 56;
        }
        y += 8;
        for (int i = 0; i < SW.length; i++) {
            boolean on = save.get(SW[i][0], Integer.parseInt(SW[i][2])) == 1;
            ui.rect(16, y, 368, 50, 0, PAPER, 1);
            ui.rule(16, y, 368, 50, 1, INK, 0.9f);
            ui.text(SW[i][1], 32, y + 25, 15, 0, INK, 1, true);
            ui.rect(336, y + 13, 24, 24, 0, 0xFFFFFF, 1);
            ui.rule(336, y + 13, 24, 24, 1.4f, INK, 1);
            // Crossed off in pen.
            if (on) { ui.line(340, y + 26, 346, y + 33, 3.2f, RED, 1); ui.line(346, y + 33, 361, y + 12, 3.2f, RED, 1); }
            zone(SETS + 20 + i, 16, y, 368, 50);
            y += 58;
        }
        y += 14;
        if (eraseAsk) {
            ui.text("Erase every stamp and start again?", 200, y + 8, 14.5f, 0.5f, INK, 1, true);
            button(ERASE, 40, y + 28, 150, 46, "Erase", RED, PAPER, 16);
            button(KEEP, 210, y + 28, 150, 46, "Keep them", PAPER, INK, 16);
        } else {
            boolean p = zone(ERASE, 100, y - 8, 200, 44);
            ui.text("Start over", 200, y + 14, 15, 0.5f, p ? INK : RED, 1, true);
        }
        ui.wrap("An original game made for one phone. No adverts, no accounts, nothing to buy, and nothing leaves this device.", 200, ui.h - bottom - 40, 12, 0.5f, 320, INK, 0.65f, false);
    }

    private void set(int i) {
        if (i < 12) { save.put(new String[]{"fx", "music", "air"}[i / 4], i % 4); volumes(); }
        else { String[] s = SW[i - 20]; save.put(s[0], 1 - save.get(s[0], Integer.parseInt(s[2]))); }
        save.flush();
    }

    // ---- While playing -----------------------------------------------------------------------------------------

    private void hud(float dt) {
        String name = play.level >= 0 ? Story.MOVES[play.level / 10][play.level % 10] : "Free play";
        boolean done = play.state == Play.DONE;
        if (!done) {
            if (play.level >= 0) score();
            // The name of the move only while things get going.
            boolean teach = !watching && !paused && play.teach();
            String nm = watching ? "Watching" : teach ? "Tap the ball to lift it" : name;
            float show = watching || teach || play.level < 0 || paused ? 1 : play.foe ? 0 : play.state == Play.INTRO ? 1 : play.state == Play.AIM && play.touches() == 0 ? Math.max(0, 1 - play.t * 2) : 0, at = play.level >= 0 ? top + 47 : top + 22;
            if (show > 0) {
                ui.track = 1.5f;
                float tw = ui.width(nm.toUpperCase(java.util.Locale.ROOT), 9.5f, true) + 24;
                ui.track = 0;
                ui.alpha = show;
                ui.rect(200 - tw / 2, at - 9, tw, 18, 0, PAPER, 1);
                art.caps(nm, 200, at, 9.5f, 0.5f, INK, 1);
                ui.alpha = 1;
            }
            art.round(34, top + 22, 18, zone(watching ? LEAVE : PAUSE, 6, top - 6, 58, 58));
            if (watching) art.arrow(33, top + 22, 13, -1, INK);
            else { ui.line(29.5f, top + 15.5f, 29.5f, top + 28.5f, 4, INK, 1); ui.line(38.5f, top + 15.5f, 38.5f, top + 28.5f, 4, INK, 1); }
        }
        if (play.canUndo() && !play.drawing) {
            art.round(366, top + 22, 18, zone(UNDO, 338, top - 6, 58, 58));
            art.undo(366, top + 22, 14, INK);
        }
        if (play.state == Play.AIM && !watching && !paused) {
            float y = ui.h - bottom - 62;
            // A tab at the edge for a team-mate who stands outside the picture; pressing it goes over to them.
            float[][] lastY = new float[2][8];
            int[] used = new int[2];
            for (int i = 0; i < play.f.men.length; i++) {
                float[] at = play.beyond(i);
                if (at == null) continue;
                float k = w / 400f, tx = Math.max(17, Math.min(383, at[0] / k)), ty = Math.max(top + 60, Math.min(ui.h - bottom - 24, at[1] / k));
                // Two on the same edge stand one above the other.
                int side = tx < 200 ? 0 : 1;
                float step = ty > ui.h * 0.7f ? -38 : 38;
                for (int k0 = 0; k0 < used[side]; k0++) if (Math.abs(ty - lastY[side][k0]) < 37) { ty = lastY[side][k0] + step; k0 = -1; }
                if (used[side] < lastY[side].length) lastY[side][used[side]++] = ty;
                boolean on = !play.drawing && zone(SEE + i, tx - 28, ty - 28, 56, 56);
                ui.circle(tx + 1, ty + 1.5f, 15, INK, 0.4f); ui.circle(tx, ty, 15, on ? INK : PAPER, 1); ui.circle(tx, ty, 13, INK, 1);
                ui.circle(tx, ty - 4, 3.6f, PAPER, 1); ui.rect(tx - 5.5f, ty + 0.8f, 11, 7.2f, 3, PAPER, 1);
                // Beyond the line: with a pennant, as on the pitch.
                if (play.pre.offside(i)) { float in = side == 0 ? 1 : -1, px = tx + in * 13; ui.rect(px - 0.8f, ty - 25, 1.6f, 20, 0.5f, INK, 1); ui.rect(in > 0 ? px : px - 13, ty - 25, 13, 8.5f, 1, Play.FLAG, 1); }
            }
            // Only when the view has been moved: a ball in a seal, to go back to it.
            if (play.moved && !play.drawing) {
                art.round(362, y + 26, 21, zone(LIFT, 330, y - 6, 66, 66));
                art.football(362, y + 26, 11, 0xFFFFFF, INK, 0);
            }
        }
        Kick s = play.shot();
        if (s != null) {
            // The small picture of the goal only appears when the goal itself is too far off to aim at.
            float gl0 = world.cam.project(-3.66f, 1, 0)[0], gr = world.cam.project(3.66f, 1, 0)[0], k = w / 400f;
            float[] at = world.cam.project(s.tx, s.ty, 0);
            ui.ring(at[0] / k, at[1] / k, 10, 3, RED, 1);
            ui.ring(at[0] / k, at[1] / k, 7, 1.4f, PAPER, 1);
            if (gr - gl0 < 0.42f * w) goalWindow(s);
        }
        if (play.state == Play.LOST && play.t > 0.55f) {
            float in = Math.min(1, (play.t - 0.55f) * 5), y = ui.h - bottom - 176 * in;
            art.sheet(16, y, 368, 220);
            float hit = Math.max(0, Math.min(1, (play.t - 0.85f) * 6));
            if (hit > 0) art.struck("RETURN TO SENDER", 296, y + 26, 11.5f + 5 * (1 - hit), -0.07f, RED, 0.9f * hit);
            ui.italic = true;
            float ls = 18f;
            while (ui.width(play.lostText(), ls, false) > 186) ls -= 0.4f;
            ui.text(play.lostText(), 34, y + 30, ls, 0, INK, 1, false);
            ui.italic = false;
            button(RETRY, 36, y + 50, 328, 54, "Try again", RED, PAPER, 20);
            boolean way = play.losses >= 3;
            button(AGAIN, 36, y + 118, way ? 156 : 328, 42, "From the start", PAPER, INK, 14.5f);
            if (way) button(WAY, 208, y + 118, 156, 42, "Show me a way", PAPER, INK, 14.5f);
        }
        if (done) result(dt);
        if (paused) {
            ui.rect(0, 0, 400, ui.h + 40, 0, 0x101A33, 0.5f);
            float y = ui.h / 2 - 150;
            zone(0, 0, 0, 400, ui.h);
            art.sheet(46, y, 308, 304);
            ui.text(name, 200, y + 37, 20, 0.5f, INK, 1, true);
            button(RESUME, 74, y + 62, 252, 50, "Carry on", RED, PAPER, 18);
            button(AGAIN, 74, y + 124, 252, 44, "From the start", PAPER, INK, 16);
            button(WAY, 74, y + 180, 252, 44, "Show me a way", PAPER, INK, 16);
            button(LEAVE, 74, y + 236, 252, 44, "Leave", PAPER, INK, 16);
        }
    }

    /** Ours on the left, theirs on the right, each number beside its shirt's colours; a new one comes down like a rubber stamp. */
    private void score() {
        int is = play.level / 10, away = Gear.away(save, is), trim = Gear.trim(save, is);
        Gear.Kit k = Gear.kit(save);
        float y = top + 6, x = 200;
        ui.rect(x - 60 + 1, y + 2, 120, 31, 0, INK, 0.35f);
        ui.rect(x - 60, y, 120, 31, 0, PAPER, 1);
        ui.rect(x - 57, y + 3, 10, 25, 0, k.shirt, 1); ui.rect(x - 47, y + 3, 4, 25, 0, k.second, 1);
        ui.rect(x + 47, y + 3, 10, 25, 0, away, 1); ui.rect(x + 43, y + 3, 4, 25, 0, trim, 1);
        ui.line(x - 42.5f, y + 3, x - 42.5f, y + 28, 0.7f, INK, 0.8f); ui.line(x + 42.5f, y + 3, x + 42.5f, y + 28, 0.7f, INK, 0.8f);
        ui.rule(x - 58, y + 2, 116, 27, 0.8f, INK, 1);
        float hit = Math.max(0, Math.min(1, play.fresh() * 5)), big = 21 + (play.fresh() < 1 ? 16 * (1 - hit) : 0);
        boolean theirs = play.foe;
        ui.text("" + play.ours(), x - 26, y + 14.5f, theirs ? 21 : big, 0.5f, INK, 1, true);
        ui.text("" + play.theirs(), x + 26, y + 14.5f, theirs ? big : 21, 0.5f, INK, 1, true);
        ui.text(play.minute() + "\u2019", x, y + 15.5f, 11, 0.5f, INK, 0.75f, false);
    }

    /** A close view of the goal while a shot is being drawn, since a finger can hide the real one. */
    private void goalWindow(Kick s) {
        float k = 25, gw = Flight.GW * k, gh = Flight.GH * k, cx = 200, base = top + 142;
        art.sheet(cx - gw - 40, base - gh - 34, gw * 2 + 80, gh + 56);
        ui.rect(cx - gw - 28, base, gw * 2 + 56, 10, 3, world.island.tint, 1);
        for (int i = 1; i < 14; i++) ui.line(cx - gw + i * gw / 7, base - gh, cx - gw + i * gw / 7, base, 0.8f, 0xC5C2C0, 1);
        for (int i = 1; i < 5; i++) ui.line(cx - gw, base - gh * i / 5, cx + gw, base - gh * i / 5, 0.8f, 0xC5C2C0, 1);
        float kx = cx + play.keeperX() * k;
        int g = play.keeperShirt();
        ui.rect(kx - 8, base - 36, 16, 24, 5, g, 1); ui.circle(kx, base - 42, 6, INK, 1); ui.line(kx - 5, base - 13, kx - 6, base, 5, INK, 1); ui.line(kx + 5, base - 13, kx + 6, base, 5, INK, 1);
        ui.line(cx - gw - 2, base, cx - gw - 2, base - gh - 2, 4.5f, INK, 1); ui.line(cx + gw + 2, base, cx + gw + 2, base - gh - 2, 4.5f, INK, 1); ui.line(cx - gw - 2, base - gh - 2, cx + gw + 2, base - gh - 2, 4.5f, INK, 1);
        float x = cx + Math.max(-Flight.GW - 1.4f, Math.min(Flight.GW + 1.4f, s.tx)) * k, y = base - Math.min(Flight.GH + 1.2f, s.ty) * k;
        boolean in = Math.abs(s.tx) < Flight.GW - 0.04f && s.ty < Flight.GH - 0.04f;
        ui.ring(x, y, 10, 2.5f, in ? RED : FAINT, 1);
        art.football(x, y, 5.5f, 0xFFFFFF, INK, 0);
    }

    private void result(float dt) {
        slam += dt;
        float in = Math.min(1, slam * 3.2f), y = ui.h - bottom - 122 * in;
        if (play.level < 0 || watching) {
            art.sheet(16, y, 368, 200);
            if (watching && !fromAlbum) { button(WATCH, 36, y + 22, 110, 54, "Watch", PAPER, INK, 17); button(ON, 160, y + 22, 204, 54, "Next", RED, PAPER, 19); }
            else if (watching) { button(LEAVE, 36, y + 22, 156, 54, "Album", PAPER, INK, 17); button(WATCH, 208, y + 22, 156, 54, "Again", RED, PAPER, 17); }
            else { button(AGAIN, 30, y + 22, 92, 54, "Again", PAPER, INK, 15); button(WATCH, 132, y + 22, 92, 54, "Watch", PAPER, INK, 15); button(ON, 234, y + 22, 136, 54, "Next", RED, PAPER, 19); }
            return;
        }
        // The picture on the screen becomes the stamp: its border closes in around the players.
        in = in * in * (3 - 2 * in);
        float py = ui.h - bottom - 268, away = (1 - in) * 90, gap = 17;
        float tt = Math.max(8, top - 6) - away, bb = ui.h - Math.max(6, bottom - 6) + away * 4, l = 5 - away, r = 395 + away;
        y = py + away * 4;
        ui.noClip();
        ui.rect(-100, tt, 600, gap, 0, PAGE, 1); ui.rect(l, tt, gap - 5, y - tt, 0, PAGE, 1); ui.rect(r - gap + 5, tt, gap - 5, y - tt, 0, PAGE, 1);
        ui.rect(-100, y, 600, bb - y + 100, 0, PAGE, 1);
        ui.rule(l + 11, tt + 16, r - l - 22, y - tt - 15, 1.4f, INK, 1);
        ui.rule(l + 7.5f, tt + 12.5f, r - l - 15, y - tt - 8, 0.6f, INK, 0.7f);
        ui.window(l, tt, r - l, bb - tt, 12, Art.Mix.of(world.island.ink, 0x0C1020, 0.45f), 1);
        float t = Math.max(0, slam - 0.45f);
        title(Story.MOVES[play.level / 10][play.level % 10], y + 27, 19);
        Boots shoes = Gear.SHOES[Math.min(Gear.SHOES.length - 1, save.get("boots" + play.level, 0))].boots;
        art.stamp(34, y + 50, 74, world.island, play.level % 10 + 1, moves.drawing(play.level, save.text("move" + play.level), shoes), false, Math.max(0, t * 1.4f));
        art.caps(Island.NAME[play.level / 10] + "  \u00b7  " + (play.level % 10 + 1) + " of 10  \u00b7  " + play.ours() + "\u2013" + play.theirs(), 126, y + 62, 10.5f, 0, INK, 1);
        ui.italic = true;
        ui.text(play.first ? "First class. No touch taken back." : "Delivered.", 126, y + 84, 15.5f, 0, INK, 1, false);
        ui.italic = false;
        if (play.first && t > 0.55f) {
            float q = Math.min(1, (t - 0.55f) * 7), at = 0.55f + 1 / 7f;
            if (t - dt <= at && t > at) { sound.play(Sound.STAMP, 0.9f, 0.2f, 1.1f); os.tick(0.9f); }
            art.postmark(326, y - 58, 42 * (1.7f - 0.7f * q), world.island.id == 7 ? PAPER : INK, 0.88f * q);
        }
        if (earned != null && t > 0.9f) {
            float e = Math.min(1, (t - 0.9f) * 4), x = 126 + (1 - e) * 30;
            int pic = earnedPicture(save.solved());
            ui.alpha = e;
            ui.rect(x, y + 100, 244, 44, 0, PAPER, 1);
            ui.rule(x, y + 100, 244, 44, 1, RED, 1);
            if (pic >= 0) { ui.sheet = pictures(); thing(pic, x + 3, y + 102, 40, 1); }
            float tx = pic >= 0 ? x + 48 : x + 12, size = 14;
            art.caps("New in the kit bag", tx, y + 113, 8, 0, RED, 1);
            while (ui.width(earned, size, true) > x + 238 - tx) size -= 0.4f;
            ui.text(earned, tx, y + 129, size, 0, INK, 1, true);
            ui.alpha = 1;
        }
        button(AGAIN, 30, y + 166, 92, 54, "Again", PAPER, INK, 13.5f);
        button(WATCH, 132, y + 166, 92, 54, "Watch", PAPER, INK, 13.5f);
        button(ON, 234, y + 166, 136, 54, "Next", RED, PAPER, 19);
    }

    /** Which picture on the sheet of things shows what the last stamp brought; -1 when it was a ribbon. */
    private static int earnedPicture(int stamps) {
        for (int i = 0; i < Gear.KITS.length; i++) if (Gear.KITS[i].at == stamps) return i;
        for (int i = 0; i < Gear.SHOES.length; i++) if (Gear.SHOES[i].at == stamps) return Gear.KITS.length + i;
        for (int i = 0; i < Gear.BALLS.length; i++) if (Gear.BALLS[i].at == stamps) return Gear.KITS.length + Gear.SHOES.length + i;
        return -1;
    }
}
