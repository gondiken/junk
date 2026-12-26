package tide.game;

import java.util.ArrayList;
import tide.audio.Sound;
import tide.gfx.*;
import tide.sim.Board;
import tide.sim.Charm;
import tide.sim.Kind;

/** The whole game above the battles: screens, touch, drawing order and saving. */
public final class App {
    public static final int DOWN = 0, MOVE = 1, UP = 2, CANCEL = 3;
    static final int INK = 0x1C171A, SOFT = 0x65594E, PAPER = 0xF8F1E1, RED = 0xC5361C, GOLD = 0xC9962B, DARK = 0x15131A;

    static final int HOME = 0, JOURNEY = 1, KEEPER = 2, CREW = 3, PUZZLES = 4, FREE = 5, SETTINGS = 6, PLAY = 7, RULES = 8, LESSONS = 9;

    /** Marks that stand for what a button does: go on, once more, take back, the first page, the crew, the list. */
    static final int GO = 0, AGAIN = 1, UNDO = 2, HOUSE = 3, CARDS = 4, LIST = 5;

    /** Nothing has been saved yet: the very first visit goes straight to a match. */
    private boolean fresh;

    final Platform os;
    public final Sound sound = new Sound();
    final Save save = new Save();
    final Ui ui;
    private final Ui.Font font;
    private final byte[] paper;
    private Gl gl;
    World world;
    int pw = 1, ph = 1;
    /** Safe space at the top and bottom, in interface points. */
    float top = 24, bottom = 12, insetT, insetB;
    public float unit = 3;
    float time, dt;

    int screen = HOME;
    private float fade;
    Play play;

    public App(Platform os, byte[] fontFile, byte[] paperFile) {
        paper = paperFile;
        this.os = os;
        font = new Ui.Font(fontFile);
        ui = new Ui(font);
        String kept = os.load();
        fresh = kept == null;
        save.read(kept);
        volumes();
        Duel.prepare();
    }

    void volumes() {
        sound.effects = save.effects * save.effects;
        sound.ambience = save.ambience * save.ambience;
        sound.music = save.music * save.music;
    }

    void store() { os.save(save.write()); }

    void tick(float s) { if (save.ticks) os.tick(s); }

    void hear(int id) { sound.play(id, 0.8f, 0, 1); }

    public void created(Gl g) {
        gl = g;
        ui.lost();
        world = new World(g, font, paper);
    }

    public void resized(int w, int h) {
        pw = w; ph = h;
        insets(insetT, insetB);
        if (play != null) play.layout();
    }

    /** Pixels covered by a camera or rounded corner. */
    public void insets(float t, float b) {
        insetT = t; insetB = b;
        top = Math.max(14, t * 400 / pw + 4);
        bottom = Math.max(12, b * 400 / pw);
    }

    public void background() {
        sound.master = 0;
        if (play != null) play.keep();
        store();
    }

    // ---- Touch: collected as it comes in, read at the start of the next frame --------------------------------------

    private final float[][] in = new float[256][];
    private int inCount;
    private int finger = -1;
    float px, py, downX, downY, lastY;
    boolean held, tapped, live = true, dragged;
    private float flick;

    public void touch(int type, int id, float x, float y, double when) {
        synchronized (in) {
            if (inCount < in.length) in[inCount++] = new float[]{type, id, x * 400 / pw, y * 400 / pw};
        }
    }

    private volatile boolean backAsked;

    public void back() { backAsked = true; }

    private void input() {
        tapped = false;
        flick = 0;
        float[][] l;
        synchronized (in) {
            l = java.util.Arrays.copyOf(in, inCount);
            inCount = 0;
        }
        for (float[] e : l) {
            int type = (int) e[0], id = (int) e[1];
            if (type == DOWN) {
                if (finger >= 0) continue;
                finger = id;
                px = downX = e[2]; py = downY = lastY = e[3];
                held = true;
                dragged = false;
                scrollV = 0;
                if (screen == PLAY) play.down(px, py);
            } else if (id == finger) {
                if (type == MOVE) {
                    px = e[2]; py = e[3];
                    if (Math.abs(px - downX) + Math.abs(py - downY) > 9) dragged = true;
                    if (screen == PLAY) play.move(px, py);
                } else {
                    finger = -1;
                    held = false;
                    if (type == UP) {
                        tapped = !dragged;
                        if (dragged && Math.abs(px - downX) > 60 && Math.abs(px - downX) > 1.8f * Math.abs(py - downY)) flick = px - downX;
                    }
                    if (screen == PLAY) play.up(px, py, type == UP);
                }
            }
        }
        if (backAsked) {
            backAsked = false;
            goBack();
        }
    }

    /** Whether this area was tapped in this frame. */
    boolean tap(float x, float y, float w, float h) {
        if (!live || !tapped || px < x || px > x + w || py < y || py > y + h) return false;
        tapped = false;
        return true;
    }

    boolean pressing(float x, float y, float w, float h) {
        return live && held && !dragged && px >= x && px <= x + w && py >= y && py <= y + h;
    }

    // ---- Scrolling ---------------------------------------------------------------------------------------------------

    private float scroll, scrollV;

    /** Follows the finger over a list of this height inside a window from y0 to y1 and returns the offset. */
    private float scrolled(float content, float y0, float y1) {
        float most = Math.max(0, content - (y1 - y0));
        if (live && held && downY > y0 && downY < y1) {
            float d = py - lastY;
            lastY = py;
            if (dragged) scroll -= d;
            if (dt > 0) scrollV += (-d / dt - scrollV) * 0.4f;
        } else {
            scroll += scrollV * dt;
            scrollV *= (float) Math.exp(-dt * 3.2);
        }
        if (scroll < 0) { scroll *= (float) Math.exp(-dt * (held ? 3 : 14)); if (!held) scrollV *= 0.7f; }
        if (scroll > most) { scroll = most + (scroll - most) * (float) Math.exp(-dt * (held ? 3 : 14)); if (!held) scrollV *= 0.7f; }
        return scroll;
    }

    // ---- Drawing helpers -----------------------------------------------------------------------------------------------

    private static final class Pic {
        int k, coat, crew, shade;
        float x, y, size, yaw, t, attack, shadeK;
        /** Printed on a sheet, not on the page itself. */
        boolean sheet = true;
    }
    private final ArrayList<Pic> pics = new ArrayList<Pic>();

    int crewColor() { return World.PENNANT[save.pennant]; }

    /** How far each creature turns its side to us, as fish do on a print. */
    static final float[] TURN = {-0.15f, 0.85f, 0.45f, 0, 0.15f, 0, 0.4f, 0.85f, 0.5f, 0.8f, 0, 0, 0.45f, 0.8f, 0.35f, 0.7f, 0.7f, 0.65f, 0, 0, 0};

    /** Queues a creature picture; it appears above everything drawn so far once pictures() is called. */
    void pic(int k, int coat, int crew, float x, float y, float size, float yaw, int shade, float shadeK) {
        if (y + ui.dy < -size || y + ui.dy > ui.h + size) return;
        Pic p = new Pic();
        p.k = k; p.coat = coat; p.crew = crew; p.x = x + ui.dx; p.y = y + ui.dy; p.size = size; p.yaw = (yaw + TURN[k]) * (crew == World.THEIRS ? -1 : 1); p.t = time + k * 1.7f; p.attack = 9;
        p.shade = shade; p.shadeK = shadeK;
        pics.add(p);
    }

    void pic(int k, int crew, float x, float y, float size) { pic(k, crew == World.THEIRS ? 0 : save.coat[k], crew, x, y, size, 0.45f, 0, 0); }

    private static final float[][] TWO = {{-0.17f, -0.12f}, {0.17f, 0.12f}}, THREE = {{0, -0.2f}, {-0.23f, 0.12f}, {0.23f, 0.14f}},
        SEVEN = {{-0.16f, -0.29f}, {0.18f, -0.25f}, {-0.31f, -0.02f}, {0.02f, 0}, {0.33f, 0.03f}, {-0.17f, 0.25f}, {0.18f, 0.28f}};

    /** A card's whole group, as many as will stand on the sand. attack: seconds since they began to do what they do. */
    void troupe(int k, int coat, int crew, float x, float y, float size, int shade, float shadeK, float attack) {
        int n = Kind.ALL[k].count;
        float[][] at = n == 2 ? TWO : n == 3 ? THREE : SEVEN;
        float each = n == 1 ? k == Kind.EEL ? 1.3f : 1 : n == 2 ? 0.74f : n == 3 ? 0.64f : 0.42f;
        for (int i = 0; i < n; i++) {
            int was = pics.size();
            pic(k, coat, crew, n == 1 ? x : x + at[i][0] * size, n == 1 ? y : y + at[i][1] * size, size * each, 0.45f, shade, shadeK);
            if (pics.size() == was) continue;
            Pic p = pics.get(was);
            p.t += i * 0.61f;
            p.attack = attack < 9 ? Math.max(0, attack - i * 0.07f) : 9;
        }
    }

