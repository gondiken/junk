package umber.gfx;

import umber.sim.Climber;

/**
 * The climber as an oil sketch. A body of rounded limbs in space carries a few hundred knife strokes that stay in their place on
 * it; each stroke takes its colour from the way the body faces the light there. Seen from behind, facing the wall.
 */
public final class Figure {
    private static final float UPPER = 0.34f, FORE = 0.33f, THIGH = 0.47f, SHIN = 0.45f;
    private final Paint paint;
    // Strokes waiting to be sorted from the wall outwards.
    private static final int MOST = 1500;
    private final float[] z = new float[MOST], sx = new float[MOST], sy = new float[MOST], sc = new float[MOST], ss = new float[MOST], sl = new float[MOST], sw = new float[MOST], sr = new float[MOST];
    private final int[] cell = new int[MOST], one = new int[MOST], two = new int[MOST], order = new int[MOST];
    private int n;
    private int dice;
    /** Towards the light. */
    private float lx = -0.50f, ly = 0.62f, lz = 0.60f;
    /** Where the climber looks, eased. */
    private float gazeX, gazeY = 0.3f;
    private float breath;
    private final float[] bag = {0, 0, 0, 0};
    /** Loose hair swings a moment behind. */
    private float tailX, tailV;
    public Outfit wear = new Outfit();
    private int[] skin, top, topMark, legs, shoe, sole, hair, hat, band, chalk, sack, harness;
    private Outfit mixed;

    public Figure(Paint paint) { this.paint = paint; }

    /** The clothes have changed. */
    public void changed() { mixed = null; }

    private void mix() {
        if (mixed == wear) return;
        handBase[0] = handBase[1] = 0;
        mixed = wear;
        skin = Tint.paint(wear.skin);
        top = Tint.paint(wear.top);
        topMark = Tint.paint(wear.topMark);
        legs = Tint.paint(wear.legs);
        shoe = Tint.paint(wear.shoes);
        sole = Tint.paint(wear.sole);
        hair = Tint.paint(wear.hair);
        hat = Tint.paint(wear.hat);
        band = Tint.paint(wear.hatBand);
        chalk = Tint.paint(0xE9DDCB);
        sack = Tint.paint(wear.bag);
        harness = Tint.paint(wear.harness);
    }

    private float roll() {
        dice = dice * 1103515245 + 12345;
        return (dice >>> 8 & 0xFFFF) / 65536f;
    }

    private void put(int c, float x, float y, float depth, float dx, float dy, float len, float wide, int a, int b, float relief) {
        if (n >= MOST) return;
        float d = (float) Math.sqrt(dx * dx + dy * dy) + 1e-6f;
        cell[n] = c;
        sx[n] = x;
        sy[n] = y;
        z[n] = depth;
        sc[n] = dx / d;
        ss[n] = dy / d;
        sl[n] = len;
        sw[n] = wide;
        one[n] = a;
        two[n] = b;
        sr[n] = relief;
        n++;
    }

    /** The paint for a spot facing (nx, ny, nz): shade, half light, light or gleam, a little uneven. */
    private int shade(int[] p, float nx, float ny, float nz, float more, float uneven) {
        float d = nx * lx + ny * ly + nz * lz, t = 0.33f + 0.62f * d + more + uneven * 0.8f;
        // Light thrown back from the rock on the dark side.
        if (d < -0.1f && nx > 0.4f) t += 0.10f;
        t = Math.max(0.02f, Math.min(0.97f, t));
        t = (float) Math.floor(t * 5 + 0.5f) / 5 * 0.6f + t * 0.4f;
        return Tint.ramp(p, t);
    }

