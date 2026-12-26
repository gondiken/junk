package fish.sim;

/**
 * The water with everything in it. No chance is involved: the same fingers give the same fish. Depth y grows downwards from the
 * surface at 0.
 */
public final class Pond {
    /** What happened since the last look, for sounds and pictures. */
    public static final int SPLASH = 0, NIBBLE = 1, BITE = 2, HOOK = 3, MISS = 4, SNAP = 5, SLIP = 6, LEAP = 7, FALL = 8, LAND = 9, STARTLE = 10, RUN = 11,
        THROW = 12, TANGLE = 13, STOLEN = 14, WIN = 15, LOSE = 16, NOTICE = 17, PLOP = 18, SNIP = 19, TIRED = 20, STING = 21, TURN = 22, MISSED = 23, SHAKEN = 24, EARLY = 25, HELD = 26, SLACK = 27, LOOSE = 28, SPENT = 29, TANGLED = 30, SCARED = 31, FORCED = 32;

    public final Water water;
    public final float W, D;
    public final Fish[] fish;
    public final Tackle[] tackle;
    public final Tackle you;
    public float time;
    /** Still wanted, by place in water.want. */
    public final int[] left;
    /** 0 going on, 1 won, -1 lost. */
    public int over;
    public float overT;

    public final int[] event = new int[64];
    public final float[] eventX = new float[64], eventY = new float[64];
    public final int[] eventWho = new int[64];
    public int events;

    public final float[] crabX, crabGrip, jellyX, jellyY;

    /** The catch of each boat in a contest, heaviest first; all of it counts. */
    public final Fish[][] best = new Fish[2][15];

    public Pond(Water w, float width) {
        water = w;
        W = width;
        hole = 2.6f + 0.5f * Math.max(0, W - 6.8f);
        D = w.deep;
        int n = 0;
        for (int[] f : w.fish) n += f[1];
        fish = new Fish[n];
        n = 0;
        for (int[] f : w.fish)
            for (int i = 0; i < f[1]; i++, n++) {
                Kind k = Kind.ALL[f[0]];
                float s = f[2] / 100f * (1 - 0.10f * (i % 3)), size = k.size * s;
                float x = W * (0.12f + 0.80f * ((i + 0.5f) / f[1] * 0.75f + 0.25f * U.hash(w.seed * 31 + n))) + 0.10f * W * (U.hash(n + w.seed) - 0.5f);
                if (f[1] == 1) x = W * (0.42f + 0.44f * U.hash(w.seed * 17 + n * 5));
                if (f.length > 3) x = W * f[3] / 100f;
                float y = size * 0.35f + (D - size * 0.5f) * k.depth + 0.8f * (U.hash(w.seed * 5 + n * 3) - 0.5f);
                x = U.clamp(x, size * 0.6f, W - size * 0.6f);
                fish[n] = new Fish(n, k, s, x, U.clamp(y, size * 0.3f, bed(x) - size * 0.22f));
            }
        tackle = new Tackle[w.contest() ? 2 : 1];
        for (int i = 0; i < tackle.length; i++) {
            Tackle t = tackle[i] = new Tackle(i);
            t.seatX = W * (i == 0 ? w.seat : 1 - w.seat);
            t.dir = t.side = t.wantSide = i == 0 ? 1 : -1;
            t.lures = w.contest() ? w.hooks : w.lures;
            t.lure = w.box[0];
            t.lift = 0.3f;
            rest(t);
        }
        you = tackle[0];
        left = new int[w.want.length];
        for (int i = 0; i < left.length; i++) left[i] = w.want[i][1];
        crabX = new float[w.crabs];
        crabGrip = new float[w.crabs];
        for (int i = 0; i < w.crabs; i++) crabX[i] = W * (0.4f + 0.45f * (i + 0.5f) / w.crabs);
        jellyX = new float[w.jellies];
        jellyY = new float[w.jellies];
        for (int i = 0; i < w.jellies; i++) {
            jellyX[i] = W * (0.4f + 0.5f * U.hash(i * 9 + w.seed));
            jellyY[i] = D * (0.25f + 0.4f * (i + 0.5f) / w.jellies);
        }
    }

    public float bed(float x) {
        float u = x / W;
        // Even its hollows lie above the row of lures to choose from.
        return D - 0.62f - 0.26f * (1 + U.sin(u * 5.1f + water.seed)) - 0.11f * (1 + U.sin(u * 11 + water.seed * 2));
    }

    /** The water's push at a depth: strongest near the surface. */
    public float flow(float y) { return water.flow * (1 - 0.65f * U.sat(y / D)); }

    /** How high the sea lifts the boat now. */
    public float swell() { return water.swell * U.sin(time * 1.25f); }

    void tell(int what, float x, float y, int who) {
        if (events == event.length) return;
        event[events] = what;
        eventX[events] = x;
        eventY[events] = y;
        eventWho[events++] = who;
    }

    public boolean covered(float x, float y, int type) {
        for (int[] c : water.cover) if (c[0] == type) {
            float cx = c[1] * W / 100, w = c[2] / 20f, h = c[3] / 10f;
            if (U.abs(x - cx) < w && y > bed(cx) - h) return true;
        }
        return false;
    }

    // ---- What the finger can do ------------------------------------------------------------------------------------

    /** Throws the lure so that it comes down at x. */
    public void castTo(Tackle t, float x) {
        if (t.lures <= 0 || t.state != Tackle.READY && t.state != Tackle.WATER || over != 0) return;
        x = clampCast(t, x);
        face(t, x);
        t.queueX = t.queueY = 0;
        t.aimX = x;
        t.back = true;
        t.thrown = false;
        t.go(Tackle.FLYING);
    }

    /** The rod goes back over the shoulder and whips forward; the lure leaves it on the way. */
    private void swing(Tackle t, float dt) {
        if (t.state != Tackle.FLYING) {
            // A finger that draws back before the flick draws the rod back too.
            float aim = t.state == Tackle.READY && t.held ? U.clamp(Math.max(t.py, -t.px * t.face()) * 1.3f, -0.15f, 0.9f) : 0;
            t.swing += (aim - t.swing) * U.ease(t.held ? 16 : 7, dt);
        } else if (t.back) {
            t.swing += dt / 0.12f;
            if (t.swing >= 1) {
                t.swing = 1;
                t.back = false;
                tell(THROW, t.tipX, t.tipY, t.who);
            }
        } else if (!t.thrown) {
            t.swing -= dt / 0.075f;
            if (t.swing < 0.25f) let(t);
        } else {
            float aim = t.t < 0.14f ? -0.42f : 0;
            t.swing += (aim - t.swing) * U.ease(aim < 0 ? 22 : 6, dt);
        }
    }

    private void let(Tackle t) {
        t.thrown = true;
        t.t = 0;
        t.x = t.tipX;
        t.y = t.tipY + 0.2f;
        float fly = 0.40f + 0.035f * U.abs(t.aimX - t.x);
        t.vx = (t.aimX - t.x) / fly;
        t.vy = -t.y / fly - 0.5f * GRAVITY * fly;
    }

    /** Throws it the way a flick goes, as fast as the flick. */
    public void cast(Tackle t, float vx, float vy) {
        if (t.state != Tackle.READY && t.state != Tackle.WATER || over != 0) return;
        // A flick's distance decides, whatever its slant: straight up lands near, long and fast lands far.
        float far = 0.7f + 0.42f * U.len(vx, vy);
        castTo(t, t.seatX + (vx < 0 ? -far : far));
    }

    /** Stops the line while the lure is in the air: it drops there. */
    public void brake(Tackle t) {
        if (t.state == Tackle.FLYING && t.thrown) t.vx *= 0.06f;
    }

    public void choose(Tackle t, int lure) {
        if (t.busy() || t.state == Tackle.BITE || t.lure == lure) return;
        t.lure = lure;
        if (t.state != Tackle.READY) t.go(Tackle.READY);
        forget(t.who, false);
    }

    private static final float GRAVITY = 15;

    private float clampCast(Tackle t, float x) {
        if (water.on == Water.ICE) return U.clamp(x, t.seatX + 1.05f, t.seatX + 0.35f + hole);
        // Nobody can cast through the planks.
        return U.clamp(x, water.on == Water.JETTY && t.who == 0 ? t.seatX + 0.95f : t.lure == Lure.MINNOW ? 0.85f : 0.6f, W - 0.6f);
    }

    /** How wide the hole in the ice is; wider in wide waters, so that the edge is no farther from the fish. */
    public final float hole;

    private void face(Tackle t, float x) { if (U.abs(x - t.seatX) > 0.3f) t.wantSide(x); }

    private void rest(Tackle t) {
        rod(t, 1);
        t.x = t.tipX;
        t.y = t.tipY + 0.9f;
    }

    // ---- Time ------------------------------------------------------------------------------------------------------

