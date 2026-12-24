package penny.gfx;

import penny.sim.Layout;

/** One layout bent out of tin: the tray with its printed landscape, the track, the bridges and the turning discs. */
public final class Board {
    /** How far the tray reaches past the cells. */
    public static final float EDGE = .42f;
    static final float RAIL = .075f;
    public final Layout lay;
    public final Mesh plate = new Mesh(), rim = new Mesh(), bed = new Mesh(), rails = new Mesh(), walls = new Mesh(), rods = new Mesh();
    /** For each point and state the disc with its bit of track, heel to the south. */
    public final Mesh[][] discs;
    /** Where each station's keeper stands: beside the house or before it, never on a track; null where there is no room. */
    public final float[][] keepers;
    private final Toys toys;

    public Board(Layout l, Toys toys, int seed) {
        lay = l;
        this.toys = toys;
        tray(seed);
        for (Layout.Rail r : l.rails) if (r.inside < 0) {
            ribbon(bed, r, 0, r.len);
            steel(rails, r.x, r.y, r.z, toys.part("steel"));
            viaduct(r);
        }
        keepers = new float[l.ends.size()][];
        for (int i = 0; i < keepers.length; i++) keepers[i] = keeper(l.ends.get(i));
        discs = new Mesh[l.points.size()][];
        for (int i = 0; i < discs.length; i++) {
            Layout.Point p = l.points.get(i);
            int look = p.clockwork ? 1 : l.groups[i].length == 1 ? 0 : 2 + rank(l, i) % 2;
            discs[i] = new Mesh[] {disc(look, p.a - p.heel & 3), disc(look, p.b - p.heel & 3)};
            if (l.groups[i].length > 1 && l.groups[i][0] == i) for (int k = 1; k < l.groups[i].length; k++) rod(p, l.points.get(l.groups[i][k]), rank(l, i) % 2);
        }
    }

    private float[] keeper(Layout.End e) {
        float x = e.cx + .5f, z = e.cy + .5f;
        float[][] at = {{.68f, .36f}, {-.68f, .36f}, {.2f, .82f}, {-.2f, .82f}, {.68f, .05f}, {-.68f, .05f}};
        for (float[] a : at) {
            float px = x + a[0], pz = z + a[1];
            if (px < -.12f || px > lay.w + .12f || pz > lay.h + .3f) continue;
            int cx = (int) Math.floor(px), cy = (int) Math.floor(pz);
            if (cx < 0 || cx >= lay.w || cy >= lay.h || lay.arms[cy][cx] == 0) return new float[] {px, pz};
        }
        // Tracks all round: better nobody than a coat under the roof.
        return null;
    }

    /** The how manieth pair of joined discs this is. */
    private static int rank(Layout l, int i) {
        int n = 0;
        for (int k = 0; k < l.groups[i][0]; k++) if (l.groups[k].length > 1 && l.groups[k][0] == k) n++;
        return n;
    }

    private void tray(int seed) {
        float x0 = -EDGE, z0 = -EDGE, x1 = lay.w + EDGE, z1 = lay.h + EDGE, W = 6.9f, H = W * 1.75f;
        java.util.Random r = new java.util.Random(seed * 77L + 5);
        float u = r.nextFloat() * (1 - (x1 - x0) / W), v = r.nextFloat() * (1 - (z1 - z0) / H), uw = (x1 - x0) / W, vh = (z1 - z0) / H;
        plate.quad(Mesh.v(x0, 0, z0), Mesh.v(x1, 0, z0), Mesh.v(x1, 0, z1), Mesh.v(x0, 0, z1), new float[] {u, v, u + uw, v + vh});
        // A rolled edge with round corners: an inner slope, a bead, and the outside down to the table.
        float[][] prof = {{0, 0}, {.03f, .05f}, {.05f, .115f}, {.08f, .145f}, {.115f, .15f}, {.15f, .125f}, {.165f, .08f}, {.165f, -.12f}, {.17f, -.2f}};
        int n = 4 * 9;
        float[][][] p = new float[prof.length][n + 1][], uv = new float[prof.length][n + 1][];
        float[] red = toys.part("red"), st = toys.part("brass");
        float round = .22f;
        for (int j = 0; j < prof.length; j++)
            for (int i = 0; i <= n; i++) {
                int q = (i / 9) % 4;
                double a = Math.PI / 2 * (q + (i % 9) / 8.0) + Math.PI;
                float cx = q == 0 || q == 3 ? x0 + round : x1 - round, cz = q < 2 ? z0 + round : z1 - round, k = round + prof[j][0];
                p[j][i] = Mesh.v(cx + (float) Math.cos(a) * k, prof[j][1], cz + (float) Math.sin(a) * k);
                float[] c = red;
                uv[j][i] = Mesh.v(c[0] + (c[2] - c[0]) * ((i % 9) / 9f), c[1] + (c[3] - c[1]) * j / prof.length);
            }
        rim.grid(p, uv, false);
        float[][] bead = new float[n][];
        for (int i = 0; i < n; i++) bead[i] = Mesh.v(p[1][i][0], .03f, p[1][i][2]);
        rim.wire(bead, .018f, 6, st, true);
    }

