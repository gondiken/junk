package umber.desktop;

import umber.sim.*;
import java.util.*;

/** Designs a route from a few numbers, then plans a way up it with the climber's own rules. */
public final class Maker {
    /** What a route is made of. Shares are out of the hand holds. */
    static final class Plan {
        int seed;
        float height = 9, gap = 0.42f, wander = 0.6f, extra = 0.5f, feet = 1, run = 4.1f;
        float edges, sides, domes;
        int roots, leaps, bare, streams;
        /** The share of hand holds that are only crust, and the strongest gust. */
        float crust, wind;
        Plan(int seed) { this.seed = seed; }
    }

    static float mix(Random r, float a, float b) { return a + (b - a) * r.nextFloat(); }

    static Hold hand(Plan p, Random r, float x, float y, float side, int n) {
        float k = r.nextFloat();
        int s = p.seed * 31 + n;
        if (k < p.edges) return new Hold(Hold.EDGE, x, y, mix(r, -0.15f, 0.15f), 1, mix(r, 0.05f, 0.09f), s);
        if ((k -= p.edges) < p.sides) return new Hold(Hold.SIDE, x, y, -side, mix(r, 0.35f, 0.75f), 0.01f, s);
        if ((k -= p.sides) < p.domes) return new Hold(Hold.DOME, x, y, 0, 1, 0.05f, s);
        return new Hold(Hold.JUG, x, y, 0, 1, mix(r, 0.04f, 0.08f), s);
    }

    static boolean clear(Route o, float x, float y, float d) {
        for (Hold h : o.holds) {
            if (h.distance(x, y) < d) return false;
            if (h.type == Hold.ROOT && Math.abs(x - h.px) < 0.2f && y > h.y - 0.1f && y < h.py + 0.1f) return false;
        }
        return true;
    }

