package rule.game;

import java.util.ArrayList;
import java.util.HashMap;
import rule.gfx.Cloth;
import rule.gfx.Loom;
import rule.gfx.Look;
import rule.sim.Mind;
import rule.sim.Store;
import rule.sim.World;

/** One game on the carpet: what is shown, what a finger does, and the rivals' turns. */
public final class Table {
    static final int T = Rug.T;
    public World w;
    public final Mind[] minds;
    public final Rug rug;
    final App app;
    final Ui ui;
    public final Worlds.Plan plan;
    /** Which world of the journey, or -1 for a free game, or -2 for a lesson. */
    public final int number;
    public Lesson lesson;
    private final Mind self = new Mind(0, Mind.even(), 1, 7);

    // Camera: the knot in the middle of the screen, and pixels a knot.
    public float cx, cy, z;
    private float gx, gy, gz;
    private boolean glide;
    private float vx, vy;

    // What is chosen.
    public int soldier = -1, tile = -1, kind = -1, aim = -1;
    private int[] reach;
    final ArrayList<World> past = new ArrayList<World>();

    public static final int PLAY = 0, RIVALS = 1, ROW = 2, LAST = 3, OVER = 4;
    public int phase = PLAY;
    float since;
    /** The page laid over the table: nothing, patterns, a gift, a rival, stars, the menu, or a question. */
    public static final int NONE = 0, PATTERNS = 1, GIFT = 2, RIVAL = 3, STARS = 4, MENU = 5, LEAVE = 6;
    public int page = NONE, who, pattern = -1;
    /** What the cat says, and for how long. */
    public String cat;
    float catFor;
    boolean auto;

    /** Threads left lying at the end of each turn, for the cat's advice afterwards. */
    int idle, turns;

    static final class Piece { int id, kind, owner, hearts; float x, y, aside, woven = 1; boolean flip, afloat, going; World.Unit u; }
    final HashMap<Integer, Piece> pieces = new HashMap<Integer, Piece>();
    private final ArrayList<int[]> queue = new ArrayList<int[]>();
    private int[] now;
    private float at;
    private final ArrayList<float[]> opening = new ArrayList<float[]>();
    static final class Note { String t, icon; float x, y, age; int colour; }
    final ArrayList<Note> notes = new ArrayList<Note>();
    static final class Banner { String t, icon; int[] team; int colour; }
    final ArrayList<Banner> banners = new ArrayList<Banner>();
    float bannerAge;
    private float clock, beat, hurry = 1;
    private boolean fresh = true;
    private int texture = -1;
    boolean dirty = true;

    public Table(App app, World w, Worlds.Plan plan, Mind[] minds, int number) {
        this.app = app; this.w = w; this.plan = plan; this.minds = minds; this.number = number; ui = app.ui;
        w.news = new ArrayList<int[]>();
        rug = new Rug(w, 0, plan.country, app.m);
        rug.dye = app.save.border;
        for (World.Unit u : w.units) piece(u);
        z = 4.1f * ui.s / 4.5f;
        int c = w.capital(0);
        cx = c < 0 ? rug.land.w / 2f : rug.left(w.towns.get(c).at) + T / 2f;
        cy = c < 0 ? rug.land.h / 2f : rug.top(w.towns.get(c).at) + T / 2f - 40;
        if (w.winner >= 0 && number > -2) { phase = OVER; rug.open = true; rug.rows = w.rows; java.util.Arrays.fill(rug.shown, 1); rug.all(); }
        else if (w.now != 0) phase = RIVALS;
        if (w.turn == 1 && phase == PLAY && number > -2) { banner(w.goal < 90 ? "Race to " + w.goal + " stars" : "Most stars after " + w.rows + " turns wins", "star", 0, 0); bannerAge = -0.8f; }
        hold();
    }

    private Piece piece(World.Unit u) {
        Piece p = new Piece();
        p.id = u.id; p.kind = u.kind; p.owner = u.owner; p.hearts = u.hearts; p.u = u;
        p.x = rug.left(u.at); p.y = rug.top(u.at); p.afloat = w.land[u.at] == World.WATER;
        pieces.put(u.id, p);
        return p;
    }

    public void close() { if (texture >= 0) app.gl.deleteTexture(texture); texture = -1; }
    /** Whether the person may act right now. */
    public boolean mine() { return phase == PLAY && w.now == 0 && w.winner < 0; }
    boolean busy() { return now != null || !queue.isEmpty(); }

    // ---- Time ------------------------------------------------------------------------------------------------------------------------------

    public void frame(float dt) {
        clock += dt;
        since += dt;
        beat += dt;
        if (beat > 0.45f) { beat = 0; fresh = true; }
        float d = dt * (phase == PLAY ? 1 : hurry);
        if (catFor > 0 && (catFor -= dt) <= 0) { cat = null; dirty = true; }
        for (int i = opening.size() - 1; i >= 0; i--) {
            float[] o = opening.get(i);
            o[1] += d;
            int k = (int) o[0];
            rug.shown[k] = Math.max(0, Math.min(1, o[1] / 0.42f));
            rug.stale(k);
            if (rug.shown[k] >= 1) { opening.remove(i); rug.around(k); }
            fresh = true;
        }
        for (Piece p : new ArrayList<Piece>(pieces.values())) {
            if (p.going) { p.woven -= d / 0.45f; fresh = true; if (p.woven <= 0) pieces.remove(p.id); }
            else if (p.woven < 1) { p.woven = Math.min(1, p.woven + d / 0.35f); fresh = true; }
            // In a town a soldier stands to one side, so that the town can be seen.
            float aside = w.townAt(p.u.at) >= 0 && (now == null || now[0] != World.N_MOVE || now[2] != p.id) ? 13 : 0;
            if (p.aside != aside) { p.aside += Math.max(-60 * d, Math.min(60 * d, aside - p.aside)); fresh = true; }
        }
        for (int i = notes.size() - 1; i >= 0; i--) if ((notes.get(i).age += dt) > 1.3f) notes.remove(i);
        if (!banners.isEmpty() && page == NONE) { bannerAge += dt * (banners.size() > 3 ? 1.8f : 1); if (bannerAge > 2.1f) { banners.remove(0); bannerAge = 0; dirty = true; } }
        play(d);
        if (!busy()) {
            if (phase == RIVALS) rivals();
            else if (phase == ROW) row(d);
            else if (phase == LAST) last(dt);
            else if (phase == PLAY && lesson != null) lesson.watch(this, dt);
            if (phase == PLAY && !w.p[0].gifts.isEmpty() && page == NONE && w.now == 0 && since > 0.7f) { page = GIFT; app.sound(Sfx.GIFT, 1); dirty = true; }
        }
        camera(dt);
        if (held != null && mine() && !busy()) {
            heldFor += dt;
            if (heldFor > 0.38f) { heldFor -= 0.11f; press(held); }
        }
        if (mine() && app.save.coach && number == 1 && (w.turn == 3 || w.turn == 5) && spoke != w.turn && !busy() && page == NONE && since > 0.7f && banners.isEmpty()) {
            spoke = w.turn;
            say(w.turn == 3 ? "Keep your finger on Weave, and it goes on by itself." : "Tap your own head at the top to see where stars come from.");
        }
        if (mine() && app.save.coach && (number == 0 && (w.turn <= 7 || w.count(0) < 2) || spoke != w.turn && lesson == null && w.p[0].threads > Math.max(9, w.p[0].income * 2)) && !busy() && page == NONE && cat == null && opening.isEmpty() && since > 0.7f && lesson == null) { spoke = w.turn; idea(true); }
    }