    /** What leaves a creature on its card when it acts: drops, a pebble in an arc, a spark, ink, or gold that mends. */
    void deed(int k, float x, float y, float size, float t, int crew) {
        float q = Math.min(1, t / 0.7f), fade = q < 0.7f ? 1 : (1 - q) / 0.3f;
        if (fade <= 0) return;
        int c = k == Kind.SLUG ? 0x7FA03A : crew, n = Kind.ALL[k].count;
        switch (k) {
            case Kind.SHRIMP: case Kind.SLUG: case Kind.SEAHORSE: case Kind.CUTTLE:
                for (int i = 0; i < n; i++) {
                    float ax = n == 1 ? 0.12f : (n == 2 ? TWO : THREE)[i][0] + 0.12f, ay = n == 1 ? -0.05f : (n == 2 ? TWO : THREE)[i][1];
                    bead(x + (ax + 0.3f * q) * size, y + (ay - 0.16f * q) * size, size * 0.05f, c, fade);
                }
                break;
            case Kind.ARCHER: {
                float a = Math.max(0, q - 0.4f);
                ui.dab(x + (0.2f + 0.3f * a) * size, y - (0.05f + 0.35f * a) * size, x + (0.2f + 0.3f * q) * size, y - (0.05f + 0.35f * q) * size, size * 0.07f, c, fade, 0.3f, 1);
                break;
            }
            case Kind.WHELK: bead(x + (-0.05f + 0.5f * q) * size, y - (0.1f + 0.38f * (float) Math.sin(q * Math.PI)) * size, size * 0.07f, c, fade); break;
            case Kind.EEL:
                for (int i = 0; i < 4; i++) ui.dab(x + (0.12f + i * 0.09f) * size, y - (i % 2 == 0 ? 0.08f : 0.24f) * size, x + (0.21f + i * 0.09f) * size, y - (i % 2 == 0 ? 0.24f : 0.08f) * size, size * 0.05f, GOLD, fade, i * 0.3f, Math.max(0, Math.min(1, t * 8 - i)));
                break;
            case Kind.JELLY:
                for (int i = 0; i < 4; i++) bead(x + (i - 1.5f) * 0.2f * size, y + (0.1f + i % 2 * 0.12f - 0.4f * q) * size, size * 0.045f, GOLD, fade);
                break;
            default:
        }
    }

    private void bead(float x, float y, float r, int c, float a) {
        ui.circle(x, y, r * 1.4f, INK, a);
        ui.circle(x, y, r, c, a);
    }

    void pictures() {
        ui.flush(gl, world.sh);
        if (pics.isEmpty()) return;
        float s = ui.scale();
        world.beginPortraits();
        for (Pic p : pics) world.portrait(p.k, p.coat, p.crew, p.x * s, p.y * s, p.size * s, ph, p.yaw, p.t, p.attack, p.shade, p.shadeK, p.sheet);
        world.endPortraits(pw, ph);
        pics.clear();
    }

    /** The ink that shows up on the page itself, outside any sheet. */
    int fg() { return Look.ALL[world.shore].ink; }

    /** Seconds since this screen, or the sheet on it, appeared. Strokes paint themselves in. */
    float since;

    float drawn(float delay) { return Math.max(0, Math.min(1, (since - delay) * 3.4f)); }

    /** The largest size up to this one at which the words fit. */
    float fit(String s, float size, float max, boolean head) { return Math.min(size, size * max / Math.max(1, ui.width(s, size, head))); }

    void say(String s, float x, float y, float size, float align, int c, float max, boolean head) { ui.text(s, x, y, fit(s, size, max, head), align, c, 1, head); }

    /** The main thing to do on a screen: one broad brush stroke with a mark left open in it. */
    boolean act(int mark, float x, float y, float w, float h, int c) {
        boolean p = pressing(x, y, w, h);
        float t = drawn(0.12f), d = p ? 2 : 0;
        ui.stroke(x - 6 + d, y - 4 + d, w + 12, h + 8, p ? Ui.mix(c, INK, 0.45f) : c, 1, 0.31f + mark * 0.137f, t);
        ui.alpha = Math.max(0, t * 2 - 1);
        mark(mark, x + w / 2 - 6 + d, y + h / 2 + d, h * 0.25f, PAPER);
        ui.alpha = 1;
        if (tap(x, y - 4, w, h + 8)) { hear(Sound.TAP); tick(0.3f); return true; }
        return false;
    }

    /** A smaller thing to do: a mark in a ring. */
    boolean button(int mark, float x, float y) {
        boolean p = pressing(x - 34, y - 34, 68, 68);
        ui.enso(x, y, 25, p ? 6 : 3.4f, RED, 0.95f, 1 + mark * 0.7f, drawn(0.15f));
        mark(mark, x, y, 10, INK);
        if (tap(x - 34, y - 34, 68, 68)) { hear(Sound.TAP); tick(0.25f); return true; }
        return false;
    }

    void mark(int mark, float x, float y, float r, int c) {
        float w = r * 0.42f;
        switch (mark) {
            case GO:
                for (int i = 0; i < 5; i++) { float q = 1 - i * 0.22f; poly(x - r * 0.25f, y, r * q, w, c); }
                break;
            case AGAIN: turn(x, y, r, w, 1, c); break;
            case UNDO: turn(x, y, r, w, -1, c); break;
            case HOUSE:
                ui.line(x - r * 1.05f, y - r * 0.05f, x, y - r, w, c, ui.alpha); ui.line(x, y - r, x + r * 1.05f, y - r * 0.05f, w, c, ui.alpha);
                ui.line(x - r * 0.7f, y, x - r * 0.7f, y + r * 0.85f, w, c, ui.alpha); ui.line(x + r * 0.7f, y, x + r * 0.7f, y + r * 0.85f, w, c, ui.alpha);
                ui.line(x - r * 0.7f, y + r * 0.85f, x + r * 0.7f, y + r * 0.85f, w, c, ui.alpha);
                break;
            case CARDS:
                ui.sheet(x - r * 1.5f, y - r * 1.0f, r * 1.6f, r * 2.1f, 0xE3D2B4, ui.alpha, 2);
                ui.sheet(x - r * 0.9f, y - r * 1.3f, r * 2.3f, r * 2.6f, 0xFBF5E6, ui.alpha, 3);
                pic(save.line[0], crewColor(), x + r * 0.25f, y, r * 2.6f);
                break;
            default:
                for (int i = 0; i < 4; i++) ui.circle(x + (i % 2 - 0.5f) * r * 1.15f, y + (i / 2 - 0.5f) * r * 1.15f, r * 0.4f, c, ui.alpha);
        }
    }

    private void poly(float x, float y, float r, float w, int c) {
        ui.line(x - r * 0.5f, y - r, x + r * 1.1f, y, w, c, 1);
        ui.line(x + r * 1.1f, y, x - r * 0.5f, y + r, w, c, 1);
        ui.line(x - r * 0.5f, y + r, x - r * 0.5f, y - r, w, c, 1);
    }

    /** An arrow bent around: a full turn for once more, half a turn to the left for taking back. */
    private void turn(float x, float y, float r, float w, int way, int c) {
        double from = way > 0 ? -0.5 : 0.9 * Math.PI / 2, all = way > 0 ? 4.7 : -Math.PI * 1.15;
        float ax = 0, ay = 0, bx = 0, by = 0;
        for (int i = 0; i <= 16; i++) {
            double t = from + all * i / 16;
            ax = bx; ay = by;
            bx = x + r * (float) Math.cos(t); by = y + r * (float) Math.sin(t);
            if (i > 0) ui.line(ax, ay, bx, by, w, c, 1);
        }
        float dx = bx - ax, dy = by - ay, l = (float) Math.hypot(dx, dy), q = r * 0.62f;
        dx = dx / l * q; dy = dy / l * q;
        ui.line(bx + dx * 0.4f, by + dy * 0.4f, bx - dx * 0.5f - dy * 0.8f, by - dy * 0.5f + dx * 0.8f, w, c, 1);
        ui.line(bx + dx * 0.4f, by + dy * 0.4f, bx - dx * 0.5f + dy * 0.8f, by - dy * 0.5f - dx * 0.8f, w, c, 1);
    }

    /** Words that do something, underlined with a thin brush. align as for text. */
    boolean word(String s, float x, float y, float size, float align, int c, int line) {
        float w = ui.width(s, size, true), x0 = x - w * align;
        float tx = x0 - 14, ty = y - Math.max(20, size), tw = w + 28, th = Math.max(20, size) * 2;
        boolean p = pressing(tx, ty, tw, th);
        ui.text(s, x, y, size, align, c, 1, true);
        ui.dab(x0 - 2, y + size * 0.78f, x0 + w + 3, y + size * 0.74f, p ? size * 0.55f : size * 0.26f, line, 0.95f, w * 0.013f, drawn(0.15f));
        if (tap(tx, ty, tw, th)) { hear(Sound.TAP); tick(0.25f); return true; }
        return false;
    }

    /** A torn sheet of paper lying on the page. */
    void panel(float x, float y, float w, float h) { ui.sheet(x, y, w, h, PAPER, 1, 5); }

    /** A strip of paper that can be tapped. It is pressed flat under the finger. */
    boolean strip(float x, float y, float w, float h, int c) {
        boolean p = pressing(x, y, w, h);
        ui.sheet(x, y, w, h, p ? Ui.mix(c, INK, 0.10f) : c, 1, p ? 1 : 4);
        if (tap(x, y, w, h)) { hear(Sound.TAP); tick(0.25f); return true; }
        return false;
    }

