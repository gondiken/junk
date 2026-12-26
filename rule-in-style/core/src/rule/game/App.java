package rule.game;

import java.util.ArrayList;
import rule.audio.Sound;
import rule.gfx.Cloth;
import rule.gfx.Gl;
import rule.gfx.Loom;
import rule.gfx.Look;
import rule.gfx.Motifs;
import rule.sim.Mind;
import rule.sim.Store;
import rule.sim.World;

/** The whole game: the pages around it, and the way from one to the next. Fingers are noted at once and answered in the next picture. */
public final class App {
    public static final int DOWN = 0, MOVE = 1, UP = 2, CANCEL = 3;
    public static final int HOME = 0, JOURNEY = 1, PEOPLE = 2, FREE = 3, LESSONS = 4, CARPETS = 5, TABLE = 6;
    public final Platform p;
    public final Save save;
    private final Sound sound;
    public Gl gl;
    Loom loom;
    Ui ui;
    Motifs m;
    int w, h;
    private float insetTop, insetBottom;
    public int page = HOME;
    public Table table;
    private boolean dirty = true;
    float clock, since;
    private float scroll, scrollV, scrollMax, dragY, dragged;
    private boolean dragging;
    private int chosen = -1, shownCarpet;
    /** A cloth behind the pages. */
    private Cloth back;
    private int backTexture = -1;
    private float curtain = 1;
    private int wanted = -1;
    private Runnable then;

    public App(Platform p, Sound sound) {
        this.p = p;
        this.sound = sound;
        save = new Save(p);
        sound.on = save.sound;
        sound.music = save.music;
    }

    // ---- From the device ------------------------------------------------------------------------------------------------------------------

    private static final int RING = 512;
    private final float[] ringX = new float[RING], ringY = new float[RING], ringT = new float[RING];
    private final int[] ringWhat = new int[RING], ringId = new int[RING];
    private volatile int put, got;
    private volatile boolean backAsked;
    public void touch(int what, int id, float x, float y) {
        synchronized (ringX) {
            // Only movement may be dropped when the game is behind.
            if (put - got > RING - 40 && what == MOVE || put - got >= RING) return;
            int i = put & RING - 1;
            ringWhat[i] = what; ringId[i] = id; ringX[i] = x; ringY[i] = y; ringT[i] = System.nanoTime() / 1000000L % 100000000L / 1000f;
            put++;
        }
    }
    public void back() { backAsked = true; }
    /** Everything is written down as it happens, so there is nothing left to do. */
    public void away() { }
    public void insets(float top, float bottom) { insetTop = top; insetBottom = bottom; again = true; }
    private volatile boolean again;
    public boolean covered() { return curtain > 0.98f; }

    /** A new screen: everything that was on the old one is gone with it. */
    public void created(Gl gl, int w, int h) {
        this.gl = gl;
        this.w = w; this.h = h;
        loom = new Loom(gl);
        int[] s = new int[2];
        byte[] b = p.picture("motifs.png", s);
        m = new Motifs(b, s[0], s[1], new String(p.asset("motifs.txt")));
        ui = new Ui(loom, m, this.p);
        // The old pictures went with the old screen.
        backTexture = -1;
        ui.size(w, h, insetTop, insetBottom);
        if (table != null) table = rebuilt(table);
        resized(w, h);
    }
    private Table rebuilt(Table o) { if (o.lesson != null) { Table t = new Table(this, o.w, o.plan, o.minds, o.number); t.lesson = o.lesson; return t; } Table t = new Table(this, o.w, o.plan, o.minds, o.number); t.idle = o.idle; t.turns = o.turns; return t; }

    public void resized(int w, int h) {
        this.w = w; this.h = h;
        if (loom == null || w == 0) return;
        loom.size(w, h);
        ui.size(w, h, insetTop, insetBottom);
        if (backTexture >= 0) gl.deleteTexture(backTexture);
        back = new Cloth(ui.w, ui.h);
        backTexture = gl.texture(back.w, back.h, null, false);
        weaveBack();
        dirty = true;
        if (table != null) table.dirty = true;
    }

    // ---- Every picture --------------------------------------------------------------------------------------------------------------------------

