package dive.sim;

/** Where a dive is made: the tower, the water, and what is in between. Metres; the water lies at height 0, the edge of the tower at 0 across. */
public final class Spot {
    public static final int FRONT = 0, BACK = 1, HANDS = 2;

    public float high = 3;
    /** A springy plank: reaches further up. */
    public boolean plank;
    /** The wreath on the water: its middle and half its width, 0 for none; how far and how fast it swims to and fro. */
    public float ringX, ringR, ringGo, ringPace;
    /** A second small ring of gold inside, worth more. */
    public boolean gold;
    /** Hoops in the air. */
    public float[] hoopX = {}, hoopY = {}, hoopR = {};
    /** Rocks at the foot of the tower: how far out and how high. */
    public float rockX, rockY;
    /** The sea rises and falls by this much. */
    public float swell;
    public float swellPace = 1.5f;
    /** The tower is a mast that swings by so many radians. */
    public float swing;
    public float swingPace = 1.25f;
    /** Pushes sideways. */
    public float wind;
    /** Gulls that cross: height, and pace across. */
    public float[] gullY = {}, gullV = {};
    /** A partner mirrors the dive from across, with this many half turns. */
    public int partner;
    /** Which starts there are, a bit for each. */
    public int starts = 1;
    /** Whether swiping twists. */
    public boolean twist;
    /** How much of the path is painted before the leap, 0 to 1, and how clearly the water shows the landing. */
    public float path = 1, mirror = 1;
    /** How far from straight an entry still counts as perfect, as clean, and as half good, in radians. */
    public float perfect = 0.24f, clean = 0.62f, rough = 1.05f;

    public float sea(float t) { return swell == 0 ? 0 : swell * (float) Math.sin(t * swellPace); }
    public float lean(float t) { return swing == 0 ? 0 : swing * (float) Math.sin(t * swingPace); }
    /** The edge of the tower: a mast turns about its foot. */
    public float edgeX(float t) { return swing == 0 ? 0 : (float) Math.sin(lean(t)) * high; }
    public float edgeY(float t) { return swing == 0 ? high : (float) Math.cos(lean(t)) * high; }
    public float edgeV(float t) { return swing == 0 ? 0 : (float) Math.cos(lean(t)) * high * swing * swingPace * (float) Math.cos(t * swingPace); }
    public float ring(float t) { return ringX + (ringGo == 0 ? 0 : ringGo * (float) Math.sin(t * ringPace)); }

    /** A gull's place: it comes round again and again. */
    public float gullX(int i, float t) {
        float wide = 9, v = gullV[i], u = (t * Math.abs(v) + i * 3.1f) % wide;
        return v > 0 ? u - 2.5f : wide - 2.5f - u;
    }
}
