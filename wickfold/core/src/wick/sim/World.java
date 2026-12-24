package wick.sim;

import java.util.ArrayList;
import java.util.List;

/** The valley while it is played: every animal decides for itself, sixty times a second. The same moves always give the same outcome. */
public final class World {
    public static final float DT = 1 / 60f;
    public static final int HOME = 1, LOST = 2, BLEAT = 3, HOP = 4, BARK = 5, BOLT = 6, SNATCH = 7, DROP = 8, HOWL = 9, STAMP = 10, SPLASH = 11, MUNCH = 12, WON = 13, FAILED = 14, HIT = 15, RUMBLE = 16, THUNDER = 17, GATE = 18;

    public final Land land;
    public final List<Beast> flock = new ArrayList<Beast>();
    public final List<Dog> dogs = new ArrayList<Dog>();
    public final List<Wolf> wolves = new ArrayList<Wolf>();
    public Dog rival;
    public int home, lost, mine, theirs;
    /** What all of them count in a contest, and those that are gone. */
    public int worth, gone;
    /** Seconds until the next thunder, and how bright its lightning still is. */
    public float thunder = 7, flash;
    private float quiet;
    /** 0 playing, 1 won, -1 failed. */
    public int over;
    public float time;
    private int seed;
    /** Pale and dark ones have folds of their own here. */
    private boolean sorted;

    // What happened since the game last looked: kind, x, y, which.
    public final float[] news = new float[4 * 128];
    public int told;

    void tell(int what, float x, float y, int who) {
        if (told >= 128) return;
        news[told * 4] = what;
        news[told * 4 + 1] = x;
        news[told * 4 + 2] = y;
        news[told++ * 4 + 3] = who;
    }

    public World(Land land, int seed) {
        this.land = land;
        this.seed = seed * 7919 + land.w * 31 + land.h;
        for (Land.Fold f : land.folds) {
            f.inside = 0;
            if (f.takes == Land.DARK) sorted = true;
        }
        for (Land.Start s : land.starts)
            for (int i = 0; i < s.count; i++) {
                // Sunflower places, so that a flock starts evenly spread.
                double r = s.count == 1 ? 0 : s.r * Math.sqrt((i + 0.5) / s.count), a = i * 2.39996 + s.x;
                Beast b = new Beast(s.kind, flock.size(), (float) (s.x + r * Math.cos(a)), (float) (s.y + r * Math.sin(a)), next() < 0.5f ? -1 : 1, next());
                b.vx = (next() - 0.5f) * 0.1f;
                flock.add(b);
                worth += s.kind.worth;
            }
        for (float[] d : land.dogs) dogs.add(new Dog(d[0], d[1], dogs.isEmpty() || !land.duel));
        if (land.duel) rival = dogs.get(1);
        for (float[] w : land.wolves) wolves.add(new Wolf(w[0], w[1]));
        for (int i = 0; i < wolves.size(); i++) wolves.get(i).wait = (land.storm ? 13 : 5) + i * 5;
    }

    private float next() {
        seed = seed * 1103515245 + 12345;
        return (seed >>> 8 & 0xFFFF) / 65536f;
    }

    public float nearest(float x, float y) {
        float best = 1e9f;
        for (int i = 0; i < flock.size(); i++) {
            Beast b = flock.get(i);
            if (b.free() && b.kind != Kind.FURY) best = Math.min(best, (b.x - x) * (b.x - x) + (b.y - y) * (b.y - y));
        }
        return (float) Math.sqrt(best);
    }

    static boolean cross(float ax, float ay, float bx, float by, float cx, float cy, float dx, float dy) {
        float a = (bx - ax) * (cy - ay) - (by - ay) * (cx - ax), b = (bx - ax) * (dy - ay) - (by - ay) * (dx - ax);
        float c = (dx - cx) * (ay - cy) - (dy - cy) * (ax - cx), d = (dx - cx) * (by - cy) - (dy - cy) * (bx - cx);
        return a * b < 0 && c * d < 0;
    }

    // ---- The dog's orders ------------------------------------------------------------------------------------------------------

