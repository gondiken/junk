package wick.sim;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** One valley: its size, what stands in it, and the grids that tell animals where they can go. x grows right, y down, in sheep lengths. */
public final class Land {
    public static final float CELL = 0.25f;
    /** How far the stored distances reach. */
    public static final float FAR = 2;
    public static final int STONE = 0, HEDGE = 1, FENCE = 2, PEN = 3, GATE = 4;
    /** Whom a fold lets in. */
    public static final int ANY = 0, PALE = 1, DARK = 2, MINE = 3, THEIRS = 4;

    public static final class Wall {
        public float ax, ay, bx, by;
        public int kind;
        /** Only a gate opens. */
        public boolean open;
    }

    /** A gate stays open for as long as a dog lies on its place. */
    public static final class Gate {
        public Wall wall;
        public float x, y, held;
    }

    public static final class Fold {
        public float x, y;
        /** Which way the opening looks. */
        public float outX, outY;
        public int takes;
        public int inside;
        /** Steps along the ground to this fold's mouth for sheep, by cell; huge where there is no way. */
        public float[] way;
        public float mouthX() { return x + outX * R; }
        public float mouthY() { return y + outY * R; }
        public static final float R = 1.9f, HALF = 1.15f;
        public boolean takes(Beast b) {
            return takes == PALE ? b.kind != Kind.DARK : takes == DARK ? b.kind == Kind.DARK : true;
        }
    }

    public static final class Thing {
        public String kind;
        public float x, y, r;
        /** Solid ones push animals out of a circle of this size. */
        public float solid;
        public int seed;
    }

    public static final class Start {
        public Kind kind;
        public int count;
        public float x, y, r;
    }

    public String name = "";
    public int region, need, w, h, pull;
    public boolean duel, night, storm;
    public final List<Gate> gates = new ArrayList<Gate>();
    public float rivalSkill = 1;
    public final List<Wall> walls = new ArrayList<Wall>();
    public final List<Fold> folds = new ArrayList<Fold>();
    public final List<Thing> things = new ArrayList<Thing>();
    public final List<Start> starts = new ArrayList<Start>();
    public final List<float[]> dogs = new ArrayList<float[]>();
    public final List<float[]> wolves = new ArrayList<float[]>();
    public final List<float[]> bridges = new ArrayList<float[]>();
    private final List<float[]> rivers = new ArrayList<float[]>(), gorges = new ArrayList<float[]>(), paths = new ArrayList<float[]>();
    private final List<float[]> woods = new ArrayList<float[]>(), crops = new ArrayList<float[]>(), clovers = new ArrayList<float[]>();

    public int gw, gh;
    /** Signed distances, below zero inside, within FAR of the edge. */
    public float[] water, gorge, wood, path, crop, clover;

    public static Land[] read(String text) {
        List<Land> all = new ArrayList<Land>();
        Land l = null;
        for (String line : text.split("\n")) {
            int c = line.indexOf('#');
            if (c >= 0) line = line.substring(0, c);
            line = line.trim();
            if (line.isEmpty()) continue;
            String[] p = line.split("\\s+");
            if (p[0].equals("land")) {
                l = new Land();
                l.region = Integer.parseInt(p[1]);
                l.w = Integer.parseInt(p[2]);
                l.h = Integer.parseInt(p[3]);
                all.add(l);
            } else l.line(p);
        }
        for (Land x : all) x.finish();
        return all.toArray(new Land[0]);
    }

    public boolean edge() { return !gorges.isEmpty(); }

    private static float[] nums(String[] p, int from) {
        float[] f = new float[p.length - from];
        for (int i = from; i < p.length; i++) f[i - from] = Float.parseFloat(p[i]);
        return f;
    }

