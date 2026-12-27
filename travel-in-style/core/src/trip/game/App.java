package trip.game;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import trip.audio.Sound;
import trip.gfx.Gl;
import trip.gfx.Ink;
import trip.story.Story;
import trip.story.Trip;

/** The game: a journey is a row of beats, played one after the other. Everything on the screen is placed in design points (see Ink). */
public final class App {
    public static final int DOWN = 0, MOVE = 1, UP = 2, CANCEL = 3;
    public static final int INK = 0x17132a, PAPER = 0xfbf7ea, RED = 0xf0302f, GOLD = 0xffc21a;
    static final int[] BAND = {0xf0302f, 0xff7a1a, 0xffc21a, 0x25b062, 0x2f74ff, 0x9a6cf5, 0xff74b1};

    final Platform p;
    final Sound sound;
    final Ink ink = new Ink();
    /** Both chapters, and the one being played. */
    final Story[] chapter = new Story[2];
    Story story;
    final Save save;
    World w;
    Trip t;
    Motor motor;
    private Gl gl;
    private boolean begun;
    float top = 40, bottom = 20, time;

    // ---- Beats ----------------------------------------------------------------------------------------------------------------------------------

    /** A piece of the game with its own touches. It is over when done is set. */
    abstract class Beat {
        boolean done;
        float age;
        void start() { }
        void step(float dt) { }
        void draw() { }
        /** True if the touch was used. */
        boolean touch(int kind, float x, float y) { return false; }
        /** What the robot player would press next, in design points; null to wait. */
        float[] press() { return null; }
    }
    final ArrayDeque<Beat> beats = new ArrayDeque<Beat>();
    Beat now;
    /** A page that covers the journey: menu, postcards, tips. */
    public Page page;

    void then(Beat b) { beats.addLast(b); }
    /** Before everything that is still to come, in this order. */
    void first(Beat... b) { for (int i = b.length - 1; i >= 0; i--) beats.addFirst(b[i]); }

    public App(Platform p, Sound sound) {
        this.p = p; this.sound = sound;
        try {
            chapter[0] = new Story(new String(p.asset("story.txt"), "UTF-8"), null);
            chapter[1] = new Story(new String(p.asset("story2.txt"), "UTF-8"), chapter[0]);
        } catch (java.io.UnsupportedEncodingException e) { throw new RuntimeException(e); }
        story = chapter[0];
        save = Save.read(p.load());
        sound.on = save.sound; sound.music = save.music;
        w = new World(p, chapter[1], ink); motor = new Motor(w);
        title();
    }

    // ---- The device ---------------------------------------------------------------------------------------------------------------------------------

    private float inTop, inBottom;
    public void insets(float t, float b) { inTop = t; inBottom = b; top = t / ink.k + 12; bottom = b / ink.k; }
    public void resized(int pw, int ph) { ink.size(pw, ph); insets(inTop, inBottom); w.road = road(w.inCave); if (motor.on) view(); else { view(); w.zoom = w.tzoom; w.fx = w.tfx; w.fy = w.tfy; w.ax = w.tax; w.ay = w.tay; } }
    /** In the tunnel the bus stands lower where the screen is short, so that the wall above it can be read. */
    private float road(boolean cave) { float r = ink.H - Math.max(400, Math.min(500, ink.H * 0.21f)); return cave ? Math.max(r, top + 420 + 1012) : r; }
    public void created(Gl gl) {
        this.gl = gl;
        w.lost();
        ink.start(gl);
        int[] s = new int[2];
        byte[] f = p.picture("font.png", s);
        String l; try { l = new String(p.asset("font.txt"), "UTF-8"); } catch (java.io.UnsupportedEncodingException e) { throw new RuntimeException(e); }
        ink.font(f, s[0], s[1], l);
        if (w.land == null) w.put("village");
        w.parts.ask(p);
        begun = false;
    }
    public int savedBest() { return save.best; }
    /** The screen shows nothing that a change of size could disturb. */
    public boolean covered() { return !begun; }
    public void away() { keep(); }
    public void back() { if (page != null) page.back(); else if (t != null) page = new Menu(); else p.exit(); }
    void keep() { p.save(save.write()); }

    // ---- Touch: from the finger's thread to the drawing's ---------------------------------------------------------------------------------------------

    private final List<float[]> waiting = new ArrayList<float[]>();
    public void touch(int kind, int id, float x, float y) { synchronized (waiting) { if (waiting.size() < 400) waiting.add(new float[]{kind, id, x, y}); } }
    private int finger = -1;
    private Button pressed;
    float lastX, lastY;
    boolean down;

    private void touches() {
        List<float[]> l;
        synchronized (waiting) { l = new ArrayList<float[]>(waiting); waiting.clear(); }
        for (float[] a : l) {
            int kind = (int) a[0], id = (int) a[1];
            if (kind == DOWN) { if (finger >= 0) continue; finger = id; } else if (id != finger) continue;
            float x = a[2] / ink.k, y = a[3] / ink.k;
            if (kind == CANCEL) { x = lastX; y = lastY; }
            lastX = x; lastY = y; down = kind == DOWN || kind == MOVE;
            if (kind == UP || kind == CANCEL) finger = -1;
            if (!begun) continue;
            if (kind == DOWN) {
                pressed = null;
                for (int i = buttons.size() - 1; i >= 0; i--) { Button b = buttons.get(i); if (Math.abs(x - b.x) < b.w / 2 + 12 && Math.abs(y - b.y) < b.h / 2 + 12) { pressed = b; b.at = time; downs.put(b.name, time); break; } }
                if (pressed != null) { sound.play(Sound.TAP, 0.6f, 1, 0); p.tick(0.3f); continue; }
            } else if (pressed != null) {
                if (kind == UP) { Button b = pressed; pressed = null; if (Math.abs(x - b.x) < b.w / 2 + 60 && Math.abs(y - b.y) < b.h / 2 + 60) act(b.name); }
                else if (kind == CANCEL) pressed = null;
                continue;
            }
            if (page != null) page.touch(kind, x, y);
            else if (now != null) now.touch(kind, x, y);
        }
    }

    static final class Button { String name; float x, y, w, h, at = -9; }
    private final List<Button> buttons = new ArrayList<Button>();
    private final java.util.HashMap<String, Float> downs = new java.util.HashMap<String, Float>();
    /** A place that can be pressed, for as long as it is drawn. Gives how far it is pressed in, 0 to 1. */
    float button(String name, float x, float y, float bw, float bh) {
        Button b = new Button(); b.name = name; b.x = x; b.y = y; b.w = bw; b.h = bh;
        buttons.add(b);
        if (pressed != null && pressed.name.equals(name)) { pressed.x = x; pressed.y = y; return 1; }
        Float a = downs.get(name);
        return a == null ? 0 : Math.max(0, 1 - (time - a) * 6);
    }
    /** For the checks: where a button is, in pixels. */
    public float[] button(String name) { for (Button b : buttons) if (b.name.equals(name)) return new float[]{b.x * ink.k, b.y * ink.k}; return null; }
    public boolean remembering() { return now instanceof Say && ((Say) now).memory != null && ((Say) now).seen > 0; }
    /** The words on the screen, for the checks. */
    public String words() { return now instanceof Say && ((Say) now).line != null && !((Say) now).asking && ((Say) now).line.text != null ? ((Say) now).line.text : hint != null ? hint : ""; }
    public List<String> buttonNames() { List<String> l = new ArrayList<String>(); for (Button b : buttons) l.add(b.name); return l; }
    void round(String name, String pic, float x, float y, float s) { float d = button(name, x, y, 120 * s, 120 * s); ink.mid(w.parts, pic, x, y + d * 5, s * (1 - 0.06f * d), 0); }
    /** A long paper button with words. */
    void paper(String name, String words, float x, float y, float bw, float bh, String pic, int colour, float size) {
        float d = button(name, x, y, bw, bh) * 5;
        ink.panel(pic, x - bw / 2 + d, y - bh / 2 + d, x + bw / 2 - d, y + bh / 2 - d);
        List<String> l = ink.wrap(Ink.BOLD, size, words, bw - 60);
        for (int i = 0; i < l.size(); i++) ink.middle(Ink.BOLD, size, l.get(i), x, y + size * 0.34f + (i - (l.size() - 1) / 2f) * size * 1.16f, colour, 1);
    }

    void act(String n) {
        if (n.equals("pause")) { page = new Menu(); return; }
        if (n.equals("sound")) { save.sound = sound.on = !save.sound; keep(); return; }
        if (n.equals("music")) { save.music = sound.music = !save.music; keep(); return; }
        if (n.equals("coach")) { page = new Tips(page); return; }
        if (n.equals("album")) { page = new Album(page); return; }
        if (n.equals("toot")) { toot(); return; }
        if (page != null) page.act(n); else if (now instanceof Pressed) ((Pressed) now).act(n);
    }
    interface Pressed { void act(String n); }
    /** People are talking, or something is told: the bus drives herself. */
    interface Talking { }
    void toot() { boolean any = motor.toot(); sound.play(Sound.HORN, any ? 0.9f : 0.6f, any ? 1.06f : 1, 0); p.tick(0.5f); if (any) { teach("toot"); hint = null; for (World.Body b : everybody()) b.hop = 0.6f; if (any) sound.play(Sound.MEH, 0.6f, 1.1f, 0.4f); } }

    // ---- Every frame ------------------------------------------------------------------------------------------------------------------------------------------

    public void frame(float dt) {
        dt = Math.min(dt, 0.05f);
        time += dt;
        if (!w.load(gl)) { ink.into(-1, 0.09f, 0.07f, 0.16f); ink.flush(); buttons.clear(); touches(); return; }
        begun = true;
        touches();
        if (page == null) {
            motor.easy = now instanceof Talking;
            motor.gas = motor.on && down && pressed == null && !motor.easy && !(now instanceof Leap && ((Leap) now).up);
            int guard = 0;
            while ((now == null || now.done) && guard++ < 40) { now = beats.pollFirst(); if (now == null) break; now.start(); }
            if (now != null) { now.age += dt; now.step(dt); }
            motor.step(dt);
            if (!(now instanceof Leap && ((Leap) now).up)) w.climb += ((motor.on ? w.high : 0) - w.climb) * Math.min(1, dt * 6);
            if (motor.on && !(now instanceof Leap && ((Leap) now).up) && w.tzoom < 0.99f) w.ride(eye());
            w.shake = Math.max(0, w.shake - dt * 22);
            w.step(dt);
            hintAge += dt; if (hint == null) soon = null; else if (soon != null && hintAge >= 3.5f) { hint = soon; soon = null; hintAge = 0; }
            thump();
        } else { page.age += dt; page.step(dt); w.time += dt; w.land2.time = w.time; }
        // Those who were helped are the stripes of the road.
        if (t != null) { int[] c = new int[t.punched.size()]; for (int i = 0; i < c.length; i++) c[i] = BAND[story.band.get(t.punched.get(i))]; w.stripes = c; w.slots = t.goal; } else { w.stripes = BAND; w.slots = 7; }
        if (glint >= 0) { glint += dt; ink.shineAt = glint * 1.5f - 0.2f; ink.shineBy = Math.max(0, 0.9f - Math.max(0, glint - 0.6f)); if (glint > 1.4f) { glint = -1; ink.shineBy = 0; } }
        if (now instanceof Dance) sound.band(w.mask(), 12, ((Dance) now).won ? 2 : 0);
        else if (t == null || now instanceof Tale) sound.band(0, 0, 3);
        else sound.band(w.mask(), World.landOf(w.land.name), w.inCave ? 4 : now instanceof Talking && page == null ? playing() ? 6 : 5 : motor.on ? 1 : 0);
        sound.lift = now instanceof Leap && ((Leap) now).up && page == null ? 1 : 0;
        buttons.clear();
        w.herd = motor.beasts; w.reels = motor.reels; w.spread = motor.spread; w.trail += ((motor.rush > 0 ? 1 : 0) - w.trail) * Math.min(1, dt * 5);
        w.draw(gl);
        for (World.Body b : ghosts) w.person(b);
        if (w.inCave && dark != null) cave(dark);
        if (now != null && page == null) now.draw();
        // What was over their heads shrinks away instead of vanishing.
        if (t != null && page == null && thoughtSeen < time && time - thoughtSeen < 0.22f && !(now instanceof Say)) { float seen = thoughtSeen, at = thoughtAt; w.flat(); w.camera0(); fading = 1 - (time - seen) / 0.22f; thoughts(thinking); fading = 1; thoughtSeen = seen; thoughtAt = at; }
        w.flat();
        if (page == null) strips(dt);
        if (motor.on && page == null && now != null && !(now instanceof Title) && !motor.easy) pedals();
        if (t != null && hud) hud(dt);
        if (page == null) { cardAway(); drawHint(); if (t != null) strip(dt); }
        if (flash > 0) { flash = Math.max(0, flash - dt * 0.8f); ink.ink(0xfff6dc, Math.min(1, flash)); ink.fill(w.parts, 0, 0, ink.W, ink.H); ink.clean(); }
        if (page != null) page.draw();
        ink.zoom = 1; ink.ox = ink.oy = 0;
        ink.flush();
    }
    float glint = -1;
    /** Somebody on board plays or hums, and the band waits. */
    private boolean playing() { if (now instanceof Say) for (World.Body b : everybody()) if (b.act != null && (b.act.equals("play") || b.act.equals("notes"))) return true; return false; }

    // ---- At the wheel --------------------------------------------------------------------------------------------------------------------------------

    /** The faster, the further away the eye. */
    private float eye() { return Math.min(0.72f, 0.69f - 0.14f * (w.speed - 600) / 1300) * (ink.W > 1200 ? 1.08f : 1); }
    /** The usual view: near when she stands, further off when she drives. */
    void view() { if (motor.on) w.ride(eye()); else w.wide(); }
    private boolean flewHigh;
    /** Bumps are heard and felt, and a good jump is cheered. */
    private void thump() {
        if (!motor.on) return;
        if (motor.air && motor.flying > 0.28f && !flewHigh) { flewHigh = true; sound.play(Sound.WHEE, 0.5f, 1, 0); for (World.Body b : everybody()) if (b.act == null) b.up = true; }
        if (!motor.air && flewHigh) { flewHigh = false; for (World.Body b : everybody()) if (!b.talking) b.up = false; }
        for (World.Body b : everybody()) if (!b.out) b.air += ((motor.air && motor.flying > 0.12f ? 0.7f : 0) - b.air) * 0.16f;
        w.driver.air = 0;
        if (motor.bump > 0) { sound.play(Sound.BUMP, 0.35f + 0.5f * motor.bump, 1.1f - 0.2f * motor.bump, 0); if (motor.bump > 0.45f) p.tick(Math.min(1, motor.bump));
            // A hard landing shakes a roll off the bus.
            if (motor.bump > 0.75f && rolls > 0 && hud && !motor.easy) { rolls--; lost.add(new float[]{rollX(rolls), ink.H - bottom - 60, 260 + 90 * (rolls % 3), -900, rolls % 5}); sound.play(Sound.NO, 0.35f, 0.9f, 0); if (save.taught.contains("tape") && save.taught.add("lost")) { keep(); hint("A roll fell off! Let go of the pedal in the air to land softly.", false); } } motor.bump = 0; }
        if (motor.sprung) { motor.sprung = false; sound.play(Sound.TOM0, 0.8f, 1.5f, 0); sound.play(Sound.WHEE, 0.7f, 1.2f, 0); p.tick(0.8f); w.jolt(1); }
        if (motor.splash > 0) { sound.play(Sound.WAVE, 0.4f + 0.4f * motor.splash, 1.5f, 0); for (int i = 0; i < 12; i++) drops.add(new float[]{980 - i % 3 * 60, 0, 60 + i * 47 % 330 - 60, 500 + i * 83 % 500, i}); motor.splash = 0; }
        while (!motor.caught.isEmpty()) take(motor.caught.remove(0));
        if (motor.spread > 0.9f && !save.taught.contains("glide") && flewHigh) { teach("glide"); hint = null; }
        if (hud && !motor.easy) for (Motor.Beast b : motor.beasts) if (!b.off && b.x - w.travelled < 2300 && b.x > w.travelled && !save.taught.contains("toot") && hintAge > 3) hint((b.kind == 0 ? "Sheep" : b.kind == 1 ? "Geese" : "Cows") + "! Press the horn!", false);
    }
    /** For the checks: how many talks were won with tape. */
    public int ties;
    /** Rolls of tape on board: each makes the next big jump last longer. */
    int rolls;
    static final int MOST = 8, TIE = 7;
    /** Water that splashes: where, how fast, which. */
    private final List<float[]> drops = new ArrayList<float[]>();
    /** A caught roll unrolls: from where it hung to the row at the foot of the screen. */
    private final class Strip { float x, y, age; int hue; }
    private final List<Strip> strips = new ArrayList<Strip>();
    private void take(Motor.Reel r) {
        Strip s = new Strip(); s.hue = World.REEL[r.hue]; s.x = (r.x - w.travelled - w.pan) * w.zoom + w.camX(); s.y = (w.road - r.y) * w.zoom + w.camY();
        rolls = Math.min(MOST, rolls + 1); sound.play(Sound.PICK, 0.7f, 1 + rolls * 0.06f, 0); p.tick(0.35f);
        strips.add(s);
        if (hud && save.taught.add("tape")) { keep(); hint("Tape! Each roll makes the next big jump longer.", false); }
    }
    private float rollX(int i) { return 344 + i * Math.min(54, (ink.W - 344 - 372) / (MOST - 1)); }
    private final List<float[]> lost = new ArrayList<float[]>();
    private void strips(float dt) {
        for (int i = lost.size() - 1; i >= 0; i--) { float[] d = lost.get(i); d[0] += (d[2] - w.speed * 0.4f) * dt; d[1] += d[3] * dt; d[3] += 2400 * dt; if (d[1] > ink.H + 80) { lost.remove(i); continue; } w.reel(d[0], d[1], 0.46f, World.REEL[(int) d[4]], time * 9); }
        for (int i = drops.size() - 1; i >= 0; i--) { float[] d = drops.get(i); d[0] += (d[2] - w.speed * 0.5f) * dt; d[1] += d[3] * dt; d[3] -= 1700 * dt; if (d[1] < -60) { drops.remove(i); continue; } ink.disc(w.camX() + d[0] * w.zoom, w.camY() + (w.ground(d[0]) - d[1]) * w.zoom, 15 + d[4] % 3 * 4, d[4] % 3 == 0 ? 0xfbf7ea : 0x57c8ff, 1); }
        for (int i = strips.size() - 1; i >= 0; i--) {
            Strip s = strips.get(i); s.age += dt;
            float u = Math.min(1, s.age / 0.45f), v = Math.max(0, Math.min(1, (s.age - 0.22f) / 0.45f)), x1 = rollX(Math.max(0, rolls - 1)), y1 = ink.H - bottom - 60;
            if (v < 1) {
                ink.line(); for (int j = 0; j <= 14; j++) { float q = v + (u - v) * j / 14, c = (1 - q) * q * 4; ink.to(s.x + (x1 - s.x) * q + c * 120 * (float) Math.sin(q * 9 + s.age * 6) * 0.4f, s.y + (y1 - s.y) * q - c * 130); } ink.ready(); ink.band(0, 26, 0x17132a, 1); ink.band(0, 17, s.hue, 1);
            }
            if (s.age > 0.7f) strips.remove(i);
        }
    }
    /** The rolls on board, between the gas and the horn. */
    private void row(float y) { for (int i = 0; i < rolls; i++) w.reel2(rollX(i), y + (i == rolls - 1 && !strips.isEmpty() ? -14 * Math.max(0, 1 - strips.get(strips.size() - 1).age * 3) : 0), 0.46f, World.REEL[i % 5]); }
    private boolean asking() { return now instanceof Say && ((Say) now).asking; }
    /** The gas under the left thumb (anywhere will do), the horn under the right one. */
    void banner(String s, float y) { float k = 1 + 0.04f * (float) Math.sin(time * 12), z = Math.min(96, 96 * (ink.W - 160) / ink.wide(Ink.TITLE, 96, s)) * k, wd = ink.wide(Ink.TITLE, z, s); ink.bar(ink.W / 2, y, wd + 90, 150, 12, -0.03f, 0x17132a, 1); ink.bar(ink.W / 2, y - 4, wd + 66, 122, 8, -0.03f, RED, 1); ink.middle(Ink.TITLE, z, s, ink.W / 2, y + 34, PAPER, 1); }
    /** A word on a control. */
    void tag(String s, float x, float y) { float wd = ink.wide(Ink.TITLE, 40, s); ink.bar(x, y, wd + 36, 58, 6, -0.02f, INK, 1); ink.middle(Ink.TITLE, 40, s, x, y + 14, PAPER, 1); }
    void pedals() {
        if (now instanceof Leap && ((Leap) now).up) return;
        float y = ink.H - bottom - 130, x = 190;
        float g = motor.gas ? 1 : 0; press += (g - press) * 0.3f;
        for (int i = 0; i < 7; i++) ink.bar(x, y - 66 + i * 22 * (1 - 0.35f * press) + 34 * press, 210 + i * 10, 20 * (1 - 0.3f * press), 5, 0, i == 0 || i == 6 ? 0x17132a : i == 1 || i == 5 ? 0xf0302f : i == 3 ? 0xffc21a : 0xff7a1a, 1);
        tag("Go", x, y + 14 + 20 * press);
        if (hud) row(y + 70);
        if (motor.air && motor.flying > 0.12f && motor.gas && save.taught.contains("gas") && !save.taught.contains("glide")) { banner("Let go to glide!", ink.H * 0.27f); shouted += 1 / 60f; if (shouted > 5) teach("glide"); }
        float hx = ink.W - 178, d = button("toot", hx, y, 300, 210); ink.mid(w.parts, "horn", hx, y, 0.86f * (1 - 0.08f * d), -0.10f - 0.05f * d);
        if (!save.taught.contains("gas")) { if (motor.gas) held += 1 / 60f; if (held > 2.2f) teach("gas"); float u = time * 0.8f % 1; ink.mid(w.parts, "finger", x + 40, y + 60 + (u < 0.3f ? 0 : -14), 1.05f, -0.2f); ink.panel("panel", x - 130, y - 190, x + 190, y - 96); ink.middle(Ink.TITLE, 46, "Hold!", x + 30, y - 126, RED, 1); }
    }
    private float press, held, shouted;

    // ---- Around the picture ---------------------------------------------------------------------------------------------------------------------------------------

