package rule.sim;

import java.util.ArrayList;

/**
 * The whole state of one game and all its rules. Nothing is random once the world is drawn, and the same rules hold for everybody.
 * A tile is y * w + x; a player is 0 (the person) to 3.
 */
public final class World {
    public static final int GRASS = 0, FOREST = 1, HILL = 2, WATER = 3;
    /** What lies on a tile. */
    public static final int NONE = 0, FRUIT = 1, SHEEP = 2, DEER = 3, FISH = 4, WHEAT = 5, STONE = 6, SPRING = 7, BALE = 8, BOOK = 9, FRIEND = 10;
    /** What can be woven into a tile. WONDER and UNIT are followed by their kinds. */
    public static final int WORK = 1, MILL = 2, BAZAAR = 3, GARDEN = 4, ROAD = 5, TOWN = 6, FEAST = 7, WALL = 8, PLOT = 9, WONDER = 20, UNIT = 40;
    /** Patterns a people can learn. */
    public static final int FARMING = 0, HERDING = 1, HUNTING = 2, BOATS = 3, MASONRY = 4, ROADS = 5,
        MILLS = 6, RIDING = 7, ARCHERY = 8, SAILING = 9, SHIELDS = 10, MARKETS = 11, GARDENS = 12, ELEPHANTS = 13, FEASTS = 14, LEARNINGS = 15;
    public static final int[] BEFORE = {-1, -1, -1, -1, -1, -1, FARMING, HERDING, HUNTING, BOATS, MASONRY, ROADS, MILLS, RIDING, MARKETS};
    /** Soldiers. */
    public static final int WALKER = 0, RIDER = 1, ARCHER = 2, SHIELD = 3, ELEPHANT = 4, UNITS = 5;
    public static final int[] HEARTS = {4, 4, 3, 6, 6}, HIT = {2, 2, 2, 1, 4}, BACK = {2, 1, 1, 2, 2}, REACH = {1, 1, 2, 1, 1}, STEPS = {1, 2, 1, 1, 1},
        COST = {3, 4, 4, 4, 7}, NEEDS = {-1, RIDING, ARCHERY, SHIELDS, ELEPHANTS};
    /** Wonders: what must be known first (LEARNINGS + n: that many patterns; 100 + n: that many towns). */
    public static final int INN = 0, TOWER = 1, GATE = 2, FALLS = 3, STABLE = 4, LIBRARY = 5, LOOM = 6, WONDERS = 7;
    public static final int[] WONDER_NEEDS = {MARKETS, SAILING, SHIELDS, MILLS, RIDING, LEARNINGS + 7, 100 + 4};
    public static final int WONDER_COST = 12, WONDER_STARS = 3;
    /** Honours: held by whoever leads. */
    public static final int H_ROAD = 0, H_BOOK = 1, H_EYE = 2, H_SWORD = 3, HONOURS = 4, HONOUR_STARS = 2;
    private static final int[] HONOUR_LEAST = {3, 5, 0, 3};
    /** Gifts when a town grows. */
    public static final int G_SHOP = 0, G_WALKER = 1, G_WALL = 2, G_THREAD = 3, G_FOOD = 4, G_GUARD = 5, G_STAR = 6, G_ELEPHANT = 7;
    public static final int MOST = 6;

    public static final class Town {
        public int at, owner, size = 1, food, name;
        public boolean capital, wall, shop, joined, fed, garden, held;
        public int stars, first;
        /** Soldier who has come to take it, and since when. */
        public int taker = -1;
        Town copy() {
            Town t = new Town();
            t.at = at; t.owner = owner; t.size = size; t.food = food; t.name = name; t.capital = capital; t.wall = wall; t.shop = shop;
            t.joined = joined; t.fed = fed; t.garden = garden; t.held = held; t.stars = stars; t.first = first; t.taker = taker;
            return t;
        }
        public int need() { return 2 * size; }
    }

    public static final class Unit {
        public int kind, owner, at, hearts, id;
        public boolean moved, acted;
        Unit copy() {
            Unit u = new Unit();
            u.kind = kind; u.owner = owner; u.at = at; u.hearts = hearts; u.id = id; u.moved = moved; u.acted = acted;
            return u;
        }
        public int most() { return HEARTS[kind]; }
    }

    public static final class Player {
        public int people, threads, known, beaten, stars, income, seenCount, roadTowns, joined;
        public int[] learn = new int[LEARNINGS];
        /** Towards each other player: -3 at war to 3 close friends; and what last changed it. */
        public int[] mood = new int[4], why = new int[4];
        public boolean[] seen, trade = new boolean[4], gave = new boolean[4], met = new boolean[4], struck = new boolean[4];
        public boolean alive = true;
        /** Gifts waiting: town index, size reached. */
        public ArrayList<int[]> gifts = new ArrayList<int[]>();
        Player copy() {
            Player p = new Player();
            p.people = people; p.threads = threads; p.known = known; p.beaten = beaten; p.stars = stars; p.income = income;
            p.seenCount = seenCount; p.roadTowns = roadTowns; p.joined = joined;
            p.learn = learn.clone(); p.mood = mood.clone(); p.why = why.clone(); p.seen = seen.clone(); p.trade = trade.clone(); p.gave = gave.clone();
            p.met = met.clone(); p.struck = struck.clone(); p.alive = alive;
            for (int[] g : gifts) p.gifts.add(g.clone());
            return p;
        }
        public boolean knows(int k) { return (known >> k & 1) != 0; }
    }

    // Why a mood changed.
    public static final int Y_ROAD = 1, Y_GIFT = 2, Y_LAND = 3, Y_STRUCK = 4, Y_AHEAD = 5, Y_TOWN = 6, Y_TIME = 7, Y_PEACE = 8, Y_OLD = 9;

