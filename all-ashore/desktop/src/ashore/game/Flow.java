package ashore.game;

import java.io.*;


/** Goes from play to result to story to the next stretch and takes pictures: Flow folder stretch [lost|great number]. The folder may hold a save.txt. */
public final class Flow {
    static ashore.desktop.DesktopGl g; static App a; static int k; static File dir;
    static void run(float s) { for (; s > 0; s -= 1 / 30f) { a.dry(s > 1 / 30f); a.frame(1 / 30f, 0); } }
    static void shot(String n) throws IOException { run(.1f); javax.imageio.ImageIO.write(g.image(), "jpg", new File(dir, String.format("%02d_%s.jpg", k++, n))); }
    static void tap(float x, float y) { a.touch(App.DOWN, 1, x * 450, y * 950, 0); run(.08f); a.touch(App.UP, 1, x * 450, y * 950, 0); run(.1f); }
    public static void main(String[] q) throws Exception {
        dir = new File(q[0]); dir.mkdirs(); final int n = Integer.parseInt(q[1]); final File sv = new File(dir, "save.txt"); g = new ashore.desktop.DesktopGl(450, 950); final ashore.gfx.Files f = ashore.desktop.Zoo.files();
        a = new App(new Platform() { public byte[] file(String m) { return f.file(m); } public String load() { try { return sv.exists() ? new String(java.nio.file.Files.readAllBytes(sv.toPath()), "UTF-8") : null; } catch (IOException e) { return null; } } public void save(String t) { } public void tick(float s) { } public void exit() { } }); a.resized(450, 950); a.created(g); a.resized(450, 950); run(.3f);
        a.stretch = -1; a.play(n); while (a.busy()) run(.1f); run(1); shot("play"); boolean lose = q.length > 2 && q[2].equals("lost"); if (q.length > 2 && !lose && a.world.great != null) a.world.great.result = Integer.parseInt(q[2]);
        if (lose) {  a.world.lost = true; } else { a.world.won = true; a.world.state = ashore.sim.World.DONE; } a.world.aliveT = 0; run(1); shot("then"); run(3); shot("card"); run(2); shot("card");
        if (lose) { tap(.5f, .66f); while (a.busy()) run(.1f); run(1); shot("again"); return; }
        for (int i = 0; i < 9 && a.page == App.PLAY && a.card == App.CLEAR; i++) { tap(.5f, .7f + i * .01f); } run(1.5f); shot("next"); for (int i = 0; i < 40 && a.page == App.TALE; i++) { tap(.5f, .5f); run(1.2f); if (i % 2 == 0) shot("tale"); } while (a.busy()) run(.1f); run(3); shot("after"); run(4); shot("after");
    }
}