    private void line(String[] p) {
        String k = p[0];
        if (k.equals("need")) need = Integer.parseInt(p[1]);
        else if (k.equals("night")) night = true;
        else if (k.equals("storm")) storm = true;
        else if (k.equals("gate")) {
            float[] f = nums(p, 1);
            wall(GATE, f[0], f[1], f[2], f[3]);
            Gate g = new Gate();
            g.wall = walls.get(walls.size() - 1);
            g.wall.open = true;
            g.x = f[4];
            g.y = f[5];
            gates.add(g);
        }
        else if (k.equals("duel")) {
            duel = true;
            rivalSkill = Float.parseFloat(p[1]);
        } else if (k.equals("dog")) dogs.add(nums(p, 1));
        else if (k.equals("wolf")) wolves.add(nums(p, 1));
        else if (k.equals("fold")) {
            Fold f = new Fold();
            f.x = Float.parseFloat(p[1]);
            f.y = Float.parseFloat(p[2]);
            char d = p[3].charAt(0);
            f.outX = d == 'e' ? 1 : d == 'w' ? -1 : 0;
            f.outY = d == 's' ? 1 : d == 'n' ? -1 : 0;
            if (p.length > 4) f.takes = Arrays.asList("any", "pale", "dark", "mine", "theirs").indexOf(p[4]);
            folds.add(f);
        } else if (k.equals("stone") || k.equals("hedge") || k.equals("fence")) {
            float[] f = nums(p, 1);
            for (int i = 0; i + 3 < f.length; i += 2) wall(k.equals("stone") ? STONE : k.equals("hedge") ? HEDGE : FENCE, f[i], f[i + 1], f[i + 2], f[i + 3]);
        } else if (k.equals("river")) rivers.add(nums(p, 1));
        else if (k.equals("gorge")) gorges.add(nums(p, 1));
        else if (k.equals("path")) paths.add(nums(p, 1));
        else if (k.equals("bridge")) bridges.add(nums(p, 1));
        else if (k.equals("wood")) woods.add(nums(p, 1));
        else if (k.equals("crop")) crops.add(nums(p, 1));
        else if (k.equals("clover")) clovers.add(nums(p, 1));
        else if (Kind.named(k) != null) {
            Start s = new Start();
            s.kind = Kind.named(k);
            s.count = Integer.parseInt(p[1]);
            s.x = Float.parseFloat(p[2]);
            s.y = Float.parseFloat(p[3]);
            s.r = Float.parseFloat(p[4]);
            starts.add(s);
        } else {
            for (int i = 1; i + 1 < p.length; i += 2) thing(k, Float.parseFloat(p[i]), Float.parseFloat(p[i + 1]));
        }
    }

    public Thing thing(String kind, float x, float y) {
        Thing t = new Thing();
        t.kind = kind;
        t.x = x;
        t.y = y;
        t.seed = things.size() * 7919 + (int) (x * 31 + y * 17);
        t.solid = kind.equals("house") ? 1.35f : kind.equals("mill") ? 1.2f : kind.equals("rock") ? 0.6f : kind.equals("crow") ? 0.25f
            : kind.equals("tuft") || kind.equals("flower") || kind.equals("reed") ? 0 : 0.42f;
        things.add(t);
        return t;
    }

    private void wall(int kind, float ax, float ay, float bx, float by) {
        Wall w = new Wall();
        w.kind = kind;
        w.ax = ax;
        w.ay = ay;
        w.bx = bx;
        w.by = by;
        walls.add(w);
    }

    /** A smooth line through the given points as short pieces: {x, y, x, y, ...}. */
    public static float[] smooth(float[] p, int from) {
        int n = (p.length - from) / 2;
        if (n < 3) return Arrays.copyOfRange(p, from, p.length);
        float[] o = new float[((n - 1) * 8 + 1) * 2];
        int k = 0;
        for (int i = 0; i < n - 1; i++)
            for (int s = 0; s < 8 || i == n - 2 && s == 8; s++) {
                float t = s / 8f;
                int a = from + Math.max(0, i - 1) * 2, b = from + i * 2, c = from + (i + 1) * 2, d = from + Math.min(n - 1, i + 2) * 2;
                for (int q = 0; q < 2; q++)
                    o[k++] = 0.5f * (2 * p[b + q] + (p[c + q] - p[a + q]) * t + (2 * p[a + q] - 5 * p[b + q] + 4 * p[c + q] - p[d + q]) * t * t
                        + (3 * p[b + q] - p[a + q] - 3 * p[c + q] + p[d + q]) * t * t * t);
            }
        return o;
    }

    public static float toLine(float x, float y, float ax, float ay, float bx, float by) {
        float dx = bx - ax, dy = by - ay, l = dx * dx + dy * dy;
        float t = l < 1e-6f ? 0 : Math.max(0, Math.min(1, ((x - ax) * dx + (y - ay) * dy) / l));
        dx = x - ax - dx * t;
        dy = y - ay - dy * t;
        return (float) Math.sqrt(dx * dx + dy * dy);
    }

