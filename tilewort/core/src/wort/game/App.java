package wort.game;

import java.util.LinkedHashMap;
import java.util.Map;
import wort.audio.Sound;
import wort.gfx.Assets;
import wort.gfx.Gl;
import wort.gfx.Painter;
import wort.gfx.Sheet;
import wort.rules.Seed;

/** The game as a whole: pages, touch, what is worn, and saving. Everything here runs on the drawing thread. */
public final class App {
    public static final int DOWN = 0, MOVE = 1, UP = 2, CANCEL = 3;
    // Places on the sheet of signs.
    static final int TAKE_BACK = 0, AGAIN = 1, GATE = 2, PLAY = 3, BACK = 4, PUZZLE = 5, TWO = 6, SHELF = 7, TUNE = 8, BELL = 9, BUZZ = 10,
        LEAVES = 11, TOOLS = 14, DOT = 15, BEAD = 16, MARK = 17, WREATH = 18, CUP = 19;
    // Places on the coach's sheet.
    static final int BEE = 0, BUD = 2, RING = 3, LENS = 4, SLAB = 5, TICK = 6;
    static final int INK = 0xf6ead0, DARK_INK = 0x3a2418;

    final Platform platform;
    final Assets assets;
    public final Sound sound;
    public final Journey journey;
    final Lessons lessons;
    Save save;
    Painter painter;
    Sheet signs, seeds, gardeners, blooms, coach;
    private final Map<String, Sheet> flowers = new LinkedHashMap<String, Sheet>(16, .75f, true);
    private Gl gl;
    Screen screen;
    private Screen next;
    private float fade = 1;
    float top = 40, bottom = 30;
    private float insetTop, insetBottom, wide = 1080, high = 2340, time, slope, roll;
    private int finger = -1;
    /** How the phone is held, for the light in the glaze: set from outside, about -1 to 1. */
    public volatile float leanX, leanY;

    private static final class Touch {
        int kind, id;
        float x, y;
    }

    private final java.util.ArrayDeque<Touch> touches = new java.util.ArrayDeque<Touch>();
    private volatile boolean pressedBack, leaving;

    public App(Platform platform, Assets assets) {
        this.platform = platform;
        this.assets = assets;
        journey = new Journey(assets.text("sprouts.txt"), assets.text("gardens.txt"), assets.text("puzzles.txt"));
        lessons = new Lessons(assets.text("lessons.txt"));
        save = Save.read(platform.load());
        sound = new Sound(assets);
        sound.music = save.music;
        sound.effects = save.sound;
    }

    // ---- Life cycle ----

    /** A fresh drawing surface: everything on the graphics chip is loaded again. */
    public void created(Gl gl) {
        this.gl = gl;
        painter = new Painter(gl, assets);
        if (signs == null) {
            signs = new Sheet(gl, assets, "signs", 5, 4);
            seeds = new Sheet(gl, assets, "seeds", 4, 2);
            gardeners = new Sheet(gl, assets, "gardeners", 4, 2);
            blooms = new Sheet(gl, assets, "blooms", 6, 5);
            coach = new Sheet(gl, assets, "coach", 4, 2);
        } else {
            // The pages keep their sheets, so the same ones are filled again.
            for (Sheet s : new Sheet[]{signs, seeds, gardeners, blooms, coach}) s.load(gl);
            for (Sheet s : flowers.values()) s.load(gl);
        }
        painter.size(wide, high);
        for (int i = 0; i < 8; i++) {
            painter.set(Painter.MINE_ALL + i, Journey.GLAZES[i][0], Journey.GLAZES[i][1]);
            painter.set(Painter.BARE_ALL + i, Journey.TILES[i][0], Journey.TILES[i][1]);
        }
        wear();
        insets(insetTop, insetBottom);
        if (screen != null) return;
        boolean kept = save.match >= 0 && save.match < journey.matches.size() && save.moves.length() > 0;
        screen = kept ? new MatchScreen(this, journey.matches.get(save.match), save.mine, save.theirs, save.moves) : save.won == 0 && save.sprouts + 1 < 1 << journey.sprouts.size() ? sprout() : new HomeScreen(this);
    }

