package ashore.sim;

import java.util.ArrayList;
import java.util.List;

/** All stretches of the way, in seven lands. Each is put together from pieces that also note one way through them. */
public final class Levels {
    private Levels() { }
    public static final String[] LANDS = {"The Ferry", "The Fishing Boats", "The Steamer", "The Lightship", "The Trench", "The Wall", "The Harbour"};
    /** How many stretches each land has. */
    public static final int[] COUNT = {7, 8, 8, 8, 8, 8, 7};
    public static final int ALL = 54;
    // friends, by number
    public static final int NETWIFE = 1, STOKER = 2, DIVER = 3, BELLGIRL = 4, FIDDLER = 5, SAILMAKER = 6, KEEPER = 7, CROWD = 8;
    public static int land(int n) { int l = 0; while (n >= COUNT[l]) { n -= COUNT[l]; l++; } return l; }
    public static int within(int n) { int l = 0; while (n >= COUNT[l]) { n -= COUNT[l]; l++; } return n; }
    public static int first(int land) { int n = 0; for (int i = 0; i < land; i++) n += COUNT[i]; return n; }

    /** Lays pieces one after the other. z is how far it has got, h how high the last standing place is. */
    static final class B {
        final Level l; float z, h, x; private int sig = 1; static final float HI = 3.7f; final List<float[]> ground = new ArrayList<float[]>(); int look = Level.HULL, box = Level.CRATE;
        B(String id, String name, int land) { l = new Level(id, name, land); }
        B water(float first, float dry) { l.water(first, 7.5f, 11, dry, 3.2f); return this; }
        /** A standing place: w wide, d deep, top high; the way goes on behind it. */
        private float deep; private void needs(float d, String what) { if (deep < d && z > 9.5f) throw new IllegalArgumentException(l.id + ": " + what + " needs a deck " + d + " deep"); }
        Level.Solid deck(float w, float d, float top) { deep = d; Level.Solid s = l.solid(look, x, z + d / 2, w, d, -.6f, top); z += d; h = top; return s; }
        B start(float w, float d, float top) { z = -d / 2; deck(w, d, top); l.start(x, top + .05f, 0); return this; }
        B go(float gx, float gz) { l.step(Level.GO, gx, h, gz, null); return this; }
        B gap(float d) { z += d; return this; }
        B dry(float secs) { l.step(Level.DRY, 0, 0, 0, null).secs = secs; return this; }
        /** Open sand with things lying about; crabs guard it. */
        B sand(float d, int crabs) { float z0 = z; ground.add(new float[]{z0, z0 + d}); dry(d / 6 + 3); for (int i = 0; i < 2; i++) { float s = i % 2 == 0 ? -1 : 1; l.solid(Level.ROCK, x + s * (3.4f + i), z0 + d * (.35f + .3f * i), 1.6f, 1.4f, -.5f, .9f + .3f * i); } for (int i = 0; i < crabs; i++) { Level.Put p = l.beast(Level.CRAB, x + (i % 2 == 0 ? 1.4f : -1.5f) * (1 + i / 2 * .6f), 0, z0 + d * (i + 1f) / (crabs + 1)); p.a = 5.5f; } h = 0; go(x, z0 + 1.4f); z += d; return this; }
        /** A place too high to climb, with a cleat on its edge. */
        B up(float w, float d, float top) { float z0 = z; Level.Grip g = l.cleat(x, top, z0); go(x, z0 - 4.2f); l.step(Level.HOOK, x, top, z0 + .8f, g); deck(w, d, top); return this; }
        /** Boxes to climb, each as high as she can reach. */
        B stairs(float top, float side) { float t = h; int n = (int) Math.ceil((top - h) / 1.45f - .02f); for (int i = 1; i < n; i++) { t = h + (top - h) * i / n; float d = 1.7f; Level.Solid s = l.solid(box, x + side * (i % 2 == 0 ? .5f : -.5f), z + d / 2, 2.6f, d, h > .5f ? h - .4f : -.4f, t); go(s.cx(), z + d / 2); z += d; } h = top; return this; }
        /** Rings to swing on, one after the other, over a hole or over sand. */
        B rings(int n, float apart, float up, boolean hole) { float z0 = z; for (int i = 0; i < n; i++) { float gx = x + (n > 1 ? (i % 2 == 0 ? .5f : -.5f) : 0), gz = z0 + apart * (i + .5f); Level.Grip g = l.ring(gx, h + up, gz); l.step(Level.SWING, gx, h + up, gz, g).r = z0 + apart * (i + 1); } z += apart * n; if (hole) l.hole(x - 60, z0 - .1f, x + 60, z + .1f); return this; }
        /** A wall with a boarded door; something heavy lies near to throw at it. */
        B boards(int thing) { float w = 9; l.solid(Level.WALL, x - w / 2 - 1, z + .4f, w, .8f, -.5f, h + 4.6f); l.solid(Level.WALL, x + w / 2 + 1, z + .4f, w, .8f, -.5f, h + 4.6f); Level.Solid b = l.solid(Level.BOARDS, x, z + .4f, 2, .5f, h - .1f, h + 3); Level.Put t = l.thing(thing, x + 1.5f, h + .02f, z - 3.6f); go(x + .9f, z - 5.0f); l.step(Level.TAKE, 0, 0, 0, t); l.step(Level.TOSS, x, h + 1.3f, z + .1f, b); go(x, z + .4f); z += 1.2f; return this; }
        /** A door that opens while something lies on the plate. */
        B plateDoor(int thing, float side, float tx, float tz, float ty) {
            int s = sig++; l.signals = Math.max(l.signals, sig); Level.Solid p = l.solid(Level.PLATE, x + side, z - 3.4f, 1.7f, 1.7f, h - .3f, h + .16f); p.signal = s; float w = 9; l.solid(Level.WALL, x - w / 2 - 1.1f, z + .4f, w, .8f, -.5f, h + 4.6f); l.solid(Level.WALL, x + w / 2 + 1.1f, z + .4f, w, .8f, -.5f, h + 4.6f); l.solid(Level.DOOR, x, z + .4f, 2.2f, .5f, h - .1f, h + 3).opens(s, 0, 2.9f, 0);
            Level.Put t = l.thing(thing, tx, ty, tz); go(x - side * .4f, z - 4.4f); l.step(Level.TAKE, 0, 0, 0, t); l.step(Level.TOSS, x + side, h + .2f, z - 3.4f, p); go(x, z - .9f); go(x, z + 1.5f); z += 1.4f; return this;
        }
        /** A wall too high for hook and hands. A big crate lies before it: when the water is in it floats up, can be pulled close, and is a step. */
        B raft(float w, float d, float cx) { if (Math.abs(h - HI) > .1f) throw new IllegalArgumentException(l.id + ": a raft needs the height of the water"); float z0 = z, top = h + 1.9f; Level.Solid f = l.solid(Level.FLOAT, x + cx, z0 + 3.9f, 2.2f, 2.2f, 0, 1.95f); go(x + cx * .4f, z0 - .9f); l.step(Level.DRAG, x, 0, z0, f); z += 7.4f; go(x, z + .9f); deck(w, d, top); return this; }
        /** A gate at the bottom of the sea, and its plate far from it: only the big crate is heavy enough, and only the water can bring it. */
        B park(float cx) { if (Math.abs(h - HI) > .1f) throw new IllegalArgumentException(l.id + ": the crate needs the height of the water"); float z0 = z; int s = sig++; l.signals = Math.max(l.signals, sig); Level.Solid p = l.solid(Level.PLATE, x + cx, z0 + 1.7f, 2.8f, 2.8f, -.4f, .16f); p.signal = s; p.on = false; p.act = 2; Level.Solid f = l.solid(Level.FLOAT, x + cx, z0 + 7.6f, 2.2f, 2.2f, 0, 1.95f); go(x + cx, z0 - .6f); l.step(Level.PARK, x + cx, h, z0, f).to = p; dry(5); h = 0; go(x, z0 + 3.4f); float g = z0 + 12; l.solid(Level.WALL, x - 9, g, 15.6f, 1, -.5f, 6.4f); l.solid(Level.WALL, x + 9, g, 15.6f, 1, -.5f, 6.4f); l.solid(Level.WALL, x, g, 2.6f, .8f, 3, 6.4f); l.solid(Level.DOOR, x, g, 2.4f, .5f, -.1f, 3).opens(s, 0, 2.9f, 0); go(x, g - 1.4f); go(x, g + 1.6f); z = g + 6; return this; }
        /** A soft bell lies too far from a wall that is too high: it has to be pulled there first. */
        B coax(float rise) { Level.Put j = l.beast(Level.JELLY, x - 2.4f, h - .05f, z - 10); go(x + 1.2f, z - 1.6f); l.step(Level.COAX, x, h, z, l.beasts.size() - 1); l.step(Level.HOP, x, h, z - 3, l.beasts.size() - 1).r = 9; h += rise; go(x, z + 1); return this; }
        /** Lays pieces written down in short: name:numbers, one after the other. */
        B lay(String script) {
            for (String t : script.trim().split("\\s+")) { if (t.isEmpty()) continue;
                int c = t.indexOf(':'); String n = c < 0 ? t : t.substring(0, c); String[] q = c < 0 ? new String[0] : t.substring(c + 1).split(","); float[] a = new float[6]; for (int i = 0; i < q.length; i++) a[i] = Float.parseFloat(q[i]); int k = q.length;
                if (n.equals("d")) deck(a[0], a[1], h + a[2]); else if (n.equals("s")) sand(a[0], (int) a[1]); else if (n.equals("pots")) { for (int i = 0; i < (int) a[0]; i++) l.beast(Level.POT, x + (i % 3 - 1) * 2.4f, 0, z - 9 + 2.2f * i).a = 7; }
                else if (n.equals("U")) up(a[0], a[1], HI); else if (n.equals("up")) up(a[0], a[1], h + a[2]); else if (n.equals("T")) stairs(HI, a[0]); else if (n.equals("t")) stairs(h + a[0], a[1]); else if (n.equals("r")) rings((int) a[0], k > 1 ? a[1] : 6.8f, 4.6f, false); else if (n.equals("R")) rings((int) a[0], k > 1 ? a[1] : 6.8f, 4.6f, true);
                else if (n.equals("bo")) { needs(6, "bo"); boards((int) a[0]); } else if (n.equals("pl")) { needs(7, "pl"); plateDoor((int) a[0], a[1], x - a[1], z - 5.2f, h); } else if (n.equals("ra")) raft(a[0], a[1], a[2]); else if (n.equals("park")) park(a[0]); else if (n.equals("coax")) { needs(11, "coax"); coax(a[0]); } else if (n.equals("ch")) chainBridge(a[0], a[1], 2.2f); else if (n.equals("ee")) eels((int) a[0], 3.8f, a[1]);
                else if (n.equals("je")) jellies((int) a[0], 5, k > 1 ? a[1] : .4f); else if (n.equals("ray")) ray(a[0], a[1]); else if (n.equals("bi")) bird(5, a[0]); else if (n.equals("mo")) mover(a[0], a[1], a[2]); else if (n.equals("li")) lift(a[0], a[1]); else if (n.equals("down")) { go(x, z + 1.5f); h = 0; } else if (n.equals("low")) h = 0; else if (n.equals("find")) l.thing(Level.FIND, x + a[0], a[2], z - a[1]); else if (n.equals("he")) heart(a[0], z - a[1]); else if (n.equals("gu")) { Level.Put g = l.beast(Level.GULL, x + a[0], h + 5, z - a[1]); g.a = 0; g.c = 1; } else if (n.equals("an")) l.beast(Level.ANGLER, x + a[0], 0, z - a[1]); else if (n.equals("ur")) urchins((int) a[0], a[1]); else if (n.equals("rock")) l.solid(Level.ROCK, x + a[0], z - a[1], 2.2f, 2, -.5f, 1.2f);
                else throw new IllegalArgumentException(l.id + " " + t);
            } return this;
        }
        /** A chain that lets a gangway down. */
        B chainBridge(float d, float cx, float cy) { int s = sig++; l.signals = Math.max(l.signals, sig); Level.Grip g = l.chain(x + cx, h + cy, z + 1.2f, s); l.solid(Level.WALL, x + cx, z + 1.4f, .7f, .5f, -.5f, h + cy + .7f); Level.Solid p = l.solid(Level.PLANKS, x, z + d / 2, 2.6f, d + .3f, h - .32f, h - .04f); p.dy = 0; p.y0 += 9; p.y1 += 9; p.opens(s, 0, -9, 0); go(x, z - 1.4f); l.step(Level.CHAINS, 0, 0, 0, g); l.step(Level.GO, x, 0, z + d + .6f, null).secs = 3.2f; z += d; return this; }
        /** Eels shoot out across the way in a steady beat. */
        B eels(int n, float apart, float beat) { float z0 = z; for (int i = 0; i < n; i++) { float s = i % 2 == 0 ? -1 : 1, ez = z + apart * (i + .6f); Level.Put p = l.beast(Level.EEL, x + s * 3.1f, h + .75f, ez); p.a = s < 0 ? (float) Math.PI / 2 : (float) -Math.PI / 2; p.b = 3.6f; p.period = beat; p.phase = i * .8f; l.step(Level.LURE, x, 0, ez + 1.3f, l.beasts.size() - 1); } z += apart * n; Level.Solid f = l.solid(look, x, (z0 + z) / 2, 6.6f, z - z0, -.6f, h); f.look = Level.PIPE; l.solid(Level.WALL, x - 3.6f, (z0 + z) / 2, .6f, z - z0, -.6f, h + 3); l.solid(Level.WALL, x + 3.6f, (z0 + z) / 2, .6f, z - z0, -.6f, h + 3); return this; }
        /** Soft bells left hanging in the air by the water; they throw her up. */
        B jellies(int n, float apart, float rise) { float y = h; for (int i = 0; i < n; i++) { float jx = x + (n > 1 ? (i % 2 == 0 ? .6f : -.6f) : 0), jz = z + apart * (i + .55f); y += i == 0 ? .2f : rise; Level.Put p = l.beast(Level.JELLY, jx, y, jz); p.phase = i; l.step(Level.HOP, jx, y, jz, l.beasts.size() - 1); } z += apart * n; return this; }
        /** A ray passes when the water is in and tows whoever hooks it. */
        B ray(float d, float cx) { float z0 = z; Level.Put r = l.beast(Level.RAY, x + cx, 2.6f, z0 - 5); r.a = 0; r.c = d + 12; r.period = 5.2f; go(x, z0 - .9f); l.step(Level.RIDE, x, 0, z0 + d - .6f, l.beasts.size() - 1); z += d; return this; }
        /** A big bird that carries her up when it is hooked. */
        B bird(float d, float rise) { Level.Put g = l.beast(Level.GULL, x, h + 4.6f, z - 1); g.a = 0; g.c = 1; g.b = rise / 2.0f; g.extra = 1; go(x, z - 2.2f); l.step(Level.RIDE, x, h + rise, z + d + 1, l.beasts.size() - 1); z += d; h += rise; return this; }
        /** Something hanging from a crane goes to and fro over the hole. */
        B mover(float d, float secs, float at) { Level.Solid s = l.solid(Level.LIFT, x, z + 1.3f, 2.6f, 2.4f, h - .4f, h); s.moves(0, 0, d - 2.7f, secs, at); l.step(Level.WET, 0, 0, z + 1.3f, s).secs = 0; l.step(Level.WET, 0, 1, z + d - 1.3f, s).secs = 1; go(x, z + d + .8f); l.hole(x - 60, z - .05f, x + 60, z + d + .05f); z += d; return this; }
        B lift(float rise, float secs) { Level.Solid s = l.solid(Level.LIFT, x, z + 1.2f, 2.6f, 2.4f, h - .4f, h); s.moves(0, rise, 0, secs, 0); l.step(Level.WET, 0, 0, z + 1.2f, s).secs = 0; l.step(Level.WET, 0, 1, z + 1.2f, s).secs = 1; z += 2.5f; h += rise; go(x, z + .8f); return this; }
        B urchins(int n, float side) { for (int i = 0; i < n; i++) l.beast(Level.URCHIN, x + side + (i - (n - 1) / 2f) * 1.1f, h, z - 3.2f); return this; }
        B find(float fx, float fy, float fz) { l.thing(Level.FIND, fx, fy, fz); return this; }
        B heart(float fx, float fz) { l.thing(Level.HEART, fx, h + .2f, fz); return this; }
        B say(String who, String words) { l.say(z - 6, who, words); return this; }
        /** The lamp that shows the others the way is clear. */
        Level end(float w) { float z0 = z; deck(w, 6, h); go(x, z0 + 1.2f); Level.Grip g = l.lamp(x, h + 2.1f, z0 + 4.2f); l.step(Level.HOOK, x, h, z0 + 4, g); l.endZ = z0 + 4; if (l.first > 1e8f) chasm(); return dressed(l); }
        /** Where no water comes there is nothing below but depth, except on open sand. */
        void chasm() { float at = 3; for (float[] g : ground) { if (g[0] > at) l.hole(-300, at, 300, g[0]); at = g[1]; } l.hole(-300, at, 300, 9000); }
        /** Refuges with gangways, a bell on each, and people who follow. */
        Level crossing(int people, float[] ways, int crabs, float top) {
            l.folk = people; float d = 5.4f, r = 7; z = -d / 2; l.solid(look, x, 0, 9, d, -.6f, top); h = top; l.start(x, top + .05f, 1); l.refuge.add(new float[]{x, top, -.6f}); z = d / 2; int k = 1;
            for (float w : ways) { l.solid(Level.TILT, x, z + r / 2, 3, r, -.6f, top).ramp(-top); float sandy = w; z += r; float z0 = z; for (int i = 0; i < crabs; i++) { Level.Put p = l.beast(Level.CRAB, x + (i % 2 == 0 ? 3.2f : -3.4f), 0, z0 + sandy * (i + 1f) / (crabs + 1)); p.a = 6; } if (sandy > 7) { l.solid(Level.ROCK, x - 4.6f, z0 + sandy * .5f, 2, 1.8f, -.4f, 1.1f); l.thing(Level.STONE_, x + 2.6f, 0, z0 + 1); } z += sandy; Level.Solid s = l.solid(Level.TILT, x, z + r / 2, 3, r, -.6f, 0); s.ramp(top); z += r; l.solid(look, x, z + d / 2, 9, d, -.6f, top); float mid = z + d / 2; l.refuge.add(new float[]{x, top, mid + .6f}); Level.Grip b = l.grip(Level.BELL, x + 2.9f, top + 2, mid + .4f); b.signal = k; dry(6); h = 0; go(x, z0 + 1); h = top; go(x, mid - .6f); l.step(Level.CROSS, x, top, mid - .6f, b).secs = k; z += d; k++; }
            Level.Grip g = l.lamp(x - 2.6f, top + 2.1f, z - 1.2f); go(x, z - 3); l.step(Level.HOOK, x, h, z, g); l.endZ = z; return dressed(l);
        }
        /** A round place for one of the great ones. */
        Level arena(int great) {
            float d = 5; z = -d / 2; l.solid(look, x, 0, 10, d, -.6f, HI); l.start(x, HI + .05f, 0); float c = 17; l.great = great; l.gx = x; l.gy = 0; l.gz = c; l.posts.add(new float[]{x - 6.5f, 0, c - 6}); l.posts.add(new float[]{x + 6.5f, 0, c - 6}); l.posts.add(new float[]{x - 7.5f, 0, c + 6}); l.posts.add(new float[]{x + 7.5f, 0, c + 6});
            l.solid(Level.TILT, x, 2.5f + 3.2f, 3, 6.4f, -.6f, HI).ramp(-HI); for (int i = 0; i < 3; i++) l.thing(Level.STONE_, x + (i - 1) * 8.5f, 0, c + (i % 2 == 0 ? 0 : 9)); l.thing(Level.HEART, x, 0, c + 10.5f); h = 0; go(x, 9.2f); l.step(Level.FIGHT, 0, 0, 0, null); z = c + 14; h = HI; Level.Grip g = l.cleat(x, HI, z); l.step(Level.HOOK, x, HI, z + .8f, g); Level.Solid s = l.solid(look, x, z + 3, 10, 6, -.6f, HI); Level.Grip p = l.lamp(x, HI + 2.1f, z + 4.2f); l.step(Level.HOOK, x, HI, z + 4, p); l.endZ = z + 4; return dressed(l);
        }
    }

