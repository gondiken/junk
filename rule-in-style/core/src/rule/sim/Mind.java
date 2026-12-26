package rule.sim;

import static rule.sim.Rules.*;
import java.util.ArrayList;

/**
 * A computer rival. It plays by the player's rules, knows only what it has seen, and does one thing at a time so that it can be watched.
 * Its character is a set of weights.
 */
public final class Mind {
    public static final int GROW = 0, SPREAD = 1, ARMY = 2, LEARN = 3, WONDER = 4, TRADE = 5, BOLD = 6, EXPLORE = 7, HONOUR = 8, SEA = 9, TRAITS = 10;
    /** All ones is the balanced player. */
    public final float[] t;
    /** 1 plays as well as it can; below that it overlooks things. */
    public final float skill;
    private int dice;
    private final int me;

    public Mind(int me, float[] traits, float skill, int seed) { this.me = me; t = traits; this.skill = skill; dice = seed * 7919 + me * 31 + 5; }
    public static float[] even() { float[] f = new float[TRAITS]; java.util.Arrays.fill(f, 1); return f; }
    /** The six peoples each have a temper. */
    public static float[] temper(int people) {
        float[] f = even();
        switch (people) {
            case FOX: f[TRADE] = 1.5f; f[BOLD] = 1.2f; f[EXPLORE] = 1.5f; break;
            case RAM: f[GROW] = 1.3f; f[ARMY] = 1.2f; f[SPREAD] = 1.2f; break;
            case CRANE: f[LEARN] = 1.2f; f[WONDER] = 1.2f; f[BOLD] = 0.8f; f[TRADE] = 1.2f; break;
            case TURTLE: f[SEA] = 1.8f; f[BOLD] = 0.6f; f[GROW] = 1.2f; f[HONOUR] = 1.4f; break;
            case WOLF: f[ARMY] = 1.3f; f[BOLD] = 1.6f; f[WONDER] = 0.9f; break;
            default: f[WONDER] = 1.6f; f[HONOUR] = 1.6f; f[SPREAD] = 1.1f; f[ARMY] = 0.9f;
        }
        return f;
    }

    private float roll() { dice = dice * 1103515245 + 12345; return (dice >>> 8 & 0xffff) / 65536f; }
    /** A less skilled rival sees each choice a little wrongly. */
    private float blur(float v) { return skill >= 1 ? v : v * Math.max(0.05f, 1 + (1 - skill) * (roll() * 3.2f - 1.6f)); }

    private int day = -1, prey = -1, phase;
    private boolean[] rested = new boolean[1 << 14];

    /** Does the next thing; false when the turn is over (the caller ends it). */
    public boolean step(World w) {
        World.Player q = w.p[me];
        if (!q.ages.isEmpty()) { w.choose(me, way(w, q.ages.get(0))); return true; }
        if (!q.gifts.isEmpty()) { w.take(me, gift(w, q.gifts.get(0))); return true; }
        if (!q.offers.isEmpty()) { int[] o = q.offers.get(0); w.answer(me, would(w, o[0], o[1], o[2], o[3])); return true; }
        if (q.study < 0) { int k = study(w); if (k >= 0) { w.study(me, k); if (q.study >= 0) return true; } }
        if (day != w.turn) { day = w.turn; java.util.Arrays.fill(rested, false); phase = 0; spent = skill <= 0 && w.turn % 5 != 0 ? 99 : roll() < (1 - skill) * 0.75f ? 58 : 0; roads = null; sites = null; look(w); politics(w); }
        if (phase == 0) { if (units(w)) return true; phase = 1; }
        if (spent < 60 && invest(w)) return true;
        if (spent++ < 60 && spend(w)) return true;
        return false;
    }
    private int spent;
    /** With more threads than hands: better soldiers in a war, or an invention bought. */
    private boolean invest(World w) {
        World.Player q = w.p[me];
        if (q.threads < 2 * q.income || q.threads < 30) return false;
        boolean war = prey >= 0;
        for (int o = 0; o < w.players; o++) if (o != me && w.p[o].alive && q.met[o] && w.war(me, o)) war = true;
        if (war) for (World.Unit u : w.units) if (u.owner == me && !u.acted && w.trainCost(u) > 0 && w.trainCost(u) * 2 < q.threads) return w.train(me, u);
        // Much more than the hands can use, or the end is near: a festival.
        if (left <= 5 || q.threads > 2.5f * q.income) for (int i = 0; i < w.towns.size(); i++) { World.Town v = w.towns.get(i); if (v.owner == me && w.may(me, v.at, FESTIVAL) && w.cost(me, v.at, FESTIVAL) <= q.threads) return w.weave(me, v.at, FESTIVAL) > 0; }
        return q.study >= 0 && left > 4 && w.rushCost(me) < q.threads * (0.45f + 0.25f * t[LEARN]) && w.rush(me);
    }

    // ---- What there is to know, once a turn --------------------------------------------------------------------------------------------

