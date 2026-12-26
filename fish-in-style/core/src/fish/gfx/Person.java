package fish.gfx;

import fish.sim.*;

/** Whoever holds a rod: hips on the seat, two jointed arms, a head that looks where the fish is. */
public final class Person {
    /** What someone looks like. */
    public static final class Look {
        public String head = "head_beard", hat = "hat_straw", torso = "knit", boat = "boat_plank", rod = "rod_bamboo";

        public Look() { }

        public Look(String head, String hat, String torso, String boat, String rod) {
            this.head = head;
            this.hat = hat;
            this.torso = torso;
            this.boat = boat;
            this.rod = rod;
        }
    }

    public static final float SCALE = 0.84f;
    /** How far a stretched arm brings the fist, from the shoulder. */
    private static final float HAND = 0.99f;
    private final Brush b;
    private final float[] rod = new float[3 * 17];
    /** Smoothed moods. */
    private float nod, lean, cheer, wave, tip, slump;
    /** 1 has won, -1 has lost, 2 shares the prize, 0 goes on fishing. */
    public int mood;
    /** How far the rod is drawn back for a cast, and how much of a fright is left after the line has snapped, 1..0. */
    public float swing, fright;
    private float was = 1, looks = 1, near = 1;

    public Person(Brush b) { this.b = b; }

    private String cloth(String torso) { return torso.equals("knit") ? "knit" : torso.equals("oil") ? "weave" : "fine"; }

    /** Time goes by for the body: where it looks (0..1 down), how hard it pulls, whether it is glad. */
    public void step(float look, float pull, float glad, float dt) {
        fright = Math.max(0, fright - dt / 0.55f);
        nod += (look - nod) * U.ease(6, dt);
        lean += (pull - lean) * U.ease(8, dt);
        cheer += (glad - cheer) * U.ease(7, dt);
        wave += ((mood == 1 ? 1 : 0) - wave) * U.ease(5, dt);
        tip += ((mood == 2 ? 1 : 0) - tip) * U.ease(4, dt);
        slump += ((mood == -1 ? 1 : 0) - slump) * U.ease(2.5f, dt);
    }

    /**
     * hx, hy: the hips. tipX, tipY the rod's tip now, freeX, freeY where it would be without a load; reach 0 holds no rod.
     */
    public void draw(Look l, float hx, float hy, float side, float tipX, float tipY, float freeX, float freeY, float time, float gain, boolean legs) {
        float k = SCALE, d = side >= 0 ? 1 : -1, wide = Math.max(0.62f, U.abs(side)) * d, breath = 0.012f * U.sin(time * 1.7f);
        float a = (0.10f - 0.34f * lean - 0.08f * cheer + 0.24f * slump - 0.20f * swing - 0.30f * fright * fright) + breath;
        float raised = Math.max(0, swing);
        // Turning round, the head goes first and the body follows; the arms come in front of the chest and look shorter.
        if (U.abs(side - was) > 0.0005f) looks = side > was ? 1 : -1;
        was = side;
        float headWide = U.abs(side) > 0.75f ? wide : Math.max(0.62f, U.abs(side)) * looks, hd = headWide < 0 ? -1 : 1;
        near = 0.45f + 0.55f * U.sat(U.abs(side) * 1.3f);
        // Leaning turns the trunk about the hips.
        float ca = U.cos(a), sa = U.sin(a), th = 1.05f * k;
        float neckX = hx + (sa * 0.90f * k + 0.03f * k) * side, neckY = hy - ca * 0.90f * k;
        float shX = hx + sa * 0.74f * k * wide, shY = hy - ca * 0.74f * k;
        String c = cloth(l.torso);
        // Hands: low and close at rest, drawn up to the chest under load.
        float gx = hx + (0.52f + 0.10f * nod - 0.12f * lean - 0.24f * raised) * k * side, gy = hy - (0.36f + 0.16f * lean + 0.05f * U.sin(time * 1.3f) * (1 - lean) + 0.50f * raised) * k;
        float ux = freeX - gx, uy = freeY - gy, ul = Math.max(0.1f, U.len(ux, uy));
        ux /= ul;
        uy /= ul;
        float bx = gx - ux * 0.30f * k, by = gy - uy * 0.30f * k;
        float fx = gx + ux * 0.14f * k, fy = gy + uy * 0.14f * k;
        if (legs) {
            for (int i = 0; i < 2; i++) {
                b.tone(gain * (i == 0 ? 0.72f : 0.95f), 1);
                float ang = 0.10f + 0.06f * i, kx = hx + (0.48f + 0.05f * i) * k * d, ky = hy + 0.02f * k + ang * 0.4f, swing = 0.10f * U.sin(time * 1.1f + i * 1.9f);
                b.print("shin", kx, ky, 0.42f * k, 0.12f, 0.36f, (1.45f + swing) * d, d);
                b.print("thigh", hx, hy - 0.04f * k, 0.34f * k, 0.14f, 0.5f, ang * d, d);
            }
        }
        // The far hand: on the rod, waving the hat, or lifting it a little to the other boat. Behind the head, so the face stays free.
        float swung = U.sin(time * 6.3f), greet = U.sat(U.sin(time * 1.5f) * 1.8f + 0.5f), up = Math.max(wave, tip);
        fx = U.mix(fx, neckX + (0.36f + 0.17f * swung) * k * wide, wave);
        fy = U.mix(fy, neckY - (0.86f - 0.05f * swung) * k, wave);
        fx = U.mix(fx, neckX + 0.31f * k * wide, tip);
        fy = U.mix(fy, neckY - (0.45f + 0.18f * greet) * k, tip);
        float ax = shX + 0.04f * k * wide, ay = shY + 0.02f * k, al = Math.max(0.01f, U.len(fx - ax, fy - ay)), reach = Math.min(al, HAND * k) / al;
        b.tone(gain * U.mix(0.72f, 0.86f, up), 1);
        arm(c, ax, ay, fx, fy, k, d);
        b.tone(gain, 1);
        b.print("torso_" + l.torso, hx, hy, th, 0.485f, 0.95f, a * d, wide);
        rod(l.rod, bx, by, freeX, freeY, tipX, tipY, 0.052f, gain);
        // The reel.
        b.tone(0.3f, 0.9f);
        b.print("dot", gx + ux * 0.02f - uy * 0.0f, gy + 0.13f * k, 0.27f * k, 0.5f, 0.5f, 0, 1);
        b.tone(gain, 1);
        b.print("ring", gx + ux * 0.02f, gy + 0.13f * k, 0.28f * k, 0.5f, 0.5f, 0, 1);
        float turn = (0.10f + 0.42f * nod - 0.30f * cheer) * d - 0.4f * a * d + 0.30f * slump * d;
        turn *= d * hd;
        // The near hand: on the rod, or under a heavy head.
        float nx = bx, ny = by + 0.02f;
        nx = U.mix(nx, neckX + (0.20f + 0.30f * slump) * k * wide, slump);
        ny = U.mix(ny, neckY + 0.04f * k, slump);
        float off = l.hat == null ? 0 : U.step(0.25f, 0.85f, wave);
        // Where the hand really gets to; it holds the brim.
        float ha = (0.35f + 0.30f * swung) * d, tx = ax + (fx - ax) * reach, ty = ay + (fy - ay) * reach;
        head(l, neckX, neckY, k, headWide, turn, gain, off, tx + (0.22f * U.cos(ha) * d) * k, ty + 0.22f * k * U.sin(ha) * d - 0.02f * k, ha, (0.18f * greet * tip + 0.30f * U.sin(U.PI * U.sat(fright * 1.3f - 0.3f))) * k);
        arm(c, shX - 0.05f * k * wide, shY + 0.04f * k, nx, ny, k, d);
    }

