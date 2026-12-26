package sis.desktop;

import java.util.Random;
import sis.game.App;

/** Fingers gone wild: Storm seed seconds. Random touches with up to four fingers, the back key, turned screens and lost drawing surfaces. Fails on any crash, on a place that is not a number and on a game that no longer answers. */
public final class Storm {
    public static void main(String[] a) throws Exception {
        long seed = Long.parseLong(a[0]); Random r = new Random(seed); Tour.start(new String[]{"-", "400", "860"}, seed % 2 == 0 ? "won=" + r.nextInt(37) : null);
        float w = 400, h = 860; float[][] f = new float[4][]; long end = System.currentTimeMillis() + Long.parseLong(a[1]) * 1000; int n = 0, stops = 0, ends = 0; String was = ""; int same = 0; java.util.Set<String> seen = new java.util.TreeSet<String>(); short[] buf = new short[1600];
        while (System.currentTimeMillis() < end) {
            Tour.gl.skip = n % 50 != 0;
            for (int i = 0; i < 4; i++) {
                if (f[i] == null) { if (r.nextInt(i == 0 ? 14 : 120) == 0) { f[i] = new float[]{r.nextFloat() * w, r.nextInt(2) == 0 ? h - r.nextFloat() * 0.2f * h : r.nextFloat() * h, 0, 0}; f[i][2] = r.nextFloat() * w; f[i][3] = r.nextFloat() * h; Tour.app.touch(App.DOWN, i, f[i][0], f[i][1], Tour.clock); } }
                else { f[i][0] += (f[i][2] - f[i][0]) * 0.1f; f[i][1] += (f[i][3] - f[i][1]) * 0.1f; if (r.nextInt(3) > 0) Tour.app.touch(App.MOVE, i, f[i][0], f[i][1], Tour.clock); if (r.nextInt(25) == 0) { Tour.app.touch(r.nextInt(20) == 0 ? App.CANCEL : App.UP, i, f[i][0], f[i][1], Tour.clock); f[i] = null; } }
            }
            int q = r.nextInt(6000); if (q >= 12 && q < 18) Tour.app.openLesson(r.nextInt(6)); if (q == 18) Tour.app.openSchool(); if (q < 2) Tour.app.back(); if (q == 3) { Tour.app.created(Tour.gl); } if (q == 4) { h = 500 + r.nextInt(400); Tour.app.resized((int) w, (int) h); } if (q == 5) { Tour.app.background(); Tour.app.foreground(); } if (q >= 6 && q < 12) Tour.app.open(new int[]{r.nextInt(36), 100 + r.nextInt(6), 200 + r.nextInt(6)}[r.nextInt(3)]);
            Tour.step(); if (n % 2 == 0) Tour.app.sound.render(buf, 800); n++; String now = Tour.app.where(); seen.add(now.replaceAll("^(\\S+ -?\\d+).*", "$1")); if (now.contains("result 1") && !was.contains("result 1")) stops++; if (now.contains("result 2") && !was.contains("result 2")) ends++; if (now.contains("NaN")) throw new RuntimeException(now); same = now.equals(was) ? same + 1 : 0; was = now;
            if (same > 60 * 200) throw new RuntimeException("stuck at " + now);
        }
        System.out.println("storm " + seed + ": " + n + " frames, " + stops + " won, " + ends + " lost, seen " + seen);
    }
}
