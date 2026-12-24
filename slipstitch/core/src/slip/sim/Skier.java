package slip.sim;

/**
 * A skier as a body on two edges. Sizes and speeds are real: metres, seconds, 80 kg.
 * Leaning sets the skis on edge and the edge draws an arc; asking for more than the snow can hold makes them skid, and
 * skidding is what costs speed. Nothing else slows a turn.
 */
public final class Skier {
    public static final float G = 9.81f;
    public static final int RIDE = 0, TUMBLE = 1, STAND = 2;

    // ---- Where and how fast
    public float x, y, z, vx, vy, vz;
    /** Direction of the skis over the ground, 0 straight down the hill, positive to +x. */
    public float heading;
    public float yawRate;
    /** Lean from upright in radians, positive towards +x side of the skis. */
    public float lean, leanRate;
    public boolean air;
    public float airTime, lastAir;
    /** Slope under the skis: height, d/dx, d/dz. */
    public final float[] ground = new float[3];
    public int state = STAND;
    public float stateTime;

    // ---- What is asked of them: a direction to go in, or none (let the skis run)
    public boolean steering;
    public float want;
    /** 0..1: heels out, to lose speed before a tight place. */
    public float brake;

    // ---- Set-up; 1 is standard
    public float wax = 1, cloth = 1, grip = 1;

    // ---- For the picture and the sound
    /** 0..1: how much the skis slide sideways, how deep the crouch, how much load on the legs (1 = standing). */
    public float skid, tuck, load = 1, squat;
    public float landing, bump, push;
    public float tumbleSpin, tumbleSide = 1;
    public float draft;
    public int falls, gatesHit, gatesMissed, nextGate, lane;
    /** Gates in a row. */
    public int run;
    public boolean finished;
    public float finishTime, time;
    public int id;
    /** Set for one step when something happened. */
    public boolean ePush, eLand, eTumble, eLift, eBrush, eGate, eMiss;
    public float eStrength;
    public Course.Thing eThing;

    private float quiet, safe, slow;

    public float speed() { return U.sqrt(vx * vx + vy * vy + vz * vz); }

    public void place(Course c, float px, float pz) {
        x = px;
        z = pz;
        y = c.height(x, z, ground);
        vx = vy = vz = 0;
        heading = 0;
        state = STAND;
    }

    public void go() {
        if (state != STAND) return;
        state = RIDE;
        stateTime = 0;
        // A push with the poles out of the start.
        vz = 3.2f;
        push = 1;
    }