    /**
     * A rounded length of body from a to b with radii ra, rb and rm between; flat is its depth against its width.
     * Strokes run along it.
     */
    private void limb(int seed, float ax, float ay, float az, float bx, float by, float bz, float ra, float rm, float rb, float flat, int[] p, int rows, int around, float reach, float more) {
        dice = seed * 7919 + 17;
        float dx = bx - ax, dy = by - ay, dz = bz - az, len = (float) Math.sqrt(dx * dx + dy * dy + dz * dz) + 1e-6f, wx = dx / len, wy = dy / len, wz = dz / len;
        // Across the limb and towards the viewer.
        float ux = wy, uy = -wx, ul = (float) Math.sqrt(ux * ux + uy * uy);
        if (ul < 0.05f) { ux = 1; uy = 0; ul = 1; }
        ux /= ul;
        uy /= ul;
        float vx = uy * wz, vy = -ux * wz, vz = ux * wy - uy * wx;
        if (vz < 0) { vx = -vx; vy = -vy; vz = -vz; }
        float seen = (float) Math.sqrt(dx * dx + dy * dy);
        // Undercoat, so that nothing shows through.
        int coats = Math.max(1, Math.round(seen / Math.max(0.05f, rm * 1.6f)));
        for (int i = 0; i < coats; i++) {
            float t = (i + 0.5f) / coats, r = radius(ra, rm, rb, t);
            put(Paint.KNIFE + (i + seed & 7), ax + dx * t, ay + dy * t, az + dz * t - 0.03f, dx, dy, seen / coats * 1.35f + r * 0.6f, r * 2.02f, Tint.ramp(p, 0.24f), Tint.ramp(p, 0.12f), 0.4f);
        }
        for (int i = 0; i < rows; i++)
            for (int k = 0; k < around; k++) {
                float t = (i + 0.15f + 0.7f * roll()) / rows, f = (k + 0.5f + 0.5f * (roll() - 0.5f)) / around * 2 - 1, a = roll(), b = roll();
                float r = radius(ra, rm, rb, t), side = f * 0.94f, up = (float) Math.sqrt(1 - side * side);
                float nx = ux * side + vx * up / flat, ny = uy * side + vy * up / flat, nz = vz * up / flat, nl = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
                float px = ax + dx * t + (ux * side + vx * up * flat) * r * 0.86f, py = ay + dy * t + (uy * side + vy * up * flat) * r * 0.86f, pz = az + dz * t + vz * up * flat * r;
                float un = 0.16f * (a - 0.5f);
                int c = shade(p, nx / nl, ny / nl, nz / nl, more, un), c2 = shade(p, nx / nl, ny / nl, nz / nl, more, un + 0.10f);
                float l = Math.max(seen / rows * 2.1f, r * 0.9f) * reach * (0.8f + 0.4f * b), w = r * 2.1f / around * (1.35f + 0.45f * a);
                float jx = dx + (b - 0.5f) * 0.25f * dy, jy = dy - (b - 0.5f) * 0.25f * dx;
                put(a < 0.75f ? Paint.KNIFE + (int) (b * 7.9f) : Paint.RIDGED + (int) (b * 5.9f), px, py, pz, jx, jy, l, w, c, c2, 0.25f);
            }
    }

    private static float radius(float a, float m, float b, float t) {
        float u = 1 - t;
        return a * u * u + (4 * m - a - b) * t * u + b * t * t;
    }

    private void ball(int seed, float x, float y, float depth, float rx, float ry, int[] p, int count, float size, float more, float flowX, float flowY) {
        dice = seed * 7919 + 5;
        put(Paint.DAB + (seed % 6), x, y, depth - 0.03f, 1, 0, rx * 2.1f, ry * 2.1f, Tint.ramp(p, 0.24f), Tint.ramp(p, 0.14f), 0.4f);
        for (int i = 0; i < count; i++) {
            // An even spread over the disc, from its rim to its middle.
            float q = 1 - (i + 0.5f) / count, r = (float) Math.sqrt(q) * 0.92f, a = i * 2.39996f + seed, nx = r * (float) Math.cos(a), ny = r * (float) Math.sin(a), nz = (float) Math.sqrt(1 - r * r);
            float b = roll(), un = 0.14f * (roll() - 0.5f);
            put(b < 0.6f ? Paint.KNIFE + (i & 7) : Paint.DAB + i % 6, x + nx * rx * 0.85f, y + ny * ry * 0.85f, depth + nz * Math.min(rx, ry), flowX + (1 - flowX * flowX) * -ny * 0.8f, flowY + nx * 0.8f, size * (0.8f + 0.5f * b), size * 0.55f,
                shade(p, nx, ny, nz, more, un), shade(p, nx, ny, nz, more, un + 0.1f), 0.4f);
        }
    }

    // Joints of the four limbs, for the rope and for touch.
    final float[] jx = new float[4], jy = new float[4], jz = new float[4], ex = new float[4], ey = new float[4], ez = new float[4];

    /** The bend between a and e: as far out along the pole as the two lengths allow. */
    private void bend(int i, float ax, float ay, float az, float bx, float by, float bz, float l1, float l2, float px, float py, float pz) {
        float dx = bx - ax, dy = by - ay, dz = bz - az, d = (float) Math.sqrt(dx * dx + dy * dy + dz * dz) + 1e-6f;
        float far = Math.min(d, (l1 + l2) * 0.999f), t = (l1 * l1 - l2 * l2 + far * far) / (2 * far), h = (float) Math.sqrt(Math.max(0, l1 * l1 - t * t));
        dx /= d;
        dy /= d;
        dz /= d;
        float k = px * dx + py * dy + pz * dz;
        px -= k * dx;
        py -= k * dy;
        pz -= k * dz;
        float pl = (float) Math.sqrt(px * px + py * py + pz * pz) + 1e-6f;
        t *= d / far;
        jx[i] = ax + dx * t + px / pl * h;
        jy[i] = ay + dy * t + py / pl * h;
        jz[i] = az + dz * t + pz / pl * h;
    }

