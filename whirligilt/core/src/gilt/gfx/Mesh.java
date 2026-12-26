package gilt.gfx;

import gilt.sim.Design;
import gilt.sim.Dish;
import java.util.Arrays;

/** Turned and carved shapes, as triangles of place, normal and four more numbers. */
final class Mesh {
    float[] d = new float[1 << 16];
    int n;
    static final int[] PARTS = {3, 3, 4};

    private void put(float... v) {
        if (n + v.length > d.length) d = Arrays.copyOf(d, d.length * 2);
        for (float f : v) d[n++] = f;
    }
    int corners() { return n / 10; }

    // ---- Tops ----
    /** The outline from foot to handle: radius, height, matter from here on (0 crown, 1 lacquer, 2 gold, 3 shell, 4 second colour), teeth. */
    private float[] line = new float[400];
    private int points;
    private void to(double r, double z, int kind, double teeth) { line[points * 4] = (float) (r / 1000); line[points * 4 + 1] = (float) (z / 1000); line[points * 4 + 2] = kind; line[points * 4 + 3] = (float) teeth; points++; }
    private void curve(double r0, double z0, double cr, double cz, double r1, double z1, int k, int steps, double teeth) {
        for (int i = 1; i <= steps; i++) { double t = i / (double) steps, u = 1 - t; to(u * u * r0 + 2 * u * t * cr + t * t * r1, u * u * z0 + 2 * u * t * cz + t * t * z1, k, teeth); }
    }

    /** Where the crown picture ends, in metres. */
    static float crownRadius(Design g) { return (float) (g.radius * (g.shape == Design.DRUM ? 0.90 : g.shape == Design.ACORN ? 0.93 : 0.95)) / 1000; }

