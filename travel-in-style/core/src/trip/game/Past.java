package trip.game;

import trip.gfx.Ink;

/** Five pictures of long ago, all by night. The game shows them without a word. Each is 960 by 720. */
final class Past {
    static final int W = 960, H = 720;
    private static final int CREAM = 0xfbf7ea, Y = 0xffc21a, O = 0xff7a1a, R = 0xf0302f, S = 0xff74b1, B = 0x2f74ff, T = 0x1fc7be, DARK = 0x17132a;
    private static final int[] NIGHT = {0x231c5e, 0x2c2470, 0x382d86};
    private final Ink ink; private final Folk folk;
    Past(Ink ink, Folk folk) { this.ink = ink; this.folk = folk; }

    private void bar(float x, float y, float w, float h, int c) { ink.bar(x, y, w, h, 4, 0, c, 1); }
    private void sky() { ink.fill(0, 0, W, H, NIGHT[0], 1); for (int i = 0; i < 12; i++) bar(W / 2, 14 + i * 32, W + 40, 30, NIGHT[i % 3 == 0 ? 1 : i % 3 == 1 ? 0 : 2]); }
    private void rain() { for (int i = 0; i < 70; i++) ink.bar((i * 397) % (W + 160) - 60, (i * 211) % H, 5, 46 + i % 4 * 14, 2, 0.34f, 0xa8b4ff, 0.75f); }
    private void range(float high, float w, int... c) { ink.bent(new float[]{-60, 420 - high * 0.2f, 190, 260 - high, 350, 330 - high, 560, 150 - high, 770, 290 - high, 1040, 170 - high}, 6, 26); for (int i = 0; i < c.length; i++) ink.band((i + 0.5f) * w, w - 2, c[i], 1); ink.band(c.length * w + 400, 802, c[c.length - 1], 1); }
    private void somebody(String n, float x, float y, float s, int face, boolean sit, float[] hands, String mood) {
        World.Body b = new World.Body(0); b.face = b.tface = b.glance = face; b.side = true; b.sit = sit; b.mood = mood; for (int i = 0; i < 4; i++) b.hand[i] = hands[i]; b.blink = 1; b.phase = 0.4f;
        folk.draw(ink, b, n, x, y, s, 0, 0xffffff);
    }
    private void bus(float x, float y, float k) {
        ink.bar(x, y - 150 * k, 270 * k, 250 * k, 26 * k, 0, DARK, 1);
        int[] c = {R, O, Y, CREAM, 0, 0, 0, CREAM, Y, O, R, 0, 0, 0, CREAM, Y, O, R};
        for (int i = 0; i < c.length; i++) if (c[i] != 0) ink.bar(x, y - (262 - i * 14) * k, (i == 0 ? 226 : i == 1 ? 246 : 260) * k, 12.5f * k, 4 * k, 0, c[i], 1);
        for (int j = 0; j < 2; j++) for (int i = 0; i < 4; i++) ink.bar(x + (-92 + i * 61) * k, y - (189 - j * 98) * k, 48 * k, 36 * k, 4 * k, 0, 0xffe08a, 1);
        for (int i = -1; i <= 1; i += 2) { ink.disc(x + i * 82 * k, y - 8 * k, 28 * k, DARK, 1); ink.disc(x + i * 82 * k, y - 8 * k, 17 * k, CREAM, 1); ink.disc(x + i * 82 * k, y - 8 * k, 9 * k, O, 1); }
    }
    private void moon(float x, float y) { for (int i = 0; i < 4; i++) ink.disc(x, y, 104 - i * 19, new int[]{0x4a3aa0, 0x6a55c4, Y, 0xfff0b8}[i], 1); }
    private void arch(float x, float y, float r, float w, int in, int... c) { for (int i = 0; i < c.length; i++) { ink.line(); ink.to(x - r - i * w, y); ink.arc(x, y - 4, r + i * w, (float) Math.PI, (float) Math.PI * 2); ink.to(x + r + i * w, y); ink.ready(); ink.band(0, w - 2, c[i], 1); } ink.disc(x, y - 4, r - w / 2, in, 1); }

