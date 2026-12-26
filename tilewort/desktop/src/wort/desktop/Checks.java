package wort.desktop;

import java.util.HashSet;
import java.util.Random;
import java.util.Set;
import wort.game.Journey;
import wort.game.Save;
import wort.rules.Advice;
import wort.rules.Garden;
import wort.rules.Mind;
import wort.rules.Plot;
import wort.rules.Seed;

/** Checks of the rules, the gardens, the puzzles and saving. Stops with an error at the first thing that is wrong. */
public final class Checks {
    private static int count;

    private static void that(boolean ok, String what) {
        count++;
        if (!ok) throw new IllegalStateException(what);
    }

    public static void main(String[] a) {
        FileAssets files = new FileAssets("assets");
        Journey j = new Journey(files.text("sprouts.txt"), files.text("gardens.txt"), files.text("puzzles.txt"));
        rules();
        journey(j);
        saves();
        matches(j);
        lessons(files.text("lessons.txt").trim().split("\n"));
        puzzles(files.text("puzzles.txt").trim().split("\n"));
        System.out.println(count + " checks passed");
    }

    private static Garden garden(int seed, String... rows) {
        Garden g = new Garden(new Plot(rows));
        g.seeds[0] = 1 << seed;
        return g;
    }

    private static void rules() {
        // A pair takes a lone plant and a pair, but not a plant in full bloom.
        Garden g = garden(0, "a.b");
        g.play(Garden.move(0, 1));
        that(g.own[0] == 7, "A new plant takes a lone neighbour");
        g = garden(0, "-a.bb-", "--bb.-");
        long before = g.own[1];
        that(g.size(2) == 2 || g.size(3) == 2, "Sizes count neighbours");
        g.play(Garden.move(0, 1));
        that(Long.bitCount(g.own[1]) < 4 || g.own[1] == before, "Only plants that are not bigger change hands");
        // Drift never lands beside a rival.
        g = garden(Seed.DRIFT, "a....b");
        that(g.targets(0, Seed.DRIFT) == (1L << 1 | 1L << 2 | 1L << 3), "Drift stays away from the rival");
        g = garden(Seed.EVERGREEN, "a.b");
        g.play(Garden.move(Seed.EVERGREEN, 1));
        that((g.evergreen >> 1 & 1) != 0 && g.seeds[0] == 0, "Evergreen stays and is spent");
        g = garden(Seed.LILY, "ao.b");
        that(g.targets(0, Seed.PLAIN) == 0 || (g.targets(0, Seed.PLAIN) >> 1 & 1) == 0, "Ponds need a lily");
        that(g.targets(0, Seed.LILY) == 2, "A lily grows on a pond");
    }

    private static void journey(Journey j) {
        that(j.gardens.size() == 8 && j.matches.size() == 40 && j.puzzles.size() == 48, "Eight gardens, forty matches, 48 puzzles");
        that(j.sprouts.size() == 5, "Five tiny first gardens");
        Set<String> prizes = new HashSet<String>();
        for (Journey.Match m : j.matches) that(prizes.add(m.kind + " " + m.item), "Prize twice in match " + m.index);
        for (int i = 1; i < Journey.FLOWERS.length; i++) that(j.source(Journey.FLOWER, i) != null, "Flower " + i + " cannot be earned");
        for (int i = 1; i < 8; i++) {
            that(j.source(Journey.GLAZE, i) != null && j.source(Journey.TILE, i) != null && j.source(Journey.SEED, i) != null, "Item " + i);
        }
    }

    private static void saves() {
        Save s = new Save();
        s.won = 1L << 39 | 5;
        s.solved = 1L << 47;
        s.moves = "3,67,12";
        s.match = 4;
        Save t = Save.read(s.write());
        that(t.write().equals(s.write()), "A save reads back as it was");
        for (String bad : new String[]{"", "won", "won=x", "match=99999999999999", "flower=-4\nmoves=a,b"}) Save.read(bad);
        // What version 1.0 wrote.
        Save old = Save.read("won=4095\nsolved=255\nflower=2\nglaze=1\ntile=1\nseeds=6\nmusic=1\nsound=1\nbuzz=1\nkeen=2\nmatch=12\nmine=2\ntheirs=32\ngarden=2\nmoves=3\n");
        that(old.won == 4095 && old.solved == 255 && old.flower == 2 && old.keen == 2 && old.match == 12 && old.moves.equals("3") && old.sprouts == 0
            && old.lost == -1, "Progress from 1.0 is kept");
        that(Save.read(null).match == -1, "A new player has no open match");
    }

