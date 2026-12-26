package cut.desktop;

import cut.audio.Sound;
import cut.game.*;
import java.awt.image.BufferedImage;

/** Looks for things that blink or jump: Glitch rival seconds [pictures of the first few]. Compares each frame with the ones before and after it, block by block;
 *  a block that differs from both while those two agree has blinked. Also names the frame with the largest sudden change. */
public final class Glitch {
    public static void main(String[] v) throws Exception {
        int W = 270, H = 585, B = 15, r = Integer.parseInt(v[0]); float U = 27, DT = 1 / 60f;
        DesktopGl gl = new DesktopGl(W, H); Box box = new Box("done " + r + "\nset 1,1,1,1\n"); App app = new App(box, new Sound()); app.patient = true; app.resized(W, H); app.created(gl);
        if (Float.parseFloat(v[1]) > 0) app.go(1, r / 5, r);
        Thumb t = new Thumb(Peek.kites(app), 3, .3f, .6f, .3f, .1f);
        int bw = W / B, bh = H / B; float[][] m = new float[3][bw * bh * 3]; int blinks = 0, last = -9; BufferedImage p1 = null, p2 = null; java.util.ArrayList<BufferedImage> keep = new java.util.ArrayList<BufferedImage>(); float top = 0; int when = 0;
        for (int f = 0; f < Float.parseFloat(v[1]) * 60; f++) {
            t.step(app, DT, U, W, H); app.frame(DT);
            BufferedImage im = gl.image(); float[] x = m[0]; m[0] = m[1]; m[1] = m[2]; m[2] = x; java.util.Arrays.fill(x, 0);
            for (int j = 0; j < bh * B; j++) for (int i = 0; i < bw * B; i++) { int c = im.getRGB(i, j), o = (j / B * bw + i / B) * 3; x[o] += c >> 16 & 255; x[o + 1] += c >> 8 & 255; x[o + 2] += c & 255; }
            BufferedImage p0 = p1; p1 = p2; p2 = im;
            if (f < 3) continue;
            float all = 0;
            for (int k = 0; k < x.length; k++) {
                float a = m[0][k] / (B * B), b = m[1][k] / (B * B), c = m[2][k] / (B * B); all += Math.abs(c - b);
                if (Math.abs(b - a) > 24 && Math.abs(b - c) > 24 && Math.abs(a - c) < 8) { blinks++; if (last != f && keep.size() < 24) { last = f; keep.add(p0); keep.add(p1); keep.add(p2); } if (blinks < 6) System.out.println("blink at frame " + f + " block " + k / 3 % bw + "," + k / 3 / bw + " state " + app.state()); }
            }
            if (all / x.length > top) { top = all / x.length; when = f; }
        }
        if (v.length > 2) { BufferedImage o = new BufferedImage(keep.size() * (W + 4), H, 1); for (int i = 0; i < keep.size(); i++) o.getGraphics().drawImage(keep.get(i), i * (W + 4), 0, null); javax.imageio.ImageIO.write(o, "png", new java.io.File(v[2])); }
        System.out.printf("rival %d: %d blinks, largest change %.1f at %.2fs%n", r, blinks, top, when / 60f);
    }
}
