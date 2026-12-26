package gh.game;

import gh.sim.*;
import java.util.Random;

/** Which simple ideas win? Plays matches without a screen, a policy against a rival: Strategy matches finger-points rivals policies */
public final class Strategy {
    static final Coach COACH = new Coach();
    static final int[] KIND = new int[Coach.KINDS];
    static final Sheet T = new Sheet();

    static Sheet after(Sheet s, Shot h) { T.copy(s); T.sweep = 0; T.launch(h, 0, 1); T.settle(); T.clear(); return T; }

    static Stone best(Sheet s, int side) {
        Stone b = null;
        for (Stone k : s.stones) if (k.in && k.side == side && (b == null || k.far() < b.far())) b = k;
        return b;
    }

    /** A soft throw to a point: the side it bends from is the one that gets nearest. */
    static Shot draw(Sheet s, float x, float z) {
        Shot b = null; float v = 1e9f;
        for (int c = -1; c <= 1; c += 2) for (float d = 0; d < 0.7f; d += 0.35f) {
            Shot h = new Shot(x, z + d, c);
            int n = s.stones.size();
            Sheet a = after(s, h);
            float m = 9;
            if (a.stones.size() > 0) { Stone k = a.stones.get(a.stones.size() - 1); if (k.side == 0 && a.stones.size() > n) m = (float) Math.hypot(k.x - x, k.z - z); }
            m += d * 0.3f;
            if (m < v) { v = m; b = h; }
        }
        return b;
    }

    /** A hard throw that takes one stone away and stays, if it can. */
    static Shot hit(Sheet s, Stone target) {
        Shot b = new Shot(target.x, 22, 1); float v = 1e9f;
        for (int c = -1; c <= 1; c += 2) for (float r : new float[]{18, 24}) for (float o = -0.9f; o <= 0.9f; o += 0.06f) {
            Shot h = new Shot(target.x + o, r, c);
            Sheet a = after(s, h);
            boolean there = false;
            for (Stone k : a.stones) if (k.side == 1 && Math.hypot(k.x - target.x, k.z - target.z) < 0.5) there = true;
            float m = (there ? 20 : 0) - 3 * a.count() + Math.min(3, a.nearest(0)) * 0.5f + Math.abs(o) * 0.1f;
            if (m < v) { v = m; b = h; }
        }
        return b;
    }

    /** In front of your best stone, where the most of the rival's throws at it are stopped. */
    static Shot guard(Sheet s) {
        Stone k = best(s, 0);
        Shot b = null; float v = -1e9f;
        for (float x = -0.15f; x <= 0.16f; x += 0.075f) for (float z = 1.6f; z < 2.5f; z += 0.4f) {
            Sheet a = new Sheet(); a.copy(s);
            Stone g = new Stone(0, k.x * (k.z - z) / k.z + x, k.z - z);
            a.stones.add(g);
            float m = safe(a) - Math.abs(x);
            if (m > v) { v = m; b = new Shot(g.x, g.z, g.x > 0 ? -1 : 1); }
        }
        return b;
    }

    /** Of the rival's plain throws at your best stone, how many leave you nearest. */
    static float safe(Sheet s) {
        Stone k = best(s, 0);
        int ok = 0, n = 0;
        for (int c = -1; c <= 1; c += 2) for (float r : new float[]{k.z + 0.9f, 19, 26}) for (float o = -0.5f; o <= 0.51f; o += 0.125f) {
            T.copy(s); T.sweep = 0; T.launch(new Shot(k.x + o, r, c), 1, 1); T.settle(); T.clear();
            n++; if (T.count() > 0) ok++;
        }
        return ok / (float) n;
    }
    static boolean covered(Sheet s, Stone k) {
        for (Stone o : s.stones) if (o != k && o.z < k.z - 0.45f && Math.abs(o.x - k.x * o.z / k.z) < 0.30f) return true;
        return false;
    }

