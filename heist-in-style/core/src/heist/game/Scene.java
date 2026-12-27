package heist.game;

import heist.gfx.*;
import heist.sim.*;

/** Draws one building and everybody in it at one moment. */
final class Scene {
    static final float CW = 1.05f, FH = 2.5f, BACK = -.42f, VAN = 1.45f;
    final Job j; final Kit kit; final Cast cast; private final Thing still = new Thing(), beams = new Thing();
    private final float[] m = new float[12]; private float clock; private final float[] open; private final float[] hinge; float carY; private final float[] glow; private float dt;
    /** Lets heist loot be hidden, for the pictures between jobs. */ boolean plain;

    Scene(Job j, Kit kit) { this.j = j; this.kit = kit; cast = new Cast(this); open = new float[j.cells]; hinge = new float[j.cells]; glow = new float[Math.max(1, j.guards.size())]; java.util.Arrays.fill(glow, 1); for (int i = 0; i < j.cells; i++) hinge[i] = 1; build(); }
    float X(int n) { return (j.x(n) + .5f) * CW; }
    float Y(int n) { return j.fl(n) * FH; }
    float width() { return j.w * CW; }
    float height() { return j.f * FH; }

    static float[] to(float[] m, float x, float y, float z, float yaw, float roll, float s) { float cy = V.cos(yaw), sy = V.sin(yaw), cr = V.cos(roll), sr = V.sin(roll); m[0] = cy * cr * s; m[1] = -cy * sr * s; m[2] = sy * s; m[3] = x; m[4] = sr * s; m[5] = cr * s; m[6] = 0; m[7] = y; m[8] = -sy * cr * s; m[9] = sy * sr * s; m[10] = cy * s; m[11] = z; return m; }
    private void put(Xray r, Thing t, float x, float y, float z, float yaw, float roll, float s, float gain) { r.draw(t, to(m, x, y, z, yaw, roll, s), gain); }

    // ---- the house itself ------------------------------------------------------------------------------------------------
    private boolean room(int fl, int x) { return fl >= 0 && fl < j.f && x >= 0 && x < j.w && j.floor[j.node(fl, x)]; }
    /** A hole one can walk past. */ boolean open(int fl, int x) { return hole(fl, x) && j.up[j.node(fl - 1, x)] != Job.LIFT; }
    private boolean hole(int fl, int x) { if (fl < 1 || !room(fl - 1, x)) return false; int u = j.up[j.node(fl - 1, x)]; return u == Job.STAIRS || u == Job.LADDER || u == Job.PIPE || u == Job.LIFT && room(fl, x) && j.up[j.node(fl, x)] == Job.LIFT; }

