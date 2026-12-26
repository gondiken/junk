package nail.game;

import nail.audio.Sound;
import nail.gfx.Draw;
import nail.gfx.Gl;
import nail.gfx.Plate;
import nail.sim.Field;
import nail.sim.Perks;
import nail.sim.Pole;
import nail.sim.Who;

/** The game: which page is showing, fingers, what is kept. */
public final class App {
    public static final int DOWN = 0, MOVE = 1, UP = 2, CANCEL = 3;
    public static final int HOME = 0, MAP = 1, TEAM = 2, FREE = 3, LESSONS = 4, SETTINGS = 5, CREDITS = 6, TALE = 7, BATTLE = 8, CHOOSE = 9;
    private final Platform dev; private final Sound snd;
    public Ui ui; public View v; private Draw d; public Battle b; public Story st = new Story(); Keep keep;
    private int w, h; private float top, bottom; public int page; private float t; private final Swarm title = new Swarm(); private boolean named;
    private Field scene; private Plate plate; private Tale tale; private int afterTale; private boolean sure;
    // Where a battle came from.
    private static final int STORY = 0, OUTSIDE = 1, LESSON = 2; private int sort; private int lessonBack; private Story was;
    public App(Platform dev, Sound snd) { this.dev = dev; this.snd = snd; }
    public void insets(float t, float bt) { top = t; bottom = bt; }
    public void created(Gl gl, int w, int h) {
        d = new Draw(gl); int[] z = new int[2]; byte[] n = dev.picture("things_n.png", z), c = dev.picture("things_c.png", z); d.things(n, c, z[0], z[1]); ui = new Ui(d, dev); v = new View(d); named = false; resized(w, h);
        if (keep == null) { keep = Keep.read(dev.load()); if (keep.story != null) st = keep.story; sounds(); open(HOME); } else if (page != BATTLE) back(scene); else b.fresh(ui, v);
    }
    /** For checks: straight into a battle of the story. */
    public void begin(Story t) { st = t; battle(Levels.get(st), STORY); }
    /** For checks: the map of a story as it stands. */
    public void visit(Story t) { st = t; stored = t.copy(); for (int i = 0; i < Who.COUNT; i++) if (t.is[i] != 0) keep.met |= 1 << i; save(); open(MAP); }
    private void battle(Level l, int sort) { this.sort = sort; b = new Battle(l, st, ui, v, snd, dev); if (sort == OUTSIDE) { b.f.perks = new Perks(); } page = BATTLE; t = 0; told = false; snd.place(1, sort == STORY ? st.at / 23f : 0.5f); }
    public void resized(int w, int h) { this.w = w; this.h = h; d.size(w, h); ui.size(w, h, top, bottom); named = false; if (b != null) b.layout(); if (page != BATTLE && scene != null) { if (page == MAP) map(st.at, false); else background(plate); } }
    private void sounds() { snd.on = keep.sound; snd.music = keep.music; }
    private void save() { keep.story = st.at > 0 || st.is[Who.NAIL] != 0 ? st : keep.story; dev.save(keep.write()); }

    // ---- Pages ---------------------------------------------------------------------------------------------------------------------------------------------

    public void open(int p) {
        if (p == MAP && st.at >= Levels.COUNT) p = HOME;
        page = p; t = 0; sure = false; snd.place(p == MAP || p == TEAM || p == CHOOSE ? 2 : 0, 0);
        if (p == HOME) { background(Plate.TRAY); named = false; }
        else if (p == MAP) map(st.at, false);
        else if (p == TEAM) { background(Levels.GREY); if (!st.friend(picked)) picked = 0; for (int i = 0; i < Who.COUNT; i++) if (st.friend(i) && st.learns(i)) { picked = i; break; } }
        else if (p == FREE) { background(Free.look(place)); tidyFree(); }
        else if (p == CHOOSE) background(Levels.MINT);
        else if (p == LESSONS) background(Levels.BLUE); else if (p == SETTINGS || p == CREDITS) background(Levels.GREEN);
    }
    private void background(Plate p) { plate = p; float px = w / Field.W; back(new Field(h / px)); }
    private void back(Field f) { scene = f; v.close(); v.open(plate, f.h, w / Field.W, 0, 0); v.clear(); }
    private void tell(Tale t, int then) { tale = t; afterTale = then; if (t.empty()) { then(); return; } page = TALE; this.t = 0; background(t.dark() ? Levels.NIGHT : Levels.LONG); snd.place(3, 0); }
    private void then() { if (afterTale == BATTLE) battle(Levels.get(st), STORY); else if (afterTale == -1) { keep.ends++; ended = true; open(HOME); } else { open(afterTale); if (afterTale == MAP && moved) map(st.at, true); moved = false; } }
    private boolean moved, ended;

    public void frame(float dt) {
        d.gl.clear(0.10f, 0.09f, 0.10f, 1); t += dt;
        if (page == BATTLE) { b.frame(dt); if (b.paused) pause(); else if (b.result != Battle.PLAY && b.ended > 1.5f) result(); return; }
        if (page == MAP) steps(dt);
        v.light = 1; v.draw(scene, page == MAP ? lag / Field.DT : 0, dt); ui.begin();
        if (page == HOME) home(dt); else if (page == MAP) way(); else if (page == TEAM) team(); else if (page == FREE) free(); else if (page == LESSONS) lessons(); else if (page == SETTINGS) settings(); else if (page == CREDITS) credits(); else if (page == CHOOSE) choose();
        else if (page == TALE) { boolean k = plate.dark; tale.draw(ui, dt); if (tale.dark() != k) { plate = tale.dark() ? Levels.NIGHT : Levels.LONG; back(scene); } if (t > 1) small("skip", "Skip", ui.w - 44, ui.top + 26, 32, Ui.CREAM); }
    }
    private void word(String id, String s, float x, float y, float hw, float hh, boolean main) { ui.wordButton(id, s, x, y, hw, hh, main ? Ui.YELLOW : Ui.CREAM, Ui.COBALT, Ui.INK); }
    private void small(String id, String s, float x, float y, float hw, int base) { float in = ui.button(id, x, y, hw, 16, base, Ui.COBALT, 1); ui.text(s, x, y + in - 9.5f, 15, Ui.INK, 1); }
    private void head(String s) { small("back", "Back", 44, ui.top + 28, 32, Ui.CREAM); ui.text(s, ui.w / 2, ui.top + 15, 24, plate.dark ? Ui.CREAM : Ui.INK, 1); }
    private void card(float cx, float cy, float hw, float hh, int rim) { ui.shadow(cx, cy, hw, hh, 14, 1); ui.plate(cx, cy, hw, hh, 12, 3.4f, Ui.CREAM, rim, 1); }

