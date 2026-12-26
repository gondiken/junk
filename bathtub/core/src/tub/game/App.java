package tub.game;

import java.io.UnsupportedEncodingException;
import java.util.ArrayList;
import java.util.List;
import tub.audio.Sound;
import tub.gfx.Art;
import tub.gfx.Gl;
import tub.sim.House;
import tub.sim.Maker;
import tub.sim.Night;
import tub.sim.Trace;
import tub.sim.Who;

/** The screens: title, a night, who was caught, story pages, the list of nights and the book of neighbours. */
public final class App {
    public static final int DOWN = 0, MOVE = 1, UP = 2, CANCEL = 3;
    public static final int TITLE = 0, PLAY = 1, CAUGHT = 2, STORY = 3, NIGHTS = 4, BOOK = 5, NOTES = 6, SET = 7;
    static final String NAME = "Who Took the Bathtub?";

    public final Platform box;
    public final Sound sound;
    final Save save;
    public final List<Night> nights;
    private final List<String[]> pages = new ArrayList<String[]>();
    /** What the porter notes down: before which night, with which pictures, in which words. */
    private final List<String[]> notes = new ArrayList<String[]>();
    private String[] note;
    Art art;
    private Gl gl;
    float w = 1080, h = 2340, u = 1, insetTop, insetBottom;
    private int screen = TITLE, night;
    Play play;
    private float time, since;
    // Changing screens behind wet paper.
    private float cover = 1;
    private Runnable then;
    // Story pages waiting to be read, and what comes after them.
    private final List<Integer> reading = new ArrayList<Integer>();
    private int page;
    private Runnable after;
    private float scroll, scrollTo, grabY, grabScroll; private boolean grabbed, slid;
    private final java.util.ArrayDeque<float[]> touches = new java.util.ArrayDeque<float[]>();

    public App(Platform box, Sound sound) {
        this.box = box; this.sound = sound; save = Save.read(box.load()); nights = Night.read(text("nights.txt"));
        for (String l : text("story.txt").split("\n")) if (!l.trim().isEmpty() && !l.startsWith("#")) { String[] p = l.split("\\|", -1); for (int i = 0; i < p.length; i++) p[i] = p[i].trim(); pages.add(p); }
        for (String l : text("notes.txt").split("\n")) if (!l.trim().isEmpty() && !l.startsWith("#")) { String[] p = l.split("\\|"); for (int i = 0; i < p.length; i++) p[i] = p[i].trim(); notes.add(p); }
        sound.on = save.sound; sound.music = save.music; heard();
    }
    private String text(String n) { try { return new String(box.asset(n), "UTF-8"); } catch (UnsupportedEncodingException e) { throw new RuntimeException(e); } }
    void keep() { box.save(save.write()); }
    private void heard() { sound.notes = Math.min(nights.size(), save.next(nights.size())); }

    public void insets(float t, float b) { insetTop = t; insetBottom = b; }
    public void resized(int w, int h) { this.w = w; this.h = h; u = Math.min(w / 1080f, h / 1900f); if (art != null) art.size(w, h); }
    public void created(Gl gl) { this.gl = gl; art = new Art(gl, box, (int) w, (int) h); }
    public boolean covered() { return cover > 0.98f; }
    public void away() { synchronized (touches) { touches.clear(); } if (play != null) leaveFinger = true; keep(); }
    private volatile boolean leaveFinger, backWanted;
    public void back() { backWanted = true; }

    /** Fingers arrive on another thread and are read before the next frame. */
    public void touch(int what, int id, float x, float y) { synchronized (touches) { touches.add(new float[]{what, id, x, y}); } }

    // ---- Going from screen to screen ---------------------------------------------------------------------------
    private void go(Runnable r) { if (then == null) { then = r; } }
    public void show(final int s) { go(new Runnable() { @Override public void run() { set(s); } }); }
    private void set(int s) { if (screen == PLAY && s != PLAY && s != CAUGHT && play != null && night < nights.size()) { play.leave(); left = play; } screen = s; since = 0; rang = false; scroll = scrollTo = 0; if (s != PLAY && s != CAUGHT) play = null; heard(); sound.mood(s == PLAY || s == CAUGHT ? Sound.DAY : s == STORY ? Sound.STORY : s == TITLE ? Sound.TITLE : Sound.LISTS); if (s != PLAY && s != CAUGHT) sound.night(night, false); if (s == NIGHTS) scroll = scrollTo = Math.max(0, (save.next(nights.size()) / 5 - 3) * 190); }
    /** Starts a night, with the pages that come before it if they have not been read. */
    public void night(final int n) {
        go(new Runnable() { @Override public void run() {
            read(n, new Runnable() { @Override public void run() {
                night = n; if (n >= nights.size()) { if (told) set(TITLE); else extra(); return; } sound.night(n, nights.get(n).rain);
                play = left != null && left.night == nights.get(n) ? left : new Play(App.this, nights.get(n)); left = null; set(PLAY); noted();
            } });
        } });
    }
    /** A night that was left halfway, as it was left. */
    private Play left;
    /** Whether the story was just told; after its last page comes the title, not another night. */
    private boolean told;
    /** The note that belongs to this night, the first time only. */
    private void noted() {
        note = null; int i = -1; for (int k = 0; k < notes.size(); k++) if (Integer.parseInt(notes.get(k)[0]) == night + 1) i = k;
        if (i < save.notes) return; save.notes = i + 1; keep(); if (save.tips) { note = notes.get(i); noteAge = 0; }
    }
    private float noteAge;
    // After the story: nights made up on the spot, each checked to have one answer. The next one is always made ahead.
    private volatile Night made; private volatile int madeFor = -1; private Thread maker;
    private void make(final int n) {
        if (madeFor == n && (made != null || maker != null && maker.isAlive())) return;
        madeFor = n; made = null; maker = new Thread("nights") { @Override public void run() { Night x = Maker.night(n); if (madeFor == n) made = x; } }; maker.start();
    }
    private void extra() {
        make(save.extra); try { while (made == null) Thread.sleep(5); } catch (InterruptedException e) { set(TITLE); return; }
        play = new Play(this, made); sound.night(made.number, made.rain); set(PLAY); note = null;
    }
    /** For checks and for the cover: whether the next extra night is ready. */
    private boolean extras() { return save.next(nights.size()) >= nights.size(); }
    /** Shows the pages before night n that are still unread, then goes on. */
    private void read(int n, Runnable r) {
        reading.clear(); for (int i = save.story; i < pages.size(); i++) if (Integer.parseInt(pages.get(i)[0]) <= n + 1) reading.add(i);
        told = !reading.isEmpty(); if (!told) { r.run(); return; }
        after = r; page = 0; set(STORY); turned();
    }
    void solved(Play p) {
        if (night >= nights.size()) { save.extra++; first = true; star = p.tries == 1 && !p.helped; if (star) save.extraStars++; keep(); make(save.extra); return; }
        int was = save.nights[night], now = p.tries == 1 && !p.helped ? 2 : 1; first = was == 0; star = now == 2 && was < 2; save.nights[night] = Math.max(was, now); keep();
    }
    private boolean first, star;
    void caught() { if (then == null && screen == PLAY) go(new Runnable() { @Override public void run() { set(CAUGHT); } }); }