    /** Far things that make the place: fixed for each stretch. */
    private static Level dressed(Level l) {
        int[][] K = {{17, 10, 11, 18, 8, 12}, {17, 5, 15, 2, 18, 5}, {17, 11, 9, 8, 18, 2}, {7, 4, 6, 4, 18, 2}, {6, 7, 18, 9, 2, 8}, {18, 10, 9, 3, 8, 2}, {17, 5, 11, 12, 8, 13}}; int[] k = K[l.land]; double s = l.id.hashCode() % 1000; int n = (int) (l.endZ / 6) + 6;
        for (int i = 0; i < n; i++) { float a = ashore.gfx.V.hash(s + i * 1.7), b = ashore.gfx.V.hash(s + i * 2.9 + 4), c = ashore.gfx.V.hash(s + i * 4.1 + 9); float side = i % 2 == 0 ? -1 : 1; int kind = k[(int) (a * k.length)]; float off = kind == 1 ? 34 + 40 * b : kind == 7 ? 15 + 16 * b : kind == 17 ? 17 + 12 * b : kind == 18 ? 13 + 12 * b : 9.5f + 16 * b * b; if (l.great > 0) off += 15; l.dress(kind, side * off, 0, -6 + i * (l.endZ + 50) / n, c * 6.28f, .8f + .7f * a); }
        for (int i = 0; i < 3; i++) l.dress(1, (i - 1) * 46 + (i == 1 ? 18 : 0), 0, l.endZ + 34 + 30 * ashore.gfx.V.hash(s + i), 1.2f + i, 1.25f); for (int i = 0; i < 2; i++) l.dress(1, (i == 0 ? -1 : 1) * (36 + 14 * ashore.gfx.V.hash(s + i + 20)), 0, l.endZ * (.3f + .5f * i), .5f + 2.4f * ashore.gfx.V.hash(s + i + 30), 1); if (l.land < 4 && l.first < 1e8f) l.dress(16, (((int) Math.abs(s)) % 2 == 0 ? -1 : 1) * 11.5f, 0, -14, (float) (s % 7), l.endZ + 60); return l;
    }

