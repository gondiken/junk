package wort.game;

import wort.audio.Sound;
import wort.gfx.Painter;
import wort.gfx.Sheet;
import wort.rules.Advice;
import wort.rules.Garden;
import wort.rules.Mind;
import wort.rules.Seed;

/** A lesson of the coach: tiny gardens with one good answer each. The rival really answers, so every reason can be seen. */
final class LessonScreen extends Screen {
    static final int ASK = 0, REPLY = 1, PLAYOUT = 2, RIGHT = 3, WRONG = 4;
    final Lessons.Lesson lesson;
    /** The match that is waiting, or null when the lesson was chosen on the coach's page. */
    private final Journey.Match then;
    private final Journey.Garden place;
    private final Sheet[] flowers;
    private final Key gate, on;
    int step, state;
    Lessons.Step now;
    Garden game;
    BoardView view;
    private Marks marks;
    private Rail rail;
    private int armed, trialMove = -1;
    private Garden trial;
    private boolean pressing, dragging, good;
    private float fingerX, fingerY, startX, startY, dots, lift, clock, beeX, beeY, railY, seedY, boardY;
    /** The words on the coach's tile, and how long they have stood there. */
    String words;
    private float said;
    private int misses, done;
    private Mind mind;
    private volatile int answer = -1;
    private volatile Garden asked;

    LessonScreen(App app, Lessons.Lesson lesson, Journey.Match then) {
        super(app);
        this.lesson = lesson;
        this.then = then;
        place = app.journey.gardens.get(then != null ? then.garden : 0);
        flowers = new Sheet[]{app.mine(), app.flower(place.flower)};
        app.rival(place);
        app.sound.place(app.journey.gardens.indexOf(place));
        gate = new Key(940, 0, 168, app.signs, App.GATE);
        gate.glaze = Painter.DARK;
        on = new Key(540, 0, 250, app.signs, App.PLAY);
        beeX = 1200;
        beeY = 100;
        begin(0);
    }

    private void begin(int s) {
        step = s;
        now = lesson.steps.get(s);
        misses = 0;
        view = new BoardView(start());
        view.sow();
        marks = new Marks(app, view);
        marks.coach = true;
        rail = new Rail(now.plot.worth());
        again(now.words);
        layout();
    }

    private Garden start() {
        Garden g = new Garden(now.plot);
        g.seeds[0] = now.seed > 0 ? 1 << now.seed : 0;
        return g;
    }

    private void again(String what) {
        forget();
        game = start();
        view.show(game);
        endTrial();
        armed = 0;
        state = ASK;
        clock = 0;
        on.shown = false;
        say(what);
    }

    private void say(String what) {
        words = what;
        said = 0;
    }

    private void layout() {
        Painter p = app.painter;
        gate.y = p.h - app.bottom - 142;
        on.y = gate.y - 6;
        seedY = gate.y;
        railY = app.top + 452;
        float y0 = railY + 60, y1 = gate.y - 190;
        boardY = (y0 + y1) / 2;
        view.fit(540, boardY, 1000, y1 - y0, 230);
    }

    private boolean race() {
        return now.kind != Lessons.NET;
    }

    // ---- What happens ----

    private void forget() {
        if (mind != null) mind.cancel = true;
        mind = null;
        asked = null;
        answer = -1;
    }

    private void think() {
        final Mind m = new Mind();
        m.limit = 80000;
        final Garden g = new Garden(game);
        mind = m;
        asked = g;
        answer = -1;
        Thread t = new Thread(new Runnable() {
            @Override
            public void run() {
                int a = m.choose(g, 40);
                if (asked == g) answer = a;
            }
        }, "lesson");
        t.start();
    }

    private void play(int move) {
        float pan = (view.tileX(Garden.tile(move)) - 540) / 540;
        int s = Garden.seed(move);
        app.sound.play(s == Seed.SHEARS ? Sound.SNIP : s == Seed.LILY ? Sound.PLOP : s > 0 ? Sound.RUSTLE : Sound.PLANT, .8f, pan);
        game.play(move);
        if (game.taken != 0) app.sound.play(Sound.TAKE, .6f, pan);
        view.advance(game);
        clock = 0;
    }

    /** Your answer. */
    private void answer(int move) {
        good = now.fits(Garden.seed(move), Garden.tile(move));
        chosen = move;
        first = new Garden(game);
        first.play(move);
        haste = 1.7f;
        play(move);
        state = race() ? PLAYOUT : REPLY;
        if (race()) say(good ? "Yes! Watch how it goes on." : now.kind == Lessons.SAVE && Garden.seed(move) > 0 ? "Too early. Watch how it goes on." : now.kind == Lessons.USE
            && Garden.seed(move) == 0 ? "A plain plant is not enough here. Watch." : "Watch how it goes on.");
    }

