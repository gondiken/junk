package umber.gfx;

import java.util.Arrays;
import umber.sim.Route;

/**
 * The rock face, painted piece by piece onto square canvases: broad slabs of colour first, then the planes and edges, then the light
 * on them. The same route is always painted the same way. Nothing unfinished is ever shown: pieces are painted ahead of the view, and
 * under them lies the same picture on bigger, coarser canvases, which a finished piece fades in over.
 */
public final class Cliff {
    /** The side of one canvas in metres. */
    public static final float SIZE = 2.6f;
    private final Paint paint;
    private Look look;
    private final Look only;
    private final Route route;
    /** Above this height the rock is only sketched in pale paint. */
    public float paintedTo = 1e9f;
    /** The big wall runs through all the places, one after another. */
    public static final float STRETCH = 18;
    private final int pixels;
    private Piece[] fine, coarse;

    private static final class Piece {
        Paint.Canvas canvas;
        int ix = Integer.MIN_VALUE, iy, next;
        /** How many fine pieces it is wide. */
        final int f;
        long used;
        long[] order;
        /** 0 to 1: how far it has faded in. */
        float shown;
        Piece(int f) { this.f = f; }
        boolean whole() { return ix != Integer.MIN_VALUE && next == order.length; }
    }

    /** Kept is how many fine pieces there are; with coarse ones under them or not. */
    public Cliff(Paint paint, Look look, Route route, int pixels, int kept, boolean under) {
        this.paint = paint;
        this.look = only = look;
        this.route = route;
        this.pixels = pixels;
        fine = new Piece[kept];
        for (int i = 0; i < kept; i++) fine[i] = new Piece(1);
        coarse = new Piece[under ? 6 : 0];
        for (int i = 0; i < coarse.length; i++) coarse[i] = new Piece(COARSE);
    }

    public void free() {
        for (Piece p : fine) if (p.canvas != null) p.canvas.free();
        for (Piece p : coarse) if (p.canvas != null) p.canvas.free();
    }

    // ---- The shape of the rock ---------------------------------------------------------------------------------------

    public static float hash(int x, int y, int s) {
        int h = x * 374761393 + y * 668265263 + s * 1274126177;
        h = (h ^ h >>> 13) * 1274126177;
        h ^= h >>> 16;
        return (h & 0xFFFFFF) / (float) 0x1000000;
    }

    static float noise(float x, float y, int s) {
        int i = (int) Math.floor(x), j = (int) Math.floor(y);
        float u = x - i, v = y - j;
        u = u * u * (3 - 2 * u);
        v = v * v * (3 - 2 * v);
        float a = hash(i, j, s), b = hash(i + 1, j, s), c = hash(i, j + 1, s), d = hash(i + 1, j + 1, s);
        return a + (b - a) * u + (c - a) * v + (a - b - c + d) * u * v;
    }

    private float shade, edge, grain, hue, lip;
    private float cellX, cellY, border, cellTone, cellTurn, cellHue;

    /** The slab that a point belongs to: a leaning, jittered grid. */
    private void slab(float x, float y, float w, float h, int s) {
        float wx = x + 0.22f * w * (noise(x * 1.7f, y * 1.7f, s) - 0.5f), wy = y + 0.22f * h * (noise(x * 1.7f, y * 1.7f, s + 1) - 0.5f);
        float gx = wx / w, gy = (wy + look.lean * wx) / h;
        int i0 = (int) Math.floor(gx), j0 = (int) Math.floor(gy);
        float d1 = 1e9f, d2 = 1e9f;
        int bi = 0, bj = 0;
        for (int j = j0 - 1; j <= j0 + 1; j++)
            for (int i = i0 - 1; i <= i0 + 1; i++) {
                float px = i + 0.5f + 0.72f * (hash(i, j, s + 2) - 0.5f) + (j & 1) * 0.4f, py = j + 0.5f + 0.6f * (hash(i, j, s + 3) - 0.5f);
                float dx = Math.abs(gx - px), dy = Math.abs(gy - py), d = 0.55f * Math.max(dx, dy) + 0.45f * (float) Math.sqrt(dx * dx + dy * dy);
                if (d < d1) {
                    d2 = d1;
                    d1 = d;
                    bi = i;
                    bj = j;
                    cellX = gx - px;
                    cellY = gy - py;
                } else if (d < d2) d2 = d;
            }
        border = (d2 - d1) * Math.min(w, h);
        cellTone = hash(bi, bj, s + 4) * 2 - 1;
        cellTurn = hash(bi, bj, s + 5) * 2 - 1;
        cellHue = hash(bi, bj, s + 6);
    }

