package knot.desktop;

import java.awt.image.BufferedImage;
import java.util.List;
import java.util.Random;
import knot.game.App;
import knot.game.Play;
import knot.sim.Caddie;

/** Plays with a finger that is not quite sure of itself. */
final class Robot {
    private final Random r;

    Robot(int seed) { r = new Random(seed); }

    /** Waits until it may aim; false if the match is over first. */
    static boolean ready(App app, DesktopGl gl) {
        for (int i = 0; i < 60 * 90; i++) {
            if (app.screen() != 0) return false;
            if (app.shut() == 0 && app.play.phase == Play.AIM && app.play.time > 0.5f) return true;
            gl.skip = true;
            app.frame(1 / 60f);
        }
        throw new RuntimeException("stuck in phase " + app.play.phase + " ball " + app.play.me.ball.state + " " + app.play.them.ball.state);
    }

    void shots(App app, DesktopGl gl, float k, int n, float err, List<BufferedImage> film) throws InterruptedException {
        for (int s = 0; s < n; s++) {
            if (!ready(app, gl)) return;
            Play p = app.play;
            Caddie.Plan q = new Caddie(p.hole).find(p.me.ball.x, p.me.ball.z, 1);
            for (int i = 0; i < 4 && p.club != q.club; i++) p.change();
            float[] f = p.fingers(q.dir, q.power);
            f[0] += r.nextGaussian() * err; f[1] += r.nextGaussian() * err;
            float x = 200 + 30 * (r.nextFloat() - 0.5f), y = p.screenY() + 12;
            if (film != null) film.add(Tour.shot(app, gl));
            app.touch(App.DOWN, 0, x * k, y * k);
            for (int i = 1; i <= 24; i++) {
                float t = Math.min(1, i / 18f), w = (float) Math.sin(t * Math.PI) * err;
                app.touch(App.MOVE, 0, (x + f[0] * t + w) * k, (y + f[1] * t) * k);
                Tour.run(app, gl, 0.017f);
            }
            Tour.run(app, gl, 0.3f);
            if (film != null) film.add(Tour.shot(app, gl));
            app.touch(App.UP, 0, (x + f[0]) * k, (y + f[1]) * k);
            Tour.run(app, gl, 1.2f);
            if (film != null) film.add(Tour.shot(app, gl));
        }
    }
}
