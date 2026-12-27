package heist.sim;

/** Everything that can change, a quarter of a second at a time. The same plans always give the same night: there is no chance in here. */
public final class State {
    public static final int SECOND = 4, SIGHT = 4, SMELL = 2;
    // a thief
    public static final int AT = 0, TO = 1, PROG = 2, DUR = 3, PC = 4, USED = 5, HIDE = 6, RIDE = 7, LOOT = 8, KEYS = 9, BAIT = 10, MODE = 11, PHONE = 12, LOOK = 13, TF = 14;
    public static final int IDLE = 0, MOVE = 1, USING = 2, STUCK = 3;
    // a guard; AT TO PROG DUR as above
    public static final int DIR = 4, WHAT = 5, LEFT = 6, GOAL = 7, STOP = 8, SHIFT = 9, FULL = 10, GF = 11;
    public static final int PATROL = 0, ALERT = 1, SEARCH = 2, CHAT = 3, CALLED = 4, CALL = 5, TEA = 6, LOO_GO = 7, LOO = 8, FLEE = 9, SCARED = 10, SLEEP = 11, EAT_GO = 12, EAT = 13, FED = 14, LIGHT_GO = 15;
    // the building
    static final int T = 0, OPENED = 1, OPENED2 = 2, FLIP = 3, LIGHTS = 5, CLOCK = 6, RING = 7, RINGER = 8, HIP_EDGE = 9, HIP_T = 10, TEAPOT = 11, LURE = 12, CAR = 13, CAR_TO = 14, CAR_PROG = 15, CAUGHT = 16, WHY = 17, BY = 18, NOISE = 19, NOISE_T = 20, HEAD = 21;
    /** Why somebody was caught. */ public static final int SEEN = 1, BUMPED = 2, SMELLED = 3, FILMED = 4;
    /** What is heard. */ public static final int E_BEEP = 1, E_PICK = 2, E_DOOR = 3, E_TAKE = 4, E_SWITCH = 5, E_RING = 6, E_CLOCK = 7, E_TEA = 8, E_HIDE = 9, E_KEY = 10, E_BAIT = 11, E_SAFE = 12, E_CAUGHT = 13, E_ALERT = 14, E_FLUSH = 15, E_OUT = 16, E_BARK = 17, E_LIFT = 18, E_HIP = 19, E_CHAT = 20, E_SCARED = 21, E_SNORE = 22;

    public final Job j; public final int[] a; final int nt, ng, nl, nk, g0, l0, k0, size;
    public final int[] ev = new int[24]; public int evs;
    /** For planning: this thief is nowhere once their plan has ended. */ int ghost = -1; private boolean away;

    public State(Job j) {
        this.j = j; nt = j.crew.length; ng = j.guards.size(); nl = j.loots.size(); nk = j.keys.size(); g0 = HEAD + nt * TF; l0 = g0 + ng * GF; k0 = l0 + nl; size = k0 + nk; a = new int[size];
        a[CAUGHT] = -1; a[RING] = -1; a[RINGER] = -1; a[HIP_EDGE] = -1; a[HIP_T] = -99; a[LURE] = -1; a[NOISE] = -1; a[NOISE_T] = -99; a[LIGHTS] = j.lights ? 1 : 0; a[CAR] = a[CAR_TO] = j.liftAt;
        for (int k = 0; k < nt; k++) { int o = HEAD + k * TF; a[o] = a[o + TO] = j.start[k]; a[o + RIDE] = -1; a[o + PHONE] = -1; a[o + LOOK] = 1; }
        for (int g = 0; g < ng; g++) { int o = g0 + g * GF; Job.Guard q = j.guards.get(g); a[o] = a[o + TO] = q.home; a[o + DIR] = q.dir[0]; a[o + LEFT] = q.wait[0]; a[o + WHAT] = q.sleeper ? SLEEP : PATROL; }
        for (int i = 0; i < nl; i++) a[l0 + i] = -1; for (int i = 0; i < nk; i++) a[k0 + i] = -1;
    }
    public void copy(State s) { System.arraycopy(s.a, 0, a, 0, size); evs = s.evs; marked = false; System.arraycopy(s.ev, 0, ev, 0, evs); }

