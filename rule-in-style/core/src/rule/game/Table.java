package rule.game;

import static rule.sim.Rules.*;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import rule.gfx.Bend;
import rule.gfx.Look;
import rule.gfx.Loom;
import rule.sim.Mind;
import rule.sim.Store;
import rule.sim.World;

/** One game: what is shown, what a finger does, and the rivals' turns. */
public final class Table {
    static final int T = Field.T;
    public World w;
    public final Mind[] minds;
    public final Field field;
    final App app;
    final Ui ui;
    public final Worlds.Plan plan;
    /** Which world of the journey, or -1 for a free game, or -2 for a lesson. */
    public final int number;
    public Lesson lesson;

    // Camera: the point in the middle of the screen, and pixels a unit.
    public float cx, cy, z;
    private float gx, gy, gz;
    private boolean glide;
    private float vx, vy;

    // What is chosen: a figure, or a tile and what to weave there.
    public int soldier = -1, tile = -1, kind = -1, aim = -1;
    private int[] reach;
    /** A free game's settings, or null. */
    int[] free;
    /** "Begin again" was pressed once; it takes a second press. */
    boolean sure;
    /** Where the chosen work could go in the chosen town's land. */
    int[] spots = new int[0];
    final ArrayList<World> past = new ArrayList<World>();

    public static final int PLAY = 0, RIVALS = 1, LAST = 3, OVER = 4;
    public int phase = PLAY;
    float since;
    /** The page laid over the table. */
    public static final int NONE = 0, BOOK = 1, GIFT = 2, RIVAL = 3, STARS = 4, MENU = 5, WAY = 6, OFFER = 7, WONDERS_PAGE = 8, PURSE = 9;
    public int page = NONE, who, pattern = -1;
    /** What the cat says, and for how long. */
    public String cat;
    float catFor;
    boolean auto;

    /** Threads left lying at the end of each turn, and blows and threads by the way, for the cat's advice afterwards. */
    int idle, turns;

    static final class Piece { int id, kind, owner, hearts; float x, y, aside, wound = 1, hop, lean, red, stride; boolean flip, going; World.Unit u; }
    final HashMap<Integer, Piece> pieces = new HashMap<Integer, Piece>();
    private final ArrayList<int[]> queue = new ArrayList<int[]>();
    private static final class Act { int[] n; float at, full, gap; boolean struck; }
    private final ArrayList<Act> acts = new ArrayList<Act>();
    private final ArrayList<float[]> opening = new ArrayList<float[]>();
    static final class Note { String t, icon; float x, y, age, size = 12; int colour, tile, slot; }
    final ArrayList<Note> notes = new ArrayList<Note>();
    static final class Banner { String t, icon; int[] team; boolean bad; }
    final ArrayList<Banner> banners = new ArrayList<Banner>();
    float bannerAge;
    /** Ends of cord that fly about: x, y, vx, vy, age, life, colour, second colour, length. */
    private final ArrayList<float[]> bits = new ArrayList<float[]>();
    /** Beads on their way from a town to the counter: x, y, age, 0 thread 1 idea 2 star. */
    private final ArrayList<float[]> flyers = new ArrayList<float[]>();
    /** Things on tiles that are just being wound: tile, age. */
    private final HashMap<Integer, float[]> fresh = new HashMap<Integer, float[]>();
    float clock, hurry = 1, shake;
    private float waited;
    /** A world that plays by itself behind the pages, or one that is only looked at. */
    boolean demo, still;
    private int warm = -1;
    boolean dirty = true;
    /** Counters that run up to their number. */
    float threadsShown, thump, bump;

    public Table(App app, World w, Worlds.Plan plan, Mind[] minds, int number) {
        this.app = app; this.w = w; this.plan = plan; this.minds = minds; this.number = number; ui = app.ui;
        w.news = new ArrayList<int[]>();
        field = new Field(app.gl, w, 0, plan.country);
        field.beam = Worlds.BEAM[app.save.border];
        for (World.Unit u : w.units) piece(u);
        z = near();
        int c = w.capital(0);
        cx = c < 0 ? w.w * T / 2f : mx(w.towns.get(c).at);
        cy = c < 0 ? w.h * T / 2f : my(w.towns.get(c).at) + 40;
        threadsShown = w.p[0].threads;
        if (w.winner >= 0 && number > -2) { phase = OVER; field.open = true; java.util.Arrays.fill(field.shown, 1); field.stale(); }
        else if (w.now != 0) phase = RIVALS;
        if (w.turn == 1 && phase == PLAY && number > -2) {
            // The world winds itself out of bare strings around the first town.
            for (int i = 0; i < field.shown.length; i++) if (field.shown[i] > 0) { field.shown[i] = 0.001f; opening.add(new float[]{i, -0.10f - 0.16f * dist(i, c < 0 ? 0 : w.towns.get(c).at)}); }
            for (Piece p : pieces.values()) p.wound = -0.9f - 0.2f * (p.id % 5);
            banner(w.goal < 900 ? "First to " + w.goal + " stars" : "Most stars after " + w.rows + " turns wins", "star", 0, false);
            bannerAge = -1.6f;
            since = -1.2f;
        }
        w.news.clear();
    }
    /** A world for the pages: computers play in it. */
    static Table scene(App app, World w, Worlds.Plan plan, Mind[] minds) {
        Table t = new Table(app, w, plan, minds, -3);
        minds[0] = new Mind(0, Mind.temper(w.p[0].people), 1, 5);
        t.demo = true; t.phase = RIVALS; t.warm = 16; t.field.open = true;
        java.util.Arrays.fill(t.field.shown, 0);
        t.z = t.near() * 0.86f;
        return t;
    }
    /** A finished world, to be looked at. */
    static Table shown(App app, World w, Worlds.Plan plan) { Table t = new Table(app, w, plan, new Mind[w.players], -3); t.still = true; t.phase = OVER; t.field.open = true; java.util.Arrays.fill(t.field.shown, 1); t.field.stale(); t.z = t.whole(); t.cx = w.w * T / 2f; t.cy = w.h * T / 2f; return t; }
    /** The first turns go by unseen, a little in each picture. */
    private void warmUp() {
        long t0 = System.nanoTime();
        while (warm >= 0 && System.nanoTime() - t0 < 7000000L) {
            if (steps++ < 400 && minds[w.now].step(w)) continue;
            steps = 0;
            w.end();
            if (w.turn < warm) continue;
            warm = -1;
            pieces.clear();
            for (World.Unit u : w.units) piece(u).wound = -0.8f - 0.2f * (u.id % 6);
            int c = Math.max(0, w.capital(0));
            c = w.towns.get(c).at;
            for (int i = 0; i < field.shown.length; i++) { field.shown[i] = 0.001f; opening.add(new float[]{i, -0.14f * dist(i, c)}); }
            cx = mx(c); cy = my(c);
            field.stale();
        }
        w.news.clear();
    }
    private float dist(int a, int b) { return (float) Math.hypot(w.x(a) - w.x(b), w.y(a) - w.y(b)); }

    /** The usual closeness, a tile a sixth of the screen. */
    float near() { return app.w / 6.1f / T; }
    float mx(int i) { return (w.x(i) + 0.5f) * T; }
    float my(int i) { return (w.y(i) + 0.88f) * T; }

    private Piece piece(World.Unit u) {
        Piece p = new Piece();
        p.id = u.id; p.kind = u.kind; p.owner = u.owner; p.hearts = u.hearts; p.u = u;
        p.x = mx(u.at); p.y = my(u.at);
        p.flip = u.owner != 0 && u.id % 2 == 0;
        pieces.put(u.id, p);
        return p;
    }

    /** A lesson's tiny world, as large as fits below what the cat says. */
    void settleLesson() { z = Math.min(app.w / ((w.w + 0.4f) * T), app.h * 0.60f / ((w.h + 0.5f) * T)); cx = w.w * T / 2f; cy = w.h * T / 2f - app.h * 0.06f / z; }
    /** Whether the person is at war with a people that is still there. */
    boolean anyWar() { for (int i = 1; i < w.players; i++) if (w.p[i].alive && w.p[0].met[i] && w.war(0, i)) return true; return false; }
    public void close() { field.close(); }
    /** Whether the person may act right now. */
    public boolean mine() { return phase == PLAY && w.now == 0 && w.winner < 0; }
    boolean busy() { return !acts.isEmpty() || !queue.isEmpty(); }

    // ---- Time ------------------------------------------------------------------------------------------------------------------------------

    public void frame(float dt) {
        clock += dt;
        since += dt;
        if (warm >= 0) { warmUp(); return; }
        waited = phase == RIVALS ? waited + dt : 0;
        // The longer the others take, the faster they go; only blows against the person keep their time.
        boolean slow = false;
        for (Act a : acts) if (a.n[0] == World.N_HIT && mineHit(a.n)) slow = true;
        float d = dt * (phase == PLAY ? 1 : hurry * (app.save.fast ? 2 : 1) * (demo ? 1 : Math.min(slow ? 1.4f : 7, 1 + Math.max(0, waited - 0.8f) * 1.3f)));
        if (catFor > 0 && (catFor -= dt) <= 0) { cat = null; point = -1; dirty = true; }
        field.frame(dt);
        for (int i = opening.size() - 1; i >= 0; i--) {
            float[] o = opening.get(i);
            o[1] += d;
            int k = (int) o[0];
            if (o[1] < 0) continue;
            field.shown[k] = Math.max(0.02f, Math.min(1, o[1] / 0.40f));
            field.staleGround();
            if (field.shown[k] >= 1) { opening.remove(i); field.stale(); if (thing(k) != null) fresh.put(k, new float[]{0}); }
        }
        for (Piece p : new ArrayList<Piece>(pieces.values())) {
            if (p.going) { p.wound -= d / 0.55f; if (p.wound <= 0) pieces.remove(p.id); }
            else if (p.wound < 1) p.wound = Math.min(1, p.wound + d / 0.45f);
            // In a town a soldier stands to one side, so that the town can be seen.
            float aside = w.townAt(p.u.at) >= 0 && !moving(p.id) ? 1 : 0;
            p.aside += Math.max(-5 * d, Math.min(5 * d, aside - p.aside));
            p.red = Math.max(0, p.red - dt * 3.5f); p.hop = Math.max(0, p.hop - dt * 3); p.stride = Math.max(0, p.stride - dt * 7);
        }
        for (ArrayList<Integer> done = new ArrayList<Integer>(); done.isEmpty(); done.add(0)) for (Integer k : new ArrayList<Integer>(fresh.keySet())) { float[] f = fresh.get(k); f[0] += d; if (f[0] > 0.9f) fresh.remove(k); }
        for (int i = notes.size() - 1; i >= 0; i--) if ((notes.get(i).age += dt) > 1.25f) notes.remove(i);
        for (int i = bits.size() - 1; i >= 0; i--) { float[] b = bits.get(i); b[4] += dt; b[0] += b[2] * dt; b[1] += b[3] * dt; b[3] += 520 * dt; b[2] *= 1 - dt; if (b[4] > b[5]) bits.remove(i); }
        for (int i = flyers.size() - 1; i >= 0; i--) { float[] f = flyers.get(i); f[2] += dt; if (f[2] > 0.62f) { flyers.remove(i); thump = 1; if (i % 2 == 0) app.sound(Sfx.TICK, 0.9f + 0.05f * (i % 8)); } }
        thump = Math.max(0, thump - dt * 5); bump = Math.max(0, bump - dt * 4); shake = Math.max(0, shake - dt * 3);
        float left = w.p[0].threads - threadsShown;
        if (Math.abs(left) > 0.02f) { threadsShown = Math.abs(left) < 0.6f ? w.p[0].threads : threadsShown + left * Math.min(1, dt * 9); dirty = true; }
        if (!banners.isEmpty() && page == NONE) { bannerAge += dt * (banners.size() > 4 ? 2.4f : banners.size() > 2 ? 1.6f : 1); if (bannerAge > 1.7f) { banners.remove(0); bannerAge = 0; dirty = true; } }
        play(d);
        if (!busy()) {
            if (phase == RIVALS) rivals();
            else if (phase == LAST) last();
            else if (phase == PLAY && lesson != null) lesson.watch(this, dt);
            if (mine() && page == NONE && since > 0.25f && opening.isEmpty()) waiting();
        }
        camera(dt);
        if (mine() && app.save.coach && lesson == null && !busy() && page == NONE && cat == null && opening.isEmpty() && since > 0.8f && banners.isEmpty() && soldier < 0 && tile < 0 && (number == 0 && w.turn <= 8 || number >= 0 && number < 3 && spoke != w.turn && w.p[0].threads > Math.max(12, w.p[0].income * 2))) { spoke = w.turn; idea(true); }
    }
    private int spoke;

