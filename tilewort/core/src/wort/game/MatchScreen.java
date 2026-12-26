package wort.game;

import java.util.ArrayList;
import java.util.List;
import wort.audio.Sound;
import wort.gfx.Painter;
import wort.gfx.Sheet;
import wort.rules.Advice;
import wort.rules.Garden;
import wort.rules.Mind;
import wort.rules.Plot;
import wort.rules.Review;
import wort.rules.Seed;

/** A match against a keeper, a puzzle, or a match between two people at one phone. */
final class MatchScreen extends Screen implements BoardView.Listener {
    private final Journey.Match match;
    final int puzzle;
    final boolean two;
    /** One of the tiny first gardens. */
    private final boolean young;
    /** It was won before, so that the ways back and out are worth showing. */
    private final boolean known;
    private final Journey.Garden place;
    private Garden game;
    private final List<Garden> past = new ArrayList<Garden>();
    final List<Integer> moves = new ArrayList<Integer>();
    final BoardView view;
    private final Rail rail;
    private final Marks marks;
    private final Sheet[] flowers;

    final Key back, gate, again, on, gift, bee, lens;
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
        young = m != null && m.sprout >= 0;
        known = young && (app.save.won != 0 || (app.save.sprouts >> m.sprout & 1) != 0 || m.sprout > 2);
        if (!two && puzzle < 0 && !young) {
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
        marks = new Marks(app, view);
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
        bee = new Key(336, 0, 96, app.coach, App.BEE);
        lens = new Key(925, 0, 170, app.coach, App.LENS);
        lens.shown = false;
        bee.shown = coached();
        back.glaze = gate.glaze = again.glaze = Painter.DARK;
        again.shown = on.shown = gift.shown = false;
        back.shown = !moves.isEmpty();
        // Nothing but the garden for someone who is new here.
        gate.shown = !young || known;
        keys = new Key[]{back, gate, again, on, gift, bee, lens};
        layout();
    }

    private final Key[] keys;

    private void layout() {
        Painter p = app.painter;
        topY = app.top + 128;
        railY = topY + 186;
        bottomY = p.h - app.bottom - 142;
        back.y = gate.y = again.y = on.y = gift.y = bottomY;
        gate.x = winner > -2 ? 140 : 940;
        again.x = 330;
        on.x = young ? 540 : 940;
        float y0 = railY + 50, y1 = bottomY - 130;
        // After a match the garden makes room for the coach's words.
        y1 -= 300 * panel;
        view.fit(540, (y0 + y1) / 2, 1060, y1 - y0, young ? 270 : 200);
        bee.y = topY;
        lens.y = bottomY - 262;
    }

    /** A match the coach may help in: not the wordless first gardens, a puzzle, or two people. */
    private boolean coached() {
        return !two && !young && puzzle < 0;
    }

    private boolean helps() {
        return coached() && app.save.coach;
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
        int side = game.turn;
        game.play(move);
        view.advance(game);
        rest = .16f;
        record();
        if (helps() && game.taken != 0) {
            int w = Advice.worth(game.plot, game.taken);
            say(side == 0 ? "You take " + w : "They take " + w, side);
        }
    }

    private float pan(int tile) {
        return (view.tileX(tile) - 540) / 540;
    }

    private void say(String words, int side) {
        said = words;
        saidBy = side;
        saidAge = 0;
    }

    private void record() {
        if (two || young || puzzle >= 0) return;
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
        tossed = -1;
        landed = 0;
        winner = -2;
        review = null;
        verdict = null;
        asking = false;
        scene = -1;
        said = null;
        lens.shown = false;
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
        // In the first two gardens a rival who has just won goes easier on you the next time.
        final int slack = puzzle >= 0 ? 0 : match.slack + (match.index < 10 && match.index >= 0 && app.save.lost == match.index ? 160 * Math.min(3, app.save.losses) : 0);
        Thread t = new Thread(new Runnable() {
            @Override
            public void run() {
                int a = puzzle >= 0 ? m.choose(g, 40) : m.answer(g, match.depth, slack, young ? 1 : keen);
                if (asked == g) answer = a;
            }
        }, "rival");
        t.setPriority(Thread.MIN_PRIORITY + 1);
        t.start();
    }

