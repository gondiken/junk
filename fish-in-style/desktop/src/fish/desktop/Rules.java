package fish.desktop;

import fish.sim.*;

/** Tries the bare rules: one species at a time against every test player. Rules [tries] */
public final class Rules {
    public static void main(String[] a) {
        int n = a.length > 0 ? Integer.parseInt(a[0]) : 40;
        System.out.printf("%-11s", "");
        for (String s : Robot.NAMES) System.out.printf("| %-6s land%% snap%% slip%% bite fight max ", s);
        System.out.println();
        for (Kind k : Kind.ALL) {
            System.out.printf("%-11s", k.name);
            for (int type = 0; type < Robot.NAMES.length; type++) {
                int land = 0, snap = 0, slip = 0, hooks = 0, miss = 0;
                float first = 0, fight = 0, max = 0;
                int bit = 0;
                for (int i = 0; i < n; i++) {
                    Water w = new Water();
                    w.seed = i + 1;
                    int id = java.util.Arrays.asList(Kind.ALL).indexOf(k);
                    w.fish = new int[][]{{id, 3, 100}};
                    w.want = new int[][]{{id, 1}};
                    w.cover = new int[][]{{Water.WEEDS, 78, 18, 30}, {Water.ROCK, 45, 14, 12}};
                    int best = 0;
                    for (int l = 0; l < Lure.COUNT; l++) if ((k.likes & Lure.bit(l)) != 0) { best = l; break; }
                    w.box = new int[]{best};
                    w.lures = 1;
                    w.hard = Float.parseFloat(System.getProperty("hard", "0"));
                    Pond p = new Pond(w, 6.8f);
                    Robot r = new Robot(type, i);
                    float start = 0;
                    boolean seen = false;
                    while (p.time < 90 && p.over == 0) {
                        r.play(p, 1 / 60f);
                        p.step(1 / 60f);
                        for (int e = 0; e < p.events; e++) switch (p.event[e]) {
                            case Pond.BITE: if (!seen) { first += p.time; bit++; seen = true; } break;
                            case Pond.HOOK: hooks++; start = p.time; break;
                            case Pond.LAND: land++; fight += p.time - start; max = Math.max(max, p.time - start); break;
                            case Pond.SNAP: snap++; break;
                            case Pond.SLIP: slip++; break;
                            default:
                        }
                        p.events = 0;
                    }
                }
                System.out.printf("| %3d %3d%% %3d %3d %5.1f %5.1f %4.0f ", hooks, land * 100 / n, snap * 100 / n, slip * 100 / n, first / Math.max(1, bit), fight / Math.max(1, land), max);
            }
            System.out.println();
        }
    }
}