    /** Gifts, new ages and offers come up by themselves, one after the other. */
    private void waiting() {
        World.Player p = w.p[0];
        int open = !p.ages.isEmpty() ? WAY : !p.gifts.isEmpty() ? GIFT : !p.offers.isEmpty() ? OFFER : NONE;
        if (open == NONE) return;
        drop();
        page = open;
        if (open == GIFT) { show(w.towns.get(p.gifts.get(0)[0]).at); app.sound(Sfx.GIFT, 1); }
        else app.sound(open == WAY ? Sfx.WONDER : Sfx.FRIEND, 1);
        dirty = true;
    }

    /** Takes over what the world has to tell. */
    private void listen() { queue.addAll(w.news); w.news.clear(); }
    private boolean see(int i) { return i >= 0 && field.seen(i); }
    private boolean moving(int id) { for (Act a : acts) if (a.n[0] == World.N_MOVE && a.n[2] == id || a.n[0] == World.N_HIT && (a.n[1] == id || a.n[2] == id)) return true; return false; }
    private boolean touches(int[] n, int id) { return n[0] == World.N_HIT ? n[1] == id || n[2] == id : (n[0] == World.N_MOVE || n[0] == World.N_GONE || n[0] == World.N_PUSH || n[0] == World.N_NEW || n[0] == World.N_BRAID) && n[2] == id || n[0] == World.N_STONE && n[3] == id; }

    /** Plays the news. Things that have nothing to do with each other overlap, so that a turn never drags. */
    private void play(float dt) {
        for (int i = 0; i < acts.size(); i++) {
            Act a = acts.get(i);
            a.at += dt;
            during(a, Math.min(1, a.at / a.full));
            if (a.at >= a.full) { finish(a); acts.remove(i--); }
        }
        int guard = 0;
        while (!queue.isEmpty() && guard++ < 600) {
            int[] n = queue.get(0);
            Act before = acts.isEmpty() ? null : acts.get(acts.size() - 1);
            if (before != null && before.at < before.gap) return;
            boolean clash = false;
            for (Act a : acts) for (int k = 1; k <= 3 && k < n.length; k++) if (touches(n, n[k]) && touches(a.n, n[k])) clash = true;
            if (clash) return;
            queue.remove(0);
            float full = length(n);
            begin(n);
            dirty = true;
            if (full <= 0) { Act a = new Act(); a.n = n; a.struck = true; if (n[0] == World.N_HIT) { a.struck = false; } finish(a); continue; }
            Act a = new Act();
            a.n = n; a.full = full; a.gap = phase == RIVALS ? n[0] == World.N_MOVE ? full * 0.35f : n[0] == World.N_HIT ? full * 0.7f : full : full;
            acts.add(a);
        }
    }

    private float length(int[] n) {
        switch (n[0]) {
            case World.N_MOVE: return see(n[3]) || see(n[4]) ? (n[1] == 0 ? 0.16f : 0.20f) + 0.05f * w.far(n[3], n[4]) : 0;
            case World.N_HIT: return see(n[6]) || see(n[5]) ? phase == RIVALS && mineHit(n) ? 0.75f : 0.52f : 0;
            case World.N_PUSH: return see(n[3]) ? 0.18f : 0;
            case World.N_STONE: return see(n[4]) ? 0.3f : 0;
            case World.N_TAKEN: return n[3] == 0 || n[1] == 0 ? 0.9f : 0.2f;
            case World.N_GROW: return n[1] == 0 ? 0.12f : 0;
            default: return 0;
        }
    }
    /** Whether a blow falls on one of the person's own: those are shown more slowly. */
    private boolean mineHit(int[] n) { Piece b = pieces.get(n[2]); return b != null && b.owner == 0; }

    private void note(String t, String icon, int tile, int colour) {
        if (!see(tile)) return;
        Note q = new Note();
        q.t = t; q.icon = icon; q.colour = colour; q.tile = tile;
        q.x = mx(tile); q.y = my(tile) - 70;
        // One above the other, so that none covers another.
        for (boolean free = false; !free; ) { free = true; for (Note o : notes) if (o.tile == tile && o.slot == q.slot) { free = false; q.slot++; break; } }
        notes.add(q);
    }
    /** What the others did to the person since the last turn, kept until it has been looked at. */
    static final class Told { String t, icon; int[] team; int tile, unit, lost; }
    final ArrayList<Told> told = new ArrayList<Told>();
    private void tell(String t, String icon, int[] team, int tile, int unit, int lost) {
        if (phase != RIVALS || demo || lesson != null) return;
        Told q = null;
        for (Told o : told) if (unit >= 0 && o.unit == unit) q = o;
        if (q == null) told.add(q = new Told());
        q.lost += lost;
        q.t = lost > 0 ? t + q.lost : t; q.icon = icon; q.team = team; q.tile = tile; q.unit = unit;
    }
    void banner(String t, String icon, int owner, boolean bad) {
        if (lesson != null || demo) return;
        Banner b = new Banner();
        b.t = t; b.icon = icon; b.team = Say.team(w, owner); b.bad = bad;
        banners.add(b);
        if (banners.size() == 1) bannerAge = 0;
        dirty = true;
    }
    /** Ends of cord burst from a tile. */
    private void burst(int tile, int n, int a, int b, float strength) {
        if (!see(tile)) return;
        for (int i = 0; i < n; i++) { double q = i * 2.399 + tile; float v = (110 + 47 * (i * 7 % 5)) * strength; bits.add(new float[]{mx(tile), my(tile) - 45, (float) Math.cos(q) * v, (float) Math.sin(q) * v - 170 * strength, 0, 0.55f + 0.07f * (i % 5), a, b, 16 + 5 * (i % 4)}); }
    }
    String people(int o) { return "The " + Say.PEOPLE[w.p[o].people]; }
    String town(int k) { World.Town t = w.towns.get(k); String[] l = Say.TOWN[w.p[t.first].people]; int n = 0; for (int i = 0; i < k; i++) if (w.towns.get(i).first == t.first) n++; return l[(int) ((n + plan.seed) % l.length)] + (n >= l.length ? " " + (n / l.length + 1) : ""); }
    static String head(World w, int o) { return "head_" + Say.FOLKNAME[w.p[o].people]; }
    private String head(int o) { return head(w, o); }

    private void begin(int[] n) {
        int k = n[0], o = n[1];
        boolean me = o == 0;
        switch (k) {
            case World.N_SEEN:
                if (!me || demo) break;
                field.shown[n[2]] = 0.001f;
                opening.add(new float[]{n[2], -0.035f * (opening.size() % 14)});
                if (opening.size() == 1) app.sound(Sfx.OPEN, 0.9f + 0.05f * (n[2] % 5));
                break;
            case World.N_NEW: { World.Unit u = w.byId(n[2]); if (u != null && !pieces.containsKey(u.id)) { Piece p = piece(u); p.wound = 0.01f; p.x = mx(n[3]); p.y = my(n[3]); } if (me) app.sound(Sfx.SOLDIER, 1); break; }
            case World.N_MOVE: {
                Piece p = pieces.get(n[2]);
                if (p != null && w.x(n[4]) != w.x(n[3])) p.flip = w.x(n[4]) < w.x(n[3]);
                if (see(n[4])) app.sound(w.wet(n[4]) ? Sfx.SPLASH : p != null && (p.kind == RIDER || p.kind == LANCER) ? Sfx.HOOF : Sfx.STEP, 0.95f + 0.1f * (n[4] % 3));
                if (!me && phase == RIVALS && see(n[4]) && w.owner(n[4]) == 0 && w.real(o) && w.war(0, o)) show(n[4]);
                break;
            }
            case World.N_HIT: {
                Piece a = pieces.get(n[1]), b = pieces.get(n[2]);
                if (a != null && w.x(n[5]) != w.x(n[6])) { a.flip = w.x(n[6]) < w.x(n[5]); if (b != null) b.flip = !a.flip; }
                if (phase == RIVALS && see(n[6]) && b != null && b.owner == 0) show(n[6]);
                if (b != null && b.owner == 0) tell("Your " + Say.SOLDIER[b.kind].toLowerCase() + " was hit: -", a != null && a.owner >= 0 && a.owner < w.players ? head(a.owner) : "moth0", a != null && a.owner >= 0 && a.owner < w.players ? Say.team(w, a.owner) : null, n[6], b.id, n[3]);
                break;
            }
            case World.N_WEAVE: if (me) app.sound(Sfx.WEAVE, 0.85f + 0.07f * Math.min(8, n[4])); break;
            case World.N_DONE: {
                field.stale();
                if (see(n[2]) && n[3] != ROAD && n[3] < UNIT) fresh.put(n[2], new float[]{0});
                if (!me) break;
                if (n[3] >= UNIT) break;
                app.sound(n[3] == ROAD ? Sfx.WEAVE : Sfx.DONE, 1);
                if (n[3] == ROAD) break;
                burst(n[2], 10, Look.TEAM[w.p[0].people][0], Look.TEAM[w.p[0].people][1], 1);
                int[] g = Say.gain(w, n[2], n[3]);
                for (int i = 0; i < 4; i++) if (g[i] > 0) note("+" + g[i], new String[]{"food", "thread", "idea", "star"}[i], n[2], 0xFFF2CC);
                break;
            }
            case World.N_LEARNED: if (me) { app.sound(Sfx.LEARN, 1); banner(Say.LEARN[n[2]] + " invented!", Say.LEARN_ICON[n[2]], -1, false); bump = 1; } break;
            case World.N_AGE: banner(me ? "You enter " + Say.AGE[n[2]] + (n[3] == 1 ? ": first! +2" : "") : people(o) + (n[3] == 1 ? " are first in " : " enter ") + Say.AGE[n[2]], me ? "star" : head(o), o, false); break;
            case World.N_FOUND: field.stale(); if (see(n[2])) fresh.put(n[2], new float[]{0}); if (me) { app.sound(Sfx.TOWN, 1); burst(n[2], 16, 0xFFF6DC, Look.TEAM[w.p[0].people][1], 1.2f); banner(town(n[3]) + " is founded!", "town1", 0, false); note("+" + w.towns.get(n[3]).size, "star", n[2], 0xFFF2CC); } else if (see(n[2])) banner(people(o) + " found a town", head(o), o, false); break;
            case World.N_GROW: field.stale(); if (see(w.towns.get(n[2]).at)) fresh.put(w.towns.get(n[2]).at, new float[]{0}); if (me) { app.sound(Sfx.GROW, 0.9f + 0.04f * n[3]); note("+1", "star", w.towns.get(n[2]).at, 0xFFF2CC); burst(w.towns.get(n[2]).at, 8, 0xF6B828, 0xFFE48A, 1); } break;
            case World.N_TAKEN: if (n[3] == 0) tell("You lost " + town(n[2]), head(o), Say.team(w, o), w.towns.get(n[2]).at, -1, 0); field.stale(); show(w.towns.get(n[2]).at); shake = 1; app.sound(n[3] == 0 ? Sfx.LOSS : Sfx.TOWN, 1); burst(w.towns.get(n[2]).at, 22, Look.TEAM[w.p[n[3]].people][0], Look.TEAM[w.p[o].people][0], 1.5f); banner(me ? "You take " + town(n[2]) + "!" : people(o) + " take " + town(n[2]), me ? "sword" : head(o), o, n[3] == 0); break;
            case World.N_FIND: if (me) { app.sound(Sfx.FIND, 1); burst(n[2], 12, 0xF08030, 0xFFC070, 1); banner(n[3] == BALE ? "A bale of threads!" : n[3] == BOOK ? "An old book: ideas!" : n[3] == MAP ? "An old map shows the way" : "A traveller joins you", Say.ITEM_ICON[n[3]], -1, false); } break;
            case World.N_THREADS:
                if (me && n[2] >= 0) { if (n[3] > 0) note("+" + n[3], "thread", n[2], 0xFFF2CC); }
                else if (me && w.turn > 1) for (World.Town t : w.towns) if (t.owner == 0 && t.gThreads > 0 && flyers.size() < 14) flyers.add(new float[]{mx(t.at), my(t.at) - 40, -0.05f * flyers.size(), 0});
                break;
            case World.N_MOOD:
                if (n[2] == 0 && n[4] != World.Y_TIME && (n[3] < 0 || n[5] >= 1 || w.war(0, o))) {
                    boolean war = w.war(0, o);
                    banner(war ? people(o) + " are at war with you" : people(o) + ": " + Say.MOOD[n[5] + 3].toLowerCase(), head(o), o, n[3] < 0);
                    app.sound(war ? Sfx.CROSS : n[3] < 0 ? Sfx.CROSS : Sfx.FRIEND, 1);
                }
                break;
            case World.N_HONOUR:
                if (w.turn < 2 && w.now == 0) break;
                if (me) { banner(Say.HONOUR[n[2]] + ": +2 stars", Say.HONOUR_ICON[n[2]], 0, false); app.sound(Sfx.GROW, 1.1f); }
                else if (n[3] == 0) banner((o < 0 ? "Honour lost: " : people(o) + " take: ") + Say.HONOUR[n[2]].toLowerCase(), Say.HONOUR_ICON[n[2]], -1, true);
                break;
            case World.N_WONDER: field.stale(); if (see(n[3])) fresh.put(n[3], new float[]{-0.3f}); app.sound(Sfx.WONDER, 1); banner(me ? "You finish the " + Say.WONDER_NAME[n[2]] + "!" : people(o) + " finish the " + Say.WONDER_NAME[n[2]], "wonder" + n[2], -1, !me); if (me) { burst(n[3], 26, 0xF6B828, 0xFFF0A0, 1.7f); shake = 0.5f; } break;
            case World.N_LOST: if (me) banner("Too late! Your " + n[3] + " threads come back", "thread", -1, true); break;
            case World.N_OUT: banner(me ? "Your last town is gone" : people(o) + " are out of the game", me ? "cross" : head(o), o, true); break;
            case World.N_MEET: { int other = me ? n[2] : n[2] == 0 ? o : -1; if (other > 0) { banner("You meet the " + Say.PEOPLE[w.p[other].people], head(other), other, false); app.sound(Sfx.FRIEND, 1); } break; }
            case World.N_FREE: field.stale(); break;
            case World.N_LAST: if (n[2] == 1) { banner("You call the last turn!", "star", -1, false); app.sound(Sfx.HORN, 1); break; } banner((me ? "You reach " : people(o) + " reach ") + w.goal + " stars: one last turn!", "star", -1, !me); app.sound(Sfx.HORN, 1); break;
            case World.N_EATEN: field.stale(); if (me) { tell("A moth ate your " + Say.WORK[n[3]].toLowerCase(), "moth0", null, n[2], -1, 0); banner("A moth ate your " + Say.WORK[n[3]].toLowerCase(), "moth0", -1, true); show(n[2]); app.sound(Sfx.GONE, 0.8f); burst(n[2], 12, 0x9A8C7C, 0xE6DAC4, 1); } break;
            case World.N_FAIR: banner(me ? Say.FAIR[n[2]] + ": you win! +" + n[3] : o < 0 ? Say.FAIR[n[2]] + ": a draw, +" + n[3] + " each" : people(o) + " win the " + Say.FAIR[n[2]].toLowerCase(), me || o < 0 ? "fair" : head(o), o, false); app.sound(me ? Sfx.WONDER : Sfx.HORN, 1); break;
            case World.N_FOLK: field.stale(); if (me) { World.Folk f = w.folkAt(n[2]); banner((f == null ? "The folk" : Say.FOLK[f.name % Say.FOLK.length] + "'s folk") + " are your friends: +1", "head_folk", -1, false); app.sound(Sfx.FRIEND, 1.2f); burst(n[2], 14, 0xF2D27A, 0xF25C8A, 1.1f); note("+1", "star", n[2], 0xFFF2CC); } else if (see(n[2])) banner(people(o) + " befriend small folk you know", head(o), o, true); break;
            case World.N_DEAL: if (me || n[2] == 0) { int other = me ? n[2] : o; banner(n[3] == O_PEACE ? "Peace with the " + Say.PEOPLE[w.p[other].people] : n[3] == O_SWAP ? "Dyes swapped" : n[3] == O_ALLY ? "Allies: the " + Say.PEOPLE[w.p[other].people] : n[3] == O_DEMAND ? "You gave in" : "A deal is a deal", "deal", -1, false); app.sound(Sfx.FRIEND, 1); } break;
            case World.N_BRAID: { Piece p = pieces.get(n[2]); if (p != null) p.hop = 1; if (me) { note("Veteran!", null, n[3], 0xFFE48A); app.sound(Sfx.GROW, 1.2f); } break; }
            case World.N_DYE: if (me && n[3] == 1) banner(Say.DYE_NAME[n[2]] + " dye: " + Say.DYE_DOES[n[2]], "hank" + n[2], -1, false); break;
            case World.N_OPEN: banner("The " + Say.WONDER_NAME[n[1]] + " can be begun now", "wonder" + n[1], -1, false); app.sound(Sfx.FIND, 1); break;
            case World.N_SWARM: banner(n[1] > 0 ? "Next turn moths come. Guard your works!" : "Moths! Beat them for threads", "moth0", -1, true); app.sound(n[1] > 0 ? Sfx.CAT : Sfx.HORN, n[1] > 0 ? 0.8f : 0.85f); break;
            case World.N_TRAIN: { Piece p = pieces.get(n[2]); if (p != null) p.hop = 1; if (me) { note(Say.SOLDIER[n[4]] + "!", null, n[3], 0xFFE48A); app.sound(Sfx.SOLDIER, 1.1f); } break; }
            case World.N_ROUND: break;
            default:
        }
    }

