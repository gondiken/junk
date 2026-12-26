package wire.game;

import wire.sim.*;

/** Prints what happens in one duel: Trace kind rival seed */
final class Trace {
    public static void main(String[] v) {
        Rival w = Rival.ALL[Integer.parseInt(v[1]) - 1]; final Duel d = new Duel(new Kit(), w.kit); w.shelf(d); d.start(); Robot a = new Robot(v[0], d, 0, Long.parseLong(v[2])); final Brain b = new Brain(d, 1, w.habit, 5);
        final String[] n = {"", "wind", "leap", "HIT", "BOTH", "parried", "short", "feint", "hop", "FALL", "parry", "fight", "reset", "over"};
        d.watch = new Duel.Watcher() { public void event(int k, int i) { System.out.printf("%6.2f %s %-7s gap %.2f  x %.2f %.2f  %d:%d%n", d.clock, i == 0 ? "player" : "      rival", n[k], d.gap(), d.f[0].x, d.f[1].x, d.f[0].score, d.f[1].score); if (k == Duel.E_RESET) b.reset(); } };
        while (d.phase != Duel.OVER && d.clock < 60) { w.turn(d, b); a.step(Duel.DT); b.step(Duel.DT); d.step(); }
    }
}
