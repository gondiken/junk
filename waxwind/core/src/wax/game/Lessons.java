package wax.game;

import wax.sim.Boat;
import wax.sim.Course;
import wax.sim.Course.Gate;
import wax.sim.Course.Island;
import wax.sim.Race;
import wax.sim.Rival;
import wax.sim.Wind;
import wax.sim.Wind.Gust;

/**
 * The turtle's lessons. Each is a short sail against a practice boat that is just as fast but does not know the one idea,
 * so only the idea wins. Everything lies where it was put: a lesson is the same every time.
 */
public final class Lessons {
    private Lessons() { }

    public static final int ZIGZAG = 0, DARK = 1, PALE = 2, CHOOSE = 3, TRAIL = 4, BLOCK = 5, CROSS = 6, START = 7, CURRENT = 8, SHIFT = 9, COUNT = 10;
    /** The race each lesson is given before. */
    public static final int[] BEFORE = {1, 2, 3, 4, 5, 8, 12, 13, 18, 24};
    public static final String[] NAMES = {"Few turns", "Dark water", "Pale water", "Stay or turn?", "Pale trails", "Block the wind", "Who goes first?", "The start", "The current", "When the wind turns"};
    /** What the turtle says before, in two short lines; when it went well; and when it did not. */
    public static final String[][] SAYS = {
        {"Every turn makes you slow.", "Turn when the gate is beside you."},
        {"Dark water has strong wind.", "Sail through it, even if it is longer."},
        {"Pale water has little wind.", "Sail around it."},
        {"Dark water on the other side?", "Then one turn is worth it."},
        {"Every boat leaves a pale trail.", "It is slow in there. Turn away!"},
        {"You are ahead of a fast boat.", "Keep it in your pale trail."},
        {"Arrows show who goes first.", "Not yours? Pass behind that boat."},
        {"Go when the last bead is gone.", "Be close to the line, and fast."},
        {"The striped water flows up.", "Going up, sail inside it."},
        {"The wind turns slowly.", "When it pushes you away, turn."}};
    public static final String[] WELL = {
        "Few turns. That was quicker!", "The dark water made you fast!", "You kept out of the slow water!", "Worth the turn: fast water!", "Out of the trail, and past!",
        "It could not pass you!", "No bump. Well sailed!", "What a good start!", "The current carried you!", "You turned with the wind!"};
    public static final String[] ILL = {
        "Try fewer turns. Turn when the gate is beside you.", "Try again, and aim for the dark water.", "Try again, and stay out of the pale water.", "Try again. Turn to the dark side at once.",
        "Try again. Turn away as soon as you start.", "Try again. Stay right in front of it.", "Look for the arrows, and pass behind that boat.", "Try again. Cross just after the last bead.",
        "Try again, and stay in the striped water.", "Try again. Turn when your bow is pushed away."};

    private static Course course(float side, float half, Island[] l, Gate... g) { return new Course(half, g, l, side); }
    private static Gate g(float x, float y, float half, float turn) { return new Gate(x, y, half, turn); }
    private static final Island[] NONE = {};

    /** The sea whose dyes a lesson wears. */
    public static int sea(int n) { return BEFORE[n] / Journey.EACH; }