    private void home(float dt) {
        float c = ui.w / 2, y0 = ui.top + ui.h * 0.075f;
        if (!named) { named = true; title.begin(); title.size = 1; title.words(ui, "No Nail", c, y0, 92, 3.7f, 0); title.words(ui, "Left Behind", c, y0 + 82, 66, 3.5f, 0); title.tuft(c, y0 + 236, 66, 90, 0); }
        float ny = y0 + 236 + 4 * (float) Math.sin(t * 1.3f), sway = 0.5f + 0.08f * (float) Math.sin(t * 1.7f); title.step(dt); title.draw(ui, false, 1);
        // Friends who are safe stand around.
        if (st.friends() > 1) { int k = 0, n = st.friends() - 1; for (int i = 1; i < Who.COUNT; i++) if (st.friend(i)) { float a = (k++ + 0.5f) / n * 3.14159f; ui.thing(i, c - 122 * (float) Math.cos(a), y0 + 252 + 44 * (float) Math.sin(a), 21, 0.12f * (float) Math.sin(t * 1.4f + i * 2), 0, 1.3f, 1); } }
        ui.thing(0, c, ny, 52, sway, 0, 1.35f, 1);
        boolean more = Integer.bitCount(keep.met) > 3; float y = ui.h - ui.bottom - (more ? 214 : 152); boolean going = keep.story != null && st.at > 0 && st.at < Levels.COUNT;
        word("play", going ? "Go on" : ended || keep.ends > 0 ? "A new story" : "Play", c, y, 104, 29, true);
        if (more) { word("free", "Free battle", c, y + 62, 104, 22, false); y += 52; } word("lessons", "Penny's lessons", c, y + 62, 104, 22, false); word("settings", "Settings", c, y + 114, 104, 22, false);
    }

    // ---- The way through the story

