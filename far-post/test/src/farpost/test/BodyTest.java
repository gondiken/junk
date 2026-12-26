package farpost.test;

import farpost.Rng;
import farpost.U;
import farpost.gfx.*;
import farpost.sim.*;

/**
 * Watches everybody through a few hundred kicks, frame by frame, for things no body does: trunks folded away from their legs,
 * limbs that jump from one place to another, feet that skate or sink, people who float. Argument: how many kicks.
 */
public final class BodyTest {
    private static final String[] NAME = {"pelvis", "neck", "head", "shoulderL", "elbowL", "handL", "hipL", "kneeL", "footL", "shoulderR", "elbowR", "handR", "hipR", "kneeR", "footR"};
    private static final int FOLD = 0, JUMP = 1, SINK = 2, FLOAT = 3, SKATE = 4;
    private static final String[] WHAT = {"folded sideways", "jumped", "under the grass", "floating", "skating"};
    private static final int[] seen = new int[5]; private static final float[] worst = new float[5]; private static final String[] where = {"", "", "", "", ""};
    private static int frames, shown; private static final String SHOW = System.getProperty("show");
    private static final float[] most = new float[5];
    private static final java.util.Map<String, Integer> ALL = new java.util.TreeMap<>();

    private static final class Watch {
        final float[] now = new float[45], was = new float[45], before = new float[45]; int n; float skated, air;
        final String who; Watch(String w) { who = w; }
        void look(World.Actor a, Kick k, String when, boolean flying, boolean fast, float dt) {
            System.arraycopy(was, 0, before, 0, 45); System.arraycopy(now, 0, was, 0, 45); a.joints(now); n++; frames++;
            // Sideways: the middle of the feet against the hips, across the way the shoulders face.
            float sx = now[9] - now[27], sz = now[11] - now[29], l = Math.max(0.05f, U.len(sx, sz)); sx /= l; sz /= l;
            float mx = (now[24] + now[42]) / 2 - now[0], mz = (now[26] + now[44]) / 2 - now[2], side = Math.abs(mx * sx + mz * sz), low = Math.min(now[25], now[43]), up = now[4] - now[1];
            if (!flying && up > 0.25f) most[FOLD] = Math.max(most[FOLD], side);
            if (!flying && up > 0.25f && side > 0.42f) bad(FOLD, side, "", when);
            for (int j = 0; j < 15; j++) {
                float y = now[j * 3 + 1];
                if (y < (j == 8 || j == 14 ? 0.03f : 0.025f)) bad(SINK, -y, NAME[j], when);
                if (n < 3) continue;
                float d = 0; for (int c = 0; c < 3; c++) { float e = now[j * 3 + c] - 2 * was[j * 3 + c] + before[j * 3 + c]; d += e * e; }
                d = U.sqrt(d);
                if (d > (fast ? 0.20f : 0.11f)) bad(JUMP, d, NAME[j], when);
            }
            boolean jumping = flying || low > 0.30f; air = jumping ? 0 : low > 0.16f ? air + dt : 0;
            if (air > 0.35f) bad(FLOAT, low, "", when);
            if (n > 1 && !flying) for (int f = 24; f < 45; f += 18) if (now[f + 1] < 0.10f && was[f + 1] < 0.10f) {
                float v = U.dist(now[f], now[f + 2], was[f], was[f + 2]) / dt; most[SKATE] = Math.max(most[SKATE], v); if (v > 1.2f) { skated += dt; if (skated > 0.12f) bad(SKATE, v, "", when); } else skated = Math.max(0, skated - dt);
            }
        }
        void bad(int what, float much, String joint, String when) { seen[what]++; if (SHOW != null && (WHAT[what] + who + joint).startsWith(SHOW) && shown++ < 14) System.out.println(much + " " + who + " " + joint + " " + when); String key = WHAT[what] + " " + who + " " + joint; Integer c = ALL.get(key); ALL.put(key, c == null ? 1 : c + 1); if (much > worst[what]) { worst[what] = much; where[what] = who + " " + joint + " " + when; } }
    }