    public static Race make(int n) {
        Course c;
        Wind w;
        Race r;
        switch (n) {
            case ZIGZAG:
                c = course(64, 14, NONE, g(0, 68, 11, 0));
                w = new Wind(7.0f, 0, 60, c);
                r = race(c, w, 0.8f, false);
                // It turns all the time.
                r.rivals[0].legs = new float[]{16, 2, 16, 2, 16, 2, 16, 2, 16, 2, 16};
                break;
            case DARK:
                c = course(74, 14, NONE, g(0, 100, 11, 0));
                w = new Wind(6.6f, 0, 60, c, Wind.patch(-32, 50, 26, 50, 0.75f));
                r = race(c, w, 0.8f, false);
                // The other boat sets off to the wrong side.
                r.rivals[0].legs = new float[]{44};
                r.boats[0].place(-8, -6, -0.87f);
                break;
            case PALE:
                c = course(74, 14, NONE, g(54, 30, 10, -65));
                w = new Wind(7.2f, 0, 60, c, Wind.patch(8, 12, 24, 19, -0.75f));
                r = race(c, w, 0.8f, false);
                r.boats[0].place(-36, -9, 0.87f);
                r.boats[1].place(-43, -5, 0.87f);
                r.rivals[0].noGusts = true;
                break;
            case CHOOSE:
                c = course(66, 14, NONE, g(0, 62, 11, 0));
                w = new Wind(7.0f, 0, 60, c, Wind.patch(-36, 32, 32, 42, 0.70f), Wind.patch(38, 32, 30, 42, -0.45f));
                r = race(c, w, 0.8f, false);
                r.rivals[0].legs = new float[]{44};
                turned(r, 50);
                break;
            case TRAIL:
                c = course(66, 14, NONE, g(0, 100, 11, 0));
                w = new Wind(7.0f, 0, 60, c);
                r = race(c, w, 0.8f, false);
                r.boats[1].skill = 0.62f;
                r.rivals[0].legs = new float[]{36};
                // The other boat lies just up the wind, so that its trail falls right on the player.
                r.boats[0].place(-11.5f, -10, 0.9f);
                r.boats[1].place(-8, -4, 0.9f);
                break;
            case BLOCK:
                c = course(60, 14, NONE, g(0, 100, 11, 0));
                w = new Wind(7.0f, 0, 60, c);
                r = race(c, w, 0.7f, false);
                r.boats[1].skill = 1.38f;
                r.rivals[0].noLee = true;
                r.boats[0].place(-4, 6, 0.9f);
                r.boats[1].place(-8, -8, 0.9f);
                break;
            case CROSS:
                c = course(70, 14, NONE, g(64, 21, 11, -72));
                w = new Wind(6.8f, 0, 60, c);
                r = race(c, w, 0.8f, true, 0.8f);
                r.boats[1].place(26, -7, -0.96f);
                r.boats[2].place(33, 66, 2.7f);
                r.rivals[0].meeting = r.rivals[1].meeting = true;
                break;
            case START:
                c = course(60, 16, NONE, g(20, 58, 11, 0));
                w = new Wind(7.0f, 0, 60, c);
                r = new Race(c, w, new float[]{0.2f}, 0, true, false);
                r.boats[0].place(-34, -16, 1.2f);
                r.boats[1].place(-49, -21, 1.2f);
                break;
            case CURRENT:
                c = course(66, 14, NONE, g(0, 104, 11, 0));
                c.tide = 1.5f;
                c.tideX = 40;
                c.tideHalf = 22;
                w = new Wind(7.0f, 0, 60, c);
                r = race(c, w, 0.8f, false);
                r.boats[0].place(8, -6, 0.87f);
                r.boats[1].place(-8, -6, -0.87f);
                r.rivals[0].legs = new float[]{-46};
                break;
            default:
                c = course(70, 14, NONE, g(0, 130, 11, 0));
                w = new Wind(7.0f, 26, 40, c);
                r = race(c, w, 0.8f, false);
                r.rivals[0].legs = new float[]{36, -34};
        }
        r.even = true;
        return r;
    }

    private static Race race(Course c, Wind w, float wit, boolean strict, float... more) {
        float[] v = new float[1 + more.length];
        v[0] = wit;
        System.arraycopy(more, 0, v, 1, more.length);
        Race r = new Race(c, w, v, 0, false, strict);
        for (Boat b : r.boats) b.skill = 1;
        // Whoever does just the same as the practice boat comes in right behind it.
        r.boats[1].skill = 1.05f;
        r.boats[0].place(-8, -6, 0.87f);
        r.boats[1].place(8, -6, 0.87f);
        return r;
    }

    /** Points all boats to one side of the wind, in degrees. */
    private static void turned(Race r, float to) {
        for (Boat b : r.boats) b.place(b.x, b.y, (float) Math.toRadians(to));
    }

    /** Whether a lesson went well once the player is through the gate. */
    public static boolean well(int n, Race r) {
        switch (n) {
            case CROSS: return r.lost[0][Race.FOULS] == 0;
            case START: return r.lost[0][Race.START] < 5.0f;
            default: return r.place[0] == 1;
        }
    }

    /** Whether the player did what the lesson is about, by the seconds the race has booked. */
    public static boolean used(int n, Race r) {
        float[] me = r.lost[0];
        switch (n) {
            case ZIGZAG: return me[Race.TURNS] < 6;
            case DARK: return me[Race.WATER] < -4;
            case PALE: return me[Race.WATER] < 3;
            case CHOOSE: return me[Race.WATER] < -3;
            case TRAIL: return me[Race.BLOCKED] < 1.5f;
            case BLOCK: return r.lost[1][Race.BLOCKED] > 1.5f;
            case CURRENT: return me[Race.CURRENT] < -1.5f;
            case SHIFT: return me[Race.WAY] < -3;
            case START: return me[Race.START] < 3;
            default: return true;
        }
    }

    private static final String[] NEARLY = {
        "You were first. Next time, try fewer turns.", "You were first. The dark water is faster still.", "You were first. Next time, keep out of the pale water.", "You were first. The dark side is faster still.",
        "You were first. Next time, leave the trail sooner.", "You were first. Next time, stay right in front of it.", "", "Good. Next time, be a little closer to the line.", "You were first. The striped water is faster still.", "You were first. Next time, turn when the wind turns."};

    /** The turtle's word at the end. It praises the idea only when the idea was used. */
    public static String verdict(int n, Race r, boolean well) {
        if (well) return used(n, r) ? WELL[n] : NEARLY[n];
        if (n == CROSS && r.place[0] == 0) return "Try again. Sail to the gate.";
        return ILL[n];
    }

    /** The sailor in the turtle's head: it knows the way. */
    public static Rival guide(int n, Race r) {
        float s = r.boats[0].skill;
        Rival g = new Rival(r.boats[0], 0.95f, false, 9);
        r.boats[0].skill = s;
        // Away from the trail at once, and long enough to stay away.
        if (n == TRAIL) g.legs = new float[]{-34};
        // One long side, one turn.
        if (n == ZIGZAG) g.legs = new float[]{50};
        if (n == CHOOSE) g.legs = new float[]{-51};
        return g;
    }
}