    boolean hud;
    float bump;
    float slotX(int i) { int n = t == null ? 8 : Math.max(t.goal, t.punched.size()); return 66 + i * 616f / (n - 1); }
    float slotY() { return top + 74; }
    private void hud(float dt) {
        bump = Math.max(0, bump - dt * 2); bump2 = Math.max(0, bump2 - dt * 1.5f);
        hudUp += ((w.tzoom > 1.05f || now instanceof Fork || cardIn > 0 ? 1 : 0) - hudUp) * Math.min(1, dt * 12);
        round("pause", "b_pause", ink.W - 78, slotY(), 0.85f);
        if (hudUp > 0.98f) return;
        float y = slotY() - hudUp * (top + 200);
        ink.ink(0xe8d9b8, 0.95f); ink.fill(w.parts, 0, y - 56, (slotX(Math.max(t.goal, t.punched.size()) - 1) + 44), y - 56 + 5); ink.clean();
        int n = t.punched.size() - (flying >= 0 ? 1 : 0);
        goal(n, y + 88);
        for (int i = 0; i < Math.max(t.goal, n); i++) {
            float a = 0.05f * (float) Math.sin(time * 1.4f + i * 0.9f) * (1 + w.speed * 0.0015f), x = slotX(i), yy = y;
            if (i < n) ticket(t.punched.get(i), x, yy, 0.62f * (1 + (i == n - 1 ? bump * 0.4f : 0)), a);
            else {
                empty(x, yy, 0.62f, a, w.land2.sky(w.land.n));
                // Whoever has had one wish of two has half a ticket there.
                int r = half(i - n); if (r >= 0) halfTicket(r, x, yy, 0.62f * (1 + (r == lately ? bump2 * 0.5f : 0)), a);
            }
        }
    }
    /** What it is all for, always in sight: how many are helped, how far it still is, and the barrier at the end that opens with the ninth ticket. */
    private void goal(int n, float y) {
        boolean home = t.BRUNO >= 0, won = n >= t.goal; String s = won ? home ? "We keep the bus!" : "The road stays open!" : n == 0 ? halves() > 0 ? t.goal + " to go, " + halves() + " half done" : "Help " + t.goal + " people!" : n + " helped, " + (t.goal - n) + " to go";
        float z = 40, wd = ink.wide(Ink.TITLE, z, s), x0 = 24, h = 58, a = x0 + wd + 74, b = ink.W - 242;
        ink.bar(x0 + wd / 2 + 18, y, wd + 36 + 14 * bump, h + 10 * bump, 6, 0, INK, 1); ink.middle(Ink.TITLE, z, s, x0 + wd / 2 + 18, y + 14, won ? 0x8ff0b0 : bump > 0 ? GOLD : PAPER, 1);
        // The road: a dot for each stop, the bus, and at the end the sea (or the village) behind its barrier.
        ink.bar((a + b) / 2, y, b - a + 40, 26, 6, 0, INK, 1); ink.bar((a + b) / 2, y, b - a + 26, 13, 4, 0, won ? 0x25b062 : GOLD, 1);
        int stops = t.road.length - 1; float at = t.place + (t.driven > 0 || t.flags.contains("left") ? Math.min(0.9f, (t.driven + 0.5f) / Math.max(1, t.stretches(Math.min(stops, t.place + 1)))) : 0);
        for (int i = 0; i <= stops; i++) { ink.disc(a + (b - a) * i / stops, y, 13, INK, 1); ink.disc(a + (b - a) * i / stops, y, 8, i <= at ? RED : PAPER, 1); }
        w.past.bus(shown(a + (b - a) * at / stops), y + 12, 0.21f);
        ink.bar(b + 60, y, 92, h, 6, 0, INK, 1); ink.bar(b + 60, y, 78, h - 14, 4, 0, won ? 0x25b062 : RED, 1);
        if (won) { ink.bar(b + 50, y + 4, 9, 22, 2, -0.8f, PAPER, 1); ink.bar(b + 66, y - 2, 9, 36, 2, 0.6f, PAPER, 1); } else ink.bar(b + 60, y, 54, 12, 2, 0, PAPER, 1);
    }
    private float busAt = -1;
    private float shown(float x) { if (busAt < 0 || Math.abs(x - busAt) > 300) busAt = x; busAt += (x - busAt) * 0.03f; return busAt; }
    /** The k-th rider who has been helped once and still has a wish. */
    int half(int k) { for (int r = 0; r < story.id.size(); r++) if (t.step[r] > 0 && !t.done(r) && k-- == 0) return r; return -1; }
    float hudUp, bump2;
    int lately = -1;
    /** One wish of two has come true: the lower half of the ticket is there. */
    void halfTicket(int r, float x, float y, float s, float a) { empty(x, y, s, a, w.land2.sky(w.land.n)); ink.bar(x, y + 31 * s, 88 * s, 62 * s, 8 * s, a, BAND[story.band.get(r)], 1); head(r, x, y + 6 * s, s * 0.50f); }
    int halves() { int n = 0; while (half(n) >= 0) n++; return n; }
    int flying = -1;
    /** Where a ticket will hang. */
    void empty(float x, float y, float s, float a, int c) { ink.bar(x, y, 106 * s, 142 * s, 16 * s, a, INK, 0.9f); ink.bar(x, y, 88 * s, 124 * s, 10 * s, a, Folk.mix(c, PAPER, 0.35f), 1); }
    void ticket(int rider, float x, float y, float s, float a) {
        int c = BAND[story.band.get(rider)];
        ink.ink(c, 1); ink.over(c, 0.35f); ink.mid(w.parts, "ticket", x, y, s, a); ink.clean();
        head(rider, x, y, s * 0.55f);
        ink.part(w.parts, "hole", x, y, 20, 75, s * 0.85f, s * 0.85f, a);
    }
    /** A picture of a place in a box, cut to fit. */
    void place(int land, boolean autumn, float x0, float y0, float x1, float y1) {
        int q = w.shot(land, autumn);
        if (q == 0) { ink.fill(x0, y0, x1, y1, w.land2.sky(land), 1); return; }
        float a = (x1 - x0) / (y1 - y0), v = a > 1 ? 1 / a : 1, u = a > 1 ? 1 : a, v0 = Math.min(1 - v, 0.96f - v);
        ink.show(q, x0, y0, x1, y1, 0.5f - u / 2, Math.max(0, v0), 0.5f + u / 2, Math.max(0, v0) + v);
    }
    void head(int r, float x, float y, float s) { w.folk.portrait(ink, w.name(r), x, y, s, ink.alpha(), -1, "calm"); }
    void icon(String n, float x, float y, float s) { if (n == null || n.equals("-")) return; ink.mid(w.parts, "i_" + n, x, y, s / 160, 0); }

    // ---- Talking ----------------------------------------------------------------------------------------------------------------------------------------------------------

    /** Somebody's name and what they are: "Otto, trumpet player". */
    String called(int r) { Story.Role q = r < 32 ? story.role[r] : null; return story.name.get(r) + (q == null || r == t.GOAT ? "" : ", " + Character.toLowerCase(q.job.charAt(0)) + q.job.substring(1)); }
    /** Who somebody is, on a broad strip at the foot of the screen, the first time they open their mouth. */
    private final ArrayDeque<Integer> news = new ArrayDeque<Integer>();
    private float newsAge;
    static final float NEWS = 4.6f;
    void introduce(int r) { if (r >= 32 || story.role[r] == null || !t.flags.add("hello" + r)) return; news.addLast(r); if (news.size() == 1) { newsAge = 0; sound.play(Sound.WASH, 0.35f, 1.2f, 0); } }
    private void strip(float dt) {
        if (news.isEmpty()) return;
        // The next in line doesn't wait for the whole time of the one before.
        newsAge += dt * (news.size() > 1 ? 1.6f : 1);
        if (newsAge > NEWS) { news.removeFirst(); newsAge = 0; if (!news.isEmpty()) sound.play(Sound.WASH, 0.35f, 1.2f, 0); return; }
        int r = news.getFirst(), c = BAND[story.band.get(r)]; Story.Role q = story.role[r];
        float in = World.ease(Math.min(1, newsAge * 3.2f)), out = World.ease(Math.min(1, Math.max(0, (newsAge - NEWS + 0.35f) / 0.35f)));
        String wish = Character.toUpperCase(q.wish.charAt(0)) + q.wish.substring(1) + (q.wish.endsWith("?") ? "" : ".");
        float h = 268, y1 = ink.H - bottom - (motor.on ? 292 : 26), y0 = y1 - h, dx = (in - 1) * ink.W + out * ink.W, x1 = Math.min(ink.W, 1200);
        // Five tapes in their colour, laid one after the other.
        for (int i = 0; i < 6; i++) { float d = (World.ease(Math.min(1, Math.max(0, newsAge * 3.2f - i * 0.12f))) - 1) * x1 + out * x1; if (i == 0) ink.fill(d, y0 - 9, d + x1, y1 + 9, INK, 1); ink.fill(d, y0 + i * h / 6 + 1, d + x1, y0 + (i + 1) * h / 6 - 1, i == 0 || i == 5 ? c : PAPER, 1); }
        ink.disc(150 + dx, y0 + h / 2, 134, INK, 1); ink.disc(150 + dx, y0 + h / 2, 124, Folk.mix(c, PAPER, 0.55f), 1);
        w.folk.portrait(ink, w.name(r), 150 + dx, y0 + h / 2 + 8, 1.75f, 1, -1, "glad");
        float tx = 306 + dx, room = x1 - 306 - 30, z = 64; String n = story.name.get(r);
        ink.text(Ink.TITLE, z, n, tx, y0 + 112, deep(c), 1, 99); ink.text(Ink.TITLE, 46, q.job, tx + ink.wide(Ink.TITLE, z, n) + 26, y0 + 110, 0x7a6a72, 1, 99);
        float s = 48; List<String> l = ink.wrap(Ink.BOLD, s, wish, room); if (l.size() > 2) { s = 42; l = ink.wrap(Ink.BOLD, s, wish, room); }
        for (int i = 0; i < l.size(); i++) ink.text(Ink.BOLD, s, l.get(i), tx, y0 + (l.size() > 1 ? 162 : 178) + i * (s + 4), INK, 1, 999);
    }

    /** People say their lines. The camera goes to them, and comes back. */
    class Say extends Beat implements Talking {
        final List<Story.Line> lines;
        final int a, b, x;
        final boolean close;
        int at = -1, branch;
        float shown, hold;
        Story.Line line;
        List<String> rows;
        World.Body who;
        boolean asking;
        Say(List<Story.Line> lines, int a, int b, int x, boolean close) { this.lines = lines; this.a = a; this.b = b; this.x = x; this.close = close; }
        void start() { for (Story.Line l : lines) if (l.does != null && l.does.startsWith("show ")) w.memory(l.does.substring(5)); next(); if (!done && close) focus(); }
        void focus() {
            World.Body p = w.body(a), q = w.body(b);
            if (p == null || q == null) { if (p != null) near(p, null); return; }
            near(p, q);
            if (x >= 0 && w.body(x) != null) w.tzoom = Math.min(w.tzoom, ink.W / 860);
            face(p, q); face(q, p);
        }
        void near(World.Body p, World.Body q) { w.close(p, q); }
        void face(World.Body p, World.Body q) { p.look(q.x > p.x ? 1 : -1); p.tlean = q.x > p.x ? 1 : -1; }
        int speaker(Story.Line l) {
            if (l.who == Story.X) return x;
            if (l.who == Story.YOU || w.body(l.who) != null && (l.who != w.emil.who || w.emilShown)) return l.who;
            return l.instead == -1 ? -1 : l.instead == Story.YOU || w.body(l.instead) != null && (l.instead != w.emil.who || w.emilShown) ? l.instead : Story.YOU;
        }
        /** A picture of that night, shown without a word, and for how long. */
        String memory; float seen;
        void next() {
            memory = null;
            if (who != null) { float l = who.tlean; who.calm(); who.tlean = l; }
            asking = false;
            for (at++; at < lines.size(); at++) {
                line = lines.get(at);
                if (line.branch > 0 && line.branch != branch) continue;
                if (!t.holds(line.when)) continue;
                if (line.does != null && line.does.startsWith("show ")) { memory = line.does.substring(5); seen = 0; sound.play(Sound.WAVE, 0.35f, 0.8f, 0); if (who != null) who.talking = false; return; }
                if (line.does != null) { does(line.does); continue; }
                if (line.ask != null) { asking = true; age = 0; return; }
                int s = speaker(line);
                if (s < 0) continue;
                who = w.body(s);
                break;
            }
            if (at >= lines.size()) { end(); return; }
            shown = 0; hold = 0;
            rows = ink.wrap(Ink.BOLD, 54, line.text, Math.min(ink.W, 1200) - 200);
            who.act = line.act;
            // Without his trumpet Otto can only hum.
            if (who.act != null && who.act.equals("play") && who.who == story.who("otto") && t.things.contains("trumpet") && !given()) who.act = "notes";
            if (!close) introduce(who.who);
            who.words++; if (close) who.tlean = who.tface;
            who.mood = line.mood; who.talking = true; who.up = line.mood.equals("wow") || line.mood.equals("glad") || line.text.endsWith("!") || at % 3 == 1;
            if (line.text.equals("...")) who.up = false;
            if (!close) { look(); if (!above) bring(); }
            if (line.mood.equals("glad") || line.mood.equals("wow")) who.hop = 1;
            sound.play(Sound.PAPER, 0.35f, 0.95f + at % 3 * 0.05f, 0);
        }
        /** Whether this is the scene in which he gets it back. */
        boolean given() { for (Story.Line l : lines) if ("trumpet".equals(l.act)) return true; return false; }
        boolean above;
        /** Whoever speaks must be in the picture. */
        void bring() { if (w.zoom != 1 && w.tzoom != 1 && (motor.on || who.who != w.emil.who && !who.out)) return; float x = w.head(who)[0] + w.pan - w.tpan + who.tx - who.x; if (x < 110) w.tpan += x - 200; else if (x > ink.W - 110) w.tpan += x - ink.W + 200; }
        /** In a scene: whoever speaks turns to the others. */
        void look() { World.Body o = null; float d = 1e9f; for (World.Body q : everybody()) if (q != who) { float e = Math.abs(w.footX(q) - w.footX(who)); if (e < d) { d = e; o = q; } } if (o != null && who != w.driver) who.look(w.footX(o) > w.footX(who) ? 1 : -1); }
        void end() { done = true; for (World.Body q : everybody()) { q.calm(); q.act = null; q.look(0); } w.driver.look(1); if (close) view(); after(); }
        void after() { }
        void does(String d) { t.does(d); if (d.startsWith("cap")) sound.play(Sound.MATCH, 0.6f, 1, 0); if (t.flags.contains("bench")) sync(); }
        int letters() { int n = 0; for (String r : rows) n += r.length(); return n; }
        void step(float dt) {
            // Whoever plays or hums is heard, also under the words of the other.
            int beat = (int) (age / 0.27f);
            if (beat != (int) ((age - dt) / 0.27f)) for (World.Body q : w.bodies) if (q.act != null && (q.act.equals("play") || q.act.equals("notes"))) { int n = AIR[beat % AIR.length]; if (n > 0) sound.sing(q.who, n); }
            if (memory != null) { seen += w.memory(memory) != 0 ? dt : 0; if (seen > 5) next(); return; }
            if (asking) return;
            int before = (int) shown;
            shown += dt * 72 * (save.slow ? 0.6f : 1);
            if (shown < letters()) { if ((int) shown / 7 != before / 7 && who != null) sound.say(who.who, (int) shown / 7); }
            else { who.talking = false; hold += dt; }
            if (motor.on) { if (hold > (1.3f + letters() * 0.045f) * (save.slow ? 1.8f : 1) && (close || news.isEmpty() || newsAge > NEWS * 0.7f)) next(); return; }
            if (down && age > 0.8f && shown >= letters() && hold > 0.45f && heldLong > 0.7f) next();
            heldLong = down ? heldLong + dt : 0;
        }
        float heldLong;
        boolean touch(int kind, float px, float py) {
            if (memory != null) { if (kind == DOWN && seen > 0.8f) next(); return true; }
            if (kind == DOWN && !asking && age > 0.15f) { if (shown < letters()) shown = letters(); else next(); }
            return true;
        }
        void draw() {
            w.flat();
            if (memory != null) { remember(); return; }
            if (asking) { choices(); return; }
            if (line == null || rows == null || done) return;
            float[] h = w.head(who);
            float in = Math.min(1, shown / 7), width = 0;
            for (String r : rows) width = Math.max(width, ink.wide(Ink.BOLD, 54, r));
            String n = who == w.driver ? "You, the driver" : called(who.who);
            width = Math.max(width, ink.wide(Ink.TITLE, 40, n) + 60);
            float bw = width + 92, bh = rows.size() * 68 + 104;
            float x0 = Math.max(24, Math.min(ink.W - 24 - bw, h[0] - bw / 2)), y1 = h[1] - w.brow(who) - 46, y0 = y1 - bh;
            float sky = top + (hud && w.tzoom <= 1.05f ? 228 : 128);
            if (y0 < sky) { y0 = sky; y1 = y0 + bh; }
            if (above || dark != null) { x0 = 24; y0 = slotY() + 172; y1 = y0 + bh; }
            // On the road the words are up in the sky, and a tape in the colour of whoever speaks comes up to them.
            boolean road = motor.on && w.tzoom < 1;
            if (road) { y0 = Math.max(sky, top + 158); y1 = y0 + bh; x0 = Math.max(24, Math.min(ink.W - 24 - bw, h[0] - 150)); }
            // Beside the road, the words of those on board stay above the bus, so that nobody is hidden.
            boolean roof = !road && !above && !who.out && w.zoom < 1.05f && who.ty > 700; if (roof) { float r1 = w.camY() + (w.busY() - 14) * w.zoom; if (r1 - bh >= sky) { y1 = Math.min(y1, r1); y0 = y1 - bh; } else roof = false; }
            y0 += (1 - in) * 30; y1 += (1 - in) * 30;
            float tx = Math.max(x0 + 70, Math.min(x0 + bw - 70, h[0]));
            int c = who == w.driver ? 0xff7a1a : BAND[story.band.get(who.who)];
            ink.ink(0xffffff, 0.3f + 0.7f * in);
            if (road || roof) { float hy = h[1] - w.brow(who) - 10;
                // From the lower deck it goes up between those who sit above.
                float gap = 0; if (!who.out && who.ty > 700) { float hx = who.x - 25, best = 1e9f; for (float q : new float[]{66, 267, 487, 707, 952}) if (Math.abs(q - hx) < Math.abs(best)) best = q - hx; gap = best * w.zoom; }
                float dy = 150 * w.zoom, tip = w.tilt; if (gap != 0) ink.bent(new float[]{h[0], hy, h[0], hy - 0.3f * dy, h[0] + gap - tip * dy, hy - dy, h[0] + gap - tip * dy * 3.4f, hy - dy * 3.4f, tx, y1 + 34, tx, y1 - 10}, 6, 26); else ink.bent(new float[]{h[0], hy, h[0], hy - 40, tx, y1 + 34, tx, y1 - 10}, 4, 30); ink.band(0, 26, INK, in); ink.band(0, 14, c, in); }
            ink.panel("say", x0, y0, x0 + bw, y1); ink.clean();
            if (y1 < h[1] - 40 && !above && !road && !roof) { float th = Math.min(90, h[1] - w.brow(who) - y1 + 14); if (th > 16) ink.part(w.parts, "tail", tx, y1 - 9, h[0] < tx ? 40 : 40, 0, h[0] < tx - 10 ? 1 : h[0] > tx + 10 ? -1 : 1, th / 74, 0); }
            // The name on a strip of tape in their colour.
            float nw = ink.wide(Ink.TITLE, 40, n); ink.bar(x0 + 34 + nw / 2 + 20, y0 + 8, nw + 46, 62, 6, -0.02f, 0x17132a, in); ink.bar(x0 + 34 + nw / 2 + 20, y0 + 5, nw + 36, 50, 4, -0.02f, c, in);
            ink.text(Ink.TITLE, 40, n, x0 + 54, y0 + 20, c == BAND[2] || c == BAND[1] || c == BAND[6] ? INK : PAPER, 1, 99);
            int left = (int) shown;
            for (int i = 0; i < rows.size(); i++) { if (left > 0) ink.text(Ink.BOLD, 54, rows.get(i), x0 + 46, y0 + 98 + i * 68, INK, 1, left); left -= rows.get(i).length(); }
            if (shown >= letters()) { ink.over(RED, 1); ink.part(w.parts, "tail", x0 + bw - 46, y1 - 44 + 5 * (float) Math.sin(time * 6), 45, 0, 0.5f, 0.42f, 0); ink.clean(); }
        }
        /** The picture lies on the page like an old photograph, and moves a little closer while one looks at it. */
        void remember() {
            float in = Math.min(1, seen * 2.5f), e = in * in * (3 - 2 * in), wide = Math.min(ink.W - 56, 1080), high = wide * 0.75f, cy = Math.min(ink.H * 0.44f, w.road - 200) + (1 - e) * 60, z = 0.02f + 0.010f * seen;
            ink.ink(0x14122a, 0.80f * e); ink.fill(w.parts, 0, 0, ink.W, ink.H);
            ink.ink(0xffffff, e); ink.panel("panel", ink.W / 2 - wide / 2, cy - high / 2, ink.W / 2 + wide / 2, cy + high / 2);
            ink.show(w.memory(memory), ink.W / 2 - wide / 2 + 26, cy - high / 2 + 26, ink.W / 2 + wide / 2 - 26, cy + high / 2 - 26, z, z, 1 - z, 1 - z); ink.clean();
        }
        void choices() {
            float y = ink.H - bottom - 330;
            for (int i = 0; i < 2; i++) {
                boolean no = line.ask[i].contains("bench") && !t.spare();
                String s = no ? "A bench (every seat is taken)" : line.ask[i];
                if (no) ink.ink(0xffffff, 0.5f);
                if (!no) paper("say" + (i + 1), s, ink.W / 2, y + i * 172, Math.min(ink.W - 80, 960), 146, i == 0 ? "panel" : "panel", INK, 50);
                ink.clean();
            }
        }
        void choose(int i) { branch = i; sound.play(Sound.PICK, 0.6f, 1, 0); next(); }
        float[] press() { if (asking) { float[] q = App.this.button(line.ask[1].contains("bench") && !t.spare() ? "say1" : at % 2 == 0 ? "say1" : "say2"); return q == null ? null : new float[]{q[0] / ink.k, q[1] / ink.k}; } return new float[]{ink.W / 2, ink.H * 0.5f}; }
    }
    /** What is played or hummed: Ruth's slow one, a note for each beat, 0 for a rest. */
    static final int[] AIR = {67, 0, 67, 72, 0, 71, 69, 0, 67, 0, 64, 67, 0, 0, 65, 0, 65, 69, 0, 67, 65, 0, 64, 0, 62, 60, 0, 0};
    static int deep(int c) { return (int) ((c >> 16 & 255) * 0.72f) << 16 | (int) ((c >> 8 & 255) * 0.68f) << 8 | (int) ((c & 255) * 0.72f); }
    /** Say with choices goes through the button list. */
    class Scene extends Say implements Pressed {
        Scene(String n) { super(story.scene(n), -1, -1, -1, false); }
        Scene(List<Story.Line> l, int a, int b, int x) { super(l, a, b, x, true); }
        Scene(List<Story.Line> l) { super(l, -1, -1, -1, false); }
        public void act(String n) { if (asking && n.startsWith("say")) choose(n.charAt(3) - '0'); }
    }
    List<World.Body> everybody() { List<World.Body> l = new ArrayList<World.Body>(w.bodies); if (w.emilShown) l.add(w.emil); return l; }

    // ---- Seats --------------------------------------------------------------------------------------------------------------------------------------------------------------

    static final float[] SX = {182, 402, 622, 842, 318, 506, 694};
    static float seatY(int i) { return i < Trip.UP ? 458 : 868; }
    /** Puts everybody where the journey says they are. */
    void sync() {
        for (int i = 0; i < Trip.SEATS; i++) if (t.seat[i] >= 0) { World.Body b = w.add(t.seat[i]); b.out = false; b.sit = true; b.tsize = 0.54f; b.tx = SX[i]; b.ty = seatY(i); b.dance = false; }
        w.emilShown = t.emilAboard; w.bench = !t.gone(0);
    }
    void place() { sync(); for (World.Body b : w.bodies) if (!b.out) { b.x = b.tx; b.y = b.ty; b.size = b.tsize; } }

    int picked = -1;
    /** Somebody has just been moved beside somebody who can help. */
    boolean good;
    float hintAge;
    String hint;
    void coach(float dt) { hintAge += dt; }

