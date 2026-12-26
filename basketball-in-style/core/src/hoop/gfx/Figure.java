package hoop.gfx;

import hoop.M;

import static hoop.gfx.Clip.*;

/** Draws a player from pieces of cut paper laid along the bones of a pose. */
public final class Figure {
    /** A long piece: stations along a bone with how far the paper reaches to the front and to the back of it. */
    static final class Strip {
        final float[][] s;
        final Cut c;

        /** Each station: part of the bone, metres beyond, reach to the front, reach to the back. */
        Strip(float[]... s) {
            this.s = s;
            int n = s.length;
            int[] t = new int[(n - 1) * 6];
            for (int i = 0, k = 0; i < n - 1; i++) {
                int a = i, b = i + 1, d = 2 * n - 1 - i, e = d - 1;
                t[k++] = a; t[k++] = b; t[k++] = d;
                t[k++] = b; t[k++] = e; t[k++] = d;
            }
            c = new Cut(new float[n * 2], new float[n * 2], new int[]{n * 2}, t);
        }
    }

    private static float[] at(float v, float cap, float f, float b) { return new float[]{v, cap, f, b}; }

    private static final Strip THIGH = new Strip(at(0, -.06f, .03f, .03f), at(0, 0, .085f, .09f), at(.35f, 0, .088f, .092f), at(.75f, 0, .070f, .068f), at(1, 0, .064f, .056f), at(1, .05f, .045f, .035f));
    private static final Strip SHIN = new Strip(at(0, -.055f, .035f, .03f), at(0, 0, .062f, .054f), at(.28f, 0, .046f, .082f), at(.6f, 0, .037f, .055f), at(1, 0, .034f, .036f), at(1, .03f, .03f, .03f));
    private static final Strip SOCK = new Strip(at(.62f, 0, .046f, .062f), at(.68f, 0, .047f, .060f), at(1, 0, .044f, .046f), at(1, .05f, .04f, .04f));
    private static final Strip LOWSOCK = new Strip(at(.84f, 0, .043f, .048f), at(1, 0, .043f, .045f), at(1, .05f, .04f, .04f));
    private static final Strip UPPER = new Strip(at(0, -.06f, .03f, .03f), at(0, -.02f, .060f, .060f), at(.3f, 0, .064f, .058f), at(.7f, 0, .050f, .048f), at(1, 0, .043f, .045f), at(1, .035f, .03f, .03f));
    private static final Strip FORE = new Strip(at(0, -.035f, .03f, .03f), at(0, 0, .046f, .046f), at(.3f, 0, .050f, .048f), at(.8f, 0, .033f, .032f), at(1, .01f, .031f, .031f));
    private static final Strip SLEEVE = new Strip(at(0, -.04f, .032f, .032f), at(0, 0, .052f, .052f), at(.3f, 0, .055f, .053f), at(.86f, 0, .038f, .038f));
    private static final Strip WRIST = new Strip(at(.74f, 0, .042f, .042f), at(.97f, 0, .040f, .040f));
    private static final Strip LEGCLOTH = new Strip(at(0, -.09f, .075f, .085f), at(0, 0, .125f, .135f), at(.4f, 0, .135f, .140f), at(.80f, 0, .145f, .148f), at(.86f, 0, .143f, .146f));
    private static final Strip HEM = new Strip(at(.745f, 0, .146f, .149f), at(.80f, 0, .146f, .149f), at(.865f, 0, .144f, .147f));
    private static final Strip NECKPIECE = new Strip(at(0, -.08f, .062f, .062f), at(.1f, 0, .055f, .055f), at(.45f, 0, .052f, .052f), at(.6f, 0, .05f, .05f));
    /** Along the foot, seen from its side: heel to toe, up and down. */
    private static final Cut SHOE = Cut.curve(3, -.085f, .055f, -.078f, .10f, .035f, .105f, .07f, .055f, .19f, .025f, .245f, -.02f, .235f, -.05f, .0f, -.05f, -.095f, -.048f, -.10f, .0f);
    private static final Cut SOLE = Cut.of(-.10f, -.025f, .245f, -.027f, .238f, -.058f, .10f, -.056f, .02f, -.060f, -.095f, -.058f);
    private static final Cut FRONT = Cut.curve(3, -.05f, .10f, .05f, .10f, .062f, .02f, .066f, -.045f, 0f, -.056f, -.066f, -.045f, -.062f, .02f);
    private static final Cut HAND = Cut.curve(2, -.038f, 0, .036f, 0, .052f, .055f, .100f, .085f, .088f, .115f, .048f, .105f, .062f, .20f, .036f, .222f, .018f, .16f, .004f, .235f, -.020f, .230f, -.022f, .16f, -.045f, .205f, -.064f, .185f, -.050f, .09f);
    private static final Cut FIST = Cut.curve(3, -.04f, 0, .04f, 0, .062f, .05f, .052f, .115f, .0f, .13f, -.052f, .11f, -.06f, .05f);
    private static final Cut EYE = Cut.round(9, 1, 1, .2f, 3), FACE = Cut.curve(3, 0, 1.02f, -.72f, .82f, -.98f, .2f, -.86f, -.42f, -.48f, -.93f, 0, -1.10f, .48f, -.93f, .86f, -.42f, .98f, .2f, .72f, .82f);
    private static final Cut NOSEPIECE = Cut.of(-.10f, .55f, .10f, .55f, .34f, -.42f, .10f, -.62f, -.12f, -.60f, -.30f, -.40f), EAR = Cut.curve(3, -.7f, .8f, .5f, 1, .9f, .1f, .3f, -1, -.6f, -.8f);

