package wick.gfx;

/** A four-legged (or two-legged) puppet: feet stay where they are put down, joints follow, and it turns round by turning over, as puppets do. */
public final class Puppet {
    // Built from the pieces of one animal.
    private final Art.Piece body, back, head, jaw, ear, up, low, foot, hup, hlow, tail, horn, wing, neck;
    private final boolean dog, goose;
    public final float size, leg;
    private final float hipF, hipB, tall, l1, l2, h1, h2, long0, long1;

    // How it stands now.
    private boolean set;
    private float phase, face = 1, faceTo = 1, crouch, pitch, headTurn, headX, headY, look = 1, lift, run, tailTurn, slope, breath, down;
    private final float[] fx = new float[4], fy = new float[4], fl = new float[4], sx = new float[4], sy = new float[4];
    private final boolean[] swing = new boolean[4];
    private final float seed;
    private float turned = 9, wants, looked = 9, minded;

    // What the game asks of it.
    /** 0 stands, 1 creeps low, 2 lies. */
    public float low01;
    public boolean eats, watches;
    public float watchX;
    public float bleat, joy, hop, stamp, wag, pant, swim;
    public Art.Piece wearNeck, wearHead;
    public int tint = -1;
    /** A colour over all of it, and how strongly. */
    public int wash;
    public boolean stands;
    /** Walks backwards, pulling. */
    public boolean backs;
    /** Head down in full run; and thrown over: seconds until it gets up. */
    public boolean butts;
    /** The big bell of the one they all follow. */
    public Art.Piece bell;
    public float dazed;

    private final Art.Piece star;

    public Puppet(Art art, String name, float size, float leg, float seed) {
        this.size = size;
        star = art.get("blob");
        this.leg = leg;
        this.seed = seed * 6.283f;
        dog = art.has(name + ".front");
        goose = art.has(name + ".neck");
        body = art.get(name + (dog ? ".front" : ".body"));
        back = dog ? art.get(name + ".back") : null;
        head = art.get(name + ".head");
        jaw = dog ? art.get(name + ".jaw") : null;
        ear = goose ? null : art.get(name + ".ear");
        up = art.get(name + (dog ? ".foreup" : ".up"));
        low = art.get(name + (dog ? ".forelow" : ".low"));
        hup = dog ? art.get(name + ".hindup") : up;
        hlow = dog ? art.get(name + ".hindlow") : low;
        foot = art.get(name + (dog ? ".paw" : ".foot"));
        tail = goose ? null : art.get(name + ".tail");
        horn = art.has(name + ".horn") ? art.get(name + ".horn") : null;
        wing = goose ? art.get(name + ".wing") : null;
        neck = goose ? art.get(name + ".neck") : null;
        hipF = dog ? 0.20f : goose ? 0.04f : 0.23f;
        hipB = dog ? -0.30f : goose ? -0.04f : -0.27f;
        l1 = dog ? 0.215f * leg : goose ? 0.10f : name.equals("goat") ? 0.24f : 0.20f;
        l2 = dog ? 0.215f * leg : goose ? 0.10f : name.equals("goat") ? 0.24f : 0.21f;
        h1 = dog ? 0.22f * leg : l1;
        h2 = dog ? 0.245f * leg : l2;
        tall = dog ? 0.60f * leg + 0.02f : goose ? 0.40f : name.equals("goat") ? 0.64f : 0.58f;
        long0 = dog ? 0.75f : goose ? 0.30f : 0.52f;
        long1 = dog ? 0.30f : goose ? 0.22f : 0.26f;
    }

    private static float ease(float a, float b, float k) { return a + (b - a) * Math.min(1, k); }

    /** Which way it looks: -1 or 1. */
    public float facing() { return faceTo; }
    public void turnTo(float f) { faceTo = f; }
    public void still() { set = false; }