    private void during(Act q, float k) {
        int[] n = q.n;
        if (n[0] == World.N_MOVE || n[0] == World.N_PUSH) {
            Piece p = pieces.get(n[2]);
            if (p == null) return;
            float e = k * k * (3 - 2 * k), x0 = mx(n[3]), y0 = my(n[3]), x1 = mx(n[4]), y1 = my(n[4]);
            p.x = x0 + (x1 - x0) * e;
            p.y = y0 + (y1 - y0) * e;
            if (n[0] == World.N_MOVE) { p.stride = 1; p.lean = (float) Math.sin(k * Math.PI) * 0.10f; }
        } else if (n[0] == World.N_HIT) {
            Piece a = pieces.get(n[1]), b = pieces.get(n[2]);
            float x0 = mx(n[5]), y0 = my(n[5]), x1 = mx(n[6]), y1 = my(n[6]);
            // Back a little, then forward with all its weight.
            float go = k < 0.22f ? -0.16f * (float) Math.sin(k / 0.22f * Math.PI / 2) : k < 0.40f ? -0.16f + 0.78f * (k - 0.22f) / 0.18f : 0.62f * (1 - (k - 0.40f) / 0.60f);
            boolean shot = a != null && w.far(n[5], n[6]) > 1;
            if (a != null && !shot) { a.x = x0 + (x1 - x0) * go; a.y = y0 + (y1 - y0) * go; a.lean = go * 0.32f; a.stride = 0.5f; }
            else if (a != null) a.lean = k < 0.35f ? -0.12f * k / 0.35f : 0.06f * (1 - k);
            if (b != null && k >= 0.40f) { float m = (float) Math.sin(Math.min(1, (k - 0.40f) / 0.40f) * Math.PI) * 0.20f; b.x = x1 + (x1 - x0) * m; b.y = y1 + (y1 - y0) * m; b.lean = m * 1.1f; }
            if (k >= 0.40f && !q.struck) { q.struck = true; blow(n, a, b, true); }
        }
    }
    private void blow(int[] n, Piece a, Piece b, boolean seen) {
        if (b != null) { b.hearts -= n[3]; b.red = 1; }
        if (a != null) { a.hearts -= n[4]; if (n[4] > 0) a.red = 1; }
        if (!seen) return;
        note("-" + n[3], "heart", n[6], 0xFFD0C0);
        if (n[4] > 0) note("-" + n[4], "heart", n[5], 0xFFD0C0);
        if (n[7] > 0) note("Together +" + n[7], null, n[6], 0xFFF2CC);
        if (n[8] > 0) note(w.townAt(n[6]) >= 0 ? "Town -" + n[8] : w.work[n[6]] == FORT ? "Fort -" + n[8] : "Shelter -" + n[8], null, n[6], 0xD8E6EE);
        int[] c = b == null ? null : Say.team(w, b.owner);
        burst(n[6], 5 + n[3] * 2, c == null ? 0x9A8C7C : c[0], c == null ? 0xE6DAC4 : c[1], 0.8f + 0.12f * n[3]);
        shake = Math.max(shake, 0.12f * n[3]);
        app.sound(a != null && (a.kind == ARCHER || a.kind == LONGBOW) ? Sfx.ARROW : a != null && (a.kind == ELEPHANT || a.kind == CATAPULT || a.kind == BEAST) ? Sfx.STOMP : Sfx.HIT, 0.92f + 0.05f * (n[6] % 4));
        app.tick(0.5f);
    }

    private void finish(Act q) {
        int[] n = q.n;
        switch (n[0]) {
            case World.N_PUSH:
            case World.N_MOVE: { Piece p = pieces.get(n[2]); if (p != null) { p.x = mx(n[4]); p.y = my(n[4]); p.lean = 0; } break; }
            case World.N_HIT: {
                Piece a = pieces.get(n[1]), b = pieces.get(n[2]);
                if (!q.struck) blow(n, a, b, false);
                if (a != null) { a.x = mx(n[5]); a.y = my(n[5]); a.lean = 0; }
                if (b != null) { b.x = mx(n[6]); b.y = my(n[6]); b.lean = 0; }
                break;
            }
            case World.N_STONE: { Piece p = pieces.get(n[3]); if (p != null) { p.hearts -= n[5]; p.red = 1; } note("Stones -" + n[5], "heart", n[4], 0xFFD0C0); if (see(n[4])) app.sound(Sfx.HIT, 1.3f); break; }
            case World.N_GONE: {
                Piece p = pieces.get(n[2]);
                if (p == null) break;
                if (n[1] == 0 && phase == RIVALS && n[4] > 0 && p.kind != FOUNDER) banner((n[4] < w.players ? people(n[4]) + " beat" : "A moth beat") + " your " + Say.SOLDIER[p.kind].toLowerCase(), n[4] < w.players ? head(n[4]) : "moth0", n[4], true);
                if (n[1] == 0 && n[4] >= 0 && n[4] != 0) tell((p.kind == ARCHER || p.kind == ELEPHANT ? "You lost an " : "You lost a ") + Say.SOLDIER[p.kind].toLowerCase(), n[4] < w.players ? head(n[4]) : "moth0", n[4] < w.players ? Say.team(w, n[4]) : null, n[3], p.id, 0);
                p.going = true;
                if (p.wound > 1) p.wound = 1;
                if (see(n[3]) && n[4] >= 0) { app.sound(Sfx.GONE, 1); }
                break;
            }
            default:
        }
    }

    // ---- The rivals ----------------------------------------------------------------------------------------------------------------------------

    private int steps;
    private void rivals() {
        long t0 = System.nanoTime();
        while (System.nanoTime() - t0 < 6000000L) {
            if (w.winner >= 0 && lesson != null) { phase = PLAY; lesson.finished(this, w.winner == 0); return; }
            if (w.winner >= 0 && demo) { listen(); phase = OVER; return; }
            if (w.winner >= 0) { listen(); gains(); phase = LAST; since = 0; dirty = true; return; }
            if (w.now == 0 && !demo) { mineAgain(); return; }
            boolean more = steps++ < 400 && minds[w.now].step(w);
            if (!more) { steps = 0; w.end(); }
            boolean show = false;
            for (int[] n : w.news) if (length(n) > 0) show = true;
            listen();
            if (show) return;
        }
    }

    /** The person's turn begins: those who were sent somewhere walk on. */
    private void mineAgain() {
        phase = PLAY;
        since = 0;
        dirty = true;
        for (World.Unit u : w.units) { Piece p = pieces.get(u.id); if (p != null) p.hearts = u.hearts; }
        past.clear();
        hurry = 1;
        // Whatever is known lies there, however it came to be known.
        for (int i = 0; i < field.shown.length; i++) if (w.p[0].seen[i] && field.shown[i] <= 0) { field.shown[i] = 0.001f; opening.add(new float[]{i, 0}); }
        gains();
        app.sound(Sfx.TURN, 1);
        for (World.Unit u : new ArrayList<World.Unit>(w.units)) if (u.owner == 0) w.onward(u);
        listen();
        app.store();
    }

    private void last() {
        if (!banners.isEmpty() && since < 4) return;
        if (!field.open) {
            field.open = true; page = NONE; drop(); banners.clear(); notes.clear(); since = 0;
            float room = app.h - (ui.top + ui.bottom + After.TALL + 34) * ui.s, k = Math.min(app.w / (w.w * T + 160f), room / (w.h * T + 200f));
            glideTo(w.w * T / 2f, w.h * T / 2f + (app.h / 2f - ui.top * ui.s - 14 * ui.s - room / 2) / k, k);
            for (int i = 0; i < field.shown.length; i++) if (!w.p[0].seen[i]) { field.shown[i] = 0.001f; opening.add(new float[]{i, -0.5f - 1.3f * w.y(i) / w.h - 0.01f * (i % 7)}); }
            app.sound(Sfx.OPEN, 0.7f);
        }
        if (opening.isEmpty() && since > 1.6f) { phase = OVER; since = 0; dirty = true; app.over(this); }
    }

    // ---- Camera -----------------------------------------------------------------------------------------------------------------------------------

