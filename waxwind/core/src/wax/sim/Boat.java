package wax.sim;

/** An outrigger with one big sail, in metres and seconds. The sail trims itself; steering is all there is to do. */
public final class Boat {
    public static final float LENGTH = 6.4f, RIG = 6.2f;
    private static final float K = 0.034f, KEEL = 12f;
    /** Drive and side pull of the well set sail for every 15 degrees of the wind felt on board. */
    private static final float[] DRIVE = {-0.16f, -0.02f, 0.38f, 0.72f, 1.02f, 1.24f, 1.36f, 1.42f, 1.46f, 1.60f, 1.80f, 1.95f, 2.00f};
    private static final float[] SIDE = {0f, 0.25f, 1.15f, 1.40f, 1.45f, 1.25f, 0.95f, 0.66f, 0.44f, 0.28f, 0.16f, 0.07f, 0f};

    public float x, y, heading, turn;
    /** Speed through the water along the hull and sideways. */
    public float speed, slip;
    /** Over the ground. */
    public float gx, gy;
    public float heel, heelRate, pitch, lift;
    /** Angle of the boom from the middle line, positive to starboard, and how well the sail draws, 0..1. */
    public float boom, fill, shake;
    /** Wind felt on board: its angle from the bow, positive from starboard, and speed. */
    public float felt, feltSpeed;
    /** The true wind here. */
    public float airSpeed, airFrom, lee;
    public float skill = 1;
    /** Where the slowed air streams to. */
    private float down;
    /** Seconds the sailor still pushes off from a shore with the paddle, and to where. */
    public float fend, fendTo;
    /** Seconds of penalty turn left to make, as an angle. */
    public float spin;
    public int spinSide = 1;
    public Wind.Lee mine;
    public boolean waiting = true;
    /** Heading asked for; the boat turns the short way unless told otherwise. */
    public float aim;
    /** Angle kept to the wind instead of a heading: -1 or 1 for the side the wind comes over, 0 for none. */
    public int hug;
    /** Seconds of rowing left after a standing start, and how much kinder the wind is to the last boat out. */
    public float row, help = 1;
    /** Where the bow is really being turned to, and a course the edge of the sea allows when the asked one leads out of it. */
    public float course, bound;
    public boolean bounded;

    private static float table(float[] t, float a) {
        float q = Math.min(11.999f, U.abs(a) / (U.PI / 12));
        int i = (int) q;
        return U.mix(t[i], t[i + 1], q - i);
    }

    /** What a hull at full flight throws up holds it back. */
    static float spray(float v) { return v < 9.5f ? 0 : 0.05f * (v - 9.5f) * (v - 9.5f); }

    public static float drive(float felt) { return table(DRIVE, felt); }

    public void step(Wind w, Course c, float t, float dt) {
        w.at(x, y, this);
        airSpeed = w.speed;
        lee = w.lee;
        airFrom = (float) Math.atan2(-w.vx, -w.vy);
        float sh = U.sin(heading), ch = U.cos(heading);
        float stream = c.tide(x);
        float ax = w.vx - gx, ay = w.vy - gy;
        feltSpeed = U.sqrt(ax * ax + ay * ay);
        // Angle of where the felt wind comes from, relative to the bow.
        felt = U.wrap((float) Math.atan2(-ax, -ay) - heading);
        if (waiting) {
            sail(dt, 0);
            turn = 0;
            heel += (0 - heel) * U.ease(dt, 0.5f);
            lift = c.wave(x, y, t);
            lee(dt);
            return;
        }

        float draw = drive(felt);
        sail(dt, U.abs(felt) > 0.30f ? 1 : 0);
        float push = K * feltSpeed * feltSpeed * (draw > 0 ? draw * fill * skill * help : draw);
        if (row > 0) {
            row -= dt;
            push += Math.max(0, 1.5f * (1 - speed / 3.2f)) * U.sat(row);
        }
        float pull = K * feltSpeed * feltSpeed * table(SIDE, felt) * fill;
        float slope = 0;
        if (c.swell > 0) {
            float p = Course.phase(x, y, t), k = c.swell * 2 * U.PI / Course.WAVE * U.cos(p);
            slope = -9.8f * k * (ch + 0.18f * sh);
            pitch += (k * ch - pitch) * U.ease(dt, 0.12f);
            lift = c.wave(x, y, t);
        }
        // Above hull speed the boat skims and drags less.
        float skim = 1.10f - 0.24f * U.step(4.5f, 8f, speed);
        // A flapping sail holds the boat back: that is what a turn through the wind costs.
        float flap = row > 0 ? 0 : 0.42f * (1 - fill) * U.sat((0.75f - U.abs(felt)) * 4);
        float drag = K * skim * speed * U.abs(speed) + 0.10f * U.abs(turn) * speed + (0.02f + flap) * speed + spray(speed);
        speed += (push - drag + slope * 0.75f) * dt;
        slip += ((felt > 0 ? -1 : 1) * pull - KEEL * slip) * dt;

        steer(dt);
        float before = heading;
        heading = U.wrap(heading + turn * dt);
        // The hull carries its way through a turn; what now points sideways is soon lost to the keel.
        float d = U.wrap(heading - before);
        slip -= speed * U.sin(d) * 0.35f;
        speed *= U.cos(d);

        sh = U.sin(heading);
        ch = U.cos(heading);
        gx = sh * speed + ch * slip;
        gy = ch * speed - sh * slip + stream;
        x += gx * dt;
        y += gy * dt;

        float want = (felt > 0 ? -1 : 1) * Math.min(0.30f, pull * 0.058f) - turn * speed * 0.012f;
        heelRate += ((want - heel) * 15 - heelRate * 3.6f) * dt;
        heel += heelRate * dt;
        lee(dt);
    }