    private final Paper p;
    private Eye e;
    /** Screen places and distances of the joints. */
    private final float[] X = new float[JOINTS], Y = new float[JOINTS], D = new float[JOINTS];
    private float[] w;
    private float size;
    private Look look;
    private int mark = 1;
    private float dark;
    private final float[] depth = new float[16];
    private final int[] order = new int[16];
    /** Where the hands ended up on the screen, for what they hold. */
    public final float[] hand = new float[4];

    public Figure(Paper p) { this.p = p; }

    /** What a face shows: how far the lids are open, brows up or down, and the mouth from sulking -1 to a grin 1, and how far it is open. */
    public static final class Mood {
        public float lid = 1, brow, mouth, open;
        /** Which way the eyes look, against the head. */
        public float look;
    }

    /** The figure's shadow on the floor, for light falling along (lx, lz) metres for each metre of height. */
    public void shadow(Eye e, float[] world, Look l, float lx, float lz) {
        float wide = l.wide * l.tall;
        bone(e, world, LHI, LKN, .13f * wide, lx, lz);
        bone(e, world, RHI, RKN, .13f * wide, lx, lz);
        bone(e, world, LKN, LAN, .06f, lx, lz);
        bone(e, world, RKN, RAN, .06f, lx, lz);
        bone(e, world, LAN, LTO, .06f, lx, lz);
        bone(e, world, RAN, RTO, .06f, lx, lz);
        bone(e, world, HIP, CHEST, .19f * wide, lx, lz);
        bone(e, world, CHEST, NECK, .21f * wide, lx, lz);
        bone(e, world, NECK, HEAD, .13f, lx, lz);
        bone(e, world, LSH, LEL, .055f, lx, lz);
        bone(e, world, RSH, REL, .055f, lx, lz);
        bone(e, world, LEL, LWR, .045f, lx, lz);
        bone(e, world, REL, RWR, .045f, lx, lz);
        bone(e, world, LWR, LFI, .05f, lx, lz);
        bone(e, world, RWR, RFI, .05f, lx, lz);
    }

    private static final Cut BAR = Cut.of(-1, -.12f, -.6f, -.3f, .6f, -.3f, 1, -.12f, 1, 1.12f, .6f, 1.3f, -.6f, 1.3f, -1, 1.12f);

    private void bone(Eye e, float[] w, int a, int b, float half, float lx, float lz) {
        a *= 3;
        b *= 3;
        float ax = w[a] + lx * w[a + 1], az = w[a + 2] + lz * w[a + 1], bx = w[b] + lx * w[b + 1], bz = w[b + 2] + lz * w[b + 1], dx = bx - ax, dz = bz - az, l = M.len(dx, dz);
        float ux = l < 1e-3f ? 0 : dx / l, uz = l < 1e-3f ? -1 : dz / l;
        if (l < .05f) { dx = ux * .05f; dz = uz * .05f; }
        if (!p.stand(BAR, e, ax, 0.002f, az, -uz * half, 0, ux * half, dx, 0, dz, 1)) return;
        float up = (w[a + 1] + w[b + 1]) / 2, s = e.scale(D(e, ax, az));
        p.shade(BAR, 0, 0, Math.max(1.2f, s * (.012f + .022f * up) * .5f), 0xffffff, 1 - .12f * up);
    }

    private static float D(Eye e, float x, float z) { return e.see(x, 0, z) ? Math.max(1, e.depth) : 10; }

    /** Draws a figure whose joints are at these places in the world. */
    public void draw(Eye e, float[] world, Look l, Mood m, float fist, float dim) {
        this.e = e;
        w = world;
        look = l;
        dark = dim;
        for (int i = 0; i < JOINTS; i++) {
            if (!e.see(w[i * 3], w[i * 3 + 1], w[i * 3 + 2])) return;
            X[i] = e.px;
            Y[i] = e.py;
            D[i] = e.depth;
        }
        size = e.scale(D[CHEST]) * l.tall;
        // Far pieces first. The trunk and the head are single pieces that the limbs pass in front of or behind.
        float mid = D[CHEST];
        depth[0] = (D[LHI] + D[LKN]) / 2;
        depth[1] = (D[RHI] + D[RKN]) / 2;
        depth[2] = (D[LKN] + D[LAN]) / 2 + .02f;
        depth[3] = (D[RKN] + D[RAN]) / 2 + .02f;
        depth[4] = Math.min(mid, D[HIP]) - .015f;
        depth[5] = (D[NECK] + D[HEAD]) / 2 - .03f;
        depth[6] = (D[LSH] + D[LEL]) / 2;
        depth[7] = (D[RSH] + D[REL]) / 2;
        depth[8] = (D[LEL] + D[LWR]) / 2 - .02f;
        depth[9] = (D[REL] + D[RWR]) / 2 - .02f;
        depth[0] = Math.max(depth[0], depth[4] + .005f);
        depth[1] = Math.max(depth[1], depth[4] + .005f);
        // Chin and hair hide the neck.
        depth[5] = Math.min(depth[5], depth[4] - .002f);
        for (int i = 0; i < 10; i++) order[i] = i;
        for (int i = 1; i < 10; i++) for (int j = i; j > 0 && depth[order[j]] > depth[order[j - 1]]; j--) { int t = order[j]; order[j] = order[j - 1]; order[j - 1] = t; }
        mark = mark % 200 + 1;
        for (int i = 0; i < 10; i++) {
            int o = order[i];
            if (o < 2) thigh(o == 0);
            else if (o < 4) shin(o == 2);
            else if (o == 4) trunk();
            else if (o == 5) head(m);
            else if (o < 8) upper(o == 6);
            else fore(o == 8, fist);
        }
        p.sheet(0);
    }

