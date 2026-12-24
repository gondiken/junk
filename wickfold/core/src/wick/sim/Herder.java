package wick.sim;

/** Works a dog like a shepherd would: gathers, gets behind, and walks them in. Plays the rivals, and tests every valley. */
public final class Herder {
    private final World world;
    private final Dog dog;
    private final int fold;
    /** 1 is quick and tidy; lower ones think slower, run slower and miss by more. */
    private final float skill;
    private float think;
    private final float[] dir = new float[2];
    private int seed = 77;
    /** Always straight there and at full speed, whoever is in the way. */
    public boolean rough;
    /** What it is after, for the drawing of the tests. */
    public float goalX, goalY;

    /** Slower on its feet and in its head, for one who has just lost to it. 0 to 1. */
    private float ease;

    public void ease(float e) {
        ease = e;
        dog.fast *= 1 - 0.45f * e;
    }

    public Herder(World world, Dog dog, int fold, float skill) {
        this.world = world;
        this.dog = dog;
        this.fold = fold;
        this.skill = skill;
        if (!dog.mine) dog.fast = 4.2f + 3 * skill;
    }

    private float next() {
        seed = seed * 1103515245 + 12345;
        return (seed >>> 8 & 0xFFFF) / 65536f - 0.5f;
    }

    /** Which way a sheep here should walk to get home. */
    private void homeward(Land.Fold f, float x, float y, float[] out) {
        Land l = world.land;
        int gx = Math.round(x / Land.CELL), gy = Math.round(y / Land.CELL);
        float best = 1e9f;
        int bi = gx, bj = gy;
        // The lowest cell around that it could see, a few steps off, so that corners are cut gently.
        for (int r = 0; r <= 8; r++) {
            for (int j = -r; j <= r; j++)
                for (int i = -r; i <= r; i++) {
                    if (Math.max(Math.abs(i), Math.abs(j)) != r) continue;
                    int a = gx + i, b = gy + j;
                    if (a < 0 || b < 0 || a >= l.gw || b >= l.gh) continue;
                    float d = f.way[b * l.gw + a];
                    if (d < best && (r < 1 || sees(x, y, a * Land.CELL, b * Land.CELL))) {
                        best = d;
                        bi = a;
                        bj = b;
                    }
                }
        }
        float dx = bi * Land.CELL - x, dy = bj * Land.CELL - y, q = (float) Math.sqrt(dx * dx + dy * dy);
        if (q < 0.3f) {
            dx = f.x - x;
            dy = f.y - y;
            q = (float) Math.sqrt(dx * dx + dy * dy) + 1e-4f;
        }
        out[0] = dx / q;
        out[1] = dy / q;
    }

    private boolean sees(float ax, float ay, float bx, float by) {
        int n = (int) (Math.hypot(bx - ax, by - ay) / 0.3f) + 1;
        for (int i = 1; i < n; i++) if (world.land.shut(ax + (bx - ax) * i / n, ay + (by - ay) * i / n, 0.05f)) return false;
        return true;
    }

    private float way(Land.Fold f, float x, float y) {
        Land l = world.land;
        float d = f.way[Math.max(0, Math.min(l.gh - 1, Math.round(y / Land.CELL))) * l.gw + Math.max(0, Math.min(l.gw - 1, Math.round(x / Land.CELL)))];
        return d > 1e8f ? 60 : d;
    }

    private Land.Fold foldOf(Beast b) {
        if (fold >= 0) return world.land.folds.get(fold);
        for (Land.Fold f : world.land.folds) if (f.takes(b) && (f.takes != Land.ANY)) return f;
        for (Land.Fold f : world.land.folds) if (f.takes(b)) return f;
        return world.land.folds.get(0);
    }

    private float time;
    private Beast aim, tired;
    /** Gives them room for a while when pressing does not help. */
    private float retreat;
    private float bestWay, stuck, rested, nearer = 1;

