package wort.game;

import java.util.ArrayList;
import java.util.List;
import wort.audio.Sound;
import wort.gfx.Painter;
import wort.gfx.Sheet;
import wort.rules.Garden;
import wort.rules.Mind;
import wort.rules.Plot;
import wort.rules.Seed;

/** A match against a keeper, a puzzle, or a match between two people at one phone. */
final class MatchScreen extends Screen implements BoardView.Listener {
    private final Journey.Match match;
    final int puzzle;
    final boolean two;
    private final Journey.Garden place;
    private Garden game;
    private final List<Garden> past = new ArrayList<Garden>();
    final List<Integer> moves = new ArrayList<Integer>();
    final BoardView view;
    private final Rail rail;
    private final Sheet[] flowers;

    final Key back, gate, again, on, gift;
    float railY, topY, bottomY;

    private Mind mind;
    private volatile int answer = -1;
    private volatile Garden asked;
    private float rest = .5f, nod;

    /** The seed that is held or armed, 0 for plain planting. */
    private int armed;
    private boolean dragging, pressing;
    private float fingerX, fingerY, startX, startY, dots, lift;
    private int trialMove = -1;
    int winner = -2;
    private float ended;
    private boolean first;

    MatchScreen(App app, Journey.Match m, int mine, int theirs, String resume) {
        this(app, m, -1, false, m.plot, mine, theirs, resume, app.journey.gardens.get(m.garden));
    }

    static MatchScreen puzzle(App app, int number) {
        Journey.Puzzle p = app.journey.puzzles.get(number);
        return new MatchScreen(app, null, number, false, p.plot, p.seeds, 0, "", app.journey.gardens.get(number / 6 % 8));
    }

    static MatchScreen two(App app, Journey.Match m, int mine, int theirs) {
        return new MatchScreen(app, m, -1, true, m.plot, mine, theirs, "", app.journey.gardens.get(m.garden));
    }

    private MatchScreen(App app, Journey.Match m, int puzzle, boolean two, Plot plot, int mine, int theirs, String resume, Journey.Garden place) {
        super(app);
        match = m;
        this.puzzle = puzzle;
        this.two = two;
        this.place = place;
        game = new Garden(plot);
        game.seeds[0] = mine;
        game.seeds[1] = theirs;
        if (!two && puzzle < 0) {
            app.save.match = m.index;
            app.save.mine = mine;
            app.save.theirs = theirs;
            app.save.moves = resume;
        }
        if (resume.length() > 0) {
            int[] list = new int[600];
            for (String s : resume.split(",")) {
                int move = Integer.parseInt(s), n = game.moves(list);
                boolean fits = false;
                for (int i = 0; i < n; i++) fits |= list[i] == move;
                if (!fits) break;
                past.add(new Garden(game));
                moves.add(move);
                game.play(move);
            }
        }
        view = new BoardView(game);
        view.listener = this;
        if (moves.isEmpty()) view.sow();
        rail = new Rail(plot.worth());
        flowers = new Sheet[]{app.mine(), app.flower(place.flower)};
        app.rival(place);
        app.sound.place(app.journey.gardens.indexOf(place));

        Sheet s = app.signs;
        back = new Key(140, 0, 168, s, App.TAKE_BACK);
        gate = new Key(940, 0, 168, s, App.GATE);
        again = new Key(140, 0, 168, s, App.AGAIN);
        on = new Key(940, 0, 196, s, App.PLAY);
        gift = new Key(612, 0, 250, null, 0);
        back.glaze = gate.glaze = again.glaze = Painter.DARK;
        again.shown = on.shown = gift.shown = false;
        back.shown = !moves.isEmpty();
        layout();
    }

    private void layout() {
        Painter p = app.painter;
        topY = app.top + 128;
        railY = topY + 186;
        bottomY = p.h - app.bottom - 142;
        back.y = gate.y = again.y = on.y = gift.y = bottomY;
        gate.x = winner > -2 ? 140 : 940;
        again.x = 330;
        float y0 = railY + 50, y1 = bottomY - 130;
        view.fit(540, (y0 + y1) / 2, 1060, y1 - y0, 200);
    }