    public void step(Course c, float dt) {
        ePush = eLand = eTumble = eLift = eBrush = eGate = eMiss = false;
        eThing = null;
        stateTime += dt;
        if (state == STAND) return;
        if (!finished) time += dt;
        landing = Math.max(0, landing - dt * 2.4f);
        bump = Math.max(0, bump - dt * 2.2f);
        push = Math.max(0, push - dt * 1.6f);

        float inv = 1 / U.sqrt(1 + ground[1] * ground[1] + ground[2] * ground[2]);
        float nx = -ground[1] * inv, ny = inv, nz = -ground[2] * inv;
        float v = speed();
        float powder = c.powder(x, z);
        boolean tumbling = state == TUMBLE;

        // ---- Turning: the asked direction becomes a lean, and the lean draws the arc.
        float hold = 15.5f * grip * (1 - 0.30f * c.spec.ice) * (1 - 0.22f * powder);
        float target = 0;
        float err = 0;
        if (!tumbling) {
            // Skis left alone find the way the snow falls.
            float to = steering ? want : U.clamp((float) Math.atan2(-ground[1], Math.max(0.05f, -ground[2])), -0.6f, 0.6f);
            err = U.wrap(to - heading);
            float gain = steering ? 3.6f : 1.5f;
            float a = U.clamp(gain * err * Math.max(v, 5), -hold, hold);
            if (finished) a *= 0.8f;
            target = (float) Math.atan(a / G);
        }
        // The body rolls from edge to edge like a damped spring, quick but never at once.
        // Off the ground they draw themselves upright and land over their skis.
        if (air) target *= 0.3f;
        float k = air ? 90 : 210, damp = air ? 14 : 24;
        leanRate += (k * (target - lean) - damp * leanRate) * dt;
        lean += leanRate * dt;
        float rate = G * (float) Math.tan(U.clamp(lean, -1.15f, 1.15f)) / Math.max(v, 4.5f);
        // A hard ask turns the skis across faster than they can hold: a skid, to slow down or to save a line.
        float hard = U.step(0.42f, 1.0f, U.abs(err)) * (tumbling ? 0 : 1);
        rate *= 1 + 1.15f * hard;
        if (air) rate = U.clamp(err * 2.2f, -1.6f, 1.6f);
        yawRate += (rate - yawRate) * U.ease(dt, 0.035f);
        heading = U.wrap(heading + yawRate * dt);

        // ---- Forces
        float ax = 0, ay = -G, az = 0;
        // Loose snow shakes the legs too much for a crouch.
        boolean straight = U.abs(lean) < 0.32f && U.abs(err) < 0.3f && !tumbling && bump <= 0 && powder < 0.4f;
        quiet = straight ? quiet + dt : 0;
        tuck += ((quiet > 0.18f ? 1 : 0) - tuck) * U.ease(dt, tuck > 0.5f || quiet > 0 ? 0.28f : 0.14f);
        float area = U.mix(0.54f, 0.37f, tuck) * cloth * (1 - 0.34f * draft) + (tumbling ? 0.3f : 0);
        float drag = 0.5f * 1.2f * area / 80 * v;
        ax -= drag * vx;
        ay -= drag * vy;
        az -= drag * vz;

        if (!air) {
            // Ski directions in the surface.
            float fx = U.sin(heading), fz = U.cos(heading), dot = fx * nx + fz * nz;
            float tx = fx - dot * nx, ty = -dot * ny, tz = fz - dot * nz;
            float l = 1 / U.sqrt(tx * tx + ty * ty + tz * tz);
            tx *= l; ty *= l; tz *= l;
            float sx = ny * tz - nz * ty, sy = nz * tx - nx * tz, sz = nx * ty - ny * tx;
            float side = vx * sx + vy * sy + vz * sz, ahead = vx * tx + vy * ty + vz * tz;
            // The edges push back against sliding sideways, as hard as the snow allows.
            float gs = ay * sy;
            float need = -side / dt - gs, most = tumbling ? 5 : hold * 1.04f + 1.5f;
            float f = U.clamp(need, -most, most);
            ax += f * sx; ay += f * sy; az += f * sz;
            float slip = U.sat((U.abs(side) - 0.35f) / 6);
            skid += (slip - skid) * U.ease(dt, 0.05f);
            // Gliding. Ploughing through loose snow takes more the faster one goes.
            float press = U.sqrt(G * G + f * f);
            float mu = (U.mix(0.034f, U.mix(0.09f, 0.195f, U.step(6, 13, v)), powder) - 0.012f * c.spec.ice) * wax + (tumbling ? 0.32f : 0) + 0.22f * brake;
            if (finished) mu += 0.10f + 0.20f * U.step(8, 45, z - c.length);
            float fr = v > 0.3f ? mu * press / Math.max(v, 0.3f) : 0;
            ax -= fr * vx; ay -= fr * vy; az -= fr * vz;
            if (push > 0 && v < 14 && !finished) { ax += 4.6f * push * tx; ay += 4.6f * push * ty; az += 4.6f * push * tz; }
            // Come to a stop somewhere: pole along until the hill takes over again.
            slow = v < 3.6f && !finished && !tumbling ? slow + dt : Math.max(0, slow - dt * 2);
            if (slow > 1 && push < 0.2f) { push = 1; ePush = true; }
            // Wedged between rocks: hop over them.
            if (slow > 3.5f) { ax += fx * 2.6f / dt; az += fz * 2.6f / dt; ay += 3.6f / dt; safe = 1.3f; slow = 0; }
            // Too slow for a jump's ramp: step up it, rather than hang there for good.
            if (slow > 1 && ty > 0) { ax += G * ty * tx; ay += G * ty * ty; az += G * ty * tz; }
            if (ahead < 0.5f && !finished && !tumbling) { ax += 1.5f * tx; az += 1.5f * tz; }
            // Falling among the trees, they roll back out towards the run and do not stop in the woods.
            float out = x - c.mid(z), beyond = U.abs(out) - c.half(z) + 1;
            if (tumbling && beyond > 0) { ax += (-Math.signum(out) * 7 - vx) * 2.2f; if (vz < 5) az += 9; }
        } else skid *= 1 - U.ease(dt, 0.1f);

        vx += ax * dt; vy += ay * dt; vz += az * dt;
        x += vx * dt; y += vy * dt; z += vz * dt;
        if (z < -Course.BEFORE + 3) { z = -Course.BEFORE + 3; vz = Math.max(vz, 0); }
        float edge = Course.HALF * Course.CELL - 5, off = x - c.mid(z);
        if (U.abs(off) > edge) { x = c.mid(z) + Math.signum(off) * edge; vx *= 0.9f; }

        // ---- Snow under the skis
        float h = c.height(x, z, ground);
        inv = 1 / U.sqrt(1 + ground[1] * ground[1] + ground[2] * ground[2]);
        nx = -ground[1] * inv; ny = inv; nz = -ground[2] * inv;
        float into = vx * nx + vy * ny + vz * nz;
        float gap = y - h;
        // Legs reach down and keep the skis on the snow over small dips.
        float reach = 2.4f * G * dt;
        if (gap <= 0 || (!air && gap < 0.05f && into < reach)) {
            if (air) {
                eLand = airTime > 0.22f;
                eStrength = -into;
                landing = Math.max(landing, U.sat(-into / 8));
                lastAir = airTime;
                float loss = U.sat((-into - 4) / 16) * 0.18f;
                vx *= 1 - loss; vz *= 1 - loss;
                air = false;
                airTime = 0;
            }
            float g2 = U.clamp(1 - into / (dt * G) * 0.12f, 0, 3);
            load += (g2 * 0.5f + 0.5f / U.cos(U.clamp(lean, -1.1f, 1.1f)) - load) * U.ease(dt, 0.06f);
            vx -= into * nx; vy -= into * ny; vz -= into * nz;
            y = h;
        } else {
            if (!air) { air = true; airTime = 0; eLift = into > 1.2f; }
            airTime += dt;
            load += (0.2f - load) * U.ease(dt, 0.1f);
        }
        float sq = 0.32f * tuck + 0.30f * U.sat(U.abs(lean) / 0.9f) + 0.55f * landing + (air ? 0.12f + 0.45f * U.sat((y - ground[0]) / 0.9f) : 0);
        squat += (sq - squat) * U.ease(dt, 0.09f);

        if (tumbling) {
            tumbleSpin += dt * U.clamp(v, 2, 11) * 0.95f * U.step(1.25f, 0.8f, stateTime) ;
            if (stateTime > 1.25f && !air) {
                state = RIDE;
                stateTime = 0;
                tumbleSpin = 0;
                heading = U.clamp((float) Math.atan2(vx, Math.max(vz, 1)), -0.7f, 0.7f);
                lean = 0;
                push = 1;
                if (v < 5) { vx *= 0.5f; vz = Math.max(vz, 4); }
            }
        }
        if (!tumbling && !finished) touch(c, v, dt);
    }

