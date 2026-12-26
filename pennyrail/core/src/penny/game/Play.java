package penny.game;

import java.util.ArrayList;
import java.util.List;
import penny.audio.Sound;
import penny.gfx.Board;
import penny.gfx.Gl;
import penny.gfx.M4;
import penny.gfx.Mesh;
import penny.gfx.Stage;
import penny.gfx.Toys;
import penny.sim.Layout;
import penny.sim.Sim;

/** One layout on the table: time running forwards and backwards, and everything that moves on it. */
public final class Play {
    /** Standing still before the key is turned, running, a crash playing out, winding back, all home. */
    public static final int WAIT = 0, RUN = 1, CRASH = 2, BACK = 3, HOME = 4, OVER = 5;
    private static final int[] DX = {0, 1, 0, -1}, DY = {-1, 0, 1, 0};
    public final Layout lay;
    public final Board board;
    public final int world;
    public final boolean endless;
    public int mode = WAIT;
    /** Never wound back so far. */
    public boolean clean = true;
    public float since, keyTurn, keySpin;
    private final Sound sound;
    private final Platform device;
    /** Every moment so far, from the one numbered base; only the last few minutes are kept. */
    private final List<Sim> past = new ArrayList<Sim>();
    private int base;
    private Sim sim;
    /** The moment of the last crash; its tumbled cars stand up again as time turns back. */
    private Sim wreck;
    private float now, target, clock, idle;
    private boolean byHand;
    private final int[] shown;
    private final float[] flip, shake;
    private final boolean[] touched;
    private final float[] gate, joy, ready;
    private final float[] hop;
    private int homeCount;
    private final float[] p = new float[3], q = new float[3];
    private final M4 m = new M4();
    public int engine, wagon;
    /** How far the tray is pushed along the table, which itself stays. */
    public float shift;
    /** The very first layout nudges a little. */
    public boolean first;
    /** Whether the player turned a disc since time last stood still. */
    public boolean turned;
    private final int[] start;

    /** Whether every disc lies as it did at the beginning. */
    public boolean unturned() {
        return java.util.Arrays.equals(start, sim.state);
    }


    public Play(Layout l, Toys toys, int world, int seed, Sound sound, Platform device) {
        lay = l;
        this.world = world;
        this.sound = sound;
        this.device = device;
        board = new Board(l, toys, seed);
        endless = l.parade.length > 0;
        sim = new Sim(l);
        past.add(sim);
        int n = l.points.size();
        shown = sim.state.clone();
        start = sim.state.clone();
        flip = new float[n];
        shake = new float[n];
        touched = new boolean[n];
        gate = new float[l.ends.size()];
        joy = new float[l.ends.size()];
        ready = new float[l.ends.size()];
        hop = new float[16];
    }

    public Sim sim() {
        return sim;
    }

    public int home() {
        return sim.delivered;
    }

    // ---- What the player does ------------------------------------------------------------------------------------------

    public void go() {
        if (mode != WAIT) return;
        forget();
        now = sim.tick;
        mode = RUN;
        since = 0;
        sound.play("key", .8f, 0, 1);
        sound.play("whistle", .35f, 0, 1);
        device.tick(.4f);
    }

    /** Drops what came after this moment. */
    private void forget() {
        while (past.size() > sim.tick - base + 1 && past.size() > 1) past.remove(past.size() - 1);
    }

    /** Holds everything still, as when the phone is put away; the key goes on from there. */
    public void pause() {
        if (mode == RUN) still();
    }

    /** Winds time back for as long as the key is held. */
    public void rewind(boolean hold) {
        if (hold && (mode == RUN || mode == WAIT) && sim.tick > 0 && !endless) {
            mode = BACK;
            byHand = true;
            target = base;
            since = 0;
            clean = false;
            now = Math.min(now, sim.tick);
        } else if (!hold && mode == BACK && byHand) still();
    }

    private void still() {
        turned = false;
        mode = WAIT;
        since = 0;
        now = sim.tick;
    }

