package heist.game;

import heist.gfx.*;
import heist.sim.*;

/** The gang and everybody who works here: how they hold themselves at any moment, and what they wear, carry and have swallowed. */
final class Cast {
    private final Scene sc; private final Job j; private final Kit kit; final Actor[] thief, guard; final float[] dogX, dogY; private final float[] dogWay, dogGo, m = new float[12], q = new float[3];
    private final Pose tmp = new Pose(); private float clock; private final float[] key = new float[16];

    Cast(Scene s) {
        sc = s; j = s.j; kit = s.kit; thief = new Actor[j.crew.length]; guard = new Actor[j.guards.size()]; dogX = new float[guard.length]; dogY = new float[guard.length]; dogWay = new float[guard.length]; dogGo = new float[guard.length];
        for (int k = 0; k < thief.length; k++) thief[k] = gang(kit, j.crew[k]);
        for (int g = 0; g < guard.length; g++) { Job.Guard q = j.guards.get(g); int l = q.look; Actor a = guard[g] = new Actor(kit.people, q.kind == Job.PORTER ? 0 : (l * 7 + j.w) % 3 == 1 ? 1 : 0); a.size = 1.0f + .035f * ((l * 5 + j.f) % 3 - 1); a.belly = q.key >= 0 && j.keys.get(q.key).belly ? .10f : (l * 3 + 1) % 4 * .028f; a.thick = .004f; if (q.timid) a.heart = 0; dogWay[g] = 1; }
    }
    static Actor gang(Kit kit, int who) { Actor a = new Actor(kit.people, who == Job.MIA || who == Job.NANA ? 1 : 0); a.size = who == Job.MIA ? .76f : who == Job.LEO ? 1.12f : who == Job.NANA ? .92f : .98f; a.thick = who == Job.LEO ? .012f : 0; a.belly = who == Job.LEO ? .07f : who == Job.NANA ? .03f : 0; return a; }
    static final String[] NAME = {"me", "Mia", "Leo", "Nana"};

    private People.Clip clip(String n) { return kit.people.clip(n); }
    /** Upright, breathing, looking about a little: every body at its own pace. */
    static void idle(Kit kit, Actor a, float t, int seed) { String[] n = {"idle0", "idle1", "idle2"}; People.Clip c = kit.people.clip(n[seed % 3]); float u = (t + seed * 1.7f) % (c.sec * 2); if (u > c.sec) u = 2 * c.sec - u; a.want.read(c, u, false); a.want.gripL = a.want.gripR = .3f; }
    private void loop(Actor a, String n, float u) { a.want.read(clip(n), u, true); }
    private void sway(Actor a, String n, float t) { People.Clip c = clip(n); float u = t % (c.sec * 2); if (u > c.sec) u = 2 * c.sec - u; a.want.read(c, u, false); }

    /** Curled up small, knees by the chin. */
    static void curl(Pose p, float shake) { Pose e = new Pose(); p.copy(e); p.v[1] = -.70f; p.v[2] = -.10f; p.turnTo(0, 0, .45f, 0, 1).turnTo(1, 0, .95f, 0, 1).turnTo(2, 0, .75f + shake, 0, 1); for (int s = 0; s < 2; s++) { float x = s == 0 ? 1 : -1; p.leg(s, x * .18f, .32f, 1, x * .02f, -1, -.42f, 1); p.set(39 + s * 12, 0, 1, .2f); p.set(42 + s * 12, x * .1f, -.3f, .95f); p.arm(s, x * .30f, -1, .9f, -x * .5f, -.55f, .8f, 1); } p.gripL = p.gripR = .5f; }
    static void sit(Pose p, float nod) { p.copy(new Pose()); p.v[1] = -.46f; p.turnTo(0, 0, -.12f, 0, 1).turnTo(1, 0, .10f, 0, 1).turnTo(2, 0, nod, .08f, 1); for (int s = 0; s < 2; s++) { float x = s == 0 ? 1 : -1; p.leg(s, x * .12f, -.05f, 1, x * .02f, -1, .06f, 1); p.set(39 + s * 12, 0, 1, .2f); p.set(42 + s * 12, x * .12f, -.05f, 1); p.arm(s, x * .25f, -1, .15f, -x * .25f, -.35f, 1, 1); } }
    private static final float EAST = 1.57f, WEST = -1.57f;
    private static float way(int d) { return d > 0 ? EAST : WEST; }

