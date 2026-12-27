package far.game;

import far.gfx.*;

/** Drawn pieces of the interface: the name, stamps, postmarks, buttons and small pictures. */
final class Art {
    static final int INK = 0x22304A, PAPER = 0xFFFAEE, SAND = 0xF1E4C8, RED = 0xD9483B, NAVY = 0x2C4A78, TEAL = 0x2F7F86, FAINT = 0x8B8AA0, GOLD = 0xE9B23C;
    final Ui u;

    Art(Ui u) { this.u = u; }

    void football(float cx, float cy, float r, int base, int mark, float spin) {
        u.circle(cx, cy, r, base, 1);
        float[] p = new float[10];
        for (int i = 0; i < 5; i++) { double t = spin + i * 2 * Math.PI / 5 - Math.PI / 2; p[i * 2] = cx + (float) Math.cos(t) * r * 0.36f; p[i * 2 + 1] = cy + (float) Math.sin(t) * r * 0.36f; }
        u.poly(mark, 1, p);
        for (int i = 0; i < 5; i++) {
            double t = spin + i * 2 * Math.PI / 5 - Math.PI / 2;
            float c = (float) Math.cos(t), s = (float) Math.sin(t);
            u.line(cx + c * r * .36f, cy + s * r * .36f, cx + c * r * .74f, cy + s * r * .74f, r * 0.10f, mark, 1);
            float ax = cx + c * r * .74f, ay = cy + s * r * .74f, k = r * 0.24f;
            u.poly(mark, 1, ax - s * k, ay + c * k, ax + s * k, ay - c * k, ax + c * r * 0.20f + s * k * .7f, ay + s * r * 0.20f - c * k * .7f, ax + c * r * 0.20f - s * k * .7f, ay + s * r * 0.20f + c * k * .7f);
        }
    }

    // ---- The name ----------------------------------------------------------------------------------------------

    /** Letters with a shadow, an outline and engraved lines inside, as on a banknote. */
    void cutText(String t, float x, float y, float size, float align, int fill, int ink, float track) {
        ui(track);
        float o = size * 0.045f;
        for (int i = 3; i > 0; i--) { u.weightUp = 0.16f; u.text(t, x + o * i / 3, y + o * i / 3, size, align, ink, 1, true); }
        u.weightUp = 0.16f;
        u.text(t, x, y, size, align, fill, 1, true);
        u.weightUp = 0;
        u.cut = Math.max(1.5f, size / 26);
        u.text(t, x, y, size, align, ink, 1, true);
        u.cut = 0;
        ui(0);
    }

    private void ui(float track) { u.track = track; }

    /** Small spaced capitals. */
    void caps(String t, float x, float y, float size, float align, int c, float a) { u.track = size * 0.14f; u.text(t.toUpperCase(java.util.Locale.ROOT), x, y, size, align, c, a, true); u.track = 0; }

    /** FOOTBALL IN STYLE over two lines, s as the height of a big letter; the ball flies from the second line into the first O. */
    void logo(float cx, float y, float s, float time) {
        // F OTBALL, with the ball for the first O.
        float size = s * 1.12f, gap = size * 0.80f, w1 = u.width("F", size, true), w2 = u.width("OTBALL", size, true), k = 5.15f * s / (w1 + gap + w2);
        size *= k; gap *= k; w1 *= k; w2 *= k;
        float x = cx - (w1 + gap + w2) / 2, yy = y + s * 0.62f;
        cutText("F", x, yy, size, 0, PAPER, INK, 0);
        cutText("OTBALL", x + w1 + gap, yy, size, 0, PAPER, INK, 0);
        float bx = x + w1 + gap * 0.5f, by = yy + s * 0.01f, r = size * 0.36f;
        // The second line ends where the first one does.
        float big = s * 1.05f, small = big * 0.64f, wm = u.width("STYLE", big, true), wb = u.width("IN", small, true), fy = yy + s * 0.94f, mx = cx + 2.575f * s - wm, fx = mx - s * 0.17f - wb;
        cutText("STYLE", mx, fy, big, 0, PAPER, INK, 0);
        cutText("IN", fx, fy + big * 0.12f, small, 0, PAPER, INK, 0);
        // The flight: from under the second line, round and up into the O.
        int n = 64;
        float[] a = {cx + s * 1.25f, fy + s * 0.72f, bx + s * 0.10f, fy + s * 1.02f, bx - s * 0.72f, fy + s * 0.30f, bx, by};
        float px = 0, py = 0;
        for (int pass = 0; pass < 2; pass++) for (int i = 0; i <= n; i++) {
            float t = i / (float) n, q = 1 - t, X = q * q * q * a[0] + 3 * q * q * t * a[2] + 3 * q * t * t * a[4] + t * t * t * a[6], Y = q * q * q * a[1] + 3 * q * q * t * a[3] + 3 * q * t * t * a[5] + t * t * t * a[7];
            if (i > 0) u.line(px, py, X, Y, s * ((pass == 0 ? 0.075f : 0) + 0.05f + 0.13f * t), pass == 0 ? INK : PAPER, 1);
            px = X; py = Y;
        }
        u.circle(bx + s * 0.04f, by + s * 0.05f, r + s * 0.05f, INK, 1);
        u.circle(bx, by, r + s * 0.035f, INK, 1);
        football(bx, by, r, PAPER, INK, time * 0.25f);
        ballShade(bx, by, r);
    }

