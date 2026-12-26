package wax.game;

import java.util.ArrayList;
import wax.sim.Course;
import wax.sim.Course.Gate;
import wax.sim.Course.Island;
import wax.sim.Race;
import wax.sim.Wind;

/** The 36 races on six seas. Each sea brings one new thing to read off the water. */
public final class Journey {
    private Journey() { }

    public static final int SEAS = 6, EACH = 6, RACES = SEAS * EACH;
    public static final String[] NAMES = {"Lantern Bay", "Turtle Stones", "Market Roads", "River Mouth", "Crane Strait", "Long Swell"};

    /** Rivals, their wits, wind, swing in degrees, gusts and their strength for each race. */
    private static final float[][] T = {
        // Lantern Bay: gusts.
        {1, -1.00f, 6.0f, 3, 5, 0.40f}, {1, -0.60f, 6.4f, 3, 6, 0.45f}, {2, -0.10f, 6.6f, 4, 7, 0.50f}, {2, 0.12f, 6.8f, 5, 7, 0.55f}, {3, 0.26f, 7.0f, 5, 8, 0.55f}, {3, 0.34f, 7.2f, 6, 8, 0.60f},
        // Turtle Stones: islands and their lee.
        {2, 0.17f, 6.8f, 4, 5, 0.40f}, {3, 0.36f, 7.0f, 4, 6, 0.45f}, {3, 0.40f, 7.0f, 6, 6, 0.50f}, {3, 0.21f, 7.2f, 6, 7, 0.50f}, {4, 0.22f, 7.4f, 6, 7, 0.55f}, {4, 0.40f, 7.4f, 7, 8, 0.55f},
        // Market Roads: crowded water, right of way, running starts.
        {4, 0.42f, 7.0f, 5, 6, 0.45f}, {4, 0.42f, 7.2f, 5, 7, 0.45f}, {5, 0.42f, 7.2f, 6, 7, 0.50f}, {5, 0.28f, 7.4f, 6, 7, 0.50f}, {5, 0.42f, 7.6f, 7, 8, 0.50f}, {5, 0.42f, 7.6f, 7, 8, 0.55f},
        // River Mouth: the tide.
        {3, 0.50f, 7.0f, 5, 6, 0.40f}, {3, 0.33f, 7.0f, 5, 6, 0.45f}, {4, 0.34f, 7.2f, 6, 7, 0.45f}, {4, 0.35f, 7.4f, 7, 7, 0.50f}, {4, 0.36f, 7.4f, 7, 7, 0.50f}, {5, 0.50f, 7.6f, 7, 8, 0.55f},
        // Crane Strait: the wind swings.
        {3, 0.50f, 7.0f, 15, 5, 0.45f}, {4, 0.44f, 7.2f, 11, 6, 0.45f}, {4, 0.44f, 7.4f, 18, 6, 0.50f}, {4, 0.44f, 7.4f, 17, 7, 0.50f}, {5, 0.44f, 7.6f, 20, 7, 0.55f}, {5, 0.44f, 7.8f, 20, 8, 0.60f},
        // Long Swell: waves to ride.
        {3, 0.50f, 7.4f, 6, 6, 0.40f}, {4, 0.44f, 7.5f, 7, 6, 0.45f}, {4, 0.44f, 7.6f, 9, 7, 0.45f}, {5, 0.44f, 7.7f, 10, 7, 0.50f}, {5, 0.44f, 7.9f, 12, 8, 0.50f}, {5, 0.44f, 8.2f, 14, 8, 0.55f}};

    /** Which way the wind's patches fall on each course. */
    private static final int[] SEED = {
        617, 109, 222, 944, 425, 1705, 2147, 1833, 1283, 1214, 1082, 1471,
        3341, 6143, 4949, 3902, 1380, 2149, 1322, 797, 2274, 2177, 2085, 1611,
        2121, 3715, 2952, 4808, 1130, 2132, 1476, 1439, 1333, 1764, 1032, 2265};

