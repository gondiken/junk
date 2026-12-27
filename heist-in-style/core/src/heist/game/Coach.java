package heist.game;

import heist.gfx.*;
import heist.sim.*;

/** Points at the next thing in the first jobs, names each trick the first time, and gives ideas when asked: always a few words with an arrow. */
final class Coach {
    /** The steps of the taught jobs: who, where to (t thing, n room, x way out, w wait, f face), words. */
    private static final String[][] LESSON = {
        {"0 t0 drag me to the teddy", "0 x back to the van"},
        {"0 w24 hold me still: he walks off", "0 t0 now, behind his back", "0 x and out again"},
        {"0 t1 let go here: I hide", "0 w34 hold: he walks past", "0 t0 now! He looks away", "0 x wait for a gap, then out"},
        {"1 d6 Mia can use the duct"},
        {"1 t0 one for Mia", "0 t1 one for me. We go together"},
        {"0 s drag the time: see who comes"},
    };
    private String[] steps; private final Job j; private final int tricks; private float t; private boolean on; private Solver solver; private Thread think; private float ideaT;

    Coach(Job j, int job, boolean on, int tricks) { this.j = j; this.on = on; steps = on && job >= 0 && job < LESSON.length ? LESSON[job] : new String[0]; this.tricks = on && !(job >= 0 && job < 4) ? tricks : 0; }
    private int who(String s) { int c = s.charAt(0) - '0'; for (int k = 0; k < j.crew.length; k++) if (j.crew[k] == c) return k; return 0; }
    private static boolean used(Plan p, int w) { for (int i = 0; i < p.n; i++) if (p.op[i] == Plan.USE && p.arg[i] == w) return true; return false; }

