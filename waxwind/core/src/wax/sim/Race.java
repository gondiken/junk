package wax.sim;

/** One race: boats, gates, contacts and places. boats[0] is the player's. */
public final class Race {
    public static final int WAIT = 0, COUNT = 1, SAIL = 2;
    /** What happened since the last look, for sound and pictures. */
    public static final int GO = 1, GATE = 2, BUMP = 3, FOUL = 4, FINISH = 5, EARLY = 6, BEAT = 7, GROUND = 8, TACK = 9;

    public interface Listener {
        void event(int kind, Boat boat, float x, float y);
    }

    public final Course course;
    public final Wind wind;
    public final Boat[] boats;
    public final Rival[] rivals;
    /** Gates passed by each boat, their places when finished (0 while racing) and their times. */
    public final int[] passed, place;
    public final float[] finish;
    /** A running start: boats sail behind the line while the beads go out, and an early one must come back. */
    public final boolean running, strict;
    public final boolean[] early;
    public int state = WAIT, done;
    public float time, clock;
    private float started;
    public Listener listener;
    private final float[] lastAcross, lastAlong, bumpWait, side;
    public static final float COUNTDOWN = 8;

    public Race(Course c, Wind w, float[] wits, boolean hunters, boolean running, boolean strict) {
        course = c;
        wind = w;
        this.running = running;
        this.strict = strict;
        int n = wits.length + 1;
        boats = new Boat[n];
        rivals = new Rival[n - 1];
        passed = new int[n];
        place = new int[n];
        finish = new float[n];
        early = new boolean[n];
        lastAcross = new float[n];
        lastAlong = new float[n];
        bumpWait = new float[n * n];
        side = new float[n];
        for (int i = 0; i < n; i++) {
            Boat b = boats[i] = new Boat();
            b.mine = w.add(b);
            if (i > 0) rivals[i - 1] = new Rival(b, wits[i - 1], hunters && i == 1, i);
        }
        for (int i = 0; i < n; i++) {
            // From a standing start the player has the end with free wind; in the running ones the middle.
            float slot = running ? (i + 1) / 2 * (i % 2 == 1 ? 1 : -1) : ((n - 1) / 2f - i) * (c.gates[0].x >= 0 ? 1 : -1);
            float gap = running ? 9 : Math.min(6.2f, (c.line.half * 2 - 5) / Math.max(1, n - 1));
            boats[i].place(slot * gap, running ? -24 - (i % 2) * 9 : -6.0f, (float) Math.toRadians(running || c.gates[0].x >= 0 ? 50 : -50));
            if (c.gates[0].y < 25 && !running) boats[i].heading = boats[i].aim = (float) Math.atan2(c.gates[0].x, c.gates[0].y);
            lastAcross[i] = across(i, c.line);
            boats[i].step(w, c, 0, 0.01f);
            boats[i].boom = -boats[i].felt;
        }
    }

    /** Finished boats are out of everybody's way. */
    public boolean out(Boat b) { return place[index(b)] > 0; }

    private float across(int i, Course.Gate g) { return g.across(boats[i].x, boats[i].y); }

    public int index(Boat b) {
        for (int i = 0; i < boats.length; i++) if (boats[i] == b) return i;
        return -1;
    }

    /** True while a boat has to stay behind the start line. */
    public boolean holds(Boat b) { return state == COUNT && clock < 0.4f || early[index(b)]; }

    /** The gate a boat makes for: the start line while it has not started properly; null when it has finished. */
    public Course.Gate next(Boat b) {
        int i = index(b);
        if (state == COUNT || early[i] || passed[i] < 0) return course.line;
        return passed[i] < course.gates.length ? course.gates[passed[i]] : null;
    }

    /** The first touch. */
    public void begin() {
        if (state != WAIT) return;
        time = 0;
        for (Boat b : boats) b.waiting = false;
        if (running) {
            state = COUNT;
            clock = COUNTDOWN;
            for (int i = 0; i < rivals.length; i++) {
                rivals[i].begin(0);
            }
            return;
        }
        go();
        // The others need a moment to notice.
        for (int i = 0; i < rivals.length; i++) {
            Rival r = rivals[i];
            r.begin(0);
            r.boat.waiting = true;
            side[i + 1] = 0.25f + (1 - r.wit) * 1.1f + 0.15f * i;
        }
    }