    /** Curved engraved shading over a drawn ball. */
    void ballShade(float cx, float cy, float r) {
        for (int i = 0; i < 7; i++) {
            float t = 0.30f + i * 0.105f, half = (float) Math.sqrt(Math.max(0, 1 - t * t)) * r;
            float px = 0, py = 0;
            for (int k = 0; k <= 10; k++) {
                float q = k / 10f, x = cx - half * 0.55f + half * 1.52f * q, y = cy + r * t - r * 0.20f * (float) Math.sin(q * 3.1) + r * 0.05f - r * 0.40f * q * q;
                float dx = x - cx, dy = y - cy;
                if (k > 0 && dx * dx + dy * dy < r * r * 0.94f) u.line(px, py, x, y, r * 0.035f * (0.6f + q), INK, 0.75f);
                px = x; py = y;
            }
        }
    }

    // ---- Paper -------------------------------------------------------------------------------------------------

    /** Red and blue slanted edge of an airmail envelope. */
    void stripes(float x, float y, float w, float h) {
        float step = 13, sl = h * 0.8f;
        for (int i = 0; x + i * step < x + w; i++) {
            if (i % 2 == 1) continue;
            float a = x + i * step, b = Math.min(x + w, a + step * 0.92f);
            u.poly(i % 4 == 0 ? RED : NAVY, 1, a + sl > x + w ? x + w : a + sl, y, Math.min(x + w, b + sl), y, b, y + h, a, y + h);
        }
    }

    /** A printed form: square paper, a heavy rule and a fine one, and turned corners. */
    void sheet(float x, float y, float w, float h) {
        u.shadow(x, y, w, h, 2, 0.30f);
        u.rect(x, y, w, h, 0, PAPER, 1);
        u.rule(x + 5, y + 5, w - 10, h - 10, 1.8f, INK, 1);
        u.rule(x + 9, y + 9, w - 18, h - 18, 0.7f, INK, 0.8f);
        for (int i = 0; i < 4; i++) {
            float cx = i % 2 == 0 ? x + 9 : x + w - 9, cy = i < 2 ? y + 9 : y + h - 9;
            u.rect(cx - 6, cy - 6, 12, 12, 0, PAPER, 1);
            u.rosette(cx, cy, 1.4f, 6.4f, 8, 0, 0.5f, INK, 1);
        }
    }

    /** Lines of engraving, for headings and empty places. */
    void bandwork(float x, float y, float w, float h, int c, float a) { u.hatch(x, y, w, h, 2.1f, 0.25f, 0.62f, c, a); }

    /**
     * What there is to press: a stamp torn from the sheet. Colour, an engraved ground that darkens downward, and the word in capitals.
     * Pressed, it goes down onto its shadow.
     */
    void button(float x, float y, float w, float h, String s, int fill, int ink, float size, boolean down) {
        float d = down ? 2.2f : 0, pitch = 7.2f;
        u.teeth(x + 1.5f, y + 3.5f, w, h, pitch, INK, 0.42f);
        u.teeth(x, y + d, w, h, pitch, PAPER, 1);
        float m = 5.2f, ix = x + m, iy = y + m + d, iw = w - 2 * m, ih = h - 2 * m;
        boolean plain = fill == PAPER;
        u.rect(ix, iy, iw, ih, 0, plain ? SAND : fill, 1);
        u.hatch(ix, iy, iw, ih, 2.0f, plain ? 0.04f : 0.10f, plain ? 0.40f : 0.55f, INK, plain ? 0.34f : 0.40f);
        u.rule(ix, iy, iw, ih, 1.1f, INK, 0.9f);
        u.rule(ix + 2.6f, iy + 2.6f, iw - 5.2f, ih - 5.2f, 0.6f, plain ? INK : PAPER, 0.7f);
        String t = s.toUpperCase(java.util.Locale.ROOT);
        float z = size * 0.86f;
        u.track = z * 0.09f;
        while (u.width(t, z, true) > iw - 14 && z > 7) { z *= 0.95f; u.track = z * 0.07f; }
        float cx = x + w / 2, cy = y + h / 2 + d;
        if (!plain) { u.weightUp = 0.15f; u.text(t, cx + 0.5f, cy + 0.9f, z, 0.5f, INK, 0.85f, true); u.weightUp = 0; }
        else { u.weightUp = 0.18f; u.text(t, cx, cy, z, 0.5f, SAND, 0.9f, true); u.weightUp = 0; }
        u.text(t, cx, cy, z, 0.5f, ink, 1, true);
        u.track = 0;
    }

