package dive.sim;

/** One diver, from the edge of the tower to the water and up again. Turns by the momentum of the leap; curling up only makes the body quicker to turn. */
public final class Dive {
    public static final float G = 9.81f;
    public static final int READY = 0, LOAD = 1, AIR = 2, UNDER = 3, UP = 4;
    public static final int FLOP = 0, ROUGH = 1, CLEAN = 2, PERFECT = 3;
    private static final float PI = (float) Math.PI;

    public final Spot spot;
    public final Body body = new Body();
    public int state = READY, start = Spot.FRONT;
    /** The middle of the weight and its speed; the roll, clockwise, of a diver who leaps to the right. */
    public float x, y, vx, vy, roll, push, rollV;
    /** The turn about the body's own length, and how much of it is still to come. */
    public float yaw, twistLeft;
    public int twists;
    public boolean hold;
    /** Seconds in this state, and of the world. */
    public float t, clock;
    /** How strongly the leap is loaded, 0 to 1. */
    public float power;
    private float loadT;
    /** How far a springy plank is bent down. */
    public float bend;
    private float bendV;
    /** Strength of the legs and speed of turning, a little different from diver to diver. */
    public float spring = 1, whirl = 1;
    /** Took off at this roll. */
    public float from;

    /** Set when the water is reached. */
    public int entry = -1;
    public float entryX, entryErr, entryV, sank;
    public boolean headFirst, curled, onRing, onGold, hitRock;
    public int hoops, gulls;
    private int hoopsPast, gullsHit;
    /** What the crowd and the voice of the splash need: hoops just passed, gulls just hit. */
    public int nowHoop = -1, nowGull = -1;
    /** The face after the dive goes with it. */
    public float idle;

    public Dive(Spot spot) {
        this.spot = spot;
        begin(Spot.FRONT);
    }

    public void begin(int start) {
        this.start = start;
        state = READY;
        t = 0;
        hold = false;
        roll = start == Spot.HANDS ? PI : 0;
        yaw = start == Spot.FRONT ? 0 : PI;
        rollV = push = vx = vy = power = loadT = 0;
        twistLeft = 0;
        twists = 0;
        entry = -1;
        onRing = onGold = hitRock = curled = false;
        hoops = gulls = hoopsPast = gullsHit = 0;
        body.set(start == Spot.HANDS ? Body.HANDSTAND : Body.STAND);
        stand(0);
    }

    public float baseYaw() { return start == Spot.FRONT ? 0 : PI; }

    private float facing() { return start == Spot.FRONT ? 1 : -1; }

    /** Keeps the soles, or the palms, on the edge. */
    private void stand(float lean) {
        bend += ((state == LOAD && spot.plank ? 0.10f + 0.30f * power : 0) - bend) * 0.12f;
        float ex = spot.edgeX(clock), ey = spot.edgeY(clock) - bend, tilt = spot.lean(clock);
        float f = facing();
        if (start == Spot.HANDS) {
            roll = PI + tilt * 0.5f + lean;
            // The hands are up in the body's own directions.
            float hx = (body.x[Body.FIN0] + body.x[Body.WRI0]) * 0.5f * f, hy = Math.max(body.y[Body.WRI0], body.y[Body.WRI1]) + 0.05f;
            place(hx, hy, ex - 0.16f, ey);
        } else {
            roll = body.now[Body.LEAN] * f + tilt * 0.4f + lean;
            float fx = body.x[Body.ANK0] * 0.5f + body.x[Body.ANK1] * 0.5f + 0.05f, low = 1e9f;
            float c = (float) Math.cos(roll), s = (float) Math.sin(roll);
            for (int i = 0; i < 2; i++) {
                low = Math.min(low, -body.x[Body.ANK0 + i] * f * s + body.y[Body.ANK0 + i] * c - Body.SOLE);
                low = Math.min(low, -body.x[Body.TOE0 + i] * f * s + body.y[Body.TOE0 + i] * c - 0.035f);
            }
            float ax = fx * f, ay = body.y[Body.ANK0];
            float px = ax * c + ay * s;
            x = ex + (start == Spot.FRONT ? -0.13f : -0.10f) - px + (body.cx * f * c + body.cy * s);
            y = ey - low + (-body.cx * f * s + body.cy * c);
        }
    }

    /** Puts the point (bx, by) of the body, facing counted in, at (wx, wy). */
    private void place(float bx, float by, float wx, float wy) {
        float c = (float) Math.cos(roll), s = (float) Math.sin(roll), qx = bx - body.cx * facing(), qy = by - body.cy;
        x = wx - (qx * c + qy * s);
        y = wy - (-qx * s + qy * c);
    }

    // ---- The leap ----------------------------------------------------------------------------------------------------------