    // ---- Every frame -------------------------------------------------------------------------------------------
    public void frame(float dt) {
        dt = Math.min(dt, 0.1f); time += dt; since += dt;
        if (leaveFinger) { leaveFinger = false; if (play != null) play.outside(); grabbed = false; }
        if (backWanted) { backWanted = false; if (screen == TITLE) box.exit(); else if (cover <= 0) show(TITLE); }
        while (true) { float[] t; synchronized (touches) { t = touches.poll(); } if (t == null) break; if (cover < 0.4f && then == null || t[0] >= UP) finger((int) t[0], (int) t[1], t[2], t[3]); }
        if (then != null) { cover += dt * 3.2f; if (cover >= 1) { cover = 1; Runnable r = then; then = null; art.flush(); r.run(); } }
        else cover = Math.max(0, cover - dt * 1.9f);
        if (play != null && screen == PLAY && note == null) play.frame(dt);
        if (!grabbed) scroll += (scrollTo - scroll) * Math.min(1, dt * 12);
        gl.clear(0.95f, 0.93f, 0.89f, 1);
        buttons.clear();
        switch (screen) {
            case TITLE: title(); break;
            case PLAY: play.draw(art); hud(); if (note != null) { noteAge += dt; slip(); } break;
            case CAUGHT: caughtCard(); break;
            case STORY: story(); break;
            case NIGHTS: list(); break;
            case NOTES: noteList(); break;
            case SET: settings(); break;
            default: book();
        }
        if (cover > 0) { art.begin(0, false, null); art.plain(); art.come = cover; art.whole("paper", 0, 0, w, h, 0, 0, w / 512 / u, h / 512 / u); }
        art.flush();
    }

    // ---- Buttons -----------------------------------------------------------------------------------------------
    private static final class Button { String name; float x, y, r; Runnable go; }
    private final List<Button> buttons = new ArrayList<Button>(); private List<Button> pressable = new ArrayList<Button>();
    private String pressed = "";
    private int pressId = -1;
    /** A round button; its picture sits on a pale disc, or a yellow one if it is the thing to press. */
    private void button(String name, String icon, float x, float y, float r, boolean main, Runnable go) {
        Button b = new Button(); b.name = name; b.x = x; b.y = y; b.r = r; b.go = go; buttons.add(b); float k = r / 50 * (pressed.equals(name) ? 0.92f : 1); if (main && !pressed.equals(name)) k *= 1 + 0.025f * (float) Math.sin(time * 3);
        art.put(main ? "discy" : "disc", x, y, k); art.put(icon, x, y, k * (main ? 1.35f : 1.2f));
    }
    /** For checks: where a button is, or null. */
    public float[] button(String name) { for (Button b : buttons) if (b.name.equals(name)) return new float[]{b.x, b.y}; return null; }