    Garden now() {
        return game;
    }

    // ---- Turns ----

    private boolean myTurn() {
        return winner == -2 && !game.over() && (two || game.turn == 0);
    }

    private void play(int move) {
        past.add(new Garden(game));
        moves.add(move);
        int s = Garden.seed(move);
        float pan = pan(Garden.tile(move));
        if (s == Seed.SHEARS) app.sound.play(Sound.SNIP, .9f, pan);
        else if (s == Seed.LILY) app.sound.play(Sound.PLOP, .8f, pan);
        else if (s != Seed.PLAIN) app.sound.play(Sound.RUSTLE, .8f, pan);
        app.sound.play(Sound.PLANT, .8f, pan);
        game.play(move);
        view.advance(game);
        rest = .30f;
        record();
    }

    private float pan(int tile) {
        return (view.tileX(tile) - 540) / 540;
    }

    private void record() {
        if (two || puzzle >= 0) return;
        StringBuilder b = new StringBuilder();
        for (int m : moves) b.append(b.length() > 0 ? "," : "").append(m);
        app.save.moves = game.over() ? "" : b.toString();
        app.store();
    }

    /** Goes back to the last position in which it was your turn. */
    private void takeBack() {
        if (past.isEmpty()) return;
        forget();
        do {
            game = past.remove(past.size() - 1);
            moves.remove(moves.size() - 1);
        } while (!past.isEmpty() && !two && game.turn != 0);
        view.show(game);
        view.partySide = -1;
        view.party = 0;
        winner = -2;
        ended = 0;
        armed = 0;
        rest = .3f;
        record();
        keys();
    }

    private void restart() {
        while (past.size() > 1) {
            past.remove(past.size() - 1);
            moves.remove(moves.size() - 1);
        }
        takeBack();
        view.sow();
    }

    private void forget() {
        if (mind != null) mind.cancel = true;
        mind = null;
        asked = null;
        answer = -1;
    }

    private void think() {
        final Mind m = new Mind();
        final Garden g = new Garden(game);
        mind = m;
        asked = g;
        answer = -1;
        final int keen = app.save.keen;
        Thread t = new Thread(new Runnable() {
            @Override
            public void run() {
                int a = puzzle >= 0 ? m.choose(g, 40) : m.answer(g, match.depth, match.slack, keen);
                if (asked == g) answer = a;
            }
        }, "rival");
        t.setPriority(Thread.MIN_PRIORITY + 1);
        t.start();
    }

    @Override
    void update(float dt) {
        view.update(dt);
        rail.update(dt, trialMove >= 0 && trial != null ? trial : game);
        for (Key k : new Key[]{back, gate, again, on, gift}) k.update(dt);
        boolean busy = view.busy();
        if (!busy && rest > 0) rest -= dt;
        dots += ((myTurn() && !busy && trialMove < 0 ? 1 : 0) - dots) * Math.min(1, dt * 8);
        lift += ((armed > 0 ? 1 : 0) - lift) * Math.min(1, dt * 14);
        boolean thinks = winner == -2 && !two && game.turn == 1 && !game.over();
        nod += ((thinks ? 1 : 0) - nod) * Math.min(1, dt * 6);
        if (thinks) {
            if (asked == null) think();
            if (answer >= 0 && !busy && rest <= 0) {
                int a = answer;
                forget();
                play(a);
            }
        } else if (myTurn() && !two && !busy && rest <= 0 && !game.canMove(1) && game.seeds[0] == 0 && !pressing) {
            // Nobody can stop you any more: the rest of your garden grows by itself.
            play(new Mind().choose(game, 1));
            rest = -.05f;
        }
        if (winner == -2 && game.over() && !busy) finish();
        if (winner > -2) {
            ended += dt;
            view.party += dt;
            app.painter.gilding = winner < 0 ? 0 : Math.min(1, Math.max(0, ended - .3f) / 1.6f);
        } else app.painter.gilding = 0;
        if (winner > -2 && ended > 1.5f && !gate.shown) keys();
    }