    /** Random play on every board keeps to the rules and ends. */
    private static void matches(Journey j) {
        Random r = new Random(5);
        int[] list = new int[600];
        for (Journey.Match m : j.matches) for (int k = 0; k < 40; k++) {
            Garden g = new Garden(m.plot);
            g.seeds[0] = r.nextInt(128) << 1;
            g.seeds[1] = r.nextInt(128) << 1;
            int moves = 0;
            while (!g.over()) {
                int n = g.moves(list);
                that(n > 0, "The side to move has a move");
                Garden was = new Garden(g);
                int move = list[r.nextInt(n)], s = Garden.seed(move);
                g.play(move);
                that((g.own[0] & g.own[1]) == 0, "One plant to a tile");
                that((was.evergreen & (was.own[0] | was.own[1]) & ~(g.evergreen & (g.own[0] | g.own[1]))) == 0, "Evergreens stay");
                if (moves == 0) that(g.own[was.turn ^ 1] != 0, "Nobody loses everything on the first move, match " + m.index + " seed " + s);
                that(++moves < 200, "Matches end");
            }
        }
    }

    /** Each puzzle has exactly one first move that wins against perfect play, and it is the one on file. */
    /** Every garden of the coach has exactly the answers it is said to have, and its reasons are true. */
    private static void lessons(String[] lines) {
        for (String line : lines) {
            if (line.startsWith("lesson ")) continue;
            String[] f = line.split(" ", 5);
            Garden g = new Garden(new Plot(f[2].split("/")));
            int seed = Integer.parseInt(f[1]);
            if (seed > 0) g.seeds[0] = 1 << seed;
            long right = Long.parseLong(f[3]), found = 0;
            int[] list = new int[600];
            int n = g.moves(list), best = -99, uses = 0;
            for (int i = 0; i < n; i++) best = Math.max(best, Advice.net(g, list[i]));
            for (int i = 0; i < n; i++) {
                int s = Garden.seed(list[i]);
                if (s > 0) uses++;
                boolean good;
                if (f[0].equals("net")) good = Advice.net(g, list[i]) == best;
                else {
                    Garden t = new Garden(g);
                    t.play(list[i]);
                    int v = t.over() ? t.score(0) - t.score(1) : new Mind().solve(t, 40) * (t.turn == 0 ? 1 : -1);
                    good = v > 0;
                    if (good) that(s > 0 == f[0].equals("use"), "The way of planting that wins: " + line);
                }
                if (good) found |= 1L << Garden.tile(list[i]);
            }
            that(found == right, "The right tiles of a lesson: " + line + ", found " + found);
            that(seed == 0 || uses > 0, "The special plant can be used: " + line);
        }
    }

    private static void puzzles(String[] lines) {
        Mind m = new Mind();
        m.limit = 40000000;
        int[] list = new int[600];
        for (int i = 0; i < lines.length; i++) {
            String[] f = lines[i].split(" ");
            Garden g = new Garden(new Plot(f[2].split("/")));
            g.seeds[0] = Integer.parseInt(f[0]);
            int n = g.moves(list), wins = 0;
            for (int k = 0; k < n; k++) {
                int s = MakePuzzles.worth(m, g, list[k]);
                that(s != Integer.MIN_VALUE, "Puzzle " + (i + 1) + " is too big to prove");
                if (s > 0) {
                    wins++;
                    that(list[k] == Integer.parseInt(f[1]), "Puzzle " + (i + 1) + " has another answer");
                }
            }
            that(wins == 1, "Puzzle " + (i + 1) + " has " + wins + " answers");
        }
    }
}