    /** How well the best rival's sail is set; the player's is 1. Found with the test sailors of Season. */
    private static final float[] PACE = {
        0.400f, 0.420f, 0.816f, 0.730f, 0.816f, 0.744f, 0.840f, 0.930f, 0.930f, 0.930f, 1.020f, 1.020f,
        0.930f, 1.020f, 0.930f, 1.020f, 0.930f, 1.020f, 1.020f, 0.930f, 0.840f, 1.020f, 0.980f, 0.970f,
        1.020f, 0.930f, 0.960f, 0.930f, 0.840f, 1.020f, 0.840f, 1.020f, 0.930f, 1.020f, 1.020f, 1.020f};

    private static Gate g(float x, float y, float half) { return new Gate(x, y, half, 0); }
    private static Gate g(float x, float y, float half, float turn) { return new Gate(x, y, half, turn); }

    /** Up and down: laps of a gate at the top and one at the bottom, the last leg to the finish. */
    private static Gate[] laps(float height, int laps, float drift, float half) {
        ArrayList<Gate> l = new ArrayList<Gate>();
        for (int i = 0; i < laps; i++) {
            l.add(g(drift * (i % 2 == 0 ? 1 : -1), height, half));
            l.add(g(-drift * (i % 2 == 0 ? 1 : -1) * 0.7f, i == laps - 1 ? 2 : 12, half + (i == laps - 1 ? 2 : 0)));
        }
        return l.toArray(new Gate[0]);
    }

    private static Gate[] gates(int race) {
        switch (race) {
            // The first race never needs a tack; the second is one short climb; then come the turns.
            case 0: return new Gate[]{g(46, 34, 9, -40), g(-22, 44, 9, 75), g(10, -12, 10)};
            case 1: return new Gate[]{g(0, 84, 12), g(14, 2, 11)};
            case 2: return laps(104, 1, 14, 11);
            case 3: return new Gate[]{g(-10, 100, 11), g(48, 56, 9, -60), g(-6, 0, 11)};
            case 4: return laps(118, 1, -22, 10);
            case 5: return laps(92, 2, 14, 10);
            case 6: return new Gate[]{g(0, 104, 12), g(0, 0, 12)};
            case 7: return new Gate[]{g(-26, 96, 10), g(34, 70, 9, -50), g(0, 0, 11)};
            case 8: return laps(122, 1, 24, 10);
            case 9: return laps(112, 2, -28, 10);
            case 10: return new Gate[]{g(30, 110, 10), g(-46, 64, 9, 60), g(30, 24, 9), g(0, 112, 11), g(0, 2, 11)};
            case 11: return laps(112, 2, 24, 9);
            case 12: return laps(104, 1, 0, 14);
            case 13: return laps(90, 2, 14, 12);
            case 14: return new Gate[]{g(0, 112, 12), g(50, 62, 10, -60), g(-4, 12, 12), g(-10, 110, 12), g(0, 2, 13)};
            case 15: return laps(110, 2, -20, 11);
            case 16: return new Gate[]{g(-24, 104, 11), g(30, 16, 10), g(24, 112, 10), g(-46, 60, 9, 60), g(0, 2, 12)};
            case 17: return laps(120, 2, 26, 10);
            case 18: return laps(110, 1, 0, 11);
            case 19: return laps(92, 2, -22, 11);
            case 20: return laps(96, 2, 20, 10);
            case 21: return new Gate[]{g(28, 112, 10), g(-46, 70, 9, 60), g(20, 10, 10), g(-20, 112, 10), g(0, 2, 11)};
            case 22: return laps(116, 2, -26, 10);
            case 23: return laps(124, 2, 28, 9);
            case 24: return laps(120, 1, 0, 11);
            case 25: return new Gate[]{g(-26, 110, 10), g(44, 70, 9, -55), g(-16, 14, 10), g(20, 114, 10), g(0, 2, 11)};
            case 26: return new Gate[]{g(-14, 122, 10), g(52, 66, 9, -60), g(-10, 10, 10), g(14, 122, 10), g(0, 2, 11)};
            case 27: return laps(118, 2, 22, 10);
            case 28: return laps(128, 2, -24, 9);
            case 29: return laps(110, 3, 24, 9);
            case 30: return laps(120, 1, 16, 11);
            case 31: return laps(108, 2, 16, 10);
            case 32: return new Gate[]{g(20, 122, 10), g(-50, 74, 9, 60), g(24, 10, 10), g(-20, 126, 10), g(0, 2, 11)};
            case 33: return laps(124, 2, -26, 10);
            case 34: return laps(132, 2, 28, 9);
            default: return laps(118, 3, 26, 9);
        }
    }

