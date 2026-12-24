package umber.gfx;

import umber.sim.Hold;

/** Holds, roots, rings, rope, plants and other small painted things. */
public final class Props {
    private final Paint paint;
    public Look look;

    public Props(Paint paint) { this.paint = paint; }

    private static float h(int s, int k) { return Cliff.hash(s, k, 91); }

    private void put(int cell, float x, float y, float angle, float len, float wide, int a, int b, float relief) {
        paint.stroke(cell, x, y, angle, len, wide, a, b, 1, relief);
    }

    private void shadow(float x, float y, float len, float wide, float angle, float dark) {
        paint.stroke(Paint.SOFT, x + 0.03f, y - 0.045f, angle, len, wide, 0x120818, 0x120818, dark, 0);
    }

    /** One hold. Lively, 0 to 1, makes it stand out while a hand or foot could go there; chosen, the one it would take. */
    public void hold(Hold o, float lively, float chosen, float time) {
        if (o.trait == Hold.CRUST) {
            crust(o, lively, chosen, time);
            return;
        }
        int[] c = look.hold;
        if (o.trait == Hold.WET) {
            // Water parts round it: a dark hollow, and foam along the top.
            c = wet(c);
            boolean chip = o.type == Hold.CHIP;
            paint.stroke(Paint.DAB + (o.seed & 3), o.x, o.y - 0.07f, 0, (chip ? 0.17f : 0.30f) + o.wide * 2, chip ? 0.16f : 0.27f, 0x0A1C26, 0x12303E, 0.95f, 0.2f);
            for (int i = 0; i < 6 && !chip; i++) {
                float k = (i - 2.5f) / 2.5f, beat = 0.5f + 0.5f * (float) Math.sin(time * 9 + i * 2.4f + o.seed);
                paint.stroke(Paint.DAB + i, o.x + k * (0.10f + o.wide), o.y + 0.055f - 0.05f * k * k + 0.025f * beat, -k, 0.07f + 0.03f * beat, 0.032f, 0xFFFFFF, 0xCDEEF4, 0.9f, 0.8f);
            }
        }
        int s = o.seed;
        float grow = 1 + 0.10f * lively + 0.16f * chosen, x = o.x, y = o.y;
        float r1 = h(s, 1), r2 = h(s, 2), r3 = h(s, 3);
        int light = Tint.mix(c[2], 0xFFFFFF, 0.25f * lively), top = Tint.mix(c[3], 0xFFFFFF, 0.5f * lively), mid = c[1], dark = c[0];
        if (chosen > 0.02f) halo(o, chosen, time);
        switch (o.type) {
            case Hold.JUG: {
                // A thick block with a deep bright lip.
                float w = (0.105f + o.wide * 0.75f) * grow, t = (r1 - 0.5f) * 0.22f;
                shadow(x, y - 0.06f, w * 3.4f, 0.30f * grow, t, 0.75f);
                put(Paint.DAB + (s & 3), x + 0.006f, y - 0.052f, t, w * 2.1f, 0.155f * grow, dark, mid, 0.5f);
                put(Paint.KNIFE + (s & 7), x - 0.008f, y - 0.038f, t - 0.06f, w * 1.9f, 0.10f * grow, mid, Tint.mix(mid, light, 0.5f), 0.5f);
                put(Paint.RIDGED + s % 6, x, y + 0.002f, t + 0.03f, w * 2.05f, 0.072f * grow, light, top, 0.8f);
                put(Paint.EDGE + (s & 3), x + (r2 - 0.5f) * 0.03f, y + 0.018f, t, w * 1.6f, 0.030f * grow, top, top, 0.9f);
                break;
            }
            case Hold.EDGE: {
                float w = (0.05f + o.wide) * grow, t = -o.nx * 0.8f;
                shadow(x, y - 0.03f, w * 3, 0.16f, t, 0.7f);
                put(Paint.EDGE + (s & 3), x + 0.006f, y - 0.028f, t, w * 2.1f, 0.05f, dark, dark, 0.4f);
                put(Paint.KNIFE + (s & 7), x, y - 0.006f, t, w * 2, 0.040f * grow, light, mid, 0.7f);
                put(Paint.EDGE + (s >> 2 & 3), x, y + 0.008f, t, w * 1.9f, 0.026f * grow, top, light, 0.9f);
                break;
            }
            case Hold.SIDE: {
                // An upright lip; its bright face looks the way it pushes.
                float t = (float) Math.atan2(o.ny, o.nx) - 1.5708f, nx = o.nx, ny = o.ny;
                shadow(x - nx * 0.03f, y, 0.40f, 0.20f, t, 0.75f);
                put(Paint.DAB + (s & 3), x - nx * 0.045f, y - ny * 0.045f, t, 0.25f * grow, 0.115f * grow, dark, mid, 0.5f);
                put(Paint.KNIFE + (s & 7), x - nx * 0.026f, y - ny * 0.026f, t, 0.22f * grow, 0.07f * grow, mid, light, 0.5f);
                put(Paint.RIDGED + s % 6, x + nx * 0.004f, y + ny * 0.004f, t, 0.235f * grow, 0.048f * grow, light, top, 0.8f);
                put(Paint.EDGE + (s & 3), x + nx * 0.016f, y + ny * 0.016f, t, 0.19f * grow, 0.022f * grow, top, top, 0.9f);
                break;
            }
            case Hold.DOME: {
                // Smooth and round, with nothing to hook onto.
                float w = 0.135f * grow;
                shadow(x, y - 0.07f, 0.46f, 0.34f, 0, 0.75f);
                put(Paint.DAB + (s & 3), x + 0.008f, y - 0.07f, 0.1f, w * 2.1f, 0.23f * grow, dark, mid, 0.4f);
                put(Paint.DAB + (s + 1 & 3), x - 0.004f, y - 0.05f, 0.1f, w * 1.85f, 0.185f * grow, mid, mid, 0.4f);
                put(Paint.DAB + (s + 2 & 3), x - 0.014f, y - 0.030f, 0.12f, w * 1.5f, 0.125f * grow, Tint.mix(mid, light, 0.75f), light, 0.4f);
                put(Paint.DAB + (s + 3 & 3), x - 0.03f, y - 0.012f, 0.15f, w * 0.85f, 0.058f * grow, top, light, 0.5f);
                break;
            }
            case Hold.CHIP: {
                // Small, for toes: a wedge pointing up.
                float g = grow * 0.95f;
                shadow(x, y - 0.03f, 0.24f, 0.16f, 0, 0.7f);
                put(Paint.DAB + (s & 3), x + 0.004f, y - 0.030f, 0.1f, 0.135f * g, 0.088f * g, dark, mid, 0.5f);
                put(Paint.KNIFE + (s & 7), x, y - 0.012f, (r1 - 0.5f) * 0.3f, 0.115f * g, 0.045f * g, Tint.mix(mid, light, 0.35f + 0.4f * lively), light, 0.6f);
                put(Paint.EDGE + (s & 3), x, y + 0.004f, (r1 - 0.5f) * 0.3f, 0.105f * g, 0.024f * g, light, top, 0.8f);
                break;
            }
            case Hold.LEDGE: ledge(o, grow, light, top, mid, dark); break;
            default:
        }
    }

