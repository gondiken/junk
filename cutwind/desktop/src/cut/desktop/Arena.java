package cut.desktop;

import cut.sim.*;

/** Lets robots fight each other to see whether the rules are fair and the difficulty rises. */
public final class Arena {
    static int seed = 1;
    static float r() { seed = seed * 1103515245 + 12345; return (seed >>> 8 & 0xffff) / 65536f; }

    static void start(Duel d) {
        for (int i = 0; i < d.kites.length; i++) {
            Kite k = d.kites[i];
            k.team = i == 0 ? 0 : 1;
            k.hx = i == 0 ? 2 : 8; k.hy = 1.9f; k.x = i == 0 ? 2.8f : 7.2f; k.y = 9; k.strands = 3; k.cut = false; k.lay();
        }
    }

    interface Hand { void go(Duel d, int me, float dt); }

    static Hand script(final String what) {
        return new Hand() {
            float t, cx, cy;
            public void go(Duel d, int me, float dt) {
                Kite k = d.kites[me], o = d.kites[1 - me];
                t += dt;
                k.hold = true;
                if (what.equals("still")) { k.hold = false; }
                else if (what.equals("side")) { k.cx = Math.sin(t * 6) > 0 ? 1 : -1; k.cy = 0; }
                else if (what.equals("wiggle")) { // back and forth over the middle of their line
                    float mx = o.lx[6], my = o.ly[6];
                    float s = Math.sin(t * 9) > 0 ? 1 : -1, tx = mx + s * 2 - k.x, ty = my - k.y, l = (float) Math.hypot(tx, ty) + .01f;
                    k.cx = tx / l; k.cy = ty / l;
                } else if (what.equals("low")) {
                    float mx = o.lx[4], my = Math.max(3, o.ly[4]);
                    float s = Math.sin(t * 9) > 0 ? 1 : -1, tx = mx + s * 2 - k.x, ty = my - k.y, l = (float) Math.hypot(tx, ty) + .01f;
                    k.cx = tx / l; k.cy = ty / l;
                } else if (what.equals("circle")) { k.cx = (float) Math.cos(t * 4); k.cy = (float) Math.sin(t * 4); }
                else if (what.equals("random")) { if (r() < dt * 3) { double a = r() * 6.283; cx = (float) Math.cos(a); cy = (float) Math.sin(a); } k.cx = cx; k.cy = cy; k.hold = Math.sin(t * 2.1) > -0.6; }
            }
        };
    }

    static Pilot pilot(float think, float ahead, float shaky, float idle, int s) {
        Pilot p = new Pilot(2, s); p.think = think; p.ahead = ahead; p.shaky = shaky; p.idle = idle; return p;
    }
    static Hand hand(final Pilot p) { return new Hand() { public void go(Duel d, int me, float dt) { p.fly(d, me, dt); } }; }

    static float secs, stl;
    static int fight(Hand a, Hand b) {
        Duel d = new Duel(2);
        start(d);
        float t = 0;
        while (t < 120) {
            a.go(d, 0, Duel.STEP); b.go(d, 1, Duel.STEP);
            d.step(Duel.STEP); t += Duel.STEP;
            if (d.kites[0].cut || d.kites[1].cut) break;
        }
        secs += t; stl += d.kites[0].cut ? 0 : d.kites[0].strands;
        return d.kites[1].cut ? d.kites[0].cut ? 0 : 1 : d.kites[0].cut ? -1 : 0;
    }

    public static void main(String[] v) {
        String[] names = {"dozy", "easy", "mid", "good", "best"};
        float[][] lv = {{0.8f, 0.4f, 0.8f, 0.5f}, {0.5f, 0.5f, 0.5f, 0.25f}, {0.32f, 0.6f, 0.3f, 0.1f}, {0.2f, 0.7f, 0.15f, 0.03f}, {0.11f, 0.8f, 0.05f, 0}};
        String[] me = {"still", "side", "circle", "random", "wiggle", "low", "easy", "mid", "good", "best"};
        int G = 24;
        for (String m : me) {
            StringBuilder s = new StringBuilder(String.format("%-8s", m));
            for (int l = 0; l < 5; l++) {
                int w = 0, x = 0; secs = 0; stl = 0;
                for (int g = 0; g < G; g++) {
                    Hand a = null;
                    for (int q = 0; q < 5; q++) if (names[q].equals(m)) a = hand(pilot(lv[q][0], lv[q][1], lv[q][2], lv[q][3], g * 3 + 1));
                    if (a == null) a = script(m);
                    int o = fight(a, hand(pilot(lv[l][0], lv[l][1], lv[l][2], lv[l][3], g * 5 + 2)));
                    if (o > 0) w++; if (o < 0) x++;
                }
                s.append(String.format("  %s %3d%%/%3d%% %4.0fs", names[l], w * 100 / G, x * 100 / G, secs / G));
            }
            System.out.println(s);
        }
    }
}
