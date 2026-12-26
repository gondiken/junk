package sis.sim;

import java.util.ArrayList;

/** A match: a base, the pile on it, whose turn it is, who has let what fall, and the habits of the animals. */
public final class Pile {
    public static final int MELON = 0, BOAT = 1, SWING = 2, SAW = 3, SLED = 4, CRESCENT = 5;
    static final String[] BASE = {"melon", "boat", "plank", "saw", "sled", "crescent"};
    /** Radius of the belly drawn for each, or the distance to the pivot. */
    static final float[] RADIUS = {6, 5, 9.5f, .12f, 7, 3.3f}, MOST = {.2f, .2f, .2f, .13f, .2f, .3f}, DEPTH = {.5f, .5f, 0, 0, .3f, .58f};
    public static final int SEATS = 3;
    /** How many cushions each player has here. */
    public int seats = SEATS;
    /** Nothing in hand; an animal on its way or still rocking; habits running before the next turn; over. */
    public static final int READY = 0, MOVING = 1, HABITS = 2, OVER = 3;

    public final Kind[] kinds;
    public World world = new World();
    public int players, turn, dropped, phase, loser = -1, baseType;
    public final int[] fallen = new int[3];
    /** Animals that have just come down on the table, for the picture to carry off. */
    public final ArrayList<Body> down = new ArrayList<Body>();
    /** Things that happened, for sounds: the body and what it did. */
    public Listener listener;
    public interface Listener { void event(int what, Body b, float strength); }
    public static final int KNOCK = 0, HOPPED = 1, PRICKED = 2, STUCK = 3, LAID = 4, FELL = 5, WALKED = 6, WOKE = 7, LEAPT = 8, DOZED = 9, CALMED = 10;
    /** A knock harder than this wakes a sleeper: a drop from about a quarter of an animal's height. */
    public static float WAKE = 4.5f, UP = 3.6f, ASIDE = 2.8f;
    public static int PUSH = 6;
    /** Where nobody may be woken; and how lightly they sleep, 1 as usual. */
    public boolean hush;
    public float deep = 1;
    /** How many have been woken, by each player. */
    public int[] woke = new int[3];

    private int quiet, time;
    private Body latest;
    /** Per body, by its number: turns on the pile, hops left, kicks given. */
    private int serial;

    public Pile(Kind[] kinds, int base, int players) {
        this.kinds = kinds; this.players = players; baseType = base;
        Shape s = Kind.find(kinds, BASE[base]).shape;
        Body b = new Body(s, 1);
        float mass = 3;
        b.mass = mass; b.im = 1 / mass; b.ii = 1 / (mass * s.inertia);
        b.grip = base == SLED ? .5f : .85f;
        Base g = new Base();
        g.body = b; g.radius = RADIUS[base]; g.most = MOST[base]; g.drag = 1.2f;
        if (base == SWING) {
            g.type = Base.HANG;
            b.y = 1.0f; g.py = b.y + g.radius; g.drag = .8f;
        } else if (base == SAW) {
            g.type = Base.TIP; b.y = .62f + .11f + .02f; g.py = b.y - g.radius; g.spring = 26;
        } else {
            g.type = Base.ROCK;
            // The model's top lies at height zero, its belly at -DEPTH.
            float bottom = -DEPTH[base] - .02f - s.cy;
            g.above = g.radius + bottom; g.py = 0; b.y = -bottom;
        }
        world.base = g; world.roll = .04f;
        world.add(b);
    }

    private Pile(Kind[] k) { kinds = k; }

    /** The same match to try things out on; nobody hears about it. */
    public Pile copy() {
        Pile p = new Pile(kinds);
        p.world = world.copy(); p.players = players; p.turn = turn; p.dropped = dropped; p.phase = phase; p.loser = loser; p.baseType = baseType;
        System.arraycopy(fallen, 0, p.fallen, 0, 3);
        System.arraycopy(woke, 0, p.woke, 0, 3);
        p.hush = hush; p.deep = deep; p.seats = seats; p.quiet = quiet; p.time = time; p.serial = serial;
        p.latest = latest == null ? null : world.bodies.indexOf(latest) < 0 ? latest : p.world.bodies.get(world.bodies.indexOf(latest));
        return p;
    }

    private void tell(int what, Body b, float s) { if (listener != null) listener.event(what, b, s); }