    private void finger(int what, int id, float x, float y) {
        if (what == DOWN && pressId < 0) for (Button b : buttons) if (Math.hypot(x - b.x, y - b.y) < b.r * 1.15f + 8 * u) { pressed = b.name; pressId = id; sound.play("tap", 0.5f, 0, 1.2f); box.tick(0.3f); return; }
        if (id == pressId) {
            if (what == UP || what == CANCEL) { String p = pressed; pressed = ""; pressId = -1; if (what == UP) for (Button b : buttons) if (b.name.equals(p) && Math.hypot(x - b.x, y - b.y) < b.r * 1.7f + 10 * u) { b.go.run(); return; } }
            return;
        }
        if (note != null && screen == PLAY) { if (what == UP && noteAge > 0.5f) { note = null; sound.play("tap", 0.5f, 0, 1); } return; }
        if (screen == PLAY && play != null) { play.touch(what, id, x, y); return; }
        if (screen == NIGHTS || screen == BOOK || screen == NOTES) {
            if (what == DOWN) { grabbed = true; slid = false; grabY = y; grabScroll = scroll; }
            else if (what == MOVE && grabbed) { if (Math.abs(y - grabY) > 12 * u) slid = true; if (slid) scroll = scrollTo = Math.max(0, Math.min(scrollMost, grabScroll - (y - grabY) / u)); }
            else if (what == UP && grabbed) { grabbed = false; if (!slid && screen == NIGHTS) chooseNight(x, y); if (!slid && screen == NOTES) chooseNote(x, y); }
            else if (what == CANCEL) grabbed = false;
            return;
        }
        if (what == UP && since > 0.5f) {
            if (screen == CAUGHT) onward(); else if (screen == STORY) turn();
        }
    }
    private float scrollMost;
    private void onward() { if (first) night(night + 1); else show(NIGHTS); }
    /** The organ is heard from the page on where Mr. Bell plays it. */
    private void turned() { sound.play("page", 0.7f, 0, 1); int at = reading.get(page); boolean plays = pages.get(at)[1].equals("story_played"); for (int i = 0; i <= at; i++) if (pages.get(i)[1].equals("story_plays")) plays = true; sound.mood(plays ? Sound.PLAYS : Sound.STORY); }
    private void turn() {
        if (since < 0.8f) return;
        final int read = reading.get(page); save.story = Math.max(save.story, read + 1); keep();
        if (page + 1 < reading.size()) go(new Runnable() { @Override public void run() { art.forget(pages.get(read)[1]); page++; since = 0; turned(); } });
        else go(new Runnable() { @Override public void run() { art.forget(pages.get(read)[1]); after.run(); } });
    }

    // ---- Title -------------------------------------------------------------------------------------------------
    private void title() {
        float top = insetTop; art.begin(0.0f, false, null); art.plain(); art.whole("sky", 0, 0, w, h, 0, 0, 1, Math.min(1, h / w * 0.4f));
        final int next = save.next(nights.size()); boolean all = next >= nights.size();
        // The house at night, windows lit where somebody is up.
        float k = Math.min(w * 0.94f / House.WIDE, (h - top - 726 * u) / House.HIGH), x0 = (w - House.WIDE * k) / 2, y0 = h - insetBottom - 276 * u - House.HIGH * k;
        art.flush(); float[] l = {x0 + 235 * k, y0 + 1600 * k, 360 * k, 0.9f, x0 + (all ? 800 : 845) * k, y0 + (all ? 300 : 560) * k, 330 * k, 0.8f, x0 + 540 * k, y0 + (1000 + 500 * (float) Math.sin(time * 0.13f)) * k, 260 * k, 0.85f}; art.begin(0.86f, false, l); art.plain();
        art.whole("house", x0, y0, x0 + House.WIDE * k, y0 + House.HIGH * k, 0, 0, 1, 1);
        for (Who p : Who.NOW) if (p.home != 17) art.put(p.look + "_bed", x0 + (House.LEFT[p.home % 3] + new float[]{0, 0, 0, 24, 0, 194, 0, 0, 196, 8, 0, 194, 8, 0, 200}[p.home]) * k, y0 + House.floor(p.home) * k, k);
        if (all) { // He plays again, and the notes go up into the night.
            float ox = x0 + (House.LEFT[2] + 110) * k, oy = y0 + (House.floor(2) - 3) * k; art.lit = 1; art.put("organ", ox, oy, k * 0.82f); art.put("bell_give", ox + 118 * k, oy, k * 0.95f, true, 0);
            for (int i = 0; i < 6; i++) { float a = (time * 0.12f + i / 6f) % 1; art.alpha = Math.min(1, a * 6) * (1 - a); art.tint = 0xffffff; art.put("music", ox + (40 + 90 * a + 50 * (float) Math.sin(time * 0.8f + i * 2)) * k, oy - (190 + 420 * a) * k, k * (1.1f + a)); }
            art.plain();
        }
        art.begin(0, false, null); art.plain();
        art.fit("logo", w / 2, top + 190 * u, Math.min(w * 0.86f, 900 * u), 350 * u);
        final Runnable start = new Runnable() { @Override public void run() { night(save.next(nights.size())); } };
        float by = h - insetBottom - 156 * u;
        button("play", "play", w / 2, by - 6 * u, 104 * u, true, start);
        art.word(all ? "One more" : next == 0 ? "Start" : "Night " + (next + 1), w / 2, by + 122 * u, 50 * u, 0.5f, Art.INK);
        button("nights", "list", w / 2 - 212 * u, by, 62 * u, false, new Runnable() { @Override public void run() { show(NIGHTS); } });
        button("book", "book", w / 2 + 212 * u, by, 62 * u, false, new Runnable() { @Override public void run() { show(BOOK); } });
        button("notes", "notes", w / 2 - 390 * u, by, 62 * u, false, new Runnable() { @Override public void run() { show(NOTES); } });
        button("set", "set", w / 2 + 390 * u, by, 62 * u, false, new Runnable() { @Override public void run() { show(SET); } });
        String[] t = {"Notes", "Nights", "People", "Settings"}; float[] x = {-390, -212, 212, 390}; for (int i = 0; i < 4; i++) art.word(t[i], w / 2 + x[i] * u, by + 94 * u, 44 * u, 0.5f, Art.INK);
    }
    private void words(String t, float x, float y, float size, float wide, int colour) { art.words(t, x, y, size, wide, colour, true); }

