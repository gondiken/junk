package rule.desktop;

import java.util.ArrayList;
import rule.game.Worlds;
import rule.sim.Mind;
import rule.sim.World;

/** Whether each world's own idea happens: Ideas GAMES. Averages of a game played by a good computer player in the person's place. */
public final class Ideas {
    public static void main(String[] a) {
        final int games = Integer.parseInt(a[0]);
        System.out.println("                    won  blows (yours, on you)  beaten  towns taken  rounds at war  wonders  friends  boats  founded  deals  folk  turns  moves a turn  kinds made");
        for (int n = 0; n < Worlds.ALL.length; n++) {
            Worlds.Plan q = Worlds.ALL[n];
            double[] s = new double[15];
            for (int g = 0; g < games; g++) {
                World w = Worlds.make(q, g % 6);
                w.news = new ArrayList<int[]>();
                Mind[] m = Worlds.minds(q, w);
                m[0] = new Mind(0, Mind.even(), 1, g * 13 + 5);
                boolean sailed = false;
                java.util.HashSet<Integer> kinds = new java.util.HashSet<Integer>();
                java.util.HashSet<Integer> own = new java.util.HashSet<Integer>();
                while (w.winner < 0) {
                    int who = w.now;
                    for (int i = 0; i < 400 && w.winner < 0 && m[who].step(w); i++) if (who == 0) s[12]++;
                    for (World.Unit u : w.units) if (u.owner == 0 && w.land[u.at] == rule.sim.Rules.WATER) sailed = true;
                    if (w.winner < 0) w.end();
                    for (int[] e : w.news) {
                        if (e[0] == World.N_HIT) { if (who == 0) s[1]++; else if (own.contains(e[2])) s[2]++; }
                        else if (e[0] == World.N_DONE && e[1] == 0) kinds.add(e[3]);
                        else if (e[0] == World.N_GONE) s[3]++;
                        else if (e[0] == World.N_TAKEN) s[4]++;
                        else if (e[0] == World.N_WONDER) s[6]++;
                        else if (e[0] == World.N_DEAL && (e[1] == 0 || e[2] == 0)) s[10]++;
                    }
                    w.news.clear();
                    for (World.Unit u : w.units) if (u.owner == 0) own.add(u.id);
                    if (w.now == 0) for (int i = 1; i < w.players; i++) if (w.p[0].met[i] && w.war(0, i)) { s[5]++; break; }
                }
                s[13] += w.turn; s[14] += kinds.size();
                if (w.winner == 0) s[0]++;
                for (int i = 1; i < w.players; i++) if (w.friends(0, i)) s[7]++;
                if (sailed) s[8]++;
                s[9] += w.count(0); s[11] += w.p[0].folk;
            }
            System.out.printf("%2d %-17s %3.0f%%  %4.1f %4.1f %14.1f %8.1f %12.1f %12.1f %8.1f %6.1f %6.1f %6.1f %6.1f %6.0f %8.1f %9.1f%n", n + 1, q.name, 100 * s[0] / games, s[1] / games, s[2] / games, s[3] / games, s[4] / games, s[5] / games, s[6] / games, s[7] / games, s[8] / games, s[9] / games, s[10] / games, s[11] / games, s[13] / games, s[12] / s[13], s[14] / games);
        }
    }
}
