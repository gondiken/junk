package heist.game;

import heist.gfx.*;
import heist.sim.*;
import java.util.ArrayList;

/** Planning and playing one job. A finger on a thief draws where they go, and the night runs along with it. */
final class Play {
    static final int PLAN = 0, BUST = 1, FILM = 2, END = 3;
    /** What the buttons are called. */ static final int B_GO = 100, B_UNDO = 101, B_OUT = 102, B_STRIP = 103, B_FACE = 110, B_OPT = 120, B_CLEAR = 104, B_IDEA = 105;
    interface Host { void sound(int event, float pan); void done(Play p); void leave(); void idea(Play p); Kit kit(); boolean busy(); }

    final Job j; final Night night; final Scene sc; final Host host; final String title; int mode = PLAN; int who; float now, hold; private float bustT, filmV = 1, wob, clock, freeze; private int lastTick; int par;
    /** Plans before a change, with who it was at the end, or -1 for all of them. */ private final ArrayList<String[]> undo = new ArrayList<String[]>(); float zoom, cx, cy, fit; private float tx, ty; boolean placed;
    /** Pictures of the gang for the buttons, and of the loot. */ private final Actor[] face; Coach coach; /** Whether the rest of a won film may be cut. */ boolean won; int stars; private float wx, wy;
    // fingers
    private int main = -1, second = -1; private float mx, my, sx0, sy0, ox, oy, pinch; private boolean drawing, moved, scrub, panning, changed; private int cell = -1; private float still; private String word = ""; private float wordT, wordX, wordY; private int wordInk;
    private final int[] block = {-1}; private String[] before; private int stuckAt = -1; private float grab;
    // small shouts over the building
    private final float[] fx = new float[24 * 4]; private final String[] fxs = new String[24]; private int fxn;

    Play(Host host, Job j, String title) {
        this.host = host; this.j = j; this.title = title; night = new Night(j); night.soft(true); sc = new Scene(j, host.kit()); sc.cast.plans = night.plan; par = j.par; face = new Actor[j.crew.length]; for (int k = 0; k < face.length; k++) face[k] = Cast.gang(host.kit(), j.crew[k]);
    }
    private int end(int k) { return night.end(k); }
    /** Goes on with a plan made before. */ void resume(String[] t) { texts(t); now = night.end(who); lastTick = (int) now; }
    String[] texts() { String[] t = new String[night.plan.length]; for (int i = 0; i < t.length; i++) t[i] = night.plan[i].text(); return t; }
    void texts(String[] t) { for (int i = 0; i < t.length; i++) night.plan[i].set(Plan.read(t[i])); night.changed(0); }
    private void remember(String[] old) { String[] t = texts(); boolean same = true; for (int i = 0; i < t.length; i++) same &= t[i].equals(old[i]); if (same) return; remember(old, who); }
    private void remember(String[] old, int k) { String[] o = java.util.Arrays.copyOf(old, old.length + 1); o[old.length] = "" + k; undo.add(o); if (undo.size() > 80) undo.remove(0); }

    // ---- the picture ----------------------------------------------------------------------------------------------------------
    float headY(Ui ui) { return ui.top + 132 * ui.u; }
    float stripH(Ui ui) { return (30 + 30 * j.crew.length) * ui.u; }
    float panelY(Ui ui) { if (watch != null) return ui.h - ui.foot - 500 * ui.u; return ui.h - ui.foot - 236 * ui.u - stripH(ui); }
    private void place(Ui ui, float dt) {
        float a = headY(ui) + 16 * ui.u, b = panelY(ui) - 10 * ui.u; boolean lv = false, rv = false; for (int q = 0; q < j.cells; q++) if (j.exit[q]) { int d = sc.outWay(q); lv |= d < 0; rv |= d > 0; } float l = lv ? .75f : .16f, r = rv ? .75f : .16f, w = (sc.width() + l + r), h = sc.height() + .75f; boolean roof = false; for (int q = 0; q < j.cells; q++) roof |= j.exit[q] && j.fl(q) == j.f - 1 && j.f > 1;
        fit = Math.min(ui.w / w, (b - a) / h); float fx = (sc.width() + r - l) / 2, fy = sc.height() / 2 - .02f; float oy = ((a + b) / 2 - ui.h / 2) ;
        if (!placed) { zoom = Math.max(fit, Math.min(ui.w / 7.6f, fit * 1.0f)); cx = fx; cy = fy; placed = true; }
        zoom = V.clamp(zoom, fit, Math.max(fit, ui.w / 3.4f)); float hw = ui.w / 2 / zoom, hh = (b - a) / 2 / zoom, sw = w / 2, sh = h / 2; cx = sw <= hw + .01f ? fx : V.clamp(cx, fx - sw + hw, fx + sw - hw); cy = sh <= hh + .01f ? fy : V.clamp(cy, fy - sh + hh, fy + sh - hh); shift = oy / zoom;
    }
    private float shift; /** The finger rests, so a longer way round will do too. */ private boolean far; /** Times caught while planning. */ int busts; /** The same, in a row by one thief, until something is taken back. */ int spoilt; private int spoiltBy = -1; /** Whether some of the plan was drawn by the game. */ boolean helped;

    void frame(Ui ui, Xray r, Pen p, float dt) {
        ui.clear(); ui0 = ui; clock += dt; calm += dt; eye = r; place(ui, dt); step(ui, dt); int t = (int) now; float f = now - t; State s = night.at(t), n = night.at(t + 1); if (s.caught() >= 0) { n = s; f = 0; }
        r.zoom = zoom; r.cx = cx; r.cy = cy + shift; r.yaw = .297f; r.grey = 0; sc.depth = (panelY(ui) - r.sy(sc.width() / 2, 0, 0)) / zoom - .1f; r.begin(); sc.draw(r, s, n, f, dt, mode == FILM || mode == END); if (watch == null) faces(ui, r, dt); r.end(); if (watch != null && mode != FILM && mode != END) return;
        sc.light(r, p, s, n, f, mode == END ? .4f : 1); over(ui, r, p, s, n, f); panel(ui, r, p, s); p.flush();
    }
    // the gang's heads in the windows of the film
    private float faceX(Ui ui, int k) { return (26 + k * 150) * ui.u; }
    private static final float FW = 136, FH = 150;
    private void faces(Ui ui, Xray r, float dt) {
        float y = panelY(ui) + stripH(ui) + 28 * ui.u; for (int k = 0; k < face.length; k++) { Actor a = face[k]; float x = faceX(ui, k) + FW * ui.u / 2; a.free(); a.start("i"); Cast.idle(host.kit(), a, clock * (k == who ? 1.3f : .5f), k + 2); for (int q = 0; q < 2; q++) { float e = q == 0 ? 1 : -1; a.want.arm(q, e * .14f, -1, .02f, e * .06f, -1, .12f, 1); } if (k == who) a.want.twist(2, .25f * V.sin(clock * 1.7f), 0, 0); float big = 330 * ui.u / zoom; float keep = a.size; a.size = big; a.place(r.wx(x, y), r.wy(x, y + 136 * ui.u) - 1.42f * big * (keep < .8f ? .97f : 1), 0, .55f, dt); a.solve(dt); a.x += (r.wx(x, y) - a.at(People.HEAD, 0)) * .9f; a.y += (r.wy(x, y + 78 * ui.u) - a.at(People.HEAD, 1)) * .9f; a.draw(r, 1); Cast.gear(host.kit(), r, a, j.crew[k], clock); a.size = keep; }
        int m = 0; for (Job.Loot l : j.loots) if (l.main) { float x = ui.w - (70 + m * 118) * ui.u, yy = ui.top + 118 * ui.u; float s = (l.heavy ? 88 : 190) * ui.u / zoom; r.draw(host.kit().loot(l.look), Scene.to(tmp, r.wx(x, yy), r.wy(x, yy), 0, .3f, 0, s), 1); m++; }
    }
    private final float[] tmp = new float[12];

