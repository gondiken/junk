package tide.sim;

import java.util.ArrayList;

/**
 * One battle from start to end at 30 fixed steps a second. There is no chance in it: the same two boards always give
 * the same result, and swapping the sides gives the mirrored result.
 */
public final class Battle {
    public static final float DT = 1 / 30f;
    /** From this second on the tide rises and slowly wears everyone down, so no battle can go on forever. */
    public static final float TIDE = 28;
    public static final float WIDE = 4.9f, LONG = 6.2f;
    /** How far the helpers reach: the places next to theirs, and the one before or behind. */
    public static final float NEAR = 3.0f;
    public static final float[] RANK_HP = {0, 1, 2, 3}, RANK_DMG = {0, 1, 1.9f, 2.8f};
    /** Whoever has grown also takes up more room. */
    public static final float[] RANK_WIDE = {0, 1.14f, 1.36f, 1.56f};

    public final Unit[][] team = new Unit[2][];
    public final ArrayList<Shot> shots = new ArrayList<Shot>();
    public float time;
    public boolean over;
    /** 0 or 1 for the side that won, -1 for a draw. */
    public int winner = -1;
    /** What each place of each side did, for the summary. */
    public final float[][] dealt = new float[2][Board.SLOTS], taken = new float[2][Board.SLOTS], mended = new float[2][Board.SLOTS];
    /** Who did how much to whom: side, its place, the place on the other side. */
    public final float[][][] by = new float[2][Board.SLOTS][Board.SLOTS];
    private final int[][] charms;
    private final int[] fallen = new int[2];

    /** Told about things worth showing or hearing. */
    public interface Watcher {
        void on(int event, Unit u, float x, float z, float amount);
    }
    public static final int ATTACK = 0, HIT = 1, FALL = 2, PUFF = 3, SPARK = 4, MEND = 5, SHELL = 6, BACK_UP = 7, SPLASH = 8,
            INK = 9, PULL = 10, LAND = 11, SHOOT = 12, STING = 13, VENOM = 14, BLOCK = 15, PRICK = 16;
    public Watcher watcher;

    public Battle(Board mine, Board theirs, int[] myCharms, int[] theirCharms) {
        charms = new int[][]{myCharms, theirCharms};
        team[0] = muster(mine, 0);
        team[1] = muster(theirs, 1);
        for (int s = 0; s < 2; s++)
            for (Unit u : team[s]) if (u.k.id == Kind.FLYER) leap(u, team[1 - s]);
    }

    public boolean has(int side, int charm) {
        for (int c : charms[side]) if (c == charm) return true;
        return false;
    }

    /** Where the members of a group stand around their place. */
    public static void spot(int count, int i, float[] out) {
        out[0] = out[1] = 0;
        if (count == 2) out[0] = i == 0 ? -0.52f : 0.52f;
        else if (count == 3) {
            out[0] = i == 0 ? 0 : i == 1 ? -0.66f : 0.66f;
            out[1] = i == 0 ? -0.46f : 0.38f;
        } else if (count > 3 && i > 0) {
            // A ring around the middle one.
            float[] c = {1, 0.5f, -0.5f, -1, -0.5f, 0.5f}, s = {0, 0.866f, 0.866f, 0, -0.866f, -0.866f};
            out[0] = c[i - 1] * 0.7f;
            out[1] = s[i - 1] * 0.7f;
        }
    }