    public void step(float x, float y, float vx, float vy, float dt) {
        float v = (float) Math.sqrt(vx * vx + vy * vy) / size;
        if (!set) {
            set = true;
            for (int i = 0; i < 4; i++) {
                fx[i] = x + rest(i) * size * faceTo;
                fy[i] = y + side(i);
            }
            face = faceTo;
        }
        // Turning over takes a moment's conviction, so that a flock does not flicker.
        turned += dt;
        if (!backs && dazed <= 0 && Math.abs(vx) > 0.3f && Math.abs(vx) > Math.abs(vy) * 0.45f && vx * faceTo < 0) wants += dt * (1 + Math.abs(vx)); else wants = 0;
        if (wants > (dog ? 0.10f : 0.28f) && turned > (dog ? 0.25f : 0.7f)) {
            faceTo = -faceTo;
            // It turns to where it was looking.
            look = 1;
            looked = 0;
            turned = wants = 0;
        }
        face = faceTo > face ? Math.min(faceTo, face + dt * 9) : Math.max(faceTo, face - dt * 9);
        run = ease(run, v, dt * 8);
        float stride = long0 + long1 * run;
        if (dog && run > 3.5f) stride += 0.12f * (run - 3.5f);
        phase = (phase + v * dt / stride) % 1;
        float gallop = Math.max(0, Math.min(1, (run - (dog ? 3.4f : 2.4f)) / 1.2f)), duty = run < 1.4f ? 0.64f : 0.64f - 0.22f * Math.min(1, (run - 1.4f) / 2) - 0.08f * gallop;
        boolean walks = v > 0.12f;
        float ux = v > 0.01f ? vx / (v * size) : 0, uy = v > 0.01f ? vy / (v * size) : 0;
        for (int i = 0; i < 4; i++) {
            float hx = x + rest(i) * size * faceTo, hy = y + side(i);
            if (walks) {
                float p = (phase + offset(i, gallop) + 1) % 1, ahead = stride * duty * 0.5f * size;
                if (p < duty) {
                    if (swing[i]) {
                        swing[i] = false;
                        fx[i] = hx + ux * ahead;
                        fy[i] = hy + uy * ahead;
                    }
                    fl[i] = 0;
                    // A turn can leave a foot behind: then it steps early.
                    if (Math.hypot(fx[i] - hx, fy[i] - hy) > ahead + 0.30f * size) {
                        fx[i] = ease(fx[i], hx, dt * 14);
                        fy[i] = ease(fy[i], hy, dt * 14);
                    }
                } else {
                    if (!swing[i]) {
                        swing[i] = true;
                        sx[i] = fx[i] - x;
                        sy[i] = fy[i] - y;
                    }
                    float t = (p - duty) / (1 - duty), q = t * t * (3 - 2 * t), left = (1 - t) * (1 - duty) * stride * size;
                    fx[i] = x + sx[i] + (hx - x + ux * ahead - sx[i]) * q;
                    fy[i] = y + sy[i] + (hy - y + uy * ahead - sy[i]) * q;
                    fl[i] = (float) Math.sin(Math.PI * t) * (0.07f + 0.035f * Math.min(4, run)) * (goose ? 0.6f : 1);
                }
            } else {
                // Shuffles its feet under itself.
                swing[i] = false;
                float d = (float) Math.hypot(fx[i] - hx, fy[i] - hy);
                fl[i] = Math.min(0.06f, d * 0.3f);
                fx[i] = ease(fx[i], hx, dt * 9);
                fy[i] = ease(fy[i], hy, dt * 9);
            }
        }
        slope = ease(slope, Math.max(-0.17f, Math.min(0.17f, vy * 0.05f)), dt * 7);
        float bounce = (float) Math.sin((phase * 2 + 0.1f) * 2 * Math.PI) * (0.012f + 0.006f * Math.min(run, 5)) * Math.min(1, run);
        float leap = gallop * (float) Math.sin(phase * 2 * Math.PI);
        lift = bounce * (1 - gallop) + leap * 0.045f;
        pitch = ease(pitch, leap * 0.10f + slope, dt * 25);
        crouch = ease(crouch, low01, dt * 7);
        breath += dt;
        float wantTurn, wantX = 0, wantY = 0;
        boolean over = false;
        if (butts) {
            wantTurn = 0.80f;
            wantX = 0.03f;
            wantY = 0.17f;
        } else if (eats && run < 0.5f) {
            wantTurn = 0.95f + 0.10f * (float) Math.sin(breath * 5.5 + seed);
            wantX = 0.03f;
            wantY = dog ? 0.1f : 0.23f;
        } else {
            wantTurn = 0.05f * (float) Math.sin(breath * 0.9 + seed) + (watches ? -0.12f : 0.02f) + (run > 2 && !dog ? -0.10f : 0);
            if (dog) wantTurn += crouch * 0.10f + 0.05f * run * 0.2f;
            wantY = watches ? -0.03f : 0;
            // Over its shoulder; and not back again at once, or a whole flock's heads would flutter.
            over = watches && run < 0.7f && (watchX - x) * faceTo < (look < 0 ? 0.3f : -0.7f);
        }
        looked += dt;
        if (over != look < 0) minded += dt; else minded = 0;
        if (minded > 0.12f && looked > 0.7f + 0.09f * seed) {
            look = over ? -1 : 1;
            looked = minded = 0;
        }
        if (bleat > 0) {
            bleat = Math.max(0, bleat - dt * 1.8f);
            wantTurn -= 0.35f * (float) Math.sin(bleat * Math.PI);
        }
        headTurn = ease(headTurn, wantTurn, dt * 9);
        headX = ease(headX, wantX, dt * 8);
        headY = ease(headY, wantY, dt * 8);
        down = ease(down, look, dt * 12);
        tailTurn = ease(tailTurn, dog ? run > 3 ? 0.35f : crouch > 0.5f ? -0.65f : -0.25f : 0, dt * 6);
        stamp = Math.max(0, stamp - dt);
        joy = Math.max(0, joy - dt);
    }