    /** Works out shade (0 dark to 1 light), nearness to a crack, the way the rock runs, and the odd paint in it. */
    private void rock(float x, float y) {
        int s = route.seed * 17;
        slab(x, y, look.slabW, look.slabH, s);
        float bigTone = cellTone, bigX = cellX, bigY = cellY, big = border, bigTurn = cellTurn, bigHue = cellHue;
        slab(x, y, look.slabW * 0.46f, look.slabH * 0.42f, s + 50);
        // Slabs lean towards or away from the light; rounded ones turn from light to dark across themselves.
        float t = 0.50f + 0.27f * bigTone + 0.09f * cellTone;
        t += look.round * 0.42f * (bigY * 0.9f - bigX * 0.45f) + 0.12f * (cellY - cellX * 0.6f);
        t += 0.13f * (noise(x * 0.5f, y * 0.35f, s + 9) - 0.5f) * 2;
        if (look.bands > 0) t += look.bands * 0.13f * (float) Math.sin((y + 0.12f * (float) Math.sin(x * 1.3f + s) + look.lean * x) * 9.5f);
        // Crack: dark in it, a lit lip on the slab below.
        float c = Math.max(0, 1 - big / 0.075f);
        t -= c * look.crack;
        lip = c == 0 && big < 0.17f && bigY > 0.12f ? 1 : 0;
        t += 0.12f * lip;
        // The face turns away at its sides.
        float side = Math.min(x - route.left(y), route.right(y) - x);
        t -= 0.30f * Math.max(0, 1 - side / 0.5f) * (x > route.middle(y) ? 1.25f : 0.35f);
        shade = t;
        edge = c;
        grain = look.grain - look.lean * 0.6f + look.stray * (0.7f * bigTurn + 0.3f * cellTurn);
        hue = bigHue * 0.6f + cellHue * 0.4f;
    }

    /** The way the nearest crack runs. */
    private float along(float x, float y) {
        int s = route.seed * 17;
        float d = 0.02f;
        slab(x + d, y, look.slabW, look.slabH, s);
        float gx = border;
        slab(x - d, y, look.slabW, look.slabH, s);
        gx -= border;
        slab(x, y + d, look.slabW, look.slabH, s);
        float gy = border;
        slab(x, y - d, look.slabW, look.slabH, s);
        gy -= border;
        return (float) Math.atan2(gx, -gy);
    }

    // ---- Painting it ---------------------------------------------------------------------------------------------------

    /** Strokes in a piece: layer sizes in metres and how many are laid across it. */
    private static final float[] LONG = {0.95f, 0.62f, 0.30f, 0.22f}, WIDE = {0.52f, 0.30f, 0.13f, 0.045f};
    private static final int[] ACROSS = {8, 9, 15, 24};
    /** Rows beyond the piece whose strokes still reach into it. */
    private static final int[] BEYOND = {3, 2, 2, 3};
    private static final int COARSE = 2;
    /** What a stroke of each layer costs to lay, mostly by its size. */
    private static final float[] COST = {1, 0.4f, 0.15f, 0.1f};

