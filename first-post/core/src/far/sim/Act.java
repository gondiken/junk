package far.sim;

/** Something a player does with the ball or the body at one moment, so that the body can prepare for it and carry on after it. */
public final class Act {
    /** NUDGE is a touch while running with the ball; TRAP takes a pass on the foot, CHEST higher up. */
    public static final int KICK = 1, HEAD = 2, TRAP = 3, NUDGE = 4, CHEST = 5, BLOCK = 6, SLIDE = 7, DIVE = 8, CATCH = 9;
    /** The ball strikes the frame of the goal; nobody's doing. */
    public static final int POST = 10;
    /** Which player, what, at which step. */
    public int man, kind, at;
    /** Where the ball is met, which way it leaves (a unit direction on the ground), how hard (0..1), and the foot: 1 right, -1 left, 0 either. */
    public float x, y, z, dx, dz, power;
    public int side;
    /** For a kick: how it is done; null for the plain way, straight ahead off the laces. */
    public Touch touch;
    /** From this step on nobody means to do it any more: the ball has gone somewhere else first. */
    public int off = Integer.MAX_VALUE;

    public Act(int man, int kind, int at, float x, float y, float z, float dx, float dz, float power, int side) {
        this.man = man; this.kind = kind; this.at = at; this.x = x; this.y = y; this.z = z; this.dx = dx; this.dz = dz; this.power = power; this.side = side;
    }
}
