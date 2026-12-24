package umber.gfx;

import java.util.Arrays;
import umber.sim.Route;

/**
 * The rock face, painted piece by piece onto square canvases as they come into view: broad slabs of colour first, then the planes
 * and edges, then the light on them. The same route is always painted the same way.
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
    private final Piece[] pieces;

    private final class Piece {
        Paint.Canvas canvas;
        int ix = Integer.MIN_VALUE, iy, next;
        long used;
        long[] order;
    }

    public Cliff(Paint paint, Look look, Route route, int pixels, int kept) {
        this.paint = paint;
        this.look = only = look;
        this.route = route;
        this.pixels = pixels;
        pieces = new Piece[kept];
        for (int i = 0; i < kept; i++) pieces[i] = new Piece();
    }

    public void free() {
        for (Piece p : pieces) if (p.canvas != null) p.canvas.free();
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
    private static final int TOTAL;
    static {
        int n = 0;
        for (int l = 0; l < ACROSS.length; l++) n += (ACROSS[l] + 2 * BEYOND[l]) * (ACROSS[l] + 2 * BEYOND[l]);
        TOTAL = n;
    }

    /** The order in which a piece is painted: shuffled, but the same for strokes that two pieces share, so that no seam shows. */
    private long[] order(int ix, int iy) {
        long[] o = new long[TOTAL];
        int k = 0;
        for (int l = 0; l < ACROSS.length; l++) {
            int n = ACROSS[l] + 2 * BEYOND[l], from = k;
            for (int j = 0; j < n; j++)
                for (int i = 0; i < n; i++) {
                    int gi = ix * ACROSS[l] + i - BEYOND[l], gj = iy * ACROSS[l] + j - BEYOND[l];
                    o[k++] = (long) (hash(gi, gj, route.seed + l) * 0x100000) << 16 | j << 8 | i;
                }
            Arrays.sort(o, from, k);
        }
        return o;
    }

    /** Lays strokes number a to b of a piece. */
    private void strokes(Piece p, int a, int b) {
        int first = 0;
        for (int l = 0; l < ACROSS.length; l++) {
            int n = ACROSS[l] + 2 * BEYOND[l], m = n * n;
            for (int k = Math.max(a, first); k < Math.min(b, first + m); k++) {
                int i = (int) (p.order[k] & 255), j = (int) (p.order[k] >> 8 & 255);
                // Numbered over the whole wall.
                int gi = p.ix * ACROSS[l] + i - BEYOND[l], gj = p.iy * ACROSS[l] + j - BEYOND[l], s = route.seed * 131 + l * 977;
                float step = SIZE / ACROSS[l];
                float x = (gi + 0.5f + 0.9f * (hash(gi, gj, s) - 0.5f)) * step, y = (gj + 0.5f + 0.9f * (hash(gi, gj, s + 1) - 0.5f)) * step;
                one(l, x, y, hash(gi, gj, s + 2), hash(gi, gj, s + 3), hash(gi, gj, s + 4));
            }
            first += m;
        }
    }

    /** The paints at a height, the change between two places being ragged. */
    public static Look at(float x, float y) {
        return Look.of((int) Math.floor((y + 1.6f * (noise(x * 0.8f, y * 0.8f, 3) - 0.5f)) / STRETCH) % Look.COUNT);
    }

    private void one(int l, float x, float y, float r1, float r2, float r3) {
        look = only != null ? only : at(x, Math.max(0, y));
        float in = Math.min(Math.min(x - route.left(y), route.right(y) - x), route.height - y);
        if (l == 0 && r1 < 0.8f ? in < 0.02f : in < WIDE[l] * (0.05f + 0.3f * r1)) return;
        rock(x, y);
        float len = LONG[l] * (0.75f + 0.6f * r1), wide = WIDE[l] * (0.75f + 0.55f * r2), t = shade, turn = grain + (r3 - 0.5f) * 0.3f;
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

    /** Paints everything again, for a change of paintedTo. */
    public void again() { for (Piece p : pieces) p.ix = Integer.MIN_VALUE; }

    private long clock;
    /** How much of what is in view has been painted: 1 is all. */
    public float done;

    /** Paints what is missing in view, at most so many strokes, and shows it all. */
    public void draw(float x0, float y0, float x1, float y1, int budget, float viewX, float viewY, float halfW, float halfH) {
        clock++;
        int ax = (int) Math.floor(x0 / SIZE), bx = (int) Math.floor(x1 / SIZE), ay = (int) Math.floor(y0 / SIZE), by = (int) Math.floor(y1 / SIZE);
        int all = 0, have = 0;
        for (int iy = ay; iy <= by + 1; iy++)
            for (int ix = ax; ix <= bx; ix++) {
                if (iy * SIZE > route.height || iy < 0 || !rocky(ix, iy)) continue;
                Piece p = find(ix, iy);
                if (p == null) {
                    if (iy > by) continue;
                    p = spare();
                    if (p.canvas == null) p.canvas = paint.canvas(pixels, pixels);
                    else p.canvas.wipe();
                    p.ix = ix;
                    p.iy = iy;
                    p.next = 0;
                    p.order = order(ix, iy);
                }
                p.used = clock;
                if (iy <= by) all += TOTAL;
                if (p.next < TOTAL && budget > 0) {
                    int to = Math.min(TOTAL, p.next + budget);
                    paint.lay();
                    paint.look((ix + 0.5f) * SIZE, (iy + 0.5f) * SIZE, SIZE / 2, SIZE / 2);
                    strokes(p, p.next, to);
                    paint.lay(p.canvas);
                    paint.look(viewX, viewY, halfW, halfH);
                    budget -= to - p.next;
                    p.next = to;
                }
                if (iy <= by) have += p.next;
            }
        done = all == 0 ? 1 : have / (float) all;
        for (Piece p : pieces)
            if (p.used == clock && p.iy <= by)
                paint.show(p.canvas, p.ix * SIZE, p.iy * SIZE, (p.ix + 1) * SIZE, (p.iy + 1) * SIZE, 0, 0, 1, 1, 1, 0, 0);
    }

    private boolean rocky(int ix, int iy) {
        for (int k = 0; k <= 4; k++) {
            float y = Math.min(route.height, (iy + k / 4f) * SIZE);
            if (route.right(y) + 0.1f > ix * SIZE && route.left(y) - 0.1f < (ix + 1) * SIZE) return true;
        }
        return false;
    }

    private Piece find(int ix, int iy) {
        for (Piece p : pieces) if (p.ix == ix && p.iy == iy) return p;
        return null;
    }

    private Piece spare() {
        Piece b = pieces[0];
        for (Piece p : pieces) {
            if (p.ix == Integer.MIN_VALUE) return p;
            if (p.used < b.used) b = p;
        }
        return b;
    }
}
