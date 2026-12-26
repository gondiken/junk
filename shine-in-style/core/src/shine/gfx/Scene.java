package shine.gfx;

import shine.sim.Body;
import shine.sim.Room;
import shine.sim.World;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/** Draws a room with everybody in it. */
public final class Scene {
    /** Light and colour of each country, dark and restored. */
    public static float[] mood(String t) {
        if (t.equals("river")) return new float[]{.030f, .055f, .070f, .60f, .66f, .52f}; if (t.equals("orchard")) return new float[]{.050f, .042f, .060f, .74f, .66f, .48f}; if (t.equals("theatre")) return new float[]{.062f, .034f, .055f, .74f, .56f, .50f};
        if (t.equals("palace")) return new float[]{.040f, .036f, .078f, .62f, .56f, .68f}; if (t.equals("work")) return new float[]{.035f, .035f, .055f, .74f, .66f, .54f}; return new float[]{.034f, .044f, .080f, .72f, .66f, .56f};
    }
    public static final int[] FLAMES = {0xffc060, 0x70b8ff, 0x80f0a0, 0xff7050, 0xff90e0, 0xfff0a0};
    private final Pen pen; private final Stock st; public final World w; private Mesh ground; public final Dust dust; private final Mesh loose = new Mesh(2000), over = new Mesh(600);
    public float cx, cy, hw = 4.7f, hh = 10, shake; private float sx, sy; private boolean first = true; private final float[] mood; public float bright = 1; public float slowmo;
    private final float[] one = {1.2f, 1.2f, 1.2f, 1.2f, 1.2f, 1.2f}, id = new float[64], bones = new float[64];
    public final float[] path = new float[160]; public int pathN; public float lampLow = 1;
    public Scene(Pen pen, Stock st, World w, Dust dust) { this.pen = pen; this.st = st; this.w = w; this.dust = dust; mood = mood(w.r.theme); if (w.memory) { float[] m = {.105f, .074f, .040f, .92f, .70f, .42f}; System.arraycopy(m, 0, mood, 0, 6); } for (int i = 0; i < 16; i++) id[i * 4] = 1; }

