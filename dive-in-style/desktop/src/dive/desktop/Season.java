package dive.desktop;

import dive.audio.Sound;
import dive.game.*;
import dive.gfx.*;
import dive.sim.*;
import java.lang.reflect.*;
import java.util.*;

/** Test players of different skill play every level by the finger alone. Prints how often each wins, in hundredths. */
public final class Season {
    static final String[] WHO = {"nothing", "masher", "jumper", "one-trick", "beginner", "careful", "expert"};
    static Gl nogl = (Gl) Proxy.newProxyInstance(Season.class.getClassLoader(), new Class<?>[]{Gl.class}, new InvocationHandler() {
        public Object invoke(Object o, Method m, Object[] a) {
            Class<?> r = m.getReturnType();
            return r == int.class ? (Object) 1 : r == int[].class ? new int[4] : r == boolean.class ? (Object) false : r == float.class ? (Object) 0f : null;
        }
    });

    static float TRICK = 0.55f;
    static final Map<Integer, Integer> MOST = new HashMap<Integer, Integer>();

    static int most(Spot s, int level, int start, float power) {
        int q = Math.round(power * 5), key = level * 100 + start * 10 + q;
        synchronized (MOST) { if (MOST.containsKey(key)) return MOST.get(key); }
        int v = Pilot.most(s, start, q / 5f, 1, 0.12f);
        synchronized (MOST) { MOST.put(key, v); }
        return v;
    }

    /** One game; returns the points, plus 10000 when won. */
    static int play(int level, int who, long seed, int lost) {
        Random r = new Random(seed * 7919 + level * 31 + who);
        Save save = new Save();
        save.lost[level] = lost;
        Play p = new Play(nogl, new Pen(nogl), new Sound(), new Desk(null), save);
        p.size(432, 936);
        p.begin(level);
        if (Boolean.getBoolean("open")) p.goal = 9999;
        Dive ghost = new Dive(p.spot);
        Pilot pilot = null;
        boolean down = false, before = false;
        float flip = 0, plan = 0, held = 0, curl = 0;
        float x = 200, y = 400, dt = 1 / 60f;
        float[] skill = {0, 0, 0, 0, 0.095f, 0.055f, 0.022f};
        for (int i = 0; i < 60 * 150 && !p.over; i++) {
            Dive d = p.me;
            if (p.state == Play.READY && who > 0 && !p.carded()) {
                if (who == 1) {
                    flip -= dt;
                    if (flip <= 0) {
                        if (down) p.up(); else p.down(x, y);
                        down = !down;
                        flip = 0.05f + 0.6f * r.nextFloat();
                    }
                } else if (d.state == Dive.READY) {
                    if (d.t > 0.4f && !down) {
                        down = true;
                        p.down(x, y);
                        pilot = null;
                        plan = who == 2 ? 0.7f : 1;
                        // Even a repeated move is never quite the same twice.
                        if (who == 3 && !Boolean.getBoolean("tricks")) { plan = 0.97f - 0.10f * r.nextFloat(); curl = TRICK + (float) r.nextGaussian() * 0.045f; }
                        else curl = TRICK;
                        if (who > 3) {
                            int m = 0;
                            float want = 0.72f;
                            Spot s = p.spot;
                            if (s.hoopX.length > 0 || s.ringR > 0 || s.rockX > 0) want = aim(p);
                            else if (who == 6) want = 0.95f;
                            float err = who == 4 ? 0.13f : who == 5 ? 0.07f : 0.03f;
                            plan = (float) Math.max(0.08, Math.min(0.98, want + r.nextGaussian() * err));
                            m = most(s, level, d.start, plan);
                            int k = who == 6 ? m : who == 5 ? Math.max(1, Math.round(m * 0.80f)) : Math.max(1, Math.round(m * 0.62f));
                            if (s.partner > 0 && who > 4) k = Math.min(m, s.partner - (d.start == Spot.HANDS ? 1 : 0));
                            pilot = new Pilot(ghost);
                            pilot.twists = s.twist && who > 4 && k > 1 && who == 6 ? 1 : 0;
                            pilot.want = pilot.twists > 0 && k == m ? k - 1 : k;
                            pilot.late = (float) (r.nextGaussian() * skill[who]);
                        }
                    }
                } else if (d.state == Dive.LOAD) {
                    if (down && (d.power >= plan - 0.02f || d.t > 0.8f)) { p.up(); down = false; held = 0; }
                } else if (d.state == Dive.AIR) {
                    if (who == 3) {
                        held += dt;
                        if (held > 0.2f && held < 0.2f + curl && !down) { p.down(x, y); down = true; }
                        if (held > 0.2f + curl && down) { p.up(); down = false; }
                    } else if (who > 3) {
                        ghost.copy(d);
                        before = d.hold;
                        int tw = pilot.twists;
                        pilot.step(dt * 0.62f);
                        if (ghost.hold != before) { if (ghost.hold) p.down(x, y); else p.up(); }
                        if (pilot.twists < tw) { p.down(100, y); p.move(200, y); p.up(); }
                    }
                }
            }
            if (p.state != Play.READY && down) { p.up(); down = false; }
            p.step(dt);
        }
        return p.score + (p.won ? 10000 : 0);
    }

