package wort.game;

import wort.gfx.Painter;
import wort.rules.Advice;
import wort.rules.Garden;
import wort.rules.Seed;

/** The marks on a garden: where a plant can go, what it would win, and with the coach also what could be lost and what can wait. */
final class Marks {
    private final App app;
    private final BoardView view;
    private long marked = -1;
    private final long[] wins = new long[64];
    /** Free tiles nobody else can get to. */
    private long reserve;
    /** Plants the rival could take after the move that is being tried. */
    private long danger;
    private final float[] ring = new float[64];
    /** Whether the coach's marks are shown. */
    boolean coach;

    Marks(App app, BoardView view) {
        this.app = app;
        this.view = view;
    }

    /** Works out, once for each position, which plants every tile would win. */
    void set(Garden g, int armed, boolean mine) {
        long key = g.own[0] * 31 + g.own[1] * 17 + g.turn * 7 + armed + (mine ? 0 : 99) + (coach ? 1000 : 0);
        if (key == marked) return;
        marked = key;
        view.nervous = 0;
        reserve = 0;
        for (int i = 0; i < 64; i++) wins[i] = 0;
        if (!mine) return;
        if (coach) reserve = Advice.reserve(g, g.turn);
        for (long t = g.targets(g.turn, armed); t != 0; t &= t - 1) {
            int i = Long.numberOfTrailingZeros(t);
            Garden n = new Garden(g);
            n.play(Garden.move(armed, i));
            wins[i] = armed == Seed.SHEARS ? 1L << i : n.taken;
            view.nervous |= wins[i];
        }
    }

    /** A move is being tried, or not any more (null). */
    void tried(Garden trial, int side) {
        danger = coach && trial != null ? Advice.exposed(trial, side) : 0;
    }

    void update(float dt) {
        for (int i = 0; i < view.plot.n; i++) ring[i] += (((danger >> i & 1) != 0 ? 1 : 0) - ring[i]) * Math.min(1, dt * 12);
    }

    /** A finger on a rival plant that can be won means the move that wins it; if several do, the one that wins most. */
    private int prey(float x, float y) {
        int best = -1, most = 0;
        for (long t = view.nervous; t != 0; t &= t - 1) {
            int i = Long.numberOfTrailingZeros(t);
            float dx = view.tileX(i) - x, dy = view.tileY(i) - y;
            if (dx * dx + dy * dy > view.size * view.size * .2f) continue;
            for (int k = 0; k < view.plot.n; k++) if ((wins[k] >> i & 1) != 0 && Long.bitCount(wins[k]) > most) {
                most = Long.bitCount(wins[k]);
                best = k;
            }
        }
        return best;
    }

    /** The tile a finger means, or -1; now is the tile it meant before. */
    int pick(Garden g, int armed, float x, float y, int now, float reach) {
        int best = armed == 0 ? prey(x, y) : -1;
        float near = view.size * reach;
        near *= near;
        if (best < 0) for (long t = g.targets(g.turn, armed); t != 0; t &= t - 1) {
            int i = Long.numberOfTrailingZeros(t);
            float dx = view.tileX(i) - x, dy = view.tileY(i) - y, d = dx * dx + dy * dy;
            // A little loyalty to the present tile keeps a trembling finger from flickering between two.
            if (now == i) d *= .72f;
            if (d < near) {
                near = d;
                best = i;
            }
        }
        return best;
    }

    /** Under the plants: the tiles that can be planted. */
    void drawTargets(Painter p, Garden g, int armed, float dots, float age, boolean blue) {
        if (armed == Seed.GRAFT || armed == Seed.SHEARS) return;
        for (long t = g.targets(g.turn, armed); t != 0; t &= t - 1) {
            int i = Long.numberOfTrailingZeros(t);
            // A tile that wins plants calls louder than one that only grows the garden.
            boolean good = wins[i] != 0;
            if (!good && armed == 0 && (reserve >> i & 1) != 0) continue;
            float beat = (float) Math.sin(age * (good ? 4.2f : 2.6f) - (view.plot.y[i] + view.plot.x[i]) * .9f);
            float s = view.size * (good ? 1.30f + .16f * beat : .62f + .06f * beat);
            if (good) p.soft(view.tileX(i), view.tileY(i), view.size * .5f, view.size * .5f, 0xffc84a, (.55f + .2f * beat) * dots);
            if (blue) p.motif(app.signs, App.DOT, view.tileX(i), view.tileY(i), s, s, 0, 1, .9f * dots, .4f, .45f, .75f, 1.9f);
            else p.motif(app.signs, App.DOT, view.tileX(i), view.tileY(i), s, 0, 1, .9f * dots, .4f);
        }
        // Buds: tiles that are as good as planted already.
        if (armed == 0) for (long t = reserve; t != 0; t &= t - 1) {
            int i = Long.numberOfTrailingZeros(t);
            if (wins[i] != 0) continue;
            float s = view.size * .60f;
            float[] c = p.glaze;
            int k = (Painter.MINE + g.turn) * 6;
            p.motif(app.coach, App.BUD, view.tileX(i), view.tileY(i) + s * .06f, s, s, 0, 1, .95f * dots, .4f, .25f + c[k], .25f + c[k + 1], .25f + c[k + 2]);
        }
    }

    /** Over the plants: what a graft or the shears could go for, and what could be lost. */
    void drawOver(Painter p, Garden g, int armed, float dots, float age, int rival) {
        if (dots > .02f && (armed == Seed.GRAFT || armed == Seed.SHEARS)) for (long t = g.targets(g.turn, armed); t != 0; t &= t - 1) {
            int i = Long.numberOfTrailingZeros(t);
            float s = view.size * (.52f + .04f * (float) Math.sin(age * 4 + i));
            p.soft(view.tileX(i), view.tileY(i), s * .7f, s * .7f, 0x000000, .5f * dots);
            p.motif(app.seeds, armed - 1, view.tileX(i), view.tileY(i), s, 0, 1, dots, .8f);
        }
        int k = rival * 6;
        for (int i = 0; i < view.plot.n; i++) if (ring[i] > .02f) {
            float s = view.size * (.98f + .03f * (float) Math.sin(age * 6)) * (1.25f - .25f * ring[i]);
            p.motif(app.coach, App.RING, view.tileX(i), view.tileY(i), s, s, 0, 1, ring[i], .5f, .30f + p.glaze[k] * 1.3f, .30f + p.glaze[k + 1] * 1.3f, .30f + p.glaze[k + 2] * 1.3f);
        }
    }
}
