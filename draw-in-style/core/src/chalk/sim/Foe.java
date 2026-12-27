package chalk.sim;

/** A creature drawn for some lesson. Every part of it can be rubbed out, and each part it loses changes what it can do. */
public abstract class Foe {
    public final World w; public final String kind; public Rig rig; public float x, y, vx, vy, t, bob; public int dir = 1, mode; public boolean gone; public final float[] rubbed; public final float[] worth; /** Chalk it has swallowed. */ public final float[] held = new float[4]; public int first = -1, tone; public float hurt, blink, tilt, wobble; public int chalkCol; public Path path; public float s; public float ax, bx; public boolean asleep; public float hard = 1;
    Foe(World w, String kind, float x, float y) { this.w = w; this.kind = kind; rig = new Rig(w.bones, kind); this.x = x; this.y = y; rubbed = new float[rig.p.length]; worth = new float[rig.p.length]; }
    static Foe make(World w, String k, float[] f, String[] a) {
        if (k.equals("hound")) return new Hound(w, f[1], f[2], f[3], f[4], f.length > 5 ? (int) f[5] : 0); if (k.equals("ptero")) return new Ptero(w, f[1], f[2]); if (k.equals("sponge")) return new Sponge(w, f[1], f[2], f[3], f[4]); if (k.equals("metro")) return new Metro(w, f[1], f[2], f.length > 3 ? f[3] : 2.4f, f.length > 4 ? f[4] : 0); if (k.equals("cloud")) return new Cloud(w, f[1], f[2], f[3], f[4]); if (k.equals("divider")) return new Divider(w, f[1], f[2], f[3], f[4]); if (k.equals("boss")) return Great.make(w, a[1], f[2], f[3], f[4], f[5]);
        throw new IllegalArgumentException("What is " + k + "?"); }
    public abstract void step(); public abstract void pose(); /** This part has just been rubbed out. */ protected abstract void lost(int q); public void calm() { }
    public float chalk() { float a = held[0] + held[1] + held[2] + held[3]; for (int i = 0; i < worth.length; i++) if (rig.left[i] > 0) a += worth[i]; return a; }
    protected int q(String n) { return rig.i(n); } protected boolean has(String n) { return rig.left[rig.i(n)] > 0; }
    protected void worth(String n, float v) { worth[q(n)] = v; }
    public int touch(float a, float b, float r) { if (gone) return -1; for (int i = rig.p.length - 1; i >= 0; i--) if (rig.left[i] > 0 && rubbable(i) && rig.on(i, a, b, r)) return i; return -1; }
    protected boolean rubbable(int q) { return true; } protected float size(int q) { return 1; }
    public int ghostAt(float a, float b) { return -1; } public void trace(float a, float b, float d) { }
    /** The finger rubs here; d is how far it has moved. */
    public boolean rub(float a, float b, float d) {
        int i = touch(a, b, .28f); if (i < 0) return false; float m = d / (2.6f * size(i)) / hard; rubbed[i] += m; w.scrubs.add(new Object[]{this, i, rig.lx(i, a, b), rig.ly(i, a, b), Math.min(1, m * 4)}); if (((int) (rubbed[i] * 8)) != (int) ((rubbed[i] - m) * 8)) wobble = .2f;
        if (rubbed[i] >= .9f) wipe(i, a, b); return true; }
    /** Takes a part and everything that hangs on it. */
    protected void wipe(int i, float a, float b) { float n = 0; for (int k = 0; k < rig.p.length; k++) if (rig.left[k] > 0 && under(k, i)) { rig.left[k] = 0; n += worth[k]; rubbed[k] = 1; } paid(a, b, n); w.say(World.PART, a, b, n); hurt = .5f; lost(i); }
    protected void paid(float a, float b, float n) { w.fly(a, b, n, chalkCol); w.settle(a, b); }
    protected boolean under(int k, int i) { while (k >= 0) { if (k == i) return true; k = rig.p[k].parent; } return false; }
    protected void away() { gone = true; float n = 0; for (int k = 0; k < rig.p.length; k++) if (rig.left[k] > 0) { n += worth[k]; rig.left[k] = 0; } if (n > 0) w.fly(x, y + 1, n, chalkCol); w.settle(x, y + 1); w.say(World.GONE, x, y + 1, 1); }
    protected float to() { return w.girl.x - x; } protected boolean sees(float far, float high) { Girl g = w.girl; if (g.dead > 0 || w.done || Math.abs(g.x - x) > far || Math.abs(g.y - y) > high) return false; if (!w.clear(x, y + 1.2f, g.x, g.y + 1.2f)) return false; for (Path p : w.paths) if (p.kind == Path.LINE && !p.dead) { float at = p.cross(x, y + 1.1f, g.x, g.y + 1.1f, false); if (at >= 0 && Math.abs(p.sy(at, .4f)) > .75f) return false; } return true; }
    protected boolean bites(int q, float lx, float ly, float r) { return rig.left[q] > 0 && Math.hypot(rig.wx(q, lx, ly) - w.girl.x, rig.wy(q, lx, ly) - w.girl.y - 1) < r; }
    /** The nearest yellow line, which no creature can resist. */
    protected float bait(float far) { float best = far, at = Float.NaN; for (Path p : w.paths) if (p.kind == Path.LINE && p.col == Path.YELLOW && !p.dead && p.len() > .6f) { float t = p.nearest(x, y + .6f); if (p.near < best) { best = p.near; at = p.px(t); } } return at; }
    // ---- walking on whatever is there
    protected boolean bonked, flung; protected float fall;
    protected void stand() { path = null; float best = 2.5f; for (Path p : w.paths) if (p.walk() && p.kind != Path.LINE) { float k = p.nearest(x, y); if (p.near < best) { best = p.near; path = p; s = k; } } if (path != null) { x = path.px(s); y = path.py(s); } }
    /** Moves by v along the ground. careful: turns round at an edge instead of running off it. Returns false if it could not go on. */
    protected boolean walk(float v, boolean careful) {
        bonked = false; if (path != null && path.dead) { Path o = path; path = null; for (Path p : w.paths) if (p.walk()) { float k = p.nearest(x, y); if (p.near < .15f) { path = p; s = k; } } if (path == null) { vx = v; vy = 0; } }
        if (path == null) { air(); return true; } if (v == 0) { x = path.px(s); y = path.py(s); return true; }
        if (path.kind == Path.LINE && path.col == Path.PINK) { fling(-path.sy(s, path.even()), path.sx(s, path.even()), World.SPRING); return true; } if (path.kind == Path.LINE && path.col == Path.BLUE) { float e = path.len(); s += World.RUSH * World.DT; if (s >= e) { float a = path.sx(e, .5f), b = path.sy(e, .5f); x = path.px(e); y = path.py(e); vx = a * World.RUSH; vy = b * World.RUSH; path = null; flung = true; fall = 0; } else { x = path.px(s); y = path.py(s); } return true; }
        float d = Math.signum(v), m = v * World.DT, tx = path.tx(Math.max(0, Math.min(path.len(), s))), nx = x + m, ny = y;
        for (Path p : w.paths) if (p != path && p.kind == Path.LINE && !p.dead && p.n > 2) { float at = p.cross(x - d * .02f, y + .3f, nx + d * .25f, y + .3f, false); if (at < 0) { at = p.cross(x - d * .02f, y + .12f, nx + d * .05f, y + .12f, false); } if (at < 0) continue; float up = p.sy(at, .5f) * Math.signum(p.sx(at, .5f) == 0 ? 1 : p.sx(at, .5f)) * d; if (p.col == Path.PINK) { bonked = false; float a = -p.sy(at, .3f), b = p.sx(at, .3f); if (b < 0) { a = -a; b = -b; } if (Math.abs(a) > .75f) a = -d * Math.abs(a); p.ring = .5f; fling(a, Math.max(.35f, b), World.SPRING); w.say(World.SPR, x, y, .7f); return false; } if (Math.abs(up) > .76f) { bonked = true; return false; } if (up > -.1f) { path = p; s = at; x = p.px(s); y = p.py(s); return true; } }
        if (w.solid(nx + d * .35f, y + .75f)) { bonked = true; return false; }
        float q = tx >= 0 ? 1 : -1; float ns = s + m * q; if (ns < 0 || ns > path.len()) { for (Path p : w.paths) if (p != path && p.walk()) { float k = p.nearest(nx, y); if (p.near < .5f && (p.kind == Path.LINE ? Math.abs(p.sy(k, .5f)) < .7f && (p.sx(k, .5f) * d > 0 ? p.len() - k : k) > .8f : k < .3f || k > p.len() - .3f)) { path = p; s = k; x = p.px(s); y = p.py(s); return true; } } if (careful) return false; vx = v; vy = 0; path = null; fall = 0; return true; } s = ns; x = path.px(s); y = path.py(s); return true; }
    protected void fling(float a, float b, float v) { vx = a * v; vy = b * v; path = null; flung = true; fall = 0; y += .05f; }
    protected void air() { float ox = x, oy = y; fall += World.DT; vy -= World.G * World.DT; vx += w.wind(x, y + 1, false) * World.DT * .6f; vy += w.wind(x, y + 1, true) * World.DT * .6f; x += vx * World.DT; y += vy * World.DT; if (w.solid(x + Math.signum(vx) * .5f, y + .8f)) { x = ox; vx *= -.3f; } if (vy <= 0) for (Path p : w.paths) if (p.walk() && fall > .06f) { float at = p.cross(ox, oy + .02f, x, y, true); if (at >= 0) { path = p; s = at; x = p.px(at); y = p.py(at); float hit = -vy; vx = vy = 0; landed(hit); flung = false; return; } } if (y < -7) { away(); w.say(World.SPLASH, x, -3, 1); } }
    protected void landed(float v) { if (v > 6) w.say(World.LAND, x, y, Math.min(1, v / 16)); }
    protected void tick() { t += World.DT; if (hurt > 0) hurt -= World.DT; if (wobble > 0) wobble -= World.DT; bob += World.DT; }

