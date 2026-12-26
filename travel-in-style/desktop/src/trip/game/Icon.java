package trip.game;

import java.io.File;
import javax.imageio.ImageIO;
import trip.audio.Sound;
import trip.desktop.Box;
import trip.desktop.DesktopGl;
import trip.gfx.Ink;

/** Draws the app's icon with the game's own tape: the bus in the air, over her road, before the sun. Icon out.png; icon.py cuts it to size. */
public final class Icon {
    public static void main(String[] a) throws Exception {
        final int S = 1080; DesktopGl gl = new DesktopGl(S, S); App app = new App(new Box(null), new Sound());
        app.resized(S, S); app.created(gl); for (int i = 0; i < 200 && app.covered(); i++) { Thread.sleep(10); app.frame(1 / 60f); }
        Ink ink = app.ink; ink.view(S, S, 1); ink.into(-1, 0, 0, 0); app.w.flat(); ink.gloss = 0;
        int R = App.RED, O = 0xff7a1a, Y = App.GOLD, W = App.PAPER, K = App.INK, T = 0x1fc7be, B = 0x2f74ff, P = 0xff74b1;
        ink.fill(0, 0, S, S, Y, 1);
        int[] sun = {O, R, P, W, Y}; for (int i = 0; i < 5; i++) ink.disc(540, 500, 520 - i * 82, sun[i], 1);
        // Her road.
        int[] road = {W, R, O, Y, T, B, 0x9a6cf5}; ink.bent(new float[]{-80, 900, 330, 900, 700, 800, 1160, 640}, 4, 500); for (int i = 0; i < road.length; i++) ink.band(20 + i * 36, 35, road[i], 1); ink.band(20 + 7 * 36 + 300, 632, 0x0f3d38, 1);
        ink.turn(-0.21f, 540, 540);
        float x = 540, y = 505, w = 600, h = 500;
        ink.bar(x, y, w + 48, h + 48, 90, 0, K, 1);
        int[] c = {R, O, Y, W, 0, 0, 0, 0, 0, W, Y, O, R, 0, 0, 0, 0, 0, W, Y, O, R}; float t = h / c.length;
        for (int i = 0; i < c.length; i++) if (c[i] != 0) ink.bar(x, y - h / 2 + (i + 0.5f) * t, i == 0 ? w - 70 : i == 1 ? w - 24 : w, t - 1.5f, i < 2 ? 14 : 5, 0, c[i], 1);
        String[] who = {"ruth", "ida", "emil", "you"};
        for (int i = 0; i < 4; i++) { float px = x - 138 + i % 2 * 276, py = y - h / 2 + (i < 2 ? 6.5f : 15.5f) * t; ink.bar(px, py, 236, 5 * t - 6, 10, 0, 0x3a2f7a, 1); }
        for (int i = 0; i < 4; i++) { float px = x - 138 + i % 2 * 276, py = y - h / 2 + (i < 2 ? 6.4f : 15.4f) * t; app.w.folk.portrait(ink, who[i], px, py - 6, 0.98f, 1, -1, "glad"); }
        for (int i = -1; i <= 1; i += 2) { float wx = x + i * 178, wy = y + h / 2 + 18; ink.disc(wx, wy, 78, K, 1); ink.disc(wx, wy, 54, W, 1); ink.disc(wx, wy, 36, O, 1); ink.disc(wx, wy, 15, K, 1); }
        ink.undo(); ink.flush();
        ImageIO.write(gl.image(), "png", new File(a[0]));
    }
}
