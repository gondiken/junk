package rule.sim;

/**
 * A computer rival. It plays by the player's rules, knows only what it has seen, and does one thing at a time so that it can be watched.
 * Its character is a set of weights.
 */
public final class Mind {
    public static final int GROW = 0, SPREAD = 1, ARMY = 2, LEARN = 3, WONDER = 4, TRADE = 5, BOLD = 6, EXPLORE = 7, SAVE = 8, HONOUR = 9, TRAITS = 10;
    /** All ones is the balanced player. */
    public final float[] t;
    /** 1 plays as well as it can; below that it overlooks things. */
    public final float skill;
    private int dice;
    private final int me;

    public Mind(int me, float[] traits, float skill, int seed) { this.me = me; t = traits; this.skill = skill; dice = seed * 7919 + me; }

    public static float[] even() { float[] f = new float[TRAITS]; java.util.Arrays.fill(f, 1); return f; }

    private float roll() { dice = dice * 1103515245 + 12345; return (dice >>> 8 & 0xffff) / 65536f; }
    /** A less skilled rival sees each choice a little wrongly. */
    private float blur(float v) { return skill >= 1 ? v : v * (1 + (1 - skill) * (roll() * 2.4f - 1.2f)); }

    private float[] pull;
    private int pullTurn = -1;
    private boolean idle;
    private int spendTurn = -1;
    private boolean[] rested = new boolean[4096];

    /** Does the next thing; false when the turn is over (the caller ends it). */
    public boolean step(World w) {
        World.Player q = w.p[me];
        if (!q.gifts.isEmpty()) { w.take(me, gift(w, q.gifts.get(0))); return true; }
        if (pullTurn != w.turn) { java.util.Arrays.fill(rested, false); pullTurn = w.turn; politics(w); idle = false; }
        if (!idle) {
            pull = null;
            // Blows first, then walks: the best of all.
            float best = 0.05f;
            World.Unit bu = null, bt = null;
            int to = -1;
            for (int i = 0; i < w.units.size(); i++) {
                World.Unit u = w.units.get(i);
                if (u.owner != me || rested[u.id & 4095]) continue;
                if (!u.acted) for (int k = 0; k < w.units.size(); k++) {
                    World.Unit v = w.units.get(k);
                    if (v.owner == me || !fight(w, v.owner) || !w.mayHit(u, v)) continue;
                    float s = blur(blow(w, u, v, u.at)) + 0.4f;
                    if (s > best) { best = s; bu = u; bt = v; to = -1; }
                }
                if (u.moved || u.acted) continue;
                if (pull == null) pull = pulls(w);
                int[] l = w.walk(u);
                float here = place(w, u, u.at);
                for (int a = 0; a < l.length; a++) {
                    if (l[a] == 0) continue;
                    float s = place(w, u, a) - here;
                    // What could be struck from there.
                    if (!u.acted) for (int k = 0; k < w.units.size(); k++) {
                        World.Unit v = w.units.get(k);
                        if (v.owner == me || !fight(w, v.owner) || !w.p[me].seen[v.at]) continue;
                        if (w.far(a, v.at) <= (w.land[a] == World.WATER ? 1 : World.REACH[u.kind])) s = Math.max(s, place(w, u, a) - here + blow(w, u, v, a));
                    }
                    s = blur(s);
                    if (s > best) { best = s; bu = u; bt = null; to = a; }
                }
            }
            if (bu != null) {
                if (bt != null) w.strike(bu, bt);
                else if (!w.move(bu, to)) rested[bu.id & 4095] = true;
                return true;
            }
            idle = true;
        }
        return spend(w);
    }

    /** Whether this player is ready to strike that one. */
    private boolean fight(World w, int o) { return (w.rule & World.PEACE) == 0 && (w.war(me, o) || wants == o); }
    private int wants = -1;