    private int[] power;
    private int left, towns;
    private void look(World w) {
        power = new int[w.players];
        for (World.Unit u : w.units) if (w.real(u.owner) && u.kind != FOUNDER && u.kind != SCOUT && (u.owner == me || w.p[me].met[u.owner])) power[u.owner] += u.hearts * (2 + HIT[u.kind]);
        left = w.last() - w.turn + 1;
        weak = false;
        for (int o = 0; o < w.players; o++) if (o != me && w.p[o].alive && w.p[me].met[o] && w.war(me, o) && power[o] > 1.2f * power[me]) weak = true;
        towns = w.count(me);
        if (prey >= 0 && (!w.p[prey].alive || w.friends(me, prey) || w.p[me].ally[prey] || !w.war(me, prey) && power[prey] > power[me])) prey = -1;
    }
    /** At war with somebody much stronger: better stay behind the walls. */
    private boolean weak;
    private boolean fight(World w, int o) { return o == w.wild || w.real(o) && !w.rules(PEACE) && (w.war(me, o) || prey == o); }

    // ---- Dealing with others ---------------------------------------------------------------------------------------------------------------

    private void politics(World w) {
        World.Player q = w.p[me];
        for (int o = 0; o < w.players; o++) {
            if (o == me || !q.met[o] || !w.p[o].alive) continue;
            boolean war = w.war(me, o);
            if (war && !w.rules(FEUD) && (power[me] < power[o] * 0.7f || w.turn % 7 == me && (power[me] < power[o] * 1.2f || w.turn - q.since[o] > 10 + 6 * t[BOLD]))) { ask(w, o, O_PEACE, power[me] < power[o] / 2 ? Math.min(q.threads, 10) : 0, 0); if (w.war(me, o) && q.threads > w.present(me) * 2 && !q.gave[o]) w.give(me, o); continue; }
            if (war) continue;
            if (q.mood[o] >= 0 && t[TRADE] > 0) { int a = w.lends(me, o), b = w.lends(o, me); if (a >= 0 && b >= 0 && q.swap[o] < 0) { ask(w, o, O_SWAP, a, b); continue; } }
            if (q.mood[o] >= 2 && w.mayAlly(me, o) && !q.ally[o] && !lone(w, o)) { ask(w, o, O_ALLY, 0, 0); continue; }
            if (q.mood[o] >= 2) for (int x = 0; x < w.players; x++) if (x != o && x != me && w.war(me, x) && w.p[o].met[x] && w.p[o].alive && !w.war(o, x) && !w.p[o].ally[x] && q.threads > 24) { ask(w, o, O_JOIN, x, 12); break; }
            if (q.mood[o] <= 0 && t[BOLD] > 1 && power[me] > power[o] * 1.8f && w.turn > 14 && near(w, o) < 9) { ask(w, o, O_DEMAND, 6 + 2 * w.p[me].age() + w.turn / 6, 0); continue; }
            if (q.mood[o] < 0 && q.mood[o] > -3 && t[BOLD] < 1 && power[me] < power[o] && q.threads > w.present(me) * 2 && w.turn % 3 == 0) w.give(me, o);
        }
        // Whom to go to war with: somebody weaker nearby, or whoever is about to win.
        if (prey < 0 && !w.rules(PEACE) && w.turn > 20 - 5 * t[BOLD]) for (int o = 0; o < w.players; o++) {
            if (o == me || !q.met[o] || !w.p[o].alive || q.mood[o] > 0 && w.p[o].stars < w.goal * 0.75f || q.ally[o] || near(w, o) > 10) continue;
            // Everybody turns against whoever swallows the others.
            float mine = power[me];
            if (w.count(o) > 1.6f * towns) for (int x = 0; x < w.players; x++) if (x != me && x != o && w.war(x, o)) mine += power[x] * 0.7f;
            float odds = mine / (float) Math.max(10, power[o]) * t[BOLD] * (0.6f + 0.4f * skill) * (q.mood[o] < 0 ? 1.25f : 1) * (w.p[o].stars > w.goal * 0.7f && w.p[o].stars > q.stars ? 1.6f : 1);
            if (odds > 1.9f && (w.turn + me) % 3 == 0) prey = o;
        }
    }
    /** Whether somebody is so far ahead that nobody should help. */
    private boolean lone(World w, int o) { return w.p[o].stars > w.goal * 0.75f && w.p[o].stars > w.p[me].stars; }
    private void ask(World w, int o, int kind, int x, int y) {
        if (w.p[me].asked[o] > w.turn) return;
        w.p[me].asked[o] = w.turn + 6;
        if (o == 0 && w.human) { if (w.p[0].offers.size() < 2) w.offer(me, 0, kind, x, y); }
        else if (new Mind(o, temper(w.p[o].people), 1, 1).would(w, me, kind, x, y)) w.deal(me, o, kind, x, y);
        else if (kind == O_DEMAND) w.mood(me, o, -1, World.Y_REFUSED);
    }
    /** Whether this people would say yes. */
    public boolean would(World w, int from, int kind, int x, int y) {
        World.Player q = w.p[me];
        look(w);
        switch (kind) {
            case O_PEACE: return !w.rules(FEUD) && (power[me] < power[from] * 1.3f / t[BOLD] || w.turn - Math.max(q.since[from], w.p[from].since[me]) > 6 + 5 * t[BOLD] || x >= 8 + w.turn / 5);
            case O_SWAP: return q.mood[from] >= 0;
            case O_ALLY: return w.mayAlly(me, from) && q.mood[from] >= 2 && !lone(w, from);
            case O_DEMAND: return power[from] > power[me] * 1.6f && q.threads >= x && t[BOLD] < 1.6f;
            case O_JOIN: return q.mood[from] >= 2 && q.mood[x] <= 0 && !q.ally[x] && power[me] > power[x] * 0.8f / t[BOLD];
            default: return true;
        }
    }
    private int near(World w, int o) { int n = 99; for (World.Town a : w.towns) if (a.owner == me) for (World.Town b : w.towns) if (b.owner == o && w.p[me].seen[b.at]) n = Math.min(n, w.far(a.at, b.at)); return n; }

