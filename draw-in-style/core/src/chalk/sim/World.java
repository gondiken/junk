package chalk.sim;

import java.util.*;

/** One level being played: the board, the girl, the lines, the creatures. Steps are always the same length, so the same touches give the same story. */
public final class World {
    public static final float DT = 1 / 120f, G = 30, RUB = .5f, SPRING = 15, RUSH = 19;
    public final Level lv; public final Bones bones; public final Girl girl; public final Nav nav; public final List<Path> paths = new ArrayList<Path>(); public final List<Foe> foes = new ArrayList<Foe>(); public final List<Crumb> crumbs = new ArrayList<Crumb>(); public final List<Dots> dots = new ArrayList<Dots>(); public final List<float[]> blocks = new ArrayList<float[]>(), winds = new ArrayList<float[]>(), marks = new ArrayList<float[]>(); public final List<Gate> gates = new ArrayList<Gate>(); public final List<Green> greens = new ArrayList<Green>();
    public float time; public int steps; /** The hair: chalk of each colour. */ public final float[] hair = new float[4]; public final boolean[] may = {true, false, false, false}; public int col; public boolean done, over; public float wipe = -1e9f; public int mark = -1; public int falls, hits, found; public float shake;
    /** Things that happened since the last look: kind, x, y, strength. */
    public final List<float[]> news = new ArrayList<float[]>(); private int ids; public boolean moving; /** Counts changes of the ways one can go. */ public int change;
    public static final int STEP = 1, HOP = 2, LAND = 3, SPR = 4, RUSHED = 5, HIT = 6, BACK = 7, GOT = 8, GREEN = 9, MARK = 10, SCRATCH = 11, RUBBED = 12, PART = 13, GROWL = 14, BONK = 15, CRY = 16, NOTE = 17, TICK = 18, STAB = 19, SPLASH = 20, GATE = 21, DOT = 22, EMPTY = 23, STOMP = 24, WHEE = 25, DIZZY = 26, GONE = 27, FRIEND = 28, EXIT = 29, SQUEEZE = 30, FELL = 31, NO = 32, ROAR = 33, CHOICE = 34, SING = 35, CALL = 36;
    public void say(int k, float x, float y, float v) { if (news.size() < 400) news.add(new float[]{k, x, y, v}); }
    /** Rubbed places on creatures, for the picture: foe, piece, x, y, how much. */
    public final List<Object[]> scrubs = new ArrayList<Object[]>();

    /** Things thrown through the air: 0 a note, 1 a big drop. */
    public static final class Shot { public float x, y, vx, vy, t; public int kind; public boolean back, gone; final Great from; Shot(float x, float y, float a, float b, int k, Great f) { this.x = x; this.y = y; vx = a; vy = b; kind = k; from = f; } }
    public final List<Shot> shots = new ArrayList<Shot>(); /** Waves along the ground: from, way, since. */ public final List<float[]> waves = new ArrayList<float[]>();
    public static final class Crumb { public float x, y, vx, vy, n, t, r; public int col; public boolean flies, rest; public float fx, fy, ft; }
    public static final class Dots { public float[] p; public boolean[] hit; public int left; public String id; public boolean done; public float glow; public Path made; public float cost; public int col; }
    public static final class Gate { public float x, y, h, open; public String id; public boolean opened; }
    public static final class Green { public float x, y; public boolean got; public float t; public int since = -2; }

