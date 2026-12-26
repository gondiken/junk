package penny.desktop;

import java.io.File;
import javax.imageio.ImageIO;
import penny.gfx.*;

/** Rows of toys, close up: ./run.sh Look out.png engines|wagons|keys|small. */
final class Look {
    public static void main(String[] a) throws Exception {
        System.loadLibrary("glshim");
        int W = 2400, H = 1500;
        DesktopGl.init(W, H);
        Stage s = new Stage(new DesktopGl(), new Files());
        s.size(W, H);
        Toys t = new Toys(s.assets.text("parts.txt"));
        s.view.perspective(.5f, W / (float) H, 1, 40).move(0, 0, -7.2f).rx(.95f);
        s.eyeY = 7.2f * (float) Math.sin(.95);
        s.eyeZ = 7.2f * (float) Math.cos(.95);
        s.light(0, 0, 3.5f);
        M4 m = new M4();
        s.part(t.sheet, m.id().scale(6, 1, 6), null, Stage.TABLE, 0, .3f, false);
        for (int i = 0; i < 8; i++) {
            float x = (i % 4) * 1.3f - 1.95f, z = (i / 4) * 1.35f - .65f;
            m.id().move(x, 0, z).ry(a.length > 2 ? Float.parseFloat(a[2]) : .5f);
            float[] c = Toys.TINT[i % 6];
            if (a[1].equals("engines")) {
                s.part(t.engine(i), m, c);
                s.part(t.windup, m.move(-.2f, .26f, .16f), null, Stage.PARTS, .9f, 1, true);
                m.id().move(x, 0, z).ry(a.length > 2 ? Float.parseFloat(a[2]) : .5f).move(Toys.roofAt(i), Toys.roof(i), 0).scale(.125f, .125f, .125f);
                s.part(t.emblem(i % 6), m, c);
            } else if (a[1].equals("wagons")) {
                s.part(t.wagon(i), m, c);
                s.part(t.emblem(i % 6), m.move(0, Toys.wagonRoof(i), 0).scale(.12f, .12f, .12f), c);
            } else if (a[1].equals("keys")) s.part(t.key(i), m.scale(.5f, .5f, .5f).move(0, 1, 0), null, Stage.PARTS, .85f, 1, true);
            else {
                Mesh[] q = {t.house, t.stop, t.mouth, t.goldStar, t.token, t.tokenDone, t.bell, t.back};
                m.id().move(x, 0, z).ry(-.5f);
                if (i > 2) m.scale(.4f, .4f, .4f).move(0, .3f, 0);
                s.part(q[i], m, c);
                if (i == 0) {
                    s.part(t.houseTop, m, c);
                    s.part(t.sign(0), m.id().move(x, .85f, z).rx(.6f).scale(.27f, .27f, .27f), c);
                    s.cut(t.master(0), m.id().move(x, 0, z + .5f).scale(.36f, .36f, .36f), Stage.PARTS);
                }
            }
        }
        s.world(true);
        ImageIO.write(Files.shot(W, H), "png", new File(a[0]));
    }
}