    // ---------------------------------------------------------------- the hound
    static final class Hound extends Foe {
        static final int STROLL = 0, GROWL = 1, CHARGE = 2, SKID = 3, DIZZY = 4, LIE = 5, SNIFF = 6; private float gait, speed; private int legs = 4;
        Hound(World w, float x, float y, float a, float b, int tone) { super(w, "hound", x, y); ax = a; bx = b; this.tone = tone; dir = -1; stand(); for (String n : new String[]{"hfu", "ffu", "hnu", "fnu"}) worth(n, .5f); worth("head", 1); worth("body", 2.5f); worth("jaw", .5f); }
        @Override protected float size(int q) { String n = rig.p[q].name; return n.equals("body") ? 3.6f : n.equals("head") ? 1.2f : n.equals("jaw") || n.equals("tail") ? .5f : .55f; }
        @Override protected void lost(int q) { String n = rig.p[q].name; if (n.equals("body")) { away(); return; } legs = 0; for (String k : new String[]{"hfu", "ffu", "hnu", "fnu"}) if (has(k)) legs++; if (legs <= 2 && mode != LIE) { mode = LIE; t = 0; } else if (mode != LIE && mode != CHARGE) { mode = SKID; t = 0; } w.say(World.CRY, x, y + 1, 0); }
        @Override public void calm() { if (mode != LIE) { mode = STROLL; t = 0; } }
        @Override public void step() {
            tick(); if (gone) return; boolean blind = !has("head"); float g = to(); if (path == null) { air(); pose(); return; }
            float bait = blind ? Float.NaN : bait(13); if (!Float.isNaN(bait) && mode != LIE && mode != DIZZY && mode != CHARGE) mode = SNIFF;
            switch (mode) {
                case STROLL: speed += ((blind ? 4.5f : 2.1f) - speed) * .05f; if (!walk(dir * speed, !blind)) { if (blind && bonked) { bonk(); break; } dir = -dir; } if (!blind && bx > ax) { if (x < ax) dir = 1; if (x > bx) dir = -1; } if (!blind && has("jaw") && sees(9.5f, 2.6f)) { dir = g > 0 ? 1 : -1; mode = GROWL; t = 0; w.say(World.GROWL, x, y + 1.5f, 1); } break;
                case GROWL: speed = 0; walk(0, true); if (Math.abs(g) > .3f) dir = g > 0 ? 1 : -1; if (t > .55f) { mode = CHARGE; t = 0; } break;
                case CHARGE: speed += (9.4f * (legs == 3 ? .7f : 1) - speed) * .06f; if (!walk(dir * speed, false) && bonked) { bonk(); break; } if (t > 1.9f || g * dir < -2.6f) { mode = SKID; t = 0; } break;
                case SKID: speed *= .965f; if (!walk(dir * speed, true)) speed = 0; if (t > .7f) { mode = STROLL; dir = g > 0 ? 1 : -1; t = 0; } break;
                case DIZZY: walk(0, true); if (t > 2.6f) { mode = STROLL; t = 0; speed = 0; } break;
                case SNIFF: if (Float.isNaN(bait)) { mode = STROLL; t = 0; break; } float d = bait - x; if (Math.abs(d) > 1.6f) { dir = d > 0 ? 1 : -1; speed += (5.5f - speed) * .05f; if (!walk(dir * speed, true)) speed = 0; } else { speed = 0; walk(0, true); } break;
                default: walk(0, true); }
            if (mode != LIE && mode != DIZZY && mode != SNIFF && has("jaw") && bites(q("jaw"), .6f, 0, mode == CHARGE ? 1.0f : .8f)) { if (w.girl.hit(x, y, 1.1f)) { mode = SKID; t = 0; } }
            pose(); }
        private void bonk() { mode = DIZZY; t = 0; speed = 0; w.say(World.BONK, x + dir * 1.8f, y + 1.4f, 1); w.shake = Math.max(w.shake, .25f); }
        @Override protected void landed(float v) { super.landed(v); if (v > 13 || flung) { mode = DIZZY; t = 0; speed = 0; } }
        @Override public void pose() {
            rig.flip = dir < 0; gait += speed * World.DT * (mode == CHARGE ? 1.9f : 3.1f); float run = Math.min(1, speed / 6), a = gait, up = 0, lean = 0; boolean lie = mode == LIE;
            String[] L = {"hf", "ff", "hn", "fn"}; float[] ph = {0, 2.6f, .8f, 3.4f}; for (int i = 0; i < 4; i++) { float c = (float) Math.sin(a + ph[i]), k = (float) Math.cos(a + ph[i]); float amp = Math.min(1, speed / 2) * (.42f + .45f * run); float u = c * amp, l = (i % 2 == 0 ? -1 : 1) * Math.max(0, k) * amp * 1.3f; if (path == null) { u = i % 2 == 0 ? -.6f : .7f; l = .3f; } if (lie) { u = i % 2 == 0 ? .9f : 1.2f; l = i % 2 == 0 ? -.6f : -1.1f; } if (mode == GROWL) { u = i % 2 == 0 ? .18f : .32f; l = i % 2 == 0 ? -.35f : -.12f; } rig.set(L[i] + "u", u); rig.set(L[i] + "l", l); }
            up = Math.abs((float) Math.sin(a)) * .14f * run; if (lie) up = -1.02f; if (mode == GROWL) { up = -.10f; lean = -.10f; } float br = (float) Math.sin(bob * 2.4f) * .03f; float slope = path == null ? Math.max(-.5f, Math.min(.5f, vy * .04f)) * 1 : (float) Math.atan2(path.sy(s, .8f), Math.abs(path.sx(s, .8f))) * (path.sx(s, .8f) * dir >= 0 ? 1 : -1); tilt += (slope - tilt) * .08f;
            float head = br * 2 + (mode == GROWL ? -.32f + .05f * (float) Math.sin(t * 40) : mode == CHARGE ? -.12f + .1f * (float) Math.sin(a) : mode == DIZZY ? .25f * (float) Math.sin(t * 9) - .3f : mode == SNIFF ? -.55f + .12f * (float) Math.sin(t * 11) : lie ? -.15f + .1f * (float) Math.sin(t * 2) : .05f * (float) Math.sin(a * .5f));
            rig.set("head", head); rig.set("jaw", mode == CHARGE ? -.35f - .2f * (float) Math.sin(a * 2) : mode == GROWL ? -.2f - .06f * (float) Math.sin(t * 50) : mode == DIZZY ? -.4f : -.04f); rig.set("tail", mode == GROWL ? .3f : lie ? .7f + .3f * (float) Math.sin(t * 5) : .2f * (float) Math.sin(bob * (mode == SNIFF ? 14 : 5))); int b = q("body"); rig.sy[b] = 1 + br; rig.solve(x, y + 1.5f + up + (wobble > 0 ? .03f * (float) Math.sin(wobble * 90) : 0), tilt + lean); }
    }
    // ---------------------------------------------------------------- the winged one
    static final class Ptero extends Foe {
        static final int GLIDE = 0, AIM = 1, DIVE = 2, RISE = 3, STUN = 4, WALK = 5; private final float hx, hy; private float tx, ty, flap;
        Ptero(World w, float x, float y) { super(w, "ptero", x, y); hx = x; hy = y; dir = -1; worth("wni", 1); worth("wfi", 1); worth("head", 1); worth("body", 1.5f); }
        @Override protected float size(int q) { String n = rig.p[q].name; return n.equals("body") ? 2.4f : n.startsWith("w") ? .9f : .8f; }
        @Override protected void lost(int q) { String n = rig.p[q].name; if (n.equals("body")) { away(); return; } w.say(World.CRY, x, y, 1); if (n.startsWith("w")) { mode = STUN; t = 0; vx = 0; vy = 0; } else { mode = RISE; t = 0; } }
        @Override public void calm() { if (mode != WALK && has("wni") && has("wfi")) { mode = RISE; t = 0; path = null; } }
        @Override public void step() {
            tick(); if (gone) return; Girl g = w.girl; float dx = g.x - x, dy = g.y + 1.1f - y; flap += World.DT * (mode == DIVE ? 0 : mode == RISE ? 11 : mode == AIM ? 13 : 5);
            switch (mode) {
                case GLIDE: x += (hx + 2.6f * (float) Math.sin(bob * .8f) - x) * .02f; y += (hy + .4f * (float) Math.sin(bob * 1.7f) - y) * .02f; dir = Math.cos(bob * .8f) > 0 ? 1 : -1; if (has("head") && t > .8f && g.dead <= 0 && !w.done && Math.abs(dx) < 9 && dy < -.5f && Math.abs(dy) < 9) { mode = AIM; t = 0; w.say(World.GROWL, x, y, 2); } break;
                case AIM: dir = dx > 0 ? 1 : -1; x -= dir * .35f * World.DT; y += .5f * World.DT; if (t > .75f) { mode = DIVE; t = 0; dx += (g.path == null ? g.vx : g.run * g.face) * .8f * (float) Math.hypot(dx, dy) / 11.5f; float d = (float) Math.hypot(dx, dy); vx = dx / d * 11.5f; vy = dy / d * 11.5f; } break;
                case DIVE: { float ox = x, oy = y; x += vx * World.DT; y += vy * World.DT; for (Path p : w.paths) if (p.kind == Path.LINE && !p.dead) { float at = p.cross(ox, oy, x + vx * .05f, y + vy * .05f, false); if (at >= 0) { w.say(World.BONK, x, y, 1); w.shake = .2f; if (p.col == Path.PINK) { p.ring = .5f; vx = -vx; vy = 9; mode = RISE; t = 0; w.say(World.SPR, x, y, .7f); break; } mode = STUN; t = 0; vx = -vx * .15f; vy = 2; break; } } if (mode != DIVE) break; if (w.solid(x, y - .2f) || t > 1.6f) { if (w.solid(x, y - .2f)) { mode = STUN; t = 1.6f; vx = 0; vy = 1; w.say(World.BONK, x, y, .5f); } else { mode = RISE; t = 0; } break; } if (Math.hypot(rig.wx(q("body"), 1.3f, .3f) - g.x, rig.wy(q("body"), 1.3f, .3f) - g.y - 1) < 1.05f && g.hit(x, y, 1)) { mode = RISE; t = 0; } break; }
                case RISE: { float d = (float) Math.hypot(hx - x, hy - y); vx += ((hx - x) / Math.max(1, d) * 4.5f - vx) * .03f; vy += ((hy - y) / Math.max(1, d) * 4.5f - vy) * .03f; x += vx * World.DT; y += vy * World.DT; if (Math.abs(vx) > .4f) dir = vx > 0 ? 1 : -1; if (d < .7f) { mode = GLIDE; t = 0; bob = (float) Math.asin(Math.max(-1, Math.min(1, (x - hx) / 2.6f))) / .8f; } break; }
                case STUN: if (path == null) { y -= .8f; air(); y += .8f; } else { if (path.dead) path = null; else { x = path.px(s); y = path.py(s) + .8f; } } if (t > 3.2f && path != null && has("wni") && has("wfi")) { mode = RISE; t = 0; path = null; vx = 0; vy = 3; } else if (t > 1.8f && path != null && !(has("wni") && has("wfi"))) { mode = WALK; t = 0; } break;
                default: y -= .8f; if (path != null && has("head")) dir = dx > 0 ? 1 : -1; if (!walk(dir * (Math.abs(dx) < 7 && has("head") ? 1.7f : .5f), true)) { } y += .8f; if (has("head") && bites(q("jaw"), .7f, 0, .6f)) g.hit(x, y, .8f); }
            if (!gone) pose(); }
        @Override public void pose() {
            rig.flip = dir < 0; float f = (float) Math.sin(flap), a = 0, wi = f * .55f, wo = (float) Math.sin(flap - 1) * .5f, hd = 0, jw = 0; switch (mode) { case AIM: a = .45f; hd = -.7f; jw = -.35f; break; case DIVE: a = (float) Math.atan2(vy, Math.abs(vx)) * .8f; wi = .75f; wo = .55f; hd = .3f; jw = -.5f; break; case STUN: a = -.1f; wi = .62f + .08f * (float) Math.sin(t * 9); wo = .95f; hd = -.5f + .3f * (float) Math.sin(t * 8); jw = -.4f; break; case WALK: wi = .55f + .15f * (float) Math.sin(t * 12); wo = .95f; hd = .2f * (float) Math.sin(t * 7); break; default: a = .1f; } tilt += (a - tilt) * .1f; if (w.steps == 0) tilt = a;
            rig.set("wni", wi); rig.set("wfi", wi * .9f + .12f); rig.set("wno", wo); rig.set("wfo", wo * .9f); rig.set("head", hd); rig.set("jaw", jw); rig.solve(x, y, tilt); }
    }
    // ---------------------------------------------------------------- the wet sponge
    static final class Sponge extends Foe {
        private float drip; public float squeeze; Sponge(World w, float x, float y, float a, float b) { super(w, "sponge", x, y); ax = a; bx = b; dir = -1; stand(); worth("body", 1); hard = 1.15f; }
        @Override protected float size(int q) { return rig.p[q].name.equals("body") ? 1.3f : .4f; }
        @Override public boolean rub(float a, float b, float d) { boolean r = super.rub(a, b, d); if (r) { squeeze = 1; float all = held[0] + held[1] + held[2] + held[3]; if (all > 0) for (int c = 0; c < 4; c++) if (held[c] > 0) { float n = Math.min(held[c], d * 2.2f); held[c] -= n; w.fly(a, b, n, c); } } return r; }
        @Override protected void lost(int q) { if (rig.p[q].name.equals("body")) away(); }
        @Override public void step() { tick(); if (gone) return; squeeze = Math.max(0, squeeze - World.DT * 3); float bait = bait(12); if (path == null) { air(); pose(); return; } float v = 1.25f; if (!Float.isNaN(bait) && Math.abs(bait - x) > .2f) dir = bait > x ? 1 : -1;
            // Lines are what it is after: it climbs any of them and leaves nothing behind.
            if (squeeze <= 0) { boolean on = path.kind == Path.LINE; if (on) { s += dir * (path.tx(s) >= 0 ? 1 : -1) * 1.9f * World.DT; if (s <= 0 || s >= path.len()) { path = null; vx = dir * 1.2f; vy = 0; } else { x = path.px(s); y = path.py(s); } } else { boolean ok = walk(dir * v, Float.isNaN(bait)); if (!ok && !bonked) dir = -dir; else if (!ok) { boolean line = false; for (Path p : w.paths) if (p.kind == Path.LINE && !p.dead) { float at = p.nearest(x + dir * .3f, y + .3f); if (p.near < .5f) { path = p; s = at; line = true; break; } } if (!line) dir = -dir; } if (bx > ax && path != null && path.kind != Path.LINE) { if (x < ax) dir = 1; if (x > bx) dir = -1; } } }
            drip += World.DT; if (drip > .06f) { drip = 0; for (int i = w.paths.size() - 1; i >= 0; i--) { Path p = w.paths.get(i); if (p.kind == Path.LINE && !p.dead && !p.live && !p.mine) { float bk = x - dir * .75f; if (w.cut(p, bk, y + .1f, .42f, 1, this)) { w.say(World.SQUEEZE, bk, y, .5f); break; } if (path != null && path.kind != Path.LINE && w.cut(p, x, y + .7f, .5f, 1, this)) break; } } }
            if (squeeze <= 0 && Math.abs(w.girl.x - x) < .95f && w.girl.y > y - .6f && w.girl.y < y + 1.0f) w.girl.hit(x, y, 1); pose(); }
        @Override public void pose() { rig.flip = dir < 0; float a = bob * 5, full = Math.min(1, (held[0] + held[1] + held[2] + held[3]) / 8); int b = q("body"); rig.sy[b] = (1 + .10f * (float) Math.sin(a) + .22f * full) * (1 - .35f * squeeze); float slope = path == null ? 0 : (float) Math.atan2(path.sy(s, .8f), Math.abs(path.sx(s, .8f))) * (path.sx(s, .8f) * dir >= 0 ? 1 : -1); tilt += (slope - tilt) * .08f; rig.s = 1 + .18f * full; rig.set("eyen", .22f * (float) Math.sin(a * .5f)); rig.set("eyef", .22f * (float) Math.sin(a * .5f + 1.2f)); rig.solve(x, y, tilt); }
    }
    // ---------------------------------------------------------------- the metronome
    static final class Metro extends Foe {
        private final float every; private float ph; private int beat; public float swing = 1, struck;
        Metro(World w, float x, float y, float every, float ph) { super(w, "metro", x, y); this.every = every; this.ph = ph; worth("bob", 2); worth("arm", .5f); worth("body", 2); chalkCol = Path.PINK; }
        @Override protected float size(int q) { String n = rig.p[q].name; return n.equals("body") ? 2.2f : n.equals("bob") ? .9f : .8f; }
        @Override protected void lost(int q) { if (rig.p[q].name.equals("body")) away(); }
        @Override public void step() { tick(); if (gone) return; struck = Math.max(0, struck - World.DT); float per = has("bob") ? every : every * .35f; ph += World.DT / per; int b = (int) Math.floor(ph * 2 + .5f); if (b != beat) { beat = b; w.say(World.TICK, x, y + 1.5f, has("bob") ? 1 : .3f); } float a = angle(); pose(); if (!has("bob") || struck > 0 || w.girl.dead > 0) return; int k = q("bob"); float bx = rig.wx(k, 0, 0), by = rig.wy(k, 0, 0); float v = (float) Math.cos(ph * 6.2831853f) * 1.25f * 6.2831853f / per; Girl g = w.girl; if (Math.hypot(g.x - bx, g.y + 1 - by) < 1.6f && Math.abs(v) > .4f && v * (bx - x) < 0) { struck = .5f; w.shake = .2f; w.say(World.BONK, bx, by, .8f); float d = v > 0 ? 1 : -1; g.thrown(d * 14f, 13.4f); } }
        private float angle() { return -(float) Math.sin(ph * 6.2831853f) * 1.25f; }
        @Override public void pose() { rig.set("arm", angle()); rig.solve(x, y, 0); }
    }
    // ---------------------------------------------------------------- the rain cloud
    static final class Cloud extends Foe {
        private float drop; public float low; Cloud(World w, float x, float y, float a, float b) { super(w, "cloud", x, y); ax = a; bx = b; worth("body", 5); chalkCol = Path.BLUE; low = w.floor(x); }
        @Override protected float size(int q) { return 2.4f; } @Override protected void lost(int q) { away(); }
        @Override public void step() { tick(); if (gone) return; float bait = bait(14); float v = 1.5f; if (!Float.isNaN(bait)) dir = Math.abs(bait - x) < .2f ? 0 : bait > x ? 1 : -1; else if (dir == 0) dir = 1; else { if (x < ax) dir = 1; if (x > bx) dir = -1; } if (bx > ax || !Float.isNaN(bait)) x += dir * v * World.DT; if (x < ax - 6) x = ax - 6; if (x > bx + 6) x = bx + 6;
            drop += World.DT; if (drop > .1f) { drop = 0; Girl g = w.girl; int k = (w.steps / 12 * 7) % 5 - 2; for (int c = -1; c <= 1; c++) { float X = x + k * .62f + c * .12f; if (c != 0) continue; float top = -99; Path hit = null; float at = 0; for (Path p : w.paths) if (p.walk()) { float t = p.cross(X, y - .4f, X, -6, false); if (t >= 0 && p.py(t) > top) { top = p.py(t); hit = p; at = t; } } for (float[] b : w.blocks) if (X > b[0] && X < b[2] && b[3] > top) { top = b[3]; hit = null; } low = top;
                    if (hit != null && hit.kind == Path.LINE && !hit.mine && !hit.live) { if (hit.wet == null) hit.wet = new float[hit.x.length]; int i = hit.seg(at); boolean out = false; for (int j = Math.max(0, i - 2); j <= Math.min(hit.n - 1, i + 2); j++) { hit.wet[j] += .16f; if (hit.wet[j] >= 1) out = true; } if (out) w.cut(hit, X, top, .36f, 2, this); } }
                if (g.dead <= 0 && Math.abs(g.x - x) < 1.7f && g.y < y - 1) { boolean dry = false; for (Path p : w.paths) if (p.walk() && p != g.path) { float t = p.cross(g.x, y - .4f, g.x, g.y + 1.9f, false); if (t >= 0) dry = true; } for (float[] b : w.blocks) if (g.x > b[0] && g.x < b[2] && b[1] > g.y) dry = true; if (!dry && w.hair() > .3f) { int m = 0; for (int c = 1; c < 4; c++) if (w.hair[c] > w.hair[m]) m = c; float n = Math.min(w.hair[m], .13f); w.hair[m] -= n; soak += n; soakCol = m; if (soak >= 1) { w.scatter(g.x - g.face * .4f, g.y + 1.4f, soak, soakCol, 3); soak = 0; w.say(World.SPLASH, g.x, g.y + 1, .3f); } } } }
            pose(); }
        private float soak; private int soakCol; @Override public float chalk() { return super.chalk() + soak; } @Override protected void away() { held[soakCol] += soak; soak = 0; super.away(); }
        @Override public void pose() { int b = q("body"); rig.sy[b] = 1 + .05f * (float) Math.sin(bob * 3); rig.flip = false; rig.solve(x, y + .12f * (float) Math.sin(bob * 2), .03f * (float) Math.sin(bob * 1.3f)); }
    }
    // ---------------------------------------------------------------- the pair of compasses
    static final class Divider extends Foe {
        static final int STRIDE = 0, RAISE = 1, STAB = 2, STUCK = 3, HEAP = 4; private float open = .30f, lift; private boolean other; private float footX, px; private int seen;
        Divider(World w, float x, float y, float a, float b) { super(w, "divider", x, y); ax = a; bx = b; worth("pin", 1.5f); worth("pen", 1.5f); worth("hinge", 1.5f); stand(); px = x; footX = x; }
        @Override protected float size(int q) { return rig.p[q].name.equals("hinge") ? 1.2f : 1.1f; } @Override protected void lost(int q) { String n = rig.p[q].name; if (n.equals("hinge")) away(); else { mode = HEAP; t = 0; w.say(World.CRY, x, y + 2, 2); } }
        @Override public void calm() { if (mode != HEAP) { mode = STRIDE; t = 0; } }
        @Override public void step() { tick(); if (gone) return; if (path == null || path.dead) { if (path != null) { path = null; vx = 0; } air(); if (!gone) pose(); return; } Girl g = w.girl; float dx = g.x - x; float bait = bait(12); switch (mode) {
                case STRIDE: { lift = (float) Math.abs(Math.sin(t * 3.2f)); boolean ok = walk(dir * 2.1f * (Math.abs((float) Math.cos(t * 3.2f)) * .8f + .4f), true); if (!ok) dir = -dir; if (bx > ax) { if (x < ax) dir = 1; if (x > bx) dir = -1; } float look = Float.isNaN(bait) ? g.x : bait; if (t > .9f && Math.abs(look - x) < 4.6f && (g.dead <= 0 && Math.abs(g.y - y) < 4 || !Float.isNaN(bait))) { mode = RAISE; t = 0; dir = look > x ? 1 : -1; w.say(World.GROWL, x, y + 4, 3); } break; }
                case RAISE: { float look = Float.isNaN(bait) ? g.x : bait; if (t < .55f) px = look; if (t > .8f) { mode = STAB; t = 0; } break; }
                case STAB: if (t > .11f && seen != 1) { seen = 1; w.say(World.STAB, px, y, 1); w.shake = .3f; for (int i = w.paths.size() - 1; i >= 0; i--) { Path p = w.paths.get(i); if (p.kind == Path.LINE && !p.dead && !p.mine) { float at = p.cross(px, y + 4, px, y - .2f, false); if (at >= 0) w.cut(p, px, p.py(at), .5f, 2, this); } } if (Math.abs(g.x - px) < .75f && g.y < y + 3 && g.y > y - 1) g.hit(px, y, .9f); } if (t > .3f) { mode = STUCK; t = 0; seen = 0; } break;
                case STUCK: if (t > 1.5f) { mode = STRIDE; t = 0; } break; default: walk(0, true); }
            pose(); }
        @Override public void pose() { rig.flip = dir < 0; float H = 3.55f, a = 0, l1 = .3f, l2 = -.3f; float d = Math.abs(px - x); switch (mode) { case STRIDE: l1 = .34f * (float) Math.cos(t * 3.2f); l2 = -l1; H = 3.75f * (float) Math.cos(l1); a = .05f * (float) Math.sin(t * 6.4f); break; case RAISE: { float u = Math.min(1, t / .5f); l1 = .3f + 1.25f * u; l2 = -.18f; H = 3.7f; a = -.12f * u; break; } case STAB: { float u = Math.min(1, t / .1f), z = (float) Math.asin(Math.min(.95f, d / 4.2f)); l1 = 1.55f + (z - 1.55f) * u; l2 = -.18f - .25f * u; H = 3.7f - .25f * u; a = .1f * u; break; } case STUCK: { float z = (float) Math.asin(Math.min(.95f, d / 4.2f)); l1 = z; l2 = -.43f; H = 3.45f; a = .1f + .06f * (float) Math.sin(t * 24) * (1 - Math.min(1, t)); break; } default: l1 = 1.35f; l2 = -1.35f; H = .8f; a = .1f * (float) Math.sin(t * 2); } rig.set("pen", l1 - a); rig.set("pin", l2 - a); rig.solve(x, y + H, a); }
    }
}