    public World(Level l, Bones b, float more) {
        lv = l; bones = b; hair[0] = l.hair + more; for (int i = 1; i < 4; i++) { hair[i] = l.extra[i]; may[i] = l.extra[i] > 0; }
        List<float[]> walls = new ArrayList<float[]>(); for (String[] w : l.things) if (w[0].equals("block")) walls.add(new float[]{Float.parseFloat(w[1]), Float.parseFloat(w[2]), Float.parseFloat(w[3]), Float.parseFloat(w[4])});
        for (float[] g : l.ground) { List<float[]> open = new ArrayList<float[]>(); open.add(g); for (float[] v : walls) if (v[1] <= floor(v[0]) + .5f && v[3] > floor(v[0]) + .5f) { List<float[]> cut = new ArrayList<float[]>(); for (float[] p : open) { float[] q = part(p, -1e9f, v[0]), r = part(p, v[2], 1e9f); if (q != null) cut.add(q); if (r != null) cut.add(r); } open = cut; } for (float[] p : open) ground(p); }
        for (String[] w : l.things) { String k = w[0]; float[] f = new float[w.length]; for (int i = 1; i < w.length; i++) try { f[i] = Float.parseFloat(w[i]); } catch (NumberFormatException e) { f[i] = 0; }
            if (k.equals("ledge")) add(new Path(Path.LEDGE, 0, Arrays.copyOfRange(f, 1, f.length))); else if (k.equals("block")) { blocks.add(new float[]{f[1], f[2], f[3], f[4]}); add(new Path(Path.BLOCK, 0, f[1], f[4], f[3], f[4])); }
            else if (k.equals("note")) { Path p = new Path(Path.NOTE, 0, f[1], f[2], f[1] + f[3], f[2]); p.sink = f[4]; moving = true; add(p); } else if (k.equals("mover")) { Path p = new Path(Path.MOVER, 0, f[1], f[2], f[1] + f[3], f[2]); p.ax = f[4]; p.ay = f[5]; p.every = f[6]; if (f.length > 7) p.at = f[7]; moving = true; add(p); }
            else if (k.equals("line")) { Path p = new Path(Path.LINE, (int) f[1], smooth(Arrays.copyOfRange(f, 2, f.length))); add(p); may[p.col] = true; } else if (k.equals("crumb")) { Crumb c = new Crumb(); c.x = f[1]; c.y = f[2]; c.n = f[3]; c.col = f.length > 4 ? (int) f[4] : 0; c.rest = true; c.t = 9; crumbs.add(c); }
            else if (k.equals("mark")) marks.add(new float[]{f[1], f[2]}); else if (k.equals("green")) { Green g = new Green(); g.x = f[1]; g.y = f[2]; greens.add(g); } else if (k.equals("wind")) winds.add(new float[]{f[1], f[2], f[3], f[4], f[5], f[6]});
            else if (k.equals("dots")) { Dots d = new Dots(); d.id = w[1]; d.col = (int) f[2]; float[] p = smooth(Arrays.copyOfRange(f, 3, f.length)); Path q = new Path(Path.LINE, 0, p); int m = Math.max(2, Math.round(q.len() / .7f) + 1); d.p = new float[m * 2]; for (int i = 0; i < m; i++) { float s = q.len() * i / (m - 1); d.p[i * 2] = q.px(s); d.p[i * 2 + 1] = q.py(s); } d.hit = new boolean[m]; d.left = m; d.cost = q.len() * .5f; d.made = q; q.col = d.col; dots.add(d); }
            else if (k.equals("gate")) { Gate g = new Gate(); g.x = f[1]; g.y = f[2]; g.h = f[3]; g.id = w[4]; gates.add(g); } else foes.add(Foe.make(this, k, f, w)); }
        strikeX = l.sx + 14; girl = new Girl(this); nav = new Nav(this); if (l.chase > 0) wipe = l.sx - 11;
        for (Foe f : foes) { if (!(f instanceof Great)) f.hard *= 1 + .15f * l.land; f.pose(); } }
    public Path add(Path p) { p.id = ++ids; p.born = time; paths.add(p); change++; return p; }
    /** What of a piece of ground lies between two places, or null. */
    private static float[] part(float[] g, float from, float to) {
        List<Float> o = new ArrayList<Float>();
        for (int i = 0; i + 3 < g.length; i += 2) {
            float a = g[i], b = g[i + 2], x = Math.max(a, from), y = Math.min(b, to); if (x >= y) continue;
            if (o.isEmpty()) { o.add(x); o.add(g[i + 1] + (g[i + 3] - g[i + 1]) * (x - a) / (b - a)); }
            o.add(y); o.add(g[i + 1] + (g[i + 3] - g[i + 1]) * (y - a) / (b - a));
        }
        if (o.isEmpty()) return null; float[] r = new float[o.size()]; for (int i = 0; i < r.length; i++) r[i] = o.get(i); return r;
    }
    /** Steep parts of the ground are walls, so the ground falls apart into the parts one can walk on. */
    private void ground(float[] g) { Path p = new Path(Path.GROUND, 0); for (int i = 0; i + 1 < g.length; i += 2) { if (p.n > 0) { float dx = g[i] - p.x[p.n - 1], dy = g[i + 1] - p.y[p.n - 1]; if (Math.abs(dy) > dx * 1.5f) { if (p.n > 1) add(p); p = new Path(Path.GROUND, 0); } } p.add(g[i], g[i + 1]); } if (p.n > 1) add(p); }
    public static float[] smooth(float[] c) { int m = c.length / 2; if (m < 3) { float l = (float) Math.hypot(c[2] - c[0], c[3] - c[1]); int k = Math.max(1, (int) Math.ceil(l / .25f)); float[] o = new float[(k + 1) * 2]; for (int i = 0; i <= k; i++) { o[i * 2] = c[0] + (c[2] - c[0]) * i / k; o[i * 2 + 1] = c[1] + (c[3] - c[1]) * i / k; } return o; }
        List<Float> o = new ArrayList<Float>(); for (int i = 0; i + 1 < m; i++) { int a = Math.max(0, i - 1) * 2, b = i * 2, e = b + 2, d = Math.min(m - 1, i + 2) * 2; float l = (float) Math.hypot(c[e] - c[b], c[e + 1] - c[b + 1]); int k = Math.max(1, (int) Math.ceil(l / .25f)); for (int j = 0; j < k; j++) { float t = j / (float) k; for (int q = 0; q < 2; q++) { float A = c[a + q], B = c[b + q], C = c[e + q], D = c[d + q]; o.add(.5f * (2 * B + (C - A) * t + (2 * A - 5 * B + 4 * C - D) * t * t + (3 * B - A - 3 * C + D) * t * t * t)); } } } o.add(c[m * 2 - 2]); o.add(c[m * 2 - 1]); float[] r = new float[o.size()]; for (int i = 0; i < r.length; i++) r[i] = o.get(i); return r; }