    /** The player seats people, gives back lost things, and pulls the horn to drive on. */
    class Seats extends Beat implements Pressed {
        /** People standing outside, waiting for a seat. */
        final int[] out;
        final boolean must, rolling;
        World.Body held;
        String thing;
        float gx, gy, downX, downY;
        boolean moved;
        String warn;
        float still;
        List<Integer> left = new ArrayList<Integer>();
        Seats(int[] out, boolean must, boolean rolling) { this.out = out; this.must = must; this.rolling = rolling; }
        void start() {
            view(); w.tpan = 0; picked = -1;
            for (int i = 0; i < out.length; i++) { World.Body b = w.add(out[i]); t.met[out[i]] = true; if (t.seatOf(out[i]) < 0) { stand(b, i); left.add(out[i]); } }
            sync();
            int need = t.goal - t.punched.size();
            if (!rolling && t.place >= 4 && t.driven == 0 && need > 0 && need < 5) hint((need == 1 ? "One more ticket" : need + " more tickets") + (t.BRUNO < 0 ? ", and the road stays open." : ", and the bus stays on the road."), false);
            if (left.isEmpty() && !rolling && t.place > 0 && t.things.contains("shoe") && t.aboard(t.RUTH) && t.step[t.RUTH] == 0 && save.coach && !save.taught.contains("coach2")) { teach("coach2"); interrupt(); beats.addFirst(new Scene("coach2")); }
        }
        void stand(World.Body b, int i) { b.out = true; b.sit = false; b.tsize = 0.6f; b.tx = 150 + i * 245; b.ty = (ink.H - w.road) * 0.70f; b.look(0); }
        void step(float dt) {
            // They stand still on the screen while the camera swings back to the bus.
            for (int i = 0; i < out.length; i++) if (left.contains(out[i])) { World.Body b = w.body(out[i]); if (b != null && !b.held) b.tx = 150 + i * 245 + w.pan; }
            still = held != null || thing != null || picked >= 0 ? 0 : still + dt;
            if (held != null) { held.x += (gx - held.x) * Math.min(1, dt * 30); held.y += (gy - held.y) * Math.min(1, dt * 30); }
        }
        int seatAt(float x, float y) {
            float bx = w.inX(x) - w.busX(), by = w.inY(y) - w.busY();
            int best = -1; float d = 135 * 135;
            for (int i = 0; i < Trip.SEATS; i++) { if (t.gone(i)) continue; float dx = bx - SX[i], dy = (by - (seatY(i) - 170)) * 0.7f, q = dx * dx + dy * dy; if (q < d) { d = q; best = i; } }
            return best;
        }
        World.Body bodyAt(float x, float y) {
            World.Body best = null; float d = 1e9f;
            for (World.Body b : w.bodies) {
                float fx = w.footX(b), fy = w.footY(b) - (b.sit ? 175 : 205), dx = Math.abs(w.inX(x) - fx), dy = Math.abs(w.inY(y) - fy);
                if (dx < 100 && dy < 205 && dx + dy * 0.4f < d) { d = dx + dy * 0.4f; best = b; }
            }
            return best;
        }
        boolean touch(int kind, float x, float y) {
            if (warn != null) return true;
            if (kind == DOWN) {
                downX = x; downY = y; moved = false;
                if (left.isEmpty()) for (int i = 0; i < t.things.size(); i++) if (Math.abs(x - thingX(i)) < 75 && Math.abs(y - thingY()) < 80) { thing = t.things.get(i); gx = x; gy = y; sound.play(Sound.PICK, 0.5f, 1.1f, 0); return true; }
                World.Body b = bodyAt(x, y);
                if (b != null) { held = b; b.held = true; sound.play(Sound.PICK, 0.5f, 0.95f + b.who * 0.02f, 0); p.tick(0.2f); follow(x, y); }
                else if (w.emilShown && Math.abs(w.inX(x) - w.footX(w.emil)) < 80 && Math.abs(w.inY(y) - w.footY(w.emil) + 170) < 190) picked = picked == t.EMIL ? -1 : t.EMIL;
                else picked = -1;
            } else if (kind == MOVE) {
                if (Math.hypot(x - downX, y - downY) > 26) moved = true;
                if (thing != null) { gx = x; gy = y; }
                if (held != null) { if (moved) { follow(x, y); picked = held.who; } }
            } else {
                if (thing != null) { String g = thing; thing = null; if (kind == UP) give(g, x, y); }
                if (held != null) { World.Body b = held; held = null; b.held = false; if (moved && kind == UP) drop(b, x, y); else { if (kind == UP && !moved) { picked = picked == b.who ? -1 : b.who; } home(b); } }
            }
            return true;
        }
        void follow(float x, float y) { if (held.out) { gx = w.inX(x) + w.pan; gy = w.inY(y) - w.road + 190; } else { gx = w.inX(x) - w.busX(); gy = w.inY(y) - w.busY() + 170; } if (!moved) { gx = held.x; gy = held.y; } }
        void home(World.Body b) { int s = t.seatOf(b.who); if (s >= 0) { b.tx = SX[s]; b.ty = seatY(s); } }
        void drop(World.Body b, float x, float y) {
            int to = seatAt(x, y), from = t.seatOf(b.who);
            if (to < 0) {
                if (from >= 0 && w.inY(y) > w.road - 60 && !rolling) { if (b.who == t.PIA && !t.done(t.VIKTOR)) { say(b.who, "I'm eight. I'm not getting off HERE."); home(b); return; }
                    if (from >= 0 && b.who == t.SAMI) { say(b.who, "My stop is the sea. It says so on my ticket."); home(b); return; } if (t.done(b.who) && b.who != t.BRUNO) {
                        // Said once: somebody would be left without the only one who can help.
                        int q = t.needed(b.who); if (q >= 0 && asked.add(b.who)) { home(b); sound.play(Sound.NO, 0.4f, 1, 0); hint("Only " + story.name.get(b.who) + " can help " + story.name.get(q) + "!", false); return; }
                        bye(b, from); return; } say(b.who, "This isn't my stop."); }
                home(b); return;
            }
            int there = t.seat[to];
            if (there == b.who) { home(b); return; }
            if (from < 0 && there >= 0) {
                // A full bus: only somebody whose story is told makes room.
                int e = -1; for (int i = 0; i < Trip.SEATS; i++) if (t.seat[i] < 0 && !t.gone(i)) { e = i; break; }
                if (e >= 0) { t.seat[e] = there; t.seat[to] = b.who; } else { sound.play(Sound.NO, 0.5f, 1, 0); hint("Every seat is taken.", false); return; }
            } else { t.seat[to] = b.who; if (from >= 0) t.seat[from] = there; }
            if (from < 0) { b.x = b.x - w.pan - w.busX(); b.y = b.y + w.road - w.busY(); b.out = false; left.remove(Integer.valueOf(b.who)); sound.play(Sound.BELL, 0.5f, 1, 0); }
            b.hop = 0.5f; b.made = 0.30f; if (there >= 0 && w.body(there) != null) w.body(there).made = 0.30f;
            sync(); if (matched(to) || there >= 0 && from >= 0 && matched(from)) { sound.play(Sound.MATCH, 0.7f, 1, 0); b.mood = "glad"; good = true; } else b.mood = "calm";
            sound.play(Sound.SIT, 0.6f, 0.95f + to * 0.02f, 0); p.tick(0.4f);
            picked = -1;
        }
        boolean matched(int s) { for (Trip.Event e : t.plan()) if ((e.kind == Trip.PASS || e.kind == Trip.BETWEEN || e.kind == Trip.REST) && (e.a == t.seat[s] || e.b == t.seat[s] || e.c == t.seat[s] || e.d == t.seat[s])) return true; int l = s == 0 ? -1 : s == Trip.UP ? t.emilAboard ? t.EMIL : -1 : t.seat[s - 1], q = s == Trip.UP - 1 || s == Trip.SEATS - 1 ? -1 : t.seat[s + 1]; return match(t.seat[s], l) || match(t.seat[s], q); }
        private final java.util.Set<Integer> asked = new java.util.HashSet<Integer>();
        void bye(World.Body b, int from) {
            t.seat[from] = -1; b.y = b.y + w.busY() - w.road; b.x = b.x + w.busX() + w.pan; b.out = true; b.sit = false; b.tsize = 0.6f; b.tx = -260; b.ty = (ink.H - w.road) * 0.6f; b.mood = "glad"; b.hop = 1; b.look(-1); picked = -1;
            sound.play(Sound.DOOR, 0.5f, 1, 0);
            say(b.who, bye(b.who));
        }
        String bye(int r) { return r == t.GOAT ? "Meh!" : t.BRUNO >= 0 ? (r % 2 == 0 ? "I'll walk from here. I like walking. Thank you!" : "This will do nicely. Somebody else needs the seat.") : r % 3 == 0 ? "I'll walk the rest. See you all at the sea!" : r % 3 == 1 ? "Somebody else can have my seat. See you at the sea!" : "Thank you, driver! See you at the sea!"; }
        void give(String g, float x, float y) {
            World.Body b = bodyAt(x, y);
            int r = b != null ? b.who : w.emilShown && Math.abs(w.inX(x) - w.footX(w.emil)) < 90 && Math.abs(w.inY(y) - w.footY(w.emil) + 170) < 200 ? t.EMIL : -1;
            if (r < 0) return;
            // The parcel is for both brothers, and Ivo reads out the label.
            if (g.equals("parcel") && r == t.MILAN && t.aboard(t.IVO)) r = t.IVO;
            final Trip.Event e = t.give(g, r);
            if (e == null) { say(r, r == t.EMIL ? "Not mine. Somebody left it behind." : story.no.get(r == t.GOAT ? "goat" : g)); sound.play(Sound.NO, 0.5f, 1, 0); return; }
            interrupt(); help(e);
        }
        void interrupt() { done = true; first(new Seats(out, must, rolling)); }
        void say(int r, String s) { bubbleWho = r; bubble = s; bubbleAge = 0; World.Body b = w.body(r); if (b != null) { b.mood = "talk"; } sound.say(r, s.length()); }
        public void act(String n) {
            if (n.equals("horn")) {
                if (must && !left.isEmpty()) { sound.play(Sound.NO, 0.5f, 1, 0); hint("Drag " + story.name.get(left.get(0)) + " to a seat.", false); return; }
                if (!left.isEmpty()) { warn = "Drive on without " + names(left) + "?"; return; }
                go();
            } else if (n.equals("yes")) { warn = null; go(); }
            else if (n.equals("no")) warn = null;
        }
        void go() { done = true; picked = -1; bubble = null; for (int r : left) { World.Body b = w.body(r); if (b != null) { b.mood = "sad"; b.look(1); } } if (hint != null) hint = null; sound.play(Sound.HORN, 0.9f, 1, 0); p.tick(0.8f); horn = time; }
        float[] press() { return null; }
        float thingY() { return ink.H - bottom - 118; }
        float thingX(int i) { return 92 + i * Math.min(150, (ink.W - 420) / Math.max(1, t.things.size() - 1f)); }

        /** Whose wish the others answer while nobody is lifted. */
        int shown() { return -1; }
        void draw() {
            // Free seats glow while somebody is carried.
            if (held != null && moved) for (int i = 0; i < Trip.SEATS; i++) if (t.seat[i] < 0 && !t.gone(i) || i == seatAt(lastX, lastY)) { ink.ink(i == seatAt(lastX, lastY) ? 0xffe27a : 0xffffff, i == seatAt(lastX, lastY) ? 0.75f : 0.4f); ink.mid(w.parts, "glow", w.busX() + SX[i], w.busY() + seatY(i) - 130, 1.15f, 0); ink.clean(); }
            int about = held != null && moved ? held.who : picked;
            threads();
            thoughts(about >= 0 ? about : shown());
            w.flat();
            float rackY = thingY();
            if (left.isEmpty()) {
                ink.part(w.parts, "rack", 0, rackY + 26, 0, 40, Math.min(1, (ink.W - 330) / 1080), 1, 0);
                for (int i = 0; i < t.things.size(); i++) if (!t.things.get(i).equals(thing)) ink.mid(w.parts, t.things.get(i), thingX(i), rackY - 26, 0.72f, 0);
            }
            float d = button("horn", ink.W - 168, ink.H - bottom - 130, 290, 210), pulse = left.isEmpty() && held == null && still > 5 ? 0.05f * (float) Math.sin(time * 5) : 0;
            boolean grey = must && !left.isEmpty();
            if (!grey) { ink.ink(0xffe9a8, 0.45f + pulse * 4); ink.mid(w.parts, "glow", ink.W - 168, ink.H - bottom - 130, 1.5f, 0); ink.clean(); }
            if (grey) ink.over(0x8a8290, 0.55f);
            ink.mid(w.parts, "horn", ink.W - 168, ink.H - bottom - 130, (0.86f + pulse) * (1 - 0.08f * d), -0.10f - 0.05f * d); ink.clean();
            if (!grey && !rolling) tag("Drive on", ink.W - 168, ink.H - bottom - 40);
            if (about >= 0) card(about);
            if (held != null) { w.camera0(); w.person(held); w.flat(); }
            if (thing != null) ink.mid(w.parts, thing, gx, gy - 40, 0.9f, 0.06f * (float) Math.sin(time * 6));
            if (warn != null) {
                float y = ink.H * 0.42f; ink.ink(0x1a1530, 0.45f); ink.fill(w.parts, 0, 0, ink.W, ink.H); ink.clean(); buttons.clear();
                ink.panel("panel", 50, y - 150, ink.W - 50, y + 330);
                List<String> l = ink.wrap(Ink.BOLD, 54, warn, ink.W - 220); for (int i = 0; i < l.size(); i++) ink.middle(Ink.BOLD, 54, l.get(i), ink.W / 2, y - 60 + i * 66, INK, 1);
                paper("no", "Wait", ink.W * 0.29f, y + 210, 330, 150, "dark", 0xfff4d8, 54); paper("yes", "Drive on", ink.W * 0.69f, y + 210, 400, 150, "red", 0xfff4d8, 54);
            }
        }
    }
    float horn = -9;
    String names(List<Integer> l) { StringBuilder b = new StringBuilder(); for (int i = 0; i < l.size(); i++) b.append(i == 0 ? "" : i == l.size() - 1 ? " and " : ", ").append(story.name.get(l.get(i))); return b.toString(); }

    /** What somebody asks for. */
    Story.Want wants(int r) { return r == Story.YOU || r == t.EMIL && !t.asks() || r >= story.id.size() ? null : t.mind(r); }
    /** Whether somebody can help with it. Nadia can't tell of the night she was born before she knows which one it was. */
    /** What somebody is seen to know. Emil and Nadia have yet to learn some of it. */
    List<String> knows(int r) { List<String> o = new ArrayList<String>(); for (String k : story.knows.get(r)) if (knownBy(r, k)) o.add(k); return o; }
    boolean knownBy(int r, String icon) { return r >= 0 && r < story.id.size() && story.knows.get(r).contains(icon) && !(r == t.EMIL && icon.equals("baby") && !t.done(t.NADIA)) && !(r == t.NADIA && icon.equals("moon") && t.step[r] < 1); }
    /** Two neighbours who, as far as anybody can see, have something to talk about. */
    boolean match(int a, int b) { if (a < 0 || b < 0) return false; Story.Want x = wants(a), y = wants(b); return x != null && knownBy(b, x.icon) || y != null && knownBy(a, y.icon) || x != null && x.icon.equals("brother") && (b == t.IVO || b == t.MILAN); }
    /** A golden thread between neighbours who will talk about it when the bus drives. */
    void threads() {
        // Three or four who pass words along, and one who may sleep: only the seating as a whole shows it.
        for (Trip.Event e : t.plan()) {
            World.Body a = w.body(e.a), b = e.b < 0 ? null : w.body(e.b);
            if (e.kind == Trip.REST && a != null && !a.held) { ink.ink(0xffe27a, 0.6f); ink.mid(w.parts, "glow", w.footX(a) + 72, w.footY(a) - 300, 0.95f + 0.06f * (float) Math.sin(time * 4), 0); ink.clean(); }
            if ((e.kind == Trip.PASS || e.kind == Trip.BETWEEN) && a != null && b != null && !a.held && !b.held) {
                float x0 = w.footX(a), x1 = w.footX(b), y = w.footY(a) - 196; int n = Math.round(Math.abs(x1 - x0) / 44);
                for (int j = 1; j < n; j++) { float u = (time * 0.25f + j / (float) n) % 1; ink.over(GOLD, 1); ink.mid(w.parts, "dot", x0 + (x1 - x0) * u, y + 18 * (float) Math.sin(u * Math.PI * 3), 0.34f, 0); }
                ink.clean();
            }
        }
        int[][] d = {{t.seat[0], t.seat[1], t.seat[2], t.seat[3]}, {t.emilAboard ? t.EMIL : -1, t.seat[4], t.seat[5], t.seat[6]}};
        List<Trip.Event> plan = t.plan(); java.util.HashSet<Integer> seen = new java.util.HashSet<Integer>();
        for (int[] q : d) for (int i = 0; i + 1 < q.length; i++) if (match(q[i], q[i + 1])) {
            // Everybody talks with one neighbour at a time: a pair that has to wait for its turn is joined by a pale thread.
            boolean turn = false; for (Trip.Event e : plan) turn |= e.a == q[i] && e.b == q[i + 1] || e.b == q[i] && e.a == q[i + 1];
            World.Body a = w.body(q[i]), b = w.body(q[i + 1]);
            if (a == null || b == null || a.held || b.held) continue;
            float x0 = w.footX(a) + 46, x1 = w.footX(b) - 46, y = w.footY(a) - 196;
            // Two tapes, one of each colour, snap together between them.
            int key = q[i] * 64 + q[i + 1]; Float since = bonds.get(key); if (since == null) { bonds.put(key, time); since = time; }
            seen.add(key);
            float g = Math.min(1, (time - since) * 4), snap = (float) Math.sin(Math.min(1, Math.max(0, (time - since - 0.25f) * 3)) * Math.PI) * 26, thick = turn ? 17 : 8, al = turn ? 1 : 0.55f;
            for (int d2 = 0; d2 < 2; d2++) {
                int c = BAND[story.band.get(d2 == 0 ? q[i] : q[i + 1])];
                ink.line(); for (int j = 0; j <= 12; j++) { float u = d2 == 0 ? j / 12f * g : 1 - j / 12f * g; ink.to(x0 - 26 + (x1 - x0 + 52) * u, y + 34 * (float) Math.sin(u * Math.PI) + (d2 == 0 ? 1 : -1) * (thick * 0.72f + snap) * (float) Math.sin(u * Math.PI * 3 + time * 3)); }
                ink.ready(); ink.band(0, thick + 7, INK, al); ink.band(0, thick, c, al);
            }
        }
        bonds.keySet().retainAll(seen);
    }

    private final java.util.HashMap<Integer, Float> bonds = new java.util.HashMap<Integer, Float>();
    private float fading = 1;
    private int thinking = -9; private float thoughtSeen = -9, thoughtAt;
    int bubbleWho = -1; String bubble; float bubbleAge;
    /** What is on everybody's mind; or, when one is lifted or tapped, what all the others know. */
    void thoughts(int about) {
        if (about != thinking || time - thoughtSeen > 0.12f) thoughtAt = time;
        thinking = about; thoughtSeen = time;
        float grow = Math.min(1, 0.25f + (time - thoughtAt) * 6); grow *= 1 + 0.3f * (1 - grow); grow *= fading;
        List<World.Body> l = new ArrayList<World.Body>(w.bodies);
        if (w.emilShown) l.add(w.emil);
        for (World.Body b : l) {
            if (b.held || b.x < -100) continue;
            boolean emil = b == w.emil;
            float[] hd = w.head(b); float x = w.footX(b), y = w.footY(b) - (b.sit ? 300 : 345), hx = w.inX(hd[0]), hy = w.inY(hd[1]) - w.brow(b) / w.zoom, f = 0.1f * (float) Math.sin(time * 1.6f + b.who);
            if (about >= 0 && b.who != about) {
                List<String> k = knows(b.who);
                Story.Want mine = wants(about), theirs = wants(b.who);
                if (theirs != null && knownBy(about, theirs.icon)) {
                    // What this one worries about, the lifted one knows.
                    float s = (0.86f + 0.07f * (float) Math.sin(time * 7)) * grow;
                    ink.ink(0xffe27a, 0.8f); ink.mid(w.parts, "glow", hx + 34, hy - 62, 0.95f, 0); ink.ink(0xffffff, 1);
                    ink.mid(w.parts, "bubble", hx + 34, hy - 62, s, 0); ink.clean(); icon(theirs.icon, hx + 34, hy - 62, 84 * grow);
                }
                int n = 0, m = 0, late = -1; float lx = 0, ly = 0, ls = 0; n = k.size();
                // Two by two on the chest of the one who knows, so that nobody can take them for a neighbour's; what isn't asked for stays pale.
                for (int i = 0; i < k.size(); i++) {
                    boolean hit = mine != null && k.get(i).equals(mine.icon), last = m == n - 1 && n % 2 == 1;
                    float cx = x + (last ? 0 : m % 2 == 0 ? -31 : 31), cy = y + (n > 2 ? 172 : 200) + m / 2 * 58 + f * 14, s = (hit ? 0.78f + 0.07f * (float) Math.sin(time * 7) : 0.46f) * grow, seen = hit || mine == null ? 1 : 0.72f;
                    if (hit) { late = i; lx = cx; ly = cy; ls = s; }
                    else { ink.ink(0xffe9a8, seen); ink.mid(w.parts, "bubble", cx, cy, s, 0); ink.clean(); icon(k.get(i), cx, cy, 92 * s); }
                    m++;
                }
                if (late >= 0) { ink.ink(0xffe27a, 0.85f); ink.mid(w.parts, "glow", lx, ly, 1.0f, 0); ink.ink(0xffe9a8, 1); ink.mid(w.parts, "bubble", lx, ly, ls, 0); ink.clean(); icon(k.get(late), lx, ly, 92 * ls); }
                continue;
            }
            Story.Want a = wants(b.who);
            if (a == null) continue;
            float bx = hx + 34, by = hy - 84 + f * 40 - (ink.wide(Ink.BOLD, 30, a.tag) > 158 ? 32 : 0);
            ink.ink(0xffffff, 1);
            ink.mid(w.parts, "bubble", bx, by, 0.80f * grow, 0); icon(a.icon, bx, by, 78 * grow);
            if (grow > 0.95f) {
                // In two rows if need be, so that neighbours don't cover each other.
                List<String> q = ink.wrap(Ink.BOLD, 30, a.tag, 158); float wd = 0; for (String s : q) wd = Math.max(wd, ink.wide(Ink.BOLD, 30, s) + 22);
                float tall = q.size() * 32 + 4, ly = by + 40 + tall / 2; ink.bar(bx, ly, wd + 8, tall + 8, 8, 0, INK, 1); ink.bar(bx, ly, wd, tall, 5, 0, GOLD, 1);
                for (int i = 0; i < q.size(); i++) ink.middle(Ink.BOLD, 30, q.get(i), bx, ly - tall / 2 + 27 + i * 32, INK, 1);
            }
        }
        if (bubble != null) {
            World.Body b = w.body(bubbleWho);
            bubbleAge += 1 / 60f;
            if (b == null || bubbleAge > 2.2f + bubble.length() * 0.03f) { bubble = null; if (b != null) b.calm(); return; }
            float s = 44, bw = Math.min(700, ink.wide(Ink.TEXT, s, bubble) + 70);
            List<String> r = ink.wrap(Ink.TEXT, s, bubble, bw - 60);
            // Whoever leaves says it up in the sky, so that nobody on board is hidden.
            float h = r.size() * 54 + 44, x = Math.max(bw / 2 + 20, Math.min(ink.W - bw / 2 - 20, w.footX(b))), y = b.out && b.tx < 0 ? slotY() + 172 + h : w.footY(b) - (b.sit ? 350 : 420);
            String who = called(bubbleWho); float nw = ink.wide(Ink.TITLE, 34, who); bw = Math.max(bw, nw + 80); x = Math.max(bw / 2 + 20, Math.min(ink.W - bw / 2 - 20, x));
            ink.panel("panel", x - bw / 2, y - h, x + bw / 2, y);
            ink.bar(x - bw / 2 + nw / 2 + 40, y - h - 4, nw + 40, 52, 6, -0.02f, 0x17132a, 1); ink.bar(x - bw / 2 + nw / 2 + 40, y - h - 7, nw + 30, 42, 4, -0.02f, BAND[story.band.get(bubbleWho)], 1); ink.middle(Ink.TITLE, 34, who, x - bw / 2 + nw / 2 + 40, y - h + 5, PAPER, 1);
            for (int i = 0; i < r.size(); i++) ink.middle(Ink.TEXT, s, r.get(i), x, y - h + 60 + i * 54, INK, 1);
        }
    }

    /** One rider: what is on their mind and what they know about. */
    void card(int r) {
        cardWho = r; cardAge = time; cardIn = Math.min(1, cardIn + 0.11f);
        cardAt(r);
    }
    /** The card slides in from the top, and out again. */
    void cardAway() { if (cardIn <= 0 || time - cardAge < 0.01f) return; cardIn = Math.max(0, cardIn - 0.11f); if (t != null && cardIn > 0) cardAt(cardWho); }
    private void cardAt(int r) {
        float h = 312, late = 1 - cardIn, y0 = slotY() + 74 - late * late * 460, y1 = y0 + h, x1 = Math.min(ink.W - 18, 1100);
        ink.panel("panel", 18, y0, x1, y1);
        head(r, 116, y0 + 122, 1.15f);
        ink.middle(Ink.TITLE, 42, story.name.get(r), 116, y0 + 262, deep(BAND[story.band.get(r)]), 1);
        Story.Want a = wants(r); Story.Role role = story.role[r];
        if (role != null) ink.text(Ink.TITLE, 40, role.job, 240, y0 + 66, 0x7a6a72, 1, 99);
        if (a != null) {
            ink.text(Ink.BOLD, 40, "Needs", 240, y0 + 134, RED, 1, 99);
            List<String> l = ink.wrap(Ink.BOLD, 40, a.help, x1 - 470 - 30);
            ink.mid(w.parts, "bubble", 412, y0 + 124, 0.74f, 0); icon(a.icon, 412, y0 + 124, 72);
            for (int i = 0; i < l.size(); i++) ink.text(Ink.BOLD, 40, l.get(i), 470, y0 + (l.size() > 1 ? 118 : 138) + i * 46, INK, 1, 999);
        } else if (t.done(r)) { ticket(r, 280, y0 + 124, 0.62f, 0.05f); ink.text(Ink.BOLD, 40, "Has a ticket, and is happy.", 350, y0 + 138, INK, 1, 99); }
        List<String> k = knows(r);
        if (!k.isEmpty()) ink.text(Ink.BOLD, 40, "Knows", 240, y0 + 236, 0x1d8a4c, 1, 99);
        float x = 412; for (String q : k) { ink.ink(0xffe9a8, 1); ink.mid(w.parts, "bubble", x, y0 + 218, 0.60f, 0); ink.clean(); icon(q, x, y0 + 218, 58); String n = plain(q); ink.middle(Ink.BOLD, 32, n, x, y0 + 278, INK, 1); x += 158; }
    }
    /** What a picture stands for, in a word. */
    static String plain(String icon) {
        String[] q = {"road the roads", "storm the storm", "home a home", "dance dancing", "ring love", "pencil writing", "letter letters", "music music", "food food", "baby the baby", "sea the sea", "glasses reading", "punch punching", "hand crafts", "clock time", "moon the night", "child children", "cold the cold", "lamp lamps", "bus this bus"};
        for (String s : q) if (s.startsWith(icon + " ")) return s.substring(icon.length() + 1);
        return icon;
    }
    float cardAge = -9, cardIn; int cardWho;

