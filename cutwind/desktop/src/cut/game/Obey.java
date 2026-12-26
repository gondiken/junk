package cut.game;

import cut.audio.Sound;
import cut.desktop.Box;
import cut.desktop.DesktopGl;
import cut.sim.Duel;
import cut.sim.Kite;

/**
 * Obey width height delay speed: takes the lessons knowing nothing but what each card says, some time after it appears, six times over.
 * Prints how it went, and how many words were gone within 0.7 s; "climb" must never stand there while the line is being cut.
 */
public final class Obey {
    private static float gx, gy;
    private static boolean lift;

    /** What a pupil makes of a card: a way to drag, or lifting the finger. */
    private static void follow(String card, Drill l, Kite me, float t) {
        gx = gy = 0;
        lift = card.equals("Let go!") || card.startsWith("Loose");
        if (card.startsWith("Fly above") || card.contains("climb!") || card.contains("Higher")) gy = 1;
        else if (card.startsWith("Now fly across") || card.contains("pull across") || card.startsWith("Swing over")) gx = Math.sin(t * 2) > -0.6 ? 1 : -1;
        else if (card.startsWith("Now come down")) gy = -1;
        else if (card.startsWith("Fly to the ghost")) {
            if (l.aimX < 0) return;
            float dx = l.aimX - me.x, dy = l.aimY - me.y, far = Math.max(1, (float) Math.sqrt(dx * dx + dy * dy));
            gx = dx / far;
            gy = dy / far;
        } else if (card.startsWith("Swing left") || card.startsWith("The same")) gx = Math.sin(t * 6) > 0 ? 1 : -1;
        else if (card.startsWith("Color cuts")) gx = Math.sin(t * 3) > 0 ? 1 : -1;
        else if (card.startsWith("Fly a new") || card.contains("Change")) {
            gy = Math.sin(t * 1.3) > -0.5 ? 1 : -1;
            gx = 0.6f * (float) Math.sin(t * t * 0.31f);
        } else {
            gx = 0.4f * (float) Math.sin(t * 1.7f);
            gy = 0.2f * (float) Math.sin(t * 1.1f);
        }
    }

    public static void main(String[] v) {
        final int W = Integer.parseInt(v[0]), H = Integer.parseInt(v[1]);
        final float late = Float.parseFloat(v[2]), speed = Float.parseFloat(v[3]), U = Math.min(W / 10f, H / 17.5f), DT = 1 / 60f;
        DesktopGl gl = new DesktopGl(W, H);
        for (int kind = Drill.ABOVE; kind < Drill.COUNT; kind++) {
            StringBuilder o = new StringBuilder(Drill.NAME[kind] + ":");
            int brief = 0, words = 0, wrong = 0;
            for (int turn = 0; turn < 6; turn++) {
                App a = new App(new Box("done 6\nset 1,1,1,1\n"), new Sound());
                a.patient = true;
                a.insets(0.35f * U, 0.2f * U);
                a.resized(W, H);
                a.created(gl);
                a.blind = true;
                a.lesson(kind);
                String card = "", known = "";
                float since = 0, x = 5, y = 5, s = 0;
                boolean down = false;
                int id = 1;
                for (; a.state() == 1 && s < 100; s += DT) {
                    Match m = a.match();
                    Kite me = m.d.kites[0];
                    String now = m.drill.words == null ? "" : m.drill.words;
                    if (!now.equals(card)) {
                        if (card.length() > 0) { words++; if (s - since < 0.7f) brief++; }
                        card = now;
                        since = s;
                    }
                    if (s - since > late + turn * 0.07f) known = now;
                    if (m.state == Match.FIGHT && now.contains("climb!") && m.d.cross[1] && m.d.hurtA[1] > 0.12f) wrong++;
                    follow(known, m.drill, me, s + turn * 0.3f);
                    if (m.state != Match.FIGHT || lift) {
                        if (down) a.touch(App.UP, id, x * U, H - y * U);
                        down = false;
                    } else if (!down) {
                        x = gx > 0.9f ? 3 : 5;
                        y = gy > 0 ? 3 : gy < 0 ? 9 : 5;
                        a.touch(App.DOWN, ++id, x * U, H - y * U);
                        down = true;
                    } else {
                        x += gx * speed * DT;
                        y += gy * speed * DT;
                        down = x > 0.4f && x < 9.6f && y > 1 && y < 13;
                        a.touch(down ? App.MOVE : App.UP, id, x * U, H - y * U);
                    }
                    a.frame(DT);
                }
                o.append(String.format(" %d/%d %.0fs", a.match().drill.good, a.match().drill.need, s));
            }
            System.out.println(o + " | brief words " + brief + " of " + words + ", climb while cut " + wrong);
        }
    }
}
