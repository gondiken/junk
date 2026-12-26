package gh.game;

import gh.desktop.*;
import gh.sim.*;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.*;

/** Plays a match with a shaky finger and keeps stills of what the coach says: Reel out.png width height rival finger-points seed [coach|brain] [save] */
public final class Reel {
    public static void main(String[] a) throws Exception {
        final int w = Integer.parseInt(a[1]), h = Integer.parseInt(a[2]), which = Integer.parseInt(a[3]);
        float jitter = Float.parseFloat(a[4]);
        long seed = Long.parseLong(a[5]);
        DesktopGl gl = new DesktopGl(w, h);
        Desk d = new Desk();
        StringBuilder won = new StringBuilder("taught\nlessons 2 2 2 2 2 2 2\nwon");
        for (int i = 0; i < which; i++) won.append(' ').append(i);
        d.saved = won.toString();
        App g = Robot.app = new App(d);
        Robot.S = w / 400f;
        g.wait = true;
        g.created(gl); g.resized(w, h); g.insets(30 * w / 400f, 12 * w / 400f);
        gl.skip = true;
        g.play(Play.MATCH, which);
        Robot.run(0.6f);
        List<BufferedImage> out = new ArrayList<BufferedImage>();
        Random r = new Random(seed);
        String was = "";
        float in = 0;
        while (true) {
            Play p = g.play;
            String s = p.state().split(" ")[0];
            if (!s.equals(was)) { was = s; in = 0; }
            boolean snap = p.card() != null && (s.equals("aim") && in > 0.9f && in < 0.92f || s.equals("think") && in > 0.5f && in < 0.52f || s.equals("count") && in > 2.2f && in < 2.22f || s.equals("look") && (in > 1.5f && in < 1.52f || in > 4.6f && in < 4.62f)) || s.equals("over") && in > 4;
            if (snap && out.size() < 24) { gl.skip = false; Robot.step(); in += 1 / 60f; out.add(gl.image()); gl.skip = true; System.out.println(out.size() + ": " + p.state() + " | " + p.card()); }
            if (s.equals("over") && in > 4) break;
            if (p.aiming() && in > 1.2f) {
                Coach.Advice v = p.advice();
                Robot.aim(v != null && r.nextFloat() < 0.6f ? v.shot : new Shot(0, 13, 1), jitter, r);
                in = 0; was = "";
            } else { Robot.step(); in += 1 / 60f; }
        }
        int cols = 6, rows = (out.size() + cols - 1) / cols;
        BufferedImage im = new BufferedImage(cols * (w + 8), rows * (h + 8), BufferedImage.TYPE_INT_RGB);
        Graphics2D q = im.createGraphics();
        for (int k = 0; k < out.size(); k++) q.drawImage(out.get(k), k % cols * (w + 8), k / cols * (h + 8), null);
        javax.imageio.ImageIO.write(im, "png", new java.io.File(a[0]));
    }
}
