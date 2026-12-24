package slip.game;

import java.util.ArrayList;
import java.util.List;
import slip.audio.Sound;
import slip.gfx.Assets;
import slip.gfx.Figure;
import slip.gfx.Gl;
import slip.gfx.Look;
import slip.gfx.Outfit;
import slip.gfx.Ui;
import slip.gfx.World;
import slip.sim.Course;
import slip.sim.Skier;
import slip.sim.U;

/** The whole game: which page is open, what a touch means and what is drawn. */
public final class App {
    public static final int DOWN = 0, MOVE = 1, UP = 2, CANCEL = 3;
    public static final int HOME = 0, MAP = 1, RIDE = 2, DRESS = 3, TUNE = 4;
    private static final int CREAM = 0xFFF6E4, INK = 0x2A3350, GOLD = 0xFFC94A;

    private final Platform device;
    public final Sound sound;
    public final Save save;
    private Gl gl;
    private World world;
    private Ui ui;
    private int w = 1, h = 1;
    private float insetT, insetB;

    public int page = HOME;
    /** Seconds this page has been open. */
    private float open;
    private float clock;
    public Run run;
    private Outfit you = new Outfit();

    public App(Platform p) {
        device = p;
        save = Save.read(p.load());
        sound = new Sound();
        sound.soundOn = save.sound;
        sound.musicOn = save.music;
        race = save.next();
        shown = race / Journey.EACH;
        dress();
        want(race);
        if (!save.begun) page = RIDE;
    }

    // ---- The device ------------------------------------------------------------------------------------------------------

    public void created(Gl g) {
        gl = g;
        world = new World(g);
        ui = new Ui(g);
        java.util.Arrays.fill(posters, 0);
        loaded = null;
    }

    public void resized(int w, int h) {
        this.w = w;
        this.h = h;
        ui.screen(w, h, insetT, insetB);
    }

    public void insets(float t, float b) {
        insetT = t;
        insetB = b;
        if (ui != null) ui.screen(w, h, t, b);
    }

    public void background() {
        sound.away = true;
        if (page == RIDE && run != null && run.going && !run.over) paused = true;
        store();
    }

    public void foreground() { sound.away = false; }

    private void store() { device.save(save.text()); }

    /** The phone's back key or gesture. */
    public synchronized void back() { queue.add(new float[]{-1, 0, 0, 0}); }

    private final List<float[]> queue = new ArrayList<float[]>();

    public synchronized void touch(int kind, int finger, float x, float y) { queue.add(new float[]{kind, finger, x, y}); }

    // ---- Getting runs ready ------------------------------------------------------------------------------------------------

    private volatile Run ready;
    private volatile int wanted = Integer.MIN_VALUE;
    private Run loaded;
    private Thread loader;

    /** Asks for a run to be made in the background; race number, or -1 - mountain for a free one. */
    private void want(final int id) {
        if (wanted == id && (loader != null || run != null && run.id == id)) return;
        wanted = id;
        final int level = save.level;
        final String line = id >= 0 ? save.line[id] : null;
        final Outfit o = you;
        final float wax = wax();
        loader = new Thread("run") {
            @Override
            public void run() {
                Run r = new Run(id, level, o, wax, line, sound, device);
                if (wanted == id) ready = r;
            }
        };
        loader.start();
    }

    private boolean isReady(int id) { return run != null && run.id == id; }

    private void take() {
        Run r = ready;
        if (r != null && r.id == wanted) {
            run = r;
            ready = null;
            loader = null;
            settle();
        }
        if (run != null && loaded != run && world != null) {
            if (loaded == null || loaded.baked != run.baked) world.show(run.baked);
            world.sky("sky" + run.mountain() + ".webp");
            loaded = run;
        }
    }

    /** Lets clothes and camera come to rest. */
    private void settle() {
        run.eye.swing = page == RIDE && !fromHome ? 1 : 0;
        for (int i = 0; i < 50; i++) run.step(1 / 60f);
    }

    /** Nothing is being made ready any more. */
    public boolean idle() { return loader == null && run != null; }

    private boolean fromHome;

    private float wax() { return 1 - 0.022f * Gear.ALL[save.worn[Gear.SKIS]].extra; }

    private void dress() { for (int g : save.worn) Gear.wear(you, Gear.ALL[g]); }

    /** How often in a row this race went badly; the others then take it a little easier. */
    private int lost, lostAt = -1;

    private void again() {
        run = new Run(run, save.level - 0.3f * Math.min(3, lost), you, wax(), run.id >= 0 ? save.line[run.id] : null);
        fromHome = false;
        settle();
        paused = false;
        won = null;
        kept = false;
        held = spare = -1;
        open = 0;
    }

    // ---- Touch ---------------------------------------------------------------------------------------------------------------

    private static final class Spot {
        float x, y, r;
        int act;
    }

    private final List<Spot> spots = new ArrayList<Spot>();
    private int pressed = -1, finger = -1, held = -1;
    private float downX, downY, x, y, slide, slideV, steerX;
    private boolean moved;
    /** The finger on the way down: where it is, where it counts from, since when, and its last few places. */
    private float steerY, restY, downFor, beganX, beganY;
    private final float[] pathX = new float[6], pathY = new float[6];
    private int pathN;
    private boolean flicked, fresh;
    /** A second finger that is down, ready to take over. */
    private int spare = -1;
    private float spareX, spareY;
    private float pressing;

    private float hot(int act, float x, float y, float r) {
        Spot s = new Spot();
        s.act = act;
        s.x = x;
        s.y = y;
        s.r = r;
        spots.add(s);
        return act == pressed ? pressing : 0;
    }

    private static final int A_RACES = 1, A_FREE = 2, A_DRESS = 3, A_TUNE = 4, A_BACK = 5, A_GO = 6, A_AGAIN = 7, A_NEXT = 8, A_HOME = 9, A_PAUSE = 10, A_RESUME = 11,
        A_SOUND = 12, A_MUSIC = 13, A_BUZZ = 14, A_LEVEL = 20, A_NODE = 30, A_KIND = 70, A_ITEM = 80, A_LEFT = 140, A_RIGHT = 141;