    public void step(float dt) {
        while (dt > 1 / 55f) {
            tick(1 / 60f);
            dt -= 1 / 60f;
        }
        if (dt > 0.0005f) tick(dt);
    }

    private void tick(float dt) {
        time += dt;
        if (over != 0) overT += dt;
        for (int i = 0; i < jellyX.length; i++) {
            jellyX[i] += (0.16f * U.drift(time * 0.5f, i + 3) + flow(jellyY[i]) * 0.2f) * dt;
            jellyY[i] += 0.12f * U.sin(time * 0.6f + i * 2) * dt;
            if (jellyX[i] > W + 0.6f) jellyX[i] = -0.6f;
            if (jellyX[i] < -0.6f) jellyX[i] = W + 0.6f;
        }
        for (Tackle t : tackle) tackle(t, dt);
        for (Fish f : fish) if (f.state != Fish.LANDED) swim(f, dt);
        crabs(dt);
    }

    private void rod(Tackle t, float k) {
        float aimLean = (t.busy() || t.state == Tackle.BITE || t.state == Tackle.WATER ? t.px * 1.5f : 0) + 1.5f * t.sweepX, aimLift = t.state == Tackle.FLYING || t.state == Tackle.READY ? 0.3f : t.held ? 0.3f - 0.7f * t.py : 0.3f;
        t.lean += (aimLean - t.lean) * k;
        t.lift += (U.clamp(aimLift - 0.7f * t.sweepY, -0.25f, 1) - t.lift) * k;
        float out = water.contest() ? 1.72f : 2.0f, up = 0.55f * (1 - U.abs(t.side));
        t.freeX = t.seatX + t.side * (out - 0.35f * t.lift) + t.lean * 0.9f;
        t.freeY = t.seatY - 1.25f - 1.15f * t.lift - swell() - up;
        // A rod keeps its length, however it is held.
        float gx = t.seatX + 0.35f * t.face(), gy = t.seatY - 0.35f - swell(), dx = t.freeX - gx, dy = t.freeY - gy, l = (water.contest() ? 1.95f : 2.2f) / Math.max(0.1f, U.len(dx, dy));
        t.freeX = gx + dx * l;
        t.freeY = gy + dy * l;
        if (U.abs(t.swing) > 0.002f) {
            float a = -t.swing * 1.45f * t.face(), c = U.cos(a), s = U.sin(a);
            dx = t.freeX - gx;
            dy = t.freeY - gy;
            t.freeX = gx + dx * c - dy * s;
            t.freeY = gy + dx * s + dy * c;
        }
        // Under load the tip bends to where the line goes.
        dx = t.x - t.freeX;
        dy = t.y - t.freeY;
        l = Math.max(0.1f, U.len(dx, dy));
        float bow = Math.min(0.72f * Math.min(t.tension, 1.7f), 0.45f * l);
        t.tipX = t.freeX + dx / l * bow;
        t.tipY = t.freeY + dy / l * bow;
        // Near the edge of the picture the rod is held steeper, so that its tip stays in sight.
        float in = U.clamp(t.tipX, 0.35f, W - 0.35f);
        t.tipY -= 0.45f * U.abs(t.tipX - in);
        t.tipX = in;
        in = U.clamp(t.freeX, 0.35f, W - 0.35f);
        t.freeY -= 0.45f * U.abs(t.freeX - in);
        t.freeX = in;
    }

    private void tackle(Tackle t, float dt) {
        t.t += dt;
        t.side += (t.wantSide - t.side) * U.ease(9, dt);
        swing(t, dt);
        rod(t, U.ease(13, dt));
        t.sweepX -= t.sweepX * U.ease(3.2f, dt);
        t.sweepY -= t.sweepY * U.ease(3.2f, dt);
        float fade = 1 - U.ease(11, dt);
        t.swX *= fade;
        t.swY *= fade;
        t.stir += (0 - t.stir) * U.ease(5, dt);
        if (t.state != Tackle.FIGHT) t.tension += (0 - t.tension) * U.ease(8, dt);
        switch (t.state) {
            case Tackle.READY:
                float swing = 0.12f * U.sin(time * 1.9f + t.who * 2);
                t.vx = t.vy = 0;
                t.x += (t.tipX + swing - t.x) * U.ease(9, dt);
                t.y += (t.tipY + 0.95f - t.y) * U.ease(9, dt);
                break;
            case Tackle.FLYING:
                if (!t.thrown) {
                    t.x += (t.tipX - 0.25f * t.face() - t.x) * U.ease(20, dt);
                    t.y += (t.tipY + 0.45f - t.y) * U.ease(20, dt);
                    break;
                }
                t.vy += GRAVITY * dt;
                t.x += t.vx * dt;
                t.y += t.vy * dt;
                if (t.y >= 0 && t.vy > 0) {
                    t.x = clampCast(t, t.x);
                    t.y = 0.05f;
                    t.vx = 0;
                    t.vy = 0;
                    t.go(Tackle.WATER);
                    t.stir = 0.5f;
                    tell(PLOP, t.x, 0, t.who);
                    for (Fish f : fish)
                        if (f.free() && f.kind.temper == Kind.SHY && U.len(f.x - t.x, f.y) < 1.5f) bolt(f, t.x, 0);
                }
                break;
            case Tackle.WATER:
                lure(t, dt);
                break;
            case Tackle.BITE:
                bite(t, dt);
                break;
            case Tackle.FIGHT:
                fight(t, dt);
                break;
            case Tackle.LANDING:
                if (t.t > 0.9f) landed(t);
                break;
            case Tackle.BROKEN:
                if (t.t > 1.1f && over == 0) {
                    t.go(Tackle.READY);
                    t.wantSide = t.dir;
                    rest(t);
                }
                break;
            default:
        }
    }

    private void lure(Tackle t, float dt) {
        float k = U.ease(13, dt), dx = t.queueX * k, dy = t.queueY * k;
        t.queueX -= dx;
        t.queueY -= dy;
        // Pulling in also brings it nearer the rod.
        dx += (t.tipX - t.x) * Math.min(0.5f, -dy * 0.09f);
        float speed = U.len(dx, dy) / dt;
        t.stir = Math.max(t.stir, U.sat((speed - 0.5f) / 4.5f));
        float sink = Lure.SINK[t.lure], floor = bed(t.x) - 0.14f;
        t.vy += (sink - t.vy) * U.ease(4, dt);
        t.vx += (flow(t.y) - t.vx) * U.ease(3, dt);
        // A spoon flutters down from side to side.
        float flutter = t.lure == Lure.SPOON && t.y < floor - 0.1f ? 0.8f * U.sin(t.t * 5) : 0;
        t.x = clampCast2(t.x + dx + (t.vx + flutter) * dt);
        // All of a minnow stays in the picture.
        if (t.lure == Lure.MINNOW) t.x = Math.max(t.x, 0.85f);
        t.y += dy + t.vy * dt;
        // The rod follows a lure to the other side; one that floats is drawn down under a hull, where it can be seen.
        if (U.abs(t.x - t.seatX) > 0.6f) t.wantSide(t.x);
        float top = Math.max(t.lure == Lure.FEATHER ? 0.03f : 0.12f, keel(t.x));
        if (t.y < top) t.y = Math.min(top, Math.max(t.y, t.lure == Lure.FEATHER ? 0.03f : 0.12f) + 2.8f * dt);
        if (t.y > floor) {
            t.y = floor;
            t.vy = 0;
        }
        // Only the wanted current moves a lure lying on the bed.
        if (t.y > floor - 0.02f) t.vx = 0;
    }

    private float clampCast2(float x) { return U.clamp(x, 0.55f, W - 0.55f); }

    /** How deep a lure must hang at x to be seen below the hulls there. */
    private float keel(float x) {
        float k = 0;
        if (water.on != Water.ICE) for (Tackle o : tackle)
            if (o.who != 0 || water.on == Water.BOAT) k = Math.max(k, 0.80f * U.sat((1.75f - U.abs(x - o.seatX)) / 0.25f));
        return k;
    }

    private void bite(Tackle t, float dt) {
        Fish f = t.fish;
        t.queueX = 0;
        float up = -t.queueY;
        if (t.lure == Lure.STRING) {
            // The feathers hold them by themselves; whoever waits gets more on one line.
            if (up > 0.25f || t.t > 5) hook(t);
        } else if (up > 0.22f || t.held && -t.py > 0.25f && t.t > 0.05f && up > 0.05f) hook(t);
        else if (t.t > hookTime(f) + 0.12f * Math.min(4, t.late)) {
            t.late++;
            f.go(Fish.FLEE);
            f.nerve = 0;
            f.interest = 0;
            t.fish = null;
            t.go(Tackle.WATER);
            t.x = f.noseX();
            t.y = f.noseY();
            t.queueY = 0;
            tell(MISS, t.x, t.y, t.who);
        }
    }