    private void build() {
        Thing t = still;
        for (int fl = 0; fl <= j.f; fl++) { float y = fl * FH; int a = -1; for (int x = 0; x <= j.w; x++) { boolean on = x < j.w && (room(fl, x) || room(fl - 1, x)) && !hole(fl, x) && !(fl == j.f && x < j.w && fl > 1 && j.exit[j.node(fl - 1, x)]); if (on && a < 0) a = x; if (!on && a >= 0) { slab(t, a * CW - (a == 0 ? .1f : 0), x * CW + (x == j.w ? .1f : 0), y); a = -1; } } for (int x = 0; x < j.w; x++) if (fl < j.f && open(fl, x)) { float x0 = x * CW - .02f, x1 = x0 + CW + .04f; t.at(0, 0, 0); t.of(Thing.METAL, .02f).box((x0 + x1) / 2, y - .11f, .38f, x1 - x0, .17f, .54f); t.of(Thing.METAL, 1.5f).rod(.017f, x0, y - .06f, .14f, x1, y - .06f, .14f).rod(.017f, x0, y - .16f, .61f, x1, y - .16f, .61f); t.of(Thing.METAL, 2.6f); for (int i = 0; i < 2; i++) t.rod(.019f, x0 + (.3f + i * .45f), y - .11f, .12f, x0 + (.3f + i * .45f), y - .11f, .68f); } a = -1; for (int x = 0; x <= j.w; x++) { boolean on = x < j.w && (room(fl, x) || room(fl - 1, x)); if (on && a < 0) a = x; if (!on && a >= 0) { shade(t, a * CW - (a == 0 ? .1f : 0), x * CW + (x == j.w ? .1f : 0), y); a = -1; } } }
        around(t);
        for (int n = 0; n < j.cells; n++) { if (!j.floor[n]) continue; int x = j.x(n), fl = j.fl(n); float cx = X(n), y = Y(n);
            if (!j.exit[n]) { if (x == 0 || !room(fl, x - 1)) wall(t, x * CW, y, true); if (x == j.w - 1 || !room(fl, x + 1)) wall(t, (x + 1) * CW, y, true); }
            if (x < j.w - 1 && room(fl, x + 1)) edge(t, n, (x + 1) * CW, y);
            up(t, n, cx, y); if (j.thing[n] >= 0) thing(t, j.things.get(j.thing[n]), cx, y); if (j.exit[n]) exit(t, n, cx, y);
        }
        for (int n = 0; n < j.cells; n++) if (j.duct[n]) { float cx = X(n), y = Y(n); boolean l = j.x(n) > 0 && j.ductRight[n - 1], r = j.ductRight[n]; duct(t, cx - (l ? CW / 2 : .40f), cx + (r ? CW / 2 : .40f), y, j.grille[n], cx); if (j.ductUp[n]) shaft(t, cx, y); }
        wires(t); if (j.liftX >= 0) lift(t);
    }
    private void slab(Thing t, float a, float b, float y) {
        t.at(0, 0, 0); t.of(Thing.METAL, .02f).box((a + b) / 2, y - .11f, -.02f, b - a, .17f, 1.34f);
        t.of(Thing.METAL, 1.5f); for (int i = 0; i < 4; i++) t.rod(.017f, a, y - .06f - (i % 2) * .10f, -.62f + i * .41f, b, y - .06f - (i % 2) * .10f, -.62f + i * .41f);
        t.of(Thing.METAL, 2.6f); int n = Math.max(1, Math.round((b - a) / .42f)); for (int i = 0; i < n; i++) { float x = a + (i + .5f) * (b - a) / n; t.rod(.019f, x - .10f, y - .11f, -.72f, x + .10f, y - .11f, .68f); }
    }
    private void shade(Thing t, float a, float b, float y) { t.at(0, 0, 0); t.of(Thing.WALL, 1); t.veil(a, y - .30f, b, y - .02f, -.7f, .16f, .56f); t.veil(a, y - .02f, b, y + .34f, -.7f, .56f, 0); }
    private void wall(Thing t, float x, float y, boolean outer) {
        t.at(0, 0, 0); t.of(Thing.WALL, .62f).box(x, y + 1.17f, 0, outer ? .13f : .11f, 2.36f, 1.3f); t.of(Thing.METAL, 1); t.of(Thing.METAL, outer ? 1.5f : 1.2f); for (int i = 0; i < 2; i++) t.rod(outer ? .026f : .019f, x, y - .05f, -.55f + i * 1.1f, x, y + 2.42f, -.55f + i * 1.1f); t.of(Thing.METAL, 1); for (int i = 0; i < 5; i++) t.rod(.011f, x, y + .25f + i * .48f, -.6f, x, y + .25f + i * .48f, .6f);
    }
    private void edge(Thing t, int n, float x, float y) {
        int k = j.edge[n]; t.at(0, 0, 0); if (k == Job.OPEN) return; if (k == Job.WALL) { wall(t, x, y, false); return; }
        if (k == Job.DETECTOR) { t.of(Thing.PLASTIC, .75f).box(x, y + 1.02f, .46f, .15f, 2.04f, .15f, .016f).box(x, y + 1.02f, -.46f, .15f, 2.04f, .15f, .016f).box(x, y + 2.10f, 0, .17f, .16f, 1.10f, .016f); t.of(Thing.METAL, 3.4f); for (int s = -1; s < 2; s += 2) { float[] z = new float[27]; for (int i = 0; i < 9; i++) { z[i * 3] = x + (i % 2 == 0 ? -.05f : .05f); z[i * 3 + 1] = y + .14f + i * .22f; z[i * 3 + 2] = s * .46f; } t.rod(.008f, z); } return; }
        if (k == Job.LASER || k == Job.LASER + 1) { for (int q = 0; q < 2; q++) { float yy = q == 0 ? y + .05f : y + 2.28f; t.of(Thing.PLASTIC, 1.3f).box(x, yy, 0, .16f, .10f, 1.05f, .016f); t.of(Thing.METAL, 3); for (int i = 0; i < 4; i++) t.ball(x, yy, -.42f + i * .28f, .035f, .035f, .035f, 0); } return; }
        // a frame with something in it
        boolean lock = k >= Job.LOCK && k < Job.SHUTTER; t.of(lock || k >= Job.SHUTTER ? Thing.METAL : Thing.WOOD, lock || k >= Job.SHUTTER ? .7f : 1.6f); t.rod(.030f, x, y, .50f, x, y + 2.06f, .50f, x, y + 2.06f, -.50f, x, y, -.50f);
        if (k >= Job.SHUTTER) { t.of(Thing.METAL, 1.2f).hose(.10f, .014f, x, y + 2.20f, -.5f, x, y + 2.20f, .5f); t.of(Thing.METAL, 3).gear(x, y + 2.20f, .52f, .10f, 10, .04f, 0); }
    }
    private void up(Thing t, int n, float x, float y) {
        int k = j.up[n]; t.at(0, 0, 0); if (k == 0 || j.fl(n) == j.f - 1 && k != Job.LIFT) return;
        if (k == Job.STAIRS) { t.of(Thing.WOOD, 1.6f); for (int q = 0; q < 2; q++) for (int i = 0; i < 6; i++) { float s = -.42f + i * .152f; t.box(x + (q == 0 ? s : -s), y + .14f + i * .20f + q * 1.24f, q == 0 ? .30f : -.36f, .20f, .035f, .52f); } t.of(Thing.METAL, 1.4f); t.rod(.014f, x - .46f, y + .9f, .56f, x + .46f, y + 2.05f, .56f).rod(.014f, x + .46f, y + 2.05f, -.1f, x - .46f, y + 3.3f, -.1f); for (int i = 0; i < 4; i++) t.rod(.007f, x - .42f + i * .28f, y + .1f + i * .37f, .56f, x - .42f + i * .28f, y + .95f + i * .35f, .56f); t.of(Thing.METAL, 1).box(x + .44f, y + 1.24f, 0, .12f, .03f, 1.1f); }
        else if (k == Job.LADDER) { t.of(Thing.METAL, 1.5f); t.rod(.020f, x - .19f, y, BACK, x - .19f, y + FH + .55f, BACK).rod(.020f, x + .19f, y, BACK, x + .19f, y + FH + .55f, BACK); for (int i = 0; i < 11; i++) t.rod(.013f, x - .19f, y + .18f + i * .27f, BACK, x + .19f, y + .18f + i * .27f, BACK); }
        else if (k == Job.PIPE) { t.of(Thing.METAL, 1).hose(.07f, .014f, x, y, BACK, x, y + FH + .6f, BACK); t.of(Thing.METAL, 2); for (int i = 0; i < 4; i++) t.hose(.085f, .014f, x, y + .3f + i * .62f, BACK, x, y + .38f + i * .62f, BACK); t.of(Thing.GLASS, 2); for (int i = 0; i < 6; i++) t.ball(x, y + .2f + i * .43f, BACK, .035f, .07f, .035f, 0); }
    }
    private void lift(Thing t) {
        float x = (j.liftX + .5f) * CW, lo = j.liftLow * FH, hi = (j.liftHigh + 1) * FH; t.at(0, 0, 0); t.of(Thing.METAL, 1.1f); for (int s = -1; s < 2; s += 2) t.rod(.017f, x + s * .50f, lo - .1f, -.4f, x + s * .50f, hi, -.4f).rod(.017f, x + s * .50f, lo - .1f, .4f, x + s * .50f, hi, .4f);
        t.of(Thing.METAL, 3).gear(x, hi - .20f, -.1f, .19f, 16, .05f, 0).gear(x - .22f, hi - .34f, -.1f, .10f, 10, .05f, .4f); for (int f = j.liftLow; f <= j.liftHigh; f++) { t.of(Thing.WALL, 1); t.veil(x - .5f, f * FH - .02f, x + .5f, f * FH + .1f, 0, .1f, 0); }
    }
    private void duct(Thing t, float a, float b, float y, boolean grille, float gx) {
        t.at(0, 0, 0); float lo = y + 1.72f, hi = y + 2.26f; t.of(Thing.METAL, .5f).box((a + b) / 2, (lo + hi) / 2, -.02f, b - a, hi - lo, .60f, .013f); t.of(Thing.METAL, .9f); int n = Math.max(1, Math.round((b - a) / .35f)); for (int i = 0; i < n; i++) { float x = a + (i + .5f) * (b - a) / n; t.rod(.010f, x, lo, .28f, x, hi, .28f, x, hi, -.32f, x, lo, -.32f, x, lo, .28f); }
        if (grille) { t.of(Thing.METAL, 3); for (int i = 0; i < 5; i++) t.rod(.012f, gx - .22f + i * .11f, lo - .02f, -.28f, gx - .22f + i * .11f, lo - .02f, .26f); t.rod(.014f, gx - .27f, lo - .02f, -.28f, gx + .27f, lo - .02f, -.28f, gx + .27f, lo - .02f, .26f, gx - .27f, lo - .02f, .26f, gx - .27f, lo - .02f, -.28f); }
    }
    private void shaft(Thing t, float x, float y) { t.of(Thing.METAL, .5f).box(x, y + 2.26f + (FH - .54f) / 2, -.34f, .56f, FH - .54f, .40f, .013f); t.of(Thing.METAL, .9f); for (int i = 0; i < 6; i++) { float h = y + 2.40f + i * .34f; t.rod(.010f, x - .28f, h, -.14f, x + .28f, h, -.14f, x + .28f, h, -.54f, x - .28f, h, -.54f, x - .28f, h, -.14f); } }

