package wort.game;

import wort.gfx.Painter;
import wort.rules.Garden;

/** The count: one bead for every tile. Yours fill from the left, theirs from the right; past the middle mark wins. */
final class Rail {
    private final float[] mine, theirs;
    private float a, b;

    Rail(int worth) {
        mine = new float[worth];
        theirs = new float[worth];
    }

    void update(float dt, Garden g) {
        int n = mine.length, left = g.score(0), right = g.score(1);
        for (int i = 0; i < n; i++) {
            mine[i] += ((i < left ? 1 : 0) - mine[i]) * Math.min(1, dt * 10);
            theirs[i] += ((i >= n - right ? 1 : 0) - theirs[i]) * Math.min(1, dt * 10);
        }
        a = left;
        b = right;
    }

    void draw(App app, Painter p, float y, float alpha) {
        int n = mine.length;
        float x0 = 118, x1 = 962, step = (x1 - x0) / n, r = Math.min(step * .98f, 44);
        p.soft((x0 + x1) / 2, y + 4, (x1 - x0) * .60f, 40, 0x000000, .34f * alpha);
        for (int i = 0; i < n; i++) {
            float x = x0 + step * (i + .5f);
            float m = mine[i], t = theirs[i], e = Math.max(0, 1 - m - t), s = 1 + .12f * (m + t);
            p.motif(app.signs, App.BEAD, x, y, r * s, r * s, 0, 1, alpha, .25f, mix(p, 0, m, t, e), mix(p, 1, m, t, e), mix(p, 2, m, t, e));
        }
        float mid = (x0 + x1) / 2;
        p.motif(app.signs, App.MARK, mid, y - r * .5f - 25, 62, 0, 1, alpha, 1);
        p.text(Integer.toString((int) a), x0 - 14, y + 17, 50, 1, App.INK, alpha, .5f);
        p.text(Integer.toString((int) b), x1 + 14, y + 17, 50, 0, App.INK, alpha, .5f);
    }

    private static float mix(Painter p, int c, float m, float t, float e) {
        float bare = p.glaze[Painter.BARE * 6 + 3 + c] * .62f;
        return Math.min(1, p.glaze[Painter.MINE * 6 + c] * m * 1.25f + p.glaze[Painter.THEIRS * 6 + c] * t * 1.25f + bare * e);
    }
}
