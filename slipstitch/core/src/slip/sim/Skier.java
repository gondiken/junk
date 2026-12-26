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
    /** What the person wants of the speed: 1 crouched and flat out, -1 the skis in a plough. */
    public float pace;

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
    /** On a ramp or rail: which, and how far the skis are turned across it for the look. */
    public Course.Thing on;
    public float grind;
    /** Seconds of flying along after a pad or a good landing. */
    public float boost;
    /** 0..1: how far the skis are in a plough. */
    public float plough;
    /** Tricks: 1, 2 turning round to the left or right, 3 over backwards, 4 forwards. Angles for the picture. */
    public int trick, tricks;
    public float trickTime, flip, twirl;
    public boolean eJump, eBoost, eBounce, eTrick, eTrip, eSplash, eRail;
    /** Tricks in the last good landing. */
    public int landed;
    public boolean ePush, eLand, eTumble, eLift, eBrush, eGate, eMiss;
    public float eStrength;
    public Course.Thing eThing;

    private float safe, slow, wantJump, sinceSnow;
    private Course.Thing last;
    private float lastFor;

    /** The upward speed of a jump, and how long one time round takes. */
    public static final float JUMP = 4.7f, FLIP = 0.60f, SPIN = 0.50f;

    /** Asks for a jump: now, or as soon as the skis touch the snow again. */
    public void jump() { if (state == RIDE && !finished) wantJump = 0.16f; }

    /** Starts a trick if there is air enough to get round; says whether. */
    public boolean trick(Course c, int kind) {
        if (!air || state != RIDE || trick != 0 || finished) return false;
        if (left(c) < (kind < 3 ? SPIN : FLIP) * 0.72f) return false;
        trick = kind;
        trickTime = 0;
        return true;
    }

    /** Seconds until the skis touch the snow. */
    public float left(Course c) {
        for (float t = 0.05f; t < 3; t += 0.05f) if (y + vy * t - G * t * t / 2 < c.height(x + vx * t, z + vz * t, null)) return t;
        return 3;
    }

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
        // A strong push with the poles out of the start.
        vz = 8;
        push = 1;
    }

    public void step(Course c, float dt) {
        ePush = eLand = eTumble = eLift = eBrush = eGate = eMiss = eJump = eBoost = eBounce = eTrick = eTrip = eSplash = eRail = false;
        eThing = null;
        stateTime += dt;
        if (state == STAND) return;
        if (!finished) time += dt;
        boost = Math.max(0, boost - dt);
        lastFor += dt;
        wantJump -= dt;
        landing = Math.max(0, landing - dt * 2.4f);
        bump = Math.max(0, bump - dt * 2.2f);
        push = Math.max(0, push - dt * 1.6f);

        float inv = 1 / U.sqrt(1 + ground[1] * ground[1] + ground[2] * ground[2]);
        float nx = -ground[1] * inv, ny = inv, nz = -ground[2] * inv;
        float v = speed();
        float powder = c.powder(x, z);
        boolean tumbling = state == TUMBLE;

        // ---- Turning: the asked direction becomes a lean, and the lean draws the arc.
        float hold = 15.5f * grip * (1 - 0.30f * c.spec.ice) * (1 - 0.22f * powder) * (1 - 0.36f * tuck + 0.30f * plough);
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
        boolean low = !tumbling && bump <= 0 && powder < 0.6f;
        tuck += ((low ? Math.max(0.12f, pace) : 0) - tuck) * U.ease(dt, 0.12f);
        plough += ((tumbling || air ? 0 : Math.max(0, -pace)) - plough) * U.ease(dt, 0.10f);
        float area = U.mix(0.56f, 0.30f, tuck) * cloth * (1 - 0.34f * draft) * (boost > 0 ? 0.6f : 1) + (tumbling ? 0.3f : 0);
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
            float slip = Math.max(U.sat((U.abs(side) - 0.35f) / 6), 0.75f * plough * U.sat(v / 12));
            skid += (slip - skid) * U.ease(dt, 0.05f);
            // Gliding. Ploughing through loose snow takes more the faster one goes.
            float press = U.sqrt(G * G + f * f);
            float mu = (U.mix(0.026f, U.mix(0.08f, 0.25f, U.step(6, 14, v)), powder) - 0.012f * c.spec.ice) * wax + (tumbling ? 0.32f : 0) + 0.22f * brake + 0.50f * plough * U.step(5, 10, v);
            if (on != null && on.kind == Course.RAIL) mu = 0;
            if (finished) mu += 0.10f + 0.20f * U.step(8, 45, z - c.length);
            float fr = v > 0.3f ? mu * press / Math.max(v, 0.3f) : 0;
            ax -= fr * vx; ay -= fr * vy; az -= fr * vz;
            if (push > 0 && v < 16 && !finished) { ax += 6.5f * push * tx; ay += 6.5f * push * ty; az += 6.5f * push * tz; }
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

        if (on != null && on.kind == Course.RAIL && !air) {
            // Sliding along a rail: it holds the skis and hurries them on.
            float sn = U.sin(on.dir), cs = U.cos(on.dir), off = Course.across(on, x, z), v0 = vx * cs - vz * sn, w = -off * 60 - v0 * 14;
            ax = 5.5f * sn + w * cs;
            az = 5.5f * cs - w * sn;
            heading += U.wrap(on.dir - heading) * U.ease(dt, 0.1f);
        }
        else if (!tumbling && !finished) for (Course.Thing t : c.worksNear(z + 12)) if (t.kind == Course.RAIL) {
            // Skis pointed roughly at the end of a rail find it.
            float a = -Course.along(t, x, z) - t.len / 2, cr = Course.across(t, x, z), side = vx * U.cos(t.dir) - vz * U.sin(t.dir);
            if (a < -1 || a > 0.7f * v || U.abs(cr) > 3.6f || U.abs(side) > 0.35f * v) continue;
            float pull = U.clamp(-cr * 9 - side * 4.5f, -16, 16) * (1 - U.step(2.6f, 3.6f, U.abs(cr)));
            ax += pull * U.cos(t.dir);
            az -= pull * U.sin(t.dir);
        }
        grind += ((on != null && on.kind == Course.RAIL ? 1 : 0) - grind) * U.ease(dt, 0.08f);

        vx += ax * dt; vy += ay * dt; vz += az * dt;
        x += vx * dt; y += vy * dt; z += vz * dt;
        if (z < -Course.BEFORE + 3) { z = -Course.BEFORE + 3; vz = Math.max(vz, 0); }
        float edge = Course.HALF * Course.CELL - 5, off = x - c.mid(z);
        if (U.abs(off) > edge) { x = c.mid(z) + Math.signum(off) * edge; vx *= 0.9f; }

        // ---- Snow under the skis
        float h = c.height(x, z, ground);
        Course.Thing was = on;
        on = c.under(x, z, y, h);
        if (on != null) { Course.add(on, x, z, ground); h = ground[0]; }
        if (on != null && on != was && on.kind == Course.RAIL && !tumbling) { eRail = true; }
        inv = 1 / U.sqrt(1 + ground[1] * ground[1] + ground[2] * ground[2]);
        nx = -ground[1] * inv; ny = inv; nz = -ground[2] * inv;
        float into = vx * nx + vy * ny + vz * nz;
        float gap = y - h;
        // Legs reach down and keep the skis on the snow over small dips.
        float reach = 2.4f * G * dt;
        if (gap <= 0 || (!air && gap < 0.05f && into < reach)) {
            sinceSnow = 0;
            if (air) {
                land();
                tumbling = state == TUMBLE;
                eLand = airTime > 0.22f;
                // Loose snow swallows a landing.
                if (eLand && powder > 0.5f && !finished) { vx *= 0.86f; vz *= 0.86f; }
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
            sinceSnow += dt;
            if (!air) { air = true; airTime = 0; eLift = into > 1.2f; }
            airTime += dt;
            load += (0.2f - load) * U.ease(dt, 0.1f);
        }
        // The jump itself: also a moment after the edge of a ramp, when it lifts the most.
        if (wantJump > 0 && state == RIDE && !finished && sinceSnow < 0.12f) {
            float up = Math.max(0, vy - (vx * ground[1] + vz * ground[2]));
            vy += on != null && on.kind == Course.RAMP || air ? 2.6f : Math.max(0, JUMP - up);
            y += 0.06f;
            if (!air) { air = true; airTime = 0; }
            wantJump = 0;
            sinceSnow = 1;
            eJump = true;
        }
        if (trick != 0) {
            float d = trick < 3 ? SPIN : FLIP;
            trickTime += dt;
            float p = U.sat(trickTime / d), a = 2 * U.PI * p * p * (3 - 2 * p);
            flip = trick == 3 ? -a : trick == 4 ? a : 0;
            twirl = trick == 1 ? a : trick == 2 ? -a : 0;
            if (p >= 1) { trick = 0; tricks++; flip = twirl = 0; }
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
        if (!tumbling && !finished) { touch(c, v, dt); meet(c); }
    }

    /** Back on the snow: a trick nearly round counts, one half way ends in a heap. */
    private void land() {
        if (trick != 0) {
            float p = trickTime / (trick < 3 ? SPIN : FLIP);
            trick = 0;
            flip = twirl = 0;
            if (p < 0.70f) { tricks = 0; fall(0.6f); return; }
            tricks++;
        }
        if (tricks == 0) return;
        // The higher the flight, the more a trick gives.
        float more = tricks * (0.25f + 2.8f * U.clamp(airTime - 0.95f, 0, 1.2f)), v = Math.max(1, speed()), k = 1 + Math.min(8, more) / v;
        vx *= k; vy *= k; vz *= k;
        boost = Math.max(boost, 0.7f + 0.25f * more);
        landed = tricks;
        tricks = 0;
        eTrick = true;
    }

    private void fall(float keep) {
        state = TUMBLE;
        stateTime = 0;
        tumbleSpin = 0;
        tumbleSide = lean >= 0 ? 1 : -1;
        eTumble = true;
        falls++;
        run = 0;
        boost = 0;
        vx *= keep;
        vz = Math.max(vz * keep, 1);
        vy += 1.6f;
    }

    /** Things to do on the way: pads, buttons, logs, streams and whatever rolls or waddles across. */
    private void meet(Course c) {
        for (Course.Thing t : c.worksNear(z)) {
            if (t == last && lastFor < 1.5f) continue;
            float a = U.abs(Course.along(t, x, z)), b = U.abs(Course.across(t, x, z)), up = y - t.y;
            switch (t.kind) {
                case Course.PAD:
                    if (air || a > t.len / 2 || b > t.wide / 2) break;
                    met(t);
                    float v = Math.max(4, speed()), k = 1 + 5.0f / v;
                    vx *= k; vy *= k; vz *= k;
                    boost = 1.3f;
                    eBoost = true;
                    break;
                case Course.BUTTON:
                    if (up > 0.7f || a * a + b * b > 2.6f) break;
                    met(t);
                    t.hit = 0;
                    vy += 9.0f - Math.min(0, vy - (vx * ground[1] + vz * ground[2]));
                    y += 0.1f;
                    air = true;
                    airTime = 0;
                    sinceSnow = 1;
                    eBounce = true;
                    break;
                case Course.LOG:
                    if (a > 0.5f || b > t.wide / 2 || y - c.height(x, z, null) > t.high) break;
                    trip(t, 0.50f);
                    break;
                case Course.STREAM:
                    if (air || a > t.len / 2 || b > t.wide / 2) break;
                    met(t);
                    vx *= 0.70f; vz *= 0.70f; vy *= 0.70f;
                    bump = 0.8f;
                    run = 0;
                    eSplash = true;
                    break;
                case Course.BALL: case Course.PENGUIN: case Course.POM: {
                    float dx = x - t.x, dz = z - t.z, dy = y + 0.75f - (t.kind == Course.POM ? t.y : t.y + t.size), r = t.size + 0.38f;
                    if (dx * dx + dz * dz > r * r || U.abs(dy) > r + 0.4f) break;
                    trip(t, t.kind == Course.PENGUIN ? 0.30f : 0.50f);
                    break;
                }
                default:
            }
        }
    }

    private void met(Course.Thing t) { last = t; lastFor = 0; eThing = t; }

    /** Knocked out of balance, but not off the feet. */
    private void trip(Course.Thing t, float loss) {
        met(t);
        t.hit = 0; t.hitX = vx; t.hitZ = vz;
        eStrength = speed() * 0.5f;
        // In the middle of a trick, or crouched and flat out, there is no saving it.
        if (trick != 0 || tuck > 0.62f && t.kind != Course.PENGUIN) { trick = 0; flip = twirl = 0; tricks = 0; fall(1 - loss); return; }
        vx *= 1 - loss; vz *= 1 - loss; vy *= 1 - loss;
        if (!air) vy += 2.0f;
        bump = 1;
        run = 0;
        boost = 0;
        eTrip = true;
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
                trick = tricks = 0;
                flip = twirl = 0;
                fall(0.6f);
            } else {
                eBrush = true;
                bump = 1;
                vx *= 0.9f; vz *= 0.9f;
            }
            return;
        }
    }
}
