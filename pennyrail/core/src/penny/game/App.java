package penny.game;

import java.util.ArrayList;
import java.util.List;
import penny.audio.Sound;
import penny.gfx.Assets;
import penny.gfx.Gl;
import penny.gfx.M4;
import penny.gfx.Mesh;
import penny.gfx.Picture;
import penny.gfx.Stage;
import penny.gfx.Toys;
import penny.sim.Layout;
import penny.sim.Sim;

/** The whole game: the table with its layouts, playing one, the toy box, and touch. Drawing and rules run on one thread. */
public final class App {
    public static final int DOWN = 0, MOVE = 1, UP = 2, CANCEL = 3;
    public static final int TABLE = 0, PLAY = 1, BOX = 2;
    public static final int WORLDS = 8, PER = 8, SLOTS = 12;
    /** What stands on each of the twelve plates of a set: a layout, a prize, or the endless board. */
    private int[] slots() {
        int[] o = new int[SLOTS];
        int n = 0;
        for (int i = 0; i < PER; i++) o[n++] = i;
        for (int k = 0; k < 3; k++) if (prize(world, k) >= 0) o[n++] = -1 - k;
        o[n++] = -4;
        return java.util.Arrays.copyOf(o, n);
    }

    private static final float[][] ACCENT = {
        {.50f, .66f, .36f}, {.27f, .60f, .62f}, {.62f, .52f, .50f}, {.80f, .42f, .30f}, {.52f, .70f, .78f}, {.88f, .56f, .30f}, {.36f, .42f, .66f}, {.62f, .52f, .66f}};
    public final Sound sound;
    public volatile float leanX, leanY;
    private final Platform device;
    private final Assets assets;
    private Stage stage;
    private Toys toys;
    private final List<String> layouts = new ArrayList<String>(), endless = new ArrayList<String>();
    private final boolean[] done = new boolean[WORLDS * PER], clean = new boolean[WORLDS * PER];
    private final int[] best = new int[WORLDS];
    int engine, wagon, key;
    int screen = PLAY, world, index;
    Play play;
    private int w = 1080, h = 2340;
    private float u = 1, top, bottom, clock, near = 1, slide, nudge, kick;
    /** -1 leaving to the left, 0 at rest, then the next layout comes in. */
    private int sliding, nextWorld, nextIndex;
    private boolean landed;
    private float zoom = 1, panX, panY;
    private float boxNear;
    private int prizeKind = -1, prizeItem;
    private float prizeAge;
    private final List<int[]> prizes = new ArrayList<int[]>();
    /** All 64 were done, now or before. */
    private boolean ended;
    private boolean counted, stamped, record, fresh;
    private final M4 m = new M4();

    public App(Platform device, Assets assets) {
        this.device = device;
        this.assets = assets;
        sound = new Sound(assets);
        for (String t : assets.text("layouts.txt").trim().split("\n\n")) layouts.add(t);
        for (String t : assets.text("endless.txt").trim().split("\n\n")) endless.add(t);
        restore(device.load());
        ended = true;
        for (boolean b : done) ended &= b;
        screen = fresh ? PLAY : TABLE;
        near = fresh ? 1 : 0;
    }

    // ---- Progress ----------------------------------------------------------------------------------------------------

    private void restore(String s) {
        fresh = true;
        if (s != null) for (String l : s.split("\n")) {
            String[] t = l.trim().split(" ");
            try {
                if (t[0].equals("done")) for (int i = 0; i < done.length && i < t[1].length(); i++) {
                    done[i] = t[1].charAt(i) != '0';
                    clean[i] = t[1].charAt(i) == '2';
                    fresh &= !done[i];
                }
                else if (t[0].equals("best")) for (int i = 0; i < best.length && i + 1 < t.length; i++) best[i] = Integer.parseInt(t[i + 1]);
                else if (t[0].equals("toys")) {
                    engine = Math.max(0, Math.min(Toys.ENGINES - 1, Integer.parseInt(t[1])));
                    wagon = Math.max(0, Math.min(Toys.WAGONS - 1, Integer.parseInt(t[2])));
                    key = Math.max(0, Math.min(Toys.KEYS - 1, Integer.parseInt(t[3])));
                } else if (t[0].equals("sound")) sound.level = Integer.parseInt(t[1]);
                else if (t[0].equals("at")) {
                    world = Math.max(0, Math.min(WORLDS - 1, Integer.parseInt(t[1])));
                    index = Math.max(0, Math.min(PER, Integer.parseInt(t[2])));
                }
            } catch (RuntimeException e) {
                // A damaged line only loses what it held.
            }
        }
    }

    private void store() {
        StringBuilder b = new StringBuilder("done ");
        for (int i = 0; i < done.length; i++) b.append(clean[i] ? '2' : done[i] ? '1' : '0');
        b.append("\nbest");
        for (int i : best) b.append(' ').append(i);
        b.append("\ntoys ").append(engine).append(' ').append(wagon).append(' ').append(key);
        b.append("\nsound ").append(sound.level).append("\nat ").append(world).append(' ').append(index).append('\n');
        device.save(b.toString());
    }

    private int count(int wd, boolean[] of) {
        int n = 0;
        for (int i = 0; i < PER; i++) if (of[wd * PER + i]) n++;
        return n;
    }

    /** A set opens when five layouts of the one before are done; within a set two layouts may be left for later. */
    boolean open(int wd, int i) {
        if (wd > 0 && count(wd - 1, done) < 5) return false;
        if (i == PER) return count(wd, done) >= 4;
        return i <= count(wd, done) + 2 || done[wd * PER + i];
    }

    /** The item of a prize plate: kind 0 wagon, 1 engine, 2 key. */
    private static int prize(int wd, int kind) {
        return kind == 2 ? (wd == 0 ? -1 : wd) : wd == WORLDS - 1 ? -1 : wd + 1;
    }

    boolean owned(int kind, int item) {
        if (item == 0) return true;
        int wd = kind == 2 ? item : item - 1;
        return kind == 0 ? count(wd, done) >= 3 : kind == 1 ? count(wd, done) == PER : count(wd, clean) == PER;
    }

    // ---- Life --------------------------------------------------------------------------------------------------------

    /** The drawing surface is new, also after it was lost. */
    public void created(Gl g) {
        if (toys != null) {
            if (play != null) play.lost();
        }
        stage = new Stage(g, assets);
        toys = new Toys(assets.text("parts.txt"));
        stage.size(w, h);
        shownBoard = loading = -1;
        load(world);
        while (ink == null) Thread.yield();
        if (play == null) put(world, index);
        else show(world);
        if (sliding != 0 && !landed) load(nextWorld);
    }

    public void resized(int w, int h) {
        this.w = w;
        this.h = h;
        u = Math.min(w / 1080f, h / 2180f);
        if (stage != null) stage.size(w, h);
    }