    /** One of several choices. The chosen one stands in a stroke of ink. */
    void choice(String s, float x, float y, float w, float h, boolean on, float size) {
        float d = Math.min(w, ui.width(s, size, true) + 34);
        if (on) ui.stroke(x + w / 2 - d / 2, y, d, h, INK, 0.94f, 0.2f + s.length() * 0.21f, 1);
        say(s, x + w / 2 - (on ? 2 : 0), y + h / 2, size, 0.5f, on ? PAPER : INK, w - 8, true);
    }

    boolean backButton() {
        float y = top + 24;
        boolean p = pressing(0, y - 30, 66, 60);
        int c = fg();
        float w = p ? 8 : 5.5f, x = p ? 17 : 19;
        ui.dab(46, y, x, y, w, c, 0.9f, 0.7f, drawn(0));
        ui.dab(x, y, x + 12, y - 10, w, c, 0.9f, 0.2f, drawn(0.1f));
        ui.dab(x, y, x + 12, y + 10, w, c, 0.9f, 0.4f, drawn(0.15f));
        if (tap(0, y - 30, 66, 60)) { hear(Sound.BACK); return true; }
        return false;
    }

    void heading(String s) {
        say(s, 200, top + 23, 28, 0.5f, fg(), 260, true);
        float w = fitWidth(s);
        ui.dab(200 - w / 2 - 8, top + 45, 200 + w / 2 + 12, top + 44, 5, RED, 0.95f, s.length() * 0.1f, drawn(0.05f));
    }

    private float fitWidth(String s) { return ui.width(s, fit(s, 28, 260, true), true); }

    /** The old names of the creatures, for the inscriptions. */
    static final String[] OLD = {"\u87f9", "\u5c0f\u9b5a", "\u6d77\u8001", "\u6d77\u80c6", "\u5bbf\u501f", "\u6d77\u6708", "\u6cb3\u8c5a", "\u9244\u7832\u9b5a", "\u87ba", "\u9c3b", "\u6d77\u661f", "\u86f8",
        "\u8766\u86c4", "\u98db\u9b5a", "\u6d77\u4e80", "\u70cf\u8cca", "\u6d77\u725b", "\u6d77\u99ac", "\u6d41\u6728", "\u6606\u5e03", "\u78ef\u5dfe\u7740"};
    /** The seal of the game: the evening tide. */
    static final String TIDE = "\u6c50";

    /** The game's own seal, as a mark that something is won or chosen. */
    void stamp(float x, float y, float r, int c, float a) {
        ui.seal(x, y, r, r, c, a, 0.13f + x * 0.001f);
        ui.brush(TIDE, x, y + r * 0.04f, r * 1.5f, 0.5f, PAPER, a, 0.05f, 0);
    }

    /** A round won: a ring filled with the ink of its winner. Before that, the open ring. */
    void pearl(float x, float y, float r, int c, boolean on, float t) {
        if (on) {
            ui.circle(x, y, r * (0.84f + 0.5f * (1 - t)), c, Math.min(1, t * 2));
            ui.blot(x, y, r * (0.98f + 0.7f * (1 - t)), c, 0.8f * Math.min(1, t * 2), 0.4f);
        }
        ui.enso(x, y, r * 0.86f, r * 0.24f, INK, on ? 0.75f * t : 0.38f, 2.2f + x * 0.01f, 1);
    }

    private void d(float x, float y, float q, float x0, float y0, float x1, float y1, float w, int c) { ui.dab(x + x0 * q, y + y0 * q, x + x1 * q, y + y1 * q, w * q, c, 1, (x0 + y1) * 0.07f + 1, 1); }

    /** A quick brush drawing for each keepsake. */
    void charm(int c, float x, float y, float r) {
        float q = r / 20;
        int i = INK, p = 0x4F8088, g = GOLD;
        ui.blot(x, y + 2 * q, 17 * q, 0xD9CBAA, 0.8f, c * 0.37f);
        switch (c) {
            case Charm.PEBBLE: ui.blot(x, y + 2 * q, 11 * q, i, 0.9f, 1.4f); d(x, y, q, -8, 12, 11, 12, 3, i); d(x, y, q, -4, -3, 3, -4, 2.5f, PAPER); break;
            case Charm.HOOK: d(x, y, q, 5, -14, 5, 5, 4, i); ui.enso(x - 1.5f * q, y + 4 * q, 7 * q, 3.6f * q, i, 1, 6.2f, 0.55f); d(x, y, q, -8, 5, -4, 1, 4, i); ui.circle(x + 5 * q, y - 14 * q, 2.6f * q, RED, 1); break;
            case Charm.GLASS: d(x, y, q, -9, 6, 9, -5, 15, p); d(x, y, q, -6, 0, 3, -5, 2.4f, PAPER); break;
            case Charm.BELL: d(x, y, q, 0, -12, 0, 6, 15, g); d(x, y, q, -11, 7, 12, 7, 4.5f, i); ui.circle(x, y + 12 * q, 2.6f * q, i, 1); d(x, y, q, -3, -14, 4, -14, 3, i); break;
            case Charm.SPOON: d(x, y, q, 0, 0, 12, 13, 4, i); ui.enso(x - 5 * q, y - 6 * q, 6 * q, 4 * q, i, 1, 0.8f, 1); break;
            case Charm.CORK: d(x, y, q, 0, -10, 0, 11, 16, 0xA97B4A); d(x, y, q, -7, -10, 8, -10, 3.5f, i); d(x, y, q, -3, 0, 0, 1, 2.4f, i); d(x, y, q, 2, 6, 5, 6, 2.4f, i); break;
            case Charm.BUTTON: ui.enso(x, y, 11 * q, 5 * q, g, 1, 2.6f, 1); for (int k = 0; k < 4; k++) ui.circle(x + (k % 2 * 7 - 3.5f) * q, y + (k / 2 * 7 - 3.5f) * q, 1.8f * q, i, 1); break;
            case Charm.BOTTLE: d(x, y, q, 0, -3, 0, 12, 14, p); d(x, y, q, 0, -13, 0, -4, 6, p); d(x, y, q, -3, 1, 4, 1, 3, PAPER); d(x, y, q, -3, 6, 2, 6, 3, PAPER); d(x, y, q, -3, -14, 4, -14, 4, RED); break;
            case Charm.ANCHOR: d(x, y, q, 0, -9, 0, 12, 4, i); ui.enso(x, y - 12 * q, 3.6f * q, 2.6f * q, i, 1, 1, 1); d(x, y, q, -7, -3, 7, -3, 3.4f, i); d(x, y, q, -12, 3, 0, 12, 4, i); d(x, y, q, 12, 3, 0, 12, 4, i); break;
            case Charm.TABLE: ui.sheet(x - 11 * q, y - 13 * q, 22 * q, 26 * q, PAPER, 1, 1); for (int k = 0; k < 4; k++) d(x, y, q, -6, k * 5 - 7, k % 2 == 0 ? 7 : 3, k * 5 - 7, 2.6f, k == 0 ? RED : i); break;
            case Charm.NET: for (int k = -1; k <= 1; k++) { d(x, y, q, k * 7 - 6, -10, k * 7 + 6, 10, 2.6f, i); d(x, y, q, k * 7 + 6, -10, k * 7 - 6, 10, 2.6f, i); } break;
            default: d(x, y, q, 0, -9, 0, 9, 17, g); d(x, y, q, -8, -10, 9, -10, 3.4f, i); d(x, y, q, -8, 10, 9, 10, 3.4f, i); d(x, y, q, 0, -16, 0, -10, 2.6f, i); d(x, y, q, -3, -6, -3, 6, 1.6f, i); d(x, y, q, 4, -6, 4, 6, 1.6f, i);
        }
    }

    static String giftName(int gift, int id) {
        return gift == Shore.CREATURE ? Kind.ALL[id].name : gift == Shore.CHARM ? Charm.NAME[id] : gift == Shore.COAT ? "Gold leaf for " + Kind.ALL[id].name : World.PENNANT_NAME[id];
    }

    static String giftAbout(int gift, int id) {
        return gift == Shore.CREATURE ? Kind.ALL[id].about : gift == Shore.CHARM ? Charm.ABOUT[id] : gift == Shore.COAT ? "The same creature, printed with gold leaf. Change it under Crew." : "Another ink for your side. Change it under Crew.";
    }

    void giftPic(int gift, int id, float x, float y, float size) {
        if (gift == Shore.CREATURE) pic(id, 0, crewColor(), x, y, size, 0.45f, 0, 0);
        else if (gift == Shore.COAT) pic(id, 1, crewColor(), x, y, size, 0.45f, 0, 0);
        else if (gift == Shore.CHARM) charm(id, x, y, size * 0.42f);
        else {
            ui.blot(x, y, size * 0.36f, World.PENNANT[id], 1, id * 1.7f + 0.4f);
            ui.dab(x - size * 0.3f, y + size * 0.36f, x + size * 0.38f, y + size * 0.33f, size * 0.12f, World.PENNANT[id], 1, id + 0.2f, 1);
        }
    }

    // ---- Frame -----------------------------------------------------------------------------------------------------------