    @Override
    void update(float dt) {
        for (int i = 0; i < 2; i++) {
            hop[i] = Math.max(0, hop[i] - dt * 1.9f);
            hurt[i] = Math.max(0, hurt[i] - dt * 1.6f);
            turn[i] += ((winner == -2 && !game.over() && game.turn == i ? 1 : 0) - turn[i]) * Math.min(1, dt * 7);
        }
        landed = Math.max(0, landed - dt);
        marks.coach = helps();
        marks.set(game, armed, myTurn());
        marks.update(dt);
        view.update(dt);
        rail.update(dt, trialMove >= 0 && trial != null ? trial : game);
        bee.shown = coached() && winner == -2;
        bee.glaze = app.save.coach ? Painter.MINE : Painter.STONE;
        bee.quiet = !app.save.coach;
        for (Key k : keys) k.update(dt);
        saidAge += dt;
        if (winner > -2 && ended > 2.2f && helps() && !asking) reviewMatch();
        if (review != null && verdict == null) putVerdict();
        if (scene >= 0) looking(dt);
        float open = verdict != null ? 1 : 0;
        if (panel != open) {
            panel += (open - panel) * Math.min(1, dt * 6);
            if (Math.abs(open - panel) < .003f) panel = open;
            keys();
        }
        boolean busy = view.busy();
        if (!busy && rest > 0) rest -= dt;
        dots += ((myTurn() && !busy && trialMove < 0 ? 1 : 0) - dots) * Math.min(1, dt * 8);
        lift += ((armed > 0 ? 1 : 0) - lift) * Math.min(1, dt * 14);
        boolean thinks = winner == -2 && !two && game.turn == 1 && !game.over();
        nod += ((thinks ? 1 : 0) - nod) * Math.min(1, dt * 6);
        if (thinks) {
            if (asked == null) think();
            if (answer >= 0 && !busy && rest <= 0) {
                // The rival throws its seed from where it sits, so that it is clear who did this.
                if (tossed < 0) {
                    tossed = 0;
                    hop[1] = .6f;
                }
                tossed += dt / (Garden.seed(answer) > 0 ? 1.15f : .44f);
                if (tossed >= 1) {
                    int a = answer;
                    landed = Garden.seed(a) > 0 ? .65f : 0;
                    landing = a;
                    forget();
                    tossed = -1;
                    play(a);
                }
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
            app.painter.gilding = winner < 0 || scene >= 0 ? 0 : Math.min(1, Math.max(0, ended - .3f) / 1.6f);
        } else app.painter.gilding = 0;
        if (winner > -2 && ended > 1.5f && !gate.shown) keys();
    }

    /** How far the rival's seed has flown, or below 0; and how both sides feel. */
    private float tossed = -1;
    /** The rival's special plant lies on its tile for a moment, until what it does has begun. */
    private float landed;
    private int landing;
    private final float[] hop = new float[2], hurt = new float[2], turn = new float[2];

    /** The words about the last move. */
    private String said;
    private int saidBy;
    private float saidAge;

    // ---- After a match, with the coach ----

    /** How far the coach's tile has come in. */
    private float panel;
    private volatile Review review;
    private boolean asking;
    private String verdict;
    /** The look back: which scene is on, and for how long; -1 for none. */
    private int scene = -1;
    private float sceneAge;
    private String sceneWords;

    private void reviewMatch() {
        asking = true;
        final List<Garden> before = new ArrayList<Garden>(past);
        final List<Integer> played = new ArrayList<Integer>(moves);
        final Garden last = new Garden(game);
        Thread t = new Thread(new Runnable() {
            @Override
            public void run() {
                review = new Review(before, played, last);
            }
        }, "review");
        t.setPriority(Thread.MIN_PRIORITY + 1);
        t.start();
    }

    private void putVerdict() {
        Review r = review;
        int d = game.score(0) - game.score(1);
        String s = (d > 0 ? "You win by " + d + "." : d < 0 ? "They win by " + -d + "." : "A tie.") + "\nYou took " + r.took[0] + ", they took " + r.took[1] + ".";
        if (r.kind == Review.OPEN) s += "\nTip: leave less to take.";
        else if (r.kind == Review.MISSED) s += "\nTip: take more at once.";
        else if (r.kind == Review.WAIT) s += "\nTip: some tiles can wait.";
        else if (d <= 0 && game.seeds[0] != 0) s += "\nTip: use special plants.";
        else if (r.big > 1) s += "\nBiggest turn: " + (r.bigSide == 0 ? "you took " : "they took ") + r.big + ".";
        verdict = s;
        lens.shown = r.kind != Review.NONE || r.big > 1;
        app.sound.play(Sound.LIFT, .5f, 0);
    }

    /** Starts the look back, or goes on to its next scene. Scenes: 0 to 2 the turn that could be better, 3 the biggest turn. */
    private void look(int next) {
        Review r = review;
        endTrial();
        if (next < 3 && r.kind == Review.NONE) next = 3;
        if (next == 3 && (r.big < 2 || r.bigTurn == r.turn)) next = 4;
        if (next > 3) {
            stopLooking();
            return;
        }
        scene = next;
        sceneAge = 0;
        view.partySide = -1;
        if (next == 0) {
            view.show(past.get(r.turn));
            sceneWords = r.kind == Review.OPEN ? "Look at this turn again." : r.kind == Review.MISSED ? "Look at this turn again." : "Only you could get to this tile. It could wait.";
        } else if (next == 1) {
            sceneWords = r.lost > 0 ? r.won > 0 ? "You took " + r.won + ". Then they took " + r.lost + "." : "Then they took " + r.lost + "." : r.won > 0 ? "You took " + r.won + "." : sceneWords;
        } else if (next == 2) {
            view.show(past.get(r.turn));
            sceneWords = r.kind == Review.WAIT ? "This tile was open to both. Better to plant here first." : r.couldWin > 0 ? r.couldLose > 0 ? "Better: take " + r.couldWin + ", and lose " + r.couldLose + " at most."
                : "Better: take " + r.couldWin + ", and leave nothing to take." : r.couldLose > 0 ? "Better: here they could take only " + r.couldLose + "." : "Better: here they could take nothing.";
        } else {
            view.show(past.get(r.bigTurn));
            sceneWords = r.bigSide == 0 ? "Your biggest turn: you took " + r.big + "." : "Their biggest turn: they took " + r.big + ".";
        }
        beat = 0;
    }

    /** How many moves of the scene have been shown. */
    private int beat;

    private void stopLooking() {
        scene = -1;
        endTrial();
        view.show(game);
        view.partySide = winner;
        view.party = 9;
    }

    private void after(int turn) {
        Garden g = new Garden(past.get(turn));
        g.play(moves.get(turn));
        view.advance(g);
        app.sound.play(Sound.PLANT, .6f, 0);
    }

    private void looking(float dt) {
        Review r = review;
        if (view.busy()) return;
        sceneAge += dt;
        if (scene == 0 && sceneAge > 1.1f) {
            if (beat == 0) {
                after(r.turn);
                beat = 1;
                sceneAge = 0;
            } else look(1);
        } else if (scene == 1) {
            if (beat == 0 && sceneAge > .5f) {
                if (r.lost > 0) after(r.turn + 1);
                beat = 1;
                sceneAge = 0;
            } else if (beat == 1 && sceneAge > 2.4f) look(2);
        } else if (scene == 2) {
            if (beat == 0 && sceneAge > .5f) {
                Garden g = new Garden(past.get(r.turn));
                g.play(r.better);
                view.tryOut(g);
                beat = 1;
                sceneAge = 0;
            } else if (beat == 1 && sceneAge > 4.2f) look(3);
        } else if (scene == 3) {
            if (beat == 0 && sceneAge > .9f) {
                after(r.bigTurn);
                beat = 1;
                sceneAge = 0;
            } else if (beat == 1 && sceneAge > 2.6f) look(4);
        }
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
            else if (young) app.save.sprouts |= 1 << match.sprout;
            else if (!app.save.won(match.index)) {
                first = true;
                app.save.won |= 1L << match.index;
                if (match.kind == Journey.SEED && Integer.bitCount(app.save.chosen) < 3) app.save.chosen |= 1 << match.item;
            }
        }
        if (puzzle < 0 && !two && !young) {
            if (winner == 0) app.save.losses = 0;
            else {
                app.save.losses = app.save.lost == match.index ? app.save.losses + 1 : 1;
                app.save.lost = match.index;
            }
            app.save.match = -1;
            app.save.moves = "";
        }
        app.store();
    }