    // ---- time ------------------------------------------------------------------------------------------------------------------
    private void step(Ui ui, float dt) {
        wordT -= dt; for (int i = 0; i < fxn; i++) { fx[i * 4 + 2] += dt; if (fx[i * 4 + 2] > 1.3f) { fxn--; System.arraycopy(fx, fxn * 4, fx, i * 4, 4); fxs[i] = fxs[fxn]; i--; } }
        if (mode == PLAN) {
            int goal = end(who);
            if (drawing && moved && calm > .1f && calm - dt <= .1f && eye != null) lead(eye); if (drawing && moved && calm > .32f && calm - dt <= .32f && eye != null) { far = true; lead(eye); far = false; } if (mode != PLAN) return; if (drawing) { float v = 7 + Math.max(0, goal - now) * 1.6f; run(Math.min(goal, now + Math.min(v, 46) * dt)); waiting(dt, goal); }
            else if (coming > now) { float v = 9 + (coming - now) * 1.5f; run(Math.min(coming, now + Math.min(v, 46) * dt)); if (now >= coming) coming = -1; }
            else if (back >= 0) { float v = 20 + (now - back) * 7; now = Math.max(back, now - v * dt); lastTick = (int) now; if (now <= back) back = -1; }
        } else if (mode == BUST) {
            if (now < bustT) { run(Math.min(bustT, now + (10 + (bustT - now) * 2) * dt)); if (now >= bustT) shout(); } else { freeze += dt; if (freeze > 1.05f) { State z = night.at((int) bustT); busts++; if (who == spoiltBy) spoilt++; else { spoiltBy = who; spoilt = 1; } if (z.caught() >= 0) { Actor a = sc.cast.thief[z.caught()]; sign[0] = a.x; sign[1] = a.y + .9f * a.size; say(busts == 4 || busts == 9 ? "stuck? 'idea' can draw it" : here(z.why()), busts == 4 || busts == 9 ? ui.w / 2 : r2x(a), busts == 4 || busts == 9 ? panelY(ui) - 52 * ui.u : r2y(a), Pen.RED, 2.2f); } mode = PLAN; night.plan[who].set(badPlan); night.changed(0); now = Math.min(now, bustT); back = keepT; drawing = false; remember(before); } }
        } else if (mode == FILM) {
            run(Math.min(filmEnd, now + 4 * filmV * dt)); follow(dt); State s = night.at((int) now); if (s.caught() >= 0) { if (freeze == 0) shout(); freeze += dt; if (freeze > 1.7f && watch != null) { watch.caught(); return; } if (freeze > 1.7f) { mode = PLAN; int k = s.caught(); who = k; night.soft(true); now = (int) now - 1; freeze = 0; say("change the plan", ui.w / 2, headY(ui) + 70 * ui.u, INK(), 2.6f); } } else if (now >= filmEnd) { freeze += dt; if (won) { if (freeze > .9f) { mode = END; host.done(this); } } else if (freeze > .5f) { freeze = 0; mode = PLAN; missing(ui); night.soft(true); } }
        }
    }
    private static int INK() { return Pen.INK; }
    private float r2x(Actor a) { return eye.sx(a.x, a.y, 0); } private float r2y(Actor a) { float y = eye.sy(a.x, a.y + 2.15f * a.size, 0) - 40 * ui0.u; return y < headY(ui0) + 60 * ui0.u ? eye.sy(a.x, a.y, 0) + 60 * ui0.u : y; }
    private float coming = -1, back = -1, keepT, filmEnd;
    /** Lets time go on to t; what happens on the way is heard and seen. */
    private void run(float t) {
        if (t <= now) return; now = t; int k = (int) now; while (lastTick < k) { lastTick++; State s = night.at(lastTick); if (k - lastTick < 3) steps(s); for (int i = 0; i < s.evs; i += 2) happen(s.ev[i], s.ev[i + 1], s); }
    }
    private void steps(State s) { State o = night.at(lastTick - 1); for (int k = 0; k < j.crew.length; k++) { int a = o.thief(k, State.AT), b = s.thief(k, State.AT); if (a == b || s.riding(k)) continue; host.sound(b >= j.cells ? 210 : a % j.cells / j.w != b % j.cells / j.w ? 211 : 209, (j.x(b % j.cells) + .5f) / j.w * 1.4f - .7f); } }
    private void happen(int e, int n, State s) {
        int c = n % j.cells; host.sound(e, V.clamp((j.x(c) + .5f) / j.w * 2 - 1, -1, 1) * .7f); float x = sc.X(c), y = sc.Y(c) + 2.05f; String w = null; int ink = 0;
        switch (e) { case State.E_BEEP: w = "BEEP!"; x += .5f; ink = 1; break; case State.E_HIP: w = "just a hip"; x += .5f; break; case State.E_ALERT: w = "what was that?"; ink = 1; break; case State.E_RING: w = "ring! ring!"; break; case State.E_CHAT: w = "hello, dear!"; break; case State.E_SCARED: w = "eeek!"; break; case State.E_FLUSH: w = "whoosh"; break; case State.E_BARK: w = "sausage!"; break; case State.E_TEA: w = s.tea() ? "tea is ready" : "mmm, tea"; break; case State.E_CLOCK: w = "ding dong"; break; case State.E_KEY: w = "got it!"; break; case State.E_OUT: w = "it's out!"; break; default: }
        if (w != null) pop(w, x, y, ink);
    }
    private void pop(String w, float x, float y, int ink) { if (fxn >= 24) return; for (int i = 0; i < fxn; i++) if (fxs[i].equals(w) && Math.abs(fx[i * 4] - x) < 1 && fx[i * 4 + 2] < .5f) return; int o = fxn * 4; fx[o] = x; fx[o + 1] = y; fx[o + 2] = 0; fx[o + 3] = ink; fxs[fxn++] = w; }
    private void shout() { State s = night.at((int) now); if (s.caught() < 0) return; host.sound(State.E_CAUGHT, 0); if (s.why() == State.SMELLED) host.sound(212, 0); }
    /** Where the last plan went wrong. */ private final float[] sign = new float[2]; private static String here(int y) { return y == State.SEEN ? "seen here" : y == State.BUMPED ? "we'd bump here" : y == State.SMELLED ? "it smells me here" : "filmed here"; }
    static String why(int y) { return y == State.SEEN ? "seen!" : y == State.BUMPED ? "bumped into!" : y == State.SMELLED ? "sniffed out!" : "filmed!"; }
    private void missing(Ui ui) {
        State s = night.at(night.end() + 1); String w = null; for (Job.Loot l : j.loots) if (l.main && s.loot(l.id) < 100) w = s.loot(l.id) >= 0 ? "bring it out!" : "take the " + Names.loot(l.look); if (w == null) for (int k = 0; k < j.crew.length; k++) if (!s.out(k)) { w = (j.crew[k] == Job.ME ? "I'm" : Cast.NAME[j.crew[k]] + " is") + " still inside"; who = k; } if (w != null) say(w, ui.w / 2, headY(ui) + 70 * ui.u, Pen.RED, 3);
    }
    void say(String w, float x, float y, int ink, float t) { word = w; wordX = x; wordY = y; wordInk = ink; wordT = t; }
    private void follow(float dt) { if (zoom <= fit * 1.02f) return; State s = night.at((int) now); float x = 0, y = 0; int n = 0; for (int k = 0; k < j.crew.length; k++) { Actor a = sc.cast.thief[k]; if (s.thief(k, State.PC) >= night.plan[k].n && n > 0) continue; x += a.x; y += a.y + 1; n++; } if (n > 0) { cx = V.near(cx, x / n, 1.5f, dt); cy = V.near(cy, y / n, 1.5f, dt); } }

