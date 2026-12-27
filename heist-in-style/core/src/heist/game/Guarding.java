package heist.game;

import heist.audio.Sound;
import heist.gfx.*;
import heist.sim.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** The other side: you set the guards, the gang tries to get in. */
final class Guarding implements Play.Host {
    private static final int B_BACK = 300, B_NIGHT = 301, B_NEXT = 302, B_FIX = 303, B_HOME = 304, B_ITEM = 320;
    private static final int SET = 0, THINK = 1, WATCH = 2, RESULT = 3, LOAD = 4;
    static final String[] NAME = {"guard", "dog", "camera", "metal gate", "laser"};
    private final App app; final int number; Defence d; private int mode = LOAD; private Job j; private Night night; private Scene sc; private Play film; private float now, clock, age, sayT; private String say = ""; private int saidInk;
    private final Actor[] small = new Actor[8]; private final Thing gate = new Thing(), laser = new Thing(); private final float[] m = new float[12];
    private int hold = -1, press = -1; private boolean end, moved, fresh; private float mx, my, sx, sy; private int over = -1; private final Defence.Item was = new Defence.Item(0);
    private volatile List<Plan[]> early; /** What the gang comes to: a plan, or an empty one for giving up. */ private volatile Plan[] verdict; private volatile Defence loaded; private int tries, stars; private List<Plan[]> shows; private boolean robbed; private boolean gone;

    Guarding(final App app, final int n) {
        this.app = app; number = n; Kit k = app.kit(); for (int i = 0; i < small.length; i++) small[i] = new Actor(k.people, i % 2); gate.of(Thing.PLASTIC, .9f).box(-.42f, 1.02f, 0, .16f, 2.04f, .3f, .016f).box(.42f, 1.02f, 0, .16f, 2.04f, .3f, .016f).box(0, 2.10f, 0, 1.0f, .16f, .3f, .016f); laser.of(Thing.PLASTIC, 1.4f).box(0, .05f, 0, .9f, .12f, .3f, .016f).box(0, 2.1f, 0, .9f, .12f, .3f, .016f); laser.of(Thing.METAL, 3); for (int i = 0; i < 4; i++) laser.ball(-.33f + i * .22f, .05f, .1f, .05f, .05f, .05f, 0).ball(-.33f + i * .22f, 2.1f, .1f, .05f, .05f, .05f, 0); laser.of(Thing.DENSE, .5f); for (int i = 0; i < 4; i++) laser.rod(.01f, -.33f + i * .22f, .1f, .1f, -.33f + i * .22f, 2.05f, .1f);
        String[] all = app.guards(); if (n < all.length) { d = new Defence(all[n].split("\n")); show(); mode = SET; } else { Thread t = new Thread("museum") { public void run() { for (int s = 0; ; s++) { Defence q = Defence.make(n, s); if (q != null) { loaded = q; return; } } } }; t.setDaemon(true); t.start(); }
    }
    private void show() { if (sc != null) app.drop(sc); j = d.job(); night = new Night(j); sc = new Scene(j, app.kit()); sc.cast.plans = night.plan; now = 0; }

    // Play.Host, for the film of the gang
    public void sound(int e, float pan) { app.sound(e, pan); } public void done(Play p) { robbed = true; result(); } public void leave() { } public void idea(Play p) { } public Kit kit() { return app.kit(); } public boolean busy() { return false; }

