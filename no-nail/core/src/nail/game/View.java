package nail.game;

import nail.gfx.Draw;
import nail.gfx.Plate;
import nail.sim.Field;
import nail.sim.Link;
import nail.sim.Pole;
import nail.sim.Who;

/** Draws a battle: the plate, the filings, the iron things and what flies about. Every filing of the battle is a tuft of splinters. */
public final class View {
    public final Draw d;
    public float s, ox, oy; private float h;
    private int[] plate; private int pw, ph, mask = -1; private Plate look; private int[] m; private int mw, mh;
    private int wide;
    public void move(float px, float x, float y) { s = px; ox = x; oy = y; }
    public float time, light = 1, shake;
    // Sparks, dust and flying bits: x, y, vx, vy, age, life, kind, size.
    private final float[][] bits = new float[420][8]; private int bit;
    private final float[] flash = new float[Who.COUNT];

    public View(Draw d) { this.d = d; }
    public static final int[] THREAD = {0xF0BC28, 0x336BC0, 0x3D9160, 0xEB74A0, 0x9F68BA, 0xF58C38, 0x4DAEB4, 0xB9BDC6};
    private static final int[] IRON = {0x30343F, 0x4A5060, 0x20222B}, IRON2 = {0xA3AFC4, 0xD0D9E8, 0x7C89A2}, RUST = {0xB4501A, 0x8A3410, 0xD8752A}, RUST2 = {0xE8812E, 0xC25A1E, 0xF6AC58}, LOOSE = {0x596073, 0x6E768A, 0x454A58}, LOOSE2 = {0xBCC7DA, 0xDCE4F0, 0x8D9AB4};

    public void open(Plate p, float fh, float px, float x, float y) {
        s = px; ox = x; oy = y; if (wide != d.w) { wide = d.w; close(); }
        // Tall fields are painted a little smaller, to stay within what every phone can hold.
        float q = Math.min(d.w / Field.W, 4000 / fh); if (look == p && h == fh && plate != null) return;
        close(); look = p; h = fh; pw = Math.round(Field.W * q); ph = Math.round(fh * q); plate = d.gl.target(pw, ph); d.plate(plate, pw, ph, p, Field.W, fh);
    }
    public void close() { if (plate != null) d.gl.delete(plate); plate = null; look = null; for (int i = 0; i < 3; i++) { if (panel[i] != null) d.gl.delete(panel[i]); panel[i] = null; } }
    /** What lies around the field of a battle: a wall of darker enamel, and a panel above and below it. */
    private final int[][] panel = new int[3][]; private float upper, lower, pu;
    public void panels(float upper, float lower) {
        for (int i = 0; i < 3; i++) if (panel[i] != null) { d.gl.delete(panel[i]); panel[i] = null; } this.upper = upper; this.lower = lower; pu = d.w / 14f;
        int deep = Ui.mix(look.rim > 0x909090 ? look.base : look.rim, 0x14161E, 0.42f), edge = Ui.mix(deep, 0x0A0A10, 0.55f); float[] tall = {d.h, upper, lower};
        for (int i = 0; i < 3; i++) { float H = Math.max(8, tall[i]); panel[i] = d.gl.target(d.w, Math.round(H)); d.plate(panel[i], d.w, Math.round(H), new Plate(Plate.SPECKLE, 40 + i, i == 0 ? Ui.mix(deep, 0x101018, 0.35f) : deep, 0xD8DEE8, 0.30f, edge, 0.10f), 14, H / pu); }
    }
    private void around() { if (panel[0] != null) d.sheet(panel[0][1], 0, 0, pu, 14, d.h / pu, light); }
    /** The panels, over a field that is longer than the room for it. */
    public void frame() { if (panel[0] == null) return; d.sheet(panel[1][1], 0, 0, pu, 14, upper / pu, 1); d.sheet(panel[2][1], 0, d.h - lower, pu, 14, lower / pu, 1); }

    public float sx(float x) { return ox + x * s; } public float sy(float y) { return oy + y * s; }
    public float fx(float px) { return (px - ox) / s; } public float fy(float py) { return (py - oy) / s; }

