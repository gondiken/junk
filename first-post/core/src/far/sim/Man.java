package far.sim;

/** A player on the pitch. */
public final class Man {
    public static final int RUN = 0, KICK = 1, HEAD = 2, DIVE = 3, CATCH = 4, CHEER = 5, SAD = 6, SLIDE = 7, TRAP = 8, BLOCK = 9;
    /** How quickly legs answer, in seconds: speed closes on what is wanted at this rate. */
    public static final float LEGS = 0.42f;
    public boolean ours, keeper, wall;
    /** For defenders: the attacker being followed, or -1 to guard a place. */
    public int mark = -1;
    public float x, z, vx, vz, hx, hz;
    public float[] route = new float[0];
    /** Next route point, and the touch after which the run begins. */
    public int at, from = 1;
    public float speed = 6.4f;
    // Only for drawing.
    /** Way faced, part of the running cycle (whole numbers are whole cycles), time into the present action. */
    public float face, stride, actT = 9, actX, actY;
    public int act;
    /** Smoothed push of the legs, for leaning; height of the hips off the ground (0 = standing) and roll of a body in the air. */
    public float ax, az, hip, roll;
    /** Where the hands are going, and how much they are. */
    public float handX, handY, handZ, hand;

    public Man copy() {
        Man m = new Man();
        m.ours = ours; m.keeper = keeper; m.wall = wall; m.mark = mark; m.x = x; m.z = z; m.vx = vx; m.vz = vz; m.hx = hx; m.hz = hz;
        m.route = route; m.at = at; m.from = from; m.speed = speed;
        m.look(this);
        return m;
    }

    /** Copies how somebody looks, leaving the place alone. */
    public void look(Man o) {
        face = o.face; stride = o.stride; actT = o.actT; act = o.act; actX = o.actX; actY = o.actY; ax = o.ax; az = o.az; hip = o.hip; roll = o.roll;
        handX = o.handX; handY = o.handY; handZ = o.handZ; hand = o.hand; vx = o.vx; vz = o.vz;
    }

    public boolean running() { return at * 2 < route.length; }

    void act(int a, float ax, float ay) { act = a; actT = 0; actX = ax; actY = ay; }

    /** Share of a wanted change in speed that has been covered as ground after t seconds. */
    static float glide(float t) { return LEGS * (1 - (float) Math.exp(-t / LEGS)); }

    /** Whether a point can be reached in t seconds at a top speed, starting from the present movement; room is how near is near enough. */
    boolean reaches(float px, float pz, float t, float top, float room) {
        if (t < 0) t = 0;
        float g = glide(t), dx = px - x - vx * g, dz = pz - z - vz * g, r = room + top * (t - g);
        return dx * dx + dz * dz <= r * r;
    }

    /** One step of running with the legs asking for a velocity. */
    void legs(float wx, float wz) {
        float e = 1 - (float) Math.exp(-Flight.DT / LEGS), ox = x, oz = z, ex = wx - vx, ez = wz - vz;
        vx += ex * e; vz += ez * e;
        x += vx * Flight.DT; z += vz * Flight.DT;
        ax += (ex / LEGS - ax) * 0.12f; az += (ez / LEGS - az) * 0.12f;
    }

    /** Runs so as to be at a point in exactly t seconds. */
    void meet(float px, float pz, float t) {
        float g = glide(t), k = t - g;
        if (t < 0.12f) { vx = (px - x) / Math.max(t, Flight.DT); vz = (pz - z) / Math.max(t, Flight.DT); x += vx * Flight.DT; z += vz * Flight.DT; return; }
        float wx = (px - x - vx * g) / k, wz = (pz - z - vz * g) / k, w = (float) Math.sqrt(wx * wx + wz * wz);
        if (w > 9) { wx *= 9 / w; wz *= 9 / w; }
        legs(wx, wz);
    }

    /** Goes to a point at up to the given speed and comes to rest there. */
    void go(float tx, float tz, float top) {
        float dx = tx - x, dz = tz - z, d = (float) Math.sqrt(dx * dx + dz * dz), want = d < 0.05f ? 0 : Math.min(top, d * 1.4f);
        legs(d > 0.001f ? dx / d * want : 0, d > 0.001f ? dz / d * want : 0);
    }
}
