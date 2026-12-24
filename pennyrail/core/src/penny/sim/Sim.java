package penny.sim;

/** The moving part of a layout: trains, discs and what happens when they meet. Exact whole numbers, so time can run backwards. */
public final class Sim {
    /** Lengths in track units; cars stand this far apart. */
    public static final int ENGINE = 25, CAR = 20, GAP = 3;
    /** Steps in one second at normal pace. */
    public static final float PACE = 23;
    private static final int INSET = 6;
    private static final float NEAR = .385f;

    public static final class Train {
        public int colour, speed, id;
        /** Track under the train from its nose backwards, as rail * 2 + direction. */
        public int[] path = new int[12];
        public int n, off, len;
        /** What the train is made of from its A end: 0 engine, 1 wagon, 2 fetched wagon. */
        public int[] cars;
        /** Running with the B end first. */
        public boolean rev;
        public boolean arriving, gone;
        public int needs;
        public int bumpedAt = -99, coupledAt = -99, turns;

        Train copy() {
            Train t = new Train();
            t.colour = colour;
            t.speed = speed;
            t.id = id;
            t.path = path.clone();
            t.n = n;
            t.off = off;
            t.len = len;
            t.cars = cars.clone();
            t.rev = rev;
            t.arriving = arriving;
            t.gone = gone;
            t.needs = needs;
            t.bumpedAt = bumpedAt;
            t.coupledAt = coupledAt;
            t.turns = turns;
            return t;
        }
    }

    public final Layout lay;
    public Train[] trains;
    public int[] state;
    public boolean[] waiting, held, taken;
    public int tick, delivered, spawned;
    /** The two trains that met, or -1. */
    public int crashA = -1, crashB = -1;
    public float crashX, crashZ;
    private final float[] p = new float[3], q = new float[3];

    public Sim(Layout l) {
        lay = l;
        trains = new Train[l.starts.size()];
        state = new int[l.points.size()];
        waiting = new boolean[state.length];
        held = new boolean[state.length];
        taken = new boolean[l.wagons.size()];
        for (int i = 0; i < state.length; i++) state[i] = l.points.get(i).state;
        for (int i = 0; i < trains.length; i++) {
            Layout.Start s = l.starts.get(i);
            Train t = make(s.colour, s.cars, s.speed);
            t.id = i;
            t.path[0] = s.rail * 2 + s.dir;
            t.off = s.off;
            extend(t);
            for (Layout.Wagon w : l.wagons) if (w.colour == s.colour) t.needs++;
            trains[i] = t;
        }
    }

    private Sim(Sim s) {
        lay = s.lay;
        trains = new Train[s.trains.length];
        for (int i = 0; i < trains.length; i++) trains[i] = s.trains[i].copy();
        state = s.state.clone();
        waiting = s.waiting.clone();
        held = s.held.clone();
        taken = s.taken.clone();
        tick = s.tick;
        delivered = s.delivered;
        spawned = s.spawned;
        crashA = s.crashA;
        crashB = s.crashB;
        crashX = s.crashX;
        crashZ = s.crashZ;
    }

    public Sim copy() {
        return new Sim(this);
    }

    private static Train make(int colour, int cars, int speed) {
        Train t = new Train();
        t.colour = colour;
        t.speed = speed;
        t.cars = new int[1 + cars];
        for (int i = 1; i <= cars; i++) t.cars[i] = 1;
        t.len = ENGINE + cars * (CAR + GAP);
        t.n = 1;
        return t;
    }

    /** Lays a standing train back along the track behind its nose, through discs as they are set. */
    private void extend(Train t) {
        int have = t.off;
        while (have < t.len) {
            int code = t.path[t.n - 1], back = before(code);
            if (back < 0) throw new IllegalArgumentException("no room behind train " + (char) ('a' + t.colour));
            t.path[t.n++] = back;
            have += lay.rails.get(back >> 1).len;
        }
    }

    private int before(int code) {
        int b = next(code ^ 1, false);
        return b < 0 ? -1 : b ^ 1;
    }

    /** The rail that follows, or -1 at an end. With set, discs that lie wrong for a train from a branch are turned. */
    private int next(int code, boolean set) {
        Layout.Rail r = lay.rails.get(code >> 1);
        int e = 1 - (code & 1);
        if (r.kind[e] != Layout.POINT) return -1;
        Layout.Point pt = lay.points.get(r.at[e]);
        if (r.inside >= 0) {
            int port = r.port[e];
            return pt.out[port] * 2 + pt.outEnd[port];
        }
        int port = r.port[e];
        if (port == 0) return pt.rail[state[r.at[e]]] * 2;
        if (set && state[r.at[e]] != port - 1) push(r.at[e]);
        return pt.rail[port - 1] * 2 + 1;
    }

    /** A train coming from a branch turns the disc its way, and with it the discs on the same rod. */
    private void push(int i) {
        for (int k : lay.groups[i]) if (k == i || !held[k]) state[k] ^= 1;
    }