    /** How long a fish keeps the lure in its mouth before it notices. */
    public float hookTime(Fish f) { return 1.25f - 0.5f * water.hard; }

    private void hook(Tackle t) {
        Fish f = t.fish;
        t.queueY = 0;
        t.late = 0;
        f.go(Fish.HOOKED);
        f.vigour = 1;
        f.at = -1;
        f.effort = 0;
        for (int i = 0; i < t.trains; i++) t.train[i].go(Fish.HOOKED);
        begin(t);
        t.go(Tackle.FIGHT);
        start(f, t, 'r');
        tell(HOOK, f.x, f.y, t.who);
        forget(t.who, true);
    }

    private void begin(Tackle t) {
        // The line stays as worn as the last fish left it.
        t.due = 0;
        t.streak = t.rub = 0;
        t.swX = t.swY = 0;
        t.stroke = 0.3f;
        t.wayX = 0;
        t.wayY = -1;
        t.fish.turned = t.fish.shaken = 9;
        t.fish.stub = 1;
        t.fish.comes = t.fish.strong = t.fish.refuge = false;
        t.fish.answered = true;
    }

    /** The others lose sight of a lure that has gone. */
    private void forget(int who, boolean stir) {
        for (Fish o : fish) if (o.by == who && (o.state == Fish.CURIOUS || o.state == Fish.LUNGE)) {
            o.go(Fish.ROAM);
            o.interest = o.nerve = 0;
        }
    }

    // ---- The fight -------------------------------------------------------------------------------------------------
    //
    // The line keeps itself tight. The fish shows where it will bolt, and a swipe the other way turns it round. So many turns
    // tire it, and every bolt that is not answered in time, or answered the wrong way, wears the line.

    /** Seconds between a fish showing where it will bolt and bolting, and how long after that it can still be turned. */
    public float tell(Fish f) { return f.move == 'z' ? 0.46f - 0.10f * water.hard : water.hard <= 0 ? 0.80f : 0.66f - 0.24f * water.hard; }

    public float grace(Fish f) { return f.move == 'J' ? 0.75f : f.move == 'z' ? 0.38f : 0.52f - 0.14f * water.hard; }

    /** How well it went, once won: one for winning, one more with every lure kept, one more with every bolt turned. */
    public int marks() { return over != 1 ? 0 : you.snaps + you.cuts > 0 ? 1 : you.missed > 0 ? 2 : 3; }

    /** A strong fish needs more turns, a strong rod fewer. */
    public int grit(Fish f) { return (int) U.clamp(Math.round(f.kind.stamina * 6 * (0.6f + 0.4f * f.scale) * (1 + 0.15f * water.hard) * (f.size() > 2.2f ? 1.35f : 1)), 3, 9); }

    /** Starts the fish's next move. */
    private void next(Fish f, Tackle t) {
        String m = f.kind.moves;
        f.at = (f.at + 1) % m.length();
        start(f, t, m.charAt(f.at));
    }

    private void start(Fish f, Tackle t, char move) {
        float tired = 1 - f.vigour, away = f.x < W * 0.30f ? 1 : f.x > W * 0.70f ? -1 : U.hash(f.bolts * 7 + f.id * 3 + 1) < 0.5f ? 1 : -1;
        f.move = move;
        f.moveT = 0;
        f.coiled = true;
        f.feint = false;
        f.answered = false;
        f.stub = 1;
        f.comes = f.strong = f.refuge = f.jerked = false;
        f.moveLong = 1.05f - 0.25f * tired;
        // Whoever is near weeds or roots makes for them.
        int[] hide = move == 'A' || move == 'Z' || move == 'R' ? near(f, move == 'R' ? 2.4f : 2.0f) : null;
        if (hide == null && move == 'R') {
            // Out in the open it goes away from them, unless the edge is too close on that side.
            int[] c = near(f, 99);
            if (c != null) {
                away = c[1] * W / 100 > f.x ? -1 : 1;
                if (away < 0 ? f.x < 1.9f + 0.4f * f.size() : f.x > W - 1.9f - 0.4f * f.size()) hide = c;
            }
        }
        if (hide != null) away = hide[1] * W / 100 > f.x ? 1 : -1;
        boolean low = f.y > bed(f.x) - 1.1f;
        switch (move) {
            case 'A': aim(f, away, 0.05f); f.refuge = hide != null; break;
            case 'R':
                // With all its strength, a long way.
                f.strong = true;
                f.refuge = hide != null;
                f.moveLong = 1.7f;
                if (hide == null) aim(f, away, low ? -0.05f : 0.12f);
                else aim(f, hide[1] * W / 100 - f.x + 0.2f * away, bed(hide[1] * W / 100) - hide[3] / 20f - f.y);
                break;
            case 'D': if (low) aim(f, away, -0.05f); else aim(f, away * 0.12f, 1); break;
            case 'B':
            case 'U':
                // Straight at the rod: the line goes slack until it is taken in.
                if (f.y < 2.4f) aim(f, away * 0.12f, 1);
                else {
                    aim(f, t.tipX - f.x, 0.6f * (t.tipY - f.y));
                    f.comes = true;
                }
                break;
            case 'J':
                aim(f, 0.10f * outward(f), -1);
                f.moveLong = 2.4f;
                break;
            case 'C': {
                float cx = f.x + away, cy = bed(f.x), near = 1e9f;
                for (int[] c : water.cover) {
                    float x = c[1] * W / 100, y = bed(x) - c[3] / 22f, d = U.len(x - f.x, y - f.y);
                    if (d < near) { near = d; cx = x; cy = y; }
                }
                aim(f, cx - f.x + 0.001f, cy - f.y);
                f.moveLong = 1.5f - 0.3f * tired;
                break;
            }
            case 'Z':
                // Three quick darts, left and right by turns.
                f.darts = 3;
                f.move = 'z';
                aim(f, away, 0);
                f.moveLong = 0.42f;
                break;
            case 'H':
                // Sticks to the bed: one swipe shakes it loose, the second lifts it.
                if (low) { aim(f, 0, 1); f.stub = 2; f.moveLong = 1.5f; }
                else aim(f, away * 0.12f, 1);
                break;
            case 'F':
                // Looks one way and bolts the other.
                aim(f, away, 0);
                f.feint = true;
                break;
            default:
                f.move = 'r';
                f.coiled = false;
                f.moveLong = (0.55f + 0.35f * tired) * (1.25f - 0.6f * water.hard);
        }
        if (f.move != 'r') f.bolts++;
        t.goX = t.goY = 0;
    }

    /** The nearest weeds or roots within reach, or null. */
    private int[] near(Fish f, float reach) {
        int[] best = null;
        for (int[] c : water.cover) if (c[0] != Water.ROCK) {
            float d = U.abs(c[1] * W / 100 - f.x);
            if (d < reach) { reach = d; best = c; }
        }
        return best;
    }

    /** How far a swipe goes with the fish, -1..1; below 0 it turns it. A fish that comes at the rod is answered by taking in line. */
    private static float with(Fish f, float x, float y, float l) { return f.comes ? y / l : (f.runX * x + f.runY * y) / l; }

    private void aim(Fish f, float x, float y) {
        float l = Math.max(0.001f, U.len(x, y));
        f.runX = x / l;
        f.runY = y / l;
    }

    /** Whether a swipe would turn it now. */
    public boolean open(Fish f) {
        return f.state == Fish.HOOKED && f.vigour > 0 && !f.answered && f.move != 'r' && (f.coiled ? !f.feint || f.moveT < 0.5f * tell(f) : f.airborne || f.moveT < tell(f) + grace(f));
    }