    public void frame(float dt) {
        if (again) { again = false; resized(w, h); }
        clock += dt;
        since += dt;
        while (got != put) {
            int i = got & RING - 1;
            finger(ringWhat[i], ringId[i], ringX[i], ringY[i], ringT[i]);
            got++;
        }
        if (backAsked) { backAsked = false; leave(); }
        if (then != null) { curtain += dt * 5; if (curtain >= 1) { curtain = 1; Runnable r = then; then = null; r.run(); since = 0; dirty = true; } }
        else if (curtain > 0) curtain = Math.max(0, curtain - dt * 3.5f);
        if (!dragging && Math.abs(scrollV) > 1) { scroll += scrollV * dt; scrollV *= Math.exp(-dt * 4); dirty = true; }
        float s = Math.max(0, Math.min(scrollMax, scroll));
        if (!dragging && s != scroll) { scroll += (s - scroll) * Math.min(1, dt * 14); if (Math.abs(s - scroll) < 0.4f) scroll = s; dirty = true; }
        gl.into(-1, 0, 0);
        gl.clear(0.12f, 0.08f, 0.06f, 1);
        if (page == TABLE && table != null) {
            table.frame(dt);
            if (page == TABLE && table != null) {
                sound.place(table.phase == Table.OVER ? 0 : 1, table.w.turn / (float) table.w.rows);
                loom.floor(1);
                table.draw(loom);
                if (table.cat != null && (int) (table.catFor * 6) != (int) ((table.catFor - dt) * 6)) table.dirty = true;
                if (table.dirty) { table.dirty = false; Panel.draw(table, ui); }
                Panel.notes(table, ui, loom);
                ui.draw(0, 1);
            }
        } else {
            sound.place(0, 0);
            if ((page == HOME) != named) weaveBack();
            loom.cloth(backTexture, back.w, back.h, 0, 0, ui.s, 1.05f, 1, page == HOME ? 0 : 0.3f, false);
            if ((int) (clock / 0.16f) != (int) ((clock - dt) / 0.16f) && page == HOME) dirty = true;
            if (page == CARPETS) hung();
            if (dirty) { dirty = false; draw(); }
            ui.draw(0, 1);
        }
        if (curtain > 0) loom.shade(0, 0, w, h, 0x1C120E, curtain);
    }

    void sound(int s, float pitch) { sound.play(s, 1, pitch, 0); }
    void tick(float s) { p.tick(s); }

    /** Goes somewhere behind a short curtain. */
    private void go(final int where) { fade(new Runnable() { public void run() { open(where); } }); }
    private void fade(Runnable r) { if (then == null) { then = r; } }
    /** For checks: goes there at once. */
    public void open(int where) {
        if (where != TABLE && table != null) { table.close(); table = null; }
        page = where;
        
        scroll = scrollV = 0;
        chosen = -1;
        if (where == JOURNEY) { chosen = save.next(); scroll = 9999; layJourney(); }
        if (where == CARPETS) { shownCarpet = 0; hang(); }
        dirty = true;
    }

    public void begin(int number) {
        Worlds.Plan q = Worlds.ALL[number];
        start(q, number, Worlds.make(q, save.people));
    }
    private void start(Worlds.Plan q, int number, World o) {
        if (table != null) table.close();
        table = new Table(this, o, q, Worlds.minds(q), number);
        page = TABLE;
        store();
    }
    /** A free game from its four choices: size, country, rivals, strength. */
    static Worlds.Plan freePlan(int[] f, long seed) {
        Worlds.Plan q = new Worlds.Plan();
        int n = f[2] + 2;
        q.name = "Free game"; q.w = 9 + f[0] * 2 + (n > 2 ? 1 : 0); q.h = 11 + f[0] * 3; q.country = f[1]; q.seed = seed; q.goal = 16 + f[0] * 6 - (n > 3 ? 1 : 0); q.rows = 22 + f[0] * 4;
        q.skill = new float[]{0.35f, 0.7f, 1, 1}[f[3]]; q.extra = f[3] == 3 ? 2 : 0; q.prize = -1;
        q.rivals = new int[n - 1]; q.minds = new int[q.rivals.length];
        for (int i = 0; i < q.rivals.length; i++) { q.rivals[i] = (int) ((seed / 7 + i * 2 + 1) % 6); q.minds[i] = (int) ((seed / 3 + i * 3) % 7); }
        return q;
    }
    private void lesson(int n) {
        if (table != null) table.close();
        Lesson l = new Lesson(n);
        World o = l.world();
        table = new Table(this, o, Lesson.plan(n), Lesson.minds(n), -2);
        table.lesson = l;
        table.cx = table.rug.land.w / 2f; table.cy = table.rug.land.h / 2f; table.z = Math.min(w / (table.rug.land.w + 8f), 5.4f * ui.s / 4.5f);
        page = TABLE;
    }