    private void handle() {
        List<float[]> q;
        synchronized (this) {
            if (queue.isEmpty()) return;
            q = new ArrayList<float[]>(queue);
            queue.clear();
        }
        for (float[] e : q) {
            int kind = (int) e[0], id = (int) e[1];
            float px = e[2] / ui.unit, py = e[3] / ui.unit;
            if (kind == -1) { backKey(); continue; }
            if (kind == DOWN) {
                Spot best = null;
                float near = 1e9f;
                for (Spot s : spots) {
                    float d = U.sqrt((px - s.x) * (px - s.x) + (py - s.y) * (py - s.y)) - s.r;
                    if (d < 7 && d < near) { near = d; best = s; }
                }
                if (best != null && finger < 0) {
                    pressed = best.act;
                    finger = id;
                    moved = false;
                } else if (page == RIDE && run != null && !paused && !run.over) {
                    // A second finger while the first one steers: jump.
                    if (held >= 0 && held != id && run.going) { spare = id; spareX = px; spareY = py; hop(true); continue; }
                    held = id;
                    steerX = beganX = px;
                    steerY = restY = beganY = py;
                    downFor = 0;
                    pathN = 0;
                    flicked = false;
                    fresh = run.going;
                    if (!run.going && open > 0.25f) {
                        run.go();
                        if (!save.begun) { save.begun = true; store(); }
                    }
                } else if (finger < 0) { finger = id; pressed = -1; moved = false; }
                if (finger == id) { downX = x = px; downY = y = py; slideV = 0; }
            } else if (kind == MOVE) {
                if (id == held) { steerX = px; steerY = py; }
                if (id == spare) { spareX = px; spareY = py; }
                if (id == finger) {
                    if (U.abs(px - downX) > 10 || U.abs(py - downY) > 10) moved = true;
                    if (moved && page == MAP) slide = (px - downX) / ui.wide;
                    if (moved && page == DRESS) { spin += (px - x) * 0.012f; }
                    x = px;
                    y = py;
                }
            } else {
                if (id == spare) spare = -1;
                if (id == held) {
                    if (kind == UP && fresh && !flicked) {
                        // What the finger did just before it left: next to nothing is a tap, a quick stroke a flick.
                        boolean brief = downFor < 0.22f;
                        int k = Math.min(pathN - 1, 5);
                        float dx = px - (brief || k < 0 ? beganX : pathX[k]), dy = py - (brief || k < 0 ? beganY : pathY[k]);
                        if (brief && U.abs(dx) + U.abs(dy) < 16) hop(true);
                        else stroke(dx, dy, 30, 36);
                    }
                    held = -1;
                    // The other thumb takes over.
                    if (spare >= 0) { held = spare; spare = -1; steerX = beganX = spareX; steerY = restY = beganY = spareY; downFor = 0; pathN = 0; fresh = flicked = false; }
                }
                if (id == finger) {
                    int act = pressed;
                    finger = -1;
                    pressed = -1;
                    if (page == MAP && moved && U.abs(slide) > 0.12f && kind == UP) {
                        int to = shown - (slide > 0 ? 1 : -1);
                        if (to >= 0 && to < Journey.MOUNTAINS) { slide -= Math.signum(slide); shown = to; pick(); sound.play("turn", 0.5f, 1, 0); }
                    } else if (kind == UP && act >= 0 && !(moved && far(act))) act(act);
                }
            }
        }
    }

    private void hop(boolean meant) {
        if (page != RIDE || run == null || paused || run.over || !run.going) return;
        boolean air = run.you().air && run.you().trick == 0;
        run.tap();
        if (air && run.you().trick != 0) learn(4);
        else if (meant) learn(1);
    }

    /** A quick stroke of the finger: up from the snow is a jump, any way at all in the air a trick. Returns whether it was one. */
    private boolean stroke(float dx, float dy, float inAir, float onSnow) {
        if (page != RIDE || run == null || paused || run.over) return false;
        Skier me = run.you();
        if (me.air && me.airTime > 0.10f) {
            if (dx * dx + dy * dy < inAir * inAir) return false;
            if (run.trick(U.abs(dx) > U.abs(dy) ? dx < 0 ? 1 : 2 : dy > 0 ? 3 : 4)) learn(4);
            return true;
        }
        if (-dy < onSnow || -dy < 1.5f * U.abs(dx)) return false;
        hop(false);
        return true;
    }

    /** Reads quick moves of the finger that steers: up is a jump, any way at all in the air is a trick. Slow ones set the pace. */
    private void flick(float dt) {
        if (held < 0) { run.pace = 0; return; }
        downFor += dt;
        System.arraycopy(pathX, 0, pathX, 1, 5);
        System.arraycopy(pathY, 0, pathY, 1, 5);
        pathX[0] = steerX;
        pathY[0] = steerY;
        pathN = Math.min(6, pathN + 1);
        int k = Math.min(pathN - 1, Math.max(1, Math.round(0.08f / Math.max(0.004f, dt))));
        if (k > 0 && k < 6) {
            float dx = pathX[0] - pathX[k], dy = pathY[0] - pathY[k];
            // While the finger stays down only a very quick one is a jump; pushing up briskly just means faster.
            if (flicked) { if (dx * dx + dy * dy < 144) flicked = false; }
            else flicked = stroke(dx, dy, 34, 88);
        }
        restY = U.clamp(restY, steerY - 74, steerY + 74);
        float up = restY - steerY;
        run.pace = Math.signum(up) * U.sat((U.abs(up) - 13) / 46);
        if (run.pace > 0.6f) { paceFor += dt; if (paceFor > 0.5f) learn(2); }
        else if (run.pace < -0.6f) { paceFor += dt; if (paceFor > 0.4f) learn(8); }
        else paceFor = 0;
    }

    private float paceFor;

    private void learn(int bit) {
        if (run != null && run.going && (save.knows & bit) == 0) { save.knows |= bit; lessonAt = null; store(); }
    }

