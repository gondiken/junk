package knot.sim;

/** Shapes a hole step by step. Later steps change what earlier ones made. */
public final class Land {
    public final Hole o;
    private final int seed;
    private int count;

    public Land(int world, int number, int par, int half, int length) {
        o = new Hole(world, par, half, length);
        seed = o.seed = world * 100 + number * 7 + 11;
        for (int j = 0; j < o.nd; j++) for (int i = 0; i < o.nx; i++) o.h[j * o.nx + i] = base(world, i - half, j - Hole.BACK, seed);
        switch (world) {
            case 1: o.water = -9; break;
            case 3: o.water = 0; break;
            case 6: o.water = -9; break;
            case 7: o.gravity = 4.6f; o.air = 0.55f; break;
            default:
        }
    }

    /** The wild land of each world, before any golf is laid on it. It goes on past the edges of the hole. */
    public static float base(int world, float x, float d, int s) {
        float n = Noise.hills(x / 46, d / 46, s), m = Noise.hills(x / 17, d / 17, s + 9);
        float side = Noise.smooth(26, 95, Math.abs(x));
        switch (world) {
            case 0: return n * 4 + m * 0.8f + side * (7 + 6 * n);
            case 1: {
                float t = (n * 0.8f + 0.35f + side * 0.9f) * 3.2f, k = (float) Math.floor(t);
                return (k + Noise.smooth(0.72f, 1, t - k)) * 6.5f - 6 + m * 0.5f;
            }
            case 2: return n * 3 + Math.abs(m) * 2.6f + side * 5;
            case 3: return -5 + n * 2;
            case 4: {
                float t = (d + x * 0.35f + 16 * Noise.at(x / 50, d / 60, s + 3)) / 34, f = t - (float) Math.floor(t);
                float dune = f < 0.7f ? f / 0.7f : (1 - f) / 0.3f;
                return dune * dune * (3 - 2 * dune) * (6.5f + 3.5f * n) + m * 0.4f + side * 4;
            }
            case 5: return -1.2f + n * 1.4f + side * 4;
            case 6: return -13.5f;
            default: {
                float y = n * 3 + side * 5;
                for (int i = -1; i <= 1; i++) for (int j = -1; j <= 1; j++) {
                    int cx = (int) Math.floor(x / 34) + i, cd = (int) Math.floor(d / 34) + j;
                    float px = (cx + 0.15f + 0.7f * Noise.hash(cx, cd, s)) * 34, pd = (cd + 0.15f + 0.7f * Noise.hash(cx, cd, s + 1)) * 34;
                    float r = 5 + 11 * Noise.hash(cx, cd, s + 2) * Noise.hash(cx, cd, s + 3), q = (float) Math.sqrt((x - px) * (x - px) + (d - pd) * (d - pd)) / r;
                    y += crater(q) * r * 0.2f;
                }
                return y;
            }
        }
    }

    private static float crater(float q) {
        if (q > 1.7f) return 0;
        if (q < 1) return -1 + 1.45f * q * q * q;
        return 0.45f * (1 - Noise.smooth(1, 1.7f, q));
    }

    // ---- Ground ----------------------------------------------------------------------------------------------

    /**
     * Lays a strip of fairway through points of x, d, half width, height. Beside it the land eases back over ease
     * metres; verge is how much level rough comes first.
     */
    public Land strip(float verge, float ease, float... p) { return lay(0, verge, ease, p); }
    /** The same shape in smooth bare wood or brass rather than fairway. */
    public Land bare(float verge, float ease, float... p) { return lay(3, verge, ease, p); }
    /** Only moves the land. */
    public Land bank(float verge, float ease, float... p) { return lay(-1, verge, ease, p); }