    void store() {
        if (table == null || table.lesson != null) return;
        if (table.w.winner >= 0) { save.game = null; }
        else { save.number = table.number; save.game = head(table) + "|" + table.write(); }
        save.write();
    }
    private String head(Table t) { int[] f = save.free; return t.number >= 0 ? "-" : t.plan.seed + " " + f[0] + " " + f[1] + " " + f[2] + " " + f[3]; }
    /** Picks the unfinished game up again. */
    private boolean resume() {
        try {
            String[] q = save.game.split("\\|");
            Worlds.Plan plan;
            if (save.number >= 0) plan = Worlds.ALL[save.number];
            else { String[] f = q[0].split(" "); plan = freePlan(new int[]{Integer.parseInt(f[1]), Integer.parseInt(f[2]), Integer.parseInt(f[3]), Integer.parseInt(f[4])}, Long.parseLong(f[0])); }
            World o = Store.read(q[2]);
            String[] n = q[1].split(" ");
            Table t = new Table(this, o, plan, Worlds.minds(plan), save.number);
            t.idle = Integer.parseInt(n[0]); t.turns = Integer.parseInt(n[1]);
            table = t;
            page = TABLE;
            return true;
        } catch (RuntimeException e) {
            save.game = null;
            save.write();
            return false;
        }
    }

    /** A carpet is finished. */
    void over(Table t) {
        boolean won = t.w.winner == 0;
        sound(won ? Sfx.WIN : Sfx.LOSS, 1);
        prize = -1;
        freed = !won && t.number >= 0 && t.number + 1 < Worlds.ALL.length && save.won[t.number] == -2;
        if (!won && t.number >= 0 && save.won[t.number] <= 0 && save.won[t.number] > -3) save.won[t.number]--;
        if (won && t.number >= 0) {
            boolean first = save.won[t.number] <= 0;
            if (first || t.w.turn < save.won[t.number]) save.won[t.number] = t.w.turn;
            int z = Worlds.ALL[t.number].prize;
            if (first && z >= 0) { prize = z; if (z < 6) save.peoples |= 1 << z; else { save.borders |= 1 << z - 9; save.border = z - 9; } }
        }
        if (won) { save.carpets.add(0, t.number + "|" + t.plan.country + "|" + t.rug.dye + "|" + Store.write(t.w)); while (save.carpets.size() > 12) save.carpets.remove(12); }
        save.game = null;
        save.write();
    }
    int prize = -1;
    /** The third loss has just opened the next world. */
    boolean freed;

    // ---- Fingers on the pages -----------------------------------------------------------------------------------------------------------------------

    private void finger(int what, int id, float x, float y, float t) {
        if (then != null) return;
        if (page == TABLE) { if (table != null) table.touch(what == CANCEL ? CANCEL : what, id, x, y, t); return; }
        if (id != 0 && what != CANCEL) return;
        if (what == DOWN) { ui.pressed = ui.at(x, y); dragging = true; dragY = y; dragged = 0; scrollV = 0; lastT = t; dirty = true; if (ui.pressed != null) sound(Sfx.TAP, 1); }
        else if (what == MOVE && dragging) {
            float d = (dragY - y) / ui.s;
            dragged += Math.abs(d);
            if (dragged > 3 && scrollMax > 0) { scroll += d; float dt = Math.max(0.004f, t - lastT); scrollV = scrollV * 0.5f + d / dt * 0.5f; ui.pressed = null; dirty = true; }
            dragY = y; lastT = t;
        } else if (what == UP || what == CANCEL) {
            dragging = false;
            if (t - lastT > 0.08f) scrollV = 0;
            String b = ui.pressed;
            ui.pressed = null;
            dirty = true;
            if (what == UP && b != null && b.equals(ui.at(x, y))) press(b);
        }
    }
    private float lastT;
    /** The world to go on with after a lesson, or -1. */
    int pending = -1;

    /** The device's back button. */
    private void leave() {
        if (page == TABLE && table != null) {
            if (table.page != Table.NONE && table.page != Table.GIFT) { table.press("close"); return; }
            if (table.lesson != null) { press("quit"); return; }
            if (table.soldier >= 0 || table.tile >= 0) { table.drop(); return; }
            go(HOME);
        } else if (page == HOME) p.exit(); else go(HOME);
    }