    // ---- Around a night ----------------------------------------------------------------------------------------
    private static final java.util.Map<String, String> CALLED = new java.util.HashMap<String, String>();
    static { String[] c = {"wheel", "bicycle wheel", "horn", "gramophone horn", "pipe", "drainpipe", "stick", "walking stick", "pin", "rolling pin", "bottle", "hot-water bottle", "hose", "garden hose", "can", "watering can", "sewing", "sewing machine", "net", "fishing net", "pegs", "clothes pegs", "pram", "pram wheels", "score", "sheet music", "chess", "chess set"}; for (int i = 0; i < c.length; i += 2) CALLED.put(c[i], c[i + 1]); }
    static String called(String t) { return CALLED.containsKey(t) ? CALLED.get(t) : t; }
    String question(Night n) {
        if (!n.says.isEmpty() && n.says.contains("~")) return n.says.substring(n.says.indexOf('~') + 1).trim();
        if (n.kind == Night.QUIET) return "Take " + (n.things.size() > 1 ? "them" : "it") + " to the attic. Leave no trace.";
        StringBuilder b = new StringBuilder("Who took the "); int c = n.things.size(); for (int i = 0; i < c; i++) b.append(i == 0 ? "" : i == c - 1 ? " and the " : ", the ").append(called(n.things.get(i))); return b.append("?").toString();
    }
    private void hud() {
        art.begin(0, play.night.past, null); art.plain(); Night n = play.night; float ty = insetTop + 62 * u; int ink = play.dark > 0.5f ? Art.PAPER : Art.INK;
        button("back", "back", 66 * u, ty, 44 * u, false, new Runnable() { @Override public void run() { show(TITLE); } });
        String refuse = play.refusing(), q = !refuse.isEmpty() ? refuse : play.phase != Play.NIGHT && !play.word.isEmpty() ? play.word : question(n);
        words(q, w / 2 + 26 * u, ty, q.length() > 34 ? 58 * u : 62 * u, w - 270 * u, ink);
        // Stars and crumpled theories.
        for (int i = 0; i < Math.min(play.phase == Play.NIGHT || play.phase == Play.SOLVED ? play.tries - 1 : play.tries, 9); i++) art.put("paperball", w - (44 + (i % 3) * 30) * u, ty + (30 - (i / 3) * 28) * u, u * 1.35f);
        float y1 = h - insetBottom - 10 * u, y0 = y1 - 196 * u, mid = (y0 + y1) / 2;
        art.plain(); art.panel(14 * u, y0, w - 14 * u, y1);
        Who who = play.shown();
        boolean busy = play.phase == Play.NIGHT || play.phase == Play.SOLVED;
        if (!busy) button("hint", "hint", 104 * u, mid, 60 * u, false, new Runnable() { @Override public void run() { play.hint(); } });
        final boolean ready = play.ready();
        if (!busy) { button("moon", "moon", w - 122 * u, mid, 78 * u, ready, new Runnable() { @Override public void run() { play.start(); } }); if (!ready) { art.alpha = 0.55f; art.put("disc", w - 122 * u, mid, 78 * u / 50); art.plain(); } }
        else if (play.phase == Play.NIGHT) { art.alpha = 0.5f + 0.3f * (float) Math.sin(time * 4); art.put("next", w - 122 * u, mid, u * 1.6f); art.put("next", w - 88 * u, mid, u * 1.6f); art.plain(); }
        if (who != null) card(who, 176 * u, y0, w - 206 * u, y1, n.past);
        else if (n.kind == Night.QUIET) quietly(n, 190 * u, w - 222 * u, mid, busy);
        else slots(n, 190 * u, w - 222 * u, mid);
        tips(n);
    }
    /** On the last nights: a basket for each thing that can be put away, and the thing with the rooms one can carry it through. */
    private void quietly(Night n, float x0, float x1, float y, boolean busy) {
        if (busy) { words("Shh…", (x0 + x1) / 2, y, 60 * u, x1 - x0, Art.INK); return; }
        int at = play.onItsWay(), rooms = n.arms > 9 || at < 0 ? 0 : n.arms, gone = play.carriedNow(); float s = 86 * u, wide = n.hands * s + (rooms > 0 ? 40 * u + 96 * u + rooms * 52 * u : 0), x = (x0 + x1) / 2 - wide / 2; List<Integer> put = new ArrayList<Integer>(n.away);
        for (int i = 0; i < n.hands; i++, x += s) { art.plain(); if (i >= put.size()) art.alpha = 0.45f; art.fit("basket", x + s / 2, y + 14 * u, 76 * u, 70 * u); art.plain(); if (i < put.size()) art.fit(House.CLUE[Trace.what(put.get(i))] + "0", x + s / 2, y - 34 * u, 62 * u, 62 * u); }
        if (rooms == 0) return;
        x += 40 * u; art.plain(); art.fit("thing_" + n.things.get(at), x + 44 * u, y, 88 * u, 88 * u); x += 96 * u;
        for (int i = 0; i < rooms; i++, x += 52 * u) { art.plain(); art.put(i < gone ? "on" : "off", x + 26 * u, y, 1.05f * u); }
    }
    /** What the morning showed, one place for each trace: empty until noticed. */
    private void slots(Night n, float x0, float x1, float y) {
        int c = n.found.size(), rows = c > 6 ? 2 : 1, per = (c + rows - 1) / rows, i = 0; float s = Math.min((x1 - x0) / Math.max(per, 3), rows == 1 ? 122 * u : 92 * u);
        for (int t : n.found) {
            float x = (x0 + x1) / 2 + (i % per - ((i / per == rows - 1 ? c - per * (rows - 1) : per) - 1) / 2f) * s, yy = y + (rows == 1 ? 0 : (i / per - 0.5f) * 90 * u); i++;
            boolean seen = play.noticed.contains(t); art.plain();
            if (!seen) { art.alpha = 0.6f; art.put("off", x, yy, s / 40); art.plain(); art.alpha = 0.6f; art.put("what", x, yy, s / 95); art.plain(); continue; }
            icon(t, x, yy, s * 0.86f, play.missing.contains(t) ? 0 : 0.45f);
            if (play.missing.contains(t)) { art.tint = Art.INK; art.put("what", x + s * 0.3f, yy - s * 0.3f, s / 110); art.plain(); }
        }
    }
    void icon(int t, float x, float y, float s, float mark) {
        art.plain(); if (mark > 0) { art.mark = play != null && play.night.past ? 1 : 0; art.ghost = art.mark; art.fit("blot341", x, y, s, s); art.plain(); }
        if (Trace.isPrint(t)) art.fit("foot_" + Who.SHOE[Trace.shoe(t)] + (Trace.soot(t) ? "_soot" : "_wet"), x, y, s * 0.8f, s * 0.5f);
        else { int c = Trace.what(t); art.fit(c == Trace.SMOKE ? "smoke" : c == House.LANTERN ? "lit" : House.CLUE[c] + "1", x, y, s * 0.82f, s * 0.82f); }
        art.plain();
    }
    /** Somebody's habits, as far as they were seen, how they get about, and their shoes. */
    private void card(Who p, float x0, float y0, float x1, float y1, boolean then) {
        float mid = (y0 + y1) / 2, x = x0 + 14 * u; int me = 0; Who[] all = then ? Who.THEN : Who.NOW; for (int i = 0; i < all.length; i++) if (all[i] == p) me = i;
        art.plain(); art.word(p.name, x, y0 + 46 * u, 52 * u, 0, Art.INK);
        if (play != null && !play.awake(p)) { art.word(p.id.equals("bell") ? "sleeps like a stone" : "slept all night", x, y0 + 116 * u, 46 * u, 0, Art.GREY); art.fit("zzz", x1 - 80 * u, mid, 100 * u, 100 * u); return; }
        float s = 112 * u, y = y0 + 126 * u; int i = 0;
        for (int c = 0; c < 9; c++) if (p.does(c)) {
            float cx = x + s / 2 + i * s; boolean known = save.knows(then, me, c); i++;
            if (known) { art.plain(); icon(Trace.clue(0, c), cx, y, 100 * u, 0.4f); } else { art.alpha = 0.6f; art.put("off", cx, y, 2.9f * u); art.put("what", cx, y, 1.15f * u); art.plain(); }
        }
        float rx = x1 - 60 * u; art.fit("foot_" + Who.SHOE[p.shoe] + "_wet", rx - 20 * u, y0 + 126 * u, 110 * u, 60 * u);
        if (p.ladder) { art.fit("ladder", rx - 150 * u, y0 + 122 * u, 80 * u, 104 * u); rx -= 100 * u; } if (p.lift) art.fit("hatch", rx - 150 * u, y0 + 122 * u, 88 * u, 100 * u);
    }
    private void tips(Night n) {
        if (!save.tips || note != null || play.phase != Play.LOOK || !play.word.isEmpty() || !play.refusing().isEmpty()) return;
        if (n.number > 2) return; float[] p = play.point(); if (p == null) { if (play.ready() && n.number == 1) hand(w - 122 * u, h - insetBottom - 96 * u, 0); return; }
        if (n.number == 2 && (p[0] != p[2] || play.noticed.size() > 0)) return;
        float t = (time * 0.45f) % 1.25f, f = Math.max(0, Math.min(1, (t - 0.2f) / 0.75f)); f = f * f * (3 - 2 * f); hand(p[0] + (p[2] - p[0]) * f, p[1] + (p[3] - p[1]) * f, p[0] == p[2] ? time : 0);
    }
    private void hand(float x, float y, float tap) { art.plain(); art.put("hand", x + 4 * u, y + 90 * u + (tap > 0 ? 12 * u * (float) Math.abs(Math.sin(tap * 3.4f)) : 0), 2.1f * u); }

