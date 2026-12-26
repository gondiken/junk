package gilt.sim;

/**
 * Tops in a bowl. Each top is a full rigid body with a round foot, so leaning, circling, rising upright, wobbling and falling over all come
 * from the forces at the foot and the edge. Steering only leans the top: the turning foot then grips the bowl and carries it along.
 */
public final class World {
    public static final double STEP = 1 / 2400.0, G = 9.81;
    public final Dish dish;
    public final Top[] tops;

    /** Told about hits; positions in metres, strength in newton seconds. */
    public interface Listener {
        void hit(Top a, Top b, double x, double y, double z, double strength, double rub);
        void scrape(Top a, double x, double y, double z, double strength);
        void gone(Top a);
        void fell(Top a);
    }
    public Listener ear;

    public World(Dish d, Top... t) { dish = d; tops = t; for (int i = 0; i < t.length; i++) t[i].id = i; }

    private double left;
    public void run(double time) {
        left += time;
        while (left >= STEP) { step(); left -= STEP; }
    }

    // Scratch, so that nothing is made anew while playing.
    private final double[] n = new double[3], f = new double[3], q = new double[3], w = new double[3], c = new double[3], t = new double[3], u = new double[3], m = new double[3];

    private static double dot(double[] a, double[] b) { return a[0] * b[0] + a[1] * b[1] + a[2] * b[2]; }
    private static void cross(double[] o, double[] a, double[] b) {
        double x = a[1] * b[2] - a[2] * b[1], y = a[2] * b[0] - a[0] * b[2], z = a[0] * b[1] - a[1] * b[0];
        o[0] = x; o[1] = y; o[2] = z;
    }
    private static void norm(double[] a) { double k = 1 / Math.sqrt(dot(a, a) + 1e-30); a[0] *= k; a[1] *= k; a[2] *= k; }

    /** How the body turns, from its turning momentum. */
    private static void turning(Top b, double[] o) {
        double s = dot(b.l, b.a), k1 = 1 / b.i1, k3 = s / b.i3 - s / b.i1;
        for (int i = 0; i < 3; i++) o[i] = b.l[i] * k1 + b.a[i] * k3;
    }

    public void step() {
        for (Top b : tops) move(b);
        for (int i = 0; i < tops.length; i++) for (int j = i + 1; j < tops.length; j++) meet(tops[i], tops[j]);
    }

    private void move(Top b) {
        double dt = STEP;
        b.age += dt;
        f[0] = f[1] = 0; f[2] = -b.mass * G; q[0] = q[1] = q[2] = 0;
        double spin = b.spin(), fast = Math.abs(spin);
        turning(b, w);
        b.onFoot = false; b.bent = 0; boolean free = !b.steer && b.push <= 0 && !b.thrust;

        steer(b, spin, fast, dt);

        // The foot: a small ball under the body.
        double back = b.low - b.foot;
        for (int i = 0; i < 3; i++) c[i] = b.p[i] - b.a[i] * back;
        touch(b, b.foot, 0.24, true, dt);
        // The edge of the body, at its lowest point.
        surface(b);
        double na = dot(n, b.a);
        for (int i = 0; i < 3; i++) u[i] = -n[i] + na * b.a[i];
        if (dot(u, u) > 1e-8) {
            norm(u);
            for (int i = 0; i < 3; i++) c[i] = b.p[i] + b.a[i] * (b.edge - b.low) + u[i] * (b.radius - 0.002);
            touch(b, 0.002, 0.16, false, dt);
        }
        // The handle, for a top that has turned over.
        if (b.a[2] < 0.3) { for (int i = 0; i < 3; i++) c[i] = b.p[i] + b.a[i] * (b.tall - b.low - 0.003); touch(b, 0.003, 0.2, false, dt); }

        // Air.
        double air = 2.4e-9 * fast * fast + 2.0e-7 * fast;
        for (int i = 0; i < 3; i++) q[i] -= b.a[i] * air * Math.signum(spin);
        // A little damping of the quick shiver, as in wood.
        double along = dot(w, b.a);
        for (int i = 0; i < 3; i++) q[i] -= (w[i] - b.a[i] * along) * b.i1 * 16 * Math.min(1, fast / 90);

        for (int i = 0; i < 3; i++) { b.v[i] += f[i] / b.mass * dt; b.l[i] += q[i] * dt; }
        turning(b, w);
        for (int i = 0; i < 3; i++) b.p[i] += b.v[i] * dt;
        // Turn the axis; a second-order step keeps it from drifting outwards.
        cross(m, w, b.a);
        for (int i = 0; i < 3; i++) t[i] = b.a[i] + m[i] * dt * 0.5;
        cross(m, w, t);
        for (int i = 0; i < 3; i++) b.a[i] += m[i] * dt;
        norm(b.a);
        // Steep walls throw a top up, but wood is no rubber ball.
        if (b.v[2] > 0.75) b.v[2] = 0.75;
        keep(b, free);

        if (!b.out && dish.inside(b.p[0], b.p[1]) < -0.004) { b.out = true; if (!b.down) b.goneAt = b.age; if (ear != null) ear.gone(b); }
        if (!b.down && !b.out && (b.a[2] < 0.945 && fast < 48 || b.a[2] < 0.2 || fast < 18)) { b.downFor += dt; if (b.downFor > 0.15) { b.down = true; if (!b.out) b.goneAt = b.age; if (ear != null) ear.fell(b); } }
        else if (!b.down) b.downFor = Math.max(0, b.downFor - dt);
    }

