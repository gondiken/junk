package far.sim;

/** A player on the pitch. */
public final class Man {
    /** What the body is up to when not playing the ball. */
    public static final int NONE = 0, ALERT = 1, KEEPER = 2, WALL = 3, WINGS = 4, FISTS = 5, SKY = 6, LEAP = 7, HANDS_ON_HEAD = 8, HIPS = 9, KNEES = 10, POSE = 11, CLAP = 12, ARMS_UP = 13, KNEEL = 14, FLAG = 15, WAIT = 16, BRACE = 17;
    /** How quickly legs answer, in seconds: speed closes on what is wanted at this rate. */
    public static final float LEGS = 0.30f;
    public boolean ours, keeper, wall;
    /** For defenders: the attacker being followed, or -1 to guard a place. */
    public int mark = -1;
    /** Whom a rival has picked up of their own accord, near goal; -1 for nobody. */
    public int near = -1;
    public float x, z, vx, vz, hx, hz;
    public float[] route = new float[0];
    /** Next route point, and the touch after which the run begins. */
    public int at, from = 1;
    public float speed = 7.4f;
    /** Where to run with the ball after getting it, before anything is asked of the player; and who to pass on to unasked, or -1. */
    public float[] carry = new float[0];
    public int along, give = -1;
    /** Later runs, later ways with the ball and later passes, for whoever is in the attack more than once. */
    public float[][] runs = new float[0][], ways = new float[0][];
    public int[] froms = new int[0], gives = new int[0];
    private int lap, turn;
    /** What a player has in mind: steps until the next thought, what they are about, where that is, and how fast. */
    int think, role;
    float tx, tz, pace, swayX, swayZ;
    /** Steps left of having been beaten: off balance and out of it. */
    int beaten;
    /** For defenders: how far in front of the last line their place is. */
    public float deep;
    /** Steps left of being off the ground and down on it, after playing the ball lying in the air. */
    int floor;
    /** The speed a lunge is building up to. */
    float lungeX, lungeZ;
    // Only for drawing.
    /** Way faced; height of the hips off the ground (0 = standing) and lean of a body in the air. */
    public float face, hip, roll;
    /** Leaping for joy: how far through a leap, from 0 leaving the ground and .62 landing to 1; negative when not leaping. */
    float beat = -1;
    /** What the body is up to when not playing the ball: one of the moods above. */
    public int mood;
    /** Where the hands are going, and how much they are. */
    public float handX, handY, handZ, hand;
    /** 1 while falling or down, when only gravity and the ground move the body; then back to 0 while getting up. */
    public float loose;
    /** Where they were a step ago, and how they were really moving then, whatever moved them; NaN before the first step. */
    private float wasX, wasZ;
    /** The speed the body really has, whatever the legs are after. */
    float realX = Float.NaN, realZ;
    /** Steps left of making oneself small in front of a shot. */
    int brace;

    public Man copy() {
        Man m = new Man();
        m.ours = ours; m.keeper = keeper; m.wall = wall; m.mark = mark; m.near = near; m.x = x; m.z = z; m.vx = vx; m.vz = vz; m.hx = hx; m.hz = hz; m.deep = deep;
        m.route = route; m.at = at; m.from = from; m.speed = speed; m.carry = carry; m.along = along; m.give = give;
        m.runs = runs; m.ways = ways; m.froms = froms; m.gives = gives; m.lap = lap; m.turn = turn;
        m.think = think; m.role = role; m.tx = tx; m.tz = tz; m.pace = pace; m.swayX = swayX; m.swayZ = swayZ; m.beaten = beaten; m.floor = floor; m.lungeX = lungeX; m.lungeZ = lungeZ;
        m.realX = realX; m.realZ = realZ;
        m.look(this);
        return m;
    }

    /** Copies how somebody looks, leaving the place alone. */
    public void look(Man o) {
        face = o.face; hip = o.hip; roll = o.roll; beat = o.beat;
        handX = o.handX; handY = o.handY; handZ = o.handZ; hand = o.hand; loose = o.loose; brace = o.brace; mood = o.mood; vx = o.vx; vz = o.vz;
    }

    public boolean running() { return at * 2 < route.length; }

    /** One step along the route, slowing down at its end. */
    void run() {
        float dx = route[at * 2] - x, dz = route[at * 2 + 1] - z, d = Math.max(0.1f, (float) Math.hypot(dx, dz));
        boolean last = at * 2 + 2 >= route.length;
        float v = last ? Math.min(speed, 2.0f + d * 2.2f) : speed;
        legs(dx / d * v, dz / d * v);
        if (d < (last ? 0.6f : 1.4f)) at++;
    }

    /** The ball has been played on: the next run, the next way with it and the next pass come up. */
    void played(int touches) {
        if (from == 99) from = touches;
        else if (lap < runs.length) { route = runs[lap]; from = froms[lap] == 99 ? touches : froms[lap]; at = 0; lap++; }
        if (turn < ways.length) carry = ways[turn]; else carry = new float[0];
        along = 0;
        give = turn < gives.length ? gives[turn] : -1;
        turn++;
    }

    /** One step towards the place in mind. */
    void head() { go(tx, tz, pace); }