    private Unit[] muster(Board b, int side) {
        ArrayList<Unit> l = new ArrayList<Unit>();
        float[] o = new float[2];
        for (int slot = 0; slot < Board.SLOTS; slot++) {
            if (b.kind[slot] < 0) continue;
            Kind k = Kind.ALL[b.kind[slot]];
            int row = slot / Board.COLS;
            for (int i = 0; i < k.count; i++) {
                Unit u = new Unit();
                u.radius = k.radius * RANK_WIDE[b.rank[slot]];
                u.k = k; u.side = side; u.slot = slot; u.rank = b.rank[slot]; u.index = i;
                spot(k.count, i, o);
                float z = Board.z(slot) + o[1];
                u.x = Board.x(slot) + o[0];
                u.z = side == 0 ? z : -z;
                u.face = u.pface = side == 0 ? -1 : 1;
                u.px = u.x; u.pz = u.z;
                float extra = u.rank > 1 && has(side, Charm.BUTTON) ? 1.08f : 1;
                float h = RANK_HP[u.rank] * extra, d = RANK_DMG[u.rank] * extra;
                if (row == 0 && has(side, Charm.PEBBLE)) h *= 1.12f;
                if (has(side, Charm.ANCHOR)) { h *= 1.05f; u.fixed = true; }
                if (!k.ranged() && has(side, Charm.HOOK)) d *= 1.10f;
                if (k.count > 1 && has(side, Charm.NET)) d *= 1.10f;
                if (row == Board.ROWS - 1 && has(side, Charm.CORK)) u.takeK = 0.85f;
                if (has(side, Charm.SPOON)) u.healK = 1.35f;
                u.maxHp = u.hp = k.hp * h;
                u.damageK = d;
                u.damage = k.damage * d;
                u.range = k.range + (k.ranged() && !k.still() && has(side, Charm.GLASS) ? 0.9f : 0);
                if (k.id == Kind.HERMIT) u.shell = u.maxShell = 220 * h;
                u.cool = k.period * 0.35f;
                u.special = k.id == Kind.OCTOPUS ? 0.8f : k.id == Kind.CUTTLE ? 1.2f : 0;
                if (k.still()) u.fixed = true;
                l.add(u);
            }
        }
        return l.toArray(new Unit[0]);
    }

    private static float dist(Unit a, Unit b) {
        float dx = a.x - b.x, dz = a.z - b.z;
        return (float) Math.sqrt(dx * dx + dz * dz);
    }

    /** Distance between the edges of two creatures. */
    private static float gap(Unit a, Unit b) {
        return dist(a, b) - a.radius - b.radius;
    }

    private static Unit nearest(Unit u, Unit[] foes) {
        Unit best = null;
        float d = 1e9f;
        for (Unit f : foes) {
            if (!f.here) continue;
            float g = gap(u, f);
            // A small preference for whoever is already the target keeps creatures from dithering.
            if (f == u.target) g -= 0.5f;
            if (g < d - 1e-4f) { d = g; best = f; }
        }
        return best;
    }

    private static Unit farthest(Unit u, Unit[] foes, float within) {
        Unit best = null;
        float d = -1;
        for (Unit f : foes) {
            if (!f.here) continue;
            float g = gap(u, f);
            if (g <= within && g > d + 1e-4f) { d = g; best = f; }
        }
        return best;
    }

    /** Flying fish come down beside the enemy who stands farthest back. */
    private void leap(Unit u, Unit[] foes) {
        Unit best = null;
        float d = -1;
        for (Unit f : foes) {
            float z = Math.abs(f.z) * 10 - Math.abs(f.x - u.x);
            if (z > d + 1e-4f) { d = z; best = f; }
        }
        if (best == null) return;
        u.leap = 0;
        u.leapX0 = u.x; u.leapZ0 = u.z;
        u.leapX1 = clamp(best.x + (u.index - 1) * 0.6f, WIDE);
        u.leapZ1 = clamp(best.z + (best.z > 0 ? 0.75f : -0.75f), LONG);
    }

    private static float clamp(float v, float m) {
        return v < -m ? -m : v > m ? m : v;
    }

    private void say(int e, Unit u, float x, float z, float a) {
        if (watcher != null) watcher.on(e, u, x, z, a);
    }

    /** Close: spines answer and shells protect. Shot: raised claws protect. Raw: nothing protects. */
    private static final int CLOSE = 0, SHOT = 1, RAW = 2;

    private void hurt(Unit from, Unit to, float amount, int how) {
        if (!to.here) return;
        float a = amount;
        if (how != RAW) {
            a *= to.takeK * (1 - to.guardAura);
            if (how == SHOT && to.k.id == Kind.CRAB) {
                a *= 0.6f;
                say(BLOCK, to, to.x, to.z, a);
            }
        }
        if (how == CLOSE && to.k.id == Kind.URCHIN && from != null && from.k.id != Kind.URCHIN) {
            from.hurt += a * 0.4f;
            dealt[to.side][to.slot] += a * 0.4f;
            by[to.side][to.slot][from.slot] += a * 0.4f;
            say(PRICK, to, from.x, from.z, a * 0.4f);
        }
        if (how != RAW && (from == null || from.k.id != Kind.MANTIS)) to.shellHurt += a;
        else to.hurt += a;
        if (from != null) {
            dealt[from.side][from.slot] += a;
            by[from.side][from.slot][to.slot] += a;
        }
        if (how != RAW || amount > 5) {
            to.sinceHit = 0;
            say(HIT, to, to.x, to.z, a);
        }
    }