    /**
     * The one rule of a fight: above zero while `by` has `o` with the edge close behind it, seen from `by`, so that a strike may carry it out; 1 at the
     * very edge. `at` gets the place on the rim, as an angle.
     */
    public double open(Top by, Top o, double[] at) {
        if (by.out || by.down || o.out || o.down) return 0;
        double dx = o.p[0] - by.p[0], dy = o.p[1] - by.p[1], d = Math.hypot(dx, dy) + 1e-9; dx /= d; dy /= d;
        double room = dish.room(o.p[0], o.p[1], dx, dy), x = o.p[0] + dx * room, y = o.p[1] + dy * room, reach = dish.reach(x, y);
        if (at != null) at[0] = Math.atan2(y, x);
        return d > 0.16 || room >= reach ? 0 : 1 - room / reach;
    }

    /** What is in the motion and the height together. */
    public static double energy(Top b) {
        double s = dot(b.l, b.a), across = Math.max(0, dot(b.l, b.l) - s * s);
        return 0.5 * b.mass * dot(b.v, b.v) + 0.5 * s * s / b.i3 + 0.5 * across / b.i1 + b.mass * G * b.p[2];
    }
    /** Left to itself a top can only lose energy, or get back what it has just put into the bent surface. Small errors at steep places would add some; that is taken back here. */
    private void keep(Top b, boolean free) {
        double e = energy(b), more = e - b.had;
        if (b.had < -1 || !free) b.lent = 0;
        else if (more <= 0) b.lent = Math.min(b.bent, b.lent - more);
        else if (more <= b.lent) b.lent -= more;
        else {
            double k = Math.sqrt(Math.max(0.5, 1 - (more - b.lent) / (e - b.mass * G * b.p[2] + 1e-12))); b.lent = 0;
            for (int i = 0; i < 3; i++) { b.v[i] *= k; b.l[i] *= k; }
            e = energy(b);
        }
        b.had = e;
    }

    /** The surface under the point c: fills n, returns the gap between them. */
    private double surface(Top b) {
        dish.normal(c[0], c[1], n);
        return (c[2] - dish.height(c[0], c[1])) * n[2];
    }

