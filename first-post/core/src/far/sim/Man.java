package far.sim;

/** A player on the pitch. */
public final class Man {
    public static final int RUN = 0, KICK = 1, HEAD = 2, DIVE = 3, CATCH = 4, CHEER = 5, SAD = 6, SLIDE = 7;
    public boolean ours, keeper, wall;
    /** For defenders: the attacker being followed, or -1 to guard a place. */
    public int mark = -1;
    public float x, z, vx, vz, hx, hz;
    public float[] route = new float[0];
    /** Next route point, and the touch after which the run begins. */
    public int at, from = 1;
    public float speed = 6.4f;
    // Only for drawing.
    public float face, stride, actT = 9, actX, actY;
    public int act;

    public Man copy() {
        Man m = new Man();
        m.ours = ours; m.keeper = keeper; m.wall = wall; m.mark = mark; m.x = x; m.z = z; m.vx = vx; m.vz = vz; m.hx = hx; m.hz = hz;
        m.route = route; m.at = at; m.from = from; m.speed = speed; m.face = face; m.stride = stride; m.actT = actT; m.act = act; m.actX = actX; m.actY = actY;
        return m;
    }

    public boolean running() { return at * 2 < route.length; }

    void act(int a, float ax, float ay) { act = a; actT = 0; actX = ax; actY = ay; }

    /** Eases towards a point at up to the given speed. */
    void go(float tx, float tz, float top, float accel) {
        float dx = tx - x, dz = tz - z, d = (float) Math.sqrt(dx * dx + dz * dz), want = Math.min(top, d * 3.2f), wx = 0, wz = 0;
        if (d > 0.02f) { wx = dx / d * want; wz = dz / d * want; }
        float ex = wx - vx, ez = wz - vz, e = (float) Math.sqrt(ex * ex + ez * ez), m = accel * Flight.DT;
        if (e > m) { ex *= m / e; ez *= m / e; }
        vx += ex; vz += ez;
        x += vx * Flight.DT; z += vz * Flight.DT;
    }
}