    private int tone(int c) { return dark <= 0 ? c : M.mix(c, 0x3a3560, dark); }

    /** Lays what was put: first its shadow on the figure below, then the piece. */
    private void piece(Cut c, int color, float lift) {
        if (lift > 0) {
            p.sheet(-mark);
            p.shade(c, size * .014f * lift, size * .022f * lift, size * .020f * lift, 0x1a1330, .42f);
        }
        p.sheet(mark);
        p.lay(c, tone(color), 1, Math.max(1.1f, Math.min(p.edge, size * .012f)));
    }

    /** Puts a strip from joint a to joint b. front: which way the front of the leg or arm faces, in the world. */
    private void strip(Strip s, int a, int b, float fx, float fy, float fz, float fat, int seed) {
        float dx = X[b] - X[a], dy = Y[b] - Y[a], l = M.len(dx, dy);
        if (l < 1e-3f) { dx = 0; dy = 1; l = 1e-3f; } else { dx /= l; dy /= l; }
        // Across the bone on the screen, and how much of the front shows to that side.
        float nx = -dy, ny = dx, kx = fx * e.rightX() + fz * e.rightZ(), ky = -fy, k = M.clamp((kx * nx + ky * ny) * 1.15f, -1, 1);
        int n = s.s.length;
        float q = size * fat, g = .42f / Math.max(1, size);
        for (int i = 0; i < n; i++) {
            float[] t = s.s[i];
            float cx = X[a] + dx * (t[0] * l + t[1] * size), cy = Y[a] + dy * (t[0] * l + t[1] * size), mean = (t[2] + t[3]) / 2, half = (t[2] - t[3]) / 2 * k, d = D[a] + (D[b] - D[a]) * t[0], v = t[0] * .2f + t[1] * .42f + M.hash(seed, 1);
            p.put(i, cx + nx * (mean + half) * q, cy + ny * (mean + half) * q, d, (mean + half) * .42f + M.hash(seed, 2), v);
            p.put(2 * n - 1 - i, cx - nx * (mean - half) * q, cy - ny * (mean - half) * q, d, -(mean - half) * .42f + M.hash(seed, 2), v);
        }
    }

    /** Puts a piece at a joint, its up along the screen direction (dx, dy); flip mirrors it, thin narrows it. */
    private void patch(Cut c, float x, float y, float d, float dx, float dy, float along, float across, int seed) {
        float l = M.len(dx, dy);
        if (l < 1e-3f) { dx = 0; dy = -1; } else { dx /= l; dy /= l; }
        for (int i = 0; i < c.x.length; i++) {
            float u = c.x[i] * across, v = c.y[i] * along;
            p.put(i, x + (-dy * u + dx * v) * size, y + (dx * u + dy * v) * size, d, c.x[i] * .42f + M.hash(seed, 5), c.y[i] * .42f + M.hash(seed, 6));
        }
    }

    private float wx(int a, int b) { return w[b * 3] - w[a * 3]; }
    private float wy(int a, int b) { return w[b * 3 + 1] - w[a * 3 + 1]; }
    private float wz(int a, int b) { return w[b * 3 + 2] - w[a * 3 + 2]; }

    /** The way the body faces, from hips and shoulders. */
    private float aheadX() { return -(wz(RHI, LHI)); }
    private float aheadZ() { return wx(RHI, LHI); }

    private void thigh(boolean left) {
        int h = left ? LHI : RHI, k = left ? LKN : RKN;
        float ax = aheadX() * 5, az = aheadZ() * 5;
        strip(THIGH, h, k, ax, 0, az, look.wide, left ? 11 : 12);
        piece(THIGH.c, look.skin, .7f);
        strip(LEGCLOTH, h, k, ax, 0, az, look.wide, 13);
        piece(LEGCLOTH.c, look.shorts, 1.2f);
        strip(HEM, h, k, ax, 0, az, look.wide * 1.005f, 14);
        piece(HEM.c, look.stripe, 0);
    }