    /** A small seal to press, with a milled edge and a turned ring; the caller draws the sign in its middle. */
    void round(float cx, float cy, float r, boolean down) {
        float d = down ? 1.6f : 0;
        u.seal(cx + 1, cy + 2.6f, r + 1.5f, 28, INK, 0.45f);
        u.seal(cx, cy + d, r + 1.5f, 28, PAPER, 1);
        u.ring(cx, cy + d, r - 1.2f, 1.1f, INK, 1);
        u.rosette(cx, cy + d, r * 0.68f, r - 2.6f, 12, 0, 0.45f, INK, 0.65f);
    }

    void arrow(float cx, float cy, float s, int dir, int c) {
        // The head of a compass needle.
        float a = dir * s * 0.62f, b = s * 0.50f;
        u.poly(c, 1, cx + a, cy, cx - a * 0.55f, cy - b, cx - a * 0.15f, cy, cx - a * 0.55f, cy + b);
    }

    void undo(float cx, float cy, float s, int c) {
        float px = 0, py = 0;
        for (int i = 0; i <= 14; i++) {
            double t = Math.toRadians(-150 + i * 20);
            float x = cx + (float) Math.cos(t) * s * .52f, y = cy + (float) Math.sin(t) * s * .52f;
            if (i > 0) u.line(px, py, x, y, s * (.24f - .012f * i), c, 1);
            px = x; py = y;
        }
        float ax = cx - s * .45f, ay = cy - s * .26f;
        u.tri(ax - s * .34f, ay - s * .24f, ax + s * .34f, ay - s * .08f, ax - s * .16f, ay + s * .42f, c, 1);
    }

    /** Pictures for the four ways off the front page: boat, album, shirt, waves. */
    void sign(int i, float x, float y, float s) {
        for (int pass = 0; pass < 2; pass++) {
            int c = pass == 0 ? INK : PAPER;
            float o = pass == 0 ? 1.7f : 0, e = pass == 0 ? 1.5f : 0;
            float a = x + o * .6f, b = y + o * .8f;
            switch (i) {
                case 0:
                    u.poly(c, 1, a - s * .85f - e, b + s * .30f - e, a + s * .85f + e, b + s * .30f - e, a + s * .58f + e, b + s * .72f + e, a - s * .62f - e, b + s * .72f + e);
                    u.poly(c, 1, a - s * .06f, b - s * .85f - e, a + s * .68f + e, b + s * .18f, a - s * .06f, b + s * .18f); u.poly(c, 1, a - s * .16f, b - s * .62f - e, a - s * .16f, b + s * .18f, a - s * .66f - e, b + s * .18f);
                    if (pass == 1) { u.hatch(x - s * .62f, y + s * .48f, s * 1.2f, s * .22f, 1.9f, .3f, .8f, INK, .9f); for (int k = 0; k < 4; k++) u.line(x + s * .02f, y - s * .35f + k * s * .14f, x + s * (.24f + k * .10f), y - s * .35f + k * s * .14f, .9f, INK, .8f); }
                    break;
                case 1:
                    for (int k = 0; k < 2; k++) { float q = (k - .5f) * s * .62f, z = (k - .5f) * s * .30f; if (pass == 0) teeth(x - s * .36f + q + 1.4f, y - s * .46f + z + 1.8f, s * .78f, s * .98f, INK, 1); else { teeth(x - s * .36f + q, y - s * .46f + z, s * .78f, s * .98f, PAPER, 1); u.rect(x - s * .27f + q, y - s * .37f + z, s * .60f, s * .80f, 0, k == 0 ? TEAL : RED, 1); u.hatch(x - s * .27f + q, y - s * .37f + z, s * .60f, s * .80f, 1.8f, .1f, .7f, INK, .7f); football(x + s * .03f + q, y + s * .02f + z, s * .20f, PAPER, INK, k); } }
                    break;
                case 2:
                    u.poly(c, 1, a - s * .28f, b - s * .66f - e, a - s * .92f - e, b - s * .28f, a - s * .70f - e, b + s * .10f + e, a - s * .44f, b - s * .06f);
                    u.poly(c, 1, a + s * .28f, b - s * .66f - e, a + s * .92f + e, b - s * .28f, a + s * .70f + e, b + s * .10f + e, a + s * .44f, b - s * .06f);
                    u.rect(a - s * .48f - e, b - s * .66f - e, s * .96f + 2 * e, s * 1.36f + 2 * e, 0, c, 1);
                    if (pass == 1) { u.rect(x - s * .48f, y - s * .22f, s * .96f, s * .30f, 0, RED, 1); u.circle(x, y - s * .68f, s * .19f, NAVY, 1); for (int k = 0; k < 6; k++) u.line(x + s * (.10f + k * .06f), y + s * (.62f - k * .02f), x + s * .44f, y + s * (.24f + k * .06f), .9f, INK, .7f); }
                    break;
                default:
                    for (int r = 0; r < 4; r++) { float px = 0, py = 0; for (int k = 0; k <= 16; k++) { float t = k / 16f, X = a - s * .9f + 1.8f * s * t, Y = b - s * .45f + r * s * .33f + s * .10f * (float) Math.sin(t * 12.5 + r * 2); if (k > 0) u.line(px, py, X, Y, (pass == 0 ? 2.6f : 0) + s * (.05f + .025f * r), c, 1); px = X; py = Y; } }
            }
        }
    }