    static Route draw(Plan p) {
        Random r = new Random(p.seed * 7919L + 13);
        Route o = new Route();
        o.height = p.height;
        o.seed = p.seed;
        int n = (int) Math.ceil(p.height) + 3;
        o.middle = new float[n];
        o.half = new float[n];
        // The line of the climb wanders; the rock follows it.
        float a = mix(r, 0, 6.28f), b = mix(r, 0, 6.28f);
        for (int i = 0; i < n; i++) {
            float w = p.wander * Math.min(1, i / 3f);
            o.middle[i] = w * (float) (Math.sin(i * 0.42 + a) - Math.sin(a) * Math.max(0, 1 - i / 3f) + 0.45 * Math.sin(i * 1.07 + b));
            o.half[i] = mix(r, 1.45f, 2.3f);
        }
        // The first stance, from the ground.
        Hold[] s = {new Hold(Hold.JUG, -0.2f, 1.78f, 0, 1, 0.06f, 1), new Hold(Hold.JUG, 0.24f, 1.72f, 0, 1, 0.06f, 2),
            new Hold(Hold.CHIP, -0.17f, 0.38f, 0, 1, 0.05f, 3), new Hold(Hold.CHIP, 0.2f, 0.32f, 0, 1, 0.05f, 4)};
        o.holds.addAll(Arrays.asList(s));
        o.rings.add(new float[]{0, 2.35f});
        o.stances.add(s);
        float y = 1.75f, ring = 1.75f, side = r.nextBoolean() ? 1 : -1;
        int count = 5, rootsLeft = p.roots, leapsLeft = p.leaps, bareLeft = p.bare, sinceSpecial = 0;
        while (y < p.height - 0.75f) {
            side = -side;
            sinceSpecial++;
            float room = p.height - 1.2f - y;
            if (y - ring > p.run && room > 1.6f) {
                // A ledge to rest on, with two good holds and a ring above it.
                y += 0.42f;
                float mx = o.middle(y);
                Hold ledge = new Hold(Hold.LEDGE, mx, y, 0, 1, mix(r, 0.4f, 0.55f), count++);
                Hold l = new Hold(Hold.JUG, mx - 0.22f, y + 1.38f, 0, 1, 0.06f, count++), g = new Hold(Hold.JUG, mx + 0.24f, y + 1.44f, 0, 1, 0.06f, count++);
                Hold in = new Hold(Hold.JUG, mx + 0.2f * side, y + 0.72f, 0, 1, 0.06f, count++);
                o.holds.add(ledge); o.holds.add(in); o.holds.add(l); o.holds.add(g);
                o.rings.add(new float[]{mx, y + 2.0f});
                o.stances.add(new Hold[]{l, g, ledge, ledge});
                y += 1.42f;
                ring = y;
                sinceSpecial = 0;
                continue;
            }
            float want = 1.8f / (1 + rootsLeft + leapsLeft + bareLeft);
            if (rootsLeft > 0 && sinceSpecial > 2 && room > 2.6f && y > 3 && r.nextFloat() < 0.45f) {
                // A root across a blank stretch: good hold below it, good hold above.
                rootsLeft--;
                sinceSpecial = 0;
                float mx = o.middle(y), len = mix(r, 0.75f, 1.0f);
                float off = 0.46f * side;
                o.holds.add(Hold.root(mx + off, y + 0.42f + len, len, count++));
                Hold catchIt = new Hold(Hold.JUG, mx + off * 1.9f, y + 0.92f, 0, 1, 0.07f, count++);
                o.holds.add(catchIt);
                o.holds.add(new Hold(Hold.CHIP, mx + off * 1.75f, y - 0.15f, 0, 1, 0.05f, count++));
                y += 0.95f;
                for (int i = 0; i < n; i++) if (i > y - 1) o.middle[i] += off * 0.8f * Math.min(1, (i - y + 1));
                continue;
            }
            if (leapsLeft > 0 && sinceSpecial > 3 && room > 2.4f && y > 3 && r.nextFloat() < 0.4f) {
                // Two good feet, a blank stretch, and a big hold only a leap away.
                leapsLeft--;
                sinceSpecial = 0;
                float mx = o.middle(y);
                o.holds.add(new Hold(Hold.JUG, mx - 0.2f, y + 0.05f, 0, 1, 0.06f, count++));
                o.holds.add(new Hold(Hold.JUG, mx + 0.2f, y + 0.05f, 0, 1, 0.06f, count++));
                o.holds.add(new Hold(Hold.JUG, mx - 0.18f, y - 0.72f, 0, 1, 0.06f, count++));
                o.holds.add(new Hold(Hold.JUG, mx + 0.18f, y - 0.72f, 0, 1, 0.06f, count++));
                float up = mix(r, 1.28f, 1.4f), at = mix(r, -0.2f, 0.2f);
                o.holds.add(new Hold(Hold.JUG, mx + at, y + up, 0, 1, 0.16f, count++));
                o.holds.add(new Hold(Hold.CHIP, mx + at - 0.14f, y + 0.42f, 0, 1, 0.05f, count++));
                o.holds.add(new Hold(Hold.CHIP, mx + at + 0.18f, y + 0.36f, 0, 1, 0.05f, count++));
                y += up;
                continue;
            }
            y += p.gap * mix(r, 0.8f, 1.2f);
            float mx = o.middle(y), spread = mix(r, 0.14f, 0.36f);
            boolean bare = bareLeft > 0 && y > 3 && r.nextFloat() < want * 0.2f;
            if (clear(o, mx + side * spread, y, 0.17f)) o.holds.add(hand(p, r, mx + side * spread, y, side, count++));
            // Chips for the feet, a leg's length down.
            if (!bare && r.nextFloat() < p.feet) {
                float fx = mx + side * mix(r, 0.06f, 0.3f), fy = y - 0.62f + mix(r, -0.14f, 0.14f);
                if (clear(o, fx, fy, 0.16f)) o.holds.add(new Hold(Hold.CHIP, fx, fy, 0, 1, 0.04f, count++));
            }
            if (bare) bareLeft--;
            // Others to choose from.
            if (r.nextFloat() < p.extra) {
                float ex = mx + (r.nextBoolean() ? 1 : -1) * mix(r, 0.35f, 0.95f), ey = y + mix(r, -0.2f, 0.2f);
                if (ex > o.left(ey) + 0.3f && ex < o.right(ey) - 0.3f && clear(o, ex, ey, 0.2f)) o.holds.add(hand(p, r, ex, ey, Math.signum(ex - mx), count++));
            }
        }
        float mx = o.middle(p.height);
        // Good holds below the top edge, so that the last move is a pleasure.
        if (clear(o, mx - 0.22f, p.height - 0.45f, 0.14f)) o.holds.add(new Hold(Hold.JUG, mx - 0.22f, p.height - 0.45f, 0, 1, 0.07f, count++));
        if (clear(o, mx + 0.2f, p.height - 0.8f, 0.14f)) o.holds.add(new Hold(Hold.JUG, mx + 0.2f, p.height - 0.8f, 0, 1, 0.07f, count++));
        for (float q : new float[]{-0.2f, 0.18f}) if (clear(o, mx + q, p.height - 1.3f, 0.14f)) o.holds.add(new Hold(Hold.CHIP, mx + q, p.height - 1.3f, 0, 1, 0.05f, count++));
        // No two so close that a finger could not tell them apart.
        for (int i = o.holds.size() - 1; i > 3; i--) {
            Hold one = o.holds.get(i);
            for (int k = 0; k < o.holds.size(); k++) {
                Hold two = o.holds.get(k);
                if (two == one || one.type == Hold.LEDGE || one.type == Hold.ROOT || one.type != Hold.CHIP && two.type == Hold.CHIP) continue;
                boolean rest = false;
                for (Hold[] st : o.stances) for (Hold q : st) if (q == one) rest = true;
                if (!rest && two.distance(one.x, one.y) < 0.19f + one.wide * 0.5f) { o.holds.remove(i); break; }
            }
        }
        surprises(p, o, r);
        o.top = new Hold(Hold.TOP, mx, p.height, 0, 1, 0.75f, count);
        o.holds.add(o.top);
        return o;
    }

