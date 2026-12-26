package wax.gfx;

import wax.sim.Boat;
import wax.sim.U;

/** The one who sails: sits up to windward, leans out when the boat heels, ducks across under the boom, steers with an oar. */
final class Sailor {
    private Sailor() { }

    private static final float[] a = new float[3], b = new float[3], c = new float[3];

    /** The joint between two bones of length l1 and l2 from p to q, bent towards the hint. */
    private static void bend(float[] p, float[] q, float l1, float l2, float hf, float hr, float hu, float[] out) {
        float df = q[0] - p[0], dr = q[1] - p[1], du = q[2] - p[2], d = U.sqrt(df * df + dr * dr + du * du);
        float m = Math.min(d, (l1 + l2) * 0.995f);
        if (d > m) {
            // Too far: the hand or foot stops where the limb ends.
            q[0] = p[0] + df * m / d;
            q[1] = p[1] + dr * m / d;
            q[2] = p[2] + du * m / d;
            d = m;
            df = q[0] - p[0];
            dr = q[1] - p[1];
            du = q[2] - p[2];
        }
        float k = (l1 * l1 - l2 * l2 + d * d) / (2 * d), h = U.sqrt(Math.max(0, l1 * l1 - k * k));
        float dot = (hf * df + hr * dr + hu * du) / (d * d);
        hf -= dot * df;
        hr -= dot * dr;
        hu -= dot * du;
        float n = h / Math.max(1e-5f, U.sqrt(hf * hf + hr * hr + hu * hu));
        out[0] = p[0] + df * k / d + hf * n;
        out[1] = p[1] + dr * k / d + hr * n;
        out[2] = p[2] + du * k / d + hu * n;
    }

    private static void set(float[] p, float f, float r, float u) {
        p[0] = f;
        p[1] = r;
        p[2] = u;
    }

