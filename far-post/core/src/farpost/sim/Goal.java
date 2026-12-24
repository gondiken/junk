package farpost.sim;

/** The goal, in metres. The goal line is z = 0, the pitch is towards +z, x runs along the line and y is up. */
public final class Goal {
    private Goal() {}
    /** Half width and height, measured to the inside of the frame. */
    public static final float HW = 3.2f, H = 2.4f, POST = 0.06f, DEPTH = 1.9f, ROOF = 1.0f;
    public static final float BALL = 0.11f;
    public static final float BOARDS_Z = -5.2f, BOARDS_H = 0.95f;

    /** How far behind the line the back net hangs at this height. */
    public static float back(float y) { return DEPTH + (ROOF - DEPTH) * Math.max(0, Math.min(1, y / H)); }
}