    public void insets(float top, float bottom) {
        this.top = top;
        this.bottom = bottom;
    }

    public void background() {
        synchronized (queue) {
            queue.add(new float[] {CANCEL, -1, 0, 0});
        }
        store();
    }

    private volatile boolean goBack;

    public void back() {
        goBack = true;
    }

    private volatile Picture ink, press;
    private int shownBoard = -1;
    private volatile int loading = -1;

    /** Unpacks a printed board beside the game, so that nothing stutters. */
    private void load(final int wd) {
        if (wd == shownBoard || wd == loading) return;
        loading = wd;
        ink = null;
        Thread t = new Thread() {
            @Override
            public void run() {
                Picture a = Stage.solid(assets.picture("board" + wd + ".jpg"));
                Picture b = assets.picture("press" + wd + ".jpg");
                if (loading != wd) return;
                press = b;
                ink = a;
            }
        };
        t.start();
    }

    private boolean loaded(int wd) {
        return wd == shownBoard || wd == loading && ink != null;
    }

    private void show(int wd) {
        stage.board(ink, press);
        ink = null;
        press = null;
        shownBoard = wd;
        loading = -1;
    }

    private void put(int wd, int i) {
        if (wd != shownBoard) show(wd);
        world = wd;
        index = i;
        letGo();
        float turned = play == null ? 0 : play.keyTurn;
        if (play != null) play.free(stage.g);
        play = new Play(new Layout(i == PER ? endless.get(wd) : layouts.get(wd * PER + i)), toys, wd, wd * 31 + i, sound, device);
        play.keyTurn = turned;
        play.first = wd == 0 && i == 0;
        play.engine = engine;
        play.wagon = wagon;
        counted = stamped = false;
        record = false;
        starAway = 0;
        zoom = 1;
        panX = panY = 0;
        sound.bend = 1;
        sound.tune(wd);
    }

    /** Pushes the layout off the table and brings another. */
    private void go(int wd, int i) {
        if (sliding != 0) {
            // Remembered until the one on its way has arrived.
            wanted = wd * 100 + i;
            return;
        }
        sliding = wd * 100 + i < world * 100 + index ? 1 : -1;
        // The finger may have moved the board already: go on from there.
        float from = 0;
        if (pull * sliding > 0) for (float step = .5f; step > .0005f; step /= 2) if (ease(from + step) < Math.abs(pull)) from += step;
        pull = 0;
        nextWorld = wd;
        nextIndex = i;
        otherSet = wd != world;
        landed = false;
        slide = from;
        shrink = zoom > 1;
        load(wd);
        sound.play("slide", .3f, 0, 1);
    }

    // ---- For the robots that test the game ------------------------------------------------------------------------------

    public boolean showing(int layout) {
        return sliding == 0 && world * PER + index == layout && play.mode == Play.WAIT;
    }

    public boolean solved() {
        return play.mode == Play.HOME;
    }

    public int ticks() {
        return play.sim().tick;
    }

    public int mode() {
        return play.mode;
    }

    public boolean clean() {
        return play.clean;
    }

    public float zoom() {
        return zoom;
    }

    public int disc(int i) {
        return play.sim().state[i];
    }

    /** A disc that a train stands on, or -1. */
    public int busy() {
        for (int i = 0; i < play.lay.points.size(); i++) if (!play.lay.points.get(i).clockwork && !play.sim().free(i)) return i;
        return -1;
    }

    /** Whether it will turn when the train has passed. */
    public boolean due(int i) {
        return play.sim().waiting[play.lay.points.get(i).group];
    }

    public boolean prizing() {
        return prizeKind >= 0;
    }

    public float[] discAt(int i) {
        Layout.Point p = play.lay.points.get(i);
        return stage.screen(p.cx + .5f, .05f, p.cy + .5f);
    }

    public String where() {
        return "world " + (world + 1) + " layout " + (index + 1) + " screen " + screen + " mode " + play.mode + " prize " + prizeKind + ":" + prizeItem;
    }

    // ---- Every frame -------------------------------------------------------------------------------------------------

    private final List<float[]> queue = new ArrayList<float[]>();

    public void touch(int kind, int id, float x, float y) {
        synchronized (queue) {
            queue.add(new float[] {kind, id, x, y});
        }
    }

    public void frame(float dt) {
        dt = Math.min(dt, .1f);
        clock += dt;
        if (goBack) {
            goBack = false;
            leave();
        }
        List<float[]> all;
        synchronized (queue) {
            all = new ArrayList<float[]>(queue);
            queue.clear();
        }
        for (float[] t : all) handle((int) t[0], (int) t[1], t[2], t[3]);
        move(dt);
        draw(dt);
    }

    private void leave() {
        if (prizeKind >= 0) {
            // Not yet shown: it comes now; shown: on to the next.
            if (prizeAge <= 0) prizeAge = -.01f;
            else unwrap(0);
        }
        else if (screen == PLAY) {
            screen = TABLE;
            letGo();
            // The next layout is on its way already.
            if (sliding != 0) return;
            // After a win the key on the table leads on.
            int i = index;
            if (play.mode == Play.HOME) for (int k = PER - 1; k >= 0; k--) if (!done[world * PER + k]) i = k;
            // What was played is pushed off the table and comes back fresh.
            if (play.mode != Play.WAIT || play.sim().tick > 0) {
                play.pause();
                go(world, i);
            }
            shrink = zoom > 1;
        } else if (screen == BOX) screen = TABLE;
        else device.exit();
    }

