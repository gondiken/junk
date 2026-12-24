package slip.sim;

import java.util.ArrayList;
import java.util.List;

/**
 * One run: the shape of the snow, the gates, the trees. z is the distance down the hill, x runs across, y is up.
 * The shape is kept as a grid that follows the run's own bends and is read back as a smooth surface.
 */
public final class Course {
    public static final int TREE = 0, ROCK = 1, SNOWMAN = 2, BUSH = 3, HOUSE = 4, POST = 5;
    /** Things to do on the way: hop over, fly off, race along, bounce on, slide along, and mind. */
    public static final int LOG = 6, RAMP = 7, PAD = 8, BUTTON = 9, RAIL = 10, STREAM = 11, BALL = 12, PENGUIN = 13, POM = 14;
    /** The same as letters, for Spec.plan. */
    private static final String LETTERS = "LRPBISOGM";
    /** Metres between grid points, and the grid's half width in points. */
    public static final float CELL = 1.5f;
    public static final int HALF = 44, COLS = HALF * 2 + 1;
    /** Snow before the start and after the finish. */
    public static final float BEFORE = 45, AFTER = 190;

    /** What a run is like. All lengths in metres, slopes in degrees. */
    public static final class Spec {
        public int seed = 1;
        public float length = 1400, slope = 15, steep = 3, bend = 36, bendLength = 330, width = 19;
        /** Metres between gates and how far they swing to the sides. 0 gates: a free run. */
        public float gateEvery = 42, swing = 8, gateWide = 7;
        /** 0..1 each. */
        public float trees = 0.5f, islands = 0, rollers = 0, gully = 0, bumps = 0.3f, powder = 0;
        public int jumps = 0;
        /** Two marked lanes side by side, one each. */
        public boolean twin;
        /** What lies between the gates, one letter for each gap, over and over; see LETTERS, a dot leaves it empty. */
        public String plan = "";
        /** Ice instead of packed snow, 0..1. */
        public float ice = 0;
    }

    public static final class Gate {
        public float x, z, y, dir, wide;
        /** 0 for everyone, otherwise lane 1 (yours) or 2. */
        public int lane;
        public int index;
    }

    public static final class Thing {
        public int kind;
        public float x, y, z, size, turn;
        /** What a skier can run into; 0 for scenery. */
        public float solid;
        public int id;
        /** For things to do: which way they face, how long that way, how wide and how high. */
        public float dir, len, wide, high;
        /** Those that move: from where, how far to both sides, how quickly and when. roll is how far a ball has turned. */
        public float x0, sway, beat, phase, roll, side = 1;
        /** Seconds since it was last hit, for the picture. */
        public float hit = 99, hitX, hitZ;
    }

    public final Spec spec;
    public final int rows;
    public final float length;
    private final float[] mid;
    private final float[] half;
    private final float[] grid;
    public final List<Gate> gates = new ArrayList<Gate>();
    public final List<Thing> things = new ArrayList<Thing>();
    public final List<Thing> works = new ArrayList<Thing>();
    private final Thing[][] worksBy;
    private final Thing[] moving;
    /** Things by 12 m stretch, for quick looking up. */
    private final Thing[][] near;
    private static final float STRETCH = 12;
    /** Where jumps leave the ground. */
    public final List<float[]> lips = new ArrayList<float[]>();
    /** Best line's offset from the middle, one value per metre, per lane. */
    private final float[][] line;

