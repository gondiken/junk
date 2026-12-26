package dive.desktop;

import dive.game.*;
import dive.sim.*;

/** Taps on the cards before a level and between dives, at every moment: none may cost a dive, and a finger that stays must crouch. */
public final class Taps {
    public static void main(String[] a) {
        int bad = 0, all = 0;
        Tour t = new Tour(200, 430, null);
        for (int between = 0; between < 2; between++) for (int first = 0; first < 150; first += 7) for (int gap = 7; gap < 25; gap += 4) {
            for (int i = 0; i < 160; i++) step(t);
            t.app.jump(App.HOME, -1);
            step(t);
            if (between == 0) t.tap(0.5f, 0.86f);
            else {
                t.app.jump(App.PLAY, 1);
                t.dive(1, 0.5f, 0, 0, 9, false);
                for (int i = 0; i < 900 && t.app.play.state != Play.TURN; i++) step(t);
            }
            for (int i = 0; i < first; i++) step(t);
            // Two short taps, and then nothing.
            for (int q = 0; q < 2; q++) {
                boolean covered = q == 0 && (between == 0 ? t.app.screen != App.PLAY || t.app.covered() : t.app.play.carded());
                if (q == 0 && !covered) break;
                t.app.touch(App.DOWN, 0, 120, 250);
                for (int i = 0; i < 5; i++) step(t);
                t.app.touch(App.UP, 0, 120, 250);
                for (int i = 0; i < gap; i++) step(t);
                if (q == 1) all++;
            }
            for (int i = 0; i < 40; i++) step(t);
            if (t.app.screen == App.PLAY && t.app.play.me.state != Dive.READY) bad++;
        }
        int held = 0, tries = 0;
        for (int first = 0; first < 120; first += 10) {
            for (int i = 0; i < 160; i++) step(t);
            t.app.jump(App.HOME, -1);
            step(t);
            t.tap(0.5f, 0.86f);
            for (int i = 0; i < first; i++) step(t);
            t.app.touch(App.DOWN, 0, 120, 250);
            for (int i = 0; i < 160 && t.app.play.me.state != Dive.LOAD; i++) step(t);
            for (int i = 0; i < 25; i++) step(t);
            t.app.touch(App.UP, 0, 120, 250);
            step(t);
            step(t);
            tries++;
            if (t.app.play.me.state == Dive.AIR) held++;
        }
        System.out.println("Taps: " + bad + " of " + all + " double taps cost a dive; " + held + " of " + tries + " held fingers leapt");
        if (bad > 0 || held < tries) System.exit(1);
    }

    private static void step(Tour t) {
        t.gl.skip = true;
        t.app.frame(1 / 60f);
    }
}