    /** Turns a disc. */
    public void tap(int i) {
        Layout.Point pt = lay.points.get(i);
        float pan = pan(pt.cx + .5f);
        idle = 0;
        if (mode != RUN && mode != WAIT) {
            shake[i] = 1;
            sound.play("locked", .25f, pan, 1.4f);
            return;
        }
        if (pt.clockwork) {
            shake[i] = 1;
            sound.play("locked", .5f, pan, 1);
            return;
        }
        if (mode == WAIT) forget();
        turned = true;
        for (int k : lay.groups[i]) touched[k] = true;
        if (sim.tap(i)) {
            sound.play("flip", .75f, pan, .94f + .04f * (i % 4));
            device.tick(.5f);
        } else {
            for (int k : lay.groups[i]) shake[k] = 1;
            sound.play("locked", .4f, pan, 1.3f);
        }
    }

    /** A train that is touched toots. */
    public void toot(int i) {
        if (i >= hop.length) return;
        hop[i] = 1;
        sound.play("whistle", .4f, 0, 1.1f + .06f * i);
    }

    private float pan(float x) {
        return (x / lay.w * 2 - 1) * .6f;
    }

    // ---- Time --------------------------------------------------------------------------------------------------------

    public void frame(float dt) {
        clock += dt;
        since += dt;
        for (int i = 0; i < flip.length; i++) {
            flip[i] = Math.max(0, flip[i] - dt / .2f);
            shake[i] = Math.max(0, shake[i] - dt * 3);
            if (shown[i] != sim.state[i]) {
                shown[i] = sim.state[i];
                flip[i] = 1;
                if (mode == RUN && !touched[i]) sound.play("flip", .3f, pan(lay.points.get(i).cx + .5f), 1.2f);
            }
            touched[i] = false;
        }
        for (int i = 0; i < hop.length; i++) hop[i] = Math.max(0, hop[i] - dt * 3);
        idle = mode == RUN ? idle + dt : 0;
        if (mode == RUN) {
            float speed = Sim.PACE;
            // The last one home hurries.
            if (!endless && sim.trains.length > 1 && sim.trains.length - sim.delivered == 1) speed *= 1.3f;
            now += dt * speed;
            keySpin += (1.6f - keySpin) * Math.min(1, dt * 4);
            while (mode == RUN && sim.tick + 1 <= now) step();
        } else if (mode == CRASH) {
            keySpin *= Math.max(0, 1 - dt * 6);
            if (since > 1.05f) {
                if (endless) {
                    mode = OVER;
                    since = 0;
                } else {
                    mode = BACK;
                    byHand = false;
                    since = 0;
                    clean = false;
                    now = sim.tick;
                    target = Math.max(base, sim.tick - 5.2f * Sim.PACE);
                }
            }
        } else if (mode == BACK) {
            float speed = Sim.PACE * (byHand ? Math.min(7, 2.2f + since * 2.5f) : 4.4f);
            now = Math.max(target, now - dt * speed);
            keySpin += (-9 - keySpin) * Math.min(1, dt * 9);
            int t = (int) Math.ceil(now);
            if (t < sim.tick) {
                for (int k = sim.tick - 1; k >= t; k--) if (k % 5 == 0) sound.play("ratchet", .3f, 0, 1.25f - k % 10 * .02f);
                sim = past.get(t - base);
            }
            homeCount = sim.delivered;
            if (now <= target) {
                if (!byHand) still();
                else now = target;
            }
        } else keySpin *= Math.max(0, 1 - dt * 6);
        keyTurn += keySpin * dt;
        gates(dt);
    }