    private static float hash(int a) { a = a * 374761393 + 668265263; a = (a ^ a >>> 13) * 1274126177; return ((a ^ a >>> 16) & 0xffff) / 65535f; }
    private static final float[] SIN = new float[1024]; static { for (int i = 0; i < 1024; i++) SIN[i] = (float) Math.sin(i * Math.PI / 512); }

    public void bit(float x, float y, float vx, float vy, float life, int kind, float size) { float[] b = bits[bit++ % bits.length]; b[0] = x; b[1] = y; b[2] = vx; b[3] = vy; b[4] = 0; b[5] = life; b[6] = kind; b[7] = size; }
    public void burst(float x, float y, int n, float v, int kind) { for (int i = 0; i < n; i++) { float a = i * 2.4f + hash(bit) * 2, q = v * (0.4f + 0.8f * hash(bit + 7)); bit(x, y, q * (float) Math.cos(a), q * (float) Math.sin(a), 0.35f + 0.4f * hash(bit + 3), kind, 0.6f + 0.6f * hash(bit + 5)); } }
    public void flash(int who) { flash[who] = 1; }
    public void clear() { for (float[] b : bits) b[5] = 0; }

    // One frame: all splinters are worked out once and drawn twice, first as shadows.
    private float[] q = new float[7 * 8000]; private int[] col = new int[8000], two = new int[8000]; private int n;
    private void hair(float x, float y, float c, float sn, float l, float t, float lift, int rgb, int more) {
        if (n >= col.length) { q = java.util.Arrays.copyOf(q, q.length * 2); col = java.util.Arrays.copyOf(col, col.length * 2); two = java.util.Arrays.copyOf(two, two.length * 2); }
        int o = n * 7; q[o] = x; q[o + 1] = y; q[o + 2] = c; q[o + 3] = sn; q[o + 4] = l; q[o + 5] = t; q[o + 6] = lift; col[n] = rgb; two[n++] = more;
    }

