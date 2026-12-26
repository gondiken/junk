package nail.game;

import java.util.ArrayList;
import nail.audio.Sound;
import nail.gfx.Draw;
import nail.sim.Field;
import nail.sim.Link;
import nail.sim.Pole;
import nail.sim.Who;

/** One battle on the screen: fingers, words, goal and what the level's script asks for. */
public final class Battle {
    public final Field f; public final Level level; public final Story st;
    private Ui ui; private View v; private final Sound snd; private final Platform dev;
    public int stage; public float since, clock; private float rest;
    public static final int PLAY = 0, WON = 1, LOST = 2; public int result; public float ended;
    /** Why it was lost, and what would help. */
    public String why, hint;
    /** Which captains the player may use the trick button for. */
    public boolean tricks = true, paused;
    public float fast = 1;

    public Battle(Level l, Story st, Ui ui, View v, Sound snd, Platform dev) {
        level = l; this.st = st; this.ui = ui; this.v = v; this.snd = snd; this.dev = dev; f = new Field(l.h); f.perks = st.perks; for (int w = 0; w < Who.COUNT; w++) st.perks.back[w] = (st.rang >> w & 1) == 1; f.thick = Levels.thick(st); f.rustHand = hand(st.hard); if (v != null) { layout(); v.clear(); } l.set(this); f.step();
    }
    /** The screen was made anew: everything drawn has to be loaded again. */
    void fresh(Ui ui, View v) { this.ui = ui; this.v = v; layout(); }
    void harder() { f.rustHand = hand(st.hard); f.thick = Levels.thick(st); }
    private static float hand(int hard) { return hard == 0 ? 0.72f : hard == 1 ? 1 : 1.3f; }
    private float high, room, base; public float cam, zoom = 1; private float camTo = -1;
    public void layout() {
        float low = 92 + ui.bottom; high = (54 + ui.top) * ui.s; room = (ui.h - low) * ui.s - high; base = Math.min(ui.w * ui.s / Field.W, room / 16.2f);
        v.open(level.plate, level.h, base, 0, 0); v.panels(high - 4 * ui.s, low * ui.s - 4 * ui.s); if (cam == 0) cam = level.h; look();
    }
    private void look() {
        float least = Math.min(1, room / (level.h * base)); zoom = Math.max(least, Math.min(1.7f, zoom)); float s = base * zoom, half = room / s / 2; cam = level.h * s <= room + 1 ? level.h / 2 : Math.max(half, Math.min(level.h - half, cam));
        float sx = Field.W * s <= ui.w * ui.s ? 0 : side; side = sx = Math.max(-(Field.W * s - ui.w * ui.s) / 2, Math.min((Field.W * s - ui.w * ui.s) / 2, sx)); if (Field.W * s <= ui.w * ui.s) side = sx = 0;
        v.move(s, (ui.w * ui.s - Field.W * s) / 2 + sx, high + room / 2 - cam * s);
    }
    private float side;
    /** Turns the view to a place, gently. */
    public void see(float y) { camTo = y; }

    // ---- For the scripts ------------------------------------------------------------------------------------------------------------------------------

    public void next() { stage++; since = 0; }
    public void to(int s) { stage = s; since = 0; }
    private static final class Line { int who; String t; float left, all; boolean hold; float x, y; }
    private final ArrayList<Line> lines = new ArrayList<Line>();
    /** Somebody says something. The battle goes on meanwhile. */
    public void say(int who, String t) { line(who, t, false); }
    /** The same, but everything waits until it is read. */
    public void tell(int who, String t) { line(who, t, true); }
    private void line(int who, String t, boolean hold) { Line l = new Line(); l.who = who; l.t = t; l.hold = hold; l.all = l.left = hold ? 99 : 1.5f + t.length() * 0.065f; lines.add(l); }
    public boolean quiet() { return lines.isEmpty(); }
    public boolean holds() { return !lines.isEmpty() && lines.get(0).hold; }
    public void hush() { lines.clear(); }
    /** What is said now, for checks. */
    public String saying() { return lines.isEmpty() ? null : name(lines.get(0).who) + ": " + lines.get(0).t; }

