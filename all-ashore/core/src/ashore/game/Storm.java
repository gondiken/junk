package ashore.game;

import ashore.gfx.Lines;
import ashore.gfx.Paint;
import ashore.gfx.V;
import ashore.gfx.Wild;
import ashore.sim.World;

/** What the hand does to the picture when something happens: a blow flashes, splashes, smokes and lets a drawn sea run through everything for a moment. */
final class Storm {
    static final int BIG = 0, HURT = 1, SMALL = 2, DUST = 3;
    private static final class Blow { float x, y, z, t = 99, strong; int kind, seed, rgb; }
    private final Paint pt; private final Wild h; private final Blow[] blows = new Blow[10]; private int at; private final float[] o = new float[4]; boolean quiet; private float level;
    Storm(Paint pt) { this.pt = pt; h = pt.hand; for (int i = 0; i < blows.length; i++) blows[i] = new Blow(); }
    /** Great fights may drown the picture in a drawn sea; elsewhere that would be taken for real water, so there only its lines are drawn. */ boolean flood; private boolean only;
    void clear() { for (Blow b : blows) b.t = 99; }
    void blow(int kind, float x, float y, float z, float strong, int rgb) { Blow b = blows[at++ % blows.length]; b.kind = kind; b.x = x; b.y = y; b.z = z; b.t = 0; b.strong = strong; b.rgb = rgb; b.seed = at * 37 + 5; }
    private float calm = 9;
    /** A blow in the middle of play: a big one with its frames in two colours when the last is at least rest seconds ago, else a small one. */
    void strike(float x, float y, float z, float strong, int rgb, float rest) { if (calm < rest) { blow(SMALL, x, y, z, strong * 1.8f, rgb); return; } calm = 0; blow(BIG, x, y, z, strong, rgb); }
    private static float env(float t, float... k) { if (t <= k[0]) return k[1]; for (int i = 2; i < k.length; i += 2) if (t < k[i]) return k[i - 1] + (k[i + 1] - k[i - 1]) * (t - k[i - 2]) / (k[i] - k[i - 2]); return k[k.length - 1]; }
    /** How loose everything is from blows alone. */
    float glitch() { float g = 0; for (Blow b : blows) g = Math.max(g, b.strong * (b.kind == BIG ? env(b.t, 0, 1, .3f, 1, .55f, .45f, 1.2f, .25f, 1.6f, 0) : b.kind == HURT ? env(b.t, 0, 1, .22f, .9f, .5f, .3f, .8f, 0) : b.kind == SMALL ? env(b.t, 0, .3f, .25f, 0) : 0)); return quiet ? g * .3f : g; }

    /** Before the picture is made: what changes all of it. sign: how near the water is, 0 to 1. */
    void sky(float dt, float sign, float glitch) {
        int sd = tick(); calm += dt; pt.tear = 0; pt.ghost = -1; float H = h.high; level = 1e9f; for (Blow b : blows) {
            b.t += dt; if (quiet || b.t > 2) continue; if (b.kind == BIG || b.kind == HURT) { float f = b.kind == BIG ? 1 : .8f; if (b.t < .12f * f) pt.duo = 3; else if (b.t < .26f * f) pt.duo = 1; }
            if (flood && b.kind == BIG && b.t > .17f && b.strong > .6f) level = Math.min(level, H * env(b.t, 0, .59f, .12f, .31f, .35f, .45f, .8f, .70f, 1.5f, .9f, 1.9f, 1.05f)); }
        float mark = level; if (sign > 0 && !quiet) { int k = sd / 2; if (V.hash(k * 1.7) < .12f + .33f * sign) level = Math.min(level, H * (1.0f - .33f * sign - .12f * V.hash(k * 3.1))); }
        only = level < mark; if (level < H && !only) pt.ghost = level; if (!quiet && glitch > .4f && sd % 3 != 1) pt.tear = .0045f * glitch;
    }
    private int tick() { return (int) (pt.time * 12); }
    private float X() { return o[0] / h.s; } private float Y() { return o[1] / h.s; }