    // ---- Choices that come by themselves ---------------------------------------------------------------------------------------------------------

    private int way(World w, int age) {
        World.Player q = w.p[me];
        float a, b, c;
        if (age == 1) { a = 1 + 2 * q.folk; b = 1.5f * t[ARMY] * t[BOLD]; c = 1.8f * t[GROW]; }
        else if (age == 2) { a = 0.9f * q.joined * t[TRADE]; b = 0.8f * towns * t[LEARN]; c = (0.9f + 0.45f * towns) * (0.5f + 0.5f * t[ARMY]); }
        else { a = (2 + holding(w)) * t[WONDER]; b = 0; for (World.Town v : w.towns) if (v.owner == me && v.size >= 5) b += 1.1f; c = (2f + w.army(me) * 0.2f) * t[ARMY] * t[BOLD]; }
        return a >= b && a >= c ? 0 : b >= c ? 1 : 2;
    }
    private int holding(World w) { int n = 0; for (int o : w.wonderBy) if (o == me) n++; return n; }
    private int gift(World w, int[] g) {
        int[] c = w.gifts(me, g[1]);
        World.Town v = w.towns.get(g[0]);
        int best = c[0];
        float most = -1;
        for (int k : c) {
            float s;
            switch (k) {
                case G_THREADS: s = World.threadGift(g[1]); break;
                case G_SPEAR: s = w.army(me) < 2 ? 18 : 9; break;
                case G_FOUNDER: s = site(w, v.at) >= 0 ? 22 * t[SPREAD] : 2; break;
                case G_WALL: s = danger(w, v.at) ? 24 : 7; break;
                case G_SHOP: s = 2 * Math.min(16, left); break;
                case G_FOOD: s = 12 + g[1] * 2; break;
                case G_GUARD: s = 19 * t[ARMY]; break;
                case G_STAR: s = 2 * star(w); break;
                case G_FEAST: s = 3 * star(w); break;
                case G_BEAST: s = 60; break;
                case G_TRADE: s = 3 * Math.min(18, left) * t[TRADE]; break;
                case G_LEARN: s = 3.6f * Math.min(18, left) * t[LEARN]; break;
                case G_ARMS: s = 2 * Math.min(18, left) * t[ARMY] * (w.p[me].people == WOLF ? 1.5f : 1); break;
                default: s = 4 + 4 * g[1];
            }
            s = blur(s);
            if (s > most) { most = s; best = k; }
        }
        return best;
    }
    /** What a star is worth in threads: more as the end comes closer. */
    private float star(World w) { int s = w.p[me].stars, top = 1; for (World.Player o : w.p) top = Math.max(top, o.stars); float near = Math.max(w.turn / (float) w.last(), top / (float) Math.max(1, w.goal)); return 5 + 9 * near * near; }

