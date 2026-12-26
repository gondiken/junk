package hoop.game;

import hoop.M;
import hoop.gfx.*;
import hoop.sim.Why;
import java.util.ArrayList;
import java.util.HashMap;

/** Cut-paper pieces for the pages: signs, words, pads, small pictures; and where fingers can press. A hundred steps make the height of a phone. */
public final class Kit {
    public static final int CREAM = 0xFBF1DC, INK = 0x2A1A3C, GOLD = 0xF7B51F, RED = 0xE4502F, BLUE = 0x2B59B8, GREEN = 0x1F8A6B, PALE = 0xE9D9BC, GREY = 0xB9A98F;
    public final Paper p;
    public float u, wide;
    /** Space taken by a camera hole on either side. */
    public float left, right;
    /** Space above and below the hundred steps. */
    public float top;
    /** Whatever is drawn now stands this much lower. */
    public float shift;
    static final float LEAST = 196;
    public float clock;

    public static final class Area { int id, arg; float x0, y0, x1, y1; }

    private final ArrayList<Area> areas = new ArrayList<Area>();
    public Area down;
    private float pressed;
    private final HashMap<Long, Cut> cuts = new HashMap<Long, Cut>();

    public Kit(Paper p) { this.p = p; }

    /** On squarer screens the pages are laid out as wide as on a phone, and stand in the middle of the height. */
    public void size(int w, int h) { u = Math.min(h / 100f, w / LEAST); wide = w / u; top = (h / u - 100) / 2; }
    public void begin() { areas.clear(); shift = 0; }

    public void area(int id, int arg, float x0, float y0, float x1, float y1) {
        Area a = new Area();
        a.id = id; a.arg = arg; a.x0 = x0; a.y0 = y0 + shift; a.x1 = x1; a.y1 = y1 + shift;
        areas.add(a);
    }

    /** What lies under a finger, topmost first; a miss by a little still counts. */
    public Area at(float px, float py) {
        float x = px / u, y = py / u - top;
        for (int i = areas.size() - 1; i >= 0; i--) { Area a = areas.get(i); if (x >= a.x0 && x <= a.x1 && y >= a.y0 && y <= a.y1) return a; }
        for (int i = areas.size() - 1; i >= 0; i--) { Area a = areas.get(i); if (x >= a.x0 - 3 && x <= a.x1 + 3 && y >= a.y0 - 3 && y <= a.y1 + 3) return a; }
        return null;
    }

    public boolean held(int id, int arg) { return down != null && down.id == id && down.arg == arg; }

    private Cut box(float w, float h, int seed) {
        long k = (long) (w * 20) << 34 | (long) (h * 20) << 10 | seed & 1023;
        Cut c = cuts.get(k);
        if (c == null) { if (cuts.size() > 400) cuts.clear(); cuts.put(k, c = Cut.sheet(w, h, Math.min(1.6f, Math.min(w, h) * .07f), seed)); }
        return c;
    }

    /** A piece of paper with its middle at (x, y). */
    public void sheet(float x, float y, float w, float h, int color, float turn, float lift, int seed) {
        Cut c = box(w, h, seed);
        p.flat(c, x * u, (y + top + shift) * u, u, turn, seed);
        if (lift > 0) p.shade(c, lift * .5f * u, lift * u, lift * u, 0x1a1330, .34f);
        p.lay(c, color, 1);
    }

    public void cut(Cut c, float x, float y, float sx, float sy, float turn, int color, float lift, int seed) {
        p.flat(c, x * u, (y + top + shift) * u, sx * u, sy * u, turn, seed);
        if (lift > 0) p.shade(c, lift * .5f * u, lift * u, lift * u, 0x1a1330, .34f);
        p.lay(c, color, 1);
    }

    /** A sheet to press. Returns how far it is pushed down, for what lies on it. */
    public float button(int id, int arg, float x, float y, float w, float h, int color, int seed) {
        boolean on = held(id, arg);
        area(id, arg, x - w / 2, y - h / 2, x + w / 2, y + h / 2);
        float d = on ? .7f : 0, turn = (M.hash(seed, 3) - .5f) * .03f;
        sheet(x, y + d, w, h, on ? M.mix(color, 0xFFFFFF, .25f) : color, turn, on ? .4f : 1.3f, seed);
        return d;
    }

    public float big(String s, float x, float y, float size, float align, int color, float lift) { return Letters.write(p, Letters.BIG, s, x * u, (y + top + shift) * u, size * u, align, color, lift * u) / u; }
    public float text(String s, float x, float y, float size, float align, int color) { return Letters.write(p, Letters.SMALL, s, x * u, (y + top + shift) * u, size * u, align, color, 0) / u; }
    public float lines(String s, float x, float y, float size, float align, float most, int color) { return Letters.lines(p, Letters.SMALL, s, x * u, (y + top + shift) * u, size * u, align, most * u, color) / u; }
    public static float wide(int face, String s, float size) { return Letters.width(face, s) * size; }
    /** Words made smaller until they fit. */
    public float fit(int face, String s, float x, float y, float size, float align, float most, int color, float lift) {
        float w = Letters.width(face, s) * size;
        if (w > most) size *= most / w;
        return Letters.write(p, face, s, x * u, (y + top + shift) * u, size * u, align, color, lift * u) / u;
    }