    /** A ball rolling along the ground, or sailing over somebody's head; y is the ground. */
    void path(boolean over, float cx, float y, int c) {
        u.line(cx - 28, y, cx + 28, y, 1, c, 0.8f);
        float m = over ? cx : cx + 4;
        u.circle(m, y - 14, 2.9f, c, 1);
        u.line(m, y - 9.5f, m, y - 5.5f, 5, c, 1);
        u.line(m - 1.2f, y - 5, m - 2.2f, y - 1, 1.7f, c, 1); u.line(m + 1.2f, y - 5, m + 2.2f, y - 1, 1.7f, c, 1);
        float px = 0, py = 0;
        for (int i = 0; i <= 14; i++) {
            float t = i / 14f, x = over ? cx - 24 + 48 * t : cx - 24 + 19 * t, yy = over ? y - 3 - 82 * t * (1 - t) : y - 3;
            if (i > 0 && (over ? i % 3 != 0 : i % 5 != 0)) u.line(px, py, x, yy, 1.8f, c, 1);
            px = x; py = yy;
        }
        u.circle(cx - 24, y - 3.4f, 3.4f, c, 1);
        if (over) { u.line(cx + 24, y - 3, cx + 24.5f, y - 9, 1.8f, c, 1); u.line(cx + 24, y - 3, cx + 19, y - 5.5f, 1.8f, c, 1); }
    }

    void cog(float cx, float cy, float r, int c) {
        for (int i = 0; i < 8; i++) { double t = i * Math.PI / 4; float a = (float) Math.cos(t), b = (float) Math.sin(t); u.line(cx + a * r * .6f, cy + b * r * .6f, cx + a * r * .92f, cy + b * r * .92f, r * .30f, c, 1); }
        u.ring(cx, cy, r * .74f, r * .36f, c, 1);
    }

    /** A rubber stamp struck slightly askew. */
    void struck(String t, float cx, float cy, float size, float turn, int c, float a) {
        u.track = size * 0.10f;
        float w = u.width(t, size, true) + size * 1.1f, h = size * 1.65f, co = (float) Math.cos(turn), si = (float) Math.sin(turn);
        float[] q = {-w / 2, -h / 2, w / 2, -h / 2, w / 2, h / 2, -w / 2, h / 2};
        for (int k = 0; k < 2; k++) for (int i = 0; i < 4; i++) {
            float m = k == 0 ? 1 : 0.93f, n = k == 0 ? 1 : 0.80f;
            int j = (i + 1) % 4;
            float ax = q[i * 2] * m, ay = q[i * 2 + 1] * n, bx = q[j * 2] * m, by = q[j * 2 + 1] * n;
            u.line(cx + ax * co - ay * si, cy + ax * si + ay * co, cx + bx * co - by * si, cy + bx * si + by * co, size * (k == 0 ? 0.13f : 0.05f), c, a);
        }
        u.spin(turn, cx, cy);
        u.text(t, cx, cy, size, 0.5f, c, a, true);
        u.spin(0, 0, 0);
        u.track = 0;
    }

    void tickMark(float cx, float cy, float s, int c) { u.line(cx - s * .5f, cy, cx - s * .1f, cy + s * .4f, s * .28f, c, 1); u.line(cx - s * .1f, cy + s * .4f, cx + s * .55f, cy - s * .45f, s * .28f, c, 1); }

    void lock(float cx, float cy, float s, int c) { u.ring(cx, cy - s * .3f, s * .34f, s * .15f, c, 1); u.rect(cx - s * .5f, cy - s * .2f, s, s * .75f, s * .14f, c, 1); }

    // ---- Stamps ------------------------------------------------------------------------------------------------

    /** Paper with toothed edges, a little over the size given. */
    void teeth(float x, float y, float w, float h, int c, float a) { float p = Math.max(2.2f, w / 13), o = p * 0.31f; u.teeth(x - o, y - o, w + 2 * o, h + 2 * o, p, c, a); }

