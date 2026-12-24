package wort.game;

import wort.gfx.Painter;
import wort.gfx.Sheet;
import wort.rules.Garden;
import wort.rules.Plot;
import wort.rules.Seed;

/** Shows what a seed does by using it on a few tiles, over and over. */
final class Demo {
    /** One little garden for each seed, and the tile it is used on. */
    private static final String[][] PLOTS = {
        null,
        {"-a..-", "--...", "-....-"},
        {"-a...", ".....", "-b..."},
        {"-.bb-", "a.bb-", "-abb-"},
        {"-a.bb", "..bb-"},
        {"-abb-", "aab.-", "-abb-"},
        {"-abb-", "aabbb", "-abb-"},
        {"-aa.-", "a.o..", "-ab.-"},
    };
    private static final int[] TARGET = {0, 2, 7, 3, 5, 5, 5, 5};
    /** What follows, for seeds that show their worth only then: the rival passes by the evergreen, and a cut makes room. */
    private static final int[] THEN = {-1, -1, -1, -1, 1, -1, 5, -1};
    private final App app;
    private final Sheet[] flowers;
    final int seed, side;
    /** How often the scene has been shown to its end. */
    int rounds;
    private final Garden start;
    private Garden now;
    private BoardView view;
    private float clock;
    private boolean done, followed;

    /** The side that uses the seed: 0 is you, 1 the rival, who grows the given flower. */
    Demo(App app, int seed, int side, String rival) {
        this.app = app;
        this.seed = seed;
        this.side = side;
        flowers = new Sheet[]{app.mine(), app.flower(rival)};
        String[] rows = PLOTS[seed].clone();
        if (side == 1) for (int i = 0; i < rows.length; i++) rows[i] = rows[i].replace('a', '#').replace('b', 'a').replace('#', 'b');
        start = new Garden(new Plot(rows));
        start.turn = side;
        start.seeds[side] = 1 << seed;
        restart();
    }

    private int target() {
        long t = start.targets(side, seed);
        int want = TARGET[seed];
        if ((t >> want & 1) != 0) return want;
        // Otherwise the most telling place: where most plants change hands.
        int best = -1, most = -1;
        for (; t != 0; t &= t - 1) {
            int i = Long.numberOfTrailingZeros(t);
            Garden g = new Garden(start);
            g.play(Garden.move(seed, i));
            int c = Long.bitCount(g.taken) * 3 + Long.bitCount(g.planted);
            if (c > most) {
                most = c;
                best = i;
            }
        }
        return best;
    }

    private void restart() {
        now = new Garden(start);
        view = new BoardView(now);
        clock = 0;
        done = followed = false;
    }

    void update(float dt) {
        clock += dt;
        view.update(dt);
        if (!done && clock > 1.1f) {
            done = true;
            now.play(Garden.move(seed, target()));
            view.advance(now);
        }
        if (!followed && clock > 2.7f && THEN[seed] >= 0) {
            followed = true;
            now.play(Garden.move(Seed.PLAIN, THEN[seed]));
            view.advance(now);
        }
        if (clock > (THEN[seed] < 0 ? 4.2f : 5.6f)) {
            rounds++;
            restart();
        }
    }

    void draw(Painter p, float x, float y, float size) {
        view.fit(x, y, 1000, 1000, size);
        view.draw(p);
        view.drawPlants(p, flowers, app.seeds);
        if (done && clock > 1.7f) return;
        // The seed comes down onto its tile.
        float t = Math.max(0, Math.min(1, clock / 1.1f)), e = t * t * (3 - 2 * t);
        int i = target();
        float tx = view.tileX(i), ty = view.tileY(i), a = done ? Math.max(0, 1 - (clock - 1.1f) * 4) : 1;
        float sx = tx + (1 - e) * 60, sy = ty + size * 1.5f * (1 - e) - 10, q = size * (.9f - .2f * e);
        p.soft(sx + 10, sy + 40 * (1 - e) + 14, q * .5f, q * .45f, 0x000000, .4f * a);
        p.motif(app.seeds, seed - 1, sx, sy, q, 0, 1, a, .6f);
    }
}