    void draw(Play p, Ui ui, Xray r, Pen pen, State s, float clock) {
        t += .016f; float u = ui.u; if (on && p.spoilt >= 2 && p.mode == Play.PLAN && !p.drawing() && !p.speaking() && !asking && ideaT <= 0 && p.undos() > 0) { label(ui, pen, "wait longer, or undo a little", ui.w / 2, p.headY(ui) + 62 * u); return; } if (p.mode != Play.PLAN) { ideaT = 0; shown = null; } if (asking) { if (steps2 != null && p.mode == Play.PLAN) idea(p); else { label(ui, pen, "let me think" + "...".substring(0, 1 + (int) (clock * 3) % 3), ui.w / 2, p.panelY(ui) - 60 * u); return; } } if (ideaT > 0 && shown != null) { ideaT -= .016f; if (p.drawing()) { if (ideaT < 8) ideaT = 0; } else { hint(p, ui, r, pen, clock); return; } } if (!on || p.mode != Play.PLAN || p.drawing() || p.speaking()) return;
        if (p.pulled && steps.length > 0 && steps[0].charAt(2) == 's') { steps = new String[0]; t = 0; }
        if (steps.length > 0 && steps[0].charAt(2) == 's') { float h = (clock * .4f) % 1.3f, y = p.panelY(ui) + p.stripH(ui) * .5f; label(ui, pen, steps[0].substring(4), ui.w / 2, p.panelY(ui) - 60 * u); finger(pen, ui.w * (.1f + .6f * V.step(0, 1, h)), y, h < 1 ? 1 : Math.max(0, 1 - (h - 1) * 4), u); return; }
        if (steps.length > 0) {
            if (p.night.won()) { boolean all = p.night.at(p.night.end() + 1).stolen() == j.loots.size(); label(ui, pen, all ? "press GO!" : "press GO! or get the gold too", ui.w - 190 * u, p.panelY(ui) - 60 * u); return; }
            int skip = 0; for (int i = 0; i < steps.length; i++) { String[] q = steps[i].split(" ", 3); if (q[1].charAt(0) == 't' && used(p.night.plan[who(steps[i])], Integer.parseInt(q[1].substring(1))) && who(steps[i]) == who(steps[0])) skip = i + 1; }
            for (int si = skip; si < steps.length; si++) { String st = steps[si];
                String[] q = st.split(" ", 3); int k = who(st); Plan l = p.night.plan[k]; State e = p.night.at(p.night.end(k)); char c = q[1].charAt(0); int n = q[1].length() > 1 ? Integer.parseInt(q[1].substring(1)) : 0; boolean done; float tx, ty; Actor a = p.sc.cast.thief[k]; int at = e.thief(k, State.AT);
                if (c == 't') { done = used(l, n); int g = j.things.get(n).node; tx = p.sc.X(g); ty = p.sc.Y(g) + .8f; } else if (c == 'x') { done = p.night.won() || at < j.cells && j.exit[at] && e.stolen() > 0; int g = 0; for (int i = 0; i < j.cells; i++) if (j.exit[i]) g = i; tx = p.sc.X(g); ty = p.sc.Y(g) + .8f; } else if (c == 'd') { done = false; for (int i = 0; i < l.n; i++) done |= l.op[i] == Plan.GO && l.arg[i] == n + j.cells || used(l, 0); tx = p.sc.X(n); ty = p.sc.Y(n) + 1.95f; } else { done = false; int ws = 0; for (int i = 0; i < l.n; i++) if (l.op[i] == Plan.WAIT) ws += l.arg[i]; done = ws >= n; tx = a.x; ty = a.y + .8f; }
                if (done) continue; float x0 = r.sx(a.x, a.y, 0), y0 = r.sy(a.x, a.y + .8f * a.size, 0), x1 = r.sx(tx, ty, 0), y1 = r.sy(tx, ty, 0); if (k != p.who && c != 'w') { }
                if (c == 'w') { float h = clock % 1.6f; finger(pen, x0, y0, 1, u); pen.ink(Pen.RED, 1 - h / 1.6f).ring(x0, y0, (40 + h * 60) * u, (40 + h * 60) * u, 6 * u, 1, 2); sign(p, ui, r, pen, q[2], x0, y0); }
                else { float h = (clock * .55f) % 1.35f, m = V.step(0, 1, h), a1 = h < 1 ? 1 : Math.max(0, 1 - (h - 1) * 4); int from = at; float[] w = way(p, k, from, c == 't' ? j.things.get(n).node : c == 'd' ? n + j.cells : exit(), r, e); float fx, fy; if (w != null) { pen.ink(Pen.RED, .5f); dash(pen, w, u); float[] o = along(w, m); fx = o[0]; fy = o[1]; } else { fx = x0 + (x1 - x0) * m; fy = y0 + (y1 - y0) * m; } finger(pen, fx, fy, a1, u); sign(p, ui, r, pen, q[2], x1, y1); }
                return;
            }
            if (p.night.won() && !p.speaking()) { boolean all = p.night.at(p.night.end() + 1).stolen() == j.loots.size(); label(ui, pen, all ? "press GO!" : "press GO! or get the gold too", ui.w - 190 * u, p.panelY(ui) - 60 * u); } return;
        }
        // tricks met for the first time, one after the other, until the first line is drawn
        int[] all = {Maker.NANA, Maker.HIP, Maker.DETECT, Maker.LOCKS, Maker.BELLY, Maker.HEAVY, Maker.TEA, Maker.TIMID, Maker.DEAF, Maker.TROLLEY, Maker.PHONE, Maker.LIFT, Maker.DOGS, Maker.DARK, Maker.CLOCK, Maker.CAMS, Maker.SWITCH, Maker.PLATE, Maker.LASER, Maker.DUCT, Maker.HIDE, Maker.SLEEP}; int n = 0; for (int q : all) if ((tricks & q) != 0) n++; int way = -1; for (int i = 0; i < j.cells; i++) if (j.exit[i]) { boolean from = false; for (int q : j.start) from |= q == i; if (!from) way = i; } if (way >= 0 && t < 4 && p.undos() < 1) { bubble(p, ui, r, pen, "one can get out here too", p.sc.X(way), p.sc.Y(way) + .85f, clock); return; } if (n == 0 || p.undos() > 1 || t > n * 3.4f * 3 || p.speaking()) return; int i = (int) (t / 3.4f) % n; for (int q : all) if ((tricks & q) != 0 && i-- == 0) { if (q == Maker.BELLY || q == Maker.SLEEP || q == Maker.LOCKS && j.keys.size() > 0) { boolean left = false; for (int y = 0; y < j.keys.size(); y++) left |= p.night.at(p.night.end()).key(y) < 0; if (!left) return; } float[] o = spot(p, q); if (o != null) bubble(p, ui, r, pen, special(q), o[0], o[1], clock); return; }
    }
    private int exit() { for (int i = 0; i < j.cells; i++) if (j.exit[i]) return i; return 0; }
    private float[] way(Play p, int k, int from, int to, Xray r, State e) { int[] w = Path.find(j, e, k, from, to, new int[1]); if (w == null || w.length == 0) return null; float[] o = new float[w.length * 2 + 2]; for (int i = 0; i <= w.length; i++) { int n = i == 0 ? from : w[i - 1], f = n % j.cells; float x = p.sc.X(f), y = p.sc.Y(f) + (n >= j.cells ? 1.95f : .8f); o[i * 2] = r.sx(x, y, 0); o[i * 2 + 1] = r.sy(x, y, 0); } return o; }
    private static float[] along(float[] w, float t) { float len = 0; for (int i = 2; i < w.length; i += 2) len += V.hyp(w[i] - w[i - 2], w[i + 1] - w[i - 1]); float d = len * t; for (int i = 2; i < w.length; i += 2) { float l = V.hyp(w[i] - w[i - 2], w[i + 1] - w[i - 1]); if (d <= l) { float q = l > 0 ? d / l : 0; return new float[]{w[i - 2] + (w[i] - w[i - 2]) * q, w[i - 1] + (w[i + 1] - w[i - 1]) * q}; } d -= l; } return new float[]{w[w.length - 2], w[w.length - 1]}; }
    private static void dash(Pen pen, float[] w, float u) { float len = 0; for (int i = 2; i < w.length; i += 2) len += V.hyp(w[i] - w[i - 2], w[i + 1] - w[i - 1]); for (float d = 0; d < len; d += 30 * u) { float[] o = along(w, d / len); pen.dot(o[0], o[1], 6 * u); } }
    /** A pointing hand in outline, its fingertip at x, y. */
    static void finger(Pen p, float x, float y, float a, float u) {
        float s = .86f * u; float[] h = {0, 0, 14, 4, 18, 18, 18, 56, 40, 52, 62, 58, 80, 66, 84, 84, 78, 130, 66, 160, 14, 160, -14, 122, -34, 92, -28, 80, -14, 84, -14, 18, -10, 4, 0, 0}; float[] q = new float[h.length]; for (int i = 0; i < h.length; i += 2) { q[i] = x + h[i] * s; q[i + 1] = y + h[i + 1] * s; } p.ink(0xFFFFFF, a * .95f); p.quad(q[0], q[1], q[4], q[5], q[6], q[7], q[30], q[31]).quad(q[30], q[31], q[6], q[7], q[18], q[19], q[20], q[21]).quad(q[6], q[7], q[14], q[15], q[16], q[17], q[18], q[19]).quad(q[24], q[25], q[28], q[29], q[30], q[31], q[20], q[21]); p.ink(Pen.INK, a).line(q, q.length / 2, 7 * u, 0, 1);
    }
    static void label(Ui ui, Pen p, String s, float x, float y) { float u = ui.u, z = 58 * u, l = p.wide(s, z) / 2 + 26 * u; x = V.clamp(x, l + 8 * u, ui.w - l - 8 * u); p.ink(0xFFFFFF, .95f).box(x - l, y - 44 * u, l * 2, 90 * u); p.ink(Pen.RED, 1).line(5 * u, 1.5f, x - l, y - 44 * u, x + l, y - 45 * u, x + l, y + 45 * u, x - l, y + 46 * u, x - l, y - 48 * u).text(s, x, y, z, .5f); }
    /** Words stand above or below the building, whichever has more room, so that they never hide what they speak of; a thin line leads there. */
    private void sign(Play p, Ui ui, Xray r, Pen pen, String s, float x, float y) {
        float u = ui.u, roof = r.sy(p.sc.width() / 2, p.sc.height(), 0) - p.headY(ui), low = p.panelY(ui) - r.sy(p.sc.width() / 2, 0, 0); boolean top = roof >= low * .8f && y > p.headY(ui) + 190 * u; float ly = top ? p.headY(ui) + 62 * u : p.panelY(ui) - 58 * u, a = V.clamp(x, 90 * u, ui.w - 90 * u), b = ly + (top ? 48 : -48) * u, e = y + (top ? -1 : 1) * r.zoom * .62f; if ((e - b) * (top ? 1 : -1) > 20 * u) pen.ink(Pen.RED, .55f).line(4 * u, 1.5f, a, b, x, e); label(ui, pen, s, x, ly);
    }
    private void bubble(Play q, Ui ui, Xray r, Pen p, String s, float wx, float wy, float clock) { float u = ui.u, x = r.sx(wx, wy, 0), y = r.sy(wx, wy, 0), k = 1 + .06f * V.sin(clock * 6); p.ink(Pen.RED, .95f).ring(x, y, r.zoom * .52f * k, r.zoom * .62f * k, 8 * u, 1, 5); sign(q, ui, r, p, s, x, y); }

