package heist.game;

import heist.audio.Sound;
import heist.gfx.*;
import heist.sim.*;
import java.util.ArrayList;

/** The whole game: pages, fingers and what comes after what. Everything here runs on the drawing thread except touch and the calls about the window. */
public final class App implements Play.Host {
    public static final int DOWN = 0, MOVE = 1, UP = 2, CANCEL = 3;
    static final int HOME = 0, JOBS = 1, SETTINGS = 2, PLAY = 3, CARD = 4, CREDITS = 5, GUARD = 6, WAIT = 7;
    private static final int GO_ON = 1, ALL_JOBS = 2, ENDLESS = 3, GUARDING = 4, SETUP = 5, BACK = 6, NEXT = 7, AGAIN = 8, LIST = 9, SOUND = 10, MUSIC = 11, COACH = 12, STORY = 13, WHO = 14, SKIP = 15, JOB = 200;
    public final Sound sound = new Sound(); private final Platform p; final Save save; private Gl gl; private Kit kit; private Pen pen; private Xray ray; Ui ui; private Stage stage; Levels levels; Play play; Guarding guarding; int page = HOME; private int w = 1080, h = 2160; private float cutTop, cutBottom, share = 1, age, scroll, scrollV, lastY; private boolean sized, dragging; private int press = -1; private volatile int backs;
    private final ArrayList<float[]> touches = new ArrayList<float[]>(); private int[] cards; private int card; private Runnable then;
    /** Number of the job, or -1; the endless one, or -1. */ int job = -1, endless = -1; private volatile boolean making, fresh; private Coach coach;

    public App(Platform p) { this.p = p; save = Save.read(p.load()); sound.on(save.sound, save.music); }
    private void keep() { p.save(save.write()); }
    public void created(Gl g) {
        gl = g; Kit k = kit; ray = new Xray(g); pen = new Pen(g, p); ui = new Ui(pen); if (k == null) { kit = new Kit(p); levels = new Levels(p); for (String o : save.own) try { String[] a = o.split("\t"); String[] l = java.util.Arrays.copyOfRange(a, 1, a.length); Job.read(l); levels.own.put(Integer.parseInt(a[0]), l); } catch (RuntimeException e) { /* It is made again. */ } stage = new Stage(kit); new Thread("sounds") { public void run() { sound.load(p); } }.start(); music(); } sized = false;
    }
    public void resized(int w, int h) { this.w = w; this.h = h; sized = false; }
    public void density(float d) { }
    public void insets(float top, float bottom) { cutTop = top; cutBottom = bottom; sized = false; }
    public void clock(double now) { }
    /** The film may be smaller than the screen on a slow phone. */ public void share(float s) { if (s != share) { share = s; sized = false; } }
    public void foreground() { sound.quiet(false); }
    public void background() { sound.quiet(true); synchronized (touches) { touches.add(new float[]{CANCEL, 0, 0, 0}); } }
    public void back() { backs++; }
    public void touch(int kind, int id, float x, float y, double time) { synchronized (touches) { touches.add(new float[]{kind, id, x, y}); } }

