package heist.sim;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** One building with everything in it. Never changes while a job is played; what happens is in State. */
public final class Job {
    // who
    public static final int ME = 0, MIA = 1, LEO = 2, NANA = 3;
    // what stands in a room
    public static final int WARDROBE = 1, VASE = 2, SAFE = 3, STAND = 4, KETTLE = 5, LOO = 6, PHONE = 7, CLOCK = 8, LIGHT = 9, SWITCH = 10, PLATE = 11, FRIDGE = 12;
    // what is between two rooms
    public static final int OPEN = 0, WALL = 1, DOOR = 2, LOCK = 3, SHUTTER = 6, DETECTOR = 8, LASER = 9;
    // what goes up
    public static final int STAIRS = 1, LADDER = 2, PIPE = 3, LIFT = 4;
    public static final int GUARD = 0, DOG = 1, PORTER = 2;

    public static final class Thing { public int kind, node, group, loot = -1, pair = -1, id; /** Which way somebody on the phone looks. */ public int dir = 1; }
    public static final class Loot { public boolean main, heavy, metal; public int node, thing = -1, id; public String name = ""; public int look; }
    public static final class Key { public int shape, guard = -1, node = -1; public boolean belly; }
    /** Somebody who works here: where they go, how long they stay and which way they look there. */
    public static final class Guard { public int kind, key = -1, home; public boolean hip, deaf, timid, sleeper; public int[] node, wait, dir, node2, wait2, dir2; public int look; }
    public static final class Camera { public int node, dir, range, group, period; }
    public static final class Duct { public int node; public boolean grille; }

    public String name = ""; public int w, f, cells, nodes;
    /** Whether there is a floor to stand on. */ public boolean[] floor;
    /** What is to the right of each cell. */ public int[] edge;
    /** What goes up from each cell. */ public int[] up;
    public int[] thing; /** Ways out, and those of them that are in the van, where nobody looks. */ public boolean[] exit, safe, duct, grille, ductUp, ductRight, dark;
    public final List<Thing> things = new ArrayList<Thing>(); public final List<Loot> loots = new ArrayList<Loot>(); public final List<Key> keys = new ArrayList<Key>(); public final List<Guard> guards = new ArrayList<Guard>(); public final List<Camera> cameras = new ArrayList<Camera>();
    /** The gang: who, and where they start. */ public int[] crew = new int[0], start = new int[0];
    public int liftX = -1, liftLow, liftHigh, liftAt; public boolean lights = true;
    /** Seconds a good plan needs, worked out by the solver. */ public int par; public String[] source;
    private byte[][] hop;

    public int node(int fl, int x) { return fl * w + x; }
    public int x(int n) { return n % cells % w; }
    public int fl(int n) { return n % cells / w; }
    public boolean inDuct(int n) { return n >= cells; }
    public int right(int n) { return edge[n]; }
    /** What is between a cell and its neighbour on the side dir. */
    public int side(int n, int dir) { int x = n % w; if (dir > 0) return x == w - 1 ? WALL : edge[n]; return x == 0 ? WALL : edge[n - 1]; }
    public int sideAt(int n, int dir) { return dir > 0 ? n : n - 1; }

