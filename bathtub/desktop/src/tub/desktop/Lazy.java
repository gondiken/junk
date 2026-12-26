package tub.desktop;

import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import tub.sim.House;
import tub.sim.Night;
import tub.sim.Solver;
import tub.sim.Who;

/** How far one gets without thinking: always the shortest way, first for whoever lives nearest, then for everybody in turn. */
public final class Lazy {
    public static void main(String[] a) throws Exception {
        List<Night> all = Night.read(new String(Files.readAllBytes(Paths.get("assets/nights.txt")), "UTF-8"));
        int near = 0, turn = 0, finds = 0;
        for (Night n : all) {
            if (n.kind != Night.FIND) continue;
            finds++;
            boolean allNear = true, allShort = true;
            StringBuilder b = new StringBuilder();
            for (int i = 0; i < n.truth.size(); i++) {
                Who who = n.truth.get(i).who;
                int best = 99, mine = shortest(n, who, n.rooms.get(i)), rank = 1;
                for (Who w : n.suspects) {
                    int s = shortest(n, w, n.rooms.get(i));
                    best = Math.min(best, s);
                    if (s < mine) rank++;
                }
                int len = n.truth.get(i).path.length;
                if (mine > best || len > mine) allNear = false;
                if (len > mine) allShort = false;
                b.append(' ').append(who.id).append(" way ").append(len).append(" shortest ").append(mine).append(" near no. ").append(rank);
            }
            if (allNear) near++;
            if (allShort) turn++;
            System.out.println(n.number + "" + b + (allNear ? "  NEAREST" : allShort ? "  shortest" : ""));
        }
        System.out.println(finds + " nights: the nearest one was it in " + near + ", trying everybody's shortest way in turn finds " + turn);
    }
    private static int shortest(Night n, Who w, int to) {
        int best = 99;
        for (Map.Entry<Set<Integer>, int[]> e : Solver.ways(n, w, to, House.ROOMS).entrySet()) best = Math.min(best, e.getValue().length);
        return best;
    }
}
