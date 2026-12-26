package bone.sim;

/** By how much do pucks that go in pass the keeper, and how high? Past [matches] */
public final class Past {
    public static void main(String[] a) {
        Kind[] p = {Kind.PAGE, Kind.QUEEN, Kind.KNIGHT};
        int[] wide = new int[12];
        int n = 0, over = 0;
        float turned = 0;
        for (int i = 0; i < (a.length > 0 ? Integer.parseInt(a[0]) : 30); i++) {
            Style s = new Style().feet(0.88f).mind(0.32f, 0.6f, -0.3f, 0.6f).defend(0.4f, 1, 1).keeper(3.0f, 0.15f, 1.1f);
            Match m = new Match(new Rink(8.2f, 17.5f, 0.2f, 1, 0, 0, new float[0][], new float[0][]), p, p, s, s, 45, i);
            m.alone = true;
            m.me = null;
            float[] by = new float[2], high = new float[2], face = new float[2];
            while (m.state != Match.OVER && m.tick < 120 * 900) {
                float ox = m.px, oz = m.pz;
                m.step(1 / 120f);
                for (int k = 0; k < 2; k++) {
                    Keeper q = m.keeper[k];
                    if ((oz - q.z) * (m.pz - q.z) <= 0 && Math.abs(m.pz - oz) < 0.5f) {
                        by[k] = (m.px + ox) / 2 - q.x;
                        high[k] = m.py;
                        face[k] = U.turn(k == 0 ? U.PI : 0, q.face);
                    }
                }
                for (Match.Event e : m.events) if (e.what == Match.SCORED) {
                    int k = 1 - m.scorer;
                    n++;
                    if (high[k] > 1.5f) over++;
                    wide[Math.min(11, (int) (Math.abs(by[k]) * 10))]++;
                    turned += Math.abs(face[k]);
                }
                m.events.clear();
                if (m.state == Match.BREAK) m.next();
            }
        }
        System.out.println(n + " goals, " + over + " over his head; turned on average " + turned / n);
        for (int i = 0; i < 12; i++) System.out.println((i * 10) + " to " + (i * 10 + 10) + " cm from his middle: " + wide[i]);
    }
}