    private void politics(World w) {
        wants = -1;
        if ((w.rule & World.PEACE) != 0) return;
        World.Player q = w.p[me];
        float mine = force(w, me);
        for (int o = 0; o < w.players; o++) {
            if (o == me || !w.p[o].alive || !q.met[o]) continue;
            float theirs = force(w, o);
            boolean wild = t[BOLD] >= 2;
            float dare = t[BOLD] * (mine - theirs) - (wild ? 0 : 5) - (wild ? 1.5f : 3) * q.mood[o] + (w.p[o].stars > w.goal * 0.7f && w.p[o].stars > q.stars + 3 ? 6 : 0);
            if (w.turn > (wild ? 4 : 6) && dare > 0 && q.mood[o] < 1 && near(w, o) <= 6) wants = o;
            // A present for whoever is stronger and angry.
            if (w.war(me, o) && theirs > mine * 1.4f + 3 && q.threads >= World.GIFT && t[BOLD] < 1.4f && !q.struck[o]) w.give(me, o);
        }
    }
    private static float force(World w, int who) { float n = 0; for (World.Unit u : w.units) if (u.owner == who) n += World.COST[u.kind] * (0.4f + 0.6f * u.hearts / u.most()); return n; }
    private int near(World w, int o) {
        int n = 99;
        for (World.Town a : w.towns) if (a.owner == me) for (World.Town b : w.towns) if (b.owner == o && w.p[me].seen[b.at]) n = Math.min(n, w.far(a.at, b.at));
        return n;
    }

    /** How good a blow is, in threads. */
    private float blow(World w, World.Unit a, World.Unit b, int from) {
        int[] c = w.clash(a, b, from);
        float va = World.COST[a.kind] / (float) a.most(), vb = World.COST[b.kind] / (float) b.most();
        float s = c[0] * vb * 1.15f - c[1] * va;
        if (c[0] >= b.hearts) s += 2.5f;
        if (c[1] >= a.hearts) s -= 2.5f;
        int k = w.townAt(b.at);
        if (k >= 0 && w.towns.get(k).owner == me) s += 5;
        else if (k >= 0) s += 1 + c[0];
        return s + (t[BOLD] - 1) * 0.5f;
    }

    /** How good it is to stand somewhere. */
    private float place(World w, World.Unit u, int at) {
        float s = pull[at] * (u.hearts <= 1 ? 0.3f : 1);
        int k = w.townAt(at);
        // Danger: what enemies nearby could do.
        float hurt = 0;
        for (int i = 0; i < w.units.size(); i++) {
            World.Unit v = w.units.get(i);
            if (v.owner == me || !w.p[me].seen[v.at] || !(w.war(me, v.owner) || w.p[me].mood[v.owner] < 0)) continue;
            int d = w.far(at, v.at);
            if (d <= World.REACH[v.kind] + World.STEPS[v.kind]) hurt += Math.max(1, World.HIT[v.kind] - w.cover(at, v.kind));
        }
        if (hurt > 0) s -= (hurt >= u.hearts ? 1.6f : 0.5f) * Math.min(hurt, u.hearts) * World.COST[u.kind] / u.most() * (1.4f - 0.4f * t[BOLD]);
        if (k >= 0 && w.towns.get(k).owner == me) {
            float risk = threat(w, at);
            if (risk > 0) s += 3 + risk + (u.kind == World.SHIELD ? 2 : 0);
            else s -= 0.4f;
        } else if (k >= 0 && fight(w, w.towns.get(k).owner)) s += 9 + 2 * w.towns.get(k).size;
        int o = w.owner(at);
        if (o >= 0 && o != me && !fight(w, o)) s -= 2.2f;
        if (u.hearts < u.most() && o == me) s += 0.5f;
        if (w.land[at] == World.WATER) s -= 0.3f;
        return s;
    }

