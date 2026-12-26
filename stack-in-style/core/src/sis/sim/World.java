package sis.sim;

import java.util.ArrayList;

/**
 * Rigid bodies in the plane: contacts found once a step, then solved in small substeps with soft constraints, which keeps
 * tall piles quiet. The same start always gives the same result, so a copy can be run ahead to see what a drop would do.
 */
public final class World {
    public static final float STEP = 1 / 60f;
    static final int SUB = 6;
    static final float H = STEP / SUB, SLOP = 0.004f, REACH = 0.03f;

    public final ArrayList<Body> bodies = new ArrayList<Body>();
    public Base base;
    public float gravity = 22f, ground = 0f;
    /** Slows small turning and sliding, as rough paper does. */
    public float calm = 0.6f;
    /** Extra resistance to rolling where two things touch, as a length. */
    public float roll = 0.02f;

    /** A touch between two pieces, up to two points. */
    static final class Touch {
        Body a, b;
        long key;
        int n;
        float nx, ny, grip, bounce, belt;
        final int[] id = new int[2];
        final float[] rax = new float[2], ray = new float[2], rbx = new float[2], rby = new float[2], gap = new float[2];
        final float[] jn = new float[2], jt = new float[2], mn = new float[2], mt = new float[2], vn0 = new float[2], most = new float[2];
        float jr, mr;
    }

    private Touch[] now = new Touch[64], old = new Touch[64];
    int count, oldCount;
    private int[] table = new int[256];

    /** A weld made by a sticky animal. */
    static final class Glue {
        Body a, b;
        float ax, ay, bx, by, angle, jx, jy, ja, strength;
    }
    final ArrayList<Glue> glues = new ArrayList<Glue>();

    public World copy() {
        World w = new World();
        w.gravity = gravity; w.ground = ground; w.calm = calm; w.roll = roll;
        for (Body b : bodies) w.bodies.add(b.copy());
        if (base != null) w.base = base.copy(w.bodies.get(base.body.index));
        for (Glue g : glues) {
            Glue n = new Glue();
            n.a = w.bodies.get(g.a.index); n.b = w.bodies.get(g.b.index);
            n.ax = g.ax; n.ay = g.ay; n.bx = g.bx; n.by = g.by; n.angle = g.angle; n.jx = g.jx; n.jy = g.jy; n.ja = g.ja; n.strength = g.strength;
            w.glues.add(n);
        }
        w.now = new Touch[Math.max(64, count + 16)];
        for (int i = 0; i < count; i++) {
            Touch t = now[i], n = w.now[i] = new Touch();
            n.key = t.key; n.n = t.n; n.jr = t.jr;
            for (int k = 0; k < 2; k++) { n.id[k] = t.id[k]; n.jn[k] = t.jn[k]; n.jt[k] = t.jt[k]; }
            n.a = t.a == null ? null : w.bodies.get(t.a.index);
            n.b = w.bodies.get(t.b.index);
        }
        w.count = count;
        return w;
    }

    public Body add(Body b) {
        b.index = bodies.size();
        b.turn();
        bodies.add(b);
        return b;
    }

    public void remove(Body b) {
        bodies.remove(b);
        for (int i = 0; i < bodies.size(); i++) bodies.get(i).index = i;
        for (int i = glues.size() - 1; i >= 0; i--) if (glues.get(i).a == b || glues.get(i).b == b) glues.remove(i);
        // Remembered touches are filed by place in the list, which has just changed.
        count = 0;
    }

    // ---- Finding touches ---------------------------------------------------------------------------------------

    private float[] pa = new float[64], pb = new float[64], na = new float[64], nb = new float[64];

    private static int place(Body b, int s, float[] p, float[] n) {
        float[] q = b.shape.piece[s], m = b.shape.normal[s];
        for (int i = 0; i < q.length; i += 2) {
            p[i] = b.x + b.c * q[i] - b.s * q[i + 1];
            p[i + 1] = b.y + b.s * q[i] + b.c * q[i + 1];
            n[i] = b.c * m[i] - b.s * m[i + 1];
            n[i + 1] = b.s * m[i] + b.c * m[i + 1];
        }
        return q.length / 2;
    }

