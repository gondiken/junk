package wort.game;

import java.io.File;
import java.io.IOException;
import java.util.Random;
import wort.desktop.Tour;
import wort.rules.Garden;
import wort.rules.Mind;
import wort.rules.Seed;

/**
 * Plays the real game through the glass, with a finger that lands beside its aim, trembles and slides.
 * It only touches; it reads the board to know what it wants to do.
 */
public final class Robot {
    public final Tour tour;
    private final Random chance;
    /** How far a touch lands from its aim, in page units; the page is 1080 wide. */
    public float miss = 26;
    public int wrong, touches, strength = 3;
    /** Takes pictures of every step when set. */
    public String film;
    private int shot;

    public Robot(Tour tour, long seed) {
        this.tour = tour;
        chance = new Random(seed);
    }

    private float off() {
        return (float) Math.max(-2, Math.min(2, chance.nextGaussian())) * miss;
    }

    void frame(double s) {
        if (film == null) {
            tour.pass(s);
            return;
        }
        tour.run(s);
        try {
            tour.picture(String.format("%s%04d.png", film, shot++));
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    /** A touch that wobbles while it lasts. */
    void tap(float x, float y) {
        touches++;
        x += off();
        y += off();
        tour.touch(App.DOWN, x, y);
        for (int i = 0; i < 4; i++) {
            tour.pass(.017);
            x += off() * .12f;
            y += off() * .12f;
            tour.touch(App.MOVE, x, y);
        }
        tour.pass(.017);
        tour.touch(App.UP, x, y);
        frame(.05);
    }

    void drag(float x0, float y0, float x1, float y1) {
        touches++;
        x0 += off(); y0 += off(); x1 += off(); y1 += off();
        tour.touch(App.DOWN, x0, y0);
        for (int i = 1; i <= 12; i++) {
            tour.pass(.017);
            tour.touch(App.MOVE, x0 + (x1 - x0) * i / 12 + off() * .1f, y0 + (y1 - y0) * i / 12 + off() * .1f);
        }
        frame(.05);
        tour.touch(App.UP, x1, y1);
        frame(.05);
    }

    public Screen screen() {
        return tour.app.screen;
    }

    /** Plays the match on the screen to its end; true when the player at the bottom won. */
    public boolean match() {
        MatchScreen m = (MatchScreen) screen();
        for (int guard = 0; guard < 4000 && m.winner == -2; guard++) {
            Garden g = m.now();
            boolean mine = !g.over() && (g.turn == 0 || m.two);
            if (!mine || m.view.busy()) {
                if (!mine && !g.over()) pause();
                frame(.1);
                continue;
            }
            if (g.canMove(1 - g.turn) || g.seeds[g.turn] != 0) {
                Mind mind = new Mind();
                mind.limit = 40000;
                int want = mind.choose(g, m.puzzle >= 0 ? 40 : strength), had = m.moves.size();
                if (m.puzzle >= 0) {
                    mind.limit = 4000000;
                    want = mind.choose(g, 40);
                }
                play(m, want);
                if (m.moves.size() == had || m.moves.get(had) != want) wrong++;
            } else frame(.1);
        }
        frame(2.4);
        return m.winner == 0;
    }

    /** Lets the rival's own thread think. */
    private static void pause() {
        try {
            Thread.sleep(4);
        } catch (InterruptedException e) {
            throw new IllegalStateException(e);
        }
    }

    private void play(MatchScreen m, int move) {
        int t = Garden.tile(move), s = Garden.seed(move);
        float x = m.view.tileX(t), y = m.view.tileY(t);
        if (s == Seed.PLAIN) {
            tap(x, y);
            return;
        }
        int side = m.now().turn, i = 0, n = Integer.bitCount(m.startSeeds(side));
        for (int k = 1; k < s; k++) i += m.startSeeds(side) >> k & 1;
        float sx = m.seedX(side, i, n), sy = side == 0 ? m.bottomY : m.topY;
        if (chance.nextBoolean()) drag(sx, sy, x, y + 96);
        else {
            tap(sx, sy);
            frame(.3);
            tap(x, y);
        }
    }

    /** Solves puzzles by touch and goes from one to the next with the key on the page. */
    private static void puzzles(int from, int to, int w, int h) {
        Tour t = new Tour(w, h, "solved=" + ((1L << from) - 1) + "\n");
        Robot r = new Robot(t, from);
        t.run(.5);
        t.app.go(MatchScreen.puzzle(t.app, from));
        for (int i = from; i < to; i++) {
            t.run(1.6);
            MatchScreen m = (MatchScreen) r.screen();
            if (m.puzzle != i) throw new IllegalStateException("Puzzle " + m.puzzle + " came instead of " + i);
            if (!r.match()) throw new IllegalStateException("Puzzle " + i + " was not won");
            r.tap(m.on.x, m.on.y);
            System.out.print(i + " ");
        }
        System.out.println(w + "x" + h + " puzzles " + from + " to " + to + " solved, touches " + r.touches + ", landed wrong " + r.wrong);
    }

    /** Someone who has never seen the game: starts fresh and touches anything on the page at random, mostly what glows or moves. */
    private static void beginner(int seed) {
        Tour t = new Tour(540, 1170, null);
        Robot r = new Robot(t, seed);
        Random c = new Random(seed);
        StringBuilder log = new StringBuilder("beginner " + seed + ":");
        double clock = 0;
        int sprouts = 0, won = 0, lost = 0;
        boolean over = false;
        while (clock < 1500 && won < 3) {
            t.pass(.5 + c.nextDouble());
            clock += 1;
            pause();
            Screen s = r.screen();
            if (s instanceof HomeScreen) {
                if (c.nextInt(3) == 0) r.tap(100 + c.nextInt(880), 700 + c.nextInt(300));
                else r.tap(612 + won % 2 * 200, 855);
            } else if (s instanceof GateScreen) r.tap(((GateScreen) s).play.x, ((GateScreen) s).play.y);
            else if (s instanceof MatchScreen) {
                MatchScreen m = (MatchScreen) s;
                if (m.winner > -2 && !over && m.winner != 0) lost++;
                over = m.winner > -2;
                Key k = m.on.shown ? m.on : m.again.shown ? m.again : null;
                if (k != null && c.nextInt(2) == 0) r.tap(k.x, k.y);
                else r.tap(60 + c.nextInt(960), m.railY + 150 + c.nextInt((int) (m.bottomY - m.railY - 350)));
            } else if (s instanceof LessonScreen) {
                // Random touches in a lesson too; now and then the way out.
                LessonScreen l = (LessonScreen) s;
                float y = t.app.painter.h - t.app.bottom - 142;
                if (l.state == LessonScreen.RIGHT) r.tap(540, y);
                else if (c.nextInt(25) == 0) r.tap(940, y);
                else r.tap(60 + c.nextInt(960), 560 + c.nextInt((int) y - 760));
            } else t.app.back();
            Save v = t.app.save;
            if (Integer.bitCount(v.sprouts) > sprouts) log.append(String.format("  tiny %d at %.0f s", ++sprouts, clock));
            if (Long.bitCount(v.won) > won) log.append(String.format("  match %d at %.0f s", ++won, clock));
        }
        System.out.println(log + "  lost " + lost + "  touches " + r.touches);
    }

    /** A pupil in a lesson: gives the right answers, or a wrong one first each time. It must get through both ways. */
    private static void lesson(int number, boolean slip, String out) throws IOException {
        Tour t = new Tour(540, 1200, "won=1\nsprouts=31\n");
        Robot r = new Robot(t, number);
        t.run(.5);
        t.app.go(new LessonScreen(t.app, t.app.lessons.all.get(number), null));
        t.run(1.5);
        LessonScreen s = (LessonScreen) r.screen();
        StringBuilder log = new StringBuilder(s.lesson.name + (slip ? ", with slips" : ""));
        int step = 0, misses = 0, shot = 0;
        double time = 0;
        for (int i = 0; i < 4000 && r.screen() == s; i++) {
            t.pass(.05);
            time += .05;
            Thread.yield();
            if (s.step != step) {
                step = s.step;
                misses = 0;
            }
            if (s.state == LessonScreen.RIGHT) {
                log.append("\n   ").append(s.words.replace("\n", " "));
                t.run(.3);
                if (out != null) t.picture(out + number + (slip ? "s" : "r") + shot++ + ".png");
                r.tap(540, t.app.painter.h - t.app.bottom - 142);
                t.pass(.6);
                continue;
            }
            if (s.state == LessonScreen.WRONG) {
                log.append("\n      slip: ").append(s.words.replace("\n", " "));
                t.run(.3);
                if (out != null) t.picture(out + number + "s" + shot++ + ".png");
                misses++;
                t.pass(.6);
                r.tap(540, 1000);
                t.pass(.6);
                continue;
            }
            if (s.state != LessonScreen.ASK || s.view.busy()) {
                sleep();
                continue;
            }
            t.pass(.4);
            int seed = s.now.kind == Lessons.USE ? s.now.seed : 0, tile = Long.numberOfTrailingZeros(s.now.right);
            if (slip && misses < 2) {
                // Another tile, or for a special plant the other way of planting.
                long wrong = s.game.targets(0, 0) & ~s.now.right;
                if (s.now.kind == Lessons.SAVE && misses == 0) {
                    seed = s.now.seed;
                    wrong = s.game.targets(0, seed);
                } else seed = 0;
                if (misses == 1) wrong = Long.highestOneBit(wrong);
                if (wrong != 0) tile = Long.numberOfTrailingZeros(wrong);
            }
            float x = s.view.tileX(tile), y = s.view.tileY(tile);
            if (seed > 0) r.drag(540, t.app.painter.h - t.app.bottom - 142, x, y + 96);
            else {
                if (out != null) {
                    t.touch(App.DOWN, x, y);
                    t.run(.5);
                    t.picture(out + number + (slip ? "s" : "r") + shot++ + ".png");
                    t.touch(App.CANCEL, x, y);
                    t.pass(.3);
                }
                r.tap(x, y);
            }
        }
        if (r.screen() == s) throw new IllegalStateException("Lesson does not end: " + log);
        if ((t.app.save.learnt >> number & 1) == 0) throw new IllegalStateException("Lesson was not kept: " + log);
        System.out.println(log + String.format("  (%.0f s)", time));
    }

    private static void sleep() {
        try {
            Thread.sleep(2);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    /** Arguments: first match, end, width, height, and a folder for pictures. Numbers from 100 mean puzzles. Or: beginner, first, end; or lessons, a folder or -, and 0 to 2 for a third of them. */
    public static void main(String[] a) throws IOException {
        if (a[0].equals("lessons")) {
            for (int i = 0; i < 13; i++) for (boolean slip : new boolean[]{false, true})
                if (a.length < 3 || Integer.parseInt(a[2]) == i % 3) lesson(i, slip, a[1].equals("-") ? null : a[1]);
            return;
        }
        if (a[0].equals("beginner")) {
            for (int i = Integer.parseInt(a[1]); i < Integer.parseInt(a[2]); i++) beginner(i);
            return;
        }
        int from = Integer.parseInt(a[0]), to = Integer.parseInt(a[1]), w = Integer.parseInt(a[2]), h = Integer.parseInt(a[3]);
        String out = a.length > 4 ? a[4] : null;
        if (to > 100) {
            puzzles(from - 100, to - 100, w, h);
            return;
        }
        StringBuilder log = new StringBuilder();
        int lost = 0, wrong = 0, touches = 0;
        for (int i = from; i < to; i++) {
            Tour t = new Tour(w, h, "won=" + ((1L << i) - 1) + "\nseeds=254\nflower=" + i % 20 + "\ntile=" + i % 8 + "\nglaze=" + i % 8 + "\n");
            Robot r = new Robot(t, i);
            t.run(.5);
            t.app.go(new GateScreen(t.app, t.app.journey.matches.get(i), false));
            t.run(.8);
            if (out != null) t.picture(out + "gate" + i + ".png");
            GateScreen gate = (GateScreen) r.screen();
            r.tap(540, gate.play.y);
            t.run(1);
            if (out != null) t.picture(out + "start" + i + ".png");
            MatchScreen m = (MatchScreen) r.screen();
            boolean won = r.match();
            t.run(.05);
            if (out != null) t.picture(out + "end" + i + ".png");
            r.tap(m.again.x, m.again.y);
            t.run(1);
            if (m.winner != -2 || m.moves.size() != 0) throw new IllegalStateException("again did not start over in match " + i);
            lost += won ? 0 : 1;
            wrong += r.wrong;
            touches += r.touches;
            log.append(won ? 'W' : '-');
            System.out.print(i + " ");
        }
        System.out.println(w + "x" + h + " matches " + from + " to " + to + ": " + log + ", touches " + touches + ", landed wrong " + wrong);
    }
}