    private static Island[] islands(int race) {
        switch (race) {
            case 6: return new Island[]{new Island(2, 54, 8)};
            case 7: return new Island[]{new Island(-20, 52, 7), new Island(18, 38, 6)};
            case 8: return new Island[]{new Island(0, 62, 9), new Island(-36, 88, 6), new Island(38, 40, 6)};
            case 9: return new Island[]{new Island(-8, 50, 7), new Island(30, 62, 6)};
            case 10: return new Island[]{new Island(0, 72, 8), new Island(38, 66, 5.5f), new Island(-20, 34, 5.5f)};
            case 11: return new Island[]{new Island(-26, 60, 7), new Island(8, 78, 6), new Island(26, 40, 7), new Island(-4, 34, 4.5f)};
            case 13: return new Island[]{new Island(4, 46, 5.5f)};
            case 14: return new Island[]{new Island(4, 62, 7), new Island(24, 90, 5)};
            case 15: return new Island[]{new Island(-4, 56, 7)};
            case 17: return new Island[]{new Island(0, 64, 8), new Island(-34, 40, 5)};
            case 22: return new Island[]{new Island(-4, 60, 7)};
            case 21: return new Island[]{new Island(4, 60, 6)};
            case 23: return new Island[]{new Island(-30, 64, 6.5f), new Island(32, 70, 6)};
            case 28: return new Island[]{new Island(0, 66, 8)};
            case 34: return new Island[]{new Island(-24, 74, 7), new Island(26, 52, 6)};
            default: return new Island[0];
        }
    }

    /** The first races forgive much: how widely a finger may miss the gate, and seconds until the sailor steers alone. */
    public static float reach(int race) { return race >= 6 ? 0.14f : new float[]{0.62f, 0.85f, 0.70f, 0.50f, 0.30f, 0.18f}[race]; }
    public static float patience(int race) { return race >= 6 ? 1e9f : new float[]{1.0f, 1.0f, 1e9f, 1e9f, 1e9f, 1e9f}[race]; }

    public static int sea(int race) { return race / EACH; }
    public static int rivals(int race) { return (int) T[race][0]; }

    /** ease: 0 gentle, 1 even, 2 sharp. */
    public static Race make(int race, int ease) {
        float[] t = T[race];
        Course c = new Course(race == 0 ? 11 : 13 + t[0], gates(race), islands(race), race < 2 ? 58 : race >= 24 ? 74 : 66);
        int sea = sea(race);
        if (sea == 3) {
            boolean up = race % 2 == 0;
            c.tide = (up ? 1 : -1) * (1.0f + 0.08f * (race - 18));
            c.tideX = race == 18 ? 30 : race == 21 ? 34 : race % 3 == 0 ? 0 : race % 3 == 1 ? -30 : 28;
            c.tideHalf = race % 3 == 0 && race < 20 && race != 18 ? 20 : 26;
        }
        if (sea == 5) c.swell = 0.36f + 0.03f * (race - 30);
        Wind w = new Wind(t[2], t[3], 26 + race % 5 * 5, t[4] > 5 ? 6 : 4, t[5], c, SEED[race]);
        float[] wits = new float[(int) t[0]];
        for (int i = 0; i < wits.length; i++) {
            float v = t[1] - i * 0.09f + (ease - 1) * 0.16f;
            wits[i] = Math.max(-1, Math.min(1.08f, v));
        }
        Race r = new Race(c, w, wits, race < 9 ? 0 : sea < 3 ? 1 : 2, sea >= 2 && race % 6 != 0 || race == 12, sea >= 2);
        for (int i = 0; i < wits.length; i++) r.boats[i + 1].skill = PACE[race] - i * 0.018f + (ease - 1) * 0.05f;
        return r;
    }
}