    // ---- the ground as a solid thing
    /** Height of the ground at x, or -99 over a gap. */
    public float floor(float x) { float h = -99; for (float[] g : lv.ground) { int m = g.length / 2; if (x < g[0] || x > g[m * 2 - 2]) continue; for (int i = 0; i + 1 < m; i++) { float a = g[i * 2], b = g[i * 2 + 2]; if (x >= a && x <= b && b > a) h = Math.max(h, g[i * 2 + 1] + (g[i * 2 + 3] - g[i * 2 + 1]) * (x - a) / (b - a)); } } return h; }
    /** Is there a closed gate between these two places? */
    public boolean shut(float x0, float x1, float y) { for (Gate g : gates) if (!g.opened && g.x > Math.min(x0, x1) - .3f && g.x < Math.max(x0, x1) + .3f && y > g.y - 1 && y < g.y + g.h) return true; return false; }
    public boolean solid(float x, float y) { if (y < floor(x) - .02f) return true; for (float[] b : blocks) if (x > b[0] && x < b[2] && y > b[1] && y < b[3] - .02f) return true; for (Gate g : gates) if (!g.opened && Math.abs(x - g.x) < .28f && y > g.y - .2f && y < g.y + g.h) return true; return false; }
    public boolean clear(float ax, float ay, float bx, float by) { int k = Math.max(1, (int) (Math.hypot(bx - ax, by - ay) / .2f)); for (int i = 0; i <= k; i++) if (solid(ax + (bx - ax) * i / k, ay + (by - ay) * i / k)) return false; return true; }
    public float wind(float x, float y, boolean up) { float f = 0; for (float[] w : winds) if (x > w[0] && x < w[2] && y > w[1] && y < w[3]) f += up ? w[5] : w[4]; return f; }

    // ---- chalk
    public float hair() { return hair[0] + hair[1] + hair[2] + hair[3]; }
    /** All the chalk there is, wherever it may be: it never changes. */
    public float all() { float a = hair() + owed[0] + owed[1] + owed[2] + owed[3]; for (Crumb c : crumbs) a += c.n; for (Path p : paths) if (p.kind == Path.LINE && !p.dead && !p.mine) a += p.len(); for (Foe f : foes) a += f.chalk(); a += spent; return a; } public float spent;
    public final float[] owed = new float[4];
    /** Chalk that was rubbed off here flies into her hair. */
    public void fly(float x, float y, float n, int c) { if (n <= 0) return; may[c] = true; owed[c] += n; while (owed[c] >= .5f) { owed[c] -= .5f; loose(x, y, .5f, c); } }
    private void loose(float x, float y, float n, int c) { Crumb k = new Crumb(); k.x = k.fx = x; k.y = k.fy = y; k.n = n; k.col = c; k.flies = true; k.ft = .001f; k.r = ((++ids * 7919) & 1023) / 1023f; crumbs.add(k); }
    public void settle(float x, float y) { for (int c = 0; c < 4; c++) if (owed[c] > 0) { loose(x, y, owed[c], c); owed[c] = 0; } }
    /** Throws chalk out as crumbs that can be picked up again. */
    public void scatter(float x, float y, float n, int c, float v) { int k = Math.max(1, Math.round(n)); for (int i = 0; i < k; i++) { Crumb q = new Crumb(); q.x = x; q.y = y; q.n = n / k; q.col = c; float a = .5f + 2.1f * (i + .5f) / k; q.vx = (float) Math.cos(a) * v * (.7f + .3f * (i * 37 % 10) / 10f); q.vy = (float) Math.sin(a) * v; q.r = ((++ids * 7919) & 1023) / 1023f; crumbs.add(q); } }
    public boolean take(float n, int c) { if (hair[c] < n) return false; hair[c] -= n; return true; }