    /** The order in which a piece is painted: shuffled, but the same for strokes that two pieces share, so that no seam shows. */
    private long[] order(int ix, int iy, int f) {
        int total = 0, k = 0;
        for (int l = 0; l < ACROSS.length; l++) total += (ACROSS[l] * f + 2 * BEYOND[l]) * (ACROSS[l] * f + 2 * BEYOND[l]);
        long[] o = new long[total];
        for (int l = 0; l < ACROSS.length; l++) {
            int n = ACROSS[l] * f + 2 * BEYOND[l], from = k;
            for (int j = 0; j < n; j++)
                for (int i = 0; i < n; i++) {
                    int gi = ix * f * ACROSS[l] + i - BEYOND[l], gj = iy * f * ACROSS[l] + j - BEYOND[l];
                    o[k++] = (long) (hash(gi, gj, route.seed + l) * 0x100000) << 16 | j << 8 | i;
                }
            Arrays.sort(o, from, k);
        }
        return o;
    }

    /** Lays the next strokes of a piece for at most so much cost, and returns what is left of it. */
    private float strokes(Piece p, float budget) {
        int first = 0;
        for (int l = 0; l < ACROSS.length; l++) {
            int across = ACROSS[l] * p.f, n = across + 2 * BEYOND[l], m = n * n;
            float cost = COST[l] / (p.f * p.f > 1 ? 2.5f : 1);
            for (; p.next < first + m && budget > 0; p.next++, budget -= cost) {
                int i = (int) (p.order[p.next] & 255), j = (int) (p.order[p.next] >> 8 & 255);
                // Numbered over the whole wall.
                int gi = p.ix * across + i - BEYOND[l], gj = p.iy * across + j - BEYOND[l], s = route.seed * 131 + l * 977;
                float step = SIZE / ACROSS[l];
                float x = (gi + 0.5f + 0.9f * (hash(gi, gj, s) - 0.5f)) * step, y = (gj + 0.5f + 0.9f * (hash(gi, gj, s + 1) - 0.5f)) * step;
                one(l, x, y, hash(gi, gj, s + 2), hash(gi, gj, s + 3), hash(gi, gj, s + 4));
            }
            first += m;
        }
        return budget;
    }

    /** The paints at a height, the change between two places being ragged. */
    public static Look at(float x, float y) {
        return Look.of((int) Math.floor((y + 1.6f * (noise(x * 0.8f, y * 0.8f, 3) - 0.5f)) / STRETCH) % Look.COUNT);
    }