    private float rest(int i) { return i == 0 ? hipF + 0.05f : i == 1 ? hipF - (goose ? 0.0f : 0.06f) : i == 2 ? hipB + 0.03f : hipB - 0.07f; }
    /** The far pair stands a little higher on the screen. */
    private float side(int i) { return (i % 2 == 0 ? -0.07f : 0.03f) * size; }

    private float offset(int i, float gallop) {
        float walk = i == 0 ? 0 : i == 1 ? 0.5f : i == 2 ? 0.75f : 0.25f, trot = i == 0 || i == 3 ? 0 : 0.5f, race = i == 0 ? 0 : i == 1 ? 0.12f : i == 2 ? 0.52f : 0.42f;
        if (goose) return i % 2 == 0 ? 0 : 0.5f;
        float t = Math.max(0, Math.min(1, (run - 1.1f) / 0.6f));
        float a = i == 2 ? walk + (trot - walk) * t : i == 3 ? walk + (trot - walk) * t : walk;
        return a + (race - a) * gallop;
    }

    // ---- Drawing -----------------------------------------------------------------------------------------------------------

    private Brush b;
    private float ox, oy, kx, k, rc, rs;

    /** Puts a piece at a place in the animal's own units, turned. */
    private void at(Art.Piece p, float x, float y, float turn, float flip) {
        float c = (float) Math.cos(turn), q = (float) Math.sin(turn);
        b.piece(p, c * flip * kx, q * flip * k, -q * kx, c * k, ox + x * kx, oy + y * k, tint);
    }

    private float tx, ty;

    /** Turns a point of the body with the body. */
    private void body(float x, float y) {
        tx = x * rc - y * rs;
        ty = x * rs + y * rc;
    }

