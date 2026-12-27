package ashore.game;

import ashore.gfx.*;
import ashore.sim.*;
import java.io.*;

/** Pictures of play as a phone shows them: Still out width height level robot-seconds then wait wait... One picture is saved after each wait, in which nobody touches the screen. FPS says how fast the phone is, FRONT holds her turned that far from the camera's way. */
public final class Still {
    public static void main(String[] q) throws Exception {
        int w = Integer.parseInt(q[1]), h = Integer.parseInt(q[2]); final ashore.gfx.Files f = ashore.desktop.Zoo.files(); final ashore.desktop.DesktopGl g = new ashore.desktop.DesktopGl(w, h); int fps = System.getenv("FPS") == null ? 60 : Integer.parseInt(System.getenv("FPS")); float dt = 1f / fps;
        App a = new App(new Platform() { public byte[] file(String n) { return f.file(n); } public String load() { String n = System.getenv("SAVE"); try { return n == null ? null : new String(java.nio.file.Files.readAllBytes(java.nio.file.Paths.get(n))); } catch (IOException e) { throw new IllegalStateException(e); } } public void save(String t) { } public void tick(float s) { } public void exit() { } }); a.resized(w, h); a.created(g); a.resized(w, h); a.save.coach = false;
        a.stretch = -1; a.play(Integer.parseInt(q[3])); while (a.busy()) { a.dry(true); a.frame(dt, 0); } a.dry(true); for (int i = 0; i < fps * .7f; i++) a.frame(dt, 0);
        Bot b = new Bot(a.world, .12f, 4, 1); for (int i = 0; i < Float.parseFloat(q[4]) * 60 && !a.world.won; i++) { b.step(); a.dry(true); a.frame(1 / 60f, 0); } float turn = System.getenv("FRONT") == null ? 0 : Float.parseFloat(System.getenv("FRONT")); a.world.stick(0, 0);
        for (int k = 5; k < q.length; k++) { int n = Math.max(1, Math.round(Float.parseFloat(q[k]) * fps)), paint = fps / 2; for (int i = 0; i < n; i++) { a.dry(i < n - paint && k == 5 && i % 6 != 0); if (turn != 0) a.world.face = a.scene.camYaw + turn; a.frame(dt, 0); } javax.imageio.ImageIO.write(g.image(), "jpg", new File(q[0] + (k - 4) + ".jpg")); }
        System.exit(0);
    }
}