    private static float[] normal(float[] x, float[] z, int i) {
        int a = Math.max(0, i - 1), b = Math.min(x.length - 1, i + 1);
        float dx = x[b] - x[a], dz = z[b] - z[a], l = (float) Math.sqrt(dx * dx + dz * dz);
        return new float[] {-dz / l, dx / l};
    }

    private void ribbon(Mesh m, Layout.Rail r, int from, int to) {
        float[][] prof = {{-.262f, .002f, 0}, {-.235f, .016f, .06f}, {.235f, .016f, .94f}, {.262f, .002f, 1}};
        int step = 2, n = (to - from) / step + 1;
        float[][][] p = new float[4][n][], uv = new float[4][n][];
        for (int j = 0; j < 4; j++)
            for (int i = 0; i < n; i++) {
                int k = i == n - 1 ? to : from + i * step;
                float[] q = normal(r.x, r.z, k);
                p[j][i] = Mesh.v(r.x[k] + q[0] * prof[j][0], r.y[k] + prof[j][1], r.z[k] + q[1] * prof[j][0]);
                // Whole sleepers from end to end.
                uv[j][i] = Mesh.v(Math.max(1, Math.round(r.len / 32f * 6)) / 4f * k / r.len, prof[j][2]);
            }
        m.grid(p, uv, false);
    }

    private static final float[][] HEAD = {{-.027f, 0}, {-.021f, .043f}, {-.012f, .056f}, {.012f, .056f}, {.021f, .043f}, {.027f, 0}};

    private static void steel(Mesh m, float[] x, float[] y, float[] z, float[] c) {
        int step = x.length > 8 ? 2 : 1, n = (x.length - 1) / step + 1;
        if ((n - 1) * step < x.length - 1) n++;
        for (int s = -1; s <= 1; s += 2) {
            float[][][] p = new float[HEAD.length][n][], uv = new float[HEAD.length][n][];
            for (int j = 0; j < HEAD.length; j++)
                for (int i = 0; i < n; i++) {
                    int k = Math.min(x.length - 1, i * step);
                    float[] q = normal(x, z, k);
                    float o = s * .105f + HEAD[j][0];
                    p[j][i] = Mesh.v(x[k] + q[0] * o, y[k] + .016f + HEAD[j][1], z[k] + q[1] * o);
                    uv[j][i] = Mesh.v(c[0] + (c[2] - c[0]) * (k % 40) / 40f, c[1] + (c[3] - c[1]) * j / HEAD.length);
                }
            m.grid(p, uv, false);
        }
    }

    /** Side plates of raised track, left open where the other line passes below. */
    private void viaduct(Layout.Rail r) {
        float[] red = toys.part("red"), cream = toys.part("cream"), brass = toys.part("brass");
        for (int s = -1; s <= 1; s += 2) {
            int from = -1;
            for (int k = 0; k <= r.len; k++) {
                boolean up = r.y[k] > .012f;
                if (up && from < 0) from = k;
                if (from >= 0 && (!up || k == r.len)) {
                    int n = (k - from) / 2 + 1, top = from;
                    for (int q = from; q < k; q++) if (r.y[q] > r.y[top]) top = q;
                    int mid = 0, c = 0;
                    for (int q = from; q < k; q++) if (r.y[q] > .555f) {
                        mid += q;
                        c++;
                    }
                    mid = c > 0 ? mid / c : top;
                    float[][][] p = new float[2][n][], uv = new float[2][n][];
                    float[][] edge = new float[n][];
                    for (int i = 0; i < n; i++) {
                        int q = Math.min(k - 1, from + i * 2);
                        float[] m = normal(r.x, r.z, q);
                        float ox = r.x[q] + m[0] * s * .25f, oz = r.z[q] + m[1] * s * .25f, d = Math.abs(q - mid) / 32f;
                        // An arch over the lower line.
                        float low = d < .4f ? Math.max(0, r.y[q] - .06f - .1f * (1 - (float) Math.sqrt(Math.max(0, 1 - d * d / .16f)))) : 0;
                        if (d >= .36f && d < .4f) low *= (.4f - d) / .04f;
                        p[0][i] = Mesh.v(ox, r.y[q] + .01f, oz);
                        p[1][i] = Mesh.v(ox, Math.min(low, r.y[q]), oz);
                        uv[0][i] = Mesh.v(red[0] + (red[2] - red[0]) * (i % 16) / 16f, red[1]);
                        uv[1][i] = Mesh.v(red[0] + (red[2] - red[0]) * (i % 16) / 16f, red[1] + (red[3] - red[1]) * (r.y[q] - low));
                        edge[i] = Mesh.v(ox, r.y[q] + .03f, oz);
                    }
                    if (n > 2) {
                        walls.grid(p, uv, false);
                        walls.wire(edge, .02f, 6, cream, false);
                        for (int i = 4; i < n - 2; i += 6) if (r.y[Math.min(k - 1, from + i * 2)] > .1f)
                            walls.turned(edge[i][0], edge[i][1] - .06f, edge[i][2], 0, new float[] {.012f, 0, .022f, .035f, .012f, .06f}, 8, brass);
                    }
                    from = -1;
                }
            }
        }
    }