    static void add(Boats w, Boat boat, Boats.Look l, Livery v) {
        Ink ink = w.ink();
        boolean fine = w.fine();
        float base = w.base() + 10, side = l.side, s = Math.signum(side == 0 ? 1 : side), q = U.abs(side);
        // At racing distance the body is one area, so that wax lines do not swallow it.
        float skinArea = fine ? base : base, shirtArea = fine ? base + 1 : base, legArea = fine ? base + 2 : base;
        float t = l.wave, out = l.lean * q;
        float hipR = side * (0.44f + 0.62f * out), hipU = 0.86f - 0.06f * out - 0.10f * l.crouch, hipF = -1.42f;
        // Leaning out over the water, or folding down to pass under the boom.
        float lean = s * (0.10f + 0.62f * out) * q, fold = 0.75f * l.crouch, breath = 0.012f * U.sin(t * 1.9f + l.seed);
        float up = 0.60f * U.cos(lean) * (1 - 0.42f * fold), chestF = hipF + 0.05f + 0.30f * fold + 0.03f * U.sin(t * 0.8f + l.seed);
        float chestR = hipR + U.sin(lean) * 0.60f, chestU = hipU + up + breath + 0.10f * U.sat(l.cheer * 1.5f) * U.abs(U.sin(t * 4.5f + l.seed));

        // Legs: feet planted in the hull while the body moves above them.
        for (int k = 0; k < 2; k++) {
            float footF = hipF + 0.62f + (k == 0 ? -0.10f : 0.20f), footR = side * (k == 0 ? 0.02f : 0.12f) - 0.05f * s * (1 - q);
            set(a, hipF + (k == 0 ? -0.07f : 0.10f), hipR - s * 0.02f, hipU);
            set(b, footF, footR, 0.50f);
            bend(a, b, 0.46f, 0.47f, 0.25f, -s * 0.1f, 1f, c);
            ink.dye(v.shirt2).area(legArea);
            w.start();
            w.via(a[0], a[1], a[2], 0.115f);
            w.via(U.mix(a[0], c[0], 0.5f), U.mix(a[1], c[1], 0.5f), U.mix(a[2], c[2], 0.5f) + 0.01f, 0.108f);
            w.via(c[0], c[1], c[2], 0.082f);
            w.limb(fine ? 9 : 6, 1, 1);
            ink.dye(v.skin).area(skinArea);
            w.start();
            w.via(c[0], c[1], c[2], 0.072f);
            w.via(U.mix(c[0], b[0], 0.35f) - 0.015f, U.mix(c[1], b[1], 0.35f), U.mix(c[2], b[2], 0.35f), 0.070f);
            w.via(b[0], b[1], b[2] + 0.05f, 0.042f);
            w.limb(fine ? 9 : 6, 1, 1);
            if (fine) w.ball(b[0] + 0.08f, b[1], b[2] + 0.02f, 0.15f, 0.058f, 0.045f, 0, 10);
        }

        ink.dye(v.shirt2).area(legArea);
        w.ball(hipF + 0.04f, hipR - s * 0.02f, hipU - 0.03f, 0.21f, 0.19f, 0.15f, 0, fine ? 12 : 8);
        // Body: hips, waist, chest and shoulders in a patterned shirt.
        ink.dye(v.shirt).with(v.shirtPattern, v.shirt2).area(shirtArea);
        w.start();
        float br = chestR - hipR, bf = chestF - hipF, bu = chestU - hipU;
        w.via(hipF, hipR, hipU + 0.02f, 0.165f);
        w.via(hipF + bf * 0.18f, hipR + br * 0.18f, hipU + bu * 0.18f, 0.175f);
        w.via(hipF + bf * 0.45f, hipR + br * 0.42f, hipU + bu * 0.45f, 0.152f);
        w.via(hipF + bf * 0.80f, hipR + br * 0.80f, hipU + bu * 0.80f, 0.188f);
        w.via(chestF, chestR, chestU, 0.165f);
        w.via(chestF + bf * 0.1f, chestR + br * 0.10f, chestU + bu * 0.12f, 0.075f);
        w.cast(fine ? 12 : 7, 0.9f, 1);

        // Head: turned to the bow, the sail or a neighbour.
        float big = fine ? BIG : 1, headF = chestF + 0.05f + 0.10f * fold, headR = chestR + br * 0.20f, headU = chestU + (fine ? 0.33f : 0.30f);
        float turn = U.mix(-s * 0.25f * q + l.look * 0.75f - l.reach * 0.35f, l.to, l.meet);
        ink.dye(v.skin).area(skinArea);
        w.start();
        w.via(chestF, chestR, chestU + 0.02f, 0.062f);
        w.via(headF - 0.01f, headR, headU - 0.08f, 0.058f);
        w.limb(6, 1, 1);
        w.ball(headF, headR, headU, 0.128f * big, 0.112f * big, 0.145f * big, turn, fine ? 14 : 8);
        float cf = U.cos(turn), sf = U.sin(turn);
        if (fine) face(w, ink, l, v, headF, headR, headU, turn, cf, sf, base);
        hat(w, ink, v, headF, headR, headU, turn, cf, sf, base, fine, t, l);

        // The steering oar: its blade follows the turn asked of the boat.
        float handF = -2.02f, handR = side * 0.30f - l.reach * 0.30f, handU = 1.02f + 0.10f * out;
        ink.dye(0.05f, 0.75f, 0.12f).with(20, 0.6f, 1, 0.4f).area(w.base() + 5);
        float bladeR = l.reach * 0.62f;
        w.start();
        w.via(handF + 0.25f, handR * 1.1f, handU + 0.06f, 0.028f);
        w.via(-2.95f, 0.05f * s, 0.92f, 0.034f);
        w.via(-4.05f, bladeR * 0.75f, 0.02f, 0.034f);
        w.via(-4.25f, bladeR * 0.85f, -0.10f, 0.12f);
        w.via(-4.65f, bladeR, -0.32f, 0.10f);
        w.limb(6, 0.5f, 0.3f);

        // Arms: the aft hand on the oar, the forward one on the sheet; both go up for a win.
        float glad = U.sat(l.cheer * 1.5f), pump = 0.15f * U.sin(t * 9 + l.seed);
        for (int k = 0; k < 2; k++) {
            float shF = chestF + (k == 0 ? -0.15f : 0.15f), shR = chestR - s * 0.02f, shU = chestU - 0.04f;
            set(a, shF, shR, shU);
            if (k == 0) set(b, handF, handR, handU);
            else set(b, U.mix(chestF + 0.42f, w.sheetF, 0.12f), U.mix(chestR - s * 0.26f, w.sheetR, 0.10f), chestU - 0.20f + 0.03f * U.sin(t * 2.3f + l.seed) + 0.10f * l.crouch);
            if (glad > 0 && k == 1) set(b, U.mix(b[0], shF + 0.50f, glad), U.mix(b[1], shR - s * 0.12f, glad), U.mix(b[2], shU + 0.30f + pump, glad));
            bend(a, b, 0.31f, 0.30f, k == 0 ? -0.15f : 0.1f, s * 0.55f, -0.8f, c);
            ink.dye(v.shirt).with(v.shirtPattern, v.shirt2).area(shirtArea);
            w.start();
            w.via(a[0], a[1], a[2], 0.088f);
            w.via(U.mix(a[0], c[0], 0.6f), U.mix(a[1], c[1], 0.6f), U.mix(a[2], c[2], 0.6f), 0.080f);
            w.limb(fine ? 8 : 5, 0.9f, 0.5f);
            ink.dye(v.skin).area(skinArea);
            w.start();
            w.via(U.mix(a[0], c[0], 0.55f), U.mix(a[1], c[1], 0.55f), U.mix(a[2], c[2], 0.55f), 0.060f);
            w.via(c[0], c[1], c[2], 0.056f);
            w.via(U.mix(c[0], b[0], 0.4f), U.mix(c[1], b[1], 0.4f), U.mix(c[2], b[2], 0.4f), 0.056f);
            w.via(b[0], b[1], b[2], 0.040f);
            w.limb(fine ? 8 : 5, 1, 1);
            hand(w, b, c, fine);
            if (k == 1 && glad < 0.5f) {
                // The sheet runs from the hand to the boom.
                ink.dye(0.05f, 0.30f, 0.05f).area(w.base() + 5);
                w.start();
                w.via(b[0], b[1], b[2], 0.016f);
                w.via(U.mix(b[0], w.sheetF, 0.5f), U.mix(b[1], w.sheetR, 0.5f), U.mix(b[2], w.sheetU, 0.5f) - 0.10f * (0.3f + boat.shake), 0.016f);
                w.via(w.sheetF, w.sheetR, w.sheetU, 0.016f);
                w.limb(4, 1, 1);
            }
        }
    }