    public void frame(float step, double when) {
        dt = Math.min(step, 0.1f);
        time += dt;
        since += dt;
        sound.master = 1;
        input();
        fade = Math.max(0, fade - dt * 2.7f);
        ui.begin(pw, ph);
        world.time = time;
        world.point = ui.scale();
        world.height = ui.h;
        gl.viewport(0, 0, pw, ph);
        gl.clear(0.9f, 0.88f, 0.8f);
        live = true;
        if (fresh) {
            fresh = false;
            Shore.Keeper n = save.next();
            start(n, level(n), n.shore(), false);
        }
        switch (screen) {
            case HOME: home(); break;
            case JOURNEY: journey(); break;
            case KEEPER: keeper(); break;
            case CREW: crew(); break;
            case PUZZLES: puzzles(); break;
            case FREE: free(); break;
            case SETTINGS: settings(); break;
            case RULES: rules(); break;
            case LESSONS: lessons(); break;
            default: play.frame(dt);
        }
        pictures();
        if (fade > 0) {
            // The new page shows through as the ink of the old one dries away.
            ui.flood(DARK, fade * fade * 0.98f, seed);
            ui.flush(gl, world.sh);
        }
    }

    private float seed;

    Gl gl() { return gl; }

    void go(int s) {
        screen = s;
        fade = 1;
        seed = (seed + 0.37f) % 5;
        since = 0;
        scroll = scrollV = 0;
        tapped = false;
        picked = -1;
        detail = -1;
        sound.battle = false;
    }

    private void goBack() {
        if (detail >= 0) { detail = -1; return; }
        switch (screen) {
            case HOME: store(); os.exit(); break;
            case PLAY: play.back(); break;
            case KEEPER: go(JOURNEY); break;
            case CREW: go(crewFrom); break;
            case RULES: go(rulesFrom); break;
            default: go(HOME);
        }
    }

    private void backdrop() {
        world.backdrop();
        sound.place = world.shore;
    }

    // ---- Home ------------------------------------------------------------------------------------------------------------

    /** Those who take turns as the large print on the first page. */
    private static final int[] CAST = {Kind.CRAB, Kind.TURTLE, Kind.OCTOPUS, Kind.PUFFER, Kind.SEAHORSE, Kind.MANTIS, Kind.JELLY, Kind.STAR};
    private final Creatures.State idle = new Creatures.State();

    private void creature(int k, int coat, int crew, float x, float z, float yaw, float size) {
        world.rig.begin(x, Creatures.HOVER[k] * size, z, yaw, size, size, size);
        Creatures.pose(world.rig, k, idle);
        world.add(k, coat, crew, 0, 0, 1);
    }

    /** A shore seen from low down, with the favourites of its six keepers waiting around the pool. */
    private void scene(int shore, float y0, float y1) {
        world.shore = shore;
        sound.place = shore;
        world.cam.shift = 1 - (y0 + y1) / ui.h;
        world.cam.look((float) Math.sin(time * 0.11) * 0.35f, 0.4f, 0.4f, 19.5f, 0.62f, (float) Math.sin(time * 0.09) * 0.06f, 0.42f, pw / (float) ph);
        world.floor();
        for (int i = 0; i < 6; i++) {
            int k = Shore.ALL[shore * 6 + i].line[0];
            idle.t = time + i * 2.3f;
            idle.move = idle.walk = 0;
            idle.attack = (time + i * 1.9f) % 11;
            creature(k, 0, World.THEIRS, (i % 3 - 1) * 2.55f + (i / 3) * 0.7f - 0.35f, i / 3 * 2.9f - 2.0f, 0.3f * (float) Math.sin(time * 0.5f + i * 2), 1.45f);
        }
        world.shadows();
        world.bodies();
        world.sprites();
    }

    private static final String LETTERS = "Rockplumbe";
    /** How far each letter moves the brush on, in heights of a small letter. */
    private static final float[] ADVANCE = {1.26f, 1.1f, 0.96f, 1.0f, 1.12f, 0.5f, 1.1f, 1.62f, 1.1f, 1};
    /** The strokes of each letter: a line from one point to another, or part of a turn around a centre. */
    private static final float[][][] STROKES = {
        {{0.26f, -1.66f, 0.14f, 0.05f, 0.32f}, {0.48f, -1.22f, 0.43f, 0.24f, 4.2f, 0.58f}, {0.42f, -0.78f, 1.08f, 0.08f, 0.29f}},
        {{0.5f, -0.46f, 0.45f, 0.24f, 4.3f, 0.99f}},
        {{0.5f, -0.46f, 0.44f, 0.25f, 0.8f, 0.74f}},
        {{0.2f, -1.8f, 0.1f, 0.05f, 0.29f}, {0.8f, -1, 0.2f, -0.42f, 0.22f}, {0.32f, -0.55f, 0.94f, 0.08f, 0.27f}},
        {{0.2f, -0.98f, 0.1f, 0.62f, 0.28f}, {0.56f, -0.47f, 0.43f, 0.23f, 3.6f, 0.9f}},
        {{0.22f, -1.8f, 0.12f, 0.05f, 0.29f}},
        {{0.46f, -0.4f, 0.36f, 0.22f, 6.2f, 0.54f}, {0.16f, -0.98f, 0.12f, -0.3f, 0.26f}, {0.88f, -0.98f, 0.84f, 0.06f, 0.26f}},
        {{0.18f, -0.98f, 0.1f, 0.05f, 0.27f}, {0.48f, -0.56f, 0.33f, 0.2f, 3.3f, 0.46f}, {0.82f, -0.62f, 0.76f, 0.05f, 0.25f},
            {1.12f, -0.56f, 0.33f, 0.2f, 3.3f, 0.46f}, {1.46f, -0.62f, 1.42f, 0.06f, 0.26f}},
        {{0.2f, -1.8f, 0.1f, 0.02f, 0.29f}, {0.55f, -0.44f, 0.42f, 0.23f, 3.6f, 0.9f}},
        {{0.12f, -0.47f, 0.88f, -0.6f, 0.18f}, {0.5f, -0.45f, 0.44f, 0.23f, 0.75f, 0.9f}},
    };

    /** A word of the title, brushed stroke by stroke. x is where it starts, y the line it stands on, size the height of a small letter. */
    void brush(String word, float x, float y, float size, int c, float t) {
        int n = 0;
        for (int i = 0; i < word.length(); i++) {
            int l = LETTERS.indexOf(word.charAt(i));
            for (float[] q : STROKES[l]) {
                float d = Math.max(0, Math.min(1, t * 11 - n * 0.5f)), px = x + q[0] * size, py = y + q[1] * size, v = n++ * 0.43f + 0.1f;
                if (q.length == 5) ui.dab(px, py, x + q[2] * size, y + q[3] * size, q[4] * size, c, 1, v, d);
                else ui.enso(px, py, q[2] * size, q[3] * size, c, 1, q[4], d * q[5]);
            }
            x += ADVANCE[l] * size;
        }
    }

    private int won() {
        int n = 0;
        for (boolean b : save.beaten) if (b) n++;
        return n;
    }

    private void home() {
        Shore.Keeper n = save.next();
        world.shore = n == null ? (int) (time / 40) % 8 : n.shore();
        backdrop();
        int c = fg();
        float base = ui.h - bottom, y = base - 298, mid = (top + 168 + y) / 2, size = Math.min(362, y - top - 178);
        // One large print, with its old name written beside it.
        int k = CAST[won() % 8];
        ui.enso(200, mid + 6, size * 0.46f, size * 0.05f, Look.ALL[world.shore].pigment, 0.55f, 1.3f + k, drawn(0) * 0.6f + drawn(0.3f) * 0.4f);
        pic(k, save.coat[k], crewColor(), 200, mid + 6, size, 0.45f + (float) Math.sin(time * 0.35f) * 0.35f, 0, 0);
        pics.get(pics.size() - 1).sheet = false;
        pictures();
        brush("Rockpool", 24, top + 82, 39, c, since);
        brush("Rumble", 78, top + 159, 39, c, since - 0.75f);
        stamp(356, top + 147, 16, RED, drawn(1.7f));
        ui.column(OLD[k], 34, mid - size * 0.5f, 30, c, 0.9f);

        boolean resume = !save.resume.isEmpty();
        if (act(GO, 40, y, 320, 70, RED)) {
            if (resume) resume();
            else if (n == null) go(JOURNEY);
            else begin(n);
            return;
        }
        String[] t = {"Journey", "Crew", "Lessons", "Puzzles", "Free"};
        int[] who = {Kind.TURTLE, Kind.CRAB, Kind.OCTOPUS, Kind.HERMIT, Kind.MANTIS};
        for (int i = 0; i < 5; i++) {
            float bx = 6 + i * 78, by = y + 108 + (i % 2) * 5;
            // Paper strips on a thread, moving a little.
            float sway = (float) Math.sin(time * 0.8f + i * 1.3f) * 1.4f;
            if (strip(bx + sway, by, 75, 142, PAPER)) {
                if (i == 0) { page = n == null ? 0 : n.shore(); go(JOURNEY); }
                if (i == 1) openCrew(HOME);
                if (i == 2) go(LESSONS);
                if (i == 3) go(PUZZLES);
                if (i == 4) go(FREE);
                return;
            }
            ui.stroke(bx + 4 + sway, by + 26, 68, 70, i % 2 == 0 ? 0xE9D2B4 : 0xD3DAD2, 0.9f, i * 0.77f, 1);
            if (i == 2) coach(bx + 37 + sway, by + 60, 76, false);
            else pic(who[i], save.coat[who[i]], i % 2 == 0 ? crewColor() : World.THEIRS, bx + 37 + sway, by + 60, 76, 0.35f, 0, 0);
            say(t[i], bx + 37 + sway, by + 119, 16, 0.5f, INK, 68, true);
        }
        ui.dab(-6, y + 107, 406, y + 109, 2.4f, c, 0.7f, 0.5f, 1);
        if (word("Settings", 200, base - 18, 15, 0.5f, c, RED)) go(SETTINGS);
    }