    /** Pixels a unit at which the whole world fits. */
    float whole() { return Math.min(app.w / (w.w * T + 130f), app.h * 0.80f / (w.h * T + 100f)); }
    void glideTo(float x, float y, float zoom) { gx = x; gy = y; gz = zoom; glide = true; vx = vy = 0; }
    /** Moves the view if a tile cannot be seen well. */
    void show(int i) { show(i, new ArrayList<Integer>()); }
    /** Moves the view so that a tile and others that matter with it are all seen well, clear of what lies over the map. */
    void show(int i, List<Integer> also) {
        if (demo) return;
        // Where the view is going counts, not where it still is.
        float vx = glide ? gx : cx, vy = glide ? gy : cy, vz = glide ? gz : z;
        float left = (w.x(i) + 0.5f) * T, right = left, top = (w.y(i) + 0.5f) * T, low = top;
        for (int j : also) { left = Math.min(left, (w.x(j) + 0.5f) * T); right = Math.max(right, (w.x(j) + 0.5f) * T); top = Math.min(top, (w.y(j) + 0.5f) * T); low = Math.max(low, (w.y(j) + 0.5f) * T); }
        float head = (ui.top + 78) * ui.s, foot = app.h * 0.62f;
        boolean near = vz >= near() * 0.6f, in = app.w / 2f + (left - vx) * vz > T * vz * 0.8f && app.w / 2f + (right - vx) * vz < app.w - T * vz * 0.8f && app.h / 2f + (top - vy) * vz > head + T * vz * 0.5f && app.h / 2f + (low - vy) * vz < foot;
        if (near && in) return;
        float to = Math.max(vz, near() * 0.7f);
        to = Math.min(to, Math.max(near() * 0.6f, Math.min(app.w / (right - left + T * 1.8f), (foot - head) / (low - top + T * 1.2f))));
        glideTo((left + right) / 2, (top + low) / 2 + (app.h / 2f - (head + foot) / 2) / to, to);
    }
    /** The whole world, or back to where the finger points. */
    private void overview(float x, float y) {
        if (z < whole() * 1.25f) glideTo(x, y, near()); else glideTo(w.w * T / 2f, w.h * T / 2f + app.h * 0.03f / whole(), whole());
    }
    private void camera(float dt) {
        if (glide) {
            float k = 1 - (float) Math.exp(-dt * 8);
            cx += (gx - cx) * k; cy += (gy - cy) * k; z += (gz - z) * k;
            if (Math.abs(gx - cx) + Math.abs(gy - cy) < 1 && Math.abs(gz - z) < 0.003f) glide = false;
        } else if (fingers == 0) {
            cx += vx * dt; cy += vy * dt;
            float k = (float) Math.exp(-dt * 5);
            vx *= k; vy *= k;
        }
        if (phase == LAST || phase == OVER) return;
        if (demo) { float a = clock * 0.045f; glide = false; vx = vy = 0; cx += ((0.5f + 0.32f * (float) Math.sin(a)) * w.w * T - cx) * dt * 0.10f; cy += ((0.5f + 0.32f * (float) Math.cos(a * 0.7f)) * w.h * T - cy) * dt * 0.10f; }
        float hw = app.w / 2f / z, hh = app.h / 2f / z, up = (ui.top + 60) * ui.s / z, down = app.h * 0.27f / z;
        cx = clamp(cx, hw - 60, w.w * T - hw + 60);
        cy = clamp(cy, hh - up - 60, w.h * T - hh + down);
    }
    private static float clamp(float v, float a, float b) { return a > b ? (a + b) / 2 : Math.max(a, Math.min(b, v)); }

    // ---- Fingers -----------------------------------------------------------------------------------------------------------------------------------------

    private int fingers;
    private final float[] fx = new float[2], fy = new float[2];
    private final int[] fid = {-1, -1};
    private float moved, downAt, lastT, plucked;
    private boolean pinched;

    public void touch(int what, int id, float x, float y, float t) {
        if (what == App.DOWN) {
            hurry = phase == RIVALS ? 4 : 1;
            if (fingers == 0) {
                String b = ui.at(x, y);
                if (b != null) { ui.pressed = b; dirty = true; app.sound(Sfx.TAP, 1); return; }
                if (page != NONE) return;
                moved = 0; downAt = t; pinched = false; plucked = 0;
                vx = vy = 0;
            }
            if (fingers < 2) { fid[fingers] = id; fx[fingers] = x; fy[fingers] = y; fingers++; if (fingers == 2) pinched = true; }
            glide = false;
            lastT = t;
            return;
        }
        int k = fid[0] == id && fingers > 0 ? 0 : fid[1] == id && fingers > 1 ? 1 : -1;
        if (what == App.MOVE) {
            if (k < 0) { if (ui.pressed != null && !ui.pressed.equals(ui.at(x, y))) { ui.pressed = null; dirty = true; } return; }
            float dx = x - fx[k], dy = y - fy[k];
            if (fingers == 2) {
                float ox = fx[1 - k], oy = fy[1 - k], before = (float) Math.hypot(fx[k] - ox, fy[k] - oy), after = (float) Math.hypot(x - ox, y - oy);
                float mx = (x + ox) / 2, my = (y + oy) / 2, kx = cx + (mx - app.w / 2f) / z, ky = cy + (my - app.h / 2f) / z;
                if (before > 10 && phase != LAST) { z = clamp(z * after / before, whole() * 0.96f, near() * 1.7f); cx = kx - (mx - app.w / 2f) / z; cy = ky - (my - app.h / 2f) / z; }
                cx -= dx / 2 / z; cy -= dy / 2 / z;
            } else {
                moved += Math.abs(dx) + Math.abs(dy);
                if (moved > 4 * ui.s) {
                    cx -= dx / z; cy -= dy / z;
                    float d = Math.max(0.004f, t - lastT);
                    vx = vx * 0.6f - dx / z / d * 0.4f; vy = vy * 0.6f - dy / z / d * 0.4f;
                }
            }
            fx[k] = x; fy[k] = y;
            lastT = t;
            return;
        }
        if (k < 0) {
            String b = ui.pressed;
            ui.pressed = null; dirty = true;
            if (what == App.UP && b != null && b.equals(ui.at(x, y))) press(b);
            return;
        }
        if (k == 0) { fid[0] = fid[1]; fx[0] = fx[1]; fy[0] = fy[1]; }
        fingers--;
        if (t - lastT > 0.08f) vx = vy = 0;
        if (what == App.UP && fingers == 0 && !pinched && moved <= 4 * ui.s && t - downAt < 0.6f) {
            if (phase == OVER) return;
            float wx = cx + (x - app.w / 2f) / z, wy = cy + (y - app.h / 2f) / z;
            int tx = (int) Math.floor(wx / T), ty = (int) Math.floor(wy / T);
            if (z < near() * 0.42f) { if (z < whole() * 1.25f || tx >= 0 && ty >= 0 && tx < w.w && ty < w.h) glideTo(wx, wy, near()); return; }
            if (tx >= 0 && ty >= 0 && tx < w.w && ty < w.h) tap(ty * w.w + tx, wx, wy); else drop();
        }
    }

    // ---- What a tap means ----------------------------------------------------------------------------------------------------------------------------------

    public void drop() { soldier = tile = kind = aim = -1; reach = null; from = null; spots = new int[0]; sites.clear(); dirty = true; }

    /** Lets everything that is still moving arrive at once. */
    void settle() { for (int i = 0; i < 400 && busy(); i++) play(10); }

    public void tap(int i) { tap(i, mx(i), my(i)); }
    private void tap(int i, float x, float y) {
        if (!mine() || page != NONE) return;
        settle();
        // What the cat said was about something else.
        if (cat != null && i != point && i != tile) { cat = null; point = -1; dirty = true; }
        if (lesson != null && !lesson.free()) return;
        if (!see(i)) { field.pluck(x, y, 1); app.sound(Sfx.STRING, (float) Math.pow(2, new int[]{0, 2, 4, 7, 9}[i % w.w % 5] / 12.0 + (i / w.w % 2 == 0 ? 0 : 1))); }
        World.Unit u = soldier >= 0 ? w.byId(soldier) : null, v = w.unit(i);
        if (u != null && u.owner == 0) {
            if (v != null && v.owner != 0 && see(i) && w.mayHit(u, v) && !(v.kind == HUT && aim != i)) {
                // Somebody at peace with us is only struck after a second tap.
                if (aim == i || w.war(0, v.owner)) { aim = i; strike(); } else { aim = i; dirty = true; app.sound(Sfx.TAP, 1.2f); }
                return;
            }
            if (from != null && v != null && see(i) && from.containsKey(v.id)) { advance(u, v, from.get(v.id)); return; }
            if (reach != null && reach[i] > 0) { walk(u, i); return; }
            if (i == u.at) { int at = i; drop(); if (w.townAt(i) >= 0 || !choices(at).isEmpty()) pick(i); return; }
            // Too far for today: it goes there by itself, turn after turn.
            if (v == null && see(i) && !u.moved && reach != null && STEPS[u.kind] > 0 && w.townAt(i) < 0 && w.owner(i) != 0 && w.stepTo(u, i) >= 0 && w.toward(u, i)[u.at] < 9999) { remember(); u.goal = i; u.duty = 0; w.onward(u); listen(); drop(); after(); return; }
        }
        for (int s : spots) if (s == i && kind >= 0) { weave(i, kind); return; }
        aim = -1;
        if (!see(i)) { drop(); return; }
        boolean ready = v != null && v.owner == 0 && (!v.moved && !v.acted || !v.acted && target(v));
        if (v != null && (v.owner != 0 || ready || w.townAt(i) < 0) && soldier != v.id && tile != i) choose(v); else pick(i);
        app.sound(Sfx.TAP, 1);
    }
    /** Whether a soldier has somebody to strike from where it stands. */
    boolean target(World.Unit u) { for (World.Unit v : w.units) if (v.owner != u.owner && w.war(u.owner, v.owner) && w.mayHit(u, v)) return true; return false; }

    public void choose(World.Unit u) { drop(); soldier = u.id; if (u.owner == 0) { reach = w.walk(u); from = approaches(u); } if (u.owner == 0 && u.kind == FOUNDER && lesson == null) places(u); show(u.at, u.owner == 0 ? targets(u) : new ArrayList<Integer>()); }
    /** Where the enemies stand that a soldier can strike this turn. */
    private List<Integer> targets(World.Unit u) {
        List<Integer> l = new ArrayList<Integer>();
        for (World.Unit v : w.units) if (v.owner != 0 && see(v.at) && w.war(0, v.owner) && v.kind != HUT && (from != null && from.containsKey(v.id) || w.mayHit(u, v))) l.add(v.at);
        return l;
    }
    /** Enemies that can be struck this turn after a walk, each with the tile to strike from: one tap does both. */
    public java.util.HashMap<Integer, Integer> from;
    private java.util.HashMap<Integer, Integer> approaches(World.Unit u) {
        java.util.HashMap<Integer, Integer> m = new java.util.HashMap<Integer, Integer>();
        if (u.moved || u.acted || HIT[u.kind] == 0) return m;
        for (World.Unit v : w.units) {
            if (v.owner == 0 || !see(v.at) || !w.war(0, v.owner) || v.kind == HUT || w.mayHit(u, v)) continue;
            int best = -1, r = 3;
            float most = -1e9f;
            for (int y = Math.max(0, w.y(v.at) - r); y <= Math.min(w.h - 1, w.y(v.at) + r); y++) for (int x = Math.max(0, w.x(v.at) - r); x <= Math.min(w.w - 1, w.x(v.at) + r); x++) {
                int i = y * w.w + x;
                if (reach[i] <= 0 || !w.mayHit(u, v, i)) continue;
                int[] c = w.clash(u, v, i);
                float s = Math.min(c[0], v.hearts) * 3 - c[1] * 2 + w.far(i, v.at) * 0.5f + (w.land[i] == HILL || w.land[i] == FOREST ? 0.4f : 0) - w.far(i, u.at) * 0.1f - (w.item[i] == 0 && w.work[i] > 0 && w.owner(i) == 0 ? 0 : 0.05f);
                if (s > most) { most = s; best = i; }
            }
            if (best >= 0) m.put(v.id, best);
        }
        return m;
    }
    private void advance(World.Unit u, World.Unit v, int at) {
        remember();
        int seen = w.p[0].seenCount;
        u.goal = -1; u.duty = 0;
        w.move(u, at);
        listen();
        if (w.p[0].seenCount != seen) past.clear();
        reach = null; from = null;
        if (w.byId(u.id) != null && w.byId(v.id) != null && !u.acted && w.mayHit(u, v)) { soldier = u.id; aim = v.at; strike(); return; }
        drop();
        after();
    }
    /** Up to three good places for a town, for the founder that is chosen. */
    final ArrayList<Integer> sites = new ArrayList<Integer>();
    private void places(World.Unit u) {
        float[] v = new float[w.land.length];
        for (int i = 0; i < v.length; i++) {
            v[i] = -99;
            int f = w.far(i, u.at);
            if (f > 9 || !see(i) || w.wet(i) || w.land[i] == HILL || !w.mayFound(0, i)) continue;
            v[i] = (w.item[i] == SPRING ? 4 : w.item[i] != 0 ? -1 : 0) - f * 0.8f;
            for (int d = 0; d < 8; d++) { int j = w.next(i, d); if (j < 0) v[i] -= 1; else if (see(j)) v[i] += w.item[j] >= DYE ? 2.5f : w.item[j] > 0 ? 1.5f : w.land[j] == HILL ? -0.2f : 0.2f; }
        }
        for (int n = 0; n < 3; n++) {
            int b = -1;
            for (int i = 0; i < v.length; i++) if (v[i] > -20 && (b < 0 || v[i] > v[b])) b = i;
            if (b < 0) return;
            sites.add(b);
            for (int i = 0; i < v.length; i++) if (w.far(i, b) < 3) v[i] = -99;
        }
    }
    public void pick(int i) {
        drop();
        tile = i;
        if (w.of[i] >= 0 && w.owner(i) == 0 && w.townAt(i) < 0 && w.unit(i) == null && w.work[i] == 0 || w.townAt(i) >= 0 && w.owner(i) == 0) {
            ArrayList<Integer> c = choices(i);
            if (w.townAt(i) < 0 && !c.isEmpty()) {
                kind = c.get(0);
                // What takes from its neighbours comes first where it has some.
                for (int k : c) if (k > PLOT && k < WORKS && k <= SCHOOL) { int[] b = w.brings(0, i, k); if (kind == PLOT && b[0] + b[1] + b[2] > 1) kind = k; }
            }
            if (w.plan[i] != 0 && c.contains((int) w.plan[i])) kind = w.plan[i];
        } else if (w.owner(i) != 0 && w.unit(i) == null && w.may(0, i, ROAD)) kind = ROAD;
        show(i);
    }