    // ---- Caught ------------------------------------------------------------------------------------------------
    private void caughtCard() {
        Night n = play.night; art.need("big"); art.begin(0, n.past, null); art.plain(); art.whole("paper", 0, 0, w, h, 0, 0, w / 512 / u, h / 512 / u);
        float come = Math.min(1, since * 1.5f), cy = h * 0.55f; int many = n.kind == Night.FIND ? n.truth.size() : 0; art.come = come; art.mark = n.past ? 1 : 0; art.ghost = art.mark;
        art.put("blot624", w / 2, cy, 6.1f * u); art.plain(); art.come = Math.max(0, Math.min(1, since * 1.6f - 0.35f));
        String say = n.says.contains("~") ? n.says.substring(0, n.says.indexOf('~')).trim() : n.says;
        if (n.kind != Night.FIND) { if (n.kind == Night.RELAY) art.fit("tubwalk", w / 2, cy, 640 * u, 640 * u); else art.fit("thing_" + n.things.get(0), w / 2, cy, 520 * u, 520 * u); }
        else for (int i = 0; i < many; i++) {
            Who p = n.truth.get(i).who; String s = "big_" + p.look; float k = (many == 1 ? 4.1f : many == 2 ? 3.1f : 2.3f) * u, x = w / 2 + (many == 1 ? -30 : many == 2 ? (i == 0 ? -235 : 235) : (i - 1) * 330 - 30) * u, y = cy + 400 * u; k = Math.min(k, -730 * u / art.top(s));
            art.put(s, x, y, k, many == 2 && i == 1, 0); float side = (many == 2 && i == 1 ? -1 : 1) * (many == 3 ? 120 : 175) * u; if (many == 2) art.fit("thing_" + n.things.get(i), x + side * 0.86f, y - 85 * u, 165 * u, 190 * u); else art.put("thing_" + n.things.get(i), x + side, y - 10 * u, 2.6f * u * (many == 1 ? 1 : 0.55f));
        }
        art.plain(); art.come = Math.max(0, Math.min(1, since * 2 - 1.1f));
        words(n.kind == Night.QUIET ? "Not a trace!" : n.kind == Night.RELAY ? "Everybody!" : names(n), w / 2, insetTop + 130 * u + (twoLines(n) ? 40 * u : 0), 96 * u, w - 100 * u, Art.INK);
        if (!say.isEmpty()) { float down = twoLines(n) ? 100 * u : 0; float hh = art.words("“" + say + "”", w / 2, 0, 70 * u, w - 170 * u, Art.INK, false); words("“" + say + "”", w / 2, insetTop + 235 * u + down + hh / 2, 70 * u, w - 170 * u, Art.INK); }
        proof(n, cy - 470 * u);
        if (night < nights.size()) tune(save.next(nights.size()), h - insetBottom - 345 * u);
        if ((night < nights.size() ? save.nights[night] == 2 : star) && since > 0.9f) { float p = Math.min(1, (since - 0.9f) * 3), y = h - insetBottom - 230 * u; art.plain(); art.put("star", w / 2 - 170 * u, y, 2.6f * u * (1 + (1 - p) * 0.8f)); art.word("First try!", w / 2 - 90 * u, y, 62 * u, 0, Art.INK); }
        if (since > 0.9f) { art.plain(); button("on", "next", w / 2, h - insetBottom - 100 * u, 66 * u, true, new Runnable() { @Override public void run() { onward(); } }); }
        art.plain();
    }
    private boolean twoLines(Night n) { return n.kind == Night.FIND && art.measure(names(n), 96 * u) > w - 100 * u; }
    /** Every trace of the morning, ticked off one after the other: this is why it can have been nobody else. */
    private void proof(Night n, float y) {
        if (n.kind != Night.FIND) return; int c = n.found.size(), i = 0, per = c > 7 ? (c + 1) / 2 : c; float s = Math.min(c > 7 ? 122 * u : 150 * u, (w - 90 * u) / per), y0 = y - (c > 7 ? 60 * u : 0);
        for (int t : n.found) {
            int row = i / per, in = row == 0 ? per : c - per; y = y0 + row * 112 * u; float x = w / 2 + (i % per - (in - 1) / 2f) * s, a = Math.max(0, Math.min(1, (since - 0.7f - i * 0.12f) * 5)); i++; if (a <= 0) continue;
            icon(t, x, y, s * 0.86f * (1.3f - 0.3f * a), 0); art.put("tick", x + s * 0.3f, y + s * 0.32f, s / 95);
        }
        art.plain();
    }
    /** Mr. Bell's waltz as far as it is written down: every night that is solved brings back one note. */
    private void tune(int known, float y) {
        float x0 = w / 2 - 450 * u, wide = 900 * u, gap = 13 * u, step = (wide - 40 * u) / (Sound.WALTZ.length / 2); art.plain(); art.tint = Art.INK; art.alpha = 0.55f;
        for (int i = -2; i <= 2; i++) art.line(x0, y + i * gap, x0 + wide, y + i * gap, 2.2f * u);
        for (int i = 0; i < known; i++) {
            boolean last = first && i == known - 1; float age = last ? since - 1.4f : 1; if (age < 0) break;
            int[] at = {0, 0, 1, 1, 2, 3, 3, 4, 4, 5, 6, 6}; int m = Sound.WALTZ[i * 2]; float x = x0 + 30 * u + i * step, yy = y + (4 - ((m / 12 - 5) * 7 + at[m % 12] - 2)) * gap / 2, k = 0.95f * u * (1 + 1.5f * Math.max(0, 1 - age * 3));
            art.plain(); if (last) art.put("blot341", x, yy - 8 * u, 0.55f * u); art.put("head", x, yy, k);
        }
        art.plain(); if (first && !rang && since > 1.4f) { rang = true; sound.newNote(known); }
    }
    private boolean rang;
    private static String names(Night n) { StringBuilder b = new StringBuilder(); int c = n.truth.size(); for (int i = 0; i < c; i++) b.append(i == 0 ? "" : i == c - 1 ? " and " : ", ").append(n.truth.get(i).who.name.replace(' ', '\u00a0')); return b.append("!").toString(); }