    /** Short places to try one idea in. */
    public static final String[] LESSON = {"Run and climb", "Swing", "Light and heavy", "The water", "Heavy things float", "Crabs", "Links, or the soft spot", "Bring them over"};
    public static Level lesson(int i) {
        switch (i) {
            case 0: return begin("x1", LESSON[0], 0, HU, 0, 0, 0, 0, "s:9,0 U:9,6 t:2.6,1 d:8,4").end(6);
            case 1: return begin("x2", LESSON[1], 0, HU, 0, 0, 0, 0, "r:1 d:7,5 r:2 d:8,5").end(6);
            case 2: return begin("x3", LESSON[2], 0, HU, 0, 0, 0, 0, "bo:1 d:8,9 pl:0,2.4 d:7,4").end(6);
            case 3: return begin("x4", LESSON[3], 0, HU, 3, 8, 7, 22, "s:19,0 U:9,5 s:16,0 U:8,4").end(6);
            case 4: return begin("x5", LESSON[4], 0, HU, 3, 6, 15, 12, "ra:8,6,1.5 d:7,4").end(6);
            case 5: return begin("x6", LESSON[5], 0, HU, 0, 0, 0, 0, "s:16,3 U:8,8 pl:1,2.2 d:7,4").end(6);
            case 6: { B b = new B("x7", LESSON[6], 1); b.look = DK; return b.arena(Great.CRAB); }
            default: { B b = new B("x8", LESSON[7], 0); b.l.water(12, 8, 8, 24, 3.2f); return b.crossing(8, new float[]{9}, 2, HI); }
        }
    }
    public static Level make(int n) { int a = land(n), i = within(n); Level l = a == 0 ? ferry(i) : a == 1 ? fleet(i) : a == 2 ? steamer(i) : a == 3 ? lightship(i) : a == 4 ? trench(i) : a == 5 ? wall(i) : harbour(i); return l; }
    private static final float HI = B.HI; private static final float DP = Level.DECK;

