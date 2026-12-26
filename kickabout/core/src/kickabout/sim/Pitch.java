package kickabout.sim;

/** Pitch measurements in world units (about a metre, on a slightly compact pitch). x is length, z is width, y is up. */
public final class Pitch {
    private Pitch() {}
    public static final float HL = 40, HW = 26;
    /** Goal half width, height and depth. */
    public static final float GW = 3.5f, GH = 2.55f, GD = 1.9f;
    public static final float BOX_D = 11.5f, BOX_W = 13.5f, SIX_D = 4.2f, SIX_W = 6.6f, SPOT = 8.2f, CIRCLE = 6.8f;
    public static final float BALL_R = 0.21f, POST_R = 0.09f, GRAVITY = 14f;
}