    /** Which keys are out: during a match, or after it. */
    private void keys() {
        boolean over = winner > -2;
        layout();
        gate.shown = !young || known;
        back.shown = !over && !past.isEmpty();
        again.shown = over;
        on.shown = over && !two && winner == 0;
        gift.shown = over && first;
        if (gift.shown) gift.glaze = App.itemGlaze(match.kind, match.item);
        again.glaze = over && winner != 0 ? Painter.MINE : Painter.DARK;
        again.size = over && winner != 0 ? 196 : 168;
        again.x = young ? winner != 0 ? 540 : 940 : over && winner != 0 ? 940 : 330;
        if (young) {
            on.size = 270;
            again.shown = over && (winner != 0 || known);
            if (winner != 0) again.size = 270;
        }
    }

    // ---- Touch ----

    private Garden trial;

    float seedX(int side, int i, int count) {
        return side == 0 ? 540 + (i - (count - 1) / 2f) * 176 : 700 - i * 128;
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
        int best = marks.pick(game, armed, x, y, trialMove < 0 ? -1 : Garden.tile(trialMove), dragging ? 1.25f : .98f);
        int move = best < 0 ? -1 : Garden.move(armed, best);
        if (move == trialMove) return;
        trialMove = move;
        if (move < 0) {
            trial = null;
            marks.tried(null, 0);
            view.tryOut(null);
            return;
        }
        trial = new Garden(game);
        trial.play(move);
        marks.tried(trial, game.turn);
        view.tryOut(trial);
        app.sound.play(Sound.TAP, .25f, pan(best));
        app.tick(.15f);
    }