    public void press(String b) {
        if (b.equals("play")) { fade(new Runnable() { public void run() { if (save.game == null || !resume()) begin(save.next()); } }); return; }
        if (b.equals("journey")) { go(table != null && table.number == -1 ? FREE : JOURNEY); return; }
        if (b.equals("home")) { go(HOME); return; }
        if (b.equals("free")) { go(FREE); return; }
        if (b.equals("lessons")) { go(LESSONS); return; }
        if (b.equals("carpets")) { go(CARPETS); return; }
        if (b.equals("people")) { go(PEOPLE); return; }
        if (b.equals("sound")) { save.sound = !save.sound; sound.on = save.sound; save.write(); }
        else if (b.equals("music")) { save.music = !save.music; sound.music = save.music; save.write(); }
        else if (b.equals("coach")) { save.coach = !save.coach; save.write(); }
        else if (b.startsWith("world")) { chosen = Integer.parseInt(b.substring(5)); }
        else if (b.equals("go")) { final int n = chosen; fade(new Runnable() { public void run() { begin(n); } }); return; }
        else if (b.equals("next")) { go(JOURNEY); return; }
        else if (b.equals("restart")) {
            if (table.lesson != null) { press("lesson"); return; }
            final Table t = table;
            fade(new Runnable() { public void run() { if (t.number >= 0) begin(t.number); else start(t.plan, -1, Worlds.make(t.plan, save.people)); } });
            return;
        }
        else if (b.equals("lesson") || b.equals("nextlesson")) { if (b.equals("nextlesson") && pending >= 0) { final int k = pending; pending = -1; if (save.game != null && save.number == k) fade(new Runnable() { public void run() { if (!resume()) begin(k); } }); else fade(new Runnable() { public void run() { begin(k); } }); return; } final int n = table.lesson.number + (b.equals("lesson") ? 0 : 1); if (n >= Lesson.NAME.length) go(LESSONS); else fade(new Runnable() { public void run() { lesson(n); } }); return; }
        else if (b.equals("quit")) { go(pending >= 0 ? JOURNEY : LESSONS); pending = -1; return; }
        else if (b.startsWith("teach") || b.startsWith("first")) { final int n = Integer.parseInt(b.substring(5)); pending = b.startsWith("first") ? table != null ? table.number : chosen : -1; fade(new Runnable() { public void run() { lesson(n); } }); return; }
        else if (b.startsWith("folk")) { save.people = Integer.parseInt(b.substring(4)); save.write(); }
        else if (b.startsWith("dye")) { save.border = Integer.parseInt(b.substring(3)); save.write(); }
        else if (b.startsWith("set")) { int k = b.charAt(3) - '0', v = b.charAt(4) - '0'; save.free[k] = v; save.write(); }
        else if (b.equals("freego")) { final Worlds.Plan q = freePlan(save.free, System.nanoTime() / 1000 % 1000000); fade(new Runnable() { public void run() { start(q, -1, Worlds.make(q, save.people)); } }); return; }
        else if (b.equals("older") || b.equals("newer")) { shownCarpet += b.equals("older") ? 1 : -1; hang(); }
        else if (b.equals("clear")) return;
        dirty = true;
        if (table != null) table.dirty = true;
    }

    // ---- Pages ----------------------------------------------------------------------------------------------------------------------------------------------

    /** The carpet behind the pages: a border, a field of flowers, and the name of the game tied into it. */
    private void weaveBack() {
        Cloth c = back;
        named = page == HOME;
        c.clear();
        int[] d = Worlds.DYE[0];
        int red = Cloth.wool(0x9A2E2A), deep = Cloth.wool(0x7C2224), dark = Cloth.wool(Look.WALNUT), blue = Cloth.wool(0x24406A), gold = Cloth.wool(d[1]), ivory = Cloth.wool(d[2]);
        c.rect(0, 0, c.w, c.h, blue);
        for (int y = 0; y < c.h; y++) for (int x = 0; x < c.w; x++) {
            int e = Math.min(Math.min(x, c.w - 1 - x), Math.min(y, c.h - 1 - y)), along = Math.min(x, c.w - 1 - x) < Math.min(y, c.h - 1 - y) ? y : x, k;
            if (e < 2) k = dark;
            else if (e < 5) k = along / 3 % 2 == 0 ? gold : red;
            else if (e == 5 || e == 20) k = dark;
            else if (e < 20) { int a = Math.abs(along % 16 - 8), b = Math.abs(e - 13); k = a + b < 6 ? a + b < 2 ? gold : a + b == 5 ? ivory : blue : a == 8 && b < 3 ? ivory : red; }
            else if (e < 23) k = along / 3 % 2 == 0 ? ivory : blue;
            else if (e == 23) k = dark;
            else {
                // Small flowers on a deep field.
                int row = (y - 24) / 14, fx = (x + (row & 1) * 9) % 18 - 9, fy = (y - 24) % 14 - 7, a = Math.abs(fx), b = Math.abs(fy);
                k = a + b < 1 ? gold : a + b < 3 && a * b == 0 ? Cloth.wool(0xC25A48) : a + b == 4 && a == b ? Cloth.wool(0x5F7440) : deep;
            }
            c.px(x, y, k);
        }
        if (!named) { gl.renew(backTexture, c.w, 0, c.h, c.a); return; }
        m.plain();
        int[] a = m.size("title1"), b = m.size("title2");
        int ty = ui.top + 34, mid = c.w / 2;
        // A clear field behind the name, with stepped ends.
        for (int j = 0; j < 128; j++) { int cut = Math.max(0, 12 - Math.min(j, 127 - j)) / 3 * 3; c.rect(mid - 92 + cut, ty - 8 + j, 184 - 2 * cut, 1, j < 3 || j > 124 ? gold : Cloth.wool(0x20365C)); }
        m.draw(c, "title1", mid - a[2] / 2, ty, null);
        m.draw(c, "title2", mid - b[2] / 2, ty + a[3] + 3, null);
        // A little world below it.
        int y0 = ty + 128;
        String[] row = {"town3", "walker0", "sheep", "elephant0", "mill"};
        int band = 44;
        c.rect(24, y0, c.w - 48, band, Cloth.wool(0x9DA36E)); c.rect(24, y0, c.w - 48, 2, gold); c.rect(24, y0 + band - 2, c.w - 48, 2, gold); c.rect(24, y0 + 2, c.w - 48, 1, dark); c.rect(24, y0 + band - 3, c.w - 48, 1, dark);
        for (int i = 0; i < 5; i++) m.draw(c, row[i], mid - 95 + i * 38, y0 + 4, Look.TEAM[i == 3 ? 3 : save.people]);
        gl.renew(backTexture, c.w, 0, c.h, c.a);
        under = y0 + band;
    }
    private int under;
    private boolean named;
    /** Pages stand a little lower on tall screens. */
    private int first(int need) { return ui.top + 38 + Math.max(0, (ui.h - ui.bottom - ui.top - 46 - need) / 3); }

