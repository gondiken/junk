package nail.game;

import nail.gfx.Draw;

/** Filings that form pictures: each one knows its place, and when the picture changes they stream over to the next. In points of the screen. */
public final class Swarm {
    public static final int IRON = 0, RUST = 1, WATER = 2, LIGHT = 3;
    private static final int MOST = 2600;
    private static final int[][] TONE = {{0x30343F, 0x4A5060, 0x20222B}, {0xB4501A, 0x8A3410, 0xD8752A}, {0x2E6DA8, 0x4F95C8, 0x1F4F86}, {0xF0B428, 0xF7D266, 0xD8901A}}, PALE = {{0xA3AFC4, 0xD0D9E8, 0x7C89A2}, {0xE8812E, 0xC25A1E, 0xF6AC58}, {0x5FA8E0, 0x9CD0F2, 0x3C7FC0}, {0xFFD55A, 0xFFEBA0, 0xF0B030}};
    private final float[] x = new float[MOST], y = new float[MOST], tx = new float[MOST], ty = new float[MOST], dx = new float[MOST], dy = new float[MOST], ux = new float[MOST], uy = new float[MOST], late = new float[MOST], seen = new float[MOST];
    private final byte[] kind = new byte[MOST]; private int n, was; private float t; public float size = 1;

    /** Begins a new picture; what follows says where the filings should go. */
    public void begin() { was = Math.max(n, was); n = 0; t = 0; }
    public void put(float px, float py, float cx, float cy, int k) {
        if (n >= MOST) return; int i = n++; float r = hash(i * 7 + 3), l = Math.max(1e-4f, (float) Math.sqrt(cx * cx + cy * cy));
        if (i >= was) { x[i] = px + (hash(i * 3 + 1) - 0.5f) * 160; y[i] = py + 260 + 200 * r; seen[i] = 0; dx[i] = 1; }
        tx[i] = px + (hash(i * 5) - 0.5f) * 1.6f; ty[i] = py + (hash(i * 5 + 2) - 0.5f) * 1.6f; ux[i] = cx / l; uy[i] = cy / l; late[i] = 0.35f * r; kind[i] = (byte) k;
    }
    public void line(float x0, float y0, float x1, float y1, float thick, int k) {
        float l = (float) Math.sqrt((x1 - x0) * (x1 - x0) + (y1 - y0) * (y1 - y0)); int m = Math.max(2, Math.round(l * (0.22f + thick * 0.05f)));
        for (int i = 0; i < m; i++) { float f = (i + 0.5f) / m, o = (hash(i * 13 + n) - 0.5f) * thick; put(x0 + (x1 - x0) * f - (y1 - y0) / l * o, y0 + (y1 - y0) * f + (x1 - x0) / l * o, x1 - x0, y1 - y0, k); }
    }
    public void ring(float cx, float cy, float rx, float ry, float from, float to, float thick, int k) {
        int m = Math.max(4, Math.round(Math.abs(to - from) * (rx + ry) / 2 * (0.22f + thick * 0.05f))); for (int i = 0; i < m; i++) { float a = from + (to - from) * (i + 0.5f) / m, o = (hash(i * 11 + n) - 0.5f) * thick; put(cx + (rx + o) * (float) Math.cos(a), cy + (ry + o) * (float) Math.sin(a), -rx * (float) Math.sin(a), ry * (float) Math.cos(a), k); }
    }
    /** A loose heap, standing on end like filings around a pole. */
    public void tuft(float cx, float cy, float r, int m, int k) { for (int i = 0; i < m; i++) { float a = i * 2.39996f, q = r * (0.45f + 0.55f * (float) Math.sqrt((i + 0.5f) / m)); put(cx + q * (float) Math.cos(a), cy + q * (float) Math.sin(a), (float) Math.cos(a), (float) Math.sin(a), k); } }
    /** Words made of filings, taken from the pixels of the letters. */
    public void words(Ui ui, String s, float cx, float top, float z, float step, int k) {
        float wd = ui.wide(s, z), at = cx - wd / 2, q = z / 64; for (int i = 0; i < s.length(); i++) { int[] g = ui.letter(s.charAt(i)); if (g == null) continue; float st = step / q;
            for (float b = st / 2; b < g[4]; b += st) for (float a = st / 2 + ((int) (b / st) % 2) * st / 2; a < g[3]; a += st) { if (ui.ink(g, a, b) < 120) continue; float e = 5, gx = ui.ink(g, a + e, b) - ui.ink(g, a - e, b), gy = ui.ink(g, a, b + e) - ui.ink(g, a, b - e); if (gx * gx + gy * gy < 900) { gx = 1; gy = 0.15f; } put(at + (g[5] + a) * q, top + (g[6] + b) * q, -gy, gx, k); }
            at += g[7] / 16f * q; }
    }
    /** Something iron passes: filings lean away and come back. */
    public void push(float px, float py, float r, float much) { for (int i = 0; i < n; i++) { float ax = x[i] - px, ay = y[i] - py, d = (float) Math.sqrt(ax * ax + ay * ay); if (d < r && d > 0.1f) { float f = (1 - d / r) * much; x[i] += ax / d * f; y[i] += ay / d * f; dx[i] = ax / d; dy[i] = ay / d; } } }
    public void step(float dt) {
        t += dt; int all = Math.max(n, was);
        for (int i = 0; i < all; i++) {
            if (i >= n) { seen[i] = Math.max(0, seen[i] - dt * 3); continue; }
            seen[i] = Math.min(1, seen[i] + dt * 3); if (t < late[i]) continue;
            float ax = tx[i] - x[i], ay = ty[i] - y[i], d = (float) Math.sqrt(ax * ax + ay * ay), go = Math.min(1, dt * (d > 30 ? 5.2f : 8));
            // They swing in along a bow, as if along a field line.
            float bow = Math.min(0.5f, d * 0.004f) * (i % 2 == 0 ? 1 : -1); float mx = ax - ay * bow, my = ay + ax * bow; x[i] += mx * go; y[i] += my * go;
            float want = Math.min(1, d / 26), wx = ux[i] * (1 - want) + (d > 0.1f ? ax / d : 0) * want, wy = uy[i] * (1 - want) + (d > 0.1f ? ay / d : 0) * want; if (wx * dx[i] + wy * dy[i] < 0) { wx = -wx; wy = -wy; } float turn = Math.min(1, dt * 9); dx[i] += (wx - dx[i]) * turn; dy[i] += (wy - dy[i]) * turn;
        }
        if (t > 1) was = n;
    }
    public void draw(Ui ui, boolean dark, float alpha) {
        Draw d = ui.d; int all = Math.max(n, was); int[][] tone = dark ? PALE : TONE;
        for (int pass = 0; pass < 2; pass++) { if (pass == 0) d.shadows(); else d.splinters();
            for (int i = 0; i < all; i++) { float al = seen[i] * alpha; if (al < 0.02f) continue; float l = Math.max(1e-3f, (float) Math.sqrt(dx[i] * dx[i] + dy[i] * dy[i])), c0 = dx[i] / l, s0 = dy[i] / l;
                for (int j = 0; j < 2; j++) { float r = hash(i * 9 + j * 5), a = (r - 0.5f) * 0.8f, c = c0 - s0 * a, s = s0 + c0 * a, len = (3.1f + 2.6f * hash(i + j * 77)) * size, o = (j - 0.5f) * 2.0f * size, px = x[i] - s0 * o, py = y[i] + c0 * o;
                    if (pass == 0) d.splinter((px + 1.1f) * ui.s, (py + 1.5f) * ui.s, c, s, len * ui.s, 1.1f * size * ui.s, Draw.rgba(0x120E18, 0.30f * al), 0);
                    else d.splinter(px * ui.s, py * ui.s, c, s, len * ui.s, (0.62f + 0.4f * r) * size * ui.s, Draw.rgba(tone[kind[i]][(int) (r * 2.99f)], al), Draw.four(0.2f, r * 0.3f, kind[i] == RUST ? 0.75f : 0.05f, r)); } }
            d.flush(); }
    }
    private static float hash(int a) { a = a * 374761393 + 668265263; a = (a ^ a >>> 13) * 1274126177; return ((a ^ a >>> 16) & 0xffff) / 65535f; }
}