    private void verdict() {
        Garden g = start();
        int mine = Advice.worth(g.plot, first.taken), back = lost();
        if (good) say(mine == 0 ? "Yes! Now they can take nothing." : back == 0 ? "Yes! You took " + mine + ", and they can take nothing back." : "Yes! You took " + mine + " and lost only " + back + ".");
        else say(back > 0 ? mine > 0 ? "You took " + mine + ", but they took " + back + " back. Try another tile." : "They took " + back + ". Try another tile." : mine > 0 ? "Good, but another tile is better: it takes more." : "Safe, but another tile takes more.");
        finish();
    }

    /** The garden right after your answer. */
    private Garden first;
    private int chosen;
    /** How fast a garden is played to its end; a tap hurries it. */
    private float haste;

    private int lost() {
        return Advice.back(first, 0);
    }

    private void count() {
        int a = game.score(0), b = game.score(1);
        if (good) say("Yes! You win " + a + " to " + b + ".");
        else {
            Garden g = start();
            boolean waits = Garden.seed(chosen) == 0 && first.taken == 0 && (Advice.reserve(g, 0) >> Garden.tile(chosen) & 1) != 0;
            boolean gold = Long.bitCount(game.own[1] & game.plot.gold) > Long.bitCount(game.own[0] & game.plot.gold);
            say((a == b ? "That only makes a tie, " + a + " to " + b + "." : "They win " + b + " to " + a + ".")
                + (waits ? " Your tile could wait." : gold ? " They got more gold." : " There is a better move."));
        }
        finish();
    }

    private void finish() {
        clock = 0;
        state = good ? RIGHT : WRONG;
        app.sound.play(good ? Sound.WIN : Sound.LOSE, .5f, 0);
        if (good) {
            done = Math.max(done, step + 1);
            app.tick(.7f);
            on.shown = true;
            if (done == lesson.steps.size()) app.save.learnt |= 1 << lesson.number;
        } else misses++;
    }

    private void onward() {
        if (step + 1 < lesson.steps.size()) {
            on.shown = false;
            begin(step + 1);
        } else leave();
    }

    private void leave() {
        forget();
        // Whoever leaves early is not asked again; every lesson stays on the coach's page.
        app.save.lessons |= 1 << lesson.number;
        app.store();
        app.go(then != null ? app.straight(then) : new CoachScreen(app));
    }

    @Override
    void update(float dt) {
        layout();
        said += dt;
        float real = dt;
        if (state == PLAYOUT) dt *= haste;
        gate.update(dt);
        on.update(dt);
        marks.set(game, armed, state == ASK);
        marks.update(dt);
        view.update(dt);
        rail.update(dt, trial != null ? trial : game);
        boolean busy = view.busy();
        dots += ((state == ASK && !busy && trial == null ? 1 : 0) - dots) * Math.min(1, dt * 8);
        lift += ((armed > 0 ? 1 : 0) - lift) * Math.min(1, dt * 14);
        if (!busy) clock += dt;
        if (state == REPLY && !busy) {
            if (clock > .7f && game.own[0] == first.own[0] && game.own[1] == first.own[1] && lost() > 0) play(Advice.strike(first));
            else if (clock > .5f) verdict();
        }
        if (state == PLAYOUT && !busy) {
            if (game.over()) {
                if (clock > .5f) count();
            } else if (clock > .35f) {
                if (asked == null) think();
                if (answer >= 0) {
                    int a = answer;
                    forget();
                    play(a);
                }
            }
        }
        if (state == WRONG && clock > 4.5f) again(now.words);
        // The coach sits by its words, and after two misses on the tile that is right.
        float tx = 128, ty = app.top + 226;
        if (state == ASK && misses > 1 && trial == null && !dragging) {
            int t = Long.numberOfTrailingZeros(now.right);
            tx = view.tileX(t) + view.size * .42f;
            ty = view.tileY(t) - view.size * .34f;
        }
        beeX += (tx - beeX) * Math.min(1, real * 4);
        beeY += (ty - beeY) * Math.min(1, real * 4);
    }

    // ---- Touch ----

    private void look(float x, float y) {
        int best = marks.pick(game, armed, x, y, trialMove < 0 ? -1 : Garden.tile(trialMove), dragging ? 1.25f : .98f);
        int move = best < 0 ? -1 : Garden.move(armed, best);
        if (move == trialMove) return;
        trialMove = move;
        trial = null;
        if (move >= 0) {
            trial = new Garden(game);
            trial.play(move);
            app.sound.play(Sound.TAP, .25f, 0);
            app.tick(.15f);
        }
        marks.tried(trial, 0);
        view.tryOut(trial);
    }

    private void endTrial() {
        pressing = dragging = false;
        trialMove = -1;
        trial = null;
        marks.tried(null, 0);
        view.tryOut(null);
    }