    private void result() { mode = RESULT; age = 0; film = null; if (!robbed) gap = null; int u = d.used(); stars = robbed ? 0 : u <= d.few ? 3 : u == d.few + 1 ? 2 : 1; app.sound.scene(robbed ? Sound.PLAN : Sound.WON, number % 8); app.sound(robbed ? 207 : 204, 0); if (!robbed && !gone) { gone = true; app.guarded(stars); } }
    private void open() {
        if (d.used() == 0) { say("put a guard in first", Pen.RED); return; } mode = THINK; age = 0; early = null; verdict = null; tries = -1; robbed = false; shows = new ArrayList<Plan[]>(); final Job job = d.job(), empty = d.empty; app.sound(203, 0);
        Thread t = new Thread("gang") { public void run() {
            // what goes wrong for them: ways that would do in an empty house
            List<Plan[]> fails = new ArrayList<Plan[]>(); List<Integer> when = new ArrayList<Integer>(); Night n = new Night(job); for (int i = 0; i < 14; i++) { Solver s = new Solver(empty, 50 + i); s.far = 120; if (!s.solve(4, false)) continue; for (int k = 0; k < n.plan.length; k++) n.plan[k].set(s.best[k]); n.changed(0); int c = n.caught(); if (c < 0 || when.contains(c)) continue; Plan[] p = new Plan[n.plan.length]; for (int k = 0; k < p.length; k++) p[k] = s.best[k].copy(); int at = 0; while (at < when.size() && when.get(at) > c) at++; when.add(at, c); fails.add(at, p); if (fails.size() >= 2) break; }
            List<Plan[]> show = new ArrayList<Plan[]>(); for (int q = Math.min(2, fails.size()) - 1; q >= 0; q--) show.add(fails.get(q)); early = show; Solver s = new Solver(job, 1); s.far = 180; int i = 0; while (i < Defence.TRIES && s.best == null) { s.solve(1, false); i++; } if (s.best != null) for (int q = 0; q < 6; q++) s.solve(1, false); verdict = s.best != null ? s.best : new Plan[0];
        } }; t.setDaemon(true); t.start();
    }
    private void next() {
        tries++; if (tries >= shows.size()) { Plan[] v = verdict; if (v == null) { tries--; mode = THINK; age = Math.max(age, 2); film = null; return; } if (v.length == 0 || robbed) { robbed = false; result(); return; } robbed = true; shows.add(v); gap = v; } Play p = film = new Play(this, d.job(), ""); p.watch = this; Plan[] q = shows.get(tries); String[] t = new String[q.length]; for (int i = 0; i < t.length; i++) t[i] = q[i].text(); p.texts(t); p.par = 0; p.go(); app.hold(p); mode = WATCH;
    }
    /** The gang was caught in the film. */ void caught() { robbed = false; next(); }
    private int refused = -1; private void say(String s, int ink) { say = s; sayT = 2.2f; saidInk = ink; }

