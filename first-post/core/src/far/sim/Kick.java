package far.sim;

/** One touch of the ball: where it should end, how far it bends on the way, and whether it is lifted. */
public final class Kick {
    /** Target; ty is only used by shots, which end on the goal line. */
    public float tx, ty, tz;
    /** Sideways bow at the middle of the path, in metres; positive bends to the right of the direction of travel. */
    public float bend;
    public boolean lift, shot;

    public Kick() {}

    public Kick(float tx, float ty, float tz, float bend, boolean lift, boolean shot) {
        this.tx = tx; this.ty = ty; this.tz = tz; this.bend = bend; this.lift = lift; this.shot = shot;
    }

    /** Whole centimetres, so that a saved move plays back exactly as it was played. */
    public Kick snap() {
        tx = Math.round(tx * 100) / 100f; ty = Math.round(ty * 100) / 100f; tz = Math.round(tz * 100) / 100f; bend = Math.round(bend * 100) / 100f;
        return this;
    }

    @Override public String toString() {
        return Math.round(tx * 100) + "," + Math.round(ty * 100) + "," + Math.round(tz * 100) + "," + Math.round(bend * 100) + "," + ((lift ? 1 : 0) + (shot ? 2 : 0));
    }

    public static Kick parse(String s) {
        String[] a = s.split(",");
        int f = Integer.parseInt(a[4]);
        return new Kick(Integer.parseInt(a[0]) / 100f, Integer.parseInt(a[1]) / 100f, Integer.parseInt(a[2]) / 100f, Integer.parseInt(a[3]) / 100f, (f & 1) != 0, (f & 2) != 0);
    }
}
