package wire.desktop;

import java.awt.image.BufferedImage;
import java.util.*;
import wire.game.App;
import wire.sim.Duel;

/** Pictures of how the game explains a fight: Bout out.png save kind seed what w h. what: again (a slow look back), told (the words after a touch), end (won), lost. */
final class Bout {
    public static void main(String[] v) throws Exception {
        int w = Integer.parseInt(v[5]), h = Integer.parseInt(v[6]); Tour.open(v[1], w, h); App a = Tour.app; Hands p = new Hands(a, w, h, v[2], Long.parseLong(v[3])); a.fightNext(); List<BufferedImage> all = new ArrayList<BufferedImage>(); double t0 = Tour.clock; String what = v[4]; int wins = a.wins();
        while (Tour.clock - t0 < 200 && all.size() < 6) {
            String s = a.where(); boolean go = what.equals("again") ? s.endsWith("again") : what.equals("told") ? a.duel().phase == Duel.POINT && a.duel().t > 0.6 && !s.endsWith("again") : a.duel().phase == Duel.OVER && (a.wins() > wins) == what.equals("end");
            if (a.duel().phase == Duel.OVER && !go) { a.fightNext(); continue; }
            if (go) { double step = what.equals("again") ? 0.45 : what.equals("told") ? 0.2 : 0.7; Tour.gl.skip = false; Tour.step(1 / 60.0); all.add(Tour.gl.image()); Tour.gl.skip = true; for (int i = 0; i < step * 60; i++) Tour.step(1 / 60.0); if (what.equals("told")) while (a.duel().phase == Duel.POINT && !a.where().endsWith("over")) Tour.step(1 / 60.0); }
            else { p.step(); Tour.gl.skip = true; Tour.step(1 / 60.0); }
        }
        if (all.isEmpty()) { System.out.println("nothing seen, " + a.where()); return; } BufferedImage o = new BufferedImage(2 * w, (all.size() + 1) / 2 * h, BufferedImage.TYPE_INT_RGB); for (int j = 0; j < all.size(); j++) o.getGraphics().drawImage(all.get(j), j % 2 * w, j / 2 * h, null); javax.imageio.ImageIO.write(o, "png", new java.io.File(v[0]));
    }
}