    @Override
    void down(float x, float y) {
        startX = fingerX = x;
        startY = fingerY = y;
        for (Key k : keys) if (k.over(x, y)) {
            k.held = true;
            app.sound.play(Sound.TAP, .5f, 0);
            return;
        }
        // A tap skips to the next scene of the look back.
        if (scene >= 0 && sceneAge > .2f) look(scene + 1);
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
        for (Key k : keys) if (k.held && !k.over(x, y)) k.held = false;
        if (!myTurn()) return;
        if (dragging) {
            if (Math.abs(y - startY) > 60 || trialMove >= 0) look(x, y - 96);
        } else if (pressing) look(x, y);
    }

    @Override
    void up(float x, float y) {
        if (bee.held) {
            app.save.coach = !app.save.coach;
            said = null;
            app.tick(.5f);
            app.store();
        } else if (lens.held) {
            if (scene < 0) look(0);
            else stopLooking();
        } else if (back.held) takeBack();
        else if (gate.held) leave();
        else if (again.held) restart();
        else if (on.held) onward();
        else if (gift.held) wear();
        for (Key k : keys) k.held = false;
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
        for (Key k : keys) k.held = false;
        endTrial();
        armed = 0;
    }

    private void endTrial() {
        pressing = dragging = false;
        trialMove = -1;
        trial = null;
        marks.tried(null, 0);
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
        if (young) {
            app.go(app.sprout());
            return;
        }
        Journey.Match m = app.ahead(match.garden);
        // A new garden is worth seeing on the map first.
        if (m == null || m.garden != match.garden) app.go(new HomeScreen(app));
        else app.go(app.toward(m));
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
        hop[side] = 1;
        hurt[1 - side] = 1;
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
        drawMine(p);
        drawRival(p);
        rail.draw(app, p, railY, 1);
        view.draw(p);
        if (dots > .02f && winner == -2) marks.drawTargets(p, game, armed, dots, age, two && game.turn == 1);
        view.drawPlants(p, flowers, app.seeds);
        view.drawWorth(p, app.signs);
        marks.drawOver(p, game, armed, winner == -2 ? dots : 0, age, Painter.THEIRS);
        if (scene == 2 && beat == 1) {
            float s = view.size * (1.05f + .04f * (float) Math.sin(age * 5));
            int t = Garden.tile(review.better);
            p.motif(app.coach, App.RING, view.tileX(t), view.tileY(t), s, s, 0, 1, 1, .5f, 1, .82f, .35f);
        }
        if (tossed > 0 && answer >= 0 && Garden.seed(answer) > 0) {
            // A special plant rises out of its own place, large enough to be seen, before it comes down on the board.
            int t = Garden.tile(answer), s = Garden.seed(answer), all = startSeeds(1);
            float x0 = seedX(1, Integer.bitCount(all & (1 << s) - 1), Integer.bitCount(all));
            float up = Math.min(1, tossed / .38f), e = Math.max(0, (tossed - .56f) / .44f);
            up = up * up * (3 - 2 * up);
            e *= e;
            float hx = x0 + (540 - x0) * .4f, hy = topY + 190;
            float x = x0 + (hx - x0) * up + (view.tileX(t) - hx) * e, y = topY + (hy - topY) * up + (view.tileY(t) - hy) * e;
            float q = 80 + 170 * up + (view.size * .9f - 250) * e;
            p.soft(x, y, q * .9f, q * .85f, 0xffd27a, .6f * up * (1 - e));
            p.soft(x + 14, y + 26, q * .5f, q * .48f, 0x000000, .45f);
            p.motif(app.seeds, s - 1, x, y, q, 0, 1, 1, .7f);
        } else if (tossed > 0 && answer >= 0) {
            int t = Garden.tile(answer);
            float e = tossed * (.4f + .6f * tossed), x0 = 910, x = x0 + (view.tileX(t) - x0) * e;
            float y = topY + (view.tileY(t) - topY) * e - 190 * 4 * e * (1 - e) * .5f, q = 60 + 50 * e;
            p.soft(x + 14, y + 26, q * .6f, q * .55f, 0x000000, .4f);
            p.motif(app.blooms, Journey.sign(place.flower), x, y, q, tossed * 5, 1, 1, .7f);
        }
        if (landed > 0) {
            int t = Garden.tile(landing);
            p.motif(app.seeds, Garden.seed(landing) - 1, view.tileX(t), view.tileY(t), view.size * .86f, 0, 1, Math.min(1, landed / .2f), .7f);
        }
        if (winner == 0 || two && winner == 1) shower(p);
        drawSeeds(p, 0);
        if (winner > -2 && gift.shown) p.soft(gift.x, gift.y, 300, 260, 0xffd27a, .5f + .1f * (float) Math.sin(age * 2));
        for (Key k : new Key[]{back, gate, again, on}) k.draw(p);
        gift.draw(p, null, 0, 0);
        if (coached()) bee.draw(p, app.coach, App.BEE, .84f);
        drawWords(p);
        if (gift.shown) app.item(p, match.kind, match.item, gift.x, gift.y - 8, gift.size * .8f, Math.min(1, Math.max(0, ended - 1.6f) * 4));
        if (dragging && armed > 0) {
            p.soft(fingerX + 8, fingerY - 60, 90, 80, 0x000000, .4f);
            p.motif(app.seeds, armed - 1, fingerX, fingerY - 96, 170, 0, 1, trialMove >= 0 ? .85f : 1, .7f);
        }
    }

