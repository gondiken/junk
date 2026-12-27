package ashore.game;

import ashore.gfx.*;
import ashore.sim.*;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

/** Paints one stretch while it is being played. */
public final class Scene {
    public final Paint pt; public final People people; public final Props props; public World w; public Actor her; private final HashMap<Integer, Actor> cast = new HashMap<Integer, Actor>();
    private List<Body> still = new ArrayList<Body>(); private final HashMap<Level.Solid, Body> moving = new HashMap<Level.Solid, Body>(); private final HashMap<Object, float[]> bones = new HashMap<Object, float[]>(); private final HashMap<Object, float[]> walk = new HashMap<Object, float[]>();
    public float time, camYaw, camX, camY, camZ, tx, ty, tz, shake, hitGlitch; private float lift, near = 1; private boolean cut = true; /** No quick flashes for eyes that mind them. */ public boolean quiet;
    /** What a touch would take now, and what the finger is on. */ public Object aim; public boolean hints = true;
    private final float[] o = new float[4], q = new float[4]; private float ropeT; private double fxSeed;
    // flying bits: x y z vx vy vz life age size colour kind
    private final float[][] bits = new float[180][11]; private int bitAt;
    // the arc of a swing or a throw
    private final float[] trail = new float[60]; private int trailN; private float trailT = 9;

    public Scene(Paint pt, People people, Props props) { this.pt = pt; this.people = people; this.props = props; her = Actor.hero(people); }

    // ---- the lands: each with its hour and its air ---------------------------------------------------------------------
    /** part: how far through the land, 0 to 1. */
    public static Paint.Look look(int land, float part) {
        Paint.Look l = new Paint.Look();
        switch (land) {
            case 0: l.sky(.35f, .05f, .3f, 1.0f, 0xfff2c0, 0xffc85a, 0xff8060, 0xc85a90, 0x503a90, 0x1c2460).sun(-2.3f, .5f, 1.1f).air(0xc07090, .010f).bed(Mat.SAND7, 1.2f, .16f, 0); break;
            case 1: l.sky(-.5f, .06f, .35f, 1f, 0xfff0b0, 0xffb43a, 0xe8542c, 0xa03a68, 0x4a2468, 0x181c44).sun(-2.2f, .5f, 1.1f).air(0xa04868, .010f).bed(Mat.SAND, 1.2f, .16f, 0); break;
            case 2: l.sky(.7f, .10f, .25f, .9f, 0xf8ffb0, 0xd8d050, 0x709a50, 0x2f6a68, 0x1c3c58, 0x101c38).sun(-2.0f, .6f, 1.1f).air(0x3a6a64, .012f).bed(Mat.SAND3, 1.0f, .2f, 0); break;
            case 3: l.sky(-.2f, .3f, .2f, .75f, 0xffffff, 0xfff0d8, 0xf0c8d0, 0xb0a8d8, 0x7088c0, 0x406098).sun(-2.4f, .8f, 1.05f).air(0xc0b4d0, .016f).bed(Mat.SAND6, 1.5f, .15f, 0); break;
            case 4: l.sky(.9f, .35f, .3f, 1.2f, 0xe8fff0, 0x60d0d8, 0x2a5ca0, 0x342a78, 0x1a1648, 0x0a0a24).sun(-2.0f, .9f, .8f).air(0x141c4c, .020f).bed(Mat.SAND4, 1.8f, .2f, 0); break;
            case 5: l.sky(-.7f, .4f, .4f, .8f, 0xffffff, 0xfff4c0, 0x90d8e8, 0x3a98d8, 0x2060b0, 0x203878).sun(-2.3f, .75f, 1.2f).air(0x90b8d8, .008f).bed(Mat.SAND2, 1.5f, .2f, 0); break;
            default: l.sky(.2f, .02f, .25f, 1.05f, 0xf0ff90, 0xe0c040, 0xd06040, 0x7a4060, 0x3a3858, 0x20243c).sun(-2.2f, .45f, 1.1f).air(0x685068, .012f).bed(Mat.SAND5, 1f, .2f, .3f);
        }
        l.sky[24] += .5f * (part - .5f); return l;
    }
    private Paint.Look base;

    public void enter(World w, float part) {
        this.w = w; props.free(); still = props.still(w.L); moving.clear(); bones.clear(); walk.clear(); cast.clear(); for (Level.Solid s : w.L.solids) if (Props.moves(s)) moving.put(s, props.one(s, w.L)); base = look(w.L.land, part); if (w.L.dark) { base.sun(-2.0f, .9f, .62f); base.bright = .92f; } pt.look = base; pt.ground = w.L.first < 1e8f || w.L.great > 0; cut = true; hitGlitch = 0; aim = null; trailT = 9; for (float[] b : bits) b[6] = 0; her.phase = 0;
    }
    public void leave(Gl g) { for (Body b : still) b.free(g); for (Body b : moving.values()) b.free(g); still = new ArrayList<Body>(); moving.clear(); }

    // ---- what happens ------------------------------------------------------------------------------------------------------
    public void on(int e, float x, float y, float z, float how) {
        switch (e) {
            case World.HURT: hitGlitch = 1; shake = .35f; break; case World.LAND: if (how > 5) puff(x, y, z, 5, 0, 1.4f); break; case World.JUMP: puff(x, y, z, 3, 0, 1); break; case World.CATCH_GRIP: sparks(x, y, z, 5, 0xffe060); break; case World.BREAK: burst(x, y, z, 14, w.L.land == 1 ? 0xd08a48 : 0xf0b080); shake = .2f; break;
            case World.WAVE: shake = 1.2f; break; case World.SLAM: puff(x, y, z, 16, 0, 3); shake = .4f; break; case World.FLIP: burst(x, y + .3f, z, 6, 0xf0586a); break; case World.FOUND: burst(x, y, z, 16, 0xffe060); hitGlitch = .5f; break; case World.LIT: burst(x, y, z, 22, 0xffe060); break; case World.TEAR: burst(x, y, z, 18, 0xff3b2e); hitGlitch = .8f; shake = .5f; break; case World.IRON_GIVES: case World.FREE: burst(x, y, z, 20, 0xd7f23a); hitGlitch = .6f; break;
            case World.BOUNCE: burst(x, y + .5f, z, 7, 0xff90b0); break; case World.HEAL: burst(x, y, z, 10, 0xff3b2e); break; case World.LOST: hitGlitch = Math.max(hitGlitch, .6f); break; case World.BUMP: puff(x, y, z, 3, 0, .8f); break; case World.PLATE_ON: if (how > 0) sparks(x, y, z, 6, 0xd7f23a); break; default:
        }
        if (e == World.THROW || e == World.TOSS) { trailN = 0; trailT = 0; }
    }
    private float rnd() { fxSeed += 1; return V.hash(fxSeed); }
    private void bit(float x, float y, float z, float vx, float vy, float vz, float life, float size, int rgb, int kind) { float[] b = bits[bitAt++ % bits.length]; b[0] = x; b[1] = y; b[2] = z; b[3] = vx; b[4] = vy; b[5] = vz; b[6] = life; b[7] = 0; b[8] = size; b[9] = rgb; b[10] = kind; }
    private void puff(float x, float y, float z, int n, int c, float v) { int rgb = c != 0 ? c : w.water > y + .2f ? 0x8ff0dc : w.L.land == 4 ? 0x3c5078 : 0xe0a070; for (int i = 0; i < n; i++) { float a = rnd() * 6.28f, s = v * (.4f + rnd()); bit(x, y + .1f, z, V.cos(a) * s, .4f + rnd() * v * .7f, V.sin(a) * s, .35f + .3f * rnd(), .10f + .1f * rnd() * v, rgb, 0); } }
    private void burst(float x, float y, float z, int n, int rgb) { for (int i = 0; i < n; i++) { float a = rnd() * 6.28f, s = 1.5f + 3 * rnd(); bit(x, y, z, V.cos(a) * s, 1 + 4 * rnd(), V.sin(a) * s, .4f + .4f * rnd(), .09f + .12f * rnd(), i % 4 == 0 ? 0xf3e9d2 : rgb, 1); } }
    private void sparks(float x, float y, float z, int n, int rgb) { for (int i = 0; i < n; i++) { float a = rnd() * 6.28f; bit(x, y, z, V.cos(a) * 3, 2 * rnd() - .5f, V.sin(a) * 3, .22f, .06f, rgb, 1); } }