    /** Reads a building. Top floor first; each room is two letters: what is in it and what is to the right of it. Lines after the rooms add the rest. */
    public static Job read(String... l) {
        Job j = new Job(); j.source = l; int n = 0; while (n < l.length && l[n].startsWith("|")) n++; j.f = n; j.w = (l[0].length() - 1) / 2; j.cells = j.f * j.w; j.nodes = j.cells * 2; int c = j.cells;
        j.floor = new boolean[c]; j.edge = new int[c]; j.up = new int[c]; j.thing = new int[c]; Arrays.fill(j.thing, -1); j.exit = new boolean[c]; j.safe = new boolean[c]; j.duct = new boolean[c]; j.grille = new boolean[c]; j.ductUp = new boolean[c]; j.ductRight = new boolean[c]; j.dark = new boolean[c];
        int phone = -1;
        for (int r = 0; r < n; r++) for (int x = 0; x < j.w; x++) {
            int k = j.node(n - 1 - r, x); char a = l[r].charAt(1 + x * 2), b = l[r].charAt(2 + x * 2); j.floor[k] = a != '#';
            j.edge[k] = b == '|' ? WALL : b == '+' ? DOOR : b >= '1' && b <= '3' ? LOCK + b - '1' : b == '=' ? SHUTTER : b == '-' ? SHUTTER + 1 : b == 'm' ? DETECTOR : b == '!' ? LASER : b == '?' ? LASER + 1 : OPEN;
            switch (a) {
                case 'V': j.exit[k] = j.safe[k] = true; break;
                case '1': case '2': case '3': case '4': j.crew(a - '1', k); break;
                case 's': j.up[k] = STAIRS; break; case 'l': j.up[k] = LADDER; break; case 'p': j.up[k] = PIPE; break;
                case 'e': j.up[k] = LIFT; j.liftX = x; j.liftLow = n - 1 - r; j.liftHigh = Math.max(j.liftHigh, n - 1 - r); break;
                case 'w': j.put(WARDROBE, k, 0); break; case 'u': j.put(VASE, k, 0); break; case 'k': j.put(KETTLE, k, 0); break; case 'o': j.put(LOO, k, 0); break; case 'c': j.put(CLOCK, k, 0); break; case 'i': j.put(LIGHT, k, 0); break;
                case 't': j.put(SWITCH, k, 0); break; case 'T': j.put(SWITCH, k, 1); break; case 'x': j.put(PLATE, k, 0); break; case 'X': j.put(PLATE, k, 1); break; case 'a': j.put(FRIDGE, k, 0); break;
                case 'f': { Thing t = j.put(PHONE, k, 0); if (phone < 0) phone = t.id; else { t.pair = phone; j.things.get(phone).pair = t.id; phone = -1; } break; }
                case 'S': j.loot(j.put(SAFE, k, 0), k, true, false, true); break; case 'P': j.loot(j.put(STAND, k, 0), k, true, false, false); break; case 'H': j.loot(j.put(STAND, k, 0), k, true, true, false); break;
                case 'g': j.loot(j.put(STAND, k, 0), k, false, false, true); break; case 'G': j.loot(j.put(STAND, k, 0), k, false, true, true); break; case 'Z': j.loot(j.put(SAFE, k, 0), k, false, false, true); break;
                default:
            }
        }
        if (j.liftX >= 0) { j.liftAt = j.liftLow; }
        for (int i = n; i < l.length; i++) {
            String[] t = l[i].trim().split("\\s+"); char k = t[0].charAt(0);
            if (t[0].equals("name")) j.name = l[i].substring(5);
            else if (k == 'd' && t[0].length() == 1) { int fl = num(t[1]), a = num(t[2]), b = num(t[3]); for (int x = a; x <= b; x++) { j.duct[j.node(fl, x)] = true; if (x < b) j.ductRight[j.node(fl, x)] = true; } for (int q = 4; q < t.length; q++) j.grille[j.node(fl, num(t[q]))] = true; }
            else if (k == '^') j.ductUp[j.node(num(t[1]), num(t[2]))] = true;
            else if (t[0].equals("crew")) j.crew(num(t[1]) - 1, j.node(num(t[2]), num(t[3])));
            else if (t[0].equals("par")) j.par = num(t[1]);
            else if (t[0].equals("exit")) j.exit[j.node(num(t[1]), num(t[2]))] = true;
            else if (t[0].equals("lift")) j.liftAt = num(t[1]);
            else if (t[0].equals("dark")) for (int x = num(t[2]); x <= num(t[3]); x++) j.dark[j.node(num(t[1]), x)] = true;
            else if (t[0].equals("night")) j.lights = false;
            else if (t[0].equals("cam")) { Camera c1 = new Camera(); c1.node = j.node(num(t[1]), num(t[2])); c1.dir = num(t[3]); c1.range = num(t[4]); c1.group = num(t[5]); c1.period = num(t[6]); j.cameras.add(c1); }
            else if (t[0].equals("metal")) j.loots.get(num(t[1])).metal = num(t[2]) == 1;
            else if (t[0].equals("look")) { Loot o = j.loots.get(num(t[1])); o.look = num(t[2]); }
            else if (t[0].equals("key")) { Key y = new Key(); y.shape = num(t[1]) - 1; y.node = j.node(num(t[2]), num(t[3])); j.keys.add(y); }
            else if (t[0].equals("then")) { Guard g = j.guards.get(j.guards.size() - 1); int[][] q = j.route(t, 1); g.node2 = q[0]; g.dir2 = q[1]; g.wait2 = q[2]; }
            else if (t[0].equals("guard") || t[0].equals("dog") || t[0].equals("porter")) {
                Guard g = new Guard(); g.kind = t[0].equals("guard") ? GUARD : t[0].equals("dog") ? DOG : PORTER; int from = 1; j.guards.add(g);
                if (t[1].indexOf(',') < 0) { from = 2; String s = t[1]; g.hip = s.indexOf('h') >= 0; g.deaf = s.indexOf('d') >= 0; g.timid = s.indexOf('t') >= 0; g.sleeper = s.indexOf('z') >= 0; int p = s.indexOf('k'), q = s.indexOf('b'); if (p >= 0 || q >= 0) { Key y = new Key(); y.belly = q >= 0; y.shape = s.charAt(Math.max(p, q) + 1) - '1'; y.guard = j.guards.size() - 1; g.key = j.keys.size(); j.keys.add(y); } }
                int[][] q = j.route(t, from); g.node = q[0]; g.dir = q[1]; g.wait = q[2]; g.home = g.node[0]; g.look = j.guards.size() - 1;
            }
        }
        return j;
    }
    private static int num(String s) { return Integer.parseInt(s); }
    /** floor,x,way,ticks for every stop */
    private int[][] route(String[] t, int from) { int n = t.length - from; int[][] o = new int[3][n]; for (int i = 0; i < n; i++) { String[] q = t[from + i].split(","); o[0][i] = node(num(q[0]), num(q[1])); o[1][i] = num(q[2]); o[2][i] = num(q[3]); } return o; }
    private void crew(int who, int k) { crew = Arrays.copyOf(crew, crew.length + 1); start = Arrays.copyOf(start, start.length + 1); int i = crew.length - 1; while (i > 0 && crew[i - 1] > who) { crew[i] = crew[i - 1]; start[i] = start[i - 1]; i--; } crew[i] = who; start[i] = k; }
    public Thing put(int kind, int k, int group) { Thing t = new Thing(); t.kind = kind; t.node = k; t.group = group; t.id = things.size(); things.add(t); thing[k] = t.id; t.dir = side(k, 1) == WALL ? 1 : side(k, -1) == WALL ? -1 : 1; return t; }
    private void loot(Thing t, int k, boolean main, boolean heavy, boolean metal) { Loot o = new Loot(); o.main = main; o.heavy = heavy; o.metal = metal; o.node = k; o.thing = t.id; o.look = main ? heavy ? 20 : 0 : 30; o.id = loots.size(); t.loot = o.id; loots.add(o); }