    public Course(Spec s) {
        spec = s;
        length = s.length;
        rows = (int) ((BEFORE + length + AFTER) / CELL) + 4;
        mid = new float[rows];
        half = new float[rows];
        grid = new float[rows * COLS];
        Rng r = new Rng(s.seed * 7919L + 17);
        shape(r);
        line = new float[s.twin ? 3 : 1][(int) (BEFORE + length + AFTER) + 8];
        gates(r);
        works();
        scenery(r);
        near = new Thing[(int) ((BEFORE + length + AFTER) / STRETCH) + 3][];
        List<List<Thing>> by = new ArrayList<List<Thing>>();
        for (int i = 0; i < near.length; i++) by.add(new ArrayList<Thing>());
        for (Thing t : things) if (t.solid > 0) {
            int k = (int) ((t.z + BEFORE) / STRETCH);
            for (int j = k - 1; j <= k + 1; j++) if (j >= 0 && j < near.length) by.get(j).add(t);
        }
        for (int i = 0; i < near.length; i++) near[i] = by.get(i).toArray(new Thing[0]);
        worksBy = new Thing[near.length][];
        for (List<Thing> l : by) l.clear();
        List<Thing> go = new ArrayList<Thing>();
        for (Thing t : works) {
            int k = (int) ((t.z + BEFORE) / STRETCH);
            for (int j = k - 1; j <= k + 1; j++) if (j >= 0 && j < near.length) by.get(j).add(t);
            if (t.sway > 0) go.add(t);
        }
        for (int i = 0; i < near.length; i++) worksBy[i] = by.get(i).toArray(new Thing[0]);
        moving = go.toArray(new Thing[0]);
        move(0);
    }

    public Thing[] worksNear(float z) {
        int k = (int) ((z + BEFORE) / STRETCH);
        return worksBy[k < 0 ? 0 : k >= near.length ? near.length - 1 : k];
    }

    /** Where everything that moves is at this time: always the same for the same time. */
    public void move(float clock) {
        for (Thing t : moving) {
            float a = clock * t.beat + t.phase, off;
            if (t.kind == PENGUIN) {
                // To and fro at an even pace, turning round at each end.
                float u = a / 6.2832f - (float) Math.floor(a / 6.2832f);
                off = (u < 0.5f ? 4 * u - 1 : 3 - 4 * u) * t.sway;
                t.side = u < 0.5f ? 1 : -1;
            } else {
                off = U.sin(a) * t.sway;
                t.side = U.cos(a) >= 0 ? 1 : -1;
            }
            t.x = t.x0 + off * U.cos(t.dir);
            if (t.kind == POM) {
                float h = 6.6f, q = U.clamp(off / h, -0.95f, 0.95f);
                t.y = t.high + h - h * U.sqrt(1 - q * q);
            } else {
                t.y = height(t.x, t.z, null);
                t.roll = off / Math.max(0.2f, t.size);
            }
        }
    }

    /** How far a place is along and across a thing, seen the way it faces. */
    public static float along(Thing t, float x, float z) { return (x - t.x) * U.sin(t.dir) + (z - t.z) * U.cos(t.dir); }
    public static float across(Thing t, float x, float z) { return (x - t.x) * U.cos(t.dir) - (z - t.z) * U.sin(t.dir); }

    /** The ramp or rail that carries someone at this place and height, or null. */
    public Thing under(float x, float z, float y, float snow) {
        for (Thing t : worksNear(z)) {
            if (t.kind != RAMP && t.kind != RAIL) continue;
            float a = along(t, x, z) + t.len / 2, c = U.abs(across(t, x, z));
            if (a < 0 || a > t.len || c > t.wide / 2) continue;
            if (y > snow + rise(t, a) - (t.kind == RAMP ? 0.6f : 0.42f)) return t;
        }
        return null;
    }

    /** How high a ramp or rail stands above the snow, a metres from its beginning. */
    public static float rise(Thing t, float a) {
        float s = a / t.len;
        return t.kind == RAMP ? t.high * s * s : t.high * U.step(0, 2.6f, a);
    }

    /** Adds a thing's own shape to height and slopes. */
    public static void add(Thing t, float x, float z, float[] out) {
        float a = along(t, x, z) + t.len / 2, k = (rise(t, a + 0.05f) - rise(t, a - 0.05f)) / 0.1f;
        out[0] += rise(t, a);
        out[1] += k * U.sin(t.dir);
        out[2] += k * U.cos(t.dir);
    }

    public Thing[] solidNear(float z) {
        int k = (int) ((z + BEFORE) / STRETCH);
        return near[k < 0 ? 0 : k >= near.length ? near.length - 1 : k];
    }

    // ---- The snow ----------------------------------------------------------------------------------------------