    // ---- looking in ---------------------------------------------------------------------------------------------------
    public int time() { return a[T]; }
    public int thief(int k, int f) { return a[HEAD + k * TF + f]; }
    public int guard(int g, int f) { return a[g0 + g * GF + f]; }
    /** -1 in its place, else who has it; 100 and up: brought out. */ public int loot(int i) { return a[l0 + i]; }
    public int key(int i) { return a[k0 + i]; }
    /** While planning, somebody who has done all they were told so far is not in danger yet: their plan goes on later. */ public boolean soft; private Plan[] sofar;
    public int caught() { return a[CAUGHT]; }
    public int why() { return a[WHY]; }
    public int by() { return a[BY]; }
    public boolean opened(int e) { return ((e < 31 ? a[OPENED] >> e : a[OPENED2] >> (e - 31)) & 1) == 1; }
    public boolean flipped(int g) { return a[FLIP + g] == 1; }
    public boolean lights() { return a[LIGHTS] == 1; }
    public boolean tea() { return a[TEAPOT] == 1; }
    public int shift() { return a[CLOCK]; }
    public int lure() { return a[LURE]; }
    public int ringing() { return a[RING]; }
    public int noise() { return a[NOISE]; }
    public int noiseTime() { return a[NOISE_T]; }
    public int car() { return a[CAR]; }
    public int carTo() { return a[CAR_TO]; }
    public int carProg() { return a[CAR_PROG]; }
    public boolean covered(int e) { return a[HIP_EDGE] == e && a[T] - a[HIP_T] <= 8; }
    public int thieves() { return nt; }
    public int guards() { return ng; }
    public boolean out(int k) { return j.exit[thief(k, AT) % j.cells] && thief(k, MODE) == IDLE && thief(k, AT) < j.cells; }
    /** Where somebody is while going from one place to the next. */
    static int cell(int[] a, int o) { return a[o + PROG] * 2 < a[o + DUR] ? a[o] : a[o + TO]; }
    public int thiefCell(int k) { return cell(a, HEAD + k * TF); }
    public int guardCell(int g) { return cell(a, g0 + g * GF); }
    /** A door in two halves: shut unless its plate is trodden on or its switch was turned. */
    public boolean shut(int e) {
        int g = j.edge[e] - Job.SHUTTER; if (g < 0 || g > 1) return false; if (a[FLIP + g] == 1) return false;
        for (int k = 0; k < nt; k++) { if (k == ghost && away) continue; int o = HEAD + k * TF, c = cell(a, o); if (c < j.cells && a[o + RIDE] < 0 && j.thing[c] >= 0) { Job.Thing t = j.things.get(j.thing[c]); if (t.kind == Job.PLATE && t.group == g) return false; } }
        for (int k = 0; k < ng; k++) { int c = cell(a, g0 + k * GF); if (j.thing[c] >= 0) { Job.Thing t = j.things.get(j.thing[c]); if (t.kind == Job.PLATE && t.group == g) return false; } }
        return true;
    }
    public boolean beam(int e) { return beam(e, a[T]); }
    boolean beam(int e, int t) { int p = j.edge[e] - Job.LASER; return p >= 0 && p <= 1 && (t / 8 + p) % 2 == 0; }
    /** Whether light passes between two rooms. */
    public boolean clear(int e) { int k = j.edge[e]; return k == Job.OPEN || k >= Job.DETECTOR || (k == Job.SHUTTER || k == Job.SHUTTER + 1) && !shut(e); }
    public int camDir(int c) { Job.Camera q = j.cameras.get(c); return q.period == 0 || a[T] / q.period % 2 == 0 ? q.dir : -q.dir; }
    public boolean camOn(int c) { int g = j.cameras.get(c).group; return g < 0 || a[FLIP + g] == 0; }