    private void hold() { w.news.clear(); }
    /** Takes over what the world has to tell. */
    private void listen() { queue.addAll(w.news); w.news.clear(); }

    private boolean see(int i) { return i >= 0 && rug.seen(i); }

    private void play(float dt) {
        int guard = 0;
        while (guard++ < 400) {
            if (now == null) {
                if (queue.isEmpty()) return;
                now = queue.remove(0);
                at = 0;
                begin(now);
                dirty = true;
            }
            float full = length(now);
            at += dt;
            if (full > 0) { fresh = true; during(now, Math.min(1, at / full)); }
            if (at < full) return;
            finish(now);
            now = null;
            if (full > 0) dt = 0;
        }
    }

    private float length(int[] n) {
        switch (n[0]) {
            case World.N_MOVE: return see(n[3]) || see(n[4]) ? 0.17f : 0;
            case World.N_HIT: return see(n[6]) || see(n[5]) ? phase == RIVALS && mineHit(n) ? 0.85f : 0.46f : 0;
            case World.N_STONE: return see(n[4]) ? 0.3f : 0;
            case World.N_TAKEN: return n[3] == 0 ? 1.1f : 0.35f;
            case World.N_GROW: return n[1] == 0 ? 0.18f : 0;
            default: return 0;
        }
    }

    /** Whether a blow falls on one of the person's own: those are shown more slowly. */
    private boolean mineHit(int[] n) { Piece b = pieces.get(n[2]); return b != null && b.owner == 0; }

    private void note(String t, String icon, int tile, int colour) {
        if (!see(tile)) return;
        Note q = new Note();
        q.t = t; q.icon = icon; q.colour = colour;
        q.x = rug.left(tile) + T / 2f; q.y = rug.top(tile) + 19;
        for (Note o : notes) if (Math.abs(o.x - q.x) < 4 && o.age < 0.7f) q.y -= 11;
        notes.add(q);
    }
    void banner(String t, String icon, int owner, int colour) {
        if (lesson != null) return;
        Banner b = new Banner();
        b.t = t; b.icon = icon; b.team = owner < 0 ? null : Look.TEAM[rug.team(owner)]; b.colour = colour;
        banners.add(b);
        if (banners.size() == 1) bannerAge = 0;
        dirty = true;
    }
    String people(int o) { return "The " + Say.PEOPLE[w.p[o].people]; }
    String town(int k) { return Say.TOWN[(int) ((w.towns.get(k).name + plan.seed * 7) % Say.TOWN.length)]; }

