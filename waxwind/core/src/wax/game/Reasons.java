package wax.game;

import wax.sim.Race;

/** Says in a few plain words why one boat came in before another, from the seconds the race has booked for both. */
public final class Reasons {
    private Reasons() { }

    /** For a row of the count, when the player gained by it and when the player lost. The order is that of Race.START and so on. */
    public static final String[] GAIN = {"Your start was better", "You had more dark water", "They were in pale trails", "You lost less in turns", "Your way was shorter", "They had a foul", "Their crew was slower", "You had better current", "You rode the waves better"},
        LOSS = {"Your start was slower", "You had less dark water", "You were in pale trails", "You lost time in turns", "Your way was longer", "You had a foul", "Their crew was faster", "You had less current", "You were slower on waves"};
    /** At sea, when a place changes hands; null where there is nothing to learn from it. */
    public static final String[] PASS = {null, "Passed: dark water!", "Passed: their wind was blocked!", "Passed: less time in turns!", "Passed: shorter way!", "Passed: they had a foul!", null, "Passed: the current helped!", "Passed: you rode the waves!"},
        PASSED = {null, "They had more dark water", "They blocked your wind", "You lost time in turns", "They took a shorter way", null, null, "The current helped them", "They rode the waves better"};

    /** Tips by cause, two of each; and the lesson that practises it, or -1. */
    private static final String[][] TIPS = {
        {"Be close to the line when the last bead goes.", "Start fast: do not wait too far behind the line."},
        {"Look ahead for dark water, and turn towards it.", "Sail around pale water, even if it is longer."},
        {"In a pale trail? Turn away at once.", "Do not follow right behind another boat."},
        {"Turn less often. Every turn makes you slow.", "Turn when the gate is beside you, not before."},
        {"Pick the side that points more at the gate.", "Do not sail far past the gate before you turn."},
        {"See arrows? Pass behind that boat.", "The boat with the arrows goes first. Keep away from it."},
        null,
        {"Going up, stay in the striped water when it flows up.", "Keep out of water that flows against you."},
        {"Go down the waves at a slant, and stay on their front.", "Keep your speed up between the waves."}};
    private static final int[] LESSON = {Lessons.START, Lessons.DARK, Lessons.TRAIL, Lessons.ZIGZAG, Lessons.ZIGZAG, Lessons.CROSS, -1, Lessons.CURRENT, -1};
    /** When nothing went wrong: something to try next. */
    private static final String[] MORE = {"Ahead? Keep them in your pale trail.", "Look two patches ahead, not only one.", "Close to a gate, take the inner side for the next leg.", "Watch the good boats. Where do they turn?"};

    /** The words for a row; water counts as pale when that was the larger part of it. */
    public static String gain(int c, Race r, int other) {
        return c == Race.WATER && r.lost[other][c] > -r.lost[0][c] ? "They were in pale water" : GAIN[c];
    }

    public static String loss(int c, Race r, int other) {
        return c == Race.WATER && r.lost[0][c] > -r.lost[other][c] ? "You were in pale water" : LOSS[c];
    }

    /** Seconds the player gained on another boat by each cause; below zero where it lost. */
    public static float[] gained(Race r, int other) {
        float[] d = new float[Race.CAUSES];
        for (int c = 0; c < d.length; c++) d[c] = r.lost[other][c] - r.lost[0][c];
        return d;
    }

    /** The causes that counted most: first what decided it, then the rest of what made the result, the weightiest in front, then what spoke against it. */
    public static int[] top(float[] d, int most, boolean won, int first, boolean crew) {
        int[] o = new int[most];
        int n = 0;
        boolean[] used = new boolean[d.length];
        // The crews are nothing to learn from: they are named when they decided it.
        used[Race.CREW] = true;
        if (crew && first != Race.CREW) most--;
        // What decided it comes first.
        if (first >= 0) {
            o[n++] = first;
            used[first] = true;
        }
        for (int side = 0; side < 2; side++) {
            float sign = won == (side == 0) ? 1 : -1;
            // At least one place is kept for the other side of the count.
            while (n < (side == 0 ? most - 1 : most)) {
                int b = -1;
                for (int c = 0; c < d.length; c++) if (!used[c] && d[c] * sign > 0.34f && (b < 0 || d[c] * sign > d[b] * sign)) b = c;
                if (b < 0) break;
                used[b] = true;
                o[n++] = b;
            }
        }
        // Or when the result would have been the other one without them.
        if (crew && first != Race.CREW) o[n++] = Race.CREW;
        return java.util.Arrays.copyOf(o, n);
    }

    /** The number of a tip that fits: about the worst loss, never the one given last. */
    public static int tip(float[] d, int last, int race) {
        int worst = -1;
        for (int k = 0; k < 2; k++) {
            int b = -1;
            for (int c = 0; c < d.length; c++) if (c != worst && TIPS[c] != null && d[c] < -0.8f && (b < 0 || d[c] < d[b])) b = c;
            if (b < 0) break;
            // The first races have hardly any turns in the wind to pick a side by.
            for (int v = b == Race.WAY && race < 9 ? 1 : 0; v < 2; v++) if (b * 2 + v != last && (v == 1 || last / 2 != b || last < 0)) return b * 2 + v;
            if (worst < 0) worst = b;
        }
        int n = 100 + race % MORE.length;
        return n == last ? 100 + (race + 1) % MORE.length : n;
    }

    public static String tip(int n) { return n >= 100 ? MORE[(n - 100) % MORE.length] : TIPS[n / 2][n % 2]; }
    public static int lesson(int n) { return n >= 100 ? n == 100 ? Lessons.BLOCK : -1 : n == Race.WAY * 2 ? Lessons.SHIFT : n == Race.WATER * 2 + 1 ? Lessons.PALE : LESSON[n / 2]; }
}