    /** A line at the foot of the screen from the conductor. */
    void hint(String s, boolean onlyCoach) { if (onlyCoach && !save.coach || s.equals(hint) && hintAge < 7) return; if (hint != null && hintAge < 3.5f) { soon = s; return; } hint = s; hintAge = 0; }
    /** What the conductor says next, once the words before it could be read. */
    private String soon;
    void drawHint() {
        // Two things to read at once are too much: a word of advice waits until nobody talks.
        if (hint != null && now instanceof Talking && hintAge < 1) hintAge = 0;
        if (hint == null || hintAge > 7 || now instanceof Talking || !news.isEmpty() && motor.on || time - cardAge < 0.1f || cardIn > 0) return;
        float a = Math.min(1, Math.min(hintAge * 5, (7 - hintAge) * 3)), s = 42;
        List<String> l = ink.wrap(Ink.BOLD, s, hint, ink.W - 300);
        float h = l.size() * 52 + 40, y0 = motor.on ? ink.H - bottom - 370 : slotY() + 136, wd = 0; for (String q : l) wd = Math.max(wd, ink.wide(Ink.BOLD, s, q));
        float x0 = 24, x1 = x0 + wd + 190;
        if (a < 1) y0 -= (1 - a) * 30 * (motor.on ? -1 : 1);
        ink.panel("panel", x0, y0, x1, y0 + Math.max(h, 118));
        head(chapter[1].id.indexOf("emil"), x0 + 74, y0 + Math.max(h, 118) / 2, 0.66f);
        for (int i = 0; i < l.size(); i++) ink.text(Ink.BOLD, s, l.get(i), x0 + 142, y0 + Math.max(h, 118) / 2 + 15 + (i - (l.size() - 1) / 2f) * 52, INK, 1, 999);
    }

    // ---- What comes of a talk ------------------------------------------------------------------------------------------------------------------------------------------------------

    /** Plays an event next: the talk, the change on people's minds, and the punch. */
    void help(final Trip.Event e) {
        final Beat after = new Do() { void run() {
            int[] before = t.step.clone(); String[] icon = new String[32];
            for (int i = 0; i < story.id.size(); i++) icon[i] = t.mind(i) == null ? null : t.mind(i).icon;
            List<Integer> punched = t.apply(e);
            List<Beat> l = new ArrayList<Beat>(); String last = null;
            for (int i = 0; i < story.id.size(); i++) if (t.step[i] > before[i]) {
                helped = true; String s = t.result(e, i);
                if (punched.contains(i)) l.add(new Punch(i, s, e)); else if (s != null && !s.equals(last)) l.add(0, new Came(i, s, icon[i]));
                last = s;
            }
            // Nobody was helped: say plainly who would.
            if (e.kind == Trip.CANT && t.mind(e.a) != null) hint(e.a == t.TILDA && e.b == t.RICO ? "Rico is too shy to talk to Tilda. Sit somebody between them!" : story.name.get(e.a) + " needs " + t.mind(e.a).help + (t.helped(e.a, -1) ? "." : ". Nobody on board can help yet."), false);
            if (l.isEmpty()) return;
            sound.play(Sound.HELP, 0.7f, 1, 0);
            if (motor.on) { motor.rush = 0.8f; sound.play(Sound.WHEE, 0.35f, 1.3f, 0); }
            first(l.toArray(new Beat[0]));
        } };
        first(new Scene(e.lines, e.a, e.b, e.c), after);
        if (e.kind == Trip.HELP || e.kind == Trip.BETWEEN || e.kind == Trip.BROTHERS) sound.play(Sound.WASH, 0.25f, 1, 0);
    }
    boolean helped;

    /** What came of a talk, in one sentence, and what they need next. */
    class Came extends Beat implements Talking {
        final int r; final String words, icon; float out = -1;
        Came(int r, String words, String icon) { this.r = r; this.words = words; this.icon = icon; }
        void start() { World.Body b = w.body(r); if (b != null) { b.mood = "glad"; b.hop = 1; b.up = true; } }
        void step(float dt) {
            if (out < 0 && age > (2.2f + words.length() * 0.04f) * (save.slow ? 1.6f : 1)) out = 0;
            if (out >= 0) { out += dt; if (out > 0.25f) { done = true; if (t.mind(r) != null) { lately = r; bump2 = 1; sound.play(Sound.STAMP, 0.4f, 1.2f, 0); } World.Body b = w.body(r); if (b != null) b.calm(); } }
        }
        boolean touch(int k, float x, float y) { if (k == DOWN && age > 0.4f && out < 0) out = 0; return true; }
        void draw() {
            w.flat();
            float in = World.ease(Math.min(1, age * 4)) * (out < 0 ? 1 : 1 - World.ease(out * 4)), wd = Math.min(ink.W - 48, 1060), x0 = ink.W / 2 - wd / 2, tx = x0 + 268, room = wd - 300;
            List<String> l = ink.wrap(Ink.BOLD, 52, words, room); Story.Want a = t.mind(r);
            float h = 90 + l.size() * 60 + (a == null ? 0 : 84), y1 = ink.H - bottom - 60 + (1 - in) * (h + 160), y0 = y1 - Math.max(h, 250);
            ink.panel("panel", x0, y0, x0 + wd, y1);
            head(r, x0 + 122, (y0 + y1) / 2 + 26, 1.35f);
            // Their wish, and a green tick over it.
            ink.mid(w.parts, "bubble", x0 + 204, y0 + 58, 0.66f, 0); icon(icon, x0 + 204, y0 + 58, 64);
            float v = Math.max(0, Math.min(1, (age - 0.3f) * 4)); if (v > 0) tick(x0 + 212, y0 + 62, 0.95f, v);
            if (a != null && v > 0) { float hw = ink.wide(Ink.TITLE, 44, "Half a ticket!"); ink.bar(x0 + wd - hw / 2 - 60, y0 - 8, hw + 150, 84, 8, 0.02f, INK, in); ink.bar(x0 + wd - hw / 2 - 60, y0 - 8, hw + 132, 66, 6, 0.02f, BAND[story.band.get(r)], in); ink.middle(Ink.TITLE, 44, "Half a ticket!", x0 + wd - hw / 2 - 20, y0 + 8, INK, in); if (in > 0.9f) halfTicket(r, x0 + wd - hw - 84, y0 - 12, 0.62f, -0.1f); }
            for (int i = 0; i < l.size(); i++) ink.text(Ink.BOLD, 52, l.get(i), tx, y0 + 84 + i * 60, INK, 1, 999);
            if (a != null && age > 0.9f) { String s = "Next: " + a.help; float z = Math.min(40, 40 * (room - 80) / ink.wide(Ink.BOLD, 40, s)), y = y0 + 84 + l.size() * 60 + 14; ink.mid(w.parts, "bubble", tx + 34, y - 12, 0.56f, 0); icon(a.icon, tx + 34, y - 12, 54); ink.text(Ink.BOLD, z, s, tx + 84, y + 2, 0x7a5a6a, 1, 999); }
        }
        float[] press() { return new float[]{500, 900}; }
    }
    /** A tick of green tape, laid from left to right. */
    void tick(float x, float y, float s, float far) {
        float[] q = {x - 46 * s, y - 2 * s, x - 12 * s, y + 34 * s, x + 52 * s, y - 46 * s}; float k = far < 0.4f ? far / 0.4f : 1, m = far < 0.4f ? 0 : (far - 0.4f) / 0.6f;
        ink.line(); ink.to(q[0], q[1]); ink.to(q[0] + (q[2] - q[0]) * k, q[1] + (q[3] - q[1]) * k); if (m > 0) ink.to(q[2] + (q[4] - q[2]) * m, q[3] + (q[5] - q[3]) * m); ink.ready(); ink.band(0, 34 * s, INK, 1); ink.band(0, 22 * s, 0x25b062, 1);
    }

    /** A wish has come true: a picture of it, who helped, and a tap that punches the ticket. */
    class Punch extends Beat implements Talking {
        final int r; final String words; float hit = -1;
        private final World.Body a, b;
        Punch(int r, String words, Trip.Event e) {
            this.r = r; this.words = words == null ? story.name.get(r) + " is happy!" : words;
            a = w.fresh(r); int h = t.helper[r]; b = h < 0 ? null : w.fresh(h);
            for (World.Body q : new World.Body[]{a, b}) if (q != null) { q.out = true; q.sit = false; q.mood = "glad"; q.look(q == a ? 1 : -1); q.face = q.tface; q.up = true; for (Story.Line l : e.lines) if (l.who == q.who && l.act != null) q.act = l.act; }
            if (b == null) a.look(0);
            if (this.words.contains("danc")) { if (b != null && b.act != null && !b.act.equals("play")) b.act = null; for (World.Body q : new World.Body[]{a, b}) if (q != null && q.act == null || q == a) { q.act = null; q.dance = true; q.role = World.FREE; } }
        }
        /** Which ticket on the string this is. */
        int n(int r) { return Math.max(0, t.punched.indexOf(Integer.valueOf(r))); }
        void start() { flying = r; view(); }
        boolean touch(int k, float x, float y) { if (k == DOWN && age > 0.7f && hit < 0) { hit = 0; sound.play(Sound.PUNCH, 1, 1, 0); p.tick(1); } return true; }
        void step(float dt) {
            w.step(a, dt); if (b != null) w.step(b, dt);
            if (hit >= 1.1f) { coach("coach4"); if (t.punched.size() == t.goal && n(r) == t.goal - 1) hint(t.BRUNO < 0 ? "Nine tickets! The road stays open! Who else can we help?" : "Nine tickets! We keep the bus! Who else can we help?", false); }
            if (hit < 0 && age > (save.slow ? 11 : 8)) touch(DOWN, 0, 0);
            if (hit >= 0) { hit += dt; if (hit > 0.35f && hit - dt <= 0.35f) sound.play(Sound.WASH, 0.7f, 1, 0); if (hit > 1.15f) { done = true; flying = -1; bump = 1; sound.play(Sound.STAMP, 0.4f, 1.3f, 0); } }
        }
        void draw() {
            w.flat();
            float in = World.ease(Math.min(1, age / 0.35f)), q = hit < 0.45f ? 0 : Math.min(1, (hit - 0.45f) / 0.6f), e = q * q * (3 - 2 * q), gone = Math.max(0, Math.min(1, (hit - 0.4f) * 4));
            int n = n(r), c = BAND[story.band.get(r)];
            float wd = Math.min(ink.W - 70, 940), ph = Math.min(wd * 0.62f, ink.H * 0.27f), z = 56; List<String> l = ink.wrap(Ink.TITLE, z, words, wd - 90);
            String thanks = t.helper[r] < 0 ? null : "Thanks to " + story.name.get(t.helper[r]);
            float text = 50 + l.size() * 66 + (thanks == null ? 0 : 58), all = ph + 26 + text + 300, y0 = Math.max(slotY() + 134, (ink.H - all) * 0.42f) + (1 - in) * 260, x0 = ink.W / 2 - wd / 2, ty = y0 + ph + 26 + text + 130;
            ink.ink(0x1a1530, 0.55f * in * (1 - Math.max(e, gone))); ink.fill(w.parts, 0, 0, ink.W, ink.H); ink.clean();
            if (gone < 1) {
                ink.ink(0xffffff, in * (1 - gone)); ink.panel("panel", x0, y0, x0 + wd, y0 + all);
                if (gone <= 0 && in > 0.6f) {
                    place(w.land.n, w.homeward, x0 + 26, y0 + 26, x0 + wd - 26, y0 + ph + 26); ink.fill(x0 + 26, y0 + 26, x0 + wd - 26, y0 + ph + 26, Folk.mix(c, PAPER, 0.7f), 0.5f);
                    float s = ph / 560, foot = y0 + ph + 6; if (b != null) w.person(b, ink.W / 2 + 150 * s, foot, 0.80f * s, 0xffffff); w.person(a, ink.W / 2 - (b == null ? 0 : 150 * s), foot, 0.80f * s, 0xffffff);
                    for (int i = 0; i < 14; i++) { float u = age * 0.5f + i * 0.31f, v = u % 1; ink.bar(x0 + 60 + (i * 211 + (int) u * 97) % (wd - 120), y0 + 40 + v * (ph - 30), 26, 12, 3, u * 5 + i, BAND[i % 7], Math.min(1, (1 - v) * 4)); }
                }
                ink.clean();
                for (int i = 0; i < l.size(); i++) ink.middle(Ink.TITLE, z, l.get(i), ink.W / 2, y0 + ph + 26 + 74 + i * 66, INK, in * (1 - gone));
                if (thanks != null) ink.middle(Ink.BOLD, 46, thanks, ink.W / 2, y0 + ph + 26 + 74 + l.size() * 66 - 4, deep(BAND[story.band.get(t.helper[r])]), in * (1 - gone));
            }
            float x = ink.W / 2 + (slotX(n) - ink.W / 2) * e, y = ty + (slotY() - ty) * e, s = (1.45f + (0.62f - 1.45f) * e) * (0.6f + 0.4f * in), a = -0.08f * (1 - e);
            if (hit > 0.05f) { ink.ink(c, Math.max(0, 0.9f - hit)); ink.mid(w.parts, "glow", x, y, 2 + hit * 14, 0); ink.clean(); }
            ink.ink(c, 1); ink.over(c, 0.35f); ink.mid(w.parts, "ticket", x, y, s, a); ink.clean();
            head(r, x, y, s * 0.55f);
            if (hit >= 0) ink.part(w.parts, "hole", x, y, 20, 75, s * 0.85f, s * 0.85f, a);
            if (hit < 0.5f && in >= 1) {
                float open = hit < 0 ? 20 + 8 * (float) Math.sin(time * 4) : hit < 0.1f ? 0 : (hit - 0.1f) * 300;
                ink.mid(w.parts, "punch", x + 190 + open, y - 40, 0.8f, 1.2f);
                if (hit < 0 && (age > 2.6f || !save.taught.contains("punch"))) ink.mid(w.parts, "finger", x + 70, y + 96 + 16 * (float) Math.sin(time * 5), 0.9f, -0.3f);
            }
            if (hit > 0.2f) teach("punch");
        }
        float[] press() { return hit < 0 ? new float[]{ink.W / 2, ink.H * 0.6f} : null; }
    }
    /** Something the conductor says once in a player's life, and only while he may. */
    void coach(String s) { if (save.coach && t.emilAboard && story.scenes.containsKey(s) && !save.taught.contains(s)) { teach(s); beats.addFirst(new Scene(s)); } }
    void teach(String k) { if (save.taught.add(k)) keep(); }

    // ---- Moving ------------------------------------------------------------------------------------------------------------------------------------------------------------------------

    /** A stretch of road with all its talks. The player drives, the others talk. */
    class Drive extends Beat {
        final int number, of;
        final String to;
        float least = 1.3f;
        Drive(int number, int of, String to) { this.number = number; this.of = of; this.to = to; }
        void start() {
            helped = false;
            for (World.Body b : w.bodies) if (b.out) b.tx -= 3000;
            motor.start(900); motor.making = true;
            view(); w.tpan = 0;
            if (number == of - 1) w.prepare(to);
        }
        /** Before each talk there is a while for the road alone. */
        void talk(final Trip.Event e, final float free) { help(e); first(new Road(free)); }
        private boolean far;
        /** Enough tape on board: two who would have had to wait are tied together, and talk as well. */
        Beat more() {
            return new Beat() {
                Trip.Event e; World.Body a, b;
                void start() {
                    if (rolls >= TIE) e = t.tied(!far);
                    if (e != null && !t.beside(e.a, e.b)) far = true;
                    if (e == null) { done = true; return; }
                    rolls -= TIE; ties++; a = w.body(e.a); b = w.body(e.b); sound.play(Sound.HELP, 0.7f, 1.15f, 0); p.tick(0.6f);
                    if (save.taught.add("tie") || save.taught.add("tie2")) keep();
                }
                void step(float d) { if (age > 1.5f) { done = true; first(more()); talk(e, 0); } }
                void draw() {
                    w.flat(); if (e == null) return;
                    banner("Tape for one more talk!", ink.H * 0.27f);
                    float[] g = w.head(a), h = w.head(b); float y = ink.H - bottom - 60;
                    for (int i = 0; i < TIE; i++) {
                        float x = rollX(rolls + i), u = Math.max(0, Math.min(1, (age - i * 0.06f) / 0.5f)), v = Math.max(0, Math.min(1, (age - 0.35f - i * 0.06f) / 0.5f)), up = 125 * w.zoom + (i - TIE / 2f) * 15 * w.zoom;
                        // From the row up to the one, and round both.
                        ink.line(); for (int j = 0; j <= 20; j++) { float q = v + (u - v) * j / 20f; ink.to(x + (g[0] - x) * q, y + (g[1] + up - y) * q - 160 * q * (1 - q)); } if (v < 1) { ink.ready(); ink.band(0, 22, INK, 1); ink.band(0, 14, World.REEL[i % 5], 1); }
                        if (v > 0) { float x0 = Math.min(g[0], h[0]) - 74 * w.zoom, x1 = Math.max(g[0], h[0]) + 74 * w.zoom; float e2 = g[0] < h[0] ? x0 + (x1 - x0) * v : x1 - (x1 - x0) * v, y0 = g[1] + up, y1 = h[1] + up; ink.line(); ink.to(g[0] < h[0] ? x0 : x1, g[0] < h[0] == true ? y0 : y0); ink.to(e2, y0 + (y1 - y0) * v); ink.ready(); ink.band(0, 15 * w.zoom + 4, INK, 1); ink.band(0, 15 * w.zoom, World.REEL[i % 5], 1); }
                    }
                }
            };
        }
        List<Trip.Event> plan;
        void step(float dt) {
            if (age > least && plan == null) {
                for (int i = w.bodies.size() - 1; i >= 0; i--) if (w.bodies.get(i).out) w.bodies.remove(i);
                plan = t.plan();
                int helps = 0; for (Trip.Event e : plan) if (e.kind != Trip.CANT && e.kind != Trip.QUARREL) helps++;
                quietRun = helps == 0 ? quietRun + 1 : 0;
                done = true;
                List<Beat> l = new ArrayList<Beat>();
                l.add(new Beat() { void start() { t.driven++; save.trip = snapshot(); keep(); } void step(float d) { if (age > 0.4f) done = true; } });
                // Three talks that help on one stretch: that is as good as a seating gets, and the bus lets everybody know.
                if (helps >= 3) l.add(0, new Beat() {
                    void start() { view(); sound.play(Sound.HORN, 0.7f, 1.12f, 0); sound.play(Sound.HELP, 0.7f, 1, 0); p.tick(0.6f); glint = 0; hint("The whole bus talked! Well seated!", false); for (World.Body b : w.bodies) if (!b.out) { b.mood = "glad"; b.act = "cheer"; } }
                    void step(float d) { int k = (int) (age / 0.16f); if (k != (int) ((age - d) / 0.16f) && k < w.bodies.size()) w.bodies.get(k).hop = 1; if (age > 1.6f) { done = true; for (World.Body b : w.bodies) { b.calm(); b.act = null; } } }
                });
                first(l.toArray(new Beat[0]));
                first(more());
                for (int i = plan.size() - 1; i >= 0; i--) talk(plan.get(i), i == 0 ? 3 : 4.6f);
                if (plan.isEmpty()) first(new Road(4));
            }
        }
    }
    /** The road alone: wild for a while, and then it evens out, so that the bus can drive herself while they talk. */
    class Road extends Beat {
        final float wild; boolean even; float end;
        Road(float wild) { this.wild = wild; }
        void start() { motor.making = wild > 0; }
        void step(float dt) {
            if (!even && age > wild) { even = true; motor.smooth(); end = motor.clear(); }
            if (even && w.travelled > end - 300 && !motor.air) done = true;
        }
    }
    int quietRun;

    /**
     * Between two stretches: a run-up, a ramp, and the bus is in the air. Time nearly stands still, everybody floats out of their seat, and whoever
     * is quick puts them down somewhere else. A faster run-up keeps her up longer.
     */
    class Leap extends Seats {
        boolean up; float ramp, run, over, from, tall, dist; private float tilt0; boolean moved1, land, told; float long1 = 7; int used;
        Leap() { super(new int[0], false, true); }
        void start() {
            picked = -1; sync(); w.tpan = 0;
            if (!motor.on) { motor.start(900); }
            motor.smooth(); view();
            for (World.Body b : w.bodies) b.out = false;
            ramp = Math.max(motor.clear() + 300, w.travelled + 1700);
            motor.put(World.HILL, ramp, 1500, 260); ramp += 1400;
            motor.put(World.RAMP, ramp, 3000, 760);
        }
        float lip() { return ramp + 3000 * 0.72f; }
        void step(float dt) {
            if (!up) {
                if (w.travelled + 900 > lip()) {
                    // Off the edge.
                    up = true; run = Math.max(0, Math.min(1, (motor.v - 700) / 1000)); over = 0; from = w.high; tall = 900 + 700 * run; motor.reels.clear(); long1 = 7 + 0.9f * rolls; used = rolls; rolls = 0; good = false; dist = 5200; tilt0 = w.tilt; motor.on = false; motor.air = true;
                    w.wide(); sound.play(Sound.WHEE, 0.8f, 0.9f + 0.2f * run, 0); sound.play(Sound.HELP, 0.4f, 1.3f, 0); p.tick(0.8f); w.vloose = 7;
                    for (World.Body b : everybody()) b.mood = (b.who + used) % 3 == 0 ? "wow" : (b.who + used) % 3 == 1 ? "glad" : "calm";
                    hint = null;
                }
                return;
            }
            // The ramp sinks away under her.
            for (World.Bump b : w.bumps) b.high *= Math.max(0, 1 - dt * 3.5f);
            super.step(dt);
            float time = long1;
            // The first time she waits up there until somebody has been moved.
            boolean wait = !save.taught.contains("leap") && over > 0.42f && !good && one() != null;
            float slow = land ? 5 : wait ? 0 : held != null ? 0.6f : 1;
            if (over < 0.12f || over > 0.90f) slow = Math.max(slow, 1.8f);
            over += dt / time * slow;
            float u = Math.min(1, over);
            w.speed = u < 0.1f || u > 0.92f ? 900 : 260;
            w.high = from * (1 - u) + tall * 4 * u * (1 - u); w.climb += (Math.max(0, w.high - Math.max(0, Math.min(150, w.road - 1012 - slotY() - 250))) - w.climb) * Math.min(1, dt * 12);
            w.tilt = tilt0 * Math.max(0, 1 - u * 9) + 0.07f * (float) Math.sin(App.this.time * 0.9f) - 0.13f * Math.max(0, (u - 0.85f) / 0.15f);
            float a = Math.min(1, Math.min(u * 9, (1 - u) * 14)); for (World.Body b : everybody()) { if (!b.out) b.air = a; if (u > 0.08f && b.mood.equals("wow") && age > 1) b.calm(); }
            w.driver.air = 0; w.loose = a * 1.6f; w.vloose = 0;
            if (u >= 1 && held == null || u >= 1 && land) { down(); }
        }
        void down() {
            if (held != null) { held.held = false; home(held); held = null; }
            if (good) teach("leap");
            up = false; done = true; picked = -1; bubble = null; w.high = 0; motor.on = true; motor.air = false; motor.v = 1300; motor.vy = 0; motor.start(1300); motor.making = true; view();
            sound.play(Sound.BUMP, 1, 0.8f, 0); sound.play(Sound.DOOR, 0.3f, 0.8f, 0); p.tick(1); w.jolt(1.3f); w.shake = 16;
            for (World.Body b : everybody()) b.mood = "glad";
            then1(new Pause(0.5f) { void step(float dt) { super.step(dt); if (done) for (World.Body b : everybody()) b.calm(); } });
        }
        void then1(Beat b) { first(b); }
        void interrupt() { motor.on = true; motor.air = false; w.high = 0; w.climb = 0; motor.start(1100); view(); w.jolt(1); for (World.Body b : everybody()) b.air = 0; done = true; first(new Leap()); }
        void drop(World.Body b, float x, float y) { super.drop(b, x, y); moved1 = true; }
        boolean touch(int kind, float x, float y) { return !up || super.touch(kind, x, y); }
        public void act(String n) { if (n.equals("horn") && up && over > 0.15f) land = true; else if (!n.equals("horn")) super.act(n); }
        void draw() {
            if (up) {
                super.draw();
                // The landing comes nearer: a strip that gets shorter.
                float x0 = 40, x1 = ink.W - 40, y = ink.H - bottom - 26, u = 1 - Math.min(1, over); ink.bar((x0 + x1) / 2, y, x1 - x0, 22, 8, 0, 0x17132a, 0.7f); ink.bar(x0 + (x1 - x0) * u / 2, y, (x1 - x0) * u, 14, 5, 0, u < 0.2f ? RED : GOLD, 1); for (int i = 0; i < used; i++) { float rx = x0 + (x1 - x0) * (i + 0.5f) / Math.max(1, used); if (rx < x0 + (x1 - x0) * u) w.reel2(rx, y, 0.42f, World.REEL[i % 5]); }
                tag("Land", ink.W - 150, y - 62);
                int[] o = save.taught.contains("leap") || good || over < 0.12f ? null : one();
                if (o != null) {
                    if (!told) { told = true; hint(story.name.get(o[1]) + " can help " + story.name.get(o[0]) + "!", false); }
                    // One who wonders, one who knows, and the seat between: the finger shows the way.
                    float[] h = w.head(w.body(o[0])), g = w.head(w.body(o[1])); float gx1 = w.camX() + (w.busX() + SX[o[2]]) * w.zoom, gy1 = w.camY() + (w.busY() + seatY(o[2]) - 170) * w.zoom, q = this.age % 2.2f, e = World.ease((q - 0.4f) / 1.1f);
                    frame(w.body(o[0])); frame(w.body(o[1]));
                    if (held == null) ink.mid(w.parts, "finger", h[0] + 50 + (gx1 - h[0]) * e, h[1] + 210 + (gy1 - h[1]) * e, 1.1f - 0.08f * (q > 0.3f && q < 1.6f ? 1 : 0), -0.2f);
                    title("Sit them together!");
                } else if (!save.taught.contains("leap") && over < 0.5f) title("Swap seats now!");
                return;
            }
            w.flat();
            float d = lip() - w.travelled - 900; if (d < 5200) title(motor.gas ? "Here we go!" : "Hold! Big jump!");
        }
        int shown() { int[] o = save.taught.contains("leap") || good || over < 0.12f ? null : one(); return o == null ? -1 : o[0]; }
        /** Two who have something to talk about and don't sit side by side: who, with whom, and a seat beside them. */
        int[] one() {
            int[] far = null;
            for (int s = 0; s < Trip.SEATS; s++) for (int q = -1; q < Trip.SEATS; q++) {
                int r = t.seat[s], o = q < 0 ? t.emilAboard ? t.EMIL : -1 : t.seat[q]; if (r < 0 || o < 0 || o == r || t.done(r) || wants(r) == null || !(knownBy(o, wants(r).icon) || wants(r).icon.equals("brother") && (o == t.IVO || o == t.MILAN))) continue;
                if (q >= 0 ? beside(s, q) : s == Trip.UP) return null;
                if (far != null) continue;
                // The seat beside them that is free, or else the nearest.
                if (q < 0) far = new int[]{r, o, Trip.UP}; else { float d = 1e9f; for (int e = 0; e < Trip.SEATS; e++) if (e != s && beside(e, q) && !t.gone(e)) { float v = Math.abs(SX[e] - SX[s]) + (t.seat[e] >= 0 ? 2000 : 0); if (v < d) { d = v; far = new int[]{r, o, e}; } } }
            }
            return far;
        }
        /** A frame of yellow tape round somebody, so that the face stays free. */
        void frame(World.Body b) {
            float[] h = w.head(b); float z = w.zoom, x0 = h[0] - 92 * z, x1 = h[0] + 92 * z, y0 = h[1] - w.brow(b) - 14 * z, y1 = h[1] + 290 * z, q = 7 * (float) Math.sin(App.this.time * 8); x0 -= q; x1 += q; y0 -= q; y1 += q;
            for (int i = 0; i < 2; i++) { float d = i == 0 ? 22 : 13; int c = i == 0 ? INK : GOLD; ink.bar((x0 + x1) / 2, y0, x1 - x0 + d, d, 3, 0, c, 1); ink.bar((x0 + x1) / 2, y1, x1 - x0 + d, d, 3, 0, c, 1); ink.bar(x0, (y0 + y1) / 2, d, y1 - y0 + d, 3, 0, c, 1); ink.bar(x1, (y0 + y1) / 2, d, y1 - y0 + d, 3, 0, c, 1); }
        }
        boolean beside(int a, int b) { return Math.abs(a - b) == 1 && a < Trip.UP == b < Trip.UP; }
        void title(String s) { if (!up) { banner(s, ink.H * 0.27f); return; } float roof = w.busY() + w.climb - 160, y = roof > slotY() + (hint == null || hintAge > 7 ? 206 : 336) ? roof : w.busY() + w.climb + 1130, k = 1 + 0.04f * (float) Math.sin(App.this.time * 12), z = 96 * k, wd = ink.wide(Ink.TITLE, z, s); ink.bar(ink.W / 2, y, wd + 90, 150, 12, -0.03f, 0x17132a, 1); ink.bar(ink.W / 2, y - 4, wd + 66, 122, 8, -0.03f, RED, 1); ink.middle(Ink.TITLE, z, s, ink.W / 2, y + 34, PAPER, 1); }
        float[] press() { return null; }
    }