    // ---- Story pages -------------------------------------------------------------------------------------------
    private void story() {
        String[] p = pages.get(reading.get(page)); art.begin(0, p.length > 3 && p[3].equals("past"), null); art.plain(); art.whole("paper", 0, 0, w, h, 0, 0, w / 512 / u, h / 512 / u);
        int[] s = art.picture(p[1]); float ph = h - insetTop - insetBottom - 330 * u, k = Math.min(w / s[1], ph / s[2]), pw = s[1] * k, hh = s[2] * k, y = insetTop + (ph - hh) / 2 + 10 * u;
        art.come = Math.min(1, since * 0.9f); float z = 1 + 0.012f * Math.min(since, 6); float e = (1 - 1 / z) / 2; art.whole(p[1], (w - pw) / 2, y, (w + pw) / 2, y + hh, e, e, 1 - e, 1 - e);
        art.plain(); art.come = Math.max(0, Math.min(1, since * 1.4f - 0.7f)); words(p[2], w / 2, h - insetBottom - 210 * u, 72 * u, w - 130 * u, Art.INK);
        if (since > 1.2f) { art.plain(); art.alpha = 0.5f + 0.4f * (float) Math.sin(time * 3); art.put("next", w - 90 * u, h - insetBottom - 70 * u, 1.7f * u); art.plain(); }
    }