    private static float bumpUp(float t) { return t <= 0 || t >= 1 ? 0 : t * t * (3 - 2 * t); }

    private void shape(Rng r) {
        float p1 = r.range(0, 6.28f), p2 = r.range(0, 6.28f);
        int sd = spec.seed;
        // Jumps: a built ramp, then the hill drops away under it.
        for (int i = 0; i < spec.jumps; i++) {
            float at = length * (0.2f + 0.66f * (i + 0.5f) / spec.jumps) + r.range(-25, 25);
            lips.add(new float[]{at, r.range(1.3f, 2.0f)});
        }
        float y = 0;
        float first = 0;
        for (int i = 0; i < rows; i++) {
            float z = i * CELL - BEFORE;
            float amp = U.step(0, 160, z);
            mid[i] = amp * spec.bend * (0.72f * (U.sin(z * 6.283f / spec.bendLength + p1) - U.sin(p1))
                + 0.36f * (U.sin(z * 6.283f / (spec.bendLength * 0.47f) + p2) - U.sin(p2)));
            half[i] = spec.width * (1 + 0.16f * U.noise(z / 90, sd + 3)) + 6 * U.step(length - 60, length + 10, z);
            float slope = spec.slope + spec.steep * (U.noise(z / 150, sd + 9) * 0.7f + 0.55f * U.sin(z / 95 + p2));
            // A gentle shelf to stand on at the top, a long run-out at the bottom.
            slope = U.mix(4, slope + 10 * (1 - U.step(30, 120, z)), U.step(-3, 12, z));
            slope = U.mix(slope, 1.5f, U.step(length + 10, length + 90, z));
            slope = U.mix(slope, -5f, U.step(length + 110, length + 180, z));
            y -= CELL * (float) Math.tan(slope * U.PI / 180);
            if (z <= 0) first = y;
            half[i] = Math.max(9, half[i]);
            grid[i * COLS] = y;
        }
        for (int i = 0; i < rows; i++) {
            float z = i * CELL - BEFORE, base = grid[i * COLS] - first;
            float w = half[i];
            int a = Math.max(1, Math.min(rows - 2, i));
            float curl = (mid[a + 1] - 2 * mid[a] + mid[a - 1]) / (CELL * CELL);
            float fair = U.step(20, 80, z) * (1 - U.step(length - 60, length, z));
            for (int c = 0; c < COLS; c++) {
                float d = (c - HALF) * CELL, ad = U.abs(d), h = base;
                // Bends lean inwards like a bob run, gullies are hollow all along.
                h -= U.clamp(curl * 62, -0.13f, 0.13f) * U.clamp(d, -w * 1.2f, w * 1.2f) * fair;
                h += spec.gully * fair * 0.011f * Math.min(d * d, w * w * 1.3f) * (0.65f + 0.35f * U.sin(z / 47 + p1));
                // The sides climb into the woods.
                float o = Math.max(0, ad - w - 1.5f);
                float side = 0.5f + 0.5f * U.noise(z / 70, sd + (d < 0 ? 21 : 22));
                h += Math.min(o * o * 0.020f, o * 0.42f) * (0.35f + 0.9f * side) - 0.35f * bumpUp(o / 3) * (1 - U.step(3, 8, o));
                h += (0.30f + 1.3f * U.step(w, w + 20, ad)) * U.noise(d / 17, z / 21, sd + 31) * U.step(-10, 30, z);
                h += spec.bumps * 0.20f * fair * U.noise(d / 7.5f, z / 11, sd + 37);
                h += spec.rollers * fair * 0.62f * U.sin(z / 5.6f) * U.step(0.15f, 0.6f, U.noise(z / 85, sd + 41) + 0.25f);
                for (int k = 0; k < lips.size(); k++) {
                    float[] l = lips.get(k);
                    float t = z - l[0];
                    if (t > -26 && t < 26) {
                        float across = 1 - U.step(w * 0.62f, w * 0.95f, ad);
                        float up = t <= 0 ? bumpUp((t + 26) / 26) * (1 + 0.0f) : 1 - bumpUp(t / 9 > 1 ? 1 : t / 9) - (t >= 9 ? 0 : 0);
                        if (t >= 9) up = 0;
                        h += l[1] * 1.45f * across * up;
                    }
                }
                grid[i * COLS + c] = h;
            }
        }
    }