    private void title(String t, String back) {
        ui.label(ui.x0 + 30, ui.top + 4, 204, 26, 0xA8342C);
        ui.text(t, ui.x0 + 132, ui.top + 8, 15, Look.INK, 1);
        ui.iconButton("home", "back", ui.x0 + 5, ui.top + 5, 21, 24, 4, true);
    }

    private void draw() {
        ui.begin();
        scrollMax = 0;
        int x = ui.x0, mid = ui.w / 2;
        switch (page) {
            case HOME: {
                int y = under + 12, left = ui.h - ui.bottom - 26 - y, bh = Math.min(38, (left - 24) / 4);
                boolean on = save.game != null;
                int n = save.next();
                ui.button("play", mid - 78, y, 156, bh + 14, 0, true);
                boolean dn = "play".equals(ui.pressed);
                ui.patch(mid, y + (bh + 14) / 2 - 17 + (dn ? 1 : 0), 140, 38, 0);
                ui.text(on ? "Continue" : save.count() == 0 ? "Play" : "Play on", mid, y + (bh + 14) / 2f - 16 + (dn ? 1 : 0), 19, Look.INK, 1);
                String s = on ? (save.number >= 0 ? Worlds.ALL[save.number].name : "Free game") : "World " + (n + 1) + ": " + Worlds.ALL[n].name;
                ui.text(s, mid, y + (bh + 14) / 2f + 7 + (dn ? 1 : 0), 11, Look.INK, 1);
                y += bh + 22;
                ui.wordButton("journey", "Journey  " + save.count() + " of " + Worlds.ALL.length, mid - 78, y, 156, bh - 6, 2, true);
                y += bh + 1;
                ui.wordButton("free", "Free game", mid - 78, y, 74, bh - 6, 4, true);
                ui.wordButton("lessons", "Lessons", mid + 4, y, 74, bh - 6, 4, true);
                y += bh + 1;
                ui.wordButton("people", "Your people", mid - 78, y, 74, bh - 6, 4, true);
                ui.wordButton("carpets", "Carpets", mid + 4, y, 74, bh - 6, 4, true);
                y += bh + 2;
                if (y + 60 < ui.h - ui.bottom - 24) { ui.m.draw(ui.c, clock % 4.3f < 0.17f ? "catblink" : "cat", mid - 16, ui.h - ui.bottom - 24 - 33, null); }
                // Beside the last row of buttons where a screen is short.
                boolean low = y > ui.h - ui.bottom - 54;
                int sy = low ? y - bh - 2 : ui.h - ui.bottom - 52, sx = low ? 1 : 32, mx = low ? 215 : 184;
                ui.iconButton("sound", "horn", x + sx, sy, 24, 24, save.sound ? 3 : 4, true);
                ui.iconButton("music", "note", x + mx, sy, 24, 24, save.music ? 3 : 4, true);
                if (!save.sound) cross(x + sx + 12, sy + 12);
                if (!save.music) cross(x + mx + 12, sy + 12);
                break;
            }
            case JOURNEY: journey(); break;
            case PEOPLE: {
                title("Your people", "home");
                int y = first(312);
                ui.label(x + 4, y, 232, 178, 0x7A6250);
                for (int i = 0; i < 6; i++) {
                    boolean has = (save.peoples >> i & 1) != 0;
                    int bx = x + 12 + i % 3 * 74, by = y + 8 + i / 3 * 82;
                    ui.button("folk" + i, bx, by, 68, 74, i == save.people ? 0 : 4, has);
                    if (!has) { ui.m.wash = 0xB6A58A; ui.m.washed = 0.6f; }
                    ui.icon(Say.HEAD[i] + "0", bx + 20, by + 20, null);
                    ui.m.draw(ui.c, "walker0", bx + 32, by + 3, Look.TEAM[i]);
                    ui.m.plain();
                    ui.patch(bx + 34, by + 40, 60, 28, i == save.people ? 0 : 4);
                    ui.text(Say.PEOPLE[i], bx + 34, by + 40, 12, Look.INK, 1, has ? 1 : 0.8f);
                    ui.text(has ? "know " + Say.LEARN[World.KNOWS[i]] : "win world " + (winWhere(i) + 1), bx + 34, by + 55, 9, 0x5C4434, 1);
                }
                y += 184;
                int rows = 4, step = 24;
                ui.label(x + 4, y, 232, 30 + rows * step, 0x7A6250);
                ui.text("Border of your carpets", x + 14, y + 6, 12.5f, Look.INK, 0);
                for (int i = 0; i < 16; i++) {
                    boolean has = (save.borders >> i & 1) != 0;
                    int bx = x + 12 + i % 4 * 55, by = y + 24 + i / 4 * step;
                    ui.button("dye" + i, bx, by, 50, step - 4, i == save.border ? 0 : 4, has);
                    int[] q = Worlds.DYE[i];
                    if (has) for (int k = 0; k < 40; k++) { ui.c.rect(bx + 5 + k, by + 4, 1, 12, Cloth.wool(q[0])); ui.c.rect(bx + 5 + k, by + 4, 1, 2, Cloth.wool(k / 3 % 2 == 0 ? q[1] : q[0])); ui.c.rect(bx + 5 + k, by + 14, 1, 2, Cloth.wool(k / 3 % 2 == 0 ? q[2] : q[3])); int a = Math.abs(k % 10 - 5); ui.c.rect(bx + 5 + k, by + 7 + a, 1, Math.max(0, 6 - 2 * a), Cloth.wool(a < 2 ? q[1] : q[2])); }
                    else ui.text(i == 0 ? "" : "world " + (winWhere(i + 9) + 1), bx + 25, by + 5, 8.5f, 0x5C4434, 1);
                }
                break;
            }
            case FREE: {
                title("Free game", "home");
                String[] heads = {"Carpet", "Country", "Rivals", "Strength"};
                String[][] v = {{"Small", "Middle", "Large"}, {"Meadow", "Woods", "Hills", "Lakes", "Isles", "Dry"}, {"One", "Two", "Three"}, {"Gentle", "Fair", "Strong", "Masters"}};
                int y = first(314);
                for (int k = 0; k < 4; k++) {
                    int per = v[k].length > 4 ? 3 : v[k].length, rows = (v[k].length + per - 1) / per, ph = 24 + rows * 27;
                    ui.label(x + 4, y, 232, ph, 0x7A6250);
                    ui.text(heads[k], x + 14, y + 6, 12.5f, Look.INK, 0);
                    int bw = 216 / per - 5;
                    for (int i = 0; i < v[k].length; i++) ui.wordButton("set" + k + i, v[k][i], x + 13 + i % per * (bw + 5), y + 21 + i / per * 27, bw, 22, save.free[k] == i ? 0 : 4, true);
                    y += ph + 5;
                }
                Worlds.Plan q = freePlan(save.free, 1);
                ui.label(x + 4, y, 232, 24, 0xDEA43A);
                ui.text("Race to " + q.goal + " stars, at most " + q.rows + " turns", mid, y + 6, 11.5f, Look.INK, 1);
                ui.wordButton("freego", "Begin", mid - 60, y + 32, 120, 36, 0, true);
                break;
            }
            case LESSONS: {
                title("Lessons with the cat", "home");
                int y = first(300), step = Math.min(50, (ui.h - ui.bottom - y - 50) / 5);
                for (int i = 0; i < Lesson.NAME.length; i++) {
                    int bx = x + 6 + i % 2 * 117, by = y + i / 2 * step;
                    boolean done = (save.lessons >> i & 1) != 0, d = ui.button("teach" + i, bx, by, 110, step - 5, 4, true);
                    ui.c.clip(bx + 2, by + 2, 40, step - 9);
                    ui.icon(Lesson.ICON[i], bx + 21, by + (step - 5) / 2 + (d ? 1 : 0), Look.TEAM[save.people]);
                    ui.c.all();
                    ui.patch(bx + 71, by + 5 + (d ? 1 : 0), 62, step - 15, 4);
                    ui.lines(Lesson.NAME[i], bx + 43, by + (step - 5) / 2f - 13, 52, 10.5f, Look.INK, 0);
                    if (done) ui.icon("tick", bx + 99, by + step - 14, null);
                }
                y += step * 5 + 2;
                ui.wordButton("coach", save.coach ? "The cat helps in games: on" : "The cat helps in games: off", mid - 90, y + 4, 180, 30, save.coach ? 3 : 4, true);
                break;
            }
            case CARPETS: {
                title("Your finished carpets", "home");
                int n = save.carpets.size();
                if (n == 0) { ui.label(x + 20, ui.h / 2 - 34, 200, 60, 0x7A6250); ui.lines("Every world you win ends up here, with the border that tells its story.", mid, ui.h / 2 - 24, 180, 12, Look.INK, 1); break; }
                int y = ui.h - ui.bottom - 60;
                ui.label(x + 36, y, 168, 44, 0xDEA43A);
                String[] q = save.carpets.get(shownCarpet).split("\\|");
                int k = Integer.parseInt(q[0]);
                ui.text(k >= 0 ? Worlds.ALL[k].name : "Free game", mid, y + 7, 14, Look.INK, 1);
                ui.text(hungText, mid, y + 26, 10, 0x7A6250, 1);
                ui.wordButton("newer", "<", x + 6, y + 6, 24, 32, 4, shownCarpet > 0);
                ui.wordButton("older", ">", x + 210, y + 6, 24, 32, 4, shownCarpet < n - 1);
                break;
            }
            default:
        }
    }
    private void cross(int x, int y) { ui.c.line(x - 7, y + 7, x + 7, y - 7, 2, Cloth.wool(0xA8301F)); }
    private static int winWhere(int prize) { for (int i = 0; i < Worlds.ALL.length; i++) if (Worlds.ALL[i].prize == prize) return i; return 0; }