    private void move(float dt) {
        near += ((screen == PLAY ? 1 : 0) - near) * Math.min(1, dt * 7);
        if (Math.abs(near - (screen == PLAY ? 1 : 0)) < .002f) near = screen == PLAY ? 1 : 0;
        boxNear += ((screen == BOX ? 1 : 0) - boxNear) * Math.min(1, dt * 10);
        nudge = Math.max(0, nudge - dt * 1.6f);
        kick = Math.max(0, kick - dt * 2.2f);
        if (dragId < 0) drag = 0;
        if (sliding == 0) pull += (drag - pull) * Math.min(1, dt * (dragId < 0 ? 14 : 45));
        soft = dt * 60;
        if (shrink) {
            zoom += (1 - zoom) * Math.min(1, dt * 12);
            if (zoom < 1.01f) {
                zoom = 1;
                shrink = false;
            }
            keepIn();
        }
        if (sliding != 0) {
            slide += dt / (wanted >= 0 ? .15f : .26f);
            if (!landed && slide >= 1) {
                if (loaded(nextWorld)) {
                    put(nextWorld, nextIndex);
                    landed = true;
                    slide = 1;
                    store();
                } else slide = 1;
            }
            if (landed && slide >= 2) {
                sliding = 0;
                slide = 0;
                int to = wanted;
                wanted = -1;
                boolean start = eager;
                eager = false;
                if (screen == TABLE && to >= 0 && to != world * 100 + index) {
                    go(to / 100, to % 100);
                    eager = start;
                } else if (screen == TABLE && start) begin();
            }
        }
        if (keyId >= 0 && screen == PLAY) {
            keyHeld += dt;
            // A tap must never cost anything: only a key that is held winds time back.
            if (keyHeld > .3f && play.mode != Play.BACK) play.rewind(true);
        }
        int was = play.mode;
        play.frame(dt);
        if (was != Play.CRASH && play.mode == Play.CRASH) {
            kick = 1;
            // Whoever has zoomed in elsewhere must see what happened.
            float[] at = stage.screen(play.sim().crashX, .2f, play.sim().crashZ);
            shrink = zoom > 1 && (at[0] < 60 * u || at[0] > w - 60 * u || at[1] < top + 130 * u || at[1] > h - bottom - 60 * u);
        }
        sound.bend = play.mode == Play.BACK ? .0f : play.mode == Play.CRASH ? .12f : 1;
        if (play.mode == Play.HOME && sliding == 0) won();
        // Every train that comes home counts at once, however the game is left.
        if (play.endless && play.home() > best[world]) {
            best[world] = play.home();
            record = true;
            store();
        }
        if (play.mode == Play.OVER && !counted) {
            counted = true;
            if (record) sound.play("won", .6f, 0, 1);
        }
        if (prizeKind >= 0) {
            if (prizeAge <= 0 && prizeAge + dt > 0) sound.play("prize", .7f, 0, 1);
            prizeAge += dt;
        }
    }

    private void won() {
        if (counted && !stamped && play.since > .5f) {
            stamped = true;
            sound.play("stamp", .7f, 0, 1);
        }
        if (!counted) {
            counted = true;
            int at = world * PER + index;
            boolean[] had = new boolean[3];
            for (int k = 0; k < 3; k++) had[k] = prize(world, k) < 0 || owned(k, prize(world, k));
            replay = done[at];
            done[at] = true;
            clean[at] |= play.clean;
            for (int k = 0; k < 3; k++) {
                int item = prize(world, k);
                if (had[k] || !owned(k, item)) continue;
                prizes.add(new int[] {k, item});
                // The new toy goes to use at once, unless an older one was picked on purpose.
                if (k == 0 && newest(k, wagon, item)) wagon = item;
                else if (k == 1 && newest(k, engine, item)) engine = item;
                else if (k == 2 && newest(k, key, item)) key = item;
            }
            boolean all = !ended;
            for (boolean b : done) all &= b;
            if (all) {
                ended = true;
                prizes.add(new int[] {3, 0});
            }
            unwrap(-1.4f);
            store();
        }
        if (counted && prizeKind < 0 && play.since > 2.5f && clock - unwrapped > .7f && screen == PLAY) next();
    }

    /** Whether nothing newer than the toy in use was owned before this one was won. */
    private boolean newest(int kind, int now, int won) {
        for (int i = now + 1; i < 8; i++) if (i != won && owned(kind, i)) return false;
        return true;
    }

    /** Shows the next prize that was won, if there is one. */
    private void unwrap(float age) {
        if (prizeKind >= 0) unwrapped = clock;
        prizeKind = -1;
        if (prizes.isEmpty()) return;
        int[] p = prizes.remove(0);
        prizeKind = p[0];
        prizeItem = p[1];
        prizeAge = age;
    }

    private void next() {
        if (replay) {
            // Back for the gold: the next one in this set without it, or the table when none is left.
            for (int k = 1; k < PER; k++) {
                int i = (index + k) % PER;
                if (!clean[world * PER + i] && open(world, i)) {
                    go(world, i);
                    return;
                }
            }
            screen = TABLE;
            go(world, index);
            return;
        }
        int i = index + 1, wd = world;
        while (i < PER && done[wd * PER + i]) i++;
        if (i >= PER) {
            i = 0;
            while (i < PER && done[wd * PER + i]) i++;
            // Left-over layouts wait on the table; the journey goes on.
            if (wd < WORLDS - 1) {
                wd++;
                i = 0;
                while (i < PER - 1 && done[wd * PER + i]) i++;
            } else if (i >= PER) {
                screen = TABLE;
                go(world, index);
                return;
            }
        }
        go(wd, i);
    }

    // ---- Touch -------------------------------------------------------------------------------------------------------

    private int keyId = -1, dragId = -1;
    private float glow = 1, calm = 1, squeeze, starSide = 1, starAway, keyHeld, dragX, dragY;
    private final float[][] fingers = new float[2][];
    private boolean pinching, shrink;
    private int trainId = -1;
    private float emptyAt = -9, pull, drag, soft = 1, keyAway, unwrapped = -9;
    /** What the player asked for while a layout was still on its way: world * 100 + layout, and to play it. */
    private int wanted = -1;
    private boolean eager, replay, otherSet;

    private float keyX() {
        return w / 2f;
    }

    private float keyY() {
        return h - bottom - 158 * u;
    }

    private static boolean in(float x, float y, float cx, float cy, float r) {
        return (x - cx) * (x - cx) + (y - cy) * (y - cy) < r * r;
    }

    private void handle(int kind, int id, float x, float y) {
        if (kind == CANCEL) {
            if (id < 0) play.pause();
            keyUp(false);
            dragId = -1;
            fingers[0] = fingers[1] = null;
            pinching = false;
            trainId = -1;
            return;
        }
        if (prizeKind >= 0) {
            if (kind == UP) lift(id);
            if (kind != DOWN) return;
            if (prizeAge <= 0) {
                // Whoever cannot wait sees the prize at once.
                prizeAge = -.01f;
                sound.play("flip", .3f, 0, 1.3f);
            } else if (prizeAge <= .35f) sound.play("flip", .15f, 0, 1.5f);
            else {
                unwrap(-.15f);
                sound.play("flip", .5f, 0, 1);
            }
            return;
        }
        if (screen == PLAY) playTouch(kind, id, x, y);
        else if (screen == TABLE) tableTouch(kind, id, x, y);
        else if (kind == DOWN) boxTouch(x, y);
    }

    private void keyUp(boolean act) {
        if (keyId < 0) return;
        keyId = -1;
        if (play.mode == Play.BACK) play.rewind(false);
        else if (act && play.mode == Play.WAIT && screen == PLAY) play.go();
        else if (act && screen == PLAY) {
            nudge = 1;
            sound.play("ratchet", .4f, 0, 1.2f);
        }
        keyHeld = 0;
    }