    private void remember() { past.add(w.copy()); if (past.size() > 20) past.remove(0); }

    private void walk(World.Unit u, int to) {
        remember();
        int seen = w.p[0].seenCount;
        u.goal = -1; u.duty = 0;
        w.move(u, to);
        listen();
        if (w.p[0].seenCount != seen) past.clear();
        aim = -1;
        reach = null; from = null;
        if (w.byId(u.id) == null || u.acted || !target(u) && !(u.kind == FOUNDER && w.mayFound(0, u.at))) drop(); else choose(u);
        after();
    }
    private void strike() {
        World.Unit u = w.byId(soldier), v = w.unit(aim);
        if (u == null || v == null) return;
        w.strike(u, v);
        listen();
        past.clear();
        drop();
        if (w.byId(u.id) != null && !u.acted && u.hearts > 0 && target(u)) choose(u);
        after();
    }
    /** After anything the person has done. */
    void after() { dirty = true; cat = null; point = -1; since = 0; if (lesson == null) app.store(); }

    private static final int[] WORK_ORDER = {ORCHARD, PASTURE, NETS, FIELD, LODGE, QUARRY, PEARLS, DYEWORKS, PLOT, MILL, SPINNERY, SAWMILL, SMITHY, MARKET, SCHOOL, HARBOUR, GARDEN, THEATRE, MONUMENT, FORT},
        TOWN_ORDER = {UNIT + FOUNDER, UNIT + SCOUT, UNIT + SPEAR, UNIT + ARCHER, UNIT + SHIELD, UNIT + RIDER, UNIT + SWORD, UNIT + LONGBOW, UNIT + LANCER, UNIT + CATAPULT, UNIT + ELEPHANT, UNIT + MENDER, UNIT + SHIP, UNIT + WARSHIP, FEAST, WALL, FESTIVAL};
    /** Everything that can be woven now: on a tile, or, for a town, anywhere in its land. */
    public ArrayList<Integer> choices(int i) {
        ArrayList<Integer> l = new ArrayList<Integer>();
        if (!mine() || i < 0) return l;
        int t = w.townAt(i);
        if (t >= 0 && w.owner(i) == 0) {
            for (int k : TOWN_ORDER) if (w.may(0, i, k)) l.add(k);
            for (int k : WORK_ORDER) if (places(t, k).length > 0) l.add(k);
            if (places(t, RICH).length > 0) l.add(RICH);
            for (int k : w.wonders) if (places(t, WONDER + k).length > 0) l.add(WONDER + k);
            return l;
        }
        for (int k : WORK_ORDER) if (w.may(0, i, k)) l.add(k);
        for (int k : w.wonders) if (w.may(0, i, WONDER + k)) l.add(WONDER + k);
        if (w.may(0, i, RICH)) l.add(RICH);
        if (w.may(0, i, ROAD)) l.add(ROAD);
        return l;
    }
    int[] places(int town, int kind) {
        int[] o = new int[64];
        int n = 0, a = w.towns.get(town).at;
        for (int y = Math.max(0, w.y(a) - 3); y <= Math.min(w.h - 1, w.y(a) + 3); y++) for (int x = Math.max(0, w.x(a) - 3); x <= Math.min(w.w - 1, w.x(a) + 3); x++) { int i = y * w.w + x; if (w.of[i] == town && w.townAt(i) < 0 && w.may(0, i, kind)) o[n++] = i; }
        return java.util.Arrays.copyOf(o, n);
    }

    /** Something grows here that the person cannot use yet: the invention it needs, or -1. */
    int missing(int i) { int k = World.workOf(w.item[i]); return k > 0 && w.work[i] == 0 && w.owner(i) == 0 && !w.p[0].knows(WORK_NEEDS[k]) ? WORK_NEEDS[k] : -1; }

    private void weave(int i, int k) {
        if (!mine() || i < 0 || k < 0) return;
        settle();
        remember();
        int in = w.weave(0, i, k);
        if (in == 0) { past.remove(past.size() - 1); no(); return; }
        boolean done = w.plan[i] != k;
        listen();
        if (done) {
            app.tick(0.4f);
            int t = tile;
            if (t >= 0 && w.townAt(t) >= 0) { drop(); tile = t; } else if (k == ROAD) { drop(); } else drop();
        }
        after();
    }

    /** What still waits for a decision before the turn is over: the next figure that could act, or null. */
    World.Unit next() {
        World.Unit best = null;
        float least = 1e9f;
        for (World.Unit u : w.units) if (u.owner == 0 && u.goal < 0 && u.duty == 0 && !u.acted && (!u.moved || target(u)) && u.id != soldier && !skipped.contains(u.id) && STEPS[u.kind] > 0) { float d = (float) Math.hypot(mx(u.at) - cx, my(u.at) - cy); if (d < least) { least = d; best = u; } }
        return best;
    }
    private boolean use;
    private int usedAt = -1, usedThreads = -1;
    /** Whether threads are left that could still do some good this turn. Worked out only when the threads have changed, because a computer player has to think about it. */
    boolean useful() {
        if (lesson != null || !mine() || busy()) return false;
        if (usedAt != w.turn || usedThreads != w.p[0].threads) { usedAt = w.turn; usedThreads = w.p[0].threads; int[] b = usedThreads > 2 ? buy(w) : null; use = b != null && (b[1] >= WONDER && b[1] < WONDER + WONDERS || w.cost(0, b[0], b[1]) - (w.plan[b[0]] == b[1] ? w.done[b[0]] : 0) <= usedThreads); }
        return use;
    }
    final ArrayList<Integer> skipped = new ArrayList<Integer>();
    /** Only three inventions are shown first. */
    boolean few;
    /** Three inventions worth having now: what a good player would take, then what the land can use. */
    int[] three() {
        ArrayList<Integer> l = new ArrayList<Integer>();
        int best = advised();
        if (best >= 0) l.add(best);
        while (l.size() < 3) {
            int k = -1;
            for (int i = 0; i < LEARNINGS; i++) if (w.mayLearn(0, i) && !l.contains(i) && (k < 0 || w.uses(0, i) > w.uses(0, k))) k = i;
            if (k < 0) break;
            l.add(k);
        }
        int[] r = new int[l.size()];
        for (int i = 0; i < r.length; i++) r[i] = l.get(i);
        return r;
    }
    private int advice = -1, adviceTurn = -1;
    /** What a computer player would invent next. */
    private int advised() {
        if (adviceTurn == w.turn && advice >= 0 && w.mayLearn(0, advice)) return advice;
        World c = w.copy();
        c.news = null;
        Mind m = new Mind(0, Mind.even(), 1, 7);
        c.p[0].gifts.clear(); c.p[0].ages.clear(); c.p[0].offers.clear();
        m.step(c);
        int k = c.p[0].study;
        if (k < 0) for (int i = 0; i < LEARNINGS; i++) if (c.p[0].knows(i) && !w.p[0].knows(i)) k = i;
        adviceTurn = w.turn;
        return advice = k >= 0 && w.mayLearn(0, k) ? k : -1;
    }
    /** Inventions can be studied, but none has been chosen. */
    boolean unread() { if (w.p[0].study >= 0) return false; for (int k = 0; k < LEARNINGS; k++) if (w.mayLearn(0, k)) return true; return false; }

    /** A button of the table was pressed. */
    public void press(String b) {
        if (b.equals("menu") || b.equals("close")) sure = false;
        if (b.equals("weave")) { weave(tile, kind); return; }
        if (b.startsWith("kind")) {
            int k = Integer.parseInt(b.substring(4));
            settle();
            // Pressing the chosen one again weaves it.
            if (k == kind && spots.length == 0) { weave(tile, k); return; }
            kind = k;
            int t = tile < 0 ? -1 : w.townAt(tile);
            spots = t >= 0 && k < UNIT && k != FEAST && k != WALL && k != FESTIVAL ? places(t, k) : new int[0];
            if (spots.length > 0) show(tile);
            dirty = true;
            return;
        }
        if (b.equals("unpick")) { remember(); w.unpick(0, tile); app.sound(Sfx.GONE, 1.2f); after(); return; }
        if (b.equals("strike")) { strike(); return; }
        if (b.equals("found")) {
            World.Unit u = w.byId(soldier);
            if (u == null) return;
            remember();
            int at = u.at;
            if (!w.settle(0, u)) { past.remove(past.size() - 1); no(); return; }
            listen(); drop(); past.clear();
            after();
            return;
        }
        if (b.equals("train")) {
            World.Unit u = w.byId(soldier);
            remember();
            if (u == null || !w.train(0, u)) { past.remove(past.size() - 1); no(); return; }
            pieces.remove(u.id);
            piece(u).wound = 0.01f;
            listen(); drop(); after();
            return;
        }
        if (b.startsWith("told")) { int k = Integer.parseInt(b.substring(4)); if (k < told.size()) { Told q = told.remove(k); drop(); glideTo(mx(q.tile), my(q.tile) + app.h * 0.05f / near(), near()); dirty = true; } return; }
        if (b.equals("join")) {
            int t = tile < 0 ? -1 : w.townAt(tile), was = tile;
            if (t < 0) return;
            settle();
            remember();
            if (w.join(0, t) == 0) { past.remove(past.size() - 1); no(); return; }
            listen(); after(); tile = was;
            return;
        }
        if (b.equals("rush")) { remember(); if (!w.rush(0)) { past.remove(past.size() - 1); no(); return; } page = NONE; listen(); after(); return; }
        if (b.equals("claim")) { settle(); w.claim(0); past.clear(); page = NONE; listen(); after(); return; }
        if (b.equals("rest")) { World.Unit u = w.byId(soldier); if (u != null) { u.duty = 1; u.goal = -1; } drop(); after(); onward(); return; }
        if (b.equals("roam")) { World.Unit u = w.byId(soldier); if (u != null) { remember(); u.duty = 2; u.goal = -1; int seen = w.p[0].seenCount; w.onward(u); if (w.p[0].seenCount != seen) past.clear(); listen(); } drop(); after(); return; }
        if (b.equals("wait")) { World.Unit u = w.byId(soldier); if (u != null) skipped.add(u.id); onward(); return; }
        if (b.equals("land")) { int i = w.byId(soldier).at; pick(i); return; }
        if (b.equals("givefolk")) { World.Folk f = folkHere(); if (f == null) return; past.clear(); if (!w.giveFolk(0, f)) { no(); return; } listen(); after(); return; }
        if (b.equals("war")) { w.mood(0, who, -6, World.Y_STRUCK); w.mood(who, 0, -6, World.Y_STRUCK); past.clear(); listen(); page = NONE; after(); return; }
        if (b.equals("learnit")) { int k = tile < 0 ? -1 : missing(tile); few = false; page = BOOK; pattern = k; dirty = true; return; }
        if (b.equals("next")) { settle(); cat = null; point = -1; if (next() == null && unread()) { press("book"); return; } if (next() == null && useful()) { drop(); auto = false; weaveIdea(); return; } onward(); return; }
        if (b.equals("end")) { end(); return; }
        if (b.equals("undo")) { if (past.isEmpty() || !mine()) return; settle(); w = past.remove(past.size() - 1); w.news = new ArrayList<int[]>(); field.w = w; field.stale(); pieces.clear(); for (World.Unit u : w.units) piece(u); drop(); app.sound(Sfx.GONE, 1.3f); after(); return; }
        if (b.equals("cat")) { cat = null; if (lesson != null) { if (lesson.free()) { auto = false; say(Lesson.HINT[lesson.number]); } return; } idea(false); return; }
        if (b.equals("whole")) { overview(cx, cy); return; }
        if (b.equals("all")) { few = false; press("book"); few = false; return; }
        if (b.startsWith("take")) { pattern = Integer.parseInt(b.substring(4)); press("study"); return; }
        if (b.equals("book")) { few = page != BOOK && lesson == null && number >= 0 && number < 3 && unread(); page = BOOK; if (lesson != null) pattern = HUNTING; else if (w.p[0].study >= 0) pattern = w.p[0].study; else { pattern = -1; for (int k = 0; k < LEARNINGS && pattern < 0; k++) if (w.mayLearn(0, k) && w.uses(0, k) > 0) pattern = k; if (pattern < 0) for (int k = 0; k < LEARNINGS && pattern < 0; k++) if (w.mayLearn(0, k)) pattern = k; } dirty = true; return; }
        if (b.startsWith("p:")) { int k = Integer.parseInt(b.substring(2)); if (k == pattern && w.mayLearn(0, k) && w.p[0].study != k) { press("study"); return; } pattern = k; dirty = true; return; }
        if (b.equals("study")) { if (!w.mayLearn(0, pattern)) { no(); return; } remember(); w.study(0, pattern); app.sound(Sfx.WEAVE, 1.2f); page = NONE; listen(); after(); return; }
        if (b.startsWith("head")) { who = Integer.parseInt(b.substring(4)); page = who == 0 ? STARS : RIVAL; dirty = true; return; }
        if (b.equals("stars")) { page = STARS; dirty = true; return; }
        if (b.equals("purse")) { page = PURSE; dirty = true; return; }
        if (b.equals("wonders")) { page = WONDERS_PAGE; dirty = true; return; }
        if (b.equals("give")) { if (mine() && w.give(0, who)) { past.clear(); listen(); after(); } else no(); return; }
        if (b.startsWith("ask")) { ask(Integer.parseInt(b.substring(3))); return; }
        if (b.equals("yes") || b.equals("no")) { settle(); w.answer(0, b.equals("yes")); page = NONE; past.clear(); listen(); after(); return; }
        if (b.startsWith("way")) { settle(); w.choose(0, Integer.parseInt(b.substring(3))); page = NONE; past.clear(); app.sound(Sfx.DONE, 1.1f); field.stale(); listen(); after(); return; }
        if (b.startsWith("gift")) { settle(); w.take(0, Integer.parseInt(b.substring(4))); page = NONE; past.clear(); app.sound(Sfx.DONE, 1.1f); listen(); after(); return; }
        if (b.equals("menu")) { page = MENU; dirty = true; return; }
        if (b.equals("fast")) { app.save.fast = !app.save.fast; app.save.write(); dirty = true; return; }
        if (b.equals("close")) { page = NONE; since = 0; dirty = true; return; }
        if (b.equals("drop")) { drop(); return; }
        if (b.startsWith("soon")) { ArrayList<int[]> l = soon(); int k = Integer.parseInt(b.substring(4)); if (k < l.size()) { int i = l.get(k)[0]; pick(i); if (w.plan[i] != 0) kind = w.plan[i]; } dirty = true; return; }
        app.press(b);
    }
    World.Folk folkHere() { int i = soldier >= 0 && w.byId(soldier) != null ? w.byId(soldier).at : tile; return i < 0 ? null : w.folkAt(i); }
    private void onward() { World.Unit u = next(); drop(); if (u != null) { skipped.add(u.id); choose(u); } dirty = true; }
    private void no() { app.sound(Sfx.NO, 1); }