    /** Sends the dog to a place, in a wide arc if the flock is in its way. */
    public void send(Dog d, float tx, float ty) {
        d.stop();
        d.sent = true;
        float bestT = 2, cx = 0, cy = 0, r = 0;
        float dx = tx - d.x, dy = ty - d.y, l = (float) Math.hypot(dx, dy);
        if (l < 0.1f) return;
        // The part of the flock that is on the way.
        int n = 0;
        for (int i = 0; i < flock.size(); i++) {
            Beast b = flock.get(i);
            if (!b.free()) continue;
            float t = ((b.x - d.x) * dx + (b.y - d.y) * dy) / l, o = Math.abs((b.x - d.x) * dy - (b.y - d.y) * dx) / l;
            if (t < 0.5f || t > l + 0.5f || o > 2.1f || b.kind == Kind.FURY) continue;
            cx += b.x;
            cy += b.y;
            n++;
        }
        if (n > 0) {
            cx /= n;
            cy /= n;
            for (int i = 0; i < flock.size(); i++) {
                Beast b = flock.get(i);
                float q = (float) Math.hypot(b.x - cx, b.y - cy);
                if (b.free() && q < 3.5f) r = Math.max(r, q);
            }
            float beyond = ((tx - cx) * dx + (ty - cy) * dy) / l;
            r += 2.1f;
            if (beyond > 0.6f) {
                // Round the side the straight line already passes on.
                float s = (cx - d.x) * dy - (cy - d.y) * dx > 0 ? 1 : -1;
                double a0 = Math.atan2(d.y - cy, d.x - cx), a1 = Math.atan2(ty - cy, tx - cx);
                float r0 = (float) Math.hypot(d.x - cx, d.y - cy), r1 = (float) Math.hypot(tx - cx, ty - cy);
                double[] turn = new double[2];
                for (int k = 0; k < 2; k++) {
                    double q = a1 - a0;
                    while (q < 0) q += Math.PI * 2;
                    while (q >= Math.PI * 2) q -= Math.PI * 2;
                    turn[k] = k == 0 ? q : q - Math.PI * 2;
                }
                // The side with room to run; the shorter one if both have it.
                double best = 1e9;
                int pick = 0;
                for (int k = 0; k < 2; k++) {
                    double cost = Math.abs(turn[k]);
                    for (int i = 1; i < 6; i++) {
                        double a = a0 + turn[k] * i / 6;
                        float qx = cx + r * (float) Math.cos(a), qy = cy + r * (float) Math.sin(a);
                        if (land.shutToDog(qx, qy)) cost += 0.8;
                        else if (land.at(land.water, qx, qy) < 0) cost += 0.4;
                    }
                    if (cost < best) {
                        best = cost;
                        pick = k;
                    }
                }
                int m = 14;
                for (int i = 1; i < m; i++) {
                    float t = i / (float) m, w = (float) Math.sin(t * Math.PI), base = r0 + (r1 - r0) * t;
                    double a = a0 + turn[pick] * t;
                    float q = Math.max(base, Math.min(1, w * 1.7f) * r + (1 - Math.min(1, w * 1.7f)) * base);
                    float qx = Math.max(0.5f, Math.min(land.w - 0.5f, cx + q * (float) Math.cos(a))), qy = Math.max(0.5f, Math.min(land.h - 0.5f, cy + q * (float) Math.sin(a)));
                    if (!land.shutToDog(qx, qy)) d.lead(land, qx, qy);
                }
            }
        }
        d.lead(land, tx, ty);
    }

    // ---- One step --------------------------------------------------------------------------------------------------------------

    private final float[] tmp = new float[2];

    public void step() {
        float dt = DT;
        time += dt;
        for (int i = 0; i < dogs.size(); i++) {
            Dog d = dogs.get(i);
            boolean wet = d.swims;
            d.step(this, dt);
            if (d.swims != wet) tell(SPLASH, d.x, d.y, 0);
        }
        // Pulled to and fro between two dogs, they have enough of it at last, and go to the fold that is nearer.
        if (mine + theirs != came) {
            came = mine + theirs;
            tug = 0;
        }
        tug += dt;
        weary = land.duel ? Math.max(0, Math.min(1, (tug - 16) / 16)) : 0;
        quiet += dt;
        if (land.storm && over == 0) storm(dt);
        gates(dt);
        for (int i = 0; i < wolves.size(); i++) wolf(wolves.get(i), dt);
        for (int i = 0; i < flock.size(); i++) {
            Beast b = flock.get(i);
            if (b.free() && b.held == null) decide(b, dt);
        }
        for (int i = 0; i < flock.size(); i++) move(flock.get(i), dt);
        if (over == 0) judge();
    }

    private float tug, weary;
    private int came;

    /** The angry ram cannot be driven: it goes for the dog. That is how to lead it. */
    private void fury(Beast b, float dt) {
        b.fear = 0;
        b.eating = false;
        b.stamp = Math.max(0, b.stamp - dt);
        Dog d = null;
        float near = 1e9f;
        for (int i = 0; i < dogs.size(); i++) {
            float l = (float) Math.hypot(dogs.get(i).x - b.x, dogs.get(i).y - b.y);
            if (l < near) {
                near = l;
                d = dogs.get(i);
            }
        }
        b.alert = near < 7;
        if (b.charge > 0) {
            b.charge -= dt;
            boolean hit = false;
            for (int i = 0; i < dogs.size(); i++) {
                Dog o = dogs.get(i);
                if (o.daze > 0 || o.hop > 0 || Math.hypot(o.x - b.x, o.y - b.y) > 0.85f) continue;
                o.stop();
                o.daze = 1.5f;
                o.hop = 1;
                o.vx = b.boltX * 7.5f;
                o.vy = b.boltY * 7.5f;
                b.charge = 0;
                b.vx = b.vy = 0;
                hit = true;
                tell(HIT, o.x, o.y, i);
            }
            // Whoever stands in the way jumps aside.
            for (int i = 0; i < flock.size(); i++) {
                Beast o = flock.get(i);
                float dx = o.x - b.x, dy = o.y - b.y;
                if (o == b || !o.free() || o.kind == Kind.FURY || o.bolt > 0 || dx * dx + dy * dy > 1.7f) continue;
                float s = dx * -b.boltY + dy * b.boltX > 0 ? 1 : -1;
                o.bolt = 0.5f;
                o.boltX = -b.boltY * s;
                o.boltY = b.boltX * s;
                o.fear = 0.8f;
                o.stirred = true;
                tell(BOLT, o.x, o.y, o.id);
            }
            if (b.charge <= 0) b.rest = hit ? 2.8f : 1.5f;
            steer(b, b.charge > 0 ? b.boltX * b.kind.fast : 0, b.charge > 0 ? b.boltY * b.kind.fast : 0, dt);
            return;
        }
        if (b.warn > 0) {
            b.warn -= dt;
            if (b.warn <= 0 && d != null) {
                b.boltX = (d.x - b.x) / (near + 1e-4f);
                b.boltY = (d.y - b.y) / (near + 1e-4f);
                b.charge = Math.min(0.95f, (near + 1.4f) / b.kind.fast);
                tell(BLEAT, b.x, b.y, b.id);
            }
            steer(b, 0, 0, dt);
            return;
        }
        b.rest = Math.max(0, b.rest - dt);
        // The fold pulls it as it pulls the others, once it is near.
        for (int i = 0; i < land.folds.size(); i++) {
            Land.Fold f = land.folds.get(i);
            if (!f.takes(b) || f.way[cell(b.x, b.y)] > 3.4f) continue;
            float dx = f.x - b.x, dy = f.y - b.y;
            if (Math.hypot(f.mouthX() - b.x, f.mouthY() - b.y) > 0.6f) {
                down(f, b.x, b.y);
                dx = tmp[0];
                dy = tmp[1];
            }
            float l = (float) Math.hypot(dx, dy) + 1e-4f;
            steer(b, dx / l * 1.8f, dy / l * 1.8f, dt);
            return;
        }
        float v = 0;
        if (d != null && d.daze <= 0 && near < 7 && b.rest < 0.9f) {
            v = near > 1.5f ? 1.5f : 0;
            if (near < 4.6f && b.rest <= 0) {
                b.warn = 0.8f;
                b.stamp = 0.8f;
                tell(STAMP, b.x, b.y, b.id);
            }
        }
        steer(b, d == null ? 0 : (d.x - b.x) / near * v, d == null ? 0 : (d.y - b.y) / near * v, dt);
    }

