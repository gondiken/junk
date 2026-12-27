package chalk.sim;

import java.util.*;

/** The girl: she runs where the finger says, over anything that can carry her. */
public final class Girl {
    public static final float RUN = 7, LEAP = 11.2f; private final World w; public float x, y, vx, vy; public int face = 1; public Path path; public float s; /** Above 0 while she is away; ends when she is drawn in again. */ public float dead, safe, stun; public boolean moved; private float sx, sy; private Path sp; private float ss;
    /** The way ahead. */ public List<Nav.Go> way = new ArrayList<Nav.Go>(); public float gx, gy; public boolean going, reach; private int seen; private float stuck; public float idle, air, run, hop; public boolean teeter, rushed; private float steer = Float.NaN; private boolean plannedHop; public float hurt; private Path skip; private float skipT; public Path wanted; public boolean carried;
    Girl(World w) { this.w = w; x = w.lv.sx; y = w.lv.sy; land(x, y); sx = x; sy = y; }
    private void land(float a, float b) { path = null; float best = 3; for (Path p : w.paths) if (p.walk()) { float t = p.nearest(a, b); if (p.near < best) { best = p.near; path = p; s = t; } } if (path != null) { x = path.px(s); y = path.py(s); } vx = vy = 0; }
    /** The finger points somewhere. */
    public void go(float a, float b) { if (dead > 0) { later = new float[]{a, b}; return; } later = null; moved = true; gx = a; gy = b; going = true; wanted = null; seen = -1; idle = 0; steer = a; balked = false;
        // pointing at a spring or a rush means to take it
        float near = .8f; for (Path p : w.paths) if (p.kind == Path.LINE && !p.dead && !p.live && (p.col == Path.PINK || p.col == Path.BLUE)) { p.nearest(a, b); if (p.near < near) { near = p.near; wanted = p; } }
        if (path != null) plan(); }
    private void plan() { seen = w.change; way = w.nav.way(path, s, gx, gy, wanted); reach = w.nav.reached; }
    private boolean safePlace() { return path != null && path.kind != Path.LINE && path.kind != Path.NOTE && path.kind != Path.MOVER && s > .5f && s < path.len() - .5f; }
    public void step() {
        if (hurt > 0) hurt -= World.DT; if (safe > 0) safe -= World.DT; if (skipT > 0) { skipT -= World.DT; if (skipT <= 0) skip = null; } if (dead > 0) { dead -= World.DT; if (dead <= 0) { safe = 1.2f; w.say(World.BACK, x, y, 1); if (later != null) go(later[0], later[1]); } return; } if (carried) return;
        if (path != null && path.dead) { Path old = path; path = null; float best = .22f; for (Path p : w.paths) if (p.walk()) { float t = p.nearest(x, y); if (p.near < best) { best = p.near; path = p; s = t; } } if (path == null) { vx = face * run * .5f; vy = 0; air = 0; plannedHop = false; } else { seen = -1; } }
        // far down in a gap, out of the picture and with no way on: that is a fall too
        if (path != null && y < -1.95f && run < .1f) lowT += World.DT; else if (path != null) lowT = 0; if (lowT > 2) { lowT = 0; w.falls++; w.say(World.FELL, x, y, 1); lost(false); return; }
        if (path != null) ground(); else fly(); }
    private void ground() {
        air = 0; if (path.kind == Path.NOTE || path.kind == Path.MOVER) path.trod = true; if (stun > 0) { stun -= World.DT; run = 0; place(); return; }
        if (path.col == Path.PINK && path.kind == Path.LINE && !path.live) { spring(); return; }
        if (path.col == Path.BLUE && path.kind == Path.LINE && !path.live) { rush(); return; } rushed = false;
        // whoever runs over a spring bounces
        if (run > 1 && path.kind != Path.LINE) for (Path p : w.paths) if (p.kind == Path.LINE && p.col == Path.PINK && !p.dead && !p.live && p != skip) { float at = p.nearest(x, y + .1f); if (p.near < .28f) { path = p; s = at; place(); return; } }
        if (going && (seen != w.change || w.moving && w.steps % 30 == 0)) plan();
        if (safePlace()) { sp = path; ss = s; sx = x; sy = y; }
        teeter = false; float want = 0; if (going) { while (!way.isEmpty()) { Nav.Go g = way.get(0); if (g.how == Nav.WALK) { if (g.path != path) { way.clear(); seen = -1; break; } float d = g.s - s; if (Math.abs(d) < .06f) { way.remove(0); continue; } want = Math.signum(d); float v = speed(want); run += (v - run) * Math.min(1, World.DT * 14); float m = Math.min(run * World.DT, Math.abs(d)), to = path.px(s + m * want); if (Math.abs(to - x) > 1e-4f && w.shut(x, to, y) && !w.shut(x, x, y)) { way.clear(); going = false; teeter = true; w.say(World.NO, x, y, 1); break; } s += m * want; float q = path.tx(s) * want; if (Math.abs(q) > .15f) face = q > 0 ? 1 : -1; idle = 0; feet(m); break; }
                way.remove(0); if (g.how == Nav.HOP) { hop(g); return; } if (g.how == Nav.STEP) { path = g.path; s = g.s; if (path.kind == Path.LINE && !path.live && (path.col == Path.PINK || path.col == Path.BLUE)) { place(); return; } continue; } }
            if (way.isEmpty() && going && want == 0) { if (!reach && w.moving && gx != x && !(gy > y + 1.6f && Math.abs(gx - x) < 2.2f)) { await(); return; } going = false; if (!reach) { teeter = true; float to = Math.signum(gx - x); if (Math.abs(gx - x) > .5f && (s < .8f || s > path.len() - .8f) && w.wind(x + to * 1.3f, y + 1, true) > World.G * .5f) { vx = to * 3.4f; vy = 6; steer = gx; path = null; plannedHop = false; going = true; air = 0; skip = null; w.say(World.HOP, x, y, 1); return; } if (gy > y + 1.6f && Math.abs(gx - x) < 2.2f) { leap(); return; } w.say(World.NO, x, y, 1); } } }
        if (want == 0) { run = 0; idle += World.DT; teeter = path.kind != Path.LINE && (s < .4f || s > path.len() - .4f) && edge(); }
        place(); }
    /** No way on just now, but something here moves: she stands and waits for it. On a note that has gone down too far, nothing will come any more, so she leaps for it. */
    private void await() { run = 0; idle += World.DT; teeter = true; face = gx > x ? 1 : -1; if (!balked) { balked = true; w.say(World.NO, x, y, 1); }
        if (path.kind == Path.NOTE && path.hy - path.y[0] > 1.2f && up()) return; place(); }
    /** The highest jump she has, but only if there is something it can reach. */
    private boolean up() { float best = 1e9f, v = 0, D = 0; for (Path p : w.paths) { if (!p.walk() || p == path || p.live) continue; float l = p.len(), in = Math.min(.35f, l * .3f), at = Math.max(in, Math.min(l - in, p.nearest(x, y))), X = p.px(at), Y = p.py(at); if (Math.signum(X - x) != Math.signum(gx - x)) continue; for (int i = 0; i < 2; i++) { float q = LEAP * LEAP - 2 * World.G * (Y - y); if (q < 1) { D = 1e9f; break; } float t = (LEAP + (float) Math.sqrt(q)) / World.G; Y = p.py(at) + p.lift(t); D = (X + p.ax * p.swing(w.time, t) - x) / t; } if (Math.abs(D) > 6.5f || Math.abs(X - gx) >= best) continue; best = Math.abs(X - gx); v = D; } if (best > 1e8f) return false; vx = v; vy = LEAP; steer = gx; path = null; plannedHop = true; air = 0; skip = null; w.say(World.HOP, x, y, 1); return true; }
    private boolean balked; private float lowT; /** Where the finger pointed while she was away. */ private float[] later;
    /** A note that is right down lets go of her. */
    void drop() { if (path == null) return; vx = 0; vy = -1; off(); steer = Float.NaN; going = false; way.clear(); y -= .05f; w.say(World.NO, x, y, 1); }
    private boolean edge() { float a = s < .4f ? x - .5f : x + .5f; return w.floor(a) < y - 1.5f && path.kind != Path.LINE; }
    private float stride; private void feet(float m) { stride += m; if (stride > 1.15f) { stride = 0; w.say(World.STEP, x, y, path.kind); } }
    /** Uphill is slower, straight up is climbing. */
    private float speed(float dir) { float up = path.sy(s, .3f) * dir; return RUN * (up > 0 ? 1 - .5f * up : 1 - .12f * up); }
    private void place() { x = path.px(s); y = path.py(s); vx = path.vx; vy = path.vy; }
    private void rush() { if (!rushed) { rushed = true; w.say(World.RUSHED, x, y, 1); } run += (World.RUSH - run) * Math.min(1, World.DT * 45); s += run * World.DT; idle = 0; float e = path.len(); if (s >= e) { s = e; float a = path.sx(e, .5f), b = path.sy(e, .5f); x = path.px(e); y = path.py(e); vx = a * World.RUSH; vy = b * World.RUSH; if (Math.abs(vx) > 1) face = vx > 0 ? 1 : -1; off(); w.say(World.WHEE, x, y, 1); return; } if (Math.abs(path.tx(s)) > .15f) face = path.tx(s) > 0 ? 1 : -1; place(); }
    private void spring() { float a = -path.sy(s, path.even()), b = path.sx(s, path.even()); if (b < 0) { a = -a; b = -b; } path.ring = .5f; vy = rise(b); vx = a * World.SPRING; if (going && wanted != path) vx = aim(vx, vy, gx - x, gy - y); w.say(World.SPR, x, y, 1); off(); y += .03f; }
    private void off() { skip = path; skipT = .12f; path = null; plannedHop = false; hop = 0; air = 0; if (wanted == skip) { wanted = null; going = false; } if (going) steer = gx; else steer = Float.NaN; }
    private void leap() { vx = Math.max(-2.5f, Math.min(2.5f, (gx - x) * 2)); vy = LEAP; if (!ends(vx, vy)) vx = 0; steer = gx; path = null; plannedHop = true; w.say(World.HOP, x, y, 1); air = 0; }
    /** Would a jump like this come down on something? */
    private boolean ends(float a, float b) { float X = x, Y = y; while (Y > -5) { float ox = X, oy = Y; b -= World.G / 60; X += a / 60; Y += b / 60; if (b < 0) for (Path p : w.paths) if (p.walk() && p.cross(ox, oy, X, Y, true) >= 0) return true; } return false; }
    /** Over a small gap, or up a small step, so as to come down exactly there. */
    private void hop(Nav.Go g) { float in = Math.min(.2f, g.path.len() * .3f), at = Math.max(in, Math.min(g.path.len() - in, g.s)), tx = g.path.px(at), ty = g.path.py(at); float[] v = arc(x, y, tx, ty); boolean down = ty < y - .5f; if (g.path.kind == Path.MOVER) for (int i = 0; i < 4; i++) { float q = g.path.swing(w.time, v[2]); v = arc(x, y, tx + g.path.ax * q, ty + g.path.ay * q); } if (g.path.kind == Path.NOTE) for (int i = 0; i < 3; i++) v = arc(x, y, tx, ty + g.path.lift(v[2])); vx = v[0]; vy = v[1]; if (Math.abs(vx) > .4f) face = vx > 0 ? 1 : -1; skip = path; skipT = down ? v[2] * .9f : .12f; path = null; plannedHop = true; air = 0; hop = v[2]; idle = 0; w.say(World.HOP, x, y, .6f); }
    public static float[] arc(float x, float y, float tx, float ty) { float top = Math.max(y, ty) + .45f + Math.abs(tx - x) * .12f; if (ty < y - 1.2f) top = y + .35f; float up = (float) Math.sqrt(2 * World.G * (top - y)), t = up / World.G + (float) Math.sqrt(2 * (top - ty) / World.G); return new float[]{(tx - x) / t, up, t}; }
    /** A spring that lies a little crooked throws as high as a level one. */
    static float rise(float b) { return b > .8f ? World.SPRING : b * World.SPRING; }
    /** Off a spring she leans towards where the finger points, so as to come down there. */
    static float aim(float vx, float vy, float dx, float dy) { float q = vy * vy - 2 * World.G * dy; if (vy < 6) return vx; float t = (vy + (float) Math.sqrt(Math.max(0, q))) / World.G, v = Math.max(-5.5f, Math.min(5.5f, dx / t)); return Math.signum(v) * vx > Math.abs(v) ? vx : v; }
    /** What she can do in the air to come down where the finger points: hold back if she would fly past it, or drift over. */
    static float drift(float v, float d, float vy, float h) {
        if (Math.signum(d) == Math.signum(v) && Math.abs(v) >= 3) { float t = h > -.1f || vy > 0 ? (vy + (float) Math.sqrt(Math.max(0, vy * vy + 2 * World.G * h))) / World.G : 0, over = Math.abs(v) * t - Math.abs(d); return over < .3f ? 0 : -Math.signum(v) * Math.min(24, 2 * over / Math.max(.05f, t * t)); }
        return Math.max(-1, Math.min(1, d)) * 13;
    }
    private void fly() {
        air += World.DT; float ox = x, oy = y; if (!plannedHop && !Float.isNaN(steer)) vx += drift(vx, steer - x, vy, y - gy) * World.DT; if (plannedHop && w.wind(x, y + 1, true) > World.G * .5f) { plannedHop = false; steer = gx; } vx += w.wind(x, y + 1, false) * World.DT; vy += (w.wind(x, y + 1, true) - World.G) * World.DT; vy = Math.max(-22, vy); x += vx * World.DT; y += vy * World.DT;
        if (vx != 0 && w.solid(x + Math.signum(vx) * .22f, y + .35f)) { x = ox; if (!plannedHop || vy < -4) vx = 0; } if (vy > 0 && w.solid(x, y + 1.95f)) { vy = 0; y = oy; }
        if (vy <= 3) { Path best = null; float at = 0, part = 2; for (Path p : w.paths) if (p.walk() && p != skip && !(p.live && p.len() < .4f)) { float mx = p.kind == Path.MOVER || p.kind == Path.NOTE ? p.vx * World.DT : 0, my = p.kind == Path.MOVER || p.kind == Path.NOTE ? p.vy * World.DT : 0, t = p.cross(ox + mx, oy + .02f + my, x, y, true); if (t >= 0 && p.part < part) { part = p.part; best = p; at = t; } } if (best != null) { grabbed = false; float hit = -vy; path = best; s = at; run = Math.abs(vx); x = best.px(s); y = best.py(s); seen = -1; w.say(World.LAND, x, y, Math.min(1, hit / 14)); if (best.kind == Path.NOTE) { best.ring = .6f; w.say(World.NOTE, x, y, best.id); } if (!going) { way.clear(); } if (Math.abs(vx) > .5f) face = vx > 0 ? 1 : -1; vx = vy = 0; } }
        if (vy < 0 && !Float.isNaN(steer) && !grabbed) grab();
        if (y < -5) { w.falls++; w.say(World.FELL, x, y, 1); lost(false); } }
    /** A little short of an edge she catches hold of it and swings up. */
    private boolean grabbed;
    private void grab() {
        for (Path p : w.paths) {
            if (p.kind == Path.LINE || p == skip && skipT > 0) continue;
            for (int e = 0; e < 2; e++) {
                float l = p.len(), a = e == 0 ? 0 : l, tx = p.px(a), ty = p.py(a), d = tx - x, in = p.px(e == 0 ? Math.min(.35f, l / 2) : Math.max(l - .35f, l / 2));
                if (Math.abs(d) > .5f || Math.signum(d) != Math.signum(in - tx) || y > ty - .1f || y < ty - 1.3f || Math.signum(steer - x) != Math.signum(in - tx) || w.solid(in, ty + 1)) continue;
                grabbed = true; float[] v = arc(x, y, in, ty); vx = v[0]; vy = v[1]; plannedHop = true; skip = null; w.say(World.HOP, x, y, .3f); return;
            }
        }
    }
    /** Back to safe ground after a fall, or to the last mark. */
    private void lost(boolean mark) { path = null; way.clear(); going = false; stun = 0; if (mark) { float[] m = w.mark >= 0 ? w.marks.get(w.mark) : new float[]{w.lv.sx, w.lv.sy}; x = m[0]; y = m[1]; for (World.Green g : w.greens) if (g.got && g.since >= w.mark && !w.done && w.time - g.t < 1e9f && g.since == w.mark) { g.got = false; w.found--; } for (World.Crumb c : w.crumbs) if (!c.flies && c.t < 20 && c.r > 0) { c.flies = true; c.fx = c.x; c.fy = c.y; c.ft = 0; } if (w.lv.chase > 0) w.wipe = x - 13; for (Foe f : w.foes) f.calm(); } else { x = sx; y = sy; if (w.lv.chase > 0) w.wipe = Math.min(w.wipe, x - 7); } land(x, y); vx = vy = 0; dead = .7f; run = 0; face = 1; }
    /** Back to the last mark because the player asks for it. */
    public void home() { if (dead <= 0 && !w.done) { w.say(World.FELL, x, y, 2); lost(true); } }
    public void wiped() { w.falls++; w.say(World.FELL, x, y, 2); lost(true); }
    /** Something got her: a third of the hair scatters. */
    public boolean hit(float fx, float fy, float push) { if (safe > 0 || dead > 0 || w.done || carried) return false; w.hits++; w.shake = Math.max(w.shake, .5f); float all = w.hair(); if (all < .5f) { w.say(World.HIT, x, y + 1, 2); lost(true); return true; } float lose = Math.min(all, Math.max(2, all / 3)); w.say(World.HIT, x, y + 1, 1); safe = 1.7f; hurt = .6f; for (int k = 0; k < 4 && lose > .01f; k++) { int m = 0; for (int c = 1; c < 4; c++) if (w.hair[c] > w.hair[m]) m = c; float t = Math.min(w.hair[m], lose); w.hair[m] -= t; lose -= t; w.scatter(x, y + 1.6f, t, m, 7); }
        float d = x < fx ? -1 : 1; if (path != null && path.kind != Path.LINE) { stun = .35f; float to = s + d * push * path.tx(s); s = Math.max(.1f, Math.min(path.len() - .1f, to)); place(); } else { vx = d * push * 2.5f; vy = 6; path = null; plannedHop = false; steer = Float.NaN; } way.clear(); boolean home = going && Math.abs(gx - w.lv.ex) < .1f && path != null; going = home; seen = -1; return true; }
    public void thrown(float a, float b) { if (dead > 0) return; vx = a; vy = b; off(); y += .05f; if (Math.abs(a) > .5f) face = a > 0 ? 1 : -1; w.say(World.WHEE, x, y, 1); }
}
