package wort.game;

import wort.gfx.Painter;
import wort.gfx.Sheet;

/** A loose tile that can be pressed. */
final class Key {
    float x, y, size;
    Sheet sheet;
    int sign;
    int glaze = Painter.MINE;
    boolean held, shown = true, quiet;
    private float sink, there;
    private final int seed;

    Key(float x, float y, float size, Sheet sheet, int sign) {
        this.x = x;
        this.y = y;
        this.size = size;
        this.sheet = sheet;
        this.sign = sign;
        seed = 40 + sign * 7;
    }

    boolean over(float px, float py) {
        float dx = px - x, dy = py - y, r = size * .62f;
        return shown && dx * dx + dy * dy < r * r;
    }

    void update(float dt) {
        sink += ((held ? 1 : 0) - sink) * Math.min(1, dt * 22);
        there += ((shown ? 1 : 0) - there) * Math.min(1, dt * 9);
    }

    void draw(Painter p) {
        draw(p, sheet, sign, .60f);
    }

    void draw(Painter p, Sheet s, int cell, float share) {
        if (there < .02f) return;
        float q = size * (1 - .06f * sink) * (.7f + .3f * there), lift = size * .035f * (1 - sink);
        p.soft(x + size * .03f, y + size * .07f, q * .66f, q * .64f, 0x000000, .55f * there * (1 - .5f * sink));
        p.tile(x, y - lift, q, glaze, glaze, 1, 1, 0, seed, false, sink * .5f + (quiet ? .3f : 0), false);
        if (s != null) p.motif(s, cell, x, y - lift, q * share, 0, 1, there * (quiet ? .55f : 1), .55f);
    }
}