    // ---- Small pictures -----------------------------------------------------------------------------------------

    static final Cut DISC = Cut.round(20, 1, 1, .05f, 3), TRI = Cut.of(-.6f, -.85f, .95f, 0, -.6f, .85f), LEFT = Cut.of(.6f, .85f, -.95f, 0, .6f, -.85f),
        STAR = star(), HAND = hand(), HOOP = Cut.of(-1, .12f, 1, .12f, 1, -.12f, .72f, -.12f, .42f, -1, -.42f, -1, -.72f, -.12f, -1, -.12f),
        TICK = Cut.of(-.8f, .05f, -.5f, .35f, -.15f, -.05f, .65f, .8f, .95f, .5f, -.1f, -.75f), BAR = Cut.of(-.18f, -.8f, .18f, -.8f, .18f, .8f, -.18f, .8f),
        CROSS = Cut.of(-.7f, -1, 0, -.3f, .7f, -1, 1, -.7f, .3f, 0, 1, .7f, .7f, 1, 0, .3f, -.7f, 1, -1, .7f, -.3f, 0, -1, -.7f),
        SHIRT = Cut.of(-.5f, -1, .5f, -1, .5f, .25f, .78f, .1f, 1, .55f, .45f, 1, .22f, .82f, -.22f, .82f, -.45f, 1, -1, .55f, -.78f, .1f, -.5f, .25f), VEST = Cut.curve(2, -.55f, -1, .55f, -1, .55f, .1f, .38f, .45f, .42f, 1, .22f, 1, 0, .55f, -.22f, 1, -.42f, 1, -.38f, .45f, -.55f, .1f),
        SHORTS = Cut.of(-.6f, .8f, .6f, .8f, .85f, -.8f, .12f, -.8f, 0, .1f, -.12f, -.8f, -.85f, -.8f), SHOE = Cut.curve(2, -.85f, -.45f, .95f, -.45f, 1.0f, -.12f, .45f, .10f, .12f, .62f, -.30f, .55f, -.75f, .72f, -.9f, .1f),
        SOLE = Cut.of(-.92f, -.68f, 1.02f, -.68f, 1.04f, -.40f, -.92f, -.40f), HAND_ARROW = Cut.of(-1, .22f, .25f, .22f, .25f, .7f, 1, 0, .25f, -.7f, .25f, -.22f, -1, -.22f), JUMP = Cut.of(-.42f, -.9f, .42f, -.9f, .42f, .05f, .95f, .05f, 0, 1, -.95f, .05f, -.42f, .05f),
        LOOP = loop(), NOTE = Cut.of(-.1f, -.6f, .08f, -.6f, .08f, .55f, .75f, .3f, .75f, .62f, .08f, .95f, -.1f, .95f), HORN = Cut.of(-.9f, -.3f, -.45f, -.3f, .1f, -.8f, .1f, .8f, -.45f, .3f, -.9f, .3f), RULE = Cut.of(-1, -1, 1, -1, 1, 1, -1, 1);

    private static Cut star() { float[] q = new float[20]; for (int i = 0; i < 10; i++) { float a = M.PI / 2 + i * M.PI / 5, r = i % 2 == 0 ? 1 : .46f; q[i * 2] = M.cos(a) * r; q[i * 2 + 1] = M.sin(a) * r; } return Cut.of(q); }
    private static Cut hand() { return Cut.curve(2, -.42f, -1, .42f, -1, .55f, -.35f, .95f, .15f, .80f, .36f, .50f, .10f, .52f, .78f, .36f, .84f, .24f, .16f, .20f, .98f, .02f, 1.0f, -.04f, .18f, -.14f, .92f, -.32f, .88f, -.28f, .12f, -.48f, .66f, -.64f, .58f, -.56f, -.35f); }
    private static Cut loop() { float[] q = new float[(14 * 2 + 3) * 2]; int k = 0; for (int i = 0; i <= 13; i++) { float a = 1.1f + i / 13f * 4.7f; q[k++] = M.cos(a) * .95f; q[k++] = M.sin(a) * .95f; } q[k++] = .98f; q[k++] = -.72f; q[k++] = .95f; q[k++] = .22f; q[k++] = .12f; q[k++] = -.02f; for (int i = 13; i >= 0; i--) { float a = 1.1f + i / 13f * 4.7f; q[k++] = M.cos(a) * .55f; q[k++] = M.sin(a) * .55f; } return Cut.of(java.util.Arrays.copyOf(q, k)); }

    public void stars(int got, float x, float y, float r, float gap) {
        for (int i = 0; i < 3; i++) { boolean on = (got >> i & 1) != 0; cut(STAR, x + (i - 1) * gap, y - (i == 1 ? r * .25f : 0), r, r, (i - 1) * -.12f, on ? GOLD : M.mix(INK, 0xB9A98F, .75f), on ? .3f : 0, i); }
    }