    /** A finger is gone, whatever it was doing. */
    private void lift(int id) {
        if (id == keyId) {
            keyId = -1;
            keyHeld = 0;
        }
        if (id == trainId) trainId = -1;
        if (id == dragId) dragId = -1;
        for (int i = 0; i < 2; i++) if (fingers[i] != null && fingers[i][0] == id) fingers[i] = null;
        if (fingers[0] == null && fingers[1] == null) pinching = false;
    }

    private void letGo() {
        keyId = trainId = dragId = -1;
        keyHeld = 0;
        fingers[0] = fingers[1] = null;
        pinching = shrink = false;
    }

    private void playTouch(int kind, int id, float x, float y) {
        if (kind == UP) {
            if (id == keyId) keyUp(true);
            if (id == trainId) {
                trainId = -1;
                if (play.mode == Play.WAIT) play.go();
            }
            for (float[] f : fingers) if (f != null && f[0] == id && f[5] == -1 && zoom > 1.02f && !pinching && Math.hypot(x - f[3], y - f[4]) < 40 * u) {
                // Two quick taps beside everything show the whole board again.
                if (clock - emptyAt < .4f) shrink = true;
                emptyAt = clock;
            }
            lift(id);
            return;
        }
        if (kind == MOVE) {
            pinch(id, x, y);
            return;
        }
        if (in(x, y, 84 * u, top + 74 * u, 90 * u)) {
            sound.play("flip", .5f, 0, .8f);
            leave();
            return;
        }
        if (sliding != 0) {
            sound.play("flip", .15f, 0, 1.5f);
            return;
        }
        if (play.mode == Play.HOME) {
            if (play.since > .7f) next();
            else sound.play("flip", .25f, 0, 1.3f);
            return;
        }
        if (play.mode == Play.OVER) {
            if (play.since > .6f) go(world, index);
            else sound.play("flip", .15f, 0, 1.5f);
            return;
        }
        if (in(x, y, keyX(), keyY(), 165 * u)) {
            keyId = id;
            keyHeld = 0;
            device.tick(.25f);
            return;
        }
        float[] me = new float[7];
        for (int i = 0; i < 2; i++) if (fingers[i] == null) {
            fingers[i] = me = new float[] {id, x, y, x, y, -2, 0};
            break;
        }
        // The disc nearest the finger, with room for a thumb around it.
        float cell = cellSize(), near = Math.max(cell * .8f, 62 * u);
        int hit = -1;
        for (int i = 0; i < play.lay.points.size(); i++) {
            Layout.Point p = play.lay.points.get(i);
            float[] s = stage.screen(p.cx + .5f, .05f, p.cy + .5f);
            float d = (float) Math.hypot(s[0] - x, s[1] - y);
            if (d < near) {
                near = d;
                hit = i;
            }
        }
        if (hit >= 0) {
            int was = play.sim().state[hit], group = play.lay.points.get(hit).group;
            boolean due = play.sim().waiting[group];
            play.tap(hit);
            // Only what has turned, or will, can be turned back.
            if (play.sim().state[hit] != was || play.sim().waiting[group] != due) me[5] = hit;
            return;
        }
        float[] g = ground(x, y);
        int t = play.trainAt(g[0], g[1], .55f);
        if (t >= 0) {
            play.toot(t);
            // The trains leave when the finger does, unless it was the first of two that zoom.
            trainId = id;
            return;
        }
        me[5] = -1;
        if (zoom > 1.02f) {
            sound.play("locked", .12f, 0, 1.5f);
            return;
        }
        if (play.mode == Play.WAIT) {
            nudge = 1;
            sound.play("locked", .3f, 0, 1.1f);
        } else sound.play("locked", .2f, 0, 1.4f);
    }

    private float cellSize() {
        float[] a = stage.screen(play.lay.w / 2f, 0, play.lay.h / 2f), b = stage.screen(play.lay.w / 2f + 1, 0, play.lay.h / 2f);
        return b[0] - a[0];
    }

    /** The place on the board under a finger. */
    private float[] ground(float x, float y) {
        float gx = play.lay.w / 2f, gz = play.lay.h / 2f;
        for (int k = 0; k < 8; k++) {
            float[] o = stage.screen(gx, .2f, gz), a = stage.screen(gx + .1f, .2f, gz), b = stage.screen(gx, .2f, gz + .1f);
            gx += (x - o[0]) / (a[0] - o[0]) * .1f;
            gz += (y - o[1]) / (b[1] - o[1]) * .1f;
        }
        return new float[] {gx, gz};
    }

    private void pinch(int id, float x, float y) {
        float[] a = fingers[0], b = fingers[1], me = a != null && a[0] == id ? a : b != null && b[0] == id ? b : null;
        if (me == null) return;
        float ox = me[1], oy = me[2];
        me[1] = x;
        me[2] = y;
        if (a == null || b == null) {
            // One finger moves what two have made large.
            if (zoom <= 1.02f || id == keyId || me[6] == 0 && Math.hypot(x - me[3], y - me[4]) < 40 * u) return;
            me[6] = 1;
            undo(me);
            trainId = -1;
            panX += (x - ox) / w * 2;
            panY -= (y - oy) / h * 2;
            keepIn();
            return;
        }
        float[] o = me == a ? b : a;
        // Two quick taps are not a pinch: a finger has to travel first.
        if (!pinching && Math.hypot(x - me[3], y - me[4]) + Math.hypot(o[1] - o[3], o[2] - o[4]) < 46 * u) return;
        if (!pinching) {
            // The first finger only came to zoom: what it did is undone.
            trainId = -1;
            undo(a);
            undo(b);
            a[6] = b[6] = 1;
        }
        pinching = true;
        shrink = false;
        float was = (float) Math.hypot(ox - o[1], oy - o[2]), is = (float) Math.hypot(x - o[1], y - o[2]);
        float z = Math.max(1, Math.min(2.6f, zoom * is / Math.max(20, was)));
        float cx = (x + o[1]) / 2 / w * 2 - 1, cy = 1 - (y + o[2]) / 2 / h * 2, px = (ox + o[1]) / 2 / w * 2 - 1, py = 1 - (oy + o[2]) / 2 / h * 2;
        panX = cx - (px - panX) * z / zoom;
        panY = cy - (py - panY) * z / zoom;
        zoom = z;
        keepIn();
    }

    /** A finger that moves the board did not mean to turn the disc it came down on. */
    private void undo(float[] finger) {
        if (finger[5] >= 0) play.tap((int) finger[5]);
        finger[5] = -2;
    }

    private void keepIn() {
        float lim = zoom - 1;
        panX = Math.max(-lim, Math.min(lim, panX));
        panY = Math.max(-lim, Math.min(lim, panY));
    }

    private float slotX(int i) {
        // The last row holds what there is to win and the endless board, in the middle.
        float left = i < PER ? 1.5f : (slots().length - PER - 1) / 2f;
        return w / 2f + ((i % 4) - left) * 226 * u;
    }

    private float slotY(int i) {
        return keyY() - (640 - (i / 4) * 170) * u;
    }