    /** A finished move as a stamp: the pitch from above with the lines the player drew. */
    void stamp(float x, float y, float w, Island is, int number, float[][] path, boolean first, float grow) {
        float h = w * 1.26f, m = w * 0.07f, ix = x + m, iy = y + m, iw = w - 2 * m, ih = h - 2 * m;
        teeth(x + w * .02f, y + w * .03f, w, h, INK, 0.25f);
        teeth(x, y, w, h, PAPER, 1);
        u.rect(ix, iy, iw, ih, 0.5f, is.sheet, 1);
        float sky = ih * 0.25f;
        u.rect(ix, iy, iw, sky * 0.45f, 0.5f, Mix.of(is.tint, is.sheet, 0.55f), 1);
        for (int i = 0; i < 5; i++) u.rect(ix, iy + sky + (ih - sky) * i / 5, iw, (ih - sky) / 5 + 0.4f, 0, Mix.of(is.tint, is.sheet, i % 2 == 0 ? 0.36f : 0.28f), 1);
        // Engraved over: sky light at the horizon, grass in bands cut opposite ways.
        float lp = Math.max(0.9f, w * 0.016f);
        u.hatch(ix, iy, iw, sky, lp, 0.55f, 0.08f, is.ink, 0.45f);
        for (int i = 0; i < 5; i++) u.hatch(ix, iy + sky + (ih - sky) * i / 5, iw, (ih - sky) / 5, lp, i % 2 == 0 ? 0.10f : 0.34f, i % 2 == 0 ? 0.34f : 0.10f, is.ink, 0.40f);
        landmark(is.id, ix + iw * 0.72f, iy + sky, iw * 0.22f, is);
        u.rule(ix - lp * .4f, iy - lp * .4f, iw + lp * .8f, ih + lp * .8f, Math.max(0.5f, w * 0.008f), is.ink, 1);
        // The move fills the grass: goal at the top.
        float far = 18, side = 10;
        if (path != null) for (float[] p : path) for (int i = 0; i < p.length; i += 2) { far = Math.max(far, p[i + 1] + 2); side = Math.max(side, Math.abs(p[i]) + 2); }
        float gy = iy + sky + ih * 0.045f, k = Math.min((ih - sky - ih * 0.09f) / far, iw * 0.5f / side), cx = ix + iw / 2, lw = Math.max(0.5f, w * 0.008f);
        int ch = is.chalk;
        u.line(ix + 1, gy, ix + iw - 1, gy, lw, ch, 0.9f);
        clipLine(cx, gy, k, -20.16f, 0, -20.16f, 16.5f, lw, ch, iw / 2); clipLine(cx, gy, k, 20.16f, 0, 20.16f, 16.5f, lw, ch, iw / 2); clipLine(cx, gy, k, -20.16f, 16.5f, 20.16f, 16.5f, lw, ch, iw / 2);
        clipLine(cx, gy, k, -9.16f, 0, -9.16f, 5.5f, lw, ch, iw / 2); clipLine(cx, gy, k, 9.16f, 0, 9.16f, 5.5f, lw, ch, iw / 2); clipLine(cx, gy, k, -9.16f, 5.5f, 9.16f, 5.5f, lw, ch, iw / 2);
        float gw = Math.max(3.66f * k, w * 0.09f);
        u.rect(cx - gw, gy - w * .055f, gw * 2, w * .055f, 0.3f, 0xFFFFFF, 0.55f);
        u.line(cx - gw, gy, cx - gw, gy - w * .055f, lw * 1.6f, 0xFFFFFF, 1); u.line(cx + gw, gy, cx + gw, gy - w * .055f, lw * 1.6f, 0xFFFFFF, 1); u.line(cx - gw, gy - w * .055f, cx + gw, gy - w * .055f, lw * 1.6f, 0xFFFFFF, 1);
        if (path != null) {
            int total = 0, at = 0;
            for (float[] p : path) total += p.length / 2 - 1;
            for (int pass = 0; pass < 2; pass++) {
                at = 0;
                for (float[] p : path) {
                    for (int i = 0; i + 3 < p.length; i += 2, at++) {
                        if (at > total * grow) break;
                        u.line(cx + p[i] * k, gy + Math.max(0, p[i + 1]) * k, cx + p[i + 2] * k, gy + Math.max(0, p[i + 3]) * k, w * (pass == 0 ? 0.050f : 0.030f), pass == 0 ? is.ink : PAPER, 1);
                    }
                    if (pass == 1 && at <= total * grow + 1) { u.circle(cx + p[0] * k, gy + p[1] * k, w * 0.036f, is.ink, 1); u.circle(cx + p[0] * k, gy + p[1] * k, w * 0.024f, PAPER, 1); }
                }
            }
        }
        if (w > 50) {
            u.text(Integer.toString(number), ix + w * .05f, iy + w * .075f, w * 0.115f, 0, is.id == 7 || is.id == 2 ? PAPER : INK, 1, true);
            if (w > 110) u.text("FOOTBALL IN STYLE", ix + w * .05f, iy + w * .165f, w * 0.045f, 0, is.id == 7 || is.id == 2 ? PAPER : INK, 0.85f, true);
        }
        if (first) postmark(x + w * 0.80f, y + h * 0.86f, w * 0.20f, is.id == 7 ? 0xF6E3B8 : is.ink, 0.72f);
    }

    static final class Mix { static int of(int a, int b, float t) { int r = 0; for (int s = 16; s >= 0; s -= 8) r |= (int) ((a >> s & 255) * (1 - t) + (b >> s & 255) * t) << s; return r; } }

    private void clipLine(float cx, float gy, float k, float ax, float az, float bx, float bz, float w, int c, float half) {
        float l = half / k - 0.4f;
        if (Math.abs(ax) > l && Math.abs(bx) > l && ax * bx > 0) return;
        ax = Math.max(-l, Math.min(l, ax)); bx = Math.max(-l, Math.min(l, bx));
        u.line(cx + ax * k, gy + az * k, cx + bx * k, gy + bz * k, w, c, 0.9f);
    }