    private void one(int l, float x, float y, float r1, float r2, float r3) {
        look = only != null ? only : at(x, Math.max(0, y));
        float in = Math.min(Math.min(x - route.left(y), route.right(y) - x), route.height - y);
        if (l == 0 && r1 < 0.8f ? in < 0.02f : in < WIDE[l] * (0.05f + 0.3f * r1)) return;
        float wide = WIDE[l] * (0.75f + 0.55f * r2);
        // The face of a climb ends below its grass.
        if (coarse.length > 0) y = Math.min(y, route.height - 0.02f - wide * 0.55f);
        rock(x, y);
        float len = LONG[l] * (0.75f + 0.6f * r1), t = shade, turn = grain + (r3 - 0.5f) * 0.3f;
        int cell;
        if (l == 0) cell = Paint.KNIFE + (int) (r3 * 7.99f);
        else if (l == 1) {
            if (r2 < 0.25f) return;
            t += 0.07f * (r1 - 0.5f);
            cell = r1 < 0.7f ? Paint.KNIFE + (int) (r3 * 7.99f) : Paint.RIDGED + (int) (r3 * 5.99f);
        } else if (l == 2) {
            // Smaller planes, mostly where the rock breaks.
            if (r2 > 0.16f + 0.6f * edge) return;
            t += edge > 0.2f ? -0.12f : 0.14f * (r1 - 0.35f);
            cell = r1 < 0.45f ? Paint.DRY + (int) (r3 * 5.99f) : Paint.RIDGED + (int) (r3 * 5.99f);
            if (edge > 0.4f) wide *= 0.6f;
        } else {
            if (edge > 0.62f && r2 < 0.5f) {
                t = 0.02f;
                turn = along(x, y) + (r3 - 0.5f) * 0.2f;
                cell = Paint.EDGE + (int) (r3 * 3.99f);
                len *= 1.15f;
            } else if (r2 < 0.035f && t > 0.42f) {
                t += 0.32f;
                cell = Paint.EDGE + (int) (r3 * 3.99f);
            } else if (lip > 0 && r2 < 0.22f) {
                t += 0.2f;
                turn = along(x, y) + (r3 - 0.5f) * 0.3f;
                cell = Paint.RIDGED + (int) (r3 * 5.99f);
                len *= 1.3f;
            } else return;
        }
        // Long strokes stop at the outline.
        float out = Math.min(x - route.left(y), route.right(y) - x);
        if (out < len * 0.45f) {
            turn = 1.5f + (r3 - 0.5f) * 0.6f;
            if (out < wide * 0.5f) wide *= 0.7f;
        }
        if (route.height - y < len * 0.4f) turn = (r3 - 0.5f) * 0.3f;
        t = Math.max(0.02f, Math.min(0.98f, t));
        // Paint is mixed in steps, not in a smooth run.
        float q = (float) Math.floor(t * 6 + 0.5f) / 6;
        int main = Tint.ramp(look.rock, q * 0.7f + t * 0.3f), other = Tint.ramp(look.rock, t + (r1 - 0.5f) * 0.18f);
        if (hue > 0.72f) other = Tint.mix(other, look.rareA, 0.55f);
        else if (hue < 0.2f && t > 0.4f) other = Tint.mix(other, look.rareB, 0.6f);
        if (r3 > 0.93f && l < 3) main = Tint.mix(main, r1 < 0.5f ? look.rareA : look.rareB, 0.45f);
        if (y > paintedTo + 0.25f * (r1 - 0.5f)) {
            main = Tint.mix(main, 0xE8DCC4, 0.80f);
            other = Tint.mix(other, 0xD9CBB4, 0.80f);
        }
        paint.stroke(cell, x, y, turn, len, wide, main, other, 1, l == 0 ? 0.42f : l == 1 ? 0.52f : 0.5f);
    }

    private long clock;
    private float viewX, viewY, halfW, halfH;

    /** True when all that is in view is finished. */
    public boolean ready() { return ready; }
    private boolean ready;

    /** Shows what is in view, x0 to x1 and y0 to y1, and paints ahead of it for at most so much cost: a fine piece takes about 400. */
    public void draw(float x0, float y0, float x1, float y1, float budget, float dt, float alpha, float viewX, float viewY, float halfW, float halfH) {
        this.viewX = viewX;
        this.viewY = viewY;
        this.halfW = halfW;
        this.halfH = halfH;
        clock++;
        ready = true;
        boolean under = coarse.length > 0;
        // From far away the coarse canvases are sharp enough.
        boolean near = !under || x1 - x0 < 1.4f * SIZE;
        // Nothing that is needed now may make room for something else.
        if (under) keep(coarse, x0 - 0.8f, y0 - 1, x1 + 0.8f, y1 + 2.5f);
        if (near) keep(fine, x0 - 0.5f, y0, x1 + 0.5f, y1 + 1.3f);
        else keep(fine, x0, y0, x1, y1);
        float quick = budget > 100 ? 1 : dt;
        if (under) budget = want(true, x0, y0, x1, y1, budget, true);
        if (near) budget = want(false, x0, y0, x1, y1, budget, !under);
        if (under) budget = want(true, x0 - 0.8f, y0 - 1, x1 + 0.8f, y1 + 2.5f, budget, false);
        if (near) want(false, x0 - 0.5f, y0, x1 + 0.5f, y1 + 1.3f, budget, false);
        for (Piece p : coarse) show(p, x0, y0, x1, y1, 1, alpha);
        for (Piece p : fine) show(p, x0, y0, x1, y1, under ? quick : 1, alpha);
    }