    /** The finger's quick movements, judged once for every bolt. */
    private void swipe(Tackle t, Fish f) {
        // A flick counts, and so does a slow long pull.
        float x = t.swX, y = t.swY, l = U.len(x, y);
        if (l < SWIPE) {
            x = t.goX;
            y = t.goY;
            l = U.len(x, y);
            // A short one counts when the finger lifts.
            if (l < (t.flick ? 0.28f : 0.7f)) { t.flick = false; return; }
        }
        float with = with(f, x, y, l);
        if (with > -0.3f && with < 0.15f && t.held && open(f)) {
            // Sideways: it may still curve the right way, so wait a moment for the rest of the stroke.
            if (t.doubt < 0) t.doubt = 0;
            if (t.doubt < 0.15f && U.len(t.goX, t.goY) < 1.6f) return;
        }
        t.doubt = -1;
        t.flick = false;
        t.used = true;
        // One stroke counts once, however long it is; the next begins with a lift or a change of direction.
        boolean fresh = t.stroke <= 0 || (x * t.wayX + y * t.wayY) / l < 0.2f;
        t.wayX = x / l;
        t.wayY = y / l;
        // Whoever only scribbles does not see it coming.
        boolean aimed = t.calm > 0.35f;
        t.calm = 0;
        t.stroke = 0.16f;
        if (fresh && f.move == 'r' && f.bolts > 0 && f.turned > 0.6f && f.vigour > 0) tell(EARLY, f.x, f.y, t.who);
        if (!fresh || !open(f)) return;
        t.goX = t.goY = 0;
        if (with < -0.3f) {
            t.stroke = 0.22f;
            if (--f.stub > 0) {
                // Time to see that it worked and to swipe again.
                f.moveT = Math.min(f.moveT, tell(f) + grace(f) - 1.05f);
                f.shaken = 0;
                f.y -= 0.10f;
                f.vy = -1.6f;
                tell(SHAKEN, f.x, f.y, t.who);
                return;
            }
            // Seen coming, before it bolts at all: worth two.
            t.quick = aimed && !f.strong && with < -0.55f && f.coiled && f.move != 'z' && f.move != 'J';
            turn(t, f, x / l, y / l);
        } else if (f.shaken > 0.5f && !(f.coiled && f.moveT < 0.20f)) {
            // Never held against a hand that moved before there was anything to see.
            // The wrong way: it is off with a jerk.
            f.answered = true;
            t.streak = 0;
            if (f.coiled && !f.feint) { f.coiled = false; f.moveT = tell(f); }
            miss(t, f, 1.4f, true);
        }
    }

    static final float SWIPE = 0.42f;

    private void turn(Tackle t, Fish f, float x, float y) {
        boolean forced = f.strong && !f.refuge;
        f.answered = true;
        f.turned = forced ? 9 : 0;
        t.sweepX = x;
        t.sweepY = y;
        // Out in the open there was no need to stop it: that is no good turn, and no ring for it.
        t.streak = forced ? 0 : t.streak + 1;
        if (forced) {
            t.forced++;
            t.missed++;
            t.wrong = false;
        } else {
            t.turned++;
            if (f.strong) t.stopped++;
        }
        t.due = 0;
        // Stopping a strong run wears the line, the more the fresher the fish.
        if (f.strong && !water.kind) t.due += (0.18f + 0.50f * f.vigour) * (forced ? 1.05f + 0.75f * water.hard : 0.35f) * (0.75f + 0.25f * f.power()) / (float) Math.sqrt(t.line);
        // The right swipe never breaks the line, and a wrong one not a new line.
        if (f.strong) t.due = Math.min(t.due, forced ? 0.90f : Math.max(0, 0.97f - t.strain));
        if (!forced) f.vigour = Math.max(0, f.vigour - (t.quick ? 2 : 1) * t.power / grit(f));
        if (f.vigour < 0.4f / grit(f)) f.vigour = 0;
        for (int i = 0; i < t.trains; i++) t.train[i].turned = 0;
        tell(forced ? FORCED : f.strong ? HELD : TURN, f.x, f.y, t.who);
        f.strong = f.comes = false;
        if (f.airborne) return;
        // Pulled round, and a good way up towards the rod.
        float tx = t.tipX - f.x, ty = t.tipY - f.y, l = U.len(tx, ty), k = f.vigour <= 0 ? 0.7f : 1;
        f.vx = (3.0f * x + 0.9f * tx / l) * k;
        f.vy = (3.0f * y + 1.7f * ty / l) * k;
        f.runX = x;
        f.runY = y;
        f.effort = 0.5f;
        f.move = 'r';
        f.coiled = false;
        f.moveT = 0;
        f.moveLong = (0.62f + 0.2f * (1 - f.vigour)) * (1.2f - 0.5f * water.hard);
        if (f.vigour <= 0) tell(TIRED, f.x, f.y, t.who);
    }

    /** A bolt wears the line, more so where it rubs on ice, roots or a jellyfish. */
    private void miss(Tackle t, Fish f, float much, boolean wrong) {
        float rub = 1;
        t.rub = 0;
        if (covered(f.x, f.y, Water.ROOTS)) { rub = 1.3f; t.rub = 1; }
        else if (covered(f.x, f.y, Water.WEEDS)) rub = 1.15f;
        for (int i = 0; i < jellyX.length; i++) if (lineDistance(t, f, jellyX[i], jellyY[i]) < 0.42f) rub = 1.4f;
        if (water.on == Water.ICE && t.who == 0 && f.noseY() > 0.6f) {
            float at = t.tipX + (f.noseX() - t.tipX) * (0.35f - t.tipY) / Math.max(0.5f, f.noseY() - t.tipY), a = t.seatX + 0.2f, b = a + hole + 0.3f;
            if (at < a - 0.3f || at > b + 0.3f) { rub = 1.4f; t.rub = 3; }
        }
        // A slack line does not wear, but the fish has all the more time to get its breath back.
        boolean slack = f.comes;
        if (!slack) t.due += much * rub * (water.hard <= 0 ? 0.18f : 0.15f + 0.05f * water.hard) * (0.75f + 0.25f * f.power()) / t.line;
        // It gets its breath back: a ring goes out again.
        if (!water.kind && f.vigour > 0) f.vigour = Math.min(1, f.vigour + (slack ? 2 : 1) * t.power / grit(f));
        t.missed++;
        t.wrong = wrong;
        // Jerked about in the middle of a long run, it does not wear itself out.
        if (f.strong && !f.refuge) f.strong = false;
        f.jerked = f.strong;
        if (wrong) t.wrongs++;
        tell(slack ? SLACK : MISSED, f.x, f.y, t.who);
        scare(f);
    }

    /** A strong run is over: it has worn the fish out, unless it got in among weeds or roots. */
    private void ran(Tackle t, Fish f) {
        f.strong = false;
        t.streak = 0;
        if (f.refuge && (covered(f.x, f.y, Water.WEEDS) || covered(f.x, f.y, Water.ROOTS))) {
            t.rub = covered(f.x, f.y, Water.ROOTS) ? 1 : 0;
            if (f.jerked) {
                // One mistake, paid for already: it was swiped the wrong way on its way in here.
                tell(TANGLED, f.x, f.y, t.who);
                return;
            }
            t.missed++;
            t.tangled++;
            t.wrong = false;
            if (!water.kind) t.due += (t.rub == 1 ? 0.60f : 0.50f) * (0.75f + 0.25f * f.power()) / (float) Math.sqrt(t.line);
            f.vigour = Math.min(1, f.vigour + 2 * t.power / grit(f));
            tell(TANGLED, f.x, f.y, t.who);
            scare(f);
        } else if (!f.jerked) {
            f.vigour = Math.max(0, f.vigour - 2 * t.power / grit(f));
            if (f.vigour < 0.4f / grit(f)) f.vigour = 0;
            f.turned = 0;
            tell(SPENT, f.x, f.y, t.who);
            if (f.vigour <= 0) tell(TIRED, f.x, f.y, t.who);
        }
    }

    /** A fish that has its way frightens those around it into the weeds, or as far off as they can get. A turned one does not. */
    private void scare(Fish by) {
        if (water.contest()) return;
        boolean any = false;
        for (Fish f : fish) {
            if (f == by || !f.free() || f.state == Fish.FLEE || f.state == Fish.STALK || f.wary || thief(f) || f.x < 0.45f * f.size() || f.x > W - 0.45f * f.size() || U.len(f.x - by.x, f.y - by.y) > 1.5f + 0.5f * by.size()) continue;
            int[] hide = null;
            float far = 1e9f;
            for (int[] c : water.cover) if (c[0] != Water.ROCK && U.abs(c[1] * W / 100 - f.x) < far) { far = U.abs(c[1] * W / 100 - f.x); hide = c; }
            bolt(f, by.x, by.y);
            f.wary = any = true;
            float w = hide == null ? 0 : hide[2] / 30f;
            f.homeX = hide == null ? by.x < W / 2 ? W - 0.9f : 0.9f : U.clamp(hide[1] * W / 100 + w * (U.hash(f.id * 7) * 2 - 1), 0.7f, W - 0.7f);
            f.homeY = hide == null ? bed(f.homeX) - 0.7f - 0.3f * f.size() : bed(f.homeX) - 0.35f - 0.2f * f.size() - 0.5f * hide[3] / 10f * U.hash(f.id * 3 + 1);
        }
        if (any) tell(SCARED, by.x, by.y, 0);
    }

