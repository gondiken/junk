package gh.sim;

/** A throw as it is aimed: the point it should come to rest on (or run through, when it is harder), and which way it curls. */
public final class Shot {
    public float x, reach = Ice.TEE;
    /** -1 bends to the left, 1 to the right. */
    public int curl = 1;

    public Shot() { }
    public Shot(float x, float reach, int curl) { this.x = x; this.reach = reach; this.curl = curl; }
    public Shot copy() { return new Shot(x, reach, curl); }
}