    private Land lay(int which, float verge, float ease, float[] p) {
        int n = p.length / 4, steps = 14;
        float[] q = n == 1 ? new float[]{p[0], p[1], p[2], p[3], p[0] + 0.01f, p[1], p[2], p[3]} : new float[((n - 1) * steps + 1) * 4];
        if (n > 1) for (int i = 0; i < n - 1; i++) for (int k = 0; k <= steps; k++) {
            float t = k / (float) steps;
            for (int c = 0; c < 4; c++) {
                float a = p[Math.max(0, i - 1) * 4 + c], b = p[i * 4 + c], e = p[(i + 1) * 4 + c], f = p[Math.min(n - 1, i + 2) * 4 + c];
                q[(i * steps + k) * 4 + c] = c == 3 ? b + (e - b) * t * t * (3 - 2 * t)
                    : 0.5f * (2 * b + (e - a) * t + (2 * a - 5 * b + 4 * e - f) * t * t + (3 * b - a - 3 * e + f) * t * t * t);
            }
        }
        int m = q.length / 4, id = count++;
        float reach = verge + ease + 9;
        for (int j = 0; j < o.ad; j++) for (int i = 0; i < o.ax; i++) {
            boolean net = (i & 1) == 0 && (j & 1) == 0;
            if (which < 0 && !net) continue;
            float x = i * 0.5f - o.half, d = j * 0.5f - Hole.BACK, best = -1000, y = 0;
            for (int k = 0; k < m - 1; k++) {
                int a = k * 4;
                float ex = q[a + 4] - q[a], ed = q[a + 5] - q[a + 1], px = x - q[a], pd = d - q[a + 1];
                if (Math.abs(px) > reach + 45 || Math.abs(pd) > reach + 45) continue;
                float t = (px * ex + pd * ed) / (ex * ex + ed * ed + 1e-6f);
                t = t < 0 ? 0 : t > 1 ? 1 : t;
                float gx = px - ex * t, gd = pd - ed * t;
                float in = q[a + 2] + (q[a + 6] - q[a + 2]) * t - (float) Math.sqrt(gx * gx + gd * gd);
                if (in > best) { best = in; y = q[a + 3] + (q[a + 7] - q[a + 3]) * t; }
            }
            if (best < -reach) continue;
            float edge = best + 0.9f * Noise.at(x / 9, d / 9, seed + id) + 0.35f * Noise.at(x / 3.5f, d / 3.5f, seed + id + 40);
            // A whale is smooth all the way down into the sea.
            if (which >= 0) o.area[which][j * o.ax + i] = Math.max(o.area[which][j * o.ax + i], which == 3 ? edge + verge + ease : edge);
            if (net) {
                int c = j / 2 * o.nx + i / 2;
                float w = Noise.smooth(-verge - ease, -verge, edge);
                o.h[c] += (y + 0.35f * Noise.hills(x / 14, d / 14, seed + 5) - o.h[c]) * w;
            }
        }
        return this;
    }

    /** A round swelling, or a hollow when y is negative. */
    public Land hill(float x, float d, float r, float y) { return hill(x, d, r, r, 0, y); }
    public Land hill(float x, float d, float rx, float rd, float turn, float y) {
        float c = (float) Math.cos(turn), s = (float) Math.sin(turn);
        for (int j = 0; j < o.nd; j++) for (int i = 0; i < o.nx; i++) {
            float px = i - o.half - x, pd = j - Hole.BACK - d, a = (px * c + pd * s) / rx, b = (-px * s + pd * c) / rd, q = a * a + b * b;
            if (q < 1) o.h[j * o.nx + i] += y * (1 - q) * (1 - q);
        }
        return this;
    }

    /** A flat-topped block, or a pit, with sides as steep as edge metres allow. */
    public Land block(float x, float d, float rx, float rd, float turn, float y, float edge) {
        float c = (float) Math.cos(turn), s = (float) Math.sin(turn);
        int id = count++;
        for (int j = 0; j < o.nd; j++) for (int i = 0; i < o.nx; i++) {
            float wx = i - o.half, wd = j - Hole.BACK, px = wx - x, pd = wd - d;
            float a = Math.abs(px * c + pd * s) - rx, b = Math.abs(-px * s + pd * c) - rd, m = Math.max(a, b);
            if (a > -4 && b > -4) m = (float) Math.hypot(a + 4, b + 4) - 4;
            float w = 1 - Noise.smooth(0, edge, m + 0.8f * Noise.at(wx / 7, wd / 7, seed + id));
            o.h[j * o.nx + i] += (y - o.h[j * o.nx + i]) * w;
        }
        return this;
    }