    static String name(int who) { return who == Lessons.PENNY ? "Penny" : Who.NAME[who]; }
    static int thread(int who) { return who == Lessons.PENNY ? 0xB8622E : View.THREAD[who]; }
    public void stopFingers() { fingers.clear(); }
    public String goal = ""; public int goalIcon = -1, goalLeft; public float goalBar = -1;
    public void goal(String t, int icon, int left) { goal = t; goalIcon = icon; goalLeft = left; goalBar = -1; }
    public void bar(String t, int icon, float done) { goal = t; goalIcon = icon; goalLeft = -1; goalBar = done; }
    private float goalNew; private String shown = "";
    /** Without a filing, a loose splinter or a tin to draw on nothing can change any more. */
    private float bare;
    private void dry() { if (result != PLAY || level instanceof Lessons.Lesson) return; bare = f.filings(0) == 0 && f.filings(2) == 0 && f.count(Pole.TIN, 0) == 0 && f.count(Pole.TIN, 2) == 0 ? bare + Field.DT : 0; if (bare > 4) lose("No iron left anywhere.", "Keep one tin clean: filings grow there."); }
    /** What the result card says when the battle was won in its own way; seconds since the last source of rust went. */
    public String praise; float letGo;
    /** With the nests gone the sign says what is still in the way. */
    private void left() {
        boolean clean = goalIcon >= 0 && goalIcon != 111 && goalLeft == 0 && goalBar < 0; if (!clean && !owed || level instanceof Lessons.Lesson) return;
        for (Pole p : f.poles) if (p.captain() && p.side == 1) { goal("Win " + Who.NAME[p.who] + " back", p.who, 1); return; }
        if (!clean) return; if (nests() > 0) { goal("Clean up the rust", 12, nests()); return; }
        int k = f.beasts(); if (k > 0) { for (Pole p : f.poles) if (p.side == 1 && (p.kind == Pole.LUMP || p.kind == Pole.MAGNET || p.kind == Pole.HOPPER)) { goal("Rust still roams", p.kind == Pole.LUMP ? 312 : p.kind == Pole.MAGNET ? 310 : 313, k); return; } }
        k = f.count(Pole.TIN, 1); if (k > 0 && f.filings(1) > 4) { goal(k == 1 ? "Win the tin back" : "Win the tins back", 9, k); return; }
        if (f.filings(1) > 4) goal("Loose rust", -1, f.filings(1));
    }

    /** A finger that shows a way, until it is taken: from a captain to a place. */
    private int handWho = -1; private float handX, handY, handT; private boolean handTap;
    public void show(int who, float x, float y) { if (handWho != who || handX != x || handY != y || handTap) handT = 0; handWho = who; handX = x; handY = y; handTap = false; }
    public void showTap(int who) { if (handWho != who || !handTap) handT = 0; handWho = who; handTap = true; }
    private Pole handPole;
    /** The finger taps a tin or tack. */
    public void showPour(Pole p) { if (handPole != p) handT = 0; handWho = -1; handPole = p; }
    public void unshow() { handWho = -1; handPole = null; }
    /** What the finger shows, for checks: who and where to, or -1 for a tap. */
    public float[] pointed() { return handPole != null ? new float[]{-3, handPole.id} : handWho < 0 ? null : new float[]{handWho, handTap ? -1 : handX, handY}; }
    public boolean showing() { return handWho >= 0; }

    public Pole friend(int who, float x, float y, int k) { return f.captain(who, 0, x, y, k); }
    public Pole nest(float x, float y, int k, float pace, int wave) { Pole p = f.pole(Pole.NEST, 0, 1, x, y); p.pace = pace; p.wave = wave; f.around(p, k); return p; }
    public Pole tin(float x, float y, int side) { Pole p = f.pole(Pole.TIN, 0, side, x, y); if (side < 2) f.around(p, 10); return p; }
    public Pole tack(float x, float y, int side) { Pole p = f.pole(Pole.TACK, 0, side, x, y); p.fixed = true; return p; }
    public void dear(int who) { Pole p = f.captain(who); if (p != null) p.dear = true; }
    /** Somebody of the team other than Nail, to answer. */
    public int any() { int best = Who.NAIL; for (int w = 1; w < Who.COUNT; w++) if (mine(w) != null && (best == 0 || (w * 7 + (int) clock) % 5 > 2)) best = w; return best; }
    public void sound(int s) { snd.play(s, 1, 1, 0); }
    public void splash(float x, float y) { if (v == null) return; v.burst(x, y, 40, 5, 3); v.shake = 0.8f; snd.play(Sfx.DROP, 1, 1, x / 5 - 1); }
    public int nests() { return f.count(Pole.NEST, 1); }
    public int reds() { return f.count(Pole.CAPTAIN, 1); }
    public Pole mine(int who) { Pole p = f.captain(who); return p != null && p.side == 0 ? p : null; }

    /** The level is done, but the story can't go on without Nail. */
    private boolean owed;
    public void win() { Pole n = f.captain(Who.NAIL); if (n != null && n.side == 1 && !(level instanceof Lessons.Lesson)) { owed = true; return; } if (result == PLAY) { result = WON; ended = 0; snd.play(Sfx.WIN, 1, 1, 0); } }
    public void lose(String why, String hint) { if (result == PLAY) { result = LOST; ended = 0; this.why = why; this.hint = hint; snd.play(Sfx.LOSS, 1, 1, 0); } }

    // ---- Fingers ----------------------------------------------------------------------------------------------------------------------------------------

    private static final class Finger { int id, who = -1; float x0, y0, x, y, px, py; double t; boolean moved; }
    private final ArrayList<Finger> fingers = new ArrayList<Finger>();
    private double now;