    /** First the light sinks, then it strikes: those with nobody beside them run. */
    private void storm(float dt) {
        flash = Math.max(0, flash - dt / 0.6f);
        float was = thunder;
        thunder -= dt;
        if (thunder < 2 && was >= 2) tell(RUMBLE, land.w / 2f, 0, 0);
        if (thunder > 0) return;
        thunder = 11;
        flash = 1;
        tell(THUNDER, land.w / 2f, 0, 0);
        for (int i = 0; i < flock.size(); i++) {
            Beast b = flock.get(i);
            if (!b.free() || b.held != null || b.kind == Kind.FURY) continue;
            float dx = 0, dy = 0;
            int by = 0;
            for (int j = 0; j < flock.size(); j++) {
                Beast o = flock.get(j);
                float x = b.x - o.x, y = b.y - o.y, l = (float) Math.sqrt(x * x + y * y);
                if (o == b || o.lost || l > 6) continue;
                if (l < 1.9f) by++;
                dx += x;
                dy += y;
            }
            if (by >= Math.min(3, flock.size() - lost - 1)) {
                b.fear = Math.max(b.fear, 0.12f);
                continue;
            }
            float l = (float) Math.sqrt(dx * dx + dy * dy), a = 6.283f * next();
            b.boltX = l > 0.1f ? dx / l : (float) Math.cos(a);
            b.boltY = l > 0.1f ? dy / l : (float) Math.sin(a);
            b.bolt = 1.0f;
            b.fear = 0.9f;
            b.stirred = true;
            tell(BOLT, b.x, b.y, b.id);
        }
    }

    /** Does this dog keep a gate open, or is it on its way to do so? */
    public boolean holds(Dog d) {
        for (int i = 0; i < land.gates.size(); i++) if (Math.hypot(d.endX() - land.gates.get(i).x, d.endY() - land.gates.get(i).y) < 1.0f) return true;
        return false;
    }

    private void gates(float dt) {
        for (int i = 0; i < land.gates.size(); i++) {
            Land.Gate g = land.gates.get(i);
            boolean on = false;
            for (int k = 0; k < dogs.size(); k++) on |= Math.hypot(dogs.get(k).x - g.x, dogs.get(k).y - g.y) < 1.0f;
            // It does not close on anybody.
            if (g.wall.open) for (int k = 0; k < flock.size(); k++) on |= flock.get(k).free() && Land.toLine(flock.get(k).x, flock.get(k).y, g.wall.ax, g.wall.ay, g.wall.bx, g.wall.by) < 0.55f;
            g.held = on ? 0.3f : g.held - dt;
            if (g.wall.open != g.held > 0) {
                g.wall.open = g.held > 0;
                tell(GATE, (g.wall.ax + g.wall.bx) / 2, g.wall.ay, g.wall.open ? 1 : 0);
            }
        }
    }

