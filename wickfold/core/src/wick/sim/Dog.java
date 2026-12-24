package wick.sim;

/** A dog that runs along the line drawn for it: near the finger it creeps, far behind it races. */
public final class Dog {
    private static final int MOST = 1024;
    public final boolean mine;
    public float x, y, vx, vy;
    public float fast = 7.2f, grip = 26, calm = 1;
    /** Over a wall, 1 to 0; in the water. */
    public float hop;
    public boolean swims;
    /** Seconds without anything to do. */
    public float idle = 9;
    public float bark;
    /** Knocked over: seconds until it is up again. It forgets where it was going. */
    public float daze;
    /** The line still to run: a ring of points. */
    private final float[] px = new float[MOST], py = new float[MOST];
    private int from, to;
    private float left;
    /** Sent by a tap: takes care near the flock by itself. */
    public boolean sent;

    Dog(float x, float y, boolean mine) {
        this.x = x;
        this.y = y;
        this.mine = mine;
    }

    public float speed() { return (float) Math.sqrt(vx * vx + vy * vy); }
    public int points() { return to - from & MOST - 1; }
    public float pointX(int i) { return px[from + i & MOST - 1]; }
    public float pointY(int i) { return py[from + i & MOST - 1]; }
    public float left() { return left; }
    public float endX() { return points() == 0 ? x : px[to - 1 & MOST - 1]; }
    public float endY() { return points() == 0 ? y : py[to - 1 & MOST - 1]; }

    public void stop() {
        from = to = 0;
        left = 0;
    }

    void add(float ax, float ay) {
        if (points() >= MOST - 2) return;
        left += Math.hypot(ax - endX(), ay - endY());
        px[to] = ax;
        py[to] = ay;
        to = to + 1 & MOST - 1;
    }

    /** Takes the last point off the line. */
    public void drop() {
        if (points() == 0) return;
        to = to - 1 & MOST - 1;
        left = Math.max(0, left - (float) Math.hypot(px[to] - endX(), py[to] - endY()));
    }

    /** Lengthens the line to a place, around what cannot be crossed. */
    public void lead(Land land, float ax, float ay) {
        ax = Math.max(0.35f, Math.min(land.w - 0.35f, ax));
        ay = Math.max(0.35f, Math.min(land.h - 0.35f, ay));
        if (land.shutToDog(ax, ay)) {
            // The nearest place it can stand.
            float best = 1e9f, bx = 0, by = 0;
            for (float r = 0.2f; r < 3 && best > 1e8f; r += 0.2f)
                for (int k = 0; k < 20; k++) {
                    float qx = ax + r * (float) Math.cos(k * 0.31416), qy = ay + r * (float) Math.sin(k * 0.31416), d = (float) Math.hypot(qx - endX(), qy - endY());
                    if (d < best && !land.shutToDog(qx, qy)) {
                        best = d;
                        bx = qx;
                        by = qy;
                    }
                }
            if (best < 1e8f) {
                ax = bx;
                ay = by;
            }
        }
        float ex = endX(), ey = endY();
        if (Math.hypot(ax - ex, ay - ey) < 0.05f) return;
        if (!land.shutToDog(ax, ay) && land.dogSees(ex, ey, ax, ay)) {
            add(ax, ay);
            return;
        }
        float[] w = land.dogWay(ex, ey, ax, ay);
        // As near as it gets already.
        if (w.length > 0 && Math.hypot(w[w.length - 2] - ex, w[w.length - 1] - ey) < 0.2f) return;
        for (int i = 0; i < w.length; i += 2) add(w[i], w[i + 1]);
    }

    void step(World world, float dt) {
        Land land = world.land;
        if (daze > 0) {
            daze -= dt;
            hop = Math.max(0, hop - dt / 0.55f);
            float nx = x + vx * dt, ny = y + vy * dt, e = Math.max(0, 1 - dt * 3.2f);
            if (land.shutToDog(nx, ny)) vx = vy = 0;
            else {
                x = nx;
                y = ny;
            }
            vx *= e;
            vy *= e;
            return;
        }
        float top = fast;
        swims = hop <= 0 && land.at(land.water, x, y) < -0.1f;
        if (swims) top *= 0.42f;
        float want = 0, dx = 0, dy = 0;
        if (points() > 0) {
            want = Math.min(top, 0.5f + left * 3.2f);
            if (sent) want = Math.min(want, 2.3f + 1.7f * Math.max(0, world.nearest(x, y) - 2.2f));
            float now = speed();
            float v = now < want ? Math.min(want, now + grip * dt) : Math.max(want, now - grip * 1.6f * dt), go = v * dt, sx = x, sy = y;
            while (go > 0 && points() > 0) {
                float tx = px[from], ty = py[from], d = (float) Math.hypot(tx - x, ty - y);
                if (d <= go) {
                    x = tx;
                    y = ty;
                    go -= d;
                    left -= d;
                    from = from + 1 & MOST - 1;
                } else {
                    x += (tx - x) / d * go;
                    y += (ty - y) / d * go;
                    left -= go;
                    go = 0;
                }
            }
            if (points() == 0) left = 0;
            dx = (x - sx) / dt;
            dy = (y - sy) / dt;
            // The body does not turn in no time, though the feet follow the line.
            float e = Math.min(1, dt * 18);
            vx += (dx - vx) * e;
            vy += (dy - vy) * e;
            float s = speed(), ds = (float) Math.sqrt(dx * dx + dy * dy);
            if (s > 0.01f && ds > s) {
                vx *= ds / s;
                vy *= ds / s;
            }
            idle = 0;
        } else {
            sent = false;
            float e = Math.max(0, 1 - dt * 12);
            vx *= e;
            vy *= e;
            idle += dt;
        }
        if (hop > 0) hop = Math.max(0, hop - dt / 0.38f);
        else if (speed() > 0.3f) {
            float s = speed(), ax = x + vx / s * 0.55f, ay = y + vy / s * 0.55f;
            for (int i = 0; i < land.walls.size(); i++) {
                Land.Wall w = land.walls.get(i);
                if (!w.open && World.cross(x, y, ax, ay, w.ax, w.ay, w.bx, w.by)) {
                    hop = 1;
                    world.tell(World.HOP, x, y, 0);
                    break;
                }
            }
        }
        if (bark > 0) bark -= dt;
    }
}
