package wort.game;

import wort.audio.Sound;
import wort.gfx.Painter;
import wort.gfx.Sheet;
import wort.rules.Garden;
import wort.rules.Seed;

/** Before a match: who waits there, the board, the prize, and which seeds to bring. */
final class GateScreen extends Screen {
    private Journey.Match match;
    private final boolean two;
    private Journey.Garden place;
    private BoardView board;
    private Demo demo;
    /** While nobody touches a seed, the garden and the seeds of this match are shown in turn. */
    private boolean parade = true;
    private float still;
    private final int[] picked = new int[2];
    private int slots;
    final Key play, back;
    private float boardY, seedsY, topY;
    private boolean boardHeld;
    private int seedHeld, seedSide;

    GateScreen(App app, Journey.Match m, boolean two) {
        super(app);
        this.two = two;
        play = new Key(540, 0, 300, app.signs, App.PLAY);
        back = new Key(140, 0, 168, app.signs, App.BACK);
        back.glaze = Painter.DARK;
        open(m);
    }

    /** How many seeds each side brings to a match. */
    static int slots(App app, Journey.Match m) {
        int earned = app.earnedSeeds();
        if (m.plot.water == 0) earned &= ~(1 << Seed.LILY);
        return Math.min(Integer.bitCount(m.seeds), Integer.bitCount(earned));
    }

    private void open(Journey.Match m) {
        match = m;
        place = app.journey.gardens.get(m.garden);
        app.sound.place(m.garden);
        board = new BoardView(new Garden(m.plot));
        board.sow();
        int earned = app.earnedSeeds();
        slots = two ? 3 : Integer.bitCount(m.seeds);
        slots = Math.min(slots, Integer.bitCount(usable(earned)));
        picked[0] = trim(usable(app.save.chosen & earned), usable(earned), slots);
        picked[1] = two ? trim(usable(picked[1]), usable(earned), slots) : trim(m.seeds, m.seeds, slots);
        demo = null;
        parade = true;
        still = 0;
    }

    /** Leaves out the lily where there is no pond. */
    private int usable(int seeds) {
        return match.plot.water != 0 ? seeds : seeds & ~(1 << Seed.LILY);
    }

    private static int trim(int wanted, int from, int count) {
        int out = 0;
        for (int k = 0; k < 2; k++)
            for (int s = 1; s < Seed.COUNT; s++)
                if (Integer.bitCount(out) < count && ((k == 0 ? wanted : from) >> s & 1) != 0) out |= 1 << s;
        return out;
    }

    private void layout(Painter p) {
        topY = app.top + (two ? 130 : 262);
        play.y = p.h - app.bottom - 190;
        back.y = p.h - app.bottom - 142;
        seedsY = play.y - 270;
        float y0 = two ? topY + 110 : topY + 396, y1 = slots > 0 ? seedsY - 110 : play.y - 190;
        boardY = (y0 + y1) / 2;
        board.fit(540, boardY, 760, y1 - y0, 124);
    }

    @Override
    void update(float dt) {
        layout(app.painter);
        play.update(dt);
        back.update(dt);
        board.update(dt);
        if (demo != null) demo.update(dt);
        else still += dt;
        if (parade && (demo == null ? still > 1.8f : demo.rounds > 0)) next();
    }

    /** Goes on to the next seed: yours, then the rival's, then the garden itself again. */
    private void next() {
        int at = demo == null ? 0 : demo.side * Seed.COUNT + demo.seed;
        demo = null;
        still = -2;
        for (int k = at + 1; k < 2 * Seed.COUNT; k++) {
            int side = k / Seed.COUNT, s = k % Seed.COUNT;
            if (s == 0 || (picked[side] >> s & 1) == 0 || side == 1 && (picked[0] >> s & 1) != 0) continue;
            demo = new Demo(app, s, side, place.flower);
            return;
        }
    }

    private float rivalX(int i) {
        return 900 + (i % 2) * 60 - (Integer.bitCount(picked[1]) > 1 ? 30 : 0);
    }

    private float rivalY(int i) {
        return topY + (i - (Integer.bitCount(picked[1]) - 1) / 2f) * 128;
    }

    /** One of the rival's seeds, which can be looked at but not changed. */
    private int rivalAt(float x, float y) {
        int i = 0;
        for (int s = 1; s < Seed.COUNT; s++) if ((picked[1] >> s & 1) != 0) {
            float dx = x - rivalX(i), dy = y - rivalY(i++);
            if (dx * dx + dy * dy < 72 * 72) return s;
        }
        return 0;
    }

    private boolean shows(int s, int side) {
        return demo != null && demo.seed == s && demo.side == side;
    }

    private int all() {
        return usable(app.earnedSeeds());
    }

    private float seedX(int i, int n) {
        return 540 + (i - (n - 1) / 2f) * Math.min(146, 960f / n);
    }

    private int seedAt(float x, float y, int side) {
        int n = Integer.bitCount(all()), i = 0;
        float cy = side == 0 ? seedsY : topY;
        for (int s = 1; s < Seed.COUNT; s++) if ((all() >> s & 1) != 0) {
            float dx = x - seedX(i++, n), dy = y - cy;
            if (dx * dx + dy * dy < 78 * 78) return s;
        }
        return 0;
    }

    @Override
    void down(float x, float y) {
        if (play.over(x, y)) play.held = true;
        else if (back.over(x, y)) back.held = true;
        else if (slots > 0 && (seedHeld = seedAt(x, y, 0)) > 0) seedSide = 0;
        else if (slots > 0 && two && (seedHeld = seedAt(x, y, 1)) > 0) seedSide = 1;
        else if (!two && (seedHeld = rivalAt(x, y)) > 0) seedSide = 1;
        else if (Math.abs(y - boardY) < 330) {
            boardHeld = true;
            return;
        } else return;
        app.sound.play(Sound.TAP, .5f, 0);
    }