    /** Goes up to 1 and back again while the finger waits. */
    private static float load(float s) {
        float u = s / 0.85f;
        u = u % 2;
        u = u < 1 ? u : 2 - u;
        return u * u * (3 - 2 * u);
    }

    public float leapX(float p) {
        float v = 0.75f + 1.55f * p;
        // Far enough out that nobody meets the rock on the way round.
        if (start == Spot.BACK) v = 1.10f + 0.95f * p;
        if (start == Spot.HANDS) v = 1.65f + 0.55f * p;
        // Beside a partner strength gives height, not distance, so that the two stay apart.
        if (spot.partner > 0) v = start == Spot.FRONT ? 0.95f + 0.30f * p : start == Spot.BACK ? 1.05f + 0.20f * p : 1.65f + 0.10f * p;
        // Into the wind everyone leans out further.
        return v * spring + Math.max(0, -spot.wind) * 0.55f + spot.edgeV(clock);
    }

    public float leapY(float p) {
        float v = 2.3f + 1.5f * p;
        if (spot.plank) v *= 1.22f;
        if (start == Spot.HANDS) v = 1.1f + 0.8f * p;
        return v * spring;
    }

    public void press() {
        hold = true;
        if (state == READY) {
            state = LOAD;
            t = loadT = 0;
        }
    }

    public void release() {
        hold = false;
        if (state == LOAD) leap();
    }

    private void leap() {
        state = AIR;
        t = 0;
        vx = leapX(power);
        vy = leapY(power);
        from = start == Spot.HANDS ? PI : 0;
        // The turn comes from pushing off beside the middle of the weight; a stronger leap turns a little more.
        push = 0.455f * (0.94f + 0.12f * power) * whirl * (start == Spot.BACK ? 1.10f : start == Spot.HANDS ? 0.90f : 1);
        rollV = push / body.inertia;
    }

    /** One twist about the body's length; only an open body can. */
    public boolean twist() {
        if (state != AIR || !spot.twist || twistLeft > PI) return false;
        twistLeft += 2 * PI;
        return true;
    }

    // ---- In the air ------------------------------------------------------------------------------------------------------------

    /** Seconds until the water, if the body stays as it is. */
    public float left() {
        float r = body.reach(roll, 1), h = y + r - spot.sea(clock + 0.2f);
        if (h <= 0) return 0;
        return (vy + (float) Math.sqrt(vy * vy + 2 * G * h)) / G;
    }

    private static final float WHIRL = 2 * PI / 0.46f;

    private void fly(float dt) {
        boolean curl = hold && twistLeft <= 0;
        float[] to;
        float speed = 17;
        if (curl) {
            to = Body.TUCK;
            speed = 21;
        } else {
            float l = left();
            if (l > 0.50f) {
                to = t < 0.16f && start != Spot.HANDS ? Body.LEAP : Body.WINGS;
                speed = t < 0.16f ? 30 : 17;
            } else {
                float at = roll + rollV * l * 0.92f;
                to = Math.cos(at) < 0 ? Body.HANDS : Body.FEET;
                speed = 21;
            }
        }
        body.go(to, speed, dt);
        rollV = push / body.inertia;
        roll += rollV * dt;
        if (twistLeft > 0) {
            float d = Math.min(twistLeft, WHIRL * dt * (body.inertia > 0.13f ? 1 : 0.15f));
            twistLeft -= d;
            yaw += d;
            if (twistLeft <= 1e-4f || twistLeft < 2 * PI && twistLeft + d >= 2 * PI) twists++;
            if (twistLeft <= 1e-4f) {
                twistLeft = 0;
                yaw = baseYaw();
            }
        }
        vx += spot.wind * dt;
        vy -= G * dt;
        x += vx * dt;
        y += vy * dt;
    }

    /** Half turns made so far, as they will count if the diver lands now. */
    public int halves() { return Math.max(0, (int) Math.floor((roll - from) / PI + 0.30f)); }

    /** How far the body is from straight up or straight down. */
    public static float crooked(float roll) {
        float r = roll % PI;
        if (r > PI / 2) r -= PI;
        if (r < -PI / 2) r += PI;
        return r;
    }

    /** What the dive is worth if it lands clean. */
    public int worth() { return halves() * 10 + twists * 10 + (start == Spot.BACK ? 5 : start == Spot.HANDS ? 20 : 0) + hoops * 10; }

    public static final float[] KEEPS = {0, 0.5f, 1, 1.5f};

    /** The points of a finished dive. */
    public int points() {
        if (entry <= FLOP) return 0;
        int half = Math.round(worthAtEntry * KEEPS[entry]);
        return Math.max(0, half + (onGold ? 20 : onRing ? 10 : 0) - gulls * 5);
    }