    public int w, h, players, turn = 1, rows, goal, now, winner = -1, nextUnit;
    /** Once somebody has reached the goal, everybody has one turn more: the number of that last turn, or 0. */
    public int stop;
    public int last() { return stop > 0 ? stop : rows; }
    /** The three wonders of this world, and who has woven each (-1 nobody). */
    public int[] wonders = {0, 1, 2}, wonderBy = {-1, -1, -1}, wonderAt = {-1, -1, -1};
    public int[] honour = {-1, -1, -1, -1};
    public byte[] land, item;
    /** What has been woven, what is being woven, how many threads are in it. */
    public byte[] work, plan, done;
    public boolean[] road;
    /** The town a tile belongs to, or -1. */
    public byte[] of;
    public ArrayList<Town> towns = new ArrayList<Town>();
    public ArrayList<Unit> units = new ArrayList<Unit>();
    public Player[] p;
    /** Extra threads each turn for the rivals of a hard world, shown to the player beforehand. */
    public int[] extra = new int[4];
    /** Stars of everybody at the end of each round. */
    public ArrayList<int[]> story = new ArrayList<int[]>();
    public ArrayList<int[]> deeds = new ArrayList<int[]>();
    public boolean human;
    /** Special rules of this world. */
    public int rule;
    public static final int PEACE = 1, FEUD = 2, FEW = 4, RACE = 8, ALLIES = 16, HEADSTART = 32;
    /** The first pattern each people knows. */
    public static final int[] KNOWS = {HUNTING, HERDING, FARMING, BOATS, MASONRY, ROADS};
    /** What has just happened, for whoever draws it: {kind, ...}. Null when nobody is watching. */
    public ArrayList<int[]> news;

    // News kinds; deeds use the same.
    public static final int N_WEAVE = 1, N_DONE = 2, N_LEARNED = 3, N_MOVE = 4, N_HIT = 5, N_GONE = 6, N_FOUND = 7, N_GROW = 8, N_TAKEN = 9, N_SEEN = 10,
        N_THREADS = 11, N_FIND = 12, N_MOOD = 13, N_HONOUR = 14, N_WONDER = 15, N_NEW = 16, N_END = 17, N_OUT = 18, N_LOST = 19, N_CUT = 20, N_JOIN = 21, N_FREE = 22, N_ROUND = 23, N_MEET = 24, N_STONE = 25, N_LAST = 26;

    void tell(int... n) { if (news != null) news.add(n); }
    private void deed(int... n) { deeds.add(n); }

    public World(int w, int h, int players) {
        this.w = w; this.h = h; this.players = players;
        int n = w * h;
        land = new byte[n]; item = new byte[n]; work = new byte[n]; plan = new byte[n]; done = new byte[n]; of = new byte[n]; planBy = new byte[n];
        road = new boolean[n];
        java.util.Arrays.fill(of, (byte) -1);
        p = new Player[players];
        for (int i = 0; i < players; i++) { p[i] = new Player(); p[i].seen = new boolean[n]; }
    }

    public World copy() {
        World o = new World(w, h, players);
        o.turn = turn; o.rows = rows; o.goal = goal; o.now = now; o.winner = winner; o.nextUnit = nextUnit; o.stop = stop;
        o.wonders = wonders.clone(); o.wonderBy = wonderBy.clone(); o.wonderAt = wonderAt.clone(); o.honour = honour.clone();
        o.land = land.clone(); o.item = item.clone(); o.work = work.clone(); o.plan = plan.clone(); o.done = done.clone(); o.road = road.clone(); o.of = of.clone(); o.planBy = planBy.clone();
        for (Town t : towns) o.towns.add(t.copy());
        for (Unit u : units) o.units.add(u.copy());
        for (int i = 0; i < players; i++) o.p[i] = p[i].copy();
        o.extra = extra.clone(); o.human = human; o.rule = rule;
        for (int[] s : story) o.story.add(s.clone());
        for (int[] s : deeds) o.deeds.add(s.clone());
        return o;
    }

    // ---- Looking ----------------------------------------------------------------------------------------------------------------

    public int x(int i) { return i % w; }
    public int y(int i) { return i / w; }
    public int far(int a, int b) { return Math.max(Math.abs(a % w - b % w), Math.abs(a / w - b / w)); }
    /** The tile one step away in direction 0 to 7 (the first four are straight), or -1. */
    public int next(int i, int d) {
        int x = i % w + DX[d], y = i / w + DY[d];
        return x < 0 || y < 0 || x >= w || y >= h ? -1 : y * w + x;
    }
    public static final int[] DX = {0, 1, 0, -1, 1, 1, -1, -1}, DY = {-1, 0, 1, 0, -1, 1, 1, -1};

    public Unit unit(int at) { for (int i = 0; i < units.size(); i++) if (units.get(i).at == at) return units.get(i); return null; }
    public Unit byId(int id) { for (int i = 0; i < units.size(); i++) if (units.get(i).id == id) return units.get(i); return null; }
    /** Whether nobody of one's own stands there. */
    public boolean unitFree(int at, int who) { Unit u = unit(at); return u == null || u.owner != who; }
    public int townAt(int at) { for (int i = 0; i < towns.size(); i++) if (towns.get(i).at == at) return i; return -1; }
    public int owner(int at) { return of[at] < 0 ? -1 : towns.get(of[at]).owner; }
    public int count(int who) { int n = 0; for (Town t : towns) if (t.owner == who) n++; return n; }
    public int army(int who) { int n = 0; for (Unit u : units) if (u.owner == who) n++; return n; }
    /** Each town feeds a soldier, a large one two; the first two are free. */
    public int room(int who) { int n = 2; for (Town t : towns) if (t.owner == who) n += t.size >= 4 ? 2 : 1; return n; }
    public boolean war(int a, int b) { return p[a].mood[b] <= -3 || p[b].mood[a] <= -3; }
    public boolean friends(int a, int b) { return p[a].mood[b] >= 1 && p[b].mood[a] >= 1; }

