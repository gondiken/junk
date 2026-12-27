package ashore.game;

import ashore.sim.*;

/** A robot plays with the real eye watching: how often is she hidden behind something solid, or out of the picture? Eyes from to. Then: Eyes idle: stands still in every fight and counts the hits. */
public final class Eyes {
    public static void main(String[] q) throws Exception {
        if (q[0].equals("idle")) { for (int n : new int[]{14, 22, 30, 38, 46, 53}) { World.Kit k = new World.Kit(); k.hearts = 99; World w = new World(Levels.make(n), k); while (w.time < 60) w.step(); System.out.println(n + " standing still for a minute: hit " + w.hurts); } return; }
        ashore.desktop.DesktopGl g = new ashore.desktop.DesktopGl(225, 475); final ashore.gfx.Files f = ashore.desktop.Zoo.files();
        App a = new App(new Platform() { public byte[] file(String m) { return f.file(m); } public String load() { return null; } public void save(String t) { } public void tick(float s) { } public void exit() { } }); a.resized(225, 475); a.created(g); a.resized(225, 475); float[] o = new float[4];
        for (int n = Integer.parseInt(q[0]); n <= Integer.parseInt(q[1]); n++) { a.stretch = -1; a.play(n); while (a.busy()) a.frame(1 / 30f, 0); World w = a.world; w.hearts = 30; Bot b = new Bot(w, .2f, 6, 3); int all = 0, hid = 0, out = 0, run = 0, worst = 0; String where = "";
            while (w.time < 170 && !w.won && !w.lost) { b.step(); a.dry(true); a.frame(1 / 60f, 0); all++; Scene s = a.scene; boolean h = !w.clear(w.x, w.y + 1.6f, w.z, s.camX, s.camY, s.camZ) && !w.clear(w.x, w.y + .9f, w.z, s.camX, s.camY, s.camZ); boolean u = !a.pt.spot(w.x, w.y + 1.3f, w.z, o) || o[0] < 0 || o[0] > 225 || o[1] < 0 || o[1] > 475; if (h) hid++; if (u) out++; run = h || u ? run + 1 : 0; if (run > worst) { worst = run; where = String.format("%.1f %.1f %.1f state %d t %.0f", w.x, w.y, w.z, w.state, w.time); } }
            if (worst > 24 || hid * 50 > all) System.out.printf("%d %-20s hidden %.1f%%, out %.1f%%, longest %.1f s at %s%n", n, w.L.name, 100f * hid / all, 100f * out / all, worst / 60f, where); }
    }
}
