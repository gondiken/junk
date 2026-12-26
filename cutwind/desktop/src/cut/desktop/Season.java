package cut.desktop;

import cut.audio.Sound;
import cut.game.*;

/** Plays matches through the touch screen: Season who from to games [level]. who: taps, wiggle, circle, low, over (only the coach's first lesson), beginner, middling, able. */
public final class Season {
    static final int W = 540, H = 1170; static final float U = 54, DT = 1 / 60f;
    static int odd = 3; static float r() { odd = odd * 1103515245 + 12345; return (odd >>> 8 & 0xffff) / 65536f; }

    public static void main(String[] v) {
        String who = v[0]; int from = Integer.parseInt(v[1]), to = Integer.parseInt(v[2]), games = Integer.parseInt(v[3]); int level = v.length > 4 ? Integer.parseInt(v[4]) : 1;
        DesktopGl gl = new DesktopGl(W, H);
        Box box = new Box("done " + from + "\nset 1,1," + level + ",1\n");
        App app = new App(box, new Sound()); app.patient = true; app.resized(W, H); app.created(gl); app.blind = true;
        StringBuilder o = new StringBuilder(String.format("%-9s", who));
        for (int q = from; q < to; q++) {
            int won = 0, lost = 0; float secs = 0;
            for (int g = 0; g < games; g++) {
                app.go(1, q / 5, q);
                Peek.fresh(app, q);
                app.frame(DT);
                int n = Peek.kites(app); odd = g * 77 + q;
                Thumb t = who.equals("beginner") ? new Thumb(n, g + 1, .65f, .45f, .7f, .3f) : who.equals("middling") ? new Thumb(n, g + 1, .38f, .55f, .4f, .1f) : who.equals("able") ? new Thumb(n, g + 1, .24f, .65f, .2f, .03f) : null;
                Pupil over = who.equals("over") ? new Pupil("human") : null; float time = 0; boolean down = false;
                while (app.state() == 1 && time < 240) {
                    if (t != null) t.step(app, DT, U, W, H);
                    else if (over != null) over.step(app, DT, U, W, H);
                    else if (who.equals("taps")) { if (r() < 0.05f) { float x = r() * W, y = (.12f + .8f * r()) * H; app.touch(0, 1, x, y); if (r() < .5) app.touch(1, 1, x + (r() - .5f) * 200, y + (r() - .5f) * 200); app.touch(2, 1, x, y); } }
                    else {
                        float a = time * (who.equals("circle") ? 7 : 9), x = 5 + 2.2f * (float) Math.sin(a), y = 5 + (who.equals("circle") ? 2 * (float) Math.cos(a) : who.equals("low") ? -1.5f + time % 4 * -.3f : 0.3f * (float) Math.sin(a * .31f));
                        if (who.equals("wiggle") && time < 1.5f) x = 5 + time * 2;
                        app.touch(down ? 1 : 0, 1, x * U, H - y * U); down = true;
                    }
                    app.frame(DT); time += DT;
                }
                if (app.state() == 1) { } else if (Peek.won(app, 0) > Peek.won(app, 1)) won++; else lost++;
                secs += time; if (down) app.touch(2, 1, 0, 0);
            }
            o.append(String.format(" %d:%d/%d(%.0fs)", q, won, games, secs / games));
        }
        System.out.println(o);
    }
}