    // ---- Weaving -----------------------------------------------------------------------------------------------------------------

    /** Threads the whole thing takes. */
    public int cost(int who, int at, int kind) {
        if (kind >= UNIT) return COST[kind - UNIT] - (kind != UNIT && holds(who, STABLE) ? 1 : 0);
        if (kind >= WONDER) return WONDER_COST;
        switch (kind) {
            case WORK: return item[at] == WHEAT || item[at] == STONE ? 3 : 2;
            case PLOT: return 3;
            case MILL: return 4;
            case BAZAAR: return 5;
            case GARDEN: return 8;
            case ROAD: return 1;
            case TOWN: return 3 + count(who);
            case FEAST: return 5;
            case WALL: return 3;
            default: return 99;
        }
    }

    /** Food a finished work gives its town. */
    public int food(int at, int kind) {
        switch (kind) {
            case WORK: return item[at] == WHEAT || item[at] == STONE ? 2 : 1;
            case PLOT: return 1;
            case FEAST: return 2;
            case MILL: { int n = 0; for (int d = 0; d < 8; d++) { int j = next(at, d); if (j >= 0 && field(j) && owner(j) == owner(at)) n++; } return n; }
            default: return 0;
        }
    }
    /** Threads a market here brings each turn. */
    public int market(int who) { return p[who].joined >= 4 ? 2 : 1; }

    public boolean field(int i) { return work[i] == PLOT || work[i] == WORK && item[i] == WHEAT; }
    private boolean mill(int i) { return work[i] == MILL; }

    public static int pattern(int item) {
        switch (item) {
            case SHEEP: return HERDING;
            case DEER: return HUNTING;
            case FISH: return BOATS;
            case WHEAT: return FARMING;
            case STONE: return MASONRY;
            default: return -1;
        }
    }

    public boolean holds(int who, int wonder) { for (int i = 0; i < 3; i++) if (wonders[i] == wonder && wonderBy[i] == who) return true; return false; }
    public boolean mayWonder(int who, int wonder) {
        int n = WONDER_NEEDS[wonder];
        if (n >= 100) return count(who) >= n - 100;
        if (n >= LEARNINGS) return Integer.bitCount(p[who].known) >= n - LEARNINGS;
        return p[who].knows(n);
    }
    private int slot(int wonder) { for (int i = 0; i < 3; i++) if (wonders[i] == wonder) return i; return -1; }

    /** Whether a player may weave this here now (threads aside). */
    public boolean may(int who, int at, int kind) {
        if (at < 0 || !p[who].seen[at]) return false;
        Player q = p[who];
        if (plan[at] != 0 && plan[at] != kind && done[at] > 0 && planOwner(at) == who && kind != ROAD) return false;
        if (kind == TOWN) {
            Unit u = unit(at);
            if ((rule & FEW) != 0 && count(who) >= 3) return false;
            return item[at] == SPRING && townAt(at) < 0 && u != null && u.owner == who && of[at] < 0;
        }
        if (kind == ROAD) {
            if (!q.knows(ROADS) || road[at] || land[at] == WATER || townAt(at) >= 0 || land[at] == HILL && !q.knows(MASONRY)) return false;
            int o = owner(at);
            if (o >= 0 && o != who && !friends(who, o)) return false;
            Unit u = unit(at);
            if (u != null && u.owner != who) return false;
            for (int d = 0; d < 8; d++) { int j = next(at, d); if (j >= 0 && (road[j] || townAt(j) >= 0 && towns.get(townAt(j)).owner == who)) return true; }
            return false;
        }
        if (owner(at) != who) return false;
        Unit u = unit(at);
        if (u != null && u.owner != who) return false;
        int t = townAt(at);
        if (kind >= UNIT) {
            int k = kind - UNIT;
            return t >= 0 && !towns.get(t).fed && u == null && (NEEDS[k] < 0 || q.knows(NEEDS[k])) && army(who) < room(who);
        }
        if (kind == FEAST) return t >= 0 && q.knows(FEASTS) && !towns.get(t).held && towns.get(t).size < MOST;
        if (kind == WALL) return t >= 0 && q.knows(SHIELDS) && !towns.get(t).wall;
        if (t >= 0 || work[at] != 0) return false;
        Town town = towns.get(of[at]);
        switch (kind) {
            case WORK: return item[at] >= FRUIT && item[at] <= STONE && (pattern(item[at]) < 0 || q.knows(pattern(item[at])));
            case PLOT: return land[at] == GRASS && item[at] == NONE && q.knows(MILLS);
            case MILL: return land[at] == GRASS && item[at] == NONE && q.knows(MILLS) && food(at, MILL) > 0 && !has(of[at], MILL);
            case BAZAAR: return land[at] == GRASS && item[at] == NONE && q.knows(MARKETS) && !has(of[at], BAZAAR);
            case GARDEN: return land[at] == GRASS && item[at] == NONE && q.knows(GARDENS) && !town.garden && !has(of[at], GARDEN);
            default:
        }
        if (kind >= WONDER) {
            int k = kind - WONDER, s = slot(k);
            return s >= 0 && wonderBy[s] < 0 && land[at] != WATER && land[at] != HILL && item[at] == NONE && mayWonder(who, k);
        }
        return false;
    }
    /** Whether a town has this kind of thing already. */
    public boolean has(int town, int kind) { for (int i = 0; i < of.length; i++) if (of[i] == town && work[i] == kind) return true; return false; }

    /** Whose threads are in an unfinished picture. */
    public int planOwner(int at) { return plan[at] == 0 ? -1 : planBy[at]; }
    byte[] planBy;

