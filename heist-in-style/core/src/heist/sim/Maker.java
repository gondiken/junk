package heist.sim;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** Makes up buildings. Every one is robbed by the solver first; what no plan needs is mostly taken out again, and one that is too easy or impossible is thrown away. The same number always gives the same job. */
public final class Maker {
    /** What a building may have in it. */
    public static final int DOORS = 1, LOCKS = 2, BELLY = 4, HIDE = 8, DETECT = 16, HIP = 32, NANA = 64, DUCT = 128, DOGS = 256, CAMS = 512, SWITCH = 1024, PLATE = 2048, LASER = 4096, LIFT = 8192, TROLLEY = 16384, PHONE = 32768, TEA = 65536, CLOCK = 131072, DARK = 262144, TIMID = 524288, DEAF = 1048576, HEAVY = 2097152, PIPE = 4194304, SLEEP = 8388608;
    /** Everything, for endless jobs. */ public static final int ALL = 16777215;

    private final Random r; private int w, f, has, must; private double hard; private char[][] room, edge; private int[][] up; private final List<String> more = new ArrayList<String>();
    /** How the best try went: share of random plans that worked. */ public double rate; public int size;

    public Maker(long seed) { r = new Random(seed * 7919 + 17); }
    private boolean may(int k) { return (has & k) != 0; }
    private boolean flip(double p) { return r.nextDouble() < p; }
    private int pick(int... a) { return a[r.nextInt(a.length)]; }