    private Mesh disc(int look, int out) {
        Mesh m = new Mesh();
        float[] top = toys.part("disc" + look), edge = toys.part(look == 1 ? "steel" : "brass"), ink = toys.part("ink");
        float y = .03f, rad = .47f;
        m.plate(0, y, 0, rad, 48, top, true);
        m.plate(0, y - .035f, 0, rad, 32, toys.part("ink"), false);
        m.turned(0, 0, 0, 0, new float[] {rad - .01f, y - .001f, rad + .006f, y + .018f, rad + .022f, y + .012f, rad + .026f, y - .012f, rad + .01f, y - .036f, rad - .01f, y - .036f}, 48, edge);
        if (look == 1) for (int i = 0; i < 16; i++) {
            double a = Math.PI * 2 * i / 16;
            float c = (float) Math.cos(a), s = (float) Math.sin(a);
            // Teeth stand proud of the edge, so that it reads as a cog.
            m.turned(c * (rad + .02f), y - .03f, s * (rad + .02f), 0, new float[] {.034f, 0, .034f, .04f, .02f, .052f, 0, .052f}, 8, edge);
        }
        int n = 20;
        float[] x = new float[n + 1], h = new float[n + 1], z = new float[n + 1];
        for (int i = 0; i <= n; i++) {
            float t = i / (float) n;
            if (out == 2) z[i] = .5f - t;
            else {
                double a = t * Math.PI / 2;
                int s = out == 1 ? -1 : 1;
                x[i] = s * (.5f - .5f * (float) Math.cos(a));
                z[i] = .5f - .5f * (float) Math.sin(a);
            }
            h[i] = y - .012f;
        }
        float[][][] p = new float[2][n + 1][], uv = new float[2][n + 1][];
        for (int j = 0; j < 2; j++) for (int i = 0; i <= n; i++) {
            float[] q = normal(x, z, i);
            float o = j == 0 ? -.175f : .175f;
            p[j][i] = Mesh.v(x[i] + q[0] * o, y + .004f, z[i] + q[1] * o);
            uv[j][i] = Mesh.v(ink[0] + (ink[2] - ink[0]) * i / n, ink[1] + (ink[3] - ink[1]) * j);
        }
        m.grid(p, uv, false);
        steel(m, x, h, z, toys.part("steel"));
        return m;
    }

    /** The rod that joins two discs, laid flat over the landscape. */
    private void rod(Layout.Point a, Layout.Point b, int look) {
        float ax = a.cx + .5f, az = a.cy + .5f, bx = b.cx + .5f, bz = b.cy + .5f;
        float[] c = toys.part(look == 0 ? "red" : "disc1");
        if (look == 1) c = new float[] {c[0] + .045f, c[1] + .045f, c[0] + .07f, c[1] + .07f};
        // Between discs in one line the rod runs beside the track, not along it.
        if (ax == bx) {
            float s = ax > lay.w / 2f ? -.36f : .36f;
            ax += s;
            bx += s;
        } else if (az == bz) {
            float s = az > lay.h / 2f ? -.36f : .36f;
            az += s;
            bz += s;
        }
        rods.wire(new float[][] {{ax, .02f, az}, {(ax * 2 + bx) / 3, .02f, (az * 2 + bz) / 3}, {(ax + bx * 2) / 3, .02f, (az + bz * 2) / 3}, {bx, .02f, bz}}, .05f, 8, c, false);
        for (int i = 1; i < 4; i++) rods.turned(ax + (bx - ax) * i / 4, .03f, az + (bz - az) * i / 4, 0, new float[] {.07f, -.02f, .07f, .03f, .05f, .045f, 0, .05f}, 14, toys.part("cream"));
    }

    public Mesh[] all() {
        java.util.List<Mesh> l = new java.util.ArrayList<Mesh>();
        l.add(plate);
        l.add(rim);
        l.add(bed);
        l.add(rails);
        l.add(walls);
        l.add(rods);
        for (Mesh[] d : discs) for (Mesh m : d) l.add(m);
        return l.toArray(new Mesh[0]);
    }
}
