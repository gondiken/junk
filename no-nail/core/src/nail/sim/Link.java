package nail.sim;

/** A chain of filings between two poles of one side. */
public final class Link {
    public final Pole a, b; public final int side;
    public int crew, need;
    public float len, taut; public boolean whole, gone;
    /** Where this chain is in the list that filings refer to. */
    public final int id;
    public Link(int id, Pole a, Pole b) { this.id = id; this.a = a; this.b = b; side = a.side; }
    public boolean locked() { return a.locked > 0 && a.who == Who.KEY || b.locked > 0 && b.who == Who.KEY; }
}