    private Pole grab(float x, float y) { Pole b = null; float bd = 1.55f; for (Pole p : f.poles) if (p.captain() && p.side == 0 && !p.gone) { float d = Field.dist(x, y, p.x, p.y); if (d < bd) { bd = d; b = p; } } return b; }
    public boolean touch(int what, int id, float px, float py) {
        float x = v.fx(px), y = v.fy(py);
        if (what == App.DOWN) {
            if (holds()) { Line l = lines.get(0); if (l.all - l.left > 0.35f) { lines.remove(0); snd.play(Sfx.TAP, 0.5f, 1.1f, 0); } return true; }
            Pole p = grab(x, y); Finger g = new Finger(); g.id = id; g.px = px; g.py = py; if (p == null) { g.x0 = x; g.y0 = y; g.t = now; fingers.add(g); camTo = -1; return true; }             g.who = p.who; g.x0 = g.x = x; g.y0 = g.y = y; g.t = now; fingers.add(g); snd.play(Sfx.GRAB, 0.6f, 1, 0); dev.tick(0.3f); return true;
        }
        for (int i = 0; i < fingers.size(); i++) { Finger g = fingers.get(i); if (g.id != id) continue;
            if (g.who < 0) { ground(what, g, px, py, x, y); return true; } g.px = px; g.py = py;
            Pole p = f.captain(g.who); if (p == null || p.side != 0) { fingers.remove(i); return true; }
            if (what == App.MOVE) {
                if (!g.moved && Field.dist(x, y, g.x0, g.y0) > 0.32f) { g.moved = true; p.stop(); if (handWho == p.who && !handTap) handT = Math.min(handT, -1.2f); }
                if (g.moved && Field.dist(x, y, g.x, g.y) > 0.14f) { p.add(Math.max(0.75f, Math.min(Field.W - 0.75f, x)), Math.max(0.75f, Math.min(f.h - 0.75f, y))); g.x = x; g.y = y; }
            } else { fingers.remove(i); if (what == App.UP && !g.moved && now - g.t < 0.6) trick(g.who); }
            return true; }
        return false;
    }
    /** A finger on the plate itself moves the view; two of them change its size. A tap on a tin or tack pours filings in. */
    private void ground(int what, Finger g, float px, float py, float x, float y) {
        if (what == App.MOVE) {
            Finger o = null; for (Finger q : fingers) if (q != g && q.who < 0) o = q;
            if (Math.abs(px - g.px) + Math.abs(py - g.py) > 1) { if (Field.dist(x, y, g.x0, g.y0) > 0.3f) g.moved = true;
                if (o != null) { float d0 = Field.dist(g.px, g.py, o.px, o.py), d1 = Field.dist(px, py, o.px, o.py); if (d0 > 20) zoom *= d1 / d0; cam -= (py - g.py) / 2 / v.s; side += (px - g.px) / 2; g.moved = o.moved = true; }
                else if (g.moved) { cam -= (py - g.py) / v.s; side += px - g.px; }
                g.px = px; g.py = py; look(); }
        } else { fingers.remove(g); if (what == App.UP && !g.moved && now - g.t < 0.6 && result == PLAY) { Pole t = null; float bd = 0.95f; for (Pole p : f.poles) if (p.kind == Pole.TIN || p.kind == Pole.TACK) { float d = Field.dist(x, y, p.x, p.y); if (d < bd) { bd = d; t = p; } } if (t != null) { if (!f.grow(t)) snd.play(Sfx.NO, 0.5f, 1, 0); } } }
    }
    private float idle;
    private void follow(float dt) {
        // With no finger down the view keeps to the captains.
        idle = fingers.isEmpty() ? idle + dt : 0; if (idle > 3 && !holds() && level.h * v.s > room + 1) { float half = room / v.s / 2, m = 0; int k = 0, seen = 0; for (Pole p : f.poles) if (p.captain() && p.side == 0) { m += p.y; k++; if (Math.abs(p.y - cam) < half - 0.8f) seen++; } if (k > 0 && seen * 2 < k) { idle = 1.5f; camTo = m / k; } }
        if (level.h * v.s <= room + 1) return;
        for (Finger g : fingers) if (g.who >= 0 && g.moved) { float m = room * 0.13f; float e = g.py < high + m ? (g.py - high - m) / m : g.py > high + room - m ? (g.py - high - room + m) / m : 0; if (e != 0) { camTo = -1; cam += Math.max(-1, Math.min(1, e)) * 7 * dt; look(); Pole p = f.captain(g.who); float x = v.fx(g.px), y = v.fy(g.py); if (p != null && p.side == 0 && Field.dist(x, y, g.x, g.y) > 0.14f) { p.add(Math.max(0.75f, Math.min(Field.W - 0.75f, x)), Math.max(0.75f, Math.min(f.h - 0.75f, y))); g.x = x; g.y = y; } } }
        if (holds()) { Pole p = f.captain(lines.get(0).who); if (p != null) camTo = p.y; }
        if (camTo >= 0) { float d = camTo - cam; cam += d * Math.min(1, dt * 4); float was = cam; look(); if (Math.abs(d) < 0.1f || was != cam) camTo = -1; }
    }
    public void trick(int who) {
        Pole p = mine(who); if (p == null || !tricks || result != PLAY) return;
        if (f.trick(p)) { if (handTap && handWho == who) unshow(); }
    }
    public boolean press(String b) { if (b.startsWith("trick")) { trick(Integer.parseInt(b.substring(5))); return true; } if (b.startsWith("see")) { Pole p = f.find(Integer.parseInt(b.substring(3))); if (p != null) see(p.y); return true; } if (b.equals("fast")) { fast = fast == 1 ? 2 : 1; return true; } return false; }