    private void fight(Tackle t, float dt) {
        Fish f = t.fish;
        f.moveT += dt;
        f.turned += dt;
        f.shaken += dt;
        t.stroke -= dt;
        t.calm += dt;
        if (t.doubt >= 0) t.doubt += dt;
        boolean spent = f.vigour <= 0;
        float s = 0.75f + 0.45f * f.power() + 0.2f * water.hard;
        if (!spent) swipe(t, f);
        spent = f.vigour <= 0;
        if (f.airborne) {
            leap(t, f, dt);
            return;
        }
        if (f.coiled && f.feint && f.moveT > 0.55f * tell(f) + 0.12f) {
            f.feint = false;
            f.runX = -f.runX;
            f.moveT = 0;
        }
        if (f.coiled && f.moveT > tell(f)) {
            f.coiled = false;
            tell(RUN, f.x, f.y, t.who);
        }
        boolean runs = f.move != 'r' && !f.coiled && !spent;
        if (runs && !f.answered && f.move != 'J' && f.moveT > tell(f) + grace(f)) {
            f.answered = true;
            if (f.strong) tell(LOOSE, f.x, f.y, t.who);
            else {
                t.streak = 0;
                miss(t, f, f.move == 'z' ? 0.35f : 1, false);
            }
        }
        if (runs && f.strong && f.answered && (f.moveT > f.moveLong + tell(f) - 0.05f || f.refuge && covered(f.x, f.y, Water.WEEDS) && f.moveT > tell(f) + grace(f) + 0.2f || f.refuge && covered(f.x, f.y, Water.ROOTS) && f.moveT > tell(f) + grace(f) + 0.2f)) {
            ran(t, f);
            f.move = 'r';
            f.moveT = f.moveLong + 1;
            runs = false;
            spent = f.vigour <= 0;
        }
        f.effort += ((runs ? f.move == 'H' || f.stub > 1 ? 0.5f : 0.6f + 0.4f * f.vigour : 0.10f) - f.effort) * U.ease(runs ? 7 : 5, dt);
        if (!spent && f.moveT > f.moveLong + (f.move == 'r' ? 0 : tell(f))) {
            if (f.move == 'z' && --f.darts > 0) {
                aim(f, -f.runX, 0);
                f.moveT = 0;
                f.coiled = true;
                f.answered = false;
                f.bolts++;
                t.goX = t.goY = 0;
                // A swipe that comes late for the last dart is not one the wrong way for this one.
                f.shaken = 0.12f;
            } else if (f.move != 'r' && f.answered && f.kind.moves.charAt((f.at + 1) % f.kind.moves.length()) != 'r') start(f, t, 'r');
            else next(f, t);
            runs = false;
        }
        f.inCover = covered(f.x, f.y, Water.WEEDS) || covered(f.x, f.y, Water.ROOTS);

        // The rod draws it in all by itself, a tired one all the way; the finger leans the rod a little to one side.
        float tx = t.tipX - f.x, ty = t.tipY - f.y, tl = U.len(tx, ty), draw = spent ? 4.6f * t.power : runs ? 0.5f : f.coiled ? 0.3f : 0.9f;
        float fx = f.runX * (runs ? f.effort * s * 6.2f : 0) + tx / tl * draw + (t.held ? 0.7f * t.px : 0), fy = f.runY * (runs ? f.effort * s * 6.2f : 0) + ty / tl * draw;
        if (runs && f.stub > 1) { fx = 0; fy = 0.6f; }
        fx += flow(f.y) * 1.6f;
        // A tired one is walked round the hull to the side where the rod is.
        if (spent && water.on != Water.ICE && (f.x - t.seatX) * t.dir < 1.6f) fx += 3.2f * t.dir;
        // Under the boat the line would run through whoever sits in it: the fish is led out to where the rod is.
        float over = under(t, f);
        if (over != 0 && (spent || !runs)) fx += U.clamp(over * 9, -9, 9);
        float mass = 0.55f + 0.55f * f.size() * 0.5f, drag = 1.75f;
        f.vx += (fx / mass - f.vx * drag / mass) * dt * 1.5f;
        f.vy += (fy / mass - f.vy * drag / mass) * dt * 1.5f;
        f.x += f.vx * dt;
        f.y += f.vy * dt;
        float half = f.size() * 0.5f, rim = half * 0.85f + 0.25f;
        // The rims of the picture are shallows: a fish slows down before them.
        f.vx += (Math.max(0, rim + 0.5f - f.x) - Math.max(0, f.x - W + rim + 0.5f)) * 9 * dt;
        if (f.x < rim || f.x > W - rim) {
            f.x += U.clamp(U.clamp(f.x, rim, W - rim) - f.x, -2 * dt, 2 * dt);
            f.x = U.clamp(f.x, half * 0.8f, W - half * 0.8f);
            f.vx *= 0.5f;
        }
        float floor = bed(f.x) - f.size() * 0.2f;
        if (f.y > floor) { f.y = floor; f.vy = Math.min(0, f.vy); }
        float top = roof(f);
        if (f.move == 'J' && !f.coiled && !spent) {
            if (f.y < 0.9f && !clear(f)) f.vx += outward(f) * 14 * dt;
            if (f.y < Math.max(top, 0.25f) + 0.1f && clear(f)) {
                f.airborne = true;
                f.vy = -5.2f;
                f.vx = 0.4f * f.vx + (f.x > W - 1.1f - 0.5f * f.size() || f.x < 1.1f + 0.5f * f.size() ? 0 : outward(f) * 0.6f);
                tell(LEAP, f.x, 0, t.who);
                return;
            }
        }
        // Not yet tired, it stays under the surface.
        if (!spent && !runs) top = Math.max(top, 0.7f + 0.15f * f.size());
        if (f.y < top) { f.y = Math.min(top, f.y + 3 * dt); f.vy = Math.max(0, f.vy); }
        if (water.on == Water.ICE && t.who == 0) {
            // Neither its head nor its tail goes through the ice beside the hole: it slides over to the opening, and down.
            float a = t.seatX + 0.3f, b = a + hole + 0.1f, lx = f.face * U.cos(f.pitch) * half * 0.9f, ly = U.sin(f.pitch) * half * 0.9f;
            for (int e = -1; e <= 1; e += 2) {
                float ex = f.x + e * lx, ey = f.y + e * ly - 0.12f * f.size(), out = ex < a ? a - ex : ex > b ? b - ex : 0, deep = 0.5f - ey;
                if (out == 0 || deep <= 0) continue;
                f.x += U.clamp(out, -2.4f * dt, 2.4f * dt);
                f.y += Math.min(deep, 2.4f * dt);
                f.vy = Math.max(0, f.vy);
            }
        }

        // The line: tight in a run, singing after a miss, easy once the fish has turned.
        float want = f.comes && !f.answered && !spent ? 0.02f : spent ? 0.75f : runs ? f.answered ? 1.35f : 0.9f : f.coiled ? 0.62f : 0.5f;
        if (f.turned < 0.3f) want = 1.05f;
        t.tension += (want - t.tension) * U.ease(9, dt);
        if (wear(t, dt)) return;
        f.roll += ((spent ? 1 : f.vigour < 0.3f ? 0.3f : 0) - f.roll) * U.ease(3, dt);
        if (water.on != Water.BOAT && t.who == 0) t.wantSide = 1;
        else if (spent) t.wantSide = t.dir;
        else if (U.abs(f.noseX() - t.seatX) > 0.22f) t.wantSide(f.noseX());
        t.x = f.noseX();
        t.y = f.noseY();
        float beside = (f.x - t.seatX) * t.dir;
        boolean here = water.on == Water.ICE && t.who == 0 ? U.abs(beside) < 2.7f : beside > 1.0f && beside < 3.7f;
        if (f.y < Math.max(0.55f + f.size() * 0.12f, top + 0.12f) && here && spent) {
            t.go(Tackle.LANDING);
            f.go(Fish.HOOKED);
        }
    }

    /** What a miss costs is taken off the line over a moment; true when it breaks. */
    private boolean wear(Tackle t, float dt) {
        float d = Math.min(t.due, 1.4f * dt);
        t.due -= d;
        t.strain += d;
        // In the very first water nothing breaks.
        if (water.kind) t.strain = Math.min(t.strain, 0.7f);
        if (t.strain < 0.999f) return false;
        if (t.fish != null) t.fish.airborne = false;
        snap(t, t.rub);
        return true;
    }

    /** Through the air. A rod that is lowered with a swipe lets it fall back tired; a stiff one is jerked. */
    private void leap(Tackle t, Fish f, float dt) {
        f.vy += 9 * dt;
        f.x = U.clamp(f.x + f.vx * dt, f.size() * 0.5f, W - f.size() * 0.5f);
        if (!clear(f)) f.vx += outward(f) * 9 * dt;
        // It comes down well inside the picture.
        float edge = f.size() * 0.5f + 0.55f, in = Math.max(0, edge - f.x) - Math.max(0, f.x - W + edge);
        f.vx += (in * 26 - (in != 0 ? 5 * f.vx : 0)) * dt;
        f.y += f.vy * dt;
        t.tension += ((f.answered ? 0.3f : 1.0f) - t.tension) * U.ease(9, dt);
        t.x = f.noseX();
        t.y = f.noseY();
        if (wear(t, dt)) return;
        if (f.y > 0.2f && f.vy > 0) {
            // It goes down deep after the splash.
            f.airborne = false;
            f.vy *= 0.55f;
            tell(FALL, f.x, 0, t.who);
            if (!f.answered) {
                t.streak = 0;
                miss(t, f, 1, false);
            } else if (f.vigour <= 0) tell(TIRED, f.x, f.y, t.who);
            f.answered = true;
            f.move = 'r';
            f.moveT = 0;
            f.moveLong = 0.9f;
            f.coiled = false;
        }
    }