    private int[] wetOf, wetHold;

    private int[] wet(int[] c) {
        if (wetOf != c) {
            wetOf = c;
            wetHold = new int[]{Tint.mix(c[0], 0x081C28, 0.6f), Tint.mix(c[1], 0x8A2410, 0.5f), Tint.mix(c[2], 0xF2782C, 0.75f), 0xFFFFFF};
        }
        return wetHold;
    }

    /** Shards of dried mud, cracked apart from the start. Under load the cracks open, the ends drop off and it shakes. */
    private void crust(Hold o, float lively, float chosen, float time) {
        int[] c = look.crust;
        int s = o.seed;
        float up = o.type == Hold.SIDE ? (float) Math.atan2(o.ny, o.nx) - 1.5708f : 0, co = (float) Math.cos(up), si = (float) Math.sin(up);
        // The scar it leaves, and leaves again.
        paint.stroke(Paint.DAB + (s & 3), o.x, o.y - 0.03f, up, 0.27f, 0.12f, Tint.times(look.rock[0], 0.9f), look.rock[1], o.gone() || o.worn > 0 ? 1 : 0.6f, 0.2f);
        float whole = o.gone() ? Math.max(0, 1 - o.away / 0.6f) : 1, worn = o.gone() ? 0 : o.worn;
        if (whole <= 0) return;
        // The hand hides the hold, so its cracks run out into the rock around it.
        for (int i = 0; i < 9 && worn > 0.05f; i++) {
            float a = i * 0.698f + 0.4f * h(s, 60 + i), reach = Math.min(1, worn * 1.25f) * (0.10f + 0.13f * h(s, 70 + i)), from = 0.09f, bend = a + 0.7f * (h(s, 80 + i) - 0.5f);
            float ex = o.x + (from * 1.25f + reach) * (float) Math.cos(a), ey = o.y - 0.02f + (from * 0.7f + reach) * (float) Math.sin(a);
            paint.stroke(Paint.EDGE + (i & 3), o.x + (from * 1.25f + reach / 2) * (float) Math.cos(a), o.y - 0.02f + (from * 0.7f + reach / 2) * (float) Math.sin(a), a, reach * 1.2f, 0.030f, 0x24101A, 0x3A1A22, 1, 0.1f);
            if (worn > 0.45f) paint.stroke(Paint.EDGE + (i + 1 & 3), ex + 0.05f * (float) Math.cos(bend), ey + 0.05f * (float) Math.sin(bend), bend, 0.13f * (worn - 0.3f) * 1.6f, 0.022f, 0x24101A, 0x3A1A22, 1, 0.1f);
        }
        if (chosen > 0.02f) halo(o, chosen, time);
        float grow = whole * (1 + 0.10f * lively + 0.14f * chosen), shake = worn > 0.3f ? (worn - 0.3f) * 0.012f : 0, wide = 0.085f + o.wide * 0.55f;
        shadow(o.x, o.y - 0.05f, wide * 3.4f * grow, 0.24f * grow, up, 0.7f);
        int light = Tint.mix(c[2], 0xFFFFFF, 0.2f * lively), top = Tint.mix(c[3], 0xFFFFFF, 0.4f * lively);
        for (int i = 0; i < 4; i++) {
            // The outer shards go first.
            float gone = i == 0 ? 0.62f : i == 3 ? 0.36f : 2;
            if (worn > gone) continue;
            float k = h(s, 30 + i), q = h(s, 40 + i), open = 1 + 0.35f * worn, along = (i - 1.5f) * wide * 0.52f * open * grow, off = (-0.012f + 0.018f * k - worn * 0.030f * Math.abs(i - 1.5f)) * grow;
            float a = up + (k - 0.5f) * 0.45f + (i - 1.5f) * -0.28f * worn, jx = shake * (float) Math.sin(time * 47 + i * 2), jy = shake * (float) Math.sin(time * 53 + i);
            float x = o.x + along * co - off * si + jx, y = o.y + along * si + off * co + jy, w = wide * (0.66f + 0.2f * q) * grow;
            put(Paint.DAB + (i + s & 3), x + 0.004f - si * -0.035f, y - 0.035f * co, a, w * 1.08f, 0.125f * grow, c[0], c[1], 0.5f);
            put(Paint.KNIFE + (i + s & 7), x + si * 0.018f, y - 0.018f * co, a, w, 0.075f * grow, c[1], light, 0.6f);
            put(Paint.RIDGED + (i + s) % 6, x - si * 0.008f, y + 0.008f * co, a, w * 0.98f, 0.036f * grow, light, top, 0.9f);
        }
        // Cracks between them.
        for (int i = 0; i < 3; i++) {
            float along = (i - 1) * wide * 0.52f * grow, w = (0.016f + 0.026f * worn) * grow;
            if (i == 2 && worn > 0.36f || i == 0 && worn > 0.62f) continue;
            put(Paint.EDGE + (i & 3), o.x + along * co + 0.02f * si, o.y + along * si - 0.022f * co, up + 1.57f + (h(s, 50 + i) - 0.5f) * 0.9f, 0.125f * grow, w, 0x1E0A12, 0x1E0A12, 0.3f);
        }
    }