    private void step() {
        Sim s = sim.copy();
        s.step();
        if (!endless) {
            past.add(s);
            if (past.size() > 6000) {
                past.subList(0, 1500).clear();
                base += 1500;
            }
        }
        Sim was = sim;
        sim = s;
        for (int i = 0; i < s.trains.length; i++) {
            Sim.Train t = s.trains[i];
            if (i >= was.trains.length) {
                sound.play("whistle", .4f, 0, 1 + .05f * (i % 6));
                continue;
            }
            Sim.Train o = was.trains[i];
            if (t.gone) {
                if (!o.gone) arrived(t);
                continue;
            }
            s.at(t, 0, p);
            float pan = pan(p[0]);
            if (t.turns != o.turns) {
                sound.play("bump", .6f, pan, 1);
                sound.play("spring", .35f, pan, 1);
                device.tick(.3f);
            }
            if (t.coupledAt != o.coupledAt) {
                sound.play("couple", .8f, pan, 1);
                device.tick(.4f);
            }
            // Wheels over the joints of the rails.
            if ((s.tick + i * 5) % (t.speed > 2 ? 7 : 10) == 0) sound.play(i % 2 == 0 ? "wheel" : "wheel2", .1f, pan, 1 + .05f * (i % 3));
            if ((s.tick + i * 5) % (t.speed > 2 ? 7 : 10) == 3) sound.play(i % 2 == 0 ? "wheel2" : "wheel", .07f, pan, 1.06f + .05f * (i % 3));
        }
        if (s.crashA >= 0) {
            wreck = s;
            mode = CRASH;
            since = 0;
            sound.play("crash", .9f, pan(s.crashX), 1);
            sound.play("crash2", .7f, pan(s.crashX), 1);
            device.tick(1);
        } else if (s.done()) {
            mode = HOME;
            since = 0;
            sound.play("won", .7f, 0, 1);
        }
    }

    private void arrived(Sim.Train t) {
        for (int e = 0; e < lay.ends.size(); e++) if (lay.ends.get(e).colour == t.colour) joy[e] = 1;
        homeCount++;
        sound.play("bell", .7f, 0, .9f + .1f * Math.min(8, homeCount % 9));
        device.tick(.6f);
    }

    private void gates(float dt) {
        for (int i = 0; i < gate.length; i++) {
            Layout.End e = lay.ends.get(i);
            joy[i] = Math.max(0, joy[i] - dt * .6f);
            if (e.kind != Layout.STATION) continue;
            boolean open = false, needs = false;
            for (Sim.Train t : sim.trains) {
                if (t.gone || t.colour != e.colour) continue;
                if (t.needs > 0) needs = true;
                if (t.arriving) open = true;
                else if (t.needs == 0 && t.path[0] >> 1 == e.rail) {
                    Layout.Rail r = lay.rails.get(e.rail);
                    int end = 1 - (t.path[0] & 1);
                    if (r.kind[end] == Layout.STATION && r.at[end] == i && r.len - t.off < 52) open = true;
                }
            }
            float was = gate[i];
            gate[i] += ((open ? 1 : 0) - gate[i]) * Math.min(1, dt * 11);
            if (open && was < .1f && gate[i] >= .1f && mode == RUN) sound.play("gate", .35f, pan(e.cx + .5f), 1);
            ready[i] += ((needs ? 1 : 0) - ready[i]) * Math.min(1, dt * 8);
        }
    }

    // ---- Drawing -----------------------------------------------------------------------------------------------------

    private static float bounce(float t) {
        t = Math.min(1, t);
        return t < .5f ? 4 * t * t : 1 - (1 - Math.abs(2 * t - 1.5f) * 2) * .22f * (1 - t) * 4 * (t < .5f ? 0 : 1);
    }

    private static float wave(float t, float speed) {
        return (float) Math.sin(t * speed);
    }

    public void draw(Stage s, Toys toys, float pitch) {
        s.part(toys.table, m.id().move(lay.w / 2f - shift, -.21f, lay.h / 2f), null, Stage.TABLE, 0, .35f, false);
        s.part(board.plate, m.id(), null, Stage.BOARD, 0, .5f, false);
        s.part(board.rim, m, null);
        s.part(board.rods, m, null);
        s.part(board.bed, m, null, Stage.BED, 0, .3f, false);
        s.part(board.walls, m, null);
        s.part(board.rails, m, null, Stage.PARTS, .95f, 1, true);
        for (Layout.End e : lay.ends) if (e.kind != Layout.BUFFER)
            s.spot(toys.spot, m.id().move(e.cx + .5f, .02f, e.cy + .5f).scale(.56f, 1, .56f), .04f, .03f, .02f, .5f, 0, .55f, 0);
        for (int i = 0; i < lay.points.size(); i++) disc(s, toys, i);
        for (int i = 0; i < lay.ends.size(); i++) end(s, toys, i, pitch);
        for (int i = 0; i < sim.taken.length; i++) if (!sim.taken[i]) waiting(s, toys, i);
        for (int i = 0; i < sim.trains.length; i++) if (!sim.trains[i].gone) train(s, toys, i);
        if (mode == CRASH && since < 1.0f) {
            float k = since < .16f ? since / .16f : 1 - Math.max(0, since - .7f) / .3f;
            k = Math.max(0, k) * (1 + .06f * wave(since, 40) * (1 - since));
            s.part(toys.burst, m.id().move(sim.crashX, 1.0f, sim.crashZ).rx(1.57f - pitch).ry(since * .5f).scale(.8f * k + .001f, .8f * k + .001f, .8f * k + .001f), null);
        }
    }

