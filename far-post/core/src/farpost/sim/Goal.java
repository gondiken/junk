package farpost.sim;

/** The goal, in metres, at its real size. The goal line is z = 0, the pitch is towards +z, x runs along the line and y is up. */
public final class Goal {
    private Goal() {}
    /** Half width and height, measured to the inside of the frame. */
    public static final float HW = 3.66f, H = 2.44f, POST = 0.06f, DEPTH = 2.1f, ROOF = 0.95f;
    public static final float BALL = 0.11f;
    public static final float BOARDS_Z = -5.2f, BOARDS_H = 0.95f;
    /** The tall netting behind the goal that keeps balls in the ground. */
    public static final float CATCH_Z = -5.65f, CATCH_H = 7.5f;

    /** How far behind the line the back net hangs at this height. */
    public static float back(float y) { return DEPTH + (ROOF - DEPTH) * Math.max(0, Math.min(1, y / H)); }
}