    /** Strokes of a given width, as {width, points...}; the edge wavers a little, as if cut by hand. */
    private float[] strokes(List<float[]> of, float waver) {
        float[] g = new float[gw * gh];
        Arrays.fill(g, FAR);
        for (float[] s : of) {
            float[] p = smooth(s, 1);
            for (int j = 0; j < gh; j++)
                for (int i = 0; i < gw; i++) {
                    float x = i * CELL, y = j * CELL, d = 1e9f;
                    for (int k = 0; k + 3 < p.length; k += 2) d = Math.min(d, toLine(x, y, p[k], p[k + 1], p[k + 2], p[k + 3]));
                    d -= s[0] / 2 + waver * waver(x, y);
                    g[j * gw + i] = Math.max(-FAR, Math.min(g[j * gw + i], d));
                }
        }
        return g;
    }

    private float[] blobs(List<float[]> of, float waver) {
        float[] g = new float[gw * gh];
        Arrays.fill(g, FAR);
        for (float[] s : of)
            for (int j = 0; j < gh; j++)
                for (int i = 0; i < gw; i++) {
                    float x = i * CELL, y = j * CELL, d = (float) Math.hypot(x - s[0], y - s[1]) - s[2] - waver * waver(x, y);
                    // Blobs melt into each other.
                    float o = g[j * gw + i], k = 0.6f, m = Math.max(k - Math.abs(o - d), 0) / k;
                    g[j * gw + i] = Math.max(-FAR, Math.min(o, d) - m * m * k * 0.25f);
                }
        return g;
    }

    private float waver(float x, float y) {
        return (float) (Math.sin(x * 1.9 + y * 0.7 + w) * 0.5 + Math.sin(y * 2.3 - x * 1.1 + h) * 0.35 + Math.sin((x + y) * 3.7) * 0.15);
    }

    private void finish() {
        // A phone is tall: short valleys get more grass at the near end.
        if (!duel && h < 26) h = 26;
        gw = (int) (w / CELL) + 1;
        gh = (int) (h / CELL) + 1;
        water = strokes(rivers, 0.16f);
        gorge = strokes(gorges, 0.22f);
        path = strokes(paths, 0.14f);
        wood = blobs(woods, 0.25f);
        crop = blobs(crops, 0.05f);
        clover = blobs(clovers, 0.2f);
        for (float[] b : bridges)
            for (int j = 0; j < gh; j++)
                for (int i = 0; i < gw; i++) {
                    float d = toLine(i * CELL, j * CELL, b[0], b[1], b[2], b[3]) - b[4] / 2;
                    int k = j * gw + i;
                    if (-d > water[k]) water[k] = Math.min(FAR, -d);
                    if (-d > gorge[k]) gorge[k] = Math.min(FAR, -d);
                }
        for (Fold f : folds) {
            // Three straight sides and a side with the opening.
            float r = Fold.R, sx = -f.outY, sy = f.outX, cx = f.x, cy = f.y;
            float blx = cx - f.outX * r + sx * r, bly = cy - f.outY * r + sy * r, brx = cx - f.outX * r - sx * r, bry = cy - f.outY * r - sy * r;
            float flx = cx + f.outX * r + sx * r, fly = cy + f.outY * r + sy * r, frx = cx + f.outX * r - sx * r, fry = cy + f.outY * r - sy * r;
            float q = Fold.HALF, mx = f.mouthX(), my = f.mouthY();
            wall(PEN, blx, bly, brx, bry);
            wall(PEN, blx, bly, flx, fly);
            wall(PEN, brx, bry, frx, fry);
            wall(PEN, flx, fly, mx + sx * q, my + sy * q);
            wall(PEN, frx, fry, mx - sx * q, my - sy * q);
        }
        int all = 0;
        for (Start s : starts) all += s.count;
        if (need == 0) need = all;
        for (Fold f : folds) f.way = ways(f);
    }

    public float at(float[] g, float x, float y) {
        float a = Math.max(0, Math.min(gw - 1.001f, x / CELL)), b = Math.max(0, Math.min(gh - 1.001f, y / CELL));
        int i = (int) a, j = (int) b, k = j * gw + i;
        a -= i;
        b -= j;
        return (g[k] * (1 - a) + g[k + 1] * a) * (1 - b) + (g[k + gw] * (1 - a) + g[k + gw + 1] * a) * b;
    }

