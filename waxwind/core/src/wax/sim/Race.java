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
    /** How kind the wind is to each rival: a little more to one far behind the player, a little less to one far ahead. */
    private final float[] pull;
    private float pullWait;
    private float started;
    /** What a good sailor sees of the way to each gate, made when somebody first looks. */
    private Route[] routes;
    private int routeTurn;
    private boolean shy;
    private float[] markWait, turned;
    /** Seconds each boat has lost, by cause; gains count below zero. Together they are the difference between two boats. */
    public static final int START = 0, WATER = 1, BLOCKED = 2, TURNS = 3, WAY = 4, FOULS = 5, CREW = 6, CURRENT = 7, WAVES = 8, CAUSES = 9;
    public final float[][] lost;
    private final float[] wasLeft, sinceTurn;
    /** In a lesson every boat gets the same wind, however far behind. */
    public boolean even;
    private float weigh;
    public Listener listener;
    private final float[] lastAcross, lastAlong, bumpWait, side;
    public static final float COUNTDOWN = 8;

    public Race(Course c, Wind w, float[] wits, int hunters, boolean running, boolean strict) {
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
        pull = new float[n];
        java.util.Arrays.fill(pull, 1);
        markWait = new float[n];
        turned = new float[n];
        java.util.Arrays.fill(turned, -9);
        lost = new float[n][CAUSES];
        wasLeft = new float[n];
        sinceTurn = new float[n];
        java.util.Arrays.fill(sinceTurn, 9);
        for (int i = 0; i < n; i++) {
            Boat b = boats[i] = new Boat();
            b.mine = w.add(b);
            if (i > 0) rivals[i - 1] = new Rival(b, wits[i - 1], i <= hunters, i);
        }
        for (int i = 0; i < n; i++) {
            // From a standing start the player has the end with free wind; in the running ones the middle.
            float slot = running ? (i + 1) / 2 * (i % 2 == 1 ? 1 : -1) : ((n - 1) / 2f - i) * (c.gates[0].x >= 0 ? 1 : -1);
            float gap = running ? 9 : Math.min(6.2f, (c.line.half * 2 - 5) / Math.max(1, n - 1));
            boats[i].place(slot * gap, running ? -15 - (i % 2) * 6 : -6.0f, (float) Math.toRadians(running || c.gates[0].x >= 0 ? 50 : -50));
            if (c.gates[0].y < 25 && !running) boats[i].heading = boats[i].aim = (float) Math.atan2(c.gates[0].x, c.gates[0].y);
            lastAcross[i] = across(i, c.line);
            boats[i].step(w, c, 0, 0.01f);
            boats[i].boom = -boats[i].felt;
        }
    }

    /** The water before a gate as a good sailor reads it. */
    public Route route(int gate) {
        if (routes == null) routes = new Route[course.gates.length];
        if (routes[gate] == null) routes[gate] = new Route(this, gate);
        return routes[gate];
    }

    /** Keeps the gates that boats are making for up to date, a few rows at a time. */
    private void scan() {
        if (routes == null) return;
        int k = routeTurn++ % routes.length;
        if (routes[k] == null) return;
        for (int i = 0; i < boats.length; i++) if (place[i] == 0 && Math.max(0, passed[i]) == k) {
            routes[k].work(routes.length);
            return;
        }
    }

    /** Finished boats are out of everybody's way. */
    public boolean out(Boat b) { return place[index(b)] > 0; }

    private float across(int i, Course.Gate g) { return g.across(boats[i].x, boats[i].y); }

    public int index(Boat b) {
        for (int i = 0; i < boats.length; i++) if (boats[i] == b) return i;
        return -1;
    }

    /** How many gates a boat has behind it. */
    public int leg(Boat b) { return Math.max(0, passed[index(b)]); }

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
        for (Boat b : boats) {
            b.waiting = false;
            // The crews row until the sail draws.
            b.row = 4;
        }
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
        if (state == SAIL && place[0] == 0 && !even) gather(dt);
        scan();
        drift(course.line, dt);
        for (Course.Gate g : course.gates) drift(g, dt);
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
                else if (passed[i] < 0 && !early[i] && b.y < 1.5f && time - started < 5) line(b);
                else rivals[i - 1].think(this, dt);
            }
            boolean right = U.wrap(b.airFrom - b.heading) > 0;
            keep(b);
            // The last one out gets a kinder wind home.
            b.help = done >= boats.length - 1 && boats.length > 1 ? 1.4f : i == 0 ? 1 : pull[i];
            b.step(wind, course, time, dt);
            if (!b.waiting && right != U.wrap(b.airFrom - b.heading) > 0 && b.spin <= 0) event(TACK, b, b.x, b.y);
            edges(i, dt);
            if (state == SAIL) gates(i);
            if (state == SAIL && place[i] == 0) account(i, dt);
        }
        if (state == SAIL && (weigh += dt) >= 0.25f) weigh = 0;
        contacts(dt);
    }

    /** Before a running start: come up to the line so that it is reached as the last bead goes out. */
    private void queue(Rival r, float dt) {
        Boat b = r.boat;
        int i = index(b);
        float late = 0.05f + (1 - r.wit) * 1.6f + 0.15f * (i % 3);
        float v = Math.max(2.2f, Polar.speed(Polar.up(b.airSpeed), b.airSpeed) * U.cos(Polar.up(b.airSpeed)));
        // Slower at first, and slower still when the bow has to come round.
        float need = (-b.y - 1) / (v * 0.86f) + 1.2f * U.sat((4.5f - b.speed) / 3);
        if (need + 0.3f < clock + late || b.y > -4 && clock > 1.2f) {
            // Too soon: sail along behind the line instead of at it.
            b.hug = 0;
            b.aim = b.airFrom + (b.x > 6 ? -1.75f : b.x < -6 ? 1.75f : U.sin(b.heading) >= 0 ? 1.75f : -1.75f);
        } else line(b);
    }

    /** Up to the start line, close to the wind on the side that still meets it between its buoys. */
    private void line(Boat b) {
        float room = course.line.half - 2.5f;
        int now = b.hug != 0 ? b.hug : U.wrap(b.airFrom - b.heading) > 0 ? 1 : -1;
        int want = U.abs(meets(b, now)) < room ? now : U.abs(meets(b, -now)) < room ? -now : b.x > 0 ? 1 : -1, i = index(b);
        // Every turn costs way, so one is made only now and then.
        if (want != now && time - turned[i] < 4) want = now;
        if (want != now) turned[i] = time;
        b.hug = want;
    }

    /** Where on the start line a boat arrives, close to the wind over the given side. With it over the right side it goes to the left. */
    private static float meets(Boat b, int side) {
        return b.x + Math.max(0, 1 - b.y) * (float) Math.tan(U.clamp(b.airFrom - side * (Polar.up(b.airSpeed) + Polar.LEEWAY), -1.3f, 1.3f));
    }

    /** Before a boat runs out of the sea its course is laid along the hem, the way it points already. */
    private void keep(Boat b) {
        float m = 7.5f, up = Polar.up(b.airSpeed), h = b.aim, sh = U.sin(h), ch = U.cos(h);
        b.bounded = false;
        if (b.y < course.bottom + m && ch < -0.05f) h = Math.signum(sh == 0 ? 1 : sh) * 1.50f;
        else if (b.y > course.top - m && ch > 0.05f) h = Math.signum(sh == 0 ? 1 : sh) * 1.66f;
        // Having turned from a side the player's boat holds that tack well clear of it, in one long leg.
        if (b == boats[0] && U.abs(b.x) > course.side - m) shy = true;
        if (U.abs(boats[0].x) < course.side - 24) shy = false;
        float near = b == boats[0] && shy ? 24 : m;
        boolean right = b.x > course.side - near && U.sin(h) > 0.05f, left = b.x < -course.side + near && U.sin(h) < -0.05f;
        if (right || left) {
            int s = right ? 1 : -1;
            // Up the wind the other tack leads away from the side; down the wind the boat runs along it.
            if (U.cos(h) > -0.2f && b.y < course.top - m) h = b.airFrom - s * up;
            else h = s * (U.PI + 0.12f);
            if (b.y < course.bottom + m && U.cos(h) < 0) h = -s * 1.45f;
        }
        if (h == b.aim) return;
        b.bounded = true;
        b.bound = U.wrap(h);
    }

    /** Nobody leaves the cloth; islands push boats off, buoys nudge them. */
    private void edges(int i, float dt) {
        Boat b = boats[i];
        float m = 2.5f;
        float ox = U.abs(b.x) - (course.side - m);
        if (ox > 0) b.x -= Math.signum(b.x) * ox;
        b.y = U.clamp(b.y, course.bottom + m, course.top - m);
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
        markWait[i] -= dt;
        buoys(i, course.line, dt);
        for (Course.Gate g : course.gates) buoys(i, g, dt);
    }

    /** A buoy is a solid thing of rattan on a long line: hull and floats knock against it and push it aside. */
    private void buoys(int i, Course.Gate g, float dt) {
        Boat b = boats[i];
        float fx = U.sin(b.heading), fy = U.cos(b.heading);
        for (int k = 0; k < 2; k++) {
            float dx = g.buoy(k, false) - b.x, dy = g.buoy(k, true) - b.y;
            if (dx * dx + dy * dy > 16) continue;
            // Nearest place on the boat, taken as a broad beam from bow to stern.
            float along = U.clamp(dx * fx + dy * fy, -2.0f, 2.0f), nx = dx - fx * along, ny = dy - fy * along, d = U.sqrt(nx * nx + ny * ny), in = 1.65f - d;
            if (in <= 0 || d < 1e-3f) continue;
            nx /= d;
            ny /= d;
            // The buoy gives most of the way, so it can stop nobody; it costs speed.
            g.off[k * 2] += nx * in;
            g.off[k * 2 + 1] += ny * in;
            float close = b.gx * nx + b.gy * ny;
            if (close > 0) shove(b, -nx * close * 1.6f * dt, -ny * close * 1.6f * dt);
            if (close > 0.5f && markWait[i] <= 0) {
                shove(b, -nx * close * 0.45f, -ny * close * 0.45f);
                event(BUMP, b, g.buoy(k, false), g.buoy(k, true));
            }
            markWait[i] = 1.5f;
        }
    }

    private void drift(Course.Gate g, float dt) {
        for (int k = 0; k < 4; k++) g.off[k] -= g.off[k] * Math.min(1, 0.9f * dt);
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
            way(i, time - started);
            event(FINISH, b, b.x, b.y);
        } else {
            lastAcross[i] = across(i, course.gates[passed[i]]);
            event(GATE, b, b.x, b.y);
        }
    }

    /** A boat held up by another one, which lies towards n, bears away from it and slides along its side. */
    private void apart(Boat b, float nx, float ny, float dt) {
        if (b.speed > 1.4f || b.waiting) return;
        float side = U.cos(b.heading) * nx - U.sin(b.heading) * ny > 0 ? -1 : 1;
        b.x += U.cos(b.heading) * side * 0.9f * dt;
        b.y -= U.sin(b.heading) * side * 0.9f * dt;
        // Then the finger has its say again for a while, whatever still touches.
        if (b.fend > -1.5f || b.spin > 0) return;
        b.fend = 1.2f;
        b.fendTo = U.wrap(b.heading + side * 0.8f);
    }

    private void contacts(float dt) {
        int n = boats.length;
        for (int k = 0; k < bumpWait.length; k++) bumpWait[k] -= dt;
        if (state == WAIT) return;
        for (int i = 0; i < n; i++) for (int j = i + 1; j < n; j++) {
            Boat a = boats[i], b = boats[j];
            float dx = b.x - a.x, dy = b.y - a.y;
            if (dx * dx + dy * dy > 70 || place[i] > 0 && place[j] > 0 && i != 0) continue;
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
            // While two hulls still rub it is one bump, and one fault.
            bumpWait[i * n + j] = Math.max(bumpWait[i * n + j], bumpWait[i * n + j] > 0 ? 1.2f : -1);
            float close = (b.gx - a.gx) * nx + (b.gy - a.gy) * ny;
            if (close < 0) {
                shove(a, nx * close * 0.5f, ny * close * 0.5f);
                shove(b, -nx * close * 0.5f, -ny * close * 0.5f);
            }
            apart(a, nx, ny, dt);
            apart(b, -nx, -ny, dt);
            if (close < -0.5f && bumpWait[i * n + j] <= 0) {
                bumpWait[i * n + j] = 3;
                if (place[i] == 0 && place[j] == 0) event(BUMP, a, px, py);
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

    /** Books what a boat gains and loses against one that sails the straight way in an even wind. */
    private void account(int i, float dt) {
        Boat b = boats[i];
        float[] l = lost[i];
        sinceTurn[i] = U.abs(b.turn) > 0.30f ? 0 : sinceTurn[i] + dt;
        if (b.waiting || early[i] || passed[i] < 0) l[START] += dt;
        else if (b.spin > 0) l[FOULS] += dt;
        else {
            // A share of the wind that is missing costs about the same share of the time.
            float open = b.airSpeed / Math.max(0.05f, 1 - b.lee) / wind.base, air = b.airSpeed / wind.base, full = U.sqrt(Math.max(0.05f, b.skill * b.help));
            float slow = air * (full - Math.max(0, b.speed) / Math.max(0.5f, Polar.speed(b.heading - b.airFrom, b.airSpeed)));
            l[WATER] += (1 - open) * dt;
            l[BLOCKED] += (open - air) * dt;
            l[CREW] += air * (1 - full) * dt;
            if (sinceTurn[i] < 4) l[TURNS] += Math.max(0, slow) * dt;
            else if (course.swell > 0) l[WAVES] += slow * dt;
            float stream = course.tide(b.x);
            Course.Gate g = next(b);
            if (stream != 0 && g != null) {
                float dx = g.x - b.x, dy = g.y - b.y, d = Math.max(1, U.sqrt(dx * dx + dy * dy));
                l[CURRENT] -= stream * dy / d * Polar.time(dx, dy, wind.angle(), wind.base) / d * dt;
            }
        }
        // What is left over is the way it chose.
        if (weigh + dt < 0.25f && place[i] == 0) return;
        way(i, time - started + left(i));
    }

    private void way(int i, float all) {
        float[] l = lost[i];
        float known = 0;
        for (int k = 0; k < CAUSES; k++) if (k != WAY) known += l[k];
        if (passed[i] >= 0 && wasLeft[i] == 0) wasLeft[i] = all - known;
        l[WAY] = passed[i] < 0 ? 0 : all - known - wasLeft[i];
    }

    /** Seconds of sailing a boat still has before it, by the straight way through its gates. */
    public float left(int i) {
        if (place[i] > 0) return 0;
        float x = boats[i].x, y = boats[i].y, t = 0, from = wind.angle();
        for (int k = Math.max(0, passed[i]); k < course.gates.length; k++) {
            Course.Gate g = course.gates[k];
            float room = Math.max(1, g.half - 2), al = U.clamp(g.along(x, y), -room, room), gx = g.x + g.ux * al, gy = g.y + g.uy * al;
            t += Polar.time(gx - x, gy - y, from, wind.base);
            x = gx;
            y = gy;
        }
        return t;
    }

    /** Seconds between the player and the first boat, or the second when the player was first; -1 while that is not known. */
    public float gap() {
        for (int i = 1; i < boats.length; i++) if (place[0] > 0 && place[i] == (place[0] == 1 ? 2 : 1)) return U.abs(finish[0] - finish[i]);
        return -1;
    }

    /** Keeps the fleet together, so that there is always somebody to race; it never lifts a rival past the player. */
    private void gather(float dt) {
        if ((pullWait -= dt) > 0) return;
        pullWait = 0.5f;
        float me = left(0);
        for (int i = 1; i < boats.length; i++) {
            float behind = left(i) - me - 1.5f - (i - 1) * 1.6f;
            pull[i] += (1 + U.clamp(behind * 0.05f, -0.10f, 0.50f) - pull[i]) * 0.3f;
        }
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