    private void decide(Beast b, float dt) {
        Kind k = b.kind;
        if (k == Kind.FURY) {
            fury(b, dt);
            return;
        }
        float fx = 0, fy = 0, scare = 0, near = 1e9f;
        b.alert = false;
        Dog close = null;
        for (int i = 0; i < dogs.size(); i++) {
            Dog d = dogs.get(i);
            float dx = b.x - d.x, dy = b.y - d.y, l = (float) Math.sqrt(dx * dx + dy * dy) + 1e-4f, run = Math.min(1, d.speed() / 7);
            float reach = k.flight * (0.72f + 0.5f * run) * (d.idle > 1.2f ? 0.8f : 1) * (1 - 0.65f * weary);
            if (l < reach * 1.5f) b.alert = true;
            if (l < near) {
                near = l;
                close = d;
            }
            if (l >= reach) continue;
            float t = 1 - l / reach;
            scare = Math.max(scare, Math.min(1, t * (0.75f + 1.1f * run) * d.calm + 0.12f));
            fx += dx / l * (0.35f + t);
            fy += dy / l * (0.35f + t);
            // Rushed: it runs for its life, and not with the others.
            float rush = k == Kind.RAM ? 0.9f : (0.5f + 0.2f * d.speed()) * (1 + 0.1f * (land.region - 1)) * (1 - weary);
            if (l < rush && d.speed() > 3.6f && b.bolt <= 0) {
                b.bolt = 0.75f + 0.4f * b.mood;
                float c = 0.45f, s = 0.9f * b.side;
                b.boltX = dx / l * c - dy / l * s;
                b.boltY = dy / l * c + dx / l * s;
                tell(BOLT, b.x, b.y, b.id);
                if (d.bark <= 0) {
                    d.bark = 1.2f;
                    tell(BARK, d.x, d.y, 0);
                }
            }
        }
        for (int i = 0; i < wolves.size(); i++) {
            Wolf w = wolves.get(i);
            float dx = b.x - w.x, dy = b.y - w.y, l = (float) Math.sqrt(dx * dx + dy * dy) + 1e-4f;
            if (w.state == Wolf.DEN || l > 3.2f) continue;
            float t = 1 - l / 3.2f;
            scare = Math.max(scare, 0.3f + t * 0.7f);
            fx += dx / l * (0.4f + t);
            fy += dy / l * (0.4f + t);
        }
        for (int i = 0; i < land.things.size(); i++) {
            Land.Thing t = land.things.get(i);
            if (!t.kind.equals("crow")) continue;
            float dx = b.x - t.x, dy = b.y - t.y, l = (float) Math.sqrt(dx * dx + dy * dy) + 1e-4f;
            if (l > 2.6f) continue;
            float q = 1 - l / 2.6f;
            scare = Math.max(scare, q * 0.6f);
            fx += dx / l * q;
            fy += dy / l * q;
        }
        if (close != null && near < k.flight) {
            b.stirred = true;
            b.by |= close.mine ? 1 : 2;
        }
        b.fear += scare > b.fear ? (scare - b.fear) * Math.min(1, dt * 7) : -Math.min(b.fear - scare, dt * 0.42f);
        b.bolt = Math.max(0, b.bolt - dt);
        b.stamp = Math.max(0, b.stamp - dt);

        // The others.
        Beast bell = null;
        float sx = 0, sy = 0, cx = 0, cy = 0, al = 0, bl = 0, weight = 0, close2 = 1e9f;
        for (int i = 0; i < flock.size(); i++) {
            Beast o = flock.get(i);
            if (o == b || !o.free()) continue;
            float dx = o.x - b.x, dy = o.y - b.y, q = dx * dx + dy * dy, room = 0.49f * (k.size + o.kind.size);
            if (q > (o.kind == Kind.BELL ? 144 : 49)) continue;
            float l = (float) Math.sqrt(q) + 1e-4f;
            if (l < room) {
                sx -= dx / l * (room - l) / room;
                sy -= dy / l * (room - l) / room;
            }
            if (k == Kind.GOAT || o.kind == Kind.GOAT || o.kind == Kind.FURY || (k == Kind.GOOSE) != (o.kind == Kind.GOOSE)) continue;
            close2 = Math.min(close2, l);
            if (o.kind == Kind.BELL && k != Kind.RAM) bell = o;
            // Lambs keep to a grown one, everybody follows a ram.
            float w = (o.kind == Kind.BELL ? 14 : o.kind == Kind.RAM ? 4 : k == Kind.LAMB ? o.kind == Kind.LAMB ? 0.2f : 2 : sorted && (o.kind == Kind.DARK) != (k == Kind.DARK) ? 0.35f : 1) / (1 + l * l * 0.12f);
            cx += dx * w;
            cy += dy * w;
            weight += w;
            if (l < 3) {
                al += o.vx * w;
                bl += o.vy * w;
            }
        }
        float cl = 0;
        if (weight > 0) {
            cx /= weight;
            cy /= weight;
            cl = (float) Math.sqrt(cx * cx + cy * cy) + 1e-4f;
            al /= weight;
            bl /= weight;
        }

        float wantX = 0, wantY = 0, v;
        float fl = (float) Math.sqrt(fx * fx + fy * fy);
        if (k == Kind.RAM && fl > 0 && b.fear < 0.55f && near > 1.15f) {
            // Stands its ground, and stamps, until the dog is right there.
            if (b.stamp <= 0 && near < 2.4f) {
                b.stamp = 1.4f;
                tell(STAMP, b.x, b.y, b.id);
            }
            fx *= 0.35f;
            fy *= 0.35f;
            b.fear *= 0.97f;
        }
        boolean calm = b.fear < 0.07f;
        float after = bell == null ? 0 : (float) Math.hypot(bell.x - b.x, bell.y - b.y);
        if (b.bolt > 0) {
            wantX = b.boltX;
            wantY = b.boltY;
            v = k.fast;
        } else if (calm && after > 2.0f && land.at(land.gorge, b.x, b.y) > 0.6f) {
            // Where the bell goes, everybody goes.
            wantX = (bell.x - b.x) / after;
            wantY = (bell.y - b.y) / after;
            v = Math.min(2.2f, 0.5f + 0.5f * after);
            b.eating = false;
            b.stirred = true;
        } else if (calm) {
            // Grazing: mostly standing, a few steps now and then, never far from the others.
            b.idle -= dt;
            if (b.idle <= 0) {
                boolean stand = next() < 0.62f;
                b.eating = !stand || next() < 0.8f;
                b.idle = stand ? 2 + 4 * next() : 0.7f + next();
                double a = next() * 6.2832;
                b.idleX = stand ? 0 : (float) Math.cos(a) * 0.55f;
                b.idleY = stand ? 0 : (float) Math.sin(a) * 0.55f;
                if (cl > 1.6f && !stand) {
                    b.idleX = cx / cl * 0.6f;
                    b.idleY = cy / cl * 0.6f;
                }
            }
            wantX = b.idleX;
            wantY = b.idleY;
            v = 1;
            // Left alone, it goes back to the others by itself.
            if (weight > 0 && cl > 2.6f && close2 > 1.8f && k != Kind.GOAT) {
                wantX = cx / cl;
                wantY = cy / cl;
                v = k == Kind.LAMB ? 1.7f : 1.0f;
                b.eating = false;
            }
            if (b.alert) b.eating = false;
        } else {
            b.eating = false;
            wantX = fx * 1.25f;
            wantY = fy * 1.25f;
            // The deeper the clover, the harder to leave.
            v = 0.8f + (k.fast - 0.8f) * (float) Math.pow(b.fear, 1.15);
            if (cl > 0.5f) {
                float g = k.herd * (0.45f + 0.75f * b.fear) * Math.min(1, cl / 1.6f);
                wantX += cx / cl * g;
                wantY += cy / cl * g;
            }
            wantX += al * 0.22f;
            wantY += bl * 0.22f;
            wantX += b.vx * 0.12f;
            wantY += b.vy * 0.12f;
            if (fl < 0.01f) v = Math.min(v, 1.5f);
        }
        if (land.at(land.clover, b.x, b.y) < 0 && b.fear < 0.6f && b.bolt <= 0) {
            v *= calm ? 0.4f : 0.45f;
            if (calm) b.eating = true;
        } else if (calm && k != Kind.GOOSE && near > 4 && land.at(land.clover, b.x, b.y) < 1.9f) {
            // Smells it.
            land.slope(land.clover, b.x, b.y, tmp);
            wantX = -tmp[0] * 0.7f;
            wantY = -tmp[1] * 0.7f;
        }

        // Home: once it sees the opening it knows where to go.
        boolean pulled = false;
        Land.Fold to = null;
        float nearest = 1e9f;
        if (land.duel) for (int i = 0; i < land.folds.size(); i++) nearest = Math.min(nearest, land.folds.get(i).way[cell(b.x, b.y)]);
        for (int i = 0; i < land.folds.size() && b.bolt <= 0; i++) {
            Land.Fold f = land.folds.get(i);
            if (!f.takes(b)) continue;
            float mx = f.mouthX(), my = f.mouthY(), dx = mx - b.x, dy = my - b.y, l = (float) Math.sqrt(dx * dx + dy * dy) + 1e-4f;
            float front = (b.x - f.x) * f.outX + (b.y - f.y) * f.outY;
            boolean in = front < Land.Fold.R + 0.15f && Math.abs((b.x - f.x) * f.outY + (b.y - f.y) * f.outX) < Land.Fold.R && front > -Land.Fold.R;
            // The more are in, the more they call the others.
            float walk = f.way[cell(b.x, b.y)], reach = land.duel ? 2.6f + 30 * weary : 3.6f + Math.min(2.4f, 0.8f * f.inside);
            if (!in && (walk > reach + 1.4f || !b.stirred && f.inside == 0)) continue;
            if (!in && land.duel && walk > nearest) continue;
            // It does not go by itself to a shepherd whose dog never came near it.
            if (!in && land.duel && (b.by & (f.takes == Land.MINE ? 1 : 2)) == 0) continue;
            pulled = true;
            if (!in) to = f;
            float g = in ? 1.6f : 1.15f * (1.25f - Math.min(1, walk / (reach + 1.4f)));
            if (in || l < 0.6f) {
                dx = f.x - b.x;
                dy = f.y - b.y;
            } else if (l > 1.6f || front < Land.Fold.R + 0.3f) {
                // Round the corner of the fold, or of a wall.
                down(f, b.x, b.y);
                dx = tmp[0];
                dy = tmp[1];
            }
            l = (float) Math.sqrt(dx * dx + dy * dy) + 1e-4f;
            if (calm && k != Kind.RAM) {
                wantX = dx / l;
                wantY = dy / l;
                v = 1.3f;
                b.eating = false;
            } else {
                wantX += dx / l * g;
                wantY += dy / l * g;
                v = Math.max(v, 1.4f);
            }
        }

        b.stuck = pulled && b.speed() < 0.2f ? b.stuck + dt : Math.max(0, b.stuck - dt * 0.5f);
        // Caught behind a corner of the fold: out in front of it first, along the wall if need be.
        if (b.stuck > 1.5f && to != null) {
            b.round = 1.4f;
            b.stuck = 0;
        }
        b.round = to == null ? 0 : Math.max(0, b.round - dt);
        if (b.round > 0 && b.bolt <= 0) {
            float ox = to.mouthX() + to.outX * 1.2f - b.x, oy = to.mouthY() + to.outY * 1.2f - b.y, ol = (float) Math.sqrt(ox * ox + oy * oy) + 1e-4f;
            wantX = ox / ol * 1.4f;
            wantY = oy / ol * 1.4f;
            if (ol < 0.4f) b.round = 0;
        }
        float wl = (float) Math.sqrt(wantX * wantX + wantY * wantY);
        if (calm && !pulled) {
            wantX *= v;
            wantY *= v;
        } else if (wl > 0.05f) {
            wantX *= v / wl;
            wantY *= v / wl;
        }
        wantX += sx * 3.4f;
        wantY += sy * 3.4f;
        steer(b, wantX, wantY, dt);

        b.quiet += dt;
        float say = b.fear > 0.35f ? 5 : cl > 4 ? 5 : 15;
        if (b.quiet > say * (0.6f + b.mood) + 1) {
            b.quiet = 0;
            tell(BLEAT, b.x, b.y, b.id);
        }
    }

