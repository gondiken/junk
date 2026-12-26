package cut.desktop;

import cut.sim.*;

/**
 * Does one height always win? Steady people saw to and fro across the other's line, each at a height of their own or a little below the
 * other kite. Prints how many of 100 points each row takes from each column: no fixed height may win against all the others.
 */
public final class Heights {
    private static final class Person {
        final float height;
        final boolean below;
        float wait, way = 1;
        int seed;

        Person(float height, boolean below, int seed) { this.height = height; this.below = below; this.seed = seed * 977 + 5; }

        float roll() { seed = seed * 1103515245 + 12345; return (seed >>> 8 & 0xffff) / 65536f; }

        void fly(Duel d, int me, float dt) {
            Kite k = d.kites[me], o = d.kites[1 - me];
            wait -= dt;
            if (wait > 0) return;
            wait = 0.18f * (0.7f + 0.6f * roll());
            float y = Math.max(d.ground + 1.7f, Math.min(d.top - 0.5f, below ? o.y - height : height)), at = o.x;
            for (int i = 1; i < Kite.N; i++) if (o.ly[i] >= y) {
                at = o.lx[i - 1] + (y - o.ly[i - 1]) / Math.max(0.01f, o.ly[i] - o.ly[i - 1]) * (o.lx[i] - o.lx[i - 1]);
                break;
            }
            if ((k.x - at) * way > 2.4f || way < 0 && k.x < 1.2f || way > 0 && k.x > d.wide - 1.2f) way = -way;
            float a = (float) Math.atan2(y - k.y, way * 3) + (roll() - 0.5f) * 0.5f;
            k.hold = true;
            k.cx = (float) Math.cos(a);
            k.cy = (float) Math.sin(a);
        }
    }

    private static int fight(Person a, Person b) {
        Duel d = new Duel(2);
        Arena.start(d);
        for (float t = 0; t < 90 && !d.kites[0].cut && !d.kites[1].cut; t += Duel.STEP) {
            a.fly(d, 0, Duel.STEP);
            b.fly(d, 1, Duel.STEP);
            d.step(Duel.STEP);
        }
        return (d.kites[1].cut ? 1 : 0) - (d.kites[0].cut ? 1 : 0);
    }

    public static void main(String[] v) {
        float[] height = {5, 6, 7, 9, 11, 13, 15, 2, 4};
        String[] name = {"at 5", "at 6", "at 7", "at 9", "at 11", "at 13", "at 15", "2 below", "4 below"};
        int games = 60;
        for (int i = 0; i < name.length; i++) {
            StringBuilder s = new StringBuilder(String.format("%-8s", name[i]));
            int sum = 0;
            for (int j = 0; j < name.length; j++) {
                int points = 0;
                for (int g = 0; g < games; g++) points += fight(new Person(height[i], i > 6, g * 3 + 1), new Person(height[j], j > 6, g * 5 + 2));
                points = 50 + 50 * points / games;
                sum += points;
                s.append(String.format(" %4d", points));
            }
            System.out.println(s + "   mean " + sum / name.length);
        }
    }
}
