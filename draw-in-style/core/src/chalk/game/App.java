package chalk.game;

import chalk.audio.Sound;
import chalk.gfx.*;
import chalk.sim.*;
import java.util.*;

/** The whole game: start page, levels, results, story pages, lessons and what is remembered. */
public final class App implements Stage.Host {
    public static final int DOWN = 0, MOVE = 1, UP = 2, CANCEL = 3;
    public static final int TITLE = 0, OPENING = 1, PLAY = 2, PAUSE = 3, RESULT = 4, STORY = 5, MORE = 6, LESSONS = 7, CREDITS = 8, CHOICE = 9;
    private static final String[] LAND = {"Fossils", "Music", "Weather", "Stars", "Numbers", "The frame"}, FRIEND = {"The mammoth", "The piano", "The whale", "The scorpion", "The compasses"};
    /** Lessons: the level each one is played in, and what it is about. */
    private static final String[][] LESSON = {{"11", "Run and draw"}, {"12", "Rub parts off"}, {"13", "Chased"}, {"21", "Pink springs"}, {"31", "Blue rushes"}, {"41", "Yellow lures"}, {"42", "Join the dots"}, {"17", "Great ones"}};
    private static final int NEXT = 1, AGAIN = 2, HOME = 3, GO = 4, STOP = 5, OPEN_MORE = 6, SOUND = 7, MUSIC = 8, COACH = 9, OPEN_LESSONS = 10, BEGIN = 11, OPEN_CREDITS = 12, BACK = 13, LEFT = 14, RIGHT = 15, HIM = 16, FRAME = 17, MARK = 18, LEVEL = 100, TAUGHT = 200;

    public final Sound sound = new Sound();
    private final Platform os;
    private final List<Level> levels;
    private Gl gl; private Chalk ch; private Text text; private Stage stage; private Bones bones; private byte[] beasts;
    private int W = 1, H = 1; private float hw = 10, padL, padR;
    public int page = STORY; private float since, t; private boolean loaded, again;

    // what is remembered
    private int[] got; private boolean[] done, little; private final int[] chose = new int[5]; private boolean soundOn = true, musicOn = true, coach = true; private int ending; private boolean begun;

    private int at, land; private boolean lesson; private int fromMore = TITLE; private World world; private int newly; private float heat;
    private int[] book = {}; private int leaf; private int after = -1;
    private final Ink o = new Ink(9000); private final Kid girl = new Kid(), boy = new Kid();

    public App(Platform p) {
        os = p;
        try { levels = Level.read(new String(p.file("levels.txt"), "UTF-8")); } catch (java.io.UnsupportedEncodingException e) { throw new RuntimeException(e); }
        got = new int[levels.size()]; done = new boolean[levels.size()]; little = new boolean[levels.size()]; boy.brother = true; read(os.load()); sound.on(soundOn, musicOn);
        at = Math.min(first(), levels.size() - 1); land = levels.get(at).land; if (begun) page = TITLE; else book(INTRO, -1);
        Thread th = new Thread() { @Override public void run() { sound.load(os); } }; th.setPriority(Thread.MIN_PRIORITY); th.start();
    }
    /** The first level that has not been finished. */
    private int first() { for (int i = 0; i < done.length; i++) if (!done[i]) return i; return done.length; }
    private boolean open(int i) { return i <= first() && i < levels.size(); }
    private int find(String id) { for (int i = 0; i < levels.size(); i++) if (levels.get(i).id.equals(id)) return i; throw new IllegalArgumentException(id); }
    private int curls() { int n = 0; for (int g : got) n += Integer.bitCount(g); return n; }
    private int allCurls() { int n = 0; for (Level l : levels) n += l.greens(); return n; }
    private int friends() { int n = 0; for (int c : chose) if (c == 1) n++; return n; }

    // ---------------------------------------------------------------- the save
    private void read(String s) {
        if (s == null) return;
        for (String row : s.split("\n")) { String[] w = row.trim().split(" "); try {
            if (w[0].equals("level")) { int i = find(w[1]); done[i] = true; got[i] = Integer.parseInt(w[2]) & (1 << levels.get(i).greens()) - 1; little[i] = w.length > 3 && w[3].equals("1"); }
            else if (w[0].equals("chose")) chose[Integer.parseInt(w[1])] = Integer.parseInt(w[2]);
            else if (w[0].equals("sound")) soundOn = w[1].equals("1"); else if (w[0].equals("music")) musicOn = w[1].equals("1"); else if (w[0].equals("coach")) coach = w[1].equals("1");
            else if (w[0].equals("ending")) ending = Integer.parseInt(w[1]); else if (w[0].equals("begun")) begun = true;
        } catch (RuntimeException e) { /* A row this version does not know is left out. */ } }
    }
    private void save() {
        StringBuilder b = new StringBuilder("draw 1\n"); if (begun) b.append("begun\n"); for (int i = 0; i < done.length; i++) if (done[i]) b.append("level ").append(levels.get(i).id).append(' ').append(got[i]).append(little[i] ? " 1\n" : "\n");
        for (int i = 0; i < 5; i++) if (chose[i] > 0) b.append("chose ").append(i).append(' ').append(chose[i]).append('\n');
        b.append("sound ").append(soundOn ? 1 : 0).append("\nmusic ").append(musicOn ? 1 : 0).append("\ncoach ").append(coach ? 1 : 0).append("\nending ").append(ending).append('\n'); os.save(b.toString());
    }

    // ---------------------------------------------------------------- the device
    public synchronized void created(Gl g) { gl = g; ch = new Chalk(g); text = new Text(ch, os); if (beasts == null) { beasts = os.file("beasts.bin"); bones = new Bones(beasts); } stage = new Stage(ch, os, bones, beasts, text, this); again = true; }
    public synchronized void resized(int w, int h) { W = w; H = Math.max(1, h); hw = Stage.HH * W / H; if (stage != null) stage.size(W, H); again = true; }
    public void clock(double now) { }
    public void density(float d) { }
    public synchronized void insets(float l, float r) { padL = l; padR = r; }
    public void foreground() { sound.quiet(false); }
    public synchronized void background() { sound.quiet(true); if (page == PLAY) show(PAUSE); if (stage != null) stage.end(); }
    public synchronized void back() {
        switch (page) { case PLAY: show(PAUSE); break; case PAUSE: show(PLAY); break; case RESULT: home(); break; case MORE: show(TITLE); break; case LESSONS: case CREDITS: show(MORE); break; case STORY: turn(); break; case TITLE: os.exit(); break; default: }
    }
    @Override public void heard(int kind, float x, float strength) { sound.on(kind, strength, x); }
    @Override public void buzz(float s) { if (soundOn) os.tick(s); }

