package far.desktop;

import far.gfx.*;
import far.sim.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.*;

/** Looks closely at moments that Bones complained about. Usage: Spot out.png attack:man:step[:angle] ... ; each from ahead of whoever it is, a little before, at and a little after. */
final class Spot {
    private static final int W = Integer.getInteger("w", 260), H = Integer.getInteger("h", 300), APART = Integer.getInteger("apart", 8), COUNT = Integer.getInteger("count", 3);
    /** The attacks of Skins instead of those of Bones. */
    private static final boolean SKIN = Boolean.getBoolean("skin");

    public static void main(String[] a) throws Exception {
        List<Move> all = Bones.moves();
        DesktopGl gl = new DesktopGl(W, H);
        World o = new World(gl, new Shaders(gl), new Ui.Font(java.nio.file.Files.readAllBytes(java.nio.file.Paths.get("assets/font.bin"))));
        o.ballLook(0, 0xFFFBF0, 0x1E3444, 0);
        o.island(new Island(0));
        int cols = Math.max(1, 6 / COUNT);
        BufferedImage out = new BufferedImage(W * COUNT * cols, H * ((a.length - 2 + cols) / cols), BufferedImage.TYPE_INT_RGB);
        for (int e = 1; e < a.length; e++) {
            String[] p = a[e].split(":");
            int who = Integer.parseInt(p[1]), step = Integer.parseInt(p[2]), done = 0;
            Reel r = SKIN ? Skins.film(all, Integer.parseInt(p[0])) : Bones.attack(all, Integer.parseInt(p[0]), null);
            int n = r.who.length;
            Look[] l = new Look[n]; Motion[] q = new Motion[n]; Body[] shapes = new Body[n]; float[] tall = new float[n], falls = new float[n], arms = new float[3]; float[][] bones = new float[n][];
            for (int i = 0; i < n; i++) {
                Man m = r.field.men[i];
                l[i] = m.ours ? new Look(0xF0C4A0, 0x2A1E1C, i % 5, 0xD9483B, 0xFFF6E3, Look.BAND, 0x22385A, 0xFFF6E3, 0x3A2F33, 0xF1E4C8) : new Look(0xC98F62, 0x6B4030, i % 5, m.keeper ? 0xF3CF4F : 0x3E7CB1, 0xF6F1E2, 3, 0xF6F1E2, 0x3E7CB1, 0x222222, 0xF1E4C8);
                l[i].number(i * 3 + 7).who(i * 7, false);
                if (m.keeper) l[i].keeper();
                shapes[i] = Body.of(SKIN ? i % 2 == 1 : i % 3 == 1); tall[i] = 1; q[i] = new Motion(shapes[i], 1, i); bones[i] = q[i].out;
            }
            Flesh flesh = new Flesh(shapes, tall);
            o.cam.size(W, H);
            for (int i = 0; i < r.n && done < COUNT; i++) {
                o.begin(1 / 60f);
                for (int k = 0; k < n; k++) if (SKIN) Skins.step(q[k], r, k, i); else { q[k].sees(r, i, k); q[k].step(r.who[k], i, r.acts, k, r.ball(i, 0), r.ball(i, 1), r.ball(i, 2)); }
                for (int k = 0; k < n; k++) falls[k] = q[k].fall;
                flesh.step(bones, falls);
                int has = r.held(i);
                flesh.carry(r, i, bones);
                if (i != step + (done - COUNT / 2) * APART) continue;
                float an = (p.length > 3 ? Float.parseFloat(p[3]) : 2.6f) - r.who[who].face(step), far = Float.parseFloat(System.getProperty("far", "3.1")), tx = bones[who][3 + Body.PELVIS * 12], tz = bones[who][11 + Body.PELVIS * 12];
                o.cam.tanV = 0.40f; o.cam.y = 1.25f; o.cam.pitch = -0.12f;
                o.cam.x = tx + (float) Math.sin(an) * far; o.cam.z = tz + (float) Math.cos(an) * far; o.cam.yaw = an; o.cam.update();
                o.ballAt(r.ball(i, 0), r.ball(i, 1), r.ball(i, 2));
                o.drop(); o.close(true);
                for (int k = 0; k < n; k++) if (k == who || Math.hypot(r.who[k].x(i) - tx, r.who[k].z(i) - tz) < 1.6) o.person(q[k].out, l[k], r.who[k].x(i), r.who[k].z(i), k, 0, 0, 0, 0);
                o.scenery(); o.treads(); o.ballShade(); o.marks(0, 0, 0, false); o.people(); o.drawBall();
                BufferedImage im = gl.image();
                im.createGraphics().drawString(a[e] + (done == COUNT / 2 ? " *" : ""), 4, 12);
                out.getRaster().setRect(((e - 1) % cols * COUNT + done) * W, (e - 1) / cols * H, im.getRaster());
                done++;
            }
            flesh.free();
        }
        javax.imageio.ImageIO.write(out, "png", new File(a[0]));
    }
}