    static Shot choose(String p, Sheet s, int left) {
        int n = s.count();
        Stone foe = best(s, 1), me = best(s, 0);
        boolean theirs = n < 0, mine = n > 0;
        if (p.equals("draw")) return draw(s, 0, 13);
        if (p.equals("blind")) return new Shot(0, 13, 1);
        if (p.equals("hit")) return foe != null && foe.far() < 1.9f ? hit(s, foe) : draw(s, 0, 13);
        if (p.equals("rule")) {
            if (theirs) return hit(s, foe);
            if (mine && left > 0 && !covered(s, me)) return guard(s);
            return draw(s, 0, 13);
        }
        if (p.equals("hitdraw")) return theirs ? hit(s, foe) : draw(s, mine ? (me.x > 0 ? -0.7f : 0.7f) : 0, 13);
        if (p.equals("guarddraw")) return mine && left > 0 && !covered(s, me) ? guard(s) : draw(s, 0, 13);
        // Hit theirs; hide yours; and spread out only with the last stone in hand.
        if (p.equals("full")) {
            if (theirs) return hit(s, foe);
            if (!mine) return draw(s, 0, 13);
            // left counts the throws after this one: odd means theirs is the last.
            if (left % 2 == 1) return guard(s);
            return draw(s, me.x > 0 ? -0.8f : 0.8f, 13);
        }
        if (p.equals("brain")) return new Brain().plan(s, 0, left, new Brain.Style(0.85f, 1, 1), 1);
        if (p.equals("open") && s.stones.isEmpty() && left % 2 == 1 && left > 2) return new Shot(0, 10.8f, 1);
        if (p.equals("coach") || p.equals("open")) {
            Coach.Advice v = COACH.advise(s, left, 1);
            KIND[v.kind]++;
            return v.shot;
        }
        if (p.startsWith("tips")) {
            if (theirs) return hit(s, foe);
            if (!mine) return draw(s, 0, 13);
            if (left % 2 == 1 && left <= (p.equals("tips1") ? 1 : 9)) return me.far() < 0.5f ? covered(s, me) ? draw(s, me.x > 0 ? -0.5f : 0.5f, 13) : guard(s) : draw(s, 0, 13);
            return draw(s, me.x > 0 ? -0.8f : 0.8f, 13);
        }
        if (p.equals("spread")) return theirs ? hit(s, foe) : draw(s, mine ? (me.x > 0 ? -0.8f : 0.8f) : 0, 13);
        throw new RuntimeException(p);
    }

    /** Returns points for the policy minus the rival's. */
    static float match(String p, int which, float jitter, long seed, int[] ends) {
        Data.Rival v = Data.RIVALS[which];
        Random r = new Random(seed);
        Sheet s = new Sheet();
        int first = 1, sum = 0;
        for (int e = 0; e < v.ends || sum == 0 && e < 12; e++) {
            s.stones.clear(); s.drag = Data.DRAG[Data.hall(which)]; s.bend = Data.BEND[Data.hall(which)]; s.frost = Data.FROST[Data.hall(which)];
            for (int i = 0; i < v.stones * 2; i++) {
                int side = i % 2 == 0 ? first : 1 - first, left = v.stones * 2 - i - 1;
                Shot h;
                if (side == 0) {
                    h = choose(p, s, left);
                    float jr = h.reach > 16 ? 3 : 1;
                    h = new Shot(h.x + (float) r.nextGaussian() * jitter * 0.0128f, h.reach + (float) r.nextGaussian() * jitter * 0.0345f * jr, h.curl);
                } else h = Brain.throwIt(new Brain().plan(s, 1, left, v.style, 1), v.style.skill, seed * 1000 + e * 100 + i);
                s.sweep = 0; s.launch(h, side, 1); s.settle(); s.clear();
            }
            int n = s.count();
            int own = first == 1 ? 0 : 1;   // 0: we had the last stone
            ends[own * 2]++; ends[own * 2 + 1] += n;
            sum += n;
            if (n != 0) first = n > 0 ? 0 : 1;
        }
        return sum;
    }

    static Shot shaky(Shot h, Random r, float j) { float q = h.reach > 16 ? 3 : 1; return new Shot(h.x + (float) r.nextGaussian() * j * 0.0128f, h.reach + (float) r.nextGaussian() * j * 0.0345f * q, h.curl); }

    static void put(Sheet s, Shot h, int side) { s.sweep = 0; s.launch(h, side, 1); s.settle(); s.clear(); }