    // ---------------------------------------------------------------- going from page to page
    private void show(int p) { page = p; since = 0; held = 0; }
    private void home() { lesson = false; at = Math.min(first(), levels.size() - 1); land = levels.get(at).land; world = null; loaded = false; show(TITLE); }
    private void play(int i, boolean teach) { at = i; land = levels.get(i).land; lesson = teach; world = null; loaded = false; begun = true; show(OPENING); }
    private void book(int[] pages, int then) { book = pages; leaf = 0; after = then; girl.settle(); boy.settle(); show(STORY); }
    private void turn() { since = 0; girl.settle(); boy.settle(); if (++leaf < book.length) return; if (after == -1) { if (begun) show(MORE); else play(0, false); } else if (after == -2) { show(CHOICE); } else if (after == -3) home(); else play(after, false); }
    /** For checks: shows one page of the story. */
    public synchronized void tell(int page) { book(new int[]{page}, -3); }
    private float prize() { int n = 0; for (int c : chose) if (c == 2) n++; return Great.PRIZE * n; }
    private World fresh(int i) { return new World(levels.get(i), bones, prize()); }
    private void finished() {
        Level l = levels.get(at); int bits = 0, k = 0; for (World.Green g : world.greens) { if (g.got) bits |= 1 << k; k++; } newly = lesson ? 0 : bits & ~got[at]; if (!lesson) { got[at] |= bits; done[at] = true; if (l.par > 0 && world.used <= l.par) little[at] = true; if (l.boss) for (Foe f : world.foes) if (f instanceof Great) chose[l.land] = ((Great) f).choice; for (Foe f : world.foes) { } save(); }
        show(RESULT);
    }
    /** What comes after a level: the next one, or a page of the story first. */
    private void next() { if (lesson) { show(LESSONS); world = null; loaded = false; return; } int n = at + 1; Level l = levels.get(at); if (l.boss) book(new int[]{10 + l.land}, n); else if (l.id.equals("61")) book(new int[]{15}, n); else if (n >= levels.size()) show(CHOICE); else play(n, false); }
    private void press(int id) {
        sound.on(id == GO || id == NEXT ? 101 : 100, 1, 0);
        if (id >= TAUGHT) { play(find(LESSON[id - TAUGHT][0]), true); return; } if (id >= LEVEL) { play(id - LEVEL, false); return; }
        switch (id) {
            case NEXT: next(); break; case AGAIN: play(at, lesson); break; case HOME: if (lesson) { lesson = false; world = null; loaded = false; at = Math.min(first(), levels.size() - 1); show(LESSONS); } else home(); break; case STOP: show(PAUSE); break;
            case GO: if (page == PAUSE) show(PLAY); else play(Math.min(first(), levels.size() - 1), false); break;
            case MARK: world.girl.home(); show(PLAY); break;
            case OPEN_MORE: show(MORE); break; case OPEN_LESSONS: show(LESSONS); break; case OPEN_CREDITS: show(CREDITS); break; case BACK: show(page == MORE ? TITLE : MORE); break;
            case SOUND: soundOn = !soundOn; sound.on(soundOn, musicOn); save(); break; case MUSIC: musicOn = !musicOn; sound.on(soundOn, musicOn); save(); break; case COACH: coach = !coach; save(); break;
            case BEGIN: book(INTRO, -1); break; case LEFT: land = Math.max(0, land - 1); break; case RIGHT: land = Math.min(5, land + 1); break;
            case HIM: end(friends() >= 3 ? 3 : 1); break; case FRAME: end(2); break; default:
        }
    }
    private void end(int which) { ending = which; save(); book(which == 1 ? new int[]{20, 21, 22, 29} : which == 2 ? new int[]{23, 24, 29} : new int[]{20, 25, 26, 29}, -3); }

    // ---------------------------------------------------------------- fingers
    private final List<float[]> spots = new ArrayList<float[]>(); private int held; private int finger = -1;
    public synchronized void touch(int kind, int id, float x, float y, double time) {
        if (stage == null) return; float a = x / W * 2 * hw, b = (1 - y / H) * 9;
        if (page == PLAY && world != null) { if (kind == DOWN && a > 2 * hw - stage.inR - 1.5f && b > 7.5f) { stage.end(); press(STOP); return; } if (kind == DOWN) stage.down(id, x, y); else if (kind == MOVE) stage.move(id, x, y); else stage.up(id, x, y, kind == CANCEL); return; }
        if (kind == DOWN && finger < 0) { finger = id; held = spot(a, b); if (held == 0 && page == STORY && since > .5f) held = -1; }
        else if (kind == MOVE && id == finger) { if (held > 0 && spot(a, b) != held) held = 0; }
        else if ((kind == UP || kind == CANCEL) && id == finger) { finger = -1; int k = held; held = 0; if (kind == CANCEL) return; if (k == -1) turn(); else if (k > 0 && spot(a, b) == k) press(k); }
    }
    private int spot(float a, float b) { int best = 0; float near = 1e9f; for (float[] s : spots) { float dx = Math.max(0, Math.abs(a - s[1]) - s[3]), dy = Math.max(0, Math.abs(b - s[2]) - s[4]), d = dx * dx + dy * dy; if (d < .12f && d + .001f * ((a - s[1]) * (a - s[1]) + (b - s[2]) * (b - s[2])) < near) { near = d + .001f * ((a - s[1]) * (a - s[1]) + (b - s[2]) * (b - s[2])); best = (int) s[0]; } } return best; }

    // ---------------------------------------------------------------- every picture
    public synchronized void frame(float dt, double now) {
        if (stage == null) return; dt = Math.min(dt, .05f); t += dt; since += dt; stage.inL = padL / W * 2 * hw; stage.inR = padR / W * 2 * hw;
        if (page == PLAY && world != null) { stage.coach = coach || lesson; stage.step(dt); if (world.done && stage.leaving >= 1) finished(); }
        if ((page == TITLE || page == OPENING) && (world == null || again)) { if (world == null) world = fresh(at); for (int i = 0; i < 5; i++) stage.friends[i] = chose[i] == 1 && !(levels.get(at).boss && levels.get(at).land == i); stage.open(world); loaded = false; again = false; }
        else if (again && world != null) { stage.open(world); loaded = false; again = false; }
        boolean scene = world != null && page != STORY && page != MORE && page != LESSONS && page != CREDITS && page != CHOICE;
        if (scene) { if (!loaded) loaded = stage.ready(26000); if (loaded) stage.prepare(9000); }
        stage.resting = page == TITLE; if (page == TITLE && loaded) stage.rest(dt);
        if (page == OPENING && loaded && since > .9f) show(PLAY);
        gl.into(-1); gl.viewport(W, H); gl.clear(.05f, .055f, .06f);
        if (scene && loaded && page != OPENING) stage.draw(page == PLAY ? 1 : 0); else slate();
        view(); spots.clear();
        switch (page) { case TITLE: title(); break; case OPENING: opening(); break; case PAUSE: pause(); break; case RESULT: result(); break; case STORY: story(dt); break; case MORE: more(); break; case LESSONS: lessons(); break; case CREDITS: credits(); break; case CHOICE: choice(dt); break; default: }
        out(); music();
    }
    private void music() {
        Level l = levels.get(at); if (page == STORY || page == CHOICE) sound.scene(Sound.TALE, 0); else if (page == PLAY || page == PAUSE || page == RESULT || page == OPENING) sound.scene(l.boss ? Sound.GREAT : l.chase > 0 || l.strike > 0 ? Sound.CHASE : Sound.PLAY, l.land); else sound.scene(Sound.MENU, 0);
        float h = .35f; if (world != null && page == PLAY) { if (l.boss) h = .9f; else if (l.chase > 0) h = .8f; else for (Foe f : world.foes) if (!f.gone && Math.abs(f.x - world.girl.x) < 8) h = .8f; } heat += (h - heat) * .01f; sound.heat(heat);
    }

