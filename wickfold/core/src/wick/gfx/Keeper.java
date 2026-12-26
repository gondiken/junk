package wick.gfx;

/** The old shepherd who waits at the fold: raises the lantern for every sheep that comes home. */
public final class Keeper {
    private final Art.Piece cloak, head, up, low, hand, boot, crook, lamp;
    private float t, raise, nod, face = 1, jump, sway;
    public float faceTo = 1;
    /** The colour of the coat. */
    public int tint = -1;
    /** Seconds of cheering left; sorrow bows the head. */
    public float cheer, sorrow, greet;

    public Keeper(Art art) {
        cloak = art.get("man.cloak");
        head = art.get("man.head");
        up = art.get("man.up");
        low = art.get("man.low");
        hand = art.get("man.hand");
        boot = art.get("man.boot");
        crook = art.get("man.crook");
        lamp = art.get("lamp.1");
    }

    public void step(float dt) {
        t += dt;
        cheer = Math.max(0, cheer - dt);
        greet = Math.max(0, greet - dt);
        float want = cheer > 0 ? 1 : greet > 0 ? 0.75f : 0.18f;
        raise += (want - raise) * Math.min(1, dt * 7);
        nod += ((sorrow > 0 ? 0.35f : greet > 0 ? 0.12f * (float) Math.sin(t * 9) : 0.03f * (float) Math.sin(t * 1.1)) - nod) * Math.min(1, dt * 8);
        face += (faceTo - face) * Math.min(1, dt * 10);
        jump = cheer > 0 ? Math.abs((float) Math.sin(t * 6.5)) * 0.16f * Math.min(1, cheer) : jump * Math.max(0, 1 - dt * 8);
        sway += ((float) Math.sin(t * 0.8) * 0.02f - sway) * Math.min(1, dt * 4);
    }

    private Brush b;
    private float ox, oy, kx, k;

    private void at(Art.Piece p, float x, float y, float turn) {
        float c = (float) Math.cos(turn), q = (float) Math.sin(turn);
        b.piece(p, c * kx, q * k, -q * kx, c * k, ox + x * kx, oy + y * k, p == cloak || p == up || p == low ? tint : -1);
    }

    private float jx, jy;

    /** An arm from a shoulder with two angles; leaves the hand's place in jx, jy. */
    private void arm(float x, float y, float a, float e) {
        float ex = x - 0.27f * (float) Math.sin(a), ey = y + 0.27f * (float) Math.cos(a);
        jx = ex - 0.24f * (float) Math.sin(e);
        jy = ey + 0.24f * (float) Math.cos(e);
        at(low, ex, ey, e);
        at(up, x, y, a);
    }

    public void draw(Brush brush, float px, float py, float s) {
        b = brush;
        k = s;
        float f = Math.abs(face) < 0.12f ? 0.12f * faceTo : face;
        kx = s * f;
        ox = px;
        oy = py;
        float j = -jump;
        at(boot, -0.13f, -0.035f + j * 0.9f, 0);
        at(boot, 0.09f, -0.035f + j, jump > 0.02f ? -0.2f : 0);
        // The far arm leans on the crook.
        arm(0.05f, -1.02f + j, -0.55f, -1.25f);
        float cx = jx, cy = jy;
        at(crook, cx + 0.02f, cy - 0.10f, 0.03f + sway * 0.5f);
        at(hand, cx, cy - 0.02f, -1.35f);
        at(cloak, 0, -1.13f + j, sway);
        at(head, 0.02f + sway * -0.5f, -1.27f + j + 0.01f * (float) Math.sin(t * 2), nod + sway);
        float a = -0.35f - raise * 1.55f, e = -0.85f - raise * 1.35f + 0.05f * (float) Math.sin(t * 1.7);
        arm(-0.05f, -1.02f + j, a, e);
        float hx = jx, hy = jy;
        at(lamp, hx - 0.03f * (float) Math.sin(e), hy + 0.05f * (float) Math.cos(e), 0.10f * (float) Math.sin(t * 2.3) + (cheer > 0 ? 0.25f * (float) Math.sin(t * 9) : 0));
        at(hand, hx, hy, e);
        b = null;
    }
}
