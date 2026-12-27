package nose.desktop;

import nose.sim.*;
import java.util.Random;

/** Test players of different skill fight the rivals: Robots road|bowl from to fights. The hands shake, so this uses chance; the game doesn't. */
public final class Robots {
    /** How late and crooked its hands are, how fast it swipes, and which ideas it knows. */
    static final class Hand { final String name; final float late, crook, fly, every; final boolean waits, steals, shoots, spits, catches; Hand(String n, float l, float c, float f, float e, boolean w, boolean s, boolean sh, boolean sp, boolean ca) { name = n; late = l; crook = c; fly = f; every = e; waits = w; steals = s; shoots = sh; spits = sp; catches = ca; } }
    static final Hand[] HANDS = {
        new Hand("tapper", .30f, .60f, .50f, .50f, false, false, false, false, false),       // taps and swipes at random
        new Hand("child", .11f, .30f, .48f, .90f, false, false, false, true, true),
        new Hand("spammer", .06f, .14f, .40f, .30f, false, false, false, false, false),      // swipes only, as fast as it can
        new Hand("noplan", .085f, .20f, .42f, .60f, false, false, false, true, true),         // ordinary hands, no plan
        new Hand("planner", .085f, .20f, .42f, .60f, true, true, true, true, true),          // the same hands, waits for full cheeks
        new Hand("master", .035f, .08f, .36f, .40f, true, true, true, true, true)};
    static final int[] START = {Part.LEAVES, Part.OLIVE, Part.OLIVE, Part.PEAR, Part.APPLE, Part.APPLE, Part.CORN};

    static Duel fight(Rival r, Hand h, long seed, int[] wears) {
        Random q = new Random(seed); int[] mine = wears.clone(); Rival s = r; if (r.trick == Duel.MIRROR) s.wears = mine.clone(); final Duel d = new Duel(s, "lemon", mine, 3); float next = 1; int planned = -1; float when = 0; boolean will = false; float was = 0, now = 0;
        for (int f = 0; f < 120 * 400 && d.over < 0; f++) {
            if (f % 12 == 0) { was = now; now = d.foe.x(); } d.step(); float t = d.time;
            if (h == HANDS[0]) { if (t > next) { next = t + h.every * (float) (.5 + q.nextDouble()); if (q.nextBoolean()) d.tap(); else d.spit((float) q.nextGaussian() * .8f, .62f + (float) q.nextGaussian() * .8f, h.fly, 0); } continue; }
            Shot c = d.coming(.6f);
            if (h.catches && c != null && c.number != planned) { planned = c.number; boolean bad = c.part == null && (c.hot && !strong(d) || d.you.full()); if (c.part != null && c.returned) bad = false; will = !bad && !(q.nextFloat() < h.late * 1.6f); when = t + Math.max(0, c.left() - .12f) + (float) q.nextGaussian() * h.late * (d.you.cry > 0 ? 1.3f : 1); if (bad && h.shoots && t > next - .3f) { shoot(d, c, h, q); next = t + h.every * .6f; } }
            if (will && t >= when) { will = false; d.tap(); }
            if (t > next) {
                boolean full = d.you.store.size() > 0, go = d.golden() || !h.waits; if (h.waits && !go) { go = d.busy() && d.state != Duel.REST || d.you.full() && d.coming(.9f) != null; }
                Shot own = null; if (h.shoots) for (Shot a : d.air) if (a.from == 0 && a.part != null && a.t > .1f && a.t < .7f) own = a;
                if (own != null) { shoot(d, own, h, q); next = t + .3f; continue; }
                if (!go) continue;
                if (h.waits && d.coming(.40f) != null && !d.you.full()) continue; // bites first
                int g = goal(d, h, (int) (t * .3f)); float x = d.foe.x() + d.foe.slotX(g) + (float) q.nextGaussian() * h.crook, y = d.foe.y() + d.foe.slotY(g) + (float) q.nextGaussian() * h.crook; if (h.waits) x += -d.gust() * h.fly + (r.twist == Duel.SWING ? (now - was) * 10 * h.fly : 0); if (d.spit(x, y, h.fly * (float) (1 + q.nextGaussian() * .1), 0)) next = t + (full && h.waits ? .2f : h.every) * (float) (.8 + .4 * q.nextDouble());
            }
        }
        return d;
    }
    static boolean strong(Duel d) { return d.you.worn[Part.TEETH] != null && d.you.worn[Part.TEETH].kind.id == Part.WALNUT; }
    static void shoot(Duel d, Shot a, Hand h, Random q) { float w = .30f, u = Math.min(1, (a.t + w * .5f) / a.time), k = 4 * u * (1 - u), x = a.x0 + (a.x1 - a.x0) * u + a.bend * k, y = a.y0 + (a.y1 - a.y0) * u + a.lob * k, z = a.z0 + (a.z1 - a.z0) * u - a.arc * k, f = 13.2f / (13.2f + z); d.spit(x * f + (float) q.nextGaussian() * h.crook, .35f + (y - .35f) * f + (float) q.nextGaussian() * h.crook, h.fly, 0); }
    static int goal(Duel d, Hand h, int n) {
        if (h.steals) { if (d.foe.store.size() > 0 || d.state == Duel.LOADING) { if (d.foe.worn[4] != null) return 4; if (d.foe.worn[5] != null) return 5; } float l = -1; int b = -1; for (int s = 0; s < 6; s++) if (d.foe.worn[s] != null) { float v = d.foe.worn[s].loose() * 3 - d.foe.worn[s].hp * .2f; if (s == Part.NOSE) v += .3f; if (b < 0 || v > l) { l = v; b = s; } } if (b >= 0) return b; return Part.TEETH; }
        for (int i = 0; i < 7; i++) { int s = (n + i) % 7; if (d.foe.worn[s] != null && s != Part.TEETH) return s; } return Part.TEETH;
    }
    public static void main(String[] a) {
        boolean road = a[0].equals("road"); int from = Integer.parseInt(a[1]), to = Integer.parseInt(a[2]), n = Integer.parseInt(a[3]); System.out.printf("%-28s", "won in 100, seconds"); for (Hand h : HANDS) System.out.printf("%16s", h.name); System.out.println();
        for (int i = from; i <= to; i++) { Rival r = road ? Rivals.road(i) : Rivals.bowl(i); System.out.printf("%2d %-25s", i, r.name); for (Hand h : HANDS) { int w = 0, stuck = 0; float t = 0; for (int k = 0; k < n; k++) { Duel d = fight(road ? Rivals.road(i) : Rivals.bowl(i), h, i * 1000L + k, START); if (d.over == 0) w++; if (d.over < 0) stuck++; t += d.time; } System.out.printf("%8d %4.0f%3s", w * 100 / n, t / n, stuck > 0 ? "!" + stuck : ""); } System.out.println(); }
    }
}