    /** a: how far between the last step of the battle and this one. */
    public void draw(Field f, float a, float dt) {
        time += dt; shake = Math.max(0, shake - dt * 2.5f);
        float kx = shake * 0.05f * (float) Math.sin(time * 71), ky = shake * 0.05f * (float) Math.cos(time * 63); float ox0 = ox, oy0 = oy; ox += kx * s; oy += ky * s;
        around(); ground(f);
        seen0 = -oy / s - 0.5f; seen1 = (d.h - oy) / s + 0.5f;
        n = 0; int per = Math.max(4, Math.min(10, 6400 / Math.max(1, f.n)));
        boolean dark = look.dark;
        for (int i = 0; i < f.n; i++) {
            float x = f.ox[i] + (f.x[i] - f.ox[i]) * a, y = f.oy[i] + (f.y[i] - f.oy[i]) * a, dx = f.dirX[i], dy = f.dirY[i], L = (float) Math.sqrt(dx * dx + dy * dy); if (L < 1e-3f) { dx = 1; dy = 0; } else { dx /= L; dy /= L; }
            int side = f.side[i], sd = f.seed[i]; int[] tone = side == 0 ? dark ? IRON2 : IRON : side == 1 ? dark ? RUST2 : RUST : dark ? LOOSE2 : LOOSE;
            float lift = 0; int k = per; Pole p = f.home[i] >= 0 ? f.find(f.home[i]) : null; Link l = null;
            if (p != null) { float r = Field.dist(x, y, p.x, p.y); lift = Math.max(0, 1 - r / 1.25f); if (p.trick > 0 && p.who == Who.LOCK) lift = 0.8f; }
            else if (f.link[i] < 0) k = side == 2 ? 3 : Math.min(per, 4);
            float dizzy = f.dizzy[i] > 0 ? 1 : 0, sh = f.shine[i]; boolean thin = f.breed[i] == 1 && side == 1; if (thin) k = 3; if (y < seen0 || y > seen1) continue;
            for (int j = 0; j < k; j++) {
                float r1 = hash(sd * 31 + j * 7), r2 = hash(sd * 17 + j * 13 + 5), r3 = hash(sd * 7 + j * 3 + 11);
                float turn = (r1 - 0.5f) * (f.link[i] >= 0 ? 0.45f : p != null ? 0.75f : 2.4f) + dizzy * (float) Math.sin(time * 14 + r2 * 9) * 0.9f; int ti = (int) (turn * 162.97f) & 1023; float cs = SIN[ti + 256 & 1023], sn = SIN[ti], c = dx * cs - dy * sn, e = dx * sn + dy * cs;
                float al = (r2 - 0.5f) * (p != null ? 0.42f : f.link[i] >= 0 ? 0.44f : 0.24f), ac = (r3 - 0.5f) * (f.link[i] >= 0 ? 0.13f : 0.30f);
                if (thin) { turn = (r1 - 0.5f) * 0.3f; al = (j - 1) * 0.05f; ac = (r3 - 0.5f) * 0.10f; }
                float len = thin ? 0.21f : (p != null ? 0.085f + 0.10f * (1 - lift) : 0.10f) * (0.65f + 0.75f * r3) * (side == 2 ? 0.8f : 1), th = 0.016f + 0.013f * r1;
                int rgb = thin ? dark ? 0xFFC070 : 0xE8862C : tone[(int) (r2 * 2.99f)]; if (sh > 0) rgb = Ui.mix(rgb, 0xFFF6D8, sh * 0.8f);
                hair(x + dx * al - dy * ac, y + dy * al + dx * ac, c, e, len, th, lift, rgb, Draw.four(lift, r1 * 0.3f + sh * 0.5f, side == 1 ? 0.75f : 0.05f, r3));
            }
        }
        // Between two who are nearly near enough, a few splinters already point at each other.
        for (int i = 0; i < f.poles.size(); i++) for (int j = i + 1; j < f.poles.size(); j++) {
            Pole u = f.poles.get(i), v = f.poles.get(j); if (u.side != 0 || v.side != 0 || f.between(u, v) != null || u.leap > 0 || v.leap > 0 || !u.captain() && !v.captain()) continue;
            float D = Field.dist(u, v), R = Field.reach(u, v); if (D > R * 1.45f || D < 1.2f) continue; float w = 1 - (D - R) / (R * 0.45f); w = Math.max(0.15f, Math.min(1, w)); float dx = (v.x - u.x) / D, dy = (v.y - u.y) / D;
            for (int e = 0; e < 2; e++) for (int k = 0; k < 7; k++) { float t = 0.7f + k * 0.16f * w + 0.06f * SIN[(int) (time * 900 + k * 170) & 1023]; float px = e == 0 ? u.x + dx * t : v.x - dx * t, py = e == 0 ? u.y + dy * t : v.y - dy * t, o = (hash(k * 5 + e) - 0.5f) * 0.3f * (1 - k / 9f); hair(px - dy * o, py + dx * o, dx, dy, 0.10f, 0.018f, 0.2f, (dark ? IRON2 : IRON)[k % 3], Draw.four(0.2f, 0.3f, 0, 0.3f)); }
        }
        for (float[] b : bits) if (b[4] < b[5]) {
            b[4] += dt; b[0] += b[2] * dt; b[1] += b[3] * dt; b[2] *= 1 - 3 * dt; b[3] *= 1 - 3 * dt; float k = 1 - b[4] / b[5], v = (float) Math.sqrt(b[2] * b[2] + b[3] * b[3]) + 1e-3f; int kd = (int) b[6];
            int rgb = kd == 0 ? dark ? 0xF2A050 : 0xC8641E : kd == 1 ? dark ? 0xC0CADA : 0x3A3F4C : kd == 2 ? 0xFFF3C4 : kd == 3 ? 0x9CD4EA : 0xFFFFFF;
            hair(b[0], b[1], b[2] / v, b[3] / v, (0.05f + 0.05f * k) * b[7] * (kd == 2 ? 1.6f : 1), 0.02f * b[7] * k, kd == 2 ? 0 : 0.5f, rgb, Draw.four(0.2f, kd == 2 ? 1 : 0.1f, kd == 0 ? 0.8f : 0, 0.2f));
        }
        d.shadows(); int shade = Draw.rgba(0x120E18, dark ? 0.55f : 0.32f);
        for (int i = 0; i < n; i++) { int o = i * 7; float up = q[o + 6], w = 0.028f + 0.10f * up; d.splinter(ox + (q[o] + w * 0.8f) * s, oy + (q[o + 1] + w) * s, q[o + 2], q[o + 3], (q[o + 4] * (1 - 0.35f * up) + 0.05f * up) * s, q[o + 5] * 1.5f * s, shade, 0); }
        d.things(); for (Pole p : f.poles) if (!p.captain() && p.kind != Pole.COIN && p.leap == 0) low(p);
        d.splinters(); for (Pole p : f.poles) { if (p.kind == Pole.HOPPER && p.ready > 0) { float w = 0.6f + 0.4f * Math.max(0, p.wait); loop(p.lx, p.ly, 1.15f * w, 26, 0xE05A1C, 0.95f, time * 3); loop(p.lx, p.ly, 0.45f * w, 12, 0xE05A1C, 0.95f, -time * 3); } if (p.kind == Pole.MAGNET) for (int k = 0; k < 3; k++) { float w = (time * (p.side == 1 ? -0.5f : -0.4f) + k / 3f) % 1; if (w < 0) w += 1; loop(p.x, p.y, 0.8f + 1.5f * w, 30, p.side == 1 ? 0xD8402C : 0xF7C52E, 0.55f * (1 - w), k); } }
         for (int i = 0; i < n; i++) { int o = i * 7; d.splinter(ox + q[o] * s, oy + q[o + 1] * s, q[o + 2], q[o + 3], q[o + 4] * (1 - 0.45f * q[o + 6]) * s, q[o + 5] * s, Draw.rgba(col[i], 1), two[i]); }
        // A loop of their own thread round everybody of ours, so that they are told apart in a crowd.
        for (Pole p : f.poles) if (p.captain() && p.side == 0 && p.leap == 0) { loop(p.x + 0.03f, p.y + 0.05f, 0.80f, 24, 0x120E18, 0.45f, p.turn); loop(p.x, p.y, 0.80f, 24, THREAD[p.who], 1, p.turn); if (f.perks.back[p.who]) loop(p.x, p.y, 0.92f, 30, 0xF7C52E, 1, -p.turn); }
        d.things(); for (Pole p : f.poles) if (p.captain()) captain(p, a); for (Pole p : f.poles) if (p.kind == Pole.COIN || p.kind == Pole.HOPPER && p.leap > 0) low(p); d.flush();
        ox = ox0; oy = oy0;
    }

