package rule.sim;

import static rule.sim.Rules.*;
import java.util.ArrayList;

/**
 * The whole state of one game and all its rules. Nothing is random once the world is drawn, and the same rules hold for everybody.
 * A tile is y * w + x; a player is 0 (the person) to players - 1. Two more sides follow: the moths and the small folk.
 */
public final class World {
    public static final class Town {
        public int at, owner, size = 1, food, name, craft, stars, first, shop;
        public boolean capital, wall, joined, fed, held;
        /** Soldier who has come to take it. */
        public int taker = -1, siege, mend;
        /** What it brings every turn, worked out by count(). */
        public int gFood, gThreads, gIdeas, works;
        Town copy() {
            Town t = new Town();
            t.at = at; t.owner = owner; t.size = size; t.food = food; t.name = name; t.craft = craft; t.stars = stars; t.first = first; t.shop = shop;
            t.capital = capital; t.wall = wall; t.joined = joined; t.fed = fed; t.held = held; t.taker = taker; t.siege = siege; t.mend = mend;
            t.gFood = gFood; t.gThreads = gThreads; t.gIdeas = gIdeas; t.works = works;
            return t;
        }
        /** How many works it can look after. */
        public int hands() { return size + 1; }
    }

    public static final class Unit {
        public int kind, owner, at, hearts, id, extra, wins;
        public boolean moved, acted;
        /** Where it is walking on its own (-1 nowhere), and whether it looks around by itself (2) or rests until told otherwise (1). */
        public int goal = -1, duty;
        Unit copy() {
            Unit u = new Unit();
            u.kind = kind; u.owner = owner; u.at = at; u.hearts = hearts; u.id = id; u.extra = extra; u.wins = wins; u.moved = moved; u.acted = acted; u.goal = goal; u.duty = duty;
            return u;
        }
        public int most() { return HEARTS[kind] + extra; }
        public boolean braided() { return wins >= 3; }
        public boolean afloat() { return kind == SHIP || kind == WARSHIP; }
    }

    /** One of the small peoples: they live in one hut and become friends of whoever grants their wish first. */
    public static final class Folk {
        public int at, unit, wish, arg, brings, friend = -1, name;
        Folk copy() { Folk f = new Folk(); f.at = at; f.unit = unit; f.wish = wish; f.arg = arg; f.brings = brings; f.friend = friend; f.name = name; return f; }
    }

    public static final class Player {
        public int people, threads, beaten, beatenBefore, stars, income, food, ideas, seenCount, joined, study = -1, loose, prize, folk, beastMade, extra, festivals;
        public long known;
        public int[] learn = new int[LEARNINGS];
        /** Towards each other player: -3 at war to 3 close friends; what last changed it; and until which turn an offer has been refused. */
        public int[] mood, why, asked, since;
        public boolean[] seen, trade, gave, met, struck, ally;
        /** The dye lent by another people, or -1. */
        public int[] swap;
        /** Dyes at hand, and those of one's own. */
        public boolean[] dye = new boolean[DYES], own = new boolean[DYES];
        public boolean[] way = new boolean[WAYS];
        public boolean alive = true;
        /** Gifts waiting: town, size reached. Ages waiting for a way. Offers of others: from, kind, a, b. */
        public ArrayList<int[]> gifts = new ArrayList<int[]>(), offers = new ArrayList<int[]>();
        public ArrayList<Integer> ages = new ArrayList<Integer>();
        Player(int sides, int n) { mood = new int[sides]; why = new int[sides]; asked = new int[sides]; since = new int[sides]; swap = new int[sides]; seen = new boolean[n]; trade = new boolean[sides]; gave = new boolean[sides]; met = new boolean[sides]; struck = new boolean[sides]; ally = new boolean[sides]; java.util.Arrays.fill(swap, -1); }
        Player copy() {
            Player p = new Player(mood.length, 0);
            p.people = people; p.threads = threads; p.beaten = beaten; p.beatenBefore = beatenBefore; p.stars = stars; p.income = income; p.food = food; p.ideas = ideas; p.seenCount = seenCount; p.joined = joined;
            p.study = study; p.loose = loose; p.prize = prize; p.folk = folk; p.beastMade = beastMade; p.extra = extra; p.festivals = festivals; p.known = known; p.alive = alive;
            p.learn = learn.clone(); p.mood = mood.clone(); p.why = why.clone(); p.asked = asked.clone(); p.since = since.clone(); p.seen = seen.clone(); p.trade = trade.clone(); p.gave = gave.clone(); p.met = met.clone(); p.struck = struck.clone(); p.ally = ally.clone();
            p.swap = swap.clone(); p.dye = dye.clone(); p.own = own.clone(); p.way = way.clone();
            for (int[] g : gifts) p.gifts.add(g.clone());
            for (int[] g : offers) p.offers.add(g.clone());
            p.ages.addAll(ages);
            return p;
        }
        public boolean knows(int k) { return k < 0 || (known >> k & 1) != 0; }
        public int inventions() { return Long.bitCount(known); }
        /** Lines followed past their third invention. */
        public int lines() { int n = 0; for (int l = 0; l < 6; l++) if (knows(l * 6 + 3)) n++; return n; }
        public int age() { int a = 0, n = inventions(); while (a < 3 && n >= AGE[a + 1]) a++; return a; }
        public int dyes() { int n = 0; for (boolean b : dye) if (b) n++; return n; }
    }

    // Why a mood changed.
    public static final int Y_ROAD = 1, Y_GIFT = 2, Y_LAND = 3, Y_STRUCK = 4, Y_AHEAD = 5, Y_TOWN = 6, Y_TIME = 7, Y_PEACE = 8, Y_OLD = 9, Y_SWAP = 10, Y_FOLK = 11, Y_REFUSED = 12, Y_ENEMY = 13;

    public final int w, h, players, wild, small, sides;
    public int turn = 1, rows, goal, now, winner = -1, nextUnit;
    /** Once somebody has reached the goal, everybody has one turn more: the number of that last turn, or 0. */
    public int stop;
    public int last() { return stop > 0 ? stop : rows; }
    /** The wonders of this world, who has woven each (-1 nobody) and where. */
    public int[] wonders = new int[0], wonderBy = new int[0], wonderAt = new int[0];
    public int[] honour = new int[HONOURS];
    /** What each fair asks for. */
    public int[] fairs = new int[0];
    public byte[] land, item, work, plan, planBy;
    public short[] done;
    public boolean[] road, rich;
    /** Works brought to the highest skill, in the cities of the last two ages. */
    public boolean[] grand;
    /** The town a tile belongs to, or -1. */
    public short[] of;
    private final short[] townOn;
    private Unit[] on;
    public ArrayList<Town> towns = new ArrayList<Town>();
    public ArrayList<Unit> units = new ArrayList<Unit>();
    public ArrayList<Folk> folk = new ArrayList<Folk>();
    public Player[] p;
    /** Stars of everybody at the end of each round. */
    public ArrayList<int[]> story = new ArrayList<int[]>(), deeds = new ArrayList<int[]>();
    public boolean human;
    public int rule;
    /** How long growing and inventing take, in hundredths: long games go slower. */
    public int pace = 100;
    public boolean rules(int r) { return (rule & r) != 0; }
    /** What has just happened, for whoever draws it: {kind, ...}. Null when nobody is watching. */
    public ArrayList<int[]> news;

    // News kinds; deeds use the same.
    public static final int N_WEAVE = 1, N_DONE = 2, N_LEARNED = 3, N_MOVE = 4, N_HIT = 5, N_GONE = 6, N_FOUND = 7, N_GROW = 8, N_TAKEN = 9, N_SEEN = 10, N_THREADS = 11, N_FIND = 12, N_MOOD = 13, N_HONOUR = 14, N_WONDER = 15,
        N_NEW = 16, N_END = 17, N_OUT = 18, N_LOST = 19, N_EATEN = 20, N_FAIR = 21, N_FREE = 22, N_ROUND = 23, N_MEET = 24, N_STONE = 25, N_LAST = 26, N_AGE = 27, N_FOLK = 28, N_OFFER = 29, N_DEAL = 30, N_BRAID = 31, N_DYE = 32, N_PUSH = 33, N_OPEN = 34, N_SWARM = 35, N_TRAIN = 36;

    void tell(int... n) { if (news != null) news.add(n); }
    private void deed(int... n) { deeds.add(n); }

    public World(int w, int h, int players) {
        this.w = w; this.h = h; this.players = players; wild = players; small = players + 1; sides = players + 2;
        int n = w * h;
        land = new byte[n]; item = new byte[n]; work = new byte[n]; plan = new byte[n]; done = new short[n]; rich = new boolean[n]; grand = new boolean[n]; planBy = new byte[n];
        of = new short[n]; townOn = new short[n]; road = new boolean[n]; on = new Unit[n];
        java.util.Arrays.fill(of, (short) -1);
        java.util.Arrays.fill(townOn, (short) -1);
        java.util.Arrays.fill(honour, -1);
        p = new Player[sides];
        for (int i = 0; i < sides; i++) p[i] = new Player(sides, n);
        p[wild].alive = p[small].alive = false;
    }