    public int worthAtEntry;

    private void meet(float dt) {
        nowHoop = nowGull = -1;
        for (int i = 0; i < spot.hoopX.length; i++) if ((hoopsPast >> i & 1) == 0 && y <= spot.hoopY[i] && vy < 0) {
            hoopsPast |= 1 << i;
            if (Math.abs(x - spot.hoopX[i]) < spot.hoopR[i]) {
                hoops++;
                nowHoop = i;
            }
        }
        for (int i = 0; i < spot.gullY.length; i++) if ((gullsHit >> i & 1) == 0) {
            float dx = spot.gullX(i, clock) - x, dy = spot.gullY[i] - y;
            if (dx * dx + dy * dy < 0.42f * 0.42f) {
                gullsHit |= 1 << i;
                gulls++;
                nowGull = i;
            }
        }
        if (!hitRock && onRock()) {
            // Off the rock and into the water, any way it goes.
            hitRock = true;
            vx = 2.7f;
            vy = 2.9f;
            push *= 0.6f;
        }
        float sea = spot.sea(clock), low = y + body.reach(roll, 1);
        if (low <= sea && y < spot.high) land(sea);
    }

    /** Whether any part of the body has come down on the rocks at the foot. */
    private boolean onRock() {
        if (spot.rockX <= 0 || y > spot.rockY + 1.6f) return false;
        float c = (float) Math.cos(roll), s = (float) Math.sin(roll), f = (float) Math.cos(yaw);
        for (int j = 0; j < Body.J; j++) {
            float bx = (body.x[j] - body.cx) * f, by = body.y[j] - body.cy;
            if (x + bx * c + by * s < spot.rockX && y - bx * s + by * c < spot.rockY * 0.8f) return true;
        }
        return false;
    }

    /** True when gulls[i] was flown into. */
    public boolean hitGull(int i) { return (gullsHit >> i & 1) != 0; }
    public boolean passed(int i) { return (hoopsPast >> i & 1) != 0; }

    private void land(float sea) {
        entryErr = crooked(roll);
        float e = Math.abs(entryErr) + (twistLeft > 0.9f ? 0.45f : 0);
        curled = body.inertia < 0.115f;
        entry = hitRock || curled || e > spot.rough ? FLOP : e > spot.clean ? ROUGH : e > spot.perfect ? CLEAN : PERFECT;
        headFirst = Math.cos(roll) < 0;
        worthAtEntry = worth();
        entryV = -vy;
        // Where the body goes through the surface.
        entryX = x + vx * 0.09f + (float) Math.sin(entryErr) * (y - sea) * 0.7f;
        if (spot.ringR > 0 && entry > FLOP) {
            float d = Math.abs(entryX - spot.ring(clock));
            onRing = d < spot.ringR;
            onGold = spot.gold && d < spot.ringR * 0.45f;
        }
        state = UNDER;
        t = 0;
    }

    // ---- In the water ------------------------------------------------------------------------------------------------------------

    private void sink(float dt) {
        float sea = spot.sea(clock);
        if (entry == FLOP) {
            // Flat on the water, then slowly down.
            vy += ((-0.5f) - vy) * Math.min(1, dt * 14);
            vx *= 1 - Math.min(1, dt * 5);
            float flat = Math.round(roll / PI - 0.5f) * PI + PI / 2;
            if (!curled) roll += (flat - roll) * Math.min(1, dt * 6);
            body.go(curled ? Body.TUCK : Body.FLOP, 9, dt);
            if (y < sea - 0.35f) vy += (0 - vy) * Math.min(1, dt * 10);
        } else {
            float drag = 1.9f + Math.abs(entryErr) * 4;
            vy *= 1 - Math.min(1, dt * drag);
            vx *= 1 - Math.min(1, dt * 6);
            float straight = Math.round(roll / PI) * PI;
            roll += (straight - roll) * Math.min(1, dt * 9);
            body.go(headFirst ? Body.HANDS : Body.FEET, 16, dt);
        }
        if (twistLeft > 0) {
            twistLeft = Math.max(0, twistLeft - WHIRL * dt);
            yaw = baseYaw() - twistLeft;
        }
        x += vx * dt;
        y += vy * dt;
        sank = Math.max(sank, sea - y);
        if (t > (entry == FLOP ? 0.75f : 0.62f)) {
            state = UP;
            t = 0;
            upFrom = y;
            upX = x;
            upRoll = roll;
            upYaw = yaw;
        }
    }

    private float upFrom, upX, upRoll, upYaw;

    /** Whether there is a reason to cheer after coming up; whoever keeps the score decides. */
    public boolean glad = true;
    /** Waves rather than throwing up both arms, and a little later. */
    public boolean modest;