    // ---------------------------------------------------------------- drawing things every page needs
    private void view() { ch.ppu = H / 9f; ch.view(hw, 4.5f, hw, 4.5f); o.clear(); }
    private void out() { ch.ink(o, 0, 0, 1, 1); o.clear(); text.flush(); }
    private void slate() { ch.ppu = H / 9f; ch.view(hw, 4.5f, hw, 4.5f); ch.bare(); }
    private void shade(float a) { Art.box(o, -1, -1, 2 * hw + 1, 10, 0x0c0e10, a); }
    private void say(String s, float x, float y, float h, int rgb, float a, int align) { ch.ink(o, 0, 0, 1, 1); o.clear(); text.put(s, x, y, h, 0x0c0e10, a * .7f, align); text.flush(); text.put(s, x + .02f * h, y + .04f * h, h, rgb, a, align, .015f); text.flush(); }
    private float L() { return padL / W * 2 * hw; } private float R() { return 2 * hw - padR / W * 2 * hw; }
    /** A round of chalk to press, with a picture in it and its name below. */
    private void button(int id, float x, float y, float r, String name, int rgb) {
        boolean on = held == id; float k = r * (on ? .92f : 1); spots.add(new float[]{id, x, y, r, r}); o.colour(Art.BOARD, .88f).press(1, 1); o.dot(x, y, k * 1.02f, 1); o.colour(rgb, on ? .45f : .20f).press(.75f, .5f); o.dot(x, y, k * .9f, 2); o.colour(rgb, 1).press(.92f, .15f); Art.ring(o, x, y, k, .10f, .3f + id, 6.6f); Art.ring(o, x, y, k * .93f, .05f, 2 + id, 6.0f); o.colour(Art.WHITE, 1).press(.95f, .15f); icon(id, x, y, k * .52f);
        if (name != null) say(name, x, y - r - .62f, .56f, Art.WHITE, 1, 0);
    }
    private void icon(int id, float x, float y, float s) {
        float w = Math.max(.07f, s * .2f); switch (id) {
            case GO: case NEXT: { float[] p = {x - .55f * s, y - .85f * s, x + .95f * s, y, x - .55f * s, y + .85f * s}; o.fill(p, 3, 1); break; }
            case AGAIN: Art.ring(o, x, y, s * .8f, w, 1.0f, 5.0f); Art.arrow(o, x + .38f * s, y + .75f * s, s * .7f, .2f, w); break;
            case HOME: o.start(x - .9f * s, y - .05f * s, w, 1); o.to(x, y + .85f * s, w); o.to(x + .9f * s, y - .05f * s, w); o.start(x - .6f * s, y, w, 2); o.to(x - .6f * s, y - .8f * s, w); o.to(x + .6f * s, y - .8f * s, w); o.to(x + .6f * s, y, w); break;
            case MARK: o.line(x - .4f * s, y - .9f * s, x - .4f * s, y + .9f * s, w, 1); { float[] p = {x - .35f * s, y + .9f * s, x + .8f * s, y + .5f * s, x - .35f * s, y + .1f * s}; o.fill(p, 3, 1); } break;
            case BACK: case LEFT: Art.arrow(o, x, y, s * 1.3f, 3.14f, w * 1.2f); break; case RIGHT: Art.arrow(o, x, y, s * 1.3f, 0, w * 1.2f); break;
            case OPEN_MORE: for (int k = -1; k <= 1; k++) { o.line(x - .8f * s, y + k * .55f * s, x + .8f * s, y + k * .55f * s, w * .8f, k + 2); o.dot(x + (k == 0 ? .35f : -.35f) * s, y + k * .55f * s, w * 1.25f, k + 5); } break;
            case OPEN_LESSONS: Art.hand(o, x - .1f * s, y + .8f * s, s * 1.0f, 1); break;
            case BEGIN: o.start(x, y + .6f * s, w, 1); o.to(x, y - .6f * s, w); o.start(x, y + .6f * s, w, 2); o.to(x - .9f * s, y + .75f * s, w); o.to(x - .9f * s, y - .45f * s, w); o.to(x, y - .6f * s, w); o.to(x + .9f * s, y - .45f * s, w); o.to(x + .9f * s, y + .75f * s, w); o.to(x, y + .6f * s, w); break;
            case OPEN_CREDITS: Art.star(o, x, y, s * .9f, Art.WHITE, 1); break;
            default:
        }
    }
    private void curl(float x, float y, float s, boolean on) { if (on) Art.glow(o, x, y, .8f * s, Art.GREEN, .3f); Art.curl(o, x, y, s, on ? t : 0, on ? Art.GREEN : 0x5c6460, on ? 1 : .8f); }