    /** A ring-walled bowl, as on the moon. */
    public Land bowl(float x, float d, float r, float deep) {
        for (int j = 0; j < o.nd; j++) for (int i = 0; i < o.nx; i++) {
            float px = i - o.half - x, pd = j - Hole.BACK - d;
            o.h[j * o.nx + i] += crater((float) Math.sqrt(px * px + pd * pd) / r) * deep;
        }
        return this;
    }

    private void patch(int which, float x, float d, float rx, float rd, float turn, float lump) {
        float c = (float) Math.cos(turn), s = (float) Math.sin(turn);
        int id = count++;
        for (int j = 0; j < o.ad; j++) for (int i = 0; i < o.ax; i++) {
            float wx = i * 0.5f - o.half, wd = j * 0.5f - Hole.BACK, px = wx - x, pd = wd - d;
            float a = (px * c + pd * s) / rx, b = (-px * s + pd * c) / rd, q = (float) Math.sqrt(a * a + b * b);
            float in = (1 - q) * Math.min(rx, rd) + lump * Noise.at(wx / 6, wd / 6, seed + id);
            int k = j * o.ax + i;
            if (in > o.area[which][k]) o.area[which][k] = in;
        }
    }

    /** The green with its hole. Its middle is levelled to height y, leaning by lx and ld (metres a metre). */
    public Land green(float x, float d, float rx, float rd, float turn, float y, float lx, float ld, float cx, float cd) {
        patch(1, x, d, rx, rd, turn, 0.7f);
        for (int j = 0; j < o.nd; j++) for (int i = 0; i < o.nx; i++) {
            float in = o.area[1][j * 2 * o.ax + i * 2], w = Noise.smooth(-7, 0.5f, in);
            if (w <= 0) continue;
            float px = i - o.half - x, pd = j - Hole.BACK - d;
            int c = j * o.nx + i;
            o.h[c] += (y + px * lx + pd * ld + 0.12f * Noise.at(px / 7, pd / 7, seed + 8) - o.h[c]) * w;
        }
        o.cupX = x + cx;
        o.cupZ = -(d + cd);
        return this;
    }

    public Land sand(float x, float d, float rx, float rd, float turn) { return sand(x, d, rx, rd, turn, 0.75f); }
    public Land sand(float x, float d, float rx, float rd, float turn, float deep) {
        float[] was = o.area[2].clone();
        java.util.Arrays.fill(o.area[2], -50);
        patch(2, x, d, rx, rd, turn, 1.1f);
        for (int j = 0; j < o.nd; j++) for (int i = 0; i < o.nx; i++) {
            float in = o.area[2][j * 2 * o.ax + i * 2];
            if (in > -2.5f) o.h[j * o.nx + i] += 0.28f * deep * Noise.smooth(-2.5f, -0.6f, in) - 1.28f * deep * Noise.smooth(-0.6f, 2, in);
        }
        for (int k = 0; k < was.length; k++) o.area[2][k] = Math.max(was[k], Math.min(o.area[2][k], -o.area[1][k] - 1));
        return this;
    }

    /** Standing water in hollows below this height. */
    public Land water(float y) { o.water = y; return this; }
    public Land pond(float x, float d, float rx, float rd, float turn) {
        return dig(x, d, rx, rd, turn, o.water - 2.2f);
    }
    private Land dig(float x, float d, float rx, float rd, float turn, float y) {
        float c = (float) Math.cos(turn), s = (float) Math.sin(turn);
        for (int j = 0; j < o.nd; j++) for (int i = 0; i < o.nx; i++) {
            float wx = i - o.half, wd = j - Hole.BACK, px = wx - x, pd = wd - d, a = (px * c + pd * s) / rx, b = (-px * s + pd * c) / rd;
            float w = 1 - Noise.smooth(0.72f, 1.12f, (float) Math.sqrt(a * a + b * b) + 0.09f * Noise.at(wx / 6, wd / 6, seed + 70));
            int k = j * o.nx + i;
            if (w > 0) o.h[k] += (Math.min(y, o.h[k]) - o.h[k]) * w;
        }
        return this;
    }