    private void shin(boolean left) {
        int k = left ? LKN : RKN, a = left ? LAN : RAN, t = left ? LTO : RTO;
        float fx = wx(a, t) * 5, fy = wy(a, t) * 5, fz = wz(a, t) * 5;
        strip(SHIN, k, a, fx, fy, fz, look.wide, left ? 15 : 16);
        piece(SHIN.c, look.skin, .8f);
        if (look.socks > 0) {
            Strip s = look.socks > 1 ? SOCK : LOWSOCK;
            strip(s, k, a, fx, fy, fz, look.wide, 17);
            piece(s.c, look.sock, 0);
        }
        // The shoe is long seen from the side and round seen from the front.
        // The toes rest a little lower than the ankle; only what goes beyond that is pointing down.
        float dx = X[t] - X[a], dy = Y[t] - Y[a] - .07f * size, full = M.len(wx(a, t), wy(a, t), wz(a, t)) * size / look.tall;
        float legX = X[a] - X[k], legY = Y[a] - Y[k];
        float seen = M.clamp(M.len(wx(a, t) * e.rightX() + wz(a, t) * e.rightZ(), Math.max(0, Math.abs(wy(a, t) + .07f * look.tall) - .02f) * .9f) / .2f, 0, 1);
        if (seen > .46f) {
            float s = dx * legY - dy * legX > 0 ? -1 : 1, lx = M.len(dx, dy);
            // Along the foot, with the leg on its upper side.
            float ux = dx / Math.max(1e-3f, lx), uy = dy / Math.max(1e-3f, lx), vx = uy * -s, vy = -ux * -s;
            shoe(SHOE, a, ux, uy, vx, vy, M.lerp(.62f, 1, seen), look.shoe, 1f);
            shoe(SOLE, a, ux, uy, vx, vy, M.lerp(.62f, 1, seen), look.sole, 0);
        } else {
            float side = dx / size * .5f, down = M.clamp(dy / size, -.05f, .14f);
            for (int q = 0; q < 2; q++) {
                Cut c = FRONT;
                for (int i = 0; i < c.x.length; i++) {
                    float low = M.smooth(.09f, -.05f, c.y[i]), u = c.x[i] * 1.12f + side * low, v = q == 0 ? -c.y[i] + down * low : Math.max(-c.y[i], .03f) + down * low + .004f;
                    p.put(i, X[a] + u * size, Y[a] + v * size, D[a], u * .42f, v * .42f);
                }
                piece(c, q == 0 ? look.shoe : look.sole, q == 0 ? 1 : 0);
            }
        }
    }

    private void shoe(Cut c, int a, float ux, float uy, float vx, float vy, float along, int color, float lift) {
        for (int i = 0; i < c.x.length; i++) {
            float u = c.x[i] * along * size, v = c.y[i] * size;
            p.put(i, X[a] + ux * u + vx * v, Y[a] + uy * u + vy * v, D[a], c.x[i] * .42f, c.y[i] * .42f);
        }
        piece(c, color, lift);
    }

    // ---- Trunk --------------------------------------------------------------------------------------------------

    private static final Cut SHIRT = Cut.of(-1.06f, 0, 1.06f, 0, 1.04f, .3f, 1.0f, .62f, .80f, .80f, .74f, 1.04f, .50f, 1.09f, .30f, .95f, 0, .90f, -.30f, .95f, -.50f, 1.09f, -.74f, 1.04f, -.80f, .80f, -1.0f, .62f, -1.04f, .3f);
    private static final Cut CHESTSKIN = Cut.of(-.62f, .6f, .62f, .6f, 1.03f, .72f, 1.05f, .95f, .72f, 1.07f, .25f, 1.12f, -.25f, 1.12f, -.72f, 1.07f, -1.05f, .95f, -1.03f, .72f);
    private static final Cut WAIST = Cut.of(-1.12f, -.16f, 1.12f, -.16f, 1.09f, .07f, -1.09f, .07f);
    private static final Cut[] PRINTS = {
        null, Cut.of(-1.06f, .34f, 1.06f, .30f, 1.02f, .54f, -1.02f, .58f), Cut.of(-1.05f, .08f, -1.05f, .30f, .95f, .72f, 1.0f, .50f),
        Cut.curve(2, -.1f, .05f, .5f, .15f, .95f, .1f, .62f, .3f, .9f, .5f, .4f, .48f, .3f, .85f, .05f, .5f, -.3f, .72f, -.35f, .42f, -.85f, .45f, -.5f, .22f),
        Cut.of(0, 0, 1.06f, 0, 1.04f, .3f, 1.0f, .62f, .80f, .80f, .74f, 1.04f, .50f, 1.09f, .30f, .95f, 0, .90f),
        Cut.of(-.72f, 0, -.42f, 0, -.42f, 1.0f, -.66f, 1.04f), disc(), Cut.curve(2, -1.05f, .1f, -.5f, .26f, 0, .1f, .5f, .26f, 1.05f, .1f, 1.04f, .32f, .5f, .48f, 0, .32f, -.5f, .48f, -1.04f, .32f)};

    private static Cut disc() { Cut c = Cut.round(16, .66f, .25f, .5f, 5); for (int i = 0; i < c.y.length; i++) c.y[i] += .40f; return c; }

    private float tx, ty, tsx, tsy, hsx, hsy, front;

    /** Puts a piece in the trunk's own measure: across -1..1, up 0 at the hips to 1 at the shoulders. */
    private void onTrunk(Cut c, float squeeze, float shift) {
        float bx = X[HIP], by = Y[HIP];
        for (int i = 0; i < c.x.length; i++) {
            float s = c.x[i] * squeeze + shift, t = c.y[i], sx = M.lerp(hsx, tsx, M.clamp(t, 0, 1)), sy = M.lerp(hsy, tsy, M.clamp(t, 0, 1));
            // The back bends a little, through the chest.
            float b = 4 * t * (1 - t), mx = M.lerp(bx, tx, t) + b * (X[CHEST] - (bx + tx) / 2) * .8f, my = M.lerp(by, ty, t) + b * (Y[CHEST] - (by + ty) / 2) * .8f;
            p.put(i, mx + sx * s, my + sy * s, D[CHEST], c.x[i] * .09f + .3f, -c.y[i] * .24f + .1f);
        }
    }