    /** Proposes a deal to the people on view; what it would be, or null if there is none to be made. */
    int[] deal(int kind) {
        if (kind == O_SWAP) { int a = w.lends(0, who), b = w.lends(who, 0); return a < 0 || b < 0 ? null : new int[]{kind, a, b}; }
        if (kind == O_ALLY) return w.friends(0, who) && !w.p[0].ally[who] && !w.rules(PEACE) ? new int[]{kind, 0, 0} : null;
        if (kind == O_PEACE) return w.war(0, who) ? new int[]{kind, 0, 0} : null;
        if (kind == O_JOIN) { if (!w.friends(0, who)) return null; for (int o = 1; o < w.players; o++) if (o != who && w.p[o].alive && w.war(0, o) && !w.war(who, o)) return new int[]{kind, o, 10 + w.turn / 5}; return null; }
        return null;
    }
    /** Whether they would say yes, which everybody can see before asking. */
    boolean would(int[] d) { return d != null && w.p[0].asked[who] <= w.turn && minds[who] != null && minds[who].would(w, 0, d[0], d[1], d[2]); }
    private void ask(int kind) {
        int[] d = deal(kind);
        if (!mine() || !would(d) || d[0] == O_JOIN && w.p[0].threads < d[2]) { no(); return; }
        w.deal(0, who, d[0], d[1], d[2]);
        past.clear(); listen(); page = NONE; after();
    }

    /** What the others won in stars since the person's last turn. */
    final int[] gain = new int[6];
    private final int[][] was = new int[6][World.SOURCES];
    private final int[][] more = new int[6][World.SOURCES];
    private void gains() { for (int i = 0; i < w.players; i++) { int[] f = w.sources(i); gain[i] = 0; for (int k = 0; k < f.length; k++) { more[i][k] = f[k] - was[i][k]; gain[i] += more[i][k]; } } gain[0] = 0; }
    String gained(int o) { String s = ""; for (int k = 0; k < World.SOURCES; k++) if (more[o][k] != 0) s += (s.length() > 0 ? ", " : "") + (more[o][k] > 0 ? "+" : "") + more[o][k] + " " + Say.SOURCE[k].toLowerCase(); return s; }
    private int warned = -9;

    public void end() {
        if (!mine()) return;
        settle();
        if (page != NONE) { page = NONE; dirty = true; }
        waiting();
        if (page != NONE) return;
        if (lesson != null) { lesson.ended(this); if (phase != PLAY) return; }
        if (app.save.coach && lesson == null && number >= 0 && warned + 3 < w.turn && w.p[0].threads > Math.max(8, w.p[0].income * 1.6f) && buy(w) != null) {
            warned = w.turn;
            drop();
            auto = false;
            say(w.p[0].threads + " threads lie idle. Woven, they win. Or press End turn again.");
            return;
        }
        idle += w.p[0].threads; turns++;
        for (int i = 0; i < w.players; i++) { was[i] = w.sources(i); gain[i] = 0; }
        drop();
        skipped.clear();
        told.clear();
        cat = null; point = -1;
        app.sound(Sfx.SHUTTLE, 1);
        w.end();
        listen();
        phase = RIVALS;
        steps = 0;
        since = 0;
        dirty = true;
    }

    /** What is being woven or about to grow: {tile, turns left}, soonest first. */
    ArrayList<int[]> soon() {
        ArrayList<int[]> l = new ArrayList<int[]>();
        for (int i = 0; i < w.plan.length; i++) if (w.plan[i] != 0 && w.planOwner(i) == 0) { int left = w.cost(0, i, w.plan[i]) - w.done[i]; l.add(new int[]{i, left <= w.p[0].threads ? 0 : (left - w.p[0].threads + Math.max(1, w.p[0].income) - 1) / Math.max(1, w.p[0].income)}); }
        for (World.Town t : w.towns) if (t.owner == 0 && t.size < MOST) l.add(new int[]{t.at, w.turnsTo(t)});
        for (int i = 1; i < l.size(); i++) for (int j = i; j > 0 && l.get(j)[1] < l.get(j - 1)[1]; j--) { int[] x = l.get(j); l.set(j, l.get(j - 1)); l.set(j - 1, x); }
        return l;
    }

    // ---- The cat ------------------------------------------------------------------------------------------------------------------------------------------------

    public int point = -1;
    /** What the cat has already pointed at this turn. */
    private final java.util.HashSet<String> said = new java.util.HashSet<String>();
    private int saidOn;
    private static String key(int[] e) { return e[0] + ":" + (e[0] == World.N_HIT ? e[1] + ":" + e[2] : "" + e[2]); }
    void say(String t) { cat = t; catFor = auto ? 11 : 8; dirty = true; app.sound(Sfx.CAT, 1); }

    /** What a good player would weave next: {tile, kind}, found by letting one play on a copy. */
    int[] buy(World from) {
        World c = from.copy();
        c.news = new ArrayList<int[]>();
        c.p[0].gifts.clear(); c.p[0].ages.clear(); c.p[0].offers.clear();
        if (c.p[0].study < 0) c.p[0].study = 0;
        for (World.Unit u : c.units) if (u.owner == 0) u.moved = u.acted = true;
        Mind m = new Mind(0, Mind.even(), 1, 7);
        for (int i = 0; i < 12; i++) { boolean on = m.step(c); for (int[] e : c.news) if ((e[0] == World.N_WEAVE || e[0] == World.N_DONE) && e[1] == 0 && from.may(0, e[2], e[3])) return new int[]{e[2], e[3]}; if (!on) break; }
        return from == w ? worth() : null;
    }
    /** When a player would rather save: whatever is worth its threads, best first; a part of a wonder counts too. */
    private int[] worth() {
        int[] best = null;
        float most = 0.35f;
        int have = w.p[0].threads, left = Math.min(18, w.last() - w.turn + 1);
        if (have < 8) return null;
        for (int t = 0; t < w.towns.size(); t++) {
            int home = w.towns.get(t).at;
            if (w.towns.get(t).owner != 0) continue;
            for (int k : choices(home)) {
                boolean soldier = k >= UNIT && k < UNIT + KINDS, whole = soldier || k == FEAST || k == FESTIVAL, wonder = k >= WONDER && k < WONDER + WONDERS;
                if (k == WALL || k == ROAD || soldier && (k == UNIT + FOUNDER || k == UNIT + SCOUT || k == UNIT + MENDER || w.army(0) >= 1 + w.count(0))) continue;
                for (int i : whole ? new int[]{home} : places(t, k)) {
                    int c = w.cost(0, i, k) - (w.plan[i] == k ? w.done[i] : 0);
                    if (c > have && !(wonder && left > 4)) continue;
                    float v = soldier ? c * 0.6f : k == FEAST ? 14 : k == FESTIVAL ? 24 : wonder ? w.wonderStars() * 8 : 0;
                    if (v == 0) { int[] g = Say.gain(w, i, k); v = (g[0] + g[1] * 1.3f + g[2] * 1.1f) * left + g[3] * 8; }
                    v /= Math.max(1, c);
                    if (v > most) { most = v; best = new int[]{i, k}; }
                }
            }
        }
        return best;
    }
    /** Points at something sensible to do, and says why in a few words. */
    private boolean weaveIdea() {
        int[] b = buy(w);
        if (b == null) return false;
        pick(b[0]);
        kind = b[1];
        say(Say.because(w, b[0], b[1]));
        return true;
    }
    void idea(boolean quiet) {
        if (!mine() || busy()) return;
        auto = quiet;
        World.Player p = w.p[0];
        drop();
        point = -1;
        // In the first turn something is made at once; the book can wait until everybody has moved.
        boolean first = w.turn == 1;
        if (first && p.threads > 0 && weaveIdea()) return;
        if (unread() && (!first || next() == null)) {
            int k = advised();
            if (k >= 0) { if (!quiet) { few = false; page = BOOK; pattern = k; } say(quiet ? "Press the book and choose something to invent." : Say.learnDoes(k)); return; }
        }
        // Figures first, tried out on a copy.
        World c = w.copy();
        c.news = new ArrayList<int[]>();
        c.p[0].threads = 0; c.p[0].gifts.clear(); c.p[0].ages.clear(); c.p[0].offers.clear();
        if (c.p[0].study < 0) c.p[0].study = 0;
        for (World.Unit u : c.units) if (u.owner == 0 && (u.duty != 0 || u.goal >= 0)) u.moved = u.acted = true;
        Mind m = new Mind(0, Mind.even(), 1, 7);
        // Asked again, the cat has another idea; when it has told them all, it begins anew.
        int[] go = null, told = null;
        if (saidOn != w.turn) { said.clear(); saidOn = w.turn; }
        // Somebody who can be beaten with one blow comes before everything else.
        for (World.Unit a : w.units) if (go == null && a.owner == 0 && !a.acted && a.duty == 0) for (World.Unit b : w.units) {
            if (go != null || b.owner == 0 || b.kind == HUT || !see(b.at) || !w.war(0, b.owner) || !w.mayHit(a, b) || w.clash(a, b, a.at)[0] < b.hearts) continue;
            int[] e = {World.N_HIT, a.id, b.id, 0, 0, 0, b.at, 0};
            if (!said.contains(key(e))) go = e;
        }
        for (int n = 0; n < 6 && go == null && m.step(c); n++) for (int[] e : c.news) {
            if (go != null || e[1] != 0 && e[0] != World.N_HIT || e[0] != World.N_MOVE && e[0] != World.N_HIT && e[0] != World.N_FOUND || !within(e)) continue;
            if (said.contains(key(e))) { if (told == null) told = e; } else go = e;
        }
        if (go == null && told != null && !(p.threads > 0 && buy(w) != null)) { said.clear(); go = told; }
        if (go != null) {
            World.Unit u = go[0] == World.N_FOUND ? w.unit(go[2]) : w.byId(go[0] == World.N_MOVE ? go[2] : go[1]);
            if (!quiet) said.add(key(go));
            if (u != null && u.owner == 0) {
                choose(u);
                if (go[0] == World.N_FOUND) { point = u.at; say("A good place for a town! Press Found town."); return; }
                boolean hit = go[0] == World.N_HIT;
                point = hit ? go[6] : go[4];
                show(u.at, java.util.Collections.singletonList(point));
                int i = point;
                say(hit && w.clash(u, w.byId(go[2]), u.at)[0] >= w.byId(go[2]).hearts ? "One blow is enough. Strike!" : hit ? go[7] > 0 ? "Two against one hits harder. Strike!" : "A good moment to strike." : quiet && w.turn <= 1 ? "Tap a dot to walk there. Every step unwinds more of the world."
                    : u.kind == FOUNDER ? "More grows over there. Found the town there!" : w.item[i] >= BALE && w.item[i] <= MAP ? Say.ITEM[w.item[i]] + "! Fetch it." : w.townAt(i) >= 0 && w.owner(i) == 0 ? "Guard the town." : near(i) ? "Somebody lives there. Go and look!" : foe(i) ? "Go near them now, and strike next turn." : w.owner(i) == 0 ? "Stand here and look after your works." : "See what is out there.");
                return;
            }
        }
        if (p.threads > 0 && weaveIdea()) return;
        say(p.threads > p.income ? "No room to weave now: towns must grow first. End the turn!" : "All done for now. End the turn!");
    }
    /** Whether a step tried out on the copy can be taken as the world stands now. */
    private boolean within(int[] e) {
        if (e[0] == World.N_HIT) { World.Unit a = w.byId(e[1]), b = w.byId(e[2]); return a != null && b != null && a.owner == 0 && b.at == e[6] && w.war(0, b.owner) && w.mayHit(a, b); }
        if (e[0] == World.N_FOUND) { World.Unit f = w.unit(e[2]); return f != null && f.owner == 0 && f.kind == FOUNDER; }
        World.Unit u = w.byId(e[2]); return u != null && w.walk(u)[e[4]] > 0;
    }
    private boolean foe(int i) { for (World.Unit u : w.units) if (u.owner != 0 && w.war(0, u.owner) && see(u.at) && w.far(u.at, i) <= 2) return true; return false; }
    private boolean near(int i) { for (World.Folk f : w.folk) if (w.p[0].seen[f.at] && f.friend < 0 && w.far(f.at, i) <= 3) return true; return false; }