    /** Whether there is room for a leap, clear of boats and people. */
    private boolean clear(Fish f) {
        for (Tackle t : tackle) if (U.abs(f.x - t.seatX) < 1.25f + f.size() * 0.42f) return false;
        return true;
    }

    /** The way to open water: away from the nearest boat. */
    private float outward(Fish f) {
        Tackle n = you;
        for (Tackle t : tackle) if (U.abs(f.x - t.seatX) < U.abs(f.x - n.seatX)) n = t;
        return n.dir;
    }

    /** How high a fish can go: to the surface, or to the ice. */
    private float roof(Fish f) {
        if (water.on != Water.ICE) {
            // Boats and legs are in the way: it goes under them.
            float top = 0.12f, h = f.size() * 0.3f;
            for (Tackle t : tackle) {
                float a = t.who == 0 && water.on == Water.JETTY ? -9 : t.seatX - 1.5f, b = t.seatX + (t.who == 0 && water.on == Water.JETTY ? 0.8f : 1.5f);
                top = Math.max(top, U.mix(0.12f, 0.66f + 0.16f * f.size(), U.sat(Math.min(f.x - a + h, b - f.x + h) / 0.6f)));
            }
            return top;
        }
        float a = tackle[0].seatX + 0.95f, h = f.size() * 0.3f, in = Math.min(f.x - a, a + hole - 0.25f - f.x + h);
        return U.mix(0.62f + 0.12f * f.size(), 0.12f, U.sat(in / 0.6f));
    }

    /** How far a fish has to go to the side for its line to pass clear of boats and people; 0 when it does. */
    private float under(Tackle t, Fish f) {
        float tip = t.seatX + t.dir * (water.contest() ? 1.6f : 1.85f), reach = (Math.max(0, f.noseY()) + 2.1f) / 2.1f, x = f.noseX();
        float in = tip - t.dir * 0.75f * reach - x;
        if (in * t.dir > 0) return in;
        if (!water.contest()) return 0;
        // Nor does it cross the other one's boat.
        in = tip + t.dir * 0.40f * reach - x;
        return in * t.dir < 0 ? in : 0;
    }

    private float lineDistance(Tackle t, Fish f, float x, float y) {
        float ax = t.tipX, ay = t.tipY, bx = f.noseX() - ax, by = f.noseY() - ay, k = U.sat(((x - ax) * bx + (y - ay) * by) / (bx * bx + by * by));
        return U.len(ax + bx * k - x, ay + by * k - y);
    }

    private void snap(Tackle t, int why) {
        t.why = why;
        if (why == 2) t.cuts++;
        else t.snaps++;
        tell(why == 2 ? SNIP : SNAP, t.x, t.y, t.who);
        letGo(t);
        t.lures--;
        t.strain = 0;
        t.go(Tackle.BROKEN);
        judge();
    }

    private void letGo(Tackle t) {
        Fish f = t.fish;
        if (f != null) bolt(f, f.x + f.face * -1, f.y - 1);
        for (int i = 0; i < t.trains; i++) bolt(t.train[i], t.x, t.y - 1);
        t.fish = null;
        t.trains = 0;
    }

    private void landed(Tackle t) {
        land(t, t.fish);
        for (int i = 0; i < t.trains; i++) land(t, t.train[i]);
        t.fish = null;
        t.trains = 0;
        if (water.contest()) t.lures--;
        t.go(Tackle.READY);
        judge();
    }

    private void land(Tackle t, Fish f) {
        f.go(Fish.LANDED);
        f.by = t.who;
        t.weight += f.weight();
        for (int i = 0; t.who == 0 && i < left.length; i++) if (Kind.ALL[water.want[i][0]] == f.kind && left[i] > 0) {
            f.place = water.want[i][1] - left[i]--;
            for (int j = 0; j < i; j++) f.place += water.want[j][1];
            break;
        }
        Fish g = f;
        for (int i = 0; i < best[t.who].length; i++) {
            Fish o = best[t.who][i];
            if (o == null || o.weight() < g.weight()) { best[t.who][i] = g; g = o; }
            if (g == null) break;
        }
        tell(LAND, f.x, f.y, t.who);
    }

    /** What a boat's catch weighs together. */
    public float total(int who) {
        return tackle[who].weight;
    }

    private void judge() {
        if (over != 0) return;
        if (water.contest()) {
            boolean more = false;
            for (Tackle t : tackle) if (t.lures > 0) more = true;
            int free = 0;
            for (Fish f : fish) if (f.state != Fish.LANDED) free++;
            // As the scales show it: a tenth of a kilo decides, no less.
            int a = Math.round(total(0) * 10), b = Math.round(total(1) * 10);
            // Whoever is out of hooks and behind has lost; there is nothing left to wait for.
            boolean out = tackle[0].lures <= 0 && b > a || tackle[1].lures <= 0 && a > b && !you.busy();
            if (more && free > 0 && !out) return;
            over = a > b ? 1 : a < b ? -1 : 2;
        } else {
            int n = 0;
            for (int l : left) n += l;
            if (n == 0) over = 1;
            else if (you.lures <= 0) over = -1;
            else return;
        }
        tell(over > 0 ? WIN : LOSE, you.seatX, 0, 0);
    }

    // ---- Free fish -------------------------------------------------------------------------------------------------

    private void bolt(Fish f, float fromX, float fromY) {
        f.go(Fish.FLEE);
        f.interest = f.nerve = 0;
        float dx = f.x - fromX, dy = f.y - fromY, l = Math.max(0.1f, U.len(dx, dy));
        // Never straight into the wall.
        if (f.x + dx / l < 0.5f || f.x + dx / l > W - 0.5f) dx = -dx;
        f.runX = dx / l;
        f.runY = 0.4f * dy / l;
        f.airborne = f.y < 0.1f;
        f.roll = 0;
        tell(STARTLE, f.x, f.y, f.by);
    }

    private void swim(Fish f, float dt) {
        f.t += dt;
        float speed = U.len(f.vx, f.vy);
        boolean fighting = f.state == Fish.HOOKED;
        float power = fighting ? 0.25f + 1.1f * f.effort : 0.22f + 0.55f * speed;
        f.beatPower += (Math.min(1.35f, power) - f.beatPower) * U.ease(7, dt);
        f.beat += (3.2f + 9.5f * f.beatPower) / (0.6f + 0.35f * f.size()) * dt;
        if (!fighting && f.state != Fish.LUNGE && f.state != Fish.MOUTH) f.gape += (0.06f + 0.06f * U.sin(time * 2.4f + f.id) - f.gape) * U.ease(6, dt);
        if (!fighting) f.roll += (0 - f.roll) * U.ease(3, dt);
        float ax = 0, ay = 0, sp = f.kind.speed;
        Tackle t = tackle[f.by];
        switch (f.state) {
            case Fish.ROAM:
                roam(f, dt);
                if (thief(f)) prowl(f);
                else notice(f, dt);
                break;
            case Fish.STALK:
                stalk(f, dt);
                break;
            case Fish.CURIOUS:
                curious(f, t, dt);
                break;
            case Fish.LUNGE:
                lunge(f, t, dt);
                break;
            case Fish.MOUTH:
                f.gape += (0.15f - f.gape) * U.ease(14, dt);
                f.vx *= 1 - U.ease(4, dt);
                f.vy *= 1 - U.ease(4, dt);
                float back = 0.5f * U.sin(f.t * 5);
                f.x += (f.vx + back * 0.3f) * dt;
                f.y += (f.vy + 0.25f) * dt;
                f.y = Math.min(f.y, bed(f.x) - f.size() * 0.2f);
                f.turnFace(4, dt);
                t.x = f.noseX();
                t.y = f.noseY();
                break;
            case Fish.FLEE:
                if (f.airborne) {
                    // Let go in mid-air: it still has to come down.
                    f.vy += 9 * dt;
                    f.x = U.clamp(f.x + f.vx * dt, f.size() * 0.42f, W - f.size() * 0.42f);
                    f.y += f.vy * dt;
                    f.look(f.vx, f.vy, 1.25f, 9, dt);
                    if (f.y > 0.12f + 0.10f * f.size()) {
                        f.airborne = false;
                        f.t = 0;
                        tell(FALL, f.x, 0, f.by);
                    }
                    break;
                }
                float k = U.exp(-f.t * 0.9f);
                go(f, f.runX * 4.2f * k * sp, f.runY * 4.2f * k * sp, 7, dt);
                keepIn(f);
                if (f.t > 3.2f) {
                    f.go(Fish.ROAM);
                    f.homeX += (f.x - f.homeX) * 0.5f;
                }
                break;
            case Fish.EATEN:
                eaten(f);
                break;
            case Fish.HOOKED:
                hooked(f, t, dt);
                break;
            default:
        }
    }