    static Mesh top(Design g, int around) {
        Mesh m = new Mesh();
        double R = g.radius, E = g.edge, T = g.tall, f = g.foot, C = crownRadius(g) * 1000;
        // Foot: a metal pin; a broad foot is a plain disc with a round edge.
        double fr = Math.max(1.3, f * 0.62), sag = f - Math.sqrt(Math.max(0, f * f - fr * fr * 0.98));
        m.to(0, 0, 2, 0);
        for (int i = 1; i <= 5; i++) { double r = fr * i / 5; m.to(r, f - Math.sqrt(Math.max(0, f * f - r * r * 0.98)), 2, 0); }
        double z = sag + 2.2; m.to(fr, z, 2, 0); m.to(fr * 1.05, z, 4, 0);
        double top;
        switch (g.shape) {
            case Design.PLATE:
                m.curve(fr * 1.05, z, R * .28, E * .78, R * .86, E - 2.0, 1, 8, 0); m.to(R * .97, E - 1.4, 2, 1); m.curve(R * .97, E - 1.4, R * 1.02, E, R * .97, E + 1.6, 2, 5, 1);
                m.to(C, E + 2.0, 0, 1); m.curve(C, E + 2.0, C * .6, E + 3.6, 5.4, E + 5.0, 0, 9, .5); top = E + 5.0; break;
            case Design.ACORN:
                m.curve(fr * 1.05, z, R * .62, E * .52, R * .94, E - 1.5, 1, 9, 0); m.to(R, E - .8, 2, 0); m.to(R, E + 1.4, 2, 0); m.to(R * .985, E + 1.6, 1, 0); m.curve(R * .985, E + 1.6, R * .985, E + 3.4, C, E + 4.0, 1, 3, 0);
                m.to(C, E + 4.0, 0, 0); m.curve(C, E + 4.0, C * .80, E + 12.5, 5.2, E + 14.0, 0, 12, 0); top = E + 14; break;
            case Design.DRUM:
                m.curve(fr * 1.05, z, R * .55, E * .42, R * .90, E - 5.5, 1, 7, 0); m.to(R * .98, E - 4.8, 2, 1); m.to(R, E - 4.2, 2, 1); m.to(R, E - 3.0, 2, 1); m.to(R, E - 3.0, 4, 1); m.to(R, E + 3.4, 4, 1); m.to(R, E + 3.4, 2, 1); m.curve(R, E + 4.4, R, E + 5.6, C, E + 5.8, 2, 4, 1);
                m.to(C, E + 5.8, 0, 0); m.curve(C, E + 5.8, C * .6, E + 7.0, 5.4, E + 7.4, 0, 8, 0); top = E + 7.4; break;
            case Design.SAUCER:
                m.curve(fr * 1.05, z, R * .70, E * .30, R * .95, E - 1.4, 1, 9, .2); m.to(R * .99, E - .8, 2, 1); m.curve(R * .99, E - .8, R * 1.02, E + .6, R * .97, E + 1.8, 2, 4, 1);
                m.to(C, E + 1.8, 0, 1); m.curve(C, E + 1.8, C * .62, E - 1.2, 7.5, E + 2.6, 0, 9, .4); m.curve(7.5, E + 2.6, 5.6, E + 4.0, 5.0, E + 6.5, 4, 4, 0); top = E + 6.5; break;
            case Design.SNAIL:
                m.curve(fr * 1.05, z, R * .80, E * .40, R * .97, E - 2.6, 1, 8, .2); m.to(R, E - 2.2, 4, 1); m.to(R, E + 2.4, 4, 1); m.to(R, E + 2.4, 2, 1); m.curve(R, E + 2.4, R, E + 4.2, C, E + 4.6, 2, 4, 1);
                m.to(C, E + 4.6, 0, 1); m.curve(C, E + 4.6, C * .62, T - 3.0, 4.6, T - 4.2, 0, 9, .3); top = T - 4.2; break;
            default:
                m.curve(fr * 1.05, z, R * .46, E * .55, R * .93, E - 2.4, 1, 9, 0); m.to(R * .99, E - 1.8, 2, 1); m.curve(R * .99, E - 1.8, R * 1.02, E, R * .985, E + 2.0, 2, 5, 1); m.to(R * .96, E + 2.4, 4, 1); m.to(C, E + 2.8, 4, 1);
                m.to(C, E + 2.8, 0, .8); m.curve(C, E + 2.8, C * .70, E + 7.2, 5.4, E + 8.6, 0, 10, .3); top = E + 8.6;
        }
        if (g.shape == Design.SNAIL) m.curve(4.6, top, 4.4, T, 0, T, 2, 6, 0);
        else {
            // Handle: collar, waist and a small knob.
            double k = T - top; m.to(5.0, top, 2, 0); m.curve(5.0, top, 5.0, top + 1.5, 3.0, top + 1.8, 2, 3, 0); m.to(3.0, top + 1.8, 4, 0); m.curve(3.0, top + 1.8, 2.2, top + k * .45, 2.9, top + k * .62, 4, 5, 0);
            double b = Math.min(3.7, k * .22 + 1.6), c = T - b; m.to(2.6, c - b * .72, 2, 0);
            for (int i = 0; i <= 8; i++) { double a = -0.95 + (Math.PI / 2 + 0.95) * i / 8; m.to(i == 8 ? 0 : b * Math.cos(a), c + b * Math.sin(a), 2, 0); }
        }
        m.turn(around);
        return m;
    }

    private void turn(int around) {
        for (int i = 0; i + 1 < points; i++) {
            int a = i * 4, b = a + 4;
            if (Math.abs(line[a] - line[b]) + Math.abs(line[a + 1] - line[b + 1]) < 1e-7) continue;
            float kind = line[b + 2];
            float[] na = normal(i, true), nb = normal(i + 1, false);
            for (int k = 0; k < around; k++) {
                double t0 = 2 * Math.PI * k / around, t1 = 2 * Math.PI * (k + 1) / around;
                corner(a, na, t0, kind, i); corner(a, na, t1, kind, i); corner(b, nb, t1, kind, i + 1);
                corner(a, na, t0, kind, i); corner(b, nb, t1, kind, i + 1); corner(b, nb, t0, kind, i + 1);
            }
        }
    }
    private void corner(int a, float[] nn, double t, float kind, int at) {
        float c = (float) Math.cos(t), s = (float) Math.sin(t);
        put(line[a] * c, line[a] * s, line[a + 1], nn[0] * c, nn[0] * s, nn[1], kind, at / (float) points, (float) t, line[a + 3]);
    }
    private float[] normal(int i, boolean next) {
        // Averages the two neighbouring slopes unless they meet at a sharp corner.
        float[] a = slope(i - 1), b = slope(i), use = next ? b : a, other = next ? a : b;
        if (use == null) use = other;
        if (other == null || use == null) return use == null ? new float[]{0, 1} : use;
        if (a[0] * b[0] + a[1] * b[1] < 0.72) return use;
        float x = a[0] + b[0], z = a[1] + b[1], l = (float) Math.sqrt(x * x + z * z);
        return new float[]{x / l, z / l};
    }
    private float[] slope(int i) {
        int step = 1;
        if (i < 0 || i + 1 >= points) return null;
        float dr = line[i * 4 + 4] - line[i * 4], dz = line[i * 4 + 5] - line[i * 4 + 1], l = (float) Math.sqrt(dr * dr + dz * dz);
        if (l < 1e-7) return i > 0 ? slope(i - 1) : null;
        return new float[]{dz / l, -dr / l};
    }