    private void ledge(Hold o, float grow, int light, int top, int mid, int dark) {
        int s = o.seed;
        shadow(o.x, o.y - 0.12f, o.wide * 3.2f, 0.5f, 0, 0.8f);
        int n = 4;
        for (int i = 0; i < n; i++) {
            float x = o.x + ((i + 0.5f) / n * 2 - 1) * o.wide, k = h(s, 10 + i), w = o.wide * 2 / n;
            put(Paint.KNIFE + (i + s & 7), x + 0.01f, o.y - 0.085f, 0.05f - k * 0.1f, w * 1.45f, 0.15f, dark, mid, 0.5f);
        }
        for (int i = 0; i < n; i++) {
            float x = o.x + ((i + 0.5f) / n * 2 - 1) * o.wide, k = h(s, 20 + i), w = o.wide * 2 / n;
            put(Paint.RIDGED + (i + s) % 6, x, o.y - 0.018f + 0.008f * k, 0.04f - k * 0.08f, w * 1.35f, 0.075f * grow, light, i % 2 == 0 ? mid : top, 0.75f);
        }
        put(Paint.EDGE, o.x - o.wide * 0.3f, o.y + 0.012f, 0.02f, o.wide * 1.2f, 0.03f, top, top, 0.9f);
        tuft(o.x - o.wide * 0.98f, o.y - 0.02f, 0.17f, s, 0);
        tuft(o.x + o.wide * 1.0f, o.y - 0.03f, 0.13f, s + 5, 0);
    }