    public void step() {
        if (time == 0 && !world.land.duel && !world.land.gates.isEmpty())
            for (Dog o : world.dogs) if (o != dog) o.lead(world.land, world.land.gates.get(0).x, world.land.gates.get(0).y);
        time += World.DT;
        think -= World.DT;
        if (think > 0) return;
        think = 0.3f + 0.3f * (1 - skill) + 0.7f * ease;
        // A wolf at work goes first.
        for (Wolf w : world.wolves)
            if (w.state == Wolf.DASH || w.state == Wolf.DRAG || w.state == Wolf.STALK && w.prey != null && Math.hypot(w.x - w.prey.x, w.y - w.prey.y) < 6) {
                run(w.x, w.y, true);
                return;
            }
        nearer = Math.min(1, nearer + 0.02f);
        // One animal to begin with: the one farthest from home, a duel's rival takes the nearest group instead.
        Beast far = null;
        float most = -1e9f;
        for (Beast b : world.flock) {
            if (!b.free()) continue;
            float s = way(foldOf(b), b.x, b.y);
            if (world.land.duel) {
                // Those the other dog is busy with are left to it, and so are those that would not go.
                s = -s - 0.6f * (float) Math.hypot(b.x - dog.x, b.y - dog.y);
                for (Dog o : world.dogs) if (o != dog) s += 0.9f * Math.min(6, (float) Math.hypot(b.x - o.x, b.y - o.y));
            }
            if (tired != null && Math.hypot(b.x - tired.x, b.y - tired.y) < 3) s -= 12;
            // The one worth three is worth a longer way; the angry ram comes last, or never.
            if (world.land.duel) s += 1.5f * (b.kind.worth - 1);
            if (b.kind == Kind.FURY) s -= 100;
            if (b == aim) s += 2;
            if (s > most) {
                most = s;
                far = b;
            }
        }
        if (far != null) {
            // No nearer home for a while: tries elsewhere.
            float now = way(foldOf(far), far.x, far.y);
            if (far != aim || now < bestWay - 0.4f) {
                bestWay = now;
                stuck = 0;
            } else stuck += think;
            if (stuck > (world.land.duel ? 4 : 7)) {
                tired = far;
                if (!world.land.duel) retreat = 2.6f;
                rested = 5;
                stuck = 0;
            }
            rested -= think;
            if (rested <= 0) tired = null;
        }
        aim = far;
        if (far == null) return;
        if (far.kind == Kind.FURY) {
            // It comes to the dog: so stand between it and home, and be gone when it charges.
            Land.Fold f = foldOf(far);
            homeward(f, far.x, far.y, dir);
            if (far.charge > 0) {
                float s = (dog.x - far.x) * -dir[1] + (dog.y - far.y) * dir[0] > 0 ? 1 : -1;
                run(dog.x - dir[1] * s * 2, dog.y + dir[0] * s * 2, true);
            } else run(far.x + dir[0] * 3.6f, far.y + dir[1] * 3.6f, far.warn > 0 || Math.hypot(dog.x - far.x, dog.y - far.y) > 6);
            return;
        }
        if (retreat > 0) {
            retreat -= think;
            float dx = dog.x - far.x, dy = dog.y - far.y, l = (float) Math.hypot(dx, dy) + 1e-4f;
            if (dog.x + dx / l * 3 < 1 || dog.x + dx / l * 3 > world.land.w - 1) dx = -dx;
            if (l < 6) run(dog.x + dx / l * 4, dog.y + Math.abs(dy) / l * 4, false);
            return;
        }
        Land.Fold f = foldOf(far);
        // Its company: those near it that go to the same place.
        float cx = 0, cy = 0;
        int n = 0;
        float fw = way(f, far.x, far.y);
        for (Beast b : world.flock) {
            b.with = b.free() && b.kind != Kind.FURY && foldOf(b) == f && (b == far || Math.hypot(b.x - far.x, b.y - far.y) < 4.5 && Math.abs(way(f, b.x, b.y) - fw) < 5 && sees(b.x, b.y, far.x, far.y));
            if (b.with) {
                cx += b.x;
                cy += b.y;
                n++;
            }
        }
        cx /= n;
        cy /= n;
        float r = 0;
        Beast out = far;
        for (Beast b : world.flock)
            if (b.with) {
                float d = (float) Math.hypot(b.x - cx, b.y - cy);
                if (d > r) {
                    r = d;
                    out = b;
                }
            }
        float tidy = 0.55f + 0.62f * (float) Math.sqrt(n);
        float px, py;
        boolean slow;
        if (r > tidy + 0.7f && n > 1) {
            // Behind the straggler, pushing it back to the rest.
            float dx = out.x - cx, dy = out.y - cy, l = (float) Math.hypot(dx, dy);
            homeward(f, out.x, out.y, dir);
            float gx = -dx / l * 0.7f + dir[0] * 0.5f, gy = -dy / l * 0.7f + dir[1] * 0.5f, gl = (float) Math.hypot(gx, gy) + 1e-4f;
            px = out.x - gx / gl * 1.9f;
            py = out.y - gy / gl * 1.9f;
        } else {
            homeward(f, cx, cy, dir);
            // Far round the back of the whole group.
            float back = 0;
            for (Beast b : world.flock)
                if (b.with) back = Math.max(back, -((b.x - cx) * dir[0] + (b.y - cy) * dir[1]));
            px = cx - dir[0] * (back + 1.75f * press(far) * nearer);
            py = cy - dir[1] * (back + 1.75f * press(far) * nearer);
        }
        float miss = (1 - skill) * 1.6f;
        run(px + next() * miss, py + next() * miss, false);
    }

    private static float press(Beast b) { return b.kind == Kind.RAM ? 0.55f : 1; }

    private void run(float px, float py, boolean straight) {
        px = Math.max(0.4f, Math.min(world.land.w - 0.4f, px));
        py = Math.max(0.4f, Math.min(world.land.h - 0.4f, py));
        goalX = px;
        goalY = py;
        if (Math.hypot(px - dog.x, py - dog.y) < 0.25f) {
            // Where it wanted to be, and nothing moves: goes closer, step by step.
            nearer = Math.max(0.2f, nearer - 0.12f);
            dog.stop();
            return;
        }
        if (straight || rough) {
            dog.stop();
            dog.sent = false;
            dog.lead(world.land, px, py);
        } else world.send(dog, px, py);
    }
}