    /** Uphill direction of a distance grid: away from water, for example. */
    public void slope(float[] g, float x, float y, float[] out) {
        float e = CELL;
        float dx = at(g, x + e, y) - at(g, x - e, y), dy = at(g, x, y + e) - at(g, x, y - e), l = (float) Math.sqrt(dx * dx + dy * dy);
        out[0] = l < 1e-5f ? 0 : dx / l;
        out[1] = l < 1e-5f ? 0 : dy / l;
    }

    /** Can no hoof stand here? */
    public boolean shut(float x, float y, float room) {
        if (x < room || y < room || x > w - room || y > h - room) return true;
        if (at(water, x, y) < room || at(gorge, x, y) < room || at(wood, x, y) < room) return true;
        for (int i = 0; i < walls.size(); i++) {
            Wall a = walls.get(i);
            if (!a.open && toLine(x, y, a.ax, a.ay, a.bx, a.by) < room + 0.12f) return true;
        }
        for (int i = 0; i < things.size(); i++) {
            Thing t = things.get(i);
            if (t.solid > 0 && Math.hypot(x - t.x, y - t.y) < t.solid + room) return true;
        }
        return false;
    }

    /** Can the dog not go here, whatever it does? It hops over walls and swims. */
    public boolean shutToDog(float x, float y) {
        if (x < 0.3f || y < 0.3f || x > w - 0.3f || y > h - 0.3f) return true;
        if (at(gorge, x, y) < 0.15f || at(wood, x, y) < 0.15f) return true;
        for (int i = 0; i < things.size(); i++) {
            Thing t = things.get(i);
            if (t.solid > 0 && Math.hypot(x - t.x, y - t.y) < t.solid + 0.2f) return true;
        }
        return false;
    }

    private static final int[] DX = {1, -1, 0, 0, 1, 1, -1, -1}, DY = {0, 0, 1, -1, 1, -1, 1, -1};

    private float[] ways(Fold f) {
        boolean[] no = new boolean[gw * gh];
        for (int j = 0; j < gh; j++) for (int i = 0; i < gw; i++) no[j * gw + i] = shut(i * CELL, j * CELL, 0.32f);
        return spread(no, f.mouthX() - f.outX * 0.4f, f.mouthY() - f.outY * 0.4f, no);
    }

    /** Distances over open cells from one place; keeps off the edges a little. */
    private float[] spread(boolean[] no, float x, float y, boolean[] near) {
        float[] d = new float[gw * gh];
        Arrays.fill(d, 1e9f);
        int[] heap = new int[gw * gh * 8 + 16];
        float[] key = new float[heap.length];
        int n = 0, s = Math.max(0, Math.min(gh - 1, Math.round(y / CELL))) * gw + Math.max(0, Math.min(gw - 1, Math.round(x / CELL)));
        d[s] = 0;
        heap[n] = s;
        key[n++] = 0;
        while (n > 0) {
            int c = heap[0];
            float k = key[0];
            int lh = heap[--n];
            float lk = key[n];
            int at = 0;
            while (at * 2 + 1 < n) {
                int ch = at * 2 + 1;
                if (ch + 1 < n && key[ch + 1] < key[ch]) ch++;
                if (key[ch] >= lk) break;
                heap[at] = heap[ch];
                key[at] = key[ch];
                at = ch;
            }
            heap[at] = lh;
            key[at] = lk;
            if (k > d[c]) continue;
            int ci = c % gw, cj = c / gw;
            for (int q = 0; q < 8; q++) {
                int i = ci + DX[q], j = cj + DY[q];
                if (i < 0 || j < 0 || i >= gw || j >= gh) continue;
                int o = j * gw + i;
                if (no[o]) continue;
                float e = k + CELL * (q < 4 ? 1 : 1.414f);
                if (e >= d[o]) continue;
                d[o] = e;
                int u = n++;
                while (u > 0 && key[(u - 1) / 2] > e) {
                    heap[u] = heap[(u - 1) / 2];
                    key[u] = key[(u - 1) / 2];
                    u = (u - 1) / 2;
                }
                heap[u] = o;
                key[u] = e;
            }
        }
        return d;
    }

