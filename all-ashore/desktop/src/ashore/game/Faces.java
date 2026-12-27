package ashore.game;

import ashore.gfx.*;
import java.io.*;
import java.util.*;

/** One person's face as the game paints it, in several lights and moods, side by side: Faces out.jpg name [width]. */
public final class Faces {
    static final float[][] F = { // stretch, side in degrees, distance, down, then fear, anger, joy, sadness, talking
        {0, 26, 1.0f, .02f, 0, 0, 0, 0, 0}, {7, -20, .8f, .0f, 0, 0, .8f, 0, 0}, {16, 35, 1.0f, .05f, 0, .5f, 0, 0, 0}, {24, 10, 1.0f, .05f, .8f, 0, 0, .4f, 0}, {40, 60, 1.1f, .05f, 0, 0, .3f, 0, .6f}, {33, -35, 1.5f, .16f, 0, 0, 0, .8f, 0}};
    public static void main(String[] q) throws Exception {
        int w = q.length > 2 ? Integer.parseInt(q[2]) : 540, h = w * 3 / 2; final ashore.gfx.Files f = ashore.desktop.Zoo.files(); java.awt.image.BufferedImage all = new java.awt.image.BufferedImage(w * 3, h * 2, 1); int n = 0;
        ashore.desktop.DesktopGl g = new ashore.desktop.DesktopGl(w, h); App a = new App(new Platform() { public byte[] file(String n) { return f.file(n); } public String load() { return null; } public void save(String t) { } public void tick(float s) { } public void exit() { } }); a.resized(w, h); a.created(g); a.resized(w, h);
        for (float[] p : F) {
            Story.Shot s = new Story.Shot(); s.stage = (int) p[0]; s.face = q[1]; s.side = (float) Math.toRadians(p[1]); s.d0 = s.d1 = p[2]; s.down = p[3]; s.secs = 60; s.who(q[1], 0, 1.1f, 188, "").fear(p[4]).angry(p[5]).joy(p[6]).sad(p[7]);
            a.tell(new ArrayList<Story.Shot>(Collections.singletonList(s)), new Runnable() { public void run() { } }); while (a.busy()) { a.dry(true); a.frame(1 / 60f, 0); }
            for (int i = 0; i < 50; i++) { a.dry(i < 42); a.frame(1 / 60f, 0); } a.dry(false); a.scene.after = null; a.scene.show(s, 1.5f, 1 / 60f); all.getGraphics().drawImage(g.image(), n % 3 * w, n / 3 * h, null); n++; }
        javax.imageio.ImageIO.write(all, "jpg", new File(q[0])); System.exit(0);
    }
}