    static float aim(Play p) {
        Spot s = p.spot;
        Dive d = new Dive(s);
        d.begin(p.me.start);
        float best = 0.6f, err = 1e9f;
        for (int i = 2; i <= 20; i++) {
            float q = i / 20f, e = 0;
            for (int j = 0; j <= s.hoopX.length; j++) {
                boolean ring = j == s.hoopX.length;
                if (ring && s.ringR <= 0) continue;
                float h = ring ? 0.9f : s.hoopY[j], at = d.leapY(q), t = (at + (float) Math.sqrt(at * at + 2 * Dive.G * (d.y - h))) / Dive.G, x = d.x + d.leapX(q) * t + 0.5f * s.wind * t * t;
                float o = x - (ring ? s.ringX : s.hoopX[j]);
                e += o * o;
            }
            if (s.hoopX.length == 0 && s.ringR <= 0) e = -q;
            if (e < err) { err = e; best = q; }
        }
        return best;
    }

    public static void main(String[] a) throws Exception {
        final int n = Integer.parseInt(a[0]), from = a.length > 1 ? Integer.parseInt(a[1]) - 1 : 0, to = a.length > 2 ? Integer.parseInt(a[2]) : Level.COUNT;
        final int lost = Integer.getInteger("lost", 0);
        if (Boolean.getBoolean("tricks")) {
            // One and the same move all the way: the full leap and a curl of always the same length.
            for (int l = from; l < to; l++) {
                StringBuilder s = new StringBuilder(String.format("%2d |", l + 1));
                for (int h = 30; h <= 90; h += 5) {
                    TRICK = h / 100f;
                    s.append(play(l, 3, 0, lost) >= 10000 ? String.format(" .%d", h) : "  . ");
                }
                System.out.println(s);
            }
            return;
        }
        final String[] out = new String[Level.COUNT];
        java.util.stream.IntStream.range(from, to).parallel().forEach(new java.util.function.IntConsumer() {
            public void accept(int l) {
                StringBuilder s = new StringBuilder(String.format("%2d goal %3s |", l + 1, Level.of(l).contest ? "man" : "" + Level.of(l).goal));
                for (int w = 1; w < WHO.length; w++) {
                    int won = 0;
                    int[] pts = new int[n];
                    for (int i = 0; i < n; i++) {
                        int v = play(l, w, i, lost);
                        if (v >= 10000) won++;
                        pts[i] = v % 10000;
                    }
                    Arrays.sort(pts);
                    if (Boolean.getBoolean("open")) s.append(String.format(" %s %d %d %d %d |", WHO[w], pts[n / 10], pts[n * 3 / 10], pts[n / 2], pts[n * 7 / 10]));
                    else s.append(String.format(" %s %3d (%3d)", WHO[w], won * 100 / n, pts[n / 2]));
                }
                if (play(l, 0, 0, lost) >= 10000) s.append(" NOTHING WINS!");
                out[l] = s.toString();
            }
        });
        for (String s : out) if (s != null) System.out.println(s);
    }
}