    /** The middle of the run at z. */
    public float mid(float z) { return spline(mid, z); }
    public float half(float z) { return spline(half, z); }
    public float midSlope(float z) { return (mid(z + 0.75f) - mid(z - 0.75f)) / 1.5f; }

    private float spline(float[] a, float z) {
        float f = (z + BEFORE) / CELL;
        int i = (int) Math.floor(f + 0.5f);
        i = i < 1 ? 1 : i > rows - 2 ? rows - 2 : i;
        float t = U.clamp(f - i, -0.5f, 0.5f);
        return 0.5f * (0.5f - t) * (0.5f - t) * a[i - 1] + (0.75f - t * t) * a[i] + 0.5f * (0.5f + t) * (0.5f + t) * a[i + 1];
    }

    /** Height at a place; out (if given) receives height, slope along x, slope along z. */
    public float height(float x, float z, float[] out) {
        float m = mid(z), fz = (z + BEFORE) / CELL, fx = (x - m) / CELL + HALF;
        int i = (int) Math.floor(fz + 0.5f), j = (int) Math.floor(fx + 0.5f);
        i = i < 1 ? 1 : i > rows - 2 ? rows - 2 : i;
        j = j < 1 ? 1 : j > COLS - 2 ? COLS - 2 : j;
        float t = U.clamp(fz - i, -0.5f, 0.5f), s = U.clamp(fx - j, -0.5f, 0.5f);
        float a0 = 0.5f * (0.5f - t) * (0.5f - t), a1 = 0.75f - t * t, a2 = 0.5f * (0.5f + t) * (0.5f + t);
        float b0 = 0.5f * (0.5f - s) * (0.5f - s), b1 = 0.75f - s * s, b2 = 0.5f * (0.5f + s) * (0.5f + s);
        int o = (i - 1) * COLS + j;
        float r0 = b0 * grid[o - 1] + b1 * grid[o] + b2 * grid[o + 1];
        float r1 = b0 * grid[o + COLS - 1] + b1 * grid[o + COLS] + b2 * grid[o + COLS + 1];
        float r2 = b0 * grid[o + 2 * COLS - 1] + b1 * grid[o + 2 * COLS] + b2 * grid[o + 2 * COLS + 1];
        float h = a0 * r0 + a1 * r1 + a2 * r2;
        if (out != null) {
            float c0 = s - 0.5f, c1 = -2 * s, c2 = s + 0.5f;
            float dx = a0 * (c0 * grid[o - 1] + c1 * grid[o] + c2 * grid[o + 1])
                + a1 * (c0 * grid[o + COLS - 1] + c1 * grid[o + COLS] + c2 * grid[o + COLS + 1])
                + a2 * (c0 * grid[o + 2 * COLS - 1] + c1 * grid[o + 2 * COLS] + c2 * grid[o + 2 * COLS + 1]);
            float dz = (t - 0.5f) * r0 - 2 * t * r1 + (t + 0.5f) * r2;
            out[0] = h;
            out[1] = dx / CELL;
            out[2] = dz / CELL - out[1] * midSlope(z);
        }
        return h;
    }

    /** How deep the loose snow lies beside the firm track that winds from gate to gate. */
    public static final float LOOSE = 0.95f;

    /** How far from the middle the posts of a pompom's frame stand. */
    public static final float FRAME = 8.4f;

    /** Half the width of the track: from pole to pole. */
    public float track() { return spec.gateWide * 0.5f; }

    /** How deep the snow is, 0..1: firm on the track through the gates, loose beside it, deep off the run. */
    public float powder(float x, float z) {
        float o = U.abs(x - mid(z)) - half(z), p = Math.max(spec.powder, U.step(-0.5f, 3.5f, o));
        if (p >= LOOSE || gates.isEmpty()) return p;
        return Math.max(p, LOOSE * U.step(track(), track() + 1.4f, beside(x, z)) * tracked(z));
    }