    private void disc(Stage s, Toys toys, int i) {
        Layout.Point t = lay.points.get(i);
        float f = flip[i], a = (float) Math.atan2(DX[t.heel], DY[t.heel]);
        // Turned over like a coin about the line of its heel; halfway the other side comes up.
        float turn = f <= 0 ? 0 : (f > .5f ? (1 - f) : -f) * (float) Math.PI;
        int side = f > .5f ? 1 - shown[i] : shown[i];
        float up = f <= 0 ? 0 : .34f * (float) Math.sin(f * Math.PI);
        float jig = shake[i] * .09f * wave(clock, 55) + (sim.waiting[t.group] ? .05f * wave(clock, 38) : 0);
        float hint = 0;
        if (mode == RUN && f <= 0 && !t.clockwork && (first || idle > 9)) {
            float h = (clock * 1.3f) % 1;
            hint = h < .3f ? (float) Math.sin(h / .3f * Math.PI) * .09f : 0;
        }
        s.spot(toys.spot, m.id().move(t.cx + .5f, .012f, t.cy + .5f).scale(.6f, 1, .6f), .03f, .02f, .02f, .62f, 1, .7f, .24f);
        m.id().move(t.cx + .5f, up + hint, t.cy + .5f).ry(a).rz(turn + jig);
        s.part(board.discs[i][side], m, null);
    }

    private void end(Stage s, Toys toys, int i, float pitch) {
        Layout.End e = lay.ends.get(i);
        float a = (float) Math.atan2(-DY[e.side], DX[e.side]), x = e.cx + .5f, z = e.cy + .5f;
        if (e.kind == Layout.BUFFER) {
            s.part(toys.stop, m.id().move(x, 0, z).ry(a).move(-.12f, 0, 0), null);
            return;
        }
        if (e.kind == Layout.MOUTH) {
            s.part(toys.mouth, m.id().move(x, 0, z).ry(a), null);
            return;
        }
        float[] c = Toys.TINT[e.colour];
        float j = joy[i], pop = j > 0 ? (float) Math.abs(Math.sin(j * 14)) * j * .13f : 0;
        // With the door on the far side the house stands lower, so that the track into it stays in sight.
        float tall = e.side == 0 ? .72f : 1;
        s.part(toys.house, m.id().move(x, 0, z).ry(a).scale(1, tall, 1), c);
        s.part(toys.houseTop, m.move(0, pop, 0), c);
        s.part(toys.post, m.id().move(x, 0, z).ry(a).move(.415f, 0, -.27f), null);
        s.part(toys.gate, m.move(0, .17f, 0).rx(-1.45f * gate[i]), null);
        float r = ready[i], lift = (e.side == 0 ? .74f : .87f) + pop * 1.6f, south = e.side == 0 ? .27f : .02f, size = .285f * (1 + .06f * wave(j * 20, 1) * j);
        s.part(toys.sign(e.colour), m.id().move(x, lift, z + south).rx(1.57f - pitch).ry(j > 0 ? j * 12.566f * (j > .4f ? 1 : 0) : 0).scale(size, size, size), c);
        if (r > .02f) {
            // Still waiting for its wagon: a small one stands on the roof.
            float q = .78f * r;
            m.id().move(x + (board.keepers[i] != null && board.keepers[i][0] > x ? -.46f : .46f), lift + .08f + hopping(), z + south).rx(.3f).scale(q, q, q);
            s.part(toys.wagon(wagon), m, c, Stage.PARTS, 0, 1, false);
            s.part(toys.emblem(e.colour), m.move(0, Toys.wagonRoof(wagon), 0).scale(.122f, .122f, .122f), c, Stage.PARTS, 0, 1, false);
        }
        float jump = j > 0 ? (float) Math.abs(Math.sin(j * 16)) * .2f * Math.min(1, j * 2) : .012f * Math.max(0, wave(clock + i * 1.7f, 1.3f + .2f * i));
        float sway = j > 0 ? .16f * wave(j, 22) : .035f * wave(clock * .9f + i * 2.3f, 1.1f + .17f * i);
        float[] k = board.keepers[i];
        if (k == null) return;
        s.spot(toys.spot, m.id().move(k[0], .016f, k[1]).scale(.17f, 1, .1f), .02f, .015f, .01f, .55f, 3, .3f, 0);
        s.cut(toys.master(e.colour), m.id().move(k[0], .03f + jump, k[1]).rx(-.72f).rz(sway).scale(.4f, .4f, .4f), Stage.PARTS);
    }

