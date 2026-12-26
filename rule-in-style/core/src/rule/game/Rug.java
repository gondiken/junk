package rule.game;

import java.util.ArrayList;
import rule.gfx.Cloth;
import rule.gfx.Look;
import rule.gfx.Motifs;
import rule.sim.World;

/**
 * The carpet of one world as knots. The land and everything built on it is kept and only tied again where something changed; soldiers
 * and marks are laid over it each time.
 */
public final class Rug {
    /** Knots along a tile, and the woven border around the land. */
    public static final int T = 36, SIDE = 26, END = 22;
    public final Cloth land, view;
    public final Motifs m;
    public final int me, country;
    public World w;
    /** Which tiles have to be tied again, and how far each has been revealed (0 bare, 1 whole). */
    private final boolean[] stale;
    public final float[] shown;
    private boolean border = true;
    /** Rows of the border that are finished, and what happened in each: a small picture and whose it is. */
    public float rows;
    /** Shows everything, for the finished carpet. */
    public boolean open;
    /** Which dyes the border is woven in. */
    public int dye;

    public Rug(World w, int me, int country, Motifs m) {
        this.w = w; this.me = me; this.country = country; this.m = m;
        land = new Cloth(w.w * T + 2 * SIDE, w.h * T + 2 * END);
        view = new Cloth(land.w, land.h);
        stale = new boolean[w.w * w.h];
        shown = new float[stale.length];
        java.util.Arrays.fill(stale, true);
        for (int i = 0; i < shown.length; i++) shown[i] = seen(i) ? 1 : 0;
        rows = w.turn - 1;
    }

    public boolean seen(int i) { return open || w.p[me].seen[i]; }
    public int left(int i) { return SIDE + w.x(i) * T; }
    public int top(int i) { return END + w.y(i) * T; }
    public void stale(int i) { if (i >= 0) stale[i] = true; }
    /** A tile and those around it, whose edges depend on it. */
    public void around(int i) { stale(i); for (int d = 0; d < 8; d++) stale(w.next(i, d)); }
    public void all() { java.util.Arrays.fill(stale, true); border = true; }
    public void border() { border = true; }
    public int team(int who) { return w.p[who].people; }

    /** Ties what has changed. Returns whether anything did. */
    public boolean tie() {
        boolean any = false;
        for (int i = 0; i < stale.length; i++) if (stale[i]) { tile(i); stale[i] = false; any = true; }
        if (border) { edge(); border = false; any = true; }
        land.all();
        return any;
    }

    // ---- One tile -----------------------------------------------------------------------------------------------------------------------

    private int kind(int i) { return i < 0 ? -1 : w.land[i]; }
    private boolean wet(int x, int y) { return x >= 0 && y >= 0 && x < w.w && y < w.h ? w.land[y * w.w + x] == World.WATER : false; }

    private void tile(int i) {
        int x0 = left(i), y0 = top(i), tx = w.x(i), ty = w.y(i);
        Cloth c = land;
        c.clip(x0, y0, T, T);
        int[] g = Look.LAND[country];
        int warp = Cloth.warp(Look.WARP);
        if (shown[i] <= 0) { c.rect(x0, y0, T, T, warp); return; }
        int who = w.owner(i), l = w.land[i];
        int[] team = who < 0 ? null : Look.TEAM[team(who)];
        boolean water = l == World.WATER;
        for (int y = 0; y < T; y++) for (int x = 0; x < T; x++) {
            if (shown[i] < 1 && Cloth.order(x, y, T) >= shown[i]) { c.px(x0 + x, y0 + y, warp); continue; }
            c.px(x0 + x, y0 + y, Cloth.wool(ground(i, tx, ty, x, y, l, team, g, water)));
        }
        if (shown[i] < 1) return;
        if (who >= 0) edges(i, who, x0, y0, team);
        if (w.road[i] || w.townAt(i) >= 0) road(i, x0, y0);
        m.plain();
        thing(i, x0, y0, l, team);
    }