    // ---- Time -------------------------------------------------------------------------------------------------------------------------------------------

    private float lag;
    public void frame(float dt) { advance(dt); follow(dt); draw(paused ? 0 : dt); }
    /** Everything but the drawing. */
    public void advance(float dt) {
        now += dt; if (paused) return;
        if (!lines.isEmpty()) { Line l = lines.get(0); if (l.left == l.all) snd.play(Sfx.TALK, 0.5f, l.who < VOICE.length ? VOICE[l.who] : 0.85f, 0); l.left -= dt; if (l.left <= 0) lines.remove(0); }
        handT += dt; goalNew = Math.max(0, goalNew - dt * 0.7f);
        boolean drawing = false; for (Finger g : fingers) drawing |= g.moved;
        float speed = holds() ? 0 : drawing ? 0.6f : fast; if (result != PLAY) speed = Math.max(0.15f, 1 - ended); if (result != PLAY) ended += dt;
        lag += Math.min(dt, 0.1f) * speed;
        while (lag >= Field.DT) {
            lag -= Field.DT; f.step(); clock += Field.DT; since += Field.DT;
            for (int i = 0; i < f.news.size(); i++) { float[] e = f.news.get(i); if (v != null) heard(e); if (result == PLAY && e[0] == Field.BROKEN && (int) e[3] == Who.NAIL && !(level instanceof Lessons.Lesson)) lose("Nail is broken.", "Rusty friends break when they are worn down. Close a ring round them."); if (result == PLAY) level.news(this, e); }
            f.news.clear();
            if (f.ticks % 15 == 0) { int foes = 0, near = 0; for (int i = 0; i < f.n; i++) if (f.side[i] == 1) { foes++; if (f.near(f.x[i], f.y[i], 0.6f, 0) > 0) near++; } snd.heat(Math.min(1, foes / 260f + near / 45f + (reds() > 0 ? 0.2f : 0))); }
            if (result == PLAY) { owed = false; level.tick(this); if (result == PLAY) left(); if (!goal.equals(shown)) { shown = goal; goalNew = 1; } dry(); if (result == PLAY && f.count(Pole.CAPTAIN, 0) == 0 && !(level instanceof Lessons.Lesson)) lose("Rust got everyone.", "Never let a captain run out of filings."); }
        }
    }
    private static final float[] VOICE = {1.0f, 1.12f, 0.72f, 1.35f, 0.9f, 1.5f, 1.2f, 0.6f};
    private float killWait, pickWait;
    private void heard(float[] e) {
        int w = (int) e[0]; float x = e[1], y = e[2], pan = x / 5 - 1; int m = (int) e[3];
        if (w == Field.KILL) { v.burst(x, y, 4, 1.6f, 0); if (now > killWait) { killWait = (float) now + 0.05f; snd.play(Sfx.KILL, 0.4f, 0.9f + 0.05f * (f.ticks % 7), pan); } }
        else if (w == Field.LOST) { v.burst(x, y, 4, 1.4f, 1); if (now > killWait) { killWait = (float) now + 0.05f; snd.play(Sfx.LOST, 0.35f, 0.9f + 0.05f * (f.ticks % 5), pan); } }
        else if (w == Field.SNAP) { v.burst(x, y, 14, 3, m == 0 ? 1 : 0); snd.play(Sfx.SNAP, 0.8f, 1, pan); }
        else if (w == Field.TAUT) { if (m == 0) { v.burst(x, y, 7, 2, 2); snd.play(Sfx.TAUT, 0.7f, 0.95f + 0.02f * (f.ticks % 6), pan); dev.tick(0.4f); } }
        else if (w == Field.CLOSED) snd.play(Sfx.CLOSE, m == 0 ? 0.9f : 0.6f, m == 0 ? 1 : 0.7f, pan);
        else if (w == Field.WON) { boolean us = m < 1000; v.burst(x, y, 40, 5, us ? 2 : 0); v.shake = us ? 0.6f : 1; snd.play(us ? Sfx.WON : Sfx.RUSTED, 1, 1, pan); dev.tick(1); }
        else if (w == Field.TACKED) { v.burst(x, y, 10, 2.5f, 2); v.shake = 0.7f; snd.play(Sfx.TACK, 0.9f, 1, pan); dev.tick(0.7f); }
        else if (w == Field.FELL) { v.burst(x, y, 12, 2.5f, m == 1 ? 0 : 1); snd.play(Sfx.FELL, 0.7f, 1, pan); }
        else if (w == Field.TOOK || w == Field.LOSTTIN) { v.burst(x, y, 16, 2.6f, w == Field.TOOK ? 2 : 0); snd.play(w == Field.TOOK ? Sfx.TIN : Sfx.WARN, 0.8f, 1, pan); }
        else if (w == Field.NESTGONE) { if (m == 0) { v.burst(x, y, 34, 4, 0); snd.play(Sfx.NEST, 0.9f, 1, pan); v.shake = 0.7f; } }
        else if (w == Field.CLEANED) { v.burst(x, y, 40, 4.5f, 2); v.flash(m); snd.play(Sfx.CLEANED, 1, 1, pan); }
        else if (w == Field.RUSTED) { v.burst(x, y, 40, 4, 0); snd.play(Sfx.RUSTED, 1, 1, pan); v.shake = 1; dev.tick(1); }
        else if (w == Field.BROKEN) { v.burst(x, y, 70, 6, 1); v.burst(x, y, 40, 4, 0); snd.play(Sfx.BROKEN, 1, 1, pan); v.shake = 1.4f; dev.tick(1); }
        else if (w == Field.WARN) { if (m < 100) { snd.play(Sfx.WARN, 0.9f, 1, pan); dev.tick(0.8f); } }
        else if (w == Field.NOTRICK) snd.play(Sfx.NO, 0.6f, 1, pan);
        else if (w == Field.PICK) { if (now > pickWait) { pickWait = (float) now + 0.045f; snd.play(Sfx.PICK, 0.35f, 0.9f + 0.04f * (f.ticks % 9), pan); } }
        else if (w == Field.TRICK) { int q = m % 100; if (q < 50) { snd.play(Sfx.KEY + q - 1, 0.9f, m >= 100 ? 0.8f : 1, pan); if (q == Who.BELL) for (int i = 0; i < 36; i++) { float a = i * 0.1745f; v.bit(x, y, 9 * (float) Math.cos(a), 9 * (float) Math.sin(a), 0.6f, 2, 1.3f); } if (q == Who.KEY || q == Who.LOCK) v.burst(x, y, 20, 3, 2); } else { v.burst(x, y, 24, 4, 1); v.shake = 0.6f; } }
        else if (w == Field.CAPLOST) { v.burst(x, y, 20, 3, 0); snd.play(Sfx.FELL, 0.8f, 0.8f, pan); }
        else if (w == Field.BOUNCE) { v.burst(x, y, 10, 3, 2); snd.play(Sfx.TAUT, 0.9f, 0.7f, pan); dev.tick(0.4f); }
        else if (w == Field.ROLLED) snd.play(Sfx.PICK, 1, 0.6f, pan);
        else if (w == Field.GREW) { v.burst(x, y, 26, 3.5f, 2); snd.play(Sfx.POUR, 0.9f, 1, pan); }
        else if (w == Field.HOPPED) { if (m == 1) { v.burst(x, y, 22, 4, 1); v.shake = 0.7f; } snd.play(m == 1 ? Sfx.FELL : Sfx.KEY + 4, m == 1 ? 0.9f : 0.5f, m == 1 ? 0.8f : 0.7f, pan); }
        else if (w == Field.CLEANED + 100) { v.burst(x, y, 40, 4.5f, 2); snd.play(Sfx.CLEANED, 1, 1, pan); }
        else if (w == Field.CAPHOME) { v.burst(x, y, 14, 3, 2); snd.play(Sfx.TIN, 0.8f, 1.3f, pan); }
    }

