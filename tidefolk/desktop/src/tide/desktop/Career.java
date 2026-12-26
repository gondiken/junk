package tide.desktop;

import java.util.*;
import tide.game.*;
import tide.sim.*;

/** Plays the whole journey with simulated players of several skills, to see how the difficulty climbs. */
public final class Career {
    static int[] crew(Random r, ArrayList<Integer> own) {
        ArrayList<Integer> l = new ArrayList<Integer>(own);
        Collections.shuffle(l, r);
        int[] c = new int[6];
        for (int i = 0; i < 6; i++) c[i] = l.get(i);
        return c;
    }

    static void keeper(Shore.Keeper k, int games, int[] skills, double[][] shoreSum) {
            ArrayList<Integer> own = new ArrayList<Integer>();
            for (int x : Shore.START) own.add(x);
            ArrayList<Integer> charms = new ArrayList<Integer>();
            for (int i = 0; i < k.index; i++) {
                if (Shore.ALL[i].gift == Shore.CREATURE) own.add(Shore.ALL[i].giftId);
                if (Shore.ALL[i].gift == Shore.CHARM) charms.add(Shore.ALL[i].giftId);
            }
            StringBuilder out = new StringBuilder(String.format("%2d %-20s", k.index, k.name));
            double rounds = 0;
            for (int s = 0; s < skills.length; s++) {
                double win = 0;
                Random r = new Random(k.index * 31 + 7);
                for (int g = 0; g < games; g++) {
                    Collections.shuffle(charms, r);
                    int[] ch = new int[Math.min(2, charms.size())];
                    for (int i = 0; i < ch.length; i++) ch[i] = charms.get(i);
                    Match m = new Match(crew(r, own), k.line, ch, k.charms, k.size());
                    while (m.phase != Match.DONE) {
                        while (m.phase == Match.PICK) {
                            int[] p = Mind.choose(m, m.turn, m.turn == 0 ? skills[s] : k.level, k.line);
                            m.pick(m.turn, p[0], p[1]);
                        }
                        if (k.level >= 5) Mind.arrange(m, 1, 1);
                        if (skills[s] >= 9) Mind.arrange(m, 0, 1);
                        m.finish(m.battle().finishNow().winner);
                    }
                    win += m.winner() == 0 ? 1 : m.winner() < 0 ? 0.5 : 0;
                    rounds += m.round;
                }
                synchronized (shoreSum) { shoreSum[k.shore()][s] += win / games / 6; }
                out.append(String.format("  %3.0f%%", 100 * win / games));
            }
            System.out.println(out + String.format("   %.1f rounds", rounds / games / skills.length));
        }

    public static void main(String[] a) {
        int games = a.length > 0 ? Integer.parseInt(a[0]) : 24;
        int[] skills = {1, 2, 3, 4};
        System.out.println("share of matches won by a person playing at level 1..4 with random crews of what they own");
        double[][] shoreSum = new double[8][4];
        Arrays.asList(Shore.ALL).parallelStream().forEach(new java.util.function.Consumer<Shore.Keeper>() {
            public void accept(Shore.Keeper k) { keeper(k, games, skills, shoreSum); }
        });
        for (int i = 0; i < 8; i++) System.out.printf("%-16s %3.0f%% %3.0f%% %3.0f%% %3.0f%%%n", Shore.NAME[i], 100 * shoreSum[i][0], 100 * shoreSum[i][1], 100 * shoreSum[i][2], 100 * shoreSum[i][3]);
    }
}
