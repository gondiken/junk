package dive.gfx;

/** The bands and borders of the pots. Sizes in the pen's units; y runs down unless said. */
public final class Deco {
    private Deco() { }

    /** A running key between x0 and x1; `slide` moves it along. */
    public static void meander(Pen p, float x0, float x1, float y, float tall, float slide, int col) {
        float u = tall / 5, wide = 6 * u, t = u * 0.95f;
        float first = (float) Math.floor((x0 - slide) / wide) * wide + slide;
        for (float x = first; x < x1; x += wide) {
            bar(p, x, y + 4.5f * u, x + wide + t * 0.5f, y + 4.5f * u, t, col);
            bar(p, x + 0.5f * u, y + 4.5f * u, x + 0.5f * u, y + 0.5f * u, t, col);
            bar(p, x + 0.5f * u, y + 0.5f * u, x + 4.5f * u, y + 0.5f * u, t, col);
            bar(p, x + 4.5f * u, y + 0.5f * u, x + 4.5f * u, y + 2.6f * u, t, col);
            bar(p, x + 4.5f * u, y + 2.6f * u, x + 2.4f * u, y + 2.6f * u, t, col);
        }
    }

    private static void bar(Pen p, float x0, float y0, float x1, float y1, float t, int col) {
        p.box(Math.min(x0, x1) - t / 2, Math.min(y0, y1) - t / 2, Math.max(x0, x1) + t / 2, Math.max(y0, y1) + t / 2, col);
    }

    /** Tongues, side by side, every other one red. */
    public static void tongues(Pen p, float x0, float x1, float y, float tall, float slide, int col, int in, int red) {
        float wide = tall * 0.42f;
        int k = (int) Math.floor((x0 - slide) / wide);
        for (; k * wide + slide < x1; k++) {
            float x = (k + 0.5f) * wide + slide;
            p.oval(x, y + tall * 0.45f, wide * 0.44f, tall * 0.55f, col);
            p.oval(x, y + tall * 0.42f, wide * 0.24f, tall * 0.38f, (k & 1) == 0 ? red : in);
        }
    }

    /** Rays rising from a line. */
    public static void rays(Pen p, float x0, float x1, float y, float tall, float slide, int col) {
        float wide = tall * 0.62f;
        int k = (int) Math.floor((x0 - slide) / wide);
        for (; k * wide + slide < x1; k++) {
            float x = (k + 0.5f) * wide + slide;
            p.shape(x, y - tall * 0.2f, new float[]{x - wide * 0.42f, y, x, y - tall, x + wide * 0.42f, y}, false, col);
        }
    }

    /** Ivy: a wavy stem with leaves on both sides. */
    public static void ivy(Pen p, float x0, float x1, float y, float tall, float slide, int col, int berry) {
        float wide = tall * 1.5f;
        int k = (int) Math.floor((x0 - slide) / wide);
        for (; k * wide + slide < x1; k++) {
            float x = k * wide + slide, m = y + tall / 2, a = tall * 0.10f;
            p.stroke(new float[]{x, m, x + wide * 0.25f, m - a, x + wide * 0.5f, m, x + wide * 0.75f, m + a, x + wide, m}, tall * 0.07f, tall * 0.07f, tall * 0.07f, col);
            heart(p, x + wide * 0.25f, m - a, -1, tall * 0.42f, col);
            heart(p, x + wide * 0.75f, m + a, 1, tall * 0.42f, col);
            p.dot(x + wide * 0.62f, m - tall * 0.22f, tall * 0.07f, berry);
            p.dot(x + wide * 0.12f, m + tall * 0.22f, tall * 0.07f, berry);
        }
    }

    private static void heart(Pen p, float x, float y, float up, float s, int col) {
        p.push();
        p.move(x, y);
        p.scale(s, s * up);
        p.shape(0, 0.55f, new float[]{0, 0.18f, 0.24f, 0.10f, 0.46f, 0.30f, 0.30f, 0.66f, 0, 1.05f, -0.30f, 0.66f, -0.46f, 0.30f, -0.24f, 0.10f}, true, col);
        p.pop();
    }

    /** Palms and buds in a chain. */
    public static void palms(Pen p, float x0, float x1, float y, float tall, float slide, int col, int red) {
        float wide = tall * 1.05f;
        int k = (int) Math.floor((x0 - slide) / wide);
        for (; k * wide + slide < x1; k++) {
            float x = (k + 0.5f) * wide + slide;
            palm(p, x, y + tall * 0.86f, tall * 0.80f, col, red);
            p.arc(x + wide / 2, y + tall * 0.86f, wide * 0.5f, tall * 0.12f, Math.PI, 0, tall * 0.05f, col);
        }
    }

    public static void palm(Pen p, float x, float y, float s, int col, int red) {
        for (int i = -3; i < 4; i++) p.leaf(x, y - s * 0.12f, -1.57f + i * 0.40f, s * (0.92f - Math.abs(i) * 0.12f), s * 0.17f, col);
        p.oval(x, y - s * 0.14f, s * 0.15f, s * 0.13f, red);
        p.ring(x - s * 0.20f, y - s * 0.04f, s * 0.09f, s * 0.05f, col);
        p.ring(x + s * 0.20f, y - s * 0.04f, s * 0.09f, s * 0.05f, col);
    }

    /** A flower filling an empty place, as at Corinth. */
    public static void rosette(Pen p, float x, float y, float r, int col, int line) {
        p.dot(x, y, r, col);
        for (int i = 0; i < 8; i++) {
            double a = i * Math.PI / 4;
            p.line(x + (float) Math.cos(a) * r * 0.32f, y + (float) Math.sin(a) * r * 0.32f, x + (float) Math.cos(a) * r, y + (float) Math.sin(a) * r, r * 0.13f, line);
        }
        p.ring(x, y, r * 0.30f, r * 0.12f, line);
    }

    /** A wreath: leaves in pairs round a ring that is open at the top. */
    public static void wreath(Pen p, float x, float y, float r, int col, int berry, float done) {
        int n = 11;
        for (int s = -1; s < 2; s += 2) for (int i = 0; i < n * done; i++) {
            double a = Math.PI / 2 + s * (0.12 + i * 0.255);
            float px = x + (float) Math.cos(a) * r, py = y + (float) Math.sin(a) * r, along = (float) a + s * 1.57f;
            p.leaf(px, py, along + 0.55f, r * 0.42f, r * 0.17f, col);
            p.leaf(px, py, along - 0.55f, r * 0.42f, r * 0.17f, col);
            if (i % 3 == 1) p.dot(px, py, r * 0.045f, berry);
        }
    }

    private static final float[] CURL = {0.00f, 0.00f, 0.22f, 0.10f, 0.40f, 0.34f, 0.58f, 0.58f, 0.80f, 0.62f, 0.94f, 0.46f, 0.88f, 0.27f, 0.72f, 0.25f, 0.66f, 0.38f, 0.76f, 0.44f};

    /** One curling wave as wide as `wide`; y up. */
    public static void curl(Pen p, float x, float y, float wide, float tall, float thick, int col) {
        float[] o = new float[CURL.length];
        for (int i = 0; i < CURL.length; i += 2) {
            o[i] = x + CURL[i] * wide;
            o[i + 1] = y + CURL[i + 1] * tall;
        }
        p.stroke(o, thick * 0.55f, thick, thick * 0.45f, col);
    }
}