    /** One building drawn up at random. crew: which of the four come along, a bit each. */
    public String[] draw(int w, int f, int has, int must, int crew, double hard) {
        this.w = w; this.f = f; this.has = has | must; this.must = must; this.hard = hard; more.clear(); room = new char[f][w]; edge = new char[f][w]; for (int y = 0; y < f; y++) for (int x = 0; x < w; x++) { room[y][x] = '.'; edge[y][x] = x == w - 1 ? '|' : ' '; }
        boolean left = flip(.6); int door = left ? 0 : w - 1; room[0][door] = 'V'; if (f > 2 && flip(.18)) { int q = r.nextInt(w); more.add("exit " + (f - 1) + " " + q); roof = q; } else roof = -1;
        for (int k = 0; k < 4; k++) if ((crew >> k & 1) == 1) more.add("crew " + (k + 1) + " 0 " + door);
        // ways up
        int lx = -1; if (may(LIFT) && f > 2 && ((must & LIFT) != 0 || flip(.35))) { lx = left ? w - 1 - r.nextInt(2) : r.nextInt(2); int lo = r.nextInt(2), hi = Math.min(f - 1, lo + 1 + r.nextInt(f - 1)); if (hi - lo < 1) lo = 0; for (int y = lo; y <= hi; y++) if (room[y][lx] == '.') room[y][lx] = 'e'; more.add("lift " + (lo + r.nextInt(hi - lo + 1))); liftLo = lo; liftHi = hi; }
        for (int y = 0; y < f - 1; y++) { boolean lifted = lx >= 0 && room[y][lx] == 'e' && room[y + 1][lx] == 'e'; int n = lifted ? flip(.6) ? 1 : 0 : flip(.45) ? 2 : 1; if (lifted && (crew & 4) == 0 && n == 0 && flip(.5)) n = 1; for (int i = 0; i < n; i++) { int x = free(y); if (x < 0 || room[y + 1][x] == 'e' && lx == x) continue; boolean stairs = i == 0 && !lifted && ((crew & 12) != 0 || flip(.5)) || flip(.2); for (int q = 0; q < 6 && y > 0 && room[y - 1][x] != '.' && "slp".indexOf(room[y - 1][x]) >= 0; q++) { int z = free(y); if (z >= 0) x = z; } room[y][x] = stairs ? 's' : may(PIPE) && (crew & 3) != 0 && flip(.5) ? 'p' : 'l'; } }
        // what is between the rooms
        for (int y = 0; y < f; y++) { int cuts = r.nextInt(3) + (hard > .5 && flip(.5) ? 1 : 0); for (int i = 0; i < cuts; i++) { int x = r.nextInt(w - 1); if (edge[y][x] != ' ' || room[y][x] == 'V' && flip(.5)) continue; edge[y][x] = between(); } }
        boolean want = (must & (LOCKS | DETECT | LASER | SWITCH | PLATE | DOORS)) != 0; if (want) for (int i = 0; i < 2; i++) edge[r.nextInt(f)][1 + r.nextInt(w - 3)] = mustEdge();
        // what we came for
        int mains = hard > .35 && flip(.4) ? 2 : 1; boolean leo = (crew & 4) != 0, me = (crew & 1) != 0; for (int i = 0; i < mains; i++) { int y = f - 1 - (flip(.65) ? 0 : r.nextInt(Math.min(f, 2))), x = free(y); if (x < 0) x = free(y = r.nextInt(f)); if (x < 0) return null; room[y][x] = leo && may(HEAVY) && (i == 0 && (must & HEAVY) != 0 || flip(.35)) ? 'H' : me && flip(.45) ? 'S' : 'P'; }
        int gold = 1 + r.nextInt(2); for (int i = 0; i < gold; i++) { int y = r.nextInt(f), x = free(y); if (x >= 0) room[y][x] = me && flip(.25) ? 'Z' : 'g'; }
        people(crew); things(crew); int lo = 0; boolean[] had = new boolean[40]; for (int y = f - 1; y >= 0; y--) for (int x = 0; x < w; x++) { char c = room[y][x]; if (c == 'H' || c == 'S' || c == 'P') { int k; do k = c == 'H' ? 20 + r.nextInt(5) : r.nextInt(10); while (had[k]); had[k] = true; more.add("look " + lo + " " + k); } if (c == 'H' || c == 'S' || c == 'P' || c == 'g' || c == 'Z') lo++; }
        List<String> o = new ArrayList<String>(); for (int y = f - 1; y >= 0; y--) { StringBuilder b = new StringBuilder("|"); for (int x = 0; x < w; x++) b.append(room[y][x]).append(edge[y][x]); o.add(b.toString()); } o.addAll(more); return o.toArray(new String[0]);
    }
    private int roof, liftLo, liftHi;
    private char mustEdge() { int[] k = {LOCKS, DETECT, LASER, SWITCH, PLATE, DOORS}; while (true) { int q = k[r.nextInt(6)]; if ((must & q) != 0) return sign(q); } }
    private char sign(int q) { switch (q) { case LOCKS: return (char) ('1' + r.nextInt(3)); case DETECT: return 'm'; case LASER: return flip(.5) ? '!' : '?'; case SWITCH: return '='; case PLATE: return '-'; default: return '+'; } }
    private char between() { int[] k = {DOORS, DOORS, LOCKS, DETECT, LASER, SWITCH, PLATE, 0}; for (int i = 0; i < 9; i++) { int q = k[r.nextInt(8)]; if (q == 0) return '|'; if (may(q)) return sign(q); } return '|'; }
    private int free(int y) { for (int i = 0; i < 30; i++) { int x = r.nextInt(w); if (room[y][x] == '.' && !(y == f - 1 && x == roof)) return x; } return -1; }
    private boolean put(char c) { for (int i = 0; i < 8; i++) { int y = r.nextInt(f), x = free(y); if (x >= 0) { room[y][x] = c; return true; } } return false; }
    private boolean near(char c, int y) { int x = free(y); if (x < 0) return put(c); room[y][x] = c; return true; }