    void draw(String n) {
        ink.gloss = 0;
        if (n.equals("storm")) {
            // The bus turns back in the storm: her lamps shine to the left, away from the mountain.
            sky(); range(0, 24, 0x4f3fae, 0x43359a, 0x372b84, 0x2c226c);
            for (int i = 0; i < 4; i++) { float x = new float[]{90, 180, 850, 930}[i]; for (int j = 0; j < 5; j++) { float w = 56 - j * 9, y = 560 - j * 32; ink.bent(new float[]{x - w, y, x, y - 40, x + w, y}, 3, 3); ink.band(6, 14, 0x1b1550, 1); ink.band(21, 13, 0x10908c, 1); } }
            ink.bent(new float[]{-60, 640, 400, 590, 1040, 560}, 3, 300); for (int i = 0; i < 9; i++) ink.band(i * 22 + 11, 20, i % 2 == 0 ? 0x17132a : 0x2c2548, 1);
            for (int i = 0; i < 4; i++) { ink.patch(440, 540, 440, 552, -40, 660 + i * 26 - 30, -40, 470 - i * 26 + 30, Y, 0.16f); }
            bus(570, 600, 1.1f); rain();
        } else if (n.equals("baby")) {
            ink.fill(0, 0, W, H, 0xb51d2c, 1); for (int i = 0; i < 14; i++) bar(W / 2, 14 + i * 28, W + 40, 25, i % 3 == 0 ? 0xffc21a : i % 3 == 1 ? 0xff7a1a : 0xf0302f);
            for (int i = 0; i < 3; i++) { float x = 160 + i * 320; ink.bar(x, 190, 240, 230, 22, 0, CREAM, 1); ink.bar(x, 190, 212, 202, 12, 0, NIGHT[0], 1); for (int j = 0; j < 9; j++) ink.bar(x - 88 + j * 22, 120 + j * 53 % 130, 4, 44, 2, 0.34f, 0xa8b4ff, 0.8f); }
            for (int i = 0; i < 9; i++) bar(W / 2, 480 + i * 28, W + 40, 26, i % 2 == 0 ? 0x10908c : 0x1fa79f);
            somebody("mother", 360, 830, 1.32f, 1, true, new float[]{70, 58, 24, 66}, "glad");
            // The bundle in her arm.
            for (int i = 0; i < 6; i++) ink.bar(452, 602 - i * 15, 150 - Math.abs(i - 2) * 16, 14, 6, -0.12f, i % 2 == 0 ? CREAM : S, 1);
            ink.disc(510, 520, 31, 0x955a2c, 1); ink.disc(511, 520, 27, 0xb8743f, 1); ink.bar(500, 521, 13, 4, 2, 0, DARK, 1); ink.bar(522, 521, 13, 4, 2, 0, DARK, 1); ink.bar(512, 533, 9, 4, 2, 0, DARK, 1);
            somebody("young", 740, 880, 1.32f, -1, true, new float[]{-88, 28, -60, 60}, "talk");
            for (int i = 0; i < 3; i++) { float x = 610 - i * 26, y = 330 - i * 74; ink.bar(x, y, 30, 20, 9, -0.3f, CREAM, 1); ink.bar(x + 13, y - 30, 6, 62, 2, 0, CREAM, 1); ink.bar(x + 25, y - 55, 28, 11, 2, 0.3f, CREAM, 1); }
        } else if (n.equals("walk")) {
            // The driver goes on alone on foot, into the tunnel, in the light of the bus.
            sky(); range(120, 26, 0x4f3fae, 0x5a48bc, 0x43359a, 0x372b84);
            arch(480, 520, 210, 30, 0x0e0b1f, 0x6a55c4, 0x8f78e8, 0x6a55c4);
            for (int i = 0; i < 9; i++) bar(W / 2, 534 + i * 24, W + 40, 22, i % 2 == 0 ? 0x17132a : 0x2c2548);
            for (int i = 0; i < 3; i++) ink.patch(440 - i * 6, 516, 520 + i * 6, 516, 640 + i * 80, 730, 320 - i * 80, 730, Y, 0.16f);
            somebody("gone", 480, 640, 0.92f, 0, false, new float[]{30, 104, -30, 104}, "calm");
            for (int i = 0; i < 5; i++) bar(250, 690 - i * 19, 150, 17, i % 2 == 0 ? 0xb06a34 : 0x7d4420); ink.line(); ink.arc(250, 600, 24, (float) Math.PI, (float) Math.PI * 2); ink.ready(); ink.band(0, 9, 0x7d4420, 1); rain();
        } else if (n.equals("lantern")) {
            // Inside the tunnel: a small lantern at the far end, and somebody who comes towards it.
            ink.fill(0, 0, W, H, 0x0e0b1f, 1); for (int i = 0; i < 7; i++) { ink.line(); ink.arc(620, 520, 620 - i * 64, (float) Math.PI, (float) Math.PI * 2); ink.ready(); ink.band(0, 26, i % 2 == 0 ? 0x1b1550 : 0x231c5e, 1); }
            arch(620, 520, 176, 20, 0x5a48bc, Y); for (int i = 0; i < 5; i++) ink.bar(620, 512 - i * 26, 340 - i * 22, 24, 4, 0, i % 2 == 0 ? O : S, 1);
            for (int i = 0; i < 9; i++) bar(W / 2, 534 + i * 24, W + 40, 22, i % 2 == 0 ? 0x17132a : 0x2c2548);
            for (int i = 0; i < 3; i++) ink.patch(560, 522, 640, 522, 640 + i * 60, 730, 300 - i * 70, 730, Y, 0.14f);
            for (int i = 0; i < 3; i++) ink.disc(572, 398, 88 - i * 26, 0xffe08a, 0.3f);
            somebody("young", 640, 556, 0.56f, -1, false, new float[]{-86, -20, 20, 100}, "wow");
            ink.bar(572, 398, 30, 40, 6, 0, DARK, 1); ink.bar(572, 398, 20, 30, 4, 0, 0xfff0b8, 1);
            somebody("gone", 270, 800, 1.9f, 0, false, new float[]{70, 20, -32, 104}, "calm");
        } else {
            // She waits at the stop, he looks out of a ship; the same moon over both.
            sky(); moon(480, 130);
            for (int i = 0; i < 9; i++) ink.bar(210, 490 + i * 30, 560 + i * 14, 28, 4, 0, i % 3 == 0 ? 0x10908c : i % 3 == 1 ? 0x138048 : 0x0d6a5a, 1);
            bar(66, 420, 13, 420, CREAM); ink.disc(66, 226, 48, R, 1); ink.disc(66, 226, 35, CREAM, 1); ink.middle(Ink.TITLE, 58, "7", 66, 246, R, 1);
            for (int i = 0; i < 4; i++) bar(250, 668 - i * 20, 150, 18, i % 2 == 0 ? 0xb06a34 : 0x7d4420);
            somebody("waits", 280, 720, 0.98f, 1, true, new float[]{60, 88, 46, 92}, "calm");
            for (int i = 0; i < 7; i++) ink.bar(800, 690 + i * 18 - 60, 480, 16, 6, 0, i % 2 == 0 ? B : 0x1d4fd0, 1);
            for (int i = 0; i < 13; i++) ink.bar(800 - i * 3, 632 - i * 23, 400 + i * 6, 21, 4, 0, i < 2 ? R : i == 2 ? Y : i % 2 == 0 ? CREAM : 0xd3c9ee, 1);
            for (int i = 0; i < 4; i++) ink.disc(770, 480, 142 - i * 15, new int[]{0x7d4420, Y, O, 0x231c5e}[i], 1);
            folk.portrait(ink, "sailor", 770, 486, 1.18f, 1, -1, "calm");
        }
        ink.gloss = 1;
    }
}