    private void leg(int i, float hx, float hy, float x, float y, float s) {
        boolean front = i < 2;
        float a = front ? l1 : h1, c = front ? l2 : h2, bend = front ? 1 : -1;
        if (goose) bend = -1;
        float lx = (fx[i] - x) * Math.signum(face == 0 ? 1 : face) / size, ly = (fy[i] - y) * View.FLAT / size - fl[i] - 0.03f;
        if (crouch > 1.05f) {
            // Lying: the forelegs reach out in front, the hind ones fold.
            float t = crouch - 1;
            lx = lx + (front ? 0.24f * t : 0.10f * t);
        }
        if (swim > 0) ly = ease(ly, hy + 0.18f, swim);
        if (hop > 0) {
            float t = (float) Math.sin(Math.PI * hop);
            lx += (front ? 0.20f : -0.22f) * t;
            ly = ease(ly, hy + 0.20f, t * 0.8f);
        }
        if (stamp > 0 && i == 1) ly -= 0.10f * Math.max(0, (float) Math.sin(stamp * 14));
        float dx = lx - hx, dy = ly - hy, d = (float) Math.sqrt(dx * dx + dy * dy), most = (a + c) * 0.998f, least = Math.abs(a - c) + 0.03f;
        if (d > most) {
            dx *= most / d;
            dy *= most / d;
            d = most;
        }
        if (d < least) d = least;
        double u = Math.atan2(dy, dx), q = Math.acos(Math.max(-1, Math.min(1, (a * a + d * d - c * c) / (2 * a * d)))) * bend, r = u + q;
        float jx = hx + a * (float) Math.cos(r), jy = hy + a * (float) Math.sin(r), ex = hx + dx, ey = hy + dy;
        at(foot, ex, ey, fl[i] > 0.01f ? fl[i] * 3.2f * (front ? 1 : 1.2f) : 0, 1);
        at(front ? low : hlow, jx, jy, (float) (Math.atan2(ey - jy, ex - jx) - Math.PI / 2), 1);
        at(front ? up : hup, hx, hy, (float) (r - Math.PI / 2), 1);
    }

    /** Draws it standing at a place on the screen; x and y are where it is in the land, s pixels to a unit. */
    public void draw(Brush brush, float px, float py, float x, float y, float s) {
        b = brush;
        k = s * size;
        float f = Math.abs(face) < 0.12f ? 0.12f * (faceTo) : face;
        kx = k * f;
        ox = px;
        float air = hop > 0 ? (float) Math.sin(Math.PI * hop) * 0.62f : 0;
        if (joy > 0) air += Math.abs((float) Math.sin(joy * 7 + seed)) * 0.22f * Math.min(1, joy);
        oy = py - air * k;
        float turn = pitch + (hop > 0 ? (0.5f - hop) * -0.7f * -1 : 0);
        // Heels over head, and down on its belly.
        if (dazed > 0) turn = hop > 0 ? -1.15f * (float) Math.sin(Math.PI * hop) : 0;
        if (stands) turn = 0;
        int was = brush.wash;
        if (wash != 0) brush.wash = wash;
        rc = (float) Math.cos(turn);
        rs = (float) Math.sin(turn);
        float c1 = Math.min(1, crouch), c2 = Math.max(0, crouch - 1), high = tall * (1 - 0.24f * c1 - 0.42f * c2) + lift + 0.004f * (float) Math.sin(breath * 2.4 + seed);
        if (swim > 0) high = ease(high, tall * 0.35f, swim);
        if (dog) hound(x, y, high, turn, c1, c2);
        else if (goose) bird(x, y, high, turn);
        else woolly(x, y, high, turn);
        brush.wash = was;
        if (dazed > 0 && hop <= 0) {
            // Stars go round its head.
            float hx = px + kx * 0.45f, hy = oy - k * 0.72f, in = Math.min(1, dazed * 4);
            brush.own = 0.9f;
            for (int i = 0; i < 4; i++) {
                float a = breath * 5 + i * 1.571f, q = k * (0.40f + 0.08f * (float) Math.sin(a)) * in;
                float qx = hx + k * 0.34f * (float) Math.cos(a), qy = hy + k * 0.11f * (float) Math.sin(a);
                // A spark with four points.
                brush.piece(star, q, 0, 0, q, qx, qy, 0x60A03000);
                brush.piece(star, q, 0, 0, q * 0.26f, qx, qy, 0xFFFFE060);
                brush.piece(star, q * 0.26f, 0, 0, q, qx, qy, 0xFFFFE060);
                brush.piece(star, q * 0.5f, 0, 0, q * 0.5f, qx, qy, 0xFFFFFFE0);
            }
            brush.own = 0;
        }
        b = null;
    }