    private static final int[] FIRST = {0, 9, 17, 24}; private static final String[] PART = {"The kitchen top", "The floor and the stove", "Under the roof"}; private static final Plate[] LOOK = {Plate.TRAY, Levels.GREY, Levels.NIGHT};
    private float lag, moveIn; private int from; private final Pole[] stop = new Pole[10]; private int part;
    private float[] at(int i) { int k = i - FIRST[part], n = FIRST[part + 1] - FIRST[part]; float top = 3.2f + ui.top / 36, low = scene.h - (222 + ui.bottom) / 36f - 1.0f, q = k / (n - 1f); return new float[]{ZIG[k % 4], low + (top - low) * q}; }
    private static final float[] ZIG = {2.1f, 5.1f, 7.8f, 5.3f};
    /** Lays out a part of the way. walk: the last battle has just been won, so one more place turns over while we watch. */
    private void map(int at, boolean walk) {
        part = at < FIRST[1] ? 0 : at < FIRST[2] ? 1 : 2; background(LOOK[part]); from = walk && at > FIRST[part] ? at - 1 : at; moveIn = walk ? 1.0f : -1; lag = 0; java.util.Arrays.fill(stop, null);
        for (int i = FIRST[part]; i < FIRST[part + 1]; i++) { float[] q = at(i); boolean done = i < from; Pole p = scene.pole(done ? Pole.TIN : Pole.NEST, 0, done ? 0 : 1, q[0], q[1]); p.fixed = true; p.steady = done; p.reachMore = 2.5f; p.wave = 999; p.pace = 5; scene.around(p, done ? 12 : 9); stop[i - FIRST[part]] = p; }
        float[] q = here(from); int k = 0, n = st.coming(); for (int i = 0; i < Who.COUNT; i++) if (st.comes(i)) { float a = 0.6f + k++ * 6.2832f / n; Pole p = scene.captain(i, 0, Math.max(1, Math.min(9, q[0] + 1.05f * (float) Math.cos(a))), q[1] + 1.05f * (float) Math.sin(a), 14); p.steady = true; }
        for (int i = 0; i < 40; i++) scene.step(); scene.news.clear();
    }
    private float[] here(int i) { if (i <= FIRST[part]) { float[] q = at(FIRST[part]); return new float[]{q[0] + 2.7f, q[1] + 0.3f}; } return at(i - 1); }
    private void steps(float dt) {
        lag += Math.min(dt, 0.1f); while (lag >= Field.DT) { lag -= Field.DT; scene.news.clear(); scene.step(); }
        if (moveIn > 0) { moveIn -= dt; if (moveIn <= 0 && from != st.at) { Pole p = stop[from - FIRST[part]]; Pole n = scene.pole(Pole.TIN, 0, 0, p.x, p.y); n.fixed = n.steady = true; n.reachMore = 2.5f; p.gone = true; scene.around(n, 14); stop[from - FIRST[part]] = n; v.burst(p.x, p.y, 50, 5, 2); snd.play(Sfx.WON, 0.9f, 1, 0); from = st.at; int k = 0, m = st.coming(); for (int i = 0; i < Who.COUNT; i++) { Pole c = scene.captain(i); if (c == null) continue; float a = 0.6f + k++ * 6.2832f / Math.max(1, m); c.go(Math.max(1, Math.min(9, p.x + 1.05f * (float) Math.cos(a))), p.y + 1.05f * (float) Math.sin(a)); } } }
    }
    private void way() {
        int n = Math.min(st.at, Levels.COUNT - 1); boolean dark = plate.dark;
        for (int i = FIRST[part]; i < FIRST[part + 1]; i++) { Pole p = stop[i - FIRST[part]]; if (p == null) continue; float x = v.sx(p.x) / ui.s, y = v.sy(p.y) / ui.s; if (i == n) { float z = 27 + 3 * (float) Math.sin(t * 4); d.splinters(); for (int k = 0; k < 20; k++) { float a = k * 0.314159f + t * 0.5f; d.splinter((x + z * (float) Math.cos(a)) * ui.s, (y + z * (float) Math.sin(a)) * ui.s, -(float) Math.sin(a), (float) Math.cos(a), 3.4f * ui.s, 1.5f * ui.s, Draw.rgba(0xF7C52E, 1), Draw.four(0, 0.6f, 0.4f, 0)); } d.flush(); }
            float side = p.x > 5 ? -1 : 1; ui.sign(x + side * 24, y + 14, 10, 9, 5, 1.4f, i < st.at ? Ui.YELLOW : Ui.CREAM, Ui.COBALT, 0, 1); ui.text("" + (i + 1), x + side * 24, y + 14 - 8, 13, Ui.INK, 1); }
        small("home", "Home", 44, ui.top + 28, 32, Ui.CREAM); ui.plate(ui.w / 2 + 38, ui.top + 30, 118, 24, 8, 3, Ui.CREAM, Ui.COBALT, 1); ui.text(PART[part], ui.w / 2 + 38, ui.top + 9, 19, Ui.INK, 1); ui.text("Part " + (part + 1) + " of 3", ui.w / 2 + 38, ui.top + 31, 14, 0x5A5F6E, 1);
        float c = ui.w / 2, y = ui.h - ui.bottom - 112; card(c, y, 168, 100, Ui.COBALT);
        boolean fork = n == Levels.CALL1 && st.first == 0 || n == Levels.FORK && st.second == 0;
        ui.text(fork ? "Two ways. One comes first." : (n + 1) + ". " + Levels.name(st, n), c, y - 90, 22, Ui.INK, 1);
        int learn = 0; for (int i = 0; i < Who.COUNT; i++) if (st.friend(i) && st.learns(i)) learn++;
        // Who comes along.
        int k = 0, m = st.coming(); for (int i = 0; i < Who.COUNT; i++) if (st.comes(i)) ui.thing(i, c - 86 + (k++ - (m - 1) / 2f) * 34, y - 40, 16, 0.2f, 0, 1.35f, 1);
        float in = ui.button("team", c + 92, y - 40, 62, 17, learn > 0 && t % 1.2 < 0.8 ? Ui.YELLOW : Ui.CREAM, Ui.COBALT, 1); ui.text(learn > 0 ? learn + " can learn" : "Captains", c + 92, y - 50 + in, 16, Ui.INK, 1);
        int tip = Lessons.before(n); boolean offer = keep.coach && tip >= 0 && (keep.learnt >> tip & 1) == 0;
        if (offer) { ui.shadow(c, y + 7, 154, 19, 9, 0.6f); float q = ui.button("tip" + tip, c, y + 7, 154, 19, 0xF4DDC2, 0xB8622E, 1); ui.thing(14, c - 134, y + 7 + q, 13, 0.1f, 0, 1.2f, 1); String s = "Penny shows: " + Lessons.NAME[tip]; float z = 15; while (ui.wide(s, z) > 256) z -= 0.4f; ui.text(s, c + 12, y + 7 + q - z * 0.62f, z, Ui.INK, 1); }
        else { String s = remark(n); ui.lines(s, c, y - 7, 300, 16, 0x4A4F5C, 1, 1); }
        word("go", fork ? "Choose" : "Go", c, y + 60, 150, 27, true);
    }
    /** One line on what the story means for the battle ahead. */
    private String remark(int n) {
        int red = 0, who = -1; for (int i = 1; i < Who.COUNT; i++) if (st.is[i] == Story.RED) { red++; who = i; }
        if (n == Levels.TRAY) return "Nail is alone."; if (n == Levels.SINK) return "Key and Needle are surrounded."; if (n == Levels.BRIDGE) return "The water is rising. Everyone has to get across.";
        if (n == Levels.CALL2) { int l = st.first == 1 ? Who.BELL : Who.SPRING; return Who.NAME[l] + " has been waiting. Too long?"; }
        if (n == Levels.GATE) return st.friend(Who.KEY) ? "Lock knows Key. That may help." : "Lock keeps it shut. And Key isn't with us."; if (n == Levels.STOVE && st.is[Who.SCISSORS] == Story.RED) return "Scissors is somewhere around. Cross with us."; if (n == Levels.STOVE && st.pins) return "The pins come in handy now.";
        if (n == Levels.CAMP && red > 1) { for (int i : new int[]{Who.SPRING, Who.BELL, Who.LOCK, Who.SCISSORS}) if (st.is[i] == Story.RED) who = i; return Who.NAME[who] + " was seen up here. Rusty."; } if (n == Levels.SHELF) return st.caps > 0 ? "Everyone who was saved comes along. " + st.caps + " bottle caps too." : "Everyone who was saved comes along.";
        if (st.at > Levels.BRIDGE && st.coming() < Story.MOST) return "Fewer of us, so less rust comes. It smells a small meal.";
        if (st.coming() < st.friends()) return "Four can come along. Pick who suits it."; return st.broke > 0 ? "They look at Nail differently now." : red > 0 && who != st.left ? Who.NAME[who] + " is out there somewhere, rusty." : "Rust comes thicker here.";
    }
    private void choose() {
        head("Who first?"); boolean one = st.at == Levels.CALL1; float c = ui.w / 2, hh = Math.min(118, (ui.h - 210) / 4), y1 = ui.top + 76 + hh, y2 = y1 + hh * 2 + 16;
        pick("way1", c, y1, hh, one ? Who.SPRING : Who.SCISSORS, one ? "The sewing box" : "The toolbox", one ? "Spring is shut in by rust. She can jump." : "Scissors is tied up. They cut chains.", "A new captain");
        pick("way2", c, y2, hh, one ? Who.BELL : 9, one ? "The front door" : "The pin tins", one ? "Bell is holding on alone. She drives rust back." : "Three full tins. More filings for everyone, from now on.", one ? "A new captain" : "More filings");
        ui.lines("Whoever waits will rust.", c, y2 + hh + 12, 300, 18, Ui.INK, 1, 1);
    }
    private void pick(String id, float x, float y, float hh, int thing, String name, String more, String gets) { float in = ui.button(id, x, y, 158, hh, Ui.CREAM, Ui.COBALT, 1); ui.thing(thing, x - 104, y + in, 42, 0.2f, 0, 1.3f, 1); ui.text(name, x + 48, y + in - hh + 14, 22, Ui.INK, 1); ui.lines(more, x + 48, y + in - hh + 48, 180, 17, 0x4A4F5C, 1, 1); ui.sign(x + 48, y + in + hh - 24, 82, 13, 7, 1.4f, Ui.YELLOW, Ui.COBALT, 0, 1); ui.text(gets, x + 48, y + in + hh - 33.5f, 15, Ui.INK, 1); }