    /** What is being shown right now, 0 for nothing, how long, and the thing it is about. */
    private int lesson, holds;
    private float lessonFor, steered, braked;
    private Course.Thing lessonAt;

    /** The first time something new can be done, the world holds its breath for a moment. Returns how fast time runs. */
    private float lessons(Run r, Skier me, float dt) {
        int was = lesson;
        lesson = 0;
        boolean hold = false;
        if (r.going && !r.over && me.state == Skier.RIDE) {
            float v = Math.max(5, me.speed());
            steered += held >= 0 && U.abs(r.aim) > 0.15f ? dt : 0;
            if (steered > 0.9f) learn(16);
            if ((save.knows & 1) == 0 && !me.air) {
                for (Course.Thing t : r.course.worksNear(me.z + v * 0.5f)) if (t.kind == Course.LOG && t.z > me.z + 1 && t.z - me.z < v * 0.62f && U.abs(Course.across(t, me.x, me.z)) < t.wide / 2 + 1) {
                    if (lessonAt != t) { lessonAt = t; lessonFor = 0; holds++; }
                    lesson = 1;
                    // Time slows twice at the most, and not for long.
                    hold = holds <= 2 && lessonFor < 1.8f;
                }
            } else if ((save.knows & 5) == 1 && me.air && me.trick == 0 && me.airTime > 0.2f && me.left(r.course) > 1.05f) {
                lesson = 4;
                hold = was != 4 || lessonFor < 1.8f;
            }
            if (lesson == 0 && (save.knows & 16) == 0 && r.since > 0.5f) lesson = 16;
            if (lesson == 0 && (save.knows & 2) == 0 && r.since > 1.2f && r.since < 11 && held >= 0 && !me.air) lesson = 2;
            if (lesson == 0 && (save.knows & 26) == 18 && me.speed() > 25 && !me.air) {
                lesson = 8;
                braked += dt;
                if (braked > 3.5f) learn(8);
            }
        }
        if (lesson != was && lesson != 0 && lesson != 1) lessonFor = 0;
        lessonFor += dt;
        slowly += ((hold ? 0.06f : 1) - slowly) * U.ease(dt, hold ? 0.04f : 0.10f);
        return slowly;
    }

    private float slowly = 1;

    /** Two or three words and the finger's own move, drawn in thread. */
    private void lesson(Run r) {
        if (lesson == 0) return;
        float a = U.sat(lessonFor * 6), mid = ui.wide / 2, y = ui.tall * 0.30f, t = lessonFor % 1.3f / 1.3f;
        String[] say = lesson == 1 ? new String[]{"Tap", "to jump"} : lesson == 4 ? new String[]{"Swipe", "to flip"} : lesson == 16 ? new String[]{"Hold", "and slide to steer"} : lesson == 2 ? new String[]{"Push up", "to go faster"} : new String[]{"Pull down", "to brake"};
        ui.glow(mid, y - 4, 330, 170, 0x1A2030, 0.62f * a);
        ui.words(say[0], mid, y, 42, GOLD, a);
        ui.words(say[1], mid, y + 31, 24, CREAM, a);
        // The finger: a ring that beats, or slides the way to go.
        float fx = held >= 0 ? steerX : mid, fy = held >= 0 ? Math.min(steerY, ui.tall - 110) - 74 : ui.tall * 0.74f, go = U.step(0.15f, 0.75f, t), fade = a * (1 - U.step(0.8f, 1, t));
        if (lesson == 1) {
            float beat = U.sin(t * U.PI);
            ui.glow(fx, fy, 130, 130, 0x1A2030, 0.45f * a);
            ui.bit("ring", fx, fy, 96 - 34 * beat, clock * 0.4f, CREAM, a);
            ui.bit("button", fx, fy, 38 + 8 * beat, 0, GOLD, a);
            return;
        }
        if (lesson == 16) {
            float sx = mid + U.sin(lessonFor * 2.4f) * ui.wide * 0.24f, sy = ui.tall * 0.80f;
            ui.glow(mid, sy, ui.wide * 0.8f, 130, 0x1A2030, 0.40f * a);
            ui.cord(mid - ui.wide * 0.24f, sy, mid + ui.wide * 0.24f, sy, 6, CREAM, 0.8f * a);
            ui.bit("ring", sx, sy, 58, clock * 0.4f, CREAM, a);
            ui.bit("button", sx, sy, 38, 0, GOLD, a);
            return;
        }
        float dir = lesson == 8 || lesson == 4 ? 1 : -1, y0 = fy - dir * 42, y1 = y0 + dir * 84 * go;
        ui.glow(fx, fy, 130, 190, 0x1A2030, 0.45f * a);
        if (go > 0.02f) ui.cord(fx, y0, fx, y1, 9, GOLD, fade);
        ui.bit("ring", fx, y1, 52, clock * 0.4f, CREAM, fade);
        ui.bit("button", fx, y1, 32, 0, GOLD, fade);
    }

    /** Whether the finger has left what it pressed. */
    private boolean far(int act) {
        for (Spot s : spots) if (s.act == act) return U.sqrt((x - s.x) * (x - s.x) + (y - s.y) * (y - s.y)) > s.r + 22;
        return true;
    }

    private void backKey() {
        if (page == RIDE) {
            if (run != null && run.going && !run.over && !paused) paused = true;
            else act(A_HOME);
        } else if (page == HOME) device.exit();
        else act(A_BACK);
    }

    /** Takes off what was only being looked at. */
    private void untry() {
        if (trying < 0) return;
        trying = -1;
        dress();
    }

    private void turnTo(int p) {
        page = p;
        open = 0;
        untry();
        pressed = finger = held = spare = -1;
        if (p == HOME || p == DRESS) {
            if (run == null || run.going || run.id < 0) { fromHome = true; home(); }
        }
    }

    /** The mountain of the next race, with everyone waiting at the top. */
    private void home() {
        race = save.next();
        shown = race / Journey.EACH;
        if (run != null && run.id == race && wanted == race) { again(); run.eye.swing = 0; fromHome = true; }
        else want(race);
    }