    // ---- Play.Host ------------------------------------------------------------------------------------------------------------
    public void sound(int e, float pan) { sound.event(e, pan); if (e == State.E_CAUGHT) p.tick(1); else if (e == 200 || e == 201) p.tick(.25f); else if (e == State.E_TAKE || e == State.E_SAFE || e == State.E_KEY) p.tick(.5f); if (e == 203) sound.scene(Sound.FILM, tune()); else if (e == State.E_CAUGHT && play != null) sound.scene(Sound.PLAN, tune()); }
    private int tune() { return job >= 0 ? levels.house(job) : endless >= 0 ? endless % 8 : save.guard % 8; }
    public Kit kit() { return kit; }
    public boolean busy() { return false; }
    /** Plans that were left half made, by job; endless ones count from -1 down. */ private final java.util.HashMap<Integer, String[]> half = new java.util.HashMap<Integer, String[]>(); private int number() { return job >= 0 ? job : -1 - endless; }
    public void leave() { if (play != null && play.through()) { play.mode = Play.END; done(play); return; } if (play != null && !play.helped) half.put(number(), play.texts()); play = null; go(job >= 0 && save.done(0, levels.count()) > 0 ? JOBS : HOME); }
    boolean thinking() { return coach != null && coach.asking(); }
    public void idea(Play q) { coach.idea(q); }
    public void done(Play q) {
        age = 0; sound.scene(Sound.WON, tune()); int m = 1 | (q.gold ? 2 : 0) | (Play.quick(q.time, q.par) && !q.helped ? 4 : 0); if (job >= 0) { save.marks[job] |= m; if (save.best[job] == 0 || q.time < save.best[job]) save.best[job] = q.time; } else if (endless >= 0 && endless == save.endless) { save.stars += Integer.bitCount(m); save.endless++; } got = m; keep(); sound.event(204, 0);
    }
    private int got;

    // ---- going places -----------------------------------------------------------------------------------------------------------
    private void go(int to) { page = to; age = 0; scrollV = 0; press = -1; if (to != PLAY) { play = null; } music(); if (to == JOBS) { int n = save.next(levels.count()); scroll = Math.max(0, levels.house(n) - 1); want = scroll; } }
    Xray eye() { return ray; }
    void peek(int c) { tell(new int[]{c}, null); }
    private float want;
    private void music() { sound.scene(page == PLAY || page == GUARD ? Sound.PLAN : page == CARD ? Sound.TALE : Sound.MENU, page == PLAY || page == GUARD ? tune() : 0); }
    private void tell(int[] c, Runnable after) { sound.mood(c[0] >= Stage.AFTER); cards = c; card = 0; then = after; page = CARD; age = 0; stage.clear(); music(); }
    void start(final int n) {
        final int h = levels.house(n); if (levels.houses.get(h).first == n && (save.cards >> h & 1) == 0) { tell(Stage.before(h), new Runnable() { public void run() { save.cards |= 1 << h; keep(); begin(n); } }); return; } begin(n);
    }
    private void begin(int n) { job = n; endless = -1; save.last = n; Job j = levels.job(n); if (n == levels.count() - 1) for (Job.Loot l : j.loots) if (l.main && !l.heavy) { l.look = 31; break; } open(j, levels.name(n)); }
    private void open(Job j, String title) { play = new Play(this, j, title); hold(play); coach = new Coach(j, job, save.coach, Levels.tricks(j) & ~save.met); play.coach = coach; save.met |= Levels.tricks(j); String[] h = half.remove(number()); if (h != null && h.length == j.crew.length) play.resume(h); keep(); page = PLAY; age = 0; press = -1; music(); }
    void startEndless(final int n) {
        job = -1; endless = n; Job j = levels.endless(n); if (j != null) { open(j, "Job " + (n + 1) + ": " + Levels.place(n)); return; } page = WAIT; age = 0; stock(n);
    }
    /** Makes endless jobs beyond those that come with the game, a few ahead of the player. */
    private void stock(int from) {
        final int n = levels.wanted(from); if (n < 0 || making) return; making = true; Thread t = new Thread("maker") { public void run() { try { levels.make(n); fresh = true; } finally { making = false; } } }; t.setDaemon(true); t.setPriority(Thread.MIN_PRIORITY); t.start();
    }
    private void next() {
        if (endless >= 0) { startEndless(save.endless); return; } final int n = job, h = levels.house(n); final House2 e = new House2(h); boolean all = save.done(e.first, e.count) == e.count; if (all && (save.cards >> 8 + h & 1) == 0) { tell(Stage.after(h), new Runnable() { public void run() { save.cards |= 1 << 8 + h; keep(); if (h == 7) go(CREDITS); else start(save.next(levels.count())); } }); return; } int q = save.next(levels.count()); if (save.done(0, levels.count()) == levels.count()) { go(JOBS); return; } start(n + 1 < levels.count() && save.marks[n + 1] == 0 && save.open(n + 1) ? n + 1 : q);
    }
    private final class House2 { final int first, count; House2(int h) { first = levels.houses.get(h).first; count = levels.houses.get(h).count; } }

