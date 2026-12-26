package dive.desktop;

import dive.gfx.*;
import dive.sim.Body;
import java.io.File;

/** The figure in every pose, close up, on the fired pot. Poses out.png look(0-2) who hat wrap [names of poses or all] */
public final class Poses {
    static final String[] NAME = {"stand", "crouch", "leap", "wings", "tuck", "hands", "feet", "flop", "cheer", "sad", "look", "swim", "handstand", "sit"};
    static final float[][] POSE = {Body.STAND, Body.CROUCH, Body.LEAP, Body.WINGS, Body.TUCK, Body.HANDS, Body.FEET, Body.FLOP, Body.CHEER, Body.SAD, Body.LOOK_, Body.SWIM, Body.HANDSTAND, Body.SIT};

    public static void main(String[] a) throws Exception {
        int cols = 5, w = 1600, h = 1500;
        DesktopGl gl = new DesktopGl(w, h);
        Pen pen = new Pen(gl);
        Pot pot = new Pot(gl);
        int[] sheet = gl.sheet(w, h);
        gl.onto(sheet, w, h);
        Look k = Look.ALL[Integer.parseInt(a[1])];
        gl.clear((k.ground >> 16 & 255) / 255f, (k.ground >> 8 & 255) / 255f, (k.ground & 255) / 255f);
        pen.size(w, h);
        int who = Integer.parseInt(a[2]);
        for (int i = 0; i < 15; i++) {
            Figure f = new Figure();
            f.who = who < 0 ? i % 8 : who;
            f.hat = a[3].equals("-") ? i : Integer.parseInt(a[3]);
            f.wrap = a[4].equals("-") ? i : Integer.parseInt(a[4]);
            f.time = 1.3f;
            Body b = new Body();
            int q = a.length > 5 ? Integer.parseInt(a[5]) : i;
            b.set(POSE[Math.min(q, POSE.length - 1)]);
            f.face = i == 7 ? Figure.HURT : i == 8 ? Figure.GLAD : i == 9 ? Figure.SAD : i == 4 ? Figure.EFFORT : 0;
            float yaw = a.length > 6 ? i * 0.45f : i == 14 ? 0.8f : 0;
            pen.plain();
            pen.move((i % cols + 0.5f) * w / cols, (i / cols + (q == 4 ? 0.55f : 0.56f)) * h / 3);
            float s = 230;
            pen.scale(s, -s);
            boolean sunk = i == 12 && a.length < 6;
            f.draw(pen, k, false, b, yaw);
        }
        pen.flush();
        gl.onto(null, w, h);
        pot.fill(sheet, w, h, 0, 0, 1);
        javax.imageio.ImageIO.write(gl.image(), "png", new File(a[0]));
    }
}