    private void begin(int[] n) {
        int k = n[0], o = n[1];
        switch (k) {
            case World.N_SEEN:
                if (o != 0) break;
                rug.shown[n[2]] = 0.001f;
                opening.add(new float[]{n[2], -0.03f * opening.size()});
                if (opening.size() == 1) app.sound(Sfx.OPEN, 1);
                rug.border();
                break;
            case World.N_NEW: { World.Unit u = w.byId(n[2]); if (u != null && !pieces.containsKey(u.id)) { Piece p = piece(u); p.woven = 0.01f; p.x = rug.left(n[3]); p.y = rug.top(n[3]); } if (o == 0) app.sound(Sfx.SOLDIER, 1); break; }
            case World.N_MOVE: { Piece p = pieces.get(n[2]); if (p != null && w.x(n[4]) != w.x(n[3])) p.flip = w.x(n[4]) < w.x(n[3]); if (see(n[4])) app.sound(w.land[n[4]] == World.WATER ? Sfx.SPLASH : p != null && (p.kind == World.RIDER) ? Sfx.HOOF : Sfx.STEP, 0.95f + 0.1f * (n[4] % 3)); break; }
            case World.N_HIT: {
                Piece a = pieces.get(n[1]);
                if (a != null && w.x(n[5]) != w.x(n[6])) a.flip = w.x(n[6]) < w.x(n[5]);
                if (phase == RIVALS && see(n[6])) show(n[6]);
                break;
            }
            case World.N_WEAVE: if (n[2] >= 0) rug.stale(n[2]); if (o == 0) app.sound(Sfx.WEAVE, 0.85f + 0.07f * Math.min(8, n[4])); break;
            case World.N_DONE: {
                for (int d = 0; d < 8; d++) rug.stale(w.next(n[2], d));
                rug.around(n[2]);
                if (o == 0) { app.sound(n[3] == World.ROAD ? Sfx.WEAVE : Sfx.DONE, 1); if (n[4] > 0) note("+" + n[4], "food", n[2], 0xFFF2CC); if (n[3] == World.GARDEN) note("+2", "star", n[2], 0xFFF2CC); }
                break;
            }
            case World.N_LEARNED: if (o == 0) { app.sound(Sfx.LEARN, 1); banner(Say.LEARN[n[2]] + " learned", "pages", 0, 0); } break;
            case World.N_FOUND: rug.all(); if (o == 0) { app.sound(Sfx.TOWN, 1); banner(town(n[3]) + " founded", "star", 0, 0); } else if (see(n[2])) banner(people(o) + " found a town", head(o), o, 0); break;
            case World.N_GROW: rug.all(); if (o == 0) { app.sound(Sfx.GROW, 0.9f + 0.05f * n[3]); note("+1", "star", w.towns.get(n[2]).at, 0xFFF2CC); } break;
            case World.N_TAKEN: rug.all(); show(w.towns.get(n[2]).at); app.sound(n[3] == 0 ? Sfx.LOSS : Sfx.TOWN, 1); banner(o == 0 ? "You take " + town(n[2]) : people(o) + " take " + town(n[2]), o == 0 ? "star" : head(o), o, n[3] == 0 ? 1 : 0); break;
            case World.N_FIND: rug.stale(n[2]); if (o == 0) { app.sound(Sfx.FIND, 1); banner(n[3] == World.BALE ? "A bale: 5 threads" : n[3] == World.BOOK ? "The old book teaches you a pattern" : "A camper joins you", "gift", 0, 0); } break;
            case World.N_THREADS: if (o == 0 && n[2] >= 0) note("+" + n[3], "thread", n[2], 0xFFF2CC); break;
            case World.N_MOOD:
                if (n[2] == 0 && n[4] != World.Y_TIME) { banner(people(o) + ": " + (w.war(0, o) ? "At war" : Say.MOOD[n[5] + 3]), head(o), o, n[3] < 0 ? 1 : 0); app.sound(n[3] < 0 ? Sfx.CROSS : Sfx.FRIEND, 1); }
                break;
            case World.N_HONOUR:
                if (turnedOver() && o > 0 && n[3] != 0 && w.p[0].met[o]) banner(people(o) + ": " + Say.HONOUR_SHORT[n[2]] + " +2", Say.HONOUR_ICON[n[2]], o, 0);
                else if (turnedOver() && (o == 0 || n[3] == 0)) banner(o == 0 ? Say.HONOUR_SHORT[n[2]] + ": +2 stars" : Say.HONOUR_SHORT[n[2]] + " lost: -2 stars", Say.HONOUR_ICON[n[2]], o < 0 ? 0 : o, o == 0 ? 0 : 1);
                break;
            case World.N_WONDER: rug.all(); app.sound(Sfx.WONDER, 1); banner(o == 0 ? "You finish the " + Say.WONDER[n[2]] : people(o) + " finish the " + Say.WONDER[n[2]], "star", o, o == 0 ? 0 : 1); if (o == 0) note("+" + w.wonderStars(), "star", n[3], 0xFFF2CC); break;
            case World.N_LOST: rug.all(); if (o == 0) banner("Your " + n[3] + " threads come back", "thread", 0, 0); break;
            case World.N_OUT: banner(o == 0 ? "Your last town is gone" : people(o) + " are gone", o == 0 ? "homes" : head(o), o, 1); break;
            case World.N_MEET: if (o == 0) { banner("You meet the " + Say.PEOPLE[w.p[n[2]].people], head(n[2]), n[2], 0); app.sound(Sfx.FRIEND, 1); } else if (n[2] == 0) { banner("You meet the " + Say.PEOPLE[w.p[o].people], head(o), o, 0); app.sound(Sfx.FRIEND, 1); } break;
            case World.N_FREE: rug.all(); break;
            case World.N_LAST: banner((o == 0 ? "You reach " : people(o) + " reach ") + w.goal + ": one last turn!", "star", o, 1); if (banners.size() > 1) { banners.add(0, banners.remove(banners.size() - 1)); bannerAge = 0; } app.sound(Sfx.GROW, 0.8f); break;
            default:
        }
    }
    /** At the very beginning everybody holds nothing; no word about that. */
    private boolean turnedOver() { return w.turn > 1 || w.now > 0; }
    String head(int o) { int m = o == 0 ? 0 : w.p[o].mood[0]; return Say.HEAD[w.p[o].people] + (m <= -2 ? 2 : m >= 1 || o == 0 ? 0 : 1); }

    private void during(int[] n, float k) {
        if (n[0] == World.N_MOVE) {
            Piece p = pieces.get(n[2]);
            if (p == null) return;
            float e = k * k * (3 - 2 * k), x0 = rug.left(n[3]), y0 = rug.top(n[3]), x1 = rug.left(n[4]), y1 = rug.top(n[4]);
            p.x = x0 + (x1 - x0) * e;
            p.y = y0 + (y1 - y0) * e - (float) Math.sin(k * Math.PI) * 4;
            p.afloat = w.land[k < 0.5f ? n[3] : n[4]] == World.WATER;
        } else if (n[0] == World.N_HIT) {
            Piece a = pieces.get(n[1]), b = pieces.get(n[2]);
            float x0 = rug.left(n[5]), y0 = rug.top(n[5]), x1 = rug.left(n[6]), y1 = rug.top(n[6]);
            float go = k < 0.4f ? k / 0.4f : 1 - (k - 0.4f) / 0.6f;
            if (a != null && a.kind != World.ARCHER) { a.x = x0 + (x1 - x0) * 0.5f * go * go; a.y = y0 + (y1 - y0) * 0.5f * go * go; }
            if (b != null && k >= 0.4f && k < 0.75f) { b.x = x1 + (x1 - x0) * 0.12f * (float) Math.sin((k - 0.4f) / 0.35f * Math.PI); b.y = y1 + (y1 - y0) * 0.12f * (float) Math.sin((k - 0.4f) / 0.35f * Math.PI); }
            if (k >= 0.4f && n[0] == World.N_HIT && !struck) {
                struck = true;
                if (b != null) b.hearts -= n[3];
                if (a != null) a.hearts -= n[4];
                note("-" + n[3], "heart", n[6], 0xFFD0C0);
                if (n[4] > 0) note("-" + n[4], "heart", n[5], 0xFFD0C0);
                if (n[7] == 1 && see(n[6])) note("Together +1", null, n[6], 0xFFF2CC);
                if (n[8] > 0 && see(n[6])) note(w.townAt(n[6]) >= 0 ? n[8] == 2 ? "Walls -2" : "Town -1" : "Shelter -1", null, n[6], 0xD8E6EE);
                app.sound(a != null && a.kind == World.ARCHER ? Sfx.ARROW : a != null && a.kind == World.ELEPHANT ? Sfx.STOMP : Sfx.HIT, 1);
                app.tick(0.5f);
            }
        }
    }
    private boolean struck;