    private void go() {
        state = SAIL;
        started = time;
        for (int i = 0; i < boats.length; i++) {
            if (running && boats[i].y > 0) early[i] = true;
            passed[i] = running ? -1 : 0;
            lastAcross[i] = across(i, course.line);
        }
        event(GO, boats[0], 0, 0);
        if (early[0]) event(EARLY, boats[0], boats[0].x, 0);
    }

    private void event(int k, Boat b, float x, float y) { if (listener != null) listener.event(k, b, x, y); }

    public void step(float dt) {
        int n = (int) Math.ceil(dt * 120);
        for (int i = 0; i < n; i++) tick(dt / n);
    }

    private void tick(float dt) {
        time += dt;
        wind.set(time);
        if (state == COUNT) {
            float b = clock;
            clock -= dt;
            if ((int) Math.ceil(b) != (int) Math.ceil(clock) && clock > 0) event(BEAT, null, 0, 0);
            if (clock <= 0) go();
        }
        for (int i = 0; i < boats.length; i++) {
            Boat b = boats[i];
            if (state == SAIL && b.waiting && i > 0 && (side[i] -= dt) <= 0) b.waiting = false;
            if (i > 0 && state != WAIT) {
                if (state == COUNT) queue(rivals[i - 1], dt);
                else rivals[i - 1].think(this, dt);
            }
            boolean right = U.wrap(b.airFrom - b.heading) > 0;
            b.step(wind, course, time, dt);
            if (!b.waiting && right != U.wrap(b.airFrom - b.heading) > 0 && b.spin <= 0) event(TACK, b, b.x, b.y);
            edges(i, dt);
            if (state == SAIL) gates(i);
        }
        contacts(dt);
    }

    /** Before a running start: come up to the line so that it is reached as the last bead goes out. */
    private void queue(Rival r, float dt) {
        Boat b = r.boat;
        int i = index(b);
        float late = 0.05f + (1 - r.wit) * 1.6f + 0.15f * (i % 3);
        float v = Math.max(2.2f, Polar.speed(Polar.up(b.airSpeed), b.airSpeed) * U.cos(Polar.up(b.airSpeed)));
        float need = (-b.y - 1) / v;
        int s = b.x > course.line.half * 0.6f ? 1 : b.x < -course.line.half * 0.6f ? -1 : b.hug != 0 ? b.hug : i % 2 == 0 ? 1 : -1;
        if (need + 0.5f < clock + late) {
            // Too soon: sail along behind the line instead of at it.
            b.hug = 0;
            b.aim = b.airFrom + (b.x > 6 ? -1.75f : b.x < -6 ? 1.75f : U.sin(b.heading) >= 0 ? 1.75f : -1.75f);
        } else b.hug = s;
    }