    /** A ball at c on the body presses against the surface and rubs on it. */
    private void touch(Top b, double r, double rough, boolean foot, double dt) {
        double deep = r - surface(b);
        if (deep <= 0) return;
        double bend = Math.min(deep, 0.006); b.bent += 1300 * bend * bend;
        for (int i = 0; i < 3; i++) m[i] = c[i] - n[i] * r - b.p[i];
        cross(t, w, m);
        for (int i = 0; i < 3; i++) t[i] += b.v[i];
        double vn = dot(t, n);
        // Wood on lacquer gives back little of a blow: the push fades as the two part.
        double press = Math.max(0, bend * 2600 / (1 + 5 * Math.max(0, vn)) - vn * (foot ? 9 : 5));
        press = Math.min(press, 40);
        for (int i = 0; i < 3; i++) t[i] -= n[i] * vn;
        double slip = Math.sqrt(dot(t, t));
        double grip = rough;
        if (foot) { b.onFoot = true; grip *= b.out ? 1 : dish.grip(c[0], c[1]); if (b.push > 0) grip *= 0.3; }
        // Never so much that it would turn the slip around within one step.
        double rub = Math.min(grip * press / (slip + 0.03), 0.5 / (dt * (1 / b.mass + dot(m, m) / Math.min(b.i1, b.i3))));
        for (int i = 0; i < 3; i++) u[i] = n[i] * press - t[i] * rub;
        for (int i = 0; i < 3; i++) f[i] += u[i];
        cross(t, m, u);
        // Half of what the foot would lose in spin while it carries the top along is spared, so that steering is worth it.
        double spare = foot && b.steer ? 0.55 * dot(t, b.a) : 0;
        for (int i = 0; i < 3; i++) q[i] += t[i] - b.a[i] * spare;
        if (foot) {
            // Turning on the spot also rubs, more on a broad foot.
            double s = dot(w, n), k = press * 0.24 * (0.00016 + 0.05 * r);
            for (int i = 0; i < 3; i++) q[i] -= n[i] * k * s / (Math.abs(s) + 5);
        } else {
            b.scraped += press * slip * dt;
            if (ear != null && vn < -0.12) ear.scrape(b, c[0], c[1], c[2], -vn);
        }
    }

    private void steer(Top b, double spin, double fast, double dt) {
        if (b.tired > 0) b.tired -= dt;
        if (!b.steer && b.strain > 0) b.strain = Math.max(0, b.strain - dt / 1.2);
        if (b.thrust) {
            b.thrust = false;
            double k = Math.sqrt(b.thrustX * b.thrustX + b.thrustY * b.thrustY);
            if (!b.out && !b.down && k > 1e-6 && fast > 60) {
                double power = Math.min(1, k) * Math.min(1, 0.35 + fast / 260) * Math.max(0.05, 1 - b.tired / 0.8);
                double weary = b.tired; b.leaptAt = b.age; b.push = 0.07; b.tired = Math.min(1.7, b.tired + 0.95);
                double go = (1.70 + 28 * b.foot) * power * Math.pow(0.05 / b.mass, 0.35);
                b.pushX = b.thrustX / k * go / b.push; b.pushY = b.thrustY / k * go / b.push;
                // The speed is paid for with spin, and dearly: a strike that achieves nothing sets its owner back.
                double cost = 1.6 * 0.5 * b.mass * go * go, e = 0.5 * b.i3 * fast * fast;
                // One thrust right after another costs more and brings less.
                double now = Math.sqrt(Math.max(0.2, 1 - cost / e)) * Math.max(0.5, 1 - (6 + 22 * weary) / fast);
                for (int i = 0; i < 3; i++) b.l[i] -= b.a[i] * dot(b.l, b.a) * (1 - now);
                // Some of the old speed across the new direction goes too, so that it flies where it was sent.
                double x = b.thrustX / k, y = b.thrustY / k, along = b.v[0] * x + b.v[1] * y;
                b.v[0] = b.v[0] * 0.25 + 0.75 * Math.max(0, along) * x * 0.6; b.v[1] = b.v[1] * 0.25 + 0.75 * Math.max(0, along) * y * 0.6;
            }
        }
        if (b.push > 0) { f[0] += b.pushX * b.mass; f[1] += b.pushY * b.mass; b.push -= dt; }
        // A tired top trembles, and that is what tips it over in the end.
        if (fast < 60 && !b.down) { double k = b.mass * G * b.low * 0.10 * (1 - fast / 60), at = b.age * 23 + b.id * 2; q[0] += k * Math.cos(at); q[1] += k * Math.sin(at); }
        if (b.dazed > 0) b.dazed -= dt;
        if (b.out || b.down || fast < 40 || b.dazed > 0) return;
        double weak = Math.min(1, (fast - 40) / 60);
        dish.normal(b.p[0], b.p[1], m);
        double gx = m[0] * 0.55, gy = m[1] * 0.55, hold = 0;
        if (b.steer) {
            double dx = b.tx - b.p[0], dy = b.ty - b.p[1], far = Math.sqrt(dx * dx + dy * dy) + 1e-9;
            double top = fast * b.foot * 0.36 + 0.16, want = Math.min(top, far * 7);
            double vx = dx / far * want, vy = dy / far * want;
            // Push on against the slope and the present drift.
            vx += (vx - b.v[0]) * 0.5; vy += (vy - b.v[1]) * 0.5;
            double k = 1 / (Math.max(b.foot, 0.0025) * spin), ax = -vy * k, ay = vx * k, s = Math.sqrt(ax * ax + ay * ay), most = 0.30;
            if (s > most) { ax *= most / s; ay *= most / s; }
            gx += ax; gy += ay; hold = 22;
            // Hands reach further than the foot alone can: a needle would hardly move.
            double help = 0.9 * weak;
            f[0] += (vx - b.v[0]) * b.mass * 2.2 * help; f[1] += (vy - b.v[1]) * b.mass * 2.2 * help;
            // Leaning costs spin, and more the longer it goes on without a rest.
            b.strain = Math.min(1, b.strain + dt / 3.5);
            double lose = b.i3 * (0.6 + 4.0 * Math.min(1, s / most)) * (0.75 + 1.5 * b.strain) + b.i3 * 18 * b.strain * b.strain;
            for (int i = 0; i < 3; i++) q[i] -= b.a[i] * lose * Math.signum(spin);
        } else hold = 0.7;
        double turn = b.i3 * spin * hold * weak;
        // Works on the slow swing of the top, not on its quick shiver.
        double much = Math.sqrt(dot(b.l, b.l)) + 1e-12, up = Math.signum(spin);
        q[0] += (gx - up * b.l[0] / much) * turn; q[1] += (gy - up * b.l[1] / much) * turn;
    }

