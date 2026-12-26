package bone.sim;

/** Is the gold in the net true? Compares what room() promises at the moment of a shot with what the keeper then does. */
public final class Truth {
    public static void main(String[] a) {
        Kind[] p = {Kind.PAGE, Kind.QUEEN, Kind.KNIGHT};
        int[][] t = new int[4][3];
        int slid = 0, slow = 0;
        for (int i = 0; i < 40; i++) {
            Style s = new Style().feet(0.88f).mind(0.32f, 0.6f, -0.3f, 0.6f).defend(0.4f, 1, 1).keeper(3.0f, 0.15f, 1.1f);
            Match m = new Match(new Rink(8.2f, 17.5f, 0.2f, 1, 0, 0, new float[0][], new float[0][]), p, p, s, s, 45, i);
            m.alone = true;
            m.me = null;
            float room = 0;
            boolean on = false;
            while (m.state != Match.OVER && m.tick < 120 * 900) {
                m.step(1 / 120f);
                for (Match.Event e : m.events) {
                    if (e.what == Match.SHOT) {
                        Keeper k = m.keeper[1 - m.shotSide];
                        room = k.room(m.rink, m.shotFromX, m.shotFromZ, m.shotTo, m.shotSpeed, m.keeperX, m.keeperV);
                        on = true;
                    }
                    if (e.what == Match.SCORED && m.why == Match.SLID) { slid++; if (Math.abs(m.keeperV) < 0.7f) slow++; }
                    if (e.what != Match.SHOT && on && (e.what == Match.SCORED || e.what == Match.SAVE || e.what == Match.BLOCK || e.what == Match.MISS || e.what == Match.POST)) {
                        int r = room < -0.1f ? 0 : room < 0 ? 1 : room < 0.1f ? 2 : 3, o = e.what == Match.SCORED ? 0 : e.what == Match.SAVE ? 1 : 2;
                        t[r][o]++;
                        if (r == 0 && o == 0 && m.shotAge < 2) System.out.printf("goal though room %.2f: from %.1f %.1f to %.2f keeper %.2f v %.1f unseen %b age %.2f at %.2f%n", room, m.shotFromX, m.shotFromZ, m.shotTo, m.keeperX, m.keeperV, m.shotUnseen, m.shotAge, m.px);
                        on = false;
                    }
                }
                m.events.clear();
                if (m.state == Match.BREAK) m.next();
            }
        }
        System.out.println("still sliding: " + slid + ", of them hardly moving " + slow);
        String[] n = {"shut", "nearly shut", "a little open", "open"};
        for (int i = 0; i < 4; i++) System.out.println(n[i] + ": goals " + t[i][0] + " saves " + t[i][1] + " blocked or wide " + t[i][2]);
    }
}