    /** Metres to the middle of the nearest track, and how much of a track there is at z. */
    public float beside(float x, float z) {
        return spec.twin ? Math.min(U.abs(x - line(z, 1)), U.abs(x - line(z, 2))) : U.abs(x - line(z, 0));
    }

    public float tracked(float z) { return gates.isEmpty() ? 0 : U.step(8, 34, z) * (1 - U.step(length - 40, length - 15, z)); }

    // ---- Gates and the best line -------------------------------------------------------------------------------

    private void gates(Rng r) {
        int lanes = spec.twin ? 2 : 1;
        List<float[]> pts = new ArrayList<float[]>();
        float side = r.next() < 0.5f ? -1 : 1, z = 52;
        pts.add(new float[]{-BEFORE, 0});
        pts.add(new float[]{20, 0});
        int n = 0;
        while (z < length - 45) {
            float d = side * spec.swing * r.range(0.80f, 1.12f);
            boolean jump = false;
            for (float[] l : lips) {
                // Straight at the ramp, and room to land after it.
                if (z > l[0] - 44 && z < l[0] + 48) { z = l[0] - 26; d *= 0.18f; jump = true; }
            }
            float room = half(z) - spec.gateWide * 0.5f - 1.5f - (spec.twin ? 8.5f : 0);
            d = U.clamp(d, -room, room);
            pts.add(new float[]{z, d});
            if (spec.gateEvery > 0) for (int l = 0; l < lanes; l++) {
                Gate g = new Gate();
                g.z = z;
                g.x = mid(z) + d + (spec.twin ? (l == 0 ? -8.5f : 8.5f) : 0);
                g.y = height(g.x, z, null);
                g.wide = spec.gateWide;
                g.lane = spec.twin ? l + 1 : 0;
                g.index = n;
                gates.add(g);
            }
            n++;
            side = -side;
            float gap = (spec.gateEvery > 0 ? spec.gateEvery : 60) * r.range(0.88f, 1.18f);
            // Now and then two gates on the same side, so that the rhythm changes.
            if (r.next() < 0.16f && !jump) side = -side;
            z += jump ? 88 : gap;
        }
        pts.add(new float[]{length, 0});
        pts.add(new float[]{length + AFTER, 0});
        for (int l = 0; l < line.length; l++) {
            float off = !spec.twin ? 0 : l == 2 ? 8.5f : -8.5f;
            int k = 0;
            for (int i = 0; i < line[l].length; i++) {
                float q = i - BEFORE;
                while (k < pts.size() - 2 && pts.get(k + 1)[0] < q) k++;
                float[] a = pts.get(k), b = pts.get(k + 1);
                float t = U.sat((q - a[0]) / (b[0] - a[0]));
                line[l][i] = U.mix(a[1], b[1], t * t * (3 - 2 * t)) + off;
            }
        }
        // A gate faces the way the line runs through it.
        for (Gate g : gates) g.dir = (float) Math.atan2(line(g.z + 6, g.lane) - line(g.z - 6, g.lane), 12);
    }

    /** x of the best line at z. */
    public float line(float z, int lane) {
        float[] l = line[lane >= line.length ? 0 : lane];
        float f = U.clamp(z + BEFORE, 0, l.length - 2);
        int i = (int) f;
        return mid(z) + U.mix(l[i], l[i + 1], f - i);
    }

    // ---- Trees and other things --------------------------------------------------------------------------------

    private Thing put(int kind, float x, float z, float size, float solid, Rng r) {
        Thing t = new Thing();
        t.kind = kind;
        t.x = x;
        t.z = z;
        t.y = height(x, z, null);
        t.size = size;
        t.turn = r.range(0, 6.28f);
        t.solid = solid;
        t.id = things.size();
        things.add(t);
        return t;
    }

    // ---- Things to do ------------------------------------------------------------------------------------------------