    private void people(int crew) {
        int n = 1 + (int) Math.round(hard * (f - .3) * .72 + r.nextDouble() * 1.2), keys = 0; boolean dog = false; int[] on = new int[f]; int start = guards = 0;
        for (int i = 0; i < n + 1 && guards < 5; i++) {
            int y = i < f ? f - 1 - i : r.nextInt(f); if (on[y] > 1) continue; int a = 1 + r.nextInt(w - 2), b = 1 + r.nextInt(w - 2); if (y == 0) { a = Math.max(a, 2); b = Math.max(b, 2); if (room[0][w - 1] == 'V') { a = w - 1 - a; b = w - 1 - b; } } on[y]++;
            String t; if (may(DOGS) && !dog && ((must & DOGS) != 0 || flip(.25))) { dog = true; t = "dog " + (flip(.5) ? y + "," + a + ",1,0" : y + "," + a + ",1," + (4 + r.nextInt(8)) + " " + y + "," + b + ",-1," + (4 + r.nextInt(8))); more.add(t); guards++; continue; }
            if (may(TROLLEY) && (crew & 3) != 0 && ((must & TROLLEY) != 0 && !porter || flip(.12)) && Math.abs(a - b) > 1) { porter = true; more.add("porter " + y + "," + a + "," + (b > a ? 1 : -1) + "," + (7 + r.nextInt(6)) + " " + y + "," + b + "," + (a > b ? 1 : -1) + "," + (7 + r.nextInt(6))); guards++; continue; }
            StringBuilder q = new StringBuilder(); boolean locks = locked(), sleeper = may(SLEEP) && flip(.18); if (locks && keys < 2 && flip(.75)) { boolean belly = may(BELLY) && (crew & 2) != 0 && flip(.45); q.append(belly ? 'b' : 'k').append(shape()); keys++; if (belly && flip(.6)) sleeper |= may(SLEEP); } if (sleeper) q.append('z'); else { if (may(HIP) && flip((must & HIP) != 0 ? .6 : .2)) q.append('h'); if (may(TIMID) && flip((must & TIMID) != 0 ? .6 : .14)) q.append('t'); else if (may(DEAF) && flip((must & DEAF) != 0 ? .6 : .12)) q.append('d'); }
            StringBuilder s = new StringBuilder("guard "); if (q.length() > 0) s.append(q).append(' '); if (sleeper || a == b || flip(.25)) s.append(y).append(',').append(a).append(',').append(pick(-1, 1)).append(",0"); else { int d = b > a ? 1 : -1; s.append(y).append(',').append(a).append(',').append(flip(.7) ? -d : d).append(',').append(5 + r.nextInt(9)).append(' ').append(y).append(',').append(b).append(',').append(flip(.8) ? d : -d).append(',').append(5 + r.nextInt(9)); if (y + 1 < f && flip(.12) && stairs(y)) { int c = 1 + r.nextInt(w - 2); s.append(' ').append(y + 1).append(',').append(c).append(',').append(pick(-1, 1)).append(',').append(6 + r.nextInt(8)); } }
            more.add(s.toString()); guards++; if (may(CLOCK) && !sleeper && flip((must & CLOCK) != 0 ? .8 : .25)) { int c = 1 + r.nextInt(w - 2), e = 1 + r.nextInt(w - 2); more.add("then " + y + "," + c + "," + pick(-1, 1) + "," + (c == e ? "0" : 6 + " " + y + "," + e + "," + pick(-1, 1) + ",8")); shift = true; }
        }
        if (locked() && keys == 0) { int y = r.nextInt(f), x = free(y); if (x >= 0) more.add("key " + shape() + " " + y + " " + x); }
        if (may(CAMS) && ((must & CAMS) != 0 || flip(.3))) { int y = r.nextInt(f), d = pick(-1, 1), x = d > 0 ? r.nextInt(2) : w - 1 - r.nextInt(2); boolean sw = may(SWITCH) && flip(.55); if (sw) wired = true; if (room[y][x] != 'V') more.add("cam " + y + " " + x + " " + d + " " + (3 + r.nextInt(3)) + " " + (sw ? 0 : -1) + " " + (sw && flip(.5) || flip(.4) ? 0 : pick(12, 16, 20))); }
    }
    private int guards; private boolean porter, shift, wired;
    private boolean stairs(int y) { for (int x = 0; x < w; x++) if (room[y][x] == 's') return true; return false; }
    private boolean locked() { return shape() > 0; }
    private int shape() { for (int y = f - 1; y >= 0; y--) for (int x = 0; x < w; x++) if (edge[y][x] >= '1' && edge[y][x] <= '3') return edge[y][x] - '0'; return 0; }
    private boolean any(char c) { for (char[] e : edge) for (char q : e) if (q == c) return true; return false; }