    /** Puts one thread in. Returns true if it went in. */
    public boolean weave(int who, int at, int kind) {
        if (p[who].threads < 1 || !may(who, at, kind)) return false;
        if (kind == ROAD) {
            // One thread, and it runs under whatever else is being woven there.
            p[who].threads--;
            road[at] = true;
            tell(N_DONE, who, at, ROAD, 0);
            count();
            return true;
        }
        if (plan[at] != kind || planOwner(at) != who) {
            if (plan[at] != 0 && planOwner(at) == who) p[who].threads += done[at];
            plan[at] = (byte) kind;
            done[at] = 0;
            planBy[at] = (byte) who;
        }
        p[who].threads--;
        done[at]++;
        tell(N_WEAVE, who, at, kind, done[at]);
        if (done[at] >= cost(who, at, kind)) finish(who, at, kind);
        return true;
    }

    /** Takes the threads of an unfinished picture back. */
    public boolean unpick(int who, int at) {
        if (plan[at] == 0 || planOwner(at) != who) return false;
        p[who].threads += done[at];
        plan[at] = done[at] = 0;
        return true;
    }

    private void finish(int who, int at, int kind) {
        plan[at] = done[at] = 0;
        int f = food(at, kind);
        if (kind == TOWN) found(who, at, false);
        else if (kind >= UNIT) {
            if (towns.get(townAt(at)).owner != who) return;
            Unit u = add(who, kind - UNIT, at);
            u.moved = u.acted = true;
            towns.get(townAt(at)).fed = true;
        } else if (kind == WALL) towns.get(townAt(at)).wall = true;
        else if (kind == FEAST) towns.get(townAt(at)).held = true;
        else {
            // A field that comes later still counts for the mill beside it.
            work[at] = (byte) kind;
            if (field(at)) for (int d = 0; d < 8; d++) { int j = next(at, d); if (j >= 0 && mill(j) && owner(j) == who) { feed(of[j], 1); tell(N_DONE, who, j, MILL, 1); } }
        }
        tell(N_DONE, who, at, kind, f);
        if (f > 0) feed(kind == FEAST ? townAt(at) : of[at], f);
        if (kind == GARDEN) towns.get(of[at]).garden = true;
        if (kind >= WONDER && kind < UNIT) wonder(who, at, kind - WONDER);
        count();
    }

    private void wonder(int who, int at, int k) {
        int s = slot(k);
        wonderBy[s] = who;
        wonderAt[s] = at;
        tell(N_WONDER, who, k, at);
        deed(N_WONDER, turn, who, k);
        // Everybody else working on it gets the threads back.
        for (int i = 0; i < plan.length; i++) if (plan[i] == WONDER + k) { int o = planOwner(i); if (o >= 0) { p[o].threads += done[i]; tell(N_LOST, o, k, done[i]); } plan[i] = done[i] = 0; }
        if (k == GATE) for (Town t : towns) if (t.owner == who) t.wall = true;
        if (k == FALLS) for (int i = 0; i < towns.size(); i++) if (towns.get(i).owner == who) feed(i, 2);
        if (k == TOWER) for (int i = 0; i < w * h; i++) see(who, i);
        if (k == LIBRARY) p[who].threads += 4;
    }

    public int learnCost(int who, int k) {
        int tier = k < 6 ? 0 : k < 12 ? 1 : 2, n = 5 + 4 * tier + count(who) - 1;
        if (holds(who, LIBRARY)) n -= 2;
        return Math.max(2, n);
    }
    public boolean mayLearn(int who, int k) { return !p[who].knows(k) && (BEFORE[k] < 0 || p[who].knows(BEFORE[k])); }
    public boolean learn(int who, int k) {
        if (p[who].threads < 1 || !mayLearn(who, k)) return false;
        p[who].threads--;
        p[who].learn[k]++;
        tell(N_WEAVE, who, -1, k, p[who].learn[k]);
        if (p[who].learn[k] >= learnCost(who, k)) know(who, k);
        return true;
    }
    private void know(int who, int k) {
        p[who].known |= 1 << k;
        p[who].learn[k] = 0;
        tell(N_LEARNED, who, k);
        deed(N_LEARNED, turn, who, k);
        count();
    }

    // ---- Towns ------------------------------------------------------------------------------------------------------------------------

    public int found(int who, int at, boolean capital) {
        Town t = new Town();
        t.at = at; t.owner = who; t.capital = t.wall = capital; t.name = towns.size(); t.first = who;
        towns.add(t);
        int me = towns.size() - 1;
        land[at] = GRASS;
        item[at] = NONE;
        road[at] = false;
        plan[at] = done[at] = 0;
        claim(me, 1);
        tell(N_FOUND, who, at, me);
        if (!capital) deed(N_FOUND, turn, who, me);
        for (int o = 0; o < players; o++) if (o != who) for (Town u : towns) if (u.owner == o && far(u.at, at) <= 3 && far(u.at, at) < homely(who, at) && !capital && turn > 1) { mood(o, who, -1, Y_TOWN); break; }
        return me;
    }

    /** Steps to a player's nearest older town. */
    private int homely(int who, int at) { int n = 99; for (Town t : towns) if (t.owner == who && t.at != at) n = Math.min(n, far(t.at, at)); return n; }

    private void claim(int town, int r) {
        Town t = towns.get(town);
        for (int y = Math.max(0, y(t.at) - r); y <= Math.min(h - 1, y(t.at) + r); y++) for (int x = Math.max(0, x(t.at) - r); x <= Math.min(w - 1, x(t.at) + r); x++) {
            int i = y * w + x;
            if (of[i] < 0) of[i] = (byte) town;
        }
        look(t.owner, t.at, r + 1);
    }