    /** The disc a train is about to choose its way on, or -1. */
    public int facing(Train t) {
        if (t.gone || t.arriving) return -1;
        Layout.Rail r = lay.rails.get(t.path[0] >> 1);
        if (r.inside >= 0 || t.off + t.speed <= r.len) return -1;
        int e = 1 - (t.path[0] & 1);
        return r.kind[e] == Layout.POINT && r.port[e] == 0 ? r.at[e] : -1;
    }

    public boolean free(int i) {
        for (int k : lay.groups[i]) if (held[k]) return false;
        return true;
    }

    /** Turns a disc, or promises to as soon as the train on it has passed. Returns whether it turned now. */
    public boolean tap(int i) {
        if (lay.points.get(i).clockwork) return false;
        if (free(i)) {
            for (int k : lay.groups[i]) state[k] ^= 1;
            return true;
        }
        waiting[lay.points.get(i).group] ^= true;
        return false;
    }

    public boolean done() {
        return delivered == trains.length && lay.parade.length == 0;
    }

    public void step() {
        if (crashA >= 0) return;
        tick++;
        if (lay.parade.length > 0) spawn();
        for (Train t : trains) if (!t.gone) advance(t);
        hold();
        collide();
    }

    private void hold() {
        for (int i = 0; i < held.length; i++) {
            boolean was = held[i];
            held[i] = false;
            for (Train t : trains) {
                if (t.gone) continue;
                for (int k = 0; k < t.n; k++) if (lay.rails.get(t.path[k] >> 1).inside == i) held[i] = true;
            }
            if (was && !held[i] && lay.points.get(i).clockwork) state[i] ^= 1;
        }
        for (int i = 0; i < waiting.length; i++)
            if (waiting[i] && free(i)) {
                waiting[i] = false;
                for (int k : lay.groups[i]) state[k] ^= 1;
            }
    }

    private void advance(Train t) {
        t.off += t.speed;
        if (t.arriving) {
            if (t.off - lay.rails.get(t.path[0] >> 1).len >= t.len) {
                t.gone = true;
                t.n = 0;
                delivered++;
            } else trim(t);
            return;
        }
        for (int guard = 0; guard < 4; guard++) {
            Layout.Rail r = lay.rails.get(t.path[0] >> 1);
            if (t.off <= r.len) break;
            int nx = next(t.path[0], true);
            if (nx >= 0) {
                t.off -= r.len;
                if (t.n == t.path.length) t.path = java.util.Arrays.copyOf(t.path, t.n * 2);
                System.arraycopy(t.path, 0, t.path, 1, t.n++);
                t.path[0] = nx;
                continue;
            }
            int e = 1 - (t.path[0] & 1);
            if (r.kind[e] == Layout.STATION && lay.ends.get(r.at[e]).colour == t.colour && t.needs == 0) {
                t.arriving = true;
                break;
            }
            // A train that is still half in the tunnel when it bounces backs into the hill and comes out again.
            if (r.kind[e] != Layout.MOUTH || t.off - r.len <= t.speed) t.off = r.len;
            trim(t);
            turn(t);
            return;
        }
        trim(t);
        for (int i = 0; i < taken.length; i++) {
            Layout.Wagon w = lay.wagons.get(i);
            if (taken[i] || w.colour != t.colour || w.rail != t.path[0] >> 1) continue;
            int at = (t.path[0] & 1) == 0 ? w.off : lay.rails.get(w.rail).len - w.off;
            int gap = at - CAR / 2 - t.off;
            if (gap > GAP || gap < -CAR) continue;
            taken[i] = true;
            t.needs--;
            t.coupledAt = tick;
            int[] c = new int[t.cars.length + 1];
            System.arraycopy(t.cars, 0, c, t.rev ? 0 : 1, t.cars.length);
            c[t.rev ? c.length - 1 : 0] = 2;
            t.cars = c;
            t.off += CAR + GAP;
            t.len += CAR + GAP;
        }
    }

    private void trim(Train t) {
        int have = t.off;
        for (int k = 0; k < t.n; k++) {
            if (k > 0) have += lay.rails.get(t.path[k] >> 1).len;
            if (have >= t.len) {
                t.n = k + 1;
                return;
            }
        }
    }

    /** Off the buffers: the tail leads from here. */
    private void turn(Train t) {
        int have = t.off;
        for (int k = 1; k < t.n; k++) have += lay.rails.get(t.path[k] >> 1).len;
        int tail = have - t.len;
        int[] q = new int[t.path.length];
        for (int k = 0; k < t.n; k++) q[k] = t.path[t.n - 1 - k] ^ 1;
        t.path = q;
        t.off = lay.rails.get(q[0] >> 1).len - tail;
        t.rev = !t.rev;
        t.bumpedAt = tick;
        t.turns++;
    }

    /** Where the train is, this far behind its nose. */
    public void at(Train t, float d, float[] o) {
        int k = 0;
        float at = t.off - d;
        while (at < 0 && k + 1 < t.n) at += lay.rails.get(t.path[++k] >> 1).len;
        Layout.Rail r = lay.rails.get(t.path[k] >> 1);
        if ((t.path[k] & 1) == 1) at = r.len - at;
        int i = Math.max(0, Math.min(r.len - 1, (int) at));
        // Beyond either end the line simply goes on straight.
        float f = at - i;
        o[0] = r.x[i] + (r.x[i + 1] - r.x[i]) * f;
        o[1] = r.y[i] + (r.y[i + 1] - r.y[i]) * f;
        o[2] = r.z[i] + (r.z[i + 1] - r.z[i]) * f;
    }