    private void woolly(float x, float y, float high, float turn) {
        body(hipF + 0.02f, 0.17f);
        float ax = tx, ay = ty - high;
        body(hipB + 0.02f, 0.17f);
        float bx = tx, by = ty - high;
        leg(0, ax + 0.03f, ay, x, y, 1);
        leg(2, bx + 0.03f, by, x, y, 1);
        body(-0.47f, -0.05f);
        at(tail, tx, ty - high, turn + 0.10f * (float) Math.sin(breath * (joy > 0 ? 22 : 3) + seed), 1);
        leg(1, ax - 0.03f, ay, x, y, 1);
        leg(3, bx - 0.03f, by, x, y, 1);
        at(body, 0, -high, turn, 1);
        if (wearNeck != null) {
            body(0.38f, -0.06f);
            at(wearNeck, tx, ty - high, turn, 1);
        }

        body(0.43f + headX, -0.13f + headY);
        float t = turn + headTurn, hx = tx, hy = ty - high, c = (float) Math.cos(t), q = (float) Math.sin(t), f = Math.abs(down) < 0.15f ? 0.15f : down;
        at(head, hx, hy, t * f, f);
        if (bell != null) {
            // It swings with every step.
            body(0.40f, 0.10f);
            float swing = 0.30f * Math.min(1, run) * (float) Math.sin(phase * 4 * Math.PI) + 0.05f * (float) Math.sin(breath * 2 + seed);
            b.own = Math.max(b.own, 0.35f);
            float ok = k, okx = kx, bx0 = ox, by0 = oy;
            ox += tx * kx;
            oy += (ty - high + 0.09f) * k;
            k *= 0.78f;
            kx *= 0.78f;
            at(bell, 0, 0, swing, 1);
            k = ok;
            kx = okx;
            ox = bx0;
            oy = by0;
            b.own = 0;
        }
        // The ear hangs back, and flicks now and then.
        float flick = (float) Math.max(0, Math.sin(breath * 1.3 + seed * 3) - 0.93) * 5 * (float) Math.sin(breath * 30);
        float ex = 0.02f, ey = -0.075f;
        if (horn != null) at(horn, hx + (0.035f * c + 0.13f * q) * f, hy - 0.13f * c + 0.035f * q, t * f, f);
        at(ear, hx + (ex * c - ey * q) * f, hy + ex * q + ey * c, t + 2.75f + flick * 0.35f + (watches ? 0.45f : 0), f);
        if (wearHead != null) at(wearHead, hx + (0.055f * c + 0.20f * q) * f, hy - 0.20f * c + 0.055f * q, t * f, f);
    }