    private void finish(int[] n) {
        switch (n[0]) {
            case World.N_MOVE: { Piece p = pieces.get(n[2]); if (p != null) { p.x = rug.left(n[4]); p.y = rug.top(n[4]); p.afloat = w.land[n[4]] == World.WATER; } fresh = true; break; }
            case World.N_HIT: {
                if (!struck) { Piece a = pieces.get(n[1]), b = pieces.get(n[2]); if (b != null) b.hearts -= n[3]; if (a != null) a.hearts -= n[4]; }
                struck = false;
                Piece a = pieces.get(n[1]), b = pieces.get(n[2]);
                if (a != null) { a.x = rug.left(n[5]); a.y = rug.top(n[5]); }
                if (b != null) { b.x = rug.left(n[6]); b.y = rug.top(n[6]); }
                break;
            }
            case World.N_STONE: { Piece p = pieces.get(n[3]); if (p != null) p.hearts--; note("-1", "heart", n[4], 0xFFD0C0); if (see(n[4])) app.sound(Sfx.HIT, 1.3f); break; }
            case World.N_GONE: { Piece p = pieces.get(n[2]); if (p != null) { if (n[1] == 0 && phase == RIVALS && n[4] > 0) banner(people(n[4]) + " beat your " + Say.SOLDIER[p.kind], "sword", n[4], 1); p.going = true; if (see(n[3])) app.sound(Sfx.GONE, 1); } break; }
            default:
        }
    }

    // ---- The rivals ----------------------------------------------------------------------------------------------------------------------------

    private void rivals() {
        long t0 = System.nanoTime();
        while (System.nanoTime() - t0 < 7000000L) {
            if (w.winner >= 0 && lesson != null) { phase = PLAY; lesson.finished(this, w.winner == 0); return; }
            if (w.winner >= 0) { gains(); phase = LAST; since = 0; dirty = true; return; }
            if (w.now == 0) { phase = ROW; since = 0; app.sound(Sfx.COMB, 1); return; }
            boolean more = steps++ < 300 && minds[w.now].step(w);
            if (!more) { steps = 0; w.end(); }
            boolean show = false;
            for (int[] n : w.news) if (length(n) > 0) show = true;
            listen();
            if (show) return;
        }
    }
    private int steps;

    /** The finished turn becomes a row of the border. */
    private void row(float dt) {
        rug.rows = Math.min(w.turn - 1, rug.rows + dt * 3.2f);
        rug.border();
        fresh = true;
        if (rug.rows < w.turn - 1 && lesson == null) return;
        phase = PLAY;
        since = 0;
        dirty = true;
        for (World.Unit u : w.units) { Piece p = pieces.get(u.id); if (p != null) p.hearts = u.hearts; }
        past.clear();
        hurry = 1;
        gains();
        app.sound(Sfx.TURN, 1);
        app.store();
    }

    private int upTo;
    private void last(float dt) {
        if (since < 0.5f) return;
        if (!rug.open) { rug.open = true; page = NONE; drop(); banners.clear(); upTo = w.h; { float room = app.h - (ui.top + ui.bottom + After.TALL + 12 + (number >= 0 && w.winner == 0 && app.save.won[number] <= 0 ? 26 : 0)) * ui.s, k = Math.min(app.w / (rug.land.w + 8f), room / (rug.land.h + 10f)); glideTo(rug.land.w / 2f, rug.land.h / 2f + (app.h / 2f - ui.top * ui.s - room / 2) / k, k); } for (int i = 0; i < rug.shown.length; i++) if (!w.p[0].seen[i]) rug.shown[i] = 0; }
        rug.rows = Math.min(w.rows, rug.rows + dt * Math.max(4, w.rows * 0.4f));
        rug.border();
        for (int i = 0; i < rug.shown.length; i++) if (rug.shown[i] < 1) { float k = (since - 0.7f - 1.6f * (w.h - 1 - w.y(i)) / w.h) / 0.5f; if (k > rug.shown[i]) { rug.shown[i] = Math.min(1, k); rug.stale(i); if (k >= 1) rug.around(i); } }
        fresh = true;
        if ((int) (since * 5) != (int) ((since - dt) * 5)) app.sound(Sfx.COMB, 1 + since * 0.05f);
        if (rug.rows >= w.rows && since > 3.0f) { phase = OVER; since = 0; dirty = true; app.over(this); }
    }

    /** Pixels a knot at which the whole carpet fits between the header and the lower edge. */
    float whole() { return Math.min(app.w / (rug.land.w + 8f), app.h * 0.80f / (rug.land.h + 4f)); }

    // ---- Camera -----------------------------------------------------------------------------------------------------------------------------------

    void glideTo(float x, float y, float zoom) { gx = x; gy = y; gz = zoom; glide = true; vx = vy = 0; }
    /** Moves the view if a tile cannot be seen well. */
    void show(int i) {
        float x = rug.left(i) + T / 2f, y = rug.top(i) + T / 2f, sx = app.w / 2f + (x - cx) * z, sy = app.h / 2f + (y - cy) * z;
        if (sx > T * z && sx < app.w - T * z && sy > Math.max(app.h * 0.16f, Panel.headerEnd(ui) * ui.s + T * z * 0.5f) && sy < app.h * 0.62f) return;
        glideTo(x, y + app.h * 0.06f / z, z);
    }
    private void camera(float dt) {
        if (glide) {
            float k = 1 - (float) Math.exp(-dt * 7);
            cx += (gx - cx) * k; cy += (gy - cy) * k; z += (gz - z) * k;
            if (Math.abs(gx - cx) + Math.abs(gy - cy) < 0.3f && Math.abs(gz - z) < 0.01f) glide = false;
        } else if (fingers == 0) {
            cx += vx * dt; cy += vy * dt;
            float k = (float) Math.exp(-dt * 5);
            vx *= k; vy *= k;
        }
        if (phase == LAST || phase == OVER) return;
        float hw = app.w / 2f / z, hh = app.h / 2f / z, up = Math.max(app.h * 0.10f, (Panel.headerEnd(ui) - 6) * ui.s) / z, down = app.h * 0.24f / z;
        cx = clamp(cx, hw - 12, rug.land.w - hw + 12);
        cy = clamp(cy, hh - up - 6, rug.land.h - hh + down);
    }
    private static float clamp(float v, float a, float b) { return a > b ? (a + b) / 2 : Math.max(a, Math.min(b, v)); }

    // ---- Fingers -----------------------------------------------------------------------------------------------------------------------------------------

    private int fingers;
    private final float[] fx = new float[2], fy = new float[2];
    private final int[] fid = {-1, -1};
    private float sx, sy, moved, downAt, lastT;
    private boolean pinched;
    String held;
    private float heldFor;
    /** This touch has woven already, when it came down; lifting the finger does nothing more. */
    private boolean woven;