    /** Goes on with an unfinished match, or begins it again if the crew has been changed since. */
    private void resume() {
        try {
            String[] p = save.resume.split("\\|", -1);
            int[] h = Save.ints(p[0]);
            Play q = new Play(this, Shore.ALL[h[0]], h[1], h[2], h[3] == 1, Save.ints(p[1]));
            q.m.read(p[2]);
            q.resumed();
            Play now = new Play(this, Shore.ALL[h[0]], h[1], h[2], h[3] == 1, save.charms());
            if (!q.m.sameCrew(now.m)) {
                start(Shore.ALL[h[0]], h[1], h[2], h[3] == 1);
                return;
            }
            q.m.order(now.m.hand[0]);
            play = q;
            go(PLAY);
        } catch (RuntimeException e) {
            save.resume = "";
            store();
        }
    }

    // ---- The coach ---------------------------------------------------------------------------------------------------------

    /** An old octopus in plain black ink, on nobody's side, with a red band around the head. */
    static final int COACH = 0x34303A;

    void coach(float x, float y, float size, boolean lively) {
        int at = pics.size();
        pic(Kind.OCTOPUS, 0, COACH, x, y, size, 0.2f * (float) Math.sin(time * 0.8f), 0, 0);
        if (pics.size() > at) pics.get(at).attack = lively ? time % 1.4f : 9;
        pictures();
        ui.dab(x - size * 0.2f, y - size * 0.225f, x + size * 0.2f, y - size * 0.235f, size * 0.085f, RED, 1, 0.4f, 1);
        ui.dab(x + size * 0.18f, y - size * 0.23f, x + size * 0.32f, y - size * 0.13f, size * 0.05f, RED, 1, 0.7f, 1);
    }

    /** On to a keeper. If the coach has something to show that helps there, that comes first. */
    void begin(Shore.Keeper k) {
        if (save.coach) for (int i = 0; i < Lesson.ALL.length; i++)
            if (!save.taught[i] && Lesson.ALL[i].from <= k.index) { teach(Lesson.ALL[i], 0, 0, k, level(k)); return; }
        start(k, level(k), k.shore(), false);
    }

    void teach(Lesson l, int step, int misses, Shore.Keeper then, int thenLevel) {
        play = new Play(this, l, step, misses, then, thenLevel);
        hear(Sound.START);
        go(PLAY);
    }

    /** Turns the coach on or off, with the words that say which it is. */
    boolean coachSwitch(float x, float y, float w, boolean on) {
        coach(x + 22, y, 50, false);
        ui.text(on ? "Coach is on" : "Coach is off", x + 56, y, 19, 0, INK, 1, true);
        ui.enso(x + w - 18, y, 14, 4.5f, INK, 0.9f, 1.7f, 1);
        if (on) ui.blot(x + w - 18, y, 17, RED, 1, 0.6f);
        if (tap(x - 6, y - 24, w + 12, 48)) { hear(Sound.TAP); tick(0.4f); return !on; }
        return on;
    }

    /** Every lesson, to be played as often as one likes. */
    private void lessons() {
        world.shore = 0;
        backdrop();
        if (backButton()) { store(); go(HOME); return; }
        heading("Lessons");
        float y = top + 64, foot = 64, h = Math.min(92, (ui.h - bottom - y - foot - 8) / Lesson.ALL.length);
        for (int i = 0; i < Lesson.ALL.length; i++) {
            Lesson l = Lesson.ALL[i];
            float yy = y + i * h;
            if (strip(12, yy, 376, h - 7, PAPER)) { teach(l, 0, 0, null, 0); return; }
            ui.stroke(20, yy + 6, 76, h - 20, shade(Shore.ALL[i]), 1, i * 0.4f, 1);
            troupe(l.face, 0, crewColor(), 58, yy + h / 2 - 4, Math.min(74, h * 0.9f), 0, 0, 9);
            say(l.name, 108, yy + h / 2 - 4, 21, 0, INK, 236, true);
            if (save.taught[i]) stamp(364, yy + h / 2 - 4, 13, RED, 1);
            else mark(GO, 364, yy + h / 2 - 4, 11, RED);
        }
        y += Lesson.ALL.length * h + 4;
        panel(12, y, 376, foot - 8);
        save.coach = coachSwitch(24, y + foot / 2 - 4, 352, save.coach);
    }

    // ---- Journey ---------------------------------------------------------------------------------------------------------

    private int page;
    Shore.Keeper chosen = Shore.ALL[0];

    private void journey() {
        float split = Math.max(top + 150, ui.h - bottom - 474);
        scene(page, top + 40, split + 30);
        int c = fg();
        ui.soft(-60, -60, 520, top + 128, 60, Look.ALL[page].paper, 0.85f, 46);
        if (backButton()) { go(HOME); return; }
        boolean open = save.open(page);
        heading(Shore.NAME[page]);
        int turn = 0;
        if (flick < 0 && page < 7) turn = 1;
        if (flick > 0 && page > 0) turn = -1;
        ui.sheet(-14, split, 428, ui.h - split + 40, PAPER, 1, 6);
        float dy = split + 24;
        for (int i = 0; i < Shore.COUNT; i++) {
            boolean me = i == page;
            if (me) stamp(200 + (i - 3.5f) * 25, dy, 9, RED, 1);
            else if (save.open(i)) ui.blot(200 + (i - 3.5f) * 25, dy, 6.5f, INK, 0.9f, i * 0.7f);
            else ui.enso(200 + (i - 3.5f) * 25, dy, 4, 1.5f, INK, 0.5f, i, 1);
        }
        if (page > 0) { arrow(40, dy, false, INK); if (tap(4, dy - 28, 84, 52)) turn = -1; }
        if (page < 7) { arrow(360, dy, true, INK); if (tap(312, dy - 28, 84, 52)) turn = 1; }
        float h = (ui.h - bottom - split - 48) / 6;
        for (int i = 0; i < 6; i++) {
            Shore.Keeper k = Shore.ALL[page * 6 + i];
            float y = split + 44 + i * h, m = y + h / 2;
            boolean won = save.beaten[k.index], p = open && pressing(0, y, 400, h);
            if (i > 0) ui.dab(84, y, 384, y + 1, 1.8f, INK, 0.35f, i * 0.31f + page, drawn(0.05f * i));
            ui.stroke(10, y + 5, p ? 390 : 74, h - 10, p ? 0xE6CDA6 : shade(k), open ? 1 : 0.4f, k.index * 0.23f, 1);
            pic(k.line[0], 0, World.THEIRS, 46, m, Math.min(84, h * 1.12f), 0.4f, PAPER, open ? 0 : 0.7f);
            say(k.name, 100, m, 20, 0, open ? INK : 0x9A8F80, 170, true);
            // What there is to win lies in a ring; once it is yours, the ring is filled.
            if (won) ui.circle(346, m, h * 0.36f, 0xE9C46A, 1);
            ui.enso(346, m, h * 0.38f, 3.4f, open ? GOLD : 0xA89D8C, 1, 1 + i * 0.6f, 1);
            if (open) giftPic(k.gift, k.giftId, 346, m, h * 0.82f);
            if (open && tap(0, y, 400, h)) { hear(Sound.TAP); tick(0.25f); chosen = k; go(KEEPER); return; }
        }
        if (!open) {
            pictures();
            panel(66, split + 170, 268, 84);
            int have = save.wins(page - 1);
            for (int i = 0; i < Shore.TO_OPEN; i++) pearl(200 + (i - (Shore.TO_OPEN - 1) / 2f) * 56, split + 212, 19, RED, i < have, 1);
        }
        if (turn != 0) { page += turn; hear(Sound.SWISH); fade = 0.9f; since = 0; seed = (seed + 0.37f) % 5; }
    }

    /** Names of creatures start small in the middle of a sentence. */
    private static String lower(String s) { return s.startsWith("Gold") ? "g" + s.substring(1) : s; }

    private void arrow(float x, float y, boolean right, int c) {
        float s = right ? 1 : -1;
        ui.dab(x - 5 * s, y - 9, x + 5 * s, y, 4.6f, c, 0.95f, 0.3f, 1);
        ui.dab(x + 5 * s, y, x - 5 * s, y + 9, 4.6f, c, 0.95f, 0.9f, 1);
    }

    static int shade(Shore.Keeper k) {
        int[] c = {0xD3DAD2, 0xEBD3BC, 0xDCD5DD, 0xEADBB2, 0xCFDAE2, 0xE8CFC8};
        return c[(k.index * 5 + k.shore()) % 6];
    }

