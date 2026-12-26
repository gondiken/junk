package slip.desktop;

import slip.audio.Sound;
import slip.game.Gear;
import slip.game.Journey;
import slip.game.Platform;
import slip.game.Run;
import slip.gfx.Outfit;
import slip.sim.Skier;
import slip.sim.U;

/**
 * Robot thumbs ski all 36 races without pictures: one that just rests on the glass (it must not get far), one that taps
 * anywhere (it should enjoy the first races), then clumsy to sure.
 * Arguments: the level, how many tries each and, if not all, the first race and the one after the last. Printed for each: places, time, time of the winner, gates missed, falls.
 */
public final class Season {
    static final float[][] THUMB = {null, {}, {0.34f, 0.17f, 0.45f}, {0.25f, 0.09f, 0.72f}, {0.17f, 0.03f, 0.96f},
        // Two lazy ways that must not pay: crouched all the way without ever jumping, and hopping and spinning with a still finger.
        {0.20f, 0.05f, 0}, {}};

    static Run ski(int id, int level, float[] th, int seed, float wax, Platform p, Sound snd) {
        Run r = new Run(id, level, new Outfit(), wax, null, snd, p);
        java.util.Random rnd = new java.util.Random(seed);
        java.util.ArrayDeque<Float> q = new java.util.ArrayDeque<Float>();
        float dt = 1 / 60f, x = 0, drift = 0;
        int next = 0;
        r.step(dt);
        r.go();
        for (int i = 0; i < 60 * 240 && !r.over; i++) {
            r.held = true;
            r.aim = 0;
            if (th == null) { r.step(dt); continue; }
            if (th == THUMB[6]) {
                if (r.you().air) r.trick(1 + i / 40 % 2); else if (i % 8 == 0) r.tap();
                r.step(dt);
                continue;
            }
            if (th.length == 0) {
                if (i % 25 == 0) { r.held = rnd.nextFloat() < 0.6f; x = rnd.nextFloat() * 2 - 1; }
                r.aim = x;
                if (i % 25 == 12 && rnd.nextFloat() < 0.5f) r.tap();
                r.step(dt);
                continue;
            }
            q.add(th != THUMB[2] ? Hand.read(r, th[0] * 0.8f) : Hand.see(r, th[0] * 0.8f));
            float see = q.size() > th[0] / dt ? q.poll() : 0;
            drift += (rnd.nextGaussian() * th[1] * 6 - drift) * dt * 2.5f;
            x += U.clamp((see + drift - x) * 0.3f, -8 * dt, 8 * dt);
            r.aim = U.clamp(x, -1, 1);
            if (th == THUMB[5]) { r.pace = 1; r.step(dt); continue; }
            if (Hand.works(r, th[2]) && i > next) { r.tap(); next = i + 30; }
            r.step(dt);
        }
        return r;
    }

    public static void main(String[] a) throws Exception {
        Files.use();
        final int level = Integer.parseInt(a[0]), tries = Integer.parseInt(a[1]);
        final Platform p = new Platform() {
            public String load() { return null; }
            public void save(String t) { }
            public void tick(float s) { }
            public void exit() { }
        };
        final String[] out = new String[Journey.RACES];
        final java.util.concurrent.atomic.AtomicInteger next = new java.util.concurrent.atomic.AtomicInteger(a.length > 2 ? Integer.parseInt(a[2]) : 0);
        final int end = a.length > 3 ? Integer.parseInt(a[3]) : Journey.RACES;
        Thread[] t = new Thread[4];
        for (int k = 0; k < t.length; k++) {
            t[k] = new Thread() {
                @Override
                public void run() {
                    Sound snd = new Sound();
                    for (int r; (r = next.getAndIncrement()) < end;) {
                        StringBuilder b = new StringBuilder(String.format("%2d k%d |", r, Journey.kind(r)));
                        for (int h = 0; h < THUMB.length; h++) {
                            StringBuilder pl = new StringBuilder();
                            float time = 0, best = 0;
                            int go = THUMB[h] == null ? 1 : tries, miss = 0, hit = 0, falls = 0;
                            for (int i = 0; i < go; i++) {
                                // Skis get better about as they are won.
                                Run q = ski(r, level, THUMB[h], 11 + i * 7 + r, 1 - 0.022f * Math.min(5, r / 7), p, snd);
                                Skier s = q.you();
                                pl.append(q.over ? "" + q.place : "x");
                                time += s.finished ? s.finishTime : 999;
                                miss += s.gatesMissed;
                                hit += s.gatesHit;
                                falls += s.falls;
                                best += q.race.order[0] == 0 ? s.finishTime : q.race.skiers[q.race.order[0]].finishTime;
                            }
                            b.append(String.format("  %s %5.1f/%5.1f m%2.0f f%d |", pl, time / go, best / go, 100f * miss / Math.max(1, miss + hit), falls));
                        }
                        out[r] = b.toString();
                    }
                }
            };
            t[k].start();
        }
        for (Thread x : t) x.join();
        for (String s : out) if (s != null) System.out.println(s);
        System.exit(0);
    }
}
