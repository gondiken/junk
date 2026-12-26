package gh.game;

import gh.gfx.*;

/** Drawing helpers that several screens share: pictures of the beasts, small painted signs, lettering, and the figures of light on the ice. */
public final class Kit {
    public static final int IVORY = 0xF4ECD6, GOLD = 0xFFC64A, DIM = 0x8C97AB, INK = 0x141822, RED = 0xE0203C, BLUE = 0x2A68C0;
    public final Ui ui;
    public final World world;
    /** The coach's place among the heads, after the twelve beasts. */
    public static final int COACH = 12;
    public int beasts, logo, parts, stones, coach;

    public Kit(Ui ui, World world) { this.ui = ui; this.world = world; }

    public void created() {
        beasts = world.tex("beasts.png", false);
        logo = world.tex("logo.png", false);
        coach = world.tex("coach.png", false);
        parts = world.partsTexture();
        stones = world.topsTexture();
    }

    /** Text with a soft dark ground so it reads over the hall. */
    public void text(String s, float x, float y, float size, float align, int c, float a, boolean bold) {
        ui.weightUp = 0.30f;
        ui.text(s, x, y, size, align, 0x05070C, 0.55f * a, bold);
        ui.weightUp = 0;
        ui.text(s, x, y, size, align, c, a, bold);
    }

    public void number(String s, float x, float y, float size, float align, int c, float a) {
        ui.italic = true;
        text(s, x, y, size, align, c, a, false);
        ui.italic = false;
    }

    /** A beast's window, w wide; its height is 1.32 w. lit 0..1. */
    public void beast(int i, float cx, float cy, float w, float lit, float a) {
        float h = w * 1.32f;
        ui.soft(cx - w / 2 - 3, cy - h * 0.22f, w + 6, h * 0.72f + 6, 12, 0x020306, 0.55f * a, 14);
        ui.picture(beasts, cx - w / 2, cy - h / 2, w, h, (i % 6) * 341 / 2048f, (i / 6) * 512 / 1024f, 330 / 2048f, 436 / 1024f, 0xFFFFFF, a, lit);
    }

    public void head(int i, float cx, float cy, float w, float lit, float a) {
        ui.picture(parts, cx - w / 2, cy - w * 0.58f, w, w * 1.16f, headX(i) / 1024f, headY(i) / 1024f, 200 / 1024f, 232 / 1024f, 0xFFFFFF, a, lit);
    }

    private static int headX(int i) { return i == COACH ? 806 : i % 4 * 200; }
    private static int headY(int i) { return i == COACH ? 330 : i / 4 * 236; }

    /** The coach's own window. */
    public void coach(float cx, float cy, float w, float a) {
        float h = w * 1.32f;
        ui.soft(cx - w / 2 - 3, cy - h * 0.22f, w + 6, h * 0.72f + 6, 12, 0x020306, 0.55f * a, 14);
        ui.picture(coach, cx - w / 2, cy - h / 2, w, h, 0, 0, 1, 1, 0xFFFFFF, a, 1);
    }

    /** A plain pale pane held in lead, to write on. */
    public void slab(float x, float y, float w, float h, float a) {
        ui.soft(x - 4, y - 2, w + 8, h + 10, 14, 0x020306, 0.55f * a, 10);
        ui.rect(x, y, w, h, 11, 0x2A303C, a);
        ui.rect(x + 1, y + 1, w - 2, h - 2, 10, 0x7C8596, 0.6f * a);
        ui.rect(x + 3, y + 3, w - 6, h - 6, 8, 0xFBF5E4, a);
    }

    /** The coach says something, in clear print: at most two lines. */
    public void card(String s, float y, float a) {
        ui.print = true;
        float size = 16.5f, max = 282;
        boolean two = ui.width(s, size, false) > max;
        float w = 366, h = two ? 58 : 44, x = 200 - w / 2, yy = y - (1 - a) * 10;
        slab(x, yy, w, h, a);
        head(COACH, x + 32, yy + h / 2 - 3, 50, 1, a);
        ui.wrap(s, x + 66, yy + h / 2 - (two ? size * 0.69f : 0), size, 0, max, INK, a, false);
        ui.print = false;
    }

    /** A broom, its head in its own colour. */
    public void broom(int i, float cx, float cy, float s, float a, float lit) {
        ui.picture(parts, cx - s * 0.5f, cy - s * 0.55f, s, s * 1.1f, 120 / 1024f, 772 / 1024f, 182 / 1024f, 238 / 1024f, Data.BROOM_COLOURS[i], a, lit);
    }

