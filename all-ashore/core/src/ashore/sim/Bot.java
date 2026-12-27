package ashore.sim;

import ashore.gfx.V;

/** A test player who follows the way noted in a stretch, with hands as late and as crooked as asked. The game also uses it to show the next step when somebody is stuck. */
public final class Bot {
    final World w; final float late, bend; /** Fights to free the great ones; otherwise tears them. */ public boolean frees = true; /** Does not look at the water or at creatures. */ public boolean lazy;
    public int at; private float wait, stepT, ringT; public float total; private double seed; private int tries;
    public Bot(World w, float late, float bendDegrees, double seed) { this.w = w; this.late = late; bend = bendDegrees * (float) Math.PI / 180; this.seed = seed; }

    /** Only says what it would do, for the hand that points: 0 wait, 1 touch a thing, 2 run to a place, 3 let go, 4 throw to a place. */ public boolean advise; public int tip; public Object tipAt; public float tipX, tipY, tipZ;
    // hands: every touch comes late
    private Object wantHook; private float hookIn; private boolean wantLift; private float liftIn; private float[] wantToss; private float tossIn;
    private void hook(Object o) { if (advise) { if (o != null && w.tied == null) { float[] p = w.place(o); float ahead = p[2] - w.z + 4.2f; if (Math.abs(p[0] - w.x) > .4f * ahead && w.state == World.GROUND) { tip = 2; tipX = p[0]; tipZ = w.z + (ahead < 2 ? -2 : 0); return; } tip = 1; tipAt = o; } return; } if (wantHook == null && wantToss == null && w.tied == null) { wantHook = o; hookIn = late; } }
    private void lift() { if (advise) { if (w.tied != null) tip = 3; return; } if (!wantLift && w.tied != null) { wantLift = true; liftIn = late * .35f; } }
    private void toss(float x, float y, float z) { if (advise) { if (w.held != null) { tip = 4; tipX = x; tipY = y; tipZ = z; } return; } if (wantToss == null && w.held != null) { wantToss = new float[]{x, y, z}; tossIn = late; } }
    private void run(float x, float z, float speed) { if (advise) { if (tip == 0 && V.hyp(x - w.x, z - w.z) > .5f) { tip = 2; tipX = x; tipZ = z; } return; } float dx = x - w.x, dz = z - w.z, d = V.hyp(dx, dz); if (d < .05f) { w.stick(0, 0); return; } float a = (float) Math.atan2(dx, dz) + bend * V.sin(w.time * 2.3 + seed) * Math.min(1, d); float k = Math.min(speed, Math.max(.25f, d * 1.2f)); w.stick(V.sin(a) * k, V.cos(a) * k); }
    private void rest() { if (!advise) w.stick(0, 0); }

    public Level.Step now() { return at < w.L.route.size() ? w.L.route.get(at) : null; }
    private void next() { at++; stepT = 0; tries = 0; ringT = 0; }
    private boolean dryFor(float s) { return lazy || w.L.first > 1e8f || w.tide == World.DRY && w.tideT + w.L.signs * .6f > s; }