    private Thing work(int kind, float x, float z, float dir, float len, float wide, float high) {
        Thing t = new Thing();
        t.kind = kind;
        t.x = t.x0 = x;
        t.z = z;
        t.y = height(x, z, null);
        t.dir = dir;
        t.len = len;
        t.wide = wide;
        t.high = high;
        t.size = 1;
        t.id = 5000 + works.size();
        works.add(t);
        return t;
    }

    private void works() {
        Rng r = new Rng(spec.seed * 131L + 5);
        for (float[] l : lips) for (int lane = spec.twin ? 1 : 0; lane <= (spec.twin ? 2 : 0); lane++) {
            float z = l[0] - 3.5f;
            work(RAMP, line(z, lane), z, dir(z, lane), 7, spec.twin ? 4.5f : 7, 0.8f);
        }
        if (spec.plan.isEmpty()) return;
        // Straight into it: a pad right below the start.
        for (int lane = spec.twin ? 1 : 0; lane <= (spec.twin ? 2 : 0); lane++) work(PAD, line(20, lane), 20, dir(20, lane), 6.5f, 2.6f, 0);
        List<Float> gaps = new ArrayList<Float>();
        if (gates.isEmpty()) for (float z = 95; z < length - 70; z += r.range(44, 60)) gaps.add(z);
        else {
            Gate was = null;
            for (Gate g : gates) {
                if (g.lane == 2) continue;
                if (was != null && g.z - was.z > 34) gaps.add((g.z + was.z) / 2);
                was = g;
            }
        }
        int n = 0;
        for (float z : gaps) {
            boolean lip = false;
            for (float[] l : lips) if (z > l[0] - 22 && z < l[0] + 46) lip = true;
            if (lip) continue;
            char k = spec.plan.charAt(n % spec.plan.length());
            n++;
            float s = r.next() < 0.5f ? -1 : 1, q = r.next();
            for (int lane = spec.twin ? 1 : 0; lane <= (spec.twin ? 2 : 0); lane++) set(k, z, lane, s, q);
        }
    }

    private float dir(float z, int lane) { return (float) Math.atan2(line(z + 4, lane) - line(z - 4, lane), 8); }

    /** Sews one thing into the gap round z; s picks the side of the line, q varies it. */
    private void set(char k, float z, int lane, float s, float q) {
        float x = line(z, lane), d = dir(z, lane), cs = U.cos(d), sn = -U.sin(d), tight = spec.twin ? 0.75f : 1;
        float side = s * 1.9f * tight;
        switch (LETTERS.indexOf(k)) {
            case 0: work(LOG, x, z, d, 0.7f, 2 * track() + 1.6f, 0.52f); break;
            case 1: work(RAMP, x, z, d, 7, spec.twin ? 3.6f : 4.4f, 1.25f); break;
            case 2: work(PAD, x + side * cs, z + side * sn, d, 6.5f, 2.6f, 0); break;
            case 3: work(BUTTON, x + side * 0.6f * cs, z + side * 0.6f * sn, d, 3, 3, 0.35f); break;
            case 4: work(RAIL, x + side * cs, z + side * sn, d, 17, 2.6f, 0.62f); break;
            case 5: work(STREAM, spec.twin ? x : mid(z), z, spec.twin ? 0 : (float) Math.atan(midSlope(z)), 4.2f, spec.twin ? 15 : 2 * half(z) + 9, 0); break;
            case 6: {
                Thing t = work(BALL, x, z, d, 0, 0, 0);
                t.size = 0.62f;
                t.sway = 4.6f * tight;
                t.beat = 1.5f + 0.5f * q;
                t.phase = q * 6.28f;
                break;
            }
            case 7: for (int i = 0; i < 3; i++) {
                Thing t = work(PENGUIN, x, z + (i - 1) * 1.5f, d, 0, 0, 0);
                t.size = 0.5f;
                t.sway = 5.4f * tight;
                t.beat = 1.0f;
                t.phase = q * 6.28f + i * 0.55f;
            }
            break;
            case 8: {
                Thing t = work(POM, x, z, d, 0, 0, 0);
                t.high = t.y + 0.85f;
                t.size = 0.8f;
                t.sway = 4.4f * tight;
                t.beat = 1.25f;
                t.phase = q * 6.28f;
                for (int i = -1; i <= 1; i += 2) {
                    // The frame it hangs from is as hard as it looks.
                    Thing p = new Thing();
                    p.kind = POST;
                    p.x = x + i * FRAME * cs;
                    p.z = z + i * FRAME * sn;
                    p.y = height(p.x, p.z, null);
                    p.size = 8;
                    p.solid = 0.05f;
                    p.id = 9000 + works.size();
                    things.add(p);
                }
                break;
            }
            default:
        }
    }

