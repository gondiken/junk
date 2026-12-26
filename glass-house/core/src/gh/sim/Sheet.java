package gh.sim;

import java.util.ArrayList;
import java.util.List;

/** The stones on the ice and what happens when they move. The same calls always give the same result. */
public final class Sheet {
    public final List<Stone> stones = new ArrayList<Stone>();
    /** How keen this hall's ice is: more drag stops sooner, more bend curls further. */
    public float drag = 1, bend = 1;
    /** 0..1, how hard the moving stone is being swept. */
    public float sweep;
    /** Extra help from the broom you carry. */
    public float broom = 1;
    public Stone running;
    /** Rough patches of frost: x, z, radius for each. They hold a stone back unless it is swept across. */
    public float[] frost = new float[0];
    public static final float FROST = 1.5f;

    private float rough(float x, float z) {
        float m = 0;
        for (int i = 0; i + 2 < frost.length; i += 3) {
            float dx = x - frost[i], dz = z - frost[i + 1], r = frost[i + 2], q = (dx * dx + dz * dz) / (r * r);
            if (q < 1) m = Math.max(m, Math.min(1, (1 - q) * 3));
        }
        return m * FROST;
    }

    /** Set when stones have touched: strongest closing speed since it was last read, and where. */
    public float knock, knockX, knockZ;
    public int knocks;
    private float left;

    public void copy(Sheet o) {
        while (stones.size() > o.stones.size()) stones.remove(stones.size() - 1);
        while (stones.size() < o.stones.size()) stones.add(new Stone());
        running = null;
        for (int i = 0; i < stones.size(); i++) {
            stones.get(i).copy(o.stones.get(i));
            if (o.running == o.stones.get(i)) running = stones.get(i);
        }
        frost = o.frost; drag = o.drag; bend = o.bend; sweep = o.sweep; broom = o.broom; left = o.left; knock = 0; knocks = 0;
    }

    /** Lateral drift of a stone thrown straight, when it has gone `along`. */
    public float drift(float reach, float along, float grip) {
        float v0 = Ice.speed(reach, drag), a = Ice.DRAG * drag;
        // z(t) from v(t) = (v0^1.5 - 1.5 a t)^(2/3); the pull is constant, so the drift is about half of pull times t squared.
        double left = Math.max(0, reach - along);
        double v = Math.pow(2.5 * a * left, 0.4), t = (Math.pow(v0, 1.5) - Math.pow(v, 1.5)) / (1.5 * a);
        return (float) (0.5 * Ice.PULL * bend * grip * t * t);
    }

    /** Sends a stone off so that, untouched, it passes the shot's point. */
    public Stone launch(Shot s, int side, float grip) {
        Stone k = new Stone(side, 0, 0);
        k.number = stones.size();
        k.grip = grip;
        aim(k, s);
        stones.add(k);
        running = k;
        return k;
    }

    private void aim(Stone k, Shot s) {
        float along = Math.min(s.reach, Ice.TEE);
        float v = Ice.speed(s.reach, drag);
        float a = (float) Math.atan2(s.x - s.curl * drift(s.reach, along, k.grip), along);
        // Correct the estimate with the real motion, twice.
        for (int i = 0; i < 2; i++) {
            float got = run(a, v, s.curl, k.grip, along);
            a += (float) Math.atan2(s.x - got, along);
        }
        k.vx = v * (float) Math.sin(a);
        k.vz = v * (float) Math.cos(a);
        k.pull = s.curl;
        k.spin = -s.curl * 1.35f;
        k.moving = true;
    }

    private float run(float a, float v, int curl, float grip, float along) {
        float x = 0, z = 0, vx = v * (float) Math.sin(a), vz = v * (float) Math.cos(a), lx = 0;
        float h = 1 / 60f;
        for (int i = 0; i < 3000; i++) {
            float sp = (float) Math.sqrt(vx * vx + vz * vz);
            float d = Ice.DRAG * drag / (float) Math.sqrt(Math.max(sp, 0.02f)) * h;
            if (sp <= d) break;
            float p = Ice.PULL * bend * grip * curl * h, ux = vx / sp, uz = vz / sp;
            vx += -ux * d + uz * p;
            vz += -uz * d - ux * p;
            lx = x;
            float lz = z;
            x += vx * h; z += vz * h;
            if (z >= along) return lx + (x - lx) * (along - lz) / Math.max(1e-5f, z - lz);
        }
        return x;
    }

    /** Where the running stone would stop if nobody touched it and nobody swept: {x, z}. */
    public void rest(Stone k, float[] out) {
        float x = k.x, z = k.z, vx = k.vx, vz = k.vz, h = 1 / 40f;
        for (int i = 0; i < 1200; i++) {
            float sp = (float) Math.sqrt(vx * vx + vz * vz);
            float d = Ice.DRAG * drag * (frost.length == 0 ? 1 : 1 + rough(x, z)) / (float) Math.sqrt(Math.max(sp, 0.02f)) * h;
            if (sp <= d) break;
            float p = Ice.PULL * bend * k.grip * k.pull * h, ux = vx / sp, uz = vz / sp;
            vx += -ux * d + uz * p;
            vz += -uz * d - ux * p;
            x += vx * h; z += vz * h;
            if (blocked(k, x, z)) break;
        }
        out[0] = x; out[1] = z;
    }

    private boolean blocked(Stone k, float x, float z) {
        for (int i = 0; i < stones.size(); i++) {
            Stone o = stones.get(i);
            if (o == k || o.gone > 0) continue;
            float dx = o.x - x, dz = o.z - z;
            if (dx * dx + dz * dz < 4 * Ice.R * Ice.R && dz > 0) return true;
        }
        return false;
    }