    // ---- the eye ------------------------------------------------------------------------------------------------------------
    private void eye(float dt) {
        float want = 0, dist = 4.7f, up = 2.55f, ahead = 2.4f; float hx = w.x, hy = w.y, hz = w.z; boolean fight = w.great != null && !w.great.over && w.great.kind != Great.SEA && w.y < 3;
        if (fight) { Great g = w.great; want = (float) Math.atan2(g.x - w.x, g.z - w.z); dist = 5.8f; up = 3.0f; ahead = 2.8f; } else if (w.great != null && w.great.kind == Great.SEA) { dist = 7.5f; up = 3.2f; ahead = 5; } else if (w.L.folk > 0) { dist = 6f; up = 3.4f; }
        if (w.state == World.ROPE || w.state == World.TOW) { dist += 1.1f; up += .2f; } if (w.state == World.DONE) { dist = 3.6f; up = 1.7f; ahead = .4f; want = w.great == null || w.great.kind != Great.SEA ? 2.5f : 0; }
        camYaw += V.turn(want - camYaw) * (1 - (float) Math.exp(-(fight ? 2.6f : 1.8f) * dt)); if (cut) camYaw = want;
        float s = V.sin(camYaw), c = V.cos(camYaw); // stays in the open: if something stands between, it comes nearer and higher
        float bestN = 1, bestL = 0; boolean ok = false; for (int i = 0; i < 6 && !ok; i++) { float n = 1 - i * .11f, l = i * .75f; float ex = hx - s * dist * n, ez = hz - c * dist * n, ey = hy + up + l; ok = w.clear(hx, hy + 1.6f, hz, ex, ey, ez) && w.blocked(ex, ey - .5f, ez, .5f, 1.0f, 0) == null; if (ok || i == 5) { bestN = n; bestL = l; } }
        float k = 1 - (float) Math.exp(-4.5f * dt); near += (bestN - near) * (cut ? 1 : k); lift += (bestL - lift) * (cut ? 1 : k); float gx = hx + s * ahead * 1.0f, gy = hy + 1.15f, gz = hz + c * ahead; float kh = cut ? 1 : 1 - (float) Math.exp(-9 * dt), kv = cut ? 1 : 1 - (float) Math.exp(-(w.state == World.AIR || w.state == World.GROUND ? 5 : 7) * dt);
        tx += (gx - tx) * kh; tz += (gz - tz) * kh; ty += (gy - ty) * kv; camX = tx - s * (dist * near + ahead); camZ = tz - c * (dist * near + ahead); camY = ty + up - 1.15f + lift + .45f; cut = false;
        float f = w.floor(camX, camZ, camY + 6, .3f); if (f > -50 && camY < f + .7f) camY = f + .7f; if (w.water > 0 && camY < w.water + .8f) camY = w.water + .8f;
        if (shake > 0) shake -= dt; float sh = quiet ? 0 : Math.min(.12f, Math.max(0, shake) * .25f); int tick = (int) (time * 24); float jx = (V.hash(tick) - .5f) * sh, jy = (V.hash(tick + 40) - .5f) * sh;
        pt.camera(new float[]{camX + jx, camY + jy, camZ}, new float[]{tx + jx, ty + .35f, tz}, .76f, (V.hash(tick + 9) - .5f) * sh * .2f); pt.shadows(hx + s * 5, hy, hz + c * 5, 15);
    }

    // ---- everything ------------------------------------------------------------------------------------------------------------
    public void frame(float dt) {
        time += dt; if (hitGlitch > 0) hitGlitch = Math.max(0, hitGlitch - dt * 1.8f); float sg = w.sign; boolean wet = w.tide == World.IN || w.tide == World.OUT;
        pt.time = time; pt.sea = w.water; pt.seaShow = wet ? 1 : 0; pt.glitch = quiet ? hitGlitch * .3f : Math.min(.9f, hitGlitch * .7f + (w.tide == World.SIGNS ? .22f * sg : w.tide == World.IN && w.L.stay - w.tideT < 1.5f ? .35f : 0)); pt.duo = 0; pt.look.wet = Math.max(base.wet, w.tide == World.SIGNS ? sg : wet ? .8f : 0); pt.clearLines(); eye(dt);
        for (Body b : still) pt.add(b, 2.0f, true); float[] id = new float[12]; for (Level.Solid s : w.L.solids) { Body b = moving.get(s); if (b == null || s.gone) continue; float[] m = bone(s, 12); float j = s.shake > 0 ? .05f * V.sin(time * 60) * s.shake * 4 : 0; float rock = s.look == Level.FLOAT && s.on ? .05f * V.sin(time * 2 + s.id) : 0; Props.place(m, 0, 0, 0, 0, 0, 0, 0, 1); m[3] = s.dx + j; m[7] = s.dy + rock; m[11] = s.dz; boolean hot = s.look == Level.FLOAT && s.on; pt.add(b, m, null, s.cx(), (s.y0 + s.y1) / 2 + s.dy, s.cz(), hot ? .06f : .01f, 0, 2.2f, hot ? .4f : 0, 0, s.id); }
        for (Level.Grip g : w.L.grips) if (g.kind != Level.CLEAT) { float[] p = w.place(g); if (g != w.tied && V.len(p[0] - camX, p[1] - camY, p[2] - camZ) < 2.4f) continue; float[] m = bone(g, 12); float sw = g.kind == Level.BELL && g.swing > 0 ? .7f * V.sin(time * 13) * g.swing : .06f * V.sin(time * 1.4 + g.id); if (g == w.tied && w.state == World.ROPE) sw = 0; Props.place(m, 0, p[0], p[1] - (g.kind == Level.CHAIN ? (g.used ? .7f : .35f * Math.min(1, g.pull)) : 0), p[2] - (g.kind == Level.LAMP ? .45f : 0), 0, 0, sw, 1); pt.add(props.grip(g.kind, g.kind == Level.LAMP && g.used), m, null, p[0], p[1], p[2], .05f, 0, 2.2f, .3f, 0, g.id); }
        things(dt); beasts(dt); if (w.great != null) great(dt); folk(dt); hero(dt); rope(dt); water(dt); air(dt); if (hints && !w.won) targets(); pt.frame();
    }
    private float[] bone(Object k, int n) { float[] b = bones.get(k); if (b == null) bones.put(k, b = new float[n]); return b; }