    // ---- going from place to place ------------------------------------------------------------------------------------------
    private float px, py, pz, pyaw, travelled; private int how; private static final int FLAT = 0, STEPS = 1, CLIMB = 2, CRAWL = 3, LIFT = 4, STAY = 5, GRILLE = 6;
    /** Where somebody is on the way from one cell to the next, u of the way. */
    private void go(int a, int b, float u, int look) {
        int c = j.cells; boolean da = a >= c, db = b >= c; int f = a % c, t = b % c; float x0 = sc.X(f), y0 = sc.Y(f), x1 = sc.X(t), y1 = sc.Y(t); how = STAY; px = x0; py = y0 + (da ? 1.75f : 0); pz = 0; pyaw = way(look); travelled = 0; if (a == b) { if (da) how = CRAWL; return; }
        if (da && db) { how = CRAWL; px = V.mix(x0, x1, u); py = V.mix(y0, y1, u) + 1.75f; if (f / j.w != t / j.w) { how = CLIMB; pyaw = (float) Math.PI; pz = -.3f; travelled = (y1 - y0) * u; } else { pyaw = way(t > f ? 1 : -1); travelled = Math.abs(px); } return; }
        if (da != db) { float e = da ? 1 - u : u; how = GRILLE; py = y0 + .72f * V.step(.05f, .5f, e) + 1.03f * V.step(.55f, .95f, e); px = x0; travelled = e; pyaw = way(look); return; }
        if (f / j.w == t / j.w) { how = FLAT; px = V.mix(x0, x1, u); pyaw = way(t > f ? 1 : -1); travelled = Math.abs(px); return; }
        int lo = Math.min(f, t), up = j.up[lo]; boolean rise = t > f; float e = rise ? u : 1 - u, y = sc.Y(lo);
        if (up == Job.STAIRS) { how = STEPS; float x = sc.X(lo); float[] p = {0, 0, 0, -.38f, .02f, .30f, .40f, 1.24f, .30f, .40f, 1.24f, -.36f, -.34f, 2.44f, -.36f, 0, 2.5f, 0}; float[] at = {0, .12f, .48f, .56f, .90f, 1}; int i = 0; while (i < 4 && e > at[i + 1]) i++; float w = (e - at[i]) / (at[i + 1] - at[i]); int o = i * 3; px = x + V.mix(p[o], p[o + 3], w); py = y + V.mix(p[o + 1], p[o + 4], w); pz = V.mix(p[o + 2], p[o + 5], w); float dx = p[o + 3] - p[o], dz = p[o + 5] - p[o + 2]; pyaw = (float) Math.atan2(dx, dz); if (!rise) pyaw = V.turn(pyaw + (float) Math.PI); travelled = (rise ? 1 : -1) * e * 3.1f; if (!rise) travelled = -e * 3.1f; return; }
        if (up == Job.LIFT) { how = LIFT; py = V.mix(y0, y1, u); pyaw = 0; return; }
        how = CLIMB; float in = V.step(0, .12f, e) * (1 - V.step(.9f, 1, e)); pz = V.mix(0, -.13f, in); py = V.mix(y, y + Scene.FH, V.clamp(e, 0, 1)); px = sc.X(lo); pyaw = (float) Math.PI; travelled = py;
    }

    void draw(Xray r, State s, State n, float f, float dt, float clock, boolean lively) {
        this.clock = clock; java.util.Arrays.fill(key, 0);
        for (int g = 0; g < guard.length; g++) if (j.guards.get(g).kind == Job.DOG) dog(r, g, s, n, f, dt); else staff(r, g, s, n, f, dt, lively);
        for (int k = 0; k < thief.length; k++) thief(r, k, s, n, f, dt, lively);
    }
    private void legs(Actor a, String clip, float own) { People.Clip c = clip(clip); a.want.read(c, travelled / (c.way * a.size) + own, true); }