    /** Moves time on; returns whether anything still moves. */
    public boolean advance(float dt) {
        left += dt;
        boolean any = moving();
        while (left >= Ice.STEP) {
            left -= Ice.STEP;
            if (any) any = step(Ice.STEP);
        }
        return any;
    }

    public boolean moving() {
        for (int i = 0; i < stones.size(); i++) if (stones.get(i).moving) return true;
        return false;
    }

    /** Runs until everything rests. */
    public void settle() {
        int n = 0;
        while (n++ < 6000 && step(Ice.STEP)) { }
        left = 0;
    }

    public boolean step(float h) {
        boolean any = false;
        int n = stones.size();
        for (int i = 0; i < n; i++) {
            Stone k = stones.get(i);
            if (!k.moving) continue;
            float sp = k.speed();
            float sw = k == running ? sweep * broom : 0;
            float d = Ice.DRAG * drag * (1 - Ice.SWEEP_DRAG * sw) * (frost.length == 0 ? 1 : 1 + rough(k.x, k.z) * Math.max(0, 1 - sw * 1.15f)) / (float) Math.sqrt(Math.max(sp, 0.02f)) * h;
            if (sp <= d) {
                k.vx = k.vz = 0;
                k.moving = false;
                k.spin = 0;
                continue;
            }
            float p = Ice.PULL * bend * k.grip * k.pull * (1 - Ice.SWEEP_PULL * sw) * h, ux = k.vx / sp, uz = k.vz / sp;
            k.vx += -ux * d + uz * p;
            k.vz += -uz * d - ux * p;
            k.x += k.vx * h;
            k.z += k.vz * h;
            k.turn += k.spin * h;
            // The handle keeps turning almost to the end, then stops with the stone.
            k.spin -= k.spin * h * (0.05f + 0.25f / Math.max(0.12f, sp) * 0.3f);
            any = true;
        }
        if (!any) return false;
        for (int i = 0; i < n; i++) {
            Stone a = stones.get(i);
            if (!a.in) continue;
            for (int j = i + 1; j < n; j++) {
                Stone b = stones.get(j);
                if (!b.in || !(a.moving || b.moving)) continue;
                float dx = b.x - a.x, dz = b.z - a.z, q = dx * dx + dz * dz;
                if (q >= 4 * Ice.R * Ice.R) continue;
                hit(a, b, dx, dz, (float) Math.sqrt(Math.max(q, 1e-9f)));
            }
        }
        for (int i = 0; i < n; i++) {
            Stone k = stones.get(i);
            if (!k.in || !k.moving) continue;
            if (k.z > Ice.BACK + Ice.R || Math.abs(k.x) > Ice.SIDE - Ice.R * 0.6f) k.in = false;
        }
        // A stone that is out slides on a little, for the eye, but touches nothing.
        return any;
    }

    private void hit(Stone a, Stone b, float dx, float dz, float d) {
        float nx = dx / d, nz = dz / d, over = 2 * Ice.R - d;
        a.x -= nx * over / 2; a.z -= nz * over / 2;
        b.x += nx * over / 2; b.z += nz * over / 2;
        float rx = a.vx - b.vx, rz = a.vz - b.vz, closing = rx * nx + rz * nz;
        if (closing <= 0) return;
        // Slow touches lose more of their speed, so stones can come to rest against each other.
        float e = Ice.BOUNCE * Math.min(1, 0.35f + closing * 1.6f);
        float j = (1 + e) * closing / 2;
        float tx = -nz, tz = nx, slip = rx * tx + rz * tz + (a.spin + b.spin) * Ice.R;
        float f = Math.max(-Ice.RUB * j, Math.min(Ice.RUB * j, slip / 6));
        a.vx -= nx * j + tx * f; a.vz -= nz * j + tz * f;
        b.vx += nx * j + tx * f; b.vz += nz * j + tz * f;
        float w = 2 * f / Ice.R;
        a.spin -= w; b.spin -= w;
        a.moving = b.moving = true;
        // After a knock the turn that is left decides the bend, and there is little of it.
        a.pull = clamp(-a.spin / 1.35f) * 0.6f;
        b.pull = clamp(-b.spin / 1.35f) * 0.6f;
        knocks++;
        if (closing > knock) { knock = closing; knockX = (a.x + b.x) / 2; knockZ = (a.z + b.z) / 2; }
    }

    private static float clamp(float v) { return Math.max(-1, Math.min(1, v)); }

    /** Takes away what has left the sheet or never reached it. */
    public void clear() {
        for (int i = stones.size() - 1; i >= 0; i--) {
            Stone k = stones.get(i);
            if (!k.in || k.z < Ice.HOG + Ice.R) stones.remove(i);
        }
        running = null;
    }

    /** Points as things lie: above zero for side 0, below for side 1. */
    public int count() {
        float n0 = nearest(0), n1 = nearest(1), lim = Ice.HOUSE + Ice.R;
        if (Math.min(n0, n1) >= lim) return 0;
        int w = n0 < n1 ? 0 : 1, c = 0;
        float other = Math.min(lim, Math.max(n0, n1));
        for (int i = 0; i < stones.size(); i++) {
            Stone k = stones.get(i);
            if (k.in && k.side == w && k.z > Ice.HOG && k.far() < other) c++;
        }
        return w == 0 ? c : -c;
    }

    public float nearest(int side) {
        float m = 99;
        for (int i = 0; i < stones.size(); i++) {
            Stone k = stones.get(i);
            if (k.in && k.side == side) m = Math.min(m, k.far());
        }
        return m;
    }
}