    /** A hand of cards as it will be held in a match. Returns the card that was tapped, or -1. */
    int cards(int[] crew, int n, int ink, float y, float w, float h, float restless) { return cards(crew, n, ink, y, w, h, restless, null); }

    /** With somebody to meet, gold lies under those who do well against them, and their blue under those who do not. */
    private int cards(int[] crew, int n, int ink, float y, float w, float h, float restless, int[] meet) {
        int hit = -1;
        for (int i = 0; i < n; i++) {
            float x = 200 + (i - (n - 1) / 2f) * (w + 7) + restless * (float) Math.sin(time * 9 + i * 2);
            ui.sheet(x - w / 2, y - h / 2, w, h, 0xFBF5E6, 1, pressing(x - w / 2, y - h / 2, w, h) ? 1 : 4);
            ui.stroke(x - w * 0.46f, y - h * 0.36f, w * 0.94f, h * 0.72f, wash(crew[i], ink, 0.18f, meet), 1, crew[i] * 0.37f, 1);
            troupe(crew[i], ink == World.THEIRS ? 0 : save.coat[crew[i]], ink, x, y, Math.min(w, h) * 1.02f, 0, 0, 9);
            if (tap(x - w / 2, y - h / 2, w, h)) hit = i;
        }
        return hit;
    }

    private static int wash(int k, int plain, float much, int[] meet) {
        int v = meet == null ? 0 : Duel.against(k, meet, meet.length);
        return Ui.mix(PAPER, v > 0 ? GOLD : v < 0 ? World.THEIRS : plain, v > 0 ? 0.85f : v < 0 ? 0.5f : much);
    }

    private int[] meet(Shore.Keeper k) { return save.coach ? java.util.Arrays.copyOf(k.line, Math.min(k.line.length, Match.size(k.size(), k.charms))) : null; }

    private void keeper() {
        Shore.Keeper k = chosen;
        world.shore = k.shore();
        backdrop();
        if (backButton()) { page = k.shore(); go(JOURNEY); return; }
        heading(k.name);
        // Their side above, yours below, as on the sand, and between them what there is to win.
        float y0 = top + 62, end = ui.h - bottom - 88, y = y0, h = Math.min(end - y0, 560);
        int theirs = Match.size(k.size(), k.charms), mine = Match.size(k.size(), save.charms());
        y = y0 + (end - y0 - h) / 2;
        panel(10, y, 380, h);
        float block = 72 + (k.charms.length > 0 ? 40 : 0);
        float gap = Math.max(4, (h - 74 - block - 128 - 100) / 4);
        y += gap;
        ui.wrap("\u201c" + k.says + "\u201d", 200, y + 20, 17.5f, 0.5f, 330, INK, 1, false);
        y += 74;
        int t = cards(k.line, theirs, World.THEIRS, y + 34, 60, 68, 0);
        if (t >= 0) show(k.line[t], 0);
        for (int i = 0; i < k.charms.length; i++) {
            float x = 200 + (i - (k.charms.length - 1) / 2f) * 176;
            String nm = Charm.NAME[k.charms[i]];
            float w = ui.width(nm, 14, true) + 34;
            charm(k.charms[i], x - w / 2 + 12, y + 94, 14);
            ui.text(nm, x - w / 2 + 34, y + 94, 14, 0, INK, 1, true);
        }
        y += block + gap;
        boolean won = save.beaten[k.index];
        ui.stroke(110, y + 4, 180, 92, 0xEBDDB8, 1, k.index * 0.3f, drawn(0));
        giftPic(k.gift, k.giftId, 200, y + 48, 108);
        say(giftName(k.gift, k.giftId), 200, y + 110, 18, 0.5f, INK, 340, true);
        if (won) stamp(286, y + 20, 14, RED, 1);
        if (tap(110, y, 180, 120) && k.gift != Shore.CHARM && k.gift != Shore.PENNANT) show(k.giftId, k.gift == Shore.COAT ? 1 : 0);
        y += 128 + gap;
        t = cards(save.line, mine, crewColor(), y + 34, 60, 68, 0, meet(k));
        if (save.coach) say("Gold beats them. Blue loses. Tap to change.", 200, y + 86, 17, 0.5f, INK, 356, true);
        if (t >= 0) { hear(Sound.TAP); openCrew(KEEPER); return; }
        if (act(GO, 40, ui.h - bottom - 74, 320, 64, RED)) begin(k);
        details();
    }

    int level(Shore.Keeper k) { return Math.max(0, Math.min(Mind.LEVELS - 1, k.level + save.opponents - 1)); }

    static boolean has(int[] l, int c) {
        for (int x : l) if (x == c) return true;
        return false;
    }

    void start(Shore.Keeper k, int level, int shore, boolean friendly) {
        play = new Play(this, k, level, shore, friendly, save.charms());
        play.keep();
        store();
        hear(Sound.START);
        go(PLAY);
    }

    // ---- Creature details -------------------------------------------------------------------------------------------------

    int detail = -1;
    private int detailCoat;
    private float detailT;

    void show(int k, int coat) { detail = k; detailCoat = coat; detailT = time; hear(Sound.TAP); }

    /** A print of one creature with its story, over whatever screen asked for it. */
    void details() {
        if (detail < 0) return;
        pictures();
        live = true;
        Kind k = Kind.ALL[detail];
        float t = Math.min(1, (time - detailT) * 4), e = 1 - (1 - t) * (1 - t);
        ui.rect(-10, -10, 420, ui.h + 20, 0, DARK, 0.62f * e);
        float h = 560, y = (ui.h - h) / 2 + (1 - e) * 40;
        ui.sheet(18, y, 364, h, PAPER, 1, 8);
        ui.stroke(26, y + 30, 330, 156, shade(Shore.ALL[detail]), 1, detail * 0.37f, e);
        pic(detail, detailCoat, crewColor(), 178, y + 112, 226, 0.4f + (float) Math.sin(time * 0.7f) * 0.6f, 0, 0);
        ui.column(OLD[detail], 347, y + 34, 32, INK, 0.95f);
        ui.text(k.name, 42, y + 226, 28, 0, INK, 1, true);
        ui.wrap(k.about, 42, y + 262, 19, 0, 316, INK, 1, false);
        // Whom it beats when they meet alone, and who beats it.
        for (int i = 0; i < 2; i++) {
            int[] l = Duel.list(detail, i == 0 ? 1 : -1, 4);
            float yy = y + 336 + i * 78;
            ui.stroke(118, yy - 32, 240, 64, i == 0 ? 0xE9C46A : 0xA9B9CC, 1, i * 0.4f + 0.2f, t * 1.2f);
            ui.text(i == 0 ? "Beats" : "Loses to", 36, yy, 18, 0, INK, 1, true);
            for (int j = 0; j < l.length; j++) troupe(l[j], 0, i == 0 ? World.THEIRS : World.THEIRS, 150 + j * 58, yy, 58, 0, 0, 9);
            if (l.length == 0) ui.text(i == 0 ? "It helps others" : "Nobody clearly", 134, yy, 17, 0, INK, 1, false);
        }
        String[] n = {"Health", "Damage", "Speed", "Reach"};
        float[] v = {(k.hp + (k.id == Kind.HERMIT ? 220 : 0)) * k.count / 1500f, k.damage * k.count / k.period / 160f, k.speed / 2.5f, k.damage == 0 ? 0 : (k.range + 0.4f) / 7};
        for (int i = 0; i < 4; i++) {
            float x = 36 + i % 2 * 168, yy = y + h - 80 + i / 2 * 32;
            ui.text(n[i], x, yy, 15, 0, INK, 1, false);
            ui.dab(x + 62, yy, x + 150, yy + 1, 1.6f, INK, 0.35f, i, 1);
            if (v[i] > 0.01f) ui.stroke(x + 60, yy - 6, Math.max(12, 90 * Math.min(1, v[i])), 12, INK, 1, i * 0.4f + detail, t * 1.2f);
        }
        if (tapped) { tapped = false; detail = -1; hear(Sound.BACK); }
        live = false;
    }

    // ---- Crew ----------------------------------------------------------------------------------------------------------------

    private int crewFrom, crewTab, picked = -1;
    /** Place in the line that is being dragged, or -1. */
    private int pull = -1;

    void openCrew(int from) {
        crewFrom = from;
        crewTab = 0;
        go(CREW);
    }

    /** Holds a creature ready to come in. */
    void pick(int k) { picked = k; }