    // ---- a frame -------------------------------------------------------------------------------------------------------------------
    public void frame(float dt, double now) {
        if (gl == null) return; if (!sized) { ray.size(w, h, share); pen.size(w, h); ui.size(w, h, cutTop, cutBottom); sized = true; if (play != null) play.placed = false; }
        dt = Math.min(dt, .05f); age += dt; fingers(); while (backs > 0) { backs--; goBack(); }
        if (fresh) { fresh = false; synchronized (levels.own) { save.own.clear(); for (java.util.Map.Entry<Integer, String[]> e : levels.own.entrySet()) { StringBuilder b = new StringBuilder().append(e.getKey()); for (String l : e.getValue()) b.append('\t').append(l); save.own.add(b.toString()); } } keep(); }
        if (page == WAIT && levels.endless(endless) != null) startEndless(endless); else if (!making && age > 1 && (page == WAIT || endlessOpen())) stock(page == WAIT ? endless : save.endless);
        switch (page) { case PLAY: play.frame(ui, ray, pen, dt); if (play != null && play.mode == Play.END) results(); break; case CARD: cardPage(dt); break; case GUARD: guarding.frame(ui, ray, pen, dt); break; default: ui.clear(); menu(dt); } pen.flush();
    }
    private void goBack() { switch (page) { case HOME: p.exit(); break; case PLAY: leave(); break; case CARD: { Runnable r = then; if (r != null) r.run(); break; } case GUARD: guarding = null; go(HOME); break; case CREDITS: go(SETTINGS); break; default: go(HOME); } }
    private void fingers() {
        float[][] t; synchronized (touches) { t = touches.toArray(new float[0][]); touches.clear(); }
        for (float[] e : t) {
            int k = (int) e[0], id = (int) e[1]; float x = e[2], y = e[3];
            if (page == PLAY && play != null && play.mode != Play.END) { if (k == DOWN) play.down(ui, ray, id, x, y); else if (k == MOVE) play.move(ui, ray, id, x, y); else if (k == UP) play.up(ui, ray, id, x, y); else play.cancel(); continue; }
            if (page == GUARD && guarding != null) { if (k == DOWN) guarding.down(ui, ray, id, x, y); else if (k == MOVE) guarding.move(ui, ray, id, x, y); else if (k == UP) guarding.up(ui, ray, id, x, y); else guarding.cancel(); continue; }
            if (id != 0 && k != CANCEL) continue; if (k == DOWN) { press = ui.hit(x, y); lastY = y; dragging = false; downY = y; scrollV = 0; } else if (k == MOVE) { if (Math.abs(y - downY) > 24 * ui.u) dragging = true; if (dragging && page == JOBS || dragging && page == CREDITS) { scroll += (lastY - y) / rowH(); scrollV = (lastY - y) / rowH(); } lastY = y; } else if (k == UP) { if (!dragging) { if (page == CARD) turn(press); else if (press >= 0 && ui.hit(x, y) == press) button(press); } press = -1; } else press = -1;
        }
    }
    private float downY;
    private void turn(int b) { if (age < .35f) return; sound.event(205, 0); if (b == SKIP) { card = cards.length; } else card++; age = 0; stage.clear(); if (card >= cards.length) { card = cards.length - 1; Runnable r = then; then = null; if (r != null) r.run(); } }
    private void button(int b) {
        sound.event(206, 0); p.tick(.3f); if (b >= JOB) { int n = b - JOB; if (save.open(n)) start(n); return; }
        switch (b) {
            case GO_ON: start(save.next(levels.count())); break; case ALL_JOBS: go(JOBS); break; case ENDLESS: if (endlessOpen()) startEndless(save.endless); break; case GUARDING: if (guardOpen()) { guarding = new Guarding(this, save.guard); page = GUARD; age = 0; job = endless = -1; music(); } break; case SETUP: go(SETTINGS); break; case BACK: goBack(); break; case LIST: play = null; go(endless >= 0 ? HOME : JOBS); break;
            case NEXT: next(); break; case AGAIN: { Play q = play; if (q != null) { q.again(); music(); } break; }
            case SOUND: save.sound = !save.sound; sound.on(save.sound, save.music); keep(); break; case MUSIC: save.music = !save.music; sound.on(save.sound, save.music); keep(); break; case COACH: save.coach = !save.coach; if (save.coach) save.met = 0; keep(); break; case STORY: { int d = 0, c = 0; int[] q = new int[Stage.ALL]; for (int h = 0; h < 8; h++) { if ((save.cards >> h & 1) == 1) for (int i : Stage.before(h)) q[c++] = i; if ((save.cards >> 8 + h & 1) == 1) for (int i : Stage.after(h)) q[c++] = i; } if (c == 0) for (int i : Stage.before(0)) q[c++] = i; tell(java.util.Arrays.copyOf(q, c), new Runnable() { public void run() { go(SETTINGS); } }); break; } case WHO: go(CREDITS); scroll = 0; break; default:
        }
    }
    private boolean guardOpen() { return save.done(0, 6) >= 5; }
    /** Endless jobs come once the first house is done, so that what is in them has been met. */
    private boolean endlessOpen() { return save.done(0, 6) >= 6; }
    void guarded(int stars) { save.guardStars += stars; save.guard++; keep(); }
    void home() { guarding = null; go(HOME); }
    private String[] museums; /** The museums found beforehand. */ String[] guards() { if (museums == null) try { museums = new String(p.file("guard.txt"), "UTF-8").trim().split("\n\n"); } catch (java.io.UnsupportedEncodingException e) { throw new IllegalStateException(e); } return museums; }
    void nextNight() { guarding = new Guarding(this, save.guard); music(); }
    private Scene held; /** Lets go of the buffers of a house that is no longer shown. */ void drop(Scene s) { if (s != null && gl != null) s.free(gl); } void hold(Play q) { if (held != null) drop(held); held = q.sc; }

