package tide.sim;

/** Something in the air: a bubble, a water jet, a pebble, venom or ink. */
public final class Shot {
    public static final int BUBBLE = 0, JET = 1, PEBBLE = 2, VENOM = 3, INK = 4, DART = 5;
    public int type;
    public Unit from, to;
    public float x0, z0, x1, z1, t, time, damage;
}
