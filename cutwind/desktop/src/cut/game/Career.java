package cut.game;

import cut.audio.Sound;
import cut.desktop.Box;
import cut.desktop.DesktopGl;
import java.util.Random;

/** Plays from the first launch on, keeping gear and the help after losses: Career taps|sides|circle|slow|strokes|eight|over|beginner seed minutes (slow is a wide circle every two seconds, over does only what the coach's first lesson teaches). Prints the tries each rival took. */
public final class Career {
    public static void main(String[] v) {
        final int W = 540, H = 1170;
        final float U = 54, DT = 1 / 60f;
        String who = v[0];
        int seed = Integer.parseInt(v[1]), tries = 0, all = 0;
        App a = new App(new Box("set 1,1,1,1\n"), new Sound());
        a.patient = true;
        a.resized(W, H);
        a.created(new DesktopGl(W, H));
        a.blind = true;
        Random r = new Random(seed);
        float total = 0;
        StringBuilder o = new StringBuilder(who + ":");
        while (a.done() < Rivals.ALL && total < Float.parseFloat(v[2]) * 60) {
            int d = a.done(), k = 0;
            a.go(1, d / 5, d);
            tries++;
            all++;
            Thumb thumb = who.equals("beginner") ? new Thumb(a.match().n, all + seed, .65f, .45f, .7f, .3f) : null;
            Pupil over = who.startsWith("over") ? new Pupil(who.equals("over") ? "idea" : who.equals("over4") ? "human" : "slow") : null;
            float t = 0, next = .3f;
            while (a.state() == 1 && t < 240) {
                if (thumb != null) thumb.step(a, DT, U, W, H);
                else if (over != null) over.step(a, DT, U, W, H);
                else if (who.equals("circle") || who.equals("slow")) {
                    float q = t * (who.equals("slow") ? 3 : 7), g = who.equals("slow") ? 3 : 2.1f;
                    a.touch(t == 0 ? App.DOWN : App.MOVE, 1, (5 + g * (float) Math.sin(q)) * U, H - (5 + g * (float) Math.cos(q)) * U);
                }
                else if (who.equals("strokes") || who.equals("eight")) {
                    float q = 2.5f * t + 0.5f * (float) Math.sin(t * 0.6f), e = who.equals("eight") ? 2.1f * (float) Math.sin(2 * q) : 0;
                    a.touch(t == 0 ? App.DOWN : App.MOVE, 1, (5 + e) * U, H - (6 + 4 * (float) Math.sin(q)) * U);
                }
                else if (t > next) {
                    boolean sides = who.equals("sides");
                    float x = sides ? k++ % 2 == 0 ? 1.5f : 8.5f : .6f + 8.8f * r.nextFloat(), y = sides ? 9 : 2 + 15 * r.nextFloat();
                    next = t + (sides ? .37f : .25f + .5f * r.nextFloat());
                    a.touch(App.DOWN, 1, x * U, H - y * U);
                    a.touch(App.UP, 1, x * U, H - y * U);
                }
                a.frame(DT);
                t += DT;
            }
            a.touch(App.UP, 1, 0, 0);
            total += t;
            if (a.done() > d) { o.append(" ").append(d).append(":").append(tries); tries = 0; }
        }
        System.out.println(o + " | beaten " + a.done() + " in " + (int) (total / 60) + " minutes, " + all + " matches");
    }
}