    private final double[] ra = new double[3], rb = new double[3], wa = new double[3], wb = new double[3], nn = new double[3], tt = new double[3], x1 = new double[3], x2 = new double[3];

    /** How easily the body gives way to a blow at r in direction d. */
    private double give(Top b, double[] r, double[] d) {
        cross(x1, r, d);
        double s = dot(x1, b.a);
        for (int i = 0; i < 3; i++) x2[i] = (x1[i] - b.a[i] * s) / b.i1 + b.a[i] * s / b.i3;
        cross(x1, x2, r);
        return 1 / b.mass + dot(x1, d);
    }

    private void blow(Top b, double[] r, double[] d, double j) {
        cross(x1, r, d);
        for (int i = 0; i < 3; i++) { b.v[i] += d[i] * j / b.mass; b.l[i] += x1[i] * j; }
    }

    /** A thrust that meets the other before it has run its course lands with all of its force. */
    private void spend(Top b, double x, double y) {
        if (b.push <= 0 || b.pushX * x + b.pushY * y <= 0) return;
        b.v[0] += b.pushX * b.push; b.v[1] += b.pushY * b.push; b.push = 0; b.had = -9;
    }

    private void shake(Top b, double loss) {
        double now = dot(b.l, b.a), k = Math.min(Math.abs(now) * 0.4, loss) * Math.signum(now);
        for (int i = 0; i < 3; i++) b.l[i] -= b.a[i] * k;
    }

    /** Gives back a share of the spin lost since it was `before`. */
    private void spare(Top b, double before, double share) {
        double now = dot(b.l, b.a), back = (before - now) * share;
        if (Math.abs(now) < Math.abs(before)) for (int i = 0; i < 3; i++) b.l[i] += b.a[i] * back;
    }

    private void struck(Top by, Top o, double j) {
        boolean open = open(by, o, null) > 0; if (open) o.dazed = 0.45; boolean leap = by.age - by.leaptAt < 0.5; if (leap) by.lands(open);
        // Kept to tell afterwards why it fell: a soft touch does not hide a blow just before it.
        if (o.age - o.struckAt > 0.8 || j > o.struckHard * 0.6 || open && !o.struckOpen) { o.struckAt = o.age; o.struckBy = by.id; o.struckHard = j; o.struckOpen = open; o.struckByLeap = leap; }
    }