    private boolean has(int c) { for (int k : j.crew) if (k == c) return true; return false; }
    private String special(int q) { boolean arch = false; for (int e = 0; e < j.cells; e++) arch |= j.x(e) < j.w - 1 && j.edge[e] == Job.DETECTOR; return q == Maker.NANA && arch ? "go through the arch beside Nana" : q == Maker.LOCKS && !has(Job.ME) ? "locked: who has the key?" : q == Maker.BELLY && has(Job.MIA) ? "from above, Mia's magnet lifts the key" : word(q); }
    private static String word(int q) {
        switch (q) { case Maker.NANA: return "guards love to chat to Nana"; case Maker.HIP: return "metal hip: when he beeps, nobody cares"; case Maker.DETECT: return "beeps at metal. We carry metal"; case Maker.LOCKS: return "a lock: I can pick it, a key is faster"; case Maker.BELLY: return "Mia has a magnet"; case Maker.HEAVY: return "Leo carries this"; case Maker.TEA: return "tea first, then the loo"; case Maker.TIMID: return "one beep and he runs"; case Maker.DEAF: return "hears only his music"; case Maker.TROLLEY: return "hop in while he waits"; case Maker.PHONE: return "one phone rings the other"; case Maker.LIFT: return "nobody sees into the lift"; case Maker.DOGS: return "smells you, loves sausage"; case Maker.DARK: return "dark: guards see one step"; case Maker.CLOCK: return "turn it: the shift changes"; case Maker.CAMS: return "a camera. Where's its wire?"; case Maker.SWITCH: return "follow the wire"; case Maker.PLATE: return "stand here, the shutter opens"; case Maker.LASER: return "go when it blinks"; case Maker.DUCT: return "only Mia fits in"; case Maker.HIDE: return "let go here to hide"; default: return "sound asleep"; }
    }
    private float[] spot(Play p, int q) {
        Scene s = p.sc; for (int g = 0; g < j.guards.size(); g++) { Job.Guard o = j.guards.get(g); boolean is = q == Maker.HIP && o.hip || q == Maker.TIMID && o.timid || q == Maker.DEAF && o.deaf || q == Maker.SLEEP && o.sleeper || q == Maker.TROLLEY && o.kind == Job.PORTER || q == Maker.DOGS && o.kind == Job.DOG || q == Maker.BELLY && o.key >= 0 && j.keys.get(o.key).belly; if (is) return new float[]{o.kind == Job.DOG ? s.cast.dogX[g] : s.cast.guard[g].x, (o.kind == Job.DOG ? s.cast.dogY[g] : s.cast.guard[g].y) + .85f}; }
        int kind = q == Maker.TEA ? Job.KETTLE : q == Maker.PHONE ? Job.PHONE : q == Maker.CLOCK ? Job.CLOCK : q == Maker.SWITCH ? Job.SWITCH : q == Maker.PLATE ? Job.PLATE : q == Maker.DARK ? Job.LIGHT : q == Maker.HIDE ? Job.WARDROBE : -1; for (Job.Thing t : j.things) if (t.kind == kind || q == Maker.HIDE && t.kind == Job.VASE) return new float[]{s.X(t.node), s.Y(t.node) + .85f};
        for (int e = 0; e < j.cells; e++) { if (j.x(e) < j.w - 1) { int k = j.edge[e]; if (q == Maker.DETECT && k == Job.DETECTOR || q == Maker.LASER && k >= Job.LASER || q == Maker.LOCKS && k >= Job.LOCK && k < Job.SHUTTER) return new float[]{s.X(e) + .52f, s.Y(e) + 1.05f}; } if (q == Maker.DUCT && j.grille[e]) return new float[]{s.X(e), s.Y(e) + 1.95f}; if (q == Maker.LIFT && j.up[e] == Job.LIFT && j.fl(e) == j.liftAt) return new float[]{s.X(e), s.Y(e) + 1.1f}; }
        if (q == Maker.CAMS && j.cameras.size() > 0) { int n = j.cameras.get(0).node; return new float[]{s.X(n), s.Y(n) + 2}; } if (q == Maker.HEAVY) for (Job.Loot l : j.loots) if (l.heavy && p.night.at(p.night.end()).loot(l.id) < 0) return new float[]{s.X(l.node), s.Y(l.node) + .6f}; if (q == Maker.NANA) for (int k = 0; k < j.crew.length; k++) if (j.crew[k] == Job.NANA) return new float[]{s.cast.thief[k].x, s.cast.thief[k].y + .8f}; return null;
    }