    private void trunk() {
        tx = (X[LSH] + X[RSH]) / 2;
        ty = (Y[LSH] + Y[RSH]) / 2;
        float ux = tx - X[HIP], uy = ty - Y[HIP], l = Math.max(1, M.len(ux, uy));
        ux /= l;
        uy /= l;
        // Shoulders seen edge-on still have the depth of a chest.
        float shx = (X[RSH] - X[LSH]) / 2, shy = (Y[RSH] - Y[LSH]) / 2, hx = (X[RHI] - X[LHI]) / 2 * 1.05f, hy = (Y[RHI] - Y[LHI]) / 2;
        float fx = -wz(RSH, LSH), fz = wx(RSH, LSH), fl = Math.max(1e-3f, M.len(fx, fz));
        front = -(fx * (w[CHEST * 3] - e.x) + fz * (w[CHEST * 3 + 2] - e.z)) / (fl * M.len(w[CHEST * 3] - e.x, w[CHEST * 3 + 2] - e.z));
        float side = front > 0 ? -1 : 1, acX = -uy, acY = ux;
        float along = shx * acX + shy * acY, deep = size * .125f * look.wide * (float) Math.sqrt(Math.max(0, 1 - front * front));
        float width = M.sqrt(along * along * 1.10f + deep * deep), s = acX >= 0 ? 1 : -1;
        tsx = acX * width * s;
        tsy = acY * width * s + (shy * Math.signum(shx + 1e-4f)) * .55f;
        float ha = hx * acX + hy * acY, hd = size * .125f * look.wide * (float) Math.sqrt(Math.max(0, 1 - front * front)), hw = M.sqrt(ha * ha * 1.7f + hd * hd) * M.lerp(1, look.wide, .7f);
        hsx = acX * hw * s;
        hsy = acY * hw * s;
        onTrunk(WAIST, 1, 0);
        piece(WAIST, look.shorts, 0);
        strip(NECKPIECE, NECK, HEAD, 0, 0, 0, 1, 21);
        piece(NECKPIECE.c, M.mix(look.skin, 0x2a1530, .12f), 0);
        onTrunk(CHESTSKIN, 1, 0);
        piece(CHESTSKIN, look.skin, 0);
        onTrunk(SHIRT, 1, 0);
        piece(SHIRT, look.shirt, .8f);
        float open = Math.abs(front), turn = (float) Math.sqrt(Math.max(0, 1 - front * front)), way = fx * e.rightX() + fz * e.rightZ() > 0 ? 1 : -1;
        if (front < 0) way = -way;
        float slide = turn * way * .85f, thin = Math.max(.05f, open);
        if (look.print > 0) {
            Cut q = PRINTS[look.print];
            boolean around = look.print == 1 || look.print == 7;
            onTrunk(q, around ? .985f : thin * .97f, around ? 0 : slide * .5f);
            piece(q, look.trim, 0);
            if (look.print == 5) for (int k = 1; k < 3; k++) { onTrunk(q, thin * .97f, slide * .5f + k * .57f * thin); piece(q, look.trim, 0); }
        }
        if (open > .3f && look.number >= 0) {
            String n = "" + look.number;
            float h = front > 0 ? .26f : .40f, base = front > 0 ? .42f : .30f, wide = 0, wpu = M.len(tsx, tsy), hpu = l;
            for (int i = 0; i < n.length(); i++) wide += Letters.width(0, n.charAt(i));
            float k = h * hpu / wpu / look.wide * 1.0f, at = -wide * k / 2;
            int ink = look.print == 0 || look.print == 5 ? look.trim : contrast(look.print == 4 || look.print == 2 || look.print == 3 || look.print == 6 || look.print == 1 ? look.trim : look.shirt);
            for (int i = 0; i < n.length(); i++) {
                Cut c = Letters.letter(0, n.charAt(i));
                float bx = X[HIP], by = Y[HIP];
                for (int j = 0; j < c.x.length; j++) {
                    float a = (at + c.x[j] * k) * thin + slide * .5f, t = base + c.y[j] * h;
                    float sx = M.lerp(hsx, tsx, t), sy = M.lerp(hsy, tsy, t), b = 4 * t * (1 - t);
                    p.put(j, M.lerp(bx, tx, t) + b * (X[CHEST] - (bx + tx) / 2) * .8f + sx * a, M.lerp(by, ty, t) + b * (Y[CHEST] - (by + ty) / 2) * .8f + sy * a, D[CHEST], c.x[j] * .1f, c.y[j] * .1f);
                }
                piece(c, ink, 0);
                at += Letters.width(0, n.charAt(i)) * k;
            }
        }
    }

    private int contrast(int c) {
        float l = (c >> 16 & 255) * .3f + (c >> 8 & 255) * .6f + (c & 255) * .1f;
        return l > 140 ? 0x241A32 : 0xF9F0DC;
    }

    // ---- Arms ---------------------------------------------------------------------------------------------------

    private void upper(boolean left) {
        int a = left ? LSH : RSH, b = left ? LEL : REL;
        strip(UPPER, a, b, aheadX() * 5, 0, aheadZ() * 5, look.wide, left ? 23 : 24);
        piece(UPPER.c, look.skin, 1.2f);
    }