    private void meet(Top a, Top b) {
        if (a.out != b.out) return;
        double dx = b.p[0] + b.a[0] * (b.edge - b.low) - a.p[0] - a.a[0] * (a.edge - a.low), dy = b.p[1] + b.a[1] * (b.edge - b.low) - a.p[1] - a.a[1] * (a.edge - a.low);
        double reach = a.radius + b.radius, d2 = dx * dx + dy * dy;
        if (d2 > reach * reach || d2 < 1e-12) return;
        spend(a, dx, dy); spend(b, -dx, -dy);
        double dz = b.p[2] - b.low + b.edge - (a.p[2] - a.low + a.edge);
        if (Math.abs(dz) > 0.044) return;
        a.meets(); b.meets();
        double d = Math.sqrt(d2);
        nn[0] = dx / d; nn[1] = dy / d; nn[2] = Math.max(-0.25, Math.min(0.25, dz * 12)); norm(nn);
        for (int i = 0; i < 3; i++) { ra[i] = nn[i] * a.radius + a.a[i] * (a.edge - a.low); rb[i] = -nn[i] * b.radius + b.a[i] * (b.edge - b.low); }
        turning(a, wa); turning(b, wb);
        cross(x1, wa, ra); cross(x2, wb, rb);
        for (int i = 0; i < 3; i++) tt[i] = b.v[i] + x2[i] - a.v[i] - x1[i];
        double vn = dot(tt, nn);
        // Ease them apart; both share the way by weight.
        double over = reach - d, sum = a.mass + b.mass;
        for (int i = 0; i < 2; i++) { a.p[i] -= nn[i] * over * b.mass / sum * 0.2; b.p[i] += nn[i] * over * a.mass / sum * 0.2; }
        if (vn >= 0) return;
        a.had = b.had = -9;
        double pa = Math.max(0, a.v[0] * nn[0] + a.v[1] * nn[1] - 0.22) + 0.04, pb = Math.max(0, -b.v[0] * nn[0] - b.v[1] * nn[1] - 0.22) + 0.04;
        // Whirling edges never rest against each other: they kick apart, the rougher the harder, and pay for it with spin.
        double whirl = Math.min(1, (Math.abs(a.spin()) + Math.abs(b.spin())) / 400), kick = 0.13 + (0.05 + 0.45 * (a.bite + b.bite)) * whirl;
        double bounce = 0.72, jn = (Math.max(-bounce * vn, kick) - vn) / (give(a, ra, nn) + give(b, rb, nn));
        blow(a, ra, nn, -jn); blow(b, rb, nn, jn);
        for (int i = 0; i < 3; i++) tt[i] -= nn[i] * vn;
        double slip = Math.sqrt(dot(tt, tt)), jt = 0, whole = Math.abs(a.spin()) + Math.abs(b.spin());
        if (slip > 1e-6) {
            for (int i = 0; i < 3; i++) tt[i] /= -slip;
            double stick = slip / (give(a, ra, tt) + give(b, rb, tt));
            jt = Math.min(stick, jn * (0.03 + (a.bite + b.bite) * 0.20));
            // The one that drives into the other keeps its feet; the one that is struck is thrown off balance and loses the more spin.
            double fa = pa / (pa + pb);
            double sa = dot(a.l, a.a), sb = dot(b.l, b.a);
            blow(a, ra, tt, -jt); blow(b, rb, tt, jt);
            spare(a, sa, 0.85 * fa); spare(b, sb, 0.85 * (1 - fa));
            // A real blow also shakes spin out of the one that takes it.
            if (jn > 0.025) {
                // With the edge close behind it a struck top has no room to roll back and find its feet: for a moment it cannot be steered.
                if (fa > 0.7) struck(a, b, jn); if (fa < 0.3) struck(b, a, jn);
                shake(a, (jn - 0.025) * (1 - fa) * 0.15 * a.radius); shake(b, (jn - 0.025) * fa * 0.15 * b.radius); }
        }
        // Spin may pass from one to the other, but no meeting makes more of it.
        double most = Math.max(0, whole - 1.2 - 60 * jn), now = Math.abs(a.spin()) + Math.abs(b.spin());
        if (now > most) { shake(a, a.i3 * Math.abs(a.spin()) * (1 - most / now)); shake(b, b.i3 * Math.abs(b.spin()) * (1 - most / now)); }
        if (ear != null) ear.hit(a, b, a.p[0] + ra[0], a.p[1] + ra[1], a.p[2] + ra[2], jn, jt);
    }
}