    // ---- plans ------------------------------------------------------------------------------------------------------------------
    /** Adds steps; if somebody would be caught on the way, shows it and takes back what cannot be. */
    private boolean check(int from) {
        int e = end(who); for (int t = Math.max(0, from); t <= e; t++) if (night.at(t).caught() >= 0) { bustT = t; Plan p = night.plan[who]; Plan bad = p.copy(); cutBack(from); if (hidden()) p.set(Plan.read(before[who])); night.changed(0); Plan good = p.copy(); keepT = Math.min(end(who), t - 1); p.set(bad); night.changed(0); badPlan = good; mode = BUST; freeze = 0; coming = back = -1; return false; } return true;
    }
    /** Whether the last thing drawn led out of a hiding place and hardly any further: then it is better to be in there again. */
    private boolean hidden() {
        if (before == null || before[who].length() == 0) return false; int cell = endCell(), t = end(who); Plan p = night.plan[who], now = p.copy(); p.set(Plan.read(before[who])); night.changed(0); State s = night.at(end(who)); boolean in = s.caught() < 0 && s.thief(who, State.HIDE) > 0 && cell < j.cells && cell / j.w == s.thief(who, State.AT) / j.w && Math.abs(cell - s.thief(who, State.AT)) <= 1; p.set(now); night.changed(0); return in && t >= 0;
    }
    private Plan badPlan;
    private void cutBack(int from) {
        Plan p = night.plan[who]; while (p.n > 0) { night.changed(0); int e = end(who); boolean bad = false; for (int t = Math.max(0, Math.min(from, e)); t <= e && !bad; t++) bad = night.at(t).caught() >= 0; if (!bad && night.at(Math.min(Night.MOST, e + 2)).caught() < 0) break; if (p.op[p.n - 1] == Plan.WAIT && p.arg[p.n - 1] > 1) p.arg[p.n - 1]--; else p.n--; }
        night.changed(0);
    }
    /** Where the selected thief is once they have done all they were told. */
    private int endCell() { return night.at(end(who)).thief(who, State.AT); }

    private void begin(int k, float x, float y) {
        who = k; before = texts(); drawing = true; changed = false; cell = -1; still = 0; stuckAt = -1; back = -1; int e = end(k); if (now < e && (coming >= e || now > e - 2)) run(e); coming = -1; if (now > e) { now = e; lastTick = (int) now; } int t = (int) now;
        if (t < e) { if (t > 0 || now > 0) { night.cut(k, t); if (night.plan[k].n > 0 || t > 0) { int z = end(k); if (z < t) night.plan[k].add(Plan.WAIT, t - z); night.changed(0); } changed = false; } else { night.plan[k].clear(); night.changed(0); } }
        else if (t > e) { night.plan[k].add(Plan.WAIT, t - e); night.changed(0); lastTick = Math.min(lastTick, (int) now); if (!check(e)) return; }
        lastTick = Math.min(lastTick, (int) now); host.sound(200, 0);
    }
    private int under(Xray r, float x, float y) { float a = r.wx(x, y), b = r.wy(x, y); int cxx = (int) Math.floor(a / Scene.CW), fl = (int) Math.floor((b + .12f) / Scene.FH); if (cxx < 0) cxx = a > -.9f ? 0 : -1; if (cxx >= j.w) cxx = a < sc.width() + .9f ? j.w - 1 : -1; if (cxx < 0 || fl < 0 || fl >= j.f) return -1; int n = j.node(fl, cxx); boolean high = b - fl * Scene.FH > 1.62f; if (j.crew[who] == Job.MIA && j.duct[n] && high) return n + j.cells; return j.floor[n] ? n : -1; }
    private void lead(Xray r) {
        int c = under(r, mx, my); if (c >= j.cells && cell < j.cells && calm < .1f) { int at = night.at(end(who)).thief(who, State.AT); if (at < j.cells && (c - j.cells) != at + 1 && (c - j.cells) != at - 1) { int d = Math.abs((c - j.cells) % j.w - at % j.w); if (d == 0 || (c - j.cells) / j.w != at / j.w) c = at % j.w == (c - j.cells) % j.w ? at : c; } } if (c < 0 || c == cell && c != -1 && stuckAt < 0 && !far) return; State s = night.at(end(who)); int at = s.thief(who, State.AT); if (c < j.cells && at < j.cells && c != at && c / j.w == at / j.w && sleeper(c, s)) c += at < c ? -1 : 1; if (c == at) { cell = c; stuckAt = -1; return; }
        int[] w = Path.find(j, s, who, at, c, block, far ? 14 : 3);
        if (w == null || w.length == 0) { if (block[0] >= 0) { int e = block[0]; if (stuckAt != e) { stuckAt = e; int q = j.edge[e]; // as far as the door
                    int d = c % j.cells > at % j.cells ? 1 : -1, stop = d > 0 ? e : e + 1; if (at < j.cells && stop != at && stop / j.w == at / j.w) { int[] z = Path.find(j, s, who, at, stop, block); if (z != null && z.length > 0) add(z); }
                    say(q >= Job.SHUTTER ? "shut" : "locked", r.sx((j.x(e) + 1) * Scene.CW, 0, 0), r.sy(0, sc.Y(e) + 2.3f, 0), Pen.RED, 1.8f); host.sound(201, 0); } } else if (far) { String me = j.crew[who] == Job.ME ? "I" : Cast.NAME[j.crew[who]]; say(s.heavy(who) ? "too heavy to climb with" : Path.find(j, s, who, at, c, block, 99) != null ? "draw the way round" : me + " can't get there", mx, my - 130 * ui0.u, Pen.RED, 1.8f); host.sound(201, 0); } return; }
        stuckAt = -1; cell = c; add(w);
    }
    private void add(int[] w) { int from = end(who); for (int n : w) night.plan[who].add(Plan.GO, n); night.changed(from - 1); changed = true; still = 0; check(from - 1); }
    private Xray eye; private Ui ui0; private float owed, calm, rx, ry;
    private void waiting(float dt, int goal) {
        if (now < goal - .01f || main < 0) return; State s = night.at(goal); if (moved && cell >= 0 && s.thief(who, State.AT) != cell) return; if (calm < .14f) return; still += dt; if (still < .18f) return; boolean first = still < .18f + dt * 1.5f; if (first && s.stolen() < j.loots.size() || still >= .6f && still < .6f + dt * 1.01f) { int[] o = options(); if (o.length == 1 && o[0] < Plan.BAIT && o[0] < 1000) { int q = j.things.get(o[0]).kind; if (first ? q == Job.STAND || q == Job.SAFE : q == Job.WARDROBE || q == Job.VASE) { use(o[0]); coming = -1; still = -.4f; return; } } } owed += dt * (still < 1.6f ? 6 : still < 3.5f ? 12 : 22); int k = (int) owed; owed -= k; if (k > 0) { night.plan[who].add(Plan.WAIT, k); night.changed(goal - 1); changed = true; if (end(who) > 2200) return; check(goal - 1); }
    }
    /** What a thief could use where they are now: up to four. */
    int[] options() { State s = night.at(end(who)); int at = s.thief(who, State.AT), n = 0; int[] o = new int[6]; if (s.caught() >= 0 || s.thief(who, State.RIDE) >= 0) return new int[0]; for (int i = 0; i < j.keys.size() && n < 6; i++) if (can(s, Plan.KEY + i, at)) o[n++] = Plan.KEY + i; if (at < j.cells && j.thing[at] >= 0 && n < 6 && can(s, j.thing[at], at) && s.thief(who, State.HIDE) == 0 && s.thief(who, State.PHONE) < 0) o[n++] = j.thing[at]; for (int g = 0; g < j.guards.size() && n < 6; g++) if (j.guards.get(g).kind == Job.PORTER && can(s, Plan.RIDE + g, at)) o[n++] = Plan.RIDE + g; if (n < 6 && s.thief(who, State.BAIT) > 0 && at < j.cells) o[n++] = Plan.BAIT; return java.util.Arrays.copyOf(o, n); }
    private boolean can(State s, int w, int at) { int t = State.task(j, j.crew[who], w); if (t < 0 || w < Plan.BAIT && w < 1000 && j.things.get(w).node != at) return false; return s.ready(who, w, at); }
    /** Uses a thing after everything else; who waited beside a hiding place until somebody came meant to be inside by then. */
    private void use(int w) { int from = end(who); if (hides(w) && early(w)) { coming = end(who); return; } night.plan[who].add(Plan.USE, w); night.changed(from - 1); changed = true; if (check(from - 1)) coming = end(who); }