    private void fore(boolean left, float fist) {
        int a = left ? LEL : REL, b = left ? LWR : RWR, f = left ? LFI : RFI;
        float dx = X[f] - X[b], dy = Y[f] - Y[b], l = M.len(dx, dy) / size, along = M.clamp(l / .19f, .45f, 1);
        if (l < .02f) { dx = X[b] - X[a]; dy = Y[b] - Y[a]; }
        // The thumb points ahead, or up when the palms face each other.
        float ax = aheadX() * e.rightX() + aheadZ() * e.rightZ(), n = -dy * ax + dx * -.6f, flip = n > 0 ? 1 : -1;
        strip(FORE, a, b, 0, 0, 0, look.wide, left ? 25 : 26);
        piece(FORE.c, look.skin, 1.3f);
        Cut c = fist > .5f ? FIST : HAND;
        patch(c, X[b], Y[b], D[b], dx, dy, along, flip, 27);
        piece(c, look.skin, .6f);
        if ((look.sleeve & (left ? 2 : 1)) != 0) {
            strip(SLEEVE, a, b, 0, 0, 0, look.wide, 28);
            piece(SLEEVE.c, look.band != 0 ? look.band : look.trim, 0);
        } else if (look.band != 0 && !left) {
            strip(WRIST, a, b, 0, 0, 0, look.wide, 28);
            piece(WRIST.c, look.band, 0);
        }
        hand[left ? 0 : 2] = X[b] + dx * .5f;
        hand[left ? 1 : 3] = Y[b] + dy * .5f;
    }

    // ---- Head ---------------------------------------------------------------------------------------------------

    private static final float RX = .118f, RY = .150f;
    private final float[] hc = new float[3], up = new float[3], fw = new float[3], rt = new float[3];
    private float hx, hy, hd, ux, uy, vx, vy, facing, turned;

    /** Puts a piece on the round of the head: angle from straight ahead, height -1..1. False on the far side. */
    private float onHead(Cut c, float angle, float high, float sx, float sy, float out, float tilt, float bend) {
        float a = angle - turned, vis = M.cos(a);
        float cx = M.sin(a) * out, narrow = Math.max(.12f, vis), ct = M.cos(tilt), st = M.sin(tilt);
        for (int i = 0; i < c.x.length; i++) {
            float q = c.x[i] * sx, r = c.y[i] * sy + bend * c.x[i] * c.x[i] * sy, qx = q * ct - r * st, qy = q * st + r * ct;
            float u = cx + qx * narrow, v = high + qy + tip * vis * .9f;
            p.put(i, hx + (ux * u * RX + vx * v * RY) * size * big, hy + (uy * u * RX + vy * v * RY) * size * big, hd, c.x[i] * .03f + .2f, c.y[i] * .03f);
        }
        return vis;
    }
    private float tip, big = 1.12f;

    /** How low the hair comes at an angle from straight ahead. */
    private float line(float a) {
        a = Math.abs(M.wrap(a));
        float side = M.smooth(.7f, 1.35f, a), back = M.smooth(1.5f, 2.3f, a);
        float front = look.cut == 8 ? .34f : .50f;
        float low = look.cut == 7 || look.cut == 8 || look.cut == 4 ? -.90f : -.78f;
        return M.lerp(M.lerp(front, .02f, side), low, back);
    }

    private void head(Mood m) {
        int n = NECK * 3, h = HEAD * 3, q = NOSE * 3;
        for (int i = 0; i < 3; i++) up[i] = w[h + i] - w[n + i];
        float l = M.len(up[0], up[1], up[2]);
        for (int i = 0; i < 3; i++) { up[i] /= l; fw[i] = w[q + i] - w[n + i]; }
        float d = fw[0] * up[0] + fw[1] * up[1] + fw[2] * up[2];
        for (int i = 0; i < 3; i++) fw[i] -= up[i] * d;
        l = Math.max(1e-3f, M.len(fw[0], fw[1], fw[2]));
        for (int i = 0; i < 3; i++) { fw[i] /= l; hc[i] = w[n + i] + (w[h + i] - w[n + i]) * .62f; }
        rt[0] = fw[1] * up[2] - fw[2] * up[1];
        rt[1] = fw[2] * up[0] - fw[0] * up[2];
        rt[2] = fw[0] * up[1] - fw[1] * up[0];
        if (!e.see(hc[0], hc[1], hc[2])) return;
        hx = e.px;
        hy = e.py;
        hd = e.depth;
        // Up on the screen, and across it.
        e.see(hc[0] + up[0] * .1f, hc[1] + up[1] * .1f, hc[2] + up[2] * .1f);
        vx = e.px - hx;
        vy = e.py - hy;
        l = Math.max(1e-3f, M.len(vx, vy));
        vx /= l;
        vy /= l;
        ux = -vy;
        uy = vx;
        float cx = e.x - hc[0], cy = e.y - hc[1], cz = e.z - hc[2], cl = M.len(cx, cy, cz);
        cx /= cl;
        cy /= cl;
        cz /= cl;
        float ahead = fw[0] * cx + fw[1] * cy + fw[2] * cz, right = rt[0] * cx + rt[1] * cy + rt[2] * cz;
        tip = -(up[0] * cx + up[1] * cy + up[2] * cz) * .55f;
        // The angle on the head that points at the eye; angles grow to the figure's right, which is the screen's left when it faces us.
        turned = seen(-M.atan2(right, ahead), front);
        facing = M.cos(turned) * M.len(right, ahead);
        int skin = look.skin, shade = M.mix(skin, 0x3a1430, .30f);
        // Things that hang behind.
        boolean behind = M.cos(turned) > 0;
        if (behind) back(m);
        for (int s = -1; s <= 1; s += 2) {
            float vis = onHead(EAR, s * 1.62f, -.08f, .20f, .22f, 1.0f, 0, 0);
            if (vis > -.55f) piece(EAR, shade, 0);
        }
        for (int i = 0; i < FACE.x.length; i++) p.put(i, hx + (ux * FACE.x[i] * RX + vx * FACE.y[i] * RY) * size * big, hy + (uy * FACE.x[i] * RX + vy * FACE.y[i] * RY) * size * big, hd, FACE.x[i] * .05f, FACE.y[i] * .06f);
        piece(FACE, skin, 1.1f);
        if (look.beard > 0 && M.cos(turned) > -.2f) beard();
        features(m, shade);
        hair();
        if (look.band != 0) band(.30f, .52f, look.band);
        if (!behind) back(m);
    }