    /** Over the picture. */
    void draw(float sign) {
        int sd = tick(); float H = h.high; for (Blow b : blows) {
            float t = b.t; if (t > 1.7f || !pt.spot(b.x, b.y, b.z, o)) continue; float x = X(), y = Y(); if (b.kind == DUST) { float hx = pt.here[0] / h.s, hy = pt.here[1] / h.s; if (Math.abs(x - hx) < 110 && y < hy + 90 && y > hy - 220) y = hy + 90; } // never over her face
            float big = V.clamp(o[3] / h.s / 70, .45f, 1.5f), q = b.strong;
            if (b.kind == BIG) {
                if (t < .9f) h.fat(x, y, 150 * big * q, Math.min(1, t / .75f + .12f), b.seed, 46, Wild.RED, Wild.AMBER, Wild.BONE, Wild.INK, Wild.ACID); if (t > .2f && t < 1) h.smoke(x, y, 90 * big * q, t, sd, b.seed, (int) (8 - 5 * t), Wild.INK, Wild.BONE, Wild.PLUM, Wild.RED);
                if (t < .42f) h.halo(x, y, 40 + 240 * t, (int) (46 * (1 - t * 1.6f)), 40, 230 * q, 4.6f, sd, 0, 6.283f, Wild.BONE, Wild.ACID, Wild.RED); if (quiet) continue;
                if (t > .17f && t < .7f) { h.zig(x + 60 * V.sin(sd * 2.1), y + 60 * V.sin(sd * 3.7), 200, 90, V.sin(sd * 1.3), 8, 8, sd % 3 == 0 ? Wild.BONE : sd % 3 == 1 ? Wild.ACID : Wild.INK, sd); h.swipes(Math.max(0, x - 260), Math.max(0, y - 160), Math.min(540, x + 330), y + 330, (int) (8 * (1 - t)), .8f, sd, Wild.INK, Wild.BONE, Wild.RED, Wild.ACID); }
            } else if (b.kind == HURT) {
                if (t < .5f) h.fat(x, y, 105 * big, Math.min(1, t / .5f + .12f), b.seed, 26, Wild.RED, Wild.INK, Wild.BONE, Wild.RED); if (t < .3f) h.halo(x, y, 50 + 200 * t, (int) (34 * (1 - t * 2)), 30, 170, 4.4f, sd, 0, 6.283f, Wild.RED, Wild.BONE, Wild.INK); if (quiet) continue;
                if (t < .45f) { h.swipes(0, 0, 540, H, 7, .8f, sd, Wild.RED, Wild.INK, Wild.BONE); h.zig(x + 90 * V.sin(sd * 2.1), y + 70 * V.sin(sd * 3.7), 190, 80, V.sin(sd * 1.3), 7, 7, (sd & 1) == 0 ? Wild.RED : Wild.BONE, sd); }
            } else if (b.kind == SMALL) { if (t < .4f) { h.fat(x, y, 46 * big * q, Math.min(1, t / .4f + .1f), b.seed, 13, b.rgb, Wild.BONE, b.rgb, Wild.RED); if (t < .2f) h.halo(x, y, 14 + 120 * t, 12, 16, 80 * q, 3, sd, 0, 6.283f, Wild.BONE, b.rgb); } }
            else if (t < .75f) { h.smoke(x, y, 34 * big * q, t / .75f, sd, b.seed, 5, b.rgb, Wild.BONE, b.rgb); }
        }
        if (pt.ghost >= 0 || only && level < H) { float g = Math.max(glitch(), sign * .5f); if (pt.ghost < 0) pt.wild.depth = pt.behind; h.waves(level, pt.time, sd, .35f + g); float u = pt.time * .31f % 1, v = (pt.time * .23f + .4f) % 1, wag = V.sin(pt.time * 14); if (H - level > 110) { swim(540 * (1.1f - 1.2f * u), level + (H - level) * .45f, 80, .1f, 1, wag, Wild.BONE, sd); swim(540 * (-.1f + 1.2f * v), level + (H - level) * .72f, 48, -.06f, -1, -wag, Wild.CYAN, sd + 4); } pt.wild.depth = -1; }
    }