    public boolean blind(int g) { int m = guard(g, WHAT); return m == LOO || m == SCARED || m == SLEEP || m == FED || j.guards.get(g).kind == Job.PORTER; }
    /** On the stairs a guard watches the steps: they see nobody but those on the same stairs. */
    public boolean climbing(int g) { int o = g0 + g * GF; return a[o + PROG] < a[o + DUR] && a[o] / j.w != a[o + TO] / j.w; }
    /** Whether a guard is on the stairs that begin at this node; by whom is left in by. */
    boolean taken(int lo) { for (int g = 0; g < ng; g++) if (climbing(g) && Math.min(a[g0 + g * GF], a[g0 + g * GF + TO]) == lo && !blind(g)) { by = g; return true; } return false; }
    /** Whether a guard comes the other way through the same opening; by whom is left in by. */
    boolean against(int from, int to) { for (int g = 0; g < ng; g++) { int o = g0 + g * GF; if (a[o + PROG] < a[o + DUR] && a[o] == to && a[o + TO] == from && !blind(g) && j.guards.get(g).kind == Job.GUARD) { by = g; return true; } } return false; }
    /** On the way between two floors, with the head hardly over the upper one: the light up there passes above, that below ends underneath. */
    private boolean between(int o) { int up = a[o + TO] > a[o] ? a[o + PROG] : a[o + DUR] - a[o + PROG]; return up * 2 >= a[o + DUR] && up * 5 < a[o + DUR] * 4; }
    /** Whether a guard's body is in the way of somebody who is i of d quarter seconds on their way through a floor or out of a vent. */
    boolean opening(int from, int to, int i, int d) {
        int c = j.cells; if (from >= c && to >= c) return false; if (from >= c || to >= c) { int e = to >= c ? i : d - i; return e * 2 <= d && touched(from % c); }
        int up = to > from ? i : d - i; return up * 5 >= d * 3 && touched(Math.max(from, to)) || up * 2 >= d && up * 5 < d * 4 && touched(Math.min(from, to));
    }
    /** Whether a guard is within arm's length of the middle of a room; by whom is left in by. */
    private boolean touched(int n) {
        for (int g = 0; g < ng; g++) { int o = g0 + g * GF; if (a[o] / j.w != n / j.w || j.guards.get(g).kind != Job.GUARD || blind(g) || climbing(g)) continue; float x = a[o] % j.w; if (a[o + PROG] < a[o + DUR]) x += (a[o + TO] % j.w - x) * a[o + PROG] / a[o + DUR]; if (Math.abs(x - n % j.w) < .6f) { by = g; return true; } } return false;
    }
    private int stairs(int o) { int f = a[o], t = a[o + TO]; return a[o + PROG] < a[o + DUR] && f < j.cells && t < j.cells && f / j.w != t / j.w ? Math.min(f, t) : -1; }
    /** How many rooms ahead a guard sees. */
    public int reach(int g) {
        if (blind(g) || j.guards.get(g).kind != Job.GUARD || climbing(g)) return 0; int c = guardCell(g), d = guard(g, DIR), n = 0, most = SIGHT; if (j.dark[c] && a[LIGHTS] == 0) most = 1;
        while (n < most) { int x = c % j.w; if (d > 0 ? x == j.w - 1 : x == 0) break; if (!clear(j.sideAt(c, d))) break; c += d; if (!j.floor[c]) break; if (j.dark[c] && a[LIGHTS] == 0 && n > 0) break; n++; } return n;
    }
    public int camReach(int q) { Job.Camera c = j.cameras.get(q); if (!camOn(q)) return 0; int n = 0, at = c.node, d = camDir(q); while (n < c.range) { int x = at % j.w; if (d > 0 ? x == j.w - 1 : x == 0) break; if (!clear(j.sideAt(at, d))) break; at += d; if (!j.floor[at] || j.dark[at] && a[LIGHTS] == 0) break; n++; } return n; }
    /** Why somebody standing openly in a room would be caught there now, 0 if not; hidden: only dogs count. By whom is left in by. */
    public int by;
    public int danger(int c, boolean hidden) {
        if (c >= j.cells || j.safe[c]) return 0;
        for (int g = 0; g < ng; g++) {
            Job.Guard q = j.guards.get(g); int o = cell(a, g0 + g * GF); if (o / j.w != c / j.w) continue; int m = a[g0 + g * GF + WHAT];
            if (q.kind == Job.DOG) { if (m == EAT || m == FED || m == EAT_GO) continue; int d = Math.abs(o - c); if (d > SMELL) continue; boolean ok = true; for (int x = Math.min(o, c); x < Math.max(o, c); x++) if (!clear(x)) ok = false; if (ok) { by = g; return SMELLED; } continue; }
            if (hidden || blind(g)) continue; if (o == c) { by = g; return BUMPED; } int d = a[g0 + g * GF + DIR]; if ((c - o) * d > 0 && Math.abs(c - o) <= reach(g)) { by = g; return SEEN; }
        }
        if (!hidden) for (int q = 0; q < j.cameras.size(); q++) { int o = j.cameras.get(q).node; if (o / j.w == c / j.w && (c - o) * camDir(q) > 0 && Math.abs(c - o) <= camReach(q)) { by = q; return FILMED; } }
        return 0;
    }
    private long open, hid; private boolean marked;
    /** The same as danger, worked out for all rooms at once; only for whole buildings of up to 64 rooms. */
    boolean risky(int c, boolean hidden) {
        if (!marked) { marked = true; open = hid = 0;
            for (int g = 0; g < ng; g++) {
                Job.Guard q = j.guards.get(g); int o = cell(a, g0 + g * GF), m = a[g0 + g * GF + WHAT];
                if (q.kind == Job.DOG) { if (m == EAT || m == FED || m == EAT_GO) continue; hid |= 1L << o; for (int d = -1; d < 2; d += 2) { int x = o; for (int i = 0; i < SMELL; i++) { int cx = x % j.w; if (d > 0 ? cx == j.w - 1 : cx == 0) break; if (!clear(j.sideAt(x, d))) break; x += d; hid |= 1L << x; } } continue; }
                if (blind(g)) continue; open |= 1L << o; int d = a[g0 + g * GF + DIR]; for (int i = reach(g), x = o; i > 0; i--) { x += d; open |= 1L << x; }
            }
            for (int q = 0; q < j.cameras.size(); q++) { int x = j.cameras.get(q).node, d = camDir(q); for (int i = camReach(q); i > 0; i--) { x += d; open |= 1L << x; } }
            open |= hid; }
        return c < j.cells && !j.safe[c] && ((hidden ? hid : open) >> c & 1) == 1;
    }
    public boolean metal(int k) { int o = HEAD + k * TF; if (j.crew[k] == Job.ME || j.crew[k] == Job.MIA || a[o + KEYS] != 0) return true; for (int i = 0; i < nl; i++) if ((a[o + LOOT] >> i & 1) == 1 && j.loots.get(i).metal) return true; return false; }
    public boolean heavy(int k) { int l = a[HEAD + k * TF + LOOT]; for (int i = 0; i < nl; i++) if ((l >> i & 1) == 1 && j.loots.get(i).heavy) return true; return false; }
    /** Whether anybody awake would come if it beeps on this floor. */
    public boolean ears(int fl) { for (int g = 0; g < ng; g++) { Job.Guard q = j.guards.get(g); int m = a[g0 + g * GF + WHAT]; if (q.kind == Job.GUARD && !q.deaf && !q.timid && m != LOO && m != SCARED && cell(a, g0 + g * GF) / j.w == fl) return true; } return false; }