    /** Runs into trees and other solid things. */
    private void touch(Course c, float v, float dt) {
        // One knock at a time: slipping past the next trunk keeps the ride going.
        safe = Math.max(0, safe - dt);
        for (Course.Thing t : c.solidNear(z)) {
            if (safe > 0 && t.kind == Course.TREE) continue;
            if (slow > 1 && t.kind == Course.TREE) continue;
            float dx = x - t.x, dz = z - t.z, r = t.solid * (t.kind == Course.TREE ? 1 : t.size * 0.8f) + 0.3f, d2 = dx * dx + dz * dz;
            if (d2 > r * r || y - t.y > t.size * 0.7f) continue;
            float d = Math.max(0.01f, U.sqrt(d2)), ux = dx / d, uz = dz / d;
            float vn = vx * ux + vz * uz;
            if (t.kind == Course.SNOWMAN) {
                if (t.hit > 20) {
                    t.hit = 0; t.hitX = vx; t.hitZ = vz;
                    vx *= 0.8f; vz *= 0.8f; bump = 1;
                    eBrush = true; eStrength = 5; eThing = t;
                }
                continue;
            }
            x = t.x + ux * r;
            z = t.z + uz * r;
            if (vn >= 0) continue;
            t.hit = 0; t.hitX = vx; t.hitZ = vz;
            eThing = t;
            eStrength = -vn;
            safe = -vn > 6.5f ? 1.0f : 0.6f;
            // Cloth and stuffing: a glancing touch turns them aside, a square hit bounces them off their feet.
            vx -= 1.32f * vn * ux; vz -= 1.32f * vn * uz;
            if (-vn > 6.5f) {
                state = TUMBLE;
                stateTime = 0;
                tumbleSpin = 0;
                tumbleSide = lean >= 0 ? 1 : -1;
                eTumble = true;
                falls++;
                run = 0;
                vx *= 0.6f; vz = Math.max(vz * 0.6f, 1);
                vy += 1.6f;
            } else {
                eBrush = true;
                bump = 1;
                vx *= 0.9f; vz *= 0.9f;
            }
            return;
        }
    }
}