    private float threat(World w, int at) {
        if ((w.rule & World.PEACE) != 0) return 0;
        float n = 0;
        for (int i = 0; i < w.units.size(); i++) {
            World.Unit v = w.units.get(i);
            if (v.owner == me || !w.p[me].seen[v.at]) continue;
            int d = w.far(at, v.at);
            if (d > 3) continue;
            if (w.war(me, v.owner)) n += (4 - d) * 1.2f;
            else if (w.p[me].mood[v.owner] < 1) n += d <= 2 ? 0.6f : 0;
        }
        return n;
    }

    /** A field of attraction over the carpet: springs, finds, bare thread, enemies' towns. */
    private float[] pulls(World w) {
        int n = w.w * w.h;
        float[] f = new float[n];
        World.Player q = w.p[me];
        int left = w.last() - w.turn;
        for (int i = 0; i < n; i++) {
            if (!q.seen[i]) continue;
            float v = 0;
            if (w.item[i] == World.SPRING && w.of[i] < 0) {
                World.Unit u = w.unit(i);
                if (left > 4) v = (u != null && u.owner == me ? 13 : u == null ? 8 : 0) * t[SPREAD] * Math.min(1, left / 10f);
            } else if (w.item[i] >= World.BALE) v = 7;
            int bare = 0;
            for (int d = 0; d < 8; d++) { int j = w.next(i, d); if (j >= 0 && !q.seen[j]) bare++; }
            if (bare > 0) v = Math.max(v, (1.4f + 0.42f * bare) * t[EXPLORE] * (left > 12 ? 1 : 0.5f));
            int k = w.townAt(i);
            if (k >= 0) {
                World.Town to = w.towns.get(k);
                if (to.owner != me && fight(w, to.owner)) v = 9 + to.size;
                if (to.owner == me) v = Math.max(v, threat(w, i) * 1.5f);
            }
            World.Unit e = w.unit(i);
            if (e != null && e.owner != me && w.war(me, e.owner) && w.owner(i) == me) v = Math.max(v, 6);
            f[i] = v;
        }
        // Spreads out from there, a little weaker with every step.
        for (int r = 0; r < 14; r++) {
            boolean more = false;
            for (int i = 0; i < n; i++) {
                if (!q.seen[i] || w.land[i] == World.WATER && !q.knows(World.BOATS) || w.land[i] == World.HILL && !q.knows(World.MASONRY)) continue;
                float b = f[i];
                for (int d = 0; d < 8; d++) { int j = w.next(i, d); if (j >= 0 && f[j] * 0.8f > b && w.unitFree(j, me)) b = f[j] * 0.8f; }
                if (b > f[i] + 0.01f) { f[i] = b; more = true; }
            }
            if (!more) break;
        }
        return f;
    }

    private int gift(World w, int[] g) {
        World.Town c = w.towns.get(g[0]);
        int[] two = World.gifts(g[1]);
        boolean danger = threat(w, c.at) > 0, full = w.army(me) >= w.room(me) + 1;
        int pick;
        switch (g[1]) {
            case 2: pick = w.last() - w.turn < 4 ? 1 : 0; if (!danger && w.army(me) < 2 && w.turn < 8) pick = 1; break;
            case 3: pick = danger ? 1 : 0; break;
            case 4: pick = danger && !full ? 1 : 0; break;
            default: pick = 0;
        }
        return two[pick];
    }

    // ---- Spending -------------------------------------------------------------------------------------------------------------------

    public static float worth = 0.105f;
    /** What a thread each turn is worth from now to the end, in stars. */
    private float flow(World w) { return Math.max(0, w.last() - w.turn - 1) * worth; }

    /** What one more food is worth to a town. */
    private float meal(World w, int town) {
        World.Town c = w.towns.get(town);
        if (c.size >= World.MOST) return 0;
        float rise = 1 + flow(w) * (c.size == 5 ? 0 : 1) + (c.size == 2 ? 0.8f : 0.35f) + (c.size >= 4 ? 1 : 0);
        return rise / c.need() * (1 + 0.10f * c.food);
    }

