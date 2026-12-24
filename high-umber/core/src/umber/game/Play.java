package umber.game;

import umber.audio.Sound;
import umber.gfx.*;
import umber.sim.*;

/** One climb, from the ground to the top. */
final class Play implements Climber.Listener {
    static final float VIEW = 1.28f;
    private final App app;
    final Route route;
    final int place, number;
    final boolean wall;
    final Climber climber = new Climber();
    private Cliff cliff;
    private Props props;
    private final Look look;
    float camX, camY, half = VIEW;
    private float zoom = 1, panX, panY, panBack, tall = 2.17f;
    /** Rings passed; the last one holds the rope. */
    int ring;
    private float ringFlash;
    int falls;
    /** Seconds since both hands took the top; below 0 while climbing. */
    float topped = -1;
    boolean over;
    private boolean told;
    float time, idle;
    private float grabs;
    // The finger.
    private Climber.Limb held;
    private boolean moving, body, looking;
    private int finger = -1, second = -1;
    private float downX, downY, downAt, fx, fy, sx, sy, offX, offY, lastX, lastY, startX, startY, pinch, pinchZoom, sx2, sy2;
    private Hold choice;
    private boolean choiceLeap;
    private float choiceAge;
    private final float[] lively, chosen;
    private Climber.Limb hintLimb;
    private Hold hintHold;
    private float hintTime;
    // Small dabs that fly off: chalk and grit.
    private final float[] bits = new float[8 * 60];
    private int bit;

    Play(App app, Route route, int place, int number) {
        this.app = app;
        this.route = route;
        this.place = place;
        this.number = number;
        wall = place == Look.COUNT;
        look = wall ? null : Look.of(place);
        cliff = new Cliff(app.paint, look, route, app.tile, 12, true);
        props = new Props(app.paint);
        weather = new Weather(app.paint);
        climber.gusts = route.wind;
        flags();
        lively = new float[route.holds.size()];
        chosen = new float[route.holds.size()];
        climber.listener = this;
        climber.roped = true;
        climber.footBonus = Gear.feet(app.save.worn);
        climber.handBonus = Gear.hands(app.save.worn);
        ring = wall ? Math.min(app.save.wall, route.rings.size() - 1) : 0;
        Hold[] s = route.stances.get(ring);
        climber.place(s, s[0].x + 0.2f, s[0].y - 0.75f);
        setRing(ring);
        camX = climber.cx;
        camY = climber.cy + 0.6f;
    }

    void free() { cliff.free(); }

    /** All that is in view and what comes next has been painted. */
    boolean ready() { return cliff.ready(); }

    // The light, which changes slowly between the places on the big wall.
    private final float[] light = new float[9];
    private boolean lightOn;

    private void light(Look l, float dt) {
        float k = lightOn ? 1 - (float) Math.exp(-dt * 1.5f) : 1;
        lightOn = true;
        light[0] += (l.lampX - light[0]) * k;
        light[1] += (l.lampY - light[1]) * k;
        light[2] += (l.gleam - light[2]) * k;
        for (int i = 0; i < 3; i++) {
            light[3 + i] += (l.warm[i] - light[3 + i]) * k;
            light[6 + i] += (l.cool[i] - light[6 + i]) * k;
        }
        Paint p = app.paint;
        p.lampX = light[0] + app.tiltX;
        p.lampY = light[1] + app.tiltY;
        p.gleam = light[2];
        System.arraycopy(light, 3, p.warmth, 0, 3);
        System.arraycopy(light, 6, p.coolth, 0, 3);
    }

    /** The phone threw the pictures away: paint them again. */
    void rebuild() { cliff = new Cliff(app.paint, look, route, app.tile, 12, true); props = new Props(app.paint); weather = new Weather(app.paint); }

    private void setRing(int i) {
        ring = i;
        climber.ringX = route.rings.get(i)[0];
        climber.ringY = route.rings.get(i)[1];
    }

    private Look lookAt(float x, float y) { return look != null ? look : Cliff.at(x, Math.max(0, y)); }

    // ---- Touch: positions are shares of the view, -1 to 1 --------------------------------------------------------------

    private float wx(float sx) { return camX + sx * half; }
    private float wy(float sy) { return camY + sy * half * tall; }