    public void head(Look l, float x, float y, float k, float wide, float turn, float gain) { head(l, x, y, k, wide, turn, gain, 0, 0, 0, 0, 0); }

    /** off 0..1: how far the hat has gone from the head to a hand at hx, hy; up: how high it is lifted. */
    private void head(Look l, float x, float y, float k, float wide, float turn, float gain, float off, float hx, float hy, float ha, float up) {
        b.tone(gain, 1);
        float hs = 0.86f * k, c = U.cos(turn), s = U.sin(turn), sd = wide < 0 ? -1 : 1;
        // Prints have the neck at (.43, .90) and take a hat at (.45, .34).
        Assets.Print p = Assets.get(l.head);
        float pw = p.w / p.h;
        // A face for the moment: glad to be out, or down after a loss or a broken line.
        b.print(slump > 0.35f || fright > 0.05f ? l.head + "_low" : l.head, x, y + 0.10f * k, hs, 0.43f / pw, 0.92f, turn, wide);
        if (l.hat == null) return;
        boolean cat = l.head.equals("head_cat"), heron = l.head.equals("head_heron"), walrus = l.head.equals("head_walrus");
        float ox = (cat ? 0.0f : heron ? 0.06f : -0.01f) * hs * wide, oy = -(cat ? 0.63f : heron ? 0.655f : walrus ? 0.62f : 0.60f) * hs, size = (heron ? 0.52f : cat ? 0.66f : 0.76f) * k;
        b.print(l.hat, U.mix(x + ox * c - oy * s, hx, off), U.mix(y + 0.10f * k + ox * s + oy * c - up, hy, off), size, 0.5f, 0.77f, U.mix(turn - 0.06f * sd, ha, off), wide);
    }

    private void arm(String cloth, float sx, float sy, float hx, float hy, float k, float d) {
        float up = 0.50f * k * near, lo = 0.50f * k * near, dx = hx - sx, dy = hy - sy, l = U.clamp(U.len(dx, dy), 0.12f, (up + lo) * 0.995f), at = U.atan2(dy, dx);
        float bend = (float) Math.acos(U.clamp((up * up + l * l - lo * lo) / (2 * up * l), -1, 1));
        // Elbows point down and back.
        float a = at + bend * d, ex = sx + U.cos(a) * up, ey = sy + U.sin(a) * up, f = U.atan2(hy - ey, hx - ex);
        b.print("fore_" + cloth, ex, ey, 0.34f * k * near, 0.13f, 0.5f, d > 0 ? f : f + U.PI, d);
        b.print("upper_" + cloth, sx, sy, 0.36f * k * near, 0.17f, 0.5f, d > 0 ? a : a + U.PI, d);
    }

    /** From the butt to the tip, bent as far as the load has moved the tip. */
    public void rod(String name, float bx, float by, float freeX, float freeY, float tipX, float tipY, float half, float gain) {
        float cx = bx + (freeX - bx) * 0.66f, cy = by + (freeY - by) * 0.66f;
        for (int i = 0; i <= 16; i++) {
            float t = i / 16f, u = 1 - t;
            rod[i * 3] = u * u * bx + 2 * u * t * cx + t * t * tipX;
            rod[i * 3 + 1] = u * u * by + 2 * u * t * cy + t * t * tipY;
            rod[i * 3 + 2] = half * (1 - 0.55f * t);
        }
        b.tone(gain, 1);
        b.strip(name, rod, 17, 1, 1);
    }
}
