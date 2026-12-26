package hoop.desktop;
import hoop.M; import hoop.game.Road; import hoop.sim.*;
/** Prints what happens in one match: Trace stop kind seed from to. */
public final class Trace {
    public static void main(String[] a) {
        Road.Stop s = Road.STOPS[Integer.parseInt(a[0]) - 1]; int kind = Integer.parseInt(a[1]), seed = Integer.parseInt(a[2]); float from = Float.parseFloat(a[3]), to = Float.parseFloat(a[4]);
        String[] n = {"", "SCORE", "MISS", "BLOCK", "STEAL", "SHOT", "REBOUND", "CROSS", "STUMBLE", "FAKED", "PASS", "CATCH", "CLEARED", "MUST_CLEAR", "OUT", "CHECK", "START", "END", "JUMP", "LAND", "BOUNCE", "SQUEAK", "REACHED", "WHIFF", "CUT_OFF"};
        float level = Road.level(s.n, 0); Man[] ours = Road.mates(s.side, level); Match g = Road.match(s, ours, 0, seed & 1, level);
        Pupils.Hand h = new Pupils.Hand(kind, seed); Man me = ours[0];
        while (g.clock < to && g.phase != Match.OVER) {
            Man c = Pupils.chosen(g, me); if (c != me) { me.person = false; c.person = true; me = c; }
            h.step(g, me, Match.DT); g.step();
            if (g.clock > from) for (Event e : g.events) if (e.what != Event.BOUNCE && e.what != Event.LAND && e.what != Event.SQUEAK) System.out.printf("%.2f %s %s %s  score %d:%d  me %.1f,%.1f st%d  him %.1f,%.1f st%d ball %.1f,%.1f,%.1f room %.2f%n", g.clock, n[e.what], e.who == null ? "-" : e.who.team == 0 ? "us" : "them", e.what == Event.SCORE || e.what == Event.MISS || e.what == Event.SHOT ? Why.OURS[e.why] : "", g.score[0], g.score[1], me.x, me.z, me.state, g.men[g.side].x, g.men[g.side].z, g.men[g.side].state, g.ball.x, g.ball.y, g.ball.z, g.room(me));
            g.events.clear();
        }
    }
}