    // ---- the gang -----------------------------------------------------------------------------------------------------------
    private void thief(Xray r, int k, State s, State n, float f, float dt, boolean lively) {
        Actor a = thief[k]; int who = j.crew[k], at = s.thief(k, State.AT), to = s.thief(k, State.TO), prog = s.thief(k, State.PROG), dur = s.thief(k, State.DUR), hide = s.thief(k, State.HIDE), ride = s.thief(k, State.RIDE), mode = n.thief(k, State.MODE); boolean caught = s.caught() == k, heavy = s.heavy(k); a.free();
        if (prog >= dur && n.thief(k, State.PROG) < n.thief(k, State.DUR) && n.thief(k, State.PROG) > 0) { to = n.thief(k, State.TO); dur = n.thief(k, State.DUR); prog = 0; }
        go(at, prog < dur ? to : at, prog < dur ? (prog + f) / dur : 0, s.thief(k, State.LOOK)); float lane = .30f - .20f * k + (who == Job.NANA ? .1f : 0), x = px, y = py, z = pz + (how == FLAT || how == STAY ? lane : 0), yaw = pyaw; if (how == STAY && at < j.cells && j.exit[at]) x += (k - (thief.length - 1) / 2f) * .34f; else if (how == STAY || how == FLAT) x += (k % 2 == 0 ? -.10f : .10f);
        float gain = 1; int use = -1; if (mode == State.USING) use = n.thief(k, State.PC); float u = 0; boolean out = s.out(k) && s.stolen() > 0;
        if (caught) { a.start("caught"); sway(a, "idle1", clock); a.want.arm(0, .32f, .77f, .55f, .17f, .95f, .26f, 1); a.want.arm(1, -.32f, .77f, .55f, -.17f, .95f, .26f, 1); a.want.twist(2, 0, -.15f, 0); yaw = .4f * V.sin(clock * 2); }
        else if (ride >= 0) { a.start("curl"); curl(a.want, .04f * V.sin(clock * 5)); Actor p = guard[ride]; x = trolleyX(ride); y = p.y + .27f; z = .0f; yaw = way(s.guard(ride, State.DIR)); }
        else if (hide > 0) { boolean vase = j.things.get(hide - 1).kind == Job.VASE; a.start("hide" + vase); x = sc.X(at); z = 0; if (vase) { curl(a.want, .05f * V.sin(clock * 3)); y += .04f; } else { idle(kit, a, clock, k); a.want.arm(0, .10f, -1, .1f, -.5f, .5f, .5f, 1); a.want.arm(1, -.10f, -1, .1f, .5f, .6f, .5f, 1); y += .06f; } }
        else if (how == FLAT) { boolean quick = dur <= 2; a.start(heavy ? "trudge" : quick ? "jog" : "walk"); legs(a, heavy ? "trudge" : quick ? "jog" : "walk", k * .31f); if (who == Job.NANA) a.want.twist(1, 0, .22f, 0); }
        else if (how == STEPS) { a.start("walk"); legs(a, "walk", k * .31f); }
        else if (how == CLIMB && at >= j.cells) { a.start("curl"); curl(a.want, .1f * V.sin(travelled * 6)); a.want.arm(0, .50f, .75f, .43f, -.18f, .83f + .3f * V.sin(travelled * 7), .53f, 1); a.want.arm(1, -.50f, .75f, .43f, .18f, .83f - .3f * V.sin(travelled * 7), .53f, 1); }
        else if (how == CLIMB) { a.start("ladder"); People.Clip c = clip("ladder"); a.want.read(c, (float) Math.abs(travelled) / (c.way > 0 ? c.way : .9f) , true); }
        else if (how == CRAWL) { boolean moving = prog < dur; if (!moving && mode == State.USING) { a.start("fish"); loop(a, "crawl", .1f); } else a.start("crawl"); loop(a, "crawl", moving ? travelled / .75f : .1f); if (!moving && use >= 0) { a.want.twist(2, 0, .5f, 0); } }
        else if (how == GRILLE) { if (travelled < .5f) { a.start("hang"); sway(a, "hang", clock); } else if (travelled < .92f) { a.start("curl"); curl(a.want, 0); a.want.arm(0, .36f, .74f, .56f, .19f, .39f, .90f, 1); a.want.arm(1, -.36f, .74f, .56f, -.19f, .39f, .90f, 1); } else { a.start("crawl"); loop(a, "crawl", .1f); } }
        else if (mode == State.USING) {
            int w = using(k, n); a.start("use" + w); idle(kit, a, clock, k); float need = Math.max(1, State.task(j, who, Math.max(0, w))); u = V.clamp((n.thief(k, State.USED) - 1 + f) / need, 0, 1);
            if (w < 0) { yaw = way(doorSide(k, n)); a.want.twist(1, 0, .35f, 0); a.reachOwn(0, 1, .12f, 1.02f, .28f); a.reachOwn(1, 1, -.05f, 1.06f + .02f * V.sin(clock * 9), .28f); }
            else if (w >= Plan.RIDE || w >= Plan.BAIT && w < Plan.RIDE) { People.Clip c = clip("scoop"); a.want.read(c, u * c.sec, false); }
            else if (w >= Plan.KEY) { int g = j.keys.get(w - Plan.KEY).guard; if (g >= 0) { yaw = guard[g].x > x ? EAST : WEST; x = guard[g].x + (guard[g].x > x ? -.42f : .42f); a.want.twist(1, 0, .25f, 0); a.reachOwn(0, V.step(0, .5f, u), .06f, 1.02f, .26f); } else a.reachOwn(0, 1, .05f, 1.25f, .4f); }
            else { Job.Thing t = j.things.get(w); yaw = (float) Math.PI - .5f; z = .18f; switch (t.kind) {
                case Job.SAFE: a.want.v[1] -= .20f; a.want.leg(0, .15f, -.8f, .5f, .05f, -1, -.55f, 1); a.want.leg(1, -.15f, -.8f, .5f, -.05f, -1, -.55f, 1); a.want.twist(1, 0, .3f, 0); a.reach(0, 1, x - .12f + .04f * V.sin(clock * 4), y + .74f + .04f * V.cos(clock * 4), -.02f + .2f); a.reach(1, 1, x + .16f, y + .64f, .2f); break;
                case Job.STAND: { People.Clip c = clip("scoop"); if (j.loots.get(t.loot).heavy) a.want.read(c, u * c.sec, false); else { a.reach(0, 1, x - .08f, y + .95f, -.02f); a.reach(1, 1, x + .10f, y + .95f, -.02f); } break; }
                case Job.PHONE: a.reachOwn(0, 1, .08f, 1.49f, .15f); break; case Job.CLOCK: a.reach(0, 1, x + .02f, y + 1.55f, -.1f); a.reach(1, 1, x + .1f, y + 1.45f, -.1f); break; default: a.reach(0, 1, x + .05f, y + 1.0f, -.25f); a.reach(1, .8f, x + .12f, y + .95f, -.2f); } }
        }
        else if (s.thief(k, State.PHONE) >= 0) { a.start("phone"); idle(kit, a, clock, k); a.reachOwn(0, 1, .08f, 1.50f, .13f); yaw = .5f; }
        else if (out && lively) { a.start("cheer"); sway(a, k % 2 == 0 ? "cheer" : "wave", clock + k * .4f); yaw = .3f; }
        else { a.start("idle"); idle(kit, a, clock, k + 1); if (how == STAY) yaw = pyaw * .72f; }
        if (heavy && how != CLIMB) { a.reachOwn(0, 1, .24f, .99f, .22f); a.reachOwn(1, 1, -.24f, .99f, .22f); a.want.gripL = a.want.gripR = .7f; }
        if (who == Job.NANA && !caught && how != LIFT) { a.reachOwn(1, 1, -.31f, .82f, .15f); a.want.gripR = 1; }
        a.place(x, y, z, yaw, dt); a.solve(dt); a.draw(r, gain);
        gear(kit, r, a, who, clock);
        int l = s.thief(k, State.LOOT), c = 0; for (int i = 0; i < j.loots.size(); i++) if ((l >> i & 1) == 1) { Job.Loot o = j.loots.get(i); if (o.heavy) { put(m, a, 0, .76f, .37f, .85f); r.draw(kit.loot(o.look), m, 1); } else { put(m, a, c % 2 == 0 ? .24f : -.24f, .78f + c / 2 * .3f, .02f, .8f / (a.size < .8f ? 1.1f : 1)); r.draw(kit.loot(o.look), m, 1); c++; } }
        int b = s.thief(k, State.KEYS), e = 0; for (int i = 0; i < j.keys.size(); i++) if ((b >> i & 1) == 1) { float[] t = a.off(a.on(People.PELVIS, .62f), .30f + e * .1f, -.06f, .20f); roll(t, -1.45f); r.draw(kit.key[j.keys.get(i).shape], t, 1); e++; }
        if (s.thief(k, State.BAIT) > 0) { float[] t = a.off(a.on(People.HAND_R, 1), 0, -.2f, 0); r.draw(kit.sausage, t, 1); }
        // fishing a key up through a grille
        if (mode == State.USING && at >= j.cells) { int w = using(k, n); if (w >= Plan.KEY && w < Plan.BAIT && j.keys.get(w - Plan.KEY).guard >= 0) { u = V.clamp((n.thief(k, State.USED) - 1 + f) / 8f, 0, 1); int g = j.keys.get(w - Plan.KEY).guard; Actor p = guard[g]; float gx = p.at(People.SPINE, 0) + .10f * V.sin(p.yaw), gy = p.at(People.SPINE, 1) + .02f, top = y + .02f, down = V.step(0, .38f, u) * (1 - V.step(.55f, 1, u)), ly = V.mix(top - .12f, gy + .12f, down); Scene.to(m, gx, top, .05f, 0, 0, 1); m[5] = top - ly; r.draw(kit.line, m, 1); r.draw(kit.magnet, Scene.to(m, gx, ly, .05f, 0, 0, 1), 1); if (u > .46f) { r.draw(kit.key[j.keys.get(w - Plan.KEY).shape], Scene.to(m, gx, ly - .18f, .05f, 0, 1.57f, .62f), 1); key[g] = 1; } } }
    }
    static void put(float[] m, Actor a, float side, float up, float ahead, float s) { float c = V.cos(a.yaw), n = V.sin(a.yaw); Scene.to(m, a.x + (side * c + ahead * n) * a.size, a.y + (up + a.want.v[1] * .8f * a.rig.legs) * a.size, a.z + (-side * n + ahead * c) * a.size, a.yaw * .25f, 0, s); }
    private static void roll(float[] m, float a) { float c = V.cos(a), s = V.sin(a); for (int i = 0; i < 3; i++) { float p = m[i * 4], q = m[i * 4 + 1]; m[i * 4] = p * c + q * s; m[i * 4 + 1] = q * c - p * s; } }
    /** The thing being used, -1 for a lock on the way. */
    Plan[] plans; private int using(int k, State n) { if (plans == null) return -1; Plan p = plans[k]; int pc = n.thief(k, State.PC); if (pc >= p.n) pc = p.n - 1; if (pc < 0) return -1; if (p.op[pc] != Plan.USE) return -1; return p.arg[pc]; }
    private int doorSide(int k, State n) { Plan p = plans == null ? null : plans[k]; int pc = n.thief(k, State.PC); if (p == null || pc >= p.n) return n.thief(k, State.LOOK); return p.arg[pc] > n.thief(k, State.AT) ? 1 : -1; }