    // ---- Captains and what they learn

    private int picked;
    private void team() {
        head("Captains"); float bw = (ui.w - 24) / 4, y = ui.top + 62; boolean four = st.friends() > Story.MOST;
        ui.plate(ui.w / 2, y + 1, 128, 13, 5, 2, Ui.CREAM, Ui.COBALT, 1); ui.text(four ? "Four come along: tap again to swap" : "They all come along", ui.w / 2, y - 8, 15, 0x3C414E, 1); y += 14;
        for (int i = 0; i < Who.COUNT; i++) { float x = 12 + bw * (i % 4 + 0.5f), cy = y + 40 + (i / 4) * 86; int is = st.is[i]; boolean f = is == Story.FRIEND, on = st.comes(i), learn = f && st.learns(i);
            float in = ui.button(f ? "cap" + i : null, x, cy, bw / 2 - 4, 39, i == picked && f ? 0xFFE9A8 : f ? Ui.CREAM : 0xC4C2BA, on ? View.THREAD[i] : 0x9A988F, 1);
            if (is == Story.UNMET) { ui.text("?", x, cy - 24, 34, 0x8C8A82, 1); continue; }
            if (is == Story.BROKEN || is == Story.AWAY) { d.things(); d.thingShadow(i, x * ui.s, (cy - 8) * ui.s, 22 * ui.s, 0.2f, 1, 1, 2, 0.4f); d.flush(); } else ui.thing(i, x, cy - 8 + in, 23, 0.2f, is == Story.RED ? 0.9f : 0, 1.3f, 1);
            ui.text(f ? on ? "comes along" : "stays" : is == Story.RED ? "rusted" : is == Story.AWAY ? "gone away" : "broken", x, cy + 16 + in, 12.5f, f ? on ? Ui.INK : 0x77756D : Ui.RED, 1);
            if (learn && t % 1 < 0.7) ui.sign(x + bw / 2 - 13, cy - 30, 6, 6, 6, 1.2f, Ui.YELLOW, Ui.INK, 0, 1); }
        y += 178; float room = ui.h - ui.bottom - y - 10, hh = Math.min(room / 2, 176); float cy = y + hh; card(ui.w / 2, cy, ui.w / 2 - 12, hh, View.THREAD[picked]);
        float x0 = 28; boolean back = (st.rang >> picked & 1) == 1; ui.text(Who.NAME[picked], x0, cy - hh + 9, 22, Ui.INK, 0); if (back) { float nx = x0 + ui.wide(Who.NAME[picked], 22) + 10; ui.sign(nx + 34, cy - hh + 24, 34, 9, 6, 1.4f, Ui.YELLOW, Ui.INK, 0, 1); ui.text("won back", nx + 34, cy - hh + 15.5f, 13.5f, Ui.INK, 1); } int fought = st.fought[picked], r = Perks.rank(fought);
        ui.text("holds " + (Who.HOLD[picked] + (st.perks.has[picked][0] == 1 ? Who.HOLD[picked] / 4 : 0) + (back ? Who.HOLD[picked] / 5 : 0)) + " filings, " + (Who.SPEED[picked] < 3 ? "slow" : Who.SPEED[picked] > 4 ? "fast" : "steady"), ui.w - 28, cy - hh + 16, 14, 0x5A5F6E, 2);
        ui.text("Tap: " + Who.TRICK[picked] + ". " + WHAT[picked], x0, cy - hh + 38, 14.5f, 0x3C414E, 0);
        float row = (hh * 2 - 66) / 3, bh = Math.min(26, row / 2 - 4);
        for (int k = 0; k < 3; k++) { float ry = cy - hh + 62 + row * (k + 0.5f); if (k >= r) { int left = Perks.AFTER[k] - fought; ui.sign(ui.w / 2, ry, ui.w / 2 - 26, bh, 9, 1.4f, 0xE2DDCF, 0xB9B4A6, 0, 1); ui.text("Learns more after " + left + (left == 1 ? " more battle" : " more battles"), ui.w / 2, ry - 9.5f, 15, 0x8C887C, 1); continue; }
            for (int j = 1; j <= 2; j++) { float hw = (ui.w - 60) / 4, x = ui.w / 2 + (j == 1 ? -1 : 1) * (hw + 4); boolean has = st.perks.has[picked][k] == j; float in = ui.button("perk" + k + j, x, ry, hw, bh, has ? Ui.YELLOW : st.perks.has[picked][k] == 0 ? Ui.CREAM : 0xE2DDCF, has ? Ui.INK : Ui.COBALT, 1); String a = Perks.name(picked, k, j), q = Perks.more(picked, k, j); float z = 15.5f; while (ui.wide(a, z) > hw * 2 - 12) z -= 0.4f; ui.text(a, x, ry - bh + 5 + in, z, Ui.INK, 1); z = 12.5f; while (ui.wide(q, z) > hw * 2 - 18) z -= 0.3f; ui.text(q, x, ry + bh - z * 1.5f + in - 4, z, 0x4A4F5C, 1); } }
    }
    static final String[] WHAT = {"A corner for a chain.", "Nothing breaks it for a while.", "Rust is dragged close and dizzy.", "A leap that cuts what it crosses.", "Rust flies back, dizzy.", "Lands hard on a crowd.", "Cuts the rust's chains.", "Hardly anything harms them."};