    private Climber who;
    private float stand, whoX, whoY;
    private final float[] free = new float[4];

    /** An elbow or a knee swings to a new side of its limb in a few frames, measured against the body. */
    private void steady(int i, float x, float y, float z, Climber c, float dt) {
        x += c.cx - whoX;
        y += c.cy - whoY;
        float dx = jx[i] - x, dy = jy[i] - y, dz = jz[i] - z, d = (float) Math.sqrt(dx * dx + dy * dy + dz * dz), most = 0.01f + 4.5f * dt;
        if (d <= most || d > 1.5f) return;
        jx[i] = x + dx / d * most;
        jy[i] = y + dy / d * most;
        jz[i] = z + dz / d * most;
    }

    /** Paints the climber. Time is for breathing; focus is where to look. */
    public void draw(Climber c, float dt, float time, float focusX, float focusY) {
        mix();
        n = 0;
        float s = (float) Math.sin(c.turn), o = (float) Math.cos(c.turn);
        // How straight the legs are says how close the hips are to the wall.
        float strain = 0;
        for (Climber.Limb l : c.limbs) if (!l.foot) strain = Math.max(strain, Math.max(l.slipping, l.tired));
        // The breath gets quicker and deeper as the arms burn: the whole back heaves.
        puff += (strain - puff) * Math.min(1, dt * 1.5f);
        breathAt += dt * (1.7f + 5.5f * puff * puff);
        breath = (float) Math.sin(breathAt) * (1 + 4 * puff);
        float hipX = c.cx + Climber.DOWN * s, hipY = c.cy - Climber.DOWN * o, hipZ = 0.27f, chX = c.cx - Climber.UP * s, chY = c.cy + Climber.UP * o, chZ = 0.23f + 0.006f * breath;
        // Nothing about the body changes at once: letting go, taking hold and standing up all come over it.
        boolean fresh = c != who;
        who = c;
        stand = fresh ? c.standing ? 1 : 0 : stand + ((c.standing ? 1 : 0) - stand) * Math.min(1, dt * 7);
        hipZ += (0.2f - hipZ) * stand;
        chZ += (0.2f - chZ) * stand;
        for (Climber.Limb l : c.limbs) {
            int i = l.index;
            float side = i % 2 == 0 ? -1 : 1, rx = l.rootX(), ry = l.rootY(), x = l.x, y = l.y;
            // Tired arms tremble.
            float burn = l.foot ? 0 : Math.max(0, l.tired - 0.55f) / 0.45f, shake = l.foot ? 0 : Math.min(0.014f, l.slipping * 0.012f + burn * burn * 0.009f);
            x += shake * (float) Math.sin(time * 61 + i);
            // A burning arm that hangs free is shaken out.
            if (!l.foot && l.state == Climber.FREE && !c.standing && l.tired > 0.25f) x += 0.035f * Math.min(1, l.tired * 1.5f) * (float) Math.sin(time * 27 + i);
            float loose = l.state == Climber.FREE ? 1 : 0;
            loose = free[i] = fresh ? loose : free[i] + (loose - free[i]) * Math.min(1, dt * 11);
            float wasX = jx[i], wasY = jy[i], wasZ = jz[i];
            if (l.foot) {
                // Toes on the hold, heel hanging out from the wall.
                float tz = 0.05f + 0.11f * loose, ax = x + side * (0.02f - 0.01f * loose), ay = y + 0.10f - 0.05f * loose, az = 0.17f + 0.03f * Math.max(loose, stand), on = 1 - stand;
                bend(i, hipX + side * (0.095f * o * on + 0.09f * stand), hipY + (side * 0.095f * s - 0.02f) * on, hipZ, ax, ay, az, THIGH, SHIN, side * ((0.95f - 0.7f * loose) * on + 0.2f * stand), (0.45f - 0.25f * loose) * on, (0.35f - 0.85f * loose) * on - 0.6f * stand);
                if (!fresh) steady(i, wasX, wasY, wasZ, c, dt);
                ex[i] = ax;
                ey[i] = ay;
                ez[i] = az;
                leg(i, side, hipX + side * 0.095f * o, hipY + side * 0.095f * s - 0.02f, hipZ, x, y, tz, Math.max(loose, stand));
            } else {
                float wz = 0.09f + 0.11f * loose, dx = x - rx, dy = y - ry, d = (float) Math.sqrt(dx * dx + dy * dy) + 1e-5f;
                // Shoulders rise and turn with a high reach.
                float lift = Math.max(0, Math.min(1, (d - 0.45f) / 0.25f)), shX = rx + dx / d * 0.035f * lift, shY = ry + dy / d * 0.05f * lift;
                float wx = x - dx / d * 0.085f, wy = y - dy / d * 0.085f;
                bend(i, shX, shY, chZ, wx, wy, wz + 0.02f, UPPER * 0.93f, FORE * 0.93f, side * 0.8f, -0.75f, 0.6f - 0.7f * loose);
                if (!fresh) steady(i, wasX, wasY, wasZ, c, dt);
                ex[i] = wx;
                ey[i] = wy;
                ez[i] = wz + 0.02f;
                arm(i, side, shX, shY, chZ, x, y, wz, l);
            }
        }
        whoX = c.cx;
        whoY = c.cy;
        torso(c, hipX, hipY, hipZ, chX, chY, chZ, s, o, dt);
        head(c, chX, chY, chZ, s, o, dt, focusX, focusY);
        lay();
    }