    // ---- her -------------------------------------------------------------------------------------------------------------------
    private float bend, hang; private int lastState = -1; private float stT;
    private void hero(float dt) {
        Actor a = her; Rig r = a.rig; float v = V.hyp(w.vx, w.vz); if (w.state != lastState) { lastState = w.state; stT = 0; } stT += dt; Pose p = a.go(w.state == World.GROUND ? v : 0, dt, 1); java.util.Arrays.fill(r.hold, 0); float lean = 0, tilt = 0, yaw = w.face, y = w.y; float[] rp = {w.hx, w.hy, w.hz}; a.fear = w.sign > 0 && w.y < w.L.high ? .8f : 0; a.anger = w.great != null && !w.great.over ? .4f : 0; a.joy = 0; a.sad = 0;
        switch (w.state) {
            case World.AIR: { float up = V.clamp(w.vy / 6, -1, 1); if (w.kit.glide && w.vy < -1 && w.vy > -4 && stT > .3f) { p.arm(0, .5f, 1, .1f, .3f, .9f, 0, 1).arm(1, -.5f, 1, .1f, -.3f, .9f, 0, 1); p.leg(0, .1f, -1, .25f, .05f, -1, -.35f, 1).leg(1, -.1f, -1, -.05f, -.05f, -1, -.5f, 1); sail(r); } else { float f = V.step(-.2f, .8f, up), k = Math.min(1, stT * 9); p.arm(0, .55f, -.35f + .5f * f, .5f, .3f, .2f + .5f * f, .7f, k).arm(1, -.75f, -.1f + .3f * (1 - f), -.45f, -.4f, .3f, -.2f, k); p.leg(0, .06f, -.45f - .4f * (1 - f), .9f - .5f * (1 - f), .02f, -1, -.35f + .4f * (1 - f), k).leg(1, -.06f, -1, -.35f + .5f * (1 - f), -.04f, -.75f, -.75f + .8f * (1 - f), k); lean = .12f * k * (f > .5f ? 1 : -.4f); } break; }
            case World.ROPE: case World.TOW: {
                float dx = w.hx - w.x, dy = w.hy - w.y - 1.75f, dz = w.hz - w.z, l = Math.max(.2f, V.len(dx, dy, dz)), f = (dx * V.sin(yaw) + dz * V.cos(yaw)) / l; hang += (V.clamp((float) Math.atan2(f, Math.max(.3f, dy / l)), -.75f, .75f) - hang) * Math.min(1, dt * 10); lean = hang * .8f; float k = Math.min(1, stT * 8), fwd = V.clamp((w.vx * V.sin(yaw) + w.vz * V.cos(yaw)) / 9, -1, 1); p.arm(0, .12f, 1, .1f, .02f, 1, .1f, k).arm(1, -.12f, 1, .15f, -.02f, 1, .1f, k); p.gripL = p.gripR = 1; p.leg(0, .07f, -1, .15f + .75f * fwd, .02f, -.9f, .1f + .35f * fwd - .4f * (1 - Math.abs(fwd)), k).leg(1, -.07f, -1, -.05f + .55f * fwd, -.02f, -.8f, -.55f + .3f * fwd, k);
                float ux = dx / l, uy = dy / l, uz = dz / l; ropeHands(r, w.x + ux * .22f, w.y + 1.72f + uy * .2f, w.z + uz * .22f, ux, uy, uz, k); break; }
            case World.HAUL: { float dx = w.hx - w.x, dy = w.hy - w.y - 1.5f, dz = w.hz - w.z, l = Math.max(.2f, V.len(dx, dy, dz)); lean = V.clamp(V.hyp(dx, dz) / l * .75f, 0, .7f); p.arm(0, .1f, .8f, .8f, 0, .7f, .8f, 1).arm(1, -.1f, .8f, .8f, 0, .7f, .8f, 1); p.gripL = p.gripR = 1; float s = V.sin(time * 14); p.leg(0, .08f, -.8f, .55f + .25f * s, .02f, -1, -.4f, 1).leg(1, -.08f, -.8f, .4f - .25f * s, -.02f, -1, -.5f, 1); ropeHands(r, w.x + dx / l * .5f, w.y + 1.35f + dy / l * .5f, w.z + dz / l * .5f, dx / l, dy / l, dz / l, 1); break; }
            case World.CLIMB: { float u = w.climbPart(), top = w.climbTop(), s = V.sin(yaw), c = V.cos(yaw), ex = w.climbX() - s * .45f, ez = w.climbZ() - c * .45f, k = 1 - V.step(.72f, 1, u); r.hold[0] = r.hold[4] = k; r.hold[1] = ex + c * .24f; r.hold[2] = r.hold[6] = top + .04f; r.hold[3] = ez - s * .24f; r.hold[5] = ex - c * .24f; r.hold[7] = ez + s * .24f; lean = .45f * V.sin(Math.PI * V.clamp(u * 1.1f, 0, 1)); float m = V.step(.35f, .75f, u) * (1 - V.step(.85f, 1, u)); p.arm(0, .3f, .7f, .6f, .1f, .5f, .8f, k).arm(1, -.3f, .7f, .6f, -.1f, .5f, .8f, k); p.leg(0, .15f, -.3f, .95f, .05f, -1, -.3f, m).leg(1, -.05f, -1, -.2f, -.05f, -.9f, -.5f, Math.max(m, .6f * k)); break; }
            case World.PULL: { float dx = w.hx - w.x, dy = w.hy - w.y - 1.1f, dz = w.hz - w.z, l = Math.max(.3f, V.len(dx, dy, dz)), k = Math.min(1, stT * 7), j = .03f * V.sin(time * 31); lean = (-.32f + j) * k; p.arm(0, .12f, -.55f, .8f, -.15f, .15f, 1, k).arm(1, -.12f, -.7f, .45f, .1f, .1f, 1, k); p.leg(0, .16f, -.85f, .55f, .05f, -1, .15f, k).leg(1, -.16f, -.8f, .1f, -.1f, -.8f, -.75f, k); p.v[1] -= .16f * k; p.gripL = p.gripR = 1; ropeHands(r, w.x + dx / l * .52f, w.y + 1.02f, w.z + dz / l * .52f, dx / l, dy / l, dz / l, k); a.anger = .8f; if (w.braced) y += 0; break; }
            case World.SWEPT: lean = w.stateT * 2.6f; tilt = .5f; p.arm(0, .8f, .4f, V.sin(time * 7), .5f, .5f, .5f, 1).arm(1, -.8f, .5f, V.cos(time * 6), -.5f, .3f, .6f, 1); a.fear = 1; break;
            case World.DONE: { a.joy = 1; a.fear = 0; if (w.stateT < 1.1f) { p.arm(0, .15f, .8f, .7f, .05f, 1, .4f, V.step(0, .2f, w.stateT)); } else p.blend(a.act("wave", 0) == null ? p : p, 0); if (w.stateT >= 1.1f) { a.act("wave", w.stateT - 1.1f); yaw = V.turn(w.face + (V.turn(camYaw + 3.14f - w.face)) * V.step(1.1f, 1.7f, w.stateT)); } break; }
            default: if (w.L.wind) lean += .05f * V.sin(time * 3); if (v > 5) lean += .07f; bend += (V.clamp(V.turn(yaw - a.yaw) * 6, -.3f, .3f) - bend) * Math.min(1, dt * 6); tilt = bend * .6f; if (w.landT < .22f) p.v[1] -= .13f * V.sin(Math.PI * w.landT / .22f);
        }
        if (w.held != null) { p.arm(0, .35f, .9f, .25f, -.25f, 1, .1f, 1).arm(1, -.35f, .9f, .25f, .25f, 1, .1f, 1); p.gripL = p.gripR = .7f; }
        if (w.throwT < .30f && w.state != World.HAUL) { float u = w.throwT / .30f; p.arm(1, -.25f - .3f * (1 - u), .75f, -.6f + 1.8f * u, -.1f, .9f - .9f * u, -.4f + 1.6f * u, V.step(0, .2f, u) * (1 - V.step(.75f, 1, u))); p.twist(1, (.5f - u) * -.8f, .1f, 0); p.gripR = 1 - u; }
        if (w.tossT < .32f) { float u = w.tossT / .32f; p.arm(0, .25f, .8f - 1.0f * u, -.2f + 1.3f * u, .05f, .8f - .7f * u, .3f + .9f * u, 1 - V.step(.7f, 1, u)).arm(1, -.25f, .8f - 1.0f * u, -.2f + 1.3f * u, -.05f, .8f - .7f * u, .3f + .9f * u, 1 - V.step(.7f, 1, u)); p.twist(1, 0, -.2f + .5f * u, 0); }
        if (w.hurtT > 1.1f) { float k = (w.hurtT - 1.1f) * 2; p.twist(1, .3f * k, -.4f * k, 0); a.fear = 1; }
        if (w.state == World.GROUND && w.tide == World.SIGNS && v < .5f) p.twist(2, .5f * V.sin(time * 1.3), -.1f, 0);
        r.lean = lean; r.tilt = tilt; a.x = w.x; a.y = y; a.z = w.z; a.yaw = yaw; if (r.lean != 0 && w.state != World.PULL && w.state != World.GROUND) { float m = .95f; a.x += V.sin(yaw) * -V.sin(lean) * m * .0f; }
        a.set(dt); boolean blink = w.hurtT > 0 && w.hurtT < 1.5f && !quiet && (int) (time * 12) % 3 == 0; a.draw(pt, .12f, w.hurtT > 1.2f && !quiet ? .5f : 0, blink ? .8f : .12f, 2);
    }
    /** Both hands on the rope, one above the other. */
    private void ropeHands(Rig r, float x, float y, float z, float ux, float uy, float uz, float k) { r.hold[0] = r.hold[4] = k; r.hold[1] = x + ux * .1f; r.hold[2] = y + uy * .1f; r.hold[3] = z + uz * .1f; r.hold[5] = x - ux * .14f; r.hold[6] = y - uy * .14f; r.hold[7] = z - uz * .14f; }
    private void sail(Rig r) { pt.spot(w.x, w.y + 2.3f, w.z, o); float m = o[3]; Lines l = pt.world; l.depth = o[2]; l.ink(0xf0dcb8, 1).seed((int) (time * 12)); for (int i = 0; i < 5; i++) l.ring(o[0], o[1] + i * m * .06f, m * (.75f - i * .06f), m * .28f, 3.3f, .46f, m * .12f, 2); }