    /** The bus comes to the next place and stands. */
    class Arrive extends Beat {
        final String to; final float at; boolean set;
        Arrive(String to, float at) { this.to = to; this.at = at; }
        void start() { motor.start(700); motor.smooth(); view(); if (w.land.name.equals(to) && w.wipe < 0 && w.next == null) return; w.prepare(to); if (w.wipe < 0) w.change(); }
        void step(float dt) {
            boolean there = w.land.name.equals(to) && w.wipe < 0;
            if (!there) return;
            if (!set) { set = true; float s = Math.max(w.travelled + 1700, motor.clear() + 900); w.setAt = s + at; motor.stopAt = s; }
            float left = motor.stopAt - w.travelled;
            if (left < 900 && w.tzoom < 1) w.wide();
            if (left <= 3) { float s = motor.stopAt; motor.stop(); w.travelled = s; w.shake = 0; done = true; sound.play(Sound.DOOR, 0.6f, 1, 0); }
        }
        float[] press() { return null; }
    }
    /** Something small that needs no player. */
    abstract class Do extends Beat { abstract void run(); void start() { run(); done = true; } }
    class Pause extends Beat { final float s; Pause(float s) { this.s = s; } void step(float dt) { if (age > s) done = true; } }

    /** People stand by the road in front of the set, and the camera goes to them. */
    void meet(final int... who) {
        then(new Do() { void run() {
            w.tpan = Math.max(0, 1080 - ink.W * 0.26f);
            for (int i = w.bodies.size() - 1; i >= 0; i--) if (w.bodies.get(i).out) w.bodies.remove(i);
            for (int i = 0; i < who.length; i++) { World.Body b = w.add(who[i]); b.out = true; b.sit = false; b.size = b.tsize = 0.66f; b.x = b.tx = 1080 + ink.W * 0.19f + i * ink.W * (who.length > 2 ? 0.205f : 0.25f); b.y = b.ty = -8 + (i % 2) * 14; b.look(-1); b.made = -0.35f * i; }
        } });
        then(new Pause(0.8f));
    }

    // ---- With the finger -----------------------------------------------------------------------------------------------------------------------------------------------------------------

    /** Dust or snow is rubbed off the bus. */
    class Rub extends Beat {
        final String what; float total, lx, ly; boolean on; float clear = -1, hint;
        Rub(String what) { this.what = what; }
        void start() { w.coverName = what; int n = (World.CX + 1) * (World.CY + 1); w.cover = new float[n]; for (int i = 0; i < n; i++) w.cover[i] = 1; view(); w.tpan = 0; }
        float left() { float s = 0; for (float v : w.cover) s += v; return s / w.cover.length; }
        boolean touch(int k, float x, float y) {
            if (k == DOWN) { lx = x; ly = y; on = true; rub(x, y); }
            else if (k == MOVE && on) { int n = 1 + (int) (Math.hypot(x - lx, y - ly) / 40); for (int i = 1; i <= n; i++) rub(lx + (x - lx) * i / n, ly + (y - ly) * i / n); if (Math.hypot(x - lx, y - ly) > 14) { sound.play(what.equals("dust") ? Sound.RUB : Sound.SNOW, 0.35f, 0.9f + (x % 40) * 0.005f, x / ink.W - 0.5f); p.tick(0.08f); } lx = x; ly = y; }
            else on = false;
            return true;
        }
        void rub(float x, float y) {
            if (w.cover == null) return;
            boolean snow = what.equals("drift");
            float ox = w.busX(), oy = w.busY() + (snow ? 320 : 0), ww = 1080, hh = snow ? 760 : 1020, r = 165;
            for (int j = 0; j <= World.CY; j++) for (int i = 0; i <= World.CX; i++) { float dx = ox + ww * i / World.CX - x, dy = oy + hh * j / World.CY - y, d = (float) Math.sqrt(dx * dx + dy * dy); int c = j * (World.CX + 1) + i; if (d < r) w.cover[c] = Math.max(0, w.cover[c] - (d < r * 0.6f ? 1 : 1.6f * (1 - d / r))); }
        }
        void step(float dt) {
            hint += dt;
            if (clear < 0 && left() < 0.34f) { clear = 0; sound.play(Sound.WASH, 0.7f, 1, 0); p.tick(0.6f); }
            if (clear >= 0) { clear += dt; for (int i = 0; i < w.cover.length; i++) w.cover[i] = Math.max(0, w.cover[i] - dt * 2.2f); if (clear > 0.7f) { w.cover = null; done = true; } }
        }
        void draw() { w.flat(); if (!on && clear < 0 && hint > 0.6f) { float a = time * 2.2f; ink.mid(w.parts, "finger", ink.W / 2 + 190 * (float) Math.sin(a), w.road - 480 + 90 * (float) Math.sin(a * 2), 1.15f, -0.2f); } }
        float[] press() { return clear < 0 ? new float[]{(age * 2.3f % 1) * ink.W, w.road - 1000 + (age * 0.37f % 1) * 1040, 1} : null; }
    }

    /** The engine is turned over by its handle. */
    class Crank extends Beat {
        float a, turned, last, spin; boolean on; int clicks;
        float cx() { return ink.W / 2; } float cy() { return ink.H * 0.60f; }
        boolean touch(int k, float x, float y) {
            float b = (float) Math.atan2(x - cx(), cy() - y);
            if (k == DOWN) { on = Math.hypot(x - cx(), y - cy()) < 460; last = b; }
            else if (k == MOVE && on) { float d = b - last; while (d > Math.PI) d -= 2 * Math.PI; while (d < -Math.PI) d += 2 * Math.PI; a += d; turned += Math.abs(d); last = b; if ((int) (turned / 0.8f) > clicks) { clicks = (int) (turned / 0.8f); sound.play(Sound.CRANK, 0.6f, 0.8f + clicks * 0.02f, 0); p.tick(0.3f); w.shake = Math.min(5, 1 + turned * 0.25f); } }
            else on = false;
            return true;
        }
        void step(float dt) { if (turned > 17 && spin == 0) { spin = 0.01f; sound.play(Sound.ENGINE, 0.8f, 1, 0); p.tick(1); } if (spin > 0) { spin += dt; a += dt * 14; w.shake = 4 * Math.max(0, 1 - spin); if (spin > 1.1f) { w.shake = 0; done = true; } } }
        void draw() { w.flat(); float in = Math.min(1, age * 3) * (spin > 0.8f ? Math.max(0, 1 - (spin - 0.8f) * 4) : 1); if (in <= 0) return; if (spin == 0) banner("Turn it!", cy() - 420); ink.mid(w.parts, "crank", cx(), cy(), 1.35f * in, 0); ink.part(w.parts, "handle", cx(), cy(), 210, 210, 1.35f * in, 1.35f * in, a); if (!on && spin == 0 && age > 0.7f) { float q = time * 2; ink.mid(w.parts, "finger", cx() + 230 * (float) Math.sin(q), cy() - 200 * (float) Math.cos(q) + 90, 1.1f, 0); } }
        float[] press() { return spin == 0 ? new float[]{cx() + 200 * (float) Math.sin(age * 5), cy() - 200 * (float) Math.cos(age * 5), 1} : null; }
    }

    /** The ferry is pulled across hand over hand. */
    class Rope extends Beat {
        float pulled, last, off; boolean on; int n; static final float FAR = 3400;
        boolean touch(int k, float x, float y) { if (k == DOWN) { on = true; last = x; } else if (k == MOVE && on) { float d = last - x; if (d > 0) { pulled += d; off -= d; if ((int) (pulled / 170) > n) { n = (int) (pulled / 170); sound.play(Sound.ROPE, 0.5f, 0.9f + n % 3 * 0.06f, 0); p.tick(0.25f); } } last = x; } else on = false; return true; }
        void step(float dt) { w.travelled += Math.max(0, pulled * 0.5f - moved) * Math.min(1, dt * 5); moved += Math.max(0, pulled * 0.5f - moved) * Math.min(1, dt * 5); w.shake = 0; if (pulled > FAR) { done = true; sound.play(Sound.BELL, 0.7f, 1, 0); } }
        float moved;
        void draw() { w.flat(); float y = w.road + (ink.H - w.road) * 0.45f; float o = off % 480; for (int i = -1; i < 5; i++) ink.part(w.parts, "rope", o + i * 478 + 480, y, 0, 35, 1, 1.5f, 0);
            float q = Math.min(1, pulled / FAR); ink.ink(INK, 0.55f); ink.fill(w.parts, 90, y + 90, 90 + (ink.W - 180), y + 90 + 19); ink.ink(GOLD, 1); ink.fill(w.parts, 90, y + 90, 90 + (ink.W - 180) * q, y + 90 + 19); ink.clean();
            if (!on && age > 0.4f) { float a = time * 1.1f % 1; ink.mid(w.parts, "finger", ink.W * (0.78f - 0.5f * a), y + 70, 1.1f, -0.1f); } }
        float[] press() { return new float[]{ink.W * (0.9f - 0.8f * (age * 2 % 1)), w.road + 150, 1}; }
    }

    /** Through the tunnel: the finger is the lamp, and there is chalk on the wall. */
    class Cave extends Beat {
        float lx = 540, ly = 900, tx, ty, found = -1; int n; float[] at = new float[3]; float fade; boolean out;
        boolean been;
        void start() { done = false; if (been) return; been = true; dark = this; motor.stop(); w.inCave = true; w.road = road(true); view(); w.tpan = 0; tx = lx = ink.W * 0.2f; ty = ly = ink.H * 0.62f; at[0] = 0.74f; at[1] = 0.27f; at[2] = 0.55f; w.prepare(t.at(t.place + 1, t.way[t.place + 1])); }
        float cx(int i) { return ink.W * at[i]; } float cy(int i) { return w.road - 1012 - 125 - (i == 1 ? 30 : 0); }
        boolean touch(int k, float x, float y) { if (k == DOWN || k == MOVE) { tx = x; ty = y - 60; } return true; }
        void step(float dt) {
            fade = Math.min(1, fade + dt * 1.5f);
            lx += (tx - lx) * Math.min(1, dt * 9); ly += (ty - ly) * Math.min(1, dt * 9);
            if (out) { w.speed += (900 - w.speed) * dt * 2; if (age > 1.6f) { finish(); } return; }
            if (found < 0) { if (Math.hypot(lx - cx(n), ly - cy(n)) < 190) { found = 0; sound.play(Sound.CHALK, 0.8f, 1, 0); p.tick(0.6f); first(new Scene("chalk" + (n + (t.BRUNO < 0 ? 1 : 4))), this); done = true; } }
            else { found += dt; w.speed += (700 - w.speed) * dt * 2; if (found > 1.7f) { n++; found = -1; w.speed = 0; if (n >= 3) { out = true; age = 0; } } }
        }
        float[] press() { return n < 3 ? new float[]{cx(n), cy(n) + 60, 1} : null; }
    }
    private Cave dark;
    /** The wall and the bus in the dark; drawn under the words as well. */
    void cave(Cave c) {
        if (c.n < 3) { float q = c.found > 0 ? c.found * c.found * 420 : 0; ink.part(w.parts, "chalk" + (c.n + (t.BRUNO < 0 ? 1 : 4)), c.cx(c.n) - q, c.cy(c.n), 310, 115, 0.95f, 0.95f, c.n == 1 ? 0.05f : -0.03f); }
        w.drawBus();
        w.flat();
        float W = ink.W, H = ink.H;
        // The dark comes in steps, ring by ring round the finger.
        float r0 = 330 * (1 + 0.02f * (float) Math.sin(time * 9)), st = 46;
        for (int i = 0; i < 6; i++) { ink.line(); ink.arc(c.lx, c.ly, r0 + (i + 0.5f) * st, 0, (float) Math.PI * 2); ink.closed(); ink.band(0, st + 1, 0x0e0b1f, 0.14f * (i + 1)); }
        float far = r0 + 6 * st + 1500; ink.line(); ink.arc(c.lx, c.ly, far, 0, (float) Math.PI * 2); ink.closed(); ink.band(0, 3001, 0x0e0b1f, 0.88f);
        if (now == c && !down && c.n < 3 && c.found < 0 && c.age > 1.2f) { float q = time * 0.9f % 1; ink.mid(w.parts, "finger", c.lx + (c.cx(c.n) - c.lx) * q, c.ly + (c.cy(c.n) - c.ly) * q + 80, 1.05f, -0.2f); }
        float v = c.out ? Math.max(0, (c.age - 0.5f) / 1.1f) : 1 - c.fade;
        if (v > 0) { ink.ink(c.out ? 0xfff6dc : 0x0f0c1e, Math.min(1, v)); ink.fill(w.parts, 0, 0, W, H); ink.clean(); }
    }
    void finish() { ((Cave) now).done = true; w.inCave = false; w.road = road(false); dark = null; if (w.next != null) { w.put(w.next.name); } w.setAt = -9999; flash = 1; motor.start(900); }
    float flash, veil;

    /** Two riders (or one, to sit with the conductor) are picked for a quiet hour together. */
    class Pick extends Beat implements Pressed {
        final int need; final List<Integer> on = new ArrayList<Integer>();
        Pick(int need) { this.need = need; }
        void start() { view(); picked = -1; }
        boolean touch(int k, float x, float y) {
            if (k != DOWN) return true;
            for (World.Body b : everybody()) {
                if (b == w.emil && need == 1) continue;
                float dx = Math.abs(w.inX(x) - w.footX(b)), dy = Math.abs(w.inY(y) - w.footY(b) + 175);
                if (dx < 95 && dy < 200) { Integer i = b.who; sound.play(Sound.PICK, 0.5f, 1, 0); if (on.contains(i)) { on.remove(i); b.calm(); } else { if (on.size() >= need) { World.Body o = w.body(on.remove(0)); if (o != null) o.calm(); } on.add(i); b.mood = "glad"; b.hop = 1; } return true; }
            }
            return true;
        }
        public void act(String n) {
            if (!n.equals("sit") || on.size() < need) return;
            done = true;
            for (int i : on) { World.Body b = w.body(i); if (b != null) b.calm(); }
            int a = need == 1 ? t.EMIL : on.get(0), b = on.get(need - 1);
            Trip.Event e = t.together(a, b);
            if (need == 1) {
                boolean good = false;
                if (e != null) for (Story.Talk k : e.help) good |= k.who == t.EMIL;
                if (good) { first(new Scene("tunnelyes")); help(e); }
                else { first(new Scene("tunnelno"), new Do() { void run() { t.emilAboard = false; sync(); w.emilShown = false; World.Body o = w.fresh(t.EMIL); o.out = true; o.sit = false; o.x = o.tx = 90; o.y = o.ty = 40; o.size = o.tsize = 0.6f; o.mood = "sad"; ghosts.add(o); } }); }
            } else if (e != null) help(e);
            else first(new Do() { void run() { hint("They looked at the sky and said nothing. Also nice.", false); } });
        }
        void draw() {
            for (World.Body b : everybody()) if (on.contains(b.who)) { ink.ink(0xffe27a, 0.5f); ink.mid(w.parts, "glow", w.footX(b), w.footY(b) - 170, 1.5f, 0); ink.clean(); w.person(b); }
            thoughts(on.size() == 1 && need == 2 ? on.get(0) : need == 1 ? t.EMIL : -1);
            w.flat();
            if (on.size() >= need) paper("sit", need == 1 ? "Sit with Emil" : "Side by side", ink.W / 2, ink.H - bottom - 130, 520, 150, "red", 0xfff4d8, 58);
            else { String x = need == 1 ? "Pick one" : on.isEmpty() ? "Pick two to sit together" : "And one more"; ink.bar(ink.W / 2, ink.H - bottom - 130, ink.wide(Ink.TITLE, 60, x) + 70, 110, 10, 0, INK, 0.95f); ink.middle(Ink.TITLE, 60, x, ink.W / 2, ink.H - bottom - 110, 0xfff4d8, 1); }
        }
        float[] press() { return null; }
    }
    final List<World.Body> ghosts = new ArrayList<World.Body>();

    /** Two roads to the sea. */
    class Fork extends Beat implements Pressed {
        final int to; int took = -1;
        Fork(int to) { this.to = to; }
        float cw, ch;
        void start() {
            view(); picked = -1; cw = Math.min(500, ink.W / 2 - 40); ch = Math.min(cw * 1.42f, ink.H * 0.40f);
            // The bus stays in sight under the cards: who is on board matters for the choice.
            float floor = ink.H * 0.93f, z = Math.min(1, (floor - top - 215 - ch) / 1050); w.tzoom = Math.max(0.55f, z); w.tax = 0.5f; w.tfx = 540; w.tay = 0.93f; w.tfy = w.road + 20;
            for (String l : t.road[to].split("/")) { w.shot(World.landOf(l), w.homeward); for (int r : t.waiting(l)) w.add(r).tx = -4000; } for (World.Body b : new ArrayList<World.Body>(w.bodies)) if (b.tx == -4000) w.bodies.remove(b); }
        public void act(String n) { if (n.startsWith("way") && took < 0) { took = n.charAt(3) - '0'; t.take(to, took); age = 0; sound.play(Sound.PICK, 0.8f, 1, 0); } }
        void step(float dt) { if (took >= 0 && age > 0.7f) { done = true; view(); } }
        void draw() {
            thoughts(-1); w.flat();
            float in = Math.min(1, age * 3); if (took >= 0) in = Math.max(0, 1 - Math.max(0, age - 0.35f) * 3);
            String[] l = t.road[to].split("/");
            float cy = top + 205 + ch / 2 - (1 - in) * (1 - in) * ink.H * 0.6f, z0 = 62, wd = ink.wide(Ink.TITLE, z0, "Which way?"), ty = cy - ch / 2 - 34;
            for (int i = 0; i < 2; i++) {
                float cx = ink.W / 2 + (i == 0 ? -1 : 1) * (cw / 2 + 12), d = took < 0 ? button("way" + i, cx, cy, cw, ch) : 0, s = took == i ? 1 + 0.06f * Math.min(1, age * 5) : took >= 0 ? 1 - 0.1f * Math.min(1, age * 5) : 1 - 0.02f * d;
                float hw = cw / 2 * s, hh = ch / 2 * s;
                if (took >= 0 && took != i) ink.ink(0xffffff, in * Math.max(0.35f, 1 - age * 4));
                ink.panel("panel", cx - hw, cy - hh, cx + hw, cy + hh);
                
                float iw = hw - 26, ih = hh * 2 - 26 - 252 * s;
                place(World.landOf(l[i]), w.homeward, cx - iw, cy - hh + 26, cx + iw, cy - hh + 26 + ih); ink.clean();
                ink.middle(Ink.TITLE, 46, SIGN[World.landOf(l[i])], cx, cy - hh + 26 + ih + 50, INK, in);
                // The same people on both roads tell nothing: then it is the place that counts.
                int[] r = java.util.Arrays.equals(t.waiting(l[0]), t.waiting(l[1])) ? new int[0] : t.waiting(l[i]);
                float ry = cy + hh - 142;
                for (int j = 0; j < r.length; j++) { float x = cx + (j - (r.length - 1) / 2f) * Math.min(215, cw / r.length); head(r[j], x, ry, 0.82f); String k = story.role[r[j]].job; ink.middle(Ink.BOLD, 32, story.name.get(r[j]), x, ry + 86, INK, in); if (!k.equals("Goat")) { float z = Math.min(26, 26 * 200 / ink.wide(Ink.BOLD, 26, k)); ink.middle(Ink.BOLD, z, k, x, ry + 115, 0x7a5a6a, in); } }
                if (r.length == 0) { List<String> x = ink.wrap(Ink.TEXT, 38, ROUTE[World.landOf(l[i])], cw - 90); for (int j = 0; j < x.size(); j++) ink.middle(Ink.TEXT, 38, x.get(j), cx, ry + 26 + (j - (x.size() - 1) / 2f) * 46, INK, in); }
            }
            if (in > 0.02f) { ink.bar(ink.W / 2, ty, wd + 90, 104, 9, -0.02f, 0x17132a, 1); ink.bar(ink.W / 2, ty - 3, wd + 70, 82, 7, -0.02f, RED, 1); ink.middle(Ink.TITLE, z0, "Which way?", ink.W / 2, ty + 19, PAPER, 1); }
        }
        float[] press() { return took < 0 ? new float[]{ink.W * (((int) (time * 10)) % 2 == 0 ? 0.28f : 0.72f), top + 205 + ch / 2} : null; }
    }
    static final String[] SIGN = {"Village", "The mill", "The lake", "Two houses", "The town", "The forest", "The hut", "Over the pass", "Up the gorge", "The tunnel", "Lemon hills", "The harbour", "The sea"};
    static final String[] ROUTE = {"", "Tea with an old friend", "Tea by the water", "", "", "", "", "Snow, up to the headlamps", "A ferry you pull yourself", "", "Lunch among the flowers", "Lunch by the boats", ""};

    // ---- The journey ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------

    Scene scene(String n) { return new Scene(n); }
    String snapshot() { return t.write(); }