    public Body make(int kind) {
        Kind k = kinds[kind];
        Body b = new Body(k.shape, k.weight);
        b.kind = kind; b.grip = k.habit == Kind.SLIP ? .12f : .85f;
        b.order = serial++;
        return b;
    }

    /** Puts an animal on the pile without a turn, to set up a picture. */
    public Body place(int kind, float x, float a, int side) {
        Body b = make(kind);
        b.x = x; b.a = a; b.side = side;
        b.y = world.landing(b.shape, x, top() + b.shape.reach + .3f, a);
        world.add(b);
        return b;
    }

    public Body drop(int kind, float x, float y, float a) {
        Body b = make(kind);
        b.x = x; b.y = y; b.a = a; b.side = turn;
        // The cat always comes down feet first.
        if (kinds[kind].habit == Kind.UPRIGHT) b.upright = 160;
        b.vy = -.4f;
        world.add(b);
        latest = b; dropped++;
        phase = MOVING; quiet = 0; time = 0;
        return b;
    }

    public float top() {
        float t = world.base.body.y;
        for (int i = 0; i < world.bodies.size(); i++) { Body b = world.bodies.get(i); if (b != world.base.body && !b.touchedGround) t = Math.max(t, highest(b)); }
        return t;
    }

    /** The highest point of what stands near a place, for a bell that hangs there. */
    public float topAt(float x, float wide) {
        float t = world.base.body.y;
        for (int n = 0; n < world.bodies.size(); n++) {
            Body b = world.bodies.get(n);
            if (b == world.base.body || b.touchedGround) continue;
            for (float[] p : b.shape.piece) for (int i = 0, o = p.length - 2; i < p.length; o = i, i += 2) {
                float x0 = b.worldX(p[o], p[o + 1]), y0 = b.worldY(p[o], p[o + 1]), x1 = b.worldX(p[i], p[i + 1]), y1 = b.worldY(p[i], p[i + 1]);
                // The part of this edge that lies between the two sides.
                float lo = x - wide, hi = x + wide;
                if (Math.max(x0, x1) < lo || Math.min(x0, x1) > hi) continue;
                for (int k = 0; k < 2; k++) {
                    float at = k == 0 ? Math.max(lo, Math.min(hi, x0)) : Math.max(lo, Math.min(hi, x1)), q = Math.abs(x1 - x0) < 1e-4f ? 0 : (at - x0) / (x1 - x0);
                    t = Math.max(t, Math.abs(x1 - x0) < 1e-4f ? Math.max(y0, y1) : y0 + (y1 - y0) * q);
                }
            }
        }
        return t;
    }

    static float highest(Body b) {
        float t = -9;
        for (float[] p : b.shape.piece) for (int i = 0; i < p.length; i += 2) t = Math.max(t, b.worldY(p[i], p[i + 1]));
        return t;
    }

    /** The number of the animal put down last. */
    public int last() { return latest == null ? -1 : latest.order; }

    /** Animals still up. */
    public int height() {
        int n = 0;
        for (int i = 0; i < world.bodies.size(); i++) { Body b = world.bodies.get(i); if (b != world.base.body && b.kind != Kind.EGG_KIND) n++; }
        return n;
    }

    public void step() {
        world.step();
        time++;
        push();
        habits();
        wake();
        ArrayList<Body> list = world.bodies;
        for (int i = list.size() - 1; i >= 0; i--) {
            Body b = list.get(i);
            if (b.knock > .7f) tell(KNOCK, b, b.knock);
            if (b == world.base.body || !b.touchedGround && Math.abs(b.x) < 9) continue;
            if (b.down == 0) tell(FELL, b, b.knock);
            if (++b.down < 22) continue;
            world.remove(b);
            // Whoever put down the last animal answers for what falls.
            int who = latest == null ? turn : latest.side;
            b.side = who;
            down.add(b);
            if (b.kind != Kind.EGG_KIND && loser < 0) {
                if (++fallen[who] >= seats && loser < 0) loser = who;
            }
        }
        if (phase == MOVING || phase == HABITS) {
            boolean falling = false;
            for (int i = 0; i < list.size(); i++) if (list.get(i).touchedGround) falling = true;
            quiet = !falling && world.quiet(.3f) ? quiet + 1 : 0;
            // A pile that keeps rocking a little must not hold up the match.
            if (quiet > 8 || time > 270 && !falling) settled();
        }
    }

