package rule.game;

import static rule.sim.Rules.*;
import rule.gfx.Gl;
import rule.gfx.Look;
import rule.gfx.Loom;
import rule.sim.World;

/** The world as cord: ground, ropes around peoples' land and along the water, and roads. A tile is T units wide. */
public final class Field {
    public static final int T = 120;
    private static final int G = 6;
    private final Gl gl;
    public World w;
    public final int who, mw, mh;
    public final int[] country;
    /** How far each tile is woven, 0 to 1. */
    public final float[] shown;
    private final int[] tiles;
    private final float[] field;
    private int tilesAt = -1, fieldAt = -1;
    /** Ropes: banks, borders, roads; each border also how much of it is wound. */
    private int[] banks, borders, roads;
    private boolean ground = true, edge = true, road = true;
    public final float[] wound;
    private final int[] size;
    private int laps;
    public final float[] pluck = {0, 0, 9, 0};
    /** Everything on view, at the end of a game. */
    public boolean open;
    public int[] beam = Worlds.BEAM[0];

    public Field(Gl gl, World w, int who, int country) {
        this.gl = gl; this.w = w; this.who = who; mw = w.w; mh = w.h;
        this.country = Look.LAND[country];
        shown = new float[mw * mh];
        for (int i = 0; i < shown.length; i++) shown[i] = w.p[who].seen[i] ? 1 : 0;
        tiles = new int[mw * mh];
        field = new float[mw * G * mh * G];
        wound = new float[w.players];
        size = new int[w.players];
        java.util.Arrays.fill(wound, 1);
        for (int o = 0; o < w.players; o++) size[o] = area(o);
    }

    public void close() { if (tilesAt >= 0) { gl.deleteTexture(tilesAt); gl.deleteTexture(fieldAt); } if (banks != null) { gl.forget(banks[0]); gl.forget(borders[0]); gl.forget(roads[0]); } tilesAt = -1; banks = null; }

    public boolean seen(int i) { return open || w.p[who].seen[i]; }
    public int team(int o) { return w.p[o].people; }
    private int area(int o) { int n = 0; for (int i = 0; i < mw * mh; i++) if (w.owner(i) == o && seen(i)) n++; return n; }

    /** Something in the world has changed. */
    public void stale() { ground = edge = road = true; }
    public void staleGround() { ground = true; }
    /** Something touches the bare strings. */
    public void pluck(float x, float y, float how) { pluck[0] = x / T; pluck[1] = y / T; pluck[2] = 0; pluck[3] = how; }

    public void frame(float dt) {
        pluck[2] = Math.min(9, pluck[2] + dt);
        for (int o = 0; o < wound.length; o++) if (wound[o] < 1) { wound[o] = Math.min(1, wound[o] + dt / 0.9f); edge = true; }
    }

    private int kind(int i) { return i < 0 || shown[i] <= 0 ? 0 : w.land[i] == WATER || w.land[i] == DEEP ? 3 : w.owner(i) >= 0 ? 2 : 1; }
    private int colour(int i, int kind) {
        if (kind == 0) return 0;
        if (kind == 3) return w.land[i] == DEEP ? Look.mix(country[4], country[5], 0.6f) : country[4];
        if (kind == 2) { int c = Look.TEAM[team(w.owner(i))][4]; return w.land[i] == SAND ? Look.mix(c, country[2], 0.28f) : c; }
        return w.land[i] == SAND ? country[2] : w.land[i] == FOREST ? Look.mix(country[0], 0x4C7A56, 0.16f) : w.land[i] == HILL ? Look.mix(country[0], 0x9A8A8C, 0.20f) : country[0];
    }
    private int region(int i) { int k = kind(i); return k == 3 ? 3 : k == 2 ? 10 + w.owner(i) : k; }

