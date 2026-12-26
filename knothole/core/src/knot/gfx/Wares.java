package knot.gfx;

import knot.game.Gear;

/** Turns balls, clubs and feathers. A ball has radius 1; clubs stand at the ball, aimed down the hole. */
final class Wares {
    private Wares() {}

    static Shapes ball(Gear.Piece p) {
        Shapes s = new Shapes();
        int rows = 9;
        float px = 0, py = -1;
        for (int k = 1; k <= rows; k++) {
            double t = Math.PI * k / rows;
            float x = Math.max(0.004f, (float) Math.sin(t)), y = -(float) Math.cos(t);
            boolean trim;
            switch (p.form) {
                case 0: trim = k == 5; break;
                case 1: trim = k == 3 || k == 7; break;
                case 2: trim = k == 1 || k == rows || k == 2 || k == rows - 1; break;
                case 3: trim = k == 4 || k == 6; break;
                default: trim = k == 5 || k == 1 || k == rows; break;
            }
            if (trim) s.paint(p.c, 1); else s.paint(k % 2 == 0 ? p.a : p.b, k % 2 == 0 ? p.wa : p.wb);
            s.ring(px, py, x, y, 0.055f, k < 3 || k > rows - 2 ? 6 : 12, k);
            px = x; py = y;
        }
        return s;
    }

    /** Where the hands hold it: the club swings about this point. */
    static final float[] HANDS = {-1.15f, 2.7f, 0.12f};
    /** How much of that length a club in a figure's hands has. */
    static final float TALL = 0.80f;

    static Shapes club(Gear.Piece p, int kind) { return club(p, kind, 1); }
    static Shapes club(Gear.Piece p, int kind, float tall) {
        Shapes s = new Shapes();
        float fx = -0.16f, fy = 0.12f, fz = 0.20f, hx = mix(fx, HANDS[0], tall), hy = mix(fy, HANDS[1], tall), hz = mix(fz, HANDS[2], tall);
        // Shaft in two woods, a brass collar, and a bound grip.
        s.paint(p.b, p.wb % 10);
        s.bar(8, 0.55f, fx, fy, fz, 0.034f, mix(fx, hx, 0.62f), mix(fy, hy, 0.62f), mix(fz, hz, 0.62f), 0.028f);
        s.paint(p.a, p.wa % 10);
        s.bar(8, 0.16f, mix(fx, hx, 0.62f), mix(fy, hy, 0.62f), mix(fz, hz, 0.62f), 0.046f, hx, hy, hz, 0.052f, mix(fx, hx, 1.02f), mix(fy, hy, 1.02f), mix(fz, hz, 1.02f), 0.01f);
        s.paint(p.c, 7);
        s.bar(8, 1, mix(fx, hx, 0.03f), mix(fy, hy, 0.03f), mix(fz, hz, 0.03f), 0.052f, mix(fx, hx, 0.10f), mix(fy, hy, 0.10f), mix(fz, hz, 0.10f), 0.04f);
        if (kind == 0) {
            // A turned head, brass plate in front.
            s.paint(p.a, p.wa % 10);
            s.bar(14, 0.2f, -0.24f, 0.13f, 0.27f, 0.02f, -0.22f, 0.13f, 0.27f, 0.09f, -0.1f, 0.14f, 0.29f, 0.15f, 0.08f, 0.15f, 0.31f, 0.175f, 0.22f, 0.15f, 0.30f, 0.14f, 0.28f, 0.14f, 0.29f, 0.02f);
            s.paint(p.b, p.wb % 10);
            s.bar(14, 1, 0.02f, 0.15f, 0.31f, 0.181f, 0.07f, 0.15f, 0.31f, 0.181f);
            s.paint(p.c, 7);
            s.box(0.05f, 0.14f, 0.135f, 0.15f, 0.085f, 0.012f);
        } else if (kind == 3) {
            s.paint(p.a, p.wa % 10);
            s.box(0.02f, 0.10f, 0.24f, 0.27f, 0.07f, 0.075f);
            s.paint(p.c, 7);
            s.box(0.02f, 0.10f, 0.155f, 0.25f, 0.055f, 0.012f);
            s.paint(p.b, p.wb % 10);
            s.box(0.02f, 0.175f, 0.24f, 0.02f, 0.006f, 0.07f);
        } else {
            blade(s, p, kind == 1 ? 0.30f : 0.36f, kind == 1 ? 0.45f : 0.85f);
        }
        return s;
    }

    private static float mix(float a, float b, float t) { return a + (b - a) * t; }