    private void feed(int town, int n) {
        Town t = towns.get(town);
        t.food += n;
        while (t.size < MOST && t.food >= t.need()) {
            t.food -= t.need();
            t.size++;
            t.held = false;
            tell(N_GROW, t.owner, town, t.size);
            if (t.size == 3) claim(town, 2);
            if (t.size == 4) deed(N_GROW, turn, t.owner, town);
            p[t.owner].gifts.add(new int[]{town, t.size});
        }
    }

    /** The two gifts a town of this size chooses from. */
    public static int[] gifts(int size) {
        switch (size) {
            case 2: return new int[]{G_SHOP, G_WALKER};
            case 3: return new int[]{G_THREAD, G_WALL};
            case 4: return new int[]{G_FOOD, G_GUARD};
            default: return new int[]{G_STAR, G_ELEPHANT};
        }
    }
    public void take(int who, int gift) {
        int[] g = p[who].gifts.remove(0);
        Town t = towns.get(g[0]);
        if (t.owner != who) return;
        switch (gift) {
            case G_SHOP: t.shop = true; break;
            case G_WALL: t.wall = true; break;
            case G_THREAD: p[who].threads += 4; tell(N_THREADS, who, t.at, 4); break;
            case G_FOOD: feed(g[0], 3); break;
            case G_STAR: t.stars++; break;
            default: {
                int k = gift == G_WALKER ? WALKER : gift == G_GUARD ? SHIELD : ELEPHANT, at = free(t.at);
                if (at >= 0) add(who, k, at);
            }
        }
        tell(N_FREE, who, t.at, gift);
        count();
    }
    private int free(int at) {
        if (unit(at) == null) return at;
        for (int d = 0; d < 8; d++) { int j = next(at, d); if (j >= 0 && unit(j) == null && land[j] != WATER && land[j] != HILL && (townAt(j) < 0)) return j; }
        return -1;
    }

    public Unit add(int who, int kind, int at) {
        Unit u = new Unit();
        u.owner = who; u.kind = kind; u.at = at; u.hearts = HEARTS[kind]; u.id = nextUnit++;
        units.add(u);
        tell(N_NEW, who, u.id, at);
        look(who, at, land[at] == HILL ? 2 : 1);
        return u;
    }

    // ---- Seeing --------------------------------------------------------------------------------------------------------------------------------

    public void look(int who, int at, int r) {
        for (int y = Math.max(0, y(at) - r); y <= Math.min(h - 1, y(at) + r); y++) for (int x = Math.max(0, x(at) - r); x <= Math.min(w - 1, x(at) + r); x++) see(who, y * w + x);
    }
    private void see(int who, int i) {
        if (p[who].seen[i]) return;
        p[who].seen[i] = true;
        p[who].seenCount++;
        tell(N_SEEN, who, i);
        int o = owner(i);
        Unit u = unit(i);
        if (o < 0 && u != null) o = u.owner;
        if (o >= 0) meet(who, o);
    }
    private void meet(int a, int b) {
        if (a == b || p[a].met[b]) return;
        p[a].met[b] = p[b].met[a] = true;
        tell(N_MEET, a, b);
    }

    // ---- Walking ------------------------------------------------------------------------------------------------------------------------------------

    /** Whether a soldier may ever stand there. */
    public boolean may(Unit u, int at) {
        Player q = p[u.owner];
        if (!q.seen[at]) return false;
        if (land[at] == WATER && !q.knows(BOATS)) return false;
        if (land[at] == HILL && !q.knows(MASONRY)) return false;
        int o = owner(at);
        return !(o >= 0 && o != u.owner && townAt(at) >= 0 && ((rule & PEACE) != 0 || !war(u.owner, o)));
    }

    /**
     * Steps left on every tile the soldier can reach (half steps, plus one), 0 where it cannot. Woods and hills end the walk; a road
     * takes half a step; on water everybody has two steps, three with sailing.
     */
    public int[] walk(Unit u) {
        int[] left = new int[w * h];
        if (u.moved || u.acted) return left;
        boolean afloat = land[u.at] == WATER;
        int steps = afloat ? p[u.owner].knows(SAILING) ? 3 : 2 : STEPS[u.kind] + (u.kind == RIDER && holds(u.owner, STABLE) ? 1 : 0);
        left[u.at] = steps * 2 + 1;
        boolean more = true;
        for (int round = 0; more && round < 14; round++) {
            more = false;
            for (int i = 0; i < left.length; i++) {
                if (left[i] < 2) continue;
                if (i != u.at && (land[i] == FOREST && !p[u.owner].knows(HUNTING) || land[i] == HILL) && !road[i]) continue;
                if (i != u.at && (land[i] == WATER) != afloat) continue;
                if (i != u.at && guarded(u, i)) continue;
                boolean from = onRoad(i, u.owner);
                for (int d = 0; d < 8; d++) {
                    int j = next(i, d);
                    if (j < 0 || !may(u, j)) continue;
                    Unit v = unit(j);
                    if (v != null && v != u && v.owner != u.owner) continue;
                    int l = left[i] - (from && onRoad(j, u.owner) ? 1 : 2);
                    if (l < 1) l = left[i] >= 2 ? 1 : 0;
                    if (l > left[j]) { left[j] = l; more = true; }
                }
            }
        }
        for (Unit v : units) if (v != u) left[v.at] = 0;
        left[u.at] = 0;
        return left;
    }
    private boolean onRoad(int i, int who) { int t = townAt(i); return road[i] && (owner(i) < 0 || owner(i) == who || friends(who, owner(i))) || t >= 0 && towns.get(t).owner == who; }
    /** Nobody walks past an enemy without stopping. */
    private boolean guarded(Unit u, int at) {
        for (int i = 0; i < units.size(); i++) { Unit v = units.get(i); if (v.owner != u.owner && far(v.at, at) == 1 && war(u.owner, v.owner) && land[v.at] != WATER) return true; }
        return false;
    }