    private boolean hides(int w) { return w < Plan.BAIT && w < 1000 && (j.things.get(w).kind == Job.WARDROBE || j.things.get(w).kind == Job.VASE); }
    private boolean early(int w) {
        Plan p = night.plan[who], was = p.copy(); if (p.n == 0 || p.op[p.n - 1] != Plan.WAIT) return false; int from = end(who), all = p.arg[p.n - 1]; p.add(Plan.USE, w); night.changed(from - 1); if (fine(from)) { p.set(was); night.changed(0); return false; }
        for (int q = all - 1; q >= 0; q--) { p.set(was); if (q == 0) p.n--; else p.arg[p.n - 1] = q; p.add(Plan.USE, w); if (all - q > 2) p.add(Plan.WAIT, all - q - 2); night.changed(0); if (fine(0)) { changed = true; now = Math.min(now, end(who)); lastTick = (int) now; return true; } } p.set(was); night.changed(0); return false;
    }
    private boolean fine(int from) { for (int t = Math.max(0, from), e = end(who) + 1; t <= e; t++) if (night.at(t).caught() >= 0) return false; return true; }

    // ---- fingers ------------------------------------------------------------------------------------------------------------------
    void down(Ui ui, Xray r, int id, float x, float y) {
        if (mode == BUST) return; if (mode == FILM) { if (night.at((int) now).caught() < 0) { if (filmV > 2 && won && now < filmEnd - 8) { now = filmEnd - 8; lastTick = (int) now; } else filmV = filmV > 2 ? 1.1f : 4; } return; } if (mode != PLAN) return;
        if (main >= 0) { if (second < 0 && !scrub) { second = id; ox = x; oy = y; pinch = V.hyp(x - mx, y - my); if (drawing) finish(false); drawing = false; panning = true; } return; }
        main = id; mx = sx0 = x; my = sy0 = y; moved = scrub = panning = drawing = false; int h = ui.hit(x, y); press = h;
        if (h == B_STRIP) { scrub = true; coming = back = -1; pull(ui, x); return; } if (h >= 0) return; if (y > panelY(ui) || y < headY(ui)) { press = -2; return; }
        // a thief under the finger?
        int best = -1; float bd = 1; for (int k = 0; k < j.crew.length; k++) { Actor a = sc.cast.thief[k]; float dx = r.sx(a.x, a.y, a.z) - x, dy = r.sy(a.x, a.y + .85f * a.size, a.z) - y; float d = V.hyp(dx / Math.max(92 * ui.u, zoom * .60f), dy / Math.max(150 * ui.u, zoom * 1.15f)); if (k == who) d *= .55f; if (d < bd) { bd = d; best = k; } }
        if (best >= 0) { begin(best, x, y); grab = 0; } else panning = true;
    }
    private int press = -1;
    void move(Ui ui, Xray r, int id, float x, float y) {
        if (id == second) { float d = V.hyp(x - mx, y - my); if (pinch > 10) { float z = zoom * d / pinch; zoom = V.clamp(z, fit, ui.w / 3.4f); } pinch = d; cx -= (x - ox) / 2 / zoom; cy += (y - oy) / 2 / zoom; ox = x; oy = y; return; }
        if (id != main) return; if (V.hyp(x - sx0, y - sy0) > 22 * ui.u) moved = true; if (V.hyp(x - rx, y - ry) > 20 * ui.u) { rx = x; ry = y; calm = 0; } float px = mx, py = my; mx = x; my = y; if (scrub) { pull(ui, x); return; }
        if (second >= 0) { pinch = V.hyp(ox - x, oy - y); cx -= (x - px) / 2 / zoom; cy += (y - py) / 2 / zoom; return; }
        if (drawing && moved && mode == PLAN) lead(r); else if (panning && moved) { cx -= (x - px) / zoom; cy += (y - py) / zoom; }
    }
    void up(Ui ui, Xray r, int id, float x, float y) {
        if (id == second) { second = -1; pinch = 0; return; } if (id != main) return; main = -1; second = -1; if (scrub) { scrub = false; return; }
        if (drawing) { finish(true); return; } if (press >= 0) { if (ui.hit(x, y) == press) button(ui, press); return; } if (press == -2) return; if (!moved && mode == PLAN) tap(ui, r, x, y); else if (panning && mode == PLAN && zoom < fit * 1.03f) say("start with your finger on somebody", -1, -1, Pen.INK, 1.8f); panning = false;
    }
    void cancel() { if (drawing) finish(false); main = second = -1; drawing = scrub = panning = false; }
    /** A finger that is lifted just short of the treasure meant the treasure. */
    private void near() {
        State s = night.at(end(who)); int at = s.thief(who, State.AT); if (at >= j.cells) return; float x = eye.wx(mx, my), y = eye.wy(mx, my); for (Job.Loot l : j.loots) if (s.loot(l.id) == -1 && l.node / j.w == at / j.w && Math.abs(l.node - at) == 1 && y > sc.Y(l.node) - .3f && y < sc.Y(l.node) + Scene.FH && Math.abs(x - sc.X(l.node)) < Scene.CW * .85f && Path.find(j, s, who, at, l.node, block, 1) != null) { add(new int[]{l.node}); return; }
        if (at < j.cells && j.exit[at] && changed && s.stolen() == 0) { boolean take = false; for (Plan p : night.plan) for (int i = 0; i < p.n; i++) take |= p.op[i] == Plan.USE; if (!take) say("empty hands! Let go at the treasure", -1, -1, Pen.RED, 2.6f); }
    }
    /** A sleeper with a key: one stops beside them. */ private boolean sleeper(int c, State s) { for (int g = 0; g < j.guards.size(); g++) { Job.Guard q = j.guards.get(g); if (q.key >= 0 && s.key(q.key) < 0 && s.guard(g, State.AT) == c && (s.guard(g, State.WHAT) == State.SLEEP || pocket(q, s, g, c))) return true; } return false; }
    /** A guard who stands with the key towards us. */ private boolean pocket(Job.Guard q, State s, int g, int c) { int at = s.thief(who, State.AT), d = at < c ? -1 : 1; return s.guard(g, State.PROG) == s.guard(g, State.DUR) && !j.keys.get(q.key).belly && State.task(j, j.crew[who], Plan.KEY + q.key) > 0 && d == -s.guard(g, State.DIR); }
    /** Somebody is in there already. */ private void full() { State s = night.at(end(who)); int at = s.thief(who, State.AT); if (at >= j.cells || j.thing[at] < 0 || !hides(j.thing[at])) return; for (int k = 0; k < j.crew.length; k++) if (k != who && s.thief(k, State.HIDE) == j.thing[at] + 1) say("only one fits in there", -1, -1, Pen.RED, 2.4f); }
    private void finish(boolean act) {
        drawing = false; if (mode == BUST) { return; } if (act && moved && !changed && eye != null) { far = true; lead(eye); far = false; if (mode == BUST) return; } if (act && moved && eye != null && options().length == 0) { near(); full(); } if (mode == BUST) return; int e = end(who); boolean used = false; if (act && moved && changed) { int[] o = options(); if (o.length == 1 && o[0] != Plan.BAIT) { use(o[0]); used = true; } } if (!used && mode == PLAN && now < e) coming = e; if (mode == PLAN) { if (changed) spoilt = 0; remember(before); }
        if (!changed && act && !moved) say((j.crew[who] == Job.ME ? "I" : Cast.NAME[j.crew[who]]) + " " + Names.skill(j.crew[who]), -1, -1, Ui.INKS[j.crew[who]], 2.2f);
    }
    /** Whether the time was ever drawn along. */ boolean pulled; private void pull(Ui ui, float x) { pulled = true; float len = span(), a = stripX(ui), b = ui.w - 26 * ui.u; float t = V.clamp((x - a) / (b - a), 0, 1) * len; now = t; int c = night.caught(); if (c >= 0) now = Math.min(now, c); lastTick = (int) now; coming = back = -1; }
    private float stripX(Ui ui) { return 26 * ui.u; }
    private float span() { float need = Math.max(Math.max(night.end(), par), now) + 14; while (spanAt < need) spanAt *= 1.5f; if (!scrub && spanAt > 160 && Math.max(need, 0) < spanAt / 2.5f) spanAt /= 1.5f; return spanAt; } private float spanAt = 107;