    public Land disc(float x, float d, float r, float rate) {
        float y = o.height(x, -d);
        for (int j = 0; j < o.nd; j++) for (int i = 0; i < o.nx; i++) {
            float px = i - o.half - x, pd = j - Hole.BACK - d, q = (float) Math.sqrt(px * px + pd * pd);
            float w = 1 - Noise.smooth(r, r + 4, q);
            // A very slight dome, so a ball never comes to rest on it.
            o.h[j * o.nx + i] += (y + 0.05f * (r - Math.min(q, r)) - o.h[j * o.nx + i]) * w;
        }
        o.discs.add(new float[]{x, -d, r, rate, y});
        return this;
    }

    public Land lift(float x, float d, float r, float speed, float top) {
        float y = o.height(x, -d);
        o.lifts.add(new float[]{x, -d, r, speed, Math.max(y, o.water), Math.max(y, o.water) + top});
        return this;
    }

    // ---- Things and finishing --------------------------------------------------------------------------------

    public Land put(int kind, float size, float... at) {
        for (int i = 0; i + 1 < at.length; i += 2) o.props.add(Prop.make(kind, at[i], o.height(at[i], -at[i + 1]) - 0.05f * size, -at[i + 1], size, seed + o.props.size() * 13));
        return this;
    }

    /** Scatters things over the rough, clear of play by at least gap metres. */
    public Land scatter(int kind, float size, int many, float gap) {
        int made = 0;
        for (int k = 0; k < many * 12 && made < many; k++) {
            int id = seed + k * 3 + kind * 1000;
            float x = (Noise.hash(k, 1, id) * 2 - 1) * (o.half - 4), d = -14 + Noise.hash(k, 2, id) * (o.length + 6), s = size * (0.75f + 0.55f * Noise.hash(k, 3, id));
            if (o.outside(x, -d)) continue;
            float in = Math.max(Math.max(o.inside(0, x, -d), o.inside(1, x, -d)), Math.max(o.inside(2, x, -d), o.inside(3, x, -d)));
            if (in > -gap || (Math.abs(x - o.teeX) < 7 && d < 22)) continue;
            float[] g = new float[3];
            o.ground(x, -d, g);
            if (g[0] < o.water + 0.4f || Math.hypot(g[1], g[2]) > 0.65) continue;
            boolean free = true;
            for (Prop p : o.props) if (Math.hypot(p.x - x, p.z + d) < (p.size + s) * 0.75f) free = false;
            if (!free) continue;
            o.props.add(Prop.make(kind, x, g[0] - 0.05f * s, -d, s, id));
            made++;
        }
        return this;
    }

    public Land wind(float x, float d) { o.windX = x; o.windZ = -d; return this; }

    /** Points worth aiming for between tee and hole, as x, d pairs. */
    public Land via(float... p) {
        for (int i = 0; i + 1 < p.length; i += 2) o.route.add(new float[]{p[i], -p[i + 1]});
        return this;
    }

    public Hole done() {
        o.teeY = o.height(o.teeX, o.teeZ);
        o.cupY = o.height(o.cupX, o.cupZ);
        o.route.add(0, new float[]{o.teeX, o.teeZ});
        o.route.add(new float[]{o.cupX, o.cupZ});
        // Nothing tall may stand in the line of play or right behind the flag, where it would hide ball and cup.
        for (int i = o.props.size() - 1; i >= 0; i--) {
            Prop p = o.props.get(i);
            if (p.kind == Prop.ROUND || p.kind == Prop.CONE || p.kind == Prop.POPLAR || p.kind == Prop.SPIRE || p.kind == Prop.CACTUS) if (inLine(p.x, p.z, 5.5f)) o.props.remove(i);
        }
        // Things put down before the land was finished settle on it now.
        for (Prop p : o.props) p.y = o.height(p.x, p.z) - 0.05f * p.size;
        for (float[] q : o.discs) q[4] = o.height(q[0], q[1]);
        return o;
    }

    private boolean inLine(float x, float z, float gap) {
        for (int i = 0; i + 1 < o.route.size(); i++) {
            float[] a = o.route.get(i), b = o.route.get(i + 1);
            float dx = b[0] - a[0], dz = b[1] - a[1], l = (float) Math.hypot(dx, dz);
            float t = ((x - a[0]) * dx + (z - a[1]) * dz) / l, side = Math.abs((x - a[0]) * dz - (z - a[1]) * dx) / l;
            if (t > 0 && t < l + (i + 2 == o.route.size() ? 30 : 0) && side < gap) return true;
        }
        return false;
    }
}
