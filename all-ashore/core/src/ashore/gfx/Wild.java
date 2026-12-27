package ashore.gfx;

/** The hand gone wild: scribbles, splashes, smoke, swipes and a sea that is only drawn, all laid over the painting with the same brush. Places are counted in parts of 540 across the picture; the same seed draws the same thing. */
public final class Wild {
    public static final int INK = 0x0d0f1c, BONE = 0xf3e9d2, RED = 0xff3b2e, ACID = 0xd7f23a, CYAN = 0x35e0d2, ORANGE = 0xff9a5a, AMBER = 0xffb43a, ROPE = 0xffe9b8, PLUM = 0x5a2a6a;
    public final Lines l; /** Pixels for one part. */ public float s = 1; /** How high the picture is, in parts. */ public float high = 960; private final float[] p = new float[800]; private int n; private int sd, sk; private final float[] edge = new float[28];
    public Wild(Lines l) { this.l = l; }

    private void seed(int a) { sd = a * 7919 + 13; sk = 0; }
    private float r() { int x = sd + ++sk * 0x9E3779B1; x ^= x >>> 16; x *= 0x7feb352d; x ^= x >>> 15; x *= 0x846ca68b; x ^= x >>> 16; return (x >>> 8) / 16777216f; }
    private float r(float a, float b) { return a + (b - a) * r(); }
    /** About as often a little as much, on both sides of nothing. */
    private float bell() { return (r() + r() + r() - 1.5f) * 2; }
    private void to(float x, float y) { if (n < 398) { p[n * 2] = x * s; p[n * 2 + 1] = y * s; n++; } }
    private void shake(float a) { float u = r() * 60, v = r() * 60; for (int i = 0; i < n; i++) { p[i * 2] += (Lines.noise(u + i * .33f) - .5f) * 3 * a * s; p[i * 2 + 1] += (Lines.noise(v + i * .33f) - .5f) * 3 * a * s; } }
    private void pull(float w, int rgb, float a, int press) { l.ink(rgb, a).seed(sd * .00001 + sk); l.press = press; l.line(p, null, n, w * s, 0, press == 3); l.press = 0; n = 0; }

