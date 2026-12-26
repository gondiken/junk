package far.sim;

/** The few abilities that equipment changes. */
public final class Boots {
    /** Largest bow as a share of the distance, and shot speed in metres per second. */
    public final float bend, shot;
    public Boots(float bend, float shot) { this.bend = bend; this.shot = shot; }
    public static final Boots PLAIN = new Boots(0.17f, 22.5f);
}
