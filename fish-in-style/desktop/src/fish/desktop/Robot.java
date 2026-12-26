package fish.desktop;

import fish.game.App;
import fish.sim.*;

/** Test players. They see only what a person sees, late, and move an unsteady finger. */
public final class Robot {
    public static final int LAZY = 0, MASHER = 1, NOVICE = 2, GOOD = 3, TIMID = 4, CLUMSY = 5;
    public static final String[] NAMES = {"lazy", "masher", "novice", "good", "timid", "clumsy"};
    final int type;
    final float late, shake;
    final java.util.Random r;
    float wait, wantX, wantY, fx, fy, up, still;
    boolean down;
    // What it saw a moment ago.
    final java.util.ArrayDeque<float[]> seen = new java.util.ArrayDeque<float[]>();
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
                cast(p, type == MASHER ? r.nextFloat() * p.W : f.x + (r.nextBoolean() ? off : -off) + (float) r.nextGaussian() * shake * 3);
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
                seen.add(new float[]{p.time, f.runX, f.runY, f.move == 'r' ? 0 : 1, t.tension, f.airborne ? 1 : 0, f.vigour <= 0 ? 1 : 0, f.move == 'H' ? 1 : 0, f.inCover ? 1 : 0, f.move == 'Z' ? 1 : 0, t.strain});
                float[] s = seen.peek();
                while (seen.size() > 1 && s[0] < p.time - late) { seen.poll(); s = seen.peek(); }
                press(p);
                if (type == LAZY) { to(p, 0, -Tackle.REACH, dt); return; }
                if (type == MASHER) { if (wait <= 0) { wait = 0.2f + r.nextFloat() * 0.7f; wantX = (r.nextFloat() * 2 - 1) * 2.3f; wantY = (r.nextFloat() * 1.6f - 1.2f) * 2.3f; } to(p, wantX, wantY, dt); return; }
                if (type == TIMID) { to(p, 0, -0.35f * Tackle.REACH, dt); return; }
                float m = type == GOOD ? 0.85f : type == CLUMSY ? 0.92f : 0.8f, x = 0, y = -1;
                if (s[3] > 0) { x = -s[1]; y = Math.min(-0.15f, -s[2]); }
                if (s[7] > 0) { x = f.x < p.W / 2 ? 1 : -1; y = -0.3f; }
                if (s[9] > 0) { x = 0; y = -1; m *= 0.8f; }
                float l = U.len(x, y);
                x /= l;
                y /= l;
                // Eases off when the rod is bent hard or the line sings.
                if (s[4] > 1.02f) m *= type == GOOD ? 0.62f : 0.55f;
                if (s[10] > 0.4f) m *= 0.6f;
                if (s[5] > 0) { m = 0; }
                if (s[6] > 0) { x = 0; y = -1; m = 0.95f; }
                x += r.nextGaussian() * shake;
                if (m == 0) to(p, 0, 0.3f, dt); else to(p, x * m * Tackle.REACH, y * m * Tackle.REACH, dt);
                return;
            }
            default:
                lift(p);
                seen.clear();
        }
    }
}