    // ---------------------------------------------------------------- the start page
    private void title() {
        float x = L() + .7f; Art.box(o, 0, 5.05f, 2 * hw, 9, 0x0f1214, .55f); say("Chalk in Style", hw, 7.35f, 1.65f, Art.WHITE, 1, 0); float tw = text.wide("Chalk in Style", 1.65f); o.press(.88f, .18f); for (int m = 0; m < 2; m++) { o.colour(m == 0 ? Art.ORANGE : Kid.HAIR2[0], 1); for (int i = 0; i <= 90; i++) { float u = i / 90f, X = hw - tw / 2 + tw * u, Y = 7.12f + .10f * (float) Math.sin(u * 7 + t) + .06f * (float) Math.sin(i * .9f + m * 3.14f); if (i == 0) o.start(X, Y, .11f, m); else o.to(X, Y, .11f); } }
        // the way: the levels of one land, joined by a line
        List<Integer> here = new ArrayList<Integer>(); for (int i = 0; i < levels.size(); i++) if (levels.get(i).land == land) here.add(i); int n = here.size(), next = Math.min(first(), levels.size() - 1); float gap = Math.min(2.0f, (R() - L() - 5.2f) / 7), x0 = hw - gap * (n - 1) / 2f, y = 5.85f; o.colour(Art.WHITE, .5f).press(.8f, .2f); if (n > 1) o.line(x0, y, x0 + gap * (n - 1), y, .07f, 1);
        for (int k = 0; k < n; k++) { int i = here.get(k); float X = x0 + gap * k; boolean can = open(i), big = levels.get(i).boss; float r = big ? .72f : .52f; if (can) spots.add(new float[]{LEVEL + i, X, y, gap * .48f, .8f}); o.colour(Art.BOARD, 1).press(1, 1); o.dot(X, y, r * 1.08f, 1); if (done[i]) { o.colour(land(land), .55f).press(.8f, .4f); o.dot(X, y, r * .92f, 2); } boolean now = i == next && !done[i]; o.colour(now ? Art.YELLOW : can ? Art.WHITE : 0x6b726f, 1).press(.92f, .15f); Art.ring(o, X, y, r * (now ? 1.08f + .06f * (float) Math.sin(t * 5) : 1), now ? .12f : .08f); if (big) Stage.face(o, land, X, y, r * .62f, can ? 1 : .35f); else { out(); say(String.valueOf(k + 1), X, y - .30f, .72f, can ? Art.WHITE : 0x7d8582, 1, 0); } if (little[i]) { o.colour(Art.BOARD, 1).press(1, 1); o.dot(X + r * .8f, y + r * .75f, .28f, 1); Art.star(o, X + r * .8f, y + r * .75f, .24f, 0xffffff, 1); } int g = levels.get(i).greens(); if (can && g > 0) for (int c = 0; c < g; c++) curl(X + (c - 1) * .42f, y - .92f, .38f, (got[i] >> c & 1) != 0); }
        out(); for (int k = 0; k < 12; k++) text.put(LAND[land], hw + .10f * (float) Math.cos(k * .5236f), 4.15f + .10f * (float) Math.sin(k * .5236f), .72f, Art.BOARD, 1, 0, .03f); text.flush(); text.put(LAND[land], hw, 4.15f, .72f, land(land), 1, 0, .015f); text.flush(); if (land > 0) button(LEFT, L() + 1.15f, y, .62f, null, Art.WHITE); if (land < 5 && open(firstOf(land + 1))) button(RIGHT, R() - 1.15f, y, .62f, null, Art.WHITE);
        boolean all = first() >= levels.size(); float px = hw, py = 2.35f; Art.glow(o, px, py, 1.9f + .12f * (float) Math.sin(t * 4), Art.YELLOW, .25f); button(GO, px, py, 1.25f, null, Art.YELLOW); if (!all) say(begun && next > 0 ? "Go on" : "Play", px, .32f, .66f, Art.YELLOW, 1, 0);
        button(OPEN_MORE, R() - 1.15f, 1.75f, .68f, "More", Art.WHITE);
        // the brother comes back curl by curl
        boy.size = 1; boolean home = ending == 1 || ending == 3; boy.fade = home ? 0 : 1 - Math.min(1, curls() / (float) allCurls()); boy.pose = Kid.STAND; boy.mood = home || curls() > allCurls() / 2 ? Kid.GLAD : Kid.PLAIN; boy.face = -1; float bx = hw + (world.girl.x + 1.75f - stage.cx); boy.move(1 / 60f, 0); boy.draw(o, bx, world.girl.y - stage.cy + 4.5f); Art.box(o, bx + .75f, 1.95f, bx + 2.85f, 3.15f, 0x0f1214, .6f); curl(bx + 1.2f, 2.6f, .7f, true); say(curls() + "/" + allCurls(), bx + 1.55f, 2.35f, .6f, Art.GREEN, 1, -1);
    }
    private int firstOf(int l) { for (int i = 0; i < levels.size(); i++) if (levels.get(i).land == l) return i; return levels.size(); }
    private static int land(int l) { return l == 0 ? Art.ORANGE : l == 1 ? Art.PINK : l == 2 ? Art.BLUE : l == 3 ? Art.YELLOW : l == 4 ? 0xb59cf2 : Art.GREEN; }
    private void opening() { Level l = levels.get(at); float a = Math.min(1, since * 4); girl.size = 1.6f; girl.pose = Kid.RUN; girl.mood = Kid.PLAIN; girl.phase += .19f; girl.lean = .15f; girl.face = 1; girl.hair[0] = 8; girl.move(1 / 60f, -2); o.colour(Art.WHITE, .7f).press(.85f, .2f); float u = loaded ? 1 : Math.min(.9f, since * .5f); o.line(hw - 4, 2.9f, hw - 4 + 8 * u, 2.9f, .10f, 1); girl.draw(o, hw - 4 + 8 * u, 2.95f); say(l.name, hw, 6.6f, 1.15f, land(l.land), a, 0); }

    // ---------------------------------------------------------------- over the level
    private void pause() { shade(.62f); say(levels.get(at).name, hw, 7.3f, 1.05f, Art.WHITE, 1, 0); float g = 3.1f; button(GO, hw, 4.6f, 1.25f, "Go on", Art.YELLOW); button(MARK, hw - g, 4.6f, .95f, "Last flag", Art.WHITE); button(AGAIN, hw + g, 4.6f, .95f, "Again", Art.WHITE); button(HOME, hw + 2 * g, 4.6f, .95f, "Home", Art.WHITE); toggle(SOUND, hw - 2 * g, 5.3f, "Sound", soundOn); toggle(MUSIC, hw - 2 * g, 3.9f, "Music", musicOn); }
    /** What was won and where the rest is: the level as a line, with every green curl in its place. */
    private void result() {
        Level l = levels.get(at); shade(Math.min(.66f, since * 2)); int all = l.greens(); float a = Math.min(1, since * 3);
        if (lesson) say("You have got it", hw, 6.4f, 1.2f, Art.YELLOW, a, 0);
        else if (l.boss) { int c = chose[l.land]; Art.ring(o, hw, 6.6f, 1.3f, .08f); if (c == 1) { Stage.face(o, l.land, hw, 6.6f, .95f, 1); say(FRIEND[l.land] + " will come when you call", hw, 4.5f, .72f, Art.YELLOW, a, 0); } else { girl.size = .95f; girl.pose = Kid.CHEER; girl.mood = Kid.GLAD; girl.hair[0] = 14; girl.lean = 0; girl.move(1 / 60f, 0); girl.draw(o, hw, 5.6f); say("Longer hair, from now on", hw, 4.5f, .72f, Art.ORANGE, a, 0); } }
        else if (all > 0) {
            int mine = Integer.bitCount(got[at]); say(mine == all ? "All green curls!" : mine == 0 ? "No green curl yet" : mine + " of " + all + " green curls", hw, 6.9f, 1.05f, mine == all ? Art.GREEN : Art.WHITE, a, 0);
            float x0 = hw - 6, w = 12; o.colour(Art.WHITE, .8f).press(.85f, .2f); o.line(x0, 5.1f, x0 + w, 5.1f, .09f, 1); Art.ring(o, x0, 5.1f, .15f, .08f); o.line(x0 + w, 5.1f, x0 + w, 5.8f, .08f, 2); o.line(x0 + w, 5.8f, x0 + w + .5f, 5.6f, .08f, 3); int k = 0; for (World.Green g : world.greens) { boolean on = (got[at] >> k & 1) != 0; float pop = (newly >> k & 1) != 0 ? 1 + .5f * Math.max(0, 1 - Math.abs(since - .5f - k * .25f) * 4) : 1, X = x0 + w * Math.max(.04f, Math.min(.96f, g.x / l.len)), Y = 5.55f + Math.min(1.0f, g.y * .06f); o.colour(on ? Art.GREEN : 0x5c6460, .7f).press(.7f, .2f); o.line(X, 5.12f, X, Y - .3f, .04f, k); curl(X, Y, .85f * pop, on); k++; }
            if (l.par > 0) { boolean won = world.used <= l.par; float q = 3.95f; Art.star(o, hw - 4.6f, q + .22f, .34f * (won ? 1.1f + .1f * (float) Math.sin(t * 5) : 1), won ? Art.YELLOW : 0x5c6460, 1); say("Little chalk", hw - 4.1f, q, .56f, won ? Art.YELLOW : 0xb8c0bc, a, -1); float most = Math.max(l.par * 1.6f, world.used), bx = hw - .7f, bw = 4.2f, mark = bx + bw * l.par / most; o.colour(0x5c6460, .8f).press(.8f, .2f); o.line(bx, q + .2f, bx + bw, q + .2f, .06f, 1); braid(bx, q + .2f, bx + Math.max(.2f, bw * world.used / most * Math.min(1, since * 1.2f)), q + .2f, 0, 1); o.colour(won ? Art.YELLOW : Art.RED, 1).press(.95f, .2f); o.line(mark, q - .1f, mark, q + .55f, .09f, 2); say(won ? "Yes!" : "too long", bx + bw + .25f, q, .5f, won ? Art.YELLOW : 0xb8c0bc, a, -1); }
        } else say("The frame is big enough", hw, 7.5f, 1.0f, Art.GREEN, a, 0);
        button(NEXT, hw, 2.7f, 1.2f, lesson ? "Lessons" : "Next", Art.YELLOW); button(AGAIN, hw - 3.4f, 2.7f, .9f, l.boss ? "Choose again" : "Again", Art.WHITE); if (!lesson) button(HOME, hw + 3.4f, 2.7f, .9f, "Home", Art.WHITE);
    }