    void button(Ui ui, int b) {
        if (mode != PLAN) return; if (b == B_OPT && now > end(who) + 2) { before = texts(); int e = end(who), t = (int) now; night.plan[who].add(Plan.WAIT, t - e); night.changed(e - 1); changed = true; if (check(e - 1)) { spoilt = 0; remember(before); host.sound(205, 0); } return; } if (b >= B_OPT && b < B_OPT + 6) { int[] o = options(); if (b - B_OPT < o.length) { before = texts(); int e = end(who); if (now < e) { now = e; lastTick = e; } else if (now > e) { now = e; lastTick = e; } use(o[b - B_OPT]); if (mode == PLAN) remember(before); } return; }
        if (b >= B_FACE && b < B_FACE + 4) { who = b - B_FACE; coming = -1; int e = end(who); if (now > e) back = e; else coming = e; say((j.crew[who] == Job.ME ? "I" : Cast.NAME[j.crew[who]]) + " " + Names.skill(j.crew[who]), -1, -1, Ui.INKS[j.crew[who]], 2.4f); host.sound(200, 0); return; }
        switch (b) { case B_UNDO: spoilt = 0; int at = undoAt(); if (at >= 0) { String[] o = undo.remove(at), z = texts(); int w = Integer.parseInt(o[o.length - 1]); for (int i = 0; i < z.length; i++) if (w < 0 || w == i) z[i] = o[i]; texts(z); if (w < 0) while (undo.size() > at) undo.remove(at); now = Math.min(now, night.end()); int e = end(who); if (now > e) back = e; lastTick = (int) now; host.sound(202, 0); } break; case B_GO: go(); break; case B_OUT: host.leave(); break; case B_IDEA: spoilt = 0; host.idea(this); break; default: }
    }
    /** Whether everybody is out already and only the end of the film is left: leaving now must not lose the job. */ boolean through() { return mode == FILM && won && now >= time; }
    void go() { boolean any = false; for (Plan p : night.plan) any |= p.n > 0; if (!any) { say("draw a way first", -1, -1, Pen.RED, 2); return; } mode = FILM; night.soft(false); now = 0; lastTick = 0; freeze = 0; filmV = 1.1f; coming = back = -1; fxn = 0; won = night.won(); int e = night.end(); filmEnd = won ? e + 7 : e + 2; if (won) for (int k = 0; k < j.crew.length; k++) if (!j.safe[night.at(e + 1).thiefCell(k)]) filmEnd = e + 1; for (Actor a : sc.cast.thief) a.start("go"); if (won) { State s = night.at(e + 1); int all = s.stolen(); stars = 1 + (all == j.loots.size() ? 1 : 0) + (quick(e, par) && !helped ? 1 : 0); time = e; gold = all == j.loots.size(); } host.sound(203, 0); }
    /** The clock on the card shows whole seconds, so whole seconds count. */ static boolean quick(int time, int par) { return (time + 3) / 4 <= (par + 3) / 4; }
    int time; boolean gold; /** Set when the gang is only watched. */ Guarding watch;
    /** Back to planning after the film, with the plan as it was. */ void again() { mode = PLAN; night.soft(true); freeze = 0; now = night.end(who); lastTick = (int) now; coming = back = -1; }
    private void tap(Ui ui, Xray r, float x, float y) {
        float a = r.wx(x, y), b = r.wy(x, y); for (int g = 0; g < j.guards.size(); g++) { boolean dog = j.guards.get(g).kind == Job.DOG; float gx = dog ? sc.cast.dogX[g] : sc.cast.guard[g].x, gy = dog ? sc.cast.dogY[g] : sc.cast.guard[g].y; if (Math.abs(a - gx) < .5f && b > gy - .1f && b < gy + 2) { say(Names.guard(j, g, night.at((int) now)), x, y - 130 * ui.u, Pen.INK, 2.6f); return; } }
        int fl = (int) Math.floor(b / Scene.FH), c = (int) Math.floor(a / Scene.CW); if (fl < 0 || fl >= j.f || c < 0 || c >= j.w) return; int n = j.node(fl, c); int[] o = options(); for (int w : o) if (w < 1000 && j.things.get(w).node == n) { button(ui, B_OPT + index(o, w)); return; }
        for (int e = Math.max(n - 1, 0); e <= n; e++) if (e / j.w == fl && j.x(e) < j.w - 1 && Math.abs(a - (j.x(e) + 1) * Scene.CW) < .3f) { String w = Names.edge(j, e); if (w != null) { say(w, x, y - 120 * ui.u, Pen.INK, 2.4f); return; } }
        if (j.duct[n] && b - fl * Scene.FH > 1.65f) { say("only Mia fits", x, y - 90 * ui.u, Pen.INK, 2.2f); return; } if (j.thing[n] >= 0) { say(Names.thing(j, j.things.get(j.thing[n])), x, y - 120 * ui.u, Pen.INK, 2.4f); return; } if (j.up[n] == Job.PIPE) say("Mia and I can climb", x, y - 90 * ui.u, Pen.INK, 2.2f); else if (j.up[n] == Job.LADDER) say("not with heavy things", x, y - 90 * ui.u, Pen.INK, 2.2f);
    }
    private static int index(int[] o, int w) { for (int i = 0; i < o.length; i++) if (o[i] == w) return i; return 0; }