    private void finish() {
        int d = game.score(0) - game.score(1);
        winner = d > 0 ? 0 : d < 0 ? 1 : -1;
        view.partySide = winner;
        view.party = 0;
        back.shown = gate.shown = false;
        app.sound.play(winner == 0 || two ? Sound.WIN : Sound.LOSE, .9f, 0);
        if (winner == 0) app.tick(.8f);
        first = false;
        if (winner == 0 && !two) {
            if (puzzle >= 0) app.save.solved |= 1L << puzzle;
            else if (!app.save.won(match.index)) {
                first = true;
                app.save.won |= 1L << match.index;
                if (match.kind == Journey.SEED && Integer.bitCount(app.save.chosen) < 3) app.save.chosen |= 1 << match.item;
            }
        }
        if (puzzle < 0 && !two) {
            app.save.match = -1;
            app.save.moves = "";
        }
        app.store();
    }

    /** Which keys are out: during a match, or after it. */
    private void keys() {
        boolean over = winner > -2;
        layout();
        gate.shown = true;
        back.shown = !over && !past.isEmpty();
        again.shown = over;
        on.shown = over && !two && winner == 0;
        gift.shown = over && first;
        if (gift.shown) gift.glaze = App.itemGlaze(match.kind, match.item);
        again.glaze = over && winner != 0 ? Painter.MINE : Painter.DARK;
        again.size = over && winner != 0 ? 196 : 168;
        again.x = over && winner != 0 ? 940 : 330;
    }

    // ---- Touch ----

    private Garden trial;

    float seedX(int side, int i, int count) {
        return side == 0 ? 540 + (i - (count - 1) / 2f) * 176 : 380 + i * 128;
    }

    /** The seed at a place among a side's pots, counting only those that are left. */
    private int seedAt(float x, float y, int side) {
        int n = Integer.bitCount(startSeeds(side)), i = 0;
        for (int s = 1; s < Seed.COUNT; s++) {
            if ((startSeeds(side) >> s & 1) == 0) continue;
            float dx = x - seedX(side, i++, n), dy = y - (side == 0 ? bottomY : topY);
            float r = side == 0 ? 92 : 72;
            if (dx * dx + dy * dy < r * r && (game.seeds[side] >> s & 1) != 0) return s;
        }
        return 0;
    }

    int startSeeds(int side) {
        return (past.isEmpty() ? game : past.get(0)).seeds[side];
    }

    private void look(float x, float y) {
        int best = -1;
        float near = view.size * (dragging ? 1.25f : .98f);
        near *= near;
        for (long t = game.targets(game.turn, armed); t != 0; t &= t - 1) {
            int i = Long.numberOfTrailingZeros(t);
            float dx = view.tileX(i) - x, dy = view.tileY(i) - y, d = dx * dx + dy * dy;
            // A little loyalty to the present tile keeps a trembling finger from flickering between two.
            if (trialMove >= 0 && Garden.tile(trialMove) == i) d *= .72f;
            if (d < near) {
                near = d;
                best = i;
            }
        }
        int move = best < 0 ? -1 : Garden.move(armed, best);
        if (move == trialMove) return;
        trialMove = move;
        if (move < 0) {
            trial = null;
            view.tryOut(null);
            return;
        }
        trial = new Garden(game);
        trial.play(move);
        view.tryOut(trial);
        app.sound.play(Sound.TAP, .25f, pan(best));
        app.tick(.15f);
    }

    @Override
    void down(float x, float y) {
        startX = fingerX = x;
        startY = fingerY = y;
        Key[] keys = {back, gate, again, on, gift};
        for (Key k : keys) if (k.over(x, y)) {
            k.held = true;
            app.sound.play(Sound.TAP, .5f, 0);
            return;
        }
        if (!myTurn()) return;
        int s = seedAt(x, y, game.turn);
        if (s > 0) {
            armed = armed == s ? 0 : s;
            dragging = armed > 0;
            app.sound.play(Sound.LIFT, .6f, 0);
            app.tick(.3f);
            return;
        }
        if (y > railY + 30 && y < bottomY - 100) {
            pressing = true;
            look(x, y);
        }
    }