    // ---- All nights --------------------------------------------------------------------------------------------
    private static final String[] CHAPTER = {"The New Porter", "Soot and Rain", "Two at Once", "Bare Feet", "Eleven Years Ago", "Not a Sound"};
    private final List<float[]> spots = new ArrayList<float[]>();
    private void list() {
        art.begin(0, false, null); art.plain(); art.whole("paper", 0, 0, w, h, 0, 0, w / 512 / u, h / 512 / u); spots.clear();
        int next = save.next(nights.size()); float y = insetTop + 250 * u - scroll * u, cell = 196 * u; int c = 0, col = 0;
        for (int i = 0; i < nights.size(); i++) {
            Night n = nights.get(i);
            if (n.chapter != c) { if (col > 0) { y += cell; col = 0; } c = n.chapter; y += 20 * u; if (y > -100 && y < h + 100) art.word(i <= next ? CHAPTER[c - 1] : "?", w / 2, y, 62 * u, 0.5f, Art.INK); y += 132 * u; }
            float x = w / 2 + (col - 2) * cell; boolean open = i <= next;
            if (y > -200 && y < h + 200) {
                art.plain(); art.put(i == next ? "discy" : "disc", x, y, 1.62f * u); if (!open) { art.alpha = 0.7f; art.word("" + (i + 1), x, y, 54 * u, 0.5f, Art.GREY); }
                else if (i == next) art.word("" + (i + 1), x, y, 74 * u, 0.5f, Art.INK); else { art.fit("thing_" + n.things.get(n.number == 36 ? 1 : 0), x, y, 96 * u, 92 * u); art.plain(); if (save.nights[i] == 2) art.put("star", x + 54 * u, y - 52 * u, 0.95f * u); }
                art.plain();
            }
            spots.add(new float[]{x, y, i, open ? 1 : 0}); if (++col == 5) { col = 0; y += cell; }
        }
        if (extras()) { y += cell + 20 * u; art.plain(); art.word("One more night", w / 2, y, 62 * u, 0.5f, Art.INK); y += 132 * u; art.put("discy", w / 2, y, 1.62f * u); art.word("" + (nights.size() + save.extra + 1), w / 2, y, 74 * u, 0.5f, Art.INK); spots.add(new float[]{w / 2, y, nights.size(), 1}); }
        scrollMost = Math.max(0, (y + scroll * u + cell + insetBottom - h) / u); header("Nights", save.stars());
    }
    private void header(String t, int stars) {
        art.plain(); art.whole("paper", 0, 0, w, insetTop + 150 * u, 0, 0, w / 512 / u, (insetTop + 150 * u) / 512 / u); art.tint = Art.INK; art.line(0, insetTop + 150 * u, w, insetTop + 150 * u, 3 * u); art.plain();
        button("back", "back", 86 * u, insetTop + 76 * u, 52 * u, false, new Runnable() { @Override public void run() { show(TITLE); } }); art.word(t, w / 2, insetTop + 76 * u, 86 * u, 0.5f, Art.INK);
        if (stars >= 0) { art.put("star", w - 160 * u, insetTop + 74 * u, 1.5f * u); art.word("" + stars, w - 116 * u, insetTop + 76 * u, 58 * u, 0, Art.INK); }
    }
    private void chooseNight(float x, float y) { if (y < insetTop + 150 * u) return; for (float[] s : spots) if (s[3] > 0 && Math.hypot(x - s[0], y - s[1]) < 90 * u) { sound.play("tap", 0.5f, 0, 1); night((int) s[2]); return; } }