    // ---- pages -----------------------------------------------------------------------------------------------------------------------
    private float rowH() { return 330 * ui.u; }
    private void view(float worldWide, float top, float bottom, float midY) { ray.yaw = .297f; ray.zoom = Math.min(w / worldWide, (bottom - top) / 3.3f); ray.cx = 0; ray.cy = midY + ((top + bottom) / 2 - h / 2f) / ray.zoom; ray.grey = 0; }
    private void window(float x, float y, float ww, float hh) { }
    private void bright(String s, float x, float y, float size, float align) { pen.ink(Pen.PALE, 1).text(s, x, y, size * ui.u, align); }
    private final float[] tmp = new float[12];
    private void icon(Thing t, float x, float y, float size) { ray.draw(t, Scene.to(tmp, ray.wx(x, y), ray.wy(x, y), 0, .3f, 0, size * ui.u / ray.zoom), 1); }

    private String s0(boolean fin, int all) { return fin ? "play again" : save.done(0, all) == 0 ? "Start here" : "Next job"; }
    private float half0(String s) { return pen.wide(s, 92 * ui.u) / 2; }
    private void menu(float dt) {
        float u = ui.u, W = w, top = ui.top; int n = save.next(levels.count()), all = levels.count(); boolean fin = save.done(0, all) == all;
        if (page == HOME || page == WAIT) {
            float foot = ui.h - ui.foot, a = foot - 770 * u; view(3.25f, top, a, -.42f); ray.begin(); stage.home(ray, dt, 0); boolean eo = endlessOpen(); Job.Loot look = null; int hs = levels.house(n);
            if (page == HOME) { int[] lk = lookOf(n); icon(kit.loot(lk[0]), W - 190 * u, a + 215 * u, lk[1] == 1 ? 150 : 330); icon(kit.shutterIcon(), 108 * u, a + 440 * u, 82); icon(kit.camera, W / 2 + 105 * u, a + 436 * u, 300); }
            ray.end(); pen.ink(Pen.RED, 1).text("in Style", ray.sx(.62f, .0f, 0), ray.sy(.62f, -.20f, 0), 150 * u, .5f, -.10f); float m = 34 * u, half = (W - m * 3) / 2;
            if (page == WAIT) { ui.band(a, ui.h); bright("Mr. Sterling is buying", W / 2, a + 260 * u, 64, .5f); bright("another house" + "...".substring(0, 1 + (int) (age * 2) % 3), W / 2, a + 340 * u, 64, .5f); ui.spot(BACK, 0, a + 500 * u, W, 200 * u); bright("back", W / 2, a + 600 * u, 56, .5f); return; }
            band4(a, new float[]{m, a + 26 * u, W - m * 2, 238 * u}, a + 280 * u); band4(a + 280 * u, new float[]{m, a + 298 * u, half, 212 * u, m * 2 + half, a + 298 * u, half, 212 * u}, a + 526 * u); band4(a + 526 * u, new float[]{m, a + 544 * u, half, 130 * u, m * 2 + half, a + 544 * u, half, 130 * u}, ui.h); ui.holes(a + 6 * u, .16f); ui.holes(foot - 34 * u, .16f);
            pen.ink(Pen.INK, 1).text(fin ? "All jobs done!" : levels.houses.get(hs).name, m + 40 * u, a + 58 * u, 46 * u, 0); pen.ink(Pen.RED, 1).text(s0(fin, all), m + 40 * u, a + 149 * u, 84 * u, 0); pen.ink(Pen.INK, .75f).text(fin ? save.stars(0, all) + " of " + all * 3 + " stars" : (n + 1) + ". " + levels.name(n), m + 42 * u, a + 232 * u, 44 * u, 0); float pu = V.sin(age * 4); pen.ink(Pen.RED, 1).ring(m + 40 * u + half0(s0(fin, all)), a + 147 * u, 40 * u + half0(s0(fin, all)) + pu * 5 * u, 50 * u + pu * 3 * u, 8 * u, 1, 7); ui.spot(fin ? ALL_JOBS : GO_ON, m, a + 26 * u, W - m * 2, 238 * u);
            two(m, a + 298 * u, half, "Endless jobs", eo ? "job " + (save.endless + 1) : "after job 6", eo, ENDLESS, 212); two(m * 2 + half, a + 298 * u, half, "You're the guard", guardOpen() ? "night " + (save.guard + 1) : "after 5 jobs", guardOpen(), GUARDING, 212);
            pen.ink(Pen.INK, 1).text("All jobs", m + half / 2, a + 612 * u, 60 * u, .5f); ui.spot(ALL_JOBS, m, a + 544 * u, half, 130 * u); pen.text("Settings", m * 2 + half * 1.5f, a + 612 * u, 60 * u, .5f); ui.spot(SETUP, m * 2 + half, a + 544 * u, half, 130 * u); return;
        }
        float head = top + 150 * u; view(6, head, h, 0); ray.begin();
        if (page == JOBS) {
            int rows = levels.houses.size(); float rh = rowH(), most = Math.max(0, rows - (h - ui.foot - head - 20 * u) / rh); if (!dragging) { scroll += scrollV; scrollV *= .93f; } scroll = V.clamp(scroll, 0, most); float bw = (W - 40 * u - 5 * 14 * u) / 6;
            for (int i = 0; i < rows; i++) { Levels.House q = levels.houses.get(i); float y = head + (i - scroll) * rh; if (y > h || y + rh < head) continue; for (int k = 0; k < q.count; k++) { int e = q.first + k; if (save.marks[e] > 0) { int[] lk = lookOf(e); icon(kit.loot(lk[0]), 20 * u + k * (bw + 14 * u) + bw / 2, y + 214 * u, lk[1] == 1 ? 84 : 150); } } } ray.end();
            for (int i = 0; i < rows; i++) { Levels.House q = levels.houses.get(i); float y = head + (i - scroll) * rh; if (y > h || y + rh < head) continue; float[] win = new float[q.count * 4]; for (int k = 0; k < q.count; k++) { win[k * 4] = 20 * u + k * (bw + 14 * u); win[k * 4 + 1] = y + 96 * u; win[k * 4 + 2] = bw; win[k * 4 + 3] = 190 * u; } ui.band(y, y + rh + 1, win); boolean seen = save.open(q.first); pen.ink(seen ? Pen.PALE : Ui.DIM, 1).text(q.name, 24 * u, y + 50 * u, 54 * u, 0); if (seen) { ui.star(W - 160 * u, y + 46 * u, 20 * u, true, 0xF6C22A, 1); bright(save.stars(q.first, q.count) + "/" + q.count * 3, W - 130 * u, y + 48 * u, 42, 0); }
                for (int k = 0; k < q.count; k++) { int e = q.first + k; float x = win[k * 4], yy = win[k * 4 + 1]; boolean open = save.open(e), next = e == n && save.marks[e] == 0; if (!open) pen.ink(Ui.FILM, .72f).box(x, yy, bw, 190 * u); pen.ink(open ? next ? Pen.RED : Pen.INK : Ui.DIM, 1).text("" + (e + 1), save.marks[e] > 0 ? x + 30 * u : x + bw / 2, save.marks[e] > 0 ? yy + 32 * u : yy + 92 * u, (save.marks[e] > 0 ? 40 : 78) * u, .5f); if (next) { float pu = V.sin(age * 4) * 3 * u; pen.ring(x + bw / 2, yy + 92 * u, 62 * u + pu, 56 * u + pu, 8 * u, 1, 3); } for (int s = 0; s < 3 && save.marks[e] > 0; s++) ui.star(x + bw / 2 + (s - 1) * 44 * u, yy + 215 * u, 16 * u, (save.marks[e] >> s & 1) == 1, (save.marks[e] >> s & 1) == 1 ? 0xF6C22A : Ui.DIM, 1); if (open && yy + 190 * u > head) ui.spot(JOB + e, x, Math.max(yy, head), bw, yy + 230 * u - Math.max(yy, head)); } }
            float end = head + (rows - scroll) * rh; if (end < h) ui.band(end, h); header("All jobs", save.stars(0, all) + " stars");
        } else if (page == SETTINGS) {
            ray.end(); float m = 60 * u, y = head + 40 * u, hh = 150 * u; String[] a = {"Sound: " + (save.sound ? "on" : "off"), "Music: " + (save.music ? "on" : "off"), "Coach: " + (save.coach ? "on" : "off"), "See the story again", "Who made what"}; int[] b = {SOUND, MUSIC, COACH, STORY, WHO}; float yy = head; for (int i = 0; i < 5; i++) { ui.band(yy, y + hh + 20 * u, m, y, W - m * 2, hh); boolean off = a[i].endsWith("off"); pen.ink(off ? Ui.DIM : Pen.INK, 1).text(a[i], W / 2, y + 78 * u, 66 * u, .5f); ui.spot(b[i], m, y, W - m * 2, hh); yy = y + hh + 20 * u; y += hh + 46 * u; } ui.band(yy, h); bright("The coach points at the next step in the", W / 2, y + 40 * u, 42, .5f); bright("first jobs and names every new trick.", W / 2, y + 92 * u, 42, .5f); header("Settings", ""); 
        } else { ray.end(); if (!dragging) scroll += scrollV; scrollV *= .93f; scroll = V.clamp(scroll, 0, 3); float y = head + 60 * u - scroll * rowH(); pen.ink(Pen.INK, 1); for (String s : CREDIT) y += pen.lines(s, 50 * u, y, 40 * u, W - 100 * u, 0) + 22 * u; header("Who made what", ""); }
    }
    static final int[] LOOTS = {4, 5, 1, 24, 6, 8, 3, 0};
    static final String[] CREDIT = {"Heist in Style. Idea, rules, drawings and code made for this game.", "The bodies are BodyParts3D, (c) The Database Center for Life Science, CC BY 4.0, as prepared by open-anatomy-3d. They were made simpler here.", "People move as real people did for the CMU Graphics Lab Motion Capture Database (mocap.cs.cmu.edu, made with funding from NSF EIA-0196217), partly by way of DeepMimic and PyBullet.", "The songs were written for this game and recorded note by note with real instruments: tonejs-instruments by Nicholaus P. Brosowsky (CC BY 3.0), the Versilian Community Sample Library (CC0) and, for drums, upright bass and most other sounds, earshot by Leon Lin (MIT) with recordings by many people, all named in sound-credits.txt inside the app.", "The handwriting is Kalam by Indian Type Foundry, SIL Open Font License.", "Sound is read by Concentus, an Opus reader by Logan Stromberg and others."};
    private void header(String s, String right) { ui.band(0, ui.top + 150 * ui.u); float bx = 52 * ui.u, by = ui.top + 76 * ui.u; pen.ink(Pen.PALE, 1).line(8 * ui.u, 1, bx + 22 * ui.u, by - 24 * ui.u, bx - 6 * ui.u, by, bx + 22 * ui.u, by + 24 * ui.u); pen.text(s, 112 * ui.u, by, 66 * ui.u, 0); bright(right, w - 30 * ui.u, by, 44, 1); ui.spot(BACK, 0, ui.top, 420 * ui.u, 150 * ui.u); }
    private void band4(float y0, float[] win, float y1) { ui.band(y0, y1 + 1, win); }
    private void two(float x, float y, float ww, String a, String b, boolean on, int id, int hh) { float u = ui.u; if (!on) pen.ink(Ui.FILM, .55f).box(x, y, ww, hh * u); pen.ink(on ? Pen.INK : Ui.DIM, 1).text(a, x + ww / 2, y + 60 * u, 54 * u, .5f); pen.ink(on ? Pen.RED : Ui.DIM, 1).text(b, x + ww / 2 + 60 * u, y + 142 * u, 54 * u, .5f); if (on) ui.spot(id, x, y, ww, hh * u); }
    private int[][] looks; private int[] lookOf(int n) { if (looks == null) looks = new int[levels.count()][]; if (looks[n] == null) { Job j = levels.job(n); looks[n] = new int[]{0, 0}; for (Job.Loot l : j.loots) if (l.main) { looks[n] = new int[]{l.look, l.heavy ? 1 : 0}; break; } if (n == levels.count() - 1) looks[n] = new int[]{31, 0}; } return looks[n]; }

