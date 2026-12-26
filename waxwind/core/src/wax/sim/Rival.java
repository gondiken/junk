package wax.sim;

/** A computer sailor. It steers the same boat, sees the same wind and weighs a handful of headings a few times a second. */
public final class Rival {
    public final Boat boat;
    /** 0 dull to 1 sharp: how far it looks for wind, how soon it reacts, how well its sail is set. */
    public final float wit;
    /** Late rivals like to sit on the wind of whoever they race. */
    public final boolean hunter;
    private float wait, since = 9;
    private boolean right;
    private int choice = -1;
    private final int id;
    /** What a sailor pays no heed to: the dark water, the pale water, and what a turn costs. For pupils of the coach and for tests. */
    public boolean noGusts, noLee, turner;
    /** A practice boat of the coach comes to meet the player. */
    public boolean meeting;
    /** Or it zigzags as it was told: how far across it sails before each turn. After the last it finds its own way. */
    public float[] legs;
    private int leg;

    public Rival(Boat boat, float wit, boolean hunter, int id) {
        this.boat = boat;
        // Below zero only the sail is set worse still.
        this.wit = Math.max(0, wit);
        this.hunter = hunter;
        this.id = id;
        boat.skill = wit < 0 ? 0.84f + 0.44f * wit : 0.84f + 0.19f * wit;
    }

    public void begin(float delay) {
        wait = delay;
        choice = -1;
    }

    /** One of: 0 straight at the gate, 1 and 2 up the wind with it from the right or left, 3 and 4 down it, then dodges. */
    private float heading(int c, float gx, float gy, float from, float air) {
        switch (c) {
            case 1: return from - Polar.up(air);
            case 2: return from + Polar.up(air);
            case 3: return from - Polar.down(air);
            case 4: return from + Polar.down(air);
            case 5: return (float) Math.atan2(gx - boat.x, gy - boat.y) - 0.45f;
            case 6: return (float) Math.atan2(gx - boat.x, gy - boat.y) + 0.45f;
            case 7: return boat.heading - 0.38f;
            case 8: return boat.heading + 0.38f;
            default: return (float) Math.atan2(gx - boat.x, gy - boat.y);
        }
    }