    private float hopping() {
        return .10f * (float) Math.abs(Math.sin(clock * 4.2f)) * (wave(clock, 2.1f) > 0 ? 1 : 0);
    }

    private void waiting(Stage s, Toys toys, int i) {
        Layout.Wagon w = lay.wagons.get(i);
        Layout.Rail r = lay.rails.get(w.rail);
        int a = Math.max(0, w.off - 6), b = Math.min(r.len, w.off + 6);
        float dx = r.x[b] - r.x[a], dz = r.z[b] - r.z[a], l = (float) Math.sqrt(dx * dx + dz * dz);
        // It calls for its train: a ring in its colour runs out from it, and it hops in time with the small one on the roof.
        float[] c = Toys.TINT[w.colour];
        for (int k = 0; k < 2; k++) {
            float u = (clock * .55f + k * .5f) % 1, big = .42f + .42f * u;
            s.spot(toys.spot, m.id().move(w.x, .035f, w.z).scale(big * 1.15f, 1, big * 1.15f), c[0], c[1], c[2], (1 - u * u) * Math.min(1, u * 5), 1, .82f, .15f);
        }
        float hopping = hopping();
        car(s, toys, false, w.colour, w.x, r.y[w.off], w.z, dx / l, 0, dz / l, 0, false, hopping, true);
    }