    // ---- her rope ----------------------------------------------------------------------------------------------------------------
    private final float[] line = new float[40], deep = new float[20], hand = new float[3];
    /** A rope between two points, hanging a little. */
    public void rope(float ax, float ay, float az, float bx, float by, float bz, float sag, float thick, int rgb, double seed) { int n = 14, m = 0; for (int i = 0; i < n; i++) { float t = i / (n - 1f); if (!pt.spot(ax + (bx - ax) * t, ay + (by - ay) * t - sag * 4 * t * (1 - t), az + (bz - az) * t, o)) continue; line[m * 2] = o[0]; line[m * 2 + 1] = o[1]; deep[m] = o[2]; m++; } float s = pt.h / 1000f; pt.world.ink(0x14101c, .8f).seed(seed); pt.world.line(line, deep, m, (thick + 2.2f) * s, 1 * s, true); pt.world.ink(rgb, 1).seed(seed + 1); pt.world.line(line, deep, m, thick * s, 1.2f * s, true); }
    private void rope(float dt) {
        Rig r = her.rig; float s = pt.h / 1000f; int tick = (int) (time * 12); r.palm(1, hand);
        if (w.tied != null) { float sag = w.out ? .25f : 0; if (!w.out) ropeT += dt; r.palm(0, hand); rope(hand[0], hand[1], hand[2], w.hx, w.hy, w.hz, sag, 3.2f, w.state == World.PULL && w.great != null ? 0xd7f23a : 0xfff0c8, tick / 2); float[] m = bone("hook", 12); float dx = w.hx - w.x, dz = w.hz - w.z; Props.place(m, 0, w.hx, w.hy, w.hz, (float) Math.atan2(dx, dz), 0, 0, 1.3f); pt.add(props.hook(), m, null, w.hx, w.hy, w.hz, 0, 0, 1.6f, 0, 0, 1); }
        else { // coiled at the belt
            int b = People.PELVIS * 3; float c = V.cos(w.face), sn = V.sin(w.face); float x = r.at[b] + c * .22f - sn * .02f, y = r.at[b + 1] + .02f, z = r.at[b + 2] - sn * .22f - c * .02f; if (pt.spot(x, y, z, o)) { pt.world.depth = o[2] - .0f; for (int i = 0; i < 3; i++) { pt.world.ink(i == 0 ? 0x2a1a20 : 0xf0dca8, 1).seed(4 + i); pt.world.ring(o[0] + i * s, o[1] + o[3] * .1f, o[3] * (.07f + .012f * i), o[3] * (.13f + .012f * i), 0, 1.1f, 2.2f * s, .5f * s); } } }
        // the painted arc behind a throw or a swing
        trailT += dt; boolean live = w.out || w.state == World.ROPE; if (live) { if (trailN < 20) trailN++; for (int i = trailN - 1; i > 0; i--) { trail[i * 3] = trail[i * 3 - 3]; trail[i * 3 + 1] = trail[i * 3 - 2]; trail[i * 3 + 2] = trail[i * 3 - 1]; } trail[0] = w.out ? w.hx : w.x; trail[1] = w.out ? w.hy : w.y + .9f; trail[2] = w.out ? w.hz : w.z; trailT = 0; } else if (trailN > 0) trailN--;
        if (trailN > 3) { int[] C = {0xd7f23a, 0xff3b2e, 0xf3e9d2}; for (int k = 0; k < 3; k++) { int m = 0; for (int i = 0; i < trailN; i++) if (pt.spot(trail[i * 3], trail[i * 3 + 1] + (k - 1) * .09f, trail[i * 3 + 2], o)) { line[m * 2] = o[0]; line[m * 2 + 1] = o[1]; deep[m++] = o[2]; } pt.world.ink(C[k], .9f).seed(tick + k * 7); pt.world.line(line, deep, m, (5 - k) * s, 2 * s, false); } }
    }