    private void act(int a) {
        sound.play("tap", 0.55f, 1, 0);
        device.tick(0.2f);
        if (a >= A_ITEM && a < A_LEFT) { wearOrShow(a - A_ITEM); return; }
        if (a >= A_KIND && a < A_ITEM) { kind = a - A_KIND; untry(); return; }
        if (a >= A_NODE && a < A_KIND) {
            int r = a - A_NODE;
            if (save.open(r)) race = r;
            else nudge = 1;
            return;
        }
        if (a >= A_LEVEL && a < A_NODE) { save.level = a - A_LEVEL; wanted = Integer.MIN_VALUE; want(race); store(); return; }
        switch (a) {
            case A_RACES: shown = race / Journey.EACH; turnTo(MAP); break;
            case A_FREE: turnTo(RIDE); fromHome = true; freeNow = true; want(-1 - shown); paused = false; won = null; break;
            case A_DRESS: turnTo(DRESS); kind = Gear.COAT; trying = -1; spin = 0; break;
            case A_TUNE: turnTo(TUNE); break;
            case A_BACK: turnTo(HOME); break;
            case A_GO:
                if (save.open(race)) start(race);
                else { race = save.next(); shown = race / Journey.EACH; nudge = 1; }
                break;
            case A_AGAIN: again(); break;
            case A_NEXT:
                race = Math.min(Journey.RACES - 1, run.id + 1);
                shown = race / Journey.EACH;
                turnTo(MAP);
                break;
            case A_HOME: paused = false; if (run != null && run.id < 0 || run == null || !run.over) turnTo(HOME); else { shown = race / Journey.EACH; turnTo(MAP); } break;
            case A_PAUSE: paused = true; break;
            case A_RESUME: paused = false; break;
            case A_SOUND: save.sound = sound.soundOn = !save.sound; store(); break;
            case A_MUSIC: save.music = sound.musicOn = !save.music; store(); break;
            case A_BUZZ: save.buzz = !save.buzz; store(); break;
            case A_LEFT: case A_RIGHT: {
                int to = shown + (a == A_LEFT ? -1 : 1);
                if (to >= 0 && to < Journey.MOUNTAINS) { slide = a == A_LEFT ? -1 : 1; shown = to; pick(); }
                break;
            }
            default:
        }
    }

    private boolean freeNow;

    private void start(int r) {
        race = r;
        save.race = r;
        freeNow = false;
        paused = false;
        won = null;
        kept = false;
        if (isReady(r)) { fromHome = !run.going; if (run.going) again(); turnTo(RIDE); }
        else { fromHome = false; turnTo(RIDE); want(r); }
    }

    // ---- A picture -------------------------------------------------------------------------------------------------------------

    /** Chosen race, and the mountain on show. */
    public int race, shown;
    private boolean paused, kept;
    private Gear won;

    public void frame(float dt) {
        clock += dt;
        open += dt;
        pressing += ((pressed >= 0 ? 1 : 0) - pressing) * U.ease(dt, 0.04f);
        if (pressed < 0) pressing = 0;
        handle();
        take();
        spots.clear();
        if (finger < 0 || page != MAP) slide += (0 - slide) * U.ease(dt, 0.10f);
        boolean busy = run == null || loaded == null || page == RIDE && wanted != run.id && wanted != Integer.MIN_VALUE;
        if (busy) { waiting(); music(); ui.flush(); return; }
        switch (page) {
            case MAP: map(dt); break;
            case RIDE: ride(dt); break;
            default: stage(dt);
        }
        ui.flush();
        music();
    }

    private void music() {
        if (page != RIDE) { sound.airy(0); sound.music(2); sound.lively(1); sound.quiet(); return; }
        if (run == null || !run.going) { sound.music(2); sound.lively(1); return; }
        int m = run.mountain();
        sound.music(m == 1 || m == 5 ? 1 : 0);
        float v = run.music();
        if (paused) { v = 0; sound.airy(0); }
        sound.lively(v);
        if (paused) sound.quiet();
    }

    private void waiting() {
        gl.viewport(w, h);
        gl.clear(0.86f, 0.87f, 0.84f);
        int m = page == RIDE && wanted < 0 && wanted > -10 ? -1 - wanted : race / Journey.EACH;
        ui.picture(poster(m), POSTER, 0, 1);
        if (!save.begun || page == HOME) logo(1);
        // A needle's thread runs round while the slope is being sewn.
        for (int i = 0; i < 3; i++) ui.bit("bead", ui.wide / 2 + (i - 1) * 18, ui.tall - ui.bottom - 40 - 5 * Math.max(0, U.sin(clock * 5 - i * 0.8f)), 10, 0, you.b[0] > 0 ? GOLD : GOLD, 1);
    }

    private void logo(float a) {
        float y = ui.top + 66;
        boolean light = Look.ALL[run != null ? run.mountain() : race / Journey.EACH].bright;
        ui.glow(ui.wide / 2, y - 14, 420, 170, light ? CREAM : 0x23304E, light ? 0.75f * a : 0.42f * a);
        ui.words("Ski in Style", ui.wide / 2, y, 52, light ? INK : CREAM, a);
        // Two ski tracks for an underline.
        for (int k = 0; k < 2; k++) {
            float px = 0, py = 0;
            for (int i = 0; i <= 22; i++) {
                float t = i / 22f, qx = ui.wide / 2 - 128 + 256 * t, qy = y + 17 + k * 6 + 4.5f * U.sin(t * 12.5f);
                if (i > 0) ui.cord(px, py, qx, qy, 4.2f, 0xE8402A, a);
                px = qx;
                py = qy;
            }
        }
    }

    // ---- Home, clothes, settings: the skier at the top of the mountain -----------------------------------------------------------

    /** turned: scarves are looked at from behind. */
    private float spin, turned;
    private int kind = Gear.COAT, trying = -1;
    private float dressIn;