    void touch(int what, int id, float x, float y) {
        if (topped >= 0) {
            if (what == App.UP && topped > 2.2f) over = true;
            return;
        }
        if (what == App.DOWN) {
            idle = 0;
            hintLimb = null;
            if (finger < 0) {
                finger = id;
                sx = startX = lastX = x;
                sy = startY = lastY = y;
                fx = downX = wx(x);
                fy = downY = wy(y);
                downAt = time;
                moving = body = looking = false;
                held = null;
                float best = 0.36f;
                for (Climber.Limb l : climber.limbs) {
                    float d = away(l.x, l.y + (l.foot ? 0.03f : 0), downX, downY);
                    if (d < best) {
                        best = d;
                        held = l;
                    }
                }
                // The body: nearer to the back than to any hand or foot.
                float t = Math.max(0, Math.min(1, (downY - climber.cy + 0.13f) / 0.5f)), d = away(climber.cx - (float) Math.sin(climber.turn) * (t * 0.5f - 0.13f), climber.cy - 0.13f + t * 0.5f, downX, downY);
                if (d < 0.15f && d < best * 0.8f) {
                    held = null;
                    body = true;
                }
            } else if (second < 0 && held == null && !body || second < 0 && !moving) {
                // Two fingers: closer or further.
                second = id;
                held = null;
                body = false;
                looking = true;
                sx2 = x;
                sy2 = y;
                pinch = away(sx, sy * tall, x, y * tall);
                pinchZoom = zoom;
            }
            return;
        }
        if (what == App.MOVE) {
            if (id == second) {
                sx2 = x;
                sy2 = y;
            } else if (id == finger) {
                sx = x;
                sy = y;
            } else return;
            if (second >= 0) {
                float d = away(sx, sy * tall, sx2, sy2 * tall);
                if (pinch > 0.05f) zoom = Math.max(0.62f, Math.min(1.9f, pinchZoom * pinch / Math.max(0.05f, d)));
                lastX = sx;
                lastY = sy;
                return;
            }
            if (!moving && away(startX, startY * tall, x, y * tall) > 0.045f) {
                moving = true;
                if (held != null) take();
                else if (body) climber.lean = true;
                else looking = true;
            }
            if (looking && moving) {
                panX = Math.max(-1.6f, Math.min(1.6f, panX - (sx - lastX) * half));
                panY = Math.max(-4, Math.min(7, panY - (sy - lastY) * half * tall));
                panBack = 0;
            }
            lastX = sx;
            lastY = sy;
            return;
        }
        if (id == second) {
            second = -1;
            looking = false;
            finger = -1;
            return;
        }
        if (id != finger) return;
        finger = -1;
        if (second >= 0) {
            second = -1;
            looking = false;
            return;
        }
        climber.lean = false;
        if (held != null && moving) {
            // A last look at where the hand is, then it takes hold.
            if (what == App.CANCEL) choice = null;
            climber.release(held, choice);
            if (choiceLeap && climber.leaper != null) app.sound.play(Sound.CLOTH, 0.7f, 1, pan(held.x));
        } else if (!moving && what == App.UP && time - downAt < 0.45f) tap(downX, downY);
        held = null;
        choice = null;
        looking = false;
    }

    private static float away(float ax, float ay, float bx, float by) {
        float x = ax - bx, y = ay - by;
        return (float) Math.sqrt(x * x + y * y);
    }

    private float pan(float x) { return Math.max(-0.7f, Math.min(0.7f, (x - camX) / half * 0.7f)); }

    private void take() {
        if (climber.leaper != null || climber.standing || (climber.hanging && climber.hung < 0.25f)) {
            held = null;
            return;
        }
        climber.drag(held);
        // The hand comes up to the finger as the finger moves, and ends a little above it, where it can be seen.
        offX = held.x - fx;
        offY = held.y - fy;
        choice = null;
        choiceAge = 1;
        app.sound.play(Sound.CLOTH, 0.18f, held.foot ? 0.8f : 1.1f, pan(held.x));
    }

