package far.desktop;

import far.sim.*;
import java.util.*;

/**
 * Whether anybody runs straight through anybody else: two people closer than 40 centimetres, middle to middle, for three steps or
 * more. A brush now and then is football; more than one in ten attacks is not. Usage: Through part of [examples]
 */
final class Through {
    public static void main(String[] a) throws Exception {
        int part = Integer.parseInt(a[0]), of = Integer.parseInt(a[1]), show = a.length > 2 ? Integer.parseInt(a[2]) : 3, plays = 0, found = 0;
        List<Move> all = Bones.moves();
        for (int n = part; n < 576; n += of) {
            Random r = new Random(n * 104729L + 11);
            Reel q = new Reel();
            q.open(all.get(n % all.size()), Boots.PLAIN);
            for (int t = 0; t < 6 && q.over < 0; t++) q.strike(Referee.any(q.field, r));
            if (q.over >= 0) q.after(q.n + 200);
            plays++;
            Man[] m = q.field.men;
            for (int i = 0; i < m.length; i++) for (int j = 0; j < i; j++) {
                if (m[i].wall && m[j].wall) continue;
                int run = 0;
                double least = 9;
                for (int s = 0; s < q.n - 1; s++) {
                    double d = Math.hypot(q.who[i].x(s) - q.who[j].x(s), q.who[i].z(s) - q.who[j].z(s));
                    if (d < 0.4) { run++; least = Math.min(least, d); continue; }
                    if (run >= 3 && !(q.over >= 0 && s > q.over && m[i].ours && m[j].ours)) {
                        found++;
                        if (show-- > 0) System.out.printf("attack %d: men %d and %d until step %d, %.2f m apart%n", n, i, j, s, least);
                    }
                    run = 0; least = 9;
                }
            }
        }
        System.out.println(found + " times through each other in " + plays + " attacks");
        boolean ok = found * 10 <= plays;
        System.out.println(ok ? "through: OK" : "through: too often");
        if (!ok) System.exit(1);
    }
}
