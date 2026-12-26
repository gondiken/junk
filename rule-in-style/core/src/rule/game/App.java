package rule.game;

import java.util.ArrayList;
import rule.audio.Sound;
import rule.gfx.Bend;
import rule.gfx.Cords;
import rule.gfx.Gl;
import rule.gfx.Loom;
import rule.gfx.Look;
import rule.sim.Mind;
import rule.sim.Store;
import rule.sim.World;

/** The whole game: the pages around it, and the way from one to the next. Fingers are noted at once and answered in the next picture. */
public final class App {
    public static final int DOWN = 0, MOVE = 1, UP = 2, CANCEL = 3;
    public static final int HOME = 0, JOURNEY = 1, PEOPLE = 2, FREE = 3, LESSONS = 4, KEPT = 5, TABLE = 6;
    public final Platform p;
    public final Save save;
    private final Sound sound;
    public Gl gl;
    Loom loom;
    Ui ui;
    int w, h;
    private float insetTop, insetBottom;
    public int page = HOME;
    public Table table;
    private boolean dirty = true;
    float clock, since;
    private float scroll, scrollV, scrollMax, dragY, dragged;
    private boolean dragging;
    private int chosen = -1, shownKept;
    /** The world that plays by itself behind the pages, and a finished one that hangs there. */
    private Table scene, hung;
    private boolean mute;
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
        loom = new Loom(gl, new Cords(p.asset("cords.bin")));
        ui = new Ui(loom, this.p);
        scene = hung = null;
        ui.size(w, h, insetTop, insetBottom);
        if (table != null) table = rebuilt(table);
        resized(w, h);
        if (page == KEPT) hang();
    }
    private Table rebuilt(Table o) { if (o.lesson != null) { Table t = new Table(this, o.w, o.plan, o.minds, o.number); t.lesson = o.lesson; return t; } Table t = new Table(this, o.w, o.plan, o.minds, o.number); t.free = o.free; t.idle = o.idle; t.turns = o.turns; return t; }

    public void resized(int w, int h) {
        this.w = w; this.h = h;
        if (loom == null || w == 0) return;
        loom.size(w, h);
        ui.size(w, h, insetTop, insetBottom);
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
                sound.place(table.phase == Table.OVER ? 0 : table.lesson != null ? 1 : table.anyWar() ? 3 : table.w.stop > 0 || table.w.turn > table.w.rows * 0.8f ? 4 : 2, table.w.turn / (float) table.w.rows);
                table.draw(loom);
                if (table.cat != null && (int) (table.catFor * 6) != (int) ((table.catFor - dt) * 6)) table.dirty = true;
                if (table.dirty) { table.dirty = false; Panel.draw(table, ui); }
                loom.view(ui.s, 0, 0);
                table.labels(loom);
                ui.draw(0, 1);
                Panel.notes(table, ui, loom);
            }
        } else {
            sound.place(0, 0);
            Table behind = page == KEPT && hung != null ? hung : scene();
            { mute = true; behind.frame(dt); mute = false; behind.draw(loom); }
            if (page != HOME && behind != hung) { loom.view(1, 0, 0); loom.shade(0, 0, w, h, 0x140C1E, 0.5f); }
            loom.view(ui.s, 0, 0);
            if (page == HOME) logo();
            if (dirty) { dirty = false; draw(); }
            ui.draw(0, 1);
        }
        if (curtain > 0) { loom.view(1, 0, 0); loom.shade(0, 0, w, h, 0x140C1E, curtain); loom.flush(); }
    }

    /** The name of the game, laid in cord; it winds itself up when the game begins. */
    private void logo() {
        Cords.Drawing d = loom.cords.get("title");
        float k = 226 / (d.right - d.left), x = ui.w / 2f - (d.left + d.right) / 2 * k, y = ui.top + 16 - d.top * k;
        if (clock > 1.6f) { loom.sign("title", null, ui.w / 2f, y + (d.top + d.bottom) / 2 * k, Math.max(d.right - d.left, d.bottom - d.top) * k, 1, 0, 0); return; }
        name.at(x + 50 * k, y + 96 * k, k); name.wound = Math.min(1, clock / 1.4f); name.clock = clock;
        loom.live("title", Look.PLAIN, name);
    }
    private final Bend name = new Bend();
    /** Made when first needed; a finished one makes way for another. */
    private Table scene() {
        if (scene != null && scene.phase == Table.OVER && scene.since > 2) { scene.close(); scene = null; tale++; }
        if (scene == null) {
            Worlds.Plan q = Worlds.free(new int[]{1, new int[]{0, 3, 2, 5, 1}[tale % 5], 2, 3, 1}, 31 + tale * 17);
            World o = Worlds.make(q, tale % 6);
            scene = Table.scene(this, o, q, Worlds.minds(q, o));
        }
        return scene;
    }
    private int tale;

    void sound(int s, float pitch) { if (!mute) sound.play(s, 1, pitch, 0); }
    void tick(float s) { if (!mute) p.tick(s); }

    /** Goes somewhere behind a short curtain. */
    private void go(final int where) { fade(new Runnable() { public void run() { open(where); } }); }
    private void fade(Runnable r) { if (then == null) { then = r; } }
    /** For checks: plays that world, from the next picture on. */
    public void jump(final int number) { curtain = 1; fade(new Runnable() { public void run() { begin(number); } }); }
    /** The first press of a button that would lose an unfinished game has been made. */
    private boolean sure;
    public void open(int where) {
        sure = false;
        if (where != TABLE && table != null) { table.close(); table = null; }
        page = where;
        scroll = scrollV = 0;
        chosen = -1;
        if (where == JOURNEY) { chosen = save.next(); scroll = 9999; layJourney(); }
        if (where == KEPT) { shownKept = 0; hang(); } else if (hung != null) { hung.close(); hung = null; }
        dirty = true;
    }

    /** Goes on with a world where it was left, or begins it. */
    private void enter(final int number) { fade(new Runnable() { public void run() { if (!resume(number)) begin(number); } }); }
    public void begin(int number) {
        Worlds.Plan q = Worlds.ALL[number];
        start(q, number, Worlds.make(q, save.people), null);
    }
    private void dropScene() { if (scene != null) { scene.close(); scene = null; tale++; } if (hung != null) { hung.close(); hung = null; } }
    private void start(Worlds.Plan q, int number, World o, int[] free) {
        if (table != null) table.close();
        table = new Table(this, o, q, Worlds.minds(q, o), number);
        table.free = free;
        page = TABLE;
        dropScene();
        store();
    }
    private void lesson(int n) {
        if (table != null) table.close();
        Lesson l = new Lesson(n);
        World o = l.world();
        table = new Table(this, o, Lesson.plan(n), Lesson.minds(n), -2);
        table.lesson = l;
        table.settleLesson();
        page = TABLE;
        dropScene();
    }

    void store() {
        if (table == null || table.lesson != null) return;
        if (table.w.winner >= 0) save.games.remove(table.number);
        else { save.number = table.number; save.games.put(table.number, table.w.turn + "|" + head(table) + "|" + table.write()); }
        save.write();
    }
    private String head(Table t) { int[] f = t.free; return t.number >= 0 ? "-" : t.plan.seed + " " + f[0] + " " + f[1] + " " + f[2] + " " + f[3] + " " + f[4]; }
    /** Picks an unfinished game up again. */
    private boolean resume(int number) {
        if (!save.games.containsKey(number)) return false;
        try {
            String[] q = save.games.get(number).split("\\|");
            Worlds.Plan plan;
            int[] free = null;
            if (number >= 0) plan = Worlds.ALL[number];
            else { String[] f = q[1].split(" "); plan = Worlds.free(free = new int[]{Integer.parseInt(f[1]), Integer.parseInt(f[2]), Integer.parseInt(f[3]), Integer.parseInt(f[4]), Integer.parseInt(f[5])}, Long.parseLong(f[0])); }
            World o = Store.read(q[3]);
            if (o == null) throw new RuntimeException("Another version's game");
            String[] n = q[2].split(" ");
            Table t = new Table(this, o, plan, Worlds.minds(plan, o), number);
            t.free = free;
            t.idle = Integer.parseInt(n[0]); t.turns = Integer.parseInt(n[1]);
            if (table != null) table.close();
            table = t;
            save.number = number;
            page = TABLE;
            dropScene();
            return true;
        } catch (RuntimeException e) {
            save.games.remove(number);
            save.write();
            return false;
        }
    }

    /** A world is finished. */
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
        if (won) { save.kept.add(0, t.number + "|" + t.plan.country + "|" + save.border + "|" + Store.write(t.w)); while (save.kept.size() > 12) save.kept.remove(12); }
        save.games.remove(t.number);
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
            if (table.page != Table.NONE && table.page != Table.GIFT && table.page != Table.WAY && table.page != Table.OFFER) { table.press("close"); return; }
            if (table.lesson != null) { press("quit"); return; }
            if (table.soldier >= 0 || table.tile >= 0) { table.drop(); return; }
            go(HOME);
        } else if (page == HOME) p.exit(); else go(HOME);
    }

    public void press(String b) {
        if (b.equals("play")) { enter(save.going() ? save.number : save.next()); return; }
        if (b.equals("journey")) { go(table != null && table.number == -1 ? FREE : JOURNEY); return; }
        if (b.equals("home")) { go(HOME); return; }
        if (b.equals("free")) { go(FREE); return; }
        if (b.equals("lessons")) { go(LESSONS); return; }
        if (b.equals("kept")) { go(KEPT); return; }
        if (b.equals("people")) { go(PEOPLE); return; }
        if (b.equals("sound")) { save.sound = !save.sound; sound.on = save.sound; save.write(); }
        else if (b.equals("music")) { save.music = !save.music; sound.music = save.music; save.write(); }
        else if (b.equals("coach")) { save.coach = !save.coach; save.write(); }
        else if (b.startsWith("world")) { chosen = Integer.parseInt(b.substring(5)); }
        else if (b.equals("go")) { enter(chosen); return; }
        else if (b.equals("nextworld")) { final int n = table == null ? save.next() : Math.min(Worlds.ALL.length - 1, table.number + 1); chosen = n; if (save.coach && Worlds.LESSON[n] >= 0 && (save.lessons >> Worlds.LESSON[n] & 1) == 0) { go(JOURNEY); layJourney(); return; } enter(n); return; }
        else if (b.equals("restart")) {
            if (table.lesson != null) { press("lesson"); return; }
            final Table t = table;
            if (t.w.winner < 0 && t.w.turn > 1 && !t.sure) { t.sure = true; dirty = t.dirty = true; return; }
            fade(new Runnable() { public void run() { if (t.number >= 0) begin(t.number); else start(t.plan, -1, Worlds.make(t.plan, save.people), t.free); } });
            return;
        }
        else if (b.equals("lesson") || b.equals("nextlesson")) { if (b.equals("nextlesson") && pending >= 0) { final int k = pending; pending = -1; enter(k); return; } final int n = table.lesson.number + (b.equals("lesson") ? 0 : 1); if (n >= Lesson.NAME.length) go(LESSONS); else fade(new Runnable() { public void run() { lesson(n); } }); return; }
        else if (b.equals("quit")) { go(pending >= 0 ? JOURNEY : LESSONS); pending = -1; return; }
        else if (b.startsWith("teach") || b.startsWith("first")) { final int n = Integer.parseInt(b.substring(5)); pending = b.startsWith("first") ? table != null ? table.number : chosen : -1; fade(new Runnable() { public void run() { lesson(n); } }); return; }
        else if (b.startsWith("folk")) { save.people = Integer.parseInt(b.substring(4)); save.write(); }
        else if (b.startsWith("loom")) { save.border = Integer.parseInt(b.substring(4)); save.write(); }
        else if (b.startsWith("set")) { int k = b.charAt(3) - '0', v = b.charAt(4) - '0'; save.free[k] = v; save.write(); }
        else if (b.equals("freeon")) { fade(new Runnable() { public void run() { if (!resume(-1)) open(FREE); } }); return; }
        else if (b.equals("freego") && save.turn(-1) > 1 && !sure) sure = true;
        else if (b.equals("freego")) { final int[] f = save.free.clone(); final Worlds.Plan q = Worlds.free(f, System.nanoTime() / 1000 % 1000000); fade(new Runnable() { public void run() { start(q, -1, Worlds.make(q, save.people), f); } }); return; }
        else if (b.equals("older") || b.equals("newer")) { shownKept += b.equals("older") ? 1 : -1; hang(); }
        else 
        dirty = true;
        if (table != null) table.dirty = true;
    }

    // ---- Pages ----------------------------------------------------------------------------------------------------------------------------------------------

    static final int INK = Look.INK, SOFT = Look.SOFT, EDGE = 0x8A6A4A;
    /** Pages stand a little lower on tall screens. */
    private float first(float need) { return ui.top + 44 + Math.max(0, (ui.h - ui.bottom - ui.top - 52 - need) / 3); }

    private void title(String t) {
        ui.over();
        ui.mat(ui.x0 + 3, ui.top + 3, 234, 34, 0xC0482C, Look.PAPER, 2);
        ui.iconButton("home", "back", ui.x0 + 8, ui.top + 7, 30, 26, 4, true);
        ui.fit(t, ui.x0 + 132, ui.top + 10, 180, 16, INK, 1);
    }

    private void draw() {
        ui.begin();
        scrollMax = 0;
        switch (page) {
            case HOME: home(); break;
            case JOURNEY: journey(); break;
            case PEOPLE: people(); break;
            case FREE: free(); break;
            case LESSONS: lessons(); break;
            case KEPT: kept(); break;
            default:
        }
    }

    private void home() {
        float x = ui.x0, mid = ui.w / 2f, y = ui.h - ui.bottom - 142;
        boolean on = save.going(), d = ui.button("play", x + 12, y, 216, 52, 0, true);
        float j = d ? 1 : 0;
        int n = on && save.number >= 0 ? save.number : save.next();
        ui.icon("head_" + Say.FOLKNAME[save.people], x + 42, y + 26 + j, 40, Look.TEAM[save.people]);
        ui.text(on || save.turn(n) > 0 ? "Go on" : save.count() == 0 ? "Play" : "Next world", x + 70, y + 6 + j, 21, INK, 0);
        ui.fit(on && save.number < 0 ? "Free game" : "World " + (n + 1) + ": " + Worlds.ALL[n].name, x + 70, y + 31 + j, 150, 11.5f, 0x6A3A10, 0);
        y += 57;
        d = ui.button("journey", x + 12, y, 142, 32, 2, true); j = d ? 1 : 0;
        ui.icon("flag", x + 31, y + 16 + j, 22, Look.TEAM[0]);
        ui.text("Journey", x + 47, y + 8 + j, 14, 0xFFFFFF, 0);
        ui.text(save.count() + " of " + Worlds.ALL.length, x + 146, y + 11 + j, 10.5f, 0xD8E8FF, 2);
        ui.wordButton("free", "Free game", x + 158, y, 70, 32, 4, true);
        y += 37;
        String[] id = {"lessons", "people", "kept", "sound", "music"}, name = {"Lessons", "Peoples", "Worlds", "Sound", "Music"}, icon = {"cat", "head_crane", "world", "horn", "note"};
        for (int i = 0; i < 5; i++) {
            boolean off = i == 3 && !save.sound || i == 4 && !save.music;
            ui.iconWord(id[i], icon[i], i == 1 ? Look.TEAM[2] : null, off ? name[i] + " off" : name[i], x + 12 + i * 43.6f, y, 41, 44, 4, true);
            if (off) ui.icon("cross", x + 32.5f + i * 43.6f, y + 18, 22, null);
        }
    }

    /** The journey: the first world at the top; the chosen one lies open and shows what waits there. */
    private static final int ROLL = 35;
    private int opened() { return 150 + (save.coach && chosen >= 0 && chosen <= save.open() && Worlds.LESSON[chosen] >= 0 ? 33 : 0); }
    private void layJourney() { scroll = Math.max(0, chosen * ROLL - 90); }
    private void journey() {
        float x = ui.x0, top = ui.top + 42, end = ui.h - ui.bottom - 2;
        int open = save.open();
        scrollMax = Math.max(0, Worlds.ALL.length * ROLL + opened() - ROLL + 12 - (end - top));
        ui.band(top, end);
        float y = top + 4 - scroll;
        for (int i = 0; i < Worlds.ALL.length; i++) {
            Worlds.Plan q = Worlds.ALL[i];
            boolean done = save.won[i] > 0, may = i <= open;
            int c = Look.TEAM[q.rivals[0]][0];
            if (i == chosen) {
                ui.mat(x + 5, y, 230, opened() - 5, c, Look.PAPER, 3);
                ui.text(i + 1 + "  " + q.name, x + 17, y + 9, 16, INK, 0);
                if (done) { ui.icon("tick", x + 172, y + 18, 16, null); ui.text(save.won[i] + " turns", x + 224, y + 13, 10, SOFT, 2); }
                ui.fit(save.turn(i) > 0 ? "Unfinished: turn " + save.turn(i) + " of " + q.rows : q.news, x + 17, y + 30, 206, 12, 0xA8401C, 0);
                ui.icon("world", x + 25, y + 57, 16, null);
                ui.text(q.w + " by " + q.h + " tiles", x + 37, y + 50, 10.5f, INK, 0);
                ui.icon("hourglass", x + 25, y + 73, 15, null);
                ui.text("at most " + q.rows + " turns", x + 37, y + 66, 10.5f, INK, 0);
                ui.icon("star", x + 137, y + 57, 15, null);
                ui.text(q.goal < 900 ? "first to " + q.goal : "most stars", x + 148, y + 50, 10.5f, INK, 0);
                int z = q.prize;
                if (z >= 0) { ui.icon(z < 6 ? "head_" + Say.FOLKNAME[z] : "gift", x + 137, y + 73, 16, z < 6 ? Look.TEAM[z] : null); ui.fit(z < 6 ? "win the " + Say.PEOPLE[z] : Worlds.LOOM[z - 9] + " loom", x + 148, y + 66, 78, 10.5f, done ? 0x9C8A70 : 0x2F6A26, 0); }
                int[] r = Worlds.rivals(q, save.people);
                for (int k = 0; k < r.length; k++) ui.icon("head_" + Say.FOLKNAME[r[k]], x + 27 + k * 19.5f, y + 98, r.length > 3 ? 19 : 22, Look.TEAM[r[k]]);
                ui.fit((r.length == 1 ? "Rival: " : "Rivals: ") + Worlds.strength(q), x + 17, y + 111, 100, 10, SOFT, 0);
                if (q.extra != 0) ui.fit(Worlds.edge(q), x + 17, y + 123, 104, 8.5f, SOFT, 0);
                ui.wordButton("go", save.turn(i) > 0 ? "Go on" : done ? "Play again" : may ? "Play" : "Locked", x + 124, y + 88, 101, 38, 0, may);
                if (save.coach && may && Worlds.LESSON[i] >= 0) {
                    int l = Worlds.LESSON[i];
                    boolean had = (save.lessons >> l & 1) != 0, d = ui.button("first" + l, x + 14, y + 143, 211, 27, had ? 4 : 3, true);
                    ui.icon("cat", x + 32, y + 156 + (d ? 1 : 0), 25, null);
                    ui.fit((had ? "Lesson again: " : "First a lesson: ") + Lesson.NAME[l], x + 49, y + 149 + (d ? 1 : 0), 170, 12, had ? INK : 0xFFFFFF, 0);
                }
                y += opened();
            } else {
                boolean d = ui.button("world" + i, x + 8, y, 224, ROLL - 5, 4, true);
                float j = d ? 1 : 0;
                ui.mat(x + 13, y + 4 + j, 24, ROLL - 13, may ? c : 0x9C8A70, may ? Look.mix(c, 0, 0.35f) : 0x8A7C68, 0);
                ui.text("" + (i + 1), x + 25, y + 7 + j, 12, 0xFFFFFF, 1);
                ui.text(q.name, x + 44, y + 3 + j, 12.5f, may ? INK : 0x6E6258, 0);
                ui.text(q.w + " by " + q.h, x + 206, y + 5 + j, 9, 0x85786A, 2);
                ui.fit(save.turn(i) > 0 ? "Unfinished: turn " + save.turn(i) + " of " + q.rows : q.news, x + 44, y + 17 + j, 162, 8.5f, save.turn(i) > 0 ? 0x2F6A26 : may ? 0xA8401C : 0x85786A, 0);
                if (done) ui.icon("tick", x + 218, y + 15 + j, 16, null); else if (!may) ui.icon("lock", x + 218, y + 15 + j, 15, null, 0.3f);
                else ui.icon("go", x + 218, y + 15 + j, 15, null);
                y += ROLL;
            }
        }
        ui.unband();
        title("The journey");
    }

    private void people() {
        float x = ui.x0, y = first(400);
        ui.mat(x + 4, y, 232, 212, 0xC97F12, Look.PAPER, 2);
        for (int i = 0; i < 6; i++) {
            boolean has = (save.peoples >> i & 1) != 0, on = i == save.people;
            float bx = x + 12 + i % 2 * 110, by = y + 9 + i / 2 * 66;
            boolean d = ui.button("folk" + i, bx, by, 106, 62, on ? 0 : 4, has);
            float j = d ? 1 : 0;
            ui.icon("spear_" + Say.FOLKNAME[i], bx + 22, by + 29 + j, 42, Look.TEAM[i], has ? 0 : 0.6f);
            ui.text(Say.PEOPLE[i], bx + 45, by + 5 + j, 13, has ? INK : 0x6E6258, 0);
            if (has) { ui.lines(Say.PEOPLE_DOES[i], bx + 45, by + 20 + j, 58, 8.5f, 0x4A3428, 0); }
            else { ui.icon("lock", bx + 53, by + 34, 13, null); ui.text("world " + (winWhere(i) + 1), bx + 62, by + 28, 10, 0x6E6258, 0); }
        }
        y += 218;
        int rows = 5, step = 25;
        ui.mat(x + 4, y, 232, 27 + rows * step, 0xC97F12, Look.PAPER, 2);
        ui.text("The loom around your worlds", x + 14, y + 7, 12.5f, INK, 0);
        for (int i = 0; i < Worlds.LOOM.length; i++) {
            boolean has = (save.borders >> i & 1) != 0;
            float bx = x + 11 + i % 4 * 55, by = y + 24 + i / 4 * step;
            boolean d = ui.button("loom" + i, bx, by, 51, step - 4, i == save.border ? 0 : 4, has);
            int[] q = Worlds.BEAM[i];
            if (has) { ui.line(bx + 7, by + 7 + (d ? 1 : 0), bx + 44, by + 7 + (d ? 1 : 0), 6, q[0], q[1]); ui.line(bx + 7, by + 14 + (d ? 1 : 0), bx + 44, by + 14 + (d ? 1 : 0), 6, q[2], q[3]); }
            else ui.text("world " + (winWhere(i + 9) + 1), bx + 25.5f, by + 5, 8.5f, 0x5C4434, 1);
        }
        title("Peoples and looms");
    }

    private void free() {
        float x = ui.x0, y = first(400);
        String[] heads = {"World", "Country", "Rivals", "Strength", "Length"};
        String[][] v = {{"Small", "Middle", "Large", "Vast"}, {"Meadow", "Woods", "Hills", "Lakes", "Islands", "Dry"}, {"1", "2", "3", "4", "5"}, {"Gentle", "Fair", "Strong", "Masters"}, {"Short", "Normal", "Long"}};
        int[] f = save.free;
        for (int k = 0; k < 5; k++) {
            int per = v[k].length == 6 ? 3 : v[k].length, rows = (v[k].length + per - 1) / per, ph = 27 + rows * 29;
            ui.mat(x + 4, y, 232, ph, EDGE, Look.PAPER, 2);
            ui.text(heads[k], x + 14, y + 6, 12.5f, INK, 0);
            if (k == 2) ui.text(Worlds.mostRivals(f[0]) < 5 ? "a larger world has room for more" : "", x + 226, y + 8, 9, SOFT, 2);
            float bw = 216f / per - 5;
            for (int i = 0; i < v[k].length; i++) ui.wordButton("set" + k + i, v[k][i], x + 13 + i % per * (bw + 5), y + 23 + i / per * 29, bw, 24, f[k] == i || k == 2 && i == Math.min(f[2] + 1, Worlds.mostRivals(f[0])) - 1 ? 0 : 4, k != 2 || i < Worlds.mostRivals(f[0]));
            y += ph + 4;
        }
        Worlds.Plan q = Worlds.free(f, 1);
        ui.mat(x + 4, y, 232, 25, 0xC97F12, 0xFFF6DC, 1);
        ui.text(q.w + " by " + q.h + " tiles, first to " + q.goal + " stars, " + q.rows + " turns", ui.w / 2f, y + 6, 11, INK, 1);
        int on = save.turn(-1);
        if (on > 0) { ui.wordButton("freeon", "Go on, turn " + on, x + 4, y + 31, 124, 38, 0, true); ui.wordButton("freego", sure ? "Lose the old one?" : "New game", x + 132, y + 31, 104, 38, sure ? 1 : 4, true); }
        else ui.wordButton("freego", "Begin", ui.w / 2f - 70, y + 31, 140, 38, 0, true);
        title("Free game");
    }

    private void lessons() {
        float x = ui.x0, y = first(380), step = Math.min(54, (ui.h - ui.bottom - y - 52) / 6);
        for (int i = 0; i < Lesson.NAME.length; i++) {
            float bx = x + 5 + i % 2 * 116, by = y + i / 2 * step;
            boolean done = (save.lessons >> i & 1) != 0, d = ui.button("teach" + i, bx, by, 113, step - 6, 4, true);
            String c = Lesson.ICON[i];
            ui.icon(c, bx + 24, by + (step - 6) / 2 + (d ? 1 : 0), step - 18, c.endsWith("_fox") ? Look.TEAM[0] : null);
            float tall = ui.tall(Lesson.NAME[i], 56, 12);
            ui.lines(Lesson.NAME[i], bx + 45, by + (step - 6 - tall) / 2 + (d ? 1 : 0), 56, 12, INK, 0);
            if (done) ui.icon("tick", bx + 101, by + step - 17, 15, null);
        }
        y += step * 6 + 3;
        boolean d = ui.button("coach", x + 20, y, 200, 34, save.coach ? 3 : 4, true);
        ui.icon("cat", x + 42, y + 17 + (d ? 1 : 0), 27, null, save.coach ? 0 : 0.5f);
        ui.text("The cat helps in games: " + (save.coach ? "on" : "off"), x + 61, y + 9.5f + (d ? 1 : 0), 12, save.coach ? 0xFFFFFF : INK, 0);
        title("Lessons with the cat");
    }

    private void kept() {
        float x = ui.x0;
        int n = save.kept.size();
        if (n == 0) { ui.mat(x + 20, ui.h / 2f - 36, 200, 70, 0xC97F12, Look.PAPER, 2); ui.lines("Every world you win hangs here, as you left it.", ui.w / 2f, ui.h / 2f - 18, 170, 13, INK, 1); }
        else {
            float y = ui.h - ui.bottom - 58;
            ui.mat(x + 38, y, 164, 48, 0xC97F12, Look.PAPER, 2);
            int k = Integer.parseInt(save.kept.get(shownKept).split("\\|")[0]);
            ui.fit(k >= 0 ? Worlds.ALL[k].name : "Free game", ui.w / 2f, y + 8, 150, 15, INK, 1);
            ui.fit(keptText, ui.w / 2f, y + 28, 150, 10, SOFT, 1);
            ui.iconButton("newer", "back", x + 5, y + 7, 30, 34, 4, shownKept > 0);
            ui.iconButton("older", "go", x + 205, y + 7, 30, 34, 4, shownKept < n - 1);
        }
        title("Your worlds");
    }
    private static int winWhere(int prize) { for (int i = 0; i < Worlds.ALL.length; i++) if (Worlds.ALL[i].prize == prize) return i; return 0; }

    private String keptText = "";
    /** Hangs up one of the finished worlds. */
    private void hang() {
        if (hung != null) { hung.close(); hung = null; }
        while (!save.kept.isEmpty() && hung == null) {
            shownKept = Math.max(0, Math.min(save.kept.size() - 1, shownKept));
            try {
                String[] q = save.kept.get(shownKept).split("\\|");
                World o = Store.read(q[3]);
                Worlds.Plan e = new Worlds.Plan();
                e.country = Integer.parseInt(q[1]);
                hung = Table.shown(this, o, e);
                hung.field.beam = Worlds.BEAM[Integer.parseInt(q[2]) % Worlds.BEAM.length];
                keptText = o.p[0].stars + " stars in " + o.turn + " turns, the " + Say.PEOPLE[o.p[0].people];
            } catch (RuntimeException e) { save.kept.remove(shownKept); }
        }
    }

    // ---- For checks -------------------------------------------------------------------------------------------------------------------------------------------------

    /** Middle of a button on the screen, or null. */
    public float[] button(String id) { for (Ui.Hit q : ui.hits) if (q.id.equals(id)) return new float[]{(q.x + q.w / 2f) * ui.s, (q.y + q.h / 2f) * ui.s}; return null; }
    /** Middle of a tile on the screen. */
    public float[] tileAt(int i) { return new float[]{table.sx((table.w.x(i) + 0.5f) * Table.T) * ui.s, table.sy((table.w.y(i) + 0.5f) * Table.T) * ui.s}; }
    public Ui ui() { return ui; }
}