    private void tableTouch(int kind, int id, float x, float y) {
        if (kind == MOVE && id == dragId) drag = Math.max(-.5f, Math.min(.5f, (x - dragX) / w * .8f));
        if (kind == DOWN) {
            if (in(x, y, w / 2f, keyY(), 170 * u)) {
                begin();
                return;
            }
            if (in(x, y, w / 2f - 400 * u, keyY() + 20 * u, 110 * u)) {
                sound.level = (sound.level + 1) % 3;
                sound.play("bell", .5f, 0, 1.2f);
                store();
                return;
            }
            if (in(x, y, w / 2f + 400 * u, keyY() + 20 * u, 110 * u)) {
                screen = BOX;
                letGo();
                sound.play("flip", .6f, 0, .9f);
                return;
            }
            // The rest acts when the finger leaves: it may be the start of a swipe.
            device.tick(.15f);
            drag = 0;
            dragId = id;
            dragX = x;
            dragY = y;
        } else if (kind == UP && id == dragId) {
            dragId = -1;
            float d = x - dragX;
            if (Math.abs(d) > 70 * u) {
                turnTo(coming() + (d < 0 ? 1 : -1));
                return;
            }
            for (int i = 0; i < slots().length; i++) if (in(dragX, dragY, slotX(i), slotY(i), 88 * u)) {
                slot(i);
                return;
            }
            if (y > slotY(0) || y < 330 * u) nudge = Math.max(nudge, .5f);
            else if (dragX < 130 * u) turnTo(coming() - 1);
            else if (dragX > w - 130 * u) turnTo(coming() + 1);
            else begin();
        }
    }

    private void begin() {
        if (sliding != 0) {
            eager = true;
            sound.play("ratchet", .3f, 0, 1.2f);
            return;
        }
        if (!open(world, index)) {
            nudge = 1;
            sound.play("locked", .5f, 0, 1);
            return;
        }
        screen = PLAY;
        sound.play("key", .5f, 0, 1.1f);
    }

    /** The set on the table, or on its way there. */
    private int coming() {
        return sliding == 0 ? world : wanted >= 0 ? wanted / 100 : nextWorld;
    }

    private void turnTo(int wd) {
        if (wd < 0 || wd >= WORLDS) {
            nudge = .6f;
            sound.play("locked", .4f, 0, 1);
            return;
        }
        int i = 0;
        while (i < PER - 1 && done[wd * PER + i]) i++;
        go(wd, i);
    }

    private void slot(int i) {
        int s = slots()[i];
        if (s >= 0 || s == -4) {
            int k = s >= 0 ? s : PER;
            if (!open(coming(), k)) {
                nudge = 1;
                sound.play("locked", .5f, 0, 1);
            } else if (sliding == 0 && k == index) begin();
            else go(coming(), k);
        } else {
            int kind = -1 - s, item = prize(world, kind);
            if (owned(kind, item)) take(kind, item);
            else {
                nudge = Math.max(nudge, .3f);
                sound.play("locked", .4f, 0, 1.3f);
            }
        }
    }

    private float boxX(int i) {
        return w / 2f + ((i % 4) - 1.5f) * 240 * u;
    }

    private float boxY(int kind, int i) {
        float all = h - top - bottom - 260 * u, row = Math.min(all / 6.4f, 290 * u);
        return top + 230 * u + row * .5f + (all - row * 6.4f) / 2 + (kind * 2.2f + i / 4) * row;
    }

    /** Puts one of the won toys to use. */
    private void take(int kind, int item) {
        if (kind == 0) wagon = item;
        else if (kind == 1) engine = item;
        else key = item;
        sound.play(kind == 2 ? "key" : "couple", .6f, 0, 1);
        device.tick(.3f);
        store();
    }

    private void boxTouch(float x, float y) {
        if (in(x, y, 84 * u, top + 74 * u, 90 * u)) {
            screen = TABLE;
            sound.play("flip", .5f, 0, .8f);
            return;
        }
        for (int k = 0; k < 3; k++)
            for (int i = 0; i < 8; i++) if (in(x, y, boxX(i), boxY(k, i), 110 * u)) {
                if (!owned(k, i)) {
                    nudge = 1;
                    sound.play("locked", .5f, 0, 1);
                    return;
                }
                take(k, i);
                return;
            }
    }

    // ---- Drawing -----------------------------------------------------------------------------------------------------

    private static float ease(float t) {
        t = Math.max(0, Math.min(1, t));
        return t * t * (3 - 2 * t);
    }

    /** A step that covers the share k in a sixtieth of a second, for however long this frame took. */
    private static float ease(float k, float frames) {
        return 1 - (float) Math.pow(1 - k, frames);
    }

    private static float mix(float a, float b, float t) {
        return a + (b - a) * t;
    }

    private float pitch;

    /** Finds the place from which the tray just fills its part of the screen. */
    private void camera() {
        float n = ease(near);
        float l = mix(120 * u, 6 * u, n), r = w - l, t = mix(top + 375 * u, top + 128 * u, n), b = mix(slotY(0) - 120 * u, keyY() - 150 * u, n);
        pitch = mix(.86f, 1.16f, n);
        float e = penny.gfx.Board.EDGE + .1f, x0 = -e, x1 = play.lay.w + e, z0 = -e, z1 = play.lay.h + e, cx = play.lay.w / 2f, cz = play.lay.h / 2f;
        float d = 14, fov = .5f, dx = 0, dy = 0;
        float cy = (float) Math.sin(pitch), sy = (float) Math.cos(pitch);
        for (int k = 0; k < 9; k++) {
            stage.view.perspective(fov, w / (float) h, 1, 80).move(0, 0, -d).rx(pitch).move(-cx, 0, -cz);
            float lx = 9, hx = -9, ly = 9, hy = -9;
            for (int i = 0; i < 6; i++) {
                float[] o = new float[4];
                stage.view.project(i % 2 == 0 ? x0 : x1, i < 4 ? 0 : .95f, i < 2 || i > 3 ? z0 : z1, o);
                lx = Math.min(lx, o[0]);
                hx = Math.max(hx, o[0]);
                ly = Math.min(ly, o[1]);
                hy = Math.max(hy, o[1]);
            }
            dx = ((l + r) / w - 1) - (lx + hx) / 2;
            dy = (1 - (t + b) / h) - (ly + hy) / 2;
            d *= Math.max((hx - lx) / 2 * w / (r - l), (hy - ly) / 2 * h / (b - t));
        }
        float s = slide == 0 ? pull : landed ? -sliding * (1 - ease(slide - 1)) : sliding * ease(slide);
        if (kick > 0) {
            dx += (float) Math.sin(clock * 70) * .008f * kick * kick;
            dy += (float) Math.cos(clock * 83) * .005f * kick * kick;
        }
        float z = mix(1, zoom, n);
        float px = dx * z + panX * n, py = dy * z + panY * n;
        for (int c = 0; c < 4; c++) {
            float q = stage.view.m[c * 4 + 3];
            stage.view.m[c * 4] = stage.view.m[c * 4] * z + px * q;
            stage.view.m[c * 4 + 1] = stage.view.m[c * 4 + 1] * z + py * q;
        }
        play.shift = 0;
        if (s != 0) {
            play.shift = s * w * 1.2f / cellSize();
            stage.view.move(play.shift, 0, 0);
        }
        stage.eyeX = cx - play.shift;
        stage.eyeY = cy * d;
        stage.eyeZ = cz + sy * d;
        stage.light(cx, cz, (float) Math.hypot(play.lay.w, play.lay.h) / 2 + .9f);
    }