    // ---- the finger
    /** How much line she has drawn in this level. */
    public float used;
    public Path now; private float lx, ly; public boolean rubbing; private float rubbed; /** A great one just fell under the finger: this stroke does nothing more. */ public boolean spentStroke;
    /** What a finger starting here would do: 0 draw, 1 rub, 2 trace dots. */
    public int meant(float x, float y) {
        if (dotAt(x, y, .55f) != null) return 2; for (Foe f : foes) { int q = f.ghostAt(x, y); if (q >= 0) return 2; } for (Foe f : foes) if (f.touch(x, y, .3f) >= 0 || f instanceof Great && ((Great) f).lies(x, y)) return 1; if (Math.hypot(x - girl.x, y - girl.y) < .9f) return 0;
        for (Path p : paths) if (p.kind == Path.LINE && !p.dead && !p.mine) { p.nearest(x, y); if (p.near < .42f) return 1; } for (Crumb c : crumbs) if (!c.flies && c.rest && Math.hypot(c.x - x, c.y - y) < .55f) return 1; return 0; }
    /** Where the eraser strikes from above, how long it has been about it, and how far down it came. */
    public float strikeX, strikeT, strikeY; public int strikes; private boolean struck; public static final float AIM = 1.15f;
    public float calm() { return Math.max(1, lv.strike - .15f * strikes); }
    /** Under the eraser the picture grows piece by piece: one more after each blow. */
    public boolean shown(Dots d) { return lv.strike <= 0 || dots.indexOf(d) <= strikes; }
    public boolean striking() { return lv.strike > 0 && girl.moved && !done && locked(); }
    private void strike() {
        if (helper != null && !helper.gone) { strikeT = 0; if (steps % 150 == 0) strikes++; return; }
        float was = strikeT - calm(), goal = girl.x; if (strikes % 2 == 1) for (Dots d : dots) if (!d.done && shown(d) && d.left < d.hit.length) goal = d.p[0];
        strikeT += DT; float u = strikeT - calm(); if (u < 0) { strikeX += (goal - strikeX) * .02f; return; } if (was < 0) say(GROWL, strikeX, 6, 3);
        if (u < AIM * .65f) strikeX += Math.max(-6 * DT, Math.min(6 * DT, goal - strikeX)); if (u >= AIM && !struck) { struck = true; blow(); } if (u > AIM + .75f) { strikeT = 0; struck = false; strikes++; }
    }
    /** Down it comes. A line above her stops it, and what is finished of the frame can't be wiped at all. */
    private void blow() {
        strikeY = floor(strikeX); Path roof = null; for (Path p : paths) if (p.kind == Path.LINE && !p.dead && !p.live) for (float d = -1; d <= 1; d += .5f) { float at = p.cross(strikeX + d, 14, strikeX + d, floor(strikeX), false); if (at >= 0 && p.py(at) > strikeY + .3f) { strikeY = p.py(at); roof = p; } }
        if (roof != null) { say(BONK, strikeX, strikeY, 1); if (!roof.mine) cut(roof, strikeX, strikeY, 1.6f, 2, null); } else { say(STOMP, strikeX, strikeY, 1); for (int i = paths.size() - 1; i >= 0; i--) { Path p = paths.get(i); if (p.kind == Path.LINE && !p.dead && !p.mine && !p.live) cut(p, strikeX, p.py(p.nearest(strikeX, strikeY + 1)), 1.4f, 2, null); } }
        shake = .8f; if (Math.abs(girl.x - strikeX) < 1.6f && girl.y > strikeY - 1.2f) girl.hit(strikeX, girl.y, 1.5f);
        for (Dots d : dots) if (!d.done) { float lost = 0; for (int i = 0; i < d.hit.length; i++) if (d.hit[i] && Math.abs(d.p[i * 2] - strikeX) < 1.6f && d.p[i * 2 + 1] > strikeY - .4f) { d.hit[i] = false; d.left++; lost += d.cost / d.hit.length; } if (lost > 0) { spent -= lost; scatter(strikeX, Math.max(strikeY, 1), lost, d.col, 3); } }
    }
    public Dots dotAt(float x, float y, float r) { for (Dots d : dots) if (!d.done && shown(d)) for (int i = 0; i < d.hit.length; i++) if (Math.hypot(d.p[i * 2] - x, d.p[i * 2 + 1] - y) < r) return d; return null; }
    public boolean trace; private float traced;
    public void drawStart(float x, float y) { now = null; along = 0; wrong = false; lx = x; ly = y; trace = false; traced = 0; if (hair[col] < .3f) for (int c = 0; c < 4; c++) if (may[c] && hair[c] > .3f && hair[col] < .3f) col = c; if (hair[col] < .05f) { say(EMPTY, x, y, 1); return; } now = new Path(Path.LINE, col); now.live = true; now.add(x, y); add(now); auto = Math.hypot(x - girl.x, y - girl.y) < 1.1f; }
    private boolean auto; private int along;
    /** A stroke that follows a line of the same colour was probably meant to rub it out. */
    private boolean follows(float x, float y) { for (Path p : paths) if (p != now && p.kind == Path.LINE && !p.dead && !p.mine && p.col == now.col) { p.nearest(x, y); if (p.near < .34f) return ++along > (auto ? 11 : 7); } along = 0; return false; }
    /** So was one that begins at a creature. */
    private boolean beast(float x, float y) { for (Foe f : foes) if (!(f instanceof Great && ((Great) f).dizzy <= 0) && f.touch(x, y, .2f) >= 0) return true; return false; }
    /** Is there something here for the cloth? */
    public boolean grabs(float x, float y) { return meant(x, y) == 1; }
    /** Is a creature or a line here that could be rubbed? Not the line she stands on. */
    public boolean rubs(float x, float y) { for (Foe f : foes) if (!(f instanceof Great && ((Great) f).dizzy <= 0) && f.touch(x, y, .3f) >= 0) return true; if (Math.hypot(x - girl.x, y - girl.y - .8f) < 1.2f) return false; for (Path p : paths) if (p.kind == Path.LINE && !p.dead && !p.mine && !p.live && p != girl.path) { p.nearest(x, y); if (p.near < .4f) return true; } return false; }
    /** Is this on the body of a great one that is still up? */
    public boolean onGreat(float x, float y) { for (Foe f : foes) if (f instanceof Great && f.mode < Great.DOWN) for (int i = 0; i < f.rig.p.length; i++) if (f.rig.left[i] > 0 && f.rig.on(i, x, y, .3f)) return true; return false; }
    private boolean ghost(float x, float y) { for (Foe f : foes) if (f.ghostAt(x, y) >= 0) return true; return false; }
    /** Takes the stroke back that is being drawn: it was only a tap that slipped. */
    public void undraw() { if (now == null) return; Path p = now; now = null; p.live = false; p.dead = true; hair[p.col] += p.len(); used -= p.len(); settle(p.x[0], p.y[0]); change++; }
    /** Is there a dot here that chalk could join? */
    public boolean dotted(float x, float y) { return dotAt(x, y, .55f) != null || ghost(x, y); }
    /** Set when a stroke of chalk goes over something that only the cloth can take away. */
    public boolean wrong; /** How far the cloth has gone in this stroke without finding anything. */ public float vain; /** This stroke of the cloth took something away altogether. */ public boolean finished, wiped; private boolean beastly;
    /** On with the line. The chalk comes out of her hair as it goes. */
    public void drawTo(float x, float y) {
        if (now == null || now.dead) return; float d = (float) Math.hypot(x - lx, y - ly); if (d < .18f) return; int k = (int) (d / .18f); float step = d / k; for (int i = 1; i <= k; i++) { float a = lx + (x - lx) * i / k, b = ly + (y - ly) * i / k; if (hair[now.col] < step + .03f) { say(EMPTY, a, b, 1); drawEnd(); return; } int n = now.n; float before = now.len();
            // A little ironing, so that a shaky finger still leaves a clean line.
            if (n > 2) { now.x[n - 1] += ((now.x[n - 2] + a) / 2 - now.x[n - 1]) * .5f; now.y[n - 1] += ((now.y[n - 2] + b) / 2 - now.y[n - 1]) * .5f; re(now, n - 1); } now.add(a, b); hair[now.col] -= now.len() - before; used += now.len() - before; if (now.len() < 3 && (dotAt(a, b, .45f) != null || ghost(a, b))) { Path p = now; now = null; p.live = false; p.dead = true; hair[p.col] += p.len(); used -= p.len(); change++; traceStart(a, b); traceTo(x, y); return; } if (follows(a, b) || now.len() < 1.8f && beast(a, b)) wrong = true;
            say(SCRATCH, a, b, step); } lx = x; ly = y; change++; }
    private static void re(Path p, int from) { for (int i = Math.max(1, from); i < p.n; i++) p.s[i] = p.s[i - 1] + (float) Math.hypot(p.x[i] - p.x[i - 1], p.y[i] - p.y[i - 1]); }
    public void drawEnd() { if (now == null) return; Path p = now; now = null; p.live = false; if (p.len() < .5f) { fly(p.x[0], p.y[0], p.len(), p.col); p.dead = true; settle(p.x[0], p.y[0]); } change++; }
    public void rubStart(float x, float y) { rubbing = true; spentStroke = false; lx = x; ly = y; rubbed = vain = 0; finished = wiped = beastly = false; rubTo(x, y); }
    public void rubTo(float x, float y) {
        if (spentStroke) return;
        float d = (float) Math.hypot(x - lx, y - ly); int k = Math.max(1, (int) (d / .2f)); for (int i = 1; i <= k; i++) { float a = lx + (x - lx) * i / k, b = ly + (y - ly) * i / k; rubAt(a, b, d / k); } lx = x; ly = y; }
    private void rubAt(float x, float y, float d) {
        boolean any = false, tough = false; for (int i = foes.size() - 1; i >= 0; i--) { Foe f = foes.get(i); if (f.rub(x, y, d)) { any = beastly = true; if (f.gone) finished = true; tough = f instanceof Great && f.mode != Great.DOWN && ((Great) f).dizzy <= 0; break; } }
        // a stroke that is about a creature leaves the line under it alone
        if (!any && !beastly) for (int i = paths.size() - 1; i >= 0; i--) { Path p = paths.get(i); if (p.kind == Path.LINE && !p.dead && !p.live && !p.mine && cut(p, x, y, RUB, 0, null)) any = finished = true; }
        for (Crumb c : crumbs) if (!c.flies && c.t > .3f && Math.hypot(c.x - x, c.y - y) < .8f) { c.flies = true; c.fx = c.x; c.fy = c.y; c.ft = 0; any = true; }
        wiped |= any && !tough; if (any) say(RUBBED, x, y, d); if (any && !tough) vain = -99; else vain += d; }
    public void rubEnd() { rubbing = false; settle(lx, ly); }
    /** Takes the part of a line within r of a place away. how: 0 into the hair, 1 lost to a creature, 2 falls as crumbs. */
    public boolean cut(Path p, float x, float y, float r, int how, Foe who) {
        p.nearest(x, y); if (p.near >= r || p.mine) return false; boolean in = false; float lost = 0; List<Path> parts = new ArrayList<Path>(); Path q = null; int m = p.n;
        for (int i = 0; i + 1 < m; i++) { float ax = p.x[i], ay = p.y[i], bx = p.x[i + 1], by = p.y[i + 1], mx = (ax + bx) / 2, my = (ay + by) / 2; boolean out = Math.hypot(mx - x, my - y) >= r; if (out) { if (q == null) { q = new Path(Path.LINE, p.col); q.add(ax, ay); q.born = p.born; } q.add(bx, by); } else { in = true; lost += p.s[i + 1] - p.s[i]; if (q != null) { parts.add(q); q = null; } } } if (q != null) parts.add(q); if (!in) return false;
        p.dead = true; for (Path k : parts) if (k.len() < .35f) lost += k.len(); else { float born = k.born; add(k); k.born = born; } change++; if (how == 0) fly(x, y, lost, p.col); else if (how == 1) who.held[p.col] += lost; else scatter(x, y, lost, p.col, 3); return true; }
    /** Draws over dots: hair turns into the thing itself. */
    public void traceTo(float x, float y) {
        float d = (float) Math.hypot(x - lx, y - ly); int k = Math.max(1, (int) (d / .2f)); for (int i = 1; i <= k; i++) { float a = lx + (x - lx) * i / k, b = ly + (y - ly) * i / k; for (Dots t : dots) if (!t.done && shown(t)) for (int j = 0; j < t.hit.length; j++) if (!t.hit[j] && Math.hypot(t.p[j * 2] - a, t.p[j * 2 + 1] - b) < .8f) { float c = t.cost / t.hit.length; int w = t.col; if (hair[w] < c && w == 0) for (int q = 1; q < 4; q++) if (hair[q] >= c) w = q; if (hair[w] < c) { say(EMPTY, a, b, 1); continue; } hair[w] -= c; spent += c; t.hit[j] = true; t.left--; say(DOT, t.p[j * 2], t.p[j * 2 + 1], 1 - t.left / (float) t.hit.length); if (t.left == 0) finish(t); }
            for (Foe f : foes) f.trace(a, b, d / k); } lx = x; ly = y; }
    public void traceStart(float x, float y) { trace = true; lx = x; ly = y; traceTo(x, y); }
    private void finish(Dots t) { t.done = true; t.made.mine = true; add(t.made); say(GATE, t.p[0], t.p[1], 1); boolean all = true; for (Dots o : dots) if (o.id.equals(t.id) && !o.done) all = false; if (all) for (Gate g : gates) if (g.id.equals(t.id)) g.opened = true; change++; }
    public void go(float x, float y) { if (!lv.boss && (Math.abs(x - lv.ex) < 1.7f || x > lv.ex && lv.ex > lv.len - 6) && y > lv.ey - .8f && y < lv.ey + 3.4f) { x = lv.ex; y = lv.ey + .3f; } girl.go(x, y); }

