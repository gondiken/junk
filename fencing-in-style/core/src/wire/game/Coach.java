package wire.game;

import wire.gfx.*;
import wire.sim.*;

/** The movements, shown by two or three words and a hand of wire in the very first fight, which waits or slows until each is tried. What to do with them is the matter of Drill. */
final class Coach {
    private final App a; private final int lesson; private int step; private float t, shown, still; private boolean gone; private float fromX; private int parries;
    private static final int BASICS = 0; static final int DRAG = 0, FLICK = 1, TAP = 2, FEINT = 3, DOWN = 4, AWAY = 6;
    private Coach(App a, int lesson) { this.a = a; this.lesson = lesson; }
    /** The lesson for a rival, if it is still to be learnt. */
    static Coach on(App a, int rival) {
        int l = rival == 0 ? BASICS : -1; if (l < 0 || (a.save.taught >> l & 1) != 0 || rival < a.save.won) return null; return new Coach(a, l);
    }
    boolean speaks() { return !gone; }
    private void next() { step++; t = 0; shown = 0; a.sound.good(); }
    void done() { a.save.taught |= 1 << lesson; }
    private void finish() { gone = true; done(); }
    /** The rival waits while the first two things are tried. */
    boolean calm() { return !gone && lesson == BASICS && step < 2; }
    /** How fast time runs. */
    float pace() {
        if (gone || a.d == null || a.d.phase != Duel.FIGHT) return 1; Fencer me = a.d.f[0], it = a.d.f[1];
        // Whoever does what the words say has done it right: the blade stays up until the rival's comes.
        if (me.act == Fencer.PARRY && me.t > me.kit.cover - 0.10f && it.act != Fencer.OPEN && (it.act == Fencer.WIND || it.act == Fencer.THRUST && !it.stopped) && (lesson == BASICS && step == 2)) me.t = me.kit.cover - 0.10f;
        if (lesson == BASICS && step == 2 && a.d.quiet > 1.2f && a.brain != null) a.brain.go();
        boolean near = a.d.gap() < it.kit.reach() + 0.15f;
        if (lesson == BASICS) { if (step == 2 && it.act == Fencer.WIND && near && it.t > it.wind * 0.55f && !me.covers()) return 0.03f; if (step == 2 && it.act == Fencer.THRUST && near && !it.stopped && !me.covers()) return 0.25f; if (step == 3 && me.chance > 0 && me.chance < 0.45f) return 0.03f; }
        return 1;
    }
    void event(int kind, int who) {
        if (gone) return;
        if (lesson == BASICS) {
            if (step == 1 && kind == Duel.E_LEAP && who == 0) { next(); }
            else if (step == 2 && kind == Duel.E_PARRY && who == 0) next();
            else if (step == 3) { if (kind == Duel.E_LEAP && who == 0) { if (++parries >= 1) finish(); } else if (kind == Duel.E_RESET || kind == Duel.E_WIND && who == 1) { step = 2; t = 0; } }
        }
    }
    void draw(Stage s, float dt) {
        if (gone || a.d.phase == Duel.OVER) return; Duel d = a.d; Fencer me = d.f[0], it = d.f[1]; t += dt; if (t < 0.05f) fromX = me.x; if (lesson == BASICS && step == 0 && d.phase == Duel.FIGHT && Math.abs(me.x - fromX) > 0.40f && t > 0.3f) next();
        String words; int hand;
        { boolean far = d.gap() > me.kit.reach() - 0.05f; if (step == 0) { words = "Drag to step"; hand = 0; } else if (step == 1) { words = far ? "Step closer" : "Flick to lunge"; hand = far ? 0 : 1; } else if (step == 2) { boolean now = it.act == Fencer.WIND && it.t > it.wind * 0.4f; words = "Tap to parry"; hand = 2; if (!now && t > 2.5f) { words = null; hand = -1; } } else { words = "Gold: strike!"; hand = 1; } }
        if (d.phase == Duel.POINT) return; if (words == null) { shown = Math.max(0, shown - dt * 3); return; } if (!words.equals(last)) { last = words; shown = 0; } shown = Math.min(1, shown + dt * 1.8f);
        words(a, s, words, shown, App.INK); if (hand >= 0) hand(s.over, s, hand, t);
    }
    /** Words of wire below the balance. */
    static void words(App a, Stage s, String words, float shown, int color) { words(a, s, words, shown, color, 0); }
    static void words(App a, Stage s, String words, float shown, int color, float aside) {
        Wire v = s.hang; v.warp = null; v.color(color, 0.6f); float k = 0.28f, y = Math.max(1.86f, s.cy + s.tall() / 2 - 0.84f), tw = s.letters.width(words, k); s.letters.write(v, words, s.cx + aside - tw / 2, y, 0.12f, k, 0.0140f, shown);
    }
    private String last = "";
    /** A hand of wire that shows the movement, over the shelf at the lower right. */
    static void hand(Wire v, Stage s, int kind, float t) {
        float c = (t % 1.6f) / 1.6f, x = s.cx - s.wide * 0.02f, y = 0.42f, z = 1.05f, dx = 0, dy = 0, press = 1; float go = ease((c - 0.25f) / (kind == 0 || kind == AWAY ? 0.45f : 0.16f)), back = 0;
        switch (kind) { case 0: dx = -0.35f + 0.85f * go; break; case 1: dx = -0.45f + 1.0f * go; press = c > 0.45f ? 0 : 1; break; case 2: press = c > 0.25f && c < 0.45f ? 1 : 0; break; case 3: back = ease((c - 0.46f) / 0.16f); dx = -0.4f + 0.8f * go - 0.55f * back; press = c > 0.72f ? 0 : 1; break; case AWAY: dx = 0.40f - 0.85f * go; break; case 4: dy = 0.25f - 0.5f * go; press = c > 0.5f ? 0 : 1; break; default: dx = -0.35f + 0.75f * go; dy = 0.2f - 0.5f * go; press = c > 0.5f ? 0 : 1; }
        x += dx; y += dy + 0.05f * (1 - press); v.warp = null; v.sides = 7; v.sub = 3; v.color(0xf4ead2, 0.5f); float k = 1.0f, th = 0.016f; float[][] h = {{0, 0}, {-0.030f, -0.04f}, {-0.032f, -0.22f}, {-0.075f, -0.19f}, {-0.105f, -0.21f}, {-0.085f, -0.27f}, {-0.02f, -0.36f}, {0.0f, -0.45f}, {0.14f, -0.45f}, {0.165f, -0.33f}, {0.170f, -0.22f}, {0.145f, -0.185f}, {0.125f, -0.215f}, {0.115f, -0.165f}, {0.088f, -0.16f}, {0.078f, -0.20f}, {0.066f, -0.145f}, {0.036f, -0.145f}, {0.030f, -0.19f}, {0.030f, -0.04f}};
        v.begin(th); for (float[] q : h) v.p(x + q[0] * k, y + q[1] * k, z); v.end(true); if (press > 0.5f) { v.color(App.RED, 0.6f); float r = kind == 2 ? 0.06f + 0.10f * ease((c - 0.25f) / 0.2f) : 0.065f; v.ring(x, y - 0.01f, z + 0.02f, r, 0.010f, 0, 0); }
        if (kind != 2 && go > 0.02f && press > 0.5f) { v.color(App.RED, 0.6f); v.begin(0.008f); float bx = s.cx - s.wide * 0.02f, sx = kind == 0 ? -0.35f : kind == AWAY ? 0.40f : kind == 1 ? -0.45f : kind == 3 ? -0.4f : kind == 4 ? 0 : -0.35f, sy = kind == 4 ? 0.25f : kind == 5 ? 0.2f : 0; v.p(bx + sx, 0.42f + sy, z); v.p(x - 0.04f * (kind == 4 ? 0 : kind == AWAY ? -1 : 1), y + (kind == 4 ? 0.06f : 0), z); v.end(false); }
    }
    private static float ease(float a) { a = Math.max(0, Math.min(1, a)); return a * a * (3 - 2 * a); }
}
