package gh.sim;

/**
 * The sheet and how a stone slides on it. Metres and seconds; z runs from the thrower (0) to the house, x to the right.
 * The slowing grows as the stone slows (rubbing melts less ice), and the sideways pull of its turn is nearly constant in time,
 * so the path bends most near the end. That is how stones were measured to move; the sheet itself is a short one.
 */
public final class Ice {
    public static final float R = 0.185f, TEE = 13, HOUSE = 1.6f, HOG = 7.6f, BACK = TEE + HOUSE, SIDE = 1.95f;
    public static final float[] RINGS = {1.6f, 1.07f, 0.54f, 0.17f};
    /** Slowing at 1 m/s, in m/s2, and the sideways pull. */
    public static final float DRAG = 0.213f, PULL = 0.043f;
    /** What the hardest sweeping takes off each. */
    public static final float SWEEP_DRAG = 0.15f, SWEEP_PULL = 0.38f;
    public static final float BOUNCE = 0.86f, RUB = 0.07f;
    public static final float STEP = 1 / 120f;
    public static final float MAX_REACH = 36;

    private Ice() { }

    /** Speed that carries an unswept stone this far. */
    public static float speed(float reach, float drag) {
        return (float) Math.pow(2.5 * DRAG * drag * Math.max(0.05f, reach), 0.4);
    }

    /** Where it stops. */
    public static float reach(float v, float drag) {
        return (float) (Math.pow(v, 2.5) / (2.5 * DRAG * drag));
    }

    /** How long it takes. */
    public static float time(float v, float drag) {
        return (float) (Math.pow(v, 1.5) / (1.5 * DRAG * drag));
    }
}