    // ---- Drawing -----------------------------------------------------------------------------------------------------------------------------------------

    public interface Extra { void under(Battle b, View v, Ui ui); }
    private void draw(float dt) {
        Draw d = v.d; float a = lag / Field.DT;
        v.light = 1; v.draw(f, Math.min(1, a), dt);
        ways(); bars(); marks();
        ui.begin(); v.frame(); if (level.h * v.s > room + 1) far(); if (paused || result != PLAY && ended > 1.5f) return; pours(); hud(); hand(); talk();
    }
    /** Over a tin or tack that could be strengthened: how many filings it takes. */
    private void pours() { if (!tricks || holds() || result != PLAY) return; for (Pole t : f.poles) { if (t.kind != Pole.TIN && t.kind != Pole.TACK || t.fixed || f.pourer(t) == null) continue; float x = v.sx(t.x) / ui.s, y = (v.sy(t.y) + (t.kind == Pole.TIN ? 0.95f : 0.6f) * v.s) / ui.s; if (y * ui.s > high + room - 14 * ui.s || y * ui.s < high + 14 * ui.s) continue; x = Math.max(19, Math.min(ui.w - 19, x)); if (talkAt != null && Math.abs(x - talkAt[0]) < talkAt[2] + 18 && Math.abs(y - talkAt[1]) < talkAt[3] + 12) continue; ui.sign(x, y, 15, 8.5f, 5, 1.6f, Ui.YELLOW, Ui.INK, 0, 1); ui.text("+" + (t.kind == Pole.TIN ? Field.TINCOST : Field.TACKCOST), x, y - 8, 12.5f, Ui.INK, 1); } }
    private float px(float x) { return v.sx(x); } private float py(float y) { return v.sy(y); }
    /** The way still to go, scratched in the colour of the captain's thread. */
    private void ways() {
        Draw d = v.d; d.splinters();
        for (Pole p : f.poles) { if (!p.captain() || p.side != 0 || !p.busy()) continue; float x = p.x, y = p.y, run = 0; int c = Draw.rgba(View.THREAD[p.who], 0.95f), k = Draw.rgba(0x1B1E28, 0.35f);
            for (int i = p.at; i < p.path; i++) { float dx = p.px[i] - x, dy = p.py[i] - y, l = (float) Math.sqrt(dx * dx + dy * dy); if (l < 1e-3f) continue; for (run += l; run > 0.30f; run -= 0.30f) { float t = 1 - (run - 0.30f) / l; float qx = x + dx * t, qy = y + dy * t; if (Field.dist(qx, qy, p.x, p.y) < 0.7f) continue; d.splinter(px(qx) + 2, py(qy) + 3, dx / l, dy / l, 0.085f * v.s, 0.045f * v.s, k, 0); d.splinter(px(qx), py(qy), dx / l, dy / l, 0.085f * v.s, 0.04f * v.s, c, Draw.four(0, 0.2f, 0.6f, 0)); } x = p.px[i]; y = p.py[i]; }
            for (int i = 0; i < 10; i++) { float q = i * 0.628f; d.splinter(px(x + 0.24f * (float) Math.cos(q)), py(y + 0.24f * (float) Math.sin(q)), -(float) Math.sin(q), (float) Math.cos(q), 0.075f * v.s, 0.035f * v.s, c, Draw.four(0, 0.2f, 0.6f, 0)); } }
        // Where a chain would form from the place under the finger.
        for (Finger g : fingers) { if (g.who < 0 || !g.moved) continue; Pole p = f.captain(g.who); if (p == null || !p.busy()) continue; float ex = p.px[p.path - 1], ey = p.py[p.path - 1];
            for (Pole q : f.poles) { if (q == p || q.side != 0 || q.kind > Pole.TIN) continue; float qx = q.busy() ? q.px[q.path - 1] : q.x, qy = q.busy() ? q.py[q.path - 1] : q.y, D = Field.dist(ex, ey, qx, qy); if (D < 0.95f || D > Field.reach(p, q)) continue; int n = Math.max(2, Math.round(D / 0.24f)); for (int i = 1; i < n; i++) { float t = i / (float) n; d.splinter(px(ex + (qx - ex) * t), py(ey + (qy - ey) * t), (qx - ex) / D, (qy - ey) / D, 0.07f * v.s, 0.032f * v.s, Draw.rgba(0xF7C52E, 0.95f), Draw.four(0, 0.6f, 0.5f, 0)); } } }
        d.flush();
    }
    private void bars() { if (f.bars.isEmpty()) return; Draw d = v.d; for (float[] b : f.bars) { float L = Field.dist(b[0], b[1], b[2], b[3]), ux = (b[2] - b[0]) / L, uy = (b[3] - b[1]) / L; int n = Math.round(L / 0.36f);
        for (int pass = 0; pass < 2; pass++) { if (pass == 0) d.shadows(); else d.splinters(); for (int i = 0; i <= n; i++) { float up = b[4] > 0 ? 1 : 0.18f, x = b[0] + ux * L * i / n, y = b[1] + uy * L * i / n; float len = 0.62f * up; if (pass == 0) d.splinter(px(x + 0.12f), py(y - len + 0.62f + 0.12f), 0, 1, len * v.s, 0.10f * v.s, Draw.rgba(0x120E18, 0.4f), 0); else d.splinter(px(x), py(y - len + 0.55f), 0, 1, len * v.s, 0.075f * v.s, Draw.rgba(0x3A3F4C, 1), Draw.four(0, 0.3f, 0, 0)); } }
        d.flush(); } }
    /** Places the level marks: rings of splinters on the ground. {x, y, r, done} */
    public final ArrayList<float[]> spots = new ArrayList<float[]>();
    private void marks() { if (spots.isEmpty()) return; Draw d = v.d; d.splinters(); for (float[] q : spots) { int n = 26; for (int i = 0; i < n; i++) { float a = i * 6.2832f / n + (float) now * 0.3f, lit = i / (float) n < q[3] ? 1 : 0; int c = Draw.rgba(lit > 0 ? 0xF7C52E : v.d == null ? 0 : level.plate.dark ? 0xF3EDDC : 0x1F3F87, 0.9f); d.splinter(px(q[0] + q[2] * (float) Math.cos(a)), py(q[1] + q[2] * (float) Math.sin(a)), -(float) Math.sin(a), (float) Math.cos(a), 0.10f * v.s, 0.05f * v.s, c, Draw.four(0, 0.2f + lit * 0.5f, 0.4f, 0)); } } d.flush(); }