    private int study(World w) {
        int best = -1;
        float most = -1;
        for (int k = 0; k < LEARNINGS; k++) if (w.mayLearn(me, k)) {
            float v = worth(w, k);
            // The fourth opens one of only three lines: look at all that follows, and at what this people likes.
            if (tier(k) == 3 && !q(w, k)) v = v * 0.5f;
            if (k % 6 < 5) v += 0.45f * worth(w, k + 1) * (ideas(k) / (float) (ideas(k) + ideas(k + 1)));
            v = blur(v / (w.learnCost(me, k) + 4));
            if (v > most) { most = v; best = k; }
        }
        return best;
    }
    /** Whether this line is among the best three still to be had. */
    private boolean q(World w, int k) {
        int better = 0;
        float mine = line(w, k / 6);
        for (int l = 0; l < 6; l++) if (l != k / 6 && !w.p[me].knows(l * 6 + 3) && line(w, l) > mine) better++;
        return better < w.lines(me) - w.p[me].lines();
    }
    private float line(World w, int l) { float v = 0; for (int i = 3; i < 6; i++) v += worth(w, l * 6 + i) / (ideas(l * 6 + i)); return v; }
    private int own(World w, int kind) { int n = 0; for (int i = 0; i < w.work.length; i++) if (w.work[i] == kind && w.owner(i) == me) n++; return n; }
    private float worth(World w, int k) {
        World.Player q = w.p[me];
        int n = 0, sea = 0;
        for (int i = 0; i < w.of.length; i++) if (w.of[i] >= 0 && w.owner(i) == me && w.work[i] == 0) { if (w.item[i] != 0 && w.item[i] < SPRING && WORK_NEEDS[World.workOf(w.item[i])] == k) n++; if (w.shore(i)) sea++; }
        boolean war = prey >= 0;
        for (int o = 0; o < w.players; o++) if (o != me && w.war(me, o) && q.met[o]) war = true;
        float a = t[ARMY] * (war ? 2.2f : 1), wonder = 0;
        for (int i = 0; i < w.wonders.length; i++) if (w.wonderBy[i] < 0 && WONDER_NEEDS[w.wonders[i]] == k) wonder = 22 * t[WONDER];
        float v;
        switch (k) {
            case FARMING: v = 16 + 9 * n; break;
            case MILLS: { int f = 0; for (int i = 0; i < w.work.length; i++) if (w.work[i] == FIELD && w.owner(i) == me) f++; v = 14 + 8 * f; break; }
            case WATERING: v = 7 * towns; break;
            case GARDENS: v = 2 * star(w) * towns * 0.6f * t[HONOUR]; break;
            case FEASTS: v = 7 * towns; break;
            case HARVEST: v = 12 * towns; break;
            case HERDING: v = 8 + 9 * n; break;
            case RIDING: v = 24 * a; break;
            case SPINNING: { int f = 0; for (int i = 0; i < w.work.length; i++) if (w.work[i] == PASTURE && w.owner(i) == me) f++; v = 10 + 12 * f; break; }
            case LANCES: v = 34 * a; break;
            case CARAVANS: v = 10 + 14 * q.folk * t[TRADE]; for (int o = 0; o < w.players; o++) if (q.trade[o]) v += 14; break;
            case ELEPHANTS: v = 44 * a; break;
            case HUNTING: v = 12 + 9 * n; break;
            case ARCHERY: v = 20 * a; break;
            case SAWMILLS: v = 14 + 5 * towns; break;
            case AMBUSH: v = 14 * a + 9 * own(w, LODGE); break;
            case LONGBOWS: v = 34 * a; break;
            case FORESTERS: v = 14; for (int i = 0; i < w.work.length; i++) if (w.work[i] == LODGE && w.owner(i) == me) v += 9; break;
            case FISHING: v = (10 + 9 * n + Math.min(20, sea)) * t[SEA] + (closed(w) ? 50 : 0); break;
            case SAILING: v = 12 * t[SEA] * a; break;
            case HARBOURS: v = Math.min(5, sea) * 9 * t[SEA]; break;
            case COMPASS: v = 14 * t[SEA] + (closed(w) ? 30 : 0) + 11 * own(w, NETS); break;
            case WARSHIPS: v = 16 * t[SEA] * a; break;
            case FAR_TRADE: v = 40 * own(w, HARBOUR); break;
            case STONEWORK: v = 13 + 9 * n; break;
            case SHIELDS: v = 22 * a; break;
            case SWORDS: v = 38 * a; break;
            case CATAPULTS: v = 30 * a; break;
            case FORTS: v = 9 * a; break;
            case MASONS: v = 4 * star(w) * towns * 0.5f; break;
            case ROADS: v = 9 + 13 * (towns - 1) * t[TRADE]; break;
            case WRITING: v = (16 + 15 * towns) * t[LEARN]; break;
            case MARKETS: v = (12 + 13 * towns) * t[TRADE]; break;
            case ENVOYS: v = 16 * t[TRADE]; break;
            case THEATRES: v = 3 * star(w) * towns * 0.6f * t[HONOUR]; break;
            default: v = 16 * towns * t[LEARN];
        }
        for (World.Folk f : w.folk) if (f.friend < 0 && f.wish == WISH_BOOK && f.arg == k && q.seen[f.at]) v += 26;
        return v + wonder;
    }
    /** Whether the land at hand has no room left. */
    private boolean closed(World w) { return towns < 3 && w.turn > 8 && site(w, w.towns.get(Math.max(0, w.capital(me))).at) < 0; }

    // ---- Figures -----------------------------------------------------------------------------------------------------------------------------------------