    // ---- pen over the picture -------------------------------------------------------------------------------------------------------
    private float[] line = new float[512]; private int ln; private void pt(float x, float y) { if (ln + 2 > line.length) line = java.util.Arrays.copyOf(line, ln * 2); line[ln++] = x; line[ln++] = y; }
    private void route(Ui ui, Xray r, Pen p, int k, float a) {
        Plan q = night.plan[k]; if (q.n == 0) return; int at = j.start[k], dir = 0; float lift = .62f + .12f * k, up = 0, u = ui.u; ln = 0; int ink = Ui.INKS[j.crew[k]]; float x0 = 0, y0 = 0; pt(r.sx(sc.X(at), 0, 0), r.sy(sc.X(at), sc.Y(at) + lift, 0)); float width = Math.max(5 * u, zoom * .055f) * (k == who ? 1.15f : .8f); int marks = 0; float[] mk = new float[64];
        for (int i = 0; i < q.n; i++) { if (q.op[i] == Plan.GO) { int to = q.arg[i], f = to % j.cells; int d = Integer.signum(j.x(f) - j.x(at % j.cells)); if (d != 0 && dir != 0 && d != dir) up = (up + .13f) % .8f; if (d != 0) dir = d; at = to; float y = sc.Y(f) + (to >= j.cells ? 1.95f : lift + up); pt(r.sx(sc.X(f), y, 0), r.sy(sc.X(f), y, 0)); }
            else if (marks < 60) { int f = at % j.cells; mk[marks++] = line[ln - 2]; mk[marks++] = line[ln - 1]; mk[marks++] = q.op[i]; mk[marks++] = q.arg[i]; } }
        // rounded corners
        float[] s = new float[ln * 3]; int n = 0; for (int i = 0; i < ln; i += 2) { if (i == 0 || i == ln - 2) { s[n++] = line[i]; s[n++] = line[i + 1]; continue; } float t = .3f; s[n++] = line[i] + (line[i - 2] - line[i]) * t; s[n++] = line[i + 1] + (line[i - 1] - line[i + 1]) * t; s[n++] = line[i] + (line[i + 2] - line[i]) * t; s[n++] = line[i + 1] + (line[i + 3] - line[i + 1]) * t; }
        p.ink(ink, a); p.line(s, n / 2, width, 1.2f * u, k * 3 + 1); if (n >= 4) p.head(s[n - 4], s[n - 3], s[n - 2], s[n - 1], width * 3.4f, width);
        for (int i = 0; i < marks; i += 4) { if (mk[i + 2] == Plan.USE) p.ring(mk[i], mk[i + 1], zoom * .20f, zoom * .20f, width * .8f, 1, i + k); else if (mk[i + 3] >= 2) { int d = (int) Math.min(5, 1 + mk[i + 3] / 8); for (int e = 0; e < d; e++) p.dot(mk[i] + (e - (d - 1) / 2f) * width * 2.4f, mk[i + 1] - zoom * .16f, width * .8f); } }
    }
    private void over(Ui ui, Xray r, Pen p, State s, State n, float f) {
        float u = ui.u; boolean plan = mode == PLAN || mode == BUST;
        if (plan) { for (int k = 0; k < j.crew.length; k++) if (k != who) route(ui, r, p, k, .32f); route(ui, r, p, who, .92f); }
        // what we came for
        if (mode != END) for (Job.Loot l : j.loots) if (s.loot(l.id) == -1 && sc.cast.lift[l.id] == 0) { float x = r.sx(sc.X(l.node), 0, 0), y = r.sy(sc.X(l.node), sc.Y(l.node) + (l.heavy ? .55f : j.things.get(l.thing).kind == Job.SAFE ? .30f : .88f), 0), q = zoom * (l.heavy ? .62f : .36f); if (l.main) p.ink(Pen.RED, plan ? .95f : .6f).ring(x, y, q, q, zoom * .045f, 1, l.id); else { p.ink(0xB07800, .9f); for (int i = 0; i < 4; i++) { double a = i * 1.57 + clock * .4; float c = V.cos(a), z = V.sin(a); p.line(zoom * .03f, 0, x + c * q * .8f, y + z * q * .8f, x + c * q * 1.05f, y + z * q * 1.05f); } } }
        for (int i = 0; i < j.keys.size(); i++) if (j.keys.get(i).guard < 0 && s.key(i) < 0) { int c = j.keys.get(i).node; p.ink(0xB07800, .9f).ring(r.sx(sc.X(c), 0, 0), r.sy(sc.X(c), sc.Y(c) + 1.25f, 0), zoom * .3f, zoom * .3f, zoom * .03f, 1, 5); }
        // names
        float[] taken = new float[(j.crew.length + fxn) * 3]; int heads = sc.cast.guard.length + j.crew.length; float[] hd = new float[heads * 2]; for (int q = 0; q < heads; q++) { Actor a = q < j.crew.length ? sc.cast.thief[q] : sc.cast.guard[q - j.crew.length]; if (a == null || q >= j.crew.length && j.guards.get(q - j.crew.length).kind == Job.DOG) { hd[q * 2] = -9999; continue; } hd[q * 2] = r.sx(a.at(People.HEAD, 0), 0, 0); hd[q * 2 + 1] = r.sy(a.at(People.HEAD, 0), a.at(People.HEAD, 1) + .06f * a.size, a.at(People.HEAD, 2)); }
        for (int k = 0; k < j.crew.length; k++) { Actor a = sc.cast.thief[k]; boolean me = k == who && plan; float x = r.sx(a.x, a.y, a.z), y = r.sy(a.x, a.y + (s.thief(k, State.AT) >= j.cells && s.thief(k, State.TO) >= j.cells ? .85f : 1.86f) * a.size, a.z) - (s.thief(k, State.HIDE) > 0 ? 20 * u : 0); float size = me ? 46 : 36; float ny = y - 10 * u, nw = p.wide(Cast.NAME[j.crew[k]], size * u) / 2 + 7 * u; for (int pass = 0; pass < 6; pass++) { boolean hit = false; for (int q = 0; q < k; q++) if (taken[q * 3 + 2] > 0 && Math.abs(taken[q * 3] - x) < taken[q * 3 + 2] + nw && Math.abs(taken[q * 3 + 1] - ny) < 46 * u) { ny = taken[q * 3 + 1] - 47 * u; hit = true; } for (int q = 0; q < heads; q++) if (Math.abs(hd[q * 2] - x) < nw + zoom * .10f && Math.abs(hd[q * 2 + 1] - ny) < zoom * .14f + size * .46f * u) { ny = hd[q * 2 + 1] - zoom * .15f - size * .48f * u; hit = true; } if (!hit) break; } taken[k * 3] = x; taken[k * 3 + 1] = ny; taken[k * 3 + 2] = nw; p.ink(0xF4F9F7, .72f).box(x - nw, ny - size * .46f * u, nw * 2, size * .92f * u); p.ink(Ui.INKS[j.crew[k]], me ? 1 : .85f).text(watch != null && j.crew[k] == Job.ME ? "thief" : Cast.NAME[j.crew[k]], x, ny, size * u, .5f); }
        for (int g = 0; g < j.guards.size(); g++) { Actor a = sc.cast.guard[g]; int w = n.guard(g, State.WHAT); if (j.guards.get(g).kind == Job.DOG) continue; float x = r.sx(a.x, a.y, 0), y = r.sy(a.x, a.y + 1.8f, 0); if (w == State.SLEEP) for (int i = 0; i < 3; i++) { float t = (clock * .4f + i / 3f) % 1; p.ink(Pen.INK, (1 - t) * .8f).text("z", x + (20 + t * 40) * u, y - t * 70 * u, (24 + t * 24) * u, .5f, .2f); } else if (w == State.ALERT || w == State.SEARCH) p.ink(Pen.RED, 1).text(w == State.ALERT ? "!" : "?", x, y - 6 * u, 76 * u, .5f); }
        for (int i = 0; i < fxn; i++) { float t = fx[i * 4 + 2], a = V.clamp((1.3f - t) * 3, 0, 1), z = 40 * u * V.clamp(t * 9, .3f, 1); float x = V.clamp(r.sx(fx[i * 4], fx[i * 4 + 1], 0), 110 * u, ui.w - 110 * u); z *= fx[i * 4 + 3] == 1 ? 1.3f : 1; float ny = r.sy(fx[i * 4], fx[i * 4 + 1], 0) - t * 26 * u, nw = p.wide(fxs[i], z) / 2 + 8 * u; int m = j.crew.length + i; for (int q = 0; q < m; q++) if (taken[q * 3 + 2] > 0 && Math.abs(taken[q * 3] - x) < taken[q * 3 + 2] + nw && Math.abs(taken[q * 3 + 1] - ny) < 54 * u) { ny = taken[q * 3 + 1] - 55 * u; q = -1; } taken[m * 3] = x; taken[m * 3 + 1] = ny; taken[m * 3 + 2] = nw; p.ink(0xF4F9F7, .72f * a).box(x - nw, ny - z * .5f, nw * 2, z); p.ink(fx[i * 4 + 3] == 1 ? Pen.RED : Pen.INK, a).text(fxs[i], x, ny, z, .5f, -.05f); }
        if (s.caught() >= 0) { Actor a = sc.cast.thief[s.caught()]; float x = r.sx(a.x, a.y, 0), y = r.sy(a.x, a.y + .9f * a.size, 0), g = V.clamp(freeze * 4, 0, 1); p.ink(Pen.RED, 1).ring(x, y, zoom * .75f, zoom * 1.05f, 13 * u, g, 4); float bx, by; if (s.why() == State.FILMED) { Job.Camera c = j.cameras.get(s.by()); bx = r.sx(sc.X(c.node), 0, 0); by = r.sy(sc.X(c.node), sc.Y(c.node) + 2, 0); } else if (s.why() == State.SMELLED) { bx = r.sx(sc.cast.dogX[s.by()], 0, 0); by = r.sy(sc.cast.dogX[s.by()], sc.cast.dogY[s.by()] + .8f, 0); } else { Actor q = sc.cast.guard[s.by()]; bx = r.sx(q.x, 0, 0); by = r.sy(q.x, q.y + 1.5f, 0); } if (g > .3f && V.hyp(bx - x, by - y) > zoom) { float dx = x - bx, dy = y - by, l = V.hyp(dx, dy), e = 1 - zoom * .8f / l; p.line(9 * u, 1, bx + dx * .1f, by + dy * .1f, bx + dx * e, by + dy * e).head(bx, by, bx + dx * e, by + dy * e, 34 * u, 9 * u); } float ty = y - zoom * 1.25f; if (ty < headY(ui) + 60 * u) ty = y + zoom * 1.35f; p.text(why(s.why()), V.clamp(x, 190 * u, ui.w - 190 * u), ty, 84 * u * Math.min(1, .5f + g), .5f, -.06f); }
        if (coach != null) coach.draw(this, ui, r, p, s, clock);
        // what can be done here
        if (mode == PLAN && !drawing && now >= end(who) - .01f && coming < 0 && back < 0) { boolean late = now > end(who) + 2; int[] o = late ? new int[coach != null && coach.busy() ? 0 : 1] : options(); Actor a = sc.cast.thief[who]; for (int i = 0; i < o.length; i++) { String w = late ? "wait till now" : Names.act(j, o[i]); float z = 46 * u, l = p.wide(w, z) + 56 * u, x = V.clamp(r.sx(a.x, a.y, 0) + (i - (o.length - 1) / 2f) * 230 * u, l / 2 + 8 * u, ui.w - l / 2 - 8 * u), y = Math.min(r.sy(a.x, a.y, 0) + 44 * u, panelY(ui) - 46 * u); int ink = Ui.INKS[j.crew[who]]; float pu = 3 * u * V.sin(clock * 6); p.ink(ink, 1).box(x - l / 2 - pu, y - 36 * u - pu, l + pu * 2, 74 * u + pu * 2); p.ink(0xFFFFFF, 1).text(w, x, y, z, .5f); ui.spot(B_OPT + i, x - l / 2, y - 40 * u, l, 84 * u); } }
        if (wordT > 0 && mode == PLAN && wordInk == Pen.RED && word.endsWith(" here")) p.ink(Pen.RED, V.clamp(wordT * 3, 0, .9f)).ring(r.sx(sign[0], 0, 0), r.sy(sign[0], sign[1], 0), zoom * .5f, zoom * .62f, 7 * u, 1, 4);
        if (wordT > 0) { float x = wordX, y = wordY; if (x < 0) { x = ui.w / 2; y = panelY(ui) - 46 * u; } float z = 52 * u, l = p.wide(word, z) / 2 + 24 * u; x = V.clamp(x, l + 6 * u, ui.w - l - 6 * u); y = Math.max(y, headY(ui) + 50 * u); float a = V.clamp(wordT * 4, 0, 1); p.ink(0xF4F9F7, .93f * a).box(x - l, y - 38 * u, l * 2, 78 * u); p.ink(wordInk, a).text(word, x, y, z, .5f, 0); }
        
    }