    /** Who is out of sight: a small sign at the edge; pressing it goes there. */
    private void far() {
        float y0 = v.fy(high), y1 = v.fy(high + room);
        for (Pole p : f.poles) { boolean up = p.y < y0 - 0.3f, down = p.y > y1 + 0.3f; if (!up && !down) continue; boolean cap = p.captain() && p.side == 0, tin = p.kind == Pole.TIN && p.side == 0 && f.near(p.x, p.y, 1.1f, 1) > 2, red = p.captain() && p.side == 1; if (!cap && !tin && !red) continue; float x = Math.max(16, Math.min(ui.w - 16, v.sx(p.x) / ui.s)), y = up ? high / ui.s + 17 : (high + room) / ui.s - 17; boolean bad = p.cover > 0 || tin;
            ui.button("see" + p.id, x, y, 13, 13, bad && now % 0.5 < 0.25 ? 0xE9A06A : Ui.CREAM, cap ? View.THREAD[p.who] : Ui.RED, 1); ui.thing(tin ? 9 : p.who, x, y, 9, 0.2f, red ? 0.9f : p.cover, 1.35f, 1); }
    }

    private void hud() {
        float cy = ui.top + 28;
        ui.button("pause", 30 + ui.x0 * 0, cy, 18, 18, Ui.CREAM, Ui.COBALT, 1); ui.sign(25.5f, cy, 2.6f, 7.5f, 1, 0.1f, Ui.INK, Ui.INK, 0, 1); ui.sign(34.5f, cy, 2.6f, 7.5f, 1, 0.1f, Ui.INK, Ui.INK, 0, 1);
        if (goal.length() > 0) {
            float z = 17, wd = ui.wide(goal, z), extra = goalLeft >= 0 ? 38 : goalBar >= 0 ? 78 : 0, hw = (wd + extra + 62) / 2, cx = Math.max(56 + hw, ui.w / 2), pop = 1 + 0.12f * goalNew;
            ui.shadow(cx, cy, hw * pop, 17 * pop, 9, 1); ui.plate(cx, cy, hw * pop, 17 * pop, 7, 3, goalNew > 0 ? Ui.mix(Ui.CREAM, 0xFFE38A, goalNew) : Ui.CREAM, Ui.COBALT, 1);
            ui.text(goal, cx - hw + 31, cy - z * 0.62f, z, Ui.INK, 0);
            if (goalLeft >= 0) { if (goalIcon == 200) waves(cx + hw - 50, cy); else if (goalIcon >= 0) ui.thing(goalIcon % 100, cx + hw - 50, cy, 11, 0.3f, goalIcon == 12 || goalIcon >= 100 ? 0 : 0.95f, 1.3f, 1); ui.text("" + goalLeft, cx + hw - 32, cy - z * 0.62f, z, Ui.INK, 1); }
            if (goalBar >= 0) { ui.sign(cx + hw - 66, cy, 35, 5.5f, 5, 1.2f, 0xCFC8B4, Ui.INK, 0, 1); float w = Math.max(0, Math.min(1, goalBar)) * 32.5f; if (w > 1.5f) ui.sign(cx + hw - 66 - 32.5f + w, cy, w, 3.6f, 3, 0.1f, goalIcon == 1 ? Ui.RED : 0xF0B428, Ui.RED, 0, 1); }
        }
        ui.button("fast", ui.w - 30, cy, 18, 18, fast > 1 ? Ui.YELLOW : Ui.CREAM, Ui.COBALT, 1); ui.text(fast > 1 ? "×2" : "×1", ui.w - 30, cy - 9.5f, 15, Ui.INK, 1);
        // The captains, with what a tap on them does.
        int n = 0; for (int w = 0; w < Who.COUNT; w++) if (f.captain(w) != null && f.captain(w).side == 0) n++; if (n == 0) return;
        float bw = Math.min(84, (ui.w - 16) / n), tall = tricks ? 38 : 24, by = ui.h - ui.bottom - 46; int i = 0;
        for (int w = 0; w < Who.COUNT; w++) { Pole p = f.captain(w); if (p == null || p.side != 0) continue;
            float cx = ui.w / 2 + (i++ - (n - 1) / 2f) * bw, hw = bw / 2 - 5; boolean can = tricks && f.canTrick(p); boolean bare = p.count == 0 && p.cover > 0;
            float in = ui.button(tricks ? "trick" + w : null, cx, by, hw, tall, bare ? Ui.mix(Ui.CREAM, 0xE07A3A, 0.4f + 0.4f * (float) Math.sin(now * 12)) : can ? Ui.CREAM : 0xD6D1C2, View.THREAD[w], 1);
            ui.thing(w, cx - hw * 0.45f, by - (tricks ? 9 : 0) + in, Math.min(19, hw * 0.62f), w == Who.SCISSORS ? 0.4f : 0.2f, p.cover, 1.35f, 1);
            int have = p.count + p.lent / 2; ui.text("" + have, cx + hw * 0.42f, by - (tricks ? 22 : 12) + in, 19, have < 6 ? Ui.RED : Ui.INK, 1);
            if (tricks) { float z = 11.5f; while (ui.wide(Who.TRICK[w], z) > hw * 2 - 9) z -= 0.4f; ui.text(Who.TRICK[w], cx, by + 15 + in, z, can ? Ui.COBALT : 0x8C887C, 1); } }
    }