    private void stage(float dt) {
        Run r = run;
        turned += ((kind == Gear.SCARF ? 2.2f : 0) - turned) * U.ease(dt, 0.2f);
        dressIn += ((page == DRESS ? 1 : 0) - dressIn) * U.ease(dt, 0.18f);
        r.eye.turn = (run.mountain() == 1 ? 0.62f : 0.38f) + 0.10f * U.sin(clock * 0.21f) * (1 - dressIn) + (spin + turned) * dressIn;
        r.eye.near = U.mix(4.7f, 3.9f, dressIn);
        r.eye.eyeHigh = U.mix(1.15f, 1.35f, dressIn);
        r.eye.lookHigh = U.mix(1.02f, 0.62f, dressIn);
        r.eye.frontFov = U.mix(44, 48, dressIn);
        r.eye.swing = 0;
        r.step(dt);
        r.draw(world, w, h, dt, page != DRESS);
        if (page == HOME) {
            logo(1);
            float y = ui.tall - ui.bottom - 78, mid = ui.wide / 2;
            ui.glow(mid, y + 30, 470, 240, 0x23304E, 0.30f);
            ui.patch("race", mid, y, 122, hot(A_RACES, mid, y, 60), 1);
            ui.patch("free", mid - 112, y + 16, 82, hot(A_FREE, mid - 112, y + 16, 40), 1);
            ui.patch("dress", mid + 112, y + 16, 82, hot(A_DRESS, mid + 112, y + 16, 40), 1);
            ui.patch("tune", ui.wide - 34, ui.top + 122, 46, hot(A_TUNE, ui.wide - 34, ui.top + 122, 24), 1);
        } else if (page == TUNE) tuning();
        else wardrobe();
    }

    private void backPatch() { ui.patch("back", 38, ui.top + 26, 54, hot(A_BACK, 38, ui.top + 26, 28), 1); }

    private void tuning() {
        ui.box(0, 0, ui.wide, ui.tall, 0x1D2742, 0.35f);
        backPatch();
        float mid = ui.wide / 2, y = ui.tall * 0.36f;
        String[] n = {"sound", "music", "buzz"};
        boolean[] on = {save.sound, save.music, save.buzz};
        for (int i = 0; i < 3; i++) { float x = mid + (i - 1) * 104; ui.patch(n[i] + (on[i] ? 1 : 0), x, y, 88, hot(A_SOUND + i, x, y, 44), 1); }
        // How steep the rivals are to beat: the signs from the slopes.
        y += 150;
        ui.cord(mid - 104, y, mid + 104, y, 6, CREAM, 0.9f);
        for (int i = 0; i < 3; i++) {
            float x = mid + (i - 1) * 104;
            boolean me = save.level == i;
            float p = hot(A_LEVEL + i, x, y, 40);
            if (me) ui.bit("ring", x, y, 112, clock * 0.15f, GOLD, 1);
            ui.patch("level" + i, x, y, me ? 90 : 62, p, 1);
        }
    }

    private void wardrobe() {
        backPatch();
        float mid = ui.wide / 2, base = ui.tall - ui.bottom;
        ui.glow(mid, base - 60, 560, 330, 0x23304E, 0.55f);
        for (int k = 0; k < Gear.KINDS; k++) {
            float x = mid + (k - 2.5f) * 56, y = base - 34;
            float p = hot(A_KIND + k, x, y, 24);
            if (k == kind) ui.bit("ring", x, y, 61, 0, GOLD, 1);
            ui.patch(Gear.BADGE[k], x, y, k == kind ? 50 : 42, p, 1);
        }
        List<Gear> all = new ArrayList<Gear>();
        for (Gear g : Gear.ALL) if (g.kind == kind) all.add(g);
        int show = trying >= 0 ? trying : save.worn[kind], n = all.size();
        float step = Math.min(44, (ui.wide - 24) / n);
        for (int i = 0; i < n; i++) {
            Gear g = all.get(i);
            float x = mid + (i - (n - 1) / 2f) * step, y = base - 92;
            float p = hot(A_ITEM + g.id, x, y, step * 0.46f);
            if (g.id == show) ui.bit("ring", x, y, step * 0.98f, 0, CREAM, 1);
            if (save.owns(g.id)) {
                ui.bit("button", x + 1, y + 2.5f, step * 0.74f, 0, 0x1C2236, 0.55f);
                ui.bit("button", x, y + p, step * 0.74f, 0.2f * i, g.main, 1);
            } else {
                ui.bit("ring", x + 0.8f, y + 1.4f, step * 0.62f, 0, 0x1C2236, 0.7f);
                ui.bit("ring", x, y, step * 0.62f, 0, g.main, 1);
            }
        }
        Gear g = Gear.ALL[show];
        ui.label(mid, base - 141, 200, 34, CREAM, 1);
        ui.words(g.name, mid, base - 135, 18, INK, 1);
        if (g.kind == Gear.SKIS) for (int i = 0; i < 5; i++) ui.bit("bead", mid + (i - 2) * 15, base - 169, 11, 0, i < g.extra ? GOLD : 0x59668A, 1);
        if (!save.owns(show)) {
            // Where it can be won: that mountain's race.
            int r = show - 6, m = r / Journey.EACH;
            float y = ui.top + 28;
            ui.label(mid + 24, y, 190, 44, CREAM, 1);
            ui.words(Look.ALL[m].name, mid + 24, y + 1, 15, INK, 1);
            for (int i = 0; i < 6; i++) ui.bit("bead", mid + 24 + (i - 2.5f) * 14, y + 11, i == r % 6 ? 12 : 7, 0, i == r % 6 ? 0xE8402A : 0xB9B2A4, 1);
        }
    }

    private void wearOrShow(int id) {
        Gear g = Gear.ALL[id];
        if (save.owns(id)) {
            save.worn[g.kind] = id;
            trying = -1;
            dress();
            store();
            if (run != null) run.you().wax = wax();
            sound.play("turn", 0.7f, 1, 0);
        } else {
            dress();
            trying = id;
            Gear.wear(you, g);
        }
        if (trying < 0) dress();
    }

    // ---- The mountains ---------------------------------------------------------------------------------------------------------

    static final float POSTER = 0.5f;
    private final int[] posters = new int[Journey.MOUNTAINS];
    private float[][][] nodes;