    /** A tap on a hold sends the limb that suits it best. */
    private void tap(float x, float y) {
        Hold h = null;
        float near = 0.27f;
        for (Hold o : route.holds) {
            float d = o.distance(x, y);
            if (d < near && taken(o, null) == 0 | o.type >= Hold.LEDGE) {
                near = d;
                h = o;
            }
        }
        if (h == null || climber.leaper != null || climber.standing) return;
        Climber.Limb best = null;
        float low = 1e9f;
        boolean leap = false;
        for (Climber.Limb l : climber.limbs) {
            if (l.hold == h && l.state != Climber.FREE) continue;
            if (l.state == Climber.REACH) continue;
            if (!l.foot && !climber.limbs[1 - l.index].on() && climber.feet() == 0) continue;
            if (l.foot && h.y > climber.cy + 0.05f) continue;
            if (!l.foot && h.y < climber.cy - 0.05f) continue;
            float ax = h.at(l.x), side = l.index % 2 == 0 ? -1 : 1;
            // The lower hand, the hand on that side, a loose one first of all.
            float c = (l.state == Climber.FREE ? -1.2f : 0) + (l.foot ? 0.9f * (l.y - h.y) : 0.9f * (l.y - h.y) + 0.0f) - side * (ax - climber.cx) * 1.1f;
            Climber.Limb o = climber.limbs[l.index ^ 1];
            if (o.on() && (o.x - ax) * side > 0.25f) c += 0.8f;
            int was = l.state;
            Hold had = l.hold;
            boolean can = climber.reaches(l, h);
            if (can && climber.strainThen > 1.15f) c += 0.7f;
            if (!can) {
                if (!climber.leapable(l, h)) continue;
                c += 3;
            }
            if (c < low) {
                low = c;
                best = l;
                leap = !can;
            }
        }
        if (best == null) return;
        if (leap) {
            climber.drag(best);
            climber.release(best, h);
        } else {
            climber.reaches(best, h);
            climber.to(best, h);
            climber.follow();
        }
        idle = 0;
    }

    /** How many other limbs are on it. */
    private int taken(Hold h, Climber.Limb but) {
        int n = 0;
        for (Climber.Limb l : climber.limbs) if (l != but && l.hold == h && (l.on() || l.state == Climber.REACH)) n++;
        return n;
    }

    private void aim(float dt) {
        fx = wx(sx);
        fy = wy(sy);
        if (body && moving) {
            climber.leanX = Math.max(climber.cx - 0.45f, Math.min(climber.cx + 0.45f, fx));
            climber.leanY = Math.max(climber.cy - 0.35f, Math.min(climber.cy + 0.35f, fy - 0.05f));
            return;
        }
        if (held == null || !moving || held.state != Climber.DRAG) return;
        if (climber.leaper != null) return;
        float gone = away(fx, fy, downX, downY), k = (float) Math.exp(-gone / 0.22f), up = 0.13f;
        float x = fx + offX * k, y = fy + offY * k + up * (1 - k);
        // Between the finger and the hand: people aim with either.
        float ax = x, ay = y - up * (1 - k) * 0.7f;
        Hold best = null;
        float near = 0.29f;
        for (int i = 0; i < route.holds.size(); i++) {
            Hold h = route.holds.get(i);
            if (Math.abs(h.y - ay) > 0.5f) continue;
            float d = h.distance(ax, ay);
            if (h == choice) d -= 0.05f;
            if (held.foot && h.y > climber.cy + 0.2f) continue;
            if (!held.foot && h.type == Hold.CHIP) d += 0.09f;
            if (taken(h, held) > (h.wide > 0.3f ? 3 : 1)) continue;
            if (d < near) {
                near = d;
                best = h;
            }
        }
        // The finger has run ahead of a hand at full stretch: a hold right under that hand will do.
        if (best == null && !held.foot && fy > held.y + 0.2f)
            for (int i = 0; i < route.holds.size(); i++) {
                Hold h = route.holds.get(i);
                if (Math.abs(h.y - held.y) < 0.2f && h.distance(held.x, held.y) < 0.12f && taken(h, held) <= (h.wide > 0.3f ? 3 : 1) && climber.reaches(held, h)) best = h;
            }
        choiceAge += dt;
        if (best != choice || choiceAge > 0.12f) {
            boolean fresh = best != choice;
            choiceAge = 0;
            choice = best;
            choiceLeap = false;
            if (choice != null && climber.reaches(held, choice)) {
                if (fresh) climber.follow();
            } else if (choice != null) {
                if (climber.leapable(held, choice)) choiceLeap = true;
                else choice = null;
            }
            if (fresh && choice != null) app.device.tick(0.25f);
        }
        if (choice != null && !choiceLeap) {
            // Drawn to the hold when close.
            float d = away(x, y, choice.at(x), choice.y), pull = 1 - Math.min(1, Math.max(0, (d - 0.05f) / 0.24f));
            x += (choice.at(x) - x) * pull;
            y += (choice.y - y) * pull;
        }
        climber.crouch += ((choiceLeap ? 1 : 0) - climber.crouch) * Math.min(1, dt * 7);
        held.wantX = x;
        held.wantY = y;
    }

    // ---- What happens ---------------------------------------------------------------------------------------------------