    private void drawWords(Painter p) {
        if (said != null && saidAge < 1.9f && winner == -2) {
            float a = Math.min(1, Math.min(saidAge * 7, (1.9f - saidAge) * 4)), w = p.print.width(said) * 50 / 2 + 44;
            // On the side of the one who took, clear of the garden.
            float x = saidBy == 0 ? 60 + w : 1020 - w, y = railY + 88 - 14 * Math.min(1, saidAge * 4);
            p.soft(x + 4, y + 12, w * 1.15f, 74, 0x000000, .4f * a);
            p.slab(app.coach, App.SLAB, x - w, y - 46, x + w, y + 46, 36, a);
            p.print(said, x, y + 18, 50, .5f, saidBy == 0 ? 0xa3341a : 0x1d4f96, a);
        }
        if (panel < .02f) return;
        float y = bottomY - 262, slide = (1 - panel) * 80;
        app.note(p, scene >= 0 ? sceneWords : verdict == null ? "" : verdict, 30, y - 128 + slide, 1050, y + 128 + slide, 228, 836, 46, panel);
        app.bee(p, 122, y + slide, 190, false, 0, panel);
        lens.draw(p, app.coach, App.LENS, .7f);
    }

    /** Your own flower sits over your end of the count, across from the rival. */
    private void drawMine(Painter p) {
        float x = 170, y = topY, s = 226;
        face(p, x, y, s, 0);
        float jump = jump(0), sad = sad(0);
        BoardView.plant(p, flowers[0], x, y - jump * 26 + sad * 8, s * (.80f + .08f * jump) * (1 - .12f * sad), age * .05f + hurt[0] * .12f * (float) Math.sin(age * 34), 4 - 2.4f * sad, 1);
    }