    // ---------------------------------------------------------------- pages behind "More"
    private void toggle(int id, float x, float y, String name, boolean on) { spots.add(new float[]{id, x, y, 1.6f, .6f}); o.colour(Art.WHITE, 1).press(.9f, .15f); float X = x - 1.15f; o.start(X - .32f, y - .32f, .08f, id); o.to(X + .32f, y - .32f, .08f); o.to(X + .32f, y + .32f, .08f); o.to(X - .32f, y + .32f, .08f); o.to(X - .32f, y - .32f, .08f); if (on) { o.colour(Art.GREEN, 1); o.start(X - .22f, y + .02f, .14f, 1); o.to(X - .04f, y - .2f, .14f); o.to(X + .42f, y + .48f, .10f); } say(name, x - .6f, y - .26f, .66f, on ? Art.WHITE : 0x8c9491, 1, -1); }
    private void more() { say("More", hw, 7.4f, 1.1f, Art.WHITE, 1, 0); toggle(SOUND, hw - 4.2f, 5.9f, "Sound", soundOn); toggle(MUSIC, hw + .2f, 5.9f, "Music", musicOn); toggle(COACH, hw + 4.6f, 5.9f, "Coach", coach); button(OPEN_LESSONS, hw - 4, 3.2f, 1.1f, "Lessons", Art.YELLOW); button(BEGIN, hw, 3.2f, 1.1f, "How it began", Art.PINK); button(OPEN_CREDITS, hw + 4, 3.2f, 1.1f, "Thanks", Art.BLUE); button(BACK, L() + 1.2f, 7.8f, .68f, null, Art.WHITE); }
    private void lessons() {
        say("Lessons", hw, 7.55f, 1.0f, Art.WHITE, 1, 0); button(BACK, L() + 1.2f, 7.8f, .68f, null, Art.WHITE); float g = Math.min(4.4f, (R() - L() - 1) / 4);
        for (int i = 0; i < LESSON.length; i++) { int l = find(LESSON[i][0]); boolean can = open(l); float x = hw + (i % 4 - 1.5f) * g, y = i < 4 ? 5.45f : 2.25f; int c = can ? land(levels.get(l).land) : 0x5c6460; if (can) spots.add(new float[]{TAUGHT + i, x, y, 1.3f, 1.2f}); o.colour(Art.BOARD, .8f).press(1, 1); o.dot(x, y, 1.05f, 1); o.colour(c, .2f).press(.75f, .5f); o.dot(x, y, .95f, 2); o.colour(c, 1).press(.9f, .15f); Art.ring(o, x, y, 1.05f, .09f); taught(i, x, y, can ? 1 : .4f); say(LESSON[i][1], x, y - 1.68f, .52f, can ? Art.WHITE : 0x7d8582, 1, 0); }
    }
    private void taught(int i, float x, float y, float a) {
        switch (i) { case 0: braid(x - .7f, y - .3f, x + .6f, y + .3f, 0, a); Art.hand(o, x + .55f, y + .3f, .45f, a); break; case 1: o.colour(Art.WHITE, a).press(.9f, .2f); o.line(x - .6f, y + .1f, x + .3f, y + .1f, .3f, 1); o.line(x - .5f, y, x - .5f, y - .5f, .1f, 2); o.colour(Art.WHITE, .4f * a); o.line(x + .2f, y, x + .2f, y - .5f, .1f, 3); Art.cloth(o, x + .25f + .1f * (float) Math.sin(t * 8), y - .3f, .42f, a, 0); break; case 2: Art.eraser(o, x + .1f, y, .62f, 3.14f); break; case 3: braid(x - .6f, y - .4f, x + .6f, y - .4f, 1, a); o.colour(Art.WHITE, a); Art.arrow(o, x, y + .3f, .6f, 1.57f, .1f); break; case 4: braid(x - .7f, y - .4f, x + .3f, y + .15f, 2, a); o.colour(Art.WHITE, a); Art.arrow(o, x + .55f, y + .3f, .5f, .5f, .1f); break; case 5: Art.glow(o, x, y, .8f, Art.YELLOW, .4f * a); braid(x - .4f, y + .1f, x + .4f, y + .1f, 3, a); break; case 6: o.colour(Art.YELLOW, a).press(1, .3f); for (int k = 0; k < 6; k++) o.dot(x - .6f + k * .24f, y + (k % 2 == 0 ? -.3f : .3f), .08f, k); break; default: Stage.face(o, 0, x, y, .75f, a); }
    }
    /** A line of hair from here to there. */
    private void braid(float x0, float y0, float x1, float y1, int col, float a) { o.press(.88f, .18f); float l = (float) Math.hypot(x1 - x0, y1 - y0), nx = -(y1 - y0) / l, ny = (x1 - x0) / l; int n = Math.max(4, (int) (l * 9)); for (int m = 0; m < 2; m++) { o.colour(m == 0 ? Kid.HAIR[col] : Kid.HAIR2[col], a); for (int i = 0; i <= n; i++) { float u = i / (float) n, q = .055f * (float) Math.sin(u * l * 6.2f + m * 3.14f), X = x0 + (x1 - x0) * u + nx * q, Y = y0 + (y1 - y0) * u + ny * q; if (i == 0) o.start(X, Y, .11f, m); else o.to(X, Y, .11f); } } }
    private void credits() { say("Thanks", hw, 7.5f, 1.0f, Art.WHITE, 1, 0); button(BACK, L() + 1.2f, 7.8f, .68f, null, Art.WHITE); String[] s = {"Sounds from earshot by Leon Lin, MIT licence,", "made from recordings in the public domain.", "Lettering: Londrina Solid by Marcelo Magalhaes,", "SIL Open Font License.", "Drawings, creatures, story and tunes", "were made for this game."}; for (int i = 0; i < s.length; i++) say(s[i], hw, 6.0f - i * .85f, .62f, i == 4 || i == 5 ? Art.YELLOW : Art.WHITE, 1, 0); }