    // ---- time
    public void step() {
        time += DT; steps++; if (shake > 0) shake = Math.max(0, shake - DT * 2.5f); boolean gone = false;
        for (Path p : paths) { if (p.dead) { gone = true; continue; } if (p.ring > 0) p.ring = Math.max(0, p.ring - DT); if (p.kind == Path.MOVER) { float a = (time + p.at) * 6.2831853f / p.every, X = p.hx + p.ax * (float) Math.sin(a), Y = p.hy + p.ay * (float) Math.sin(a); p.vx = (X - p.x[0]) / DT; p.vy = (Y - p.y[0]) / DT; p.shift(X - p.x[0], Y - p.y[0]); } else if (p.kind == Path.NOTE) { float Y = p.y[0] + (p.trod ? -1.15f : 1.2f) * DT; Y = Math.max(p.hy - p.sink, Math.min(p.hy, Y)); p.vy = (Y - p.y[0]) / DT; p.shift(0, Y - p.y[0]); if (p.trod && Y <= p.hy - p.sink + .01f) { p.low += DT; p.ring = .3f; if (p.low > .6f) { p.low = 0; if (girl.path == p) girl.drop(); } } else p.low = 0; p.trod = false; } }
        if (gone) for (int i = paths.size() - 1; i >= 0; i--) if (paths.get(i).dead) paths.remove(i);
        for (Gate g : gates) if (g.opened && g.open < 1) g.open = Math.min(1, g.open + DT * 1.4f);
        girl.step(); for (int i = 0; i < foes.size(); i++) { Foe f = foes.get(i); if (f.asleep) { f.bob += DT; f.pose(); } else f.step(); } for (int i = foes.size() - 1; i >= 0; i--) if (foes.get(i).gone) { Foe f = foes.remove(i); for (int c = 0; c < 4; c++) if (f.held[c] > 0) fly(f.x, f.y + .8f, f.held[c], c); settle(f.x, f.y + .8f); }
        for (int i = crumbs.size() - 1; i >= 0; i--) crumb(i);
        for (int i = shots.size() - 1; i >= 0; i--) { Shot q = shots.get(i); shot(q); if (q.gone) shots.remove(i); }
        for (int i = waves.size() - 1; i >= 0; i--) { float[] v = waves.get(i); float d = (time - v[2]) * 9; if (d > 10) { waves.remove(i); continue; } if (d > 1 && Math.abs(v[0] + v[1] * d - girl.x) < .45f && girl.path != null && girl.path.kind != Path.LINE) girl.hit(v[0], girl.y, 1); }
        if (helper != null) helper.step();
        for (Green g : greens) if (!g.got) { if ((Math.hypot(g.x - girl.x, g.y - girl.y - 1.1f) < 1.05f || Math.hypot(g.x - girl.x, g.y - girl.y - 1.9f) < .7f + Math.min(.25f, hair() * .012f)) && girl.dead <= 0) { g.got = true; g.t = time; g.since = mark; found++; say(GREEN, g.x, g.y, found); } }
        for (int i = mark + 1; i < marks.size(); i++) { float[] m = marks.get(i); if (Math.abs(girl.x - m[0]) < .8f && Math.abs(girl.y - m[1]) < 2.4f && girl.path != null) { mark = i; say(MARK, m[0], m[1], 1); } }
        if (lv.chase > 0 && girl.moved && !done) { float v = lv.chase; if (girl.x - wipe > 15) v *= 1.7f; wipe += v * DT; if (steps % 12 == 0) for (int i = paths.size() - 1; i >= 0; i--) { Path p = paths.get(i); if (p.kind == Path.LINE && !p.dead && !p.live && !p.mine && p != girl.path) { float lo = Math.min(p.x[0], p.x[p.n - 1]); if (lo < wipe - .5f) cut(p, p.x[0] < p.x[p.n - 1] ? p.x[0] : p.x[p.n - 1], p.x[0] < p.x[p.n - 1] ? p.y[0] : p.y[p.n - 1], .8f, 0, null); } } if (girl.x - .3f < wipe && girl.dead <= 0) girl.wiped(); }
        if (striking()) strike();
        // What lies far behind comes back by itself, so that nobody has to walk back for it.
        if (steps % 30 == 0) for (int i = paths.size() - 1; i >= 0; i--) { Path p = paths.get(i); if (p.kind == Path.LINE && !p.dead && !p.live && !p.mine && p != girl.path && p.born > 0 && p.nearest(girl.x, girl.y) >= 0 && p.near > 12.5f) { p.dead = true; change++; fly(p.px(p.len() / 2), p.py(p.len() / 2), p.len(), p.col); settle(p.px(p.len() / 2), p.py(p.len() / 2)); } }
        if (!done && girl.dead <= 0 && Math.abs(girl.x - lv.ex) < .7f && Math.abs(girl.y - lv.ey) < 1.6f && !lv.boss && !locked() || !done && lv.boss && beaten() && (rest += DT) > 3.2f) { done = true; if (!lv.boss) girl.go(lv.ex, lv.ey); say(EXIT, girl.x, girl.y, 1); } }
    private void shot(Shot q) { q.t += DT; float ox = q.x, oy = q.y; if (q.kind == 1) q.vy -= G * .5f * DT; q.x += q.vx * DT; q.y += q.vy * DT; if (q.t > 6 || q.y < -4) { q.gone = true; return; }
        for (Path p : paths) if (p.kind == Path.LINE && !p.dead) { float at = p.cross(ox, oy, q.x, q.y, false); if (at < 0) continue; if (p.col == Path.PINK && !q.back && q.kind == 0) { p.ring = .4f; q.back = true; float d = (float) Math.hypot(q.from.x - q.x, q.from.y + 2 - q.y); q.vx = (q.from.x - q.x) / d * 11; q.vy = (q.from.y + 2 - q.y) / d * 11; say(SPR, q.x, q.y, .8f); } else if (!q.back) { q.gone = true; say(BONK, q.x, q.y, .3f); } return; }
        if (q.back) { if (Math.hypot(q.from.x - q.x, q.from.y + 2 - q.y) < 1.8f) { q.gone = true; if (q.from instanceof Great.Piano) ((Great.Piano) q.from).struck(); } } else { if (solid(q.x, q.y)) { q.gone = true; say(BONK, q.x, q.y, .3f); } else if (Math.hypot(girl.x - q.x, girl.y + 1 - q.y) < .95f) { if (girl.hit(q.x, q.y, .8f)) q.gone = true; } } }
    /** A friend who was drawn whole again comes when called, once in every level. */
    public Helper helper; public boolean called; private int came;
    /** Against the eraser each friend may come once, one after another. */
    public boolean ready(int who) { return lv.strike > 0 ? (came >> who & 1) == 0 && (helper == null || helper.gone) : !called; }
    public void call(int who) { if (!ready(who) || girl.dead > 0 || done) return; called = true; came |= 1 << who; helper = new Helper(this, who); say(CALL, girl.x, girl.y, who); }
    public boolean locked() { for (Dots d : dots) if (d.id.equals(lv.lock) && !d.done) return true; return false; }
    private float rest; public boolean beaten() { for (Foe f : foes) if (f instanceof Great && !((Great) f).settled) return false; return true; }
    private void crumb(int i) { Crumb c = crumbs.get(i); c.t += DT; if (c.flies) { c.ft += DT; float u = Math.min(1, c.ft / .34f), e = u * u * (3 - 2 * u), hx = girl.x - .5f * girl.face, hy = girl.y + 1.75f; c.x = c.fx + (hx - c.fx) * e + (float) Math.sin(u * 3.14f) * (c.r - .5f) * 1.6f; c.y = c.fy + (hy - c.fy) * e + (float) Math.sin(u * 3.14f) * (.6f + c.r); if (u >= 1) { hair[c.col] += c.n; may[c.col] = true; say(GOT, hx, hy, c.n); crumbs.remove(i); } return; }
        if (!c.rest) { float oy = c.y; c.vy -= G * .7f * DT; c.x += c.vx * DT; c.y += c.vy * DT; if (c.vy < 0) { float f = -99; for (Path p : paths) if (p.walk() && p.kind != Path.LINE) { float at = p.cross(c.x, oy, c.x, c.y - .12f, true); if (at >= 0) f = Math.max(f, p.py(at) + .12f); } if (f > -99) { c.y = f; if (c.vy < -3) { c.vy *= -.4f; c.vx *= .6f; } else { c.rest = true; c.vx = 0; } } } if (solid(c.x + Math.signum(c.vx) * .1f, c.y + .1f)) c.vx = -c.vx * .5f; if (c.y < -4) { c.flies = true; c.fx = c.x; c.fy = c.y; c.ft = 0; } }
        if (c.t > .5f && girl.dead <= 0 && Math.hypot(c.x - girl.x, c.y - girl.y - 1) < 1.5f) { c.flies = true; c.fx = c.x; c.fy = c.y; c.ft = .1f; } }
}