    /** Crust, wind and water, on a finished climb; never where it rests. */
    private static void surprises(Plan p, Route o, Random r) {
        o.wind = p.wind;
        Set<Hold> rests = new HashSet<Hold>();
        for (Hold[] st : o.stances) rests.addAll(Arrays.asList(st));
        for (int n = 0; n < p.streams; n++) {
            float[] s = new float[2 + (int) Math.ceil(o.height * 2) + 1];
            s[0] = mix(r, 0.17f, 0.26f);
            float f = mix(r, 0.7f, 1.1f), a = mix(r, 0, 6.28f), side = n % 2 == 0 ? 1 : -1;
            for (int i = 1; i < s.length; i++) {
                float y = (i - 1) / 2f, x = side * 0.3f + 0.6f * (float) Math.sin(y * f + a);
                // Past a rest it runs at the side.
                for (int k = 0; k < o.rings.size(); k++) {
                    float d = Math.abs(y - o.rings.get(k)[1] + 1), w = Math.max(0, 1 - Math.max(0, d - 1.0f) / 1.4f);
                    x += (side * (0.95f + 0.25f * (n / 2)) - x) * w;
                }
                s[i] = o.middle(y) + x;
            }
            // Water falls: it never runs far sideways.
            for (int k = 0; k < 60; k++) for (int i = 2; i < s.length; i++) {
                float d = s[i] - s[i - 1], over = Math.abs(d) - 0.24f;
                if (over > 0) {
                    s[i] -= Math.signum(d) * over / 2;
                    s[i - 1] += Math.signum(d) * over / 2;
                }
            }
            o.streams.add(s);
            for (Hold h : o.holds) if (!rests.contains(h) && h.type != Hold.LEDGE && h.type != Hold.ROOT && Math.abs(h.x - Route.stream(s, h.y)) < s[0] + 0.03f) h.trait = Hold.WET;
        }
        // Two crusts in a row at most on the way up.
        int row = 0;
        if (p.crust > 0) for (Hold h : o.holds) {
            if (h.type == Hold.CHIP || h.type >= Hold.ROOT || rests.contains(h) || h.y < 2.2f || h.y > o.height - 0.6f) continue;
            boolean c = row < 2 && r.nextFloat() < p.crust;
            row = c ? row + 1 : 0;
            if (c) h.trait = Hold.CRUST;
        }
    }

    // ---- Finding a way ------------------------------------------------------------------------------------------------

    static final class Spot implements Comparable<Spot> {
        Hold[] on;
        float gx, gy, gt, score, worst;
        int steps;
        Spot from;
        int limb;
        boolean leap;
        public int compareTo(Spot o) { return Float.compare(score, o.score); }
        String key(Route r) { StringBuilder b = new StringBuilder(); for (Hold h : on) b.append(h == null ? "-" : "" + r.holds.indexOf(h)).append(','); return b.toString(); }
    }

    /** Also considers going back down, for finding a way out of a muddle. */
    static boolean loose;
    /** Moves that have failed too often to try again, as limb and hold. */
    static final Set<String> barred = new HashSet<String>();

    static final class Way { List<Spot> moves = new ArrayList<Spot>(); boolean done; int looked; float best; }

    static void set(Climber c, Spot s) {
        for (Climber.Limb l : c.limbs) {
            Hold h = s.on[l.index];
            l.state = h == null ? Climber.FREE : Climber.ON;
            l.hold = h;
            if (h != null) { l.x = h.at(s.gx + (l.index % 2 == 0 ? -0.15f : 0.15f)); l.y = h.y; c.grip(l); }
        }
        c.cx = c.goalX = s.gx; c.cy = c.goalY = s.gy; c.turn = c.goalTurn = s.gt;
        c.vx = c.vy = c.spin = 0;
    }

    static float high(Spot s) { return s.gy; }