    /** Quarter seconds somebody needs from one place to the next, or -1 where they can never go. */
    public static int way(Job j, int who, boolean heavy, int from, int to) {
        int c = j.cells; boolean a = from >= c, b = to >= c; int f = from % c, t = to % c, slow = heavy ? 2 : who == Job.NANA ? 2 : 1;
        if (a || b) { if (who != Job.MIA || heavy) return -1; if (a != b) return f == t && j.grille[f] && j.floor[f] ? 4 : -1; if (Math.abs(f - t) == 1 && f / j.w == t / j.w) return j.ductRight[Math.min(f, t)] ? 3 : -1; return Math.abs(f - t) == j.w && j.ductUp[Math.min(f, t)] ? 5 : -1; }
        if (!j.floor[f] || !j.floor[t]) return -1;
        if (Math.abs(f - t) == 1 && f / j.w == t / j.w) return j.edge[Math.min(f, t)] == Job.WALL ? -1 : 2 * slow;
        if (Math.abs(f - t) != j.w) return -1; int u = j.up[Math.min(f, t)], lo = Math.min(f, t);
        if (u == Job.STAIRS) return 8 * slow; if (u == Job.LIFT) return j.up[Math.max(f, t)] == Job.LIFT ? 4 : -1; if (u == Job.LADDER) return heavy || who == Job.NANA ? -1 : 6; if (u == Job.PIPE) return heavy || who == Job.NANA || who == Job.LEO ? -1 : 6; return -1;
    }
    /** Quarter seconds somebody needs to use a thing, or -1 if it is not for them. */
    public static int task(Job j, int who, int what) {
        if (what >= Plan.RIDE) return who == Job.LEO ? -1 : 2; if (what >= Plan.BAIT) return who == Job.NANA ? -1 : 2; if (what >= Plan.KEY) { Job.Key y = j.keys.get(what - Plan.KEY); return who == Job.NANA ? -1 : y.guard < 0 ? 2 : who == Job.MIA ? y.belly ? 8 : 5 : who == Job.ME && !y.belly ? 4 : -1; }
        Job.Thing t = j.things.get(what);
        switch (t.kind) {
            case Job.WARDROBE: return who == Job.NANA ? -1 : 2; case Job.VASE: return who == Job.NANA || who == Job.LEO ? -1 : 2; case Job.SAFE: return who == Job.ME ? 20 : -1;
            case Job.STAND: return who == Job.NANA ? -1 : j.loots.get(t.loot).heavy ? who == Job.LEO ? 6 : -1 : 3;
            case Job.KETTLE: return 6; case Job.PHONE: return 2; case Job.CLOCK: return 6; case Job.LIGHT: case Job.SWITCH: return 2; case Job.FRIDGE: return who == Job.NANA ? -1 : 3; default: return -1;
        }
    }
    /** Whether a thief standing at n could use a thing now. */
    public boolean ready(int k, int what, int n) {
        int o = HEAD + k * TF;
        if (what >= Plan.RIDE) { int g = g0 + (what - Plan.RIDE) * GF; return a[g + PROG] == a[g + DUR] && a[g] == n && a[g + LEFT] > 2 && !heavy(k); }
        if (what >= Plan.BAIT) return a[o + BAIT] > 0 && n < j.cells;
        if (what >= Plan.KEY) {
            int i = what - Plan.KEY; Job.Key y = j.keys.get(i); if (a[k0 + i] >= 0) return false; if (y.guard < 0) return y.node == n; int g = g0 + y.guard * GF, m = a[g + WHAT]; if (a[g + PROG] != a[g + DUR]) return false;
            if (n >= j.cells) return j.crew[k] == Job.MIA && n - j.cells == a[g] && m != LOO; if (y.belly) return false; if (n / j.w != a[g] / j.w) return false; if (m == LOO) return false; int d = n - a[g]; if (d == 0) return m == SLEEP; if (Math.abs(d) != 1 || !clear(Math.min(n, a[g]))) return false; return m == SLEEP || d == -a[g + DIR];
        }
        Job.Thing t = j.things.get(what); if (t.node != n) return false;
        switch (t.kind) { case Job.SAFE: case Job.STAND: return t.loot >= 0 && a[l0 + t.loot] == -1; case Job.KETTLE: return a[TEAPOT] == 0; case Job.WARDROBE: case Job.VASE: if (heavy(k)) return false; for (int q = 0; q < nt; q++) if (q != k && a[HEAD + q * TF + HIDE] == what + 1) return false; return true; case Job.PHONE: return t.pair >= 0; case Job.PLATE: return false; default: return true; }
    }