    public void think(Race r, float dt) {
        if (boat.waiting || boat.spin > 0) return;
        Course.Gate g = r.next(boat);
        Wind w = r.wind;
        if (g == null) {
            boat.aim = boat.airFrom + (boat.x > 0 ? 1.9f : -1.9f);
            boat.hug = 0;
            if (U.abs(boat.x) > r.course.side - 9) boat.waiting = true;
            // Whoever has finished as well gets room to be cheered.
            Boat o = r.boats[0];
            float dx = boat.x - o.x, dy = boat.y - o.y, d = dx * dx + dy * dy;
            if (boat != o && r.out(o) && d < 32 * 32) {
                boat.waiting = d > 22 * 22 && boat.waiting;
                float h = (float) Math.atan2(dx, dy), up = Polar.up(boat.airSpeed), off = U.wrap(h - boat.airFrom);
                boat.aim = U.abs(off) < up ? boat.airFrom + (off < 0 ? -up : up) : h;
            }
            return;
        }
        // Aim inside the gate, on the side that is nearer.
        float room = Math.max(1, g.half - 3), al = U.clamp(g.along(boat.x, boat.y), -room, room);
        if (r.holds(boat)) al = U.clamp(boat.x - g.x, -room, room);
        float tx = g.x + g.ux * al, ty = g.y + g.uy * al;
        float side = g.across(boat.x, boat.y) > 0 ? 1 : -1;
        // Carry on a boat's length beyond the line.
        tx += g.uy * side * 2.5f;
        ty -= g.ux * side * 2.5f;
        if (r.holds(boat) && boat.y > -2) ty = -10;
        if (meeting) {
            meet(r);
            return;
        }
        if (legs != null && leg < legs.length) {
            boat.hug = legs[leg] > boat.x ? -1 : 1;
            if (U.abs(legs[leg] - boat.x) < 2) leg++;
            return;
        }
        wait -= dt;
        since += dt;
        if (U.wrap(boat.airFrom - boat.heading) > 0 != right) {
            right = !right;
            since = 0;
        }
        if (wait > 0 && choice >= 0) {
            follow(tx, ty);
            return;
        }
        wait = 0.75f - 0.5f * wit;
        reads = wit >= SHARP && !noGusts && !r.holds(boat) && r.passed[r.index(boat)] >= 0;
        if (reads) {
            read(r, g);
            follow(tx, ty);
            return;
        }
        float best = 1e9f;
        int pick = 0;
        float from = w.angle();
        boolean danger = false;
        for (int c = 0; c < 9; c++) {
            float h = heading(c, tx, ty, boat.airFrom, boat.airSpeed), rel = U.wrap(boat.airFrom - h);
            if (U.abs(rel) < Polar.up(boat.airSpeed) - 0.06f) continue;
            float cost = 0, X = boat.x, Y = boat.y, left = 5 + 4 * wit;
            float gap = U.sqrt((tx - X) * (tx - X) + (ty - Y) * (ty - Y));
            if (rel > 0 != right && !turner) cost += U.abs(rel) < 1.4f ? 3.2f + Math.max(0, 5 - since) * 0.7f : 0.6f + Math.max(0, 3 - since) * 0.5f;
            cost += U.abs(U.wrap(h - boat.heading)) * 0.35f;
            // No need to look far past the gate.
            left = Math.min(left, 2.5f + gap / 3.5f);
            int n = 6;
            boolean through = false;
            float ca = g.across(X, Y);
            float part = left / n, used = 0;
            float vx = U.sin(h) * Math.max(2, boat.speed), vy = U.cos(h) * Math.max(2, boat.speed);
            for (int i = 0; i < n; i++) {
                w.at(X, Y, boat);
                // A dull sailor half trusts what the water shows.
                // The patches come down to meet the boat, so it is their later place that counts.
                float seen = w.base * (noGusts ? 1 : w.later(X, Y, used)) * (noLee ? 1 : 1 - w.lee);
                float air = U.mix(w.base * 0.95f, seen, 0.25f + 0.75f * wit);
                float a = (float) Math.atan2(-w.vx, -w.vy), hh = c >= 1 && c <= 2 ? heading(c, tx, ty, a, air) : h;
                float v = Polar.speed(hh - a, air), leg = part, off = U.wrap(hh - a);
                // Close to the wind the hull slides a little to leeward.
                hh += Math.signum(off) * Polar.LEEWAY * (1 - U.step(0.9f, 1.6f, U.abs(off)));
                if (c == 0 && v * part > gap) leg = gap / Math.max(0.3f, v);
                float ox = X, oy = Y;
                X += U.sin(hh) * v * leg;
                Y += (U.cos(hh) * v + r.course.tide(X)) * leg;
                float na = g.across(X, Y);
                if (na * ca < 0) {
                    float k = ca / (ca - na), px = U.mix(ox, X, k), py = U.mix(oy, Y, k);
                    if (U.abs(g.along(px, py)) < g.half - 1.8f) {
                        through = true;
                        X = px;
                        Y = py;
                        used += leg * k;
                        break;
                    }
                }
                ca = na;
                gap -= v * leg;
                used += leg;
                if (U.abs(X) > r.course.side - 4) cost += 5;
                if (Y > r.course.top - 4 || Y < r.course.bottom + 4) cost += 5;
                for (Course.Island l : r.course.islands) {
                    float ix = X - l.x, iy = Y - l.y, q = l.r + 3.2f;
                    if (ix * ix + iy * iy < q * q) cost += 9;
                }
                if (c == 0 && gap < 0.1f) break;
            }
            float tide = r.course.tide(X);
            float air = w.base;
            float left2 = through ? 0 : Polar.time(tx - X, ty - Y - tide * 4, from, air);
            // After the gate comes the next one: leave this one on the good side.
            if (through) left2 = after(r, X, Y, from, air);
            else left2 += after(r, tx, ty, from, air);
            for (Course.Island l : r.course.islands) left2 += behind(X, Y, tx, ty, l);
            // The buoy that is not the opening: a line that would cross outside the gate needs room.
            for (Boat o : r.boats) {
                // Others who are home keep out of the way; round the player's boat, seen close up then, the rest go wide.
                boolean home = r.out(o);
                if (o == boat || o.waiting || home && o != r.boats[0]) continue;
                float m = Rules.meets(boat, vx, vy, o, home ? 11 : Rules.yields(boat, o) ? 5.2f : 3.9f, 3.6f + 1.8f * wit);
                if (m < 0) continue;
                danger = true;
                cost += home || Rules.yields(boat, o) ? 11 - m : 2.4f - 0.3f * m;
            }
            if (hunter && r.boats[0] != boat) cost += hunt(r, h);
            float total = used + left2 + cost - (c == choice ? 0.4f : 0);
            if (total < best) {
                best = total;
                pick = c;
            }
        }
        if (danger) wait *= 0.35f;
        choice = pick;
        follow(tx, ty);
    }