    /** How far along the diver comes up; partners turn away from each other. */
    public float drift = 0.25f;

    private void rise(float dt) {
        float sea = spot.sea(clock), u = Math.min(1, t / 0.55f), e = u * u * (3 - 2 * u);
        float to = Math.round(upRoll / (2 * PI)) * 2 * PI;
        if (upRoll > to + PI * 0.9f) to += 2 * PI;
        // Beside a partner the legs swing round on the free side.
        if (drift < 0 && Math.cos(upRoll) < 0) to = (float) Math.floor(upRoll / (2 * PI)) * 2 * PI;
        roll = upRoll + (to - upRoll) * e;
        float bob = 0.03f * (float) Math.sin(clock * 3.2f) * u;
        // The head and the shoulders come out.
        float float_ = sea - 0.36f + bob + (entry == PERFECT ? 0.16f * (float) Math.max(0, Math.sin((t - 0.45f) * 5) * Math.exp(-(t - 0.45f) * 1.6)) * (t > 0.45f ? 1 : 0) : 0);
        y = upFrom + (float_ - upFrom) * e;
        x = upX + drift * e;
        float turnTo = Math.round(upYaw / (2 * PI)) * 2 * PI + 0.35f;
        yaw = upYaw + (turnTo - upYaw) * e;
        body.go(glad && t > (modest ? 0.55f : 0.3f) ? entry == PERFECT && !modest ? Body.CHEER : Body.WAVE : Body.SWIM, 9, dt);
    }

    // ---- Time --------------------------------------------------------------------------------------------------------------------

    /** dt in seconds of the diver's world. */
    public void step(float dt) {
        for (float l = dt; l > 1e-5f; l -= 1 / 120f) one(Math.min(l, 1 / 120f));
    }

    public float[] pose = Body.STAND;

    private void one(float dt) {
        clock += dt;
        t += dt;
        if (state >= AIR && spot.plank) {
            // The plank swings back up and trembles until it lies still.
            bendV += (-900 * bend - 7 * bendV) * dt;
            bend += bendV * dt;
        } else bendV = 0;
        switch (state) {
            case READY:
                body.go(start == Spot.HANDS ? Body.HANDSTAND : pose, 7, dt);
                breathe();
                stand(start == Spot.HANDS ? 0.02f * (float) Math.sin(clock * 2.3f) : 0);
                break;
            case LOAD:
                loadT += dt;
                power = load(loadT);
                float deep = Math.min(1, loadT / 0.22f) * (0.72f + 0.28f * power);
                body.go(start == Spot.HANDS ? Body.HANDSTAND : Body.STAND, start == Spot.HANDS ? Body.HANDSTAND_LOW : Body.CROUCH, deep, 20, dt);
                stand(start == Spot.HANDS ? 0.05f * power : 0);
                break;
            case AIR:
                fly(dt);
                meet(dt);
                break;
            case UNDER:
                sink(dt);
                break;
            default:
                rise(dt);
        }
    }

    private void breathe() {
        body.now[Body.BEND] += 0.0006f * (float) Math.sin(clock * 2.1f);
        body.now[Body.ARM0] += 0.0009f * (float) Math.sin(clock * 2.1f + 0.6f);
        body.now[Body.ARM1] -= 0.0007f * (float) Math.sin(clock * 1.7f);
    }

    // ---- Looking ahead -------------------------------------------------------------------------------------------------------------

    /** How this dive would end if the finger let go now: fills the other dive's place, roll and time. */
    public void foresee(Dive o) {
        o.copy(this);
        o.hold = false;
        if (o.state != AIR) return;
        for (int i = 0; i < 600 && o.state == AIR; i++) {
            o.clock += 1 / 60f;
            o.t += 1 / 60f;
            o.fly(1 / 60f);
            if (!o.hitRock && o.onRock()) {
                o.entry = FLOP;
                o.entryX = o.x;
                o.state = UNDER;
                return;
            }
            float sea = spot.sea(o.clock);
            if (o.y + o.body.reach(o.roll, 1) <= sea && o.y < spot.high) o.land(sea);
        }
    }

    public void copy(Dive d) {
        state = d.state;
        start = d.start;
        x = d.x; y = d.y; vx = d.vx; vy = d.vy;
        roll = d.roll; rollV = d.rollV; push = d.push;
        yaw = d.yaw; twistLeft = d.twistLeft; twists = d.twists;
        hold = d.hold; t = d.t; clock = d.clock; from = d.from; power = d.power;
        spring = d.spring; whirl = d.whirl;
        entry = -1;
        hitRock = d.hitRock;
        body.copy(d.body);
    }
}