    /** Everything from the place the journey stands at. */
    void go(boolean resume) {
        if (t.fork()) for (String l : t.road[t.place + 1].split("/")) w.shot(World.landOf(l), w.homeward);
        beats.clear(); now = null; hud = true; ghosts.clear();
        final String h = t.here();
        final int pl = t.place;
        if (pl == 0 && t.driven == 0 && !t.flags.contains("left") || !save.taught.contains("tale" + save.part)) { then(new Do() { void run() { hud = false; } }); then(new Tale()); then(new Do() { void run() { hud = true; } }); }
        if (t.driven > 0 || t.flags.contains("left")) { road(); return; }
        if (story == chapter[1]) { homeward(h, resume); return; }
        if (pl == 0) { village(); return; }
        stopAt(h, resume);
        int[] wait = t.waiting(h);
        if (h.equals("houses")) {
            meet(t.NADIA); then(scene("houses")); then(new Do() { void run() { w.tpan = 0; } }); then(new Crank()); meet(t.NADIA); then(scene("houses2")); then(new Seats(new int[]{t.NADIA}, false, false));
            then(new Do() { void run() { if (!t.flags.contains("found")) { t.flags.add("found"); t.things.add("blanket"); t.things.add("parcel"); } } }); then(maybe("found2", "nadia"));
            // The brothers stand a little further down the road, so that everybody has a moment of their own.
            then(new Do() { void run() { for (World.Body b : w.bodies) if (b.out) b.tx -= 3000; motor.start(900); view(); w.tpan = 0; } });
            then(new Road(1.5f)); then(new Arrive("houses", 900));
            meet(t.IVO, t.MILAN); then(scene("houses3")); then(new Seats(new int[]{t.IVO, t.MILAN}, false, false));
        } else if (h.equals("mill")) { meet(wait); then(scene("mill")); then(new Seats(wait, false, false)); then(maybe("mill2", "otto")); }
        else if (h.equals("lake")) { meet(wait); then(scene("lake")); then(new Seats(wait, false, false)); then(maybe("lake2", "kaspar")); then(new Bicycle()); }
        else if (h.equals("town") || h.equals("forest")) { meet(wait); then(scene(h)); then(new Seats(wait, false, false)); then(scene("night")); then(busy(new Pick(2))); then(maybe("night2", "emil")); }
        else if (h.equals("hut")) { meet(wait); then(scene("hut")); then(new Seats(wait, false, false)); then(maybe("hut2", "lukas")); }
        else if (h.equals("snow")) { then(new Do() { void run() { w.coverName = "drift"; w.cover = new float[(World.CX + 1) * (World.CY + 1)]; for (int i = 0; i < w.cover.length; i++) w.cover[i] = 1; } }); then(scene("snow")); then(new Rub("drift")); then(scene("snow2")); then(busy(new Seats(new int[0], false, false))); }
        else if (h.equals("gorge")) { then(scene("gorge")); then(new Rope()); then(scene("gorge2")); then(busy(new Seats(new int[0], false, false))); }
        else if (h.equals("tunnel")) {
            then(scene("tunnel"));
            if (!t.done(t.EMIL)) { then(scene("tunnel2")); then(new Pick(1)); }
            then(new Fork(7)); then(new Cave());
            then(new Do() { void run() { t.driven = 0; } });
        } else if (h.equals("lemon") || h.equals("harbour")) { meet(wait); then(scene(h)); then(new Seats(wait, false, false)); then(busy(scene("lunch"), new Pick(2))); }
        else if (h.equals("sea")) { sea(); return; }
        if (!h.equals("tunnel") && t.fork()) then(new Fork(pl + 1));
        then(new Do() { void run() { leave(); } });
    }
    /** The start of a stop: the bus rolls in, or stands there again after a pause, and the journey is written down. */
    void stopAt(final String h, final boolean resume) {
        if (!resume) then(new Arrive(h, 900));
        else then(new Do() { void run() { motor.stop(); w.put(h); w.setAt = w.travelled + 900; } });
        then(new Do() { void run() { mark(); if (!resume) pace(); } });
    }
    /** At every other stop from the third on the conductor says whether it will be enough. */
    void pace() {
        int n = t.punched.size(), m = halves(); if (t.place < 3 || t.place % 2 == 0 || n >= t.goal) return;
        boolean well = n + 0.5f * m >= (float) t.goal * t.place / (t.road.length - 1);
        hint(well ? "We're doing well! " + (n == 0 ? "One more wish each, and we have " + m + " tickets." : n + " helped" + (m > 0 ? ", " + m + " half done." : ".")) : "We're a bit behind! We need " + (t.goal - n) + " more tickets. Who can help whom?", false);
    }
    void mark() {
        t.driven = 0; t.flags.remove("left"); String s = t.write(); save.trip = s;
        while (save.stops.size() >= t.place) save.stops.remove(save.stops.size() - 1);
        while (save.stops.size() < t.place - 1) save.stops.add(s);
        save.stops.add(s); keep();
    }

    // ---- What it is all about ----------------------------------------------------------------------------------------------------------------------------------

    /** The whole game on one page, before anybody drives: what goes wrong, what one does, and how one wins. Three pictures, one after the other. */
    private static final float[] TALE = {0.15f, 3.6f, 7.6f, 10.4f};
    private int tale(float age) { int n = 0; while (n < 4 && age > TALE[n]) n++; return n; }
    /** The page after so many seconds; button is its red button at the foot. */
    private void drawTale(float age, boolean home, String button) {
        w.flat(); ink.fill(0, 0, ink.W, ink.H, 0x2c2548, 1); for (int i = 0; i < 40; i++) ink.bar(ink.W / 2, i * 64 + 30, ink.W + 60, 60, 4, 0, i % 2 == 0 ? 0x231c5e : 0x2c2470, 1);
        String[] say = home ? new String[]{"A museum wants to lock up our bus. She would never drive again!", "Everyone on board needs help. Seat them by the right person!", "Get home with 9 people helped, and we keep the bus!"}
            : new String[]{"The road to the sea will be closed. Nobody needs it any more!", "Everyone on board needs help. Seat them by the right person!", "Get to the sea with 9 people helped, and the road stays open!"};
        float y = top + 24, foot = ink.H - bottom - 200, h = (foot - y) / 3, wd = Math.min(ink.W - 40, 1060), x0 = ink.W / 2 - wd / 2, x1 = x0 + wd;
        for (int i = 0; i < 3; i++) {
            float a = age - TALE[i]; if (a <= 0) break;
            float in = World.ease(Math.min(1, a * 4)), py = y + i * h + (1 - in) * 90, z = 50; List<String> l = ink.wrap(Ink.TITLE, z, say[i], wd - 90);
            float words = l.size() * 58 + 30, ya = py + 22, yb = py + h - 44 - words, m = ink.W / 2, k = Math.min(1.15f, (yb - ya) / 420), road = yb - 34 * k;
            ink.ink(0xffffff, in); ink.panel("panel", x0, py, x1, py + h - 20); ink.clean();
            if (in < 1) continue;
            place(12, home, x0 + 22, ya, x1 - 22, yb);
            if (i == 1) { ink.fill(x0 + 22, ya, x1 - 22, yb, home ? 0xffd9a0 : 0xa8e6e0, 1); for (int j = 0; j < 9; j++) ink.bar(m, ya + (yb - ya) * (j + 0.5f) / 9, wd - 50, (yb - ya) / 9 - 4, 3, 0, home ? j % 2 == 0 ? 0xffc98a : 0xffd9a0 : j % 2 == 0 ? 0x8edcd6 : 0xa8e6e0, 1); pair(m - 40 * k, (ya + yb) / 2 + 30 * k, k * 0.98f, a); }
            else {
                ink.fill(x0 + 22, road, x1 - 22, yb, INK, 1); for (int j = 0; j < 7; j++) ink.bar(x0 + 90 + j * (wd - 130) / 6.4f, road + 17 * k, 62 * k, 7 * k, 2, 0, GOLD, 1);
                boolean saved = i == 2; float bx = saved ? m - 370 * k + 80 * k * World.ease(Math.min(1, a / 2.6f)) : m - 270 * k, hop = saved ? Math.abs((float) Math.sin(a * 9)) * 6 * k : 0;
                w.past.bus(bx, road + 4 - hop, 1.02f * k);
                if (home) { if (!saved) { for (int j = 0; j < 3; j++) ink.bar(bx + (j - 1) * 170 * k, road - 40 * k, 14 * k, 96 * k, 4, 0, GOLD, 1); for (int j = 0; j < 2; j++) { ink.line(); for (int q = 0; q <= 8; q++) ink.to(bx + (j - 1 + q / 8f) * 170 * k, road - 76 * k + 34 * k * 4 * q / 8f * (1 - q / 8f)); ink.ready(); ink.band(0, 13 * k, RED, 1); } } }
                else gate(m + 330 * k, road, k, saved ? Math.min(1, Math.max(0, a - 1.9f) * 2.5f) : 1 - Math.min(1, Math.max(0, a - 0.5f) * 3.5f));
                World.Body b = model(chapter[1].id.indexOf("lukas")); b.look(-1); b.face = -1; b.mood = saved ? "glad" : "calm"; w.person(b, m + (saved ? 402 : 130) * k, road + 8, 0.40f * k, 0xffffff);
                if (saved) { float g = Math.min(100, (wd - 100) / 9.2f); for (int j = 0; j < 9; j++) { float t0 = a - 0.4f - j * 0.16f, x = m + (j - 4) * g; if (t0 <= 0) empty(x, ya + 62 * k, 0.70f * k, 0, PAPER); else { int who = new int[]{1, 3, 7, 8, 10, 12, 5, 4, 9}[j]; ticket(who, x, ya + 62 * k, 0.70f * k * (1 + 0.5f * Math.max(0, 1 - t0 * 5)), 0.05f * (j % 3 - 1)); } } }
                float st = saved ? a - 2.3f : a - 1.1f;
                if (st > 0) { String q = saved ? home ? "OURS!" : "OPEN!" : home ? "MUSEUM" : "CLOSED"; float zz = 92 * k * (1 + 1.2f * Math.max(0, 1 - st * 6)), ww = ink.wide(Ink.TITLE, zz, q), sx = m + (saved ? 60 : 130) * k, sy = ya + (saved ? 200 : 82) * k; ink.bar(sx, sy, ww + 80 * k, 132 * k, 10, -0.06f, INK, 1); ink.bar(sx, sy, ww + 56 * k, 108 * k, 7, -0.06f, saved ? 0x25b062 : RED, 1); ink.middle(Ink.TITLE, zz, q, sx, sy + 32 * k, PAPER, 1); }
            }
            for (int j = 0; j < l.size(); j++) ink.middle(Ink.TITLE, z, l.get(j), m, yb + 62 + j * 58, i == 2 ? 0x138048 : INK, 1);
        }
        if (age > TALE[3]) paper("tale", button, ink.W / 2, ink.H - bottom - 104 + (1 - World.ease(Math.min(1, (age - TALE[3]) * 4))) * 220, 560, 150, "red", 0xfff4d8, 70);
    }
    /** The barrier at the end of the road: open from 0 to 1. */
    private void gate(float x, float road, float k, float open) {
        float a = open * 1.25f, l = 270 * k, y = road - 104 * k;
        for (int j = 0; j < 6; j++) { float d = (j + 0.5f) * l / 6; ink.bar(x - d * (float) Math.cos(a), y - d * (float) Math.sin(a), l / 6 + 1, 30 * k, 2, a, j % 2 == 0 ? RED : PAPER, 1); }
        ink.bar(x, road - 62 * k, 36 * k, 130 * k, 5, 0, INK, 1); ink.bar(x, road - 62 * k, 22 * k, 116 * k, 3, 0, GOLD, 1);
    }
    /** A rider comes to sit beside somebody who can help, and a ticket is won. */
    private void pair(float m, float y, float k, float age) {
        float q = age < 0.5f ? 0 : (age - 0.5f) % 4.6f, go = Math.max(0, Math.min(1, (q - 0.9f) / 0.5f)), e = go * go * (3 - 2 * go), xa = m + (-330 + 170 * e) * k, xb = m + 60 * k; boolean done = q > 1.9f;
        for (int i = 0; i < 2; i++) { ink.bar(m + (-160 + i * 220) * k, y + 128 * k, 190 * k, 44 * k, 14 * k, 0, INK, 1); ink.bar(m + (-160 + i * 220) * k, y + 126 * k, 170 * k, 26 * k, 8 * k, 0, RED, 1); }
        if (done) { ink.ink(0xffe27a, 0.8f * Math.max(0, 1 - (q - 1.9f) * 0.6f)); ink.mid(w.parts, "glow", (xa + xb) / 2, y - 10 * k, 2.3f * k, 0); ink.clean(); }
        float hop = done && q < 2.6f ? 34 * k * (float) Math.sin((q - 1.9f) / 0.7f * Math.PI) : 0; int otto = chapter[1].id.indexOf("otto");
        w.folk.portrait(ink, "otto", xa, y + 30 * k - hop - 26 * k * (float) Math.sin(go * Math.PI), 1.5f * k, 1, -1, done ? "glad" : "sad"); w.folk.portrait(ink, "petra", xb, y + 30 * k - hop, 1.5f * k, 1, -1, done ? "glad" : "calm");
        if (!done) { ink.mid(w.parts, "bubble", xa - 20 * k, y - 140 * k, 1.05f * k, 0); icon("music", xa - 20 * k, y - 140 * k, 104 * k); }
        else tick((xa + xb) / 2, y - 130 * k, 1.1f * k, Math.min(1, (q - 1.9f) * 4));
        if (!done) { ink.ink(0xffe9a8, 1); ink.mid(w.parts, "bubble", xb + 30 * k, y - 140 * k, (0.98f + 0.06f * (float) Math.sin(time * 6)) * k, 0); ink.clean(); icon("music", xb + 30 * k, y - 140 * k, 104 * k); }
        float n = done ? World.ease(Math.min(1, (q - 2.2f) * 3)) : 0; if (n > 0) ticket(otto, m + 330 * k, y + 10 * k, 1.35f * k * n, 0.08f);
    }
    class Tale extends Beat implements Talking, Pressed {
        int heard;
        void start() { w.shot(12, w.homeward); }
        void step(float dt) {
            if (w.shot(12, w.homeward) == 0) age = 0;
            int n = tale(age); if (n > heard) { heard = n; sound.play(n == 1 ? Sound.PAPER : n == 4 ? Sound.PICK : Sound.PAPER, 0.8f, 1, 0); }
            float a = age - TALE[0], c = age - TALE[2];
            if (a > 1.1f && a - dt <= 1.1f) { sound.play(Sound.STAMP, 1, 0.8f, 0); p.tick(0.6f); }
            if (c > 2.3f && c - dt <= 2.3f) { sound.play(Sound.HELP, 0.7f, 1, 0); p.tick(0.8f); }
            for (int j = 0; j < 9; j++) { float u = c - 0.4f - j * 0.16f; if (u > 0 && u - dt <= 0) sound.play(Sound.PUNCH, 0.35f, 0.9f + 0.05f * j, 0); }
        }
        boolean touch(int k, float x, float y) { int n = tale(age); if (k == DOWN && n < 4 && age > 0.5f && (n == 0 || age - TALE[n - 1] > 0.5f)) age = TALE[n] + 0.01f; return n < 4; }
        public void act(String n) { if (!n.equals("tale")) return; done = true; teach("tale" + save.part); sound.play(Sound.HORN, 0.8f, 1, 0); }
        void draw() { drawTale(age, w.homeward, w.homeward ? "Drive home!" : "Let's go!"); }
        float[] press() { return tale(age) < 4 ? null : new float[]{ink.W / 2, ink.H - bottom - 104}; }
    }
    /** The same page again, from the pause. */
    class About extends Page {
        final Page from; About(Page from) { this.from = from; }
        void draw() { buttons.clear(); drawTale(age + 1, save.part == 1, "Got it!"); }
        void touch(int kind, float x, float y) { int n = tale(age + 1); if (kind == DOWN && n < 4) age = TALE[n] - 0.99f; }
        void act(String n) { back(); }
        void back() { page = from; }
    }

    // ---- The second chapter: home again ----------------------------------------------------------------------------------------------------------

    void homeward(final String h, boolean resume) {
        final int pl = t.place;
        int[] wait = t.waiting(h);
        final int josef = story.who("josef"), ruth = story.who("ruth");
        if (pl == 0) {
            then(new Do() { void run() { motor.stop(); w.put("sea"); w.travelled = 0; w.setAt = 900; w.emilShown = true; hud = false; } });
            meet(josef); then(scene("first")); then(new Do() { void run() { hud = true; } }); then(scene("goal2"));
            meet(wait); then(scene("sea")); then(new Seats(wait, true, false));
        } else {
            stopAt(h, resume);
            if (h.equals("village")) { homecoming(); return; }
            if (h.equals("snow")) { then(new Do() { void run() { w.coverName = "drift"; w.cover = new float[(World.CX + 1) * (World.CY + 1)]; for (int i = 0; i < w.cover.length; i++) w.cover[i] = 1; } }); then(scene("snow")); then(new Rub("drift")); then(scene("snow2")); then(busy(new Seats(new int[0], false, false))); }
            else if (h.equals("gorge")) { then(scene("gorge")); then(new Rope()); then(scene("gorge2")); then(busy(new Seats(new int[0], false, false))); }
            else if (h.equals("tunnel")) { then(scene("tunnel")); then(new Fork(pl + 1)); then(new Cave()); then(new Do() { void run() { t.driven = 0; } }); }
            else if (h.equals("mill")) { meet(story.who("otto")); then(scene("mill")); then(busy(scene("lunch"), new Pick(2))); then(busy(new Seats(wait, false, false))); }
            else if (h.equals("lake")) { if (t.holds("hana=AB")) meet(story.who("kaspar"), story.who("hana")); else meet(story.who("kaspar")); then(scene("lake")); then(busy(scene("lunch"), new Pick(2))); then(busy(new Seats(wait, false, false))); }
            else {
                meet(wait); then(scene(h)); then(new Seats(wait, false, false));
                if (h.equals("town") || h.equals("forest")) then(busy(scene("night"), new Pick(2)));
            }
        }
        if (!h.equals("tunnel") && t.fork()) then(new Fork(pl + 1));
        then(new Do() { void run() { leave(); } });
    }
    /** The last stop: who waits there, and who dares to get off. */
    void homecoming() {
        final int ruth = story.who("ruth"), lukas = story.who("lukas"), b = t.BRUNO;
        meet(ruth);
        then(scene("last"));
        if (t.done(b)) then(new Do() { void run() {
            World.Body o = w.body(b); if (o == null) return;
            o.x += w.busX() + w.pan; o.y += w.busY() - w.road; o.out = true; o.sit = false; o.size = o.tsize = 0.66f; o.x = 940; o.tx = 1080 + ink.W * 0.02f; o.y = o.ty = -4; o.look(1);
            for (int i = 0; i < Trip.SEATS; i++) if (t.seat[i] == b) t.seat[i] = -1;
            t.flags.add("bruno");    // He stands beside the bus: what is said to him still counts.
            sound.play(Sound.DOOR, 0.6f, 1, 0);
        } });
        then(new Do() { void run() { w.tpan = Math.max(0, 1080 - ink.W * 0.26f); } });
        then(new Pause(1.1f));
        then(scene("end1"));
        if (!t.done(b)) {
            // He can't get up, so she gets in. Whoever sat beside him has arrived anyway.
            then(new Do() { void run() {
                int s = t.seatOf(b), to = s == 0 || s == Trip.UP ? s + 1 : s - 1;
                World.Body v = t.seat[to] < 0 ? null : w.body(t.seat[to]);
                if (v != null) { v.x += w.busX() + w.pan; v.y += w.busY() - w.road; v.out = true; v.sit = false; v.size = v.tsize = 0.6f; v.tx = 90; v.y = v.ty = (ink.H - w.road) * 0.7f; v.look(1); }
                World.Body o = w.body(ruth); o.out = false; o.sit = true; o.x = SX[to]; o.y = o.ty = seatY(to); o.tx = SX[to]; o.size = o.tsize = 0.54f; w.tpan = 0;
                sound.play(Sound.SIT, 0.7f, 1, 0);
            } });
            then(new Pause(1.2f));
            then(new Scene(story.scene("end2"), b, ruth, -1));
        }
        then(new Do() { void run() { w.tpan = 0; World.Body o = w.add(lukas); o.out = true; o.sit = false; o.size = o.tsize = 0.6f; o.x = -300; o.tx = 420; o.y = o.ty = (ink.H - w.road) * 0.7f; } });
        then(new Pause(0.9f));
        then(scene("count")); then(new Count());
        then(scene(t.punched.size() >= t.goal ? "open" : "shut"));
        then(new Dance());
        then(new Do() { void run() { finishJourney(); } });
    }

    Beat maybe(final String s, final String who) { return new Do() { void run() { if (t.aboard(story.who(who))) first(scene(s)); } }; }

    /** Only while somebody on board still has something to ask. */
    Beat busy(final Beat... l) { return new Do() { void run() { if (!t.idle()) first(l); } }; }

    /** The stop is done: from here on a pause goes on along the road. */
    void leave() { t.driven = 0; t.flags.add("left"); save.trip = snapshot(); keep(); road(); }
    /** The stretches to the next place. */
    void road() {
        final int n = t.stretches(t.place + 1);
        final String to = t.at(t.place + 1, t.way[t.place + 1]);
        for (int i = t.driven; i < n; i++) {
            final int k = i;
            if (i == 0) { if (story.road[t.place].equals("tunnel") || t.place == 0) then(new Leap()); then(new Drive(i, n, to)); }
            // When everybody has been helped, the way to the next stop is short.
            else then(new Do() { void run() { if (t.idle()) { t.driven = k + 1; w.prepare(to); } else { nudge(); first(new Leap(), new Drive(k, n, to)); } } });
        }
        then(new Do() { void run() { t.place++; t.driven = 0; t.flags.remove("left"); go(false); } });
    }
    /** After two stretches where nobody could help anybody, the conductor points at a pair. */
    void nudge() {
        if (quietRun < 2 || !save.coach) return;
        if (t.aboard(t.IVO) && t.aboard(t.MILAN) && t.step[t.IVO] == 0) { hint("Put somebody BETWEEN Ivo and Milan!", true); quietRun = 0; return; }
        for (int s = 0; s < Trip.SEATS; s++) { int r = t.seat[s]; if (r < 0 || t.done(r)) continue; for (int q = 0; q < Trip.SEATS; q++) { int o = t.seat[q]; if (o >= 0 && o != r && story.talk(r, t.step[r], o) != null) { hint(story.name.get(o) + " can help " + story.name.get(r) + ". Sit them together!", true); quietRun = 0; return; } } }
    }