    /** From this wit on a sailor reads the whole water before the gate, not only what lies close ahead. */
    private static final float SHARP = 0.45f;
    private boolean reads;
    private float course;
    private int near;

    /** Tries the ways out from here for a few seconds and asks the route how long the rest takes. */
    private void read(Race r, Course.Gate g) {
        Route way = r.route(r.passed[r.index(boat)]);
        Wind w = r.wind;
        float up = Polar.up(boat.airSpeed), best = 1e9f;
        int took = near;
        boolean danger = false;
        for (int c = -11; c <= 11; c++) {
            if (c == 0) continue;
            int side = c > 0 ? 1 : -1;
            // The wind comes over the right side when side is 1; the closest course first, then ever wider ones.
            float off = up + (U.PI - up) * (Math.abs(c) - 1) / 10f, h = U.wrap(boat.airFrom - side * off);
            float X = boat.x, Y = boat.y, t = 0, cost = 0, ca = g.across(X, Y), end = -1;
            float vx = U.sin(h) * Math.max(2, boat.speed), vy = U.cos(h) * Math.max(2, boat.speed);
            if (side > 0 != right) cost += off < 1.4f ? Route.TACK + Math.max(0, 5 - since) * 0.7f : Route.GYBE + Math.max(0, 3 - since) * 0.5f;
            else cost += U.abs(U.wrap(h - boat.heading)) * 0.3f;
            // Somebody's pale trail goes along with the boat as long as it holds its course.
            if (!noLee && U.abs(U.wrap(h - boat.heading)) < 0.45f) cost += boat.lee * 6;
            for (int i = 0; i < 4 && end < 0; i++) {
                w.at(X, Y, boat);
                float a = (float) Math.atan2(-w.vx, -w.vy), air = w.base * w.later(X, Y, t) * (noLee ? 1 : 1 - w.lee), hh = Math.abs(c) == 1 ? a - side * Polar.up(air) : h;
                float v = Math.max(0.5f, Polar.speed(hh - a, air)), o2 = U.abs(U.wrap(hh - a)), leg = 0.8f, ox = X, oy = Y;
                hh -= side * Polar.LEEWAY * (1 - U.step(0.9f, 1.6f, o2));
                X += U.sin(hh) * v * leg;
                Y += (U.cos(hh) * v + r.course.tide(X)) * leg;
                float na = g.across(X, Y);
                if (na * ca < 0) {
                    float k = ca / (ca - na), px = U.mix(ox, X, k), py = U.mix(oy, Y, k);
                    if (U.abs(g.along(px, py)) < g.half - 1.8f) {
                        t += leg * k;
                        end = after(r, px, py, w.angle(), w.base);
                        break;
                    }
                }
                ca = na;
                t += leg;
                if (U.abs(X) > r.course.side - 4 || Y > r.course.top - 4 || Y < r.course.bottom + 4) cost += 5;
                for (Course.Island l : r.course.islands) {
                    float ix = X - l.x, iy = Y - l.y, q = l.r + 3.0f;
                    if (ix * ix + iy * iy < q * q) cost += 9;
                }
            }
            if (end < 0) {
                end = way.from(X, Y, side > 0);
                w.at(X, Y, boat);
                if (!noLee) cost += w.lee * 3;
            }
            for (Boat o : r.boats) {
                boolean home = r.out(o);
                if (o == boat || o.waiting || home && o != r.boats[0]) continue;
                float m = Rules.meets(boat, vx, vy, o, home ? 11 : Rules.yields(boat, o) ? 5.2f : 3.9f, 3.6f + 1.8f * wit);
                if (m < 0) continue;
                danger = true;
                cost += home || Rules.yields(boat, o) ? 11 - m : 2.4f - 0.3f * m;
            }
            if (hunter && r.boats[0] != boat) cost += hunt(r, h);
            float total = t + end + cost - (c == near ? 0.3f : 0);
            if (total < best) {
                best = total;
                took = c;
                course = h;
            }
        }
        if (danger) wait *= 0.35f;
        near = took;
        choice = 0;
    }