    /** The hem of the cloth turns boats back, islands push them off, buoys nudge them. */
    private void edges(int i, float dt) {
        Boat b = boats[i];
        float m = 2.5f;
        float ox = U.abs(b.x) - (course.side - m);
        if (ox > 0) {
            b.x -= Math.signum(b.x) * ox;
            if (b.gx * b.x > 0) {
                b.speed *= 0.995f;
                if (U.sin(b.heading) * b.x > 0) turnIn(b, b.x > 0 ? 1 : -1);
            }
        }
        if (b.y > course.top - m) {
            b.y = course.top - m;
            if (U.cos(b.heading) > 0) { b.hug = 0; b.aim = U.sin(b.heading) > 0 ? 2.0f : -2.0f; }
        } else if (b.y < course.bottom + m) {
            b.y = course.bottom + m;
            if (U.cos(b.heading) < 0) { b.hug = 0; b.aim = U.sin(b.heading) > 0 ? 1.0f : -1.0f; }
        }
        // A boat that lies still at the edge is paddled round, wherever its sailor would rather go.
        boolean foot = b.y <= course.bottom + m + 0.01f, head = b.y >= course.top - m - 0.01f;
        if ((ox > -0.01f || foot || head) && b.speed < 1.1f && b.fend <= 0 && !b.waiting) {
            b.fend = 1.8f;
            b.fendTo = (float) Math.atan2(ox > -0.01f ? -b.x : U.sin(b.heading) * 20, foot ? 20 : head ? -20 : U.cos(b.heading) * 10);
        }
        for (Course.Island l : course.islands) {
            float dx = b.x - l.x, dy = b.y - l.y, d = U.sqrt(dx * dx + dy * dy), q = l.r + 1.7f;
            if (d < q) {
                float nx = dx / d, ny = dy / d, in = b.gx * nx + b.gy * ny;
                b.x = l.x + nx * q;
                b.y = l.y + ny * q;
                if (in < -0.8f && bumpWait[i * boats.length + i] <= 0) {
                    event(GROUND, b, l.x + nx * l.r, l.y + ny * l.r);
                    bumpWait[i * boats.length + i] = 1.2f;
                }
                if (in < 0) {
                    b.speed *= 0.96f;
                    // The shore turns the bow along itself.
                    float along = (float) Math.atan2(nx, ny), e = U.wrap(b.heading - along);
                    // Slower than the helm turns, and never holding the bow in the wind.
                    if (U.abs(e) > U.PI / 2 + 0.05f && b.speed > 1) b.heading = U.wrap(b.heading - Math.signum(e) * 0.004f);
                    if (b.speed < 1.1f && b.fend <= 0) {
                        b.fend = 1.6f;
                        b.fendTo = along - Math.signum(U.wrap(along - b.heading)) * 0.7f;
                    }
                    b.slip += 0.6f * dt * 8 * (U.cos(b.heading) * nx - U.sin(b.heading) * ny);
                }
            }
        }
        if (state == WAIT) return;
        buoys(b, course.line);
        for (Course.Gate g : course.gates) buoys(b, g);
    }

    private void turnIn(Boat b, int s) {
        boolean up = U.abs(U.wrap(b.heading - b.airFrom)) < 1.6f;
        if (up && b.airSpeed > 0) b.hug = s > 0 ? 1 : -1;
        else { b.hug = 0; b.aim = b.airFrom - s * 2.4f; }
    }

    private void buoys(Boat b, Course.Gate g) {
        for (int k = 0; k < 2; k++) {
            float dx = b.x - g.end(k, false), dy = b.y - g.end(k, true), d = dx * dx + dy * dy;
            if (d < 1.5f * 1.5f && d > 1e-4f) {
                // It slides off along the hull, to the side it is already on.
                float sx = U.cos(b.heading), sy = -U.sin(b.heading), s = dx * sx + dy * sy >= 0 ? 0.03f : -0.03f;
                b.x += sx * s;
                b.y += sy * s;
                b.speed *= 0.998f;
            }
        }
    }

    private void gates(int i) {
        if (place[i] > 0) return;
        Boat b = boats[i];
        Course.Gate g = early[i] || passed[i] < 0 ? course.line : course.gates[passed[i]];
        float a = across(i, g), l = g.along(b.x, b.y);
        boolean crossed = a * lastAcross[i] <= 0 && a != lastAcross[i] && U.abs(l) < g.half + 1.2f && U.abs(a) < 4;
        lastAcross[i] = a;
        if (early[i]) {
            // Back behind the line is enough; then it counts like any other start.
            if (a < 0) { early[i] = false; passed[i] = -1; }
            return;
        }
        if (!crossed || passed[i] < 0 && a < 0) return;
        passed[i]++;
        if (passed[i] == course.gates.length) {
            place[i] = ++done;
            finish[i] = time;
            event(FINISH, b, b.x, b.y);
        } else {
            lastAcross[i] = across(i, course.gates[passed[i]]);
            event(GATE, b, b.x, b.y);
        }
    }