    private void hooked(Fish f, Tackle t, float dt) {
        if (t.fish != f) {
            // One of several on a string of feathers trails after the first.
            float back = 0.75f;
            Fish a = t.fish;
            if (a == null) return;
            int i = t.train[0] == f ? 0 : 1;
            float px = a.x + (t.tipX - a.x) * 0.13f * (i + 1) + 0.5f * (i == 0 ? 1 : -1), py = a.y + (t.tipY - a.y) * 0.13f * (i + 1);
            f.vx = (px - f.x) * 5;
            f.vy = (Math.max(0.15f, py) - f.y) * 5;
            f.x = U.clamp(f.x + f.vx * dt, f.size() * 0.42f, W - f.size() * 0.42f);
            f.y += f.vy * dt;
            f.effort = a.effort;
            f.roll = a.roll;
            f.look(a.runX * (i == 0 ? 1 : -1), a.runY, 1.0f, 6, dt);
            return;
        }
        if (t.state == Tackle.LANDING) {
            // Hangs from the rod beside the boat, for all to see.
            float k = U.ease(0.8f + 13 * t.t, dt);
            f.x += (t.tipX - f.x) * k;
            f.y += (Math.max(t.tipY + 0.45f + f.size() * 0.45f, 0.25f - 0.32f * f.size()) - f.y) * k;
            f.pitch += (-1.45f - f.pitch) * U.ease(6, dt);
            f.effort = 0.3f;
            f.gape = 0.35f;
            t.x = f.noseX();
            t.y = f.noseY();
            return;
        }
        float px = f.runX, py = f.runY;
        if (f.airborne) f.look(f.vx + 0.3f * f.runX, f.vy, 1.25f, 9, dt);
        else {
            // Tired or resting, the line has its head; coiled or running, it points where it goes.
            float e = f.vigour <= 0 ? 0 : f.move != 'r' ? 1 : f.turned < 0.45f ? 0.9f : 0.15f, lx = t.tipX - f.x, ly = t.tipY - f.y, l = U.len(lx, ly);
            f.look(px * e + lx / l * (1 - e), py * e + ly / l * (1 - e), 1.3f, f.coiled || f.turned < 0.45f ? 13 : 8, dt);
            // At the surface it thrashes lying flat; only the rod lifts it out.
            float steep = -(float) Math.asin(U.clamp((f.y + 0.10f) / (0.45f * f.size()), 0.12f, 1));
            if (f.pitch < steep) f.pitch += U.clamp((steep - f.pitch) * U.ease(12, dt), -7 * dt, 7 * dt);
        }
        f.gape += (0.25f + 0.2f * f.effort - f.gape) * U.ease(8, dt);
    }

    private void go(Fish f, float vx, float vy, float rate, float dt) {
        f.vx += (vx - f.vx) * U.ease(rate, dt);
        f.vy += (vy - f.vy) * U.ease(rate, dt);
        f.x += f.vx * dt;
        f.y += f.vy * dt;
        if (U.len(vx, vy) > 0.06f) f.look(vx, vy * 0.8f, 0.7f, 4, dt);
        else f.turnFace(3, dt);
        keepIn(f);
    }

    private void keepIn(Fish f) {
        // Nobody swims right through a neighbour.
        for (Fish o : fish) if (o != f && o.free()) {
            float dx = f.x - o.x, dy = f.y - o.y, room = 0.27f * (f.size() + o.size());
            // A steep one needs more room above and below.
            float tall = room * (0.85f + 0.5f * U.abs(U.sin(f.pitch))), way = dy > 0 || dy == 0 && f.id > o.id ? 1 : -1;
            if (U.abs(dx) < room * 1.7f && U.abs(dy) < tall) f.y += way * (0.006f + 0.012f * (1 - U.abs(dy) / tall));
        }
        float h = f.size() * 0.42f;
        f.x = U.clamp(f.x, h, W - h);
        f.y = U.clamp(f.y, 0.12f + 0.10f * f.size(), bed(f.x) - f.size() * 0.18f);
        // Below hulls and ice, but without a jump.
        float top = roof(f);
        if (f.y < top) f.y = Math.min(top, f.y + 0.05f);
    }

    private void roam(Fish f, float dt) {
        float wide = 1.4f + 0.25f * f.kind.speed, tx = f.homeX + wide * U.drift(time * 0.42f * f.kind.speed, f.id), ty = f.homeY + 0.35f * U.drift(time * 0.5f, f.id + 40);
        tx = U.clamp(tx, f.size() * 0.5f, W - f.size() * 0.5f);
        float dx = tx - f.x, dy = ty - f.y, d = U.len(dx, dy), v = 0.75f * f.kind.speed * U.sat(d * 1.3f);
        if (d < 0.05f) v = 0;
        float x = f.x;
        go(f, d < 0.01f ? 0 : dx / d * v, d < 0.01f ? 0 : dy / d * v, 2, dt);
        // Newcomers swim in from the side.
        if (x < f.size() * 0.42f || x > W - f.size() * 0.42f) f.x = x + (x < W / 2 ? 1 : -1) * 0.9f * dt;
    }

    /** Would this fish take that lure, if it were near? */
    public boolean likes(Fish f, int lure) { return !thief(f) && (f.kind.likes & Lure.bit(lure)) != 0 && asked(f); }

    /** How many more the string of feathers may take: never one too many. */
    private int room(Tackle t) {
        if (water.contest() || t.fish == null) return 2;
        for (int i = 0; i < left.length; i++) if (Kind.ALL[water.want[i][0]] == t.fish.kind) return Math.min(2, left[i] - 1);
        return 0;
    }

    /** Fish that nobody asked for, or no more of, leave every lure alone: whatever bites counts. */
    private boolean asked(Fish f) {
        if (water.contest()) return true;
        for (int i = 0; i < left.length; i++) if (left[i] > 0 && (Kind.ALL[water.want[i][0]] == f.kind || water.want[i][0] == Kind.PIKE && !thief(f))) return true;
        return false;
    }

    private void notice(Fish f, float dt) {
        if (f.t < 0.6f || over != 0) return;
        for (Tackle t : tackle) {
            if (t.state != Tackle.WATER && !(t.state == Tackle.BITE && t.lure == Lure.STRING) || !likes(f, t.lure)) continue;
            float d = U.len(t.x - f.x, t.y - f.y), sight = (water.night && t.lure != Lure.LAMP ? 2.6f : 3.6f) + 0.4f * f.size();
            if (d > sight) continue;
            // Something that lands or moves is seen from afar, something still only from close by.
            f.interest += (0.16f + 1.5f * t.stir) * (1.15f - d / sight) * dt * 1.6f;
            if (f.interest > 0.34f) {
                f.go(Fish.CURIOUS);
                f.by = t.who;
                f.nerve = 0;
                f.startles = 0;
                tell(NOTICE, f.x, f.y, t.who);
                return;
            }
        }
        f.interest = Math.max(0, f.interest - 0.05f * dt);
    }