    // ---- Battles outside the story

    private int place, mode, much = 2; private int teamFree = 7;
    private boolean may(int w) { return w == 0 || (keep.met >> w & 1) == 1; }
    private void tidyFree() { teamFree |= 1; for (int i = 1; i < Who.COUNT; i++) if (!may(i)) teamFree &= ~(1 << i); }
    private void free() {
        head("Free battle"); float c = ui.w / 2, y = ui.top + 62;
        int cols = 4; float bw = (ui.w - 40) / cols, hh = Math.min(50, (ui.h - ui.bottom - y - 340) / 4); for (int i = 0; i < Free.PLACES; i++) { float x = 20 + bw * (i % cols + 0.5f), cy = y + hh + (i / cols) * (hh * 2 + 7); Plate p = Free.look(i); float in = ui.button("place" + i, x, cy, bw / 2 - 4, hh, i == place ? Ui.YELLOW : Ui.CREAM, i == place ? Ui.INK : p.rim, 1); String n = Free.PLACE[i]; float z = 14; while (ui.wide(n, z) > bw - 24) z -= 0.3f; ui.text(n, x, cy - hh + 7 + in, z, Ui.INK, 1); boolean best = mode == 0 ? keep.cleaned[i] > 0 : keep.waves[i] > 0; plan(i, x, cy + (hh > 40 ? 7 : 5) - (best ? 5 : 0) + in, Math.min(27, hh - 21) - (best ? 6 : 0)); String s = mode == 0 ? keep.cleaned[i] > 0 ? "clean at " + keep.cleaned[i] : "" : keep.waves[i] > 0 ? keep.waves[i] + (keep.waves[i] == 1 ? " wave" : " waves") : ""; z = 11.5f; while (ui.wide(s, z) > bw - 24) z -= 0.3f; ui.text(s, x, cy + hh - 19 + in, z, 0x3C414E, 1); }
        y += hh * 4 + 14; two("mode", new String[]{"Clean it", "Hold out"}, mode, c, y + 22); y += 58;
        ui.text(mode == 0 ? "How much rust" : "How thick the waves come", c, y - 4, 15, plate.dark ? Ui.CREAM : Ui.INK, 1); y += 38; for (int i = 1; i <= 5; i++) { float in = ui.button("much" + i, c + (i - 3) * 58, y, 24, 19, i == much ? Ui.YELLOW : Ui.CREAM, Ui.COBALT, 1); ui.text("" + i, c + (i - 3) * 58, y - 11 + in, 18, Ui.INK, 1); } y += 36;
        ui.text("Who comes along (up to four)", c, y - 4, 15, plate.dark ? Ui.CREAM : Ui.INK, 1); y += 46; float cw = (ui.w - 36) / 8; for (int i = 0; i < Who.COUNT; i++) { float x = 18 + cw * (i + 0.5f); boolean on = (teamFree >> i & 1) == 1; ui.button(may(i) ? "who" + i : null, x, y, cw / 2 - 2.5f, 27, on ? Ui.YELLOW : may(i) ? Ui.CREAM : 0xB4B2AA, may(i) ? View.THREAD[i] : 0x8C8A82, 1); if (may(i)) ui.thing(i, x, y, 15, 0.2f, 0, 1.3f, 1); else ui.text("?", x, y - 13, 20, 0x77756D, 1); }
        word("fight", "Go", c, ui.h - ui.bottom - 46, 130, 28, true);
    }
    /** A small plan of a place: tins, nests and water. */
    private void plan(int i, float x, float y, float r) { float k = r * 2 / Free.tall(i), hw = 5 * k; ui.sign(x, y, hw + 1, r + 1, 2, 0.8f, Free.look(i).base, Free.look(i).rim, 0, 1); for (float[] q : Free.pools(i)) ui.sign(x + (q[0] - 5) * k, y + q[1] * k - r, q[2] * 1.2f * k, q[3] * 1.2f * k, 3, 0.1f, 0x3C86BE, 0, 0, 1); for (float[] q : Free.nests(i)) ui.sign(x + (q[0] - 5) * k, y + q[1] * k - r, 2.2f, 2.2f, 2, 0.1f, 0xB4501A, 0, 0, 1); for (float[] q : Free.tins(i)) ui.sign(x + (q[0] - 5) * k, y + q[1] * k - r, 2.4f, 2.4f, 2.4f, 0.8f, 0xF7C52E, Ui.INK, 0, 1); }
    private void two(String id, String[] s, int on, float x, float y) { float hw = 150f / s.length; for (int i = 0; i < s.length; i++) { float cx = x + (i - (s.length - 1) / 2f) * (hw * 2 + 6); float in = ui.button(id + i, cx, y, hw, 20, i == on ? Ui.YELLOW : Ui.CREAM, i == on ? Ui.INK : Ui.COBALT, 1); ui.text(s[i], cx, y - 10.5f + in, 17, Ui.INK, 1); } }