    /** Turns away from walls and banks before reaching them, along the side it is already heading for. */
    private void steer(Beast b, float wx, float wy, float dt) {
        float l = (float) Math.sqrt(wx * wx + wy * wy);
        if (l > 0.15f) {
            float ux = wx / l, uy = wy / l, look = (0.45f + 0.35f * l) * (b.stuck > 1 ? 0.35f : 1);
            for (int i = 0; b.round <= 0 && i < land.walls.size(); i++) {
                Land.Wall w = land.walls.get(i);
                if (w.open) continue;
                if (b.kind == Kind.GOAT && w.kind != Land.PEN && b.fear > 0.3f) continue;
                float d = Land.toLine(b.x + ux * look, b.y + uy * look, w.ax, w.ay, w.bx, w.by);
                if (d > 0.5f && !cross(b.x, b.y, b.x + ux * look, b.y + uy * look, w.ax, w.ay, w.bx, w.by)) continue;
                float ex = w.bx - w.ax, ey = w.by - w.ay, el = (float) Math.sqrt(ex * ex + ey * ey), nx = -ey / el, ny = ex / el;
                float side = (b.x - w.ax) * nx + (b.y - w.ay) * ny;
                if (side < 0) {
                    nx = -nx;
                    ny = -ny;
                }
                float into = wx * nx + wy * ny;
                if (into < 0) {
                    wx -= nx * into;
                    wy -= ny * into;
                }
            }
            if (b.kind != Kind.GOOSE) bank(b, land.water, 0.55f, wx, wy);
            else {
                tmp[0] = wx;
                tmp[1] = wy;
            }
            wx = tmp[0];
            wy = tmp[1];
            // Only fright can make it forget the edge.
            if (b.bolt <= 0) bank(b, land.gorge, b.fear > 0.8f ? -0.25f : 0.6f - 0.42f * b.fear, wx, wy);
            wx = tmp[0];
            wy = tmp[1];
            bank(b, land.wood, 0.35f, wx, wy);
            wx = tmp[0];
            wy = tmp[1];
            float n = (float) Math.sqrt(wx * wx + wy * wy);
            // Keeps its pace along the obstacle.
            if (n > 0.05f && n < l) {
                float g = Math.min(l / n, 1.8f);
                wx *= g;
                wy *= g;
            }
        }
        float e = Math.min(1, dt * (b.bolt > 0 ? 9 : 5.5f));
        b.ax = b.vx + (wx - b.vx) * e;
        b.ay = b.vy + (wy - b.vy) * e;
    }

