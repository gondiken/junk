package dive.game;

import dive.sim.*;

/** The forty dives: eight pots with five each, the last of every five against a rival. Something new begins in most of them. */
public final class Level {
    public static final int PLACES = 8, EACH = 5, COUNT = PLACES * EACH;

    public final Spot spot = new Spot();
    public int number, place, goal;
    /** The rival: who, hat, cloth, band, how unsteady (seconds) and how bold (which part of what is possible). */
    public boolean contest;
    public int who, hat, wrap, band;
    public float unsteady, bold;
    public float whirl = 1;

    private static final float[][] HOOPS = new float[0][];

    private Level(int n) {
        number = n;
        place = n / EACH;
        Spot s = spot;
        // The judges' eye sharpens from place to place.
        s.perfect = 0.25f - place * 0.013f;
        s.clean = 0.68f - place * 0.038f;
        s.rough = 1.12f - place * 0.045f;
        s.starts = place < 2 ? 1 : place < 4 ? 3 : 7;
        s.twist = place >= 3;
        s.path = 1;
        s.mirror = 1;
    }

    private Level high(float h) { spot.high = h; return this; }
    private Level goal(int g) { goal = g; return this; }
    private Level ring(float x, float r) { spot.ringX = x; spot.ringR = r; return this; }
    private Level swims(float far, float pace) { spot.ringGo = far; spot.ringPace = pace; return this; }
    private Level gold() { spot.gold = true; return this; }
    private Level plank() { spot.plank = true; return this; }
    private Level swell(float a) { spot.swell = a; return this; }
    private Level swing(float a) { spot.swing = a; return this; }
    private Level wind(float a) { spot.wind = a; return this; }
    private Level rocks(float x, float y) { spot.rockX = x; spot.rockY = y; return this; }
    private Level partner(int halves) { spot.partner = halves; return this; }
    private Level dim(float path, float mirror) { spot.path = path; spot.mirror = mirror; return this; }
    private Level gulls(float... yv) {
        spot.gullY = new float[yv.length / 2];
        spot.gullV = new float[yv.length / 2];
        for (int i = 0; i < spot.gullY.length; i++) {
            spot.gullY[i] = yv[i * 2];
            spot.gullV[i] = yv[i * 2 + 1];
        }
        return this;
    }

    /** Hoops on the path of a leap of this strength, at these heights. */
    private Level hoops(float power, float r, float... heights) {
        Dive d = new Dive(spot);
        d.power = power;
        float vx = d.leapX(power), vy = d.leapY(power), x0 = d.x + 0.05f, y0 = d.y + 0.25f;
        spot.hoopX = new float[heights.length];
        spot.hoopY = heights;
        spot.hoopR = new float[heights.length];
        for (int i = 0; i < heights.length; i++) {
            float t = (vy + (float) Math.sqrt(vy * vy + 2 * Dive.G * (y0 - heights[i]))) / Dive.G;
            spot.hoopX[i] = x0 + vx * t + 0.5f * spot.wind * t * t;
            spot.hoopR[i] = r;
        }
        return this;
    }

    private Level against(int who, int hat, int wrap, int band, float unsteady, float bold) {
        contest = true;
        this.who = who;
        this.hat = hat;
        this.wrap = wrap;
        this.band = band;
        this.unsteady = unsteady;
        this.bold = bold;
        return this;
    }

    // Who dives against you, by dive.gfx.Figure's numbers.
    private static final int YOUTH = 0, GIRL = 1, BEARD = 2, OLD = 3, SATYR = 4, TRITON = 5, KING = 6, GOD = 7;

