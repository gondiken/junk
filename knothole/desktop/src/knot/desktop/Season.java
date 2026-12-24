package knot.desktop;

import knot.audio.Sound;
import knot.game.*;

/**
 * A robot with an unsteady finger plays real matches through real touches: Season first last error level.
 * Shows who won, the strokes it took and how long a match lasts.
 */
public final class Season {
    public static void main(String[] a) throws Exception {
        int from = Integer.parseInt(a[0]), to = Integer.parseInt(a[1]), level = Integer.parseInt(a[3]);
        float err = Float.parseFloat(a[2]);
        DesktopGl gl = new DesktopGl(120, 260);
        gl.skip = true;
        int won = 0;
        for (int m = from; m <= to; m++) {
            Desk desk = new Desk();
            StringBuilder w = new StringBuilder("won=");
            for (int i = 0; i < 32; i++) w.append(i < m ? '1' : '0');
            desk.saved = w + "\nset=0,0,0," + level + ",9,9," + m + ",0,0,0," + m + ",0\n";
            App app = new App(desk, new Sound(desk.asset("sounds.bin")));
            app.created(gl);
            app.resized(120, 260);
            app.insets(20, 10);
            Robot r = new Robot(m * 31 + 7);
            StringBuilder s = new StringBuilder();
            Play last = null;
            int shots = 0;
            while (true) {
                if (!Robot.ready(app, gl)) break;
                if (app.play != last) { if (last != null) s.append(' ').append(last.me.strokes).append(':').append(last.them.strokes); last = app.play; }
                r.shots(app, gl, 0.3f, 1, err, null);
                if (++shots > 60) throw new RuntimeException("match " + m + " never ends");
            }
            s.append(' ').append(last.me.strokes).append(':').append(last.them.strokes);
            boolean mine = app.save.won[m];
            if (mine) won++;
            System.out.printf("%2d %-10s %s %-22s %3.0f s%n", m, Rival.NAMES[Rival.face(m)], mine ? "won " : "lost", s, app.clock());
        }
        System.out.println("won " + won + " of " + (to - from + 1));
    }
}