    private int cell(float x, float y) {
        return Math.max(0, Math.min(land.gh - 1, Math.round(y / Land.CELL))) * land.gw + Math.max(0, Math.min(land.gw - 1, Math.round(x / Land.CELL)));
    }

    /** The direction in which the walk to a fold gets shorter. */
    private void down(Land.Fold f, float x, float y) {
        int gx = Math.round(x / Land.CELL), gy = Math.round(y / Land.CELL);
        float here = f.way[cell(x, y)], dx = 0, dy = 0;
        for (int j = -3; j <= 3; j++)
            for (int i = -3; i <= 3; i++) {
                int a = gx + i, b = gy + j;
                if (i == 0 && j == 0 || a < 0 || b < 0 || a >= land.gw || b >= land.gh) continue;
                float d = here - f.way[b * land.gw + a], q = (float) Math.sqrt(i * i + j * j);
                if (d <= 0) continue;
                d /= q * q;
                dx += i * d * d;
                dy += j * d * d;
            }
        tmp[0] = dx;
        tmp[1] = dy;
    }

    private final float[] up = new float[2];

    private void bank(Beast b, float[] g, float room, float wx, float wy) {
        tmp[0] = wx;
        tmp[1] = wy;
        if (land.at(g, b.x, b.y) > 1.6f) return;
        float l = (float) Math.sqrt(wx * wx + wy * wy) + 1e-4f, ax = b.x + wx / l * 0.45f, ay = b.y + wy / l * 0.45f, d = land.at(g, ax, ay);
        if (d > room) return;
        land.slope(g, ax, ay, up);
        float into = wx * up[0] + wy * up[1];
        if (into < 0) {
            tmp[0] = wx - up[0] * into;
            tmp[1] = wy - up[1] * into;
        }
        if (land.at(g, b.x, b.y) < room * 0.5f) {
            tmp[0] += up[0] * 0.5f;
            tmp[1] += up[1] * 0.5f;
        }
    }