    private void draw(float dt) {
        stage.leanX = mix(stage.leanX, leanX * .5f, Math.min(1, dt * 8));
        stage.leanY = mix(stage.leanY, leanY * .5f, Math.min(1, dt * 8));
        camera();
        float dim = Math.max(ease(boxNear) * .93f, prizeKind >= 0 ? .62f * ease(prizeAge * 3) : 0);
        stage.fade[0] = .035f;
        stage.fade[1] = .022f;
        stage.fade[2] = .016f;
        stage.fade[3] = dim;
        play.engine = engine;
        play.wagon = wagon;
        play.draw(stage, toys, pitch);
        stage.world(true);
        float n = ease(near), b = ease(boxNear);
        if (n > .01f) hud(n);
        if (n < .99f && b < .99f) tableTop(1 - n, b);
        keyAway += ((prizeKind >= 0 && prizeAge > -.35f ? 1 : 0) - keyAway) * ease(.16f, soft);
        if (b < .99f && keyAway < .99f) bigKey(Math.max(b, keyAway));
        if (b > .01f) box(b);
        if (prizeKind >= 0) prizeShow();
        stage.over();
    }

    private void shadow(float x, float y, float r, float a) {
        stage.spot(toys.spot, m.id().move(x + r * .10f, -40 * u, y + r * .16f).scale(r * 1.35f, 1, r * 1.35f), .02f, .012f, .01f, a, 3, .55f, 0);
    }

    /** A round tin plate with something on it. */
    private void plate(float x, float y, float r, boolean gold, float[] tint, float tilt) {
        shadow(x, y, r, .6f);
        stage.part(gold ? toys.tokenDone : toys.token, m.id().move(x, 0, y).rx(tilt).scale(r, r, r), tint);
    }

    private void backArrow(float shift) {
        float x = 84 * u, y = top + 74 * u - shift;
        plate(x, y, 50 * u, false, null, 0);
        stage.part(toys.back, m.id().move(x - 5 * u, 16 * u, y).scale(56 * u, 56 * u, 56 * u), null);
    }

    /** The little signs, in the order of WORDS in art/extras.py. */
    private static final int WIND = 0, TAP = 1, MATCH = 2, APART = 3, LONG = 4, HOLD = 5, GOLD = 6, CHANGE = 7, NEW = 7, MANY = 14;
    private int word = -1;
    private float wordSide;

    /** What the sign beside the arrow says: only on the first layouts and with each new idea, until they are done. */
    private int say() {
        if (play.endless) return world == 0 && best[0] == 0 && play.mode == Play.WAIT ? MANY : -1;
        if (screen != PLAY || play.mode == Play.HOME || done[world * PER + index]) return -1;
        boolean begun = play.sim().tick > 0, wait = play.mode == Play.WAIT;
        if (world > 0) return index == 0 && world < WORLDS - 1 ? NEW + world : -1;
        // After a crash: the same way again would end the same.
        if (index > 0 && begun && wait) return play.turned ? WIND : CHANGE;
        if (index == 0) return wait ? WIND : play.unturned() ? TAP : MATCH;
        return index == 1 ? MATCH : index == 2 ? APART : index == 3 ? LONG : index == 4 ? begun ? HOLD : WIND : index == 5 ? GOLD : -1;
    }

    private void sign(float away) {
        int now = say();
        // It turns over to say something else.
        boolean right = now == word && word >= 0;
        wordSide = Math.max(0, Math.min(1, wordSide + (right ? .09f : -.12f) * soft));
        if (wordSide == 0) word = now;
        if (word < 0 || wordSide == 0) return;
        float x = w / 2f, y = top + 74 * u - away, k = 372 * u, s = ease(wordSide);
        stage.spot(toys.spot, m.id().move(x + 6 * u, -60 * u, y + 12 * u).scale(k * .9f, 1, 62 * u * s), .02f, .012f, .01f, .4f * s, 0, .6f, 0);
        stage.cut(toys.words[word], m.id().move(x, 0, y).scale(k, k, k * Math.max(.02f, s)), Stage.WORDS);
    }

    private void hud(float n) {
        float away = (1 - n) * 260 * u;
        backArrow(away);
        sign(away);
        if (play.endless) {
            if (wordSide == 0) number(play.home(), w / 2f, top + 72 * u - away, 46 * u);
            if (play.mode == Play.OVER) {
                float k = ease(play.since * 2.5f);
                number(play.home(), w / 2f, h * .42f, 105 * u * k + 1);
                stage.part(record ? toys.goldStar : toys.greyStar, m.id().move(w / 2f, -90 * u, h * .42f).ry(clock * .4f).scale(330 * u * k + 1, 200 * u * k + 1, 330 * u * k + 1), null);
            }
            return;
        }
        // The star stays gold as long as time was never wound back.
        float x = w - 84 * u, y = top + 76 * u - away;
        if (play.mode == Play.HOME && counted) {
            float a = Math.max(0, Math.min(1, (play.since - .5f) * 2.6f)), k = ease(a), over = (float) Math.sin(a * Math.PI) * .35f;
            x = mix(x, w / 2f, k);
            y = mix(y, h * .42f, k);
            float r = mix(48, 210, k) * (1 + over) * u;
            if (sliding != 0) r *= 1 - ease(slide * 1.4f) * .99f;
            // It makes way for a prize.
            if (prizeKind >= 0 && prizeAge > 0) starAway = Math.min(1, starAway + .09f * soft);
            r *= (1 - ease(starAway) * .999f) * n;
            shadow(x, y, r, .5f);
            stage.part(play.clean ? toys.goldStar : toys.greyStar, m.id().move(x, 200 * u, y).rx(.25f * (float) Math.sin(clock * 2)).ry(k * 6.283f + .06f * (float) Math.sin(clock * 3)).scale(r, r, r), null);
        } else {
            // It turns over when it loses its gold, and grows in with a new layout.
            starSide += ((play.clean ? 1 : -1) - starSide) * ease(.16f, soft);
            float r = 48 * u * (landed && sliding != 0 ? .01f + .99f * ease(slide - 1) : 1);
            shadow(x, y, r, .6f);
            stage.part(starSide > 0 ? toys.goldStar : toys.greyStar, m.id().move(x, 0, y).scale(r * Math.max(.05f, Math.abs(starSide)), r, r), null);
        }
    }