    // ---- a quarter of a second ------------------------------------------------------------------------------------------
    private void event(int e, int n) { if (evs + 2 <= ev.length) { ev[evs++] = e; ev[evs++] = n; } }
    public void step(Plan[] p) { sofar = p; boolean gone = done(p);
        evs = 0; marked = false; beepE = -1; a[T]++; if (a[CAUGHT] >= 0) return; hang();
        for (int k = 0; k < nt; k++) thief(k, p[k]); if (ghost >= 0) away = a[HEAD + ghost * TF + PC] >= p[ghost].n && a[HEAD + ghost * TF + PROG] == a[HEAD + ghost * TF + DUR];
        lift(); for (int g = 0; g < ng; g++) guard(g); if (beepE >= 0 && !covered(beepE)) noise(beepAt, beepE);
        if (!gone) for (int k = 0; k < nt; k++) { int o = HEAD + k * TF; if (j.crew[k] == Job.NANA || a[o + RIDE] >= 0 || riding(k) || k == ghost && away || soft && a[o + MODE] == IDLE && a[o + PC] >= sofar[k].n) continue; int c = cell(a, o); boolean hid = a[o + HIDE] > 0; int y = danger(c, hid), lo = stairs(o); if (y > 0 && y != SMELLED && lo >= 0 && between(o)) y = 0; if (y == 0 && (lo >= 0 && taken(lo) || a[o + PROG] < a[o + DUR] && a[o] / j.w != a[o + TO] / j.w && !lifting(a[o], a[o + TO]) && opening(a[o], a[o + TO], a[o + PROG], a[o + DUR]) || !hid && a[o + PROG] < a[o + DUR] && a[o] < j.cells && a[o + TO] < j.cells && against(a[o], a[o + TO]))) y = BUMPED; if (y > 0) { a[CAUGHT] = k; a[WHY] = y; a[BY] = by; event(E_CAUGHT, c); break; } }
    }
    private int beepAt, beepE = -1;
    /** On the way between floors inside the lift. */
    public boolean riding(int k) { int o = HEAD + k * TF; return a[o + PROG] < a[o + DUR] && lifting(a[o], a[o + TO]); }
    private boolean lifting(int f, int t) { return f < j.cells && t < j.cells && Math.abs(f - t) == j.w && j.up[Math.min(f, t)] == Job.LIFT; }

    private void lift() {
        if (j.liftX < 0) return; if (a[CAR] != a[CAR_TO]) { if (++a[CAR_PROG] >= 4) { a[CAR] += a[CAR_TO] > a[CAR] ? 1 : -1; a[CAR_PROG] = 0; if (a[CAR] == a[CAR_TO]) event(E_LIFT, j.node(a[CAR], j.liftX)); } }
    }
    private void next(int o) { a[o + PC]++; a[o + USED] = 0; a[o + MODE] = IDLE; }

