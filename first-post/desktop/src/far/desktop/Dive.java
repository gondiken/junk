package far.desktop;

import far.gfx.*;
import far.sim.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.*;

/** The keeper of a move from in front of the goal, or from the side. Usage: as Scene, counting first from the last strike; angle 0 is the front; an extra number watches that man. */
final class Dive {
    /** A step to look at instead of the last strike, seen from an angle to whoever is watched. */
    private static final int AT = Integer.getInteger("at", -1);

    public static void main(String[] a) throws Exception {
        Move m = new Move(a[1]);
        Reel r = new Reel();
        r.open(m, Boots.PLAIN);
        System.out.println("opens by itself for " + r.mark(0) + " steps");
        for (Kick k : m.way) {
            r.strike(k);
            System.out.println(k + " -> " + r.field.result + " at " + (r.n - 1) + " by " + r.field.who);
            if (r.over >= 0) break;
        }
        r.after(r.n + 420);
        for (Act c : r.acts) System.out.printf("act %d man %d kind %d ball %.2f %.2f %.2f way %.2f %.2f power %.2f side %d%n", c.at, c.man, c.kind, c.x, c.y, c.z, c.dx, c.dz, c.power, c.side);
        if (a[0].equals("-")) {
            for (int i = 0; i < r.n; i += 6) {
                System.out.printf("%4d ball %6.2f %5.2f %6.2f |", i, r.ball(i, 0), r.ball(i, 1), r.ball(i, 2));
                for (Track t : r.who) System.out.printf(" %6.2f %6.2f v%.1f", t.x(i), t.z(i), Math.hypot(t.vx(i), t.vz(i)));
                System.out.println();
            }
            return;
        }
        int cols = Integer.parseInt(a[3]), count = Integer.parseInt(a[4]), first = Integer.parseInt(a[5]), every = Integer.parseInt(a[6]), w = 440, h = 330;
        float zoom = a.length > 7 ? Float.parseFloat(a[7]) : 1, turn = a.length > 8 ? Float.parseFloat(a[8]) : 0;
        DesktopGl gl = new DesktopGl(w, h);
        World o = new World(gl, new Shaders(gl), new Ui.Font(java.nio.file.Files.readAllBytes(java.nio.file.Paths.get("assets/font.bin"))));
        o.ballLook(0, 0xFFFBF0, 0x1E3444, 0);
        o.island(new Island(Integer.parseInt(a[2])));
        Look[] l = new Look[r.who.length];
        Motion[] q = new Motion[l.length];
        Body[] shapes = new Body[l.length]; float[] tall = new float[l.length]; float[][] bones = new float[l.length][]; float[] falls = new float[l.length], arms = new float[3];
        int[] skin = {0xF0C4A0, 0x8A5A3C, 0xC98F62, 0x5B3A29, 0xE0AC80};
        for (int i = 0; i < l.length; i++) {
            Man p = r.field.men[i];
            l[i] = p.ours ? new Look(skin[i % 5], 0x2A1E1C, i % 5, 0xD9483B, 0xFFF6E3, Look.BAND, 0x22385A, 0xFFF6E3, 0x3A2F33, 0xF1E4C8) : new Look(skin[(i + 2) % 5], 0x6B4030, i % 5, p.keeper ? 0xF3CF4F : 0x3E7CB1, 0xF6F1E2, 3, 0xF6F1E2, 0x3E7CB1, 0x222222, 0xFFFFFF);
            l[i].number(i * 3 + 7).who(i * 7, false);
            if (p.keeper) l[i].keeper();
            q[i] = new Motion(Body.of(false), 1.0f, i); shapes[i] = Body.of(false); tall[i] = 1; bones[i] = q[i].out;
        }
        Flesh flesh = new Flesh(shapes, tall);
        BufferedImage all = new BufferedImage(w * cols, h * ((count + cols - 1) / cols), BufferedImage.TYPE_INT_RGB);
        o.cam.size(w, h);
        float cx = r.ball(0, 0), cz = r.ball(0, 2);
        for (int i = 0, n = 0; n < count && i < r.n; i++) {
            o.begin(1 / 60f);
            float bx = r.ball(i, 0), by = r.ball(i, 1), bz = r.ball(i, 2);
            for (int k = 0; k < q.length; k++) q[k].step(r.who[k], i, r.acts, k, bx, by, bz);
            for (int k = 0; k < q.length; k++) falls[k] = q[k].fall;
            flesh.step(bones, falls);
            int has = r.held(i);
            if (has >= 0) { flesh.arms(has, bones[has], arms); r.carried(i, arms[0], arms[1], arms[2]); bx = r.ball(i, 0); by = r.ball(i, 1); bz = r.ball(i, 2); }
            int kick = 0; for (Act c : r.acts) if (c.kind == Act.KICK || c.kind == Act.HEAD) kick = c.at;
            if (AT >= 0) kick = AT;
            if (i < first + kick || (i - first - kick) % every != 0) continue;
            int who = a.length > 9 ? Integer.parseInt(a[9]) : -1;
            if (who < 0) for (int k = 0; k < l.length; k++) if (r.field.men[k].keeper) who = k;
            float an = AT < 0 ? turn : turn - r.who[who].face(AT), far = 6.2f / zoom, tx = r.who[who].x(i), tz = r.who[who].z(i);
            cx = tx; cz = tz;
            o.cam.tanV = 0.40f; o.cam.y = 1.35f; o.cam.pitch = -0.06f;
            o.cam.x = cx + (float) Math.sin(an) * far; o.cam.z = cz + (float) Math.cos(an) * far; o.cam.yaw = an; o.cam.update();
            o.ballAt(bx, by, bz);
            o.drop(); o.close(true);
            for (int k = 0; k < q.length; k++) o.person(q[k].out, l[k], r.who[k].x(i), r.who[k].z(i), k, 0, r.field.result == Field.GOAL && r.over >= 0 && i > r.over + 15 && r.field.men[k].ours ? 1 : 0, 0, 0);
            o.scenery(); o.treads(); o.ballShade(); o.marks(0, 0, 0, false); o.people(); o.drawBall();
            all.getRaster().setRect(n % cols * w, n / cols * h, gl.image().getRaster());
            n++;
        }
        javax.imageio.ImageIO.write(all, "png", new File(a[0]));
    }
}