    private boolean[] dogNo;

    /** Where a sheep would be after so many steps on the shortest way home. */
    public void ahead(Fold f, float x, float y, float steps, float[] out) {
        int a = Math.max(0, Math.min(gw - 1, Math.round(x / CELL))), b = Math.max(0, Math.min(gh - 1, Math.round(y / CELL)));
        float from = f.way[b * gw + a];
        for (int k = 0; k < 200 && from - f.way[b * gw + a] < steps; k++) {
            int p = a, q = b;
            for (int j = -1; j <= 1; j++)
                for (int i = -1; i <= 1; i++) {
                    int c = a + i, d = b + j;
                    if (c >= 0 && d >= 0 && c < gw && d < gh && f.way[d * gw + c] < f.way[q * gw + p]) {
                        p = c;
                        q = d;
                    }
                }
            if (p == a && q == b) break;
            a = p;
            b = q;
        }
        out[0] = a * CELL;
        out[1] = b * CELL;
    }

    /** Is the straight way open to the dog? */
    public boolean dogSees(float ax, float ay, float bx, float by) {
        int n = (int) (Math.hypot(bx - ax, by - ay) / 0.15f) + 1;
        for (int i = 1; i <= n; i++) if (shutToDog(ax + (bx - ax) * i / n, ay + (by - ay) * i / n)) return false;
        return true;
    }

    /** The open cell nearest to a place, among those with a distance below 1e8 when d is given; -1 when there is none. */
    private int openCell(float x, float y, float[] d) {
        int best = -1;
        float near = 1e9f;
        for (int j = 0; j < gh; j++)
            for (int i = 0; i < gw; i++) {
                int c = j * gw + i;
                if (d == null ? dogNo[c] : d[c] > 1e8f) continue;
                float dx = i * CELL - x, dy = j * CELL - y, q = dx * dx + dy * dy;
                if (q < near) {
                    near = q;
                    best = c;
                }
            }
        return best;
    }

    private float[] fromHere;
    private int fromCell = -1;

    /** A way for the dog around what it cannot cross: corners to pass, up to the place itself or the nearest one it can get to. */
    public float[] dogWay(float ax, float ay, float bx, float by) {
        if (dogNo == null) {
            boolean[] no = new boolean[gw * gh];
            for (int j = 0; j < gh; j++) for (int i = 0; i < gw; i++) no[j * gw + i] = shutToDog(i * CELL, j * CELL);
            dogNo = no;
        }
        int s = openCell(ax, ay, null);
        if (s < 0) return new float[0];
        // While a finger draws, the line often goes on from the same place.
        if (s != fromCell) {
            fromHere = spread(dogNo, s % gw * CELL, s / gw * CELL, dogNo);
            fromCell = s;
        }
        float[] d = fromHere;
        int c = openCell(bx, by, d);
        // From the end back to the start, always to the cell nearer to it.
        List<float[]> p = new ArrayList<float[]>();
        float px = c % gw * CELL, py = c / gw * CELL;
        if (!shutToDog(bx, by) && dogSees(px, py, bx, by)) {
            px = bx;
            py = by;
        }
        p.add(new float[]{px, py});
        while (c != s) {
            int best = -1;
            float bd = d[c];
            for (int q = 0; q < 8; q++) {
                int i = c % gw + DX[q], j = c / gw + DY[q];
                if (i < 0 || j < 0 || i >= gw || j >= gh || d[j * gw + i] >= bd) continue;
                bd = d[j * gw + i];
                best = j * gw + i;
            }
            if (best < 0) break;
            if (!dogSees(px, py, best % gw * CELL, best / gw * CELL)) {
                px = c % gw * CELL;
                py = c / gw * CELL;
                p.add(new float[]{px, py});
            }
            c = best;
        }
        // Out of a corner first, where the straight way is not open.
        if (!dogSees(ax, ay, px, py)) p.add(new float[]{s % gw * CELL, s / gw * CELL});
        float[] o = new float[p.size() * 2];
        for (int k = 0; k < p.size(); k++) {
            o[k * 2] = p.get(p.size() - 1 - k)[0];
            o[k * 2 + 1] = p.get(p.size() - 1 - k)[1];
        }
        return o;
    }
}