    private static B begin(String id, String name, int land, int look, float first, float signs, float stay, float dry, String script) { B b = new B(id, name, land); b.look = look; if (first > 0) b.l.water(first, signs, stay, dry, 3.2f); b.start(9, 6, HI); return b.lay(script); }
    /** Two calls for help on two sides, and water that leaves time for one, or for both if she is quick. */
    private static B calls(B b, int friend, String who, String says, int lookA, String others, String cry, float away, int guards) {
        float z0 = b.z; b.sand(13, 0); b.l.say(z0 - 5, who, says); b.l.say(z0 - 1.5f, "Voices", cry); Level.Put a = b.l.thing(Level.MAN, -away, 1.9f, z0 + 12); a.extra = friend; b.l.solid(lookA, -away, z0 + 12.4f, 2.6f, 2.6f, -.4f, 1.9f); Level.Put c = b.l.thing(Level.MAN, away, 1.9f, z0 + 16); c.extra = CROWD; b.l.solid(Level.CRATE, away, z0 + 16.4f, 2.8f, 2.8f, -.4f, 1.9f); b.l.helps = new String[]{who, others};
        for (int i = 0; i < guards; i++) { b.l.beast(Level.CRAB, -away + 3.6f + i, 0, z0 + 9 + i * 2).a = 7; b.l.beast(Level.CRAB, away - 4 - i, 0, z0 + 12 + i * 2).a = 7; } b.sand(14, 0); return b.lay("U:9,5");
    }
    private static final int DK = Level.DECK, IR = Level.IRON, BN = Level.BONE, RK = Level.ROCK, CO = Level.CORAL, ST = Level.STONE, HU = Level.HULL;