    public void touch(int what, int id, float x, float y, float t) {
        if (what == App.DOWN) {
            hurry = phase == RIVALS || phase == ROW ? 5 : 1;
            if (fingers == 0) {
                String b = ui.at(x, y);
                if (b != null) { ui.pressed = b; dirty = true; app.sound(Sfx.TAP, 1); woven = b.equals("weave"); if (woven) { held = b; heldFor = 0; press(b); } return; }
                if (page != NONE) return;
                sx = x; sy = y; moved = 0; downAt = t; pinched = false;
                vx = vy = 0;
            }
            if (fingers < 2) { fid[fingers] = id; fx[fingers] = x; fy[fingers] = y; fingers++; if (fingers == 2) pinched = true; }
            glide = false;
            lastT = t;
            return;
        }
        int k = fid[0] == id && fingers > 0 ? 0 : fid[1] == id && fingers > 1 ? 1 : -1;
        if (what == App.MOVE) {
            if (k < 0) { if (ui.pressed != null && !ui.pressed.equals(ui.at(x, y)) && held == null) { ui.pressed = null; dirty = true; } return; }
            float dx = x - fx[k], dy = y - fy[k];
            if (fingers == 2) {
                float ox = fx[1 - k], oy = fy[1 - k], before = (float) Math.hypot(fx[k] - ox, fy[k] - oy), after = (float) Math.hypot(x - ox, y - oy);
                float mx = (x + ox) / 2, my = (y + oy) / 2, kx = cx + (mx - app.w / 2f) / z, ky = cy + (my - app.h / 2f) / z;
                if (before > 10 && phase != LAST) { z = clamp(z * after / before, whole() * 0.96f, 9f * ui.s / 4.5f); cx = kx - (mx - app.w / 2f) / z; cy = ky - (my - app.h / 2f) / z; }
                cx -= dx / 2 / z; cy -= dy / 2 / z;
            } else {
                moved += Math.abs(dx) + Math.abs(dy);
                if (moved > 3 * ui.s) {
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
            boolean again = woven && b != null && b.equals("weave");
            ui.pressed = null; held = null; dirty = true;
            if (what == App.UP && b != null && !again && b.equals(ui.at(x, y))) press(b);
            return;
        }
        if (k == 0) { fid[0] = fid[1]; fx[0] = fx[1]; fy[0] = fy[1]; }
        fingers--;
        if (t - lastT > 0.08f) vx = vy = 0;
        if (what == App.UP && fingers == 0 && !pinched && moved <= 3 * ui.s && t - downAt < 0.6f) {
            if (phase == OVER) return;
            int tx = (int) Math.floor((cx + (x - app.w / 2f) / z - Rug.SIDE) / T), ty = (int) Math.floor((cy + (y - app.h / 2f) / z - Rug.END) / T);
            if (tx >= 0 && ty >= 0 && tx < w.w && ty < w.h) tap(ty * w.w + tx); else drop();
        }
    }

    // ---- What a tap means ----------------------------------------------------------------------------------------------------------------------------------

    public void drop() { soldier = tile = kind = aim = -1; reach = null; dirty = fresh = true; }

    /** Lets everything that is still moving arrive at once. */
    void settle() { while (busy()) play(10); }

    public void tap(int i) {
        if (!mine() || page != NONE) return;
        settle();
        if (lesson != null && !lesson.free()) return;
        World.Unit u = soldier >= 0 ? w.byId(soldier) : null, v = w.unit(i);
        if (u != null) {
            if (v != null && v.owner != 0 && see(i) && w.mayHit(u, v)) {
                if (aim == i) strike(); else { aim = i; dirty = fresh = true; app.sound(Sfx.TAP, 1.2f); }
                return;
            }
            if (reach != null && reach[i] > 0) { walk(u, i); return; }
            if (i == u.at) { soldier = -1; reach = null; aim = -1; if (choices(i).isEmpty() && w.townAt(i) < 0) { drop(); return; } pick(i); return; }
        }
        if (tile == i && kind >= 0 && w.may(0, i, kind)) { press("weave"); return; }
        aim = -1;
        if (!see(i)) { drop(); app.sound(Sfx.TAP, 0.8f); return; }
        boolean ready = v != null && v.owner == 0 && (!v.moved && !v.acted || !v.acted && target(v));
        if (v != null && (v.owner != 0 || ready || choices(i).isEmpty()) && soldier != v.id && tile != i) choose(v);
        else pick(i);
        app.sound(Sfx.TAP, 1);
    }
    /** Whether a soldier has somebody to strike from where it stands. */
    boolean target(World.Unit u) { for (World.Unit v : w.units) if (v.owner != u.owner && w.war(u.owner, v.owner) && w.mayHit(u, v)) return true; return false; }

    public void choose(World.Unit u) { drop(); soldier = u.id; if (u.owner == 0) reach = w.walk(u); if (w.may(0, u.at, World.TOWN) && u.owner == 0) kind = World.TOWN; show(u.at); }
    public void pick(int i) {
        drop();
        tile = i;
        ArrayList<Integer> c = choices(i);
        if (!c.isEmpty()) kind = c.get(0);
        if (w.plan[i] != 0 && c.contains((int) w.plan[i])) kind = w.plan[i];
        show(i);
    }

    private void remember() { past.add(w.copy()); if (past.size() > 30) past.remove(0); }

    private void walk(World.Unit u, int to) {
        remember();
        int seen = w.p[0].seenCount;
        w.move(u, to);
        listen();
        if (w.p[0].seenCount != seen) past.clear();
        aim = -1;
        reach = null;
        if (w.byId(u.id) == null || u.acted || !target(u) && !w.may(0, to, World.TOWN)) drop();
        else choose(u);
        after();
    }
    private void strike() {
        World.Unit u = w.byId(soldier), v = w.unit(aim);
        if (u == null || v == null) return;
        w.strike(u, v);
        listen();
        past.clear();
        drop();
        after();
    }
    /** After anything the person has done. */
    void after() { dirty = fresh = true; cat = null; since = 0; if (lesson == null) app.store(); }

    /** Everything that can be woven on a tile now, best first. */
    public ArrayList<Integer> choices(int i) {
        ArrayList<Integer> l = new ArrayList<Integer>();
        if (!mine() || i < 0) return l;
        int[] order = {World.TOWN, World.WORK, World.UNIT, World.UNIT + 1, World.UNIT + 2, World.UNIT + 3, World.UNIT + 4, World.FEAST, World.WALL, World.MILL, World.BAZAAR, World.GARDEN, World.PLOT,
            World.WONDER + w.wonders[0], World.WONDER + w.wonders[1], World.WONDER + w.wonders[2], World.ROAD};
        for (int k : order) if (w.may(0, i, k)) l.add(k);
        if (l.contains(World.ROAD) && unlearned(i)) l.add(0, World.WORK);
        return l;
    }

    /** Something grows here that the person cannot use yet. */
    boolean unlearned(int i) { int n = World.pattern(w.item[i]); return n >= 0 && w.work[i] == 0 && w.owner(i) == 0 && w.item[i] <= World.STONE && !w.p[0].knows(n); }

    int weaveAt() { return soldier >= 0 ? w.byId(soldier).at : tile; }

    /** A button of the table was pressed. */
    public void press(String b) {
        if (b.equals("weave")) {
            if (!mine()) return;
            settle();
            int i = soldier < 0 && tile < 0 ? -1 : weaveAt();
            if (page == PATTERNS) {
                if (pattern < 0) return;
                remember();
                if (!w.learn(0, pattern)) { past.remove(past.size() - 1); no(); return; }
                if (w.p[0].knows(pattern)) { held = null; pattern = -1; }
            } else {
                if (i < 0 || kind < 0) return;
                remember();
                int before = w.towns.size();
                if (!w.weave(0, i, kind)) { past.remove(past.size() - 1); no(); return; }
                if (w.plan[i] != kind) {
                    // Finished.
                    held = null;
                    app.tick(0.4f);
                    if (w.towns.size() != before) { listen(); settle(); pick(i); }
                    else { ArrayList<Integer> c = choices(i); if (c.isEmpty()) drop(); else if (!c.contains(kind)) kind = c.get(0); }
                }
            }
            listen();
            after();
            return;
        }
        if (b.startsWith("kind")) { kind = Integer.parseInt(b.substring(4)); if (soldier >= 0 && kind != World.TOWN) { int i = w.byId(soldier).at; drop(); tile = i; kind = Integer.parseInt(b.substring(4)); } dirty = true; return; }
        if (b.equals("unpick")) { remember(); w.unpick(0, tile); rug.stale(tile); app.sound(Sfx.GONE, 1.2f); after(); return; }
        if (b.equals("strike")) { strike(); return; }
        if (b.equals("land")) { int i = w.byId(soldier).at; pick(i); return; }
        if (b.equals("war")) { int o = w.owner(tile); w.mood(0, o, -6, World.Y_STRUCK); w.mood(o, 0, -6, World.Y_STRUCK); past.clear(); listen(); after(); return; }
        if (b.equals("learnit")) { int k = World.pattern(w.item[tile]); page = PATTERNS; pattern = k; dirty = true; return; }
        if (b.equals("end")) { end(); return; }
        if (b.equals("undo")) { if (past.isEmpty() || !mine()) return; settle(); w = past.remove(past.size() - 1); w.news = new ArrayList<int[]>(); rug.w = w; rug.all(); pieces.clear(); for (World.Unit u : w.units) piece(u); int t = tile, k = kind; drop(); if (t >= 0) { pick(t); if (choices(t).contains(k)) kind = k; } app.sound(Sfx.GONE, 1.3f); after(); return; }
        if (b.equals("cat")) { cat = null; idea(false); return; }
        if (b.equals("patterns")) { page = PATTERNS; pattern = -1; for (int k = 0; k < World.LEARNINGS; k++) if (w.mayLearn(0, k) && w.p[0].learn[k] > 0) pattern = k; dirty = true; return; }
        if (b.startsWith("p:")) { cat = null; pattern = Integer.parseInt(b.substring(2)); dirty = true; return; }
        if (b.startsWith("head")) { who = Integer.parseInt(b.substring(4)); page = who == 0 ? STARS : RIVAL; dirty = true; return; }
        if (b.equals("stars")) { page = STARS; dirty = true; return; }
        if (b.equals("give")) { if (mine() && w.give(0, who)) { past.clear(); listen(); after(); } else no(); return; }
        if (b.startsWith("gift")) { settle(); w.take(0, Integer.parseInt(b.substring(4))); page = NONE; past.clear(); app.sound(Sfx.DONE, 1.1f); listen(); after(); return; }
        if (b.equals("menu")) { page = MENU; dirty = true; return; }
        if (b.equals("close")) { page = NONE; since = 0; dirty = true; return; }
        if (b.startsWith("soon")) {
            int[] s = soon().get(Integer.parseInt(b.substring(4)));
            if (s[0] < 0) { page = PATTERNS; pattern = s[1]; } else { int k = s[1]; if (w.plan[s[0]] == World.TOWN && w.unit(s[0]) != null && w.unit(s[0]).owner == 0) choose(w.unit(s[0])); else { pick(s[0]); if (k > 0) kind = k; } }
            dirty = true;
            return;
        }
        app.press(b);
    }
    private void no() { app.sound(Sfx.NO, 1); held = null; }

    /** What the others won in stars since the person's last turn, all together and by kind. */
    final int[] gain = new int[4];
    private final int[][] more = new int[4][4];
    private int[][] was = new int[4][4];
    private void gains() {
        for (int i = 0; i < w.players; i++) { int[] f = Panel.from(w, i); gain[i] = 0; for (int k = 0; k < 4; k++) { more[i][k] = f[k] - was[i][k]; gain[i] += more[i][k]; } }
        gain[0] = 0;
    }
    private int warned, spoke;
    String gained(int o) {
        String[] n = {"town size", "gardens", "wonder", "honours"};
        String s = "";
        for (int k = 0; k < 4; k++) if (more[o][k] != 0) s += (s.length() > 0 ? ", " : "") + (more[o][k] > 0 ? "+" : "") + more[o][k] + " " + n[k];
        return s;
    }

    public void end() {
        if (!mine()) return;
        settle();
        if (!w.p[0].gifts.isEmpty()) { page = GIFT; dirty = true; return; }
        if (lesson != null) { lesson.ended(this); if (phase != PLAY) return; }
        if (app.save.coach && lesson == null && warned != w.turn && w.p[0].threads > Math.max(2, w.p[0].income * 0.8f) && new Mind(0, Mind.even(), 1, 7).idea(w) != null) {
            warned = w.turn;
            drop();
            auto = false;
            say(w.p[0].threads + " threads are left. Weave first? Or tap End turn again.");
            return;
        }
        idle += w.p[0].threads; turns++;
        for (int i = 0; i < w.players; i++) { was[i] = Panel.from(w, i); gain[i] = 0; }
        drop();
        cat = null;
        app.sound(Sfx.SHUTTLE, 1);
        w.end();
        listen();
        phase = RIVALS;
        steps = 0;
        since = 0;
        dirty = true;
    }

    /** What will be finished soon: {tile or -1, kind or pattern, threads still missing}, nearest first; growth of towns has kind 0. */
    ArrayList<int[]> soon() {
        ArrayList<int[]> l = new ArrayList<int[]>();
        for (int i = 0; i < w.plan.length; i++) if (w.plan[i] != 0 && w.planOwner(i) == 0) l.add(new int[]{i, w.plan[i], w.cost(0, i, w.plan[i]) - w.done[i]});
        for (int k = 0; k < World.LEARNINGS; k++) if (w.p[0].learn[k] > 0) l.add(new int[]{-1, k, w.learnCost(0, k) - w.p[0].learn[k]});
        for (World.Town t : w.towns) if (t.owner == 0 && t.size < World.MOST) l.add(new int[]{t.at, 0, t.need() - t.food});
        for (int i = 1; i < l.size(); i++) for (int j = i; j > 0 && rank(l.get(j)) < rank(l.get(j - 1)); j--) { int[] x = l.get(j); l.set(j, l.get(j - 1)); l.set(j - 1, x); }
        return l;
    }
    private static int rank(int[] s) { return s[2] * 4 + (s[1] == 0 && s[0] >= 0 ? 1 : 0); }

    // ---- The cat ------------------------------------------------------------------------------------------------------------------------------------------------

    /** Points at something sensible to do, and says why in a few words. */
    void idea(boolean quiet) {
        if (!mine() || busy()) return;
        auto = quiet;
        // Soldiers first, tried out on a copy.
        World c = w.copy();
        c.news = new ArrayList<int[]>();
        c.p[0].threads = 0;
        c.p[0].gifts.clear();
        // What only needs what is already in hand comes first.
        for (int i = 0; i < w.plan.length; i++) if ((w.plan[i] >= World.WONDER && w.plan[i] < World.UNIT || w.plan[i] == World.TOWN) && w.planOwner(i) == 0 && w.may(0, i, w.plan[i])) {
            int k = w.plan[i], left = w.cost(0, i, k) - w.done[i];
            if (left > w.p[0].threads) continue;
            World.Unit u = w.unit(i);
            if (k == World.TOWN && u != null) choose(u); else pick(i);
            kind = k; point = -1;
            say((k == World.TOWN ? "The new town" : "The " + Say.WONDER[k - World.WONDER]) + " needs only " + left + " more. Finish it!");
            return;
        }
        float[] taste = Mind.even();
        // Roads are for joining towns.
        if (w.count(0) < 2) taste[Mind.TRADE] = 0.1f;
        Mind m = new Mind(0, taste, 1, 7);
        int[] go = null;
        for (int n = 0; n < 3 && go == null && m.step(c); n++) for (int[] e : c.news) if (go == null && (e[0] == World.N_MOVE || e[0] == World.N_HIT)) go = e;
        int[] buy = w.p[0].threads > 0 ? m.idea(w) : null;
        // With much in hand, weaving comes before looking around.
        if (go != null && buy != null && go[0] == World.N_MOVE && w.p[0].threads > w.p[0].income * 1.2f && w.item[go[4]] < World.SPRING && w.townAt(go[4]) < 0) go = null;
        // On the last turn only a walk that founds a town is worth anything.
        if (go != null && w.turn >= w.last() && go[0] == World.N_MOVE && w.item[go[4]] != World.SPRING) go = null;
        // Asked again without having followed him: something else, if there is anything.
        String same = go == null ? "" : w.turn + ":" + go[0] + ":" + go[2] + ":" + go[4];
        if (go != null && !quiet && same.equals(said) && buy != null) { go = null; said = ""; } else if (!quiet) said = same;
        // A town that can be founded comes before walking away from the spring.
        if (buy != null && (buy[0] >= 0 && buy[1] == World.TOWN || quiet && w.turn == 1)) go = null;
        boolean first = quiet && w.turn <= 2;
        if (go != null) {
            World.Unit u = w.byId(go[0] == World.N_MOVE ? go[2] : go[1]);
            if (u != null) {
                boolean hit = go[0] == World.N_HIT;
                String why = hit ? go[7] == 1 ? "Two against one hits harder." : "A good moment to strike." : w.item[go[4]] == World.SPRING ? "A spring! A town can grow there." : w.item[go[4]] >= World.BALE ? "Something lies there. Fetch it!" : w.townAt(go[4]) >= 0 && w.owner(go[4]) == 0 ? "Guard the town." : w.count(0) < 2 ? "Look for a blue star: a town can grow there." : "See what is out there.";
                choose(u);
                if (hit) aim = go[6];
                point = hit ? go[6] : go[4];
                show(point);
                say(first ? "Walk on: tap the biggest gold sign." : why);
                return;
            }
        }
        if (buy != null) {
            point = -1;
            if (buy[0] < 0) { drop(); if (!quiet) { page = PATTERNS; pattern = buy[1]; } else pattern = buy[1]; say(quiet ? "Open the book: learn " + Say.LEARN[buy[1]] + "." : w.turn >= w.last() ? Say.because(w, -1, buy[1]) : Say.LEARN_DOES[buy[1]]); }
            else {
                World.Unit u = w.unit(buy[0]);
                if (buy[1] == World.TOWN && u != null) choose(u); else pick(buy[0]);
                kind = buy[1];
                say(first && buy[1] == World.WORK ? "Tap Weave to put threads in. Food makes the town grow!" : Say.because(w, buy[0], buy[1]));
            }
            return;
        }
        point = -1;
        drop();
        say(first ? "That was your turn. Now tap End turn." : "All done. End the turn.");
    }
    public int point = -1;
    private String said = "";
    void say(String t) { cat = t; catFor = auto ? 9 : 7; dirty = fresh = true; app.sound(Sfx.CAT, 1); }

    // ---- Drawing ---------------------------------------------------------------------------------------------------------------------------------------------------

    private void lay() {
        rug.lay();
        Cloth v = rug.view;
        int gold = Cloth.wool(0xF6C84A), dark = Cloth.wool(Look.WALNUT), red = Cloth.wool(0xD8402E), ivory = Cloth.wool(0xFFF4D8);
        World.Unit s = soldier >= 0 ? w.byId(soldier) : null;
        int sel = s != null ? s.at : tile;
        if (reach != null && s != null) for (int i = 0; i < reach.length; i++) if (reach[i] > 0) {
            int x = rug.left(i) + T / 2, y = rug.top(i) + T / 2, r = i == point && cat != null ? 7 : 4;
            v.diamond(x, y, r + 1, dark); v.diamond(x, y, r, gold); if (i == point && cat != null) v.diamond(x, y, 3, ivory);
        }
        if (sel >= 0) corners(v, sel, gold, dark);
        for (int pass = 0; pass < 2; pass++) for (int y = 0; y < w.h; y++) for (Piece p : pieces.values()) {
            boolean moving = now != null && (now[0] == World.N_MOVE && now[2] == p.id || now[0] == World.N_HIT && (now[1] == p.id || now[2] == p.id));
            if ((pass == 1) != moving || pass == 0 && Math.floorDiv(Math.round(p.y) - Rug.END + T / 2, T) != y || pass == 1 && y > 0) continue;
            int i = here(p);
            if (i >= 0 && !see(i) || i >= 0 && rug.shown[i] < 0.9f) continue;
            boolean ready = p.owner == 0 && mine() && !p.u.moved && !p.u.acted;
            boolean tired = p.owner == 0 && mine() && p.u.acted;
            int step = moving ? (int) (clock * 14) & 1 : (int) (clock / 0.9f + p.id * 0.37f) & 1;
            rug.soldier(p.u, Math.round(p.x + p.aside), Math.round(p.y) - (ready && (int) (clock / 0.45f + p.id * 0.5f) % 4 == 0 ? 1 : 0), step, p.flip, tired, p.afloat, p.woven, p.hearts);
        }
        if (s != null && s.owner == 0 && !s.acted) for (World.Unit e : w.units) if (e.owner != 0 && see(e.at) && w.mayHit(s, e)) {
            if (!w.war(0, e.owner) && aim != e.at) continue;
            corners(v, e.at, red, dark);
        }
        if (now != null && now[0] == World.N_HIT) {
            Piece a = pieces.get(now[1]);
            if (a != null && a.kind == World.ARCHER && at < 0.2f) {
                float k = at / 0.18f;
                int x0 = rug.left(now[5]) + T / 2, y0 = rug.top(now[5]) + T / 2, x1 = rug.left(now[6]) + T / 2, y1 = rug.top(now[6]) + T / 2;
                int ax = Math.round(x0 + (x1 - x0) * Math.min(1, k)), ay = Math.round(y0 + (y1 - y0) * Math.min(1, k)), bx = Math.round(x0 + (x1 - x0) * Math.max(0, k - 0.3f)), by = Math.round(y0 + (y1 - y0) * Math.max(0, k - 0.3f));
                v.line(bx, by, ax, ay, 3, dark); v.line(bx, by, ax, ay, 1, ivory);
            }
        }
    }
    private int here(Piece p) { int x = Math.floorDiv(Math.round(p.x) - Rug.SIDE + T / 2, T), y = Math.floorDiv(Math.round(p.y) - Rug.END + T / 2, T); return x < 0 || y < 0 || x >= w.w || y >= w.h ? -1 : y * w.w + x; }
    private void corners(Cloth v, int i, int c, int d) {
        int x = rug.left(i), y = rug.top(i), e = T, l = 9;
        for (int p = 0; p < 2; p++) {
            int t = p == 0 ? 4 : 2, o = p == 0 ? 0 : 1, k = p == 0 ? d : c, n = l - 2 * o;
            v.rect(x + o, y + o, n, t, k); v.rect(x + o, y + o, t, n, k); v.rect(x + e - o - n, y + o, n, t, k); v.rect(x + e - o - t, y + o, t, n, k);
            v.rect(x + o, y + e - o - t, n, t, k); v.rect(x + o, y + e - o - n, t, n, k); v.rect(x + e - o - n, y + e - o - t, n, t, k); v.rect(x + e - o - t, y + e - o - n, t, n, k);
        }
    }

    public void draw(Loom loom) {
        if (rug.tie()) fresh = true;
        if (texture < 0) { texture = app.gl.texture(rug.view.w, rug.view.h, null, false); fresh = true; }
        // Only what can be seen is sent; after a move of the view the rest follows.
        int a = Math.max(0, (int) Math.floor(cy - app.h / 2f / z) - 12), b = Math.min(rug.view.h, (int) Math.ceil(cy + app.h / 2f / z) + 12);
        if (b <= a) { a = 0; b = rug.view.h; }
        if (fresh || a < sentA || b > sentB) {
            if (fresh) lay();
            if (!fresh) { a = 0; b = rug.view.h; }
            app.gl.renew(texture, rug.view.w, a, b - a, rug.view.a);
            sentA = a; sentB = b;
            fresh = false;
        }
        float dim = page != NONE ? 0.5f : 0;
        loom.cloth(texture, rug.view.w, rug.view.h, app.w / 2f - cx * z, app.h / 2f - cy * z, z, 1.1f, 1, dim, true);
    }
    private int sentA = 9999, sentB = -1;

    /** Where a tile's middle is on the screen, in the measure of the buttons. */
    float sx(float knot) { return (app.w / 2f + (knot - cx) * z) / ui.s; }
    float sy(float knot) { return (app.h / 2f + (knot - cy) * z) / ui.s; }

    /** For checks: a computer player takes the person's turn; `ends` also ends it. */
    public void robot(Mind m, boolean ends) {
        settle();
        page = NONE;
        drop();
        for (int n = 0; n < 300 && w.winner < 0 && m.step(w); n++) { }
        listen();
        page = NONE;
        after();
        if (ends) end();
    }

    /** For checks: what the cat says when asked now. */
    public String asks() { settle(); page = NONE; cat = null; idea(false); String s = cat; page = NONE; drop(); return s; }

    /** For checks: one thing at a time. */
    public boolean robot(Mind m) { settle(); page = NONE; drop(); boolean on = m.step(w); listen(); after(); return on; }

    public String write() { return idle + " " + turns + "|" + Store.write(w); }
}