    /** Pulsing touches of light paint around the hold that would be taken. */
    private void halo(Hold o, float a, float time) {
        float w = o.type >= Hold.LEDGE ? o.wide + 0.12f : 0.175f + (o.type == Hold.JUG ? o.wide * 0.6f : 0), k = 1 + 0.05f * (float) Math.sin(time * 7);
        float cy = o.type == Hold.JUG || o.type == Hold.DOME ? o.y - 0.03f : o.y;
        for (int i = 0; i < 9; i++) {
            float t = i * 0.6981f + time * 0.4f, x = (float) Math.cos(t), y = (float) Math.sin(t), l = i % 2 == 0 ? 0.12f : 0.08f;
            paint.stroke(Paint.KNIFE + (i & 7), o.x + x * (w * k + l * 0.4f), cy + y * (0.17f * k + l * 0.4f), t + 0.2f, l * (0.6f + 0.4f * a), 0.042f, 0xFFF6C8, 0xFFD24A, a, 0.9f);
        }
    }

    /** Blades of paint, leaning with the wind. */
    public void tuft(float x, float y, float size, int seed, float wind) {
        for (int i = 0; i < 6; i++) {
            float k = h(seed, i), t = 1.57f + (i - 2.5f) * 0.24f + (k - 0.5f) * 0.3f + wind * 0.12f, l = size * (0.7f + 0.6f * k);
            put(Paint.EDGE + (i & 3), x + (float) Math.cos(t) * l * 0.45f + (i - 2.5f) * size * 0.07f, y + (float) Math.sin(t) * l * 0.45f, t, l, size * 0.17f, look.grass[1 + (i + seed & 1)], look.grass[i % 3 == 0 ? 3 : 2], 0.5f);
        }
        if ((seed & 3) == 0) for (int i = 0; i < 2; i++)
            put(Paint.DAB + i, x + (i - 0.5f) * size * 0.8f, y + size * (0.9f + 0.2f * i), 0.4f, size * 0.26f, size * 0.22f, look.bloom[i], look.bloom[i], 0.8f);
    }

    private final float[] line = new float[64];

    /** A hanging root, bent a little by its own swing. */
    public void root(Hold o, float lively, float chosen, float time) {
        if (chosen > 0.02f) halo(o, chosen, time);
        int brown = look.night ? 0xB08A66 : Tint.mix(0x7A4A2C, look.hold[2], 0.35f), pale = Tint.mix(look.hold[3], brown, 0.25f - 0.2f * lively);
        int n = 9;
        for (int i = 0; i < n; i++) {
            float t = i / (n - 1f), b = 0.025f * (float) Math.sin(t * 9 + o.seed) * (1 - t);
            line[2 * i] = o.px + (o.x - o.px) * t + b + 0.03f;
            line[2 * i + 1] = o.py + (o.y - o.py) * t - 0.05f;
        }
        paint.ribbon(line, n, 0.06f, 0.05f, 0x140A1E, 0x140A1E, 0.35f, 0);
        for (int i = 0; i < n; i++) {
            line[2 * i] -= 0.03f;
            line[2 * i + 1] += 0.05f;
        }
        paint.ribbon(line, n, 0.062f, 0.050f, brown, pale, 1, 0.7f);
        for (int i = 1; i < n - 1; i += 2) put(Paint.EDGE + (i & 3), line[2 * i] + (i % 4 == 1 ? 0.03f : -0.03f), line[2 * i + 1] - 0.02f, i % 4 == 1 ? -0.9f : -2.2f, 0.10f, 0.026f, look.grass[2], look.grass[3], 0.6f);
        // The knot to hold.
        float g = 1 + 0.12f * lively + 0.15f * chosen;
        put(Paint.DAB + 2, o.x, o.y - 0.03f, 1.5f, 0.17f * g, 0.115f * g, Tint.times(brown, 0.6f), brown, 0.5f);
        put(Paint.KNIFE + 2, o.x - 0.008f, o.y - 0.015f, 1.45f, 0.13f * g, 0.075f * g, pale, brown, 0.7f);
        put(Paint.EDGE + 1, o.x - 0.02f, o.y, 1.4f, 0.10f * g, 0.028f, 0xFFF6DE, pale, 0.8f);
    }