    private int bestEdge;

    private float apart(float[] p, float[] n, int np, float[] q, int nq) {
        float best = -1e9f;
        for (int i = 0; i < np; i++) {
            float low = 1e9f, nx = n[2 * i], ny = n[2 * i + 1], d = nx * p[2 * i] + ny * p[2 * i + 1];
            for (int j = 0; j < nq; j++) low = Math.min(low, nx * q[2 * j] + ny * q[2 * j + 1]);
            if (low - d > best) { best = low - d; bestEdge = i; }
        }
        return best;
    }

    private Touch next() {
        if (count == now.length) now = java.util.Arrays.copyOf(now, count * 2);
        if (now[count] == null) now[count] = new Touch();
        return now[count];
    }

    private void pair(Body a, int sa, Body b, int sb) {
        int ka = place(a, sa, pa, na), kb = place(b, sb, pb, nb);
        float da = apart(pa, na, ka, pb, kb);
        if (da > REACH) return;
        int ea = bestEdge;
        float db = apart(pb, nb, kb, pa, ka);
        if (db > REACH) return;
        int eb = bestEdge;
        boolean flip = db > da + 0.002f;
        float[] p = flip ? pb : pa, n = flip ? nb : na, q = flip ? pa : pb, m = flip ? na : nb;
        int kp = flip ? kb : ka, kq = flip ? ka : kb, e = flip ? eb : ea;
        float nx = n[2 * e], ny = n[2 * e + 1];
        int f = 0;
        float low = 9;
        for (int i = 0; i < kq; i++) {
            float d = nx * m[2 * i] + ny * m[2 * i + 1];
            if (d < low) { low = d; f = i; }
        }
        // Clip the facing edge between the sides of the reference edge.
        int e2 = (e + 1) % kp, f2 = (f + 1) % kq;
        float x1 = p[2 * e], y1 = p[2 * e + 1], x2 = p[2 * e2], y2 = p[2 * e2 + 1], tx = -ny, ty = nx;
        float lo = tx * x1 + ty * y1, hi = tx * x2 + ty * y2;
        float ax = q[2 * f], ay = q[2 * f + 1], bx = q[2 * f2], by = q[2 * f2 + 1];
        float sa1 = tx * ax + ty * ay, sb1 = tx * bx + ty * by;
        // The facing edge runs the other way, so a is at the high end.
        if (sb1 > hi || sa1 < lo) return;
        float cx1 = ax, cy1 = ay, cx2 = bx, cy2 = by;
        if (sa1 > hi && sa1 - sb1 > 1e-6f) { float t = (hi - sa1) / (sb1 - sa1); cx1 = ax + t * (bx - ax); cy1 = ay + t * (by - ay); }
        if (sb1 < lo && sa1 - sb1 > 1e-6f) { float t = (lo - sa1) / (sb1 - sa1); cx2 = ax + t * (bx - ax); cy2 = ay + t * (by - ay); }
        Touch t = next();
        t.a = a; t.b = b; t.n = 0;
        t.nx = flip ? -nx : nx; t.ny = flip ? -ny : ny;
        float ref = nx * x1 + ny * y1;
        for (int k = 0; k < 2; k++) {
            float px = k == 0 ? cx1 : cx2, py = k == 0 ? cy1 : cy2, gap = nx * px + ny * py - ref;
            if (gap > REACH) continue;
            float hx = px - nx * gap / 2, hy = py - ny * gap / 2;
            put(t, hx, hy, gap, (flip ? 1 << 16 : 0) | e << 9 | f << 2 | k);
        }
        if (t.n > 0) finish(t, ((long) (a.index + 1) << 40) | ((long) sa << 28) | ((long) b.index << 12) | sb);
    }

    private void put(Touch t, float x, float y, float gap, int id) {
        int k = t.n++;
        t.id[k] = id;
        t.rax[k] = t.a == null ? 0 : x - t.a.x; t.ray[k] = t.a == null ? 0 : y - t.a.y;
        t.rbx[k] = x - t.b.x; t.rby[k] = y - t.b.y;
        t.gap[k] = gap;
        t.jn[k] = t.jt[k] = t.most[k] = 0;
    }