    private static Level ferry(int i) {
        B b;
        switch (i) {
            case 0: { b = new B("f1", "Down the side", 0); b.start(10, 7, 4.2f); b.l.say(-9, "Nell", "Touch and slide: I run."); b.l.solid(Level.CRATE, 0, b.z + 1.2f, 3, 2.4f, -.4f, 2.4f); b.h = 2.4f; b.go(0, b.z + 1.2f); b.z += 2.4f; b.lay("s:9,0"); b.l.say(b.z - 7, "Nell", "Touch the iron and the hook flies to it."); b.lay("U:10,6 find:-3.4,2,3.7 r:1,6.4 d:9,5 s:10,0 T:1 d:8,4"); return b.end(10); }
            case 1: return begin("f2", "The first water", 0, HU, 5.5f, 8, 8, 24, "s:16,0 U:9,5 s:15,0 T:1 d:8,4 s:17,0 find:4.6,9,0 U:8,5 r:1 d:7,4").end(9);
            case 2: return begin("f3", "Light and heavy", 0, HU, 34, 8, 9, 24, "bo:1 d:8,4 s:12,1 U:8,9 pl:0,2.4 d:7,3 s:15,1 find:-4,8,0 T:-1 d:8,8 bo:0 d:7,3").end(8);
            case 3: return begin("f4", "Ropes in the rigging", 0, HU, 24, 7.5f, 10, 22, "r:2 d:6,4 r:1 d:6,4 t:2.6,1 d:6,4 r:2 d:7,8 bo:1 d:7,3 r:3 find:3.6,12,0 d:7,4").end(7);
            case 4: { b = begin("f5", "Heavy things float", 0, HU, 12, 7.5f, 13, 20, "s:14,0 U:9,6 ra:8,6,-2.4"); return b.lay("r:1 d:7,5,-1.9 s:16,1 find:-4.5,8,0 U:9,6 ra:8,6,2.6 r:2 d:7,4").end(8); }
            case 5: return begin("f6", "Pincers", 0, HU, 22, 7.5f, 10, 22, "s:13,2 U:8,8 bo:1 d:8,3 s:16,3 he:3.4,6 T:1 d:7,9 pl:0,2.3 d:7,4 s:18,3 find:5,9,0 U:8,5 r:2 d:7,4").end(8);
            default: { b = new B("f7", "Bring them over", 0); b.l.water(9, 8, 10, 26, 3.2f); return b.crossing(12, new float[]{8, 10}, 0, HI); }
        }
    }
    private static Level fleet(int i) {
        B b;
        switch (i) {
            case 0: return begin("b1", "Boat to boat", 1, DK, 20, 7.5f, 10, 22, "r:1 d:5,4 s:12,2 U:6,4 r:2 d:5,4 s:15,2 T:1 d:6,4 r:2 d:6,7 bo:0 find:-4.6,14,0 s:14,2 U:6,4").end(8);
            case 1: return begin("b2", "The net loft", 1, DK, 24, 7.5f, 10, 22, "ch:7,2.6 d:7,5 up:6,4,3.9 r:2 d:6,5 ch:7,-2.6 d:6,5 find:2.4,2,7.6 r:1 d:7,9 pl:1,2.2 d:6,4 up:6,5,3.9 r:2 d:6,4").end(7);
            case 2: return begin("b3", "Iron pots", 1, DK, 20, 7.5f, 11, 22, "s:17,1 pots:3 U:8,8 bo:0 d:7,4 s:15,2 T:-1 d:7,9 pl:1,-2.2 d:6,4 r:2 d:6,4 s:18,0 pots:4 find:5,8,0 U:8,5").end(7);
            case 3: { b = begin("b4", "Two calls for help", 1, DK, 7, 6.5f, 10, 24, ""); calls(b, NETWIFE, "Net mender", "Here! The mast is giving way!", Level.CRATE, "Six people", "Over here! We are six!", 11, 1); return b.lay("r:2 d:6,8 bo:0 find:-3,3,3.7 d:7,4 s:14,2 U:7,5").end(9); }
            case 4: return begin("b5", "Crates and masts", 1, DK, 13, 7.5f, 13, 20, "s:15,1 U:9,6 ra:7,5,3 r:2 d:6,9 pl:0,-2.2 d:6,4 r:3 find:4,8,0 d:8,5,-1.9 ra:7,5,-2.6").end(8);
            case 5: return begin("b6", "Swinging cargo", 1, DK, 0, 0, 0, 0, "mo:9,6.5,0 d:5,4 R:1 d:5,4 mo:9,5.5,.3 d:6,8 bo:1 d:6,4 R:2 find:2,2,3.7 d:5,3 mo:9,5.5,0 mo:9,5.5,.5 d:6,4 ch:7,2.4 d:6,4").end(7);
            case 6: { b = new B("b7", "Across the nets", 1); b.look = DK; b.l.water(10, 7.5f, 10, 25, 3.2f); return b.crossing(16, new float[]{9, 11}, 2, HI); }
            default: { b = new B("b8", "The house that walks", 1); b.look = DK; b.l.water(45, 8, 9, 50, 3.2f); return b.arena(Great.CRAB); }
        }
    }
    private static Level steamer(int i) {
        B b;
        switch (i) {
            case 0: return begin("s1", "The hole in her side", 2, IR, 20, 7.5f, 10, 22, "s:14,2 U:8,4 ee:3,3.4 d:8,4 r:1 d:6,8 bo:1 d:6,3 ee:3,3.2 d:7,4 s:16,3 find:3,8,0 U:7,5").end(8);
            case 1: return begin("s2", "Coal bunkers", 2, IR, 15, 7.5f, 13, 20, "s:15,2 U:9,6 ra:8,9,-2.6 bo:1 d:7,3 r:2 d:6,4 s:16,3 find:-5,9,0 U:9,7 park:-2.6 U:7,5").end(7);
            case 2: return begin("s3", "Lifts and chains", 2, IR, 0, 0, 0, 0, "li:4,6 d:6,5 ch:7,2.4 d:6,5 mo:9,6,0 d:6,5 li:3.6,5.5 d:6,8 pl:1,2.2 find:-2,4,11.3 d:6,4 R:2 d:6,4 mo:9,5,.4 mo:9,5,0 d:6,4").end(7);
            case 3: return begin("s4", "The pipes", 2, IR, 0, 0, 0, 0, "ee:4,3 d:7,9 pl:1,2.3 d:6,3 ee:4,2.8 d:7,4 find:-2.5,2,3.7 t:2.6,1 d:7,5 R:1 d:6,4 ee:4,2.6 d:7,8 bo:0 d:6,3").end(7);
            case 4: { b = begin("s5", "The burning boiler", 2, IR, 7, 6.5f, 10, 24, ""); calls(b, STOKER, "Stoker", "The valve! If I let go, it blows!", IR, "Nine people", "We are stuck behind the coal! Nine of us!", 11.5f, 2); return b.lay("ee:3,3 d:7,5 r:2 find:3,9,0 d:7,9 pl:0,2.3 d:6,4 s:15,3 U:7,5").end(9); }
            case 5: { b = begin("s6", "The diver's bell", 2, IR, 20, 7.5f, 10, 24, ""); b.l.say(-9, "Diver", "Break that door, and bring me air!"); b.lay("s:13,3 U:8,8 bo:1 d:8,7"); Level.Put d = b.l.thing(Level.MAN, -2.6f, HI, b.z - 3); d.extra = DIVER; b.go(-1.2f, b.z - 5); b.l.step(Level.TAKE, 0, 0, 0, d); return b.lay("r:2 d:6,4 ee:3,3 d:6,5 s:15,2 find:3,9,0 U:9,7 park:2.6 U:7,4 r:2 d:6,4").end(8); }
            case 6: { b = new B("s7", "Everybody off", 2); b.look = IR; b.l.water(10, 7, 10, 24, 3.2f); return b.crossing(20, new float[]{9, 12}, 3, HI); }
            default: { b = new B("s8", "What lives in the boiler", 2); b.look = IR; b.l.water(60, 8, 9, 60, 3.2f); return b.arena(Great.EEL); }
        }
    }
    private static Level lightship(int i) {
        B b;
        switch (i) {
            case 0: return begin("l1", "The soft ones", 3, BN, 24, 7.5f, 10, 22, "je:1 d:6,4,3 je:2 d:6,4 r:1 d:6,12 coax:3.2 d:6,4 r:2 find:0,8,0 d:6,4 je:2 d:7,4").end(8);
            case 1: { b = begin("l2", "Riding the ray", 3, BN, 8, 7.5f, 14, 14, "ray:26,2.2 d:8,5 s:14,2 U:8,5 r:1 d:8,5 ray:28,-2.2 find:-4,12,0 d:7,4"); b.l.say(-9, "Nell", "When the water is in, a big ray swims past. I can hook it!"); return b.end(8); }
            case 2: return begin("l3", "Whale bones", 3, BN, 18, 7.5f, 10, 20, "r:3,6.6 d:6,5 je:1 d:5,4,3 r:2 d:6,8 bo:2 d:6,4 find:2,2,6.7 je:2,1 d:6,5 r:3 d:6,12 coax:3.2 d:6,4").end(7);
            case 3: return begin("l4", "Kelp", 3, CO, 14, 7.5f, 13, 20, "s:18,3 U:9,6 ra:7,5,2.8 je:2 d:6,5,2 r:1 d:6,4 s:18,4 find:5,9,0 U:9,7 park:2.4 U:7,4 je:1 d:6,4,3").end(7);
            case 4: { b = begin("l5", "The bell in the mist", 3, BN, 7, 6.5f, 10, 24, ""); calls(b, BELLGIRL, "Bell girl", "I ring when the water comes. Please get me down!", CO, "Eight people", "Here! Eight of us, and a baby!", 12, 2); return b.lay("je:2 d:6,4,2 r:2 d:6,8 bo:2 find:-2.4,3,5.7 d:6,4 s:16,3 U:7,5").end(9); }
            case 5: return begin("l6", "Between two rays", 3, BN, 7, 7.5f, 15, 13, "ray:24,-2.2 d:6,5 ray:24,2.2 d:6,5 je:1 d:6,4,3 r:2 find:0,8,0 d:6,4 s:9,1 U:7,6 ray:30,-2.2 d:6,5").end(7);
            case 6: { b = new B("l7", "Over the bone field", 3); b.look = BN; b.l.water(9, 7, 10, 24, 3.2f); return b.crossing(24, new float[]{10, 12}, 4, HI); }
            default: { b = new B("l8", "Arms round the light", 3); b.look = BN; b.l.water(48, 8, 9, 50, 3.2f); return b.arena(Great.OCTOPUS); }
        }
    }
    private static Level dark(B b) { b.l.dark = true; return b.end(7); }
    private static Level trench(int i) {
        B b;
        switch (i) {
            case 0: return begin("t1", "The edge", 4, RK, 0, 0, 0, 0, "R:2 d:6,4 mo:10,6.5,0 d:6,4 R:2 find:-2,2,3.7 d:6,8 pl:1,2.2 d:6,4 R:3 d:5,4 mo:9,5,0 mo:9,5,.5 d:6,4 ch:7,2.4 d:6,4").end(7);
            case 1: { b = begin("t2", "False lanterns", 4, RK, 0, 0, 0, 0, "down s:22,0 an:3.6,14 an:-3.9,5 rock:-1.4,17 T:1 d:7,8 bo:1 d:7,4 down s:24,2 an:-3.4,17 an:3.2,10 an:-2.8,4 find:-4.5,12,0 U:7,5"); b.l.say(-9, "Nell", "Careful. Some of those lights are fish with big teeth."); return dark(b); }
            case 2: return dark(begin("t3", "Down and down", 4, RK, 0, 0, 0, 0, "s:12,1 an:3.4,5 U:7,12 coax:3.2 d:7,4 ee:3,3 d:7,5 find:2.6,2,6.9 R:2 d:6,4 li:3.6,5.5 d:6,4 s:20,2 an:3.4,14 an:-3.4,7 T:-1 d:7,4"));
            case 3: { b = begin("t4", "The fiddler", 4, RK, 0, 0, 0, 0, "R:2 d:7,9 pl:1,2.3 d:8,7"); b.l.say(-9, "Fiddler", "The animals leave me alone while I play. Come up here!"); Level.Put a = b.l.thing(Level.MAN, 2.4f, HI, b.z - 2); a.extra = FIDDLER; b.go(.8f, b.z - 4); b.l.step(Level.TAKE, 0, 0, 0, a); return dark(b.lay("mo:9,6,0 d:6,4 s:18,2 an:3.2,11 an:-3.3,5 U:7,8 bo:1 find:-3,3,3.7 d:6,4 R:2 d:6,4 ee:3,2.8 d:6,4")); }
            case 4: return dark(begin("t5", "Alone", 4, RK, 18, 7.5f, 10, 20, "s:16,2 an:-4,8 U:6,5 je:2,1 d:6,5,3 ee:3,2.8 r:1 d:6,4 find:2,2,6.7 r:2 d:6,4 s:19,3 an:3.6,9 T:1 d:7,9 pl:0,-2.2 d:6,4 r:2 d:6,4"));
            case 5: return dark(begin("t6", "Something else is here", 4, CO, 14, 7.5f, 14, 18, "s:16,2 U:9,6 ra:7,5,-2.6 d:6,3,-1.9 ray:24,2 d:9,7 find:-5,16,0 park:-2.4 U:7,5 je:2,1 d:6,4,3"));
            case 6: { b = new B("t7", "Lanterns in the dark", 4); b.look = RK; b.l.dark = true; b.l.water(10, 8, 10, 24, 3.2f); return b.crossing(24, new float[]{10, 13}, 4, HI); }
            default: { b = new B("t8", "The light below", 4); b.look = RK; b.l.dark = true; b.l.water(60, 8, 9, 60, 3.2f); return b.arena(Great.ANGLER); }
        }
    }
    private static B windy(B b, float x) { b.l.wind = true; b.l.windX = x; return b; }
    private static Level wall(int i) {
        B b;
        switch (i) {
            case 0: return begin("w1", "First ledges", 5, RK, 0, 0, 0, 0, "t:4,1 d:6,4 up:6,4,4.2 je:1 d:5,4,3 up:5,4,3.9 find:-2,2,18.8 R:1 d:6,4 li:4,5.5 d:6,4 up:6,12,4 coax:3.2 d:6,4 R:2 d:6,4").end(6);
            case 1: return begin("w2", "Carried by birds", 5, RK, 0, 0, 0, 0, "bi:4.6 d:6,5 R:2 d:6,6 bi:4.6 d:6,8 bo:1 find:2.4,3,12.9 d:6,4 gu:2,2 R:2 d:6,4 ch:7,2.4 d:6,5 bi:4.4 d:6,4").end(6);
            case 2: return windy(begin("w3", "Wind", 5, RK, 0, 0, 0, 0, "t:4,-1 d:6,5 R:2,6.6 d:6,5 mo:9,6,0 d:6,4 up:6,4,4 R:1,6.6 find:2.2,1,11.7 d:6,5 bi:4.4 d:6,5 R:2,6.6 d:6,4 je:2,1 d:6,4,3"), 2.6f).end(6);
            case 3: return begin("w4", "Ships in the cliff", 5, HU, 0, 0, 0, 0, "li:5,6.5 d:7,8 bo:1 d:6,4 ch:7,2.4 d:6,4 up:6,4,4.2 je:2 d:6,4,2 find:-2.4,2,14.9 ee:3,2.8 d:6,9 pl:0,2.2 d:6,4 li:4,5 d:6,4 R:2 d:6,4").end(6);
            case 4: { b = windy(begin("w5", "The sailmaker's rope", 5, RK, 0, 0, 0, 0, "up:7,5,4.2"), -2.6f); b.l.say(-9, "Sailmaker", "Watch the wind! It carries you if you let it."); Level.Put a = b.l.thing(Level.MAN, -2.2f, b.h, b.z - 1.4f); a.extra = SAILMAKER; b.go(-1, b.z - 3.4f); b.l.step(Level.TAKE, 0, 0, 0, a); return b.lay("bi:4.4 d:6,5 R:3,6.6 d:6,9 pl:0,2.1 find:2.2,3,12.3 d:6,4 mo:9,5.5,0 d:6,4 up:6,4,4 R:3,6.6 d:6,4").end(6); }
            case 5: { b = begin("w6", "Night on the ledge", 5, RK, 0, 0, 0, 0, "t:4,1 d:6,4 ee:3,2.8 d:6,5 li:4.4,6 d:6,4 R:2 d:6,5 bi:4.4 find:-2,3,16.5 d:6,12 coax:3.2 d:6,4 ee:4,2.6 d:6,4 mo:9,5,0 mo:9,5,.5 d:6,4"); b.l.dark = true; return b.end(6); }
            case 6: { b = new B("w7", "One rope for all", 5); b.look = RK; windy(b, 1.6f).l.water(9, 6.5f, 10, 23, 3.2f); return b.crossing(28, new float[]{10, 12}, 4, HI); }
            default: { b = new B("w8", "The old bird", 5); b.look = RK; return b.arena(Great.SKUA); }
        }
    }
    private static Level harbour(int i) {
        B b;
        switch (i) {
            case 0: return begin("h1", "Boats in the mud", 6, DK, 18, 7, 10, 20, "s:15,3 U:6,5 r:2 d:6,5 mo:9,5.5,0 d:6,8 bo:1 d:6,4 s:18,4 find:-5,9,0 T:1 d:9,6 ra:7,5,2.6 r:3 d:6,4 ee:3,2.6 d:6,4").end(8);
            case 1: { b = begin("h2", "The shut gate", 6, ST, 13, 7, 13, 18, "s:16,3 U:9,7 park:2.6 U:9,6 ra:8,9,2.6 pl:0,2.4 d:7,4 ch:7,2.4 d:6,12 find:2.2,3,5.6 coax:3.2 d:6,4 r:2 d:6,4"); b.l.say(-9, "Keeper", "They shut the gate because they are afraid of the water that follows you."); return b.end(8); }
            case 2: { b = begin("h3", "Under the quay", 6, ST, 0, 0, 0, 0, "ee:4,2.6 d:7,5 R:2 d:6,5 je:2 d:6,5,2 mo:9,5,0 find:-2.4,12,5.7 d:6,9 pl:1,2.2 d:6,4 ee:4,2.4 d:6,4 R:3 d:6,4 li:4,5 d:6,4"); b.l.dark = true; return b.end(7); }
            case 3: { b = begin("h4", "The keeper's stairs", 6, ST, 0, 0, 0, 0, "li:4,5.5 d:6,5 bi:4.4 d:6,5"); Level.Put a = b.l.thing(Level.MAN, 2.2f, b.h, b.z - 1.4f); a.extra = KEEPER; b.go(.8f, b.z - 3.4f); b.l.step(Level.TAKE, 0, 0, 0, a); return b.lay("R:3 d:6,5 t:2.9,1 d:6,8 bo:0 find:-2.2,3,15 d:6,4 gu:2,2 mo:9,5,0 mo:9,5,.5 d:6,4 up:6,12,4 coax:3.2 d:6,4 R:2 d:6,4").end(7); }
            case 4: return begin("h5", "The longest minute", 6, ST, 7, 6.5f, 15, 13, "ray:24,-2 d:6,5 s:14,3 U:6,5 r:2 d:6,5 ray:24,2 d:9,6 ra:7,5,-2.6 d:6,4,-1.9 s:16,4 find:0,9,0 U:7,5 ray:28,2 d:6,4").end(8);
            case 5: { b = new B("h6", "All ashore", 6); b.look = ST; b.l.water(8, 6, 10, 22, 3.2f); return b.crossing(28, new float[]{10, 12, 10}, 4, HI); }
            default: { b = new B("h7", "The sea", 6); b.look = ST; float y = 6; Level l = b.l; l.solid(ST, 0, -2, 24, 11, -6, y); l.solid(ST, 0, -13, 24, 11.2f, -6, y); l.solid(Level.WALL, 0, -19, 26, 1, -6, y + 5); l.solid(Level.WALL, -12.4f, -7.5f, .8f, 23, -6, y + 1.2f); l.solid(Level.WALL, 12.4f, -7.5f, .8f, 23, -6, y + 1.2f); l.start(0, y + .05f, -1); l.great = Great.SEA; l.gx = 0; l.gy = y; l.gz = 13; for (int k = 0; k < 4; k++) l.ring((k - 1.5f) * 5.6f, y + 5.2f, -.6f); l.thing(Level.HEART, 5, y, -2.4f); l.hole(-80, 3.4f, 80, 200); l.pit = -8; l.step(Level.FIGHT, 0, 0, 0, null); l.endZ = 10; return l; }
        }
    }
}
