package wire.game;

import wire.gfx.*;

/** Prizes on their own, as they hang on the road and on the rack. */
final class Thing {
    private Thing() { }
    private static Wire w; private static float X, Y, Z, K, C, S;
    private static void p(float x, float y, float z) { w.p(X + (x * C + z * S) * K, Y + y * K, Z + (z * C - x * S) * K); }
    private static float sin(float a) { return (float) Math.sin(a); } private static float cos(float a) { return (float) Math.cos(a); }
    private static void ring(float x, float y, float r, float t, float squash) { w.begin(t); for (int i = 0; i < 10; i++) { float a = i * 0.6283f; p(x + cos(a) * r * squash, y + sin(a) * r, sin(a) * 0 + cos(a) * r * (1 - squash)); } w.end(true); }
    static void bend(Wire v, int kind, int n, float x, float y, float z, float k, int color, float c, float s) {
        w = v; X = x; Y = y; Z = z; K = k; C = c; S = s; float t = 0.010f + 0.006f * k; w.color(color, 0.6f);
        if (kind == Gear.BLADE) { // Stands on a slant, its point up; length and shape are its own.
            float l = 0.24f + 0.05f * (n == 4 ? 3 : n == 1 ? 2 : n == 2 ? -0.6f : n == 5 ? -1.4f : 0.6f), a = 0.95f, ux = cos(a), uy = sin(a), ox = -0.10f, oy = -0.17f; w.color(0x6f7884, 0.95f); w.begin(t * 0.8f);
            for (int i = 0; i <= 10; i++) { float q = i / 10f, b = n == 3 ? sin(q * 25) * 0.014f * (1 - q) : n == 5 ? 0.05f * sin(q * 3.14f) : 0; p(ox + ux * l * 1.25f * q - uy * b, oy + uy * l * 1.25f * q + ux * b, 0); } w.end(false); w.color(color, 0.6f); ring(ox, oy, 0.045f, t, 0.75f); w.begin(t * 1.3f); p(ox - ux * 0.02f, oy - uy * 0.02f, 0); p(ox - ux * 0.08f, oy - uy * 0.08f, 0); w.end(false); w.bead(x + ((ox + ux * l * 1.25f) * c) * k, y + (oy + uy * l * 1.25f) * k, z - (ox + ux * l * 1.25f) * s * k, 0.020f * k + 0.004f);
            if (n == 2 || n == 6) for (int i = 0; i < (n == 6 ? 5 : 3); i++) ring(ox + ux * (0.05f + 0.022f * i), oy + uy * (0.05f + 0.022f * i), 0.016f, t * 0.5f, 0.6f); if (n == 4) for (int i = 0; i < 2; i++) ring(ox + ux * (0.09f + 0.05f * i), oy + uy * (0.09f + 0.05f * i), 0.024f, t * 0.7f, 0.7f);
        } else if (kind == Gear.GUARD) {
            if (n == 1 || n == 4) for (int i = 0; i < (n == 4 ? 4 : 3); i++) ring(0, 0, 0.13f - 0.034f * i, t, 1); else if (n == 2) { ring(0, 0, 0.07f, t, 1); w.begin(t * 1.2f); p(-0.16f, 0.03f, 0); p(0, 0, 0); p(0.16f, 0.03f, 0); w.end(false); } else if (n == 3) { w.begin(t); for (int i = 0; i <= 26; i++) { float a = i * 0.72f, r = 0.02f + 0.0046f * i; p(cos(a) * r, sin(a) * r, 0); } w.end(false); } else if (n == 5) { ring(0, 0.03f, 0.10f, t, 1); w.begin(t * 1.1f); p(0.09f, 0.0f, 0); p(0.13f, -0.09f, 0); p(0.04f, -0.17f, 0); w.end(false); } else if (n == 6) for (int i = 0; i < 6; i++) { float a = i * 1.047f; ring(cos(a) * 0.09f, sin(a) * 0.09f, 0.05f, t * 0.9f, 1); } else { ring(0, 0, 0.12f, t * 1.2f, 1); ring(0, 0, 0.06f, t, 1); }
        } else if (kind == Gear.MASK) {
            w.color(n == 0 ? 0x34333a : color, 0.6f); w.begin(t); for (int i = 0; i < 12; i++) { float a = i * 0.5236f; p(cos(a) * 0.105f, -0.02f + sin(a) * 0.14f, 0); } w.end(true); w.color(0x3c3b42, 0.6f); int nh = n == 2 ? 5 : n == 5 ? 3 : 4, nv = n == 3 ? 2 : 3; for (int i = 0; i < nh; i++) { float h = -0.10f + 0.20f * (i + 0.5f) / nh, r = (float) Math.sqrt(Math.max(0, 1 - h * h / 0.0196f)) * 0.105f; w.begin(t * 0.55f); p(-r, h - 0.02f, 0); p(0, h - 0.035f, 0.08f); p(r, h - 0.02f, 0); w.end(false); } for (int i = 0; i < nv; i++) { float q = (i - (nv - 1) / 2f) * 0.055f; w.begin(t * 0.55f); p(q * 0.8f, 0.10f, 0); p(q * 1.2f, -0.02f, 0.08f); p(q * 0.8f, -0.14f, 0); w.end(false); }
            w.color(color, 0.6f); if (n == 1 || n == 4) for (int i = 0; i < (n == 4 ? 2 : 1); i++) { w.begin(t); p(0, 0.12f, 0); p(-0.03f, 0.20f - 0.03f * i, 0); p(-0.11f, 0.21f - 0.05f * i, 0); p(-0.17f, 0.14f - 0.06f * i, 0); w.end(false); } if (n == 5) for (int i = -1; i <= 1; i += 2) { w.begin(t); p(i * 0.03f, 0.115f, 0); p(i * 0.075f, 0.20f, 0); p(i * 0.10f, 0.07f, 0); w.sharp(); } if (n == 6) { w.begin(t); for (int i = 0; i <= 6; i++) p(-0.09f + 0.03f * i, 0.11f + (i % 2 == 1 ? 0.075f : 0) - 0.004f * (i - 3) * (i - 3), 0); w.sharp(); }
        } else if (kind == Gear.SASH) {
            w.color(Body.SASH[n % Body.SASH.length], 0.5f); int turns = n % 4 == 1 ? 4 : n % 4 == 2 ? 2 : 3; w.begin(t * 1.1f); for (int i = 0; i <= turns * 9; i++) { float a = i * 0.698f; p(cos(a) * 0.12f, 0.05f + 0.022f * i / 9f - 0.011f * turns, sin(a) * 0.08f); } w.end(false); int tails = n == 3 || n >= 6 ? 2 : 1; for (int q = 0; q < tails; q++) { w.begin(t * 1.1f); for (int i = 0; i <= 8; i++) p(-0.09f - 0.004f * i + q * 0.05f, 0.05f - 0.026f * i, 0.05f + (n == 2 || n == 5 ? 0.03f : 0.012f) * sin(i * 1.7f)); w.end(false); if (n >= 5) { int o = w.sub; w.bead(X + (-0.122f + q * 0.05f) * C * K, Y - 0.17f * K, Z + 0.06f * K, 0.022f * K); w.sub = o; } }
        } else { // A coil of new wire.
            w.color(Gear.METALS[n], 0.85f); w.begin(t * 1.15f); for (int i = 0; i <= 40; i++) { float a = i * 0.7f, r = 0.115f + 0.012f * sin(i * 1.3f); p(cos(a) * r, sin(a) * r, 0.0012f * i); } p(0.15f, -0.10f, 0); p(0.18f, -0.17f, 0); w.end(false);
        }
    }
}