    /** The hardest legs can push, in metres per second per second; and the most a body bears when it plants a foot, turns or is shouldered. */
    private static final float PUSH = 11.5f, HARD = 26, TOP = 8.9f;

    void before() { if (floor > 0) floor--; wasX = x; wasZ = z; if (realX != realX) { realX = vx; realZ = vz; } }

    /** A body has weight: nothing gets it going, stopped or turned round from one step to the next. */
    void weigh() {
        float nx = (x - wasX) * Flight.RATE, nz = (z - wasZ) * Flight.RATE, dx = nx - realX, dz = nz - realZ, d = (float) Math.sqrt(dx * dx + dz * dz), most = HARD * Flight.DT;
        if (d > most) {
            nx = realX + dx / d * most; nz = realZ + dz / d * most;
            x = wasX + nx * Flight.DT; z = wasZ + nz * Flight.DT;
            // What the legs thought they were doing comes back to what the body does.
            vx += (nx - vx) * 0.5f; vz += (nz - vz) * 0.5f;
        }
        float fast = (float) Math.sqrt(nx * nx + nz * nz);
        if (fast > TOP) { nx *= TOP / fast; nz *= TOP / fast; x = wasX + nx * Flight.DT; z = wasZ + nz * Flight.DT; }
        realX = nx; realZ = nz;
        // Nor may the legs believe in a speed that nobody has: a ball played on to where they would then be would be gone for good.
        float want = (float) Math.sqrt(vx * vx + vz * vz);
        if (want > TOP) { vx *= TOP / want; vz *= TOP / want; }
    }

    /** Seconds' worth of speed still missing after t seconds of getting going: the legs push as hard as they can at first, then ease into it. */
    static float glide(float t) {
        int i = (int) (t * Flight.RATE);
        if (i >= LATE.length - 1) return LATE[LATE.length - 1];
        return i < 0 ? 0 : LATE[i] + (LATE[i + 1] - LATE[i]) * (t * Flight.RATE - i);
    }
    private static final float[] LATE = new float[181];
    static {
        float full = 7, v = 0, lost = 0, e = 1 - (float) Math.exp(-Flight.DT / LEGS);
        for (int i = 1; i < LATE.length; i++) { v += Math.min((full - v) * e, PUSH * Flight.DT); lost += (1 - v / full) * Flight.DT; LATE[i] = lost; }
    }

    /** Whether a point can be reached in t seconds at a top speed, starting from the present movement; room is how near is near enough. */
    boolean reaches(float px, float pz, float t, float top, float room) {
        if (t < 0) t = 0;
        float g = glide(t), dx = px - x - vx * g, dz = pz - z - vz * g, r = room + top * (t - g);
        return dx * dx + dz * dz <= r * r;
    }

    /** Off balance after a lunge, and no danger for now. */
    public boolean beaten() { return beaten > 6; }

    /** One step of running with the legs asking for a velocity. */
    public void legs(float wx, float wz) {
        if (floor > 0) wx = wz = 0;
        // Nobody chases a ball off into the trees.
        if (z > 56 && wz > 0) wz = 0;
        float e = 1 - (float) Math.exp(-Flight.DT / LEGS), ex = wx - vx, ez = wz - vz, d = (float) Math.sqrt(ex * ex + ez * ez) * e, most = PUSH * Flight.DT;
        if (d > most) e *= most / d;
        vx += ex * e; vz += ez * e;
        x += vx * Flight.DT; z += vz * Flight.DT;
    }

    /** Runs so as to be at a point in exactly t seconds. */
    void meet(float px, float pz, float t) {
        if (floor > 0) { legs(0, 0); return; }
        float g = glide(t), k = t - g;
        if (t < 0.05f) { vx = (px - x) / Math.max(t, Flight.DT); vz = (pz - z) / Math.max(t, Flight.DT); x += vx * Flight.DT; z += vz * Flight.DT; return; }
        float wx = (px - x - vx * g) / k, wz = (pz - z - vz * g) / k, w = (float) Math.sqrt(wx * wx + wz * wz);
        if (w > 9) { wx *= 9 / w; wz *= 9 / w; }
        legs(wx, wz);
    }

    /** Arrives at a point in t seconds with a given velocity, all in one bend. */
    void arrive(float px, float pz, float t, float ux, float uz) {
        // The last steps are carried by what has been gathered.
        if (t > 0.055f) { vx += clip(6 * (px - x) / (t * t) - (4 * vx + 2 * ux) / t) * Flight.DT; vz += clip(6 * (pz - z) / (t * t) - (4 * vz + 2 * uz) / t) * Flight.DT; }
        x += vx * Flight.DT; z += vz * Flight.DT;
    }
    private static float clip(float a) { return Math.max(-60, Math.min(60, a)); }

    /** Goes to a point at up to the given speed and comes to rest there. */
    void go(float tx, float tz, float top) {
        float dx = tx - x, dz = tz - z, d = (float) Math.sqrt(dx * dx + dz * dz), want = d < 0.12f ? 0 : Math.min(top, d * 2.2f);
        legs(d > 0.001f ? dx / d * want : 0, d > 0.001f ? dz / d * want : 0);
    }
}