    /** Looks at the child, a little ahead, and keeps to the room. */
    public void camera(float dt, float halfW, float halfH) {
        hw = halfW; hh = halfH; Body h = w.hero; float gx = h.x + h.faceX * .7f * h.walk, gy = h.y + 1.0f + h.faceY * 1.4f * h.walk; if (w.chase > 0 && !w.done) gy = h.y + 3.2f; if (w.great != null && w.great.free && w.great.state != 10) { gx = (h.x + w.great.x) / 2; gy = (h.y + w.great.y) / 2 - 3.4f; }
        boolean talk = w.great != null && w.great.free && w.great.state != 10; if (talk) gy = Math.max(h.y, w.great.y) - 3.0f; gx = w.r.w <= hw * 2 && !talk ? w.r.w / 2f : Rig.clamp(gx, hw - (talk ? 3 : .3f), w.r.w - hw + (talk ? 3 : .3f)); gy = w.r.h <= hh * 2 ? w.r.h / 2f : Rig.clamp(gy, hh - (w.great != null && w.great.free && w.great.state != 10 ? 7 : .3f), w.r.h - hh - .05f);
        float k = first ? 1 : 1 - (float) Math.exp(-dt * 5.5f); cx += (gx - cx) * k; cy += (gy - cy) * k; first = false; shake *= (float) Math.exp(-dt * 9); sx = (float) Math.sin(w.time * 71) * shake; sy = (float) Math.cos(w.time * 83) * shake;
    }
    private Mesh round;
    /** Night stones around the room, for where the view is wider than the room. */
    private Mesh around() {
        Mesh m = new Mesh(3000); m.seed(9); float x0 = Math.min(w.great == null ? 0 : -4.6f, w.r.w / 2f - hw - 1), x1 = w.r.w - x0, y0 = Math.min(-8, w.r.h / 2f - hh - 1), y1 = Math.max(w.r.h, w.r.h / 2f + hh + 1); int[] c = {0x0e1a40, 0x14245a, 0x101f4c, 0x1a2c66, 0x0b1534};
        for (float y = y0; y < y1; y += .27f) for (float x = x0; x < x1; x += .27f) { if (x > -.1f && x < w.r.w + .1f && y > -.1f && y < w.r.h + .1f) continue; double k = Math.sin(x * 12.9 + y * 78.2) * 43758.5; k -= Math.floor(k); float dip = .16f * (float) Math.sin(x * .9f); m.add(x, y + dip, .144f * (float) Math.cos(x * .9f), .25f, .25f, c[(int) (k * 5)], Mesh.GLASS); }
        return m;
    }
    private float lampX, lampY, lampR;
    public void draw(float time) {
        if (ground == null) ground = st.room(w.r.id, w.r.w, w.r.h); pen.time = time; pen.begin(.004f, .004f, .008f); pen.view(cx + sx, cy + sy, hw, hh); Body h = w.hero; float flick = 1 + .025f * (float) Math.sin(time * 11) + .02f * (float) Math.sin(time * 17.3f); pen.look(bright, 1, 1); pen.dark = w.chase > 0 ? w.dark : -999;
        pen.ambient(mood[0] * 1.6f, mood[1] * 1.6f, mood[2] * 1.6f); if (w.dayT >= 0) { float r = w.dayT * 11; pen.day(mood[3], mood[4], mood[5], 1); pen.wave(w.dayX, w.dayY, r, r < 34 ? 1 : 0); }
        // the lights
        int fc = FLAMES[w.kit.flame]; float cr = Mesh.lin(fc >> 16 & 255), cg = Mesh.lin(fc >> 8 & 255), cb = Mesh.lin(fc & 255); boolean held = w.held(); float want = held ? w.glow() * 1.16f : 0; lampR += (want - lampR) * (held ? .35f : .5f); lampX = h.x; lampY = h.mid();
        pen.light(0, lampX, lampY, lampR * flick * lampLow, 1.15f, .62f + .3f * cg, .28f + .4f * cb); float big = 1 + .22f * (w.power - 1); pen.light(1, w.fx, w.fy, held ? 0 : 3.1f * big * flick, .5f + 1.1f * cr, .3f + .9f * cg, .15f + .9f * cb);
        int n = 2; List<World.Lamp> near = new ArrayList<World.Lamp>(); for (World.Lamp l : w.lamps) if (l.glow > .02f && Math.abs(l.y - cy) < hh + 4) near.add(l);
        final float hx = cx, hy = cy; Collections.sort(near, new Comparator<World.Lamp>() { @Override public int compare(World.Lamp a, World.Lamp b) { return Float.compare(Math.abs(a.x - hx) + Math.abs(a.y - hy), Math.abs(b.x - hx) + Math.abs(b.y - hy)); } });
        for (World.Lamp l : near) if (n < 6) pen.light(n++, l.x, l.y + 1.2f, 5.2f * l.glow * flick, 1.0f, .66f, .34f); for (Body f : w.friends) if (n < 6) pen.light(n++, f.x, f.mid(), f.piece == 2 ? 2.7f : 1.6f, .8f, .55f, .32f);
        pen.lights(); w.light.carry(0, lampX, lampY, 7, true); w.light.carry(1, w.fx, w.fy, 5.5f, !held); w.light.finish(); pen.map(w.light);
        // people push the stones a little aside
        int k = 0; k = push(k, h, 1); for (Body b : w.all) if (!b.gone && !b.under && k < 11 && Math.abs(b.y - cy) < hh + 1) k = push(k, b, 1); if (!held) { pen.act[44] = w.fx; pen.act[45] = w.fy; pen.act[46] = .7f; pen.act[47] = 1.4f; } pen.actors();
        if (round == null) round = around(); pen.ground(round); pen.ground(ground);
        // things that lie on the floor
        loose.clear(); loose.seed(11); float gx = w.gateX;
        for (World.Plate p : w.plates) put("plate", p.x, p.y, 1, p.down ? .8f : 0); if (w.netT >= 0) net(); shadows(); if (w.hand) handShade();
        if (w.ringR >= 0) { int c = (int) (w.ringR * 16); for (int i = 0; i < c; i++) { float a = i * 6.283f / c, x = w.ringX + (float) Math.cos(a) * w.ringR, y = w.ringY + (float) Math.sin(a) * w.ringR; if (!w.r.inWall(x, y) && w.light.sees(w.ringX, w.ringY, x, y)) loose.add(x, y, a, .16f, .30f, i % 2 == 0 ? 0xffd870 : 0xfff4c8, Mesh.FIRE); } }
        if (h.fill != null && !w.fallen) lifeRing(false, time); pen.loose(loose);
        for (World.Mirror m : w.mirrors) thing("mirror", m.x, m.y, m.a, 1); for (World.Bar b : w.bars) bar(b);
        for (World.Block b : w.blocks) if (!b.broken) rubble(b);
        // people from the back to the front
        List<Object> all = new ArrayList<Object>(); for (Body b : w.all) if (!b.gone && !b.under) all.add(b); all.addAll(w.friends); if (!(w.fallen && w.fallT > .15f)) all.add(h); all.addAll(w.lamps); for (World.Door d : w.doors) if (first(d)) all.add(d); if (gx > 0) all.add("gate");
        Collections.sort(all, new Comparator<Object>() { @Override public int compare(Object a, Object b) { return Float.compare(depth(b), depth(a)); } });
        for (Object o : all) { if (o instanceof Body) body((Body) o); else if (o instanceof World.Lamp) lamp((World.Lamp) o, time); else if (o instanceof World.Door) { World.Door d = (World.Door) o; gate(d.x + width(d) / 2f, d.y, width(d) / 2f, d.k, false); } else gate(gx, w.gateY, Math.max(1, gates() / 2f), w.gateK, true); }
        // what flies
        loose.clear(); loose.seed(12); if (!w.fallen) lifeRing(true, time); for (World.Shard s : w.shards) { float a = (float) Math.atan2(s.vy, s.vx); loose.add(s.x, s.y, 0, .9f, .9f, 0x6040ff, Mesh.GLOW); loose.alpha(.5f); loose.add(s.x, s.y, a, .36f, .17f, 0xd8c8ff, Mesh.FIRE); loose.add(s.x - s.vx * .035f, s.y - s.vy * .035f, a, .18f, .12f, 0x8060e0, Mesh.FIRE); }
        dust.draw(loose); flame(time, cr, cg, cb, fc); for (int i = 0; i < pathN; i++) { float f = 1 - .6f * i / Math.max(1, pathN), z = .15f; loose.add(path[i * 2], path[i * 2 + 1], .6f + i, z * (.6f + .4f * f), z * (.6f + .4f * f), 0xffe08a, Mesh.FIRE); loose.alpha(.35f + .6f * f); }
        pen.loose(loose); if (w.hand) hand();
    }
    private static float depth(Object o) { return o instanceof Body ? ((Body) o).y + (((Body) o).kind == Body.FRIEND ? .75f : ((Body) o).kind == Body.HERO ? -.45f : 0) : o instanceof World.Lamp ? ((World.Lamp) o).y : 1e6f; }
    private int gates() { int n = 0; for (char c : w.r.c) if (c == '^') n++; return n; }
    private boolean first(World.Door d) { for (World.Door e : w.doors) if (e.y == d.y && e.x == d.x - 1) return false; return true; }
    private int width(World.Door d) { int n = 1; for (boolean more = true; more; ) { more = false; for (World.Door e : w.doors) if (e.y == d.y && e.x == d.x + n) { n++; more = true; break; } } return n; }
    private int push(int k, Body b, float s) { pen.act[k * 4] = b.x; pen.act[k * 4 + 1] = b.y + .05f; pen.act[k * 4 + 2] = .42f * b.size; pen.act[k * 4 + 3] = s; return k + 1; }
    private void put(String t, float x, float y, float s, float lit) { int f = loose.n; loose.add(st.thing(t), x, y, s); for (int i = f; i < loose.n; i++) loose.zero(i); if (lit > 0) loose.add(x, y, 0, 2.2f, 1.5f, 0xffd060, Mesh.GLOW); }
    private void shade(float x, float y, float s, float a) { loose.add(x, y, 0, 1.15f * s, .42f * s, 0x000000, Mesh.SHADE); loose.alpha(a); }
    private void shadows() { shade(w.hero.x, w.hero.y, .95f, .55f); for (Body b : w.all) if (!b.gone && !b.under) shade(b.x, b.y, b.size, .5f); for (Body b : w.friends) shade(b.x, b.y, 1, .5f); for (World.Lamp l : w.lamps) shade(l.x, l.y, .7f, .5f); }
    /** Bone table for something stiff, turned by a. */
    private float[] turn(float a) { float c = (float) Math.cos(a), s = (float) Math.sin(a); for (int i = 0; i < 16; i++) { bones[i * 4] = c; bones[i * 4 + 1] = s; bones[i * 4 + 2] = bones[i * 4 + 3] = 0; } return bones; }
    private void thing(String t, float x, float y, float a, float s) { pen.figure(st.thing(t), a == 0 ? id : turn(a), x, y, s, false, one); }