    private void push(Unit u, float dx, float dz) {
        if (u.fixed) return;
        u.pushX += dx;
        u.pushZ += dz;
    }

    public void step() {
        if (over) return;
        time += DT;
        for (int s = 0; s < 2; s++) for (Unit u : team[s]) u.here = u.up() && u.leap < 0;
        for (int s = 0; s < 2; s++) auras(s);
        for (int s = 0; s < 2; s++) for (Unit u : team[s]) think(u, team[1 - s], team[s]);
        for (int i = 0; i < shots.size(); i++) {
            Shot h = shots.get(i);
            h.t += DT;
            if (h.to != null && h.to.alive) { h.x1 = h.to.x; h.z1 = h.to.z; }
            if (h.t >= h.time) {
                land(h);
                shots.remove(i--);
            }
        }
        for (int s = 0; s < 2; s++) for (Unit u : team[s]) move(u);
        for (int s = 0; s < 2; s++) for (Unit u : team[s]) settle(u);
        after();
        int a = living(0), b = living(1);
        if (a == 0 || b == 0) {
            over = true;
            winner = a > 0 ? 0 : b > 0 ? 1 : -1;
        }
    }

    public int living(int side) {
        int n = 0;
        for (Unit u : team[side]) if (u.alive) n++;
        return n;
    }

    /** Share of a side's starting health that is left. */
    public float health(int side) {
        float h = 0, m = 0;
        for (Unit u : team[side]) {
            m += u.maxHp;
            if (u.alive) h += Math.max(0, u.down > 0 ? u.maxHp * 0.5f : u.hp);
        }
        return m == 0 ? 0 : h / m;
    }

    private void auras(int s) {
        for (Unit u : team[s]) u.hasteAura = u.guardAura = u.regenAura = 0;
        for (Unit a : team[s]) {
            int id = a.k.id;
            if (!a.up() || id != Kind.TURTLE && id != Kind.SEAHORSE && id != Kind.KELP) continue;
            for (Unit u : team[s]) {
                if (u == a && id != Kind.KELP || !u.alive || dist(a, u) > NEAR) continue;
                if (id == Kind.TURTLE) u.guardAura = Math.max(u.guardAura, 0.15f + 0.05f * a.rank);
                else if (id == Kind.SEAHORSE) u.hasteAura = Math.max(u.hasteAura, 0.17f + 0.08f * a.rank);
                else {
                    float r = 60 * a.damageK * a.healK;
                    if (r > u.regenAura) u.regenAura = r;
                    if (u.up() && u.hp < u.maxHp) mended[s][a.slot] += r * DT;
                }
            }
        }
    }

    /** How fast this creature acts just now. */
    private float pace(Unit u) {
        float p = 1 + u.hasteAura;
        if (time < 5 && has(u.side, Charm.BELL)) p += 0.25f;
        if (has(u.side, Charm.LANTERN)) p += Math.min(0.24f, 0.08f * fallen[u.side]);
        if (u.k.id == Kind.HERMIT && u.shell <= 0) p += 0.6f;
        if (u.slow > 0) p *= 0.65f;
        return p;
    }

