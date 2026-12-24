package penny.desktop;

import java.util.Random;
import penny.game.App;

/**
 * Plays through the touch screen only.
 * ./run.sh Hands plan [first last]: from an empty save, taps the proven answer of every layout and checks prizes and progress.
 * ./run.sh Hands fine: small things that must not go wrong, such as a finger that rests while a layout is won.
 * ./run.sh Hands wild seconds seed: touches anything anywhere and checks that nothing breaks.
 */
final class Hands {
    static final int W = 1080, H = 2340;
    static Desk d;

    public static void main(String[] a) throws Exception {
        System.loadLibrary("glshim");
        DesktopGl.init(W, H);
        DesktopGl.quiet = true;
        if (a[0].equals("fine")) fine();
        else if (a[0].equals("wild")) wild(Integer.parseInt(a[1]), Integer.parseInt(a[2]));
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

    private static void begin(String save) {
        d = new Desk();
        d.saved = Tour.save(save);
        d.open(W, H);
        frames(30);
        d.tap(W / 2f, H * .92f);
        frames(60);
    }

    private static void check(String what, boolean good) {
        System.out.println((good ? "ok    " : "WRONG ") + what);
        if (!good) wrong++;
    }

    private static int wrong;
    private static final int WAIT = 0, RUN = 1, BACK = 3, HOME = 4;

    private static void down(int id, float x, float y) {
        d.app.touch(App.DOWN, id, x, y);
        frames(1);
    }

    private static void up(int id, float x, float y) {
        d.app.touch(App.UP, id, x, y);
        frames(1);
    }

    private static void drag(int id, float x, float y, float tx, float ty) {
        for (int i = 1; i <= 12; i++) {
            d.app.touch(App.MOVE, id, x + (tx - x) * i / 12, y + (ty - y) * i / 12);
            frames(1);
        }
    }

    private static void pinch() {
        down(1, 500, 1000);
        down(2, 580, 1000);
        for (int i = 1; i <= 20; i++) {
            d.app.touch(App.MOVE, 1, 500 - i * 8, 1000);
            d.app.touch(App.MOVE, 2, 580 + i * 8, 1000);
            frames(1);
        }
        up(1, 340, 1000);
        up(2, 740, 1000);
    }

    /** Wins the layout it stands at; the hook runs just before the last train is home. */
    private static void win(int layout, Runnable late) {
        String[] all = new Files().text("layouts.txt").trim().split("\n\n");
        Mind.Answer s = new Mind(new penny.sim.Layout(all[layout])).solve(400000, 4000);
        int next = 0;
        boolean gone = false;
        for (int f = 0; f < 60 * 80 && !d.app.solved(); f++) {
            while (next < s.plan.length && s.plan[next] <= d.app.ticks()) {
                float[] p = d.app.discAt(s.plan[next + 1]);
                d.app.touch(App.DOWN, 5, p[0], p[1]);
                d.app.touch(App.UP, 5, p[0], p[1]);
                d.app.frame(.0001f);
                next += 2;
            }
            if (!gone) d.tap(W / 2f, H * .92f);
            gone = true;
            if (late != null && d.app.ticks() >= s.ticks - 8) {
                late.run();
                late = null;
            }
            frames(1);
        }
    }

    private static void fine() {
        final float kx = W / 2f, ky = H * .92f;
        begin("2,0,2");
        d.tap(kx, ky);
        frames(60);
        down(1, kx, ky);
        frames(10);
        up(1, kx, ky);
        check("a short tap on the key costs nothing", d.app.mode() == RUN && d.app.clean());
        down(1, kx, ky);
        frames(30);
        check("a held key winds back", d.app.mode() == BACK);
        up(1, kx, ky);
        check("letting go stops it", d.app.mode() == WAIT);
        d.tap(kx, ky);
        frames(20);
        d.app.background();
        frames(5);
        check("putting the phone away stops the trains", d.app.mode() == WAIT);

        for (int way = 0; way < 3; way++) {
            begin("2,0,2");
            final int w = way;
            final float x = way == 0 ? kx : W * .5f, y = way == 0 ? ky : way == 1 ? H * .5f : H * .27f;
            win(2, new Runnable() {
                @Override
                public void run() { down(3, x, y); }
            });
            frames(200);
            for (int k = 0; k < 4 && d.app.prizing(); k++) d.tap(W / 2f, H * .5f);
            up(3, x, y);
            for (int k = 0; k < 600 && !d.app.showing(3); k++) {
                sleep();
                frames(1);
            }
            boolean good = d.app.showing(3);
            float[] p = d.app.discAt(0);
            d.tap(p[0], p[1]);
            frames(5);
            good &= d.app.mode() == WAIT;
            drag(6, 300, 900, 600, 1300);
            good &= d.app.zoom() == 1;
            d.tap(kx, ky);
            frames(60);
            check("a finger that rested during a win (" + way + ") changes nothing in the next layout", good && d.app.mode() == RUN && d.app.clean());
        }

        begin("2,0,2");
        win(2, null);
        d.app.back();
        frames(3);
        check("a win counts when the player leaves at once", d.saved.startsWith("done 212") || d.saved.startsWith("done 222"));

        begin("2,0,2");
        win(2, null);
        for (int f = 0; f < 200; f++) frames(1);
        for (int k = 0; k < 4 && d.app.prizing(); k++) {
            d.tap(kx, H * .5f);
            frames(3);
        }
        d.tap(W * .078f, H * .062f);
        frames(90);
        check("the arrow right after a prize leads to the table", d.app.where().contains("screen 0") && d.app.where().contains("world 1 layout 4"));

        d = new Desk();
        d.saved = Tour.save("40,3,7");
        d.open(W, H);
        frames(60);
        String at = d.app.where();
        for (int i = 0; i < 3; i++) {
            down(1, 300, 900);
            drag(1, 300, 900, 700, 900);
            up(1, 700, 900);
            frames(4);
        }
        d.tap(kx, ky);
        for (int k = 0; k < 400 && d.app.where().contains("screen 0"); k++) {
            sleep();
            frames(1);
        }
        frames(20);
        check("three quick swipes and the key: all count (" + at + " to " + d.app.where() + ")", d.app.where().contains("world 1") && d.app.where().contains("screen 1"));

        begin("40,3,7");
        pinch();
        float z = d.app.zoom();
        check("two fingers zoom", z > 1.5f && d.app.mode() == WAIT);
        frames(60);
        check("and it stays so", d.app.zoom() == z);
        for (int i = 0; i < 3; i++) {
            float[] p = d.app.discAt(i);
            int was = d.app.disc(i);
            down(1, p[0], p[1]);
            check("a disc turns at the touch " + i, d.app.disc(i) != was);
            drag(1, p[0], p[1], p[0] + 150, p[1] + 90);
            up(1, p[0] + 150, p[1] + 90);
            check("but not when the finger moves the board " + i, d.app.disc(i) == was);
        }
        for (int i = 0; i < 2; i++) {
            down(1, 540, 330);
            drag(1, 540, 330, 640, 330);
            up(1, 640, 330);
        }
        frames(60);
        check("quick moves do not zoom out", d.app.zoom() == z);

        begin("40,3,7");
        float[] p = d.app.discAt(0), q = d.app.discAt(1);
        int a = d.app.disc(0), b = d.app.disc(1);
        down(1, p[0], p[1]);
        frames(50);
        down(2, q[0], q[1]);
        for (int i = 1; i < 20; i++) {
            d.app.touch(App.MOVE, 1, p[0] - i * 6, p[1] - i * 6);
            d.app.touch(App.MOVE, 2, q[0] + i * 6, q[1] + i * 6);
            frames(1);
        }
        check("a pinch that starts on two discs turns neither", d.app.disc(0) == a && d.app.disc(1) == b && d.app.zoom() != 1);

        for (int way = 0; way < 2; way++) {
            begin("1,0,1");
            win(1, new Runnable() {
                @Override
                public void run() { pinch(); }
            });
            boolean large = d.app.zoom() > 1.5f;
            if (way == 1) d.app.back();
            float before = d.app.zoom(), most = 0;
            for (int f = 0; f < 400; f++) {
                frames(1);
                most = Math.max(most, before - d.app.zoom());
                before = d.app.zoom();
            }
            check("moving on while zoomed is one smooth move " + way, large && before == 1 && most < .4f);
        }
        // A disc with a train on it only promises to turn; a pinch takes that back too.
        int kept = 0, promised = 0;
        for (int layout = 0; layout < 24; layout += 3) {
            begin(layout == 0 ? "0,0,0" : layout + ",0," + layout);
            d.tap(kx, ky);
            for (int f = 0; f < 500 && d.app.mode() == RUN; f++) {
                frames(1);
                int busy = d.app.busy();
                if (busy < 0) continue;
                p = d.app.discAt(busy);
                down(1, p[0], p[1]);
                boolean due = d.app.due(busy);
                if (due) promised++;
                down(2, 900, 700);
                for (int i = 1; i < 8; i++) {
                    d.app.touch(App.MOVE, 1, p[0] - i * 9, p[1]);
                    d.app.touch(App.MOVE, 2, 900 + i * 9, 700);
                }
                frames(1);
                if (due && !d.app.due(busy)) kept++;
                break;
            }
        }
        check("a pinch on a disc with a train leaves no turn behind (" + kept + " of " + promised + ")", promised > 3 && kept == promised);
        System.out.println(wrong == 0 ? "all fine" : wrong + " WRONG");
        System.exit(wrong);
    }

    private static void sleep() {
        try {
            Thread.sleep(2);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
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
