package ashore.sim;

import java.util.ArrayList;
import java.util.List;

/** One stretch of the way: what stands where, what lives there, and when the water comes. Built from left to right in code; z runs ahead. */
public final class Level {
    // ---- solid things
    public static final int HULL = 0, DECK = 1, CRATE = 2, ROCK = 3, IRON = 4, CABIN = 5, BONE = 6, STONE = 7, CORAL = 8, PLANKS = 9, FLOAT = 10, DOOR = 11, BOARDS = 12, PLATE = 13, LIFT = 14, WALL = 15, PIPE = 16, TILT = 17, HID = 18;
    public static final class Solid {
        public int id, look; public float x0, y0, z0, x1, y1, z1; /** Rises by this much towards z1 (a gangway). */ public float ramp;
        /** Moved from where it was built, and how fast it is moving. */ public float dx, dy, dz, vx, vy, vz;
        /** Travels by mx, my, mz and back; a door goes once when its signal is on. */ public float mx, my, mz, period, phase; public int signal = -1; public float shut = 1;
        public boolean gone, on, open; public float shake, act;
        public float cx() { return (x0 + x1) / 2 + dx; } public float cz() { return (z0 + z1) / 2 + dz; } public float top() { return y1 + dy; }
        public float topAt(float z) { if (ramp == 0) return y1 + dy; float t = (z - z0 - dz) / (z1 - z0); return y1 + dy + ramp * (t < 0 ? 0 : t > 1 ? 1 : t); }
        public Solid moves(float x, float y, float z, float seconds, float at) { mx = x; my = y; mz = z; period = seconds; phase = at; return this; }
        public Solid opens(int s, float x, float y, float z) { signal = s; mx = x; my = y; mz = z; return this; }
        public Solid ramp(float r) { ramp = r; return this; }
    }
    // ---- what the hook holds on to
    public static final int RING = 0, CLEAT = 1, CHAIN = 2, BELL = 3, LAMP = 4, LADDER = 5;
    public static final class Grip { public int id, kind; public float x, y, z; /** Where she ends up standing after a cleat. */ public float lx, ly, lz; public int signal = -1; public boolean used, hidden; public float pull; public Solid on; public float swing; }
    // ---- light things and living things
    public static final int BOX = 0, STONE_ = 1, SPIKY = 2, FIND = 3, SHELL = 4, BUOY = 5, HEART = 6, GLOW = 7, MAN = 8;
    public static final int CRAB = 0, POT = 1, EEL = 2, URCHIN = 3, JELLY = 4, GULL = 5, RAY = 6, ANGLER = 7;
    public static final class Put { public int kind, extra; public float x, y, z, a, b, c, period, phase; }

    public String name = "", id = ""; public int land;
    public final List<Solid> solids = new ArrayList<Solid>(); public final List<Grip> grips = new ArrayList<Grip>(); public final List<Put> things = new ArrayList<Put>(), beasts = new ArrayList<Put>();
    /** Pure scenery: kind, x, y, z, turn, size. */ public final List<float[]> dress = new ArrayList<float[]>();
    public float sx, sy, sz; /** Below this one falls out of the world. */ public float pit = -12;
    /** Holes in the bed: x0, z0, x1, z1. */ public final List<float[]> holes = new ArrayList<float[]>();
    // the water: first signs, how long signs last, how long it stays, dry time after; height
    public float first = 1e9f, signs = 7, stay = 11, dry = 40, high = 3.2f;
    public boolean dark, wind; public float windX, windZ;
    /** Refuges for a crossing: x, y, z of the places where people wait, one after the other; how many people. */
    public final List<float[]> refuge = new ArrayList<float[]>(); public int folk;
    /** A great one: 1 crab, 2 eel, 3 octopus, 4 angler, 5 skua, 6 the sea. */ public int great; public float gx, gy, gz;
    /** Posts one can brace against: x, y, z. */ public final List<float[]> posts = new ArrayList<float[]>();
    /** Words said by somebody when she gets to z: z, then the text. */ public final List<Object[]> says = new ArrayList<Object[]>();
    public float endZ; public int signals;
    /** Somebody to help on the way: name, or null. */ public String[] helps = new String[0];

    // ---- one way through, for the test players and for the hand that points when somebody is stuck
    public static final int GO = 0, HOOK = 1, SWING = 2, DRY = 3, TAKE = 4, TOSS = 5, DRAG = 6, CHAINS = 7, WET = 8, RIDE = 9, FIGHT = 10, CROSS = 11, HOP = 12, LURE = 13, PARK = 14, COAX = 15;
    public static final class Step { public int kind; public float x, y, z, r = .7f; public Object o; public Object to; public float secs; }
    public final List<Step> route = new ArrayList<Step>();
    public Step step(int kind, float x, float y, float z, Object o) { Step s = new Step(); s.kind = kind; s.x = x; s.y = y; s.z = z; s.o = o; route.add(s); return s; }

    // ---- building
    public Level(String id, String name, int land) { this.id = id; this.name = name; this.land = land; }
    public Level start(float x, float y, float z) { sx = x; sy = y; sz = z; return this; }
    public Level water(float first, float signs, float stay, float dry, float high) { this.first = first; this.signs = signs; this.stay = stay; this.dry = dry; this.high = high; return this; }
    /** A box standing with its middle at x, z; w wide, d deep, from bottom to top. */
    public Solid solid(int look, float x, float z, float w, float d, float bottom, float top) { Solid s = new Solid(); s.id = solids.size(); s.look = look; s.x0 = x - w / 2; s.x1 = x + w / 2; s.z0 = z - d / 2; s.z1 = z + d / 2; s.y0 = bottom; s.y1 = top; solids.add(s); return s; }
    public Grip grip(int kind, float x, float y, float z) { Grip g = new Grip(); g.id = grips.size(); g.kind = kind; g.x = x; g.y = y; g.z = z; g.lx = x; g.ly = y; g.lz = z; grips.add(g); return g; }
    public Grip ring(float x, float y, float z) { return grip(RING, x, y, z); }
    /** A cleat on an edge facing the start; she is hauled up and stands a little behind it. */
    public Grip cleat(float x, float y, float z) { Grip g = grip(CLEAT, x, y + .12f, z); g.lx = x; g.ly = y; g.lz = z + .8f; return g; }
    public Grip chain(float x, float y, float z, int signal) { Grip g = grip(CHAIN, x, y, z); g.signal = signal; return g; }
    public Grip lamp(float x, float y, float z) { endZ = z; return grip(LAMP, x, y, z); }
    public Put thing(int kind, float x, float y, float z) { Put p = new Put(); p.kind = kind; p.x = x; p.y = y; p.z = z; things.add(p); return p; }
    public Put beast(int kind, float x, float y, float z) { Put p = new Put(); p.kind = kind; p.x = x; p.y = y; p.z = z; beasts.add(p); return p; }
    public Level dress(int kind, float x, float y, float z, float turn, float size) { dress.add(new float[]{kind, x, y, z, turn, size}); return this; }
    public Level hole(float x0, float z0, float x1, float z1) { holes.add(new float[]{x0, z0, x1, z1}); return this; }
    public Level say(float z, String who, String words) { says.add(new Object[]{z, who, words}); return this; }
    public boolean inHole(float x, float z) { for (float[] h : holes) if (x > h[0] && x < h[2] && z > h[1] && z < h[3]) return true; return false; }
    /** Is something of the painting hidden here? */
    public boolean finds() { for (Put q : things) if (q.kind == FIND) return true; return false; }
}
