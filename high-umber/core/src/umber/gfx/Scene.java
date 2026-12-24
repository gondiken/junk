package umber.gfx;

/** The far view behind the rock: sky, clouds, sun or moon, hills or sea, painted once onto its own canvas. */
public final class Scene {
    private static final int W = 1024, H = 1536;
    private final Paint paint;
    private Paint.Canvas canvas;
    private int seed;
    private int k;

    public Scene(Paint paint) { this.paint = paint; }

    private float r() { return Cliff.hash(k++, seed, 7); }

    /** Heights of the far hills, from back to front. */
    private float ridge(int layer, float x) {
        float f = 1.6f + layer * 0.5f, a = 0.11f - layer * 0.012f;
        float n = Cliff.noise(x * f, layer * 9.1f, seed) - 0.5f, m = Cliff.noise(x * f * 3, layer * 5.3f, seed + 1) - 0.5f;
        return 0.47f - layer * 0.095f + a * (2.2f * n + 0.6f * m);
    }

    public void make(Look l, int seed) {
        this.seed = seed;
        k = 0;
        if (canvas == null) canvas = paint.canvas(W, H);
        // Across 0 to 1, up 0 to 1.5.
        paint.look(0.5f, 0.75f, 0.5f, 0.75f);
        for (int pass = 0; pass < 2; pass++)
            for (int i = 0; i < 260; i++) {
                float x = r() * 1.1f - 0.05f, y = 1.5f - (i / 260f) * 1.15f, t = (1.5f - y) / 1.0f + (r() - 0.5f) * 0.14f;
                int c = Tint.ramp(l.sky, t), d = Tint.ramp(l.sky, t + 0.12f);
                float turn = 0.25f * (float) Math.sin(x * 4 + y * 3) + (r() - 0.5f) * 0.25f;
                paint.stroke(Paint.KNIFE + (i & 7), x, y, turn, 0.34f - 0.12f * pass, 0.13f - 0.05f * pass, c, d, 1, 0.42f);
            }
        float sx = l.sunX, sy = 0.45f + l.sunY * 0.85f;
        if (l.night) for (int i = 0; i < 46; i++) {
            float s = 0.006f + 0.009f * r() * r();
            paint.stroke(Paint.DAB + (i & 3), r(), 0.75f + 0.75f * r(), r() * 6, s * 1.5f, s, 0xFFF6DC, 0xCBD6FF, 1, 0.8f);
        }
        // Light around the sun, laid on in rings.
        for (int ring = 4; ring >= 1; ring--)
            for (int i = 0; i < 10 + ring * 5; i++) {
                float a = r() * 6.283f, d = ring * 0.052f * (0.8f + 0.4f * r());
                int c = Tint.mix(l.sun, Tint.ramp(l.sky, (1.5f - sy) + 0.1f), 0.28f + ring * 0.15f);
                paint.stroke(Paint.KNIFE + (i & 7), sx + d * (float) Math.cos(a), sy + d * (float) Math.sin(a), a + 1.57f, 0.12f, 0.05f, c, Tint.mix(c, l.sun, 0.3f), 1, 0.45f);
            }
        for (int i = 0; i < 16; i++) {
            float a = i * 2.4f, d = 0.040f * (float) Math.sqrt((15.5f - i) / 16);
            paint.stroke(Paint.KNIFE + (i & 7), sx + d * (float) Math.cos(a), sy + d * (float) Math.sin(a), a + 1.3f, 0.07f, 0.034f, l.sun, Tint.mix(l.sun, l.cloud, 0.5f), 1, 0.12f);
        }
        // Clouds: heaps of thick light paint with a shaded foot.
        for (int c = 0; c < (l.night ? 3 : 6); c++) {
            float cx = r(), cy = 0.68f + 0.75f * r(), w = 0.13f + 0.16f * r();
            if (Math.abs(cx - sx) < 0.16f && Math.abs(cy - sy) < 0.13f) cy += 0.22f;
            for (int i = 0; i < 26; i++) {
                float u = r() * 2 - 1, v = r(), top = (1 - u * u) * (0.6f + 0.4f * r());
                float x = cx + u * w, y = cy + v * top * w * 0.42f;
                int a = Tint.mix(Tint.ramp(l.sky, 1.5f - cy + 0.12f), l.cloud, 0.35f + 0.65f * v * top), b = Tint.mix(a, l.cloud, 0.6f);
                paint.stroke(Paint.KNIFE + (i & 7), x, y, (r() - 0.5f) * 0.5f + u * -0.35f, w * 0.55f, w * 0.17f, a, b, 1, 0.55f);
            }
        }
        for (int layer = 0; layer < 4; layer++) {
            boolean water = l.sea && layer == 3;
            int base = l.land[layer], lit = Tint.mix(Tint.times(base, 1.22f), l.sun, 0.25f), dark = Tint.mix(Tint.times(base, 0.72f), l.sky[0], 0.12f);
            for (int i = 0; i < 230; i++) {
                float x = r() * 1.1f - 0.05f, top = water ? 0.155f : ridge(layer, x), y = top - (i / 230f) * (0.34f - layer * 0.04f) - 0.01f;
                float slope = water ? 0 : (ridge(layer, x + 0.02f) - ridge(layer, x - 0.02f)) / 0.04f, sun = slope < 0 ? 0.15f : 0.85f;
                float q = r();
                int c = q < 0.5f ? base : q < 0.5f + 0.4f * sun ? lit : dark;
                float turn = water ? (r() - 0.5f) * 0.1f : (float) Math.atan(slope) * 0.9f - (slope > 0 ? 0.5f : -0.5f) * r();
                if (water && q > 0.86f) c = l.sun;
                paint.stroke(Paint.KNIFE + (i & 7), x, y, turn, water ? 0.17f : 0.105f, water ? 0.022f : 0.048f, c, Tint.mix(c, l.haze, 0.25f), 1, 0.5f);
            }
            // Mist between the ranges.
            if (layer < 3) for (int i = 0; i < 22; i++) {
                float x = r(), y = ridge(layer + 1, x) + 0.02f + 0.03f * r();
                paint.stroke(Paint.DRY + i % 6, x, y, (r() - 0.5f) * 0.12f, 0.26f, 0.045f, l.haze, Tint.mix(l.haze, l.land[layer], 0.4f), 0.75f, 0.3f);
            }
        }
        paint.lay(canvas);
    }

    public Paint.Canvas canvas() { return canvas; }

    /** Fills the view; climb, 0 to 1, slides it slowly down as the climber rises. */
    public void draw(float x, float y, float halfW, float halfH, float climb, float drift, float soft, int haze) {
        // The canvas is wider and taller than the screen by a little, to leave room to slide.
        float aspect = halfH / halfW, tall = Math.min(0.90f, aspect * (float) W / H * 0.80f), wide = tall / aspect * H / W;
        if (wide > 0.94f) {
            tall *= 0.94f / wide;
            wide = 0.94f;
        }
        float v0 = 0.02f + climb * (0.96f - tall), u0 = (1 - wide) / 2 + drift * (1 - wide) / 2 * 0.95f;
        paint.show(canvas, x - halfW, y - halfH, x + halfW, y + halfH, u0, v0, u0 + wide, v0 + tall, 1, haze, soft);
    }

    public void free() {
        if (canvas != null) canvas.free();
        canvas = null;
    }
}