    // The journey: rolled carpets, the first at the top; the chosen one lies open and shows what waits there.
    private static final int ROLL = 28;
    private int opened() { return 108 + (save.coach && chosen >= 0 && chosen <= save.open() && Worlds.LESSON[chosen] >= 0 ? 28 : 0); }
    private void layJourney() { int y = 0; for (int i = 0; i < chosen; i++) y += ROLL; scroll = Math.max(0, y - 90); }
    private void journey() {
        int x = ui.x0, top = ui.top + 36, end = ui.h - ui.bottom - 2, open = save.open();
        scrollMax = Math.max(0, Worlds.ALL.length * ROLL + opened() - ROLL + 16 - (end - top));
        ui.band(top, end);
        int y = top + 4 - Math.round(scroll);
        for (int i = 0; i < Worlds.ALL.length; i++) {
            Worlds.Plan q = Worlds.ALL[i];
            boolean done = save.won[i] > 0, may = i <= open;
            int dye = Worlds.DYE[i % 16][0];
            if (i == chosen) {
                ui.label(x + 6, y, 228, opened() - 4, dye);
                ui.text(i + 1 + "  " + q.name, x + 16, y + 6, 14, Look.INK, 0);
                if (done) { ui.icon("tick", x + 180, y + 13, null); ui.text(save.won[i] + " turns", x + 226, y + 8, 9.5f, 0x5C4636, 2); }
                ui.text(q.news, x + 16, y + 24, 11, 0x8A3A20, 0);
                ui.text(q.goal < 90 ? "Race to " + q.goal + " stars" : "Most stars after " + q.rows + " turns", x + 16, y + 40, 10.5f, Look.INK, 0);
                for (int k = 0; k < q.rivals.length; k++) { int o = q.rivals[k]; if (o == save.people) o = (o + 1) % 6; ui.icon(Say.HEAD[o] + "1", x + 30 + k * 28, y + 68, null); }
                ui.text((q.rivals.length == 1 ? "Rival: " : "Rivals: ") + Worlds.strength(q), x + 18, y + 82, 9.5f, 0x5C4636, 0);
                String pz = q.prize < 6 ? "Wins: the " + Say.PEOPLE[Math.max(0, q.prize)] : "Wins: " + Worlds.BORDER[q.prize - 9] + " border";
                ui.text(pz, x + 226, y + 42, 9.5f, done ? 0x9C8A70 : 0x4C6A2A, 2);
                if (save.coach && may && Worlds.LESSON[i] >= 0) {
                    boolean had = (save.lessons >> Worlds.LESSON[i] & 1) != 0, d = ui.button("first" + Worlds.LESSON[i], x + 14, y + 100, 210, 26, had ? 4 : 3, true);
                    ui.m.draw(ui.c, "cat", x + 18, y + 94 + (d ? 1 : 0), null);
                    ui.text((had ? "Lesson again: " : "The cat's lesson: ") + Lesson.NAME[Worlds.LESSON[i]], x + 54, y + 106 + (d ? 1 : 0), 11, had ? Look.INK : 0xFFF4DE, 0);
                }
                ui.wordButton("go", done ? "Play again" : may ? "Play" : "Later", x + 128, y + 62, 96, 34, 0, may);
                y += opened();
            } else {
                boolean d = ui.button("world" + i, x + 8, y, 224, ROLL - 5, 4, true);
                ui.c.rect(x + 12, y + 3 + (d ? 1 : 0), 16, ROLL - 11, Cloth.wool(may ? dye : 0x9C8A70));
                ui.text("" + (i + 1), x + 20, y + 5.5f + (d ? 1 : 0), 10, 0xFFF4DE, 1);
                ui.patch(x + 34 + Math.round(ui.wide(q.name, 12)) / 2, y + 3 + (d ? 1 : 0), Math.round(ui.wide(q.name, 12)) + 8, 16, 4);
                ui.text(q.name, x + 34, y + 4.5f + (d ? 1 : 0), 12, Look.INK, 0, may ? 1 : 0.8f);
                if (done) ui.icon("tick", x + 218, y + 11 + (d ? 1 : 0), null);
                else if (!may) { ui.m.wash = 0xB6A58A; ui.m.washed = 0.4f; ui.icon("lock", x + 218, y + 11, null); ui.m.plain(); }
                y += ROLL;
            }
        }
        ui.unband();
        title("The journey", "home");
    }