    // ---- Notes and settings ------------------------------------------------------------------------------------
    /** Before a night with something new in it: a slip of paper with a picture and one or two short sentences. */
    private void slip() {
        art.begin(0, false, null); art.plain(); float in = Math.min(1, noteAge * 4), e = in * in * (3 - 2 * in), hh = 640 * u, y0 = h * 0.5f - hh / 2 + (1 - e) * 60 * u; art.tint = Art.INK; art.alpha = 0.35f * e; art.box(0, 0, w, h); art.plain(); art.alpha = e;
        art.panel(60 * u, y0, w - 60 * u, y0 + hh); picture(note[1], w / 2, y0 + 190 * u, 190 * u, e); art.plain(); art.alpha = e; words(note[2], w / 2, y0 + 415 * u, 66 * u, w - 220 * u, Art.INK);
        if (noteAge > 0.5f) { art.alpha = 1; art.put("discy", w / 2, y0 + hh - 20 * u, 1.25f * u); art.put("tick", w / 2, y0 + hh - 20 * u, 1.5f * u); } art.plain();
    }
    private void picture(String names, float x, float y, float s, float a) {
        String[] n = names.split(" "); float step = Math.min(s * 1.12f, (w - 220 * u) / n.length); for (int i = 0; i < n.length; i++) { art.plain(); art.alpha = a; float q = n[i].equals("cross") || n[i].equals("what") ? 0.5f : n[i].startsWith("foot") ? 0.85f : 1; art.fit(n[i], x + (i - (n.length - 1) / 2f) * step, y, s * q, s * q); } art.plain();
    }
    private final List<float[]> goes = new ArrayList<float[]>();
    private void noteList() {
        page(); goes.clear(); float y = insetTop + 190 * u - scroll * u, row = 300 * u; int open = save.next(nights.size()) + 1;
        for (String[] n : notes) {
            int at = Integer.parseInt(n[0]); if (at > open) break;
            if (y > -row && y < h) {
                art.plain(); art.panel(24 * u, y, w - 24 * u, y + row - 18 * u); String[] p = n[1].split(" "); float s = p.length == 1 ? 190 * u : p.length == 2 ? 130 * u : 96 * u;
                for (int i = 0; i < p.length; i++) { art.plain(); art.fit(p[i], 180 * u + (i - (p.length - 1) / 2f) * s, y + 141 * u, s * 0.9f, 200 * u); }
                art.plain(); float wide = w - 580 * u; words(n[2], 345 * u + wide / 2, y + 141 * u, 50 * u, wide, Art.INK); art.put("disc", w - 130 * u, y + 116 * u, 1.35f * u); art.put("play", w - 130 * u, y + 116 * u, 1.35f * u); art.word("Night " + at, w - 130 * u, y + 222 * u, 40 * u, 0.5f, Art.GREY); art.plain();
            }
            goes.add(new float[]{y, y + row, at}); y += row;
        }
        if (goes.isEmpty()) { art.plain(); words("Every new idea gets a note here.", w / 2, h * 0.45f, 62 * u, w - 200 * u, Art.GREY); }
        scrollMost = Math.max(0, (y + scroll * u + insetBottom + 20 * u - h) / u); header("Notes", -1);
    }
    private void chooseNote(float x, float y) { if (y < insetTop + 150 * u || x < w - 230 * u) return; for (float[] g : goes) if (y > g[0] && y < g[1]) { sound.play("tap", 0.5f, 0, 1); night((int) g[2] - 1); return; } }
    private void page() { art.begin(0, false, null); art.plain(); art.whole("paper", 0, 0, w, h, 0, 0, w / 512 / u, h / 512 / u); }
    private void settings() {
        page(); header("Settings", -1); float y = insetTop + 330 * u;
        toggle("sound", save.sound ? "sound" : "mute", "Sounds", save.sound, y, new Runnable() { @Override public void run() { save.sound = sound.on = !save.sound; keep(); } });
        toggle("music", save.music ? "music" : "nomusic", "Music", save.music, y + 200 * u, new Runnable() { @Override public void run() { save.music = sound.music = !save.music; keep(); } });
        toggle("tips", "hand", "Tips", save.tips, y + 400 * u, new Runnable() { @Override public void run() { save.tips = !save.tips; keep(); } });
    }
    private void toggle(String name, String icon, String word, boolean on, float y, Runnable go) {
        art.plain(); art.panel(60 * u, y - 84 * u, w - 60 * u, y + 84 * u); art.fit(icon, 160 * u, y, 90 * u, 90 * u); art.word(word, 260 * u, y, 72 * u, 0, Art.INK); art.word(on ? "On" : "Off", w - 280 * u, y, 60 * u, 0.5f, on ? Art.INK : Art.GREY); button(name, on ? "tick" : "off", w - 160 * u, y, 58 * u, on, go);
    }

    // ---- The neighbours ----------------------------------------------------------------------------------------
    private boolean bookThen;
    private void book() {
        art.begin(0, bookThen, null); art.plain(); art.whole("paper", 0, 0, w, h, 0, 0, w / 512 / u, h / 512 / u); Who[] all = Who.NOW; float y = insetTop + 190 * u - scroll * u, row = 268 * u; int i = 0;
        for (Who p : all) {
            if (p.id.equals("bell")) { i++; continue; }
            if (y > -row && y < h) {
                art.plain(); art.panel(24 * u, y, w - 24 * u, y + row - 18 * u); float k = Math.min(1.18f * u, 0.9f * row / 250); boolean tall = art.top(p.look + "_stand") < -205; art.put(p.look + "_stand", 140 * u, y + row - 36 * u, tall ? k * 0.88f : k * (p.shoe == Who.SMALL ? 1.35f : 1));
                art.word(p.name, 270 * u, y + 54 * u, 58 * u, 0, Art.INK); int m = 0;
                for (int c = 0; c < 9; c++) if (p.does(c)) { float cx = 330 * u + m++ * 128 * u, cy = y + 160 * u; if (save.knows(false, i, c)) icon(Trace.clue(0, c), cx, cy, 116 * u, 0.4f); else { art.alpha = 0.6f; art.put("off", cx, cy, 3.4f * u); art.put("what", cx, cy, 1.35f * u); art.plain(); } }
                float rx = w - 100 * u; art.fit("foot_" + Who.SHOE[p.shoe] + "_wet", rx, y + 200 * u, 104 * u, 50 * u); if (p.lift) art.fit("hatch", rx, y + 90 * u, 80 * u, 110 * u); if (p.ladder) art.fit("ladder", rx - (p.lift ? 96 : 0) * u, y + 90 * u, 76 * u, 112 * u);
            }
            y += row; i++;
        }
        scrollMost = Math.max(0, (y + scroll * u + insetBottom + 20 * u - h) / u); header("People", -1);
    }

    // ---- For checks --------------------------------------------------------------------------------------------
    public int screen() { return screen; }
    public Play play() { return play; }
    public Save saved() { return save; }
    public int nightNow() { return night; }
    public boolean noteUp() { return note != null; }
}
