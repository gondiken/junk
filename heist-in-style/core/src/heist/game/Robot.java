package heist.game;

import heist.gfx.*;
import heist.sim.*;
import java.util.ArrayList;

/** For checks: plays jobs with a finger on the glass, following a plan of the solver. Never looks at anything but where things are on the screen. */
public final class Robot {
    final App a; final Gl gl; String trouble = ""; static final float DT = .04f; public String shots; int shot; private final java.lang.reflect.Field skip;
    public Robot(Gl gl, final Files f, final String save) throws Exception { this.gl = gl; skip = gl.getClass().getField("skip"); skip.set(gl, true); a = new App(new Platform() { public byte[] file(String n) { return f.file(n); } public String load() { return save; } public void save(String t) { } public void tick(float s) { } public void exit() { } }); a.created(gl); a.resized(1080, 2160); a.insets(70, 40); a.frame(DT, 0); }
    /** Called after every frame. */ Runnable each;
    void frame() { a.frame(DT, 0); if (each != null) each.run(); }
    void run(float s) { for (; s > 0; s -= DT) frame(); }
    void press(int id) { float[] c = a.ui.middle(id); if (c == null) { trouble += " no button " + id; return; } a.touch(App.DOWN, 0, c[0], c[1], 0); frame(); a.touch(App.UP, 0, c[0], c[1], 0); frame(); }
    void see(String what) { if (shots == null) return; try { skip.set(gl, false); frame(); gl.getClass().getMethod("save", String.class).invoke(gl, shots + (100 + shot++) + ".jpg"); skip.set(gl, true); System.out.println(shot + " " + what); } catch (Exception e) { throw new RuntimeException(e); } }
    private float[] at(Job j, int node) { Scene s = a.play.sc; int f = node % j.cells; return new float[]{a.eye().sx(s.X(f), 0, 0), a.eye().sy(s.X(f), s.Y(f) + (node >= j.cells ? 1.95f : .8f), 0)}; }

