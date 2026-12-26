package trip.game;

import trip.gfx.Ink;

/** The thirteen places, all of tape: hills are bundles of bands, trees and houses are chevrons and piles, water runs in ribbons. Drawn anew for each picture. */
final class Scenery {
    static final int W = 0xfbf7ea, Y = 0xffc21a, O = 0xff7a1a, R = 0xf0302f, S = 0xff74b1, D = 0xd0206f, P = 0x6a35d0, L = 0x9a6cf5, B = 0x2f74ff, N = 0x1d4fd0, T = 0x1fc7be, U = 0x10908c, G = 0x25b062, E = 0x138048, M = 0xb8e04a;
    /** For each place: sky, haze above the hills, ground, its lighter stripes. In the order of World.LANDS. */
    private static final int[][] LAND = {
        {0xffcc33, 0xffb01f, 0x0f3d38, 0x144a43}, {0xfdf0d2, 0xffdf9a, 0x5c1236, 0x6b1a41}, {0xff9cc4, 0xff86b4, 0x1c1660, 0x261f70}, {0x2ccabf, 0x20b5ae, 0x0c3a4a, 0x114756},
        {0x1d1650, 0x2b1f6b, 0x0d0a28, 0x171239}, {0x0f4643, 0x13544c, 0x06231f, 0x0b302a}, {0xff7f52, 0xff9a5c, 0x2b1566, 0x371e78}, {0xa5d6ff, 0xc4e4ff, 0x3d6fd8, 0x4a7ce2},
        {0xffdf80, 0xffc95c, 0x430b30, 0x54123d}, {0x8f98d8, 0x7a82c8, 0x18122f, 0x221a40}, {0xfbf7ea, 0xf3f0c4, 0x0d4a2f, 0x135a3a}, {0xffb59a, 0xffa184, 0x10265f, 0x173070}, {0xff9d42, 0xff8450, 0xc98a3c, 0xd89a48}};

    private final Ink ink;
    Scenery(Ink ink) { this.ink = ink; }
    /** What of the world is on the screen, the line of the road, the way so far, how high the camera has gone, and the hour. */
    float x0, x1, y0, y1, road, way, up, time;
    boolean home;
    private int land;

    private static float mod(float a, float b) { return a - b * (float) Math.floor(a / b); }
    private static float odd(int k) { int h = k * 0x9E3779B1; h ^= h >>> 15; h *= 0x85EBCA6B; h ^= h >>> 13; return (h & 0xffff) / 65536f; }
    /** The way home is in autumn and towards evening: greens have turned, and the sky is later. */
    private int c(int colour) {
        if (!home) return colour;
        if (colour == G || colour == M) return O; if (colour == E) return 0xb8391c;
        return colour;
    }
    /** Sky and haze on the way home, when it is always about evening. */
    private static final int[][] LATE = {{0xff8a5c, 0xff6f6a}, {0xffb3c1, 0xff9aa8}, {0x9a7bf5, 0x8567ea}, {0x3a62d8, 0x5a7be8}, {0x1d1650, 0x2b1f6b}, {0x2a1c66, 0x3a2680}, {0xe0487a, 0xf0657a}, {0x6f86f0, 0x8a9dff}, {0xff9a5c, 0xff8450}, {0x8f98d8, 0x7a82c8}, {0xffcf9c, 0xffbd8a}, {0xa66cf0, 0xc07cf0}, {0xff6f5a, 0xff8a5c}};
    int sky(int l) { return home ? LATE[l][0] : LAND[l][0]; }
    int ground(int l) { return home ? Folk.mix(LAND[l][2], 0x2a123a, 0.35f) : LAND[l][2]; }
    int ground2(int l) { return home ? Folk.mix(LAND[l][3], 0x2a123a, 0.35f) : LAND[l][3]; }

    // ---- Pieces -----------------------------------------------------------------------------------------------------------------------------------

