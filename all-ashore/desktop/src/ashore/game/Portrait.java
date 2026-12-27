package ashore.game;

import ashore.gfx.*;
import java.io.*;
import java.util.*;

/** Nell's face as the game paints it, square, for the icon: Portrait out width side distance down. Saves out0.png in colours, out1.png in red and out3.png in black and white. */
public final class Portrait {
    public static void main(String[] q) throws Exception {
        int w = Integer.parseInt(q[1]); final ashore.gfx.Files f = ashore.desktop.Zoo.files(); for (int duo : new int[]{0, 1, 3}) {
            ashore.desktop.DesktopGl g = new ashore.desktop.DesktopGl(w, w); App a = new App(new Platform() { public byte[] file(String n) { return f.file(n); } public String load() { return null; } public void save(String t) { } public void tick(float s) { } public void exit() { } }); a.resized(w, w); a.created(g); a.resized(w, w);
            Story.Shot s = new Story.Shot(); s.stage = 7; s.face = "nell"; s.side = (float) Math.toRadians(Float.parseFloat(q[2])); s.d0 = s.d1 = Float.parseFloat(q[3]); s.down = Float.parseFloat(q[4]); s.secs = 60; s.duo = duo; s.who("nell", 0, 1.1f, 188, "").angry(.45f).fear(.25f); a.tell(new ArrayList<Story.Shot>(Collections.singletonList(s)), new Runnable() { public void run() { } }); while (a.busy()) { a.dry(true); a.frame(1 / 60f, 0); }
            for (int i = 0; i < 80; i++) { a.dry(i < 70); a.frame(1 / 60f, 0); } a.scene.after = null; a.dry(false); a.scene.show(s, 1.5f, 1 / 60f); javax.imageio.ImageIO.write(g.image(), "png", new File(q[0] + duo + ".png")); }
        System.exit(0);
    }
}