    public void resized(float w, float h) {
        wide = w;
        high = h;
        if (painter != null) painter.size(w, h);
        insets(insetTop, insetBottom);
    }

    /** Space taken by the camera and the edge of the screen, in pixels. */
    public void insets(float t, float b) {
        insetTop = t;
        insetBottom = b;
        if (painter == null) return;
        top = Math.max(36, painter.pageY(t));
        bottom = Math.max(26, painter.pageY(b));
    }

    /** The app is being left. */
    public void background() {
        leaving = true;
    }

    public void touch(int kind, int id, float x, float y) {
        Touch t = new Touch();
        t.kind = kind;
        t.id = id;
        t.x = x;
        t.y = y;
        synchronized (touches) {
            touches.add(t);
        }
    }

    public void back() {
        pressedBack = true;
    }

    private void input() {
        while (true) {
            Touch t;
            synchronized (touches) {
                t = touches.poll();
            }
            if (t == null) break;
            if (next != null) {
                finger = -1;
                continue;
            }
            float x = painter.pageX(t.x), y = painter.pageY(t.y);
            // One finger at a time: a resting second finger does not disturb the first.
            if (t.kind == DOWN && finger < 0) {
                finger = t.id;
                screen.down(x, y);
            } else if (t.id == finger) {
                if (t.kind == MOVE) screen.move(x, y);
                else {
                    finger = -1;
                    if (t.kind == UP) screen.up(x, y);
                    else screen.cancel();
                }
            }
        }
        if (pressedBack) {
            pressedBack = false;
            if (next == null) {
                screen.cancel();
                finger = -1;
                screen.back();
            }
        }
        if (leaving) {
            leaving = false;
            finger = -1;
            screen.cancel();
            store();
        }
    }

    void go(Screen s) {
        if (next == null) next = s;
    }

    public void frame(float dt) {
        time += dt;
        input();
        if (next != null) {
            fade -= dt * 7;
            if (fade <= 0) {
                fade = 0;
                screen = next;
                next = null;
            }
        } else fade = Math.min(1, fade + dt * 5);
        screen.age += dt;
        screen.update(dt);
        // The light wanders a little by itself, and with the phone.
        slope += (leanX - slope) * Math.min(1, dt * 5);
        roll += (leanY - roll) * Math.min(1, dt * 5);
        painter.tiltX = .035f * (float) Math.sin(time * .23f) + slope * .22f;
        painter.tiltY = .030f * (float) Math.sin(time * .17f + 1) + roll * .22f;
        painter.begin(time % 1000);
        painter.dim(fade);
        screen.draw(painter);
        painter.end();
    }

    // ---- What is worn ----

    void wear() {
        int[] g = Journey.GLAZES[save.glaze], t = Journey.TILES[save.tile];
        painter.set(Painter.MINE, g[0], g[1]);
        painter.set(Painter.BARE, t[0], t[1]);
    }

    void rival(Journey.Garden g) {
        painter.set(Painter.THEIRS, g.light, g.deep);
    }

    /** The large picture of a flower. Only those used last are kept. */
    Sheet flower(String name) {
        Sheet s = flowers.get(name);
        if (s == null) {
            if (flowers.size() > 7) flowers.remove(flowers.keySet().iterator().next()).delete();
            s = new Sheet(gl, assets, name, 4, 2);
            flowers.put(name, s);
        }
        return s;
    }

    Sheet mine() {
        return flower(Journey.FLOWERS[save.flower]);
    }

    boolean owns(int kind, int item) {
        Journey.Match m = journey.source(kind, item);
        return m == null || save.won(m.index);
    }

    /** Seeds earned so far, one bit for each kind. */
    int earnedSeeds() {
        int out = 0;
        for (int s = 1; s < Seed.COUNT; s++) if (owns(Journey.SEED, s)) out |= 1 << s;
        return out;
    }

    boolean open(int garden) {
        if (garden == 0) return true;
        int c = 0;
        for (Journey.Match m : journey.gardens.get(garden - 1).matches) if (save.won(m.index)) c++;
        return c >= 3;
    }