    /** One piece of clothing or a ball, r steps in half. */
    public void item(Scene s, Gear.Item i, float x, float y, float r, float grey) {
        int a = M.mix(i.a, 0xC9BBA2, grey), b = M.mix(i.b, 0xB3A68E, grey);
        switch (i.kind) {
            case Gear.SHIRT:
                cut(VEST, x, y, r, r, 0, a, r * .12f, i.id);
                if (i.c == 1) cut(RULE, x, y - r * .0f, r * .52f, r * .16f, 0, b, 0, i.id);
                if (i.c == 2) cut(RULE, x, y + r * .1f, r * .58f, r * .15f, .5f, b, 0, i.id);
                if (i.c == 3) for (int k = 0; k < 3; k++) cut(LEAF, x + (k - 1) * r * .30f, y + r * .7f, r * .7f, r * .8f, (1 - k) * .25f, b, 0, i.id + k);
                if (i.c == 4) cut(RULE, x + r * .27f, y + r * .42f, r * .26f, r * .55f, 0, b, 0, i.id);
                if (i.c == 5) for (int k = -1; k <= 1; k++) cut(RULE, x + k * r * .34f, y + r * .35f, r * .07f, r * .62f, 0, b, 0, i.id + k);
                if (i.c == 6) cut(SUNNY, x, y + r * .75f, r * .85f, r * .85f, 0, b, 0, i.id);
                if (i.c == 7) for (int k = 0; k < 2; k++) cut(RULE, x, y + r * (.2f + k * .45f), r * .53f, r * .10f, k == 0 ? .08f : -.08f, b, 0, i.id + k);
                if (i.c == 0) cut(RULE, x, y + r * .9f, r * .54f, r * .09f, 0, b, 0, i.id);
                return;
            case Gear.SHORTS:
                cut(SHORTS, x, y, r, r, 0, a, r * .12f, i.id);
                cut(RULE, x, y - r * .70f, r * .6f, r * .12f, 0, b, 0, i.id);
                for (int k = -1; k <= 1; k += 2) cut(RULE, x + k * r * .66f, y + r * .05f, r * .07f, r * .72f, k * .15f, b, 0, i.id);
                return;
            case Gear.SHOES:
                cut(SHOE, x, y, r, r, 0, a, r * .12f, i.id);
                cut(SOLE, x, y, r, r, 0, b, 0, i.id);
                for (int k = 0; k < 3; k++) cut(RULE, x + r * (.08f + k * .15f), y - r * (.28f - k * .11f), r * .13f, r * .035f, .9f, b, 0, i.id);
                return;
            case Gear.BALL: {
                int c = s.ballColor, d = s.ballInk;
                s.ballColor = a; s.ballInk = b;
                float t = clock * .8f, cs = M.cos(t), sn = M.sin(t);
                s.ball(x * u, (y + top + shift) * u, r * .85f * u, new float[]{cs, 0, sn, 0, 1, 0, -sn, 0, cs}, 1);
                s.ballColor = c; s.ballInk = d;
                return;
            }
            default:
                if (i.a == 0) { cut(BAND, x, y, r, r, -.06f, b, r * .12f, i.id); }
                else if (i.a == 1) { for (int k = -1; k <= 1; k += 2) { cut(SOCK, x + k * r * .42f, y, r * .55f, r, 0, M.mix(CREAM, 0xC9BBA2, grey), r * .1f, i.id + k); cut(RULE, x + k * r * .42f - r * .02f, y - r * .72f, r * .19f, r * .07f, 0, M.mix(RED, 0xB3A68E, grey), 0, i.id); } }
                else { cut(SLEEVE, x, y, r, r, .3f, M.mix(INK, 0xB3A68E, grey), r * .12f, i.id); }
        }
    }
    private static final Cut BAND = Cut.curve(3, -1, .05f, -.5f, .32f, 0, .4f, .5f, .32f, 1, .05f, 1, -.25f, .5f, -.02f, 0, .05f, -.5f, -.02f, -1, -.25f), LEAF = Shapes.leaf(.25f), SUNNY = Shapes.sun(13, .13f), SOCK = Cut.curve(2, -.38f, .95f, .32f, .95f, .30f, -.2f, .95f, -.62f, .85f, -.95f, -.2f, -.9f, -.40f, -.4f), SLEEVE = Cut.of(-.30f, 1, .30f, 1, .20f, -1, -.20f, -1);

    /** The picture for why a basket fell. */
    public static int reasonLesson(int why, boolean theirs) {
        if (theirs) switch (why) { case Why.REACHED: return Coach.STEAL; case Why.STOOD: return Coach.WAIT; case Why.SPACE: return Coach.GUARD; case Why.PAST: return Coach.GUARD; case Why.FAKE: return Coach.WAIT; case Why.CROSS: return Coach.WAIT; case Why.BOARD: return Coach.OUT; case Why.STEAL: return Coach.CROSS; default: return -1; }
        switch (why) { case Why.REACHED: return Coach.CROSS; case Why.STOOD: return Coach.SPACE; case Why.EARLY: case Why.LATE: return Coach.SPACE; case Why.CROWDED: return Coach.PAST; case Why.BLOCKED: return Coach.FAKE; case Why.FAR: return Coach.BIG; default: return -1; }
    }
}