    private void thing(Thing t, Job.Thing q, float x, float y) {
        t.at(x, y, BACK + .05f);
        switch (q.kind) {
            case Job.WARDROBE: t.at(x, y, 0); Things.wardrobe(t); break; case Job.VASE: t.at(x, y, 0); Things.vase(t); break; case Job.SAFE: t.at(x, y, -.2f); Things.safe(t); break;
            case Job.STAND: { Job.Loot l = j.loots.get(q.loot); t.at(x, y, -.2f); Things.stand(t, l.heavy); break; } case Job.KETTLE: Things.kettle(t); break; case Job.LOO: Things.loo(t); break; case Job.PHONE: Things.phone(t); break;
            case Job.CLOCK: Things.clock(t); break; case Job.LIGHT: t.at(x, y, -.6f); Things.lightSwitch(t); break; case Job.SWITCH: Things.lever(t); break; case Job.PLATE: t.at(x, y, 0); Things.plate(t); break; case Job.FRIDGE: Things.fridge(t); break; default:
        }
    }
    // what makes a house of it: things on the walls that nobody needs, what lies under it and what stands on its roof
    private void around(Thing t) {
        int seed = j.w * 31 + j.f * 17 + j.cells; for (int q : j.start) seed = seed * 7 + q; for (Job.Loot l : j.loots) seed = seed * 13 + l.node + l.look; java.util.Random r = new java.util.Random(seed); int last = -1;
        for (int n = 0; n < j.cells; n++) { if (!j.floor[n] || j.exit[n] || j.thing[n] >= 0 && j.things.get(j.thing[n]).kind == Job.CLOCK || j.up[n] != 0 && j.fl(n) < j.f - 1 || hole(j.fl(n), j.x(n)) || j.duct[n]) continue; boolean cam = false; for (Job.Camera c : j.cameras) cam |= c.node == n; if (cam) continue; int k = r.nextInt(7); if (k == last) k = (k + 1) % 7; last = k; float x = X(n), y = Y(n); boolean low = j.thing[n] < 0; Things.decor(t, k, x, y, low); }
        t.at(0, 0, 0); float w = width(); pipe.of(Thing.METAL, .8f).hose(.11f, .016f, -1.6f, 0, 0, w * .32f, 0, 0, w * .32f, -.55f, 0, w + 1.6f, -.55f, 0); pipe.of(Thing.METAL, 1.6f); for (int i = 0; i < 6; i++) { float x = -.9f + i * (w + 1.8f) / 5, y = x < w * .32f ? 0 : -.55f; pipe.hose(.135f, .016f, x, y, 0, x + .09f, y, 0); }
        int a = r.nextInt(5); for (int i = 0; i < 3; i++) { lies[i] = new Thing(); Things.buried(lies[i], (a + i) % 5, 0, 0); at[i] = w * (.16f + .34f * i) + r.nextFloat() * .3f; }
        boolean open = true; for (int n = 0; n < j.cells; n++) open &= !(j.exit[n] && outWay(n) == 0); if (open) { a = r.nextInt(4); float x = w * (.2f + .1f * r.nextInt(2)); Things.roof(t, a, x, height()); Things.roof(t, (a + 1 + r.nextInt(3)) % 4, x + w * .45f, height()); }
    }
    private final Thing pipe = new Thing(); private final Thing[] lies = new Thing[3]; private final float[] at = new float[3];
    /** How much ground there is to see under the house, in metres. */ float depth;
    private void ground(Xray r) { if (depth < 1.3f) return; put(r, pipe, 0, -.32f - depth * .18f, 0, 0, 0, 1, 1); if (depth > 2) for (int i = 0; i < 3; i++) put(r, lies[i], at[i], -depth * (i == 1 ? .86f : .80f), 0, 0, 0, 1, 1); }
    int outWay(int n) { int x = j.x(n); return j.fl(n) > 0 ? 0 : x == 0 ? -1 : x == j.w - 1 ? 1 : 0; }
    private void exit(Thing t, int n, float x, float y) {
        int d = outWay(n); if (d != 0) { t.at(x + d * VAN, y, -.25f, d > 0 ? 0 : (float) Math.PI, 0, 0, 1); Things.van(t); t.at(0, 0, 0); return; }
        t.at(x, y, 0); t.of(Thing.WOOD, 1.2f).box(0, .42f, 0, .86f, .78f, .8f, .024f); t.of(Thing.WOOD, 2); for (int i = 0; i < 5; i++) t.rod(.012f, -.43f, .12f + i * .16f, .4f, .43f, .12f + i * .16f, .4f); t.of(Thing.METAL, 1.2f); for (int i = 0; i < 4; i++) { float a = i % 2 == 0 ? -.4f : .4f, z = i < 2 ? -.36f : .36f; t.rod(.008f, a, .8f, z, a * 1.7f, 2.5f, z); } t.of(Thing.METAL, 2).hose(.09f, .014f, 0, 2.0f, 0, 0, 2.2f, 0); t.of(Thing.PAPER, .4f).turned(0, 2.4f, 0, 20, .03f, .62f, 0, 1.25f, .9f, 1.5f, 1.9f, 1.25f, 2.8f, .7f, 3.3f, .02f, 3.5f); t.at(0, 0, 0);
    }
    /** Wires in the walls show what a switch or a plate belongs to. */
    private void wires(Thing t) {
        t.at(0, 0, 0); for (int g = 0; g < 2; g++) { float w = g == 0 ? .10f : .19f; int first = -1; for (Job.Thing q : j.things) { if ((q.kind != Job.PLATE && q.kind != Job.SWITCH) || q.group != g) continue; float x = X(q.node), y = Y(q.node); if (first < 0) first = q.id;
            for (int e = 0; e < j.cells; e++) if (j.edge[e] == Job.SHUTTER + g) wire(t, x + (q.kind == Job.PLATE ? .36f : .1f), y + (q.kind == Job.PLATE ? .03f : .5f), (j.x(e) + 1) * CW, Y(e) + 2.2f, w, q.kind == Job.PLATE);
            for (Job.Camera c : j.cameras) if (c.group == g) wire(t, x + .1f, y + .5f, X(c.node) - c.dir * .4f, Y(c.node) + 2.02f, w, false); } }
        for (Job.Thing q : j.things) if (q.kind == Job.PHONE && q.pair > q.id) { Job.Thing p = j.things.get(q.pair); wire(t, X(q.node) - .2f, Y(q.node) + .8f, X(p.node) - .2f, Y(p.node) + .8f, .27f, false); }
    }
    private void wire(Thing t, float x, float y, float x1, float y1, float w, boolean low) {
        t.of(Thing.DENSE, 1.6f); int f = (int) (y / FH), g = (int) (y1 / FH); float top = Math.max(f, g) == f ? f * FH + FH - w - .02f : g * FH - w - .02f; if (f == g) top = f * FH + FH - w - .02f; if (low && f == g) { float b = f * FH - w; t.rod(.007f, x, y, .3f, x + .03f, b, .3f, x1, b, .3f, x1 + .03f, y1, .3f); return; }
        t.rod(.007f, x, y, -.3f, x, top, -.3f, x1, top, -.3f, x1, y1, -.3f);
    }