    private void train(Stage s, Toys toys, int i) {
        Sim.Train t = sim.trains[i];
        float f = mode == RUN ? Math.max(0, Math.min(1, now - sim.tick)) * t.speed : mode == BACK ? -Math.max(0, Math.min(1, sim.tick - now)) * t.speed : 0;
        if (mode == HOME || mode == OVER || mode == CRASH) f = 0;
        Layout.Rail r = lay.rails.get(t.path[0] >> 1);
        if (!t.arriving && r.kind[1 - (t.path[0] & 1)] != Layout.POINT) f = Math.min(f, r.len - t.off);
        float d = 0, inside = t.arriving ? t.off + f - r.len : 0;
        int n = t.cars.length;
        float tremble = mode == WAIT ? (t.speed > 2 ? .012f : .004f) * wave(clock + i, 47) : 0;
        float squash = Math.max(0, 1 - (sim.tick - t.bumpedAt) / 7f);
        float deep = sim.hiddenFrom(t), gone = sim.hiddenTo(t);
        for (int k = 0; k < n; k++) {
            int c = t.cars[t.rev ? n - 1 - k : k], len = c == 0 ? Sim.ENGINE : Sim.CAR;
            float mid = d + len / 2f;
            if ((mid > inside - 12 || inside <= 0) && mid < deep + 1 && mid > gone - 1) {
                sim.at(t, mid - len * .29f - f, p);
                sim.at(t, mid + len * .29f - f, q);
                float dx = p[0] - q[0], dy = p[1] - q[1], dz = p[2] - q[2], l = (float) Math.sqrt(dx * dx + dy * dy + dz * dz), g = t.rev ? -1 : 1;
                float x = (p[0] + q[0]) / 2, y = (p[1] + q[1]) / 2, z = (p[2] + q[2]) / 2;
                float roll = 0, up = (i < hop.length ? (float) Math.abs(Math.sin(hop[i] * 6.3f)) * .07f * hop[i] : 0) + tremble + squash * .03f * (k == 0 ? 1 : 0);
                // Each axle finds the joints by itself.
                if (mode == RUN) roll = .012f * wave(sim.tick + now - sim.tick + k * 5 + i * 3, 1.1f);
                float fallen = mode == CRASH || mode == OVER ? 1 : mode == BACK && !byHand ? 1 - since / .3f : 0;
                if (fallen > 0 && wreck != null && (i == wreck.crashA || i == wreck.crashB)) {
                    float ex = x - wreck.crashX, ez = z - wreck.crashZ, far = (float) Math.sqrt(ex * ex + ez * ez);
                    if (far < 1.25f) {
                        float w = mode == CRASH ? Math.min(1, since / .42f) : 1, fall = ((1 - far / 1.25f) * .75f + .25f) * fallen * fallen * (3 - 2 * fallen), side = ((k + i) % 2 == 0 ? 1 : -1);
                        roll = side * 1.35f * fall * bounce(w);
                        float push = .24f * fall * (1 - (1 - w) * (1 - w));
                        x += ex / Math.max(.2f, far) * push;
                        z += ez / Math.max(.2f, far) * push;
                        up += .3f * fall * (float) Math.sin(w * Math.PI) + .13f * fall * w;
                    }
                }
                car(s, toys, c == 0, t.colour, x, y, z, dx / l * g, dy / l * g, dz / l * g, roll, t.speed > 2, up, false);
            }
            d += len + Sim.GAP;
        }
    }

    private void car(Stage s, Toys toys, boolean lead, int colour, float x, float y, float z, float fx, float fy, float fz, float roll, boolean express, float up, boolean still) {
        float[] c = Toys.TINT[colour];
        float base = y + .066f;
        s.spot(toys.spot, m.id().move(x, y + .021f, z).axes(fx, fy, fz, 0, 1, 0).scale(lead ? .47f : .39f, 1, .25f), .02f, .015f, .01f, .6f * Math.max(0, 1 - up * 2), 0, .5f, 0);
        m.id().move(x, base + up, z);
        m.axes(fx, fy, fz, -fy * fx, (float) Math.sqrt(Math.max(0, 1 - fy * fy)), -fy * fz).rx(roll);
        s.part(lead ? toys.engine(engine) : toys.wagon(wagon), m, c);
        // Express trains wear brass wings.
        if (express) s.part(lead ? toys.wings : toys.fins, m, null, Stage.PARTS, .9f, 1, true);
        if (lead) {
            M4 k = w1.set(m).move(Toys.roofAt(engine), Toys.roof(engine), 0).scale(.128f, .128f, .128f);
            s.part(toys.emblem(colour), k, c);
            k = w1.set(m).move(-.2f, .26f, .155f).rz(-keyTurn * 1.6f - x);
            s.part(toys.windup, k, null, Stage.PARTS, .9f, 1, true);
        } else s.part(toys.emblem(colour), w1.set(m).move(0, Toys.wagonRoof(wagon), 0).scale(.122f, .122f, .122f), c);
    }

    private final M4 w1 = new M4();

    /** The train under a place on the board, or -1. */
    public int trainAt(float x, float z, float reach) {
        for (int i = 0; i < sim.trains.length; i++) {
            Sim.Train t = sim.trains[i];
            if (t.gone) continue;
            for (float d = 0; d <= t.len; d += 8) {
                sim.at(t, d, p);
                float dx = p[0] - x, dz = p[2] - z;
                if (dx * dx + dz * dz < reach * reach) return i;
            }
        }
        return -1;
    }

    public void free(Gl g) {
        for (Mesh k : board.all()) k.free(g);
    }

    public void lost() {
        for (Mesh k : board.all()) k.lost();
    }
}