    private void contacts(float dt) {
        int n = boats.length;
        for (int k = 0; k < bumpWait.length; k++) bumpWait[k] -= dt;
        if (state == WAIT) return;
        for (int i = 0; i < n; i++) for (int j = i + 1; j < n; j++) {
            Boat a = boats[i], b = boats[j];
            float dx = b.x - a.x, dy = b.y - a.y;
            if (dx * dx + dy * dy > 70 || place[i] > 0 || place[j] > 0) continue;
            // Each hull is three discs from bow to stern.
            float bestIn = 0, nx = 0, ny = 0, px = 0, py = 0;
            for (int p = -1; p <= 1; p++) for (int q = -1; q <= 1; q++) {
                float ax = a.x + U.sin(a.heading) * p * 2, ay = a.y + U.cos(a.heading) * p * 2;
                float bx = b.x + U.sin(b.heading) * q * 2, by = b.y + U.cos(b.heading) * q * 2;
                float ex = bx - ax, ey = by - ay, e = U.sqrt(ex * ex + ey * ey), r = (p == 0 ? 1.9f : 1.2f) + (q == 0 ? 1.9f : 1.2f), in = r - e;
                if (in > bestIn && e > 1e-3f) {
                    bestIn = in;
                    nx = ex / e;
                    ny = ey / e;
                    px = (ax + bx) / 2;
                    py = (ay + by) / 2;
                }
            }
            if (bestIn <= 0) continue;
            float s = Math.min(bestIn, 3 * dt + bestIn * 0.10f) / 2;
            a.x -= nx * s;
            a.y -= ny * s;
            b.x += nx * s;
            b.y += ny * s;
            float close = (b.gx - a.gx) * nx + (b.gy - a.gy) * ny;
            if (close < 0) {
                shove(a, nx * close * 0.5f, ny * close * 0.5f);
                shove(b, -nx * close * 0.5f, -ny * close * 0.5f);
            }
            if (close < -0.5f && bumpWait[i * n + j] <= 0) {
                bumpWait[i * n + j] = 3;
                event(BUMP, a, px, py);
                // The crowd at the start only bumps; from then on the rules hold.
                if (strict && state == SAIL && time > started + 7 && place[i] == 0 && place[j] == 0 && a.spin <= 0 && b.spin <= 0) {
                    boolean yes = Rules.yields(a, b);
                    Boat f = yes ? a : b;
                    f.spin = 2 * U.PI;
                    f.spinSide = (yes ? 1 : -1) * ((U.cos(f.heading) * nx - U.sin(f.heading) * ny) > 0 ? -1 : 1);
                    event(FOUL, f, f.x, f.y);
                }
            }
        }
    }

    private static void shove(Boat b, float ix, float iy) {
        b.speed += ix * U.sin(b.heading) + iy * U.cos(b.heading);
        b.slip += ix * U.cos(b.heading) - iy * U.sin(b.heading);
        b.gx += ix;
        b.gy += iy;
    }

    /** How far along the course a boat is: gates first, then the time left to the next. */
    public float progress(int i) {
        if (place[i] > 0) return 1e6f - place[i];
        Course.Gate g = next(boats[i]);
        float room = Math.max(1, g.half - 2), al = U.clamp(g.along(boats[i].x, boats[i].y), -room, room);
        return passed[i] * 1000 - Polar.time(g.x + g.ux * al - boats[i].x, g.y + g.uy * al - boats[i].y, wind.angle(), wind.base);
    }

    /** Place of a boat right now, 1 for the lead. */
    public int rank(int i) {
        int r = 1;
        float p = progress(i);
        for (int k = 0; k < boats.length; k++) if (k != i && progress(k) > p) r++;
        return r;
    }

    /** Puts the boats still at sea in order once the player is in. */
    public int[] order() {
        Integer[] o = new Integer[boats.length];
        for (int i = 0; i < o.length; i++) o[i] = i;
        final float[] p = new float[o.length];
        for (int i = 0; i < p.length; i++) p[i] = progress(i);
        java.util.Arrays.sort(o, new java.util.Comparator<Integer>() {
            public int compare(Integer a, Integer b) { return Float.compare(p[b], p[a]); }
        });
        int[] r = new int[o.length];
        for (int i = 0; i < r.length; i++) r[i] = o[i];
        return r;
    }
}