    private void number(int v, float x, float y, float r) {
        String s = Integer.toString(v);
        for (int i = 0; i < s.length(); i++) {
            float cx = x + (i - (s.length() - 1) / 2f) * r * 2.15f;
            shadow(cx, y, r, .6f);
            stage.part(toys.numbers[s.charAt(i) - '0'], m.id().move(cx, 220 * u, y).scale(r, r, r), null);
        }
    }

    private void bigKey(float gone) {
        float x = keyX(), y = keyY() + gone * 420 * u, r = 132 * u;
        boolean wait = screen == PLAY ? play.mode == Play.WAIT || play.mode == Play.OVER : true;
        boolean held = keyId >= 0;
        glow += ((wait ? 1 : 0) - glow) * ease(.12f, soft);
        // Eased, so that a touch does not make the light jump.
        calm += ((wait && !held ? 1 : 0) - calm) * ease(.2f, soft);
        squeeze += ((held ? 1 : 0) - squeeze) * ease(.45f, soft);
        float pulse = calm * (float) Math.max(0, Math.sin(clock * 3.2f));
        stage.spot(toys.spot, m.id().move(x, -300 * u, y).scale(230 * u, 1, 230 * u), .03f, .02f, .015f, .5f, 3, .1f, 0);
        if (glow > .01f) stage.spot(toys.spot, m.id().move(x, -290 * u, y).scale((215 + 26 * pulse) * u, 1, (215 + 26 * pulse) * u), 1, .80f, .36f, (.35f + .3f * pulse) * glow, 1, .82f, .13f);
        // Asking to be turned, it rocks a little; missed taps make it rock harder.
        float rock = calm * (.16f * (float) Math.sin(clock * 3.2f) + .35f * nudge * (float) Math.sin(clock * 26));
        float down = 1 + .05f * pulse - .08f * squeeze;
        m.id().move(x, 0, y).rx(.42f).ry(play.keyTurn + rock + .35f).scale(r * down, r * down, r * down);
        stage.part(toys.key(key), m, null, Stage.PARTS, .9f, 1, false);
    }

    private void tableTop(float n, float gone) {
        float up = (1 - n) * 520 * u + gone * 600 * u, k = 470 * u;
        float ty = top + 205 * u - up;
        stage.spot(toys.spot, m.id().move(w / 2f + 10 * u, -200 * u, ty + 26 * u).scale(k * 1.05f, 1, k * .42f), .02f, .012f, .01f, .55f, 0, .72f, 0);
        stage.cut(toys.sign, m.id().move(w / 2f, 0, ty).rx(.12f + .02f * (float) Math.sin(clock * .8f)).scale(k, k, k * 1.085f), Stage.TITLE);
        float dn = (1 - n) * 1000 * u + gone * 1200 * u;
        for (int i = 0; i < slots().length; i++) slotDraw(i, slotX(i), slotY(i) + dn);
        float y = keyY() + 20 * u + dn;
        // The bell: rings for all sounds, hangs small without music, goes dull for silence.
        plate(w / 2f - 400 * u, y, 82 * u, false, null, 0);
        float s = sound.level == 0 ? 92 : 66;
        m.id().move(w / 2f - 400 * u, 40 * u, y - 40 * u).rx(-1.15f).rz(sound.level == 0 ? .2f * (float) Math.sin(clock * 5) : 0).scale(s * u, s * u, s * u).move(0, -.95f, 0);
        stage.part(toys.bell, m, null, Stage.PARTS, sound.level == 2 ? 0 : .9f, 1, false);
        // Rings run out from it while the band plays.
        if (sound.level == 0 && !sound.otherMusic) for (int i = 0; i < 2; i++) {
            float q = (clock * .6f + i * .5f) % 1, big = (84 + 44 * q) * u;
            stage.spot(toys.spot, m.id().move(w / 2f - 400 * u, -20 * u, y).scale(big, 1, big), 1, .80f, .36f, .8f * (1 - q), 1, .88f, .08f);
        }
        if (sound.level == 2) dull(w / 2f - 400 * u, y, 84 * u, .62f);
        plate(w / 2f + 400 * u, y, 82 * u, false, null, 0);
        toy(1, engine, w / 2f + 400 * u, y + 8 * u, 150 * u, -.6f, Toys.TINT[0]);
        // Boards wait on either side.
        float mid = (top + 375 * u + slotY(0) - 120 * u) / 2;
        for (int d = -1; d <= 1; d += 2) {
            int wd = world + d;
            if (wd < 0 || wd >= WORLDS) continue;
            float x = w / 2f + d * (w / 2f - 62 * u) + d * (1 - n) * 200 * u + d * gone * 300 * u + d * 5 * u * (float) Math.sin(clock * 2.6f);
            plate(x, mid, 48 * u, open(wd, 0), ACCENT[wd], 0);
            stage.part(toys.back, m.id().move(x + d * 3 * u, 14 * u, mid).ry(d > 0 ? 3.14159f : 0).scale(52 * u, 52 * u, 52 * u), null);
        }
    }

    private void dull(float x, float y, float r, float a) {
        stage.spot(toys.spot, m.id().move(x, 300 * u, y).scale(r * 1.12f, 1, r * 1.12f), .035f, .025f, .02f, a, 3, .84f, 0);
    }

    /** One of the collected things, turned to look good. */
    private void toy(int kind, int item, float x, float y, float size, float turn, float[] tint) {
        m.id().move(x, 60 * u, y);
        if (kind == 2) {
            m.rx(.5f).ry(turn + .5f).scale(size * .36f, size * .36f, size * .36f);
            stage.part(toys.key(item), m, null, Stage.PARTS, .9f, 1, false);
            return;
        }
        m.rx(.62f).ry(-turn).scale(size, size, size).move(0, -.24f, 0);
        stage.part(kind == 0 ? toys.wagon(item) : toys.engine(item), m, tint);
        m.move(kind == 0 ? 0 : Toys.roofAt(item), kind == 0 ? Toys.wagonRoof(item) : Toys.roof(item), 0).scale(.124f, .124f, .124f);
        for (int i = 0; i < Toys.TINT.length; i++) if (tint == Toys.TINT[i]) stage.part(toys.emblem(i), m, tint);
    }