    private void arm(int i, float side, float sx0, float sy0, float sz, float x, float y, float wz, Climber.Limb l) {
        int[] sleeve = top;
        // Upper arm: sleeve to the elbow; forearm bare; a paler, chalked hand.
        limb(10 + i, sx0, sy0, sz, jx[i], jy[i], jz[i], 0.064f, 0.058f, 0.046f, 0.95f, sleeve, 3, 3, 1, 0.02f);
        limb(20 + i, jx[i], jy[i], jz[i], ex[i], ey[i], ez[i], 0.048f + 0.008f * l.tired, 0.047f + 0.010f * l.tired, 0.030f, 0.95f, fore(i, l), 3, 3, 1, 0.05f);
        put(Paint.EDGE + i, jx[i] * 0.86f + sx0 * 0.14f, jy[i] * 0.86f + sy0 * 0.14f, jz[i] + 0.05f, jy[i] - sy0, sx0 - jx[i], 0.12f, 0.03f, topMark[2], topMark[3], 0.5f);
        float dx = x - ex[i], dy = y - ey[i], d = (float) Math.sqrt(dx * dx + dy * dy) + 1e-5f;
        dx /= d;
        dy /= d;
        // Tired hands go red.
        int warm = Tint.mix(Tint.mix(wear.skin, 0xF3E2CC, 0.42f), 0xD8281E, Math.max(Math.min(1, l.slipping * 1.3f) * 0.85f, flush(l) * 0.7f));
        if (warm != handBase[i]) {
            handBase[i] = warm;
            hands[i] = Tint.paint(warm);
        }
        int[] hand = hands[i];
        float mx = ex[i] + dx * 0.045f, my = ey[i] + dy * 0.045f;
        put(Paint.DAB + i, mx, my, wz + 0.05f, dx, dy, 0.115f, 0.10f, hand[1], hand[0], 0.4f);
        put(Paint.KNIFE + i, mx - side * dy * 0.004f, my, wz + 0.065f, dx, dy, 0.10f, 0.075f, hand[2], hand[3], 0.4f);
        for (int f = 0; f < 4; f++) {
            float q = (f - 1.5f) * 0.0215f, r = 0.092f - Math.abs(f - 1.3f) * 0.007f, fx = ex[i] + dx * r - dy * q, fy = ey[i] + dy * r + dx * q;
            put(Paint.DAB + (f + i) % 6, fx, fy, wz + 0.07f, dx - dy * q * 2, dy + dx * q * 2, 0.062f, 0.029f, hand[f < 2 ? 3 : 2], hand[f < 2 ? 4 : 3], 0.45f);
        }
        // The thumb, towards the body.
        put(Paint.DAB + 2, mx - side * 0.045f * Math.abs(dy), my + 0.005f, wz + 0.07f, -side * 0.7f + dx, dy, 0.058f, 0.029f, hand[2], hand[3], 0.4f);
    }

    /** How red the arm is: nothing at first, then more and more. */
    private static float flush(Climber.Limb l) { return Math.round(20 * Math.max(0, Math.min(1, (l.tired - 0.15f) / 0.75f))) / 20f; }

    private int[] fore(int i, Climber.Limb l) {
        int warm = Tint.mix(wear.skin, 0xD42A1C, flush(l) * 0.82f);
        if (fores[i] == null || warm != foreBase[i]) {
            foreBase[i] = warm;
            fores[i] = Tint.paint(warm);
        }
        return fores[i];
    }

    private float puff, breathAt;
    private final int[] foreBase = new int[2];
    private final int[][] fores = new int[2][];
    private final int[] handBase = new int[2];
    private final int[][] hands = new int[2][];