    private void lessons() {
        head("Penny's lessons"); float y = ui.top + 72, step = Math.min(72, (ui.h - y - ui.bottom - 20) / Lessons.COUNT); ui.thing(14, ui.w - 34, ui.top + 28, 19, 0.1f * (float) Math.sin(t * 2), 0, 1.2f, 1);
        for (int i = 0; i < Lessons.COUNT; i++) { float cy = y + step * (i + 0.5f); boolean done = (keep.learnt >> i & 1) == 1; float in = ui.button("lesson" + i, ui.w / 2, cy, ui.w / 2 - 18, step / 2 - 5, Ui.CREAM, done ? 0xF0B428 : Ui.COBALT, 1); ui.text(Lessons.NAME[i], 34, cy - 21 + in, 19, Ui.INK, 0); float z = 13.5f; while (ui.wide(Lessons.IDEA[i], z) > ui.w - 100) z -= 0.3f; ui.text(Lessons.IDEA[i], 34, cy + 2 + in, z, 0x4A4F5C, 0); if (done) { ui.sign(ui.w - 40, cy + in, 9, 9, 9, 1.4f, Ui.YELLOW, Ui.INK, 0, 1); } }
    }
    private void settings() {
        head("Settings"); float c = ui.w / 2, y = ui.top + 88, g = Math.min(74, (ui.h - 250) / 5);
        line("Sound", y); two("sound", new String[]{"Off", "On"}, keep.sound ? 1 : 0, c, y + 26); y += g; line("Music", y); two("music", new String[]{"Off", "On"}, keep.music ? 1 : 0, c, y + 26); y += g; line("Penny's tips", y); two("coach", new String[]{"Off", "On"}, keep.coach ? 1 : 0, c, y + 26); y += g;
        line("Rust", y); two("hard", new String[]{"Gentle", "Even", "Rough"}, keep.hard, c, y + 26); y += g + 14;
        if (keep.story != null) word("over", sure ? "Tap again: the story starts over" : "Start the story over", c, y + 26, 150, 21, false); word("credits", "Sounds and thanks", c, y + 78, 150, 21, false);
    }
    private void line(String s, float y) { ui.text(s, ui.w / 2, y - 18, 16, Ui.INK, 1); }
    private void credits() { float t0 = ui.top + 62, t1 = ui.h - ui.bottom - 16; card(ui.w / 2, (t0 + t1) / 2, ui.w / 2 - 16, (t1 - t0) / 2, Ui.COBALT); head("Thanks"); float y = ui.top + 96; for (String l : new String(dev.asset("credits.txt")).split("\n")) { if (l.trim().length() == 0) { y += 8; continue; } y += ui.lines(l.trim(), 32, y, ui.w - 64, 13.5f, Ui.INK, 0, 1) + 2; } }

    // ---- Over a battle

    private void pause() {
        d.shade(0, 0, w, h, 0x14121C, 0.45f); ui.hits.clear(); float c = ui.w / 2, y = ui.h / 2 - 20; card(c, y, 150, 172, Ui.COBALT); ui.text(b.level.name, c, y - 158, 22, Ui.INK, 1);
        word("on", "Go on", c, y - 100, 122, 26, true); word("again", "Start this again", c, y - 44, 122, 20, false); word("leave", sort == LESSON ? "Leave the lesson" : "Leave the battle", c, y + 2, 122, 20, false);
        two2("sound", "Sound", keep.sound, c - 64, y + 56); two2("music", "Music", keep.music, c + 64, y + 56);
        if (sort == STORY) { ui.text("Rust", c, y + 84, 14, 0x5A5F6E, 1); String[] s = {"Gentle", "Even", "Rough"}; for (int i = 0; i < 3; i++) { float x = c + (i - 1) * 84, in = ui.button("hard" + i, x, y + 126, 38, 15, i == keep.hard ? Ui.YELLOW : Ui.CREAM, Ui.COBALT, 1); ui.text(s[i], x, y + 117 + in, 14.5f, Ui.INK, 1); } }
    }
    private void two2(String id, String s, boolean on, float x, float y) { float in = ui.button(id + (on ? 0 : 1), x, y, 58, 17, on ? Ui.YELLOW : 0xD6D1C2, Ui.COBALT, 1); ui.text(s + (on ? " on" : " off"), x, y - 10 + in, 15.5f, Ui.INK, 1); }