    // ---- things and creatures ----------------------------------------------------------------------------------------------------
    private Actor cast(int id, boolean friend) { int k = friend ? 1000 + id : id; Actor a = cast.get(k); if (a == null) cast.put(k, a = friend ? Actor.friend(people, id) : Actor.somebody(people, id)); return a; }
    private void things(float dt) {
        for (World.Thing t : w.things) {
            if (t.gone) continue; if (t.kind == Level.MAN) { if (t.man != null) continue; Actor a = cast(t.extra == Levels.CROWD ? 40 : t.extra, t.extra != Levels.CROWD); boolean near = V.hyp(t.x - w.x, t.z - w.z) < 9; a.go(0, dt, t.extra); a.x = t.x; a.y = t.y - (t.coming ? .6f : 0); a.z = t.z; a.yaw = (float) Math.atan2(w.x - t.x, w.z - t.z); a.fear = w.sign > .2f ? 1 : .2f; if (t.coming) { a.pose.arm(0, .4f, .9f, .5f, .2f, .9f, .4f, 1).arm(1, -.4f, .9f, .5f, -.2f, .9f, .4f, 1); a.rig.lean = .5f; } else { a.rig.lean = 0; a.act("wave", a.t); } a.set(dt); a.draw(pt, .1f, 0, .1f, 0); if (t.extra == Levels.CROWD) for (int i = 1; i < 4; i++) { Actor b = cast(40 + i, false); b.go(0, dt, i); b.x = t.x + (i == 1 ? -.75f : i == 2 ? .75f : 0); b.z = t.z + (i == 3 ? .8f : .35f); b.y = t.y; b.yaw = a.yaw; if (i != 2) b.act("wave", b.t); b.set(dt); b.draw(pt, .06f, 0, 0, 0); } continue; }
            float[] m = bone(t, 12); boolean held = t.held; float x = t.x, y = t.y, z = t.z, sp = t.kind == Level.FIND ? time * .9f : t.turn; if (held) { float[] at = her.rig.at; int a = People.HAND_L * 3, b = People.HAND_R * 3; x = (at[a] + at[b]) / 2; y = (at[a + 1] + at[b + 1]) / 2 - .02f; z = (at[a + 2] + at[b + 2]) / 2; } if (t.kind == Level.FIND || t.kind == Level.HEART) y += .28f + .08f * V.sin(time * 2.2 + t.home);
            Props.place(m, 0, x, y, z, held ? w.face : sp * .6f, held ? 0 : t.flying || t.thrown || t.coming ? sp : 0, 0, t.kind == Level.FIND ? 1.25f : 1); boolean loud = t.kind == Level.FIND; if (t.resting && t.kind == Level.FIND) continue; pt.add(props.thing(t.kind, w.L.land), m, null, x, y, z, .06f, 0, 2.2f, loud ? .4f : .2f, loud ? 3 : 0, t.home); if (loud) eyeMark(x, y + .25f, z, .75f, .9f);
        }
    }
    /** The scribble that keeps turning up: an eye in rings. */
    public void eyeMark(float x, float y, float z, float r, float a) { if (!pt.spot(x, y, z, o)) return; float m = o[3] * r, s = pt.h / 1000f; int tick = (int) (time * (quiet ? 2 : 6)); Lines l = pt.world; l.depth = o[2] + .0004f; l.ink(0x35e0d2, a).seed(tick); l.ring(o[0], o[1], m, m * .62f, V.hash(tick) * 6, 1.5f, 3.2f * s, 2 * s); l.ink(0xf3e9d2, a).seed(tick + 3); l.ring(o[0], o[1], m * .92f, m * .5f, 1, 1.05f, 2.2f * s, 2 * s); }
    private float[] walk(Object k) { float[] a = walk.get(k); if (a == null) walk.put(k, a = new float[4]); return a; }
    private void beasts(float dt) {
        for (World.Beast b : w.beasts) {
            if (b.gone) continue; float v = V.hyp(b.vx, b.vz); float[] k = walk(b); k[0] += v * dt * 5; k[1] += (Math.min(1, v) - k[1]) * Math.min(1, dt * 8);
            switch (b.kind) {
                case Level.POT: case Level.CRAB: { float[] m = bone(b, Props.CRAB_BONES * 12); float open = b.mode == 1 ? 1 : b.mode == 2 ? Math.max(0, .1f - b.t) : .25f + .15f * V.sin(time * 3 + b.p.phase), up = b.mode == 1 ? V.step(0, .5f, b.t) : b.mode == 2 ? Math.max(0, .3f - b.t * 2) : 0; Props.crabPose(m, b.x, b.y, b.z, b.face, 1.05f, k[0], k[1], open, up, time + b.p.x); pt.add(props.crab(false), m, null, b.x, b.y + .4f, b.z, b.mode == 1 ? .3f : .08f, 0, 2.3f, b.mode == 1 ? .8f : .1f, b.mode == 1 ? 4 : 1, 7); if (b.kind == Level.POT) { float[] c = bone(k, 12); Props.place(c, 0, b.x, b.y + .02f, b.z, b.face, .1f * V.sin(k[0]), .06f * V.sin(k[0] * .7), 1); pt.add(props.pot(), c, null, b.x, b.y + .9f, b.z, .04f, 0, 2.2f, .1f, 0, 8); } break; }
                case Level.EEL: { float[] m = bone(b, 96); float out = b.mode == 3 ? 1 : b.act, per = b.p.period > 0 ? b.p.period : 3.2f, u = (w.time + b.p.phase) % per; if (out < .02f && !(u < .7f && b.mode != 3)) { if (per - u > 1) break; } float peek = u < .7f ? .12f * V.step(0, .4f, u) : 0; float reach = b.p.b > 0 ? b.p.b : 3.2f; Props.eelPose(m, b.hx + V.sin(b.face) * (reach - 4.1f) * Math.max(0, out - .3f), b.mode == 3 ? b.y : b.hy, b.hz + V.cos(b.face) * (reach - 4.1f) * Math.max(0, out - .3f), b.face, Math.max(out, peek), time, .75f * out); pt.add(props.eel(false), m, null, b.hx + V.sin(b.face) * 1.5f, b.hy, b.hz + V.cos(b.face) * 1.5f, .1f, 0, 2.4f, u < .95f && u > .2f || out > .4f ? .8f : .1f, 2, 9); break; }
                case Level.URCHIN: { float[] m = bone(b, 12); Props.place(m, 0, b.x, b.y, b.z, b.p.x, 0, 0, 1.1f + .04f * V.sin(time * 2 + b.x)); pt.add(props.urchin(), m, null, b.x, b.y, b.z, .05f, 0, 2.2f, .3f, 0, 10); break; }
                case Level.JELLY: { float[] m = bone(b, 96); Props.jellyPose(m, b.x, b.y + .1f, b.z, b.act > 0 ? b.act * 2.4f : 0, time + b.p.phase); pt.add(props.jelly(), m, null, b.x, b.y, b.z, .07f, 0, 2.2f, .2f, 1, 11); break; }
                case Level.GULL: { float[] m = bone(b, 96); float fl = V.sin(time * (b.mode == 2 ? 17 : b.mode == 1 ? 4 : 7) + b.p.phase); Props.birdPose(m, b.x, b.y, b.z, b.face, b.mode == 1 && b.t > .7f ? .6f : b.mode == 2 ? -.35f : 0, b.mode == 0 ? .25f : 0, b.p.extra == 1 ? 1.75f : 1.15f, fl, b.mode == 1 && b.t > .7f ? .7f : 0, b.mode == 1 ? .4f : .05f); pt.add(props.bird(false), m, null, b.x, b.y, b.z, .1f, 0, 2.3f, b.mode == 1 ? .8f : .15f, 1, 12); break; }
                case Level.RAY: if (w.tide == World.IN) { float[] m = bone(b, 84); Props.rayPose(m, b.x, b.y, b.z, b.face, time, 1.25f); pt.add(props.ray(), m, null, b.x, b.y, b.z, .1f, 0, 2.3f, .4f, 1, 13); } break;
                case Level.ANGLER: { float[] m = bone(b, 84); float jaw = b.mode == 1 ? V.step(0, .5f, b.t) : b.mode == 2 ? Math.max(0, .15f - b.t) : b.mode == 4 ? 0 : .08f; Props.anglerPose(m, b.x, b.y - (b.mode == 4 ? .3f : 0), b.z, b.face, 1.15f, jaw, time); boolean seen = b.mode == 1 || b.mode == 2; pt.add(props.angler(false), m, null, b.x, b.y + 1, b.z, .08f, 0, seen ? 2.6f : 1.2f, seen ? .9f : 0, 2, 14); break; } default:
            }
        }
    }
    private void great(float dt) {
        Great g = w.great; if (g.mode == Great.LEAVE && g.t > (g.result == 2 ? 6 : 3)) return; float[] k = walk(g); float t = time, loose = g.glow > 0 ? .3f : g.mode == Great.HURT ? .7f : 0, hue = g.mode == Great.TELL ? .9f : g.mode == Great.STUCK ? .35f : .2f, sink = g.mode == Great.LEAVE && g.result == 1 ? Math.min(3, g.t * 1.2f) : 0; if (quiet) loose *= .4f;
        float tell = g.mode == Great.TELL ? V.step(0, .6f, g.t) : 0, hit = g.mode == Great.STRIKE ? g.act : g.mode == Great.STUCK ? 1 : g.mode == Great.REEL ? g.act : 0; boolean rush = g.attack == Great.RUSH; float dx = g.x - k[2], dz = g.z - k[3]; k[2] = g.x; k[3] = g.z; k[0] += Math.min(1, V.hyp(dx, dz)) * 2.2f; k[1] += ((V.hyp(dx, dz) > .01f ? 1 : 0) - k[1]) * Math.min(1, dt * 6); float jit = g.mode == Great.TELL ? .06f * V.sin(t * 40) : 0; Body body; float[] m; float cx = g.x, cy = g.y + 2, cz = g.z;
        switch (g.kind) {
            case Great.CRAB: { m = bone(g, Props.CRAB_BONES * 12); float ex = g.x, ez = g.z; if (!rush && hit > 0) { float d = V.hyp(g.tx - g.x, g.tz - g.z), f = Math.max(0, d - 4.6f) * hit; ex += (g.tx - g.x) / Math.max(.1f, d) * f; ez += (g.tz - g.z) / Math.max(.1f, d) * f; } Props.crabPose(m, ex + jit, g.y - sink, ez, g.face, 3.3f, k[0], k[1], tell > 0 ? .9f : hit > 0 ? 0 : .3f, rush ? tell * .4f : tell > 0 ? tell : hit > 0 ? -.35f * hit : 0, t); body = props.crab(true); break; }
            case Great.EEL: { m = bone(g, 96); float d = V.hyp(g.tx - g.x, g.tz - g.z); boolean out = g.mode != Great.WAIT && g.mode != Great.GO; float up = out ? Math.min(1, g.mode == Great.TELL ? g.t * 2 : 1) : 0; if (g.mode == Great.WAIT && g.t < .5f && g.turn > 0) up = 1 - g.t * 2; if (g.mode == Great.LEAVE) up = Math.max(0, 1 - g.t); eelGreat(m, g, up, hit, t); body = props.eel(true); break; }
            case Great.OCTOPUS: { m = bone(g, 31 * 12); int arm = 0; float best = 9; float aim = (float) Math.atan2(g.tx - g.x, g.tz - g.z) - g.face; for (int i = 0; i < 6; i++) { float e = Math.abs(V.turn(i * 1.0472f + .52f - aim)); if (e < best) { best = e; arm = i; } } float turn = V.turn(aim - (arm * 1.0472f + .52f)); Props.octopusPose(m, g.x + jit, g.y - sink, g.z, g.face + (tell > 0 || hit > 0 ? turn : 0), 2.5f, t, tell > 0 || hit > 0 ? arm : -1, Math.max(tell, hit), hit); body = props.octopus(); break; }
            case Great.ANGLER: { m = bone(g, 84); Props.anglerPose(m, g.x, g.y - sink, g.z, g.face, 2.2f, g.mode == Great.TELL ? tell : g.mode == Great.RUSH ? .9f : g.mode == Great.STRIKE ? 1 - hit : g.mode == Great.STUCK ? .45f + .1f * V.sin(t * 9) : .1f, t); body = props.angler(true); break; }
            case Great.SKUA: { m = bone(g, 96); float hover = 2.6f * (1 - hit) + (tell > 0 ? 1.2f * tell : 0) + .4f; if (g.mode == Great.RUSH) hover = 1.1f; float bx = g.x, bz = g.z; if (!rush && hit > 0) { bx += (g.tx - g.x) * hit * .85f; bz += (g.tz - g.z) * hit * .85f; } boolean st = g.mode == Great.STUCK; Props.birdPose(m, bx, g.y + (st ? 1.7f : hover + .5f) - sink, bz, g.face, st ? .65f : g.mode == Great.RUSH ? .1f : tell * -.4f, 0, 3.4f, st ? .5f + .2f * V.sin(t * 22) : V.sin(t * (g.mode == Great.RUSH ? 3 : 6.5f)), st ? .3f : 0, tell > 0 ? .8f : .1f); if (g.mode == Great.LEAVE && g.result == 2) for (int i = 0; i < 8; i++) m[i * 12 + 7] += g.t * g.t * 1.6f; body = props.bird(true); break; }
            default: { m = bone(g, 26 * 12); float rise = g.mode == Great.LEAVE ? (g.result == 1 ? Math.max(0, 1 - g.t * .5f) : 1 - .35f * Math.min(1, g.t * .4f)) : V.step(0, 1, g.wake) * (.62f + .25f * tell + .3f * hit); float lean = g.mode == Great.STRIKE ? 1.6f * hit : g.mode == Great.STUCK ? .5f : tell * -.6f; float near = g.mode == Great.STUCK ? g.act * 3 : 0; Props.seaPose(m, g.x, g.y - 5.5f, g.z - near, rise, lean, t, g.turn % 2 == 1 && g.mode != Great.STUCK ? 0 : V.clamp(g.tx, -10, 10)); body = props.sea(); cy = g.y + 3; seaTell(g, tell, hit); break; }
        }
        pt.add(body, m, null, cx, cy, cz, .08f + (g.mode == Great.HURT ? .5f : 0), loose, 3.2f, hue, g.mode == Great.TELL ? 7 : 2, 21);
        for (Great.Spot s : g.spots) { if (s.done || g.over) continue; if (s.kind == Great.IRON && (g.kind != Great.SEA || g.turn >= 5)) { float[] h = bone(s, 12); if (g.kind == Great.EEL && g.mode == Great.WAIT) continue; Props.place(h, 0, s.x, s.y, s.z, g.face + 3.14f + (s.n - 1) * .5f, -.5f, 0, 1.5f); h[3] += V.sin(g.face) * .5f; h[11] += V.cos(g.face) * .5f; pt.add(props.harpoon(), h, null, s.x, s.y, s.z, .05f, 0, 2.4f, .7f, 1, 22 + s.n); }
            if (s.pull > .02f) gauge(s.x, s.y, s.z, s.pull, s.kind == Great.SOFT ? 0xff3b2e : 0xd7f23a); }
        if (g.mode == Great.TELL && g.kind != Great.SEA) mark(g.tx, g.tz, g.attack == Great.RUSH ? 1.5f : 1.9f, tell);
        for (float[] p : w.L.posts) if (!g.over && V.hyp(p[0] - w.x, p[2] - w.z) < 1.7f && pt.spot(p[0], p[1] + .1f, p[2], o)) { pt.world.depth = o[2]; pt.world.ink(0xd7f23a, .9f).seed((int) (time * 6)); pt.world.ring(o[0], o[1], o[3] * .9f, o[3] * .3f, 0, 1.6f, 3 * pt.h / 1000f, 2); }
    }
    private void eelGreat(float[] m, Great g, float up, float hit, float t) { float[] b = new float[96]; Props.place(b, 0, g.x, g.y - 6 + 5.2f * up, g.z, g.face, -1.35f + .1f * V.sin(t * 2), 0, 1.75f); System.arraycopy(b, 0, m, 0, 12); float over = V.mix(.33f + .05f * V.sin(t * 3), .60f, hit); if (g.mode == Great.TELL) over = .2f; for (int i = 1; i < 7; i++) Props.joint(m, i, i - 1, 0, 0, i * .58f, .1f * V.sin(t * 2.4 - i), i < 2 ? .1f : over, 0); Props.joint(m, 7, 6, 0, -.05f, 3.35f, 0, g.mode == Great.TELL ? .9f : .35f, 0); }
    /** Where it will strike: rings drawn on the ground. */
    private void mark(float x, float z, float r, float k) { float y = Math.max(0, w.floor(x, z, 3, 0)) + .03f; float s = pt.h / 1000f; int tick = (int) (time * 12); Lines l = pt.world; for (int q = 0; q < 2; q++) { int m = 0, n = 19; for (int i = 0; i < n; i++) { float a = i * 6.2832f / (n - 1), rr = r * (1.35f - .35f * k) * (1 + .06f * (V.hash(tick + i + q * 30) - .5f)) - q * .3f; if (pt.spot(x + V.cos(a) * rr, y, z + V.sin(a) * rr, o)) { line[m * 2] = o[0]; line[m * 2 + 1] = o[1]; deep[m++] = o[2]; } } l.ink(q == 0 ? 0xff3b2e : 0xf3e9d2, .95f * k).seed(tick + q); l.line(line, deep, m, (q == 0 ? 7 : 3) * s, 2 * s, true); } }
    private void seaTell(Great g, float tell, float hit) { if (tell <= 0 || g.turn >= 5) return; boolean wide = g.wide(); float y = g.y + .04f, s = pt.h / 1000f; int tick = (int) (time * 12); Lines l = pt.world; float a = wide ? -11.5f : g.tx - 2.4f, b = wide ? 11.5f : g.tx + 2.4f; for (int i = 0; i < 9; i++) { float x = a + (b - a) * (i + .5f) / 9 + .2f * V.hash(tick + i); int m = 0; for (int j = 0; j < 6; j++) if (pt.spot(x + .3f * V.sin(j + tick), y, 3.3f - (j / 5f) * 9 * tell, o)) { line[m * 2] = o[0]; line[m * 2 + 1] = o[1]; deep[m++] = o[2]; } l.ink(i % 3 == 0 ? 0xf3e9d2 : 0x35e0d2, .9f).seed(tick + i); l.line(line, deep, m, 6 * s, 2 * s, false); } }
    private void gauge(float x, float y, float z, float k, int rgb) { if (!pt.spot(x, y, z, o)) return; float s = pt.h / 1000f, r = Math.max(26 * s, o[3] * .55f); pt.over.ink(0x14101c, .6f).seed(3); pt.over.ring(o[0], o[1], r, r, -1.57f, 1, 9 * s, 0); pt.over.ink(rgb, 1).seed((int) (time * 12)); pt.over.ring(o[0], o[1], r, r, -1.57f, Math.min(1, k), 8 * s, 1); }