    private int ground(int i, int tx, int ty, int x, int y, int l, int[] team, int[] g, boolean water) {
        // Corners of lakes are cut in steps, so that water never looks like boxes.
        int sx = x < T / 2 ? -1 : 1, sy = y < T / 2 ? -1 : 1, ex = x < T / 2 ? x : T - 1 - x, ey = y < T / 2 ? y : T - 1 - y;
        boolean a = wet(tx + sx, ty), b = wet(tx, ty + sy), d = wet(tx + sx, ty + sy);
        int cut = (ex / 2) * 2 + (ey / 2) * 2;
        boolean w1 = water;
        if (water && !a && !b && cut < 12) w1 = false;
        if (!water && a && b && d && cut < 8) w1 = true;
        // Distance to the shore, for its light line.
        if (w1) {
            boolean shore = water && (!a && ex < 2 && !(b && d && ey < 8) || !b && ey < 2 && !(a && d && ex < 8) || !a && !b && cut < 16 || a && b && !d && cut < 4);
            if (shore) return g[6];
            int gx = tx * T + x, gy = ty * T + y, wave = gy + Math.abs(gx % 12 - 6) / 2 * 1;
            if (wave % 9 == 0) return g[5];
            return g[4];
        }
        if (!water && (a && b && d && cut < 12)) return g[6];
        int gx = tx * T + x, gy = ty * T + y;
        int base = team != null ? team[3] & 0xFFFFFF : l == World.FOREST ? g[2] : l == World.HILL ? g[3] : g[0], fig = team != null ? team[4] & 0xFFFFFF : l == World.FOREST ? Cloth.mix(g[2], g[1], 0.4f) : l == World.HILL ? Cloth.mix(g[3], g[1], 0.4f) : g[1];
        if (team != null && l == World.FOREST) base = Cloth.mix(base, g[2], 0.30f);
        if ((tx + ty & 1) == 0) base = Cloth.mix(base, 0x000000, 0.035f);
        // Small figures in rows, set off by half in every other row: crosses on free land, diamonds on owned land.
        int row = gy / 9, px = (gx + (row & 1) * 6) % 12, py = gy % 9, ax = Math.abs(px - 5), ay = Math.abs(py - 4);
        if (team == null ? ax + ay < 2 && ax * ay == 0 : ax + ay == 2) return fig;
        return base;
    }

    /** The edge of somebody's land: their colour with light stitches. */
    private void edges(int i, int who, int x0, int y0, int[] team) {
        int e = T - 1;
        for (int d = 0; d < 4; d++) {
            int j = w.next(i, d);
            if (j >= 0 && w.owner(j) == who) continue;
            for (int k = 0; k < T; k++) for (int t = 0; t < 3; t++) {
                int x = d == 0 || d == 2 ? k : d == 1 ? e - t : t, y = d == 1 || d == 3 ? k : d == 2 ? e - t : t;
                int col = t == 0 ? team[0] : t == 1 ? (k / 2 % 3 == 0 ? team[2] : team[0]) : team[1];
                land.px(x0 + x, y0 + y, Cloth.wool(col));
            }
        }
    }

    private boolean link(int j, int who) { return j >= 0 && (w.road[j] || w.townAt(j) >= 0) && seen(j); }
    private void road(int i, int x0, int y0) {
        int cx = x0 + T / 2, cy = y0 + T / 2;
        boolean any = false;
        for (int pass = 0; pass < 2; pass++) for (int d = 0; d < 8; d++) {
            int j = w.next(i, d);
            if (!link(j, 0) || !w.road[i] && !w.road[j]) continue;
            // No short cuts across a corner that the road already takes.
            if (d >= 4 && (link(w.next(i, d == 4 || d == 7 ? 0 : 2), 0) || link(w.next(i, d == 4 || d == 5 ? 1 : 3), 0))) continue;
            any = true;
            cord(cx, cy, World.DX[d], World.DY[d], T / 2 + 1, pass);
        }
        if (!any && w.road[i]) { land.rect(cx - 4, cy - 4, 8, 8, Cloth.wool(Look.WALNUT)); land.rect(cx - 3, cy - 3, 6, 6, Cloth.wool(0xE0C690)); }
    }
    private void cord(int cx, int cy, int dx, int dy, int n, int pass) {
        for (int k = 0; k <= n; k++) {
            int x = cx + dx * k, y = cy + dy * k;
            if (pass == 0) land.rect(x - 2, y - 2, 6, 6, Cloth.wool(0x6A4A34));
            else land.rect(x - 1, y - 1, 4, 4, Cloth.wool(k / 3 % 2 == 0 ? 0xF0DEB0 : 0xD4AC6C));
        }
    }