    private int bestAt, bestKind;
    private float bestRate;
    private void offer(World w, int at, int kind, float worth, float cost) {
        if (worth <= 0) return;
        float r = blur(worth / Math.max(0.5f, cost));
        if (r > bestRate) { bestRate = r; bestAt = at; bestKind = kind; }
    }

    /** What it would do next with its threads: {tile or -1 for a pattern, kind}, or null. Nothing is changed. */
    public int[] idea(World w) { return choose(w) ? new int[]{bestAt, bestKind} : null; }

    private boolean spend(World w) {
        if (w.p[me].threads < 1 || !choose(w)) return false;
        return bestAt == -1 ? w.learn(me, bestKind) : w.weave(me, bestAt, bestKind);
    }

    private boolean choose(World w) {
        World.Player q = w.p[me];
        int n = w.w * w.h, left = w.last() - w.turn;
        bestRate = 0.02f;
        bestAt = -2;
        for (int i = 0; i < n; i++) {
            if (!q.seen[i]) continue;
            if (w.owner(i) == me) {
                int c = w.of[i];
                for (int k = World.WORK; k <= World.PLOT; k++) {
                    if (k == World.TOWN || k == World.ROAD || !w.may(me, i, k)) continue;
                    float v = 0;
                    if (k == World.WORK || k == World.MILL || k == World.FEAST || k == World.PLOT) v = w.food(i, k) * meal(w, c) * t[GROW];
                    if (k == World.WORK && w.item[i] == World.WHEAT && q.knows(World.MILLS)) v += 0.3f;
                    if (k == World.PLOT) for (int d = 0; d < 8; d++) { int j = w.next(i, d); if (j >= 0 && w.work[j] == World.MILL && w.of[j] == c) v += meal(w, c); }
                    if (k == World.BAZAAR) v = w.market(me) * flow(w) * t[TRADE];
                    if (k == World.GARDEN) v = 2;
                    if (k == World.WALL) v = threat(w, i) * 0.35f + 0.2f;
                    int cost = w.cost(me, i, k) - (w.plan[i] == k && w.planOwner(i) == me ? w.done[i] : 0);
                    offer(w, i, k, v, cost);
                }
                for (int s = 0; s < 3; s++) {
                    int k = World.WONDER + w.wonders[s];
                    if (w.wonderBy[s] >= 0 || !w.may(me, i, k)) continue;
                    // One place only: where it was begun, or the poorest tile.
                    boolean begun = false, here = w.plan[i] == k;
                    for (int j = 0; j < n; j++) if (w.plan[j] == k && w.planOwner(j) == me) begun = true;
                    if (begun && !here) continue;
                    int cost = World.WONDER_COST - (here ? w.done[i] : 0);
                    if (cost > left * Math.max(1, q.income)) continue;
                    offer(w, i, k, (w.wonderStars() + 0.8f + (w.wonders[s] == World.LOOM ? 3 * flow(w) : w.wonders[s] == World.INN ? q.joined * flow(w) : 0.4f)) * t[WONDER], cost + (w.land[i] == World.FOREST ? 0 : 0.2f));
                }
                if (w.townAt(i) >= 0) soldiers(w, i, left);
            }
            if (w.may(me, i, World.TOWN)) {
                int good = 0;
                for (int d = 0; d < 8; d++) { int j = w.next(i, d); if (j >= 0 && w.item[j] != 0) good++; }
                float v = (1 + 1.2f * flow(w) + 0.22f * good) * t[SPREAD] * (left > 3 ? 1 : 0.6f);
                offer(w, i, World.TOWN, v * 1.6f, w.cost(me, i, World.TOWN) - (w.plan[i] == World.TOWN && w.planOwner(i) == me ? w.done[i] : 0));
            }
        }
        if (q.knows(World.ROADS)) roads(w);
        for (int k = 0; k < World.LEARNINGS; k++) if (w.mayLearn(me, k)) offer(w, -1, k, lesson(w, k) * t[LEARN], w.learnCost(me, k) - q.learn[k]);
        return bestAt != -2;
    }

