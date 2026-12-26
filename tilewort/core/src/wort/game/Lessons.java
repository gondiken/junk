package wort.game;

import java.util.ArrayList;
import java.util.List;
import wort.rules.Plot;

/** What the coach teaches: tiny gardens with one good answer each. */
final class Lessons {
    /** How a garden is judged: by the count after the rival's best answer, or by who wins it in the end. */
    static final int NET = 0, RACE = 1, USE = 2, SAVE = 3;

    static final class Step {
        int kind, seed;
        Plot plot;
        /** The tiles that are right, one bit for each. */
        long right;
        String words;

        boolean fits(int seedUsed, int tile) {
            return (right >> tile & 1) != 0 && seedUsed > 0 == (kind == USE);
        }
    }

    static final class Lesson {
        /** The match it comes before, and the special plant it is about, or 0. */
        int number, from, seed;
        String name;
        final List<Step> steps = new ArrayList<Step>();
    }

    final List<Lesson> all = new ArrayList<Lesson>();

    Lessons(String text) {
        for (String line : text.trim().split("\n")) {
            if (line.startsWith("lesson ")) {
                String[] f = line.split(" ", 4);
                Lesson l = new Lesson();
                l.number = all.size();
                l.from = Integer.parseInt(f[1]);
                l.seed = Integer.parseInt(f[2]);
                l.name = f[3];
                all.add(l);
                continue;
            }
            String[] f = line.split(" ", 5);
            Step s = new Step();
            s.kind = f[0].equals("net") ? NET : f[0].equals("race") ? RACE : f[0].equals("use") ? USE : SAVE;
            s.seed = Integer.parseInt(f[1]);
            s.plot = new Plot(f[2].split("/"));
            s.right = Long.parseLong(f[3]);
            s.words = f[4];
            all.get(all.size() - 1).steps.add(s);
        }
    }

    /** The first lesson before a match that has not been given yet, or null. */
    Lesson due(App app, Journey.Match m) {
        Lesson out = null;
        for (Lesson l : all) if ((app.save.lessons >> l.number & 1) == 0 && l.from <= m.index && (out == null || l.from < out.from)
            && (l.seed == 0 || app.owns(Journey.SEED, l.seed))) out = l;
        return out;
    }
}
