package cut.game;

import cut.audio.Sound;
import cut.desktop.Box;
import cut.desktop.DesktopGl;
import cut.sim.Duel;
import cut.sim.Kite;

/**
 * Truth who(beginner|middling|able|taps|sides|hold) from to games: plays matches and checks the reasons the game gives against what can be seen strand by strand:
 * who was higher, where the lines met, whether the finger was down and whether the rival's eyes were shut. Prints given / true for each reason.
 */
public final class Truth {
    public static void main(String[] v) {
        final int W = 540, H = 1170;
        String who = v[0];
        App a = new App(new Box("set 1,1,1,1\n"), new Sound());
        a.patient = true;
        a.resized(W, H);
        a.created(new DesktopGl(W, H));
        a.blind = true;
        int[] given = new int[Why.ALL], right = new int[Why.ALL], tips = new int[Why.ALL];
        int looks = 0, matches = 0, k = 0;
        for (int g = 0; g < Integer.parseInt(v[3]); g++) for (int r = Integer.parseInt(v[1]); r < Integer.parseInt(v[2]); r++) {
            Peek.fresh(a, r);
            java.util.Arrays.fill(a.save.told, 0);
            Match m = a.match();
            Thumb t = who.equals("able") ? new Thumb(m.n, g * 7 + r, .2f, .9f, .15f, .05f) : who.equals("middling") ? new Thumb(m.n, g * 7 + r, .4f, .7f, .4f, .15f) : new Thumb(m.n, g * 7 + r, .65f, .45f, .7f, .3f);
            float s = 0, next = .3f;
            float[] left = new float[m.n];
            // Signs, for each strand of the kite in the air: they above, low on the line, finger down, eyes shut.
            int n0 = 0, up0 = 0, low0 = 0, hold0 = 0, shut0 = 0, n1 = 0, up1 = 0, low1 = 0, was = -1;
            matches++;
            while (a.state() == 1 && s < 240) {
                if (who.equals("hold")) {
                    // Drags slowly about and never lets go.
                    a.touch(s == 0 ? 0 : 1, 1, 270 + 150 * (float) Math.sin(s * 0.9f + 2 * (float) Math.sin(s * 0.37f)), H - 400 - 150 * (float) Math.sin(s * 0.53f));
                } else if (who.equals("taps") || who.equals("sides")) {
                    if (s > next) { boolean e = who.equals("sides"); next = s + .37f; float x = e ? k++ % 2 == 0 ? 80 : 460 : (float) (Math.random() * W), y = e ? H - 486 : (float) (Math.random() * H); a.touch(0, 1, x, y); a.touch(2, 1, x, y); }
                } else t.step(a, 1 / 60f, 54, W, H);
                Duel d = m.d;
                Kite me = d.kites[0];
                boolean down = m.held(), shut = m.known() > 0.5f;
                if (m.state == Match.RISE) { n0 = up0 = low0 = hold0 = shut0 = n1 = up1 = low1 = 0; for (int i = 0; i < m.n; i++) left[i] = d.kites[i].strands; }
                float[] ys = new float[m.n];
                for (int i = 0; i < m.n; i++) ys[i] = d.kites[i].y;
                a.frame(1 / 60f);
                s += 1 / 60f;
                for (int i = 0; i < m.n; i++) if (m.state == Match.FIGHT || m.state == Match.FALL && was == Match.FIGHT) if (d.kites[i].strands < left[i]) {
                    left[i] = d.kites[i].strands;
                    if (i == 0) {
                        int q = 1;
                        for (int j = 1; j < m.n; j++) if (d.hurtA[j] > d.hurtA[q]) q = j;
                        n0++;
                        if (ys[q] > ys[0]) up0++;
                        if (d.fromA[q] > me.glassEnd() - 0.4f) low0++;
                        if (down) hold0++;
                        if (shut) shut0++;
                    } else { n1++; if (ys[0] > ys[i]) up1++; if (d.fromB[i] > d.kites[i].glassEnd() - 0.4f) low1++; }
                }
                if (m.state == Match.FALL && was == Match.FIGHT) {
                    int w = m.reason;
                    given[w]++;
                    if (w == Why.OVER && up1 * 2 >= n1 || w == Why.LOW && low1 * 2 >= n1 || w == Why.HELD && hold0 * 2 >= n0 || w == Why.THEY_ABOVE && up0 * 2 >= n0 || w == Why.READ && shut0 * 2 >= n0 || w == Why.THEY_LOW && low0 * 2 >= n0) right[w]++;
                }
                if (m.state == Match.LOOK && was != Match.LOOK) looks++;
                was = m.state;
            }
            if (a.state() == 3) tips[a.save.tip]++;
        }
        StringBuilder o = new StringBuilder(who + " " + matches + " matches, looks back " + looks + ":");
        for (int i = 0; i < Why.ALL; i++) o.append("  ").append(i == 0 ? "no reason" : Why.WORDS[i]).append(' ').append(given[i]).append(i == 0 ? "" : "/" + right[i]).append(tips[i] > 0 ? " tip " + tips[i] : "");
        System.out.println(o);
    }
}
