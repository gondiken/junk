package ashore.game;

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
    void clear() { for (Blow b : blows) b.t = 99; }
    void blow(int kind, float x, float y, float z, float strong, int rgb) { Blow b = blows[at++ % blows.length]; b.kind = kind; b.x = x; b.y = y; b.z = z; b.t = 0; b.strong = strong; b.rgb = rgb; b.seed = at * 37 + 5; }
    private static float env(float t, float... k) { if (t <= k[0]) return k[1]; for (int i = 2; i < k.length; i += 2) if (t < k[i]) return k[i - 1] + (k[i + 1] - k[i - 1]) * (t - k[i - 2]) / (k[i] - k[i - 2]); return k[k.length - 1]; }
    /** How loose everything is from blows alone. */
    float glitch() { float g = 0; for (Blow b : blows) g = Math.max(g, b.strong * (b.kind == BIG ? env(b.t, 0, 1, .3f, 1, .55f, .45f, 1.2f, .25f, 1.6f, 0) : b.kind == HURT ? env(b.t, 0, 1, .22f, .9f, .5f, .3f, .8f, 0) : b.kind == SMALL ? env(b.t, 0, .3f, .25f, 0) : 0)); return quiet ? g * .3f : g; }

    /** Before the picture is made: what changes all of it. sign: how near the water is, 0 to 1. */
    void sky(float dt, float sign, float glitch) {
        int sd = tick(); pt.tear = 0; pt.ghost = -1; float H = h.high; level = 1e9f; for (Blow b : blows) {
            b.t += dt; if (quiet || b.t > 2) continue; if (b.kind == BIG || b.kind == HURT) { float f = b.kind == BIG ? 1 : .8f; if (b.t < .09f * f) pt.duo = 3; else if (b.t < .17f * f) pt.duo = 1; }
            if (b.kind == BIG && b.t > .17f && b.strong > .6f) level = Math.min(level, H * env(b.t, 0, .59f, .12f, .31f, .35f, .45f, .8f, .70f, 1.5f, .9f, 1.9f, 1.05f)); if (b.kind == HURT && b.t > .14f) level = Math.min(level, H * env(b.t, 0, .75f, .2f, .5f, .5f, .75f, .9f, 1.05f)); }
        if (sign > 0 && !quiet) { int k = sd / 2; if (V.hash(k * 1.7) < .12f + .33f * sign) level = Math.min(level, H * (1.0f - .33f * sign - .12f * V.hash(k * 3.1))); }
        if (level < H) pt.ghost = level; if (!quiet && glitch > .4f && sd % 3 != 1) pt.tear = .0045f * glitch;
    }
    private int tick() { return (int) (pt.time * 12); }
    private float X() { return o[0] / h.s; } private float Y() { return o[1] / h.s; }

    /** Over the picture. */
    void draw(float sign) {
        int sd = tick(); float H = h.high; for (Blow b : blows) {
            float t = b.t; if (t > 1.7f || !pt.spot(b.x, b.y, b.z, o)) continue; float x = X(), y = Y(), big = V.clamp(o[3] / h.s / 70, .45f, 1.5f), q = b.strong;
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
        if (pt.ghost >= 0) { float g = Math.max(glitch(), sign * .5f); h.waves(level, pt.time, sd, .35f + g); float u = pt.time * .31f % 1, v = (pt.time * .23f + .4f) % 1, wag = V.sin(pt.time * 14); if (H - level > 110) { h.fish(540 * (1.1f - 1.2f * u), level + (H - level) * .45f, 80, .1f, 1, wag, Wild.BONE, 1, sd); h.fish(540 * (-.1f + 1.2f * v), level + (H - level) * .72f, 48, -.06f, -1, -wag, Wild.CYAN, 1, sd + 4); } }
    }

    /** The rope whirling before it is let go: strokes that stay behind in the air. */
    void whirl(float x, float y, float z, float yaw, float strong) {
        float ph = pt.time * 6.283f * 2.1f; int sd = tick(); float[] q = new float[80], a = new float[4]; float c = V.cos(yaw), s = V.sin(yaw); for (int k = 0; k < 3; k++) { int m = 0; float R = .62f + .07f * k + .06f * V.sin(pt.time * 5); for (int i = 0; i < 34; i++) { float v = ph - i / 33f * (2.4f + 1.4f * strong) - k * .1f, px = V.cos(v) * R * 1.15f, pz = V.sin(v) * R; if (pt.spot(x + px * c + pz * s, y + .42f + .24f * V.sin(v + .5f) + k * .03f, z - px * s + pz * c, a)) { q[m * 2] = a[0]; q[m * 2 + 1] = a[1]; m++; } } h.trail(q, m, k == 0 ? 4 : k == 1 ? 10 : 5.5f, 1.4f + k, k == 0 ? Wild.ROPE : k == 1 ? Wild.RED : Wild.ACID, k == 0 ? 1 : .8f, 1, sd * 3 + k); }
    }
    /** Fish that are only lines, wherever there is water in front of the eye. */
    void shoal(World w, float yaw) {
        if (w.water < .8f) return; int sd = tick(); float c = V.cos(yaw), s = V.sin(yaw); for (int i = 0; i < 6; i++) { float dir = (i & 1) == 0 ? 1 : -1, u = (pt.time * (.09f + .03f * V.hash(i)) + V.hash(i * 3.3)) % 1, a = (1 - 2 * u) * dir * 9, b = 2.5f + i * 2.1f, x = w.x + c * a + s * b, z = w.z - s * a + c * b, y = w.water * (.25f + .5f * V.hash(i * 7.1)) + .2f * V.sin(pt.time + i); if (!w.clear(pt.eye[0], pt.eye[1], pt.eye[2], x, y, z) || !pt.spot(x, y, z, o)) continue; float sz = o[3] / h.s * (.35f + .4f * V.hash(i * 1.9)); if (sz < 9) continue; h.fish(X(), Y(), Math.min(sz, 120), .1f * V.sin(pt.time + i), dir, V.sin(pt.time * 13 + i * 2), i % 3 == 0 ? Wild.BONE : Wild.CYAN, .95f * V.step(0, .12f, u) * (1 - V.step(.88f, 1, u)), sd + i * 5); }
    }
    /** A creature's eye ringed, red before it strikes, green when it can be taken. */
    void eye(float x, float y, float z, float r, int rgb) { if (!pt.spot(x, y, z, o)) return; float m = Math.max(5, o[3] / h.s * r); h.rings(X(), Y(), m, 1, 3, V.clamp(m * .2f, 2, 4.2f), rgb, tick() + (int) (r * 100)); }
    /** Flying lines at the end of a rope that is on its way. */
    void flight(float x, float y, float z, float hx, float hy, float hz) { if (!pt.spot(x, y, z, o)) return; float ax = X(), ay = Y(); if (!pt.spot(hx, hy, hz, o)) return; float a = (float) Math.atan2(Y() - ay, X() - ax); h.halo(X(), Y(), 6, 12, 16, 74, 2.4f, tick() * 2, a + 2.5f, a + 3.8f, Wild.BONE, Wild.ACID, Wild.RED); }
}
