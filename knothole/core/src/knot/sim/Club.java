package knot.sim;

/** The four clubs. Full power sends the ball about its reach on level ground in still air. */
public final class Club {
    public static final int WOOD = 0, IRON = 1, WEDGE = 2, PUTTER = 3, COUNT = 4;
    /** Fastest ball, climb in radians, backspin in radians a second. */
    private static final float[] SPEED = {61, 45.5f, 31.5f, 6.6f}, CLIMB = {0.235f, 0.40f, 0.72f, 0}, SPIN = {330, 620, 830, 0};
    /** Carry at full power in metres (roll, for the putter). */
    public static final float[] REACH = {195, 130, 70, 27};
    private Club() {}

    /** What a lie does to a full swing: rough grabs a little, sand a lot. */
    public static float lie(Hole h, float x, float z, int club) {
        float[] g = new float[3];
        h.ground(x, z, g);
        int on = h.surface(x, z, g[0], (float) Math.hypot(g[1], g[2]));
        if (on == Hole.SAND) return club == PUTTER ? 0.4f : club == WEDGE ? 0.86f : 0.62f;
        if (on == Hole.ROUGH) return club == PUTTER ? 0.8f : club == WEDGE ? 0.95f : 0.84f;
        return 1;
    }

    /** Hits the ball. Power runs from 0 to 1 and is close to a share of the reach. */
    public static void hit(Ball b, int club, float dir, float power, float lie, float strength) {
        power = Math.max(0.02f, power);
        float v;
        if (club == PUTTER) v = SPEED[club] * (float) Math.sqrt(power) * lie;
        else v = SPEED[club] * (float) Math.pow(power, club == WOOD ? 0.66 : club == IRON ? 0.60 : 0.54) * (float) Math.sqrt(lie) * strength;
        // Less gravity and air would send it far out of the picture, so it leaves slower there.
        float thin = b.hole.gravity < 9 ? 0.70f : 1;
        v *= club == PUTTER ? (float) Math.sqrt(b.hole.gravity / 9.81f) : thin;
        b.strike(dir, v, CLIMB[club], SPIN[club] * (lie < 0.9f ? 0.55f : 1) * (0.35f + 0.65f * (float) Math.sqrt(power)));
    }
}