    /** The next of the tiny first gardens that is still to be won; a new player starts right in it. */
    Screen sprout() {
        for (Journey.Match m : journey.sprouts) if ((save.sprouts >> m.sprout & 1) == 0) return new MatchScreen(this, m, 0, 0, "");
        return new HomeScreen(this);
    }

    /** To a match, with a lesson first when one is due. */
    Screen toward(Journey.Match m) {
        Lessons.Lesson l = save.coach ? lessons.due(this, m) : null;
        return l != null ? new LessonScreen(this, l, m) : straight(m);
    }

    /** To a match, by way of the page for choosing seeds only when there are seeds to choose. */
    Screen straight(Journey.Match m) {
        return GateScreen.slots(this, m) > 0 ? new GateScreen(this, m, false) : new MatchScreen(this, m, 0, 0, "");
    }

    /** The first match that is open and not won yet, starting from a garden; null when everything is won. */
    Journey.Match ahead(int garden) {
        for (int k = 0; k < journey.gardens.size(); k++) {
            int g = (garden + k) % journey.gardens.size();
            if (!open(g)) continue;
            for (Journey.Match m : journey.gardens.get(g).matches) if (!save.won(m.index)) return m;
        }
        return null;
    }

    /** The glaze of the tile that shows an item. */
    static int itemGlaze(int kind, int item) {
        return kind == Journey.GLAZE ? Painter.MINE_ALL + item : kind == Journey.TILE ? Painter.BARE_ALL + item : Painter.MINE;
    }

    /** What lies on that tile. */
    void item(Painter p, int kind, int item, float x, float y, float size, float alpha) {
        if (kind == Journey.FLOWER) p.motif(blooms, item, x, y, size, 0, 1, alpha, .6f);
        if (kind == Journey.SEED) p.motif(seeds, item - 1, x, y, size * .94f, 0, 1, alpha, .6f);
    }

    /** The coach, looking left or right, hovering or in full flight. */
    void bee(Painter p, float x, float y, float size, boolean right, float busy, float alpha) {
        float bob = 5 * (float) Math.sin(time * 2.6f), lean = .06f * (float) Math.sin(time * 1.7f);
        boolean up = time * (4 + 9 * busy) % 1 < .5f;
        p.soft(x + size * .06f, y + size * .22f, size * .40f, size * .30f, 0x000000, .32f * alpha);
        p.motif(coach, BEE + (up ? 0 : 1), x, y + bob, right ? -size : size, size, lean, 1, alpha, .5f, 1, 1, 1);
    }

    /** A pale tile with a sentence on it in plain letters, between left and right; returns how many lines it took. */
    int note(Painter p, String s, float x0, float y0, float x1, float y1, float left, float right, float size, float alpha) {
        p.soft((x0 + x1) / 2 + 6, (y0 + y1) / 2 + 16, (x1 - x0) * .62f, (y1 - y0) * .72f, 0x000000, .40f * alpha);
        p.slab(coach, SLAB, x0, y0, x1, y1, Math.min(56, (y1 - y0) * .4f), alpha);
        java.util.List<String> lines = wrap(s, right - left, size);
        while (lines.size() * size * 1.22f > y1 - y0 - 40) {
            size *= .94f;
            lines = wrap(s, right - left, size);
        }
        float step = size * 1.22f, y = (y0 + y1) / 2 - (lines.size() - 1) * step / 2 + size * .34f;
        for (String l : lines) {
            p.print(l, left, y, size, 0, DARK_INK, alpha);
            y += step;
        }
        return lines.size();
    }

    private java.util.List<String> wrap(String s, float width, float size) {
        java.util.List<String> out = new java.util.ArrayList<String>();
        for (String part : s.split("\n")) {
            String line = "";
            for (String w : part.split(" ")) {
                String longer = line.length() == 0 ? w : line + " " + w;
                if (line.length() > 0 && painter.print.width(longer) * size > width) {
                    out.add(line);
                    line = w;
                } else line = longer;
            }
            out.add(line);
        }
        return out;
    }

    void store() {
        platform.save(save.write());
    }

    void tick(float strength) {
        if (save.buzz) platform.tick(strength);
    }
}