    /** A brass ring on the rock; bright once the rope runs through it. */
    public void ring(float x, float y, boolean used, float flash) {
        int a = used ? 0xE9B23C : 0x8C7A6A, b = used ? 0xFFE9A0 : 0xBFB0A0, d = 0x33202C;
        shadow(x, y, 0.22f, 0.2f, 0, 0.6f);
        put(Paint.DAB + 1, x, y + 0.055f, 0, 0.10f, 0.075f, a, b, 0.7f);
        for (int i = 0; i < 8; i++) {
            float t = i * 0.7854f;
            put(Paint.EDGE + (i & 3), x + 0.055f * (float) Math.cos(t), y - 0.015f + 0.055f * (float) Math.sin(t), t + 1.5708f, 0.062f, 0.027f, i > 0 && i < 5 ? b : a, i > 0 && i < 5 ? b : d, 0.8f);
        }
        if (flash > 0) for (int i = 0; i < 9; i++) {
            float t = i * 0.698f + 0.3f, r = 0.12f + 0.22f * (1 - flash);
            paint.stroke(Paint.EDGE + (i & 3), x + r * (float) Math.cos(t), y + r * (float) Math.sin(t), t, 0.09f, 0.03f, 0xFFF1B0, 0xFFD24A, flash, 0.8f);
        }
    }

    /** The rope between two points, hanging by the slack in it. */
    public void rope(float ax, float ay, float bx, float by, float slack, int colour, int mark) {
        int n = 14;
        for (int i = 0; i < n; i++) {
            float t = i / (n - 1f), sag = 4 * t * (1 - t);
            line[2 * i] = ax + (bx - ax) * t + 0.10f * slack * sag;
            line[2 * i + 1] = ay + (by - ay) * t - slack * 0.38f * sag;
        }
        paint.ribbon(line, n, 0.031f, 0.031f, colour, mark, 1, 0.8f);
    }

    /** The grass on top of the cliff and the ground below it: strokes along a level line, each with its own place in the world. */
    public void turf(float x0, float x1, float y, float deep, int seed, float wind) {
        float step = 0.13f;
        int a = (int) Math.floor(x0 / step), b = (int) Math.ceil(x1 / step);
        for (int row = 0; row < 4; row++)
            for (int i = a; i < b; i++) {
                float k = h(seed + row, i), q = h(seed + row + 40, i), x = (i + k) * step, d = deep * (row == 0 ? 0.9f : 0.85f - 0.24f * row + 0.12f * q);
                int c = row == 0 ? 0 : q < 0.25f ? row - 1 : row;
                put((row == 3 ? Paint.RIDGED : Paint.KNIFE) + (int) (k * 5.9f), x, y - d * 0.5f - (row == 0 ? deep * 0.25f : 0.02f * q), row == 0 ? 0.3f * (q - 0.5f) : 1.57f + (q - 0.5f) * 0.9f, row == 0 ? 0.5f : d * 0.9f + 0.05f, row == 0 ? deep * 0.8f : 0.10f + 0.06f * k, look.grass[Math.min(3, c)], look.grass[Math.min(3, Math.max(0, c + (k < 0.5f ? 1 : -1)))], 0.5f);
            }
        for (int i = a; i < b; i++) if (h(seed + 9, i) < 0.55f) tuft((i + 0.5f) * step, y - 0.02f, 0.10f + 0.10f * h(seed + 8, i), seed + i & 1023, wind);
    }
}