    private void bar(float x, float y, float w, float h, int c) { ink.bar(x, y, w, h, 4, 0, c(c), 1); }
    private final float[] p = new float[16];
    private void path(float r, float... v) { System.arraycopy(v, 0, p, 0, v.length); ink.bent(p, v.length / 2, r); }
    private void band(float d, float w, int c) { ink.band(d, w - 2, c(c), 1); }
    private void rings(float x, float y, float r, float w, int... cs) { for (int i = 0; i < cs.length; i++) ink.disc(x, y, r - i * w, c(cs[i]), 1); }
    /** Half rings standing on the ground, open below. */
    private void rainbow(float x, float y, float r, float w, int... cs) { for (int i = 0; i < cs.length; i++) { ink.line(); float q = r - (i + 0.5f) * w; ink.to(x - q, y); ink.arc(x, y - 6, q, (float) Math.PI, (float) Math.PI * 2); ink.to(x + q, y); ink.ready(); band(0, w, cs[i]); } }
    private float at(float q, float v) { return road - up * (1 - q) - v; }
    /** A range of hills: how fast it goes by, where, how high; the last colour goes on down. */
    private void hills(float q, float seed, float high, float amp, float w, int... cs) {
        ink.line();
        float o = way * q, step = Math.max(50, (x1 - x0) / 34), a = (float) Math.floor((x0 + o) / step) * step - o;
        for (float x = a - step; x < x1 + step * 2; x += step) ink.to(x, at(q, high + hill(x + o, seed) * amp));
        ink.ready();
        for (int i = 0; i < cs.length; i++) band((i + 0.5f) * w, w, cs[i]);
        ink.band(cs.length * w + 700, 1402, c(cs[cs.length - 1]), 1);
    }
    private static float hill(float x, float s) { return (float) (Math.sin(x * 0.0013f + s) + 0.55 * Math.sin(x * 0.0029f + s * 2.3f)); }
    private void pine(float x, float y, float s, int a, int b) {
        bar(x, y - 20 * s, 18 * s, 50 * s, a == W ? L : 0xb06a34);
        for (int i = 0; i < 5; i++) { float w = (118 - i * 19) * s, yy = y - (40 + i * 50) * s; path(4, x - w, yy, x, yy - 74 * s, x + w, yy); band(11 * s, 23 * s, a); band(33 * s, 21 * s, b); }
    }
    private void ball(float x, float y, float s, int... cs) { bar(x, y - 60 * s, 16 * s, 130 * s, 0xb06a34); rings(x, y - 170 * s, 92 * s, 20 * s, cs); }
    /** A house of bands, one inside the other. */
    private void house(float x, float y, float w, float h, int door, int... cs) {
        float t = 20;
        int in = cs[cs.length - 1];
        ink.patch(x - w / 2 + 10, y, x - w / 2 + 10, y - h, x + w / 2 - 10, y - h, x + w / 2 - 10, y, c(in), 1); ink.patch(x - w / 2 + 10, y - h + 2, x, y - h - w * 0.42f, x, y - h - w * 0.42f, x + w / 2 - 10, y - h + 2, c(in), 1);
        path(6, x - w / 2, y, x - w / 2, y - h, x, y - h - w * 0.42f, x + w / 2, y - h, x + w / 2, y);
        for (int i = 0; i < cs.length; i++) band((i + 0.5f) * t, t, cs[i]);
        bar(x - w * 0.16f, y - 52, w * 0.17f, 104, door); bar(x - w * 0.16f + 10, y - 50, 5, 14, W);
        for (int i = 0; i < 4; i++) bar(x + w * 0.17f, y - 62 - i * 17, w * 0.20f, 15, i % 2 == 0 ? Y : W);
    }
    private void tower(float x, float y, float w, float h, int seed, int... cs) {
        float t = w / cs.length;
        for (int i = 0; i < cs.length; i++) bar(x - w / 2 + (i + 0.5f) * t, y - (h - Math.abs(i - (cs.length - 1) / 2f) * 26) / 2, t - 2, h - Math.abs(i - (cs.length - 1) / 2f) * 26, cs[i]);
        for (int i = 0; i < (int) (h / 74); i++) if (odd(seed * 31 + i) > 0.35f) bar(x - w * 0.12f + (i % 2) * w * 0.24f, y - h + 90 + i * 66, w * 0.2f, 24, Y);
    }
    private void mountain(float x, float y, float w, float h, float t, int cap, int... cs) {
        path(8, x - w / 2, y + 60, x, y - h, x + w / 2, y + 60);
        for (int i = 0; i < 9; i++) band((i + 0.5f) * t, t, cs[i % cs.length]);
        ink.patch(x - w * 0.14f, y - h * 0.42f, x, y - h + 9 * t, x + w * 0.14f, y - h * 0.42f, x, y + 60, c(cs[0]), 1);
        if (cap != 0) for (int i = 0; i < 3; i++) { float q = 0.10f + i * 0.055f; path(4, x - w / 2 * q, y - h + (h + 60) * q, x, y - h, x + w / 2 * q, y - h + (h + 60) * q); band(t * 0.5f + i * t, t, cap); }
    }
    private void cloud(float x, float y, float s, int a, int b) { float[] w = {120, 230, 330, 250}, o = {30, -10, 6, 24}; for (int i = 0; i < 4; i++) ink.bar(x + o[i] * s, y + i * 25 * s, w[i] * s, 23 * s, 12 * s, 0, c(i % 2 == 0 ? a : b), 1); }
    private void clouds(float high, int a, int b) { float o = way * 0.05f + time * 9, P = 1150; for (int k = (int) Math.floor((x0 + o) / P) - 1; k <= (x1 + o) / P + 1; k++) cloud(k * P - o + 400 * odd(k), at(0.05f, high + 420 * odd(k * 7 + 3)), 0.8f + 0.7f * odd(k + 90), a, b);
        o = way * 0.09f + time * 16; P = 1500; for (int k = (int) Math.floor((x0 + o) / P) - 1; k <= (x1 + o) / P + 1; k++) cloud(k * P - o + 700 * odd(k + 50), at(0.05f, high + 720 + 330 * odd(k * 5 + 1)), 1.7f + 0.9f * odd(k + 70), a, b); }
    /** Ribbons of water from this height down, each with its own waves. */
    private void water(float q, float high, float w, int... cs) {
        for (int i = 0; i < cs.length; i++) {
            ink.line(); float o = way * q, step = 46, a = (float) Math.floor((x0 + o) / step) * step - o;
            for (float x = a - step; x < x1 + step * 2; x += step) ink.to(x, at(q, high - i * w) + 7 * (float) Math.sin((x + o) * 0.018f + time * (1.2f + 0.3f * i) + i * 1.9f));
            ink.ready(); band(w / 2, w + (i == cs.length - 1 ? 0 : 3), cs[i]);
            if (i == cs.length - 1) ink.band(w / 2 + 700, 1404, c(cs[i]), 1);
        }
    }
    private void boat(float x, float y, float s, int hull, int a, int b) {
        y += 5 * (float) Math.sin(time * 1.4f + x * 0.004f);
        for (int i = 0; i < 3; i++) bar(x, y - 8 * s - (2 - i) * 21 * s, (190 - i * 28) * s, 19 * s, i == 1 ? W : hull);
        bar(x, y - 170 * s, 9 * s, 250 * s, 0xb06a34);
        for (int i = 0; i < 9; i++) bar(x + (14 + (9 - i) * 7) * s, y - (270 - i * 23) * s, (24 + i * 14) * s, 21 * s, i % 3 == 1 ? b : a);
    }
    private void lamp(float x, float y, float s) { ink.disc(x, y - 310 * s, 90 * s, Y, 0.16f); ink.disc(x, y - 310 * s, 58 * s, Y, 0.25f); bar(x, y - 150 * s, 12 * s, 300 * s, L); ink.disc(x, y - 310 * s, 27 * s, W, 1); bar(x, y - 344 * s, 74 * s, 12 * s, L); }
    /** Poles by the road, with a wire. They tell how fast it goes. */
    private void poles(World w, float gap, int c) {
        for (int k = (int) Math.floor((x0 + way) / gap) - 1; k <= (x1 + way) / gap; k++) {
            float a = k * gap - way, b = a + gap, ya = w.ground(a) - 330, yb = w.ground(b) - 330;
            bar(a, ya + 165, 15, 340, c); bar(a, ya + 14, 76, 11, c); bar(a, ya + 38, 52, 11, c);
            ink.line(); for (int i = 0; i <= 10; i++) { float u = i / 10f; ink.to(a + gap * u, ya + 12 + (yb - ya) * u + 74 * 4 * u * (1 - u)); } ink.ready(); ink.band(0, 4.5f, c(c), 0.9f);
        }
    }
    interface Prop { void draw(float x, float y, int k); }
    /** The same kind of thing again and again along a range, never quite the same. */
    private void along(float q, float seed, float high, float amp, float gap, Prop f) {
        float o = way * q; int s = (int) (seed * 100);
        for (int k = (int) Math.floor((x0 - 500 + o) / gap); k <= (x1 + 500 + o) / gap; k++) { float x = (k + 0.7f * odd(k + s)) * gap - o; f.draw(x, at(q, high + hill(x + o, seed) * amp) + 26, k + s); }
    }