    /** Strokes flying out of a middle. */
    public void halo(float x, float y, float rad, int many, float l0, float l1, float w, int seed, float a0, float a1, int... col) { seed(seed); for (int k = 0; k < many; k++) { float a = r(a0, a1), L = r(l0, l1), q = rad * r(.9f, 1.15f), b = bell() * .12f; n = 0; for (int i = 0; i < 9; i++) { float t = i / 8f; to(x + V.cos(a + b * t) * (q + t * L), y + V.sin(a + b * t) * (q + t * L)); } shake(1.6f); pull(w * r(.5f, 1.6f), col[(int) (r() * col.length)], .95f, 1); } }
    /** A splash of short fat strokes; age 0 to 1. */
    public void fat(float x, float y, float size, float age, int seed, int many, int... col) { seed(seed); float out = 1 - (float) Math.pow(1 - age, 2.2); for (int k = 0; k < many; k++) { float a = r() * 6.283f, v = (float) Math.pow(r(.2f, 1), .6), d = size * v * out * 1.6f, L = size * .42f * (1 - age * .8f) * r(.5f, 1.3f), cx = x + V.cos(a) * d, cy = y + V.sin(a) * d + size * .7f * age * age; dab(cx, cy, a, L, L * .26f, col[(int) (r() * col.length)], 1); } }
    private void dab(float x, float y, float a, float L, float w, int rgb, float al) { float c = V.cos(a) * L / 2, q = V.sin(a) * L / 2, b = (r() - .5f) * L * .2f, m = Math.max(.01f, L); n = 0; for (int i = 0; i < 5; i++) { float t = i / 2f - 1, k = b * (1 - t * t); to(x + c * t - q / m * 2 * k, y + q * t + c / m * 2 * k); } pull(w, rgb, al, 3); }
    /** A cloud of loops, growing and coming apart. */
    public void smoke(float x, float y, float size, float age, int seed, int still, int many, int... col) { for (int k = 0; k < many; k++) { seed(still * 31 + k); float a = r() * 6.283f, d = size * (.3f + .9f * age) * r(.2f, 1), cx = x + V.cos(a) * d, cy = y + V.sin(a) * d * .75f - size * .7f * age, R = size * r(.22f, .5f) * (1 + .5f * age), w = r(4, 12) * (1.1f - .7f * age); int m = 2 + (int) (r() * 3), c = 20 * m; n = 0; for (int i = 0; i < c; i++) { float t = i / (c - 1f), u = t * m * 6.283f * (1 - .5f * age), q = R * (.45f + .55f * t); to(cx + V.cos(u + a) * q, cy + V.sin(u + a) * q * .8f); } seed(seed * 53 + k); shake(size * .035f); pull(w, col[k % col.length], .95f, 0); } }
    /** Back and forth, as one crosses something out. */
    public void zig(float x, float y, float w, float h, float a, int turns, float width, int rgb, int seed) { seed(seed); float c = V.cos(a), q = V.sin(a), ox = 0, oy = 0; n = 0; int m = turns * 2; for (int i = 0; i < m; i++) { float px = -w / 2 + w * i / (m - 1f) + bell() * w * .02f, py = ((i & 1) == 0 ? -.5f : .5f) * h + bell() * .1f * h; if (i > 0) for (int j = 0; j < 6; j++) { float t = j / 6f; t = t * t * (3 - 2 * t); float X = ox + (px - ox) * t, Y = oy + (py - oy) * t; to(x + X * c - Y * q, y + X * q + Y * c); } ox = px; oy = py; } pull(width, rgb, .95f, 2); }
    /** Wide dry strokes that jump across the picture; most of them carry what is painted somewhere else. */
    public void swipes(float x0, float y0, float x1, float y1, int many, float big, int seed, int... col) { seed(seed); for (int k = 0; k < many; k++) { float x = r(x0, x1), y = r(y0, y1), a = -.35f + bell() * .22f, L = r(110, 300) * big, w = r(12, 34) * big; boolean other = r() > .45f; float fx = V.clamp(x + bell() * 70, 2, 538), fy = V.clamp(y + bell() * 40, 2, high - 2); int c = col[(int) (r() * col.length)]; if (other) { l.from(fx / 540, 1 - fy / high, .95f); n = 0; float dx = V.cos(a) * L / 2, dy = V.sin(a) * L / 2, b = bell() * L * .05f; for (int i = 0; i < 6; i++) { float t = i / 2.5f - 1; to(x + dx * t, y + dy * t + b * (1 - t * t)); } l.seed(sd * .00001 + sk); l.press = 3; l.line(p, null, n, w * s, 0, true); l.press = 0; } else dab(x, y, a, L, w, c, .95f); } }
    /** Rings round something, by a hand that will not stop. */
    public void rings(float x, float y, float rad, float flat, float turns, float w, int rgb, int seed) { seed(seed); int m = Math.min(300, (int) (turns * 21)); float o = r() * 6, k = r(1.4f, 2.6f); n = 0; for (int i = 0; i < m; i++) { float u = o + i * turns * 6.283f / m, q = rad * (1 + .16f * V.sin(u * k + seed)); to(x + V.cos(u) * q, y + V.sin(u) * q * flat); } shake(rad * .05f); pull(w, rgb, .97f, 2); }
    /** A line through places given in pixels: x, y, x, y... */
    public void trail(float[] q, int m, float w, float wobble, int rgb, float a, int press, int seed) { if (m < 2) return; seed(seed); n = 0; for (int i = 0; i < m && i < 398; i++) { p[i * 2] = q[i * 2]; p[i * 2 + 1] = q[i * 2 + 1]; n++; } shake(wobble); pull(w, rgb, a, press); }