    // ---- those who follow ----------------------------------------------------------------------------------------------------------
    private void folk(float dt) {
        for (World.Folk f : w.folk) { if (f.lost) continue; Actor a = cast(f.look, false); float v = V.hyp(f.vx, f.vz); a.go(v, dt, f.id); a.x = f.x; a.y = f.y; a.z = f.z; a.yaw = f.face; a.rig.lean = v > 3 ? .1f : 0; boolean drown = f.drown > 0; if (f.fear > .3f) a.pose.arm(0, .6f, .8f, .2f, .3f, .9f, .1f, Math.min(1, f.fear * 1.5f)).arm(1, -.6f, .7f, .3f, -.3f, .9f, .1f, Math.min(1, f.fear * 1.5f)); if (f.carried) a.rig.lean = .6f; else if (f.safe && w.won) a.act("cheer", a.t); if (drown) { a.y = w.water - 1.5f - f.drown * .15f; } a.set(dt); a.draw(pt, .05f, 0, drown ? .9f : 0, drown ? 3 : 0); if (drown) call(f.x, w.water + .3f, f.z); }
    }
    private void call(float x, float y, float z) { if (!pt.spot(x, y + .6f, z, o)) return; float s = pt.h / 1000f; int t = (int) (time * 8); pt.over.ink(0xff3b2e, 1).seed(t); pt.over.ring(o[0], o[1], 30 * s, 30 * s, 0, 1.6f, 5 * s, 3 * s); }