    /** Finishes a job with nothing but the idea button and GO. */
    public String ideas(int n) throws Exception {
        trouble = ""; if (n >= 0) { a.save.cards = -1; a.start(n); } else a.startEndless(-1 - n); run(.4f); Play p = a.play; for (int i = 0; i < 90 && !p.night.won(); i++) { press(Play.B_IDEA); for (int q = 0; q < 200 && a.thinking(); q++) { Thread.sleep(20); frame(); } run(.2f); } if (!p.night.won()) return "STUCK " + String.join(" | ", p.texts()); run(1); press(Play.B_GO); for (int i = 0; i < 4000 && p.mode == Play.FILM; i++) { frame(); if (shots != null && i % 3 == 0 && shot < 120) see("film"); } return p.mode == Play.END ? "ok stars " + p.stars + trouble : "FILM ENDED IN " + p.mode;
    }
    /** Plays job n of the story (or endless ones below 0: -1 - n) and says how it went. */
    public String play(int n, Plan[] want, int[] order) {
        trouble = ""; if (want == null) return "NO PLAN"; if (n >= 0) { a.save.cards = -1; a.start(n); } else a.startEndless(-1 - n); run(.4f); Play p = a.play; Job j = p.j; int[] pc = new int[want.length]; int guard = 0; see("start");
        while (guard++ < 1500) {
            int k = -1; for (int q = 0; q < want.length; q++) if (pc[q] < want[q].n && (k < 0 || order == null && p.night.end(q) < p.night.end(k))) k = q; if (order != null) { k = -1; for (int q : order) if (k < 0 && pc[q] < want[q].n) k = q; } if (k < 0) break; Plan w = want[k];
            if (p.who != k || p.now < p.night.end(k) - .5f || p.now > p.night.end(k) + .01f) { press(Play.B_FACE + k); for (int i = 0; i < 400 && Math.abs(p.now - p.night.end(k)) > .01f; i++) frame(); }
            if (w.op[pc[k]] == Plan.USE) { use(p, w.arg[pc[k]]); pc[k]++; if (settle(p, "use " + w.arg[pc[k] - 1] + " by " + k)) return trouble; continue; }
            Actor b = p.sc.cast.thief[k]; float x = a.eye().sx(b.x, b.y, b.z), y = a.eye().sy(b.x, b.y + .8f * b.size, b.z); a.touch(App.DOWN, 0, x, y, 0); frame(); if (p.who != k) { trouble += " took hold of " + p.who + " not " + k; return trouble; } int before = p.night.plan[k].n; boolean went = false;
            while (pc[k] < w.n && w.op[pc[k]] != Plan.USE && p.mode == Play.PLAN) { boolean let = false; if (order == null) for (int q = 0; q < want.length; q++) if (q != k && pc[q] < want[q].n && p.night.end(q) < p.night.end(k)) let = true; if (let && lone(p) != 1) break;
                int v = w.arg[pc[k]]; if (w.op[pc[k]] == Plan.GO) { went = true; float[] t = at(j, v); for (int i = 1; i <= 3; i++) { a.touch(App.MOVE, 0, x + (t[0] - x) * i / 3, y + (t[1] - y) * i / 3, 0); frame(); } x = t[0]; y = t[1]; }
                else { int to = v; boolean cut = false; for (int i = 0; i < 4000 && last(p, k) < to && p.mode == Play.PLAN; i++) { frame(); if (order == null && lone(p) != 1) for (int q = 0; q < want.length; q++) if (q != k && pc[q] < want[q].n && p.night.end(q) < p.night.end(k)) cut = true; if (cut) break; } if (cut && last(p, k) < to) break; }
                pc[k]++;
            }
            if (p.mode == Play.PLAN && pc[k] < w.n && w.op[pc[k]] == Plan.USE) for (int i = 0; i < 1500 && p.mode == Play.PLAN && !has(p, w.arg[pc[k]]); i++) frame(); if (p.mode == Play.PLAN) { a.touch(App.UP, 0, x, y, 0); frame(); int at = p.night.at(p.night.end(k)).thief(k, State.AT); Plan q = p.night.plan[k]; if (pc[k] < w.n && w.op[pc[k]] == Plan.USE && q.n > 0 && q.op[q.n - 1] == Plan.USE && q.arg[q.n - 1] == w.arg[pc[k]]) pc[k]++; else if (went && q.n > 0 && q.op[q.n - 1] == Plan.USE) { trouble += " (undid use " + q.arg[Math.max(0, q.n - 1)] + " of " + k + ", wanted " + (pc[k] < w.n ? w.op[pc[k]] + "/" + w.arg[pc[k]] : "nothing") + " at " + p.night.end(k) + ")"; press(Play.B_UNDO); return trouble; } }
            if (settle(p, "way of " + k)) return trouble;
        }
        see("planned"); for (int k = 0; k < want.length; k++) if (p.night.end(k) > p.night.end(k)) return "?"; if (!p.night.won()) return "PLAN DOES NOT WIN" + trouble + " " + String.join(" | ", p.texts()); press(Play.B_GO); for (int i = 0; i < 4000 && p.mode == Play.FILM; i++) { frame(); if (i % 60 == 59) see("film"); } if (p.mode != Play.END) return "FILM ENDED IN " + p.mode; run(1.8f); see("end"); return "ok" + (trouble.isEmpty() ? "" : " but" + trouble) + " stars " + p.stars;
    }
    private static int last(Play p, int k) { Plan q = p.night.plan[k]; int n = 0; for (int i = q.n - 1; i >= 0 && q.op[i] == Plan.WAIT; i--) n += q.arg[i]; return n; }
    private static boolean has(Play p, int w) { for (int o : p.options()) if (o == w) return true; return false; }
    private static int lone(Play p) { int n = 0; int[] o = p.options(); return o.length == 1 && o[0] == Plan.BAIT ? 0 : o.length; }
    private void use(Play p, int w) { for (int i = 0; i < 400 && (p.now < p.night.end(p.who) - .01f); i++) frame(); frame(); int[] o = p.options(); for (int i = 0; i < o.length; i++) if (o[i] == w) { press(Play.B_OPT + i); return; } trouble += " cannot use " + w; }
    /** Lets time catch up; true if it went wrong. */
    private boolean settle(Play p, String what) { for (int i = 0; i < 600; i++) { frame(); if (p.mode == Play.BUST) { State s = p.night.at(p.night.end(p.who)); trouble += " CAUGHT at " + what + " (" + String.join(" | ", p.texts()) + ")"; return true; } if (p.now >= p.night.end(p.who) - .01f) break; } see(what); return false; }
}