    private void cardPage(float dt) {
        ui.clear(); float u = ui.u, top = ui.top + 110 * u, foot = h - ui.foot - 470 * u; int c = cards[card]; boolean low = c == 5 || c == 8 || c == 9 || c == 10 || c >= 13 && c < 20 || c == 23; view(low ? 3.15f : 3.5f, top, foot, low ? 1.1f : 1.45f); ray.begin(); stage.card(ray, c, age, dt); ray.end(); for (Object[] o : stage.tags) { int k = (Integer) o[3]; pen.ink(k == 0 ? Pen.INK : Ui.INKS[k - 1], 1).text((String) o[0], ray.sx((Float) o[1], (Float) o[2], 0), ray.sy((Float) o[1], (Float) o[2], 0), 62 * u, .5f, -.04f); } ui.band(0, top); ui.band(foot, h); ui.holes(top - 28 * u, .16f); ui.holes(foot + 14 * u, .16f);
        String s = Stage.TEXT[c]; int n = 0; float y = foot + 130 * u; float shown = age * 34; for (String l : s.split("\n")) { int k = (int) Math.max(0, Math.min(l.length(), shown - n)); float z = 68 * u, x0 = w / 2f - pen.wide(l, z) / 2; pen.ink(Pen.PALE, 1).text(l.substring(0, k), x0, y, z, 0); n += l.length(); y += 88 * u; }
        if (age > .8f) { float bx = w - 90 * u + 6 * u * V.sin(age * 5), by = h - ui.foot - 70 * u; pen.ink(Pen.PALE, 1).line(8 * u, 1, bx - 14 * u, by - 24 * u, bx + 12 * u, by, bx - 14 * u, by + 24 * u); } if (cards.length > 1) { pen.ink(Ui.DIM, 1).text("skip", 80 * u, h - ui.foot - 70 * u, 46 * u, .5f); ui.spot(SKIP, 0, h - ui.foot - 140 * u, 200 * u, 140 * u); for (int i = 0; i < cards.length && cards.length < 9; i++) pen.ink(i == card ? Pen.PALE : Ui.DIM, i == card ? 1 : .5f).dot(w / 2f + (i - (cards.length - 1) / 2f) * 34 * u, h - ui.foot - 70 * u, 8 * u); }
    }