    private void thief(int k, Plan p) {
        int o = HEAD + k * TF, who = j.crew[k];
        if (a[o + RIDE] >= 0) { int g = g0 + a[o + RIDE] * GF; a[o] = a[g]; a[o + TO] = a[g + TO]; a[o + PROG] = a[g + PROG]; a[o + DUR] = a[g + DUR]; }
        else if (a[o + PROG] < a[o + DUR]) { move(k, o); if (a[o + PROG] < a[o + DUR]) return; }
        while (true) {
            if (a[o + PC] >= p.n) { a[o + MODE] = IDLE; if (j.exit[a[o] % j.cells] && a[o] < j.cells) bring(k, o); return; }
            int op = p.op[a[o + PC]], g = p.arg[a[o + PC]];
            if (op == Plan.WAIT) { a[o + MODE] = IDLE; if (a[o + USED]++ >= g) { next(o); continue; } if (j.exit[a[o] % j.cells] && a[o] < j.cells) bring(k, o); return; }
            if (op == Plan.USE) {
                int need = task(j, who, g); if (need < 0) { next(o); continue; } if (a[o + RIDE] >= 0) { next(o); continue; }
                if (!ready(k, g, a[o])) { a[o + USED] = 0; if (gone(g)) { next(o); continue; } a[o + MODE] = STUCK; return; }
                a[o + MODE] = USING; if (++a[o + USED] < need) { if (a[o + USED] == 1 && g < 1000 && j.things.get(g).kind == Job.SAFE) event(E_PICK, a[o]); return; } use(k, o, g); next(o); return;
            }
            // going
            if (a[o + RIDE] >= 0) { int q = g0 + a[o + RIDE] * GF; if (a[q + PROG] == a[q + DUR] && a[q] == g) { a[o + RIDE] = -1; a[o + PROG] = a[o + DUR] = 0; event(E_HIDE, g); next(o); return; } a[o + MODE] = STUCK; return; }
            if (g == a[o]) { a[o + HIDE] = 0; a[o + PHONE] = -1; next(o); continue; }
            int d = way(j, who, heavy(k), a[o], g); if (d < 0) { next(o); continue; }
            if (g < j.cells && a[o] < j.cells) {
                if (g / j.w == a[o] / j.w) {
                    int e = Math.min(g, a[o]), q = j.edge[e];
                    if (q >= Job.LOCK && q < Job.LOCK + 3 && !opened(e)) { boolean key = false; for (int i = 0; i < nk; i++) if ((a[o + KEYS] >> i & 1) == 1 && j.keys.get(i).shape == q - Job.LOCK) key = true; if (!key && who != Job.ME) { a[o + MODE] = STUCK; return; } a[o + MODE] = USING; if (a[o + USED] == 0) event(E_PICK, a[o]); if (++a[o + USED] < (key ? 3 : 12)) return; if (e < 31) a[OPENED] |= 1 << e; else a[OPENED2] |= 1 << (e - 31); event(E_DOOR, e); a[o + USED] = 0; }
                    if (shut(e)) { a[o + MODE] = STUCK; return; }
                    if (q == Job.LASER || q == Job.LASER + 1) { boolean on = false; for (int i = 0; i <= d; i++) on |= beam(e, a[T] + i); if (on) { a[o + MODE] = STUCK; return; } }
                } else if (lifting(a[o], g)) {
                    int fl = a[o] / j.w; if (a[CAR] != fl || a[CAR_TO] != fl && (a[CAR_TO] != g / j.w || a[CAR_PROG] != 0)) { if (a[CAR] == a[CAR_TO] && a[CAR_PROG] == 0) { a[CAR_TO] = fl; } a[o + MODE] = STUCK; return; }
                    a[CAR_TO] = g / j.w; a[CAR_PROG] = 0; a[o + HIDE] = 0; a[o + PHONE] = -1; a[o + TO] = g; a[o + PROG] = 0; a[o + DUR] = 4; a[o + MODE] = MOVE; return;
                }
            }
            if (g % j.cells != a[o] % j.cells && g % j.cells / j.w == a[o] % j.cells / j.w) a[o + LOOK] = g > a[o] ? 1 : -1;
            a[o + HIDE] = 0; a[o + PHONE] = -1; a[o + TO] = g; a[o + PROG] = 0; a[o + DUR] = d; a[o + MODE] = MOVE; if (g < j.cells && g / j.w == a[o] % j.cells / j.w && a[o] < j.cells) { int q = j.edge[Math.min(g, a[o])]; if (q >= Job.DOOR && q < Job.SHUTTER) event(E_DOOR, a[o]); } return;
        }
    }
    private boolean gone(int w) { if (w >= Plan.RIDE) return false; if (w >= Plan.BAIT) return true; if (w >= Plan.KEY) return a[k0 + w - Plan.KEY] >= 0; Job.Thing t = j.things.get(w); if (t.kind == Job.SAFE || t.kind == Job.STAND) return a[l0 + t.loot] != -1; return t.kind == Job.KETTLE || t.kind == Job.PLATE; }
    private void bring(int k, int o) { if (a[o + LOOT] == 0) return; for (int i = 0; i < nl; i++) if ((a[o + LOOT] >> i & 1) == 1) a[l0 + i] = 100 + k; a[o + LOOT] = 0; event(E_OUT, a[o]); }

    private void move(int k, int o) {
        a[o + PROG]++; int d = a[o + DUR];
        if (a[o + PROG] * 2 >= d && (a[o + PROG] - 1) * 2 < d) { int f = a[o], t = a[o + TO]; if (f < j.cells && t < j.cells && f / j.w == t / j.w) { int e = Math.min(f, t); if (j.edge[e] == Job.DETECTOR) { if (j.crew[k] == Job.NANA) { a[HIP_EDGE] = e; a[HIP_T] = a[T]; event(E_HIP, e); } else if (metal(k)) { event(E_BEEP, e); beepAt = t; beepE = e; } } } }
        if (a[o + PROG] >= d) { a[o] = a[o + TO]; a[o + PROG] = a[o + DUR] = 0; if (a[o + PC] < 9999) { a[o + PC]++; a[o + USED] = 0; } }
    }

    private void use(int k, int o, int w) {
        if (w >= Plan.RIDE) { a[o + RIDE] = w - Plan.RIDE; event(E_HIDE, a[o]); return; }
        if (w >= Plan.BAIT) { a[LURE] = a[o]; a[o + BAIT]--; event(E_BAIT, a[o]); return; }
        if (w >= Plan.KEY) { a[k0 + w - Plan.KEY] = k; a[o + KEYS] |= 1 << (w - Plan.KEY); event(E_KEY, a[o]); return; }
        Job.Thing t = j.things.get(w);
        switch (t.kind) {
            case Job.WARDROBE: case Job.VASE: a[o + HIDE] = w + 1; event(E_HIDE, a[o]); break;
            case Job.SAFE: case Job.STAND: a[l0 + t.loot] = k; a[o + LOOT] |= 1 << t.loot; event(t.kind == Job.SAFE ? E_SAFE : E_TAKE, a[o]); break;
            case Job.KETTLE: a[TEAPOT] = 1; event(E_TEA, a[o]); break;
            case Job.PHONE: a[o + PHONE] = w; a[RING] = t.pair; a[RINGER] = k; event(E_RING, j.things.get(t.pair).node); break;
            case Job.CLOCK: a[CLOCK] ^= 1; event(E_CLOCK, a[o]); for (int g = 0; g < ng; g++) { int q = g0 + g * GF; if (j.guards.get(g).node2 != null) { a[q + SHIFT] = a[CLOCK]; a[q + STOP] = 0; a[q + LEFT] = 0; if (a[q + WHAT] == PATROL) a[q + LEFT] = -1; } } break;
            case Job.LIGHT: a[LIGHTS] ^= 1; event(E_SWITCH, a[o]); break;
            case Job.SWITCH: a[FLIP + t.group] ^= 1; event(E_SWITCH, a[o]); break;
            case Job.FRIDGE: a[o + BAIT]++; event(E_TAKE, a[o]); break;
            default:
        }
    }