    private boolean told; private String advice; private int show;
    /** Which lesson helps against what went wrong, or what could have gone better, and what to say about it. */
    private void judge() {
        told = true; Field f = b.f; show = -1; advice = null; boolean lost = b.result == Battle.LOST; float alone = f.lost == 0 ? 0 : f.alone / (float) f.lost;
        if (sort == LESSON) { Lessons.Lesson l = (Lessons.Lesson) b.level; if (l.passed) keep.learnt |= 1 << l.idea; advice = Lessons.IDEA[l.idea]; save(); return; }
        if (!lost && b.praise != null) advice = b.praise;
        else if (lost && f.rusted > 0 && alone > 0.5f) { advice = "Most were lost beside a captain without a chain. Chained to a friend, you lose half as many."; show = Lessons.CHAIN; }
        else if (f.ground > f.taken && f.ground > 1) { advice = f.ground + " nests were worn down, " + (f.taken == 0 ? "none" : "only " + f.taken) + " won over. A ring is quicker, and leaves you a tin."; show = Lessons.RING; }
        else if (lost && f.won < 15) { advice = "Hardly any rust was won over. Let them crowd in, then close the ring."; show = Lessons.BAIT; }
        else if (lost && f.rusted > 0) { advice = "Captains ran out of filings. Go back to a tin sooner."; show = Lessons.FED; }
        else if (lost) advice = b.hint; else if (f.won > 60 && f.won * 2 > f.killed) advice = "Rings did it: " + f.won + " filings were won over."; else if (f.lost < 25) advice = "Hardly a filing lost. Well held."; else if (f.won > 0) advice = f.won + " won over. Wait till they crowd in, and it will be more."; else if (f.taken == 0) advice = "Worn down by fighting alone. A closed ring wins them over."; else advice = "The rings held. Wait till they crowd in, and more come over.";
        if (!keep.coach) show = -1;
    }
    private void result() {
        boolean won = b.result == Battle.WON; if (!told) { judge(); if (sort == STORY && !won) { st.tries++; if (stored != null) stored.tries = st.tries; } if (sort == STORY && won) finish(); if (sort == OUTSIDE) record(); }
        float in = Math.min(1, (b.ended - 1.5f) * 3); d.shade(0, 0, w, h, 0x14121C, 0.45f * in); if (in < 1) { ui.hits.clear(); return; } ui.hits.clear();
        float c = ui.w / 2, y = ui.h / 2 - 16; boolean lesson = sort == LESSON; boolean pass = lesson && ((Lessons.Lesson) b.level).passed; float hh = lesson ? 104 : (60 + (won ? 0 : 24) + 62 + (won ? change.size() * 42 : 0) + ui.broken(advice, 288, 16).size() * 20 + (show >= 0 && !won ? 48 : 0) + (thin() ? 44 : 0) + 88) / 2f; card(c, y, 160, hh, won ? Ui.COBALT : Ui.RED);
        String head = lesson ? pass ? "Learnt!" : "Another time" : won ? "Clean!" : b.level instanceof Free && ((Free) b.level).mode == Free.HOLD ? "Held out for " + ((Free) b.level).wave + (((Free) b.level).wave == 1 ? " wave" : " waves") : "Rust got it"; float z = 32; while (ui.wide(head, z) > 280) z -= 1; ui.text(head, c, y - hh + 12, z, won ? Ui.INK : Ui.RED, 1);
        if (lesson) { ui.lines(advice, c, y - 40, 276, 18, 0x3C414E, 1, 1); word("done", "On", c + (pass ? 0 : 64), y + 62, pass ? 110 : 58, 24, true); if (!pass) word("again", "Again", c - 64, y + 62, 58, 24, false); return; }
        float at = y - hh + 60; if (!won) { ui.lines(b.why, c, at, 284, 17, Ui.RED, 1, 1); at += 24; }
        String[] n = {"nests ringed", "won over", "worn down", "lost"}; int[] k = {b.f.taken, b.f.won, b.f.killed, b.f.lost}; int[] ink = {0xB07A08, 0xB07A08, 0x4A4F5C, Ui.RED}; for (int i = 0; i < 4; i++) { float x = c + (i - 1.5f) * 74; ui.text("" + k[i], x, at, 27, ink[i], 1); ui.text(n[i], x, at + 32, 13, 0x5A5F6E, 1); } at += 62;
        if (won) for (Object[] g : change) { int w = (Integer) g[0]; String s = (String) g[2]; ui.sign(c, at + 15, 142, 17, 7, 1.6f, 0xFFE9A8, w < Who.COUNT ? View.THREAD[w] : 0x8A6A2A, 0, 1); ui.thing(w, c - 122, at + 15, 13, 0.2f, (Boolean) g[1] ? 0.9f : 0, 1.3f, 1); float q = 16; while (ui.wide(s, q) > 226) q -= 0.4f; ui.text(s, c + 12, at + 15 - q * 0.62f, q, Ui.INK, 1); at += 42; }
        ui.lines(advice, c, at, 288, 16, 0x3C414E, 1, 1); float by = y + hh - 38;
        if (show >= 0 && !won) { float q = ui.button("tip" + show, c, by - 54, 138, 18, 0xF4DDC2, 0xB8622E, 1); ui.thing(14, c - 120, by - 54 + q, 12, 0.1f, 0, 1.2f, 1); ui.text("Let Penny show it", c + 10, by - 64 + q, 16, Ui.INK, 1); }
        if (thin()) { float ty = by - (show >= 0 ? 98 : 52); small2("thin", "Try with less rust", c, ty); }
        if (won) { word("done", "On", c, by, 132, 25, true); } else { word("again", "Again", c - 52, by, 88, 25, true); word("leave", "Leave", c + 98, by, 46, 25, false); }
    }
    /** After three losses in one place the player may ask for less rust there. It is their choice, and it says what it does. */
    private boolean thin() { return sort == STORY && b.result == Battle.LOST && st.tries >= 3 && st.thin < 3; }
    private void small2(String id, String s, float x, float y) { float in = ui.button(id, x, y, 138, 17, Ui.CREAM, Ui.COBALT, 1); ui.text(s, x, y + in - 10, 16, Ui.INK, 1); }
    /** What the battle changed in the story: whose picture, whether rusty, and the words. */
    private final java.util.ArrayList<Object[]> change = new java.util.ArrayList<Object[]>();
    private void note(int thing, boolean red, String s) { change.add(new Object[]{thing, red, s}); }
    /** A battle of the story is won: note what it means. */
    private void finish() {
        was = stored != null ? stored.copy() : st.copy(); b.level.after(b, st); for (int i = 0; i < Who.COUNT; i++) if (was.comes(i) || st.comes(i)) st.fought[i]++;
        change.clear(); for (int i = 1; i < Who.COUNT; i++) if (st.is[i] != was.is[i]) { int s = st.is[i]; note(i, s == Story.RED, Who.NAME[i] + (s == Story.FRIEND ? was.is[i] == Story.RED ? " is back, and holds more now" : " comes with you" : s == Story.RED ? st.at == Levels.BRIDGE ? " stays behind" : " has rusted" : s == Story.BROKEN ? " is broken" : " walks away")); }
            else if ((st.rang >> i & 1) > (was.rang >> i & 1)) note(i, false, Who.NAME[i] + " was won back, and holds more now");
        if (st.caps > was.caps) note(11, false, st.caps + (st.caps == 8 ? " caps! " : " caps: ") + st.caps + " more filings for each of you"); if (st.pins && !was.pins) note(9, false, "The pin tins stand by you from now on");
        for (int i = 0; i < Who.COUNT; i++) if (st.is[i] != Story.UNMET) keep.met |= 1 << i; st.tidy(); st.tries = st.thin = 0; st.at++; if (st.at == Levels.FORK + 1 && st.second == 0) st.second = 1; over = st.copy(); moved = true; save();
    }
    private Story over;
    private void record() { Free f = (Free) b.level; if (f.mode == Free.HOLD) keep.waves[f.place] = Math.max(keep.waves[f.place], f.wave); else if (b.result == Battle.WON) keep.cleaned[f.place] = Math.max(keep.cleaned[f.place], f.much); save(); }

    // ---- Fingers

