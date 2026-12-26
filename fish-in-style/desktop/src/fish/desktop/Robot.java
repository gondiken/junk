package fish.desktop;

import fish.game.App;
import fish.sim.*;

/** Test players. They see only what a person sees, late, and move an unsteady finger. */
public final class Robot {
    public static final int LAZY = 0, MASHER = 1, NOVICE = 2, GOOD = 3, TIMID = 4, CLUMSY = 5, TIMER = 6;
    public static final String[] NAMES = {"lazy", "masher", "novice", "good", "timid", "clumsy", "timer"};
    final int type;
    final float late, shake;
    final java.util.Random r;
    float wait, wantX, wantY, fx, fy, up, still;
    boolean down;
    private int bolt = -1, stub;
    private float plan = -9, sawX, sawY;
    public int casts;

    public Robot(int type, int seed) {
        this.type = type;
        r = new java.util.Random(seed * 77 + type);
        late = type == GOOD ? 0.24f : type == NOVICE ? 0.42f : type == CLUMSY ? 0.62f : 0.35f;
        shake = type == GOOD ? 0.05f : type == CLUMSY ? 0.38f : 0.14f;
    }

    void to(Pond p, float x, float y, float dt) {
        // The finger glides, at most 9 units a second.
        float dx = x - fx, dy = y - fy, l = U.len(dx, dy), m = Math.min(l, 9 * dt);
        if (l > 0.0001f) { dx *= m / l; dy *= m / l; fx += dx; fy += dy; if (glass == null) p.you.drag(dx, dy); else glass.touch(App.MOVE, 1, sx += dx * glass.unit(), sy += dy * glass.unit()); }
    }

    /** Set to play on the touch screen instead of straight on the tackle. */
    App glass;
    private float sx, sy;

    void press(Pond p) {
        if (down) return;
        fx = fy = 0;
        down = true;
        if (glass == null) p.you.press();
        else {
            float[] c = glass.spotOf(p.W * 0.5f, 5);
            glass.touch(App.DOWN, 1, sx = c[0], sy = c[1]);
        }
    }

    void lift(Pond p) {
        if (!down) return;
        if (glass == null) p.you.release();
        else glass.touch(App.UP, 1, sx, sy);
        down = false;
        fx = fy = 0;
    }

    private void cast(Pond p, float x) {
        if (glass == null) { p.castTo(p.you, x); return; }
        float[] c = glass.spotOf(U.clamp(x, 0.2f, p.W - 0.2f), 4);
        glass.touch(App.DOWN, 1, c[0], c[1]);
        glass.touch(App.UP, 1, c[0], c[1]);
    }

    private void choose(Pond p, int l) {
        if (glass == null) { p.choose(p.you, l); return; }
        float[] c = glass.signOf(1200 + l);
        if (c == null) return;
        glass.touch(App.DOWN, 1, c[0], c[1]);
        glass.touch(App.UP, 1, c[0], c[1]);
    }

    /** Which fish to go for: wanted first, else any that likes a lure in the box. */
    Fish target(Pond p) {
        Fish best = null;
        float score = -1;
        for (Fish f : p.fish) {
            if (!f.free()) continue;
            float s = type >= NOVICE ? f.weight() * (p.water.contest() ? 1 : 0.01f) : r.nextFloat();
            for (int i = 0; i < p.left.length; i++) if (p.left[i] > 0 && Kind.ALL[p.water.want[i][0]] == f.kind) s += type >= NOVICE ? 5 : 1;
            // Only quick hands, no plan: whatever is easiest to reach.
            if (type == TIMER) s = s >= 5 ? 6 - 0.05f * f.y - 0.02f * U.abs(f.x - p.you.seatX) : s * 0.01f;
            boolean can = false;
            for (int l : p.water.box) can |= p.likes(f, l);
            if (can && s > score) { score = s; best = f; }
        }
        return best;
    }

