package fish.sim;

/** One angler's rod, line and lure, worked by a finger or by a rival. */
public final class Tackle {
    public static final int READY = 0, FLYING = 1, WATER = 2, BITE = 3, FIGHT = 4, LANDING = 5, BROKEN = 6, SITTING = 7;
    /** How far the finger goes from where it came down until the rod gives all it has. */
    public static final float REACH = 2.3f;

    public final int who;
    public int state = READY;
    public float t;
    public float seatX, seatY = -0.55f;
    /** How far out the rod points: dir when it reaches over the open water, the other way when the fish is behind the boat. */
    public float side = 1;
    float wantSide = 1;
    /** Where the open water lies: 1 right, -1 left. */
    public float dir = 1;
    static final float BACK = -0.6f;
    public int lure;
    public float x, y, vx, vy;
    /** How much the lure is stirring the water, 0..1. */
    public float stir;
    /** The finger, from where it came down: -1..1 to the side, -1 (up) .. 1 (down). */
    public boolean held;
    public float px, py;
    /** The rod: tip, pull as felt (1 is what the line stands), wear 0..1 (breaks at 1), and how far it leans. */
    public float tipX, tipY, freeX, freeY, tension, strain, lean, lift;
    /** How far the rod is drawn back: 1 behind the head, 0 at rest, below 0 thrown forward. */
    public float swing;
    /** A cast: first the rod goes back, then forward, and only then the lure flies. */
    boolean back, thrown = true;
    float aimX;
    float queueX, queueY, slack;
    /** How the finger moved just now, for swipes, and how long until a new one counts. */
    float swX, swY, goX, goY, stroke, wayX, wayY, calm = 9;
    /** This touch has made its stroke; the finger lifted before it had made one. */
    boolean used, flick;
    /** Seconds since a stroke went sideways, neither right nor wrong yet; below 0 when none did. */
    float doubt = -1;
    /** Wear still to come from a miss; what the line rubbed on, see why; fish turned one after the other. */
    float due;
    int rub;

    public int rub() { return rub; }

    public int streak, missed, turned;
    /** The rod follows a swipe a long way over, and comes back. */
    float sweepX, sweepY;
    /** Of the misses, those the wrong way; lines worn through, and lines cut or lures taken. */
    public int wrongs, snaps, cuts;
    /** Strong runs stopped in open water, where they could have gone on, and runs that ended among weeds or roots. */
    public int forced, tangled;
    /** Strong runs rightly stopped short of weeds or roots. */
    public int stopped;
    /** The last turn came before the bolt; the last miss was a swipe the wrong way, not a late one. */
    public boolean quick, wrong;
    public Fish fish;
    public Fish[] train = new Fish[2];
    public int trains;
    public int lures = 3;
    /** Bites missed in a row. Each one makes the next fish hold on a little longer, so a slow hand gets there. */
    public int late;
    /** Power of the rod, strength of the line. */
    public float power = 1, line = 1;
    public float weight;
    /** What broke the last line: 0 pulled too hard, 1 roots, 2 a crab, 3 the ice. */
    public int why;

    Tackle(int who) { this.who = who; }

    /** Only sits there with a line in the water, for the map. */
    public void sit() { go(SITTING); }

    /** The way the angler faces, -1..1; around 0 in the middle of turning on the seat. */
    public float face() { return dir * U.clamp((side * dir - 0.5f * (1 + BACK)) / (0.5f * (1 - BACK)), -1, 1); }

    public void wantSide(float x) {
        float ahead = (x - seatX) * dir;
        if (ahead < -0.25f) wantSide = BACK * dir;
        else if (ahead > 0.05f) wantSide = dir;
    }

    void go(int s) {
        state = s;
        t = 0;
    }

    public void press() {
        // A finger put down anew starts a stroke of its own.
        swX = swY = goX = goY = stroke = 0;
        used = flick = false;
        doubt = -1;
        held = true;
        px = py = 0;
    }

    public void release() {
        if (held && !used) flick = true;
        held = false;
        px = py = 0;
    }

    /** The finger moved, in units of the water. */
    public void drag(float dx, float dy) {
        swX += dx;
        swY += dy;
        goX += dx;
        goY += dy;
        px += dx / REACH;
        py += dy / REACH;
        // Past full reach the starting point comes along, so that turning back counts at once.
        float l = U.len(px, py);
        if (l > 1) { px /= l; py /= l; }
        if (state == WATER || state == BITE) {
            queueX += dx * 0.8f;
            queueY += dy;
        }
    }

    /** The pull the finger asks for, 0..1; a finger below its starting point gives line. */
    public float pull() { return py > 0 ? U.abs(px) * U.sat(1 - py * 1.4f) : U.len(px, py); }

    public boolean busy() { return state == FIGHT || state == LANDING; }
}