    /** Round cancel with wavy lines: the mark of a move finished without taking a touch back. */
    void postmark(float cx, float cy, float r, int c, float a) {
        u.ring(cx, cy, r, r * .10f, c, a);
        u.ring(cx, cy, r * .62f, r * .07f, c, a);
        for (int i = 0; i < 12; i++) { double t = i * Math.PI / 6; u.circle(cx + (float) Math.cos(t) * r * .79f, cy + (float) Math.sin(t) * r * .79f, r * .055f, c, a); }
        u.text("1st", cx, cy, r * .60f, 0.5f, c, a, true);
        for (int j = -1; j <= 1; j++) for (int i = 0; i < 6; i++) {
            float x0 = cx - r * 1.08f - i * r * .22f, x1 = x0 - r * .22f, y0 = cy + j * r * .42f + (float) Math.sin(i * 1.3) * r * .09f, y1 = cy + j * r * .42f + (float) Math.sin((i + 1) * 1.3) * r * .09f;
            u.line(x0, y0, x1, y1, r * .08f, c, a);
        }
    }

    /** A place in the album still waiting for its stamp. */
    void empty(float x, float y, float w, int number, boolean open, boolean next) {
        float h = w * 1.26f;
        int c = next ? RED : FAINT;
        u.rect(x, y, w, h, 0, SAND, next ? 1 : 0.6f);
        u.rule(x, y, w, h, next ? 1.6f : 0.8f, c, 1);
        u.rule(x + 2.6f, y + 2.6f, w - 5.2f, h - 5.2f, 0.5f, c, 0.8f);
        if (open) u.rosette(x + w / 2, y + h / 2, w * .24f, w * .42f, 12, 0, 0.35f, c, next ? 0.9f : 0.5f);
        if (open) u.text(Integer.toString(number), x + w / 2, y + h / 2, w * .34f, .5f, next ? RED : INK, next ? 1 : .55f, true);
        else lock(x + w / 2, y + h / 2, w * .24f, 0xB9A981);
    }