    void village() {
        then(new Do() { void run() { motor.stop(); w.put("village"); w.travelled = 0; w.setAt = -9999; w.barnAt = 0; w.barn = 0; w.emilShown = false; hud = false; } });
        then(new Barn());
        then(new Do() { void run() { w.emilShown = true; w.emil.x = 134; w.emil.y = 300; w.emil.hop = 1; w.jolt(0.8f); sound.play(Sound.BELL, 0.6f, 1, 0); } });
        then(new Pause(0.3f));
        then(scene("barn"));
        then(new Do() { void run() { hud = true; } });
        then(new Arrive("village", 900));
        then(new Do() { void run() { t.met[t.RUTH] = t.met[t.SAMI] = true; } });
        meet(t.RUTH); then(scene("ruth")); then(new Seats(new int[]{t.RUTH}, true, false));
        then(new Do() { void run() { for (World.Body b : w.bodies) if (b.out) b.tx -= 3000; motor.start(900); view(); w.tpan = 0; } });
        then(new Pause(0.6f)); then(scene("goal")); then(new Pause(1.2f)); then(new Arrive("village", 900));
        meet(t.SAMI); then(scene("sami"));
        // He runs upstairs, away from her; the first big jump brings them together.
        then(new Do() { void run() {
            int r = t.seatOf(t.RUTH), to = -1; for (int q : new int[]{3, 0, 2, 1}) if (to < 0 && t.seat[q] < 0 && !(r < Trip.UP && Math.abs(q - r) < 2)) to = q;
            t.seat[to] = t.SAMI; World.Body b = w.body(t.SAMI); b.x = b.x - w.pan - w.busX(); b.y = b.y + w.road - w.busY(); b.out = false; b.hop = 1; b.mood = "glad"; w.tpan = 0; sync(); sound.play(Sound.BELL, 0.5f, 1, 0);
        } });
        then(new Pause(1.0f));
        then(new Fork(1));
        then(new Do() { void run() { leave(); } });
    }
    /** Forty years in a barn: hold the gas, and she comes out through the front of it. */
    class Barn extends Beat {
        float rev, out = -1; int n;
        void start() { w.wide(); w.tpan = 0; w.driver.look(1); }
        boolean touch(int k, float x, float y) { return true; }
        void step(float dt) {
            if (out < 0) {
                rev = Math.max(0, Math.min(1, rev + (down && pressed == null ? dt / 1.5f : -dt * 0.5f)));
                w.shake = rev * 14; w.barn = -rev * 0.04f; if (rev > 0.3f) w.loose = Math.max(w.loose, rev * 0.25f);
                int q = (int) (rev * 7); if (q > n) { sound.play(Sound.CRANK, 0.6f, 0.8f + q * 0.06f, 0); p.tick(0.2f + rev * 0.5f); } n = q;
                if (rev >= 1) {
                    out = 0; w.barn = 0.001f; w.shake = 22; motor.start(1500); motor.making = false; teach("gas");
                    motor.put(World.HUMP, 2300, 1200, 170); motor.put(World.HILL, 3700, 3400, 420); motor.put(World.RAMP, 7300, 1500, 230); motor.put(World.DIP, 9600, 2000, 200); motor.reel(5500, 1450); motor.reel(6300, 1480); motor.reel(9100, 1380); motor.making = true;
                    sound.play(Sound.ENGINE, 0.9f, 1.1f, 0); sound.play(Sound.HORN, 0.9f, 1, 0); sound.play(Sound.BUMP, 1, 0.8f, 0); p.tick(1); w.jolt(1); view(); motor.v = 1500;
                }
            } else { out += dt; w.barn = out * 1.15f; motor.v = Math.max(motor.v, 1250); if (out > 1.7f) done = true; }
        }
        void draw() {
            w.flat(); if (out >= 0) return;
            float x = ink.W / 2, y = ink.H - bottom - 270, q = 1 + 0.05f * (float) Math.sin(time * 6);
            for (int i = 0; i < 9; i++) { boolean on = rev * 9 > 8 - i; ink.bar(x, y - 150 + i * 27 * (1 - 0.25f * rev) + 40 * rev, 330 + i * 16, 24, 6, 0, i == 0 || i == 8 ? 0x17132a : on ? i % 2 == 0 ? 0xffc21a : 0xff7a1a : 0xf0302f, 1); }
            if (!down) { ink.mid(w.parts, "finger", x + 60, y + 50 - 26 * Math.max(0, (float) Math.sin(time * 4)), 1.5f, -0.2f); }
            float wd = ink.wide(Ink.TITLE, 80, "Hold to go!"); ink.bar(x, y - 280, (wd + 90) * q, 136, 10, -0.02f, 0x17132a, 1); ink.bar(x, y - 284, (wd + 66) * q, 108, 6, -0.02f, 0xfbf7ea, 1); ink.middle(Ink.TITLE, 80 * q, "Hold to go!", x, y - 256, RED, 1);
        }
        float[] press() { return out < 0 ? new float[]{ink.W / 2, ink.H * 0.8f, 1} : null; }
    }
    /** Felix comes after the bus on his bicycle. */
    class Bicycle extends Beat {
        float x = -1500; boolean said;
        void start() { if (!t.aboard(t.HANA)) { done = true; return; } motor.start(560); motor.making = false; motor.smooth(); view(); World.Body b = w.add(story.who("felix")); b.out = true; b.sit = true; b.cycles = true; b.x = b.tx = -1500; b.y = b.ty = 0; hidden = b; }
        void step(float dt) {
            motor.v = Math.min(motor.v, 520); x += (-330 - x) * Math.min(1, dt * 1.6f);
            if (hidden != null) { hidden.x = hidden.tx = x; hidden.y = hidden.ty = 0; }
            if (!said && age > 1.6f) { said = true; done = true; bike = this; first(scene("bicycle"), new Do() { void run() { bike = null; w.bodies.remove(hidden); hidden = null; } }); }
        }
    }
    Bicycle bike; World.Body hidden;

    // ---- The end of the road ----------------------------------------------------------------------------------------------------------------------------------------------------------------------------

    void sea() {
        final int josef = story.who("josef");
        then(scene("last"));
        then(new Do() { void run() { w.tpan = Math.max(0, 1080 - ink.W * 0.26f); World.Body b = w.add(josef); b.out = true; b.sit = false; b.size = b.tsize = 0.66f; b.x = b.tx = 1080 + ink.W * 0.36f; b.y = b.ty = -4; b.look(-1); } });
        then(new Pause(1.6f)); then(scene("josef"));
        if (t.emilAboard) then(new Do() { void run() { w.emilShown = false; World.Body e = w.fresh(t.EMIL); w.bodies.add(e); e.out = true; e.sit = false; e.size = e.tsize = 0.66f; e.x = 940; e.tx = 1080 + ink.W * 0.10f; e.y = e.ty = -4; e.look(1); } });
        if (t.emilAboard) then(new Pause(0.8f));
        then(scene(t.emilAboard ? "josefA" : "josefB")); then(scene("case"));
        then(new Do() { void run() { World.Body e = null; for (World.Body b : w.bodies) if (b.who == t.EMIL) e = b; if (e != null) { w.bodies.remove(e); w.emilShown = true; } w.tpan = 0; World.Body j = w.body(josef); if (j != null) { j.tx = 150; j.ty = (ink.H - w.road) * 0.7f; j.tsize = 0.6f; } } });
        if (t.aboard(t.SAMI)) then(scene("seasami"));
        then(new Do() { void run() { if (t.seatOf(t.LUKAS) < 0) { World.Body b = w.add(t.LUKAS); b.out = true; b.sit = false; b.size = b.tsize = 0.6f; b.x = -300; b.tx = 420; b.y = b.ty = (ink.H - w.road) * 0.7f; } } });
        then(scene("count")); then(new Count());
        then(scene(t.punched.size() >= t.goal ? "open" : "shut"));
        then(new Dance());
        then(new Do() { void run() { finishJourney(); } });
    }
    class Count extends Beat {
        int n;
        void step(float dt) { int k = (int) ((age - 0.4f) / 0.32f); if (k > n && n < Math.max(t.goal, t.punched.size())) { n++; if (n <= t.punched.size()) { sound.play(Sound.STAMP, 0.6f, 0.8f + n * 0.06f, 0); p.tick(0.4f); } } if (k > Math.max(t.goal, t.punched.size()) + 3) done = true; }
        boolean touch(int k, float x, float y) { if (k == DOWN && age > 1) age += 1.2f; return true; }
        void draw() {
            w.flat(); ink.ink(0x1a1530, 0.45f); ink.fill(w.parts, 0, 0, ink.W, ink.H); ink.clean();
            float y0 = ink.H * 0.36f; ink.panel("panel", 60, y0 - 150, ink.W - 60, y0 + 560); ink.middle(Ink.TITLE, 60, t.BRUNO < 0 ? "Who needs this road?" : "Who needs this bus?", ink.W / 2, y0 - 50, INK, 1);
            int all = Math.max(t.goal, t.punched.size()), per = 4; float gap = Math.min(215, (ink.W - 200) / 4);
            for (int i = 0; i < all; i++) { float x = ink.W / 2 + (i % per - 1.5f) * gap, y = y0 + 90 + i / per * 205 * (all > 8 ? 0.8f : 1); if (i < n && i < t.punched.size()) ticket(t.punched.get(i), x, y, 1.18f * (all > 8 ? 0.8f : 1), 0.04f * (i % 3 - 1)); else if (i < t.goal) { empty(x, y, 1.18f * (all > 8 ? 0.8f : 1), 0, PAPER); } }
        }
        float[] press() { return new float[]{500, 500}; }
    }
    /** Everybody who came, in front of the Sea Hall. */
    class Dance extends Beat {
        /** Not enough tickets: nobody dances, they wave the bus off for the winter. */
        final boolean won = t.punched.size() >= t.goal;
        void start() {
            w.tpan = 1080 - ink.W * 0.06f; w.tzoom = 0.68f; w.emilShown = false; if (won) sound.play(Sound.HELP, 0.6f, 1, 0);
            List<Integer> l = new ArrayList<Integer>(); for (int s : t.seat) if (s >= 0) l.add(s);
            for (int r : t.punched) if (!l.contains(r)) l.add(r);
            l.remove(Integer.valueOf(t.EMIL)); l.add(t.EMIL); l.add(story.who(t.BRUNO < 0 ? "josef" : "lukas")); if (t.BRUNO >= 0) { l.remove(Integer.valueOf(t.BRUNO)); l.add(story.who("ruth")); l.add(t.BRUNO); } if (t.step[t.HANA] > 0 && t.met[t.HANA]) l.add(story.who("felix"));
            w.bodies.clear();
            if (!won) {
                int n = l.size(), back = n / 2;
                for (int i = 0; i < n; i++) { boolean f = i >= back; int k = f ? i - back : i, m = f ? n - back : back; stand(l.get(i), f, (k + 0.5f) / m).mood = i % 3 == 0 ? "sad" : "calm"; }
                return;
            }
            // Whoever helped somebody is beside them now: couples dance, brothers stand shoulder to shoulder, and the rest do what is theirs.
            List<int[]> two = new ArrayList<int[]>();
            pair(l, two, t.BRUNO < 0 ? story.who("ruth") : t.BRUNO, t.BRUNO < 0 ? t.helper[story.who("ruth")] : story.who("ruth"));
            pair(l, two, t.IVO, t.MILAN); pair(l, two, t.HANA, story.who("felix")); pair(l, two, t.EMIL, story.who("josef")); if (t.BRUNO >= 0) { pair(l, two, t.PIA, t.VIKTOR); pair(l, two, t.TILDA, t.RICO); }
            int couples = two.size();
            for (int r : new ArrayList<Integer>(l)) if (couples < 4 && t.helper[r] >= 0 && r != t.GOAT && t.helper[r] != t.GOAT && r != t.EMIL && r != story.who("otto") && t.helper[r] != story.who("otto") && pair(l, two, r, t.helper[r])) couples++;
            for (int r : l) two.add(new int[]{r});
            int n = 0; for (int[] q : two) n += q.length;
            // The couples first in front, then behind, so that both rows are about as full.
            int[] room = {(n + 1) / 2, n / 2}; List<List<int[]>> rows = new ArrayList<List<int[]>>(); rows.add(new ArrayList<int[]>()); rows.add(new ArrayList<int[]>());
            for (int i = 0; i < two.size(); i++) { int[] q = two.get(i); int row = room[i % 2] >= q.length ? i % 2 : room[1 - i % 2] >= q.length ? 1 - i % 2 : room[0] >= room[1] ? 0 : 1; room[row] -= q.length; List<int[]> o = rows.get(row); o.add(i % 4 < 2 ? o.size() : 0, q); }
            for (int row = 1; row >= 0; row--) {
                int m = 0, k = 0; for (int[] q : rows.get(row)) m += q.length;
                for (int[] q : rows.get(row)) {
                    for (int i = 0; i < q.length; i++) {
                        World.Body b = stand(q[i], row == 0, (k + (q.length == 2 ? 1 + (i == 0 ? -0.36f : 0.36f) : 0.5f)) / m); b.dance = true; b.mood = "glad";
                        b.mate = q.length == 2 ? w.body(q[1 - i]) : null; if (b.mate != null) b.mate.mate = b;
                        b.role = q.length == 2 ? q[0] == t.IVO || q[0] == t.EMIL && t.EMIL >= 0 ? World.SIDE : World.COUPLE : q[i] == story.who("otto") && !t.things.contains("trumpet") && !t.past.contains("otto C") ? World.HORN : q[i] == t.LUKAS ? World.STIFF : q[i] == t.SAMI || q[i] == t.GOAT || q[i] == t.PIA ? World.JUMP : k % 3 == 1 ? World.CLAP : World.FREE;
                    }
                    // Whoever nobody could help stands and watches.
                    if (q.length == 1 && !happy(q[0])) w.body(q[0]).role = World.WATCH;
                    k += q.length;
                }
            }
            w.driver.mood = "glad";
        }
        /** Who has found what they were looking for, or never had to look on this journey. */
        boolean happy(int r) { return r >= 32 || t.needs(r) == 0 || t.done(r) || r == t.EMIL || t.BRUNO >= 0 && r == story.who("ruth") || r == t.LUKAS && t.BRUNO >= 0; }
        World.Body stand(int who, boolean front, float at) { World.Body b = w.add2(who); b.out = true; b.sit = false; b.size = b.tsize = front ? 0.66f : 0.58f; b.x = b.tx = 1080 - ink.W * 0.06f + ink.W / 2 + ink.W * 1.30f * (at - 0.5f) + (front ? 0 : 58); b.y = b.ty = front ? (ink.H - w.road) * 0.62f : 30; b.look(1); return b; }
        boolean pair(List<Integer> l, List<int[]> two, int a, int b) { if (a < 0 || b < 0 || a == b || !l.contains(a) || !l.contains(b) || !happy(a) || !happy(b)) return false; l.remove(Integer.valueOf(a)); l.remove(Integer.valueOf(b)); two.add(new int[]{a, b}); return true; }
        void step(float dt) {
            if (!won) for (World.Body b : w.bodies) { float q = (age * 0.5f + b.who * 0.37f) % 1; b.look(q < 0.7f ? -1 : 1); b.up = b.who % 4 != 0 && q < 0.6f; b.tlean = (float) Math.sin(age * 0.8f + b.who * 1.3f); if (q < dt * 0.5f && b.who % 3 == 1) b.hop = 0.6f; }
            else {
                for (World.Body b : w.bodies) {
                    if (b.role == World.COUPLE && b.mate != null) {
                        // Each couple goes round at its own pace, now and then, and looks at each other.
                        float mid = (b.tx + b.mate.tx) / 2, r = (b.tx - mid), a = (float) (Math.PI * World.ease((age * 0.31f + (b.who + b.mate.who) * 0.17f) % 1 * 2.2f - 0.6f)), turns = (int) (age * 0.31f + (b.who + b.mate.who) * 0.17f) % 2 == 0 ? 0 : 1;
                        float c = (float) Math.cos(a + turns * Math.PI), q = (float) Math.sin(a + turns * Math.PI) * Math.signum(r);
                        b.dx = mid + r * c - b.x; b.dy = 26 * q; b.look(r * c < 0 ? 1 : -1); b.mood = (int) (age / 1.9f + b.who * 0.6f) % 3 == 0 ? "calm" : "glad";
                    } else if (b.role == World.SIDE) { b.look((int) (age / 2.3f) % 2 == 0 && b.mate != null ? b.mate.tx > b.tx ? 1 : -1 : 0); b.mood = (int) (age / 2.3f + b.who * 0.5f) % 2 == 0 ? "glad" : "calm"; b.up = b.who % 2 == 0 && Math.sin(age * 0.9f) > 0.6f; }
                    else if (b.role == World.WATCH) { b.mood = "calm"; b.look(b.who == t.IVO ? -1 : b.who == t.MILAN ? 1 : (int) (age / 3.1f + b.who * 0.4f) % 2 == 0 ? 1 : 0); }
                    else { b.look((int) (age / 1.77f + b.who * 0.37f) % 2 == 0 ? 1 : -1); b.mood = b.role == World.STIFF ? (int) (age / 2.6f) % 3 == 2 ? "glad" : "calm" : (int) (age / 1.5f + b.who * 0.43f) % 4 == 0 ? "calm" : "glad"; }
                }
                w.sortByDepth();
            }
            if (age > 14) done = true;
        }
        boolean touch(int k, float x, float y) { if (k == DOWN && age > 3) done = true; return true; }
        void draw() {
            w.flat(); if (age < 1.5f) return;
            boolean sea = t.BRUNO < 0;
            String s = won ? sea ? "The road stays open!" : "The bus stays on the road!" : sea ? "The road closes for the winter." : "The bus goes to the museum till spring.";
            float in = Math.min(1, (age - 1.5f) * 3), y = slotY() + 230, z = Math.min(50, 50 * (ink.W - 170) / ink.wide(Ink.TITLE, 50, s)), wd = ink.wide(Ink.TITLE, z, s) / 2 + 50; String under = (won ? "" : t.punched.size() + " tickets of " + t.goal + ". ") + (sea ? "One year later..." : "In the spring..."); wd = Math.max(wd, ink.wide(Ink.TEXT, 40, under) / 2 + 50);
            ink.panel("panel", ink.W / 2 - wd, y - 62 - (1 - in) * 50, ink.W / 2 + wd, y + 100 - (1 - in) * 50);
            ink.middle(Ink.TITLE, z, s, ink.W / 2, y + 4 - (1 - in) * 50, won ? 0xb8651c : 0x33456b, 1);
            ink.middle(Ink.TEXT, 40, under, ink.W / 2, y + 62 - (1 - in) * 50, 0x7a6a72, 1);
        }
        float[] press() { return new float[]{500, 500}; }
    }

    void finishJourney() {
        List<String> l = new ArrayList<String>();
        String plus = story == chapter[1] ? "+" : "";
        StringBuilder how = new StringBuilder(" ");
        for (int r = 0; r < story.id.size(); r++) if (t.met[r] && story.cards.containsKey(story.id.get(r) + " " + t.card(r))) { l.add(plus + story.id.get(r) + " " + t.card(r)); how.append(story.id.get(r)).append(' ').append(t.card(r)).append(' '); }
        // What became of the road comes first, and the second chapter remembers it.
        boolean won = t.punched.size() >= t.goal;
        l.add(0, plus + (plus.isEmpty() ? "josef " : "lukas ") + (won ? "W" : "L"));
        if (plus.isEmpty()) save.past = how + "road " + (won ? "W " : "L ");
        save.best = Math.max(save.best, t.punched.size()); save.journeys++;
        List<String> fresh = new ArrayList<String>(); for (String c : l) if (save.cards.add(c)) fresh.add(c);
        save.trip = ""; if (won) save.stops.clear(); keep();
        page = new Post(l, fresh, null);
        t = null; hud = false;
        title();
    }

    // ---- The first page --------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------

    void title() {
        beats.clear(); now = null; hud = false; t = null; w.bodies.clear(); w.inCave = false; w.road = road(false); w.cover = null; motor.stop(); w.barnAt = -99999; w.stripes = BAND; ghosts.clear(); hint = null; bubble = null; picked = -1; flying = -1; bike = null; hidden = null;
        view(); w.tpan = w.pan = 0;
        then(new Title());
    }
    class Title extends Beat implements Pressed {
        void start() {
            w.emilShown = true;
            // Whoever is on board now, or a few friends.
            Trip k = save.trip.isEmpty() ? null : read(save.trip);
            if (w.land == null || !w.land.name.equals(k == null ? "village" : k.here())) w.put(k == null ? "village" : k.here());
            w.homeward = k != null && save.part == 1;
            if (k != null) { story = chapter[save.part]; t = k; place(); w.emilShown = k.emilAboard; t = null; }
            // Before the first journey some of those one will meet sit in the bus already, so that it isn't empty.
            if (k == null) { String[] who = {"ruth", "otto", "hana", "sami", "goat"}; int[] at = {4, 1, 2, 5, 0}; for (int i = 0; i < 5; i++) { World.Body b = w.add(story.who(who[i])); b.x = b.tx = SX[at[i]]; b.y = b.ty = seatY(at[i]); b.sit = true; b.out = false; if (i == 1) b.act = "play"; } }
            w.setAt = -9999; motor.start(620); view();
        }
        void step(float dt) { motor.gas = false; motor.v = 620; }
        public void act(String n) {
            if (n.equals("go")) { Trip k = save.trip.isEmpty() ? null : read(save.trip); sound.play(Sound.HORN, 0.8f, 1, 0); if (k != null) resume(k); else if (!save.stops.isEmpty()) page = again(); else if (save.past.isEmpty()) begin(0); else page = new Chapters(); }
            else if (n.equals("new")) { page = new Chapters(); }
        }
        void draw() {
            w.flat();
            float s = Math.min(1, (ink.W - 60) / 1000), y = top + 210 * s + 10;
            float room = w.road - 1000 - top; if (room < 420 * s) s = Math.max(0.62f, room / 420); y = top + 210 * s;
            logo(ink.W / 2, y, s);
            boolean on = !save.trip.isEmpty();
            float by = ink.H - bottom - 250;
            paper("go", on ? "Drive on" : "Set off", ink.W / 2, by, 560, 160, "red", 0xfff4d8, 74);
            float yb = ink.H - bottom - 82;
            float x0 = ink.W / 2 - (on ? 330 : 248);
            round("album", "b_cards", x0, yb, 0.95f); round("coach", "b_coach", x0 + 165, yb, 0.95f);
            round("sound", "b_sound", x0 + 330, yb, 0.95f); if (!save.sound) ink.mid(w.parts, "slash", x0 + 330, yb, 0.95f, 0);
            round("music", "b_music", x0 + 495, yb, 0.95f); if (!save.music) ink.mid(w.parts, "slash", x0 + 495, yb, 0.95f, 0);
            if (on) round("new", "b_again", x0 + 660, yb, 0.95f);
        }
        float[] press() { return App.this.button("go") == null ? null : new float[]{ink.W / 2, ink.H - bottom - 250}; }
    }
    private static final float[][] LETTERS = {{0, 0, 4, 0}, {2, 0, 2, 6.5f}, {0, 6.5f, 0, 0, 4, 0, 4, 3.2f, 0.4f, 3.2f}, {1.8f, 3.2f, 4, 4.6f, 4, 6.5f}, {0, 6.5f, 0, 2, 2, 0, 4, 2, 4, 6.5f}, {0, 4, 4, 4}, {0, -0.5f, 0, 3.6f, 2, 6, 4, 3.6f, 4, -0.5f}, {4, 0, 0, 0, 0, 6, 4, 6}, {0, 3, 3.2f, 3}, {0, -0.5f, 0, 6, 3.8f, 6}};
    /** Which strokes make T R A V E L. */
    private static final int[][] WORD = {{1, 0}, {3, 2}, {5, 4}, {6}, {8, 7}, {9}};
    private static final int[] ROLL = {0xf0302f, 0xff7a1a, 0xffc21a, 0x1fc7be, 0x2f74ff};
    /** The name of the game, laid of five tapes at once; the letters bounce a little, one after the other, like the seats of a bus. */
    void logo(float x, float y, float s) {
        float u = 22.5f * s, t = 7.6f * s, step = 172 * s, x0 = x - step * 2.5f; float[] q = new float[12];
        for (int pass = 0; pass < 2; pass++) for (int i = 0; i < 6; i++) {
            float hop = 9 * s * (float) Math.pow(Math.max(0, Math.sin(time * 3.2f - i * 0.55f)), 3), lx = x0 + i * step - 2 * u + (i == 0 ? 20 * s : 0), ly = y - 112 * s - hop;
            for (int j : WORD[i]) { float[] l = LETTERS[j]; for (int k = 0; k < l.length; k += 2) { q[k] = lx + l[k] * u; q[k + 1] = ly + l[k + 1] * u; } ink.bent(q, l.length / 2, 1.3f * u); if (pass == 0) ink.band(0, t * 5 + 26 * s, INK, 1); else ink.ribbon(ROLL, t, 1.2f, 1); }
        }
        float w2 = ink.wide(Ink.TITLE, 74 * s, "IN STYLE") + 80 * s, yy = y + 122 * s;
        ink.bar(x, yy, w2 + 24 * s, 116 * s, 14 * s, -0.025f, INK, 1); ink.bar(x, yy, w2, 92 * s, 8 * s, -0.025f, PAPER, 1); ink.middle(Ink.TITLE, 74 * s, "IN STYLE", x, yy + 26 * s, RED, 1);
    }
    /** A journey from the save, in its own chapter. */
    Trip read(String x) { Trip k = Trip.read(chapter[save.part], x); if (k != null) k.past = save.past; return k; }
    void begin(int part) { rolls = 0; hint = null; save.part = part; story = chapter[part]; w.homeward = part == 1; t = new Trip(story); t.past = save.past; save.trip = ""; save.stops.clear(); w.bodies.clear(); go(true); }
    void resume(Trip k) {
        t = k; story = chapter[save.part]; w.homeward = save.part == 1; w.bodies.clear(); w.cover = null; w.inCave = false; w.road = road(false); w.wipe = -1; w.tpan = w.pan = 0; bike = null; hidden = null; flying = -1; hint = null; bubble = null; page = null; quietRun = 0;
        beats.clear(); motor.stop(); w.wide(); w.zoom = 1; w.climb = 0;
        w.put(t.here()); place(); w.setAt = -9999;
        go(true);
    }

    // ---- Pages -----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------

