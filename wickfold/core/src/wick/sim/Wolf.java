package wick.sim;

/** Waits in its den, goes for whoever strays, and cannot stand a dog. */
public final class Wolf {
    public static final int DEN = 0, STALK = 1, DASH = 2, DRAG = 3, FLEE = 4;
    public final float denX, denY;
    public float x, y, vx, vy, wait = 4;
    public int state;
    public Beast prey;

    Wolf(float x, float y) {
        denX = this.x = x;
        denY = this.y = y;
    }

    public float speed() { return (float) Math.sqrt(vx * vx + vy * vy); }
}
