package penny.desktop;

import java.util.Random;
import penny.game.App;

/**
 * Plays through the touch screen only.
 * ./run.sh Hands plan [first last]: from an empty save, taps the proven answer of every layout and checks prizes and progress.
 * ./run.sh Hands wild seconds seed: touches anything anywhere and checks that nothing breaks.
 */
final class Hands {
    static final int W = 1080, H = 2340;
    static Desk d;

    public static void main(String[] a) throws Exception {
        System.loadLibrary("glshim");
        DesktopGl.init(W, H);
        DesktopGl.quiet = true;
        if (a[0].equals("wild")) wild(Integer.parseInt(a[1]), Integer.parseInt(a[2]));
        else if (a.length > 2) plan(Integer.parseInt(a[1]), Integer.parseInt(a[2]));
        else plan(0, 64);
    }

    /** With -Dshots=folder every prize is drawn as well. */
    private static void shoot(String name) throws Exception {
        String to = System.getProperty("shots");
        if (to == null) return;
        DesktopGl.quiet = false;
        d.app.frame(1 / 60f);
        DesktopGl.quiet = true;
        javax.imageio.ImageIO.write(Files.shot(W, H), "png", new java.io.File(to, name + ".png"));
    }

    private static void frames(int n) {
        for (int i = 0; i < n; i++) d.app.frame(1 / 60f);
    }

    private static void plan(int from, int to) throws Exception {
        d = new Desk();
        if (from > 0) d.saved = Tour.save(from + "," + from / 8 + "," + from % 8);
        d.open(W, H);
        String[] all = new Files().text("layouts.txt").trim().split("\n\n");
        int bad = 0;
        long time = 0;
        for (int i = from; i < to; i++) {
            Mind.Answer s = new Mind(new penny.sim.Layout(all[i])).solve(400000, 4000);
            frames(120);
            for (int k = 0; k < 400 && !d.app.showing(i); k++) {
                Thread.sleep(2);
                d.app.frame(1 / 60f);
            }
            if (!d.app.showing(i)) {
                System.out.println("layout " + i + " did not come up by itself: " + d.app.where());
                System.exit(1);
            }
            if (i == from && from > 0) {
                d.tap(W / 2f, H * .92f);
                frames(80);
            }
            int next = 0;
            // What has to be turned before the first step can be tapped before the key is.
            boolean gone = false;
            int f = 0;
            for (; f < 60 * 80 && !d.app.solved(); f++) {
                while (next < s.plan.length && s.plan[next] <= d.app.ticks()) {
                    float[] p = d.app.discAt(s.plan[next + 1]);
                    d.app.touch(App.DOWN, 5, p[0], p[1]);
                    d.app.touch(App.UP, 5, p[0], p[1]);
                    d.app.frame(.0001f);
                    next += 2;
                }
                if (!gone) {
                    gone = true;
                    d.tap(W / 2f, H * .92f);
                }
                d.app.frame(1 / 60f);
            }
            time += f;
            if (!d.app.solved()) {
                System.out.println("layout " + i + " NOT solved by its answer through touch");
                bad++;
                System.exit(1);
            }
            frames(60);
            // A prize waits for a touch.
            for (int k = 0; k < 6 && d.app.prizing(); k++) {
                System.out.println("after " + (i / 8 + 1) + "." + (i % 8 + 1) + " prize " + d.app.where());
                frames(119);
                shoot("prize" + i + "-" + k);
                d.app.frame(1 / 60f);
                d.tap(W / 2f, H * .5f);
                frames(20);
            }
            frames(160);
        }
        frames(60);
        System.out.println("played " + (to - from) + " layouts by touch in " + time / 60 / 60 + " minutes of game time, " + bad + " bad\n" + d.saved);
    }

    private static void wild(int seconds, int seed) {
        Random r = new Random(seed);
        d = new Desk();
        d.saved = Tour.save(r.nextInt(65) + "," + r.nextInt(8) + "," + r.nextInt(8));
        d.open(W, H);
        short[] pcm = new short[1600];
        int touches = 0, longest = 0;
        boolean[] down = new boolean[3];
        for (int i = 0; i < seconds * 60; i++) {
            if (r.nextInt(9) == 0) {
                int id = r.nextInt(3), kind = r.nextInt(14) == 0 ? App.CANCEL : !down[id] ? App.DOWN : r.nextInt(3) == 0 ? App.UP : App.MOVE;
                float x = r.nextFloat() * W, y = r.nextInt(4) == 0 ? H * .92f : r.nextFloat() * H;
                if (kind == App.DOWN) down[id] = true;
                else if (kind == App.UP) down[id] = false;
                else if (kind == App.CANCEL) java.util.Arrays.fill(down, false);
                d.app.touch(kind, id, x, y);
                touches++;
            }
            if (r.nextInt(900) == 0) d.app.back();
            if (r.nextInt(2000) == 0) d.app.background();
            if (r.nextInt(3000) == 0) d.app.created(new DesktopGl());
            if (r.nextInt(2500) == 0) {
                String kept = d.saved;
                Desk n = new Desk();
                n.saved = kept;
                n.open(W, H);
                d = n;
                java.util.Arrays.fill(down, false);
            }
            long t = System.nanoTime();
            d.app.frame(r.nextInt(200) == 0 ? .1f : 1 / 60f);
            longest = Math.max(longest, (int) ((System.nanoTime() - t) / 1000));
            if (i % 2 == 0) d.app.sound.render(pcm, 800);
        }
        System.out.println(touches + " wild touches in " + seconds + " s, nothing broke; ended at " + d.app.where());
    }
}
