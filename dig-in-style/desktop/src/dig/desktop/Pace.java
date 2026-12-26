package dig.desktop;

import dig.gfx.*;
import dig.sim.*;
import java.util.List;

/** How long the steps and the picture of a bottle take: Pace [bottle...] */
public final class Pace {
    public static void main(String[] a) throws Exception {
        List<Level> all = Level.read(new String(new Box(null).asset("bottles.txt")));
        DesktopGl gl = new DesktopGl(64, 64);
        Bottle b = Tools.bottle(gl);
        for (int round = 0; round < 2; round++) for (String n : a) {
            Level l = all.get(Integer.parseInt(n) - 1);
            Sim s = l.build();
            b.cell = 1; b.load(s, l.kind, new byte[576 * 1088 * 4]);
            Hand h = new Hand(s, l.answer, 0, 1);
            long step = 0, feed = 0, worst = 0;
            int f = 0;
            for (; f < 480; f++) {
                long t = System.nanoTime();
                for (int k = 0; k < 4; k++) { h.act(); s.step(); }
                long m = System.nanoTime();
                b.feed(s);
                long e = System.nanoTime();
                step += m - t; feed += e - m; worst = Math.max(worst, m - t);
            }
            if (round == 1) System.out.printf("%s: steps %.2f ms a frame (worst %.1f), picture %.2f ms%n", n, step / 1e6 / f, worst / 1e6, feed / 1e6 / f);
        }
    }
}