    static void gear(Kit kit, Xray r, Actor a, int who, float clock) {
        switch (who) {
            case Job.ME: r.draw(kit.scope, a.off(a.on(People.NECK), 0, .02f, 0), 1); r.draw(kit.picks, a.off(a.on(People.PELVIS), .15f, .0f, .06f), 1); break;
            case Job.MIA: { float[] t = a.off(a.on(People.HEAD, 1.0f), 0, .05f, .03f); r.draw(kit.tail, t, 1); r.draw(kit.pack, a.off(a.on(People.CHEST, 1.05f), 0, .08f, .04f), 1); break; }
            case Job.LEO: r.draw(kit.flatCap, a.off(a.on(People.HEAD, 1.05f), 0, .135f, .01f), 1); r.draw(kit.braces, a.off(a.on(People.SPINE, 1.1f), 0, -.04f, .02f), 1); break;
            default: r.draw(kit.bun, a.off(a.on(People.HEAD), 0, .065f, 0), 1); r.draw(kit.glasses, a.off(a.on(People.HEAD), 0, .065f, .02f), 1); r.draw(kit.hip, a.off(a.on(People.THIGH_L, 1.15f), 0, 0, 0), 1); r.draw(kit.stick, Scene.to(new float[12], a.at(People.FING_R, 0), a.at(People.FING_R, 1), a.at(People.FING_R, 2), 0, 0, a.size), 1); r.draw(kit.bag, Scene.to(new float[12], a.at(People.HAND_L, 0), a.at(People.HAND_L, 1) - .06f, a.at(People.HAND_L, 2), a.yaw, .05f * V.sin(clock * 2), a.size), 1);
        }
    }

