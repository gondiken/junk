package shine.sim;

import shine.gfx.Rig;

/** The five great hollow ones. Light only slows them; each has its own way to be reached. */
final class Great {
    static final int NET = 1, RUN = 2, EYE = 3, BELL = 4, GUARD = 5;
    static void set(World w) {
        Body b = w.great; int k = (int) w.r.opt("great"); b.piece = k; b.size = 1.7f; b.need = new int[]{0, 24, 24, 26, 18, 27}[k]; b.fill[k] = 0; b.hold = k == GUARD || k == EYE; b.seen = true; b.cool = 2.5f; b.state = 0; b.t = 0;
        // the store of figures holds the great ones as people 1 to 5
        b.look = k; for (Body o : w.all) if (o.foe() && o != b) o.under = true;
    }
    private static int calls(World w, int from, int n) { int c = 0; for (Body b : w.all) if (b.under && b.kind != Body.GREAT && c < n) { w.rise(b); c++; } return c; }

    /** True when the flame turns round here. */
    static boolean hit(World w, Body b) {
        
        if (b.piece == RUN && w.bounces == 0 && b.state != 3 && b.stun <= 0) { // too quick for a straight throw
            float sx = -w.fdy, sy = w.fdx; if ((w.hero.x - b.x) * sx + (w.hero.y - b.y) * sy > 0 != (b.t * 10 % 2 > 1)) { sx = -sx; sy = -sy; } if (!w.stands(b.x + sx * 1.3f, b.y + sy * 1.3f, false)) { sx = -sx; sy = -sy; } b.vx = sx; b.vy = sy; b.state = 4; b.t = 0; w.ear.on(World.HOP, b.x, b.y, 2); return false; }
        if (b.piece == NET && w.bounces == 0 && b.state != 2 && b.stun <= 0) { w.ear.on(World.GUARD, b.x, b.mid() + .6f, 1); return true; } // her net is spread before her
        if (b.piece == GUARD && b.stun <= 0 && b.state != 3) { float fr = -(w.fdx * b.faceX + w.fdy * b.faceY); if (fr > -.35f) { w.ear.on(World.CLANG, w.fx, w.fy, 1); return true; } }
        if (b.piece == BELL && b.state != 3) { w.ear.on(World.CLANG, w.fx, w.fy, 1); w.ear.on(World.RING, w.fx, w.fy, 1); return true; }
        if (b.t0 > w.time - .22f) return !w.kit.pierce(); b.t0 = w.time; int was = b.got; b.got = Math.min(b.need, b.got + Math.min(w.bounces > 0 ? 3 : 2, w.power) + (b.piece == RUN && b.state == 3 ? 1 : 0)); b.play(Rig.HURT, .35f); w.ear.on(World.HIT, b.x, b.mid(), w.power);
        if (b.got >= b.need) { b.free = true; b.state = 9; b.t = 0; b.play(Rig.KNEEL, 0); w.ear.on(World.KNEEL, b.x, b.mid(), 1); for (Body o : w.all) if (o != b && o.foe()) { o.under = false; w.setFree(o); } w.shards.clear(); return true; }
        b.taken += b.got - was; if (b.taken * 10 >= b.need * (b.piece == BELL ? 5 : 3) && b.state >= 2) { b.taken = 0; b.state = 0; b.t = 0; b.cool = .6f; b.act = 0; push(w, b); } // enough for one rest: on his feet again
        if (was * 5 / b.need != b.got * 5 / b.need) { calls(w, 0, 2); b.stun = .5f; } return !w.kit.pierce();
    }

    /** Shakes the child off, with room to breathe for both. */
    private static void push(World w, Body b) { float dx = w.hero.x - b.x, dy = w.hero.y - b.y, n = Math.max(.1f, (float) Math.hypot(dx, dy)); if (n < 3) for (int i = 0; i < 10; i++) w.go(w.hero, dx / n * .16f, dy / n * .16f); w.ear.on(World.SLAM, b.x, b.y, .4f); }