    private void curious(Fish f, Tackle t, float dt) {
        boolean more = t.state == Tackle.BITE && t.lure == Lure.STRING && t.trains < room(t);
        if (t.state != Tackle.WATER && !more || !likes(f, t.lure)) {
            f.go(Fish.ROAM);
            f.interest = f.nerve = 0;
            return;
        }
        float nx = t.x - f.noseX(), ny = t.y - f.noseY(), side = f.x < t.x ? -1 : 1, stand = 0.55f + 0.12f * f.size();
        // It hangs just behind the lure, nose towards it.
        float tx = t.x + side * (stand + f.size() * 0.45f), ty = t.y - 0.05f + 0.07f * U.sin(f.t * 3);
        if (tx < f.size() * 0.45f) tx = t.x + stand + f.size() * 0.45f;
        if (tx > W - f.size() * 0.45f) tx = t.x - stand - f.size() * 0.45f;
        float dx = tx - f.x, dy = ty - f.y, d = U.len(dx, dy), v = U.sat(d * 1.6f) * (1.5f + 0.9f * f.kind.speed);
        // One at a time: the others wait their turn a little further off.
        for (Fish o : fish) if (o != f && o.state == Fish.CURIOUS && o.by == f.by && o.nerve > f.nerve + 0.02f && U.len(o.x - f.x, o.y - f.y) < 1.1f) v *= 0.3f;
        f.vx += (dx / Math.max(d, 0.01f) * v - f.vx) * U.ease(4.5f, dt);
        f.vy += (dy / Math.max(d, 0.01f) * v - f.vy) * U.ease(4.5f, dt);
        f.x += f.vx * dt;
        f.y += f.vy * dt;
        // Which way it faces goes by its body, not by its nose, or it would turn to and fro over a lure that is close.
        float way = t.x - f.x;
        f.look(nx * way > 0 ? nx : way * 0.1f, ny, 0.8f, 6, dt);
        keepIn(f);
        float gap = U.len(nx, ny);
        boolean near = gap < stand + 0.45f;
        int temper = f.kind.temper;
        if (near) {
            float hurry = 1 / f.kind.patience;
            if (t.stir > 0.30f && t.t > 0.4f) {
                if (temper == Kind.CHASER) f.nerve += 2.2f * hurry * dt;
                else if (f.t > 0.35f) {
                    startle(f, t);
                    return;
                }
            } else if (temper == Kind.CHASER) f.nerve += (t.stir > 0.06f ? 0.8f : 0.40f) * hurry * dt;
            else f.nerve += hurry * dt;
            f.interest = Math.min(1, f.interest + 0.1f * dt);
        } else {
            f.nerve = Math.max(0, f.nerve - 0.3f * dt);
            f.interest += (0.5f * t.stir - 0.07f) * dt;
            if (U.len(f.x - t.x, f.y - t.y) > 6.5f || f.interest < 0.05f) {
                f.go(Fish.ROAM);
                f.interest = 0;
                f.homeX = U.clamp(f.x, 1, W - 1);
                return;
            }
        }
        f.gape += (0.05f + 0.25f * f.nerve - f.gape) * U.ease(8, dt);
        if (f.nerve >= 1) {
            f.go(Fish.LUNGE);
            tell(NIBBLE, t.x, t.y, t.who);
        }
    }

    private void startle(Fish f, Tackle t) {
        f.startles++;
        if (f.kind.temper == Kind.SHY || f.startles >= 4) {
            bolt(f, t.x, t.y);
            return;
        }
        // Backs off, keeps looking.
        float dx = f.x - t.x, dy = f.y - t.y, l = Math.max(0.1f, U.len(dx, dy));
        f.vx = dx / l * 3.4f;
        f.vy = dy / l * 1.5f;
        f.nerve = 0;
        f.t = 0;
        tell(STARTLE, f.x, f.y, t.who);
    }

    /** Seconds between opening its mouth and closing it on the lure. */
    public static final float STRIKE = 0.42f;

    private void lunge(Fish f, Tackle t, float dt) {
        boolean more = t.state == Tackle.BITE && t.lure == Lure.STRING && t.trains < room(t);
        if (t.state != Tackle.WATER && !more) {
            f.go(Fish.ROAM);
            f.interest = f.nerve = 0;
            return;
        }
        float nx = t.x - f.noseX(), ny = t.y - f.noseY(), d = U.len(nx, ny);
        f.gape += (1 - f.gape) * U.ease(9, dt);
        float close = f.t < STRIKE * 0.45f ? -0.5f : U.sat((f.t - STRIKE * 0.45f) / (STRIKE * 0.4f)) * 9;
        f.vx = nx * close;
        f.vy = ny * close;
        f.x += f.vx * dt;
        f.y += f.vy * dt;
        f.look(nx * f.face > 0 ? nx : f.face * 0.05f, ny, 0.8f, 7, dt);
        keepIn(f);
        // Taken away from under its nose.
        if (t.stir > 0.30f && f.kind.temper != Kind.CHASER && f.t < STRIKE) {
            f.nerve = 0;
            f.state = Fish.CURIOUS;
            startle(f, t);
            tell(MISS, t.x, t.y, t.who);
            return;
        }
        if (f.t > STRIKE && d < 0.35f || f.t > STRIKE * 1.6f && d < 0.7f) {
            f.go(Fish.MOUTH);
            f.vx = f.face * -0.5f;
            f.vy = 0.8f;
            if (more) {
                t.train[t.trains++] = f;
                t.t = Math.max(0, t.t - 0.8f);
            } else {
                t.fish = f;
                t.trains = 0;
                t.go(Tackle.BITE);
                t.queueX = t.queueY = 0;
            }
            tell(BITE, t.x, t.y, t.who);
        } else if (f.t > STRIKE * 2.2f) {
            f.go(Fish.CURIOUS);
            f.nerve = 0.4f;
        }
    }

    // ---- A pike that steals ----------------------------------------------------------------------------------------

    public boolean thief(Fish f) { return water.thief && f.kind == Kind.ALL[Kind.PIKE]; }

    private Fish prey(Fish f) {
        for (Tackle t : tackle)
            if (t.state == Tackle.FIGHT && t.trains == 0 && t.fish != null && !t.fish.airborne && t.fish.size() < f.size() * 0.75f && U.len(t.fish.x - f.x, t.fish.y - f.y) < 5.5f) return t.fish;
        return null;
    }

    private void prowl(Fish f) {
        if (f.t > 3.5f && prey(f) != null) {
            f.go(Fish.STALK);
            f.nerve = 0;
            tell(NOTICE, f.x, f.y, 0);
        }
    }

    /** Comes nearer in full view, opens its mouth, then takes the fish; hook and all. */
    private void stalk(Fish f, float dt) {
        Fish q = prey(f);
        if (q == null) {
            f.go(Fish.ROAM);
            f.nerve = 0;
            return;
        }
        float dx = q.x - f.noseX(), dy = q.y - f.noseY(), d = Math.max(0.05f, U.len(dx, dy));
        if (f.nerve == 0) {
            float v = U.sat(f.t / 0.8f) * (d > 2.2f ? 1.15f : 0.75f);
            go(f, dx / d * v, dy / d * v, 4, dt);
            f.look(dx, dy, 0.8f, 6, dt);
            if (d < 1.35f) f.nerve = 0.001f;
        } else {
            f.nerve += dt / 0.75f;
            f.gape += (1 - f.gape) * U.ease(8, dt);
            float v = f.nerve < 0.75f ? 0.5f : 7;
            go(f, dx / d * v, dy / d * v, 9, dt);
            if (d > 2.4f) f.nerve = 0;
            else if (f.nerve > 0.75f && d < 0.55f) {
                Tackle t = tackle[q.by];
                // The small one is gone; another swims in later.
                q.go(Fish.EATEN);
                q.into = f;
                q.offX = q.x - f.noseX();
                q.offY = q.y - f.noseY();
                f.by = t.who;
                t.fish = f;
                f.go(Fish.HOOKED);
                f.vigour = 1;
                f.at = -1;
                f.effort = 0;
                begin(t);
                t.t = 0;
                start(f, t, 'r');
                tell(STOLEN, f.x, f.y, t.who);
            }
        }
    }

    private void eaten(Fish f) {
        float a = f.swallowed();
        if (a >= 0) {
            // Held across the jaws for a moment, then drawn in.
            Fish p = f.into;
            float in = U.step(0.25f, 1, a), near = 1 - 0.75f * U.step(0, 0.4f, a);
            f.x = U.mix(p.noseX() + f.offX * near, p.x, in);
            f.y = U.mix(p.noseY() + f.offY * near, p.y, in);
            f.pitch += (p.pitch * p.face * f.face - f.pitch) * U.ease(5, 1 / 60f);
            p.gape = Math.max(p.gape, 0.95f * (1 - U.step(0.6f, 1, a)));
            return;
        }
        f.into = null;
        f.x = -2;
        f.y = f.homeY;
        if (f.t > 5) {
            f.go(Fish.ROAM);
            f.x = f.homeX < W / 2 ? -0.5f * f.size() : W + 0.5f * f.size();
            f.vigour = 1;
            f.interest = f.nerve = f.roll = 0;
        }
    }

    // ---- Others ----------------------------------------------------------------------------------------------------

    private void crabs(float dt) {
        for (int i = 0; i < crabX.length; i++) {
            Tackle t = you;
            boolean low = t.state == Tackle.WATER && t.y > bed(t.x) - 0.6f && U.abs(t.x - crabX[i]) < 3.2f && t.lure != Lure.FEATHER;
            float to = low ? t.x : W * (0.4f + 0.45f * (i + 0.5f) / crabX.length) + 0.8f * U.drift(time * 0.6f, i);
            float d = to - crabX[i];
            crabX[i] += U.clamp(d * 3, -1, 1) * (low ? 1.0f : 0.4f) * dt;
            boolean at = low && U.abs(d) < 0.4f && t.stir < 0.3f;
            crabGrip[i] = U.sat(crabGrip[i] + (at ? 1.1f : -1.5f) * dt);
            if (crabGrip[i] >= 1) {
                crabGrip[i] = 0;
                snap(t, 2);
            }
        }
    }
}