    /** Waves still to come: three rows of rust, one behind the other. */
    private void waves(float x, float y) { Draw d = v.d; d.splinters(); for (int j = 0; j < 3; j++) for (int i = 0; i < 5; i++) { float a = -0.9f + i * 0.45f, r = (7 + j * 5) * ui.s; d.splinter(x * ui.s + r * (float) Math.sin(a), (y + 9) * ui.s - r * (float) Math.cos(a), (float) Math.cos(a), (float) Math.sin(a), (1.9f + j) * ui.s, 1.1f * ui.s, Draw.rgba(j == 0 ? 0x8A3410 : 0xC8601E, 1), Draw.four(0, 0.2f, 0.6f, 0)); } d.flush(); }
    private void hand() {
        if (handWho < 0 && handPole == null || holds() || result != PLAY) return; Pole p = handPole != null ? handPole : mine(handWho); if (p == null || handT < 0) return;
        for (Finger g : fingers) if (handPole == null && g.who == handWho) return; boolean handTap = this.handTap || handPole != null; int color = handPole != null ? 0xF0B428 : View.THREAD[handWho];
        float t = handT % 2.6f, k = handTap ? 0 : Math.max(0, Math.min(1, (t - 0.4f) / 1.3f)); k = k * k * (3 - 2 * k); float x = v.sx(p.x + (handX - p.x) * k) / ui.s, y = v.sy(p.y + (handY - p.y) * k) / ui.s, al = Math.min(1, Math.min(t * 5, (2.6f - t) * 3)), dn = handTap ? (t % 0.9f < 0.25f ? 1 : 0) : t > 0.25f && t < 2.0f ? 1 : 0;
        if (!handTap) { v.d.splinters(); float D = Field.dist(p.x, p.y, handX, handY); int n = (int) (D / 0.4f); for (int i = 1; i <= n; i++) { float q = i / (float) n; if (q > k && i < n) continue; v.d.splinter(px(p.x + (handX - p.x) * q), py(p.y + (handY - p.y) * q), (handX - p.x) / D, (handY - p.y) / D, 0.1f * v.s, 0.05f * v.s, Draw.rgba(color, 0.8f * al), Draw.four(0, 0.4f, 0.4f, 0)); } v.d.flush(); }
        // A fingertip: a soft round print.
        ui.d.sign(x * ui.s, (y + 2) * ui.s, (17 - 3 * dn) * ui.s, (17 - 3 * dn) * ui.s, 17 * ui.s, 2.5f * ui.s, 0xFFFFFF, color, 0, 0.62f * al);
    }