    private void leg(int i, float side, float hx, float hy, float hz, float x, float y, float tz, float loose) {
        limb(30 + i, hx, hy, hz, jx[i], jy[i], jz[i], 0.100f, 0.090f, 0.060f, 0.95f, legs, 3, 4, 1, 0.02f);
        limb(40 + i, jx[i], jy[i], jz[i], ex[i], ey[i], ez[i], 0.060f, 0.066f, 0.036f, 0.95f, legs, 3, 3, 1, 0.02f);
        // A bare ankle, then the shoe: heel towards the viewer, toes on the hold.
        put(Paint.DAB + i, ex[i], ey[i] + 0.012f, ez[i] + 0.02f, 1, 0, 0.075f, 0.055f, skin[2], skin[3], 0.4f);
        float hxl = ex[i], hyl = ey[i] - 0.035f, dx = x - hxl, dy = y - hyl;
        if (Math.abs(dy) + Math.abs(dx) < 0.05f) dx += side * (0.05f - Math.abs(dy) - Math.abs(dx));
        dx += (side * 0.05f - dx) * loose;
        dy += (-0.07f - dy) * loose;
        float tx = x, ty = y + 0.012f;
        put(Paint.DAB + 1 + i, (hxl + tx) / 2, (hyl + ty) / 2, ez[i] + 0.03f, dx, dy, 0.155f, 0.105f, sole[1], sole[0], 0.4f);
        put(Paint.KNIFE + i, (hxl + tx) / 2 - 0.006f, (hyl + ty) / 2 + 0.012f, ez[i] + 0.04f, dx, dy, 0.135f, 0.085f, shoe[2], shoe[3], 0.42f);
        put(Paint.RIDGED + i, hxl - 0.012f, hyl + 0.018f, ez[i] + 0.05f, dx, dy, 0.075f, 0.06f, shoe[3], shoe[4], 0.45f);
        put(Paint.EDGE + i, tx + 0.01f, ty + 0.004f, ez[i] + 0.05f, 1, 0.1f * side, 0.09f, 0.036f, shoe[1], shoe[2], 0.4f);
        put(Paint.EDGE + (i & 1), hxl, hyl - 0.02f, ez[i] + 0.055f, 1, 0, 0.07f, 0.022f, sole[3], sole[2], 0.4f);
    }

