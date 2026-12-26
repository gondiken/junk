package farpost.test;

import farpost.sim.Keeper;

/** Every way a person might ask their keeper to go far: each must end in a real dive to that side, at any frame rate. */
public final class TouchTest {
    private static final String[] WAY = {"press on the goal", "press past the post", "press above the bar", "slow drag from low down", "quick flick", "tap low on that side", "press low and hold", "finger waiting in the corner", "tap just before the kick", "slow drag across the goal", "wrong side first, then this"};
    private static BotTest b;
    private static float sx, sy;

    private static void at(float x, float y) { float[] g = b.app.goalAt(x, y); sx = g[0] * b.w; sy = g[1] * b.h; }
    private static void down(float x, float y) { b.app.down(1, x, y, b.now); b.step(); }
    private static void up() { b.app.up(1, sx, sy, b.now); b.step(); }
    private static void drag(float x, float y, float tx, float ty, float secs) {
        for (float t = 0; t < secs; t += b.dt) { float q = Math.min(1, t / secs); sx = x + (tx - x) * q; sy = y + (ty - y) * q; b.app.move(1, sx, sy, b.now); b.step(); }
        sx = tx; sy = ty; b.app.move(1, sx, sy, b.now); b.step();
    }

    public static void main(String[] a) {
        int bad = 0; float[] hz = {60, 90, 120, 144};
        for (int way = 0; way < WAY.length; way++) {
            int n = 0, dives = 0, saves = 0; float first = 0, least = 9;
            for (int i = 0; i < 40; i++) {
                b = new BotTest(1080, 2340, hz[i % 4], 40 + i); b.app.test("saves", 0); b.run(0.4f);
                int side = i % 2 == 0 ? 1 : -1; float x = side * (2.2f + 0.3f * (i % 5)), y = 0.3f + 0.45f * (i % 5), low = 0.72f * b.h;
                // On this side of the goal, right is minus x.
                float mid = 0.5f * b.w, far = (0.5f - side * 0.36f) * b.w, slow = 0.35f;
                down(mid, 0.8f * b.h); b.app.up(1, mid, 0.8f * b.h, b.now);
                if (way == 7) { b.run(0.8f); at(x, y); down(sx, sy); }
                if (way == 8) { while (!(b.app.phase() == farpost.sim.Kick.RUN && b.app.toKick() < 0.8f)) b.step(); at(x, y); down(sx, sy); up(); }
                for (int j = 0; j < 4000 && b.app.shot() == null; j++) b.step();
                if (b.app.shot() == null) throw new RuntimeException("no shot");
                if (way != 7 && way != 8) b.run(0.10f);
                Keeper k = b.app.keeper(); float x0 = k.x;
                if (way < 3) { at(way == 1 ? side * 6 : x, way == 2 ? 4 : y); down(sx, sy); if (i % 3 == 0) up(); }
                else if (way == 3) { down(mid, low); drag(mid, low, mid - side * 0.33f * b.w, low - 0.05f * b.h, slow); }
                else if (way == 4) { down(mid, low); drag(mid, low, mid - side * 0.33f * b.w, low - 0.05f * b.h, 0.05f); up(); }
                else if (way == 5) { sx = far; sy = low; down(sx, sy); up(); }
                else if (way == 6) { sx = far; sy = low; down(sx, sy); }
                else if (way == 9) { at(0, 1); float u = sx, v = sy; at(x, y); float p = sx, q = sy; down(u, v); drag(u, v, p, q, slow); }
                else if (way == 10) { at(-side * 1.6f, 1); float u = sx, v = sy; down(u, v); b.run(0.03f); at(x, y); drag(u, v, sx, sy, 0.05f); }
                float t = 0, most = 0; boolean dived = false, moved = false;
                for (; t < 1.3f; t += b.dt) { float was = k.x; b.step(); most = Math.max(most, side * (k.x - x0)); if (!moved && side * (k.x - x0) > 0.06f) { moved = true; first += t; } dived |= k.state == Keeper.DIVE && !k.standing && side * (k.tx - k.startX) > 0; if (Math.abs(k.x - was) > 9 * b.dt * 1.2f) { System.out.println("leap of " + (k.x - was) + " in " + WAY[way]); bad++; } }
                n++; least = Math.min(least, most); if (dived && moved && most > 0.7f) dives++; else System.out.println("  no dive: " + WAY[way] + " #" + i + " aim " + x + " " + y + " went " + most + " standing " + k.standing + " touched " + k.touched);
                if (b.app.last() == farpost.sim.Kick.SAVED) saves++;
            }
            System.out.printf("%-30s %d of %d dive, body goes at least %.2f m, on the move after %.2f s%n", WAY[way], dives, n, least, first / n);
            bad += n - dives;
        }
        System.out.println(bad == 0 ? "touch ok" : bad + " wrong"); System.exit(bad == 0 ? 0 : 1);
    }
}