    /** A small silhouette for each island, standing on y. */
    void landmark(int id, float cx, float y, float s, Island is) {
        int c = Mix.of(is.ink, is.low, 0.15f), l = PAPER;
        switch (id) {
            case 0: u.poly(is.accent, 1, cx - s, y - s * .7f, cx, y - s * 1.45f, cx + s, y - s * .7f); u.rect(cx - s * .8f, y - s * .72f, s * 1.6f, s * .72f, 0, l, 1); u.rect(cx - s * .2f, y - s * .5f, s * .4f, s * .5f, 0, c, 1); break;
            case 1: u.rect(cx - s, y - s * 1.3f, s * .5f, s * 1.3f, 0, c, 1); u.rect(cx + s * .5f, y - s * 1.3f, s * .5f, s * 1.3f, 0, c, 1); u.rect(cx - s * 1.15f, y - s * 1.6f, s * 2.3f, s * .34f, 0, c, 1); break;
            case 2: u.poly(c, 1, cx - s * 1.8f, y, cx - s * .4f, y - s * 1.6f, cx + s * .4f, y - s * 1.6f, cx + s * 1.8f, y); u.poly(is.accent, 1, cx - s * .4f, y - s * 1.6f, cx + s * .4f, y - s * 1.6f, cx + s * .2f, y - s * .8f, cx - s * .1f, y - s * 1.1f); break;
            case 3: u.poly(l, 1, cx - s * .5f, y, cx - s * .3f, y - s * 1.3f, cx + s * .3f, y - s * 1.3f, cx + s * .5f, y); for (int i = 0; i < 4; i++) { double t = .5 + i * Math.PI / 2; u.line(cx, y - s * 1.25f, cx + (float) Math.cos(t) * s, y - s * 1.25f + (float) Math.sin(t) * s, s * .2f, is.accent, 1); } break;
            case 4: for (int i = 0; i < 5; i++) { float q = cx + (i - 2) * s * .42f, h = s * (1.1f + .35f * ((i * 3) % 4) / 3f); u.line(q, y, q + s * .08f, y - h, s * .07f, c, 1); u.line(q + s * .07f, y - h * .8f, q + s * .08f, y - h, s * .22f, 0x7B4F35, 1); } break;
            case 5: u.poly(l, 1, cx - s * 1.2f, y, cx - s * 1.1f, y - s * .7f, cx - s * .6f, y - s * 1.2f, cx, y - s * 1.35f, cx + s * .6f, y - s * 1.2f, cx + s * 1.1f, y - s * .7f, cx + s * 1.2f, y); for (int i = -2; i <= 2; i++) u.line(cx, y, cx + i * s * .5f, y - s * (1.3f - Math.abs(i) * .2f), s * .07f, is.sea, 1); break;
            case 6: u.poly(0xA9BFDC, 1, cx - s * 1.7f, y, cx, y - s * 1.8f, cx + s * 1.7f, y); u.poly(0xFFFFFF, 1, cx - s * .66f, y - s * 1.1f, cx, y - s * 1.8f, cx + s * .66f, y - s * 1.1f); break;
            case 8: u.line(cx - s * .95f, y, cx - s * .8f, y - s * .9f, s * .42f, 0xA9502F, 1); u.line(cx + s * .95f, y, cx + s * .8f, y - s * .9f, s * .42f, 0xA9502F, 1); for (int i = 0; i < 8; i++) { double t = Math.PI * i / 8, e = Math.PI * (i + 1) / 8; u.line(cx + (float) Math.cos(t) * s * .8f, y - s * .85f - (float) Math.sin(t) * s * .75f, cx + (float) Math.cos(e) * s * .8f, y - s * .85f - (float) Math.sin(e) * s * .75f, s * .42f, 0xA9502F, 1); } break;
            case 9: u.line(cx, y, cx + s * .1f, y - s * .9f, s * .2f, c, 1); u.circle(cx - s * .6f, y - s * 1.15f, s * .5f, 0xF4A9C4, 1); u.circle(cx + s * .65f, y - s * 1.1f, s * .48f, 0xF4A9C4, 1); u.circle(cx, y - s * 1.5f, s * .62f, 0xF9C6D8, 1); u.circle(cx + s * .05f, y - s * 1.05f, s * .45f, 0xF9C6D8, 1); break;
            case 10: u.poly(0x8A5340, 1, cx - s * .5f, y, cx - s * .24f, y - s * 1.6f, cx + s * .24f, y - s * 1.6f, cx + s * .5f, y); u.poly(0x4E8A52, 1, cx - s * 1.1f, y - s * 1.3f, cx, y - s * 2.3f, cx + s * 1.1f, y - s * 1.3f); u.rect(cx - s * .9f, y - s * .62f, s * 1.8f, s * .12f, 0, c, 1); u.rect(cx + s * .1f, y - s * 1.05f, s * .7f, s * .45f, 0, GOLD, 1); u.poly(is.accent, 1, cx, y - s * 1.02f, cx + s * .45f, y - s * 1.35f, cx + s * .9f, y - s * 1.02f); break;
            case 11: u.line(cx, y - s * 0.86f, cx - s * .6f, y, s * .12f, c, 1); u.line(cx, y - s * 0.86f, cx + s * .6f, y, s * .12f, c, 1); u.ring(cx, y - s * 0.86f, s * .74f, s * .13f, is.accent, 1); for (int i = 0; i < 4; i++) { double t = i * Math.PI / 4 + .2; u.line(cx - (float) Math.cos(t) * s * .70f, y - s * 0.86f - (float) Math.sin(t) * s * .70f, cx + (float) Math.cos(t) * s * .70f, y - s * 0.86f + (float) Math.sin(t) * s * .70f, s * .05f, l, 1); } for (int i = 0; i < 8; i++) { double t = i * Math.PI / 4 + .2; u.circle(cx + (float) Math.cos(t) * s * .74f, y - s * 0.86f + (float) Math.sin(t) * s * .74f, s * .15f, i % 2 == 0 ? GOLD : RED, 1); } break;
            default: for (int i = 0; i < 4; i++) u.poly(i % 2 == 0 ? l : RED, 1, cx - s * (.42f - i * .05f), y - i * s * .42f, cx - s * (.37f - i * .05f), y - (i + 1) * s * .42f, cx + s * (.37f - i * .05f), y - (i + 1) * s * .42f, cx + s * (.42f - i * .05f), y - i * s * .42f); u.rect(cx - s * .16f, y - s * 2.0f, s * .32f, s * .32f, 0, GOLD, 1); u.poly(RED, 1, cx - s * .3f, y - s * 2, cx, y - s * 2.35f, cx + s * .3f, y - s * 2);
        }
    }

    // ---- Things to wear ----------------------------------------------------------------------------------------