    /** The tile under a side's face: it lights up when that side is to move. */
    private void face(Painter p, float x, float y, float s, int side) {
        p.soft(x, y, s * .95f, s * .92f, 0xffd27a, .62f * turn[side]);
        p.soft(x + 6, y + 14, s * .62f, s * .58f, 0x000000, .5f);
        int glaze = Painter.MINE + side;
        p.tile(x, y, s, glaze, glaze, 1, 1, 0, 11 + side * 9, false, winner > -2 ? .4f * sad(side) : .30f * (1 - turn[side]), winner == side);
    }

    private float jump(int side) {
        float h = (float) Math.sin(Math.min(1, 1 - hop[side]) * Math.PI) * (hop[side] > 0 ? 1 : 0);
        if (winner == side && ended < 3) h += Math.abs((float) Math.sin(ended * 5.2f)) * (1 - ended / 3);
        return h;
    }

    private float sad(int side) {
        return winner >= 0 && winner != side ? Math.min(1, ended / .8f) : 0;
    }

    private void drawRival(Painter p) {
        float x = 910, y = topY, s = 250, bob = nod * (float) Math.sin(age * 5) * 5;
        face(p, x, y, s, 1);
        float jump = jump(1), sad = sad(1), up = jump * 26 - sad * 12, shake = hurt[1] * .10f * (float) Math.sin(age * 34);
        if (two) BoardView.plant(p, flowers[1], x, y - up, s * (.76f + .08f * jump), age * .05f + shake, 4 - 2.4f * sad, 1);
        else if (puzzle >= 0) p.motif(app.signs, App.PUZZLE, x, y - up, s * .58f, shake, 1, 1, .6f);
        else p.motif(app.gardeners, match.garden, x, y + bob + 2 - up, s * (.80f + .06f * jump - .05f * sad), s * (.80f + .10f * jump - .12f * sad),
            bob * .006f + shake + sad * .16f, 1, 1, .5f, 1, 1, 1);
        drawSeeds(p, 1);
        if (Integer.bitCount(startSeeds(1)) == 0 && !young) {
            String name = puzzle >= 0 ? Integer.toString(puzzle + 1) : two ? place.name : place.keeper;
            p.text(name, 540, y + 26, 84, .5f, App.INK, .95f, .7f);
        }
    }

    /** The winner's flowers drift down over the garden. */
    private void shower(Painter p) {
        int cell = winner == 0 ? app.save.flower : Journey.sign(place.flower);
        for (int i = 0; i < 34; i++) {
            float a = i * .618034f % 1, b = i * .754877f % 1, t = ended - .35f - i * .085f;
            if (t < 0) continue;
            float fall = 330 + 210 * b, y = -80 + fall * t, sway = (float) Math.sin(t * (1.5f + a) + i);
            if (y > p.h + 80) continue;
            float x = 40 + 1000 * a + sway * 60, q = 58 + 62 * b;
            p.soft(x + 12, y + 20, q * .5f, q * .45f, 0x000000, .3f);
            // Tilting as they fall makes them look narrower and wider in turn.
            p.motif(app.blooms, cell, x, y, q, q * (.72f + .28f * (float) Math.cos(t * 2.3f + i)), sway * .7f + i, 1, 1, .6f, 1, 1, 1);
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
            boolean flying = side == 1 && tossed > 0 && answer >= 0 && Garden.seed(answer) == s;
            if (left && !flying && !(up && dragging)) p.motif(app.seeds, s - 1, x, y - raise, q * .66f, 0, 1, mine || side == 1 ? 1 : .75f, .5f);
        }
    }
}