    private void finish(Touch t, long key) {
        t.key = key;
        t.grip = t.a == null ? 0.7f : (float) Math.sqrt(t.a.grip * t.b.grip);
        t.bounce = t.a == null ? 0.15f : Math.max(t.a.bounce, t.b.bounce);
        t.jr = 0;
        t.belt = 0;
        if (t.a != null) {
            // The upper one walks on the lower one.
            if (t.b.walk != 0 && t.ny > 0.4f) t.belt += t.b.walk;
            if (t.a.walk != 0 && t.ny < -0.4f) t.belt += t.a.walk;
        }
        int h = hash(key);
        while (table[h] != 0) {
            Touch o = old[table[h] - 1];
            if (o.key == key) {
                t.jr = o.jr;
                for (int i = 0; i < t.n; i++) for (int j = 0; j < o.n; j++)
                    if (t.id[i] == o.id[j]) { t.jn[i] = o.jn[j]; t.jt[i] = o.jt[j]; }
                break;
            }
            h = (h + 1) & (table.length - 1);
        }
        count++;
    }

    private int hash(long key) { return (int) ((key * 0x9E3779B97F4A7C15L) >>> 40) & (table.length - 1); }

    private void collide() {
        Touch[] s = old; old = now; now = s;
        oldCount = count; count = 0;
        while (table.length < oldCount * 3) table = new int[table.length * 2];
        java.util.Arrays.fill(table, 0);
        for (int i = 0; i < oldCount; i++) {
            int h = hash(old[i].key);
            while (table[h] != 0) h = (h + 1) & (table.length - 1);
            table[h] = i + 1;
        }
        int n = bodies.size();
        for (int i = 0; i < n; i++) {
            Body a = bodies.get(i);
            if (base == null || a != base.body) floor(a);
            for (int j = i + 1; j < n; j++) {
                Body b = bodies.get(j);
                float r = a.shape.reach + b.shape.reach + REACH, dx = b.x - a.x, dy = b.y - a.y;
                if (dx * dx + dy * dy > r * r) continue;
                for (int p = 0; p < a.shape.piece.length; p++) {
                    float ax = a.worldX(a.shape.mx[p], a.shape.my[p]), ay = a.worldY(a.shape.mx[p], a.shape.my[p]), ar = a.shape.mr[p] + REACH;
                    float ex = ax - b.x, ey = ay - b.y, er = ar + b.shape.reach;
                    if (ex * ex + ey * ey > er * er) continue;
                    for (int q = 0; q < b.shape.piece.length; q++) {
                        float bx = b.worldX(b.shape.mx[q], b.shape.my[q]) - ax, by = b.worldY(b.shape.mx[q], b.shape.my[q]) - ay, br = ar + b.shape.mr[q];
                        if (bx * bx + by * by < br * br) pair(a, p, b, q);
                    }
                }
            }
        }
    }

    private void floor(Body b) {
        if (b.y - b.shape.reach > ground + REACH) return;
        for (int s = 0; s < b.shape.piece.length; s++) {
            int k = place(b, s, pb, nb);
            int l1 = -1, l2 = -1;
            for (int i = 0; i < k; i++) {
                float y = pb[2 * i + 1];
                if (y > ground + REACH) continue;
                if (l1 < 0 || y < pb[2 * l1 + 1]) { l2 = l1; l1 = i; } else if (l2 < 0 || y < pb[2 * l2 + 1]) l2 = i;
            }
            if (l1 < 0) continue;
            Touch t = next();
            t.a = null; t.b = b; t.n = 0; t.nx = 0; t.ny = 1;
            put(t, pb[2 * l1], pb[2 * l1 + 1], pb[2 * l1 + 1] - ground, l1);
            if (l2 >= 0) put(t, pb[2 * l2], pb[2 * l2 + 1], pb[2 * l2 + 1] - ground, l2);
            if (pb[2 * l1 + 1] < ground + 0.01f) b.touchedGround = true;
            finish(t, ((long) b.index << 12) | s);
        }
    }

    // ---- Solving -----------------------------------------------------------------------------------------------