    // ---- those who work here --------------------------------------------------------------------------------------------------
    private float trolleyX(int g) { Actor p = guard[g]; return p.x + V.sin(p.yaw) * .87f; }
    private void staff(Xray r, int g, State s, State n, float f, float dt, boolean lively) {
        Actor a = guard[g]; Job.Guard q = j.guards.get(g); int at = s.guard(g, State.AT), to = s.guard(g, State.TO), prog = s.guard(g, State.PROG), dur = s.guard(g, State.DUR), what = n.guard(g, State.WHAT), dir = n.guard(g, State.DIR); a.free();
        go(at, prog < dur ? to : at, prog < dur ? (prog + f) / dur : 0, dir); float x = px, y = py, z = pz + (how == FLAT || how == STAY ? -.05f : 0), yaw = pyaw; boolean won = s.caught() >= 0, torch = true;
        a.bladder = V.near(a.bladder, n.guard(g, State.FULL) == 1 ? 2.6f : .15f, 3, dt);
        if (won && s.by() == g && s.why() != State.FILMED) { a.start("point"); sway(a, "point", clock); yaw = thief[s.caught()].x > x + .02f ? EAST : thief[s.caught()].x < x - .02f ? WEST : way(dir); a.want.arm(0, .1f, -.05f, 1, 0, .05f, 1, 1); torch = false; }
        else if (q.kind == Job.PORTER) { torch = false; if (how == FLAT || how == STEPS) { a.start("walk"); legs(a, "walk", g * .37f); } else { a.start("idle"); idle(kit, a, clock, g); } yaw = how == STAY ? way(dir) : pyaw; a.want.twist(1, 0, .16f, 0); a.reachOwn(0, 1, .19f, 1.05f, .28f); a.reachOwn(1, 1, -.19f, 1.05f, .28f); a.want.gripL = a.want.gripR = 1; }
        else if (how == FLAT || how == STEPS) { boolean run = dur <= 2; a.start(run ? "run" : "walk"); legs(a, run ? "jog" : "walk", g * .37f); if (g % 3 == 1) { a.want.twist(1, 0, .10f, 0); a.want.twist(2, .15f * V.sin(clock * .9f + g), .06f, 0); } else if (g % 3 == 2) a.want.twist(2, .25f * V.sin(clock * .7f), -.05f, 0); if (what == State.FLEE) { a.want.arm(0, .33f, .76f, .56f, .18f, .95f, .25f, .9f); a.want.arm(1, -.33f, .76f, .56f, -.18f, .95f, .25f, .9f); torch = false; } if (what == State.LOO_GO) { a.reachOwn(0, 1, .08f, .92f, .10f); a.reachOwn(1, 1, -.08f, .90f, .12f); torch = false; } }
        else switch (what) {
            case State.SLEEP: a.start("sleep"); sit(a.want, .55f + .06f * V.sin(clock * 1.4f)); a.want.v[1] = -.45f; torch = false; yaw = way(dir) * .8f; r.draw(kit.chair, Scene.to(m, x - .02f, y, z, yaw, 0, 1), 1); break;
            case State.CHAT: a.start("chat"); sway(a, g % 2 == 0 ? "laugh" : "wave", clock); yaw = way(dir) * .8f; torch = false; break;
            case State.CALL: a.start("call"); idle(kit, a, clock, g); a.reachOwn(0, 1, .08f, 1.50f, .13f); yaw = way(dir) * .75f; torch = false; break;
            case State.TEA: a.start("tea"); idle(kit, a, clock, g); a.reachOwn(0, 1, .03f, 1.46f + .02f * V.sin(clock * 3), .23f); yaw = .5f; torch = false; break;
            case State.LOO: a.start("loo"); sit(a.want, .1f + .08f * V.sin(clock * 2)); z = -.30f; yaw = .25f; torch = false; break;
            case State.SCARED: a.start("scared"); curl(a.want, .05f * V.sin(clock * 31)); a.reachOwn(0, 1, .08f, .66f, -.02f); a.reachOwn(1, 1, -.08f, .66f, -.02f); torch = false; break;
            case State.SEARCH: a.start("search"); idle(kit, a, clock * 1.4f, g); a.want.twist(2, .4f * V.sin(clock * 4), .1f, 0); break;
            default: a.start("idle"); idle(kit, a, clock, g); yaw = way(dir) * .9f;
        }
        if (q.timid && what == State.PATROL) a.want.twist(2, .06f * V.sin(clock * 23), 0, 0);
        if (torch) { a.reachOwn(0, 1, .16f, 1.12f, .28f); a.want.gripL = 1; }
        a.place(x, y, z, yaw, dt); a.solve(dt); a.draw(r, 1);
        r.draw(kit.cap, a.off(a.on(People.HEAD, 1.08f), 0, a.rig.shape == kit.people.shapes[1] ? .085f : .105f, 0), 1); if (q.kind != Job.PORTER) { r.draw(kit.badge, a.off(a.on(People.CHEST, 1.15f), .07f, .12f, .13f), 1); }
        r.draw(kit.belt, a.off(a.on(People.PELVIS, 1.02f + a.belly), 0, .07f, a.belly * .3f), 1);
        if (torch) { Scene.to(m, a.at(People.FING_L, 0), a.at(People.FING_L, 1), a.at(People.FING_L, 2), a.yaw, 0, 1.25f); r.draw(kit.torch, m, 1); }
        if (what == State.CALL) r.draw(kit.receiver, Scene.to(m, a.at(People.HEAD, 0), a.at(People.HEAD, 1) + .05f, a.at(People.HEAD, 2) + .1f, a.yaw, 1.4f, .9f), 1); if (what == State.TEA) r.draw(kit.cup, Scene.to(m, a.at(People.FING_L, 0), a.at(People.FING_L, 1), a.at(People.FING_L, 2), 0, .5f, 1.2f), 1);
        if (q.hip) r.draw(kit.hip, a.off(a.on(People.THIGH_L, 1.25f), 0, 0, 0), 1); if (q.deaf) r.draw(kit.aid, a.off(a.on(People.HEAD, 1.08f), 0, .045f, 0), 1);
        if (q.timid) r.draw(kit.tooth, a.off(a.on(People.SHIN_L, 1 + .22f * Math.max(0, V.sin(clock * 9))), .0f, -.26f, .02f), 1);
        if (q.key >= 0 && s.key(q.key) < 0 && key[g] == 0) { Job.Key y1 = j.keys.get(q.key); if (y1.belly) { float[] t = a.off(a.on(People.SPINE, .85f), 0, -.02f, .10f); flatten(t, clock, .25f); r.draw(kit.key[y1.shape], t, 1); } else { float[] t = a.off(a.on(People.PELVIS, .85f), .0f, -.02f, -.24f); flatten(t, clock, -1.35f); r.draw(kit.key[y1.shape], t, 1); } }
        if (q.kind == Job.PORTER) { float tx = trolleyX(g), d = V.sin(a.yaw); Scene.to(m, tx, a.y, a.z, a.yaw - EAST, 0, 1); r.draw(kit.trolley, m, 1); for (int i = 0; i < 4; i++) r.draw(kit.wheel, Scene.to(m, tx + (i % 2 == 0 ? -.34f : .34f), a.y + .08f, a.z + (i < 2 ? -.22f : .22f), 0, -tx / .08f, 1), 1); }
        gx = a.x;
    }
    float gx;
    /** Turned to face us, so that its shape can be read whichever way the body turns. */
    private static void flatten(float[] m, float clock, float roll) { float s = V.len(m[0], m[4], m[8]); float x = m[3], y = m[7], z = m[11]; Scene.to(m, x, y, z, .1f, roll, s); }