    /** How far behind its nose the train is still in the tunnel it comes from. */
    public float hiddenFrom(Train t) {
        int last = t.path[t.n - 1];
        if (t.gone || lay.rails.get(last >> 1).kind[last & 1] != Layout.MOUTH) return Float.MAX_VALUE;
        int have = t.off;
        for (int k = 1; k < t.n; k++) have += lay.rails.get(t.path[k] >> 1).len;
        return have;
    }

    /** How far behind its nose the train has already gone into a tunnel. */
    public float hiddenTo(Train t) {
        Layout.Rail r = lay.rails.get(t.path[0] >> 1);
        return r.kind[1 - (t.path[0] & 1)] == Layout.MOUTH ? t.off - r.len : 0;
    }

    private float[][] spots = new float[0][];
    private int[] count = new int[0];

    private void collide() {
        if (spots.length < trains.length) {
            spots = new float[trains.length][96];
            count = new int[trains.length];
        }
        for (int a = 0; a < trains.length; a++) {
            Train t = trains[a];
            count[a] = 0;
            if (t.gone) continue;
            int m = Math.max(2, Math.round((t.len - 2 * INSET) / 9f) + 1);
            float inside = t.arriving ? t.off - lay.rails.get(t.path[0] >> 1).len : hiddenTo(t), from = hiddenFrom(t);
            for (int i = 0; i < m && count[a] < 32; i++) {
                float d = INSET + (t.len - 2 * INSET) * i / (float) (m - 1);
                if (d < inside || d > from) continue;
                at(t, d, p);
                System.arraycopy(p, 0, spots[a], count[a]++ * 3, 3);
            }
            for (int i = 0; i < count[a]; i++) for (int j = i + 5; j < count[a]; j++) if (hit(a, i, a, j)) return;
            for (int b = 0; b < a; b++)
                for (int i = 0; i < count[a]; i++) for (int j = 0; j < count[b]; j++) if (hit(a, i, b, j)) return;
            for (int w = 0; w < taken.length; w++) {
                Layout.Wagon v = lay.wagons.get(w);
                if (taken[w] || v.colour == t.colour && t.path[0] >> 1 == v.rail) continue;
                for (int i = 0; i < count[a]; i++) {
                    float dx = spots[a][i * 3] - v.x, dz = spots[a][i * 3 + 2] - v.z;
                    if (dx * dx + dz * dz < NEAR * NEAR) {
                        crash(a, a, v.x, v.z);
                        return;
                    }
                }
            }
        }
    }

    private boolean hit(int a, int i, int b, int j) {
        float[] s = spots[a], r = spots[b];
        float dx = s[i * 3] - r[j * 3], dy = s[i * 3 + 1] - r[j * 3 + 1], dz = s[i * 3 + 2] - r[j * 3 + 2];
        if (dx * dx + dz * dz >= NEAR * NEAR || Math.abs(dy) > .34f) return false;
        crash(a, b, (s[i * 3] + r[j * 3]) / 2, (s[i * 3 + 2] + r[j * 3 + 2]) / 2);
        return true;
    }

    private void crash(int a, int b, float x, float z) {
        crashA = a;
        crashB = b;
        crashX = x;
        crashZ = z;
    }

    // ---- Endless boards --------------------------------------------------------------------------------------------

    /** How many trains run at once after so many have come home. */
    public static int crowd(int home) {
        return home < 1 ? 1 : home < 8 ? 2 : home < 18 ? 3 : home < 36 ? 4 : home < 60 ? 5 : 6;
    }

    private void spawn() {
        if (trains.length - delivered >= crowd(delivered)) return;
        for (int k = 0; k < lay.ends.size(); k++) {
            int i = (k + spawned) % lay.ends.size();
            Layout.End e = lay.ends.get(i);
            if (e.kind != Layout.MOUTH || !clear(e)) continue;
            int next = lay.parade[spawned % lay.parade.length];
            Train t = make(next / 10, next % 10, 2);
            t.id = spawned++;
            Layout.Rail r = lay.rails.get(e.rail);
            t.path[0] = e.rail * 2 + (r.kind[0] == Layout.MOUTH && r.at[0] == i ? 0 : 1);
            t.off = 1;
            Train[] n = new Train[trains.length + 1];
            System.arraycopy(trains, 0, n, 0, trains.length);
            n[trains.length] = t;
            trains = n;
            return;
        }
    }

    private boolean clear(Layout.End e) {
        for (Train t : trains) {
            if (t.gone) continue;
            for (int d = 0; d <= t.len; d += 8) {
                at(t, d, q);
                float dx = q[0] - e.cx - .5f, dz = q[2] - e.cy - .5f;
                if (dx * dx + dz * dz < 9) return false;
            }
        }
        return true;
    }
}