    /** Best first towards the top, over what the four limbs hold. */
    static Way find(Route r, Hold[] start, int most) { return findTo(r, start, null, most); }

    /** To the holds of the next rest, or to the top when that is null. */
    static Way findTo(Route r, Hold[] start, Hold[] rest, int most) {
        Climber p = new Climber();
        p.place(start, start[0].x + 0.2f, start[0].y - 0.7f);
        return findFrom(r, start, rest, most, p.goalX, p.goalY, p.goalTurn);
    }

    static Way findFrom(Route r, Hold[] start, Hold[] rest, int most, float x, float y, float turn) {
        Climber c = new Climber();
        Way w = new Way();
        PriorityQueue<Spot> q = new PriorityQueue<Spot>();
        Map<String, Float> seen = new HashMap<String, Float>();
        Spot s0 = new Spot(); s0.on = start.clone(); s0.gx = x; s0.gy = y; s0.gt = turn;
        q.add(s0);
        Spot best = s0;
        while (!q.isEmpty() && w.looked < most) {
            Spot s = q.poll();
            w.looked++;
            if (high(s) > high(best)) best = s;
            if (rest == null ? s.on[0] == r.top && s.on[1] == r.top : (s.on[0] == rest[0] || s.on[0] == rest[1]) && (s.on[1] == rest[1] || s.on[1] == rest[0]) && s.on[2] == rest[2] && s.on[3] == rest[3]) { w.done = true; best = s; break; }
            for (int i = 0; i < 4; i++) {
                boolean foot = i > 1;
                if (!foot && s.on[1 - i] == null) continue;
                for (Hold h : r.holds) {
                    if (!barred.isEmpty() && barred.contains(i + " " + r.holds.indexOf(h))) continue;
                    if (Math.abs(h.y - s.gy) > 1.9f || h == s.on[i] || rest != null && h.y > Math.max(rest[0].y, rest[1].y) + 0.1f) continue;
                    float dy = h.y - s.gy, dx = h.at(s.gx) - s.gx;
                    if (Math.abs(dx) > 1.1f) continue;
                    if (foot ? dy > 0.05f || dy < -1.05f || (!loose && s.on[i] != null && h.y < s.on[i].y - 0.05f) : dy < (loose ? -0.1f : 0.15f) || dy > 1.75f) continue;
                    int same = 0;
                    for (int k = 0; k < 4; k++) if (k != i && s.on[k] == h) same++;
                    if (same > (h.type >= Hold.LEDGE || h.type == Hold.JUG || h.type == Hold.ROOT ? 1 : 0) && h.type < Hold.LEDGE) continue;
                    set(c, s);
                    Climber.Limb l = c.limbs[i];
                    c.drag(l);
                    boolean can = c.reaches(l, h), leap = false;
                    if (!can) { if (foot || !c.leapable(l, h)) continue; leap = true; }
                    if (!leap && c.strainThen > (loose ? 0.95f : 0.8f)) continue;
                    Spot t = new Spot();
                    t.on = s.on.clone(); t.on[i] = h;
                    if (leap) { for (int k = 0; k < 4; k++) if (k != i) t.on[k] = null; }
                    t.gx = s.gx; t.gy = s.gy; t.gt = s.gt;
                    if (leap) { t.gx = h.x; t.gy = h.y - 0.95f; t.gt = 0; }
                    float[] e = c.settle(t.on, t.gx, t.gy, t.gt);
                    t.gx = e[0]; t.gy = e[1]; t.gt = e[2];
                    if (e[3] > (leap ? 1.0f : 0.8f)) continue;
                    t.worst = Math.max(e[3], c.strainThen);
                    t.steps = s.steps + 1; t.from = s; t.limb = i; t.leap = leap;
                    t.score = t.steps * 0.09f + t.worst * 0.25f + (leap ? 2.6f : 0) + (t.on[2] == null ? 0.35f : 0) + (t.on[3] == null ? 0.35f : 0) - t.gy * 1.0f - 0.25f * (t.on[0] == null ? 0 : t.on[0].y) - 0.25f * (t.on[1] == null ? 0 : t.on[1].y)
                        - 0.12f * (t.on[2] == null ? t.gy - 1.2f : t.on[2].y) - 0.12f * (t.on[3] == null ? t.gy - 1.2f : t.on[3].y);
                    String key = t.key(r);
                    Float old = seen.get(key);
                    if (old != null && old <= t.score) continue;
                    seen.put(key, t.score);
                    q.add(t);
                }
            }
        }
        w.best = high(best);
        for (Spot s = best; s.from != null; s = s.from) w.moves.add(0, s);
        return w;
    }
}