    // ---- those who work here ----------------------------------------------------------------------------------------------
    private void noise(int n, int e) {
        a[NOISE] = n; a[NOISE_T] = a[T];
        for (int g = 0; g < ng; g++) {
            Job.Guard q = j.guards.get(g); int o = g0 + g * GF, m = a[o + WHAT]; int c = cell(a, o); if (q.kind != Job.GUARD || q.deaf || c / j.w != n / j.w || m == LOO || m == SCARED || m == FLEE) continue;
            int d = a[o + PROG] < a[o + DUR] ? a[o + TO] : a[o]; int goal = !j.canReach(d, n) ? Math.min(n == e ? e + 1 : e, j.cells - 1) : n; if (!j.canReach(d, goal)) continue;
            if (q.timid) { int best = d, far = -1; for (int x = 0; x < j.w; x++) { int z = n / j.w * j.w + x; if (j.floor[z] && !j.exit[z] && flat(d, z) && Math.abs(z - n) > far) { far = Math.abs(z - n); best = z; } } a[o + WHAT] = FLEE; a[o + GOAL] = best; event(E_SCARED, c); }
            else { a[o + WHAT] = ALERT; a[o + GOAL] = goal; event(E_ALERT, c); }
        }
    }
    private boolean flat(int f, int t) { for (int x = Math.min(f, t); x < Math.max(f, t); x++) if (j.edge[x] == Job.WALL || j.edge[x] == Job.SHUTTER || j.edge[x] == Job.SHUTTER + 1) return false; return true; }

    private int[] stops(Job.Guard q, int o) { return a[o + SHIFT] == 1 && q.node2 != null ? q.node2 : q.node; }
    private int[] ways(Job.Guard q, int o) { return a[o + SHIFT] == 1 && q.node2 != null ? q.dir2 : q.dir; }
    private int[] waits(Job.Guard q, int o) { return a[o + SHIFT] == 1 && q.node2 != null ? q.wait2 : q.wait; }

    /** One step towards the goal; true when there. */
    private boolean walk(int o, int pace) {
        int c = a[o]; if (c == a[o + GOAL]) return true; int n = j.hop(c, a[o + GOAL]); if (n == c) return true; if (n / j.w == c / j.w) { a[o + DIR] = n > c ? 1 : -1; if (shut(Math.min(n, c))) return false; int e = j.edge[Math.min(n, c)]; if (e >= Job.DOOR && e < Job.SHUTTER) event(E_DOOR, c); } else pace *= 2;
        a[o + TO] = n; a[o + PROG] = 0; a[o + DUR] = pace; return false;
    }
    private void back(int o, Job.Guard q) { a[o + WHAT] = PATROL; a[o + LEFT] = -1; }

