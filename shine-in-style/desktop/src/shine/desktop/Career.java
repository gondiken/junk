package shine.desktop;

import shine.sim.*;
import shine.game.*;
import java.util.*;
import java.util.concurrent.*;

/** Test players in every room: Career [tries] [first last]. Prints how often each kind gets through, and how long the thinking one takes. */
public final class Career {
    static Room[] rooms; static final int GIVEN = Integer.getInteger("given", -1);
    static float[] one(final int room, final int kind, final long seed, final int given) {
        Save s = Peek.at(room, given); World w = new World(rooms[room], room < 45 ? s.kit() : new World.Kit(), new World.Ear() { public void on(int e, float x, float y, float k) { } }); if (room == 44) for (int i = 0; i < 5; i++) if (s.piece[i] == 1) w.grudge(i);
        if (room >= Room.MEMORY) w.ally((room - Room.MEMORY) / 2, 0); Bot b = new Bot(w, kind, seed); float t = 0; float lim = kind == 2 ? 150 : 60; boolean gave = false; while (t < lim && !w.fallen && !(room < 45 || room >= Room.MEMORY ? w.outside() : w.done)) { if (w.great != null && w.great.free && w.great.t > 1 && !gave) { gave = true; w.finishGreat(); } b.step(1 / 30f); w.run(1 / 30f); t += 1 / 30f; }
        return new float[]{w.fallen || t >= lim ? 0 : 1, t, w.hurts, w.fallen ? 1 : 0, w.have(), w.needed(), w.hitsNear, w.hitsFar, w.hitsShard, w.hitsHand, w.hitsHop, w.hitsStolen, w.hitsDark, w.hitsRing, w.hitsGreat};
    }
    public static void main(String[] a) throws Exception {
        int n = a.length > 0 ? Integer.parseInt(a[0]) : 8, from = a.length > 1 ? Integer.parseInt(a[1]) : 0, to = a.length > 2 ? Integer.parseInt(a[2]) : 63; rooms = Room.read(new String(new Desk().file("rooms.txt"), "UTF-8")); ExecutorService ex = Executors.newFixedThreadPool(Runtime.getRuntime().availableProcessors()); String[] why = {"near", "far", "shard", "hand", "hop", "stolen", "dark", "ring", "great"}; float total = 0;
        List<List<Future<float[]>>> all = new ArrayList<List<Future<float[]>>>(); for (int r = from; r <= to; r++) for (int k = 0; k < 3; k++) { List<Future<float[]>> l = new ArrayList<Future<float[]>>(); for (int i = 0; i < n; i++) { final int rr = r, kk = k, ii = i; l.add(ex.submit(new Callable<float[]>() { public float[] call() { return one(rr, kk, 7 + ii * 31 + rr, GIVEN >= 0 ? GIVEN : ii % 2 == 0 ? 5 : 0); } })); } all.add(l); }
        int c = 0; for (int r = from; r <= to; r++) { StringBuilder s = new StringBuilder(String.format("%2d %-24s", r + 1, rooms[r].name)); for (int k = 0; k < 3; k++) { int win = 0; float t = 0, hurt = 0, have = 0, need = 0, fell = 0; float[] h = new float[9]; for (Future<float[]> f : all.get(c++)) { float[] v = f.get(); win += v[0]; if (v[0] > 0) { t += v[1]; hurt += v[2]; } else { have += v[4]; need += v[5]; fell += v[3]; } for (int i = 0; i < 9; i++) h[i] += v[6 + i]; } s.append(String.format("  %s%3d%%", new String[]{"random", "lazy", "thinks"}[k], win * 100 / n)); if (k == 1) s.append(String.format(" %.0ffell %.1fhurt", fell, win > 0 ? hurt / win : 0)); if (k == 2) { s.append(win == 0 ? "" : String.format(" %3.0fs %.1f hurt", t / win, hurt / win)); if (win < n) s.append(String.format(" [lost: %.0f fell, %.0f/%.0f]", fell, have / (n - win), need / (n - win))); int m = 0; for (int i = 1; i < 9; i++) if (h[i] > h[m]) m = i; if (h[m] > 0) s.append(" mostly " + why[m]); if (win > 0 && r < 45) total += t / win; } } System.out.println(s); }
        ex.shutdown(); System.out.printf("one clean run through all rooms: %.0f minutes%n", total / 60); System.exit(0);
    }
}