    public void touch(int what, int id, float x, float y) {
        if (what == DOWN) { String q = ui.at(x, y); if (q != null) { ui.pressed = q; snd.play(Sfx.TAP, 0.7f, 1, 0); dev.tick(0.3f); return; } if (page == BATTLE && !b.paused && (b.result == Battle.PLAY)) b.touch(what, id, x, y); else if (page == HOME) title.push(x / ui.s, y / ui.s, 60, 40); }
        else { if (ui.pressed != null) { if (what == UP) { String q = ui.pressed; ui.pressed = null; if (q.equals(ui.at(x, y))) press(q); } else if (what == CANCEL) ui.pressed = null; return; } if (page == BATTLE && !b.paused) b.touch(what, id, x, y); else if (page == HOME) title.push(x / ui.s, y / ui.s, 46, 12); }
    }
    private static int num(String q, String head) { return Integer.parseInt(q.substring(head.length())); }
    public void press(String q) {
        if (q.startsWith("sound")) { keep.sound = q.endsWith("1"); sounds(); save(); return; } if (q.startsWith("music")) { keep.music = q.endsWith("1"); sounds(); save(); return; }
        if (q.startsWith("coach")) { keep.coach = q.endsWith("1"); save(); return; } if (q.startsWith("hard")) { keep.hard = st.hard = num(q, "hard"); if (page == BATTLE) b.harder(); save(); return; }
        if (q.startsWith("tip")) { lessonBack = sort == OUTSIDE && page == BATTLE ? FREE : MAP; lesson(num(q, "tip")); return; }
        if (page == BATTLE) {
            if (q.equals("thin")) { if (stored != null) stored.thin = Math.min(3, stored.thin + 1); press("again"); return; }
            if (q.equals("pause")) { b.paused = true; b.stopFingers(); } else if (q.equals("on")) b.paused = false;
            else if (q.equals("again")) { if (sort == STORY && stored != null) st = stored.copy(); Level l = sort == STORY ? Levels.get(st) : sort == LESSON ? Lessons.get(((Lessons.Lesson) b.level).idea) : again((Free) b.level); battle(l, sort); }
            else if (q.equals("leave")) { if (sort == STORY && stored != null) st = stored.copy(); open(sort == STORY ? MAP : sort == LESSON ? lessonBack : FREE); }
            else if (q.equals("done")) { if (sort == LESSON) open(lessonBack); else if (sort == OUTSIDE) open(FREE); else if (st.at >= Levels.COUNT) tell(Tale.end(st), -1); else tell(Tale.after(st.at - 1, was, over), MAP); }
            else b.press(q); return;
        }
        if (q.equals("back")) back(); else if (q.equals("home")) open(HOME); else if (q.equals("skip")) then(); else if (q.equals("tale")) { if (!tale.next(snd)) then(); }
        else if (q.equals("play")) { if (keep.story == null || st.at == 0 || st.at >= Levels.COUNT) { st = new Story(); st.hard = keep.hard; stored = st.copy(); ended = false; tell(Tale.start(), BATTLE); } else open(MAP); }
        else if (q.equals("free")) open(FREE); else if (q.equals("lessons")) open(LESSONS); else if (q.equals("settings")) open(SETTINGS); else if (q.equals("credits")) open(CREDITS); else if (q.equals("team")) open(TEAM);
        else if (q.equals("go")) { if (moveIn > 0 || st.at >= Levels.COUNT) return; if (st.at == Levels.CALL1 && st.first == 0 || st.at == Levels.FORK && st.second == 0) open(CHOOSE); else { stored = st.copy(); battle(Levels.get(st), STORY); } }
        else if (q.startsWith("way")) { if (st.at == Levels.CALL1) st.first = num(q, "way"); else st.second = num(q, "way"); save(); stored = st.copy(); battle(Levels.get(st), STORY); }
        else if (q.startsWith("cap")) { int i = num(q, "cap"); if (i == picked) st.swap(i); picked = i; save(); } else if (q.startsWith("perk")) { int k = q.charAt(4) - 48, j = q.charAt(5) - 48; st.perks.has[picked][k] = j; snd.play(Sfx.CLEANED, 0.6f, 1, 0); save(); }
        else if (q.startsWith("place")) { place = num(q, "place"); background(Free.look(place)); } else if (q.startsWith("mode")) mode = num(q, "mode"); else if (q.startsWith("much")) much = num(q, "much"); else if (q.startsWith("who")) { int i = num(q, "who"); if (i != 0) { if ((teamFree >> i & 1) == 1) teamFree &= ~(1 << i); else { if (Integer.bitCount(teamFree) >= Story.MOST) teamFree &= ~Integer.highestOneBit(teamFree); teamFree |= 1 << i; } } }
        else if (q.equals("fight")) battle(new Free(place, mode, much, chosen()), OUTSIDE); else if (q.startsWith("lesson")) { lessonBack = LESSONS; lesson(num(q, "lesson")); }
        else if (q.equals("over")) { if (!sure) { sure = true; return; } keep.story = null; st = new Story(); st.hard = keep.hard; dev.save(keep.write()); open(HOME); }
    }
    /** The story as it stood before the battle: leaving or losing changes nothing. */
    private Story stored;
    private int[] chosen() { int n = Integer.bitCount(teamFree), k = 0; int[] q = new int[n]; for (int i = 0; i < Who.COUNT; i++) if ((teamFree >> i & 1) == 1) q[k++] = i; return q; }
    private Level again(Free f) { return new Free(f.place, f.mode, f.much, chosen()); }
    private void lesson(int i) { if (page == BATTLE && sort == STORY && stored != null) st = stored.copy(); battle(Lessons.get(i), LESSON); }
    public void back() {
        if (page == HOME) dev.exit(); else if (page == BATTLE) { if (b.result != Battle.PLAY) return; b.paused = !b.paused; b.stopFingers(); }
        else if (page == TEAM || page == CHOOSE) open(MAP); else if (page == CREDITS) open(SETTINGS); else if (page == TALE) { if (!tale.next(snd)) then(); } else open(HOME);
    }
    public void away() { if (page == BATTLE && b != null && b.result == Battle.PLAY) { b.paused = true; b.stopFingers(); } if (keep != null) save(); }
    /** Nothing moves that needs the full pace of the screen. */
    public boolean covered() { return page == BATTLE && b != null && b.paused; }
}