    @Override
    void move(float x, float y) {
        fingerX = x;
        fingerY = y;
        for (Key k : new Key[]{back, gate, again, on, gift}) if (k.held && !k.over(x, y)) k.held = false;
        if (!myTurn()) return;
        if (dragging) {
            if (Math.abs(y - startY) > 60 || trialMove >= 0) look(x, y - 96);
        } else if (pressing) look(x, y);
    }

    @Override
    void up(float x, float y) {
        if (back.held) takeBack();
        else if (gate.held) leave();
        else if (again.held) restart();
        else if (on.held) onward();
        else if (gift.held) wear();
        for (Key k : new Key[]{back, gate, again, on, gift}) k.held = false;
        boolean moved = Math.abs(x - startX) + Math.abs(y - startY) > 60;
        if ((pressing || dragging) && trialMove >= 0 && myTurn()) {
            int m = trialMove;
            endTrial();
            armed = 0;
            app.tick(.5f);
            play(m);
            keys();
        } else if (dragging && moved) armed = 0;
        endTrial();
    }

    @Override
    void cancel() {
        for (Key k : new Key[]{back, gate, again, on, gift}) k.held = false;
        endTrial();
        armed = 0;
    }

    private void endTrial() {
        pressing = dragging = false;
        trialMove = -1;
        trial = null;
        view.tryOut(null);
    }

    /** Puts on what was just earned, so that the board shows it right away. */
    private void wear() {
        if (match.kind == Journey.FLOWER) {
            app.save.flower = match.item;
            flowers[0] = app.mine();
        }
        if (match.kind == Journey.GLAZE) app.save.glaze = match.item;
        if (match.kind == Journey.TILE) app.save.tile = match.item;
        app.wear();
        app.store();
        view.party = 0;
        app.sound.play(Sound.BLOOM, .8f, 0);
    }

    private void onward() {
        forget();
        if (puzzle >= 0) {
            int n = app.journey.puzzles.size();
            for (int k = 1; k <= n; k++) if (!app.save.solved((puzzle + k) % n)) {
                app.go(puzzle(app, (puzzle + k) % n));
                return;
            }
            app.go(new PuzzleScreen(app));
            return;
        }
        Journey.Match m = app.ahead(match.garden);
        // A new garden is worth seeing on the map first.
        if (m == null || m.garden != match.garden) app.go(new HomeScreen(app));
        else app.go(new GateScreen(app, m, false));
    }

    private void leave() {
        forget();
        app.go(puzzle >= 0 ? new PuzzleScreen(app) : new HomeScreen(app));
    }

    @Override
    void back() {
        leave();
    }

    // ---- What the board reports ----

    @Override
    public void sprouted(int tile, int side) {
        if (age < 1) return;
        app.sound.note(tile + side * 3, .55f, pan(tile));
    }

    @Override
    public void turned(int tile, int side) {
        app.sound.play(Sound.TAKE, .7f, pan(tile));
        app.tick(.35f);
    }

    @Override
    public void bloomed(int tile, int side) {
        if (age < 1.5f) return;
        app.sound.play(Sound.BLOOM, .5f, pan(tile));
    }

    // ---- Drawing ----

    @Override
    void draw(Painter p) {
        app.rival(place);
        p.mortar(place.mortar);
        p.table(place.table, 0, p.h, 0);
        drawRival(p);
        rail.draw(app, p, railY, 1);
        view.draw(p);
        if (dots > .02f && winner == -2) drawTargets(p);
        view.drawPlants(p, flowers);
        view.drawWorth(p, app.signs);
        if (dots > .02f && winner == -2 && (armed == Seed.GRAFT || armed == Seed.SHEARS)) {
            for (long t = game.targets(game.turn, armed); t != 0; t &= t - 1) {
                int i = Long.numberOfTrailingZeros(t);
                float s = view.size * (.52f + .04f * (float) Math.sin(age * 4 + i));
                p.soft(view.tileX(i), view.tileY(i), s * .7f, s * .7f, 0x000000, .5f * dots);
                p.motif(app.seeds, armed - 1, view.tileX(i), view.tileY(i), s, 0, 1, dots, .8f);
            }
        }
        drawSeeds(p, 0);
        if (winner > -2 && gift.shown) p.soft(gift.x, gift.y, 300, 260, 0xffd27a, .5f + .1f * (float) Math.sin(age * 2));
        for (Key k : new Key[]{back, gate, again, on}) k.draw(p);
        gift.draw(p, null, 0, 0);
        if (gift.shown) app.item(p, match.kind, match.item, gift.x, gift.y - 8, gift.size * .8f, Math.min(1, Math.max(0, ended - 1.6f) * 4));
        if (dragging && armed > 0) {
            p.soft(fingerX + 8, fingerY - 60, 90, 80, 0x000000, .4f);
            p.motif(app.seeds, armed - 1, fingerX, fingerY - 96, 170, 0, 1, trialMove >= 0 ? .85f : 1, .7f);
        }
    }