    /** Walks by a guard: the next cell on the shortest way, by floors and stairs; doors open for them. */
    public int hop(int from, int to) {
        if (hop == null) hop = new byte[cells][]; byte[] h = hop[to];
        if (h == null) {
            h = new byte[cells]; int[] d = new int[cells]; Arrays.fill(d, 9999); d[to] = 0; boolean more = true;
            while (more) { more = false; for (int n = 0; n < cells; n++) { if (!floor[n]) continue; int x = n % w, best = d[n]; byte go = h[n];
                if (x < w - 1 && floor[n + 1] && edge[n] != WALL && edge[n] < LASER && d[n + 1] + 1 < best) { best = d[n + 1] + 1; go = 1; } if (x > 0 && floor[n - 1] && edge[n - 1] != WALL && edge[n - 1] < LASER && d[n - 1] + 1 < best) { best = d[n - 1] + 1; go = 2; }
                if (n + w < cells && up[n] == STAIRS && d[n + w] + 2 < best) { best = d[n + w] + 2; go = 3; } if (n >= w && up[n - w] == STAIRS && d[n - w] + 2 < best) { best = d[n - w] + 2; go = 4; }
                if (best < d[n]) { d[n] = best; h[n] = go; more = true; } } }
            hop[to] = h;
        }
        switch (h[from]) { case 1: return from + 1; case 2: return from - 1; case 3: return from + w; case 4: return from - w; default: return from; }
    }
    public boolean canReach(int from, int to) { return from == to || hop(from, to) != from; }
}
