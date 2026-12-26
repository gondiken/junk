package qc.sim;

/** An intended shot: where it should land, how hard, and any curl. */
public final class Shot {
    public float x, z, pace, curl;
    public boolean slice;

    public void set(float x, float z, float pace, float curl, boolean slice) {
        this.x = x; this.z = z; this.pace = pace; this.curl = curl; this.slice = slice;
    }
}
