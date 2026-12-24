package wick.sim;

/** One animal of the flock. */
public final class Beast {
    /** Has met a dog; before that it does not think of going home. */
    boolean stirred;
    /** For how long it has wanted to go home and not got on. */
    float stuck;
    public final Kind kind;
    public final int id;
    public float x, y, vx, vy;
    /** 0 at ease, 1 in panic. */
    public float fear;
    /** Runs blindly for this long. */
    public float bolt;
    float boltX, boltY;
    /** Which way it would dodge, and how it differs from the others. */
    final float side, mood;
    /** Until the next idle idea, and the idea. */
    float idle, idleX, idleY;
    public boolean eating;
    /** The fold it has reached, or -1. */
    public int home = -1;
    public float homeX, homeY, homeFor;
    /** Fell, or was carried off. */
    public boolean lost;
    public float lostFor;
    public int lostTo;
    public static final int GORGE = 1, WOLF = 2;
    /** The wolf that has it. */
    public Wolf held;
    /** Over a wall, 1 to 0. */
    public float hop;
    /** Seconds since it last bleated. */
    public float quiet;
    /** Looks at the dog. */
    public boolean alert;
    public float stamp;
    /** Seconds in which it walks out in front of the fold it stood stuck beside. */
    public float round;
    /** The angry ram: seconds of its charge left, until it charges, and until it has breath again. */
    public float charge, warn, rest;
    /** In a contest: whose dog has moved it, 1 yours, 2 the other's, 3 both. */
    public int by;
    float ax, ay;
    /** Goes along with the one a herder is after. */
    boolean with;

    Beast(Kind kind, int id, float x, float y, float side, float mood) {
        this.kind = kind;
        this.id = id;
        this.x = x;
        this.y = y;
        this.side = side;
        this.mood = mood;
        idle = mood * 3;
        quiet = mood * 6;
    }

    public boolean free() { return home < 0 && !lost; }
    public float speed() { return (float) Math.sqrt(vx * vx + vy * vy); }
}