    // ---- The places --------------------------------------------------------------------------------------------------------------------------------

    /** Everything behind the road. */
    void behind(int l, World w) {
        land = l;
        ink.gloss = 0.3f;
        ink.fill(x0 - 9, y0 - 9, x1 + 9, y1 + 9, sky(l), 1);
        float mid = (x0 + x1) / 2, wide = x1 - x0;
        // A calm step of colour above the hills.
        ink.bar(mid, at(0.04f, 360), wide + 40, 900, 0, 0, home ? LATE[l][1] : LAND[l][1], 1);
        switch (l) {
            case 0:
                rings(x0 + wide * 0.72f, at(0.04f, 900), 330, 52, O, R, S, W, Y); clouds(1330, W, 0xffe9a8);
                hills(0.10f, 1, 470, 90, 46, T, U, 0x0b6f6d); hills(0.24f, 4, 280, 70, 44, G, E, M, E);
                along(0.24f, 4, 280, 70, 640, new Prop() { public void draw(float x, float y, int k) { if (k % 3 == 0) house(x, y, 210, 120, D, R, W, O); else ball(x, y, 0.9f + 0.4f * odd(k), k % 2 == 0 ? new int[]{E, G, M} : new int[]{U, T, W}); } });
                hills(0.52f, 7, 90, 36, 40, M, G, E, 0x0f5c40); break;
            case 1:
                rings(x0 + wide * 0.26f, at(0.04f, 1010), 260, 44, Y, O, R, W); clouds(1420, Y, O);
                hills(0.10f, 2, 440, 110, 48, O, R, D); hills(0.24f, 5, 250, 60, 40, Y, O, Y, O, R);
                along(0.24f, 5, 250, 60, 1500, new Prop() { public void draw(float x, float y, int k) { mill(x, y, 0.62f, time * 0.7f + k); } });
                hills(0.52f, 3, 90, 30, 30, Y, W, Y, O, Y, D); break;
            case 2:
                rings(x0 + wide * 0.66f, at(0.04f, 960), 300, 60, W, S, Y, O); clouds(1380, W, S);
                hills(0.08f, 3, 560, 130, 50, L, P, 0x55299f); hills(0.16f, 6, 420, 60, 40, D, 0xa01860, 0x7d1552);
                water(0.30f, 330, 38, T, B, W, B, N, T, N, 0x2a2388);
                along(0.38f, 1, 210, 0, 1300, new Prop() { public void draw(float x, float y, int k) { boat(x, y, 0.9f, R, W, k % 2 == 0 ? Y : S); } }); break;
            case 3:
                rings(x0 + wide * 0.30f, at(0.04f, 980), 240, 40, W, Y, O, Y); clouds(1350, W, 0xd8fff6);
                hills(0.10f, 5, 450, 100, 46, U, 0x0c7a80, 0x0b6a75);
                along(0.24f, 2, 270, 50, 470, new Prop() { public void draw(float x, float y, int k) { int[][] q = {{R, W, O}, {Y, O, W}, {P, L, W}, {S, D, W}}; house(x, y, 190 + 60 * odd(k), 100 + 90 * odd(k + 5), N, q[k & 3]); } });
                hills(0.24f, 2, 240, 50, 40, Y, O, R, D); hills(0.52f, 8, 80, 30, 38, S, D, P, 0x3a1c86); break;
            case 4:
                rings(x0 + wide * 0.74f, at(0.04f, 1060), 190, 36, W, Y, W, Y); stars(80, W);
                along(0.10f, 3, 200, 0, 250, new Prop() { public void draw(float x, float y, int k) { tower(x, y, 190, 420 + 420 * odd(k), k, 0x3a2a86, 0x45339a, 0x3a2a86); } });
                along(0.28f, 4, 90, 0, 330, new Prop() { public void draw(float x, float y, int k) { int[][] q = {{P, L, P, L}, {N, B, N}, {D, S, D}, {U, T, U, T}}; tower(x, y, 230, 360 + 330 * odd(k + 9), k + 50, q[k & 3]); } });
                hills(0.28f, 0, 80, 0, 40, S, D, P, 0x2a1c66);
                along(0.6f, 8, 0, 0, 760, new Prop() { public void draw(float x, float y, int k) { lamp(x, y, 0.8f); } }); break;
            case 5:
                rings(x0 + wide * 0.32f, at(0.04f, 1120), 170, 30, W, 0xd8ffe0, W, 0xd8ffe0); stars(40, 0xd8ffe0);
                trees(0.10f, 2, 260, 330, 2.6f, 0x17695a, 0x125548); hills(0.10f, 2, 240, 40, 40, 0x17695a, 0x125548);
                trees(0.26f, 6, 130, 300, 2.0f, E, 0x1c9a74); hills(0.26f, 6, 120, 30, 36, E, 0x1c9a74, 0x0d5a44);
                trees(0.55f, 9, 20, 520, 2.7f, G, M); hills(0.55f, 9, 20, 10, 40, G, 0x0d5a44); break;
            case 6:
                rings(x0 + wide * 0.24f, at(0.04f, 1120), 210, 38, Y, W, Y, O); clouds(1500, W, 0xffd0a0);
                along(0.10f, 3, 160, 0, 900, new Prop() { public void draw(float x, float y, int k) { mountain(x, y, 1500, 800 + 330 * odd(k), 66, W, P, 0x55299f); } });
                along(0.22f, 5, 60, 0, 1050, new Prop() { public void draw(float x, float y, int k) { mountain(x, y, 1250, 460 + 240 * odd(k), 58, W, D, 0xa01860); } });
                hills(0.40f, 2, 150, 60, 42, O, R, D, 0x7d1552); trees(0.52f, 4, 40, 700, 1.4f, U, T); hills(0.52f, 4, 40, 20, 38, T, U, 0x3a1c86); break;
            case 7:
                rings(x0 + wide * 0.70f, at(0.04f, 1180), 170, 32, W, 0xd8ecff, W); clouds(1500, W, 0xd8ecff);
                along(0.10f, 7, 160, 0, 860, new Prop() { public void draw(float x, float y, int k) { mountain(x, y, 1450, 860 + 380 * odd(k), 64, W, 0x7fb0ff, 0x5f95f6); } });
                hills(0.24f, 3, 240, 90, 44, W, 0xd8ecff, 0xa5c8ff, 0x7fb0ff); trees(0.38f, 6, 130, 480, 1.7f, W, U); hills(0.38f, 6, 110, 30, 40, W, 0xd8ecff, 0x7fb0ff, B); break;
            case 8:
                rings(x0 + wide * 0.52f, at(0.04f, 1240), 200, 36, W, O, R, S);
                cliffs(0.10f, 780, 340, 620, 1, R, O, R, D); cliffs(0.22f, 480, 300, 900, 2, D, 0xa01860, P, 0x7d1552);
                water(0.40f, 250, 40, W, T, B, T, N, B, 0x1a3aa0); break;
            case 9:
                stars(30, W); rings(x0 + wide * 0.24f, at(0.04f, 1180), 150, 30, W, 0xd3c9ee, W);
                along(0.10f, 4, 130, 0, 900, new Prop() { public void draw(float x, float y, int k) { mountain(x, y, 1600, 1060 + 300 * odd(k), 70, W, P, 0x55299f); } });
                along(0.26f, 9, 20, 0, 1200, new Prop() { public void draw(float x, float y, int k) { mountain(x, y, 1500, 560 + 260 * odd(k), 60, 0, 0x45339a, 0x3a2a86); } });
                hills(0.5f, 2, 70, 20, 40, L, P, 0x3a2a86, 0x2a1c66); break;
            case 10:
                rings(x0 + wide * 0.70f, at(0.04f, 1020), 280, 50, Y, W, O, Y); clouds(1420, 0xffe58a, 0xfff2b8);
                hills(0.10f, 1, 500, 100, 46, T, U, 0x0c7a80); hills(0.24f, 4, 300, 70, 34, M, G, M, G, E);
                along(0.24f, 4, 300, 70, 300, new Prop() { public void draw(float x, float y, int k) { ball(x, y, 0.72f, E, G, Y); } });
                hills(0.52f, 7, 80, 20, 36, Y, M, G, E); break;
            case 11:
                rings(x0 + wide * 0.30f, at(0.04f, 1000), 270, 48, R, O, Y, W); clouds(1400, W, 0xffd9c4);
                hills(0.08f, 2, 430, 50, 40, P, 0x55299f); water(0.18f, 380, 34, T, B, T, N, B, N, W, N, B, 0x173fae);
                along(0.24f, 5, 260, 0, 560, new Prop() { public void draw(float x, float y, int k) { boat(x, y, 0.8f + 0.5f * odd(k), k % 2 == 0 ? R : P, k % 3 == 0 ? Y : W, k % 2 == 0 ? O : T); } });
                along(0.52f, 1, 20, 0, 900, new Prop() { public void draw(float x, float y, int k) { house(x, y, 230, 110, W, k % 2 == 0 ? new int[]{G, W, E} : new int[]{R, W, D}); } }); hills(0.52f, 1, 20, 0, 34, W, 0xd3c9ee, 0x3a56b0); break;
            default:
                rings(x0 + wide * 0.60f, at(0.04f, 640), 520, 74, R, O, S, Y, W); clouds(1460, W, 0xffd9c4);
                water(0.12f, 480, 40, D, S, P, B, W, B, N, T, B, T, W, T);
                along(0.2f, 5, 300, 0, 1300, new Prop() { public void draw(float x, float y, int k) { boat(x, y, 0.9f, R, W, Y); } });
                hills(0.52f, 3, 40, 14, 36, W, 0xffe3a0, 0xf2bd62); break;
        }
        ink.gloss = 1;
    }
    private void trees(float q, float seed, float high, float gap, final float s, final int a, final int b) { along(q, seed, high, 30, gap, new Prop() { public void draw(float x, float y, int k) { pine(x, y + 10, s * (0.8f + 0.5f * odd(k + 3)), a, b); } }); }
    private void stars(int n, int col) { for (int i = 0; i < n; i++) { float x = x0 + mod(odd(i) * 7919 - way * 0.01f, x1 - x0), y = at(0.04f, 800 + 1500 * odd(i + 400)), r = 14 + 12 * odd(i + 77); float a = 0.55f + 0.45f * (float) Math.sin(time * (0.8f + odd(i + 5)) + i); ink.bar(x, y, r * 2, 5, 2, 0, col, a); ink.bar(x, y, 5, r * 2, 2, 0, col, a); } }
    /** Walls of rock: bundles that run flat, fall, and run on. */
    private void cliffs(float q, float high, float amp, float gap, int seed, int... cs) {
        ink.line(); float o = way * q;
        for (int k = (int) Math.floor((x0 + o) / gap) - 1; k <= (x1 + o) / gap + 1; k++) { float x = k * gap - o, y = at(q, high + amp * odd(k * 3 + seed)); ink.to(x + 10, y); ink.to(x + gap - 60, y); }
        ink.ready();
        for (int i = 0; i < 16; i++) band((i + 0.5f) * 52, 52, cs[i % cs.length]);
        ink.band(16 * 52 + 600, 1202, c(cs[cs.length - 1]), 1);
    }
    void mill(float x, float y, float s, float turn) {
        for (int i = 0; i < 16; i++) bar(x, y - (12 + i * 25) * s, (210 - i * 7) * s, 23 * s, i % 4 == 0 ? R : i % 2 == 0 ? W : 0xf3e2c0);
        for (int i = 0; i < 4; i++) bar(x, y - (412 + i * 22) * s, (130 - i * 30) * s, 20 * s, i % 2 == 0 ? D : R);
        for (int k = 0; k < 4; k++) { ink.turn(turn + k * (float) Math.PI / 2, 0, 0, x, y - 430 * s); bar(0, -150 * s, 9 * s, 300 * s, 0x7d4420); for (int i = 0; i < 9; i++) bar(30 * s, -(80 + i * 27) * s, 58 * s, 23 * s, i % 2 == 0 ? N : W); ink.undo(); }
        rings(x, y - 430 * s, 20 * s, 9 * s, Y, R);
    }