    private void drawTargets(Painter p) {
        if (armed == Seed.GRAFT || armed == Seed.SHEARS) return;
        for (long t = game.targets(game.turn, armed); t != 0; t &= t - 1) {
            int i = Long.numberOfTrailingZeros(t);
            float s = view.size * (.66f + .08f * (float) Math.sin(age * 2.6f - (plotY(i) + plotX(i)) * .9f));
            if (two && game.turn == 1) p.motif(app.signs, App.DOT, view.tileX(i), view.tileY(i), s, s, 0, 1, .9f * dots, .4f, .45f, .75f, 1.9f);
            else p.motif(app.signs, App.DOT, view.tileX(i), view.tileY(i), s, 0, 1, .9f * dots, .4f);
        }
    }

    private float plotX(int t) {
        return game.plot.x[t];
    }

    private float plotY(int t) {
        return game.plot.y[t];
    }

    private void drawRival(Painter p) {
        float x = 170, y = topY, s = 250;
        float bob = nod * (float) Math.sin(age * 5) * 5;
        p.soft(x + 6, y + 14, s * .62f, s * .58f, 0x000000, .5f);
        p.tile(x, y, s, Painter.THEIRS, Painter.THEIRS, 1, 1, 0, 11, false, two && game.turn == 0 ? .5f : 0, false);
        if (two) p.motif(app.blooms, Journey.sign(place.flower), x, y, s * .7f, age * .1f, 1, 1, .6f);
        else if (puzzle >= 0) p.motif(app.signs, App.PUZZLE, x, y, s * .58f, 0, 1, 1, .6f);
        else {
            float gone = winner == 0 ? Math.min(1, ended * 2) * .05f : 0;
            p.motif(app.gardeners, match.garden, x, y + bob + 2, s * .80f * (1 - gone), bob * .006f + gone * 2, 1, 1, .5f);
        }
        drawSeeds(p, 1);
        if (Integer.bitCount(startSeeds(1)) == 0) {
            String name = puzzle >= 0 ? Integer.toString(puzzle + 1) : two ? place.name : place.keeper;
            p.text(name, 330, y + 26, 84, 0, App.INK, .95f, .7f);
        }
    }

    private void drawSeeds(Painter p, int side) {
        if (side == 0 && winner > -2) return;
        int all = startSeeds(side), n = Integer.bitCount(all), i = 0;
        for (int s = 1; s < Seed.COUNT; s++) {
            if ((all >> s & 1) == 0) continue;
            float x = seedX(side, i++, n), y = side == 0 ? bottomY : topY, q = side == 0 ? 166 : 122;
            boolean left = (game.seeds[side] >> s & 1) != 0;
            boolean up = armed == s && game.turn == side;
            float raise = up ? lift * 26 : 0;
            if (up) p.soft(x, y, q * 1.05f, q, 0xffd27a, .75f * lift);
            p.soft(x + 4, y + 8, q * .64f, q * .60f, 0x000000, .45f);
            int glaze = left ? Painter.MINE + side : Painter.DARK;
            boolean mine = left && game.turn == side && myTurn();
            p.tile(x, y - raise, q, glaze, glaze, 1, 1, 0, 60 + s, false, left && (mine || side == 1 && !two) ? 0 : .35f, false);
            if (left && !(up && dragging)) p.motif(app.seeds, s - 1, x, y - raise, q * .66f, 0, 1, mine || side == 1 ? 1 : .75f, .5f);
        }
    }
}
