package hoop.sim;

import hoop.M;

/** One player: where they are, what they are doing, and what they want to do next. */
public final class Man {
    public static final int FREE = 0, SHOOT = 1, LAYUP = 2, DUNK = 3, FAKE = 4, JUMP = 5, REACH = 6, STUMBLE = 7, LAND = 8, CATCH = 9, THROW = 10;
    public final int team, id;
    /** What they are good at, all about 1. */
    public float pace = 1, touch = 1, spring = 1, size = 1, hands = 1;
    /** Seconds before they see what others do, and how unsteady their timing is. */
    public float lag = .24f, shaky = .045f;
    /** How much they like far shots, driving, faking, passing, leaving the floor to block, going for the ball; 0..1. */
    public float far = .5f, drive = .5f, trick = .3f, share = .5f, jumpy = .5f, thief = .3f, sag = .4f;

    public float x, z, y, vx, vz;
    /** Speed upwards. */
    public float vz0;
    /** The way they face: 0 to the hoop end, growing to the right. */
    public float face;
    public int state;
    public float t;
    /** Wishes: a direction with a length of up to 1, and the buttons. */
    public float mx, mz;
    public boolean hold;
    /** Set for one step. */
    public boolean press, letGo, steal, pass;
    public Man passTo;
    /** The hand the ball is in: 1 right, -1 left, and where it is going while it changes. */
    public float side = 1, sideTo = 1;
    public float beat;
    /** For a shot: when it should be let go, how much room there was, how wide the good moment is. */
    public float ideal, open, window, let = -1;
    public Court.Sheet from;
    public float takeX, takeZ;
    public boolean finish;
    /** Who they guard, or who guards them. */
    public Man mark;
    public float lookX, lookZ;
    /** Seconds since things happened to them, for telling why a basket was scored. */
    public float sinceFake = 9, sinceCross = 9, sinceCatch = 9, sinceBoard = 9, sinceBeaten = 9, sinceFooled = 9, sinceSteal = 9;
    /** How long they have had the ball. */
    public float had;
    public float tired;
    /** How long this player still guards the ball after somebody reached for it. */
    public float wary, sinceReached = 9;
    /** How far they trust that a raised ball will be thrown. */
    public float trust = 1;
    /** Their old places, for others to react late to. */
    final float[] pastX = new float[128], pastZ = new float[128];
    final int[] pastS = new int[128];
    public final Brain brain = new Brain(this);
    public boolean person;

    public Man(int team, int id) {
        this.team = team;
        this.id = id;
    }

    public float speed() { return M.len(vx, vz); }
    public float reach() { return 2.32f * size; }
    void go(int s) { state = s; t = 0; }
    public boolean busy() { return state != FREE; }
    public boolean inAir() { return y > .02f; }
    public float dx() { return M.sin(face); }
    public float dz() { return -M.cos(face); }
    public boolean raising() { return state == SHOOT || state == LAYUP || state == DUNK || state == FAKE; }
}