    private void move(Beast b, float dt) {
        if (b.lost) {
            b.lostFor += dt;
            return;
        }
        if (b.home >= 0) {
            b.homeFor += dt;
            float dx = b.homeX - b.x, dy = b.homeY - b.y, l = (float) Math.sqrt(dx * dx + dy * dy), v = Math.min(1.7f, l * 2.5f);
            if (l < 0.06f) v = 0;
            float e = Math.min(1, dt * 6);
            b.vx += ((l > 0 ? dx / l * v : 0) - b.vx) * e;
            b.vy += ((l > 0 ? dy / l * v : 0) - b.vy) * e;
            b.x += b.vx * dt;
            b.y += b.vy * dt;
            b.fear = Math.max(0, b.fear - dt);
            b.eating = l < 0.1f && (b.homeFor * 0.23f + b.mood) % 1 > 0.5f;
            return;
        }
        if (b.held != null) {
            float e = Math.min(1, dt * 7);
            b.x += (b.held.x + (b.held.vx > 0 ? -1.0f : 1.0f) - b.x) * e;
            b.y += (b.held.y + 0.02f - b.y) * e;
            b.vx = b.held.vx * 0.5f;
            b.vy = b.held.vy * 0.5f;
            return;
        }
        b.vx = b.ax;
        b.vy = b.ay;
        float ox = b.x, oy = b.y;
        b.x += b.vx * dt;
        b.y += b.vy * dt;
        float r = 0.30f * b.kind.size;
        if (b.hop > 0) b.hop = Math.max(0, b.hop - dt / 0.5f);
        for (int i = 0; i < land.walls.size(); i++) {
            Land.Wall w = land.walls.get(i);
            if (w.open) continue;
            float ex = w.bx - w.ax, ey = w.by - w.ay, q = ex * ex + ey * ey;
            float t = q < 1e-6f ? 0 : Math.max(0, Math.min(1, ((b.x - w.ax) * ex + (b.y - w.ay) * ey) / q));
            float dx = b.x - w.ax - ex * t, dy = b.y - w.ay - ey * t, d = (float) Math.sqrt(dx * dx + dy * dy) + 1e-5f, room = r + 0.12f;
            if (d > room) continue;
            if (b.kind == Kind.GOAT && w.kind != Land.PEN) {
                if (b.hop <= 0 && b.fear > 0.3f) {
                    b.hop = 1;
                    tell(HOP, b.x, b.y, 1);
                }
                if (b.hop > 0) continue;
            }
            b.x += dx / d * (room - d);
            b.y += dy / d * (room - d);
        }
        for (int i = 0; i < land.things.size(); i++) {
            Land.Thing t = land.things.get(i);
            if (t.solid <= 0) continue;
            float dx = b.x - t.x, dy = b.y - t.y, d = (float) Math.sqrt(dx * dx + dy * dy) + 1e-5f, room = r + t.solid;
            if (d > room) continue;
            // Slides round it.
            b.x += dx / d * (room - d);
            b.y += dy / d * (room - d);
            float into = (b.vx * dx + b.vy * dy) / d;
            if (into < 0) {
                float s = b.vx * -dy + b.vy * dx > 0 ? 1 : -1, g = -into * 0.7f;
                b.vx += -dy / d * s * g - dx / d * into;
                b.vy += dx / d * s * g - dy / d * into;
            }
        }
        for (int i = 0; i < land.folds.size(); i++) {
            // A fold for the others: the opening is shut to it.
            Land.Fold f = land.folds.get(i);
            if (f.takes(b)) continue;
            float sx = -f.outY * Land.Fold.HALF, sy = f.outX * Land.Fold.HALF, mx = f.mouthX(), my = f.mouthY();
            float d = Land.toLine(b.x, b.y, mx - sx, my - sy, mx + sx, my + sy);
            if (d > 0.6f) continue;
            float s = (b.x - mx) * f.outX + (b.y - my) * f.outY > -0.3f ? 1 : -1;
            b.x += f.outX * s * (0.6f - d);
            b.y += f.outY * s * (0.6f - d);
        }
        if (b.kind != Kind.GOOSE) out(b, land.water, 0.12f);
        out(b, land.wood, 0.1f);
        b.x = Math.max(0.65f, Math.min(land.w - 0.65f, b.x));
        b.y = Math.max(0.65f, Math.min(land.h - 0.4f, b.y));
        if (over <= 0 && land.at(land.gorge, b.x, b.y) < -0.12f) {
            b.lost = true;
            b.lostTo = Beast.GORGE;
            lost++;
            gone += b.kind.worth;
            tell(LOST, b.x, b.y, b.id);
            return;
        }
        for (int i = 0; i < land.folds.size(); i++) {
            Land.Fold f = land.folds.get(i);
            float a = (b.x - f.x) * f.outX + (b.y - f.y) * f.outY, c = Math.abs((b.x - f.x) * f.outY - (b.y - f.y) * f.outX);
            if (a > Land.Fold.R - 0.45f || a < -Land.Fold.R || c > Land.Fold.R || !f.takes(b)) continue;
            b.home = i;
            int n = f.inside++;
            double q = Math.sqrt((n % 14 + 0.5) / 14) * 1.35, g = n * 2.39996;
            b.homeX = f.x - f.outX * 0.15f + (float) (q * Math.cos(g));
            b.homeY = f.y - f.outY * 0.15f + (float) (q * Math.sin(g)) * 0.9f;
            home++;
            quiet = 0;
            if (f.takes == Land.MINE) mine += b.kind.worth;
            if (f.takes == Land.THEIRS) theirs += b.kind.worth;
            tell(HOME, b.x, b.y, b.id);
        }
    }

    private void out(Beast b, float[] g, float room) {
        float d = land.at(g, b.x, b.y);
        if (d >= room) return;
        land.slope(g, b.x, b.y, up);
        b.x += up[0] * Math.min(0.1f, room - d);
        b.y += up[1] * Math.min(0.1f, room - d);
    }

    // ---- The wolf ----------------------------------------------------------------------------------------------------------------