    private float[] talkAt;
    private void talk() {
        talkAt = null; if (lines.isEmpty()) return; Line l = lines.get(0); Pole p = f.captain(l.who); if (l.who == Lessons.PENNY) for (Pole q : f.poles) if (q.kind == Pole.COIN && q.fixed) p = q; if (p == null && l.x == 0) { l.x = 5; l.y = f.h * 0.5f; }
        if (p != null) { l.x = p.x; l.y = p.y; }
        float age = l.all - l.left, in = Math.min(1, age * 6), z = l.hold ? 19 : 17, most = 230; ArrayList<String> q = ui.broken(l.t, most, z); float wd = 0; for (String t : q) wd = Math.max(wd, ui.wide(t, z));
        float hw = wd / 2 + 30, hh = q.size() * z * 0.62f + 10, x = v.sx(l.x) / ui.s, y = v.sy(l.y) / ui.s, cx = Math.max(hw + 6, Math.min(ui.w - hw - 6, x)), cy = y - 0.95f * v.s / ui.s - hh - 16; boolean below = cy - hh < high / ui.s + 2; if (below) cy = y + 1.0f * v.s / ui.s + hh + 16; cy = Math.max(high / ui.s + hh + 4, Math.min((high + room) / ui.s - hh - 4, cy));
        // Never over the place the finger points at.
        if (handWho >= 0 && !handTap) { float tx = v.sx(handX) / ui.s, ty = v.sy(handY) / ui.s; if (Math.abs(tx - cx) < hw + 14 && Math.abs(ty - cy) < hh + 26) { cy = ty + (ty > (high + room / 2) / ui.s ? -1 : 1) * (hh + 44); below = cy > y; } }
        if (l.hold) ui.d.shade(0, 0, ui.w * ui.s, ui.h * ui.s, 0x14121C, 0.22f * in);
        talkAt = new float[]{cx, cy, hw, hh}; hh *= 0.7f + 0.3f * in; ui.shadow(cx, cy, hw, hh, 10, in);
        // The stem of the sign, down to who speaks.
        float bx = Math.max(cx - hw + 16, Math.min(cx + hw - 16, x)), ey = below ? cy - hh : cy + hh; v.d.splinters(); float ty = y + (below ? 0.7f : -0.7f) * v.s / ui.s, L = (float) Math.sqrt((x - bx) * (x - bx) + (ty - ey) * (ty - ey)) + 0.1f; v.d.splinter((bx + x) / 2 * ui.s, (ey + ty) / 2 * ui.s, (x - bx) / L, (ty - ey) / L, (L / 2 + 3) * ui.s, 4.5f * ui.s, Draw.rgba(thread(l.who), in), Draw.four(0, 0.2f, 0.5f, 0)); v.d.flush();
        ui.sign(cx, cy, hw, hh, 10, 3, Ui.CREAM, thread(l.who), 0, in);
        ui.thing(l.who, cx - hw + 15, cy, 12, 0.2f, p != null && p.side == 1 ? 0.9f : 0, 1.35f, in);
        for (int i = 0; i < q.size(); i++) ui.text(q.get(i), cx + 10, cy - q.size() * z * 0.62f + i * z * 1.24f - z * 0.02f, z, Ui.INK, 1, in);
        if (l.hold && age > 0.6f && now % 1 < 0.7) ui.sign(cx + hw - 9, cy + hh - 1, 3.5f, 3.5f, 3.5f, 0.1f, thread(l.who), 0, 0, 1);
    }
}