    // ---- the picture -------------------------------------------------------------------------------------------------------------------
    private float panelY(Ui ui) { return ui.h - ui.foot - 500 * ui.u; }
    private float itemX(Ui ui, int i) { float g = Math.min(200 * ui.u, (ui.w - 20 * ui.u) / d.items.size()); return ui.w / 2 + (i - (d.items.size() - 1) / 2f) * g; }
    private float itemY(Ui ui) { return panelY(ui) + 40 * ui.u; }
    void frame(Ui ui, Xray r, Pen p, float dt) {
        ui.clear(); clock += dt; age += dt; sayT -= dt; float u = ui.u, W = ui.w; if (mode == LOAD) { if (loaded != null) { d = loaded; show(); mode = SET; } else { ui.band(0, ui.h); p.ink(Pen.PALE, 1).text("a new museum...", W / 2, ui.h / 2, 64 * u, .5f); ui.spot(B_BACK, 0, ui.top, 300 * u, 150 * u); return; } }
        if (mode == THINK && age > 1.2f && early != null && (verdict != null || tries < 0 && early.size() > 0)) { if (tries < 0) shows = early; next(); if (mode == RESULT || mode == THINK) { frame(ui, r, p, 0); return; } }
        if (mode == WATCH) { film.frame(ui, r, p, dt); if (film != null) { boolean last = robbed; ui.band(0, film.headY(ui)); p.ink(Pen.PALE, 1).text(tries == 0 ? "The gang tries to get in" : last ? "One more try..." : "They try again", W / 2, ui.top + 66 * u, 58 * u, .5f); ui.band(panelY(ui), ui.h); ui.holes(panelY(ui) + 12 * u, .16f); p.ink(Ui.DIM, 1).text("tap to go faster", W / 2, panelY(ui) + 180 * u, 50 * u, .5f); } else frame(ui, r, p, 0); return; }
        float a = ui.top + 132 * u, b = panelY(ui), w = sc.width() + .91f, h = sc.height() + .75f; boolean lv = false; for (int q = 0; q < j.cells; q++) if (j.exit[q]) lv |= sc.outWay(q) < 0; float l = lv ? .75f : .16f, rr = .91f - l; r.zoom = Math.min(W / w, (b - a - 26 * u) / h); r.cx = (sc.width() + rr - l) / 2; r.cy = sc.height() / 2 - .02f + ((a + b) / 2 - ui.h / 2) / r.zoom; r.yaw = .297f; r.grey = 0;
        if (hold < 0 && mode != RESULT) now = (now + dt * 4) % 2300; else if (mode == SET) now = 0; int t = (int) now; State s = night.at(t), n = night.at(t + 1); sc.depth = (panelY(ui) - r.sy(sc.width() / 2, 0, 0)) / r.zoom - .1f; r.begin(); sc.draw(r, s, n, now - t, dt, true); float iy = itemY(ui); for (int i = 0; i < d.items.size(); i++) if (!d.items.get(i).set() && i != hold) icon(r, d.items.get(i).kind, i, itemX(ui, i), iy + 226 * u, 190 * u, dt); if (hold >= 0 && !end) icon(r, d.items.get(hold).kind, hold, mx, my + 20 * u, 190 * u, dt); r.end(); sc.light(r, p, s, n, now - t, 1); float zoom = r.zoom;
        // the treasure, and where nobody may stand
        for (Job.Loot o : j.loots) p.ink(Pen.RED, 1).ring(r.sx(sc.X(o.node), 0, 0), r.sy(sc.X(o.node), sc.Y(o.node) + .88f, 0), zoom * .36f, zoom * .36f, zoom * .045f, 1, 2);
        for (int k = 0; k < j.crew.length; k++) { Actor q = sc.cast.thief[k]; p.ink(Ui.INKS[j.crew[k]], 1).text(j.crew[k] == Job.ME ? "thief" : Cast.NAME[j.crew[k]], r.sx(q.x, q.y, q.z), r.sy(q.x, q.y + 1.9f * q.size, q.z) - k * 34 * u - 14 * u, 38 * u, .5f); }
        if (mode == SET) {
            for (int i = 0; i < d.items.size(); i++) { Defence.Item o = d.items.get(i); if (!o.set() || o.kind != Defence.WALKER) continue; float x0 = r.sx(sc.X(o.a), 0, 0), y0 = r.sy(sc.X(o.a), sc.Y(o.a) + .12f, 0), x1 = r.sx(sc.X(o.b), 0, 0), y1 = r.sy(sc.X(o.b), sc.Y(o.b) + .12f, 0); boolean on = i == hold; p.ink(on ? Pen.RED : Pen.INK, on ? 1 : .75f); if (o.a / j.w == o.b / j.w) p.line(6 * u, 1.5f, x0, y0, x1, y1); else dots(p, r, o); flag(p, x0, y0, u, false); flag(p, x1, y1, u, true); }
            if (hold < 0 && sayT > 0 && refused >= 0) { Defence.Item o = new Defence.Item(refused); for (int c = 0; c < j.cells; c++) if (fits(o, c)) p.ink(Pen.GREEN, Math.min(1, sayT)).ring(r.sx(sc.X(c), 0, 0), r.sy(sc.X(c), sc.Y(c) + (o.kind == Defence.CAMERA ? 2.0f : .3f), 0), 34 * u, 34 * u, 9 * u, 1, c); } else if (sayT <= 0) refused = -1;
            if (hold >= 0) { Defence.Item o = d.items.get(hold); for (int c = 0; c < j.cells; c++) { boolean ok = end ? d.walk(o.a, c) : fits(o, c); if (!ok) continue; float px = r.sx(sc.X(c) + (o.kind >= Defence.DETECTOR ? .52f : 0), 0, 0), py = r.sy(0, sc.Y(c) + (o.kind == Defence.CAMERA ? 2.0f : .3f), 0) ; py = r.sy(sc.X(c), sc.Y(c) + (o.kind == Defence.CAMERA ? 2.0f : .3f), 0); p.ink(c == over ? Pen.RED : Pen.GREEN, c == over ? 1 : .8f).ring(px, py, (c == over ? 44 : 22) * u, (c == over ? 44 : 22) * u, 7 * u, 1, c); } }
        }
        if (gap != null && (mode == SET || mode == RESULT && robbed)) for (int k = 0; k < gap.length && k < j.crew.length; k++) way(p, r, gap[k], j.start[k], Ui.INKS[j.crew[k]], mode == SET ? .35f : 1); panel(ui, r, p); if (sayT > 0) Coach.label(ui, p, say, W / 2, a + 70 * u); else if (mode == SET && number < 3 && hold < 0) coach(ui, r, p);
        if (mode == THINK) { p.ink(Ui.FILM, .5f).box(0, a, W, b - a); p.ink(Pen.PALE, 1).text((tries < 0 ? "Night falls" : "They think") + "...".substring(0, 1 + (int) (age * 3) % 3), W / 2, (a + b) / 2, 110 * u, .5f, -.03f); }
        if (mode == RESULT) end(ui, p);
    }
    /** The way they got in, kept until they have to find another one. */ private Plan[] gap;
    private void way(Pen p, Xray r, Plan q, int at, int ink, float a) { float[] l = new float[q.n * 2 + 2]; int n = 0; l[n++] = r.sx(sc.X(at), 0, 0); l[n++] = r.sy(sc.X(at), sc.Y(at) + .7f, 0); for (int i = 0; i < q.n; i++) { if (q.op[i] == Plan.USE && q.arg[i] < 1000 && j.things.get(q.arg[i]).loot >= 0) break; if (q.op[i] != Plan.GO) continue; int c = q.arg[i] % j.cells; float y = sc.Y(c) + (q.arg[i] >= j.cells ? 1.95f : .7f); l[n++] = r.sx(sc.X(c), y, 0); l[n++] = r.sy(sc.X(c), y, 0); } if (n < 4) return; p.ink(ink, a).line(l, n / 2, 9 * r.zoom / 150, 1.2f, 3).head(l[n - 4], l[n - 3], l[n - 2], l[n - 1], r.zoom * .2f, r.zoom * .06f); }
    private void dots(Pen p, Xray r, Defence.Item o) { int c = o.a, g = 0; while (c != o.b && g++ < 40) { int q = j.hop(c, o.b); if (q == c) break; float x0 = r.sx(sc.X(c), 0, 0), y0 = r.sy(sc.X(c), sc.Y(c) + .12f, 0), x1 = r.sx(sc.X(q), 0, 0), y1 = r.sy(sc.X(q), sc.Y(q) + .12f, 0); p.line(6, 1.5f, x0, y0, x1, y1); c = q; } }
    private static void flag(Pen p, float x, float y, float u, boolean far) { p.line(7 * u, 1, x, y, x, y - 84 * u); p.quad(x, y - 84 * u, x + (far ? 46 : -46) * u, y - 68 * u, x + (far ? 46 : -46) * u, y - 62 * u, x, y - 46 * u).dot(x, y, 10 * u); }
    private void icon(Xray r, int kind, int i, float x, float foot, float high, float dt) {
        float s = high / r.zoom / 1.8f, wx = r.wx(x, foot), wy = r.wy(x, foot); if (kind == Defence.WALKER) { Actor a = small[i % 8]; a.free(); a.start("walk"); a.want.read(app.kit().people.clip("walk"), (clock * .5f + i * .3f) % 1, true); float keep = a.size; a.size = s; a.place(wx, wy, 0, .9f, dt); a.solve(dt); a.draw(r, 1); r.draw(app.kit().cap, a.off(a.on(People.HEAD, 1.08f), 0, .105f, 0), 1); a.size = keep; }
        else if (kind == Defence.DOG) sc.cast.hound(r, wx, wy, 0, 1, false, false, clock, s * 1.5f); else if (kind == Defence.CAMERA) r.draw(app.kit().camera, Scene.to(m, wx, wy + s * 1.0f, 0, .4f, 0, s * 3.4f), 1); else r.draw(kind == Defence.DETECTOR ? gate : laser, Scene.to(m, wx, wy, 0, .35f, 0, s * .82f), 1);
    }
    private void panel(Ui ui, Xray r, Pen p) {
        float u = ui.u, W = ui.w, py = panelY(ui), iy = itemY(ui); int n = d.items.size(); float g = Math.min(200 * u, (W - 20 * u) / n); float[] win = new float[n * 4]; for (int i = 0; i < n; i++) { win[i * 4] = itemX(ui, i) - g / 2 + 7 * u; win[i * 4 + 1] = iy; win[i * 4 + 2] = g - 14 * u; win[i * 4 + 3] = 246 * u; } ui.band(0, ui.top + 132 * u); ui.band(py, iy + 260 * u, win);
        float gy = iy + 260 * u, gw = 340 * u, gx = W - gw - 26 * u, gh = 150 * u; ui.band(gy - 1, ui.h, gx, gy + 20 * u, gw, gh); for (int i = 0; i < n; i++) { boolean out = d.items.get(i).set() || i == hold; if (out) p.ink(Ui.FILM, .75f).box(win[i * 4], iy, win[i * 4 + 2], 246 * u); if (mode == SET) ui.spot(B_ITEM + i, win[i * 4], iy, win[i * 4 + 2], 246 * u); }
        p.ink(Pen.PALE, 1); float bx = 48 * u, by = ui.top + 66 * u; p.line(8 * u, 1, bx + 22 * u, by - 24 * u, bx - 6 * u, by, bx + 22 * u, by + 24 * u); if (mode == SET) ui.spot(B_BACK, 0, ui.top, 160 * u, 130 * u); p.text("Night " + (number + 1) + ": keep the gang out", 104 * u, by, 52 * u, 0);
        int used = d.used(), st = used <= d.few ? 3 : used == d.few + 1 ? 2 : 1; for (int i = 0; i < 3; i++) ui.star(60 * u + i * 62 * u, gy + 62 * u, 26 * u, i < st, i < st ? 0xF6C22A : Ui.DIM, 1); p.ink(Pen.PALE, 1).text("fewer guards,", 34 * u, gy + 120 * u, 42 * u, 0).text("more stars", 34 * u, gy + 164 * u, 42 * u, 0); boolean on = used > 0; float pu = on ? V.sin(clock * 5) * 4 * u : 0; p.ink(on ? Pen.RED : Ui.DIM, 1).ring(gx + gw / 2, gy + 95 * u, 150 * u + pu, 58 * u + pu, 9 * u, 1, 6).text("Let them try!", gx + gw / 2, gy + 95 * u, 46 * u, .5f, -.03f); if (mode == SET) ui.spot(B_NIGHT, gx, gy + 20 * u, gw, gh);
    }
    private void coach(Ui ui, Xray r, Pen p) {
        float u = ui.u; int used = d.used(); if (used == 0) { Defence.Item o = d.items.get(0); int to = -1; for (int c = j.cells - 1; c >= 0 && to < 0; c--) if (fits(o, c)) to = c; if (to < 0) return; float x0 = itemX(ui, 0), y0 = itemY(ui) + 90 * u, x1 = r.sx(sc.X(to), 0, 0), y1 = r.sy(sc.X(to), sc.Y(to) + .8f, 0), h = (clock * .5f) % 1.3f, k = V.step(0, 1, h); Coach.label(ui, p, "you set the guards tonight", ui.w / 2, ui.top + 200 * u); Coach.finger(p, x0 + (x1 - x0) * k, y0 + (y1 - y0) * k, h < 1 ? 1 : Math.max(0, 1 - (h - 1) * 4), u); }
        else if (number == 0) Coach.label(ui, p, used < d.few && clock % 8 > 4 ? "one alone can't see it all" : "drag a flag to change the round", ui.w / 2, ui.top + 200 * u);
    }
    private void end(Ui ui, Pen p) {
        float u = ui.u, W = ui.w - 90 * u, H = (robbed ? 480 : 700) * u, x = 45 * u, y = robbed ? panelY(ui) + 8 * u : (ui.h - H) / 2 - 60 * u, in = V.step(0, .3f, age); y += (1 - in) * 300 * u; p.ink(Ui.FILM, robbed ? 1 : .35f * in).box(0, robbed ? panelY(ui) + 2 : 0, ui.w, ui.h); p.ink(0xF4F9F7, in).box(x, y, W, H); p.ink(Pen.INK, in).line(9 * u, 2, x, y, x + W, y - 4 * u, x + W + 3, y + H, x, y + H + 3, x, y - 6 * u); ui.clear(); p.ink(Pen.RED, in).text(robbed ? "They got it!" : "They gave up!", ui.w / 2, y + 105 * u, 118 * u, .5f, -.03f);
        if (robbed) { p.ink(Pen.INK, in).text("The line shows how. Close that way!", ui.w / 2, y + 222 * u, 54 * u, .5f); button(ui, p, B_FIX, x + 40 * u, y + 300 * u, W - 80 * u, 140 * u, "change the guards", Pen.RED); }
        else { for (int i = 0; i < 3; i++) { float t = V.clamp((age - .3f - i * .25f) * 4, 0, 1); ui.star(ui.w / 2 + (i - 1) * 150 * u, y + 262 * u, 58 * u * Math.max(.01f, t), i < stars, i < stars ? 0xF6B800 : 0x9FB0BE, t); } int n = d.used(); p.ink(Pen.INK, 1).text(stars == 3 ? "with only " + n + (n == 1 ? " helper" : " helpers") : "You used " + n + ". It can be done with " + d.few + ".", ui.w / 2, y + 365 * u, 52 * u, .5f); button(ui, p, B_FIX, x + 40 * u, y + 430 * u, W / 2 - 60 * u, 110 * u, stars == 3 ? "change it" : "try with fewer", Pen.INK); button(ui, p, B_HOME, x + W / 2 + 20 * u, y + 430 * u, W / 2 - 60 * u, 110 * u, "home", Pen.INK); button(ui, p, B_NEXT, x + 40 * u, y + 558 * u, W - 80 * u, 120 * u, "next night", Pen.RED); }
    }
    private void button(Ui ui, Pen p, int id, float x, float y, float w, float h, String s, int ink) { float u = ui.u; p.ink(ink, 1).line((ink == Pen.RED ? 9 : 5) * u, 1.5f, x, y, x + w, y - 2, x + w + 2, y + h, x, y + h + 2, x, y - 4).text(s, x + w / 2, y + h / 2 + 2, (ink == Pen.RED ? 74 : 54) * u, .5f); ui.spot(id, x, y, w, h); }