    /** What stands on a tile. */
    private void thing(int i, int x0, int y0, int l, int[] team) {
        int it = w.item[i], v = (w.x(i) * 7 + w.y(i) * 13) % 3, wk = w.work[i], t = w.townAt(i), plan = w.plan[i];
        if (t >= 0) {
            World.Town c = w.towns.get(t);
            m.draw(land, "town" + c.size, x0, y0 - 1, team);
            if (c.wall) m.draw(land, "wall", x0, y0, team);
            return;
        }
        String n = null;
        if (wk >= World.WONDER) n = "wonder" + (wk - World.WONDER);
        else if (wk == World.WORK) n = WORKED[it];
        else if (wk == World.MILL) n = "mill";
        else if (wk == World.BAZAAR) n = "bazaar";
        else if (wk == World.GARDEN) n = "garden";
        else if (wk == World.PLOT) n = "plot";
        else if (it != 0) n = RAW[it];
        else if (l == World.FOREST) n = "forest" + v;
        else if (l == World.HILL) n = "hill" + v;
        if (plan != 0) {
            // Half woven: the finished part from the bottom, the rest bare threads in the shape of the picture.
            String p = picture(plan, it);
            if (p != null) {
                if (n != null && plan != World.WORK && plan != World.TOWN && l != World.FOREST) m.draw(land, n, x0, y0, team);
                float full = w.cost(Math.max(0, w.planOwner(i)), i, plan);
                m.woven = Math.min(0.97f, w.done[i] / full * 0.96f);
                m.holes = true;
                m.draw(land, p, x0, y0, Look.TEAM[team(Math.max(0, w.planOwner(i)))]);
                m.plain();
                return;
            }
        }
        if (n != null) m.draw(land, n, x0, y0, team);
    }
    public static final String[] RAW = {null, "fruit", "sheep", "deer", "fish", "wheat", "stone", "spring", "bale", "book", "friend"},
        WORKED = {null, "orchard", "pasture", "lodge", "nets", "field", "quarry", null, null, null, null},
        SOLDIER = {"walker", "rider", "archer", "shield", "elephant"};
    /** The picture of something that can be woven. */
    public static String picture(int kind, int item) {
        if (kind >= World.UNIT) return SOLDIER[kind - World.UNIT] + "0";
        if (kind >= World.WONDER) return "wonder" + (kind - World.WONDER);
        switch (kind) {
            case World.WORK: return WORKED[item];
            case World.MILL: return "mill";
            case World.BAZAAR: return "bazaar";
            case World.GARDEN: return "garden";
            case World.PLOT: return "plot";
            case World.TOWN: return "town1";
            case World.FEAST: return "feast";
            case World.WALL: return "wall";
            case World.ROAD: return "road";
            default: return null;
        }
    }

    // ---- The border: one row for every turn ---------------------------------------------------------------------------------------------------

    /** Where row r of the border begins, from the top, and its height. */
    public int rowTop(int r) { int h = land.h - 2 * END; return land.h - END - h * (r + 1) / w.rows; }
    private void edge() {
        Cloth c = land;
        c.all();
        int warp = Cloth.warp(Look.WARP), red = Cloth.wool(Worlds.DYE[dye][0]), dark = Cloth.wool(Look.WALNUT), ivory = Cloth.wool(Worlds.DYE[dye][2]), gold = Cloth.wool(Worlds.DYE[dye][1]), blue = Cloth.wool(Worlds.DYE[dye][3]), seam = Cloth.wool(Cloth.mix(Worlds.DYE[dye][0], 0, 0.3f));
        // Fringe and closing bands above and below; the upper one is tied last.
        boolean whole = rows >= w.rows;
        for (int s = 0; s < 2; s++) {
            int y0 = s == 0 ? c.h - END : 0;
            c.rect(0, y0, c.w, END, warp);
            if (s == 1 && !whole) continue;
            int y1 = s == 0 ? y0 : END - 14;
            c.rect(0, y1, c.w, 14, red);
            c.rect(0, s == 0 ? y1 : y1 + 13, c.w, 1, dark);
            for (int x = 0; x < c.w; x++) {
                int k = x % 14, a = Math.abs(k - 7);
                for (int y = 0; y < 10; y++) { int b = Math.abs(y - 5); if (a + b < 5) c.px(x, y1 + 2 + y, a + b < 2 ? blue : a + b == 4 ? ivory : gold); }
            }
            for (int x = 0; x < c.w; x++) for (int y = 14; y < END; y++) {
                int yy = s == 0 ? y0 + y : END - 1 - y;
                if (x % 4 == 3 || y - 14 > 5 + (x / 4 * 7 % 3)) c.px(x, yy, 0);
            }
        }
        for (int r = 0; r < w.rows; r++) {
            int a = rowTop(r), b = r == 0 ? c.h - END : rowTop(r - 1);
            float done = Math.min(1, rows - r);
            for (int s = 0; s < 2; s++) {
                int x0 = s == 0 ? 0 : c.w - SIDE;
                if (done <= 0) { c.rect(x0, a, SIDE, b - a, warp); { int in = s == 0 ? SIDE - 1 : c.w - SIDE; c.rect(in, a, 1, b - a, dark); } continue; }
                for (int y = a; y < b; y++) for (int x = 0; x < SIDE; x++) {
                    if (done < 1 && Cloth.order(x, y - a, b - a) >= done) { c.px(x0 + x, y, warp); continue; }
                    int e = s == 0 ? x : SIDE - 1 - x, k;
                    k = e < 2 ? dark : e < 4 ? ((y / 3 & 1) == 0 ? gold : red) : e == 4 || e == SIDE - 5 ? dark : e >= SIDE - 4 && e < SIDE - 1 ? ((y / 3 & 1) == 0 ? ivory : blue) : e == SIDE - 1 ? dark : red;
                    if (y == a && e > 4 && e < SIDE - 5) k = seam;
                    c.px(x0 + x, y, k);
                }
                if (done >= 1) mark(r, x0 + SIDE / 2, (a + b) / 2, b - a);
            }
        }
        c.all();
    }