    private boolean clearOfLine(float x, float z, float room) {
        for (Thing t : works) if (t.kind == POM && U.abs(t.z - z) < 7 && U.abs(t.x0 - x) < FRAME + 1.5f) return false;
        for (Thing t : works) if (U.abs(t.z - z) < t.len / 2 + 7 && U.abs(t.x - x) < Math.min(9, t.wide / 2 + t.sway) + 1.5f) return false;
        for (int l = spec.twin ? 1 : 0; l < line.length; l++) if (U.abs(line(z, l) - x) < room) return false;
        for (Gate g : gates) if (U.abs(g.z - z) < 4 && U.abs(g.x - x) < g.wide * 0.5f + 1) return false;
        return true;
    }

    private void scenery(Rng r) {
        float end = length + AFTER - 12;
        for (float z = -BEFORE + 4; z < end; z += 3.1f) {
            for (int s = -1; s <= 1; s += 2) {
                float w = half(z), dens = U.sat(spec.trees * (0.75f + 0.9f * U.noise(z / 45, spec.seed + 71 + s)));
                boolean open = z > length + 8 && z < length + 80;
                for (int k = 0; k < 3; k++) {
                    if (r.next() > dens) continue;
                    float u = r.next(), d = w + 3.4f + (open ? 9 : 0) + u * u * 34 + k * 1.5f;
                    if (d > HALF * CELL - 4) continue;
                    float jz = z + r.range(-1.5f, 1.5f);
                    float size = r.range(4.2f, 8.2f) * (0.85f + 0.3f * u);
                    put(TREE, mid(jz) + s * d, jz, size, 0.32f, r);
                }
            }
        }
        // Clumps on the run itself split it into two ways down.
        int n = (int) (spec.islands * length / 95);
        for (int i = 0; i < n; i++) {
            float z = 130 + (length - 230) * (i + r.range(0.1f, 0.9f)) / Math.max(1, n);
            float d = r.range(-0.75f, 0.75f) * half(z), x = mid(z) + d;
            boolean lip = false;
            for (float[] l : lips) if (z > l[0] - 40 && z < l[0] + 60) lip = true;
            if (lip) continue;
            int many = 1 + r.below(4);
            for (int k = 0; k < many; k++) {
                float a = z + r.range(-5, 5), b = x + r.range(-2.4f, 2.4f);
                if (!clearOfLine(b, a, 4.6f)) continue;
                float q = r.next();
                if (q < 0.7f) put(TREE, b, a, r.range(3.6f, 6.4f), 0.32f, r);
                else put(ROCK, b, a, r.range(0.9f, 1.6f), 0.9f, r);
            }
        }
        // Snowmen stand about; running into one is only funny.
        for (float z = 170; z < length - 60; z += r.range(170, 330)) {
            float d = r.range(-0.9f, 0.9f) * half(z), x = mid(z) + d;
            if (clearOfLine(x, z, 3.4f)) put(SNOWMAN, x, z, r.range(0.9f, 1.15f), 0.5f, r).turn = r.range(-0.6f, 0.6f);
        }
        // A village of a few huts round the finish.
        for (int i = 0; i < 7; i++) {
            float z = length + 12 + i * 13 + r.range(-3, 3);
            int s = (i & 1) == 0 ? -1 : 1;
            put(HOUSE, mid(z) + s * (half(z) + r.range(9, 15)), z, r.range(4.0f, 5.4f), 2.6f, r).turn = -s * r.range(1.0f, 1.5f);
        }
    }
}