    public void prize(int match, float cx, float cy, float r, int glass, float a, float lit) {
        int[] p = Data.PRIZES[match];
        if (p[0] == Data.CUT) ui.gem(stones, cx, cy, r, dark(Data.cut(p[1], glass), lit), 0.4f, a);
        else if (p[0] == Data.GLASS) {
            ui.pane(20, cx, cy, r, r, Data.GLASS_COLOURS[p[1]][0], 0.25f + 0.75f * lit, a);
            ui.pane(20, cx, cy, r * 0.45f, r * 0.45f, Data.GLASS_COLOURS[p[1]][1], 0.25f + 0.75f * lit, a);
        }
        else broom(p[1], cx, cy, r * 2, a, lit);
    }

    public static World.Cut dark(World.Cut c, float lit) {
        if (lit > 0.99f) return c;
        return new World.Cut(c.pattern, mix(0x3A4356, c.main, lit), mix(0x5A6478, c.second, lit), c.handle);
    }

    public static int mix(int a, int b, float t) {
        int o = 0;
        for (int s = 0; s <= 16; s += 8) o |= Math.round((a >> s & 255) + ((b >> s & 255) - (a >> s & 255)) * t) << s;
        return o;
    }

    // ---- Signs painted on panes --------------------------------------------------------------------------------

    public static final int BACK = 0, AGAIN = 1, SOUND = 2, MUTE = 3, NEXT = 4, PAIR = 5, ROSE = 6, WINDOWS = 7, NOTE = 8;

    /** A sign in dark paint or light lead, r about half its size. */
    public void sign(int k, float x, float y, float r, int c, float a) {
        float w = r * 0.24f;
        switch (k) {
            case BACK: ui.line(x + r * .75f, y, x - r * .7f, y, w, c, a); ui.line(x - r * .7f, y, x - r * .1f, y - r * .6f, w, c, a); ui.line(x - r * .7f, y, x - r * .1f, y + r * .6f, w, c, a); break;
            case NEXT: ui.line(x - r * .75f, y, x + r * .7f, y, w, c, a); ui.line(x + r * .7f, y, x + r * .1f, y - r * .6f, w, c, a); ui.line(x + r * .7f, y, x + r * .1f, y + r * .6f, w, c, a); break;
            case AGAIN:
                float px = 0, py = 0;
                for (int i = 0; i <= 18; i++) {
                    double t = -0.4 + i * 5.1 / 18;
                    float qx = x + (float) Math.cos(t) * r * .68f, qy = y + (float) Math.sin(t) * r * .68f;
                    if (i > 0) ui.line(px, py, qx, qy, w, c, a);
                    px = qx; py = qy;
                }
                ui.tri(px - r * .30f, py - r * .24f, px + r * .46f, py - r * .30f, px + r * .10f, py + r * .40f, c, a);
                break;
            case NOTE:
                ui.circle(x - r * .42f, y + r * .52f, r * .27f, c, a); ui.circle(x + r * .48f, y + r * .36f, r * .27f, c, a);
                ui.line(x - r * .21f, y + r * .5f, x - r * .21f, y - r * .55f, w * .8f, c, a); ui.line(x + r * .69f, y + r * .34f, x + r * .69f, y - r * .72f, w * .8f, c, a);
                ui.line(x - r * .21f, y - r * .5f, x + r * .69f, y - r * .67f, w * 1.5f, c, a);
                break;
            case SOUND: case MUTE:
                ui.poly(c, a, x - r * .8f, y - r * .25f, x - r * .45f, y - r * .25f, x, y - r * .65f, x, y + r * .65f, x - r * .45f, y + r * .25f, x - r * .8f, y + r * .25f);
                if (k == SOUND) for (int j = 1; j <= 2; j++) for (int i = 0; i < 6; i++) {
                    double t = -0.8 + i * 1.6 / 6, u = t + 1.6 / 6;
                    float q = r * (.12f + .30f * j);
                    ui.line(x + r * .1f + (float) Math.cos(t) * q, y + (float) Math.sin(t) * q, x + r * .1f + (float) Math.cos(u) * q, y + (float) Math.sin(u) * q, w * .75f, c, a);
                } else { ui.line(x + r * .3f, y - r * .3f, x + r * .85f, y + r * .3f, w, c, a); ui.line(x + r * .3f, y + r * .3f, x + r * .85f, y - r * .3f, w, c, a); }
                break;
            default:
        }
    }