    private final byte[][] opened = new byte[Journey.MOUNTAINS][];
    private final int[] openedW = new int[Journey.MOUNTAINS];
    private Thread opener;

    /** Opens the pictures of the neighbouring mountains ahead of time, so that turning to them does not stutter. */
    private void openAhead() {
        if (opener != null && opener.isAlive()) return;
        for (int d = -1; d <= 1; d += 2) {
            final int m = shown + d;
            if (m < 0 || m >= posters.length || posters[m] != 0) continue;
            if (opened[m] != null) { if (U.abs(slide) < 0.001f && finger < 0) poster(m); return; }
            opener = new Thread("maps") {
                @Override
                public void run() {
                    int[] s = new int[2];
                    byte[] b = Assets.source.picture("map" + m + ".webp", s);
                    openedW[m] = s[0];
                    opened[m] = b;
                }
            };
            opener.start();
            return;
        }
    }

    private int poster(int m) {
        if (posters[m] == 0) {
            int[] s = new int[2];
            byte[] b = opener != null && opener.isAlive() ? null : opened[m];
            if (b == null) b = Assets.source.picture("map" + m + ".webp", s);
            else { s[0] = openedW[m]; s[1] = b.length / 4 / s[0]; opened[m] = null; }
            posters[m] = gl.texture(s[0], s[1], 1, b, false, false);
        }
        if (nodes == null) {
            nodes = new float[Journey.MOUNTAINS][Journey.EACH][];
            String[] l = new String(Assets.source.read("maps.txt")).trim().split("\n");
            for (int i = 0; i < l.length; i++) {
                String[] q = l[i].split(" ");
                nodes[i / Journey.EACH][i % Journey.EACH] = new float[]{Float.parseFloat(q[0]), Float.parseFloat(q[1])};
            }
        }
        return posters[m];
    }

    private void pick() {
        int f = shown * Journey.EACH;
        race = f;
        for (int r = f; r < f + Journey.EACH; r++) if (save.open(r)) { race = r; if (save.best[r] != 1) break; }
    }

    private float nudge;
    private Figure doll;
    private Outfit dollWears;
    private int dollRace = -1;

    private void map(float dt) {
        if (open < 0.05f && race / Journey.EACH != shown) pick();
        gl.viewport(w, h);
        gl.clear(0.86f, 0.87f, 0.84f);
        float s = slide;
        openAhead();
        ui.picture(poster(shown), POSTER, s, 1);
        if (U.abs(s) > 0.002f) {
            int o = shown + (s > 0 ? -1 : 1);
            if (o >= 0 && o < Journey.MOUNTAINS) ui.picture(poster(o), POSTER, s - Math.signum(s), 1);
        }
        ui.dx = s * ui.wide;
        float mid = ui.wide / 2;
        boolean light = Look.ALL[shown].bright;
        ui.glow(mid, ui.top + 34, 420, 130, light ? CREAM : 0x23304E, light ? 0.7f : 0.42f);
        ui.words(Look.ALL[shown].name, mid + 10, ui.top + 42, 30, light ? INK : CREAM, 1);
        int f = shown * Journey.EACH, next = save.next();
        nudge = Math.max(0, nudge - dt * 0.9f);
        float[][] at = new float[Journey.EACH][];
        for (int i = 0; i < Journey.EACH; i++) at[i] = ui.place(POSTER, nodes[shown][i][0], nodes[shown][i][1]);
        for (int i = 0; i < Journey.EACH; i++) {
            int r = f + i;
            float x = at[i][0], y = at[i][1], size = r == race ? 54 : 42;
            boolean op = save.open(r);
            float p = U.abs(s) < 0.1f ? hot(A_NODE + r, x, y, 24) : 0;
            if (op) {
                boolean one = save.best[r] == 1;
                // Asked for one that is still closed, the open one hops: this first.
                if (r == next) y -= 16 * nudge * U.abs(U.sin(nudge * 9));
                ui.glow(x + 1, y + 4, size * 1.5f, size * 1.5f, 0x1A2030, 0.55f);
                ui.bit("button", x, y + p, size, 0.3f * i, one ? 0xFFC22E : save.best[r] > 0 ? 0xF0E6D2 : 0xE8503A, 1);
                if (r == race) ui.bit("ring", x, y, 74, clock * 0.25f, CREAM, 1);
            } else ui.bit("ring", x, y + p, 32, 0, INK, 0.75f);
        }
        ui.dx = 0;
        backPatch();
        // The chosen race: what kind it is, what it gives, and off you go.
        float base = ui.tall - ui.bottom, y = base - 62;
        ui.glow(mid, base - 30, 560, 280, 0x23304E, 0.55f);
        boolean op = save.open(race);
        ui.patch("kind" + Journey.kind(race), 52, y + 12, 78, 0, 1);
        if (save.best[race] > 0) ui.patch("place" + Math.min(6, save.best[race]), 82, y - 28, 40, 0, 1);
        ui.patch("next", ui.wide - 60, y + 4, op ? 100 : 76, hot(A_GO, ui.wide - 60, y + 4, 50), op ? 1 : 0.45f);
        Gear g = Gear.prize(race);
        ui.card(mid - 4, base - 74, 134, CREAM, 1);
        ui.words(g.name, mid - 4, base - 18, 14, INK, 1);
        if (save.owns(g.id)) ui.bit("button", mid + 48, base - 136, 24, 0, 0xFFC22E, 1);
        if (op) want(race);
        ui.flush();
        doll(g, dt, mid - 4, base - 87, 94);
    }