    private void slotDraw(int i, float x, float y) {
        int s = slots()[i];
        // The plates of another set shrink away and grow in, one after the other.
        float v = u * (sliding != 0 && otherSet ? .01f + .99f * ease(Math.abs(slide - 1) * 2 - (landed ? .06f * i : 0)) : 1), r = 72 * v;
        if (s >= 0) {
            int at = world * PER + s;
            boolean open = open(world, s), here = s == index;
            if (here) {
                r *= 1.1f + .03f * (float) Math.sin(clock * 3.2f);
                stage.spot(toys.spot, m.id().move(x, -30 * u, y).scale(r * 1.42f, 1, r * 1.42f), 1, .80f, .36f, .75f, 1, .79f, .1f);
            }
            plate(x, y, r, done[at], done[at] ? ACCENT[world] : null, 0);
            stage.part(toys.numbers[s + 1], m.id().move(x, 12 * u, y).scale(r * .56f, r * .56f, r * .56f), null);
            if (done[at]) stage.part(clean[at] ? toys.goldStar : toys.greyStar, m.id().move(x + r * .72f, 40 * u, y - r * .70f).scale(27 * v, 27 * v, 27 * v), null);
            if (!open) dull(x, y, r, .72f);
        } else if (s == -4) {
            boolean here = index == PER, open = open(world, PER);
            if (here) stage.spot(toys.spot, m.id().move(x, -30 * u, y).scale(r * 1.5f, 1, r * 1.5f), 1, .80f, .36f, .75f, 1, .79f, .1f);
            plate(x, y, r, best[world] > 0, best[world] > 0 ? ACCENT[world] : null, 0);
            // Trains without end: three little ones chase each other round.
            for (int k = 0; k < 2; k++)
                stage.spot(toys.spot, m.id().move(x, 9 * u, y).scale(r, 1, r), .10f, .07f, .05f, .9f, 1, k == 0 ? .50f : .72f, .045f);
            for (int k = 0; k < 6; k++) {
                float a = k * 1.047f - clock * .9f;
                boolean lead = k % 3 == 2;
                m.id().move(x + (float) Math.cos(a) * r * .6f, 14 * u, y + (float) Math.sin(a) * r * .6f).ry(-a - 1.571f).scale(r * .62f, r * .62f, r * .62f);
                stage.part(lead ? toys.engine(engine) : toys.wagon(wagon), m, Toys.TINT[k / 3]);
            }
            if (!open) dull(x, y, r, .72f);
            else if (best[world] > 0) number(best[world], x, y + r * 1.02f, 21 * v);
        } else {
            int kind = -1 - s, item = prize(world, kind);
            if (item < 0) return;
            boolean mine = owned(kind, item);
            plate(x, y, r, mine, mine ? new float[] {.95f, .80f, .42f} : null, 0);
            toy(kind, item, x, y + 6 * u, 132 * v, -.5f + .25f * (float) Math.sin(clock * .9f + i), Toys.TINT[kind == 0 ? 1 : 0]);
            // What it takes: a tile for every layout still missing.
            int need = kind == 0 ? 3 : PER, have = Math.min(need, kind == 2 ? count(world, clean) : count(world, done));
            for (int k = 0; k < need; k++) {
                float a = 1.5708f + (k - (need - 1) / 2f) * .29f;
                float px = x + (float) Math.cos(a) * r * 1.13f, py = y + (float) Math.sin(a) * r * 1.13f, q = (kind == 2 ? 13 : 9) * v;
                boolean on = need - 1 - k < have;
                if (kind == 2) stage.part(on ? toys.goldStar : toys.greyStar, m.id().move(px, 80 * u, py).scale(q, q, q), null);
                else stage.part(toys.dot, m.id().move(px, 80 * u, py).scale(q, q, q), null, Stage.PARTS, on ? .9f : 0, 1, false);
                if (!on) dull(px, py, q * 1.1f, .6f);
            }
        }
    }

    private void box(float b) {
        backArrow((1 - b) * 260 * u);
        float dn = (1 - b) * h;
        for (int k = 0; k < 3; k++)
            for (int i = 0; i < 8; i++) {
                float x = boxX(i), y = boxY(k, i) + dn;
                boolean mine = owned(k, i), on = i == (k == 0 ? wagon : k == 1 ? engine : key);
                float r = 98 * u;
                if (on) stage.spot(toys.spot, m.id().move(x, -30 * u, y).scale(r * 1.4f, 1, r * 1.4f), 1, .80f, .36f, .9f, 1, .79f, .1f);
                plate(x, y, r, on, on ? new float[] {.95f, .80f, .42f} : null, 0);
                toy(k, i, x, y + 8 * u, 190 * u, on ? clock * .8f : -.5f, Toys.TINT[(i + k) % 6]);
                if (!mine) dull(x, y, r, .66f);
            }
    }

    /** After the last layout: the whole collection drives round a great gold star. */
    private void finale(float a) {
        float x = w / 2f, y = h * .44f, k = ease(a * 1.6f), r = 400 * u * k + 1;
        stage.part(toys.burst, m.id().move(x, -420 * u, y).ry(clock * .2f).scale(r * 1.25f, r * .4f, r * 1.25f), null);
        plate(x, y, r, true, new float[] {.13f, .27f, .46f}, 0);
        stage.part(toys.goldStar, m.id().move(x, 90 * u, y).ry(.12f * (float) Math.sin(clock * 1.4f)).scale(r * .42f, r * .42f, r * .42f), null);
        for (int i = 0; i < 16; i++) {
            float q = i * .3927f - clock * .55f;
            m.id().move(x + (float) Math.cos(q) * r * .74f, 60 * u, y + (float) Math.sin(q) * r * .74f).ry(-q - 1.571f).scale(r * .40f, r * .40f, r * .40f);
            int item = i / 2, c = item % 6;
            boolean lead = i % 2 == 1;
            stage.part(lead ? toys.engine(item) : toys.wagon(item), m, Toys.TINT[c]);
            m.move(lead ? Toys.roofAt(item) : 0, lead ? Toys.roof(item) : Toys.wagonRoof(item), 0).scale(.124f, .124f, .124f);
            stage.part(toys.emblem(c), m, Toys.TINT[c]);
        }
    }

    private void prizeShow() {
        float a = Math.max(0, prizeAge), k = Math.min(1, a * 2.4f);
        if (prizeAge <= 0) return;
        if (prizeKind == 3) {
            finale(a);
            return;
        }
        float pop = k + .3f * (float) Math.sin(k * Math.PI), x = w / 2f, y = h * .44f, r = 300 * u * pop;
        stage.part(toys.burst, m.id().move(x, -420 * u, y).ry(clock * .25f).scale(r * 1.5f, r * .5f, r * 1.5f), null);
        plate(x, y, r, true, new float[] {.95f, .80f, .42f}, 0);
        toy(prizeKind, prizeItem, x, y + 20 * u, 620 * u * pop, clock * 1.1f, Toys.TINT[prizeKind == 0 ? 1 : 0]);
    }
}