    private void think(Unit u, Unit[] foes, Unit[] friends) {
        u.nx = u.nz = 0;
        u.moving = 0;
        u.sinceAttack += DT;
        u.sinceHit += DT;
        if (!u.alive) {
            u.sinceFall += DT;
            return;
        }
        if (u.down > 0) {
            u.down -= DT;
            if (u.down <= 0) {
                u.hp = u.maxHp * 0.5f;
                say(BACK_UP, u, u.x, u.z, 0);
            }
            return;
        }
        if (u.leap >= 0) {
            u.leap += DT / 1.1f;
            float t = Math.min(1, u.leap);
            u.nx = u.leapX0 + (u.leapX1 - u.leapX0) * t - u.x;
            u.nz = u.leapZ0 + (u.leapZ1 - u.leapZ0) * t - u.z;
            if (t >= 1) {
                u.leap = -1;
                say(LAND, u, u.leapX1, u.leapZ1, 0);
            }
            return;
        }
        float pace = pace(u);
        if (u.slow > 0) u.slow -= DT;
        if (u.venomTime > 0) {
            u.venomTime -= DT;
            hurt(u.venomFrom, u, u.venom * DT, RAW);
            if (u.venomTime <= 0) u.venom = 0;
        }
        if (time > TIDE) u.hurt += u.maxHp * DT * 0.02f * (1 + (time - TIDE) * 0.25f);
        if (u.regenAura > 0) u.heal += u.regenAura * DT;
        if (u.k.damage == 0) return;

        if (u.wind > 0) {
            u.wind -= DT * pace;
            if (u.wind <= 0) strike(u, foes);
            return;
        }
        u.cool -= DT * pace;

        if (u.k.id == Kind.JELLY) {
            Unit hurtMost = null;
            float worst = 0.985f;
            for (Unit f : friends) {
                if (f == u || !f.here || f.k.id == Kind.DRIFTWOOD) continue;
                float share = f.hp / f.maxHp;
                if (share < worst - 1e-5f && gap(u, f) < 9) { worst = share; hurtMost = f; }
            }
            if (hurtMost != null) {
                u.aim = hurtMost;
                if (gap(u, hurtMost) > u.range) walk(u, hurtMost.x, hurtMost.z, pace);
                else if (u.cool <= 0) {
                    float h = 70 * u.damageK * u.healK;
                    hurtMost.heal += h;
                    mended[u.side][u.slot] += Math.min(h, hurtMost.maxHp - hurtMost.hp);
                    u.cool = u.k.period;
                    u.sinceAttack = 0;
                    say(MEND, hurtMost, hurtMost.x, hurtMost.z, h);
                }
                return;
            }
        }
        if (u.k.id == Kind.OCTOPUS) {
            u.special -= DT * pace;
            if (u.special <= 0) {
                Unit f = farthest(u, foes, 5.5f);
                if (f != null && gap(u, f) > 1.6f) {
                    u.special = 5.5f;
                    float d = dist(u, f), want = u.radius + f.radius + 0.6f, m = f.fixed ? 0 : d - want;
                    push(f, (u.x - f.x) / d * m, (u.z - f.z) / d * m);
                    hurt(u, f, 30 * u.damageK, SHOT);
                    u.target = f;
                    u.sinceAttack = 0;
                    say(PULL, u, f.x, f.z, 0);
                } else u.special = 0.3f;
            }
        }
        if (u.k.id == Kind.CUTTLE) {
            u.special -= DT * pace;
            if (u.special <= 0) {
                Unit best = null;
                int most = 0;
                for (Unit f : foes) {
                    if (!f.here || gap(u, f) > 5.2f) continue;
                    int n = 0;
                    for (Unit g : foes) if (g.here && dist(f, g) < 1.8f) n += g.k.count > 3 ? 1 : 3;
                    if (n > most) { most = n; best = f; }
                }
                if (best != null) {
                    u.special = 4.4f;
                    shoot(u, best, Shot.INK, 0, 7);
                } else u.special = 0.3f;
            }
        }

        Unit t = u.k.id == Kind.ARCHER ? farthest(u, foes, u.range) : nearest(u, foes);
        if (t == null && u.k.id == Kind.ARCHER) t = nearest(u, foes);
        u.target = t;
        if (t == null) return;
        u.aim = t;
        if (gap(u, t) > u.range) {
            if (!u.k.still()) walk(u, t.x, t.z, pace);
        } else if (u.cool <= 0) {
            u.wind = u.k.id == Kind.MANTIS ? 0.45f : 0.16f;
            u.sinceAttack = 0;
            say(ATTACK, u, u.x, u.z, 0);
        }
    }

    private void walk(Unit u, float x, float z, float pace) {
        float dx = x - u.x, dz = z - u.z, d = (float) Math.sqrt(dx * dx + dz * dz) + 1e-6f;
        float v = u.k.speed * pace * DT;
        u.nx = dx / d * v;
        u.nz = dz / d * v;
        u.moving = 1;
    }

