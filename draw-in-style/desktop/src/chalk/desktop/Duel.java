package chalk.desktop;

import chalk.sim.*;
import java.util.*;

/**
 * Fights the great ones the way they are meant to be fought, or (lazy) only rubs and runs.
 * Duel level friend|rub [lazy] [seeds]
 */
public final class Duel {
    private final World w; private final boolean friend, lazy; private final Random rnd; private Great g;
    private float real, slow = 1, acc, wait; private float[] path; private float along; private int mode; private boolean down; private int last = -1; private float since;
    private Duel(World w, boolean friend, boolean lazy, long seed) { this.w = w; this.friend = friend; this.lazy = lazy; rnd = new Random(seed); for (Foe f : w.foes) if (f instanceof Great) g = (Great) f; }
    private float j() { return (float) rnd.nextGaussian() * .15f; }
    private void stroke(int m, int col, float... p) { mode = m; path = p; along = 0; for (int i = 0; i < p.length; i++) p[i] += j(); if (m == 1) w.col = col; down = true; if (m == 1) w.drawStart(p[0], p[1]); else if (m == 2) w.rubStart(p[0], p[1]); else w.traceStart(p[0], p[1]); }
    private void act(float dt) {
        if (path != null) { along += dt * 14; float s = 0; for (int i = 0; i + 3 < path.length; i += 2) { float l = (float) Math.hypot(path[i + 2] - path[i], path[i + 3] - path[i + 1]); if (along <= s + l) { float u = (along - s) / Math.max(.01f, l); to(path[i] + (path[i + 2] - path[i]) * u, path[i + 1] + (path[i + 3] - path[i + 1]) * u); return; } s += l; } to(path[path.length - 2], path[path.length - 1]); if (mode == 1) w.drawEnd(); else if (mode == 2) w.rubEnd(); path = null; down = false; wait = .1f; return; }
        if (wait > 0) { wait -= dt; return; } Girl a = w.girl; if (a.dead > 0) return; if (g.mode != last) { last = g.mode; since = 0; } since += dt;
        if (g.settled) { if (!a.going) { w.go(w.lv.ex, w.lv.ey + .5f); wait = .5f; } return; }
        if (g.mode == Great.DOWN) { piece(friend); return; }
        if (g.dizzy > .3f) { if (piece(false)) return; }
        float d = g.x - a.x, s = Math.signum(d); if (lazy) { if (!a.going) { w.go(a.x - s * 8, 0); wait = .4f; } return; }
        if (since < .22f) return; boolean mine = false; String k = w.lv.kind;
        for (Path p : w.paths) if (p.kind == Path.LINE && !p.dead) { p.nearest(a.x, a.y + 1); if (p.near < 7) mine = true; }
        if (w.hair() < 4) { for (Path p : w.paths) if (p.kind == Path.LINE && !p.dead) { stroke(2, 0, p.x[0], p.y[0], p.x[p.n / 2], p.y[p.n / 2], p.x[p.n - 1], p.y[p.n - 1]); return; } }
        if (k.equals("mammoth")) { if (g.mode == 1 && !mine && Math.abs(d) > 5) { float x = a.x + s * 2.6f; stroke(1, 0, x, .1f, x + .2f, 3.7f); return; } if (Math.abs(d) < 6 && !a.going) { away(d); return; } }
        else if (k.equals("piano")) { if ((g.mode == 1 || g.mode == 0 && since > .5f) && !mine && Math.abs(d) > 5) { float x = a.x + s * 1.7f; stroke(1, 1, x, .3f, x + .1f, 3.4f); return; } if (g.mode == 2) { if (!a.going) { away(d); } return; } if (Math.abs(d) < 6 && !a.going) { away(d); return; } }
        else if (k.equals("whale")) { if (g.mode == 1) { float land = a.x, t = Math.signum(land - g.x); stroke(1, 2, g.x + t * 1.2f, 1.6f, g.x + t * 4.4f, 3.4f); return; } }
        else if (k.equals("scorp")) { if (g.mode == 0 && Math.abs(d) < 9 && !mine) { float x = g.x - s * 3.2f; if (Math.abs(x - a.x) < 1.8f) x = a.x + s * 2; stroke(1, 3, x - .8f, .6f, x + .8f, .7f); return; } if (Math.abs(d) < 5 && !a.going) { away(d); return; } }
        else { boolean over = g.path != null && g.path.kind == Path.LINE; Path br = null; for (Path p : w.paths) if (p.kind == Path.LINE && !p.dead && p.len() > 10) br = p; if (over && g.x > 26 && g.x < 34) { stroke(2, 0, g.x - 2, g.path.py(g.path.nearest(g.x, g.y)), g.x + 2, g.path.py(g.path.nearest(g.x, g.y))); return; } if (br == null && g.dizzy <= 0) { stroke(1, 0, 23.4f, .15f, 36.6f, .15f); return; } boolean left = g.x > 30; float safe = left ? 12 : 48; if (Math.abs(a.x - safe) > 2 && !a.going) { w.go(safe, 0); wait = .4f; } }
    }
    private void away(float d) { float s = Math.signum(d), x = w.girl.x - s * 8; if (x < g.ax - 3 || x > g.bx + 3 || w.floor(x) < -3) x = g.x + s * 9; w.go(Math.max(3, Math.min(w.lv.len - 3, x)), 1); wait = .3f; }
    private boolean piece(boolean dots) { for (int i = 0; i < g.rig.p.length; i++) { boolean want = dots ? g.rig.left[i] <= 0 : g.rig.left[i] > 0 && (g.mode == Great.DOWN ? !g.isWeak(i) : g.isWeak(i)); if (!want) continue; Bones.Piece b = g.rig.p[i]; float mx = (b.x0 + b.x1) / 2, my = (b.y0 + b.y1) / 2, rx = (b.x1 - b.x0) * .36f, ry = (b.y1 - b.y0) * .36f; float[] p = new float[14]; for (int k = 0; k < 7; k++) { float u = k % 2 == 0 ? -1 : 1, lx = mx + (rx > ry ? u * rx : 0), ly = my + (rx > ry ? 0 : u * ry); p[k * 2] = g.rig.wx(i, lx, ly); p[k * 2 + 1] = g.rig.wy(i, lx, ly); } if (dots) w.col = 0; stroke(dots ? 3 : 2, 0, p); return true; } return false; }
    private void to(float x, float y) { if (mode == 1) w.drawTo(x, y); else if (mode == 2) w.rubTo(x, y); else w.traceTo(x, y); }
    public static void main(String[] a) throws Exception {
        Desk d = new Desk(); Bones b = new Bones(d.file("beasts.bin")); boolean lazy = a.length > 2 && a[2].equals("lazy"); int n = a.length > 3 ? Integer.parseInt(a[3]) : 6;
        for (Level l : Level.read(new String(d.file("levels.txt"), "UTF-8"))) if (l.id.equals(a[0])) for (int s = 0; s < n; s++) { World w = new World(l, b, 0); Duel t = new Duel(w, a[1].equals("friend"), lazy, s); float firstDizzy = -1, downAt = -1; while (!w.done && t.real < 150) { t.act(1 / 60f); float want = t.down ? .33f : 1; t.slow += (want - t.slow) * .2f; t.acc += t.slow / 60; t.real += 1 / 60f; while (t.acc > World.DT) { t.acc -= World.DT; w.step(); } w.news.clear(); w.scrubs.clear(); if (t.g.dizzy > 0 && firstDizzy < 0) firstDizzy = t.real; if (t.g.mode == Great.DOWN && downAt < 0) downAt = t.real; }
            System.out.printf("%s %s %s %4.0fs dizzy %.0f down %.0f hits %d falls %d hair %.1f choice %d mode %d girl %.1f great %.1f%n", l.id, w.done ? "won " : "LOST", a[1], t.real, firstDizzy, downAt, w.hits, w.falls, w.hair(), t.g.choice, t.g.mode, w.girl.x, t.g.x); }
    }
}