    private float after(Race r, float x, float y, float from, float air) {
        int k = r.passed[r.index(boat)] + 1;
        if (k < 1 || k >= r.course.gates.length || r.holds(boat)) return 0;
        Course.Gate g = r.course.gates[k];
        return Polar.time(g.x - x, g.y - y, from, air);
    }

    /** Extra seconds for having an island in the way. */
    private static float behind(float x, float y, float tx, float ty, Course.Island l) {
        float dx = tx - x, dy = ty - y, d2 = dx * dx + dy * dy + 0.01f, k = U.clamp(((l.x - x) * dx + (l.y - y) * dy) / d2, 0, 1);
        float cx = x + dx * k - l.x, cy = y + dy * k - l.y, q = l.r + 3;
        return k <= 0 || k >= 1 || cx * cx + cy * cy > q * q ? 0 : 1.5f + l.r * 0.12f;
    }

    /** A small prize for a course that keeps this boat's lee on the player. */
    private float hunt(Race r, float h) {
        Boat p = r.boats[0];
        float dx = p.x - boat.x, dy = p.y - boat.y, d = U.sqrt(dx * dx + dy * dy);
        if (d > 45 || d < 5) return 0;
        // Keep straight up the wind of the player: compare the bearing with the lee's.
        float down = boat.airFrom + U.PI, off = U.wrap((float) Math.atan2(dx, dy) - down);
        if (U.abs(off) > 0.9f) return 0;
        boolean same = U.wrap(boat.airFrom - h) > 0 == U.wrap(p.airFrom - p.heading) > 0;
        return same ? -1.3f : 0;
    }

    /** Comes to where the player will be; once near it holds its course, or goes round behind when it has to give way. */
    private void meet(Race r) {
        Boat p = r.boats[0];
        float dx = p.x - boat.x, dy = p.y - boat.y, d = U.sqrt(dx * dx + dy * dy);
        boat.hug = 0;
        if (d > 20 && !met) {
            float t = d / Math.max(4, boat.speed + 3);
            boat.aim = (float) Math.atan2(dx + p.gx * t, dy + p.gy * t);
            // The one with the right of way comes up the wind.
            float rel = U.wrap(boat.airFrom - boat.aim);
            if (Rules.yields(p, boat) && rel > 0) boat.aim = boat.airFrom - U.clamp(rel, Polar.up(boat.airSpeed), 1.02f);
        } else {
            if (!met) port = U.wrap(boat.airFrom - boat.heading) < 0;
            met = true;
            if (Rules.yields(boat, p) && d < 26) boat.aim = (float) Math.atan2(dx - U.sin(p.heading) * 15, dy - U.cos(p.heading) * 15);
            // It keeps the wind on the side it had, so that who goes first stays the same.
            float rel = U.wrap(boat.airFrom - boat.aim);
            if (rel < 0 != port) boat.aim = boat.airFrom + (port ? 1 : -1) * (U.PI - 0.12f);
        }
    }

    private boolean met, port;

    /** The course this sailor would steer with the boat now, without touching the helm. */
    public float advise(Race r, float dt) {
        Boat b = boat;
        float aim = b.aim;
        int hug = b.hug;
        boolean waiting = b.waiting;
        b.waiting = false;
        think(r, dt);
        float h = b.hug != 0 ? b.airFrom - b.hug * Polar.up(b.airSpeed) : b.aim;
        b.aim = aim;
        b.hug = hug;
        b.waiting = waiting;
        return h;
    }

    private void follow(float tx, float ty) {
        Boat b = boat;
        if (reads) {
            b.hug = Math.abs(near) == 1 ? near : 0;
            if (b.hug == 0) b.aim = course;
            return;
        }
        b.hug = choice == 1 ? 1 : choice == 2 ? -1 : 0;
        if (b.hug != 0) return;
        float h = heading(choice, tx, ty, b.airFrom, b.airSpeed);
        // Never closer to the wind than the sail can stand.
        float rel = U.wrap(b.airFrom - h), u = Polar.up(b.airSpeed);
        if (U.abs(rel) < u) h = b.airFrom - (rel > 0 ? u : -u);
        b.aim = h;
    }
}