    public World copy() {
        World o = new World(w, h, players);
        o.turn = turn; o.rows = rows; o.goal = goal; o.now = now; o.winner = winner; o.nextUnit = nextUnit; o.stop = stop;
        o.wonders = wonders.clone(); o.wonderBy = wonderBy.clone(); o.wonderAt = wonderAt.clone(); o.honour = honour.clone(); o.fairs = fairs.clone();
        o.land = land.clone(); o.item = item.clone(); o.work = work.clone(); o.plan = plan.clone(); o.done = done.clone(); o.planBy = planBy.clone(); o.road = road.clone(); o.rich = rich.clone(); o.grand = grand.clone(); o.of = of.clone();
        System.arraycopy(townOn, 0, o.townOn, 0, townOn.length);
        for (Town t : towns) o.towns.add(t.copy());
        for (Unit u : units) { Unit v = u.copy(); o.units.add(v); o.on[v.at] = v; }
        for (Folk f : folk) o.folk.add(f.copy());
        for (int i = 0; i < sides; i++) o.p[i] = p[i].copy();
        o.human = human; o.rule = rule; o.pace = pace;
        o.story.addAll(story);
        o.deeds.addAll(deeds);
        return o;
    }
    /** After reading a saved game: who stands where, and what everything brings. */
    void settle() {
        java.util.Arrays.fill(on, null);
        java.util.Arrays.fill(townOn, (short) -1);
        for (Unit u : units) on[u.at] = u;
        for (int i = 0; i < towns.size(); i++) townOn[towns.get(i).at] = (short) i;
        ArrayList<int[]> keep = news;
        news = null;
        count();
        news = keep;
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

    public boolean wet(int i) { return land[i] == WATER || land[i] == DEEP; }
    public Unit unit(int at) { return on[at]; }
    public Unit byId(int id) { for (int i = 0; i < units.size(); i++) if (units.get(i).id == id) return units.get(i); return null; }
    public int townAt(int at) { return townOn[at]; }
    public int owner(int at) { return of[at] < 0 ? -1 : towns.get(of[at]).owner; }
    public int count(int who) { int n = 0; for (int i = 0; i < towns.size(); i++) if (towns.get(i).owner == who) n++; return n; }
    public int army(int who) { int n = 0; for (int i = 0; i < units.size(); i++) if (units.get(i).owner == who && units.get(i).kind != FOUNDER && units.get(i).kind != SCOUT) n++; return n; }
    /** Each town feeds a soldier, larger ones more; the first two are free. Scouts and founders feed themselves. */
    public int room(int who) { int n = 5; for (int i = 0; i < towns.size(); i++) { Town t = towns.get(i); if (t.owner == who) n += 1 + t.size / 3 + (t.craft == C_ARMS ? 2 : 0); } return n; }
    public boolean real(int who) { return who >= 0 && who < players; }
    public boolean war(int a, int b) {
        if (a == b) return false;
        if (a == wild || b == wild) return true;
        if (a == small || b == small) return false;
        return p[a].mood[b] <= -3 || p[b].mood[a] <= -3;
    }
    public boolean friends(int a, int b) { return real(a) && real(b) && p[a].mood[b] >= 1 && p[b].mood[a] >= 1; }
    public Folk folkAt(int at) { for (Folk f : folk) if (f.at == at) return f; return null; }
    public Folk folkOf(int unit) { for (Folk f : folk) if (f.unit == unit) return f; return null; }
    public boolean holds(int who, int wonder) { for (int i = 0; i < wonders.length; i++) if (wonders[i] == wonder && wonderBy[i] == who) return true; return false; }
    private int slot(int wonder) { for (int i = 0; i < wonders.length; i++) if (wonders[i] == wonder) return i; return -1; }
    /** Whether a town has this kind of thing already. */
    public boolean has(int town, int kind) { int a = towns.get(town).at; for (int y = Math.max(0, a / w - 3); y <= Math.min(h - 1, a / w + 3); y++) for (int x = Math.max(0, a % w - 3); x <= Math.min(w - 1, a % w + 3); x++) { int i = y * w + x; if (of[i] == town && work[i] == kind) return true; } return false; }
    public boolean beside(int at, int kindOfLand) { for (int d = 0; d < 8; d++) { int j = next(at, d); if (j >= 0 && land[j] == kindOfLand) return true; } return false; }
    public boolean shore(int at) { return !wet(at) && beside(at, WATER); }

    // ---- Weaving -----------------------------------------------------------------------------------------------------------------

    /** Threads the whole thing takes. */
    public int cost(int who, int at, int kind) {
        Player q = p[who];
        if (kind >= UNIT) {
            int k = kind - UNIT, c = COST[k];
            if (k == FOUNDER) { int n = Math.max(0, count(who) - 1); return c + 2 * n * (n + 1); }
            if (k == SCOUT) return c;
            if (q.people == WOLF) c--;
            if (q.way[W_ARM]) c -= 2;
            if (holds(who, STABLE)) c--;
            if (at >= 0 && townAt(at) >= 0 && has(townAt(at), SMITHY)) c -= 2;
            if (at >= 0 && townAt(at) >= 0 && towns.get(townAt(at)).craft == C_ARMS) c -= 2;
            return Math.max(3, c);
        }
        if (kind >= WONDER) { int c = WONDER_COST[kind - WONDER], off = (q.knows(MASONS) ? 20 : 0) + (q.way[W_WORK] ? 25 : 0) + (q.dye[BROWN] ? 10 : 0); return c * (100 - off) / 100; }
        if (kind == FESTIVAL) return 40 + 8 * q.festivals;
        if (kind == RICH) {
            int n = 0;
            boolean top = at >= 0 && rich[at];
            if (at >= 0 && of[at] >= 0) for (int i = 0; i < of.length; i++) if (of[i] == of[at] && (top ? grand[i] : rich[i])) n++;
            boolean mill = at >= 0 && work[at] >= MILL;
            return (top ? (mill ? 60 : 44) + 6 * n : (mill ? 24 : 15) + 3 * n) - (q.dye[BROWN] ? 1 : 0);
        }
        int c = WORK_COST[kind];
        if (kind == ROAD) return c;
        // Every further work in a town takes 2 threads more.
        if (kind < WORKS && kind != FORT && at >= 0 && of[at] >= 0) c += 2 * Math.max(0, towns.get(of[at]).works - (counts(plan[at]) && planBy[at] == who ? 1 : 0));
        if (q.dye[BROWN]) c--;
        if (q.people == PEACOCK && (kind == GARDEN || kind == THEATRE)) c = c * 3 / 4;
        return Math.max(2, c);
    }

    /** What a work here would bring its town every turn: food, threads, ideas. */
    public int[] brings(int who, int at, int kind) {
        Player q = p[who];
        int[] b = BRINGS[kind].clone();
        switch (kind) {
            case PLOT: if (q.knows(WATERING)) b[0]++; break;
            case FIELD: if (q.knows(WATERING) && (beside(at, WATER) || beside(at, DEEP))) b[0]++; break;
            case PASTURE: if (q.people == RAM) b[0]++; break;
            case NETS: if (q.people == TURTLE) b[0]++; if (q.knows(COMPASS)) b[0]++; break;
            case LODGE: if (q.knows(AMBUSH)) b[0]++; if (q.knows(FORESTERS)) b[1] += 2; break;
            case MILL: b[0] += around(at, who, FIELD) + around(at, who, PLOT); break;
            case SPINNERY: b[1] += 2 * around(at, who, PASTURE); break;
            case SAWMILL: for (int d = 0; d < 8; d++) { int j = next(at, d); if (j >= 0 && land[j] == FOREST && owner(j) == who) b[1]++; } break;
            case SMITHY: b[1] += 2 * around(at, who, QUARRY); break;
            case MARKET: { int n = 0; for (int d = 0; d < 8; d++) { int j = next(at, d); if (j >= 0 && work[j] != 0 && owner(j) == who) n++; } b[1] += n / 2; break; }
            case SCHOOL: if (q.knows(ACADEMY)) b[2] += 3; break;
            case HARBOUR: if (q.knows(FAR_TRADE)) { b[1] += 3; b[2] += 2; } if (holds(who, LIGHTHOUSE)) b[1] += 2; if (q.people == TURTLE) b[1]++; break;
            default:
        }
        if (rich[at] && work[at] == kind) for (int i = 0; i < 3; i++) b[i] += MORE[kind][i] * (grand[at] ? 3 : 1);
        return b;
    }
    private int around(int at, int who, int kind) { int n = 0; for (int d = 0; d < 8; d++) { int j = next(at, d); if (j >= 0 && work[j] == kind && owner(j) == who) n += grand[j] ? 3 : rich[j] ? 2 : 1; } return n; }
    /** The work that uses a good thing, or 0. */
    public static int workOf(int item) { return item >= DYE ? DYEWORKS : item > 0 && item < WORK_OF.length ? WORK_OF[item] : 0; }

    public boolean mayWonder(int who, int wonder) { return p[who].knows(WONDER_NEEDS[wonder]); }

    /** The size a town needs for this. */
    public static int sizeFor(int kind) { return kind == THEATRE ? 5 : kind == MONUMENT || kind == FESTIVAL ? CITY : 1; }
    /** Whether a player may weave this here now (threads aside). */
    public boolean may(int who, int at, int kind) {
        if (at < 0 || !p[who].seen[at]) return false;
        Player q = p[who];
        if (kind == ROAD) {
            if (!q.knows(ROADS) || road[at] || wet(at) || townAt(at) >= 0 || land[at] == HILL && !q.knows(STONEWORK)) return false;
            int o = owner(at);
            if (o >= 0 && o != who && !friends(who, o)) return false;
            Unit u = unit(at);
            if (u != null && u.owner != who && inTheWay(who, u)) return false;
            for (int d = 0; d < 8; d++) { int j = next(at, d); if (j >= 0 && (road[j] || townAt(j) >= 0 && towns.get(townAt(j)).owner == who)) return true; }
            return false;
        }
        if (plan[at] != 0 && plan[at] != kind && done[at] > 0 && planBy[at] == who) return false;
        if (kind == FORT && owner(at) < 0) {
            if (!q.knows(FORTS) || land[at] != GRASS && land[at] != SAND || item[at] != NONE || work[at] != 0) return false;
            Unit u = unit(at);
            return u != null && u.owner == who;
        }
        if (owner(at) != who) return false;
        Unit u = unit(at);
        if (u != null && u.owner != who && (kind >= UNIT || inTheWay(who, u))) return false;
        int t = townAt(at);
        if (kind >= UNIT) {
            int k = kind - UNIT;
            if (t < 0 || towns.get(t).fed || k >= BEAST || !q.knows(NEEDS[k])) return false;
            if (k == SHIP || k == WARSHIP) return army(who) < room(who) && dock(at) >= 0;
            return u == null && (k == FOUNDER || k == SCOUT || army(who) < room(who)) && !(k == FOUNDER && (towns.get(t).size < 2 || rules(FEW) && count(who) >= 3));
        }
        if (kind == FEAST) return t >= 0 && q.knows(FEASTS) && !towns.get(t).held && towns.get(t).size < MOST;
        if (kind == FESTIVAL) return t >= 0 && q.age() > 1 && !towns.get(t).held && towns.get(t).size >= CITY;
        if (kind == WALL) return t >= 0 && q.knows(SHIELDS) && !towns.get(t).wall;
        if (kind == RICH) return t < 0 && work[at] > 0 && work[at] < WORKS && MORE[work[at]] != null && !grand[at] && (rich[at] ? q.age() > 1 && towns.get(of[at]).size >= CITY : q.age() > 0);
        if (kind == TOWN || t >= 0 || work[at] != 0) return false;
        if (kind < WORKS) {
            if (!q.knows(WORK_NEEDS[kind])) return false;
            if (towns.get(of[at]).works >= towns.get(of[at]).hands() && plan[at] != kind && kind != FORT && kind != GARDEN && kind != THEATRE && kind != MONUMENT) return false;
            if (kind <= DYEWORKS) return workOf(item[at]) == kind;
            if (item[at] != NONE) return false;
            if (single(kind) && has(of[at], kind)) return false;
            if (towns.get(of[at]).size < sizeFor(kind)) return false;
            if (kind == HARBOUR) return land[at] != HILL && shore(at);
            if (kind == PLOT) return land[at] == GRASS;
            return land[at] == GRASS || land[at] == SAND || kind == SAWMILL && land[at] == FOREST;
        }
        if (kind >= WONDER) {
            int s = slot(kind - WONDER);
            if (s >= 0) for (int i = 0; i < plan.length; i++) if (i != at && plan[i] == kind && planBy[i] == who) return false;
            return s >= 0 && wonderBy[s] < 0 && turn >= wonderFrom(s) && !wet(at) && land[at] != HILL && item[at] == NONE && mayWonder(who, kind - WONDER);
        }
        return false;
    }
    /** Somebody else's figure keeps the weavers away, unless it is a guest in peace. */
    private boolean inTheWay(int who, Unit u) { return !real(u.owner) || war(who, u.owner); }
    /** The turn from which a wonder of this world can be begun: two at once, then one after the other. */
    public int wonderFrom(int slot) { return slot < 2 ? 1 : 1 + (slot - 1) * rows / 9; }
    /** The water beside a town where a ship can be launched. */
    public int dock(int at) { for (int d = 0; d < 8; d++) { int j = next(at, d); if (j >= 0 && land[j] == WATER && on[j] == null) return j; } return -1; }

    /** Whose threads are in an unfinished picture. */
    public int planOwner(int at) { return plan[at] == 0 ? -1 : planBy[at]; }

    /** Puts in as many threads as there are, or as are missing. Returns how many went in. */
    public int weave(int who, int at, int kind) { return weave(who, at, kind, 999); }
    public int weave(int who, int at, int kind, int most) {
        Player q = p[who];
        if (q.threads < 1 || !may(who, at, kind)) return 0;
        int all = cost(who, at, kind);
        if (kind == ROAD) {
            if (q.threads < all) return 0;
            q.threads -= all;
            road[at] = true;
            tell(N_DONE, who, at, ROAD);
            count();
            return all;
        }
        if (plan[at] != kind || planBy[at] != who) {
            if (plan[at] != 0 && planBy[at] == who) q.threads += done[at];
            begun(at, -1);
            plan[at] = (byte) kind;
            done[at] = 0;
            planBy[at] = (byte) who;
            begun(at, 1);
        }
        int n = Math.min(most, Math.min(q.threads, all - done[at]));
        if (n < 0) n = 0;
        q.threads -= n;
        done[at] += n;
        tell(N_WEAVE, who, at, kind, done[at], n);
        if (done[at] >= all) finish(who, at, kind);
        return Math.max(1, n);
    }

    /** Tiles still without a road on the shortest way from a town to the first town, beginning there; empty when nothing is missing or no way is open. */
    public ArrayList<Integer> way(int who, int town) {
        ArrayList<Integer> l = new ArrayList<Integer>();
        int cap = capital(who), n = w * h;
        if (cap < 0 || !p[who].knows(ROADS) || towns.get(town).owner != who) return l;
        boolean[] in = network(who);
        int goal = towns.get(town).at;
        if (in[goal]) return l;
        int[] d = new int[n], from = new int[n], line = new int[n * 8];
        int a = 0, b = 0;
        for (int i = 0; i < n; i++) { d[i] = 999; from[i] = -1; if (in[i]) { d[i] = 0; line[b++] = i; } }
        while (a < b) {
            int i = line[a++];
            for (int k = 0; k < 8; k++) {
                int j = next(i, k);
                if (j < 0) continue;
                int t = townAt(j), o = owner(j);
                Unit u = unit(j);
                boolean there = road[j] || t >= 0 && towns.get(t).owner == who;
                if (!there && (t >= 0 || !p[who].seen[j] || wet(j) || land[j] == HILL && !p[who].knows(STONEWORK) || o >= 0 && o != who && !friends(who, o) || u != null && u.owner != who && inTheWay(who, u))) continue;
                int c = d[i] + (there ? 0 : 1);
                if (c < d[j] && b < line.length) { d[j] = c; from[j] = i; line[b++] = j; }
            }
        }
        if (d[goal] < 999) for (int i = goal; i >= 0 && d[i] > 0; i = from[i]) if (!road[i] && townAt(i) < 0) l.add(0, i);
        return l;
    }
    /** Weaves the road to a town, as far as the threads go. Returns the threads spent. */
    public int join(int who, int town) {
        int n = 0;
        for (int i : way(who, town)) { int c = weave(who, i, ROAD); if (c == 0) break; n += c; }
        return n;
    }

    /** Takes the threads of an unfinished picture back. */
    public boolean unpick(int who, int at) {
        if (plan[at] == 0 || planBy[at] != who) return false;
        p[who].threads += done[at];
        begun(at, -1);
        plan[at] = 0; done[at] = 0;
        return true;
    }
    /** An unfinished work counts among its town's works from the first thread, so that its price stays as it was told. */
    private void begun(int at, int by) { if (of[at] >= 0 && counts(plan[at]) && planBy[at] == owner(at)) towns.get(of[at]).works += by; }
    private static boolean counts(int k) { return k > 0 && k < WORKS && k != FORT && k != GARDEN && k != THEATRE && k != MONUMENT; }

    private void finish(int who, int at, int kind) {
        plan[at] = 0; done[at] = 0;
        if (kind >= UNIT) {
            int k = kind - UNIT, to = k == SHIP || k == WARSHIP ? dock(at) : at;
            if (to < 0) return;
            Town t = towns.get(townAt(at));
            Unit u = add(who, k, to);
            if (t.craft == C_ARMS && k != FOUNDER && k != SCOUT) { u.extra += 3; u.hearts += 3; }
            u.moved = u.acted = true;
            t.fed = true;
        } else if (kind == WALL) towns.get(townAt(at)).wall = true;
        else if (kind == RICH) { if (rich[at]) grand[at] = true; else rich[at] = true; }
        else if (kind == FESTIVAL) { Town t = towns.get(townAt(at)); t.held = true; t.stars += FESTIVAL_STARS; p[who].festivals++; }
        else if (kind == FEAST) { Town t = towns.get(townAt(at)); t.held = true; t.food += 14; }
        else {
            work[at] = (byte) kind;
            if (kind == FORT) look(who, at, 3);
        }
        tell(N_DONE, who, at, kind);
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
        for (int i = 0; i < plan.length; i++) if (plan[i] == WONDER + k) { int o = planBy[i]; p[o].threads += done[i]; tell(N_LOST, o, k, done[i]); plan[i] = 0; done[i] = 0; }
        if (k == GATE) for (Town t : towns) if (t.owner == who) t.wall = true;
        if (k == TOWER) for (int i = 0; i < w * h; i++) see(who, i);
        if (k == LIBRARY) { int b = bestStudy(who); if (b >= 0) know(who, b); }
        if (k == GIANT) beast(who, capital(who) < 0 ? at : towns.get(capital(who)).at);
        if (k == MASKS) for (int o = 0; o < players; o++) if (o != who && p[o].alive) mood(o, who, 2, Y_GIFT);
    }

    // ---- Learning ------------------------------------------------------------------------------------------------------------------------

    /** Ideas an invention takes: more with many towns, less when peoples one has met know it already. */
    public int learnCost(int who, int k) {
        int c = 100 + 12 * (count(who) - 1), off = 0;
        for (int o = 0; o < players; o++) if (o != who && p[who].met[o] && p[o].alive && p[o].knows(k)) off += 12;
        return Math.max(4, ideas(k) * c / 100 * pace / 100 * (100 - Math.min(36, off)) / 100);
    }
    public boolean mayLearn(int who, int k) { return k >= 0 && !p[who].knows(k) && p[who].knows(before(k)) && !closed(who, k); }
    /** Whether an invention lies in a line that this people has decided against. */
    public boolean closed(int who, int k) { return tier(k) >= 3 && !p[who].knows(k - tier(k) + 3) && p[who].lines() >= lines(who); }
    /** How many lines a people can follow to the end. */
    public int lines(int who) { return LINES + (p[who].people == CRANE ? 1 : 0); }
    /** What it costs to finish the invention in hand at once: two threads for every idea that is missing. */
    public int rushCost(int who) { Player q = p[who]; return q.study < 0 ? 0 : Math.max(2, 2 * (learnCost(who, q.study) - q.learn[q.study] - q.loose)); }
    public boolean rush(int who) {
        Player q = p[who];
        int n = rushCost(who);
        if (q.study < 0 || q.threads < n) return false;
        q.threads -= n;
        know(who, q.study);
        return true;
    }
    public void study(int who, int k) {
        if (!mayLearn(who, k)) return;
        Player q = p[who];
        q.study = k;
        flow(who, 0);
    }
    private void flow(int who, int n) {
        Player q = p[who];
        q.loose += n;
        if (q.study < 0) return;
        q.learn[q.study] += q.loose;
        q.loose = 0;
        int c = learnCost(who, q.study);
        if (q.learn[q.study] >= c) { q.loose = Math.min(q.learn[q.study] - c, 30); know(who, q.study); }
    }
    /** Turns until an invention is done at today's pace. */
    public int turnsTo(int who, int k) { int left = learnCost(who, k) - p[who].learn[k] - p[who].loose; return left <= 0 ? 1 : (left + Math.max(1, p[who].ideas) - 1) / Math.max(1, p[who].ideas); }
    private void know(int who, int k) {
        Player q = p[who];
        int before = q.age();
        q.known |= 1L << k;
        q.learn[k] = 0;
        if (q.study == k) q.study = -1;
        tell(N_LEARNED, who, k);
        deed(N_LEARNED, turn, who, k);
        if (q.age() > before) {
            q.ages.add(q.age());
            boolean first = true;
            for (int o = 0; o < players; o++) if (o != who && p[o].age() >= q.age()) first = false;
            if (first) q.prize += 2;
            tell(N_AGE, who, q.age(), first ? 1 : 0);
            deed(N_AGE, turn, who, q.age());
        }
        count();
    }
    /** An old book teaches the cheapest invention that brings the most to what lies around. */
    public int bestStudy(int who) {
        int best = -1, most = -1;
        for (int k = 0; k < LEARNINGS; k++) if (mayLearn(who, k)) { int v = 100 - ideas(k) + p[who].learn[k] + uses(who, k); if (v > most) { most = v; best = k; } }
        return best;
    }
    /** How much of what an invention opens lies in one's own land. */
    public int uses(int who, int k) {
        int n = 0;
        if (k == FARMING || k == HERDING || k == HUNTING || k == FISHING || k == STONEWORK) for (int i = 0; i < of.length; i++) if (of[i] >= 0 && item[i] != 0 && work[i] == 0 && owner(i) == who && WORK_NEEDS[workOf(item[i])] == k) n += 4;
        return n;
    }
    /** The way chosen for a new age: which = 0 to 2. */
    public void choose(int who, int which) {
        if (p[who].ages.isEmpty()) return;
        int a = p[who].ages.remove(0);
        p[who].way[(a - 1) * 3 + which] = true;
        if ((a - 1) * 3 + which == W_WALL) for (Town t : towns) if (t.owner == who) t.wall = true;
        if ((a - 1) * 3 + which == W_WILL) for (Unit u : units) if (u.owner == who) { u.extra += 4; u.hearts += 4; }
        count();
    }

    // ---- Towns ------------------------------------------------------------------------------------------------------------------------

    /** Whether a founder could settle here. */
    public boolean mayFound(int who, int at) {
        if (at < 0 || wet(at) || land[at] == HILL || of[at] >= 0 || item[at] >= DYE || rules(FEW) && count(who) >= 3) return false;
        for (int i = 0; i < towns.size(); i++) if (far(towns.get(i).at, at) < 3) return false;
        for (Folk f : folk) if (far(f.at, at) < 2) return false;
        return true;
    }
    public boolean settle(int who, Unit u) {
        if (u == null || u.owner != who || u.kind != FOUNDER || u.acted || !mayFound(who, u.at)) return false;
        int at = u.at;
        remove(u);
        tell(N_GONE, who, u.id, at, -1);
        found(who, at, false);
        count();
        return true;
    }

    public int found(int who, int at, boolean capital) {
        Town t = new Town();
        t.at = at; t.owner = who; t.capital = t.wall = capital; t.name = towns.size(); t.first = who;
        if (item[at] == SPRING) t.size = 2;
        if (p[who].way[W_WALL] || holds(who, GATE)) t.wall = true;
        towns.add(t);
        int me = towns.size() - 1;
        townOn[at] = (short) me;
        land[at] = GRASS;
        item[at] = NONE;
        road[at] = false;
        work[at] = plan[at] = 0; done[at] = 0;
        claim(me, 1);
        tell(N_FOUND, who, at, me);
        if (!capital) deed(N_FOUND, turn, who, me);
        for (int o = 0; o < players; o++) if (o != who && turn > 1 && !capital) for (Town u : towns) if (u.owner == o && far(u.at, at) <= 4 && far(u.at, at) < homely(who, at)) { mood(o, who, -1, Y_TOWN); break; }
        return me;
    }
    /** Steps to a player's nearest older town. */
    private int homely(int who, int at) { int n = 99; for (Town t : towns) if (t.owner == who && t.at != at) n = Math.min(n, far(t.at, at)); return n; }

    private void claim(int town, int r) {
        Town t = towns.get(town);
        for (int y = Math.max(0, y(t.at) - r); y <= Math.min(h - 1, y(t.at) + r); y++) for (int x = Math.max(0, x(t.at) - r); x <= Math.min(w - 1, x(t.at) + r); x++) {
            int i = y * w + x;
            // Corners of the largest circle stay free.
            if (r == 3 && Math.abs(x - x(t.at)) == 3 && Math.abs(y - y(t.at)) == 3) continue;
            if (of[i] < 0 && folkAt(i) == null) of[i] = (short) town;
        }
        look(t.owner, t.at, r + 1);
    }

    public int need(Town t) { Player q = p[t.owner]; return (11 + 8 * t.size + t.size * t.size / 3) * pace / 100 * (100 + 16 * (count(t.owner) - 1)) / 100 * (100 - (q.dye[GREEN] ? 15 : 0) - (q.way[W_BARN] && t.size > 4 ? 25 : 0)) / 100; }
    /** Turns until a town grows at today's pace. */
    public int turnsTo(Town t) { int left = need(t) - t.food; return left <= 0 ? 1 : (left + Math.max(1, t.gFood) - 1) / Math.max(1, t.gFood); }

    private void grow(int town) {
        Town t = towns.get(town);
        while (t.size < MOST && t.food >= need(t)) {
            t.food -= need(t);
            t.size++;
            tell(N_GROW, t.owner, town, t.size);
            if (t.size == 4) { claim(town, 2); deed(N_GROW, turn, t.owner, town); }
            if (t.size == 8) claim(town, 3);
            p[t.owner].gifts.add(new int[]{town, t.size});
        }
        if (t.size >= MOST) t.food = Math.min(t.food, need(t));
    }

    /** The gifts a town of this size chooses from. */
    public int[] gifts(int who, int size) {
        switch (size) {
            case 1: return new int[]{G_THREADS, G_SPEAR, G_IDEAS};
            case 2: return new int[]{G_THREADS, G_SPEAR};
            case 3: return new int[]{G_SHOP, G_WALL, G_IDEAS};
            case 4: return new int[]{G_TRADE, G_LEARN, G_ARMS};
            case 5: return p[who].beastMade == 0 ? new int[]{G_BEAST, G_STAR} : new int[]{G_THREADS, G_GUARD, G_IDEAS};
            case 6: return new int[]{G_FOUNDER, G_STAR, G_SHOP};
            case 7: return new int[]{G_THREADS, G_IDEAS, G_GUARD};
            case 8: return new int[]{G_FEAST, G_SHOP, G_FOOD};
            default: return new int[]{G_STAR, G_THREADS, G_IDEAS};
        }
    }
    public static int threadGift(int size) { return size == 1 ? 10 : 4 + size * size / 2; }
    public void take(int who, int gift) {
        int[] g = p[who].gifts.remove(0);
        Town t = towns.get(g[0]);
        if (t.owner != who) return;
        switch (gift) {
            case G_THREADS: { int n = threadGift(g[1]); p[who].threads += n; tell(N_THREADS, who, t.at, n); break; }
            case G_IDEAS: flow(who, 5 + 5 * g[1]); break;
            case G_WALL: t.wall = true; break;
            case G_SHOP: t.shop += 2; break;
            case G_FOOD: t.food += 6 + 2 * t.size; break;
            case G_STAR: t.stars += 2; break;
            case G_TRADE: t.craft = C_TRADE; break;
            case G_LEARN: t.craft = C_LEARN; break;
            case G_ARMS: t.craft = C_ARMS; break;
            case G_FEAST: t.stars += 3; break;
            case G_BEAST: beast(who, t.at); break;
            default: { int at = free(t.at); if (at < 0) break; Unit u = add(who, gift == G_SPEAR ? SPEAR : gift == G_FOUNDER ? FOUNDER : p[who].knows(SWORDS) ? SWORD : SHIELD, at); if (gift != G_FOUNDER) { u.wins = 3; u.extra += 4; u.hearts += 4; } }
        }
        tell(N_FREE, who, t.at, gift);
        count();
    }
    private void beast(int who, int near) {
        int at = free(near);
        if (at < 0) return;
        p[who].beastMade++;
        Unit u = add(who, BEAST, at);
        if (p[who].people == TURTLE) { u.extra += 8; u.hearts += 8; }
    }
    private int free(int at) {
        if (on[at] == null) return at;
        for (int r = 1; r < 4; r++) for (int y = Math.max(0, y(at) - r); y <= Math.min(h - 1, y(at) + r); y++) for (int x = Math.max(0, x(at) - r); x <= Math.min(w - 1, x(at) + r); x++) { int j = y * w + x; if (on[j] == null && !wet(j) && land[j] != HILL && townAt(j) < 0) return j; }
        return -1;
    }

    public Unit add(int who, int kind, int at) {
        Unit u = new Unit();
        u.owner = who; u.kind = kind; u.at = at; u.hearts = HEARTS[kind]; u.id = nextUnit++;
        if (real(who) && p[who].way[W_WILL] && kind != FOUNDER && kind != SCOUT) { u.extra += 4; u.hearts += 4; }
        units.add(u);
        on[at] = u;
        tell(N_NEW, who, u.id, at);
        look(who, at, sight(u, at));
        return u;
    }
    private void remove(Unit u) { units.remove(u); if (on[u.at] == u) on[u.at] = null; for (Town t : towns) if (t.taker == u.id) t.taker = -1; }
    private void place(Unit u, int at) { if (on[u.at] == u) on[u.at] = null; u.at = at; on[at] = u; }

    /** What training a soldier to its better kind costs, or -1 where it can't be done: at home, knowing how. */
    public int trainCost(Unit u) {
        int k = real(u.owner) ? BETTER[u.kind] : -1;
        if (k < 0 || !p[u.owner].knows(NEEDS[k]) || owner(u.at) != u.owner && !(u.afloat())) return -1;
        return Math.max(4, COST[k] - COST[u.kind] / 2);
    }
    /** The soldier becomes a better one, rested, and keeps what it has learned; it has done enough for this turn. */
    public boolean train(int who, Unit u) {
        int c = u == null || u.owner != who || u.acted ? -1 : trainCost(u);
        if (c < 0 || p[who].threads < c) return false;
        p[who].threads -= c;
        u.kind = BETTER[u.kind];
        u.hearts = u.most();
        u.moved = u.acted = true;
        tell(N_TRAIN, who, u.id, u.at, u.kind);
        count();
        return true;
    }

    // ---- Seeing --------------------------------------------------------------------------------------------------------------------------------

    private int sight(Unit u, int at) { return 1 + (u.kind == SCOUT ? 1 : 0) + (land[at] == HILL ? 1 : 0) + (real(u.owner) && holds(u.owner, TOWER) ? 1 : 0) + (u.afloat() || u.kind == BEAST ? 1 : 0); }
    public void look(int who, int at, int r) {
        if (!real(who)) return;
        for (int y = Math.max(0, y(at) - r); y <= Math.min(h - 1, y(at) + r); y++) for (int x = Math.max(0, x(at) - r); x <= Math.min(w - 1, x(at) + r); x++) see(who, y * w + x);
        for (int o = 0; o < players; o++) if (o != who && p[who].ally[o]) for (int y = Math.max(0, y(at) - r); y <= Math.min(h - 1, y(at) + r); y++) for (int x = Math.max(0, x(at) - r); x <= Math.min(w - 1, x(at) + r); x++) see(o, y * w + x);
    }
    private void see(int who, int i) {
        if (p[who].seen[i]) return;
        p[who].seen[i] = true;
        p[who].seenCount++;
        tell(N_SEEN, who, i);
        int o = owner(i);
        Unit u = on[i];
        if (o < 0 && u != null) o = u.owner;
        if (real(o)) meet(who, o);
    }
    private void meet(int a, int b) {
        if (a == b || p[a].met[b]) return;
        p[a].met[b] = p[b].met[a] = true;
        tell(N_MEET, a, b);
    }

    // ---- Walking ------------------------------------------------------------------------------------------------------------------------------------

    /** Whether a figure may ever stand there. */
    public boolean may(Unit u, int at) {
        if (u.owner == wild) return townAt(at) < 0;
        if (!real(u.owner)) return false;
        Player q = p[u.owner];
        if (!q.seen[at]) return false;
        boolean fly = u.kind == BEAST && q.people == CRANE, swim = u.kind == BEAST && q.people == TURTLE;
        if (wet(at)) { if (!fly && !swim && !u.afloat() && !q.knows(FISHING)) return false; if (land[at] == DEEP && !fly && !swim && !q.knows(COMPASS)) return false; }
        else if (u.afloat()) return false;
        if (land[at] == HILL && !fly && !q.knows(STONEWORK) && !road[at]) return false;
        int o = owner(at);
        return !(o >= 0 && o != u.owner && townAt(at) >= 0 && (rules(PEACE) || !war(u.owner, o) || u.kind == FOUNDER));
    }
    /** Whether woods and hills do not slow this figure. */
    private boolean light(Unit u, int i) {
        if (u.owner == wild || u.kind == SCOUT || u.kind == BEAST) return true;
        return land[i] == FOREST ? p[u.owner].knows(HUNTING) && u.kind != CATAPULT : land[i] != HILL;
    }
    public int steps(Unit u) {
        if (u.owner == wild) return STEPS[u.kind];
        Player q = p[u.owner];
        int n = STEPS[u.kind];
        if (wet(u.at) && !u.afloat() && u.kind != BEAST) n = q.knows(SAILING) ? 4 : 3;
        if (u.afloat() && holds(u.owner, LIGHTHOUSE)) n++;
        if ((u.kind == RIDER || u.kind == LANCER || u.kind == SCOUT) && holds(u.owner, STABLE)) n++;
        if (u.kind == BEAST && q.people == CRANE) n += 2;
        return n;
    }

    private int[] queue = new int[64];
    /**
     * Steps left on every tile the figure can reach (half steps, plus one), 0 where it cannot. Woods and hills end the walk; a road
     * takes half a step; stepping into or out of the water ends it too.
     */
    public int[] walk(Unit u) {
        int[] left = new int[w * h];
        if (u.moved || STEPS[u.kind] == 0) return left;
        if (u.acted && u.kind != RIDER) return left;
        boolean afloat = wet(u.at), free = u.kind == BEAST && real(u.owner) && (p[u.owner].people == CRANE || p[u.owner].people == TURTLE) || u.owner == wild;
        int a = 0, b = 0;
        left[u.at] = steps(u) * 2 + 1;
        queue[b++] = u.at;
        while (a < b) {
            int i = queue[a++ % queue.length], l0 = left[i];
            if (l0 < 2) continue;
            if (i != u.at) {
                if (!road[i] && (land[i] == FOREST || land[i] == HILL) && !light(u, i)) continue;
                if (!free && wet(i) != afloat) continue;
                if (guarded(u, i)) continue;
            }
            boolean from = onRoad(i, u.owner);
            for (int d = 0; d < 8; d++) {
                int j = next(i, d);
                if (j < 0 || !may(u, j)) continue;
                Unit v = on[j];
                if (v != null && v != u && v.owner != u.owner) continue;
                int l = l0 - (from && onRoad(j, u.owner) ? 1 : 2);
                if (l < 1) l = 1;
                if (l > left[j]) {
                    left[j] = l;
                    if (b - a >= queue.length - 1) { int[] q = new int[queue.length * 2]; for (int k = a; k < b; k++) q[k - a] = queue[k % queue.length]; b -= a; a = 0; queue = q; }
                    queue[b++ % queue.length] = j;
                }
            }
        }
        for (int i = 0; i < left.length; i++) if (left[i] > 0 && on[i] != null) left[i] = 0;
        return left;
    }
    private boolean onRoad(int i, int who) { if (!real(who)) return false; int t = townAt(i); return road[i] && (owner(i) < 0 || owner(i) == who || friends(who, owner(i))) || t >= 0 && towns.get(t).owner == who; }
    /** Nobody walks past an enemy without stopping. */
    private boolean guarded(Unit u, int at) {
        if (u.kind == SCOUT || u.owner == wild) return false;
        for (int d = 0; d < 8; d++) { int j = next(at, d); if (j < 0) continue; Unit v = on[j]; if (v != null && v.owner != u.owner && v.kind != NEST && v.kind != FOUNDER && v.kind != SCOUT && war(u.owner, v.owner) && wet(j) == wet(at)) return true; }
        return false;
    }

    /** Steps from everywhere to a tile for a figure, over the land its people have seen; 9999 where there is no way. */
    public int[] toward(Unit u, int goal) {
        int n = w * h;
        int[] d = new int[n], q = new int[n * 4];
        java.util.Arrays.fill(d, 9999);
        d[goal] = 0;
        int a = 0, b = 0;
        q[b++] = goal;
        while (a < b) {
            int i = q[a++ % q.length];
            for (int k = 0; k < 8; k++) {
                int j = next(i, k);
                if (j < 0 || !may(u, j)) continue;
                int c = d[i] + (road[i] && road[j] ? 1 : (land[j] == FOREST || land[j] == HILL) && !light(u, j) ? 4 : 2) + (wet(i) != wet(j) && !u.afloat() ? 3 : 0) + (on[j] != null && on[j].owner != u.owner ? 6 : 0);
                if (c < d[j]) { d[j] = c; if (b - a < q.length - 1) q[b++ % q.length] = j; }
            }
        }
        return d;
    }
    /** The reachable tile that brings a figure closest to its goal, or -1. */
    public int stepTo(Unit u, int goal) { return stepTo(u, goal, walk(u), toward(u, goal)); }
    public int stepTo(Unit u, int goal, int[] reach, int[] far) {
        int best = -1, least = far[u.at];
        for (int i = 0; i < reach.length; i++) if (reach[i] > 0 && far[i] < least) { least = far[i]; best = i; }
        return best;
    }

    public boolean move(Unit u, int to) {
        int[] l = walk(u);
        if (l[to] == 0) return false;
        go(u, to);
        return true;
    }
    private void go(Unit u, int to) {
        int from = u.at;
        place(u, to);
        u.moved = true;
        tell(N_MOVE, u.owner, u.id, from, to);
        arrive(u);
    }
    private void arrive(Unit u) {
        int at = u.at;
        if (!real(u.owner)) return;
        look(u.owner, at, sight(u, at));
        for (int o = 0; o < players; o++) if (o != u.owner && p[o].seen[at]) meet(o, u.owner);
        if (item[at] >= BALE && item[at] <= MAP) {
            int k = item[at], who = u.owner;
            item[at] = NONE;
            tell(N_FIND, who, at, k);
            if (k == BALE) p[who].threads += p[who].people == FOX ? 15 : 10;
            else if (k == FRIEND) { int j = free(at); if (j >= 0) add(who, turn < 15 ? SPEAR : p[who].knows(RIDING) ? RIDER : SHIELD, j); }
            else if (k == MAP) look(who, at, 6);
            else flow(who, 10 + turn / 2);
        }
        int t = townAt(at);
        if (t >= 0 && towns.get(t).owner != u.owner) { towns.get(t).taker = u.id; towns.get(t).siege = 0; }
        count();
    }

    // ---- Fighting -------------------------------------------------------------------------------------------------------------------------------------

    public boolean mayHit(Unit a, Unit b) {
        if (a.acted || a.owner == b.owner || HIT[a.kind] == 0 || b.kind == HUT && a.owner == wild) return false;
        if (rules(PEACE) && real(b.owner) && real(a.owner)) return false;
        if (a.kind == CATAPULT && a.moved) return false;
        if (real(a.owner) && !p[a.owner].seen[b.at]) return false;
        if (real(a.owner) && real(b.owner) && p[a.owner].ally[b.owner]) return false;
        return far(a.at, b.at) <= reach(a);
    }
    /** Whether a could strike b after walking to a tile. */
    public boolean mayHit(Unit a, Unit b, int at) {
        int was = a.at;
        boolean moved = a.moved;
        a.at = at; a.moved = true;
        boolean o = mayHit(a, b);
        a.at = was; a.moved = moved;
        return o;
    }
    public int reach(Unit a) { return wet(a.at) && !a.afloat() && a.kind != BEAST ? 1 : REACH[a.kind]; }
    /** What shields the one who is hit: woods, hills and towns take one off a blow, walls and forts two. */
    public int cover(Unit b, Unit a) {
        if (a.kind == ELEPHANT || a.kind == CATAPULT || a.kind == BEAST && real(a.owner) && p[a.owner].people == RAM) return 0;
        int at = b.at, t = townAt(at), n = 0;
        if (t >= 0) n = towns.get(t).wall ? 3 : 2;
        else if (work[at] == FORT) n = 2;
        else if (land[at] == FOREST) n = real(b.owner) && p[b.owner].knows(AMBUSH) ? 2 : 1;
        else if (land[at] == HILL) n = 1;
        if (t >= 0 && real(b.owner) && p[b.owner].way[W_WALL]) n++;
        return n;
    }
    /** Other soldiers of the attacker's beside the target add a heart; around a wolf beast each of them does. */
    public int help(Unit a, Unit b) {
        int n = 0;
        for (int d = 0; d < 8; d++) { int j = next(b.at, d); if (j < 0) continue; Unit u = on[j]; if (u != null && u != a && u.owner == a.owner && HIT[u.kind] > 0 && u.kind != SCOUT) n++; }
        return a.kind == BEAST && real(a.owner) && p[a.owner].people == WOLF ? Math.min(3, n) : Math.min(1, n);
    }
    public int hit(Unit a, int from) {
        if (wet(from) && !a.afloat() && a.kind != BEAST && real(a.owner)) return 1;
        return HIT[a.kind] + (a.braided() ? 1 : 0) + (real(a.owner) && p[a.owner].dye[RED] ? 1 : 0) + (real(a.owner) && land[from] == FOREST && p[a.owner].knows(AMBUSH) ? 1 : 0);
    }
    /** Hearts {b loses, a loses} if a strikes b from where a is, or would be. */
    public int[] clash(Unit a, Unit b, int from) {
        int d = Math.max(1, hit(a, from) + help(a, b) - cover(b, a)), back = 0, f = far(from, b.at);
        if (d < b.hearts && (f <= 1 || reach(b) >= f)) {
            back = wet(b.at) && !b.afloat() && b.kind != BEAST && real(b.owner) ? 1 : BACK[b.kind];
            if (a.kind == BEAST && real(a.owner) && p[a.owner].people == PEACOCK) back = 0;
            if (back > 0 && f > 1) back = Math.max(1, back - 1);
        }
        return new int[]{Math.min(d, b.hearts), Math.min(back, a.hearts)};
    }

    public boolean strike(Unit a, Unit b) {
        if (!mayHit(a, b)) return false;
        int[] c = clash(a, b, a.at);
        int help = help(a, b), cover = cover(b, a), from = a.at, at = b.at;
        if (a.kind != RIDER) a.moved = true;
        a.acted = true;
        a.duty = b.duty = 0;
        if (real(a.owner) && real(b.owner)) {
            if (!war(a.owner, b.owner)) for (int o = 0; o < players; o++) if (o != a.owner && o != b.owner && p[o].alive && p[o].met[a.owner]) {
                if (p[o].ally[b.owner]) { mood(o, a.owner, -6, Y_ENEMY); mood(a.owner, o, -6, Y_ENEMY); }
                else if (p[o].mood[b.owner] >= 1) mood(o, a.owner, -1, Y_STRUCK);
            }
            breakUp(a.owner, b.owner);
            mood(b.owner, a.owner, -6, Y_STRUCK);
            mood(a.owner, b.owner, -6, Y_STRUCK);
            p[a.owner].struck[b.owner] = p[b.owner].struck[a.owner] = true;
            if (a.kind == BEAST && p[a.owner].people == FOX) { int n = Math.min(8, p[b.owner].threads); p[b.owner].threads -= n; p[a.owner].threads += n; tell(N_THREADS, a.owner, a.at, n); }
        }
        if (b.kind == HUT) { Folk f = folkOf(b.id); if (f != null && f.friend >= 0 && f.friend != a.owner && real(a.owner)) mood(f.friend, a.owner, -2, Y_FOLK); if (f != null && f.friend == a.owner) { f.friend = -1; } }
        b.hearts -= c[0];
        a.hearts -= c[1];
        tell(N_HIT, a.id, b.id, c[0], c[1], from, at, help, cover);
        if (b.hearts <= 0) {
            gone(b, a);
            if (a.kind == LANCER) a.acted = false;
            // Whoever wins hand to hand steps forward, unless guarding a town.
            if (REACH[a.kind] == 1 && far(a.at, at) == 1 && townAt(a.at) < 0 && on[at] == null && may(a, at) && (wet(at) == wet(a.at) || a.kind == BEAST)) go(a, at);
        } else if (a.hearts <= 0) gone(a, b);
        else if (a.kind == ELEPHANT && STEPS[b.kind] > 0 && townAt(at) < 0) {
            int bx = 2 * x(at) - x(a.at), by = 2 * y(at) - y(a.at);
            if (bx >= 0 && by >= 0 && bx < w && by < h) { int j = by * w + bx; if (on[j] == null && townAt(j) < 0 && wet(j) == wet(at) && land[j] != HILL) { place(b, j); tell(N_PUSH, b.owner, b.id, at, j); } }
        }
        count();
        return true;
    }
    private void gone(Unit u, Unit by) {
        remove(u);
        int who = by == null ? -1 : by.owner;
        if (by != null) {
            by.wins++;
            if (by.wins == 3 && real(by.owner)) { by.extra += 4; by.hearts = Math.min(by.most(), by.hearts + 4); tell(N_BRAID, by.owner, by.id, by.at); }
            p[who].beaten++;
        }
        tell(N_GONE, u.owner, u.id, u.at, who);
        if (real(who)) {
            // Whoever undoes a figure keeps some of its threads.
            int n = u.kind == MOTH ? 3 : u.kind == GREAT_MOTH ? 8 : u.kind == NEST ? 15 : u.kind == HUT ? 0 : COST[u.kind] / 3;
            if (n > 0) { if (p[who].people == WOLF) n += WOLF_THREADS; p[who].threads += n; tell(N_THREADS, who, u.at, n); }
            if (u.kind == NEST) for (Folk f : folk) if (f.wish == WISH_NEST && f.friend < 0 && f.arg == u.id && p[who].seen[f.at]) befriend(who, f);
            if (u.kind == HUT) {
                Folk f = folkOf(u.id);
                folk.remove(f);
                for (int o = 0; o < players; o++) if (o != who && p[o].alive && p[o].met[who]) mood(o, who, -1, Y_FOLK);
                int t = found(who, u.at, false);
                towns.get(t).size = 3;
            }
        }
    }

    // ---- The small folk ------------------------------------------------------------------------------------------------------------------------------

    private void befriend(int who, Folk f) {
        f.friend = who;
        tell(N_FOLK, who, f.at, f.brings);
        deed(N_FOLK, turn, who, f.at);
        look(who, f.at, 3);
    }
    public int folkGift(int who) { return p[who].way[W_HAND] ? 9 : 18; }
    /** Whether the wish of these folk is granted by what a player has. */
    public boolean granted(int who, Folk f) {
        switch (f.wish) {
            case WISH_ROAD: { if (capital(who) < 0) return false; for (int d = 0; d < 8; d++) { int j = next(f.at, d); if (j >= 0 && (road[j] && joinedTile(who, j) || townAt(j) >= 0 && towns.get(townAt(j)).owner == who)) return true; } return false; }
            case WISH_DYE: return p[who].dye[f.arg];
            case WISH_BOOK: return p[who].knows(f.arg);
            default: return false;
        }
    }
    private boolean joinedTile(int who, int at) { return network(who)[at]; }
    public boolean giveFolk(int who, Folk f) {
        int n = folkGift(who);
        if (f.wish != WISH_GIFT || f.friend >= 0 || p[who].threads < n || !p[who].seen[f.at]) return false;
        p[who].threads -= n;
        befriend(who, f);
        count();
        return true;
    }

    // ---- Moods and deals -------------------------------------------------------------------------------------------------------------------------------

    /** How a feels about b. */
    public void mood(int a, int b, int by, int why) {
        if (!real(a) || !real(b)) return;
        int o = p[a].mood[b], n = Math.max(rules(PEACE) ? -2 : -3, Math.min(3, o + by));
        if (n == o) return;
        if (n <= -3) p[a].since[b] = turn;
        boolean before = war(a, b);
        p[a].mood[b] = n;
        if (before && !war(a, b)) { home(a, b); home(b, a); }
        p[a].why[b] = why;
        if (n < 0) breakUp(a, b);
        tell(N_MOOD, a, b, by, why, n);
    }
    /** When a war ends, whoever stands in a town of the others has to leave it. */
    private void home(int a, int b) {
        for (int i = 0; i < towns.size(); i++) {
            Town t = towns.get(i);
            Unit u = on[t.at];
            if (t.owner != b || u == null || u.owner != a) continue;
            int from = u.at, to = free(t.at);
            if (to < 0) continue;
            place(u, to);
            t.taker = -1; t.siege = 0;
            tell(N_PUSH, a, u.id, from, to);
        }
    }
    private void breakUp(int a, int b) {
        p[a].ally[b] = p[b].ally[a] = false;
        p[a].swap[b] = p[b].swap[a] = -1;
    }
    public int present(int who) { return 6 + p[who].age() * 3; }
    /** Threads as a present, once a turn. */
    public boolean give(int who, int to) {
        int n = present(who);
        if (p[who].threads < n || p[who].gave[to] || !p[who].met[to] || !p[to].alive || rules(FEUD) && war(who, to)) return false;
        p[who].threads -= n;
        p[to].threads += n;
        p[who].gave[to] = true;
        // In a war a present only makes them readier for peace, as if four more turns had passed.
        if (war(who, to)) { p[to].since[who] -= 4; p[who].since[to] -= 4; } else mood(to, who, 1, Y_GIFT);
        return true;
    }
    /** A dye the one has of its own that the other lacks, or -1. */
    public int lends(int from, int to) { for (int d = 0; d < DYES; d++) if (p[from].own[d] && !p[to].dye[d]) return d; return -1; }
    /** Carries out what two peoples agreed on; a proposed it to b. */
    public boolean deal(int a, int b, int kind, int x, int y) {
        Player q = p[a], r = p[b];
        switch (kind) {
            case O_PEACE: if (x > 0) { if (q.threads < x) return false; q.threads -= x; r.threads += x; } if (q.mood[b] < -1) mood(a, b, -1 - q.mood[b], Y_PEACE); if (r.mood[a] < -1) mood(b, a, -1 - r.mood[a], Y_PEACE); break;
            case O_SWAP: if (x < 0 || y < 0 || !q.own[x] || !r.own[y]) return false; r.swap[a] = x; q.swap[b] = y; mood(a, b, 1, Y_SWAP); mood(b, a, 1, Y_SWAP); break;
            case O_ALLY: if (!mayAlly(a, b)) return false; q.ally[b] = r.ally[a] = true; for (int i = 0; i < w * h; i++) { if (q.seen[i]) see(b, i); if (r.seen[i]) see(a, i); } break;
            case O_DEMAND: { int n = Math.min(x, r.threads); r.threads -= n; q.threads += n; mood(a, b, 1, Y_GIFT); break; }
            case O_JOIN: if (q.threads < y) return false; q.threads -= y; r.threads += y; breakUp(b, x); mood(b, x, -6, Y_ENEMY); mood(x, b, -6, Y_ENEMY); break;
            default: return false;
        }
        tell(N_DEAL, a, b, kind, x, y);
        count();
        return true;
    }
    /** One of the two has to know about envoys. */
    public boolean mayAlly(int a, int b) { return p[a].knows(ENVOYS) || p[b].knows(ENVOYS); }
    public void offer(int from, int to, int kind, int x, int y) { p[to].offers.add(new int[]{from, kind, x, y}); tell(N_OFFER, to, from, kind); }
    public void answer(int who, boolean yes) {
        if (p[who].offers.isEmpty()) return;
        int[] o = p[who].offers.remove(0);
        if (yes) deal(o[0], who, o[1], o[2], o[3]);
        else { p[o[0]].asked[who] = turn + 8; if (o[1] == O_DEMAND) mood(o[0], who, -1, Y_REFUSED); }
    }

    // ---- Turns -------------------------------------------------------------------------------------------------------------------------------------------------

    /** Everything joined by road or harbour to a player's first town. */
    private boolean[] network(int who) {
        int n = w * h, cap = capital(who);
        boolean[] in = new boolean[n];
        if (cap < 0) return in;
        int[] line = new int[n];
        int a = 0, b = 0;
        boolean sea = false;
        line[b++] = towns.get(cap).at;
        in[line[0]] = true;
        while (a < b) {
            int i = line[a++], t = townAt(i);
            if (t >= 0) {
                if (towns.get(t).owner != who) { p[who].trade[towns.get(t).owner] = true; continue; }
                if (!sea && has(t, HARBOUR)) { sea = true; for (int k = 0; k < towns.size(); k++) { Town o = towns.get(k); if (o.owner == who && !in[o.at] && has(k, HARBOUR)) { in[o.at] = true; line[b++] = o.at; } } }
            }
            for (int d = 0; d < 8; d++) {
                int j = next(i, d);
                if (j < 0 || in[j]) continue;
                int s = townAt(j);
                if (!road[j] && s < 0) continue;
                if (s >= 0 && towns.get(s).owner != who && !friendly(who, towns.get(s).owner)) continue;
                Unit v = on[j];
                if (v != null && v.owner != who && war(v.owner, who)) continue;
                in[j] = true;
                line[b++] = j;
            }
        }
        return in;
    }
    private boolean friendly(int a, int b) { return p[a].mood[b] >= 0 && p[b].mood[a] >= 0 && p[a].alive && p[b].alive; }

    /** Roads, dyes, what every town brings, honours and stars, worked out afresh. */
    public void count() {
        int n = w * h;
        for (int who = 0; who < players; who++) {
            Player q = p[who];
            if (!q.alive) { q.stars = q.income = q.food = q.ideas = 0; continue; }
            java.util.Arrays.fill(q.trade, false);
            boolean[] in = network(who);
            q.joined = 0;
            for (int i = 0; i < towns.size(); i++) { Town t = towns.get(i); if (t.owner == who) { t.joined = in[t.at]; if (t.joined) q.joined++; t.gFood = t.gThreads = t.gIdeas = t.works = 0; } }
            for (Folk f : folk) if (f.friend < 0 && f.wish == WISH_ROAD && q.seen[f.at]) for (int d = 0; d < 8; d++) { int j = next(f.at, d); if (j >= 0 && in[j] && f.friend < 0) befriend(who, f); }
            java.util.Arrays.fill(q.own, false);
        }
        for (int i = 0; i < n; i++) if (work[i] == DYEWORKS && of[i] >= 0) p[owner(i)].own[item[i] - DYE] = true;
        for (int who = 0; who < players; who++) {
            Player q = p[who];
            boolean[] had = q.dye.clone();
            System.arraycopy(q.own, 0, q.dye, 0, DYES);
            for (int o = 0; o < players; o++) if (q.swap[o] >= 0) { if (p[o].own[q.swap[o]] && p[o].alive) q.dye[q.swap[o]] = true; else q.swap[o] = -1; }
            for (int d = 0; d < DYES; d++) if (had[d] != q.dye[d]) tell(N_DYE, who, d, q.dye[d] ? 1 : 0);
        }
        for (int i = 0; i < n; i++) if (work[i] > 0 && work[i] < WORKS && of[i] >= 0) {
            Town t = towns.get(of[i]);
            int[] b = brings(t.owner, i, work[i]);
            t.gFood += b[0]; t.gThreads += b[1]; t.gIdeas += b[2];
            if (counts(work[i])) t.works++;
        } else if (counts(plan[i]) && of[i] >= 0 && planBy[i] == owner(i)) towns.get(of[i]).works++;
        for (int who = 0; who < players; who++) if (p[who].alive) total(who);
        honours();
        for (int who = 0; who < players; who++) if (p[who].alive) p[who].stars = stars(who);
    }
    /** Where a player's threads come from each turn: towns, works, roads, friends and trade, wonders and the rest, and what the soldiers take. */
    public int[] purse(int who) {
        int[] s = new int[6];
        Player q = p[who];
        for (Town t : towns) if (t.owner == who && t.mend == 0) { s[0] += 1 + t.size / 4 + t.shop + (t.capital ? 1 : 0) + (t.craft == C_TRADE ? 3 : 0) + (q.way[W_WALL] && t.wall ? 2 : 0); if (t.joined && !t.capital) s[2] += 1 + (q.way[W_ROAD] ? 2 : 0) + (q.dye[YELLOW] ? 1 : 0) + (holds(who, INN) ? 1 : 0); }
        for (int i = 0; i < work.length; i++) if (work[i] > 0 && work[i] < WORKS && of[i] >= 0 && owner(i) == who && towns.get(of[i]).mend == 0) s[1] += brings(who, i, work[i])[1];
        s[5] = -upkeep(who);
        s[4] = 2 + (holds(who, LOOM) ? 8 : 0);
        s[3] = q.income - s[0] - s[1] - s[2] - s[4] - s[5] - q.extra;
        return s;
    }
    /** Every soldier takes a thread a turn; the first three do it for nothing. */
    public int upkeep(int who) { int n = army(who), k = Math.max(0, count(who) - 3); return Math.max(0, n - 3) + Math.max(0, n - 8) + k * (k + 5) / 2; }
    private void total(int who) {
        Player q = p[who];
        q.income = 2 + q.extra; q.food = 0; q.ideas = 1 + q.extra;
        q.folk = 0;
        for (int i = 0; i < towns.size(); i++) {
            Town t = towns.get(i);
            if (t.owner != who) continue;
            t.gFood += 2 + (q.knows(HARVEST) ? 3 : 0) + (holds(who, WHEEL) ? 2 : 0);
            t.gThreads += (q.people == FOX && t.size >= 3 ? 2 : 1) + t.size / 4 + t.shop + (t.capital ? 1 : 0) + (t.craft == C_TRADE ? 3 : 0) + (q.way[W_WALL] && t.wall ? 2 : 0);
            if (t.joined && !t.capital) t.gThreads += 1 + (q.way[W_ROAD] ? 2 : 0) + (q.dye[YELLOW] ? 1 : 0) + (holds(who, INN) ? 1 : 0);
            t.gIdeas += 1 + (t.capital ? 1 : 0) + t.size / 4 + (t.craft == C_LEARN ? 4 : 0) + (q.dye[BLUE] ? 1 : 0) + (q.way[W_MIND] ? t.size >= CITY ? 4 : 1 : 0) + (q.people == CRANE ? t.size / 2 : 0);
            if (t.size >= CITY) { t.gThreads += t.gThreads / 4; t.gIdeas += t.gIdeas / 4; }
            // A town that has just been taken has to be mended first.
            if (t.mend > 0) { t.gFood = Math.min(2, t.gFood); t.gThreads = t.gIdeas = 0; }
            q.food += t.gFood; q.income += t.gThreads; q.ideas += t.gIdeas;
        }
        int each = 2 + (q.way[W_HAND] ? 1 : 0) + (holds(who, BRIDGE) ? 2 : 0);
        for (Folk f : folk) if (f.friend == who) {
            q.folk++;
            if (f.brings == 0) q.income += each; else if (f.brings == 1) q.ideas += each; else { int c = capital(who); if (c >= 0) { towns.get(c).gFood += each; q.food += each; } }
            if (q.knows(CARAVANS)) q.income += 2;
        }
        for (int o = 0; o < players; o++) if (o != who && q.trade[o]) q.income += 2 + (q.knows(CARAVANS) ? 2 : 0);
        if (holds(who, LOOM)) q.income += 8;
        q.income -= upkeep(who);
        if (holds(who, STARGAZER)) q.ideas += 8;
    }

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

    /** How much a player has of what an honour counts. */
    public int honourCount(int who, int k) {
        Player q = p[who];
        switch (k) {
            case H_ROAD: return q.joined;
            case H_BOOK: return q.inventions();
            case H_EYE: return q.seenCount * 100 / (w * h);
            case H_SWORD: return q.beaten;
            default: return q.dyes();
        }
    }
    public int honourLeast(int k) { return k == H_EYE ? 30 : HONOUR_LEAST[k]; }
    private void honours() {
        for (int k = 0; k < HONOURS; k++) {
            int had = honour[k], best = had >= 0 && p[had].alive && honourCount(had, k) >= honourLeast(k) ? had : -1, most = best < 0 ? honourLeast(k) - 1 : honourCount(best, k);
            for (int o = 0; o < players; o++) if (p[o].alive && honourCount(o, k) > most) { most = honourCount(o, k); best = o; }
            if (best != had) { honour[k] = best; tell(N_HONOUR, best, k, had); }
        }
    }

    /** Where a player's stars come from: towns, sights, wonders, honours, prizes, friends and dyes. */
    public static final int SOURCES = 6;
    public int[] sources(int who) {
        int[] s = new int[SOURCES];
        Player q = p[who];
        for (int i = 0; i < towns.size(); i++) { Town t = towns.get(i); if (t.owner == who) { s[0] += Rules.stars(t.size); s[1] += t.stars + (q.way[W_FAIR] && t.size >= CITY ? 3 : 0); } }
        for (int i = 0; i < work.length; i++) if (work[i] >= GARDEN && work[i] <= MONUMENT && of[i] >= 0 && owner(i) == who) s[1] += work[i] == GARDEN ? 2 + (holds(who, TERRACES) ? 1 : 0) : work[i] == THEATRE ? 3 : work[i] == MONUMENT ? 4 : 0;
        for (int i = 0; i < work.length; i++) if (grand[i] && of[i] >= 0 && owner(i) == who) s[1]++;
        for (int i = 0; i < wonders.length; i++) if (wonderBy[i] == who) s[2] += wonderStars() + (q.way[W_WORK] ? 2 : 0);
        for (int k = 0; k < HONOURS; k++) if (honour[k] == who) s[3] += HONOUR_STARS;
        for (int l = 0; l < 6; l++) if (q.knows(l * 6 + 5)) s[3] += MASTER_STARS;
        s[4] = q.prize;
        s[5] = q.folk + (q.dye[VIOLET] ? 3 : 0) + (q.dyes() == DYES ? 6 : 0);
        return s;
    }
    public int wonderStars() { return rules(RACE) ? 7 : WONDER_STARS; }
    public int stars(int who) { int n = 0; for (int v : sources(who)) n += v; return n; }

    public int fairScore(int who, int kind) {
        Player q = p[who];
        switch (kind) {
            case F_FOOD: return q.food;
            case F_IDEAS: return q.inventions();
            case F_SWORD: return q.beaten - q.beatenBefore;
            case F_FRIENDS: { int n = q.folk; for (int o = 0; o < players; o++) if (o != who && p[o].alive && friends(who, o)) n++; return n; }
            case F_DYES: return q.dyes();
            default: { int n = 0; for (int i = 0; i < towns.size(); i++) if (towns.get(i).owner == who) n += towns.get(i).works; return n; }
        }
    }
    /** The next fair: {kind, turn, stars for the first}, or null when none will come. */
    public int[] fair() { int k = (turn - 1) / FAIR_EVERY; return k < fairs.length && (k + 1) * FAIR_EVERY <= rows ? new int[]{fairs[k], (k + 1) * FAIR_EVERY, Math.min(6, 3 + k)} : null; }
    private void holdFair() {
        int[] f = fair();
        if (f == null || turn != f[1]) return;
        int best = -1, most = 0, tie = 0;
        for (int o = 0; o < players; o++) if (p[o].alive) { int v = fairScore(o, f[0]); if (v > most) { most = v; best = o; tie = 0; } else if (v == most && v > 0) tie++; }
        // Level: all of them share the smaller prize.
        for (int o = 0; o < players; o++) if (p[o].alive && most > 0 && fairScore(o, f[0]) == most) p[o].prize += tie > 0 ? f[2] / 2 : f[2];
        for (int o = 0; o < players; o++) p[o].beatenBefore = p[o].beaten;
        tell(N_FAIR, tie > 0 ? -1 : best, f[0], tie > 0 ? f[2] / 2 : f[2], most);
        if (best >= 0) deed(N_FAIR, turn, best, f[0]);
        count();
    }

    /** Ends a player's turn; the next living one begins. */
    public void end() {
        int who = now;
        for (Unit u : units) if (u.owner == who && u.hearts < u.most() && !wet(u.at)) {
            int o = owner(u.at);
            int n = u.moved || u.acted ? 0 : o == who || real(o) && friends(who, o) ? townAt(u.at) >= 0 ? 4 : 2 : 0;
            if (holds(who, DRUM)) n += 2;
            for (int d = 0; d < 8; d++) { int j = next(u.at, d); if (j >= 0 && on[j] != null && on[j].owner == who && on[j].kind == MENDER) { n += 3; break; } }
            u.hearts = Math.min(u.most(), u.hearts + n);
        }
        do {
            now++;
            if (now >= players) { now = 0; round(); if (winner >= 0) return; }
        } while (!p[now].alive);
        begin();
    }

    private void begin() {
        int who = now;
        Player q = p[who];
        for (int i = 0; i < units.size(); i++) if (units.get(i).owner == who) units.get(i).moved = units.get(i).acted = false;
        // A town whose enemy guest has stayed a whole round changes hands.
        for (int i = 0; i < towns.size(); i++) {
            Town t = towns.get(i);
            if (t.owner == who) { t.fed = t.held = false; if (t.mend > 0) t.mend--; continue; }
            Unit u = on[t.at];
            if (u == null || u.owner != who || !war(who, t.owner)) continue;
            if (t.taker == u.id && u.kind != SCOUT && u.kind != FOUNDER && ++t.siege >= rounds(t)) { capture(i, who); continue; }
            // The people of the town do not make it easy for a guest.
            int n = 3 + t.size / 2;
            u.hearts -= n;
            tell(N_STONE, t.owner, t.at, u.id, u.at, n);
            if (u.hearts <= 0) { remove(u); p[t.owner].beaten++; tell(N_GONE, who, u.id, u.at, t.owner); }
        }
        for (int o = 0; o < players; o++) { q.gave[o] = false; if (o != who && p[o].alive) feelings(who, o); }
        // Towns throw stones at enemies who stand beside them, and forts too.
        for (int i = 0; i < towns.size(); i++) { Town t = towns.get(i); if (t.owner == who && stone(t) > 0) stones(who, t.at, stone(t)); }
        for (int i = 0; i < work.length; i++) if (work[i] == FORT && owner(i) == who) stones(who, i, 4);
        for (Folk f : folk) if (f.friend < 0 && q.seen[f.at] && f.wish != WISH_GIFT && f.wish != WISH_NEST && granted(who, f)) befriend(who, f);
        count();
        for (int i = 0; i < towns.size(); i++) if (towns.get(i).owner == who) { if (besieged(towns.get(i))) continue; towns.get(i).food += towns.get(i).gFood; grow(i); }
        count();
        q.threads += q.income;
        tell(N_THREADS, who, -1, q.income);
        flow(who, q.ideas);
    }
    /** An enemy stands in it: nothing grows there. */
    public boolean besieged(Town t) { Unit u = on[t.at]; return u != null && u.owner != t.owner && war(u.owner, t.owner); }
    /** What a town does every turn to each enemy beside it. */
    public int stone(Town t) { return t.wall ? 4 : t.size > 1 ? 3 : 0; }
    private void stones(int who, int at, int hit) {
        for (int d = 0; d < 8; d++) {
            int j = next(at, d);
            Unit u = j < 0 ? null : on[j];
            if (u == null || u.owner == who || !war(who, u.owner)) continue;
            u.hearts -= hit;
            tell(N_STONE, who, at, u.id, u.at, hit);
            if (u.hearts <= 0) { remove(u); p[who].beaten++; tell(N_GONE, u.owner, u.id, u.at, who); }
        }
    }

    /** Whole rounds a soldier has to hold a town before it changes hands: one more from size 4 on, one more for a first town, and one more behind walls. */
    public int rounds(Town t) { return 2 + (t.size >= 4 ? 1 : 0) + (t.capital ? 1 : 0) + (t.wall ? 1 : 0); }
    private void capture(int i, int who) {
        Town t = towns.get(i);
        int old = t.owner;
        t.owner = who;
        t.taker = -1;
        t.wall = false;
        t.mend = 8;
        t.fed = true;
        // It suffers for it.
        t.size = Math.max(1, t.size / 2);
        t.food = 0;
        t.stars = 0;
        plan[t.at] = 0; done[t.at] = 0;
        int left = t.size + 1;
        for (int k = 0; k < of.length; k++) if (of[k] == i) {
            look(who, k, 0);
            plan[k] = 0; done[k] = 0;
            // Half of what was built there is lost: whatever its hands can no longer look after.
            if (work[k] > 0 && work[k] < WORKS) { rich[k] = grand[k] = false; if (work[k] >= GARDEN && work[k] != FORT || left-- <= 0) work[k] = 0; }
            for (int s = 0; s < wonders.length; s++) if (wonderAt[s] == k) wonderBy[s] = who;
        }
        int n = Math.min(20, p[old].threads / 2);
        p[old].threads -= n; p[who].threads += n;
        tell(N_TAKEN, who, i, old, n);
        deed(N_TAKEN, turn, who, i, old);
        for (int o = 0; o < players; o++) if (o != who && o != old && p[o].alive && p[o].met[who]) mood(o, who, -1, Y_STRUCK);
        if (count(old) == 0) {
            p[old].alive = false;
            for (int k = units.size() - 1; k >= 0; k--) if (units.get(k).owner == old) { Unit u = units.get(k); remove(u); tell(N_GONE, old, u.id, u.at, who); }
            for (Folk f : folk) if (f.friend == old) f.friend = -1;
            for (int o = 0; o < players; o++) p[o].ally[old] = false;
            p[who].prize += 3;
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
        if (q.mood[o] <= -3) { if (!struck && turn % 7 == 0 && !rules(FEUD)) mood(who, o, 1, Y_TIME); return; }
        boolean guest = false;
        for (Unit u : units) if (u.owner == o && u.kind != SCOUT && u.kind != FOUNDER && owner(u.at) == who) guest = true;
        if (guest && !friends(who, o)) mood(who, o, -1, Y_LAND);
        else if (q.trade[o] && q.mood[o] < 3) { if (turn % 4 == 0) mood(who, o, 1, Y_ROAD); }
        else if (p[o].stars >= goal * 3 / 5 && p[o].stars > q.stars + 8 && turn % 5 == 0 && q.mood[o] > -2 && !q.ally[o]) mood(who, o, -1, Y_AHEAD);
        else if (q.mood[o] < 0 && turn % 4 == 0 && !rules(FEUD)) mood(who, o, 1, Y_TIME);
    }

    private void round() {
        holdFair();
        swarm();
        moths();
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
        if (alive == 1 && players > 1) { for (int i = 0; i < players; i++) if (p[i].alive) winner = i; }
        else if (!p[0].alive && human) winner = best;
        else if (turn >= last()) winner = tie > 0 ? tied(s, s[best]) : best;
        else if (s[best] >= goal && stop == 0) { stop = turn + 1; tell(N_LAST, best, 0); }
        if (winner >= 0) tell(N_END, winner);
        else {
            turn++;
            for (int i = 2; i < wonders.length; i++) if (wonderFrom(i) == turn) tell(N_OPEN, wonders[i]);
            if (nextSwarm() == turn + 1) tell(N_SWARM, 2);
        }
    }
    /** Somebody far ahead may end the game early: everybody has one turn more. */
    public boolean mayClaim(int who) {
        int most = 0;
        for (int o = 0; o < players; o++) if (o != who && p[o].alive) most = Math.max(most, p[o].stars);
        return stop == 0 && winner < 0 && turn < rows - 1 && turn >= rows / 3 && p[who].stars * 2 >= goal && p[who].stars * 2 >= most * 3;
    }
    public void claim(int who) { if (!mayClaim(who)) return; stop = turn + 1; tell(N_LAST, who, 1); }

    /** Level on stars: the one who gathers more threads each turn. */
    private int tied(int[] s, int top) { int b = -1; for (int i = 0; i < players; i++) if (s[i] == top && (b < 0 || p[i].income > p[b].income)) b = i; return b; }

    // ---- The moths -----------------------------------------------------------------------------------------------------------------------------------------------

    /** Now and then a flight of moths comes over every people: the turn of the next one. Everybody is warned a turn before. */
    public int nextSwarm() { int every = rows <= 36 ? 6 : rules(SWARM) ? 7 : 12, first = rows <= 36 ? 4 : every - 4; return turn <= first ? first : first + (turn - first + every - 1) / every * every; }
    private void swarm() {
        if (nextSwarm() != turn || turn >= last()) return;
        for (int who = 0; who < players; who++) {
            if (!p[who].alive) continue;
            for (int n = Math.min(4, 1 + turn / 14 + (rules(SWARM) ? 1 : 0)); n > 0; n--) {
                // They come down on the nearest free land four steps from a town, a different town for each.
                int best = -1, least = 99, k = 0;
                Town t = null;
                for (Town v : towns) if (v.owner == who && k++ % Math.max(1, count(who)) == (n + turn) % Math.max(1, count(who))) t = v;
                if (t == null) continue;
                for (int i = 0; i < on.length; i++) { int f = Math.abs(far(i, t.at) - 4) * 4 + (owner(i) >= 0 ? 3 : 0) + (wet(i) ? 1 : 0); if (on[i] == null && townAt(i) < 0 && work[i] == 0 && f < least) { least = f; best = i; } }
                if (best >= 0) add(wild, turn > (rows <= 36 ? 14 : 40) && n == 1 ? GREAT_MOTH : MOTH, best);
            }
        }
        tell(N_SWARM, 0);
    }

    /** Turns until a nest sends out its next moth. */
    public int hatch(Unit nest) { int every = rules(SWARM) ? 4 : 6, n = every - 1 - (turn + nest.id * 3) % every; return turn < 5 ? Math.max(n, 5 - turn) : n; }
    /** The work a moth is after, or -1. */
    public int smells(Unit u) {
        int best = -1, least = u.kind == GREAT_MOTH ? 20 : 14;
        for (int i = 0; i < work.length; i++) if (work[i] > 0 && work[i] < WORKS && work[i] != FORT && work[i] != MONUMENT && of[i] >= 0 && on[i] == null) { int f = far(u.at, i); if (f < least) { least = f; best = i; } }
        return best;
    }
    private void moths() {
        int all = units.size();
        for (int k = 0; k < all && k < units.size(); k++) {
            Unit u = units.get(k);
            if (u.owner != wild) continue;
            u.moved = u.acted = false;
            if (u.kind == NEST) {
                int young = 0;
                for (Unit v : units) if (v.owner == wild && v.kind != NEST && far(v.at, u.at) <= 8) young++;
                if (hatch(u) == 0 && turn >= 5 && young < 2) { int at = -1; for (int d = 0; d < 8 && at < 0; d++) { int j = next(u.at, d); if (j >= 0 && on[j] == null && townAt(j) < 0) at = j; } if (at >= 0) add(wild, turn > 40 ? GREAT_MOTH : MOTH, at); }
                continue;
            }
            // It eats what it sits on.
            if (work[u.at] > 0 && work[u.at] < WORKS && of[u.at] >= 0) {
                tell(N_EATEN, owner(u.at), u.at, work[u.at], u.id);
                // Of a richer work it eats the richness first.
                if (grand[u.at]) grand[u.at] = false; else if (rich[u.at]) rich[u.at] = false; else work[u.at] = 0;
                u.hearts = Math.min(u.most(), u.hearts + 2);
                continue;
            }
            Unit prey = null;
            for (int d = 0; d < 8; d++) { int j = next(u.at, d); if (j < 0 || on[j] == null || !real(on[j].owner) || townAt(j) >= 0) continue; if (clash(u, on[j], u.at)[0] >= on[j].hearts || on[j].kind == FOUNDER || on[j].kind == SCOUT) prey = on[j]; }
            if (prey != null) { strike(u, prey); continue; }
            int goal = smells(u);
            if (goal < 0) continue;
            int[] reach = walk(u);
            int to = -1, least = far(u.at, goal) * 10;
            for (int i = 0; i < reach.length; i++) if (reach[i] > 0) { int f = far(i, goal) * 10 + (guardedBySoldier(i) ? 5 : 0); if (f < least) { least = f; to = i; } }
            if (to >= 0) go(u, to);
        }
    }
    private boolean guardedBySoldier(int at) { for (int d = 0; d < 8; d++) { int j = next(at, d); if (j >= 0 && on[j] != null && real(on[j].owner)) return true; } return false; }

    // ---- Soldiers who look after themselves ---------------------------------------------------------------------------------------------------------------------------

    /** Lets a figure go on where it was sent, or look around by itself. Returns whether it did anything. */
    public boolean onward(Unit u) {
        if (u.moved || u.acted || !real(u.owner)) return false;
        if (u.goal >= 0) {
            if (u.at == u.goal) { u.goal = -1; return false; }
            if (alarmed(u)) { u.goal = -1; return false; }
            int to = stepTo(u, u.goal);
            if (to < 0) { u.goal = -1; return false; }
            go(u, to);
            if (u.at == u.goal) u.goal = -1;
            return true;
        }
        if (u.duty == 2) {
            if (alarmed(u) && u.kind != SCOUT) { u.duty = 0; return false; }
            int to = explore(u);
            if (to < 0) { u.duty = 0; return false; }
            go(u, to);
            return true;
        }
        return false;
    }
    /** An enemy is close enough to matter. */
    public boolean alarmed(Unit u) { for (int i = 0; i < units.size(); i++) { Unit v = units.get(i); if (v.owner != u.owner && v.kind != NEST && HIT[v.kind] > 0 && far(u.at, v.at) <= 2 && war(u.owner, v.owner) && p[u.owner].seen[v.at]) return true; } return false; }
    /** The next step towards the nearest bare threads or find. */
    public int explore(Unit u) {
        Player q = p[u.owner];
        int[] reach = walk(u);
        int best = -1, most = 0, r = u.kind == SCOUT ? 2 : 1;
        for (int i = 0; i < reach.length; i++) if (reach[i] > 0) {
            int n = 0;
            for (int y = Math.max(0, y(i) - r); y <= Math.min(h - 1, y(i) + r); y++) for (int x = Math.max(0, x(i) - r); x <= Math.min(w - 1, x(i) + r); x++) if (!q.seen[y * w + x]) n++;
            if (item[i] >= BALE && item[i] <= MAP) n += 12;
            if (n > most) { most = n; best = i; }
        }
        if (best >= 0) return best;
        // Nothing new within reach: walk towards the nearest edge of what is known.
        int[] d = toward(u, u.at);
        int goal = -1, least = 9999;
        for (int i = 0; i < d.length; i++) if (d[i] < least && i != u.at && q.seen[i]) { boolean edge = item[i] >= BALE && item[i] <= MAP; for (int k = 0; k < 8 && !edge; k++) { int j = next(i, k); if (j >= 0 && !q.seen[j]) edge = true; } if (edge) { least = d[i]; goal = i; } }
        return goal < 0 ? -1 : stepTo(u, goal, reach, toward(u, goal));
    }

    /** Called once when the world is ready. */
    public void start() {
        for (int i = 0; i < players; i++) p[i].known |= 1L << KNOWS[p[i].people];
        if (rules(FEUD)) for (int i = 1; i < players; i++) { p[0].mood[i] = p[i].mood[0] = -3; p[0].why[i] = p[i].why[0] = Y_OLD; }
        if (rules(ALLIES)) for (int i = 1; i < players; i++) for (int j = 1; j < players; j++) if (i != j) { p[i].mood[j] = 3; p[i].met[j] = p[i].ally[j] = true; }
        if (rules(OPEN)) for (int i = 0; i < players; i++) for (int k = 0; k < w * h; k++) see(i, k);
        // Everybody knows the country around home.
        for (int i = 0; i < players; i++) if (capital(i) >= 0) look(i, towns.get(capital(i)).at, 3);
        deeds.clear();
        count();
        for (int i = 0; i < players; i++) p[i].threads = 12;
        // What every people takes along on its way: the first choice.
        for (int i = 0; i < players; i++) if (capital(i) >= 0) p[i].gifts.add(new int[]{capital(i), 1});
    }
}