    @Override
    void down(float x, float y) {
        startX = fingerX = x;
        startY = fingerY = y;
        for (Key k : new Key[]{gate, on}) if (k.over(x, y)) {
            k.held = true;
            app.sound.play(Sound.TAP, .5f, 0);
            return;
        }
        if (state == WRONG && clock > .4f) {
            again(now.words);
            return;
        }
        if (state == PLAYOUT) haste = 5;
        if (state != ASK) return;
        float dx = x - 540, dy = y - seedY;
        if (now.seed > 0 && dx * dx + dy * dy < 110 * 110) {
            armed = armed > 0 ? 0 : now.seed;
            dragging = armed > 0;
            app.sound.play(Sound.LIFT, .6f, 0);
            app.tick(.3f);
            return;
        }
        if (y > railY + 30 && y < gate.y - 110) {
            pressing = true;
            look(x, y);
        }
    }

    @Override
    void move(float x, float y) {
        fingerX = x;
        fingerY = y;
        for (Key k : new Key[]{gate, on}) if (k.held && !k.over(x, y)) k.held = false;
        if (state != ASK) return;
        if (dragging) {
            if (Math.abs(y - startY) > 60 || trialMove >= 0) look(x, y - 96);
        } else if (pressing) look(x, y);
    }

    @Override
    void up(float x, float y) {
        if (gate.held) leave();
        else if (on.held) onward();
        gate.held = on.held = false;
        boolean moved = Math.abs(x - startX) + Math.abs(y - startY) > 60;
        if ((pressing || dragging) && trialMove >= 0 && state == ASK) {
            int m = trialMove;
            endTrial();
            armed = 0;
            app.tick(.5f);
            answer(m);
        } else if (dragging && moved) armed = 0;
        endTrial();
    }

    @Override
    void cancel() {
        gate.held = on.held = false;
        endTrial();
        armed = 0;
    }

    @Override
    void back() {
        leave();
    }

    // ---- Drawing ----

    @Override
    void draw(Painter p) {
        app.rival(place);
        p.mortar(place.mortar);
        p.table(place.table, 0, p.h, 0);
        float y0 = app.top + 96, y1 = app.top + 376;
        p.print(lesson.name, 540, app.top + 62, 54, .5f, App.INK, 1);
        app.note(p, words, 190, y0, 1050, y1, 262, 1016, 52, 1);
        // One bead for each garden of the lesson.
        int n = lesson.steps.size();
        for (int i = 0; i < n; i++) {
            float x = 180 + (i - (n - 1) / 2f) * 74;
            p.soft(x + 3, gate.y + 6, 34, 32, 0x000000, .4f);
            p.motif(app.signs, i < done ? App.BEAD : App.CUP, x, gate.y, i == step ? 66 : 50, i == step ? 66 : 50, 0, 1, 1, .5f, i < done ? .95f : 1, i < done ? .72f : 1, i < done ? .25f : 1);
        }
        if (race()) rail.draw(app, p, railY, 1);
        view.draw(p);
        if (dots > .02f) marks.drawTargets(p, game, armed, dots, age, false);
        view.drawPlants(p, flowers, app.seeds);
        view.drawWorth(p, app.signs);
        marks.drawOver(p, game, armed, dots, age, Painter.THEIRS);
        if (now.seed > 0 && !on.shown) {
            boolean left = (game.seeds[0] >> now.seed & 1) != 0;
            float y = seedY - lift * 26;
            boolean wanted = state == ASK && now.kind == Lessons.USE && armed == 0;
            if (left && (wanted || armed > 0)) p.soft(540, seedY, 200, 190, 0xffd27a, wanted ? .5f + .2f * (float) Math.sin(age * 4) : .75f);
            p.soft(544, seedY + 8, 118, 110, 0x000000, .45f);
            int glaze = left ? Painter.MINE : Painter.DARK;
            p.tile(540, y, 184, glaze, glaze, 1, 1, 0, 60 + now.seed, false, 0, false);
            if (left && !(armed > 0 && dragging)) p.motif(app.seeds, now.seed - 1, 540, y, 122, 0, 1, 1, .5f);
        }
        gate.draw(p);
        if (on.shown) p.soft(on.x, on.y, 260, 240, 0xffd27a, .5f + .1f * (float) Math.sin(age * 3));
        on.draw(p);
        if (dragging && armed > 0) {
            p.soft(fingerX + 8, fingerY - 60, 90, 80, 0x000000, .4f);
            p.motif(app.seeds, armed - 1, fingerX, fingerY - 96, 170, 0, 1, trialMove >= 0 ? .85f : 1, .7f);
        }
        float far = Math.abs(beeX - 128) + Math.abs(beeY - app.top - 226);
        app.bee(p, beeX, beeY, far > 60 ? 170 : 220, false, Math.min(1, far / 200), 1);
    }
}
