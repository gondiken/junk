package far.desktop;

import far.sim.*;
import java.util.*;

/**
 * A referee who has read the Laws of the Game and not a line of how this game works. Watches attacks as they are filmed: where the ball
 * and the players are, who touches it, and what the game says came of it. Everything is measured here again from the size of a real
 * pitch and the lines as they are painted; nothing is asked of the rules in far.sim. Usage: Referee part of times [examples].
 */
final class Referee {
    // The painted field: touchlines 30 m either side of the middle, the goal line at nought, lines 15 cm wide, and a ball 11 cm in radius.
    private static final double SIDE = 30, PAINT = 0.075, BALL = 0.11, POST = 3.66, BAR = 2.44, HALF = 48, AREA = 20.16, DEEP = 16.5, TEN = 9.15;
    private static final Map<String, Integer> found = new TreeMap<String, Integer>();
    private static final Map<String, Integer> seen = new TreeMap<String, Integer>();
    private static int show;

    private static void breach(String law, String what, String name) {
        Integer n = found.get(law);
        found.put(law, n == null ? 1 : n + 1);
        if (n == null || n < show) System.out.println("BREACH " + law + ": " + what + "; " + name);
    }
    private static void saw(String what) { Integer n = seen.get(what); seen.put(what, n == null ? 1 : n + 1); }

    /** The whole of the ball over the whole of the line. */
    private static boolean out(double x, double z) { return Math.abs(x) > SIDE + PAINT + BALL || z < -PAINT - BALL; }

