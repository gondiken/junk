package nail.sim;

/** Something that holds iron filings: a captain, a tack, a tin of pins or a nest of rust. */
public final class Pole {
    public static final int CAPTAIN = 0, TACK = 1, TIN = 2, NEST = 3, SMALL = 4, LUMP = 5, COIN = 6, MAGNET = 7, HOPPER = 8;
    public static final int IRON = 0, RUST = 1, NOBODY = 2;
    public final int id, kind, who;
    public int side;
    public float x, y, vx, vy;
    /** Which way it faces, and how far it has turned from upright. */
    public float face, turn;
    /** The way still to go. */
    public final float[] px = new float[160], py = new float[160];
    public int path, at;
    /** Filings around it, and those it has lent to chains. */
    public int count, lent;
    /** 0 to 1: rust creeping over a bare captain, or a bare rusty one breaking. */
    public float cover;
    public float health = 1, make, held;
    /** Seconds left of a trick, of being stunned, of being locked, of a leap; what is about to happen. */
    public float trick, stun, locked, leap, ready;
    public float lx, ly, lx0, ly0;
    public boolean gone, fixed;
    /** How big a wave a nest gathers, how fast it makes flakes, where it sends them. */
    public int wave = 10; public float pace = 1.7f; public int goal = -1;
    /** Set by the level: can't be taken by rust; can't be broken; slips away instead of being won over or broken. */
    public boolean steady, dear, shy;
    /** A nest that rolls about. */
    public boolean roams;
    public boolean linked;
    /** A strengthened tin or tack; how much has been added by what the captain has learnt. */
    public int grown; public float reachMore, speedMore = 1; public int holdMore; public float bump;
    // What the mind of a rusty captain is busy with.
    public float think, wait; public int plan; public int mark = -1;
    public Pole(int id, int kind, int who, int side, float x, float y) { this.id = id; this.kind = kind; this.who = who; this.side = side; this.x = x; this.y = y; }
    public boolean captain() { return kind == CAPTAIN; }
    public float reach() { return kind == CAPTAIN ? Who.REACH[who] + reachMore : 3.5f + reachMore; }
    public int hold() { return kind == CAPTAIN ? Who.HOLD[who] + holdMore : kind == TIN ? grown > 0 ? 60 : 36 : kind == NEST ? 48 : kind == MAGNET ? 26 : 0; }
    public void stop() { path = at = 0; vx = vy = 0; }
    public void go(float tx, float ty) { px[0] = tx; py[0] = ty; path = 1; at = 0; }
    public void add(float tx, float ty) { if (path < px.length) { px[path] = tx; py[path] = ty; path++; } else { px[path - 1] = tx; py[path - 1] = ty; } }
    public boolean busy() { return at < path; }
}