    public boolean move(Unit u, int to) {
        int[] l = walk(u);
        if (l[to] == 0) return false;
        int from = u.at;
        u.at = to;
        u.moved = true;
        tell(N_MOVE, u.owner, u.id, from, to);
        arrive(u);
        return true;
    }
    private void arrive(Unit u) {
        int at = u.at;
        look(u.owner, at, land[at] == HILL ? 2 : 1);
        for (int o = 0; o < players; o++) if (o != u.owner && p[o].seen[at]) meet(o, u.owner);
        if (item[at] >= BALE) {
            int k = item[at];
            item[at] = NONE;
            tell(N_FIND, u.owner, at, k);
            if (k == BALE) p[u.owner].threads += 5;
            else if (k == FRIEND) { int j = free(at); if (j >= 0) add(u.owner, WALKER, j); }
            else know(u.owner, bestBook(u.owner));
        }
        int t = townAt(at);
        if (t >= 0 && towns.get(t).owner != u.owner) towns.get(t).taker = u.id;
        count();
    }
    /** An old book teaches the first pattern that is not yet known, cheapest first; the choice can be read off the page of patterns. */
    public int bestBook(int who) {
        for (int k = 0; k < LEARNINGS; k++) if (mayLearn(who, k) && p[who].learn[k] > 0) return k;
        int best = -1, most = -1;
        for (int k = 0; k < LEARNINGS; k++) if (mayLearn(who, k) && k < 12) {
            int n = 0;
            for (int i = 0; i < of.length; i++) if (owner(i) == who && work[i] == 0 && k < 6 && item[i] != 0 && pattern(item[i]) == k) n += 2;
            if (k == ROADS) n += 1;
            if (n > most) { most = n; best = k; }
        }
        return best < 0 ? firstOpen(who) : best;
    }
    private int firstOpen(int who) { for (int k = 0; k < LEARNINGS; k++) if (mayLearn(who, k)) return k; return 0; }

    // ---- Fighting -------------------------------------------------------------------------------------------------------------------------------------

    public boolean mayHit(Unit a, Unit b) {
        return (rule & PEACE) == 0 && !a.acted && a.owner != b.owner && p[a.owner].seen[b.at] && far(a.at, b.at) <= (land[a.at] == WATER ? 1 : REACH[a.kind]);
    }
    /** What shields the one who is hit: woods, hills and towns one heart, walls another; elephants push through all of it. */
    public int cover(int at, int by) {
        if (by == ELEPHANT) return 0;
        int t = townAt(at);
        if (t >= 0) return towns.get(t).wall ? 2 : 1;
        return land[at] == FOREST || land[at] == HILL ? 1 : 0;
    }
    /** Another soldier of the attacker's beside the target adds a heart. */
    public boolean helped(Unit a, Unit b, int from) {
        for (int i = 0; i < units.size(); i++) { Unit u = units.get(i); if (u.owner == a.owner && u != a && far(u.at, b.at) == 1) return true; }
        return false;
    }
    /** Hearts {b loses, a loses} if a strikes b from a tile. */
    public int[] clash(Unit a, Unit b, int from) {
        int hit = land[from] == WATER ? 1 : HIT[a.kind];
        int d = Math.max(1, hit + (helped(a, b, from) ? 1 : 0) - cover(b.at, a.kind));
        int back = 0;
        if (d < b.hearts && (far(from, b.at) == 1 || REACH[b.kind] >= far(from, b.at))) back = land[b.at] == WATER ? 1 : BACK[b.kind];
        return new int[]{Math.min(d, b.hearts), Math.min(back, a.hearts)};
    }

    public boolean strike(Unit a, Unit b) {
        if (!mayHit(a, b)) return false;
        int[] c = clash(a, b, a.at);
        boolean help = helped(a, b, a.at);
        a.moved = a.acted = true;
        if (!war(a.owner, b.owner)) {
            // Friends of the one who was struck think less of it too.
            for (int o = 0; o < players; o++) if (o != a.owner && o != b.owner && p[o].mood[b.owner] >= 1) mood(o, a.owner, -1, Y_STRUCK);
        }
        mood(b.owner, a.owner, -6, Y_STRUCK);
        mood(a.owner, b.owner, -6, Y_STRUCK);
        p[a.owner].struck[b.owner] = p[b.owner].struck[a.owner] = true;
        b.hearts -= c[0];
        a.hearts -= c[1];
        tell(N_HIT, a.id, b.id, c[0], c[1], a.at, b.at, help ? 1 : 0, cover(b.at, a.kind));
        int at = b.at;
        if (b.hearts <= 0) {
            gone(b, a.owner);
            // Whoever wins hand to hand steps forward, unless guarding a town or founding one.
            if (a.kind != ARCHER && far(a.at, at) == 1 && townAt(a.at) < 0 && item[a.at] != SPRING && may(a, at) && (land[at] == WATER) == (land[a.at] == WATER)) {
                int from = a.at;
                a.at = at;
                tell(N_MOVE, a.owner, a.id, from, at);
                arrive(a);
            }
        } else if (a.hearts <= 0) gone(a, b.owner);
        count();
        return true;
    }
    private void gone(Unit u, int by) {
        units.remove(u);
        p[by].beaten++;
        for (Town t : towns) if (t.taker == u.id) t.taker = -1;
        tell(N_GONE, u.owner, u.id, u.at, by);
    }

    // ---- Moods -------------------------------------------------------------------------------------------------------------------------------------------

