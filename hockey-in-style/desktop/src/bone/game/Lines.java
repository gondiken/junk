package bone.game;

import bone.sim.*;

/** Is every piece that can be won worth having? Plays the later matches with each line-up: Lines robot [matches each]. */
public final class Lines {
    public static void main(String[] a) {
        int who = java.util.Arrays.asList(Robots.WHO).indexOf(a[0]), n = a.length > 1 ? Integer.parseInt(a[1]) : 5;
        for (String l : new String[]{"PPP", "NNN", "BBB", "RRR", "QQQ", "KKK", "NPP", "KQN"}) {
            Kind[] k = Rivals.kinds(l);
            int[] r = java.util.stream.IntStream.range(12, 36).parallel().mapToObj(i -> {
                int[] o = new int[3];
                for (int s = 0; s < n; s++) {
                    Match m = Robots.play(i, who, s + 1, k, null);
                    o[0] += m.score[0] > m.score[1] ? 1 : 0;
                    o[1] += m.score[0];
                    o[2] += m.score[1];
                }
                return o;
            }).reduce(new int[3], (x, y) -> new int[]{x[0] + y[0], x[1] + y[1], x[2] + y[2]});
            System.out.printf("%s %s wins %d%%, goals %.1f-%.1f%n", a[0], l, r[0] * 100 / (24 * n), r[1] / 24f / n, r[2] / 24f / n);
        }
    }
}