    // ---- fingers --------------------------------------------------------------------------------------------------------------------------
    private boolean fits(Defence.Item o, int c) { return d.may(o, c) && (o.kind != Defence.WALKER || d.far(c) >= 0); }
    private int cell(Xray r, Defence.Item o, float x, float y) { float a = r.wx(x, y) - (o.kind >= Defence.DETECTOR ? .52f : 0), b = r.wy(x, y); int best = -1; float bd = 2.6f; for (int c = 0; c < j.cells; c++) { if (!(end ? d.walk(o.a, c) : fits(o, c))) continue; float dx = (a - sc.X(c)) / Scene.CW, dy = (b - sc.Y(c) - (o.kind == Defence.CAMERA ? 1.5f : .9f)) / Scene.FH, q = Math.abs(dy) < .55f ? Math.abs(dx) : V.hyp(dx, dy) + 1.4f; if (q < bd) { bd = q; best = c; } } return best; }
    void down(Ui ui, Xray r, int id, float x, float y) {
        if (id != 0) return; if (mode == WATCH) { film.down(ui, r, id, x, y); return; } mx = sx = x; my = sy = y; moved = false; press = ui.hit(x, y); hold = -1; if (mode != SET) return;
        if (press >= B_ITEM && press < B_ITEM + d.items.size()) { int i = press - B_ITEM; if (d.items.get(i).set()) return; hold = i; end = false; fresh = true; over = -1; app.sound(200, 0); return; } if (press >= 0) return;
        // something that stands in the house: the far flag first, then the things themselves
        float bd = 95 * ui.u; for (int i = 0; i < d.items.size(); i++) { Defence.Item o = d.items.get(i); if (!o.set()) continue; if (o.kind == Defence.WALKER) { float q = V.hyp(r.sx(sc.X(o.b), 0, 0) + 22 * ui.u - x, r.sy(sc.X(o.b), sc.Y(o.b) + .4f, 0) - y) * .8f; if (q < bd) { bd = q; hold = i; end = true; } q = V.hyp(r.sx(sc.X(o.a), 0, 0) - 22 * ui.u - x, r.sy(sc.X(o.a), sc.Y(o.a) + .4f, 0) - y) * .8f; if (q < bd) { bd = q; hold = i; end = false; } Actor g = guard(i); if (g != null) { q = V.hyp(r.sx(g.x, 0, 0) - x, (r.sy(g.x, g.y + .9f, 0) - y) * .6f) + 60 * ui.u; if (q < bd) { bd = q; hold = i; end = false; } } } else { float q = V.hyp(r.sx(sc.X(o.a) + (o.kind >= Defence.DETECTOR ? .52f : 0), 0, 0) - x, (r.sy(sc.X(o.a), sc.Y(o.a) + (o.kind == Defence.CAMERA ? 2 : o.kind == Defence.DOG ? .5f : 1.1f), 0) - y) * .6f); if (q < bd) { bd = q; hold = i; end = false; } } }
        if (hold >= 0) { fresh = false; Defence.Item o = d.items.get(hold); was.a = o.a; was.b = o.b; was.dir = o.dir; over = end ? o.b : o.a; app.sound(200, 0); }
    }
    private Actor guard(int item) { int g = 0; for (int pass = 0; pass < 1; pass++) for (int i = 0; i < item; i++) { int k = d.items.get(i).kind; if (d.items.get(i).set() && (k == Defence.WALKER || k == Defence.DOG)) g++; } return g < sc.cast.guard.length ? sc.cast.guard[g] : null; }
    void move(Ui ui, Xray r, int id, float x, float y) { if (id != 0) return; if (mode == WATCH) return; mx = x; my = y; if (V.hyp(x - sx, y - sy) > 22 * ui.u) moved = true; if (hold >= 0 && moved) { int c = cell(r, d.items.get(hold), x, y - (end ? 0 : 0)); if (c != over && c >= 0) app.sound(205, 0); over = y > panelY(ui) ? -1 : c; } }
    void up(Ui ui, Xray r, int id, float x, float y) {
        if (id != 0) return; if (mode == WATCH) return; if (hold >= 0) { Defence.Item o = d.items.get(hold); int i = hold; hold = -1; if (!moved) { if (!fresh) { if (o.kind == Defence.WALKER) { int a = o.a; o.a = o.b; o.b = a; } else if (o.kind == Defence.CAMERA) o.dir = -o.dir; app.sound(201, 0); show(); } else say(NAME[o.kind] + word(o.kind) + ". Drag it in", Pen.INK); return; }
            if (end) { if (over >= 0) o.b = over; else say("only on a green ring", Pen.RED); } else if (over < 0) { if (!fresh && y > panelY(ui)) o.a = o.b = -1; else if (!fresh) say("only on a green ring", Pen.RED); else if (fresh) { o.a = o.b = -1; if (y < panelY(ui)) { say(o.kind == Defence.WALKER ? "not there: only on a green ring" : "only on a green ring", Pen.RED); refused = o.kind; }; } } else { int a = o.a, b = o.b; o.a = over; if (o.kind == Defence.WALKER) { int nb = b >= 0 ? b + over - a : -1; o.b = b >= 0 && nb >= 0 && nb < j.cells && nb / j.w == over / j.w && d.walk(over, nb) ? nb : b >= 0 && d.walk(over, b) ? b : d.far(over); } else if (o.kind == Defence.CAMERA && fresh) o.dir = j.x(over) < j.w / 2 ? 1 : -1; app.sound(208, 0); } over = -1; show(); return; }
        if (press < 0 || ui.hit(x, y) != press) return; switch (press) { case B_BACK: app.sound(206, 0); app.home(); break; case B_NIGHT: open(); break; case B_FIX: app.sound(206, 0); mode = SET; show(); app.sound.scene(Sound.PLAN, number % 8); break; case B_HOME: app.home(); break; case B_NEXT: app.sound(206, 0); app.nextNight(); break; default: }
    }
    private static String word(int k) { return k == Defence.WALKER ? ": walks to and fro" : k == Defence.DOG ? ": smells who comes near" : k == Defence.CAMERA ? ": looks left, then right" : k == Defence.DETECTOR ? ": beeps, guards come" : ": on and off"; }
    void cancel() { hold = -1; press = -1; }
}