    @Override
    void move(float x, float y) {
        if (play.held && !play.over(x, y)) play.held = false;
        if (back.held && !back.over(x, y)) back.held = false;
    }

    @Override
    void up(float x, float y) {
        if (play.held) {
            if (two) app.go(MatchScreen.two(app, match, picked[0], picked[1]));
            else {
                if (slots > 0) app.save.chosen = picked[0];
                app.go(new MatchScreen(app, match, picked[0], picked[1], ""));
            }
        } else if (back.held) back();
        else if (seedHeld > 0 && seedSide == 1 && !two) {
            demo = new Demo(app, seedHeld, 1, place.flower);
            parade = false;
        } else if (seedHeld > 0) choose(seedHeld, seedSide);
        else if (boardHeld && demo != null) {
            demo = null;
            parade = false;
        }
        else if (boardHeld && two) {
            // Another board, from the gardens that are open.
            int n = app.journey.matches.size(), i = match.index;
            do i = (i + 1) % n; while (!app.open(app.journey.matches.get(i).garden));
            open(app.journey.matches.get(i));
            app.sound.play(Sound.LIFT, .6f, 0);
        }
        cancel();
    }

    /** Takes a seed along or leaves it; the longest carried one makes room. */
    private void choose(int s, int side) {
        int bit = 1 << s;
        if ((picked[side] & bit) != 0) {
            if (!parade && shows(s, side)) picked[side] &= ~bit;
        } else {
            for (int k = 1; Integer.bitCount(picked[side]) >= slots; k++) picked[side] &= ~(1 << k);
            picked[side] |= bit;
        }
        demo = new Demo(app, s, side, place.flower);
        parade = false;
        app.sound.play(Sound.LIFT, .7f, 0);
        app.tick(.3f);
    }

    @Override
    void cancel() {
        play.held = back.held = boardHeld = false;
        seedHeld = 0;
    }

    @Override
    void back() {
        app.go(new HomeScreen(app));
    }

    @Override
    void draw(Painter p) {
        app.rival(place);
        p.mortar(place.mortar);
        p.table(place.table, 0, p.h, 0);
        if (!two) {
            float x = 540, y = topY;
            p.soft(x + 10, y + 24, 330, 310, 0x000000, .45f);
            p.bed(x, y, 440);
            p.tile(x, y, 440, Painter.THEIRS, Painter.THEIRS, 1, 1, 0, match.garden * 5 + 3, false, 0, false);
            p.motif(app.gardeners, match.garden, x, y + 6 + 4 * (float) Math.sin(age * 1.6f), 356, .012f * (float) Math.sin(age * 1.1f), 1, 1, .5f);
            int i = 0;
            for (int s = 1; s < Seed.COUNT; s++) if ((picked[1] >> s & 1) != 0) {
                float sx = rivalX(i), sy = rivalY(i++);
                if (shows(s, 1)) p.soft(sx, sy, 150, 145, 0xffd27a, .9f);
                p.soft(sx + 4, sy + 8, 84, 80, 0x000000, .4f);
                p.tile(sx, sy, 130, Painter.THEIRS, Painter.THEIRS, 1, 1, 0, s + 60, false, 0, false);
                p.motif(app.seeds, s - 1, sx, sy, 84, 0, 1, 1, .5f);
            }
            p.text(place.keeper, 540, y + 372, 88, .5f, App.INK, 1, .8f);
        } else seeds(p, 1);
        if (demo != null) demo.draw(p, 540, boardY, Math.min(190, board.size * 1.7f));
        else {
            board.draw(p);
            board.drawPlants(p, new Sheet[]{app.mine(), app.flower(place.flower)}, app.seeds);
            board.drawWorth(p, app.signs);
        }
        if (slots > 0) seeds(p, 0);
        play.draw(p);
        back.draw(p);
        if (!two && !app.save.won(match.index)) {
            // The prize, on a smaller tile beside the start.
            float x = 940, y = back.y;
            int glaze = App.itemGlaze(match.kind, match.item);
            p.soft(x, y, 160, 150, 0xffd27a, .42f + .08f * (float) Math.sin(age * 2));
            p.tile(x, y, 168, glaze, glaze, 1, 1, 0, match.index + 70, true, 0, false);
            app.item(p, match.kind, match.item, x, y, 118, 1);
        }
    }

    private void seeds(Painter p, int side) {
        int n = Integer.bitCount(all()), i = 0;
        for (int s = 1; s < Seed.COUNT; s++) if ((all() >> s & 1) != 0) {
            boolean in = (picked[side] >> s & 1) != 0;
            float x = seedX(i++, n), y = (side == 0 ? seedsY : topY) - (in ? 14 : -10), q = in ? 146 : 122;
            if (shows(s, side)) p.soft(x, y, q * 1.1f, q * 1.05f, 0xffd27a, .9f);
            p.soft(x + 4, y + (in ? 20 : 8), q * .66f, q * .6f, 0x000000, .45f);
            int glaze = in ? Painter.MINE + side : Painter.STONE;
            p.tile(x, y, q, glaze, glaze, 1, 1, 0, s + 60, false, seedHeld == s && seedSide == side ? .3f : 0, false);
            p.motif(app.seeds, s - 1, x, y, q * .66f, 0, 1, in ? 1 : .8f, .5f);
        }
    }
}