    public void step() {
        for (int i = 0; i < bodies.size(); i++) { Body b = bodies.get(i); b.turn(); b.knock = b.jolt = 0; }
        collide();
        for (int i = 0; i < count; i++) {
            Touch t = now[i];
            Body a = t.a, b = t.b;
            float ima = a == null ? 0 : a.im, iia = a == null ? 0 : a.ii;
            float irr = iia + b.ii;
            t.mr = irr > 0 ? 1 / irr : 0;
            for (int k = 0; k < t.n; k++) {
                float ra = t.rax[k] * t.ny - t.ray[k] * t.nx, rb = t.rbx[k] * t.ny - t.rby[k] * t.nx;
                t.mn[k] = 1 / (ima + b.im + iia * ra * ra + b.ii * rb * rb);
                float ta = t.rax[k] * t.nx + t.ray[k] * t.ny, tb = t.rbx[k] * t.nx + t.rby[k] * t.ny;
                t.mt[k] = 1 / (ima + b.im + iia * ta * ta + b.ii * tb * tb);
                t.vn0[k] = normalSpeed(t, k);
            }
        }
        for (int i = 0; i < bodies.size(); i++) { Body b = bodies.get(i); b.x0 = b.x; b.y0 = b.y; b.dx = b.dy = 0; b.a0(); }
        float hz = Math.min(30f, 0.25f / H), zeta = 10f, om = 2 * (float) Math.PI * hz, a1 = 2 * zeta + H * om, a2 = H * om * a1, a3 = 1 / (1 + a2);
        float rate = om / a1, ms = a2 * a3, is = a3;
        for (int sub = 0; sub < SUB; sub++) {
            for (int i = 0; i < bodies.size(); i++) {
                Body b = bodies.get(i);
                float damp = 1 / (1 + H * calm * 0.15f), spin = 1 / (1 + H * calm);
                b.vy -= H * gravity * (1 - b.lift);
                b.vx *= damp; b.vy *= damp;
                if (b.upright > 0) {
                    float d = b.a - (float) (2 * Math.PI) * Math.round(b.a / (float) (2 * Math.PI));
                    b.w += H * (-b.upright * d - 2 * (float) Math.sqrt(b.upright) * 0.8f * b.w);
                }
                b.w *= spin;
            }
            warm();
            hold(true);
            solve(true, rate, ms, is);
            for (int i = 0; i < bodies.size(); i++) {
                Body b = bodies.get(i);
                b.x += H * b.vx; b.y += H * b.vy; b.a += H * b.w; b.turn();
            }
            hold(false);
            solve(false, 0, 1, 0);
        }
        for (int i = 0; i < count; i++) {
            Touch t = now[i];
            for (int k = 0; k < t.n; k++) {
                if (t.most[k] > 0) {
                    float hit = -t.vn0[k];
                    t.b.knock = Math.max(t.b.knock, hit);
                    if (t.a != null) t.a.knock = Math.max(t.a.knock, hit);
                    if (t.a != null && t.a.kind >= 0 && t.b.kind >= 0) { t.b.jolt = Math.max(t.b.jolt, hit * t.a.shove()); t.a.jolt = Math.max(t.a.jolt, hit * t.b.shove()); }
                }
                if (t.bounce > 0 && t.vn0[k] < -1.2f && t.most[k] > 0) {
                    float vn = normalSpeed(t, k), j = -t.mn[k] * (vn + t.bounce * t.vn0[k]);
                    float nj = Math.max(t.jn[k] + j, 0);
                    j = nj - t.jn[k];
                    t.jn[k] = nj;
                    push(t, k, j * t.nx, j * t.ny);
                }
            }
        }
    }

    private float normalSpeed(Touch t, int k) {
        float vx = t.b.vx - t.b.w * t.rby[k], vy = t.b.vy + t.b.w * t.rbx[k];
        if (t.a != null) { vx -= t.a.vx - t.a.w * t.ray[k]; vy -= t.a.vy + t.a.w * t.rax[k]; }
        return vx * t.nx + vy * t.ny;
    }