    // ---- Bowls ----
    /** aMore: place in the picture (2), gold lip, spare. */
    static Mesh dish(Dish d, int around, int rings) {
        Mesh m = new Mesh();
        int extra = 6; float[][] row = new float[rings + 1 + extra][];
        for (int j = 0; j <= rings + extra; j++) {
            row[j] = new float[(around + 1) * 10];
            for (int i = 0; i <= around; i++) {
                double a = 2 * Math.PI * i / around, ca = Math.cos(a), sa = Math.sin(a), R = d.rim(a), g = d.gap(a), lip = 0;
                double x, y, z; double[] n = new double[3];
                if (j <= rings) {
                    double q = Math.pow(j / (double) rings, 0.85); x = ca * R * q; y = sa * R * q; z = d.height(x, y); d.normal(x * 0.995, y * 0.995, n);
                } else {
                    int k = j - rings - 1; double t = k / (double) (extra - 1);
                    double w = 0.0075, zr = d.height(ca * R, sa * R);
                    if (k < extra - 1) { double u = k / (double) (extra - 2) * Math.PI; x = R + w * (0.5 - 0.5 * Math.cos(u)); z = zr + 0.0028 * Math.sin(u) * (1 - g); n[0] = -Math.cos(u) * ca; n[1] = -Math.cos(u) * sa; n[2] = 0.35 + Math.sin(u); }
                    else { x = R * 0.80 + w; z = Dish.TABLE; n[0] = ca; n[1] = sa; n[2] = -0.2; }
                    y = x * sa; x = x * ca; double l = Math.sqrt(n[0] * n[0] + n[1] * n[1] + n[2] * n[2]); n[0] /= l; n[1] /= l; n[2] /= l;
                    lip = k < extra - 1 ? 1 - Math.min(1, g * 1.6) : 0;
                }
                double q = Math.sqrt(x * x + y * y) / R * 0.86 * 0.5; int o = i * 10;
                row[j][o] = (float) x; row[j][o + 1] = (float) y; row[j][o + 2] = (float) z; row[j][o + 3] = (float) n[0]; row[j][o + 4] = (float) n[1]; row[j][o + 5] = (float) n[2];
                row[j][o + 6] = (float) (0.5 + ca * q); row[j][o + 7] = (float) (0.5 - sa * q); row[j][o + 8] = (float) lip;
                // How far it is from the top of a hill or ridge (or, 1 more, from the bottom of a well), for the lines that show it.
                row[j][o + 9] = j > rings ? 9 : d.hill > 0 ? (float) Math.hypot(x, y) : d.hill < 0 ? 1 + (float) Math.hypot(x, y) : d.twin > 0 ? (float) Math.abs(y) : 9;
            }
        }
        for (int j = 0; j < rings + extra; j++) for (int i = 0; i < around; i++) {
            m.copy(row[j], i); m.copy(row[j + 1], i); m.copy(row[j + 1], i + 1); m.copy(row[j], i); m.copy(row[j + 1], i + 1); m.copy(row[j], i + 1);
        }
        return m;
    }
    private void copy(float[] r, int i) { if (n + 10 > d.length) d = Arrays.copyOf(d, d.length * 2); System.arraycopy(r, i * 10, d, n, 10); n += 10; }

    /** A flat sheet of table, x0..x1 by y0..y1, with the picture over all of it. */
    static Mesh sheet(float x0, float y0, float x1, float y1, float z) {
        Mesh m = new Mesh(); float[][] c = {{x0, y0, 0, 1}, {x1, y0, 1, 1}, {x1, y1, 1, 0}, {x0, y0, 0, 1}, {x1, y1, 1, 0}, {x0, y1, 0, 0}};
        for (float[] q : c) m.put(q[0], q[1], z, 0, 0, 1, q[2], q[3], 0, 9);
        return m;
    }
}