    private void things(int crew) {
        if (any('=') || wired) put('t'); if (any('-')) { put('x'); if (flip(.35)) put('x'); for (int y = 0; y < f; y++) for (int x = 0; x < w; x++) if (edge[y][x] == '-' && false) edge[y][x] = '-'; }
        // plates and switches of the second group open the second kind of shutter
        for (int y = 0; y < f; y++) for (int x = 0; x < w; x++) if (room[y][x] == 'x') room[y][x] = 'X';
        if (may(HIDE)) { int n = 1 + r.nextInt(2) + (hard > .5 ? 1 : 0); for (int i = 0; i < n; i++) put(flip(.55) || (crew & 3) == 0 ? 'w' : 'u'); }
        if (may(TEA) && ((must & TEA) != 0 || flip(.25))) { int y = r.nextInt(f); near('k', y); near('o', y); }
        if (may(PHONE) && ((must & PHONE) != 0 || flip(.25))) { put('f'); put('f'); }
        if (shift) put('c'); if (dogs()) put('a');
        if (may(DARK) && ((must & DARK) != 0 || flip(.2))) { int y = 1 + r.nextInt(Math.max(1, f - 1)); if (y < f) { more.add("dark " + y + " 0 " + (w - 1)); if (f > 1 && flip(.5)) near('i', y); else put('i'); } }
        if (may(DUCT) && (crew & 2) != 0 && ((must & DUCT) != 0 || flip(.4))) { int y = r.nextInt(f), a = r.nextInt(w - 2), b = Math.min(w - 1, a + 2 + r.nextInt(3)); StringBuilder s = new StringBuilder("d " + y + " " + a + " " + b + " " + a + " " + b); if (b - a > 2 && flip(.6)) s.append(' ').append(a + 1 + r.nextInt(b - a - 1)); more.add(s.toString()); if (y + 1 < f && flip(.35)) { more.add("d " + (y + 1) + " " + a + " " + a + " " + a); more.add("^ " + y + " " + a); } }
    }
    private boolean dogs() { for (String s : more) if (s.startsWith("dog")) return true; return false; }

    // ---- trying it out --------------------------------------------------------------------------------------------------------
    /** Whether the building makes sense at all. */
    /** Somebody who stands for long before a thing hides it, and somebody asleep in front of a hiding place looks hidden. */
    public static boolean hides(Job j) { for (Job.Guard g : j.guards) for (int i = 0; i < g.node.length; i++) if (g.kind != Job.PORTER && j.thing[g.node[i]] >= 0 && (g.node.length == 1 || g.wait[i] >= 7)) { int k = j.things.get(j.thing[g.node[i]]).kind; if (k == Job.STAND || k == Job.SAFE || g.sleeper && (k == Job.WARDROBE || k == Job.VASE)) return true; } return false; }
    private static boolean sane(Job j) {
        if (hides(j)) return false;
        for (Job.Guard g : j.guards) { for (int n : g.node) if (j.exit[n] || !j.canReach(g.home, n)) return false; if (g.node2 != null) for (int n : g.node2) if (j.exit[n] || !j.canReach(g.home, n)) return false; if (g.kind == Job.PORTER) for (int x = Math.min(g.node[0], g.node[1]); x < Math.max(g.node[0], g.node[1]); x++) if (j.edge[x] == Job.DETECTOR && false) return false; }
        int[] at = new int[j.cells]; for (Job.Guard g : j.guards) { if (at[g.home]++ > 0) return false; for (int n : g.node) if (j.up[n] != 0 || n >= j.w && (j.up[n - j.w] == Job.STAIRS)) return false; } if (j.loots.isEmpty()) return false; boolean main = false; for (Job.Loot l : j.loots) { main |= l.main; if (!reach(j, l)) return false; } return main;
    }
    /** Whether somebody of the gang who can take a thing could ever walk to it. */
    private static boolean reach(Job j, Job.Loot l) {
        for (int k = 0; k < j.crew.length; k++) { int c = j.crew[k]; if (State.task(j, c, l.thing) < 0) continue; boolean[] on = new boolean[j.nodes]; int[] q = new int[j.nodes]; int a = 0, b = 0; q[b++] = j.start[k]; on[j.start[k]] = true;
            while (a < b) { int n = q[a++], o = n < j.cells ? 0 : j.cells, x = (n - o) % j.w; int[] near = {x > 0 ? n - 1 : -1, x < j.w - 1 ? n + 1 : -1, n - o >= j.w ? n - j.w : -1, n - o + j.w < j.cells ? n + j.w : -1, o == 0 ? n + j.cells : n - j.cells}; for (int m : near) if (m >= 0 && !on[m] && State.way(j, c, false, n, m) >= 0) { on[m] = true; q[b++] = m; } }
            if (on[l.node]) return true; } return false;
    }
    static boolean uses(Plan[] p, int what) { for (Plan q : p) for (int i = 0; i < q.n; i++) if (q.op[i] == Plan.USE && q.arg[i] == what) return true; return false; }
    static boolean visits(Plan[] p, Job j, int n) { for (int k = 0; k < p.length; k++) { for (int i = 0; i < p[k].n; i++) if (p[k].op[i] == Plan.GO && p[k].arg[i] == n) return true; } return false; }