    public void grabbed(Climber.Limb l, float speed) {
        idle = 0;
        grabs++;
        if (app.save.moves < 40) app.save.moves++;
        float hard = Math.min(1, 0.45f + speed * 0.12f);
        if (l.hold.type == Hold.ROOT) app.sound.play(Sound.CREAK, 0.6f, 1, pan(l.x));
        app.sound.play(l.foot ? Sound.STEP : Sound.GRAB, hard, 0.94f + 0.12f * (float) Math.random(), pan(l.x));
        if (!l.foot) app.sound.chord((int) (l.y * 2));
        app.device.tick(l.foot ? 0.3f : 0.55f);
        for (int i = 0; i < (l.foot ? 3 : 5); i++) spray(l.x, l.y - 0.02f, l.foot ? lookAt(l.x, l.y).rock[3] : 0xF4EBDD, 0.6f);
    }

    public void slipped(Climber.Limb l) {
        app.sound.play(Sound.SLIP, l.foot ? 0.6f : 0.8f, l.foot ? 1.1f : 0.9f, pan(l.x));
        app.device.tick(0.8f);
        for (int i = 0; i < 7; i++) spray(l.x, l.y, lookAt(l.x, l.y).rock[2 + i % 3], 0.9f);
    }

    public void caught(float speed) {
        falls++;
        app.sound.play(Sound.CATCH, 0.7f, 1, 0);
        app.device.tick(0.5f);
    }

    public void crumbled(Hold h) {
        app.sound.play(Sound.SLIP, 0.9f, 0.62f, pan(h.x));
        app.sound.play(Sound.STEP, 0.6f, 0.6f, pan(h.x));
        app.device.tick(0.7f);
        int[] c = lookAt(h.x, h.y).crust;
        for (int i = 0; i < 16; i++) spray(h.x + (i % 5 - 2) * 0.05f, h.y - 0.02f, c[1 + i % 3], 0.9f);
    }

    private float crumbs, flap, blown;
    private Weather weather;
    private float[][] flags;

    /** Two strips of cloth near each ring, where no hold is close enough to be taken for them. */
    private void flags() {
        flags = new float[route.rings.size()][4];
        for (int i = 0; i < flags.length; i++) for (int k = 0; k < 2; k++) {
            float best = -1;
            for (int t = 0; t < 60; t++) {
                float y = route.rings.get(i)[1] + 0.1f + 1.7f * k + (t / 12) * 0.25f, x = route.middle(y) + (t % 12 - 5.5f) * 0.24f, room = Math.min(0.9f, Math.min(x - route.left(y), route.right(y) - x));
                for (Hold h : route.holds) for (int e = -1; e < 2; e++) room = Math.min(room, (float) Math.hypot(h.x - x - e * 0.3f, h.y - y + 0.15f));
                if (room > best) {
                    best = room;
                    flags[i][2 * k] = x;
                    flags[i][2 * k + 1] = y;
                }
            }
        }
    }


    /** What the rock and the air do by themselves: crumbs that warn, water that drips off, cloth in the wind. */
    private void air(float dt) {
        float worst = 0;
        Hold weak = null;
        for (Climber.Limb l : climber.limbs) {
            if (l.on() && l.hold.trait == Hold.CRUST && l.hold.worn > worst) {
                worst = l.hold.worn;
                weak = l.hold;
            }
            if (!l.foot && l.wet > 0.25f && l.hold == null | l.on() && Math.random() < dt * 3 * l.wet) spray(l.x, l.y - 0.05f, 0xD8F6FA, 0.12f);
        }
        if (weak != null && topped < 0) {
            crumbs -= dt * (1.4f + 9 * worst * worst);
            if (crumbs <= 0) {
                crumbs = 1;
                int[] c = lookAt(weak.x, weak.y).crust;
                for (int i = 0; i < 2 + (int) (4 * worst); i++) spray(weak.x + 0.16f * ((float) Math.random() - 0.5f), weak.y - 0.05f, c[1 + i % 3], 0.22f);
                app.sound.play(Sound.STEP, 0.12f + 0.34f * worst, 1.5f - 0.5f * worst, pan(weak.x));
                app.device.tick(0.06f + 0.3f * worst * worst);
            }
        } else crumbs = 0.4f;
        float force = climber.gusts > 0 ? climber.wind / climber.gusts : 0;
        blown += force * dt * 7;
        if (Math.abs(force) > 0.05f && topped < 0) {
            flap -= dt * (1.2f + 2.6f * Math.abs(force));
            if (flap <= 0) {
                flap = 0.8f + 0.5f * (float) Math.random();
                app.sound.play(Sound.CLOTH, 0.25f + 0.65f * Math.abs(force), 0.55f + 0.3f * (float) Math.random(), force > 0 ? -0.5f : 0.5f);
            }
        } else flap = 0;
    }