    private void dog(Xray r, int g, State s, State n, float f, float dt) {
        int at = s.guard(g, State.AT), to = s.guard(g, State.TO), prog = s.guard(g, State.PROG), dur = s.guard(g, State.DUR), what = n.guard(g, State.WHAT); go(at, prog < dur ? to : at, prog < dur ? (prog + f) / dur : 0, n.guard(g, State.DIR)); float x = px, y = py, z = pz, d = n.guard(g, State.DIR); boolean walk = prog < dur;
        dogX[g] = x; dogY[g] = y; dogWay[g] = dt <= 0 ? d : V.near(dogWay[g], d, 9, dt); dogGo[g] = dt <= 0 ? (walk ? 1 : 0) : V.near(dogGo[g], walk ? 1 : 0, 9, dt); hound(r, x, y, z, (1 - (dogWay[g] + 1) / 2) * (float) Math.PI, d, dogGo[g], what == State.FED, what == State.EAT, s.caught() >= 0 && s.why() == State.SMELLED && s.by() == g, false, clock, 1.28f, g);
    }
    void hound(Xray r, float x, float y, float z, int d, boolean mad, boolean glad, float clock, float big) { hound(r, x, y, z, d > 0 ? 0 : (float) Math.PI, d, 0, false, false, mad, glad, clock, big, 0); }
    private void hound(Xray r, float x, float y, float z, float yaw, float d, float w, boolean fed, boolean eat, boolean mad, boolean glad, float clock, float big, int g) {
        float ph = x * 2 * (float) Math.PI / .72f * Math.signum(d); if (yaw == 0) yaw = .001f;
        float lie = fed ? 1 : 0, bob = w * .012f * V.sin(ph * 2) + (1 - w) * .004f * V.sin(clock * 3); float by = y + (.55f - .34f * lie + bob) * big; float c = V.cos(yaw), sn = V.sin(yaw);
        dm(r, kit.dogBody, x, by, z, 0, 0, yaw, .03f * V.sin(ph * 2) * w, big); float hr = eat ? -1.0f : fed ? -.75f : mad ? .15f : -.35f + .08f * V.sin(clock * 1.3f + g); float[] nk = {.30f, .05f}; float na = hr + (eat ? -.9f : fed ? -1.1f : 0);
        dm(r, kit.dogNeck, x + nk[0] * big * c, by + nk[1] * big, z - nk[0] * big * sn, 0, 0, yaw, na, big); float hx = nk[0] - V.sin(na) * .21f, hy = nk[1] + V.cos(na) * .21f; float nod = eat ? -.6f + .25f * V.sin(clock * 9) : mad ? .25f * V.sin(clock * 14) : fed ? -.1f : -.05f + .1f * V.sin(clock * 2.1f);
        dm(r, kit.dogHead, x + hx * big * c, by + hy * big, z - hx * big * sn, 0, 0, yaw, nod, big); dm(r, kit.dogTail, x - .36f * big * c, by + .04f * big, z + .36f * big * sn, 0, 0, yaw + (fed || eat || glad ? .6f * V.sin(clock * 14) : .15f * V.sin(clock * 3)), -.35f, big);
        for (int i = 0; i < 4; i++) {
            boolean front = i < 2; float side = i % 2 == 0 ? .075f : -.075f, hipX = front ? .22f : -.30f, hipY = front ? -.06f : -.02f; float p = ph + (i == 0 || i == 3 ? 0 : (float) Math.PI) + (front ? 0 : .3f); float a1 = w * .5f * V.sin(p), lift = Math.max(0, V.cos(p)) * w; float up, low, paw;
            if (front) { up = a1 - .15f; low = up + .25f - lift * .9f; } else { up = a1 + .35f; low = up - .85f - lift * .35f; } if (lie > 0) { up = front ? -.6f : 1.2f; low = front ? 1.45f : -1.35f; }
            float ul = .22f, ll = .20f, kx = hipX + V.sin(up) * ul, ky = hipY - V.cos(up) * ul, ex = kx + V.sin(low) * ll, ey = ky - V.cos(low) * ll; float zz = side; leg(r, kit.dogUp, x, by, z, hipX, hipY, zz, yaw, up, big); leg(r, kit.dogLow, x, by, z, kx, ky, zz, yaw, low, big); if (!front) { float pw = low + .95f - lift * .2f; if (lie > 0) pw = 1.4f; leg(r, kit.dogLow, x, by, z, ex, ey, zz, yaw, pw, big * .62f, big); ex += V.sin(pw) * ll * .62f; ey -= V.cos(pw) * ll * .62f; } leg(r, kit.dogPaw, x, by, z, ex, ey + .03f, zz, yaw, 0, big);
        }
    }
    private void leg(Xray r, Thing t, float x, float y, float z, float a, float b, float side, float yaw, float roll, float s) { leg(r, t, x, y, z, a, b, side, yaw, roll, s, s); }
    private void leg(Xray r, Thing t, float x, float y, float z, float a, float b, float side, float yaw, float roll, float s, float big) { float c = V.cos(yaw), n = V.sin(yaw); dm(r, t, x + (a * c + side * n) * big, y + b * big, z + (-a * n + side * c) * big, 0, 0, yaw, roll, s); }
    private void dm(Xray r, Thing t, float x, float y, float z, float a, float b, float yaw, float roll, float s) { r.draw(t, Scene.to(m, x, y, z, yaw, roll, s), 1); }
}
