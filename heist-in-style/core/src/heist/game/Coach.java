package heist.game;

import heist.gfx.*;
import heist.sim.*;

/** Points at the next thing in the first jobs, names each trick the first time, and gives ideas when asked: always a few words with an arrow. */
final class Coach {
    /** The steps of the taught jobs: who, where to (t thing, n room, x way out, w wait, f face), words. */
    private static final String[][] LESSON = {
        {"0 t0 drag me to the teddy", "0 x back to the van"},
        {"0 w hold me still: time runs", "0 t0 now, behind the guard", "0 x and out again"},
        {"0 t1 let go here: I hide", "0 w hold: he walks past"},
        {"1 d6 Mia can use the duct"},
        {"1 t0 one for Mia", "0 t2 one for me. We go together"},
    };
    private final String[] steps; private final Job j; private final int tricks; private float t; private boolean on; private Solver solver; private Thread think; private volatile String[] ideas; private int asked; private float ideaT; private String idea; private float ix, iy;

    Coach(Job j, int job, boolean on, int tricks) { this.j = j; this.on = on; steps = on && job >= 0 && job < LESSON.length ? LESSON[job] : new String[0]; this.tricks = on && !(job >= 0 && job < 4) ? tricks : 0; }
    private int who(String s) { int c = s.charAt(0) - '0'; for (int k = 0; k < j.crew.length; k++) if (j.crew[k] == c) return k; return 0; }
    private static boolean used(Plan p, int w) { for (int i = 0; i < p.n; i++) if (p.op[i] == Plan.USE && p.arg[i] == w) return true; return false; }

