package heist.desktop;

import heist.game.*;
import java.util.Random;

/** Random fingers, all over the game: Monkey seed seconds-of-real-time. Says what broke, with the last touches, and saves progress and starts again now and then. */
public final class Monkey {
    static String saved;
    static App fresh() { App a = new App(new Platform() { public byte[] file(String n) { return Desk.FILES.file(n); } public String load() { return saved; } public void save(String t) { saved = t; } public void tick(float s) { } public void exit() { } }); DesktopGl gl = new DesktopGl(1080, 2160); gl.skip = true; a.created(gl); a.resized(1080, 2160); a.insets(70, 40); a.foreground(); return a; }
    public static void main(String[] v) throws Exception {
        long seed = Long.parseLong(v[0]), end = System.currentTimeMillis() + 1000L * Integer.parseInt(v[1]); Random r = new Random(seed); StringBuilder m = new StringBuilder("marks="); for (int i = 0; i < 48; i++) m.append(i > 0 ? "," : "").append(r.nextInt(3) > 0 || i < 6 ? 7 : 1); saved = m + "\ncards=65535"; App a = fresh(); double t = 0; String[] last = new String[14]; int n = 0, starts = 1; long frames = 0;
        try { while (System.currentTimeMillis() < end) {
            float x = r.nextFloat() * 1080, y = r.nextInt(3) == 0 ? 1700 + r.nextFloat() * 460 : r.nextFloat() * 2160; int k = r.nextInt(40); last[n++ % last.length] = k + "@" + (int) x + "," + (int) y;
            if (k == 0) { a.back(); } else if (k == 1 && r.nextInt(4) == 0) { a = fresh(); starts++; } else { a.touch(App.DOWN, 0, x, y, t); int steps = k < 14 ? 0 : r.nextInt(14); boolean two = r.nextInt(12) == 0; if (two) a.touch(App.DOWN, 1, r.nextFloat() * 1080, r.nextFloat() * 2160, t); for (int i = 0; i < steps; i++) { x += (r.nextFloat() - .5f) * 420; y += (r.nextFloat() - .5f) * 300; a.touch(App.MOVE, two && r.nextBoolean() ? 1 : 0, x, y, t); int hold = r.nextInt(6) == 0 ? 40 : 2; for (int q = 0; q < hold; q++) { a.frame(.04f, t += .04); frames++; } } if (two) a.touch(App.UP, 1, x, y, t); a.touch(r.nextInt(30) == 0 ? App.CANCEL : App.UP, 0, x, y, t); }
            int wait = r.nextInt(8) == 0 ? 120 : 4; for (int q = 0; q < wait; q++) { a.frame(r.nextInt(50) == 0 ? .3f : .04f, t += .04); frames++; } } }
        catch (Throwable e) { StringBuilder b = new StringBuilder(); for (int i = 0; i < last.length; i++) b.append(last[(n + i) % last.length]).append(' '); System.out.println("BROKE after " + n + " touches: " + b); e.printStackTrace(System.out); return; }
        System.out.println("seed " + seed + ": " + n + " touches, " + frames + " frames, " + starts + " starts, nothing broke; " + saved.split("\n").length + " lines saved");
    }
}