    // ---- Drawing ---------------------------------------------------------------------------------------------------------------------------------------------------

    /** What stands on a tile, or null. */
    private String thing(int i) {
        int t = w.townAt(i);
        if (t >= 0) return "town" + Math.min(5, (w.towns.get(t).size - 1) / 2);
        if (w.work[i] >= WONDER) return "wonder" + (w.work[i] - WONDER);
        if (w.work[i] == DYEWORKS) return "dyeworks" + (w.item[i] - DYE);
        if (w.work[i] > 0) return Say.WORK_ICON[w.work[i]];
        if (w.item[i] >= DYE) return "dye" + (w.item[i] - DYE);
        if (w.item[i] > 0) return Say.ITEM_ICON[w.item[i]];
        return w.land[i] == FOREST ? "forest" + (i * 7 + i / w.w * 3) % 4 : w.land[i] == HILL ? "hill" + (i * 5 + i / w.w) % 3 : null;
    }
    private final Bend bend = new Bend();

    private void tile(Loom l, int i, boolean live) {
        float x = mx(i), y = my(i);
        int[] team = Say.team(w, w.owner(i));
        String s = thing(i);
        float[] f = fresh.get(i);
        boolean town = w.townAt(i) >= 0;
        float k = town ? 1.12f : w.work[i] >= WONDER ? 1.05f : w.work[i] > 0 ? 0.94f : w.item[i] > 0 ? 0.84f : 0.96f;
        if (w.item[i] > 0 && w.work[i] == 0 && !town) {
            if (w.land[i] == FOREST) l.still("forest1", null, x - 16, y - 24, 0.66f, 1);
            else if (w.land[i] == HILL) l.still("hill1", null, x - 12, y - 24, 0.68f, 1);
        }
        if (town && w.towns.get(w.townAt(i)).wall) l.still("wall", null, x, y + 13, 1.16f, 1);
        // A golden rope lies around a richer work.
        if (w.rich[i] && !town) ring(l, x, y - 6, 50, 7, 0xF6B828, 0xFFE89A);
        if (s != null) {
            if (f != null && live) {
                if (f[0] > 0) { float a = f[0] / 0.45f; bend.at(x, y, k); bend.wound = Math.min(1, a); bend.clock = clock; bend.stretch = a > 1 ? 0.16f * (float) Math.sin((a - 1) * 9) * Math.max(0, 2 - a) : 0; l.live(s, team == null ? Look.PLAIN : team, bend); }
            } else l.still(s, team, x, y, k, 1);
        }
        if (w.plan[i] != 0 && see(i)) {
            int kd = w.plan[i], o = w.planBy[i];
            String n = kd >= UNIT ? null : o == 0 || kd < WONDER ? kd >= WONDER ? "wonder" + (kd - WONDER) : kd == DYEWORKS ? "dyeworks" + (w.item[i] - DYE) : Say.WORK_ICON[kd] : "wonder" + (kd - WONDER);
            if (kd == RICH) ring(l, x, y - 6, 50, 7, Look.mix(0xF6B828, 0xB8A890, 1 - w.done[i] / (float) w.cost(o, i, kd)), 0xFFE89A);
            else if (n != null && kd != FEAST && kd != WALL && kd != FESTIVAL) {
                l.still(n, Say.team(w, o), x, y, 0.94f, 0.28f);
                bend.at(x, y, 0.94f); bend.wound = Math.max(0.06f, w.done[i] / (float) w.cost(o, i, kd)); bend.clock = clock;
                l.live(n, Say.team(w, o), bend);
            }
        }
    }

    private void figure(Loom l, Piece p, boolean live) {
        if (p.wound <= 0) return;
        float x = p.x + p.aside * 36, y = p.y + p.aside * 7, k = (p.kind == BEAST ? 0.92f : p.kind == NEST || p.kind == HUT ? 0.98f : 0.98f) * (1 - 0.22f * p.aside);
        boolean mine = p.owner == 0 && phase == PLAY, tired = mine && (p.u.acted || p.u.moved && !target(p.u)), ready = mine && !tired && p.u.duty == 0 && p.u.goal < 0 && STEPS[p.kind] > 0;
        String n = Say.figure(w, p.kind, p.owner, p.id);
        if ((p.kind == MOTH || p.kind == GREAT_MOTH) && (int) (clock * 7 + p.id) % 2 == 0) n = n.substring(0, n.length() - 1) + "1";
        int[] team = Say.team(w, p.owner);
        if (team == null) team = Look.PLAIN;
        boolean boat = w.wet(p.u.at) && p.kind != SHIP && p.kind != WARSHIP && p.kind != BEAST && p.owner != w.wild;
        if (ready && live) {
            // A ring of light cord lies around whoever can still act.
            float r = 47 + 3 * (float) Math.sin(clock * 5 + p.id);
            ring(l, x, y - 2, r * (1 - 0.2f * p.aside), 5, p.id == soldier ? 0xFFFFFF : 0xFFE27A, 0xFFF6DC);
        }
        if (z * T / ui.s < 21 && p.u.owner < w.players && p.wound >= 1) {
            // From far away a figure is one large bead in its people's colour.
            float r = p.kind == BEAST ? 40 : 30;
            l.bead(x, y - 40, r + 9, 0x24122A, 1, 0.4f); l.bead(x, y - 40, r + 3, 0xFFF6DC, 1, 0); l.bead(x, y - 40, r - 3, team[0], 1, 0);
            return;
        }
        if (live || p.wound < 1 || p.red > 0) {
            bend.at(x, y - (p.hop > 0 ? (float) Math.sin(p.hop * Math.PI) * 26 : 0) - (p.kind == MOTH || p.kind == GREAT_MOTH ? 10 + 6 * (float) Math.sin(clock * 4 + p.id) : 0), k);
            bend.flip = p.flip; bend.clock = clock + p.id; bend.lean = p.lean;
            bend.phase = clock * 21 + p.id; bend.stride = p.stride;
            bend.stretch = tired ? -0.03f : 0.016f * (float) Math.sin(clock * 3.1f + p.id * 1.7f) + (ready ? 0.05f * Math.max(0, (float) Math.sin(clock * 2.2f + p.id * 2.1f) - 0.86f) / 0.14f : 0);
            bend.wound = Math.min(1, p.wound);
            if (p.going) bend.loose = Math.min(1, 1 - p.wound);
            if (p.red > 0) { bend.wash = 0xFFFFFF; bend.washed = p.red * 0.7f; } else if (tired) { bend.wash = 0x8A7F90; bend.washed = 0.34f; }
            // A light edge all round keeps a figure apart from whatever is behind it, also from its own colour.
            bend.edge = p.going ? 0 : 5;
            l.live(n, team, bend);
        } else {
            for (int e = 0; e < 4; e++) l.still(n, team, x + (e == 0 ? -4 : e == 1 ? 4 : 0), y + (e == 2 ? -4 : e == 3 ? 4 : 0), k * 1.12f, 1, p.flip, 0x24122A, 1);
            l.still(n, team, x, y, k * 1.12f, 1, p.flip, 0x8A7F90, tired ? 0.34f : 0);
        }
        if (boat) l.still("raft", team, x, y + 12, 1, 1);
        if (p.wound < 0.98f) return;
        if (p.u.braided()) l.bead(x + (p.flip ? 34 : -34) * k, y - 88 * k, 6, 0xF6B828, 1, 0.4f);
        if (p.hearts < p.u.most() && p.hearts > 0) {
            float a = x - 34, b = x + 34, h = y + 10;
            l.line(a, h, b, h, 11, 0x3A1420, 0x3A1420, 1, 0.3f);
            l.line(a, h, a + Math.max(1, 68f * p.hearts / p.u.most()), h, 8, p.hearts * 3 < p.u.most() ? 0xE0302A : 0x6DB04E, p.hearts * 3 < p.u.most() ? 0xFF7A6A : 0xB4E070, 1, 0);
        }
        if (mine && p.u.duty == 1) l.sign("zzz", null, x + 40, y - 84, 30, 1, 0, 0);
        else if (mine && (p.u.goal >= 0 || p.u.duty == 2)) l.sign(p.u.duty == 2 ? "eye" : "flag", team, x + 40, y - 84, 28, 1, 0, 0);
    }
    private final float[] rx = new float[33], ry = new float[33];
    private void ring(Loom l, float x, float y, float r, float thick, int a, int b) { for (int i = 0; i < 33; i++) { double q = i / 32.0 * Math.PI * 2; rx[i] = x + r * (float) Math.cos(q); ry[i] = y + r * 0.42f * (float) Math.sin(q); } l.cord(rx, ry, 33, thick, a, b, 1, 0.25f); }

    private void dot(Loom l, int i) {
        float r = i == point && cat != null ? 15 + 4 * (float) Math.sin(clock * 7) : 10.5f, px = mx(i), py = (w.y(i) + 0.5f) * T;
        l.bead(px, py, r + 3.4f, 0x5A2E0E, 0.85f, 0.4f); l.bead(px, py, r, 0xFFD24A, 1, 0);
    }

