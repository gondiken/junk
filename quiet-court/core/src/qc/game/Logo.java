package qc.game;

import qc.gfx.Ui;

/** The name of the game as a photograph would keep it if a lit racket had written it: each stroke is a band of fine lines. */
public final class Logo {
    /** Strokes of the letters, in heights of a small letter, y up. A: middle, radii, from and to in degrees; L: points. */
    private static final String[][] LETTERS = {
        {"T", "1.05", "L 0 1.42 1.05 1.42", "L 0.525 1.42 0.525 0"},
        {"e", "0.90", "L 0.02 0.52 0.86 0.52 A 0.45 0.52 0.41 0.48 0 318"},
        {"n", "0.86", "L 0.06 1 0.06 0", "L 0.06 0.45 A 0.43 0.60 0.37 0.40 180 0 L 0.80 0"},
        {"i", "0.16", "L 0.08 1 0.08 0"},
        {"s", "0.74", "A 0.38 0.74 0.29 0.26 35 90 A 0.38 0.745 0.30 0.255 90 250 A 0.36 0.255 0.32 0.255 70 -90 A 0.36 0.25 0.32 0.25 -90 -150"},
        {"S", "0.96", "A 0.49 1.07 0.38 0.35 32 90 A 0.49 1.065 0.39 0.355 90 252 A 0.47 0.36 0.42 0.36 72 -90 A 0.47 0.36 0.43 0.36 -90 -152"},
        {"t", "0.58", "L 0.24 1.36 0.24 0.30 A 0.52 0.30 0.28 0.30 180 275", "L 0 1 0.54 1"},
        {"y", "0.86", "L 0.06 1 0.06 0.42 A 0.43 0.40 0.37 0.40 180 360", "L 0.80 1 0.80 -0.08 A 0.42 -0.08 0.38 0.36 0 -140"},
        {"l", "0.16", "L 0.08 1.42 0.08 0"},
    };
    private static final float GAP = 0.27f, SPACE = 0.50f;

    private static String[] letter(char c) {
        for (String[] l : LETTERS) if (l[0].charAt(0) == c) return l;
        return null;
    }

    public static float width(String s) {
        float w = -GAP;
        for (char c : s.toCharArray()) w += c == ' ' ? SPACE : Float.parseFloat(letter(c)[1]) + GAP;
        return w;
    }

    /** The points of a stroke, close together. */
    private static float[] path(String d) {
        float[] p = PATHS.get(d);
        if (p == null) PATHS.put(d, p = trace(d));
        return p;
    }

    private static final java.util.Map<String, float[]> PATHS = new java.util.HashMap<String, float[]>();

    private static float[] trace(String d) {
        String[] t = d.split(" ");
        float[] p = new float[600];
        int n = 0, i = 0;
        while (i < t.length) {
            if (t[i++].equals("L")) {
                while (i < t.length && !Character.isLetter(t[i].charAt(0))) {
                    float x = Float.parseFloat(t[i]), y = Float.parseFloat(t[i + 1]);
                    i += 2;
                    int k = n == 0 ? 1 : 10;
                    float x0 = n == 0 ? x : p[n - 2], y0 = n == 0 ? y : p[n - 1];
                    for (int j = 1; j <= k; j++) {
                        p[n++] = x0 + (x - x0) * j / k;
                        p[n++] = y0 + (y - y0) * j / k;
                    }
                }
            } else {
                float cx = Float.parseFloat(t[i]), cy = Float.parseFloat(t[i + 1]), rx = Float.parseFloat(t[i + 2]), ry = Float.parseFloat(t[i + 3]), a = Float.parseFloat(t[i + 4]), b = Float.parseFloat(t[i + 5]);
                i += 6;
                int k = Math.max(3, Math.round(Math.abs(b - a) / 9));
                for (int j = n == 0 ? 0 : 1; j <= k; j++) {
                    double g = Math.toRadians(a + (b - a) * j / k);
                    p[n++] = cx + rx * (float) Math.cos(g);
                    p[n++] = cy + ry * (float) Math.sin(g);
                }
            }
        }
        return java.util.Arrays.copyOf(p, n);
    }

    /** One stroke: lines side by side, close at the start and widest in the middle of the swing. size: points for one unit. */
    private static void stroke(Ui ui, float[] p, float x, float y, float size, float wide, int lines, float show, int c0, int c1) {
        int n = p.length / 2;
        float px = 0, py = 0, qx = 0, qy = 0;
        for (int i = 0; i < n; i++) {
            int a = Math.max(0, i - 1), b = Math.min(n - 1, i + 1);
            float dx = p[2 * b] - p[2 * a], dy = p[2 * b + 1] - p[2 * a + 1], l = (float) Math.hypot(dx, dy) + 1e-6f;
            float u = i / (float) (n - 1), w = wide * (0.84f + 0.16f * (float) Math.sin(Math.PI * Math.min(1, u * 1.1f)));
            float nx = -dy / l * w, ny = dx / l * w, cx = p[2 * i], cy = p[2 * i + 1];
            if (i > 0 && u <= show) {
                float x0 = x + p[2 * i - 2] * size, y0 = y - p[2 * i - 1] * size, x1 = x + cx * size, y1 = y - cy * size;
                for (int k = 0; k < lines; k++) {
                    float o = lines == 1 ? 0 : 2f * k / (lines - 1) - 1;
                    ui.line(x0 + px * o * size, y0 - py * o * size, x1 + nx * o * size, y1 - ny * o * size, 1.15f * wide * 2 * size / lines * (0.62f + 0.16f * Math.abs(o)), qc.gfx.Mesh.mix(c0, c1, 0.5f - 0.5f * o), 1);
                }
            }
            px = nx; py = ny;
        }
    }

    /** Writes text in this lettering; returns where the dot of the first "i" belongs. show runs from 0 to 1 as it is drawn. */
    public static float[] write(Ui ui, String s, float x, float y, float size, float wide, int lines, float show, int c0, int c1) {
        float[] dot = null;
        int n = s.length(), i = 0;
        // Glow first, so that it never lies over a neighbour's lines
        for (int pass = 0; pass < 2; pass++) {
            float at = x;
            i = 0;
            for (char c : s.toCharArray()) {
                float in = Math.max(0, Math.min(1, show * 1.6f - 0.6f * i++ / n));
                if (c == ' ') {
                    at += SPACE * size;
                    continue;
                }
                String[] l = letter(c);
                for (int k = 2; k < l.length; k++) {
                    float[] p = path(l[k]);
                    if (pass == 1) stroke(ui, p, at, y, size, wide, lines, in, c0, c1);
                    else for (int j = 2; j < p.length; j += 2) if (j / (float) p.length <= in)
                        ui.line(at + p[j - 2] * size, y - p[j - 1] * size, at + p[j] * size, y - p[j + 1] * size, wide * 2 * size + 10, 0xFF9A5A, 0.03f);
                }
                if (c == 'i' && dot == null) dot = new float[]{at + 0.08f * size, y - 1.38f * size};
                at += (Float.parseFloat(l[1]) + GAP) * size;
            }
        }
        return dot;
    }

    /** The whole name, centred, from y down. Returns the place of the ball. */
    public static float[] draw(Ui ui, float y, float show) {
        float size = 344 / width("Tennis");
        float[] dot = write(ui, "Tennis", 28, y + 70, size, 0.10f, 6, show, 0xFFFAF0, 0xFFC07A);
        float small = 33, w = width("in Style") * small;
        write(ui, "in Style", 372 - w, y + 124, small, 0.085f, 3, show, 0xFFFAF0, 0xFFC07A);
        return dot;
    }
}