    public static void main(String[] a) {
        int kicks = a.length > 0 ? Integer.parseInt(a[0]) : 240;
        DeskGl gl = new DeskGl(64, 64, 1);
        World world = new World(gl, new Font(gl, new Desk()), new Desk()); world.visit(0);
        Rng r = new Rng(11); int[] ends = new int[8];
        for (int i = 0; i < kicks; i++) {
            Kick k = new Kick(i + 1); boolean person = i % 2 == 0, right = i % 5 != 0; float dt = 1 / (i % 3 == 0 ? 120f : i % 3 == 1 ? 60f : 90f);
            k.setup(r.range(-9, 9), r.range(17, 27), 0); if (i % 4 < 3) { k.wall(2 + i % 4, 0.3f, 9.15f); k.wallJumps = i % 3 > 0; k.wallJump = 0.35f; } else k.wall(0, 0, 9);
            k.keeper.computer = !person; k.keeper.skill((i % 7) / 6f); if (person) k.keeper.agility = 1.32f;
            Strike s = new Strike(); s.aimX = r.range(-4.1f, 4.1f); s.aimY = r.range(0.2f, 2.7f); s.speed = r.range(18, 30); s.dip = Strike.dipFor(s.speed);
            k.strike(s); world.pose(k, person, right, dt, true);
            float x0 = r.range(-3.4f, 3.4f), y0 = r.range(0.1f, 2.4f), x1 = r.range(-3.4f, 3.4f), y1 = r.range(0.1f, 2.4f), from = r.range(0.05f, 0.5f), take = r.range(0.02f, 0.5f);
            Watch keeper = new Watch("keeper"), kicker = new Watch("kicker"); Watch[] wall = new Watch[k.wallX.length]; for (int w = 0; w < wall.length; w++) wall[w] = new Watch("wall");
            float over = 0;
            for (int n = 0; n < 2400 && over < 7; n++) {
                if (person && k.phase == Kick.FLIGHT && k.since > from) { float u = U.clamp((k.since - from) / take, 0, 1); k.steer(U.lerp(x0, x1, u), U.lerp(y0, y1, u)); }
                k.advance(dt); world.pose(k, person, right, dt, false);
                if (k.phase == Kick.OVER) over += dt;
                boolean dive = k.keeper.state == Keeper.DIVE && (!k.keeper.standing || k.keeper.ty > 2);
                String when = "kick " + i + " phase " + k.phase + " since " + Math.round(k.since * 100) / 100f + " over " + Math.round(over * 100) / 100f + (k.keeper.standing ? " standing" : "") + " result " + k.result;
                keeper.look(world.keeper, k, when, dive && over < 4.5f, dive || k.since < 1.5f, dt);
                kicker.look(world.kicker, k, when, k.phase == Kick.RUN || k.phase == Kick.FLIGHT && k.since < 0.9f || k.result == Kick.GOAL && over > 1.9f && over < 6.4f, k.phase == Kick.RUN || k.since < 0.9f, dt);
                for (int w = 0; w < wall.length; w++) wall[w].look(world.wall[w], k, when, k.phase == Kick.FLIGHT && k.wallJumps, false, dt);
            }
            ends[Math.max(0, Math.min(7, k.result))]++;
        }
        System.out.println("feet to one side of the hips at most " + most[FOLD] + " m, planted feet at most " + most[SKATE] + " m/s");
        boolean fail = false; float[] allowed = {0.0005f, 0.0005f, 0.004f, 0.002f, 0.02f};
        for (int i = 0; i < 5; i++) { float part = seen[i] / (float) frames; boolean b = part > allowed[i]; fail |= b; System.out.println((b ? "BAD  " : "ok   ") + WHAT[i] + ": " + seen[i] + " of " + frames + " frames (most allowed " + (int) (allowed[i] * frames) + "), worst " + worst[i] + " " + where[i]); }
        System.out.println("results " + java.util.Arrays.toString(ends));
        for (java.util.Map.Entry<String, Integer> e : ALL.entrySet()) if (e.getValue() > 30) System.out.println("  " + e.getKey() + " " + e.getValue());
        System.exit(fail ? 1 : 0);
    }
}