    /** A closed hand: palm, curled fingers and a thumb over them. */
    private static void hand(Boats w, float[] p, float[] elbow, boolean fine) {
        if (!fine) {
            w.ball(p[0], p[1], p[2], 0.055f, 0.050f, 0.050f, 0, 6);
            return;
        }
        float df = p[0] - elbow[0], dr = p[1] - elbow[1], du = p[2] - elbow[2], n = 1 / Math.max(1e-5f, U.sqrt(df * df + dr * dr + du * du));
        df *= n;
        dr *= n;
        du *= n;
        w.ball(p[0] + df * 0.03f, p[1] + dr * 0.03f, p[2] + du * 0.03f, 0.048f, 0.040f, 0.044f, 0, 8);
        for (int i = 0; i < 4; i++) {
            float o = (i - 1.5f) * 0.024f;
            w.start();
            w.via(p[0] + df * 0.055f + o * dr, p[1] + dr * 0.055f - o * df, p[2] + du * 0.055f + 0.018f, 0.0135f);
            w.via(p[0] + df * 0.088f + o * dr, p[1] + dr * 0.088f - o * df, p[2] + du * 0.088f, 0.013f);
            w.via(p[0] + df * 0.072f + o * dr, p[1] + dr * 0.072f - o * df, p[2] + du * 0.072f - 0.032f, 0.011f);
            w.limb(5, 1, 1);
        }
        w.start();
        w.via(p[0] + df * 0.01f + 0.040f, p[1] + dr * 0.01f, p[2] + 0.018f, 0.014f);
        w.via(p[0] + df * 0.05f + 0.044f, p[1] + dr * 0.05f, p[2] + 0.004f, 0.012f);
        w.limb(5, 1, 1);
    }

    /** Few marks, all inside the one area of the skin, so that no wax line breaks up so small a face. */
    private static void face(Boats w, Ink ink, Boats.Look l, Livery v, float f, float r, float u, float turn, float cf, float sf, float base) {
        for (int s = -1; s <= 1; s += 2) w.ball(f + BIG * (-0.005f * cf - s * 0.108f * sf), r + BIG * (-0.005f * sf + s * 0.108f * cf), u - 0.01f, 0.03f, 0.018f, 0.042f, turn, 6);
        w.start();
        at(w, f, r, u, cf, sf, 0.112f, 0, 0.010f, 0.012f);
        at(w, f, r, u, cf, sf, 0.142f, 0, -0.018f, 0.021f);
        at(w, f, r, u, cf, sf, 0.116f, 0, -0.030f, 0.014f);
        w.limb(6, 1, 1);
        ink.dye(1.35f, 1.4f, 1.3f);
        boolean shut = l.blink < 0 || l.cheer > 0.4f;
        for (int s = -1; s <= 1; s += 2) {
            // Eyes are two dark drops; shut or laughing, two small arches.
            float x = 0.112f, y = s * 0.048f;
            if (!shut) w.ball(f + BIG * (x * cf - y * sf), r + BIG * (x * sf + y * cf), u + 0.016f, 0.020f, 0.021f, 0.030f, turn, 8);
            else {
                w.start();
                at(w, f, r, u, cf, sf, 0.112f, s * 0.026f, 0.006f, 0.008f);
                at(w, f, r, u, cf, sf, 0.114f, s * 0.048f, 0.022f, 0.009f);
                at(w, f, r, u, cf, sf, 0.098f, s * 0.068f, 0.006f, 0.008f);
                w.limb(5, 1, 1);
            }
        }
        // A smile, open in a cheer.
        float open = U.sat(l.cheer);
        ink.dye(0.02f, 0.04f, 0.06f);
        w.start();
        at(w, f, r, u, cf, sf, 0.098f, -0.044f, -0.050f - 0.024f * l.glum, 0.007f);
        at(w, f, r, u, cf, sf, 0.112f, -0.018f, -0.068f + 0.012f * l.glum - 0.008f * open, 0.009f + 0.012f * open);
        at(w, f, r, u, cf, sf, 0.112f, 0.018f, -0.068f + 0.012f * l.glum - 0.008f * open, 0.009f + 0.012f * open);
        at(w, f, r, u, cf, sf, 0.098f, 0.044f, -0.050f - 0.024f * l.glum, 0.007f);
        w.limb(6, 1, 1);
        // Hair at the nape.
        ink.dye(v.hair).area(base + 4);
        w.ball(f - BIG * 0.045f * cf, r - BIG * 0.045f * sf, u + 0.02f, BIG * 0.105f, BIG * 0.112f, BIG * 0.120f, turn, 12);
    }