    private void soldiers(World w, int at, int left) {
        World.Player q = w.p[me];
        if (left < 2) return;
        float danger = threat(w, at);
        int army = w.army(me);
        boolean war = wants >= 0, hot = false;
        for (int o = 0; o < w.players; o++) if (o != me && w.p[o].alive && w.war(me, o)) war = true;
        for (int o = 0; o < w.players; o++) if (o != me && w.p[o].alive && q.met[o] && q.mood[o] < 1) hot = true;
        for (int k = 0; k < World.UNITS; k++) {
            if (!w.may(me, at, World.UNIT + k)) continue;
            float v = danger * (k == World.SHIELD ? 0.5f : 0.36f);
            // Hands to found towns and to look around with.
            int springs = 0;
            for (int i = 0; i < w.item.length; i++) if (q.seen[i] && w.item[i] == World.SPRING && w.of[i] < 0) springs++;
            if (left > 6 && army < 2 + Math.min(3, springs)) v += (0.9f + 0.4f * Math.min(3, springs)) * t[SPREAD];
            if (left > 10 && army < 3) v += 1.0f * t[EXPLORE];
            if (war) v += (1.5f + (k == World.ELEPHANT ? 2.2f : k == World.ARCHER ? 0.5f : 0)) * t[ARMY];
            else if (hot && army < w.count(me) + 2) v += 1.2f * t[ARMY];
            else v += 0.25f * t[ARMY] * (t[BOLD] - 0.6f) * 2;
            offer(w, at, World.UNIT + k, v, w.cost(me, at, World.UNIT + k) - (w.plan[at] == World.UNIT + k ? w.done[at] : 0));
        }
    }

    /** The first tile of the shortest road that would join another town, by tiles still missing. */
    private void roads(World w) {
        World.Player q = w.p[me];
        int cap = w.capital(me);
        if (cap < 0) return;
        int n = w.w * w.h;
        int[] d = new int[n], from = new int[n];
        java.util.Arrays.fill(d, 999);
        // Everything joined to the capital costs nothing.
        java.util.ArrayDeque<Integer> line = new java.util.ArrayDeque<Integer>();
        for (World.Town c : w.towns) if (c.owner == me && c.joined || c.at == w.towns.get(cap).at) { d[c.at] = 0; from[c.at] = -1; line.add(c.at); }
        while (!line.isEmpty()) {
            int i = line.poll();
            for (int k = 0; k < 8; k++) {
                int j = w.next(i, k);
                if (j < 0 || !q.seen[j] || w.land[j] == World.WATER || w.land[j] == World.HILL && !q.knows(World.MASONRY)) continue;
                int o = w.owner(j), c = w.townAt(j);
                if (o >= 0 && o != me && c < 0 && !w.friends(me, o) && !w.road[j]) continue;
                if (o >= 0 && o != me && c >= 0 && (w.p[me].mood[o] < 0 || w.p[o].mood[me] < 0)) continue;
                int s = d[i] + (w.road[j] || c >= 0 ? 0 : 1);
                if (s < d[j]) { d[j] = s; from[j] = i; if (s == d[i]) line.addFirst(j); else line.add(j); }
            }
        }
        for (World.Town c : w.towns) {
            if (d[c.at] >= 999 || d[c.at] == 0) continue;
            boolean mine = c.owner == me;
            if (mine && c.joined || !mine && q.trade[c.owner]) continue;
            float v = (mine ? 1 : 2.6f) * flow(w) + 0.3f;
            if (mine && q.joined == 2 && w.honour[World.H_ROAD] != me) v += t[HONOUR];
            // Work back to the first missing tile.
            int first = -1;
            for (int i = c.at; i >= 0; i = from[i]) if (!w.road[i] && w.townAt(i) < 0) first = i;
            if (first >= 0 && w.may(me, first, World.ROAD)) offer(w, first, World.ROAD, v * t[TRADE], d[c.at]);
        }
    }