    /** What stands at the stop itself: x is its left edge, y the ground. */
    void set(int l, float x, float y, World w) {
        ink.gloss = 0.5f;
        switch (l) {
            case 0: { house(x + 720, y, 420, 190, N, R, W, O, W); ball(x + 1190, y, 1.7f, E, G, M, Y); ball(x + 330, y, 1.3f, U, T, W); } break;
            case 1: mill(x + 560, y, 1.75f, time * 0.35f); ball(x + 1120, y, 1.5f, O, Y, W, R); house(x + 1400, y, 260, 120, P, D, S, W); break;
            case 2: house(x + 480, y, 420, 170, R, P, L, W); for (int i = 0; i < 7; i++) bar(x + 1010 + i * 62, y - 30, 14, 70, 0xb06a34); bar(x + 1200, y - 66, 480, 17, W); bar(x + 1200, y - 48, 480, 17, S); ball(x + 860, y, 1.3f, D, S, W); break;
            case 3: house(x + 330, y, 470, 230, W, G, M, W, G); house(x + 1010, y, 470, 230, Y, N, B, W, B); bar(x + 670, y - 60, 130, 14, W); for (int i = 0; i < 3; i++) bar(x + 625 + i * 45, y - 45, 14, 90, W); break;
            case 4: rainbow(x + 720, y, 440, 46, P, S, W, R, Y, D); ink.patch(x + 560, y, x + 560, y - 170, x + 880, y - 170, x + 880, y, 0x140f33, 1); for (int i = 0; i < 11; i++) { boolean on = ((int) (time * 3) + i) % 3 == 0; float a = (float) (Math.PI + Math.PI * (i + 0.5f) / 11); ink.disc(x + 720 + 440 * (float) Math.cos(a), y - 6 + 440 * (float) Math.sin(a), 15, on ? W : Y, 1); } for (int i = 0; i < 6; i++) bar(x + 720, y - 185 + i * 17, 330 - i * 8, 15, i % 2 == 0 ? Y : W); lamp(x + 170, y, 1.4f); lamp(x + 1290, y, 1.4f); break;
            case 5: pine(x + 260, y, 3.1f, G, M); pine(x + 1220, y, 3.6f, E, G); for (int i = 0; i < 6; i++) path3(x + 740, y, 330 - i * 34, 300 - i * 32, i % 2 == 0 ? O : W); break;
            case 6: for (int i = 0; i < 7; i++) path3(x + 720, y, 400 - i * 36, 460 - i * 44, new int[]{R, W, R, W, Y, W, O}[i]); bar(x + 720, y - 52, 70, 104, N); for (int i = 0; i < 8; i++) bar(x + 1270, y - 14 - i * 25, 130 - (i % 2) * 14, 21, i % 2 == 0 ? 0xb06a34 : 0x7d4420); bar(x + 230, y - 190, 16, 380, W); for (int i = 0; i < 3; i++) bar(x + 285 - i * 8, y - 350 + i * 22, 120 - i * 16, 20, i == 1 ? W : R); break;
            case 7: pine(x + 300, y, 2.6f, W, U); pine(x + 1180, y, 3.0f, W, T); for (int i = 0; i < 9; i++) ink.bar(x + 760, y - 14 - i * 24, 520 - i * i * 6, 22, 11, 0, i % 2 == 0 ? W : 0xd8ecff, 1); break;
            case 8: for (int i = 0; i < 9; i++) bar(x + 640 + i * 80, y - 30, 16, 80, 0x7d4420); bar(x + 960, y - 72, 720, 18, W); bar(x + 960, y - 52, 720, 18, R); house(x + 1240, y, 280, 130, T, Y, O, W); bar(x + 560, y - 190, 18, 380, 0x7d4420); ink.bar(x + 560, y - 330, 250, 88, 6, -0.03f, W, 1); for (int i = 0; i < 3; i++) ink.bar(x + 560, y - 356 + i * 26, 210, 9, 2, -0.03f, D, 1); break;
            case 9: tunnel(x + 760, y); break;
            case 10: ball(x + 300, y, 2.2f, E, G, M, Y); ball(x + 1190, y, 2.5f, E, G, M, G, Y); ball(x + 760, y, 1.7f, U, G, Y); lemons(x, y); break;
            case 11: house(x + 420, y, 480, 210, N, G, W, E, W); for (int i = 0; i < 5; i++) bar(x + 1010 + i * 90, y - 26, 16, 70, 0x7d4420); bar(x + 1190, y - 62, 480, 18, W); boat(x + 1230, y - 80, 1.7f, R, Y, O); break;
            default:
                for (int i = 0; i < 4; i++) rainbow(x + 330 + i * 290, y - 150, 170, 26, i % 2 == 0 ? P : D, W, i % 2 == 0 ? S : Y);
                for (int i = 0; i < 5; i++) bar(x + 185 + i * 290, y - 80, 30, 160, W); bar(x + 765, y - 158, 1240, 24, W); bar(x + 765, y - 370, 1180, 20, R); bar(x + 765, y - 392, 1120, 20, W); bar(x + 765, y - 414, 1060, 20, Y);
                rings(x + 765, y - 470, 52, 15, R, W, O); bar(x + 1270, y - 42, 230, 16, 0x7d4420); bar(x + 1270, y - 62, 230, 16, 0xb06a34); bar(x + 1190, y - 18, 14, 40, 0x7d4420); bar(x + 1350, y - 18, 14, 40, 0x7d4420);
        }
        // The sign of the line, at every stop.
        if (l != 7 && l != 9) { float sx = x + 60; bar(sx, y - 150, 13, 300, W); rings(sx, y - 330, 54, 13, R, W); ink.middle(Ink.TITLE, 66, "7", sx, y - 307, R, 1); }
        ink.gloss = 1;
    }
    private void path3(float x, float y, float w, float h, int c) { path(6, x - w, y, x, y - h, x + w, y); band(18, 37, c); }
    private void lemons(float x, float y) { for (int i = 0; i < 9; i++) { float a = i * 2.4f, r = 40 + i * 13; ink.disc(x + 1190 + r * (float) Math.cos(a), y - 425 + r * (float) Math.sin(a), 17, Y, 1); ink.disc(x + 300 + r * 0.8f * (float) Math.cos(a + 1), y - 374 + r * 0.8f * (float) Math.sin(a + 1), 15, Y, 1); } }
    private void tunnel(float x, float y) {
        mountain(x, y, 2300, 1250, 78, 0, 0x55299f, P);
        rainbow(x, y, 760, 60, Y, 0x2a1c66, O, 0x2a1c66, R); ink.patch(x - 460, y, x - 460, y - 5, x + 460, y - 5, x + 460, y, 0x120d24, 1); ink.disc(x, y - 6, 460, 0x120d24, 1); ink.patch(x - 1400, y - 2, x + 1400, y - 2, x + 1400, y + 520, x - 1400, y + 520, ground(9), 1);
    }
    /** The barn that Number 7 slept in. open runs from 0 (shut) to 1 (she has burst out of it). */
    void barn(float x, float y, float open, boolean front) {
        float w = 1300, h = 1110, cx = x + 540;
        if (!front) {
        ink.patch(cx - w / 2, y, cx - w / 2, y - h, cx + w / 2, y - h, cx + w / 2, y, 0x2a0f1c, 1);
        ink.patch(cx - w / 2, y - h + 2, cx, y - h - 330, cx, y - h - 330, cx + w / 2, y - h + 2, 0x2a0f1c, 1);
        path(10, cx - w / 2, y, cx - w / 2, y - h, cx, y - h - 330, cx + w / 2, y - h, cx + w / 2, y);
        int[] q = {R, 0xa31a26, R, W}; for (int i = 0; i < 4; i++) band(-30 + (i + 0.5f) * 27, 27, q[i]);
        return; }
        // Its front is planks. When the bus comes, each flies off on its own.
        int n = 17; float pw = (w - 130) / n;
        for (int i = 0; i < n; i++) {
            float u = Math.max(0, open * 1.25f - 0.25f * odd(i)), px = cx - w / 2 + 65 + (i + 0.5f) * pw, top = h + 210 - Math.abs(i - (n - 1) / 2f) * 32;
            float fx = u * (900 + 1700 * odd(i + 20)), fy = -u * (1500 * odd(i + 31) + 700) + u * u * 1900, a = u * (odd(i + 7) - 0.4f) * 9;
            if (u < 1.7f) ink.bar(px + fx, y - top / 2 + fy, pw - 3, top, 4, a, i % 2 == 0 ? R : 0xa31a26, 1);
        }
        if (open <= 0) { for (int i = 0; i < 2; i++) ink.bar(cx, y - 260 - i * 420, w - 150, 26, 4, 0, W, 1); }
    }
    void poles(World w) { int l = land; if (l == 7 || l == 8 || l == 11 || l == 12) return; poles(w, 1180, l == 4 || l == 5 || l == 9 ? L : l == 10 ? 0xb06a34 : W); }
}