    private void torso(Climber c, float hx, float hy, float hz, float cx, float cy, float cz, float s, float o, float dt) {
        // From the seat to the shoulders: hips, waist, ribs, shoulder blades.
        float ux = -s, uy = o;
        limb(50, hx - ux * 0.05f, hy - uy * 0.05f, hz, hx + ux * 0.11f, hy + uy * 0.11f, hz - 0.005f, 0.142f, 0.150f, 0.128f, 0.75f, legs, 2, 5, 1, 0.03f);
        limb(51, hx + ux * 0.09f, hy + uy * 0.09f, hz - 0.01f, hx + ux * 0.34f, hy + uy * 0.34f, (hz + cz) / 2 + 0.01f, 0.122f, 0.128f, 0.165f, 0.62f, top, 2, 5, 1, 0);
        limb(52, hx + ux * 0.30f, hy + uy * 0.30f, (hz + cz) / 2, cx + ux * 0.03f, cy + uy * 0.03f, cz, 0.158f, 0.186f, 0.165f, 0.58f, top, 2, 6, 1, 0.02f);
        for (int i = 0; i < 2; i++) {
            float side = i * 2 - 1, x = c.limbs[i].rootX(), y = c.limbs[i].rootY();
            ball(60 + i, x - side * 0.01f, y - 0.005f, cz + 0.03f, 0.074f, 0.07f, top, 9, 0.085f, 0.05f, side * 0.5f, 0.5f);
        }
        // Seat.
        for (int i = -1; i < 2; i += 2) ball(65 + i, hx + i * 0.068f * o + 0, hy - 0.035f + i * 0.068f * s, hz + 0.075f, 0.076f, 0.078f, legs, 9, 0.09f, 0, 0, 1);
        // The hollow of the back and the edges of the shoulder blades.
        float bz = cz + 0.13f;
        put(Paint.EDGE + 1, (hx + cx) / 2 + 0.006f, (hy + cy) / 2 + 0.05f, bz + 0.03f, cx - hx, cy - hy, 0.30f, 0.045f, Tint.ramp(top, 0.2f), Tint.ramp(top, 0.3f), 0.4f);
        for (int i = 0; i < 2; i++) {
            float side = i * 2 - 1, up = c.limbs[i].y > cy ? 0.03f : 0;
            float px = cx + side * 0.085f * o, py = cy - 0.05f + up + side * 0.085f * s;
            put(Paint.EDGE + i, px + 0.012f, py - 0.02f, bz + 0.03f, side * 0.5f, 1, 0.15f, 0.04f, Tint.ramp(top, 0.25f), Tint.ramp(top, 0.35f), 0.4f);
            put(Paint.RIDGED + i, px - 0.018f, py, bz + 0.035f, side * 0.5f, 1, 0.13f, 0.05f, Tint.ramp(top, 0.8f), Tint.ramp(top, 0.95f), 0.45f);
        }
        if (wear.pattern == 1)
            for (int k = 0; k < 5; k++) {
                float t = 0.16f + k * 0.075f, w = 0.24f + 0.035f * k;
                put(Paint.RIDGED + k % 6, hx + ux * t, hy + uy * t, bz + 0.036f, o, s + 0.04f * (k % 2), w, 0.03f, topMark[2], topMark[3], 0.42f);
            }
        else if (wear.pattern == 2) {
            put(Paint.KNIFE + 3, cx - 0.07f * o, cy + 0.0f, bz + 0.036f, o, s - 0.25f, 0.2f, 0.11f, topMark[3], topMark[4], 0.42f);
            put(Paint.KNIFE + 5, cx + 0.07f * o, cy + 0.0f, bz + 0.036f, o, s + 0.25f, 0.2f, 0.11f, topMark[2], topMark[3], 0.42f);
        }
        else if (wear.pattern == 3)
            for (int k = 0; k < 4; k++) {
                float t = 0.17f + k * 0.095f, side = 0.105f - k * 0.07f;
                put(Paint.KNIFE + k, hx + ux * t + side * o, hy + uy * t + side * s, bz + 0.036f, -o * 0.72f + ux, -s * 0.72f + uy, 0.16f, 0.075f, topMark[2], topMark[3], 0.45f);
            }
        else if (wear.pattern == 4)
            for (int k = 0; k < 9; k++) {
                float t = 0.15f + (k / 3) * 0.12f, side = (k % 3 - 1) * 0.085f + (k / 3 % 2) * 0.04f - 0.02f;
                put(Paint.DAB + k % 6, hx + ux * t + side * o, hy + uy * t + side * s, bz + 0.036f, 1, 0, 0.055f, 0.05f, topMark[2], topMark[3], 0.6f);
            }
        // Harness, leg loops and the chalk bag swinging behind.
        float wx = hx + ux * 0.10f, wy = hy + uy * 0.10f;
        put(Paint.RIDGED, wx - 0.055f * o, wy - 0.055f * s, hz + 0.115f, o, s + 0.08f, 0.17f, 0.045f, harness[3], harness[4], 0.5f);
        put(Paint.RIDGED + 2, wx + 0.065f * o, wy + 0.065f * s, hz + 0.115f, o, s - 0.08f, 0.17f, 0.045f, harness[2], harness[3], 0.5f);
        float tx = -c.vx * 0.05f + c.wind * 0.022f, k = 90, d = 7;
        if (dt > 0) {
            float h = Math.min(dt, 0.03f);
            bag[1] += ((tx - bag[0]) * k - bag[1] * d) * h;
            bag[0] += bag[1] * h;
            tailV += ((-c.vx * 0.05f + c.wind * 0.02f - tailX) * 60 - tailV * 5) * h;
            tailX += tailV * h;
        }
        float bx = wx + bag[0] + 0.05f, by = wy - 0.105f, z0 = hz + 0.17f, tall = wear.bagShape == 1 ? 1.3f : 1;
        put(Paint.DAB + 2, bx + 0.012f, by - 0.012f, z0, 0.1f, 1, 0.16f * tall, 0.115f, sack[0], sack[1], 0.4f);
        put(Paint.KNIFE + 2, bx, by, z0 + 0.01f, bag[0], 1, 0.14f * tall, 0.10f, sack[2], sack[1], 0.5f);
        put(Paint.RIDGED + 1, bx - 0.02f, by + 0.005f, z0 + 0.02f, bag[0], 1, 0.12f * tall, 0.05f, sack[3], sack[4], 0.55f);
        if (wear.bagShape == 2) for (int i = 0; i < 3; i++) put(Paint.EDGE + i, bx, by - 0.04f + i * 0.035f, z0 + 0.025f, 1, 0.1f, 0.1f, 0.018f, sack[0], sack[1], 0.4f);
        put(Paint.DAB + 3, bx - 0.002f, by + 0.068f * tall, z0 + 0.03f, 1, 0.05f, 0.105f, 0.046f, chalk[3], chalk[4], 0.5f);
        put(Paint.EDGE + 2, bx, by + 0.066f * tall, z0 + 0.04f, 1, 0.05f, 0.07f, 0.02f, chalk[1], chalk[2], 0.4f);
    }