    private void push(Touch t, int k, float px, float py) {
        Body a = t.a, b = t.b;
        if (a != null) { a.vx -= a.im * px; a.vy -= a.im * py; a.w -= a.ii * (t.rax[k] * py - t.ray[k] * px); }
        b.vx += b.im * px; b.vy += b.im * py; b.w += b.ii * (t.rbx[k] * py - t.rby[k] * px);
    }

    private void warm() {
        for (int i = 0; i < count; i++) {
            Touch t = now[i];
            for (int k = 0; k < t.n; k++) push(t, k, t.jn[k] * t.nx - t.jt[k] * t.ny, t.jn[k] * t.ny + t.jt[k] * t.nx);
            if (t.a != null) t.a.w -= t.a.ii * t.jr;
            t.b.w += t.b.ii * t.jr;
        }
    }

    private void solve(boolean bias, float rate, float ms, float is) {
        for (int i = 0; i < count; i++) {
            Touch t = now[i];
            Body a = t.a, b = t.b;
            float dx = b.x - b.x0, dy = b.y - b.y0;
            if (a != null) { dx -= a.x - a.x0; dy -= a.y - a.y0; }
            float sum = 0;
            for (int k = 0; k < t.n; k++) {
                // How far apart they are by now, from how the bodies have moved and turned since the step began.
                float db = b.a - b.a0, da = a == null ? 0 : a.a - a.a0;
                float mx = dx - db * t.rby[k] + da * t.ray[k], my = dy + db * t.rbx[k] - da * t.rax[k];
                float gap = t.gap[k] + mx * t.nx + my * t.ny, want = 0, m = 1, soft = 0;
                if (gap > 0) want = gap / H;
                else if (bias) { want = Math.max(rate * Math.min(0, gap + SLOP), -3f); m = ms; soft = is; }
                float j = -t.mn[k] * m * (normalSpeed(t, k) + want) - soft * t.jn[k];
                float nj = Math.max(0, t.jn[k] + j);
                j = nj - t.jn[k];
                t.jn[k] = nj;
                t.most[k] = Math.max(t.most[k], nj);
                push(t, k, j * t.nx, j * t.ny);
                sum += nj;
            }
            // Resistance to rolling, for round things on round things.
            if (roll > 0) {
                float rel = b.w - (a == null ? 0 : a.w), lim = roll * sum, j = -t.mr * rel, nj = Math.max(-lim, Math.min(lim, t.jr + j));
                j = nj - t.jr;
                t.jr = nj;
                if (a != null) a.w -= a.ii * j;
                b.w += b.ii * j;
            }
            for (int k = 0; k < t.n; k++) {
                float vx = b.vx - b.w * t.rby[k], vy = b.vy + b.w * t.rbx[k];
                if (a != null) { vx -= a.vx - a.w * t.ray[k]; vy -= a.vy + a.w * t.rax[k]; }
                float vt = -vx * t.ny + vy * t.nx, lim = t.grip * t.jn[k];
                float j = -t.mt[k] * (vt + t.belt), nj = Math.max(-lim, Math.min(lim, t.jt[k] + j));
                j = nj - t.jt[k];
                t.jt[k] = nj;
                push(t, k, -j * t.ny, j * t.nx);
            }
        }
    }

