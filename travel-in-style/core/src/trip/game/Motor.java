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

    static final float PULL = 2600, SLOW = 560, CRUISE = 1150, FAST = 1900;
    boolean on, gas;
    /** The road goes on making bumps of its own. */
    boolean making;
    /** Somebody is talking: she drives herself, not too fast. */
    boolean easy;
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
    void stop() { on = false; making = false; v = w.speed = 0; w.high = w.tilt = 0; air = false; w.bumps.clear(); beasts.clear(); reels.clear(); caught.clear(); rush = spread = 0; wet = windy = false; }
    /** Where the last bump ends. */
    float clear() { float e = w.travelled; for (World.Bump b : w.bumps) e = Math.max(e, b.x + b.len); for (Beast b : beasts) if (!b.off) e = Math.max(e, b.x); for (Reel r : reels) e = Math.max(e, r.x); return e; }
    /** Bumps that nobody has reached yet are taken away again, as far as they can't be seen. */
    void smooth() { making = false; for (int i = w.bumps.size() - 1; i >= 0; i--) if (w.bumps.get(i).x > w.travelled + 3300) w.bumps.remove(i); for (int i = beasts.size() - 1; i >= 0; i--) if (beasts.get(i).x > w.travelled + 3300) beasts.remove(i); for (int i = reels.size() - 1; i >= 0; i--) if (reels.get(i).x > w.travelled + 3300) reels.remove(i); end = clear(); }
    void put(int kind, float x, float len, float high) { w.bumps.add(new World.Bump(kind, x, len, high)); end = Math.max(end, x + len); }

    // ---- Rolls of tape ----------------------------------------------------------------------------------------------------------------------------------

    /** A roll of tape in the air: x along the way, y above the flat road. */
    static final class Reel { float x, y; int hue; boolean got; }
    final List<Reel> reels = new ArrayList<Reel>();
    /** Those caught since somebody last looked. */
    final List<Reel> caught = new ArrayList<Reel>();
    /** For the checks: how many hung there, and how many were caught. */
    int hung, took;
    private int hues;
    void reel(float x, float y) { Reel r = new Reel(); r.x = x; r.y = y; r.hue = hues++ % 5; reels.add(r); }

    /**
     * What each land has on its road; always the same in the same place. h humps, H hill, w waves, r ramp, R two ramps, d dip, b beasts, s a spring that
     * throws her up, S two springs, u water that slows her, g a ramp over the water, W a ramp into a wind that carries her.
     */
    private static final String[] WAY = {"HrbhsdR", "WrbHWsd", "gHsubgr", "hsRbHSd", "SrhRbsg", "HbrwsHd", "HRWbdrH", "wRSHdru", "RWrdWsH", "Rdhr", "srbWHdS", "guSrbgW", "WgrsuRH"};
    private void more() {
        while (making && end < w.travelled + 5200) {
            float x = end + 260; String way = WAY[w.land.n]; made++;
            char what = way.charAt((made + tune) % way.length());
            // While somebody talks the road is kinder: one thing at a time, and nobody stands in the way.
            if (easy) what = what == 'b' || what == 'u' ? 'h' : what == 'R' || what == 'g' ? 'r' : what == 'S' ? 's' : what;
            switch (what) {
                case 'h': put(World.HUMP, x, 1100, 130); put(World.HUMP, x + 1250, 1100, 170); reel(x + 2150, 1330); break;
                case 'H': put(World.HILL, x, 3200, 430); reel(x + 1700, 1450); reel(x + 2600, 1500); break;
                case 'w': put(World.WAVES, x, 3000, 110); reel(x + 1700, 1210); break;
                case 'r': put(World.RAMP, x, 1500, 230); reel(x + 1900, 1370); reel(x + 2350, 1430); end += 900; break;
                case 'R': put(World.RAMP, x, 1300, 170); reel(x + 1500, 1300); put(World.RAMP, x + 2300, 1600, 280); reel(x + 4350, 1430); reel(x + 4800, 1500); end += 1100; break;
                case 'd': put(World.DIP, x, 1700, 190); put(World.HUMP, x + 1600, 1200, 180); reel(x + 2500, 1370); break;
                case 'b': herd(x + 900, made); end = x + 1700; break;
                case 's': put(World.SPRING, x + 400, 200, 60); reel(x + 1300, 1500); reel(x + 1900, 1420); end += 1500; break;
                case 'S': put(World.SPRING, x + 400, 200, 60); put(World.SPRING, x + 2500, 200, 60); reel(x + 1400, 1500); reel(x + 3500, 1500); reel(x + 4000, 1400); end += 1500; break;
                case 'u': put(World.WATER, x, 1900, 0); break;
                case 'g': put(World.RAMP, x, 1500, 250); put(World.WATER, x + 1250, 1500, 0); reel(x + 2200, 1430); end += 500; break;
                default: put(World.RAMP, x, 1500, 230); put(World.WIND, x + 1200, 3000, 0); reel(x + 2400, 1650); reel(x + 3000, 1780); reel(x + 3600, 1650); end += 500;
            }
        }
    }
    /** She has gone faster than she can go by herself: how long that lasts still. */
    float rush;
    /** 0 to 1: her roof is spread out, and the air carries her. */
    float spread;
    boolean wet, windy;
    private World.Bump on(int kind, float x) { for (World.Bump b : w.bumps) if (b.kind == kind && x > b.x && x < b.x + b.len) return b; return null; }
    void herd(float x, int kind) { for (int i = 0; i < 3 + kind % 2; i++) { Beast b = new Beast(); b.x = x + i * 150; b.kind = kind % 3; beasts.add(b); } }
    /** The horn: everything within hearing jumps aside. True if somebody did. */
    boolean toot() { boolean any = false; for (Beast b : beasts) if (!b.off && b.x - w.travelled < 2400 && b.x > w.travelled + 900) { b.off = true; b.wait = (b.x - w.travelled) * 0.00012f; any = true; } return any; }

    void step(float dt) {
        for (int i = beasts.size() - 1; i >= 0; i--) { Beast b = beasts.get(i); if (b.off) { b.wait -= dt; if (b.wait <= 0) { b.aside = Math.min(1, b.aside + dt * 2.6f); b.hop += dt; } } if (b.x < w.travelled - 2200) beasts.remove(i); }
        if (!on) return;
        more();
        for (int i = reels.size() - 1; i >= 0; i--) {
            Reel q = reels.get(i); float at = q.x - w.travelled, up = q.y - w.high;
            if (!q.got && at < -20) { q.got = true; hung++; }
            if (!q.got && at > 10 && at < 1080 && up > 0 && up < 1130) { q.got = true; hung++; took++; caught.add(q); reels.remove(i); } else if (at < -2200) reels.remove(i);
        }
        float x = w.travelled, r = w.rise(x + 300), f = w.rise(x + 900), slope = (f - r) / 600, y = (r + f) / 2, angle = (float) Math.atan(slope);
        // How she runs.
        rush = Math.max(0, rush - dt);
        float want = gas || rush > 0 ? FAST + 250 * Math.min(1, rush) : easy ? CRUISE : SLOW, push = rush > 0 ? 1500 : easy ? (CRUISE - v) * 1.6f : gas ? 1150 * (1 - v / (FAST * 1.25f)) + 180 : v > SLOW ? -330 : 420;
        if (!air) v += (push - 1500 * slope) * dt;
        v = Math.max(330, Math.min(want + 500, v));
        World.Bump pool = air ? null : on(World.WATER, x + 700); boolean was = wet; wet = pool != null; if (wet) { v = Math.max(330, v - Math.max(0, v - 640) * 4 * dt); if (!was) { splash = Math.min(1, v / 1500); } }
        windy = on(World.WIND, x + 600) != null;
        World.Bump coil = air ? null : on(World.SPRING, x + 1000); if (coil != null && !coil.told && stopAt > 1e8f) { coil.told = true; sprung = true; vy = 1500; air = true; flying = 0; }
        spread += ((air && !gas && flying > 0.10f ? 1 : 0) - spread) * Math.min(1, dt * 9);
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
                vy -= PULL * (1 - spread * (windy ? 1.25f : 0.45f)) * dt; if (spread > 0.5f) vy = Math.max(windy ? -260 : -620, Math.min(windy ? 620 : 9999, vy)); w.high += vy * dt; flying += dt;
                w.tilt += (Math.max(-0.16f, Math.min(0.22f, vy / 5200)) - w.tilt) * Math.min(1, dt * 5);
                if (w.high <= up) { air = false; flew = flying; if (flew > 0.25f) { flights++; aloft += flew; } hit((rise - vy) * (1 - 0.45f * spread)); w.high = up; vy = rise; }
            }
        }
        w.speed = v;
    }
    /** Set for whoever makes the noise, who sets them back. */
    boolean sprung; float splash;
    private void hit(float hard) { if (hard < 330) return; float b = Math.min(1.4f, hard / 1000); if (b > 0.62f) bumps++; bump = Math.max(bump, b); w.jolt(b); w.shake = Math.max(w.shake, 9 * b); }
}