    void draw(Play p, Ui ui, Xray r, Pen pen, State s, float clock) {
        t += .016f; float u = ui.u; if (ideaT > 0) { ideaT -= .016f; bubble(ui, r, pen, idea, ix, iy, clock, Pen.RED); return; } if (!on || p.mode != Play.PLAN || p.drawing()) return;
        if (steps.length > 0) {
            for (String st : steps) {
                String[] q = st.split(" ", 3); int k = who(st); Plan l = p.night.plan[k]; State e = p.night.at(p.night.end(k)); char c = q[1].charAt(0); int n = q[1].length() > 1 ? Integer.parseInt(q[1].substring(1)) : 0; boolean done; float tx, ty; Actor a = p.sc.cast.thief[k]; int at = e.thief(k, State.AT);
                if (c == 't') { done = used(l, n); int g = j.things.get(n).node; tx = p.sc.X(g); ty = p.sc.Y(g) + .8f; } else if (c == 'x') { done = p.night.won() || at < j.cells && j.exit[at] && e.stolen() > 0; int g = 0; for (int i = 0; i < j.cells; i++) if (j.exit[i]) g = i; tx = p.sc.X(g); ty = p.sc.Y(g) + .8f; } else if (c == 'd') { done = false; for (int i = 0; i < l.n; i++) done |= l.op[i] == Plan.GO && l.arg[i] == n + j.cells || used(l, 0); tx = p.sc.X(n); ty = p.sc.Y(n) + 1.95f; } else { done = false; int ws = 0; for (int i = 0; i < l.n; i++) if (l.op[i] == Plan.WAIT) ws += l.arg[i]; done = ws >= 6; tx = a.x; ty = a.y + .8f; }
                if (done) continue; float x0 = r.sx(a.x, a.y, 0), y0 = r.sy(a.x, a.y + .8f * a.size, 0), x1 = r.sx(tx, ty, 0), y1 = r.sy(tx, ty, 0); if (k != p.who && c != 'w') { }
                if (c == 'w') { float h = clock % 1.6f; finger(pen, x0, y0, 1, u); pen.ink(Pen.RED, 1 - h / 1.6f).ring(x0, y0, (40 + h * 60) * u, (40 + h * 60) * u, 6 * u, 1, 2); label(ui, pen, q[2], x0, y0 + 150 * u); }
                else { float h = (clock * .55f) % 1.35f, m = V.step(0, 1, h), a1 = h < 1 ? 1 : Math.max(0, 1 - (h - 1) * 4); int from = at; float[] w = way(p, k, from, c == 't' ? j.things.get(n).node : c == 'd' ? n + j.cells : exit(), r, e); float fx, fy; if (w != null) { pen.ink(Pen.RED, .5f); dash(pen, w, u); float[] o = along(w, m); fx = o[0]; fy = o[1]; } else { fx = x0 + (x1 - x0) * m; fy = y0 + (y1 - y0) * m; } finger(pen, fx, fy, a1, u); label(ui, pen, q[2], x1, Math.max(p.headY(ui) + 60 * u, y1 - r.zoom * 1.0f)); }
                return;
            }
            if (p.night.won()) label(ui, pen, "press GO!", ui.w - 190 * u, p.panelY(ui) - 60 * u); return;
        }
        // tricks met for the first time, one after the other, until the first line is drawn
        int[] all = {Maker.NANA, Maker.HIP, Maker.DETECT, Maker.LOCKS, Maker.BELLY, Maker.HEAVY, Maker.TEA, Maker.TIMID, Maker.DEAF, Maker.TROLLEY, Maker.PHONE, Maker.LIFT, Maker.DOGS, Maker.DARK, Maker.CLOCK, Maker.CAMS, Maker.SWITCH, Maker.PLATE, Maker.LASER, Maker.DUCT, Maker.HIDE, Maker.SLEEP}; int n = 0; for (int q : all) if ((tricks & q) != 0) n++; if (n == 0 || p.undos() > 1 || t > n * 3.4f * 3) return; int i = (int) (t / 3.4f) % n; for (int q : all) if ((tricks & q) != 0 && i-- == 0) { float[] o = spot(p, q); if (o != null) bubble(ui, r, pen, word(q), o[0], o[1], clock, Pen.RED); return; }
    }
    private int exit() { for (int i = 0; i < j.cells; i++) if (j.exit[i]) return i; return 0; }
    private float[] way(Play p, int k, int from, int to, Xray r, State e) { int[] w = Path.find(j, e, k, from, to, new int[1]); if (w == null || w.length == 0) return null; float[] o = new float[w.length * 2 + 2]; for (int i = 0; i <= w.length; i++) { int n = i == 0 ? from : w[i - 1], f = n % j.cells; float x = p.sc.X(f), y = p.sc.Y(f) + (n >= j.cells ? 1.95f : .8f); o[i * 2] = r.sx(x, y, 0); o[i * 2 + 1] = r.sy(x, y, 0); } return o; }
    private static float[] along(float[] w, float t) { float len = 0; for (int i = 2; i < w.length; i += 2) len += V.hyp(w[i] - w[i - 2], w[i + 1] - w[i - 1]); float d = len * t; for (int i = 2; i < w.length; i += 2) { float l = V.hyp(w[i] - w[i - 2], w[i + 1] - w[i - 1]); if (d <= l) { float q = l > 0 ? d / l : 0; return new float[]{w[i - 2] + (w[i] - w[i - 2]) * q, w[i - 1] + (w[i + 1] - w[i - 1]) * q}; } d -= l; } return new float[]{w[w.length - 2], w[w.length - 1]}; }
    private static void dash(Pen pen, float[] w, float u) { float len = 0; for (int i = 2; i < w.length; i += 2) len += V.hyp(w[i] - w[i - 2], w[i + 1] - w[i - 1]); for (float d = 0; d < len; d += 30 * u) { float[] o = along(w, d / len); pen.dot(o[0], o[1], 6 * u); } }
    /** A pointing hand in outline, its fingertip at x, y. */
    static void finger(Pen p, float x, float y, float a, float u) {
        float s = 1.15f * u; float[] h = {0, 0, 14, 4, 18, 18, 18, 56, 40, 52, 62, 58, 80, 66, 84, 84, 78, 130, 66, 160, 14, 160, -14, 122, -34, 92, -28, 80, -14, 84, -14, 18, -10, 4, 0, 0}; float[] q = new float[h.length]; for (int i = 0; i < h.length; i += 2) { q[i] = x + h[i] * s; q[i + 1] = y + h[i + 1] * s; } p.ink(0xFFFFFF, a * .95f); p.quad(q[0], q[1], q[4], q[5], q[6], q[7], q[30], q[31]).quad(q[30], q[31], q[6], q[7], q[18], q[19], q[20], q[21]).quad(q[6], q[7], q[14], q[15], q[16], q[17], q[18], q[19]).quad(q[24], q[25], q[28], q[29], q[30], q[31], q[20], q[21]); p.ink(Pen.INK, a).line(q, q.length / 2, 7 * u, 0, 1);
    }
    static void label(Ui ui, Pen p, String s, float x, float y) { float u = ui.u, z = 58 * u, l = p.wide(s, z) / 2 + 26 * u; x = V.clamp(x, l + 8 * u, ui.w - l - 8 * u); p.ink(0xFFFFFF, .95f).box(x - l, y - 44 * u, l * 2, 90 * u); p.ink(Pen.RED, 1).line(5 * u, 1.5f, x - l, y - 44 * u, x + l, y - 45 * u, x + l, y + 45 * u, x - l, y + 46 * u, x - l, y - 48 * u).text(s, x, y, z, .5f); }
    private void bubble(Ui ui, Xray r, Pen p, String s, float wx, float wy, float clock, int ink) { float u = ui.u, x = r.sx(wx, wy, 0), y = r.sy(wx, wy, 0), k = 1 + .06f * V.sin(clock * 6); p.ink(ink, .95f).ring(x, y, r.zoom * .52f * k, r.zoom * .62f * k, 8 * u, 1, 5); float ly = y - r.zoom * 1.05f; if (ly < ui.top + 230 * u) ly = y + r.zoom * 1.05f; label(ui, p, s, x, ly); }