    private void weave() {
        int n = mw * mh;
        int[] reg = new int[n];
        for (int i = 0; i < n; i++) {
            int k = kind(i);
            reg[i] = region(i);
            tiles[i] = k == 0 ? 0 : colour(i, k) | (k == 1 ? 0 : k == 2 ? 64 : 128) + Math.max(1, Math.round(Math.min(1, shown[i]) * 63)) << 24;
        }
        gl.renew(tilesAt, mw, 0, mh, tiles);
        // How far every point is from other stuff: first which region it lies in, with round corners, then outwards from the edges.
        int gw = mw * G, gh = mh * G;
        int[] r = new int[gw * gh];
        for (int y = 0; y < gh; y++) for (int x = 0; x < gw; x++) {
            int tx = x / G, ty = y / G, t = reg[ty * mw + tx];
            float fx = (x % G + 0.5f) / G - 0.5f, fy = (y % G + 0.5f) / G - 0.5f, dx = Math.abs(fx) - 0.28f, dy = Math.abs(fy) - 0.28f;
            if (dx > 0 && dy > 0 && dx * dx + dy * dy > 0.0484f) {
                int ax = tx + (fx > 0 ? 1 : -1), by = ty + (fy > 0 ? 1 : -1), a = ax < 0 || ax >= mw ? 0 : reg[ty * mw + ax], b = by < 0 || by >= mh ? 0 : reg[by * mw + tx];
                if (a != t && b != t) t = b != 0 ? b : a;
            }
            r[y * gw + x] = t;
        }
        int[] sx = new int[gw * gh], sy = new int[gw * gh];
        for (int i = 0; i < r.length; i++) {
            int x = i % gw, y = i / gw;
            boolean e = x == 0 || y == 0 || x == gw - 1 || y == gh - 1 || r[i - 1] != r[i] || r[i + 1] != r[i] || r[i - gw] != r[i] || r[i + gw] != r[i];
            sx[i] = e ? 0 : 999; sy[i] = e ? 0 : 999;
        }
        for (int y = 0; y < gh; y++) {
            for (int x = 0; x < gw; x++) { pass(sx, sy, r, gw, gh, x, y, -1, 0); pass(sx, sy, r, gw, gh, x, y, 0, -1); pass(sx, sy, r, gw, gh, x, y, -1, -1); pass(sx, sy, r, gw, gh, x, y, 1, -1); }
            for (int x = gw - 1; x >= 0; x--) pass(sx, sy, r, gw, gh, x, y, 1, 0);
        }
        for (int y = gh - 1; y >= 0; y--) {
            for (int x = gw - 1; x >= 0; x--) { pass(sx, sy, r, gw, gh, x, y, 1, 0); pass(sx, sy, r, gw, gh, x, y, 0, 1); pass(sx, sy, r, gw, gh, x, y, 1, 1); pass(sx, sy, r, gw, gh, x, y, -1, 1); }
            for (int x = 0; x < gw; x++) pass(sx, sy, r, gw, gh, x, y, -1, 0);
        }
        for (int i = 0; i < field.length; i++) field[i] = Math.min(4, ((float) Math.sqrt(sx[i] * sx[i] + sy[i] * sy[i]) + 0.5f) / G);
        gl.renewField(fieldAt, gw, gh, field);
    }
    private static void pass(int[] sx, int[] sy, int[] r, int gw, int gh, int x, int y, int dx, int dy) {
        int a = x + dx, b = y + dy;
        if (a < 0 || b < 0 || a >= gw || b >= gh) return;
        int i = y * gw + x, j = b * gw + a;
        if (r[i] != r[j]) return;
        int nx = sx[j] - dx, ny = sy[j] - dy;
        if (nx * nx + ny * ny < sx[i] * sx[i] + sy[i] * sy[i]) { sx[i] = nx; sy[i] = ny; }
    }

    // ---- Ropes along edges ---------------------------------------------------------------------------------------------------------------------------------