    private void head(Climber c, float cx, float cy, float cz, float s, float o, float dt, float fx, float fy) {
        float dx = fx - cx, dy = fy - cy - 0.2f, d = (float) Math.sqrt(dx * dx + dy * dy) + 0.3f, ease = Math.min(1, dt * 5);
        gazeX += (dx / d - gazeX) * ease;
        gazeY += (dy / d - gazeY) * ease;
        // The neck, then the head: tipped back when looking up, turned when looking aside.
        float hx = cx - s * 0.17f + gazeX * 0.035f, hy = cy + o * 0.185f - Math.max(0, gazeY) * 0.022f, hz = cz + 0.04f + Math.max(0, gazeY) * 0.03f;
        limb(70, cx - s * 0.02f, cy + 0.025f, cz + 0.01f, hx, hy - 0.05f, hz - 0.02f, 0.075f, 0.05f, 0.05f, 0.9f, skin, 2, 3, 1.1f, 0.0f);
        float turn = gazeX, side = turn > 0 ? 1 : -1, face = Math.max(0, Math.abs(turn) - 0.12f);
        // A strip of cheek, an ear and the tip of the nose on the side they look to.
        if (face > 0) {
            put(Paint.DAB + 2, hx + side * (0.045f + 0.03f * face), hy - 0.02f, hz + 0.045f, 0.2f * side, 1, 0.15f, 0.10f, Tint.ramp(skin, side < 0 ? 0.72f : 0.4f), Tint.ramp(skin, side < 0 ? 0.85f : 0.5f), 0.4f);
            put(Paint.DAB + 4, hx + side * (0.088f + 0.026f * face), hy - 0.012f + gazeY * 0.02f, hz + 0.044f, side, 0.1f, 0.036f, 0.026f, skin[3], skin[4], 0.4f);
        }
        float tip = Math.max(-0.2f, gazeY);
        ball(80, hx - side * face * 0.012f, hy + 0.012f, hz + 0.055f, 0.092f, 0.108f, hair, 20, 0.105f, 0.10f, -turn * 0.6f, -0.9f);
        if (face > 0) put(Paint.DAB + 1, hx + side * (0.05f - 0.02f * face), hy - 0.022f, hz + 0.18f, 0.1f, 1, 0.04f, 0.028f, skin[2], skin[1], 0.4f);
        if (wear.head == 0) {
            // A knot of hair, tied with a ribbon.
            float kx = hx - turn * 0.05f + tailX * 0.4f, ky = hy + 0.075f - tip * 0.10f;
            ball(82, kx, ky, hz + 0.18f, 0.052f, 0.048f, hair, 9, 0.065f, 0.16f, 0.6f, 0.4f);
            put(Paint.EDGE + 1, kx, ky - 0.045f, hz + 0.25f, 1, 0.15f, 0.085f, 0.026f, band[2], band[3], 0.5f);
        } else if (wear.head == 1) {
            ball(83, hx, hy + 0.045f - tip * 0.02f, hz + 0.09f, 0.104f, 0.094f, hat, 16, 0.10f, 0.05f, 0, 1);
            put(Paint.RIDGED + 2, hx, hy - 0.012f - tip * 0.03f, hz + 0.22f, 1, -turn * 0.3f, 0.215f, 0.05f, band[2], band[3], 0.5f);
            ball(84, hx - turn * 0.05f, hy + 0.14f - tip * 0.05f, hz + 0.12f, 0.036f, 0.034f, band, 6, 0.045f, 0.05f, 0, 1);
        } else if (wear.head == 2) {
            float y = hy + 0.02f - tip * 0.05f;
            ball(85, hx, y, hz + 0.09f, 0.165f, 0.10f + 0.04f * tip, hat, 22, 0.11f, 0.05f, 1, 0);
            ball(86, hx - turn * 0.02f, y + 0.035f, hz + 0.15f, 0.085f, 0.07f, hat, 9, 0.08f, 0.12f, 1, 0);
            put(Paint.RIDGED + 3, hx - turn * 0.02f, y - 0.0f, hz + 0.26f, 1, 0, 0.165f, 0.036f, band[2], band[1], 0.5f);
        } else if (wear.head == 3) {
            ball(87, hx, hy + 0.035f - tip * 0.02f, hz + 0.10f, 0.112f, 0.105f, hat, 18, 0.12f, 0.10f, 0.2f, 1);
            for (int i = -1; i < 2; i++) put(Paint.EDGE + 1, hx + i * 0.042f, hy + 0.05f - Math.abs(i) * 0.01f, hz + 0.24f, i * 0.25f, 1, 0.085f, 0.022f, hat[0], hat[1], 0.4f);
            put(Paint.RIDGED + 4, hx, hy - 0.045f, hz + 0.23f, 1, 0, 0.19f, 0.032f, band[2], band[3], 0.5f);
        } else if (wear.head == 4) {
            ball(88, hx, hy + 0.045f - tip * 0.02f, hz + 0.09f, 0.10f, 0.082f, hat, 14, 0.10f, 0.05f, 1, 0.2f);
            float kx = hx - turn * 0.04f, ky = hy - 0.02f;
            put(Paint.KNIFE + 1, kx - 0.03f + tailX, ky - 0.055f, hz + 0.21f, -0.35f + tailX * 3, -1, 0.12f, 0.045f, hat[2], hat[3], 0.5f);
            put(Paint.KNIFE + 4, kx + 0.03f + tailX * 1.3f, ky - 0.06f, hz + 0.22f, 0.3f + tailX * 3, -1, 0.13f, 0.045f, hat[1], hat[2], 0.5f);
            put(Paint.DAB, kx, ky, hz + 0.23f, 1, 0, 0.05f, 0.04f, hat[3], hat[4], 0.5f);
        } else if (wear.head == 6) {
            // A flying cap, its goggles pushed round to the back.
            ball(90, hx, hy + 0.03f - tip * 0.02f, hz + 0.09f, 0.102f, 0.102f, hat, 16, 0.11f, 0.05f, 0.2f, 1);
            put(Paint.EDGE + 1, hx, hy + 0.05f, hz + 0.23f, 0, 1, 0.15f, 0.02f, hat[0], hat[1], 0.4f);
            put(Paint.RIDGED + 1, hx, hy + 0.012f - tip * 0.02f, hz + 0.24f, 1, 0.05f, 0.20f, 0.03f, hat[0], hat[1], 0.5f);
            for (int i = -1; i < 2; i += 2) {
                put(Paint.DAB + 2, hx + i * 0.036f, hy + 0.012f - tip * 0.02f, hz + 0.25f, 1, 0, 0.068f, 0.06f, band[1], band[2], 0.7f);
                put(Paint.DAB + 4, hx + i * 0.036f, hy + 0.014f - tip * 0.02f, hz + 0.26f, 1, 0, 0.04f, 0.035f, 0x24506A, 0xBFEDF4, 0.8f);
            }
            put(Paint.KNIFE + 2, hx + tailX * 0.7f, hy - 0.075f, hz + 0.2f, tailX * 4, -1, 0.09f, 0.045f, band[2], band[3], 0.5f);
        } else if (wear.head == 7) {
            // A rain hat with a long brim down the neck.
            float y = hy + 0.015f - tip * 0.04f;
            ball(91, hx, y - 0.02f, hz + 0.09f, 0.135f, 0.095f, hat, 18, 0.11f, 0.02f, 1, 0);
            ball(92, hx - turn * 0.02f, y + 0.045f, hz + 0.15f, 0.09f, 0.08f, hat, 10, 0.085f, 0.12f, 0, 1);
            put(Paint.KNIFE + 3, hx, y - 0.075f, hz + 0.25f, 1, 0, 0.20f, 0.05f, hat[3], hat[4], 0.6f);
            put(Paint.EDGE + 2, hx, y + 0.0f, hz + 0.26f, 1, 0, 0.165f, 0.024f, band[2], band[1], 0.5f);
        } else {
            ball(89, hx, hy + 0.045f - tip * 0.02f, hz + 0.09f, 0.10f, 0.088f, hat, 15, 0.10f, 0.06f, 0, 1);
            // The peak turned backwards.
            put(Paint.RIDGED + 1, hx, hy - 0.03f - tip * 0.02f, hz + 0.23f, 1, 0, 0.17f, 0.055f, hat[2], hat[3], 0.55f);
            put(Paint.DAB + 5, hx, hy + 0.02f, hz + 0.24f, 1, 0, 0.06f, 0.03f, band[3], band[4], 0.4f);
        }
    }