    // ---- a moment ----------------------------------------------------------------------------------------------------------
    /** s now, n a quarter second later, f how far between them; clock runs also while the night stands still. */
    void draw(Xray r, State s, State n, float f, float dt, boolean lively) {
        clock += dt; this.dt = dt; r.draw(still); ground(r); float swing = V.sin(clock * 3.1f);
        // doors
        for (int e = 0; e < j.cells; e++) {
            int k = j.edge[e]; if (j.x(e) == j.w - 1 || k < Job.DOOR || !j.floor[e]) continue; float x = (j.x(e) + 1) * CW, y = Y(e);
            if (k < Job.SHUTTER) { boolean by = near(s, e); if (k >= Job.LOCK && !s.opened(e)) by = false; float want = by ? 1 : 0; open[e] = dt <= 0 ? want : V.near(open[e], want, 9, dt); r.draw(kit.door[k >= Job.LOCK ? 1 + k - Job.LOCK : 0], to(m, x, y, -.46f, open[e] * 1.35f, 0, 1), 1); if (k >= Job.LOCK) emblem(r, x, y, k - Job.LOCK, s.opened(e)); }
            else if (k <= Job.SHUTTER + 1) { float want = s.shut(e) ? 0 : 1; open[e] = dt <= 0 ? want : V.near(open[e], want, 10, dt); m[0] = 1; float h = 1 - open[e] * .93f; to(m, x, y + 2.12f * (1 - h), 0, 0, 0, 1); m[5] = h; r.draw(kit.shutter, m, 1 + open[e] * 1.5f); }
            else if (k >= Job.LASER && n.beam(e)) for (int i = 0; i < 4; i++) put(r, kit.ray, x, y + .1f, -.42f + i * .28f, 0, 0, 1, .8f + .2f * V.sin(clock * 30 + i));
        }
        for (Job.Thing q : j.things) {
            float x = X(q.node), y = Y(q.node), z = BACK + .05f;
            if (q.kind == Job.CLOCK) { put(r, kit.pendulum, x, y + 1.42f, z, 0, .2f * swing, 1, 1); put(r, kit.hands, x, y + 1.60f, z, 0, -(s.time() + f) * .004f - s.shift() * 2.1f, 1, 1); put(r, kit.hands, x, y + 1.60f, z, 0, -(s.time() + f) * .05f, .7f, 1); }
            else if (q.kind == Job.SWITCH) put(r, kit.handle, x, y + .52f, z + .02f, 0, s.flipped(q.group) ? -.7f : .7f, 1, 1);
            else if (q.kind == Job.PHONE) { boolean up = false; for (int g = 0; g < s.guards(); g++) if (s.guard(g, State.WHAT) == State.CALL && s.guard(g, State.AT) == q.node) up = true; for (int k = 0; k < s.thieves(); k++) if (s.thief(k, State.PHONE) == q.id) up = true; if (!up) { float sh = s.ringing() == q.id ? V.sin(clock * 60) * .05f : 0; put(r, kit.receiver, x, y + .93f + Math.abs(sh), z, 0, sh * 2, 1, 1); } }
            else if (q.kind == Job.KETTLE && s.tea()) for (int i = 0; i < 3; i++) { float u = (clock * .5f + i / 3f) % 1; put(r, kit.puff, x - .02f + V.sin(clock * 2 + i * 2) * .05f, y + 1.02f + u * .5f, z, 0, 0, .5f + u, (1 - u) * .8f); }
        }
        if (!plain) for (Job.Loot l : j.loots) if (s.loot(l.id) == -1 && cast.lift[l.id] == 0) { boolean safe = j.things.get(l.thing).kind == Job.SAFE; put(r, kit.loot(l.look), X(l.node), Y(l.node) + (safe ? .14f : l.heavy ? .22f : .69f), safe ? -.15f : -.2f, .25f, 0, l.heavy ? .95f : safe ? 1.1f : 1.15f, 1); }
        for (int i = 0; i < j.keys.size(); i++) { Job.Key k = j.keys.get(i); if (k.guard < 0 && s.key(i) < 0) put(r, kit.key[k.shape], X(k.node), Y(k.node) + 1.25f, BACK, 0, -1.2f + .05f * swing, .75f, 1); }
        for (int i = 0; i < j.cameras.size(); i++) { Job.Camera c = j.cameras.get(i); float a = V.near(0, 1, 9, .1f); int d = s.camDir(i), d2 = n.camDir(i); float yw = d > 0 ? 0 : (float) Math.PI, y2 = d2 > 0 ? 0 : (float) Math.PI, u = yw + (y2 - yw) * f; to(m, X(c.node), Y(c.node) + 2.02f, -.1f, u, 0, 1); tilt(m, s.camOn(i) ? -.32f : -1.1f); r.draw(kit.camera, m, 1); }
        if (s.lure() >= 0) put(r, kit.sausage, X(s.lure()) + .1f, Y(s.lure()), .15f, .2f, 0, 1.2f, 1);
        if (j.liftX >= 0) { float a = car(s, n, f) * FH, most = 9 * dt; carY = dt <= 0 || Math.abs(a - carY) > FH * 1.5f ? a : V.clamp(a, carY - most, carY + most); put(r, kit.car, (j.liftX + .5f) * CW, carY, 0, 0, 0, 1, 1); float hi = (j.liftHigh + 1) * FH; to(m, (j.liftX + .5f) * CW, carY + 2.24f, -.1f, 0, 0, 1); m[5] = Math.max(.01f, hi - .2f - carY - 2.24f); r.draw(kit.cable, m, 1); to(m, (j.liftX + .5f) * CW + .40f, hi + j.liftLow * FH - carY - .9f, -.35f, 0, 0, 1); r.draw(kit.weight, m, 1); }
        cast.draw(r, s, n, f, dt, clock, lively);
        for (int q = 0; q < j.cells; q++) if (j.exit[q] && outWay(q) != 0) { float a = outWay(q), x = X(q) + a * VAN; put(r, kit.tyre, x + a * .92f, .31f, .3f, 0, 0, 1, 1); put(r, kit.tyre, x - a * .92f, .31f, .3f, 0, 0, 1, 1); }
    }
    /** The floor the cabin is at: it leaves once those inside stand still, and goes with them. */
    private float car(State s, State n, float f) {
        for (int k = 0; k < s.thieves(); k++) { if (s.riding(k)) { int a = s.thief(k, State.AT) / j.w, b = s.thief(k, State.TO) / j.w; return a + (b - a) * (s.thief(k, State.PROG) + f) / 4; } } for (int k = 0; k < s.thieves(); k++) if (n.riding(k)) return n.thief(k, State.AT) / j.w;
        int to = s.carTo() == s.car() ? n.carTo() : s.carTo(); if (to == s.car()) return s.car(); return s.car() + Math.signum(to - s.car()) * (s.carProg() + (n.car() != s.car() || n.carProg() > s.carProg() ? f : 0)) / 4f;
    }
    /** Whether somebody could step into the cabin on this floor now, or in a moment. */ boolean lifted(int fl) { return Math.abs(carY - fl * FH) < .45f; }
    /** Bows a thing that points along its own x. */
    private static void tilt(float[] m, float a) { float c = V.cos(a), s = V.sin(a); for (int i = 0; i < 3; i++) { float p = m[i * 4], q = m[i * 4 + 1]; m[i * 4] = p * c + q * s; m[i * 4 + 1] = q * c - p * s; } }
    private void emblem(Xray r, float x, float y, int shape, boolean open) { put(r, kit.lock[shape], x, y + 1.02f, .52f, 0, 0, 1, open ? .25f : 1); }
    private boolean near(State s, int e) { for (int k = 0; k < s.thieves(); k++) if (cross(s.thief(k, State.AT), s.thief(k, State.TO), s.thief(k, State.PROG) < s.thief(k, State.DUR), e)) return true; for (int g = 0; g < s.guards(); g++) if (cross(s.guard(g, State.AT), s.guard(g, State.TO), s.guard(g, State.PROG) < s.guard(g, State.DUR), e)) return true; return false; }
    private boolean cross(int a, int b, boolean on, int e) { return on && a < j.cells && b < j.cells && a != b && a / j.w == b / j.w && Math.min(a, b) == e; }