    private void shoot(Unit u, Unit t, int type, float damage, float speed) {
        Shot s = new Shot();
        s.type = type;
        s.from = u;
        s.to = type == Shot.PEBBLE || type == Shot.INK ? null : t;
        s.x0 = u.x; s.z0 = u.z;
        s.x1 = t.x; s.z1 = t.z;
        s.damage = damage;
        s.time = Math.max(0.12f, dist(u, t) / speed);
        shots.add(s);
        say(SHOOT, u, u.x, u.z, type);
    }

    private void strike(Unit u, Unit[] foes) {
        u.wind = 0;
        u.cool = u.k.period - (u.k.id == Kind.MANTIS ? 0.45f : 0.16f);
        Unit t = u.target;
        switch (u.k.id) {
            case Kind.ANEMONE:
                for (Unit f : foes) if (f.here && gap(u, f) <= u.range) hurt(u, f, u.damage, SHOT);
                say(STING, u, u.x, u.z, u.range);
                return;
            case Kind.OCTOPUS: {
                int n = 0;
                if (t != null && t.here && gap(u, t) <= u.range + 0.6f) { hurt(u, t, u.damage, CLOSE); n++; }
                for (Unit f : foes) if (n < 3 && f != t && f.here && gap(u, f) <= u.range) { hurt(u, f, u.damage, CLOSE); n++; }
                return;
            }
            default:
        }
        if (t == null || !t.here) return;
        switch (u.k.id) {
            case Kind.SHRIMP: shoot(u, t, Shot.BUBBLE, u.damage, 9); return;
            case Kind.ARCHER: shoot(u, t, Shot.JET, u.damage, 14); return;
            case Kind.WHELK: shoot(u, t, Shot.PEBBLE, u.damage, 6.5f); return;
            case Kind.SLUG: shoot(u, t, Shot.VENOM, u.damage, 8); return;
            case Kind.CUTTLE: case Kind.SEAHORSE: case Kind.JELLY: shoot(u, t, Shot.DART, u.damage, 9); return;
            case Kind.EEL: {
                Unit at = t, second = null;
                float d = u.damage;
                for (int i = 0; i < 3 && at != null; i++) {
                    hurt(u, at, d, SHOT);
                    say(SPARK, i == 0 ? u : second, at.x, at.z, i);
                    Unit next = null;
                    float best = 2.4f;
                    for (Unit f : foes) {
                        if (!f.here || f == at || f == t || f == second) continue;
                        float g = gap(at, f);
                        if (g < best - 1e-4f) { best = g; next = f; }
                    }
                    second = at;
                    at = next;
                    d *= 0.85f;
                }
                return;
            }
            default:
                if (gap(u, t) <= u.range + 0.7f) hurt(u, t, u.damage, CLOSE);
        }
    }

    private void land(Shot s) {
        Unit[] foes = team[1 - s.from.side];
        if (s.type == Shot.PEBBLE) {
            for (Unit f : foes) {
                if (!f.here) continue;
                float dx = f.x - s.x1, dz = f.z - s.z1;
                if ((float) Math.sqrt(dx * dx + dz * dz) - f.radius < 1.25f) hurt(s.from, f, s.damage, SHOT);
            }
            say(SPLASH, s.from, s.x1, s.z1, 1.25f);
        } else if (s.type == Shot.INK) {
            for (Unit f : foes) {
                float dx = f.x - s.x1, dz = f.z - s.z1;
                if (f.here && (float) Math.sqrt(dx * dx + dz * dz) < 1.9f) f.slow = 2.6f + 0.4f * s.from.rank;
            }
            say(INK, s.from, s.x1, s.z1, 1.9f);
        } else if (s.to != null && s.to.here) {
            hurt(s.from, s.to, s.damage, SHOT);
            if (s.type == Shot.VENOM) {
                // A stronger dose replaces a weaker one; both slugs of a pair add up.
                s.to.venom = Math.min(s.to.venom + 18 * s.from.damageK, 54 * s.from.damageK);
                s.to.venomTime = 4;
                s.to.venomFrom = s.from;
                say(VENOM, s.to, s.x1, s.z1, 0);
            }
        }
    }

