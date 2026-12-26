package gh.sim;

/** One stone. side 0 is you, 1 the rival. */
public final class Stone {
    public int side, number;
    public float x, z, vx, vz;
    /** Angle of the handle and how fast it turns; positive is anticlockwise seen from above, which bends the path to the left. */
    public float turn, spin;
    public boolean in = true, moving;
    /** Which way the ice pulls it (-1 left, 1 right, 0 none) and how strongly its glass bites. */
    public float pull = 0, grip = 1;
    /** Seconds since it left the game, for its fading. */
    public float gone;

    public Stone() { }

    public Stone(int side, float x, float z) { this.side = side; this.x = x; this.z = z; }

    public void copy(Stone o) {
        side = o.side; number = o.number; x = o.x; z = o.z; vx = o.vx; vz = o.vz; turn = o.turn; spin = o.spin; in = o.in; moving = o.moving; pull = o.pull; grip = o.grip; gone = o.gone;
    }

    public float speed() { return (float) Math.sqrt(vx * vx + vz * vz); }

    /** Distance of its middle from the middle of the house. */
    public float far() { float d = z - Ice.TEE; return (float) Math.sqrt(x * x + d * d); }

    /** Any part of it over the rings. */
    public boolean biting() { return in && far() < Ice.HOUSE + Ice.R; }
}