    private void settled() {
        quiet = 0; time = 0;
        if (loser >= 0) { phase = OVER; return; }
        if (phase == MOVING && startHabits()) { phase = HABITS; return; }
        // The rocking lulls everyone to sleep again, but for those that have just been woken.
        for (int i = 0; i < world.bodies.size(); i++) { Body b = world.bodies.get(i); if (b.kind >= 0 && b.kind != Kind.EGG_KIND && b.woken < 0 && !b.asleep) { b.asleep = true; tell(DOZED, b, 1); } }
        turn = (turn + 1) % players;
        phase = READY;
    }

    /** What the animals already up do between turns. Returns whether any did. */
    private boolean startHabits() {
        boolean any = false;
        for (int i = 0; i < world.bodies.size(); i++) {
            Body b = world.bodies.get(i);
            if (b.kind < 0 || b == latest) continue;
            b.turns++;
            int h = kinds[b.kind].habit;
            // Whoever an earlier drop woke jumps now, away from the knock.
            if (b.woken >= 0 && b.woken < dropped && calmed(b)) { b.woken = -1; b.asleep = true; tell(CALMED, b, 1); }
            if (b.woken >= 0 && b.woken < dropped) {
                leap(b); any = true; tell(LEAPT, b, 1);
                if (h != Kind.EGG) continue;
            }
            if (h == Kind.WALK && Math.cos(b.a) > .7) { b.busy = 24; any = true; tell(WALKED, b, 1); }
            if (h == Kind.EGG && b.turns == 2 && Math.cos(b.a) > .3) {
                Body e = make(Kind.EGG_KIND);
                float dir = b.flip ? 1 : -1;
                for (int k = 0; k < 14; k++) {
                    float px = b.worldX(dir * (.42f + k * .04f), .05f + k * .03f), py = b.worldY(dir * (.42f + k * .04f), .05f + k * .03f);
                    if (world.clearance(e.shape, px, py, 0, .1f) < .01f) continue;
                    e.x = px; e.y = py; e.side = b.side; world.add(e); any = true; tell(LAID, e, 1);
                    break;
                }
            }
        }
        return any;
    }