    /** Swings the boom to where the sail draws best. */
    private void sail(float dt, float fills) {
        float a = U.abs(felt), want;
        if (a < 0.30f || waiting) want = -felt * 0.96f;
        else want = -Math.signum(felt) * U.clamp(a * 0.60f - 0.16f, 0.13f, 1.36f);
        if (waiting) want = U.clamp(want, -1.4f, 1.4f);
        float gap = want - boom, max = (1.6f + 0.35f * feltSpeed) * dt;
        boom += U.clamp(gap, -max, max);
        // A sail on the wrong side, or one still swinging, does not draw.
        float ok = fills * U.sat(1.25f - U.abs(gap) * 1.6f);
        fill += (ok - fill) * U.ease(dt, ok > fill ? 0.62f : 0.12f);
        shake += ((1 - fill) - shake) * U.ease(dt, 0.15f);
    }

    private void steer(float dt) {
        float max = 0.62f + 0.11f * Math.min(U.abs(speed), 6);
        float want;
        if (spin > 0) {
            want = spinSide * 2.3f;
            spin -= U.abs(turn) * dt;
        } else {
            if (hug != 0) aim = airFrom - hug * Polar.up(airSpeed);
            float to = bounded ? bound : aim;
            if (fend > -9) fend -= dt;
            if (fend > 0) {
                to = fendTo;
                if (speed < 1.8f) speed += 2.2f * dt;
            }
            course = to;
            float e = U.wrap(to - heading);
            // Exactly about-face goes through the side the boat already swings to.
            if (U.abs(e) > 2.9f && turn * e < 0) e = -e;
            want = U.clamp(e * 3.2f, -max, max);
        }
        turn += (want - turn) * U.ease(dt, 0.13f);
    }

    /** The slowed air this boat leaves: it streams off along the wind felt on board. */
    private void lee(float dt) {
        if (mine == null) return;
        float a = heading + felt + U.PI;
        // Slowed air does not jump about when the hull is knocked.
        if (mine.length == 0) down = a;
        down = U.wrap(down + U.wrap(a - down) * U.ease(dt, 0.35f));
        a = down;
        mine.x = x - U.sin(heading) * 0.6f;
        mine.y = y - U.cos(heading) * 0.6f;
        mine.ax = U.sin(a);
        mine.ay = U.cos(a);
        mine.length = RIG * 6.4f;
        mine.width = 2.6f;
        mine.spread = 0.075f;
        mine.strength = 0.75f * (0.25f + 0.75f * fill);
    }

    public void place(float px, float py, float h) {
        x = px;
        y = py;
        heading = aim = h;
        fend = -9;
        row = speed = slip = turn = heel = heelRate = gx = gy = spin = 0;
        fill = 0;
        hug = 0;
    }

    public boolean near(Boat o, float d) { return (o.x - x) * (o.x - x) + (o.y - y) * (o.y - y) < d * d; }
}