    /** Seen close the head is drawn a third larger than life, as a cloth painter would. */
    private static final float BIG = 1.34f;

    private static void at(Boats w, float f, float r, float u, float cf, float sf, float x, float y, float z, float radius) {
        w.via(f + BIG * (x * cf - y * sf), r + BIG * (x * sf + y * cf), u + BIG * z, BIG * radius);
    }

    private static void hat(Boats w, Ink ink, Livery v, float f, float r, float u, float turn, float cf, float sf, float base, boolean fine, float t, Boats.Look l) {
        // Pushed back from the face when the head turns to whoever looks on.
        float area = base + 5, back = fine ? 0.45f + 0.55f * l.meet : 0;
        int cols = fine ? 25 : 13;
        // At racing distance the hat is drawn a little large: it is how a sailor is seen from above.
        float g = fine ? BIG : 1.18f;
        float[][] cut = v.hatShape == 0 ? new float[][]{{0, 0.24f}, {0.10f, 0.185f}, {0.22f, 0.110f}, {0.345f, 0.030f}, {0.350f, 0.018f}, {0.12f, 0.085f}}
            : v.hatShape == 1 ? new float[][]{{0, 0.190f}, {0.08f, 0.185f}, {0.125f, 0.140f}, {0.140f, 0.062f}, {0.30f, 0.035f}, {0.375f, 0.052f}, {0.375f, 0.040f}, {0.13f, 0.045f}}
            : v.hatShape == 2 ? new float[][]{{0, 0.170f}, {0.07f, 0.160f}, {0.120f, 0.110f}, {0.138f, 0.055f}, {0.128f, 0.020f}}
            : new float[][]{{0, 0.150f}, {0.07f, 0.145f}, {0.115f, 0.105f}, {0.128f, 0.045f}};
        ink.dye(v.hat).with(v.hatShape == 2 ? 5 : v.hatShape == 3 ? -1 : 21, v.hatShape == 2 ? Livery.NIGHT : Livery.BROWN).area(area);
        for (int j = 0; j < cut.length; j++) for (int i = 0; i < cols; i++) {
            float w0 = 2 * U.PI * i / (cols - 1), a = cut[j][0] * g, x = U.cos(w0) * a - 0.012f - back * 0.055f, y = U.sin(w0) * a;
            w.point(j * cols + i, f + x * cf - y * sf, r + x * sf + y * cf, u + cut[j][1] * g * (1 - 0.15f * back) + (fine ? 0.045f : 0.02f) + x * (0.74f * back - 0.10f), i / (cols - 1f), j / (cut.length - 1f));
        }
        w.sheet(cols, cut.length, v.hatShape < 2);
        if (v.hatShape == 2) {
            // The knot's two ends stream behind.
            for (int s = -1; s <= 1; s += 2) {
                w.start();
                at(w, f, r, u, cf, sf, -0.13f, 0, 0.08f, 0.026f);
                at(w, f, r, u, cf, sf, -0.22f, s * 0.05f + 0.02f * U.sin(t * 8 + s), 0.09f, 0.030f);
                at(w, f, r, u, cf, sf, -0.33f, s * 0.08f + 0.05f * U.sin(t * 8 + 1 + s), 0.05f, 0.012f);
                w.limb(5, 1, 1);
            }
        } else if (v.hatShape == 3) {
            ink.dye(Livery.LEAF).area(area + 1);
            for (int i = 0; i < 11; i++) {
                float a = 2 * U.PI * i / 11, x = U.cos(a), y = U.sin(a);
                w.start();
                at(w, f, r, u, cf, sf, x * 0.125f, y * 0.125f, 0.060f, 0.022f);
                at(w, f, r, u, cf, sf, x * 0.165f, y * 0.165f, 0.120f, 0.034f);
                at(w, f, r, u, cf, sf, x * 0.200f, y * 0.200f, 0.190f, 0.006f);
                w.limb(5, 1, 1);
            }
        }
    }
}