    private void guard(int g) {
        Job.Guard q = j.guards.get(g); int o = g0 + g * GF;
        if (a[o + PROG] < a[o + DUR]) {
            a[o + PROG]++; if (q.hip && a[o + PROG] * 2 >= a[o + DUR] && (a[o + PROG] - 1) * 2 < a[o + DUR] && a[o] / j.w == a[o + TO] / j.w) { int e = Math.min(a[o], a[o + TO]); if (j.edge[e] == Job.DETECTOR) { a[HIP_EDGE] = e; a[HIP_T] = a[T]; event(E_HIP, e); } }
            if (a[o + PROG] < a[o + DUR]) return; a[o] = a[o + TO]; a[o + PROG] = a[o + DUR] = 0;
        }
        int n = a[o], pace = q.kind == Job.DOG ? 3 : 4;
        if (q.kind == Job.DOG) { if (a[LURE] >= 0 && a[o + WHAT] == PATROL && a[LURE] / j.w == n / j.w && Math.abs(a[LURE] - n) <= 5 && flat(n, a[LURE])) { a[o + WHAT] = EAT_GO; a[o + GOAL] = a[LURE]; event(E_BARK, n); } }
        else if (q.kind == Job.GUARD && (a[o + WHAT] == PATROL || a[o + WHAT] == CHAT)) {
            // an old lady is always worth a chat
            int near = -1; for (int k = 0; k < nt; k++) if (j.crew[k] == Job.NANA && !(k == ghost && away)) { int c = cell(a, HEAD + k * TF); if (riding(k) || c / j.w != n / j.w || j.exit[c]) continue; int d = c - n; if (Math.abs(d) > 2) continue; boolean ok = a[o + WHAT] == CHAT || d * a[o + DIR] >= 0; for (int x = Math.min(c, n); x < Math.max(c, n); x++) ok &= clear(x); if (ok) near = c; }
            if (near >= 0) { if (a[o + WHAT] != CHAT) event(E_CHAT, n); a[o + WHAT] = CHAT; a[o + LEFT] = 3; if (near != n) a[o + DIR] = near > n ? 1 : -1; return; }
            if (a[o + WHAT] == CHAT) { if (--a[o + LEFT] > 0) return; back(o, q); }
            if (a[RING] >= 0 && !q.deaf && !q.timid) { int r = j.things.get(a[RING]).node; if (r / j.w == n / j.w && j.canReach(n, r) && nearest(g, r)) { a[o + WHAT] = CALLED; a[o + GOAL] = r; } }
            if (a[LIGHTS] == 0 && j.dark[n] && a[o + WHAT] == PATROL) for (int i = 0; i < j.things.size(); i++) { Job.Thing t = j.things.get(i); if (t.kind == Job.LIGHT && j.canReach(n, t.node)) { a[o + WHAT] = LIGHT_GO; a[o + GOAL] = t.node; break; } }
            if (a[TEAPOT] == 1 && a[o + WHAT] == PATROL && j.thing[n] >= 0 && j.things.get(j.thing[n]).kind == Job.KETTLE) { a[TEAPOT] = 0; a[o + WHAT] = TEA; a[o + LEFT] = 8; event(E_TEA, n); return; }
        }
        switch (a[o + WHAT]) {
            case PATROL: {
                int[] s = stops(q, o), w = waits(q, o); int i = a[o + STOP] % s.length;
                if (a[o + LEFT] < 0) { a[o + GOAL] = s[i]; if (!walk(o, pace)) return; a[o + LEFT] = w[i]; a[o + DIR] = ways(q, o)[i]; if (q.sleeper) { a[o + WHAT] = SLEEP; return; } }
                if (s.length == 1 || --a[o + LEFT] > 0) return; a[o + STOP] = (i + 1) % s.length; a[o + GOAL] = s[a[o + STOP]]; a[o + LEFT] = -1; if (walk(o, pace)) { a[o + LEFT] = w[a[o + STOP]]; a[o + DIR] = ways(q, o)[a[o + STOP]]; } return; }
            case ALERT: if (walk(o, 2)) { a[o + WHAT] = SEARCH; a[o + LEFT] = 12; } return;
            case SEARCH: if (--a[o + LEFT] == 6) a[o + DIR] = -a[o + DIR]; if (a[o + LEFT] <= 0) back(o, q); return;
            case CALLED: if (a[RING] < 0) { back(o, q); return; } if (walk(o, 3)) { a[o + WHAT] = CALL; a[o + DIR] = j.things.get(a[RING]).dir; } return;
            case CALL: if (a[RING] < 0) back(o, q); return;
            case TEA: if (--a[o + LEFT] <= 0) { a[o + FULL] = 1; a[o + WHAT] = PATROL; a[o + LEFT] = -1; for (int i = 0; i < j.things.size(); i++) if (j.things.get(i).kind == Job.LOO && j.canReach(n, j.things.get(i).node)) { a[o + WHAT] = LOO_GO; a[o + GOAL] = j.things.get(i).node; } } return;
            case LOO_GO: if (walk(o, 2)) { a[o + WHAT] = LOO; a[o + LEFT] = 64; } return;
            case LOO: if (--a[o + LEFT] <= 0) { a[o + FULL] = 0; event(E_FLUSH, n); back(o, q); } return;
            case FLEE: if (walk(o, 2)) { a[o + WHAT] = SCARED; a[o + LEFT] = 48; } return;
            case SCARED: if (--a[o + LEFT] <= 0) back(o, q); return;
            case EAT_GO: if (walk(o, 2)) { a[o + WHAT] = EAT; a[o + LEFT] = 12; a[LURE] = -1; } return;
            case EAT: if (--a[o + LEFT] <= 0) { a[o + WHAT] = FED; a[o + FULL] = 1; } return;
            case LIGHT_GO: if (a[LIGHTS] == 1) { back(o, q); return; } if (walk(o, 4)) { a[LIGHTS] = 1; event(E_SWITCH, n); back(o, q); } return;
            default:
        }
    }
    private boolean nearest(int g, int r) { int best = -1, d = 999; for (int i = 0; i < ng; i++) { Job.Guard q = j.guards.get(i); int o = g0 + i * GF, m = a[o + WHAT]; if (q.kind != Job.GUARD || q.deaf || q.timid || cell(a, o) / j.w != r / j.w) continue; if (m == CALLED || m == CALL) return i == g; if (m != PATROL) continue; int z = Math.abs(cell(a, o) - r); if (z < d) { d = z; best = i; } } return best == g; }

    /** A phone stops ringing once the caller has gone. */
    void hang() { if (a[RINGER] >= 0 && a[HEAD + a[RINGER] * TF + PHONE] < 0) { a[RINGER] = -1; a[RING] = -1; } }
    public boolean done(Plan[] p) { for (int i = 0; i < nl; i++) if (j.loots.get(i).main && a[l0 + i] < 100) return false; for (int k = 0; k < nt; k++) if (!out(k) || a[HEAD + k * TF + PC] < p[k].n) return false; return true; }
    public int stolen() { int n = 0; for (int i = 0; i < nl; i++) if (a[l0 + i] >= 100) n++; return n; }
}