    private float seen0, seen1;
    private void ground(Field f) {
        if (mask < 0 || mw != f.cw || mh != f.ch) { if (mask >= 0) d.gl.deleteTexture(mask); mw = f.cw; mh = f.ch; m = new int[mw * mh]; mask = d.gl.texture(mw, mh, new byte[mw * mh * 4], false); }
        for (int i = 0; i < m.length; i++) m[i] = Draw.four(f.stain[i] / 1.25f, f.water[i], Math.min(1, f.gleam[i]), f.inside[i] == 2 ? 0 : 1);
        d.gl.renew(mask, mw, 0, mh, m);
        d.ground(plate[1], mask, mw, mh, ox, oy, s, Field.W, h, time, light);
    }
    /** A ring of short splinters on the ground. */
    private void loop(float x, float y, float r, int k, int rgb, float alpha, float turn) { int c = Draw.rgba(rgb, alpha), t = Draw.four(0, 0.4f, 0.3f, 0); for (int i = 0; i < k; i++) { float a = turn + i * 6.28319f / k, cs = (float) Math.cos(a), sn = (float) Math.sin(a); d.splinter(ox + (x + r * cs) * s, oy + (y + r * sn) * s, -sn, cs, 2.3f * r / k * s, 0.055f * s, c, t); } }
    /** What lies flat: tins, nests, tacks. */
    private void low(Pole p) {
        if (p.kind == Pole.MAGNET || p.kind == Pole.HOPPER || p.roams) {
            boolean hop = p.kind == Pole.HOPPER, lid = p.roams; int id = hop ? 13 : lid ? 15 : 10; float up = p.leap > 0 ? (float) Math.sin(Math.PI * (1 - p.leap / Field.HOP)) : 0, r = (hop ? 0.86f : lid ? 0.98f : 0.70f) * (1 + 0.35f * up), sq = hop && p.ready > 0 ? 1 - 0.18f * Math.max(0, 1 - p.wait) : 1, tn = hop ? 0.12f * (float) Math.sin(time * (p.ready > 0 ? 38 : 3)) + up * 6.28f * (1 - p.leap / Field.HOP) * 0 : p.turn;
            d.thingShadow(id, ox + (p.x + 0.09f + 0.5f * up) * s, oy + (p.y + 0.13f + 0.9f * up) * s, r * s, tn, 1, sq, 3, 0.9f - 0.3f * up); d.thing(id, ox + p.x * s, oy + (p.y - 0.8f * up) * s, r * s, tn, 1, sq, p.side == 0 ? 0 : p.kind == Pole.MAGNET ? 0.12f : 0.55f, 1.2f, 0, 1); return; }
        if (p.kind == Pole.COIN || p.kind == Pole.LUMP) { boolean c = p.kind == Pole.COIN; float r = c ? 0.72f : 0.55f + 0.35f * p.health; float up = c ? 0 : 0.05f; d.thingShadow(c ? 14 : 12, ox + (p.x + 0.12f) * s, oy + (p.y + 0.17f) * s, r * s, p.turn, 1, 1, 3, 1); d.thing(c ? 14 : 12, ox + p.x * s, oy + (p.y - up) * s, r * s, p.turn, 1, 1, 0, 1.25f, 0, 1); return; }
        int id = p.kind == Pole.TACK ? 8 : p.kind == Pole.SMALL ? 11 : p.kind == Pole.TIN ? 9 : 12; float r = p.kind == Pole.TACK ? p.grown > 0 ? 0.46f : 0.34f : p.kind == Pole.SMALL ? 0.42f : p.kind == Pole.TIN ? p.grown > 0 ? 0.98f : 0.74f : 0.46f + 0.22f * p.health, x = p.x + (p.kind == Pole.TACK && p.health < 1 ? 0.03f * (float) Math.sin(time * 40) : 0), tn = p.kind == Pole.SMALL ? p.turn : p.id * 1.7f;
        d.thingShadow(id, ox + (x + 0.07f) * s, oy + (p.y + 0.10f) * s, r * s, tn, 1, 1, 3, 0.8f);
        d.thing(id, ox + x * s, oy + p.y * s, r * s, tn, 1, 1, p.side == 1 ? p.kind == Pole.NEST ? 0 : 0.85f : p.kind == Pole.SMALL ? 0.9f * (1 - p.health) : 0, p.side == 2 ? 1.25f : 1.1f, 0, 1);
    }
    public void captain(Pole p, float a) {
        float up = p.leap > 0 ? (float) Math.sin(Math.PI * (1 - p.leap / Field.LEAP)) : 0, r = Who.SIZE[p.who] * (1 + 0.35f * up), x = p.x, y = p.y - up * 0.5f; float bare = p.count == 0 ? 0.03f * (float) Math.sin(time * 30) : 0; float turn = p.turn + bare + (p.who == Who.NAIL ? 0.25f : p.who == Who.NEEDLE ? 0.35f : p.who == Who.KEY ? -0.2f : 0);
        if (p.leap > 0 && p.who == Who.NEEDLE) turn = (float) Math.atan2(p.ly - p.ly0, p.lx - p.lx0) - 1.57f; if (p.ready > 0) { x += 0.05f * (float) Math.sin(time * 50); }
        if (p.stun > 0) turn += 0.12f * (float) Math.sin(time * 25);
        float rust = p.side == 1 ? 0.92f - 0.25f * p.cover : p.cover * 0.95f, sx = 1, sy = 1; if (p.who == Who.SPRING) { sy = 1 + 0.30f * up + (p.ready > 0 ? -0.3f : 0) + 0.05f * (float) Math.sin(time * 3 + p.id) * Math.min(1, 1 + Math.abs(p.vx)); sx = 1 - 0.1f * up; }
        if (p.who == Who.BELL && p.trick > 0) turn += 0.5f * (float) Math.sin(time * 34) * p.trick;
        flash[p.who] *= 0.9f;
        d.thingShadow(p.who, ox + (x + 0.10f + 0.4f * up) * s, oy + (y + 0.13f + 0.9f * up) * s, r * s, turn, sx, sy, 3 + up, 0.95f - 0.3f * up);
        d.thing(p.who, ox + x * s, oy + y * s, r * s, turn, sx, sy, rust, look.dark ? 1.45f : 1.32f, flash[p.who] * 0.5f, 1);
    }
}
