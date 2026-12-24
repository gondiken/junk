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
    static final int INK = 0x17343F, SOFT = 0x5F7F88, PAPER = 0xFFFBF2, SAND = 0xF1E7D3, TEAL = 0x1F8A8C, CORAL = 0xF26B4A, GOLD = 0xE9A93A, MIST = 0xDCE9E6;

    static final int HOME = 0, JOURNEY = 1, KEEPER = 2, CREW = 3, PUZZLES = 4, FREE = 5, SETTINGS = 6, PLAY = 7, RULES = 8;

    final Platform os;
    public final Sound sound = new Sound();
    final Save save = new Save();
    final Ui ui;
    private final Ui.Font font;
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

    public App(Platform os, byte[] fontFile) {
        this.os = os;
        font = new Ui.Font(fontFile);
        ui = new Ui(font);
        save.read(os.load());
        volumes();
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
        world = new World(g, font);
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
    }
    private final ArrayList<Pic> pics = new ArrayList<Pic>();

    int crewColor() { return World.PENNANT[save.pennant]; }

    /** Queues a creature picture; it appears above everything drawn so far once pictures() is called. */
    void pic(int k, int coat, int crew, float x, float y, float size, float yaw, int shade, float shadeK) {
        if (y + ui.dy < -size || y + ui.dy > ui.h + size) return;
        Pic p = new Pic();
        p.k = k; p.coat = coat; p.crew = crew; p.x = x + ui.dx; p.y = y + ui.dy; p.size = size; p.yaw = yaw; p.t = time + k * 1.7f; p.attack = 9;
        p.shade = shade; p.shadeK = shadeK;
        pics.add(p);
    }

    void pic(int k, int crew, float x, float y, float size) { pic(k, crew == World.THEIRS ? 0 : save.coat[k], crew, x, y, size, 0.45f, 0, 0); }

    void pictures() {
        ui.flush(gl, world.sh);
        if (pics.isEmpty()) return;
        float s = ui.scale();
        world.beginPortraits();
        for (Pic p : pics) world.portrait(p.k, p.coat, p.crew, p.x * s, p.y * s, p.size * s, ph, p.yaw, p.t, p.attack, p.shade, p.shadeK);
        world.endPortraits(pw, ph);
        pics.clear();
    }

    boolean button(String s, float x, float y, float w, float h, int color, int text) {
        boolean p = pressing(x, y, w, h);
        float k = p ? 2 : 0;
        int dark = (color >> 16 & 255) * 4 / 5 << 16 | (color >> 8 & 255) * 4 / 5 << 8 | (color & 255) * 4 / 5;
        ui.shadow(x, y + 2, w, h, h / 2, 0.2f);
        ui.rect(x, y + 2, w, h - 2, h / 2, dark, 1);
        ui.rect(x, y + k * 1.5f, w, h - 5, h / 2, color, 1);
        y += k * 1.5f - 2;
        ui.text(s, x + w / 2, y + h / 2, Math.min(20, h * 0.4f), 0.5f, text, 1, true);
        if (tap(x, y - 4, w, h + 8)) { hear(Sound.TAP); tick(0.3f); return true; }
        return false;
    }

    void panel(float x, float y, float w, float h, float r) {
        ui.shadow(x, y, w, h, r, 0.18f);
        ui.rect(x, y, w, h, r, PAPER, 1);
    }

    /** A tappable paper card. */
    boolean card(float x, float y, float w, float h, float r, int color) {
        boolean p = pressing(x, y, w, h);
        ui.shadow(x, y, w, h, r, p ? 0.06f : 0.14f);
        ui.rect(x, y, w, h, r, color, 1);
        if (p) ui.rect(x, y, w, h, r, INK, 0.05f);
        if (tap(x, y, w, h)) { hear(Sound.TAP); tick(0.25f); return true; }
        return false;
    }

    boolean backButton() {
        float y = top + 2;
        ui.shadow(14, y, 42, 42, 21, 0.15f);
        ui.circle(35, y + 21, 21, PAPER, 1);
        ui.line(38, y + 13, 30, y + 21, 3.4f, INK, 1);
        ui.line(30, y + 21, 38, y + 29, 3.4f, INK, 1);
        if (tap(4, y - 8, 62, 58)) { hear(Sound.BACK); return true; }
        return false;
    }

    void heading(String s) { ui.text(s, 200, top + 23, 23, 0.5f, 0xFFFFFF, 1, true); }

    void check(float x, float y, float r, int c) {
        ui.circle(x, y, r, c, 1);
        ui.line(x - r * 0.42f, y + r * 0.03f, x - r * 0.1f, y + r * 0.36f, r * 0.24f, 0xFFFFFF, 1);
        ui.line(x - r * 0.1f, y + r * 0.36f, x + r * 0.46f, y - r * 0.32f, r * 0.24f, 0xFFFFFF, 1);
    }

    void pearl(float x, float y, float r, boolean on) {
        if (!on) { ui.circle(x, y, r * 0.86f, INK, 0.10f); return; }
        ui.circle(x, y, r * 1.08f, 0xC98A2C, 1);
        ui.circle(x, y, r * 0.94f, 0xF7C04F, 1);
        ui.circle(x + r * 0.06f, y + r * 0.08f, r * 0.7f, 0xFFDC8C, 1);
        ui.circle(x - r * 0.3f, y - r * 0.32f, r * 0.24f, 0xFFFFFF, 1);
    }

    /** A small drawing for each keepsake. */
    void charm(int c, float x, float y, float r) {
        ui.circle(x, y, r, 0xCFE4DF, 1);
        float q = r / 20;
        switch (c) {
            case Charm.PEBBLE: ui.rect(x - 12 * q, y - 7 * q, 24 * q, 15 * q, 8 * q, 0x7D8E99, 1); ui.rect(x - 7 * q, y - 4 * q, 9 * q, 4 * q, 2 * q, 0xFFFFFF, 0.5f); break;
            case Charm.HOOK: ui.ring(x + 1 * q, y + 4 * q, 8 * q, 3 * q, 0x5C6B78, 1); ui.rect(x - 9 * q, y - 5 * q, 10 * q, 8 * q, 0, 0xCFE4DF, 1); ui.line(x + 7.5f * q, y + 3 * q, x + 7.5f * q, y - 11 * q, 3 * q, 0x5C6B78, 1); ui.line(x - 5.5f * q, y + 4 * q, x - 3 * q, y + 0, 2.6f * q, 0x5C6B78, 1); break;
            case Charm.GLASS: ui.line(x - 5 * q, y + 4 * q, x + 5 * q, y - 4 * q, 15 * q, 0x4DB89A, 0.9f); ui.line(x - 5 * q, y, x + 1 * q, y - 5 * q, 3 * q, 0xFFFFFF, 0.6f); break;
            case Charm.BELL: ui.rect(x - 8 * q, y - 10 * q, 16 * q, 18 * q, 8 * q, 0xD9A441, 1); ui.rect(x - 11 * q, y + 4 * q, 22 * q, 5 * q, 2.5f * q, 0xB9842E, 1); ui.circle(x, y + 11 * q, 3 * q, 0x7A5520, 1); break;
            case Charm.SPOON: ui.line(x + 2 * q, y, x + 10 * q, y + 10 * q, 3.4f * q, 0x8FA0AB, 1); ui.line(x - 6 * q, y - 8 * q, x - 2 * q, y - 4 * q, 12 * q, 0xA9B8C2, 1); break;
            case Charm.CORK: ui.rect(x - 8 * q, y - 9 * q, 16 * q, 19 * q, 4 * q, 0xC99B68, 1); ui.rect(x - 8 * q, y - 9 * q, 16 * q, 6 * q, 3 * q, 0xE3BE8E, 1); ui.circle(x - 2 * q, y + 3 * q, 1.4f * q, 0x8F653C, 1); ui.circle(x + 4 * q, y + 6 * q, 1.2f * q, 0x8F653C, 1); break;
            case Charm.BUTTON: ui.circle(x, y, 12 * q, 0xD9A441, 1); ui.ring(x, y, 9.5f * q, 1.6f * q, 0xA97725, 1); for (int i = 0; i < 4; i++) ui.circle(x + (i % 2 * 6 - 3) * q, y + (i / 2 * 6 - 3) * q, 1.7f * q, 0x7A5520, 1); break;
            case Charm.BOTTLE: ui.rect(x - 7 * q, y - 5 * q, 14 * q, 17 * q, 5 * q, 0x5FB6A6, 1); ui.rect(x - 3 * q, y - 12 * q, 6 * q, 9 * q, 2 * q, 0x5FB6A6, 1); ui.rect(x - 4 * q, y - 1 * q, 8 * q, 10 * q, 1.5f * q, 0xFFF3D6, 1); ui.rect(x - 3 * q, y - 14 * q, 6 * q, 4 * q, 1.5f * q, 0xC99B68, 1); break;
            case Charm.ANCHOR: ui.line(x, y - 6 * q, x, y + 10 * q, 3 * q, 0x3E5566, 1); ui.ring(x, y - 9 * q, 4 * q, 2 * q, 0x3E5566, 1); ui.line(x - 5 * q, y - 3 * q, x + 5 * q, y - 3 * q, 2.6f * q, 0x3E5566, 1); ui.line(x - 9 * q, y + 4 * q, x, y + 10 * q, 3 * q, 0x3E5566, 1); ui.line(x + 9 * q, y + 4 * q, x, y + 10 * q, 3 * q, 0x3E5566, 1); break;
            case Charm.TABLE: ui.rect(x - 9 * q, y - 11 * q, 18 * q, 22 * q, 2.5f * q, 0xFFFDF5, 1); for (int i = 0; i < 4; i++) ui.line(x - 5 * q, y + (i * 5 - 7) * q, x + (i % 2 == 0 ? 5 : 2) * q, y + (i * 5 - 7) * q, 1.7f * q, i == 0 ? CORAL : 0x7FA3AB, 1); break;
            case Charm.NET: for (int i = -1; i <= 1; i++) { ui.line(x + (i * 7 - 6) * q, y - 9 * q, x + (i * 7 + 6) * q, y + 9 * q, 1.8f * q, 0xA57B4B, 1); ui.line(x + (i * 7 + 6) * q, y - 9 * q, x + (i * 7 - 6) * q, y + 9 * q, 1.8f * q, 0xA57B4B, 1); } break;
            default: ui.soft(x - 9 * q, y - 9 * q, 18 * q, 18 * q, 9 * q, 0xFFE9A8, 1, 5 * q); ui.rect(x - 7 * q, y - 9 * q, 14 * q, 17 * q, 7 * q, 0xF6C65B, 1); ui.line(x - 3 * q, y - 6 * q, x - 4 * q, y + 4 * q, 1.4f * q, 0xFFFFFF, 0.8f); ui.line(x + 3 * q, y - 6 * q, x + 4 * q, y + 4 * q, 1.4f * q, 0xFFFFFF, 0.8f); ui.rect(x - 5 * q, y + 7 * q, 10 * q, 4 * q, 2 * q, 0xB9842E, 1);
        }
    }

    static String giftName(int gift, int id) {
        return gift == Shore.CREATURE ? Kind.ALL[id].name : gift == Shore.CHARM ? Charm.NAME[id] : gift == Shore.COAT ? "New look: " + Kind.ALL[id].name : World.PENNANT_NAME[id];
    }

    static String giftAbout(int gift, int id) {
        return gift == Shore.CREATURE ? Kind.ALL[id].about : gift == Shore.CHARM ? Charm.ABOUT[id] : gift == Shore.COAT ? "Other colours for the same creature. Change them under Crew." : "Another colour for your side. Change it under Crew.";
    }

    void giftPic(int gift, int id, float x, float y, float size) {
        if (gift == Shore.CREATURE) pic(id, 0, crewColor(), x, y, size, 0.45f, 0, 0);
        else if (gift == Shore.COAT) pic(id, 1, crewColor(), x, y, size, 0.45f, 0, 0);
        else if (gift == Shore.CHARM) charm(id, x, y, size * 0.42f);
        else {
            int c = World.PENNANT[id];
            ui.line(x - size * 0.22f, y - size * 0.36f, x - size * 0.22f, y + size * 0.38f, size * 0.06f, 0x8A6A4A, 1);
            for (int i = 0; i < 9; i++) ui.line(x - size * 0.17f, y - size * 0.3f + i * size * 0.022f, x + size * (0.34f - Math.abs(i - 4) * 0.085f), y - size * 0.3f + i * size * 0.022f + size * 0.05f, size * 0.05f, c, 1);
        }
    }

    // ---- Frame -----------------------------------------------------------------------------------------------------------

    public void frame(float step, double when) {
        dt = Math.min(step, 0.1f);
        time += dt;
        sound.master = 1;
        world.time = time;
        input();
        fade = Math.max(0, fade - dt * 4.5f);
        ui.begin(pw, ph);
        gl.viewport(0, 0, pw, ph);
        gl.clear(0.1f, 0.4f, 0.45f);
        live = true;
        switch (screen) {
            case HOME: home(); break;
            case JOURNEY: journey(); break;
            case KEEPER: keeper(); break;
            case CREW: crew(); break;
            case PUZZLES: puzzles(); break;
            case FREE: free(); break;
            case SETTINGS: settings(); break;
            case RULES: rules(); break;
            default: play.frame(dt);
        }
        pictures();
        if (fade > 0) {
            ui.rect(-10, -10, 420, ui.h + 20, 0, Look.ALL[world.shore].low, fade * fade);
            ui.flush(gl, world.sh);
        }
    }

    Gl gl() { return gl; }

    void go(int s) {
        screen = s;
        fade = 1;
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
        Look l = Look.ALL[world.shore];
        world.backdrop(l.top, l.low, pw / (float) ph);
        sound.place = world.shore;
    }

    // ---- Home ------------------------------------------------------------------------------------------------------------

    private static final int[] CAST = {Kind.CRAB, Kind.TURTLE, Kind.JELLY, Kind.PUFFER, Kind.STAR, Kind.OCTOPUS, Kind.SEAHORSE};
    private final Creatures.State idle = new Creatures.State();

    /** A shore seen from low down, with a few creatures going about their day. */
    private void creature(int k, int coat, int crew, float x, float z, float yaw, float size) {
        world.rig.begin(x, Creatures.HOVER[k] * size, z, yaw, size, size, size);
        Creatures.pose(world.rig, k, idle);
        world.add(k, coat, crew, 0, 0, 1);
    }

    private void scene(int shore, float y0, float y1, boolean cast) {
        world.shore = shore;
        sound.place = shore;
        float aspect = pw / (float) ph;
        world.cam.shift = 1 - (y0 + y1) / ui.h;
        world.cam.look((float) Math.sin(time * 0.11) * 0.35f, 0.4f, 0.4f, 19.5f, 0.62f, (float) Math.sin(time * 0.09) * 0.06f, 0.42f, aspect);
        world.floor();
        if (cast) {
            for (int i = 0; i < CAST.length; i++) {
                int k = CAST[i];
                // Each one follows its own slow loop around the big crab in the middle.
                float a = time * (0.10f + 0.013f * i) * (i % 2 == 0 ? 1 : -1) + i * 1.05f, x = 0, z = 1.6f, yaw = 0.25f * (float) Math.sin(time * 0.6f), size = 1.7f;
                if (i > 0) {
                    float rx = 2.7f + (i % 3) * 0.25f, rz = 2.4f + (i % 2) * 1.0f, dir = i % 2 == 0 ? 1 : -1;
                    x = (float) Math.cos(a) * rx;
                    z = (float) Math.sin(a) * rz - 1.6f;
                    yaw = (float) Math.atan2(-Math.sin(a) * rx * dir, Math.cos(a) * rz * dir);
                    size = 1.15f;
                }
                idle.t = time + i * 2.3f;
                idle.move = i == 0 ? 0 : 0.7f;
                idle.walk = i == 0 ? 0 : time * 0.33f;
                idle.attack = i == 0 ? time % 7.5f : 9;
                creature(k, save.coat[k], crewColor(), x, z, yaw, size);
            }
        } else {
            // The six keepers' own favourites, waiting around the pool.
            for (int i = 0; i < 6; i++) {
                int k = Shore.ALL[shore * 6 + i].line[0];
                idle.t = time + i * 2.3f;
                idle.move = idle.walk = 0;
                idle.attack = (time + i * 1.9f) % 11;
                creature(k, 0, World.THEIRS, (i % 3 - 1) * 2.45f + (i / 3) * 0.7f - 0.35f, i / 3 * 2.7f - 2.0f, 0.3f * (float) Math.sin(time * 0.5f + i * 2), 1.2f);
            }
        }
        world.shadows();
        world.bodies();
        for (int i = 0; i < 26; i++) {
            float s = i * 0.618f % 1, y = (time * (0.25f + s * 0.3f) + i * 1.37f) % 7;
            world.sprite((i * 2.39f % 1 - 0.5f) * 11 + (float) Math.sin(time + i) * 0.15f, y, (i * 0.71f % 1 - 0.5f) * 12, 0.04f + s * 0.07f, 0xFFFFFF, 0.55f * Math.min(1, (7 - y) * 0.5f), 1);
        }
        world.sprites();
    }

    void logo(float x, float y, float size) {
        String s = "Tidefolk";
        float w = ui.width(s, size, true), at = x - w / 2;
        for (int pass = 0; pass < 2; pass++) {
            float cx = at;
            for (int i = 0; i < s.length(); i++) {
                String c = s.substring(i, i + 1);
                float dy = (float) Math.sin(i * 0.95f + time * 1.1f) * size * 0.035f;
                // The dot of the i is a pearl that sits above the letter.
                if (pass == 0) ui.text(c, cx, y + dy + size * 0.07f, size, 0, 0x0F4A58, 0.5f, true);
                else ui.text(c, cx, y + dy, size, 0, 0xFFFFFF, 1, true);
                cx += ui.width(c, size, true);
            }
        }
        for (int i = 0; i < 26; i++) {
            float a = i / 26f, b = (i + 1) / 26f;
            ui.line(at + a * w, y + size * 0.62f + wave(a) * size, at + b * w, y + size * 0.62f + wave(b) * size, size * 0.075f, 0xFFB48F, 1);
        }
    }

    private float wave(float a) { return (float) Math.sin(a * 19 - time * 1.4f) * 0.045f; }

    private void home() {
        Shore.Keeper n = save.next();
        scene(n == null ? (int) (time / 40) % 8 : n.shore(), top + 60, ui.h - 300, true);
        ui.soft(-60, -80, 520, top + 200, 80, Look.ALL[world.shore].low, 0.55f, 70);
        logo(200, top + 66, 68);
        float y = ui.h - bottom - 268;
        panel(12, y, 376, 256, 30);
        boolean resume = !save.resume.isEmpty();
        String s = resume ? "Continue match" : n == null ? "Journey" : "Play";
        if (button(s, 32, y + 20, 336, 62, CORAL, 0xFFFFFF)) {
            if (resume) resume();
            else if (n == null) go(JOURNEY);
            else { chosen = n; go(KEEPER); }
            return;
        }
        ui.text(resume ? "You left in the middle of one." : n == null ? "Every keeper has been met." : "Next: " + n.name + ", " + Shore.NAME[n.shore()], 200, y + 97, 14, 0.5f, SOFT, 1, false);
        int solved = 0;
        for (boolean b : save.solved) if (b) solved++;
        String[] t = {"Journey", "Crew", "Puzzles", "Free match"};
        for (int i = 0; i < 4; i++) {
            float bx = 32 + i % 2 * 172, by = y + 114 + i / 2 * 56;
            if (card(bx, by, 164, 48, 24, SAND)) {
                if (i == 0) { page = n == null ? 0 : n.shore(); go(JOURNEY); }
                if (i == 1) openCrew(HOME);
                if (i == 2) go(PUZZLES);
                if (i == 3) go(FREE);
            }
            ui.text(t[i], bx + 82, by + 24, 16.5f, 0.5f, INK, 1, true);
        }
        if (tap(40, y + 224, 160, 32)) { hear(Sound.TAP); go(SETTINGS); }
        if (tap(200, y + 224, 160, 32)) { hear(Sound.TAP); rulesFrom = HOME; go(RULES); }
        ui.text("Settings", 114, y + 239, 14.5f, 0.5f, TEAL, 1, true);
        ui.text("How to play", 286, y + 239, 14.5f, 0.5f, TEAL, 1, true);
    }

    private void resume() {
        try {
            String[] p = save.resume.split("\\|", -1);
            int[] h = Save.ints(p[0]);
            Play q = new Play(this, Shore.ALL[h[0]], h[1], h[2], h[3] == 1, Save.ints(p[1]));
            q.m.read(p[2]);
            q.resumed();
            play = q;
            go(PLAY);
        } catch (RuntimeException e) {
            save.resume = "";
            store();
        }
    }

    // ---- Journey ---------------------------------------------------------------------------------------------------------

    private int page;
    Shore.Keeper chosen = Shore.ALL[0];

    private void journey() {
        float split = Math.max(top + 150, ui.h - bottom - 474);
        scene(page, top + 40, split + 30, false);
        ui.soft(-60, -60, 520, top + 130, 60, Look.ALL[page].low, 0.6f, 50);
        if (backButton()) { go(HOME); return; }
        boolean open = save.open(page);
        heading(Shore.NAME[page]);
        ui.text(Shore.ABOUT[page], 200, top + 54, 14, 0.5f, 0xFFFFFF, 0.95f, false);
        float dy = split - 24;
        for (int i = 0; i < Shore.COUNT; i++) {
            boolean me = i == page;
            ui.circle(200 + (i - 3.5f) * 17, dy, me ? 5.5f : 3.8f, 0xFFFFFF, me ? 1 : save.open(i) ? 0.65f : 0.3f);
        }
        int turn = 0;
        if (page > 0) { arrow(38, dy, false); if (tap(8, dy - 30, 70, 60)) turn = -1; }
        if (page < 7) { arrow(362, dy, true); if (tap(322, dy - 30, 70, 60)) turn = 1; }
        if (flick < 0 && page < 7) turn = 1;
        if (flick > 0 && page > 0) turn = -1;
        panel(0, split, 400, ui.h - split + 40, 30);
        float h = (ui.h - bottom - split - 18) / 6;
        for (int i = 0; i < 6; i++) {
            Shore.Keeper k = Shore.ALL[page * 6 + i];
            float y = split + 14 + i * h;
            boolean won = save.beaten[k.index];
            if (open && card(14, y, 372, h - 8, 20, SAND)) { chosen = k; go(KEEPER); return; }
            if (!open) ui.rect(14, y, 372, h - 8, 20, SAND, 0.6f);
            float m = y + (h - 8) / 2;
            ui.circle(50, m, 25, shade(k), open ? 1 : 0.4f);
            pic(k.line[0], 0, World.THEIRS, 50, m - 1, 52, 0.4f, SAND, open ? 0 : 0.6f);
            ui.text(k.name, 88, m - 10, 17, 0, INK, open ? 1 : 0.5f, true);
            ui.text(won ? "Brought you: " + giftName(k.gift, k.giftId).replace("New look: ", "look for ") : "Brings: " + giftName(k.gift, k.giftId).replace("New look: ", "look for "), 88, m + 11, 13, 0, won ? TEAL : SOFT, open ? 1 : 0.5f, false);
            if (won) check(360, m, 11, TEAL);
            else if (open) { ui.line(356, m - 6, 362, m, 2.6f, SOFT, 1); ui.line(362, m, 356, m + 6, 2.6f, SOFT, 1); }
        }
        if (!open) {
            pictures();
            ui.shadow(50, split + 150, 300, 84, 26, 0.2f);
            ui.rect(50, split + 150, 300, 84, 26, PAPER, 1);
            int need = Shore.TO_OPEN - save.wins(page - 1);
            ui.text("The tide is still high here", 200, split + 178, 17, 0.5f, INK, 1, true);
            ui.text("Win " + need + " more at " + Shore.NAME[page - 1], 200, split + 204, 14, 0.5f, SOFT, 1, false);
        }
        if (turn != 0) { page += turn; hear(Sound.SWISH); fade = 0.8f; }
    }

    private void arrow(float x, float y, boolean right) {
        float s = right ? 1 : -1;
        ui.circle(x, y, 18, PAPER, 0.95f);
        ui.line(x - 3 * s, y - 7, x + 4 * s, y, 3, INK, 1);
        ui.line(x + 4 * s, y, x - 3 * s, y + 7, 3, INK, 1);
    }

    static int shade(Shore.Keeper k) {
        int[] c = {0xBFE3DD, 0xFAD6C0, 0xD9D2F3, 0xF7E3AE, 0xC9DDF4, 0xF5CBD6};
        return c[(k.index * 5 + k.shore()) % 6];
    }

    /** Six cards in a row, the first three marked as the ones on offer. */
    private void lineRow(int[] line, int crew, float y, float size, int window) {
        float gap = 372f / 6;
        ui.rect(14, y - size / 2 - 5, gap * window - 2, size + 10, 18, crew == World.THEIRS ? 0xD5E0F7 : 0xFBDDCF, 1);
        for (int i = 0; i < 6; i++) {
            float x = 14 + gap * (i + 0.5f) - (i < window ? 1 : -1);
            ui.circle(x, y, size / 2, i < window ? PAPER : SAND, 1);
            pic(line[i], crew, x, y - 1, size * 1.02f);
        }
    }

    private void keeper() {
        Shore.Keeper k = chosen;
        world.shore = k.shore();
        backdrop();
        if (backButton()) { page = k.shore(); go(JOURNEY); return; }
        heading(k.name);
        float y = top + 64, h = ui.h - bottom - 86 - y, gap = Math.max(0, Math.min(34, (h - 430 - 40 * k.charms.length) / 5));
        panel(12, y, 376, Math.min(h, 384 + 40 * k.charms.length + gap * 4.2f), 28);
        y += 18 + gap / 2;
        ui.circle(62, y + 32, 34, shade(k), 1);
        pic(k.line[0], 0, World.THEIRS, 62, y + 31, 72, 0.35f, 0, 0);
        ui.wrap("\u201c" + k.says + "\u201d", 110, y + 22, 16, 0, 262, INK, 1, false);
        y += 84 + gap;
        ui.text(k.name + (k.name.endsWith("s") ? "\u2019" : "\u2019s") + " line", 26, y, 14, 0, SOFT, 1, true);
        lineRow(k.line, World.THEIRS, y + 40, 50, has(k.charms, Charm.BOTTLE) ? 4 : 3);
        for (int i = 0; i < 6; i++) if (tap(14 + 62 * i, y + 12, 62, 60)) { detail = k.line[i]; detailCoat = 0; hear(Sound.TAP); }
        y += 84 + gap * 0.6f;
        for (int c : k.charms) {
            charm(c, 38, y + 8, 15);
            ui.text(Charm.NAME[c], 62, y, 14, 0, INK, 1, true);
            ui.text(Charm.ABOUT[c], 62, y + 17, 12, 0, SOFT, 1, false);
            y += 40;
        }
        y += 6 + gap;
        ui.text("Your line", 26, y, 14, 0, SOFT, 1, true);
        ui.text("Change", 374, y, 14, 1, TEAL, 1, true);
        if (tap(290, y - 18, 100, 34) || tap(14, y + 10, 372, 62)) { hear(Sound.TAP); openCrew(KEEPER); return; }
        lineRow(save.line, crewColor(), y + 40, 50, has(save.charms(), Charm.BOTTLE) ? 4 : 3);
        y += 84 + gap;
        boolean won = save.beaten[k.index];
        ui.rect(24, y, 352, 80, 20, won ? MIST : 0xFCEBC4, 1);
        giftPic(k.gift, k.giftId, 62, y + 37, 60);
        ui.text(won ? "Already yours" : "A first win brings", 102, y + 15, 12.5f, 0, SOFT, 1, true);
        ui.text(giftName(k.gift, k.giftId), 102, y + 33, 16, 0, INK, 1, true);
        ui.wrap(giftAbout(k.gift, k.giftId), 102, y + 51, 11.5f, 0, 268, SOFT, 1, false);
        if (button("Start", 40, ui.h - bottom - 72, 320, 60, CORAL, 0xFFFFFF)) start(k, level(k), k.shore(), false);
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

    /** A sheet about one creature, over whatever screen asked for it. */
    void details() {
        if (detail < 0) return;
        pictures();
        live = true;
        Kind k = Kind.ALL[detail];
        ui.rect(-10, -10, 420, ui.h + 20, 0, 0x0E2D38, 0.55f);
        float h = 430, y = (ui.h - h) / 2;
        panel(26, y, 348, h, 30);
        ui.circle(200, y + 92, 74, MIST, 1);
        pic(detail, detailCoat, crewColor(), 200, y + 90, 156, 0.4f + (float) Math.sin(time * 0.7f) * 0.6f, 0, 0);
        ui.text(k.name, 200, y + 190, 24, 0.5f, INK, 1, true);
        ui.text(k.role + (k.count > 1 ? "  \u00b7  comes as " + k.count : ""), 200, y + 214, 14, 0.5f, TEAL, 1, true);
        ui.wrap(k.about, 200, y + 242, 15, 0.5f, 300, INK, 1, false);
        ui.wrap(k.tip, 200, y + 284, 13.5f, 0.5f, 300, SOFT, 1, false);
        String[] n = {"Health", "Damage", "Speed", "Reach"};
        float[] v = {(k.hp + (k.id == Kind.HERMIT ? 220 : 0)) * k.count / 1500f, k.damage * k.count / k.period / 160f, k.speed / 2.5f, k.damage == 0 ? 0 : (k.range + 0.4f) / 7};
        for (int i = 0; i < 4; i++) {
            float yy = y + 326 + i * 19;
            ui.text(n[i], 64, yy, 13, 0, SOFT, 1, false);
            ui.rect(134, yy - 3.5f, 196, 7, 3.5f, MIST, 1);
            if (v[i] > 0.01f) ui.rect(134, yy - 3.5f, 196 * Math.min(1, v[i]), 7, 3.5f, TEAL, 1);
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

    private void crew() {
        backdrop();
        if (backButton()) { store(); go(crewFrom); return; }
        heading("Your crew");
        if (detail >= 0) live = false;
        float y = top + 60;
        panel(8, y, 384, 128, 24);
        int window = has(save.charms(), Charm.BOTTLE) ? 4 : 3;
        ui.text(picked >= 0 ? "Tap a place for the " + Kind.ALL[picked].name : "The first " + (window == 3 ? "three" : "four") + " are on offer when a match begins.", 200, y + 18, 13, 0.5f, picked >= 0 ? CORAL : SOFT, 1, picked >= 0);
        float gap = 62, ly = y + 66;
        ui.rect(14, ly - 34, gap * window - 2, 84, 18, 0xFBDDCF, 1);
        // Dragging along the line changes the order.
        if (live && held && dragged && pull < 0 && downY > ly - 36 && downY < ly + 50) { pull = Math.max(0, Math.min(5, (int) ((downX - 14) / gap))); hear(Sound.LIFT); }
        if (pull >= 0) {
            int to = Math.max(0, Math.min(5, (int) ((px - 14) / gap)));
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
        for (int i = 0; i < 6; i++) {
            float x = 14 + gap * (i + 0.5f) - (i < window ? 1 : -1);
            int k = save.line[i];
            ui.circle(x, ly, 27, picked >= 0 ? 0xFFF1D6 : i < window ? PAPER : SAND, 1);
            if (picked >= 0) ui.ring(x, ly, 28, 2, CORAL, 0.6f + 0.3f * (float) Math.sin(time * 5));
            pic(k, crewColor(), pull == i ? px : x, pull == i ? ly - 8 : ly - 1, pull == i ? 66 : 56);
            String nm = Kind.ALL[k].name;
            ui.text(nm.indexOf(' ') > 0 ? nm.substring(nm.lastIndexOf(' ') + 1) : nm, x, ly + 38, 10.5f, 0.5f, INK, 1, false);
            if (tap(14 + gap * i, ly - 34, gap, 84)) {
                if (picked >= 0) { save.line[i] = picked; picked = -1; hear(Sound.PLACE); tick(0.5f); store(); }
                else { detail = k; detailCoat = save.coat[k]; hear(Sound.TAP); }
            }
        }
        y += 138;
        String[] t = {"Creatures", "Keepsakes", "Looks"};
        ui.rect(20, y, 360, 40, 20, PAPER, 0.9f);
        for (int i = 0; i < 3; i++) {
            if (crewTab == i) ui.rect(23 + i * 119, y + 3, 116, 34, 17, TEAL, 1);
            ui.text(t[i], 81 + i * 119, y + 20, 14.5f, 0.5f, crewTab == i ? 0xFFFFFF : INK, 1, true);
            if (tap(20 + i * 119, y, 119, 40)) { crewTab = i; scroll = scrollV = 0; picked = -1; hear(Sound.TAP); }
        }
        y += 50;
        panel(0, y, 400, ui.h - y + 40, 28);
        float y0 = y + 4, y1 = ui.h;
        // Only the list itself may draw below this line.
        pictures();
        gl.band(0, Math.round(ph - y0 * ui.scale()));
        if (crewTab == 0) {
            float rows = 7, cell = 126, s = scrolled(rows * cell + 24 + bottom, y0, y1);
            for (int i = 0; i < Kind.COUNT; i++) {
                float x = 12 + i % 3 * 126, yy = y0 + 10 + i / 3 * cell - s;
                if (yy > ui.h || yy + cell < y0) continue;
                boolean own = save.owns(Shore.CREATURE, i), in = has(save.line, i);
                ui.rect(x, yy, 120, cell - 8, 20, picked == i ? 0xFFE3D6 : SAND, own ? 1 : 0.55f);
                if (picked == i) ui.ring2(x, yy, 120, cell - 8, 20, 2.4f, CORAL);
                pic(i, save.coat[i], crewColor(), x + 60, yy + 46, 82, 0.45f, SAND, own ? 0 : 0.82f);
                ui.text(Kind.ALL[i].name, x + 60, yy + 92, 12.5f, 0.5f, INK, own ? 1 : 0.55f, true);
                ui.text(own ? in ? "In your line" : Kind.ALL[i].role : "From " + Save.from(Shore.CREATURE, i).name, x + 60, yy + 107, 11, 0.5f, in ? TEAL : SOFT, 1, false);
                if (tapped && py > y0 && tap(x, yy, 120, cell - 8)) {
                    hear(Sound.TAP);
                    if (!own || in || picked == i) { picked = -1; detail = i; detailCoat = save.coat[i]; }
                    else picked = i;
                }
            }
        } else if (crewTab == 1) {
            float cell = 62, s = scrolled(Charm.COUNT * cell + 60 + bottom, y0, y1);
            ui.text("Carry up to two. They work in every match.", 200, y0 + 20 - s, 13, 0.5f, SOFT, 1, false);
            for (int i = 0; i < Charm.COUNT; i++) {
                float yy = y0 + 38 + i * cell - s;
                if (yy > ui.h || yy + cell < y0) continue;
                boolean own = save.owns(Shore.CHARM, i), on = save.charm[0] == i || save.charm[1] == i;
                ui.rect(12, yy, 376, cell - 8, 18, on ? 0xD3EBE4 : SAND, own ? 1 : 0.55f);
                ui.alpha = own ? 1 : 0.4f;
                charm(i, 42, yy + 27, 19);
                ui.text(Charm.NAME[i], 72, yy + 18, 15, 0, INK, 1, true);
                ui.alpha = 1;
                ui.text(own ? Charm.ABOUT[i] : "Brought by " + Save.from(Shore.CHARM, i).name + " at " + Shore.NAME[Save.from(Shore.CHARM, i).shore()], 72, yy + 37, 11.5f, 0, SOFT, 1, false);
                if (on) check(366, yy + 17, 10, TEAL);
                if (tapped && py > y0 && own && tap(12, yy, 376, cell - 8)) {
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
            float cell = 116, s = scrolled(100 + 11 * cell + 20 + bottom, y0, y1);
            for (int i = 0; i < 3; i++) {
                boolean own = save.owns(Shore.PENNANT, i);
                float x = 12 + i * 126, yy = y0 + 10 - s;
                ui.rect(x, yy, 120, 80, 20, save.pennant == i ? 0xD3EBE4 : SAND, own ? 1 : 0.55f);
                ui.alpha = own ? 1 : 0.35f;
                giftPic(Shore.PENNANT, i, x + 64, yy + 32, 50);
                ui.alpha = 1;
                ui.text(own ? World.PENNANT_NAME[i] : "From " + Save.from(Shore.PENNANT, i).name, x + 60, yy + 66, 11, 0.5f, INK, 1, false);
                if (tapped && py > y0 && own && tap(x, yy, 120, 80)) { save.pennant = i; hear(Sound.PLACE); store(); }
            }
            for (int i = 0; i < Kind.COUNT; i++) {
                float x = 12 + i % 2 * 190, yy = y0 + 100 + i / 2 * cell - s;
                if (yy > ui.h || yy + cell < y0) continue;
                boolean own = save.owns(Shore.COAT, i);
                ui.rect(x, yy, 186, cell - 8, 20, SAND, 1);
                for (int c = 0; c < 2; c++) {
                    float cx = x + 50 + c * 86;
                    if (save.coat[i] == c) { ui.circle(cx, yy + 42, 38, 0xD3EBE4, 1); ui.ring(cx, yy + 42, 38, 2.2f, TEAL, 1); }
                    pic(i, c, crewColor(), cx, yy + 41, 68, 0.45f, SAND, c == 1 && !own ? 0.8f : 0);
                    if (tapped && py > y0 && (c == 0 || own) && tap(cx - 42, yy, 84, 90)) { save.coat[i] = c; hear(Sound.PLACE); store(); }
                }
                ui.text(own ? Kind.ALL[i].name : Kind.ALL[i].name + ": " + Save.from(Shore.COAT, i).name, x + 93, yy + 94, 11.5f, 0.5f, own ? INK : SOFT, 1, false);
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
        ui.text("One crew to beat, a few picks, no answer from the other side.", 200, top + 58, 13, 0.5f, 0xFFFFFF, 0.95f, false);
        float y0 = top + 78, cell = Math.min(84, (ui.h - bottom - y0 - 20) / 9f), w = 91;
        panel(8, y0, 384, cell * 9 + 16, 26);
        for (int i = 0; i < Puzzle.COUNT; i++) {
            float x = 18 + i % 4 * w, y = y0 + 11 + i / 4 * cell;
            if (card(x, y, w - 8, cell - 8, 18, save.solved[i] ? 0xD3EBE4 : SAND)) { startPuzzle(i); return; }
            ui.text("" + (i + 1), x + (w - 8) / 2, y + (cell - 8) / 2 - (save.solved[i] ? 8 : 0), 20, 0.5f, INK, 1, true);
            if (save.solved[i]) check(x + (w - 8) / 2, y + (cell - 8) / 2 + 15, 8, TEAL);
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
        ui.text("Anyone, anywhere. Nothing is at stake.", 200, top + 56, 13.5f, 0.5f, 0xFFFFFF, 0.95f, false);
        float y = top + 80;
        panel(12, y, 376, 420, 28);
        Shore.Keeper k = Shore.ALL[freeWho];
        arrow(44, y + 62, false);
        arrow(356, y + 62, true);
        if (tap(14, y + 20, 70, 84)) { freeWho = (freeWho + 47) % 48; hear(Sound.TAP); }
        if (tap(316, y + 20, 70, 84)) { freeWho = (freeWho + 1) % 48; hear(Sound.TAP); }
        ui.circle(130, y + 62, 36, shade(k), 1);
        pic(k.line[0], 0, World.THEIRS, 130, y + 61, 76, 0.4f, 0, 0);
        ui.wrap(k.name, 180, y + 52, 19, 0, 140, INK, 1, true);
        ui.text(Shore.NAME[k.shore()], 180, y + 80, 13, 0, SOFT, 1, false);
        lineRow(k.line, World.THEIRS, y + 142, 48, has(k.charms, Charm.BOTTLE) ? 4 : 3);
        ui.text("How far they think ahead", 28, y + 196, 14, 0, SOFT, 1, true);
        for (int i = 0; i < 6; i++) {
            float x = 24 + i * 59;
            ui.rect(x, y + 210, 56, 38, 19, freeLevel == i ? TEAL : SAND, 1);
            ui.text(LEVEL[i], x + 28, y + 229, 13, 0.5f, freeLevel == i ? 0xFFFFFF : INK, 1, true);
            if (tap(x, y + 206, 58, 46)) { freeLevel = i; hear(Sound.TAP); }
        }
        ui.text("Where", 28, y + 272, 14, 0, SOFT, 1, true);
        for (int i = 0; i < 8; i++) {
            float x = 24 + i % 2 * 177, yy = y + 286 + i / 2 * 32;
            ui.rect(x, yy, 172, 28, 14, freeShore == i ? TEAL : SAND, 1);
            ui.text(Shore.NAME[i], x + 86, yy + 14, 13, 0.5f, freeShore == i ? 0xFFFFFF : INK, 1, true);
            if (tap(x, yy, 172, 30)) { freeShore = i; hear(Sound.TAP); }
        }
        y += 432;
        if (y + 84 < ui.h - bottom - 76) {
            panel(12, y, 376, 84, 28);
            lineRow(save.line, crewColor(), y + 42, 50, has(save.charms(), Charm.BOTTLE) ? 4 : 3);
            if (tap(12, y, 376, 84)) { hear(Sound.TAP); openCrew(FREE); return; }
        }
        if (button("Start", 40, ui.h - bottom - 72, 320, 60, CORAL, 0xFFFFFF)) start(k, freeLevel, freeShore, true);
    }

    // ---- Settings --------------------------------------------------------------------------------------------------------------

    private void settings() {
        backdrop();
        if (backButton()) { store(); go(HOME); return; }
        heading("Settings");
        float y = top + 66;
        panel(12, y, 376, 172, 26);
        String[] n = {"Effects", "Water", "Music"};
        float[] v = {save.effects, save.ambience, save.music};
        for (int i = 0; i < 3; i++) {
            float yy = y + 34 + i * 52;
            ui.text(n[i], 32, yy, 16, 0, INK, 1, true);
            ui.rect(120, yy - 4, 240, 8, 4, MIST, 1);
            ui.rect(120, yy - 4, Math.max(8, 240 * v[i]), 8, 4, TEAL, 1);
            ui.shadow(120 + 240 * v[i] - 13, yy - 13, 26, 26, 13, 0.2f);
            ui.circle(120 + 240 * v[i], yy, 13, 0xFFFFFF, 1);
            if (held && Math.abs(downY - yy) < 24 && downX > 95) v[i] = Math.max(0, Math.min(1, (px - 120) / 240));
        }
        save.effects = v[0]; save.ambience = v[1]; save.music = v[2];
        volumes();
        y += 184;
        panel(12, y, 376, 208, 26);
        ui.text("Opponents", 32, y + 26, 16, 0, INK, 1, true);
        String[] o = {"Gentle", "Even", "Keen"};
        for (int i = 0; i < 3; i++) {
            ui.rect(28 + i * 116, y + 42, 112, 38, 19, save.opponents == i ? TEAL : SAND, 1);
            ui.text(o[i], 84 + i * 116, y + 61, 14.5f, 0.5f, save.opponents == i ? 0xFFFFFF : INK, 1, true);
            if (tap(28 + i * 116, y + 40, 114, 42)) { save.opponents = i; hear(Sound.TAP); }
        }
        ui.text("Changes how well they plan, never their numbers.", 200, y + 94, 12.5f, 0.5f, SOFT, 1, false);
        save.takeBack = toggle("Take back picks", y + 128, save.takeBack);
        save.ticks = toggle("Vibration", y + 174, save.ticks);
        y += 224;
        ui.wrap("Tidefolk is an original game. No chance, no timers, no purchases, and nothing leaves this phone. Lettering: Fredoka, SIL Open Font License.", 200, y + 10, 12.5f, 0.5f, 340, 0xFFFFFF, 0.9f, false);
    }

    private boolean toggle(String s, float y, boolean on) {
        ui.text(s, 32, y, 16, 0, INK, 1, true);
        ui.rect(308, y - 15, 54, 30, 15, on ? TEAL : 0xC9CFC8, 1);
        ui.circle(on ? 347 : 323, y, 12, 0xFFFFFF, 1);
        if (tap(20, y - 22, 360, 44)) { hear(Sound.TAP); tick(0.4f); return !on; }
        return on;
    }

    // ---- How to play -------------------------------------------------------------------------------------------------------------

    int rulesFrom;
    private static final String[][] RULES_TEXT = {
        {"The line", "You bring six creatures in a line. The first three are on offer. The one you pick joins your crew and its card goes to the back, so you always know what comes next."},
        {"Taking turns", "You and the keeper pick in turn, in full view of each other. Whoever lost the last round picks last, and so sees more."},
        {"Places", "The front row meets the enemy first. Keep shooters and healers behind it. Until the battle begins you can move anyone, as often as you like."},
        {"Growing", "Put a card on the same creature to make it grow, twice at most. A grown one is tougher and stronger, and it stays grown."},
        {"The battle", "Your crew fights by itself, and everyone is well again for the next round. The first to three pearls wins the match."},
        {"No luck", "Nothing in the game is left to chance. The same crews in the same places always end the same way."},
    };

    private void rules() {
        backdrop();
        if (backButton()) { go(rulesFrom); return; }
        heading("How to play");
        float y = top + 64;
        panel(12, y, 376, ui.h - bottom - y - 6, 28);
        float room = (ui.h - bottom - y - 26) / 6;
        int[] who = {Kind.SEAHORSE, Kind.STAR, Kind.CRAB, Kind.TURTLE, Kind.PUFFER, Kind.OCTOPUS};
        for (int i = 0; i < 6; i++) {
            float yy = y + 14 + i * room;
            ui.circle(54, yy + 38, 29, MIST, 1);
            pic(who[i], crewColor(), 54, yy + 37, 60);
            ui.text(RULES_TEXT[i][0], 98, yy + 14, 16, 0, INK, 1, true);
            ui.wrap(RULES_TEXT[i][1], 98, yy + 35, 12.8f, 0, 276, SOFT, 1, false);
        }
    }
}