    /** What each choice is worth when your stone is nearest and it is your throw: Strategy spot n jitter rival */
    static void spot(int n, float j, int which) {
        Data.Rival v = Data.RIVALS[which];
        String[] names = {"guard", "guardnear", "second", "beside", "clean", "through"};
        float[][] sum = new float[8][names.length]; int[] of = new int[8]; int far = 0;
        for (int k = 0; k < n; k++) {
            Random r = new Random(k * 77 + 5);
            Sheet s = new Sheet();
            s.drag = Data.DRAG[Data.hall(which)]; s.bend = Data.BEND[Data.hall(which)]; s.frost = Data.FROST[Data.hall(which)];
            int total = v.stones * 2, first = k % 2;
            for (int i = 0; i < total; i++) {
                int side = i % 2 == 0 ? first : 1 - first, left = total - i - 1;
                if (side == 0 && s.count() > 0 && left > 0) {
                    of[left]++;
                    for (int q = 0; q < names.length; q++) {
                        Stone me = best(s, 0), foe = best(s, 1);
                        Shot h = q == 0 ? guard(s) : q == 1 ? new Shot(me.x * 0.9f, me.z - 1.5f, me.x > 0 ? -1 : 1) : q == 2 ? draw(s, 0, 13) : q == 3 ? draw(s, me.x > 0 ? -0.8f : 0.8f, 13)
                            : q == 4 ? (foe != null && foe.far() < 2 ? hit(s, foe) : draw(s, 0, 13)) : new Shot(1.9f, 30, 1);
                        if (me.far() > 0.5f) { if (q == 0) of[left]--; if (q == 0) far++; break; }
                        for (int again = 0; again < 2; again++) {
                            Random rr = new Random(k * 991 + i * 13 + again);
                            Sheet u = new Sheet(); u.copy(s);
                            put(u, shaky(h, rr, j), 0);
                            for (int m = i + 1; m < total; m++) {
                                int sd = m % 2 == 0 ? first : 1 - first, lf = total - m - 1;
                                if (sd == 0) put(u, shaky(choose("hit", u, lf), rr, j), 0);
                                else put(u, Brain.throwIt(new Brain().plan(u, 1, lf, v.style, 1), v.style.skill, k * 1000L + m * 10 + again), 1);
                            }
                            sum[left][q] += u.count() / 2f;
                        }
                    }
                }
                if (side == 0) put(s, shaky(choose("hit", s, left), r, j), 0);
                else put(s, Brain.throwIt(new Brain().plan(s, 1, left, v.style, 1), v.style.skill, k * 1000L + i * 10), 1);
            }
        }
        for (int l = 0; l < 8; l++) if (of[l] > 0) {
            StringBuilder b = new StringBuilder("rival " + which + " left " + l + " n " + of[l] + ":");
            for (int q = 0; q < names.length; q++) b.append(String.format("  %s %+.2f", names[q], sum[l][q] / of[l]));
            System.out.println(b);
        }
    }

    public static void main(String[] a) {
        if (a[0].equals("spot")) { spot(Integer.parseInt(a[1]), Float.parseFloat(a[2]), Integer.parseInt(a[3])); return; }
        int n = Integer.parseInt(a[0]);
        float jitter = Float.parseFloat(a[1]);
        for (String p : a[3].split(",")) {
            StringBuilder b = new StringBuilder(String.format("%-10s", p));
            int all = 0, of = 0;
            int[] ends = new int[4];
            for (String w : a[2].split(",")) {
                int won = 0;
                for (int k = 0; k < n; k++) if (match(p, Integer.parseInt(w), jitter, k * 31 + 7, ends) > 0) won++;
                b.append(String.format(" r%s %3d%%", w, won * 100 / n));
                all += won; of += n;
            }
            System.out.println(b + String.format("  all %d%%   end: with last stone %+.2f, without %+.2f", all * 100 / of, ends[1] / (float) Math.max(1, ends[0]), ends[3] / (float) Math.max(1, ends[2])) + (p.equals("coach") || p.equals("open") ? "  advice " + java.util.Arrays.toString(KIND) : ""));
        }
    }
}