    /** After a job: what counted, and what is missing. */
    private void results() {
        float u = ui.u, W = w - 90 * u, H = 860 * u, x = 45 * u, y = (h - H) / 2 - 60 * u, in = V.step(0, .3f, age); y += (1 - in) * 300 * u; Play q = play; pen.ink(Ui.FILM, .35f * in).box(0, 0, w, h); pen.ink(0xF4F9F7, in).box(x, y, W, H); pen.ink(Pen.INK, in).line(9 * u, 2, x, y, x + W, y - 4 * u, x + W + 3, y + H, x, y + H + 3, x, y - 6 * u);
        ui.clear(); pen.ink(Pen.RED, in).text("Out and away!", w / 2f, y + 105 * u, 118 * u, .5f, -.03f); int golds = 0, mine = 0; State s = q.night.at(q.night.end() + 1); for (Job.Loot l : q.j.loots) if (!l.main) { golds++; if (s.loot(l.id) >= 100) mine++; }
        String[] a = {"You got what you came for", golds == 0 ? "Nothing left behind" : "Gold: " + mine + " of " + golds, q.helped ? "Time: only for plans of your own" : "In " + secs(q.time) + " (star: " + secs(q.par) + " or less)"}; for (int i = 0; i < 3; i++) { float t = V.clamp((age - .3f - i * .28f) * 4, 0, 1); boolean on = (got >> i & 1) == 1; float yy = y + (245 + i * 105) * u; ui.star(x + 95 * u, yy, (on ? 38 : 32) * u * (on ? 1.5f - .5f * t : 1) * Math.max(.01f, t), on, on ? 0xF6B800 : 0x9FB0BE, t); pen.ink(on ? Pen.INK : 0x7A8A9A, t).text(a[i], x + 165 * u, yy, 54 * u, 0); }
        if (job >= 0 && Integer.bitCount(got) < 3) pen.ink(0x7A8A9A, 1).text("You can fix the plan and try for more.", w / 2f, y + 545 * u, 42 * u, .5f); float by = y + 590 * u; boolean full = Integer.bitCount(got) == 3; note(AGAIN, x + 40 * u, by, W / 2 - 60 * u, 110 * u, "better plan", Pen.INK, 5); note(LIST, x + W / 2 + 20 * u, by, W / 2 - 60 * u, 110 * u, endless >= 0 ? "home" : "all jobs", Pen.INK, 5); note(NEXT, x + 40 * u, by + 128 * u, W - 80 * u, 120 * u, "next job", Pen.RED, 9);
    }
    private void note(int id, float x, float y, float ww, float hh, String s, int ink, float t) { pen.ink(ink, 1).line(t * ui.u, 1.5f, x, y, x + ww, y - 2, x + ww + 2, y + hh, x, y + hh + 2, x, y - 4).text(s, x + ww / 2, y + hh / 2 + 2, (ink == Pen.RED ? 74 : 56) * ui.u, .5f); ui.spot(id, x, y, ww, hh); }
    static String secs(int q) { return (q + 3) / 4 + " s"; }
}
