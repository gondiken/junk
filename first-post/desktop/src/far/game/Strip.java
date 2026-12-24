package far.game;

import far.audio.Sound;
import far.desktop.DesktopGl;
import far.gfx.*;
import far.sim.*;
import java.awt.image.BufferedImage;
import java.nio.file.*;

/**
 * Movement, frame by frame: plays one touch and lays stills side by side. Usage:
 * Strip out.png w h cols island "move text" "touches, space between" which first count every [who dx y dz tan] (who: player, -1 ball, or none for the game's own camera)
 */
public final class Strip {
    public static void main(String[] a) throws Exception {
        int w = Integer.parseInt(a[1]), h = Integer.parseInt(a[2]), cols = Integer.parseInt(a[3]), is = Integer.parseInt(a[4]);
        DesktopGl gl = new DesktopGl(w, h);
        World o = new World(gl, new Shaders(gl), new Ui.Font(Files.readAllBytes(Paths.get("assets/font.bin"))));
        o.cam.size(w, h);
        Play p = new Play(o, new Sound(), Checks.NONE, new Save(Checks.NONE));
        Move m = new Move(a[5]);
        p.start(-1, new Move[]{m}, new Island(is), null);
        Kick[] k = Move.kicks(a[6]);
        int which = Integer.parseInt(a[7]), first = Integer.parseInt(a[8]), count = Integer.parseInt(a[9]), every = Integer.parseInt(a[10]), who = a.length > 11 ? Integer.parseInt(a[11]) : -9, at = 0, n = 0, f = 0;
        float[] c = new float[4];
        for (int i = 0; i < 4 && a.length > 12 + i; i++) c[i] = Float.parseFloat(a[12 + i]);
        BufferedImage all = new BufferedImage(w * cols, h * ((count + cols - 1) / cols), BufferedImage.TYPE_INT_RGB);
        gl.skip = true;
        for (int g = 0; g < 3000 && n < count; g++) {
            boolean go = at == which + 1 && f >= first && (f - first) % every == 0;
            gl.skip = !go;
            if (who > -9 && at == which + 1) {
                float x = who < 0 ? p.f.ballX : p.f.men[who].x, z = who < 0 ? p.f.ballZ : p.f.men[who].z, dx = -c[0], dy = 0.9f - c[1], dz = -c[2];
                p.spy = new float[]{x + c[0], c[1], z + c[2], (float) Math.atan2(-dx, -dz), (float) Math.atan2(dy, Math.hypot(dx, dz))};
            }
            p.frame(1 / 60f);
            if (go) { all.getRaster().setRect(n % cols * w, n / cols * h, gl.image().getRaster()); n++; }
            if (at == which + 1 && p.state != Play.INTRO) f++;
            if (p.state == Play.AIM && p.t > 0.6f && at < k.length && at <= which) { p.play(k[at++]); f = 0; }
        }
        System.out.println("state " + p.state + " result " + p.f.result + " when " + p.f.when + " step " + p.f.step);
        javax.imageio.ImageIO.write(all, "png", new java.io.File(a[0]));
    }
}