    /** Keeps the base on its pivot or rolling on its belly, and glued animals together. */
    private void hold(boolean bias) {
        if (base != null) {
            Base g = base;
            Body b = g.body;
            b.turn();
            float rx, ry, ex, ey;
            if (g.type == Base.ROCK) {
                // The belly's centre stays one radius above the ground, and rolls without slipping.
                float cx = b.worldX(0, g.above), cy = b.worldY(0, g.above);
                rx = cx - b.x; ry = g.py - b.y;
                ex = cx - (g.px - g.radius * b.a); ey = cy - (g.py + g.radius);
            } else {
                float up = g.type == Base.HANG ? g.radius : -g.radius;
                float cx = b.worldX(0, up), cy = b.worldY(0, up);
                rx = cx - b.x; ry = cy - b.y;
                ex = cx - g.px; ey = cy - g.py;
            }
            if (bias) {
                b.vx += b.im * g.jx; b.vy += b.im * g.jy; b.w += b.ii * (rx * g.jy - ry * g.jx + g.jl);
                b.w += H * b.ii * (-g.spring * b.a);
                b.w /= 1 + H * g.drag;
            }
            float beta = bias ? 0.15f / H : 0;
            // Where it stops: a firm end to the tilt.
            float over = Math.abs(b.a) - g.most, sg = b.a > 0 ? 1 : -1, lim = over > 0 ? beta * over : over / H;
            float jl = -(b.w * sg + lim) / b.ii, old = g.jl * sg, nl = Math.min(0, old + jl);
            if (old > 0) nl = Math.min(0, jl);
            float applied = nl * sg - g.jl;
            g.jl = nl * sg;
            b.w += b.ii * applied;
            float k11 = b.im + b.ii * ry * ry, k12 = -b.ii * rx * ry, k22 = b.im + b.ii * rx * rx, det = k11 * k22 - k12 * k12;
            float cvx = b.vx - b.w * ry + beta * ex, cvy = b.vy + b.w * rx + beta * ey;
            float jx = -(k22 * cvx - k12 * cvy) / det, jy = -(k11 * cvy - k12 * cvx) / det;
            g.jx += jx; g.jy += jy;
            b.vx += b.im * jx; b.vy += b.im * jy; b.w += b.ii * (rx * jy - ry * jx);
        }
        for (int i = 0; i < glues.size(); i++) {
            Glue g = glues.get(i);
            Body a = g.a, b = g.b;
            float ax = a.c * g.ax - a.s * g.ay, ay = a.s * g.ax + a.c * g.ay, bx = b.c * g.bx - b.s * g.by, by = b.s * g.bx + b.c * g.by;
            if (bias) apply(g, ax, ay, bx, by, g.jx, g.jy, g.ja);
            float beta = bias ? 0.15f / H : 0;
            float ja = -(b.w - a.w + beta * (b.a - a.a - g.angle)) / (a.ii + b.ii);
            g.ja += ja;
            apply(g, ax, ay, bx, by, 0, 0, ja);
            float k11 = a.im + b.im + a.ii * ay * ay + b.ii * by * by, k22 = a.im + b.im + a.ii * ax * ax + b.ii * bx * bx, k12 = -a.ii * ax * ay - b.ii * bx * by;
            float det = k11 * k22 - k12 * k12;
            float vx = b.vx - b.w * by - a.vx + a.w * ay + beta * (b.x + bx - a.x - ax), vy = b.vy + b.w * bx - a.vy - a.w * ax + beta * (b.y + by - a.y - ay);
            float jx = -(k22 * vx - k12 * vy) / det, jy = -(k11 * vy - k12 * vx) / det;
            g.jx += jx; g.jy += jy;
            apply(g, ax, ay, bx, by, jx, jy, 0);
        }
        // Glue gives way when pulled too hard.
        if (!bias) for (int i = glues.size() - 1; i >= 0; i--) {
            Glue g = glues.get(i);
            if (Shape.len(g.jx, g.jy) + Math.abs(g.ja) * 2 > g.strength * H) glues.remove(i);
        }
    }

    private static void apply(Glue g, float ax, float ay, float bx, float by, float jx, float jy, float ja) {
        Body a = g.a, b = g.b;
        a.vx -= a.im * jx; a.vy -= a.im * jy; a.w -= a.ii * (ax * jy - ay * jx + ja);
        b.vx += b.im * jx; b.vy += b.im * jy; b.w += b.ii * (bx * jy - by * jx + ja);
    }

    /** Sticks b to whatever it touches; strength is the force that tears it off. Returns whether it touched anything. */
    public boolean stick(Body b, float strength) {
        boolean any = false;
        for (int i = 0; i < count; i++) {
            Touch t = now[i];
            if (t.a == null || t.a != b && t.b != b || t.jn[0] <= 0) continue;
            boolean done = false;
            for (Glue g : glues) if (g.a == t.a && g.b == t.b) done = true;
            any = true;
            if (done) continue;
            Glue g = new Glue();
            g.a = t.a; g.b = t.b;
            float px = t.rbx[0] + t.b.x, py = t.rby[0] + t.b.y, x = px - g.a.x, y = py - g.a.y;
            g.ax = g.a.c * x + g.a.s * y; g.ay = -g.a.s * x + g.a.c * y;
            x = px - g.b.x; y = py - g.b.y;
            g.bx = g.b.c * x + g.b.s * y; g.by = -g.b.s * x + g.b.c * y;
            g.angle = g.b.a - g.a.a;
            g.strength = strength;
            glues.add(g);
        }
        return any;
    }