    // ---- the drawn sea
    /** How high the drawn water stands at a place across, in parts; the shaders count the same way. */
    public float brim(float x, float level, float time) { float u = x / 540; return level + (.018f * V.sin(u * 11 + time * 9) + .012f * V.sin(u * 27 - time * 14)) * 540; }
    public void waves(float level, float time, int seed, float much) {
        seed(seed); for (int i = 0; i < 14; i++) edge[i] = bell() * 5; int many = (int) (4 * much) + 1;
        for (int k = 0; k < many; k++) { int a = (int) (r() * 38), b = 76 + (int) (r() * 38); float o = bell() * 3 + k * r(2, 6); n = 0; for (int i = a; i < b; i++) { float x = i * 5 - 15; to(x, brim(x, level, time) + o + edge[Math.min(13, i / 9)]); } shake(3); pull(r(3, 9), (k & 1) == 0 ? BONE : CYAN, .95f, 0); }
        for (int k = 0; k < 16 * much; k++) { float x = r(-60, 540), y = brim(x, level, time) + Math.abs(bell()) * 280 + 16, L = r(60, 260), f = r(4, 11), g = r() * 6, h = r(3, 9); if (y > high + 20) continue; n = 0; for (int i = 0; i < 20; i++) { float u = i / 19f; to(x + u * L, y + V.sin(u * f + g) * h); } shake(1.6f); pull(r(1.6f, 5), r() < .5f ? BONE : CYAN, .9f, 0); }
        for (int k = 0; k < 9 * much; k++) { float x = r(0, 540), y = brim(x, level, time) + Math.abs(bell()) * 240 + 12, w = r(26, 80); if (y > high + 20) continue; curl(x, y, w, 1 + (int) (r() * 3), r(2, 5), r() < .5f ? BONE : CYAN); }
    }
    private void curl(float x, float y, float w, int turns, float width, int rgb) { int m = 14 * turns; n = 0; for (int i = 0; i < m; i++) { float u = i * turns * 6.283f / (m - 1); to(x + u / 6.283f * w * .6f + V.cos(u) * w * .16f, y + V.sin(u) * w * .13f); } shake(1.3f); pull(width, rgb, .9f, 0); }
    /** A few curls of water round a place. */
    public void curls(float x, float y, float wide, int many, int seed) { seed(seed); for (int k = 0; k < many; k++) curl(x + bell() * wide, y + bell() * wide * .25f, r(18, 50), 1 + (int) (r() * 2), r(2, 5), r() < .5f ? BONE : CYAN); }
    private static final float[] FISH = {-1, .02f, -.72f, -.18f, -.3f, -.33f, .12f, -.30f, .48f, -.10f, .66f, 0, .98f, -.30f, .90f, .02f, 1, .32f, .66f, .04f, .42f, .16f, .05f, .30f, -.4f, .27f, -.8f, .12f};
    /** A fish in a few lines, looking left; a turns it, flip 1 or -1 is which way it looks. */
    public void fish(float x, float y, float size, float a, float flip, float wag, int rgb, float al, int seed) {
        float c = V.cos(a) * size, q = V.sin(a) * size; seed(seed); for (int k = 0; k < 3; k++) { int from = (int) (r() * 14), upto = 70 - (int) (r() * 10); n = 0; for (int i = from; i < upto; i++) { float t = i / 70f * 14; int j = (int) t; float f = t - j, X = spline(j, f, 0), Y = spline(j, f, 1); Y += wag * .16f * V.clamp(X + .3f, 0, 2) * V.clamp(X + .3f, 0, 2); X *= flip; to(x + X * c - Y * q, y + X * q + Y * c); } shake(size * .03f); pull(size * r(.028f, .055f) + .6f, rgb, al, 0); }
        n = 0; for (int i = 0; i < 26; i++) { float e = i * 14f / 25, X = (-.62f + V.cos(e) * .07f * e / 14) * flip, Y = -.06f + V.sin(e) * .07f * e / 14; to(x + X * c - Y * q, y + X * q + Y * c); } pull(size * .03f + .5f, rgb, al, 2);
        for (int k = 0; k < 4; k++) { float g = k == 0 ? -.38f : k == 1 ? -.26f : k == 2 ? 0 : .18f; n = 0; for (int i = 0; i < 9; i++) { float u = i / 4f - 1, X = (g + .07f * (1 - u * u)) * flip, Y = u * .2f; to(x + X * c - Y * q, y + X * q + Y * c); } pull(size * .026f + .5f, rgb, al, 0); }
    }
    private static float spline(int j, float t, int c) { float a = FISH[(j + 13) % 14 * 2 + c], b = FISH[j % 14 * 2 + c], d = FISH[(j + 1) % 14 * 2 + c], e = FISH[(j + 2) % 14 * 2 + c]; return .5f * (2 * b + (d - a) * t + (2 * a - 5 * b + 4 * d - e) * t * t + (3 * b - a - 3 * d + e) * t * t * t); }
}