    static void watch(Reel r, String name) {
        int end = r.over >= 0 ? r.over : r.n - 1, n = r.who.length;
        // Law 9: when the ball went out, and Law 10: whether it was in the goal then.
        int gone = -1;
        boolean goal = false, near = false;
        for (int i = 1; i < r.n; i++) {
            double x = r.ball(i, 0), y = r.ball(i, 1), z = r.ball(i, 2);
            if (!out(x, z)) continue;
            double px = r.ball(i - 1, 0), py = r.ball(i - 1, 1), pz = r.ball(i - 1, 2), q = pz == z ? 1 : Math.max(0, Math.min(1, (pz + PAINT + BALL) / (pz - z)));
            double cx = px + (x - px) * q, cy = py + (y - py) * q;
            gone = i;
            goal = z < 0 && Math.abs(cx) < POST && cy < BAR;
            // Against the back of a post it can go either way.
            near = z < 0 && Math.abs(Math.abs(cx) - POST) < 0.06;
            break;
        }
        int result = r.over >= 0 ? r.field.result : Field.NONE;
        if (gone >= 0) {
            saw(goal ? "goals" : r.ball(gone, 2) < 0 ? "over the goal line" : "over the touchline");
            for (Act a : r.acts) if (a.man >= 0 && a.kind != Act.SLIDE && a.kind != Act.DIVE && a.at > gone + 1 && a.at < r.n && !goal && Math.hypot(a.x - r.ball(a.at, 0), a.z - r.ball(a.at, 2)) < 0.9)
                { breach("9 played after it was out", String.format("act %d by man %d (%s) at step %d, out at %d, ball %.1f %.1f", a.kind, a.man, r.field.men[a.man].ours ? "attack" : "defence", a.at, gone, r.ball(a.at, 0), r.ball(a.at, 2)), name); break; }
            for (int i = 0; i < r.marks(); i++) if (r.mark(i) >= gone) { breach("9 decision with the ball out", String.format("step %d, out at %d, ball %.2f %.2f", r.mark(i), gone, r.ball(r.mark(i), 0), r.ball(r.mark(i), 2)), name); break; }
            if (r.over < 0 || r.over > gone + 60) breach("9 play goes on", String.format("out at %d at %.2f %.2f, over at %d", gone, r.ball(gone, 0), r.ball(gone, 2), r.over), name);
            if (goal && !near && result != Field.GOAL && !(result == Field.OFFSIDE && r.over < gone + 31)) breach("10 goal not given", "result " + result + " step " + gone, name);
        }
        if (result == Field.GOAL && !goal) breach("10 no goal, but given", String.format("ball out %d, end %d", gone, end), name);
        if (result == Field.OUT && (gone < 0 || gone > r.over + 30)) breach("9 called out while in", String.format("over %d ball %.2f %.2f", r.over, r.ball(r.over, 0), r.ball(r.over, 2)), name);
        // Law 3: one keeper, no more than eleven, and nobody waiting off the field but whoever takes a corner.
        int keepers = 0, us = 0, them = 0;
        for (Man m : r.field.men) { if (m.keeper) keepers++; if (m.ours) us++; else them++; }
        if (keepers != 1 || us > 11 || them > 11) breach("3 players", keepers + " keepers, " + us + " against " + them, name);
        // Laws 13 and 17: a dead ball lies still, in its place, and the others keep their distance until it is kicked.
        Act kick = null;
        for (Act a : r.acts) if (a.man >= 0 && a.kind == Act.KICK && a.at >= 0 && (kick == null || a.at < kick.at)) kick = a;
        boolean dead = Math.hypot(r.ball(0, 0) - r.ball(30, 0), r.ball(0, 2) - r.ball(30, 2)) < 0.02;
        if (dead && kick != null) {
            double bx = r.ball(0, 0), bz = r.ball(0, 2);
            boolean corner = bz < 2 && Math.abs(bx) > 25;
            saw(corner ? "corners taken" : "free kicks taken");
            if (corner && Math.hypot(SIDE - Math.abs(bx), bz) > 1 + BALL) breach("17 ball outside the corner arc", String.format("%.2f m from the flag", Math.hypot(SIDE - Math.abs(bx), bz)), name);
            for (int w = 0; w < n; w++) {
                double d = corner ? Math.hypot(r.who[w].x(kick.at) - Math.signum(bx) * SIDE, r.who[w].z(kick.at)) - 1 : Math.hypot(r.who[w].x(kick.at) - bx, r.who[w].z(kick.at) - bz);
                if (!r.field.men[w].ours && d < TEN - 0.05) { breach(corner ? "17 too near a corner" : "13 too near a free kick", String.format("man %d %.2f m", w, d), name); break; }
            }
            if (!corner) for (int w = 0; w < n; w++) if (r.field.men[w].ours) for (int v = 0; v < n; v++) if (r.field.men[v].wall && Math.hypot(r.who[w].x(kick.at) - r.who[v].x(kick.at), r.who[w].z(kick.at) - r.who[v].z(kick.at)) < 1) { breach("13 attacker within a metre of the wall", "man " + w, name); v = w = n; break; }
            // Nobody takes it to themselves.
            Act next = null;
            for (Act a : r.acts) if ((touch(r, a) || saved(r, a)) && a.at > kick.at + 2 && (next == null || a.at < next.at)) next = a;
            if (next != null && next.man == kick.man) breach("13 taken twice by the same player", "step " + next.at, name);
        }
        // Law 11: every ball played by the attack, and who of them is next on it.
        List<Act> all = new ArrayList<Act>();
        for (Act a : r.acts) if (touch(r, a)) all.add(a);
        Collections.sort(all, new Comparator<Act>() { public int compare(Act a, Act b) { return a.at - b.at; } });
        // Two who go up together: only the first of them had it.
        for (int j = all.size() - 1; j > 0; j--) if (all.get(j).kind == Act.HEAD && all.get(j).man != all.get(j - 1).man && all.get(j).at - all.get(j - 1).at <= 4) all.remove(j);
        for (int j = 0; j + 1 < all.size(); j++) {
            Act a = all.get(j), b = all.get(j + 1);
            if (!r.field.men[a.man].ours || !r.field.men[b.man].ours || a.man == b.man || gone >= 0 && b.at > gone || r.over >= 0 && b.at > r.over) continue;
            if (dead && a == kick && r.ball(0, 2) < 2) continue;
            // Seen when the boot met the ball and when the pass was drawn, a few steps before: wrong only when it is wrong at both.
            double least = 9, most = -9;
            for (int s = a.at - 18; s <= a.at; s += 9) { double by = beyond(r, b.man, s); least = Math.min(least, by); most = Math.max(most, by); }
            saw("passes received");
            boolean called = result == Field.OFFSIDE && b.at >= r.over - 40;
// The flag may be for somebody else who played it after that.
            if (called && r.field.who >= 0 && r.field.who != b.man) called = false;
            if (least > 0.5 && !called) breach("11 offside not given", String.format("man %d %.1f m beyond at step %d, plays it at %d", b.man, least, a.at, b.at), name);
            // The flag was already up for the one before, such as off a rebound from the keeper.
            if (called && a.at >= r.over - 40) continue;
            if (most < 0.05 && called) breach("11 given, but was onside", String.format("man %d %.1f m at step %d", b.man, most, a.at), name);
        }
        if (result == Field.OFFSIDE) saw("offsides");
        // Law 12: the keeper's hands stay inside the area, and not for longer than eight seconds.
        int holds = 0;
        for (int i = 0; i < end; i++) {
            int h = r.held(i);
            if (h < 0) { holds = 0; continue; }
            if (!r.field.men[h].keeper) { breach("12 handball", "man " + h + " step " + i, name); break; }
            if (Math.abs(r.ball(i, 0)) > AREA + BALL + PAINT || r.ball(i, 2) > DEEP + BALL + PAINT) { breach("12 keeper's hands outside the area", String.format("%.1f %.1f", r.ball(i, 0), r.ball(i, 2)), name); break; }
            if (++holds > 480) { breach("12 keeper holds it too long", "step " + i, name); break; }
        }
        for (Act a : r.acts) if (a.man >= 0 && a.kind == Act.CATCH && a.at < r.n && a.at >= 0 && touch(r, a) && (Math.abs(a.x) > AREA + 0.2 || a.z > DEEP + 0.2)) { breach("12 caught outside the area", String.format("%.1f %.1f", a.x, a.z), name); break; }
        // Nobody plays on standing well off the field.
        for (int w = 0; w < n; w++) for (int i = 60; i < end; i++) if ((Math.abs(r.who[w].x(i)) > SIDE + 1.5 || r.who[w].z(i) < -1.5) && !(gone >= 0 && i > gone) && Math.hypot(r.who[w].x(i) - r.ball(i, 0), r.who[w].z(i) - r.ball(i, 2)) > 3) { breach("3 off the field", String.format("man %d at %.1f %.1f step %d", w, r.who[w].x(i), r.who[w].z(i), i), name); break; }
        // Nobody can play a ball from afar: whenever it changes its way there is a body at it.
        for (int i = 3; i < Math.min(end, gone >= 0 ? gone : end) - 2; i++) {
            double ax = r.ball(i, 0) - r.ball(i - 1, 0), az = r.ball(i, 2) - r.ball(i - 1, 2), bx = r.ball(i + 1, 0) - r.ball(i, 0), bz = r.ball(i + 1, 2) - r.ball(i, 2), x = r.ball(i, 0), z = r.ball(i, 2);
            boolean frame = z < 1 && Math.abs(Math.abs(x) - POST) < 0.6 || z < 1 && Math.abs(x) < POST + 0.6 && Math.abs(r.ball(i, 1) - BAR) < 0.6, landing = r.ball(i, 1) < 0.35 && Math.abs((r.ball(i + 1, 1) - r.ball(i, 1)) - (r.ball(i, 1) - r.ball(i - 1, 1))) > 0.01;
            if (frame || landing || r.held(i) >= 0 || r.held(i + 1) >= 0 || Math.hypot(bx - ax, bz - az) * 60 < 2) continue;
            if (near(r, i, false) > 1.35) { breach("played by nobody", String.format("step %d ball %.1f %.1f, nearest %.1f m", i, x, z, near(r, i, false)), name); break; }
        }
        // Who had it last when it went out, and so whose ball it is.
        if (gone >= 0 && !goal) {
            Act last = null;
            for (Act a : all) if (a.at <= gone) last = a;
            if (last != null) saw((r.field.men[last.man].ours ? "off the attack, " : "off the defence, ") + (r.ball(gone, 2) < 0 ? "goal line" : "touchline") + ", result " + result);
        }
    }