    /** First the shadow on the wall, then the strokes from the wall outwards. */
    private void lay() {
        for (int i = 0; i < n; i++) order[i] = i;
        // Nearly in order already from part to part: a shell sort is enough.
        for (int gap = n / 2; gap > 0; gap = gap == 2 ? 1 : (int) (gap / 2.2f))
            for (int i = gap; i < n; i++) {
                int q = order[i], j = i;
                float v = z[q];
                while (j >= gap && z[order[j - gap]] > v) {
                    order[j] = order[j - gap];
                    j -= gap;
                }
                order[j] = q;
            }
        for (int i = 0; i < n; i++) {
            if (sw[i] < 0.05f || i % 2 == 1) continue;
            float k = Math.min(0.34f, z[i]) * 0.55f;
            paint.stroke(Paint.SOFT, sx[i] + k * 0.62f, sy[i] - k, sc[i], ss[i], sl[i] * 1.5f + 0.05f, sw[i] * 1.8f + 0.05f, 0x140A1E, 0x140A1E, 0.20f, 0);
        }
        for (int k = 0; k < n; k++) {
            int i = order[k];
            paint.stroke(cell[i], sx[i], sy[i], sc[i], ss[i], sl[i], sw[i], one[i], two[i], 1, sr[i]);
        }
    }
}