    /** What the row remembers: the greatest deed of that turn, in the colour of whoever did it. */
    private void mark(int r, int x, int y, int h) {
        int best = 0, who = -1, what = 0;
        for (int[] d : w.deeds) if (d[1] == r + 1) {
            int v = d[0] == World.N_WONDER ? 5 : d[0] == World.N_TAKEN ? 4 : d[0] == World.N_FOUND ? 3 : d[0] == World.N_GROW ? 2 : d[0] == World.N_LEARNED ? 1 : 0;
            if (d[0] == World.N_OUT) continue;
            // Everybody's deeds count, but one's own are remembered first.
            v = v * 2 + (d[2] == me ? 1 : 0);
            if (!open && d[2] != me && !w.p[me].met[d[2]]) continue;
            if (v > best) { best = v; who = d[2]; what = d[0]; }
        }
        int ivory = Cloth.wool(Look.IVORY);
        if (who < 0) { land.diamond(x, y, 2, Cloth.wool(Look.INDIGO)); land.px(x, y, Cloth.wool(Look.SAFFRON)); return; }
        int k = Look.TEAM[team(who)][0], l = Look.TEAM[team(who)][2], rr = Math.min(5, h / 2 - 1);
        land.diamond(x, y, rr + 1, ivory);
        land.diamond(x, y, rr, k);
        if (what == World.N_WONDER) { land.rect(x - rr, y, 2 * rr + 1, 1, Cloth.wool(Look.SAFFRON)); land.rect(x, y - rr, 1, 2 * rr + 1, Cloth.wool(Look.SAFFRON)); land.diamond(x, y, 2, Cloth.wool(Look.SAFFRON)); }
        else if (what == World.N_FOUND) { land.rect(x - 2, y, 5, 3, ivory); land.rect(x - 1, y - 1, 3, 1, ivory); land.px(x, y - 2, ivory); }
        else if (what == World.N_TAKEN) { land.line(x - 2, y + 2, x + 2, y - 2, 1, ivory); land.line(x - 2, y - 2, x + 2, y + 2, 1, ivory); }
        else if (what == World.N_LEARNED) land.rect(x - 1, y - 1, 3, 3, l);
        else land.diamond(x, y, 2, l);
    }

    // ---- Over the land ------------------------------------------------------------------------------------------------------------------------------

    public void lay() { System.arraycopy(land.a, 0, view.a, 0, land.a.length); view.all(); }

    /** A soldier with its hearts, at a place in knots. */
    public void soldier(World.Unit u, int x, int y, int step, boolean flip, boolean tired, boolean afloat, float woven, int hearts) {
        m.plain();
        int[] team = Look.TEAM[team(u.owner)];
        m.flip = flip;
        if (tired) { m.wash = 0x9A8A72; m.washed = 0.38f; }
        m.woven = woven;
        if (afloat) {
            m.draw(view, SOLDIER[u.kind] + "0", x, y - 6, team);
            m.draw(view, "hull", x, y, team);
        } else m.draw(view, SOLDIER[u.kind] + step, x, y, team);
        m.plain();
        if (woven < 1 || hearts < 0) return;
        int most = u.most(), hx = x + T / 2 - (most * 4 + 1) / 2, hy = y + T - 4;
        view.rect(hx - 1, hy - 1, most * 4 + 1, 5, Cloth.wool(Look.WALNUT));
        for (int k = 0; k < most; k++) view.rect(hx + k * 4, hy, 3, 3, Cloth.wool(k < hearts ? 0xE0483C : 0x7A6A5C));
    }
}