    private boolean units(World w) {
        // Blows first, the best of all; then walks, one figure after another.
        World.Unit bu = null, bt = null;
        float best = 0.3f;
        int from = -1;
        for (int i = 0; i < w.units.size(); i++) {
            World.Unit u = w.units.get(i);
            if (u.owner != me || u.acted || HIT[u.kind] == 0 || u.kind == SCOUT || u.kind == MENDER) continue;
            int[] reach = null;
            for (int k = 0; k < w.units.size(); k++) {
                World.Unit v = w.units.get(k);
                if (v.owner == me || !w.p[me].seen[v.at] || !fight(w, v.owner) && !(v.kind == HUT && raid(w, v))) continue;
                int f = w.far(u.at, v.at);
                if (f > 11) continue;
                if (w.mayHit(u, v)) { float s = blur(blow(w, u, v, u.at)); if (s > best) { best = s; bu = u; bt = v; from = -1; } }
                if (u.moved || u.kind == CATAPULT || f > w.steps(u) * 2 + REACH[u.kind]) continue;
                if (reach == null) reach = w.walk(u);
                int r = REACH[u.kind];
                for (int y = Math.max(0, w.y(v.at) - r); y <= Math.min(w.h - 1, w.y(v.at) + r); y++) for (int x = Math.max(0, w.x(v.at) - r); x <= Math.min(w.w - 1, w.x(v.at) + r); x++) {
                    int j = y * w.w + x;
                    if (reach[j] == 0 || w.wet(j) && !u.afloat() && u.kind != BEAST) continue;
                    float s = blur(blow(w, u, v, j) - 0.2f);
                    if (s > best) { best = s; bu = u; bt = v; from = j; }
                }
            }
        }
        if (bu != null) {
            if (from >= 0) { if (!w.move(bu, from)) { rested[bu.id & 16383] = true; bu.moved = true; } }
            else w.strike(bu, bt);
            return true;
        }
        for (int i = 0; i < w.units.size(); i++) {
            World.Unit u = w.units.get(i);
            if (u.owner != me || u.moved || rested[u.id & 16383]) continue;
            rested[u.id & 16383] = true;
            if (roll() < (1 - skill) * 0.45f) continue;
            if (walk(w, u)) return true;
        }
        return false;
    }
    private boolean raid(World w, World.Unit hut) { return t[BOLD] > 1.4f && w.turn > 10 && power[me] > 110 && w.folkOf(hut.id) != null && w.folkOf(hut.id).friend != me; }

    /** How good a blow is. */
    private float blow(World w, World.Unit u, World.Unit v, int from) {
        int[] c = w.clash(u, v, from);
        float price = COST[Math.min(BEAST, u.kind)] / (float) u.most(), worth = v.owner == w.wild ? 1.0f : v.kind == HUT ? 1.2f : (v.kind < COST.length ? COST[v.kind] : 6) / (float) v.most();
        float s = c[0] * worth - c[1] * price * 0.85f;
        if (c[0] >= v.hearts) s += 2.5f + (v.owner == w.wild ? 2 : 1.5f);
        if (c[1] >= u.hearts) s -= 5;
        int home = w.owner(v.at);
        if (home == me) s += 1.6f;
        if (w.townAt(v.at) >= 0 && w.towns.get(w.townAt(v.at)).owner != me) s += 1.5f + (c[0] >= v.hearts ? 6 : 0);
        s += w.land[from] == FOREST || w.land[from] == HILL ? 0.4f : 0;
        if (w.townAt(u.at) >= 0 && from != u.at && danger(w, u.at)) s -= 4;
        if (u.kind != RIDER && u.kind != ARCHER && u.kind != LONGBOW && u.kind != CATAPULT) s -= crowd(w, u, from) * 0.5f / t[BOLD]; else s -= crowd(w, u, from) * 0.9f;
        if (weak && from != u.at && w.townAt(from) < 0) s -= crowd(w, u, from) * 0.5f;
        return s * (0.7f + 0.3f * t[BOLD]);
    }
    /** Enemies who could strike at a place. */
    private int crowd(World w, World.Unit u, int at) { int n = 0; for (int i = 0; i < w.units.size(); i++) { World.Unit v = w.units.get(i); if (v.owner != me && HIT[v.kind] > 1 && fight(w, v.owner) && w.p[me].seen[v.at] && w.far(v.at, at) <= STEPS[v.kind] + REACH[v.kind]) n++; } return n; }
    private boolean danger(World w, int at) { for (int i = 0; i < w.units.size(); i++) { World.Unit v = w.units.get(i); if (v.owner != me && v.owner != w.wild && HIT[v.kind] > 1 && w.real(v.owner) && fight(w, v.owner) && w.p[me].seen[v.at] && w.far(v.at, at) <= 5) return true; } return false; }