    private static String word(int q) {
        switch (q) { case Maker.NANA: return "guards love to chat to Nana"; case Maker.HIP: return "metal hip: his beeps are ignored"; case Maker.DETECT: return "beeps at metal. We carry metal"; case Maker.LOCKS: return "my picks open it, a key is faster"; case Maker.BELLY: return "Mia has a magnet"; case Maker.HEAVY: return "Leo carries this"; case Maker.TEA: return "tea first, then the loo"; case Maker.TIMID: return "one beep and he runs"; case Maker.DEAF: return "hears only his music"; case Maker.TROLLEY: return "hop in while he waits"; case Maker.PHONE: return "one phone rings the other"; case Maker.LIFT: return "nobody sees into the lift"; case Maker.DOGS: return "smells you, loves sausage"; case Maker.DARK: return "dark: guards see one step"; case Maker.CLOCK: return "turn it: the shift changes"; case Maker.CAMS: return "a camera. Where's its wire?"; case Maker.SWITCH: return "follow the wire"; case Maker.PLATE: return "stand here, the shutter opens"; case Maker.LASER: return "go when it blinks"; case Maker.DUCT: return "only Mia fits in"; case Maker.HIDE: return "let go here to hide"; default: return "sound asleep"; }
    }
    private float[] spot(Play p, int q) {
        Scene s = p.sc; for (int g = 0; g < j.guards.size(); g++) { Job.Guard o = j.guards.get(g); boolean is = q == Maker.HIP && o.hip || q == Maker.TIMID && o.timid || q == Maker.DEAF && o.deaf || q == Maker.SLEEP && o.sleeper || q == Maker.TROLLEY && o.kind == Job.PORTER || q == Maker.DOGS && o.kind == Job.DOG || q == Maker.BELLY && o.key >= 0 && j.keys.get(o.key).belly; if (is) return new float[]{o.kind == Job.DOG ? s.cast.dogX[g] : s.cast.guard[g].x, (o.kind == Job.DOG ? s.cast.dogY[g] : s.cast.guard[g].y) + .85f}; }
        int kind = q == Maker.TEA ? Job.KETTLE : q == Maker.PHONE ? Job.PHONE : q == Maker.CLOCK ? Job.CLOCK : q == Maker.SWITCH ? Job.SWITCH : q == Maker.PLATE ? Job.PLATE : q == Maker.DARK ? Job.LIGHT : q == Maker.HIDE ? Job.WARDROBE : -1; for (Job.Thing t : j.things) if (t.kind == kind || q == Maker.HIDE && t.kind == Job.VASE) return new float[]{s.X(t.node), s.Y(t.node) + .85f};
        for (int e = 0; e < j.cells; e++) { if (j.x(e) < j.w - 1) { int k = j.edge[e]; if (q == Maker.DETECT && k == Job.DETECTOR || q == Maker.LASER && k >= Job.LASER || q == Maker.LOCKS && k >= Job.LOCK && k < Job.SHUTTER) return new float[]{s.X(e) + .52f, s.Y(e) + 1.05f}; } if (q == Maker.DUCT && j.grille[e]) return new float[]{s.X(e), s.Y(e) + 1.95f}; if (q == Maker.LIFT && j.up[e] == Job.LIFT && j.fl(e) == j.liftAt) return new float[]{s.X(e), s.Y(e) + 1.1f}; }
        if (q == Maker.CAMS && j.cameras.size() > 0) { int n = j.cameras.get(0).node; return new float[]{s.X(n), s.Y(n) + 2}; } if (q == Maker.HEAVY) for (Job.Loot l : j.loots) if (l.heavy) return new float[]{s.X(l.node), s.Y(l.node) + .6f}; if (q == Maker.NANA) for (int k = 0; k < j.crew.length; k++) if (j.crew[k] == Job.NANA) return new float[]{s.cast.thief[k].x, s.cast.thief[k].y + .8f}; return null;
    }