    // Finished carpets.
    private Rug hung;
    private int hungTexture = -1;
    private String hungText = "";
    private boolean hangNew;
    private void hang() {
        hung = null;
        if (save.carpets.isEmpty()) return;
        shownCarpet = Math.max(0, Math.min(save.carpets.size() - 1, shownCarpet));
        try {
            String[] q = save.carpets.get(shownCarpet).split("\\|");
            World o = Store.read(q[3]);
            Rug r = new Rug(o, 0, Integer.parseInt(q[1]), m);
            r.dye = Integer.parseInt(q[2]);
            r.open = true;
            r.rows = o.rows;
            java.util.Arrays.fill(r.shown, 1);
            r.all();
            r.tie();
            r.lay();
            hung = r;
            hungText = o.p[0].stars + " stars in " + o.turn + " turns, as the " + Say.PEOPLE[o.p[0].people];
            hangNew = true;
        } catch (RuntimeException e) { save.carpets.remove(shownCarpet); hungText = ""; dirty = true; }
    }
    private void hung() {
        if (hung == null) return;
        if (hangNew) {
            hangNew = false;
            if (hungTexture >= 0) gl.deleteTexture(hungTexture);
            hungTexture = gl.texture(hung.view.w, hung.view.h, null, false);
            gl.renew(hungTexture, hung.view.w, 0, hung.view.h, hung.view.a);
        }
        float room = h - (ui.top + 40 + ui.bottom + 68) * ui.s, z = Math.min(w * 0.92f / hung.view.w, room / hung.view.h);
        loom.cloth(hungTexture, hung.view.w, hung.view.h, (w - hung.view.w * z) / 2, (ui.top + 38) * ui.s + (room - hung.view.h * z) / 2, z, 1.12f, 1, 0, true);
    }

    // ---- For checks -------------------------------------------------------------------------------------------------------------------------------------------------

    /** Middle of a button on the screen, or null. */
    public float[] button(String id) { for (Ui.Hit q : ui.hits) if (q.id.equals(id)) return new float[]{(q.x + q.w / 2f) * ui.s, (q.y + q.h / 2f) * ui.s}; return null; }
    /** Middle of a tile on the screen. */
    public float[] tileAt(int i) { return new float[]{table.sx(table.rug.left(i) + 18) * ui.s, table.sy(table.rug.top(i) + 18) * ui.s}; }
    public Ui ui() { return ui; }
}
