package wax.gfx;

import java.util.HashMap;
import wax.sim.U;

/** Collects what is painted flat and see-through, back to front: strokes, wakes, dotted lines, signs, letters. */
public final class Paint {
    public static final int STROKE = 0, BAND = 1, DOTS = 2, DISC = 3, RING = 4, SIGN = 10;
    private static final int[] SIZES = {3, 2, 4, 3};
    private static final int STRIDE = 12;
    private final Gl g;
    private float[] v = new float[STRIDE * 12000];
    private int n, buffer = -1;
    private static HashMap<String, float[]> atlas;
    private float d0, d1, d2, d3, k0, k1, k2;

    public Paint(Gl g) {
        this.g = g;
        if (atlas != null) return;
        atlas = new HashMap<String, float[]>();
        for (String l : new String(Assets.source.read("stamps.txt")).split("\n")) {
            String[] q = l.split(" ");
            float[] f = new float[6];
            for (int i = 0; i < 6; i++) f[i] = Float.parseFloat(q[i + 1]);
            atlas.put(q[0], f);
        }
    }

    public void clear() { n = 0; }

    public Paint dye(float a, float b, float c, float cover) {
        d0 = a;
        d1 = b;
        d2 = c;
        d3 = cover;
        return this;
    }

    /** Bare cloth. */
    public Paint wax(float cover) { return dye(0.03f, 0.02f, 0, cover); }

    public Paint kind(int k, float a, float area) {
        k0 = k;
        k1 = a;
        k2 = area;
        return this;
    }

    public void corner(float x, float y, float z, float s, float t) {
        if (n + STRIDE > v.length) v = java.util.Arrays.copyOf(v, v.length * 2);
        int i = n;
        v[i] = x;
        v[i + 1] = y;
        v[i + 2] = z;
        v[i + 3] = s;
        v[i + 4] = t;
        v[i + 5] = d0;
        v[i + 6] = d1;
        v[i + 7] = d2;
        v[i + 8] = d3;
        v[i + 9] = k0;
        v[i + 10] = k1;
        v[i + 11] = k2;
        n += STRIDE;
    }

    /** A strip from one place to another, both on height z: uv runs 0..len along it and -1..1 across. */
    public void line(float x0, float y0, float x1, float y1, float z, float half0, float half1, float u0, float u1, float cover0, float cover1) {
        float dx = x1 - x0, dy = y1 - y0, l = U.sqrt(dx * dx + dy * dy);
        if (l < 1e-5f) return;
        float nx = -dy / l, ny = dx / l, keep = d3;
        d3 = keep * cover0;
        corner(x0 - nx * half0, y0 - ny * half0, z, u0, -1);
        corner(x0 + nx * half0, y0 + ny * half0, z, u0, 1);
        d3 = keep * cover1;
        corner(x1 - nx * half1, y1 - ny * half1, z, u1, -1);
        corner(x1 - nx * half1, y1 - ny * half1, z, u1, -1);
        d3 = keep * cover0;
        corner(x0 + nx * half0, y0 + ny * half0, z, u0, 1);
        d3 = keep * cover1;
        corner(x1 + nx * half1, y1 + ny * half1, z, u1, 1);
        d3 = keep;
    }

    // A line through many places without seams: x, y, half width and cover of each.
    private float[] road = new float[4 * 64];
    private int stops;

    public Paint from() {
        stops = 0;
        return this;
    }

    public void to(float x, float y, float half, float cover) {
        if (stops > 0) {
            float dx = x - road[stops * 4 - 4], dy = y - road[stops * 4 - 3];
            if (dx * dx + dy * dy < 1e-6f) return;
        }
        if (stops * 4 + 4 > road.length) road = java.util.Arrays.copyOf(road, road.length * 2);
        int o = stops++ * 4;
        road[o] = x;
        road[o + 1] = y;
        road[o + 2] = half;
        road[o + 3] = cover;
    }

    /** Lays the line down; along runs from 0 by the distance times rate. */
    public void lay(float z, float rate) {
        float keep = d3, plx = 0, ply = 0, prx = 0, pry = 0, run = 0;
        for (int i = 0; i < stops; i++) {
            int o = i * 4, a = Math.max(0, i - 1) * 4, b = Math.min(stops - 1, i + 1) * 4;
            float ux = road[o] - road[a], uy = road[o + 1] - road[a + 1], vx = road[b] - road[o], vy = road[b + 1] - road[o + 1];
            float lu = U.sqrt(ux * ux + uy * uy), lv = U.sqrt(vx * vx + vy * vy);
            float tx = (lu > 0 ? ux / lu : 0) + (lv > 0 ? vx / lv : 0), ty = (lu > 0 ? uy / lu : 0) + (lv > 0 ? vy / lv : 0), l = Math.max(1e-4f, U.sqrt(tx * tx + ty * ty));
            float half = road[o + 2] / Math.max(0.6f, i == 0 || i == stops - 1 ? 1 : l / 2), nx = -ty / l * half, ny = tx / l * half;
            float lx = road[o] - nx, ly = road[o + 1] - ny, rx = road[o] + nx, ry = road[o + 1] + ny, c0 = i == 0 ? 0 : road[o - 1], c1 = road[o + 3], at = run + lu * rate;
            if (i > 0) {
                d3 = keep * c0;
                corner(plx, ply, z, run, -1);
                corner(prx, pry, z, run, 1);
                d3 = keep * c1;
                corner(lx, ly, z, at, -1);
                corner(lx, ly, z, at, -1);
                d3 = keep * c0;
                corner(prx, pry, z, run, 1);
                d3 = keep * c1;
                corner(rx, ry, z, at, 1);
            }
            plx = lx;
            ply = ly;
            prx = rx;
            pry = ry;
            run = at;
        }
        d3 = keep;
    }