    /** How a feels about b. */
    public void mood(int a, int b, int by, int why) {
        int o = p[a].mood[b], n = Math.max((rule & PEACE) != 0 ? -2 : -3, Math.min(3, o + by));
        if (n == o) return;
        p[a].mood[b] = n;
        p[a].why[b] = why;
        tell(N_MOOD, a, b, by, why, n);
    }
    public static final int GIFT = 3;
    /** Three threads as a present, once a turn. */
    public boolean give(int who, int to) {
        if (p[who].threads < GIFT || p[who].gave[to] || !p[who].met[to] || !p[to].alive) return false;
        p[who].threads -= GIFT;
        p[to].threads += GIFT;
        p[who].gave[to] = true;
        mood(to, who, war(who, to) ? 2 : 1, Y_GIFT);
        if (p[who].mood[to] < -1 && p[to].mood[who] >= -1) { mood(who, to, 2, Y_PEACE); }
        return true;
    }

    // ---- Turns -------------------------------------------------------------------------------------------------------------------------------------------------

    /** Roads, income, honours and stars, worked out afresh. */
    public void count() {
        int n = w * h;
        for (int who = 0; who < players; who++) {
            Player q = p[who];
            if (!q.alive) { q.stars = q.income = 0; continue; }
            int cap = capital(who);
            for (int o = 0; o < players; o++) q.trade[o] = false;
            q.joined = 0;
            boolean[] on = new boolean[n];
            for (Town t : towns) if (t.owner == who) t.joined = false;
            if (cap >= 0) {
                int[] line = new int[n];
                int a = 0, b = 0;
                line[b++] = towns.get(cap).at;
                on[line[0]] = true;
                while (a < b) {
                    int i = line[a++];
                    int t = townAt(i);
                    if (t >= 0) {
                        Town u = towns.get(t);
                        if (u.owner == who) { u.joined = true; q.joined++; }
                        else { q.trade[u.owner] = true; continue; }
                    }
                    for (int d = 0; d < 8; d++) {
                        int j = next(i, d);
                        if (j < 0 || on[j]) continue;
                        int s = townAt(j);
                        if (!road[j] && s < 0) continue;
                        if (s >= 0 && towns.get(s).owner != who && !friendly(who, towns.get(s).owner)) continue;
                        Unit v = unit(j);
                        if (v != null && v.owner != who && war(v.owner, who)) continue;
                        // Towns side by side are joined without a road.
                        on[j] = true;
                        line[b++] = j;
                    }
                }
            }
            q.roadTowns = q.joined;
        }
        for (int who = 0; who < players; who++) if (p[who].alive) p[who].income = income(who);
        honours();
        for (int who = 0; who < players; who++) if (p[who].alive) p[who].stars = stars(who);
    }
    private boolean friendly(int a, int b) { return p[a].mood[b] >= 0 && p[b].mood[a] >= 0 && p[a].alive && p[b].alive; }

    public int capital(int who) {
        int best = -1;
        for (int i = 0; i < towns.size(); i++) {
            Town t = towns.get(i);
            if (t.owner != who) continue;
            if (t.capital && t.first == who) return i;
            if (best < 0 || t.size > towns.get(best).size) best = i;
        }
        return best;
    }

    /** Threads one town gives each turn. */
    public int gives(int town) {
        Town t = towns.get(town);
        Unit u = unit(t.at);
        if (u != null && u.owner != t.owner) return 0;
        int cap = capital(t.owner), n = 1 + (t.size >= 3 ? 1 : 0) + (t.size >= 5 ? 1 : 0) + (t.shop ? 1 : 0) + (town == cap ? 3 : 0);
        if (town != cap && t.joined) n += 1 + (holds(t.owner, INN) ? 1 : 0);
        for (int i = 0; i < of.length; i++) if (of[i] == town && work[i] == BAZAAR) n += market(t.owner);
        return n;
    }
    public int income(int who) {
        int n = extra[who] + (holds(who, LOOM) ? 3 : 0);
        for (int i = 0; i < towns.size(); i++) if (towns.get(i).owner == who) n += gives(i);
        for (int o = 0; o < players; o++) if (o != who && p[who].trade[o]) n += 2;
        return n;
    }

    public int honourCount(int who, int k) {
        Player q = p[who];
        if (!q.alive) return 0;
        return k == H_ROAD ? q.joined : k == H_BOOK ? Integer.bitCount(q.known) : k == H_EYE ? q.seenCount : q.beaten;
    }
    public int honourLeast(int k) { return k == H_EYE ? w * h / 2 : HONOUR_LEAST[k]; }
    private void honours() {
        for (int k = 0; k < HONOURS; k++) {
            int held = honour[k], best = held >= 0 && p[held].alive && honourCount(held, k) >= honourLeast(k) ? held : -1;
            for (int who = 0; who < players; who++) if (honourCount(who, k) >= honourLeast(k) && (best < 0 || honourCount(who, k) > honourCount(best, k))) best = who;
            if (best != held) { honour[k] = best; tell(N_HONOUR, best, k, held); }
        }
    }

    public int wonderStars() { return (rule & RACE) != 0 ? 5 : WONDER_STARS; }
    /** Every star can be found on the carpet. */
    public int stars(int who) {
        int n = 0;
        for (Town t : towns) if (t.owner == who) n += t.size + t.stars + (t.garden ? 2 : 0);
        for (int i = 0; i < 3; i++) if (wonderBy[i] == who) n += wonderStars();
        for (int k = 0; k < HONOURS; k++) if (honour[k] == who) n += HONOUR_STARS;
        return n;
    }

    /** Ends a player's turn; the next living one begins. */
    public void end() {
        int who = now;
        for (Unit u : units) if (u.owner == who && !u.moved && !u.acted && u.hearts < u.most() && land[u.at] != WATER)
            if (owner(u.at) == who || owner(u.at) >= 0 && friends(who, owner(u.at))) u.hearts = Math.min(u.most(), u.hearts + (townAt(u.at) >= 0 ? 2 : 1));
        do {
            now++;
            if (now >= players) { now = 0; round(); if (winner >= 0) return; }
        } while (!p[now].alive);
        begin();
    }