    private boolean walk(World w, World.Unit u) {
        if (u.kind == FOUNDER) {
            int s = site(w, u.at);
            if (s < 0) { int e = w.explore(u); return e >= 0 && w.move(u, e); }
            if (s == u.at) return w.settle(me, u);
            int to = w.stepTo(u, s);
            if (to < 0) { if (w.mayFound(me, u.at)) return w.settle(me, u); return false; }
            boolean ok = w.move(u, to);
            if (ok && w.byId(u.id) != null && u.at == s && w.mayFound(me, s)) w.settle(me, u);
            return ok;
        }
        if (u.kind == SCOUT) { int e = w.explore(u); return e >= 0 && w.move(u, e); }
        if (u.hearts * 2 < u.most() && crowd(w, u, u.at) > 0 || u.hearts * 3 < u.most()) {
            // Home to rest.
            int best = -1, least = 99;
            for (World.Town v : w.towns) if (v.owner == me && w.unit(v.at) == null && w.far(v.at, u.at) < least) { least = w.far(v.at, u.at); best = v.at; }
            if (w.townAt(u.at) >= 0 && w.owner(u.at) == me) return false;
            if (best >= 0) { int to = w.stepTo(u, best); if (to >= 0) return w.move(u, to); }
        }
        // An enemy town, once reached, has to be held.
        int here = w.townAt(u.at);
        if (here >= 0 && w.towns.get(here).owner != me) return false;
        int goal = -1;
        float most = 0.35f;
        int mine = w.owner(u.at) == me ? 1 : 0;
        if (here >= 0) { if ((weak || w.turn > 18 && w.towns.get(here).size > 2) && danger(w, u.at)) return false; int others = 0; for (int d = 0; d < 8; d++) { int j = w.next(u.at, d); if (j >= 0 && w.unit(j) != null && w.unit(j).owner == me && HIT[w.unit(j).kind] > 1) others++; } if (danger(w, u.at) && others == 0) return false; }
        for (World.Town v : w.towns) {
            if (!w.p[me].seen[v.at]) continue;
            float f = w.far(u.at, v.at) + 3, s = 0;
            if (v.owner == me) { if (w.unit(v.at) == null) s = danger(w, v.at) ? 34 : w.turn > 18 ? 5 : 2.4f; }
            else if (fight(w, v.owner)) { World.Unit g = w.unit(v.at); s = (g == null ? 26 : 13 + 14 * (power[me] / (float) Math.max(20, power[v.owner]) - 0.8f)) * t[BOLD] + v.size; if (u.kind == CATAPULT || u.kind == ELEPHANT) s *= 1.2f; if (weak) s *= 0.2f; }
            if (s / f > most) { most = s / f; goal = v.at; }
        }
        for (int i = 0; i < w.units.size(); i++) {
            World.Unit v = w.units.get(i);
            if (v.owner == me || !w.p[me].seen[v.at]) continue;
            float f = w.far(u.at, v.at) + 3, s = 0;
            if (v.kind == NEST) s = u.hearts > 4 && w.turn > 1 ? 9 + (wished(w, v) ? 8 : 0) : 0;
            else if (v.owner == w.wild) s = w.owner(v.at) == me ? 16 : 7;
            else if (v.kind == HUT) s = raid(w, v) ? 10 : 0;
            else if (fight(w, v.owner)) s = (w.owner(v.at) == me ? 18 : weak ? 0 : 6 * t[BOLD]) * (u.hearts * 2 > u.most() ? 1 : 0.5f);
            if (s / f > most) { most = s / f; goal = v.at; }
        }
        for (int i = 0; i < w.item.length; i++) if (w.item[i] >= BALE && w.item[i] <= MAP && w.p[me].seen[i]) { float s = 13f / (w.far(u.at, i) + 2); if (s > most) { most = s; goal = i; } }
        if (goal < 0 && w.turn < w.last() * 0.6f && (here < 0 || towns < 3)) { if (w.p[me].seenCount < w.w * w.h * 0.75f) { int e = w.explore(u); if (e >= 0 && (w.turn < 25 || w.far(e, w.towns.get(Math.max(0, w.capital(me))).at) < 12)) return w.move(u, e); } }
        if (goal < 0 || goal == u.at) return false;
        int[] reach = w.walk(u), far = w.toward(u, goal);
        int to = w.stepTo(u, goal, reach, far);
        if (to < 0) return false;
        // Not alone into a crowd.
        if (crowd(w, u, to) > 1 + friendsNear(w, to) && (w.owner(to) != me || weak && w.townAt(to) < 0)) return false;
        return w.move(u, to);
    }
    private boolean wished(World w, World.Unit nest) { for (World.Folk f : w.folk) if (f.wish == WISH_NEST && f.arg == nest.id && f.friend < 0 && w.p[me].seen[f.at]) return true; return false; }
    private int friendsNear(World w, int at) { int n = 0; for (int i = 0; i < w.units.size(); i++) { World.Unit v = w.units.get(i); if (v.owner == me && HIT[v.kind] > 1 && w.far(v.at, at) <= 3) n++; } return n; }

    // ---- Where to found a town ---------------------------------------------------------------------------------------------------------------------------------

    private float[] sites;
    /** The best place for a town for somebody who stands at a tile, or -1. */
    private int site(World w, int from) {
        if (sites == null) {
            sites = new float[w.w * w.h];
            for (int i = 0; i < sites.length; i++) if (w.p[me].seen[i] && w.mayFound(me, i)) {
                float v = w.item[i] == SPRING ? 7 : 0;
                for (int y = Math.max(0, w.y(i) - 2); y <= Math.min(w.h - 1, w.y(i) + 2); y++) for (int x = Math.max(0, w.x(i) - 2); x <= Math.min(w.w - 1, w.x(i) + 2); x++) {
                    int j = y * w.w + x, f = w.far(i, j);
                    if (!w.p[me].seen[j] || w.of[j] >= 0) continue;
                    if (w.item[j] > 0 && w.item[j] < SPRING) v += f <= 1 ? 1.6f : 0.6f;
                    if (w.item[j] >= DYE) v += w.p[me].dye[w.item[j] - DYE] ? 1 : f <= 1 ? 5 : 2;
                    if (w.land[j] == GRASS && f <= 1) v += 0.25f;
                }
                sites[i] = v > 4 ? v : 0;
            }
        }
        int best = -1;
        float most = 0;
        for (int i = 0; i < sites.length; i++) if (sites[i] > 0 && w.mayFound(me, i)) {
            int f = w.far(from, i);
            if (f > 14) continue;
            float v = sites[i] - 0.75f * f;
            for (int k = 0; k < w.units.size(); k++) { World.Unit u = w.units.get(k); if (u.owner != me && w.p[me].seen[u.at] && w.far(u.at, i) <= 3 && w.war(me, u.owner) && u.kind != NEST) v -= 3; if (u.owner == me && u.kind == FOUNDER && u.at != from && w.far(u.at, i) < f) v -= 4; }
            if (v > most) { most = v; best = i; }
        }
        return best;
    }