    private void body(Body b) {
        int who = b.kind == Body.GREAT ? b.look : b.who; Mesh m = st.man(who, b.kind < Body.FRIEND && b.kind != Body.GREAT && b.kind != Body.COPY && b.free && b.shown > 1.095f); b.rig.solve(); float s = st.size[who] * b.size * (b.kind == Body.HERO ? 1.14f : 1); if (b.kind == Body.HERO && !w.fallen) { over.clear(); over.add(b.x, b.y + .85f, 0, 1.9f, 2.7f, 0x04050a, Mesh.SHADE); over.alpha(.75f); over.add(b.x, b.y + .85f, 0, 2.3f, 2.9f, 0xffb050, Mesh.GLOW); over.alpha(w.held() ? .22f : .42f); pen.loose(over); } boolean own = b.kind == Body.HERO || b.kind == Body.FRIEND || b.free; if (own) pen.ambient(mood[0] * 1.9f + .10f, mood[1] * 1.9f + .09f, mood[2] * 1.9f + .07f); pen.figure(m, b.rig.m, b.x, b.y, s, b.flip, b.fill); if (own) pen.ambient(mood[0] * 1.6f, mood[1] * 1.6f, mood[2] * 1.6f);
        if (b.kind == Body.SHIELD && !b.free) { float a = (float) Math.atan2(b.faceY, b.faceX); boolean behind = b.faceY > .5f; pen.figure(st.thing("shield"), turn(a + 1.571f), b.x + b.faceX * .42f, b.y + .95f + b.faceY * .34f, .95f, false, one); }
        if (b.kind == Body.SHIELD && !b.free && b.lit && w.held()) { over.clear(); float a = (float) Math.atan2(-b.faceY, -b.faceX); for (int i = -2; i <= 2; i++) { float q = a + i * .38f, r = .78f + .06f * (float) Math.sin(w.time * 6); over.add(b.x + (float) Math.cos(q) * r, b.y + .75f + (float) Math.sin(q) * r, q, .2f, .13f, 0xffd060, Mesh.FIRE); } pen.loose(over); } // his back is open
        if (b.kind == Body.GREAT && b.look == 5 && !b.free) { float a = (float) Math.atan2(b.faceY, b.faceX); pen.figure(st.thing("shield"), turn(a + 1.571f), b.x + b.faceX * .75f, b.mid() + b.faceY * .7f, 2.1f, false, one); }
        if (b.kind == Body.SHY && b.state < 5) { over.clear(); int c = 14; for (int i = 0; i < c; i++) { float a = i * 6.283f / c + w.time * (b.lit ? 1.2f : 0); over.add(b.x + (float) Math.cos(a) * .62f, b.y + .1f + (float) Math.sin(a) * .3f, a, .13f, .17f, b.lit ? 0xffd060 : 0x7088d0, b.lit ? Mesh.FIRE : Mesh.GLASS); } pen.loose(over); } // the ring lights up while they dare to walk
        if (b.kind == Body.TWIN && !b.free && b.twin != null && b.who < b.twin.who) { over.clear(); float dx = b.twin.x - b.x, dy = b.twin.y - b.y; int n = (int) (Math.hypot(dx, dy) / .22f); for (int i = 1; i < n; i++) { float k = i / (float) n; over.add(b.x + dx * k, b.y + .95f + dy * k - .5f * (float) Math.sin(k * 3.1416f), (float) Math.atan2(dy, dx), .17f, .07f, b.twinT > 0 || b.twin.twinT > 0 ? 0xffd060 : 0xd83848, b.twinT > 0 || b.twin.twinT > 0 ? Mesh.FIRE : Mesh.GLASS); } pen.loose(over); }
    }
    private void lamp(World.Lamp l, float time) {
        thing("lamp", l.x, l.y, 0, 1); if (l.group > 0) { over.clear(); int c = l.group == 1 ? 0x3a8ad0 : l.group == 2 ? 0xd05a3a : 0x4aa85a; for (int i = -1; i <= 1; i++) over.add(l.x + i * .16f, l.y + .10f, 0, .15f, .15f, c, Mesh.GLASS); pen.loose(over); }
        if (!l.lit) { over.clear(); for (int i = 0; i < 10; i++) { float a = i * .6283f + time * .5f, q = .52f + .06f * (float) Math.sin(time * 3); over.add(l.x + (float) Math.cos(a) * q, l.y + 1.1f + (float) Math.sin(a) * q, a, .09f, .14f, 0xffcc50, Mesh.FIRE); } over.alpha(.75f); pen.loose(over); over.clear(); over.add(l.x, l.y + 1.0f, 0, 1.9f, 1.9f, 0xffa040, Mesh.GLOW); over.alpha(.32f); pen.loose(over); }
        if (l.glow > .05f) { over.clear(); over.add(l.x, l.y + 1.5f, 0, 2.2f, 2.4f, 0xffa040, Mesh.GLOW); over.alpha(.55f * l.glow); pen.loose(over); thing("fire", l.x, l.y + 1.36f, .06f * (float) Math.sin(time * 7 + l.x), l.glow * (.95f + .06f * (float) Math.sin(time * 13 + l.y))); }
    }
    private final float[] gb = new float[64];
    private void gate(float x, float y, float half, float open, boolean main) {
        float e = open * open * (3 - 2 * open); for (int i = 0; i < 16; i++) { gb[i * 4] = 1; gb[i * 4 + 1] = 0; gb[i * 4 + 2] = gb[i * 4 + 3] = 0; }
        // the two halves of the curtain draw aside
        curtain(x - half * .78f * e, y, half, 1 - .78f * e, 1); curtain(x + half * .78f * e, y, half, 1 - .78f * e, 2); pen.figure(st.thing("arch"), gb, x, y, half, false, one);
        if (!main) { over.clear(); return; } over.clear(); int need = w.needed(), have = w.have(); if (w.handNeed > 0) { need = w.handNeed; have = w.handGot; } if (w.great != null) { need = w.great.need; have = Math.min(w.great.got, need); } float g = Math.min(.24f, 2.6f / Math.max(1, need)); for (int i = 0; i < need; i++) { float px = x + (i - (need - 1) / 2f) * g, py = y + half * 2.38f + .28f; over.add(px, py, .785f, g * .74f, g * .74f, i < have ? 0xffc840 : 0x3a3040, i < have ? Mesh.FIRE : Mesh.STONE); } pen.loose(over);
    }
    private void curtain(float x, float y, float half, float sq, int group) {
        float[] f = {0, group == 1 ? 1.2f : 0, group == 2 ? 1.2f : 0, 0, 0, 0}; for (int i = 0; i < 16; i++) gb[i * 4] = 1; Mesh m = st.thing("gate"); pen.squeeze = sq; pen.figure(m, gb, x, y, half, false, f); pen.squeeze = 1;
    }
    private void bar(World.Bar b) { over.clear(); over.seed(5); for (int i = 0; i < 10; i++) for (int j = 0; j < 3; j++) over.add(b.x - .81f + i * .18f, b.y - .16f + j * .16f, 0, .17f, .15f, j == 1 ? 0xffd050 : 0xe8a838, Mesh.GOLD); for (int i = 0; i < 11; i++) { over.add(b.x - .9f + i * .18f, b.y + .28f, 0, .16f, .08f, 0xb0222c, Mesh.GLASS); over.add(b.x - .9f + i * .18f, b.y - .28f, 0, .16f, .08f, 0xb0222c, Mesh.GLASS); } pen.loose(over); }
    private void rubble(World.Block b) { over.clear(); over.seed(b.x * 7 + b.y * 13); for (int i = 0; i < 22; i++) { float h = (i * 37 % 100) / 100f, v = (i * 61 % 100) / 100f; over.add(b.x + .08f + .84f * h, b.y + .08f + .84f * v, i * 1.3f, .34f, .28f, i % 3 == 0 ? 0x9a8c78 : i % 3 == 1 ? 0x7a6c5c : 0xb8aa92, Mesh.STONE); } for (int i = 0; i < 6; i++) over.add(b.x + .15f + i * .14f, b.y + .5f + ((i * 5 % 4) - 1.5f) * .12f, (i % 2 == 0 ? .8f : -.7f), .24f, .05f, 0x1a1014, Mesh.STONE); pen.loose(over); }
    private void net() { float k = Math.min(1, w.netT / .55f), a = w.netT > 3.8f ? Math.max(0, (4.5f - w.netT) / .7f) : 1; int c = k < 1 ? 0xffb050 : 0xe8dcc0; for (int i = 0; i < 40; i++) { float t = i * 6.283f / 40; loose.add(w.netX + (float) Math.cos(t) * 1.45f, w.netY + (float) Math.sin(t) * 1.45f, t + 1.57f, .2f, .10f, c, k < 1 ? Mesh.FIRE : Mesh.GLASS); loose.alpha(a); } if (k >= 1) for (int d = -1; d <= 1; d += 2) for (int l = -3; l <= 3; l++) { float o = l * .42f, r = (float) Math.sqrt(Math.max(0, 2.0f - o * o)); for (float t = -r; t < r; t += .2f) { float x = (o - t * d) * .707f, y = (t + o * d) * .707f; loose.add(w.netX + x, w.netY + y, d * .785f + 1.57f * 0, .19f, .055f, 0xd8c8a0, Mesh.GLASS); loose.alpha(a); } } }
    /** The child's life: gold stones that circle, half of them behind. */
    private void lifeRing(boolean front, float time) { int n = Math.max(w.kit.life() + w.extra, w.life); Body h = w.hero; for (int i = 0; i < n; i++) { float a = time * 1.1f + i * 6.283f / n, s = (float) Math.sin(a); if (s < 0 != front) continue; float x = h.x + (float) Math.cos(a) * .72f, y = h.y + .32f + s * .26f; if (i < w.life) { loose.add(x, y, a * .5f, .19f, .19f, 0xffc840, Mesh.GOLD); loose.add(x, y, a * .5f, .12f, .12f, 0xffd878, Mesh.FIRE); } else { loose.add(x, y, a * .5f, .13f, .13f, 0x4a3a30, Mesh.STONE); } } }
    private void flame(float time, float cr, float cg, float cb, int fc) {
        if (w.held()) { if (w.fallen) return; Body h = w.hero; float px = h.rig.x(Rig.PROP, .42f, 2.56f), py = h.rig.y(Rig.PROP, .42f, 2.56f), s = st.size[0]; float x = h.x + (h.flip ? -px : px) * s, y = h.y + py * s; fire(x, y, .95f, time, fc); return; }
        float big = 1 + .30f * (w.power - 1); for (int i = 1; i < w.trailN; i++) { float k = 1 - i / (float) w.trailN, z = .26f * k * big; loose.add(w.trail[i * 2], w.trail[i * 2 + 1], i * .9f, z, z, k > .6f ? 0xfff0b0 : fc, Mesh.FIRE); loose.alpha(.35f + .6f * k); } fire(w.fx, w.fy - .1f, 1.0f * big, time * 1.6f, fc);
    }
    private void fire(float x, float y, float s, float time, int fc) {
        loose.add(x, y + .1f * s, 0, 2.3f * s, 2.3f * s, fc, Mesh.GLOW); loose.alpha(.62f); int f = loose.n; loose.add(st.thing("fire"), 0, 0, 1); float c = (float) Math.cos(.10f * Math.sin(time * 7)), sn = (float) Math.sin(.10f * Math.sin(time * 7)), t = s * (1 + .07f * (float) Math.sin(time * 19)); loose.place(f, x, y, c * t, sn * t, w.kit.flame == 0 ? -1 : fc);
    }
    private void handShade() { float s = w.handState == 0 ? .7f + .25f * Math.min(1, w.handT / 2) : w.handState == 1 ? 1.15f : 1.3f; if (w.handState == 3) return; loose.add(w.handX, w.handY + .1f, 0, 3.4f * s, 2.5f * s, 0, Mesh.SHADE); loose.alpha(.72f); if (w.handState <= 1) { int n = 22; float r = w.handState == 1 ? 1.05f : 1.05f + .8f * Math.max(0, 1 - w.handT / 1.5f); for (int i = 0; i < n; i++) { float a = i * 6.283f / n + w.time; loose.add(w.handX + (float) Math.cos(a) * r, w.handY + .1f + (float) Math.sin(a) * r * .8f, a, .12f, .2f, w.handState == 1 ? 0xff5030 : 0xc87858, w.handState == 1 ? Mesh.FIRE : Mesh.GLASS); } } }
    /** The great sleeve thins out while the child is behind it. */
    private final float[] sleeve = {1.2f, 1.2f, 1.2f, 1.2f, 1.2f, 1.2f};
    private void hand() { float hx = Math.abs(w.hero.x - w.handX), hy = w.hero.y - w.handY; boolean hid = hx < 1.5f && hy > -.4f; sleeve[0] += ((hid ? .42f : 1.2f) - sleeve[0]) * .12f; float up = w.handState == 0 ? 7.5f - Math.min(1, w.handT) * 2.6f : w.handState == 1 ? 4.9f - 4.9f * (float) Math.pow(Math.min(1, w.handT / .62f), 3) + .6f * (float) Math.sin(Math.min(1, w.handT / .3f) * 3.14f) : w.handState == 2 ? 0 : w.handT * 3; if (w.handState == 0 && w.handT < .3f) up = 7.5f * w.handT / .3f; pen.figure(st.thing("hand"), w.handState == 2 ? turn(.03f * (float) Math.sin(w.time * 20) * Math.max(0, .5f - w.handT)) : turn(.05f * (float) Math.sin(w.time * 1.5f)), w.handX, w.handY - .2f + up, 1, false, sleeve); }
    public void close() { if (round != null) round.free(pen.gl); round = null; if (ground != null) ground.free(pen.gl); pen.drop(w.light); ground = null; }
}