    private void panel(Ui ui, Xray r, Pen p, State s) {
        float u = ui.u, hy = headY(ui), py = panelY(ui), W = ui.w; ui.clear0(B_OPT); if (watch != null) return; int mains = 0; for (Job.Loot l : j.loots) if (l.main) mains++;
        float[] win = new float[mains * 4]; for (int i = 0; i < mains; i++) { win[i * 4] = W - (124 + (mains - 1 - i) * 118) * u; win[i * 4 + 1] = ui.top + 14 * u; win[i * 4 + 2] = 108 * u; win[i * 4 + 3] = 104 * u; } ui.band(0, hy, win); ui.holes(hy - 5 * u, .0f);
        p.ink(Pen.PALE, 1); float bx = 48 * u, by = ui.top + 66 * u; p.line(8 * u, 1, bx + 22 * u, by - 24 * u, bx - 6 * u, by, bx + 22 * u, by + 24 * u); ui.spot(B_OUT, 0, ui.top, 110 * u, 130 * u); p.text(title, 104 * u, by, 50 * u, 0);
        int m = 0; for (Job.Loot l : j.loots) if (l.main) { if (s.loot(l.id) >= 100) { float x = W - (70 + m * 118) * u, y = ui.top + 70 * u; p.ink(Pen.GREEN, 1).line(12 * u, 1, x - 26 * u, y, x - 6 * u, y + 24 * u, x + 34 * u, y - 34 * u); } m++; }
        // the strip of time
        float sy = py + 14 * u, sh = stripH(ui), a = stripX(ui), b = W - 26 * u, fy = py + sh + 28 * u; float[] fw = new float[face.length * 4 + 4]; for (int k = 0; k < face.length; k++) { fw[k * 4] = faceX(ui, k); fw[k * 4 + 1] = fy; fw[k * 4 + 2] = FW * u; fw[k * 4 + 3] = FH * u; } float gw = 210 * u, gx = W - 26 * u - gw; fw[face.length * 4] = gx; fw[face.length * 4 + 1] = fy; fw[face.length * 4 + 2] = gw; fw[face.length * 4 + 3] = FH * u; ui.band(py, ui.h, fw);
        p.ink(0x26354A, 1).box(a, sy, b - a, sh - 12 * u); ui.spot(B_STRIP, 0, py, W, sh + 14 * u); float len = span(), k1 = (b - a) / len; p.ink(DIM, .5f); for (int t = 0; t < len; t += 4) p.box(a + t * k1, sy, (t % 40 == 0 ? 3 : 1.5f) * u, (t % 40 == 0 ? 14 : 7) * u);
        for (int k = 0; k < j.crew.length; k++) { float y = sy + (25 + k * 30) * u; Plan q = night.plan[k]; int e = end(k); int ink = LIGHT[j.crew[k]]; int from = 0; State o = night.at(0); int kind = kind(o, k); for (int t = 1; t <= e; t++) { int c = kind(night.at(t), k); if (c != kind || t == e) { float x0 = a + from * k1, x1 = a + t * k1; p.ink(ink, k == who ? 1 : .55f); if (kind == 1) p.box(x0, y - 6 * u, x1 - x0, 12 * u); else if (kind == 2) p.box(x0, y - 11 * u, x1 - x0, 22 * u); else for (float x = x0 + 5 * u; x < x1; x += 13 * u) p.dot(x, y, 4 * u); from = t; kind = c; } } }
        if (par > 0 && par < len) { float x = a + par * k1; ui.star(x, sy + sh - 34 * u, 13 * u, true, 0xF6C22A, .9f); p.ink(0xF6C22A, .6f).box(x - 1.5f * u, sy, 3 * u, sh - 50 * u); }
        if (mode == PLAN) { int c = trouble(); if (c >= 0) { float x = a + c * k1; p.ink(0xFF4A4A, 1).text("!", x, sy + sh / 2, 54 * u, .5f); } }
        float nx = a + now * k1; p.ink(0xFFFFFF, 1).box(nx - 3 * u, sy - 8 * u, 6 * u, sh + 2 * u).dot(nx, sy - 6 * u, 12 * u);
        for (int k = 0; k < face.length; k++) { float x = faceX(ui, k); p.ink(LIGHT[j.crew[k]], k == who ? 1 : .35f); if (k == who) { p.box(x - 6 * u, fy - 6 * u, FW * u + 12 * u, 6 * u).box(x - 6 * u, fy + FH * u, FW * u + 12 * u, 6 * u).box(x - 6 * u, fy, 6 * u, FH * u).box(x + FW * u, fy, 6 * u, FH * u); } else p.ink(FILMDIM, .28f).box(x, fy, FW * u, FH * u); p.ink(k == who ? 0xFFFFFF : DIM, 1).text(Cast.NAME[j.crew[k]], x + FW * u / 2, fy + (FH + 24) * u, 32 * u, .5f); ui.spot(B_FACE + k, x, fy, FW * u, (FH + 40) * u); }
        boolean ready = mode == PLAN && night.won(); float pulse = ready ? .5f + .5f * V.sin(clock * 6) : 0; p.ink(mode == PLAN ? Pen.RED : DIM, mode == FILM ? .25f : 1).ring(gx + gw / 2, fy + FH * u / 2, 88 * u + pulse * 8 * u, 56 * u + pulse * 5 * u, (8 + 5 * pulse) * u, 1, 2); if (mode == FILM) p.ink(Pen.INK, filmV > 2 ? 1 : .55f + .3f * V.sin(clock * 5)).text(">>", gx + gw / 2, fy + FH * u / 2 - 8 * u, 84 * u, .5f).text(filmV > 2 ? won ? "to the end" : "slower" : "faster", gx + gw / 2, fy + FH * u - 22 * u, 32 * u, .5f); else p.text("GO!", gx + gw / 2, fy + FH * u / 2, 84 * u, .5f, -.04f); ui.spot(B_GO, gx, fy, gw, FH * u);
        float ix = gx - 78 * u, ux = j.crew.length > 3 ? ix : ix - 0 * u; { float iy = fy + 40 * u; p.ink(0xF6C22A, 1).ring(ix, iy - 8 * u, 21 * u, 23 * u, 5 * u, 1, 4).line(5 * u, 0, ix - 8 * u, iy + 20 * u, ix + 8 * u, iy + 20 * u).line(5 * u, 0, ix - 6 * u, iy + 28 * u, ix + 6 * u, iy + 28 * u); p.text("idea", ix, fy + 86 * u - 0, 30 * u, .5f); ui.spot(B_IDEA, ix - 62 * u, fy - 20 * u, 124 * u, 116 * u); } fy += 76 * u; boolean can = undoAt() >= 0 && mode == PLAN; ui.undo(ux, fy + 58 * u, 24 * u, can ? Pen.PALE : DIM, can ? 1 : .4f); p.ink(can ? Pen.PALE : DIM, can ? 1 : .4f).text("undo", ux, fy + 100 * u, 30 * u, .5f); ui.spot(B_UNDO, ux - 62 * u, fy + 22 * u, 124 * u, 100 * u);
    }
    static final int[] LIGHT = {0xFF5A55, 0xC98BFF, 0x3FD0BE, 0xE0A873}; private static final int DIM = Ui.DIM, FILMDIM = Ui.FILM;
    private int troubleAt = -2; private String troubleKey = "";
    private int trouble() { StringBuilder b = new StringBuilder(); for (Plan p : night.plan) b.append(p.n).append('.').append(p.n > 0 ? p.arg[p.n - 1] : 0).append(' '); String k = b.toString(); if (!k.equals(troubleKey)) { troubleKey = k; troubleAt = night.caught(); } return troubleAt; }
    private int kind(State s, int k) { int m = s.thief(k, State.MODE); return s.thief(k, State.PROG) < s.thief(k, State.DUR) || m == State.MOVE ? 1 : m == State.USING ? 2 : 0; }
    boolean speaking() { return wordT > 0; }
    /** Takes over a plan up to where everybody is by some step. */
    void adopt(Plan[] b, int[] upto, int k, int cell, boolean last) { String[] old = texts(); helped = true; Plan one = b[k].copy(); one.n = Math.min(one.n, upto[k]); night.plan[k].set(one); night.changed(0); boolean fine = night.at(end(k)).thief(k, State.AT) == cell || last; for (int t = 0; t <= night.end() && fine; t++) fine = night.at(t).caught() < 0; if (last) fine &= night.won(); for (int q = 0; q < j.crew.length && fine; q++) if (q != k) for (int i = 0; i < night.plan[q].n; i++) if (night.at(end(q)).thief(q, State.PC) < night.plan[q].n) fine = false; if (fine && !night.plan[k].text().equals(old[k])) { remember(old, k); who = k; now = 0; lastTick = 0; back = -1; coming = end(k); host.sound(200, 0); return; } for (int q = 0; q < b.length; q++) { Plan p = b[q].copy(); p.n = Math.min(p.n, upto[q]); night.plan[q].set(p); } night.changed(0); remember(old, -1); boolean mine = false; for (String o : old) mine |= o.length() > 0; if (mine) say("a new plan. Undo brings yours back", -1, -1, Pen.INK, 3); who = k; now = 0; lastTick = 0; back = -1; coming = end(k); host.sound(200, 0); }
    boolean drawing() { return drawing; }
    boolean quiet() { return !drawing && coming < 0 && back < 0; }
    /** The last change of the thief whose turn it is. */ private int undoAt() { for (int i = undo.size() - 1; i >= 0; i--) { String[] o = undo.get(i); int w = Integer.parseInt(o[o.length - 1]); if (w == who || w < 0) return i; } return -1; }
    int undos() { return undo.size(); }
}