    /** Takes out what the best plan does not touch, mostly, as long as the job stays possible. */
    private String[] tidy(Job j, Solver s) {
        String[] l = j.source.clone(); for (Job.Thing t : j.things) { boolean used = uses(s.best, t.id) || t.kind == Job.PLATE && visits(s.best, j, t.node); if (used || t.kind == Job.STAND || t.kind == Job.SAFE || flip(.3)) continue; if (t.kind == Job.PHONE && t.pair >= 0 && uses(s.best, t.pair)) continue; if (t.kind == Job.LOO || t.kind == Job.PLATE || t.kind == Job.SWITCH) continue; int y = j.f - 1 - j.fl(t.node), x = 1 + 2 * j.x(t.node); if (t.kind == Job.PHONE && t.pair >= 0) { Job.Thing o = j.things.get(t.pair); int y2 = j.f - 1 - j.fl(o.node), x2 = 1 + 2 * j.x(o.node); l[y2] = l[y2].substring(0, x2) + '.' + l[y2].substring(x2 + 1); } l[y] = l[y].substring(0, x) + '.' + l[y].substring(x + 1); } return l;
    }
    /** Two of a kind next to each other or a lone loo look silly. */

    public static final class Made { public Job job; public double rate; public int time, all, tried; public long seed; public int needs; }
    /** Which tricks cannot be left out of a job: a bit each as above. */
    public static int needs(Job j, long seed, int tries) {
        int n = 0; int[] k = {NANA, TROLLEY, HIDE, DUCT, TEA, PHONE, CLOCK, DARK, DOGS, SWITCH, PLATE}; for (int q : k) if (!without(j, q, seed, tries)) n |= q; return n;
    }
    /** Whether a job can be done leaving one trick out. */
    private static boolean without(Job j, int q, long seed, int tries) {
        if (q == PLATE ? !plates(j) : !relevant(j, q)) return true; Solver s = new Solver(j, seed); s.noNana = q == NANA; s.noTrolley = q == TROLLEY; s.noHide = q == HIDE; s.noDuct = q == DUCT; s.noTea = q == TEA; s.noPhone = q == PHONE; s.noClock = q == CLOCK; s.noLights = q == DARK; s.noBait = q == DOGS; s.noSwitch = q == SWITCH; if (q == PLATE) for (Job.Thing t : j.things) if (t.kind == Job.PLATE) s.without[t.id] = true; return s.solve(tries, false);
    }
    private static boolean plates(Job j) { for (Job.Thing t : j.things) if (t.kind == Job.PLATE) return true; return false; }
    private static boolean relevant(Job j, int q) { if (q == NANA) { for (int c : j.crew) if (c == Job.NANA) return true; return false; } if (q == TROLLEY) { for (Job.Guard g : j.guards) if (g.kind == Job.PORTER) return true; return false; } if (q == DUCT) { for (boolean d : j.duct) if (d) return true; return false; } int a = q == HIDE ? Job.WARDROBE : q == TEA ? Job.KETTLE : q == PHONE ? Job.PHONE : q == CLOCK ? Job.CLOCK : q == DARK ? Job.LIGHT : q == DOGS ? Job.FRIDGE : Job.SWITCH; for (Job.Thing t : j.things) if (t.kind == a || q == HIDE && t.kind == Job.VASE) return true; return false; }