    static void tick(World w, Body b, float dt) {
        if (b.state == 9 || b.stun > 0) return; Body h = w.hero; float dx = h.x - b.x, dy = h.y - b.y, d = (float) Math.hypot(dx, dy), slow = b.lit ? .5f : 1; float[] dir = w.dir; boolean angry = b.got * 2 > b.need;
        switch (b.piece) {
            case NET:
                if (b.state == 0) { b.act = Rig.SHIELD; b.actLen = 0; w.toward(b, dir); w.walk(b, dir[0], dir[1], w.slow > 0 ? 6.5f : 3.4f * slow, dt); b.cool -= dt * .3f; if (b.cool <= 0 && d < 8) { b.state = 1; b.t = 0; b.play(Rig.CHEER, 0); } }
                else if (b.state == 1) { if (b.t > .65f) { w.castNet(h.x + h.faceX * .5f * (w.steerX != 0 || w.steerY != 0 ? 1 : 0), h.y + .2f); b.play(Rig.THROW, .4f); b.state = 2; b.t = 0; } }
                else if (w.netT > .55f && w.slow > 0 && b.taken == 0) { b.act = Rig.REACH; b.actLen = 0; w.toward(b, dir); w.walk(b, dir[0], dir[1], 6.5f, dt); if (b.t > 3) { b.state = 0; b.cool = .6f; } } // caught: she comes for her piece
                else { if (b.act == 0 || b.act == Rig.REACH) b.play(Rig.SAD, 0); if (b.t > (angry ? 1.5f : 1.9f)) { b.state = 0; b.cool = angry ? .5f : .9f; } }
                break;
            case RUN:
                if (b.state == 0) { if (b.lit && b.t < 2.2f) return; if (b.t > (angry ? .35f : .7f)) { b.state = 1; b.t = 0; b.play(Rig.KNEEL, .5f); w.toward(b, dir); b.vx = dir[0]; b.vy = dir[1]; w.ear.on(World.DASH, b.x, b.y, 0); } }
                else if (b.state == 1) { w.toward(b, dir); b.vx += (dir[0] - b.vx) * dt * 5; b.vy += (dir[1] - b.vy) * dt * 5; if (Math.abs(b.vx) > .1f) b.flip = b.vx < 0; if (b.t > .42f) { b.state = 2; b.t = 0; w.ear.on(World.DASH, b.x, b.y, 1); } }
                else if (b.state == 2) { float ox = b.x, oy = b.y; w.walk(b, b.vx, b.vy, 11.5f, dt); if (b.t > .62f || Math.hypot(b.x - ox, b.y - oy) < dt * 2) { b.rest = (b.rest <= 0 ? 0 : b.rest); b.state = ++b.look2 % (angry ? 3 : 2) == 0 ? 3 : 0; b.t = 0; b.walk = 0; if (b.state == 3) b.play(Rig.SAD, 0); } }
                else if (b.state == 3) { if (b.t > 1.25f) { b.state = 0; b.t = 0; b.act = 0; } } // out of breath
                else if (b.state == 4) { w.go(b, b.vx * 9 * dt, b.vy * 9 * dt); if (b.t > .16f) { b.state = 0; b.t = .3f; b.play(Rig.WAVE, .6f); } }
                break;
            case EYE: { // follows the light, wherever it is
                float tx = w.fx, ty = w.fy; if (w.held()) { tx = h.x; ty = h.mid(); } b.flip = tx < b.x; if (b.state == 0) { if (b.t > (angry ? 1.0f : 1.5f)) { b.state = 1; b.t = 0; b.play(Rig.STRIKE, .7f); } }
                else if (b.t > .6f) { float n = Math.max(.1f, (float) Math.hypot(tx - b.x, ty - b.mid())), a = (float) Math.atan2(ty - b.mid(), tx - b.x); int c = angry ? 5 : 3; for (int i = 0; i < c; i++) { World.Shard s = new World.Shard(); float q = a + (i - (c - 1) / 2f) * .2f; s.x = b.x + (float) Math.cos(q) * .8f; s.y = b.mid() + (float) Math.sin(q) * .8f; s.vx = (float) Math.cos(q) * 6.4f; s.vy = (float) Math.sin(q) * 6.4f; w.shards.add(s); } w.ear.on(World.SHARD, b.x, b.y, 2); b.state = 0; b.t = 0; b.act = 0; }
                break; }
            case BELL: // three strokes to hide from, then she has to breathe
                if (b.state == 0) { if (b.act != Rig.SING) b.play(Rig.SING, 0); if (b.t > (angry ? 1.25f : 1.5f)) { b.t = 0; if (b.look2 >= 3) { b.look2 = 0; b.state = 3; b.play(Rig.SAD, 0); } else { b.look2++; w.ringOut(b.x, b.mid()); } } }
                else if (b.t > (angry ? 3.0f : 3.4f)) { b.state = 0; b.t = 0; b.act = 0; }
                break;
            default: { // a wall of a man: turns slowly, runs straight
                float n = Math.max(.1f, d), tx = dx / n, ty = dy / n; b.act = b.state == 3 ? Rig.SAD : Rig.SHIELD; b.actLen = 0;
                if (b.state == 0) { float a = (float) Math.atan2(b.faceY, b.faceX), g = (float) Math.atan2(ty, tx), e = g - a; while (e > Math.PI) e -= 2 * Math.PI; while (e < -Math.PI) e += 2 * Math.PI; float s = Math.max(-1, Math.min(1, e * 6)) * (angry ? 2.1f : 1.6f) * slow * dt; a += s; b.faceX = (float) Math.cos(a); b.faceY = (float) Math.sin(a); w.go(b, b.faceX * 1.3f * slow * dt, b.faceY * 1.3f * slow * dt); b.phase += dt * 3; b.walk = .5f; if (Math.abs(b.faceX) > .2f) b.flip = b.faceX < 0; if (b.t > 1.6f && Math.abs(e) < .25f && d < 8) { b.state = 1; b.t = 0; w.ear.on(World.DASH, b.x, b.y, 0); } }
                else if (b.state == 1) { if (b.t > .6f) { b.state = 2; b.t = 0; w.ear.on(World.DASH, b.x, b.y, 1); } }
                else if (b.state == 2) { float ox = b.x, oy = b.y; w.go(b, b.faceX * 9.5f * dt, b.faceY * 9.5f * dt); b.phase += dt * 24; b.walk = 1; if (Math.hypot(b.x - ox, b.y - oy) < dt * 4 || b.t > 1.3f) { b.state = 3; b.t = 0; b.walk = 0; w.ear.on(World.SLAM, b.x, b.y, .7f); } }
                else if (b.t > (angry ? 1.6f : 2.1f)) { b.state = 0; b.t = 0; }
            }
        }
        if (d < .55f + .3f * b.size && b.state != 3 && b.piece != BELL && b.piece != EYE) w.grab(b, 0);
    }
}