    private static double near(Reel r, int s, boolean ours) {
        double d = 99;
        for (int w = 0; w < r.who.length; w++) if (!ours || r.field.men[w].ours) d = Math.min(d, Math.hypot(r.who[w].x(s) - r.ball(s, 0), r.who[w].z(s) - r.ball(s, 2)));
        return d;
    }

    private static boolean touch(Reel r, Act a) { return a.man >= 0 && a.at >= 0 && a.at < r.n && a.kind != Act.DIVE && a.kind != Act.POST && Math.hypot(a.x - r.ball(a.at, 0), a.z - r.ball(a.at, 2)) < (a.kind == Act.SLIDE ? 1.0 : 0.5) && Math.hypot(r.who[a.man].x(a.at) - a.x, r.who[a.man].z(a.at) - a.z) < 1.5
        && (a.kind == Act.KICK || turned(r, a.at)); }

    /** A keeper at full stretch who gets a hand to it. */
    private static boolean saved(Reel r, Act a) { return a.man >= 0 && a.kind == Act.DIVE && a.at >= 0 && a.at < r.n && Math.hypot(a.x - r.ball(a.at, 0), a.z - r.ball(a.at, 2)) < 1 && turned(r, a.at); }

    /** Whether the ball changes its way at a step, as it does when somebody has really touched it. */
    private static boolean turned(Reel r, int i) {
        for (int j = i - 2; j <= i + 2; j++) if (j > 1 && j < r.n - 2 && Math.hypot(r.ball(j + 1, 0) - 2 * r.ball(j, 0) + r.ball(j - 1, 0), r.ball(j + 1, 2) - 2 * r.ball(j, 2) + r.ball(j - 1, 2)) * 60 > 0.7) return true;
        return false;
    }

