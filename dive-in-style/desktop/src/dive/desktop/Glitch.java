package dive.desktop;

import java.awt.image.BufferedImage;
import java.io.File;

/** Looks for anything that blinks, pops or jumps: compares each frame with the one before. Glitch out.png screen level seconds done */
public final class Glitch {
    static final int W = 288, H = 624, B = 12;

    static int[] pixels(DesktopGl gl) {
        BufferedImage im = gl.image();
        return im.getRGB(0, 0, W, H, null, 0, W);
    }

    public static void main(String[] a) throws Exception {
        Tour t = new Tour(W, H, Tour.done(Integer.parseInt(a[4])));
        int screen = Integer.parseInt(a[1]);
        t.app.jump(screen, Integer.parseInt(a[2]) - 1);
        t.run(0.5f);
        int down = 0;
        int bw = W / B, bh = H / B;
        float[] before = new float[bw * bh];
        int[] last = null;
        java.util.PriorityQueue<Object[]> worst = new java.util.PriorityQueue<Object[]>(16, new java.util.Comparator<Object[]>() {
            public int compare(Object[] p, Object[] q) { return Float.compare((Float) p[0], (Float) q[0]); }
        });
        BufferedImage old = null;
        for (int f = 0; f < Integer.parseInt(a[3]) * 60; f++) {
            // A finger that crouches, leaps and curls up over and over; on the road and in the wardrobe it drags and taps.
            int c = f % 70;
            if (screen == dive.game.App.PLAY && t.app.play.state != dive.game.Play.END || screen != dive.game.App.PLAY && f % 280 < 210) {
                if (c == 5 || c == 40) t.app.touch(dive.game.App.DOWN, 0, W * 0.5f, H * 0.7f);
                if (screen == dive.game.App.ROAD && c > 5 && c < 20) t.app.touch(dive.game.App.MOVE, 0, W * 0.5f, H * 0.7f - (c - 5) * 9);
                if (c == 20 || c == 62) t.app.touch(dive.game.App.UP, 0, W * 0.5f, screen == dive.game.App.ROAD ? H * 0.5f : H * 0.7f);
            }
            t.app.frame(1 / 60f);
            BufferedImage im = t.gl.image();
            int[] now = im.getRGB(0, 0, W, H, null, 0, W);
            if (last != null) {
                float top = 0;
                int where = 0;
                for (int j = 0; j < bh; j++)
                    for (int i = 0; i < bw; i++) {
                        float d = 0;
                        for (int y = j * B; y < j * B + B; y++) for (int x = i * B; x < i * B + B; x++) {
                            int p = now[y * W + x], q = last[y * W + x];
                            d += Math.abs((p >> 16 & 255) - (q >> 16 & 255)) + Math.abs((p >> 8 & 255) - (q >> 8 & 255)) + Math.abs((p & 255) - (q & 255));
                        }
                        d /= B * B * 3;
                        // Sudden: far more than this place changed a moment ago.
                        float jump = d - 2.5f * before[j * bw + i];
                        before[j * bw + i] = Math.max(d, before[j * bw + i] * 0.8f);
                        if (jump > top) { top = jump; where = j * bw + i; }
                    }
                if (f > 5) {
                    worst.add(new Object[]{top, f, where, old, im});
                    if (worst.size() > 8) worst.poll();
                }
            }
            last = now;
            old = im;
        }
        BufferedImage out = new BufferedImage(8 * 240, 480, BufferedImage.TYPE_INT_RGB);
        for (int k = 0; k < 8; k++) {
            Object[] o = worst.poll();
            int w = (Integer) o[2], x = Math.max(0, Math.min(W - 80, w % bw * B - 34)), y = Math.max(0, Math.min(H - 80, w / bw * B - 34));
            System.out.printf("%.0f at frame %d, %d %d%n", o[0], o[1], w % bw * B, w / bw * B);
            for (int q = 0; q < 2; q++) out.createGraphics().drawImage(((BufferedImage) o[3 + q]).getSubimage(x, y, 80, 80), k * 240, q * 240, 238, 238, null);
        }
        javax.imageio.ImageIO.write(out, "png", new File(a[0]));
    }
}