    public void disc(float x, float y, float z, float r) { box(x, y, z, r, 0, -1, -1, 1, 1); }

    private void box(float x, float y, float z, float r, float turn, float u0, float v0, float u1, float v1) {
        float c = U.cos(turn) * r, s = U.sin(turn) * r;
        // turn runs clockwise, like headings do.
        float ax = x - c - s, ay = y + s - c, bx = x + c - s, by = y - s - c, ex = x - c + s, ey = y + s + c, fx = x + c + s, fy = y - s + c;
        corner(ax, ay, z, u0, v0);
        corner(bx, by, z, u1, v0);
        corner(ex, ey, z, u0, v1);
        corner(bx, by, z, u1, v0);
        corner(fx, fy, z, u1, v1);
        corner(ex, ey, z, u0, v1);
    }

    /** A sign from the atlas, r is half its size; up is towards +y when flip is false (the sea), towards -y when true (the screen). */
    public void sign(String name, float x, float y, float z, float r, float turn, boolean flip, float grow, float area) {
        float[] f = atlas.get("@" + name);
        kind(SIGN, grow, area);
        float u0 = f[0] / 1024, u1 = (f[0] + f[2]) / 1024, v0 = f[1] / 1536, v1 = (f[1] + f[3]) / 1536;
        if (flip) box(x, y, z, r, -turn, u0, v0, u1, v1);
        else box(x, y, z, r, turn, u0, v1, u1, v0);
    }

    /** A part of a figure: like a sign, and mirrored left to right when asked. */
    public void piece(String name, float x, float y, float z, float r, float turn, boolean flip, boolean mirror, float grow) {
        float[] f = atlas.get("@" + name);
        kind(SIGN, grow, 0);
        float u0 = f[0] / 1024, u1 = (f[0] + f[2]) / 1024, v0 = f[1] / 1536, v1 = (f[1] + f[3]) / 1536;
        if (mirror) {
            float q = u0;
            u0 = u1;
            u1 = q;
        }
        if (flip) box(x, y, z, r, -turn, u0, v0, u1, v1);
        else box(x, y, z, r, turn, u0, v1, u1, v0);
    }

    public static float width(String s, float size) {
        float w = 0;
        for (int i = 0; i < s.length(); i++) {
            float[] f = atlas.get(s.substring(i, i + 1));
            w += f == null ? 0.32f : f[5];
        }
        return w * size;
    }

    /** The plain print, for everything that has to be read. */
    public static float wide(String s, float size) {
        float w = 0;
        for (int i = 0; i < s.length(); i++) {
            float[] f = atlas.get("~" + s.charAt(i));
            w += f == null ? 0.30f : f[5];
        }
        return w * size;
    }

    /** A line of print: x is its left end, its middle or its right end for at 0, 1 and 2; y the foot of the line. */
    public void print(String s, float x, float y, float size, int at) {
        x -= wide(s, size) * at / 2;
        kind(SIGN, 0, 0);
        for (int i = 0; i < s.length(); i++) {
            float[] f = atlas.get("~" + s.charAt(i));
            if (f == null) { x += 0.30f * size; continue; }
            float k = size / 48, x0 = x - f[4] * size, x1 = x0 + f[2] * k, y0 = y - 49 * k, y1 = y0 + f[3] * k;
            float u0 = f[0] / 1024, u1 = (f[0] + f[2]) / 1024, v0 = f[1] / 1536, v1 = (f[1] + f[3]) / 1536;
            corner(x0, y0, 0, u0, v0);
            corner(x1, y0, 0, u1, v0);
            corner(x0, y1, 0, u0, v1);
            corner(x1, y0, 0, u1, v0);
            corner(x1, y1, 0, u1, v1);
            corner(x0, y1, 0, u0, v1);
            x += f[5] * size;
        }
    }

    /** Letters on the screen (y down): x is the middle, y the foot of the line. */
    public void text(String s, float x, float y, float size, float grow, float area) {
        x -= width(s, size) / 2;
        kind(SIGN, grow, area);
        for (int i = 0; i < s.length(); i++) {
            float[] f = atlas.get(s.substring(i, i + 1));
            if (f == null) { x += 0.32f * size; continue; }
            float k = size / 64, x0 = x - f[4] * size, x1 = x0 + f[2] * k, y0 = y - 60 * k, y1 = y0 + f[3] * k;
            float u0 = f[0] / 1024, u1 = (f[0] + f[2]) / 1024, v0 = f[1] / 1536, v1 = (f[1] + f[3]) / 1536;
            corner(x0, y0, 0, u0, v0);
            corner(x1, y0, 0, u1, v0);
            corner(x0, y1, 0, u0, v1);
            corner(x1, y0, 0, u1, v0);
            corner(x1, y1, 0, u1, v1);
            corner(x0, y1, 0, u0, v1);
            x += f[5] * size;
        }
    }

    public void draw(Cloth c, float[] view) {
        if (n == 0) return;
        c.use(c.paint, view);
        if (buffer < 0) buffer = g.buffer(v, n, true);
        else g.update(buffer, v, n);
        g.bind(buffer, 0, SIZES, false);
        g.unbind(SIZES.length);
        g.triangles(0, n / STRIDE);
    }
}