    public static Level of(int n) {
        Level l = new Level(n);
        switch (n) {
            // The rock: jump, curl up, the wreath, a higher rock.
            case 0: return l.high(3).goal(20);
            case 1: return l.high(3.6f).goal(50);
            case 2: return l.high(3.6f).ring(2.1f, 0.62f).goal(80);
            case 3: return l.high(5).goal(65);
            case 4: return l.high(4.2f).against(YOUTH, 0, 5, 0xFF3F5A5E, 0.13f, 0.5f);
            // The harbour: a springy plank, hoops, a rolling sea, a dolphin with the wreath.
            case 5: return l.high(3.4f).plank().goal(60);
            case 6: return l.high(4.4f).hoops(0.62f, 0.50f, 2.7f).goal(95);
            case 7: return l.high(4.2f).swell(0.42f).goal(60);
            case 8: return l.high(4.4f).ring(2.2f, 0.62f).swims(0.75f, 1.0f).goal(80);
            case 9: return l.high(4.6f).plank().against(OLD, 3, 3, 0, 0.13f, 0.6f);
            // The temple on the cliff: backwards, rocks below, two hoops.
            case 10: return l.high(4.6f).goal(70);
            case 11: return l.high(5.4f).rocks(1.75f, 0.75f).goal(90);
            case 12: return l.high(6).hoops(0.55f, 0.46f, 4.0f, 1.9f).goal(130);
            case 13: return l.high(7).ring(3.0f, 0.60f).gold().goal(140);
            case 14: return l.high(5.6f).ring(2.5f, 0.6f).against(GIRL, 0, 1, 0, 0.095f, 0.8f);
            // The ship by night: twists, the swinging mast, water that shows less.
            case 15: return l.high(5.2f).goal(80);
            case 16: return l.high(5.6f).swing(0.12f).goal(80);
            case 17: return l.high(6).dim(1, 0.45f).goal(85);
            case 18: return l.high(6).swing(0.11f).ring(2.8f, 0.62f).swims(0.6f, 0.9f).goal(95);
            case 19: return l.high(6).swing(0.09f).against(BEARD, 2, 9, 0, 0.115f, 0.65f);
            // The sea serpent: standing on the hands, gulls, a wild sea.
            case 20: return l.high(5.4f).goal(95);
            case 21: return l.high(5.8f).gulls(3.6f, 1.3f).goal(100);
            case 22: return l.high(6.4f).swell(0.65f).ring(2.6f, 0.62f).goal(130);
            case 23: return l.high(6.4f).swing(0.10f).hoops(0.5f, 0.52f, 3.0f).goal(130);
            case 24: return l.high(6.2f).swell(0.4f).against(TRITON, 8, 7, 0, 0.105f, 0.78f);
            // Corinth: a partner across the water.
            case 25: return l.high(6.4f).partner(3).goal(165);
            case 26: return l.high(6.6f).gulls(4.6f, 1.5f, 2.6f, -1.2f).ring(2.6f, 0.58f).goal(135);
            case 27: return l.high(7).partner(4).swell(0.35f).goal(170);
            case 28: return l.high(7).hoops(0.6f, 0.44f, 5.4f, 3.4f, 1.6f).goal(185);
            case 29: return l.high(6.8f).ring(2.9f, 0.6f).gold().against(SATYR, 4, 10, 0, 0.095f, 0.85f);
            // The tower of the labyrinth, by night: height and wind.
            case 30: return l.high(8).wind(1.1f).goal(130);
            case 31: return l.high(8).wind(-0.9f).rocks(1.5f, 0.9f).goal(100);
            case 32: return l.high(8.4f).dim(0.5f, 0.45f).ring(3.2f, 0.6f).goal(155);
            case 33: return l.high(8.4f).wind(1.0f).hoops(0.4f, 0.46f, 5.6f, 2.6f).gulls(4.1f, 1.4f).goal(185);
            case 34: return l.high(8.2f).wind(0.8f).against(KING, 14, 6, 0, 0.09f, 0.82f);
            // Olympus.
            case 35: return l.high(9).swell(0.5f).gulls(6.2f, 1.5f, 3.4f, -1.4f).goal(130);
            case 36: return l.high(9).partner(5).goal(170);
            case 37: return l.high(9.4f).swing(0.06f).hoops(0.5f, 0.46f, 6.2f, 2.8f).ring(3.0f, 0.6f).goal(160);
            case 38: return l.high(10).wind(0.8f).dim(0.5f, 0.45f).ring(3.6f, 0.62f).swims(0.5f, 0.9f).gold().goal(170);
            default: return l.high(10).swell(0.3f).ring(3.2f, 0.6f).gold().against(GOD, 12, 7, 0, 0.075f, 0.92f);
        }
    }

    // ---- Words ---------------------------------------------------------------------------------------------------------------

    /** Two or three words where something new begins; shown until that dive has been won. */
    public static final String[] WORDS = {null, null, null, null, null, null, "THROUGH THE HOOP", "MIND THE WAVES", null, null, "NEW START", "CLEAR THE ROCKS", null, "GOLD COUNTS DOUBLE", null,
        "SWIPE TO TWIST", null, "DARK WATER", null, null, "ON YOUR HANDS", "MISS THE GULLS", null, null, null, "MATCH YOUR PARTNER", null, null, null, null, "MIND THE WIND", null, null, null, null, null, null, null, null, null};
}
