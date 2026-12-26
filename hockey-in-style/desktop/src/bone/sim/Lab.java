package bone.sim;

/** Computer against computer, to see whether matches look like hockey: Lab [matches]. */
public final class Lab {
    public static final String[] WHAT = {"pass", "shot", "catch", "save", "post", "wall", "hit", "steal", "goal", "whistle", "drop", "foul", "back", "miss", "block", "horn", "lunge", "snow", "stuck"};
    public static final String[] WHY = {"slid", "rebound", "unseen", "close", "fast", "empty", "other", "nobody"};

    static void play(String name, Kind[] a, Kind[] b, Style s, Style t, int n) {
        int[] ev = new int[WHAT.length], why = new int[7], goals = new int[2], shots = new int[2];
        int wins = 0, draws = 0;
        float time = 0, white = 0, noCarrier = 0, ticks = 0;
        for (int i = 0; i < n; i++) {
            Rink r = new Rink(8.2f, 17.5f, 0.2f, 1, 0, 0, new float[0][], new float[0][]);
            Match m = new Match(r, a, b, s, t, 45, i * 17 + 3);
            m.alone = true;
            m.me = null;
            while (m.state != Match.OVER && m.tick < 120 * 900) {
                m.step(1 / 120f);
                if (m.state == Match.PLAY) { ticks++; if (m.carrier == null) noCarrier++; }
                for (Match.Event e : m.events) ev[e.what]++;
                m.events.clear();
                if (m.state == Match.BREAK && m.time > 0.5f) { float w = 0; for (float v : r.worn) w += v; white += w / r.worn.length; m.next(); }
            }
            time += m.tick / 120f;
            for (int[] g : m.goals) { goals[g[0]]++; why[g[1]]++; }
            shots[0] += m.shots[0];
            shots[1] += m.shots[1];
            if (m.score[0] > m.score[1]) wins++;
        }
        StringBuilder o = new StringBuilder(name + ": won " + wins + "/" + n + " goals " + goals[0] / (float) n + "-" + goals[1] / (float) n + " shots " + shots[0] / (float) n + "-" + shots[1] / (float) n
            + " time " + time / n + " loose " + noCarrier / ticks + " white " + white / n / 2 + "\n   ");
        for (int i = 0; i < ev.length; i++) o.append(WHAT[i]).append(' ').append(String.format("%.1f", ev[i] / (float) n)).append("  ");
        o.append("\n   ");
        for (int i = 0; i < WHY.length; i++) o.append(WHY[i]).append(' ').append(why[i]).append("  ");
        System.out.println(o);
    }

    public static void main(String[] a) {
        int n = a.length > 0 ? Integer.parseInt(a[0]) : 40;
        Kind[] p = {Kind.PAGE, Kind.PAGE, Kind.PAGE};
        Style weak = new Style().feet(0.75f).mind(0.5f, 0.1f, -0.35f, 0.1f).defend(0.1f, 1, 0).keeper(2.4f, 0.18f, 1.0f);
        Style mid = new Style().feet(0.88f).mind(0.32f, 0.6f, -0.12f, 0.6f).defend(0.4f, 1, 1).keeper(3.0f, 0.15f, 1.1f);
        Style top = new Style().feet(1).mind(0.2f, 1, -0.02f, 1).defend(0.7f, 1, 2).keeper(3.5f, 0.12f, 1.2f);
        if (a.length < 2) {
        play("weak-weak", p, p, weak, weak, n);
        play("mid-weak", p, p, mid, weak, n);
        play("mid-mid", p, p, mid, mid, n);
        play("top-mid", p, p, top, mid, n);
        play("top-top", p, p, top, top, n);
        }
        for (Kind k : Kind.values()) play(k + "S vs pages", new Kind[]{k, k, k}, p, mid, mid, n);
    }
}