    /** You, wearing something, turning slowly, about tall units high round x, y. */
    private void doll(Gear g, float dt, float x, float y, float tall) {
        if (g.kind == Gear.THREAD) {
            // Thread is what the skis leave behind.
            for (int k = -1; k <= 1; k += 2) {
                float px = 0, py = 0;
                for (int i = 0; i <= 18; i++) {
                    float u = i / 18f, qx = x + tall * (0.26f * U.sin(u * 5.6f + 0.3f) * (0.5f + 0.5f * u) + k * (0.03f + 0.06f * u)), qy = y + tall * (u - 0.5f) * 0.86f;
                    if (i > 0) ui.cord(px, py, qx, qy, tall * (0.03f + 0.045f * u), g.main, 1);
                    px = qx;
                    py = qy;
                }
            }
            ui.flush();
            return;
        }
        if (doll == null || dollRace != g.id) {
            dollRace = g.id;
            dollWears = new Outfit();
            for (int k : save.worn) Gear.wear(dollWears, Gear.ALL[k]);
            Gear.wear(dollWears, g);
            doll = new Figure(dollWears);
        }
        if (dollSkier == null) { dollSkier = new Skier(); }
        dollSkier.y = 0;
        dollSkier.state = Skier.STAND;
        doll.step(dollSkier, run.course, dt);
        // A closer look at whatever the prize is.
        float look = g.kind == Gear.HAT ? 1.45f : g.kind == Gear.SKIS ? 0.75f : g.kind == Gear.TROUSERS ? 0.98f : 1.10f, width = g.kind == Gear.HAT ? 0.95f : g.kind == Gear.SKIS ? 2.2f : g.kind == Gear.TROUSERS ? 2.15f : 1.5f;
        float a = U.sin(clock * 0.6f) * 0.7f + 0.25f + (g.kind == Gear.SKIS ? 0.5f : g.kind == Gear.SCARF ? 2.6f : 0), d = 7;
        slip.gfx.Cam c = world.cam;
        c.eye[0] = U.sin(a) * d; c.eye[1] = look + (g.kind == Gear.SKIS ? 2.2f : 0.7f); c.eye[2] = U.cos(a) * d;
        c.dir[0] = -c.eye[0]; c.dir[1] = look - c.eye[1]; c.dir[2] = -c.eye[2];
        c.fov = (float) Math.toDegrees(2 * Math.atan(width / 2 / d));
        c.near = 1; c.far = 40;
        c.size = tall * ui.unit / h;
        c.atX = x / ui.wide * 2 - 1;
        c.atY = 1 - y / ui.tall * 2;
        world.look = Look.ALL[shown == 1 || shown == 5 ? 0 : shown];
        world.over(w, h);
        gl.band((int) (h - (y + tall * 0.52f) * ui.unit), (int) (tall * 1.04f * ui.unit));
        world.figure(doll);
        gl.band(0, 0);
        world.look = run.baked.look();
        c.size = 1;
        c.atX = c.atY = 0;
    }

    private Skier dollSkier;

    // ---- On the snow -----------------------------------------------------------------------------------------------------------------

    private final float[] at = new float[3];

    private void ride(float dt) {
        Run r = run;
        Skier me = r.you();
        // The finger is read against the skier's own place on the screen.
        world.cam.project(me.x, me.y + 0.8f, me.z, at);
        r.held = held >= 0;
        float sx = r.eye.swing > 0.9f ? U.clamp(at[0], 0.3f, 0.7f) * ui.wide : ui.wide / 2;
        r.aim = U.clamp((steerX - sx) / (Math.min(ui.wide, 420) * 0.46f), -1, 1);
        if (!r.going && !fromHome) r.eye.swing = 1;
        if (!paused) {
            if (r.going && !r.over) flick(dt);
            float run = lessons(r, me, dt);
            r.step(dt * run);
            dt *= run;
        }
        r.draw(world, w, h, paused ? 0 : dt, true);
        float mid = ui.wide / 2;
        if (!r.going) { invite(); }
        else if (!r.over) riding(r, me);
        else done(r, dt);
        if (r.going && !r.over && !paused) ui.patch("pause", 32, ui.top + 24, 44, hot(A_PAUSE, 32, ui.top + 24, 24), 0.92f);
        if (!r.going) backPatchHome();
        if (paused) {
            ui.box(0, 0, ui.wide, ui.tall, 0x1D2742, 0.45f);
            float y = ui.tall * 0.52f;
            ui.patch("next", mid, y, 128, hot(A_RESUME, mid, y, 62), 1);
            ui.patch("again", mid - 106, y + 14, 76, hot(A_AGAIN, mid - 106, y + 14, 38), 1);
            ui.patch("home", mid + 106, y + 14, 76, hot(A_HOME, mid + 106, y + 14, 38), 1);
        }
    }

    private void backPatchHome() { if (save.begun) ui.patch("back", 38, ui.top + 26, 54, hot(A_HOME, 38, ui.top + 26, 28), 1); }

    /** Waiting at the top: a loop of thread swings from side to side below the skier, asking for a finger. */
    private void invite() {
        loop(Math.max(0, open - 0.3f));
        if (!save.begun) logo(U.sat(open - 0.3f));
    }

    private void loop(float t) {
        float mid = ui.wide / 2, y = ui.tall * 0.84f, sx = mid + U.sin(t * 1.9f) * ui.wide * 0.27f, a = U.sat(t * 2);
        float px = 0, py = 0;
        for (int i = 0; i <= 14; i++) {
            float u = i / 14f, qx = mid + (sx - mid) * u * u, qy = U.mix(ui.tall * 0.70f, y, u);
            if (i > 0) ui.cord(px, py, qx, qy, 4.5f, thread(), a);
            px = qx;
            py = qy;
        }
        ui.glow(sx, y, 90, 90, 0x1A2030, 0.35f * a);
        ui.bit("ring", sx, y, 58 + 4 * U.sin(clock * 4), clock * 0.4f, CREAM, a);
        ui.bit("button", sx, y, 34, clock * 0.2f, thread(), a);
    }

    private int thread() {
        float[] c = you.thread;
        return (int) (c[0] * 255) << 16 | (int) (c[1] * 255) << 8 | (int) (c[2] * 255);
    }

    private int lastPlace;
    private float placePop;