    private void bird(float x, float y, float high, float turn) {
        leg(0, 0.05f, -high + 0.20f, x, y, 1);
        leg(1, 0.0f, -high + 0.20f, x, y, 1);
        float waddle = 0.07f * (float) Math.sin(phase * 2 * Math.PI) * Math.min(1, run);
        float n = headTurn * 0.6f + waddle + (run > 1.2f ? 0.35f : 0) + (eats ? 1.0f : 0) * Math.min(1, Math.max(0, headY * 4)), c = (float) Math.cos(n), q = (float) Math.sin(n);
        at(neck, 0.26f, -high - 0.02f, n, 1);
        at(body, 0, -high, turn + waddle, 1);
        float hx = 0.26f + 0.045f * c + 0.43f * q, hy = -high - 0.02f - 0.43f * c + 0.045f * q;
        at(head, hx, hy, headTurn * 0.4f + (eats ? 0.7f * Math.min(1, Math.max(0, headY * 4)) : 0), down < 0 ? -1 : 1);
        float flap = run > 1.6f || joy > 0 ? (float) Math.sin(breath * 26) * 0.5f + 0.4f : 0;
        at(wing, 0.10f, -high - 0.03f, turn + waddle + flap, 1);
        if (wearHead != null) at(wearHead, hx + 0.02f, hy - 0.07f, 0, 0.9f);
    }

    private void hound(float x, float y, float high, float turn, float c1, float c2) {
        // A racing back bends and stretches.
        float bend = Math.max(0, Math.min(1, (run - 3.4f) / 1.2f)) * (float) Math.sin(phase * 2 * Math.PI + 0.9) * 0.20f;
        float hf = -high + 0.02f + c1 * 0.02f, hb = -high + 0.02f - c1 * 0.035f * (1 - c2);
        body(0.05f, 0);
        float fxx = tx, fyy = ty + hf, ft = turn + bend * 0.6f + c1 * 0.05f;
        body(-0.13f, 0);
        float bxx = tx, byy = ty + hb, bt = turn - bend + c1 * 0.03f;
        float cf = (float) Math.cos(ft), qf = (float) Math.sin(ft), cb = (float) Math.cos(bt), qb = (float) Math.sin(bt);
        float ax = fxx + 0.15f * cf - 0.10f * qf, ay = fyy + 0.15f * qf + 0.10f * cf, hx = bxx - 0.17f * cb - 0.06f * qb, hy = byy - 0.17f * qb + 0.06f * cb;
        leg(0, ax + 0.04f, ay, x, y, 1);
        leg(2, hx + 0.05f, hy, x, y, 1);
        float w = wag * 0.45f * (float) Math.sin(breath * 17) + 0.05f * (float) Math.sin(breath * 2 + seed);
        at(tail, bxx - 0.29f * cb + 0.04f * qb, byy - 0.29f * qb - 0.04f * cb, bt + tailTurn + w, 1);
        at(back, bxx, byy, bt, 1);
        leg(3, hx, hy, x, y, 1);
        at(body, fxx, fyy, ft, 1);
        leg(1, ax - 0.03f, ay, x, y, 1);
        // The neck stretches forward when it creeps.
        float nx = 0.32f + 0.06f * c1 + headX, ny = -0.17f + 0.13f * c1 - 0.03f * c2 + headY, px = fxx + nx * cf - ny * qf, py = fyy + nx * qf + ny * cf;
        if (wearNeck != null) at(wearNeck, px - 0.03f * cf - 0.08f * qf, py + 0.08f * cf - 0.03f * qf, ft + c1 * -0.15f, 1);
        float t = headTurn + ft * 0.4f, c = (float) Math.cos(t), q = (float) Math.sin(t), f = Math.abs(down) < 0.15f ? 0.15f : down;
        float open = pant * (0.16f + 0.10f * (float) Math.sin(breath * 15)) + 0.02f;
        at(jaw, px + (0.13f * c - 0.045f * q) * f, py + 0.13f * q + 0.045f * c, (t + open) * f, f);
        at(head, px, py, t * f, f);
        at(ear, px + (-0.0f * c + 0.105f * q) * f, py - 0.105f * c, (t - 0.18f - 0.5f * Math.min(1, run / 6) + (watches ? 0.1f : 0) + 0.05f * (float) Math.sin(breath * 1.7 + seed)) * f, f);
        if (wearHead != null) at(wearHead, px + (0.03f * c + 0.17f * q) * f, py - 0.17f * c + 0.03f * q, t * f, f);
    }
}