    /** A fish of the drawn sea, which fades before it crosses her. */
    private void swim(float x, float y, float size, float a, float flip, float wag, int rgb, int seed) { float al = V.clamp((Math.abs(x - pt.here[0] / h.s) - size - 34) / 36, 0, 1); if (al > 0) h.fish(x, y, size, a, flip, wag, rgb, al, seed); }
    /** The rope whirling before it is let go: strokes that stay behind in the air. */
    void whirl(float x, float y, float z, float yaw, float strong) {
        float ph = pt.time * 6.283f * 2.1f; int sd = tick(); float[] q = new float[80], a = new float[4]; float c = V.cos(yaw), s = V.sin(yaw); for (int k = 0; k < 3; k++) { int m = 0; float R = .62f + .07f * k + .06f * V.sin(pt.time * 5); for (int i = 0; i < 34; i++) { float v = ph - i / 33f * (2.4f + 1.4f * strong) - k * .1f, px = V.cos(v) * R * 1.15f, pz = V.sin(v) * R; if (pt.spot(x + px * c + pz * s, y + .42f + .24f * V.sin(v + .5f) + k * .03f, z - px * s + pz * c, a)) { q[m * 2] = a[0]; q[m * 2 + 1] = a[1]; m++; } } h.trail(q, m, k == 0 ? 4 : k == 1 ? 10 : 5.5f, 1.4f + k, k == 0 ? Wild.ROPE : k == 1 ? Wild.RED : Wild.ACID, k == 0 ? 1 : .8f, 1, sd * 3 + k); }
    }
    /** Fish that are only lines, wherever there is water in front of the eye. */
    void shoal(World w, float yaw) {
        if (w.water < .8f) return; int sd = tick(); float c = V.cos(yaw), s = V.sin(yaw); for (int i = 0; i < 6; i++) { float dir = (i & 1) == 0 ? 1 : -1, u = (pt.time * (.09f + .03f * V.hash(i)) + V.hash(i * 3.3)) % 1, a = (1 - 2 * u) * dir * 9, b = 2.5f + i * 2.1f, x = w.x + c * a + s * b, z = w.z - s * a + c * b, y = w.water * (.25f + .5f * V.hash(i * 7.1)) + .2f * V.sin(pt.time + i); if (!w.clear(pt.eye[0], pt.eye[1], pt.eye[2], x, y, z) || !pt.spot(x, y, z, o)) continue; float sz = o[3] / h.s * (.35f + .4f * V.hash(i * 1.9)); if (sz < 9) continue; pt.wild.depth = o[2]; h.fish(X(), Y(), Math.min(sz, 120), .1f * V.sin(pt.time + i), dir, V.sin(pt.time * 13 + i * 2), i % 3 == 0 ? Wild.BONE : Wild.CYAN, .95f * V.step(0, .12f, u) * (1 - V.step(.88f, 1, u)), sd + i * 5); }
        pt.wild.depth = -1;
    }
    /** A creature's eye ringed, red before it strikes, green when it can be taken. */
    void eye(float x, float y, float z, float r, int rgb) { if (!pt.spot(x, y, z, o)) return; float m = Math.max(5, o[3] / h.s * r); h.rings(X(), Y(), m, 1, 3, V.clamp(m * .2f, 2, 4.2f), rgb, tick() + (int) (r * 100)); }
    /** Flying lines at the end of a rope that is on its way. */
    void flight(float x, float y, float z, float hx, float hy, float hz) { if (!pt.spot(x, y, z, o)) return; float ax = X(), ay = Y(); if (!pt.spot(hx, hy, hz, o)) return; float a = (float) Math.atan2(Y() - ay, X() - ax); h.halo(X(), Y(), 6, 12, 16, 74, 2.4f, tick() * 2, a + 2.5f, a + 3.8f, Wild.BONE, Wild.ACID, Wild.RED); }
    private static final int[] IRIS = {0x0f5a5c, 0x1c9aa0, 0x35e0d2, 0xd7f23a, 0x8ff0dc, 0xffb43a}, WHITE = {0xf3e9d2, 0xbfe8dc, 0x8fc4c8, 0xe8f4e0}, DEEP = {0x050b1c, 0x0a1a34, 0x0e2c4a, 0x123c58};
    /** An eye as wide as the picture opens in the dark and looks at whoever holds the phone. */
    void wake(float u) {
        Lines l = pt.wild; int tick = (int) (u * (quiet ? 3 : 9)); float w = pt.w, hh = pt.h, cx = w * .5f + w * .012f * V.sin(u * 1.3), cy = hh * .43f, W = w * .47f, H = w * .27f * V.step(.25f, 1.0f, u) * (1 - V.step(1.9f, 2.0f, u) * (1 - V.step(2.0f, 2.16f, u)));
        l.press = 0; for (int i = 0; i < 42; i++) { l.ink(DEEP[i % 4], .97f).seed(i * 3 + tick / 3); float y = hh * (i % 21) / 20f; l.straight(i % 2 == 0 ? -w * .2f : w * 1.2f, y + w * .16f * V.sin(i), i % 2 == 0 ? w * 1.7f : -w * .7f, y - w * .16f * V.sin(i * 2), hh * .1f, w * .01f); }
        for (int i = 0; i < 9; i++) { float k = 1.25f + i * .16f; for (int j = 0; j < 12; j++) { float q = j / 11f * 2 - 1; arc[j * 2] = cx + q * W * (1 + i * .05f); arc[j * 2 + 1] = cy + (i % 2 == 0 ? -1 : 1) * (w * .05f + (float) Math.pow(1 - q * q, .8) * (H * .4f + w * .13f) * k); } l.press = i % 3 == 0 ? 0 : 1; l.ink(i % 3 == 0 ? 0x1c6a7c : i % 3 == 1 ? 0x14465e : 0x0c3048, .85f).seed(i + tick); l.line(arc, null, 12, w * (.03f + .035f * V.hash(i * 3.1)), w * .018f, false); }
        if (H < w * .012f) { lid(l, cx, cy, W, 0, 1, w, tick); return; }
        for (int i = 0; i < 46; i++) { float y = (i / 45f * 2 - 1) * .96f, x = (float) Math.pow(1 - Math.abs(y), .62) * W * .97f; l.ink(WHITE[(i * 7 + tick) % 4], 1).seed(i + tick); float t = (V.hash(i * 4.3 + tick) - .5f) * .16f; l.straight(cx - x * (.86f + .2f * V.hash(i * 1.3)), cy + y * H - t * H, cx + x * (.86f + .2f * V.hash(i * 2.3)), cy + y * H + t * H, H * .14f + 2, w * .008f); }
        float R = w * .235f; for (int i = 0; i < 150; i++) { float a = i * 2.399f, r0 = R * (.16f + .3f * V.hash(i * 1.7)), r1 = R * (.62f + .4f * V.hash(i * 2.9 + tick)), c = V.cos(a), q = V.sin(a); float x1 = c * r1, y1 = q * r1, lim = lid(x1 / W) * H * .95f; if (Math.abs(y1) > lim) y1 = Math.signum(y1) * lim; float y0 = q * r0, l0 = lid(c * r0 / W) * H * .95f; if (Math.abs(y0) > l0) y0 = Math.signum(y0) * l0; l.ink(IRIS[i < 60 ? i % 2 : (i * 5 + tick) % 6], .96f).seed(i + tick); l.straight(cx + c * r0, cy + y0, cx + x1, cy + y1, w * .02f, w * .003f); }
        float ph = Math.min(H * .84f, R * .8f), pw = R * (.24f + .08f * V.sin(u * 2.1)); for (int i = 0; i < 9; i++) { float q = i / 8f * 2 - 1, y = ph * (float) Math.sqrt(1 - q * q * .96f); l.ink(0x05070f, 1).seed(i); l.straight(cx + q * pw, cy - y, cx + q * pw, cy + y, pw * .4f, 1); }
        if (H > w * .12f) { l.ink(0xffffff, 1).seed(4); l.dab(cx - R * .42f, cy - H * .42f, -.5f, R * .42f, R * .2f); l.dab(cx + R * .38f, cy + H * .34f, -.5f, R * .16f, R * .08f); }
        lid(l, cx, cy, W, H, -1, w, tick); lid(l, cx, cy, W, H, 1, w, tick + 5);
    }
    private final float[] arc = new float[40];
    private static float lid(float q) { return (float) Math.pow(Math.max(0, 1 - q * q), .8); }
    private void lid(Lines l, float cx, float cy, float W, float H, int side, float w, int tick) { for (int k = 0; k < 4; k++) { for (int j = 0; j < 16; j++) { float q = j / 15f * 2 - 1; arc[j * 2] = cx + q * W * 1.05f; arc[j * 2 + 1] = cy + side * (lid(q) * H + w * .012f * k) + (V.hash(j + k * 9 + tick) - .5f) * w * .006f; } l.ink(k == 3 ? 0x35e0d2 : k == 2 ? 0xf3e9d2 : 0x02040c, 1).seed(k + tick); l.line(arc, null, 16, w * (k < 2 ? .035f : .008f), w * .002f, false); } }
}