    public void draw(Loom l) {
        float jx = shake > 0 ? (float) Math.sin(clock * 71) * shake * 5 * ui.s : 0, jy = shake > 0 ? (float) Math.cos(clock * 83) * shake * 4 * ui.s : 0;
        float ox = app.w / 2f - cx * z + jx, oy = app.h / 2f - cy * z + jy;
        l.view(z, ox, oy);
        field.draw(l, clock, page == BOOK || page == RIVAL || page == STARS || page == MENU || page == WAY || page == WONDERS_PAGE || page == PURSE ? 0.62f : 1);
        int x0 = Math.max(0, (int) Math.floor(-ox / z / T) - 1), x1 = Math.min(w.w - 1, (int) Math.floor((app.w - ox) / z / T) + 1), y0 = Math.max(0, (int) Math.floor(-oy / z / T) - 1), y1 = Math.min(w.h - 1, (int) Math.floor((app.h - oy) / z / T) + 2);
        boolean live = z * T > 74 * app.w / 1080f;
        World.Unit s = soldier >= 0 ? w.byId(soldier) : null;
        // Under everything: where one may walk, and what is chosen.
        if (s != null && s.goal >= 0) trail(l, s);
        int sel = s != null ? s.at : tile;
        if (sel >= 0 && see(sel)) frame(l, sel, 0xFFFFFF, 0xF6B828, 6);
        for (int i : spots) frame(l, i, 0xFFF6DC, 0xF6B828, 7);
        for (int i : sites) { frame(l, i, 0xFFF6DC, Look.TEAM[w.p[0].people][0], 5); }
        boolean dots = reach != null && s != null && !busy();
        for (int y = y0; y <= y1; y++) {
            for (int x = x0; x <= x1; x++) { int i = y * w.w + x; if (see(i) && field.shown[i] >= 1) tile(l, i, live); if (dots && reach[i] > 0) dot(l, i); }
            for (Piece p : pieces.values()) {
                int row = Math.max(0, Math.min(w.h - 1, (int) Math.floor((p.y - 0.4f * T) / T)));
                if (row != y) continue;
                int i = row * w.w + Math.max(0, Math.min(w.w - 1, (int) Math.floor(p.x / T)));
                if (!see(i) || field.shown[i] < 0.9f) continue;
                figure(l, p, live);
            }
        }
        // How a town would look on the marked places.
        for (int i : sites) if (w.unit(i) == null) l.still("town1", Say.team(w, 0), mx(i), my(i) - 4, 0.8f, 0.45f + 0.12f * (float) Math.sin(clock * 3));
        for (float[] b : bits) {
            float k = b[4] / b[5], a = b[4] * 9 + b[8];
            for (int i = 0; i < 5; i++) { float t = i / 4f - 0.5f; rx[i] = b[0] + (float) Math.cos(a) * t * b[8] + (float) Math.sin(t * 6 + b[4] * 12) * 4; ry[i] = b[1] + (float) Math.sin(a) * t * b[8]; }
            l.cord(rx, ry, 5, 5, (int) b[6], (int) b[7], Math.min(1, (1 - k) * 2.5f), 0);
        }
        if (s != null && s.owner == 0 && !s.acted && !busy()) for (World.Unit e : w.units) if (e.owner != 0 && see(e.at) && w.mayHit(s, e) && (w.war(0, e.owner) || aim == e.at)) frame(l, e.at, 0xFF4A3A, 0xFFB0A0, 8); else if (from != null && from.containsKey(e.id)) frame(l, e.at, 0xFF4A3A, 0xFFB0A0, 5);
        for (Act a : acts) if (a.n[0] == World.N_HIT && a.at / a.full < 0.42f && w.far(a.n[5], a.n[6]) > 1 && (see(a.n[5]) || see(a.n[6]))) {
            float k = Math.min(1, a.at / a.full / 0.40f), X0 = mx(a.n[5]), Y0 = my(a.n[5]) - 50, X1 = mx(a.n[6]), Y1 = my(a.n[6]) - 45, up = (float) Math.sin(k * Math.PI) * 60, k2 = Math.max(0, k - 0.18f), up2 = (float) Math.sin(k2 * Math.PI) * 60;
            Piece who = pieces.get(a.n[1]);
            if (who != null && who.kind == CATAPULT) l.bead(X0 + (X1 - X0) * k, Y0 + (Y1 - Y0) * k - up * 1.8f, 13, 0x7B6A78, 1, 0.3f);
            else l.line(X0 + (X1 - X0) * k2, Y0 + (Y1 - Y0) * k2 - up2, X0 + (X1 - X0) * k, Y0 + (Y1 - Y0) * k - up, 6, 0x8A5A34, 0xFFF6DC, 1, 0.3f);
        }
        if (point >= 0 && cat != null && (reach == null || reach[point] == 0)) { float b = (float) Math.sin(clock * 6) * 8; l.sign("finger", null, mx(point) + 8, my(point) + 22 + b, 74, 1, 0, 0); }
        l.flush();
    }
    private void trail(Loom l, World.Unit s) {
        int[] d = w.toward(s, s.goal);
        int at = s.at;
        for (int n = 0; n < 60 && at != s.goal; n++) { int best = -1; for (int k = 0; k < 8; k++) { int j = w.next(at, k); if (j >= 0 && (best < 0 || d[j] < d[best])) best = j; } if (best < 0 || d[best] >= d[at]) break; l.line(mx(at) + (mx(best) - mx(at)) * 0.2f, (w.y(at) + 0.5f) * T + (w.y(best) - w.y(at)) * T * 0.2f, mx(at) + (mx(best) - mx(at)) * 0.8f, (w.y(at) + 0.5f) * T + (w.y(best) - w.y(at)) * T * 0.8f, 8, 0xFFD24A, 0xFFF6DC, 1, 0.3f); at = best; }
    }
    /** A rope laid around one tile. */
    private void frame(Loom l, int i, int a, int b, float thick) {
        float x = w.x(i) * T, y = w.y(i) * T, e = 7 + 2 * (float) Math.sin(clock * 6), r = 24;
        int n = 0;
        for (int c = 0; c < 4; c++) for (int k = 0; k <= 4; k++) { double q = -Math.PI + (c + k / 4.0) * Math.PI / 2; float qx = c == 0 || c == 3 ? x + e + r : x + T - e - r, qy = c < 2 ? y + e + r : y + T - e - r; rx[n] = qx + r * (float) Math.cos(q); ry[n++] = qy + r * (float) Math.sin(q); }
        rx[n] = rx[0]; ry[n++] = ry[0]; rx[n] = rx[1]; ry[n++] = ry[1];
        l.cord(rx, ry, n, thick, a, b, 1, 0.4f);
    }

    /** Words over the world; the loom's view is in units of the page. */
    private static final class Label { String t, icon; float x, y, size, alpha; int colour; }
    private final ArrayList<Label> floats = new ArrayList<Label>();
    /** Keeps words over the world for this picture, moved up until they cover none of the others. */
    private void put(String t, String icon, float x, float y, float size, int colour, float alpha) {
        Label f = new Label();
        f.t = t; f.icon = icon; f.size = size; f.alpha = alpha; f.colour = colour; f.y = y;
        float half = (ui.wide(t, size) + (icon != null ? size * 1.15f : 0)) / 2;
        f.x = Math.max(4 + half, Math.min(ui.w - 4 - half, x));
        for (int n = 0; n < 6 && covered(f.x - half, f.y, half * 2, size * 1.1f); n++) f.y -= 7;
        floats.add(f);
    }
    private boolean covered(float x, float y, float wide, float tall) {
        for (Label o : floats) { float half = (ui.wide(o.t, o.size) + (o.icon != null ? o.size * 1.15f : 0)) / 2; if (x < o.x + half + 2 && x + wide > o.x - half - 2 && y < o.y + o.size * 1.1f && y + tall > o.y) return true; }
        return false;
    }
    void labels(Loom l) {
        if (phase == OVER && since > 0) return;
        float k = z * T / ui.s;
        // Numbers of a fight come first: they make room for each other, and names of towns make room for them.
        floats.clear();
        World.Unit s = soldier >= 0 ? w.byId(soldier) : null;
        if (s != null && s.owner == 0 && !s.acted && !busy()) for (World.Unit e : w.units) if (e.owner != 0 && see(e.at) && (w.mayHit(s, e) && (w.war(0, e.owner) || aim == e.at) || from != null && from.containsKey(e.id))) {
            // What a blow would do, told before it is struck.
            boolean here = w.mayHit(s, e);
            int[] c = w.clash(s, e, here ? s.at : from.get(e.id));
            float x = sx(mx(e.at)), y = sy(my(e.at)) - k * 1.02f;
            put(c[0] >= e.hearts ? "Wins!" : "-" + c[0], c[0] >= e.hearts ? null : "heart", x, y, 13, c[0] >= e.hearts ? 0xB8F080 : 0xFFF2CC, 1);
            if (c[1] > 0 && !here) put("you -" + c[1], null, x, y + 13, 10, 0xFFB0A0, 1);
            else if (c[1] > 0) put("-" + c[1], "heart", sx(mx(s.at)), sy(my(s.at)) - k * 1.02f, 11, 0xFFB0A0, 1);
        }
        for (Note q : notes) { float a = q.age, up = 26 * (1 - (float) Math.exp(-a * 4)); put(q.t, q.icon, sx(q.x), sy(q.y) - up - q.slot * 15, q.size * Math.min(1.25f, 0.6f + a * 5) * (a < 0.2f ? 1 : Math.max(0.94f, 1.25f - (a - 0.2f) * 2)), q.colour, Math.min(1, (1.25f - a) * 4)); }
        if (k > 20) for (int t = 0; t < w.towns.size(); t++) {
            World.Town q = w.towns.get(t);
            if (!see(q.at) || field.shown[q.at] < 1) continue;
            float x = sx(mx(q.at)), y = sy(my(q.at)) + k * 0.07f, size = Math.max(6.5f, Math.min(11, k * 0.22f));
            if (x < -40 || x > ui.w + 40 || y < 0 || y > ui.h) continue;
            int[] c = Say.team(w, q.owner);
            // The name makes room for whoever stands right below the town.
            int under = q.at + w.w;
            boolean slim = under < w.land.length && w.unit(under) != null && see(under) && ui.wide(q.size + " " + town(t), size) > k * 0.6f;
            String name = slim ? "" + q.size : q.size + " " + town(t);
            float house = slim ? size * 1.5f : 0, wide = ui.wide(name, size) + 9 + house;
            if (slim) x -= k * 0.36f;
            if (covered(x - wide / 2, y, wide, size * 1.5f)) continue;
            l.mat(x - wide / 2, y, wide, size * 1.5f, c[0], Look.mix(c[0], 0x140A1E, 0.55f), 0, 0.92f);
            if (slim) l.sign("town1", c, x - wide / 2 + 3 + house / 2, y + size * 0.7f, size * 1.7f, 1, 0, 0);
            ui.words(name, x - wide / 2 + 4.5f + house, y + size * 0.13f, size, 0xFFFFFF);
            if (q.owner == 0 && q.size < MOST && !slim) {
                float n = w.need(q), a = x - wide / 2 + 3, b = wide - 6, h = y + size * 1.5f + 2;
                l.line(a, h, a + b, h, 3, 0x2A1E34, 0x2A1E34, 0.85f, 0);
                float f0 = Math.min(1, q.food / n), f1 = Math.min(1, (q.food + q.gFood) / n);
                if (f1 > 0.03f) l.line(a, h, a + b * f1, h, 2.2f, 0xC88A4A, 0xC88A4A, 0.9f, 0);
                if (f0 > 0.03f) l.line(a, h, a + b * f0, h, 2.4f, 0xF08A2E, 0xFFC878, 1, 0);
            }
            if (w.unit(q.at) != null && w.unit(q.at).owner != q.owner && q.taker == w.unit(q.at).id && !covered(x - 30, y - k * 0.95f, 60, 10)) ui.floating("Taken in " + Math.max(1, w.rounds(q) - q.siege), null, x, y - k * 0.95f, 10, 0xFF8A7A, 1);
        }
        for (Label f : floats) ui.floating(f.t, f.icon, f.x, f.y, f.size, f.colour, f.alpha);
        for (int i : spots) {
            int[] g = Say.gain(w, i, kind);
            float x = sx(mx(i)), y = sy(my(i)) - k * 0.5f;
            boolean any = false;
            for (int j = 0; j < 4; j++) if (g[j] > 0) { ui.floating("+" + g[j], new String[]{"food", "thread", "idea", "star"}[j], x, y + (any ? 12 : 0), 12, 0xFFF6DC, 1); any = true; }
            if (!any) ui.floating("here", null, x, y, 11, 0xFFF6DC, 1);
        }
        for (float[] f : flyers) if (f[2] > 0) { float t = f[2] / 0.62f, e = t * t, x = sx(f[0]), y = sy(f[1]); l.bead(x + (ui.x0 + 14 - x) * e, y + (ui.top + 38 - y) * e - (float) Math.sin(t * Math.PI) * 18, 3.6f, 0xE0502A, 1, 0.3f); }
    }
    float sx(float x) { return (app.w / 2f + (x - cx) * z) / ui.s; }
    float sy(float y) { return (app.h / 2f + (y - cy) * z) / ui.s; }

    // ---- For checks --------------------------------------------------------------------------------------------------------------------------------------------------

    /** A computer player takes the person's turn; `ends` also ends it. */
    public void robotSteps(Mind m, int most) { settle(); page = NONE; drop(); for (int n = 0; n < most && w.winner < 0 && m.step(w); n++) { } listen(); page = NONE; after(); }
    public void robot(Mind m, boolean ends) {
        settle();
        page = NONE;
        drop();
        for (int n = 0; n < 400 && w.winner < 0 && m.step(w); n++) { }
        listen();
        page = NONE;
        after();
        if (ends) { warned = w.turn; end(); }
    }
    /** How many things the others did that have not been looked at. */
    public int told() { return told.size(); }
    /** What the cat says when asked now. */
    public String asks() { settle(); page = NONE; cat = null; idea(false); String s = cat; page = NONE; drop(); return s; }

    public String write() { return idle + " " + turns + "|" + Store.write(w); }
}