    public void leapt() { app.sound.play(Sound.CLOTH, 0.8f, 1.2f, 0); }

    private void spray(float x, float y, int colour, float speed) {
        int o = bit * 8;
        bit = (bit + 1) % 60;
        double a = Math.random() * 6.283;
        float v = speed * (0.3f + (float) Math.random());
        bits[o] = x;
        bits[o + 1] = y;
        bits[o + 2] = v * (float) Math.cos(a);
        bits[o + 3] = v * (float) Math.sin(a) + 0.3f;
        bits[o + 4] = 0.7f;
        bits[o + 5] = colour;
        bits[o + 6] = 0.012f + 0.022f * (float) Math.random();
        bits[o + 7] = (float) a;
    }

    private final float[] drip = new float[2];

    void step(float dt) {
        time += dt;
        idle += dt;
        aim(dt);
        if (topped < 0) {
            climber.step(dt, route.holds);
            rope();
            goal();
        } else {
            topped += dt;
            climber.step(dt, route.holds);
            if (topped > 0.25f && !climber.standing) climber.standAt(route.top.x, route.height);
            if (topped > 1.5f && !told) {
                told = true;
                app.finished(this);
            }
        }
        for (int i = 0; i < 60; i++) {
            int o = i * 8;
            if (bits[o + 4] <= 0) continue;
            bits[o + 4] -= dt;
            bits[o + 3] -= 3.2f * dt;
            bits[o] += bits[o + 2] * dt;
            bits[o + 1] += bits[o + 3] * dt;
        }
        sweat(dt);
        air(dt);
        ringFlash = Math.max(0, ringFlash - dt * 1.6f);
        camera(dt);
        hint(dt);
        for (int i = 0; i < lively.length; i++) {
            Hold h = route.holds.get(i);
            float want = 0, pick = h == choice || hintLimb != null && h == hintHold && hintTime > 0.35f ? 1 : 0;
            if (held != null && moving && held.state == Climber.DRAG && h != choice && Math.abs(h.y - held.y) < 2) {
                float d = away(h.at(held.rootX()), h.y, held.rootX(), held.rootY());
                if (d < (held.foot ? 0.95f : 0.95f) && (held.foot ? h.y < climber.cy : h.y > climber.cy - 0.2f)) want = 1;
            }
            lively[i] += (want - lively[i]) * Math.min(1, dt * 9);
            chosen[i] += (pick - chosen[i]) * Math.min(1, dt * 16);
        }
    }

    /** An arm close to its end drips, and its pulse is felt in the phone. */
    private void sweat(float dt) {
        if (climber.hanging || climber.standing) return;
        for (int i = 0; i < 2; i++) {
            Climber.Limb l = climber.limbs[i];
            if (!l.on() || l.tired < 0.6f) continue;
            float far = Math.min(1, (l.tired - 0.6f) / 0.4f);
            drip[i] -= dt * (0.8f + 2.2f * far);
            if (drip[i] > 0) continue;
            drip[i] = 0.7f + 0.6f * (float) Math.random();
            spray((l.x + l.rootX()) / 2, (l.y + l.rootY()) / 2, 0xDDF0F2, 0.35f);
            spray(l.x, l.y - 0.06f, 0xDDF0F2, 0.3f);
            if (far > 0.35f) app.device.tick(0.08f + 0.17f * far);
        }
    }

    private void rope() {
        // The next ring, once the hands are up to it.
        if (ring + 1 < route.rings.size()) {
            float[] r = route.rings.get(ring + 1);
            boolean up = false;
            for (int i = 0; i < 2; i++) if (climber.limbs[i].on() && climber.limbs[i].y > r[1] - 0.75f) up = true;
            if (up && climber.cy > r[1] - 1.5f) {
                setRing(ring + 1);
                ringFlash = 1;
                climber.rope = 1.5f;
                app.sound.play(Sound.CLIP, 0.7f, 1, pan(r[0]));
                app.device.tick(0.5f);
                if (wall && ring > app.save.wall) {
                    app.save.wall = ring;
                    app.store();
                }
            }
        }
        // After a fall the climber is lowered to the ledge and takes hold again.
        if (climber.hanging && climber.hung > 1.5f && held == null) {
            Hold[] s = route.stances.get(ring);
            for (Hold h : route.holds) h.renew();
            for (Climber.Limb l : climber.limbs) {
                Hold h = s[l.index];
                if (l.state == Climber.FREE && h != null && away(h.at(l.rootX()), h.y, l.rootX(), l.rootY()) < (l.foot ? 0.95f : 0.8f)) climber.to(l, h);
            }
        }
    }

