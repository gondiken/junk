package trip.game;

import java.util.ArrayList;
import java.util.List;

/**
 * The bus on the road. A finger on the screen is the gas; without it she rolls. She climbs slowly, gathers speed downhill, takes off where the
 * road falls away faster than she does, and comes down with a bump if she was too quick.
 */
final class Motor {
    final World w;
    Motor(World w) { this.w = w; beasts = w.herd; }

    static final float PULL = 2600, SLOW = 560, FAST = 1900;
    boolean on, gas;
    /** The road goes on making bumps of its own. */
    boolean making;
    float v, vy; boolean air;
    /** Where she must stand still, or far away. */
    float stopAt = 1e9f;
    /** How hard the last bump was; whoever reads it sets it back to 0. */
    float bump;
    /** How long she has been in the air, and was the last time. */
    float flying, flew;
    /** For the checks: how often she flew for more than a moment, for how long in all, and how often it was a hard landing. */
    int flights, bumps; float aloft;
    private float end; private int made; private int tune;

    /** Sheep, geese and the like on the road; they jump aside for the horn. */
    static final class Beast { float x, aside, wait; int kind; boolean off; float hop; }
    final List<Beast> beasts;

    void start(float speed) { if (!on) { v = Math.max(speed, w.speed); air = false; vy = 0; end = w.travelled + 1500; } on = true; stopAt = 1e9f; making = true; tune = World.landOf(w.land.name) * 3 + 1; }
    void stop() { on = false; making = false; v = w.speed = 0; w.high = w.tilt = 0; air = false; w.bumps.clear(); beasts.clear(); }
    /** Where the last bump ends. */
    float clear() { float e = w.travelled; for (World.Bump b : w.bumps) e = Math.max(e, b.x + b.len); for (Beast b : beasts) if (!b.off) e = Math.max(e, b.x); return e; }
    /** Bumps that nobody has reached yet are taken away again, as far as they can't be seen. */
    void smooth() { making = false; for (int i = w.bumps.size() - 1; i >= 0; i--) if (w.bumps.get(i).x > w.travelled + 3300) w.bumps.remove(i); for (int i = beasts.size() - 1; i >= 0; i--) if (beasts.get(i).x > w.travelled + 3300) beasts.remove(i); end = clear(); }
    void put(int kind, float x, float len, float high) { w.bumps.add(new World.Bump(kind, x, len, high)); end = Math.max(end, x + len); }

    /** Always the same road in the same place, and never the same thing twice running. */
    private void more() {
        while (making && end < w.travelled + 5200) {
            float x = end + 260;
            switch ((made++ * 5 + tune) % 9) {
                case 0: put(World.HUMP, x, 1100, 130); put(World.HUMP, x + 1250, 1100, 150); break;
                case 1: put(World.HILL, x, 3600, 430); break;
                case 2: put(World.WAVES, x, 3000, 100); break;
                case 3: put(World.RAMP, x, 1500, 210); end += 500; break;
                case 4: put(World.DIP, x, 2000, 230); break;
                case 5: herd(x + 900, made); end = x + 1700; break;
                case 6: put(World.HILL, x, 2600, 260); put(World.HUMP, x + 1500, 900, 110); break;
                case 7: put(World.RAMP, x, 1300, 170); put(World.RAMP, x + 1900, 1500, 230); end += 500; break;
                default: put(World.DIP, x, 1500, 150); put(World.HUMP, x + 1500, 1300, 190);
            }
        }
    }
    void herd(float x, int kind) { for (int i = 0; i < 3 + kind % 2; i++) { Beast b = new Beast(); b.x = x + i * 150; b.kind = kind % 3; beasts.add(b); } }
    /** The horn: everything within hearing jumps aside. True if somebody did. */
    boolean toot() { boolean any = false; for (Beast b : beasts) if (!b.off && b.x - w.travelled < 2400 && b.x > w.travelled + 900) { b.off = true; b.wait = (b.x - w.travelled) * 0.00012f; any = true; } return any; }

    void step(float dt) {
        for (int i = beasts.size() - 1; i >= 0; i--) { Beast b = beasts.get(i); if (b.off) { b.wait -= dt; if (b.wait <= 0) { b.aside = Math.min(1, b.aside + dt * 2.6f); b.hop += dt; } } if (b.x < w.travelled - 2200) beasts.remove(i); }
        if (!on) return;
        more();
        float x = w.travelled, r = w.rise(x + 300), f = w.rise(x + 900), slope = (f - r) / 600, y = (r + f) / 2, angle = (float) Math.atan(slope);
        // How she runs.
        float want = gas ? FAST : SLOW, push = gas ? 1150 * (1 - v / (FAST * 1.25f)) + 180 : v > SLOW ? -330 : 420;
        if (!air) v += (push - 1500 * slope) * dt;
        v = Math.max(330, Math.min(want + 500, v));
        float left = stopAt - x; if (left < 1e8f) v = Math.min(v, Math.max(70, (float) Math.sqrt(Math.max(0, 1500 * (left - 4)))));
        for (Beast b : beasts) if (!b.off) { float d = b.x - x - 1190; if (d > -200 && d < 900) { v = Math.min(v, Math.max(0, d * 1.6f)); if (v < 30) { b.hop -= dt; if (b.hop < -1.7f) for (Beast c : beasts) if (Math.abs(c.x - b.x) < 900 && !c.off) { c.off = true; c.wait = (c.x - b.x) * 0.002f; } } } }
        // Over the ground, or on it.
        float up = (w.rise(x + v * dt + 300) + w.rise(x + v * dt + 900)) / 2;
        if (dt > 0) {
            float rise = (up - y) / dt;
            if (!air) {
                // The front wheels say when she leaves the ground: past the edge of a ramp there is nothing under them.
                if (vy - PULL * dt > rise + 60 && vy > 90) { air = true; flying = 0; }
                else { float hit = rise - vy; if (hit > 380 && v > 750) hit(hit * 0.6f); vy = rise; w.high = up; w.tilt += (angle - w.tilt) * Math.min(1, dt * 14); }
            }
            if (air) {
                vy -= PULL * dt; w.high += vy * dt; flying += dt;
                w.tilt += (Math.max(-0.16f, Math.min(0.22f, vy / 5200)) - w.tilt) * Math.min(1, dt * 5);
                if (w.high <= up) { air = false; flew = flying; if (flew > 0.25f) { flights++; aloft += flew; } hit(rise - vy); w.high = up; vy = rise; }
            }
        }
        w.speed = v;
    }
    private void hit(float hard) { if (hard < 330) return; float b = Math.min(1.4f, hard / 1000); if (b > 0.62f) bumps++; bump = Math.max(bump, b); w.jolt(b); w.shake = Math.max(w.shake, 9 * b); }
}
