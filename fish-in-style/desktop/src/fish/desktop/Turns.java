package fish.desktop;

import fish.game.*;
import fish.sim.*;

/** How often fish change their mind in the middle of a turn, and how far a nose jumps between two frames. */
public final class Turns {
    public static void main(String[] a) {
        float width = a.length > 0 ? Float.parseFloat(a[0]) : 6.8f;
        for (int n = 0; n < Journey.COUNT; n++) {
            Pond p = new Pond(Journey.water(n, 0), width);
            Robot r = new Robot(Robot.GOOD, 5);
            float[] want = new float[p.fish.length], nx = new float[p.fish.length], last = new float[p.fish.length];
            int turns = 0, quick = 0;
            float far = 0;
            for (int k = 0; k < 90 * 60 && p.over == 0; k++) {
                r.play(p, 1 / 60f);
                p.step(1 / 60f);
                for (int i = 0; i < want.length; i++) {
                    Fish f = p.fish[i];
                    if (f.wantFace != want[i]) {
                        if (k > 0) { turns++; if (p.time - last[i] < 0.6f) quick++; }
                        want[i] = f.wantFace;
                        last[i] = p.time;
                    }
                    if (k > 0 && a.length > 1 && U.abs(f.noseX() - nx[i]) > 0.35f) System.out.printf("  %.2f %s state %d by %d step %.2f face %.2f pitch %.2f at %.1f %.1f rod %d t %.2f vx %.1f roll %.2f air %b%n", p.time, f.kind.name, f.state, f.by, f.noseX() - nx[i], f.face, f.pitch, f.x, f.y, p.tackle[f.by].state, p.tackle[f.by].t, f.vx, f.roll, f.airborne);
                    if (k > 0 && f.state != Fish.LANDED && f.state != Fish.EATEN) far = Math.max(far, U.abs(f.noseX() - nx[i]));
                    nx[i] = f.noseX();
                }
            }
            System.out.printf("water %2d: %3d turns, %2d taken back at once, longest step of a nose %.2f%n", n + 1, turns, quick, far);
        }
    }
}