    /** Whatever leans on a prickly back is thrown off again, a few times at most. */
    void prick(Body h, Pile pile) {
        for (int i = 0; i < count; i++) {
            Touch t = now[i];
            if (t.a == null || t.a != h && t.b != h || t.jn[0] + t.jn[1] <= 0) continue;
            Body o = t.a == h ? t.b : t.a;
            if (o == base.body || o.kicks >= 4) continue;
            // Only the back has prickles: the push must come from the hedgehog's upper side.
            float px = t.rbx[0] + t.b.x - h.x, py = t.rby[0] + t.b.y - h.y, up = -h.s * px + h.c * py;
            if (up < .02f) continue;
            if (++o.sore < 5) continue;
            o.sore = 0; o.kicks++;
            float side = o.x >= h.x ? 1 : -1;
            o.vy += 2.4f; o.vx += side * 1.1f; o.w -= side * .8f;
            pile.pricked(o);
        }
    }

    public boolean touching(Body a, Body b) {
        for (int i = 0; i < count; i++) if ((now[i].a == a && now[i].b == b || now[i].a == b && now[i].b == a) && now[i].jn[0] + now[i].jn[1] > 0) return true;
        return false;
    }

    /** Whether b rests on or holds up anything. */
    public boolean touching(Body b) {
        for (int i = 0; i < count; i++) if ((now[i].a == b || now[i].b == b) && now[i].jn[0] + now[i].jn[1] > 0) return true;
        return false;
    }

    // ---- Asking before dropping --------------------------------------------------------------------------------

    /** The distance between a shape held at a place and the nearest thing in the pile; below zero they overlap. */
    public float clearance(Shape s, float x, float y, float a, float upTo) { return clearance(s, x, y, a, upTo, null); }
    /** The same to one body only. */
    public float clearance(Shape s, float x, float y, float a, float upTo, Body only) {
        Body h = probe;
        h.shape = s; h.x = x; h.y = y; h.a = a; h.turn();
        float best = upTo;
        for (int i = 0; i < bodies.size(); i++) {
            Body b = bodies.get(i);
            if (only != null && b != only) continue;
            float r = s.reach + b.shape.reach + best, dx = b.x - x, dy = b.y - y;
            if (dx * dx + dy * dy > r * r) continue;
            for (int p = 0; p < s.piece.length; p++) {
                float ax = h.worldX(s.mx[p], s.my[p]), ay = h.worldY(s.mx[p], s.my[p]);
                int ka = -1;
                for (int q = 0; q < b.shape.piece.length; q++) {
                    float bx = b.worldX(b.shape.mx[q], b.shape.my[q]) - ax, by = b.worldY(b.shape.mx[q], b.shape.my[q]) - ay, br = s.mr[p] + b.shape.mr[q] + best;
                    if (br < 0 || bx * bx + by * by > br * br) continue;
                    if (ka < 0) ka = place(h, p, pa, na);
                    int kb = place(b, q, pb, nb);
                    best = Math.min(best, Math.max(apart(pa, na, ka, pb, kb), apart(pb, nb, kb, pa, ka)));
                }
            }
        }
        return best;
    }

    private final Body probe = new Body(new Shape(new float[][]{{0, 0, 1, 0, 0, 1}}), 1);

    /** How low a shape can be let down from a height before it touches the pile; the ground if it misses. */
    public float landing(Shape s, float x, float from, float a) {
        float y = from;
        for (int i = 0; i < 60; i++) {
            float c = clearance(s, x, y, a, 1f);
            if (c < 0.005f) return y;
            y -= Math.max(c, 0.004f);
            if (y < ground - 1) break;
        }
        return y;
    }

    public boolean quiet(float most) {
        for (int i = 0; i < bodies.size(); i++) if (bodies.get(i).speed() > most) return false;
        return true;
    }
}