    // ---- the water --------------------------------------------------------------------------------------------------------------------
    private void water(float dt) {
        float s = pt.h / 1000f; int tick = (int) (time * (quiet ? 4 : 12)); Lines l = pt.world; if (!pt.ground) return; float c = V.cos(camYaw), sn = V.sin(camYaw);
        if (w.tide == World.SIGNS) { // a white line grows along the edge of the world, and wet lines run over the sand towards her
            float k = w.sign; for (int q = 0; q < 3; q++) { int m = 0; for (int i = 0; i < 19; i++) { float a = camYaw + (i - 9) * .085f, d = 150 - 60 * k; if (pt.spot(camX + V.sin(a) * d, (q * .9f + 5.5f) * k * k + .8f * (V.hash(i + tick * 3 + q * 50) - .5f) * k + .2f, camZ + V.cos(a) * d, o)) { line[m * 2] = o[0]; line[m * 2 + 1] = o[1]; deep[m++] = o[2]; } } l.ink(q == 0 ? 0xffffff : q == 1 ? 0x8ff0dc : 0x14848c, Math.min(1, k * 2.5f)).seed(tick + q); l.line(line, deep, m, (3 + 13 * k) * s, 3 * s, true); }
            int n = (int) (4 + 12 * k); for (int i = 0; i < n; i++) { float id = i + (int) (time * 1.3f + V.hash(i * 3.3)) * 17, u = (time * 1.3f + V.hash(i * 3.3)) % 1, px = (V.hash(id * 1.7) - .5f) * 22, pz = 34 * (1 - u) - 4; int m = 0; for (int j = 0; j < 7; j++) { float wx = tx + c * (px + .5f * V.sin(j * .9f + id)) + sn * (pz + j * .8f), wz = tz - sn * (px) + c * (pz + j * .8f); if (pt.spot(wx, Paint.dune(wx, wz, pt.look.dunes) + .05f, wz, o)) { line[m * 2] = o[0]; line[m * 2 + 1] = o[1]; deep[m++] = o[2]; } } l.ink(i % 3 == 0 ? 0xffffff : 0x8ff0dc, .85f * k * V.sin(Math.PI * u)).seed(id); l.line(line, deep, m, 5 * s, 1 * s, false); }
        }
        if (w.tide == World.IN || w.tide == World.OUT) { // foam on the water's face, and the first wave as a wall
            float u = w.L.stay - w.tideT, lev = w.water + .05f; if (lev > .1f) for (int i = 0; i < 46; i++) { float id = i * 7.1f + (int) (time * .8f + V.hash(i * 5.7)) * 13, f = (time * .8f + V.hash(i * 5.7)) % 1, a = V.hash(id) * 40 - 4, b = (V.hash(id + 3) - .5f) * (8 + a * 1.2f), wx = camX + sn * a + c * b, wz = camZ + c * a - sn * b - f * 1.5f; int m = 0; float len = .7f + 1.6f * V.hash(id + 5); for (int j = 0; j < 6; j++) if (pt.spot(wx + c * (j / 5f - .5f) * len, lev + .1f * V.sin(j * 1.3f + id), wz - sn * (j / 5f - .5f) * len, o)) { line[m * 2] = o[0]; line[m * 2 + 1] = o[1]; deep[m++] = o[2]; } l.ink(i % 3 == 0 ? 0xffffff : i % 3 == 1 ? 0x8ff0dc : 0x5ad0c8, .9f * V.sin(Math.PI * f)).seed(id); l.line(line, deep, m, V.clamp(60 / (6 + a), 3, 10) * s, 1 * s, false); }
            if (w.tide == World.IN && u < 2.4f) { float d = 62 - u * 36; for (int r = 0; r < 9; r++) { int m = 0; float hh = (1 - r / 8f) * 6.5f * Math.min(1, u * 2 + .4f); for (int i = 0; i < 17; i++) { float b = (i - 8) * 3.6f, wv = 1.2f * V.sin(b * .35f + u * 3) + (V.hash(i + tick * 5 + r * 40) - .5f) * .7f; if (pt.spot(tx + sn * (d + wv + r * .4f) + c * b, Math.max(.1f, hh + wv * .4f), tz + c * (d + wv + r * .4f) - sn * b, o)) { line[m * 2] = o[0]; line[m * 2 + 1] = o[1]; deep[m++] = o[2]; } } l.ink(r == 0 ? 0xffffff : r < 3 ? 0xbff5e8 : r < 5 ? 0x35c0b8 : 0x0f6a78, 1).seed(tick + r); if (m > 2) { float th = pt.spot(tx + sn * d, 2, tz + c * d, o) ? o[3] : 10; l.line(line, deep, m, Math.min(pt.h * .12f, th * 1.7f), 3 * s, true); } } }
        }
        if (w.state != World.SWEPT && w.water > w.y + 1.15f && pt.spot(w.x, w.y + 2.4f, w.z, o)) for (int i = 0; i < (int) Math.ceil(w.breath); i++) { pt.over.ink(0x8ff0dc, 1).seed(i + tick); pt.over.ring(o[0] + (i - (w.kit.breath - 1) / 2) * 26 * s, o[1] - 6 * s * V.sin(time * 5 + i), 9 * s, 9 * s, 0, 1.2f, 4 * s, 1); }
        if (w.sign > .5f && w.tide == World.IN) return;
    }