    // ---- ideas ------------------------------------------------------------------------------------------------------------------------
    /** One thing somebody does in a plan that works: who, where from and what, and how far everybody is by then. */
    private static final class Step { int k, cell, arg, from, to; int[] all; String words; }
    private Plan[] best; private volatile Step[] steps2; private Step shown; private boolean asking;

    /** Shows the next thing to do of a plan that works, with the way and the waiting; pressed again, draws it. Thinks in the background the first time. */
    void idea(final Play p) {
        if (steps2 == null) { asking = true; if (think == null) { think = new Thread("ideas") { public void run() { Solver s = new Solver(j, 11); for (int i = 0; i < 30 && s.best == null; i++) s.solve(20, false); if (s.best == null) return; best = s.best; steps2 = list(s.best); } }; think.setDaemon(true); think.start(); } return; }
        asking = false; if (shown != null && ideaT > 0) { p.adopt(best, shown.all, shown.k, shown.cell, shown == steps2[steps2.length - 1]); ideaT = 0; shown = null; return; }
        shown = null; for (Step s : steps2) if (s.arg >= 0 ? !used(p.night.plan[s.k], s.arg) : !p.night.won()) { shown = s; break; } if (shown == null) { p.say(p.night.won() ? "it works! press GO" : "let's look at it", -1, -1, Pen.INK, 2); return; } ideaT = 9; p.who = shown.k;
    }
    boolean asking() { return asking; }
    /** Whether the idea button is thinking or showing something. */
    boolean busy() { return asking || shown != null && ideaT > 0; }
    private void hint(Play p, Ui ui, Xray r, Pen pen, float clock) {
        if (p.speaking()) return;
        Step s = shown; Plan q = best[s.k]; float u = ui.u; float[] w = new float[(s.to - s.from) * 2 + 4]; int n = 0, at = s.from == 0 ? j.start[s.k] : -1; for (int i = 0; i < s.from; i++) if (q.op[i] == Plan.GO) at = q.arg[i]; if (at < 0) at = j.start[s.k]; w[n++] = X(p, r, at); w[n++] = Y(p, r, at); float lx = 0, ly = 0; int waits = 0, wc = at; float[] ws = new float[60]; int wn = 0;
        for (int i = s.from; i < s.to; i++) { if (q.op[i] == Plan.GO) { if (waits >= 4 && wn < 57) { ws[wn++] = X(p, r, at); ws[wn++] = Y(p, r, at); ws[wn++] = waits / 4f; } waits = 0; at = q.arg[i]; w[n++] = X(p, r, at); w[n++] = Y(p, r, at); } else if (q.op[i] == Plan.WAIT) waits += q.arg[i]; } if (waits >= 4 && s.arg >= 0 && wn < 57) { ws[wn++] = X(p, r, at); ws[wn++] = Y(p, r, at); ws[wn++] = waits / 4f; }
        w = java.util.Arrays.copyOf(w, n); pen.ink(Ui.INKS[j.crew[s.k]], .85f); if (n >= 4) { dash(pen, w, u); float[] o = along(w, clock * .35f % 1); pen.dot(o[0], o[1], 15 * u); }
        for (int i = 0; i < wn; i += 3) { String t = "wait " + Math.max(1, Math.round(ws[i + 2])) + " s"; float z = 38 * u, l = pen.wide(t, z) / 2 + 10 * u, y = ws[i + 1] + r.zoom * .34f, x = V.clamp(ws[i], l + 6 * u, ui.w - l - 6 * u); pen.ink(0xFFFFFF, .92f).box(x - l, y - 24 * u, l * 2, 48 * u); pen.ink(Pen.RED, 1).text(t, x, y, z, .5f); }
        float x = X(p, r, s.cell), y = Y(p, r, s.cell), k = 1 + .06f * V.sin(clock * 6); pen.ink(Pen.RED, .95f).ring(x, y, r.zoom * .5f * k, r.zoom * .6f * k, 8 * u, 1, 5); sign(p, ui, r, pen, s.words, x, y);
        String t = "'idea' again: drawn for you"; float z = 40 * u, l = pen.wide(t, z) / 2 + 14 * u, bx = ui.w - l - 12 * u, by = p.panelY(ui) - 34 * u; pen.ink(Ui.FILM, .9f).box(bx - l, by - 26 * u, l * 2, 52 * u); pen.ink(0xF6C22A, 1).text(t, bx, by, z, .5f);
    }
    private float X(Play p, Xray r, int n) { int f = n % j.cells; float y = p.sc.Y(f) + (n >= j.cells ? 1.95f : .85f); return r.sx(p.sc.X(f), y, 0); }
    private float Y(Play p, Xray r, int n) { int f = n % j.cells; float y = p.sc.Y(f) + (n >= j.cells ? 1.95f : .85f); return r.sy(p.sc.X(f), y, 0); }
    /** What everybody does in a plan, in order of time. */
    private Step[] list(Plan[] b) {
        Night n = new Night(j); for (int k = 0; k < b.length; k++) n.plan[k].set(b[k]); n.changed(0); java.util.List<Step> o = new java.util.ArrayList<Step>(); int e = n.end(); int[] pc = new int[b.length], from = new int[b.length];
        for (int t = 1; t <= e; t++) { State s = n.at(t); for (int k = 0; k < b.length; k++) while (pc[k] < s.thief(k, State.PC) && pc[k] < b[k].n) { int i = pc[k]++; boolean wait = b[k].op[i] == Plan.WAIT && j.crew[k] == Job.NANA && b[k].arg[i] > 12 && !j.exit[s.thief(k, State.AT) % j.cells]; if (b[k].op[i] != Plan.USE) continue; o.add(step(k, s.thief(k, State.AT), b[k].arg[i], from[k], i + 1, pc)); from[k] = i + 1; } }
        for (int k = 0; k < b.length; k++) { boolean one = false; for (Step s : o) one |= s.k == k; int stay = -1, most = 0, at = j.start[k]; if (!one && b[k].n > 0) { for (int i = 0; i < b[k].n; i++) { if (b[k].op[i] == Plan.GO) at = b[k].arg[i]; else if (b[k].arg[i] >= most) { most = b[k].arg[i]; stay = at; } } if (stay < 0) stay = at; int[] all = new int[b.length]; for (int q = 0; q < all.length; q++) all[q] = b[q].n; Step s = step(k, stay, -1, 0, b[k].n, all); s.words = (j.crew[k] == Job.ME ? "I wait" : Cast.NAME[j.crew[k]] + " waits") + " here"; o.add(s); } }
        int last = 0; for (int k = 0; k < b.length; k++) if (from[k] < b[k].n) last = k; int[] all = new int[b.length]; for (int q = 0; q < all.length; q++) all[q] = b[q].n; int x = j.start[last]; for (int i = 0; i < b[last].n; i++) if (b[last].op[i] == Plan.GO) x = b[last].arg[i]; Step s = step(last, x, -1, from[last], b[last].n, all); s.words = "and everybody out"; o.add(s); return o.toArray(new Step[0]);
    }
    private Step step(int k, int cell, int arg, int from, int to, int[] all) { Step s = new Step(); s.k = k; s.cell = cell; s.arg = arg; s.from = from; s.to = to; s.all = all.clone(); int c = j.crew[k]; if (arg >= 0) s.words = (c == Job.ME ? "me" : Cast.NAME[c]) + ": " + Names.act(j, arg); if (arg >= 0) for (Job.Loot l : j.loots) if (l.thing == arg) s.words = (c == Job.ME ? "I" : Cast.NAME[c]) + ": get the " + Names.loot(l.look); return s; }
}