    private void wolf(Wolf w, float dt) {
        float near = 1e9f, dx = 0, dy = 0;
        for (int i = 0; i < dogs.size(); i++) {
            Dog d = dogs.get(i);
            float l = (float) Math.hypot(d.x - w.x, d.y - w.y);
            if (l < near) {
                near = l;
                dx = w.x - d.x;
                dy = w.y - d.y;
            }
        }
        float tx = w.denX, ty = w.denY, v = 0;
        if (w.state != Wolf.DEN && w.state != Wolf.FLEE && near < (w.state == Wolf.DRAG ? 1.9f : 2.9f)) {
            if (w.prey != null && w.prey.held == w) {
                w.prey.held = null;
                w.prey.fear = 1;
                tell(DROP, w.x, w.y, w.prey.id);
            }
            w.prey = null;
            w.state = Wolf.FLEE;
            tell(BARK, w.x, w.y, 1);
        }
        switch (w.state) {
            case Wolf.DEN:
                w.wait -= dt;
                if (w.wait <= 0 && over == 0) {
                    w.prey = stray(w);
                    if (w.prey != null) {
                        w.state = Wolf.STALK;
                        tell(HOWL, w.x, w.y, 0);
                    } else w.wait = 1;
                }
                break;
            case Wolf.STALK:
                Beast s = stray(w);
                if (s != null) w.prey = s;
                if (w.prey == null || !w.prey.free() || s == null) {
                    w.state = Wolf.FLEE;
                    break;
                }
                tx = w.prey.x;
                ty = w.prey.y;
                v = 1.7f;
                if (Math.hypot(tx - w.x, ty - w.y) < 3.2f) w.state = Wolf.DASH;
                break;
            case Wolf.DASH:
                if (w.prey == null || !w.prey.free()) {
                    w.state = Wolf.FLEE;
                    break;
                }
                tx = w.prey.x;
                ty = w.prey.y;
                v = 4.4f;
                if (Math.hypot(tx - w.x, ty - w.y) < 0.55f) {
                    w.state = Wolf.DRAG;
                    w.prey.held = w;
                    w.prey.bolt = 0;
                    tell(SNATCH, w.x, w.y, w.prey.id);
                }
                break;
            case Wolf.DRAG:
                v = 1.25f;
                if (Math.hypot(tx - w.x, ty - w.y) < 0.4f) {
                    w.prey.held = null;
                    w.prey.lost = true;
                    w.prey.lostTo = Beast.WOLF;
                    lost++;
                    gone += w.prey.kind.worth;
                    tell(LOST, w.x, w.y, w.prey.id);
                    w.prey = null;
                    w.state = Wolf.DEN;
                    w.wait = 14;
                }
                break;
            default:
                v = 5.5f;
                if (Math.hypot(tx - w.x, ty - w.y) < 0.4f) {
                    w.state = Wolf.DEN;
                    w.wait = 7;
                }
        }
        float l = (float) Math.hypot(tx - w.x, ty - w.y) + 1e-4f, gx = (tx - w.x) / l * v, gy = (ty - w.y) / l * v;
        if (w.state == Wolf.FLEE && near < 2.5f && over == 0) {
            // First away from the dog, then home.
            float q = (float) Math.hypot(dx, dy) + 1e-4f;
            gx = gx * 0.55f + dx / q * v * 0.6f;
            gy = gy * 0.55f + dy / q * v * 0.6f;
        }
        if (l < 0.3f) gx = gy = 0;
        float e = Math.min(1, dt * 7);
        w.vx += (gx - w.vx) * e;
        w.vy += (gy - w.vy) * e;
        w.x = Math.max(0.2f, Math.min(land.w - 0.2f, w.x + w.vx * dt));
        w.y = Math.max(0.2f, Math.min(land.h - 0.2f, w.y + w.vy * dt));
    }

    /** The one it could get: far from the dogs, and better still alone. */
    private Beast stray(Wolf w) {
        Beast best = null;
        float most = 0;
        for (int i = 0; i < flock.size(); i++) {
            Beast b = flock.get(i);
            if (!b.free() || b.held != null || b.kind == Kind.FURY) continue;
            float dog = 1e9f, alone = 7;
            for (int k = 0; k < dogs.size(); k++) dog = Math.min(dog, (float) Math.hypot(dogs.get(k).x - b.x, dogs.get(k).y - b.y));
            for (int k = 0; k < flock.size(); k++) {
                Beast o = flock.get(k);
                if (o != b && o.free()) alone = Math.min(alone, (float) Math.hypot(o.x - b.x, o.y - b.y));
            }
            if (dog < 3.6f) continue;
            float score = Math.min(dog, 9) + alone * 1.5f - 0.35f * (float) Math.hypot(w.x - b.x, w.y - b.y) + (b == w.prey ? 1 : 0) + 6;
            if (score > most) {
                most = score;
                best = b;
            }
        }
        return best;
    }

    // ---- How it ends ---------------------------------------------------------------------------------------------------------------

    /** Enough are home, and the shepherd leaves the others be. */
    private boolean resting() {
        for (int i = 0; i < dogs.size(); i++) if (dogs.get(i).idle < 5) return false;
        return true;
    }

    private void judge() {
        int all = flock.size();
        if (land.duel) {
            // Over as soon as the other side cannot catch up any more. A draw is the guest's: yours.
            int left = worth - gone - mine - theirs;
            if (mine > theirs + left || left == 0 && mine == theirs) over = 1;
            else if (theirs > mine + left) over = -1;
        } else if (home + lost == all) over = home >= land.need ? 1 : -1;
        else if (home >= land.need && quiet > 18 && resting()) over = 1;
        else if (all - lost < land.need) over = -1;
        if (over != 0) tell(over > 0 ? WON : FAILED, 0, 0, 0);
    }
}
