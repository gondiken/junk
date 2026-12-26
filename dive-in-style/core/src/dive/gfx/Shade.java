package dive.gfx;

import dive.sim.Body;

/** A body in one colour and few strokes: the picture in the water, and the small divers on trophies and signs. */
public final class Shade {
    private static final int[][] LIMB = {{Body.SHO1, Body.ELB1, Body.WRI1, Body.FIN1}, {Body.HIPJ1, Body.KNE1, Body.ANK1, Body.TOE1}, {Body.HIPJ0, Body.KNE0, Body.ANK0, Body.TOE0}, {Body.SHO0, Body.ELB0, Body.WRI0, Body.FIN0}};
    private static final float[][] WIDE = {{0.115f, 0.092f, 0.055f, 0.030f}, {0.215f, 0.125f, 0.065f, 0.040f}, {0.215f, 0.125f, 0.065f, 0.040f}, {0.115f, 0.092f, 0.055f, 0.030f}};

    private Shade() { }

    public static void draw(Pen p, Body b, float yaw, int col, int gap) {
        float c = (float) Math.cos(yaw), s = (float) Math.sin(yaw);
        for (int i = 0; i < 4; i++) {
            if (i == 2) trunk(p, b, c, s, col);
            for (int pass = i >= 2 && gap != 0 ? 0 : 1; pass < 2; pass++) for (int j = 0; j < 3; j++) {
                int u = LIMB[i][j], v = LIMB[i][j + 1];
                float g = pass == 0 ? (j == 0 ? 0.0f : 0.035f) : 0;
                taper(p, b.x[u] * c + b.z[u] * s, b.y[u], b.x[v] * c + b.z[v] * s, b.y[v], WIDE[i][j] + g, WIDE[i][j + 1] + g, pass == 0 ? gap : col);
            }
        }
    }

    private static void trunk(Pen p, Body b, float c, float s, int col) {
        float px = b.x[Body.PELVIS] * c, py = b.y[Body.PELVIS], wx = b.x[Body.WAIST] * c, wy = b.y[Body.WAIST], nx = b.x[Body.NECKB] * c, ny = b.y[Body.NECKB], hx = b.x[Body.HEAD] * c, hy = b.y[Body.HEAD];
        p.stroke(new float[]{px, py - 0.06f, wx, wy, nx, ny}, 0.27f, 0.20f, 0.17f, col);
        taper(p, wx + (nx - wx) * 0.5f, wy + (ny - wy) * 0.5f, nx, ny, 0.24f, 0.20f, col);
        taper(p, nx, ny, hx, hy, 0.12f, 0.12f, col);
        p.oval(hx, hy, 0.125f, 0.135f, col);
    }

    private static final float[] ax = new float[12], ay = new float[12], bx = new float[12], by = new float[12];

    private static void taper(Pen p, float x0, float y0, float x1, float y1, float w0, float w1, int col) {
        float dx = x1 - x0, dy = y1 - y0, l = (float) Math.sqrt(dx * dx + dy * dy);
        if (l < 1e-3f) return;
        dx /= l;
        dy /= l;
        int n = 0;
        for (int i = 0; i < 8; i++) {
            float t = i < 4 ? 0 : 1, a = (i < 4 ? 3 - i : i - 4) / 3f * 1.45f, w = (i < 4 ? w0 : w1) * 0.5f, along = t * l + (i < 4 ? -1 : 1) * w * (float) Math.sin(a), q = w * (float) Math.cos(a);
            ax[n] = x0 + dx * along - dy * q;
            ay[n] = y0 + dy * along + dx * q;
            bx[n] = x0 + dx * along + dy * q;
            by[n++] = y0 + dy * along - dx * q;
        }
        p.strip(ax, ay, bx, by, n, col);
    }
}
