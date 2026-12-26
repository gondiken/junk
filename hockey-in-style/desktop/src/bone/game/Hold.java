package bone.game;

import bone.sim.*;

/** Against the teams the coach says it about: is staying between the puck and the goal (-Ddef=3), or coming from there to lunge (-Ddef=7), better than chasing (-Ddef=1) or standing in the pass (-Ddef=4 or 5, -Df= how far over)? */
public final class Hold {
    public static void main(String[] a) {
        int n = a.length > 0 ? Integer.parseInt(a[0]) : 20;
        int[] t = java.util.stream.IntStream.range(0, 36).filter(i -> Rivals.ALL[i].lesson == 3).parallel().mapToObj(i -> {
            int[] o = new int[4];
            for (int s = 1; s <= n; s++) {
                Match m = Robots.play(i, 4, s, Robots.three(i), null);
                o[0]++;
                if (m.score[0] > m.score[1]) o[1]++;
                o[2] += m.score[1];
                for (int[] g : m.goals) if (g[0] == 1 && g[4] == 1) o[3]++;
            }
            return o;
        }).reduce(new int[4], (x, y) -> new int[]{x[0] + y[0], x[1] + y[1], x[2] + y[2], x[3] + y[3]});
        System.out.printf("def %d f %.2f: won %d%%, let in %.2f a match, %.2f of them after a pass across%n", Robots.DEF, Robots.F, t[1] * 100 / t[0], t[2] / (float) t[0], t[3] / (float) t[0]);
    }
}