    /** Paints an area that is not in view yet, for at most so much cost. */
    public void ahead(float x0, float y0, float x1, float y1, float budget) {
        clock++;
        ready = true;
        halfW = halfH = 1;
        keep(fine, x0, y0, x1, y1);
        want(false, x0, y0, x1, y1, budget, false);
    }

    private void keep(Piece[] all, float x0, float y0, float x1, float y1) {
        for (Piece p : all) {
            float w = SIZE * p.f;
            if (p.ix != Integer.MIN_VALUE && p.ix * w <= x1 && (p.ix + 1) * w >= x0 && p.iy * w <= y1 && (p.iy + 1) * w >= y0) p.used = clock;
        }
    }

    private void show(Piece p, float x0, float y0, float x1, float y1, float dt, float alpha) {
        if (!p.whole()) return;
        float w = SIZE * p.f;
        if (p.ix * w > x1 || (p.ix + 1) * w < x0 || p.iy * w > y1 || (p.iy + 1) * w < y0) {
            // Out of sight it needs no fading.
            p.shown = 1;
            return;
        }
        p.used = clock;
        p.shown = Math.min(1, p.shown + dt * 5);
        paint.show(p.canvas, p.ix * w, p.iy * w, (p.ix + 1) * w, (p.iy + 1) * w, 0, 0, 1, 1, p.shown * alpha, 0, 0);
    }

    /** Sees to the pieces of an area; those that must be there are finished now, whatever it costs. */
    private float want(boolean big, float x0, float y0, float x1, float y1, float budget, boolean must) {
        int f = big ? COARSE : 1;
        float w = SIZE * f;
        for (int iy = Math.max(0, (int) Math.floor(y0 / w)); iy <= (int) Math.floor(y1 / w); iy++)
            for (int ix = (int) Math.floor(x0 / w); ix <= (int) Math.floor(x1 / w); ix++) {
                if (iy * w > route.height || !rocky(ix, iy, w)) continue;
                Piece p = null;
                for (Piece q : big ? coarse : fine) if (q.ix == ix && q.iy == iy) p = q;
                if (p == null) {
                    if (budget <= 0 && !must) {
                        ready = false;
                        continue;
                    }
                    p = spare(big);
                    if (p.canvas == null) p.canvas = paint.canvas(pixels, pixels);
                    else p.canvas.wipe();
                    p.ix = ix;
                    p.iy = iy;
                    p.next = 0;
                    p.shown = 0;
                    p.order = order(ix, iy, f);
                }
                p.used = clock;
                if (p.whole()) continue;
                if (must || budget > 0) {
                    paint.lay();
                    paint.look((ix + 0.5f) * w, (iy + 0.5f) * w, w / 2, w / 2);
                    float left = strokes(p, must ? 1e9f : budget);
                    budget -= must ? 400 : budget - left;
                    paint.lay(p.canvas);
                    paint.look(viewX, viewY, halfW, halfH);
                }
                if (!p.whole()) ready = false;
            }
        return budget;
    }

    private boolean rocky(int ix, int iy, float w) {
        for (int k = 0; k <= 8; k++) {
            float y = Math.min(route.height, (iy + k / 8f) * w);
            if (route.right(y) + 0.3f > ix * w && route.left(y) - 0.3f < (ix + 1) * w) return true;
        }
        return false;
    }

    /** The piece longest out of use; never one that is needed now. */
    private Piece spare(boolean big) {
        Piece[] all = big ? coarse : fine;
        Piece b = null;
        for (Piece p : all) {
            if (p.ix == Integer.MIN_VALUE) return p;
            if (p.used < clock && (b == null || p.used < b.used)) b = p;
        }
        if (b != null) return b;
        all = Arrays.copyOf(all, all.length + 1);
        b = all[all.length - 1] = new Piece(big ? COARSE : 1);
        if (big) coarse = all;
        else fine = all;
        return b;
    }
}