    /** An iron: a brass blade leaning back, with wooden inlays. */
    private static void blade(Shapes s, Gear.Piece p, float tall, float loft) {
        float[][] f = {{-0.2f, 0}, {0.24f, 0}, {0.3f, 0.55f}, {0.2f, 1}, {-0.18f, 0.5f}};
        float c = (float) Math.cos(loft), n = (float) Math.sin(loft);
        for (int side = 0; side < 2; side++) {
            float z = 0.14f + side * 0.045f, ny = side == 0 ? n : -n, nz = side == 0 ? -c : c;
            s.paint(p.c, 7);
            for (int i = 1; i < f.length - 1; i++) for (int k : new int[]{0, i, i + 1})
                s.vertex(f[k][0], 0.015f + f[k][1] * tall * c, z + f[k][1] * tall * n, 0, ny, nz, 0.5f + f[k][0], 0.1f + 0.8f * f[k][1], 0.8f, 0.8f);
        }
        for (int i = 0; i < f.length; i++) {
            float[] a = f[i], b = f[(i + 1) % f.length];
            float dx = b[0] - a[0], dy = (b[1] - a[1]) * tall, l = (float) Math.hypot(dx, dy);
            for (int k : new int[]{0, 1, 2, 0, 2, 3}) {
                float[] q = k < 1 || k > 2 ? a : b;
                float z = 0.14f + (k > 1 ? 0.045f : 0);
                s.vertex(q[0], 0.015f + q[1] * tall * c, z + q[1] * tall * n, dy / l, -dx / l * c, -dx / l * n, k == 0 || k == 3 ? 0.02f : 0.98f, k > 1 ? 0.98f : 0.02f, l, 0.05f);
            }
        }
        s.paint(p.a, p.wa % 10);
        for (int i = 0; i < 3; i++) {
            float y0 = 0.16f + i * 0.17f, y1 = y0 + 0.10f, x0 = -0.13f + i * 0.02f, x1 = 0.21f;
            for (int k : new int[]{0, 1, 2, 0, 2, 3}) {
                float x = k == 0 || k == 3 ? x0 : x1, y = (k < 2 ? y0 : y1) * tall;
                s.vertex(x, 0.015f + y * c + n * 0.004f, 0.136f + y * n, 0, n, -c, k == 0 || k == 3 ? 0.02f : 0.98f, k < 2 ? 0.02f : 0.98f, 0.3f, 0.05f);
            }
        }
    }

    /** A feather about one unit tall, facing the camera. */
    static Shapes feather(Gear.Piece p) {
        Shapes s = new Shapes();
        int m = 13;
        for (int i = 0; i < m; i++) for (int side = -1; side <= 1; side += 2) {
            float t0 = i / (float) m, t1 = (i + 0.96f) / m, w0 = wide(t0) * (side < 0 ? 0.8f : 1), w1 = wide(t1) * (side < 0 ? 0.8f : 1), y0 = -0.38f + 1.15f * t0, y1 = -0.38f + 1.15f * t1, up = 0.13f;
            boolean two = p.form == 0 ? i % 4 == 3 : i > 8;
            if (p.form == 1 && i == 8) s.paint(p.c, 1); else s.paint(two ? p.b : p.a, two ? p.wb % 10 : p.wa % 10);
            float x0 = curve(y0), x1 = curve(y1);
            float[][] q = {{x0, y0}, {x0 + side * w0, y0 + up}, {x1 + side * w1, y1 + up}, {x1, y1}};
            for (int k : new int[]{0, 1, 2, 0, 2, 3}) {
                float edge = k == 1 || k == 2 ? 1 : 0;
                s.vertex(q[k][0], q[k][1], -0.05f * edge, side * 0.28f, 0.1f, 0.95f, i + (k < 2 ? 0.02f : 0.98f), edge * 0.98f + 0.01f, 0.12f, 0.5f);
            }
        }
        s.paint(p.c, 1);
        s.bar(7, 0.7f, curve(-0.75f), -0.75f, 0.01f, 0.022f, curve(-0.4f), -0.4f, 0.01f, 0.026f, curve(0.1f), 0.1f, 0.012f, 0.02f, curve(0.5f), 0.5f, 0.012f, 0.013f, curve(0.86f), 0.86f, 0, 0.003f);
        return s;
    }
    private static float curve(float y) { return 0.16f * y * y - 0.06f; }
    private static float wide(float t) { return 0.30f * (float) Math.pow(Math.sin(Math.PI * (0.10f + 0.86f * t)), 0.6) * (1 - 0.25f * t); }

    static Shapes flag(float[] cloth) {
        Shapes s = new Shapes();
        s.paint(Turnery.HOLLY, 1);
        s.bar(8, 0.5f, 0, -0.1f, 0, 0.04f, 0, 3.4f, 0, 0.034f);
        s.paint(Turnery.BRASS, 7);
        s.at(0, 3.4f, 0, 1, 0).ring(0.03f, 0, 0.075f, 0.07f, 0.02f, 6, 0).ring(0.075f, 0.07f, 0.002f, 0.15f, 0.02f, 6, 1);
        return s;
    }
}