    public abstract class Page {
        float age;
        void step(float dt) { }
        abstract void draw();
        void touch(int kind, float x, float y) { }
        void act(String n) { }
        void back() { page = null; }
        void shade(float a) { ink.ink(0x1a1530, a); ink.fill(w.parts, 0, 0, ink.W, ink.H); ink.clean(); buttons.clear(); }
    }
    /** Which way: to the sea, or home again once the sea has been reached. */
    class Chapters extends Page {
        final boolean open = !save.past.isEmpty(), under = !save.trip.isEmpty();
        void draw() {
            shade(0.7f);
            ink.middle(Ink.TITLE, 80, "Which journey?", ink.W / 2, top + 130, 0xfff4d8, 1);
            if (under) ink.middle(Ink.TEXT, 42, "The one you are on will end. Postcards stay.", ink.W / 2, top + 196, 0xfff4d8, 1);
            float cw = Math.min(960, ink.W - 80), ch = Math.min(640, (ink.H - top - bottom - 420) / 2);
            for (int i = 0; i < 2; i++) {
                float cx = ink.W / 2, cy = top + 250 + ch / 2 + i * (ch + 30), hw = cw / 2, hh = ch / 2;
                boolean on = i == 0 || open;
                float d = on ? button("part" + i, cx, cy, cw, ch) * 5 : 0;
                ink.panel("panel", cx - hw + d, cy - hh + d, cx + hw - d, cy + hh - d);
                
                float ih = ch - 190, iw = cw - 52, v = ih / iw * 360 / 440;
                if (!on) ink.over(0x3a3262, 0.86f);
                place(World.landOf(i == 0 ? "lake" : "forest"), i == 1, cx - iw / 2, cy - hh + 26, cx + iw / 2, cy - hh + 26 + ih); ink.clean();
                String[] who = i == 0 ? new String[]{"ruth", "sami", "otto", "hana"} : new String[]{"bruno", "pia", "yrsa", "rico"};
                if (on) for (int j = 0; j < 4; j++) head(chapter[1].id.indexOf(who[j]), cx - iw / 2 + iw * (j + 0.5f) / 4, cy - hh + ih - 44, 1.15f);
                ink.text(Ink.TITLE, 62, i == 0 ? "To the sea" : on ? "Going home" : "First to the sea", cx - hw + 46, cy + hh - 82, INK, 1, 99);
                int n = 0, all = chapter[i].cards.size(); for (String c : save.cards) if (c.startsWith("+") == (i == 1)) n++;
                String x = on ? n + " of " + all + " postcards" : "Then the bus drives home"; ink.text(Ink.TEXT, 40, x, cx - hw + 46, cy + hh - 34, 0x7a6a72, 1, 99);
                if (on) ink.mid(w.parts, "b_next", cx + hw - 100, cy + hh - 82, 0.95f, 0);
            }
            round("shut", "b_close", 96, ink.H - bottom - 86, 1);
        }
        void act(String n) { if (n.startsWith("part")) { page = null; sound.play(Sound.HORN, 0.8f, 1, 0); begin(n.charAt(4) - '0'); } else page = null; }
    }
    /** After a journey that didn't bring enough tickets: its stops, to go on from any of them. */
    Page again() { Menu m = new Menu(); m.stops = m.lost = true; return m; }
    /** The pause: on, back to an earlier stop, switches. */
    class Menu extends Page {
        boolean stops, lost;
        void draw() {
            shade(0.6f);
            float y = top + 210;
            ink.middle(Ink.TITLE, lost ? 64 : 84, lost ? "Try again from which stop?" : stops ? "Back to which stop?" : "Taking a break", ink.W / 2, y, 0xfff4d8, 1);
            if (stops) {
                float cw = Math.min(310, (ink.W - 60) / 3), ch = Math.min(cw * 1.32f, (ink.H - bottom - 180 - y - 100) / 3 - 14);
                for (int i = 0; i < save.stops.size() - (lost ? 1 : 0); i++) {
                    Trip k = read(save.stops.get(i)); if (k == null) continue;
                    float x = ink.W / 2 + (i % 3 - 1) * cw, cy = y + 100 + ch / 2 + i / 3 * (ch + 14); int l = World.landOf(k.here());
                     button("stop" + i, x, cy, cw - 20, ch - 10);
                    ink.panel("panel", x - cw / 2 + 8, cy - ch / 2, x + cw / 2 - 8, cy + ch / 2); place(l, save.part == 1, x - cw / 2 + 26, cy - ch / 2 + 18, x + cw / 2 - 26, cy + ch / 2 - 74); ink.middle(Ink.BOLD, 32, SIGN[l], x, cy + ch / 2 - 28, INK, 1);
                }
                round("back", "b_back", 90, ink.H - bottom - 90, 1);
                if (lost) paper("new", "Another journey", ink.W / 2 + 60, ink.H - bottom - 90, 620, 140, "panel", INK, 52);
                return;
            }
            int rows = save.stops.isEmpty() ? 6 : 7; float gap = Math.min(180, (ink.H - bottom - 90 - y - 120) / (rows + 0.2f)), th = Math.min(150, gap - 22), by = y + 60 + gap / 2;
            paper("on", "Drive on", ink.W / 2, by, 640, th, "red", 0xfff4d8, 66); by += gap;
            paper("about", "What's it all about?", ink.W / 2, by, 760, th, "panel", INK, 52); by += gap;
            if (!save.stops.isEmpty()) { paper("stops", "Back to an earlier stop", ink.W / 2, by, 760, th, "panel", INK, 52); by += gap; }
            paper("album", "Postcards", ink.W / 2, by, 640, th, "panel", INK, 52); by += gap;
            paper("coach", "Emil's advice", ink.W / 2, by, 640, th, "panel", INK, 52); by += gap;
            paper("home", "Title page", ink.W / 2, by, 640, th, "panel", INK, 52); by += gap;
            paper("slow", save.slow ? "Talk: slow" : "Talk: quick", ink.W / 2, by, 640, th, "panel", INK, 52); by += gap;
            float yb = by - gap * 0.1f; round("sound", "b_sound", ink.W / 2 - 90, yb, 1); if (!save.sound) ink.mid(w.parts, "slash", ink.W / 2 - 90, yb, 1, 0); round("music", "b_music", ink.W / 2 + 90, yb, 1); if (!save.music) ink.mid(w.parts, "slash", ink.W / 2 + 90, yb, 1, 0);
        }
        void back() { if (lost) page = null; else if (stops) stops = false; else page = null; }
        void act(String n) {
            if (n.equals("on")) page = null; else if (n.equals("about")) page = new About(this); else if (n.equals("slow")) { save.slow = !save.slow; keep(); } else if (n.equals("stops")) stops = true; else if (n.equals("back")) back(); else if (n.equals("new")) page = new Chapters();
            else if (n.equals("home")) { page = null; title(); }
            else if (n.startsWith("stop")) { int i = Integer.parseInt(n.substring(4)); Trip k = read(save.stops.get(i)); while (save.stops.size() > i + 1) save.stops.remove(save.stops.size() - 1); if (k != null) { save.trip = save.stops.get(i); keep(); resume(k); } }
        }
    }
    /** The conductor's five pieces of advice, to read again at any time, and the switch that keeps him quiet. */
    class Tips extends Page {
        final Page from; int n;
        Tips(Page from) { this.from = from; }
        final String[] head = {"At the wheel", "Neighbours help", "Who can help?", "Lost and found", "A full bus", "Nine tickets"};
        final String[] text = {"Hold to drive. In the air, let go to glide and land softly. Catch the tape! The next big jump lasts longer, and seven rolls give you one more talk.",
            "The white bubble is what a rider needs. Seat them next to somebody who can help. Then drive!",
            "Tap a rider, or lift one: whoever can help lights up in yellow.",
            "Every lost thing on the rack belongs to somebody. Give it back! That helps them too.",
            "A rider with a punched ticket is happy to step off at a stop: drag them out of the bus. But then they can't help anyone else.",
            "Most riders have two wishes, and each is half a ticket. Nine whole tickets at the end win. Who helps decides how each story ends."};
        void draw() {
            shade(0.6f);
            float x0 = 50, x1 = ink.W - 50, y0 = Math.max(top + 120, ink.H * 0.16f), y1 = Math.min(ink.H - bottom - 330, y0 + 1180);
            ink.panel("panel", x0, y0, x1, y1);
            ink.middle(Ink.TITLE, 72, head[n], ink.W / 2, y0 + 110, 0x33456b, 1);
            float my = y0 + (y1 - y0) * 0.40f, m = ink.W / 2;
            if (n == 0) { for (int i = 0; i < 7; i++) ink.bar(m - 200, my - 60 + i * 24 * (1 - 0.3f * wheel()) + 40 * wheel(), 220 + i * 11, 21 * (1 - 0.3f * wheel()), 5, 0, i == 0 || i == 6 ? INK : i == 1 || i == 5 ? RED : i == 3 ? GOLD : 0xff7a1a, 1); ink.mid(w.parts, "finger", m - 150, my + 110 - 20 * (1 - wheel()), 1.1f, -0.2f); ink.mid(w.parts, "horn", m + 200, my, 0.95f, -0.10f); }
            else if (n == 1) { two(m, my, "ruth", "otto", "music", null, true); }
            else if (n == 2) { two(m, my, "sami", "milan", "sea", "sea", false); }
            else if (n == 3) { ink.mid(w.parts, "shoe", m - 190, my, 1.5f, 0); head(chapter[1].id.indexOf("ruth"), m + 190, my, 1.7f); dashes(m - 60, my, m + 70); }
            else if (n == 4) { ticket(story.who("ida"), m - 230, my, 1.5f, -0.06f); dashes(m - 110, my, m + 70); head(chapter[1].id.indexOf("ida"), m + 200, my, 1.7f); }
            else for (int i = 0; i < 9; i++) { float x = m + (i - 4) * 94; if (i < 6) ticket(new int[]{1, 3, 7, 8, 10, 12}[i], x, my, 0.78f, 0.04f * (i % 3 - 1)); else { empty(x, my, 0.78f, 0, PAPER); } }
            List<String> l = ink.wrap(Ink.TEXT, 46, text[n], x1 - x0 - 130);
            for (int i = 0; i < l.size(); i++) ink.text(Ink.TEXT, 46, l.get(i), x0 + 65, y0 + (y1 - y0) * 0.66f + i * 58, INK, 1, 999);
            float yb = y1 + 90;
            if (n > 0) round("before", "b_back", 130, yb, 1); if (n < 5) round("after", "b_next", ink.W - 130, yb, 1);
            for (int i = 0; i < 6; i++) { ink.ink(i == n ? GOLD : 0xffffff, i == n ? 1 : 0.5f); ink.mid(w.parts, "dot", ink.W / 2 + (i - 2.5f) * 50, yb, 0.8f, 0); } ink.clean();
            paper("quiet", save.coach ? "Emil helps on the road: yes" : "Emil helps on the road: no", ink.W / 2 + 60, ink.H - bottom - 100, 740, 130, "panel", INK, 42);
            round("shut", "b_close", 90, ink.H - bottom - 100, 1);
        }
        private float wheel() { return age % 2.4f < 1.4f ? Math.min(1, age % 2.4f * 8) : Math.max(0, 1 - (age % 2.4f - 1.4f) * 8); }
        /** A small film: a rider comes to sit beside the other, and what was on their mind is gone. */
        void two(float m, float y, String a, String b, String want, String know, boolean near) {
            float q = age % 4.2f, go = near ? Math.max(0, Math.min(1, (q - 1.0f) / 0.5f)) : 0, e = go * go * (3 - 2 * go), xa = m - 270 + 150 * e, xb = m + 110, s = near ? Math.max(0, 1 - Math.max(0, q - 2.2f) * 5) : 1;
            if (near && q > 2.2f && q < 3.2f) { ink.ink(0xffe27a, 0.8f * (3.2f - q)); ink.mid(w.parts, "glow", (xa + xb) / 2, y - 60, 3.2f, 0); ink.clean(); }
            if (!near) { xa = m - 200; xb = m + 200; }
            float hop = near && q > 2.2f && q < 2.9f ? 30 * (float) Math.sin((q - 2.2f) / 0.7f * Math.PI) : 0;
            head(story.id.indexOf(a), xa, y + 60 - hop - 20 * (float) Math.sin(go * Math.PI), 1.6f); head(story.id.indexOf(b), xb, y + 60, 1.6f);
            if (s > 0) { ink.ink(0xffffff, 1); ink.mid(w.parts, "bubble", xa - 90, y - 110, 1.0f * s, 0); ink.clean(); icon(want, xa - 90, y - 110, 100 * s); }
            float k = near ? 1 : 0.9f + 0.1f * (float) Math.sin(time * 5); ink.ink(0xffe9a8, 1); ink.mid(w.parts, "bubble", xb + 100, y - 110, k, 0); ink.clean(); icon(want, xb + 100, y - 110, 100 * k);
            if (!near) { ink.mid(w.parts, "finger", xa + 40, y + 150 + 14 * (float) Math.sin(time * 4), 0.8f, -0.2f); }
        }
        void dashes(float x0, float y, float x1) { for (int i = 0; i < 3; i++) { ink.ink(RED, 1); ink.mid(w.parts, "dash", x0 + (x1 - x0) * (i + 0.5f) / 3, y, 0.36f, 0); } ink.clean(); }
        void back() { page = from; }
        void act(String s) { if (s.equals("shut")) back(); else if (s.equals("before")) { n = Math.max(0, n - 1); age = 0; } else if (s.equals("after")) { n = Math.min(5, n + 1); age = 0; } else if (s.equals("quiet")) { save.coach = !save.coach; keep(); } }
    }

    private static final String[] FROM = {"ruth B village", "ruth E village", "kaspar D lake", "nadia B village", "vera E town", "+amira E town", "+pia E snow", "+pia F village", "+bo E houses", "+dora E forest", "+yrsa E sea", "+rico E town", "+viktor E town", "ida C houses", "ida A lemon", "ida B hut", "nadia A village", "nadia C houses", "kaspar A village", "kaspar B lake", "kaspar C hut", "lukas A town", "lukas B hut", "lukas C hut", "ivo A harbour", "milan A harbour", "ivo B houses", "milan B houses", "ivo C houses", "milan C houses", "petra A harbour", "petra B forest", "petra C harbour", "goat A lemon", "goat B lake", "goat C mill", "goat D forest", "leopold A lemon", "vera B lemon", "otto C mill", "sami A harbour", "hana A harbour",
        "+amira A town", "+amira B town", "+amira C town", "+pia A town", "+pia B town", "+pia C town", "+jun A snow", "+jun B hut", "+jun C town", "+bo A houses", "+bo B houses", "+bo C harbour", "+dora A snow", "+dora B hut", "+dora C harbour", "+yrsa A lake", "+yrsa B sea", "+yrsa C snow", "+tilda A town", "+tilda B town", "+tilda C town", "+rico A lemon", "+rico B town", "+rico C town", "+nils A houses", "+nils B forest", "+nils C forest", "+nils E snow", "+goat A forest", "+goat B lake", "+goat D mill", "+marta A lemon", "+marta B harbour", "+marta C houses", "+viktor A town", "+viktor B town", "+viktor C town", "+emil A gorge", "+emil B mill"};
    /** A card's chapter and its name there: those of the second begin with a plus. */
    Story of(String c) { return chapter[c.startsWith("+") ? 1 : 0]; }
    static String bare(String c) { return c.startsWith("+") ? c.substring(1) : c; }
    static String landOfCard(String c) { for (String f : FROM) if (f.startsWith(c + " ")) return f.substring(c.length() + 1); return c.startsWith("+") ? "village" : "sea"; }
    /** Who stands beside the writer on the picture. */
    int friend(String c) {
        Story story = of(c);
        String[] q = {"ruth A vera", "ruth B leopold", "ruth E lukas", "ruth G goat", "sami A ivo", "sami B milan", "otto A ruth", "otto B leopold", "ida A emil", "ida B lukas", "hana A felix", "hana B felix", "kaspar A sami", "kaspar B petra", "kaspar D ivo", "nadia B kaspar", "vera B hana", "vera E leopold", "nadia A emil", "ivo A milan", "ivo B milan", "milan A ivo", "milan B ivo", "vera A ruth", "leopold A nadia", "leopold B emil", "petra A sami", "petra B kaspar", "goat A ida", "goat B hana", "goat C otto", "lukas A nadia", "lukas B emil", "emil A josef", "emil B josef",
            "+bruno A ruth", "+bruno B ruth", "+bruno C ruth", "+amira A sami", "+amira B yrsa", "+amira E tilda", "+pia A jun", "+pia B nils", "+pia E dora", "+pia F emil", "+jun A yrsa", "+jun B tilda", "+bo A nils", "+bo E marta", "+dora B tilda", "+dora E goat", "+yrsa B bo", "+yrsa E bruno", "+rico B jun", "+rico E dora", "+bo B dora", "+dora A yrsa", "+yrsa A amira", "+tilda A rico", "+tilda B viktor", "+rico A emil", "+rico C tilda", "+nils A marta", "+nils B dora", "+nils E jun", "+goat A bruno", "+goat B marta", "+marta A petra", "+marta B petra", "+viktor A pia", "+viktor B pia", "+viktor E pia"};
        for (String f : q) if (f.startsWith(c + " ")) return story.who(f.substring(c.length() + 1));
        return -1;
    }
    /** One postcard: a painted front, and what was written on the back. */
    void postcard(String c, float cx, float cy, float s, float turn) {
        int r = of(c).who(bare(c).split(" ")[0]);
        float hw = 470 * s, hh = 330 * s;
        ink.panel("panel", cx - hw, cy - hh, cx + hw, cy + hh);
        place(World.landOf(landOfCard(c)), false, cx - hw + 26 * s, cy - hh + 26 * s, cx + hw - 26 * s, cy + hh - 26 * s);
        int f = friend(c);
        World.Body a = model(r), b = f < 0 ? null : model(f);
        float y = cy + hh - 40 * s;
        if (b != null) { b.look(-1); b.mood = "glad"; b.face = -1; w.person(b, cx + 125 * s, y, 0.70f * s, 0xffffff); }
        a.look(b == null ? 0 : 1); a.face = 1; a.mood = c.endsWith(" C") || c.endsWith(" D") || c.endsWith(" L") ? "calm" : "glad"; w.person(a, cx - (b == null ? 0 : 125 * s), y, 0.70f * s, 0xffffff);
    }
    private final World.Body[] models = new World.Body[32];
    private World.Body model(int r) { if (models[r] == null) { models[r] = w.fresh(r); models[r].sit = false; } return models[r]; }
    void writing(String c, float cx, float y0, float bw, float room) {
        Story story = of(c);
        Story.Card k = story.cards.get(bare(c));
        int r = story.who(bare(c).split(" ")[0]);
        // As large as the page allows.
        float z = 68; List<String> l;
        do { z -= 4; l = ink.wrap(Ink.TEXT, z, k.words, bw - 330); } while (z > 48 && l.size() * z * 1.25f + 250 > room);
        float g = z * 1.25f, h = Math.max(300, l.size() * g + 230 + (z - 48) * 2);
        ink.panel("panel", cx - bw / 2, y0, cx + bw / 2, y0 + h);
        for (int i = 0; i < l.size(); i++) ink.text(Ink.TEXT, z, l.get(i), cx - bw / 2 + 50, y0 + 40 + z + i * g, INK, 1, 999);
        String why = "Because " + k.because + "."; float zw = Math.min(z * 0.84f, 40 * (bw - 100) / Math.max(1, ink.wide(Ink.TEXT, 40, why)));
        ink.text(Ink.TITLE, z + 2, story.name.get(r), cx - bw / 2 + 50, y0 + h - 60 - zw, deep(BAND[story.band.get(r)]), 1, 99);
        ink.text(Ink.TEXT, zw, why, cx - bw / 2 + 50, y0 + h - 42, 0x4a3f55, 1, 999);
        ink.mid(w.parts, "stamp", cx + bw / 2 - 112, y0 + 112, 1.05f, 0.03f); ink.ink(0xffffff, 0.85f); ink.mid(w.parts, "postmark", cx + bw / 2 - 160, y0 + 160, 0.95f, -0.1f); ink.clean();
    }
    class Post extends Page {
        final List<String> l, fresh; final Page from; int n;
        Post(List<String> l, List<String> fresh, Page from) { this.l = l; this.fresh = fresh; this.from = from; }
        void draw() {
            shade(0.72f);
            float in = Math.min(1, age * 4), s = Math.min(1.12f, (ink.W - 40) / 940), room = ink.H - top - bottom - 330 - 660 * s, cy = top + 140 + 330 * s + Math.max(0, room - 620) * 0.45f + (1 - in) * 200;
            if (from == null) ink.middle(Ink.TITLE, 60, l.get(0).startsWith("+") ? "In the spring" : "One year later", ink.W / 2, top + 70, 0xfff4d8, 1);
            postcard(l.get(n), ink.W / 2, cy, s, 0);
            if (fresh.contains(l.get(n))) { ink.ink(RED, 1); ink.mid(w.parts, "dot", ink.W / 2 + 400 * s, cy - 290 * s, 3.2f, 0); ink.clean(); ink.middle(Ink.BOLD, 34, "NEW", ink.W / 2 + 400 * s, cy - 278 * s, 0xfff4d8, 1); }
            writing(l.get(n), ink.W / 2, cy + 330 * s + 30, Math.min(ink.W - 40, 1060), room);
            float yb = ink.H - bottom - 100;
            round("shut", "b_close", 96, yb, 1); if (n > 0) round("before", "b_back", ink.W - 290, yb, 1);
            round("after", "b_next", ink.W - 110, yb, 1.1f);
            ink.middle(Ink.BOLD, 40, (n + 1) + " / " + l.size(), ink.W / 2 - 40, yb + 14, 0xfff4d8, 1);
        }
        void turn(int d) { if (n + d >= l.size()) { if (from != null) page = new Album(null); else if (!save.stops.isEmpty()) page = again(); else page = new Chapters();  return; } n = Math.max(0, n + d); age = 0; sound.play(Sound.PAPER, 0.7f, 1, 0); }
        void touch(int k, float x, float y) { if (k == DOWN && age > 0.4f) turn(1); }
        void act(String s) { if (s.equals("shut")) page = from; else if (s.equals("before")) turn(-1); else if (s.equals("after")) turn(1); }
        void back() { page = from; }
    }
    /** All postcards there are: a row for each rider, a place for each way their story can end. */
    class Album extends Page {
        final Page from; float at, drag, speed; boolean moved; float downY;
        final List<List<String>> rows = new ArrayList<List<String>>();
        Album(Page from) { this.from = from; for (int i = 0; i < 2; i++) if (i == 0 || !save.past.isEmpty()) for (String r : chapter[i].id) { List<String> l = new ArrayList<String>(); for (String c : chapter[i].cards.keySet()) if (c.startsWith(r + " ")) l.add((i == 0 ? "" : "+") + c); if (!l.isEmpty()) rows.add(l); } }
        float cw() { return Math.min(220, (ink.W - 170) / 5); }
        float rh() { return 210; }
        void step(float dt) { if (!down) { at += speed * dt; speed *= Math.max(0, 1 - dt * 4); } float max = Math.max(0, rows.size() * rh() - (ink.H - top - 170 - bottom - 190)); if (!down) at = Math.max(0, Math.min(max, at)); }
        void draw() {
            shade(0.85f);
            for (int i = 0; i < rows.size(); i++) {
                float y = top + 260 + i * rh() - at; if (y < top + 60 || y > ink.H + 100) continue;
                List<String> l = rows.get(i); Story story = of(l.get(0)); int r = story.who(bare(l.get(0)).split(" ")[0]); boolean any = false; for (String c : l) any |= save.cards.contains(c);
                if (!any) ink.over(0x4a4468, 0.96f); head(r, 84, y, 0.8f); ink.clean();
                for (int j = 0; j < l.size(); j++) {
                    float x = 160 + cw() * (j + 0.5f), hw = cw() / 2 - 8, hh = 82; String c = l.get(j);
                    if (save.cards.contains(c)) { button("card " + c, x, y, cw() - 16, 160); ink.panel("panel", x - hw, y - hh, x + hw, y + hh); place(World.landOf(landOfCard(c)), false, x - hw + 14, y - hh + 12, x + hw - 14, y + hh - 12); int f = friend(c); head(r, x - (f < 0 ? 0 : 42), y + 14, 0.62f); if (f >= 0) head(f, x + 46, y + 18, 0.56f); }
                    else { int col = BAND[story.band.get(r)]; ink.bar(x, y, cw() - 16, 160, 14, 0, Folk.mix(0x241c33, col, any ? 0.55f : 0.25f), 1); ink.bar(x, y, cw() - 30, 146, 9, 0, 0x241c33, 1); for (int q = 0; q < 3; q++) ink.bar(x, y + 34 + q * 18, cw() - 60 - q * 26, 9, 3, 0, Folk.mix(0x241c33, col, any ? 0.45f : 0.18f), 1); }
                }
            }
            ink.ink(0x241c33, 1); ink.fill(w.parts, 0, 0, ink.W, (top + 148)); ink.clean();
            ink.middle(Ink.TITLE, 70, "Postcards", ink.W / 2, top + 72, 0xfff4d8, 1); ink.middle(Ink.BOLD, 38, save.cards.size() + " of " + (chapter[0].cards.size() + (save.past.isEmpty() ? 0 : chapter[1].cards.size())), ink.W / 2, top + 124, 0xf0b43a, 1);
            ink.ink(0x241c33, 1); ink.fill(w.parts, 0, ink.H - bottom - 176, ink.W, ink.H); ink.clean();
            round("shut", "b_close", ink.W / 2, ink.H - bottom - 90, 1);
        }
        void touch(int k, float x, float y) { if (k == DOWN) { drag = y; downY = y; speed = 0; } else if (k == MOVE) { at -= y - drag; speed = -(y - drag) * 40; drag = y; } }
        void act(String s) { if (s.equals("shut")) page = from; else if (s.startsWith("card ")) { List<String> o = new ArrayList<String>(); o.add(s.substring(5)); page = new Post(o, new ArrayList<String>(), this) { void turn(int d) { page = Album.this; } }; } }
        void back() { page = from; }
    }
}