    // ---- Threads -------------------------------------------------------------------------------------------------------------------------------------------------

    private int[] roads;
    private float best;
    private int bAt, bKind;
    private void think(World w, int at, int kind, float value, int cost) {
        if (cost <= 0) cost = 1;
        int in = w.plan[at] == kind && w.planBy[at] == me ? w.done[at] : 0;
        float s = blur(value / (cost - in * 0.7f));
        if (cost - in > w.p[me].threads && kind != ROAD) s *= 0.82f;
        if (s > best) { best = s; bAt = at; bKind = kind; }
    }

    private boolean spend(World w) {
        World.Player q = w.p[me];
        if (q.threads <= 0) return false;
        int cap = w.capital(me);
        if (cap < 0) return false;
        best = 0.55f / (1 + Math.max(0, q.threads - 2 * q.income) / (2f * Math.max(8, q.income)));
        bAt = -1;
        float h = Math.min(16, left - 1), st = star(w);
        for (World.Folk f : w.folk) if (f.wish == WISH_GIFT && f.friend < 0 && q.seen[f.at] && q.threads >= w.folkGift(me)) { w.giveFolk(me, f); return true; }
        int army = w.army(me), founders = 0, scouts = 0;
        for (World.Unit u : w.units) if (u.owner == me) { if (u.kind == FOUNDER) founders++; if (u.kind == SCOUT) scouts++; }
        boolean war = prey >= 0;
        float foe = 40 + 6 * w.turn;
        for (int o = 0; o < w.players; o++) if (o != me && w.p[o].alive && q.met[o]) { if (w.war(me, o)) war = true; if (near(w, o) < 12) foe = Math.max(foe, power[o] * (w.war(me, o) ? 1.4f : q.mood[o] < 0 ? 1.05f : 1f)); }
        float need = foe * (war ? Math.max(0.9f, t[ARMY]) : t[ARMY]) / Math.max(20, power[me]);
        if (war && need > 1) need *= need;
        for (int i = 0; i < w.of.length; i++) {
            if (w.of[i] < 0 || w.owner(i) != me) continue;
            int it = w.item[i];
            World.Town v = w.towns.get(w.of[i]);
            if (w.may(me, i, RICH)) { int[] b = MORE[w.work[i]]; think(w, i, RICH, ((b[0] * (v.size >= MOST ? 0 : 1.9f * t[GROW]) + b[1] * 1.7f + b[2] * 1.6f * t[LEARN]) * h * (w.rich[i] ? 2 : 1) + (w.rich[i] ? st : 0)), w.cost(me, i, RICH)); }
            if (w.work[i] != 0 || w.townAt(i) >= 0) continue;
            // Moths come for works that nobody looks after, but that is no reason to leave land bare.
            for (int k = ORCHARD; k < WORKS; k++) {
                if (it != 0 ? World.workOf(it) != k : k < PLOT) continue;
                if (!w.may(me, i, k)) continue;
                int[] b = w.brings(me, i, k);
                float food = v.size >= MOST ? 0 : 1.9f * t[GROW] * (v.size < 5 ? 1.2f : 1);
                float val = (b[0] * food + b[1] * 1.7f + b[2] * 1.6f * t[LEARN]) * h;
                if (k == DYEWORKS && !q.own[it - DYE]) val += 26 * Math.min(1, left / 12f);
                if (k == GARDEN) val += 2 * st * t[HONOUR]; else if (k == THEATRE) val += 3 * st * t[HONOUR]; else if (k == MONUMENT) val += 4 * st;
                if (k == HARBOUR && !v.joined && w.has(cap, HARBOUR)) val += 2 * h;
                if (k == FORT) val = war && danger(w, i) && w.unit(i) != null ? 6 : 0;
                if (v.works + 1 >= v.hands() && k == PLOT) val *= 0.6f;
                think(w, i, k, val, w.cost(me, i, k));
            }
            if (it == 0 && w.land[i] != HILL && !w.wet(i)) for (int s = 0; s < w.wonders.length; s++) {
                if (w.wonderBy[s] >= 0 || !w.may(me, i, Rules.WONDER + w.wonders[s])) continue;
                float val = w.wonderStars() * st + 24 + (w.wonders[s] == LOOM ? 10 * h : w.wonders[s] == STARGAZER ? 6 * h : 1.5f * towns * h);
                think(w, i, Rules.WONDER + w.wonders[s], val * t[WONDER] * (w.land[i] == SAND ? 1.05f : 1), w.cost(me, i, Rules.WONDER + w.wonders[s]));
            }
        }
        for (int k = 0; k < w.towns.size(); k++) {
            World.Town v = w.towns.get(k);
            if (v.owner != me) continue;
            boolean risk = danger(w, v.at);
            if (w.may(me, v.at, WALL)) think(w, v.at, WALL, risk ? 26 : 4 * t[ARMY], w.cost(me, v.at, WALL));
            if (w.may(me, v.at, FEAST)) think(w, v.at, FEAST, (14f * 1.9f / 1.6f) * (v.size > 7 ? 1.1f : 0.8f), w.cost(me, v.at, FEAST));
            if (w.may(me, v.at, FESTIVAL)) think(w, v.at, FESTIVAL, FESTIVAL_STARS * st * t[HONOUR], w.cost(me, v.at, FESTIVAL));
            if (v.fed) continue;
            if (w.may(me, v.at, UNIT + SCOUT) && scouts == 0 && w.turn < w.last() / 2) think(w, v.at, UNIT + SCOUT, 6 * t[EXPLORE], 3);
            if (founders == 0 && left > 14 && w.may(me, v.at, UNIT + FOUNDER) && site(w, v.at) >= 0) think(w, v.at, UNIT + FOUNDER, 56 * t[SPREAD] * Math.min(1, left / 26f), w.cost(me, v.at, UNIT + FOUNDER));
            if (army >= w.room(me)) continue;
            for (int u = 0; u < BEAST; u++) {
                if (u == SCOUT || u == FOUNDER || !w.may(me, v.at, UNIT + u)) continue;
                int c = w.cost(me, v.at, UNIT + u);
                float good = (HEARTS[u] * 0.5f + HIT[u] * 1.9f + BACK[u] * 0.7f + (REACH[u] > 1 ? 3 : 0) + (STEPS[u] > 2 ? 1.5f : 0)) * 1.0f;
                if (u == SHIP || u == WARSHIP) good *= 0.45f * t[SEA] * (war ? 1 : 0.5f);
                if (u == MENDER) good = army > 5 && count(w, MENDER) == 0 ? 9 : 1;
                if (u == CATAPULT) good *= war ? 1.1f : 0.4f;
                int same = count(w, u);
                good *= 1.15f - 0.12f * Math.min(5, same);
                think(w, v.at, UNIT + u, good * need * (risk ? 2.2f : 1) * (w.unit(v.at) == null ? 1 : 0.9f) * 0.95f, c + (army > 2 && !(war && need > 1) ? Math.round(Math.min(10, h) * 0.7f) : 0));
            }
        }
        // The next stretch of road to a town that is not joined yet.
        if (q.knows(ROADS) && towns > 1 && h > 3) {
            if (roads == null) roads = road(w);
            if (roads[0] >= 0 && w.may(me, roads[0], ROAD) && q.threads >= 2) think(w, roads[0], ROAD, 2.2f * h * 1.7f * (q.dye[YELLOW] ? 1.4f : 1), 2 * roads[1]);
        }
        if (bAt < 0) return false;
        if (bKind == ROAD) roads = null;
        int n = w.weave(me, bAt, bKind);
        if (bKind >= UNIT || bKind == TOWN) look(w);
        return n > 0;
    }
    private int count(World w, int kind) { int n = 0; for (World.Unit u : w.units) if (u.owner == me && u.kind == kind) n++; return n; }