    private void crew() {
        backdrop();
        if (backButton()) { store(); go(crewFrom); return; }
        heading("Your crew");
        if (detail >= 0) live = false;
        float y = top + 62;
        panel(8, y, 384, 126);
        int size = Match.size(crewFrom == KEEPER ? chosen.size() : crewFrom == FREE ? Shore.HAND : save.next() == null ? Shore.HAND : save.next().size(), save.charms());
        int[] foes = crewFrom == KEEPER ? meet(chosen) : null;
        float gap = Math.min(74, 372f / size), ly = y + 54, left = 200 - gap * size / 2;
        // Dragging along the line changes the order.
        if (live && held && dragged && pull < 0 && downY > ly - 36 && downY < ly + 50) { pull = Math.max(0, Math.min(size - 1, (int) ((downX - left) / gap))); hear(Sound.LIFT); }
        if (pull >= 0) {
            int to = Math.max(0, Math.min(size - 1, (int) ((px - left) / gap)));
            if (to != pull) {
                int v = save.line[pull];
                save.line[pull] = save.line[to];
                save.line[to] = v;
                pull = to;
                tick(0.3f);
                hear(Sound.POP);
            }
            if (!held) { pull = -1; store(); }
        }
        for (int i = 0; i < size; i++) {
            float x = left + gap * (i + 0.5f), shift = picked >= 0 ? 2.5f * (float) Math.sin(time * 9 + i * 2) : 0;
            int k = save.line[i];
            // While one is waiting to come in, the places it can take are restless.
            ui.sheet(x - gap / 2 + 3, ly - 42 + shift, gap - 6, 98, picked >= 0 ? 0xF6D6BE : 0xFBF5E6, 1, picked >= 0 ? 6 : 3);
            if (foes != null) ui.stroke(x - gap / 2 + 5, ly - 34 + shift, gap - 10, 62, wash(k, PAPER, 0, foes), 1, k * 0.37f, 1);
            troupe(k, save.coat[k], crewColor(), pull == i ? px : x, (pull == i ? ly - 12 : ly - 4) + shift, pull == i ? 80 : 66, 0, 0, 9);
            String nm = Kind.ALL[k].name;
            say(nm.indexOf(' ') > 0 ? nm.substring(nm.lastIndexOf(' ') + 1) : nm, x, ly + 43 + shift, 12.5f, 0.5f, INK, gap - 10, false);
            if (tap(left + gap * i, ly - 42, gap, 100)) {
                if (picked >= 0) { save.bring(picked, i); picked = -1; hear(Sound.PLACE); tick(0.5f); store(); }
                else show(k, save.coat[k]);
            }
        }
        y += 138;
        String[] t = {"Creatures", "Keepsakes", "Inks"};
        for (int i = 0; i < 3; i++) {
            boolean on = crewTab == i;
            float x = 76 + i * 124;
            ui.text(t[i], x, y + 18, 17, 0.5f, fg(), on ? 1 : 0.62f, true);
            float w = ui.width(t[i], 17, true) / 2;
            if (on) ui.dab(x - w - 4, y + 34, x + w + 8, y + 33, 6, RED, 1, i * 0.4f, 1);
            if (tap(14 + i * 124, y - 4, 124, 46)) { crewTab = i; scroll = scrollV = 0; picked = -1; hear(Sound.TAP); }
        }
        y += 48;
        ui.dab(-6, y, 406, y, 2, fg(), 0.4f, 0.3f, 1);
        float y0 = y + 2, y1 = ui.h;
        // Only the list itself may draw below this line.
        pictures();
        gl.band(0, Math.round(ph - y0 * ui.scale()));
        if (crewTab == 0) {
            float rows = 7, cell = 146, s = scrolled(rows * cell + 24 + bottom, y0, y1);
            for (int i = 0; i < Kind.COUNT; i++) {
                float x = 10 + i % 3 * 128, yy = y0 + 10 + i / 3 * cell - s;
                if (yy > ui.h || yy + cell < y0) continue;
                boolean own = save.owns(Shore.CREATURE, i), in = has(java.util.Arrays.copyOf(save.line, size), i), p = py > y0 && pressing(x, yy, 124, cell - 8);
                ui.sheet(x, yy, 124, cell - 8, own ? picked == i ? 0xF3CDB4 : PAPER : 0xE2D7C0, own ? 1 : 0.75f, p ? 1 : 4);
                if (own) {
                    ui.stroke(x + 5, yy + 20, 112, 74, foes != null ? wash(i, shade(Shore.ALL[i]), 1, foes) : shade(Shore.ALL[i]), 1, i * 0.37f, 1);
                    ui.column(OLD[i], x + 110, yy + 17, 13.5f, INK, 0.8f);
                }
                troupe(i, save.coat[i], crewColor(), x + 58, yy + 52, 97, 0xC9BB9F, own ? 0 : 0.93f, 9);
                if (in) stamp(x + 18, yy + 18, 10, RED, 1);
                say(Kind.ALL[i].name, x + 62, yy + 107, 15, 0.5f, own ? INK : SOFT, 112, true);
                if (!own) say("From " + Save.from(Shore.CREATURE, i).name, x + 62, yy + 124, 12.5f, 0.5f, SOFT, 112, false);
                if (tapped && py > y0 && tap(x, yy, 124, cell - 8)) {
                    if (!own || in || picked == i) { picked = -1; show(i, save.coat[i]); }
                    else { picked = i; hear(Sound.TAP); }
                }
            }
        } else if (crewTab == 1) {
            float cell = 68, s = scrolled(Charm.COUNT * cell + 60 + bottom, y0, y1);
            ui.sheet(-14, y0 + 6 - s, 428, Charm.COUNT * cell + 56, PAPER, 1, 5);
            ui.text("Carry up to two. They work in every match.", 200, y0 + 28 - s, 14, 0.5f, SOFT, 1, false);
            for (int i = 0; i < Charm.COUNT; i++) {
                float yy = y0 + 46 + i * cell - s, m = yy + cell / 2;
                if (yy > ui.h || yy + cell < y0) continue;
                boolean own = save.owns(Shore.CHARM, i), on = save.charm[0] == i || save.charm[1] == i;
                if (i > 0) ui.dab(84, yy, 380, yy, 1.8f, INK, 0.3f, i, 1);
                if (on) ui.stroke(8, yy + 4, 384, cell - 8, 0xEFD0B2, 1, i * 0.3f, 1);
                ui.alpha = own ? 1 : 0.32f;
                charm(i, 48, m, 24);
                ui.alpha = 1;
                ui.text(Charm.NAME[i], 88, m - 11, 17, 0, INK, own ? 1 : 0.5f, true);
                say(own ? Charm.ABOUT[i] : "Brought by " + Save.from(Shore.CHARM, i).name + " at " + Shore.NAME[Save.from(Shore.CHARM, i).shore()], 88, m + 13, 13.5f, 0, SOFT, on ? 256 : 296, false);
                if (on) stamp(364, m, 12, RED, 1);
                if (tapped && py > y0 && own && tap(0, yy, 400, cell)) {
                    if (save.charm[0] == i) save.charm[0] = -1;
                    else if (save.charm[1] == i) save.charm[1] = -1;
                    else if (save.charm[0] < 0) save.charm[0] = i;
                    else if (save.charm[1] < 0) save.charm[1] = i;
                    else { save.charm[0] = save.charm[1]; save.charm[1] = i; }
                    hear(Sound.PLACE);
                    store();
                }
            }
        } else {
            float cell = 128, s = scrolled(130 + 11 * cell + 20 + bottom, y0, y1);
            for (int i = 0; i < 3; i++) {
                boolean own = save.owns(Shore.PENNANT, i);
                float x = 10 + i * 128, yy = y0 + 10 - s;
                ui.sheet(x, yy, 124, 104, own ? PAPER : 0xE2D7C0, own ? 1 : 0.75f, 4);
                ui.alpha = own ? 1 : 0.3f;
                giftPic(Shore.PENNANT, i, x + 60, yy + 40, 76);
                ui.alpha = 1;
                if (own && save.pennant == i) stamp(x + 106, yy + 18, 10, RED, 1);
                say(own ? World.PENNANT_NAME[i] : "From " + Save.from(Shore.PENNANT, i).name, x + 62, yy + 88, 13.5f, 0.5f, INK, 112, own);
                if (tapped && py > y0 && own && tap(x, yy, 124, 104)) { save.pennant = i; hear(Sound.PLACE); store(); }
            }
            for (int i = 0; i < Kind.COUNT; i++) {
                float x = 10 + i % 2 * 192, yy = y0 + 124 + i / 2 * cell - s;
                if (yy > ui.h || yy + cell < y0) continue;
                boolean own = save.owns(Shore.COAT, i);
                ui.sheet(x, yy, 188, cell - 8, PAPER, 1, 4);
                for (int c = 0; c < 2; c++) {
                    float cx = x + 50 + c * 88;
                    if (save.coat[i] == c) { ui.stroke(cx - 42, yy + 14, 86, 68, 0xEFD0B2, 1, i * 0.3f, 1); if (own) stamp(cx + 32, yy + 18, 8, RED, 1); }
                    pic(i, c, crewColor(), cx, yy + 49, 88, 0.45f, 0xC9BB9F, c == 1 && !own ? 0.9f : 0);
                    if (tapped && py > y0 && (c == 0 || own) && tap(cx - 44, yy, 88, cell - 8)) { save.coat[i] = c; hear(Sound.PLACE); store(); }
                }
                say(own ? Kind.ALL[i].name : "Gold leaf from " + Save.from(Shore.COAT, i).name, x + 94, yy + 105, 13.5f, 0.5f, own ? INK : SOFT, 172, own);
            }
        }
        pictures();
        gl.band(0, 0);
        details();
    }

    // ---- Puzzles ---------------------------------------------------------------------------------------------------------------