    // ---------------------------------------------------------------- the story, in pictures that move
    private static final int[] INTRO = {0, 1, 2, 3, 4};
    private static String words(int s) {
        switch (s) { case 0: return "A sister and a brother, in chalk"; case 1: return "The eraser takes him"; case 2: return "One green curl is left"; case 3: return "There! Nobody wipes that"; case 4: return "Get there. Draw your way"; case 10: return "Once, a child drew her"; case 11: return "And then a brother, in green"; case 12: return "The green chalk was used up"; case 13: return "The eraser belongs to a tired hand"; case 14: return "It never wipes inside the frame"; case 15: return "Too small. They all want in"; case 20: return "The green curl becomes a brother"; case 21: return "The frame has a gap. She fills it"; case 22: return "In the morning: new hair!"; case 23: return "The frame is closed. Everyone is safe"; case 24: return "In the morning: new green chalk!"; case 25: return "Her friends hold the gap"; case 26: return "In the morning, all of them are there"; case 29: return "The end"; default: return ""; }
    }
    /** What else is on a school board, very faint. */
    private void lesson() { out(); String[] s = {"abc", "7 + 5 = 12", "A a", "3 x 3", "H2O", "do re mi"}; float[] at = {1.6f, 7.6f, 1.1f, 14.2f, 7.9f, .8f, .8f, 5.2f, 1.2f, 16.6f, 5.6f, .8f, 3.9f, 6.2f, .7f, 15.2f, 3.6f, .7f}; for (int i = 0; i < s.length; i++) text.put(s[i], at[i * 3] / 20 * 2 * hw, at[i * 3 + 1], at[i * 3 + 2], 0x9fb0b4, .16f, -1, .03f); text.flush(); }
    private float ground = 2.3f;
    private void put(Kid k, float x, float size, int pose, int mood, float face, float dt) { k.size = size; k.pose = pose; k.mood = mood; k.face = face; k.solid = 1; if (pose == Kid.RUN) k.phase += dt * 11; k.lean = pose == Kid.RUN ? .12f : 0; k.look = .7f; k.move(dt, pose == Kid.RUN ? -face * 2 : 0); k.draw(o, x, ground); }
    private void floor() { o.colour(Art.WHITE, .85f).press(.85f, .25f); for (int k = 0; k < 3; k++) o.line(1 + k * .3f, ground - .06f - k * .05f, 2 * hw - 1 - k * .4f, ground - .06f - k * .05f, .06f, k); }
    private void frame(float x, float y, float w, float h, float gap) { o.press(.9f, .2f); for (int m = 0; m < 2; m++) { o.colour(m == 0 ? Art.YELLOW : Art.WHITE, 1); float d = m * .12f; o.start(x + d, y + d, .11f, m); o.to(x + d, y + h - d, .11f); o.to(x + w - d, y + h - d, .11f); o.to(x + w - d, y + d, .11f); if (gap > 0) { o.to(x + w * (.5f + gap / 2), y + d, .11f); o.start(x + w * (.5f - gap / 2), y + d, .11f, m + 3); } o.to(x + d, y + d, .11f); } }
    /** The sun and the house a child once drew into the frame. */
    private void inside(float x, float y, float s) { o.colour(Art.YELLOW, 1).press(.9f, .3f); o.dot(x + .8f * s, y + 1.2f * s, .28f * s, 1); for (int k = 0; k < 9; k++) { float a = k * .7f + t * .3f; o.line(x + .8f * s + .38f * s * (float) Math.cos(a), y + 1.2f * s + .38f * s * (float) Math.sin(a), x + .8f * s + .55f * s * (float) Math.cos(a), y + 1.2f * s + .55f * s * (float) Math.sin(a), .05f * s, k); } o.colour(Art.ORANGE, 1); o.start(x - .9f * s, y, .08f * s, 1); o.to(x - .9f * s, y + .8f * s, .08f * s); o.to(x - .4f * s, y + 1.25f * s, .08f * s); o.to(x + .1f * s, y + .8f * s, .08f * s); o.to(x + .1f * s, y, .08f * s); o.to(x - .9f * s, y, .08f * s); }
    private void dust(float x, float y, float s, float u) { for (int k = 0; k < 40; k++) { float a = Art.r(k) * 6.28f, q = s * (.2f + Art.r(k + 50)) * (.4f + u); o.colour(k % 3 == 0 ? 0x9cf0bc : Art.GREEN, Math.max(0, 1 - u * .6f)).press(.9f, .4f); o.dot(x + q * (float) Math.cos(a + u), y + q * (float) Math.sin(a + u) + u * .6f, .04f + .05f * Art.r(k + 9), k); } }
    /** A child's hand with a stick of chalk, at work where x, y is. */
    private void hand(float x, float y, float s, int rgb, float left) { Art.stub(o, x, y, s * .8f, 1.05f, rgb, left, 1); Art.hand(o, x + s * .34f, y + s * .52f, s, 1); }
    private void crowd(float x, float y, float s, boolean only) { int k = 0, n = 0; for (int i = 0; i < 5; i++) if (!only || chose[i] == 1) n++; float step = Math.min(s * 2.1f, (hw + 5.4f - x) / Math.max(1, n - 1)); for (int i = 0; i < 5; i++) { if (only && chose[i] != 1) continue; Stage.face(o, i, x + k * step, y + .12f * (float) Math.abs(Math.sin(t * 4 + i)), Math.min(s * .8f, step * .5f), 1); k++; } }
    private void story(float dt) {
        int s = leaf < book.length ? book[leaf] : 0; float u = since, m = hw, e; ground = 2.3f; girl.hair[0] = 8; for (int c = 1; c < 4; c++) girl.hair[c] = 0; girl.curl = s != 0 && s != 1 && s != 10 && s != 11 && s != 12 && s != 20 && s != 21 && s != 22 && s != 23 && s != 24 && s != 25 && s != 26 && s != 29; boy.fade = 0; float z = 1.7f; if (s != 13 && s != 14 && s < 20) lesson();
        switch (s) {
            case 0: floor(); put(boy, m + .95f, z, Kid.STAND, Kid.GLAD, -1, dt); put(girl, m - .95f, z, Kid.STAND, Kid.GLAD, 1, dt); o.colour(Art.PINK, .9f).press(.9f, .3f); { float b = .5f + .06f * (float) Math.sin(t * 5); o.start(m, 6.3f, .12f, 1); for (int i = 0; i <= 24; i++) { float a = i * .2618f, X = (float) (16 * Math.pow(Math.sin(a), 3)) / 17, Y = (float) (13 * Math.cos(a) - 5 * Math.cos(2 * a) - 2 * Math.cos(3 * a) - Math.cos(4 * a)) / 17; if (i == 0) o.start(m + X * b, 6.6f + Y * b, .11f, 1); else o.to(m + X * b, 6.6f + Y * b, .11f); } } break;
            case 1: { floor(); float X = m + 8 - Math.min(u * 4.2f, 6.6f) + (u > 1.6f ? .5f * (float) Math.sin(u * 7) : 0); boy.fade = Math.max(0, Math.min(1, (u - 1.5f) / 1.6f)); if (boy.fade < .98f) put(boy, m + .95f, z, Kid.HURT, Kid.SCARED, -1, dt); put(girl, m - .95f - Math.min(1, Math.max(0, u - 1.4f)), z, u < .8f ? Kid.STAND : Kid.HURT, u < .8f ? Kid.WONDER : Kid.SCARED, 1, dt); if (u > 1.5f) dust(m + .9f, ground + 1.6f, 1.2f, Math.min(1.3f, (u - 1.5f) * .4f)); float back = Math.max(0, u - 3.4f) * 5; Art.eraser(o, X + back, ground + 1.7f + .8f * (float) Math.sin(u * 7), 1.9f, 0); break; }
            case 2: { floor(); e = Art.ease(Math.min(1, u / 1.8f)); girl.curl = e >= 1; put(girl, m, z * 1.15f, u < 1.8f ? Kid.HOLD : Kid.SAD, u < 1.8f ? Kid.WONDER : Kid.WEEP, 1, dt); if (e < 1) Art.curl(o, m + 3 * (1 - e) + .1f, ground + 2.6f + 1.2f * (float) Math.sin(e * 3.14f), .8f, t, Art.GREEN, 1); else Art.glow(o, m - .35f, ground + 3.6f, 1.0f, Art.GREEN, .25f); break; }
            case 3: floor(); put(girl, m - 4.2f, z, Kid.POINT, Kid.KEEN, 1, dt); Art.glow(o, m + 2.6f, ground + 2.3f, 3.6f, Art.YELLOW, .16f); frame(m + .4f, ground + .5f, 4.6f, 3.2f, 0); inside(m + 2.6f, ground + .9f, 1.25f); say("DO NOT WIPE", m + 2.7f, ground + 3.95f, .72f, Art.YELLOW, 1, 0); break;
            case 4: { ground = 2.6f; o.colour(Art.WHITE, .85f).press(.85f, .25f); o.line(1, ground - .06f, m - 2.6f, ground - .06f, .08f, 1); o.line(m + 2.8f, ground - .06f, 2 * hw - 1, ground - .06f, .08f, 2); e = Math.min(1, u / 1.4f); braid(m - 2.8f, ground - .05f, m - 2.8f + 5.8f * e, ground - .05f, 0, 1); girl.hair[0] = 10 - 5 * e; float X = u < 1.4f ? m - 4 : m - 4 + Math.min(9, (u - 1.4f) * 4); put(girl, X, 1.35f, u < 1.4f || X >= m + 5 ? Kid.POINT : Kid.RUN, Kid.KEEN, 1, dt); if (e < 1) Art.stub(o, m - 2.8f + 5.8f * e, ground, .9f, .95f, 0xfaf0dc, 1 - .5f * e, 1); break; }
            case 10: case 11: { floor(); boolean b = s == 11; e = Math.min(1, u / 2.6f); Kid k = b ? boy : girl; if (b) put(girl, m - 1.6f, z, Kid.STAND, Kid.WONDER, 1, dt); k.fade = 1 - e; put(k, b ? m + .9f : m, z * (b ? 1 : 1.1f), Kid.STAND, e < 1 ? Kid.PLAIN : Kid.GLAD, b ? -1 : 1, dt); k.fade = 0; float q = u * 9; hand((b ? m + .9f : m) + .75f * (float) Math.sin(q) * (e < 1 ? 1 : 0) + (e < 1 ? 0 : 2.2f), ground + 3.6f * (1 - e) + .6f, 1.7f, b ? Art.GREEN : 0xfaf0dc, b ? .55f - .5f * e : .9f); break; }
            case 12: { floor(); put(girl, m - 1.6f, z, Kid.STAND, Kid.GLAD, 1, dt); put(boy, m + .5f, z, Kid.STAND, Kid.GLAD, -1, dt); e = Math.min(1, u / 1.5f); float X = m + 3 + 2 * e, Y = ground + .15f + 1.8f * Math.abs((float) Math.cos(e * 7.8f)) * (1 - e); Art.stub(o, X, Y, .8f, e * 9, Art.GREEN, .02f, 1); if (u > 1.4f) Art.star(o, X + .2f, Y + .5f, .25f, Art.GREEN, 1 - .5f * (float) Math.sin(t * 5)); break; }
            case 13: { float X = m + 1.2f + 2.6f * (float) Math.sin(u * 1.3f), Y = 4.6f + .5f * (float) Math.sin(u * 2.6f); for (int k = 0; k < 8; k++) { o.colour(0x8f959a, .28f).press(.45f, .6f); o.line(m - 4.5f + k * .3f, 2.7f + k * .45f, m + 5 - k * .2f, 2.9f + k * .45f, .4f, k); } Art.hand(o, X + .1f, Y + 1.0f, 4.2f, 1); Art.eraser(o, X, Y, 1.5f, .12f * (float) Math.sin(u * 2.6f)); o.colour(0xf2ecd0, .95f).press(.85f, .3f); Art.ring(o, m - 6.2f, 6.6f, .8f, .12f, .9f, 4.4f); for (int k = 0; k < 5; k++) Art.star(o, m - 8 + k * 1.1f, 5.4f + (k * 37 % 10) * .25f, .14f, 0xffffff, .8f); break; }
            case 14: { frame(m - 5.2f, 2.8f, 5, 3.6f, 0); inside(m - 2.8f, 3.2f, 1.4f); say("DO NOT WIPE", m - 2.7f, 6.7f, .75f, Art.YELLOW, 1, 0); float X = m + 5 - 2.6f * Art.ease(Math.min(1, u / 1.6f)) + 2.2f * Art.ease(Math.max(0, Math.min(1, (u - 2.4f) / 1.4f))); Art.hand(o, X + .1f, 5.4f, 4.2f, 1); Art.eraser(o, X, 4.5f, 1.4f, 0); break; }
            case 15: { floor(); Art.glow(o, m + 4.3f, ground + 1.4f, 2.6f, Art.YELLOW, .16f); frame(m + 3, ground + .1f, 2.7f, 2.4f, 0); inside(m + 4.3f, ground + .3f, .85f); say("DO NOT WIPE", m + 4.35f, ground + 2.7f, .5f, Art.YELLOW, 1, 0); put(girl, m + 1.4f, 1.35f, Kid.STAND, Kid.WONDER, u % 3 < 1.5f ? 1 : -1, dt); crowd(m - 6.6f, ground + .75f, .85f, true); hounds(m - 5.8f + friends() * 1.8f, ground); break; }
            case 20: { floor(); e = Math.min(1, u / 2.4f); put(girl, m - 1.3f, z, e < 1 ? Kid.POINT : Kid.CHEER, Kid.GLAD, 1, dt); boy.fade = 1 - e; put(boy, m + 1.0f, z, e < 1 ? Kid.STAND : Kid.CHEER, Kid.GLAD, -1, dt); if (e < 1) dust(m + 1, ground + 1.6f, 1.1f, 1 - e); break; }
            case 21: case 25: { ground = 1.9f; boolean alone = s == 21; frame(m - 6, ground - .1f, 12, 4.7f, alone ? .18f : .30f); float X = m + 11 - Math.min(u * 4, 7) + (u > 1.75f ? .8f * (float) Math.sin(u * 5) : 0); inside(m - 3.4f, ground + .2f, 1.25f); put(boy, m - 1.8f, 1.3f, Kid.CHEER, Kid.GLAD, 1, dt); girl.hair[0] = alone ? Math.max(0, 9 - u * 3.2f) : 9; put(girl, alone ? m : m - .4f, 1.3f, alone ? Kid.TEETER : Kid.CHEER, alone ? Kid.KEEN : Kid.GLAD, 1, dt); if (alone) { braid(m - 1.1f, ground - .1f, m - 1.1f + 2.2f * Math.min(1, u / 1.6f), ground - .1f, 0, 1); hounds(m + 1.6f, ground); } else crowd(m + 1.0f, ground + .55f, .55f, true); Art.eraser(o, X + (u > 1.75f ? 3.4f : 3.2f), ground + 2.2f, 1.7f, 0); break; }
            case 22: case 24: case 26: { ground = 1.9f; dawn(); frame(m - 6, ground - .1f, 12, 4.7f, 0); inside(m - 3.8f, ground + .2f, 1.25f); e = Math.min(1, u / 2.4f); girl.hair[0] = s == 22 ? 1 + 10 * e : 10; put(girl, m - .8f, 1.4f, e < 1 && s != 26 ? Kid.STAND : Kid.CHEER, Kid.GLAD, 1, dt); boy.fade = s == 24 ? 1 - e : 0; put(boy, m + 1.1f, 1.4f, e < 1 && s != 26 ? Kid.STAND : Kid.CHEER, Kid.GLAD, -1, dt); crowd(m + 2.6f, ground + .6f, .5f, true); if (s != 26 && e < 1) hand((s == 22 ? m - 1.1f : m + 1.1f) + .6f * (float) Math.sin(u * 9), ground + (s == 22 ? 2.4f : .4f + 2.4f * (1 - e)), 1.5f, s == 22 ? Art.ORANGE : Art.GREEN, .9f); break; }
            case 23: { ground = 1.9f; e = Math.min(1, u / 1.4f); frame(m - 6, ground - .1f, 12, 4.7f, e < 1 ? .16f : 0); braidGreen(m - 1, ground - .1f, m - 1 + 2 * e, ground - .1f); inside(m - 2.4f, ground + .2f, 1.0f); put(girl, m - .3f, 1.4f, e < 1 ? Kid.POINT : Kid.SIT, e < 1 ? Kid.PLAIN : Kid.WEEP, 1, dt); hounds(m - 5.6f, ground); crowd(m + 1.4f, ground + .55f, .5f, true); float X = m + 11 - Math.min(u * 3, 3); Art.eraser(o, X, ground + 2.2f + (float) Math.sin(u * 4), 1.7f, 0); break; }
            default: { ground = 2.7f; dawn(); put(girl, m - .85f, 1.4f, Kid.CHEER, Kid.GLAD, 1, dt); put(boy, m + .85f, 1.4f, u % 2.4f < 1.2f ? Kid.STAND : Kid.CHEER, Kid.GLAD, -1, dt); say(friends() + " of 5 friends", m - 3.4f, 1.55f, .66f, Art.YELLOW, 1, 0); say(curls() + " of " + allCurls() + " green curls", m + 3.4f, 1.55f, .66f, Art.GREEN, 1, 0); }
        }
        Art.box(o, m - 9, .15f, m + 9, 1.35f, 0x0c0e10, .5f); say(words(s), m, s == 29 ? 7.6f : .55f, s == 29 ? 1.3f : .86f, s == 1 ? Art.WHITE : Art.YELLOW, Math.min(1, u * 2.5f), 0);
        if (u > 1.6f) { float p = .5f + .5f * (float) Math.sin(t * 5); Art.arrow(o.colour(Art.WHITE, .5f + .5f * p).press(.95f, .2f), R() - 1.1f + .1f * p, .95f, .6f, 0, .12f); } if (u > (s >= 20 ? 6.5f : 5.2f) && s != 29) turn();
        for (int i = 0; i < book.length && book.length > 1; i++) { o.colour(i == leaf ? Art.YELLOW : 0x6b726f, 1).press(1, .3f); o.dot(L() + .8f + i * .35f, .95f, i == leaf ? .11f : .07f, i); }
    }
    private void braidGreen(float x0, float y0, float x1, float y1) { o.colour(Art.GREEN, 1).press(.9f, .2f); o.line(x0, y0, x1, y1, .16f, 1); }
    private void dawn() { for (int k = 0; k < 7; k++) { o.colour(k % 2 == 0 ? 0xf6cf4c : 0xf0a05a, .10f).press(.5f, .6f); o.quad(-1, 9.5f - k, 3 + k * 2.2f, 9.5f, 5 + k * 2.2f, 9.5f, -1, 7.8f - k, k); } }
    /** Two of the lesson's hounds, sitting. */
    private void hounds(float x, float y) { for (int k = 0; k < 2; k++) { float X = x + k * 1.25f, q = .06f * (float) Math.sin(t * 5 + k); o.colour(0xe9e2d0, 1).press(.9f, .25f); o.line(X - .35f, y + .1f, X + .1f, y + .75f, .22f, 1); o.line(X + .12f, y + .75f, X + .12f, y + .05f, .1f, 2); o.line(X - .3f, y + .1f, X - .02f, y + .05f, .1f, 3); o.line(X + .05f, y + .95f + q, X + .55f, y + .85f + q, .26f, 4); o.line(X - .4f, y + .15f, X - .7f, y + .5f + 2 * q, .08f, 5); Art.eye(o, X + .15f, y + 1.0f + q, .07f, 1, .2f, 0, Art.YELLOW, t, 1); } }
    private void choice(float dt) {
        float m = hw; ground = 3.2f; girl.curl = true; girl.hair[0] = 9; Art.glow(o, m - .3f, ground + 2.6f, 1.0f, Art.GREEN, .3f); put(girl, m, 1.35f, Kid.STAND, Kid.WONDER, 1, dt); say("One green curl. What will it be?", m, 7.75f, .95f, Art.GREEN, 1, 0); boolean both = friends() >= 3;
        for (int k = 0; k < 2; k++) { float x = k == 0 ? m - 5.4f : m + 5.4f, y = 4.6f; int id = k == 0 ? HIM : FRAME; boolean on = held == id; spots.add(new float[]{id, x, y - .3f, 2.4f, 2.2f}); o.colour(Art.BOARD, .8f).press(1, 1); Art.box(o, x - 2.4f, y - 2.4f, x + 2.4f, y + 2.0f, on ? 0x2a3034 : 0x1a1e20, 1); o.colour(k == 0 ? Art.GREEN : Art.YELLOW, 1).press(.9f, .15f); o.start(x - 2.4f, y - 2.4f, .1f, k); o.to(x + 2.4f, y - 2.4f, .1f); o.to(x + 2.4f, y + 2, .1f); o.to(x - 2.4f, y + 2, .1f); o.to(x - 2.4f, y - 2.4f, .1f);
            if (k == 0) { boy.fade = .55f + .25f * (float) Math.sin(t * 3); boy.size = 1.0f; boy.pose = Kid.STAND; boy.mood = Kid.GLAD; boy.face = 1; boy.move(dt, 0); boy.draw(o, x, y - .7f); say("Draw him", x, y - 1.5f, .74f, Art.GREEN, 1, 0); say(both ? "friends hold the gap" : "the frame keeps a gap", x, y - 2.1f, .46f, Art.WHITE, 1, 0); }
            else { frame(x - 1.3f, y - .6f, 2.6f, 2.1f, 0); braidGreen(x - .5f, y - .6f, x + .5f, y - .6f); hounds(x - .5f, y - .4f); say("Close the frame", x, y - 1.5f, .74f, Art.YELLOW, 1, 0); say("all are safe, without him", x, y - 2.1f, .46f, Art.WHITE, 1, 0); } }
    }
}
