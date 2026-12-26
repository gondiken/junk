package fish.sim;

/** One fish: where it is, what it wants, how tired it is. */
public final class Fish {
    public static final int ROAM = 0, CURIOUS = 1, LUNGE = 2, MOUTH = 3, FLEE = 4, HOOKED = 5, LANDED = 6, STALK = 7, EATEN = 8;

    public final Kind kind;
    public final int id;
    /** How big it is for its kind. */
    public final float scale;
    public float x, y, vx, vy;
    /** Which side it shows: 1 nose to the right, -1 to the left, between them while it turns. Pitch: nose down is positive. */
    public float face, pitch;
    public float wantFace;
    /** The way a turning fish bows: 1 with the back of the bow up, -1 down. */
    public float bow = 1;
    public int state = ROAM;
    /** Seconds in this state. */
    public float t;
    /** How much it wants the lure, 0..1, and how sure it is about biting, 0..1. */
    public float interest, nerve;
    public int startles;
    /** Whose lure it is after, and whose line it is on: 0 yours, 1 the rival's. */
    public int by;
    /** On the hook: strength left, 0..1, and what it is doing now. */
    public float vigour = 1, effort;
    public char move = 'r';
    public int at;
    public float moveT, moveLong;
    public float runX, runY;
    /** Where a run is about to go, shown before it starts. */
    public boolean coiled;
    /** It only looks that way and will bolt the other; the swipe for this bolt has been given or missed. */
    public boolean feint, answered;
    /** It comes at the rod, so that the line goes slack; a run too strong to stop without wearing the line; and whether that run,
     *  or the last bolt, makes for weeds or roots. */
    public boolean comes, strong, refuge;
    /** Frightened by a fight close by, it keeps to its hiding place. */
    public boolean wary;
    /** Swiped the wrong way during a strong run into cover. */
    public boolean jerked;
    /** Bolts so far, darts left in a row of quick ones, and swipes that this one still takes. */
    public int bolts, darts, stub = 1;
    /** Seconds since it was turned, and since a swipe shook it without turning it. */
    public float turned = 9, shaken = 9;
    /** The tail's swing, for drawing. */
    public float beat, beatPower;
    /** How far open the mouth is, 0..1; how far it has rolled over with tiredness, 0..1. */
    public float gape, roll;
    public boolean airborne, inCover;
    /** Who swallows it now, and where it was before those jaws when they closed. */
    Fish into;
    float offX, offY;
    static final float GULP = 0.65f;
    /** Following the one that is hooked, on the same line. */
    public int train;
    /** Aboard: which of the wanted ones it is, counted from 0 along the top; -1 when it was not asked for. */
    public int place = -1;
    float homeX, homeY;
    /** Seconds since its last turn. */
    private float rest = 1;

    Fish(int id, Kind kind, float scale, float x, float y) {
        this.id = id;
        this.kind = kind;
        this.scale = scale;
        this.x = homeX = x;
        this.y = homeY = y;
        face = wantFace = U.hash(id * 7 + 3) < 0.5f ? 1 : -1;
        beat = U.hash(id) * 6;
    }

    public float size() { return kind.size * scale; }
    public float power() { return kind.power * (0.5f + 0.5f * scale); }
    /** Weight as shown on scales, in the kilos of this small world: whole tenths, so that what is shown adds up. */
    public float weight() { return Math.max(1, Math.round(size() * size() * size() * 8)) / 10f; }
    /** How far it has gone down a pike's throat: 0..1, or -1 when it is not on its way. */
    public float swallowed() { return state == EATEN && into != null && t < GULP ? t / GULP : -1; }

    public boolean free() { return state <= FLEE && state != MOUTH || state == STALK; }
    public float noseX() { return x + face * U.cos(pitch) * size() * 0.45f; }
    public float noseY() { return y + U.sin(pitch) * size() * 0.45f; }

    void go(int s) {
        state = s;
        t = 0;
    }

    /** Points the nose along a direction, at most so steep. A turn once begun is finished before the next. */
    void look(float dx, float dy, float steep, float rate, float dt) {
        rest = U.abs(face) > 0.97f ? rest + dt : 0;
        float way = dx > 0 ? 1 : -1;
        if (rest > 0.35f && U.abs(dx) > 0.15f * U.abs(dy) + 0.02f && way != wantFace) {
            wantFace = way;
            rest = 0;
        }
        float p = U.clamp(U.atan2(dy, U.abs(dx) + 0.001f), -steep, steep);
        pitch += U.clamp((p - pitch) * U.ease(rate, dt), -7 * dt, 7 * dt);
        turnFace(rate, dt);
    }

    void turnFace(float rate, float dt) {
        // Which way it bows is settled when a turn begins and stays so until it is through.
        if (U.abs(face) > 0.97f) bow = pitch > 0.06f ? -1 : 1;
        float s = U.clamp(rate, 3.2f, 7.5f) * dt;
        face = face < wantFace ? Math.min(wantFace, face + s) : Math.max(wantFace, face - s);
    }
}