    // ---- bits in the air, wind, light in the dark ---------------------------------------------------------------------------------------
    private void air(float dt) {
        Lines l = pt.world; float s = pt.h / 1000f; for (float[] b : bits) { if (b[6] <= 0) continue; b[7] += dt; if (b[7] > b[6]) { b[6] = 0; continue; } b[4] -= (b[10] > 0 ? 9 : 2) * dt; b[0] += b[3] * dt; b[1] += b[4] * dt; b[2] += b[5] * dt; if (!pt.spot(b[0], b[1], b[2], o)) continue; float k = 1 - b[7] / b[6], z = b[8] * o[3]; l.depth = o[2]; l.ink((int) b[9], Math.min(1, k * 2)).seed(b[0] + b[2]); l.dab(o[0], o[1], (float) Math.atan2(-b[4], b[3]), Math.max(4 * s, z * 2.6f), Math.max(2.5f * s, z * .9f)); }
        if (w.L.wind) { float g = w.time * .22f % 1, k = g < .5f ? .25f : 1; int n = g < .5f ? 5 : 16; float dir = w.L.windX > 0 ? 1 : -1; for (int i = 0; i < n; i++) { float u = (time * (g < .5f ? .5f : 1.3f) + V.hash(i * 2.7)) % 1, yy = V.hash(i * 5.1 + (int) (time * 1.3f + V.hash(i * 2.7))), a = V.sin(Math.PI * u) * k * .7f; float x = pt.w * (dir > 0 ? u * 1.3f - .15f : 1.15f - u * 1.3f), y = pt.h * yy * .9f; int m = 0; for (int j = 0; j < 8; j++) { line[m * 2] = x - dir * j * 22 * s; line[m * 2 + 1] = y + 7 * s * V.sin(j * .8f + i); m++; } pt.over.ink(0xf8fbff, a).seed(i); pt.over.line(line, m, 3.5f * s, 1); } }
        if (w.L.dark) for (Level.Grip g : w.L.grips) if (g.kind == Level.RING || g.kind == Level.CHAIN || g.kind == Level.CLEAT || g.kind == Level.LAMP) glow(g.x, g.y, g.z, .5f, 0xffd060); 
        if (w.L.dark) for (World.Beast b : w.beasts) if (b.kind == Level.ANGLER) { float[] m = bones.get(b); if (m == null) continue; float[] e = new float[3]; Props.at(m, 3, 0, 2.2f, 1.55f, e); glow(e[0], e[1], e[2], .8f, 0xffe080); }
    }
    private void glow(float x, float y, float z, float r, int rgb) { if (!pt.spot(x, y, z, o)) return; float s = pt.h / 1000f, m = o[3] * r * (1 + .06f * V.sin(time * 5 + x)); int tick = (int) (time * 6); Lines l = pt.world; l.depth = o[2] + .001f; for (int i = 0; i < 3; i++) { l.ink(rgb, .22f + .1f * i).seed(tick + i + x); l.ring(o[0], o[1], m * (1.2f - i * .3f), m * (1.2f - i * .3f), i * 2 + tick, 1.1f, m * .30f, 2 * s); } }

    // ---- what the hook can take -------------------------------------------------------------------------------------------------------------
    /** The thing a touch at this place of the picture means; null if there is none near. */
    public Object pick(float px, float py, float reach) {
        Object best = null; float bd = 1e9f; for (Object t : w.targets()) { if (!w.free(t)) continue; float[] p = w.place(t); if (p == null || !pt.spot(p[0], p[1], p[2], o)) continue; float d = V.hyp(o[0] - px, o[1] - py), r = Math.max(reach, o[3] * size(t)); boolean can = w.canReach(t); if (d > r * (can ? 1 : .7f)) continue; d = d / r + (can ? 0 : 1.2f) + (t instanceof Great.Spot ? -.25f : 0) + (t == w.home ? .4f : 0); if (d < bd) { bd = d; best = t; } } return best;
    }
    private static float size(Object t) { return t instanceof Level.Solid ? 1.3f : t instanceof World.Beast ? 1.0f : t instanceof World.Thing ? .8f : t instanceof World.Folk ? 1 : .8f; }
    private void targets() {
        float s = pt.h / 1000f; int tick = (int) (time * (quiet ? 3 : 10)); if (w.busy() || w.held != null) return; for (Object t : w.targets()) {
            if (!w.free(t) || t == w.tied) continue; float[] p = w.place(t); if (p == null || !pt.spot(p[0], p[1], p[2], o)) continue; if (o[0] < 0 || o[1] < 0 || o[0] > pt.w || o[1] > pt.h) continue; boolean can = w.canReach(t); if (!can) continue; float r = V.clamp(o[3] * size(t) * .62f, 15 * s, 62 * s); Lines l = pt.over;
            if (t == w.home) { float[] h = {w.home.x, w.home.y, w.home.z}; l.ink(0xfff0c8, .95f).seed(5); if (pt.spot(h[0], Math.max(w.y + .8f, h[1] - 2.2f), h[2], q)) l.straight(o[0], o[1], q[0], q[1], 4 * s, 2 * s); }
            boolean hot = t instanceof Great.Spot; int rgb = hot ? ((Great.Spot) t).kind == Great.SOFT ? 0xff3b2e : 0xd7f23a : t == aim ? 0xd7f23a : 0xf3e9d2; l.ink(0x14101c, .55f).seed(tick + r); l.ring(o[0], o[1] + s, r, r, tick, 1.15f, 6.5f * s, 2 * s); l.ink(rgb, 1).seed(tick + r); l.ring(o[0], o[1], r, r, tick, t == aim || hot ? 2.1f : 1.15f, (t == aim || hot ? 4.6f : 3.2f) * s, 2 * s);
        }
    }
}
