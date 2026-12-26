package penny.desktop;

import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;
import penny.game.App;

/**
 * Looks for things that jump, flash or vanish: draws every frame of a stretch of play and compares it with the ones around it.
 * ./run.sh Glitch out-folder play|menu|crash|end|zoom|endless
 */
final class Glitch {
    static final int W = 360, H = 780, B = 12;
    static Desk d;
    static float[][] was;
    static BufferedImage old;
    static int n;
    static final java.util.List<Object[]> worst = new java.util.ArrayList<Object[]>();
    static float[] calm = new float[B * B * 4];
    static String now = "";

    public static void main(String[] a) throws Exception {
        System.loadLibrary("glshim");
        DesktopGl.init(W, H);
        d = new Desk();
        String k = a[1];
        d.saved = k.equals("play") ? "" : Tour.save(k.equals("menu") ? "20,2,3" : k.equals("crash") ? "2,0,2" : k.equals("end") ? "2,0,1" : k.equals("endless") ? "64,5,8" : "64,7,7");
        d.open(W, H);
        d.run(1);
        if (k.equals("play")) {
            go(1, "start"); tap(.5f, .92f); go(.6f, "running"); tap(.5f, .41f); go(9, "home and next"); tap(.5f, .92f); go(1.6f, "second"); tap(.45f, .33f); go(9, "second runs");
        } else if (k.equals("menu")) {
            go(.6f, "table"); swipe(); go(1.5f, "slide"); tap(.87f, .92f); go(1.2f, "box"); tap(.3f, .3f); go(.8f, "choose"); d.app.back(); go(.8f, "back"); tap(.5f, .92f); go(1, "in"); d.app.back(); go(1, "out"); tap(.2f, .65f); go(1.2f, "slot"); tap(.08f, .92f); go(.5f, "bell");
        } else if (k.equals("crash")) {
            tap(.5f, .92f); go(1, "in"); tap(.5f, .92f); go(12, "crash and rewind"); d.app.touch(0, 3, W / 2f, H * .92f); go(2, "wind by hand"); d.app.touch(2, 3, W / 2f, H * .92f); go(1, "still");
        } else if (k.equals("end")) {
            tap(.5f, .92f); go(1, "in"); tap(.5f, .92f); go(2.0f, "run"); go(10, "end");
        } else if (k.equals("endless")) {
            tap(.5f, .92f); go(1, "in"); tap(.5f, .92f);
            for (int i = 0; i < 12; i++) { go(1, "endless"); tap(.2f + .15f * (i % 5), .3f + .1f * (i % 4)); }
        } else {
            tap(.5f, .92f); go(1, "in"); tap(.5f, .92f); go(.5f, "run");
            d.app.touch(0, 1, 130, 330); d.app.touch(0, 2, 230, 400);
            for (int i = 0; i < 60; i++) { d.app.touch(1, 1, 130 - i, 330 - i * 2); d.app.touch(1, 2, 230 + i, 400 + i * 2); go(1 / 60f, "zoom in"); }
            go(1, "near");
            for (int i = 60; i > 0; i--) { d.app.touch(1, 1, 130 - i, 330 - i * 2); d.app.touch(1, 2, 230 + i, 400 + i * 2); go(1 / 60f, "zoom out"); }
            d.app.touch(2, 1, 0, 0); d.app.touch(2, 2, 0, 0); go(5, "far");
        }
        worst.sort((x, y) -> Float.compare((Float) y[0], (Float) x[0]));
        System.out.println(k + ": " + n + " frames");
        for (int i = 0; i < Math.min(5, worst.size()); i++) {
            Object[] w = worst.get(i);
            System.out.printf("  jump %.1f at frame %d (%s) near %d,%d%n", w[0], w[1], w[2], (Integer) w[3] % (W / B) * B, (Integer) w[3] / (W / B) * B);
            if (i < 3) ImageIO.write((BufferedImage) w[4], "png", new File(a[0], k + i + ".png"));
        }
    }

    private static void tap(float x, float y) {
        d.app.touch(App.DOWN, 5, x * W, y * H);
        d.app.touch(App.UP, 5, x * W, y * H);
    }

    private static void swipe() {
        d.app.touch(0, 3, W * .8f, H * .4f);
        d.app.touch(1, 3, W * .2f, H * .4f);
        d.app.touch(2, 3, W * .2f, H * .4f);
    }

    static BufferedImage two;
    static float[] last, before;

    private static void go(float s, String name) throws Exception {
        for (int f = 0; f < Math.max(1, Math.round(s * 60)); f++, n++) {
            // A board is being unpacked beside the game: give it the time a phone would.
            Thread.sleep(1);
            d.app.frame(1 / 60f);
            BufferedImage b = Files.raw(W, H, 0, 0, W, H);
            if (old != null) {
                int c = W / B, r = H / B;
                float[] q = new float[c * r];
                int[] p = b.getRGB(0, 0, W, H, null, 0, W), o = old.getRGB(0, 0, W, H, null, 0, W);
                for (int y = 0; y < r * B; y += 2)
                    for (int x = 0; x < c * B; x += 2) {
                        int i = y * W + x, u = p[i], v = o[i];
                        q[y / B * c + x / B] += (Math.abs((u >> 16 & 255) - (v >> 16 & 255)) + Math.abs((u >> 8 & 255) - (v >> 8 & 255)) + Math.abs((u & 255) - (v & 255))) / 3f / (B * B / 4f);
                    }
                // A glitch is a change that the frames before and after do not share.
                if (before != null) {
                    float top = 0;
                    int at = 0;
                    for (int i = 0; i < q.length; i++) {
                        float around = 0;
                        for (int dy = -1; dy <= 1; dy++) for (int dx = -1; dx <= 1; dx++) {
                            int j = i + dy * c + dx;
                            if (j >= 0 && j < q.length) around = Math.max(around, Math.max(before[j], q[j]));
                        }
                        float g = last[i] - around * 1.5f;
                        if (g > top) { top = g; at = i; }
                    }
                    if (top > 12) {
                        BufferedImage t = new BufferedImage(W * 3, H, BufferedImage.TYPE_INT_RGB);
                        t.createGraphics().drawImage(two, 0, 0, null);
                        t.createGraphics().drawImage(old, W, 0, null);
                        t.createGraphics().drawImage(b, W * 2, 0, null);
                        worst.add(new Object[] {top, n - 1, name, at, t});
                        if (worst.size() > 40) { worst.sort((x, y) -> Float.compare((Float) y[0], (Float) x[0])); worst.remove(40); }
                    }
                }
                before = last;
                last = q;
            }
            two = old;
            old = b;
        }
    }
}