    private void riding(Run r, Skier me) {
        if (held >= 0) {
            // A loop of thread round the finger, tied to the skis.
            ui.bit("ring", steerX, steerY, 62, clock, CREAM, 0.45f);
            // Chevrons above it for speed, below it for braking.
            float p = r.pace, u = p > 0 ? -1 : 1;
            for (int i = 0; i < 3; i++) {
                float al = U.sat((U.abs(p) - i * 0.30f) * 4);
                if (al <= 0) break;
                float cy = steerY + u * (44 + i * 13 + (p > 0 ? 3 * U.sin(clock * 14 - i) : 0));
                for (int s = -1; s <= 1; s += 2) ui.cord(steerX, cy, steerX + s * 15, cy - u * 9, 5.5f, p > 0 ? GOLD : CREAM, 0.95f * al);
            }
        } else if (r.idleFor > 2 && lesson == 0) loop(r.idleFor - 2);
        lesson(r);
        if (r.landedFor < 1.1f && lesson == 0) {
            float q = r.landedFor, a = 1 - U.step(0.75f, 1.1f, q), size = 34 * (1 + 0.35f * U.sin(U.sat(q / 0.25f) * U.PI)) * U.step(0, 0.10f, q);
            String say = r.landed == 1 ? "Nice" : r.landed == 2 ? "Double" : r.landed == 3 ? "Triple" : "Unreal";
            ui.glow(ui.wide / 2, ui.tall * 0.26f, 210, 84, 0x1A2030, 0.45f * a);
            ui.words(say, ui.wide / 2, ui.tall * 0.27f, size, GOLD, a);
        }
        if (r.alone()) return;
        int p = r.race.place(me);
        if (p != lastPlace) { lastPlace = p; placePop = 1; }
        placePop *= 0.93f;
        // The way down as a cord, with a bead for everyone on it.
        float x = ui.wide - 20, y0 = ui.top + 74, y1 = ui.tall * 0.50f;
        ui.glow(x, (y0 + y1) / 2, 64, (y1 - y0) * 1.35f, 0x1A2030, 0.35f);
        ui.cord(x, y0, x, y1, 5, CREAM, 0.9f);
        ui.bit("bead", x, y1 + 4, 13, 0, 0x2A3350, 1);
        for (int i = r.race.skiers.length - 1; i >= 0; i--) {
            Skier s = r.race.skiers[i];
            float[] c = r.figures[i].outfit.thread;
            int col = (int) (c[0] * 255) << 16 | (int) (c[1] * 255) << 8 | (int) (c[2] * 255);
            float y = U.mix(y0, y1, U.sat(s.z / r.course.length));
            ui.bit("bead", x + 0.8f, y + 1.4f, i == 0 ? 22 : 14, 0, 0x1C2236, 0.6f);
            if (i == 0) ui.bit("bead", x, y, 22, 0, CREAM, 1);
            ui.bit("bead", x, y, i == 0 ? 16 : 14, 0, col, 1);
        }
        ui.bit("bead", ui.wide - 32, ui.top + 33, 54, 0, 0x2A3350, 1);
        ui.words("" + p, ui.wide - 32, ui.top + 46, 38 + 12 * placePop, p == 1 ? GOLD : CREAM, 1);
    }

    /** The look back: your line sewn into the mountain, your rosette, and what you have won. */
    private void done(Run r, float dt) {
        float t = r.after, mid = ui.wide / 2;
        if (!kept && t > 0.1f) keep(r);
        if (!r.alone()) {
            float pop = U.step(0.25f, 0.6f, t), over = 1 + 0.35f * U.sin(U.sat((t - 0.25f) / 0.5f) * U.PI);
            float up = U.step(2, 4, t);
            if (pop > 0) ui.patch("place" + Math.min(6, r.place), mid, U.mix(ui.tall * 0.26f, ui.top + 62, up), U.mix(168, 116, up) * pop * over, 0, pop);
        }
        float in = U.step(3.6f, 4.4f, t);
        if (in <= 0) return;
        float base = ui.tall - ui.bottom, y = base - 62 + 160 * (1 - in);
        boolean free = r.id < 0;
        if (won != null) {
            // It comes up once the skier is out of the picture.
            float size = U.step(5.2f, 5.7f, t);
            size *= 1 + 0.10f * U.sin(size * U.PI);
            ui.glow(mid, base - 130, 560, 460, 0x23304E, 0.60f * in);
            ui.card(mid, base - 226, 176 * size, CREAM, 1);
            ui.words(won.name, mid, base - 226 + 75 * size, 18 * size, INK, 1);
        } else ui.glow(mid, base - 40, 560, 260, 0x23304E, 0.42f * in);
        boolean next = !free && r.id < Journey.RACES - 1 && save.open(r.id + 1);
        if (free) {
            ui.patch("again", mid - 58, y, 96, hot(A_AGAIN, mid - 58, y, 48), 1);
            ui.patch("home", mid + 58, y, 96, hot(A_HOME, mid + 58, y, 48), 1);
        } else if (next && r.place <= 3) {
            ui.patch("next", mid, y, 116, hot(A_NEXT, mid, y, 58), 1);
            ui.patch("again", mid - 106, y + 12, 76, hot(A_AGAIN, mid - 106, y + 12, 38), 1);
            ui.patch("home", mid + 106, y + 12, 76, hot(A_HOME, mid + 106, y + 12, 38), 1);
        } else {
            ui.patch("again", mid, y, 116, hot(A_AGAIN, mid, y, 58), 1);
            ui.patch("home", mid + 106, y + 12, 76, hot(A_HOME, mid + 106, y + 12, 38), 1);
        }
        float size = U.step(5.2f, 5.7f, t);
        if (won != null && size > 0.05f) { ui.flush(); doll(won, dt, mid, base - 226 - 14 * size, 126 * size); }
    }

    private void keep(Run r) {
        kept = true;
        if (r.id < 0) return;
        lost = r.place <= 3 ? 0 : lostAt == r.id ? lost + 1 : 1;
        lostAt = r.id;
        int b = save.best[r.id];
        boolean had = b == 1;
        if (b == 0 || r.place < b) save.best[r.id] = r.place;
        float t = r.you().finishTime;
        if (save.line[r.id] == null || t < save.time[r.id]) { save.line[r.id] = r.pack(); save.time[r.id] = t; }
        if (!had && r.place == 1) won = Gear.prize(r.id);
        store();
    }
}