    private boolean in(int x, int y, int what) { if (x < 0 || y < 0 || x >= mw || y >= mh) return false; int i = y * mw + x; return shown[i] >= 1 && (what == -1 ? w.wet(i) : w.owner(i) == what); }
    /** An edge towards what is still bare gets no rope. */
    private boolean bare(int x, int y) { return x < 0 || y < 0 || x >= mw || y >= mh ? false : shown[y * mw + x] < 1; }
    private static final int[] EX = {1, 0, -1, 0}, EY = {0, 1, 0, -1};
    private float[] px = new float[4096], py = new float[4096];

    /** Walks around everything of one kind and lays a rope along it. */
    private void edges(Loom loom, int what, float inset, float thick, int a, int b, float part) {
        int vw = mw + 1;
        boolean[] out = new boolean[vw * (mh + 1) * 4], blank = new boolean[out.length];
        for (int y = 0; y < mh; y++) for (int x = 0; x < mw; x++) if (in(x, y, what)) {
            if (!in(x, y - 1, what)) { out[(y * vw + x) * 4] = true; blank[(y * vw + x) * 4] = what < 0 && (bare(x, y - 1) || y == 0); }
            if (!in(x + 1, y, what)) { out[(y * vw + x + 1) * 4 + 1] = true; blank[(y * vw + x + 1) * 4 + 1] = what < 0 && (bare(x + 1, y) || x == mw - 1); }
            if (!in(x, y + 1, what)) { out[((y + 1) * vw + x + 1) * 4 + 2] = true; blank[((y + 1) * vw + x + 1) * 4 + 2] = what < 0 && (bare(x, y + 1) || y == mh - 1); }
            if (!in(x - 1, y, what)) { out[((y + 1) * vw + x) * 4 + 3] = true; blank[((y + 1) * vw + x) * 4 + 3] = what < 0 && (bare(x - 1, y) || x == 0); }
        }
        boolean[] used = new boolean[out.length];
        for (int pass = 0; pass < 2; pass++) for (int e = 0; e < out.length; e++) {
            if (!out[e] || used[e] || blank[e]) continue;
            // Open ropes begin where the rope before them is missing; what is left afterwards are rings.
            int before = previous(out, e, vw);
            if (pass == 0 && (before < 0 || !blank[before])) continue;
            int n = 0, at = e;
            boolean ring = false;
            int v = e / 4, d = e % 4;
            float nx = -EY[d] * inset, ny = EX[d] * inset;
            if (pass == 0) { px[n] = (v % vw + nx) * T; py[n++] = (v / vw + ny) * T; }
            else { px[n] = (v % vw + 0.5f * EX[d] + nx) * T; py[n++] = (v / vw + 0.5f * EY[d] + ny) * T; }
            while (true) {
                used[at] = true;
                d = at % 4; v = at / 4;
                int ex = v % vw + EX[d], ey = v / vw + EY[d], next = -1;
                for (int k : new int[]{1, 0, 3}) { int c = (ey * vw + ex) * 4 + (d + k) % 4; if (out[c]) { next = c; break; } }
                nx = -EY[d] * inset; ny = EX[d] * inset;
                if (next < 0 || blank[next]) { px[n] = (ex + nx) * T; py[n++] = (ey + ny) * T; break; }
                int d2 = next % 4;
                if (d2 != d) {
                    boolean right = d2 == (d + 1) % 4;
                    float cx = ex + nx - EY[d2] * inset, cy = ey + ny + EX[d2] * inset, rad = right ? 0.22f - inset : 0.22f + inset;
                    for (int k = 0; k <= 5; k++) { double q = k / 5.0 * Math.PI / 2; float s = rad * (1 - (float) Math.sin(q)), c = rad * (1 - (float) Math.cos(q)); px[n] = (cx - EX[d] * s + EX[d2] * c) * T; py[n++] = (cy - EY[d] * s + EY[d2] * c) * T; }
                }
                if (n > px.length - 16) { px = java.util.Arrays.copyOf(px, n * 2); py = java.util.Arrays.copyOf(py, n * 2); }
                if (used[next]) { ring = true; break; }
                at = next;
            }
            if (ring) { px[n] = px[0]; py[n++] = py[0]; }
            if (part < 1) n = Math.max(2, Math.round(n * part));
            loom.cord(px, py, n, thick, a, b, 1, 0.38f);
        }
    }
    private static int previous(boolean[] out, int e, int vw) {
        int v = e / 4, d = e % 4;
        for (int k : new int[]{3, 0, 1}) { int p = (d + k) % 4, x = v % vw - EX[p], y = v / vw - EY[p]; if (x < 0 || y < 0 || x >= vw) continue; int c = (y * vw + x) * 4 + p; if (c < out.length && out[c]) return c; }
        return -1;
    }