    /** One that is awake drops off again when the new one was set down against it, or on whoever lies on top of it: company calms it. */
    private boolean calmed(Body b) {
        if (latest == null || latest == b || latest.touchedGround) return false;
        if (beside(latest, b)) return true;
        for (int i = 0; i < world.bodies.size(); i++) { Body o = world.bodies.get(i); if (o.kind >= 0 && o != b && o != latest && o.y > b.y && beside(o, b) && beside(latest, o)) return true; }
        return false;
    }
    private boolean beside(Body a, Body b) { return world.clearance(a.shape, a.x, a.y, a.a, NEAR + .01f, b) < NEAR; }
    private static final float NEAR = .06f;
    /** Sleepers that get a hard knock wake up; they jump once the next animal is down. */
    private void wake() {
        if (phase != MOVING && phase != HABITS) return;
        for (int i = 0; i < world.bodies.size(); i++) {
            Body b = world.bodies.get(i);
            if (!b.asleep || b.touchedGround || b.jolt < threshold(b)) continue;
            b.asleep = false; b.woken = dropped; b.wokenBy = latest == null ? -1 : latest.side;
            b.leap = latest != null && latest != b ? latest.x > b.x ? -1 : 1 : b.x > 0 ? -1 : 1;
            if (latest != null && latest.side >= 0) woke[latest.side]++;
            tell(WOKE, b, b.jolt);
            if (hush && loser < 0) loser = latest == null ? turn : latest.side;
        }
    }
    /** The snail sleeps through everything, the frog wakes easily. */
    public float threshold(Body b) { int h = kinds[b.kind].habit; return h == Kind.STICK ? 1e9f : deep * (h == Kind.HOP ? WAKE * .7f : WAKE); }
    /** Everyone already there sleeps. */
    public void lull() { for (int i = 0; i < world.bodies.size(); i++) { Body b = world.bodies.get(i); if (b.kind >= 0 && b.kind != Kind.EGG_KIND) b.asleep = true; } }
    /** Wakes one as if by a player's drop, for lessons. */
    public void rouse(int place, int way, int by) { Body b = world.bodies.get(place + 1); b.asleep = false; b.woken = dropped; b.leap = way; b.wokenBy = by; }
    /** Works out on a copy, a few steps at a time, who an animal let go somewhere would wake, and who that is awake it would calm. */
    public static final class Forecast {
        private final Pile p; private final ArrayList<Body> asleep = new ArrayList<Body>(), real = new ArrayList<Body>(), calmed = new ArrayList<Body>();
        private int steps;
        public Forecast(Pile pile, int kind, float x, float y, float a) {
            p = pile.copy(); p.hush = false;
            for (int i = 0; i < p.world.bodies.size(); i++) if (p.world.bodies.get(i).asleep) { asleep.add(p.world.bodies.get(i)); real.add(pile.world.bodies.get(i)); }
            final Pile from = pile;
            p.listener = new Listener() { public void event(int what, Body b, float s) { if (what == CALMED) for (int i = 0; i < from.world.bodies.size(); i++) if (from.world.bodies.get(i).order == b.order && from.world.bodies.get(i).kind == b.kind) calmed.add(from.world.bodies.get(i)); } };
            p.drop(kind, x, y, a);
        }
        public ArrayList<Body> calmed() { return calmed; }
        /** True once it is known. */
        public boolean run(int n) { while (n-- > 0 && !done()) { p.step(); steps++; } return done(); }
        private boolean done() { return steps >= 300 || p.phase == READY || p.phase == OVER; }
        /** Those that would wake; their side is in ways. */
        public ArrayList<Body> woken(ArrayList<Integer> ways) {
            ArrayList<Body> w = new ArrayList<Body>();
            for (int i = 0; i < asleep.size(); i++) if (asleep.get(i).woken >= 0) { w.add(real.get(i)); ways.add(asleep.get(i).leap); }
            return w;
        }
    }
    /** The way a jump of this one would go as things stand: places by turns, one for every five steps. */
    public float[] way(Body b, int leap) {
        Pile p = copy(); Body c = p.world.bodies.get(world.bodies.indexOf(b)); float[] w = new float[2 * 9];
        c.leap = leap; c.asleep = false; p.leap(c);
        for (int i = 0; i < 45; i++) { if (i % 5 == 0) { w[i / 5 * 2] = c.x; w[i / 5 * 2 + 1] = c.y; } p.push(); p.world.step(); }
        return w;
    }
    private void leap(Body b) { b.woken = -1; b.push = PUSH; }
    /** Legs push for a moment, so that even one with others on its back gets off. */
    private void push() {
        for (int i = 0; i < world.bodies.size(); i++) {
            Body b = world.bodies.get(i);
            if (b.push <= 0) continue;
            b.push--; float up = kinds[b.kind].habit == Kind.HOP ? UP * 1.2f : UP;
            b.vy = Math.max(b.vy, up); if (b.vx * b.leap < ASIDE) b.vx = ASIDE * b.leap;
        }
    }
    public int awake() { int n = 0; for (int i = 0; i < world.bodies.size(); i++) if (world.bodies.get(i).woken >= 0) n++; return n; }

    private void habits() {
        for (int i = 0; i < world.bodies.size(); i++) {
            Body b = world.bodies.get(i);
            if (b.kind < 0 || b.touchedGround) continue;
            int h = kinds[b.kind].habit;
            if (h == Kind.WALK) { b.walk = b.busy > 0 ? (b.flip ? -.8f : .8f) : 0; if (b.busy > 0) b.busy--; }
            if (h == Kind.STICK) { int n = world.glues.size(); world.stick(b, 170); if (world.glues.size() > n) tell(STUCK, b, 1); }
            if (h == Kind.UPRIGHT && b.upright > 0 && b == latest && phase == MOVING) { if (world.touching(b) && time > 30) b.upright = Math.max(0, b.upright - 6); }
            else if (h == Kind.UPRIGHT) b.upright = 0;
            if (h == Kind.HOP && latest != null && latest != b && b.hopped != latest.order && phase == MOVING && world.touching(b, latest)) {
                b.hopped = latest.order; b.wait = 9;
            }
            if (b.wait > 0 && --b.wait == 0) { b.vy += 2.6f; tell(HOPPED, b, 1); }
            if (h == Kind.PRICK && phase == MOVING) world.prick(b, this);
        }
    }

    void pricked(Body b) { tell(PRICKED, b, 1); }
}