    /** How far somebody of the attack is nearer to the goal line than the ball and the last opponent but one, inside the other half. */
    private static double beyond(Reel r, int man, int s) {
        double a = 1e9, b = 1e9;
        s = Math.max(0, s);
        for (int w = 0; w < r.who.length; w++) if (!r.field.men[w].ours) { double z = r.who[w].z(s); if (z < a) { b = a; a = z; } else if (z < b) b = z; }
        return Math.min(Math.min(b, r.ball(s, 2)), HALF) - r.who[man].z(s);
    }

    /** Every kind of touch a finger can ask for, well meant or wild, near the lines more often than not. */
    static Kick any(Field f, Random r) {
        int k = r.nextInt(10);
        if (k < 6) return Bones.any(f, r);
        if (k < 8) return new Kick((r.nextBoolean() ? 1 : -1) * (24 + r.nextFloat() * 5.4f), 0, 0.6f + r.nextFloat() * 40, (float) r.nextGaussian() * 1.5f, r.nextBoolean(), false).snap();
        if (k < 9) return new Kick(r.nextFloat() * 58.8f - 29.4f, 0, 0.6f + r.nextFloat() * 46, (float) r.nextGaussian(), r.nextBoolean(), false).snap();
        return new Kick(r.nextFloat() * 12 - 6, r.nextFloat() * 4, 0, (float) r.nextGaussian() * 2, false, true).snap();
    }

    public static void main(String[] a) throws Exception {
        int part = Integer.parseInt(a[0]), of = Integer.parseInt(a[1]), times = Integer.parseInt(a[2]);
        show = a.length > 3 ? Integer.parseInt(a[3]) : 0;
        List<Move> all = Bones.moves();
        int attacks = 0;
        for (int n = part; n < all.size() * times; n += of) {
            Random r = new Random(n * 104729L + 11);
            StringBuilder way = new StringBuilder();
            Reel q = new Reel();
            q.open(all.get(n % all.size()), Boots.PLAIN);
            for (int t = 0; t < 6 && q.over < 0; t++) { Kick k = any(q.field, r); way.append(k).append(' '); q.strike(k); }
            if (q.over >= 0) q.after(q.n + 200);
            watch(q, "attack " + n + " move " + n % all.size() + " way " + way);
            attacks++;
        }
        System.out.println(attacks + " attacks");
        for (Map.Entry<String, Integer> e : seen.entrySet()) System.out.println("  " + e.getKey() + ": " + e.getValue());
        int bad = 0;
        for (Map.Entry<String, Integer> e : found.entrySet()) { System.out.println("LAW " + e.getKey() + ": " + e.getValue()); bad += e.getValue(); }
        System.out.println(bad == 0 ? "referee: OK" : "referee: " + bad + " breaches");
        if (bad > 0) System.exit(1);
    }
}