    public void step() {
        total += World.DT; stepT += World.DT; tip = 0; tipAt = null;
        if (wantHook != null && (hookIn -= World.DT) <= 0) { if (w.canReach(wantHook)) w.hook(wantHook); wantHook = null; }
        if (wantToss != null && (tossIn -= World.DT) <= 0) { w.toss(wantToss[0], wantToss[1], wantToss[2], null); wantToss = null; }
        if (wantLift && (liftIn -= World.DT) <= 0) { wantLift = false; w.lift(); if (w.tied != null && w.state == World.ROPE) w.letGo(); }
        Level.Step s = now(); if (s == null) { rest(); return; } if (w.state == World.SWEPT || w.state == World.CLIMB || w.state == World.HAUL) return;
        // fell off, or was carried back: go on from the step that belongs to this place
        if (w.hurts + w.falls + w.washes != seen) { seen = w.hurts + w.falls + w.washes; if (s.kind != Level.FIGHT && s.kind != Level.CROSS) refind(); s = now(); }
        if (w.state == World.GROUND && w.L.great == 0 && w.L.refuge.isEmpty() && w.y < w.home.y - 2 && needsHigh(s)) { if (w.canReach(w.home)) { rest(); hook(w.home); refind(); } else run(w.home.x, w.home.z, 1); return; }
        if (s.kind != Level.FIGHT && w.state == World.GROUND && w.L.great == 0 && dodge()) return;
        switch (s.kind) {
            case Level.GO: { if (w.L.refuge.isEmpty() && s.y > w.y + 2 && w.state == World.GROUND && stepT > 2.5f && at > 1) { at -= 2; stepT = 0; break; } if (s.secs > 0 && stepT < s.secs) { rest(); break; } if (advise && stepT > 4 && shut()) break; run(s.x, s.z, 1); if (V.hyp(s.x - w.x, s.z - w.z) < (advise ? Math.max(s.r, 1.7f) : s.r) && w.state == World.GROUND) next(); else if (w.state == World.GROUND && s.z < w.z - 1.5f && w.L.refuge.isEmpty()) next(); break; }
            case Level.DRY: rest(); if (dryFor(s.secs) || w.y < 1) next(); break;
            case Level.HOOK: { Level.Grip g = (Level.Grip) s.o; if (g.kind == Level.CLEAT && w.y > g.y - .7f) { next(); break; } if (w.state != World.GROUND) break; if (w.canReach(g) && V.hyp(g.x - w.x, g.z - w.z) < 8) { rest(); hook(g); } else run(g.x, g.z, 1); break; }
            case Level.SWING: { Level.Grip g = (Level.Grip) s.o; if (w.tied == g && w.state == World.ROPE) { run(g.x, g.z + 12, 1); float up = w.vy, past = w.z - g.z; if (advise) { if (!w.wantsHold()) lift(); } else if (past > 1.5f && (up < 3.2f || past > 3) && w.vz > 1) { lift(); } gone = true; break; }
                if (gone && w.tied == null) { gone = false; if (w.z > g.z + .5f) { next(); break; } } if (w.z > g.z + 1.5f && w.state == World.GROUND) { next(); break; } if (w.state == World.GROUND && V.hyp(g.x - w.x, g.z - w.z) > 4.4f) { float ez = Math.min(g.z - 3, w.z + 3); Level.Solid u = w.under; if (u != null && w.z > u.z1 + u.dz - .8f) { rest(); if (w.canReach(g)) hook(g); } else run(u != null ? V.clamp(g.x, u.x0 + .6f, u.x1 - .6f) : g.x, ez, .8f); } else { run(g.x, g.z + 6, 1); if (w.canReach(g)) hook(g); } if (w.state == World.AIR && w.canReach(g) && w.z < g.z) hook(g); break; }
            case Level.TAKE: { World.Thing t = thing((Level.Put) s.o); if (t == null || w.held != null || t.gone) { next(); break; } if (w.canReach(t) && V.hyp(t.x - w.x, t.z - w.z) < 8 && w.state == World.GROUND) { rest(); hook(t); } else run(t.x, t.z, 1); break; }
            case Level.TOSS: { Level.Solid b = (Level.Solid) s.o; if (b.look == Level.BOARDS ? b.gone : b.on) { if (b.look == Level.BOARDS || stepT > .3f) next(); break; } if (w.held == null) { if (stepT < 1.6f) { rest(); break; } World.Thing t = near(); if (t != null) { if (w.canReach(t)) { rest(); hook(t); } else run(t.x, t.z, 1); } break; } stepT = Math.min(stepT, .5f); if (w.clear(w.x, w.y + 1.5f, w.z, s.x, s.y + .3f, s.z) || V.hyp(s.x - w.x, s.z - w.z) < 3) { rest(); toss(s.x, s.y, s.z); } else run(s.x, s.z - 3, 1); break; }
            case Level.CHAINS: { Level.Grip g = (Level.Grip) s.o; if (g.used) { next(); break; } if (w.state == World.PULL) { rest(); break; } if (w.canReach(g) && V.hyp(g.x - w.x, g.z - w.z) < 7) { rest(); hook(g); } else run(g.x, g.z, 1); break; }
            case Level.DRAG: { Level.Solid f = (Level.Solid) s.o; if (w.under == f && w.state == World.GROUND) { next(); break; } if (w.water < 2.9f || w.tide != World.IN || w.tideT < 3) { if (w.tied == f) lift(); if (w.state == World.GROUND) rest(); break; } float d = f.z0 + f.dz - s.z; if (d < 1.4f && Math.abs(f.cx() - w.x) < 1.2f) { if (w.tied != null) { lift(); break; } run(f.cx(), f.cz(), 1); if (w.under == f) next(); break; } if (w.tied == null && w.state == World.GROUND) { rest(); hook(f); } else rest(); if (w.tied == f && stepT > 60) lift(); break; }
            case Level.PARK: { Level.Solid f = (Level.Solid) s.o, p = (Level.Solid) s.to; if (p.on && w.tide == World.DRY) { if (w.tied != null) lift(); else next(); break; } if (w.tide == World.IN && w.water > 2.9f && w.tied == null && w.state == World.GROUND) { rest(); if (w.canReach(f)) hook(f); } else if (w.tied == null && w.state == World.GROUND && V.hyp(s.x - w.x, s.z - .6f - w.z) > .4f) run(s.x, s.z - .6f, .5f); else rest(); break; }
            case Level.COAX: { World.Beast b = w.beasts.get((Integer) s.o); if (V.hyp(b.x - w.x, b.z - w.z) < 2.3f) { if (w.tied != null) lift(); else next(); break; } rest(); if (w.tied == null && w.canReach(b)) hook(b); else if (w.tied == null) run(b.x, b.z, .8f); break; }
            case Level.WET: { Level.Solid p = (Level.Solid) s.o; float m = V.len(p.mx, p.my, p.mz), u = m == 0 ? 0 : V.len(p.dx, p.dy, p.dz) / m; if (s.secs == 0) { if (w.under == p) { next(); break; } if (u < .25f && (u < .04f || u < last)) run(p.cx(), p.cz(), 1); else rest(); last = u; } else { if (w.under == p) run(p.cx(), p.cz() + .3f, .6f); else if (w.state == World.GROUND) { next(); break; } if (u > .95f) next(); } break; }
            case Level.HOP: { World.Beast b = w.beasts.get((Integer) s.o); if (w.state == World.AIR && w.vy > 8 && V.hyp(b.x - w.x, b.z - w.z) < 2.2f) { next(); break; } if (s.r < 5 && w.state == World.GROUND && w.z > b.z + 1) { next(); break; } run(b.x, b.z, w.state == World.AIR ? Math.min(1, V.hyp(b.x - w.x, b.z - w.z) * .8f) : 1); break; }
            case Level.LURE: { World.Beast b = w.beasts.get((Integer) s.o); if (b.gone || w.z > s.z - .4f) { next(); break; } float per = b.p.period, u = (w.time + b.p.phase) % per; boolean in = w.z > b.z - 1.4f; if (in || lazy || u > 2.35f - late * .5f && u < per - .1f + .1f || w.z < b.z - 2.2f) run(s.x, s.z + .4f, 1); else rest(); break; }
            case Level.RIDE: { World.Beast b = w.beasts.get((Integer) s.o); if (w.z > s.z - .5f && w.state == World.GROUND && w.y > s.y - .5f) { next(); break; } if (w.tied == b) { rest(); if (b.kind == Level.GULL ? w.y > s.y + .4f && w.z > s.z - 6 : w.z > s.z + .5f) lift(); break; } if (w.state == World.AIR) { run(s.x, s.z + 3, 1); break; } rest(); if (w.canReach(b) && (b.kind == Level.GULL || b.z < w.z + 3 && b.z > w.z - 3.5f && w.tideT > 4.5f && w.water > 2.5f)) hook(b); break; }
            case Level.CROSS: cross(s); break;
            case Level.FIGHT: if (w.great.over || w.won) { next(); break; } fight(); break; default: next();
        }
    }
    /** Back to the plate, if the door it opens has shut again. */
    private boolean shut() { for (int i = at - 1; i >= 0 && i > at - 8; i--) { Level.Step q = w.L.route.get(i); if (q.kind == Level.TOSS && q.o instanceof Level.Solid && ((Level.Solid) q.o).look == Level.PLATE && !((Level.Solid) q.o).on) { at = i; stepT = 0; return true; } } return false; }
    private boolean gone; private int seen; private float last;
    private boolean needsHigh(Level.Step s) { return s.kind == Level.SWING || s.kind == Level.HOP || s.kind == Level.RIDE || s.kind == Level.DRAG || s.kind == Level.CHAINS || s.kind == Level.TAKE || s.kind == Level.TOSS || s.kind == Level.WET || s.kind == Level.LURE || s.kind == Level.PARK || s.kind == Level.COAX || s.kind == Level.GO && s.y > w.y + 2.3f; }
    /** The first step that still lies ahead of her. */
    private void refind() { float zz = Math.min(w.z, w.y < w.home.y - 2 ? w.home.z : w.z); int k = 0; for (int i = 0; i < w.L.route.size(); i++) { Level.Step s = w.L.route.get(i); float sz = s.z; if (s.o instanceof Integer) sz = w.beasts.get((Integer) s.o).hz; if (s.kind == Level.TAKE || s.kind == Level.TOSS || s.kind == Level.DRY || s.kind == Level.CHAINS) continue; if (sz < zz - .2f) k = i + 1; } while (k > 0 && k <= at && (w.L.route.get(k - 1).kind == Level.DRY || w.L.route.get(k - 1).kind == Level.TAKE || w.L.route.get(k - 1).kind == Level.CHAINS || w.L.route.get(k - 1).kind == Level.TOSS)) k--; at = Math.min(at, k); stepT = 0; gone = false; }
    private World.Thing thing(Level.Put p) { int i = w.L.things.indexOf(p); return i < 0 ? null : w.things.get(i); }
    private World.Thing near() { World.Thing b = null; float d = 1e9f; for (World.Thing t : w.things) if (!t.gone && !t.thrown && !t.coming && t.kind != Level.FIND && t.kind != Level.HEART && t.kind != Level.MAN) { float q = V.len(t.x - w.x, (t.y - w.y) * 3, t.z - w.z); if (q < d) { d = q; b = t; } } return b; }
    /** Crabs in the way are hooked and thrown at the next one. */
    private boolean dodge() { if (lazy || w.held != null && now().kind != Level.GO) return false; for (World.Beast b : w.beasts) if (!b.gone && (b.kind == Level.CRAB || b.kind == Level.POT) && V.len(b.x - w.x, (b.y - w.y) * 3, b.z - w.z) < (advise ? 8 : 6) && w.water < 1 && (!advise || b.z > w.z - .3f && Math.abs(b.x - w.x) < .4f * (b.z - w.z + 4.2f))) { if (w.held != null) { if (stepT > .2f) toss(b.x, b.y + .3f, b.z); } else if (w.canReach(b)) hook(b); return false; } return false; }