    /** Looks for a good job: between easy and hard (shares of random plans that work), needing at least one of the tricks in must when there are any. */
    public static Made make(long seed, int w, int f, int has, int must, int crew, double hard, double low, double high, int most) { return make(seed, w, f, has, must, crew, hard, low, high, most, Long.MAX_VALUE); }
    /** patience: thousandths of a second, after which anything will do that can be done and is not too easy. */
    public static Made make(long seed, int w, int f, int has, int must, int crew, double hard, double low, double high, int most, long patience) {
        long began = System.nanoTime();
        int strict = must & ~(HEAVY | LOCKS | DOORS | DETECT | LASER | LIFT | HIP | CAMS | TIMID | DEAF | BELLY);
        for (int i = 0; i < most; i++) {
            if ((System.nanoTime() - began) / 1000000 > patience) { strict = 0; low = 0; high = .85; }
            Maker m = new Maker(seed * 1000000 + i); String[] l = m.draw(w, f, has, must, crew, hard); if (l == null) { T[0]++; continue; } Job j = Job.read(l); if (!sane(j)) { T[1]++; continue; } long t0 = System.nanoTime(); Solver s = new Solver(j, 1); s.far = 140; boolean ok = s.solve(7, false); N[0] += System.nanoTime() - t0; if (!ok) { T[2]++; continue; } t0 = System.nanoTime();
            // a trick that has to be there has to be needed, which is quick to rule out
            if (strict != 0) { boolean used = false; for (int q = 1; q <= SLEEP; q <<= 1) if ((strict & q) != 0) used |= !without(j, q, 1, 8); if (!used) { T[3]++; N[1] += System.nanoTime() - t0; continue; } }
            j = Job.read(m.tidy(j, s)); int tries = 60, won = 0; Solver q = new Solver(j, 2); for (int t = 0; t < tries && won <= high * tries; t++) if (q.solve(1, false)) won++; double rate = won / (double) tries; N[2] += System.nanoTime() - t0; if (won == 0 || rate < low || rate > high) { T[4]++; continue; } if (busy(q, j) < (hard > .3 && Integer.bitCount(crew) > 2 ? 2 : 1)) { T[5]++; continue; }
            int need = needs(j, 3, 30); if (strict != 0 && (need & strict) == 0) { T[6]++; continue; } Solver g = new Solver(j, 4); if (!g.solve(120, true)) { T[7]++; continue; }
            Made o = new Made(); o.job = j; o.rate = rate; o.time = Math.min(q.bestTime, g.bestTime); o.all = g.bestTime; o.tried = i + 1; o.seed = seed * 1000000 + i; o.needs = need; j.par = (int) (g.bestTime * 1.18) + 4; return o;
        }
        return null;
    }
    public static final long[] T = new long[8], N = new long[4];
    /** How many of the gang the best plan sends somewhere. */
    private static int busy(Solver s, Job j) { int n = 0; for (Plan p : s.best) for (int i = 0; i < p.n; i++) if (p.op[i] == Plan.USE) { n++; break; } return n; }

    /** The endless job of a number: what may be in it grows, and good plans get rarer. */
    public static Made endless(int n) { return endless(n, Long.MAX_VALUE); }
    public static Made endless(int n, long patience) {
        // the same order in which the story brings them in
        int[] has = {DOORS | HIDE | DUCT | PIPE, LOCKS | BELLY | SLEEP, DETECT | HIP | NANA, HEAVY | TEA | TIMID | DEAF, TROLLEY | PHONE | LIFT, DOGS | DARK | CLOCK, CAMS | SWITCH | PLATE | LASER}, key = {128, 0, 64, 65536, 16384, 32768, 256, 131072, 262144, 1024, 2048, 8}, from = {0, 1, 2, 3, 4, 4, 5, 5, 5, 6, 6, 0};
        Random r = new Random(n * 31L + 5); int stage = Math.min(6, n / 6), all = 0; for (int i = 0; i <= stage; i++) all |= has[i]; double d = 1 - Math.exp(-n / 60.0); int must = 0; if (n < 42) { for (int i = 0, q = n % 3; i < key.length; i++) if (from[i] == stage && q-- == 0) must = key[i]; } else must = key[(n * 7 + n / 12) % 12];
        int[] crews = {15, 15, 11, 7, 13}; int crew = stage < 2 ? 3 : stage == 2 ? 11 : crews[r.nextInt(crews.length)]; if ((must & 64) != 0) crew |= 8; if ((must & 128) != 0) crew |= 2; if ((must & 16384) != 0) crew |= 3; int w = 6 + (r.nextDouble() < d ? 1 : 0) + (r.nextDouble() < d * .3 ? 1 : 0), f = 3 + (r.nextDouble() < .3 + d * 3 ? 1 : 0) + (r.nextDouble() < d ? 1 : 0) + (r.nextDouble() < d * .25 ? 1 : 0);
        if (n < 6) { w = 6; f = 3; } return make(100000 + n, w, f, all, must, crew, n < 6 ? .08 + .04 * n : .3 + .45 * d, n < 6 ? .3 - .04 * n : .04 - .03 * d, n < 6 ? .97 : .75 - .5 * d, 1000000, patience);
    }
}