    void shirt(float cx, float cy, float s, Gear.Kit k, float a) {
        float l = cx - s * .40f, t = cy - s * .5f, w = s * .8f, h = s;
        u.poly(k.shirt, a, l + w * .12f, t, l - s * .20f, t + s * .26f, l - s * .04f, t + s * .44f, l + w * .16f, t + s * .28f);
        u.poly(k.shirt, a, l + w * .88f, t, l + w + s * .20f, t + s * .26f, l + w + s * .04f, t + s * .44f, l + w * .84f, t + s * .28f);
        u.rect(l, t, w, h, s * .05f, k.shirt, a);
        int c = k.second;
        switch (k.pattern) {
            case Look.HOOPS: for (int i = 0; i < 3; i++) u.rect(l, t + h * (.22f + i * .27f), w, h * .13f, 0, c, a); break;
            case Look.STRIPES: for (int i = 0; i < 3; i++) u.rect(l + w * (.12f + i * .31f), t, w * .14f, h, 0, c, a); break;
            case Look.SASH: u.poly(c, a, l, t + h * .70f, l, t + h * .92f, l + w, t + h * .22f, l + w, t); break;
            case Look.HALVES: u.rect(l + w / 2, t, w / 2, h, 0, c, a); break;
            case Look.BAND: u.rect(l, t + h * .32f, w, h * .18f, 0, c, a); break;
            case Look.CHECK: for (int i = 0; i < 4; i++) for (int j = 0; j < 5; j++) if ((i + j) % 2 == 0) u.rect(l + w * i / 4, t + h * j / 5, w / 4, h / 5, 0, c, a); break;
            case Look.AIRMAIL: for (int i = 0; i < 5; i++) u.poly(i % 2 == 0 ? c : k.shorts, a, l + w * (i * .2f + .05f), t + h * .55f, l + w * (i * .2f + .15f), t + h * .55f, l + w * (i * .2f + .11f), t + h * .33f, l + w * (i * .2f + .01f), t + h * .33f); break;
            case Look.PINS: for (int i = 0; i < 5; i++) u.rect(l + w * (.10f + i * .19f), t, w * .035f, h, 0, c, a); break;
            default:
        }
        u.circle(cx, t, s * .13f, c, a);
        u.circle(cx, t - s * .03f, s * .085f, PAPER, a);
    }

    void boot(float cx, float cy, float s, int c, float a) {
        u.poly(c, a, cx - s * .42f, cy - s * .38f, cx - s * .08f, cy - s * .38f, cx + s * .06f, cy - s * .06f, cx + s * .48f, cy + s * .06f, cx + s * .52f, cy + s * .22f, cx - s * .46f, cy + s * .22f);
        u.rect(cx - s * .47f, cy + s * .20f, s, s * .09f, 1, INK, a);
        for (int i = 0; i < 4; i++) u.rect(cx - s * (.40f - i * .24f), cy + s * .28f, s * .10f, s * .09f, 1, INK, a);
        for (int i = 0; i < 3; i++) u.line(cx - s * (.02f - i * .11f), cy - s * (.22f - i * .10f), cx + s * (.10f + i * .11f), cy - s * (.26f - i * .10f), s * .05f, PAPER, a);
    }

    void ball(float cx, float cy, float s, Gear.Ball b, float a) {
        float r = s * .42f;
        u.circle(cx, cy, r + 1.2f, INK, a);
        if (b.kind == 0) { football(cx, cy, r, b.base, b.mark, 0); return; }
        u.circle(cx, cy, r, b.kind == 3 ? b.mark : b.base, a);
        if (b.kind == 1) u.rect(cx - r * .95f, cy - r * .28f, r * 1.9f, r * .56f, 1, b.mark, a);
        else if (b.kind == 2) for (int i = 0; i < 3; i++) { double t = i * 2 * Math.PI / 3, e = t + Math.PI / 3, m = (t + e) / 2; u.poly(b.mark, a, cx, cy, cx + (float) Math.cos(t) * r * .97f, cy + (float) Math.sin(t) * r * .97f, cx + (float) Math.cos(m) * r * .97f, cy + (float) Math.sin(m) * r * .97f, cx + (float) Math.cos(e) * r * .97f, cy + (float) Math.sin(e) * r * .97f); }
        else if (b.kind == 3) for (int i = 0; i < 6; i++) { double t = i * Math.PI / 3; u.circle(cx + (i == 0 ? 0 : (float) Math.cos(t) * r * .62f), cy + (i == 0 ? 0 : (float) Math.sin(t) * r * .62f), r * .27f, b.base, a); }
        else if (b.kind == 4) { u.rect(cx - r * .14f, cy - r * .97f, r * .28f, r * 1.94f, 1, b.mark, a); u.rect(cx - r * .97f, cy - r * .14f, r * 1.94f, r * .28f, 1, b.mark, a); }
        else { float[] p = new float[26]; for (int i = 0; i < 13; i++) { double t = Math.PI + Math.PI * i / 12; p[i * 2] = cx + (float) Math.cos(t) * r; p[i * 2 + 1] = cy + (float) Math.sin(t) * r; } u.poly(b.mark, a, p); }
    }

    void ribbon(float cx, float cy, float s, Gear.Ribbon r, float a) {
        float px = 0, py = 0;
        for (int pass = 0; pass < 2; pass++) for (int i = 0; i <= 18; i++) {
            float t = i / 18f, x = cx - s * .5f + s * t, y = cy + s * .22f * (float) Math.sin(t * 5.2 + 0.6);
            boolean m = r.style == 2 || r.style == 3 ? i % 2 == 0 : r.style == 4 ? i < 10 : false;
            if (i > 0) u.line(px, py, x, y, s * (pass == 0 ? .24f : .17f) * (r.style == 0 ? .75f : 1), pass == 0 ? INK : m ? r.style == 4 && i < 5 ? r.b : r.a : r.style == 4 ? r.b : r.base, a);
            if (i > 0 && pass == 1 && (r.style == 1 || r.style == 5)) u.line(px, py, x, y, s * .05f, r.a, a);
            px = x; py = y;
        }
    }
}