    public void play(Pond p, float dt) {
        Tackle t = p.you;
        wait -= dt;
        switch (t.state) {
            case Tackle.READY: {
                lift(p);
                if (wait > 0) return;
                wait = 0.8f;
                Fish f = target(p);
                if (f == null) return;
                if (!p.likes(f, t.lure)) {
                    if (type <= MASHER) choose(p, p.water.box[r.nextInt(p.water.box.length)]);
                    else for (int l : p.water.box) if (p.likes(f, l)) { choose(p, l); break; }
                }
                float off = f.kind.temper == Kind.SHY ? 1.3f : 0.8f;
                // With a plan, the lure comes down on the side away from weeds and roots.
                float side = r.nextBoolean() ? 1 : -1;
                if (type != TIMER) for (int[] c : p.water.cover) if (c[0] != Water.ROCK && U.abs(c[1] * p.W / 100 - f.x) < 4) side = c[1] * p.W / 100 > f.x ? -1 : 1;
                cast(p, type == MASHER ? r.nextFloat() * p.W : f.x + side * off + (float) r.nextGaussian() * shake * 3);
                casts++;
                up = 0.7f;
                still = 0;
                return;
            }
            case Tackle.WATER: {
                boolean near = false, chase = false;
                float close = 99;
                for (Fish f : p.fish) if (f.by == 0 && (f.state == Fish.CURIOUS || f.state == Fish.LUNGE)) {
                    float d = U.len(f.noseX() - t.x, f.noseY() - t.y);
                    if (d < close) { close = d; near = d < 1.3f; chase = f.kind.temper == Kind.CHASER; }
                }
                if (type == LAZY || type == MASHER) {
                    // Tugs all the time.
                    if (wait <= 0) { wait = type == LAZY ? 0.45f : 0.1f + r.nextFloat() * 0.6f; lift(p); press(p); wantY = type == LAZY ? -0.7f : (r.nextFloat() - 0.6f) * 2; wantX = type == LAZY ? 0 : r.nextFloat() * 2 - 1; }
                    if (down) to(p, wantX, wantY, dt);
                    if (t.t > 14) { lift(p); cast(p, r.nextFloat() * p.W); casts++; }
                    return;
                }
                still += dt;
                if (close > 90 && t.t > 6) { lift(p); Fish f = target(p); if (f != null && !p.likes(f, t.lure)) for (int l : p.water.box) if (p.likes(f, l)) { choose(p, l); return; } if (f != null) { cast(p, f.x + (r.nextBoolean() ? 0.9f : -0.9f)); casts++; } return; }
                // Nobody looking: keep near the depth of the wanted fish, with a tug now and then. Somebody near: hold still, or tease a chaser.
                Fish f = target(p);
                float aim = f == null ? 3 : f.y;
                if (near && !(chase && type == GOOD)) { lift(p); wait = 0.4f; return; }
                if (near && wait <= 0) { lift(p); press(p); wantX = 0; wantY = -0.35f; wait = 0.35f; }
                else if (wait <= 0) {
                    lift(p);
                    press(p); wantX = 0; wantY = t.y > aim + 0.4f ? -1.1f : t.y > aim - 0.5f ? -0.5f : Math.min(2.2f, aim - t.y);
                    wait = 0.7f;
                }
                if (down) to(p, wantX, wantY, dt);
                return;
            }
            case Tackle.BITE:
                if (type == LAZY || type == MASHER) {
                    if (wait <= 0) { wait = 0.45f; lift(p); press(p); wantY = -0.8f; wantX = 0; }
                    if (down) to(p, wantX, wantY, dt);
                    return;
                }
                if (t.t < 0.03f) lift(p);
                if (t.t > late + 0.12f) { press(p); to(p, 0, -1.2f, dt); }
                return;
            case Tackle.FIGHT: {
                Fish f = t.fish;
                if (type == LAZY) { press(p); to(p, 0, -Tackle.REACH, dt); return; }
                if (type == MASHER) {
                    if (wait <= 0) { wait = 0.2f + r.nextFloat() * 0.5f; lift(p); press(p); double a = r.nextFloat() * 6.283; wantX = (float) Math.cos(a) * 1.8f; wantY = (float) Math.sin(a) * 1.8f; }
                    to(p, wantX, wantY, dt);
                    return;
                }
                // Sees which way the body points, thinks for a while, and swipes the other way; a feint fools the hasty ones.
                if (f.bolts != bolt || f.stub != stub || f.runX * sawX + f.runY * sawY < -0.5f && f.coiled) {
                    boolean anew = f.bolts != bolt;
                    bolt = f.bolts;
                    stub = f.stub;
                    sawX = f.runX;
                    sawY = f.runY;
                    plan = late * (1.3f + 0.35f * (float) r.nextGaussian() * 0.6f) + (anew ? 0 : 0.05f);
                    float turn = (float) r.nextGaussian() * shake * 1.2f;
                    if (r.nextFloat() < (type == GOOD ? 0.03f : type == CLUMSY ? 0.20f : 0.10f)) turn += r.nextBoolean() ? 1.6f : -1.6f;
                    float x = f.comes ? 0 : f.runX, y = f.comes ? 1 : f.runY;
                    wantX = -(x * U.cos(turn) - y * U.sin(turn));
                    wantY = -(x * U.sin(turn) + y * U.cos(turn));
                    if (f.strong && type != TIMER && r.nextFloat() < (type == GOOD ? 0.04f : type == CLUMSY ? 0.5f : 0.15f) != !f.refuge) plan = 9;
                    if (type == TIMID && r.nextFloat() < 0.5f) plan = 9;
                    lift(p);
                }
                plan -= dt;
                float speed = type == CLUMSY ? 0.9f : 1.6f;
                if (plan < 0 && plan > -0.25f) { press(p); to(p, wantX * speed, wantY * speed, dt); }
                else if (plan < -0.3f) lift(p);
                return;
            }
            default:
                lift(p);
        }
    }
}