    private void puzzles() {
        world.shore = 6;
        backdrop();
        if (backButton()) { go(HOME); return; }
        heading("Puzzles");
        float y0 = top + 66, cell = Math.min(86, (ui.h - bottom - y0 - 10) / 9f), w = 94;
        for (int i = 0; i < Puzzle.COUNT; i++) {
            float x = 12 + i % 4 * w + w / 2, y = y0 + i / 4 * cell + cell / 2, r = cell * 0.39f;
            boolean on = save.solved[i], p = pressing(x - w / 2, y - cell / 2, w, cell);
            // Moons over the lagoon: open rings until they are solved, then filled.
            if (on) ui.circle(x, y, r * 0.93f, 0xF3E9CF, 0.96f);
            ui.enso(x, y, r, p ? 7 : 4, on ? GOLD : fg(), on ? 1 : 0.85f, i * 0.73f, drawn(i * 0.012f));
            ui.text("" + (i + 1), x, y, 21, 0.5f, on ? DARK : fg(), 1, true);
            if (tap(x - w / 2, y - cell / 2, w, cell)) { hear(Sound.TAP); startPuzzle(i); return; }
        }
    }

    void startPuzzle(int i) {
        play = new Play(this, i);
        hear(Sound.START);
        go(PLAY);
    }

    // ---- Free match -------------------------------------------------------------------------------------------------------------

    private int freeWho, freeLevel = 1, freeShore;
    private static final String[] LEVEL = {"Habit", "Easy", "Even", "Good", "Sharp", "Best"};

    private void free() {
        world.shore = freeShore;
        backdrop();
        if (backButton()) { go(HOME); return; }
        heading("Free match");
        float y = top + 86;
        panel(10, y, 380, 432);
        Shore.Keeper k = Shore.ALL[freeWho];
        arrow(34, y + 62, false, INK);
        arrow(366, y + 62, true, INK);
        if (tap(6, y + 14, 66, 96)) { freeWho = (freeWho + 47) % 48; hear(Sound.TAP); }
        if (tap(328, y + 14, 66, 96)) { freeWho = (freeWho + 1) % 48; hear(Sound.TAP); }
        ui.stroke(62, y + 16, 124, 92, shade(k), 1, k.index * 0.23f, 1);
        pic(k.line[0], 0, World.THEIRS, 122, y + 62, 118, 0.4f, 0, 0);
        ui.wrap(k.name, 194, y + 54, 20, 0, 140, INK, 1, true);
        ui.text(Shore.NAME[k.shore()], 194, y + (ui.width(k.name, 20, true) > 140 ? 104 : 80), 13.5f, 0, SOFT, 1, false);
        int hit = cards(k.line, Match.size(Shore.HAND, k.charms), World.THEIRS, y + 152, 54, 58, 0);
        ui.text("How far they think ahead", 28, y + 202, 14, 0, SOFT, 1, false);
        for (int i = 0; i < 6; i++) {
            float x = 20 + i * 60;
            choice(LEVEL[i], x, y + 216, 60, 32, freeLevel == i, 14.5f);
            if (tap(x, y + 208, 60, 46)) { freeLevel = i; hear(Sound.TAP); }
        }
        ui.text("Where", 28, y + 272, 14, 0, SOFT, 1, false);
        for (int i = 0; i < 8; i++) {
            float x = 24 + i % 2 * 177, yy = y + 286 + i / 2 * 34;
            choice(Shore.NAME[i], x, yy, 172, 31, freeShore == i, 15);
            if (tap(x, yy, 172, 34)) { freeShore = i; hear(Sound.TAP); }
        }
        y += 444;
        if (y + 88 < ui.h - bottom - 78) {
            panel(10, y, 380, 86);
            if (cards(save.line, Match.size(Shore.HAND, save.charms()), crewColor(), y + 43, 56, 64, 0) >= 0 || tap(12, y, 376, 84)) { hear(Sound.TAP); openCrew(FREE); return; }
        }
        if (act(GO, 40, ui.h - bottom - 74, 320, 64, RED)) { start(k, freeLevel, freeShore, true); return; }
        if (hit >= 0) show(k.line[hit], 0);
        details();
    }

    // ---- Settings --------------------------------------------------------------------------------------------------------------

    private void settings() {
        backdrop();
        if (backButton()) { store(); go(HOME); return; }
        heading("Settings");
        if (word("How to play", 200, ui.h - bottom - 24, 15, 0.5f, fg(), RED)) { rulesFrom = SETTINGS; go(RULES); return; }
        float y = top + 70;
        panel(10, y, 380, 432);
        String[] n = {"Effects", "Water", "Music"};
        float[] v = {save.effects, save.ambience, save.music};
        for (int i = 0; i < 3; i++) {
            float yy = y + 38 + i * 54;
            ui.text(n[i], 32, yy, 18, 0, INK, 1, true);
            ui.dab(122, yy + 1, 366, yy, 2, INK, 0.45f, i * 0.4f, 1);
            // A line of ink, as long as it is loud, with the brush resting at its end.
            if (v[i] > 0.02f) ui.stroke(116, yy - 8, 12 + 242 * v[i], 16, INK, 1, i * 0.6f + 0.2f, 1);
            boolean h = held && Math.abs(downY - yy) < 26 && downX > 95;
            ui.blot(122 + 240 * v[i], yy, h ? 23 : 18, RED, 1, i * 1.1f);
            if (h) v[i] = Math.max(0, Math.min(1, (px - 122) / 240));
        }
        save.effects = v[0]; save.ambience = v[1]; save.music = v[2];
        volumes();
        y += 186;
        ui.dab(26, y, 376, y, 2, INK, 0.35f, 0.4f, 1);
        ui.text("Opponents", 32, y + 28, 18, 0, INK, 1, true);
        String[] o = {"Gentle", "Even", "Keen"};
        for (int i = 0; i < 3; i++) {
            choice(o[i], 26 + i * 118, y + 48, 112, 36, save.opponents == i, 17);
            if (tap(26 + i * 118, y + 42, 118, 48)) { save.opponents = i; hear(Sound.TAP); }
        }
        ui.dab(26, y + 98, 376, y + 98, 2, INK, 0.35f, 0.9f, 1);
        save.coach = toggle("Coach", y + 124, save.coach);
        save.takeBack = toggle("Take back picks", y + 170, save.takeBack);
        save.ticks = toggle("Vibration", y + 216, save.ticks);
        y += 262;
        panel(10, y - 24, 380, 128);
        ui.wrap("Rockpool Rumble is an original game. No chance, no timers, no purchases, and nothing leaves this phone. The look follows gyotaku, the Japanese craft of printing fish with ink on paper.", 200, y, 13.5f, 0.5f, 344, INK, 1, false);
        ui.wrap("Lettering: Yuji Boku, Kaisei Decol and Zen Antique Soft, SIL Open Font License.", 200, y + 76, 12.5f, 0.5f, 344, SOFT, 1, false);
    }

    private boolean toggle(String s, float y, boolean on) {
        ui.text(s, 32, y, 18, 0, INK, 1, true);
        ui.enso(346, y, 14, 4.5f, INK, 0.9f, 1.7f, 1);
        if (on) ui.blot(346, y, 17, RED, 1, y * 0.01f);
        if (tap(12, y - 22, 376, 44)) { hear(Sound.TAP); tick(0.4f); return !on; }
        return on;
    }

    // ---- How to play -------------------------------------------------------------------------------------------------------------

    int rulesFrom;
    private static final String[][] RULES_TEXT = {
        {"Your hand", "You and the keeper bring creatures, and both hands lie open. You play two each round, in turn, and all your cards come back for the next."},
        {"Places", "The front row meets the enemy first. Until the battle begins you can move anyone, as often as you like. Hold a finger on anyone to read about them."},
        {"Growing", "A card on the same creature makes it grow, twice at most. Everyone stays on the sand for the whole match."},
        {"The match", "Your crew fights by itself, and everyone gets up again afterwards. The first to win three rounds wins the match. Whoever lost a round plays last in the next."},
        {"No luck", "Nothing in the game is left to chance. The same crews in the same places always end the same way."},
    };

    private void rules() {
        backdrop();
        if (backButton()) { go(rulesFrom); return; }
        heading("How to play");
        float y = top + 66;
        panel(10, y, 380, ui.h - bottom - y - 4);
        float room = (ui.h - bottom - y - 28) / 5;
        int[] who = {Kind.SEAHORSE, Kind.CRAB, Kind.TURTLE, Kind.PUFFER, Kind.OCTOPUS};
        for (int i = 0; i < 5; i++) {
            float yy = y + 14 + i * room;
            if (i > 0) ui.dab(110, yy - 2, 372, yy - 2, 1.8f, INK, 0.3f, i, 1);
            ui.stroke(16, yy + 8, 88, Math.min(80, room - 16), shade(Shore.ALL[i]), 1, i * 0.4f, drawn(i * 0.06f));
            pic(who[i], crewColor(), 58, yy + Math.min(48, room / 2), 92);
            ui.text(RULES_TEXT[i][0], 112, yy + 16, 18, 0, INK, 1, true);
            ui.wrap(RULES_TEXT[i][1], 112, yy + 39, Math.min(13.8f, room * 0.115f), 0, 264, SOFT, 1, false);
        }
    }
}