    /** The first tile still missing on the shortest way to the nearest town that is not joined, and how many are missing. */
    private int[] road(World w) {
        int n = w.w * w.h, cap = w.towns.get(w.capital(me)).at;
        int[] d = new int[n], from = new int[n], line = new int[n * 6];
        java.util.Arrays.fill(d, 999);
        int a = 0, b = 0;
        d[cap] = 0;
        from[cap] = -1;
        line[b++] = cap;
        while (a < b) {
            int i = line[a++];
            for (int k = 0; k < 8; k++) {
                int j = w.next(i, k);
                if (j < 0 || w.wet(j) || !w.p[me].seen[j] || w.land[j] == HILL && !w.p[me].knows(STONEWORK) || w.owner(j) >= 0 && w.owner(j) != me && !w.friends(me, w.owner(j)) || w.unit(j) != null && w.unit(j).owner != me && !w.road[j]) continue;
                int c = d[i] + (w.road[j] || w.townAt(j) >= 0 ? 0 : 1);
                if (c < d[j] && b < line.length) { d[j] = c; from[j] = i; line[b++] = j; }
            }
        }
        int best = -1, least = 9;
        for (World.Town v : w.towns) if (v.owner == me && !v.joined && d[v.at] > 0 && d[v.at] < least) { least = d[v.at]; best = v.at; }
        for (World.Folk f : w.folk) if (f.friend < 0 && f.wish == WISH_ROAD && w.p[me].seen[f.at]) for (int k = 0; k < 8; k++) { int j = w.next(f.at, k); if (j >= 0 && d[j] > 0 && d[j] < least) { least = d[j]; best = j; } }
        if (best < 0) return new int[]{-1, 0};
        int first = -1;
        for (int i = best; i >= 0; i = from[i]) if (!w.road[i] && w.townAt(i) < 0) first = i;
        return new int[]{first, Math.max(1, least)};
    }
}