    private float oneUp;

    private void goal() {
        Climber.Limb a = climber.limbs[0], b = climber.limbs[1];
        boolean l = a.on() && a.hold == route.top, r = b.on() && b.hold == route.top;
        if (l && r) {
            topped = 0;
            held = null;
            choice = null;
            climber.crouch = 0;
            climber.lean = false;
            for (int i = 0; i < 14; i++) spray(climber.cx + (i - 7) * 0.05f, route.height, 0xF4EBDD, 1);
            return;
        }
        // One hand over the top brings the other.
        oneUp = l || r ? oneUp + 1 : 0;
        Climber.Limb o = l ? b : a;
        if (oneUp > 24 && (held == null || held != o) && o.state != Climber.REACH) climber.to(o, route.top);
    }

    private void camera(float dt) {
        float grow = 1, tx, ty;
        if (topped > 0.6f) {
            grow = 1.62f;
            zoom += (1 - zoom) * Math.min(1, dt * 2);
            tx = route.top.x;
            ty = route.height + 0.75f;
            panX *= 0.95f;
            panY *= 0.95f;
        } else {
            tx = climber.cx * 0.75f + route.middle(climber.cy) * 0.25f;
            ty = climber.cy + 0.52f;
            if (!looking) panBack += dt;
            if ((held != null && moving) || panBack > 0.9f) {
                panX *= (float) Math.exp(-dt * 3);
                panY *= (float) Math.exp(-dt * 3);
            }
            // The finger near the top of the screen asks to see more.
            if (held != null && moving && sy > 0.72f) ty += 0.9f * (sy - 0.72f) / 0.28f;
        }
        float want = VIEW * zoom * grow, k = 1 - (float) Math.exp(-dt * (topped > 0 ? 1.3f : 8));
        half += (want - half) * k;
        float follow = topped > 0 ? 1.6f : held != null && moving ? 1.5f : climber.hanging || climber.leaper != null ? 6 : 3.2f;
        float c = 1 - (float) Math.exp(-dt * (looking ? 30 : follow));
        camX += (tx + panX - camX) * c;
        camY += (ty + panY - camY) * c;
        // Not far below the ground.
        float low = half * tall - 0.62f;
        if (camY < low) camY = low;
    }

    /** On the first climb a pale finger shows a move when nothing happens. */
    private void hint(float dt) {
        boolean early = app.save.moves < 4 && place == 0 && number == 0;
        if (topped >= 0 || climber.hanging || finger >= 0 || idle < (early ? 1.1f : 14) || place > 0) {
            hintLimb = null;
            return;
        }
        if (hintLimb == null) {
            float best = 0.12f;
            for (Climber.Limb l : climber.limbs) {
                if (!l.on()) continue;
                for (Hold h : route.holds) {
                    float up = h.y - l.y;
                    if (up < 0.15f || up > 1.1f || taken(h, l) > 0 || Math.abs(h.x - climber.cx) > 0.6f) continue;
                    if (l.foot && h.y > climber.cy - 0.25f || !l.foot && h.type == Hold.CHIP) continue;
                    if (!climber.reaches(l, h) || climber.strainThen > 0.7f) continue;
                    // Hands first while they are low, then the feet follow.
                    float s = up + (l.foot ? 0.55f - 1.0f * (l.y - climber.cy + 0.75f) : 0.8f * (climber.cy + 0.75f - l.y)) - 0.5f * Math.abs(h.x - l.x);
                    if (s > best) {
                        best = s;
                        hintLimb = l;
                        hintHold = h;
                        hintTime = 0;
                    }
                }
            }
            if (hintLimb == null) idle = 0;
        }
        hintTime += dt;
        if (hintTime > 2.6f) hintTime = 0;
    }

    // ---- Drawing --------------------------------------------------------------------------------------------------------