    /** Paper heads are cut either with a face or from behind: turning, they keep the face for longer and then flip over quickly, so that no head is ever a blank cheek. */
    private static float seen(float a, float chest) {
        // As long as the chest faces us, or we see the body from the side, the head never shows its back.
        float b = Math.abs(a), flip = 1.55f + 1.35f * M.smooth(-.55f, .15f, chest);
        return Math.signum(a) * (b < flip ? Math.min(b, 1.55f) * .726f : b < flip + .1f ? M.lerp(1.125f, 3.0f, M.smooth(flip, flip + .1f, b)) : M.lerp(3.0f, M.PI, (b - flip - .1f) / (M.PI - flip - .1f)));
    }

    private void features(Mood m, int shade) {
        for (int s = -1; s <= 1; s += 2) {
            float vis = onHead(EYE, s * .42f, .02f, .235f, .17f * Math.max(.12f, m.lid), .95f, 0, 0);
            if (vis < .30f) continue;
            piece(EYE, 0xFBF4E4, 0);
            onHead(EYE, s * .42f + M.clamp(m.look, -.5f, .5f) * .22f, .0f, .13f, .145f * Math.max(.12f, m.lid), .97f, 0, 0);
            piece(EYE, 0x1d1424, 0);
            onHead(BROW, s * .44f, .24f + m.brow * .09f, .25f, .055f, 1.0f, s * (.12f * m.brow - .10f) * -1, -.8f);
            piece(BROW, look.cut == 5 || look.hair == 0xF6EBD6 ? M.mix(look.skin, 0x1d1424, .6f) : look.hair, 0);
        }
        float vis = onHead(NOSEPIECE, 0, -.18f, .26f, .20f, 1.06f, 0, 0);
        if (vis > -.18f) piece(NOSEPIECE, shade, 0);
        if (vis > .05f) {
            if (m.open > .15f) {
                onHead(MOUTHOPEN, 0, -.52f, .30f + .10f * m.mouth, .10f + .16f * m.open, .92f, 0, m.mouth * .5f);
                piece(MOUTHOPEN, 0x4a1222, 0);
                onHead(TEETH, 0, -.52f + .055f + .07f * m.open, .25f + .08f * m.mouth, .055f, .93f, 0, m.mouth * .9f);
                piece(TEETH, 0xFBF4E4, 0);
            } else {
                onHead(MOUTH, 0, -.52f, .30f + .06f * m.mouth, .055f, .92f, 0, m.mouth * 2.6f);
                piece(MOUTH, M.mix(look.skin, 0x5a1020, .65f), 0);
            }
        }
    }

    private static final Cut BROW = Cut.of(-1, -.9f, 0, -.6f, 1, -.9f, .95f, .7f, 0, 1.2f, -.95f, .7f), MOUTH = Cut.of(-1, 0, -.5f, -.8f, 0, -1, .5f, -.8f, 1, 0, .5f, .8f, 0, .9f, -.5f, .8f);
    private static final Cut MOUTHOPEN = Cut.of(-1, .55f, -.75f, -.35f, -.3f, -1, .3f, -1, .75f, -.35f, 1, .55f, 0, .7f), TEETH = Cut.of(-1, 1, -.8f, -1, 0, -1.1f, .8f, -1, 1, 1, 0, 1.1f);

    private static final int STEPS = 14;
    private static final Cut CAP = strip2(STEPS);

    /** A piece with an upper and a lower edge of n points each. */
    private static Cut strip2(int n) {
        int[] t = new int[(n - 1) * 6];
        for (int i = 0, k = 0; i < n - 1; i++) {
            int a = i, b = i + 1, c = 2 * n - 1 - i, d = c - 1;
            t[k++] = a; t[k++] = b; t[k++] = c;
            t[k++] = b; t[k++] = d; t[k++] = c;
        }
        return new Cut(new float[2 * n], new float[2 * n], new int[]{2 * n}, t);
    }

    private void spot(int i, float u, float v) {
        p.put(i, hx + (ux * u * RX + vx * v * RY) * size * big, hy + (uy * u * RX + vy * v * RY) * size * big, hd, u * .05f + .4f, v * .06f + .2f);
    }