    /** A round pane with a sign on it. */
    public void button(int k, float x, float y, float r, int glass, float press) {
        ui.soft(x - r, y - r + 2, 2 * r, 2 * r, r, 0x020306, 0.5f, 7);
        ui.pane(20, x, y, r * (1 - press * .06f), r * (1 - press * .06f), glass, 1 - press * 0.3f, 1);
        sign(k, x, y, r * .52f, 0xFFFBEE, 0.96f);
    }

    /** A hand of plain glass that shows a move. (x, y) is the fingertip. */
    public void hand(float x, float y, float s, float press, float a) {
        float[] o = {0, 0, -5, 3, -6, 9, -6, 34, -14, 29, -20, 31, -20, 37, -8, 52, -2, 60, -1, 72, 25, 72, 26, 60, 31, 50, 32, 32, 28, 28, 24, 30, 23, 27, 18, 25, 15, 28, 13, 24, 8, 23, 6, 25, 6, 9, 5, 3};
        s *= 1 - press * 0.06f;
        float cx = 0, cy = 0;
        int n = o.length / 2;
        for (int pass = 0; pass < 2; pass++)
            for (int i = 0; i < n; i++) {
                int j = (i + 1) % n;
                if (pass == 0) ui.tri(x + 6 * s, y + 46 * s, x + o[i * 2] * s, y + o[i * 2 + 1] * s, x + o[j * 2] * s, y + o[j * 2 + 1] * s, 0xF6EBD0, 0.96f * a);
                else ui.line(x + o[i * 2] * s, y + o[i * 2 + 1] * s, x + o[j * 2] * s, y + o[j * 2 + 1] * s, 2.6f, 0x232833, a);
            }
        ui.line(x - .5f * s, y + 13 * s, x + 1 * s, y + 13 * s, 1.6f, 0x8A7A58, 0.7f * a);
        for (int i = 0; i < 3; i++) ui.line(x + (7 + i * 8) * s, y + 34 * s, x + (7 + i * 8) * s, y + 44 * s, 1.8f, 0x8A7A58, 0.8f * a);
        ui.pane(22, x + 12 * s, y + 78 * s, 15 * s, 7 * s, 0xC02438, 1, a);
        if (press > 0) ui.ring(x, y + 3, 15 + 4 * press, 2.4f, 0xFFFFFF, 0.75f * press * a);
    }

    // ---- Players as light on the ice -----------------------------------------------------------------------------

    private static final float K = 0.0092f, TALL = 1.28f;
    private float fx, fz, fm, fa;

    private void piece(float u, float v, float ax, float ay, float w, float h, float rot, int px, int py, int pw, int ph, int c, float a) {
        // (u, v) is where the picture's (ax, ay) goes, in the figure's units, up being away from us.
        float cs = (float) Math.cos(rot), sn = (float) Math.sin(rot);
        float ox = u - (ax * cs - ay * sn), oy = v - (ax * sn + ay * cs);
        world.cast(fx + fm * ox * K, fz - oy * K * TALL, fm * w * cs * K, -w * sn * K * TALL, fm * -h * sn * K, -h * cs * K * TALL,
            px / 1024f, py / 1024f, (px + pw) / 1024f, (py + ph) / 1024f, c, a);
    }

    /** m 1 faces right, -1 left. broom below 0 stretches an empty arm out instead. */
    public void figure(float x, float z, int m, int beast, int robe, int broom, float arm, float sway, float a) {
        fx = x; fz = z; fm = m; fa = a;
        int r = robe;
        piece(-14 + sway * 6, 2, 10, 24, 50, 26, 0, 806, 270, 100, 52, 0xFFFFFF, a);
        piece(12 - sway * 6, 5, 10, 24, 50, 26, 0, 806, 270, 100, 52, 0xFFFFFF, a);
        piece(0, 0, 50, 126, 100, 130, 0.10f + sway * 0.05f, 806, 0, 200, 260, r, a);
        float nx = 8 + sway * 6, ny = -118;
        piece(nx, ny, 54, 124, 112, 130, sway * 0.06f, headX(beast), headY(beast), 200, 232, 0xFFFFFF, a);
        if (broom >= 0) piece(nx - 2, ny + 14, 12, 12, 150, 150, arm, 0, 712, 300, 300, mix(r, Data.BROOM_COLOURS[broom], 0.35f), a);
        else piece(nx - 2, ny + 14, 10, 14, 120, 60, 0.5f + arm, 310, 712, 240, 120, r, a);
    }

    /** Where a figure must stand for its broom to touch (x, z). */
    public static float standX(float x, int m) { return x - m * 128 * K; }
    public static float standZ(float z) { return z + (-104 + 128) * K * TALL; }
}