    // ---- ideas ------------------------------------------------------------------------------------------------------------------------
    /** Shows the next step of a plan that works, one more at every press. Thinks in the background the first time. */
    void idea(final Play p) {
        if (ideas == null) { if (think == null) { think = new Thread("ideas") { public void run() { Solver s = new Solver(j, 11); for (int i = 0; i < 30 && s.best == null; i++) s.solve(20, false); ideas = s.best == null ? new String[0] : list(s.best); } }; think.setDaemon(true); think.start(); } p.say("thinking...", -1, -1, Pen.INK, 1.2f); return; }
        if (ideas.length == 0) return; String[] q = ideas[asked++ % ideas.length].split(" ", 4); int n = Integer.parseInt(q[1]); ix = p.sc.X(n % j.cells); iy = p.sc.Y(n % j.cells) + (n >= j.cells ? 1.95f : .85f); idea = q[3]; ideaT = 3.2f; int k = Integer.parseInt(q[0]); p.who = k;
    }
    /** What everybody does in a plan, in order of time: who, where, when, words. */
    private String[] list(Plan[] b) {
        Night n = new Night(j); for (int k = 0; k < b.length; k++) n.plan[k].set(b[k]); n.changed(0); java.util.List<int[]> o = new java.util.ArrayList<int[]>(); int e = n.end(); int[] pc = new int[b.length]; for (int t = 1; t <= e; t++) { State s = n.at(t); for (int k = 0; k < b.length; k++) while (pc[k] < s.thief(k, State.PC) && pc[k] < b[k].n) { int i = pc[k]++; if (b[k].op[i] == Plan.USE) o.add(new int[]{k, n.at(t).thief(k, State.AT), t, b[k].arg[i]}); else if (b[k].op[i] == Plan.WAIT && (b[k].arg[i] > 12 || j.crew[k] == Job.NANA)) o.add(new int[]{k, s.thief(k, State.AT), t, -1}); } }
        java.util.List<String> r = new java.util.ArrayList<String>(); for (int[] q : o) { if (q[3] < 0 && j.exit[q[1] % j.cells]) continue; int c = j.crew[q[0]]; String w = (c == Job.ME ? "I" : Cast.NAME[c]) + (q[3] < 0 ? c == Job.ME ? " wait here" : " waits here" : ": " + Names.act(j, q[3])); r.add(q[0] + " " + q[1] + " " + q[2] + " " + w); } return r.toArray(new String[0]);
    }
}