    private void hair() {
        // A shaved head shows its short stubble from behind, down to the neck.
        boolean bald = look.cut == 5;
        if (bald && M.cos(turned) > -.5f) return;
        float grow = bald ? 0 : look.cut == 1 ? .42f : look.cut == 7 ? .16f : look.cut == 8 ? .16f : .07f;
        for (int i = 0; i < STEPS; i++) {
            float u = -1 + 2f * i / (STEPS - 1), a = (float) Math.asin(M.clamp(u, -1, 1)) + turned, low = line(a) + tip * M.cos(a - turned) * .9f + (look.cut == 7 ? .05f * (i % 2) : .025f * (M.hash(i, 5) - .5f) * 2);
            float r = 1 + grow, round = M.sqrt(Math.max(0, 1 - u * u * .98f)), top = round * 1.02f * r + (r - 1) * .1f;
            if (look.cut == 1) top = M.sqrt(Math.max(0, 1 - u * u * .92f)) * 1.45f + .03f * (i % 2);
            if (look.cut == 3) top = Math.abs(u) > .97f ? low + .05f : Math.min(1.42f, 1.38f + .05f * (i % 2));
            if (look.cut == 6) { float c = M.cos(a), k = Math.max(0, 1 - Math.abs(M.sin(a)) * 2.2f * Math.abs(facing) - .15f); top = round * 1.03f + .42f * k * M.smooth(1, .7f, Math.abs(u)) * (.85f + .15f * (i % 2)); }
            float wide = look.cut == 1 ? 1.40f : look.cut == 7 || look.cut == 8 ? 1.16f : look.cut == 3 ? 1.08f : 1.05f;
            spot(i, u * M.lerp(1.02f, wide, .4f), Math.min(low, top - .02f));
            spot(2 * STEPS - 1 - i, u * wide, top);
        }
        if (bald) piece(CAP, M.mix(look.skin, 0x241A22, .42f), 0);
        else piece(CAP, look.hair, .8f);
    }

    private void band(float low, float high, int color) {
        for (int i = 0; i < STEPS; i++) {
            float u = -1 + 2f * i / (STEPS - 1), a = (float) Math.asin(M.clamp(u, -1, 1)), t = tip * M.cos(a) * .9f;
            spot(i, u * 1.05f, low + t);
            spot(2 * STEPS - 1 - i, u * 1.05f, high + t);
        }
        piece(CAP, color, .5f);
    }

    private void beard() {
        for (int i = 0; i < STEPS; i++) {
            float u = -1 + 2f * i / (STEPS - 1), a = (float) Math.asin(M.clamp(u, -1, 1)) + turned, f = M.smooth(2.0f, 1.45f, Math.abs(M.wrap(a))), t = tip * M.cos(a - turned) * .9f;
            float top = M.lerp(-.12f, -.36f, M.smooth(1.3f, .5f, Math.abs(M.wrap(a)))) + t, bottom = -M.sqrt(Math.max(0, 1 - u * u)) * (look.beard > 1 ? 1.32f : 1.16f);
            spot(i, u * .99f, M.lerp(top, Math.min(bottom, top), f));
            spot(2 * STEPS - 1 - i, u * .99f, top);
        }
        piece(CAP, look.hair, 0);
    }

    private static final Cut TAIL = Cut.curve(3, -.05f, .02f, .05f, .02f, .085f, -.12f, .06f, -.30f, .0f, -.40f, -.05f, -.30f, -.075f, -.12f), BUN = Cut.round(10, .075f, .070f, .4f, 8);
    private static final Cut LOCK = Cut.of(-.022f, .02f, .022f, .02f, .026f, -.16f, .0f, -.21f, -.026f, -.16f), BOBCUT = Cut.curve(3, -.135f, .06f, .135f, .06f, .155f, -.12f, .12f, -.19f, 0, -.16f, -.12f, -.19f, -.155f, -.12f);
    /** How the loose hair swings, sideways, in metres. */
    public float swing;

    private void back(Mood m) {
        if (look.cut != 2 && look.cut != 4 && look.cut != 7 && look.cut != 8) return;
        // The back of the head is behind its middle.
        float s = M.sin(M.PI - turned);
        for (int i = 0; i < (look.cut == 7 ? 5 : 1); i++) {
            float u = look.cut == 7 ? (i - 2) * .42f * Math.abs(facing) + s * .5f : look.cut == 8 ? s * .18f : s * .95f, v = look.cut == 2 ? .72f : look.cut == 4 ? .45f : -.05f;
            float x = hx + (ux * u * RX + vx * v * RY) * size * big, y = hy + (uy * u * RX + vy * v * RY) * size * big;
            Cut c = look.cut == 2 ? BUN : look.cut == 4 ? TAIL : look.cut == 7 ? LOCK : BOBCUT;
            for (int k = 0; k < c.x.length; k++) {
                float dx = c.x[k] + swing * Math.max(0, -c.y[k]) * 2.4f, dy = c.y[k];
                // Hangs down, whatever the head does.
                p.put(k, x + (dx * M.lerp(1, ux, .3f)) * size * 1.12f, y - dy * size * 1.12f, hd, c.x[k] * .42f + .1f, c.y[k] * .42f);
            }
            piece(c, look.hair, .6f);
        }
    }
}