    /** What a pattern would be worth, in stars. */
    private float lesson(World w, int k) {
        World.Player q = w.p[me];
        float v = 0, f = flow(w);
        int plain = 0, left = w.last() - w.turn;
        for (int i = 0; i < w.item.length; i++) {
            if (w.owner(i) != me || w.work[i] != 0 || w.townAt(i) >= 0) continue;
            if (w.land[i] == World.GRASS && w.item[i] == 0) plain++;
            if (w.item[i] != 0 && World.pattern(w.item[i]) == k && k < 6) v += (w.item[i] == World.WHEAT || w.item[i] == World.STONE ? 1.0f : 0.55f) * meal(w, w.of[i]);
        }
        int towns = w.count(me);
        int others = 0;
        for (int o = 0; o < w.players; o++) if (o != me && w.p[o].alive && q.met[o] && q.mood[o] >= 0) others++;
        switch (k) {
            case World.ROADS: v += Math.max(0, towns - 1 + others * 1.6f) * f * 0.8f * t[TRADE] + (towns >= 3 ? 0.8f : 0.1f); break;
            case World.BOATS: v += 0.2f + bareWater(w) * 0.12f * t[EXPLORE]; break;
            case World.HUNTING: v += 0.15f; break;
            case World.MASONRY: v += 0.15f; break;
            case World.HERDING: v += 0.15f * t[ARMY]; break;
            case World.FARMING: v += 0.15f; break;
            case World.MILLS: { float m = 0; for (int i = 0; i < w.towns.size(); i++) if (w.towns.get(i).owner == me) m += meal(w, i); v += m * Math.min(2.2f, 0.35f * plain / Math.max(1, towns) + 0.6f) * 0.8f; break; }
            case World.RIDING: v += 0.6f * t[ARMY]; break;
            case World.ARCHERY: v += 0.7f * t[ARMY]; break;
            case World.SAILING: v += 0.1f; break;
            case World.SHIELDS: v += 0.6f * t[ARMY]; break;
            case World.MARKETS: v += Math.min(4, q.joined) * f * towns * 0.5f * t[TRADE]; break;
            case World.GARDENS: v += plain > 0 ? towns * 1.1f : 0; break;
            case World.FEASTS: { float m = 0; for (int i = 0; i < w.towns.size(); i++) if (w.towns.get(i).owner == me) m += meal(w, i); v += m * 0.8f; break; }
            case World.ELEPHANTS: v += (wants >= 0 ? 2 : 0.4f) * t[ARMY]; break;
            default:
        }
        // What it opens later on.
        for (int s = 0; s < 3; s++) if (w.wonderBy[s] < 0) {
            int need = World.WONDER_NEEDS[w.wonders[s]];
            if (need == k) v += 1.4f * t[WONDER];
            else if (need < World.LEARNINGS && World.BEFORE[need] == k) v += 0.5f * t[WONDER];
        }
        if (k < 6) v += 0.02f * left;
        int mine = Integer.bitCount(q.known), top = 0;
        for (int o = 0; o < w.players; o++) if (o != me) top = Math.max(top, Integer.bitCount(w.p[o].known));
        if (w.honour[World.H_BOOK] != me && mine + 1 >= 5 && mine + 1 > top) v += 1.6f * t[HONOUR];
        else if (mine >= top - 1 && mine >= 3) v += 0.3f * t[HONOUR];
        return v;
    }
    private int bareWater(World w) { int n = 0; for (int i = 0; i < w.land.length; i++) if (w.p[me].seen[i] && w.land[i] == World.WATER) for (int d = 0; d < 4; d++) { int j = w.next(i, d); if (j >= 0 && !w.p[me].seen[j]) { n++; break; } } return n; }
}