    private void cross(Level.Step s) {
        int k = (int) s.secs; boolean moving = false, left = false; for (World.Folk f : w.folk) { if (f.lost) continue; if (f.moving) moving = true; if (f.at < k) left = true; } if (!left) { next(); return; }
        if (w.tide == World.SIGNS || w.tide == World.IN || w.y > 2 && !moving) { if (!advise || V.hyp(s.x - w.x, s.z - w.z) > 1.8f) run(s.x, s.z, 1); } else if (moving && !lazy) { for (World.Beast b : w.beasts) if (!b.gone && b.kind == Level.CRAB && V.hyp(b.x - w.x, b.z - w.z) < 10 && w.canReach(b)) { hook(b); break; } run(s.x, s.z, .8f); } if (w.held != null) toss(w.held.x + 5, 0, w.held.z - 6);
        ringT += World.DT; Level.Grip g = (Level.Grip) s.o; if (ringT > (moving ? advise ? 1e9f : 4 : .8f) && w.canReach(g) && (lazy || dryFor(11))) { rest(); hook(g); if (!advise) ringT = 0; }
    }

    private float beside; private void fight() {
        Great g = w.great; float dx = w.x - g.x, dz = w.z - g.z, d = Math.max(.1f, V.hyp(dx, dz)); if (g.kind == Great.SEA) { if (g.turn < 5) { boolean wide = g.wide(); if (g.mode == Great.TELL && g.t > .9f || g.mode == Great.STRIKE && g.t < 1) { if (wide) { if (w.state == World.GROUND) { Level.Grip r = null; float bd = 99; for (Level.Grip q : w.L.grips) { float e = Math.abs(q.x - w.x); if (e < bd) { bd = e; r = q; } } hook(r); rest(); } else rest(); } else run(w.x + (w.x > g.tx ? 3 : -3) * (Math.abs(w.x) > 8 ? -1 : 1), 0, 1); } else { if (w.tied != null) lift(); run(0, -1, .6f); } } else { if (w.tied == null) { for (Great.Spot p : g.spots) if (p.open && (p.kind == Great.IRON) == frees && w.canReach(p)) hook(p); run(0, 1, .7f); } else rest(); } return; }
        if (w.tide == World.SIGNS && w.tideT < 5 || w.tide == World.IN) { if (w.tied != null) lift(); if (w.y < 3) run(0, w.z > 9 ? 9 : 0, 1); else run(0, 0, 1); if (w.z > 8.5f && w.y < 1 && Math.abs(w.x) > 1 && w.z < 10) run(0, 9, 1); return; }
        boolean danger = (g.mode == Great.TELL && g.t > .45f || g.mode == Great.STRIKE || g.mode == Great.RUSH) && !lazy;
        for (World.Thing t : w.things) if (t.flying && t.extra == 7 && !t.gone && V.hyp(t.x - w.x, t.z - w.z) < 5) danger = !lazy;
        if (danger) { if (w.tied != null && (!frees || g.attack != Great.SPIT)) lift(); float bx = g.attack == Great.STRIKE ? w.x - g.tx : -dz / d, bz = g.attack == Great.STRIKE ? w.z - g.tz : dx / d; float q = V.hyp(bx, bz); if (q < .4f || g.mode == Great.TELL) { bx = -dz / d; bz = dx / d; q = 1; if ((w.x + bx * 3 - g.cx) * (w.x + bx * 3 - g.cx) + (w.z + bz * 3 - g.cz) * (w.z + bz * 3 - g.cz) > 130) { bx = -bx; bz = -bz; } } run(w.x + bx / q * 4, w.z + bz / q * 4, 1); beside = 0; return; }
        if (frees) { float[] best = null; float bd = 1e9f; for (float[] p : w.L.posts) { float e = V.hyp(p[0] - w.x, p[2] - w.z) + (V.hyp(p[0] - g.x, p[2] - g.z) > w.kit.reach - 1 ? 20 : 0); if (e < bd) { bd = e; best = p; } } if (w.tied != null) { rest(); return; } if (V.hyp(best[0] - w.x, best[2] - w.z) > (advise ? 1.4f : .9f)) { run(best[0], best[2], 1); return; } rest(); for (Great.Spot p : g.spots) if (p.open && p.kind == Great.IRON && w.canReach(p)) { hook(p); break; } }
        else { if (w.tied != null) { rest(); return; } Great.Spot soft = null; for (Great.Spot p : g.spots) if (p.kind == Great.SOFT && p.open) soft = p; if (soft != null) { if (w.canReach(soft)) { rest(); hook(soft); } else run(soft.x, soft.z, 1); } else { float a = (float) Math.atan2(w.x - g.x, w.z - g.z) + .25f; run(g.x + V.sin(a) * 7.5f, g.z + V.cos(a) * 7.5f, .8f); } }
    }
}