    /** Keeps bodies apart and works out where everyone goes, using only positions from before this step. */
    private void move(Unit u) {
        if (!u.up() || u.leap >= 0 || u.fixed && u.k.still()) return;
        float ax = 0, az = 0;
        for (int s = 0; s < 2; s++) {
            Unit[] l = team[s == 0 ? u.side : 1 - u.side];
            float sx = 0, sz = 0;
            for (Unit o : l) {
                if (o == u || !o.here) continue;
                float dx = u.x - o.x, dz = u.z - o.z, r = u.radius + o.radius;
                if (dx > r || dx < -r || dz > r || dz < -r) continue;
                float d = (float) Math.sqrt(dx * dx + dz * dz);
                if (d >= r) continue;
                float over = (r - d) * (u.moving > 0 || o.moving > 0 ? 0.32f : 0.2f);
                // Heavy creatures give way less.
                float w = o.fixed && o.k.still() ? 1 : o.radius / r;
                if (d < 1e-3f) { dx = (u.index & 1) == 0 ? 1 : -1; dz = 0; d = 1; }
                sx += dx / d * over * w * 2;
                sz += dz / d * over * w * 2;
                // Slide sideways around whoever is in the way.
                if (u.moving > 0 && o.side == u.side) {
                    float turn = dx * u.nz - dz * u.nx;
                    // An exact tie goes to the mirrored way round for each side.
                    float way = turn > 0 ? 1 : turn < 0 ? -1 : u.side == 0 ? 1 : -1;
                    if (dx * u.nx + dz * u.nz < 0) {
                        sx += way * u.nz * 0.55f;
                        sz -= way * u.nx * 0.55f;
                    }
                }
            }
            ax += sx;
            az += sz;
        }
        u.nx += ax;
        u.nz += az;
    }

    private void settle(Unit u) {
        u.px = u.x; u.pz = u.z; u.pface = u.face;
        if (!u.alive) return;
        float ox = u.x, oz = u.z;
        u.x = clamp(u.x + u.nx + u.pushX, WIDE);
        u.z = clamp(u.z + u.nz + u.pushZ, LONG);
        u.pushX = u.pushZ = 0;
        float mx = u.x - ox, mz = u.z - oz;
        u.walked += (float) Math.sqrt(mx * mx + mz * mz);
        if (u.down > 0) { u.hurt = u.heal = u.shellHurt = 0; return; }
        float past = u.shellHurt;
        if (u.shell > 0 && past > 0) {
            float s = Math.min(u.shell, past);
            u.shell -= s;
            past -= s;
            taken[u.side][u.slot] += s;
            if (u.shell <= 0) say(SHELL, u, u.x, u.z, 0);
        }
        u.hurt += past;
        u.shellHurt = 0;
        taken[u.side][u.slot] += Math.min(u.hurt, u.hp);
        u.hp = Math.min(u.maxHp, u.hp + u.heal) - u.hurt;
        u.hurt = u.heal = 0;
        if (u.k.id == Kind.PUFFER && !u.puffed && u.hp < u.maxHp * 0.4f) {
            // Even a last blow sets it off.
            u.puffed = true;
            pending.add(u);
        }
        if (u.hp <= 0) {
            if (u.k.id == Kind.STAR && !u.revived) {
                u.revived = true;
                u.down = 1.4f;
                u.hp = 1;
                u.wind = 0;
                u.venom = u.venomTime = 0;
                say(FALL, u, u.x, u.z, 1);
                return;
            }
            u.alive = false;
            u.sinceFall = 0;
            fell.add(u);
            say(FALL, u, u.x, u.z, 0);
        }
    }

    private final ArrayList<Unit> pending = new ArrayList<Unit>(), fell = new ArrayList<Unit>();

    /** Puffs go off after everyone has moved, so that both sides feel them in the same step. */
    private void after() {
        for (Unit u : pending) {
            say(PUFF, u, u.x, u.z, 2.1f);
            for (Unit f : team[1 - u.side]) {
                if (!f.here) continue;
                float d = dist(u, f);
                if (d - f.radius > 2.1f) continue;
                hurt(u, f, 190 * u.damageK, SHOT);
                float p = 1.5f / (0.6f + f.radius);
                push(f, (f.x - u.x) / (d + 0.01f) * p, (f.z - u.z) / (d + 0.01f) * p);
            }
        }
        pending.clear();
        for (Unit u : fell) fallen[u.side]++;
        fell.clear();
    }

    /** Runs to the end without anyone watching. */
    public Battle finishNow() {
        while (!over) step();
        return this;
    }

    /** From -1 (side 1 won untouched) to 1 (side 0 won untouched). */
    public float margin() {
        return health(0) - health(1);
    }
}