    private void roads(Loom loom) {
        for (int i = 0; i < mw * mh; i++) {
            if (!w.road[i] && w.townAt(i) < 0 || shown[i] < 1) continue;
            int links = 0;
            for (int d = 0; d < 8; d++) {
                int j = w.next(i, d);
                if (j < 0 || shown[j] < 1 || !w.road[j] && !(w.townAt(j) >= 0 && w.road[i])) continue;
                if (!w.road[i] && w.townAt(i) >= 0 && !w.road[j]) continue;
                links++;
                if (d >= 4) { int a = w.y(i) * mw + w.x(j), b = w.y(j) * mw + w.x(i); if (w.road[a] || w.road[b] || w.townAt(a) >= 0 || w.townAt(b) >= 0) continue; }
                if (j < i) continue;
                loom.line((w.x(i) + 0.5f) * T, (w.y(i) + 0.62f) * T, (w.x(j) + 0.5f) * T, (w.y(j) + 0.62f) * T, 13, 0xEBD3A0, 0xC39A62, 1, 0.36f);
            }
            if (links == 0 && w.road[i]) loom.line((w.x(i) + 0.3f) * T, (w.y(i) + 0.62f) * T, (w.x(i) + 0.7f) * T, (w.y(i) + 0.62f) * T, 13, 0xEBD3A0, 0xC39A62, 1, 0.36f);
        }
    }

    /** Draws ground and ropes; the loom's view is in units. */
    public void draw(Loom loom, float time, float light) {
        if (tilesAt < 0) { tilesAt = gl.texture(mw, mh, null, false); fieldAt = gl.field(mw * G, mh * G); stale(); }
        if (ground) {
            ground = false;
            weave();
            for (int o = 0; o < w.players; o++) { int n = area(o); if (n != size[o]) { if (n > size[o]) wound[o] = 0.02f; size[o] = n; edge = true; } }
        }
        if (edge) {
            edge = false;
            loom.start(); edges(loom, -1, 0.0f, 8, country[3], Look.mix(country[3], 0xB89A70, 0.45f), 1); banks = loom.keep(banks);
            loom.start(); for (int o = 0; o < w.players; o++) if (size[o] > 0) edges(loom, o, 0.052f, 12.5f, Look.TEAM[team(o)][0], Look.TEAM[team(o)][1], wound[o]); borders = loom.keep(borders);
        }
        if (road) { road = false; loom.start(); roads(loom); roads = loom.keep(roads); }
        loom.ground(tilesAt, fieldAt, mw, mh, T, time, country[6], Look.mix(country[6], 0x9CC8D0, 0.42f), light, pluck);
        loom.kept(banks);
        loom.kept(borders);
        loom.kept(roads);
        frame(loom);
    }
    /** The beams of the loom that everything hangs in. */
    private void frame(Loom loom) {
        float x1 = mw * T, y1 = mh * T, o = 34;
        for (int s = 0; s < 2; s++) { float x = s == 0 ? -o : x1 + o; loom.line(x, -o - 30, x, y1 + o + 30, 30, beam[0], beam[1], 1, 0.4f); }
        for (int s = 0; s < 2; s++) { float y = s == 0 ? -o : y1 + o; loom.line(-o - 34, y, x1 + o + 34, y, 34, beam[2], beam[3], 1, 0.4f); }
    }
}
