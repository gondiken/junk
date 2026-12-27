package far.desktop;

import far.gfx.*;
import far.sim.*;
import java.util.*;

/** Every goal of the story with all its joy, and as many attacks that fail, watched for skin that is drawn out. Usage: Skins part of [examples]. */
final class Skins {
    /** How long the most drawn out tenth of each part may get: beyond what reaching, bending and running need. */
    private static final float[] MOST = {1.7f, 1.7f, 2.6f, 1.8f, 1.7f, 2.7f, 1.8f, 1.7f};

    /** The story's own way to each goal and all that follows it; after those, attacks by somebody less careful. */
    static Reel film(List<Move> all, int n) {
        if (n >= all.size()) return Bones.attack(all, n, null);
        Reel r = new Reel();
        r.open(all.get(n), Boots.PLAIN);
        for (Kick k : all.get(n).way) if (r.over < 0) r.strike(k);
        if (r.over >= 0) r.after(r.over + 700);
        return r;
    }

    /** One step of somebody, who looks where the game has them look. */
    static void step(Motion m, Reel r, int k, int i) {
        float lx = r.ball(i, 0), ly = r.ball(i, 1), lz = r.ball(i, 2);
        if (r.over >= 0 && r.field.result == Field.GOAL && r.field.men[k].ours && i > r.over + 25) {
            Track q = r.who[r.field.striker()];
            boolean out = k == r.field.striker() || i > r.over + 230 + k * 9;
            lx = out ? r.field.feastX * 1.1f + 1 : q.x(i); ly = 1.6f; lz = out ? r.field.feastZ + 9 : q.z(i);
        }
        m.sees(r, i, k);
        m.step(r.who[k], i, r.acts, k, lx, ly, lz);
    }

    public static void main(String[] a) throws Exception {
        int part = Integer.parseInt(a[0]), of = Integer.parseInt(a[1]), show = a.length > 2 ? Integer.parseInt(a[2]) : 0;
        List<Move> all = Bones.moves();
        Skin[] skin = {new Skin(Body.of(false)), new Skin(Body.of(true))};
        int[][] many = new int[Skin.PARTS.length][400];
        int[] over = new int[Skin.PARTS.length];
        float[] worst = new float[Skin.PARTS.length];
        long seen = 0;
        for (int n = part; n < all.size() * 2; n += of) {
            Reel r = film(all, n);
            int w = r.who.length;
            Body[] shape = new Body[w]; float[] tall = new float[w], fall = new float[w]; Motion[] o = new Motion[w]; float[][] b = new float[w][]; int[][] ill = new int[w][Skin.PARTS.length];
            for (int i = 0; i < w; i++) { shape[i] = Body.of(i % 2 == 1); tall[i] = 1; o[i] = new Motion(shape[i], 1, i); b[i] = o[i].out; }
            Flesh f = new Flesh(shape, tall);
            for (int i = 0; i < r.n; i++) {
                for (int k = 0; k < w; k++) {
                    step(o[k], r, k, i); fall[k] = o[k].fall;
                }
                f.step(b, fall);
                f.carry(r, i, b);
                for (int k = 0; k < w; k++) for (int p = (i + k) % 2; p < Skin.PARTS.length; p += 2) {
                    float s = skin[k % 2].pulled(b[k], p);
                    seen++;
                    many[p][Math.min(399, (int) (s * 100))]++;
                    worst[p] = Math.max(worst[p], s);
                    if (s > MOST[p]) { if (ill[k][p] <= i) { over[p]++; if (over[p] <= show) System.out.printf("%s %.2f times as long: attack %d man %d step %d of %d mood %d%n", Skin.PARTS[p], s, n, k, i, r.over, r.who[k].mood(i)); } ill[k][p] = i + 30; }
                }
            }
            f.free();
        }
        int bad = 0;
        for (int p = 0; p < Skin.PARTS.length; p++) {
            long sum = 0, all2 = 0; for (int c : many[p]) all2 += c;
            StringBuilder q = new StringBuilder();
            float[] at = {0.5f, 0.99f, 0.999f, 0.9999f}; int j = 0;
            for (int c = 0; c < 400 && j < 4; c++) { sum += many[p][c]; while (j < 4 && sum >= all2 * at[j]) { q.append(String.format(" %.2f", c / 100f)); j++; } }
            System.out.printf("%-9s half, 99, 99.9, 99.99%%:%s, worst %.2f; too long %d times%n", Skin.PARTS[p], q, worst[p], over[p]);
            bad += over[p];
        }
        System.out.println(bad == 0 ? "skin: OK" : "skin: drawn out " + bad + " times");
        if (bad > 0) System.exit(1);
    }
}