    private void begin() {
        int who = now;
        Player q = p[who];
        for (Unit u : units) if (u.owner == who) u.moved = u.acted = false;
        // A town whose enemy guest has stayed a whole round changes hands.
        for (int i = 0; i < towns.size(); i++) {
            Town t = towns.get(i);
            if (t.owner == who) { t.fed = false; continue; }
            Unit u = unit(t.at);
            if (u != null && u.owner == who && t.taker == u.id) capture(i, who);
        }
        for (int o = 0; o < players; o++) { q.gave[o] = false; if (o != who && p[o].alive) feelings(who, o); }
        // Towns with walls throw stones at enemies who stand beside them.
        for (Town t : towns) if (t.owner == who && t.wall) for (int k = units.size() - 1; k >= 0; k--) {
            Unit u = units.get(k);
            if (u.owner == who || far(u.at, t.at) != 1 || !war(who, u.owner)) continue;
            u.hearts--;
            tell(N_STONE, who, t.at, u.id, u.at);
            if (u.hearts <= 0) gone(u, who);
        }
        count();
        int in = income(who);
        q.threads += in;
        tell(N_THREADS, who, -1, in);
    }

    private void capture(int i, int who) {
        Town t = towns.get(i);
        int old = t.owner;
        t.owner = who;
        t.taker = -1;
        t.shop = t.wall = false;
        // It suffers for it.
        t.size = Math.max(1, t.size - 2);
        t.food = 0;
        t.stars = 0;
        t.fed = true;
        plan[t.at] = done[t.at] = 0;
        for (int k = 0; k < of.length; k++) if (of[k] == i) {
            look(who, k, 0);
            plan[k] = done[k] = 0;
            for (int s = 0; s < 3; s++) if (wonderAt[s] == k) wonderBy[s] = who;
        }
        tell(N_TAKEN, who, i, old);
        deed(N_TAKEN, turn, who, i, old);
        for (int o = 0; o < players; o++) if (o != who && o != old && p[o].alive) mood(o, who, -1, Y_STRUCK);
        if (count(old) == 0) {
            p[old].alive = false;
            for (int k = units.size() - 1; k >= 0; k--) if (units.get(k).owner == old) { tell(N_GONE, old, units.get(k).id, units.get(k).at, who); units.remove(k); }
            tell(N_OUT, old, who);
            deed(N_OUT, turn, old, who);
        }
    }

    /** Once a turn: how this player comes to feel about another. */
    private void feelings(int who, int o) {
        Player q = p[who];
        if (!q.met[o]) return;
        boolean struck = q.struck[o];
        q.struck[o] = false;
        if (q.mood[o] <= -3) { if (!struck && turn % 5 == 0 && (rule & FEUD) == 0) mood(who, o, 1, Y_TIME); return; }
        boolean guest = false;
        for (Unit u : units) if (u.owner == o && owner(u.at) == who) guest = true;
        if (guest && !friends(who, o)) mood(who, o, -1, Y_LAND);
        else if (q.trade[o] && q.mood[o] < 3) { if (turn % 2 == 0) mood(who, o, 1, Y_ROAD); }
        else if (p[o].stars >= goal * 2 / 3 && p[o].stars > q.stars + 4 && turn % 3 == 0 && q.mood[o] > -2) mood(who, o, -1, Y_AHEAD);
        else if (q.mood[o] < 0 && turn % 3 == 0 && (rule & FEUD) == 0) mood(who, o, 1, Y_TIME);
    }

    private void round() {
        count();
        int[] s = new int[players];
        int best = 0, alive = 0, tie = 0;
        for (int i = 0; i < players; i++) {
            s[i] = p[i].stars;
            if (p[i].alive) alive++;
            if (s[i] > s[best]) best = i;
        }
        story.add(s);
        tell(N_ROUND, turn);
        for (int i = 0; i < players; i++) if (i != best && s[i] == s[best]) tie++;
        if (alive == 1) { for (int i = 0; i < players; i++) if (p[i].alive) winner = i; }
        else if (!p[0].alive && human) winner = best;
        else if (turn >= last()) winner = tie > 0 ? tied(s, s[best]) : best;
        else if (s[best] >= goal && stop == 0) { stop = turn + 1; tell(N_LAST, best); }
        if (winner >= 0) tell(N_END, winner);
        else turn++;
    }
    /** Level on stars: the one who gathers more threads each turn. */
    private int tied(int[] s, int top) { int b = -1; for (int i = 0; i < players; i++) if (s[i] == top && (b < 0 || p[i].income > p[b].income)) b = i; return b; }

    /** Called once when the world is ready. */
    public void start() {
        for (int i = 0; i < players; i++) { p[i].threads = 0; }
        for (int i = 0; i < players; i++) p[i].known |= 1 << KNOWS[p[i].people];
        if ((rule & FEUD) != 0) for (int i = 1; i < players; i++) { p[0].mood[i] = p[i].mood[0] = -3; p[0].why[i] = p[i].why[0] = Y_OLD; }
        if ((rule & ALLIES) != 0) for (int i = 1; i < players; i++) for (int j = 1; j < players; j++) if (i != j) { p[i].mood[j] = 3; p[i].met[j] = true; }
        if ((rule & HEADSTART) != 0) for (int i = 1; i < players; i++) { int best = -1; for (int k = 0; k < item.length; k++) if (item[k] == SPRING && (best < 0 || far(k, towns.get(i).at) < far(best, towns.get(i).at))) best = k; if (best >= 0) found(i, best, false); }
        deeds.clear();
        count();
        p[0].threads = income(0);
        for (int i = 1; i < players; i++) p[i].threads = 1;
    }
}