    /** What people and cameras see, and rooms without light, in soft colour over the film. */
    void light(Xray r, Pen p, State s, State n, float f, float strength) {
        if (!s.lights()) for (int c = 0; c < j.cells; c++) if (j.dark[c] && j.floor[c]) { float x0 = j.x(c) * CW, x1 = x0 + CW, y = Y(c); p.ink(Pen.INK, .34f); four(r, p, x0, y, x1, y + 2.26f, 1, 1); }
        for (int g = 0; g < j.guards.size(); g++) { int c = n.reach(g); if (j.guards.get(g).kind == Job.DOG) { int w = n.guard(g, State.WHAT); if (w == State.EAT || w == State.EAT_GO || w == State.FED) continue; Actor a = null; float x = cast.dogX[g], y = cast.dogY[g]; p.ink(0xE08A1E, .16f * strength); for (int i = 3; i > 0; i--) { float w2 = CW * 2.4f * i / 3; four(r, p, Math.max(0, x - w2), y, Math.min(width(), x + w2), y + .8f, 1, 1); } continue; }
            if (c <= 0 && n.reach(g) <= 0 && j.guards.get(g).kind != Job.GUARD) continue; State q0 = s.caught() < 0 && s.guard(g, State.PROG) < s.guard(g, State.DUR) && !s.blind(g) ? s : n; if (n.blind(g)) continue; c = q0.reach(g); boolean up = n.climbing(g); glow[g] = dt <= 0 ? (up ? 0 : 1) : V.near(glow[g], up ? 0 : 1, 14, dt); if (glow[g] < .04f) continue; Actor a = cast.guard[g]; int d = q0.guard(g, State.DIR), at = q0.guardCell(g); boolean lamp = !a.key().equals("point"); float x = lamp ? a.at(People.FING_L, 0) + d * .16f : a.x + d * .15f, y = lamp ? a.at(People.FING_L, 1) - 1.42f : a.y, end = (j.x(at) + (d > 0 ? 1 : 0) + d * c) * CW, turned = s.caught() >= 0 || q0.guard(g, State.PROG) < q0.guard(g, State.DUR) ? 1 : V.clamp(V.sin(a.yaw) * d * 1.15f, 0, 1); int cl = j.x(at) + d * c; for (int q = 1; q <= c; q++) { int z = j.x(at) + d * q; if (z >= 0 && z < j.w && j.exit[at - j.x(at) + z] && outWay(at - j.x(at) + z) != 0) end = (z + (d > 0 ? 0 : 1)) * CW; } end = x + (end - x) * turned * glow[g]; if ((end - x) * d < .1f) continue; cone(r, p, x, y + 1.42f, end, Y(at) + 1.95f, Y(at) + .02f, strength); }
        for (int i = 0; i < j.cameras.size(); i++) { int c = n.camReach(i); if (c <= 0) continue; int at = j.cameras.get(i).node, d = n.camDir(i); float end = (j.x(at) + (d > 0 ? 1 : 0) + d * c) * CW, x = X(at) + d * .2f, y = Y(at) + 1.95f; cone(r, p, x, y, end, Y(at) + 1.7f, Y(at) + .02f, strength); }
    }
    private void cone(Xray r, Pen p, float x, float y, float x1, float hi, float lo, float k) {
        float a = r.sx(x, y, 0), b = r.sy(x, y, 0), c = r.sx(x1, hi, 0), d = r.sy(x1, hi, 0), e = r.sx(x1, lo, 0), f = r.sy(x1, lo, 0); p.ink(0xF4B400, 1); p.fade(a, b - 4, c, d, e, f, a, b + 4, .42f * k, .22f * k); p.ink(0xD98E00, .55f * k); float t = Math.max(2, r.zoom * .016f); p.quad(c - t, d, c + t, d, e + t, f, e - t, f);
    }
    private void four(Xray r, Pen p, float x0, float y0, float x1, float y1, float a, float b) { p.quad(r.sx(x0, y1, 0), r.sy(x0, y1, 0), r.sx(x1, y1, 0), r.sy(x1, y1, 0), r.sx(x1, y0, 0), r.sy(x1, y0, 0), r.sx(x0, y0, 0), r.sy(x0, y0, 0)); }
    void free(Gl gl) { still.free(gl); }
}