    void draw(float dt, float tall) {
        this.tall = tall;
        Paint p = app.paint;
        float hh = half * tall, x0 = camX - half, x1 = camX + half, y0 = camY - hh, y1 = camY + hh;
        Look near = lookAt(camX, camY);
        light(near, dt);
        p.look(camX, camY, half, hh);
        app.scene.draw(camX, camY, half, hh, Math.min(1, camY / (route.height + 2)), Math.max(-1, Math.min(1, camX * 0.35f)), 0, 0);
        cliff.draw(x0, y0, x1, y1, app.budget(), dt, 1, camX, camY, half, hh);
        props.look = lookAt(0, 0);
        if (y0 < 0.6f) props.turf(x0 - 0.2f, x1 + 0.2f, 0.02f, 0.75f, 3, wind());
        if (y1 > route.height - 0.5f) {
            props.look = lookAt(0, route.height);
            props.turf(route.left(route.height) + 0.1f, route.right(route.height) - 0.1f, route.height + 0.01f, 0.13f, 8, wind());
        }
        for (int i = 0; i < route.streams.size(); i++) {
            final float[] s = route.streams.get(i);
            weather.water(new Weather.Bed() { public float at(float y) { return Route.stream(s, y); } }, s[0], 0.05f, route.height - 0.04f, y0, y1, time, i * 7);
        }
        float force = route.wind > 0 ? climber.wind / route.wind : 0;
        if (route.wind > 0) for (int i = 0; i < route.rings.size(); i++) {
            float[] r = route.rings.get(i);
            for (int k = 0; k < 2; k++) weather.pennant(flags[i][2 * k], flags[i][2 * k + 1], force, time + i + k * 2, (i + k) % 2 == 0 ? 0xF7D84A : 0xD8305E, 0xFFF6E2);
        }
        for (int i = 0; i < route.rings.size(); i++) {
            float[] r = route.rings.get(i);
            if (r[1] > y0 - 0.5f && r[1] < y1 + 0.5f) props.ring(r[0], r[1], i <= ring, i == ring ? ringFlash : 0);
        }
        for (int i = 0; i < lively.length; i++) {
            Hold h = route.holds.get(i);
            // A root shows from its top to its knot.
            if ((h.moves() ? h.py : h.y) < y0 - 0.5f || h.y > y1 + 0.5f || h.type == Hold.TOP) continue;
            props.look = lookAt(h.x, h.y);
            if (h.type == Hold.ROOT) props.root(h, lively[i], chosen[i], time);
            else props.hold(h, lively[i], chosen[i], time);
            if (h.trait == Hold.WET) weather.drops(h.x, h.y, time, i);
        }
        if (choice == route.top) {
            props.look = near;
            for (int i = 0; i < 7; i++) p.stroke(Paint.KNIFE + i, held == null ? 0 : route.top.at(held.wantX) + (i - 3) * 0.12f, route.height + 0.12f + 0.03f * (float) Math.sin(time * 7 + i), 1.57f, 0.12f, 0.045f, 0xFFF6C8, 0xFFD24A, 1, 0.9f);
        }
        rope(p);
        float gx = held != null && moving ? held.x : hintLimb != null ? hintHold.x : climber.goalX + (climber.standing ? 0 : 0.0f), gy = held != null && moving ? held.y : climber.cy + 1.2f;
        app.figure.wear = app.outfit;
        app.figure.draw(climber, dt, time, topped > 0 ? climber.cx + 0.7f * (float) Math.sin(time * 0.5f) : gx, gy);
        for (int i = 0; i < 60; i++) {
            int o = i * 8;
            if (bits[o + 4] > 0) p.stroke(Paint.DAB + i % 6, bits[o], bits[o + 1], bits[o + 7], bits[o + 6] * 1.6f, bits[o + 6], (int) bits[o + 5], (int) bits[o + 5], Math.min(1, bits[o + 4] * 3), 0.6f);
        }
        if (route.wind > 0) weather.wind(camX, camY, half, hh, blown, force, time, 0xF7D84A, 0xF08A9A);
        if (hintLimb != null) ghost(p);
        p.lay();
    }

    private float wind() { return climber.wind * 1.4f + (float) Math.sin(time * 0.9f) + 0.5f * (float) Math.sin(time * 2.3f); }

    private float clipX, clipY;

    private void rope(Paint p) {
        float hx = climber.cx + 0.13f * (float) Math.sin(climber.turn), hy = climber.cy - 0.05f;
        int a = app.outfit.rope, b = app.outfit.ropeMark;
        // To the ring just reached the rope is drawn up, not there at once.
        float up = 1 - ringFlash, rx = climber.ringX, ry = climber.ringY;
        if (ringFlash > 0 && ring > 0) {
            up = Math.min(1, up * 2.2f);
            up = up * up * (3 - 2 * up);
            float[] from = route.rings.get(ring - 1);
            rx = from[0] + (rx - from[0]) * up;
            ry = from[1] + (ry - from[1]) * up;
        }
        clipX = rx;
        clipY = ry;
        float d = away(climber.ringX, climber.ringY, hx, hy);
        props.rope(rx, ry, hx, hy, climber.hanging ? Math.max(0, climber.rope - d) : 0.30f, a, b);
        // Down through the rings already passed.
        for (int i = ring; i > 0; i--) {
            float[] r = route.rings.get(i), q = route.rings.get(i - 1);
            float x = i == ring ? clipX : r[0], y = i == ring ? clipY : r[1];
            if (y > camY - half * tall - 0.2f && q[1] < camY + half * tall) props.rope(x, y, q[0], q[1], 0.16f, a, b);
        }
        float[] r = route.rings.get(0);
        if (camY - half * tall < 3 && ring == 0 | !wall) props.rope(r[0], r[1], r[0] + 0.5f, 0.03f, 0.25f, a, b);
    }

    /** A fingertip of pale paint that takes the hand by the wrist and leads it. */
    private void ghost(Paint p) {
        float t = hintTime / 2.6f, go = Math.max(0, Math.min(1, (t - 0.18f) / 0.5f)), a = t < 0.12f ? t / 0.12f : t > 0.8f ? (1 - t) / 0.2f : 1;
        go = go * go * (3 - 2 * go);
        float ax = hintLimb.x, ay = hintLimb.y, bx = hintHold.at(ax), by = hintHold.y;
        for (int i = 0; i < 6; i++) {
            float k = (i + 0.5f) / 6;
            if (k > go) break;
            p.stroke(Paint.KNIFE + i, ax + (bx - ax) * k, ay + (by - ay) * k, (float) Math.atan2(by - ay, bx - ax), away(ax, ay, bx, by) / 6.5f, 0.05f, 0xFFF6DC, 0xFFD24A, a * 0.9f, 0.7f);
        }
        finger(p, ax + (bx - ax) * go, ay + (by - ay) * go, t > 0.14f && t < 0.75f ? 1 : 1.2f, a);
    }

    /** A pointing hand, seen from above, its fingertip at (x, y). */
    private static void finger(Paint p, float x, float y, float k, float a) {
        int light = 0xF9E4C8, mid = 0xE9B98E, dark = 0xA9674A;
        float c = 0.45f, s = -0.893f;
        p.stroke(Paint.SOFT, x + 0.17f, y - 0.30f, c, s, 0.8f * k, 0.5f * k, 0x120818, 0x120818, a * 0.55f, 0);
        // Folded fingers, the back of the hand, then the finger that points.
        for (int i = 2; i >= 0; i--) {
            float d = (0.235f + 0.012f * i) * k, e = (0.075f + 0.062f * i) * k;
            p.stroke(Paint.DAB + i, x + c * d - s * e, y + s * d + c * e, c, s, 0.15f * k, 0.085f * k, i == 0 ? light : mid, dark, a, 0.6f);
        }
        p.stroke(Paint.DAB + 4, x + c * 0.36f * k - s * 0.09f * k, y + s * 0.36f * k + c * 0.09f * k, c, s, 0.30f * k, 0.29f * k, mid, dark, a, 0.5f);
        p.stroke(Paint.KNIFE + 5, x + c * 0.36f * k - s * 0.07f * k, y + s * 0.36f * k + c * 0.07f * k, c, s, 0.24f * k, 0.20f * k, light, mid, a, 0.5f);
        p.stroke(Paint.KNIFE + 1, x + c * 0.50f * k - s * 0.08f * k, y + s * 0.50f * k + c * 0.08f * k, c, s, 0.16f * k, 0.24f * k, 0x2E7F8A, 0x4DA3A2, a, 0.7f);
        p.stroke(Paint.EDGE + 1, x + c * 0.15f * k, y + s * 0.15f * k, c, s, 0.37f * k, 0.105f * k, dark, dark, a, 0.4f);
        p.stroke(Paint.KNIFE + 2, x + c * 0.16f * k, y + s * 0.16f * k, c, s, 0.30f * k, 0.080f * k, light, mid, a, 0.6f);
        p.stroke(Paint.DAB + 2, x + c * 0.025f * k, y + s * 0.025f * k, c, s, 0.085f * k, 0.085f * k, light, light, a, 0.6f);
        p.stroke(Paint.DAB + 3, x + c * 0.022f * k, y + s * 0.022f * k, c, s, 0.052f * k, 0.046f * k, 0xFFF9F0, 0xFFEBDD, a, 0.9f);
    }
}
